package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.AppSettings
import com.example.data.preferences.StylusButtonAction
import com.example.model.AnnotationType
import com.example.model.HighlighterMode
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.model.PdfFormField
import com.example.model.PdfSearchHit
import com.example.model.PdfTextSpan
import com.example.model.PenStyle
import com.example.model.SelectionMode
import com.example.model.ShapeGeometryRules
import com.example.model.ShapeKind
import com.example.model.StampKind
import com.example.model.StrokeDashStyle
import com.example.model.StrokePoint
import com.example.model.TextAlignChoice
import com.example.model.TextFontChoice
import com.example.pdf.PdfDocumentEngine
import com.example.ui.theme.AppIcons
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.viewmodel.EditorTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private enum class SelectDragMode {
    NONE, MOVE,
    RESIZE_TL, RESIZE_TR, RESIZE_BL, RESIZE_BR,
    RESIZE_T, RESIZE_B, RESIZE_L, RESIZE_R,
    ROTATE, LASSO_DRAW, RECT_DRAW, STROKE_DRAW
}

private data class LaserPoint(val pos: Offset, val timeMs: Long)
private data class LaserStroke(val points: MutableList<LaserPoint> = mutableListOf())

private data class StrokeGeomCacheKey(
    val id: String,
    val pointsRefHash: Int,
    val pointCount: Int,
    val penStyleOrdinal: Int,
    val isSmooth: Boolean,
    val pxStrokeBucket: Int,
    val wInt: Int,
    val hInt: Int,
    val zoomBucket: Int
)

private class CachedStrokeGeom(
    val nativePath: android.graphics.Path? = null,
    val subPts: List<StrokePoint>? = null,
    val radii: FloatArray? = null
)

private object CommittedStrokeGeomCache {
    private val cache = LruCache<StrokeGeomCacheKey, CachedStrokeGeom>(96)
    fun get(key: StrokeGeomCacheKey): CachedStrokeGeom? = cache.get(key)
    fun put(key: StrokeGeomCacheKey, value: CachedStrokeGeom) {
        cache.put(key, value)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun InteractivePdfPageCanvas(
    pageIndex: Int,
    pageBitmap: Bitmap?,
    zoomTileBitmap: Bitmap? = null,
    zoomTileRect: Rect? = null,
    annotations: List<PageAnnotation>,
    activeTool: EditorTool,
    penStyle: PenStyle,
    highlighterMode: HighlighterMode,
    hlWaveAmplitude: Float = 1.0f,
    shapeKind: ShapeKind,
    dashStyle: StrokeDashStyle,
    activeColor: Int,
    fillColor: Int?,
    strokeWidth: Float,
    opacity: Float,
    selectedIds: Set<String>,
    settings: AppSettings,
    readOnly: Boolean,
    gridSnap: Boolean,
    showRuler: Boolean,
    showProtractor: Boolean,
    presentationMode: Boolean,
    presentationEditingEnabled: Boolean = true,
    textSpans: List<PdfTextSpan> = emptyList(),
    eraserIsPixel: Boolean = false,
    eraserSize: Float = 18f,
    erasePen: Boolean = true,
    eraseHighlighter: Boolean = true,
    eraseShape: Boolean = true,
    eraseText: Boolean = true,
    eraseOther: Boolean = true,
    eraseImage: Boolean = true,
    eraseSticker: Boolean = true,
    eraseStickyNote: Boolean = true,
    eraseLink: Boolean = true,
    eraseStamp: Boolean = true,
    eraseSignature: Boolean = true,
    zoomScale: Float = 1f,
    selectIsLasso: Boolean = false,
    selectionMode: SelectionMode = if (selectIsLasso) SelectionMode.LASSO else SelectionMode.BOX,
    shapeFillOpacity: Float = 0.55f,
    shapeShowCenterPoint: Boolean = false,
    shapeShowIncircle: Boolean = false,
    shapeShowCircumcircle: Boolean = false,
    shapeAutoMode: Boolean = false,
    laserColorArgb: Int = 0xFFEF4444.toInt(),
    laserWidth: Float = 6f,
    laserFadeSec: Float = 1.5f,
    laserPointOnly: Boolean = false,
    laserBlink: Boolean = true,
    pageAspect: Float = 0.707f,
    pageBackground: PageBackgroundSpec? = null,
    nightMode: Boolean = false,
    searchHits: List<PdfSearchHit> = emptyList(),
    activeSearchHitIndex: Int = -1,
    formFields: List<PdfFormField> = emptyList(),
    onTapFormField: ((PdfFormField) -> Unit)? = null,
    playingAudioNoteId: String? = null,
    playingAudioPositionMs: Long = 0L,
    onTapAudioSyncedAnnotation: ((String, Long) -> Unit)? = null,
    hasAnnotationClipboard: Boolean = false,
    onPasteAtPosition: ((Float, Float) -> Unit)? = null,
    onAddAnnotation: (PageAnnotation) -> Unit,
    onUpdateAnnotation: (PageAnnotation, Boolean) -> Unit,
    onBeginSelectionUndo: () -> Unit = {},
    onUpdateAnnotationsLive: (Map<String, PageAnnotation>) -> Unit = {},
    onSelectAnnotations: (Set<String>) -> Unit,
    onSelectionBoundsChanged: ((Int, Rect?) -> Unit)? = null,
    onLiveStrokeChanged: ((Int, PageAnnotation?) -> Unit)? = null,
    onEraseByIds: (Set<String>) -> Unit,
    onBeginPixelErase: () -> Unit,
    onPixelEraseAt: (Float, Float, Float, Float) -> Unit,
    onPickColor: (Int) -> Unit,
    onTapPlaceTextBox: (Float, Float, PageAnnotation?) -> Unit,
    onTapPlaceStickyNote: (Float, Float, PageAnnotation?) -> Unit,
    onTapPlaceImage: (Float, Float) -> Unit,
    onTapPlaceSignature: (Float, Float) -> Unit,
    onTapPlaceStamp: (Float, Float) -> Unit,
    onTapPlaceSticker: (Float, Float) -> Unit,
    onTapInternalLink: (Float, Float, PageAnnotation?) -> Unit,
    onTapVoiceNote: (Float, Float, PageAnnotation?) -> Unit = { _, _, _ -> },
    onFollowUrl: (String) -> Unit = {},
    onFollowPageLink: (String?, Int) -> Unit = { _, _ -> },
    onTriggerStylusAction: (StylusButtonAction) -> Unit,
    onWritingActiveChanged: (Boolean) -> Unit = {},
    onPageInteraction: ((Int) -> Unit)? = null,
    onTouchDownCanvas: (() -> Unit)? = null,
    trackLiveStroke: Boolean = false,
    onLaserStrokesChanged: ((List<com.example.recording.RecordingLaserStroke>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val canvasContext = LocalContext.current
    val hostView = LocalView.current
    val hostDensity = LocalDensity.current.density

    // Exact rendered composable size for 1:1 pointer -> normalized coordinate mapping
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var pendingPinTapCandidate by remember { mutableStateOf<PageAnnotation?>(null) }
    var pendingPinDownPx by remember { mutableStateOf(Offset.Zero) }

    val mutableActivePoints = remember { ArrayList<StrokePoint>(256) }
    var activeStrokeTick by remember { mutableIntStateOf(0) }
    var isLiveStrokeActive by remember { mutableStateOf(false) }
    fun clearActiveStroke() {
        mutableActivePoints.clear()
        isLiveStrokeActive = false
        activeStrokeTick++
    }
    var textHighlightStart by remember { mutableStateOf<Offset?>(null) }
    var textHighlightPreviewLines by remember { mutableStateOf<List<Pair<StrokePoint, StrokePoint>>>(emptyList()) }

    var shapeStart by remember { mutableStateOf<Offset?>(null) }
    var shapeEnd by remember { mutableStateOf<Offset?>(null) }

    // Selection states
    var selectDragMode by remember { mutableStateOf(SelectDragMode.NONE) }
    var lassoPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var strokeSelectPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var rectSelectStart by remember { mutableStateOf<Offset?>(null) }
    var rectSelectEnd by remember { mutableStateOf<Offset?>(null) }
    var gestureStartNorm by remember { mutableStateOf(Offset.Zero) }
    var initialSelectionSnapshot by remember { mutableStateOf<Map<String, PageAnnotation>>(emptyMap()) }
    var initialCombinedBounds by remember { mutableStateOf<Rect?>(null) }
    var initialRotateAngleRad by remember { mutableFloatStateOf(0f) }
    var rotateBaseStartDeg by remember { mutableFloatStateOf(0f) }
    var isRotatingSelection by remember { mutableStateOf(false) }
    var activeRotateDeg by remember { mutableFloatStateOf(0f) }
    var snappedRotateAxis by remember { mutableStateOf<Float?>(null) }
    var lastSnapHapticAxis by remember { mutableStateOf<Float?>(null) }
    var snapCenterX by remember { mutableStateOf(false) }
    var snapCenterY by remember { mutableStateOf(false) }
    var lastSnapCenterX by remember { mutableStateOf(false) }
    var lastSnapCenterY by remember { mutableStateOf(false) }
    var didBeginSelectionUndo by remember { mutableStateOf(false) }
    var selectPointerMoved by remember { mutableStateOf(false) }
    var activeSinglePinCandidate by remember { mutableStateOf<PageAnnotation?>(null) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    var lastTapAnnId by remember { mutableStateOf<String?>(null) }

    // Live eraser circle indicator & continuous sweep tracking + bounded IO-decoded image cache
    var eraserCursorNorm by remember { mutableStateOf<Offset?>(null) }
    var lastPixelEraseNorm by remember { mutableStateOf<Offset?>(null) }
    var lastStylusSeenMs by remember { mutableLongStateOf(0L) }
    var hoverCursorNorm by remember { mutableStateOf<Offset?>(null) }
    var hoverIsEraser by remember { mutableStateOf(false) }
    val imageBitmapCache = remember {
        object : LruCache<String, Bitmap>(24 * 1024) {
            override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
        }
    }
    var imageDecodeRevision by remember { mutableIntStateOf(0) }
    var blockedUntilAllUp by remember { mutableStateOf(false) }

    // Long-press empty canvas Paste pill state (#21)
    var pastePillNorm by remember { mutableStateOf<Offset?>(null) }
    var longPressOriginNorm by remember { mutableStateOf<Offset?>(null) }
    var longPressCancelled by remember { mutableStateOf(false) }
    var longPressToken by remember { mutableIntStateOf(0) }
    val curHasClipboard by rememberUpdatedState(hasAnnotationClipboard)
    val curOnPasteAtPosition by rememberUpdatedState(onPasteAtPosition)
    val curReadOnly by rememberUpdatedState(readOnly)
    val curOnLiveStrokeChanged by rememberUpdatedState(onLiveStrokeChanged)
    val curOnPageInteraction by rememberUpdatedState(onPageInteraction)
    val curOnTouchDownCanvas by rememberUpdatedState(onTouchDownCanvas)

    LaunchedEffect(longPressToken) {
        val origin = longPressOriginNorm ?: return@LaunchedEffect
        if (longPressCancelled || !curHasClipboard || curReadOnly) return@LaunchedEffect
        delay(480L)
        if (!longPressCancelled && longPressOriginNorm == origin && curHasClipboard && !curReadOnly) {
            clearActiveStroke()
            curOnLiveStrokeChanged?.invoke(pageIndex, null)
            shapeStart = null
            shapeEnd = null
            selectDragMode = SelectDragMode.NONE
            lassoPoints = emptyList()
            strokeSelectPoints = emptyList()
            rectSelectStart = null
            rectSelectEnd = null
            blockedUntilAllUp = true
            onWritingActiveChanged(false)
            pastePillNorm = origin
            try {
                hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            } catch (_: Throwable) { }
        }
    }

    // Secret developer touch alignment debug dots
    val debugTouchDots = remember { mutableStateListOf<Offset>() }

    // Presentation / Laser Pointer independent smooth Bezier strokes
    val laserStrokes = remember { mutableStateListOf<LaserStroke>() }
    var laserHasActive by remember { mutableStateOf(false) }
    var laserFrameNowMs by remember { mutableLongStateOf(0L) }
    val curLaserFadeSec by rememberUpdatedState(laserFadeSec)
    val curLaserBlink by rememberUpdatedState(laserBlink)
    val curOnLaserStrokesChanged by rememberUpdatedState(onLaserStrokesChanged)
    val curTrackLiveStrokeForLaser by rememberUpdatedState(trackLiveStroke)
    LaunchedEffect(laserHasActive) {
        while (laserHasActive) {
            val now = System.currentTimeMillis()
            laserFrameNowMs = now
            val fadeMs = (curLaserFadeSec * 1000f).toLong().coerceIn(500L, 4500L)
            laserStrokes.forEach { stroke ->
                stroke.points.removeAll { now - it.timeMs > fadeMs }
            }
            laserStrokes.removeAll { it.points.isEmpty() }
            if (curTrackLiveStrokeForLaser) {
                curOnLaserStrokesChanged?.invoke(
                    laserStrokes.map { st ->
                        com.example.recording.RecordingLaserStroke(
                            st.points.map { p -> com.example.recording.RecordingLaserPoint(p.pos.x, p.pos.y, p.timeMs) }
                        )
                    }
                )
            }
            if (laserStrokes.isEmpty()) {
                laserHasActive = false
                if (curTrackLiveStrokeForLaser) curOnLaserStrokesChanged?.invoke(emptyList())
                break
            }
            delay(16L)
        }
        if (curTrackLiveStrokeForLaser && laserStrokes.isEmpty()) {
            curOnLaserStrokesChanged?.invoke(emptyList())
        }
    }

    // Interactive Ruler & Protractor state (normalized) with magnetic snap HUD tracking
    var rulerXNorm by remember { mutableFloatStateOf(0.5f) }
    var rulerYNorm by remember { mutableFloatStateOf(0.45f) }
    var rulerAngleDeg by remember { mutableFloatStateOf(0f) }
    var protractorCenterNorm by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var protractorAngleDeg by remember { mutableFloatStateOf(0f) }
    var activeRulerSnapStartNorm by remember { mutableStateOf<Offset?>(null) }
    var activeRulerSnapEndNorm by remember { mutableStateOf<Offset?>(null) }
    var activeRulerSnapCm by remember { mutableStateOf<Float?>(null) }
    var activeProtractorSnapDeg by remember { mutableStateOf<Int?>(null) }
    var activeProtractorSnapArc by remember { mutableStateOf(false) }
    var lastRulerHapticSnap by remember { mutableStateOf(false) }
    var lastProtractorHapticDeg by remember { mutableStateOf<Int?>(null) }

    // Report combined selection bounds on this page to PdfEditorScreen for floating bar placement
    val pageAnns = remember(annotations, pageIndex) {
        annotations.filter { it.pageIndex == pageIndex }.sortedBy { it.layerOrder }
    }
    val selectedPageAnns = remember(pageAnns, selectedIds) {
        pageAnns.filter { it.id in selectedIds }
    }
    val combinedSelectionBounds = remember(selectedPageAnns) {
        computeCombinedBounds(selectedPageAnns)
    }
    LaunchedEffect(pageIndex, combinedSelectionBounds) {
        onSelectionBoundsChanged?.invoke(pageIndex, combinedSelectionBounds)
    }

    // Async IO image decoding with downsampling so Canvas.draw never stalls the UI thread or OOMs
    val imageMediaPaths = remember(pageAnns) {
        pageAnns.asSequence()
            .filter { it.type == AnnotationType.IMAGE }
            .mapNotNull { it.mediaPath }
            .distinct()
            .toList()
    }
    LaunchedEffect(imageMediaPaths) {
        val missing = imageMediaPaths.filter { p ->
            val cached = imageBitmapCache.get(p)
            cached == null || cached.isRecycled
        }
        if (missing.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                missing.forEach { path ->
                    decodeDownsampledImageBitmap(path, maxDimPx = 1400)?.let { bmp ->
                        imageBitmapCache.put(path, bmp)
                    }
                }
            }
            imageDecodeRevision++
        }
    }

    // Hold-to-snap Shape Recognition timer (polls without cancelling on every pointer sample)
    LaunchedEffect(isLiveStrokeActive, settings.shapeRecognition) {
        if (!isLiveStrokeActive || !settings.shapeRecognition || activeTool != EditorTool.PEN) return@LaunchedEffect
        var lastSeenTick = -1
        var stagnantMs = 0L
        while (isLiveStrokeActive) {
            delay(120L)
            if (!isLiveStrokeActive) break
            val curTick = activeStrokeTick
            if (curTick == lastSeenTick) {
                stagnantMs += 120L
                if (stagnantMs >= 480L && mutableActivePoints.size >= 10) {
                    val cw = canvasSize.width.toFloat().coerceAtLeast(100f)
                    val ch = canvasSize.height.toFloat().coerceAtLeast(140f)
                    val snapshot = ArrayList(mutableActivePoints)
                    val snapped = tryRecognizeShape(snapshot, cw, ch, activeColor, strokeWidth, opacity, pageIndex)
                    if (snapped != null) {
                        clearActiveStroke()
                        curOnLiveStrokeChanged?.invoke(pageIndex, null)
                        onAddAnnotation(snapped)
                    }
                    break
                }
            } else {
                lastSeenTick = curTick
                stagnantMs = 0L
            }
        }
    }

    // Keep fresh state references for pointerInput gesture handler
    val curCanvasSize by rememberUpdatedState(canvasSize)
    val curPageAnns by rememberUpdatedState(pageAnns)
    val curSelectedIds by rememberUpdatedState(selectedIds)
    val curActiveTool by rememberUpdatedState(activeTool)
    val curPenStyle by rememberUpdatedState(penStyle)
    val curHighlighterMode by rememberUpdatedState(highlighterMode)
    val curHlWaveAmp by rememberUpdatedState(hlWaveAmplitude)
    val curShapeKind by rememberUpdatedState(shapeKind)
    val curDashStyle by rememberUpdatedState(dashStyle)
    val curActiveColor by rememberUpdatedState(activeColor)
    val curFillColor by rememberUpdatedState(fillColor)
    val curShapeFillOpacity by rememberUpdatedState(shapeFillOpacity)
    val curShapeShowCenter by rememberUpdatedState(shapeShowCenterPoint)
    val curShapeShowIncircle by rememberUpdatedState(shapeShowIncircle)
    val curShapeShowCircum by rememberUpdatedState(shapeShowCircumcircle)
    val curShapeAutoMode by rememberUpdatedState(shapeAutoMode)
    val curStrokeWidth by rememberUpdatedState(strokeWidth)
    val curOpacity by rememberUpdatedState(opacity)
    val curSettings by rememberUpdatedState(settings)
    val curGridSnap by rememberUpdatedState(gridSnap)
    val curShowRuler by rememberUpdatedState(showRuler)
    val curShowProtractor by rememberUpdatedState(showProtractor)
    val curPresentationMode by rememberUpdatedState(presentationMode)
    val curPresentationEditingEnabled by rememberUpdatedState(presentationEditingEnabled)
    val curTextSpans by rememberUpdatedState(textSpans)
    val curEraserIsPixel by rememberUpdatedState(eraserIsPixel)
    val curEraserSize by rememberUpdatedState(eraserSize)
    val curErasePen by rememberUpdatedState(erasePen)
    val curEraseHighlighter by rememberUpdatedState(eraseHighlighter)
    val curEraseShape by rememberUpdatedState(eraseShape)
    val curEraseText by rememberUpdatedState(eraseText)
    val curEraseOther by rememberUpdatedState(eraseOther)
    val curEraseImage by rememberUpdatedState(eraseImage)
    val curEraseSticker by rememberUpdatedState(eraseSticker)
    val curEraseStickyNote by rememberUpdatedState(eraseStickyNote)
    val curEraseLink by rememberUpdatedState(eraseLink)
    val curEraseStamp by rememberUpdatedState(eraseStamp)
    val curEraseSignature by rememberUpdatedState(eraseSignature)
    val curZoomScale by rememberUpdatedState(zoomScale)
    val curSelectIsLasso by rememberUpdatedState(selectIsLasso)
    val curSelectionMode by rememberUpdatedState(selectionMode)
    val curPageAspect by rememberUpdatedState(pageAspect)
    val curPageBitmap by rememberUpdatedState(pageBitmap)
    val curTrackLiveStroke by rememberUpdatedState(trackLiveStroke)
    val pageFormFields = remember(formFields, pageIndex) {
        formFields.filter { it.pageIndex == pageIndex }
    }
    val curPageFormFields by rememberUpdatedState(pageFormFields)
    val curOnTapFormField by rememberUpdatedState(onTapFormField)
    val curOnTapAudioSyncedAnnotation by rememberUpdatedState(onTapAudioSyncedAnnotation)

    val pageSearchHits = remember(searchHits, pageIndex) {
        searchHits.filter { it.pageIndex == pageIndex }
    }

    Box(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .background(if (nightMode) Color(0xFF121212) else Color.White)
    ) {
        val widthPx = canvasSize.width.toFloat().coerceAtLeast(1f)
        val heightPx = canvasSize.height.toFloat().coerceAtLeast(1f)

        // 1. Base rendered PDF bitmap
        if (pageBitmap != null && !pageBitmap.isRecycled) {
            Image(
                bitmap = pageBitmap.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 1a. High-Zoom Region Tile Overlay (crisp PDF detail at >2.05x zoom without OOM)
        val zoomTileImage = remember(zoomTileBitmap) {
            zoomTileBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
        }
        if (zoomScale > 2.05f && zoomTileImage != null && zoomTileRect != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dstL = (zoomTileRect.left * size.width).roundToInt()
                val dstT = (zoomTileRect.top * size.height).roundToInt()
                val dstR = (zoomTileRect.right * size.width).roundToInt()
                val dstB = (zoomTileRect.bottom * size.height).roundToInt()
                if (dstR > dstL && dstB > dstT) {
                    drawImage(
                        image = zoomTileImage,
                        dstOffset = IntOffset(dstL, dstT),
                        dstSize = IntSize(dstR - dstL, dstB - dstT)
                    )
                }
            }
        }

        // 1b. Non-destructive PageBackgroundSpec layer (F13 / F27: preserved independently from ink/objects)
        if (pageBackground != null && pageBackground.kind != PageBackgroundKind.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                PdfDocumentEngine.drawBackgroundSpecOnCanvas(
                    context = canvasContext,
                    canvas = drawContext.canvas.nativeCanvas,
                    w = size.width,
                    h = size.height,
                    spec = pageBackground,
                    nightMode = nightMode
                )
            }
        }

        // 2. Grid Overlay if enabled
        if (gridSnap) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 16
                val stepX = size.width / cols
                val stepY = stepX
                var x = stepX
                while (x < size.width) {
                    drawLine(Color(0x282563EB), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += stepX
                }
                var y = stepY
                while (y < size.height) {
                    drawLine(Color(0x282563EB), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += stepY
                }
            }
        }

        // 3A. Committed Annotations & Search Highlights Canvas (isolated from active stroke ticks for zero-lag ink)
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val decodeTick = imageDecodeRevision
            val w = size.width
            val h = size.height

            pageAnns.forEach { ann ->
                val isSyncedNote = !ann.audioNoteId.isNullOrBlank() && ann.audioTimestampMs != null
                val isPlayingSynced = isSyncedNote && playingAudioNoteId != null && ann.audioNoteId == playingAudioNoteId
                val audioTs = ann.audioTimestampMs ?: 0L
                val isReachedDuringPlayback = isPlayingSynced && audioTs <= (playingAudioPositionMs + 350L)
                val isCurrentlyActiveWindow = isPlayingSynced && abs(playingAudioPositionMs - audioTs) <= 1500L

                if (isCurrentlyActiveWindow) {
                    val b = annotationBounds(ann)
                    val padPx = with(this) { 4.dp.toPx() } / zoomScale.coerceAtLeast(1f)
                    drawRoundRect(
                        color = Color(0x3006B6D4),
                        topLeft = Offset(b.left * w - padPx, b.top * h - padPx),
                        size = Size(((b.right - b.left) * w + padPx * 2f).coerceAtLeast(10f), ((b.bottom - b.top) * h + padPx * 2f).coerceAtLeast(10f)),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }

                drawSingleAnnotation(
                    ann = ann,
                    textMeasurer = textMeasurer,
                    nightMode = nightMode,
                    imageBitmapProvider = { path ->
                        imageBitmapCache.get(path)?.takeIf { !it.isRecycled }
                    },
                    zoomScale = zoomScale
                )

                if (isSyncedNote && !presentationMode) {
                    val markerPt = ann.points.firstOrNull()?.let { Offset(it.x * w, it.y * h) }
                        ?: Offset(ann.left * w, ann.top * h)
                    val dotR = with(this) { (if (isCurrentlyActiveWindow) 4.5f else 3f).dp.toPx() } / zoomScale.coerceAtLeast(1f)
                    val dotColor = when {
                        isCurrentlyActiveWindow -> Color(0xFF06B6D4)
                        isReachedDuringPlayback -> Color(0xFF10B981)
                        else -> Color(0xFFF59E0B)
                    }
                    drawCircle(color = Color.White.copy(alpha = 0.9f), radius = dotR + 1.5f, center = markerPt)
                    drawCircle(color = dotColor, radius = dotR, center = markerPt)
                }
            }

            // Interactive PDF Form Field visual outlines (Update 7)
            if (!presentationMode && pageFormFields.isNotEmpty() && (activeTool == EditorTool.FORM_FILL || activeTool == EditorTool.PAN_READ)) {
                val formHighlight = activeTool == EditorTool.FORM_FILL
                val strokeColor = if (formHighlight) Color(0xFF0284C7) else Color(0x880284C7)
                val fillTint = if (formHighlight) Color(0x200EA5E9) else Color(0x100EA5E9)
                val dashEff = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                pageFormFields.forEach { field ->
                    val fl = (min(field.left, field.right) * w).coerceIn(0f, w)
                    val ft = (min(field.top, field.bottom) * h).coerceIn(0f, h)
                    val fr = (max(field.left, field.right) * w).coerceIn(fl, w)
                    val fb = (max(field.top, field.bottom) * h).coerceIn(ft, h)
                    val fw = (fr - fl).coerceAtLeast(8f)
                    val fh = (fb - ft).coerceAtLeast(8f)
                    drawRoundRect(
                        color = fillTint,
                        topLeft = Offset(fl, ft),
                        size = Size(fw, fh),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(fl, ft),
                        size = Size(fw, fh),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = if (formHighlight) 2.2f else 1.4f, pathEffect = dashEff)
                    )
                }
            }

            // Search match highlight overlays on current page
            pageSearchHits.forEach { hit ->
                val isActiveHit = hit.occurrenceInDoc == activeSearchHitIndex
                val fillCol = if (isActiveHit) Color(0x88F97316) else Color(0x55FACC15)
                hit.rects.forEach { r ->
                    val rectTopLeft = Offset(r.left * w, r.top * h)
                    val rectSize = Size(
                        ((r.right - r.left) * w).coerceAtLeast(8f),
                        ((r.bottom - r.top) * h).coerceAtLeast(8f)
                    )
                    drawRoundRect(
                        color = fillCol,
                        topLeft = rectTopLeft,
                        size = rectSize,
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    if (isActiveHit) {
                        drawRoundRect(
                            color = Color(0xFFEA580C),
                            topLeft = rectTopLeft,
                            size = rectSize,
                            cornerRadius = CornerRadius(4f, 4f),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
            }
        }

        // 3B. Lightweight Live Ink, Selection Handles, Shapes & Overlay Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val liveStrokeFrameTick = activeStrokeTick
            val w = size.width
            val h = size.height

            // Combined selection box + corner resize handles + top rotation handle
            // Never draw 8-dot bounding box or rotation stem for bare pin icons (Sticky Notes / Links / Voice Notes)
            val onlyPinsSelected = selectedPageAnns.isNotEmpty() && selectedPageAnns.all {
                it.type == AnnotationType.STICKY_NOTE ||
                    it.type == AnnotationType.INTERNAL_LINK ||
                    it.type == AnnotationType.VOICE_NOTE
            }
            val invZoom = 1f / zoomScale.coerceAtLeast(1f)
            if (selectedPageAnns.isNotEmpty() && combinedSelectionBounds != null) {
                if (onlyPinsSelected) {
                    val badgeDiameterPx = with(this) { 36.dp.toPx() }
                    val ringSide = badgeDiameterPx + with(this) { 10.dp.toPx() }
                    val halfRing = ringSide * 0.5f
                    val ringStroke = (2.4f * invZoom).coerceAtLeast(1.2f)
                    selectedPageAnns.forEach { pin ->
                        val cxPin = pin.left * w
                        val cyPin = pin.top * h
                        drawRoundRect(
                            color = Color(0xFF2563EB),
                            topLeft = Offset(cxPin - halfRing, cyPin - halfRing),
                            size = Size(ringSide, ringSide),
                            cornerRadius = CornerRadius(halfRing, halfRing),
                            style = Stroke(width = ringStroke)
                        )
                    }
                } else {
                    val dp1 = with(this) { 1.dp.toPx() }
                    if (selectedPageAnns.size > 1) {
                        selectedPageAnns.forEach { sub ->
                            val sb = annotationBounds(sub)
                            val pad = 1.8f * dp1 * invZoom
                            val subCx = ((sb.left + sb.right) / 2f) * w
                            val subCy = ((sb.top + sb.bottom) / 2f) * h
                            val subRot = if (sub.points.isEmpty() || sub.type == AnnotationType.SIGNATURE) sub.rotationDeg else 0f
                            rotate(subRot, pivot = Offset(subCx, subCy)) {
                                drawRect(
                                    color = Color(0x662563EB),
                                    topLeft = Offset(sb.left * w - pad, sb.top * h - pad),
                                    size = Size(((sb.right - sb.left) * w + pad * 2f).coerceAtLeast(6f * dp1 * invZoom), ((sb.bottom - sb.top) * h + pad * 2f).coerceAtLeast(6f * dp1 * invZoom)),
                                    style = Stroke(width = 0.9f * dp1 * invZoom, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * dp1 * invZoom, 2.5f * dp1 * invZoom)))
                                )
                            }
                        }
                    }
                    val singleAnn = selectedPageAnns.singleOrNull()
                    val b = if (singleAnn != null) annotationBounds(singleAnn) else combinedSelectionBounds
                    val boxRot = if (singleAnn != null && (singleAnn.points.isEmpty() || singleAnn.type == AnnotationType.SIGNATURE)) {
                        singleAnn.rotationDeg
                    } else 0f
                    val boxPad = 4.5f * dp1 * invZoom
                    val sl = b.left * w - boxPad
                    val st = b.top * h - boxPad
                    val sr = b.right * w + boxPad
                    val sb = b.bottom * h + boxPad
                    val boxW = (sr - sl).coerceAtLeast(12f * dp1 * invZoom)
                    val boxH = (sb - st).coerceAtLeast(12f * dp1 * invZoom)
                    val cx = (sl + sr) / 2f
                    val cy = st + boxH / 2f
                    val isSnappedAxis = isRotatingSelection && snappedRotateAxis != null
                    val boxAccentColor = if (isSnappedAxis) Color(0xFF059669) else Color(0xFF2563EB)
                    val boxStrokePx = 1.35f * dp1 * invZoom
                    val handleStrokePx = 1.25f * dp1 * invZoom
                    val rotStemPx = 18f * dp1 * invZoom

                    if (isRotatingSelection) {
                        val snappedAxis = snappedRotateAxis
                        if (snappedAxis != null) {
                            val isVerticalAxis = (snappedAxis == 0f || snappedAxis == 180f)
                            val primaryDash = PathEffect.dashPathEffect(floatArrayOf(5f * dp1 * invZoom, 3.5f * dp1 * invZoom))
                            val secondaryDash = PathEffect.dashPathEffect(floatArrayOf(4f * dp1 * invZoom, 4f * dp1 * invZoom))
                            val arrowLen = 6f * dp1 * invZoom
                            val arrowHalfW = 3f * dp1 * invZoom
                            val guideColor = Color(0xFF059669)
                            val crossColor = Color(0x5510B981)

                            if (isVerticalAxis) {
                                // Subtle perpendicular horizontal cross-axis
                                drawLine(
                                    color = crossColor,
                                    start = Offset(0f, cy),
                                    end = Offset(w, cy),
                                    strokeWidth = 0.8f * dp1 * invZoom,
                                    pathEffect = secondaryDash
                                )
                                // Prominent vertical dotted axis guide line with directional arrowheads
                                drawLine(
                                    color = guideColor,
                                    start = Offset(cx, 0f),
                                    end = Offset(cx, h),
                                    strokeWidth = 1.35f * dp1 * invZoom,
                                    pathEffect = primaryDash
                                )
                                drawAxisChevronArrow(cx, 6f * dp1 * invZoom, 0f, -1f, arrowLen, arrowHalfW, guideColor, 1.35f * dp1 * invZoom)
                                drawAxisChevronArrow(cx, h - 6f * dp1 * invZoom, 0f, 1f, arrowLen, arrowHalfW, guideColor, 1.35f * dp1 * invZoom)
                            } else {
                                // Subtle perpendicular vertical cross-axis
                                drawLine(
                                    color = crossColor,
                                    start = Offset(cx, 0f),
                                    end = Offset(cx, h),
                                    strokeWidth = 0.8f * dp1 * invZoom,
                                    pathEffect = secondaryDash
                                )
                                // Prominent horizontal dotted axis guide line with directional arrowheads
                                drawLine(
                                    color = guideColor,
                                    start = Offset(0f, cy),
                                    end = Offset(w, cy),
                                    strokeWidth = 1.35f * dp1 * invZoom,
                                    pathEffect = primaryDash
                                )
                                drawAxisChevronArrow(6f * dp1 * invZoom, cy, -1f, 0f, arrowLen, arrowHalfW, guideColor, 1.35f * dp1 * invZoom)
                                drawAxisChevronArrow(w - 6f * dp1 * invZoom, cy, 1f, 0f, arrowLen, arrowHalfW, guideColor, 1.35f * dp1 * invZoom)
                            }
                        } else {
                            // Subtle quadrant crosshair guide while rotating freely
                            val subtleDash = PathEffect.dashPathEffect(floatArrayOf(4f * dp1 * invZoom, 4f * dp1 * invZoom))
                            drawLine(Color(0x382563EB), Offset(cx, 0f), Offset(cx, h), strokeWidth = 0.8f * dp1 * invZoom, pathEffect = subtleDash)
                            drawLine(Color(0x382563EB), Offset(0f, cy), Offset(w, cy), strokeWidth = 0.8f * dp1 * invZoom, pathEffect = subtleDash)
                        }
                        drawCircle(color = boxAccentColor, radius = 2.0f * dp1 * invZoom, center = Offset(cx, cy))
                    }

                    rotate(boxRot, pivot = Offset(cx, cy)) {
                        drawRect(
                            color = Color(0xFF2563EB),
                            topLeft = Offset(sl, st),
                            size = Size(boxW, boxH),
                            style = Stroke(width = boxStrokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * dp1 * invZoom, 3.2f * dp1 * invZoom)))
                        )

                        // Top rotation stem & handle
                        val rotY = st - rotStemPx
                        val rotHandleRadius = (if (isSnappedAxis) 3.8f else 3.2f) * dp1 * invZoom
                        drawLine(boxAccentColor, Offset(cx, st), Offset(cx, rotY), strokeWidth = boxStrokePx)
                        drawCircle(Color.White, radius = rotHandleRadius, center = Offset(cx, rotY))
                        drawCircle(boxAccentColor, radius = rotHandleRadius, center = Offset(cx, rotY), style = Stroke(width = handleStrokePx))

                        // 4 corner (aspect-ratio proportional) + 4 edge midpoint (stretch/squash) resize handles
                        val cornerR = 3.0f * dp1 * invZoom
                        val edgeR = 2.4f * dp1 * invZoom
                        listOf(
                            Offset(sl, st) to cornerR,
                            Offset(sl + boxW, st) to cornerR,
                            Offset(sl, st + boxH) to cornerR,
                            Offset(sl + boxW, st + boxH) to cornerR,
                            Offset(cx, st) to edgeR,
                            Offset(cx, st + boxH) to edgeR,
                            Offset(sl, cy) to edgeR,
                            Offset(sl + boxW, cy) to edgeR
                        ).forEach { (pt, rPx) ->
                            drawCircle(Color.White, radius = rPx, center = pt)
                            drawCircle(Color(0xFF2563EB), radius = rPx, center = pt, style = Stroke(width = handleStrokePx))
                        }
                    }

                    if (selectDragMode == SelectDragMode.MOVE && (snapCenterX || snapCenterY)) {
                        val centerDash = PathEffect.dashPathEffect(floatArrayOf(5f * dp1 * invZoom, 3.5f * dp1 * invZoom))
                        val centerGuideColor = Color(0xFF06B6D4)
                        if (snapCenterX) {
                            drawLine(
                                color = centerGuideColor,
                                start = Offset(w * 0.5f, 0f),
                                end = Offset(w * 0.5f, h),
                                strokeWidth = 1.25f * dp1 * invZoom,
                                pathEffect = centerDash
                            )
                        }
                        if (snapCenterY) {
                            drawLine(
                                color = centerGuideColor,
                                start = Offset(0f, h * 0.5f),
                                end = Offset(w, h * 0.5f),
                                strokeWidth = 1.25f * dp1 * invZoom,
                                pathEffect = centerDash
                            )
                        }
                    }

                    if (isRotatingSelection) {
                        val displayDeg = normalizeAngle360(activeRotateDeg)
                        val degRad = Math.toRadians(displayDeg.toDouble())
                        val stemDist = (boxH / 2f) + rotStemPx
                        val handleWorldX = cx + stemDist * sin(degRad).toFloat()
                        val handleWorldY = cy - stemDist * cos(degRad).toFloat()
                        val ccwDeg = normalizeAngle360(-displayDeg)
                        val roundedDeg = (ccwDeg.roundToInt() % 360).let { if (it < 0) it + 360 else it }
                        val angleText = "$roundedDeg°"
                        val measuredAngle = textMeasurer.measure(
                            text = angleText,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = with(this) { ((11f * invZoom).coerceAtLeast(1.2f)).dp.toSp() },
                                fontWeight = FontWeight.Bold
                            )
                        )
                        val hPad = 6f * dp1 * invZoom
                        val vPad = 3f * dp1 * invZoom
                        val pillW = measuredAngle.size.width.toFloat() + hPad * 2f
                        val pillH = measuredAngle.size.height.toFloat() + vPad * 2f
                        val margin = 6f * dp1 * invZoom
                        val preferAboveY = handleWorldY - pillH - 10f * dp1 * invZoom
                        val rawTop = if (preferAboveY >= margin) preferAboveY else handleWorldY + 10f * dp1 * invZoom
                        val pillLeft = (handleWorldX - pillW / 2f).coerceIn(margin, (w - pillW - margin).coerceAtLeast(margin))
                        val pillTop = rawTop.coerceIn(margin, (h - pillH - margin).coerceAtLeast(margin))
                        val pillBg = if (snappedRotateAxis != null) Color(0xFF059669) else Color(0xE60F172A)

                        drawRoundRect(
                            color = pillBg,
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.9f),
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                            style = Stroke(width = 1.0f * dp1 * invZoom)
                        )
                        drawText(
                            textLayoutResult = measuredAngle,
                            topLeft = Offset(pillLeft + hPad, pillTop + vPad)
                        )
                    }
                }
            }

            // Live drawing preview (Pen, Highlighter, or Auto-Shape freehand stroke)
            if (mutableActivePoints.isNotEmpty() && (mutableActivePoints.size >= 2 || activeTool == EditorTool.PEN || activeTool == EditorTool.HIGHLIGHTER)) {
                val previewPts = ArrayList<StrokePoint>(mutableActivePoints)
                val previewAnn = PageAnnotation(
                    id = "preview",
                    pageIndex = pageIndex,
                    type = if (activeTool == EditorTool.HIGHLIGHTER) AnnotationType.HIGHLIGHTER else AnnotationType.INK_STROKE,
                    colorArgb = activeColor,
                    strokeWidth = strokeWidth,
                    opacity = opacity,
                    penStyle = if (activeTool == EditorTool.SHAPE) PenStyle.BALLPOINT else penStyle,
                    highlighterMode = highlighterMode,
                    highlighterWaveAmplitude = hlWaveAmplitude,
                    isSmooth = if (activeTool == EditorTool.PEN) settings.handwritingSmoothing else true,
                    points = previewPts
                )
                drawSingleAnnotation(previewAnn, textMeasurer = textMeasurer, nightMode = nightMode, zoomScale = zoomScale)
            }

            // Live text-snap highlighter preview (single-layer)
            if (textHighlightPreviewLines.isNotEmpty()) {
                val hlPx = (strokeWidth * (w / 420f)).coerceAtLeast(14f)
                val layerPaint = Paint().apply {
                    alpha = opacity.coerceIn(0.10f, 0.95f)
                    blendMode = if (nightMode) BlendMode.SrcOver else BlendMode.Multiply
                }
                drawContext.canvas.saveLayer(Rect(0f, 0f, w, h), layerPaint)
                textHighlightPreviewLines.forEach { (p1, p2) ->
                    drawLine(
                        color = Color(activeColor),
                        start = Offset(p1.x * w, p1.y * h),
                        end = Offset(p2.x * w, p2.y * h),
                        strokeWidth = hlPx,
                        cap = StrokeCap.Round
                    )
                }
                drawContext.canvas.restore()
            }

            // Live shape preview + linear snap guide HUD
            if (shapeStart != null && shapeEnd != null) {
                val s = shapeStart!!
                val e = shapeEnd!!
                val isLinear = shapeKind == ShapeKind.LINE ||
                    shapeKind == ShapeKind.ARROW ||
                    shapeKind == ShapeKind.DOUBLE_ARROW ||
                    shapeKind == ShapeKind.CURVED_LINE
                val pLeft = if (isLinear) s.x else min(s.x, e.x)
                val pTop = if (isLinear) s.y else min(s.y, e.y)
                val pRight = if (isLinear) e.x else max(s.x, e.x)
                val pBottom = if (isLinear) e.y else max(s.y, e.y)
                val previewShape = PageAnnotation(
                    id = "shape_preview",
                    pageIndex = pageIndex,
                    type = AnnotationType.SHAPE,
                    colorArgb = activeColor,
                    fillColorArgb = fillColor,
                    fillOpacity = shapeFillOpacity,
                    strokeWidth = strokeWidth,
                    opacity = opacity,
                    left = pLeft,
                    top = pTop,
                    right = pRight,
                    bottom = pBottom,
                    shapeKind = shapeKind,
                    dashStyle = dashStyle,
                    showCenterPoint = shapeShowCenterPoint && ShapeGeometryRules.supportsCenterPoint(shapeKind),
                    showIncircle = shapeShowIncircle && ShapeGeometryRules.supportsIncircle(shapeKind, abs(pRight - pLeft), abs(pBottom - pTop), pageAspect),
                    showCircumcircle = shapeShowCircumcircle && ShapeGeometryRules.supportsCircumcircle(shapeKind)
                )
                drawSingleAnnotation(previewShape, textMeasurer = textMeasurer, nightMode = nightMode)

                if (isLinear && hypot((e.x - s.x) * w, (e.y - s.y) * h) > 12f) {
                    val sxPx = s.x * w
                    val syPx = s.y * h
                    val exPx = e.x * w
                    val eyPx = e.y * h
                    val degRaw = ((Math.toDegrees(atan2((eyPx - syPx).toDouble(), (exPx - sxPx).toDouble())).toFloat() % 360f) + 360f) % 360f
                    val snapTargets = floatArrayOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f, 360f)
                    val snappedTarget = snapTargets.firstOrNull { abs(degRaw - it) <= 0.6f }
                    val displayDeg = ((snappedTarget ?: degRaw) % 360f).roundToInt()
                    if (snappedTarget != null) {
                        val extRad = Math.toRadians(snappedTarget.toDouble())
                        val extLen = hypot(exPx - sxPx, eyPx - syPx) + 36f * invZoom
                        drawLine(
                            color = Color(0xCC22C55E),
                            start = Offset(sxPx, syPx),
                            end = Offset(sxPx + (cos(extRad) * extLen).toFloat(), syPx + (sin(extRad) * extLen).toFloat()),
                            strokeWidth = 1.6f * invZoom,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * invZoom, 6f * invZoom))
                        )
                    }
                    val angleText = if (snappedTarget != null) "${displayDeg}° SNAP" else "${displayDeg}°"
                    val measuredHud = textMeasurer.measure(
                        text = angleText,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = (11f * invZoom).sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    val hPad = 8f * invZoom
                    val vPad = 4f * invZoom
                    val pillW = measuredHud.size.width + hPad * 2f
                    val pillH = measuredHud.size.height + vPad * 2f
                    val pillLeft = (exPx + 14f * invZoom).coerceIn(4f, (w - pillW - 4f).coerceAtLeast(4f))
                    val pillTop = (eyPx - pillH - 12f * invZoom).coerceIn(4f, (h - pillH - 4f).coerceAtLeast(4f))
                    drawRoundRect(
                        color = if (snappedTarget != null) Color(0xE614532D) else Color(0xDC0F172A),
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
                    )
                    drawRoundRect(
                        color = if (snappedTarget != null) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                        style = Stroke(width = 1.4f * invZoom)
                    )
                    drawText(measuredHud, topLeft = Offset(pillLeft + hPad, pillTop + vPad))
                }
            }

