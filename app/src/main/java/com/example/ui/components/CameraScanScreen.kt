package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.slateThemeBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ScanFilter(val label: String) {
    ORIGINAL("Original"),
    MAGIC_COLOR("Magic"),
    ENHANCED("Enhance"),
    LIGHTEN("Lighten"),
    BLACK_AND_WHITE("B&W"),
    CONTRAST("Contrast"),
    SHARPEN("Sharpen")
}

enum class ScanAspectGuide(val label: String, val ratio: Float?) {
    AUTO("Auto", null),
    A4("A4", 0.707f),
    RATIO_4_3("4:3", 0.75f),
    RATIO_16_9("16:9", 0.5625f)
}

enum class ScanQualityPreset(val label: String, val maxDimPx: Int, val captureMode: Int) {
    HD("HD", 1440, ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY),
    FULL_HD("Full HD", 2000, ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY),
    MAX("Max", 2400, ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
}

@Composable
fun CameraScanScreen(
    singlePhotoMode: Boolean = false,
    isFullscreen: Boolean = false,
    onDone: (List<Bitmap>) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    EnforceImmersiveStickyIfFullscreen(isFullscreen)

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permLauncher.launch(Manifest.permission.CAMERA)
    }

    val batchItems = remember { mutableStateListOf<CamScannerBatchItem>() }
    var showCamScannerEditor by remember { mutableStateOf(false) }
    var isDecodingCapture by remember { mutableStateOf(false) }

    // Camera HUD controls
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var showGridOverlay by remember { mutableStateOf(true) }
    var autoCaptureEnabled by remember { mutableStateOf(false) }
    var aspectGuide by remember { mutableStateOf(ScanAspectGuide.A4) }
    var qualityPreset by remember { mutableStateOf(ScanQualityPreset.FULL_HD) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    // Live edge detection, stability & tap-to-focus state
    var liveDetectedQuad by remember { mutableStateOf<List<Offset>?>(null) }
    var liveMissCount by remember { mutableIntStateOf(0) }
    var stableFramesCount by remember { mutableIntStateOf(0) }
    var lastStableQuad by remember { mutableStateOf<List<Offset>?>(null) }
    var lastCaptureTriggerMs by remember { mutableLongStateOf(0L) }
    var previewViewportSize by remember { mutableStateOf(IntSize.Zero) }
    var focusIndicatorPos by remember { mutableStateOf<Offset?>(null) }
    var focusPulseKey by remember { mutableIntStateOf(0) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    LaunchedEffect(focusPulseKey) {
        if (focusPulseKey > 0) {
            delay(950)
            focusIndicatorPos = null
        }
    }

    LaunchedEffect(flashMode, imageCapture, boundCamera) {
        imageCapture?.flashMode = flashMode
        runCatching {
            boundCamera?.cameraControl?.enableTorch(flashMode == ImageCapture.FLASH_MODE_ON)
        }
    }
    DisposableEffect(boundCamera) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            analysisExecutor.shutdownNow()
        }
    }

    fun triggerCameraCapture() {
        if (isDecodingCapture || showCamScannerEditor) return
        val cap = imageCapture ?: return
        lastCaptureTriggerMs = System.currentTimeMillis()
        stableFramesCount = 0
        cap.flashMode = flashMode
        cap.targetRotation = hostView.display?.rotation ?: Surface.ROTATION_0
        val outFile = File(context.cacheDir, "scan_${UUID.randomUUID()}.jpg")
        val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
        isDecodingCapture = true
        cap.takePicture(
            opts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val ratioSnap = aspectGuide.ratio
                    val maxDimSnap = qualityPreset.maxDimPx
                    scope.launch {
                        val newItem = withContext(Dispatchers.IO) {
                            val decoded = decodeRotatedScanBitmap(outFile, maxDim = maxDimSnap)
                            outFile.delete()
                            if (decoded == null) null
                            else {
                                val cropped = cropBitmapToAspect(decoded, ratioSnap)
                                val quad = withContext(Dispatchers.Default) {
                                    detectDocumentQuad(cropped)
                                }
                                CamScannerBatchItem(
                                    sourceBitmap = cropped,
                                    defaultAutoQuad = quad,
                                    quad = quad,
                                    autoCropEnabled = true,
                                    filter = if (singlePhotoMode) CamScannerFilter.ORIGINAL else CamScannerFilter.MAGIC_PRO
                                )
                            }
                        }
                        isDecodingCapture = false
                        if (newItem != null) {
                            if (singlePhotoMode) batchItems.clear()
                            batchItems.add(newItem)
                            showCamScannerEditor = true
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    outFile.delete()
                    isDecodingCapture = false
                }
            }
        )
    }

    if (showCamScannerEditor && batchItems.isNotEmpty()) {
        UniversalCamScannerEditor(
            items = batchItems,
            title = if (singlePhotoMode) "Edit Photo" else "Scan Studio",
            confirmLabel = if (singlePhotoMode) "Insert" else "Done",
            allowSaveGallery = !singlePhotoMode,
            allowAddMore = !singlePhotoMode,
            onAddMore = if (singlePhotoMode) null else ({ showCamScannerEditor = false }),
            isFullscreen = isFullscreen,
            onConfirm = { processed -> onDone(processed) },
            onCancel = {
                if (singlePhotoMode) {
                    batchItems.clear()
                    showCamScannerEditor = false
                } else {
                    showCamScannerEditor = false
                }
            }
        )
        return
    }

