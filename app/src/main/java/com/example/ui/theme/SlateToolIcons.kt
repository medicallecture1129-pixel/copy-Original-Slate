package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.model.HighlighterMode
import com.example.model.PenStyle
import com.example.model.ShapeKind
import com.example.model.TextFontChoice
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class EditorToolSampleDesign(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val previewKind: SlateToolIconKind
) {
    fun localizedName(isBn: Boolean): String = if (isBn) nameBn else nameEn
}

object EditorToolSampleCatalog {
    fun slotFor(kind: SlateToolIconKind): EditorToolbarIconSlot? = when (kind) {
        SlateToolIconKind.HAND_PAN -> EditorToolbarIconSlot.HAND_PAN
        SlateToolIconKind.SELECT_BOX, SlateToolIconKind.SELECT_LASSO, SlateToolIconKind.SELECT_STROKE -> EditorToolbarIconSlot.SELECT
        SlateToolIconKind.PEN_BALLPOINT,
        SlateToolIconKind.PEN_HARD_TIP,
        SlateToolIconKind.PEN_FOUNTAIN,
        SlateToolIconKind.PEN_PENCIL,
        SlateToolIconKind.PEN_MARKER,
        SlateToolIconKind.PEN_BRUSH,
        SlateToolIconKind.PEN_CALLIGRAPHY -> EditorToolbarIconSlot.PEN
        SlateToolIconKind.HIGHLIGHTER -> EditorToolbarIconSlot.HIGHLIGHTER
        SlateToolIconKind.ERASER_STROKE, SlateToolIconKind.ERASER_PIXEL -> EditorToolbarIconSlot.ERASER
        SlateToolIconKind.LASER_POINTER -> EditorToolbarIconSlot.LASER
        SlateToolIconKind.TEXT_STYLE -> EditorToolbarIconSlot.TEXT
        SlateToolIconKind.SHAPES_DEFAULT -> EditorToolbarIconSlot.SHAPES
        SlateToolIconKind.INSERT_PLUS -> EditorToolbarIconSlot.INSERT
        SlateToolIconKind.TREASURE_BOX -> EditorToolbarIconSlot.TREASURE_BOX
        SlateToolIconKind.ADD_PAGE -> EditorToolbarIconSlot.ADD_PAGE
        else -> null
    }

    fun samplesFor(slot: EditorToolbarIconSlot): List<EditorToolSampleDesign> = when (slot) {
        EditorToolbarIconSlot.HAND_PAN -> listOf(
            EditorToolSampleDesign("pan_open_palm", "Open Palm", "খোলা হাত", SlateToolIconKind.HAND_PAN),
            EditorToolSampleDesign("pan_grab_hand", "Grab Fist", "মুষ্টি ড্র্যাগ", SlateToolIconKind.HAND_PAN),
            EditorToolSampleDesign("pan_move_arrows", "4-Way Pan", "৪-দিক মুভ", SlateToolIconKind.HAND_PAN),
            EditorToolSampleDesign("pan_touch_glide", "Touch Glide", "টাচ সোয়াইপ", SlateToolIconKind.HAND_PAN)
        )
        EditorToolbarIconSlot.SELECT -> listOf(
            EditorToolSampleDesign("sel_marquee", "Marquee Box", "ড্যাশড বক্স", SlateToolIconKind.SELECT_BOX),
            EditorToolSampleDesign("sel_corner_brackets", "Corner Snap", "কর্নার ফ্রেম", SlateToolIconKind.SELECT_BOX),
            EditorToolSampleDesign("sel_magic_spark", "Magic Select", "ম্যাজিক সিলেক্ট", SlateToolIconKind.SELECT_BOX),
            EditorToolSampleDesign("sel_cursor_pointer", "Precision Pointer", "তীক্ষ্ণ পয়েন্টার", SlateToolIconKind.SELECT_BOX)
        )
        EditorToolbarIconSlot.PEN -> listOf(
            EditorToolSampleDesign("pen_classic_nib", "Studio Classic", "স্টুডিও ক্লাসিক", SlateToolIconKind.PEN_FOUNTAIN),
            EditorToolSampleDesign("pen_grip_banded", "Executive Ring", "গোল্ড রিং", SlateToolIconKind.PEN_FOUNTAIN),
            EditorToolSampleDesign("pen_hex_architect", "Tech Hex", "টেক ড্রাফটিং", SlateToolIconKind.PEN_FOUNTAIN),
            EditorToolSampleDesign("pen_minimal_needle", "Minimal Flow", "স্লিম নিডল", SlateToolIconKind.PEN_FOUNTAIN)
        )
        EditorToolbarIconSlot.HIGHLIGHTER -> listOf(
            EditorToolSampleDesign("hl_chisel", "Chisel Ribbon", "চিসেল রিবন", SlateToolIconKind.HIGHLIGHTER),
            EditorToolSampleDesign("hl_broad_wave", "Wavy Glow", "ঢেউ হাইলাইট", SlateToolIconKind.HIGHLIGHTER),
            EditorToolSampleDesign("hl_dual_cap", "Dual Cap", "ডুয়াল ক্যাপ", SlateToolIconKind.HIGHLIGHTER),
            EditorToolSampleDesign("hl_slim_neon", "Slim Neon", "স্লিম নিয়ন", SlateToolIconKind.HIGHLIGHTER)
        )
        EditorToolbarIconSlot.ERASER -> listOf(
            EditorToolSampleDesign("era_block", "Rubber Sleeve", "ক্লাসিক ইরেজার", SlateToolIconKind.ERASER_STROKE),
            EditorToolSampleDesign("era_angled_wedge", "Beveled Wedge", "তির্যক ইরেজার", SlateToolIconKind.ERASER_STROKE),
            EditorToolSampleDesign("era_brush_sweep", "Dust Sweep", "ডাস্ট সুইপ", SlateToolIconKind.ERASER_STROKE),
            EditorToolSampleDesign("era_grid_clean", "Clean Grid", "গ্রিড ক্লিন", SlateToolIconKind.ERASER_STROKE)
        )
        EditorToolbarIconSlot.LASER -> listOf(
            EditorToolSampleDesign("las_wand", "Presenter Wand", "প্রেজেন্টার ওয়ান্ড", SlateToolIconKind.LASER_POINTER),
            EditorToolSampleDesign("las_crosshair", "Target Reticle", "টার্গেট রেটিকল", SlateToolIconKind.LASER_POINTER),
            EditorToolSampleDesign("las_comet", "Comet Beam", "ধূমকেতু রশ্মি", SlateToolIconKind.LASER_POINTER),
            EditorToolSampleDesign("las_orb", "Pulse Beacon", "পালস রিং", SlateToolIconKind.LASER_POINTER)
        )
        EditorToolbarIconSlot.TEXT -> listOf(
            EditorToolSampleDesign("txt_dashed", "Dashed Box T", "ড্যাশড বক্স T", SlateToolIconKind.TEXT_STYLE),
            EditorToolSampleDesign("txt_solid_card", "Solid Card Aa", "কার্ড ব্যাজ Aa", SlateToolIconKind.TEXT_STYLE),
            EditorToolSampleDesign("txt_serif_badge", "Editorial Serif", "বুক সেরিফ", SlateToolIconKind.TEXT_STYLE),
            EditorToolSampleDesign("txt_cursor_bar", "Cursor Bar T|", "টাইপ কার্সর T|", SlateToolIconKind.TEXT_STYLE)
        )
        EditorToolbarIconSlot.SHAPES -> listOf(
            EditorToolSampleDesign("shp_trio", "Classic Trio", "ক্লাসিক ৩ শেপ", SlateToolIconKind.SHAPES_DEFAULT),
            EditorToolSampleDesign("shp_nested_geo", "Hex & Orbit", "হেক্সাগন অরবিট", SlateToolIconKind.SHAPES_DEFAULT),
            EditorToolSampleDesign("shp_ruler_angle", "Set Square", "জ্যামিতিক রুলার", SlateToolIconKind.SHAPES_DEFAULT),
            EditorToolSampleDesign("shp_3d_cube", "3D Cube", "থ্রি-ডি কিউব", SlateToolIconKind.SHAPES_DEFAULT)
        )
        EditorToolbarIconSlot.INSERT -> listOf(
            EditorToolSampleDesign("ins_badge", "Media + Badge", "মিডিয়া + ব্যাজ", SlateToolIconKind.INSERT_PLUS),
            EditorToolSampleDesign("ins_grid_plus", "4-Tile Grid", "৪-টাইল প্লাস", SlateToolIconKind.INSERT_PLUS),
            EditorToolSampleDesign("ins_layer_stack", "Layer Stack", "লেয়ার স্ট্যাক", SlateToolIconKind.INSERT_PLUS),
            EditorToolSampleDesign("ins_clean_ring", "Ringed Plus", "রিং প্লাস", SlateToolIconKind.INSERT_PLUS)
        )
        EditorToolbarIconSlot.TREASURE_BOX -> listOf(
            EditorToolSampleDesign("tr_chest", "Golden Chest", "সোনালী বাক্স", SlateToolIconKind.TREASURE_BOX),
            EditorToolSampleDesign("tr_briefcase", "Studio Kit", "স্টুডিও কিট", SlateToolIconKind.TREASURE_BOX),
            EditorToolSampleDesign("tr_vault_gem", "Gem Vault", "রত্ন ভল্ট", SlateToolIconKind.TREASURE_BOX),
            EditorToolSampleDesign("tr_drawer_grid", "Tool Drawer", "টুল ড্রয়ার", SlateToolIconKind.TREASURE_BOX)
        )
        EditorToolbarIconSlot.ADD_PAGE -> listOf(
            EditorToolSampleDesign("pg_fold", "Folded Sheet", "ভাঁজ করা পেজ", SlateToolIconKind.ADD_PAGE),
            EditorToolSampleDesign("pg_stack", "Stacked Sheets", "স্তূপীকৃত পেজ", SlateToolIconKind.ADD_PAGE),
            EditorToolSampleDesign("pg_ruled_pad", "Spiral Pad", "স্পাইরাল প্যাড", SlateToolIconKind.ADD_PAGE),
            EditorToolSampleDesign("pg_tab_slide", "Slide Frame", "স্লাইড ফ্রেম", SlateToolIconKind.ADD_PAGE)
        )
    }

    fun resolveSampleId(
        kind: SlateToolIconKind,
        custom: ThemeCustomizationSpec,
        overrideSampleId: String?
    ): String? {
        if (!overrideSampleId.isNullOrBlank()) return overrideSampleId
        val slot = slotFor(kind) ?: return null
        return custom.toolIconOverrides[slot] ?: slot.defaultSampleId
    }
}

enum class SlateToolIconKind {
    HAND_PAN,
    SELECT_BOX,
    SELECT_LASSO,
    SELECT_STROKE,
    PEN_BALLPOINT,
    PEN_HARD_TIP,
    PEN_FOUNTAIN,
    PEN_PENCIL,
    PEN_MARKER,
    PEN_BRUSH,
    PEN_CALLIGRAPHY,
    HIGHLIGHTER,
    ERASER_STROKE,
    ERASER_PIXEL,
    LASER_POINTER,
    TEXT_STYLE,
    SHAPES_DEFAULT,
    INSERT_PLUS,
    INSERT_IMAGE,
    INSERT_SIGNATURE,
    INSERT_STAMP,
    INSERT_STICKER,
    INSERT_LINK,
    INSERT_VOICE_NOTE,
    INSERT_STICKY_NOTE,
    TREASURE_BOX,
    ADD_PAGE
}

fun PenStyle.toSlateToolIconKind(): SlateToolIconKind = when (this) {
    PenStyle.BALLPOINT -> SlateToolIconKind.PEN_BALLPOINT
    PenStyle.HARD_TIPPED -> SlateToolIconKind.PEN_HARD_TIP
    PenStyle.FOUNTAIN -> SlateToolIconKind.PEN_FOUNTAIN
    PenStyle.PENCIL -> SlateToolIconKind.PEN_PENCIL
    PenStyle.MARKER -> SlateToolIconKind.PEN_MARKER
    PenStyle.BRUSH -> SlateToolIconKind.PEN_BRUSH
    PenStyle.CALLIGRAPHY -> SlateToolIconKind.PEN_CALLIGRAPHY
}

fun TextFontChoice.toComposeFontFamily(): FontFamily = when (this) {
    TextFontChoice.ARIAL_SANS -> FontFamily.SansSerif
    TextFontChoice.NOTO_SANS_BENGALI -> NotoSansBengaliFamily
    TextFontChoice.HIND_SILIGURI -> HindSiliguriFamily
    TextFontChoice.SOLAIMAN_STYLE -> NotoSansBengaliFamily
    TextFontChoice.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
    TextFontChoice.JETBRAINS_MONO -> JetBrainsMonoFamily
}

/**
 * High-craft, layered 48x48 vector tool icons designed around each tool's exact name
 * and function, automatically harmonizing with the active SLATE theme in Light & Dark modes.
 */
