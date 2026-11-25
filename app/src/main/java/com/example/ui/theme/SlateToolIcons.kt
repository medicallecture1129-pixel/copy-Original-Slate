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
import com.example.model.PenStyle
import com.example.model.TextFontChoice

enum class SlateToolIconKind {
    HAND_PAN,
    SELECT_BOX,
    SELECT_LASSO,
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
    textGlyphSize: TextUnit = 15.sp
) {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val toolStyle = custom.toolIconStyle
    val isDarkSurface = slateTheme.solidDockBg.luminance() < 0.45f
    val selectAnim by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "slate_tool_icon_select"
    )

    val safeModifier = modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
    if (kind == SlateToolIconKind.TEXT_STYLE) {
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
                // Clean editorial text frame with 4 corner bounding handles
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 1.dp)
            ) {
                Text(
                    text = "T",
                    color = safeInk,
                    fontFamily = textFontChoice.toComposeFontFamily(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = textGlyphSize,
                    lineHeight = textGlyphSize
                )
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
                    // Subtle palm arc showing tactile scroll/pan motion
                    val palmCrease = Path().apply {
                        moveTo(px(21f), py(28.5f))
                        quadraticTo(px(26.5f), py(27.2f), px(31.5f), py(31f))
                    }
                    drawPath(palmCrease, color = themeAccent.copy(alpha = 0.72f), style = Stroke(sw(1.8f), cap = StrokeCap.Round))
                }

                SlateToolIconKind.SELECT_BOX -> {
                    val marqueeCol = themeAccent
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
                    // Corner selection handles
                    listOf(pt(8.5f, 8.5f), pt(32.5f, 8.5f), pt(8.5f, 32.5f)).forEach { corner ->
                        drawCircle(barrelLight, radius = 2.3f * u, center = corner)
                        drawCircle(marqueeCol, radius = 2.3f * u, center = corner, style = Stroke(sw(1.6f)))
                    }
                    // Precision selection pointer arrow at bottom-right
                    val cursor = poly(::px, ::py, 25.5f to 21.5f, 25.5f to 40f, 30.6f to 35.4f, 34.4f to 42f, 37.8f to 40.2f, 34f to 33.6f, 40.2f to 33f)
                    drawPath(cursor, Color.White)
                    drawPath(cursor, Color(0xFF0F172A), style = Stroke(sw(2.0f), join = StrokeJoin.Round))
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
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.8f * u, 3.0f * u))
                        )
                    )
                    // Sparkle + knot + trailing rope
                    val tail = Path().apply {
                        moveTo(px(14.8f), py(33.4f))
                        cubicTo(px(11.5f), py(38.5f), px(16.5f), py(42.5f), px(21.5f), py(40.2f))
                    }
                    drawPath(tail, color = lassoCol, style = Stroke(sw(2.6f), cap = StrokeCap.Round))
                    drawCircle(color = barrelLight, radius = 3.6f * u, center = pt(16f, 30.5f))
                    drawCircle(color = lassoCol, radius = 3.6f * u, center = pt(16f, 30.5f), style = Stroke(sw(2.2f)))
                    drawCircle(color = lassoCol, radius = 1.6f * u, center = pt(27f, 19.5f))
                }

                SlateToolIconKind.PEN_BALLPOINT -> {
                    // Sleek retractable click pen with chrome clip, colored grip, silver cone & rolling ball tip
                    val inkTrail = Path().apply {
                        moveTo(px(7.0f), py(37.5f))
                        quadraticTo(px(10.5f), py(41.2f), px(15.5f), py(39.0f))
                    }
                    drawPath(inkTrail, inkColor.copy(alpha = 0.85f), style = Stroke(sw(2.0f), cap = StrokeCap.Round))
                    rotate(42f, pivot = pt(24f, 24f)) {
                        // Top click plunger
                        drawRoundRect(metallicSilver, pt(21.5f, 6.2f), Size(5.0f * u, 3.8f * u), CornerRadius(1.4f * u, 1.4f * u))
                        drawRoundRect(outline, pt(21.5f, 6.2f), Size(5.0f * u, 3.8f * u), CornerRadius(1.4f * u, 1.4f * u), style = Stroke(sw(1.4f)))
                        // Chrome side pocket clip
                        val clip = Path().apply {
                            moveTo(px(29.0f), py(11.6f))
                            lineTo(px(32.5f), py(12.6f))
                            lineTo(px(32.5f), py(22.4f))
                        }
                        drawPath(clip, metallicSilver, style = Stroke(sw(2.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(clip, outline, style = Stroke(sw(1.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        // Upper pearl barrel + lower active-ink grip collar
                        drawRoundRect(barrelLight, pt(19.0f, 10.0f), Size(10.0f * u, 19.6f * u), CornerRadius(2.4f * u, 2.4f * u))
                        drawRect(inkColor, pt(19.0f, 21.4f), Size(10.0f * u, 8.2f * u))
                        drawRoundRect(outline, pt(19.0f, 10.0f), Size(10.0f * u, 19.6f * u), CornerRadius(2.4f * u, 2.4f * u), style = Stroke(sw(1.6f)))
                        drawLine(outline, pt(19.2f, 21.4f), pt(28.8f, 21.4f), strokeWidth = sw(1.2f))
                        // Conical steel nose + distinct rolling ball tip
                        val cone = poly(::px, ::py, 19.4f to 29.6f, 28.6f to 29.6f, 25.3f to 37.6f, 22.7f to 37.6f)
                        drawPath(cone, metallicSilver)
                        drawPath(cone, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                        drawCircle(inkColor, radius = 2.1f * u, center = pt(24f, 39.6f))
                        drawCircle(outline, radius = 2.1f * u, center = pt(24f, 39.6f), style = Stroke(sw(1.2f)))
                    }
                }

                SlateToolIconKind.PEN_HARD_TIP -> {
                    // Technical architectural fineliner: caliber ring barrel, chrome sleeve & needle-point metal pipe
                    drawLine(inkColor.copy(alpha = 0.90f), pt(7.0f, 39.8f), pt(15.2f, 39.8f), strokeWidth = sw(2.0f), cap = StrokeCap.Round)
                    drawCircle(inkColor, radius = 1.6f * u, center = pt(7.0f, 39.8f))
                    rotate(42f, pivot = pt(24f, 24f)) {
                        // Flat technical cap
                        drawRoundRect(inkColor, pt(19.2f, 6.4f), Size(9.6f * u, 4.4f * u), CornerRadius(1.2f * u, 1.2f * u))
                        drawRoundRect(outline, pt(19.2f, 6.4f), Size(9.6f * u, 4.4f * u), CornerRadius(1.2f * u, 1.2f * u), style = Stroke(sw(1.5f)))
                        // Drafting barrel with center caliber band
                        drawRect(barrelLight, pt(19.2f, 10.8f), Size(9.6f * u, 16.0f * u))
                        drawRect(inkColor, pt(19.2f, 16.4f), Size(9.6f * u, 4.2f * u))
                        drawRect(outline, pt(19.2f, 10.8f), Size(9.6f * u, 16.0f * u), style = Stroke(sw(1.6f)))
                        // Stepped chrome collar + tubular needle pipe + rigid micro point
                        val collar = poly(::px, ::py, 19.6f to 26.8f, 28.4f to 26.8f, 26.6f to 31.8f, 21.4f to 31.8f)
                        drawPath(collar, metallicSilver)
                        drawPath(collar, outline, style = Stroke(sw(1.5f), join = StrokeJoin.Round))
                        drawRect(metallicSilver, pt(22.5f, 31.8f), Size(3.0f * u, 5.2f * u))
                        drawRect(outline, pt(22.5f, 31.8f), Size(3.0f * u, 5.2f * u), style = Stroke(sw(1.3f)))
                        drawLine(inkColor, pt(24f, 37.0f), pt(24f, 41.2f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                        drawCircle(outline, radius = 1.2f * u, center = pt(24f, 41.2f))
                    }
                }

                SlateToolIconKind.PEN_FOUNTAIN -> {
                    // Iconic luxury fountain pen: tapered ink barrel, gold band, sculpted winged nib & ink droplet
                    val goldBright = Color(0xFFFDE68A)
                    val goldRich = Color(0xFFF59E0B)
                    rotate(42f, pivot = pt(24f, 24f)) {
                        // Lacquered barrel + crisp glossy highlight
                        drawRoundRect(inkColor, pt(19.0f, 6.4f), Size(10.0f * u, 14.2f * u), CornerRadius(3.0f * u, 3.0f * u))
                        drawLine(Color.White.copy(alpha = 0.40f), pt(21.6f, 8.6f), pt(21.6f, 18.6f), strokeWidth = sw(1.4f), cap = StrokeCap.Round)
                        drawRoundRect(outline, pt(19.0f, 6.4f), Size(10.0f * u, 14.2f * u), CornerRadius(3.0f * u, 3.0f * u), style = Stroke(sw(1.6f)))
                        // Gold waist band
                        drawRoundRect(goldRich, pt(18.0f, 20.6f), Size(12.0f * u, 3.0f * u), CornerRadius(1.0f * u, 1.0f * u))
                        drawRoundRect(outline, pt(18.0f, 20.6f), Size(12.0f * u, 3.0f * u), CornerRadius(1.0f * u, 1.0f * u), style = Stroke(sw(1.4f)))
                        // Prominent two-tone gold winged spearhead nib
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
                        // Breather hole + precision central ink slit + ink bead
                        drawCircle(outline, radius = 1.6f * u, center = pt(24f, 31.0f))
                        drawLine(outline, pt(24f, 32.6f), pt(24f, 40.6f), strokeWidth = sw(1.5f), cap = StrokeCap.Round)
                        drawCircle(inkColor, radius = 1.5f * u, center = pt(24f, 41.4f))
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
                    // Glowing translucent highlighter ribbon behind/below chisel nib
                    drawRoundRect(
                        color = inkColor.copy(alpha = 0.62f),
                        topLeft = pt(7.5f, 35.8f),
                        size = Size(33f * u, 6.4f * u),
                        cornerRadius = CornerRadius(3f * u, 3f * u)
                    )
                    rotate(42f, pivot = pt(24f, 20.2f)) {
                        drawRoundRect(barrelMid, pt(17.5f, 6.2f), Size(13f * u, 18.5f * u), CornerRadius(3.2f * u, 3.2f * u))
                        drawRoundRect(inkColor.copy(alpha = 0.35f), pt(17.5f, 6.2f), Size(13f * u, 5.2f * u), CornerRadius(2.4f * u, 2.4f * u))
                        drawRoundRect(outline, pt(17.5f, 6.2f), Size(13f * u, 18.5f * u), CornerRadius(3.2f * u, 3.2f * u), style = Stroke(sw(1.8f)))
                        val chisel = poly(::px, ::py, 19.2f to 24.7f, 28.8f to 24.7f, 28.0f to 35.2f, 20.0f to 31.8f)
                        drawPath(chisel, inkColor)
                        drawPath(chisel, outline, style = Stroke(sw(1.7f), join = StrokeJoin.Round))
                    }
                }

                SlateToolIconKind.ERASER_STROKE -> {
                    val sleeveCol = Color(0xFFF59E0B)
                    rotate(-38f, pivot = pt(23f, 20.5f)) {
                        drawRoundRect(sleeveCol, pt(15.2f, 7.2f), Size(13.6f * u, 14f * u), CornerRadius(2.6f * u, 2.6f * u))
                        drawRoundRect(outline, pt(15.2f, 7.2f), Size(13.6f * u, 14f * u), CornerRadius(2.6f * u, 2.6f * u), style = Stroke(sw(1.8f)))
                        drawRoundRect(Color(0xFFF8FAFC), pt(15.2f, 21.2f), Size(13.6f * u, 11f * u), CornerRadius(2.2f * u, 2.2f * u))
                        drawRoundRect(outline, pt(15.2f, 21.2f), Size(13.6f * u, 11f * u), CornerRadius(2.2f * u, 2.2f * u), style = Stroke(sw(1.8f)))
                    }
                    // Broken vector stroke: intact left arc + dashed erased right ghost arc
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

                SlateToolIconKind.ERASER_PIXEL -> {
                    val pxBlue = if (isDarkSurface) Color(0xFF60A5FA) else Color(0xFF2563EB)
                    rotate(-38f, pivot = pt(22f, 20.2f)) {
                        drawRoundRect(pxBlue, pt(15f, 7.8f), Size(12.5f * u, 13f * u), CornerRadius(2.5f * u, 2.5f * u))
                        drawRoundRect(outline, pt(15f, 7.8f), Size(12.5f * u, 13f * u), CornerRadius(2.5f * u, 2.5f * u), style = Stroke(sw(1.8f)))
                        drawRoundRect(Color(0xFFF8FAFC), pt(15f, 20.8f), Size(12.5f * u, 10f * u), CornerRadius(2f * u, 2f * u))
                        drawRoundRect(outline, pt(15f, 20.8f), Size(12.5f * u, 10f * u), CornerRadius(2f * u, 2f * u), style = Stroke(sw(1.8f)))
                    }
                    // Crisp 2x2 pixel grid showing partial pixel-by-pixel erasure
                    val pCol = if (isDarkSurface) Color(0xFF93C5FD) else Color(0xFF2563EB)
                    drawRect(pCol, pt(25.5f, 29f), Size(5.2f * u, 5.2f * u))
                    drawRect(pCol.copy(alpha = 0.28f), pt(31.8f, 29f), Size(5.2f * u, 5.2f * u))
                    drawRect(pCol.copy(alpha = 0.28f), pt(25.5f, 35.3f), Size(5.2f * u, 5.2f * u))
                    drawRect(pCol, pt(31.8f, 35.3f), Size(5.2f * u, 5.2f * u))
                }

                SlateToolIconKind.LASER_POINTER -> {
                    val dotCol = if (dynamicColor == Color.Unspecified) Color(0xFFEF4444) else dynamicColor
                    // Tapered laser beam + halo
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
                    // Concentric target glow reticle
                    drawCircle(dotCol.copy(alpha = 0.26f + 0.18f * selectAnim), radius = (8.0f + 1.6f * selectAnim) * u, center = pt(37.0f, 37.0f))
                    drawCircle(dotCol, radius = (4.2f + 0.5f * selectAnim) * u, center = pt(37.0f, 37.0f))
                    drawCircle(Color.White, radius = 1.6f * u, center = pt(37.0f, 37.0f))
                    // Sleek metallic laser presenter wand
                    rotate(-45f, pivot = pt(15.2f, 15.2f)) {
                        drawRoundRect(metallicSilver, pt(11.2f, 6.2f), Size(8.0f * u, 16.5f * u), CornerRadius(3.0f * u, 3.0f * u))
                        drawRoundRect(outline, pt(11.2f, 6.2f), Size(8.0f * u, 16.5f * u), CornerRadius(3.0f * u, 3.0f * u), style = Stroke(sw(1.8f)))
                        drawCircle(dotCol, radius = 2.0f * u, center = pt(15.2f, 15.2f))
                    }
                }

                SlateToolIconKind.SHAPES_DEFAULT -> {
                    val blue = themeAccent
                    val teal = slateTheme.secondary
                    val amber = Color(0xFFF59E0B)
                    drawCircle(blue.copy(alpha = 0.22f), radius = 9.5f * u, center = pt(31f, 17f))
                    drawCircle(blue, radius = 9.5f * u, center = pt(31f, 17f), style = Stroke(sw(2.5f)))
                    drawRoundRect(teal.copy(alpha = 0.24f), pt(8.5f, 21f), Size(16.5f * u, 16.5f * u), CornerRadius(2.4f * u, 2.4f * u))
                    drawRoundRect(teal, pt(8.5f, 21f), Size(16.5f * u, 16.5f * u), CornerRadius(2.4f * u, 2.4f * u), style = Stroke(sw(2.5f)))
                    val tri = poly(::px, ::py, 30.5f to 22f, 40f to 39.5f, 21f to 39.5f)
                    drawPath(tri, barrelLight)
                    drawPath(tri, amber.copy(alpha = 0.30f))
                    drawPath(tri, amber, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                }

                SlateToolIconKind.INSERT_PLUS -> {
                    // Layered media stack tile + vibrant circular + badge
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
                    // Small image/card lines inside tile so it reads as Insert Object
                    drawCircle(slateTheme.secondary, radius = 2.4f * u, center = pt(15.5f, 17.5f))
                    drawLine(outline.copy(alpha = 0.55f), pt(13f, 25.5f), pt(22.5f, 25.5f), strokeWidth = sw(2.0f), cap = StrokeCap.Round)
                    // Bold accented circular + badge at bottom-right
                    drawCircle(themeAccent, radius = 9.5f * u, center = pt(31.5f, 31.5f))
                    drawCircle(barrelLight, radius = 9.5f * u, center = pt(31.5f, 31.5f), style = Stroke(sw(1.6f)))
                    drawLine(slateTheme.accentFg, pt(31.5f, 26.8f), pt(31.5f, 36.2f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                    drawLine(slateTheme.accentFg, pt(26.8f, 31.5f), pt(36.2f, 31.5f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.TREASURE_BOX -> {
                    // Golden-clasped treasure chest with sparkle
                    val woodDark = if (isDarkSurface) Color(0xFFB45309) else Color(0xFF92400E)
                    val woodWarm = Color(0xFFD97706)
                    val gold = Color(0xFFFBBF24)
                    // Domed chest lid
                    val lid = Path().apply {
                        moveTo(px(8.5f), py(21.5f))
                        cubicTo(px(9.5f), py(11.5f), px(38.5f), py(11.5f), px(39.5f), py(21.5f))
                        close()
                    }
                    drawPath(lid, woodWarm)
                    drawPath(lid, outline, style = Stroke(sw(2.0f), join = StrokeJoin.Round))
                    // Chest lower base
                    drawRoundRect(woodDark, pt(8.5f, 21.5f), Size(31f * u, 16.5f * u), CornerRadius(3.2f * u, 3.2f * u))
                    drawRoundRect(outline, pt(8.5f, 21.5f), Size(31f * u, 16.5f * u), CornerRadius(3.2f * u, 3.2f * u), style = Stroke(sw(2.0f)))
                    // Twin vertical gold straps
                    drawRect(gold, pt(14.5f, 14.8f), Size(3.6f * u, 23.0f * u))
                    drawRect(gold, pt(29.9f, 14.8f), Size(3.6f * u, 23.0f * u))
                    // Central golden lock clasp
                    drawRoundRect(gold, pt(20.6f, 18.8f), Size(6.8f * u, 8.2f * u), CornerRadius(1.8f * u, 1.8f * u))
                    drawRoundRect(outline, pt(20.6f, 18.8f), Size(6.8f * u, 8.2f * u), CornerRadius(1.8f * u, 1.8f * u), style = Stroke(sw(1.6f)))
                    drawCircle(outline, radius = 1.2f * u, center = pt(24f, 22.8f))
                    // Top sparkle glints
                    drawLine(gold, pt(37.5f, 7.5f), pt(37.5f, 12.5f), strokeWidth = sw(1.8f), cap = StrokeCap.Round)
                    drawLine(gold, pt(35f, 10f), pt(40f, 10f), strokeWidth = sw(1.8f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.ADD_PAGE -> {
                    // Document sheet with folded corner + accented + badge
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
                    // Folded corner dog-ear
                    val fold = poly(::px, ::py, 27f to 7f, 27f to 14f, 34f to 14f)
                    drawPath(fold, metallicSilver)
                    drawPath(fold, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                    // Subtle ruled lines inside page
                    drawLine(outline.copy(alpha = 0.4f), pt(14.5f, 19.5f), pt(26.5f, 19.5f), strokeWidth = sw(1.6f), cap = StrokeCap.Round)
                    drawLine(outline.copy(alpha = 0.4f), pt(14.5f, 25.0f), pt(23.5f, 25.0f), strokeWidth = sw(1.6f), cap = StrokeCap.Round)
                    // Circular accented + badge on lower right
                    drawCircle(themeAccent, radius = 8.4f * u, center = pt(33.5f, 34.0f))
                    drawCircle(barrelLight, radius = 8.4f * u, center = pt(33.5f, 34.0f), style = Stroke(sw(1.4f)))
                    drawLine(slateTheme.accentFg, pt(33.5f, 29.8f), pt(33.5f, 38.2f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                    drawLine(slateTheme.accentFg, pt(29.3f, 34.0f), pt(37.7f, 34.0f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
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
