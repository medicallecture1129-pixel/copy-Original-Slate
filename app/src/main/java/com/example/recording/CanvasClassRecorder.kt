package com.example.recording

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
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
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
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

enum class RecordingQualityPreset(
    val label: String,
    val hdBitrate: Int,
    val qhdBitrate: Int
) {
    HIGH("High Quality", 11_000_000, 14_000_000),
    BALANCED("Balanced", 6_500_000, 9_500_000),
    DATA_SAVER("Compact Size", 3_200_000, 4_800_000)
}

enum class RecordingVideoCodec(val label: String, val mimeType: String) {
    AVC("H.264 (Universal)", MediaFormat.MIMETYPE_VIDEO_AVC),
    HEVC("H.265 / HEVC", MediaFormat.MIMETYPE_VIDEO_HEVC)
}

enum class RecordingCameraMode(val labelEn: String, val labelBn: String) {
    FULL_PAGE("Full Page", "সম্পূর্ণ পেজ"),
    FOLLOW_ZOOM("Follow Zoom", "জুম ফলো")
}

data class RecordingConfig(
    val aspectRatio: RecordingAspectRatio = RecordingAspectRatio.RATIO_16_9,
    val audioSource: RecordingAudioSourceOption = RecordingAudioSourceOption.INTERNAL_MIC,
    val facecamSource: FacecamSourceOption = FacecamSourceOption.NONE,
    val pipCorner: PipCorner = PipCorner.BOTTOM_RIGHT,
    val pipShape: PipShape = PipShape.CIRCLE,
    val pipSizeFraction: Float = 0.21f,
    val fps: Int = 30,
    val quality: RecordingQualityPreset = RecordingQualityPreset.BALANCED,
    val codec: RecordingVideoCodec = RecordingVideoCodec.AVC,
    val cameraMode: RecordingCameraMode = RecordingCameraMode.FULL_PAGE,
    val captureLaserAndSpotlight: Boolean = true,
    val countdownSec: Int = 0,
    val watermarkText: String = "",
    val introCardEnabled: Boolean = false,
    val autoChaptersEnabled: Boolean = true,
    val syncOffsetMs: Long = 0L,
    val remoteHostIp: String = "",
    val teleprompterEnabled: Boolean = false,
    val teleprompterText: String = "",
    val cleanRecordHideUi: Boolean = false,
    val initialMicGain: Float = 1.0f
) {
    val withAudio: Boolean get() = audioSource != RecordingAudioSourceOption.NONE
}

data class RecordingLaserPoint(val nx: Float, val ny: Float, val timeMs: Long)
data class RecordingLaserStroke(val points: List<RecordingLaserPoint>)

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
    val splitSecondPane: ClassSplitPaneSnapshot? = null,
    val zoomScale: Float = 1f,
    val panNormX: Float = 0f,
    val panNormY: Float = 0f,
    val laserStrokes: List<RecordingLaserStroke> = emptyList(),
    val laserColorArgb: Int = 0xFFEF4444.toInt(),
    val laserWidth: Float = 6f,
    val laserPointOnly: Boolean = false,
    val laserBlink: Boolean = true,
    val spotlightShadeFrac: Float? = null
)

sealed interface ClassRecordingOutput {
    data class Success(
        val displayName: String,
        val contentUri: Uri?,
        val localFile: File,
        val chaptersText: String = "",
        val chaptersUri: Uri? = null,
        val srtUri: Uri? = null,
        val durationSec: Long = 0L
    ) : ClassRecordingOutput

    data class Error(val message: String) : ClassRecordingOutput
}

/**
 * Records a clean, configurable video of the document canvas & annotations
 * (supporting Full-Page or Zoom-Follow, Laser Pointer & Spotlight capture,
 * Facecam/USB/Remote PiP overlay, Watermark, 2s Intro Card, Auto Chapters,
 * 30/60 FPS, H.264/HEVC, and Pen-to-AV 0ms sync calibration),
 * muxed with Noise-Cancelled Internal, USB/Wired, or Remote Device audio.
 */
