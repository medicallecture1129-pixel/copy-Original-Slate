package com.example.recording

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraFilter
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min

const val SLATE_REMOTE_AV_PORT = 47470
const val SLATE_REMOTE_DISCOVERY_PORT = 47471

private const val PKT_VIDEO: Byte = 1
private const val PKT_AUDIO: Byte = 2
private const val PKT_PING: Byte = 3
private const val PKT_PONG: Byte = 4
private const val PKT_VIDEO_H264_CONFIG: Byte = 5
private const val PKT_VIDEO_H264_NAL: Byte = 6
private const val PKT_AUDIO_AAC_CONFIG: Byte = 7
private const val PKT_AUDIO_AAC_FRAME: Byte = 8

enum class FacecamSourceOption(val labelEn: String, val labelBn: String) {
    NONE("Off", "বন্ধ"),
    FRONT("Front Facecam", "ফ্রন্ট ক্যামেরা"),
    BACK("Back Camera", "ব্যাক ক্যামেরা"),
    USB_EXTERNAL("USB / Capture Cam", "USB / এক্সটার্নাল ক্যাম"),
    REMOTE_DEVICE("Remote Device (Wi-Fi/USB)", "অন্য ডিভাইস (Wi-Fi/USB)")
}

enum class PipCorner(val label: String) {
    BOTTOM_RIGHT("Bottom Right"),
    BOTTOM_LEFT("Bottom Left"),
    TOP_RIGHT("Top Right"),
    TOP_LEFT("Top Left")
}

enum class PipShape(val label: String) {
    CIRCLE("Circle"),
    ROUNDED_RECT("Rounded Card")
}

enum class RecordingAudioSourceOption(val labelEn: String, val labelBn: String) {
    NONE("No Audio", "অডিও ছাড়া"),
    INTERNAL_MIC("Built-in Mic (Noise-Cancelled)", "বিল্ট-ইন মাইক (নয়েজ-মুক্ত)"),
    USB_WIRED_MIC("USB / Wired Mic (Prefer External)", "USB / এক্সটার্নাল মাইক"),
    REMOTE_DEVICE_MIC("Remote Device Mic (Wi-Fi/USB)", "অন্য ডিভাইসের মাইক (Wi-Fi/USB)")
}

data class DiscoveredRemoteCam(
    val deviceName: String,
    val ip: String,
    val port: Int,
    val lastSeenMs: Long
)

data class SavedRecordingItem(
    val displayName: String,
    val uri: Uri,
    val localPath: String?,
    val sizeBytes: Long,
    val durationMs: Long,
    val dateAddedSec: Long
)

object RecordingDeviceUtils {
    fun hasExternalUsbCamera(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            cm.cameraIdList.any { id ->
                val facing = cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)
                facing == CameraCharacteristics.LENS_FACING_EXTERNAL
            }
        }.getOrDefault(false)
    }

    fun listExternalUsbMicNames(context: Context): List<String> {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return emptyList()
            am.getDevices(AudioManager.GET_DEVICES_INPUTS)
                .filter {
                    it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
                }
                .map { it.productName?.toString()?.takeIf { n -> n.isNotBlank() } ?: "USB / External Mic" }
                .distinct()
        }.getOrDefault(emptyList())
    }

    fun findPreferredExternalMic(context: Context): AudioDeviceInfo? {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
            val inputs = am.getDevices(AudioManager.GET_DEVICES_INPUTS)
            inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_DEVICE }
                ?: inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
                ?: inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET }
        }.getOrNull()
    }

    fun getLocalIpv4Addresses(): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return out
            while (ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val tag = when {
                            nif.name.contains("wlan", ignoreCase = true) -> "Wi-Fi"
                            nif.name.contains("ap", ignoreCase = true) -> "Hotspot"
                            nif.name.contains("rndis", ignoreCase = true) || nif.name.contains("usb", ignoreCase = true) -> "USB Cable"
                            else -> nif.name
                        }
                        out.add(tag to ip)
                    }
                }
            }
        }
        return out.distinctBy { it.second }
    }
}

/**
 * Captures frames from Front, Back, or USB External (UVC) camera via CameraX ImageAnalysis
 * into a thread-safe Bitmap slot for both screen PiP preview and video compositing.
 */
class LocalFacecamCapturer(private val context: Context) {
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private val frameLock = Any()
    private val sessionGen = AtomicLong(0L)
    @Volatile private var latestBmp: Bitmap? = null
    private var boundProvider: ProcessCameraProvider? = null
    private var analysisUseCase: ImageAnalysis? = null

    private val _previewTick = MutableStateFlow(0L)
    val previewTick: StateFlow<Long> = _previewTick.asStateFlow()

    @OptIn(ExperimentalCamera2Interop::class)
    fun start(
        lifecycleOwner: LifecycleOwner,
        source: FacecamSourceOption,
        onError: (String) -> Unit = {}
    ) {
        stop()
        if (source != FacecamSourceOption.FRONT &&
            source != FacecamSourceOption.BACK &&
            source != FacecamSourceOption.USB_EXTERNAL
        ) return

        val myGen = sessionGen.incrementAndGet()
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (sessionGen.get() != myGen) return@addListener
            if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) return@addListener

