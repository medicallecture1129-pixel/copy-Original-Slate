package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HighlighterMode
import com.example.ui.theme.LocalSlateTheme
import com.example.model.NotebookCoverStyle
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.model.PenStyle
import com.example.model.ShapeKind
import com.example.model.StampKind
import com.example.model.StrokeDashStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun pageSizeSpec(size: PageSizeOption): Triple<String, String, Float> = when (size) {
    PageSizeOption.A2 -> Triple("A2", "420×594 mm", 420f / 594f)
    PageSizeOption.A3 -> Triple("A3", "297×420 mm", 297f / 420f)
    PageSizeOption.A4 -> Triple("A4", "210×297 mm", 210f / 297f)
    PageSizeOption.A5 -> Triple("A5", "148×210 mm", 148f / 210f)
    PageSizeOption.B5 -> Triple("B5", "176×250 mm", 176f / 250f)
    PageSizeOption.LETTER -> Triple("Letter", "216×279 mm", 216f / 279f)
    PageSizeOption.LEGAL -> Triple("Legal", "216×356 mm", 216f / 356f)
    PageSizeOption.TABLOID -> Triple("Tabloid", "279×432 mm", 279f / 432f)
    PageSizeOption.EXECUTIVE -> Triple("Executive", "184×267 mm", 184f / 267f)
    PageSizeOption.WIDESCREEN_16_9 -> Triple("16:9", "YouTube HD (1920×1080)", 9f / 16f)
    PageSizeOption.STANDARD_4_3 -> Triple("4:3", "Classic Slide", 3f / 4f)
}

fun pageSizeRelativeScale(size: PageSizeOption): Float = when (size) {
    PageSizeOption.A2 -> 1.00f
    PageSizeOption.A3 -> 0.88f
    PageSizeOption.TABLOID -> 0.90f
    PageSizeOption.LEGAL -> 0.84f
    PageSizeOption.A4 -> 0.76f
    PageSizeOption.LETTER -> 0.79f
    PageSizeOption.EXECUTIVE -> 0.72f
    PageSizeOption.B5 -> 0.70f
    PageSizeOption.A5 -> 0.64f
    PageSizeOption.WIDESCREEN_16_9 -> 0.86f
    PageSizeOption.STANDARD_4_3 -> 0.82f
}

private fun coverPaletteFor(style: NotebookCoverStyle): Triple<Color, Color, Color> = when (style) {
    NotebookCoverStyle.CLASSIC_BLUE -> Triple(Color(0xFF1D4ED8), Color(0xFFF59E0B), Color.White)
    NotebookCoverStyle.EMERALD_GRID -> Triple(Color(0xFF065F46), Color(0xFFA7F3D0), Color.White)
    NotebookCoverStyle.AMBER_KRAFT -> Triple(Color(0xFFB45309), Color(0xFFFEF3C7), Color.White)
    NotebookCoverStyle.MIDNIGHT_GOLD -> Triple(Color(0xFF0F172A), Color(0xFFFBBF24), Color(0xFFF8FAFC))
    NotebookCoverStyle.MINIMAL_IVORY -> Triple(Color(0xFFFAF8F5), Color(0xFF1D4ED8), Color(0xFF181C24))
    NotebookCoverStyle.NONE -> Triple(Color(0xFFF1F5F9), Color(0xFFCBD5E1), Color(0xFF475569))
}

