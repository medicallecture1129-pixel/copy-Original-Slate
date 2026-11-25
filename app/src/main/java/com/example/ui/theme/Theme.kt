package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.PresetSlateThemes
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgType
import com.example.data.preferences.SlateThemePaletteColors
import com.example.data.preferences.SlateThemePreset
import com.example.data.preferences.SlateThemeRadii
import com.example.data.preferences.ThemeMode
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateUiFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
data class DesignThemeSpec(
    val themeId: String,
    val cardRadiusDp: Dp,
    val smallRadiusDp: Dp,
    val popupRadiusDp: Dp,
    val toolbarRadiusDp: Dp,
    val fabRadiusDp: Dp,
    val pillRadiusDp: Dp,
    val cardBorderWidthDp: Dp,
    val cardElevationDp: Dp,
    val popupElevationDp: Dp,
    val floatingBottomNav: Boolean = true,
    val useTonalCards: Boolean = false,
    val crispGridLines: Boolean = false
)

@Immutable
data class ThemeCustomizationSpec(
    val iconPack: SlateIconPack = SlateIconPack.MODERN_DUOTONE,
    val toolIconStyle: SlateToolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
    val uiFont: SlateUiFont = SlateUiFont.SYSTEM_BENGALI,
    val surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
    val bgPattern: SlateBgPattern = SlateBgPattern.NONE,
    val dockStyle: SlateDockStyle = SlateDockStyle.FLOATING_PILL,
    val soundHaptic: SlateSoundHapticProfile = SlateSoundHapticProfile.CRISP_TAP,
    val cornerScale: Float = 1.0f,
    val glassOpacity: Float = 0.84f,
    val customWallpaperPath: String? = null,
    val wallpaperDimAlpha: Float = 0.45f
)

val LocalThemeCustomization = staticCompositionLocalOf { ThemeCustomizationSpec() }

fun designThemeSpecFor(
    preset: SlateThemePreset,
    cornerScale: Float = 1.0f,
    dockStyle: SlateDockStyle = SlateDockStyle.FLOATING_PILL,
    surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS
): DesignThemeSpec {
    val scale = cornerScale.coerceIn(0.4f, 1.6f)
    val cardR = (preset.radii.cardDp * scale).coerceIn(4f, 28f)
    val btnR = (preset.radii.btnDp * scale).coerceIn(3f, 22f)
    val fabR = (preset.radii.fabDp * scale).coerceIn(6f, 30f)
    val baseDockR = when (dockStyle) {
        SlateDockStyle.FLOATING_PILL -> (preset.radii.dockDp * scale).coerceIn(14f, 32f)
        SlateDockStyle.SLIM_RAIL -> (preset.radii.dockDp * 0.72f * scale).coerceIn(8f, 20f)
        SlateDockStyle.CLASSIC_BAR -> (8f * scale).coerceIn(4f, 14f)
    }
    val pillR = (preset.radii.pillDp * if (preset.radii.pillDp >= 900f) 1f else scale).coerceAtMost(999f)
    val borderWidth = when (surfaceStyle) {
        SlateSurfaceStyle.NEON_BORDER -> 1.5.dp
        SlateSurfaceStyle.AMOLED_PURE -> 1.1.dp
        else -> 1.dp
    }
    return DesignThemeSpec(
        themeId = preset.id,
        cardRadiusDp = cardR.dp,
        smallRadiusDp = btnR.dp,
        popupRadiusDp = (cardR + 2f).coerceAtMost(28f).dp,
        toolbarRadiusDp = baseDockR.dp,
        fabRadiusDp = fabR.dp,
        pillRadiusDp = pillR.dp,
        cardBorderWidthDp = borderWidth,
        cardElevationDp = if (surfaceStyle == SlateSurfaceStyle.AMOLED_PURE) 0.dp else 1.dp,
        popupElevationDp = if (surfaceStyle == SlateSurfaceStyle.AMOLED_PURE) 4.dp else 10.dp,
        floatingBottomNav = dockStyle != SlateDockStyle.CLASSIC_BAR,
        useTonalCards = surfaceStyle == SlateSurfaceStyle.SOLID_CRISP,
        crispGridLines = cardR <= 10f
    )
}

@Immutable
data class ResolvedSlateTheme(
    val preset: SlateThemePreset,
    val isDark: Boolean,
    val highContrast: Boolean,
    val palette: SlateThemePaletteColors,
    val bgBase: Color,
    val surface: Color,
    val solidSurface: Color,
    val surface2: Color,
    val solidSurface2: Color,
    val border: Color,
    val dockBg: Color,
    val solidDockBg: Color,
    val dockBorder: Color,
    val dockActiveBg: Color,
    val solidPopupBg: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentFg: Color,
    val secondary: Color,
    val secondaryFg: Color,
    val radii: SlateThemeRadii,
    val headingMono: Boolean
)

