package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import android.util.Size as AndroidSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.MedAtlasGreenEnd
import com.example.ui.theme.MedAtlasGreenStart
import com.example.ui.theme.slateThemeBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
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
    // Standard ID-1 card is 85.60 x 53.98 mm -> landscape ratio 1.586.
    ID_CARD("ID Card", 1.586f),
    // Open book spread (two pages side by side) -> landscape ratio ~1.414.
    // A capture in this mode is split at the spine into two separate pages.
    BOOK("Book", 1.414f),
    RATIO_4_3("4:3", 0.75f),
    RATIO_16_9("16:9", 0.5625f)
}

/** CamScanner-style capture flow: SINGLE opens the editor after each shot,
 *  BATCH stays in the camera and collects pages until Edit is tapped. */
enum class ScanCaptureMode(val label: String) {
    SINGLE("Single"),
    BATCH("Batch")
}

/** One live document-detection result from the camera analysis stream.
 *  [quad] corners are normalized (0..1) in upright preview orientation,
 *  ordered TL, TR, BR, BL. [stableProgress] reaches 1f when the quad has
 *  stayed still long enough for Auto Capture to fire. */
internal data class LiveDetection(
    val quad: List<Offset>,
    val frameAspect: Float,
    val confidence: Float,
    val stableProgress: Float
)

/** Mutable state shared between the analyzer thread and the UI thread. */
internal class ScanLiveState {
    @Volatile var autoCaptureArmed: Boolean = true
    @Volatile var capturedQuad: List<Offset>? = null
    @Volatile var lastCaptureStartMs: Long = 0L
    var lastAnalyzedMs: Long = 0L
    var prevRawQuad: List<Offset>? = null
    var smoothedQuad: List<Offset>? = null
    var stableSinceMs: Long = 0L
    var lastEmitted: LiveDetection? = null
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

