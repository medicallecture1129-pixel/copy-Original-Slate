package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class PenStyle {
    BALLPOINT, HARD_TIPPED, FOUNTAIN, PENCIL, MARKER, BRUSH, CALLIGRAPHY
}

@Serializable
enum class HighlighterMode {
    FREEHAND, STRAIGHT, TEXT_HIGHLIGHT, UNDERLINE, STRIKEOUT, SQUIGGLY, WAVE_UNDERLINE
}

@Serializable
enum class SelectionMode {
    BOX, LASSO, STROKE
}

@Serializable
enum class ShapeKind {
    LINE, ARROW, DOUBLE_ARROW,
    RECTANGLE, ROUNDED_RECT, SQUARE, ROUNDED_SQUARE, CIRCLE, OVAL,
    TRIANGLE, RIGHT_TRIANGLE, PENTAGON, HEXAGON, OCTAGON,
    STAR, HEART, DIAMOND, RHOMBUS, TRAPEZOID, PARALLELOGRAM, CALLOUT,
    CURVED_LINE, BRACKET, CHECKMARK, CROSS
}

@Serializable
enum class StrokeDashStyle {
    SOLID, DASHED, DOTTED
}

@Serializable
enum class TextFontChoice {
    ARIAL_SANS, NOTO_SANS_BENGALI, HIND_SILIGURI, SOLAIMAN_STYLE, PLUS_JAKARTA_SANS, JETBRAINS_MONO
}

@Serializable
enum class TextAlignChoice {
    LEFT, CENTER, RIGHT
}

@Serializable
enum class TextVerticalAlign {
    TOP, MIDDLE, BOTTOM
}

@Serializable
enum class StampKind {
    APPROVED, DRAFT, CONFIDENTIAL, IMPORTANT, DATE
}

@Serializable
enum class PageSizeOption {
    A2, A3, A4, A5, B5, LETTER, LEGAL, TABLOID, EXECUTIVE, WIDESCREEN_16_9, STANDARD_4_3
}

@Serializable
enum class PageOrientation {
    PORTRAIT, LANDSCAPE
}

@Serializable
enum class PageTemplate {
    BLANK, RULED, FOUR_LINE, GRID, GRAPH_FINE, DOTTED, ISOMETRIC, CORNELL, MUSIC_STAFF, PLANNER_WEEKLY
}

@Serializable
enum class NotebookCoverStyle {
    NONE, CLASSIC_BLUE, EMERALD_GRID, AMBER_KRAFT, MIDNIGHT_GOLD, MINIMAL_IVORY
}

@Serializable
enum class PageBackgroundKind {
    NONE,
    SOLID_COLOR,
    LINED,
    GRID,
    DOTTED,
    CORNELL,
    CHALKBOARD_GREEN,
    CHALKBOARD_DARK,
    MUSIC_STAFF,
    CHEM_HEX,
    PHYSICS_GRID,
    MATH_COORDINATES,
    ENGLISH_FOUR_LINE,
    CUSTOM_IMAGE
}

@Serializable
data class PageBackgroundSpec(
    val kind: PageBackgroundKind = PageBackgroundKind.NONE,
    val colorArgb: Int = 0xFF1E90E6.toInt(),
    val imagePath: String? = null
)

@Serializable
data class StrokePoint(
    val x: Float,       // normalized 0..1
    val y: Float,       // normalized 0..1
    val pressure: Float = 0.5f,
    val tilt: Float = 0f
)

@Serializable
enum class AnnotationType {
    INK_STROKE,
    HIGHLIGHTER,
    TEXT_BOX,
    STICKY_NOTE,
    SHAPE,
    IMAGE,
    SIGNATURE,
    STAMP,
    STICKER,
    INTERNAL_LINK,
    VOICE_NOTE,
    RESOURCE_OBJECT
}