private fun compositeOver(fgInt: Int, fgAlpha: Float, bgInt: Int): Color {
    val overlay = Color(fgInt).copy(alpha = fgAlpha.coerceIn(0f, 1f)).toArgb()
    return Color(ColorUtils.compositeColors(overlay, bgInt))
}

fun resolveSlateTheme(
    preset: SlateThemePreset,
    isDark: Boolean,
    highContrast: Boolean,
    surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
    glassOpacity: Float = 0.84f
): ResolvedSlateTheme {
    if (highContrast) {
        val hcPal = preset.dark
        return ResolvedSlateTheme(
            preset = preset,
            isDark = true,
            highContrast = true,
            palette = hcPal,
            bgBase = HighContrastBlack,
            surface = Color(0xFF0E0E0E),
            solidSurface = Color(0xFF0E0E0E),
            surface2 = Color(0xFF1A1A1A),
            solidSurface2 = Color(0xFF1A1A1A),
            border = HighContrastWhite,
            dockBg = Color(0xFF0D0D0D),
            solidDockBg = Color(0xFF0D0D0D),
            dockBorder = HighContrastWhite,
            dockActiveBg = HighContrastYellow.copy(alpha = 0.24f),
            solidPopupBg = Color(0xFF121212),
            text = HighContrastWhite,
            muted = Color(0xFFE2E8F0),
            accent = HighContrastYellow,
            accentFg = HighContrastBlack,
            secondary = HighContrastCyan,
            secondaryFg = HighContrastBlack,
            radii = preset.radii,
            headingMono = preset.headingMono
        )
    }

    val p = if (isDark) preset.dark else preset.light
    val clampedGlass = glassOpacity.coerceIn(0.45f, 1.0f)

    if (surfaceStyle == SlateSurfaceStyle.AMOLED_PURE) {
        val pureBg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
        val pureSurf = if (isDark) Color(0xFF07080B) else Color(0xFFFAFAFC)
        val pureSurf2 = if (isDark) Color(0xFF111319) else Color(0xFFF1F4F9)
        val pureDock = if (isDark) Color(0xFF050608) else Color(0xFFFFFFFF)
        val purePopup = if (isDark) Color(0xFF0C0E14) else Color(0xFFFFFFFF)
        return ResolvedSlateTheme(
            preset = preset,
            isDark = isDark,
            highContrast = false,
            palette = p.copy(bgBase = pureBg.toArgb()),
            bgBase = pureBg,
            surface = pureSurf,
            solidSurface = pureSurf,
            surface2 = pureSurf2,
            solidSurface2 = pureSurf2,
            border = Color(p.border).copy(alpha = if (isDark) 0.42f else p.borderAlpha),
            dockBg = pureDock,
            solidDockBg = pureDock,
            dockBorder = Color(p.dockBorder).copy(alpha = if (isDark) 0.50f else p.dockBorderAlpha),
            dockActiveBg = Color(p.dockActiveBg).copy(alpha = p.dockActiveAlpha),
            solidPopupBg = purePopup,
            text = Color(p.text),
            muted = Color(p.muted),
            accent = Color(p.accent),
            accentFg = Color(p.accentFg),
            secondary = Color(p.secondary),
            secondaryFg = Color(p.secondaryFg),
            radii = preset.radii,
            headingMono = preset.headingMono
        )
    }

    val surfAlpha = when (surfaceStyle) {
        SlateSurfaceStyle.SOLID_CRISP -> 0.98f
        SlateSurfaceStyle.FROSTED_GLASS -> (p.surfaceAlpha * clampedGlass).coerceIn(0.45f, 0.96f)
        SlateSurfaceStyle.NEON_BORDER -> (p.surfaceAlpha * clampedGlass).coerceIn(0.55f, 0.94f)
        SlateSurfaceStyle.AMOLED_PURE -> 0.98f
    }
    val surf2Alpha = when (surfaceStyle) {
        SlateSurfaceStyle.SOLID_CRISP -> 0.96f
        else -> (p.surface2Alpha * clampedGlass).coerceIn(0.45f, 0.94f)
    }
    val dockAlpha = when (surfaceStyle) {
        SlateSurfaceStyle.SOLID_CRISP -> 0.98f
        else -> (p.dockBgAlpha * (clampedGlass + 0.08f)).coerceIn(0.62f, 0.98f)
    }
    val borderAlpha = when (surfaceStyle) {
        SlateSurfaceStyle.NEON_BORDER -> 0.72f
        SlateSurfaceStyle.SOLID_CRISP -> (p.borderAlpha * 1.1f).coerceIn(0.22f, 0.75f)
        else -> p.borderAlpha
    }
    val dockBorderAlpha = when (surfaceStyle) {
        SlateSurfaceStyle.NEON_BORDER -> 0.85f
        else -> p.dockBorderAlpha
    }

    val solidSurface = compositeOver(p.surface, surfAlpha.coerceAtLeast(0.88f), p.bgBase)
    val solidSurface2 = compositeOver(p.surface2, surf2Alpha.coerceAtLeast(0.86f), p.bgBase)
    val solidDockBg = compositeOver(p.dockBg, dockAlpha.coerceAtLeast(0.92f), p.bgBase)
    val solidPopupBg = compositeOver(p.dockBg, 0.97f, p.bgBase)

    return ResolvedSlateTheme(
        preset = preset,
        isDark = isDark,
        highContrast = false,
        palette = p,
        bgBase = Color(p.bgBase),
        surface = Color(p.surface).copy(alpha = surfAlpha),
        solidSurface = solidSurface,
        surface2 = Color(p.surface2).copy(alpha = surf2Alpha),
        solidSurface2 = solidSurface2,
        border = Color(p.border).copy(alpha = borderAlpha),
        dockBg = Color(p.dockBg).copy(alpha = dockAlpha),
        solidDockBg = solidDockBg,
        dockBorder = Color(p.dockBorder).copy(alpha = dockBorderAlpha),
        dockActiveBg = Color(p.dockActiveBg).copy(alpha = p.dockActiveAlpha),
        solidPopupBg = solidPopupBg,
        text = Color(p.text),
        muted = Color(p.muted),
        accent = Color(p.accent),
        accentFg = Color(p.accentFg),
        secondary = Color(p.secondary),
        secondaryFg = Color(p.secondaryFg),
        radii = preset.radii,
        headingMono = preset.headingMono
    )
}