    val slateTheme = LocalSlateTheme.current
    Scaffold(
        modifier = Modifier.fillMaxSize().slateThemeBackground(),
        containerColor = Color.Transparent,
        contentColor = slateTheme.text,
        topBar = {
            Surface(
                color = slateTheme.solidDockBg,
                contentColor = slateTheme.text,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isFullscreen) Modifier else Modifier.statusBarsPadding())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onCancel, modifier = Modifier.testTag("scan_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = slateTheme.text)
                    }
                    Text(
                        if (singlePhotoMode) "Camera Photo" else "Scanner (${batchItems.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = slateTheme.text
                    )
                    Button(
                        onClick = { showCamScannerEditor = true },
                        enabled = batchItems.isNotEmpty(),
                        modifier = Modifier.testTag("scan_finish_btn")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Edit (${batchItems.size})")
                    }
                }
            }
        }
    ) { padding ->
        if (!hasPermission) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Camera permission is required to scan documents.")
                    Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Grant Camera Permission")
                    }
                }
            }
        } else {
            // Live CameraX Preview with Edge Analysis, Tap-to-Focus, Flash/Torch, Auto-Capture & HUD
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    val targetRatio = aspectGuide.ratio
                    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

                    Box(
                        modifier = Modifier
                            .then(
                                if (targetRatio != null) {
                                    Modifier.aspectRatio(targetRatio, matchHeightConstraintsFirst = true)
                                } else {
                                    Modifier.fillMaxSize()
                                }
                            )
                            .clip(RoundedCornerShape(if (targetRatio != null) 8.dp else 0.dp))
                            .onSizeChanged { previewViewportSize = it }
                            .pointerInput(Unit) {
                                detectTapGestures { tapOffset ->
                                    val pv = previewViewRef ?: return@detectTapGestures
                                    val cam = boundCamera ?: return@detectTapGestures
                                    focusIndicatorPos = tapOffset
                                    focusPulseKey++
                                    runCatching {
                                        val point = pv.meteringPointFactory.createPoint(tapOffset.x, tapOffset.y)
                                        val action = FocusMeteringAction.Builder(
                                            point,
                                            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                        ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
                                        cam.cameraControl.startFocusAndMetering(action)
                                    }
                                }
                            }
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                }
                                previewViewRef = previewView
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                var lastAnalyzeMs = 0L
                                cameraProviderFuture.addListener({
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val rot = hostView.display?.rotation ?: Surface.ROTATION_0
                                    val cap = ImageCapture.Builder()
                                        .setCaptureMode(qualityPreset.captureMode)
                                        .setFlashMode(flashMode)
                                        .setTargetRotation(rot)
                                        .build()
                                    imageCapture = cap

                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .setTargetRotation(rot)
                                        .build()
                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            val now = System.currentTimeMillis()
                                            if (now - lastAnalyzeMs < 165L || isDecodingCapture || showCamScannerEditor) {
                                                return@setAnalyzer
                                            }
                                            lastAnalyzeMs = now
                                            val vpAspect = if (previewViewportSize.width > 0 && previewViewportSize.height > 0) {
                                                previewViewportSize.width.toFloat() / previewViewportSize.height.toFloat()
                                            } else aspectGuide.ratio
                                            val detected = analyzeImageProxyForQuad(imageProxy, vpAspect)
                                            mainExecutor.execute {
                                                if (detected != null) {
                                                    liveMissCount = 0
                                                    val prev = liveDetectedQuad
                                                    val smoothed = if (prev != null && prev.size == 4) {
                                                        List(4) { idx ->
                                                            Offset(
                                                                prev[idx].x * 0.58f + detected[idx].x * 0.42f,
                                                                prev[idx].y * 0.58f + detected[idx].y * 0.42f
                                                            )
                                                        }
                                                    } else detected
                                                    liveDetectedQuad = smoothed

                                                    if (autoCaptureEnabled && !isDecodingCapture && !showCamScannerEditor) {
                                                        val prevStable = lastStableQuad
                                                        val isSteady = prevStable != null && (0..3).all { k ->
                                                            hypot(
                                                                smoothed[k].x - prevStable[k].x,
                                                                smoothed[k].y - prevStable[k].y
                                                            ) < 0.024f
                                                        }
                                                        if (isSteady) {
                                                            stableFramesCount++
                                                            val cooldownOk = (System.currentTimeMillis() - lastCaptureTriggerMs) > 2500L
                                                            if (stableFramesCount >= 4 && cooldownOk) {
                                                                triggerCameraCapture()
                                                            }
                                                        } else {
                                                            stableFramesCount = 1
                                                            lastStableQuad = smoothed
                                                        }
                                                    } else {
                                                        stableFramesCount = 0
                                                        lastStableQuad = null
                                                    }
                                                } else {
                                                    liveMissCount++
                                                    if (liveMissCount >= 4) {
                                                        liveDetectedQuad = null
                                                        stableFramesCount = 0
                                                        lastStableQuad = null
                                                    }
                                                }
                                            }
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }

                                    runCatching {
                                        cameraProvider.unbindAll()
                                        val cam = cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            cap,
                                            analysis
                                        )
                                        boundCamera = cam
                                        cam.cameraControl.enableTorch(flashMode == ImageCapture.FLASH_MODE_ON)
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        val frameAccent = MaterialTheme.colorScheme.primary
                        val liveLockColor = Color(0xFF22C55E)
                        // 3x3 Grid, Live CamScanner Document Polygon Overlay & Tap Focus Reticle
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cw = size.width
                            val ch = size.height
                            if (showGridOverlay) {
                                val gridPaint = Color(0x44FFFFFF)
                                drawLine(gridPaint, Offset(cw / 3f, 0f), Offset(cw / 3f, ch), strokeWidth = 1.5f)
                                drawLine(gridPaint, Offset(cw * 2f / 3f, 0f), Offset(cw * 2f / 3f, ch), strokeWidth = 1.5f)
                                drawLine(gridPaint, Offset(0f, ch / 3f), Offset(cw, ch / 3f), strokeWidth = 1.5f)
                                drawLine(gridPaint, Offset(0f, ch * 2f / 3f), Offset(cw, ch * 2f / 3f), strokeWidth = 1.5f)
                            }
                            val inset = 10f
                            drawRect(
                                color = frameAccent.copy(alpha = 0.55f),
                                topLeft = Offset(inset, inset),
                                size = Size((cw - inset * 2f).coerceAtLeast(10f), (ch - inset * 2f).coerceAtLeast(10f)),
                                style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
                            )

                            val quad = liveDetectedQuad
                            if (quad != null && quad.size == 4) {
                                val pts = quad.map { Offset(it.x * cw, it.y * ch) }
                                val polyPath = Path().apply {
                                    moveTo(pts[0].x, pts[0].y)
                                    lineTo(pts[1].x, pts[1].y)
                                    lineTo(pts[2].x, pts[2].y)
                                    lineTo(pts[3].x, pts[3].y)
                                    close()
                                }
                                val isSteadyLock = autoCaptureEnabled && stableFramesCount >= 2
                                val polyColor = if (isSteadyLock) liveLockColor else frameAccent
                                drawPath(polyPath, polyColor.copy(alpha = 0.14f))
                                drawPath(
                                    path = polyPath,
                                    color = Color.White.copy(alpha = 0.8f),
                                    style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = polyPath,
                                    color = polyColor,
                                    style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                pts.forEach { corner ->
                                    drawCircle(Color.White, radius = 9f, center = corner)
                                    drawCircle(polyColor, radius = 6f, center = corner)
                                }
                            }

                            focusIndicatorPos?.let { fPos ->
                                val r = 28.dp.toPx()
                                drawCircle(Color.White.copy(alpha = 0.9f), radius = r, center = fPos, style = Stroke(width = 2.5.dp.toPx()))
                                drawCircle(frameAccent, radius = r - 3.dp.toPx(), center = fPos, style = Stroke(width = 1.6.dp.toPx()))
                                drawCircle(frameAccent, radius = 3.5.dp.toPx(), center = fPos)
                            }
                        }
                    }

                    // Top Camera HUD row styled in app theme
                    Surface(
                        shape = RoundedCornerShape(slateTheme.radii.cardDp.coerceAtMost(18f).dp),
                        color = slateTheme.solidPopupBg.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, slateTheme.dockBorder),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val flashLabel = when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> "Flash: ON"
                                ImageCapture.FLASH_MODE_OFF -> "Flash: OFF"
                                else -> "Flash: AUTO"
                            }
                            HudToggleChip(flashLabel, flashMode != ImageCapture.FLASH_MODE_OFF) {
                                flashMode = when (flashMode) {
                                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                    else -> ImageCapture.FLASH_MODE_AUTO
                                }
                            }
                            HudToggleChip(
                                label = if (autoCaptureEnabled) "Auto: ON" else "Auto: OFF",
                                active = autoCaptureEnabled
                            ) {
                                autoCaptureEnabled = !autoCaptureEnabled
                                stableFramesCount = 0
                                lastStableQuad = null
                            }
                            HudToggleChip("Grid 3x3", showGridOverlay) {
                                showGridOverlay = !showGridOverlay
                            }
                            HudToggleChip("Ratio: ${aspectGuide.label}", aspectGuide != ScanAspectGuide.AUTO) {
                                val all = ScanAspectGuide.entries
                                aspectGuide = all[(aspectGuide.ordinal + 1) % all.size]
                            }
                            HudToggleChip(qualityPreset.label, qualityPreset == ScanQualityPreset.MAX) {
                                val all = ScanQualityPreset.entries
                                qualityPreset = all[(qualityPreset.ordinal + 1) % all.size]
                            }
                        }
                    }

                    // Live auto-capture stability / detection hint pill
                    if (autoCaptureEnabled && !isDecodingCapture) {
                        val hintText = when {
                            liveDetectedQuad == null -> "Point at document edges..."
                            stableFramesCount >= 2 -> "Hold steady — capturing..."
                            else -> "Document locked — hold steady"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 104.dp)
                        ) {
                            Text(
                                text = hintText,
                                color = if (stableFramesCount >= 2) Color(0xFF86EFAC) else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (isDecodingCapture) {
                        Surface(
                            shape = RoundedCornerShape(slateTheme.radii.cardDp.coerceAtMost(18f).dp),
                            color = slateTheme.solidPopupBg,
                            border = BorderStroke(1.dp, slateTheme.accent),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    "Detecting edges...",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = { triggerCameraCapture() },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp)
                            .size(68.dp)
                            .testTag("scan_capture_btn")
                    ) {
                        Icon(AppIcons.CameraAlt, contentDescription = "Capture", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }

                if (batchItems.isNotEmpty() && !singlePhotoMode) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .background(slateTheme.solidDockBg)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(batchItems, key = { _, it -> it.id }) { idx, item ->
                            Box(modifier = Modifier.clickable { showCamScannerEditor = true }) {
                                Image(
                                    bitmap = item.sourceBitmap.asImageBitmap(),
                                    contentDescription = "Page ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp, 88.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(22.dp)
                                        .clickable { batchItems.removeAt(idx) }
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.onError, modifier = Modifier.padding(3.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudToggleChip(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Text(
            text = label,
            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

internal fun decodeRotatedScanBitmap(file: File, maxDim: Int = 2600): Bitmap? {
    val safeMax = maxDim.coerceIn(1000, 3000)
    val opts = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeFile(file.absolutePath, opts)
    var sample = 1
    while (opts.outWidth / sample > safeMax || opts.outHeight / sample > safeMax) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
    val orientation = runCatching {
        ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val m = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            m.postRotate(90f)
            m.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            m.postRotate(270f)
            m.preScale(-1f, 1f)
        }
        else -> return raw
    }
    val rotated = runCatching {
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
    }.getOrDefault(raw)
    if (rotated !== raw) raw.recycle()
    return rotated
}

internal fun cropBitmapToAspect(src: Bitmap, targetAspect: Float?): Bitmap {
    if (targetAspect == null || src.width <= 16 || src.height <= 16) return src
    val curAspect = src.width.toFloat() / src.height.toFloat()
    if (abs(curAspect - targetAspect) < 0.02f) return src
    val cropW: Int
    val cropH: Int
    if (curAspect > targetAspect) {
        cropH = src.height
        cropW = (cropH * targetAspect).roundToInt().coerceIn(16, src.width)
    } else {
        cropW = src.width
        cropH = (cropW / targetAspect).roundToInt().coerceIn(16, src.height)
    }
    val x0 = ((src.width - cropW) / 2).coerceAtLeast(0)
    val y0 = ((src.height - cropH) / 2).coerceAtLeast(0)
    val cropped = Bitmap.createBitmap(src, x0, y0, cropW, cropH)
    if (cropped !== src) src.recycle()
    return cropped
}

private data class QuadCandidateResult(
    val quad: List<Offset>,
    val confidence: Float
)

/**
 * Downsamples CameraX YUV_420_888 Y-plane into a tiny upright array matching the preview viewport
 * aspect ratio and runs the robust CamScanner quad detector for real-time edge overlay.
 */
private fun analyzeImageProxyForQuad(imageProxy: ImageProxy, viewAspect: Float?): List<Offset>? {
    val srcW = imageProxy.width
    val srcH = imageProxy.height
    if (srcW < 32 || srcH < 32) return null
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val buf = plane.buffer
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val rot = ((imageProxy.imageInfo.rotationDegrees % 360) + 360) % 360

    val uprightW = if (rot == 90 || rot == 270) srcH else srcW
    val uprightH = if (rot == 90 || rot == 270) srcW else srcH

    // Center-crop to match PreviewView FILL_CENTER aspect ratio if constrained
    val uprightAspect = uprightW.toFloat() / uprightH.toFloat()
    var cropX0 = 0f
    var cropY0 = 0f
    var cropW = uprightW.toFloat()
    var cropH = uprightH.toFloat()
    if (viewAspect != null && viewAspect > 0.1f && abs(uprightAspect - viewAspect) > 0.02f) {
        if (uprightAspect > viewAspect) {
            cropW = uprightH * viewAspect
            cropX0 = (uprightW - cropW) * 0.5f
        } else {
            cropH = uprightW / viewAspect
            cropY0 = (uprightH - cropH) * 0.5f
        }
    }

    val targetW = 152
    val targetH = (targetW * cropH / cropW).roundToInt().coerceIn(72, 240)
    val lum = FloatArray(targetW * targetH)
    val cap = buf.capacity()

    for (ty in 0 until targetH) {
        val uy = (cropY0 + ((ty + 0.5f) / targetH) * cropH).toInt().coerceIn(0, uprightH - 1)
        val rowOut = ty * targetW
        for (tx in 0 until targetW) {
            val ux = (cropX0 + ((tx + 0.5f) / targetW) * cropW).toInt().coerceIn(0, uprightW - 1)
            val sx: Int
            val sy: Int
            when (rot) {
                90 -> {
                    sx = uy
                    sy = (srcH - 1 - ux).coerceIn(0, srcH - 1)
                }
                180 -> {
                    sx = (srcW - 1 - ux).coerceIn(0, srcW - 1)
                    sy = (srcH - 1 - uy).coerceIn(0, srcH - 1)
                }
                270 -> {
                    sx = (srcW - 1 - uy).coerceIn(0, srcW - 1)
                    sy = ux
                }
                else -> {
                    sx = ux
                    sy = uy
                }
            }
            val byteIdx = sy * rowStride + sx * pixelStride
            lum[rowOut + tx] = if (byteIdx in 0 until cap) (buf.get(byteIdx).toInt() and 0xFF).toFloat() else 128f
        }
    }

    val res = detectQuadFromSmoothedLuma(lum, targetW, targetH)
    return if (res.confidence >= 0.48f) res.quad else null
}

/**
 * Pure-Kotlin CamScanner-grade multi-channel edge gradient + IRLS line-fitting + intersection
 * document corner detector. Accurately detects tilted/perspective sheets against desks/tables
 * and ignores noisy printed interior lines.
 */
internal fun detectDocumentQuad(src: Bitmap): List<Offset> {
    val defaultQuad = listOf(
        Offset(0.06f, 0.06f),
        Offset(0.94f, 0.06f),
        Offset(0.94f, 0.94f),
        Offset(0.06f, 0.94f)
    )
    if (src.width < 32 || src.height < 32) return defaultQuad

    val targetW = 192
    val targetH = (targetW * src.height.toFloat() / src.width.toFloat()).roundToInt().coerceIn(72, 280)
    val small = Bitmap.createScaledBitmap(src, targetW, targetH, true)
    val px = IntArray(targetW * targetH)
    small.getPixels(px, 0, targetW, 0, 0, targetW, targetH)
    if (small !== src && !small.isRecycled) small.recycle()

    val n = targetW * targetH
    val rArr = FloatArray(n)
    val gArr = FloatArray(n)
    val bArr = FloatArray(n)
    val lArr = FloatArray(n)
    for (i in 0 until n) {
        val c = px[i]
        val r = ((c shr 16) and 0xFF).toFloat()
        val g = ((c shr 8) and 0xFF).toFloat()
        val b = (c and 0xFF).toFloat()
        rArr[i] = r
        gArr[i] = g
        bArr[i] = b
        lArr[i] = 0.299f * r + 0.587f * g + 0.114f * b
    }

    // 3x3 Gaussian blur removes tiny printed text noise while preserving outer paper edges
    val sR = boxSmooth3x3(rArr, targetW, targetH)
    val sG = boxSmooth3x3(gArr, targetW, targetH)
    val sB = boxSmooth3x3(bArr, targetW, targetH)
    val sL = boxSmooth3x3(lArr, targetW, targetH)

    val gx = FloatArray(n)
    val gy = FloatArray(n)
    for (y in 1 until targetH - 1) {
        val r0 = (y - 1) * targetW
        val r1 = y * targetW
        val r2 = (y + 1) * targetW
        for (x in 1 until targetW - 1) {
            fun sobelX(a: FloatArray): Float =
                abs(-a[r0 + x - 1] - 2f * a[r1 + x - 1] - a[r2 + x - 1] + a[r0 + x + 1] + 2f * a[r1 + x + 1] + a[r2 + x + 1])
            fun sobelY(a: FloatArray): Float =
                abs(-a[r0 + x - 1] - 2f * a[r0 + x] - a[r0 + x + 1] + a[r2 + x - 1] + 2f * a[r2 + x] + a[r2 + x + 1])

            gx[r1 + x] = max(max(sobelX(sR), sobelX(sG)), max(sobelX(sB), sobelX(sL)))
            gy[r1 + x] = max(max(sobelY(sR), sobelY(sG)), max(sobelY(sB), sobelY(sL)))
        }
    }

    val detected = solveQuadFromGradients(gx, gy, targetW, targetH)
    return if (detected.confidence >= 0.32f) detected.quad else defaultQuad
}

private fun detectQuadFromSmoothedLuma(lum: FloatArray, w: Int, h: Int): QuadCandidateResult {
    val sL = boxSmooth3x3(lum, w, h)
    val gx = FloatArray(w * h)
    val gy = FloatArray(w * h)
    for (y in 1 until h - 1) {
        val r0 = (y - 1) * w
        val r1 = y * w
        val r2 = (y + 1) * w
        for (x in 1 until w - 1) {
            gx[r1 + x] = abs(-sL[r0 + x - 1] - 2f * sL[r1 + x - 1] - sL[r2 + x - 1] + sL[r0 + x + 1] + 2f * sL[r1 + x + 1] + sL[r2 + x + 1])
            gy[r1 + x] = abs(-sL[r0 + x - 1] - 2f * sL[r0 + x] - sL[r0 + x + 1] + sL[r2 + x - 1] + 2f * sL[r2 + x] + sL[r2 + x + 1])
        }
    }
    return solveQuadFromGradients(gx, gy, w, h)
}

private fun boxSmooth3x3(src: FloatArray, w: Int, h: Int): FloatArray {
    val out = src.copyOf()
    for (y in 1 until h - 1) {
        val r0 = (y - 1) * w
        val r1 = y * w
        val r2 = (y + 1) * w
        for (x in 1 until w - 1) {
            out[r1 + x] = (
                src[r0 + x - 1] + 2f * src[r0 + x] + src[r0 + x + 1] +
                    2f * src[r1 + x - 1] + 4f * src[r1 + x] + 2f * src[r1 + x + 1] +
                    src[r2 + x - 1] + 2f * src[r2 + x] + src[r2 + x + 1]
                ) / 16f
        }
    }
    return out
}

/**
 * Splits perimeter bands into strips, picks outer-boundary gradient peaks per strip,
 * fits tilted edge lines via 2-pass IRLS robust regression, and intersects adjacent edges
 * to yield crisp tilted perspective corners [TL, TR, BR, BL].
 */
private fun solveQuadFromGradients(gx: FloatArray, gy: FloatArray, w: Int, h: Int): QuadCandidateResult {
    val defaultQuad = listOf(
        Offset(0.06f, 0.06f),
        Offset(0.94f, 0.06f),
        Offset(0.94f, 0.94f),
        Offset(0.06f, 0.94f)
    )

    var gradSum = 0.0
    var gradCnt = 0
    for (y in 2 until h - 2) {
        val r = y * w
        for (x in 2 until w - 2) {
            gradSum += (gx[r + x] + gy[r + x]) * 0.5
            gradCnt++
        }
    }
    val meanGrad = (if (gradCnt > 0) gradSum / gradCnt else 15.0).toFloat().coerceAtLeast(8f)
    val minPeakFloor = meanGrad * 1.35f

    data class SamplePt(val indep: Float, val dep: Float, val weight: Float)

    // Robust IRLS line fit: dep = slope * indep + intercept
    fun fitRobustLine(pts: List<SamplePt>, fallbackConst: Float): Pair<Float, Float>? {
        if (pts.size < 4) return null
        val weights = FloatArray(pts.size) { pts[it].weight }
        var slope = 0f
        var intercept = fallbackConst
        repeat(3) {
            var sw = 0.0
            var sx = 0.0
            var sy = 0.0
            var sxx = 0.0
            var sxy = 0.0
            for (i in pts.indices) {
                val wt = weights[i].toDouble().coerceAtLeast(1e-4)
                val xi = pts[i].indep.toDouble()
                val yi = pts[i].dep.toDouble()
                sw += wt
                sx += wt * xi
                sy += wt * yi
                sxx += wt * xi * xi
                sxy += wt * xi * yi
            }
            if (sw <= 1e-6) return null
            val denom = sw * sxx - sx * sx
            if (abs(denom) > 1e-5) {
                slope = ((sw * sxy - sx * sy) / denom).toFloat().coerceIn(-0.45f, 0.45f)
                intercept = ((sy - slope * sx) / sw).toFloat()
            } else {
                slope = 0f
                intercept = (sy / sw).toFloat()
            }
            // Reweight outliers down (Huber-like damping)
            val residuals = pts.map { abs(it.dep - (slope * it.indep + intercept)) }.sorted()
            val mad = residuals[residuals.size / 2].coerceAtLeast(2.2f)
            for (i in pts.indices) {
                val r = abs(pts[i].dep - (slope * pts[i].indep + intercept))
                val huber = if (r <= mad * 1.8f) 1.0f else (mad * 1.8f / r).coerceAtLeast(0.05f)
                weights[i] = pts[i].weight * huber * huber
            }
        }
        return slope to intercept
    }

    val numStrips = 10
    val topPts = mutableListOf<SamplePt>()
    val botPts = mutableListOf<SamplePt>()
    val stripX0 = (w * 0.12f).toInt()
    val stripX1 = (w * 0.88f).toInt()
    val stripW = ((stripX1 - stripX0) / numStrips).coerceAtLeast(3)
    val topMaxY = (h * 0.46f).toInt()
    val botMinY = (h * 0.54f).toInt()

    for (s in 0 until numStrips) {
        val sx0 = (stripX0 + s * stripW).coerceIn(2, w - 4)
        val sx1 = (sx0 + stripW).coerceAtMost(w - 2)
        val midX = (sx0 + sx1) * 0.5f

        var bestTY = -1
        var bestTScore = -1f
        for (y in 3 until topMaxY) {
            var acc = 0f
            for (x in sx0 until sx1) acc += gy[y * w + x]
            val avg = acc / (sx1 - sx0)
            // Mild outer bias favors page top edge over interior table/heading lines
            val outerWeight = 1.0f - 0.25f * (y.toFloat() / topMaxY)
            val sc = avg * outerWeight
            if (avg >= minPeakFloor && sc > bestTScore) {
                bestTScore = sc
                bestTY = y
            }
        }
        if (bestTY >= 3) topPts.add(SamplePt(midX, bestTY.toFloat(), bestTScore))

        var bestBY = -1
        var bestBScore = -1f
        for (y in (h - 4) downTo botMinY) {
            var acc = 0f
            for (x in sx0 until sx1) acc += gy[y * w + x]
            val avg = acc / (sx1 - sx0)
            val depth = (h - 1 - y).toFloat() / (h - botMinY).coerceAtLeast(1)
            val outerWeight = 1.0f - 0.25f * depth
            val sc = avg * outerWeight
            if (avg >= minPeakFloor && sc > bestBScore) {
                bestBScore = sc
                bestBY = y
            }
        }
        if (bestBY >= botMinY) botPts.add(SamplePt(midX, bestBY.toFloat(), bestBScore))
    }

    val leftPts = mutableListOf<SamplePt>()
    val rightPts = mutableListOf<SamplePt>()
    val stripY0 = (h * 0.12f).toInt()
    val stripY1 = (h * 0.88f).toInt()
    val stripH = ((stripY1 - stripY0) / numStrips).coerceAtLeast(3)
    val leftMaxX = (w * 0.46f).toInt()
    val rightMinX = (w * 0.54f).toInt()

    for (s in 0 until numStrips) {
        val sy0 = (stripY0 + s * stripH).coerceIn(2, h - 4)
        val sy1 = (sy0 + stripH).coerceAtMost(h - 2)
        val midY = (sy0 + sy1) * 0.5f

        var bestLX = -1
        var bestLScore = -1f
        for (x in 3 until leftMaxX) {
            var acc = 0f
            for (y in sy0 until sy1) acc += gx[y * w + x]
            val avg = acc / (sy1 - sy0)
            val outerWeight = 1.0f - 0.25f * (x.toFloat() / leftMaxX)
            val sc = avg * outerWeight
            if (avg >= minPeakFloor && sc > bestLScore) {
                bestLScore = sc
                bestLX = x
            }
        }
        if (bestLX >= 3) leftPts.add(SamplePt(midY, bestLX.toFloat(), bestLScore))

        var bestRX = -1
        var bestRScore = -1f
        for (x in (w - 4) downTo rightMinX) {
            var acc = 0f
            for (y in sy0 until sy1) acc += gx[y * w + x]
            val avg = acc / (sy1 - sy0)
            val depth = (w - 1 - x).toFloat() / (w - rightMinX).coerceAtLeast(1)
            val outerWeight = 1.0f - 0.25f * depth
            val sc = avg * outerWeight
            if (avg >= minPeakFloor && sc > bestRScore) {
                bestRScore = sc
                bestRX = x
            }
        }
        if (bestRX >= rightMinX) rightPts.add(SamplePt(midY, bestRX.toFloat(), bestRScore))
    }

    val topLine = fitRobustLine(topPts, h * 0.06f) ?: return QuadCandidateResult(defaultQuad, 0.1f)
    val botLine = fitRobustLine(botPts, h * 0.94f) ?: return QuadCandidateResult(defaultQuad, 0.1f)
    val leftLine = fitRobustLine(leftPts, w * 0.06f) ?: return QuadCandidateResult(defaultQuad, 0.1f)
    val rightLine = fitRobustLine(rightPts, w * 0.94f) ?: return QuadCandidateResult(defaultQuad, 0.1f)

    // Intersect horizontal (y = mh*x + ch) and vertical (x = mv*y + cv) lines
    fun intersectHV(horiz: Pair<Float, Float>, vert: Pair<Float, Float>): Offset? {
        val (mh, ch) = horiz
        val (mv, cv) = vert
        val denom = 1f - mh * mv
        if (abs(denom) < 0.15f) return null
        val x = (mv * ch + cv) / denom
        val y = mh * x + ch
        if (!x.isFinite() || !y.isFinite()) return null
        if (x < -w * 0.06f || x > w * 1.06f || y < -h * 0.06f || y > h * 1.06f) return null
        return Offset((x / w).coerceIn(0.015f, 0.985f), (y / h).coerceIn(0.015f, 0.985f))
    }

    val tl = intersectHV(topLine, leftLine) ?: return QuadCandidateResult(defaultQuad, 0.1f)
    val tr = intersectHV(topLine, rightLine) ?: return QuadCandidateResult(defaultQuad, 0.1f)
    val br = intersectHV(botLine, rightLine) ?: return QuadCandidateResult(defaultQuad, 0.1f)
    val bl = intersectHV(botLine, leftLine) ?: return QuadCandidateResult(defaultQuad, 0.1f)

    val quad = listOf(tl, tr, br, bl)
    // Verify convexity (clockwise cross-products in Y-down space > 0) and area >= 18%
    var area2 = 0f
    for (i in 0..3) {
        val a = quad[i]
        val b = quad[(i + 1) % 4]
        val c = quad[(i + 2) % 4]
        val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
        if (cross <= 0.015f) return QuadCandidateResult(defaultQuad, 0.15f)
        area2 += (a.x * b.y - b.x * a.y)
    }
    val normArea = abs(area2) * 0.5f
    val topSpan = hypot(tr.x - tl.x, tr.y - tl.y)
    val botSpan = hypot(br.x - bl.x, br.y - bl.y)
    val leftSpan = hypot(bl.x - tl.x, bl.y - tl.y)
    val rightSpan = hypot(br.x - tr.x, br.y - tr.y)

    if (normArea < 0.18f || topSpan < 0.28f || botSpan < 0.28f || leftSpan < 0.28f || rightSpan < 0.28f) {
        return QuadCandidateResult(defaultQuad, 0.15f)
    }

    val stripCoverage = ((topPts.size + botPts.size + leftPts.size + rightPts.size) / 40f).coerceIn(0f, 1f)
    val conf = (0.35f + 0.65f * stripCoverage).coerceIn(0f, 1f)
    return QuadCandidateResult(quad, conf)
}

internal fun applyPerspectiveAndFilter(
    src: Bitmap,
    quad: List<Offset>,
    filter: ScanFilter,
    targetAspect: Float?,
    maxDim: Int
): Bitmap {
    val sw = src.width.toFloat()
    val sh = src.height.toFloat()
    val p0 = Offset(quad[0].x * sw, quad[0].y * sh)
    val p1 = Offset(quad[1].x * sw, quad[1].y * sh)
    val p2 = Offset(quad[2].x * sw, quad[2].y * sh)
    val p3 = Offset(quad[3].x * sw, quad[3].y * sh)

    val topEdge = hypot(p1.x - p0.x, p1.y - p0.y)
    val botEdge = hypot(p2.x - p3.x, p2.y - p3.y)
    val leftEdge = hypot(p3.x - p0.x, p3.y - p0.y)
    val rightEdge = hypot(p2.x - p1.x, p2.y - p1.y)

    var outW = max(topEdge, botEdge).roundToInt().coerceIn(64, maxDim)
    var outH = max(leftEdge, rightEdge).roundToInt().coerceIn(64, maxDim)
    if (targetAspect != null) {
        outH = (outW / targetAspect).roundToInt().coerceIn(64, maxDim)
        outW = (outH * targetAspect).roundToInt().coerceIn(64, maxDim)
    }

    val srcPts = floatArrayOf(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
    val dstPts = floatArrayOf(0f, 0f, outW.toFloat(), 0f, outW.toFloat(), outH.toFloat(), 0f, outH.toFloat())

    val warpMatrix = Matrix()
    val ok = warpMatrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)

    val warped = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(warped)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    paint.colorFilter = when (filter) {
        ScanFilter.ORIGINAL, ScanFilter.MAGIC_COLOR, ScanFilter.ENHANCED -> null
        ScanFilter.LIGHTEN -> ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 28f,
                    0f, 1.12f, 0f, 0f, 28f,
                    0f, 0f, 1.12f, 0f, 28f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ScanFilter.BLACK_AND_WHITE -> {
            val bw = ColorMatrix().apply { setSaturation(0f) }
            val contrast = ColorMatrix(
                floatArrayOf(
                    1.95f, 0f, 0f, 0f, -72f,
                    0f, 1.95f, 0f, 0f, -72f,
                    0f, 0f, 1.95f, 0f, -72f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            bw.postConcat(contrast)
            ColorMatrixColorFilter(bw)
        }
        ScanFilter.CONTRAST -> ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    1.62f, 0f, 0f, 0f, -45f,
                    0f, 1.62f, 0f, 0f, -45f,
                    0f, 0f, 1.62f, 0f, -45f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ScanFilter.SHARPEN -> ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    1.45f, 0f, 0f, 0f, -26f,
                    0f, 1.45f, 0f, 0f, -26f,
                    0f, 0f, 1.45f, 0f, -26f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    if (ok) {
        canvas.drawBitmap(src, warpMatrix, paint)
    } else {
        canvas.drawBitmap(src, null, android.graphics.RectF(0f, 0f, outW.toFloat(), outH.toFloat()), paint)
    }

    return when (filter) {
        ScanFilter.MAGIC_COLOR -> applyCamScannerEnhance(warped, boostColor = true)
        ScanFilter.ENHANCED -> applyCamScannerEnhance(warped, boostColor = false)
        ScanFilter.SHARPEN -> applyFastUnsharpMask(warped)
        else -> warped
    }
}

/**
 * Local grid illumination estimator & paper-white normalizer (#06 CamScanner-grade Magic/Enhance).
 * Removes camera shadows and uneven gray cast so paper turns crisp white while preserving ink saturation.
 */
internal fun applyCamScannerEnhance(bmp: Bitmap, boostColor: Boolean): Bitmap {
    val w = bmp.width
    val h = bmp.height
    if (w < 16 || h < 16) return bmp
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)

    // Estimate 12x12 coarse background paper brightness grid (85th percentile luminance per cell)
    val gw = 12
    val gh = 12
    val bgR = FloatArray(gw * gh) { 240f }
    val bgG = FloatArray(gw * gh) { 240f }
    val bgB = FloatArray(gw * gh) { 240f }

    for (gy in 0 until gh) {
        val y0 = gy * h / gh
        val y1 = ((gy + 1) * h / gh).coerceAtMost(h)
        for (gx in 0 until gw) {
            val x0 = gx * w / gw
            val x1 = ((gx + 1) * w / gw).coerceAtMost(w)
            var bestLum = 0
            var bestC = 0xFFFFFFFF.toInt()
            val stepY = ((y1 - y0) / 8).coerceAtLeast(1)
            val stepX = ((x1 - x0) / 8).coerceAtLeast(1)
            var y = y0
            while (y < y1) {
                var x = x0
                while (x < x1) {
                    val c = pixels[y * w + x]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    val lum = (r * 3 + g * 6 + b) / 10
                    if (lum > bestLum) {
                        bestLum = lum
                        bestC = c
                    }
                    x += stepX
                }
                y += stepY
            }
            val idx = gy * gw + gx
            bgR[idx] = ((bestC shr 16) and 0xFF).coerceIn(115, 255).toFloat()
            bgG[idx] = ((bestC shr 8) and 0xFF).coerceIn(115, 255).toFloat()
            bgB[idx] = (bestC and 0xFF).coerceIn(115, 255).toFloat()
        }
    }

    val out = IntArray(w * h)
    val gain = if (boostColor) 1.06f else 1.02f
    for (y in 0 until h) {
        val fy = ((y.toFloat() / h) * (gh - 1)).coerceIn(0f, (gh - 1.001f))
        val gy0 = fy.toInt()
        val ty = fy - gy0
        val gy1 = (gy0 + 1).coerceAtMost(gh - 1)
        val row = y * w
        for (x in 0 until w) {
            val fx = ((x.toFloat() / w) * (gw - 1)).coerceIn(0f, (gw - 1.001f))
            val gx0 = fx.toInt()
            val tx = fx - gx0
            val gx1 = (gx0 + 1).coerceAtMost(gw - 1)

            val i00 = gy0 * gw + gx0
            val i10 = gy0 * gw + gx1
            val i01 = gy1 * gw + gx0
            val i11 = gy1 * gw + gx1

            val refR = (bgR[i00] * (1f - tx) + bgR[i10] * tx) * (1f - ty) + (bgR[i01] * (1f - tx) + bgR[i11] * tx) * ty
            val refG = (bgG[i00] * (1f - tx) + bgG[i10] * tx) * (1f - ty) + (bgG[i01] * (1f - tx) + bgG[i11] * tx) * ty
            val refB = (bgB[i00] * (1f - tx) + bgB[i10] * tx) * (1f - ty) + (bgB[i01] * (1f - tx) + bgB[i11] * tx) * ty

            val c = pixels[row + x]
            var nr = ((c shr 16) and 0xFF) / refR * 255f * gain
            var ng = ((c shr 8) and 0xFF) / refG * 255f * gain
            var nb = (c and 0xFF) / refB * 255f * gain

            val lum = (nr + ng + nb) / 3f
            if (lum > 224f) {
                val boost = (lum - 224f) / 31f
                nr += (255f - nr) * boost
                ng += (255f - ng) * boost
                nb += (255f - nb) * boost
            } else {
                nr = 224f - (224f - nr) * 1.18f
                ng = 224f - (224f - ng) * 1.18f
                nb = 224f - (224f - nb) * 1.18f
                if (boostColor) {
                    val avg = (nr + ng + nb) / 3f
                    nr = avg + (nr - avg) * 1.24f
                    ng = avg + (ng - avg) * 1.24f
                    nb = avg + (nb - avg) * 1.24f
                }
            }
            val rI = nr.roundToInt().coerceIn(0, 255)
            val gI = ng.roundToInt().coerceIn(0, 255)
            val bI = nb.roundToInt().coerceIn(0, 255)
            out[row + x] = (c and 0xFF000000.toInt()) or (rI shl 16) or (gI shl 8) or bI
        }
    }
    val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    res.setPixels(out, 0, w, 0, 0, w, h)
    bmp.recycle()
    return res
}

private fun applyFastUnsharpMask(bmp: Bitmap): Bitmap {
    val w = bmp.width
    val h = bmp.height
    if (w < 8 || h < 8) return bmp
    val pixels = IntArray(w * h)
    val out = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    for (y in 0 until h) {
        val row = y * w
        for (x in 0 until w) {
            if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                out[row + x] = pixels[row + x]
                continue
            }
            val c = pixels[row + x]
            val u = pixels[row - w + x]
            val d = pixels[row + w + x]
            val l = pixels[row + x - 1]
            val r = pixels[row + x + 1]

            val rC = (c shr 16) and 0xFF
            val gC = (c shr 8) and 0xFF
            val bC = c and 0xFF

            val rLap = rC * 5 - (((u shr 16) and 0xFF) + ((d shr 16) and 0xFF) + ((l shr 16) and 0xFF) + ((r shr 16) and 0xFF))
            val gLap = gC * 5 - (((u shr 8) and 0xFF) + ((d shr 8) and 0xFF) + ((l shr 8) and 0xFF) + ((r shr 8) and 0xFF))
            val bLap = bC * 5 - ((u and 0xFF) + (d and 0xFF) + (l and 0xFF) + (r and 0xFF))

            val nr = rLap.coerceIn(0, 255)
            val ng = gLap.coerceIn(0, 255)
            val nb = bLap.coerceIn(0, 255)
            out[row + x] = (c and 0xFF000000.toInt()) or (nr shl 16) or (ng shl 8) or nb
        }
    }
    val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    res.setPixels(out, 0, w, 0, 0, w, h)
    bmp.recycle()
    return res
}
