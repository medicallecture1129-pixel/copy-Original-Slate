package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.data.preferences.SlateIconSlot
import kotlin.math.abs

/**
 * Ensures multi-color UI & toolbar icons remain crisp, legible, and free from hue-clash
 * on any theme background (light, dark, warm ochre, cool sky, rose, indigo, or monochrome).
 */
object SlateIconContrastAdapter {
    fun adaptStroke(
        rawColor: Color,
        surfaceBg: Color,
        isDark: Boolean,
        minContrast: Float = 3.1f
    ): Color {
        if (rawColor == Color.Transparent) return rawColor
        val opaqueBg = opaqueSurfaceArgb(surfaceBg, isDark)
        val rawArgb = rawColor.copy(alpha = 1f).toArgb()
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rawArgb, hsl)
        val bgHsl = FloatArray(3)
        ColorUtils.colorToHSL(opaqueBg, bgHsl)

        val rawLum = ColorUtils.calculateLuminance(rawArgb)
        val bgLum = ColorUtils.calculateLuminance(opaqueBg)
        val hueDist = circularHueDistance(hsl[0], bgHsl[0])
        val sameHueClash = hsl[1] > 0.15f && bgHsl[1] > 0.12f && hueDist < 28f && abs(rawLum - bgLum) < 0.28

        val targetContrast = if (sameHueClash) (minContrast + 1.0f) else minContrast
        var adjustedArgb = rawArgb

        // First push into healthy lightness band for light vs dark surfaces without washing out chroma
        if (!isDark) {
            if (hsl[2] > 0.48f) {
                hsl[2] = hsl[2].coerceAtMost(0.42f)
                hsl[1] = (hsl[1] * 1.08f).coerceIn(0f, 0.92f)
                adjustedArgb = ColorUtils.HSLToColor(hsl)
            }
        } else {
            if (hsl[2] < 0.50f) {
                hsl[2] = hsl[2].coerceAtLeast(0.56f)
                adjustedArgb = ColorUtils.HSLToColor(hsl)
            }
        }

        // Iteratively refine lightness while preserving the original hue
        var step = 0
        while (ColorUtils.calculateContrast(adjustedArgb, opaqueBg) < targetContrast && step < 12) {
            ColorUtils.colorToHSL(adjustedArgb, hsl)
            hsl[2] = if (isDark) (hsl[2] + 0.045f).coerceAtMost(0.95f) else (hsl[2] - 0.045f).coerceAtLeast(0.10f)
            if (sameHueClash) {
                hsl[1] = (hsl[1] * 1.05f).coerceIn(0f, 0.95f)
            }
            adjustedArgb = ColorUtils.HSLToColor(hsl)
            step++
        }

        return Color(adjustedArgb).copy(alpha = rawColor.alpha)
    }

    fun adaptFill(
        rawColor: Color,
        surfaceBg: Color,
        isDark: Boolean,
        fillAlpha: Float = 1f
    ): Color {
        if (rawColor == Color.Transparent) return rawColor
        val opaqueBg = opaqueSurfaceArgb(surfaceBg, isDark)
        val rawArgb = rawColor.copy(alpha = 1f).toArgb()
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rawArgb, hsl)

        if (fillAlpha < 0.65f) {
            // Soft translucent interior fills: gently deepen in light mode so pastels stay crisp on white
            hsl[2] = if (isDark) hsl[2].coerceIn(0.42f, 0.78f) else hsl[2].coerceIn(0.32f, 0.62f)
            return Color(ColorUtils.HSLToColor(hsl)).copy(alpha = fillAlpha)
        }

        val adapted = adaptStroke(rawColor.copy(alpha = 1f), surfaceBg, isDark, minContrast = 2.6f)
        val bgLum = ColorUtils.calculateLuminance(opaqueBg)
        val adLum = ColorUtils.calculateLuminance(adapted.toArgb())
        return if (abs(adLum - bgLum) < 0.14) {
            adaptStroke(rawColor.copy(alpha = 1f), surfaceBg, isDark, minContrast = 3.2f).copy(alpha = fillAlpha)
        } else {
            adapted.copy(alpha = fillAlpha)
        }
    }

    private fun opaqueSurfaceArgb(surfaceBg: Color, isDark: Boolean): Int {
        val fallback = if (isDark) 0xFF141820.toInt() else 0xFFFFFFFF.toInt()
        if (surfaceBg.alpha >= 0.98f) return surfaceBg.toArgb()
        return ColorUtils.blendARGB(fallback, surfaceBg.copy(alpha = 1f).toArgb(), surfaceBg.alpha.coerceIn(0f, 1f))
    }

    private fun circularHueDistance(h1: Float, h2: Float): Float {
        val d = abs(h1 - h2) % 360f
        return if (d > 180f) 360f - d else d
    }
}

sealed class MultiColorLayer {
    abstract val fillColor: Color?
    abstract val fillAlpha: Float
    abstract val strokeColor: Color?
    abstract val strokeWidth: Float
    abstract val dashOn: Float
    abstract val dashOff: Float

    class VectorPath(
        override val fillColor: Color? = null,
        override val fillAlpha: Float = 1f,
        override val strokeColor: Color? = null,
        override val strokeWidth: Float = 1.8f,
        override val dashOn: Float = 0f,
        override val dashOff: Float = 0f,
        builder: Path.() -> Unit
    ) : MultiColorLayer() {
        val path: Path = Path().apply(builder)
    }

    class Circle(
        val cx: Float,
        val cy: Float,
        val r: Float,
        override val fillColor: Color? = null,
        override val fillAlpha: Float = 1f,
        override val strokeColor: Color? = null,
        override val strokeWidth: Float = 1.8f,
        override val dashOn: Float = 0f,
        override val dashOff: Float = 0f
    ) : MultiColorLayer()

    class RoundRect(
        val x: Float,
        val y: Float,
        val w: Float,
        val h: Float,
        val rx: Float = 0f,
        override val fillColor: Color? = null,
        override val fillAlpha: Float = 1f,
        override val strokeColor: Color? = null,
        override val strokeWidth: Float = 1.8f,
        override val dashOn: Float = 0f,
        override val dashOff: Float = 0f
    ) : MultiColorLayer()

    class Line(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        override val strokeColor: Color,
        override val strokeWidth: Float = 1.8f,
        override val dashOn: Float = 0f,
        override val dashOff: Float = 0f
    ) : MultiColorLayer() {
        override val fillColor: Color? = null
        override val fillAlpha: Float = 0f
    }
}

fun DrawScope.drawMultiColorLayers(
    layers: List<MultiColorLayer>,
    surfaceBg: Color,
    isDark: Boolean,
    monochromeTint: Color? = null,
    viewportSize: Float = 24f
) {
    val scale = minOf(size.width, size.height) / viewportSize
    val dx = (size.width - viewportSize * scale) * 0.5f
    val dy = (size.height - viewportSize * scale) * 0.5f

    withTransform({
        translate(dx, dy)
        scale(scale, scale, Offset.Zero)
    }) {
        layers.forEach { layer ->
            val dashEffect = if (layer.dashOn > 0f && layer.dashOff > 0f) {
                PathEffect.dashPathEffect(floatArrayOf(layer.dashOn, layer.dashOff), 0f)
            } else null

            val resolvedFill = layer.fillColor?.let { raw ->
                if (monochromeTint != null) {
                    monochromeTint.copy(alpha = layer.fillAlpha * 0.35f)
                } else {
                    SlateIconContrastAdapter.adaptFill(raw, surfaceBg, isDark, layer.fillAlpha)
                }
            }
            val resolvedStroke = layer.strokeColor?.let { raw ->
                if (monochromeTint != null) {
                    monochromeTint.copy(alpha = raw.alpha)
                } else {
                    SlateIconContrastAdapter.adaptStroke(raw, surfaceBg, isDark)
                }
            }

            when (layer) {
                is MultiColorLayer.VectorPath -> {
                    if (resolvedFill != null) {
                        drawPath(layer.path, color = resolvedFill, style = Fill)
                    }
                    if (resolvedStroke != null) {
                        drawPath(
                            layer.path,
                            color = resolvedStroke,
                            style = Stroke(
                                width = layer.strokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = dashEffect
                            )
                        )
                    }
                }
                is MultiColorLayer.Circle -> {
                    val center = Offset(layer.cx, layer.cy)
                    if (resolvedFill != null) {
                        drawCircle(color = resolvedFill, radius = layer.r, center = center, style = Fill)
                    }
                    if (resolvedStroke != null) {
                        drawCircle(
                            color = resolvedStroke,
                            radius = layer.r,
                            center = center,
                            style = Stroke(width = layer.strokeWidth, pathEffect = dashEffect)
                        )
                    }
                }
                is MultiColorLayer.RoundRect -> {
                    val tl = Offset(layer.x, layer.y)
                    val sz = Size(layer.w, layer.h)
                    val cr = CornerRadius(layer.rx, layer.rx)
                    if (resolvedFill != null) {
                        drawRoundRect(color = resolvedFill, topLeft = tl, size = sz, cornerRadius = cr, style = Fill)
                    }
                    if (resolvedStroke != null) {
                        drawRoundRect(
                            color = resolvedStroke,
                            topLeft = tl,
                            size = sz,
                            cornerRadius = cr,
                            style = Stroke(width = layer.strokeWidth, pathEffect = dashEffect)
                        )
                    }
                }
                is MultiColorLayer.Line -> {
                    if (resolvedStroke != null) {
                        drawLine(
                            color = resolvedStroke,
                            start = Offset(layer.x1, layer.y1),
                            end = Offset(layer.x2, layer.y2),
                            strokeWidth = layer.strokeWidth,
                            cap = StrokeCap.Round,
                            pathEffect = dashEffect
                        )
                    }
                }
            }
        }
    }
}

data class IconSampleDesign(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val vector: ImageVector,
    val layers: List<MultiColorLayer> = emptyList()
) {
    fun localizedName(isBn: Boolean): String = if (isBn) nameBn else nameEn
}

object IconSampleCatalog {

    private fun strokeVec(name: String, width: Float = 1.9f, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply { block() }.build()
    }