fun contrastContentColorFor(bgArgb: Int?, fallback: Color): Color {
    if (bgArgb == null) return fallback
    return if (Color(bgArgb).luminance() > 0.45f) Color(0xFF0F172A) else Color(0xFFF8FAFC)
}

val LocalSlateTheme = staticCompositionLocalOf {
    resolveSlateTheme(PresetSlateThemes.first(), isDark = false, highContrast = false)
}

val LocalDesignTheme = staticCompositionLocalOf {
    designThemeSpecFor(PresetSlateThemes.first())
}

fun Modifier.slateThemeBackground(overrideBgColor: Color? = null): Modifier = composed {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val density = LocalDensity.current
    val wallpaperImg by produceState<ImageBitmap?>(initialValue = null, key1 = custom.customWallpaperPath) {
        value = if (!custom.customWallpaperPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                ThemeWallpaperHelper.loadScaledBitmap(custom.customWallpaperPath)?.asImageBitmap()
            }
        } else null
    }
    val accentArgb = slateTheme.accent.toArgb()
    val textArgb = slateTheme.text.toArgb()
    val cachedPatternBrush = remember(custom.bgPattern, slateTheme.isDark, accentArgb, textArgb, density.density) {
        when (custom.bgPattern) {
            SlateBgPattern.DOT_MATRIX -> {
                val stepPx = with(density) { 28.dp.toPx() }.roundToInt().coerceAtLeast(16)
                val dotRadiusPx = with(density) { 1.4.dp.toPx() }.coerceAtLeast(1.2f)
                val bmp = Bitmap.createBitmap(stepPx, stepPx, Bitmap.Config.ARGB_8888)
                val c = AndroidCanvas(bmp)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = slateTheme.accent.copy(alpha = if (slateTheme.isDark) 0.16f else 0.13f).toArgb()
                    style = Paint.Style.FILL
                }
                c.drawCircle(stepPx * 0.5f, stepPx * 0.5f, dotRadiusPx, paint)
                ShaderBrush(BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
            }
            SlateBgPattern.BLUEPRINT_GRID -> {
                val stepPx = with(density) { 32.dp.toPx() }.roundToInt().coerceAtLeast(20)
                val bmp = Bitmap.createBitmap(stepPx, stepPx, Bitmap.Config.ARGB_8888)
                val c = AndroidCanvas(bmp)
                val paint = Paint().apply {
                    color = slateTheme.accent.copy(alpha = if (slateTheme.isDark) 0.13f else 0.10f).toArgb()
                    strokeWidth = 1f
                }
                c.drawLine(0f, 0f, 0f, stepPx.toFloat(), paint)
                c.drawLine(0f, 0f, stepPx.toFloat(), 0f, paint)
                ShaderBrush(BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
            }
            SlateBgPattern.SOFT_PAPER -> {
                val stepPx = with(density) { 18.dp.toPx() }.roundToInt().coerceAtLeast(12)
                val bmp = Bitmap.createBitmap(stepPx, stepPx, Bitmap.Config.ARGB_8888)
                val c = AndroidCanvas(bmp)
                val linePaint = Paint().apply {
                    color = slateTheme.text.copy(alpha = if (slateTheme.isDark) 0.085f else 0.045f).toArgb()
                    strokeWidth = 1.1f
                }
                val fiberPaint = Paint().apply {
                    color = slateTheme.text.copy(alpha = if (slateTheme.isDark) 0.055f else 0.03f).toArgb()
                    strokeWidth = 1f
                }
                c.drawLine(0f, 0f, stepPx.toFloat(), 0f, linePaint)
                c.drawPoint(stepPx * 0.25f, stepPx * 0.35f, fiberPaint)
                c.drawPoint(stepPx * 0.72f, stepPx * 0.70f, fiberPaint)
                ShaderBrush(BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
            }
            else -> null
        }
    }

    this.drawBehind {
        if (overrideBgColor != null) {
            drawRect(color = overrideBgColor)
            return@drawBehind
        }
        if (slateTheme.highContrast) {
            drawRect(color = slateTheme.bgBase)
            return@drawBehind
        }
        val p = slateTheme.palette
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            drawRect(color = slateTheme.bgBase)
            return@drawBehind
        }

        val wp = wallpaperImg
        if (wp != null && wp.width > 0 && wp.height > 0) {
            // Center-crop draw wallpaper + theme readability scrim
            val srcW = wp.width.toFloat().coerceAtLeast(1f)
            val srcH = wp.height.toFloat().coerceAtLeast(1f)
            val scale = max(w / srcW, h / srcH)
            val dstW = (srcW * scale).roundToInt()
            val dstH = (srcH * scale).roundToInt()
            val offX = ((w - dstW) * 0.5f).roundToInt()
            val offY = ((h - dstH) * 0.5f).roundToInt()
            drawImage(
                image = wp,
                dstOffset = IntOffset(offX, offY),
                dstSize = IntSize(dstW, dstH)
            )
            drawRect(color = slateTheme.bgBase.copy(alpha = custom.wallpaperDimAlpha.coerceIn(0.15f, 0.85f)))
        } else if (custom.surfaceStyle == SlateSurfaceStyle.AMOLED_PURE && slateTheme.isDark) {
            drawRect(color = Color.Black)
        } else if (p.bgType == SlateBgType.LINEAR) {
            val rad = (p.linearAngleDeg - 90f) * (PI / 180.0)
            val dx = cos(rad).toFloat() * w * 0.55f
            val dy = sin(rad).toFloat() * h * 0.55f
            val center = Offset(w * 0.5f, h * 0.5f)
            val stops = buildList {
                add(Color(p.glow1))
                p.linearMid?.let { add(Color(it)) }
                add(Color(p.glow2))
            }
            drawRect(
                brush = Brush.linearGradient(
                    colors = stops,
                    start = Offset(center.x - dx, center.y - dy),
                    end = Offset(center.x + dx, center.y + dy)
                )
            )
        } else {
            drawRect(color = Color(p.bgBase))
            val radius = max(w, h) * 0.68f
            val c1 = Offset(w * p.glow1X, h * p.glow1Y)
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(p.glow1).copy(alpha = p.glow1Alpha),
                        0.55f to Color(p.glow1).copy(alpha = p.glow1Alpha * 0.25f),
                        1.0f to Color.Transparent
                    ),
                    center = c1,
                    radius = radius
                )
            )
            val c2 = Offset(w * p.glow2X, h * p.glow2Y)
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(p.glow2).copy(alpha = p.glow2Alpha),
                        0.55f to Color(p.glow2).copy(alpha = p.glow2Alpha * 0.25f),
                        1.0f to Color.Transparent
                    ),
                    center = c2,
                    radius = radius * 1.05f
                )
            )
        }

        // Subtle Pattern Overlay
        if (cachedPatternBrush != null) {
            drawRect(brush = cachedPatternBrush)
        } else if (custom.bgPattern == SlateBgPattern.AURORA_MESH) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(slateTheme.secondary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.28f),
                    radius = max(w, h) * 0.35f
                ),
                radius = max(w, h) * 0.35f,
                center = Offset(w * 0.78f, h * 0.28f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(slateTheme.accent.copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(w * 0.22f, h * 0.72f),
                    radius = max(w, h) * 0.32f
                ),
                radius = max(w, h) * 0.32f,
                center = Offset(w * 0.22f, h * 0.72f)
            )
        }
    }
}

