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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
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
import androidx.compose.ui.window.Dialog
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateBorderStyle
import com.example.data.preferences.SlateButtonStyle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateFolderStyle
import com.example.data.preferences.SlateIconFrameShape
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateIconSlot
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateToolSelectionRing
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
    val wallpaperDimAlpha: Float = 0.45f,
    val buttonStyle: SlateButtonStyle = SlateButtonStyle.FROSTED_GLASS,
    val borderStyle: SlateBorderStyle = SlateBorderStyle.HAIRLINE,
    val iconFrameShape: SlateIconFrameShape = SlateIconFrameShape.AUTO_PACK,
    val folderStyle: SlateFolderStyle = SlateFolderStyle.CLASSIC_TAB,
    val blurIntensity: Float = 0.35f,
    val borderWidthScale: Float = 1.0f,
    val iconOverrides: Map<SlateIconSlot, String> = emptyMap(),
    val toolSelectionRing: SlateToolSelectionRing = SlateToolSelectionRing.SOLID_PILL,
    val toolIconOverrides: Map<EditorToolbarIconSlot, String> = emptyMap()
)

val LocalThemeCustomization = staticCompositionLocalOf { ThemeCustomizationSpec() }

fun designThemeSpecFor(
    preset: SlateThemePreset,
    cornerScale: Float = 1.0f,
    dockStyle: SlateDockStyle = SlateDockStyle.FLOATING_PILL,
    surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
    borderStyle: SlateBorderStyle = SlateBorderStyle.HAIRLINE,
    borderWidthScale: Float = 1.0f
): DesignThemeSpec {
    val scale = cornerScale.coerceIn(0.4f, 1.6f)
    val bScale = borderWidthScale.coerceIn(0.5f, 2.5f)
    val cardR = (preset.radii.cardDp * scale).coerceIn(4f, 28f)
    val btnR = (preset.radii.btnDp * scale).coerceIn(3f, 22f)
    val fabR = (preset.radii.fabDp * scale).coerceIn(6f, 30f)
    val baseDockR = when (dockStyle) {
        SlateDockStyle.FLOATING_PILL -> (preset.radii.dockDp * scale).coerceIn(14f, 32f)
        SlateDockStyle.SLIM_RAIL -> (preset.radii.dockDp * 0.72f * scale).coerceIn(8f, 20f)
        SlateDockStyle.CLASSIC_BAR -> (8f * scale).coerceIn(4f, 14f)
    }
    val pillR = (preset.radii.pillDp * if (preset.radii.pillDp >= 900f) 1f else scale).coerceAtMost(999f)
    val baseBorder = when (surfaceStyle) {
        SlateSurfaceStyle.NEON_BORDER -> 1.5f
        SlateSurfaceStyle.AMOLED_PURE -> 1.1f
        else -> 1.0f
    }
    val borderWidth = when (borderStyle) {
        SlateBorderStyle.BORDERLESS_SHADOW -> 0.dp
        SlateBorderStyle.BOLD_FRAME -> (2.0f * bScale).dp
        SlateBorderStyle.DOUBLE_FRAME -> (1.7f * bScale).dp
        SlateBorderStyle.NEON_GLOW_RIM -> (1.6f * bScale).dp
        SlateBorderStyle.LEFT_ACCENT_BAR -> (1.1f * bScale).dp
        SlateBorderStyle.DASHED_SKETCH -> (1.2f * bScale).dp
        SlateBorderStyle.HAIRLINE -> (baseBorder * bScale).dp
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
        cardElevationDp = when {
            borderStyle == SlateBorderStyle.BORDERLESS_SHADOW -> 4.dp
            surfaceStyle == SlateSurfaceStyle.AMOLED_PURE -> 0.dp
            else -> 1.dp
        },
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
    val popupBg: Color,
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
            popupBg = Color(0xFF121212),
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
            popupBg = purePopup,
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
    val popupBg = if (surfaceStyle == SlateSurfaceStyle.SOLID_CRISP) {
        solidPopupBg
    } else {
        Color(p.dockBg).copy(alpha = (dockAlpha + 0.04f).coerceIn(0.68f, 0.96f))
    }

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
        popupBg = popupBg,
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
        // Atmospheric Soft Blur Mist Overlay driven by blurIntensity (only behind UI)
        val mistAlpha = (custom.blurIntensity * 0.22f).coerceIn(0f, 0.24f)
        if (mistAlpha > 0.01f && custom.surfaceStyle != SlateSurfaceStyle.AMOLED_PURE) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(slateTheme.accent.copy(alpha = mistAlpha), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.16f),
                    radius = max(w, h) * 0.55f
                ),
                radius = max(w, h) * 0.55f,
                center = Offset(w * 0.18f, h * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(slateTheme.secondary.copy(alpha = mistAlpha * 0.85f), Color.Transparent),
                    center = Offset(w * 0.84f, h * 0.82f),
                    radius = max(w, h) * 0.52f
                ),
                radius = max(w, h) * 0.52f,
                center = Offset(w * 0.84f, h * 0.82f)
            )
        }
    }
}