@Composable
fun AnimatedPaperStagePreview(
    size: PageSizeOption,
    orientation: PageOrientation,
    template: PageTemplate,
    cover: NotebookCoverStyle,
    title: String,
    pageColorArgb: Int = 0xFFFFFFFF.toInt(),
    customSpec: com.example.model.CustomPageSizeSpec? = null,
    modifier: Modifier = Modifier
) {
    val (specTitle, dimLabel, specBaseRatio) = if (customSpec != null) {
        val (ptW, ptH) = customSpec.toPdfPoints()
        Triple(customSpec.name.ifBlank { "Custom" }, customSpec.subtitleLabel(), (ptW / ptH).coerceIn(0.35f, 2.5f))
    } else {
        pageSizeSpec(size)
    }
    val targetRatio = if (orientation == PageOrientation.LANDSCAPE) 1f / specBaseRatio else specBaseRatio
    val animRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "paperRatio"
    )
    val animScale by animateFloatAsState(
        targetValue = if (customSpec != null) 0.80f else pageSizeRelativeScale(size),
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
        label = "paperScale"
    )

    val (coverBg, coverAccent, coverText) = coverPaletteFor(cover)
    val animCoverBg by animateColorAsState(coverBg, tween(280), label = "coverBg")
    val animCoverAccent by animateColorAsState(coverAccent, tween(280), label = "coverAccent")
    val animPaperBg by animateColorAsState(Color(pageColorArgb), tween(240), label = "paperBg")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (cover != NotebookCoverStyle.NONE) {
                        val coverH = (116f * animScale).dp
                        val coverW = (coverH.value * animRatio).coerceIn(58f, 118f).dp
                        Surface(
                            shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp),
                            color = animCoverBg,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(width = coverW, height = coverH)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .width(8.dp)
                                        .height(coverH)
                                        .background(animCoverAccent)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 13.dp, end = 6.dp, top = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = title.ifBlank { "SLATE" },
                                        color = coverText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height(2.dp)
                                            .background(animCoverAccent, RoundedCornerShape(1.dp))
                                    )
                                }
                            }
                        }
                    }

                    val pageH = (122f * animScale).dp
                    val pageW = (pageH.value * animRatio).coerceIn(60f, 155f).dp
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = animPaperBg,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, Color(0xFFDCE3EE)),
                        modifier = Modifier.size(width = pageW, height = pageH)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                            drawTemplateLines(template)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "$specTitle • $dimLabel • Portrait",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawTemplateLines(template: PageTemplate) {
    val w = size.width
    val h = size.height
    when (template) {
        PageTemplate.BLANK -> Unit
        PageTemplate.RULED -> {
            val step = (h / 8f).coerceAtLeast(6f)
            var y = step
            while (y < h - 4f) {
                drawLine(Color(0xFFBFD4EC), Offset(4f, y), Offset(w - 4f, y), strokeWidth = 1.2f)
                y += step
            }
            drawLine(Color(0xFFEF9A9A), Offset(w * 0.16f, 3f), Offset(w * 0.16f, h - 3f), strokeWidth = 1.2f)
        }
        PageTemplate.FOUR_LINE -> {
            val gap = (h / 18f).coerceAtLeast(2.8f)
            var y = gap * 1.4f
            while (y + gap * 3f < h - 3f) {
                drawLine(Color(0xFFEF4444), Offset(3f, y), Offset(w - 3f, y), strokeWidth = 0.9f)
                drawLine(Color(0xFF60A5FA), Offset(3f, y + gap), Offset(w - 3f, y + gap), strokeWidth = 0.9f)
                drawLine(Color(0xFF60A5FA), Offset(3f, y + gap * 2f), Offset(w - 3f, y + gap * 2f), strokeWidth = 0.9f)
                drawLine(Color(0xFFEF4444), Offset(3f, y + gap * 3f), Offset(w - 3f, y + gap * 3f), strokeWidth = 0.9f)
                y += gap * 5.2f
            }
        }
        PageTemplate.GRID -> {
            val step = (min(w, h) / 6f).coerceAtLeast(7f)
            var x = step
            while (x < w - 2f) {
                drawLine(Color(0xFFD2DEEC), Offset(x, 2f), Offset(x, h - 2f), strokeWidth = 1f)
                x += step
            }
            var y = step
            while (y < h - 2f) {
                drawLine(Color(0xFFD2DEEC), Offset(2f, y), Offset(w - 2f, y), strokeWidth = 1f)
                y += step
            }
        }
        PageTemplate.GRAPH_FINE -> {
            val step = (min(w, h) / 10f).coerceAtLeast(3.5f)
            var col = 0
            var x = step
            while (x < w - 2f) {
                drawLine(if (col % 5 == 0) Color(0xFF93C5FD) else Color(0xFFE2E8F0), Offset(x, 2f), Offset(x, h - 2f), strokeWidth = if (col % 5 == 0) 1.1f else 0.7f)
                x += step; col++
            }
            var row = 0
            var y = step
            while (y < h - 2f) {
                drawLine(if (row % 5 == 0) Color(0xFF93C5FD) else Color(0xFFE2E8F0), Offset(2f, y), Offset(w - 2f, y), strokeWidth = if (row % 5 == 0) 1.1f else 0.7f)
                y += step; row++
            }
        }
        PageTemplate.DOTTED -> {
            val step = (min(w, h) / 5.5f).coerceAtLeast(7f)
            var x = step * 0.7f
            while (x < w - 3f) {
                var y = step * 0.7f
                while (y < h - 3f) {
                    drawCircle(Color(0xFF94A3B8), radius = 1.5f, center = Offset(x, y))
                    y += step
                }
                x += step
            }
        }
        PageTemplate.ISOMETRIC -> {
            val dx = (min(w, h) / 5f).coerceAtLeast(6f)
            val dy = dx * 0.58f
            var row = 0
            var y = dy
            while (y < h - 3f) {
                var x = if (row % 2 == 0) dx * 0.5f else dx
                while (x < w - 3f) {
                    drawCircle(Color(0xFF64748B), radius = 1.3f, center = Offset(x, y))
                    x += dx
                }
                y += dy; row++
            }
        }
        PageTemplate.CORNELL -> {
            val headY = h * 0.18f
            val sumY = h * 0.78f
            val cueX = w * 0.30f
            drawLine(Color(0xFF64748B), Offset(3f, headY), Offset(w - 3f, headY), strokeWidth = 1.4f)
            drawLine(Color(0xFF64748B), Offset(cueX, headY), Offset(cueX, sumY), strokeWidth = 1.4f)
            drawLine(Color(0xFF64748B), Offset(3f, sumY), Offset(w - 3f, sumY), strokeWidth = 1.4f)
            var y = headY + 7f
            while (y < sumY - 4f) {
                drawLine(Color(0xFFCBD5E1), Offset(cueX + 4f, y), Offset(w - 4f, y), strokeWidth = 1f)
                y += 7f
            }
        }
        PageTemplate.MUSIC_STAFF -> {
            var base = h * 0.18f
            while (base + h * 0.12f < h * 0.90f) {
                for (l in 0 until 5) {
                    val y = base + l * (h * 0.025f)
                    drawLine(Color(0xFF64748B), Offset(3f, y), Offset(w - 3f, y), strokeWidth = 0.8f)
                }
                base += h * 0.28f
            }
        }
        PageTemplate.PLANNER_WEEKLY -> {
            val bw = (w - 8f) / 2f
            val bh = (h - 8f) / 4f
            for (r in 0..3) {
                for (c in 0..1) {
                    drawRect(
                        Color(0xFF94A3B8),
                        topLeft = Offset(4f + c * bw + 1.5f, 4f + r * bh + 1.5f),
                        size = Size((bw - 3f).coerceAtLeast(2f), (bh - 3f).coerceAtLeast(2f)),
                        style = Stroke(width = 1f)
                    )
                }
            }
        }
    }
}