@Composable
fun ThemedIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    accentOverride: Color? = null,
    selected: Boolean = false
) {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val pack = custom.iconPack
    val accent = accentOverride ?: slateTheme.accent
    val boxModifier = modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
    when (pack) {
        SlateIconPack.MINIMAL_LINE -> {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = tint.copy(alpha = if (selected) 1f else 0.85f),
                modifier = modifier
            )
        }
        SlateIconPack.MODERN_DUOTONE -> {
            Box(contentAlignment = Alignment.Center, modifier = boxModifier) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                    )
                }
                Icon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = if (selected) accent else tint,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        SlateIconPack.FILLED_SOLID -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = boxModifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) accent else accent.copy(alpha = 0.14f))
                    .padding(3.dp)
            ) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = if (selected) slateTheme.accentFg else accent,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        SlateIconPack.NEON_GLOW -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = boxModifier.drawBehind {
                    val glowCol = if (selected) accent else slateTheme.secondary
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowCol.copy(alpha = if (selected) 0.42f else 0.22f), Color.Transparent),
                            radius = size.maxDimension * 0.78f
                        ),
                        radius = size.maxDimension * 0.78f
                    )
                }
            ) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = if (selected) accent else tint,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        SlateIconPack.SOFT_CLAY -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = boxModifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) accent.copy(alpha = 0.22f) else slateTheme.surface2.copy(alpha = 0.78f))
                    .border(
                        width = 0.8.dp,
                        color = if (selected) accent else slateTheme.border.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(9.dp)
                    )
                    .padding(3.dp)
            ) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = if (selected) accent else tint,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        SlateIconPack.SKETCH_INK -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = boxModifier.drawBehind {
                    drawRoundRect(
                        color = if (selected) accent else slateTheme.muted.copy(alpha = 0.35f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                        )
                    )
                }.padding(2.dp)
            ) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = if (selected) accent else tint,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}

