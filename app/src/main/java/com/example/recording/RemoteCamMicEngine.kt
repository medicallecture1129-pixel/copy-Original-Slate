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
import java.security.MessageDigest
import java.security.SecureRandom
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
private const val PKT_AUTH: Byte = 5
private const val PKT_AUTH_OK: Byte = 6
private const val PKT_AUTH_FAIL: Byte = 7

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

    /**
     * One-time 6-digit pairing code for this sender session. A receiver must
     * present it as its first packet; no audio/video is sent before that.
     * Regenerated on every start(), cleared on stop(). UI should display it
     * next to the IP addresses (it is also appended to localIps as a
     * "Pairing code" row so existing UI shows it without changes).
     * NOTE: this is authentication only — the stream itself is still
     * unencrypted on the local network.
     */
    private val _pairingCode = MutableStateFlow("")
    val pairingCode: StateFlow<String> = _pairingCode.asStateFlow()
    @Volatile private var authFailCount = 0
    @Volatile private var authLockoutUntilMs = 0L

    private val _sentFps = MutableStateFlow(0)
    val sentFps: StateFlow<Int> = _sentFps.asStateFlow()

    private val _micLevelNorm = MutableStateFlow(0f)
    val micLevelNorm: StateFlow<Float> = _micLevelNorm.asStateFlow()

    private val _previewTick = MutableStateFlow(0L)
    val previewTick: StateFlow<Long> = _previewTick.asStateFlow()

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
    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var autoGain: AutomaticGainControl? = null
    private val voiceCanceller = VoiceNoiseCanceller()

    @Volatile private var previewBmp: Bitmap? = null
    private val previewLock = Any()

    private class ClientConn(val socket: Socket, val out: DataOutputStream) {
        val writeLock = Any()
        val authenticated = AtomicBoolean(false)
    }

    private fun updateClientCount() {
        _connectedClients.value = clients.count { it.authenticated.get() }
    }

    private fun publishLocalIps() {
        val ips = RecordingDeviceUtils.getLocalIpv4Addresses()
        val code = _pairingCode.value
        _localIps.value = if (code.isBlank()) ips else ips + ("Pairing code" to code)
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
        _pairingCode.value = "%06d".format(SecureRandom().nextInt(1_000_000))
        authFailCount = 0
        authLockoutUntilMs = 0L
        publishLocalIps()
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
                    if (!conn.authenticated.get()) {
                        // First packet must be the pairing code. Anything else
                        // (including old unauthenticated receivers) is rejected
                        // before a single audio/video packet is sent.
                        val presented = if (type == PKT_AUTH) {
                            String(payload, Charsets.UTF_8).trim()
                        } else ""
                        val expected = _pairingCode.value
                        val lockedOut = System.currentTimeMillis() < authLockoutUntilMs
                        val ok = !lockedOut && expected.isNotBlank() &&
                            MessageDigest.isEqual(
                                presented.toByteArray(Charsets.UTF_8),
                                expected.toByteArray(Charsets.UTF_8)
                            )
                        if (ok) {
                            conn.authenticated.set(true)
                            authFailCount = 0
                            updateClientCount()
                            sendPacket(conn, PKT_AUTH_OK, System.currentTimeMillis(), ByteArray(0))
                            continue
                        }
                        authFailCount++
                        if (authFailCount >= 5) {
                            authLockoutUntilMs = System.currentTimeMillis() + 60_000L
                            authFailCount = 0
                        }
                        sendPacket(conn, PKT_AUTH_FAIL, System.currentTimeMillis(), ByteArray(0))
                        break
                    }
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
            updateClientCount()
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
            updateClientCount()
        }
    }

    private fun broadcastPacket(type: Byte, tsMs: Long, payload: ByteArray) {
        for (c in clients) {
            if (c.authenticated.get()) sendPacket(c, type, tsMs, payload)
        }
    }

    private fun startBeacon() {
        beaconJob = scope.launch {
            val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(28)
            val ds = runCatching { DatagramSocket().apply { broadcast = true } }.getOrNull() ?: return@launch
            try {
                while (isActive && _isRunning.value) {
                    val ips = RecordingDeviceUtils.getLocalIpv4Addresses()
                    publishLocalIps()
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

                                if (clients.any { it.authenticated.get() } && videoSending.compareAndSet(false, true)) {
                                    val baos = ByteArrayOutputStream(32768)
                                    finalBmp.compress(Bitmap.CompressFormat.JPEG, 66, baos)
                                    val jpeg = baos.toByteArray()
                                    val tsMs = System.currentTimeMillis()
                                    scope.launch {
                                        try {
                                            broadcastPacket(PKT_VIDEO, tsMs, jpeg)
                                        } finally {
                                            videoSending.set(false)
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

                val pcm = ShortArray(1024)
                val bytes = ByteArray(pcm.size * 2)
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
                        if (clients.any { it.authenticated.get() }) {
                            val pkt = bytes.copyOf(read * 2)
                            broadcastPacket(PKT_AUDIO, System.currentTimeMillis(), pkt)
                        }
                    } else {
                        delay(12L)
                    }
                }
            } catch (_: Throwable) {
            } finally {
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
        _pairingCode.value = ""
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

    private var socket: Socket? = null
    private var connJob: Job? = null
    private var pingJob: Job? = null

    private val frameLock = Any()
    @Volatile private var latestBmp: Bitmap? = null

    // Lock-protected circular PCM ShortArray buffer (~1.5s capacity at 44.1kHz)
    private val audioBufLock = Any()
    private val pcmRing = ShortArray(65536)
    private var ringHead = 0
    private var ringTail = 0
    private var ringCount = 0

    fun getLatestBitmapUnsafe(): Bitmap? = synchronized(frameLock) { latestBmp?.takeIf { !it.isRecycled } }

    /**
     * Connects and authenticates with the sender's one-time pairing code.
     * [pairingCode] may be passed directly, or embedded in [hostIp] as
     * "192.168.1.5:123456" (so the existing single IP text field can carry it
     * until the UI gets a dedicated code field).
     */
    fun connect(hostIp: String, port: Int = SLATE_REMOTE_AV_PORT, pairingCode: String = "") {
        disconnect()
        val rawHost = hostIp.trim().ifBlank { "127.0.0.1" }
        val embeddedCode = rawHost.substringAfter(':', "").trim()
            .takeIf { it.length == 6 && it.all { ch -> ch.isDigit() } }
        val cleanIp = if (embeddedCode != null) rawHost.substringBefore(':').trim() else rawHost
        val code = pairingCode.trim().ifBlank { embeddedCode ?: "" }
        _statusText.value = "Connecting to $cleanIp:$port..."
        connJob = scope.launch {
            var authFailed = false
            try {
                val sock = Socket()
                sock.tcpNoDelay = true
                sock.connect(InetSocketAddress(cleanIp, port), 5000)
                socket = sock

                val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), 4096))
                val dis = DataInputStream(BufferedInputStream(sock.getInputStream(), 65536))

                // Authenticate first; sender sends no audio/video before this.
                val codeBytes = code.toByteArray(Charsets.UTF_8)
                synchronized(dos) {
                    dos.writeByte(PKT_AUTH.toInt())
                    dos.writeLong(System.currentTimeMillis())
                    dos.writeInt(codeBytes.size)
                    if (codeBytes.isNotEmpty()) dos.write(codeBytes)
                    dos.flush()
                }
                _statusText.value = "Authenticating with pairing code..."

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
                while (isActive && !sock.isClosed) {
                    val type = dis.readByte()
                    dis.readLong() // sender timestamp
                    val len = dis.readInt().coerceIn(0, 4 * 1024 * 1024)
                    val payload = if (len > 0) ByteArray(len).also { dis.readFully(it) } else ByteArray(0)

                    when (type) {
                        PKT_AUTH_OK -> {
                            _isConnected.value = true
                            _statusText.value = "Connected ($cleanIp)"
                        }
                        PKT_AUTH_FAIL -> {
                            authFailed = true
                            _statusText.value =
                                "Pairing code required/wrong: on the sender check the 6-digit code, " +
                                "then enter IP:code here (e.g. $cleanIp:123456)."
                            break
                        }
                        PKT_VIDEO -> {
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
                        PKT_AUDIO -> {
                            val sampleCount = payload.size / 2
                            if (sampleCount > 0) {
                                var sumSq = 0.0
                                synchronized(audioBufLock) {
                                    for (i in 0 until sampleCount) {
                                        val lo = payload[i * 2].toInt() and 0xFF
                                        val hi = payload[i * 2 + 1].toInt()
                                        val s = ((hi shl 8) or lo).toShort()
                                        sumSq += (s * s).toDouble()
                                        if (ringCount >= pcmRing.size) {
                                            ringTail = (ringTail + 1) % pcmRing.size
                                            ringCount--
                                        }
                                        pcmRing[ringHead] = s
                                        ringHead = (ringHead + 1) % pcmRing.size
                                        ringCount++
                                    }
                                }
                                val rms = kotlin.math.sqrt(sumSq / sampleCount).toFloat()
                                _micLevelNorm.value = (rms / 7000f).coerceIn(0f, 1f)
                            }
                        }
                        PKT_PONG -> {
                            if (payload.size >= 8) {
                                val sentMs = ByteBuffer.wrap(payload).long
                                val rtt = (System.currentTimeMillis() - sentMs).coerceIn(1L, 2000L)
                                _measuredRttMs.value = rtt
                                // One-way transport + JPEG decode cushion (~20ms) gives tight 0ms Pen-to-AV alignment
                                _recommendedSyncOffsetMs.value = ((rtt / 2L) + 20L).coerceIn(10L, 300L)
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                if (!authFailed) {
                    _statusText.value = "Disconnected: ${t.message ?: "Connection closed"}"
                }
            } finally {
                _isConnected.value = false
                _receivedFps.value = 0
                _micLevelNorm.value = 0f
                pingJob?.cancel()
                pingJob = null
                runCatching { socket?.close() }
                socket = null
            }
        }
    }

    fun readAudioSamples(out: ShortArray, requested: Int): Int {
        synchronized(audioBufLock) {
            val avail = min(requested, ringCount)
            for (i in 0 until avail) {
                out[i] = pcmRing[ringTail]
                ringTail = (ringTail + 1) % pcmRing.size
            }
            ringCount -= avail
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
        }
    }

    fun disconnect() {
        pingJob?.cancel()
        pingJob = null
        connJob?.cancel()
        connJob = null
        runCatching { socket?.close() }
        socket = null
        _isConnected.value = false
        _receivedFps.value = 0
        _micLevelNorm.value = 0f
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
            localPath = if (savedUri.scheme.equals("file", ignoreCase = true)) savedUri.path else null,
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
        if (lp != null && item.uri.scheme.equals("file", ignoreCase = true)) {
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