    val haptic = LocalHapticFeedback.current
    val batchItems = remember { mutableStateListOf<CamScannerBatchItem>() }
    var showCamScannerEditor by remember { mutableStateOf(false) }
    var isDecodingCapture by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("Detecting edges...") }

    // Camera HUD controls
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var showGridOverlay by remember { mutableStateOf(true) }
    var aspectGuide by remember { mutableStateOf(ScanAspectGuide.A4) }
    var qualityPreset by remember { mutableStateOf(ScanQualityPreset.FULL_HD) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

    // CamScanner flow controls: Batch stays in camera, Single opens editor.
    var captureMode by remember { mutableStateOf(ScanCaptureMode.BATCH) }
    var autoCaptureEnabled by remember { mutableStateOf(!singlePhotoMode) }
    var liveDetection by remember { mutableStateOf<LiveDetection?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackNonce by remember { mutableIntStateOf(0) }
    var zoomRatio by remember { mutableStateOf(1f) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    val liveState = remember { ScanLiveState() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(feedbackNonce) {
        if (feedbackMessage != null) {
            delay(2400)
            feedbackMessage = null
        }
    }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(750)
            focusPoint = null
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
        }
    }

    fun showFeedback(message: String) {
        feedbackMessage = message
        feedbackNonce++
    }

    // Shared landing path for camera captures and gallery imports.
    // Batch mode stays in the camera (CamScanner behaviour); Single mode and
    // single-photo insert go straight to the editor.
    fun addScannedItems(newItems: List<CamScannerBatchItem>, bookSplit: Boolean) {
        if (newItems.isEmpty()) {
            showFeedback("Could not read that image")
            return
        }
        if (singlePhotoMode) batchItems.clear()
        batchItems.addAll(newItems)
        showFeedback(
            when {
                bookSplit && newItems.size == 2 -> "Book split into 2 pages (${batchItems.size} total)"
                newItems.size == 1 -> "Page ${batchItems.size} added"
                else -> "${newItems.size} pages added (${batchItems.size} total)"
            }
        )
        if (singlePhotoMode || captureMode == ScanCaptureMode.SINGLE) {
            showCamScannerEditor = true
        }
    }

    fun performCapture() {
        if (isDecodingCapture || showCamScannerEditor) return
        val cap = imageCapture ?: return
        // Disarm Auto Capture until the page moves or leaves the frame, so the
        // same page is never captured twice in a row.
        liveState.autoCaptureArmed = false
        liveState.capturedQuad = liveDetection?.quad
        liveState.stableSinceMs = 0L
        liveState.lastCaptureStartMs = System.currentTimeMillis()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        cap.flashMode = flashMode
        cap.targetRotation = hostView.display?.rotation ?: Surface.ROTATION_0
        val guideSnap = aspectGuide
        val qualitySnap = qualityPreset
        val outFile = File(context.cacheDir, "scan_${UUID.randomUUID()}.jpg")
        val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
        busyLabel = "Detecting edges..."
        isDecodingCapture = true
        cap.takePicture(
            opts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                        val newItems = withContext(Dispatchers.IO) {
                            val decoded = decodeRotatedScanBitmap(outFile, qualitySnap.maxDimPx)
                            outFile.delete()
                            if (decoded == null) emptyList()
                            else {
                                val cropped = cropBitmapToAspect(decoded, guideSnap.ratio)
                                val pages = if (guideSnap == ScanAspectGuide.BOOK) {
                                    splitBookSpread(cropped)
                                } else {
                                    listOf(cropped)
                                }
                                pages.map { page ->
                                    val quad = withContext(Dispatchers.Default) {
                                        detectDocumentQuad(page)
                                    }
                                    CamScannerBatchItem(
                                        sourceBitmap = page,
                                        defaultAutoQuad = quad,
                                        quad = quad,
                                        autoCropEnabled = true,
                                        filter = if (singlePhotoMode) CamScannerFilter.ORIGINAL else CamScannerFilter.MAGIC_PRO
                                    )
                                }
                            }
                        }
                        isDecodingCapture = false
                        addScannedItems(newItems, bookSplit = guideSnap == ScanAspectGuide.BOOK)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    outFile.delete()
                    isDecodingCapture = false
                    showFeedback("Capture failed - try again")
                }
            }
        )
    }

    // Gallery import: pick one or many photos, run the same edge detection.
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(50)
    ) { uris ->
        if (uris.isEmpty() || isDecodingCapture) return@rememberLauncherForActivityResult
        val guideSnap = aspectGuide
        val qualitySnap = qualityPreset
        busyLabel = "Importing photos..."
        isDecodingCapture = true
        scope.launch {
            val newItems = withContext(Dispatchers.IO) {
                val items = mutableListOf<CamScannerBatchItem>()
                for (uri in uris) {
                    val decoded = decodeUriScanBitmap(context, uri, qualitySnap.maxDimPx) ?: continue
                    val pages = if (guideSnap == ScanAspectGuide.BOOK) {
                        splitBookSpread(decoded)
                    } else {
                        listOf(decoded)
                    }
                    for (page in pages) {
                        val quad = withContext(Dispatchers.Default) { detectDocumentQuad(page) }
                        items.add(
                            CamScannerBatchItem(
                                sourceBitmap = page,
                                defaultAutoQuad = quad,
                                quad = quad,
                                autoCropEnabled = true,
                                filter = if (singlePhotoMode) CamScannerFilter.ORIGINAL else CamScannerFilter.MAGIC_PRO
                            )
                        )
                    }
                }
                items
            }
            isDecodingCapture = false
            addScannedItems(newItems, bookSplit = guideSnap == ScanAspectGuide.BOOK)
        }
    }

    // Auto Capture: fire when the detected quad has been stable long enough.
    LaunchedEffect(liveDetection) {
        val det = liveDetection ?: return@LaunchedEffect
        if (!autoCaptureEnabled || showCamScannerEditor || isDecodingCapture) return@LaunchedEffect
        if (!liveState.autoCaptureArmed) return@LaunchedEffect
        if (det.stableProgress < 1f) return@LaunchedEffect
        if (System.currentTimeMillis() - liveState.lastCaptureStartMs < 1400L) return@LaunchedEffect
        performCapture()
    }

    // Entering the editor: stop the camera (preview + analysis), clear quad.
    // Returning to the camera rebinds via the PreviewView factory.
    LaunchedEffect(showCamScannerEditor) {
        if (showCamScannerEditor) {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { cameraProviderRef?.unbindAll() }
            liveDetection = null
            liveState.prevRawQuad = null
            liveState.smoothedQuad = null
            liveState.stableSinceMs = 0L
            liveState.lastEmitted = null
        }
    }

    fun bindCamera() {
        val provider = cameraProviderRef ?: return
        val previewView = previewViewRef ?: return
        val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }
        val rot = hostView.display?.rotation ?: Surface.ROTATION_0
        val cap = ImageCapture.Builder()
            .setCaptureMode(qualityPreset.captureMode)
            .setFlashMode(flashMode)
            .setTargetRotation(rot)
            .build()
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setTargetRotation(rot)
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            AndroidSize(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()
            )
            .build()
        analysis.setAnalyzer(analysisExecutor) { proxy ->
            analyzeLiveFrame(proxy, liveState) { det -> liveDetection = det }
        }
        imageCapture = cap
        runCatching {
            provider.unbindAll()
            val cam = provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                cap,
                analysis
            )
            boundCamera = cam
            cam.cameraControl.enableTorch(flashMode == ImageCapture.FLASH_MODE_ON)
            if (zoomRatio > 1.01f) cam.cameraControl.setZoomRatio(zoomRatio)
        }
    }

    // Quality preset changes the capture mode, which needs a rebind.
    var firstQualityBindDone by remember { mutableStateOf(false) }
    LaunchedEffect(qualityPreset) {
        if (!firstQualityBindDone) {
            firstQualityBindDone = true
        } else if (boundCamera != null && !showCamScannerEditor) {
            bindCamera()
        }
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
                    SlateIconButton(onClick = onCancel, modifier = Modifier.testTag("scan_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = slateTheme.text)
                    }
                    Text(
                        if (singlePhotoMode) "Camera Photo" else "Scanner (${batchItems.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = slateTheme.text
                    )
                    SlatePrimaryButton(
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
                    SlatePrimaryButton(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Grant Camera Permission")
                    }
                    SlatePrimaryButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("scan_gallery_btn")
                    ) {
                        Text("Import from Gallery")
                    }
                    if (batchItems.isNotEmpty()) {
                        SlatePrimaryButton(onClick = { showCamScannerEditor = true }) {
                            Text("Edit (${batchItems.size})")
                        }
                    }
                }
            }
        } else {
            // Live CameraX Preview with True Aspect Ratio Viewport, Flash/Torch, Grid & Quality HUD
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    val targetRatio = aspectGuide.ratio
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
                            // Tap to focus + pinch to zoom, like CamScanner.
                            .pointerInput(boundCamera) {
                                detectTapGestures { offset ->
                                    val cam = boundCamera ?: return@detectTapGestures
                                    val pv = previewViewRef ?: return@detectTapGestures
                                    focusPoint = offset
                                    runCatching {
                                        val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                                        val action = FocusMeteringAction.Builder(
                                            point,
                                            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                        ).build()
                                        cam.cameraControl.startFocusAndMetering(action)
                                    }
                                }
                            }
                            .pointerInput(boundCamera) {
                                detectTransformGestures { _, _, zoomChange, _ ->
                                    if (zoomChange == 1f) return@detectTransformGestures
                                    val cam = boundCamera ?: return@detectTransformGestures
                                    val zoomState = cam.cameraInfo.zoomState.value
                                    val minZoom = zoomState?.minZoomRatio ?: 1f
                                    val maxZoom = zoomState?.maxZoomRatio ?: 4f
                                    val newRatio = (zoomRatio * zoomChange).coerceIn(minZoom, maxZoom)
                                    zoomRatio = newRatio
                                    runCatching { cam.cameraControl.setZoomRatio(newRatio) }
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
                                cameraProviderFuture.addListener({
                                    cameraProviderRef = cameraProviderFuture.get()
                                    bindCamera()
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Grid, framing guide and the LIVE detected document quad.
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cw = size.width
                            val ch = size.height
                            if (showGridOverlay) {
                                val gridPaint = Color(0x55FFFFFF)
                                drawLine(gridPaint, Offset(cw / 3f, 0f), Offset(cw / 3f, ch), strokeWidth = 1.5f)
                                drawLine(gridPaint, Offset(cw * 2f / 3f, 0f), Offset(cw * 2f / 3f, ch), strokeWidth = 1.5f)
                                drawLine(gridPaint, Offset(0f, ch / 3f), Offset(cw, ch / 3f), strokeWidth = 1.5f)
                                drawLine(gridPaint, Offset(0f, ch * 2f / 3f), Offset(cw, ch * 2f / 3f), strokeWidth = 1.5f)
                            }
                            val det = liveDetection
                            if (det == null) {
                                // Static framing guide until a document is found.
                                val inset = 10f
                                if (aspectGuide == ScanAspectGuide.ID_CARD) {
                                    drawRoundRect(
                                        color = MedAtlasGreenStart.copy(alpha = 0.9f),
                                        topLeft = Offset(inset, inset),
                                        size = Size(
                                            (cw - inset * 2f).coerceAtLeast(10f),
                                            (ch - inset * 2f).coerceAtLeast(10f)
                                        ),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f, 28f),
                                        style = Stroke(width = 3.5f)
                                    )
                                } else {
                                    drawRect(
                                        color = MedAtlasGreenStart.copy(alpha = 0.85f),
                                        topLeft = Offset(inset, inset),
                                        size = Size(
                                            (cw - inset * 2f).coerceAtLeast(10f),
                                            (ch - inset * 2f).coerceAtLeast(10f)
                                        ),
                                        style = Stroke(
                                            width = 3.5f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                                        )
                                    )
                                }
                            } else {
                                // Map normalized quad through FILL_CENTER cropping.
                                val scale = max(cw / det.frameAspect, ch)
                                val drawnW = det.frameAspect * scale
                                val drawnH = scale
                                val offX = (cw - drawnW) / 2f
                                val offY = (ch - drawnH) / 2f
                                val pts = det.quad.map { q ->
                                    Offset(offX + q.x * drawnW, offY + q.y * drawnH)
                                }
                                val path = Path().apply {
                                    moveTo(pts[0].x, pts[0].y)
                                    lineTo(pts[1].x, pts[1].y)
                                    lineTo(pts[2].x, pts[2].y)
                                    lineTo(pts[3].x, pts[3].y)
                                    close()
                                }
                                val stable = det.stableProgress >= 0.99f
                                drawPath(
                                    path,
                                    color = MedAtlasGreenStart.copy(
                                        alpha = if (stable) 0.20f else 0.08f + 0.10f * det.stableProgress
                                    )
                                )
                                drawPath(
                                    path,
                                    color = if (stable) MedAtlasGreenStart else MedAtlasGreenStart.copy(alpha = 0.9f),
                                    style = Stroke(
                                        width = if (stable) 5f else 3.5f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                                pts.forEach { p ->
                                    drawCircle(color = Color.White, radius = 9f, center = p)
                                    drawCircle(color = MedAtlasGreenEnd, radius = 6f, center = p)
                                }
                            }
                            if (aspectGuide == ScanAspectGuide.BOOK) {
                                // Spine line: the capture is split into two pages here.
                                drawLine(
                                    color = Color.White.copy(alpha = 0.85f),
                                    start = Offset(cw / 2f, 0f),
                                    end = Offset(cw / 2f, ch),
                                    strokeWidth = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
                                )
                            }
                            focusPoint?.let { fp ->
                                drawCircle(
                                    color = MedAtlasGreenStart,
                                    radius = 42f,
                                    center = fp,
                                    style = Stroke(width = 3f)
                                )
                                drawCircle(color = MedAtlasGreenStart, radius = 4f, center = fp)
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
                            if (!singlePhotoMode) {
                                HudToggleChip(
                                    "Mode: ${captureMode.label}",
                                    captureMode == ScanCaptureMode.BATCH
                                ) {
                                    captureMode = if (captureMode == ScanCaptureMode.BATCH) {
                                        ScanCaptureMode.SINGLE
                                    } else {
                                        ScanCaptureMode.BATCH
                                    }
                                    showFeedback(
                                        if (captureMode == ScanCaptureMode.BATCH) {
                                            "Batch mode - stay in camera, tap Edit when done"
                                        } else {
                                            "Single mode - editor opens after each capture"
                                        }
                                    )
                                }
                            }
                            HudToggleChip(
                                if (autoCaptureEnabled) "Auto Capture: ON" else "Auto Capture: OFF",
                                autoCaptureEnabled
                            ) {
                                autoCaptureEnabled = !autoCaptureEnabled
                                if (autoCaptureEnabled) {
                                    liveState.autoCaptureArmed = true
                                    liveState.stableSinceMs = 0L
                                }
                            }
                            HudToggleChip("Gallery", false) {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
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
                                    busyLabel,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Guidance / feedback pill above the capture button.
                    val hintText = feedbackMessage ?: when {
                        isDecodingCapture -> null
                        aspectGuide == ScanAspectGuide.ID_CARD && liveDetection == null ->
                            "ID Card - fit the card inside the frame"
                        aspectGuide == ScanAspectGuide.BOOK && liveDetection == null ->
                            "Book - align the spine with the center line"
                        liveDetection == null -> "Point at a document"
                        autoCaptureEnabled && liveState.autoCaptureArmed &&
                            (liveDetection?.stableProgress ?: 0f) > 0.05f -> "Hold steady..."
                        autoCaptureEnabled && !liveState.autoCaptureArmed ->
                            "Page captured - move to the next page"
                        else -> "Document detected"
                    }
                    if (hintText != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (feedbackMessage != null) {
                                MedAtlasGreenEnd.copy(alpha = 0.95f)
                            } else {
                                slateTheme.solidPopupBg.copy(alpha = 0.92f)
                            },
                            border = BorderStroke(1.dp, MedAtlasGreenStart.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 108.dp)
                        ) {
                            Text(
                                hintText,
                                color = if (feedbackMessage != null) Color.White else slateTheme.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Gallery import shortcut (bottom-left, CamScanner-style).
                    Surface(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = CircleShape,
                        color = slateTheme.solidPopupBg.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, slateTheme.dockBorder),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 22.dp, bottom = 32.dp)
                            .size(52.dp)
                            .testTag("scan_gallery_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                AppIcons.Image,
                                contentDescription = "Import from Gallery",
                                tint = slateTheme.text,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    if (zoomRatio > 1.05f) {
                        Surface(
                            onClick = {
                                zoomRatio = 1f
                                runCatching { boundCamera?.cameraControl?.setZoomRatio(1f) }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = slateTheme.solidPopupBg.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MedAtlasGreenStart.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 22.dp, bottom = 42.dp)
                        ) {
                            Text(
                                String.format("%.1fx", zoomRatio),
                                color = slateTheme.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Capture button with Auto Capture stability ring.
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 20.dp)
                            .size(76.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val progress = if (autoCaptureEnabled) {
                            liveDetection?.stableProgress ?: 0f
                        } else {
                            0f
                        }
                        if (progress > 0.01f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = MedAtlasGreenStart,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                                    useCenter = false,
                                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                                )
                            }
                        }
                        FloatingActionButton(
                            onClick = { performCapture() },
                            shape = CircleShape,
                            containerColor = MedAtlasGreenEnd,
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("scan_capture_btn")
                        ) {
                            Icon(
                                AppIcons.CameraAlt,
                                contentDescription = "Capture",
                                tint = Color.White
                            )
                        }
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
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MedAtlasGreenEnd.copy(alpha = 0.92f),
                                    modifier = Modifier.align(Alignment.BottomStart).padding(3.dp)
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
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

internal fun decodeRotatedScanBitmap(file: File, maxDimPx: Int = 2600): Bitmap? {
    val opts = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeFile(file.absolutePath, opts)
    if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
    var sample = 1
    while (opts.outWidth / sample > maxDimPx || opts.outHeight / sample > maxDimPx) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
    val orientation = runCatching {
        ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return applyExifOrientation(raw, orientation)
}

/** Decode a gallery image (content Uri) with the same size cap and EXIF
 *  rotation handling as a camera capture. */
internal fun decodeUriScanBitmap(context: Context, uri: Uri, maxDimPx: Int = 2600): Bitmap? {
    val resolver = context.contentResolver
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }
    if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
    var sample = 1
    while (opts.outWidth / sample > maxDimPx || opts.outHeight / sample > maxDimPx) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = runCatching {
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }.getOrNull() ?: return null
    val orientation = runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
    return applyExifOrientation(raw, orientation)
}

/** Split an open-book spread into left and right pages. A 0.5% overlap at
 *  the spine keeps text near the binding from being cut off. */
internal fun splitBookSpread(src: Bitmap): List<Bitmap> {
    if (src.width < 64 || src.height < 32) return listOf(src)
    val half = src.width / 2
    val overlap = (src.width * 0.005f).roundToInt()
    val leftW = (half + overlap).coerceAtMost(src.width)
    val rightX = (half - overlap).coerceAtLeast(0)
    val left = Bitmap.createBitmap(src, 0, 0, leftW, src.height)
    val right = Bitmap.createBitmap(src, rightX, 0, src.width - rightX, src.height)
    if (left !== src && right !== src) src.recycle()
    return listOf(left, right)
}

private fun applyExifOrientation(raw: Bitmap, orientation: Int): Bitmap {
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
    if (kotlin.math.abs(curAspect - targetAspect) < 0.02f) return src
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

internal data class QuadDetection(val quad: List<Offset>, val confidence: Float)

private val DEFAULT_SCAN_QUAD = listOf(
    Offset(0.06f, 0.06f),
    Offset(0.94f, 0.06f),
    Offset(0.94f, 0.94f),
    Offset(0.06f, 0.94f)
)

/**
 * Pure-Kotlin Sobel edge projection & document boundary detector (#06).
 * Scans a scaled-down proxy for page perimeter gradients in all 4 quadrants + edges
 * and returns normalized [TL, TR, BR, BL] corner coordinates with safe fallback margins.
 */
internal fun detectDocumentQuad(src: Bitmap): List<Offset> {
    if (src.width < 32 || src.height < 32) return DEFAULT_SCAN_QUAD

    val targetW = 160
    val targetH = (targetW * src.height.toFloat() / src.width.toFloat()).roundToInt().coerceIn(64, 260)
    val small = Bitmap.createScaledBitmap(src, targetW, targetH, true)
    val px = IntArray(targetW * targetH)
    small.getPixels(px, 0, targetW, 0, 0, targetW, targetH)
    if (small !== src) small.recycle()

    val lum = FloatArray(targetW * targetH) { i ->
        val c = px[i]
        0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)
    }
    return detectQuadFromLuminance(lum, targetW, targetH)?.quad ?: DEFAULT_SCAN_QUAD
}

/**
 * Core detector on a luminance grid. Returns null when the geometry is not
 * document-like; [QuadDetection.confidence] (0..1) reflects how strong the
 * weakest of the four page edges is, so live preview can ignore weak hits
 * while still capture uses the best-effort quad.
 */
internal fun detectQuadFromLuminance(
    lum: FloatArray,
    targetW: Int,
    targetH: Int
): QuadDetection? {
    if (targetW < 32 || targetH < 32 || lum.size < targetW * targetH) return null

    val gx = FloatArray(targetW * targetH)
    val gy = FloatArray(targetW * targetH)
    for (y in 1 until targetH - 1) {
        val r0 = (y - 1) * targetW
        val r1 = y * targetW
        val r2 = (y + 1) * targetW
        for (x in 1 until targetW - 1) {
            val sx = -lum[r0 + x - 1] - 2f * lum[r1 + x - 1] - lum[r2 + x - 1] +
                lum[r0 + x + 1] + 2f * lum[r1 + x + 1] + lum[r2 + x + 1]
            val sy = -lum[r0 + x - 1] - 2f * lum[r0 + x] - lum[r0 + x + 1] +
                lum[r2 + x - 1] + 2f * lum[r2 + x] + lum[r2 + x + 1]
            gx[r1 + x] = kotlin.math.abs(sx)
            gy[r1 + x] = kotlin.math.abs(sy)
        }
    }

    // Find strong outer horizontal boundaries (top edge & bottom edge)
    val topSearchEnd = (targetH * 0.38f).toInt()
    val botSearchStart = (targetH * 0.62f).toInt()
    val leftSearchEnd = (targetW * 0.38f).toInt()
    val rightSearchStart = (targetW * 0.62f).toInt()

    var topY = (targetH * 0.06f).toInt()
    var bestTopScore = 0f
    for (y in 4 until topSearchEnd) {
        var score = 0f
        for (x in (targetW * 0.18f).toInt() until (targetW * 0.82f).toInt()) {
            score += gy[y * targetW + x]
        }
        if (score > bestTopScore) {
            bestTopScore = score
            topY = y
        }
    }

    var botY = (targetH * 0.94f).toInt()
    var bestBotScore = 0f
    for (y in botSearchStart until targetH - 4) {
        var score = 0f
        for (x in (targetW * 0.18f).toInt() until (targetW * 0.82f).toInt()) {
            score += gy[y * targetW + x]
        }
        if (score > bestBotScore) {
            bestBotScore = score
            botY = y
        }
    }

    var leftX = (targetW * 0.06f).toInt()
    var bestLeftScore = 0f
    for (x in 4 until leftSearchEnd) {
        var score = 0f
        for (y in (targetH * 0.18f).toInt() until (targetH * 0.82f).toInt()) {
            score += gx[y * targetW + x]
        }
        if (score > bestLeftScore) {
            bestLeftScore = score
            leftX = x
        }
    }

    var rightX = (targetW * 0.94f).toInt()
    var bestRightScore = 0f
    for (x in rightSearchStart until targetW - 4) {
        var score = 0f
        for (y in (targetH * 0.18f).toInt() until (targetH * 0.82f).toInt()) {
            score += gx[y * targetW + x]
        }
        if (score > bestRightScore) {
            bestRightScore = score
            rightX = x
        }
    }

    // Refine each corner locally based on quadrant edge intensity
    fun refineCorner(baseX: Int, baseY: Int, xDir: Int, yDir: Int): Offset {
        val rx0 = (baseX - 8).coerceIn(2, targetW - 3)
        val rx1 = (baseX + 8).coerceIn(rx0, targetW - 3)
        val ry0 = (baseY - 8).coerceIn(2, targetH - 3)
        val ry1 = (baseY + 8).coerceIn(ry0, targetH - 3)
        var bestX = baseX
        var bestY = baseY
        var bestVal = -1f
        for (y in ry0..ry1) {
            for (x in rx0..rx1) {
                val edgeMag = gx[y * targetW + x] + gy[y * targetW + x]
                val outerBias = (xDir * (baseX - x) + yDir * (baseY - y)) * 2f
                val v = edgeMag + outerBias
                if (v > bestVal) {
                    bestVal = v
                    bestX = x
                    bestY = y
                }
            }
        }
        return Offset(
            (bestX.toFloat() / targetW).coerceIn(0.02f, 0.98f),
            (bestY.toFloat() / targetH).coerceIn(0.02f, 0.98f)
        )
    }

    val tl = refineCorner(leftX, topY, 1, 1)
    val tr = refineCorner(rightX, topY, -1, 1)
    val br = refineCorner(rightX, botY, -1, -1)
    val bl = refineCorner(leftX, botY, 1, -1)

    val widthOk = (tr.x - tl.x) > 0.35f && (br.x - bl.x) > 0.35f
    val heightOk = (bl.y - tl.y) > 0.35f && (br.y - tr.y) > 0.35f
    if (!widthOk || !heightOk) return null

    // Confidence from the weakest edge: average Sobel magnitude along it.
    val horizSamples = (targetW * 0.64f).coerceAtLeast(1f)
    val vertSamples = (targetH * 0.64f).coerceAtLeast(1f)
    val weakestAvg = min(
        min(bestTopScore / horizSamples, bestBotScore / horizSamples),
        min(bestLeftScore / vertSamples, bestRightScore / vertSamples)
    )
    val confidence = (weakestAvg / 110f).coerceIn(0f, 1f)
    return QuadDetection(listOf(tl, tr, br, bl), confidence)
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
            // Stride sample inside cell for speed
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

            // Push bright paper >= 224 cleanly toward crisp white while deepening dark ink
            val lum = (nr + ng + nb) / 3f
            if (lum > 224f) {
                val boost = (lum - 224f) / 31f
                nr += (255f - nr) * boost
                ng += (255f - ng) * boost
                nb += (255f - nb) * boost
            } else {
                // Local contrast & optional vibrance for text/diagrams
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

private class LumGrid(val lum: FloatArray, val width: Int, val height: Int)

private fun rotateLuminance(src: LumGrid, rotationDegrees: Int): LumGrid {
    val w = src.width
    val h = src.height
    return when ((rotationDegrees % 360 + 360) % 360) {
        90 -> {
            val out = FloatArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    out[x * h + (h - 1 - y)] = src.lum[y * w + x]
                }
            }
            LumGrid(out, h, w)
        }
        180 -> {
            val out = FloatArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    out[(h - 1 - y) * w + (w - 1 - x)] = src.lum[y * w + x]
                }
            }
            LumGrid(out, w, h)
        }
        270 -> {
            val out = FloatArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    out[(w - 1 - x) * h + y] = src.lum[y * w + x]
                }
            }
            LumGrid(out, h, w)
        }
        else -> src
    }
}

private fun maxQuadDelta(a: List<Offset>, b: List<Offset>): Float {
    var worst = 0f
    for (i in 0 until min(a.size, b.size)) {
        worst = max(worst, abs(a[i].x - b[i].x))
        worst = max(worst, abs(a[i].y - b[i].y))
    }
    return worst
}

private fun quadAreaFraction(quad: List<Offset>): Float {
    if (quad.size < 4) return 0f
    var sum = 0f
    for (i in quad.indices) {
        val p = quad[i]
        val q = quad[(i + 1) % quad.size]
        sum += p.x * q.y - q.x * p.y
    }
    return abs(sum) / 2f
}

/**
 * Live document detection on the camera analysis stream (Y plane only, so it
 * is cheap). Runs on the analyzer thread; results are emitted to the UI as
 * [LiveDetection] with a smoothed quad and Auto Capture stability progress.
 * After a capture, Auto Capture stays disarmed until the page moves away or
 * a clearly different page position is seen, preventing duplicate captures.
 */
internal fun analyzeLiveFrame(
    proxy: ImageProxy,
    state: ScanLiveState,
    emit: (LiveDetection?) -> Unit
) {
    val now = System.currentTimeMillis()
    if (now - state.lastAnalyzedMs < 110L) {
        proxy.close()
        return
    }
    state.lastAnalyzedMs = now
    try {
        val plane = proxy.planes.firstOrNull() ?: run {
            emit(null)
            return
        }
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val srcW = proxy.width
        val srcH = proxy.height
        if (srcW < 64 || srcH < 64) {
            emit(null)
            return
        }
        val gridW = min(160, srcW)
        val gridH = (gridW * srcH / srcW).coerceIn(48, 280)
        val lum = FloatArray(gridW * gridH)
        for (gy in 0 until gridH) {
            val sy = (gy * srcH / gridH).coerceAtMost(srcH - 1)
            val rowBase = sy * rowStride
            for (gx in 0 until gridW) {
                val sx = (gx * srcW / gridW).coerceAtMost(srcW - 1)
                lum[gy * gridW + gx] =
                    (buffer.get(rowBase + sx * pixelStride).toInt() and 0xFF).toFloat()
            }
        }
        val upright = rotateLuminance(
            LumGrid(lum, gridW, gridH),
            proxy.imageInfo.rotationDegrees
        )
        val detection = detectQuadFromLuminance(upright.lum, upright.width, upright.height)
        val valid = detection != null &&
            detection.confidence >= 0.30f &&
            quadAreaFraction(detection.quad) >= 0.16f

        if (!valid || detection == null) {
            state.prevRawQuad = null
            state.smoothedQuad = null
            state.stableSinceMs = 0L
            // Page left the frame: the next page may auto-capture again.
            state.autoCaptureArmed = true
            if (state.lastEmitted != null) {
                state.lastEmitted = null
                emit(null)
            }
            return
        }

        val rawQuad = detection.quad
        // Re-arm when the page has clearly moved since the last capture.
        if (!state.autoCaptureArmed) {
            val captured = state.capturedQuad
            if (captured == null || maxQuadDelta(rawQuad, captured) > 0.07f) {
                state.autoCaptureArmed = true
                state.stableSinceMs = 0L
            }
        }

        val prevSmoothed = state.smoothedQuad
        val smoothed = if (prevSmoothed != null && maxQuadDelta(rawQuad, prevSmoothed) < 0.30f) {
            rawQuad.mapIndexed { i, p ->
                Offset(
                    prevSmoothed[i].x + (p.x - prevSmoothed[i].x) * 0.45f,
                    prevSmoothed[i].y + (p.y - prevSmoothed[i].y) * 0.45f
                )
            }
        } else {
            rawQuad
        }
        state.smoothedQuad = smoothed

        val prevRaw = state.prevRawQuad
        val still = prevRaw != null && maxQuadDelta(rawQuad, prevRaw) < 0.016f
        state.prevRawQuad = rawQuad
        val progress = if (state.autoCaptureArmed && detection.confidence >= 0.38f) {
            if (still) {
                if (state.stableSinceMs == 0L) state.stableSinceMs = now
                ((now - state.stableSinceMs).toFloat() / 900f).coerceIn(0f, 1f)
            } else {
                state.stableSinceMs = now
                0f
            }
        } else {
            state.stableSinceMs = 0L
            0f
        }

        val result = LiveDetection(
            quad = smoothed,
            frameAspect = upright.width.toFloat() / upright.height.toFloat(),
            confidence = detection.confidence,
            stableProgress = progress
        )
        val last = state.lastEmitted
        val changed = last == null ||
            maxQuadDelta(result.quad, last.quad) > 0.003f ||
            abs(result.stableProgress - last.stableProgress) > 0.04f ||
            (result.stableProgress >= 1f && last.stableProgress < 1f)
        if (changed) {
            state.lastEmitted = result
            emit(result)
        }
    } catch (t: Throwable) {
        // Analysis must never crash the camera; drop this frame.
    } finally {
        proxy.close()
    }
}