object SlateMotion {
    const val MicroTapDurationMs = 160
    const val PopoverDurationMs = 220
    const val ToolbarMorphDurationMs = 260
    const val DragLiftDurationMs = 180

    val MicroTapEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    val PopoverEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val DragLiftEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> microTapSpec() = tween<T>(durationMillis = MicroTapDurationMs, easing = MicroTapEasing)
    fun <T> popoverSpec() = tween<T>(durationMillis = PopoverDurationMs, easing = PopoverEasing)
    fun <T> toolbarSpringSpec() = spring<T>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
}

fun Modifier.slateSpringPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.93f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = SlateMotion.microTapSpec(),
        label = "slatePressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

val LocalImmersiveFullscreen = compositionLocalOf { false }

@Composable
fun EnforceImmersiveStickyIfFullscreen(enabled: Boolean) {
    val active = enabled || LocalImmersiveFullscreen.current
    val view = LocalView.current
    if (!active || view.isInEditMode) return
    val applyImmersiveToWindow: (android.view.Window?, android.view.View) -> Unit = { targetWindow, targetView ->
        if (targetWindow != null) {
            WindowCompat.setDecorFitsSystemWindows(targetWindow, false)
            WindowInsetsControllerCompat(targetWindow, targetView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
    }
    val applyImmersive: () -> Unit = {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        val activityWindow = (view.context as? Activity)?.window
        applyImmersiveToWindow(dialogWindow, view)
        applyImmersiveToWindow(activityWindow, activityWindow?.decorView ?: view)
    }
    SideEffect { applyImmersive() }
    DisposableEffect(view, active) {
        applyImmersive()
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        val dialogDecor = dialogWindow?.decorView
        if (dialogDecor != null) {
            ViewCompat.setOnApplyWindowInsetsListener(dialogDecor) { v, insets ->
                if (insets.isVisible(WindowInsetsCompat.Type.systemBars())) {
                    WindowInsetsControllerCompat(dialogWindow, v).apply {
                        hide(WindowInsetsCompat.Type.systemBars())
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    }
                }
                ViewCompat.onApplyWindowInsets(v, insets)
            }
        }
        onDispose {
            val activityWindow = (view.context as? Activity)?.window
            activityWindow?.let { win ->
                win.decorView.post {
                    WindowInsetsControllerCompat(win, win.decorView).apply {
                        hide(WindowInsetsCompat.Type.systemBars())
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    }
                }
            }
        }
    }
}

@Composable
fun SlateAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape? = null,
    containerColor: Color? = null,
    iconContentColor: Color? = null,
    titleContentColor: Color? = null,
    textContentColor: Color? = null,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties()
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    EnforceImmersiveStickyIfFullscreen(LocalImmersiveFullscreen.current)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape ?: RoundedCornerShape(designSpec.popupRadiusDp),
        containerColor = containerColor ?: slateTheme.solidPopupBg,
        iconContentColor = iconContentColor ?: slateTheme.accent,
        titleContentColor = titleContentColor ?: slateTheme.text,
        textContentColor = textContentColor ?: slateTheme.muted,
        tonalElevation = tonalElevation,
        properties = properties
    )
}