@Serializable
data class PageAnnotation(
    val id: String,
    val pageIndex: Int,
    val type: AnnotationType,
    val colorArgb: Int,
    val fillColorArgb: Int? = null,
    val strokeWidth: Float = 3.5f,
    val opacity: Float = 1f,
    val layerOrder: Int = 0,
    val isLocked: Boolean = false,
    val groupId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    // Highlighter wave height multiplier (Point 11)
    val highlighterWaveAmplitude: Float = 1.0f,
    // Ink / Highlighter
    val penStyle: PenStyle = PenStyle.BALLPOINT,
    val highlighterMode: HighlighterMode = HighlighterMode.FREEHAND,
    val isSmooth: Boolean = true,
    val points: List<StrokePoint> = emptyList(),
    // Bounding box (normalized 0..1) for TextBox, Shape, Image, Signature, Stamp, Sticker, StickyNote, Link, VoiceNote, ResourceObject
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
    val rotationDeg: Float = 0f,
    val flipX: Boolean = false,
    val flipY: Boolean = false,
    // Shape
    val shapeKind: ShapeKind = ShapeKind.RECTANGLE,
    val dashStyle: StrokeDashStyle = StrokeDashStyle.SOLID,
    val fillOpacity: Float = 0.55f,
    val showCenterPoint: Boolean = false,
    val showIncircle: Boolean = false,
    val showCircumcircle: Boolean = false,
    val geometryDashStyle: StrokeDashStyle = StrokeDashStyle.DASHED,
    val geometryColorArgb: Int? = null,
    val geometryStrokeWidth: Float? = null,
    val centerPointColorArgb: Int? = null,
    val incircleColorArgb: Int? = null,
    val incircleDashStyle: StrokeDashStyle = StrokeDashStyle.DASHED,
    val incircleStrokeWidth: Float? = null,
    val circumcircleColorArgb: Int? = null,
    val circumcircleDashStyle: StrokeDashStyle = StrokeDashStyle.DASHED,
    val circumcircleStrokeWidth: Float? = null,
    // Text / StickyNote / Stamp / Sticker / Link
    val text: String = "",
    val fontChoice: TextFontChoice = TextFontChoice.ARIAL_SANS,
    val fontSizeSp: Float = 16f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val textAlign: TextAlignChoice = TextAlignChoice.LEFT,
    val textVerticalAlign: TextVerticalAlign = TextVerticalAlign.TOP,
    val textHighlightColorArgb: Int? = null,
    val boxBgColorArgb: Int? = null,
    val boxBgOpacity: Float = 1f,
    val boxBorderColorArgb: Int? = null,
    val boxBorderWidth: Float = 1.5f,
    // Image / Signature / VoiceNote file path & crop rect (normalized inside source bitmap 0..1)
    val mediaPath: String? = null,
    val audioDurationMs: Long = 0L,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    // Pro Image Studio (Point 18)
    val imageBrightness: Float = 0f,
    val imageContrast: Float = 1f,
    val imageSaturation: Float = 1f,
    val imageSharpness: Float = 0f,
    val imageFilterName: String = "NONE",
    val imageCornerRadiusDp: Float = 0f,
    val imageBorderWidthDp: Float = 0f,
    val imageBorderColorArgb: Int = 0xFFFFFFFF.toInt(),
    val imageStraightenDeg: Float = 0f,
    // Stamp / Sticker
    val stampKind: StampKind? = null,
    val stickerIconName: String? = null,
    // Internal / External Link target
    val targetDocumentId: String? = null,
    val targetPageIndex: Int? = null,
    val targetUrl: String? = null,
    // Resource Object ID (F25)
    val resourceId: String? = null,
    // Audio-Synced Ink timestamp metadata (Update 7)
    val audioNoteId: String? = null,
    val audioTimestampMs: Long? = null
)

@Serializable
data class PdfTocEntry(
    val title: String,
    val pageIndex: Int,
    val level: Int = 0
)

@Serializable
data class PdfFormField(
    val fieldName: String,
    val fieldType: String, // TEXT, CHECKBOX, RADIO
    val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val value: String = "",
    val isChecked: Boolean = false,
    val options: List<String> = emptyList()
)