@Composable
fun SlateToolSvgIcon(
    kind: SlateToolIconKind,
    modifier: Modifier = Modifier,
    dynamicColor: Color = Color.Unspecified,
    isSelected: Boolean = false,
    textFontChoice: TextFontChoice = TextFontChoice.ARIAL_SANS,
    textGlyphSize: TextUnit = 15.sp,
    sampleIdOverride: String? = null,
    highlighterMode: HighlighterMode = HighlighterMode.FREEHAND,
    shapeKind: ShapeKind? = null
) {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val toolStyle = custom.toolIconStyle
    val resolvedSampleId = EditorToolSampleCatalog.resolveSampleId(kind, custom, sampleIdOverride)
    val isDarkSurface = slateTheme.solidDockBg.luminance() < 0.45f
    val selectAnim by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "slate_tool_icon_select"
    )

    val safeModifier = modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
    if (kind == SlateToolIconKind.TEXT_STYLE) {
        val textSample = resolvedSampleId ?: "txt_dashed"
        val safeInk = when {
            dynamicColor == Color.Unspecified -> if (toolStyle == com.example.data.preferences.SlateToolIconStyle.NEON_CYBER) slateTheme.accent else slateTheme.text
            !isDarkSurface && dynamicColor.luminance() > 0.88f -> slateTheme.text
            isDarkSurface && dynamicColor.luminance() < 0.12f -> Color(0xFFF1F5F9)
            else -> dynamicColor
        }
        val frameColor = when {
            toolStyle == com.example.data.preferences.SlateToolIconStyle.NEON_CYBER -> slateTheme.accent
            isSelected -> slateTheme.accent
            else -> slateTheme.muted.copy(alpha = 0.72f)
        }
        Box(modifier = safeModifier, contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val u = minOf(size.width, size.height) / 48f
                val ox = (size.width - 48f * u) * 0.5f
                val oy = (size.height - 48f * u) * 0.5f
                fun px(v: Float) = ox + v * u
                fun py(v: Float) = oy + v * u
                val sw = (1.7f * u * if (toolStyle == com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE) 1.2f else 1f).coerceAtLeast(1.2f)
                if (toolStyle == com.example.data.preferences.SlateToolIconStyle.NEON_CYBER) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(frameColor.copy(alpha = if (isSelected) 0.42f else 0.22f), Color.Transparent),
                            radius = 23f * u
                        ),
                        radius = 23f * u,
                        center = Offset(px(24f), py(24f))
                    )
                }
                when (textSample) {
                    "txt_solid_card" -> {
                        drawRoundRect(
                            color = frameColor.copy(alpha = if (isSelected) 0.24f else 0.12f),
                            topLeft = Offset(px(7.5f), py(8.5f)),
                            size = Size(33f * u, 31f * u),
                            cornerRadius = CornerRadius(7f * u, 7f * u)
                        )
                        drawRoundRect(
                            color = frameColor,
                            topLeft = Offset(px(7.5f), py(8.5f)),
                            size = Size(33f * u, 31f * u),
                            cornerRadius = CornerRadius(7f * u, 7f * u),
                            style = Stroke(width = sw * 1.1f)
                        )
                    }
                    "txt_serif_badge" -> {
                        drawLine(frameColor, Offset(px(9f), py(9.5f)), Offset(px(39f), py(9.5f)), strokeWidth = sw * 1.25f, cap = StrokeCap.Round)
                        drawLine(frameColor, Offset(px(9f), py(38.5f)), Offset(px(39f), py(38.5f)), strokeWidth = sw * 1.25f, cap = StrokeCap.Round)
                        drawCircle(slateTheme.secondary, radius = 2.1f * u, center = Offset(px(39f), py(9.5f)))
                    }
                    "txt_cursor_bar" -> {
                        drawRoundRect(
                            color = frameColor.copy(alpha = 0.08f),
                            topLeft = Offset(px(8f), py(9f)),
                            size = Size(32f * u, 30f * u),
                            cornerRadius = CornerRadius(5f * u, 5f * u)
                        )
                        drawLine(
                            color = slateTheme.accent,
                            start = Offset(px(34f), py(13f)),
                            end = Offset(px(34f), py(35f)),
                            strokeWidth = (2.3f * u).coerceAtLeast(1.6f),
                            cap = StrokeCap.Round
                        )
                    }
                    else -> {
                        drawRoundRect(
                            color = frameColor.copy(alpha = if (isSelected) 0.16f else 0.07f),
                            topLeft = Offset(px(8.5f), py(8.5f)),
                            size = Size(31f * u, 31f * u),
                            cornerRadius = CornerRadius(4f * u, 4f * u)
                        )
                        drawRoundRect(
                            color = frameColor,
                            topLeft = Offset(px(8.5f), py(8.5f)),
                            size = Size(31f * u, 31f * u),
                            cornerRadius = CornerRadius(4f * u, 4f * u),
                            style = Stroke(
                                width = sw,
                                pathEffect = if (toolStyle == com.example.data.preferences.SlateToolIconStyle.FLAT_MINIMAL) null else PathEffect.dashPathEffect(floatArrayOf(3.5f * u, 2.5f * u))
                            )
                        )
                        if (toolStyle != com.example.data.preferences.SlateToolIconStyle.FLAT_MINIMAL) {
                            val dotR = 2.0f * u
                            listOf(
                                Offset(px(8.5f), py(8.5f)),
                                Offset(px(39.5f), py(8.5f)),
                                Offset(px(8.5f), py(39.5f)),
                                Offset(px(39.5f), py(39.5f))
                            ).forEach { c ->
                                drawCircle(color = if (isDarkSurface) Color(0xFF0F172A) else Color.White, radius = dotR, center = c)
                                drawCircle(color = frameColor, radius = dotR, center = c, style = Stroke(sw * 0.85f))
                            }
                        }
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 1.dp)
            ) {
                Text(
                    text = when (textSample) {
                        "txt_solid_card" -> "Aa"
                        else -> "T"
                    },
                    color = safeInk,
                    fontFamily = when (textSample) {
                        "txt_serif_badge" -> FontFamily.Serif
                        "txt_cursor_bar" -> JetBrainsMonoFamily
                        else -> textFontChoice.toComposeFontFamily()
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (textSample == "txt_solid_card") (textGlyphSize.value * 0.82f).sp else textGlyphSize,
                    lineHeight = textGlyphSize
                )
                if (textSample == "txt_dashed" || textSample == "txt_serif_badge") {
                    Spacer(Modifier.height(1.dp))
                    Box(
                        modifier = Modifier
                            .width((10f + 4f * selectAnim).dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(safeInk.copy(alpha = 0.9f))
                    )
                }
            }
        }
        return
    }

    Canvas(modifier = safeModifier) {
        val sx = size.width / 48f
        val sy = size.height / 48f
        val u = minOf(sx, sy)
        val ox = (size.width - 48f * u) * 0.5f
        val oy = (size.height - 48f * u) * 0.5f

        fun px(v: Float) = ox + v * u
        fun py(v: Float) = oy + v * u
        fun pt(x: Float, y: Float) = Offset(px(x), py(y))
        val strokeMul = when (toolStyle) {
            com.example.data.preferences.SlateToolIconStyle.FLAT_MINIMAL -> 0.82f
            com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE -> 1.18f
            else -> 1.0f
        }
        fun sw(w: Float) = (w * u * strokeMul).coerceAtLeast(1.1f)

        val outline = when (toolStyle) {
            com.example.data.preferences.SlateToolIconStyle.NEON_CYBER ->
                if (isSelected) slateTheme.accent else slateTheme.accent.copy(alpha = 0.86f)
            com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE ->
                if (isDarkSurface) Color(0xFFFDE68A) else Color(0xFF1E1B4B)
            com.example.data.preferences.SlateToolIconStyle.FLAT_MINIMAL ->
                if (isDarkSurface) Color(0xFFE2E8F0) else Color(0xFF334155)
            com.example.data.preferences.SlateToolIconStyle.REALISTIC_STUDIO ->
                if (isDarkSurface) Color(0xFFF1F5F9) else Color(0xFF0F172A)
        }
        val barrelLight = when (toolStyle) {
            com.example.data.preferences.SlateToolIconStyle.NEON_CYBER -> Color(0xFF0D1322)
            com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE ->
                if (isDarkSurface) Color(0xFF1F2430) else Color(0xFFFFFBF0)
            else -> if (isDarkSurface) Color(0xFF1E293B) else Color(0xFFFFFFFF)
        }
        val barrelMid = if (isDarkSurface) Color(0xFF475569) else Color(0xFFE2E8F0)
        val metallicSilver = when (toolStyle) {
            com.example.data.preferences.SlateToolIconStyle.NEON_CYBER -> slateTheme.secondary.copy(alpha = 0.72f)
            com.example.data.preferences.SlateToolIconStyle.FLAT_MINIMAL ->
                if (isDarkSurface) Color(0xFF64748B) else Color(0xFFCBD5E1)
            else -> if (isDarkSurface) Color(0xFFE2E8F0) else Color(0xFFDCE4EF)
        }
        val themeAccent = slateTheme.accent
        val inkColor = when {
            dynamicColor == Color.Unspecified -> themeAccent
            isDarkSurface && dynamicColor.luminance() < 0.08f -> Color(0xFF334155)
            !isDarkSurface && dynamicColor.luminance() > 0.90f -> Color(0xFFF8FAFC)
            else -> dynamicColor
        }

        if (toolStyle == com.example.data.preferences.SlateToolIconStyle.NEON_CYBER) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(inkColor.copy(alpha = if (isSelected) 0.42f else 0.22f), Color.Transparent),
                    center = pt(24f, 24f),
                    radius = 22f * u
                ),
                radius = 22f * u,
                center = pt(24f, 24f)
            )
        } else if (toolStyle == com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE && isSelected) {
            drawCircle(
                color = themeAccent.copy(alpha = 0.35f),
                radius = 21.5f * u,
                center = pt(24f, 24f),
                style = Stroke(width = 1.3f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * u, 3f * u)))
            )
        }

        val isWritingTool = kind in setOf(
            SlateToolIconKind.PEN_BALLPOINT,
            SlateToolIconKind.PEN_HARD_TIP,
            SlateToolIconKind.PEN_FOUNTAIN,
            SlateToolIconKind.PEN_PENCIL,
            SlateToolIconKind.PEN_MARKER,
            SlateToolIconKind.PEN_BRUSH,
            SlateToolIconKind.PEN_CALLIGRAPHY,
            SlateToolIconKind.HIGHLIGHTER,
            SlateToolIconKind.ERASER_STROKE,
            SlateToolIconKind.ERASER_PIXEL
        )
        val pivot = Offset(px(24f), py(24f))
        val liftY = if (isWritingTool) -0.9f * u * selectAnim else 0f
        val tiltDeg = if (isWritingTool) -2.5f * selectAnim else 0f
        val scaleF = 1f + 0.045f * selectAnim

        withTransform({
            translate(left = 0f, top = liftY)
            scale(scaleX = scaleF, scaleY = scaleF, pivot = pivot)
            if (tiltDeg != 0f) rotate(degrees = tiltDeg, pivot = pivot)
        }) {
            when (kind) {
                SlateToolIconKind.HAND_PAN -> {
                    val handFill = if (isDarkSurface) Color(0xFF334155) else Color(0xFFF8FAFC)
                    val palmTint = themeAccent.copy(alpha = if (isDarkSurface) 0.24f else 0.14f)
                    when (resolvedSampleId) {
                        "pan_grab_hand" -> {
                            // Closed gripping fist + tactile drag arc
                            val fist = Path().apply {
                                moveTo(px(14f), py(21f))
                                cubicTo(px(14f), py(14f), px(20f), py(12f), px(26f), py(12.5f))
                                cubicTo(px(33f), py(13f), px(37f), py(17f), px(37f), py(25f))
                                cubicTo(px(37f), py(34f), px(32f), py(39f), px(24.5f), py(39f))
                                cubicTo(px(17f), py(39f), px(11.5f), py(33f), px(11f), py(25f))
                                cubicTo(px(10.8f), py(21.8f), px(12.2f), py(20.5f), px(14f), py(21f))
                                close()
                            }
                            drawPath(fist, handFill)
                            drawPath(fist, palmTint)
                            drawPath(fist, outline, style = Stroke(sw(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawLine(outline, pt(19.5f, 13.5f), pt(19.5f, 22f), strokeWidth = sw(1.9f), cap = StrokeCap.Round)
                            drawLine(outline, pt(25f, 13f), pt(25f, 22f), strokeWidth = sw(1.9f), cap = StrokeCap.Round)
                            drawLine(outline, pt(30.5f, 14.5f), pt(30.5f, 22.5f), strokeWidth = sw(1.9f), cap = StrokeCap.Round)
                            drawLine(themeAccent, pt(17f, 28.5f), pt(31f, 28.5f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                        }
                        "pan_move_arrows" -> {
                            // 4-way pan cross arrows + center grab orb
                            drawLine(outline, pt(24f, 8.5f), pt(24f, 39.5f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                            drawLine(outline, pt(8.5f, 24f), pt(39.5f, 24f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                            val n = poly(::px, ::py, 24f to 6.5f, 19f to 13f, 29f to 13f)
                            val s = poly(::px, ::py, 24f to 41.5f, 19f to 35f, 29f to 35f)
                            val w = poly(::px, ::py, 6.5f to 24f, 13f to 19f, 13f to 29f)
                            val e = poly(::px, ::py, 41.5f to 24f, 35f to 19f, 35f to 29f)
                            listOf(n, s, w, e).forEach { arr -> drawPath(arr, themeAccent) }
                            drawCircle(barrelLight, radius = 5.4f * u, center = pt(24f, 24f))
                            drawCircle(themeAccent, radius = 5.4f * u, center = pt(24f, 24f), style = Stroke(sw(2.2f)))
                            drawCircle(themeAccent, radius = 2.0f * u, center = pt(24f, 24f))
                        }
                        "pan_touch_glide" -> {
                            // Pointing touch-swipe finger + horizontal glide motion arcs
                            drawArc(
                                color = themeAccent.copy(alpha = 0.85f),
                                startAngle = 210f,
                                sweepAngle = 120f,
                                useCenter = false,
                                topLeft = pt(10f, 6.5f),
                                size = Size(28f * u, 16f * u),
                                style = Stroke(sw(2.2f), cap = StrokeCap.Round)
                            )
                            val touchFinger = Path().apply {
                                moveTo(px(21f), py(23.5f))
                                lineTo(px(21f), py(14.5f))
                                cubicTo(px(21f), py(12.2f), px(25.5f), py(12.2f), px(25.5f), py(14.5f))
                                lineTo(px(25.5f), py(22f))
                                lineTo(px(33f), py(23f))
                                cubicTo(px(36f), py(23.6f), px(37f), py(26f), px(36f), py(30.5f))
                                cubicTo(px(35f), py(37f), px(31f), py(41f), px(24f), py(41f))
                                cubicTo(px(18f), py(41f), px(14f), py(36.5f), px(13f), py(30f))
                                lineTo(px(12f), py(25.5f))
                                cubicTo(px(12f), py(23.5f), px(15f), py(23f), px(17f), py(24.8f))
                                lineTo(px(21f), py(28f))
                                close()
                            }
                            drawPath(touchFinger, handFill)
                            drawPath(touchFinger, palmTint)
                            drawPath(touchFinger, outline, style = Stroke(sw(2.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawCircle(themeAccent, radius = 2.6f * u, center = pt(23.2f, 15.2f))
                        }
                        else -> {
                            val p = Path().apply {
                                moveTo(px(17.5f), py(24.5f))
                                lineTo(px(17.5f), py(12.2f))
                                cubicTo(px(17.5f), py(10.7f), px(18.6f), py(9.6f), px(20f), py(9.6f))
                                cubicTo(px(21.4f), py(9.6f), px(22.5f), py(10.7f), px(22.5f), py(12.2f))
                                lineTo(px(22.5f), py(21.5f))
                                lineTo(px(22.5f), py(8.6f))
                                cubicTo(px(22.5f), py(7.1f), px(23.6f), py(6f), px(25f), py(6f))
                                cubicTo(px(26.4f), py(6f), px(27.5f), py(7.1f), px(27.5f), py(8.6f))
                                lineTo(px(27.5f), py(21.5f))
                                lineTo(px(27.5f), py(10.6f))
                                cubicTo(px(27.5f), py(9.2f), px(28.6f), py(8.1f), px(30f), py(8.1f))
                                cubicTo(px(31.4f), py(8.1f), px(32.5f), py(9.2f), px(32.5f), py(10.6f))
                                lineTo(px(32.5f), py(22f))
                                lineTo(px(32.5f), py(14.5f))
                                cubicTo(px(32.5f), py(13.2f), px(33.5f), py(12.2f), px(34.8f), py(12.2f))
                                cubicTo(px(36.1f), py(12.2f), px(37.2f), py(13.2f), px(37.2f), py(14.5f))
                                lineTo(px(37.2f), py(28.5f))
                                cubicTo(px(37.2f), py(35.5f), px(32f), py(41f), px(25f), py(41f))
                                cubicTo(px(19.8f), py(41f), px(16f), py(38f), px(13.8f), py(33.6f))
                                lineTo(px(10.2f), py(25.8f))
                                cubicTo(px(9.5f), py(24.4f), px(10.2f), py(22.8f), px(11.6f), py(22.2f))
                                cubicTo(px(12.9f), py(21.6f), px(14.4f), py(22.2f), px(15.1f), py(23.4f))
                                lineTo(px(17.5f), py(27.5f))
                                close()
                            }
                            drawPath(p, color = handFill)
                            drawPath(p, color = palmTint)
                            drawPath(p, color = outline, style = Stroke(sw(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val palmCrease = Path().apply {
                                moveTo(px(21f), py(28.5f))
                                quadraticTo(px(26.5f), py(27.2f), px(31.5f), py(31f))
                            }
                            drawPath(palmCrease, color = themeAccent.copy(alpha = 0.72f), style = Stroke(sw(1.8f), cap = StrokeCap.Round))
                        }
                    }
                }

                SlateToolIconKind.SELECT_BOX -> {
                    val marqueeCol = themeAccent
                    when (resolvedSampleId) {
                        "sel_corner_brackets" -> {
                            // 4 precision L-brackets + center focus cross
                            val s = 7.5f
                            val l = 9f
                            val r = 39f
                            val t = 9f
                            val b = 39f
                            listOf(
                                pt(l, t + s) to pt(l, t) to pt(l + s, t),
                                pt(r - s, t) to pt(r, t) to pt(r, t + s),
                                pt(l, b - s) to pt(l, b) to pt(l + s, b),
                                pt(r - s, b) to pt(r, b) to pt(r, b - s)
                            ).forEach { (p12, p3) ->
                                val (p1, p2) = p12
                                val bp = Path().apply { moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y) }
                                drawPath(bp, marqueeCol, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            drawRoundRect(marqueeCol.copy(alpha = 0.16f), pt(15f, 15f), Size(18f * u, 18f * u), CornerRadius(3f * u, 3f * u))
                            drawCircle(marqueeCol, radius = 3.2f * u, center = pt(24f, 24f))
                        }
                        "sel_magic_spark" -> {
                            drawRoundRect(marqueeCol.copy(alpha = 0.14f), pt(8.5f, 10.5f), Size(25f * u, 25f * u), CornerRadius(5f * u, 5f * u))
                            drawRoundRect(
                                marqueeCol,
                                pt(8.5f, 10.5f),
                                Size(25f * u, 25f * u),
                                CornerRadius(5f * u, 5f * u),
                                style = Stroke(sw(2.2f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.8f * u, 3.2f * u)))
                            )
                            val spark = poly(::px, ::py, 34.5f to 8f, 36.2f to 13.8f, 42f to 15.5f, 36.2f to 17.2f, 34.5f to 23f, 32.8f to 17.2f, 27f to 15.5f, 32.8f to 13.8f)
                            drawPath(spark, slateTheme.secondary)
                            drawCircle(marqueeCol, radius = 2.5f * u, center = pt(21f, 23f))
                        }
                        "sel_cursor_pointer" -> {
                            drawCircle(marqueeCol.copy(alpha = 0.2f), radius = 8.5f * u, center = pt(15f, 15f))
                            drawCircle(marqueeCol, radius = 8.5f * u, center = pt(15f, 15f), style = Stroke(sw(2.0f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * u, 2.5f * u))))
                            val cursor = poly(::px, ::py, 15f to 13f, 17f to 39f, 24.5f to 32f, 30f to 41f, 34f to 38.8f, 28.5f to 29.8f, 38f to 28.2f)
                            drawPath(cursor, Color.White)
                            drawPath(cursor, outline, style = Stroke(sw(2.3f), join = StrokeJoin.Round))
                        }
                        else -> {
                            drawRoundRect(
                                color = marqueeCol.copy(alpha = 0.16f),
                                topLeft = pt(8.5f, 8.5f),
                                size = Size(24f * u, 24f * u),
                                cornerRadius = CornerRadius(3f * u, 3f * u)
                            )
                            drawRoundRect(
                                color = marqueeCol,
                                topLeft = pt(8.5f, 8.5f),
                                size = Size(24f * u, 24f * u),
                                cornerRadius = CornerRadius(3f * u, 3f * u),
                                style = Stroke(
                                    width = sw(2.4f),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.2f * u, 3.0f * u))
                                )
                            )
                            listOf(pt(8.5f, 8.5f), pt(32.5f, 8.5f), pt(8.5f, 32.5f)).forEach { corner ->
                                drawCircle(barrelLight, radius = 2.3f * u, center = corner)
                                drawCircle(marqueeCol, radius = 2.3f * u, center = corner, style = Stroke(sw(1.6f)))
                            }
                            val cursor = poly(::px, ::py, 25.5f to 21.5f, 25.5f to 40f, 30.6f to 35.4f, 34.4f to 42f, 37.8f to 40.2f, 34f to 33.6f, 40.2f to 33f)
                            drawPath(cursor, Color.White)
                            drawPath(cursor, Color(0xFF0F172A), style = Stroke(sw(2.0f), join = StrokeJoin.Round))
                        }
                    }
                }

                SlateToolIconKind.SELECT_LASSO -> {
                    val lassoCol = if (isDarkSurface) Color(0xFFF472B6) else Color(0xFFDB2777)
                    val loop = Path().apply {
                        moveTo(px(16f), py(30.5f))
                        cubicTo(px(7f), py(27.5f), px(7.8f), py(12f), px(22.2f), py(10.5f))
                        cubicTo(px(35.5f), py(9.2f), px(40.5f), py(19f), px(35f), py(26.5f))
                        cubicTo(px(30f), py(33f), px(18.5f), py(32f), px(16f), py(30.5f))
                        close()
                    }
                    drawPath(loop, lassoCol.copy(alpha = 0.16f))
                    drawPath(
                        loop,
                        color = lassoCol,
                        style = Stroke(
                            width = sw(2.6f),
                            cap = StrokeCap.Round,
                            pathEffect = if (resolvedSampleId == "sel_corner_brackets") null else PathEffect.dashPathEffect(floatArrayOf(3.8f * u, 3.0f * u))
                        )
                    )
                    val tail = Path().apply {
                        moveTo(px(14.8f), py(33.4f))
                        cubicTo(px(11.5f), py(38.5f), px(16.5f), py(42.5f), px(21.5f), py(40.2f))
                    }
                    drawPath(tail, color = lassoCol, style = Stroke(sw(2.6f), cap = StrokeCap.Round))
                    drawCircle(color = barrelLight, radius = 3.6f * u, center = pt(16f, 30.5f))
                    drawCircle(color = lassoCol, radius = 3.6f * u, center = pt(16f, 30.5f), style = Stroke(sw(2.2f)))
                    drawCircle(color = lassoCol, radius = 1.6f * u, center = pt(27f, 19.5f))
                }

                SlateToolIconKind.SELECT_STROKE -> {
                    val strokeSelCol = if (isDarkSurface) Color(0xFF38BDF8) else themeAccent
                    val strokePath = Path().apply {
                        moveTo(px(8f), py(32.5f))
                        cubicTo(px(13.5f), py(18f), px(23f), py(40f), px(29.5f), py(22.5f))
                        quadraticTo(px(33.5f), py(13f), px(40f), py(15.5f))
                    }
                    // Selection glow + flowing stroke wave
                    drawPath(
                        strokePath,
                        color = strokeSelCol.copy(alpha = 0.24f),
                        style = Stroke(sw(7.2f), cap = StrokeCap.Round)
                    )
                    drawPath(
                        strokePath,
                        color = strokeSelCol,
                        style = Stroke(
                            sw(2.8f),
                            cap = StrokeCap.Round,
                            pathEffect = if (resolvedSampleId == "sel_marquee") {
                                PathEffect.dashPathEffect(floatArrayOf(4.2f * u, 2.8f * u))
                            } else null
                        )
                    )
                    // Crosshair stroke slash / selector cursor accent
                    drawLine(
                        color = slateTheme.secondary,
                        start = pt(17.5f, 10f),
                        end = pt(31.5f, 38.5f),
                        strokeWidth = sw(2.1f),
                        cap = StrokeCap.Round
                    )
                    if (resolvedSampleId == "sel_magic_spark") {
                        val spark = poly(::px, ::py, 36.5f to 27f, 38f to 31.2f, 42f to 32.5f, 38f to 33.8f, 36.5f to 38f, 35f to 33.8f, 31f to 32.5f, 35f to 31.2f)
                        drawPath(spark, slateTheme.secondary)
                    } else {
                        drawCircle(barrelLight, radius = 3.0f * u, center = pt(8f, 32.5f))
                        drawCircle(strokeSelCol, radius = 3.0f * u, center = pt(8f, 32.5f), style = Stroke(sw(1.8f)))
                        drawCircle(barrelLight, radius = 3.0f * u, center = pt(40f, 15.5f))
                        drawCircle(strokeSelCol, radius = 3.0f * u, center = pt(40f, 15.5f), style = Stroke(sw(1.8f)))
                    }
                }

                SlateToolIconKind.PEN_BALLPOINT -> {
                    // Sleek retractable click pen with chrome clip, colored grip, silver cone & rolling ball tip
                    val inkTrail = Path().apply {
                        moveTo(px(7.0f), py(37.5f))
                        quadraticTo(px(10.5f), py(41.2f), px(15.5f), py(39.0f))
                    }
                    drawPath(inkTrail, inkColor.copy(alpha = 0.85f), style = Stroke(sw(2.0f), cap = StrokeCap.Round))
                    val ringCol = if (resolvedSampleId == "pen_grip_banded") Color(0xFFF59E0B) else metallicSilver
                    rotate(42f, pivot = pt(24f, 24f)) {
                        drawRoundRect(ringCol, pt(21.5f, 6.2f), Size(5.0f * u, 3.8f * u), CornerRadius(1.4f * u, 1.4f * u))
                        drawRoundRect(outline, pt(21.5f, 6.2f), Size(5.0f * u, 3.8f * u), CornerRadius(1.4f * u, 1.4f * u), style = Stroke(sw(1.4f)))
                        if (resolvedSampleId != "pen_minimal_needle") {
                            val clip = Path().apply {
                                moveTo(px(29.0f), py(11.6f))
                                lineTo(px(32.5f), py(12.6f))
                                lineTo(px(32.5f), py(22.4f))
                            }
                            drawPath(clip, ringCol, style = Stroke(sw(2.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(clip, outline, style = Stroke(sw(1.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        drawRoundRect(barrelLight, pt(19.0f, 10.0f), Size(10.0f * u, 19.6f * u), CornerRadius(2.4f * u, 2.4f * u))
                        drawRect(inkColor, pt(19.0f, 21.4f), Size(10.0f * u, 8.2f * u))
                        if (resolvedSampleId == "pen_grip_banded") {
                            drawRect(Color(0xFFF59E0B), pt(18.5f, 20.0f), Size(11.0f * u, 2.2f * u))
                        } else if (resolvedSampleId == "pen_hex_architect") {
                            drawLine(outline.copy(alpha = 0.4f), pt(24f, 10.4f), pt(24f, 29.2f), strokeWidth = sw(1.1f))
                        }
                        drawRoundRect(outline, pt(19.0f, 10.0f), Size(10.0f * u, 19.6f * u), CornerRadius(2.4f * u, 2.4f * u), style = Stroke(sw(1.6f)))
                        drawLine(outline, pt(19.2f, 21.4f), pt(28.8f, 21.4f), strokeWidth = sw(1.2f))
                        val cone = poly(::px, ::py, 19.4f to 29.6f, 28.6f to 29.6f, 25.3f to 37.6f, 22.7f to 37.6f)
                        drawPath(cone, ringCol)
                        drawPath(cone, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                        drawCircle(inkColor, radius = 2.1f * u, center = pt(24f, 39.6f))
                        drawCircle(outline, radius = 2.1f * u, center = pt(24f, 39.6f), style = Stroke(sw(1.2f)))
                    }
                }

                SlateToolIconKind.PEN_HARD_TIP -> {
                    // Technical architectural fineliner: caliber ring barrel, chrome sleeve & needle-point metal pipe
                    drawLine(inkColor.copy(alpha = 0.90f), pt(7.0f, 39.8f), pt(15.2f, 39.8f), strokeWidth = sw(2.0f), cap = StrokeCap.Round)
                    drawCircle(inkColor, radius = 1.6f * u, center = pt(7.0f, 39.8f))
                    val trim = if (resolvedSampleId == "pen_grip_banded") Color(0xFFF59E0B) else metallicSilver
                    rotate(42f, pivot = pt(24f, 24f)) {
                        drawRoundRect(inkColor, pt(19.2f, 6.4f), Size(9.6f * u, 4.4f * u), CornerRadius(1.2f * u, 1.2f * u))
                        drawRoundRect(outline, pt(19.2f, 6.4f), Size(9.6f * u, 4.4f * u), CornerRadius(1.2f * u, 1.2f * u), style = Stroke(sw(1.5f)))
                        drawRect(barrelLight, pt(19.2f, 10.8f), Size(9.6f * u, 16.0f * u))
                        drawRect(if (resolvedSampleId == "pen_grip_banded") Color(0xFFF59E0B) else inkColor, pt(19.2f, 16.4f), Size(9.6f * u, 4.2f * u))
                        if (resolvedSampleId == "pen_hex_architect") {
                            drawLine(outline.copy(alpha = 0.45f), pt(22.4f, 10.8f), pt(22.4f, 26.8f), strokeWidth = sw(1.0f))
                            drawLine(outline.copy(alpha = 0.45f), pt(25.6f, 10.8f), pt(25.6f, 26.8f), strokeWidth = sw(1.0f))
                        }
                        drawRect(outline, pt(19.2f, 10.8f), Size(9.6f * u, 16.0f * u), style = Stroke(sw(1.6f)))
                        val collar = poly(::px, ::py, 19.6f to 26.8f, 28.4f to 26.8f, 26.6f to 31.8f, 21.4f to 31.8f)
                        drawPath(collar, trim)
                        drawPath(collar, outline, style = Stroke(sw(1.5f), join = StrokeJoin.Round))
                        drawRect(metallicSilver, pt(22.5f, 31.8f), Size(3.0f * u, 5.2f * u))
                        drawRect(outline, pt(22.5f, 31.8f), Size(3.0f * u, 5.2f * u), style = Stroke(sw(1.3f)))
                        drawLine(inkColor, pt(24f, 37.0f), pt(24f, 41.2f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                        drawCircle(outline, radius = 1.2f * u, center = pt(24f, 41.2f))
                    }
                }

                SlateToolIconKind.PEN_FOUNTAIN -> {
                    // Iconic luxury fountain pen + per-sample finish (Classic / Executive Ring / Tech Hex / Minimal Flow)
                    val goldBright = Color(0xFFFDE68A)
                    val goldRich = Color(0xFFF59E0B)
                    when (resolvedSampleId) {
                        "pen_grip_banded" -> {
                            // Executive dual-gold ring barrel + flowing ink flourish wave
                            val wave = Path().apply {
                                moveTo(px(6.5f), py(39.5f))
                                cubicTo(px(12f), py(35.5f), px(18f), py(42.5f), px(24f), py(38.5f))
                            }
                            drawPath(wave, inkColor.copy(alpha = 0.85f), style = Stroke(sw(2.2f), cap = StrokeCap.Round))
                            rotate(42f, pivot = pt(24f, 24f)) {
                                drawRoundRect(barrelLight, pt(18.6f, 6.2f), Size(10.8f * u, 14.4f * u), CornerRadius(3.2f * u, 3.2f * u))
                                drawRect(inkColor, pt(18.6f, 10.6f), Size(10.8f * u, 4.4f * u))
                                drawRoundRect(outline, pt(18.6f, 6.2f), Size(10.8f * u, 14.4f * u), CornerRadius(3.2f * u, 3.2f * u), style = Stroke(sw(1.6f)))
                                drawRoundRect(goldRich, pt(17.6f, 19.6f), Size(12.8f * u, 2.2f * u), CornerRadius(1f * u, 1f * u))
                                drawRoundRect(goldBright, pt(17.6f, 22.2f), Size(12.8f * u, 2.0f * u), CornerRadius(1f * u, 1f * u))
                                val nib = poly(::px, ::py, 19.6f to 24.4f, 28.4f to 24.4f, 31.2f to 31.2f, 24f to 41.4f, 16.8f to 31.2f)
                                drawPath(nib, Brush.linearGradient(listOf(goldBright, goldRich), start = pt(17f, 24f), end = pt(30f, 40f)))
                                drawPath(nib, outline, style = Stroke(sw(1.5f), join = StrokeJoin.Round))
                                drawCircle(outline, radius = 1.5f * u, center = pt(24f, 31.4f))
                                drawLine(outline, pt(24f, 33f), pt(24f, 40.4f), strokeWidth = sw(1.5f))
                            }
                        }
                        "pen_hex_architect" -> {
                            // Angular drafting hex pen with metallic collar & crisp dot
                            drawLine(inkColor, pt(7f, 39.5f), pt(18f, 39.5f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                            rotate(42f, pivot = pt(24f, 24f)) {
                                drawRect(barrelMid, pt(19f, 6.4f), Size(3.3f * u, 16.2f * u))
                                drawRect(inkColor, pt(22.3f, 6.4f), Size(3.4f * u, 16.2f * u))
                                drawRect(barrelLight, pt(25.7f, 6.4f), Size(3.3f * u, 16.2f * u))
                                drawRect(outline, pt(19f, 6.4f), Size(10f * u, 16.2f * u), style = Stroke(sw(1.6f)))
                                val collar = poly(::px, ::py, 18.8f to 22.6f, 29.2f to 22.6f, 27.6f to 27.2f, 20.4f to 27.2f)
                                drawPath(collar, metallicSilver)
                                drawPath(collar, outline, style = Stroke(sw(1.4f)))
                                val tip = poly(::px, ::py, 20.4f to 27.2f, 27.6f to 27.2f, 24f to 41.4f)
                                drawPath(tip, inkColor)
                                drawPath(tip, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                                drawCircle(Color.White, radius = 1.4f * u, center = pt(24f, 32.5f))
                            }
                        }
                        "pen_minimal_needle" -> {
                            // Streamlined minimal pen silhouette + ink drop
                            rotate(42f, pivot = pt(24f, 24f)) {
                                val needle = Path().apply {
                                    moveTo(px(20.5f), py(6.8f))
                                    lineTo(px(27.5f), py(6.8f))
                                    lineTo(px(27.5f), py(27.5f))
                                    lineTo(px(24f), py(40.8f))
                                    lineTo(px(20.5f), py(27.5f))
                                    close()
                                }
                                drawPath(needle, barrelLight)
                                drawPath(needle, inkColor.copy(alpha = 0.28f))
                                drawPath(needle, outline, style = Stroke(sw(2.0f), join = StrokeJoin.Round))
                                drawRect(inkColor, pt(20.5f, 18.5f), Size(7f * u, 4.5f * u))
                                drawCircle(inkColor, radius = 2.0f * u, center = pt(24f, 41.4f))
                            }
                        }
                        else -> {
                            rotate(42f, pivot = pt(24f, 24f)) {
                                drawRoundRect(inkColor, pt(19.0f, 6.4f), Size(10.0f * u, 14.2f * u), CornerRadius(3.0f * u, 3.0f * u))
                                drawLine(Color.White.copy(alpha = 0.40f), pt(21.6f, 8.6f), pt(21.6f, 18.6f), strokeWidth = sw(1.4f), cap = StrokeCap.Round)
                                drawRoundRect(outline, pt(19.0f, 6.4f), Size(10.0f * u, 14.2f * u), CornerRadius(3.0f * u, 3.0f * u), style = Stroke(sw(1.6f)))
                                drawRoundRect(goldRich, pt(18.0f, 20.6f), Size(12.0f * u, 3.0f * u), CornerRadius(1.0f * u, 1.0f * u))
                                drawRoundRect(outline, pt(18.0f, 20.6f), Size(12.0f * u, 3.0f * u), CornerRadius(1.0f * u, 1.0f * u), style = Stroke(sw(1.4f)))
                                val nib = poly(::px, ::py, 20.0f to 23.6f, 28.0f to 23.6f, 31.4f to 30.8f, 24.0f to 41.4f, 16.6f to 30.8f)
                                drawPath(
                                    nib,
                                    Brush.linearGradient(
                                        listOf(goldBright, goldRich, Color(0xFFD97706)),
                                        start = pt(17f, 24f),
                                        end = pt(30f, 40f)
                                    )
                                )
                                drawPath(nib, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                                drawCircle(outline, radius = 1.6f * u, center = pt(24f, 31.0f))
                                drawLine(outline, pt(24f, 32.6f), pt(24f, 40.6f), strokeWidth = sw(1.5f), cap = StrokeCap.Round)
                                drawCircle(inkColor, radius = 1.5f * u, center = pt(24f, 41.4f))
                            }
                        }
                    }
                }

                SlateToolIconKind.PEN_PENCIL -> {
                    // Classic hexagonal artist pencil: pink eraser, silver ferrule, 3-facet yellow barrel, wood cone & graphite tip
                    rotate(42f, pivot = pt(24f, 24f)) {
                        // Pink rubber eraser
                        drawRoundRect(Color(0xFFF472B6), pt(19.2f, 6.4f), Size(9.6f * u, 4.4f * u), CornerRadius(2.0f * u, 2.0f * u))
                        drawRoundRect(outline, pt(19.2f, 6.4f), Size(9.6f * u, 4.4f * u), CornerRadius(2.0f * u, 2.0f * u), style = Stroke(sw(1.5f)))
                        // Ribbed silver crimp ferrule
                        drawRect(metallicSilver, pt(19.2f, 10.8f), Size(9.6f * u, 3.6f * u))
                        drawRect(outline, pt(19.2f, 10.8f), Size(9.6f * u, 3.6f * u), style = Stroke(sw(1.4f)))
                        // 3-facet warm golden hexagonal wood barrel + active color tip stripe
                        drawRect(Color(0xFFFDE047), pt(19.2f, 14.4f), Size(3.2f * u, 13.6f * u))
                        drawRect(Color(0xFFF59E0B), pt(22.4f, 14.4f), Size(3.2f * u, 13.6f * u))
                        drawRect(Color(0xFFD97706), pt(25.6f, 14.4f), Size(3.2f * u, 13.6f * u))
                        drawRect(inkColor, pt(19.2f, 28.0f), Size(9.6f * u, 2.4f * u))
                        drawRect(outline, pt(19.2f, 14.4f), Size(9.6f * u, 16.0f * u), style = Stroke(sw(1.6f)))
                        // Shaved natural wood collar + dark graphite cone
                        val wood = poly(::px, ::py, 19.2f to 30.4f, 28.8f to 30.4f, 25.5f to 36.8f, 22.5f to 36.8f)
                        drawPath(wood, Color(0xFFFEF3C7))
                        drawPath(wood, outline, style = Stroke(sw(1.5f), join = StrokeJoin.Round))
                        val lead = poly(::px, ::py, 22.3f to 36.6f, 25.7f to 36.6f, 24.0f to 41.4f)
                        drawPath(lead, Color(0xFF1E293B))
                        drawPath(lead, outline, style = Stroke(sw(1.2f), join = StrokeJoin.Round))
                    }
                }

                SlateToolIconKind.PEN_MARKER -> {
                    // Bold studio chisel-tip marker: wide boxy body, vibrant ink cap collar & oblique felt block nib
                    drawRoundRect(
                        color = inkColor.copy(alpha = 0.36f),
                        topLeft = pt(7.0f, 36.8f),
                        size = Size(16.0f * u, 5.0f * u),
                        cornerRadius = CornerRadius(1.8f * u, 1.8f * u)
                    )
                    rotate(42f, pivot = pt(24f, 23f)) {
                        // Wide permanent studio marker barrel
                        drawRoundRect(barrelLight, pt(17.0f, 6.2f), Size(14.0f * u, 17.8f * u), CornerRadius(2.8f * u, 2.8f * u))
                        drawRect(inkColor, pt(17.0f, 15.6f), Size(14.0f * u, 8.4f * u))
                        drawRoundRect(outline, pt(17.0f, 6.2f), Size(14.0f * u, 17.8f * u), CornerRadius(2.8f * u, 2.8f * u), style = Stroke(sw(1.6f)))
                        drawLine(outline, pt(17.2f, 15.6f), pt(30.8f, 15.6f), strokeWidth = sw(1.2f))
                        // Heavy beveled shoulder + broad oblique chisel felt tip
                        val collar = poly(::px, ::py, 17.6f to 24.0f, 30.4f to 24.0f, 28.4f to 30.0f, 19.6f to 30.0f)
                        drawPath(collar, metallicSilver)
                        drawPath(collar, outline, style = Stroke(sw(1.5f), join = StrokeJoin.Round))
                        val chisel = poly(::px, ::py, 19.8f to 30.0f, 28.2f to 30.0f, 28.2f to 36.8f, 19.8f to 40.4f)
                        drawPath(chisel, inkColor)
                        drawPath(chisel, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                    }
                }

                SlateToolIconKind.PEN_BRUSH -> {
                    // Flowing sumi/watercolor brush pen: tapered wood handle, silver ferrule & supple flame-shaped bristle plume
                    val wave = Path().apply {
                        moveTo(px(7.0f), py(40.5f))
                        cubicTo(px(11.0f), py(36.2f), px(15.2f), py(42.2f), px(19.5f), py(38.8f))
                    }
                    drawPath(wave, inkColor.copy(alpha = 0.85f), style = Stroke(sw(2.8f), cap = StrokeCap.Round))
                    rotate(42f, pivot = pt(24f, 24f)) {
                        // Lacquered tapered handle
                        val handle = poly(::px, ::py, 21.8f to 6.2f, 26.2f to 6.2f, 28.4f to 22.0f, 19.6f to 22.0f)
                        drawPath(
                            handle,
                            Brush.linearGradient(
                                listOf(Color(0xFFD97706), Color(0xFF92400E)),
                                start = pt(20f, 6f),
                                end = pt(28f, 22f)
                            )
                        )
                        drawPath(handle, outline, style = Stroke(sw(1.5f), join = StrokeJoin.Round))
                        // Metallic ferrule
                        drawRoundRect(metallicSilver, pt(19.4f, 22.0f), Size(9.2f * u, 4.0f * u), CornerRadius(1.0f * u, 1.0f * u))
                        drawRoundRect(outline, pt(19.4f, 22.0f), Size(9.2f * u, 4.0f * u), CornerRadius(1.0f * u, 1.0f * u), style = Stroke(sw(1.4f)))
                        // Expressive curving ink bristle tuft
                        val bristles = Path().apply {
                            moveTo(px(19.8f), py(26.0f))
                            lineTo(px(28.2f), py(26.0f))
                            cubicTo(px(31.0f), py(32.0f), px(27.8f), py(37.6f), px(22.2f), py(41.4f))
                            cubicTo(px(20.8f), py(37.6f), px(17.6f), py(32.4f), px(19.8f), py(26.0f))
                            close()
                        }
                        drawPath(bristles, inkColor)
                        drawPath(bristles, outline, style = Stroke(sw(1.5f), join = StrokeJoin.Round))
                        drawLine(Color.White.copy(alpha = 0.42f), pt(26.2f, 28.6f), pt(25.2f, 34.4f), strokeWidth = sw(1.2f), cap = StrokeCap.Round)
                    }
                }

                SlateToolIconKind.PEN_CALLIGRAPHY -> {
                    // Authentic broad-edge italic nib pen: stepped holder, gold collar & wide square-cut oblique chisel nib
                    val flourish = Path().apply {
                        moveTo(px(7.0f), py(40.2f))
                        cubicTo(px(12.2f), py(35.8f), px(18.5f), py(42.6f), px(25.5f), py(38.6f))
                    }
                    drawPath(flourish, inkColor.copy(alpha = 0.88f), style = Stroke(sw(3.1f), cap = StrokeCap.Round))
                    rotate(42f, pivot = pt(24f, 23f)) {
                        // Holder shaft
                        val body = poly(::px, ::py, 20.2f to 6.2f, 27.8f to 6.2f, 29.6f to 18.8f, 18.4f to 18.8f)
                        drawPath(body, barrelLight)
                        drawPath(body, outline, style = Stroke(sw(1.5f), join = StrokeJoin.Round))
                        // Italic gold collar band
                        drawRoundRect(Color(0xFFF59E0B), pt(17.8f, 18.8f), Size(12.4f * u, 3.0f * u), CornerRadius(1.0f * u, 1.0f * u))
                        drawRoundRect(outline, pt(17.8f, 18.8f), Size(12.4f * u, 3.0f * u), CornerRadius(1.0f * u, 1.0f * u), style = Stroke(sw(1.4f)))
                        // Wide square-cut oblique italic chisel nib + ink reservoir slit
                        val nib = poly(::px, ::py, 18.4f to 21.8f, 29.6f to 21.8f, 31.8f to 34.0f, 16.2f to 37.8f)
                        drawPath(nib, inkColor)
                        drawPath(nib, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                        // Bright crisp central slit + italic chisel edge accent
                        drawCircle(Color.White.copy(alpha = 0.92f), radius = 1.4f * u, center = pt(24f, 27.0f))
                        drawLine(Color.White.copy(alpha = 0.92f), pt(24f, 28.0f), pt(24f, 35.6f), strokeWidth = sw(1.5f), cap = StrokeCap.Round)
                    }
                }

                SlateToolIconKind.HIGHLIGHTER -> {
                    // Render active HighlighterMode pattern clearly along the bottom so sub-tool changes show in toolbar
                    when (highlighterMode) {
                        HighlighterMode.FREEHAND -> {
                            when (resolvedSampleId) {
                                "hl_broad_wave" -> {
                                    val wv = Path().apply {
                                        moveTo(px(7f), py(38.5f))
                                        cubicTo(px(14f), py(33.5f), px(22f), py(42.5f), px(30f), py(37f))
                                        quadraticTo(px(35.5f), py(34f), px(40.5f), py(38f))
                                    }
                                    drawPath(wv, inkColor.copy(alpha = 0.56f), style = Stroke(sw(6.0f), cap = StrokeCap.Round))
                                }
                                "hl_dual_cap" -> {
                                    drawRoundRect(inkColor.copy(alpha = 0.45f), pt(8f, 33f), Size(32f * u, 4.2f * u), CornerRadius(2f * u, 2f * u))
                                    drawRoundRect(inkColor.copy(alpha = 0.72f), pt(8f, 38.5f), Size(25f * u, 4.2f * u), CornerRadius(2f * u, 2f * u))
                                }
                                "hl_slim_neon" -> {
                                    drawRoundRect(inkColor.copy(alpha = 0.30f), pt(6.5f, 34.5f), Size(35f * u, 8.8f * u), CornerRadius(4.4f * u, 4.4f * u))
                                    drawRoundRect(inkColor.copy(alpha = 0.85f), pt(9f, 37f), Size(30f * u, 3.8f * u), CornerRadius(2f * u, 2f * u))
                                }
                                else -> {
                                    drawRoundRect(
                                        color = inkColor.copy(alpha = 0.62f),
                                        topLeft = pt(7.5f, 35.8f),
                                        size = Size(33f * u, 6.4f * u),
                                        cornerRadius = CornerRadius(3f * u, 3f * u)
                                    )
                                }
                            }
                        }
                        HighlighterMode.STRAIGHT -> {
                            drawRoundRect(inkColor.copy(alpha = 0.65f), pt(7.5f, 36.2f), Size(33f * u, 5.0f * u), CornerRadius(2.5f * u, 2.5f * u))
                            drawCircle(outline, radius = 2.1f * u, center = pt(7.5f, 38.7f))
                            drawCircle(outline, radius = 2.1f * u, center = pt(40.5f, 38.7f))
                        }
                        HighlighterMode.TEXT_HIGHLIGHT -> {
                            drawRoundRect(inkColor.copy(alpha = 0.55f), pt(8f, 34.2f), Size(32f * u, 8.2f * u), CornerRadius(2.5f * u, 2.5f * u))
                            drawLine(outline, pt(11f, 38.3f), pt(24f, 38.3f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                            drawLine(outline, pt(27f, 38.3f), pt(37f, 38.3f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                        }
                        HighlighterMode.UNDERLINE -> {
                            drawLine(outline.copy(alpha = 0.55f), pt(11f, 34.5f), pt(37f, 34.5f), strokeWidth = sw(1.8f), cap = StrokeCap.Round)
                            drawLine(inkColor, pt(8f, 39.8f), pt(40f, 39.8f), strokeWidth = sw(3.4f), cap = StrokeCap.Round)
                        }
                        HighlighterMode.STRIKEOUT -> {
                            drawLine(outline.copy(alpha = 0.48f), pt(10f, 37.8f), pt(38f, 37.8f), strokeWidth = sw(2.0f), cap = StrokeCap.Round)
                            drawLine(inkColor, pt(7f, 37.8f), pt(41f, 37.8f), strokeWidth = sw(3.6f), cap = StrokeCap.Round)
                        }
                        HighlighterMode.SQUIGGLY -> {
                            val zz = Path().apply {
                                moveTo(px(7.5f), py(40f))
                                lineTo(px(13f), py(35f))
                                lineTo(px(18.5f), py(40f))
                                lineTo(px(24f), py(35f))
                                lineTo(px(29.5f), py(40f))
                                lineTo(px(35f), py(35f))
                                lineTo(px(40.5f), py(40f))
                            }
                            drawPath(zz, inkColor, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        HighlighterMode.WAVE_UNDERLINE -> {
                            val wv = Path().apply {
                                moveTo(px(7.5f), py(38f))
                                cubicTo(px(13.5f), py(32.5f), px(19.5f), py(43.5f), px(25.5f), py(38f))
                                cubicTo(px(31.5f), py(32.5f), px(36.5f), py(42.5f), px(40.5f), py(37f))
                            }
                            drawPath(wv, inkColor, style = Stroke(sw(3.2f), cap = StrokeCap.Round))
                        }
                    }
                    // Draw highlighter body respecting resolvedSampleId
                    when (resolvedSampleId) {
                        "hl_broad_wave" -> rotate(40f, pivot = pt(24f, 20f)) {
                            drawRoundRect(inkColor.copy(alpha = 0.25f), pt(16.5f, 6f), Size(15f * u, 19f * u), CornerRadius(4f * u, 4f * u))
                            drawRoundRect(outline, pt(16.5f, 6f), Size(15f * u, 19f * u), CornerRadius(4f * u, 4f * u), style = Stroke(sw(1.9f)))
                            drawRect(inkColor, pt(16.5f, 11f), Size(15f * u, 5f * u))
                            val chisel = poly(::px, ::py, 19.2f to 25f, 28.8f to 25f, 28f to 35f, 20f to 31.5f)
                            drawPath(chisel, inkColor)
                            drawPath(chisel, outline, style = Stroke(sw(1.6f)))
                        }
                        "hl_dual_cap" -> rotate(42f, pivot = pt(24f, 19.5f)) {
                            drawRoundRect(barrelLight, pt(17f, 6f), Size(14f * u, 18f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(inkColor, pt(17f, 6f), Size(14f * u, 6.2f * u), CornerRadius(2.4f * u, 2.4f * u))
                            drawRoundRect(outline, pt(17f, 6f), Size(14f * u, 18f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(1.7f)))
                            val chisel = poly(::px, ::py, 19f to 24f, 29f to 24f, 28.2f to 34f, 19.8f to 30.8f)
                            drawPath(chisel, inkColor)
                            drawPath(chisel, outline, style = Stroke(sw(1.6f)))
                        }
                        "hl_slim_neon" -> rotate(42f, pivot = pt(24f, 20f)) {
                            drawRoundRect(barrelLight, pt(19.5f, 6f), Size(9f * u, 20f * u), CornerRadius(4.5f * u, 4.5f * u))
                            drawRoundRect(outline, pt(19.5f, 6f), Size(9f * u, 20f * u), CornerRadius(4.5f * u, 4.5f * u), style = Stroke(sw(1.8f)))
                            val tip = poly(::px, ::py, 20.5f to 26f, 27.5f to 26f, 27f to 35f, 21f to 32f)
                            drawPath(tip, inkColor)
                            drawPath(tip, outline, style = Stroke(sw(1.5f)))
                        }
                        else -> rotate(42f, pivot = pt(24f, 20.2f)) {
                            drawRoundRect(barrelMid, pt(17.5f, 6.2f), Size(13f * u, 18.5f * u), CornerRadius(3.2f * u, 3.2f * u))
                            drawRoundRect(inkColor.copy(alpha = 0.35f), pt(17.5f, 6.2f), Size(13f * u, 5.2f * u), CornerRadius(2.4f * u, 2.4f * u))
                            drawRoundRect(outline, pt(17.5f, 6.2f), Size(13f * u, 18.5f * u), CornerRadius(3.2f * u, 3.2f * u), style = Stroke(sw(1.8f)))
                            val chisel = poly(::px, ::py, 19.2f to 24.7f, 28.8f to 24.7f, 28.0f to 35.2f, 20.0f to 31.8f)
                            drawPath(chisel, inkColor)
                            drawPath(chisel, outline, style = Stroke(sw(1.7f), join = StrokeJoin.Round))
                        }
                    }
                }

                SlateToolIconKind.ERASER_STROKE -> {
                    val sleeveCol = Color(0xFFF59E0B)
                    when (resolvedSampleId) {
                        "era_angled_wedge" -> {
                            val coral = Color(0xFFFB7185)
                            val wedge = poly(::px, ::py, 10f to 29f, 26f to 10f, 38f to 19f, 22f to 38f)
                            drawPath(wedge, coral)
                            drawPath(wedge, outline, style = Stroke(sw(2.1f), join = StrokeJoin.Round))
                            val rubber = poly(::px, ::py, 10f to 29f, 17f to 20.5f, 29f to 29.5f, 22f to 38f)
                            drawPath(rubber, Color(0xFFF8FAFC))
                            drawPath(rubber, outline, style = Stroke(sw(2.0f), join = StrokeJoin.Round))
                            drawLine(coral, pt(14f, 39.5f), pt(39f, 39.5f), strokeWidth = sw(2.4f), cap = StrokeCap.Round)
                        }
                        "era_brush_sweep" -> {
                            drawRoundRect(themeAccent, pt(14f, 7f), Size(20f * u, 11f * u), CornerRadius(3.5f * u, 3.5f * u))
                            drawRoundRect(outline, pt(14f, 7f), Size(20f * u, 11f * u), CornerRadius(3.5f * u, 3.5f * u), style = Stroke(sw(1.8f)))
                            val bristles = poly(::px, ::py, 13f to 18f, 35f to 18f, 39f to 33f, 9f to 33f)
                            drawPath(bristles, Color(0xFFFEF3C7))
                            drawPath(bristles, outline, style = Stroke(sw(1.9f), join = StrokeJoin.Round))
                            listOf(pt(19f, 18f) to pt(17f, 33f), pt(24f, 18f) to pt(24f, 33f), pt(29f, 18f) to pt(31f, 33f)).forEach { (a, b) ->
                                drawLine(outline.copy(alpha = 0.6f), a, b, strokeWidth = sw(1.5f))
                            }
                            listOf(pt(13f, 39f), pt(21f, 40f), pt(31f, 38.5f), pt(37f, 40f)).forEach { d ->
                                drawCircle(themeAccent, radius = 1.8f * u, center = d)
                            }
                        }
                        "era_grid_clean" -> {
                            rotate(-36f, pivot = pt(21f, 20f)) {
                                drawRoundRect(themeAccent, pt(14.5f, 7.5f), Size(13f * u, 24f * u), CornerRadius(3f * u, 3f * u))
                                drawRect(Color(0xFFF8FAFC), pt(14.5f, 20f), Size(13f * u, 11.5f * u))
                                drawRoundRect(outline, pt(14.5f, 7.5f), Size(13f * u, 24f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(1.8f)))
                            }
                            drawRoundRect(outline.copy(alpha = 0.25f), pt(25f, 29f), Size(14f * u, 11f * u), CornerRadius(2f * u, 2f * u), style = Stroke(sw(1.4f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5f * u, 2.5f * u))))
                            drawLine(themeAccent, pt(28f, 34.5f), pt(36f, 34.5f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                        }
                        else -> {
                            rotate(-38f, pivot = pt(23f, 20.5f)) {
                                drawRoundRect(sleeveCol, pt(15.2f, 7.2f), Size(13.6f * u, 14f * u), CornerRadius(2.6f * u, 2.6f * u))
                                drawRoundRect(outline, pt(15.2f, 7.2f), Size(13.6f * u, 14f * u), CornerRadius(2.6f * u, 2.6f * u), style = Stroke(sw(1.8f)))
                                drawRoundRect(Color(0xFFF8FAFC), pt(15.2f, 21.2f), Size(13.6f * u, 11f * u), CornerRadius(2.2f * u, 2.2f * u))
                                drawRoundRect(outline, pt(15.2f, 21.2f), Size(13.6f * u, 11f * u), CornerRadius(2.2f * u, 2.2f * u), style = Stroke(sw(1.8f)))
                            }
                            drawLine(sleeveCol, pt(8f, 38.5f), pt(17.5f, 36.2f), strokeWidth = sw(3.0f), cap = StrokeCap.Round)
                            drawLine(
                                sleeveCol.copy(alpha = 0.55f),
                                pt(23.5f, 37.0f),
                                pt(40f, 39.2f),
                                strokeWidth = sw(2.4f),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.2f * u, 2.8f * u))
                            )
                        }
                    }
                }

                SlateToolIconKind.ERASER_PIXEL -> {
                    val pxBlue = if (isDarkSurface) Color(0xFF60A5FA) else Color(0xFF2563EB)
                    rotate(-38f, pivot = pt(22f, 20.2f)) {
                        drawRoundRect(pxBlue, pt(15f, 7.8f), Size(12.5f * u, 13f * u), CornerRadius(2.5f * u, 2.5f * u))
                        drawRoundRect(outline, pt(15f, 7.8f), Size(12.5f * u, 13f * u), CornerRadius(2.5f * u, 2.5f * u), style = Stroke(sw(1.8f)))
                        drawRoundRect(Color(0xFFF8FAFC), pt(15f, 20.8f), Size(12.5f * u, 10f * u), CornerRadius(2f * u, 2f * u))
                        drawRoundRect(outline, pt(15f, 20.8f), Size(12.5f * u, 10f * u), CornerRadius(2f * u, 2f * u), style = Stroke(sw(1.8f)))
                    }
                    val pCol = if (isDarkSurface) Color(0xFF93C5FD) else Color(0xFF2563EB)
                    drawRect(pCol, pt(25.5f, 29f), Size(5.2f * u, 5.2f * u))
                    drawRect(pCol.copy(alpha = 0.28f), pt(31.8f, 29f), Size(5.2f * u, 5.2f * u))
                    drawRect(pCol.copy(alpha = 0.28f), pt(25.5f, 35.3f), Size(5.2f * u, 5.2f * u))
                    drawRect(pCol, pt(31.8f, 35.3f), Size(5.2f * u, 5.2f * u))
                }

                SlateToolIconKind.LASER_POINTER -> {
                    val dotCol = if (dynamicColor == Color.Unspecified) Color(0xFFEF4444) else dynamicColor
                    when (resolvedSampleId) {
                        "las_crosshair" -> {
                            drawCircle(dotCol.copy(alpha = 0.16f), radius = 15f * u, center = pt(24f, 24f))
                            drawCircle(dotCol, radius = 15f * u, center = pt(24f, 24f), style = Stroke(sw(2.2f)))
                            drawLine(dotCol, pt(24f, 5.5f), pt(24f, 15.5f), strokeWidth = sw(2.4f), cap = StrokeCap.Round)
                            drawLine(dotCol, pt(24f, 32.5f), pt(24f, 42.5f), strokeWidth = sw(2.4f), cap = StrokeCap.Round)
                            drawLine(dotCol, pt(5.5f, 24f), pt(15.5f, 24f), strokeWidth = sw(2.4f), cap = StrokeCap.Round)
                            drawLine(dotCol, pt(32.5f, 24f), pt(42.5f, 24f), strokeWidth = sw(2.4f), cap = StrokeCap.Round)
                            drawCircle(dotCol, radius = 4.6f * u, center = pt(24f, 24f))
                            drawCircle(Color.White, radius = 1.8f * u, center = pt(24f, 24f))
                        }
                        "las_comet" -> {
                            drawLine(dotCol.copy(alpha = 0.28f), pt(8f, 40f), pt(33f, 15f), strokeWidth = sw(7.2f), cap = StrokeCap.Round)
                            drawLine(dotCol, pt(10f, 38f), pt(33f, 15f), strokeWidth = sw(3.0f), cap = StrokeCap.Round)
                            val burst = poly(::px, ::py, 34f to 7f, 36.2f to 12.2f, 41.5f to 14f, 36.2f to 15.8f, 34f to 21f, 31.8f to 15.8f, 26.5f to 14f, 31.8f to 12.2f)
                            drawPath(burst, dotCol)
                            drawCircle(Color.White, radius = 2.0f * u, center = pt(34f, 14f))
                        }
                        "las_orb" -> {
                            drawCircle(dotCol.copy(alpha = 0.14f), radius = 17.5f * u, center = pt(24f, 24f))
                            drawCircle(dotCol.copy(alpha = 0.55f), radius = 15.5f * u, center = pt(24f, 24f), style = Stroke(sw(1.8f)))
                            drawCircle(dotCol.copy(alpha = 0.85f), radius = 10.2f * u, center = pt(24f, 24f), style = Stroke(sw(2.2f)))
                            drawCircle(dotCol, radius = 5.4f * u, center = pt(24f, 24f))
                            drawCircle(Color.White, radius = 2.1f * u, center = pt(24f, 24f))
                        }
                        else -> {
                            drawLine(
                                color = dotCol.copy(alpha = 0.30f),
                                start = pt(20.5f, 20.5f),
                                end = pt(36.5f, 36.5f),
                                strokeWidth = sw(5.4f),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = dotCol,
                                start = pt(20.5f, 20.5f),
                                end = pt(36.5f, 36.5f),
                                strokeWidth = sw(2.1f),
                                cap = StrokeCap.Round
                            )
                            drawCircle(dotCol.copy(alpha = 0.26f + 0.18f * selectAnim), radius = (8.0f + 1.6f * selectAnim) * u, center = pt(37.0f, 37.0f))
                            drawCircle(dotCol, radius = (4.2f + 0.5f * selectAnim) * u, center = pt(37.0f, 37.0f))
                            drawCircle(Color.White, radius = 1.6f * u, center = pt(37.0f, 37.0f))
                            rotate(-45f, pivot = pt(15.2f, 15.2f)) {
                                drawRoundRect(metallicSilver, pt(11.2f, 6.2f), Size(8.0f * u, 16.5f * u), CornerRadius(3.0f * u, 3.0f * u))
                                drawRoundRect(outline, pt(11.2f, 6.2f), Size(8.0f * u, 16.5f * u), CornerRadius(3.0f * u, 3.0f * u), style = Stroke(sw(1.8f)))
                                drawCircle(dotCol, radius = 2.0f * u, center = pt(15.2f, 15.2f))
                            }
                        }
                    }
                }

                SlateToolIconKind.SHAPES_DEFAULT -> {
                    val blue = if (dynamicColor == Color.Unspecified) themeAccent else dynamicColor
                    val teal = slateTheme.secondary
                    val amber = Color(0xFFF59E0B)
                    if (shapeKind != null) {
                        val sCol = blue
                        val fillCol = sCol.copy(alpha = 0.22f)
                        when (shapeKind) {
                            ShapeKind.LINE -> {
                                drawLine(sCol, pt(9f, 38f), pt(39f, 10f), strokeWidth = sw(3.0f), cap = StrokeCap.Round)
                                drawCircle(sCol, radius = 2.6f * u, center = pt(9f, 38f))
                                drawCircle(sCol, radius = 2.6f * u, center = pt(39f, 10f))
                            }
                            ShapeKind.ARROW -> {
                                drawLine(sCol, pt(9f, 38f), pt(36f, 13f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                                val head = poly(::px, ::py, 39f to 10f, 35.5f to 22f, 27f to 13.5f)
                                drawPath(head, sCol)
                            }
                            ShapeKind.DOUBLE_ARROW -> {
                                drawLine(sCol, pt(13f, 34f), pt(35f, 14f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                                drawPath(poly(::px, ::py, 39f to 10f, 35.5f to 20f, 29f to 13.5f), sCol)
                                drawPath(poly(::px, ::py, 9f to 38f, 19f to 34.5f, 12.5f to 28f), sCol)
                            }
                            ShapeKind.CURVED_LINE -> {
                                val curve = Path().apply {
                                    moveTo(px(8f), py(36f))
                                    cubicTo(px(16f), py(8f), px(32f), py(40f), px(40f), py(12f))
                                }
                                drawPath(curve, sCol, style = Stroke(sw(2.8f), cap = StrokeCap.Round))
                            }
                            ShapeKind.CIRCLE, ShapeKind.OVAL -> {
                                drawRoundRect(
                                    fillCol,
                                    pt(8f, if (shapeKind == ShapeKind.OVAL) 13f else 9f),
                                    Size(32f * u, (if (shapeKind == ShapeKind.OVAL) 22f else 30f) * u),
                                    CornerRadius(16f * u, 16f * u)
                                )
                                drawRoundRect(
                                    sCol,
                                    pt(8f, if (shapeKind == ShapeKind.OVAL) 13f else 9f),
                                    Size(32f * u, (if (shapeKind == ShapeKind.OVAL) 22f else 30f) * u),
                                    CornerRadius(16f * u, 16f * u),
                                    style = Stroke(sw(2.7f))
                                )
                            }
                            ShapeKind.RECTANGLE, ShapeKind.ROUNDED_RECT -> {
                                val cr = if (shapeKind == ShapeKind.ROUNDED_RECT) 8f * u else 2.2f * u
                                drawRoundRect(fillCol, pt(9f, 12f), Size(30f * u, 24f * u), CornerRadius(cr, cr))
                                drawRoundRect(sCol, pt(9f, 12f), Size(30f * u, 24f * u), CornerRadius(cr, cr), style = Stroke(sw(2.7f)))
                            }
                            ShapeKind.SQUARE, ShapeKind.ROUNDED_SQUARE -> {
                                val cr = if (shapeKind == ShapeKind.ROUNDED_SQUARE) 8f * u else 2.2f * u
                                drawRoundRect(fillCol, pt(10f, 10f), Size(28f * u, 28f * u), CornerRadius(cr, cr))
                                drawRoundRect(sCol, pt(10f, 10f), Size(28f * u, 28f * u), CornerRadius(cr, cr), style = Stroke(sw(2.7f)))
                            }
                            ShapeKind.TRIANGLE, ShapeKind.RIGHT_TRIANGLE -> {
                                val tri = if (shapeKind == ShapeKind.RIGHT_TRIANGLE) {
                                    poly(::px, ::py, 10f to 38f, 10f to 10f, 38f to 38f)
                                } else {
                                    poly(::px, ::py, 24f to 9f, 39f to 38f, 9f to 38f)
                                }
                                drawPath(tri, fillCol)
                                drawPath(tri, sCol, style = Stroke(sw(2.7f), join = StrokeJoin.Round))
                            }
                            ShapeKind.PARALLELOGRAM -> {
                                val p = poly(::px, ::py, 15f to 13f, 40f to 13f, 33f to 35f, 8f to 35f)
                                drawPath(p, fillCol)
                                drawPath(p, sCol, style = Stroke(sw(2.6f), join = StrokeJoin.Round))
                            }
                            ShapeKind.TRAPEZOID -> {
                                val t = poly(::px, ::py, 15f to 13f, 33f to 13f, 40f to 35f, 8f to 35f)
                                drawPath(t, fillCol)
                                drawPath(t, sCol, style = Stroke(sw(2.6f), join = StrokeJoin.Round))
                            }
                            ShapeKind.DIAMOND, ShapeKind.RHOMBUS -> {
                                val d = poly(::px, ::py, 24f to 7f, 40f to 24f, 24f to 41f, 8f to 24f)
                                drawPath(d, fillCol)
                                drawPath(d, sCol, style = Stroke(sw(2.6f), join = StrokeJoin.Round))
                            }
                            ShapeKind.PENTAGON, ShapeKind.HEXAGON, ShapeKind.OCTAGON -> {
                                val sides = when (shapeKind) {
                                    ShapeKind.PENTAGON -> 5
                                    ShapeKind.HEXAGON -> 6
                                    else -> 8
                                }
                                val gp = Path().apply {
                                    for (i in 0 until sides) {
                                        val ang = (i * (360.0 / sides) - 90.0) * PI / 180.0
                                        val hx = 24f + 15f * cos(ang).toFloat()
                                        val hy = 24f + 15f * sin(ang).toFloat()
                                        if (i == 0) moveTo(px(hx), py(hy)) else lineTo(px(hx), py(hy))
                                    }
                                    close()
                                }
                                drawPath(gp, fillCol)
                                drawPath(gp, sCol, style = Stroke(sw(2.6f), join = StrokeJoin.Round))
                            }
                            ShapeKind.STAR -> {
                                val star = poly(
                                    ::px, ::py,
                                    24f to 7.5f, 28.4f to 17.5f, 39.5f to 18.8f, 31.2f to 26.2f, 33.4f to 37.5f,
                                    24f to 31.8f, 14.6f to 37.5f, 16.8f to 26.2f, 8.5f to 18.8f, 19.6f to 17.5f
                                )
                                drawPath(star, fillCol)
                                drawPath(star, sCol, style = Stroke(sw(2.4f), join = StrokeJoin.Round))
                            }
                            ShapeKind.HEART -> {
                                val hp = Path().apply {
                                    moveTo(px(24f), py(39f))
                                    cubicTo(px(8f), py(29f), px(8f), py(12f), px(17.5f), py(11f))
                                    cubicTo(px(22f), py(10.5f), px(24f), py(15f), px(24f), py(16.5f))
                                    cubicTo(px(24f), py(15f), px(26f), py(10.5f), px(30.5f), py(11f))
                                    cubicTo(px(40f), py(12f), px(40f), py(29f), px(24f), py(39f))
                                    close()
                                }
                                drawPath(hp, fillCol)
                                drawPath(hp, sCol, style = Stroke(sw(2.4f), join = StrokeJoin.Round))
                            }
                            ShapeKind.CALLOUT -> {
                                val cb = poly(::px, ::py, 9f to 10f, 39f to 10f, 39f to 31f, 23f to 31f, 15f to 39f, 16f to 31f, 9f to 31f)
                                drawPath(cb, fillCol)
                                drawPath(cb, sCol, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                            }
                            ShapeKind.BRACKET -> {
                                val bp = Path().apply {
                                    moveTo(px(28f), py(9f))
                                    lineTo(px(18f), py(9f))
                                    lineTo(px(18f), py(39f))
                                    lineTo(px(28f), py(39f))
                                }
                                drawPath(bp, sCol, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            ShapeKind.CHECKMARK -> {
                                val ck = Path().apply {
                                    moveTo(px(10f), py(25f))
                                    lineTo(px(20f), py(35f))
                                    lineTo(px(38f), py(13f))
                                }
                                drawPath(ck, sCol, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            ShapeKind.CROSS -> {
                                drawLine(sCol, pt(12f, 12f), pt(36f, 36f), strokeWidth = sw(3.0f), cap = StrokeCap.Round)
                                drawLine(sCol, pt(36f, 12f), pt(12f, 36f), strokeWidth = sw(3.0f), cap = StrokeCap.Round)
                            }
                        }
                    } else {
                        when (resolvedSampleId) {
                            "shp_nested_geo" -> {
                                val hex = Path().apply {
                                    for (i in 0 until 6) {
                                        val ang = (i * 60.0 - 90.0) * PI / 180.0
                                        val hx = 22f + 13f * cos(ang).toFloat()
                                        val hy = 25f + 13f * sin(ang).toFloat()
                                        if (i == 0) moveTo(px(hx), py(hy)) else lineTo(px(hx), py(hy))
                                    }
                                    close()
                                }
                                drawPath(hex, blue.copy(alpha = 0.20f))
                                drawPath(hex, blue, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                                drawCircle(teal.copy(alpha = 0.26f), radius = 8.5f * u, center = pt(32f, 16f))
                                drawCircle(teal, radius = 8.5f * u, center = pt(32f, 16f), style = Stroke(sw(2.3f)))
                            }
                            "shp_ruler_angle" -> {
                                val tri = poly(::px, ::py, 9f to 38f, 9f to 10f, 38f to 38f)
                                drawPath(tri, blue.copy(alpha = 0.20f))
                                drawPath(tri, blue, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                                val cut = poly(::px, ::py, 15f to 32f, 15f to 22f, 25f to 32f)
                                drawPath(cut, barrelLight)
                                drawPath(cut, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                                drawCircle(amber, radius = 6.2f * u, center = pt(33f, 15.5f), style = Stroke(sw(2.4f)))
                            }
                            "shp_3d_cube" -> {
                                val topFace = poly(::px, ::py, 24f to 8f, 38f to 16f, 24f to 24f, 10f to 16f)
                                val leftFace = poly(::px, ::py, 10f to 16f, 24f to 24f, 24f to 40f, 10f to 32f)
                                val rightFace = poly(::px, ::py, 24f to 24f, 38f to 16f, 38f to 32f, 24f to 40f)
                                drawPath(topFace, blue.copy(alpha = 0.36f))
                                drawPath(leftFace, teal.copy(alpha = 0.28f))
                                drawPath(rightFace, blue.copy(alpha = 0.16f))
                                listOf(topFace, leftFace, rightFace).forEach {
                                    drawPath(it, blue, style = Stroke(sw(2.2f), join = StrokeJoin.Round))
                                }
                            }
                            else -> {
                                drawCircle(blue.copy(alpha = 0.22f), radius = 9.5f * u, center = pt(31f, 17f))
                                drawCircle(blue, radius = 9.5f * u, center = pt(31f, 17f), style = Stroke(sw(2.5f)))
                                drawRoundRect(teal.copy(alpha = 0.24f), pt(8.5f, 21f), Size(16.5f * u, 16.5f * u), CornerRadius(2.4f * u, 2.4f * u))
                                drawRoundRect(teal, pt(8.5f, 21f), Size(16.5f * u, 16.5f * u), CornerRadius(2.4f * u, 2.4f * u), style = Stroke(sw(2.5f)))
                                val tri = poly(::px, ::py, 30.5f to 22f, 40f to 39.5f, 21f to 39.5f)
                                drawPath(tri, barrelLight)
                                drawPath(tri, amber.copy(alpha = 0.30f))
                                drawPath(tri, amber, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                            }
                        }
                    }
                }

                SlateToolIconKind.INSERT_PLUS -> {
                    when (resolvedSampleId) {
                        "ins_grid_plus" -> {
                            listOf(pt(9f, 9f), pt(26f, 9f), pt(9f, 26f)).forEach { p ->
                                drawRoundRect(outline.copy(alpha = 0.16f), p, Size(13f * u, 13f * u), CornerRadius(3.5f * u, 3.5f * u))
                                drawRoundRect(outline.copy(alpha = 0.72f), p, Size(13f * u, 13f * u), CornerRadius(3.5f * u, 3.5f * u), style = Stroke(sw(1.8f)))
                            }
                            drawRoundRect(themeAccent, pt(26f, 26f), Size(13f * u, 13f * u), CornerRadius(4f * u, 4f * u))
                            drawLine(slateTheme.accentFg, pt(32.5f, 29f), pt(32.5f, 36f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29f, 32.5f), pt(36f, 32.5f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                        "ins_layer_stack" -> {
                            drawRoundRect(slateTheme.secondary.copy(alpha = 0.25f), pt(12f, 8f), Size(25f * u, 25f * u), CornerRadius(6f * u, 6f * u))
                            drawRoundRect(barrelLight, pt(8.5f, 12.5f), Size(25f * u, 25f * u), CornerRadius(6f * u, 6f * u))
                            drawRoundRect(themeAccent, pt(8.5f, 12.5f), Size(25f * u, 25f * u), CornerRadius(6f * u, 6f * u), style = Stroke(sw(2.2f)))
                            drawLine(themeAccent, pt(21f, 18.5f), pt(21f, 31.5f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                            drawLine(themeAccent, pt(14.5f, 25f), pt(27.5f, 25f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                        }
                        "ins_clean_ring" -> {
                            drawCircle(themeAccent.copy(alpha = 0.16f), radius = 16.5f * u, center = pt(24f, 24f))
                            drawCircle(themeAccent, radius = 16.5f * u, center = pt(24f, 24f), style = Stroke(sw(2.5f)))
                            drawLine(themeAccent, pt(24f, 15f), pt(24f, 33f), strokeWidth = sw(3.2f), cap = StrokeCap.Round)
                            drawLine(themeAccent, pt(15f, 24f), pt(33f, 24f), strokeWidth = sw(3.2f), cap = StrokeCap.Round)
                        }
                        else -> {
                            drawRoundRect(
                                color = themeAccent.copy(alpha = 0.16f),
                                topLeft = pt(7.5f, 9.5f),
                                size = Size(25f * u, 25f * u),
                                cornerRadius = CornerRadius(6.5f * u, 6.5f * u)
                            )
                            drawRoundRect(
                                color = outline.copy(alpha = 0.7f),
                                topLeft = pt(7.5f, 9.5f),
                                size = Size(25f * u, 25f * u),
                                cornerRadius = CornerRadius(6.5f * u, 6.5f * u),
                                style = Stroke(sw(2.1f))
                            )
                            drawCircle(slateTheme.secondary, radius = 2.4f * u, center = pt(15.5f, 17.5f))
                            drawLine(outline.copy(alpha = 0.55f), pt(13f, 25.5f), pt(22.5f, 25.5f), strokeWidth = sw(2.0f), cap = StrokeCap.Round)
                            drawCircle(themeAccent, radius = 9.5f * u, center = pt(31.5f, 31.5f))
                            drawCircle(barrelLight, radius = 9.5f * u, center = pt(31.5f, 31.5f), style = Stroke(sw(1.6f)))
                            drawLine(slateTheme.accentFg, pt(31.5f, 26.8f), pt(31.5f, 36.2f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(26.8f, 31.5f), pt(36.2f, 31.5f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                        }
                    }
                }

                SlateToolIconKind.TREASURE_BOX -> {
                    val woodDark = if (isDarkSurface) Color(0xFFB45309) else Color(0xFF92400E)
                    val woodWarm = Color(0xFFD97706)
                    val gold = Color(0xFFFBBF24)
                    when (resolvedSampleId) {
                        "tr_briefcase" -> {
                            drawRoundRect(outline, pt(18f, 8.5f), Size(12f * u, 6.5f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(2.4f)))
                            drawRoundRect(themeAccent, pt(8f, 14.5f), Size(32f * u, 23f * u), CornerRadius(4.5f * u, 4.5f * u))
                            drawRoundRect(outline, pt(8f, 14.5f), Size(32f * u, 23f * u), CornerRadius(4.5f * u, 4.5f * u), style = Stroke(sw(2.0f)))
                            drawLine(Color.White.copy(alpha = 0.7f), pt(8f, 24.5f), pt(40f, 24.5f), strokeWidth = sw(1.8f))
                            drawRoundRect(gold, pt(21f, 21.5f), Size(6f * u, 6f * u), CornerRadius(1.5f * u, 1.5f * u))
                        }
                        "tr_vault_gem" -> {
                            val gem = poly(::px, ::py, 15f to 10f, 33f to 10f, 40f to 19f, 24f to 38f, 8f to 19f)
                            drawPath(gem, slateTheme.secondary.copy(alpha = 0.35f))
                            drawPath(gem, slateTheme.accent, style = Stroke(sw(2.4f), join = StrokeJoin.Round))
                            drawLine(slateTheme.accent, pt(8f, 19f), pt(40f, 19f), strokeWidth = sw(1.8f))
                            drawLine(slateTheme.accent, pt(18f, 19f), pt(24f, 38f), strokeWidth = sw(1.6f))
                            drawLine(slateTheme.accent, pt(30f, 19f), pt(24f, 38f), strokeWidth = sw(1.6f))
                        }
                        "tr_drawer_grid" -> {
                            drawRoundRect(barrelMid, pt(9f, 9f), Size(30f * u, 30f * u), CornerRadius(4.5f * u, 4.5f * u))
                            drawRoundRect(outline, pt(9f, 9f), Size(30f * u, 30f * u), CornerRadius(4.5f * u, 4.5f * u), style = Stroke(sw(2.1f)))
                            drawLine(outline, pt(9f, 24f), pt(39f, 24f), strokeWidth = sw(1.9f))
                            drawRoundRect(gold, pt(19f, 14.5f), Size(10f * u, 3.8f * u), CornerRadius(1.9f * u, 1.9f * u))
                            drawRoundRect(gold, pt(19f, 29.5f), Size(10f * u, 3.8f * u), CornerRadius(1.9f * u, 1.9f * u))
                        }
                        else -> {
                            val lid = Path().apply {
                                moveTo(px(8.5f), py(21.5f))
                                cubicTo(px(9.5f), py(11.5f), px(38.5f), py(11.5f), px(39.5f), py(21.5f))
                                close()
                            }
                            drawPath(lid, woodWarm)
                            drawPath(lid, outline, style = Stroke(sw(2.0f), join = StrokeJoin.Round))
                            drawRoundRect(woodDark, pt(8.5f, 21.5f), Size(31f * u, 16.5f * u), CornerRadius(3.2f * u, 3.2f * u))
                            drawRoundRect(outline, pt(8.5f, 21.5f), Size(31f * u, 16.5f * u), CornerRadius(3.2f * u, 3.2f * u), style = Stroke(sw(2.0f)))
                            drawRect(gold, pt(14.5f, 14.8f), Size(3.6f * u, 23.0f * u))
                            drawRect(gold, pt(29.9f, 14.8f), Size(3.6f * u, 23.0f * u))
                            drawRoundRect(gold, pt(20.6f, 18.8f), Size(6.8f * u, 8.2f * u), CornerRadius(1.8f * u, 1.8f * u))
                            drawRoundRect(outline, pt(20.6f, 18.8f), Size(6.8f * u, 8.2f * u), CornerRadius(1.8f * u, 1.8f * u), style = Stroke(sw(1.6f)))
                            drawCircle(outline, radius = 1.2f * u, center = pt(24f, 22.8f))
                            drawLine(gold, pt(37.5f, 7.5f), pt(37.5f, 12.5f), strokeWidth = sw(1.8f), cap = StrokeCap.Round)
                            drawLine(gold, pt(35f, 10f), pt(40f, 10f), strokeWidth = sw(1.8f), cap = StrokeCap.Round)
                        }
                    }
                }

                SlateToolIconKind.ADD_PAGE -> {
                    when (resolvedSampleId) {
                        "pg_stack" -> {
                            drawRoundRect(barrelMid, pt(13f, 6.5f), Size(22f * u, 28f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(outline.copy(alpha = 0.6f), pt(13f, 6.5f), Size(22f * u, 28f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(1.6f)))
                            drawRoundRect(barrelLight, pt(8.5f, 10.5f), Size(22f * u, 28f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(outline, pt(8.5f, 10.5f), Size(22f * u, 28f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(2.0f)))
                            drawCircle(themeAccent, radius = 8.4f * u, center = pt(33.5f, 34.0f))
                            drawLine(slateTheme.accentFg, pt(33.5f, 29.8f), pt(33.5f, 38.2f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29.3f, 34.0f), pt(37.7f, 34.0f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                        "pg_ruled_pad" -> {
                            drawRoundRect(barrelLight, pt(9.5f, 9f), Size(25f * u, 30f * u), CornerRadius(3.5f * u, 3.5f * u))
                            drawRoundRect(outline, pt(9.5f, 9f), Size(25f * u, 30f * u), CornerRadius(3.5f * u, 3.5f * u), style = Stroke(sw(2.0f)))
                            listOf(14f, 20f, 26f, 31f).forEach { rx ->
                                drawLine(themeAccent, pt(rx, 6.5f), pt(rx, 11.5f), strokeWidth = sw(2.0f), cap = StrokeCap.Round)
                            }
                            drawLine(outline.copy(alpha = 0.45f), pt(13.5f, 18f), pt(30f, 18f), strokeWidth = sw(1.6f))
                            drawLine(outline.copy(alpha = 0.45f), pt(13.5f, 24f), pt(27f, 24f), strokeWidth = sw(1.6f))
                            drawCircle(themeAccent, radius = 8.4f * u, center = pt(33.5f, 34.0f))
                            drawLine(slateTheme.accentFg, pt(33.5f, 29.8f), pt(33.5f, 38.2f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29.3f, 34.0f), pt(37.7f, 34.0f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                        "pg_tab_slide" -> {
                            drawRoundRect(barrelLight, pt(7f, 11f), Size(32f * u, 22f * u), CornerRadius(4f * u, 4f * u))
                            drawRoundRect(outline, pt(7f, 11f), Size(32f * u, 22f * u), CornerRadius(4f * u, 4f * u), style = Stroke(sw(2.1f)))
                            drawRect(themeAccent.copy(alpha = 0.25f), pt(10f, 14f), Size(26f * u, 5f * u))
                            drawCircle(themeAccent, radius = 8.4f * u, center = pt(34.0f, 33.5f))
                            drawLine(slateTheme.accentFg, pt(34.0f, 29.3f), pt(34.0f, 37.7f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29.8f, 33.5f), pt(38.2f, 33.5f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                        else -> {
                            val pageShape = Path().apply {
                                moveTo(px(10f), py(7f))
                                lineTo(px(27f), py(7f))
                                lineTo(px(34f), py(14f))
                                lineTo(px(34f), py(39f))
                                lineTo(px(10f), py(39f))
                                close()
                            }
                            drawPath(pageShape, barrelLight)
                            drawPath(pageShape, outline, style = Stroke(sw(2.1f), join = StrokeJoin.Round))
                            val fold = poly(::px, ::py, 27f to 7f, 27f to 14f, 34f to 14f)
                            drawPath(fold, metallicSilver)
                            drawPath(fold, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                            drawLine(outline.copy(alpha = 0.4f), pt(14.5f, 19.5f), pt(26.5f, 19.5f), strokeWidth = sw(1.6f), cap = StrokeCap.Round)
                            drawLine(outline.copy(alpha = 0.4f), pt(14.5f, 25.0f), pt(23.5f, 25.0f), strokeWidth = sw(1.6f), cap = StrokeCap.Round)
                            drawCircle(themeAccent, radius = 8.4f * u, center = pt(33.5f, 34.0f))
                            drawCircle(barrelLight, radius = 8.4f * u, center = pt(33.5f, 34.0f), style = Stroke(sw(1.4f)))
                            drawLine(slateTheme.accentFg, pt(33.5f, 29.8f), pt(33.5f, 38.2f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29.3f, 34.0f), pt(37.7f, 34.0f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                    }
                }

                SlateToolIconKind.INSERT_IMAGE -> {
                    val frameCol = if (isDarkSurface) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    drawRoundRect(barrelLight, pt(8f, 10f), Size(32f * u, 28f * u), CornerRadius(4.4f * u, 4.4f * u))
                    drawRoundRect(frameCol, pt(8f, 10f), Size(32f * u, 28f * u), CornerRadius(4.4f * u, 4.4f * u), style = Stroke(sw(2.5f)))
                    drawCircle(Color(0xFFF59E0B), radius = 3.2f * u, center = pt(31f, 18f))
                    val mtn = poly(::px, ::py, 11.5f to 34f, 20f to 22f, 26.5f to 30.5f, 30.8f to 25.5f, 36.5f to 34f)
                    drawPath(mtn, if (isDarkSurface) Color(0xFF2DD4BF) else Color(0xFF0F766E))
                }

                SlateToolIconKind.INSERT_SIGNATURE -> {
                    val sigCol = if (isDarkSurface) Color(0xFF4ADE80) else Color(0xFF15803D)
                    val wave = Path().apply {
                        moveTo(px(8.5f), py(33f))
                        cubicTo(px(12f), py(24f), px(16.5f), py(24f), px(18.5f), py(32.5f))
                        cubicTo(px(20.5f), py(38f), px(24f), py(37.5f), px(27f), py(30.5f))
                        quadraticTo(px(30.5f), py(26f), px(38.5f), py(31.5f))
                    }
                    drawPath(wave, sigCol, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    rotate(40f, pivot = pt(31f, 17f)) {
                        val penBody = poly(::px, ::py, 28.2f to 7.5f, 33.8f to 7.5f, 33.8f to 22f, 31f to 27.5f, 28.2f to 22f)
                        drawPath(penBody, sigCol)
                        drawPath(penBody, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                    }
                }

                SlateToolIconKind.INSERT_STAMP -> {
                    val stampRed = if (isDarkSurface) Color(0xFFFB7185) else Color(0xFFDC2626)
                    drawCircle(Color(0xFFF59E0B), radius = 5.5f * u, center = pt(24f, 12.5f))
                    drawCircle(outline, radius = 5.5f * u, center = pt(24f, 12.5f), style = Stroke(sw(2f)))
                    val neck = poly(::px, ::py, 20.5f to 16.5f, 27.5f to 16.5f, 29f to 26.5f, 19f to 26.5f)
                    drawPath(neck, Color(0xFFD97706))
                    drawPath(neck, outline, style = Stroke(sw(2f), join = StrokeJoin.Round))
                    drawRoundRect(metallicSilver, pt(10f, 26.5f), Size(28f * u, 6.5f * u), CornerRadius(2.5f * u, 2.5f * u))
                    drawRoundRect(outline, pt(10f, 26.5f), Size(28f * u, 6.5f * u), CornerRadius(2.5f * u, 2.5f * u), style = Stroke(sw(2f)))
                    drawRoundRect(stampRed, pt(10f, 35.5f), Size(28f * u, 4.5f * u), CornerRadius(2f * u, 2f * u))
                }

                SlateToolIconKind.INSERT_STICKER -> {
                    val stickerBg = Color(0xFFFEF08A)
                    val borderCol = if (isDarkSurface) Color(0xFFFBBF24) else Color(0xFFD97706)
                    val sheet = Path().apply {
                        moveTo(px(10f), py(10f))
                        lineTo(px(38f), py(10f))
                        lineTo(px(38f), py(28.5f))
                        lineTo(px(28.5f), py(38f))
                        lineTo(px(10f), py(38f))
                        close()
                    }
                    drawPath(sheet, stickerBg)
                    drawPath(sheet, borderCol, style = Stroke(sw(2.4f), join = StrokeJoin.Round))
                    val fold = poly(::px, ::py, 28.5f to 28.5f, 38f to 28.5f, 28.5f to 38f)
                    drawPath(fold, Color(0xFFF59E0B))
                    drawPath(fold, borderCol, style = Stroke(sw(1.8f), join = StrokeJoin.Round))
                    val star = poly(
                        ::px, ::py,
                        22.5f to 15f, 24.4f to 19.6f, 29.2f to 20.1f, 25.6f to 23.3f, 26.6f to 28f,
                        22.5f to 25.5f, 18.4f to 28f, 19.4f to 23.3f, 15.8f to 20.1f, 20.6f to 19.6f
                    )
                    drawPath(star, Color(0xFFEA580C))
                }

                SlateToolIconKind.INSERT_LINK -> {
                    val linkCol = if (isDarkSurface) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    rotate(-45f, pivot = pt(24f, 24f)) {
                        drawRoundRect(
                            color = linkCol,
                            topLeft = pt(7.5f, 18.5f),
                            size = Size(16f * u, 11f * u),
                            cornerRadius = CornerRadius(5.5f * u, 5.5f * u),
                            style = Stroke(sw(3.1f))
                        )
                        drawRoundRect(
                            color = linkCol,
                            topLeft = pt(24.5f, 18.5f),
                            size = Size(16f * u, 11f * u),
                            cornerRadius = CornerRadius(5.5f * u, 5.5f * u),
                            style = Stroke(sw(3.1f))
                        )
                        drawLine(linkCol, pt(18.5f, 24f), pt(29.5f, 24f), strokeWidth = sw(3.1f), cap = StrokeCap.Round)
                    }
                }

                SlateToolIconKind.INSERT_VOICE_NOTE -> {
                    val micCol = if (isDarkSurface) Color(0xFF34D399) else Color(0xFF059669)
                    drawRoundRect(micCol.copy(alpha = 0.22f), pt(18.5f, 9f), Size(11f * u, 18.5f * u), CornerRadius(5.5f * u, 5.5f * u))
                    drawRoundRect(micCol, pt(18.5f, 9f), Size(11f * u, 18.5f * u), CornerRadius(5.5f * u, 5.5f * u), style = Stroke(sw(2.5f)))
                    val cradle = Path().apply {
                        moveTo(px(14f), py(23f))
                        cubicTo(px(14f), py(32.5f), px(34f), py(32.5f), px(34f), py(23f))
                    }
                    drawPath(cradle, micCol, style = Stroke(sw(2.5f), cap = StrokeCap.Round))
                    drawLine(micCol, pt(24f, 30.5f), pt(24f, 38.5f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                    drawLine(micCol, pt(18f, 38.5f), pt(30f, 38.5f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                    val wave = Path().apply {
                        moveTo(px(37.5f), py(16f))
                        quadraticTo(px(41f), py(21f), px(37.5f), py(26f))
                    }
                    drawPath(wave, micCol, style = Stroke(sw(2.2f), cap = StrokeCap.Round))
                }

                SlateToolIconKind.INSERT_STICKY_NOTE -> {
                    val noteFill = Color(0xFFFEF08A)
                    val noteEdge = if (isDarkSurface) Color(0xFFFACC15) else Color(0xFFD97706)
                    val foldCol = Color(0xFFFDE047)
                    val body = Path().apply {
                        moveTo(px(10f), py(9.5f))
                        lineTo(px(38f), py(9.5f))
                        lineTo(px(38f), py(29f))
                        lineTo(px(29f), py(38.5f))
                        lineTo(px(10f), py(38.5f))
                        close()
                    }
                    drawPath(body, noteFill)
                    drawPath(body, noteEdge, style = Stroke(sw(2.3f), join = StrokeJoin.Round))
                    val fold = poly(::px, ::py, 29f to 29f, 38f to 29f, 29f to 38.5f)
                    drawPath(fold, foldCol)
                    drawPath(fold, noteEdge, style = Stroke(sw(1.8f), join = StrokeJoin.Round))
                    drawLine(noteEdge.copy(alpha = 0.85f), pt(15.5f, 17f), pt(32f, 17f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                    drawLine(noteEdge.copy(alpha = 0.85f), pt(15.5f, 23f), pt(29f, 23f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                    drawLine(noteEdge.copy(alpha = 0.85f), pt(15.5f, 29f), pt(24f, 29f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.TEXT_STYLE -> Unit
            }
        }
    }
}

private fun poly(px: (Float) -> Float, py: (Float) -> Float, vararg pts: Pair<Float, Float>): Path {
    return Path().apply {
        pts.forEachIndexed { i, (x, y) ->
            if (i == 0) moveTo(px(x), py(y)) else lineTo(px(x), py(y))
        }
        close()
    }
}