@Composable
fun SlateDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopEnd,
    offset: IntOffset = IntOffset(0, 0),
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return
    val effectiveFullscreen = isFullscreen || LocalImmersiveFullscreen.current
    EnforceImmersiveStickyIfFullscreen(effectiveFullscreen)
    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            clippingEnabled = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(designSpec.popupRadiusDp.coerceAtMost(20.dp)),
            color = containerColor ?: slateTheme.solidPopupBg,
            contentColor = slateTheme.text,
            border = BorderStroke(designSpec.cardBorderWidthDp, slateTheme.dockBorder),
            shadowElevation = designSpec.popupElevationDp,
            modifier = modifier
                .width(IntrinsicSize.Max)
                .widthIn(min = 152.dp, max = 320.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                content = content
            )
        }
    }
}

fun buildDynamicColorScheme(
    preset: SlateThemePreset,
    isDark: Boolean,
    highContrast: Boolean,
    surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
    glassOpacity: Float = 0.84f
): ColorScheme {
    if (highContrast) return HighContrastDarkScheme
    val resolved = resolveSlateTheme(
        preset = preset,
        isDark = isDark,
        highContrast = false,
        surfaceStyle = surfaceStyle,
        glassOpacity = glassOpacity
    )
    val p = resolved.palette

    val primaryInt = p.accent
    val secondaryInt = p.secondary
    val tertiaryInt = ColorUtils.blendARGB(primaryInt, secondaryInt, 0.5f)
    val bgInt = p.bgBase

    val primaryContainer = Color(ColorUtils.blendARGB(bgInt, primaryInt, if (isDark) 0.28f else 0.16f))
    val onPrimaryContainer = if (isDark) {
        Color(ColorUtils.blendARGB(primaryInt, android.graphics.Color.WHITE, 0.78f))
    } else {
        Color(ColorUtils.blendARGB(primaryInt, android.graphics.Color.BLACK, 0.45f))
    }
    val secondaryContainer = Color(ColorUtils.blendARGB(bgInt, secondaryInt, if (isDark) 0.28f else 0.16f))
    val onSecondaryContainer = if (isDark) {
        Color(ColorUtils.blendARGB(secondaryInt, android.graphics.Color.WHITE, 0.78f))
    } else {
        Color(ColorUtils.blendARGB(secondaryInt, android.graphics.Color.BLACK, 0.45f))
    }
    val tertiaryContainer = Color(ColorUtils.blendARGB(bgInt, tertiaryInt, if (isDark) 0.25f else 0.15f))
    val onTertiaryContainer = if (isDark) {
        Color(ColorUtils.blendARGB(tertiaryInt, android.graphics.Color.WHITE, 0.78f))
    } else {
        Color(ColorUtils.blendARGB(tertiaryInt, android.graphics.Color.BLACK, 0.45f))
    }

    val solidSurf = resolved.solidSurface
    val solidSurf2 = resolved.solidSurface2
    val solidPopup = resolved.solidPopupBg
    val lowest = compositeOver(p.surface, 0.92f, bgInt)
    val highest = Color(ColorUtils.blendARGB(solidSurf2.toArgb(), primaryInt, if (isDark) 0.12f else 0.08f))
    val dim = Color(ColorUtils.blendARGB(bgInt, android.graphics.Color.BLACK, if (isDark) 0.25f else 0.08f))

    return if (!isDark) {
        lightColorScheme(
            primary = resolved.accent,
            onPrimary = resolved.accentFg,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = resolved.secondary,
            onSecondary = resolved.secondaryFg,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = Color(tertiaryInt),
            onTertiary = Color.White,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = resolved.bgBase,
            onBackground = resolved.text,
            surface = solidSurf,
            onSurface = resolved.text,
            surfaceDim = dim,
            surfaceBright = solidSurf,
            surfaceContainerLowest = lowest,
            surfaceContainerLow = solidSurf,
            surfaceContainer = solidSurf2,
            surfaceContainerHigh = solidPopup,
            surfaceContainerHighest = highest,
            surfaceVariant = solidSurf2,
            onSurfaceVariant = resolved.muted,
            outline = resolved.border,
            outlineVariant = resolved.border.copy(alpha = (p.borderAlpha * 0.75f).coerceIn(0.18f, 1f))
        )
    } else {
        darkColorScheme(
            primary = resolved.accent,
            onPrimary = resolved.accentFg,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = resolved.secondary,
            onSecondary = resolved.secondaryFg,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = Color(tertiaryInt),
            onTertiary = Color.White,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = resolved.bgBase,
            onBackground = resolved.text,
            surface = solidSurf,
            onSurface = resolved.text,
            surfaceDim = dim,
            surfaceBright = highest,
            surfaceContainerLowest = resolved.bgBase,
            surfaceContainerLow = solidSurf,
            surfaceContainer = solidSurf2,
            surfaceContainerHigh = solidPopup,
            surfaceContainerHighest = highest,
            surfaceVariant = solidSurf2,
            onSurfaceVariant = resolved.muted,
            outline = resolved.border,
            outlineVariant = resolved.border.copy(alpha = (p.borderAlpha * 0.75f).coerceIn(0.18f, 1f))
        )
    }
}