@Composable
fun PageSizeMiniCard(
    option: PageSizeOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (name, dim, ratio) = pageSizeSpec(option)
    val rel = pageSizeRelativeScale(option)
    val slateTheme = LocalSlateTheme.current
    // Option card (preview আছে): selected = surface2 + 2dp accent border + accent title, fill নয়
    val borderColor = if (selected) slateTheme.accent else slateTheme.border
    val bgColor = slateTheme.surface2

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(modifier = Modifier.height(34.dp), contentAlignment = Alignment.BottomCenter) {
                val h = (32f * rel).dp
                val w = (h.value * ratio).dp
                Box(
                    modifier = Modifier
                        .size(width = w, height = h)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                        .border(1.2.dp, if (selected) MaterialTheme.colorScheme.primary else Color(0xFF94A3B8), RoundedCornerShape(3.dp))
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) slateTheme.accent else slateTheme.text
            )
            Text(
                text = dim,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OrientationMiniCard(
    orientation: PageOrientation,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPortrait = orientation == PageOrientation.PORTRAIT
    val slateTheme = LocalSlateTheme.current
    // Option card (preview আছে): selected = surface2 + 2dp accent border + accent title, fill নয়
    val borderColor = if (selected) slateTheme.accent else slateTheme.border
    val bgColor = slateTheme.surface2

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = if (isPortrait) 16.dp else 24.dp, height = if (isPortrait) 24.dp else 16.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White)
                    .border(1.4.dp, if (selected) MaterialTheme.colorScheme.primary else Color(0xFF94A3B8), RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isPortrait) "Portrait" else "Landscape",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) slateTheme.accent else slateTheme.text
            )
        }
    }
}