    private fun ImageVector.Builder.sPath(width: Float = 1.9f, block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero
        ) { block() }
    }

    private fun ImageVector.Builder.fPath(alpha: Float = 1f, block: PathBuilder.() -> Unit) {
        path(
            fill = SolidColor(Color.Black),
            fillAlpha = alpha,
            pathFillType = PathFillType.NonZero
        ) { block() }
    }

    private fun PathBuilder.circleSub(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + r, cy)
        close()
    }

    private fun PathBuilder.roundRectSub(l: Float, t: Float, r: Float, b: Float, rad: Float) {
        moveTo(l + rad, t)
        lineTo(r - rad, t)
        quadTo(r, t, r, t + rad)
        lineTo(r, b - rad)
        quadTo(r, b, r - rad, b)
        lineTo(l + rad, b)
        quadTo(l, b, l, b - rad)
        lineTo(l, t + rad)
        quadTo(l, t, l + rad, t)
        close()
    }

    private val Sky = Color(0xFF38BDF8)
    private val SkyDark = Color(0xFF0EA5E9)
    private val Blue = Color(0xFF3B82F6)
    private val BlueMid = Color(0xFF60A5FA)
    private val Emerald = Color(0xFF10B981)
    private val Mint = Color(0xFF34D399)
    private val Teal = Color(0xFF14B8A6)
    private val TealBright = Color(0xFF2DD4BF)
    private val Amber = Color(0xFFF59E0B)
    private val Gold = Color(0xFFFBBF24)
    private val Yellow = Color(0xFFFDE047)
    private val Rose = Color(0xFFF43F5E)
    private val RoseSoft = Color(0xFFFB7185)
    private val Pink = Color(0xFFF472B6)
    private val Violet = Color(0xFF8B5CF6)
    private val Lavender = Color(0xFFA78BFA)
    private val Purple = Color(0xFFC084FC)
    private val Indigo = Color(0xFF818CF8)
    private val Coral = Color(0xFFEF4444)
    private val RedSoft = Color(0xFFF87171)
    private val Slate = Color(0xFF94A3B8)

    // ---- HOME SAMPLES ----
    private val homeSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "home_classic",
                nameEn = "Emerald Cottage",
                nameBn = "এমারেল্ড হোম",
                vector = AppIcons.NavHomeOutline,
                layers = listOf(
                    MultiColorLayer.VectorPath(
                        fillColor = Emerald, fillAlpha = 0.28f, strokeColor = Mint, strokeWidth = 1.8f
                    ) {
                        moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f); lineTo(21f, 20f)
                        lineTo(3f, 20f); close()
                    },
                    MultiColorLayer.RoundRect(
                        x = 9.5f, y = 13.5f, w = 5f, h = 6.5f, rx = 1f,
                        fillColor = Gold, fillAlpha = 0.55f, strokeColor = Amber, strokeWidth = 1.4f
                    )
                )
            ),
            IconSampleDesign(
                id = "home_arch",
                nameEn = "Sky Modern Roof",
                nameBn = "স্কাই মডার্ন",
                vector = strokeVec("home_arch") {
                    sPath(2f) {
                        moveTo(3.5f, 10.5f); lineTo(12f, 3.5f); lineTo(20.5f, 10.5f)
                        moveTo(5.5f, 9f); verticalLineTo(19f); quadTo(5.5f, 20.5f, 7f, 20.5f)
                        horizontalLineTo(17f); quadTo(18.5f, 20.5f, 18.5f, 19f); verticalLineTo(9f)
                        moveTo(9.5f, 20.5f); verticalLineTo(15f)
                        arcTo(2.5f, 2.5f, 0f, false, true, 14.5f, 15f); verticalLineTo(20.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(
                        fillColor = Sky, fillAlpha = 0.26f, strokeColor = SkyDark, strokeWidth = 1.8f
                    ) {
                        moveTo(4f, 10f); lineTo(12f, 3f); lineTo(20f, 10f); lineTo(20f, 20f)
                        lineTo(4f, 20f); close()
                    },
                    MultiColorLayer.VectorPath(strokeColor = Blue, strokeWidth = 1.8f) {
                        moveTo(9.5f, 20f); lineTo(9.5f, 15f); lineTo(14.5f, 15f); lineTo(14.5f, 20f)
                    }
                )
            ),
            IconSampleDesign(
                id = "home_villa",
                nameEn = "Amber Warm Arch",
                nameBn = "অ্যাম্বার আর্চ",
                vector = strokeVec("home_villa") {
                    fPath {
                        moveTo(12f, 3f); lineTo(3f, 10.5f); horizontalLineTo(5.5f); verticalLineTo(20f)
                        horizontalLineTo(10f); verticalLineTo(14.5f); horizontalLineTo(14f); verticalLineTo(20f)
                        horizontalLineTo(18.5f); verticalLineTo(10.5f); horizontalLineTo(21f); close()
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(
                        fillColor = Amber, fillAlpha = 0.28f, strokeColor = Gold, strokeWidth = 1.8f
                    ) {
                        moveTo(4f, 11f); lineTo(12f, 3f); lineTo(20f, 11f); lineTo(20f, 20f)
                        lineTo(4f, 20f); close()
                    },
                    MultiColorLayer.RoundRect(
                        x = 10f, y = 14f, w = 4f, h = 6f, rx = 1.8f,
                        fillColor = RoseSoft, fillAlpha = 0.45f, strokeColor = Amber, strokeWidth = 1.6f
                    )
                )
            ),
            IconSampleDesign(
                id = "home_desk",
                nameEn = "Violet Study Hub",
                nameBn = "স্টাডি ড্যাশবোর্ড",
                vector = strokeVec("home_desk") {
                    sPath(1.9f) {
                        roundRectSub(3.5f, 3.5f, 10.5f, 10.5f, 2f)
                        roundRectSub(13.5f, 3.5f, 20.5f, 10.5f, 2f)
                        roundRectSub(3.5f, 13.5f, 10.5f, 20.5f, 2f)
                        roundRectSub(13.5f, 13.5f, 20.5f, 20.5f, 2f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(4f, 4f, 7f, 7f, 2f, fillColor = Lavender, fillAlpha = 0.35f, strokeColor = Violet, strokeWidth = 1.7f),
                    MultiColorLayer.RoundRect(13f, 4f, 7f, 7f, 2f, fillColor = Sky, fillAlpha = 0.35f, strokeColor = SkyDark, strokeWidth = 1.7f),
                    MultiColorLayer.RoundRect(4f, 13f, 7f, 7f, 2f, fillColor = Emerald, fillAlpha = 0.35f, strokeColor = Mint, strokeWidth = 1.7f),
                    MultiColorLayer.RoundRect(13f, 13f, 7f, 7f, 2f, fillColor = Pink, fillAlpha = 0.35f, strokeColor = Rose, strokeWidth = 1.7f)
                )
            )
        )
    }

    // ---- RECENT SAMPLES ----
    private val recentSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "recent_clock",
                nameEn = "Sky Clock Dial",
                nameBn = "স্কাই ঘড়ি",
                vector = AppIcons.NavRecentClock,
                layers = listOf(
                    MultiColorLayer.Circle(12f, 12f, 8.5f, fillColor = Sky, fillAlpha = 0.22f, strokeColor = Sky, strokeWidth = 1.8f),
                    MultiColorLayer.VectorPath(strokeColor = Gold, strokeWidth = 2f) {
                        moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15.2f, 14f)
                    }
                )
            ),
            IconSampleDesign(
                id = "recent_rewind",
                nameEn = "Emerald History",
                nameBn = "এমারেল্ড হিস্ট্রি",
                vector = strokeVec("recent_rewind") {
                    sPath(2f) {
                        moveTo(4f, 5f); verticalLineTo(9.5f); horizontalLineTo(8.5f)
                        moveTo(4.6f, 9.2f); arcTo(8.2f, 8.2f, 0f, true, true, 4.5f, 15.5f)
                        moveTo(12f, 7.5f); verticalLineTo(12.2f); lineTo(15.5f, 14.2f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Circle(12.5f, 12f, 7.8f, fillColor = Emerald, fillAlpha = 0.18f, strokeColor = Emerald, strokeWidth = 1.9f),
                    MultiColorLayer.VectorPath(strokeColor = Mint, strokeWidth = 2f) {
                        moveTo(3.5f, 6f); lineTo(4.5f, 10.5f); lineTo(8.8f, 9.5f)
                        moveTo(12f, 8f); lineTo(12f, 12.2f); lineTo(15f, 14f)
                    }
                )
            ),
            IconSampleDesign(
                id = "recent_hourglass",
                nameEn = "Amber Hourglass",
                nameBn = "বালুঘড়ি",
                vector = strokeVec("recent_hourglass") {
                    sPath(1.9f) {
                        moveTo(6f, 3.5f); horizontalLineTo(18f)
                        moveTo(6f, 20.5f); horizontalLineTo(18f)
                        moveTo(7.5f, 3.5f); verticalLineTo(6.5f); lineTo(12f, 12f); lineTo(16.5f, 6.5f); verticalLineTo(3.5f)
                        moveTo(7.5f, 20.5f); verticalLineTo(17.5f); lineTo(12f, 12f); lineTo(16.5f, 17.5f); verticalLineTo(20.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Gold, fillAlpha = 0.35f, strokeColor = Amber, strokeWidth = 1.8f) {
                        moveTo(7.5f, 4f); lineTo(16.5f, 4f); lineTo(12f, 12f); lineTo(16.5f, 20f); lineTo(7.5f, 20f); lineTo(12f, 12f); close()
                    },
                    MultiColorLayer.Line(6f, 3.8f, 18f, 3.8f, strokeColor = RoseSoft, strokeWidth = 2.1f),
                    MultiColorLayer.Line(6f, 20.2f, 18f, 20.2f, strokeColor = RoseSoft, strokeWidth = 2.1f)
                )
            ),
            IconSampleDesign(
                id = "recent_timeline",
                nameEn = "Violet Log Feed",
                nameBn = "সময়রেখা",
                vector = strokeVec("recent_timeline") {
                    sPath(1.9f) {
                        circleSub(6f, 6.5f, 1.8f); moveTo(10f, 6.5f); horizontalLineTo(20f)
                        circleSub(6f, 12f, 1.8f); moveTo(10f, 12f); horizontalLineTo(18f)
                        circleSub(6f, 17.5f, 1.8f); moveTo(10f, 17.5f); horizontalLineTo(20f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Circle(6f, 6.5f, 2f, fillColor = Violet, strokeColor = Lavender, strokeWidth = 1.4f),
                    MultiColorLayer.Line(10.5f, 6.5f, 20f, 6.5f, strokeColor = Sky, strokeWidth = 2f),
                    MultiColorLayer.Circle(6f, 12f, 2f, fillColor = Mint, strokeColor = Emerald, strokeWidth = 1.4f),
                    MultiColorLayer.Line(10.5f, 12f, 18f, 12f, strokeColor = Amber, strokeWidth = 2f),
                    MultiColorLayer.Circle(6f, 17.5f, 2f, fillColor = RoseSoft, strokeColor = Rose, strokeWidth = 1.4f),
                    MultiColorLayer.Line(10.5f, 17.5f, 20f, 17.5f, strokeColor = Lavender, strokeWidth = 2f)
                )
            )
        )
    }

    // ---- FAVORITES SAMPLES ----
    private val favoritesSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "fav_star",
                nameEn = "Warm Gold Star",
                nameBn = "সোনালি তারা",
                vector = AppIcons.NavStarOutline,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Gold, fillAlpha = 0.42f, strokeColor = Amber, strokeWidth = 1.8f) {
                        moveTo(12f, 3f); lineTo(14.8f, 8.8f); lineTo(21.2f, 9.7f); lineTo(16.6f, 14.2f)
                        lineTo(17.7f, 20.6f); lineTo(12f, 17.6f); lineTo(6.3f, 20.6f); lineTo(7.4f, 14.2f)
                        lineTo(2.8f, 9.7f); lineTo(9.2f, 8.8f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "fav_heart",
                nameEn = "Rose Heart",
                nameBn = "রোজ হার্ট",
                vector = strokeVec("fav_heart") {
                    sPath(2f) {
                        moveTo(12f, 20.2f)
                        curveTo(12f, 20.2f, 4f, 14.8f, 4f, 9.2f)
                        curveTo(4f, 6.2f, 6.4f, 4.2f, 9f, 4.2f)
                        curveTo(10.6f, 4.2f, 11.5f, 5.1f, 12f, 6.2f)
                        curveTo(12.5f, 5.1f, 13.4f, 4.2f, 15f, 4.2f)
                        curveTo(17.6f, 4.2f, 20f, 6.2f, 20f, 9.2f)
                        curveTo(20f, 14.8f, 12f, 20.2f, 12f, 20.2f)
                        close()
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = RoseSoft, fillAlpha = 0.44f, strokeColor = Rose, strokeWidth = 1.8f) {
                        moveTo(12f, 20f)
                        cubicTo(12f, 20f, 4.5f, 14.8f, 4.5f, 9.3f)
                        cubicTo(4.5f, 6.3f, 6.8f, 4.5f, 9.2f, 4.5f)
                        cubicTo(10.7f, 4.5f, 11.5f, 5.4f, 12f, 6.4f)
                        cubicTo(12.5f, 5.4f, 13.3f, 4.5f, 14.8f, 4.5f)
                        cubicTo(17.2f, 4.5f, 19.5f, 6.3f, 19.5f, 9.3f)
                        cubicTo(19.5f, 14.8f, 12f, 20f, 12f, 20f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "fav_crown",
                nameEn = "VIP Crown",
                nameBn = "ভিআইপি মুকুট",
                vector = strokeVec("fav_crown") {
                    sPath(1.9f) {
                        moveTo(3.5f, 17.5f); lineTo(5f, 7.5f); lineTo(9.5f, 11.5f); lineTo(12f, 5.5f)
                        lineTo(14.5f, 11.5f); lineTo(19f, 7.5f); lineTo(20.5f, 17.5f); close()
                        moveTo(4.5f, 20f); horizontalLineTo(19.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Gold, fillAlpha = 0.40f, strokeColor = Amber, strokeWidth = 1.8f) {
                        moveTo(3.8f, 17f); lineTo(5.2f, 7.5f); lineTo(9.5f, 11.5f); lineTo(12f, 5.5f)
                        lineTo(14.5f, 11.5f); lineTo(18.8f, 7.5f); lineTo(20.2f, 17f); close()
                    },
                    MultiColorLayer.Line(4.5f, 20f, 19.5f, 20f, strokeColor = RoseSoft, strokeWidth = 2f)
                )
            ),
            IconSampleDesign(
                id = "fav_sparkle",
                nameEn = "Cyan Diamond",
                nameBn = "হীরা জ্যোতি",
                vector = strokeVec("fav_sparkle") {
                    sPath(1.9f) {
                        moveTo(12f, 2.5f); lineTo(14.5f, 9.5f); lineTo(21.5f, 12f); lineTo(14.5f, 14.5f)
                        lineTo(12f, 21.5f); lineTo(9.5f, 14.5f); lineTo(2.5f, 12f); lineTo(9.5f, 9.5f); close()
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Sky, fillAlpha = 0.35f, strokeColor = SkyDark, strokeWidth = 1.8f) {
                        moveTo(12f, 3f); lineTo(14.5f, 9.5f); lineTo(21f, 12f); lineTo(14.5f, 14.5f)
                        lineTo(12f, 21f); lineTo(9.5f, 14.5f); lineTo(3f, 12f); lineTo(9.5f, 9.5f); close()
                    },
                    MultiColorLayer.Circle(12f, 12f, 2f, fillColor = Yellow)
                )
            )
        )
    }

    // ---- SETTINGS SAMPLES ----
    private val settingsSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "settings_sliders",
                nameEn = "Emerald Sliders",
                nameBn = "এমারেল্ড স্লাইডার্স",
                vector = AppIcons.SettingsSliders,
                layers = listOf(
                    MultiColorLayer.Line(4f, 7f, 20f, 7f, strokeColor = Emerald, strokeWidth = 2f),
                    MultiColorLayer.Line(4f, 12f, 20f, 12f, strokeColor = Amber, strokeWidth = 2f),
                    MultiColorLayer.Line(4f, 17f, 20f, 17f, strokeColor = Sky, strokeWidth = 2f),
                    MultiColorLayer.Circle(8f, 7f, 2.2f, fillColor = Mint, strokeColor = Emerald, strokeWidth = 1.3f),
                    MultiColorLayer.Circle(16f, 12f, 2.2f, fillColor = Gold, strokeColor = Amber, strokeWidth = 1.3f),
                    MultiColorLayer.Circle(10f, 17f, 2.2f, fillColor = Sky, strokeColor = Blue, strokeWidth = 1.3f)
                )
            ),
            IconSampleDesign(
                id = "settings_gear",
                nameEn = "Steel Blue Gear",
                nameBn = "স্টিল ব্লু গিয়ার",
                vector = strokeVec("settings_gear") {
                    sPath(1.9f) {
                        circleSub(12f, 12f, 3.2f)
                        circleSub(12f, 12f, 7.2f)
                        moveTo(12f, 2.2f); verticalLineTo(4.8f)
                        moveTo(12f, 19.2f); verticalLineTo(21.8f)
                        moveTo(2.2f, 12f); horizontalLineTo(4.8f)
                        moveTo(19.2f, 12f); horizontalLineTo(21.8f)
                        moveTo(5.1f, 5.1f); lineTo(7f, 7f)
                        moveTo(17f, 17f); lineTo(18.9f, 18.9f)
                        moveTo(18.9f, 5.1f); lineTo(17f, 7f)
                        moveTo(7f, 17f); lineTo(5.1f, 18.9f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Circle(12f, 12f, 6.8f, fillColor = Sky, fillAlpha = 0.24f, strokeColor = BlueMid, strokeWidth = 1.8f),
                    MultiColorLayer.Circle(12f, 12f, 3.1f, fillColor = Gold, fillAlpha = 0.45f, strokeColor = Amber, strokeWidth = 1.5f),
                    MultiColorLayer.Line(12f, 2.5f, 12f, 5f, strokeColor = BlueMid, strokeWidth = 2f),
                    MultiColorLayer.Line(12f, 19f, 12f, 21.5f, strokeColor = BlueMid, strokeWidth = 2f),
                    MultiColorLayer.Line(2.5f, 12f, 5f, 12f, strokeColor = BlueMid, strokeWidth = 2f),
                    MultiColorLayer.Line(19f, 12f, 21.5f, 12f, strokeColor = BlueMid, strokeWidth = 2f),
                    MultiColorLayer.Line(5.2f, 5.2f, 7.1f, 7.1f, strokeColor = BlueMid, strokeWidth = 1.9f),
                    MultiColorLayer.Line(16.9f, 16.9f, 18.8f, 18.8f, strokeColor = BlueMid, strokeWidth = 1.9f),
                    MultiColorLayer.Line(18.8f, 5.2f, 16.9f, 7.1f, strokeColor = BlueMid, strokeWidth = 1.9f),
                    MultiColorLayer.Line(7.1f, 16.9f, 5.2f, 18.8f, strokeColor = BlueMid, strokeWidth = 1.9f)
                )
            ),
            IconSampleDesign(
                id = "settings_nut",
                nameEn = "Amber Hex Nut",
                nameBn = "হেক্স নাট",
                vector = strokeVec("settings_nut") {
                    sPath(2f) {
                        moveTo(12f, 3f); lineTo(20f, 7.5f); verticalLineTo(16.5f)
                        lineTo(12f, 21f); lineTo(4f, 16.5f); verticalLineTo(7.5f); close()
                        circleSub(12f, 12f, 3.3f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Amber, fillAlpha = 0.30f, strokeColor = Gold, strokeWidth = 1.9f) {
                        moveTo(12f, 3f); lineTo(20f, 7.5f); lineTo(20f, 16.5f)
                        lineTo(12f, 21f); lineTo(4f, 16.5f); lineTo(4f, 7.5f); close()
                    },
                    MultiColorLayer.Circle(12f, 12f, 3.3f, strokeColor = Sky, strokeWidth = 1.8f)
                )
            ),
            IconSampleDesign(
                id = "settings_switches",
                nameEn = "Violet Toggles",
                nameBn = "টগল সুইচ",
                vector = strokeVec("settings_switches") {
                    sPath(1.9f) {
                        roundRectSub(3f, 5f, 21f, 10.5f, 2.7f)
                        circleSub(16.5f, 7.75f, 1.5f)
                        roundRectSub(3f, 13.5f, 21f, 19f, 2.7f)
                        circleSub(7.5f, 16.25f, 1.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(3f, 5f, 18f, 5.5f, 2.75f, fillColor = Emerald, fillAlpha = 0.28f, strokeColor = Mint, strokeWidth = 1.6f),
                    MultiColorLayer.Circle(16.5f, 7.75f, 1.8f, fillColor = Emerald),
                    MultiColorLayer.RoundRect(3f, 13.5f, 18f, 5.5f, 2.75f, fillColor = Lavender, fillAlpha = 0.28f, strokeColor = Violet, strokeWidth = 1.6f),
                    MultiColorLayer.Circle(7.5f, 16.25f, 1.8f, fillColor = Lavender)
                )
            )
        )
    }

    // ---- FOLDER SAMPLES ----
    private val folderSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "folder_classic",
                nameEn = "Classic Blue Folder",
                nameBn = "ক্লাসিক নীল ফোল্ডার",
                vector = AppIcons.Folder,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Blue, fillAlpha = 0.36f, strokeColor = BlueMid, strokeWidth = 1.8f) {
                        moveTo(3f, 6.5f); quadraticTo(3f, 4f, 5.5f, 4f); lineTo(9f, 4f); lineTo(11f, 6f)
                        lineTo(18.5f, 6f); quadraticTo(21f, 6f, 21f, 8.5f); lineTo(21f, 17.5f)
                        quadraticTo(21f, 20f, 18.5f, 20f); lineTo(5.5f, 20f); quadraticTo(3f, 20f, 3f, 17.5f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "folder_tab_outline",
                nameEn = "Warm Amber Manila",
                nameBn = "অ্যাম্বার ম্যানিলা",
                vector = strokeVec("folder_tab_outline") {
                    sPath(1.9f) {
                        moveTo(3f, 6.5f); quadTo(3f, 5f, 4.5f, 5f); horizontalLineTo(9.2f); lineTo(11.4f, 7.5f)
                        horizontalLineTo(19.5f); quadTo(21f, 7.5f, 21f, 9f); verticalLineTo(17.5f)
                        quadTo(21f, 19f, 19.5f, 19f); horizontalLineTo(4.5f); quadTo(3f, 19f, 3f, 17.5f); close()
                        moveTo(3.5f, 10.5f); horizontalLineTo(20.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Amber, fillAlpha = 0.36f, strokeColor = Gold, strokeWidth = 1.8f) {
                        moveTo(3f, 6.5f); quadraticTo(3f, 4f, 5.5f, 4f); lineTo(9f, 4f); lineTo(11f, 6f)
                        lineTo(18.5f, 6f); quadraticTo(21f, 6f, 21f, 8.5f); lineTo(21f, 17.5f)
                        quadraticTo(21f, 20f, 18.5f, 20f); lineTo(5.5f, 20f); quadraticTo(3f, 20f, 3f, 17.5f); close()
                    },
                    MultiColorLayer.Line(4.5f, 11.5f, 19.5f, 11.5f, strokeColor = Amber, strokeWidth = 1.5f)
                )
            ),
            IconSampleDesign(
                id = "folder_binder",
                nameEn = "Emerald Glass Tab",
                nameBn = "এমারেল্ড গ্লাস ফোল্ডার",
                vector = strokeVec("folder_binder") {
                    sPath(1.9f) {
                        roundRectSub(5f, 3.5f, 19.5f, 20.5f, 2f)
                        moveTo(9f, 3.5f); verticalLineTo(20.5f)
                        moveTo(3.5f, 7.5f); horizontalLineTo(6.5f)
                        moveTo(3.5f, 12f); horizontalLineTo(6.5f)
                        moveTo(3.5f, 16.5f); horizontalLineTo(6.5f)
                        moveTo(12f, 9f); horizontalLineTo(16.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Emerald, fillAlpha = 0.34f, strokeColor = Mint, strokeWidth = 1.8f) {
                        moveTo(3f, 6.5f); quadraticTo(3f, 4f, 5.5f, 4f); lineTo(9f, 4f); lineTo(11f, 6f)
                        lineTo(18.5f, 6f); quadraticTo(21f, 6f, 21f, 8.5f); lineTo(21f, 17.5f)
                        quadraticTo(21f, 20f, 18.5f, 20f); lineTo(5.5f, 20f); quadraticTo(3f, 20f, 3f, 17.5f); close()
                    },
                    MultiColorLayer.Line(6f, 12f, 18f, 12f, strokeColor = Mint, strokeWidth = 1.6f)
                )
            ),
            IconSampleDesign(
                id = "folder_brief",
                nameEn = "Violet Secure Case",
                nameBn = "ভায়োলেট সিকিউর কেস",
                vector = strokeVec("folder_brief") {
                    sPath(1.9f) {
                        roundRectSub(3f, 4.5f, 21f, 8.5f, 1.5f)
                        moveTo(4.5f, 8.5f); verticalLineTo(18.5f); quadTo(4.5f, 20f, 6f, 20f)
                        horizontalLineTo(18f); quadTo(19.5f, 20f, 19.5f, 18.5f); verticalLineTo(8.5f)
                        moveTo(9.5f, 12.5f); horizontalLineTo(14.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Violet, fillAlpha = 0.34f, strokeColor = Lavender, strokeWidth = 1.8f) {
                        moveTo(3f, 6.5f); quadraticTo(3f, 4f, 5.5f, 4f); lineTo(9f, 4f); lineTo(11f, 6f)
                        lineTo(18.5f, 6f); quadraticTo(21f, 6f, 21f, 8.5f); lineTo(21f, 17.5f)
                        quadraticTo(21f, 20f, 18.5f, 20f); lineTo(5.5f, 20f); quadraticTo(3f, 20f, 3f, 17.5f); close()
                    },
                    MultiColorLayer.Circle(12f, 13f, 2f, fillColor = Yellow, strokeColor = Amber, strokeWidth = 1.2f)
                )
            )
        )
    }

    // ---- PDF / FILE SAMPLES ----
    private val pdfSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "pdf_classic",
                nameEn = "Crimson PDF Sheet",
                nameBn = "ক্রিমসন PDF",
                vector = AppIcons.Description,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Coral, fillAlpha = 0.28f, strokeColor = RedSoft, strokeWidth = 1.8f) {
                        moveTo(6f, 3f); lineTo(14f, 3f); lineTo(18f, 7f); lineTo(18f, 21f); lineTo(6f, 21f); close()
                    },
                    MultiColorLayer.VectorPath(strokeColor = RedSoft, strokeWidth = 1.7f) {
                        moveTo(14f, 3f); lineTo(14f, 7f); lineTo(18f, 7f)
                        moveTo(9f, 12f); lineTo(15f, 12f)
                        moveTo(9f, 16f); lineTo(13.5f, 16f)
                    }
                )
            ),
            IconSampleDesign(
                id = "pdf_folded",
                nameEn = "Teal Vector Doc",
                nameBn = "টিল ডকুমেন্ট",
                vector = strokeVec("pdf_folded") {
                    sPath(1.9f) {
                        moveTo(6f, 3f); horizontalLineTo(14f); lineTo(19f, 8f); verticalLineTo(19.5f)
                        quadTo(19f, 21f, 17.5f, 21f); horizontalLineTo(6.5f); quadTo(5f, 21f, 5f, 19.5f); verticalLineTo(4.5f)
                        quadTo(5f, 3f, 6f, 3f)
                        moveTo(14f, 3f); verticalLineTo(8f); horizontalLineTo(19f)
                        moveTo(8.5f, 12.5f); horizontalLineTo(15.5f)
                        moveTo(8.5f, 16f); horizontalLineTo(13.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Teal, fillAlpha = 0.28f, strokeColor = TealBright, strokeWidth = 1.8f) {
                        moveTo(6f, 3f); lineTo(14f, 3f); lineTo(18f, 7f); lineTo(18f, 21f); lineTo(6f, 21f); close()
                    },
                    MultiColorLayer.VectorPath(strokeColor = Sky, strokeWidth = 1.8f) {
                        moveTo(9f, 14f); cubicTo(11f, 11f, 13f, 16f, 15f, 13f)
                    }
                )
            ),
            IconSampleDesign(
                id = "pdf_notebook",
                nameEn = "Cobalt Study Book",
                nameBn = "কোবাল্ট নোটবুক",
                vector = strokeVec("pdf_notebook") {
                    sPath(1.9f) {
                        roundRectSub(5f, 3.5f, 19f, 20.5f, 2f)
                        moveTo(8.5f, 3.5f); verticalLineTo(20.5f)
                        moveTo(11.5f, 8.5f); horizontalLineTo(16f)
                        moveTo(11.5f, 12f); horizontalLineTo(16f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(5f, 3f, 14f, 18f, 2.5f, fillColor = Blue, fillAlpha = 0.28f, strokeColor = BlueMid, strokeWidth = 1.7f),
                    MultiColorLayer.Line(8.5f, 3f, 8.5f, 21f, strokeColor = Sky, strokeWidth = 1.7f),
                    MultiColorLayer.Line(11.5f, 8.5f, 16f, 8.5f, strokeColor = Sky, strokeWidth = 1.7f),
                    MultiColorLayer.Line(11.5f, 12.5f, 15f, 12.5f, strokeColor = Gold, strokeWidth = 1.7f)
                )
            ),
            IconSampleDesign(
                id = "pdf_stack",
                nameEn = "Amber Notebook Page",
                nameBn = "অ্যাম্বার পেজ",
                vector = strokeVec("pdf_stack") {
                    sPath(1.9f) {
                        roundRectSub(4f, 5.5f, 16.5f, 20.5f, 2f)
                        moveTo(8f, 5.5f); verticalLineTo(3.5f); horizontalLineTo(19.5f); verticalLineTo(17.5f); horizontalLineTo(16.5f)
                        moveTo(7f, 10.5f); horizontalLineTo(13.5f)
                        moveTo(7f, 14.5f); horizontalLineTo(12f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(5f, 3f, 14f, 18f, 2f, fillColor = Amber, fillAlpha = 0.26f, strokeColor = Gold, strokeWidth = 1.7f),
                    MultiColorLayer.Line(8f, 8f, 16f, 8f, strokeColor = Gold, strokeWidth = 1.6f),
                    MultiColorLayer.Line(8f, 12f, 16f, 12f, strokeColor = Amber, strokeWidth = 1.6f),
                    MultiColorLayer.Line(8f, 16f, 13f, 16f, strokeColor = RoseSoft, strokeWidth = 1.6f)
                )
            )
        )
    }

    // ---- SYNC SAMPLES ----
    private val syncSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "sync_emerald",
                nameEn = "Emerald Orbit Sync",
                nameBn = "এমারেল্ড সিঙ্ক",
                vector = AppIcons.SyncRefresh,
                layers = listOf(
                    MultiColorLayer.Circle(12f, 12f, 8.5f, fillColor = Emerald, fillAlpha = 0.16f),
                    MultiColorLayer.VectorPath(strokeColor = Emerald, strokeWidth = 2f) {
                        arcTo(Rect(4f, 4f, 20f, 20f), -10f, -135f, true); lineTo(4f, 8.5f)
                        moveTo(4f, 4f); lineTo(4f, 8.5f); lineTo(8.5f, 8.5f)
                    },
                    MultiColorLayer.VectorPath(strokeColor = Sky, strokeWidth = 2f) {
                        arcTo(Rect(4f, 4f, 20f, 20f), 170f, -135f, true); lineTo(20f, 15.5f)
                        moveTo(15.5f, 15.5f); lineTo(20f, 15.5f); lineTo(20f, 20f)
                    }
                )
            ),
            IconSampleDesign(
                id = "sync_sky",
                nameEn = "Cloud Up-Down",
                nameBn = "ক্লাউড সিঙ্ক",
                vector = AppIcons.SyncRefresh,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Sky, fillAlpha = 0.28f, strokeColor = SkyDark, strokeWidth = 1.7f) {
                        moveTo(6.5f, 18f); lineTo(18f, 18f)
                        cubicTo(20.5f, 18f, 21f, 14.5f, 18.5f, 13.5f)
                        cubicTo(18.5f, 9f, 13.5f, 6.5f, 10f, 9f)
                        cubicTo(7.5f, 8.5f, 4.5f, 11f, 4.5f, 14.5f)
                        cubicTo(4.5f, 16.5f, 5.5f, 18f, 6.5f, 18f); close()
                    },
                    MultiColorLayer.Line(12f, 11.5f, 12f, 15.5f, strokeColor = Emerald, strokeWidth = 2f),
                    MultiColorLayer.VectorPath(strokeColor = Emerald, strokeWidth = 1.8f) {
                        moveTo(9.8f, 13.5f); lineTo(12f, 11.2f); lineTo(14.2f, 13.5f)
                    }
                )
            ),
            IconSampleDesign(
                id = "sync_amber",
                nameEn = "Dual Arrow Pulse",
                nameBn = "ডুয়াল সিঙ্ক",
                vector = AppIcons.SwapHoriz,
                layers = listOf(
                    MultiColorLayer.VectorPath(strokeColor = Amber, strokeWidth = 2.1f) {
                        moveTo(5f, 9f); lineTo(18f, 9f); moveTo(14.5f, 5.5f); lineTo(18f, 9f); lineTo(14.5f, 12.5f)
                    },
                    MultiColorLayer.VectorPath(strokeColor = Violet, strokeWidth = 2.1f) {
                        moveTo(19f, 15f); lineTo(6f, 15f); moveTo(9.5f, 11.5f); lineTo(6f, 15f); lineTo(9.5f, 18.5f)
                    }
                )
            ),
            IconSampleDesign(
                id = "sync_violet",
                nameEn = "Violet Loop Badge",
                nameBn = "ভায়োলেট লুপ",
                vector = AppIcons.SyncRefresh,
                layers = listOf(
                    MultiColorLayer.RoundRect(3f, 3f, 18f, 18f, 6f, fillColor = Lavender, fillAlpha = 0.22f, strokeColor = Violet, strokeWidth = 1.6f),
                    MultiColorLayer.VectorPath(strokeColor = Purple, strokeWidth = 2f) {
                        arcTo(Rect(7.5f, 7.5f, 16.5f, 16.5f), 180f, 270f, true)
                        moveTo(12f, 14f); lineTo(12f, 18.2f); lineTo(15f, 16.2f)
                    }
                )
            )
        )
    }

    // ---- SEARCH SAMPLES ----
    private val searchSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "search_lens",
                nameEn = "Sky Loupe",
                nameBn = "স্কাই লেন্স",
                vector = strokeVec("search_lens") {
                    sPath(2.1f) { circleSub(10.5f, 10.5f, 6.5f); moveTo(15.5f, 15.5f); lineTo(20.5f, 20.5f) }
                },
                layers = listOf(
                    MultiColorLayer.Circle(11f, 11f, 6.5f, fillColor = Sky, fillAlpha = 0.24f, strokeColor = Sky, strokeWidth = 1.9f),
                    MultiColorLayer.Line(15.8f, 15.8f, 20.2f, 20.2f, strokeColor = BlueMid, strokeWidth = 2.3f)
                )
            ),
            IconSampleDesign(
                id = "search_radar",
                nameEn = "Emerald Target",
                nameBn = "টার্গেট লেন্স",
                vector = strokeVec("search_radar") {
                    sPath(1.9f) { circleSub(10.5f, 10.5f, 6.5f); circleSub(10.5f, 10.5f, 2.2f); moveTo(15.5f, 15.5f); lineTo(20.5f, 20.5f) }
                },
                layers = listOf(
                    MultiColorLayer.Circle(10.5f, 10.5f, 6.5f, fillColor = Emerald, fillAlpha = 0.20f, strokeColor = Mint, strokeWidth = 1.8f),
                    MultiColorLayer.Circle(10.5f, 10.5f, 2.3f, fillColor = Gold),
                    MultiColorLayer.Line(15.3f, 15.3f, 20.2f, 20.2f, strokeColor = Emerald, strokeWidth = 2.2f)
                )
            ),
            IconSampleDesign(
                id = "search_doc",
                nameEn = "Find in Page",
                nameBn = "পেজ সার্চ",
                vector = strokeVec("search_doc") {
                    sPath(1.9f) {
                        moveTo(4f, 6f); horizontalLineTo(12f); moveTo(4f, 11f); horizontalLineTo(9.5f); moveTo(4f, 16f); horizontalLineTo(11f)
                        circleSub(15f, 14f, 4f); moveTo(18f, 17f); lineTo(21f, 20f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Line(4f, 6f, 13f, 6f, strokeColor = Slate, strokeWidth = 1.9f),
                    MultiColorLayer.Line(4f, 11f, 10f, 11f, strokeColor = Amber, strokeWidth = 1.9f),
                    MultiColorLayer.Line(4f, 16f, 10f, 16f, strokeColor = Slate, strokeWidth = 1.9f),
                    MultiColorLayer.Circle(15f, 14f, 4.2f, fillColor = Sky, fillAlpha = 0.26f, strokeColor = SkyDark, strokeWidth = 1.8f),
                    MultiColorLayer.Line(18f, 17f, 21f, 20f, strokeColor = SkyDark, strokeWidth = 2.2f)
                )
            ),
            IconSampleDesign(
                id = "search_spark",
                nameEn = "Amber Spark Find",
                nameBn = "দ্রুত খোঁজ",
                vector = strokeVec("search_spark") {
                    sPath(2f) {
                        circleSub(10f, 10f, 6f); moveTo(14.5f, 14.5f); lineTo(19.5f, 19.5f)
                        moveTo(19f, 4f); verticalLineTo(8f); moveTo(17f, 6f); horizontalLineTo(21f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Circle(10f, 10f, 6f, fillColor = Lavender, fillAlpha = 0.25f, strokeColor = Violet, strokeWidth = 1.9f),
                    MultiColorLayer.Line(14.5f, 14.5f, 19.5f, 19.5f, strokeColor = Violet, strokeWidth = 2.2f),
                    MultiColorLayer.Line(19f, 3.8f, 19f, 8.2f, strokeColor = Gold, strokeWidth = 1.9f),
                    MultiColorLayer.Line(16.8f, 6f, 21.2f, 6f, strokeColor = Gold, strokeWidth = 1.9f)
                )
            )
        )
    }

    // ---- THEME STORE SAMPLES ----
    private val themeStoreSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "theme_palette",
                nameEn = "Rainbow Palette",
                nameBn = "রঙের প্যালেট",
                vector = AppIcons.ColorLens,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Lavender, fillAlpha = 0.28f, strokeColor = Purple, strokeWidth = 1.7f) {
                        moveTo(12f, 3f); cubicTo(7f, 3f, 3f, 7f, 3f, 12f)
                        cubicTo(3f, 17f, 7f, 21f, 12f, 21f)
                        cubicTo(13.5f, 21f, 14.5f, 20f, 14.5f, 18.8f)
                        cubicTo(14.5f, 18f, 14f, 17.5f, 14f, 16.7f)
                        cubicTo(14f, 15.6f, 14.9f, 14.7f, 16f, 14.7f); lineTo(18.2f, 14.7f)
                        cubicTo(20.4f, 14.7f, 22f, 12.8f, 22f, 10.5f)
                        cubicTo(22f, 6.2f, 17.5f, 3f, 12f, 3f); close()
                    },
                    MultiColorLayer.Circle(8.5f, 10f, 1.4f, fillColor = RoseSoft),
                    MultiColorLayer.Circle(12f, 7.5f, 1.4f, fillColor = Gold),
                    MultiColorLayer.Circle(15.5f, 10.5f, 1.4f, fillColor = Mint)
                )
            ),
            IconSampleDesign(
                id = "theme_brush",
                nameEn = "Studio Brush",
                nameBn = "তুলি ব্রাশ",
                vector = strokeVec("theme_brush") {
                    sPath(1.9f) {
                        moveTo(18.5f, 4f); lineTo(10.5f, 12f); lineTo(12f, 13.5f); lineTo(20f, 5.5f); close()
                        moveTo(10.5f, 12f); curveTo(7.5f, 12f, 6f, 14.5f, 6f, 17f)
                        curveTo(6f, 18.2f, 4.5f, 19.5f, 3.5f, 19.5f)
                        curveTo(7f, 20.5f, 11f, 19f, 12f, 15.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Sky, fillAlpha = 0.35f, strokeColor = SkyDark, strokeWidth = 1.7f) {
                        moveTo(18.5f, 4f); lineTo(10.5f, 12f); lineTo(12f, 13.5f); lineTo(20f, 5.5f); close()
                    },
                    MultiColorLayer.VectorPath(fillColor = RoseSoft, fillAlpha = 0.45f, strokeColor = Rose, strokeWidth = 1.6f) {
                        moveTo(10.5f, 12f); cubicTo(7.5f, 12f, 6f, 14.5f, 6f, 17f)
                        cubicTo(6f, 18.2f, 4.5f, 19.5f, 3.5f, 19.5f)
                        cubicTo(7f, 20.5f, 11f, 19f, 12f, 15.5f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "theme_swatches",
                nameEn = "Color Swatches",
                nameBn = "সোয়াচ কার্ড",
                vector = strokeVec("theme_swatches") {
                    sPath(1.9f) {
                        roundRectSub(4f, 4f, 10f, 20f, 2f)
                        moveTo(10f, 6f); lineTo(15.5f, 7.5f); lineTo(11.5f, 20f)
                        moveTo(14.5f, 10f); lineTo(20f, 13.5f); lineTo(13.5f, 20f)
                        circleSub(7f, 17f, 1.1f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(4f, 4f, 6f, 16f, 1.8f, fillColor = Emerald, fillAlpha = 0.35f, strokeColor = Mint, strokeWidth = 1.6f),
                    MultiColorLayer.VectorPath(fillColor = Gold, fillAlpha = 0.35f, strokeColor = Amber, strokeWidth = 1.6f) {
                        moveTo(10f, 6f); lineTo(15.5f, 7.5f); lineTo(11.5f, 20f); lineTo(10f, 19f); close()
                    },
                    MultiColorLayer.VectorPath(fillColor = RoseSoft, fillAlpha = 0.35f, strokeColor = Rose, strokeWidth = 1.6f) {
                        moveTo(14f, 10.5f); lineTo(20f, 13.5f); lineTo(13.5f, 20f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "theme_wand",
                nameEn = "Sparkle Style",
                nameBn = "ম্যাজিক স্টাইল",
                vector = strokeVec("theme_wand") {
                    sPath(1.9f) {
                        moveTo(4f, 20f); lineTo(14.5f, 9.5f)
                        moveTo(16.5f, 3.5f); verticalLineTo(7.5f); moveTo(14.5f, 5.5f); horizontalLineTo(18.5f)
                        moveTo(9.5f, 4f); verticalLineTo(7f); moveTo(8f, 5.5f); horizontalLineTo(11f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Line(4f, 20f, 15f, 9f, strokeColor = Violet, strokeWidth = 2.4f),
                    MultiColorLayer.Line(12.5f, 11.5f, 15f, 9f, strokeColor = Gold, strokeWidth = 2.8f),
                    MultiColorLayer.VectorPath(fillColor = Yellow) {
                        moveTo(17f, 2.5f); lineTo(17.9f, 5f); lineTo(20.5f, 5.8f); lineTo(17.9f, 6.6f)
                        lineTo(17f, 9.2f); lineTo(16.1f, 6.6f); lineTo(13.5f, 5.8f); lineTo(16.1f, 5f); close()
                    },
                    MultiColorLayer.Circle(8.5f, 6f, 1.5f, fillColor = Sky)
                )
            )
        )
    }

    // ---- SCANNER SAMPLES ----
    private val scannerSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "scan_camera",
                nameEn = "Scan Frame",
                nameBn = "স্ক্যান ফ্রেম",
                vector = AppIcons.CameraAlt,
                layers = listOf(
                    MultiColorLayer.VectorPath(strokeColor = Sky, strokeWidth = 2f) {
                        moveTo(4f, 8f); lineTo(4f, 5f); lineTo(8f, 5f)
                        moveTo(16f, 5f); lineTo(20f, 5f); lineTo(20f, 8f)
                        moveTo(4f, 16f); lineTo(4f, 19f); lineTo(8f, 19f)
                        moveTo(16f, 19f); lineTo(20f, 19f); lineTo(20f, 16f)
                    },
                    MultiColorLayer.Circle(12f, 12f, 3.2f, fillColor = Emerald, fillAlpha = 0.35f, strokeColor = Mint, strokeWidth = 1.7f)
                )
            ),
            IconSampleDesign(
                id = "scan_doc_frame",
                nameEn = "Smart Camera",
                nameBn = "স্মার্ট ক্যামেরা",
                vector = strokeVec("scan_doc_frame") {
                    sPath(2f) {
                        moveTo(4f, 8f); verticalLineTo(5f); quadTo(4f, 4f, 5f, 4f); horizontalLineTo(8f)
                        moveTo(16f, 4f); horizontalLineTo(19f); quadTo(20f, 4f, 20f, 5f); verticalLineTo(8f)
                        moveTo(20f, 16f); verticalLineTo(19f); quadTo(20f, 20f, 19f, 20f); horizontalLineTo(16f)
                        moveTo(8f, 20f); horizontalLineTo(5f); quadTo(4f, 20f, 4f, 19f); verticalLineTo(16f)
                        moveTo(5f, 12f); horizontalLineTo(19f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(3f, 6f, 18f, 13f, 2.5f, fillColor = Blue, fillAlpha = 0.25f, strokeColor = BlueMid, strokeWidth = 1.7f),
                    MultiColorLayer.Circle(12f, 12.5f, 3.3f, fillColor = Gold, fillAlpha = 0.40f, strokeColor = Amber, strokeWidth = 1.6f)
                )
            ),
            IconSampleDesign(
                id = "scan_shutter",
                nameEn = "Aperture Lens",
                nameBn = "শাটার লেন্স",
                vector = strokeVec("scan_shutter") {
                    sPath(1.9f) {
                        circleSub(12f, 12f, 8.5f); circleSub(12f, 12f, 3f)
                        moveTo(12f, 3.5f); lineTo(14.8f, 10.5f); moveTo(19.5f, 8f); lineTo(13.5f, 14f)
                        moveTo(12f, 20.5f); lineTo(9.2f, 13.5f); moveTo(4.5f, 16f); lineTo(10.5f, 10f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Circle(12f, 12f, 8.5f, fillColor = Lavender, fillAlpha = 0.22f, strokeColor = Violet, strokeWidth = 1.8f),
                    MultiColorLayer.Circle(12f, 12f, 3f, fillColor = Sky, fillAlpha = 0.45f, strokeColor = SkyDark, strokeWidth = 1.6f)
                )
            ),
            IconSampleDesign(
                id = "scan_page",
                nameEn = "Laser Page Scan",
                nameBn = "লেজার স্ক্যান",
                vector = strokeVec("scan_page") {
                    sPath(1.9f) {
                        roundRectSub(5.5f, 3.5f, 18.5f, 20.5f, 2f)
                        moveTo(3f, 12f); horizontalLineTo(21f)
                        moveTo(8.5f, 8f); horizontalLineTo(15.5f); moveTo(8.5f, 16f); horizontalLineTo(13.5f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(5.5f, 3.5f, 13f, 17f, 2f, fillColor = Teal, fillAlpha = 0.22f, strokeColor = TealBright, strokeWidth = 1.7f),
                    MultiColorLayer.Line(3f, 12f, 21f, 12f, strokeColor = Rose, strokeWidth = 2f)
                )
            )
        )
    }

    // ---- RECORD SAMPLES ----
    private val recordSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "rec_cam",
                nameEn = "Studio Mic Audio",
                nameBn = "স্টুডিও মাইক",
                vector = AppIcons.Videocam,
                layers = listOf(
                    MultiColorLayer.RoundRect(9f, 3f, 6f, 11f, 3f, fillColor = RoseSoft, fillAlpha = 0.35f, strokeColor = Rose, strokeWidth = 1.7f),
                    MultiColorLayer.VectorPath(strokeColor = RoseSoft, strokeWidth = 1.8f) {
                        arcTo(Rect(5f, 4f, 19f, 18f), 180f, -180f, true)
                        moveTo(12f, 18f); lineTo(12f, 21f); moveTo(8f, 21f); lineTo(16f, 21f)
                    }
                )
            ),
            IconSampleDesign(
                id = "rec_dot",
                nameEn = "REC Target",
                nameBn = "রেকর্ড ডট",
                vector = strokeVec("rec_dot") {
                    sPath(2f) { circleSub(12f, 12f, 8.5f) }; fPath { circleSub(12f, 12f, 4.2f) }
                },
                layers = listOf(
                    MultiColorLayer.Circle(12f, 12f, 8.5f, fillColor = Rose, fillAlpha = 0.16f, strokeColor = RedSoft, strokeWidth = 1.9f),
                    MultiColorLayer.Circle(12f, 12f, 4.2f, fillColor = Coral)
                )
            ),
            IconSampleDesign(
                id = "rec_clapper",
                nameEn = "Lecture Video",
                nameBn = "ভিডিও স্লেট",
                vector = strokeVec("rec_clapper") {
                    sPath(1.9f) {
                        roundRectSub(3.5f, 5f, 20.5f, 19.5f, 2f); moveTo(3.5f, 9.5f); horizontalLineTo(20.5f)
                        moveTo(7.5f, 5f); lineTo(9.5f, 9.5f); moveTo(13f, 5f); lineTo(15f, 9.5f)
                        moveTo(10.5f, 12.5f); lineTo(15f, 15f); lineTo(10.5f, 17.5f); close()
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(3.5f, 5.5f, 17f, 14f, 2.5f, fillColor = Blue, fillAlpha = 0.25f, strokeColor = Sky, strokeWidth = 1.7f),
                    MultiColorLayer.VectorPath(fillColor = Gold, fillAlpha = 0.5f, strokeColor = Amber, strokeWidth = 1.4f) {
                        moveTo(10f, 10.5f); lineTo(15.5f, 13.5f); lineTo(10f, 16.5f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "rec_broadcast",
                nameEn = "Live Stream",
                nameBn = "লাইভ কাস্ট",
                vector = strokeVec("rec_broadcast") {
                    sPath(1.9f) {
                        circleSub(12f, 12f, 2.5f)
                        moveTo(7.8f, 7.8f); arcTo(6f, 6f, 0f, false, false, 7.8f, 16.2f)
                        moveTo(16.2f, 7.8f); arcTo(6f, 6f, 0f, false, true, 16.2f, 16.2f)
                        moveTo(5f, 5f); arcTo(10f, 10f, 0f, false, false, 5f, 19f)
                        moveTo(19f, 5f); arcTo(10f, 10f, 0f, false, true, 19f, 19f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Circle(12f, 12f, 2.6f, fillColor = Emerald),
                    MultiColorLayer.VectorPath(strokeColor = Mint, strokeWidth = 1.9f) {
                        arcTo(Rect(6f, 6f, 18f, 18f), 225f, -90f, true)
                        arcTo(Rect(6f, 6f, 18f, 18f), -45f, 90f, true)
                    },
                    MultiColorLayer.VectorPath(strokeColor = Sky, strokeWidth = 1.7f) {
                        arcTo(Rect(2f, 2f, 22f, 22f), 225f, -90f, true)
                        arcTo(Rect(2f, 2f, 22f, 22f), -45f, 90f, true)
                    }
                )
            )
        )
    }

    // ---- RECYCLE BIN SAMPLES ----
    private val recycleBinSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "trash_sweep",
                nameEn = "Crimson Recycle Bin",
                nameBn = "রিসাইকেল বিন",
                vector = AppIcons.DeleteSweep,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Coral, fillAlpha = 0.24f, strokeColor = RedSoft, strokeWidth = 1.8f) {
                        moveTo(6f, 7f); lineTo(18f, 7f); lineTo(17f, 20f); lineTo(7f, 20f); close()
                    },
                    MultiColorLayer.VectorPath(strokeColor = RedSoft, strokeWidth = 1.8f) {
                        moveTo(4f, 7f); lineTo(20f, 7f)
                        moveTo(9f, 7f); lineTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 7f)
                    }
                )
            ),
            IconSampleDesign(
                id = "trash_can",
                nameEn = "Slate Clean Can",
                nameBn = "ক্লিন ট্র্যাশ",
                vector = strokeVec("trash_can") {
                    sPath(1.9f) {
                        moveTo(4.5f, 6.5f); horizontalLineTo(19.5f)
                        moveTo(9f, 6.5f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(6.5f)
                        moveTo(6.5f, 6.5f); lineTo(7.5f, 19.5f); horizontalLineTo(16.5f); lineTo(17.5f, 6.5f)
                        moveTo(10f, 10f); verticalLineTo(17f); moveTo(14f, 10f); verticalLineTo(17f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Slate, fillAlpha = 0.25f, strokeColor = BlueMid, strokeWidth = 1.8f) {
                        moveTo(6.5f, 6.5f); lineTo(7.5f, 20f); lineTo(16.5f, 20f); lineTo(17.5f, 6.5f); close()
                    },
                    MultiColorLayer.Line(4.5f, 6.5f, 19.5f, 6.5f, strokeColor = Amber, strokeWidth = 2f),
                    MultiColorLayer.Line(10f, 10f, 10f, 17f, strokeColor = Coral, strokeWidth = 1.6f),
                    MultiColorLayer.Line(14f, 10f, 14f, 17f, strokeColor = Coral, strokeWidth = 1.6f)
                )
            ),
            IconSampleDesign(
                id = "trash_recycle",
                nameEn = "Emerald Restore",
                nameBn = "রিস্টোর লুপ",
                vector = strokeVec("trash_recycle") {
                    sPath(2f) {
                        moveTo(12f, 4f); lineTo(17.5f, 12f)
                        moveTo(17.5f, 12f); lineTo(15f, 19f); horizontalLineTo(6.5f); lineTo(9.5f, 8f)
                        moveTo(10f, 4f); horizontalLineTo(14f); lineTo(12f, 7f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Circle(12f, 12f, 8f, fillColor = Emerald, fillAlpha = 0.16f, strokeColor = Mint, strokeWidth = 1.8f),
                    MultiColorLayer.VectorPath(strokeColor = Emerald, strokeWidth = 2f) {
                        moveTo(9f, 9f); lineTo(12f, 6.5f); lineTo(15f, 9f)
                        moveTo(12f, 6.5f); lineTo(12f, 15.5f)
                    }
                )
            ),
            IconSampleDesign(
                id = "trash_shred",
                nameEn = "Paper Shredder",
                nameBn = "শ্রেডার",
                vector = strokeVec("trash_shred") {
                    sPath(1.9f) {
                        roundRectSub(4f, 7f, 20f, 14f, 2f)
                        moveTo(7f, 7f); verticalLineTo(4f); horizontalLineTo(17f); verticalLineTo(7f)
                        moveTo(7f, 14f); verticalLineTo(20f); moveTo(10.5f, 14f); verticalLineTo(19f)
                        moveTo(13.5f, 14f); verticalLineTo(20f); moveTo(17f, 14f); verticalLineTo(19f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(4f, 7f, 16f, 7f, 2f, fillColor = Lavender, fillAlpha = 0.28f, strokeColor = Violet, strokeWidth = 1.7f),
                    MultiColorLayer.Line(7f, 14f, 7f, 20f, strokeColor = RoseSoft, strokeWidth = 1.8f),
                    MultiColorLayer.Line(12f, 14f, 12f, 20f, strokeColor = Sky, strokeWidth = 1.8f),
                    MultiColorLayer.Line(17f, 14f, 17f, 19.5f, strokeColor = RoseSoft, strokeWidth = 1.8f)
                )
            )
        )
    }

    // ---- BOOKMARK SAMPLES ----
    private val bookmarkSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "bookmark_ribbon",
                nameEn = "Amber Ribbon",
                nameBn = "অ্যাম্বার রিবন",
                vector = AppIcons.BookmarkRibbon,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Gold, fillAlpha = 0.35f, strokeColor = Amber, strokeWidth = 1.8f) {
                        moveTo(6f, 3.5f); lineTo(18f, 3.5f); lineTo(18f, 20.5f); lineTo(12f, 16f); lineTo(6f, 20.5f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "bookmark_tag",
                nameEn = "Crimson Flag",
                nameBn = "ফ্ল্যাগ ট্যাগ",
                vector = strokeVec("bookmark_tag") {
                    sPath(1.9f) {
                        moveTo(6f, 3.5f); verticalLineTo(20.5f)
                        moveTo(6f, 4.5f); horizontalLineTo(18f); lineTo(15.5f, 9f); lineTo(18f, 13.5f); horizontalLineTo(6f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.Line(6f, 3.5f, 6f, 20.5f, strokeColor = Slate, strokeWidth = 2f),
                    MultiColorLayer.VectorPath(fillColor = RoseSoft, fillAlpha = 0.40f, strokeColor = Rose, strokeWidth = 1.8f) {
                        moveTo(6f, 4.5f); lineTo(18f, 4.5f); lineTo(15.5f, 9f); lineTo(18f, 13.5f); lineTo(6f, 13.5f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "bookmark_plus",
                nameEn = "Emerald Pin +",
                nameBn = "দ্রুত বুকমার্ক",
                vector = AppIcons.BookmarkAdd,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Emerald, fillAlpha = 0.28f, strokeColor = Mint, strokeWidth = 1.8f) {
                        moveTo(6f, 3.5f); lineTo(14f, 3.5f); lineTo(14f, 20f); lineTo(10f, 16.5f); lineTo(6f, 20f); close()
                    },
                    MultiColorLayer.Circle(17.5f, 6.5f, 3.2f, fillColor = Sky),
                    MultiColorLayer.Line(17.5f, 5f, 17.5f, 8f, strokeColor = Color.White, strokeWidth = 1.6f),
                    MultiColorLayer.Line(16f, 6.5f, 19f, 6.5f, strokeColor = Color.White, strokeWidth = 1.6f)
                )
            ),
            IconSampleDesign(
                id = "bookmark_solid",
                nameEn = "Violet Badge",
                nameBn = "ভায়োলেট ব্যাজ",
                vector = AppIcons.Bookmark,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Violet, fillAlpha = 0.42f, strokeColor = Lavender, strokeWidth = 1.8f) {
                        moveTo(6f, 3.5f); lineTo(18f, 3.5f); lineTo(18f, 20.5f); lineTo(12f, 16f); lineTo(6f, 20.5f); close()
                    },
                    MultiColorLayer.Circle(12f, 9.5f, 2f, fillColor = Yellow)
                )
            )
        )
    }

    // ---- BACK ARROW SAMPLES ----
    private val backSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "back_arrow",
                nameEn = "Sky Back Arrow",
                nameBn = "স্কাই ব্যাক অ্যারো",
                vector = Icons.AutoMirrored.Filled.ArrowBack,
                layers = listOf(
                    MultiColorLayer.VectorPath(strokeColor = Sky, strokeWidth = 2.2f) {
                        moveTo(10.5f, 6f); lineTo(4.5f, 12f); lineTo(10.5f, 18f)
                        moveTo(4.5f, 12f); lineTo(19.5f, 12f)
                    }
                )
            ),
            IconSampleDesign(
                id = "back_chevron",
                nameEn = "Emerald Chevron",
                nameBn = "এমারেল্ড শেভ্রন",
                vector = AppIcons.KeyboardArrowLeft,
                layers = listOf(
                    MultiColorLayer.VectorPath(strokeColor = Emerald, strokeWidth = 2.4f) {
                        moveTo(15f, 5.5f); lineTo(8f, 12f); lineTo(15f, 18.5f)
                    }
                )
            ),
            IconSampleDesign(
                id = "back_pill",
                nameEn = "Violet Pill Back",
                nameBn = "ভায়োলেট পিল",
                vector = Icons.AutoMirrored.Filled.ArrowBack,
                layers = listOf(
                    MultiColorLayer.RoundRect(3f, 5f, 18f, 14f, 7f, fillColor = Lavender, fillAlpha = 0.24f, strokeColor = Violet, strokeWidth = 1.6f),
                    MultiColorLayer.VectorPath(strokeColor = Purple, strokeWidth = 2f) {
                        moveTo(11f, 8.5f); lineTo(7.5f, 12f); lineTo(11f, 15.5f)
                        moveTo(7.5f, 12f); lineTo(16.5f, 12f)
                    }
                )
            ),
            IconSampleDesign(
                id = "back_circle",
                nameEn = "Amber Ring Return",
                nameBn = "অ্যাম্বার রিং",
                vector = Icons.AutoMirrored.Filled.ArrowBack,
                layers = listOf(
                    MultiColorLayer.Circle(12f, 12f, 8.5f, fillColor = Gold, fillAlpha = 0.20f, strokeColor = Amber, strokeWidth = 1.7f),
                    MultiColorLayer.VectorPath(strokeColor = Amber, strokeWidth = 2f) {
                        moveTo(11.5f, 8.5f); lineTo(8f, 12f); lineTo(11.5f, 15.5f)
                        moveTo(8f, 12f); lineTo(16f, 12f)
                    }
                )
            )
        )
    }

    // ---- MENU SAMPLES ----
    private val menuSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "menu_drawer",
                nameEn = "Tri-Color Lines",
                nameBn = "তিন-রঙা মেনু",
                vector = Icons.Default.Menu,
                layers = listOf(
                    MultiColorLayer.Line(4f, 6.5f, 20f, 6.5f, strokeColor = Sky, strokeWidth = 2.2f),
                    MultiColorLayer.Line(4f, 12f, 20f, 12f, strokeColor = Emerald, strokeWidth = 2.2f),
                    MultiColorLayer.Line(4f, 17.5f, 20f, 17.5f, strokeColor = Amber, strokeWidth = 2.2f)
                )
            ),
            IconSampleDesign(
                id = "menu_bento",
                nameEn = "Color Grid View",
                nameBn = "কালার গ্রিড",
                vector = AppIcons.GridView,
                layers = listOf(
                    MultiColorLayer.RoundRect(4f, 4f, 7f, 7f, 1.8f, fillColor = Sky, fillAlpha = 0.35f, strokeColor = SkyDark, strokeWidth = 1.6f),
                    MultiColorLayer.RoundRect(13f, 4f, 7f, 7f, 1.8f, fillColor = Emerald, fillAlpha = 0.35f, strokeColor = Mint, strokeWidth = 1.6f),
                    MultiColorLayer.RoundRect(4f, 13f, 7f, 7f, 1.8f, fillColor = Gold, fillAlpha = 0.35f, strokeColor = Amber, strokeWidth = 1.6f),
                    MultiColorLayer.RoundRect(13f, 13f, 7f, 7f, 1.8f, fillColor = RoseSoft, fillAlpha = 0.35f, strokeColor = Rose, strokeWidth = 1.6f)
                )
            ),
            IconSampleDesign(
                id = "menu_stagger",
                nameEn = "Staggered Cascade",
                nameBn = "ক্যাসকেড মেনু",
                vector = Icons.Default.Menu,
                layers = listOf(
                    MultiColorLayer.Line(4f, 7f, 20f, 7f, strokeColor = Violet, strokeWidth = 2.2f),
                    MultiColorLayer.Line(4f, 12f, 15f, 12f, strokeColor = Pink, strokeWidth = 2.2f),
                    MultiColorLayer.Line(4f, 17f, 18f, 17f, strokeColor = Sky, strokeWidth = 2.2f)
                )
            ),
            IconSampleDesign(
                id = "menu_pill",
                nameEn = "Pill Navigation",
                nameBn = "পিল ন্যাভ",
                vector = AppIcons.ViewList,
                layers = listOf(
                    MultiColorLayer.RoundRect(3f, 4f, 18f, 16f, 4f, fillColor = Emerald, fillAlpha = 0.16f, strokeColor = Mint, strokeWidth = 1.5f),
                    MultiColorLayer.Line(7f, 9f, 17f, 9f, strokeColor = Emerald, strokeWidth = 2f),
                    MultiColorLayer.Line(7f, 15f, 14f, 15f, strokeColor = Gold, strokeWidth = 2f)
                )
            )
        )
    }

    // ---- MORE MENU SAMPLES ----
    private val moreSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "more_dots",
                nameEn = "Tri-Dot Rainbow",
                nameBn = "থ্রি-ডট রেইনবো",
                vector = Icons.Default.MoreVert,
                layers = listOf(
                    MultiColorLayer.Circle(12f, 5.5f, 2f, fillColor = Sky),
                    MultiColorLayer.Circle(12f, 12f, 2f, fillColor = Emerald),
                    MultiColorLayer.Circle(12f, 18.5f, 2f, fillColor = Gold)
                )
            ),
            IconSampleDesign(
                id = "more_horiz",
                nameEn = "Emerald Pill Dots",
                nameBn = "পিল ডটস",
                vector = Icons.Default.MoreVert,
                layers = listOf(
                    MultiColorLayer.RoundRect(3f, 7f, 18f, 10f, 5f, fillColor = Emerald, fillAlpha = 0.22f, strokeColor = Mint, strokeWidth = 1.6f),
                    MultiColorLayer.Circle(8f, 12f, 1.5f, fillColor = Mint),
                    MultiColorLayer.Circle(12f, 12f, 1.5f, fillColor = Gold),
                    MultiColorLayer.Circle(16f, 12f, 1.5f, fillColor = Sky)
                )
            ),
            IconSampleDesign(
                id = "more_bento",
                nameEn = "Bento 4-Dots",
                nameBn = "বেন্টো ৪-ডট",
                vector = AppIcons.GridView,
                layers = listOf(
                    MultiColorLayer.Circle(8.5f, 8.5f, 2.3f, fillColor = Pink),
                    MultiColorLayer.Circle(15.5f, 8.5f, 2.3f, fillColor = Sky),
                    MultiColorLayer.Circle(8.5f, 15.5f, 2.3f, fillColor = Gold),
                    MultiColorLayer.Circle(15.5f, 15.5f, 2.3f, fillColor = Emerald)
                )
            ),
            IconSampleDesign(
                id = "more_sliders",
                nameEn = "Quick Sliders",
                nameBn = "কুইক স্লাইডার",
                vector = AppIcons.Tune,
                layers = listOf(
                    MultiColorLayer.Line(4f, 7f, 20f, 7f, strokeColor = Lavender, strokeWidth = 2f),
                    MultiColorLayer.Line(4f, 12f, 20f, 12f, strokeColor = Lavender, strokeWidth = 2f),
                    MultiColorLayer.Line(4f, 17f, 20f, 17f, strokeColor = Lavender, strokeWidth = 2f),
                    MultiColorLayer.Circle(9f, 7f, 2f, fillColor = Sky),
                    MultiColorLayer.Circle(15f, 12f, 2f, fillColor = Gold),
                    MultiColorLayer.Circle(10f, 17f, 2f, fillColor = Emerald)
                )
            )
        )
    }

    // ---- PEN SAMPLES ----
    private val penSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "pen_fountain",
                nameEn = "Gold Fountain Nib",
                nameBn = "গোল্ড ফাউন্টেন নিব",
                vector = AppIcons.PenFountain,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Blue, fillAlpha = 0.28f, strokeColor = Gold, strokeWidth = 1.8f) {
                        moveTo(12f, 2f); lineTo(18f, 9.5f); lineTo(15f, 19.5f); lineTo(9f, 19.5f); lineTo(6f, 9.5f); close()
                    },
                    MultiColorLayer.Line(12f, 2f, 12f, 11f, strokeColor = Gold, strokeWidth = 1.8f),
                    MultiColorLayer.Circle(12f, 12f, 1.5f, fillColor = Gold),
                    MultiColorLayer.RoundRect(8.5f, 19f, 7f, 3f, 1f, fillColor = Blue)
                )
            ),
            IconSampleDesign(
                id = "pen_ballpoint",
                nameEn = "Classic Blue Gel",
                nameBn = "ক্লাসিক নীল জেল",
                vector = AppIcons.Brush,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Sky, fillAlpha = 0.35f, strokeColor = SkyDark, strokeWidth = 1.8f) {
                        moveTo(16.5f, 3.5f); lineTo(20.5f, 7.5f); lineTo(9f, 19f); lineTo(4f, 20.5f); lineTo(5.5f, 15.5f); close()
                    },
                    MultiColorLayer.Line(14f, 6f, 18f, 10f, strokeColor = Amber, strokeWidth = 2f),
                    MultiColorLayer.Line(4f, 20.5f, 6.5f, 19.7f, strokeColor = Coral, strokeWidth = 2f)
                )
            ),
            IconSampleDesign(
                id = "pen_quill",
                nameEn = "Violet Quill Ink",
                nameBn = "ভায়োলেট পালক",
                vector = strokeVec("pen_quill") {
                    sPath(1.9f) {
                        moveTo(20f, 4f); curveTo(13f, 4f, 7f, 10f, 4f, 20f); curveTo(10f, 18f, 17f, 13f, 20f, 4f)
                        moveTo(4f, 20f); lineTo(15f, 9f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Lavender, fillAlpha = 0.35f, strokeColor = Purple, strokeWidth = 1.7f) {
                        moveTo(20f, 3f); cubicTo(13f, 4f, 8f, 9f, 6f, 17f); lineTo(9f, 18f)
                        cubicTo(14f, 16f, 19f, 11f, 20f, 3f); close()
                    },
                    MultiColorLayer.Line(6f, 17f, 3.5f, 21.5f, strokeColor = Pink, strokeWidth = 1.8f),
                    MultiColorLayer.Line(10f, 14f, 16f, 8f, strokeColor = Pink, strokeWidth = 1.8f)
                )
            ),
            IconSampleDesign(
                id = "pen_technical",
                nameEn = "Drafting Fineliner",
                nameBn = "ড্রাফটিং ফাইনলাইনার",
                vector = AppIcons.PenHardTip,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Slate, fillAlpha = 0.38f, strokeColor = Slate, strokeWidth = 1.7f) {
                        moveTo(17f, 3f); lineTo(21f, 7f); lineTo(12f, 16f); lineTo(8f, 12f); close()
                    },
                    MultiColorLayer.VectorPath(fillColor = Color(0xFFE2E8F0), fillAlpha = 0.8f, strokeColor = BlueMid, strokeWidth = 1.5f) {
                        moveTo(8f, 12f); lineTo(5f, 19f); lineTo(12f, 16f); close()
                    },
                    MultiColorLayer.Line(14f, 6f, 18f, 10f, strokeColor = Coral, strokeWidth = 2.2f)
                )
            )
        )
    }

    // ---- HIGHLIGHTER SAMPLES ----
    private val highlighterSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "hl_chisel",
                nameEn = "Fluorescent Chisel",
                nameBn = "ফ্লুরোসেন্ট চিজেল",
                vector = AppIcons.HighlighterTool,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Yellow, fillAlpha = 0.45f, strokeColor = Amber, strokeWidth = 1.8f) {
                        moveTo(14f, 4f); lineTo(20f, 10f); lineTo(12f, 18f); lineTo(6f, 18f); lineTo(6f, 12f); close()
                    },
                    MultiColorLayer.Line(4f, 21f, 18f, 21f, strokeColor = Gold, strokeWidth = 3f)
                )
            ),
            IconSampleDesign(
                id = "hl_sweep",
                nameEn = "Aqua Broad Marker",
                nameBn = "অ্যাকোয়া মার্কার",
                vector = AppIcons.Highlight,
                layers = listOf(
                    MultiColorLayer.RoundRect(7f, 3f, 10f, 12f, 2f, fillColor = TealBright, fillAlpha = 0.35f, strokeColor = SkyDark, strokeWidth = 1.8f),
                    MultiColorLayer.VectorPath(fillColor = Sky, fillAlpha = 0.5f, strokeColor = SkyDark, strokeWidth = 1.5f) {
                        moveTo(9f, 15f); lineTo(10f, 20f); lineTo(14f, 20f); lineTo(15f, 15f); close()
                    },
                    MultiColorLayer.Line(4f, 21f, 20f, 21f, strokeColor = TealBright, strokeWidth = 2.5f)
                )
            ),
            IconSampleDesign(
                id = "hl_underline",
                nameEn = "Coral Rose Glow",
                nameBn = "রোজ গ্লো",
                vector = strokeVec("hl_underline") {
                    sPath(2.2f) {
                        moveTo(6f, 13f); lineTo(15f, 4f); lineTo(19f, 8f); lineTo(10f, 17f); horizontalLineTo(6f); close()
                        moveTo(4f, 20.5f); horizontalLineTo(20f)
                    }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = RoseSoft, fillAlpha = 0.40f, strokeColor = Rose, strokeWidth = 1.8f) {
                        moveTo(15f, 3f); lineTo(20f, 8f); lineTo(11f, 17f); lineTo(6f, 12f); close()
                    },
                    MultiColorLayer.Line(3f, 21f, 18f, 21f, strokeColor = RoseSoft, strokeWidth = 2.6f)
                )
            ),
            IconSampleDesign(
                id = "hl_roller",
                nameEn = "Mint Text Snapper",
                nameBn = "মিন্ট স্ন্যাপার",
                vector = strokeVec("hl_roller") {
                    sPath(1.9f) { roundRectSub(4f, 4f, 17f, 9.5f, 2f); moveTo(17f, 6.75f); horizontalLineTo(19.5f); verticalLineTo(12f); lineTo(11f, 14f); verticalLineTo(20f) }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(3f, 13f, 18f, 5f, 2f, fillColor = Mint, fillAlpha = 0.40f, strokeColor = Emerald, strokeWidth = 1.5f),
                    MultiColorLayer.VectorPath(fillColor = Mint, fillAlpha = 0.55f, strokeColor = Emerald, strokeWidth = 1.6f) {
                        moveTo(7f, 11f); lineTo(14f, 4f); lineTo(18f, 8f); lineTo(11f, 15f); close()
                    }
                )
            )
        )
    }

    // ---- ERASER SAMPLES ----
    private val eraserSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "eraser_block",
                nameEn = "Pink & Blue Rubber",
                nameBn = "পিংক-ব্লু রাবার",
                vector = AppIcons.AutoFixHigh,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Pink, fillAlpha = 0.72f, strokeColor = Rose, strokeWidth = 1.6f) {
                        moveTo(14f, 4f); lineTo(20f, 10f); lineTo(15f, 15f); lineTo(9f, 9f); close()
                    },
                    MultiColorLayer.VectorPath(fillColor = BlueMid, fillAlpha = 0.72f, strokeColor = Blue, strokeWidth = 1.6f) {
                        moveTo(9f, 9f); lineTo(15f, 15f); lineTo(11f, 19f); lineTo(6f, 19f); lineTo(3f, 16f); close()
                    },
                    MultiColorLayer.Line(4f, 20f, 20f, 20f, strokeColor = Slate, strokeWidth = 1.8f)
                )
            ),
            IconSampleDesign(
                id = "eraser_diagonal",
                nameEn = "Mint Precision Tip",
                nameBn = "মিন্ট প্রিসিশন",
                vector = AppIcons.EraserStroke,
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Mint, fillAlpha = 0.35f, strokeColor = Emerald, strokeWidth = 1.8f) {
                        moveTo(15f, 3f); lineTo(21f, 9f); lineTo(12f, 18f); lineTo(6f, 12f); close()
                    },
                    MultiColorLayer.VectorPath(fillColor = RoseSoft, fillAlpha = 0.55f, strokeColor = Rose, strokeWidth = 1.5f) {
                        moveTo(6f, 12f); lineTo(4f, 19f); lineTo(11f, 17f); close()
                    }
                )
            ),
            IconSampleDesign(
                id = "eraser_wipe",
                nameEn = "Vinyl White Sleeve",
                nameBn = "ভিনাইল স্লিভ",
                vector = strokeVec("eraser_wipe") {
                    sPath(1.9f) { roundRectSub(5f, 6f, 15f, 18f, 2.2f); moveTo(5f, 13f); horizontalLineTo(15f) }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(6f, 4f, 12f, 15f, 3f, fillColor = Color(0xFFF8FAFC), fillAlpha = 0.85f, strokeColor = Slate, strokeWidth = 1.7f),
                    MultiColorLayer.RoundRect(6f, 10f, 12f, 9f, 2f, fillColor = Teal, fillAlpha = 0.85f, strokeColor = Teal, strokeWidth = 1.6f)
                )
            ),
            IconSampleDesign(
                id = "eraser_sponge",
                nameEn = "Sparkle Ink Wipe",
                nameBn = "স্পার্কেল ইরেজার",
                vector = strokeVec("eraser_sponge") {
                    sPath(1.9f) { roundRectSub(4f, 7f, 20f, 17f, 4f); moveTo(11f, 7f); verticalLineTo(17f) }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(fillColor = Purple, fillAlpha = 0.35f, strokeColor = Violet, strokeWidth = 1.7f) {
                        moveTo(4f, 16f); lineTo(11f, 8f); lineTo(18f, 15f); lineTo(14f, 20f); lineTo(7f, 20f); close()
                    },
                    MultiColorLayer.VectorPath(fillColor = Gold) {
                        moveTo(18f, 3f); lineTo(19f, 5.5f); lineTo(21.5f, 6.5f); lineTo(19f, 7.5f)
                        lineTo(18f, 10f); lineTo(17f, 7.5f); lineTo(14.5f, 6.5f); lineTo(17f, 5.5f); close()
                    }
                )
            )
        )
    }

    // ---- TEXT SAMPLES ----
    private val textSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign(
                id = "text_serif",
                nameEn = "Editorial Serif T",
                nameBn = "এডিটোরিয়াল T",
                vector = AppIcons.TextFields,
                layers = listOf(
                    MultiColorLayer.RoundRect(3f, 4f, 18f, 16f, 3f, fillColor = Blue, fillAlpha = 0.18f, strokeColor = BlueMid, strokeWidth = 1.5f),
                    MultiColorLayer.Line(7f, 8f, 17f, 8f, strokeColor = RedSoft, strokeWidth = 2.2f),
                    MultiColorLayer.Line(12f, 8f, 12f, 17f, strokeColor = RedSoft, strokeWidth = 2.2f),
                    MultiColorLayer.Line(9.5f, 17f, 14.5f, 17f, strokeColor = RedSoft, strokeWidth = 2.2f)
                )
            ),
            IconSampleDesign(
                id = "text_box",
                nameEn = "Amber Cursor Box",
                nameBn = "অ্যাম্বার টেক্সট বক্স",
                vector = strokeVec("text_box") {
                    sPath(1.9f) { roundRectSub(3.5f, 4.5f, 20.5f, 19.5f, 2.5f); moveTo(7.5f, 9f); horizontalLineTo(16.5f); moveTo(12f, 9f); verticalLineTo(16.5f) }
                },
                layers = listOf(
                    MultiColorLayer.RoundRect(4f, 5f, 16f, 14f, 2f, fillColor = Amber, fillAlpha = 0.16f, strokeColor = Amber, strokeWidth = 1.6f, dashOn = 3f, dashOff = 2f),
                    MultiColorLayer.Line(8f, 9f, 14f, 9f, strokeColor = Gold, strokeWidth = 2f),
                    MultiColorLayer.Line(11f, 9f, 11f, 15f, strokeColor = Gold, strokeWidth = 2f),
                    MultiColorLayer.Line(17f, 8f, 17f, 16f, strokeColor = Sky, strokeWidth = 2f)
                )
            ),
            IconSampleDesign(
                id = "text_paragraph",
                nameEn = "Violet Ribbon T",
                nameBn = "ভায়োলেট রিবন",
                vector = strokeVec("text_paragraph") {
                    sPath(1.9f) { moveTo(4f, 6f); horizontalLineTo(20f); moveTo(4f, 10.5f); horizontalLineTo(14f); moveTo(4f, 15f); horizontalLineTo(18f); moveTo(4f, 19.5f); horizontalLineTo(12f) }
                },
                layers = listOf(
                    MultiColorLayer.Line(5f, 6f, 19f, 6f, strokeColor = Lavender, strokeWidth = 2.4f),
                    MultiColorLayer.Line(12f, 6f, 12f, 18f, strokeColor = Lavender, strokeWidth = 2.4f),
                    MultiColorLayer.Line(9f, 18f, 15f, 18f, strokeColor = Lavender, strokeWidth = 2.4f),
                    MultiColorLayer.Line(4f, 21f, 20f, 21f, strokeColor = Pink, strokeWidth = 2f)
                )
            ),
            IconSampleDesign(
                id = "text_bangla_a",
                nameEn = "Emerald Modern Aa",
                nameBn = "মডার্ন Aa",
                vector = strokeVec("text_bangla_a") {
                    sPath(2f) { moveTo(4f, 18f); lineTo(8.5f, 6f); lineTo(13f, 18f); moveTo(5.5f, 14f); horizontalLineTo(11.5f); circleSub(17.2f, 14.8f, 3.2f); moveTo(20.4f, 11.6f); verticalLineTo(18f) }
                },
                layers = listOf(
                    MultiColorLayer.VectorPath(strokeColor = Emerald, strokeWidth = 2f) {
                        moveTo(4f, 18f); lineTo(8.5f, 6f); lineTo(13f, 18f); moveTo(5.5f, 14f); lineTo(11.5f, 14f)
                    },
                    MultiColorLayer.Circle(17.5f, 14.5f, 2.8f, fillColor = Sky, fillAlpha = 0.35f, strokeColor = Sky, strokeWidth = 1.8f),
                    MultiColorLayer.Line(20.3f, 11.8f, 20.3f, 17.5f, strokeColor = Sky, strokeWidth = 1.8f)
                )
            )
        )
    }

    fun samplesFor(slot: SlateIconSlot): List<IconSampleDesign> = when (slot) {
        SlateIconSlot.HOME -> homeSamples
        SlateIconSlot.RECENT -> recentSamples
        SlateIconSlot.FAVORITES -> favoritesSamples
        SlateIconSlot.SETTINGS -> settingsSamples
        SlateIconSlot.FOLDER -> folderSamples
        SlateIconSlot.PDF_FILE -> pdfSamples
        SlateIconSlot.SYNC -> syncSamples
        SlateIconSlot.SEARCH -> searchSamples
        SlateIconSlot.THEME_STORE -> themeStoreSamples
        SlateIconSlot.SCANNER -> scannerSamples
        SlateIconSlot.RECORD -> recordSamples
        SlateIconSlot.RECYCLE_BIN -> recycleBinSamples
        SlateIconSlot.BOOKMARK -> bookmarkSamples
        SlateIconSlot.BACK -> backSamples
        SlateIconSlot.MENU -> menuSamples
        SlateIconSlot.MORE -> moreSamples
        SlateIconSlot.PEN -> penSamples
        SlateIconSlot.HIGHLIGHTER -> highlighterSamples
        SlateIconSlot.ERASER -> eraserSamples
        SlateIconSlot.TEXT -> textSamples
    }

    fun resolveSampleDesign(
        slot: SlateIconSlot,
        overrides: Map<SlateIconSlot, String>
    ): IconSampleDesign {
        val list = samplesFor(slot)
        val chosenId = overrides[slot]
        return (chosenId?.let { id -> list.find { it.id == id } }) ?: list.first()
    }

    fun resolveSlotVector(
        slot: SlateIconSlot,
        overrides: Map<SlateIconSlot, String>,
        fallback: ImageVector? = null
    ): ImageVector {
        val chosenId = overrides[slot] ?: return fallback ?: samplesFor(slot).first().vector
        return samplesFor(slot).find { it.id == chosenId }?.vector ?: fallback ?: samplesFor(slot).first().vector
    }

    fun inferSlotFor(vector: ImageVector): SlateIconSlot? = when {
        vector === AppIcons.Folder || vector === AppIcons.CreateNewFolder -> SlateIconSlot.FOLDER
        vector === AppIcons.Description -> SlateIconSlot.PDF_FILE
        vector === AppIcons.SyncRefresh -> SlateIconSlot.SYNC
        vector === AppIcons.NavHomeOutline || vector === Icons.Default.Home -> SlateIconSlot.HOME
        vector === AppIcons.NavRecentClock -> SlateIconSlot.RECENT
        vector === AppIcons.NavStarOutline || vector === AppIcons.StarBorder ||
            vector === AppIcons.StarFilled || vector === Icons.Default.Star -> SlateIconSlot.FAVORITES
        vector === AppIcons.SettingsSliders || vector === Icons.Default.Settings -> SlateIconSlot.SETTINGS
        vector === Icons.Default.Search -> SlateIconSlot.SEARCH
        vector === AppIcons.ColorLens -> SlateIconSlot.THEME_STORE
        vector === AppIcons.CameraAlt -> SlateIconSlot.SCANNER
        vector === AppIcons.Videocam -> SlateIconSlot.RECORD
        vector === AppIcons.DeleteSweep -> SlateIconSlot.RECYCLE_BIN
        vector === AppIcons.Bookmark || vector === AppIcons.BookmarkAdd ||
            vector === AppIcons.BookmarkRibbon -> SlateIconSlot.BOOKMARK
        vector === Icons.AutoMirrored.Filled.ArrowBack -> SlateIconSlot.BACK
        vector === Icons.Default.Menu -> SlateIconSlot.MENU
        vector === Icons.Default.MoreVert -> SlateIconSlot.MORE
        vector === AppIcons.Brush || vector === AppIcons.PenFountain -> SlateIconSlot.PEN
        vector === AppIcons.Highlight || vector === AppIcons.HighlighterTool -> SlateIconSlot.HIGHLIGHTER
        vector === AppIcons.AutoFixHigh || vector === AppIcons.EraserStroke -> SlateIconSlot.ERASER
        vector === AppIcons.TextFields || vector === AppIcons.TextTt -> SlateIconSlot.TEXT
        else -> null
    }
}