private val HighContrastDarkScheme = darkColorScheme(
    primary = HighContrastYellow,
    onPrimary = HighContrastBlack,
    primaryContainer = Color(0xFF332D00),
    onPrimaryContainer = HighContrastYellow,
    secondary = HighContrastCyan,
    onSecondary = HighContrastBlack,
    background = HighContrastBlack,
    onBackground = HighContrastWhite,
    surface = Color(0xFF0C0C0C),
    onSurface = HighContrastWhite,
    surfaceDim = HighContrastBlack,
    surfaceBright = Color(0xFF1E1E1E),
    surfaceContainerLowest = HighContrastBlack,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF161616),
    surfaceContainerHighest = Color(0xFF1E1E1E),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = HighContrastWhite,
    outline = HighContrastWhite,
    outlineVariant = Color(0xFF444444)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    innerPadding: Dp = 16.dp,
    containerColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val resolvedContainer = if (containerColor != Color.Unspecified) containerColor else slateTheme.surface
    val resolvedBorder = if (borderColor != Color.Unspecified) borderColor else slateTheme.border
    val shape = RoundedCornerShape(designSpec.cardRadiusDp)

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = resolvedContainer,
            contentColor = slateTheme.text,
            border = BorderStroke(designSpec.cardBorderWidthDp, resolvedBorder),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(innerPadding),
                content = content
            )
        }
    } else {
        Surface(
            shape = shape,
            color = resolvedContainer,
            contentColor = slateTheme.text,
            border = BorderStroke(designSpec.cardBorderWidthDp, resolvedBorder),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(innerPadding),
                content = content
            )
        }
    }
}