@Serializable
data class PdfTextSpan(
    val text: String,
    val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

@Serializable
data class CustomPageSizeSpec(
    val id: String,
    val name: String,
    val width: Float,
    val height: Float,
    val unit: String = "mm" // "mm", "px", "ratio"
) {
    fun toPdfPoints(): Pair<Float, Float> {
        val safeW = width.coerceAtLeast(1f)
        val safeH = height.coerceAtLeast(1f)
        return when (unit.lowercase()) {
            "px" -> (safeW * 72f / 96f).coerceIn(144f, 4000f) to (safeH * 72f / 96f).coerceIn(144f, 4000f)
            "ratio" -> {
                val baseH = 540f
                val wPt = (baseH * (safeW / safeH)).coerceIn(180f, 3200f)
                wPt to baseH
            }
            else -> (safeW * 72f / 25.4f).coerceIn(144f, 4000f) to (safeH * 72f / 25.4f).coerceIn(144f, 4000f)
        }
    }

    fun subtitleLabel(): String {
        val wStr = if (width % 1f == 0f) width.toInt().toString() else "%.1f".format(width)
        val hStr = if (height % 1f == 0f) height.toInt().toString() else "%.1f".format(height)
        return when (unit.lowercase()) {
            "px" -> "${wStr}×${hStr} px"
            "ratio" -> "${wStr}:${hStr}"
            else -> "${wStr}×${hStr} mm"
        }
    }
}

@Serializable
data class PageLayoutConfig(
    val pageSize: PageSizeOption = PageSizeOption.A4,
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val template: PageTemplate = PageTemplate.RULED,
    val pageColorArgb: Int = 0xFFFFFFFF.toInt(),
    val customSizeWidthPt: Float? = null,
    val customSizeHeightPt: Float? = null,
    val customSizeLabel: String? = null
)

data class NormalizedSearchRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class PdfSearchHit(
    val pageIndex: Int,
    val occurrenceInDoc: Int,
    val rects: List<NormalizedSearchRect> = emptyList()
)

@Serializable
data class EmbeddedMetadataPayload(
    val version: Int = 2,
    val annotations: List<PageAnnotation> = emptyList(),
    val pageBackgrounds: Map<Int, PageBackgroundSpec> = emptyMap(),
    val pageLayout: PageLayoutConfig? = null
)

object ShapeGeometryRules {
    /**
     * Shapes that keep locked 1:1 visual proportions vs free-aspect shapes (Point 15).
     */
    fun isFixedAspectRatio(kind: ShapeKind): Boolean = when (kind) {
        ShapeKind.CIRCLE,
        ShapeKind.SQUARE,
        ShapeKind.ROUNDED_SQUARE,
        ShapeKind.TRIANGLE,
        ShapeKind.PENTAGON,
        ShapeKind.HEXAGON,
        ShapeKind.OCTAGON,
        ShapeKind.STAR,
        ShapeKind.HEART,
        ShapeKind.DIAMOND,
        ShapeKind.RHOMBUS,
        ShapeKind.CHECKMARK -> true
        else -> false
    }

    fun supportsCenterPoint(kind: ShapeKind): Boolean = when (kind) {
        ShapeKind.CIRCLE,
        ShapeKind.OVAL,
        ShapeKind.TRIANGLE,
        ShapeKind.RIGHT_TRIANGLE,
        ShapeKind.RECTANGLE,
        ShapeKind.ROUNDED_RECT,
        ShapeKind.SQUARE,
        ShapeKind.ROUNDED_SQUARE,
        ShapeKind.PENTAGON,
        ShapeKind.HEXAGON,
        ShapeKind.OCTAGON,
        ShapeKind.STAR,
        ShapeKind.HEART,
        ShapeKind.DIAMOND,
        ShapeKind.RHOMBUS -> true
        else -> false
    }

    fun supportsIncircle(kind: ShapeKind, normWidth: Float = 1f, normHeight: Float = 1f, pageAspect: Float = 0.707f): Boolean = when (kind) {
        ShapeKind.TRIANGLE,
        ShapeKind.RIGHT_TRIANGLE,
        ShapeKind.DIAMOND,
        ShapeKind.RHOMBUS,
        ShapeKind.SQUARE,
        ShapeKind.ROUNDED_SQUARE,
        ShapeKind.PENTAGON,
        ShapeKind.HEXAGON,
        ShapeKind.OCTAGON -> true
        ShapeKind.RECTANGLE,
        ShapeKind.ROUNDED_RECT -> {
            val w = kotlin.math.abs(normWidth) * pageAspect
            val h = kotlin.math.abs(normHeight)
            val mn = kotlin.math.min(w, h)
            val mx = kotlin.math.max(w, h)
            mn > 1e-4f && mx <= mn * 1.15f
        }
        else -> false
    }

    fun supportsCircumcircle(kind: ShapeKind): Boolean = when (kind) {
        ShapeKind.TRIANGLE,
        ShapeKind.RIGHT_TRIANGLE,
        ShapeKind.RECTANGLE,
        ShapeKind.ROUNDED_RECT,
        ShapeKind.SQUARE,
        ShapeKind.ROUNDED_SQUARE,
        ShapeKind.PENTAGON,
        ShapeKind.HEXAGON,
        ShapeKind.OCTAGON -> true
        else -> false
    }
}