            runCatching {
                val provider = future.get()
                if (sessionGen.get() != myGen) return@addListener
                boundProvider = provider

                val selector = when (source) {
                    FacecamSourceOption.FRONT -> {
                        if (runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(true)) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else if (runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)) {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        } else {
                            onError("No front/back camera available")
                            return@addListener
                        }
                    }
                    FacecamSourceOption.BACK -> {
                        if (runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(true)) {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        } else if (runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            onError("No camera available")
                            return@addListener
                        }
                    }
                    FacecamSourceOption.USB_EXTERNAL -> {
                        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                        val extIds = cm?.cameraIdList?.filter { id ->
                            cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
                                CameraCharacteristics.LENS_FACING_EXTERNAL
                        }.orEmpty()
                        if (extIds.isEmpty()) {
                            onError("No USB UVC external camera detected")
                            return@addListener
                        }
                        CameraSelector.Builder()
                            .addCameraFilter(CameraFilter { infos ->
                                infos.filter { info ->
                                    runCatching {
                                        Camera2CameraInfo.from(info).cameraId in extIds
                                    }.getOrDefault(false)
                                }
                            })
                            .build()
                    }
                    else -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                val resSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            android.util.Size(480, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val mirror = (source == FacecamSourceOption.FRONT)
                fun createAnalysis(useRgba: Boolean): ImageAnalysis {
                    return ImageAnalysis.Builder().apply {
                        setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        if (useRgba) setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        setResolutionSelector(resSelector)
                    }.build().also { ia ->
                        ia.setAnalyzer(analysisExecutor) { proxy ->
                            try {
                                if (sessionGen.get() != myGen) return@setAnalyzer
                                val raw = proxy.toBitmap()
                                if (raw.width <= 0 || raw.height <= 0) return@setAnalyzer
                                val rot = proxy.imageInfo.rotationDegrees.toFloat()
                                val finalBmp = if (rot != 0f || mirror) {
                                    val m = Matrix()
                                    if (rot != 0f) m.postRotate(rot)
                                    if (mirror) m.postScale(-1f, 1f)
                                    val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                                    if (transformed !== raw) raw.recycle()
                                    transformed
                                } else {
                                    raw
                                }
                                synchronized(frameLock) {
                                    latestBmp = finalBmp
                                }
                                _previewTick.value = System.nanoTime()
                            } catch (_: Throwable) {
                            } finally {
                                proxy.close()
                            }
                        }
                    }
                }

                val rgbaAnalysis = createAnalysis(useRgba = true)
                val boundOk = runCatching {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, rgbaAnalysis)
                    analysisUseCase = rgbaAnalysis
                }.isSuccess

                if (!boundOk) {
                    val yuvAnalysis = createAnalysis(useRgba = false)
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, yuvAnalysis)
                    analysisUseCase = yuvAnalysis
                }
            }.onFailure { err ->
                onError(err.message ?: "Unable to start facecam")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun latestBitmapCopy(): Bitmap? {
        synchronized(frameLock) {
            val b = latestBmp ?: return null
            if (b.isRecycled) return null
            return runCatching { b.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
        }
    }

    fun getLatestBitmapUnsafe(): Bitmap? {
        synchronized(frameLock) {
            return latestBmp?.takeIf { !it.isRecycled }
        }
    }

    fun stop() {
        sessionGen.incrementAndGet()
        runCatching {
            analysisUseCase?.clearAnalyzer()
            boundProvider?.unbindAll()
        }
        analysisUseCase = null
        boundProvider = null
        synchronized(frameLock) {
            // Never call recycle() here: Compose UI / Canvas may still render the last frame asynchronously.
            latestBmp = null
        }
    }
}

/**
 * Discovers SLATE Remote Cam/Mic senders on the local Wi-Fi, Hotspot, or USB Tether network.
 */
class RemoteCamDiscovery {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var listenJob: Job? = null
    private var socket: DatagramSocket? = null

    private val _devices = MutableStateFlow<List<DiscoveredRemoteCam>>(emptyList())
    val devices: StateFlow<List<DiscoveredRemoteCam>> = _devices.asStateFlow()

    fun startListening() {
        if (listenJob?.isActive == true) return
        listenJob = scope.launch {
            runCatching {
                val ds = DatagramSocket(null).apply {
                    reuseAddress = true
                    soTimeout = 1500
                    bind(InetSocketAddress(SLATE_REMOTE_DISCOVERY_PORT))
                }
                socket = ds
                val buf = ByteArray(512)
                val map = LinkedHashMap<String, DiscoveredRemoteCam>()
                while (isActive) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val got = runCatching { ds.receive(pkt); true }.getOrDefault(false)
                    val now = System.currentTimeMillis()
                    if (got) {
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val parts = msg.split('|')
                        if (parts.size >= 4 && parts[0] == "SLATE_CAM_BEACON") {
                            val name = parts[1].ifBlank { "SLATE Device" }
                            val port = parts[2].toIntOrNull() ?: SLATE_REMOTE_AV_PORT
                            val ip = pkt.address?.hostAddress ?: parts[3]
                            map[ip] = DiscoveredRemoteCam(name, ip, port, now)
                        }
                    }
                    val iter = map.entries.iterator()
                    while (iter.hasNext()) {
                        if (now - iter.next().value.lastSeenMs > 5000L) iter.remove()
                    }
                    _devices.value = map.values.toList()
                }
            }
        }
    }

    fun stop() {
        listenJob?.cancel()
        listenJob = null
        runCatching { socket?.close() }
        socket = null
    }
}

/**
 * Turns any Android device running SLATE into a low-latency Wireless (Wi-Fi/Hotspot) or
 * USB Cable (USB Tethering / ADB forward) Webcam + Noise-Cancelled Microphone sender.
 */