@Composable
fun SlateToggleChip(
    checked: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val accent = slateTheme.accent
    val bgColor = when {
        !enabled -> slateTheme.surface2.copy(alpha = 0.45f)
        checked -> slateTheme.dockActiveBg
        else -> slateTheme.surface2
    }
    val fgColor = when {
        !enabled -> slateTheme.muted.copy(alpha = 0.45f)
        checked -> accent
        else -> slateTheme.text
    }
    val borderColor = when {
        !enabled -> slateTheme.border.copy(alpha = 0.4f)
        checked -> accent
        else -> slateTheme.border
    }
    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = RoundedCornerShape(designSpec.smallRadiusDp.coerceAtLeast(6.dp)),
        color = bgColor,
        border = BorderStroke(if (checked) 1.5.dp else designSpec.cardBorderWidthDp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (checked) accent else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = slateTheme.accentFg,
                        modifier = Modifier.size(11.dp)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, slateTheme.border),
                        modifier = Modifier.size(15.dp)
                    ) {}
                }
            }
            if (leadingContent != null) {
                leadingContent()
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NotePdfTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    slateTheme: SlateThemePreset = PresetSlateThemes.first(),
    highContrast: Boolean = false,
    language: AppLanguage = AppLanguage.ENGLISH,
    fontScale: Float = 1.0f,
    uiScale: Float = 1.0f,
    iconPack: SlateIconPack = SlateIconPack.MODERN_DUOTONE,
    toolIconStyle: SlateToolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
    uiFont: SlateUiFont = SlateUiFont.SYSTEM_BENGALI,
    surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
    bgPattern: SlateBgPattern = SlateBgPattern.NONE,
    dockStyle: SlateDockStyle = SlateDockStyle.FLOATING_PILL,
    soundHaptic: SlateSoundHapticProfile = SlateSoundHapticProfile.CRISP_TAP,
    dynamicMaterialYou: Boolean = false,
    cornerRadiusScale: Float = 1.0f,
    glassOpacity: Float = 0.84f,
    customWallpaperPath: String? = null,
    wallpaperDimAlpha: Float = 0.45f,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val view = LocalView.current
    val context = LocalContext.current

    val effectivePreset = remember(slateTheme, dynamicMaterialYou, isDark) {
        if (dynamicMaterialYou && !view.isInEditMode) {
            MaterialYouThemeHelper.applyDynamicColors(context, slateTheme)
        } else {
            slateTheme
        }
    }

    val resolvedSlateTheme = resolveSlateTheme(
        preset = effectivePreset,
        isDark = isDark,
        highContrast = highContrast,
        surfaceStyle = surfaceStyle,
        glassOpacity = glassOpacity
    )

    val colorScheme = buildDynamicColorScheme(
        preset = effectivePreset,
        isDark = isDark,
        highContrast = highContrast,
        surfaceStyle = surfaceStyle,
        glassOpacity = glassOpacity
    )

    val designSpec = designThemeSpecFor(
        preset = effectivePreset,
        cornerScale = cornerRadiusScale,
        dockStyle = dockStyle,
        surfaceStyle = surfaceStyle
    )
    val dynamicShapes = Shapes(
        small = RoundedCornerShape(designSpec.smallRadiusDp),
        medium = RoundedCornerShape(designSpec.cardRadiusDp),
        large = RoundedCornerShape((designSpec.popupRadiusDp + 4.dp))
    )

    val customizationSpec = ThemeCustomizationSpec(
        iconPack = iconPack,
        toolIconStyle = toolIconStyle,
        uiFont = uiFont,
        surfaceStyle = surfaceStyle,
        bgPattern = bgPattern,
        dockStyle = dockStyle,
        soundHaptic = soundHaptic,
        cornerScale = cornerRadiusScale,
        glassOpacity = glassOpacity,
        customWallpaperPath = customWallpaperPath,
        wallpaperDimAlpha = wallpaperDimAlpha
    )

    val primaryArgb = resolvedSlateTheme.accent.toArgb()
    LaunchedEffect(effectivePreset.id, isDark, highContrast, primaryArgb) {
        if (!view.isInEditMode) {
            runCatching {
                context.getSharedPreferences(SettingsRepository.OVERLAY_PREFS_NAME, android.content.Context.MODE_PRIVATE)
                    .edit()
                    .putInt("theme_accent_argb", primaryArgb)
                    .putString("theme_preset_id", effectivePreset.id)
                    .putBoolean("theme_is_dark", isDark)
                    .putBoolean("theme_high_contrast", highContrast)
                    .apply()
            }
        }
    }
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                val lightIcons = !highContrast && !isDark
                controller.isAppearanceLightStatusBars = lightIcons
                controller.isAppearanceLightNavigationBars = lightIcons
            }
        }
    }

    val baseDensity = LocalDensity.current
    val clampedUiScale = uiScale.coerceIn(0.85f, 1.25f)
    val scaledDensity = Density(
        density = baseDensity.density * clampedUiScale,
        fontScale = baseDensity.fontScale
    )

    val resolvedStrings = if (language == AppLanguage.BANGLA) BanglaStrings else EnglishStrings

    CompositionLocalProvider(
        LocalAppStrings provides resolvedStrings,
        LocalDensity provides scaledDensity,
        LocalDesignTheme provides designSpec,
        LocalSlateTheme provides resolvedSlateTheme,
        LocalThemeCustomization provides customizationSpec,
        LocalContentColor provides resolvedSlateTheme.text
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildNotePdfTypography(fontScale, headingMono = effectivePreset.headingMono, uiFont = uiFont),
            shapes = dynamicShapes
        ) {
            CompositionLocalProvider(LocalContentColor provides resolvedSlateTheme.text) {
                content()
            }
        }
    }
}