@Composable
fun PageTemplateMiniCard(
    template: PageTemplate,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when (template) {
        PageTemplate.BLANK -> "Blank"
        PageTemplate.RULED -> "Ruled"
        PageTemplate.FOUR_LINE -> "4-Line"
        PageTemplate.GRID -> "Grid"
        PageTemplate.GRAPH_FINE -> "Graph"
        PageTemplate.DOTTED -> "Dotted"
        PageTemplate.ISOMETRIC -> "Isometric"
        PageTemplate.CORNELL -> "Cornell"
        PageTemplate.MUSIC_STAFF -> "Music"
        PageTemplate.PLANNER_WEEKLY -> "Planner"
    }
    val slateTheme = LocalSlateTheme.current
    // Option card (preview আছে): selected = surface2 + 2dp accent border + accent title, fill নয়
    val borderColor = if (selected) slateTheme.accent else slateTheme.border
    val bgColor = slateTheme.surface2

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 46.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                    drawTemplateLines(template)
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) slateTheme.accent else slateTheme.text,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NotebookCoverMiniCard(
    style: NotebookCoverStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, accent, _) = coverPaletteFor(style)
    val label = when (style) {
        NotebookCoverStyle.NONE -> "No Cover"
        NotebookCoverStyle.CLASSIC_BLUE -> "Cobalt"
        NotebookCoverStyle.EMERALD_GRID -> "Emerald"
        NotebookCoverStyle.AMBER_KRAFT -> "Amber"
        NotebookCoverStyle.MIDNIGHT_GOLD -> "Midnight"
        NotebookCoverStyle.MINIMAL_IVORY -> "Ivory"
    }
    val slateTheme = LocalSlateTheme.current
    val borderColor = if (selected) slateTheme.accent else slateTheme.border

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = slateTheme.surface2,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 34.dp, height = 44.dp)
                    .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                    .background(bg)
                    .border(1.dp, Color(0x33000000), RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 6.dp, bottomEnd = 6.dp))
            ) {
                if (style != NotebookCoverStyle.NONE) {
                    Box(modifier = Modifier.width(5.dp).height(44.dp).background(accent))
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(Color(0xFF94A3B8), Offset(4f, 4f), Offset(size.width - 4f, size.height - 4f), strokeWidth = 1.5f)
                    }
                }
            }
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) slateTheme.accent else slateTheme.text, maxLines = 1)
        }
    }
}