            // Live Eraser pointer ring under stylus / finger (matches exact zoom-invariant radius)
            eraserCursorNorm?.let { ep ->
                val dp1 = with(this) { 1.dp.toPx() }
                val radiusNorm = ((eraserSize / 420f) / zoomScale.coerceAtLeast(1f)).coerceIn(0.004f, 0.14f)
                val rPx = (radiusNorm * w).coerceAtLeast(3f * invZoom)
                val center = Offset(ep.x * w, ep.y * h)
                drawCircle(color = Color(0x28EF4444), radius = rPx, center = center)
                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = rPx, center = center, style = Stroke(width = 2.0f * dp1 * invZoom))
                drawCircle(color = Color(0xFFEF4444), radius = rPx, center = center, style = Stroke(width = 1.1f * dp1 * invZoom))
                drawCircle(color = Color(0xFFEF4444), radius = 1.6f * dp1 * invZoom, center = center)
            }

            // Stylus / Pen hover preview ring (shown before pen touches paper)
            if (hoverCursorNorm != null && !isLiveStrokeActive && eraserCursorNorm == null) {
                val hp = hoverCursorNorm!!
                val dp1 = with(this) { 1.dp.toPx() }
                val center = Offset(hp.x * w, hp.y * h)
                val isEraserHover = hoverIsEraser ||
                    activeTool == EditorTool.ERASER ||
                    activeTool == EditorTool.ERASER_STROKE ||
                    activeTool == EditorTool.ERASER_PIXEL
                if (isEraserHover) {
                    val radiusNorm = ((eraserSize / 420f) / zoomScale.coerceAtLeast(1f)).coerceIn(0.004f, 0.14f)
                    val rPx = (radiusNorm * w).coerceAtLeast(3f * invZoom)
                    drawCircle(color = Color(0x18EF4444), radius = rPx, center = center)
                    drawCircle(color = Color(0xCCEF4444), radius = rPx, center = center, style = Stroke(width = 1.1f * dp1 * invZoom))
                } else if (activeTool == EditorTool.PEN || activeTool == EditorTool.HIGHLIGHTER) {
                    val hoverColor = Color(resolveNightInkColorArgb(activeColor, nightMode))
                    val rawNibR = ((strokeWidth * (w / 420f)) * 0.5f).coerceAtLeast(2.2f * dp1 * invZoom)
                    val ringR = rawNibR.coerceIn(2.5f * dp1 * invZoom, 22f * dp1 * invZoom)
                    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = ringR + 0.8f * dp1 * invZoom, center = center, style = Stroke(width = 1.6f * dp1 * invZoom))
                    drawCircle(color = hoverColor.copy(alpha = 0.90f), radius = ringR, center = center, style = Stroke(width = 1.1f * dp1 * invZoom))
                    drawCircle(color = hoverColor.copy(alpha = 0.65f), radius = (1.6f * dp1 * invZoom).coerceAtMost(ringR * 0.55f), center = center)
                }
            }

            // Lasso selection polygon
            if (lassoPoints.size >= 2) {
                val dp1 = with(this) { 1.dp.toPx() }
                val p = Path().apply {
                    moveTo(lassoPoints.first().x * w, lassoPoints.first().y * h)
                    for (i in 1 until lassoPoints.size) {
                        lineTo(lassoPoints[i].x * w, lassoPoints[i].y * h)
                    }
                }
                drawPath(
                    p,
                    color = Color(0xFF2563EB),
                    style = Stroke(width = 1.6f * dp1 * invZoom, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * dp1 * invZoom, 4f * dp1 * invZoom)))
                )
            }

            // Stroke selection trail
            if (strokeSelectPoints.size >= 2) {
                val dp1 = with(this) { 1.dp.toPx() }
                val sp = Path().apply {
                    moveTo(strokeSelectPoints.first().x * w, strokeSelectPoints.first().y * h)
                    for (i in 1 until strokeSelectPoints.size) {
                        lineTo(strokeSelectPoints[i].x * w, strokeSelectPoints[i].y * h)
                    }
                }
                drawPath(
                    sp,
                    color = Color(0x380EA5E9),
                    style = Stroke(width = 6f * dp1 * invZoom, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    sp,
                    color = Color(0xFF0284C7),
                    style = Stroke(
                        width = 1.8f * dp1 * invZoom,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * dp1 * invZoom, 4f * dp1 * invZoom))
                    )
                )
                val firstPt = strokeSelectPoints.first()
                val lastPt = strokeSelectPoints.last()
                drawCircle(color = Color(0xFF0284C7), radius = 2.6f * dp1 * invZoom, center = Offset(firstPt.x * w, firstPt.y * h))
                drawCircle(color = Color(0xFF0284C7), radius = 2.6f * dp1 * invZoom, center = Offset(lastPt.x * w, lastPt.y * h))
            }

            // Rectangular selection box
            if (rectSelectStart != null && rectSelectEnd != null) {
                val dp1 = with(this) { 1.dp.toPx() }
                val l = min(rectSelectStart!!.x, rectSelectEnd!!.x) * w
                val t = min(rectSelectStart!!.y, rectSelectEnd!!.y) * h
                val r = max(rectSelectStart!!.x, rectSelectEnd!!.x) * w
                val b = max(rectSelectStart!!.y, rectSelectEnd!!.y) * h
                drawRect(color = Color(0x222563EB), topLeft = Offset(l, t), size = Size(r - l, b - t))
                drawRect(
                    color = Color(0xFF2563EB),
                    topLeft = Offset(l, t),
                    size = Size(r - l, b - t),
                    style = Stroke(width = 1.4f * dp1 * invZoom, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * dp1 * invZoom, 3.2f * dp1 * invZoom)))
                )
            }

            // Independent smooth Bezier Laser Pointer strokes & optional blinking tip (§10.3)
            if (laserStrokes.isNotEmpty()) {
                val baseLaser = Color(laserColorArgb)
                val fadeMs = (laserFadeSec * 1000f).coerceIn(500f, 4500f)
                val latestTime = laserStrokes.maxOfOrNull { st -> st.points.lastOrNull()?.timeMs ?: 0L } ?: 0L
                val now = max(laserFrameNowMs, latestTime)
                val blinkPulse = if (curLaserBlink) (0.42f + 0.58f * abs(sin((now % 1000L) * 0.016f))) else 1f
                if (!laserPointOnly) {
                    laserStrokes.forEach { stroke ->
                        val pts = stroke.points
                        if (pts.size >= 2) {
                            val newestAge = (now - pts.last().timeMs).toFloat().coerceAtLeast(0f)
                            val strokeLife = (1f - newestAge / fadeMs).coerceIn(0f, 1f)
                            val strokeBlink = if (curLaserBlink && strokeLife < 0.72f) blinkPulse else 1f
                            val alpha = (strokeLife * strokeBlink).coerceIn(0f, 1f)
                            if (alpha > 0.02f) {
                                val smoothPath = Path().apply {
                                    moveTo(pts[0].pos.x * w, pts[0].pos.y * h)
                                    var i = 1
                                    while (i < pts.size) {
                                        val prev = pts[i - 1].pos
                                        val curr = pts[i].pos
                                        if (hypot(curr.x - prev.x, curr.y - prev.y) > 0.12f) {
                                            moveTo(curr.x * w, curr.y * h)
                                        } else {
                                            val p0 = pts[(i - 2).coerceAtLeast(0)].pos
                                            val p1 = prev
                                            val p2 = curr
                                            val p3 = pts[(i + 1).coerceAtMost(pts.lastIndex)].pos
                                            val c1x = (p1.x + (p2.x - p0.x) / 6f) * w
                                            val c1y = (p1.y + (p2.y - p0.y) / 6f) * h
                                            val c2x = (p2.x - (p3.x - p1.x) / 6f) * w
                                            val c2y = (p2.y - (p3.y - p1.y) / 6f) * h
                                            cubicTo(c1x, c1y, c2x, c2y, p2.x * w, p2.y * h)
                                        }
                                        i++
                                    }
                                }
                                drawPath(
                                    path = smoothPath,
                                    color = baseLaser.copy(alpha = alpha * 0.45f),
                                    style = Stroke(width = laserWidth * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = smoothPath,
                                    color = Color.White.copy(alpha = alpha * 0.94f),
                                    style = Stroke(width = (laserWidth * 0.72f).coerceAtLeast(2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
                val tip = laserStrokes.lastOrNull()?.points?.lastOrNull()
                if (tip != null) {
                    val tipAge = (now - tip.timeMs).toFloat().coerceAtLeast(0f)
                    val tipLife = (1f - tipAge / fadeMs).coerceIn(0f, 1f)
                    val tipAlpha = (tipLife * blinkPulse).coerceIn(0f, 1f)
                    if (tipAlpha > 0.02f) {
                        val tc = Offset(tip.pos.x * w, tip.pos.y * h)
                        val tipR = (laserWidth * 1.4f).coerceIn(6f, 22f)
                        drawCircle(baseLaser.copy(alpha = tipAlpha * 0.35f), radius = tipR * 1.7f, center = tc)
                        drawCircle(baseLaser.copy(alpha = tipAlpha), radius = tipR, center = tc)
                        drawCircle(Color.White.copy(alpha = tipAlpha), radius = tipR * 0.48f, center = tc)
                    }
                }
            }

            // Ruler Overlay (Magnetic Snap-to-Edge + cm/deg calibration)
            if (showRuler) {
                val rx = rulerXNorm * w
                val ry = rulerYNorm * h
                val rulerLen = max(w, h) * 1.15f
                val halfLen = rulerLen * 0.5f
                val pxPerCm = (w / 21.0f).coerceAtLeast(18f)
                val snappingActive = activeRulerSnapCm != null
                rotate(rulerAngleDeg, pivot = Offset(rx, ry)) {
                    drawRoundRect(
                        color = Color(0xCC0F172A),
                        topLeft = Offset(rx - halfLen, ry - 26f),
                        size = Size(rulerLen, 54f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    val topEdgeColor = if (snappingActive) Color(0xFF38BDF8) else Color(0xFFFBBF24)
                    drawLine(topEdgeColor, Offset(rx - halfLen, ry - 26f), Offset(rx + halfLen, ry - 26f), strokeWidth = if (snappingActive) 4.2f else 3f)
                    drawLine(Color(0x99FBBF24), Offset(rx - halfLen, ry + 28f), Offset(rx + halfLen, ry + 28f), strokeWidth = 2f)

                    val totalCm = (rulerLen / pxPerCm).toInt().coerceAtMost(30)
                    val startX = rx - halfLen + 20f
                    for (sub in 0..(totalCm * 2)) {
                        val tx = startX + sub * (pxPerCm * 0.5f)
                        if (tx > rx + halfLen - 16f) break
                        val isCm = sub % 2 == 0
                        val tickH = if (isCm) 16f else 9f
                        drawLine(Color.White.copy(alpha = if (isCm) 0.92f else 0.6f), Offset(tx, ry - 26f), Offset(tx, ry - 26f + tickH), strokeWidth = if (isCm) 1.6f else 1.1f)
                        if (isCm) {
                            val cmVal = sub / 2
                            val cmLbl = textMeasurer.measure(
                                text = cmVal.toString(),
                                style = TextStyle(color = Color(0xFFE2E8F0), fontSize = (9f * invZoom).sp, fontWeight = FontWeight.Medium)
                            )
                            drawText(cmLbl, topLeft = Offset(tx - cmLbl.size.width / 2f, ry - 8f))
                        }
                    }
                }
                val snapStart = activeRulerSnapStartNorm
                val snapEnd = activeRulerSnapEndNorm
                val snapCm = activeRulerSnapCm
                if (snapStart != null && snapEnd != null && snapCm != null) {
                    val p1 = Offset(snapStart.x * w, snapStart.y * h)
                    val p2 = Offset(snapEnd.x * w, snapEnd.y * h)
                    drawLine(Color(0xFF38BDF8), p1, p2, strokeWidth = 4.5f * invZoom, cap = StrokeCap.Round)
                    drawCircle(Color(0xFF38BDF8), radius = 5f * invZoom, center = p1)
                    drawCircle(Color(0xFF38BDF8), radius = 5f * invZoom, center = p2)
                    val label = "${"%.1f".format(Locale.US, snapCm)} cm • ${rulerAngleDeg.roundToInt()}°"
                    val measured = textMeasurer.measure(
                        text = label,
                        style = TextStyle(color = Color.White, fontSize = (11.5f * invZoom).sp, fontWeight = FontWeight.Bold)
                    )
                    val hp = 8f * invZoom
                    val vp = 4f * invZoom
                    val pw = measured.size.width + hp * 2f
                    val ph = measured.size.height + vp * 2f
                    val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
                    val lx = (mid.x - pw * 0.5f).coerceIn(6f, (w - pw - 6f).coerceAtLeast(6f))
                    val ly = (mid.y - ph - 18f * invZoom).coerceIn(6f, (h - ph - 6f).coerceAtLeast(6f))
                    drawRoundRect(Color(0xEE0F172A), Offset(lx, ly), Size(pw, ph), CornerRadius(ph / 2f, ph / 2f))
                    drawRoundRect(Color(0xFF38BDF8), Offset(lx, ly), Size(pw, ph), CornerRadius(ph / 2f, ph / 2f), style = Stroke(1.4f * invZoom))
                    drawText(measured, topLeft = Offset(lx + hp, ly + vp))
                }
            }

            // Protractor Overlay (Magnetic Snap-to-Arc & Snap-to-Ray + Live Degree Readout)
            if (showProtractor) {
                val cx = protractorCenterNorm.x * w
                val cy = protractorCenterNorm.y * h
                val radius = min(w, h) * 0.28f
                rotate(protractorAngleDeg, pivot = Offset(cx, cy)) {
                    drawArc(
                        color = Color(0x440D9488),
                        startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(cx - radius, cy - radius), size = Size(radius * 2, radius * 2)
                    )
                    drawArc(
                        color = if (activeProtractorSnapArc) Color(0xFF38BDF8) else Color(0xFF0D9488),
                        startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(cx - radius, cy - radius), size = Size(radius * 2, radius * 2),
                        style = Stroke(width = if (activeProtractorSnapArc) 3.5f else 2.5f)
                    )
                    for (deg in 0..180 step 5) {
                        val isMajor = deg % 30 == 0
                        val isMid = deg % 15 == 0
                        val rad = Math.toRadians((180 + deg).toDouble())
                        val innerFrac = when {
                            isMajor -> 0.80f
                            isMid -> 0.86f
                            else -> 0.92f
                        }
                        val x1 = cx + (radius * innerFrac * cos(rad)).toFloat()
                        val y1 = cy + (radius * innerFrac * sin(rad)).toFloat()
                        val x2 = cx + (radius * cos(rad)).toFloat()
                        val y2 = cy + (radius * sin(rad)).toFloat()
                        drawLine(
                            Color(0xFF064E47),
                            Offset(x1, y1),
                            Offset(x2, y2),
                            strokeWidth = if (isMajor) 2.2f else if (isMid) 1.6f else 1.0f
                        )
                        if (isMajor) {
                            val lblR = radius * 0.68f
                            val lx = cx + (lblR * cos(rad)).toFloat()
                            val ly = cy + (lblR * sin(rad)).toFloat()
                            val degTxt = textMeasurer.measure(
                                text = "$deg°",
                                style = TextStyle(color = Color(0xFF064E47), fontSize = (9f * invZoom).sp, fontWeight = FontWeight.Bold)
                            )
                            drawText(degTxt, topLeft = Offset(lx - degTxt.size.width / 2f, ly - degTxt.size.height / 2f))
                        }
                    }
                    drawCircle(Color(0xFF0D9488), radius = 4f * invZoom, center = Offset(cx, cy))
                }
                val snapDeg = activeProtractorSnapDeg
                if (snapDeg != null) {
                    val rad = Math.toRadians((180f + protractorAngleDeg + snapDeg).toDouble())
                    drawLine(
                        color = Color(0xFF38BDF8),
                        start = Offset(cx, cy),
                        end = Offset(cx + (radius * 1.1f * cos(rad)).toFloat(), cy + (radius * 1.1f * sin(rad)).toFloat()),
                        strokeWidth = 2.6f * invZoom,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * invZoom, 4f * invZoom))
                    )
                    val tag = "${snapDeg}° ${if (activeProtractorSnapArc) "ARC" else "RAY"}"
                    val measured = textMeasurer.measure(
                        text = tag,
                        style = TextStyle(color = Color.White, fontSize = (11.5f * invZoom).sp, fontWeight = FontWeight.Bold)
                    )
                    val hp = 8f * invZoom
                    val vp = 4f * invZoom
                    val pw = measured.size.width + hp * 2f
                    val ph = measured.size.height + vp * 2f
                    val px = (cx - pw * 0.5f).coerceIn(6f, (w - pw - 6f).coerceAtLeast(6f))
                    val py = (cy + 14f * invZoom).coerceIn(6f, (h - ph - 6f).coerceAtLeast(6f))
                    drawRoundRect(Color(0xEE0F172A), Offset(px, py), Size(pw, ph), CornerRadius(ph / 2f, ph / 2f))
                    drawRoundRect(Color(0xFF38BDF8), Offset(px, py), Size(pw, ph), CornerRadius(ph / 2f, ph / 2f), style = Stroke(1.4f * invZoom))
                    drawText(measured, topLeft = Offset(px + hp, py + vp))
                }
            }

            // Secret Touch Alignment Debug Dots
            if (settings.touchDebugOverlay && debugTouchDots.isNotEmpty()) {
                val totalDots = debugTouchDots.size
                debugTouchDots.forEachIndexed { idx, pt ->
                    val alpha = ((idx + 1).toFloat() / totalDots.toFloat()).coerceIn(0.25f, 1f)
                    drawCircle(
                        color = Color(0xFFEF4444).copy(alpha = alpha),
                        radius = 7f,
                        center = Offset(pt.x * w, pt.y * h)
                    )
                }
            }
        }

        // 4. Interactive Sticky Note, Internal Link & Voice Note Badges (centered on pin coordinate)
        val allowBadgeClick = readOnly || activeTool == EditorTool.PAN_READ || (presentationMode && !presentationEditingEnabled)
        val badgeHalfPx = with(LocalDensity.current) { 18.dp.roundToPx() }
        annotations.filter {
            it.pageIndex == pageIndex && (
                it.type == AnnotationType.STICKY_NOTE ||
                    it.type == AnnotationType.INTERNAL_LINK ||
                    it.type == AnnotationType.VOICE_NOTE
                )
        }.forEach { ann ->
            val xPx = (ann.left * widthPx).roundToInt()
            val yPx = (ann.top * heightPx).roundToInt()
            val badgeModifier = Modifier
                .offset { IntOffset(xPx - badgeHalfPx, yPx - badgeHalfPx) }
                .size(36.dp)
                .let { m ->
                    if (allowBadgeClick) {
                        m.clickable {
                            when (ann.type) {
                                AnnotationType.STICKY_NOTE -> onTapPlaceStickyNote(ann.left, ann.top, ann)
                                AnnotationType.INTERNAL_LINK -> onTapInternalLink(ann.left, ann.top, ann)
                                AnnotationType.VOICE_NOTE -> onTapVoiceNote(ann.left, ann.top, ann)
                                else -> Unit
                            }
                        }
                    } else m
                }
            Surface(
                modifier = badgeModifier,
                shape = CircleShape,
                color = Color(ann.colorArgb).copy(alpha = ann.opacity.coerceIn(0f, 1f)),
                shadowElevation = if (ann.opacity < 0.1f) 0.dp else 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (ann.type) {
                            AnnotationType.STICKY_NOTE -> AppIcons.Comment
                            AnnotationType.INTERNAL_LINK -> AppIcons.Link
                            else -> AppIcons.Mic
                        },
                        contentDescription = ann.text,
                        tint = Color.White.copy(alpha = ann.opacity.coerceIn(0f, 1f)),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 4b. Interactive Form Field Tap Targets in PAN_READ / FORM_FILL mode (Update 7)
        if (!presentationMode && !readOnly && pageFormFields.isNotEmpty() && (activeTool == EditorTool.PAN_READ || activeTool == EditorTool.FORM_FILL)) {
            val densityLocal = LocalDensity.current
            pageFormFields.forEach { field ->
                val minX = min(field.left, field.right).coerceIn(0f, 1f)
                val maxX = max(field.left, field.right).coerceIn(minX, 1f)
                val minY = min(field.top, field.bottom).coerceIn(0f, 1f)
                val maxY = max(field.top, field.bottom).coerceIn(minY, 1f)
                val xPx = (minX * widthPx).roundToInt()
                val yPx = (minY * heightPx).roundToInt()
                val boxW = with(densityLocal) { ((maxX - minX) * widthPx).coerceAtLeast(24f).toDp() }
                val boxH = with(densityLocal) { ((maxY - minY) * heightPx).coerceAtLeast(22f).toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .size(width = boxW, height = boxH)
                        .clickable { onTapFormField?.invoke(field) }
                )
            }
        }

        // 5. Ruler / Protractor drag handles & quick angle snaps when active
        if (showRuler) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            rulerXNorm = (rulerXNorm + dragAmount.x / widthPx).coerceIn(0.1f, 0.9f)
                            rulerYNorm = (rulerYNorm + dragAmount.y / heightPx).coerceIn(0.1f, 0.9f)
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Ruler ${rulerAngleDeg.roundToInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    listOf(-45f, -15f, 0f, 15f, 45f, 90f).forEach { targetDeg ->
                        val isCur = abs(rulerAngleDeg - targetDeg) < 1f
                        Surface(
                            onClick = { rulerAngleDeg = targetDeg },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                        ) {
                            Text(
                                "${targetDeg.toInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCur) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val raw = (rulerAngleDeg + dragAmount.x * 0.25f).coerceIn(-89f, 90f)
                                val snap15 = (raw / 15f).roundToInt() * 15f
                                rulerAngleDeg = if (abs(raw - snap15) <= 2.0f) snap15 else raw
                            }
                        }
                    ) {
                        Text("↻", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
        }
        if (showProtractor) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            protractorCenterNorm = Offset(
                                (protractorCenterNorm.x + dragAmount.x / widthPx).coerceIn(0.1f, 0.9f),
                                (protractorCenterNorm.y + dragAmount.y / heightPx).coerceIn(0.1f, 0.9f)
                            )
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Protractor ${protractorAngleDeg.roundToInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        onClick = { protractorAngleDeg = (protractorAngleDeg - 15f) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    ) { Text("-15°", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)) }
                    Surface(
                        onClick = { protractorAngleDeg = 0f },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    ) { Text("0°", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)) }
                    Surface(
                        onClick = { protractorAngleDeg = (protractorAngleDeg + 15f) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    ) { Text("+15°", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)) }
                }
            }
        }

        // 5b. Long-press Paste pill & Audio-Synced Ink tap-to-seek in PAN_READ / readOnly mode
        val capturePointer = if (presentationMode) {
            presentationEditingEnabled
        } else {
            !readOnly && activeTool != EditorTool.PAN_READ
        }
        val hasAudioSyncedOnPage = remember(pageAnns) {
            pageAnns.any { !it.audioNoteId.isNullOrBlank() && it.audioTimestampMs != null }
        }
        if (!capturePointer && ((!readOnly && hasAnnotationClipboard) || hasAudioSyncedOnPage)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(hasAnnotationClipboard, readOnly, hasAudioSyncedOnPage, pageIndex) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downPos = down.position
                            val downTime = System.currentTimeMillis()
                            var movedTooFar = false
                            var multiTouch = false
                            var longPressedTriggered = false
                            val slop = viewConfiguration.touchSlop
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Main)
                                if (ev.changes.count { it.pressed } > 1) multiTouch = true
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                if (ch != null && (ch.position - downPos).getDistance() > slop) {
                                    movedTooFar = true
                                }
                                if (!longPressedTriggered && !movedTooFar && !multiTouch && !curReadOnly && curHasClipboard && (System.currentTimeMillis() - downTime) > 500L) {
                                    longPressedTriggered = true
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    pastePillNorm = Offset((downPos.x / w).coerceIn(0.05f, 0.95f), (downPos.y / h).coerceIn(0.05f, 0.95f))
                                    try { hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) } catch (_: Throwable) { }
                                }
                                if (!ev.changes.any { it.pressed }) {
                                    if (!multiTouch && !movedTooFar && !longPressedTriggered) {
                                        if (pastePillNorm != null) {
                                            pastePillNorm = null
                                        } else {
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val nx = (downPos.x / w).coerceIn(0f, 1f)
                                            val ny = (downPos.y / h).coerceIn(0f, 1f)
                                            val hit = findTopmostAnnotationAt(curPageAnns, nx, ny, w, h, curZoomScale, hostDensity)
                                            val noteId = hit?.audioNoteId
                                            val ts = hit?.audioTimestampMs
                                            if (hit != null && !noteId.isNullOrBlank() && ts != null) {
                                                curOnTapAudioSyncedAnnotation?.invoke(noteId, ts)
                                            }
                                        }
                                    }
                                    break
                                }
                            }
                        }
                    }
            )
        }

        // 6. Low-Latency 1:1 Stylus / Touch Pointer Overlay in Compose local coordinates (immune to zoom/pan offset drift)
        if (capturePointer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput("hover_$pageIndex", pageIndex) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Main)
                                val sizeNow = curCanvasSize
                                val cw = sizeNow.width.toFloat().coerceAtLeast(1f)
                                val ch = sizeNow.height.toFloat().coerceAtLeast(1f)
                                val chg = ev.changes.firstOrNull {
                                    it.type == PointerType.Stylus || it.type == PointerType.Eraser || it.type == PointerType.Mouse
                                }
                                if (chg != null) {
                                    if (chg.type == PointerType.Stylus || chg.type == PointerType.Eraser) {
                                        lastStylusSeenMs = System.currentTimeMillis()
                                    }
                                    when (ev.type) {
                                        PointerEventType.Move, PointerEventType.Enter -> {
                                            if (!chg.pressed) {
                                                hoverCursorNorm = Offset(
                                                    (chg.position.x / cw).coerceIn(0f, 1f),
                                                    (chg.position.y / ch).coerceIn(0f, 1f)
                                                )
                                                hoverIsEraser = chg.type == PointerType.Eraser
                                            } else {
                                                hoverCursorNorm = null
                                            }
                                        }
                                        PointerEventType.Exit, PointerEventType.Press -> {
                                            hoverCursorNorm = null
                                        }
                                        else -> Unit
                                    }
                                } else if (ev.type == PointerEventType.Exit || ev.type == PointerEventType.Press) {
                                    hoverCursorNorm = null
                                }
                            }
                        }
                    }
                    .pointerInput(pageIndex) {
                        awaitEachGesture {
                            val sizeNow = curCanvasSize
                            if (sizeNow.width <= 0 || sizeNow.height <= 0) return@awaitEachGesture
                            val cWidth = sizeNow.width.toFloat()
                            val cHeight = sizeNow.height.toFloat()

                            val firstDown = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Main)
                            val downEvent = currentEvent

                            val toolNow = curActiveTool
                            val settingsNow = curSettings
                            val pageAnnsNow = curPageAnns
                            val selectedIdsNow = curSelectedIds

                            val isStylus = firstDown.type == PointerType.Stylus || firstDown.type == PointerType.Eraser
                            val nowTouchMs = System.currentTimeMillis()
                            if (isStylus) {
                                lastStylusSeenMs = nowTouchMs
                                hoverCursorNorm = null
                            }

                            // Stylus-only mode: let fingers pan/scroll cleanly without consuming
                            if (!curPresentationMode && settingsNow.stylusOnlyMode && !isStylus) {
                                return@awaitEachGesture
                            }

                            // Smart Palm Rejection: if a real stylus hovered/wrote within the last 900ms,
                            // ignore accidental single-finger/palm rest touches while keeping 2-finger pinch-zoom working
                            if (!curPresentationMode &&
                                !isStylus &&
                                downEvent.changes.count { it.pressed } == 1 &&
                                (nowTouchMs - lastStylusSeenMs) < 900L &&
                                toolNow != EditorTool.SELECT &&
                                toolNow != EditorTool.PAN_READ
                            ) {
                                do {
                                    val ev = awaitPointerEvent(PointerEventPass.Main)
                                } while (ev.changes.any { it.pressed })
                                return@awaitEachGesture
                            }

                            // Two-finger gesture passes through cleanly for pinch-zoom / pan
                            if (downEvent.changes.count { it.pressed } > 1) {
                                do {
                                    val ev = awaitPointerEvent(PointerEventPass.Main)
                                } while (ev.changes.any { it.pressed })
                                return@awaitEachGesture
                            }

                            // Stylus hardware button or eraser tip
                            if (firstDown.type == PointerType.Eraser ||
                                downEvent.buttons.isSecondaryPressed ||
                                downEvent.buttons.isTertiaryPressed
                            ) {
                                onTriggerStylusAction(settingsNow.stylusButtonAction)
                            }

                            fun toRawNorm(pos: Offset): Offset = Offset(
                                x = (pos.x / cWidth).coerceIn(0f, 1f),
                                y = (pos.y / cHeight).coerceIn(0f, 1f)
                            )

                            fun applyToolSnaps(rawNorm: Offset, updateLiveHud: Boolean = true): Offset {
                                var snx = rawNorm.x
                                var sny = rawNorm.y
                                if (curGridSnap && (toolNow == EditorTool.SHAPE || toolNow == EditorTool.PEN)) {
                                    val step = 1f / 16f
                                    snx = (snx / step).roundToInt() * step
                                    sny = (sny / step).roundToInt() * step
                                }
                                val isGeometryDrawable = toolNow == EditorTool.PEN ||
                                    toolNow == EditorTool.HIGHLIGHTER ||
                                    (toolNow == EditorTool.SHAPE && !curShapeAutoMode && (
                                        curShapeKind == ShapeKind.LINE ||
                                            curShapeKind == ShapeKind.ARROW ||
                                            curShapeKind == ShapeKind.DOUBLE_ARROW
                                        ))
                                var didRulerSnap = false
                                if (curShowRuler && isGeometryDrawable) {
                                    val rx = rulerXNorm * cWidth
                                    val ry = rulerYNorm * cHeight
                                    val rad = Math.toRadians(rulerAngleDeg.toDouble())
                                    val cosA = cos(rad).toFloat()
                                    val sinA = sin(rad).toFloat()
                                    val dx = snx * cWidth - rx
                                    val dy = sny * cHeight - ry
                                    val along = dx * cosA + dy * sinA
                                    val perp = -dx * sinA + dy * cosA
                                    val snapThreshPx = (34f * hostDensity / curZoomScale.coerceAtLeast(1f)).coerceIn(14f, 68f)
                                    val distTop = abs(perp + 26f)
                                    val distBot = abs(perp - 28f)
                                    val edgeOffset = if (distTop <= distBot) -26f else 28f
                                    if (min(distTop, distBot) <= snapThreshPx) {
                                        val snapPx = rx + along * cosA - edgeOffset * sinA
                                        val snapPy = ry + along * sinA + edgeOffset * cosA
                                        snx = (snapPx / cWidth).coerceIn(0f, 1f)
                                        sny = (snapPy / cHeight).coerceIn(0f, 1f)
                                        didRulerSnap = true
                                        if (updateLiveHud) {
                                            val curPt = Offset(snx, sny)
                                            val startPt = activeRulerSnapStartNorm ?: curPt.also { activeRulerSnapStartNorm = it }
                                            activeRulerSnapEndNorm = curPt
                                            activeRulerSnapCm = hypot(
                                                (curPt.x - startPt.x) * 21.0f,
                                                (curPt.y - startPt.y) * (21.0f / curPageAspect.coerceIn(0.35f, 2.8f))
                                            )
                                            if (!lastRulerHapticSnap) {
                                                try { hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } catch (_: Throwable) { }
                                                lastRulerHapticSnap = true
                                            }
                                        }
                                    }
                                }
                                if (updateLiveHud && !didRulerSnap) {
                                    if (!curShowRuler) {
                                        activeRulerSnapStartNorm = null
                                        activeRulerSnapEndNorm = null
                                        activeRulerSnapCm = null
                                    }
                                    lastRulerHapticSnap = false
                                }

                                var didProtractorSnap = false
                                if (curShowProtractor && isGeometryDrawable && !didRulerSnap) {
                                    val cx = protractorCenterNorm.x * cWidth
                                    val cy = protractorCenterNorm.y * cHeight
                                    val radius = min(cWidth, cHeight) * 0.28f
                                    val vx = snx * cWidth - cx
                                    val vy = sny * cHeight - cy
                                    val r = hypot(vx, vy)
                                    val arcThresh = (24f * hostDensity / curZoomScale.coerceAtLeast(1f)).coerceIn(10f, 44f)
                                    val screenDeg = Math.toDegrees(atan2(vy.toDouble(), vx.toDouble())).toFloat()
                                    val relDeg = (((screenDeg - (180f + protractorAngleDeg)) % 360f) + 360f) % 360f
                                    if (relDeg <= 190f || relDeg >= 350f) {
                                        val clampedRel = if (relDeg > 270f) 0f else relDeg.coerceIn(0f, 180f)
                                        if (abs(r - radius) <= arcThresh) {
                                            val nearest5 = (clampedRel / 5f).roundToInt() * 5f
                                            val outDeg = if (abs(clampedRel - nearest5) <= 2.2f) nearest5 else clampedRel
                                            val outRad = Math.toRadians((180f + protractorAngleDeg + outDeg).toDouble())
                                            snx = ((cx + radius * cos(outRad).toFloat()) / cWidth).coerceIn(0f, 1f)
                                            sny = ((cy + radius * sin(outRad).toFloat()) / cHeight).coerceIn(0f, 1f)
                                            didProtractorSnap = true
                                            if (updateLiveHud) {
                                                activeProtractorSnapArc = true
                                                activeProtractorSnapDeg = outDeg.roundToInt().coerceIn(0, 180)
                                            }
                                        } else if (r in (radius * 0.12f)..(radius * 1.25f)) {
                                            val nearest15 = (clampedRel / 15f).roundToInt() * 15f
                                            val nearest5 = (clampedRel / 5f).roundToInt() * 5f
                                            val snapRay = when {
                                                abs(clampedRel - nearest15) <= 4.0f -> nearest15
                                                abs(clampedRel - nearest5) <= 1.8f -> nearest5
                                                else -> null
                                            }
                                            if (snapRay != null) {
                                                val rayRad = Math.toRadians((180f + protractorAngleDeg + snapRay).toDouble())
                                                snx = ((cx + r * cos(rayRad).toFloat()) / cWidth).coerceIn(0f, 1f)
                                                sny = ((cy + r * sin(rayRad).toFloat()) / cHeight).coerceIn(0f, 1f)
                                                didProtractorSnap = true
                                                if (updateLiveHud) {
                                                    val degInt = snapRay.roundToInt().coerceIn(0, 180)
                                                    activeProtractorSnapArc = false
                                                    activeProtractorSnapDeg = degInt
                                                    if (lastProtractorHapticDeg != degInt) {
                                                        try { hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } catch (_: Throwable) { }
                                                        lastProtractorHapticDeg = degInt
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (updateLiveHud && !didProtractorSnap) {
                                    activeProtractorSnapDeg = null
                                    activeProtractorSnapArc = false
                                    lastProtractorHapticDeg = null
                                }
                                return Offset(snx, sny)
                            }

                            var activeGestureLaserStroke: LaserStroke? = null
                            var awaitingFingerCommit = false
                            var didStartWritingLock = false
                            blockedUntilAllUp = false
                            pendingPinTapCandidate = null
                            curOnTouchDownCanvas?.invoke()

                            fun resetActiveTransientState() {
                                pendingPinTapCandidate = null
                                clearActiveStroke()
                                if (curTrackLiveStroke) curOnLiveStrokeChanged?.invoke(pageIndex, null)
                                activeGestureLaserStroke?.let { laserStrokes.remove(it) }
                                activeGestureLaserStroke = null
                                if (laserStrokes.isEmpty()) laserHasActive = false
                                lastPixelEraseNorm = null
                                eraserCursorNorm = null
                                textHighlightStart = null
                                textHighlightPreviewLines = emptyList()
                                shapeStart = null
                                shapeEnd = null
                                activeRulerSnapStartNorm = null
                                activeRulerSnapEndNorm = null
                                activeRulerSnapCm = null
                                lastRulerHapticSnap = false
                                activeProtractorSnapDeg = null
                                activeProtractorSnapArc = false
                                lastProtractorHapticDeg = null
                                selectDragMode = SelectDragMode.NONE
                                isRotatingSelection = false
                                snappedRotateAxis = null
                                lastSnapHapticAxis = null
                                snapCenterX = false
                                snapCenterY = false
                                lastSnapCenterX = false
                                lastSnapCenterY = false
                                lassoPoints = emptyList()
                                strokeSelectPoints = emptyList()
                                rectSelectStart = null
                                rectSelectEnd = null
                                initialSelectionSnapshot = emptyMap()
                                initialCombinedBounds = null
                                didBeginSelectionUndo = false
                                selectPointerMoved = false
                                activeSinglePinCandidate = null
                                awaitingFingerCommit = false
                                longPressCancelled = true
                                longPressOriginNorm = null
                            }

                            val isContinuousStrokeTool = (curPresentationMode && curPresentationEditingEnabled) || toolNow in setOf(
                                EditorTool.PEN,
                                EditorTool.HIGHLIGHTER,
                                EditorTool.ERASER,
                                EditorTool.ERASER_STROKE,
                                EditorTool.ERASER_PIXEL,
                                EditorTool.SHAPE,
                                EditorTool.SELECT,
                                EditorTool.LASSO_SELECT,
                                EditorTool.RECT_SELECT,
                                EditorTool.STROKE_SELECT,
                                EditorTool.LASER_POINTER
                            )

                            val downPos = firstDown.position
                            val rawDownNorm = toRawNorm(downPos)
                            val downSnapped = applyToolSnaps(rawDownNorm, updateLiveHud = true)
                            val nxDown = downSnapped.x
                            val nyDown = downSnapped.y
                            val downPressure = firstDown.pressure.coerceIn(0.15f, 1f)

                            val isEraserTool = toolNow == EditorTool.ERASER || toolNow == EditorTool.ERASER_STROKE || toolNow == EditorTool.ERASER_PIXEL
                            val isSelectionTool = toolNow == EditorTool.SELECT || toolNow == EditorTool.LASSO_SELECT || toolNow == EditorTool.RECT_SELECT || toolNow == EditorTool.STROKE_SELECT
                            val isPinPlacementTool = toolNow == EditorTool.STICKY_NOTE || toolNow == EditorTool.INTERNAL_LINK || toolNow == EditorTool.VOICE_NOTE
                            val zoomScaledStep = (0.90f / (cWidth.coerceAtLeast(1f) * curZoomScale.coerceAtLeast(1f))).coerceIn(0.00004f, 0.0025f)
                            val fingerCommitSlopPx = ((2.2f * hostDensity) / curZoomScale.coerceAtLeast(1f)).coerceIn(0.3f, 5.5f)

                            fun activateWritingLockIfNeeded() {
                                if (isContinuousStrokeTool && !didStartWritingLock) {
                                    didStartWritingLock = true
                                    onWritingActiveChanged(true)
                                    hostView.parent?.requestDisallowInterceptTouchEvent(true)
                                }
                            }

                            firstDown.consume()
                            if (isStylus) {
                                activateWritingLockIfNeeded()
                            }

                            try {
                                // Pin tap interception on DOWN
                                if (!isEraserTool && !isSelectionTool && !isPinPlacementTool) {
                                    val pinHit = findTopmostPinAt(pageAnnsNow, nxDown, nyDown, cWidth, cHeight, curZoomScale, hostDensity)
                                    if (pinHit != null) {
                                        pendingPinTapCandidate = pinHit
                                        pendingPinDownPx = downPos
                                    }
                                }

                                // Empty-canvas long-press Paste pill setup
                                pastePillNorm = null
                                if (pendingPinTapCandidate == null) {
                                    val overEmpty = findTopmostAnnotationAt(pageAnnsNow, nxDown, nyDown, cWidth, cHeight, curZoomScale, hostDensity) == null
                                    if (curHasClipboard && !curReadOnly && overEmpty && !curPresentationMode) {
                                        longPressOriginNorm = Offset(nxDown, nyDown)
                                        longPressCancelled = false
                                        longPressToken++
                                    } else {
                                        longPressOriginNorm = null
                                        longPressCancelled = true
                                    }
                                }

                                if (settingsNow.touchDebugOverlay) {
                                    debugTouchDots.add(Offset(nxDown, nyDown))
                                    while (debugTouchDots.size > 16) debugTouchDots.removeAt(0)
                                }

                                // Per-tool DOWN initialization (unless waiting on pin tap slop)
                                val hlMode = curHighlighterMode
                                val spans = curTextSpans
                                val hlIsLinearMode = hlMode == HighlighterMode.STRAIGHT ||
                                    hlMode == HighlighterMode.UNDERLINE ||
                                    hlMode == HighlighterMode.STRIKEOUT ||
                                    hlMode == HighlighterMode.SQUIGGLY ||
                                    hlMode == HighlighterMode.WAVE_UNDERLINE ||
                                    hlMode == HighlighterMode.TEXT_HIGHLIGHT

                                val usePixelEraser = toolNow == EditorTool.ERASER_PIXEL ||
                                    (toolNow == EditorTool.ERASER && curEraserIsPixel)
                                val eraserRadiusNorm = ((curEraserSize / 420f) / curZoomScale.coerceAtLeast(1f)).coerceIn(0.004f, 0.14f)

                                val effectiveSelectionMode = when (toolNow) {
                                    EditorTool.LASSO_SELECT -> SelectionMode.LASSO
                                    EditorTool.RECT_SELECT -> SelectionMode.BOX
                                    EditorTool.STROKE_SELECT -> SelectionMode.STROKE
                                    else -> if (curSelectionMode == SelectionMode.BOX && curSelectIsLasso) SelectionMode.LASSO else curSelectionMode
                                }
                                val invZoom = 1f / curZoomScale.coerceAtLeast(1f)
                                val handleHitPx = (22f * hostDensity * invZoom).coerceAtLeast(14f * invZoom)
                                val handleThresholdX = handleHitPx / cWidth
                                val handleThresholdY = handleHitPx / cHeight

                                var abortedDoubleTap = false

                                fun initToolAtDown(allowDoubleTapDialog: Boolean): Boolean {
                                    var didDoubleTap = false
                                    when (toolNow) {
                                        EditorTool.LASER_POINTER -> {
                                            val stroke = LaserStroke(mutableListOf(LaserPoint(Offset(nxDown, nyDown), System.currentTimeMillis())))
                                            activeGestureLaserStroke = stroke
                                            laserStrokes.add(stroke)
                                            while (laserStrokes.size > 18) laserStrokes.removeAt(0)
                                            laserHasActive = true
                                        }
                                        EditorTool.PEN -> {
                                            mutableActivePoints.clear()
                                            mutableActivePoints.add(StrokePoint(nxDown, nyDown, downPressure, 0f))
                                            isLiveStrokeActive = true
                                            activeStrokeTick++
                                            if (curTrackLiveStroke) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                curOnLiveStrokeChanged?.invoke(
                                                    pageIndex,
                                                    PageAnnotation(
                                                        id = "live_stroke",
                                                        pageIndex = pageIndex,
                                                        type = AnnotationType.INK_STROKE,
                                                        colorArgb = curActiveColor,
                                                        strokeWidth = curStrokeWidth,
                                                        opacity = curOpacity,
                                                        penStyle = curPenStyle,
                                                        isSmooth = settingsNow.handwritingSmoothing,
                                                        points = ArrayList(mutableActivePoints)
                                                    )
                                                )
                                            }
                                        }
                                        EditorTool.HIGHLIGHTER -> {
                                            if (hlMode == HighlighterMode.TEXT_HIGHLIGHT && spans.isNotEmpty()) {
                                                textHighlightStart = Offset(nxDown, nyDown)
                                                textHighlightPreviewLines = computeSnappedTextLines(spans, nxDown, nyDown, nxDown, nyDown)
                                            } else {
                                                val startY = if (hlMode == HighlighterMode.TEXT_HIGHLIGHT) {
                                                    snapYToNearestTextLine(spans, nxDown, nyDown, hlMode) ?: nyDown
                                                } else nyDown
                                                mutableActivePoints.clear()
                                                mutableActivePoints.add(StrokePoint(nxDown, startY, downPressure, 0f))
                                                isLiveStrokeActive = true
                                                activeStrokeTick++
                                                if (curTrackLiveStroke) {
                                                    curOnPageInteraction?.invoke(pageIndex)
                                                    curOnLiveStrokeChanged?.invoke(
                                                        pageIndex,
                                                        PageAnnotation(
                                                            id = "live_hl",
                                                            pageIndex = pageIndex,
                                                            type = AnnotationType.HIGHLIGHTER,
                                                            colorArgb = curActiveColor,
                                                            strokeWidth = curStrokeWidth,
                                                            opacity = curOpacity,
                                                            highlighterMode = hlMode,
                                                            highlighterWaveAmplitude = curHlWaveAmp,
                                                            points = ArrayList(mutableActivePoints)
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        EditorTool.ERASER, EditorTool.ERASER_STROKE, EditorTool.ERASER_PIXEL -> {
                                            eraserCursorNorm = Offset(nxDown, nyDown)
                                            if (usePixelEraser) {
                                                lastPixelEraseNorm = Offset(nxDown, nyDown)
                                                onBeginPixelErase()
                                                onPixelEraseAt(nxDown, nyDown, eraserRadiusNorm, curPageAspect)
                                            } else {
                                                val hits = findAnnotationsNearPoint(
                                                    anns = curPageAnns, nx = nxDown, ny = nyDown, radius = eraserRadiusNorm,
                                                    cWidth = cWidth, cHeight = cHeight,
                                                    erasePen = curErasePen, eraseHighlighter = curEraseHighlighter, eraseShape = curEraseShape,
                                                    eraseText = curEraseText, eraseOther = curEraseOther, eraseImage = curEraseImage,
                                                    eraseSticker = curEraseSticker, eraseStickyNote = curEraseStickyNote, eraseLink = curEraseLink,
                                                    eraseStamp = curEraseStamp, eraseSignature = curEraseSignature
                                                )
                                                if (hits.isNotEmpty()) onEraseByIds(hits)
                                            }
                                        }
                                        EditorTool.SHAPE -> {
                                            if (curShapeAutoMode) {
                                                shapeStart = null
                                                shapeEnd = null
                                                mutableActivePoints.clear()
                                                mutableActivePoints.add(StrokePoint(nxDown, nyDown))
                                                isLiveStrokeActive = true
                                                activeStrokeTick++
                                            } else {
                                                clearActiveStroke()
                                                shapeStart = Offset(nxDown, nyDown)
                                                shapeEnd = Offset(nxDown, nyDown)
                                            }
                                        }
                                        EditorTool.SELECT, EditorTool.LASSO_SELECT, EditorTool.RECT_SELECT, EditorTool.STROKE_SELECT -> {
                                            val curPage = curPageAnns
                                            val curSel = curSelectedIds
                                            val selectedList = curPage.filter { it.id in curSel }
                                            val singleSelected = selectedList.singleOrNull()
                                            val singleRotDeg = if (singleSelected != null && (singleSelected.points.isEmpty() || singleSelected.type == AnnotationType.SIGNATURE)) {
                                                singleSelected.rotationDeg
                                            } else 0f
                                            val activeBounds = if (singleSelected != null) annotationBounds(singleSelected) else computeCombinedBounds(selectedList)
                                            val onlyPinsSelNow = selectedList.isNotEmpty() && selectedList.all {
                                                it.type == AnnotationType.STICKY_NOTE ||
                                                    it.type == AnnotationType.INTERNAL_LINK ||
                                                    it.type == AnnotationType.VOICE_NOTE
                                            }
                                            gestureStartNorm = Offset(nxDown, nyDown)
                                            didBeginSelectionUndo = false
                                            selectPointerMoved = false
                                            activeSinglePinCandidate = null

                                            val unlockedSel = selectedList.filter { !it.isLocked }
                                            var startedMode = SelectDragMode.NONE
                                            if (activeBounds != null && unlockedSel.isNotEmpty()) {
                                                if (onlyPinsSelNow) {
                                                    val pinRadiusPx = 28f * hostDensity * invZoom
                                                    val hitSelectedPin = unlockedSel.firstOrNull { pin ->
                                                        hypot((nxDown - pin.left) * cWidth, (nyDown - pin.top) * cHeight) <= pinRadiusPx
                                                    }
                                                    if (hitSelectedPin != null) {
                                                        startedMode = SelectDragMode.MOVE
                                                        if (unlockedSel.size == 1) activeSinglePinCandidate = hitSelectedPin
                                                    }
                                                } else {
                                                    val boxPadPx = 4.5f * hostDensity * invZoom
                                                    val rotStemPx = 18f * hostDensity * invZoom
                                                    val boxPadX = boxPadPx / cWidth
                                                    val boxPadY = boxPadPx / cHeight
                                                    val sl = activeBounds.left - boxPadX
                                                    val st = activeBounds.top - boxPadY
                                                    val sr = activeBounds.right + boxPadX
                                                    val sb = activeBounds.bottom + boxPadY
                                                    val cx = (sl + sr) / 2f
                                                    val cy = (st + sb) / 2f
                                                    val rotY = st - rotStemPx / cHeight
                                                    val localPt = if (singleRotDeg != 0f) {
                                                        rotatePointNorm(nxDown, nyDown, cx, cy, -singleRotDeg, cWidth, cHeight)
                                                    } else Offset(nxDown, nyDown)
                                                    val lx = localPt.x
                                                    val ly = localPt.y

                                                    val handleCandidates = listOf(
                                                        SelectDragMode.ROTATE to Offset(cx, rotY),
                                                        SelectDragMode.RESIZE_T to Offset(cx, st),
                                                        SelectDragMode.RESIZE_B to Offset(cx, sb),
                                                        SelectDragMode.RESIZE_L to Offset(sl, cy),
                                                        SelectDragMode.RESIZE_R to Offset(sr, cy),
                                                        SelectDragMode.RESIZE_TL to Offset(sl, st),
                                                        SelectDragMode.RESIZE_TR to Offset(sr, st),
                                                        SelectDragMode.RESIZE_BL to Offset(sl, sb),
                                                        SelectDragMode.RESIZE_BR to Offset(sr, sb)
                                                    )
                                                    val nearestHandle = handleCandidates
                                                        .mapNotNull { (mode, hPt) ->
                                                            val distPx = hypot((lx - hPt.x) * cWidth, (ly - hPt.y) * cHeight)
                                                            if (distPx <= handleHitPx) mode to distPx else null
                                                        }
                                                        .minByOrNull { it.second }
                                                        ?.first

                                                    startedMode = when {
                                                        nearestHandle != null -> nearestHandle
                                                        lx in (activeBounds.left - handleThresholdX * 0.8f)..(activeBounds.right + handleThresholdX * 0.8f) &&
                                                            ly in (activeBounds.top - handleThresholdY * 0.8f)..(activeBounds.bottom + handleThresholdY * 0.8f) -> SelectDragMode.MOVE
                                                        else -> SelectDragMode.NONE
                                                    }
                                                }
                                            }

                                            if (startedMode != SelectDragMode.NONE && activeBounds != null) {
                                                selectDragMode = startedMode
                                                initialSelectionSnapshot = unlockedSel.associateBy { it.id }
                                                initialCombinedBounds = activeBounds
                                                if (startedMode == SelectDragMode.ROTATE) {
                                                    val bcx = (activeBounds.left + activeBounds.right) / 2f
                                                    val bcy = (activeBounds.top + activeBounds.bottom) / 2f
                                                    initialRotateAngleRad = atan2((nyDown - bcy) * cHeight, (nxDown - bcx) * cWidth)
                                                    val baseDeg = if (unlockedSel.size == 1 && (unlockedSel[0].points.isEmpty() || unlockedSel[0].type == AnnotationType.SIGNATURE)) {
                                                        normalizeAngle360(unlockedSel[0].rotationDeg)
                                                    } else 0f
                                                    rotateBaseStartDeg = baseDeg
                                                    activeRotateDeg = baseDeg
                                                    val initSnap = computeRotationSnap(baseDeg, 0f)
                                                    snappedRotateAxis = initSnap.snappedAxisDeg
                                                    lastSnapHapticAxis = initSnap.snappedAxisDeg
                                                    isRotatingSelection = true
                                                }
                                                if (startedMode != SelectDragMode.MOVE) {
                                                    onBeginSelectionUndo()
                                                    didBeginSelectionUndo = true
                                                }
                                            } else {
                                                val tapped = findTopmostAnnotationAt(curPage, nxDown, nyDown, cWidth, cHeight, curZoomScale, hostDensity)
                                                if (tapped != null) {
                                                    val nowMs = System.currentTimeMillis()
                                                    if (allowDoubleTapDialog && tapped.id == lastTapAnnId && (nowMs - lastTapTimeMs) < 380L) {
                                                        selectDragMode = SelectDragMode.NONE
                                                        didDoubleTap = true
                                                        when (tapped.type) {
                                                            AnnotationType.TEXT_BOX -> onTapPlaceTextBox(tapped.left, tapped.top, tapped)
                                                            AnnotationType.STICKY_NOTE -> onTapPlaceStickyNote(tapped.left, tapped.top, tapped)
                                                            AnnotationType.INTERNAL_LINK -> onTapInternalLink(tapped.left, tapped.top, tapped)
                                                            AnnotationType.VOICE_NOTE -> onTapVoiceNote(tapped.left, tapped.top, tapped)
                                                            else -> didDoubleTap = false
                                                        }
                                                    }
                                                    if (!didDoubleTap) {
                                                        lastTapTimeMs = nowMs
                                                        lastTapAnnId = tapped.id
                                                        val newIds = expandGroups(curPage, setOf(tapped.id))
                                                        onSelectAnnotations(newIds)
                                                        val newlySelectedUnlocked = curPage.filter { it.id in newIds && !it.isLocked }
                                                        initialSelectionSnapshot = newlySelectedUnlocked.associateBy { it.id }
                                                        initialCombinedBounds = computeCombinedBounds(newlySelectedUnlocked)
                                                        selectDragMode = if (newlySelectedUnlocked.isNotEmpty()) SelectDragMode.MOVE else SelectDragMode.NONE
                                                        if (newlySelectedUnlocked.size == 1 && (
                                                                tapped.type == AnnotationType.STICKY_NOTE ||
                                                                    tapped.type == AnnotationType.INTERNAL_LINK ||
                                                                    tapped.type == AnnotationType.VOICE_NOTE
                                                                )
                                                        ) {
                                                            activeSinglePinCandidate = tapped
                                                        }
                                                    }
                                                } else {
                                                    lastTapAnnId = null
                                                    onSelectAnnotations(emptySet())
                                                    initialSelectionSnapshot = emptyMap()
                                                    initialCombinedBounds = null
                                                    when (effectiveSelectionMode) {
                                                        SelectionMode.LASSO -> {
                                                            selectDragMode = SelectDragMode.LASSO_DRAW
                                                            lassoPoints = listOf(Offset(nxDown, nyDown))
                                                        }
                                                        SelectionMode.STROKE -> {
                                                            selectDragMode = SelectDragMode.STROKE_DRAW
                                                            strokeSelectPoints = listOf(Offset(nxDown, nyDown))
                                                        }
                                                        SelectionMode.BOX -> {
                                                            selectDragMode = SelectDragMode.RECT_DRAW
                                                            rectSelectStart = Offset(nxDown, nyDown)
                                                            rectSelectEnd = Offset(nxDown, nyDown)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        else -> Unit
                                    }
                                    return didDoubleTap
                                }

                                if (pendingPinTapCandidate == null) {
                                    if (!isStylus && isContinuousStrokeTool && toolNow != EditorTool.PEN && toolNow != EditorTool.HIGHLIGHTER) {
                                        awaitingFingerCommit = true
                                    } else {
                                        if (toolNow == EditorTool.PEN || toolNow == EditorTool.HIGHLIGHTER) {
                                            activateWritingLockIfNeeded()
                                        }
                                        abortedDoubleTap = initToolAtDown(allowDoubleTapDialog = true)
                                    }
                                }

                                if (abortedDoubleTap) {
                                    do {
                                        val ev = awaitPointerEvent(PointerEventPass.Main)
                                    } while (ev.changes.any { it.pressed })
                                    return@awaitEachGesture
                                }

                                var lastPos = downPos
                                var upNormally = false

                                while (true) {
                                    val ev = awaitPointerEvent(PointerEventPass.Main)
                                    if (ev.changes.count { it.pressed } > 1 || ev.changes.any { it.isConsumed }) {
                                        blockedUntilAllUp = true
                                        resetActiveTransientState()
                                        do {
                                            val drain = awaitPointerEvent(PointerEventPass.Main)
                                        } while (drain.changes.any { it.pressed })
                                        return@awaitEachGesture
                                    }
                                    val ch = ev.changes.firstOrNull { it.id == firstDown.id } ?: ev.changes.firstOrNull()
                                    if (ch == null || !ch.pressed || ch.changedToUpIgnoreConsumed()) {
                                        if (ch != null) {
                                            lastPos = ch.position
                                            ch.consume()
                                        }
                                        upNormally = true
                                        break
                                    }

                                    lastPos = ch.position
                                    ch.consume()

                                    val rawMoveNorm = toRawNorm(lastPos)
                                    val snappedMove = applyToolSnaps(rawMoveNorm)
                                    val nx = snappedMove.x
                                    val ny = snappedMove.y
                                    val pressure = ch.pressure.coerceIn(0.15f, 1f)

                                    if (blockedUntilAllUp) continue

                                    if (awaitingFingerCommit) {
                                        val movedPx = hypot(lastPos.x - downPos.x, lastPos.y - downPos.y)
                                        if (movedPx <= fingerCommitSlopPx) {
                                            continue
                                        }
                                        awaitingFingerCommit = false
                                        activateWritingLockIfNeeded()
                                        initToolAtDown(allowDoubleTapDialog = false)
                                    }

                                    // Check pending pin tap promotion
                                    val cand = pendingPinTapCandidate
                                    if (cand != null) {
                                        val movedPx = hypot(lastPos.x - pendingPinDownPx.x, lastPos.y - pendingPinDownPx.y)
                                        if (movedPx <= ((12f * hostDensity) / curZoomScale.coerceAtLeast(1f)).coerceIn(2f, 28f)) {
                                            continue
                                        }
                                        pendingPinTapCandidate = null
                                        activateWritingLockIfNeeded()
                                        val startNorm = applyToolSnaps(toRawNorm(pendingPinDownPx))
                                        if (toolNow == EditorTool.PEN || toolNow == EditorTool.HIGHLIGHTER) {
                                            mutableActivePoints.clear()
                                            mutableActivePoints.add(StrokePoint(startNorm.x, startNorm.y, pressure, 0f))
                                            isLiveStrokeActive = true
                                            activeStrokeTick++
                                        } else if (toolNow == EditorTool.SHAPE) {
                                            shapeStart = startNorm
                                            shapeEnd = Offset(nx, ny)
                                        } else if (toolNow == EditorTool.LASER_POINTER) {
                                            val stroke = LaserStroke(mutableListOf(LaserPoint(startNorm, System.currentTimeMillis())))
                                            activeGestureLaserStroke = stroke
                                            laserStrokes.add(stroke)
                                            laserHasActive = true
                                        }
                                    }

                                    // Cancel long-press paste if moved > slop
                                    val origin = longPressOriginNorm
                                    if (origin != null && hypot(nx - origin.x, ny - origin.y) > (0.012f / curZoomScale.coerceAtLeast(1f))) {
                                        longPressCancelled = true
                                        longPressOriginNorm = null
                                    }

                                    if (settingsNow.touchDebugOverlay) {
                                        debugTouchDots.add(Offset(nx, ny))
                                        while (debugTouchDots.size > 16) debugTouchDots.removeAt(0)
                                    }

                                    when (toolNow) {
                                        EditorTool.LASER_POINTER -> {
                                            val active = activeGestureLaserStroke
                                                ?: (laserStrokes.lastOrNull() ?: LaserStroke().also { laserStrokes.add(it) })
                                                    .also { activeGestureLaserStroke = it }
                                            val nowMs = System.currentTimeMillis()
                                            ch.historical.forEach { hist ->
                                                val hSnapped = applyToolSnaps(toRawNorm(hist.position), updateLiveHud = false)
                                                val prevH = active.points.lastOrNull()?.pos
                                                if (prevH == null || hypot(hSnapped.x - prevH.x, hSnapped.y - prevH.y) > zoomScaledStep) {
                                                    active.points.add(LaserPoint(hSnapped, nowMs))
                                                    while (active.points.size > 80) active.points.removeAt(0)
                                                }
                                            }
                                            val prev = active.points.lastOrNull()?.pos
                                            if (prev == null || hypot(nx - prev.x, ny - prev.y) > zoomScaledStep) {
                                                active.points.add(LaserPoint(Offset(nx, ny), nowMs))
                                                while (active.points.size > 80) active.points.removeAt(0)
                                            } else {
                                                active.points[active.points.lastIndex] = LaserPoint(Offset(nx, ny), nowMs)
                                            }
                                            laserHasActive = true
                                        }

                                        EditorTool.PEN -> {
                                            val smoothEnabled = settingsNow.handwritingSmoothing
                                            var changed = false
                                            ch.historical.forEach { hist ->
                                                val hSnapped = applyToolSnaps(toRawNorm(hist.position), updateLiveHud = false)
                                                val prevH = mutableActivePoints.lastOrNull()
                                                if (prevH == null || hypot(hSnapped.x - prevH.x, hSnapped.y - prevH.y) > zoomScaledStep) {
                                                    mutableActivePoints.add(StrokePoint(hSnapped.x, hSnapped.y, pressure, 0f))
                                                    changed = true
                                                }
                                            }
                                            val prev = mutableActivePoints.lastOrNull()
                                            val pt = StrokePoint(nx, ny, pressure, 0f)
                                            if (prev == null || hypot(pt.x - prev.x, pt.y - prev.y) > zoomScaledStep) {
                                                mutableActivePoints.add(pt)
                                                changed = true
                                            }
                                            if (changed) {
                                                isLiveStrokeActive = true
                                                activeStrokeTick++
                                                if (curTrackLiveStroke && mutableActivePoints.isNotEmpty()) {
                                                    curOnPageInteraction?.invoke(pageIndex)
                                                    curOnLiveStrokeChanged?.invoke(
                                                        pageIndex,
                                                        PageAnnotation(
                                                            id = "live_stroke",
                                                            pageIndex = pageIndex,
                                                            type = AnnotationType.INK_STROKE,
                                                            colorArgb = curActiveColor,
                                                            strokeWidth = curStrokeWidth,
                                                            opacity = curOpacity,
                                                            penStyle = curPenStyle,
                                                            isSmooth = smoothEnabled,
                                                            points = ArrayList(mutableActivePoints)
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        EditorTool.HIGHLIGHTER -> {
                                            if (hlMode == HighlighterMode.TEXT_HIGHLIGHT && spans.isNotEmpty()) {
                                                val s = textHighlightStart ?: Offset(nx, ny)
                                                val snapped = computeSnappedTextLines(spans, s.x, s.y, nx, ny)
                                                textHighlightPreviewLines = snapped.ifEmpty {
                                                    listOf(StrokePoint(s.x, s.y) to StrokePoint(nx, s.y))
                                                }
                                                if (curTrackLiveStroke && textHighlightPreviewLines.isNotEmpty()) {
                                                    curOnPageInteraction?.invoke(pageIndex)
                                                }
                                            } else if (hlIsLinearMode) {
                                                val anchor = mutableActivePoints.firstOrNull() ?: StrokePoint(nx, ny, pressure, 0f)
                                                val pt = StrokePoint(nx, anchor.y, pressure, 0f)
                                                mutableActivePoints.clear()
                                                mutableActivePoints.add(anchor)
                                                mutableActivePoints.add(pt)
                                                isLiveStrokeActive = true
                                                activeStrokeTick++
                                                if (curTrackLiveStroke) {
                                                    curOnPageInteraction?.invoke(pageIndex)
                                                    curOnLiveStrokeChanged?.invoke(
                                                        pageIndex,
                                                        PageAnnotation(
                                                            id = "live_hl",
                                                            pageIndex = pageIndex,
                                                            type = AnnotationType.HIGHLIGHTER,
                                                            colorArgb = curActiveColor,
                                                            strokeWidth = curStrokeWidth,
                                                            opacity = curOpacity,
                                                            highlighterMode = hlMode,
                                                            highlighterWaveAmplitude = curHlWaveAmp,
                                                            points = ArrayList(mutableActivePoints)
                                                        )
                                                    )
                                                }
                                            } else {
                                                var changed = false
                                                ch.historical.forEach { hist ->
                                                    val hSnapped = applyToolSnaps(toRawNorm(hist.position), updateLiveHud = false)
                                                    val prevH = mutableActivePoints.lastOrNull()
                                                    if (prevH == null || hypot(hSnapped.x - prevH.x, hSnapped.y - prevH.y) > zoomScaledStep) {
                                                        mutableActivePoints.add(StrokePoint(hSnapped.x, hSnapped.y, pressure, 0f))
                                                        changed = true
                                                    }
                                                }
                                                val prev = mutableActivePoints.lastOrNull()
                                                val pt = StrokePoint(nx, ny, pressure, 0f)
                                                if (prev == null || hypot(pt.x - prev.x, pt.y - prev.y) > zoomScaledStep) {
                                                    mutableActivePoints.add(pt)
                                                    changed = true
                                                }
                                                if (changed) {
                                                    isLiveStrokeActive = true
                                                    activeStrokeTick++
                                                    if (curTrackLiveStroke && mutableActivePoints.isNotEmpty()) {
                                                        curOnPageInteraction?.invoke(pageIndex)
                                                        curOnLiveStrokeChanged?.invoke(
                                                            pageIndex,
                                                            PageAnnotation(
                                                                id = "live_hl",
                                                                pageIndex = pageIndex,
                                                                type = AnnotationType.HIGHLIGHTER,
                                                                colorArgb = curActiveColor,
                                                                strokeWidth = curStrokeWidth,
                                                                opacity = curOpacity,
                                                                highlighterMode = hlMode,
                                                                highlighterWaveAmplitude = curHlWaveAmp,
                                                                points = ArrayList(mutableActivePoints)
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        EditorTool.ERASER, EditorTool.ERASER_STROKE, EditorTool.ERASER_PIXEL -> {
                                            eraserCursorNorm = Offset(nx, ny)
                                            if (usePixelEraser) {
                                                val prev = lastPixelEraseNorm
                                                if (prev != null) {
                                                    val stepDist = (eraserRadiusNorm * 0.45f).coerceAtLeast(0.002f)
                                                    val dist = hypot(nx - prev.x, ny - prev.y)
                                                    val steps = (dist / stepDist).toInt().coerceIn(1, 24)
                                                    for (sIdx in 1..steps) {
                                                        val frac = sIdx.toFloat() / steps.toFloat()
                                                        onPixelEraseAt(prev.x + (nx - prev.x) * frac, prev.y + (ny - prev.y) * frac, eraserRadiusNorm, curPageAspect)
                                                    }
                                                } else {
                                                    onPixelEraseAt(nx, ny, eraserRadiusNorm, curPageAspect)
                                                }
                                                lastPixelEraseNorm = Offset(nx, ny)
                                            } else {
                                                val hits = findAnnotationsNearPoint(
                                                    anns = curPageAnns, nx = nx, ny = ny, radius = eraserRadiusNorm,
                                                    cWidth = cWidth, cHeight = cHeight,
                                                    erasePen = curErasePen, eraseHighlighter = curEraseHighlighter, eraseShape = curEraseShape,
                                                    eraseText = curEraseText, eraseOther = curEraseOther, eraseImage = curEraseImage,
                                                    eraseSticker = curEraseSticker, eraseStickyNote = curEraseStickyNote, eraseLink = curEraseLink,
                                                    eraseStamp = curEraseStamp, eraseSignature = curEraseSignature
                                                )
                                                if (hits.isNotEmpty()) onEraseByIds(hits)
                                            }
                                        }

                                        EditorTool.SHAPE -> {
                                            if (curShapeAutoMode) {
                                                val prev = mutableActivePoints.lastOrNull()
                                                val pt = StrokePoint(nx, ny)
                                                if (prev == null || hypot(pt.x - prev.x, pt.y - prev.y) > zoomScaledStep) {
                                                    mutableActivePoints.add(pt)
                                                    isLiveStrokeActive = true
                                                    activeStrokeTick++
                                                }
                                            } else {
                                                val s = shapeStart ?: Offset(nx, ny)
                                                shapeEnd = computeConstrainedShapeEnd(s, Offset(nx, ny), curShapeKind, cWidth, cHeight)
                                            }
                                        }

                                        EditorTool.SELECT, EditorTool.LASSO_SELECT, EditorTool.RECT_SELECT, EditorTool.STROKE_SELECT -> {
                                            if (hypot(nx - gestureStartNorm.x, ny - gestureStartNorm.y) > 0.008f) {
                                                selectPointerMoved = true
                                            }
                                            when (selectDragMode) {
                                                SelectDragMode.MOVE -> {
                                                    val dx = nx - gestureStartNorm.x
                                                    val dy = ny - gestureStartNorm.y
                                                    if (!didBeginSelectionUndo && hypot(dx, dy) > 0.006f && initialSelectionSnapshot.isNotEmpty()) {
                                                        onBeginSelectionUndo()
                                                        didBeginSelectionUndo = true
                                                    }
                                                    if (didBeginSelectionUndo && initialSelectionSnapshot.isNotEmpty()) {
                                                        val (rawCdx, rawCdy) = clampDeltaToPage(initialCombinedBounds, dx, dy)
                                                        val bounds = initialCombinedBounds
                                                        val (finalCdx, finalCdy) = if (bounds != null) {
                                                            val origCx = (bounds.left + bounds.right) * 0.5f
                                                            val origCy = (bounds.top + bounds.bottom) * 0.5f
                                                            val curCx = origCx + rawCdx
                                                            val curCy = origCy + rawCdy
                                                            val snapThresh = 0.015f / curZoomScale.coerceAtLeast(1f)
                                                            val hitX = abs(curCx - 0.5f) <= snapThresh
                                                            val hitY = abs(curCy - 0.5f) <= snapThresh
                                                            snapCenterX = hitX
                                                            snapCenterY = hitY
                                                            if ((hitX && !lastSnapCenterX) || (hitY && !lastSnapCenterY)) {
                                                                try { hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } catch (_: Throwable) { }
                                                            }
                                                            lastSnapCenterX = hitX
                                                            lastSnapCenterY = hitY
                                                            val snappedDx = if (hitX) 0.5f - origCx else rawCdx
                                                            val snappedDy = if (hitY) 0.5f - origCy else rawCdy
                                                            clampDeltaToPage(bounds, snappedDx, snappedDy)
                                                        } else {
                                                            snapCenterX = false
                                                            snapCenterY = false
                                                            lastSnapCenterX = false
                                                            lastSnapCenterY = false
                                                            rawCdx to rawCdy
                                                        }
                                                        val updates = initialSelectionSnapshot.mapValues { (_, orig) ->
                                                            translateAnnotation(orig, finalCdx, finalCdy)
                                                        }
                                                        onUpdateAnnotationsLive(updates)
                                                    }
                                                }
                                                SelectDragMode.RESIZE_TL, SelectDragMode.RESIZE_TR,
                                                SelectDragMode.RESIZE_BL, SelectDragMode.RESIZE_BR,
                                                SelectDragMode.RESIZE_T, SelectDragMode.RESIZE_B,
                                                SelectDragMode.RESIZE_L, SelectDragMode.RESIZE_R -> {
                                                    val origBox = initialCombinedBounds
                                                    if (origBox != null && initialSelectionSnapshot.isNotEmpty()) {
                                                        val singleOrig = initialSelectionSnapshot.values.singleOrNull()
                                                        val updates = if (singleOrig != null && singleOrig.rotationDeg != 0f &&
                                                            (singleOrig.points.isEmpty() || singleOrig.type == AnnotationType.SIGNATURE)
                                                        ) {
                                                            resizeSingleRotatedAnnotation(singleOrig, origBox, selectDragMode, nx, ny, cWidth, cHeight)
                                                        } else {
                                                            resizeAnnotationsMap(initialSelectionSnapshot, origBox, selectDragMode, nx, ny)
                                                        }
                                                        onUpdateAnnotationsLive(updates)
                                                    }
                                                }
                                                SelectDragMode.ROTATE -> {
                                                    val origBox = initialCombinedBounds
                                                    if (origBox != null && initialSelectionSnapshot.isNotEmpty()) {
                                                        val cx = (origBox.left + origBox.right) / 2f
                                                        val cy = (origBox.top + origBox.bottom) / 2f
                                                        val curAngle = atan2((ny - cy) * cHeight, (nx - cx) * cWidth)
                                                        val rawDeltaDeg = Math.toDegrees((curAngle - initialRotateAngleRad).toDouble()).toFloat()
                                                        val snapResult = computeRotationSnap(rotateBaseStartDeg, rawDeltaDeg)
                                                        val effectiveDeltaDeg = snapResult.effectiveDeltaDeg
                                                        val effectiveDeltaRad = Math.toRadians(effectiveDeltaDeg.toDouble()).toFloat()
                                                        activeRotateDeg = snapResult.displayAngleDeg
                                                        snappedRotateAxis = snapResult.snappedAxisDeg
                                                        if (snapResult.snappedAxisDeg != null && snapResult.snappedAxisDeg != lastSnapHapticAxis) {
                                                            try { hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } catch (_: Throwable) { }
                                                        }
                                                        lastSnapHapticAxis = snapResult.snappedAxisDeg
                                                        val exactSingleSnapAxis = if (initialSelectionSnapshot.size == 1) snapResult.snappedAxisDeg else null
                                                        val updates = initialSelectionSnapshot.mapValues { (_, orig) ->
                                                            rotateAnnotationAround(orig, cx, cy, effectiveDeltaRad, effectiveDeltaDeg, cWidth, cHeight, exactSingleSnapAxis)
                                                        }
                                                        onUpdateAnnotationsLive(updates)
                                                    }
                                                }
                                                SelectDragMode.LASSO_DRAW -> {
                                                    val last = lassoPoints.lastOrNull()
                                                    if (last == null || hypot(nx - last.x, ny - last.y) > (0.004f / curZoomScale.coerceAtLeast(1f))) {
                                                        lassoPoints = lassoPoints + Offset(nx, ny)
                                                    }
                                                }
                                                SelectDragMode.STROKE_DRAW -> {
                                                    val last = strokeSelectPoints.lastOrNull()
                                                    if (last == null || hypot(nx - last.x, ny - last.y) > (0.003f / curZoomScale.coerceAtLeast(1f))) {
                                                        strokeSelectPoints = strokeSelectPoints + Offset(nx, ny)
                                                    }
                                                }
                                                SelectDragMode.RECT_DRAW -> {
                                                    rectSelectEnd = Offset(nx, ny)
                                                }
                                                SelectDragMode.NONE -> Unit
                                            }
                                        }
                                        else -> Unit
                                    }
                                }

                                // UP / COMMIT
                                longPressCancelled = true
                                longPressOriginNorm = null

                                if (!blockedUntilAllUp) {
                                    var handledTapDoubleTap = false
                                    if (awaitingFingerCommit) {
                                        awaitingFingerCommit = false
                                        if (upNormally && pendingPinTapCandidate == null) {
                                            handledTapDoubleTap = initToolAtDown(allowDoubleTapDialog = true)
                                        }
                                    }

                                    val snappedUp = applyToolSnaps(toRawNorm(lastPos))
                                    val nxUp = snappedUp.x
                                    val nyUp = snappedUp.y

                                    val cand = pendingPinTapCandidate
                                    if (handledTapDoubleTap) {
                                        activeGestureLaserStroke = null
                                    } else if (cand != null) {
                                        pendingPinTapCandidate = null
                                        clearActiveStroke()
                                        if (curTrackLiveStroke) curOnLiveStrokeChanged?.invoke(pageIndex, null)
                                        if (upNormally) {
                                            curOnPageInteraction?.invoke(pageIndex)
                                            when (cand.type) {
                                                AnnotationType.STICKY_NOTE -> onTapPlaceStickyNote(cand.left, cand.top, cand)
                                                AnnotationType.INTERNAL_LINK -> onTapInternalLink(cand.left, cand.top, cand)
                                                AnnotationType.VOICE_NOTE -> onTapVoiceNote(cand.left, cand.top, cand)
                                                else -> Unit
                                            }
                                        }
                                    } else {
                                        activeGestureLaserStroke = null
                                        when (toolNow) {
                                            EditorTool.PEN -> {
                                                val raw = ArrayList(mutableActivePoints)
                                                if (raw.size == 1 && hypot(nxUp - raw[0].x, nyUp - raw[0].y) > (zoomScaledStep * 0.35f)) {
                                                    raw.add(StrokePoint(nxUp, nyUp, downPressure, 0f))
                                                }
                                                clearActiveStroke()
                                                if (curTrackLiveStroke) curOnLiveStrokeChanged?.invoke(pageIndex, null)
                                                if (upNormally && raw.isNotEmpty()) {
                                                    curOnPageInteraction?.invoke(pageIndex)
                                                    val handledScribble = if (settingsNow.scribbleToErase && raw.size >= 4 && isScribbleEraseGesture(raw)) {
                                                        val hitIds = findIntersectingAnnotations(curPageAnns, raw)
                                                        if (hitIds.isNotEmpty()) {
                                                            onEraseByIds(hitIds)
                                                            true
                                                        } else false
                                                    } else false
                                                    if (!handledScribble) {
                                                        val smoothEnabled = settingsNow.handwritingSmoothing
                                                        val finalPoints = if (smoothEnabled) smoothStrokePoints(raw) else raw
                                                        onAddAnnotation(
                                                            PageAnnotation(
                                                                id = UUID.randomUUID().toString(),
                                                                pageIndex = pageIndex,
                                                                type = AnnotationType.INK_STROKE,
                                                                colorArgb = curActiveColor,
                                                                strokeWidth = curStrokeWidth,
                                                                opacity = curOpacity,
                                                                penStyle = curPenStyle,
                                                                isSmooth = smoothEnabled,
                                                                points = finalPoints
                                                            )
                                                        )
                                                    }
                                                }
                                            }

                                            EditorTool.HIGHLIGHTER -> {
                                                if (hlMode == HighlighterMode.TEXT_HIGHLIGHT && spans.isNotEmpty()) {
                                                    val lines = textHighlightPreviewLines
                                                    textHighlightStart = null
                                                    textHighlightPreviewLines = emptyList()
                                                    if (upNormally) {
                                                        val committedLines = lines.filter { (p1, p2) -> abs(p2.x - p1.x) > 0.002f }
                                                        if (committedLines.isNotEmpty()) {
                                                            committedLines.forEach { (p1, p2) ->
                                                                curOnPageInteraction?.invoke(pageIndex)
                                                                onAddAnnotation(
                                                                    PageAnnotation(
                                                                        id = UUID.randomUUID().toString(),
                                                                        pageIndex = pageIndex,
                                                                        type = AnnotationType.HIGHLIGHTER,
                                                                        colorArgb = curActiveColor,
                                                                        strokeWidth = curStrokeWidth,
                                                                        opacity = curOpacity,
                                                                        highlighterMode = HighlighterMode.TEXT_HIGHLIGHT,
                                                                        points = listOf(p1, p2)
                                                                    )
                                                                )
                                                            }
                                                        } else {
                                                            curOnPageInteraction?.invoke(pageIndex)
                                                            onAddAnnotation(
                                                                PageAnnotation(
                                                                    id = UUID.randomUUID().toString(),
                                                                    pageIndex = pageIndex,
                                                                    type = AnnotationType.HIGHLIGHTER,
                                                                    colorArgb = curActiveColor,
                                                                    strokeWidth = curStrokeWidth,
                                                                    opacity = curOpacity,
                                                                    highlighterMode = HighlighterMode.TEXT_HIGHLIGHT,
                                                                    points = listOf(StrokePoint(nxUp, nyUp, downPressure, 0f))
                                                                )
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    val raw = ArrayList(mutableActivePoints)
                                                    if (raw.size == 1 && hypot(nxUp - raw[0].x, nyUp - raw[0].y) > (zoomScaledStep * 0.35f)) {
                                                        val endY = if (hlIsLinearMode) raw[0].y else nyUp
                                                        raw.add(StrokePoint(nxUp, endY, downPressure, 0f))
                                                    }
                                                    clearActiveStroke()
                                                    if (curTrackLiveStroke) curOnLiveStrokeChanged?.invoke(pageIndex, null)
                                                    if (upNormally && raw.isNotEmpty()) {
                                                        curOnPageInteraction?.invoke(pageIndex)
                                                        onAddAnnotation(
                                                            PageAnnotation(
                                                                id = UUID.randomUUID().toString(),
                                                                pageIndex = pageIndex,
                                                                type = AnnotationType.HIGHLIGHTER,
                                                                colorArgb = curActiveColor,
                                                                strokeWidth = curStrokeWidth,
                                                                opacity = curOpacity,
                                                                highlighterMode = hlMode,
                                                                highlighterWaveAmplitude = curHlWaveAmp,
                                                                points = raw
                                                            )
                                                        )
                                                    }
                                                }
                                            }

                                            EditorTool.ERASER, EditorTool.ERASER_STROKE, EditorTool.ERASER_PIXEL -> {
                                                eraserCursorNorm = null
                                                lastPixelEraseNorm = null
                                            }

                                            EditorTool.SHAPE -> {
                                                if (curShapeAutoMode) {
                                                    val raw = ArrayList(mutableActivePoints)
                                                    clearActiveStroke()
                                                    if (raw.size >= 4) {
                                                        recognizeAutoShapeGeometric(
                                                            pts = raw, cWidth = cWidth, cHeight = cHeight,
                                                            colorArgb = curActiveColor, fillColorArgb = curFillColor,
                                                            fillOpacity = curShapeFillOpacity, strokeWidth = curStrokeWidth,
                                                            opacity = curOpacity, dashStyle = curDashStyle, pageIndex = pageIndex,
                                                            showCenter = curShapeShowCenter, showIncircle = curShapeShowIncircle, showCircum = curShapeShowCircum
                                                        )?.let { onAddAnnotation(it) }
                                                    }
                                                } else {
                                                    val s = shapeStart
                                                    val rawEnd = shapeEnd
                                                    shapeStart = null
                                                    shapeEnd = null
                                                    if (s != null && rawEnd != null) {
                                                        val e = computeConstrainedShapeEnd(s, rawEnd, curShapeKind, cWidth, cHeight)
                                                        if (hypot(e.x - s.x, e.y - s.y) > 0.015f) {
                                                            val isLinear = curShapeKind == ShapeKind.LINE ||
                                                                curShapeKind == ShapeKind.ARROW ||
                                                                curShapeKind == ShapeKind.DOUBLE_ARROW ||
                                                                curShapeKind == ShapeKind.CURVED_LINE
                                                            val leftVal = if (isLinear) s.x else min(s.x, e.x)
                                                            val topVal = if (isLinear) s.y else min(s.y, e.y)
                                                            val rightVal = if (isLinear) e.x else max(s.x, e.x)
                                                            val bottomVal = if (isLinear) e.y else max(s.y, e.y)
                                                            onAddAnnotation(
                                                                PageAnnotation(
                                                                    id = UUID.randomUUID().toString(),
                                                                    pageIndex = pageIndex,
                                                                    type = AnnotationType.SHAPE,
                                                                    colorArgb = curActiveColor,
                                                                    fillColorArgb = curFillColor,
                                                                    fillOpacity = curShapeFillOpacity,
                                                                    strokeWidth = curStrokeWidth,
                                                                    opacity = curOpacity,
                                                                    left = leftVal, top = topVal, right = rightVal, bottom = bottomVal,
                                                                    shapeKind = curShapeKind, dashStyle = curDashStyle,
                                                                    showCenterPoint = curShapeShowCenter && ShapeGeometryRules.supportsCenterPoint(curShapeKind),
                                                                    showIncircle = curShapeShowIncircle && ShapeGeometryRules.supportsIncircle(
                                                                        curShapeKind, abs(rightVal - leftVal), abs(bottomVal - topVal), curPageAspect
                                                                    ),
                                                                    showCircumcircle = curShapeShowCircum && ShapeGeometryRules.supportsCircumcircle(curShapeKind)
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            EditorTool.SELECT, EditorTool.LASSO_SELECT, EditorTool.RECT_SELECT, EditorTool.STROKE_SELECT -> {
                                                val curPage = curPageAnns
                                                when (selectDragMode) {
                                                    SelectDragMode.MOVE -> {
                                                        val tappedPin = activeSinglePinCandidate
                                                        if (upNormally && !selectPointerMoved && tappedPin != null) {
                                                            curOnPageInteraction?.invoke(pageIndex)
                                                            when (tappedPin.type) {
                                                                AnnotationType.STICKY_NOTE -> onTapPlaceStickyNote(tappedPin.left, tappedPin.top, tappedPin)
                                                                AnnotationType.INTERNAL_LINK -> onTapInternalLink(tappedPin.left, tappedPin.top, tappedPin)
                                                                AnnotationType.VOICE_NOTE -> onTapVoiceNote(tappedPin.left, tappedPin.top, tappedPin)
                                                                else -> Unit
                                                            }
                                                        } else if (didBeginSelectionUndo) {
                                                            curOnPageInteraction?.invoke(pageIndex)
                                                        }
                                                    }
                                                    SelectDragMode.LASSO_DRAW -> {
                                                        val pts = lassoPoints
                                                        lassoPoints = emptyList()
                                                        if (pts.size >= 3) {
                                                            val hits = curPage.filter { doesLassoIntersectAnnotation(it, pts) }.map { it.id }.toSet()
                                                            onSelectAnnotations(expandGroups(curPage, hits))
                                                        }
                                                    }
                                                    SelectDragMode.STROKE_DRAW -> {
                                                        val pts = strokeSelectPoints
                                                        strokeSelectPoints = emptyList()
                                                        if (pts.size >= 2) {
                                                            val hits = findStrokeSelectMatches(curPage, pts, 0.018f / curZoomScale.coerceAtLeast(1f))
                                                            onSelectAnnotations(expandGroups(curPage, hits))
                                                        }
                                                    }
                                                    SelectDragMode.RECT_DRAW -> {
                                                        val s = rectSelectStart
                                                        val e = rectSelectEnd
                                                        rectSelectStart = null
                                                        rectSelectEnd = null
                                                        if (s != null && e != null) {
                                                            val minX = min(s.x, e.x); val maxX = max(s.x, e.x)
                                                            val minY = min(s.y, e.y); val maxY = max(s.y, e.y)
                                                            val hits = curPage.filter { ann ->
                                                                val b = annotationBounds(ann)
                                                                b.right >= minX && b.left <= maxX && b.bottom >= minY && b.top <= maxY
                                                            }.map { it.id }.toSet()
                                                            onSelectAnnotations(expandGroups(curPage, hits))
                                                        }
                                                    }
                                                    else -> Unit
                                                }
                                                selectDragMode = SelectDragMode.NONE
                                                isRotatingSelection = false
                                                snappedRotateAxis = null
                                                lastSnapHapticAxis = null
                                                snapCenterX = false
                                                snapCenterY = false
                                                lastSnapCenterX = false
                                                lastSnapCenterY = false
                                                initialSelectionSnapshot = emptyMap()
                                                initialCombinedBounds = null
                                                didBeginSelectionUndo = false
                                                selectPointerMoved = false
                                                activeSinglePinCandidate = null
                                            }

                                            EditorTool.EYEDROPPER -> if (upNormally) {
                                                val bmp = curPageBitmap
                                                if (pageBackground != null && pageBackground.kind != PageBackgroundKind.NONE) {
                                                    onPickColor(pageBackground.colorArgb)
                                                } else if (bmp != null && !bmp.isRecycled) {
                                                    val px = (nxUp * bmp.width).toInt().coerceIn(0, bmp.width - 1)
                                                    val py = (nyUp * bmp.height).toInt().coerceIn(0, bmp.height - 1)
                                                    onPickColor(bmp.getPixel(px, py))
                                                }
                                            }
                                            EditorTool.TEXT_BOX -> if (upNormally) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                val hit = findTappedBoxAnnotation(curPageAnns.filter { it.type == AnnotationType.TEXT_BOX }, nxUp, nyUp)
                                                onTapPlaceTextBox(nxUp, nyUp, hit)
                                            }
                                            EditorTool.STICKY_NOTE -> if (upNormally) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                val hit = findTopmostPinAt(curPageAnns.filter { it.type == AnnotationType.STICKY_NOTE }, nxUp, nyUp, cWidth, cHeight, curZoomScale, hostDensity)
                                                    ?: findTappedBoxAnnotation(curPageAnns.filter { it.type == AnnotationType.STICKY_NOTE }, nxUp, nyUp)
                                                onTapPlaceStickyNote(nxUp, nyUp, hit)
                                            }
                                            EditorTool.IMAGE -> if (upNormally) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                onTapPlaceImage(nxUp, nyUp)
                                            }
                                            EditorTool.SIGNATURE -> if (upNormally) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                onTapPlaceSignature(nxUp, nyUp)
                                            }
                                            EditorTool.STAMP -> if (upNormally) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                onTapPlaceStamp(nxUp, nyUp)
                                            }
                                            EditorTool.STICKER -> if (upNormally) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                onTapPlaceSticker(nxUp, nyUp)
                                            }
                                            EditorTool.INTERNAL_LINK -> if (upNormally) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                val hit = findTopmostPinAt(curPageAnns.filter { it.type == AnnotationType.INTERNAL_LINK }, nxUp, nyUp, cWidth, cHeight, curZoomScale, hostDensity)
                                                    ?: findTappedBoxAnnotation(curPageAnns.filter { it.type == AnnotationType.INTERNAL_LINK }, nxUp, nyUp)
                                                onTapInternalLink(nxUp, nyUp, hit)
                                            }
                                            EditorTool.VOICE_NOTE -> if (upNormally) {
                                                curOnPageInteraction?.invoke(pageIndex)
                                                val hit = findTopmostPinAt(curPageAnns.filter { it.type == AnnotationType.VOICE_NOTE }, nxUp, nyUp, cWidth, cHeight, curZoomScale, hostDensity)
                                                    ?: findTappedBoxAnnotation(curPageAnns.filter { it.type == AnnotationType.VOICE_NOTE }, nxUp, nyUp)
                                                onTapVoiceNote(nxUp, nyUp, hit)
                                            }
                                            EditorTool.FORM_FILL -> if (upNormally) {
                                                val pad = 0.008f
                                                val hitField = curPageFormFields.firstOrNull { f ->
                                                    val l = min(f.left, f.right) - pad
                                                    val r = max(f.left, f.right) + pad
                                                    val t = min(f.top, f.bottom) - pad
                                                    val b = max(f.top, f.bottom) + pad
                                                    nxUp in l..r && nyUp in t..b
                                                }
                                                if (hitField != null) {
                                                    curOnPageInteraction?.invoke(pageIndex)
                                                    curOnTapFormField?.invoke(hitField)
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            } finally {
                                blockedUntilAllUp = false
                                awaitingFingerCommit = false
                                activeGestureLaserStroke = null
                                longPressCancelled = true
                                longPressOriginNorm = null
                                activeRulerSnapStartNorm = null
                                activeRulerSnapEndNorm = null
                                activeRulerSnapCm = null
                                lastRulerHapticSnap = false
                                activeProtractorSnapDeg = null
                                activeProtractorSnapArc = false
                                lastProtractorHapticDeg = null
                                if (didStartWritingLock) {
                                    didStartWritingLock = false
                                    onWritingActiveChanged(false)
                                    hostView.parent?.requestDisallowInterceptTouchEvent(false)
                                }
                            }
                        }
                    }
            )
        }

        // 7. Floating "Paste" pill on long-press over empty canvas (#21)
        val pastePos = pastePillNorm
        if (pastePos != null && hasAnnotationClipboard && !readOnly) {
            val pillX = (pastePos.x * widthPx).roundToInt().coerceIn(48, (widthPx.toInt() - 120).coerceAtLeast(48))
            val pillY = ((pastePos.y * heightPx) - 110f).roundToInt().coerceIn(16, (heightPx.toInt() - 64).coerceAtLeast(16))
            Surface(
                onClick = {
                    curOnPasteAtPosition?.invoke(pastePos.x, pastePos.y)
                    pastePillNorm = null
                },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 6.dp,
                modifier = Modifier.offset { IntOffset(pillX - 44, pillY) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(AppIcons.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Paste", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun snapYToNearestTextLine(
    spans: List<PdfTextSpan>,
    nx: Float,
    ny: Float,
    mode: HighlighterMode
): Float? {
    if (spans.isEmpty()) return null
    val match = spans.firstOrNull { sp ->
        nx in (sp.left - 0.04f)..(sp.right + 0.04f) &&
            ny in (sp.top - 0.015f)..(sp.bottom + 0.015f)
    } ?: return null
    return when (mode) {
        HighlighterMode.UNDERLINE, HighlighterMode.SQUIGGLY, HighlighterMode.WAVE_UNDERLINE -> match.bottom.coerceIn(0f, 1f)
        else -> ((match.top + match.bottom) * 0.5f).coerceIn(0f, 1f)
    }
}

private fun computeSnappedTextLines(
    spans: List<PdfTextSpan>,
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float
): List<Pair<StrokePoint, StrokePoint>> {
    val minX = min(x1, x2) - 0.012f
    val maxX = max(x1, x2) + 0.012f
    val minY = min(y1, y2) - 0.012f
    val maxY = max(y1, y2) + 0.012f
    val matched = spans.filter { sp ->
        sp.right >= minX && sp.left <= maxX && sp.bottom >= minY && sp.top <= maxY
    }
    if (matched.isEmpty()) return emptyList()

    val lines = mutableListOf<MutableList<PdfTextSpan>>()
    for (sp in matched.sortedBy { (it.top + it.bottom) * 0.5f }) {
        val spCy = (sp.top + sp.bottom) * 0.5f
        val targetLine = lines.firstOrNull { line ->
            val lCy = line.map { (it.top + it.bottom) * 0.5f }.average().toFloat()
            abs(spCy - lCy) < 0.016f
        }
        if (targetLine != null) targetLine.add(sp) else lines.add(mutableListOf(sp))
    }

    return lines.map { line ->
        val l = line.minOf { it.left }.coerceIn(0f, 1f)
        val r = line.maxOf { it.right }.coerceIn(0f, 1f)
        val cy = line.map { (it.top + it.bottom) * 0.5f }.average().toFloat().coerceIn(0f, 1f)
        StrokePoint(l, cy) to StrokePoint(r, cy)
    }
}

private fun computeCombinedBounds(anns: List<PageAnnotation>): Rect? {
    if (anns.isEmpty()) return null
    var minL = Float.MAX_VALUE
    var minT = Float.MAX_VALUE
    var maxR = -Float.MAX_VALUE
    var maxB = -Float.MAX_VALUE
    anns.forEach { ann ->
        val b = annotationBounds(ann)
        minL = min(minL, b.left)
        minT = min(minT, b.top)
        maxR = max(maxR, b.right)
        maxB = max(maxB, b.bottom)
    }
    return Rect(minL, minT, max(minL + 0.015f, maxR), max(minT + 0.015f, maxB))
}

private fun expandGroups(pageAnns: List<PageAnnotation>, ids: Set<String>): Set<String> {
    val groups = pageAnns.filter { it.id in ids }.mapNotNull { it.groupId }.toSet()
    if (groups.isEmpty()) return ids
    return ids + pageAnns.filter { it.groupId in groups }.map { it.id }
}

private fun clampDeltaToPage(origBounds: Rect?, dx: Float, dy: Float): Pair<Float, Float> {
    if (origBounds == null) return dx to dy
    val minDx = -origBounds.left
    val maxDx = 1f - origBounds.right
    val minDy = -origBounds.top
    val maxDy = 1f - origBounds.bottom
    val cdx = if (minDx <= maxDx) dx.coerceIn(minDx, maxDx) else 0f
    val cdy = if (minDy <= maxDy) dy.coerceIn(minDy, maxDy) else 0f
    return cdx to cdy
}

private fun translateAnnotation(ann: PageAnnotation, dx: Float, dy: Float): PageAnnotation {
    val translatedPoints = if (ann.type == AnnotationType.SIGNATURE) {
        ann.points
    } else {
        ann.points.map { it.copy(x = (it.x + dx).coerceIn(0f, 1f), y = (it.y + dy).coerceIn(0f, 1f)) }
    }
    return ann.copy(
        left = ann.left + dx,
        right = ann.right + dx,
        top = ann.top + dy,
        bottom = ann.bottom + dy,
        points = translatedPoints
    )
}

private fun resizeAnnotationsMap(
    snapshot: Map<String, PageAnnotation>,
    origBounds: Rect,
    mode: SelectDragMode,
    nx: Float,
    ny: Float
): Map<String, PageAnnotation> {
    val origW = (origBounds.right - origBounds.left).coerceAtLeast(0.015f)
    val origH = (origBounds.bottom - origBounds.top).coerceAtLeast(0.015f)
    val isCorner = mode == SelectDragMode.RESIZE_TL ||
        mode == SelectDragMode.RESIZE_TR ||
        mode == SelectDragMode.RESIZE_BL ||
        mode == SelectDragMode.RESIZE_BR

    val anchorX: Float
    val anchorY: Float
    val sx: Float
    val sy: Float

    fun maxCornerScaleWithinPage(aX: Float, aY: Float): Float {
        var maxS = 12f
        snapshot.values.forEach { orig ->
            val b = annotationBounds(orig)
            val dxL = aX - b.left
            val dxR = b.right - aX
            val dyT = aY - b.top
            val dyB = b.bottom - aY
            if (dxL > 1e-5f) maxS = min(maxS, aX / dxL)
            if (dxR > 1e-5f) maxS = min(maxS, (1f - aX) / dxR)
            if (dyT > 1e-5f) maxS = min(maxS, aY / dyT)
            if (dyB > 1e-5f) maxS = min(maxS, (1f - aY) / dyB)
        }
        return maxS.coerceAtLeast(0.05f)
    }

    fun cornerUniformScale(aX: Float, aY: Float, dirX: Float, dirY: Float): Float {
        val vx = (nx - aX) * dirX
        val vy = (ny - aY) * dirY
        val diagSq = origW * origW + origH * origH
        val proj = if (diagSq > 1e-6f) (vx * origW + vy * origH) / diagSq else 1f
        val minScale = max(0.015f / origW, 0.015f / origH)
        val maxPageScale = maxCornerScaleWithinPage(aX, aY)
        return proj.coerceIn(minScale, maxPageScale.coerceAtLeast(minScale))
    }

    when (mode) {
        SelectDragMode.RESIZE_TL -> {
            anchorX = origBounds.right
            anchorY = origBounds.bottom
            val s = cornerUniformScale(anchorX, anchorY, -1f, -1f)
            sx = s
            sy = s
        }
        SelectDragMode.RESIZE_TR -> {
            anchorX = origBounds.left
            anchorY = origBounds.bottom
            val s = cornerUniformScale(anchorX, anchorY, 1f, -1f)
            sx = s
            sy = s
        }
        SelectDragMode.RESIZE_BL -> {
            anchorX = origBounds.right
            anchorY = origBounds.top
            val s = cornerUniformScale(anchorX, anchorY, -1f, 1f)
            sx = s
            sy = s
        }
        SelectDragMode.RESIZE_BR -> {
            anchorX = origBounds.left
            anchorY = origBounds.top
            val s = cornerUniformScale(anchorX, anchorY, 1f, 1f)
            sx = s
            sy = s
        }
        SelectDragMode.RESIZE_T -> {
            anchorX = origBounds.left
            anchorY = origBounds.bottom
            sx = 1f
            sy = ((anchorY - ny).coerceAtLeast(0.015f) / origH).coerceAtMost((anchorY / origH).coerceAtLeast(0.05f))
        }
        SelectDragMode.RESIZE_B -> {
            anchorX = origBounds.left
            anchorY = origBounds.top
            sx = 1f
            sy = ((ny - anchorY).coerceAtLeast(0.015f) / origH).coerceAtMost(((1f - anchorY) / origH).coerceAtLeast(0.05f))
        }
        SelectDragMode.RESIZE_L -> {
            anchorX = origBounds.right
            anchorY = origBounds.top
            sx = ((anchorX - nx).coerceAtLeast(0.015f) / origW).coerceAtMost((anchorX / origW).coerceAtLeast(0.05f))
            sy = 1f
        }
        SelectDragMode.RESIZE_R -> {
            anchorX = origBounds.left
            anchorY = origBounds.top
            sx = ((nx - anchorX).coerceAtLeast(0.015f) / origW).coerceAtMost(((1f - anchorX) / origW).coerceAtLeast(0.05f))
            sy = 1f
        }
        else -> {
            anchorX = origBounds.left
            anchorY = origBounds.top
            sx = 1f
            sy = 1f
        }
    }

    return snapshot.mapValues { (_, orig) ->
        fun mapX(x: Float) = (anchorX + (x - anchorX) * sx).coerceIn(0f, 1f)
        fun mapY(y: Float) = (anchorY + (y - anchorY) * sy).coerceIn(0f, 1f)
        if (orig.points.isNotEmpty() && orig.type != AnnotationType.SIGNATURE) {
            orig.copy(points = orig.points.map { it.copy(x = mapX(it.x), y = mapY(it.y)) })
        } else {
            val l = mapX(orig.left)
            val r = mapX(orig.right)
            val t = mapY(orig.top)
            val b = mapY(orig.bottom)
            orig.copy(
                left = l,
                top = t,
                right = r,
                bottom = b,
                fontSizeSp = if (orig.type == AnnotationType.TEXT_BOX && isCorner) {
                    (orig.fontSizeSp * sx).coerceIn(4f, 140f)
                } else {
                    orig.fontSizeSp
                }
            )
        }
    }
}

internal fun normalizeAngle360(deg: Float): Float {
    val m = deg % 360f
    return if (m < 0f) m + 360f else m
}

internal data class RotationSnapResult(
    val effectiveDeltaDeg: Float,
    val displayAngleDeg: Float,
    val snappedAxisDeg: Float?
)

private val QUADRANT_ROTATION_AXES = floatArrayOf(0f, 90f, 180f, 270f)

internal fun computeRotationSnap(
    baseStartDeg: Float,
    rawDeltaDeg: Float,
    snapThresholdDeg: Float = 5.5f
): RotationSnapResult {
    val rawNorm = normalizeAngle360(baseStartDeg + rawDeltaDeg)
    var bestAxis: Float? = null
    var bestSignedDiff = 0f
    var bestAbsDiff = Float.MAX_VALUE

    for (axis in QUADRANT_ROTATION_AXES) {
        var diff = (rawNorm - axis) % 360f
        if (diff >= 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        val absDiff = abs(diff)
        if (absDiff < bestAbsDiff) {
            bestAbsDiff = absDiff
            bestSignedDiff = diff
            bestAxis = axis
        }
    }

    return if (bestAxis != null && bestAbsDiff <= snapThresholdDeg) {
        RotationSnapResult(
            effectiveDeltaDeg = rawDeltaDeg - bestSignedDiff,
            displayAngleDeg = bestAxis,
            snappedAxisDeg = bestAxis
        )
    } else {
        RotationSnapResult(
            effectiveDeltaDeg = rawDeltaDeg,
            displayAngleDeg = rawNorm,
            snappedAxisDeg = null
        )
    }
}

private fun DrawScope.drawAxisChevronArrow(
    tipX: Float,
    tipY: Float,
    dirX: Float,
    dirY: Float,
    arrowLen: Float,
    arrowHalfW: Float,
    color: Color,
    strokeWidth: Float
) {
    val backX = tipX - dirX * arrowLen
    val backY = tipY - dirY * arrowLen
    val perpX = -dirY
    val perpY = dirX
    val arrowPath = Path().apply {
        moveTo(backX + perpX * arrowHalfW, backY + perpY * arrowHalfW)
        lineTo(tipX, tipY)
        lineTo(backX - perpX * arrowHalfW, backY - perpY * arrowHalfW)
    }
    drawPath(
        path = arrowPath,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun rotateAnnotationAround(
    orig: PageAnnotation,
    cx: Float,
    cy: Float,
    deltaRad: Float,
    deltaDeg: Float,
    cWidth: Float,
    cHeight: Float,
    exactSnappedDeg: Float? = null
): PageAnnotation {
    val wSafe = cWidth.coerceAtLeast(1f)
    val hSafe = cHeight.coerceAtLeast(1f)
    val c = cos(deltaRad.toDouble()).toFloat()
    val s = sin(deltaRad.toDouble()).toFloat()
    return if (orig.points.isNotEmpty() && orig.type != AnnotationType.SIGNATURE) {
        orig.copy(
            points = orig.points.map { pt ->
                val dxPx = (pt.x - cx) * wSafe
                val dyPx = (pt.y - cy) * hSafe
                val rxPx = dxPx * c - dyPx * s
                val ryPx = dxPx * s + dyPx * c
                pt.copy(
                    x = (cx + rxPx / wSafe).coerceIn(0f, 1f),
                    y = (cy + ryPx / hSafe).coerceIn(0f, 1f)
                )
            }
        )
    } else {
        val b = annotationBounds(orig)
        val itemCx = (b.left + b.right) / 2f
        val itemCy = (b.top + b.bottom) / 2f
        val dxPx = (itemCx - cx) * wSafe
        val dyPx = (itemCy - cy) * hSafe
        val rotDx = (cx + (dxPx * c - dyPx * s) / wSafe) - itemCx
        val rotDy = (cy + (dxPx * s + dyPx * c) / hSafe) - itemCy
        val nextRot = exactSnappedDeg?.let { normalizeAngle360(it) } ?: normalizeAngle360(orig.rotationDeg + deltaDeg)
        val clampedDx = rotDx.coerceIn(-min(orig.left, orig.right), 1f - max(orig.left, orig.right))
        val clampedDy = rotDy.coerceIn(-min(orig.top, orig.bottom), 1f - max(orig.top, orig.bottom))
        orig.copy(
            left = orig.left + clampedDx,
            right = orig.right + clampedDx,
            top = orig.top + clampedDy,
            bottom = orig.bottom + clampedDy,
            rotationDeg = nextRot
        )
    }
}

fun annotationBounds(ann: PageAnnotation): Rect {
    return if (ann.points.isNotEmpty() && ann.type != AnnotationType.SIGNATURE) {
        val minX = ann.points.minOf { it.x }
        val maxX = ann.points.maxOf { it.x }
        val minY = ann.points.minOf { it.y }
        val maxY = ann.points.maxOf { it.y }
        Rect(minX, minY, max(minX + 0.012f, maxX), max(minY + 0.012f, maxY))
    } else {
        val l = min(ann.left, ann.right)
        val t = min(ann.top, ann.bottom)
        val r = max(ann.left, ann.right).coerceAtLeast(l + 0.015f)
        val b = max(ann.top, ann.bottom).coerceAtLeast(t + 0.015f)
        Rect(l, t, r, b)
    }
}

private fun rotatePointNorm(
    px: Float,
    py: Float,
    cx: Float,
    cy: Float,
    deg: Float,
    cWidth: Float,
    cHeight: Float
): Offset {
    if (deg == 0f) return Offset(px, py)
    val rad = Math.toRadians(deg.toDouble())
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val dx = (px - cx) * cWidth
    val dy = (py - cy) * cHeight
    val rx = cx + (dx * cosA - dy * sinA) / cWidth.coerceAtLeast(1f)
    val ry = cy + (dx * sinA + dy * cosA) / cHeight.coerceAtLeast(1f)
    return Offset(rx, ry)
}

private fun resizeSingleRotatedAnnotation(
    orig: PageAnnotation,
    origBounds: Rect,
    mode: SelectDragMode,
    nx: Float,
    ny: Float,
    cWidth: Float,
    cHeight: Float
): Map<String, PageAnnotation> {
    val cx = (origBounds.left + origBounds.right) / 2f
    val cy = (origBounds.top + origBounds.bottom) / 2f
    val localPt = rotatePointNorm(nx, ny, cx, cy, -orig.rotationDeg, cWidth, cHeight)
    val resized = resizeAnnotationsMap(
        snapshot = mapOf(orig.id to orig),
        origBounds = origBounds,
        mode = mode,
        nx = localPt.x,
        ny = localPt.y
    )[orig.id] ?: orig

    val (oldAx, oldAy) = when (mode) {
        SelectDragMode.RESIZE_TL -> origBounds.right to origBounds.bottom
        SelectDragMode.RESIZE_TR -> origBounds.left to origBounds.bottom
        SelectDragMode.RESIZE_BL -> origBounds.right to origBounds.top
        SelectDragMode.RESIZE_BR -> origBounds.left to origBounds.top
        SelectDragMode.RESIZE_T -> ((origBounds.left + origBounds.right) / 2f) to origBounds.bottom
        SelectDragMode.RESIZE_B -> ((origBounds.left + origBounds.right) / 2f) to origBounds.top
        SelectDragMode.RESIZE_L -> origBounds.right to ((origBounds.top + origBounds.bottom) / 2f)
        SelectDragMode.RESIZE_R -> origBounds.left to ((origBounds.top + origBounds.bottom) / 2f)
        else -> return mapOf(orig.id to resized)
    }
    val newBounds = annotationBounds(resized)
    val newCx = (newBounds.left + newBounds.right) / 2f
    val newCy = (newBounds.top + newBounds.bottom) / 2f
    val (newAx, newAy) = when (mode) {
        SelectDragMode.RESIZE_TL -> newBounds.right to newBounds.bottom
        SelectDragMode.RESIZE_TR -> newBounds.left to newBounds.bottom
        SelectDragMode.RESIZE_BL -> newBounds.right to newBounds.top
        SelectDragMode.RESIZE_BR -> newBounds.left to newBounds.top
        SelectDragMode.RESIZE_T -> ((newBounds.left + newBounds.right) / 2f) to newBounds.bottom
        SelectDragMode.RESIZE_B -> ((newBounds.left + newBounds.right) / 2f) to newBounds.top
        SelectDragMode.RESIZE_L -> newBounds.right to ((newBounds.top + newBounds.bottom) / 2f)
        SelectDragMode.RESIZE_R -> newBounds.left to ((newBounds.top + newBounds.bottom) / 2f)
        else -> newBounds.left to newBounds.top
    }
    val oldAnchorScreen = rotatePointNorm(oldAx, oldAy, cx, cy, orig.rotationDeg, cWidth, cHeight)
    val newAnchorScreen = rotatePointNorm(newAx, newAy, newCx, newCy, orig.rotationDeg, cWidth, cHeight)
    val shiftX = oldAnchorScreen.x - newAnchorScreen.x
    val shiftY = oldAnchorScreen.y - newAnchorScreen.y
    val minBoxL = min(resized.left, resized.right)
    val maxBoxR = max(resized.left, resized.right)
    val minBoxT = min(resized.top, resized.bottom)
    val maxBoxB = max(resized.top, resized.bottom)
    val safeShiftX = shiftX.coerceIn(-minBoxL, 1f - maxBoxR)
    val safeShiftY = shiftY.coerceIn(-minBoxT, 1f - maxBoxB)
    val shifted = resized.copy(
        left = resized.left + safeShiftX,
        right = resized.right + safeShiftX,
        top = resized.top + safeShiftY,
        bottom = resized.bottom + safeShiftY
    )
    return mapOf(orig.id to shifted)
}

private fun findTopmostPinAt(
    anns: List<PageAnnotation>,
    nx: Float,
    ny: Float,
    cWidth: Float,
    cHeight: Float,
    zoomScale: Float,
    density: Float = 2.75f
): PageAnnotation? {
    val invZoom = 1f / zoomScale.coerceAtLeast(1f)
    val minRadiusPx = 24f * density * invZoom
    val px = nx * cWidth
    val py = ny * cHeight
    return anns
        .asSequence()
        .filter {
            it.type == AnnotationType.STICKY_NOTE ||
                it.type == AnnotationType.INTERNAL_LINK ||
                it.type == AnnotationType.VOICE_NOTE
        }
        .sortedBy { it.layerOrder }
        .lastOrNull { pin ->
            hypot(px - pin.left * cWidth, py - pin.top * cHeight) <= minRadiusPx
        }
}

private fun findTopmostAnnotationAt(
    anns: List<PageAnnotation>,
    nx: Float,
    ny: Float,
    cWidth: Float = 1000f,
    cHeight: Float = 1400f,
    zoomScale: Float = 1f,
    density: Float = 2.75f
): PageAnnotation? {
    val invZoom = 1f / zoomScale.coerceAtLeast(1f)
    val boxPad = 0.02f * invZoom
    val pinRadiusPx = 24f * density * invZoom
    val sorted = anns.sortedBy { it.layerOrder }
    return sorted.lastOrNull { ann ->
        if (ann.type == AnnotationType.STICKY_NOTE ||
            ann.type == AnnotationType.INTERNAL_LINK ||
            ann.type == AnnotationType.VOICE_NOTE
        ) {
            hypot((nx - ann.left) * cWidth, (ny - ann.top) * cHeight) <= pinRadiusPx
        } else if (ann.points.isNotEmpty() && ann.type != AnnotationType.SIGNATURE) {
            val strokeHalf = ((ann.strokeWidth / 900f) * 0.42f).coerceIn(0f, 0.02f)
            val tol = (if (ann.type == AnnotationType.HIGHLIGHTER) 0.028f else 0.018f) * invZoom + strokeHalf
            if (ann.points.size == 1) {
                hypot(ann.points[0].x - nx, ann.points[0].y - ny) <= tol
            } else {
                var hit = false
                for (i in 0 until ann.points.size - 1) {
                    if (pointToSegmentDist(nx, ny, ann.points[i].x, ann.points[i].y, ann.points[i + 1].x, ann.points[i + 1].y) <= tol) {
                        hit = true
                        break
                    }
                }
                hit
            }
        } else {
            val b = annotationBounds(ann)
            val cx = (b.left + b.right) / 2f
            val cy = (b.top + b.bottom) / 2f
            val pt = if (ann.rotationDeg != 0f) rotatePointNorm(nx, ny, cx, cy, -ann.rotationDeg, cWidth, cHeight) else Offset(nx, ny)
            pt.x in (b.left - boxPad)..(b.right + boxPad) && pt.y in (b.top - boxPad)..(b.bottom + boxPad)
        }
    }
}

private fun pointToSegmentDist(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax
    val dy = by - ay
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 1e-7f) return hypot(px - ax, py - ay)
    val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (ax + t * dx), py - (ay + t * dy))
}

private fun isPointInPolygon(px: Float, py: Float, poly: List<Offset>): Boolean {
    var inside = false
    var j = poly.size - 1
    for (i in poly.indices) {
        val xi = poly[i].x; val yi = poly[i].y
        val xj = poly[j].x; val yj = poly[j].y
        val intersect = ((yi > py) != (yj > py)) &&
            (px < (xj - xi) * (py - yi) / ((yj - yi).takeIf { abs(it) > 1e-6f } ?: 1e-6f) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

private fun resolveNightInkColorArgb(argb: Int, nightMode: Boolean): Int {
    if (!nightMode) return argb
    val a = (argb ushr 24) and 0xFF
    if (a == 0) return argb
    val lum = android.graphics.Color.luminance(argb)
    return if (lum < 0.14f) (a shl 24) or 0x00F1F5F9 else argb
}

private fun segmentsIntersect(
    ax: Float, ay: Float, bx: Float, by: Float,
    cx: Float, cy: Float, dx: Float, dy: Float
): Boolean {
    fun ccw(p1x: Float, p1y: Float, p2x: Float, p2y: Float, p3x: Float, p3y: Float): Float =
        (p3y - p1y) * (p2x - p1x) - (p2y - p1y) * (p3x - p1x)
    val d1 = ccw(cx, cy, dx, dy, ax, ay)
    val d2 = ccw(cx, cy, dx, dy, bx, by)
    val d3 = ccw(ax, ay, bx, by, cx, cy)
    val d4 = ccw(ax, ay, bx, by, dx, dy)
    if (((d1 > 0f && d2 < 0f) || (d1 < 0f && d2 > 0f)) &&
        ((d3 > 0f && d4 < 0f) || (d3 < 0f && d4 > 0f))
    ) return true
    return false
}

private fun doesLassoIntersectAnnotation(ann: PageAnnotation, poly: List<Offset>): Boolean {
    if (poly.size < 3) return false
    val b = annotationBounds(ann)
    val cx = (b.left + b.right) * 0.5f
    val cy = (b.top + b.bottom) * 0.5f
    if (isPointInPolygon(cx, cy, poly)) return true
    if (ann.points.any { isPointInPolygon(it.x, it.y, poly) }) return true
    if (poly.any { it.x in b.left..b.right && it.y in b.top..b.bottom }) return true

    val pMinX = poly.minOf { it.x }
    val pMaxX = poly.maxOf { it.x }
    val pMinY = poly.minOf { it.y }
    val pMaxY = poly.maxOf { it.y }
    if (b.right < pMinX || b.left > pMaxX || b.bottom < pMinY || b.top > pMaxY) return false

    if (ann.points.size >= 2) {
        for (i in 0 until ann.points.lastIndex) {
            val ax = ann.points[i].x; val ay = ann.points[i].y
            val bx = ann.points[i + 1].x; val by = ann.points[i + 1].y
            for (k in poly.indices) {
                val p1 = poly[k]
                val p2 = poly[(k + 1) % poly.size]
                if (segmentsIntersect(ax, ay, bx, by, p1.x, p1.y, p2.x, p2.y)) return true
            }
        }
    } else {
        val corners = arrayOf(
            Offset(b.left, b.top),
            Offset(b.right, b.top),
            Offset(b.right, b.bottom),
            Offset(b.left, b.bottom)
        )
        for (e in 0 until 4) {
            val e1 = corners[e]
            val e2 = corners[(e + 1) % 4]
            for (k in poly.indices) {
                val p1 = poly[k]
                val p2 = poly[(k + 1) % poly.size]
                if (segmentsIntersect(e1.x, e1.y, e2.x, e2.y, p1.x, p1.y, p2.x, p2.y)) return true
            }
        }
    }
    return false
}

internal fun DrawScope.drawSingleAnnotation(
    ann: PageAnnotation,
    textMeasurer: TextMeasurer,
    nightMode: Boolean = false,
    imageBitmapProvider: ((String) -> Bitmap?)? = null,
    zoomScale: Float = 1f
) {
    val w = size.width
    val h = size.height
    val safeOpacity = ann.opacity.coerceIn(0f, 1f)
    if (safeOpacity <= 0.005f) return
    val effectiveArgb = resolveNightInkColorArgb(ann.colorArgb, nightMode)
    val baseColor = Color(effectiveArgb).copy(alpha = safeOpacity)
    val pxStroke = ann.strokeWidth * (w / 420f)
    val safeZoom = zoomScale.coerceAtLeast(1f)

    when (ann.type) {
        AnnotationType.INK_STROKE -> {
            val isLivePreview = ann.id == "preview" || ann.id.startsWith("live_")
            val minCanvasDist = (if (isLivePreview) 0.55f / safeZoom else 0.45f / safeZoom).coerceIn(0.02f, 0.90f)
            val cacheKey = if (!isLivePreview) {
                StrokeGeomCacheKey(
                    id = ann.id,
                    pointsRefHash = System.identityHashCode(ann.points),
                    pointCount = ann.points.size,
                    penStyleOrdinal = ann.penStyle.ordinal,
                    isSmooth = ann.isSmooth,
                    pxStrokeBucket = (pxStroke * 10f).roundToInt(),
                    wInt = w.roundToInt(),
                    hInt = h.roundToInt(),
                    zoomBucket = safeZoom.roundToInt().coerceIn(1, 15)
                )
            } else null
            val cached = cacheKey?.let { CommittedStrokeGeomCache.get(it) }

            val ptsCount = ann.points.size
            if (ptsCount == 1) {
                val nc = drawContext.canvas.nativeCanvas
                val cx = ann.points[0].x * w
                val cy = ann.points[0].y * h
                val minVisR = (1.15f / safeZoom).coerceIn(0.25f, 1.35f)
                when (ann.penStyle) {
                    PenStyle.CALLIGRAPHY -> {
                        val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = effectiveArgb or (0xFF shl 24)
                            alpha = (safeOpacity * 255f).roundToInt().coerceIn(0, 255)
                            style = android.graphics.Paint.Style.FILL
                        }
                        drawSweptCalligraphyRibbonOnAndroidCanvas(nc, ann.points, pxStroke.coerceAtLeast(1.8f), w, h, fillPaint, safeZoom)
                    }
                    PenStyle.MARKER -> {
                        val sub = listOf(ann.points[0])
                        val markerAlpha = (safeOpacity * 0.72f * 255f).roundToInt().coerceIn(0, 225)
                        val markPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = effectiveArgb or (0xFF shl 24)
                            alpha = markerAlpha
                            style = android.graphics.Paint.Style.FILL
                        }
                        drawSweptCalligraphyRibbonOnAndroidCanvas(
                            canvas = nc,
                            sub = sub,
                            pxStroke = pxStroke.coerceAtLeast(1.8f),
                            w = w,
                            h = h,
                            paint = markPaint,
                            zoomScale = safeZoom,
                            majorMult = 1.15f,
                            minorMult = 0.42f,
                            angleDeg = -32f
                        )
                    }
                    PenStyle.PENCIL -> {
                        val opaque = effectiveArgb or (0xFF shl 24)
                        val dotR = (pxStroke * 0.62f).coerceAtLeast(minVisR)
                        val grainScale = (w / 640f).coerceIn(0.65f, 2.8f)
                        val shaderMat = android.graphics.Matrix().apply { setScale(grainScale, grainScale) }
                        val corePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = opaque
                            alpha = (safeOpacity * 96f).roundToInt().coerceIn(0, 165)
                            style = android.graphics.Paint.Style.FILL
                        }
                        nc.drawCircle(cx, cy, dotR * 0.65f, corePaint)
                        val toothShader = PencilGrainTextureCache.shader()
                        toothShader.setLocalMatrix(shaderMat)
                        val grainPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            style = android.graphics.Paint.Style.FILL
                            shader = toothShader
                            colorFilter = PorterDuffColorFilter(opaque, PorterDuff.Mode.SRC_IN)
                            alpha = (safeOpacity * 238f).roundToInt().coerceIn(0, 245)
                        }
                        nc.drawCircle(cx, cy, dotR, grainPaint)
                    }
                    PenStyle.FOUNTAIN, PenStyle.BRUSH -> {
                        val isBrush = ann.penStyle == PenStyle.BRUSH
                        val pNorm = ann.points[0].pressure.coerceIn(0.35f, 1f)
                        val mult = if (isBrush) (0.58f + pNorm * 0.62f) else (0.54f + pNorm * 0.50f)
                        val dotR = (pxStroke * 0.5f * mult).coerceAtLeast(minVisR)
                        if (isBrush) {
                            drawCircle(Color(effectiveArgb).copy(alpha = (safeOpacity * 0.16f).coerceIn(0f, 1f)), radius = dotR * 1.18f, center = Offset(cx, cy))
                        }
                        val fillAlpha = if (isBrush) (safeOpacity * 0.94f).coerceIn(0f, 1f) else safeOpacity
                        drawCircle(Color(effectiveArgb).copy(alpha = fillAlpha), radius = dotR, center = Offset(cx, cy))
                    }
                    PenStyle.HARD_TIPPED -> {
                        val dotR = (pxStroke * 0.62f).coerceAtLeast(minVisR)
                        drawCircle(baseColor, radius = dotR, center = Offset(cx, cy))
                    }
                    PenStyle.BALLPOINT -> {
                        val dotR = (pxStroke * 0.39f).coerceAtLeast(minVisR)
                        drawCircle(Color(effectiveArgb).copy(alpha = (safeOpacity * 0.94f).coerceIn(0f, 1f)), radius = dotR, center = Offset(cx, cy))
                    }
                }
            } else if (ptsCount >= 2) {
                fun getOrBuildNativePath(): android.graphics.Path {
                    cached?.nativePath?.let { return it }
                    val clean = dedupeStrokePointsForCanvas(ann.points, w, h, minDistPx = minCanvasDist)
                    val built = if (ann.isSmooth) buildSmoothAndroidPath(clean, w, h)
                    else buildRawPrecisionAndroidPath(clean, w, h)
                    cacheKey?.let { CommittedStrokeGeomCache.put(it, CachedStrokeGeom(nativePath = built)) }
                    return built
                }

                fun getOrBuildVariableSub(isBrush: Boolean): Pair<List<StrokePoint>, FloatArray> {
                    if (cached?.subPts != null && cached.radii != null) {
                        return cached.subPts to cached.radii
                    }
                    val subMinDist = (if (isLivePreview) 0.50f / safeZoom else 0.42f / safeZoom).coerceIn(0.02f, 0.80f)
                    val clean = dedupeStrokePointsForCanvas(ann.points, w, h, minDistPx = subMinDist)
                    val steps = when {
                        isLivePreview -> 4
                        safeZoom > 3f || pxStroke < 2f -> 6
                        else -> 5
                    }
                    val rawSub = if (ann.isSmooth) subdivideSmoothPoints(clean, stepsPerSeg = steps)
                    else subdivideRawPrecisionPoints(clean, stepsPerSeg = steps)
                    val sub = dedupeStrokePointsForCanvas(rawSub, w, h, minDistPx = subMinDist)
                    val radii = computeSmoothVariableRadii(sub, pxStroke, w, h, isBrush)
                    cacheKey?.let { CommittedStrokeGeomCache.put(it, CachedStrokeGeom(subPts = sub, radii = radii)) }
                    return sub to radii
                }

                fun getOrBuildCalligraphySub(): List<StrokePoint> {
                    cached?.subPts?.let { return it }
                    val subMinDist = (if (isLivePreview) 0.50f / safeZoom else 0.42f / safeZoom).coerceIn(0.02f, 0.80f)
                    val clean = dedupeStrokePointsForCanvas(ann.points, w, h, minDistPx = subMinDist)
                    val steps = if (isLivePreview) 4 else if (safeZoom > 3f || pxStroke < 2f) 6 else 5
                    val rawSub = if (ann.isSmooth) subdivideSmoothPoints(clean, stepsPerSeg = steps)
                    else subdivideRawPrecisionPoints(clean, stepsPerSeg = steps)
                    val sub = dedupeStrokePointsForCanvas(rawSub, w, h, minDistPx = subMinDist)
                    cacheKey?.let { CommittedStrokeGeomCache.put(it, CachedStrokeGeom(subPts = sub)) }
                    return sub
                }

                val nc = drawContext.canvas.nativeCanvas
                when (ann.penStyle) {
                    PenStyle.BALLPOINT -> {
                        val nativePath = getOrBuildNativePath()
                        val ballW = (pxStroke * 0.78f).coerceAtLeast(0.25f)
                        val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = effectiveArgb or (0xFF shl 24)
                            alpha = (safeOpacity * 0.94f * 255f).roundToInt().coerceIn(0, 255)
                            style = android.graphics.Paint.Style.STROKE
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                            strokeWidth = ballW
                        }
                        nc.drawPath(nativePath, strokePaint)
                        if (ballW >= 3.2f) {
                            val corePaint = android.graphics.Paint(strokePaint).apply {
                                alpha = (safeOpacity * 0.45f * 255f).roundToInt().coerceIn(0, 255)
                                strokeWidth = ballW * 0.46f
                            }
                            nc.drawPath(nativePath, corePaint)
                        }
                    }
                    PenStyle.HARD_TIPPED -> {
                        // Architectural fineliner: bold 100% solid uniform CAD precision line
                        val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = effectiveArgb or (0xFF shl 24)
                            alpha = (safeOpacity * 255f).roundToInt().coerceIn(0, 255)
                            style = android.graphics.Paint.Style.STROKE
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                            strokeWidth = (pxStroke * 1.24f).coerceAtLeast(0.40f)
                        }
                        nc.drawPath(getOrBuildNativePath(), strokePaint)
                    }
                    PenStyle.FOUNTAIN, PenStyle.BRUSH -> {
                        val isBrush = ann.penStyle == PenStyle.BRUSH
                        val (sub, radii) = getOrBuildVariableSub(isBrush)
                        if (isBrush && pxStroke >= 2.2f) {
                            val featherRadii = FloatArray(radii.size) { radii[it] * 1.15f }
                            val featherPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                color = effectiveArgb or (0xFF shl 24)
                                alpha = (safeOpacity * 0.16f * 255f).roundToInt().coerceIn(0, 64)
                                style = android.graphics.Paint.Style.FILL
                            }
                            drawSweptRibbonOnAndroidCanvas(nc, sub, featherRadii, w, h, featherPaint, safeZoom)
                        }
                        val fillAlpha = if (isBrush) (safeOpacity * 0.94f * 255f).roundToInt().coerceIn(0, 255) else (safeOpacity * 255f).roundToInt().coerceIn(0, 255)
                        val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = effectiveArgb or (0xFF shl 24)
                            alpha = fillAlpha
                            style = android.graphics.Paint.Style.FILL
                        }
                        drawSweptRibbonOnAndroidCanvas(nc, sub, radii, w, h, fillPaint, safeZoom)
                    }
                    PenStyle.CALLIGRAPHY -> {
                        val sub = getOrBuildCalligraphySub()
                        val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = effectiveArgb or (0xFF shl 24)
                            alpha = (safeOpacity * 255f).roundToInt().coerceIn(0, 255)
                            style = android.graphics.Paint.Style.FILL
                        }
                        drawSweptCalligraphyRibbonOnAndroidCanvas(nc, sub, pxStroke, w, h, fillPaint, safeZoom)
                    }
                    PenStyle.PENCIL -> {
                        val nativePath = getOrBuildNativePath()
                        val opaque = effectiveArgb or (0xFF shl 24)
                        val pW = (pxStroke * 1.24f).coerceAtLeast(0.40f)
                        val grainScale = (w / 640f).coerceIn(0.65f, 2.8f)
                        val shaderMat = android.graphics.Matrix().apply {
                            setScale(grainScale, grainScale)
                        }
                        val toothShader = PencilGrainTextureCache.shader()
                        toothShader.setLocalMatrix(shaderMat)
                        if (pxStroke >= 2.2f) {
                            val haloPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                style = android.graphics.Paint.Style.STROKE
                                strokeCap = android.graphics.Paint.Cap.ROUND
                                strokeJoin = android.graphics.Paint.Join.ROUND
                                strokeWidth = pW * 1.36f
                                shader = toothShader
                                colorFilter = PorterDuffColorFilter(opaque, PorterDuff.Mode.SRC_IN)
                                alpha = (safeOpacity * 58f).roundToInt().coerceIn(0, 95)
                            }
                            nc.drawPath(nativePath, haloPaint)
                        }
                        if (pxStroke < 1.6f) {
                            val microGuide = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                style = android.graphics.Paint.Style.STROKE
                                strokeCap = android.graphics.Paint.Cap.ROUND
                                strokeJoin = android.graphics.Paint.Join.ROUND
                                strokeWidth = (pxStroke * 0.58f).coerceAtLeast(0.25f)
                                color = opaque
                                alpha = (safeOpacity * 58f).roundToInt().coerceIn(0, 128)
                            }
                            nc.drawPath(nativePath, microGuide)
                        } else {
                            val coreShader = PencilGrainTextureCache.denseShader()
                            coreShader.setLocalMatrix(shaderMat)
                            val corePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                style = android.graphics.Paint.Style.STROKE
                                strokeCap = android.graphics.Paint.Cap.ROUND
                                strokeJoin = android.graphics.Paint.Join.ROUND
                                strokeWidth = (pxStroke * 0.72f).coerceAtLeast(0.30f)
                                shader = coreShader
                                colorFilter = PorterDuffColorFilter(opaque, PorterDuff.Mode.SRC_IN)
                                alpha = (safeOpacity * 130f).roundToInt().coerceIn(0, 190)
                            }
                            nc.drawPath(nativePath, corePaint)
                        }

                        val grainPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            style = android.graphics.Paint.Style.STROKE
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                            strokeWidth = pW
                            shader = toothShader
                            colorFilter = PorterDuffColorFilter(opaque, PorterDuff.Mode.SRC_IN)
                            alpha = (safeOpacity * 238f).roundToInt().coerceIn(0, 245)
                        }
                        nc.drawPath(nativePath, grainPaint)
                    }
                    PenStyle.MARKER -> {
                        // True 32-deg chisel-tip felt marker ribbon with uniform translucent ink layer
                        val sub = getOrBuildCalligraphySub()
                        val markerAlpha = (safeOpacity * 0.72f * 255f).roundToInt().coerceIn(0, 225)
                        val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = effectiveArgb or (0xFF shl 24)
                            alpha = markerAlpha
                            style = android.graphics.Paint.Style.FILL
                        }
                        drawSweptCalligraphyRibbonOnAndroidCanvas(
                            canvas = nc,
                            sub = sub,
                            pxStroke = pxStroke,
                            w = w,
                            h = h,
                            paint = fillPaint,
                            zoomScale = safeZoom,
                            majorMult = 1.15f,
                            minorMult = 0.42f,
                            angleDeg = -32f
                        )
                    }
                }
            }
        }

        AnnotationType.HIGHLIGHTER -> {
            if (ann.points.size == 1) {
                val hlAlpha = safeOpacity.coerceIn(0f, 1f)
                val pt = Offset(ann.points[0].x * w, ann.points[0].y * h)
                val isLineMode = ann.highlighterMode == HighlighterMode.UNDERLINE ||
                    ann.highlighterMode == HighlighterMode.STRIKEOUT ||
                    ann.highlighterMode == HighlighterMode.SQUIGGLY ||
                    ann.highlighterMode == HighlighterMode.WAVE_UNDERLINE
                if (isLineMode) {
                    val lineColor = Color(effectiveArgb).copy(alpha = hlAlpha)
                    val waveStrokeW = (pxStroke * 0.28f).coerceIn(2f, 12f)
                    val halfDash = (waveStrokeW * 1.4f).coerceAtLeast(3f)
                    drawLine(lineColor, Offset(pt.x - halfDash, pt.y), Offset(pt.x + halfDash, pt.y), strokeWidth = waveStrokeW, cap = StrokeCap.Round)
                } else {
                    val hlRadius = (pxStroke.coerceAtLeast(10f) * 0.5f).coerceAtLeast(4f / safeZoom)
                    val layerPaint = Paint().apply {
                        alpha = hlAlpha
                        blendMode = if (nightMode) BlendMode.SrcOver else BlendMode.Multiply
                    }
                    drawContext.canvas.saveLayer(Rect(0f, 0f, w, h), layerPaint)
                    drawCircle(Color(effectiveArgb), radius = hlRadius, center = pt)
                    drawContext.canvas.restore()
                }
            } else if (ann.points.size >= 2) {
                val hlAlpha = safeOpacity.coerceIn(0f, 1f)
                val lineColor = Color(effectiveArgb).copy(alpha = hlAlpha)
                val waveStrokeW = (pxStroke * 0.28f).coerceIn(2f, 12f)
                when (ann.highlighterMode) {
                    HighlighterMode.UNDERLINE -> {
                        val y = ann.points.last().y * h
                        drawLine(lineColor, Offset(ann.points.first().x * w, y), Offset(ann.points.last().x * w, y), strokeWidth = waveStrokeW, cap = StrokeCap.Round)
                    }
                    HighlighterMode.STRIKEOUT -> {
                        val y = ((ann.points.first().y + ann.points.last().y) / 2f) * h
                        drawLine(lineColor, Offset(ann.points.first().x * w, y), Offset(ann.points.last().x * w, y), strokeWidth = waveStrokeW, cap = StrokeCap.Round)
                    }
                    HighlighterMode.SQUIGGLY -> {
                        val path = Path()
                        val x0 = ann.points.first().x * w
                        val x1 = ann.points.last().x * w
                        val y = ann.points.last().y * h
                        val minX = min(x0, x1); val maxX = max(x0, x1)
                        val waveAmpMult = ann.highlighterWaveAmplitude.coerceIn(0.4f, 2.5f)
                        val zigStep = (waveStrokeW * 2.2f).coerceIn(5f, 16f)
                        val zigAmp = (waveStrokeW * 0.42f * waveAmpMult).coerceIn(1.5f, 6.0f)
                        path.moveTo(minX, y)
                        var cx = minX
                        var up = true
                        while (cx < maxX) {
                            cx += zigStep
                            path.lineTo(cx.coerceAtMost(maxX), y + if (up) -zigAmp else zigAmp)
                            up = !up
                        }
                        drawPath(path, lineColor, style = Stroke(width = waveStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    HighlighterMode.WAVE_UNDERLINE -> {
                        val path = Path()
                        val x0 = ann.points.first().x * w
                        val x1 = ann.points.last().x * w
                        val y = ann.points.last().y * h
                        val minX = min(x0, x1); val maxX = max(x0, x1)
                        val span = (maxX - minX).coerceAtLeast(1f)
                        val waveAmpMult = ann.highlighterWaveAmplitude.coerceIn(0.4f, 2.5f)
                        val amp = (waveStrokeW * 0.42f * waveAmpMult).coerceIn(1.5f, 6.0f)
                        val wavelength = (waveStrokeW * 4.5f).coerceIn(12f, 36f)
                        val stepCount = (span / 3.0f).roundToInt().coerceIn(8, 320)
                        path.moveTo(minX, y)
                        for (i in 1..stepCount) {
                            val px = minX + span * (i / stepCount.toFloat())
                            val py = y + sin(((px - minX) / wavelength) * 2.0 * PI).toFloat() * amp
                            path.lineTo(px, py)
                        }
                        drawPath(path, lineColor, style = Stroke(width = waveStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    HighlighterMode.TEXT_HIGHLIGHT -> {
                        val layerPaint = Paint().apply {
                            alpha = hlAlpha
                            blendMode = if (nightMode) BlendMode.SrcOver else BlendMode.Multiply
                        }
                        drawContext.canvas.saveLayer(Rect(0f, 0f, w, h), layerPaint)
                        drawLine(
                            color = Color(effectiveArgb),
                            start = Offset(ann.points.first().x * w, ann.points.first().y * h),
                            end = Offset(ann.points.last().x * w, ann.points.last().y * h),
                            strokeWidth = pxStroke.coerceAtLeast(10f),
                            cap = StrokeCap.Round
                        )
                        drawContext.canvas.restore()
                    }
                    else -> {
                        val path = buildSmoothPath(ann.points, w, h)
                        val isStraightHl = ann.highlighterMode == HighlighterMode.STRAIGHT
                        val layerPaint = Paint().apply {
                            alpha = hlAlpha
                            blendMode = if (nightMode) BlendMode.SrcOver else BlendMode.Multiply
                        }
                        drawContext.canvas.saveLayer(Rect(0f, 0f, w, h), layerPaint)
                        drawPath(
                            path = path,
                            color = Color(effectiveArgb),
                            style = Stroke(
                                width = pxStroke.coerceAtLeast(10f),
                                cap = if (isStraightHl) StrokeCap.Square else StrokeCap.Round,
                                join = if (isStraightHl) StrokeJoin.Bevel else StrokeJoin.Round
                            )
                        )
                        drawContext.canvas.restore()
                    }
                }
            }
        }

        AnnotationType.SHAPE -> {
            val x1 = ann.left * w; val y1 = ann.top * h
            val x2 = ann.right * w; val y2 = ann.bottom * h
            val l = min(x1, x2); val t = min(y1, y2)
            val r = max(x1, x2); val b = max(y1, y2)
            val sw = (r - l).coerceAtLeast(2f); val sh = (b - t).coerceAtLeast(2f)
            val pathEffect = when (ann.dashStyle) {
                StrokeDashStyle.SOLID -> null
                StrokeDashStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(14f, 8f))
                StrokeDashStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(4f, 6f))
            }
            val stroke = Stroke(width = pxStroke, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pathEffect)
            val fill = ann.fillColorArgb?.let { Color(it).copy(alpha = (ann.opacity * ann.fillOpacity).coerceIn(0f, 1f)) }
            val midPivot = Offset((l + r) / 2f, (t + b) / 2f)

            rotate(ann.rotationDeg, pivot = midPivot) {
                scale(
                    scaleX = if (ann.flipX) -1f else 1f,
                    scaleY = if (ann.flipY) -1f else 1f,
                    pivot = midPivot
                ) {
                    when (ann.shapeKind) {
                        ShapeKind.LINE -> drawLine(baseColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = pxStroke, pathEffect = pathEffect)
                        ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW -> {
                            drawLine(baseColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = pxStroke, pathEffect = pathEffect)
                            drawArrowHead(baseColor, Offset(x1, y1), Offset(x2, y2), pxStroke)
                            if (ann.shapeKind == ShapeKind.DOUBLE_ARROW) drawArrowHead(baseColor, Offset(x2, y2), Offset(x1, y1), pxStroke)
                        }
                        ShapeKind.RECTANGLE, ShapeKind.SQUARE -> {
                            if (fill != null) drawRect(fill, Offset(l, t), Size(sw, sh))
                            drawRect(baseColor, Offset(l, t), Size(sw, sh), style = stroke)
                        }
                        ShapeKind.ROUNDED_RECT, ShapeKind.ROUNDED_SQUARE -> {
                            val cr = CornerRadius(min(sw, sh) * 0.16f)
                            if (fill != null) drawRoundRect(fill, Offset(l, t), Size(sw, sh), cr)
                            drawRoundRect(baseColor, Offset(l, t), Size(sw, sh), cr, style = stroke)
                        }
                        ShapeKind.CIRCLE, ShapeKind.OVAL -> {
                            if (fill != null) drawOval(fill, Offset(l, t), Size(sw, sh))
                            drawOval(baseColor, Offset(l, t), Size(sw, sh), style = stroke)
                        }
                        ShapeKind.TRIANGLE -> {
                            val p = Path().apply { moveTo((l + r) / 2f, t); lineTo(r, b); lineTo(l, b); close() }
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.RIGHT_TRIANGLE -> {
                            val p = Path().apply { moveTo(l, t); lineTo(r, b); lineTo(l, b); close() }
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.DIAMOND -> {
                            val cx = (l + r) / 2f; val cy = (t + b) / 2f
                            val p = Path().apply { moveTo(cx, t); lineTo(r, cy); lineTo(cx, b); lineTo(l, cy); close() }
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.RHOMBUS, ShapeKind.PARALLELOGRAM -> {
                            val shift = sw * if (ann.shapeKind == ShapeKind.RHOMBUS) 0.22f else 0.20f
                            val p = Path().apply {
                                moveTo(l + shift, t); lineTo(r, t); lineTo(r - shift, b); lineTo(l, b); close()
                            }
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.TRAPEZOID -> {
                            val inset = sw * 0.18f
                            val p = Path().apply {
                                moveTo(l + inset, t); lineTo(r - inset, t); lineTo(r, b); lineTo(l, b); close()
                            }
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.CALLOUT -> {
                            val bodyBot = t + sh * 0.78f
                            val p = Path().apply {
                                moveTo(l, t); lineTo(r, t); lineTo(r, bodyBot)
                                lineTo(l + sw * 0.45f, bodyBot)
                                lineTo(l + sw * 0.22f, b)
                                lineTo(l + sw * 0.26f, bodyBot)
                                lineTo(l, bodyBot); close()
                            }
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.PENTAGON, ShapeKind.HEXAGON, ShapeKind.OCTAGON -> {
                            val sides = when (ann.shapeKind) {
                                ShapeKind.PENTAGON -> 5
                                ShapeKind.HEXAGON -> 6
                                else -> 8
                            }
                            val startAngle = if (ann.shapeKind == ShapeKind.OCTAGON) PI / 8.0 else -PI / 2.0
                            val p = buildPolygonPath(l, t, sw, sh, sides, startAngle)
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.STAR -> {
                            val p = buildStarPath(l, t, sw, sh)
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.HEART -> {
                            val p = buildHeartPath(l, t, sw, sh)
                            if (fill != null) drawPath(p, fill)
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.CURVED_LINE -> {
                            val dx = x2 - x1
                            val dy = y2 - y1
                            val perpX = -dy * 0.25f
                            val perpY = dx * 0.25f
                            val p = Path().apply {
                                moveTo(x1, y1)
                                cubicTo(
                                    x1 + dx * 0.33f + perpX, y1 + dy * 0.33f + perpY,
                                    x1 + dx * 0.67f - perpX, y1 + dy * 0.67f - perpY,
                                    x2, y2
                                )
                            }
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.BRACKET -> {
                            val p = Path().apply {
                                moveTo(r, t); lineTo(l + sw * 0.35f, t); lineTo(l + sw * 0.35f, b); lineTo(r, b)
                            }
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.CHECKMARK -> {
                            val p = Path().apply {
                                moveTo(l + sw * 0.15f, t + sh * 0.55f)
                                lineTo(l + sw * 0.42f, t + sh * 0.85f)
                                lineTo(l + sw * 0.88f, t + sh * 0.15f)
                            }
                            drawPath(p, baseColor, style = stroke)
                        }
                        ShapeKind.CROSS -> {
                            drawLine(baseColor, Offset(l, t), Offset(r, b), strokeWidth = pxStroke, pathEffect = pathEffect)
                            drawLine(baseColor, Offset(l, b), Offset(r, t), strokeWidth = pxStroke, pathEffect = pathEffect)
                        }
                    }

                    // Geometry overlays: Center point, Incircle, Circumcircle (independent styling per element §11.5)
                    if (ann.showCenterPoint || ann.showIncircle || ann.showCircumcircle) {
                        val geom = PdfDocumentEngine.computeShapeGeometryCircles(ann.shapeKind, l, t, r, b, yUpPdf = false)
                        fun dashEffectFor(style: StrokeDashStyle): PathEffect? = when (style) {
                            StrokeDashStyle.SOLID -> null
                            StrokeDashStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                            StrokeDashStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(3f, 5f))
                        }
                        if (ann.showIncircle && geom.inRadius > 1f) {
                            val inPx = ((ann.incircleStrokeWidth ?: ann.geometryStrokeWidth ?: (ann.strokeWidth * 0.65f)) * (w / 420f)).coerceAtLeast(1.5f)
                            val inCol = Color(ann.incircleColorArgb ?: ann.geometryColorArgb ?: 0xFF0EA5E9.toInt()).copy(alpha = ann.opacity)
                            drawCircle(
                                color = inCol,
                                radius = geom.inRadius,
                                center = Offset(geom.inCenterX, geom.inCenterY),
                                style = Stroke(width = inPx, pathEffect = dashEffectFor(ann.incircleDashStyle))
                            )
                        }
                        if (ann.showCircumcircle && geom.circumRadius > 1f) {
                            val cirPx = ((ann.circumcircleStrokeWidth ?: ann.geometryStrokeWidth ?: (ann.strokeWidth * 0.65f)) * (w / 420f)).coerceAtLeast(1.5f)
                            val cirCol = Color(ann.circumcircleColorArgb ?: ann.geometryColorArgb ?: 0xFF8B5CF6.toInt()).copy(alpha = ann.opacity)
                            drawCircle(
                                color = cirCol,
                                radius = geom.circumRadius,
                                center = Offset(geom.circumCenterX, geom.circumCenterY),
                                style = Stroke(width = cirPx, pathEffect = dashEffectFor(ann.circumcircleDashStyle))
                            )
                        }
                        if (ann.showCenterPoint) {
                            val ptPx = ((ann.geometryStrokeWidth ?: (ann.strokeWidth * 0.65f)) * (w / 420f) * 1.45f).coerceAtLeast(4.5f)
                            val ptCol = Color(ann.centerPointColorArgb ?: ann.geometryColorArgb ?: 0xFFEF4444.toInt()).copy(alpha = ann.opacity)
                            drawCircle(color = ptCol, radius = ptPx, center = Offset(geom.cx, geom.cy))
                        }
                    }
                }
            }
        }

        AnnotationType.TEXT_BOX -> {
            val l = min(ann.left, ann.right) * w
            val t = min(ann.top, ann.bottom) * h
            val r = max(ann.left, ann.right) * w
            val b = max(ann.top, ann.bottom) * h
            val bw = (r - l).coerceAtLeast(14f)
            val bh = (b - t).coerceAtLeast(14f)
            rotate(ann.rotationDeg, pivot = Offset((l + r) / 2f, (t + b) / 2f)) {
                ann.boxBgColorArgb?.let {
                    drawRect(Color(it).copy(alpha = (ann.opacity * ann.boxBgOpacity).coerceIn(0f, 1f)), Offset(l, t), Size(bw, bh))
                }
                ann.boxBorderColorArgb?.let {
                    val borderPx = (ann.boxBorderWidth * (w / 420f)).coerceAtLeast(1.5f)
                    drawRect(Color(resolveNightInkColorArgb(it, nightMode)).copy(alpha = safeOpacity), Offset(l, t), Size(bw, bh), style = Stroke(width = borderPx))
                }
                val fontFam = when (ann.fontChoice) {
                    TextFontChoice.ARIAL_SANS -> FontFamily.SansSerif
                    TextFontChoice.HIND_SILIGURI -> HindSiliguriFamily
                    TextFontChoice.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
                    TextFontChoice.JETBRAINS_MONO -> JetBrainsMonoFamily
                    else -> NotoSansBengaliFamily
                }
                val targetFontPx = (ann.fontSizeSp * (w / 380f)).coerceIn(5f, 600f)
                val fontSizeSpNormalized = with(this) { targetFontPx.toSp() }
                val style = TextStyle(
                    color = baseColor,
                    background = ann.textHighlightColorArgb?.let { Color(it).copy(alpha = 0.65f) } ?: Color.Unspecified,
                    fontSize = fontSizeSpNormalized,
                    fontFamily = fontFam,
                    fontWeight = if (ann.isBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (ann.isItalic) FontStyle.Italic else FontStyle.Normal,
                    textDecoration = if (ann.isUnderline) TextDecoration.Underline else TextDecoration.None,
                    textAlign = when (ann.textAlign) {
                        TextAlignChoice.CENTER -> TextAlign.Center
                        TextAlignChoice.RIGHT -> TextAlign.End
                        TextAlignChoice.LEFT -> TextAlign.Start
                    }
                )
                if (ann.text.isNotEmpty()) {
                    val padX = (4f * (w / 1080f)).coerceIn(2f, 10f)
                    val padY = (3f * (w / 1080f)).coerceIn(1f, 8f)
                    val innerW = (bw - padX * 2f).toInt().coerceAtLeast(12)
                    clipRect(left = l, top = t, right = l + bw, bottom = t + bh) {
                        val measured = textMeasurer.measure(
                            text = ann.text,
                            style = style,
                            constraints = androidx.compose.ui.unit.Constraints(minWidth = innerW, maxWidth = innerW)
                        )
                        val innerH = (bh - padY * 2f).coerceAtLeast(1f)
                        val textTopY = when (ann.textVerticalAlign) {
                            com.example.model.TextVerticalAlign.TOP -> t + padY
                            com.example.model.TextVerticalAlign.MIDDLE -> if (measured.size.height >= innerH) t + padY else t + padY + (innerH - measured.size.height) * 0.5f
                            com.example.model.TextVerticalAlign.BOTTOM -> if (measured.size.height >= innerH) t + padY else t + bh - padY - measured.size.height
                        }
                        drawText(measured, topLeft = Offset(l + padX, textTopY))
                    }
                }
            }
        }

        AnnotationType.SIGNATURE -> {
            val l = min(ann.left, ann.right) * w
            val t = min(ann.top, ann.bottom) * h
            val bw = ((max(ann.left, ann.right) - min(ann.left, ann.right)) * w).coerceAtLeast(36f)
            val bh = ((max(ann.top, ann.bottom) - min(ann.top, ann.bottom)) * h).coerceAtLeast(20f)
            val midPivot = Offset(l + bw / 2f, t + bh / 2f)
            val safeStroke = pxStroke.coerceIn(1.5f, (min(bw, bh) * 0.34f).coerceAtLeast(2f))
            val halfPad = (safeStroke * 0.60f).coerceAtMost(min(bw, bh) * 0.22f)
            val innerL = l + halfPad
            val innerT = t + halfPad
            val innerW = (bw - halfPad * 2f).coerceAtLeast(10f)
            val innerH = (bh - halfPad * 2f).coerceAtLeast(10f)
            rotate(ann.rotationDeg, pivot = midPivot) {
                clipRect(left = l - 2f, top = t - 2f, right = l + bw + 2f, bottom = t + bh + 2f) {
                    scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, pivot = midPivot) {
                        if (ann.points.size >= 2) {
                            val minX = ann.points.minOf { it.x }
                            val maxX = ann.points.maxOf { it.x }.coerceAtLeast(minX + 0.01f)
                            val minY = ann.points.minOf { it.y }
                            val maxY = ann.points.maxOf { it.y }.coerceAtLeast(minY + 0.01f)
                            val mapped = ann.points.map { pt ->
                                StrokePoint(
                                    x = (innerL + ((pt.x - minX) / (maxX - minX)) * innerW).coerceIn(innerL, innerL + innerW),
                                    y = (innerT + ((pt.y - minY) / (maxY - minY)) * innerH).coerceIn(innerT, innerT + innerH)
                                )
                            }
                            val p = buildSmoothPath(mapped, 1f, 1f)
                            drawPath(p, baseColor, style = Stroke(width = safeStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
            }
        }

        AnnotationType.STAMP -> {
            val l = min(ann.left, ann.right) * w
            val t = min(ann.top, ann.bottom) * h
            val bw = ((max(ann.left, ann.right) - min(ann.left, ann.right)) * w).coerceAtLeast(60f)
            val bh = ((max(ann.top, ann.bottom) - min(ann.top, ann.bottom)) * h).coerceAtLeast(28f)
            val label = when (ann.stampKind) {
                StampKind.APPROVED -> "APPROVED"
                StampKind.DRAFT -> "DRAFT"
                StampKind.CONFIDENTIAL -> "CONFIDENTIAL"
                StampKind.IMPORTANT -> "IMPORTANT"
                StampKind.DATE -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
                null -> ann.text.ifBlank { "STAMP" }
            }
            val midPivot = Offset(l + bw / 2f, t + bh / 2f)
            rotate(ann.rotationDeg, pivot = midPivot) {
                scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, pivot = midPivot) {
                    val borderW = (pxStroke * 0.85f).coerceIn(1.5f, 18f)
                    drawRoundRect(baseColor.copy(alpha = (ann.opacity * 0.14f).coerceIn(0.03f, 0.35f)), Offset(l, t), Size(bw, bh), CornerRadius(10f))
                    drawRoundRect(baseColor, Offset(l, t), Size(bw, bh), CornerRadius(10f), style = Stroke(width = borderW))
                    val targetLabelPx = min(bw * 0.15f, bh * 0.48f).coerceIn(10f, 120f)
                    val labelSp = with(this) { targetLabelPx.toSp() }
                    val measured = textMeasurer.measure(
                        label,
                        TextStyle(color = baseColor, fontWeight = FontWeight.Bold, fontSize = labelSp)
                    )
                    drawText(measured, topLeft = Offset(l + (bw - measured.size.width) / 2f, t + (bh - measured.size.height) / 2f))
                }
            }
        }

        AnnotationType.STICKER -> {
            val l = min(ann.left, ann.right) * w
            val t = min(ann.top, ann.bottom) * h
            val bw = ((max(ann.left, ann.right) - min(ann.left, ann.right)) * w).coerceAtLeast(24f)
            val bh = ((max(ann.top, ann.bottom) - min(ann.top, ann.bottom)) * h).coerceAtLeast(24f)
            val midPivot = Offset(l + bw / 2f, t + bh / 2f)
            rotate(ann.rotationDeg, pivot = midPivot) {
                scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, pivot = midPivot) {
                    val textVal = ann.text.ifBlank { "★" }
                    val isWordBadge = textVal.length > 3 && !textVal.contains('\n')
                    var fontPx = if (textVal.length > 3) {
                        (min(bw, bh) * 0.34f).coerceIn(9f, 180f)
                    } else {
                        (min(bw, bh) * 0.62f).coerceIn(14f, 360f)
                    }
                    val hasTint = (ann.colorArgb ushr 24) != 0
                    val nc = drawContext.canvas.nativeCanvas
                    val alphaInt = (safeOpacity * 255f).roundToInt().coerceIn(0, 255)
                    val opaqueColor = effectiveArgb or (0xFF shl 24)
                    val textPaint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = fontPx
                        color = if (hasTint) opaqueColor else android.graphics.Color.BLACK
                        alpha = if (hasTint) 255 else alphaInt
                        isFakeBoldText = true
                    }
                    val maxSingleLineW = bw * 0.90f
                    if (isWordBadge) {
                        while (fontPx > 7f && textPaint.measureText(textVal) > maxSingleLineW) {
                            fontPx *= 0.88f
                            textPaint.textSize = fontPx
                        }
                    }
                    val availW = bw.toInt().coerceAtLeast(16)
                    val layout = StaticLayout.Builder.obtain(textVal, 0, textVal.length, textPaint, availW)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                        .setIncludePad(false)
                        .apply {
                            if (isWordBadge) setMaxLines(1)
                        }
                        .build()
                    val drawTop = t + ((bh - layout.height) / 2f).coerceAtLeast(0f)
                    if (hasTint) {
                        val layerPaint = android.graphics.Paint().apply {
                            alpha = alphaInt
                            colorFilter = PorterDuffColorFilter(opaqueColor, PorterDuff.Mode.SRC_IN)
                        }
                        val saveId = nc.saveLayer(l - 4f, t - 4f, l + bw + 4f, t + bh + 4f, layerPaint)
                        nc.translate(l, drawTop)
                        layout.draw(nc)
                        nc.restoreToCount(saveId)
                    } else {
                        nc.save()
                        nc.translate(l, drawTop)
                        layout.draw(nc)
                        nc.restore()
                    }
                }
            }
        }

        AnnotationType.IMAGE -> {
            val l = min(ann.left, ann.right) * w
            val t = min(ann.top, ann.bottom) * h
            val bw = ((max(ann.left, ann.right) - min(ann.left, ann.right)) * w).coerceAtLeast(24f)
            val bh = ((max(ann.top, ann.bottom) - min(ann.top, ann.bottom)) * h).coerceAtLeast(24f)
            val bmp = ann.mediaPath?.let { path -> imageBitmapProvider?.invoke(path) }
            val midPivot = Offset(l + bw / 2f, t + bh / 2f)
            val totalRot = ann.rotationDeg + ann.imageStraightenDeg
            rotate(totalRot, pivot = midPivot) {
                scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, pivot = midPivot) {
                    val cornerPx = (ann.imageCornerRadiusDp * (w / 420f)).coerceIn(0f, min(bw, bh) * 0.48f)
                    val borderPx = (ann.imageBorderWidthDp * (w / 420f)).coerceIn(0f, min(bw, bh) * 0.18f)
                    if (bmp != null && !bmp.isRecycled) {
                        val cl = ann.cropLeft.coerceIn(0f, 0.9f)
                        val ct = ann.cropTop.coerceIn(0f, 0.9f)
                        val cr = ann.cropRight.coerceIn(cl + 0.05f, 1f)
                        val cb = ann.cropBottom.coerceIn(ct + 0.05f, 1f)
                        val srcX = (bmp.width * cl).roundToInt().coerceIn(0, (bmp.width - 1).coerceAtLeast(0))
                        val srcY = (bmp.height * ct).roundToInt().coerceIn(0, (bmp.height - 1).coerceAtLeast(0))
                        val srcW = (bmp.width * (cr - cl)).roundToInt().coerceIn(1, (bmp.width - srcX).coerceAtLeast(1))
                        val srcH = (bmp.height * (cb - ct)).roundToInt().coerceIn(1, (bmp.height - srcY).coerceAtLeast(1))
                        val nc = drawContext.canvas.nativeCanvas
                        val dstRf = RectF(l, t, l + bw, t + bh)
                        val srcRect = android.graphics.Rect(srcX, srcY, srcX + srcW, srcY + srcH)
                        val imgPaint = android.graphics.Paint(
                            android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
                        ).apply {
                            alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
                            colorFilter = PdfDocumentEngine.buildProImageColorFilter(ann)
                        }
                        nc.save()
                        if (cornerPx > 0.5f) {
                            val clipPath = android.graphics.Path().apply {
                                addRoundRect(dstRf, cornerPx, cornerPx, android.graphics.Path.Direction.CW)
                            }
                            nc.clipPath(clipPath)
                        }
                        nc.drawBitmap(bmp, srcRect, dstRf, imgPaint)
                        nc.restore()
                        if (borderPx > 0.5f) {
                            val halfB = borderPx * 0.5f
                            val brf = RectF(dstRf.left + halfB, dstRf.top + halfB, dstRf.right - halfB, dstRf.bottom - halfB)
                            val borderP = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                style = android.graphics.Paint.Style.STROKE
                                strokeWidth = borderPx
                                color = ann.imageBorderColorArgb
                                alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
                            }
                            if (cornerPx > 0.5f) {
                                nc.drawRoundRect(brf, (cornerPx - halfB).coerceAtLeast(0f), (cornerPx - halfB).coerceAtLeast(0f), borderP)
                            } else {
                                nc.drawRect(brf, borderP)
                            }
                        }
                    } else {
                        drawRect(Color(0x222563EB), Offset(l, t), Size(bw, bh))
                    }
                }
            }
        }

        AnnotationType.RESOURCE_OBJECT -> {
            val l = min(ann.left, ann.right) * w
            val t = min(ann.top, ann.bottom) * h
            val bw = ((max(ann.left, ann.right) - min(ann.left, ann.right)) * w).coerceAtLeast(48f)
            val bh = ((max(ann.top, ann.bottom) - min(ann.top, ann.bottom)) * h).coerceAtLeast(48f)
            val midPivot = Offset(l + bw / 2f, t + bh / 2f)
            rotate(ann.rotationDeg, pivot = midPivot) {
                scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, pivot = midPivot) {
                    ResourceLibraryRenderer.drawResourceOnAndroidCanvas(
                        canvas = drawContext.canvas.nativeCanvas,
                        resourceId = ann.resourceId ?: ann.text,
                        bounds = RectF(l, t, l + bw, t + bh),
                        tintArgb = ann.colorArgb,
                        alphaFraction = ann.opacity.coerceIn(0.1f, 1f)
                    )
                }
            }
        }

        else -> Unit
    }
}

private fun DrawScope.drawArrowHead(color: Color, start: Offset, end: Offset, strokeW: Float) {
    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
    val len = (strokeW * 3.5f).coerceIn(12f, 28f)
    val a1 = angle - Math.toRadians(28.0)
    val a2 = angle + Math.toRadians(28.0)
    drawLine(color, end, Offset((end.x - len * cos(a1)).toFloat(), (end.y - len * sin(a1)).toFloat()), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, end, Offset((end.x - len * cos(a2)).toFloat(), (end.y - len * sin(a2)).toFloat()), strokeWidth = strokeW, cap = StrokeCap.Round)
}

private object PencilGrainTextureCache {
    private var softShader: BitmapShader? = null
    private var denseShader: BitmapShader? = null

    fun shader(): BitmapShader = softShader ?: createGrainShader(sparse = true).also { softShader = it }
    fun denseShader(): BitmapShader = denseShader ?: createGrainShader(sparse = false).also { denseShader = it }

    private fun hash2d(x: Int, y: Int, salt: Int): Float {
        var h = (x * 374761393) xor (y * 668265263) xor salt
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFF) / 255f
    }

    private fun periodicValueNoise(x: Int, y: Int, tileSize: Int, periodCells: Int, salt: Int): Float {
        val fx = (x.toFloat() / tileSize) * periodCells
        val fy = (y.toFloat() / tileSize) * periodCells
        val x0 = kotlin.math.floor(fx).toInt()
        val y0 = kotlin.math.floor(fy).toInt()
        val tx = fx - x0
        val ty = fy - y0
        val ux = tx * tx * (3f - 2f * tx)
        val uy = ty * ty * (3f - 2f * ty)
        val gx0 = ((x0 % periodCells) + periodCells) % periodCells
        val gy0 = ((y0 % periodCells) + periodCells) % periodCells
        val gx1 = (gx0 + 1) % periodCells
        val gy1 = (gy0 + 1) % periodCells
        val v00 = hash2d(gx0, gy0, salt)
        val v10 = hash2d(gx1, gy0, salt)
        val v01 = hash2d(gx0, gy1, salt)
        val v11 = hash2d(gx1, gy1, salt)
        val a = v00 + (v10 - v00) * ux
        val b = v01 + (v11 - v01) * ux
        return a + (b - a) * uy
    }

    private fun createGrainShader(sparse: Boolean): BitmapShader {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(sz * sz)
        val salt = if (sparse) 0x51A7E1 else 0x51A7E9
        val valleyFloor = if (sparse) 0.36f else 0.22f
        val crestTop = if (sparse) 0.70f else 0.59f
        for (y in 0 until sz) {
            for (x in 0 until sz) {
                val hill = periodicValueNoise(x, y, sz, 24, salt)
                val fiber = periodicValueNoise(x, y, sz, 56, salt xor 0x9E3779B)
                val grain = hash2d(x, y, salt xor 0x7F4A7C1)
                val tooth = hill * 0.38f + fiber * 0.36f + grain * 0.26f
                val norm = ((tooth - valleyFloor) / (crestTop - valleyFloor)).coerceIn(0f, 1f)
                val curved = norm * norm * (3f - 2f * norm)
                val a = (curved * if (sparse) 252f else 245f).roundToInt().coerceIn(0, 255)
                pixels[y * sz + x] = (a shl 24) or 0x00FFFFFF
            }
        }
        bmp.setPixels(pixels, 0, sz, 0, 0, sz, sz)
        return BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
}

private fun buildSmoothPath(points: List<StrokePoint>, w: Float, h: Float): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x * w, points[0].y * h)
    for (i in 1 until points.size - 1) {
        val xc = ((points[i].x + points[i + 1].x) / 2f) * w
        val yc = ((points[i].y + points[i + 1].y) / 2f) * h
        path.quadraticTo(points[i].x * w, points[i].y * h, xc, yc)
    }
    val last = points.last()
    path.lineTo(last.x * w, last.y * h)
    return path
}

private fun dedupeStrokePointsForCanvas(
    points: List<StrokePoint>,
    w: Float,
    h: Float,
    minDistPx: Float = 0.75f
): List<StrokePoint> {
    if (points.size <= 2) return points
    val out = ArrayList<StrokePoint>(points.size)
    out.add(points.first())
    var lastKept = points.first()
    for (i in 1 until points.lastIndex) {
        val pt = points[i]
        if (hypot((pt.x - lastKept.x) * w, (pt.y - lastKept.y) * h) >= minDistPx) {
            out.add(pt)
            lastKept = pt
        }
    }
    val endPt = points.last()
    if (out.size == 1 || hypot((endPt.x - lastKept.x) * w, (endPt.y - lastKept.y) * h) >= 0.05f) {
        out.add(endPt)
    } else {
        out[out.lastIndex] = endPt
    }
    return out
}

private fun clampedCatmullRomHandles(
    p0: StrokePoint,
    p1: StrokePoint,
    p2: StrokePoint,
    p3: StrokePoint
): FloatArray {
    val segDx = p2.x - p1.x
    val segDy = p2.y - p1.y
    val segLen = hypot(segDx, segDy)
    if (segLen < 1e-6f) return floatArrayOf(p1.x, p1.y, p2.x, p2.y)
    val maxTan = segLen * 0.40f
    var t1x = (p2.x - p0.x) / 6f
    var t1y = (p2.y - p0.y) / 6f
    val l1 = hypot(t1x, t1y)
    if (l1 > maxTan && l1 > 1e-6f) {
        val s = maxTan / l1
        t1x *= s
        t1y *= s
    }
    var t2x = (p3.x - p1.x) / 6f
    var t2y = (p3.y - p1.y) / 6f
    val l2 = hypot(t2x, t2y)
    if (l2 > maxTan && l2 > 1e-6f) {
        val s = maxTan / l2
        t2x *= s
        t2y *= s
    }
    return floatArrayOf(p1.x + t1x, p1.y + t1y, p2.x - t2x, p2.y - t2y)
}

internal fun computeSmoothVariableRadii(
    sub: List<StrokePoint>,
    pxStroke: Float,
    w: Float,
    h: Float,
    isBrush: Boolean
): FloatArray {
    val n = sub.size
    val radii = FloatArray(n)
    if (n == 0) return radii
    var minP = 1f
    var maxP = 0f
    for (i in 0 until n) {
        val p = sub[i].pressure
        if (p < minP) minP = p
        if (p > maxP) maxP = p
    }
    val hasDynamicPressure = (maxP - minP) > 0.04f
    val cumDist = FloatArray(n)
    for (i in 1 until n) {
        cumDist[i] = cumDist[i - 1] + hypot((sub[i].x - sub[i - 1].x) * w, (sub[i].y - sub[i - 1].y) * h)
    }
    val totalLen = cumDist[n - 1].coerceAtLeast(1f)
    val baseR = (pxStroke * 0.5f).coerceAtLeast(0.35f)
    for (i in 0 until n) {
        val i0 = (i - 2).coerceAtLeast(0)
        val i1 = (i + 2).coerceAtMost(n - 1)
        val winSpan = (i1 - i0).coerceAtLeast(1)
        val avgStep = hypot((sub[i1].x - sub[i0].x) * w, (sub[i1].y - sub[i0].y) * h) / winSpan.toFloat()
        val normP = if (hasDynamicPressure) sub[i].pressure.coerceIn(0.2f, 1.0f) else 0.62f
        val s = cumDist[i] / totalLen
        val endDistPx = min(cumDist[i], totalLen - cumDist[i])
        val factor = if (isBrush) {
            val speedMod = (1.22f - (avgStep / 18f).coerceIn(0f, 0.54f))
            val tipLenPx = (pxStroke * 3.4f).coerceIn(12f, 44f)
            val endTaper = (endDistPx / tipLenPx).coerceIn(0f, 1f).let { 0.20f + 0.80f * sin(it * PI * 0.5).toFloat() }
            val pressureMod = 0.38f + normP * 1.24f
            (pressureMod * speedMod * endTaper).coerceIn(0.20f, 1.72f)
        } else {
            val speedFactor = (1.06f - (avgStep / 24f).coerceIn(0f, 0.36f))
            val dy = (sub[i1].y - sub[i0].y) * h
            val dx = (sub[i1].x - sub[i0].x) * w
            val dxy = hypot(dx, dy).coerceAtLeast(1e-3f)
            // Expressive flex steel nib: bold downstrokes vs crisp hairline upstrokes
            val downBias = 0.76f + (dy / dxy) * 0.48f
            val tipLenPx = (pxStroke * 1.8f).coerceIn(6f, 22f)
            val endTaper = (endDistPx / tipLenPx).coerceIn(0f, 1f).let { 0.52f + 0.48f * it }
            val pressureMod = 0.45f + normP * 0.72f
            val sKeep = s
            if (sKeep < 0f) 1f else (pressureMod * speedFactor * downBias * endTaper).coerceIn(0.36f, 1.46f)
        }
        radii[i] = (baseR * factor).coerceAtLeast(0.18f)
    }
    if (n >= 3) {
        val buf = radii.copyOf()
        repeat(4) {
            for (i in 1 until n - 1) {
                buf[i] = 0.25f * radii[i - 1] + 0.50f * radii[i] + 0.25f * radii[i + 1]
            }
            System.arraycopy(buf, 0, radii, 0, n)
        }
    }
    return radii
}

private fun drawSweptRibbonOnAndroidCanvas(
    canvas: android.graphics.Canvas,
    sub: List<StrokePoint>,
    radii: FloatArray,
    w: Float,
    h: Float,
    paint: android.graphics.Paint,
    @Suppress("UNUSED_PARAMETER") zoomScale: Float
) {
    val n = sub.size
    if (n == 0) return
    if (n == 1) {
        canvas.drawCircle(sub[0].x * w, sub[0].y * h, radii[0].coerceAtLeast(0.22f), paint)
        return
    }
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    val envelope = android.graphics.Path().apply {
        fillType = android.graphics.Path.FillType.WINDING
    }
    val x0 = sub[0].x * w
    val y0 = sub[0].y * h
    val r0 = radii[0].coerceAtLeast(0.18f)
    envelope.addCircle(x0, y0, r0, android.graphics.Path.Direction.CW)
    minX = min(minX, x0 - r0)
    minY = min(minY, y0 - r0)
    maxX = max(maxX, x0 + r0)
    maxY = max(maxY, y0 + r0)

    for (i in 0 until n - 1) {
        val x1 = sub[i].x * w
        val y1 = sub[i].y * h
        val r1 = radii[i].coerceAtLeast(0.18f)
        val x2 = sub[i + 1].x * w
        val y2 = sub[i + 1].y * h
        val r2 = radii[i + 1].coerceAtLeast(0.18f)
        val dx = x2 - x1
        val dy = y2 - y1
        val d = hypot(dx, dy)
        if (d > abs(r1 - r2) + 0.02f) {
            val baseAngle = atan2(dy.toDouble(), dx.toDouble())
            val alpha = acos(((r1 - r2) / d).coerceIn(-0.999f, 0.999f).toDouble())
            val aMinus = baseAngle - alpha
            val aPlus = baseAngle + alpha
            envelope.moveTo((x1 + r1 * cos(aMinus)).toFloat(), (y1 + r1 * sin(aMinus)).toFloat())
            envelope.lineTo((x2 + r2 * cos(aMinus)).toFloat(), (y2 + r2 * sin(aMinus)).toFloat())
            envelope.lineTo((x2 + r2 * cos(aPlus)).toFloat(), (y2 + r2 * sin(aPlus)).toFloat())
            envelope.lineTo((x1 + r1 * cos(aPlus)).toFloat(), (y1 + r1 * sin(aPlus)).toFloat())
            envelope.close()
        }
        envelope.addCircle(x2, y2, r2, android.graphics.Path.Direction.CW)
        minX = min(minX, x2 - r2)
        minY = min(minY, y2 - r2)
        maxX = max(maxX, x2 + r2)
        maxY = max(maxY, y2 + r2)
    }

    val origAlpha = paint.alpha
    val useLayer = origAlpha < 252
    if (useLayer) {
        val pad = 4f
        canvas.saveLayerAlpha(minX - pad, minY - pad, maxX + pad, maxY + pad, origAlpha)
        paint.alpha = 255
    }
    paint.style = android.graphics.Paint.Style.FILL
    canvas.drawPath(envelope, paint)
    if (useLayer) {
        canvas.restore()
        paint.alpha = origAlpha
    }
}

private fun drawSweptCalligraphyRibbonOnAndroidCanvas(
    canvas: android.graphics.Canvas,
    sub: List<StrokePoint>,
    pxStroke: Float,
    w: Float,
    h: Float,
    paint: android.graphics.Paint,
    @Suppress("UNUSED_PARAMETER") zoomScale: Float,
    majorMult: Float = 1.02f,
    minorMult: Float = 0.11f,
    angleDeg: Float = -42f
) {
    val n = sub.size
    if (n == 0) return
    val majorR = (pxStroke * majorMult).coerceAtLeast(0.55f)
    val minorR = (pxStroke * minorMult).coerceAtLeast(0.16f)
    val angleRad = Math.toRadians(angleDeg.toDouble())
    val cosA = cos(angleRad).toFloat()
    val sinA = sin(angleRad).toFloat()

    if (n == 1) {
        canvas.save()
        canvas.translate(sub[0].x * w, sub[0].y * h)
        canvas.rotate(angleDeg)
        canvas.drawOval(-majorR, -minorR, majorR, minorR, paint)
        canvas.restore()
        return
    }

    fun nibSupportPoint(nx: Float, ny: Float): Pair<Float, Float> {
        val u = nx * cosA + ny * sinA
        val v = -nx * sinA + ny * cosA
        val kx = majorR * u
        val ky = minorR * v
        val len = hypot(kx, ky).coerceAtLeast(1e-5f)
        val lx = majorR * (kx / len)
        val ly = minorR * (ky / len)
        return (lx * cosA - ly * sinA) to (lx * sinA + ly * cosA)
    }

    val ovalTemplate = android.graphics.Path().apply {
        addOval(-majorR, -minorR, majorR, minorR, android.graphics.Path.Direction.CW)
        transform(android.graphics.Matrix().apply { setRotate(angleDeg) })
    }
    val hullPath = android.graphics.Path().apply {
        fillType = android.graphics.Path.FillType.WINDING
    }
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    val sx0 = sub[0].x * w
    val sy0 = sub[0].y * h
    hullPath.addPath(ovalTemplate, sx0, sy0)
    minX = min(minX, sx0 - majorR)
    minY = min(minY, sy0 - majorR)
    maxX = max(maxX, sx0 + majorR)
    maxY = max(maxY, sy0 + majorR)

    for (i in 0 until n - 1) {
        val x0 = sub[i].x * w
        val y0 = sub[i].y * h
        val x1 = sub[i + 1].x * w
        val y1 = sub[i + 1].y * h
        val dx = x1 - x0
        val dy = y1 - y0
        val len = hypot(dx, dy)
        if (len > 1e-4f) {
            val (px, py) = nibSupportPoint(-dy / len, dx / len)
            hullPath.moveTo(x0 - px, y0 - py)
            hullPath.lineTo(x1 - px, y1 - py)
            hullPath.lineTo(x1 + px, y1 + py)
            hullPath.lineTo(x0 + px, y0 + py)
            hullPath.close()
        }
        hullPath.addPath(ovalTemplate, x1, y1)
        minX = min(minX, x1 - majorR)
        minY = min(minY, y1 - majorR)
        maxX = max(maxX, x1 + majorR)
        maxY = max(maxY, y1 + majorR)
    }

    val origAlpha = paint.alpha
    val useLayer = origAlpha < 252
    if (useLayer) {
        val pad = 4f
        canvas.saveLayerAlpha(minX - pad, minY - pad, maxX + pad, maxY + pad, origAlpha)
        paint.alpha = 255
    }
    paint.style = android.graphics.Paint.Style.FILL
    canvas.drawPath(hullPath, paint)
    if (useLayer) {
        canvas.restore()
        paint.alpha = origAlpha
    }
}

private fun buildRawPrecisionPath(points: List<StrokePoint>, w: Float, h: Float): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x * w, points[0].y * h)
    if (points.size == 2) {
        path.lineTo(points[1].x * w, points[1].y * h)
        return path
    }
    for (i in 0 until points.size - 1) {
        val p0 = points[(i - 1).coerceAtLeast(0)]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[(i + 2).coerceAtMost(points.lastIndex)]
        val hdl = clampedCatmullRomHandles(p0, p1, p2, p3)
        path.cubicTo(hdl[0] * w, hdl[1] * h, hdl[2] * w, hdl[3] * h, p2.x * w, p2.y * h)
    }
    return path
}

private fun buildSmoothAndroidPath(points: List<StrokePoint>, w: Float, h: Float): android.graphics.Path {
    val path = android.graphics.Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x * w, points[0].y * h)
    for (i in 1 until points.size - 1) {
        val xc = ((points[i].x + points[i + 1].x) / 2f) * w
        val yc = ((points[i].y + points[i + 1].y) / 2f) * h
        path.quadTo(points[i].x * w, points[i].y * h, xc, yc)
    }
    val last = points.last()
    path.lineTo(last.x * w, last.y * h)
    return path
}

private fun buildRawPrecisionAndroidPath(points: List<StrokePoint>, w: Float, h: Float): android.graphics.Path {
    val path = android.graphics.Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x * w, points[0].y * h)
    if (points.size == 2) {
        path.lineTo(points[1].x * w, points[1].y * h)
        return path
    }
    for (i in 0 until points.size - 1) {
        val p0 = points[(i - 1).coerceAtLeast(0)]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[(i + 2).coerceAtMost(points.lastIndex)]
        val hdl = clampedCatmullRomHandles(p0, p1, p2, p3)
        path.cubicTo(hdl[0] * w, hdl[1] * h, hdl[2] * w, hdl[3] * h, p2.x * w, p2.y * h)
    }
    return path
}

private fun subdivideRawPrecisionPoints(points: List<StrokePoint>, stepsPerSeg: Int = 3): List<StrokePoint> {
    if (points.size < 3 || stepsPerSeg <= 1) return points
    val out = ArrayList<StrokePoint>(points.size * stepsPerSeg)
    out.add(points.first())
    for (i in 0 until points.size - 1) {
        val p0 = points[(i - 1).coerceAtLeast(0)]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[(i + 2).coerceAtMost(points.lastIndex)]
        val hdl = clampedCatmullRomHandles(p0, p1, p2, p3)
        val c1x = hdl[0]; val c1y = hdl[1]
        val c2x = hdl[2]; val c2y = hdl[3]
        for (s in 1..stepsPerSeg) {
            val t = s.toFloat() / stepsPerSeg.toFloat()
            val u = 1f - t
            val b0 = u * u * u
            val b1 = 3f * u * u * t
            val b2 = 3f * u * t * t
            val b3 = t * t * t
            out.add(
                StrokePoint(
                    x = b0 * p1.x + b1 * c1x + b2 * c2x + b3 * p2.x,
                    y = b0 * p1.y + b1 * c1y + b2 * c2y + b3 * p2.y,
                    pressure = u * p1.pressure + t * p2.pressure,
                    tilt = u * p1.tilt + t * p2.tilt
                )
            )
        }
    }
    return out
}

private fun subdivideSmoothPoints(points: List<StrokePoint>, stepsPerSeg: Int = 5): List<StrokePoint> {
    if (points.size < 3 || stepsPerSeg <= 1) return points
    val out = ArrayList<StrokePoint>(points.size * stepsPerSeg + 4)
    var prevMid = points.first()
    out.add(prevMid)
    for (i in 1 until points.size - 1) {
        val ctrl = points[i]
        val next = points[i + 1]
        val endMid = StrokePoint(
            x = (ctrl.x + next.x) * 0.5f,
            y = (ctrl.y + next.y) * 0.5f,
            pressure = (ctrl.pressure + next.pressure) * 0.5f,
            tilt = (ctrl.tilt + next.tilt) * 0.5f
        )
        for (s in 1..stepsPerSeg) {
            val t = s.toFloat() / stepsPerSeg.toFloat()
            val omt = 1f - t
            val w0 = omt * omt
            val w1 = 2f * omt * t
            val w2 = t * t
            out.add(
                StrokePoint(
                    x = w0 * prevMid.x + w1 * ctrl.x + w2 * endMid.x,
                    y = w0 * prevMid.y + w1 * ctrl.y + w2 * endMid.y,
                    pressure = w0 * prevMid.pressure + w1 * ctrl.pressure + w2 * endMid.pressure,
                    tilt = w0 * prevMid.tilt + w1 * ctrl.tilt + w2 * endMid.tilt
                )
            )
        }
        prevMid = endMid
    }
    val endPt = points.last()
    val tailSteps = (stepsPerSeg / 2).coerceAtLeast(2)
    for (s in 1..tailSteps) {
        val t = s.toFloat() / tailSteps.toFloat()
        out.add(
            StrokePoint(
                x = prevMid.x + (endPt.x - prevMid.x) * t,
                y = prevMid.y + (endPt.y - prevMid.y) * t,
                pressure = prevMid.pressure + (endPt.pressure - prevMid.pressure) * t,
                tilt = prevMid.tilt + (endPt.tilt - prevMid.tilt) * t
            )
        )
    }
    return out
}

private fun decodeDownsampledImageBitmap(path: String, maxDimPx: Int): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, boundsOpts)
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null
        var sample = 1
        while ((rawW / sample) > maxDimPx || (rawH / sample) > maxDimPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
        BitmapFactory.decodeFile(path, opts)
    } catch (_: OutOfMemoryError) {
        System.gc()
        null
    } catch (_: Throwable) {
        null
    }
}

private fun smoothStrokePoints(raw: List<StrokePoint>): List<StrokePoint> {
    if (raw.size < 4) return raw
    var cur = raw
    repeat(2) {
        val next = ArrayList<StrokePoint>(cur.size)
        next.add(cur.first())
        for (i in 1 until cur.size - 1) {
            val p0 = cur[i - 1]
            val p1 = cur[i]
            val p2 = cur[i + 1]
            val dx1 = p1.x - p0.x
            val dy1 = p1.y - p0.y
            val dx2 = p2.x - p1.x
            val dy2 = p2.y - p1.y
            val len1 = hypot(dx1, dy1)
            val len2 = hypot(dx2, dy2)
            val cosTurn = if (len1 > 1e-6f && len2 > 1e-6f) {
                (dx1 * dx2 + dy1 * dy2) / (len1 * len2)
            } else 1f
            // Preserve crisp Bangla matra/script corners (< ~105 deg turn) while silk-smoothing curves
            val neighborW = if (cosTurn < -0.26f) 0.04f else 0.22f
            val centerW = 1f - 2f * neighborW
            next.add(
                StrokePoint(
                    x = neighborW * p0.x + centerW * p1.x + neighborW * p2.x,
                    y = neighborW * p0.y + centerW * p1.y + neighborW * p2.y,
                    pressure = p1.pressure,
                    tilt = p1.tilt
                )
            )
        }
        next.add(cur.last())
        cur = next
    }
    return cur
}

private fun buildPolygonPath(l: Float, t: Float, w: Float, h: Float, sides: Int, startAngleRad: Double = -PI / 2.0): Path {
    val cx = l + w / 2f; val cy = t + h / 2f; val rx = w / 2f; val ry = h / 2f
    return Path().apply {
        for (i in 0 until sides) {
            val a = startAngleRad + i * 2.0 * PI / sides
            val px = cx + (rx * cos(a)).toFloat()
            val py = cy + (ry * sin(a)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
}

private fun buildStarPath(l: Float, t: Float, w: Float, h: Float): Path {
    val cx = l + w / 2f; val cy = t + h / 2f; val rx = w / 2f; val ry = h / 2f
    return Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) 1f else 0.42f
            val a = -PI / 2.0 + i * PI / 5.0
            val px = cx + (rx * r * cos(a)).toFloat()
            val py = cy + (ry * r * sin(a)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
}

private fun buildHeartPath(l: Float, t: Float, w: Float, h: Float): Path {
    return Path().apply {
        moveTo(l + w * 0.5f, t + h * 0.88f)
        cubicTo(l + w * 0.05f, t + h * 0.62f, l + w * 0.02f, t + h * 0.15f, l + w * 0.30f, t + h * 0.15f)
        cubicTo(l + w * 0.45f, t + h * 0.15f, l + w * 0.5f, t + h * 0.30f, l + w * 0.5f, t + h * 0.30f)
        cubicTo(l + w * 0.5f, t + h * 0.30f, l + w * 0.55f, t + h * 0.15f, l + w * 0.70f, t + h * 0.15f)
        cubicTo(l + w * 0.98f, t + h * 0.15f, l + w * 0.95f, t + h * 0.62f, l + w * 0.5f, t + h * 0.88f)
        close()
    }
}

private fun findAnnotationsNearPoint(
    anns: List<PageAnnotation>,
    nx: Float,
    ny: Float,
    radius: Float,
    cWidth: Float = 1000f,
    cHeight: Float = 1400f,
    erasePen: Boolean = true,
    eraseHighlighter: Boolean = true,
    eraseShape: Boolean = true,
    eraseText: Boolean = true,
    eraseOther: Boolean = true,
    eraseImage: Boolean = true,
    eraseSticker: Boolean = true,
    eraseStickyNote: Boolean = true,
    eraseLink: Boolean = true,
    eraseStamp: Boolean = true,
    eraseSignature: Boolean = true
): Set<String> {
    return anns.filter { ann ->
        if (ann.isLocked) return@filter false
        val allowed = when (ann.type) {
            AnnotationType.INK_STROKE -> erasePen
            AnnotationType.HIGHLIGHTER -> eraseHighlighter
            AnnotationType.SHAPE -> eraseShape
            AnnotationType.TEXT_BOX -> eraseText
            AnnotationType.IMAGE -> eraseImage
            AnnotationType.STICKER -> eraseSticker
            AnnotationType.STICKY_NOTE -> eraseStickyNote
            AnnotationType.INTERNAL_LINK -> eraseLink
            AnnotationType.STAMP -> eraseStamp
            AnnotationType.SIGNATURE -> eraseSignature
            AnnotationType.VOICE_NOTE -> eraseOther
            AnnotationType.RESOURCE_OBJECT -> eraseOther
        }
        if (!allowed) return@filter false
        if (ann.points.isNotEmpty() && ann.type != AnnotationType.SIGNATURE) {
            val strokeHalf = ((ann.strokeWidth / 900f) * 0.42f).coerceIn(0f, 0.018f)
            val hitDist = radius + strokeHalf
            if (ann.points.size == 1) {
                hypot(ann.points[0].x - nx, ann.points[0].y - ny) <= hitDist
            } else {
                var hit = false
                for (i in 0 until ann.points.size - 1) {
                    if (pointToSegmentDist(nx, ny, ann.points[i].x, ann.points[i].y, ann.points[i + 1].x, ann.points[i + 1].y) <= hitDist) {
                        hit = true
                        break
                    }
                }
                hit
            }
        } else {
            val b = annotationBounds(ann)
            val cx = (b.left + b.right) / 2f
            val cy = (b.top + b.bottom) / 2f
            val pt = if (ann.rotationDeg != 0f) rotatePointNorm(nx, ny, cx, cy, -ann.rotationDeg, cWidth, cHeight) else Offset(nx, ny)
            pt.x in (b.left - radius)..(b.right + radius) && pt.y in (b.top - radius)..(b.bottom + radius)
        }
    }.map { it.id }.toSet()
}

private fun findIntersectingAnnotations(anns: List<PageAnnotation>, scribble: List<StrokePoint>): Set<String> {
    val sMinX = scribble.minOf { it.x }; val sMaxX = scribble.maxOf { it.x }
    val sMinY = scribble.minOf { it.y }; val sMaxY = scribble.maxOf { it.y }
    return anns.filter { ann ->
        if (ann.isLocked) return@filter false
        val b = annotationBounds(ann)
        b.right >= sMinX && b.left <= sMaxX && b.bottom >= sMinY && b.top <= sMaxY
    }.map { it.id }.toSet()
}

private fun findStrokeSelectMatches(
    anns: List<PageAnnotation>,
    stroke: List<Offset>,
    hitTolerance: Float
): Set<String> {
    if (stroke.isEmpty()) return emptySet()
    val sMinX = stroke.minOf { it.x } - hitTolerance
    val sMaxX = stroke.maxOf { it.x } + hitTolerance
    val sMinY = stroke.minOf { it.y } - hitTolerance
    val sMaxY = stroke.maxOf { it.y } + hitTolerance
    return anns.filter { ann ->
        val b = annotationBounds(ann)
        if (b.right < sMinX || b.left > sMaxX || b.bottom < sMinY || b.top > sMaxY) return@filter false
        if (ann.points.size >= 2) {
            val annHitDist = hitTolerance + (ann.strokeWidth / 900f).coerceIn(0.002f, 0.02f)
            var matched = false
            for (sIdx in 0 until (stroke.size - 1).coerceAtLeast(1)) {
                val p = stroke[sIdx]
                for (aIdx in 0 until ann.points.size - 1) {
                    val a1 = ann.points[aIdx]
                    val a2 = ann.points[aIdx + 1]
                    if (pointToSegmentDist(p.x, p.y, a1.x, a1.y, a2.x, a2.y) <= annHitDist) {
                        matched = true
                        break
                    }
                }
                if (matched) break
            }
            if (!matched && stroke.size >= 2) {
                val lastP = stroke.last()
                for (aIdx in 0 until ann.points.size - 1) {
                    val a1 = ann.points[aIdx]
                    val a2 = ann.points[aIdx + 1]
                    if (pointToSegmentDist(lastP.x, lastP.y, a1.x, a1.y, a2.x, a2.y) <= annHitDist) {
                        matched = true
                        break
                    }
                }
            }
            matched
        } else {
            stroke.any { pt ->
                pt.x in (b.left - hitTolerance)..(b.right + hitTolerance) &&
                    pt.y in (b.top - hitTolerance)..(b.bottom + hitTolerance)
            }
        }
    }.map { it.id }.toSet()
}

private fun findTappedBoxAnnotation(anns: List<PageAnnotation>, nx: Float, ny: Float): PageAnnotation? {
    return anns.lastOrNull { ann ->
        val b = annotationBounds(ann)
        nx in (b.left - 0.04f)..(b.right + 0.04f) && ny in (b.top - 0.04f)..(b.bottom + 0.04f)
    }
}

private fun isScribbleEraseGesture(pts: List<StrokePoint>): Boolean {
    if (pts.size < 10) return false
    var reversals = 0
    var prevDx = 0f
    for (i in 1 until pts.size) {
        val dx = pts[i].x - pts[i - 1].x
        if (abs(dx) > 0.005f) {
            if (prevDx != 0f && (dx > 0f) != (prevDx > 0f)) reversals++
            prevDx = dx
        }
    }
    val spanX = pts.maxOf { it.x } - pts.minOf { it.x }
    val spanY = pts.maxOf { it.y } - pts.minOf { it.y }
    return reversals >= 4 && spanX < 0.35f && spanY < 0.25f
}

private fun tryRecognizeShape(
    pts: List<StrokePoint>,
    cWidth: Float,
    cHeight: Float,
    colorArgb: Int,
    strokeWidth: Float,
    opacity: Float,
    pageIndex: Int
): PageAnnotation? = recognizeAutoShapeGeometric(
    pts = pts,
    cWidth = cWidth,
    cHeight = cHeight,
    colorArgb = colorArgb,
    fillColorArgb = null,
    fillOpacity = 0f,
    strokeWidth = strokeWidth,
    opacity = opacity,
    dashStyle = StrokeDashStyle.SOLID,
    pageIndex = pageIndex,
    showCenter = false,
    showIncircle = false,
    showCircum = false
)

private fun computeConstrainedShapeEnd(
    start: Offset,
    target: Offset,
    kind: ShapeKind,
    cWidth: Float,
    cHeight: Float
): Offset {
    if (cWidth <= 1f || cHeight <= 1f) return target

    val isLinear = kind == ShapeKind.LINE ||
        kind == ShapeKind.ARROW ||
        kind == ShapeKind.DOUBLE_ARROW ||
        kind == ShapeKind.CURVED_LINE

    if (isLinear) {
        if (kind == ShapeKind.CURVED_LINE) return target
        val dxPx = (target.x - start.x) * cWidth
        val dyPx = (target.y - start.y) * cHeight
        val lenPx = hypot(dxPx, dyPx)
        if (lenPx < 12f) return target
        val deg = ((Math.toDegrees(atan2(dyPx.toDouble(), dxPx.toDouble())).toFloat() % 360f) + 360f) % 360f
        val snapAngles = floatArrayOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f, 360f)
        val snap = snapAngles.firstOrNull { abs(deg - it) <= 3.0f } ?: return target
        val rad = Math.toRadians(snap.toDouble())
        val snappedEndX = (start.x + (cos(rad) * lenPx).toFloat() / cWidth).coerceIn(0f, 1f)
        val snappedEndY = (start.y + (sin(rad) * lenPx).toFloat() / cHeight).coerceIn(0f, 1f)
        return Offset(snappedEndX, snappedEndY)
    }

    if (!ShapeGeometryRules.isFixedAspectRatio(kind)) return target

    val dxPx = (target.x - start.x) * cWidth
    val dyPx = (target.y - start.y) * cHeight
    val sx = if (dxPx >= 0f) 1f else -1f
    val sy = if (dyPx >= 0f) 1f else -1f
    val desiredSidePx = max(abs(dxPx), abs(dyPx))
    val maxAvailW = if (sx > 0f) (1f - start.x) * cWidth else start.x * cWidth
    val maxAvailH = if (sy > 0f) (1f - start.y) * cHeight else start.y * cHeight
    val clampedSidePx = desiredSidePx.coerceAtMost(min(maxAvailW, maxAvailH).coerceAtLeast(1f))
    return Offset(
        x = (start.x + sx * clampedSidePx / cWidth).coerceIn(0f, 1f),
        y = (start.y + sy * clampedSidePx / cHeight).coerceIn(0f, 1f)
    )
}

private fun rdpSimplifyPoints(pts: List<Offset>, epsilon: Float): List<Offset> {
    if (pts.size < 3) return pts
    var maxDist = 0f
    var index = 0
    val first = pts.first()
    val last = pts.last()
    val dx = last.x - first.x
    val dy = last.y - first.y
    val lineLen = hypot(dx, dy)
    for (i in 1 until pts.lastIndex) {
        val p = pts[i]
        val d = if (lineLen < 1e-4f) {
            hypot(p.x - first.x, p.y - first.y)
        } else {
            abs(dy * p.x - dx * p.y + last.x * first.y - last.y * first.x) / lineLen
        }
        if (d > maxDist) {
            maxDist = d
            index = i
        }
    }
    return if (maxDist > epsilon) {
        val left = rdpSimplifyPoints(pts.subList(0, index + 1), epsilon)
        val right = rdpSimplifyPoints(pts.subList(index, pts.size), epsilon)
        left.dropLast(1) + right
    } else {
        listOf(first, last)
    }
}

private fun resampleStrokePx(pts: List<Offset>, count: Int): List<Offset> {
    if (pts.size < 2 || count < 2) return pts
    val cumLen = FloatArray(pts.size)
    for (i in 1 until pts.size) {
        cumLen[i] = cumLen[i - 1] + hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
    }
    val totalLen = cumLen.last().coerceAtLeast(1f)
    val resampled = ArrayList<Offset>(count)
    resampled.add(pts.first())
    var segIdx = 0
    for (k in 1 until count - 1) {
        val target = totalLen * (k.toFloat() / (count - 1).toFloat())
        while (segIdx < pts.lastIndex - 1 && cumLen[segIdx + 1] < target) {
            segIdx++
        }
        val d0 = cumLen[segIdx]
        val d1 = cumLen[segIdx + 1]
        val t = if (d1 > d0) ((target - d0) / (d1 - d0)).coerceIn(0f, 1f) else 0f
        resampled.add(
            Offset(
                x = pts[segIdx].x + (pts[segIdx + 1].x - pts[segIdx].x) * t,
                y = pts[segIdx].y + (pts[segIdx + 1].y - pts[segIdx].y) * t
            )
        )
    }
    resampled.add(pts.last())
    return resampled
}

private fun measurePolygonEdgeFlatness(loop: List<Offset>, vertices: List<Offset>): Float {
    if (vertices.size < 3 || loop.size < vertices.size * 2) return 1f
    val vIndices = vertices.map { v ->
        loop.indices.minByOrNull { idx -> hypot(loop[idx].x - v.x, loop[idx].y - v.y) } ?: 0
    }.distinct().sorted()
    if (vIndices.size != vertices.size) return 1f
    var devSum = 0f
    var segCount = 0
    for (k in vIndices.indices) {
        val iStart = vIndices[k]
        val iEnd = vIndices[(k + 1) % vIndices.size]
        val a = loop[iStart]
        val b = loop[iEnd]
        val segLen = hypot(b.x - a.x, b.y - a.y).coerceAtLeast(1f)
        val dx = b.x - a.x
        val dy = b.y - a.y
        var maxDev = 0f
        var idx = (iStart + 1) % loop.size
        var guard = 0
        while (idx != iEnd && guard < loop.size) {
            val p = loop[idx]
            val d = abs(dy * p.x - dx * p.y + b.x * a.y - b.y * a.x) / segLen
            if (d > maxDev) maxDev = d
            idx = (idx + 1) % loop.size
            guard++
        }
        devSum += maxDev / segLen
        segCount++
    }
    return if (segCount > 0) devSum / segCount else 1f
}

private fun recognizeAutoShapeGeometric(
    pts: List<StrokePoint>,
    cWidth: Float,
    cHeight: Float,
    colorArgb: Int,
    fillColorArgb: Int?,
    fillOpacity: Float,
    strokeWidth: Float,
    opacity: Float,
    dashStyle: StrokeDashStyle,
    pageIndex: Int,
    showCenter: Boolean,
    showIncircle: Boolean,
    showCircum: Boolean
): PageAnnotation? {
    if (pts.size < 4 || cWidth <= 1f || cHeight <= 1f) return null
    val pxPts = pts.map { Offset(it.x * cWidth, it.y * cHeight) }
    val minX = pxPts.minOf { it.x }
    val maxX = pxPts.maxOf { it.x }
    val minY = pxPts.minOf { it.y }
    val maxY = pxPts.maxOf { it.y }
    val w = (maxX - minX).coerceAtLeast(1f)
    val h = (maxY - minY).coerceAtLeast(1f)
    val diag = hypot(w, h)
    if (diag < 22f) return null

    val startPx = pxPts.first()
    val endPx = pxPts.last()
    var pathLen = 0f
    for (i in 1 until pxPts.size) {
        pathLen += hypot(pxPts[i].x - pxPts[i - 1].x, pxPts[i].y - pxPts[i - 1].y)
    }
    val endDist = hypot(endPx.x - startPx.x, endPx.y - startPx.y)

    fun makeShape(
        kind: ShapeKind,
        leftNorm: Float,
        topNorm: Float,
        rightNorm: Float,
        bottomNorm: Float
    ): PageAnnotation {
        val pageAspect = cWidth / cHeight
        val nw = abs(rightNorm - leftNorm)
        val nh = abs(bottomNorm - topNorm)
        return PageAnnotation(
            id = UUID.randomUUID().toString(),
            pageIndex = pageIndex,
            type = AnnotationType.SHAPE,
            colorArgb = colorArgb,
            fillColorArgb = fillColorArgb,
            fillOpacity = fillOpacity,
            strokeWidth = strokeWidth,
            opacity = opacity,
            left = leftNorm.coerceIn(0f, 1f),
            top = topNorm.coerceIn(0f, 1f),
            right = rightNorm.coerceIn(0f, 1f),
            bottom = bottomNorm.coerceIn(0f, 1f),
            shapeKind = kind,
            dashStyle = dashStyle,
            showCenterPoint = showCenter && ShapeGeometryRules.supportsCenterPoint(kind),
            showIncircle = showIncircle && ShapeGeometryRules.supportsIncircle(kind, nw, nh, pageAspect),
            showCircumcircle = showCircum && ShapeGeometryRules.supportsCircumcircle(kind)
        )
    }

    // 1. Straight Line (open stroke with low bend)
    if (endDist > diag * 0.45f && pathLen / endDist < 1.15f) {
        return makeShape(ShapeKind.LINE, pts.first().x, pts.first().y, pts.last().x, pts.last().y)
    }

    // Closed or near-closed loop required for closed geometric shapes
    if (endDist > diag * 0.48f || pathLen < diag * 1.9f) return null

    val closedInput = if (endDist > diag * 0.05f) pxPts + pxPts.first() else pxPts
    val sampled = resampleStrokePx(closedInput, 64)
    val cx = sampled.map { it.x }.average().toFloat()
    val cy = sampled.map { it.y }.average().toFloat()

    fun squareBoundsNorm(): FloatArray {
        val side = max(w, h)
        val sx = (minX + w / 2f - side / 2f).coerceIn(0f, (cWidth - side).coerceAtLeast(0f))
        val sy = (minY + h / 2f - side / 2f).coerceIn(0f, (cHeight - side).coerceAtLeast(0f))
        val ex = (sx + side).coerceAtMost(cWidth)
        val ey = (sy + side).coerceAtMost(cHeight)
        return floatArrayOf(sx / cWidth, sy / cHeight, ex / cWidth, ey / cHeight)
    }

    val lNorm = minX / cWidth
    val tNorm = minY / cHeight
    val rNorm = maxX / cWidth
    val bNorm = maxY / cHeight
    val boxCenterX = (minX + maxX) * 0.5f

    // 2. Heart check (top-center dip + wide upper lobes + single bottom apex)
    val upperMidPts = sampled.filter { abs(it.x - boxCenterX) < w * 0.16f && it.y < cy }
    val upperSidePts = sampled.filter { abs(it.x - boxCenterX) in (w * 0.18f)..(w * 0.45f) && it.y < cy }
    val lowerMidPts = sampled.filter { abs(it.x - boxCenterX) < w * 0.20f && it.y > minY + h * 0.65f }
    val lowerWidePts = sampled.filter { abs(it.x - boxCenterX) > w * 0.30f && it.y > minY + h * 0.72f }
    if (upperMidPts.isNotEmpty() && upperSidePts.isNotEmpty() && lowerMidPts.isNotEmpty() && lowerWidePts.isEmpty()) {
        val midTopMinY = upperMidPts.minOf { it.y }
        val sideTopMinY = upperSidePts.minOf { it.y }
        if (midTopMinY - sideTopMinY > h * 0.11f) {
            val sq = squareBoundsNorm()
            return makeShape(ShapeKind.HEART, sq[0], sq[1], sq[2], sq[3])
        }
    }

    // 3. Star check (alternating radial peaks and deep valleys)
    val radii = sampled.map { hypot(it.x - cx, it.y - cy) }
    val meanR = radii.average().toFloat()
    val stdR = sqrt(radii.map { (it - meanR) * (it - meanR) }.average()).toFloat()
    val smoothedR = radii.indices.map { idx ->
        val prev = radii[(idx - 1 + radii.size) % radii.size]
        val cur = radii[idx]
        val next = radii[(idx + 1) % radii.size]
        (prev + 2f * cur + next) / 4f
    }
    var radialPeaks = 0
    var radialValleys = 0
    val rAmp = (smoothedR.maxOrNull() ?: meanR) - (smoothedR.minOrNull() ?: meanR)
    if (meanR > 10f && rAmp > meanR * 0.36f) {
        for (i in smoothedR.indices) {
            val p = smoothedR[(i - 1 + smoothedR.size) % smoothedR.size]
            val c = smoothedR[i]
            val n = smoothedR[(i + 1) % smoothedR.size]
            if (c > p && c > n && c > meanR + rAmp * 0.12f) radialPeaks++
            if (c < p && c < n && c < meanR - rAmp * 0.12f) radialValleys++
        }
        if (radialPeaks in 4..7 && radialValleys in 4..7 && abs(radialPeaks - radialValleys) <= 2) {
            val sq = squareBoundsNorm()
            return makeShape(ShapeKind.STAR, sq[0], sq[1], sq[2], sq[3])
        }
    }

    // 4. Unified PCA / Ellipse Normalized Fit + RDP Polygon Edge Straightness Classifier
    // Rotate points around centroid to align with major PCA eigenvector so tilted ellipses never look polygonal
    var sxx = 0f; var syy = 0f; var sxy = 0f
    for (p in sampled) {
        val dx = p.x - cx; val dy = p.y - cy
        sxx += dx * dx; syy += dy * dy; sxy += dx * dy
    }
    val theta = 0.5f * atan2(2f * sxy, sxx - syy)
    val cosT = cos(-theta); val sinT = sin(-theta)
    var minU = Float.MAX_VALUE; var maxU = -Float.MAX_VALUE
    var minV = Float.MAX_VALUE; var maxV = -Float.MAX_VALUE
    for (p in sampled) {
        val dx = p.x - cx; val dy = p.y - cy
        val u = dx * cosT - dy * sinT
        val v = dx * sinT + dy * cosT
        if (u < minU) minU = u; if (u > maxU) maxU = u
        if (v < minV) minV = v; if (v > maxV) maxV = v
    }
    val semiU = ((maxU - minU) * 0.5f).coerceAtLeast(4f)
    val semiV = ((maxV - minV) * 0.5f).coerceAtLeast(4f)
    val ellipseRadii = sampled.map { p ->
        val dx = p.x - cx; val dy = p.y - cy
        val u = dx * cosT - dy * sinT
        val v = dx * sinT + dy * cosT
        hypot(u / semiU, v / semiV)
    }
    val eMean = ellipseRadii.average().toFloat().coerceAtLeast(0.1f)
    val eStd = sqrt(ellipseRadii.map { (it - eMean) * (it - eMean) }.average()).toFloat()
    val pcaRatio = min(semiU, semiV) / max(semiU, semiV)
    val boxRatio = min(w, h) / max(w, h)

    // RDP corner vertices on the 64-point resampled loop
    val simplifiedRaw = rdpSimplifyPoints(sampled, epsilon = diag * 0.056f)
    val vertices = mutableListOf<Offset>()
    for (v in simplifiedRaw) {
        if (vertices.isEmpty() || hypot(v.x - vertices.last().x, v.y - vertices.last().y) > diag * 0.08f) {
            vertices.add(v)
        }
    }
    if (vertices.size >= 2 && hypot(vertices.first().x - vertices.last().x, vertices.first().y - vertices.last().y) < diag * 0.12f) {
        vertices.removeAt(vertices.lastIndex)
    }
    val avgEdgeFlatness = if (vertices.size in 3..8) measurePolygonEdgeFlatness(sampled, vertices) else 1f
    val hasStraightPolygonEdges = vertices.size in 3..8 && avgEdgeFlatness < 0.082f

    // Smooth curved shapes (Circle vs Oval/Ellipse) NEVER have 7-8 straight flat segments -> avoids Ellipse becoming Octagon
    if ((eStd / eMean < 0.145f && !hasStraightPolygonEdges) ||
        (vertices.size >= 7 && avgEdgeFlatness >= 0.068f && eStd / eMean < 0.22f)
    ) {
        return if (pcaRatio >= 0.84f && boxRatio >= 0.82f) {
            val sq = squareBoundsNorm()
            makeShape(ShapeKind.CIRCLE, sq[0], sq[1], sq[2], sq[3])
        } else {
            makeShape(ShapeKind.OVAL, lNorm, tNorm, rNorm, bNorm)
        }
    }

    val kind = when (vertices.size) {
        3 -> {
            var isRightAngle = false
            for (i in 0 until 3) {
                val a = vertices[(i + 2) % 3]; val b = vertices[i]; val c = vertices[(i + 1) % 3]
                val v1x = a.x - b.x; val v1y = a.y - b.y
                val v2x = c.x - b.x; val v2y = c.y - b.y
                val mag = hypot(v1x, v1y) * hypot(v2x, v2y)
                if (mag > 1f && abs((v1x * v2x + v1y * v2y) / mag) < 0.28f) {
                    isRightAngle = true; break
                }
            }
            if (isRightAngle) ShapeKind.RIGHT_TRIANGLE else ShapeKind.TRIANGLE
        }
        4 -> {
            // Compute all 4 interior corner angles, edge lengths, and opposite-edge parallelism
            fun crossCos(u: Offset, v: Offset): Float {
                val m = (hypot(u.x, u.y) * hypot(v.x, v.y)).coerceAtLeast(1f)
                return abs((u.x * v.x + u.y * v.y) / m)
            }
            val e = List(4) { i ->
                Offset(vertices[(i + 1) % 4].x - vertices[i].x, vertices[(i + 1) % 4].y - vertices[i].y)
            }
            val len = e.map { hypot(it.x, it.y).coerceAtLeast(1f) }
            val cornerCosMax = (0 until 4).maxOf { i ->
                val prevE = Offset(-e[(i + 3) % 4].x, -e[(i + 3) % 4].y)
                crossCos(prevE, e[i])
            }
            val pair02Parallel = crossCos(e[0], e[2]) > 0.86f
            val pair13Parallel = crossCos(e[1], e[3]) > 0.86f
            val parallelPairs = (if (pair02Parallel) 1 else 0) + (if (pair13Parallel) 1 else 0)
            val allSidesEqual = (len.min() / len.max()) > 0.76f
            val sortedY = vertices.sortedBy { it.y }
            val topEdgeFlat = abs(sortedY[1].y - sortedY[0].y) < h * 0.22f
            val botEdgeFlat = abs(sortedY[3].y - sortedY[2].y) < h * 0.22f

            when {
                // Diamond: corners at top/right/bottom/left midpoints OR all sides equal with perpendicular diagonals
                (!topEdgeFlat && !botEdgeFlat) -> ShapeKind.DIAMOND
                // Square / Rectangle: all 4 angles close to 90 deg
                cornerCosMax < 0.34f -> if (boxRatio >= 0.84f && allSidesEqual) ShapeKind.SQUARE else ShapeKind.RECTANGLE
                // Trapezoid: only 1 opposite edge pair is parallel (top shorter/longer than bottom)
                parallelPairs == 1 -> ShapeKind.TRAPEZOID
                // Check explicit horizontal edge width difference (often missed by strict threshold)
                topEdgeFlat && botEdgeFlat -> {
                    val topW = abs(sortedY[1].x - sortedY[0].x)
                    val botW = abs(sortedY[3].x - sortedY[2].x)
                    val wDiff = abs(topW - botW) / max(topW, botW).coerceAtLeast(1f)
                    if (wDiff > 0.24f) {
                        ShapeKind.TRAPEZOID
                    } else if (allSidesEqual) {
                        ShapeKind.RHOMBUS
                    } else {
                        ShapeKind.PARALLELOGRAM
                    }
                }
                parallelPairs == 2 -> if (allSidesEqual) ShapeKind.RHOMBUS else ShapeKind.PARALLELOGRAM
                else -> if (allSidesEqual) ShapeKind.RHOMBUS else ShapeKind.RECTANGLE
            }
        }
        5 -> if (hasStraightPolygonEdges || avgEdgeFlatness < 0.11f) ShapeKind.PENTAGON else if (pcaRatio >= 0.84f) ShapeKind.CIRCLE else ShapeKind.OVAL
        6 -> if (hasStraightPolygonEdges || avgEdgeFlatness < 0.11f) ShapeKind.HEXAGON else if (pcaRatio >= 0.84f) ShapeKind.CIRCLE else ShapeKind.OVAL
        7, 8 -> if (avgEdgeFlatness < 0.068f) ShapeKind.OCTAGON else if (pcaRatio >= 0.84f) ShapeKind.CIRCLE else ShapeKind.OVAL
        else -> if (pcaRatio >= 0.84f && boxRatio >= 0.80f) ShapeKind.CIRCLE else if (eStd / eMean < 0.24f) ShapeKind.OVAL else ShapeKind.RECTANGLE
    }

    return if (kind == ShapeKind.CIRCLE || kind == ShapeKind.SQUARE || kind == ShapeKind.PENTAGON || kind == ShapeKind.HEXAGON || kind == ShapeKind.OCTAGON) {
        val sq = squareBoundsNorm()
        makeShape(kind, sq[0], sq[1], sq[2], sq[3])
    } else {
        makeShape(kind, lNorm, tNorm, rNorm, bNorm)
    }
}

