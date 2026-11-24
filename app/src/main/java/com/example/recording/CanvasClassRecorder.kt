package com.example.recording

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import android.view.Surface
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.PdfRenderCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

enum class RecordingAspectRatio(
    val label: String,
    val shortTag: String,
    val width: Int,
    val height: Int
) {
    RATIO_16_9("16:9 (1080p HD)", "16:9", 1920, 1080),
    RATIO_16_9_QHD("16:9 (1440p QHD)", "1440p", 2560, 1440),
    RATIO_4_3("4:3 (Classic)", "4:3", 1440, 1080),
    RATIO_9_16("9:16 (Portrait)", "9:16", 1080, 1920),
    RATIO_1_1("1:1 (Square)", "1:1", 1080, 1080)
}

data class ClassSplitPaneSnapshot(
    val docFile: File,
    val pageIndex: Int,
    val annotations: List<PageAnnotation>,
    val activeStroke: PageAnnotation? = null,
    val pageBackground: PageBackgroundSpec?,
    val nightMode: Boolean,
    val pageAspectRatio: Float
)

data class ClassCanvasSnapshot(
    val docFile: File,
    val pageIndex: Int,
    val annotations: List<PageAnnotation>,
    val activeStroke: PageAnnotation? = null,
    val pageBackground: PageBackgroundSpec?,
    val nightMode: Boolean,
    val pageAspectRatio: Float,
    val splitSecondPane: ClassSplitPaneSnapshot? = null
)

sealed interface ClassRecordingOutput {
    data class Success(val displayName: String, val contentUri: Uri?, val localFile: File) : ClassRecordingOutput
    data class Error(val message: String) : ClassRecordingOutput
}

/**
 * Records a clean, zoom-independent video of the document canvas & annotations
 * in the chosen aspect ratio (ignoring pinch-zoom, UI chrome, selection boxes,
 * and search highlights), optionally muxed with real-time Noise-Cancelled mic audio.
 */