@Composable
fun ShapeCanvasPreview(
    kind: ShapeKind,
    strokeColor: Color,
    fillColor: Color?,
    dashStyle: StrokeDashStyle = StrokeDashStyle.SOLID,
    strokeWidthPx: Float = 4f,
    fillOpacity: Float = 0.72f,
    showCenterPoint: Boolean = false,
    showIncircle: Boolean = false,
    showCircumcircle: Boolean = false,
    animatePulse: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scale = if (animatePulse) {
        val transition = rememberInfiniteTransition(label = "shapePulse")
        val p by transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "scale"
        )
        p
    } else 1f

    Canvas(modifier = modifier) {
        val pad = size.minDimension * (0.18f + (1f - scale) * 0.25f).coerceIn(0.10f, 0.28f)
        val l = pad
        val t = pad
        val r = size.width - pad
        val b = size.height - pad
        val sw = (r - l).coerceAtLeast(4f)
        val sh = (b - t).coerceAtLeast(4f)

        val dash = when (dashStyle) {
            StrokeDashStyle.SOLID -> null
            StrokeDashStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(12f, 7f))
            StrokeDashStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(3.5f, 6.5f))
        }
        val stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash)
        val fill = fillColor?.copy(alpha = (fillColor.alpha * fillOpacity).coerceIn(0f, 1f))

        when (kind) {
            ShapeKind.LINE -> drawLine(strokeColor, Offset(l, b), Offset(r, t), strokeWidth = strokeWidthPx, cap = StrokeCap.Round, pathEffect = dash)
            ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW -> {
                val p1 = Offset(l, b)
                val p2 = Offset(r, t)
                drawLine(strokeColor, p1, p2, strokeWidth = strokeWidthPx, cap = StrokeCap.Round, pathEffect = dash)
                drawPreviewArrowHead(strokeColor, p1, p2, strokeWidthPx)
                if (kind == ShapeKind.DOUBLE_ARROW) drawPreviewArrowHead(strokeColor, p2, p1, strokeWidthPx)
            }
            ShapeKind.RECTANGLE -> {
                val rt = t + sh * 0.14f
                val rh = sh * 0.72f
                if (fill != null) drawRect(fill, Offset(l, rt), Size(sw, rh))
                drawRect(strokeColor, Offset(l, rt), Size(sw, rh), style = stroke)
            }
            ShapeKind.ROUNDED_RECT -> {
                val rt = t + sh * 0.14f
                val rh = sh * 0.72f
                val cr = CornerRadius(min(sw, rh) * 0.22f)
                if (fill != null) drawRoundRect(fill, Offset(l, rt), Size(sw, rh), cr)
                drawRoundRect(strokeColor, Offset(l, rt), Size(sw, rh), cr, style = stroke)
            }
            ShapeKind.SQUARE -> {
                val side = min(sw, sh)
                val cl = (size.width - side) / 2f
                val ct = (size.height - side) / 2f
                if (fill != null) drawRect(fill, Offset(cl, ct), Size(side, side))
                drawRect(strokeColor, Offset(cl, ct), Size(side, side), style = stroke)
            }
            ShapeKind.ROUNDED_SQUARE -> {
                val side = min(sw, sh)
                val cl = (size.width - side) / 2f
                val ct = (size.height - side) / 2f
                val cr = CornerRadius(side * 0.20f)
                if (fill != null) drawRoundRect(fill, Offset(cl, ct), Size(side, side), cr)
                drawRoundRect(strokeColor, Offset(cl, ct), Size(side, side), cr, style = stroke)
            }
            ShapeKind.CIRCLE -> {
                val side = min(sw, sh)
                val cl = (size.width - side) / 2f
                val ct = (size.height - side) / 2f
                if (fill != null) drawOval(fill, Offset(cl, ct), Size(side, side))
                drawOval(strokeColor, Offset(cl, ct), Size(side, side), style = stroke)
            }
            ShapeKind.OVAL -> {
                val ot = t + sh * 0.16f
                val oh = sh * 0.68f
                if (fill != null) drawOval(fill, Offset(l, ot), Size(sw, oh))
                drawOval(strokeColor, Offset(l, ot), Size(sw, oh), style = stroke)
            }
            ShapeKind.TRIANGLE -> {
                val p = Path().apply { moveTo((l + r) / 2f, t); lineTo(r, b); lineTo(l, b); close() }
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.DIAMOND -> {
                val cx = (l + r) / 2f; val cy = (t + b) / 2f
                val p = Path().apply { moveTo(cx, t); lineTo(r, cy); lineTo(cx, b); lineTo(l, cy); close() }
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.PENTAGON, ShapeKind.HEXAGON, ShapeKind.OCTAGON -> {
                val sides = when (kind) {
                    ShapeKind.PENTAGON -> 5
                    ShapeKind.HEXAGON -> 6
                    else -> 8
                }
                val rotOff = if (kind == ShapeKind.OCTAGON) PI / 8.0 else -PI / 2.0
                val cx = (l + r) / 2f; val cy = (t + b) / 2f
                val rx = sw / 2f; val ry = sh / 2f
                val p = Path()
                for (i in 0 until sides) {
                    val a = rotOff + i * 2.0 * PI / sides
                    val px = cx + (rx * cos(a)).toFloat()
                    val py = cy + (ry * sin(a)).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.RIGHT_TRIANGLE -> {
                val p = Path().apply { moveTo(l, t); lineTo(r, b); lineTo(l, b); close() }
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.RHOMBUS -> {
                val side = min(sw, sh)
                val cl = (size.width - side) / 2f
                val cr = cl + side
                val ct = (size.height - side) / 2f
                val cb = ct + side
                val shift = side * 0.24f
                val p = Path().apply { moveTo(cl + shift, ct); lineTo(cr, ct); lineTo(cr - shift, cb); lineTo(cl, cb); close() }
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.PARALLELOGRAM -> {
                val pt = t + sh * 0.16f
                val pb = b - sh * 0.16f
                val shift = sw * 0.22f
                val p = Path().apply { moveTo(l + shift, pt); lineTo(r, pt); lineTo(r - shift, pb); lineTo(l, pb); close() }
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.TRAPEZOID -> {
                val inset = sw * 0.18f
                val p = Path().apply { moveTo(l + inset, t); lineTo(r - inset, t); lineTo(r, b); lineTo(l, b); close() }
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.CALLOUT -> {
                val bodyB = t + sh * 0.76f
                val p = Path().apply {
                    moveTo(l, t); lineTo(r, t); lineTo(r, bodyB)
                    lineTo(l + sw * 0.45f, bodyB); lineTo(l + sw * 0.22f, b); lineTo(l + sw * 0.26f, bodyB)
                    lineTo(l, bodyB); close()
                }
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.STAR -> {
                val cx = (l + r) / 2f; val cy = (t + b) / 2f
                val rx = sw / 2f; val ry = sh / 2f
                val p = Path()
                for (i in 0 until 10) {
                    val rf = if (i % 2 == 0) 1f else 0.42f
                    val a = -PI / 2.0 + i * PI / 5.0
                    val px = cx + (rx * rf * cos(a)).toFloat()
                    val py = cy + (ry * rf * sin(a)).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.HEART -> {
                val cx = (l + r) / 2f
                val p = Path().apply {
                    moveTo(cx, b - sh * 0.08f)
                    cubicTo(l - sw * 0.05f, t + sh * 0.58f, l + sw * 0.05f, t - sh * 0.04f, cx, t + sh * 0.30f)
                    cubicTo(r - sw * 0.05f, t - sh * 0.04f, r + sw * 0.05f, t + sh * 0.58f, cx, b - sh * 0.08f)
                    close()
                }
                if (fill != null) drawPath(p, fill)
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.CURVED_LINE -> {
                val p = Path().apply {
                    moveTo(l, b - sh * 0.15f)
                    cubicTo(l + sw * 0.3f, t, l + sw * 0.7f, b, r, t + sh * 0.15f)
                }
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.BRACKET -> {
                val p = Path().apply {
                    moveTo(r - sw * 0.15f, t); lineTo(l + sw * 0.25f, t); lineTo(l + sw * 0.25f, b); lineTo(r - sw * 0.15f, b)
                }
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.CHECKMARK -> {
                val p = Path().apply {
                    moveTo(l + sw * 0.12f, t + sh * 0.55f)
                    lineTo(l + sw * 0.42f, t + sh * 0.85f)
                    lineTo(l + sw * 0.88f, t + sh * 0.15f)
                }
                drawPath(p, strokeColor, style = stroke)
            }
            ShapeKind.CROSS -> {
                drawLine(strokeColor, Offset(l, t), Offset(r, b), strokeWidth = strokeWidthPx, cap = StrokeCap.Round, pathEffect = dash)
                drawLine(strokeColor, Offset(l, b), Offset(r, t), strokeWidth = strokeWidthPx, cap = StrokeCap.Round, pathEffect = dash)
            }
        }

        if (showCenterPoint || showIncircle || showCircumcircle) {
            val geom = com.example.pdf.PdfDocumentEngine.computeShapeGeometryCircles(kind, l, t, r, b, yUpPdf = false)
            val geoStroke = Stroke(
                width = (strokeWidthPx * 0.55f).coerceAtLeast(1.5f),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
            )
            val overlayColor = Color(0xFF0EA5E9)
            if (showIncircle && geom.inRadius > 1f) {
                drawCircle(overlayColor, radius = geom.inRadius, center = Offset(geom.inCenterX, geom.inCenterY), style = geoStroke)
            }
            if (showCircumcircle && geom.circumRadius > 1f) {
                drawCircle(Color(0xFF8B5CF6), radius = geom.circumRadius, center = Offset(geom.circumCenterX, geom.circumCenterY), style = geoStroke)
            }
            if (showCenterPoint) {
                drawCircle(Color(0xFFEF4444), radius = (strokeWidthPx * 0.8f).coerceAtLeast(3.5f), center = Offset(geom.cx, geom.cy))
            }
        }
    }
}

private fun DrawScope.drawPreviewArrowHead(color: Color, start: Offset, end: Offset, strokeWidth: Float) {
    val len = 10f + strokeWidth * 1.1f
    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
    val a1 = angle - Math.toRadians(28.0)
    val a2 = angle + Math.toRadians(28.0)
    drawLine(color, end, Offset((end.x - len * cos(a1)).toFloat(), (end.y - len * sin(a1)).toFloat()), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(color, end, Offset((end.x - len * cos(a2)).toFloat(), (end.y - len * sin(a2)).toFloat()), strokeWidth = strokeWidth, cap = StrokeCap.Round)
}

@Composable
fun PenStyleCanvasPreview(
    penStyle: PenStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val yMid = h / 2f
        val pts = (0..22).map { i ->
            val t = i / 22f
            val x = 8f + t * (w - 16f)
            val y = yMid + sin(t * PI * 2.0).toFloat() * (h * 0.24f)
            Offset(x, y)
        }
        when (penStyle) {
            PenStyle.BALLPOINT -> {
                val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(p, color.copy(alpha = 0.94f), style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            PenStyle.HARD_TIPPED -> {
                val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(p, color, style = Stroke(width = 4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            PenStyle.FOUNTAIN -> {
                for (i in 0 until pts.size - 1) {
                    val t = i.toFloat() / pts.size
                    val dy = pts[i + 1].y - pts[i].y
                    val dx = pts[i + 1].x - pts[i].x
                    val dxy = kotlin.math.hypot(dx, dy).coerceAtLeast(1e-3f)
                    val endTaper = (min(t, 1f - t) / 0.14f).coerceIn(0.45f, 1f)
                    val sw = (2.8f * (0.85f + (dy / dxy) * 0.55f) * endTaper).coerceIn(1.1f, 5.4f)
                    drawLine(color, pts[i], pts[i + 1], strokeWidth = sw, cap = StrokeCap.Round)
                }
            }
            PenStyle.CALLIGRAPHY -> {
                val nibRad = Math.toRadians(-42.0)
                val nx = cos(nibRad).toFloat()
                val ny = sin(nibRad).toFloat()
                val halfBase = 6.2f
                for (i in 0 until pts.size - 1) {
                    val a = pts[i]; val b = pts[i + 1]
                    val ribbon = Path().apply {
                        moveTo(a.x - nx * halfBase, a.y - ny * halfBase)
                        lineTo(b.x - nx * halfBase, b.y - ny * halfBase)
                        lineTo(b.x + nx * halfBase, b.y + ny * halfBase)
                        lineTo(a.x + nx * halfBase, a.y + ny * halfBase)
                        close()
                    }
                    drawPath(ribbon, color)
                }
            }
            PenStyle.PENCIL -> {
                val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(p, color.copy(alpha = 0.28f), style = Stroke(width = 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                for (i in 0 until pts.size - 1) {
                    val a = pts[i]; val b = pts[i + 1]
                    for (g in 0..5) {
                        val f = g / 6f
                        val h1 = ((i * 73856093 xor g * 19349663) ushr 12) and 0xFF
                        val h2 = ((i * 83492791 xor g * 297121507) ushr 12) and 0xFF
                        val gx = a.x + (b.x - a.x) * f + ((h1 / 255f) - 0.5f) * 4.4f
                        val gy = a.y + (b.y - a.y) * f + ((h2 / 255f) - 0.5f) * 4.4f
                        drawCircle(color.copy(alpha = 0.35f + 0.50f * (h1 / 255f)), radius = 1.05f, center = Offset(gx, gy))
                    }
                }
            }
            PenStyle.MARKER -> {
                val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(p, color.copy(alpha = 0.62f), style = Stroke(width = 11.5f, cap = StrokeCap.Square, join = StrokeJoin.Bevel))
            }
            PenStyle.BRUSH -> {
                for (i in 0 until pts.size - 1) {
                    val t = i.toFloat() / pts.size
                    val sw = 1.1f + sin(t * PI).toFloat() * 11.2f
                    drawLine(color.copy(alpha = 0.92f), pts[i], pts[i + 1], strokeWidth = sw, cap = StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun HighlighterModeCanvasPreview(
    mode: HighlighterMode,
    color: Color,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f
        val left = 10f
        val right = w - 10f
        // Fake text skeleton lines
        drawLine(lineColor, Offset(left, cy - 5f), Offset(right - 14f, cy - 5f), strokeWidth = 5f, cap = StrokeCap.Round)
        drawLine(lineColor, Offset(left, cy + 5f), Offset(right, cy + 5f), strokeWidth = 5f, cap = StrokeCap.Round)
        when (mode) {
            HighlighterMode.FREEHAND -> {
                val p = Path().apply {
                    moveTo(left, cy + 2f)
                    cubicTo(w * 0.35f, cy - 10f, w * 0.65f, cy + 10f, right, cy)
                }
                drawPath(p, color.copy(alpha = 0.55f), style = Stroke(width = 14f, cap = StrokeCap.Round))
            }
            HighlighterMode.STRAIGHT, HighlighterMode.TEXT_HIGHLIGHT -> {
                drawLine(color.copy(alpha = 0.55f), Offset(left, cy), Offset(right, cy), strokeWidth = 16f, cap = StrokeCap.Round)
            }
            HighlighterMode.UNDERLINE -> {
                drawLine(color, Offset(left, cy + 11f), Offset(right, cy + 11f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            }
            HighlighterMode.STRIKEOUT -> {
                drawLine(color, Offset(left, cy), Offset(right, cy), strokeWidth = 3.5f, cap = StrokeCap.Round)
            }
            HighlighterMode.SQUIGGLY -> {
                val p = Path().apply {
                    moveTo(left, cy + 11f)
                    var x = left
                    var up = true
                    while (x < right) {
                        x += 8f
                        lineTo(x.coerceAtMost(right), cy + 11f + if (up) -3.5f else 3.5f)
                        up = !up
                    }
                }
                drawPath(p, color, style = Stroke(width = 2.8f, cap = StrokeCap.Round))
            }
            HighlighterMode.WAVE_UNDERLINE -> {
                val p = Path().apply {
                    moveTo(left, cy + 11f)
                    val span = (right - left).coerceAtLeast(1f)
                    val steps = 24
                    for (i in 1..steps) {
                        val t = i / steps.toFloat()
                        val x = left + span * t
                        val y = cy + 11f + sin(t * PI * 4.0).toFloat() * 3.5f
                        lineTo(x, y)
                    }
                }
                drawPath(p, color, style = Stroke(width = 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
fun CropMarginPreviewBox(
    marginPercent: Float,
    modifier: Modifier = Modifier
) {
    val animMargin by animateFloatAsState(marginPercent, spring(stiffness = Spring.StiffnessMediumLow), label = "crop")
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(width = 64.dp, height = 76.dp)) {
            drawRoundRect(Color.White, cornerRadius = CornerRadius(6f))
            drawRoundRect(outline, cornerRadius = CornerRadius(6f), style = Stroke(width = 2f))
            val padX = size.width * animMargin.coerceIn(0f, 0.35f)
            val padY = size.height * animMargin.coerceIn(0f, 0.35f)
            drawRect(
                color = primary.copy(alpha = 0.14f),
                topLeft = Offset(padX, padY),
                size = Size(size.width - padX * 2f, size.height - padY * 2f)
            )
            drawRect(
                color = primary,
                topLeft = Offset(padX, padY),
                size = Size(size.width - padX * 2f, size.height - padY * 2f),
                style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
            )
        }
    }
}

@Composable
fun PaperTintMiniCard(
    tintArgb: Int?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val paperColor = tintArgb?.let { Color(it) } ?: Color.White
    val slateTheme = LocalSlateTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = slateTheme.surface2,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) slateTheme.accent else slateTheme.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(paperColor)
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                }
            }
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) slateTheme.accent else slateTheme.text, maxLines = 1)
        }
    }
}

@Composable
fun StampBadgePreview(
    stamp: StampKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (stampColor, label) = when (stamp) {
        StampKind.APPROVED -> Color(0xFF059669) to "APPROVED"
        StampKind.DRAFT -> Color(0xFFD97706) to "DRAFT"
        StampKind.CONFIDENTIAL -> Color(0xFFDC2626) to "CONFIDENTIAL"
        StampKind.IMPORTANT -> Color(0xFF7C3AED) to "IMPORTANT"
        StampKind.DATE -> Color(0xFF2563EB) to "DATE"
    }
    val designSpec = com.example.ui.theme.LocalDesignTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(designSpec.smallRadiusDp),
        color = stampColor.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, stampColor.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = stampColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp
            )
        }
    }
}
