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
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.theme.slateThemeBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.max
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
    var aspectGuide by remember { mutableStateOf(ScanAspectGuide.A4) }
    var qualityPreset by remember { mutableStateOf(ScanQualityPreset.FULL_HD) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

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
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                }
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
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
                                    runCatching {
                                        cameraProvider.unbindAll()
                                        val cam = cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            cap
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
                        // Optional 3x3 Grid & Document Framing Guide matching resized viewport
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
                            val inset = 10f
                            drawRect(
                                color = frameAccent.copy(alpha = 0.85f),
                                topLeft = Offset(inset, inset),
                                size = Size((cw - inset * 2f).coerceAtLeast(10f), (ch - inset * 2f).coerceAtLeast(10f)),
                                style = Stroke(width = 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
                            )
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
                        onClick = {
                            if (isDecodingCapture) return@FloatingActionButton
                            val cap = imageCapture ?: return@FloatingActionButton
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
                                        scope.launch {
                                            val newItem = withContext(Dispatchers.IO) {
                                                val decoded = decodeRotatedScanBitmap(outFile)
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
                        },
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

internal fun decodeRotatedScanBitmap(file: File): Bitmap? {
    val opts = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeFile(file.absolutePath, opts)
    if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
    var sample = 1
    while (opts.outWidth / sample > 2600 || opts.outHeight / sample > 2600) {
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

/**
 * Pure-Kotlin Sobel edge projection & document boundary detector (#06).
 * Scans a scaled-down proxy for page perimeter gradients in all 4 quadrants + edges
 * and returns normalized [TL, TR, BR, BL] corner coordinates with safe fallback margins.
 */
internal fun detectDocumentQuad(src: Bitmap): List<Offset> {
    val defaultQuad = listOf(
        Offset(0.06f, 0.06f),
        Offset(0.94f, 0.06f),
        Offset(0.94f, 0.94f),
        Offset(0.06f, 0.94f)
    )
    if (src.width < 32 || src.height < 32) return defaultQuad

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
    return if (widthOk && heightOk) listOf(tl, tr, br, bl) else defaultQuad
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