fun resolveIconContainerShape(
    custom: ThemeCustomizationSpec,
    defaultRadiusDp: Dp = 8.dp
): Shape {
    return when (custom.iconFrameShape) {
        SlateIconFrameShape.SQUIRCLE -> RoundedCornerShape(defaultRadiusDp.coerceAtLeast(8.dp))
        SlateIconFrameShape.CIRCLE -> CircleShape
        SlateIconFrameShape.CUT_CORNER -> CutCornerShape(6.dp)
        SlateIconFrameShape.NO_FRAME -> RoundedCornerShape(defaultRadiusDp)
        SlateIconFrameShape.AUTO_PACK -> when (custom.iconPack) {
            SlateIconPack.MODERN_DUOTONE, SlateIconPack.NEON_GLOW -> CircleShape
            SlateIconPack.SOFT_CLAY -> RoundedCornerShape(9.dp)
            else -> RoundedCornerShape(defaultRadiusDp)
        }
    }
}

fun Modifier.slateStyledSurface(
    shape: Shape,
    baseColor: Color,
    accentColor: Color,
    isAccentFilled: Boolean = false,
    isPopupOrDock: Boolean = false
): Modifier = composed {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val blurFrac = custom.blurIntensity.coerceIn(0f, 1f)
    val style = custom.buttonStyle
    val effectiveBase = if (custom.surfaceStyle == SlateSurfaceStyle.SOLID_CRISP) {
        Color(ColorUtils.compositeColors(baseColor.copy(alpha = 0.98f).toArgb(), slateTheme.bgBase.toArgb()))
    } else if (custom.surfaceStyle == SlateSurfaceStyle.AMOLED_PURE && slateTheme.isDark && isPopupOrDock) {
        Color(0xFF0A0C12)
    } else {
        baseColor
    }

    val bgModifier = when (style) {
        SlateButtonStyle.FROSTED_GLASS -> {
            val topHighlight = if (slateTheme.isDark) Color.White.copy(alpha = 0.09f + blurFrac * 0.08f)
            else Color.White.copy(alpha = 0.28f + blurFrac * 0.16f)
            val tintBase = if (isAccentFilled) {
                accentColor.copy(alpha = (0.88f - blurFrac * 0.12f).coerceIn(0.68f, 0.95f))
            } else if (isPopupOrDock) {
                effectiveBase.copy(
                    alpha = (if (slateTheme.isDark) 0.88f else 0.92f - blurFrac * 0.14f).coerceIn(0.72f, 0.96f)
                )
            } else {
                effectiveBase.copy(alpha = (0.86f - blurFrac * 0.22f).coerceIn(0.55f, 0.94f))
            }
            this
                .clip(shape)
                .background(tintBase, shape)
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topHighlight, Color.Transparent, accentColor.copy(alpha = 0.06f))
                        )
                    )
                }
        }
        SlateButtonStyle.BLUR_ACRYLIC -> {
            val mistAlpha = 0.14f + blurFrac * 0.22f
            val baseAlpha = if (isPopupOrDock) {
                (0.84f - blurFrac * 0.14f).coerceIn(0.66f, 0.92f)
            } else {
                (0.76f - blurFrac * 0.22f).coerceIn(0.46f, 0.86f)
            }
            val fillCol = if (isAccentFilled) accentColor.copy(alpha = (0.82f - blurFrac * 0.12f).coerceIn(0.64f, 0.92f))
            else effectiveBase.copy(alpha = baseAlpha)
            this
                .clip(shape)
                .background(fillCol, shape)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (slateTheme.isDark) Color.White else accentColor).copy(alpha = mistAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.2f, size.height * 0.15f),
                            radius = size.maxDimension * 0.9f
                        )
                    )
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (slateTheme.isDark) 0.08f else 0.22f),
                                Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                }
        }
        SlateButtonStyle.CRISP_SOLID -> {
            val solidColor = if (isAccentFilled) {
                accentColor
            } else {
                Color(ColorUtils.compositeColors(effectiveBase.copy(alpha = 0.98f).toArgb(), slateTheme.bgBase.toArgb()))
            }
            this
                .clip(shape)
                .background(solidColor, shape)
        }
        SlateButtonStyle.SOFT_GRADIENT -> {
            val startCol = if (isAccentFilled) accentColor else slateTheme.solidSurface2
            val endCol = if (isAccentFilled) slateTheme.secondary else Color(
                ColorUtils.blendARGB(
                    ColorUtils.compositeColors(effectiveBase.copy(alpha = 0.96f).toArgb(), slateTheme.bgBase.toArgb()),
                    accentColor.toArgb(),
                    0.18f
                )
            )
            this
                .clip(shape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(startCol, endCol)
                    ),
                    shape = shape
                )
        }
        SlateButtonStyle.SOFT_CLAY -> {
            val clayFill = if (isAccentFilled) accentColor else slateTheme.solidSurface2
            this
                .clip(shape)
                .background(clayFill, shape)
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (slateTheme.isDark) 0.11f else 0.36f),
                                Color.Transparent,
                                Color.Black.copy(alpha = if (slateTheme.isDark) 0.25f else 0.08f)
                            )
                        )
                    )
                }
        }
        SlateButtonStyle.NEON_CORE -> {
            val darkCore = if (isAccentFilled) Color(
                ColorUtils.blendARGB(slateTheme.bgBase.toArgb(), accentColor.toArgb(), 0.36f)
            ) else effectiveBase.copy(alpha = if (isPopupOrDock) 0.94f else 0.88f)
            this
                .clip(shape)
                .background(darkCore, shape)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = if (isPopupOrDock) 0.20f else 0.16f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.maxDimension * 0.85f
                        )
                    )
                }
        }
        SlateButtonStyle.OUTLINE_GHOST -> {
            val ghostFill = when {
                isAccentFilled -> accentColor.copy(alpha = 0.16f)
                isPopupOrDock -> slateTheme.bgBase.copy(alpha = if (slateTheme.isDark) 0.82f else 0.88f)
                else -> Color.Transparent
            }
            this
                .clip(shape)
                .background(ghostFill, shape)
        }
    }
    bgModifier
}