class CanvasClassRecorder(
    private val context: Context,
    private val renderCache: PdfRenderCache
) {
    private val scope = CoroutineScope(Dispatchers.Default)

    @Volatile private var isRecording = false
    @Volatile private var isPaused = false
    @Volatile var isMicMuted = false
        private set
    @Volatile var currentMicLevelNorm: Float = 0f
        private set
    @Volatile var dynamicSyncOffsetMs: Long = 0L
        private set
    @Volatile var liveMicGain: Float = 1.0f
        private set
    @Volatile var livePipEnabled: Boolean = true
        private set
    @Volatile var livePipCornerOverride: PipCorner? = null
        private set

    private var activeConfig: RecordingConfig = RecordingConfig()
    private var activeDocName: String = "Document"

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
    private val audioEosQueued = AtomicBoolean(false)

    private class PendingMuxSample(
        val isVideo: Boolean,
        val data: ByteBuffer,
        val flags: Int,
        val rawPtsUs: Long
    )
    private val pendingSamples = ArrayList<PendingMuxSample>(64)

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

    // Auto + manual chapters list: (elapsedActiveSec, title)
    private val chaptersLock = Any()
    private val chapters = mutableListOf<Pair<Long, String>>()
    private var lastChapterPageIndex = -1

    fun setMicMuted(muted: Boolean) {
        isMicMuted = muted
        if (muted) currentMicLevelNorm = 0f
    }

    fun setSyncOffsetMs(offsetMs: Long) {
        dynamicSyncOffsetMs = offsetMs.coerceIn(0L, 400L)
    }

    fun setMicGain(gain: Float) {
        liveMicGain = gain.coerceIn(0.5f, 2.0f)
    }

    fun setLivePipEnabled(enabled: Boolean) {
        livePipEnabled = enabled
    }

    fun setLivePipCorner(corner: PipCorner) {
        livePipCornerOverride = corner
    }

    fun addChapterMarker(label: String) {
        if (!isRecording) return
        val sec = (currentRecordingPtsUs() / 1_000_000L).coerceAtLeast(0L)
        val clean = label.trim().ifBlank { "Bookmark" }
        synchronized(chaptersLock) {
            if (chapters.lastOrNull()?.let { it.first == sec && it.second == clean } != true) {
                chapters.add(sec to clean)
            }
        }
    }

    private fun currentRecordingPtsUs(): Long {
        val elapsedNs = activeAccumulatedNs + if (isPaused) 0L else (System.nanoTime() - activeSegmentStartNs).coerceAtLeast(0L)
        return (elapsedNs / 1000L).coerceAtLeast(0L)
    }

    private fun buildEncoderCandidates(config: RecordingConfig): List<Triple<Int, Int, Int>> {
        val ratio = config.aspectRatio
        val raw = mutableListOf<Triple<Int, Int, Int>>()
        val isQhd = ratio.width >= 2400 || ratio.height >= 2400
        val fpsMul = if (config.fps >= 50) 1.35f else 1f
        val targetBitrate = ((if (isQhd) config.quality.qhdBitrate else config.quality.hdBitrate) * fpsMul).toInt()
        raw.add(Triple(ratio.width, ratio.height, targetBitrate))
        when (ratio) {
            RecordingAspectRatio.RATIO_16_9_QHD -> {
                raw.add(Triple(1920, 1080, (config.quality.hdBitrate * fpsMul).toInt()))
                raw.add(Triple(1280, 720, 5_000_000))
            }
            RecordingAspectRatio.RATIO_16_9 -> raw.add(Triple(1280, 720, 5_000_000))
            RecordingAspectRatio.RATIO_9_16 -> raw.add(Triple(720, 1280, 5_000_000))
            RecordingAspectRatio.RATIO_4_3 -> raw.add(Triple(1024, 768, 5_000_000))
            RecordingAspectRatio.RATIO_1_1 -> raw.add(Triple(720, 720, 5_000_000))
        }
        val mime = config.codec.mimeType
        val capsList = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
                .filter { it.isEncoder && it.supportedTypes.any { t -> t.equals(mime, ignoreCase = true) } }
                .mapNotNull { runCatching { it.getCapabilitiesForType(mime).videoCapabilities }.getOrNull() }
        }.getOrDefault(emptyList())
        val supportedFirst = if (capsList.isNotEmpty()) {
            raw.filter { (w, h, _) -> capsList.any { caps -> caps.isSizeSupported(w, h) } } +
                raw.filterNot { (w, h, _) -> capsList.any { caps -> caps.isSizeSupported(w, h) } }
        } else raw
        return supportedFirst.distinctBy { it.first to it.second }
    }

    fun start(
        ratio: RecordingAspectRatio,
        withAudio: Boolean,
        docName: String,
        snapshotProvider: () -> ClassCanvasSnapshot?
    ): Boolean {
        val cfg = RecordingConfig(
            aspectRatio = ratio,
            audioSource = if (withAudio) RecordingAudioSourceOption.INTERNAL_MIC else RecordingAudioSourceOption.NONE
        )
        return startWithConfig(cfg, docName, snapshotProvider)
    }

    fun startWithConfig(
        config: RecordingConfig,
        docName: String,
        snapshotProvider: () -> ClassCanvasSnapshot?,
        pipBitmapProvider: (() -> Bitmap?)? = null,
        remoteReceiver: RemoteCamMicReceiver? = null
    ): Boolean {
        if (isRecording) return false
        return try {
            activeConfig = config
            activeDocName = docName.removeSuffix(".pdf").ifBlank { "Document" }
            // Foreground service so mic/camera recording survives background /
            // screen-off. Must be started while the app is in the foreground
            // (user just tapped record). Best-effort: failure never blocks recording.
            val fgsWithMic = config.audioSource == RecordingAudioSourceOption.INTERNAL_MIC ||
                config.audioSource == RecordingAudioSourceOption.USB_WIRED_MIC
            val fgsWithCamera = config.facecamSource == FacecamSourceOption.FRONT ||
                config.facecamSource == FacecamSourceOption.BACK ||
                config.facecamSource == FacecamSourceOption.USB_EXTERNAL
            if (fgsWithMic || fgsWithCamera) {
                RecordingForegroundService.start(context, fgsWithMic, fgsWithCamera, activeDocName)
            }
            isMicMuted = false
            currentMicLevelNorm = 0f
            dynamicSyncOffsetMs = config.syncOffsetMs.coerceIn(0L, 400L)
            liveMicGain = config.initialMicGain.coerceIn(0.5f, 2.0f)
            livePipEnabled = true
            livePipCornerOverride = null
            synchronized(chaptersLock) {
                chapters.clear()
                lastChapterPageIndex = -1
            }

            val outDir = File(context.cacheDir, "recordings").apply { mkdirs() }
            val safePrefix = activeDocName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "Document" }
            val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
            val outFile = File(outDir, "Slate_Rec_${safePrefix}_$stamp.mp4")
            tempMp4File = outFile

            val fps = config.fps.coerceIn(24, 60)
            val mimeOrder = if (config.codec == RecordingVideoCodec.HEVC) {
                listOf(MediaFormat.MIMETYPE_VIDEO_HEVC, MediaFormat.MIMETYPE_VIDEO_AVC)
            } else {
                listOf(MediaFormat.MIMETYPE_VIDEO_AVC)
            }
            val candidates = buildEncoderCandidates(config)
            var vEnc: MediaCodec? = null
            var surf: Surface? = null
            var encW = config.aspectRatio.width and 1.inv()
            var encH = config.aspectRatio.height and 1.inv()
            var lastErr: Throwable? = null

            outer@ for (mime in mimeOrder) {
                val fpsTries = if (fps > 30) listOf(fps, 30) else listOf(fps)
                for (tryFps in fpsTries) {
                    for ((rawW, rawH, bitrate) in candidates) {
                        val w = (rawW and 1.inv()).coerceAtLeast(320)
                        val h = (rawH and 1.inv()).coerceAtLeast(320)
                        var candidateCodec: MediaCodec? = null
                        var candidateSurf: Surface? = null
                        val attempt = runCatching {
                            val fmt = MediaFormat.createVideoFormat(mime, w, h).apply {
                                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                                setInteger(MediaFormat.KEY_FRAME_RATE, tryFps)
                                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                            }
                            candidateCodec = MediaCodec.createEncoderByType(mime)
                            candidateCodec!!.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                            candidateSurf = candidateCodec!!.createInputSurface()
                            candidateCodec!!.start()
                        }
                        if (attempt.isSuccess && candidateCodec != null && candidateSurf != null) {
                            vEnc = candidateCodec
                            surf = candidateSurf
                            encW = w
                            encH = h
                            break@outer
                        } else {
                            lastErr = attempt.exceptionOrNull()
                            runCatching { candidateSurf?.release() }
                            runCatching { candidateCodec?.stop() }
                            runCatching { candidateCodec?.release() }
                        }
                    }
                }
            }
            if (vEnc == null || surf == null) throw (lastErr ?: IllegalStateException("No video encoder available"))

            videoEncoder = vEnc
            inputSurface = surf
            videoTrackIndex = -1
            audioTrackIndex = -1
            muxerStarted = false
            audioEosQueued.set(false)
            synchronized(muxerLock) {
                pendingSamples.clear()
            }
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val audioInitialized = when (config.audioSource) {
                RecordingAudioSourceOption.NONE -> false
                RecordingAudioSourceOption.REMOTE_DEVICE_MIC -> initRemoteAudioEncoder(remoteReceiver)
                RecordingAudioSourceOption.USB_WIRED_MIC -> initNoiseCancelledAudio(preferExternal = true)
                RecordingAudioSourceOption.INTERNAL_MIC -> initNoiseCancelledAudio(preferExternal = false)
            }
            expectAudioTrack = audioInitialized
            if (audioInitialized) {
                primeAudioEncoderFormat()
            }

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

            if (audioInitialized) {
                if (config.audioSource == RecordingAudioSourceOption.REMOTE_DEVICE_MIC && remoteReceiver != null) {
                    startRemoteAudioLoop(remoteReceiver)
                } else {
                    startAudioLoop()
                }
            }
            startVideoLoop(encW, encH, fps, config, snapshotProvider, pipBitmapProvider)
            true
        } catch (t: Throwable) {
            cleanupResources()
            false
        }
    }

    private fun primeAudioEncoderFormat() {
        val aEnc = audioEncoder ?: return
        runCatching {
            val inIdx = aEnc.dequeueInputBuffer(5_000L)
            if (inIdx >= 0) {
                aEnc.getInputBuffer(inIdx)?.let { buf ->
                    buf.clear()
                    val zeros = ByteArray(min(buf.remaining(), 2048))
                    buf.put(zeros)
                    aEnc.queueInputBuffer(inIdx, 0, zeros.size, 0L, 0)
                }
            }
            drainAudioEncoder(endOfStream = false)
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
        val totalSec = (currentRecordingPtsUs() / 1_000_000L).coerceAtLeast(1L)
        isRecording = false
        isPaused = false
        currentMicLevelNorm = 0f

        // Unblock AudioRecord.read() before joining audioJob so shutdown never stalls
        runCatching { audioRecord?.stop() }
        withTimeoutOrNull(2500L) { runCatching { renderJob?.join() } }
        withTimeoutOrNull(2500L) { runCatching { audioJob?.join() } }
        renderJob = null
        audioJob = null

        runCatching {
            videoEncoder?.signalEndOfInputStream()
        }
        if (expectAudioTrack && audioEosQueued.compareAndSet(false, true)) {
            audioEncoder?.let { aEnc ->
                runCatching {
                    val eosIdx = aEnc.dequeueInputBuffer(15_000L)
                    if (eosIdx >= 0) {
                        aEnc.queueInputBuffer(eosIdx, 0, 0, currentRecordingPtsUs(), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                }
            }
        }
        drainVideoEncoder(endOfStream = true)

        if (expectAudioTrack) {
            drainAudioEncoder(endOfStream = true)
        }

        // Recovery guard: if audio never emitted format before EOS, save video cleanly rather than failing
        synchronized(muxerLock) {
            if (!muxerStarted && videoTrackIndex >= 0) {
                val m = muxer
                if (m != null) {
                    runCatching {
                        expectAudioTrack = false
                        m.start()
                        muxerStarted = true
                        flushPendingSamplesLocked(m)
                    }
                }
            }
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

        val chapterSnapshot = synchronized(chaptersLock) { chapters.toList() }
        val chaptersTxt = if (activeConfig.autoChaptersEnabled && chapterSnapshot.isNotEmpty()) {
            RecordingLibraryManager.formatChaptersText(chapterSnapshot)
        } else ""
        val chaptersSrt = if (activeConfig.autoChaptersEnabled && chapterSnapshot.isNotEmpty()) {
            RecordingLibraryManager.formatChaptersSrt(chapterSnapshot, totalSec)
        } else ""

        val baseNoExt = displayName.removeSuffix(".mp4")
        val chaptersUri = if (chaptersTxt.isNotBlank()) {
            RecordingLibraryManager.saveTextCompanionFile(context, "${baseNoExt}_chapters.txt", "text/plain", chaptersTxt)
        } else null
        val srtUri = if (chaptersSrt.isNotBlank()) {
            RecordingLibraryManager.saveTextCompanionFile(context, "${baseNoExt}_captions.srt", "text/plain", chaptersSrt)
        } else null

        ClassRecordingOutput.Success(
            displayName = displayName,
            contentUri = savedUri,
            localFile = recorded,
            chaptersText = chaptersTxt,
            chaptersUri = chaptersUri,
            srtUri = srtUri,
            durationSec = totalSec
        )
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
        } else if (uri != null && uri.scheme.equals("file", ignoreCase = true)) {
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
        currentMicLevelNorm = 0f
        runCatching { audioRecord?.stop() }
        val rJob = renderJob
        val aJob = audioJob
        renderJob = null
        audioJob = null
        rJob?.cancel()
        aJob?.cancel()
        val f = tempMp4File
        tempMp4File = null
        scope.launch(Dispatchers.IO) {
            withTimeoutOrNull(1500L) { runCatching { rJob?.join() } }
            withTimeoutOrNull(1500L) { runCatching { aJob?.join() } }
            cleanupResources()
            f?.delete()
        }
    }

    private fun initRemoteAudioEncoder(remoteReceiver: RemoteCamMicReceiver?): Boolean {
        if (remoteReceiver == null) return false
        return runCatching {
            remoteReceiver.clearAudioBuffer()
            val sampleRate = 44100
            val aFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            val aEnc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(aFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            audioEncoder = aEnc
            true
        }.getOrElse {
            runCatching { audioEncoder?.release() }
            audioEncoder = null
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun initNoiseCancelledAudio(preferExternal: Boolean): Boolean {
        return runCatching {
            val sampleRate = 44100
            val channelCfg = AudioFormat.CHANNEL_IN_MONO
            val pcmFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelCfg, pcmFormat).coerceAtLeast(4096)

            val source = if (preferExternal) MediaRecorder.AudioSource.MIC else MediaRecorder.AudioSource.VOICE_COMMUNICATION
            var ar = AudioRecord(source, sampleRate, channelCfg, pcmFormat, minBuf * 2)
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { ar.release() }
                ar = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, channelCfg, pcmFormat, minBuf * 2)
            }
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { ar.release() }
                return false
            }

            if (preferExternal && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                RecordingDeviceUtils.findPreferredExternalMic(context)?.let { extMic ->
                    runCatching { ar.preferredDevice = extMic }
                }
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
        fps: Int,
        config: RecordingConfig,
        snapshotProvider: () -> ClassCanvasSnapshot?,
        pipBitmapProvider: (() -> Bitmap?)?
    ) {
        renderJob = scope.launch {
            val frameIntervalMs = (1000L / fps.coerceIn(24, 60)).coerceAtLeast(15L)
            val backdropPaint = Paint().apply { style = Paint.Style.FILL }
            val pageShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33000000
                style = Paint.Style.FILL
            }
            val pageBasePaint = Paint().apply { style = Paint.Style.FILL }
            val blitPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val dividerPaint = Paint().apply {
                color = 0x5594A3B8
                style = Paint.Style.FILL
            }
            val laserGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val laserCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val laserTipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
            val spotlightPaint = Paint().apply {
                color = 0xEB0F172A.toInt()
                style = Paint.Style.FILL
            }
            val pipBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xEEFFFFFF.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 4.5f
            }
            val pipShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x55000000
                style = Paint.Style.FILL
            }
            val watermarkBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x660F172A
                style = Paint.Style.FILL
            }
            val watermarkTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xE6FFFFFF.toInt()
                textSize = (encHeight * 0.022f).coerceIn(20f, 34f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val introTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                textSize = (encHeight * 0.056f).coerceIn(36f, 82f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val introSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF93C5FD.toInt()
                textAlign = Paint.Align.CENTER
                textSize = (encHeight * 0.028f).coerceIn(20f, 40f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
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

            // Smooth Follow-Zoom interpolation state
            var smoothZoom = 1f
            var smoothPanX = 0f
            var smoothPanY = 0f

            // Ring buffer of (activeElapsedMs, snapshot) for Pen-to-AV 0ms sync offset
            val snapHistory = ArrayDeque<Pair<Long, ClassCanvasSnapshot>>(32)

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
                    val targetW = max(1920, encWidth).coerceAtMost(2400)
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

            fun drawLaserOnPageCanvas(canvas: Canvas, snap: ClassCanvasSnapshot, pageW: Float, pageH: Float) {
                if (!config.captureLaserAndSpotlight || snap.laserStrokes.isEmpty()) return
                val baseColor = snap.laserColorArgb
                val r = Color.red(baseColor)
                val g = Color.green(baseColor)
                val b = Color.blue(baseColor)
                val nowMs = System.currentTimeMillis()
                val blinkPulse = if (snap.laserBlink) (0.42f + 0.58f * abs(sin((nowMs % 1000L) * 0.016f))) else 1f
                val strokeScale = (pageW / 1080f).coerceIn(0.75f, 2.2f)

                if (!snap.laserPointOnly) {
                    snap.laserStrokes.forEach { st ->
                        if (st.points.size >= 2) {
                            val path = Path()
                            val first = st.points.first()
                            path.moveTo(first.nx * pageW, first.ny * pageH)
                            for (i in 1 until st.points.size) {
                                val prev = st.points[i - 1]
                                val cur = st.points[i]
                                val mx = ((prev.nx + cur.nx) * 0.5f) * pageW
                                val my = ((prev.ny + cur.ny) * 0.5f) * pageH
                                path.quadTo(prev.nx * pageW, prev.ny * pageH, mx, my)
                            }
                            val last = st.points.last()
                            path.lineTo(last.nx * pageW, last.ny * pageH)

                            laserGlowPaint.color = Color.argb((115 * blinkPulse).toInt().coerceIn(20, 255), r, g, b)
                            laserGlowPaint.strokeWidth = snap.laserWidth * 2.2f * strokeScale
                            canvas.drawPath(path, laserGlowPaint)

                            laserCorePaint.color = Color.argb((235 * blinkPulse).toInt().coerceIn(40, 255), r, g, b)
                            laserCorePaint.strokeWidth = (snap.laserWidth * 0.72f * strokeScale).coerceAtLeast(2.5f)
                            canvas.drawPath(path, laserCorePaint)
                        }
                    }
                }
                val tip = snap.laserStrokes.lastOrNull()?.points?.lastOrNull()
                if (tip != null) {
                    val tx = tip.nx * pageW
                    val ty = tip.ny * pageH
                    val tipR = (snap.laserWidth * 1.45f * strokeScale).coerceIn(6f, 26f)
                    laserTipPaint.color = Color.argb((95 * blinkPulse).toInt().coerceIn(20, 255), r, g, b)
                    canvas.drawCircle(tx, ty, tipR * 1.75f, laserTipPaint)
                    laserTipPaint.color = Color.argb((245 * blinkPulse).toInt().coerceIn(40, 255), r, g, b)
                    canvas.drawCircle(tx, ty, tipR, laserTipPaint)
                }
            }

            fun drawPipOverlay(canvas: Canvas, cw: Float, ch: Float, pipBmp: Bitmap?) {
                if (!livePipEnabled || pipBmp == null || pipBmp.isRecycled) return
                val minSide = min(cw, ch)
                val pipW = (minSide * config.pipSizeFraction.coerceIn(0.14f, 0.34f))
                val pipH = if (config.pipShape == PipShape.CIRCLE) pipW else pipW * 0.78f
                val margin = (minSide * 0.03f).coerceAtLeast(16f)
                val activeCorner = livePipCornerOverride ?: config.pipCorner
                val left = when (activeCorner) {
                    PipCorner.BOTTOM_RIGHT, PipCorner.TOP_RIGHT -> cw - pipW - margin
                    PipCorner.BOTTOM_LEFT, PipCorner.TOP_LEFT -> margin
                }
                val top = when (activeCorner) {
                    PipCorner.BOTTOM_RIGHT, PipCorner.BOTTOM_LEFT -> ch - pipH - margin
                    PipCorner.TOP_RIGHT, PipCorner.TOP_LEFT -> margin
                }
                val rect = RectF(left, top, left + pipW, top + pipH)
                val shadowRect = RectF(left + 4f, top + 6f, left + pipW + 4f, top + pipH + 6f)

                val clipPath = Path()
                if (config.pipShape == PipShape.CIRCLE) {
                    val cx = rect.centerX()
                    val cy = rect.centerY()
                    val rad = min(pipW, pipH) * 0.5f
                    canvas.drawCircle(cx + 4f, cy + 6f, rad, pipShadowPaint)
                    clipPath.addCircle(cx, cy, rad, Path.Direction.CW)
                } else {
                    val rad = (pipW * 0.12f).coerceIn(14f, 36f)
                    canvas.drawRoundRect(shadowRect, rad, rad, pipShadowPaint)
                    clipPath.addRoundRect(rect, rad, rad, Path.Direction.CW)
                }

                // Center-crop source bitmap into destination PiP rect
                val bw = pipBmp.width.toFloat().coerceAtLeast(1f)
                val bh = pipBmp.height.toFloat().coerceAtLeast(1f)
                val dstAspect = rect.width() / rect.height()
                val srcAspect = bw / bh
                val srcRect = if (srcAspect > dstAspect) {
                    val cropW = bh * dstAspect
                    val sx = (bw - cropW) * 0.5f
                    android.graphics.Rect(sx.toInt(), 0, (sx + cropW).toInt(), bh.toInt())
                } else {
                    val cropH = bw / dstAspect
                    val sy = (bh - cropH) * 0.5f
                    android.graphics.Rect(0, sy.toInt(), bw.toInt(), (sy + cropH).toInt())
                }

                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(pipBmp, srcRect, rect, blitPaint)
                canvas.restore()

                if (config.pipShape == PipShape.CIRCLE) {
                    canvas.drawCircle(rect.centerX(), rect.centerY(), min(pipW, pipH) * 0.5f, pipBorderPaint)
                } else {
                    val rad = (pipW * 0.12f).coerceIn(14f, 36f)
                    canvas.drawRoundRect(rect, rad, rad, pipBorderPaint)
                }
            }

            fun drawWatermark(canvas: Canvas, cw: Float, ch: Float) {
                val wm = config.watermarkText.trim()
                if (wm.isEmpty()) return
                val padX = 16f
                val padY = 9f
                val tw = watermarkTextPaint.measureText(wm)
                val fm = watermarkTextPaint.fontMetrics
                val th = fm.descent - fm.ascent
                val margin = (min(cw, ch) * 0.025f).coerceAtLeast(14f)
                val activePipCorner = livePipCornerOverride ?: config.pipCorner
                val placeLeft = livePipEnabled && config.facecamSource != FacecamSourceOption.NONE && activePipCorner == PipCorner.TOP_RIGHT
                val bx = if (placeLeft) margin else (cw - tw - padX * 2f - margin)
                val by = margin
                val box = RectF(bx, by, bx + tw + padX * 2f, by + th + padY * 2f)
                canvas.drawRoundRect(box, 14f, 14f, watermarkBgPaint)
                canvas.drawText(wm, bx + padX, by + padY - fm.ascent, watermarkTextPaint)
            }

            val frameBmp = Bitmap.createBitmap(encWidth.coerceAtLeast(64), encHeight.coerceAtLeast(64), Bitmap.Config.ARGB_8888)
            val frameCanvas = Canvas(frameBmp)

            fun postFrameToSurface(surf: Surface) {
                var sCanvas: Canvas? = null
                try {
                    sCanvas = surf.lockCanvas(null)
                } catch (_: Throwable) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        sCanvas = runCatching { surf.lockHardwareCanvas() }.getOrNull()
                    }
                }
                if (sCanvas != null) {
                    try {
                        sCanvas.drawBitmap(frameBmp, 0f, 0f, null)
                    } finally {
                        runCatching { surf.unlockCanvasAndPost(sCanvas) }
                    }
                }
            }

            try {
                while (isActive && isRecording) {
                    val loopStart = System.currentTimeMillis()
                    if (!isPaused) {
                        val activeElapsedMs = currentRecordingPtsUs() / 1000L
                        val liveSnap = snapshotProvider()
                        if (liveSnap != null) {
                            snapHistory.addLast(activeElapsedMs to liveSnap)
                            while (snapHistory.size > 40 && (activeElapsedMs - snapHistory.first().first) > 700L) {
                                snapHistory.removeFirst()
                            }
                        }

                        val offset = dynamicSyncOffsetMs
                        val snap = if (offset > 0L && snapHistory.isNotEmpty()) {
                            val targetMs = (activeElapsedMs - offset).coerceAtLeast(0L)
                            snapHistory.lastOrNull { it.first <= targetMs }?.second ?: snapHistory.first().second
                        } else {
                            liveSnap
                        }

                        val surf = inputSurface
                        if (surf != null && surf.isValid) {
                            val cw = encWidth.toFloat()
                            val ch = encHeight.toFloat()

                            // Optional 2-second Intro Title Card at the beginning of active recording
                            val showIntro = config.introCardEnabled && activeElapsedMs < 2000L
                            if (showIntro) {
                                runCatching {
                                    backdropPaint.color = 0xFF0F172A.toInt()
                                    frameCanvas.drawRect(0f, 0f, cw, ch, backdropPaint)
                                    val title = activeDocName.take(48)
                                    frameCanvas.drawText(title, cw * 0.5f, ch * 0.46f, introTitlePaint)
                                    val sub = config.watermarkText.trim().ifBlank { "SLATE Class Studio" }
                                    frameCanvas.drawText(sub, cw * 0.5f, ch * 0.56f, introSubPaint)
                                    postFrameToSurface(surf)
                                }
                                drainVideoEncoder(endOfStream = false)
                                val spent = System.currentTimeMillis() - loopStart
                                delay((frameIntervalMs - spent).coerceAtLeast(4L))
                                continue
                            }

                            if (snap != null) {
                                // Auto-record chapter marker on page navigation
                                if (config.autoChaptersEnabled && snap.pageIndex != lastChapterPageIndex) {
                                    lastChapterPageIndex = snap.pageIndex
                                    val sec = (activeElapsedMs / 1000L).coerceAtLeast(0L)
                                    synchronized(chaptersLock) {
                                        val label = "Page ${snap.pageIndex + 1}"
                                        if (chapters.lastOrNull()?.second != label) {
                                            chapters.add(sec to label)
                                        }
                                    }
                                }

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
                                        cachedRightBmp = rComp
                                        cachedRightKey = rKey
                                    }
                                } else {
                                    cachedRightBmp = null
                                    cachedRightKey = null
                                }

                                // Smooth Follow-Zoom camera interpolation
                                val targetZoom = if (config.cameraMode == RecordingCameraMode.FOLLOW_ZOOM && !isSplit) {
                                    snap.zoomScale.coerceIn(1f, 4f)
                                } else 1f
                                val targetPanX = if (config.cameraMode == RecordingCameraMode.FOLLOW_ZOOM && !isSplit) snap.panNormX else 0f
                                val targetPanY = if (config.cameraMode == RecordingCameraMode.FOLLOW_ZOOM && !isSplit) snap.panNormY else 0f
                                smoothZoom += (targetZoom - smoothZoom) * 0.24f
                                smoothPanX += (targetPanX - smoothPanX) * 0.24f
                                smoothPanY += (targetPanY - smoothPanY) * 0.24f

                                runCatching {
                                    backdropPaint.color = if (snap.nightMode) 0xFF0B1120.toInt() else 0xFF1E293B.toInt()
                                    frameCanvas.drawRect(0f, 0f, cw, ch, backdropPaint)
                                    if (smoothZoom <= 1.02f && (pad > 0f || isSplit)) {
                                        frameCanvas.drawRoundRect(
                                            RectF(primaryRect.left + 4f, primaryRect.top + 6f, primaryRect.right + 4f, primaryRect.bottom + 6f),
                                            8f, 8f, pageShadowPaint
                                        )
                                        rightRect?.let { rr ->
                                            frameCanvas.drawRoundRect(
                                                RectF(rr.left + 4f, rr.top + 6f, rr.right + 4f, rr.bottom + 6f),
                                                8f, 8f, pageShadowPaint
                                            )
                                        }
                                    }

                                    val prevBmp = prevCompositeBmp?.takeIf { !it.isRecycled }
                                    val elapsedTrans = (System.currentTimeMillis() - transitionStartMs).coerceAtLeast(0L)
                                    val inTransition = prevBmp != null && elapsedTrans < transitionDurationMs
                                    val slideProgress = if (inTransition) {
                                        val u = (elapsedTrans.toFloat() / transitionDurationMs.toFloat()).coerceIn(0f, 1f)
                                        val inv = 1f - u
                                        1f - inv * inv * inv
                                    } else {
                                        if (prevBmp != null) prevCompositeBmp = null
                                        1f
                                    }

                                    frameCanvas.save()
                                    if (smoothZoom > 1.01f && !isSplit) {
                                        val cx = cw * 0.5f
                                        val cy = ch * 0.5f
                                        frameCanvas.translate(cx + smoothPanX * pageW, cy + smoothPanY * pageH)
                                        frameCanvas.scale(smoothZoom, smoothZoom)
                                        frameCanvas.translate(-cx, -cy)
                                    }
                                    frameCanvas.clipRect(primaryRect)
                                    frameCanvas.translate(primaryRect.left, primaryRect.top)

                                    if (inTransition && prevBmp != null) {
                                        val outDx = -transitionDirection * slideProgress * pageW
                                        val inDx = transitionDirection * (1f - slideProgress) * pageW
                                        frameCanvas.drawBitmap(prevBmp, null, RectF(outDx, 0f, outDx + pageW, pageH), blitPaint)
                                        cachedCompositeBmp?.takeIf { !it.isRecycled }?.let { comp ->
                                            frameCanvas.drawBitmap(comp, inDx, 0f, blitPaint)
                                        }
                                    } else {
                                        cachedCompositeBmp?.takeIf { !it.isRecycled }?.let { comp ->
                                            frameCanvas.drawBitmap(comp, 0f, 0f, blitPaint)
                                        }
                                    }

                                    val liveStroke = snap.activeStroke
                                    if (liveStroke != null && liveStroke.pageIndex == snap.pageIndex) {
                                        PdfDocumentEngine.drawAnnotationsOnAndroidCanvas(
                                            context = context,
                                            canvas = frameCanvas,
                                            w = pageW,
                                            h = pageH,
                                            anns = listOf(liveStroke),
                                            nightMode = snap.nightMode
                                        )
                                    }

                                    drawLaserOnPageCanvas(frameCanvas, snap, pageW, pageH)
                                    frameCanvas.restore()

                                    // Right split pane rendering (#34)
                                    if (splitPane != null && rightRect != null) {
                                        frameCanvas.drawRect(cw * 0.5f - 1.5f, 0f, cw * 0.5f + 1.5f, ch, dividerPaint)
                                        frameCanvas.save()
                                        frameCanvas.clipRect(rightRect)
                                        frameCanvas.translate(rightRect.left, rightRect.top)
                                        cachedRightBmp?.takeIf { !it.isRecycled }?.let { rComp ->
                                            frameCanvas.drawBitmap(rComp, 0f, 0f, blitPaint)
                                        }
                                        val rLive = splitPane.activeStroke
                                        if (rLive != null && rLive.pageIndex == splitPane.pageIndex) {
                                            PdfDocumentEngine.drawAnnotationsOnAndroidCanvas(
                                                context = context,
                                                canvas = frameCanvas,
                                                w = rightRect.width(),
                                                h = rightRect.height(),
                                                anns = listOf(rLive),
                                                nightMode = splitPane.nightMode
                                            )
                                        }
                                        frameCanvas.restore()
                                    }

                                    // Spotlight Curtain overlay if active
                                    val shadeFrac = snap.spotlightShadeFrac
                                    if (config.captureLaserAndSpotlight && shadeFrac != null) {
                                        val shadeH = ch * shadeFrac.coerceIn(0.15f, 0.92f)
                                        frameCanvas.drawRect(0f, 0f, cw, shadeH, spotlightPaint)
                                    }

                                    // Facecam / External Camera / Remote Device PiP overlay
                                    val pipBmp = pipBitmapProvider?.invoke()
                                    drawPipOverlay(frameCanvas, cw, ch, pipBmp)

                                    // Optional Corner Watermark
                                    drawWatermark(frameCanvas, cw, ch)

                                    postFrameToSurface(surf)
                                }
                            } else {
                                // Still emit a valid backdrop + PiP frame if snapshot is momentarily null
                                runCatching {
                                    backdropPaint.color = 0xFF0F172A.toInt()
                                    frameCanvas.drawRect(0f, 0f, cw, ch, backdropPaint)
                                    val pipBmp = pipBitmapProvider?.invoke()
                                    drawPipOverlay(frameCanvas, cw, ch, pipBmp)
                                    drawWatermark(frameCanvas, cw, ch)
                                    postFrameToSurface(surf)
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
                cachedCompositeBmp = null
                cachedRightBmp = null
                prevCompositeBmp = null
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
                val readSamples = runCatching { ar.read(pcmBuf, 0, pcmBuf.size) }.getOrDefault(-1)
                if (readSamples > 0) {
                    if (isPaused) {
                        currentMicLevelNorm = 0f
                        drainAudioEncoder(endOfStream = false)
                        continue
                    }
                    if (isMicMuted) {
                        currentMicLevelNorm = 0f
                        byteBuf.fill(0, 0, readSamples * 2)
                    } else {
                        val rms = videoNoiseCanceller.processPcm(pcmBuf, readSamples)
                        val gain = liveMicGain.coerceIn(0.5f, 2.0f)
                        currentMicLevelNorm = ((rms * gain) / 7000f).coerceIn(0f, 1f)
                        for (i in 0 until readSamples) {
                            val s = if (gain == 1.0f) {
                                pcmBuf[i].toInt()
                            } else {
                                (pcmBuf[i] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            }
                            byteBuf[i * 2] = (s and 0xFF).toByte()
                            byteBuf[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                        }
                    }
                    val inIdx = runCatching { aEnc.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
                    if (inIdx >= 0) {
                        val buf = aEnc.getInputBuffer(inIdx)
                        if (buf != null) {
                            buf.clear()
                            val toWrite = min(buf.remaining(), readSamples * 2)
                            buf.put(byteBuf, 0, toWrite)
                            runCatching {
                                aEnc.queueInputBuffer(inIdx, 0, toWrite, currentRecordingPtsUs(), 0)
                            }
                        }
                    }
                    drainAudioEncoder(endOfStream = false)
                } else {
                    delay(12L)
                }
            }
            if (audioEosQueued.compareAndSet(false, true)) {
                val eosIdx = runCatching { aEnc.dequeueInputBuffer(20_000L) }.getOrDefault(-1)
                if (eosIdx >= 0) {
                    runCatching {
                        aEnc.queueInputBuffer(eosIdx, 0, 0, currentRecordingPtsUs(), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                }
            }
        }
    }

    private fun startRemoteAudioLoop(remoteReceiver: RemoteCamMicReceiver) {
        val aEnc = audioEncoder ?: return
        audioJob = scope.launch(Dispatchers.IO) {
            val pcmBuf = ShortArray(1024)
            val byteBuf = ByteArray(pcmBuf.size * 2)
            val chunkDurationMs = 23L // ~1024 samples at 44100 Hz
            while (isActive && isRecording) {
                val loopStart = System.currentTimeMillis()
                if (isPaused) {
                    currentMicLevelNorm = 0f
                    drainAudioEncoder(endOfStream = false)
                    delay(chunkDurationMs)
                    continue
                }
                remoteReceiver.readAudioSamples(pcmBuf, pcmBuf.size)
                if (isMicMuted) {
                    currentMicLevelNorm = 0f
                    byteBuf.fill(0)
                } else {
                    val gain = liveMicGain.coerceIn(0.5f, 2.0f)
                    var sumSq = 0.0
                    for (i in pcmBuf.indices) {
                        val s = if (gain == 1.0f) {
                            pcmBuf[i].toInt()
                        } else {
                            (pcmBuf[i] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        }
                        sumSq += (s * s).toDouble()
                        byteBuf[i * 2] = (s and 0xFF).toByte()
                        byteBuf[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                    }
                    val rms = sqrt(sumSq / pcmBuf.size).toFloat()
                    currentMicLevelNorm = (rms / 7000f).coerceIn(0f, 1f)
                }
                val inIdx = runCatching { aEnc.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
                if (inIdx >= 0) {
                    val buf = aEnc.getInputBuffer(inIdx)
                    if (buf != null) {
                        buf.clear()
                        val toWrite = min(buf.remaining(), byteBuf.size)
                        buf.put(byteBuf, 0, toWrite)
                        runCatching {
                            aEnc.queueInputBuffer(inIdx, 0, toWrite, currentRecordingPtsUs(), 0)
                        }
                    }
                }
                drainAudioEncoder(endOfStream = false)
                val spent = System.currentTimeMillis() - loopStart
                delay((chunkDurationMs - spent).coerceAtLeast(4L))
            }
            if (audioEosQueued.compareAndSet(false, true)) {
                val eosIdx = runCatching { aEnc.dequeueInputBuffer(20_000L) }.getOrDefault(-1)
                if (eosIdx >= 0) {
                    runCatching {
                        aEnc.queueInputBuffer(eosIdx, 0, 0, currentRecordingPtsUs(), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                }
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

    private fun writeMuxerSampleLocked(
        m: MediaMuxer,
        isVideo: Boolean,
        data: ByteBuffer,
        info: MediaCodec.BufferInfo
    ) {
        val track = if (isVideo) videoTrackIndex else audioTrackIndex
        if (track < 0) return
        if (isVideo) {
            if (videoFirstRawPtsUs < 0L) {
                videoFirstRawPtsUs = info.presentationTimeUs
            }
            val rebased = (info.presentationTimeUs - videoFirstRawPtsUs - pausedVideoUs).coerceAtLeast(0L)
            val mono = if (lastWrittenVideoPtsUs < 0L) rebased else max(lastWrittenVideoPtsUs + 1000L, rebased)
            lastWrittenVideoPtsUs = mono
            info.presentationTimeUs = mono
        } else {
            val rawAudio = info.presentationTimeUs.coerceAtLeast(0L)
            val mono = if (lastWrittenAudioPtsUs < 0L) rawAudio else max(lastWrittenAudioPtsUs + 1L, rawAudio)
            lastWrittenAudioPtsUs = mono
            info.presentationTimeUs = mono
        }
        runCatching { m.writeSampleData(track, data, info) }
    }

    private fun flushPendingSamplesLocked(m: MediaMuxer) {
        if (pendingSamples.isEmpty()) return
        val outInfo = MediaCodec.BufferInfo()
        for (sample in pendingSamples) {
            if (!sample.isVideo && !expectAudioTrack) continue
            sample.data.rewind()
            outInfo.set(0, sample.data.remaining(), sample.rawPtsUs, sample.flags)
            writeMuxerSampleLocked(m, sample.isVideo, sample.data, outInfo)
        }
        pendingSamples.clear()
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
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    synchronized(muxerLock) {
                        val m = muxer ?: return
                        if (!muxerStarted) {
                            if (isVideo && videoTrackIndex < 0) {
                                videoTrackIndex = m.addTrack(codec.outputFormat)
                            } else if (!isVideo && audioTrackIndex < 0) {
                                audioTrackIndex = m.addTrack(codec.outputFormat)
                            }
                            val ready = videoTrackIndex >= 0 && (!expectAudioTrack || audioTrackIndex >= 0)
                            if (ready) {
                                m.start()
                                muxerStarted = true
                                flushPendingSamplesLocked(m)
                            }
                        }
                    }
                }
                outIdx >= 0 -> {
                    val encodedData = runCatching { codec.getOutputBuffer(outIdx) }.getOrNull()
                    if (encodedData != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        synchronized(muxerLock) {
                            val m = muxer
                            if (muxerStarted && m != null) {
                                encodedData.position(info.offset)
                                encodedData.limit(info.offset + info.size)
                                writeMuxerSampleLocked(m, isVideo, encodedData, info)
                            } else if (m != null && pendingSamples.size < 96) {
                                encodedData.position(info.offset)
                                encodedData.limit(info.offset + info.size)
                                val copy = ByteBuffer.allocateDirect(info.size)
                                copy.put(encodedData)
                                copy.flip()
                                pendingSamples.add(PendingMuxSample(isVideo, copy, info.flags, info.presentationTimeUs))
                            }
                        }
                    }
                    runCatching { codec.releaseOutputBuffer(outIdx, false) }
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
        RecordingForegroundService.stop(context)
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
            pendingSamples.clear()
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
                    } else if (read <= 0) {
                        delay(12L)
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
        runCatching { audioRecord?.stop() }
        runBlocking {
            runCatching { withTimeoutOrNull(1200L) { recordJob?.join() } }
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
internal class VoiceNoiseCanceller(sampleRateHz: Int = 44100) {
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