class CanvasClassRecorder(
    private val context: Context,
    private val renderCache: PdfRenderCache
) {
    private val scope = CoroutineScope(Dispatchers.Default)

    @Volatile private var isRecording = false
    @Volatile private var isPaused = false

    private var videoEncoder: MediaCodec? = null
    private var audioEncoder: MediaCodec? = null
    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var autoGain: AutomaticGainControl? = null
    private var inputSurface: Surface? = null
    private var muxer: MediaMuxer? = null

    private var tempMp4File: File? = null
    private var videoTrackIndex = -1
    private var audioTrackIndex = -1
    private var expectAudioTrack = false
    private var muxerStarted = false
    private val muxerLock = Any()

    private var renderJob: Job? = null
    private var audioJob: Job? = null

    // Pause-accurate & monotonic 0-based timestamps for both video surface and audio encoder
    @Volatile private var activeAccumulatedNs = 0L
    @Volatile private var activeSegmentStartNs = 0L
    @Volatile private var videoFirstRawPtsUs = -1L
    @Volatile private var pausedVideoUs = 0L
    @Volatile private var videoPauseStartNs = 0L
    private var lastWrittenVideoPtsUs = -1L
    private var lastWrittenAudioPtsUs = -1L
    private val videoNoiseCanceller = VoiceNoiseCanceller()

    private val pageCache = object : LruCache<String, Bitmap>(6) {}

    private fun currentRecordingPtsUs(): Long {
        val elapsedNs = activeAccumulatedNs + if (isPaused) 0L else (System.nanoTime() - activeSegmentStartNs).coerceAtLeast(0L)
        return (elapsedNs / 1000L).coerceAtLeast(0L)
    }

    private fun buildEncoderCandidates(ratio: RecordingAspectRatio): List<Triple<Int, Int, Int>> {
        val raw = mutableListOf<Triple<Int, Int, Int>>()
        val targetBitrate = if (ratio.width >= 2400 || ratio.height >= 2400) 11_000_000 else 8_000_000
        raw.add(Triple(ratio.width, ratio.height, targetBitrate))
        when (ratio) {
            RecordingAspectRatio.RATIO_16_9_QHD -> {
                raw.add(Triple(1920, 1080, 8_000_000))
                raw.add(Triple(1280, 720, 5_000_000))
            }
            RecordingAspectRatio.RATIO_16_9 -> {
                raw.add(Triple(1280, 720, 5_000_000))
            }
            RecordingAspectRatio.RATIO_9_16 -> {
                raw.add(Triple(720, 1280, 5_000_000))
            }
            RecordingAspectRatio.RATIO_4_3 -> {
                raw.add(Triple(1024, 768, 5_000_000))
            }
            RecordingAspectRatio.RATIO_1_1 -> {
                raw.add(Triple(720, 720, 5_000_000))
            }
        }
        val avcCaps = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
                .filter { it.isEncoder && it.supportedTypes.any { t -> t.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) } }
                .mapNotNull { runCatching { it.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC).videoCapabilities }.getOrNull() }
        }.getOrDefault(emptyList())
        val supportedFirst = if (avcCaps.isNotEmpty()) {
            raw.filter { (w, h, _) -> avcCaps.any { caps -> caps.isSizeSupported(w, h) } } +
                raw.filterNot { (w, h, _) -> avcCaps.any { caps -> caps.isSizeSupported(w, h) } }
        } else raw
        return supportedFirst.distinctBy { it.first to it.second }
    }

    fun start(
        ratio: RecordingAspectRatio,
        withAudio: Boolean,
        docName: String,
        snapshotProvider: () -> ClassCanvasSnapshot?
    ): Boolean {
        if (isRecording) return false
        return try {
            val outDir = File(context.cacheDir, "recordings").apply { mkdirs() }
            val safePrefix = docName.removeSuffix(".pdf").replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "Document" }
            val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
            val outFile = File(outDir, "Slate_Rec_${safePrefix}_$stamp.mp4")
            tempMp4File = outFile

            val candidates = buildEncoderCandidates(ratio)
            var vEnc: MediaCodec? = null
            var encW = ratio.width
            var encH = ratio.height
            var lastErr: Throwable? = null
            for ((w, h, bitrate) in candidates) {
                val attempt = runCatching {
                    val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
                        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                        setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                        setInteger(MediaFormat.KEY_FRAME_RATE, 30)
                        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                    }
                    MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                        configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    }
                }
                val codec = attempt.getOrNull()
                if (codec != null) {
                    vEnc = codec
                    encW = w
                    encH = h
                    break
                } else {
                    lastErr = attempt.exceptionOrNull()
                }
            }
            if (vEnc == null) throw (lastErr ?: IllegalStateException("No AVC encoder available"))
            val surf = vEnc.createInputSurface()
            vEnc.start()

            videoEncoder = vEnc
            inputSurface = surf
            videoTrackIndex = -1
            audioTrackIndex = -1
            muxerStarted = false
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val audioInitialized = if (withAudio) initNoiseCancelledAudio() else false
            expectAudioTrack = audioInitialized

            activeAccumulatedNs = 0L
            activeSegmentStartNs = System.nanoTime()
            videoFirstRawPtsUs = -1L
            pausedVideoUs = 0L
            videoPauseStartNs = 0L
            lastWrittenVideoPtsUs = -1L
            lastWrittenAudioPtsUs = -1L
            videoNoiseCanceller.reset()
            isPaused = false
            isRecording = true

            startAudioLoop()
            startVideoLoop(encW, encH, snapshotProvider)
            true
        } catch (t: Throwable) {
            cleanupResources()
            false
        }
    }

    fun pause() {
        if (!isRecording || isPaused) return
        val now = System.nanoTime()
        activeAccumulatedNs += (now - activeSegmentStartNs).coerceAtLeast(0L)
        videoPauseStartNs = now
        isPaused = true
    }

    fun resume() {
        if (!isRecording || !isPaused) return
        val now = System.nanoTime()
        if (videoPauseStartNs > 0L) {
            pausedVideoUs += ((now - videoPauseStartNs) / 1000L).coerceAtLeast(0L)
            videoPauseStartNs = 0L
        }
        activeSegmentStartNs = now
        isPaused = false
    }

    suspend fun stopAndSave(docName: String): ClassRecordingOutput = withContext(Dispatchers.IO) {
        isRecording = false
        isPaused = false

        runCatching { renderJob?.join() }
        runCatching { audioJob?.join() }

        runCatching {
            videoEncoder?.signalEndOfInputStream()
        }
        drainVideoEncoder(endOfStream = true)

        if (expectAudioTrack) {
            drainAudioEncoder(endOfStream = true)
        }

        val recorded = tempMp4File
        cleanupResources()

        if (recorded == null || !recorded.exists() || recorded.length() <= 1024L) {
            recorded?.delete()
            return@withContext ClassRecordingOutput.Error("Recording failed or too short")
        }

        val cleanBase = docName.removeSuffix(".pdf").replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "Document" }
        val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        val displayName = "Slate_Rec_${cleanBase}_$stamp.mp4"

        val savedUri = saveVideoToMediaStore(recorded, displayName)
        ClassRecordingOutput.Success(displayName = displayName, contentUri = savedUri, localFile = recorded)
    }

    suspend fun renameSavedRecording(
        output: ClassRecordingOutput.Success,
        newBaseName: String
    ): ClassRecordingOutput.Success = withContext(Dispatchers.IO) {
        val clean = newBaseName.removeSuffix(".mp4").replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        if (clean.isBlank()) return@withContext output
        val finalName = "$clean.mp4"
        var renamedLocal = output.localFile
        runCatching {
            val destLocal = File(output.localFile.parentFile, finalName)
            if (output.localFile.exists() && output.localFile != destLocal) {
                if (output.localFile.renameTo(destLocal)) renamedLocal = destLocal
            }
        }
        val uri = output.contentUri
        if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val cv = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, finalName)
                }
                context.contentResolver.update(uri, cv, null, null)
            }
        } else if (uri != null && uri.scheme == "file") {
            runCatching {
                val oldF = File(uri.path ?: "")
                val newF = File(oldF.parentFile, finalName)
                if (oldF.exists()) oldF.renameTo(newF)
            }
        }
        output.copy(displayName = finalName, localFile = renamedLocal)
    }

    fun cancelDiscard() {
        isRecording = false
        isPaused = false
        runBlocking {
            runCatching { renderJob?.cancel() }
            runCatching { audioJob?.cancel() }
        }
        val f = tempMp4File
        cleanupResources()
        f?.delete()
    }

    @SuppressLint("MissingPermission")
    private fun initNoiseCancelledAudio(): Boolean {
        return runCatching {
            val sampleRate = 44100
            val channelCfg = AudioFormat.CHANNEL_IN_MONO
            val pcmFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelCfg, pcmFormat).coerceAtLeast(4096)

            val source = MediaRecorder.AudioSource.VOICE_COMMUNICATION
            var ar = AudioRecord(source, sampleRate, channelCfg, pcmFormat, minBuf * 2)
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { ar.release() }
                ar = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, channelCfg, pcmFormat, minBuf * 2)
            }
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { ar.release() }
                return false
            }

            val sessionId = ar.audioSessionId
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = runCatching {
                    NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                }.getOrNull()
            }
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = runCatching {
                    AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
                }.getOrNull()
            }
            if (AutomaticGainControl.isAvailable()) {
                autoGain = runCatching {
                    AutomaticGainControl.create(sessionId)?.apply { enabled = true }
                }.getOrNull()
            }

            val aFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            val aEnc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(aFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            ar.startRecording()
            audioRecord = ar
            audioEncoder = aEnc
            true
        }.getOrElse {
            runCatching { noiseSuppressor?.release() }
            runCatching { echoCanceler?.release() }
            runCatching { autoGain?.release() }
            runCatching { audioRecord?.release() }
            runCatching { audioEncoder?.release() }
            noiseSuppressor = null
            echoCanceler = null
            autoGain = null
            audioRecord = null
            audioEncoder = null
            false
        }
    }

    private fun startVideoLoop(
        encWidth: Int,
        encHeight: Int,
        snapshotProvider: () -> ClassCanvasSnapshot?
    ) {
        renderJob = scope.launch {
            val frameIntervalMs = 33L // Smooth ~30 fps
            val backdropPaint = Paint().apply { style = Paint.Style.FILL }
            val pageShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33000000
                style = Paint.Style.FILL
            }
            val pageBasePaint = Paint().apply { style = Paint.Style.FILL }
            val blitPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val fadePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val dividerPaint = Paint().apply {
                color = 0x5594A3B8
                style = Paint.Style.FILL
            }

            var cachedCompositeKey: String? = null
            var cachedCompositeBmp: Bitmap? = null
            var cachedRightKey: String? = null
            var cachedRightBmp: Bitmap? = null

            // Smooth ~260ms directional slide transition across page switches
            var activePrimaryPageId: String? = null
            var lastPrimaryPageIndex = -1
            var transitionDirection = 1
            var prevCompositeBmp: Bitmap? = null
            var transitionStartMs = 0L
            val transitionDurationMs = 260L

            suspend fun buildCompositeBitmap(
                docFile: File,
                pageIndex: Int,
                anns: List<PageAnnotation>,
                bgSpec: PageBackgroundSpec?,
                nightMode: Boolean,
                compW: Int,
                compH: Int
            ): Bitmap {
                val cacheKey = "${docFile.absolutePath}|${docFile.lastModified()}|${docFile.length()}|$pageIndex|$nightMode"
                val baseBmp = pageCache.get(cacheKey)?.takeIf { !it.isRecycled } ?: run {
                    val targetW = kotlin.math.max(1920, encWidth).coerceAtMost(2400)
                    val fetched = renderCache.renderPage(docFile, pageIndex, targetW, nightMode)
                    if (fetched != null) pageCache.put(cacheKey, fetched)
                    fetched
                }
                val comp = Bitmap.createBitmap(compW.coerceAtLeast(64), compH.coerceAtLeast(64), Bitmap.Config.ARGB_8888)
                val cc = Canvas(comp)
                val fw = comp.width.toFloat()
                val fh = comp.height.toFloat()
                pageBasePaint.color = if (nightMode) 0xFF121212.toInt() else Color.WHITE
                cc.drawRect(0f, 0f, fw, fh, pageBasePaint)
                if (baseBmp != null && !baseBmp.isRecycled) {
                    cc.drawBitmap(baseBmp, null, RectF(0f, 0f, fw, fh), blitPaint)
                }
                if (bgSpec != null && bgSpec.kind != PageBackgroundKind.NONE) {
                    PdfDocumentEngine.drawBackgroundSpecOnCanvas(
                        context = context,
                        canvas = cc,
                        w = fw,
                        h = fh,
                        spec = bgSpec,
                        nightMode = nightMode
                    )
                }
                val pageAnns = anns.filter { it.pageIndex == pageIndex }
                if (pageAnns.isNotEmpty()) {
                    PdfDocumentEngine.drawAnnotationsOnAndroidCanvas(
                        context = context,
                        canvas = cc,
                        w = fw,
                        h = fh,
                        anns = pageAnns,
                        nightMode = nightMode
                    )
                }
                return comp
            }

            fun fitRectInBox(boxLeft: Float, boxTop: Float, boxW: Float, boxH: Float, aspect: Float, pad: Float): RectF {
                val availW = (boxW - pad * 2f).coerceAtLeast(64f)
                val availH = (boxH - pad * 2f).coerceAtLeast(64f)
                val pw: Float
                val ph: Float
                if (availW / availH > aspect) {
                    ph = availH
                    pw = ph * aspect
                } else {
                    pw = availW
                    ph = pw / aspect
                }
                val left = boxLeft + (boxW - pw) * 0.5f
                val top = boxTop + (boxH - ph) * 0.5f
                return RectF(left, top, left + pw, top + ph)
            }

            try {
                while (isActive && isRecording) {
                    val loopStart = System.currentTimeMillis()
                    if (!isPaused) {
                        val snap = snapshotProvider()
                        val surf = inputSurface
                        if (snap != null && surf != null && surf.isValid) {
                            val cw = encWidth.toFloat()
                            val ch = encHeight.toFloat()
                            val splitPane = snap.splitSecondPane
                            val isSplit = splitPane != null

                            val primaryBoxW = if (isSplit) (cw * 0.5f - 2f) else cw
                            val aspect = snap.pageAspectRatio.coerceIn(0.35f, 3.0f)
                            val pad = if (!isSplit && abs((cw / ch) - aspect) < 0.06f) 0f else 12f
                            val primaryRect = fitRectInBox(0f, 0f, primaryBoxW, ch, aspect, pad)
                            val pageW = primaryRect.width()
                            val pageH = primaryRect.height()

                            val nextPrimaryPageId = "${snap.docFile.absolutePath}|${snap.pageIndex}|$isSplit"
                            if (activePrimaryPageId != null && activePrimaryPageId != nextPrimaryPageId) {
                                cachedCompositeBmp?.takeIf { !it.isRecycled }?.let { prev ->
                                    prevCompositeBmp?.recycle()
                                    prevCompositeBmp = prev
                                    cachedCompositeBmp = null
                                    cachedCompositeKey = null
                                    transitionDirection = if (snap.pageIndex >= lastPrimaryPageIndex) 1 else -1
                                    transitionStartMs = System.currentTimeMillis()
                                }
                            }
                            activePrimaryPageId = nextPrimaryPageId
                            lastPrimaryPageIndex = snap.pageIndex

                            val pageAnns = snap.annotations.filter { it.pageIndex == snap.pageIndex }
                            val cacheBaseKey = "${snap.docFile.absolutePath}|${snap.docFile.lastModified()}|${snap.docFile.length()}|${snap.pageIndex}|${snap.nightMode}"
                            val compositeKey = "$cacheBaseKey|${pageAnns.hashCode()}|${snap.pageBackground.hashCode()}|${pageW.toInt()}x${pageH.toInt()}"
                            if (compositeKey != cachedCompositeKey || cachedCompositeBmp == null || cachedCompositeBmp?.isRecycled == true) {
                                val comp = buildCompositeBitmap(
                                    docFile = snap.docFile,
                                    pageIndex = snap.pageIndex,
                                    anns = snap.annotations,
                                    bgSpec = snap.pageBackground,
                                    nightMode = snap.nightMode,
                                    compW = pageW.toInt(),
                                    compH = pageH.toInt()
                                )
                                cachedCompositeBmp?.recycle()
                                cachedCompositeBmp = comp
                                cachedCompositeKey = compositeKey
                            }

                            var rightRect: RectF? = null
                            if (splitPane != null) {
                                val rBoxLeft = cw * 0.5f + 2f
                                val rBoxW = cw - rBoxLeft
                                val rAspect = splitPane.pageAspectRatio.coerceIn(0.35f, 3.0f)
                                val rRect = fitRectInBox(rBoxLeft, 0f, rBoxW, ch, rAspect, 12f)
                                rightRect = rRect
                                val rAnns = splitPane.annotations.filter { it.pageIndex == splitPane.pageIndex }
                                val rKey = "${splitPane.docFile.absolutePath}|${splitPane.docFile.lastModified()}|${splitPane.docFile.length()}|${splitPane.pageIndex}|${splitPane.nightMode}|${rAnns.hashCode()}|${splitPane.pageBackground.hashCode()}|${rRect.width().toInt()}x${rRect.height().toInt()}"
                                if (rKey != cachedRightKey || cachedRightBmp == null || cachedRightBmp?.isRecycled == true) {
                                    val rComp = buildCompositeBitmap(
                                        docFile = splitPane.docFile,
                                        pageIndex = splitPane.pageIndex,
                                        anns = splitPane.annotations,
                                        bgSpec = splitPane.pageBackground,
                                        nightMode = splitPane.nightMode,
                                        compW = rRect.width().toInt(),
                                        compH = rRect.height().toInt()
                                    )
                                    cachedRightBmp?.recycle()
                                    cachedRightBmp = rComp
                                    cachedRightKey = rKey
                                }
                            } else {
                                cachedRightBmp?.recycle()
                                cachedRightBmp = null
                                cachedRightKey = null
                            }

                            var canvas: Canvas? = null
                            try {
                                canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    surf.lockHardwareCanvas()
                                } else {
                                    surf.lockCanvas(null)
                                }
                            } catch (_: Throwable) {
                                canvas = runCatching { surf.lockCanvas(null) }.getOrNull()
                            }

                            if (canvas != null) {
                                try {
                                    if (pad > 0f || isSplit) {
                                        backdropPaint.color = if (snap.nightMode) 0xFF0B1120.toInt() else 0xFF1E293B.toInt()
                                        canvas.drawRect(0f, 0f, cw, ch, backdropPaint)
                                        canvas.drawRoundRect(
                                            RectF(primaryRect.left + 4f, primaryRect.top + 6f, primaryRect.right + 4f, primaryRect.bottom + 6f),
                                            8f, 8f, pageShadowPaint
                                        )
                                        rightRect?.let { rr ->
                                            canvas.drawRoundRect(
                                                RectF(rr.left + 4f, rr.top + 6f, rr.right + 4f, rr.bottom + 6f),
                                                8f, 8f, pageShadowPaint
                                            )
                                        }
                                    }

                                    // Compute cubic ease-out directional slide progress if transitioning pages
                                    val prevBmp = prevCompositeBmp?.takeIf { !it.isRecycled }
                                    val elapsedTrans = (System.currentTimeMillis() - transitionStartMs).coerceAtLeast(0L)
                                    val inTransition = prevBmp != null && elapsedTrans < transitionDurationMs
                                    val slideProgress = if (inTransition) {
                                        val u = (elapsedTrans.toFloat() / transitionDurationMs.toFloat()).coerceIn(0f, 1f)
                                        val inv = 1f - u
                                        1f - inv * inv * inv
                                    } else {
                                        if (prevBmp != null) {
                                            prevCompositeBmp?.recycle()
                                            prevCompositeBmp = null
                                        }
                                        1f
                                    }

                                    canvas.save()
                                    canvas.clipRect(primaryRect)
                                    canvas.translate(primaryRect.left, primaryRect.top)

                                    if (inTransition && prevBmp != null) {
                                        val outDx = -transitionDirection * slideProgress * pageW
                                        val inDx = transitionDirection * (1f - slideProgress) * pageW
                                        canvas.drawBitmap(prevBmp, null, RectF(outDx, 0f, outDx + pageW, pageH), blitPaint)
                                        cachedCompositeBmp?.takeIf { !it.isRecycled }?.let { comp ->
                                            canvas.drawBitmap(comp, inDx, 0f, blitPaint)
                                        }
                                    } else {
                                        cachedCompositeBmp?.takeIf { !it.isRecycled }?.let { comp ->
                                            canvas.drawBitmap(comp, 0f, 0f, blitPaint)
                                        }
                                    }

                                    val liveStroke = snap.activeStroke
                                    if (liveStroke != null && liveStroke.pageIndex == snap.pageIndex) {
                                        PdfDocumentEngine.drawAnnotationsOnAndroidCanvas(
                                            context = context,
                                            canvas = canvas,
                                            w = pageW,
                                            h = pageH,
                                            anns = listOf(liveStroke),
                                            nightMode = snap.nightMode
                                        )
                                    }
                                    canvas.restore()

                                    // Right split pane rendering (#34)
                                    if (splitPane != null && rightRect != null) {
                                        canvas.drawRect(cw * 0.5f - 1.5f, 0f, cw * 0.5f + 1.5f, ch, dividerPaint)
                                        canvas.save()
                                        canvas.clipRect(rightRect)
                                        canvas.translate(rightRect.left, rightRect.top)
                                        cachedRightBmp?.takeIf { !it.isRecycled }?.let { rComp ->
                                            canvas.drawBitmap(rComp, 0f, 0f, blitPaint)
                                        }
                                        val rLive = splitPane.activeStroke
                                        if (rLive != null && rLive.pageIndex == splitPane.pageIndex) {
                                            PdfDocumentEngine.drawAnnotationsOnAndroidCanvas(
                                                context = context,
                                                canvas = canvas,
                                                w = rightRect.width(),
                                                h = rightRect.height(),
                                                anns = listOf(rLive),
                                                nightMode = splitPane.nightMode
                                            )
                                        }
                                        canvas.restore()
                                    }
                                } finally {
                                    runCatching { surf.unlockCanvasAndPost(canvas) }
                                }
                            }
                        }
                        drainVideoEncoder(endOfStream = false)
                    }
                    val spent = System.currentTimeMillis() - loopStart
                    val sleepMs = (frameIntervalMs - spent).coerceAtLeast(4L)
                    delay(sleepMs)
                }
            } finally {
                cachedCompositeBmp?.recycle()
                cachedRightBmp?.recycle()
                prevCompositeBmp?.recycle()
            }
        }
    }

    private fun startAudioLoop() {
        val ar = audioRecord ?: return
        val aEnc = audioEncoder ?: return
        audioJob = scope.launch(Dispatchers.IO) {
            val pcmBuf = ShortArray(1024)
            val byteBuf = ByteArray(pcmBuf.size * 2)
            while (isActive && isRecording) {
                val readSamples = ar.read(pcmBuf, 0, pcmBuf.size)
                if (readSamples > 0) {
                    if (isPaused) {
                        drainAudioEncoder(endOfStream = false)
                        continue
                    }
                    videoNoiseCanceller.processPcm(pcmBuf, readSamples)
                    for (i in 0 until readSamples) {
                        val s = pcmBuf[i].toInt()
                        byteBuf[i * 2] = (s and 0xFF).toByte()
                        byteBuf[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                    }
                    val inIdx = runCatching { aEnc.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
                    if (inIdx >= 0) {
                        val buf = aEnc.getInputBuffer(inIdx)
                        if (buf != null) {
                            buf.clear()
                            val toWrite = min(buf.remaining(), readSamples * 2)
                            buf.put(byteBuf, 0, toWrite)
                            aEnc.queueInputBuffer(inIdx, 0, toWrite, currentRecordingPtsUs(), 0)
                        }
                    }
                    drainAudioEncoder(endOfStream = false)
                }
            }
            val eosIdx = runCatching { aEnc.dequeueInputBuffer(20_000L) }.getOrDefault(-1)
            if (eosIdx >= 0) {
                aEnc.queueInputBuffer(eosIdx, 0, 0, currentRecordingPtsUs(), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
        }
    }

    private fun drainVideoEncoder(endOfStream: Boolean) {
        val vEnc = videoEncoder ?: return
        drainEncoder(
            codec = vEnc,
            isVideo = true,
            endOfStream = endOfStream
        )
    }

    private fun drainAudioEncoder(endOfStream: Boolean) {
        val aEnc = audioEncoder ?: return
        drainEncoder(
            codec = aEnc,
            isVideo = false,
            endOfStream = endOfStream
        )
    }

    private fun drainEncoder(
        codec: MediaCodec,
        isVideo: Boolean,
        endOfStream: Boolean
    ) {
        val info = MediaCodec.BufferInfo()
        val timeoutUs = if (endOfStream) 10_000L else 0L
        while (true) {
            val outIdx = runCatching { codec.dequeueOutputBuffer(info, timeoutUs) }.getOrDefault(MediaCodec.INFO_TRY_AGAIN_LATER)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                    else break
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    synchronized(muxerLock) {
                        val m = muxer ?: return
                        if (!muxerStarted) {
                            val idx = m.addTrack(codec.outputFormat)
                            if (isVideo) videoTrackIndex = idx else audioTrackIndex = idx
                            val ready = videoTrackIndex >= 0 && (!expectAudioTrack || audioTrackIndex >= 0)
                            if (ready) {
                                m.start()
                                muxerStarted = true
                            }
                        }
                    }
                }
                outIdx >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outIdx)
                    if (encodedData != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        synchronized(muxerLock) {
                            if (muxerStarted) {
                                val track = if (isVideo) videoTrackIndex else audioTrackIndex
                                if (track >= 0) {
                                    if (isVideo) {
                                        if (videoFirstRawPtsUs < 0L) {
                                            videoFirstRawPtsUs = info.presentationTimeUs
                                        }
                                        val rebased = (info.presentationTimeUs - videoFirstRawPtsUs - pausedVideoUs).coerceAtLeast(0L)
                                        val mono = if (lastWrittenVideoPtsUs < 0L) rebased else kotlin.math.max(lastWrittenVideoPtsUs + 1000L, rebased)
                                        lastWrittenVideoPtsUs = mono
                                        info.presentationTimeUs = mono
                                    } else {
                                        val rawAudio = info.presentationTimeUs.coerceAtLeast(0L)
                                        val mono = if (lastWrittenAudioPtsUs < 0L) rawAudio else kotlin.math.max(lastWrittenAudioPtsUs + 1L, rawAudio)
                                        lastWrittenAudioPtsUs = mono
                                        info.presentationTimeUs = mono
                                    }
                                    encodedData.position(info.offset)
                                    encodedData.limit(info.offset + info.size)
                                    runCatching { muxer?.writeSampleData(track, encodedData, info) }
                                }
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }

    private fun saveVideoToMediaStore(sourceFile: File, displayName: String): Uri? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/SLATE")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { inp -> inp.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                val moviesDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                    "SLATE"
                ).apply { mkdirs() }
                val dest = File(moviesDir, displayName)
                sourceFile.copyTo(dest, overwrite = true)
                Uri.fromFile(dest)
            }
        }.getOrNull()
    }

    private fun cleanupResources() {
        pageCache.evictAll()
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        runCatching { noiseSuppressor?.release() }
        runCatching { echoCanceler?.release() }
        runCatching { autoGain?.release() }
        runCatching { videoEncoder?.stop() }
        runCatching { videoEncoder?.release() }
        runCatching { audioEncoder?.stop() }
        runCatching { audioEncoder?.release() }
        runCatching { inputSurface?.release() }
        synchronized(muxerLock) {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            muxerStarted = false
            muxer = null
        }
        audioRecord = null
        noiseSuppressor = null
        echoCanceler = null
        autoGain = null
        videoEncoder = null
        audioEncoder = null
        inputSurface = null
    }
}

/**
 * Reusable AAC Voice Note Recorder using VOICE_COMMUNICATION + hardware NoiseSuppressor
 * & AcousticEchoCanceler + adaptive background noise gate, producing crisp `.m4a` files.
 */
class NoiseCancelledVoiceRecorder(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.IO)

    @Volatile private var recording = false
    @Volatile private var paused = false
    @Volatile var currentAmplitudeNorm: Float = 0.15f
        private set

    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var autoGain: AutomaticGainControl? = null
    private var aacCodec: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private var trackIdx = -1
    private var muxerStarted = false
    private var recordJob: Job? = null
    private var fallbackMr: MediaRecorder? = null
    private var startNs = 0L
    private var accumulatedNs = 0L
    private val voiceNoiseCanceller = VoiceNoiseCanceller()

    @SuppressLint("MissingPermission")
    fun start(outputFile: File): Boolean {
        stop()
        val okHardware = runCatching {
            val sr = 44100
            val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
            var ar = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { ar.release() }
                ar = AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
            }
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { ar.release() }
                return@runCatching false
            }
            val sid = ar.audioSessionId
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = runCatching { NoiseSuppressor.create(sid)?.apply { enabled = true } }.getOrNull()
            }
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = runCatching { AcousticEchoCanceler.create(sid)?.apply { enabled = true } }.getOrNull()
            }
            if (AutomaticGainControl.isAvailable()) {
                autoGain = runCatching { AutomaticGainControl.create(sid)?.apply { enabled = true } }.getOrNull()
            }

            val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sr, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            val m = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            ar.startRecording()
            audioRecord = ar
            aacCodec = codec
            muxer = m
            trackIdx = -1
            muxerStarted = false
            accumulatedNs = 0L
            startNs = System.nanoTime()
            paused = false
            recording = true
            voiceNoiseCanceller.reset()

            recordJob = scope.launch {
                val pcm = ShortArray(1024)
                val bytes = ByteArray(pcm.size * 2)
                while (isActive && recording) {
                    val read = ar.read(pcm, 0, pcm.size)
                    if (read > 0) {
                        if (paused) {
                            currentAmplitudeNorm = 0.12f
                            drain(codec, false)
                            continue
                        }
                        val rms = voiceNoiseCanceller.processPcm(pcm, read)
                        currentAmplitudeNorm = (rms / 7500f).coerceIn(0.12f, 1f)
                        for (i in 0 until read) {
                            val v = pcm[i].toInt()
                            bytes[i * 2] = (v and 0xFF).toByte()
                            bytes[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
                        }
                        val idx = runCatching { codec.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
                        if (idx >= 0) {
                            codec.getInputBuffer(idx)?.let { b ->
                                b.clear()
                                val n = min(b.remaining(), read * 2)
                                b.put(bytes, 0, n)
                                val ptsUs = ((accumulatedNs + (System.nanoTime() - startNs).coerceAtLeast(0L)) / 1000L)
                                codec.queueInputBuffer(idx, 0, n, ptsUs, 0)
                            }
                        }
                        drain(codec, false)
                    }
                }
                val eosIdx = runCatching { codec.dequeueInputBuffer(20_000L) }.getOrDefault(-1)
                if (eosIdx >= 0) {
                    val ptsUs = (accumulatedNs / 1000L)
                    codec.queueInputBuffer(eosIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                }
                drain(codec, true)
            }
            true
        }.getOrDefault(false)

        if (okHardware) return true

        // Clean fallback to MediaRecorder(VOICE_COMMUNICATION)
        releaseHardware()
        return runCatching {
            @Suppress("DEPRECATION")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
            mr.setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(96000)
            mr.setOutputFile(outputFile.absolutePath)
            mr.prepare()
            mr.start()
            fallbackMr = mr
            recording = true
            paused = false
            true
        }.getOrDefault(false)
    }

    fun pause() {
        if (!recording || paused) return
        paused = true
        accumulatedNs += (System.nanoTime() - startNs).coerceAtLeast(0L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { fallbackMr?.pause() }
        }
    }

    fun resume() {
        if (!recording || !paused) return
        startNs = System.nanoTime()
        paused = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { fallbackMr?.resume() }
        }
    }

    fun pollAmplitudeNorm(): Float {
        fallbackMr?.let { mr ->
            return runCatching { (mr.maxAmplitude / 18000f).coerceIn(0.12f, 1f) }.getOrDefault(0.25f)
        }
        return currentAmplitudeNorm
    }

    fun stop() {
        recording = false
        paused = false
        runBlocking {
            runCatching { recordJob?.join() }
        }
        recordJob = null
        releaseHardware()
        runCatching { fallbackMr?.stop() }
        runCatching { fallbackMr?.release() }
        fallbackMr = null
    }

    private fun drain(codec: MediaCodec, eos: Boolean) {
        val info = MediaCodec.BufferInfo()
        val waitUs = if (eos) 10_000L else 0L
        while (true) {
            val outIdx = runCatching { codec.dequeueOutputBuffer(info, waitUs) }.getOrDefault(MediaCodec.INFO_TRY_AGAIN_LATER)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        muxer?.let { m ->
                            trackIdx = m.addTrack(codec.outputFormat)
                            m.start()
                            muxerStarted = true
                        }
                    }
                }
                outIdx >= 0 -> {
                    val buf = codec.getOutputBuffer(outIdx)
                    if (buf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted && trackIdx >= 0) {
                        buf.position(info.offset)
                        buf.limit(info.offset + info.size)
                        runCatching { muxer?.writeSampleData(trackIdx, buf, info) }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }

    private fun releaseHardware() {
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        runCatching { noiseSuppressor?.release() }
        runCatching { echoCanceler?.release() }
        runCatching { autoGain?.release() }
        runCatching { aacCodec?.stop() }
        runCatching { aacCodec?.release() }
        if (muxerStarted) runCatching { muxer?.stop() }
        runCatching { muxer?.release() }
        audioRecord = null
        noiseSuppressor = null
        echoCanceler = null
        autoGain = null
        aacCodec = null
        muxer = null
        muxerStarted = false
        trackIdx = -1
    }
}

