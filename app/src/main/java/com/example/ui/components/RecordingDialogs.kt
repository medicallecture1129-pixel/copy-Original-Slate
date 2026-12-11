package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.i18n.LocalAppStrings
import com.example.recording.FacecamSourceOption
import com.example.recording.PipCorner
import com.example.recording.PipShape
import com.example.recording.RecordingAspectRatio
import com.example.recording.RecordingAudioSourceOption
import com.example.recording.RecordingCameraMode
import com.example.recording.RecordingConfig
import com.example.recording.RecordingDeviceUtils
import com.example.recording.RecordingLibraryManager
import com.example.recording.RecordingQualityPreset
import com.example.recording.RecordingVideoCodec
import com.example.recording.RemoteCamDiscovery
import com.example.recording.RemoteCamMicReceiver
import com.example.recording.RemoteCamMicSender
import com.example.recording.SLATE_REMOTE_AV_PORT
import com.example.recording.SavedRecordingItem
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateToggleChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sqrt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassRecordingSetupDialog(
    initialConfig: RecordingConfig = RecordingConfig(),
    remoteReceiver: RemoteCamMicReceiver? = null,
    isFullscreen: Boolean = false,
    onStartRecording: (RecordingConfig) -> Unit,
    onOpenSenderMode: () -> Unit = {},
    onOpenRecordingsLibrary: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val slateTheme = LocalSlateTheme.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var aspectRatio by remember { mutableStateOf(initialConfig.aspectRatio) }
    var audioSource by remember { mutableStateOf(initialConfig.audioSource) }
    var facecamSource by remember { mutableStateOf(initialConfig.facecamSource) }
    var pipCorner by remember { mutableStateOf(initialConfig.pipCorner) }
    var pipShape by remember { mutableStateOf(initialConfig.pipShape) }
    var pipSizeFraction by remember { mutableFloatStateOf(initialConfig.pipSizeFraction) }
    var fps by remember { mutableIntStateOf(initialConfig.fps) }
    var quality by remember { mutableStateOf(initialConfig.quality) }
    var codec by remember { mutableStateOf(initialConfig.codec) }
    var cameraMode by remember { mutableStateOf(initialConfig.cameraMode) }
    var captureLaser by remember { mutableStateOf(initialConfig.captureLaserAndSpotlight) }
    var countdownSec by remember { mutableIntStateOf(initialConfig.countdownSec) }
    var watermarkText by remember { mutableStateOf(initialConfig.watermarkText) }
    var introCardEnabled by remember { mutableStateOf(initialConfig.introCardEnabled) }
    var autoChaptersEnabled by remember { mutableStateOf(initialConfig.autoChaptersEnabled) }
    var syncOffsetMs by remember { mutableFloatStateOf(initialConfig.syncOffsetMs.toFloat()) }
    var remoteIp by remember { mutableStateOf(initialConfig.remoteHostIp) }
    var cleanRecordHideUi by remember { mutableStateOf(initialConfig.cleanRecordHideUi) }
    var teleprompterEnabled by remember { mutableStateOf(initialConfig.teleprompterEnabled) }
    var teleprompterText by remember { mutableStateOf(initialConfig.teleprompterText) }
    var micGain by remember { mutableFloatStateOf(initialConfig.initialMicGain.coerceIn(0.5f, 2.0f)) }
    var isTestingMic by remember { mutableStateOf(false) }
    var testMicLevel by remember { mutableFloatStateOf(0f) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) isTestingMic = true
    }

    LaunchedEffect(isTestingMic, micGain) {
        if (!isTestingMic) {
            testMicLevel = 0f
            return@LaunchedEffect
        }
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            isTestingMic = false
            return@LaunchedEffect
        }
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            val sr = 44100
            val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(2048)
            var ar: AudioRecord? = null
            try {
                ar = AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf)
                if (ar.state == AudioRecord.STATE_INITIALIZED) {
                    ar.startRecording()
                    val buf = ShortArray(1024)
                    while (isActive && isTestingMic) {
                        val read = ar.read(buf, 0, buf.size)
                        if (read > 0) {
                            var sumSq = 0.0
                            for (i in 0 until read) {
                                val s = buf[i] * micGain
                                sumSq += (s * s)
                            }
                            val rms = sqrt(sumSq / read).toFloat()
                            testMicLevel = (rms / 6500f).coerceIn(0f, 1f)
                        } else {
                            delay(20L)
                        }
                    }
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { ar?.stop() }
                runCatching { ar?.release() }
            }
        }
    }

    val hasUsbCam = remember { RecordingDeviceUtils.hasExternalUsbCamera(context) }
    val usbMics = remember { RecordingDeviceUtils.listExternalUsbMicNames(context) }

    val discovery = remember { RemoteCamDiscovery() }
    val discovered by discovery.devices.collectAsState()
    val remoteConnected by (remoteReceiver?.isConnected?.collectAsState() ?: remember { mutableStateOf(false) })
    val remoteStatus by (remoteReceiver?.statusText?.collectAsState() ?: remember { mutableStateOf("") })
    val remoteRtt by (remoteReceiver?.measuredRttMs?.collectAsState() ?: remember { mutableStateOf(0L) })
    val remoteRecommendedSync by (remoteReceiver?.recommendedSyncOffsetMs?.collectAsState() ?: remember { mutableStateOf(45L) })
    val remoteFps by (remoteReceiver?.receivedFps?.collectAsState() ?: remember { mutableStateOf(0) })
    val remoteJitter by (remoteReceiver?.jitterMs?.collectAsState() ?: remember { mutableStateOf(0L) })
    val remoteCodec by (remoteReceiver?.streamCodecLabel?.collectAsState() ?: remember { mutableStateOf("Auto") })

    val needsDiscovery = selectedTab == 1 ||
        facecamSource == FacecamSourceOption.REMOTE_DEVICE ||
        audioSource == RecordingAudioSourceOption.REMOTE_DEVICE_MIC

    DisposableEffect(needsDiscovery) {
        if (needsDiscovery) discovery.startListening()
        onDispose { discovery.stop() }
    }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen, usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 12.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(AppIcons.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            s.classRecordingSetupTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        s.recTabVideoLabel,
                        s.recTabCameraSyncLabel,
                        s.recTabExtrasLabel
                    ).forEachIndexed { idx, label ->
                        SlateToggleChip(
                            checked = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = label,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick action pills for Companion Sender Mode & Saved Recordings Gallery
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenSenderMode()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Devices, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(s.recSenderModeBtn, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenRecordingsLibrary()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.History, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(s.recMyRecordingsBtn, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                    }
                }

                HorizontalDivider(color = slateTheme.dockBorder.copy(alpha = 0.5f))

                // Live Framing & PiP Studio Preview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = slateTheme.solidSurface2.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, slateTheme.dockBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                s.recFramingPreviewTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = slateTheme.text
                            )
                            Text(
                                "${aspectRatio.shortTag} • ${fps}fps • ${quality.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = slateTheme.accent
                            )
                        }
                        val previewRatio = (aspectRatio.width.toFloat() / aspectRatio.height.toFloat()).coerceIn(0.55f, 1.85f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .aspectRatio(previewRatio)
                                    .height(100.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0F172A))
                                    .border(1.dp, slateTheme.accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            ) {
                                val accentPreviewColor = slateTheme.accent
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    // Simulated PDF slide page in center
                                    val slideW = size.width * 0.58f
                                    val slideH = size.height * 0.82f
                                    val slideL = (size.width - slideW) * 0.5f
                                    val slideT = (size.height - slideH) * 0.5f
                                    drawRoundRect(
                                        color = Color(0xFFF8FAFC),
                                        topLeft = Offset(slideL, slideT),
                                        size = Size(slideW, slideH),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                    // Faux ink & slide lines
                                    drawLine(
                                        color = Color(0xFF94A3B8),
                                        start = Offset(slideL + slideW * 0.14f, slideT + slideH * 0.24f),
                                        end = Offset(slideL + slideW * 0.84f, slideT + slideH * 0.24f),
                                        strokeWidth = 2.5f
                                    )
                                    drawLine(
                                        color = accentPreviewColor,
                                        start = Offset(slideL + slideW * 0.16f, slideT + slideH * 0.50f),
                                        end = Offset(slideL + slideW * 0.68f, slideT + slideH * 0.44f),
                                        strokeWidth = 3f
                                    )

                                    // Simulated Facecam PiP overlay
                                    if (facecamSource != FacecamSourceOption.NONE) {
                                        val minSide = minOf(size.width, size.height)
                                        val pW = minSide * pipSizeFraction.coerceIn(0.14f, 0.34f) * 1.15f
                                        val pH = if (pipShape == PipShape.CIRCLE) pW else pW * 0.78f
                                        val margin = 7f
                                        val pLeft = when (pipCorner) {
                                            PipCorner.BOTTOM_RIGHT, PipCorner.TOP_RIGHT -> size.width - pW - margin
                                            PipCorner.BOTTOM_LEFT, PipCorner.TOP_LEFT -> margin
                                        }
                                        val pTop = when (pipCorner) {
                                            PipCorner.BOTTOM_RIGHT, PipCorner.BOTTOM_LEFT -> size.height - pH - margin
                                            PipCorner.TOP_RIGHT, PipCorner.TOP_LEFT -> margin
                                        }
                                        if (pipShape == PipShape.CIRCLE) {
                                            drawCircle(
                                                color = Color(0xFF1E293B),
                                                radius = pW * 0.5f,
                                                center = Offset(pLeft + pW * 0.5f, pTop + pW * 0.5f)
                                            )
                                            drawCircle(
                                                color = Color.White,
                                                radius = pW * 0.5f,
                                                center = Offset(pLeft + pW * 0.5f, pTop + pW * 0.5f),
                                                style = Stroke(width = 2f)
                                            )
                                        } else {
                                            drawRoundRect(
                                                color = Color(0xFF1E293B),
                                                topLeft = Offset(pLeft, pTop),
                                                size = Size(pW, pH),
                                                cornerRadius = CornerRadius(6f, 6f)
                                            )
                                            drawRoundRect(
                                                color = Color.White,
                                                topLeft = Offset(pLeft, pTop),
                                                size = Size(pW, pH),
                                                cornerRadius = CornerRadius(6f, 6f),
                                                style = Stroke(width = 2f)
                                            )
                                        }
                                    }
                                }
                                if (watermarkText.isNotBlank()) {
                                    Text(
                                        text = watermarkText.trim(),
                                        color = Color.White.copy(alpha = 0.85f),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(if (facecamSource != FacecamSourceOption.NONE && pipCorner == PipCorner.TOP_RIGHT) Alignment.TopStart else Alignment.TopEnd)
                                            .padding(4.dp)
                                            .background(Color(0x66000000), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        Text(s.aspectRatioLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecordingAspectRatio.entries.forEach { ratio ->
                                SlateToggleChip(
                                    checked = aspectRatio == ratio,
                                    onClick = { aspectRatio = ratio },
                                    label = ratio.label
                                )
                            }
                        }

                        Text(s.recFpsQualityLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SlateToggleChip(checked = fps == 30, onClick = { fps = 30 }, label = "30 FPS")
                            SlateToggleChip(checked = fps == 60, onClick = { fps = 60 }, label = "60 FPS (Smooth)")
                            RecordingQualityPreset.entries.forEach { q ->
                                SlateToggleChip(checked = quality == q, onClick = { quality = q }, label = q.label)
                            }
                            RecordingVideoCodec.entries.forEach { c ->
                                SlateToggleChip(checked = codec == c, onClick = { codec = c }, label = c.label)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.recFollowZoomLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Switch(
                                checked = cameraMode == RecordingCameraMode.FOLLOW_ZOOM,
                                onCheckedChange = {
                                    cameraMode = if (it) RecordingCameraMode.FOLLOW_ZOOM else RecordingCameraMode.FULL_PAGE
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.recLaserSpotlightLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Switch(checked = captureLaser, onCheckedChange = { captureLaser = it })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.recCountdownLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Switch(
                                checked = countdownSec > 0,
                                onCheckedChange = { countdownSec = if (it) 3 else 0 }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.recCleanModeLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Switch(
                                checked = cleanRecordHideUi,
                                onCheckedChange = { cleanRecordHideUi = it }
                            )
                        }
                    }

                    1 -> {
                        Text(s.recFacecamSourceLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FacecamSourceOption.entries.forEach { opt ->
                                val tag = if (opt == FacecamSourceOption.USB_EXTERNAL && hasUsbCam) {
                                    "${opt.labelEn} ✓"
                                } else opt.labelEn
                                SlateToggleChip(
                                    checked = facecamSource == opt,
                                    onClick = { facecamSource = opt },
                                    label = tag
                                )
                            }
                        }

                        if (facecamSource != FacecamSourceOption.NONE) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PipShape.entries.forEach { sh ->
                                    SlateToggleChip(checked = pipShape == sh, onClick = { pipShape = sh }, label = sh.label)
                                }
                                PipCorner.entries.forEach { cr ->
                                    SlateToggleChip(checked = pipCorner == cr, onClick = { pipCorner = cr }, label = cr.label)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("PiP Size ${(pipSizeFraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = pipSizeFraction,
                                    onValueChange = { pipSizeFraction = it },
                                    valueRange = 0.14f..0.32f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(s.recAudioSourceLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecordingAudioSourceOption.entries.forEach { opt ->
                                val label = if (opt == RecordingAudioSourceOption.USB_WIRED_MIC && usbMics.isNotEmpty()) {
                                    "USB Mic (${usbMics.first().take(16)})"
                                } else opt.labelEn
                                SlateToggleChip(
                                    checked = audioSource == opt,
                                    onClick = { audioSource = opt },
                                    label = label
                                )
                            }
                        }

                        val usingRemote = facecamSource == FacecamSourceOption.REMOTE_DEVICE ||
                            audioSource == RecordingAudioSourceOption.REMOTE_DEVICE_MIC
                        if (usingRemote) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = slateTheme.solidSurface2.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, slateTheme.dockBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Remote Device (Wi-Fi / Hotspot / USB Tether)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (discovered.isNotEmpty()) {
                                        Text("Nearby SLATE Cameras:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            discovered.forEach { dev ->
                                                SlateToggleChip(
                                                    checked = remoteIp == dev.ip,
                                                    onClick = {
                                                        remoteIp = dev.ip
                                                        remoteReceiver?.connect(dev.ip, dev.port)
                                                    },
                                                    label = "${dev.deviceName} (${dev.ip})"
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = remoteIp,
                                            onValueChange = { remoteIp = it },
                                            label = { Text("Sender IP (e.g. 192.168.1.5)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                if (remoteConnected) {
                                                    remoteReceiver?.disconnect()
                                                } else if (remoteIp.isNotBlank()) {
                                                    remoteReceiver?.connect(remoteIp.trim(), SLATE_REMOTE_AV_PORT)
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(if (remoteConnected) "Disconnect" else "Connect")
                                        }
                                    }
                                    Text(
                                        if (remoteConnected) {
                                            "Connected ($remoteCodec) • ${remoteFps}fps • RTT ${remoteRtt}ms • Jitter ${remoteJitter}ms (Sync ${remoteRecommendedSync}ms)"
                                        } else {
                                            remoteStatus.ifBlank { "Open 'Use Device as Webcam & Mic' on the second phone to stream." }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (remoteConnected) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 0ms Pen-to-AV Sync Calibration
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${s.recSyncOffsetLabel}: ${syncOffsetMs.toInt()} ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                if (remoteConnected) {
                                    TextButton(onClick = { syncOffsetMs = remoteRecommendedSync.toFloat() }) {
                                        Text("Auto (${remoteRecommendedSync}ms)", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Slider(
                                value = syncOffsetMs,
                                onValueChange = { syncOffsetMs = it },
                                valueRange = 0f..250f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (audioSource != RecordingAudioSourceOption.NONE) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = slateTheme.solidSurface2.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, slateTheme.dockBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${s.recMicGainLabel}: ${String.format(Locale.US, "%.1fx", micGain)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                if (isTestingMic) {
                                                    isTestingMic = false
                                                } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                                    isTestingMic = true
                                                } else {
                                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(if (isTestingMic) AppIcons.Stop else AppIcons.Mic, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isTestingMic) s.close else s.recMicCheckBtn, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Slider(
                                        value = micGain,
                                        onValueChange = { micGain = it },
                                        valueRange = 0.5f..2.0f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    LinearProgressIndicator(
                                        progress = { if (isTestingMic) testMicLevel else 0f },
                                        color = if (testMicLevel > 0.78f) Color(0xFFEF4444) else Color(0xFF22C55E),
                                        trackColor = slateTheme.solidDockBg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        OutlinedTextField(
                            value = watermarkText,
                            onValueChange = { watermarkText = it },
                            label = { Text(s.recWatermarkLabel) },
                            placeholder = { Text("e.g. SLATE Academy • Lecture") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.recIntroCardLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Switch(checked = introCardEnabled, onCheckedChange = { introCardEnabled = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.recAutoChaptersLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Switch(checked = autoChaptersEnabled, onCheckedChange = { autoChaptersEnabled = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.recTeleprompterLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Switch(checked = teleprompterEnabled, onCheckedChange = { teleprompterEnabled = it })
                        }
                        if (teleprompterEnabled) {
                            OutlinedTextField(
                                value = teleprompterText,
                                onValueChange = { teleprompterText = it },
                                label = { Text(s.recTeleprompterLabel) },
                                placeholder = { Text(s.recTeleprompterHint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val effectiveSync = if (
                        (facecamSource == FacecamSourceOption.REMOTE_DEVICE ||
                            audioSource == RecordingAudioSourceOption.REMOTE_DEVICE_MIC) &&
                        syncOffsetMs == 0f && remoteConnected
                    ) remoteRecommendedSync else syncOffsetMs.toLong()

                    onStartRecording(
                        RecordingConfig(
                            aspectRatio = aspectRatio,
                            audioSource = audioSource,
                            facecamSource = facecamSource,
                            pipCorner = pipCorner,
                            pipShape = pipShape,
                            pipSizeFraction = pipSizeFraction,
                            fps = fps,
                            quality = quality,
                            codec = codec,
                            cameraMode = cameraMode,
                            captureLaserAndSpotlight = captureLaser,
                            countdownSec = countdownSec,
                            watermarkText = watermarkText.trim(),
                            introCardEnabled = introCardEnabled,
                            autoChaptersEnabled = autoChaptersEnabled,
                            syncOffsetMs = effectiveSync,
                            remoteHostIp = remoteIp.trim(),
                            teleprompterEnabled = teleprompterEnabled,
                            teleprompterText = teleprompterText.trim(),
                            cleanRecordHideUi = cleanRecordHideUi,
                            initialMicGain = micGain
                        )
                    )
                    isTestingMic = false
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(AppIcons.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.startRecordingLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}

@Composable
fun RemoteCamSenderDialog(
    isFullscreen: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val slateTheme = LocalSlateTheme.current

    val sender = remember { RemoteCamMicSender(context) }
    val isRunning by sender.isRunning.collectAsState()
    val ips by sender.localIps.collectAsState()
    val clients by sender.connectedClients.collectAsState()
    val sentFps by sender.sentFps.collectAsState()
    val micLevel by sender.micLevelNorm.collectAsState()
    val previewTick by sender.previewTick.collectAsState()
    val streamCodec by sender.streamCodecLabel.collectAsState()

    var micMuted by remember { mutableStateOf(false) }
    var askedPermsOnce by remember { mutableStateOf(false) }
    var hasPerms by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasPerms = grants[Manifest.permission.CAMERA] == true &&
            grants[Manifest.permission.RECORD_AUDIO] == true
    }

    LaunchedEffect(hasPerms) {
        if (hasPerms) {
            sender.start(lifecycleOwner, frontCamera = true, withAudio = true)
        } else if (!askedPermsOnce) {
            askedPermsOnce = true
            permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    DisposableEffect(Unit) {
        onDispose { sender.stop() }
    }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen, usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(AppIcons.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("SLATE Webcam & Mic Sender", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasPerms) {
                    Text("Camera & Microphone permissions are required to stream this device as a webcam & mic.")
                    Button(onClick = {
                        permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    }) { Text("Grant Permissions") }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A)),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = remember(previewTick) { sender.getPreviewBitmapUnsafe() }
                        if (bmp != null && !bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Sender Camera Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                        Row(
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { sender.switchCamera(lifecycleOwner) },
                                shape = CircleShape,
                                color = Color(0xAA000000)
                            ) {
                                Icon(
                                    AppIcons.Rotate90,
                                    contentDescription = "Switch Camera",
                                    tint = Color.White,
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    micMuted = !micMuted
                                    sender.setMicMuted(micMuted)
                                },
                                shape = CircleShape,
                                color = if (micMuted) Color(0xCCDC2626) else Color(0xAA000000)
                            ) {
                                Icon(
                                    if (micMuted) AppIcons.MicOff else AppIcons.Mic,
                                    contentDescription = "Mute Mic",
                                    tint = Color.White,
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                        }
                    }

                    // Live Mic VU Meter
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                if (micMuted) "Mic Muted" else "Noise-Cancelled Mic Live",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                "Clients: $clients • ${sentFps} fps • $streamCodec",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (clients > 0) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (micMuted) 0f else micLevel },
                            color = if (micLevel > 0.7f) Color(0xFFEF4444) else Color(0xFF22C55E),
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = slateTheme.solidSurface2,
                        border = BorderStroke(1.dp, slateTheme.dockBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (isRunning) "Broadcasting on Port $SLATE_REMOTE_AV_PORT" else "Starting...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (ips.isEmpty()) {
                                Text(
                                    "Connect both devices to the same Wi-Fi, Hotspot, or USB Tethering cable.",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            } else {
                                ips.forEach { (tag, ip) ->
                                    Text(
                                        "$tag IP: $ip",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Text(
                                "On your main tablet, open Class Recording → Cam & Sync → Select 'Remote Device' (auto-discovered or enter IP above).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Stop & Close") }
        }
    )
}

@Composable
fun RecordingsLibraryDialog(
    isFullscreen: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val slateTheme = LocalSlateTheme.current

    var loading by remember { mutableStateOf(true) }
    var recordings by remember { mutableStateOf<List<SavedRecordingItem>>(emptyList()) }
    var playingItem by remember { mutableStateOf<SavedRecordingItem?>(null) }
    var trimmingItem by remember { mutableStateOf<SavedRecordingItem?>(null) }
    var trimRange by remember { mutableStateOf(0f..1f) }
    var isTrimming by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    suspend fun reload() {
        loading = true
        recordings = RecordingLibraryManager.listSavedRecordings(context)
        loading = false
    }

    LaunchedEffect(Unit) { reload() }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen, usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.94f),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(AppIcons.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("SLATE Recordings (${recordings.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                statusMsg?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = Color(0xFF16A34A))
                }

                playingItem?.let { item ->
                    key(item.uri.toString()) {
                        var vvRef by remember { mutableStateOf<VideoView?>(null) }
                        var isPlaying by remember { mutableStateOf(true) }
                        var playError by remember { mutableStateOf<String?>(null) }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black,
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                if (playError != null) {
                                    Text(
                                        playError ?: "Unable to play video",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.align(Alignment.Center).padding(12.dp)
                                    )
                                } else {
                                    AndroidView(
                                        factory = { ctx ->
                                            VideoView(ctx).apply {
                                                setOnPreparedListener { mp ->
                                                    runCatching {
                                                        mp.start()
                                                        isPlaying = true
                                                    }
                                                }
                                                setOnCompletionListener {
                                                    isPlaying = false
                                                }
                                                setOnErrorListener { _, _, _ ->
                                                    playError = "Unable to decode video preview"
                                                    true
                                                }
                                                setVideoURI(item.uri)
                                                vvRef = this
                                            }
                                        },
                                        onRelease = { vv ->
                                            runCatching { vv.stopPlayback() }
                                            vvRef = null
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color(0x88000000))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            val vv = vvRef ?: return@IconButton
                                            runCatching {
                                                if (vv.isPlaying) {
                                                    vv.pause()
                                                    isPlaying = false
                                                } else {
                                                    vv.start()
                                                    isPlaying = true
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            if (isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        item.displayName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                    )
                                    TextButton(onClick = { playingItem = null }) {
                                        Text("Close", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                trimmingItem?.let { item ->
                    val durMs = item.durationMs.coerceAtLeast(1000L)
                    val startMs = (trimRange.start * durMs).toLong()
                    val endMs = (trimRange.endInclusive * durMs).toLong()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = slateTheme.solidSurface2,
                        border = BorderStroke(1.dp, slateTheme.dockBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Quick Trim: ${item.displayName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${formatSecLabel(startMs / 1000L)}  →  ${formatSecLabel(endMs / 1000L)} (Total ${formatSecLabel(durMs / 1000L)})",
                                style = MaterialTheme.typography.labelSmall
                            )
                            RangeSlider(
                                value = trimRange,
                                onValueChange = { trimRange = it },
                                valueRange = 0f..1f
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = !isTrimming && endMs > startMs + 500L,
                                    onClick = {
                                        isTrimming = true
                                        scope.launch {
                                            val res = RecordingLibraryManager.trimRecording(context, item, startMs, endMs)
                                            isTrimming = false
                                            trimmingItem = null
                                            if (res != null) {
                                                statusMsg = "Trimmed copy saved: ${res.displayName}"
                                                reload()
                                            } else {
                                                statusMsg = "Trim failed (select a longer range)"
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (isTrimming) "Trimming..." else "Save Trimmed Clip")
                                }
                                TextButton(onClick = { trimmingItem = null }) { Text("Cancel") }
                            }
                        }
                    }
                }

                if (loading) {
                    Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (recordings.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        Text("No recordings found in Movies/SLATE yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 250.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(recordings, key = { it.uri.toString() }) { item ->
                            val mb = String.format(Locale.US, "%.1f MB", item.sizeBytes / (1024.0 * 1024.0))
                            val dur = if (item.durationMs > 0) formatSecLabel(item.durationMs / 1000L) else "--:--"
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = slateTheme.solidSurface2.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, slateTheme.dockBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.displayName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("$dur • $mb", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { playingItem = item }, modifier = Modifier.size(32.dp)) {
                                        Icon(AppIcons.PlayArrow, contentDescription = "Play", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            trimmingItem = item
                                            trimRange = 0f..1f
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(AppIcons.ContentCut, contentDescription = "Trim", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val shareUri = RecordingLibraryManager.resolveShareUri(context, item)
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "video/mp4"
                                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            runCatching {
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Lecture Video"))
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(AppIcons.Share, contentDescription = "Share", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                if (RecordingLibraryManager.deleteRecording(context, item)) {
                                                    if (playingItem?.uri == item.uri) playingItem = null
                                                    reload()
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(AppIcons.DeleteForever, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun formatSecLabel(totalSec: Long): String {
    val m = totalSec / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", m, s)
}