class RemoteCamMicSender(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val analysisExecutor = Executors.newSingleThreadExecutor()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _localIps = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val localIps: StateFlow<List<Pair<String, String>>> = _localIps.asStateFlow()

    private val _connectedClients = MutableStateFlow(0)
    val connectedClients: StateFlow<Int> = _connectedClients.asStateFlow()

    private val _sentFps = MutableStateFlow(0)
    val sentFps: StateFlow<Int> = _sentFps.asStateFlow()

    private val _micLevelNorm = MutableStateFlow(0f)
    val micLevelNorm: StateFlow<Float> = _micLevelNorm.asStateFlow()

    private val _previewTick = MutableStateFlow(0L)
    val previewTick: StateFlow<Long> = _previewTick.asStateFlow()

    private val _streamCodecLabel = MutableStateFlow("H.264 + AAC")
    val streamCodecLabel: StateFlow<String> = _streamCodecLabel.asStateFlow()

    @Volatile var useFrontCamera: Boolean = true
        private set
    @Volatile var micMuted: Boolean = false
        private set

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var beaconJob: Job? = null
    private var audioJob: Job? = null
    private val camSessionGen = AtomicLong(0L)
    private val videoSending = AtomicBoolean(false)

    private var boundProvider: ProcessCameraProvider? = null
    private var analysisUseCase: ImageAnalysis? = null
    private var h264Encoder: MediaCodec? = null
    private var h264InputSurface: android.view.Surface? = null
    private val h264Lock = Any()
    @Volatile private var h264ConfigPacket: ByteArray? = null
    @Volatile private var aacConfigPacket: ByteArray? = null
    private var audioRecord: AudioRecord? = null
    private var aacAudioEncoder: MediaCodec? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var autoGain: AutomaticGainControl? = null
    private val voiceCanceller = VoiceNoiseCanceller()

    @Volatile private var previewBmp: Bitmap? = null
    private val previewLock = Any()

    private class ClientConn(val socket: Socket, val out: DataOutputStream) {
        val writeLock = Any()
    }

    private val clients = CopyOnWriteArrayList<ClientConn>()

    fun getPreviewBitmapUnsafe(): Bitmap? = synchronized(previewLock) { previewBmp?.takeIf { !it.isRecycled } }

    fun setMicMuted(muted: Boolean) {
        micMuted = muted
    }

    fun start(
        lifecycleOwner: LifecycleOwner,
        frontCamera: Boolean = true,
        withAudio: Boolean = true
    ) {
        stop()
        useFrontCamera = frontCamera
        _localIps.value = RecordingDeviceUtils.getLocalIpv4Addresses()
        _isRunning.value = true

        startTcpServer()
        startBeacon()
        startCameraStream(lifecycleOwner, frontCamera)
        if (withAudio) startAudioStream()
    }

    fun switchCamera(lifecycleOwner: LifecycleOwner) {
        if (!_isRunning.value) return
        useFrontCamera = !useFrontCamera
        startCameraStream(lifecycleOwner, useFrontCamera)
    }

    private fun startTcpServer() {
        acceptJob = scope.launch {
            runCatching {
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress(SLATE_REMOTE_AV_PORT))
                serverSocket = ss
                while (isActive && _isRunning.value) {
                    val sock = ss.accept()
                    sock.tcpNoDelay = true
                    sock.soTimeout = 10_000
                    val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), 32768))
                    val conn = ClientConn(sock, dos)
                    clients.add(conn)
                    _connectedClients.value = clients.size
                    h264ConfigPacket?.let { cfg -> sendPacket(conn, PKT_VIDEO_H264_CONFIG, System.currentTimeMillis(), cfg) }
                    aacConfigPacket?.let { cfg -> sendPacket(conn, PKT_AUDIO_AAC_CONFIG, System.currentTimeMillis(), cfg) }
                    synchronized(h264Lock) {
                        runCatching {
                            val b = android.os.Bundle().apply { putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0) }
                            h264Encoder?.setParameters(b)
                        }
                    }
                    launchClientReader(conn)
                }
            }
        }
    }

    private fun launchClientReader(conn: ClientConn) {
        scope.launch {
            runCatching {
                val dis = DataInputStream(BufferedInputStream(conn.socket.getInputStream()))
                while (isActive && _isRunning.value && !conn.socket.isClosed) {
                    val type = dis.readByte()
                    val ts = dis.readLong()
                    val len = dis.readInt().coerceIn(0, 1024 * 1024)
                    val payload = if (len > 0) ByteArray(len).also { dis.readFully(it) } else ByteArray(0)
                    if (type == PKT_PING && payload.size >= 8) {
                        val resp = ByteArray(16)
                        val bb = ByteBuffer.wrap(resp)
                        bb.putLong(ByteBuffer.wrap(payload).long)
                        bb.putLong(System.currentTimeMillis())
                        sendPacket(conn, PKT_PONG, System.currentTimeMillis(), resp)
                    } else if (type == PKT_PING) {
                        val resp = ByteArray(16)
                        ByteBuffer.wrap(resp).putLong(ts).putLong(System.currentTimeMillis())
                        sendPacket(conn, PKT_PONG, System.currentTimeMillis(), resp)
                    }
                }
            }
            clients.remove(conn)
            runCatching { conn.socket.close() }
            _connectedClients.value = clients.size
        }
    }

    private fun sendPacket(conn: ClientConn, type: Byte, tsMs: Long, payload: ByteArray) {
        try {
            synchronized(conn.writeLock) {
                conn.out.writeByte(type.toInt())
                conn.out.writeLong(tsMs)
                conn.out.writeInt(payload.size)
                if (payload.isNotEmpty()) conn.out.write(payload)
                conn.out.flush()
            }
        } catch (_: Throwable) {
            clients.remove(conn)
            runCatching { conn.socket.close() }
            _connectedClients.value = clients.size
        }
    }

    private fun broadcastPacket(type: Byte, tsMs: Long, payload: ByteArray) {
        if (clients.isEmpty()) return
        for (c in clients) {
            sendPacket(c, type, tsMs, payload)
        }
    }

    private fun startBeacon() {
        beaconJob = scope.launch {
            val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(28)
            val ds = runCatching { DatagramSocket().apply { broadcast = true } }.getOrNull() ?: return@launch
            try {
                while (isActive && _isRunning.value) {
                    val ips = RecordingDeviceUtils.getLocalIpv4Addresses()
                    _localIps.value = ips
                    val primaryIp = ips.firstOrNull()?.second ?: "127.0.0.1"
                    val msg = "SLATE_CAM_BEACON|$deviceName|$SLATE_REMOTE_AV_PORT|$primaryIp".toByteArray(Charsets.UTF_8)
                    runCatching {
                        ds.send(DatagramPacket(msg, msg.size, InetAddress.getByName("255.255.255.255"), SLATE_REMOTE_DISCOVERY_PORT))
                    }
                    delay(1200L)
                }
            } finally {
                runCatching { ds.close() }
            }
        }
    }

    private fun startCameraStream(lifecycleOwner: LifecycleOwner, front: Boolean) {
        val myGen = camSessionGen.incrementAndGet()
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (camSessionGen.get() != myGen || !_isRunning.value) return@addListener
            if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) return@addListener
            runCatching {
                val provider = future.get()
                if (camSessionGen.get() != myGen || !_isRunning.value) return@addListener
                boundProvider = provider

                val desired = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                val fallback = if (front) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                val selector = when {
                    runCatching { provider.hasCamera(desired) }.getOrDefault(true) -> desired
                    runCatching { provider.hasCamera(fallback) }.getOrDefault(false) -> fallback
                    else -> return@addListener
                }
                val resSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            android.util.Size(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                var fpsCount = 0
                var fpsWindowStart = System.currentTimeMillis()
                var lastSentNs = 0L
                val minFrameIntervalNs = 33_000_000L // ~30 fps cap
                var encWidth = 0
                var encHeight = 0

                fun ensureH264Encoder(w: Int, h: Int): Boolean {
                    val evenW = (w and 1.inv()).coerceAtLeast(320)
                    val evenH = (h and 1.inv()).coerceAtLeast(240)
                    synchronized(h264Lock) {
                        if (h264Encoder != null && encWidth == evenW && encHeight == evenH) return true
                        runCatching { h264InputSurface?.release() }
                        runCatching { h264Encoder?.stop() }
                        runCatching { h264Encoder?.release() }
                        h264InputSurface = null
                        h264Encoder = null
                        h264ConfigPacket = null
                        return runCatching {
                            val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, evenW, evenH).apply {
                                setInteger(MediaFormat.KEY_COLOR_FORMAT, android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                                setInteger(MediaFormat.KEY_BIT_RATE, 950_000)
                                setInteger(MediaFormat.KEY_FRAME_RATE, 30)
                                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                            }
                            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
                            codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                            val surf = codec.createInputSurface()
                            codec.start()
                            h264Encoder = codec
                            h264InputSurface = surf
                            encWidth = evenW
                            encHeight = evenH
                            true
                        }.getOrDefault(false)
                    }
                }

                fun drainH264Packets(tsMs: Long) {
                    val info = MediaCodec.BufferInfo()
                    synchronized(h264Lock) {
                        val enc = h264Encoder ?: return
                        while (true) {
                            val outIdx = runCatching { enc.dequeueOutputBuffer(info, 0L) }.getOrDefault(MediaCodec.INFO_TRY_AGAIN_LATER)
                            when {
                                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                    val fmt = enc.outputFormat
                                    val csd0 = fmt.getByteBuffer("csd-0")
                                    val csd1 = fmt.getByteBuffer("csd-1")
                                    if (csd0 != null) {
                                        val baos = ByteArrayOutputStream(128)
                                        val dosCfg = DataOutputStream(baos)
                                        dosCfg.writeInt(encWidth)
                                        dosCfg.writeInt(encHeight)
                                        val b0 = ByteArray(csd0.remaining()).also { csd0.duplicate().get(it) }
                                        dosCfg.writeInt(b0.size)
                                        dosCfg.write(b0)
                                        val b1 = if (csd1 != null) ByteArray(csd1.remaining()).also { csd1.duplicate().get(it) } else ByteArray(0)
                                        dosCfg.writeInt(b1.size)
                                        if (b1.isNotEmpty()) dosCfg.write(b1)
                                        dosCfg.flush()
                                        val cfg = baos.toByteArray()
                                        h264ConfigPacket = cfg
                                        broadcastPacket(PKT_VIDEO_H264_CONFIG, tsMs, cfg)
                                    }
                                }
                                outIdx >= 0 -> {
                                    val buf = enc.getOutputBuffer(outIdx)
                                    if (buf != null && info.size > 0) {
                                        buf.position(info.offset)
                                        buf.limit(info.offset + info.size)
                                        val bytes = ByteArray(info.size)
                                        buf.get(bytes)
                                        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                            val baos = ByteArrayOutputStream(128)
                                            val dosCfg = DataOutputStream(baos)
                                            dosCfg.writeInt(encWidth)
                                            dosCfg.writeInt(encHeight)
                                            dosCfg.writeInt(bytes.size)
                                            dosCfg.write(bytes)
                                            dosCfg.writeInt(0)
                                            dosCfg.flush()
                                            val cfg = baos.toByteArray()
                                            h264ConfigPacket = cfg
                                            broadcastPacket(PKT_VIDEO_H264_CONFIG, tsMs, cfg)
                                        } else {
                                            broadcastPacket(PKT_VIDEO_H264_NAL, tsMs, bytes)
                                        }
                                    }
                                    runCatching { enc.releaseOutputBuffer(outIdx, false) }
                                }
                            }
                        }
                    }
                }

                fun createAnalysis(useRgba: Boolean): ImageAnalysis {
                    return ImageAnalysis.Builder().apply {
                        setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        if (useRgba) setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        setResolutionSelector(resSelector)
                    }.build().also { ia ->
                        ia.setAnalyzer(analysisExecutor) { proxy ->
                            try {
                                if (camSessionGen.get() != myGen || !_isRunning.value) return@setAnalyzer
                                val nowNs = System.nanoTime()
                                if (nowNs - lastSentNs < minFrameIntervalNs) return@setAnalyzer
                                lastSentNs = nowNs

                                val raw = proxy.toBitmap()
                                if (raw.width <= 0 || raw.height <= 0) return@setAnalyzer
                                val rot = proxy.imageInfo.rotationDegrees.toFloat()
                                val finalBmp = if (rot != 0f || front) {
                                    val m = Matrix()
                                    if (rot != 0f) m.postRotate(rot)
                                    if (front) m.postScale(-1f, 1f)
                                    val t = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                                    if (t !== raw) raw.recycle()
                                    t
                                } else raw

                                val previewCopy = finalBmp.copy(Bitmap.Config.ARGB_8888, false)
                                synchronized(previewLock) {
                                    previewBmp = previewCopy
                                }
                                _previewTick.value = nowNs

                                if (clients.isNotEmpty() && videoSending.compareAndSet(false, true)) {
                                    val tsMs = System.currentTimeMillis()
                                    val useH264 = ensureH264Encoder(finalBmp.width, finalBmp.height)
                                    if (useH264) {
                                        _streamCodecLabel.value = if (aacAudioEncoder != null) "H.264 + AAC" else "H.264 + PCM"
                                        val posted = synchronized(h264Lock) {
                                            val surf = h264InputSurface
                                            if (surf != null && surf.isValid) {
                                                runCatching {
                                                    val c = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                        surf.lockHardwareCanvas()
                                                    } else {
                                                        surf.lockCanvas(null)
                                                    }
                                                    try {
                                                        c.drawBitmap(finalBmp, null, android.graphics.Rect(0, 0, encWidth, encHeight), null)
                                                    } finally {
                                                        surf.unlockCanvasAndPost(c)
                                                    }
                                                    true
                                                }.getOrDefault(false)
                                            } else false
                                        }
                                        if (posted) {
                                            drainH264Packets(tsMs)
                                        }
                                        videoSending.set(false)
                                    } else {
                                        _streamCodecLabel.value = "JPEG + PCM"
                                        val baos = ByteArrayOutputStream(32768)
                                        finalBmp.compress(Bitmap.CompressFormat.JPEG, 66, baos)
                                        val jpeg = baos.toByteArray()
                                        scope.launch {
                                            try {
                                                broadcastPacket(PKT_VIDEO, tsMs, jpeg)
                                            } finally {
                                                videoSending.set(false)
                                            }
                                        }
                                    }
                                }
                                finalBmp.recycle()

                                fpsCount++
                                val nowMs = System.currentTimeMillis()
                                if (nowMs - fpsWindowStart >= 1000L) {
                                    _sentFps.value = fpsCount
                                    fpsCount = 0
                                    fpsWindowStart = nowMs
                                }
                            } catch (_: Throwable) {
                                videoSending.set(false)
                            } finally {
                                proxy.close()
                            }
                        }
                    }
                }

                val rgba = createAnalysis(useRgba = true)
                val okRgba = runCatching {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, rgba)
                    analysisUseCase = rgba
                }.isSuccess
                if (!okRgba) {
                    val yuv = createAnalysis(useRgba = false)
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, yuv)
                    analysisUseCase = yuv
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @SuppressLint("MissingPermission")
    private fun startAudioStream() {
        audioJob = scope.launch {
            var localAr: AudioRecord? = null
            var localNs: NoiseSuppressor? = null
            var localEc: AcousticEchoCanceler? = null
            var localAg: AutomaticGainControl? = null
            try {
                val sr = 44100
                val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
                var ar = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
                if (ar.state != AudioRecord.STATE_INITIALIZED) {
                    runCatching { ar.release() }
                    ar = AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
                }
                if (ar.state != AudioRecord.STATE_INITIALIZED) {
                    runCatching { ar.release() }
                    return@launch
                }
                localAr = ar
                val sid = ar.audioSessionId
                if (NoiseSuppressor.isAvailable()) localNs = runCatching { NoiseSuppressor.create(sid)?.apply { enabled = true } }.getOrNull()
                if (AcousticEchoCanceler.isAvailable()) localEc = runCatching { AcousticEchoCanceler.create(sid)?.apply { enabled = true } }.getOrNull()
                if (AutomaticGainControl.isAvailable()) localAg = runCatching { AutomaticGainControl.create(sid)?.apply { enabled = true } }.getOrNull()

                noiseSuppressor = localNs
                echoCanceler = localEc
                autoGain = localAg
                voiceCanceller.reset()
                ar.startRecording()
                audioRecord = ar

                val aacCodec = runCatching {
                    val aFmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sr, 1).apply {
                        setInteger(MediaFormat.KEY_AAC_PROFILE, android.media.MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                        setInteger(MediaFormat.KEY_BIT_RATE, 64_000)
                        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
                    }
                    MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                        configure(aFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                        start()
                    }
                }.getOrNull()
                aacAudioEncoder = aacCodec
                if (aacCodec != null) {
                    _streamCodecLabel.value = if (h264Encoder != null) "H.264 + AAC" else "AAC"
                }

                val pcm = ShortArray(1024)
                val bytes = ByteArray(pcm.size * 2)
                val aacInfo = MediaCodec.BufferInfo()
                var aacPtsUs = 0L
                while (isActive && _isRunning.value) {
                    val read = runCatching { ar.read(pcm, 0, pcm.size) }.getOrDefault(-1)
                    if (read > 0) {
                        if (micMuted) {
                            _micLevelNorm.value = 0f
                            bytes.fill(0, 0, read * 2)
                        } else {
                            val rms = voiceCanceller.processPcm(pcm, read)
                            _micLevelNorm.value = (rms / 7000f).coerceIn(0f, 1f)
                            for (i in 0 until read) {
                                val v = pcm[i].toInt()
                                bytes[i * 2] = (v and 0xFF).toByte()
                                bytes[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
                            }
                        }
                        if (clients.isNotEmpty()) {
                            if (aacCodec != null) {
                                val inIdx = runCatching { aacCodec.dequeueInputBuffer(5_000L) }.getOrDefault(-1)
                                if (inIdx >= 0) {
                                    aacCodec.getInputBuffer(inIdx)?.let { ib ->
                                        ib.clear()
                                        val n = min(ib.remaining(), read * 2)
                                        ib.put(bytes, 0, n)
                                        runCatching { aacCodec.queueInputBuffer(inIdx, 0, n, aacPtsUs, 0) }
                                        aacPtsUs += (read * 1_000_000L) / sr
                                    }
                                }
                                while (true) {
                                    val outIdx = runCatching { aacCodec.dequeueOutputBuffer(aacInfo, 0L) }.getOrDefault(MediaCodec.INFO_TRY_AGAIN_LATER)
                                    when {
                                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                            aacCodec.outputFormat.getByteBuffer("csd-0")?.let { csd ->
                                                val cfg = ByteArray(csd.remaining()).also { csd.duplicate().get(it) }
                                                aacConfigPacket = cfg
                                                broadcastPacket(PKT_AUDIO_AAC_CONFIG, System.currentTimeMillis(), cfg)
                                            }
                                        }
                                        outIdx >= 0 -> {
                                            val ob = aacCodec.getOutputBuffer(outIdx)
                                            if (ob != null && aacInfo.size > 0) {
                                                ob.position(aacInfo.offset)
                                                ob.limit(aacInfo.offset + aacInfo.size)
                                                val frame = ByteArray(aacInfo.size)
                                                ob.get(frame)
                                                if ((aacInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                                    aacConfigPacket = frame
                                                    broadcastPacket(PKT_AUDIO_AAC_CONFIG, System.currentTimeMillis(), frame)
                                                } else {
                                                    broadcastPacket(PKT_AUDIO_AAC_FRAME, System.currentTimeMillis(), frame)
                                                }
                                            }
                                            runCatching { aacCodec.releaseOutputBuffer(outIdx, false) }
                                        }
                                    }
                                }
                            } else {
                                val pkt = bytes.copyOf(read * 2)
                                broadcastPacket(PKT_AUDIO, System.currentTimeMillis(), pkt)
                            }
                        }
                    } else {
                        delay(12L)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { aacAudioEncoder?.stop() }
                runCatching { aacAudioEncoder?.release() }
                aacAudioEncoder = null
                aacConfigPacket = null
                runCatching { localAr?.stop() }
                runCatching { localAr?.release() }
                runCatching { localNs?.release() }
                runCatching { localEc?.release() }
                runCatching { localAg?.release() }
                if (audioRecord === localAr) audioRecord = null
                if (noiseSuppressor === localNs) noiseSuppressor = null
                if (echoCanceler === localEc) echoCanceler = null
                if (autoGain === localAg) autoGain = null
            }
        }
    }

    fun stop() {
        _isRunning.value = false
        camSessionGen.incrementAndGet()
        videoSending.set(false)
        // Stop AudioRecord first to unblock ar.read(), let audioJob.finally release it safely!
        runCatching { audioRecord?.stop() }
        acceptJob?.cancel()
        beaconJob?.cancel()
        audioJob?.cancel()
        acceptJob = null
        beaconJob = null
        audioJob = null
        synchronized(h264Lock) {
            runCatching { h264InputSurface?.release() }
            runCatching { h264Encoder?.stop() }
            runCatching { h264Encoder?.release() }
            h264InputSurface = null
            h264Encoder = null
            h264ConfigPacket = null
        }
        aacConfigPacket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        for (c in clients) runCatching { c.socket.close() }
        clients.clear()
        _connectedClients.value = 0
        _sentFps.value = 0
        _micLevelNorm.value = 0f

        runCatching {
            analysisUseCase?.clearAnalyzer()
            boundProvider?.unbindAll()
        }
        analysisUseCase = null
        boundProvider = null

        synchronized(previewLock) {
            previewBmp = null
        }
    }
}

/**
 * Connects to a SLATE Remote Cam/Mic Sender over Wi-Fi, Hotspot, or USB Tethering/ADB,
 * decodes live video frames + PCM audio, and continuously measures RTT latency for 0ms sync offset.
 */
class RemoteCamMicReceiver {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _statusText = MutableStateFlow("Disconnected")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _measuredRttMs = MutableStateFlow(0L)
    val measuredRttMs: StateFlow<Long> = _measuredRttMs.asStateFlow()

    private val _recommendedSyncOffsetMs = MutableStateFlow(45L)
    val recommendedSyncOffsetMs: StateFlow<Long> = _recommendedSyncOffsetMs.asStateFlow()

    private val _receivedFps = MutableStateFlow(0)
    val receivedFps: StateFlow<Int> = _receivedFps.asStateFlow()

    private val _micLevelNorm = MutableStateFlow(0f)
    val micLevelNorm: StateFlow<Float> = _micLevelNorm.asStateFlow()

    private val _previewTick = MutableStateFlow(0L)
    val previewTick: StateFlow<Long> = _previewTick.asStateFlow()

    private val _jitterMs = MutableStateFlow(0L)
    val jitterMs: StateFlow<Long> = _jitterMs.asStateFlow()

    private val _streamCodecLabel = MutableStateFlow("Auto")
    val streamCodecLabel: StateFlow<String> = _streamCodecLabel.asStateFlow()

    private var socket: Socket? = null
    private var connJob: Job? = null
    private var pingJob: Job? = null

    private var h264Decoder: MediaCodec? = null
    private var h264DecWidth = 0
    private var h264DecHeight = 0
    private var aacDecoder: MediaCodec? = null

    private val frameLock = Any()
    @Volatile private var latestBmp: Bitmap? = null

    // Adaptive RFC-3550 jitter buffer around a circular PCM ShortArray (~1.5s at 44.1kHz)
    private val audioBufLock = Any()
    private val pcmRing = ShortArray(65536)
    private var ringHead = 0
    private var ringTail = 0
    private var ringCount = 0
    private var targetJitterSamples = 1540 // ~35ms initial cushion
    private var jitterBufferingActive = true
    private var lastAudioArrivalMs = 0L
    private var lastAudioSenderTs = 0L
    private var estimatedJitterMs = 12.0

    fun getLatestBitmapUnsafe(): Bitmap? = synchronized(frameLock) { latestBmp?.takeIf { !it.isRecycled } }

    private fun updateAdaptiveJitter(senderTsMs: Long) {
        val now = System.currentTimeMillis()
        if (lastAudioArrivalMs > 0L && lastAudioSenderTs > 0L) {
            val arrivalDelta = now - lastAudioArrivalMs
            val senderDelta = senderTsMs - lastAudioSenderTs
            val d = kotlin.math.abs(arrivalDelta - senderDelta).toDouble().coerceAtMost(250.0)
            estimatedJitterMs += (d - estimatedJitterMs) / 16.0
            val jRounded = estimatedJitterMs.toLong().coerceIn(0L, 250L)
            _jitterMs.value = jRounded
            val targetMs = (25L + (jRounded * 2L)).coerceIn(25L, 180L)
            targetJitterSamples = ((targetMs * 44100L) / 1000L).toInt()
            val rtt = _measuredRttMs.value
            _recommendedSyncOffsetMs.value = ((rtt / 2L) + targetMs).coerceIn(15L, 320L)
        }
        lastAudioArrivalMs = now
        lastAudioSenderTs = senderTsMs
    }

    private fun pushDecodedPcm(samples: ShortArray, count: Int) {
        if (count <= 0) return
        var sumSq = 0.0
        synchronized(audioBufLock) {
            for (i in 0 until count) {
                val s = samples[i]
                sumSq += (s * s).toDouble()
                if (ringCount >= pcmRing.size) {
                    ringTail = (ringTail + 1) % pcmRing.size
                    ringCount--
                }
                pcmRing[ringHead] = s
                ringHead = (ringHead + 1) % pcmRing.size
                ringCount++
            }
            // Trim excess burst if queue exceeds 3x adaptive jitter target to avoid latency drift
            val maxAllowed = (targetJitterSamples * 3).coerceAtLeast(8192)
            if (ringCount > maxAllowed) {
                val drop = ringCount - targetJitterSamples * 2
                ringTail = (ringTail + drop) % pcmRing.size
                ringCount -= drop
            }
            if (jitterBufferingActive && ringCount >= targetJitterSamples) {
                jitterBufferingActive = false
            }
        }
        val rms = kotlin.math.sqrt(sumSq / count).toFloat()
        _micLevelNorm.value = (rms / 7000f).coerceIn(0f, 1f)
    }

    private fun imageYuv420ToBitmap(img: android.media.Image): Bitmap? {
        val w = img.width
        val h = img.height
        if (w <= 0 || h <= 0 || img.planes.size < 3) return null
        val yPlane = img.planes[0]
        val uPlane = img.planes[1]
        val vPlane = img.planes[2]
        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer
        val yRowStride = yPlane.rowStride
        val uvRowStride = uPlane.rowStride
        val uvPixStride = uPlane.pixelStride
        val pixels = IntArray(w * h)
        for (row in 0 until h) {
            val yRowOff = row * yRowStride
            val uvRowOff = (row shr 1) * uvRowStride
            for (col in 0 until w) {
                val yVal = (yBuf.get(yRowOff + col).toInt() and 0xFF) - 16
                val uvOff = uvRowOff + (col shr 1) * uvPixStride
                val uVal = (uBuf.get(uvOff).toInt() and 0xFF) - 128
                val vVal = (vBuf.get(uvOff).toInt() and 0xFF) - 128
                val yScaled = if (yVal < 0) 0 else yVal * 298
                val r = ((yScaled + 409 * vVal + 128) shr 8).coerceIn(0, 255)
                val g = ((yScaled - 100 * uVal - 208 * vVal + 128) shr 8).coerceIn(0, 255)
                val b = ((yScaled + 516 * uVal + 128) shr 8).coerceIn(0, 255)
                pixels[row * w + col] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun releaseDecoders() {
        runCatching { h264Decoder?.stop() }
        runCatching { h264Decoder?.release() }
        h264Decoder = null
        h264DecWidth = 0
        h264DecHeight = 0
        runCatching { aacDecoder?.stop() }
        runCatching { aacDecoder?.release() }
        aacDecoder = null
    }

    fun connect(hostIp: String, port: Int = SLATE_REMOTE_AV_PORT) {
        disconnect()
        val cleanIp = hostIp.trim().ifBlank { "127.0.0.1" }
        _statusText.value = "Connecting to $cleanIp:$port..."
        connJob = scope.launch {
            try {
                val sock = Socket()
                sock.tcpNoDelay = true
                sock.connect(InetSocketAddress(cleanIp, port), 5000)
                socket = sock
                _isConnected.value = true
                _statusText.value = "Connected ($cleanIp)"

                val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), 4096))
                val dis = DataInputStream(BufferedInputStream(sock.getInputStream(), 65536))

                pingJob = scope.launch {
                    while (isActive && !sock.isClosed) {
                        runCatching {
                            val payload = ByteArray(8)
                            ByteBuffer.wrap(payload).putLong(System.currentTimeMillis())
                            synchronized(dos) {
                                dos.writeByte(PKT_PING.toInt())
                                dos.writeLong(System.currentTimeMillis())
                                dos.writeInt(8)
                                dos.write(payload)
                                dos.flush()
                            }
                        }
                        delay(1500L)
                    }
                }

                var fpsCount = 0
                var fpsWindow = System.currentTimeMillis()
                val decInfo = MediaCodec.BufferInfo()
                val aacInfo = MediaCodec.BufferInfo()
                var h264PtsUs = 0L
                var aacPtsUs = 0L
                while (isActive && !sock.isClosed) {
                    val type = dis.readByte()
                    val senderTs = dis.readLong()
                    val len = dis.readInt().coerceIn(0, 4 * 1024 * 1024)
                    val payload = if (len > 0) ByteArray(len).also { dis.readFully(it) } else ByteArray(0)

                    when (type) {
                        PKT_VIDEO_H264_CONFIG -> {
                            runCatching {
                                val cdis = DataInputStream(payload.inputStream())
                                val w = cdis.readInt().coerceIn(160, 1920)
                                val h = cdis.readInt().coerceIn(120, 1920)
                                val s0 = cdis.readInt().coerceIn(0, 8192)
                                val b0 = ByteArray(s0).also { if (s0 > 0) cdis.readFully(it) }
                                val s1 = cdis.readInt().coerceIn(0, 8192)
                                val b1 = ByteArray(s1).also { if (s1 > 0) cdis.readFully(it) }
                                runCatching { h264Decoder?.stop() }
                                runCatching { h264Decoder?.release() }
                                val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
                                    setInteger(MediaFormat.KEY_COLOR_FORMAT, android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                                    if (b0.isNotEmpty()) setByteBuffer("csd-0", ByteBuffer.wrap(b0))
                                    if (b1.isNotEmpty()) setByteBuffer("csd-1", ByteBuffer.wrap(b1))
                                }
                                val dec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
                                dec.configure(fmt, null, null, 0)
                                dec.start()
                                h264Decoder = dec
                                h264DecWidth = w
                                h264DecHeight = h
                                _streamCodecLabel.value = if (aacDecoder != null) "H.264 + AAC" else "H.264"
                            }
                        }
                        PKT_VIDEO_H264_NAL -> {
                            val dec = h264Decoder
                            if (dec != null && payload.isNotEmpty()) {
                                runCatching {
                                    val inIdx = dec.dequeueInputBuffer(5_000L)
                                    if (inIdx >= 0) {
                                        dec.getInputBuffer(inIdx)?.let { ib ->
                                            ib.clear()
                                            val n = min(ib.remaining(), payload.size)
                                            ib.put(payload, 0, n)
                                            dec.queueInputBuffer(inIdx, 0, n, h264PtsUs, 0)
                                            h264PtsUs += 33_333L
                                        }
                                    }
                                    while (true) {
                                        val outIdx = dec.dequeueOutputBuffer(decInfo, 0L)
                                        if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                                        if (outIdx >= 0) {
                                            val img = runCatching { dec.getOutputImage(outIdx) }.getOrNull()
                                            val bmp = if (img != null) {
                                                try { imageYuv420ToBitmap(img) } finally { img.close() }
                                            } else null
                                            dec.releaseOutputBuffer(outIdx, false)
                                            if (bmp != null) {
                                                synchronized(frameLock) { latestBmp = bmp }
                                                _previewTick.value = System.nanoTime()
                                                fpsCount++
                                                val now = System.currentTimeMillis()
                                                if (now - fpsWindow >= 1000L) {
                                                    _receivedFps.value = fpsCount
                                                    fpsCount = 0
                                                    fpsWindow = now
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        PKT_VIDEO -> {
                            _streamCodecLabel.value = if (aacDecoder != null) "JPEG + AAC" else "JPEG + PCM"
                            val bmp = BitmapFactory.decodeByteArray(payload, 0, payload.size)
                            if (bmp != null) {
                                synchronized(frameLock) {
                                    latestBmp = bmp
                                }
                                _previewTick.value = System.nanoTime()
                                fpsCount++
                                val now = System.currentTimeMillis()
                                if (now - fpsWindow >= 1000L) {
                                    _receivedFps.value = fpsCount
                                    fpsCount = 0
                                    fpsWindow = now
                                }
                            }
                        }
                        PKT_AUDIO_AAC_CONFIG -> {
                            runCatching {
                                runCatching { aacDecoder?.stop() }
                                runCatching { aacDecoder?.release() }
                                val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, 44100, 1).apply {
                                    setInteger(MediaFormat.KEY_IS_ADTS, 0)
                                    if (payload.isNotEmpty()) setByteBuffer("csd-0", ByteBuffer.wrap(payload))
                                }
                                val dec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                                dec.configure(fmt, null, null, 0)
                                dec.start()
                                aacDecoder = dec
                                _streamCodecLabel.value = if (h264Decoder != null) "H.264 + AAC" else "AAC"
                            }
                        }
                        PKT_AUDIO_AAC_FRAME -> {
                            updateAdaptiveJitter(senderTs)
                            val dec = aacDecoder
                            if (dec != null && payload.isNotEmpty()) {
                                runCatching {
                                    val inIdx = dec.dequeueInputBuffer(5_000L)
                                    if (inIdx >= 0) {
                                        dec.getInputBuffer(inIdx)?.let { ib ->
                                            ib.clear()
                                            val n = min(ib.remaining(), payload.size)
                                            ib.put(payload, 0, n)
                                            dec.queueInputBuffer(inIdx, 0, n, aacPtsUs, 0)
                                            aacPtsUs += 23_220L
                                        }
                                    }
                                    while (true) {
                                        val outIdx = dec.dequeueOutputBuffer(aacInfo, 0L)
                                        if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                                        if (outIdx >= 0) {
                                            val ob = dec.getOutputBuffer(outIdx)
                                            if (ob != null && aacInfo.size >= 2) {
                                                ob.position(aacInfo.offset)
                                                ob.limit(aacInfo.offset + aacInfo.size)
                                                val sampleCount = aacInfo.size / 2
                                                val pcmOut = ShortArray(sampleCount)
                                                ob.order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcmOut)
                                                pushDecodedPcm(pcmOut, sampleCount)
                                            }
                                            dec.releaseOutputBuffer(outIdx, false)
                                        }
                                    }
                                }
                            }
                        }
                        PKT_AUDIO -> {
                            updateAdaptiveJitter(senderTs)
                            val sampleCount = payload.size / 2
                            if (sampleCount > 0) {
                                val pcmOut = ShortArray(sampleCount)
                                for (i in 0 until sampleCount) {
                                    val lo = payload[i * 2].toInt() and 0xFF
                                    val hi = payload[i * 2 + 1].toInt()
                                    pcmOut[i] = ((hi shl 8) or lo).toShort()
                                }
                                pushDecodedPcm(pcmOut, sampleCount)
                            }
                        }
                        PKT_PONG -> {
                            if (payload.size >= 8) {
                                val sentMs = ByteBuffer.wrap(payload).long
                                val rtt = (System.currentTimeMillis() - sentMs).coerceIn(1L, 2000L)
                                _measuredRttMs.value = rtt
                                val jitterBufMs = ((targetJitterSamples * 1000L) / 44100L).coerceIn(25L, 180L)
                                _recommendedSyncOffsetMs.value = ((rtt / 2L) + jitterBufMs).coerceIn(15L, 320L)
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                _statusText.value = "Disconnected: ${t.message ?: "Connection closed"}"
            } finally {
                _isConnected.value = false
                _receivedFps.value = 0
                _micLevelNorm.value = 0f
                pingJob?.cancel()
                pingJob = null
                releaseDecoders()
                runCatching { socket?.close() }
                socket = null
            }
        }
    }

    fun readAudioSamples(out: ShortArray, requested: Int): Int {
        synchronized(audioBufLock) {
            if (jitterBufferingActive && ringCount < targetJitterSamples) {
                for (i in 0 until requested) out[i] = 0
                return requested
            }
            val avail = min(requested, ringCount)
            for (i in 0 until avail) {
                out[i] = pcmRing[ringTail]
                ringTail = (ringTail + 1) % pcmRing.size
            }
            ringCount -= avail
            if (avail == 0) {
                jitterBufferingActive = true
            }
            // Zero-fill any remainder so audio encoder timing remains rock-steady
            for (i in avail until requested) out[i] = 0
            return requested
        }
    }

    fun clearAudioBuffer() {
        synchronized(audioBufLock) {
            ringHead = 0
            ringTail = 0
            ringCount = 0
            jitterBufferingActive = true
            lastAudioArrivalMs = 0L
            lastAudioSenderTs = 0L
            estimatedJitterMs = 12.0
            targetJitterSamples = 1540
        }
    }

    fun disconnect() {
        pingJob?.cancel()
        pingJob = null
        connJob?.cancel()
        connJob = null
        releaseDecoders()
        runCatching { socket?.close() }
        socket = null
        _isConnected.value = false
        _receivedFps.value = 0
        _micLevelNorm.value = 0f
        _jitterMs.value = 0L
        _statusText.value = "Disconnected"
        clearAudioBuffer()
        synchronized(frameLock) {
            latestBmp = null
        }
    }
}

/**
 * Lists SLATE recordings, exports chapter `.txt`/`.srt` files, and performs lossless
 * MediaExtractor + MediaMuxer start/end video trimming directly on device.
 */
object RecordingLibraryManager {
    suspend fun listSavedRecordings(context: Context): List<SavedRecordingItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<SavedRecordingItem>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val proj = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.RELATIVE_PATH
            )
            val sel = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
            val args = arrayOf("%SLATE%")
            runCatching {
                context.contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    proj,
                    sel,
                    args,
                    "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                    val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                    val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                    val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                    while (c.moveToNext()) {
                        val id = c.getLong(idCol)
                        val name = c.getString(nameCol) ?: "Slate_Rec.mp4"
                        val uri = Uri.withAppendedPath(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id.toString())
                        items.add(
                            SavedRecordingItem(
                                displayName = name,
                                uri = uri,
                                localPath = null,
                                sizeBytes = c.getLong(sizeCol),
                                durationMs = c.getLong(durCol),
                                dateAddedSec = c.getLong(dateCol)
                            )
                        )
                    }
                }
            }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "SLATE")
            dir.listFiles { f -> f.isFile && f.extension.equals("mp4", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.forEach { f ->
                    val dur = runCatching {
                        val mmr = MediaMetadataRetriever()
                        mmr.setDataSource(f.absolutePath)
                        val d = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        mmr.release()
                        d
                    }.getOrDefault(0L)
                    items.add(
                        SavedRecordingItem(
                            displayName = f.name,
                            uri = Uri.fromFile(f),
                            localPath = f.absolutePath,
                            sizeBytes = f.length(),
                            durationMs = dur,
                            dateAddedSec = f.lastModified() / 1000L
                        )
                    )
                }
        }
        items
    }

    suspend fun deleteRecording(context: Context, item: SavedRecordingItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (item.localPath != null) {
                File(item.localPath).delete()
            } else {
                context.contentResolver.delete(item.uri, null, null) > 0
            }
        }.getOrDefault(false)
    }

    suspend fun trimRecording(
        context: Context,
        source: SavedRecordingItem,
        startMs: Long,
        endMs: Long
    ): SavedRecordingItem? = withContext(Dispatchers.IO) {
        if (endMs <= startMs + 400L) return@withContext null
        val tempOut = File(
            context.cacheDir,
            "trimmed_${System.currentTimeMillis()}_${source.displayName}"
        )
        val ok = runCatching {
            val extractor = MediaExtractor()
            var muxer: MediaMuxer? = null
            var muxerStarted = false
            var wroteAny = false
            try {
                if (source.localPath != null) {
                    extractor.setDataSource(source.localPath)
                } else {
                    extractor.setDataSource(context, source.uri, null)
                }

                val trackCount = extractor.trackCount
                muxer = MediaMuxer(tempOut.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val indexMap = HashMap<Int, Int>(trackCount)
                var bufferSize = 512 * 1024
                var hasVideo = false

                for (i in 0 until trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                        if (mime.startsWith("video/")) hasVideo = true
                        extractor.selectTrack(i)
                        val dstIdx = muxer.addTrack(fmt)
                        indexMap[i] = dstIdx
                        if (fmt.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            val maxSz = fmt.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                            if (maxSz > bufferSize) bufferSize = maxSz
                        }
                    }
                }
                if (indexMap.isEmpty()) return@runCatching false

                val startUs = startMs * 1000L
                val endUs = endMs * 1000L
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                muxer.start()
                muxerStarted = true

                val buf = ByteBuffer.allocate(bufferSize)
                val info = MediaCodec.BufferInfo()
                var basePtsUs = -1L

                while (true) {
                    info.offset = 0
                    info.size = extractor.readSampleData(buf, 0)
                    if (info.size < 0) break
                    val samplePtsUs = extractor.sampleTime
                    if (samplePtsUs > endUs) break
                    if (hasVideo && basePtsUs < 0L) {
                        val trackIdx = extractor.sampleTrackIndex
                        val mime = extractor.getTrackFormat(trackIdx).getString(MediaFormat.KEY_MIME) ?: ""
                        if (mime.startsWith("video/")) {
                            basePtsUs = samplePtsUs
                        }
                    } else if (!hasVideo && basePtsUs < 0L) {
                        basePtsUs = samplePtsUs
                    }
                    if (basePtsUs >= 0L) {
                        val trackIdx = extractor.sampleTrackIndex
                        val dstTrack = indexMap[trackIdx]
                        if (dstTrack != null) {
                            info.presentationTimeUs = (samplePtsUs - basePtsUs).coerceAtLeast(0L)
                            info.flags = extractor.sampleFlags
                            muxer.writeSampleData(dstTrack, buf, info)
                            wroteAny = true
                        }
                    }
                    extractor.advance()
                }
                wroteAny && tempOut.exists() && tempOut.length() > 1024L
            } finally {
                if (muxerStarted) runCatching { muxer?.stop() }
                runCatching { muxer?.release() }
                runCatching { extractor.release() }
            }
        }.getOrDefault(false)

        if (!ok) {
            tempOut.delete()
            return@withContext null
        }

        val stamp = SimpleDateFormat("HHmmss", Locale.US).format(Date())
        val trimmedName = source.displayName.removeSuffix(".mp4") + "_trim_$stamp.mp4"
        val savedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cv = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, trimmedName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/SLATE")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val u = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv)
            if (u != null) {
                resolver.openOutputStream(u)?.use { out ->
                    FileInputStream(tempOut).use { inp -> inp.copyTo(out) }
                }
                cv.clear()
                cv.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(u, cv, null, null)
            }
            u
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "SLATE").apply { mkdirs() }
            val dest = File(dir, trimmedName)
            tempOut.copyTo(dest, overwrite = true)
            Uri.fromFile(dest)
        }
        val size = tempOut.length()
        tempOut.delete()
        if (savedUri == null) return@withContext null
        SavedRecordingItem(
            displayName = trimmedName,
            uri = savedUri,
            localPath = if (savedUri.scheme == "file") savedUri.path else null,
            sizeBytes = size,
            durationMs = (endMs - startMs).coerceAtLeast(0L),
            dateAddedSec = System.currentTimeMillis() / 1000L
        )
    }

    fun formatChaptersText(chapters: List<Pair<Long, String>>): String {
        if (chapters.isEmpty()) return ""
        return chapters.joinToString("\n") { (sec, title) ->
            val m = sec / 60L
            val s = sec % 60L
            String.format(Locale.US, "%02d:%02d %s", m, s, title)
        }
    }

    fun formatChaptersSrt(chapters: List<Pair<Long, String>>, totalSec: Long): String {
        if (chapters.isEmpty()) return ""
        fun fmtSrt(sec: Long): String {
            val h = sec / 3600L
            val m = (sec % 3600L) / 60L
            val s = sec % 60L
            return String.format(Locale.US, "%02d:%02d:%02d,000", h, m, s)
        }
        return buildString {
            chapters.forEachIndexed { idx, (startSec, title) ->
                val endSec = chapters.getOrNull(idx + 1)?.first?.coerceAtLeast(startSec + 2L)
                    ?: totalSec.coerceAtLeast(startSec + 4L)
                append(idx + 1).append('\n')
                append(fmtSrt(startSec)).append(" --> ").append(fmtSrt(endSec)).append('\n')
                append(title).append("\n\n")
            }
        }
    }

    fun resolveShareUri(context: Context, item: SavedRecordingItem): Uri {
        val lp = item.localPath
        if (lp != null && item.uri.scheme == "file") {
            return runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(lp))
            }.getOrDefault(item.uri)
        }
        return item.uri
    }

    suspend fun saveTextCompanionFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String
    ): Uri? = withContext(Dispatchers.IO) {
        if (content.isBlank()) return@withContext null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val safeMime = if (mimeType.equals("application/x-subrip", ignoreCase = true)) "text/plain" else mimeType
                val cv = ContentValues().apply {
                    put(MediaStore.Files.FileColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.Files.FileColumns.MIME_TYPE, safeMime)
                    put(MediaStore.Files.FileColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/SLATE/Chapters")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Files.getContentUri("external"), cv) ?: return@runCatching null
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                uri
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    "SLATE/Chapters"
                ).apply { mkdirs() }
                val f = File(dir, fileName)
                f.writeText(content, Charsets.UTF_8)
                Uri.fromFile(f)
            }
        }.getOrNull()
    }
}