/**
 * Stateful adaptive speech enhancer:
 * 1) 1st-order ~95Hz High-Pass Filter eliminating low-frequency rumble, wind & AC hum.
 * 2) Minimum-tracking adaptive ambient noise floor estimator.
 * 3) Smooth-knee spectral noise expander with fast speech attack and gentle release.
 */
private class VoiceNoiseCanceller(sampleRateHz: Int = 44100) {
    private val hpAlpha = (sampleRateHz / (sampleRateHz + 2.0 * Math.PI * 95.0)).toFloat().coerceIn(0.95f, 0.995f)
    private var prevIn = 0f
    private var prevOut = 0f
    private var noiseFloorRms = 140f
    private var smoothedGain = 1f

    fun reset() {
        prevIn = 0f
        prevOut = 0f
        noiseFloorRms = 140f
        smoothedGain = 1f
    }

    fun processPcm(pcm: ShortArray, count: Int): Float {
        if (count <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until count) {
            val x = pcm[i].toFloat()
            val y = hpAlpha * (prevOut + x - prevIn)
            prevIn = x
            prevOut = y
            pcm[i] = y.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            sumSq += (y * y).toDouble()
        }
        val rms = sqrt(sumSq / count).toFloat()

        // Track ambient noise floor adaptively (tracks down rapidly in silences, up slowly)
        if (rms < noiseFloorRms) {
            noiseFloorRms = (noiseFloorRms * 0.90f + rms * 0.10f).coerceIn(40f, 850f)
        } else if (rms < noiseFloorRms * 2.2f) {
            noiseFloorRms = (noiseFloorRms * 0.992f + rms * 0.008f).coerceIn(40f, 850f)
        }

        val openThresh = (noiseFloorRms * 2.25f).coerceIn(130f, 1600f)
        val closeThresh = (noiseFloorRms * 1.15f).coerceIn(65f, 900f)
        val targetGain = when {
            rms >= openThresh -> 1f
            rms <= closeThresh -> 0.06f
            else -> {
                val t = ((rms - closeThresh) / (openThresh - closeThresh)).coerceIn(0f, 1f)
                0.06f + 0.94f * (t * t)
            }
        }
        val coeff = if (targetGain > smoothedGain) 0.42f else 0.10f
        smoothedGain += (targetGain - smoothedGain) * coeff

        if (smoothedGain < 0.995f) {
            val g = smoothedGain
            for (i in 0 until count) {
                pcm[i] = (pcm[i] * g).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return rms
    }
}