fun Modifier.slateBorderEffect(
    cornerRadiusDp: Dp,
    borderColor: Color,
    glowColor: Color,
    isHighlighted: Boolean = false
): Modifier = composed {
    val custom = LocalThemeCustomization.current
    val designSpec = LocalDesignTheme.current
    val density = LocalDensity.current
    val style = custom.borderStyle
    val bScale = custom.borderWidthScale.coerceIn(0.5f, 2.5f)
    val effectiveStrokeDp = if (isHighlighted) {
        (designSpec.cardBorderWidthDp.value.coerceAtLeast(1.3f) * 1.25f).dp
    } else {
        designSpec.cardBorderWidthDp
    }

    when (style) {
        SlateBorderStyle.BORDERLESS_SHADOW -> {
            if (isHighlighted) {
                this.border(1.4.dp, glowColor, RoundedCornerShape(cornerRadiusDp))
            } else {
                this
            }
        }
        SlateBorderStyle.HAIRLINE, SlateBorderStyle.BOLD_FRAME -> {
            this.border(
                width = effectiveStrokeDp.coerceAtLeast(0.75.dp),
                color = if (isHighlighted) glowColor else borderColor,
                shape = RoundedCornerShape(cornerRadiusDp)
            )
        }
        SlateBorderStyle.NEON_GLOW_RIM -> {
            val strokePx = with(density) { effectiveStrokeDp.coerceAtLeast(1.2.dp).toPx() }
            val rPx = with(density) { cornerRadiusDp.toPx() }
            val haloAlpha = if (isHighlighted) 0.42f else 0.24f
            this
                .drawBehind {
                    drawRoundRect(
                        color = glowColor.copy(alpha = haloAlpha),
                        cornerRadius = CornerRadius(rPx, rPx),
                        style = Stroke(width = strokePx * 3.2f)
                    )
                }
                .border(
                    width = effectiveStrokeDp.coerceAtLeast(1.2.dp),
                    color = if (isHighlighted) glowColor else glowColor.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(cornerRadiusDp)
                )
        }
        SlateBorderStyle.DASHED_SKETCH -> {
            val strokePx = with(density) { (1.25f * bScale).dp.toPx() }
            val dashPx = with(density) { 6.dp.toPx() }
            val gapPx = with(density) { 4.dp.toPx() }
            val rPx = with(density) { cornerRadiusDp.toPx() }
            val col = if (isHighlighted) glowColor else borderColor
            this.drawBehind {
                drawRoundRect(
                    color = col,
                    cornerRadius = CornerRadius(rPx, rPx),
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx))
                    )
                )
            }
        }
        SlateBorderStyle.DOUBLE_FRAME -> {
            val outerCol = if (isHighlighted) glowColor else borderColor
            val insetPx = with(density) { (3.2f * bScale).dp.toPx() }
            val strokePx = with(density) { (1.0f * bScale).dp.toPx() }
            val rPx = with(density) { cornerRadiusDp.toPx() }
            val innerRPx = (rPx - insetPx).coerceAtLeast(2f)
            this
                .border(
                    width = (1.3f * bScale).dp,
                    color = outerCol,
                    shape = RoundedCornerShape(cornerRadiusDp)
                )
                .drawBehind {
                    if (size.width > insetPx * 3f && size.height > insetPx * 3f) {
                        drawRoundRect(
                            color = glowColor.copy(alpha = if (isHighlighted) 0.55f else 0.30f),
                            topLeft = Offset(insetPx, insetPx),
                            size = Size(size.width - insetPx * 2f, size.height - insetPx * 2f),
                            cornerRadius = CornerRadius(innerRPx, innerRPx),
                            style = Stroke(width = strokePx)
                        )
                    }
                }
        }
        SlateBorderStyle.LEFT_ACCENT_BAR -> {
            val barWidthPx = with(density) { (3.6f * bScale).dp.toPx() }
            this
                .border(
                    width = (0.85f * bScale).dp,
                    color = if (isHighlighted) glowColor else borderColor.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(cornerRadiusDp)
                )
                .drawBehind {
                    drawRoundRect(
                        color = glowColor,
                        topLeft = Offset(0f, size.height * 0.14f),
                        size = Size(barWidthPx, size.height * 0.72f),
                        cornerRadius = CornerRadius(barWidthPx * 0.5f, barWidthPx * 0.5f)
                    )
                }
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
    selected: Boolean = false,
    slot: SlateIconSlot? = null
) {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val pack = custom.iconPack
    val accent = accentOverride ?: slateTheme.accent
    val resolvedSlot = slot ?: IconSampleCatalog.inferSlotFor(imageVector)
    val resolvedVector = if (resolvedSlot != null) {
        IconSampleCatalog.resolveSlotVector(
            slot = resolvedSlot,
            overrides = custom.iconOverrides,
            fallback = imageVector
        )
    } else {
        imageVector
    }
    val iconShape = resolveIconContainerShape(custom, defaultRadiusDp = 8.dp)
    val noFrame = custom.iconFrameShape == SlateIconFrameShape.NO_FRAME
    val glassAlphaBoost = if (custom.buttonStyle == SlateButtonStyle.BLUR_ACRYLIC || custom.buttonStyle == SlateButtonStyle.FROSTED_GLASS) {
        (0.12f + custom.blurIntensity * 0.14f).coerceIn(0.12f, 0.28f)
    } else 0.15f

    val boxModifier = modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
    when (pack) {
        SlateIconPack.MINIMAL_LINE -> {
            Icon(
                imageVector = resolvedVector,
                contentDescription = contentDescription,
                tint = tint.copy(alpha = if (selected) 1f else 0.88f),
                modifier = modifier
            )
        }
        SlateIconPack.MODERN_DUOTONE -> {
            Box(contentAlignment = Alignment.Center, modifier = boxModifier) {
                if (selected && !noFrame) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(iconShape)
                            .background(accent.copy(alpha = glassAlphaBoost))
                    )
                }
                Icon(
                    imageVector = resolvedVector,
                    contentDescription = contentDescription,
                    tint = if (selected) accent else tint,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        SlateIconPack.FILLED_SOLID -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = if (noFrame && !selected) {
                    boxModifier
                } else {
                    boxModifier
                        .clip(iconShape)
                        .background(if (selected) accent else accent.copy(alpha = glassAlphaBoost))
                        .padding(3.dp)
                }
            ) {
                Icon(
                    imageVector = resolvedVector,
                    contentDescription = contentDescription,
                    tint = if (selected && !noFrame) slateTheme.accentFg else accent,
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
                    imageVector = resolvedVector,
                    contentDescription = contentDescription,
                    tint = if (selected) accent else tint,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        SlateIconPack.SOFT_CLAY -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = if (noFrame && !selected) {
                    boxModifier
                } else {
                    boxModifier
                        .clip(iconShape)
                        .background(if (selected) accent.copy(alpha = 0.22f) else slateTheme.surface2.copy(alpha = 0.78f))
                        .border(
                            width = (0.8f * custom.borderWidthScale.coerceIn(0.5f, 2f)).dp,
                            color = if (selected) accent else slateTheme.border.copy(alpha = 0.55f),
                            shape = iconShape
                        )
                        .padding(3.dp)
                }
            ) {
                Icon(
                    imageVector = resolvedVector,
                    contentDescription = contentDescription,
                    tint = if (selected) accent else tint,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        SlateIconPack.SKETCH_INK -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = if (noFrame && !selected) {
                    boxModifier
                } else {
                    boxModifier.drawBehind {
                        drawRoundRect(
                            color = if (selected) accent else slateTheme.muted.copy(alpha = 0.35f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(
                                width = (1f * custom.borderWidthScale.coerceIn(0.5f, 2f)).dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                            )
                        )
                    }.padding(2.dp)
                }
            ) {
                Icon(
                    imageVector = resolvedVector,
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

@OptIn(ExperimentalLayoutApi::class)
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
    val resolvedRadius = designSpec.popupRadiusDp
    val resolvedShape = shape ?: RoundedCornerShape(resolvedRadius)
    val resolvedBase = containerColor ?: slateTheme.popupBg
    EnforceImmersiveStickyIfFullscreen(LocalImmersiveFullscreen.current)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        EnforceImmersiveStickyIfFullscreen(LocalImmersiveFullscreen.current)
        Surface(
            shape = resolvedShape,
            color = Color.Transparent,
            contentColor = textContentColor ?: slateTheme.muted,
            tonalElevation = tonalElevation,
            shadowElevation = designSpec.popupElevationDp,
            modifier = modifier
                .widthIn(min = 280.dp, max = 520.dp)
                .slateStyledSurface(
                    shape = resolvedShape,
                    baseColor = resolvedBase,
                    accentColor = slateTheme.accent,
                    isAccentFilled = false,
                    isPopupOrDock = true
                )
                .slateBorderEffect(
                    cornerRadiusDp = resolvedRadius,
                    borderColor = slateTheme.dockBorder,
                    glowColor = slateTheme.accent
                )
        ) {
            Column(
                modifier = Modifier.padding(22.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalContentColor provides (iconContentColor ?: slateTheme.accent)) {
                            icon()
                        }
                    }
                }
                if (title != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (text != null) 12.dp else 18.dp),
                        contentAlignment = if (icon != null) Alignment.Center else Alignment.CenterStart
                    ) {
                        CompositionLocalProvider(LocalContentColor provides (titleContentColor ?: slateTheme.text)) {
                            ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                                title()
                            }
                        }
                    }
                }
                if (text != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(bottom = 20.dp)
                    ) {
                        CompositionLocalProvider(LocalContentColor provides (textContentColor ?: slateTheme.muted)) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                text()
                            }
                        }
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompositionLocalProvider(LocalContentColor provides slateTheme.accent) {
                        if (dismissButton != null) {
                            dismissButton()
                        }
                        confirmButton()
                    }
                }
            }
        }
    }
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
        val popupRadius = designSpec.popupRadiusDp.coerceAtMost(20.dp)
        val popupShape = RoundedCornerShape(popupRadius)
        Surface(
            shape = popupShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = designSpec.popupElevationDp,
            modifier = modifier
                .width(IntrinsicSize.Max)
                .widthIn(min = 152.dp, max = 320.dp)
                .slateStyledSurface(
                    shape = popupShape,
                    baseColor = containerColor ?: slateTheme.popupBg,
                    accentColor = slateTheme.accent,
                    isAccentFilled = false,
                    isPopupOrDock = true
                )
                .slateBorderEffect(
                    cornerRadiusDp = popupRadius,
                    borderColor = slateTheme.dockBorder,
                    glowColor = slateTheme.accent
                )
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

@Composable
fun SlateNavigationBarScrim(
    modifier: Modifier = Modifier,
    scrimColor: Color? = null
) {
    val slateTheme = LocalSlateTheme.current
    val bgColor = scrimColor ?: slateTheme.solidDockBg
    val lineColor = slateTheme.dockBorder.copy(alpha = 0.40f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsBottomHeight(WindowInsets.navigationBars)
            .background(bgColor)
            .drawBehind {
                if (size.height > 1f) {
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
    )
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
    val custom = LocalThemeCustomization.current
    val resolvedContainer = if (containerColor != Color.Unspecified) containerColor else slateTheme.surface
    val resolvedBorder = if (borderColor != Color.Unspecified) borderColor else slateTheme.border
    val shape = RoundedCornerShape(designSpec.cardRadiusDp)
    val styledMod = modifier
        .slateStyledSurface(
            shape = shape,
            baseColor = resolvedContainer,
            accentColor = slateTheme.accent,
            isAccentFilled = false
        )
        .slateBorderEffect(
            cornerRadiusDp = designSpec.cardRadiusDp,
            borderColor = resolvedBorder,
            glowColor = slateTheme.accent,
            isHighlighted = borderColor == slateTheme.accent
        )

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            tonalElevation = 0.dp,
            shadowElevation = if (custom.borderStyle == SlateBorderStyle.BORDERLESS_SHADOW) 3.dp else 0.dp,
            modifier = styledMod
        ) {
            Column(
                modifier = Modifier.padding(innerPadding),
                content = content
            )
        }
    } else {
        Surface(
            shape = shape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            tonalElevation = 0.dp,
            shadowElevation = if (custom.borderStyle == SlateBorderStyle.BORDERLESS_SHADOW) 3.dp else 0.dp,
            modifier = styledMod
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
    val chipRadius = designSpec.smallRadiusDp.coerceAtLeast(6.dp)
    val chipShape = RoundedCornerShape(chipRadius)
    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = chipShape,
        color = Color.Transparent,
        modifier = modifier
            .slateStyledSurface(
                shape = chipShape,
                baseColor = bgColor,
                accentColor = accent,
                isAccentFilled = false
            )
            .slateBorderEffect(
                cornerRadiusDp = chipRadius,
                borderColor = borderColor,
                glowColor = accent,
                isHighlighted = checked && enabled
            )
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
    buttonStyle: SlateButtonStyle = SlateButtonStyle.FROSTED_GLASS,
    borderStyle: SlateBorderStyle = SlateBorderStyle.HAIRLINE,
    iconFrameShape: SlateIconFrameShape = SlateIconFrameShape.AUTO_PACK,
    folderStyle: SlateFolderStyle = SlateFolderStyle.CLASSIC_TAB,
    blurIntensity: Float = 0.35f,
    borderWidthScale: Float = 1.0f,
    iconOverrides: Map<SlateIconSlot, String> = emptyMap(),
    toolSelectionRing: SlateToolSelectionRing = SlateToolSelectionRing.SOLID_PILL,
    toolIconOverrides: Map<EditorToolbarIconSlot, String> = emptyMap(),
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
        surfaceStyle = surfaceStyle,
        borderStyle = borderStyle,
        borderWidthScale = borderWidthScale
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
        wallpaperDimAlpha = wallpaperDimAlpha,
        buttonStyle = buttonStyle,
        borderStyle = borderStyle,
        iconFrameShape = iconFrameShape,
        folderStyle = folderStyle,
        blurIntensity = blurIntensity.coerceIn(0f, 1f),
        borderWidthScale = borderWidthScale.coerceIn(0.5f, 2.5f),
        iconOverrides = iconOverrides,
        toolSelectionRing = toolSelectionRing,
        toolIconOverrides = toolIconOverrides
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
