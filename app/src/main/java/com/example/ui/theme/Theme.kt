package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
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
import androidx.compose.ui.unit.IntSize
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
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.data.preferences.MedAtlasThemes
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateBgType
import com.example.data.preferences.SlateBorderStyle
import com.example.data.preferences.SlateButtonShape
import com.example.data.preferences.SlateButtonStyle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateFolderStyle
import com.example.data.preferences.SlateIconFrameShape
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateIconSlot
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemePaletteColors
import com.example.data.preferences.SlateThemePreset
import com.example.data.preferences.SlateThemeRadii
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateToolSelectionRing
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.ThemeMode
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Shader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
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
    val surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
    val bgPattern: SlateBgPattern = SlateBgPattern.NONE,
    val dockStyle: SlateDockStyle = SlateDockStyle.SLIM_RAIL,
    val soundHaptic: SlateSoundHapticProfile = SlateSoundHapticProfile.CRISP_TAP,
    val cornerScale: Float = 1.0f,
    val glassOpacity: Float = 1.0f,
    val customWallpaperPath: String? = null,
    val wallpaperDimAlpha: Float = 0f,
    val buttonStyle: SlateButtonStyle = SlateButtonStyle.CRISP_SOLID,
    val buttonShape: SlateButtonShape = SlateButtonShape.SMOOTH_ROUND,
    val borderStyle: SlateBorderStyle = SlateBorderStyle.HAIRLINE,
    val iconFrameShape: SlateIconFrameShape = SlateIconFrameShape.SQUIRCLE,
    val folderStyle: SlateFolderStyle = SlateFolderStyle.CLASSIC_TAB,
    val blurIntensity: Float = 0f,
    val borderWidthScale: Float = 1.0f,
    val cardRadiusDp: Float = 16f,
    val btnRadiusDp: Float = 16f,
    val borderWidthDp: Float = 1f,
    val dockRadiusDp: Float = 16f,
    val glassBlurDp: Float = 0f,
    val iconOverrides: Map<SlateIconSlot, String> = emptyMap(),
    val toolSelectionRing: SlateToolSelectionRing = SlateToolSelectionRing.SOLID_PILL,
    val toolIconOverrides: Map<EditorToolbarIconSlot, String> = emptyMap()
)

val LocalThemeCustomization = staticCompositionLocalOf { ThemeCustomizationSpec() }

fun designThemeSpecFor(
    preset: SlateThemePreset,
    cornerScale: Float = 1.0f,
    dockStyle: SlateDockStyle = SlateDockStyle.SLIM_RAIL,
    surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
    borderStyle: SlateBorderStyle = SlateBorderStyle.HAIRLINE,
    borderWidthScale: Float = 1.0f,
    explicitCardRadiusDp: Float? = null,
    explicitBtnRadiusDp: Float? = null,
    explicitBorderWidthDp: Float? = null,
    explicitDockRadiusDp: Float? = null
): DesignThemeSpec {
    // MedAtlas হুবহু: সব radius 16px (pill ছাড়া), পুরনো slider/scale আর প্রভাব ফেলে না।
    // dockStyle (Abd-এর slim rail) যেমন আছে তেমনই থাকে।
    val normalized = MedAtlasThemes.normalize(preset)
    return DesignThemeSpec(
        themeId = normalized.id,
        cardRadiusDp = 16.dp,
        smallRadiusDp = 16.dp,
        popupRadiusDp = 16.dp,
        toolbarRadiusDp = 16.dp,
        fabRadiusDp = 16.dp,
        pillRadiusDp = 999.dp,
        cardBorderWidthDp = 1.dp,
        cardElevationDp = 0.dp,
        popupElevationDp = 0.dp,
        floatingBottomNav = dockStyle != SlateDockStyle.CLASSIC_BAR,
        useTonalCards = true,
        crispGridLines = false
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
    val accentStart: Color,
    val accentEnd: Color,
    val secondary: Color,
    val secondaryFg: Color,
    val radii: SlateThemeRadii,
    val headingMono: Boolean
) {
    /** Selected fill / deep button-এর theme gradient (g1 → g2, 160°)। */
    fun accentGradient(): Brush = Brush.linearGradient(
        colors = listOf(accentStart, accentEnd),
        start = Offset.Zero,
        end = Offset(120f, 220f)
    )
}

private fun compositeOver(fgInt: Int, fgAlpha: Float, bgInt: Int): Color {
    val overlay = Color(fgInt).copy(alpha = fgAlpha.coerceIn(0f, 1f)).toArgb()
    return Color(ColorUtils.compositeColors(overlay, bgInt))
}

fun resolveSlateTheme(
    preset: SlateThemePreset,
    isDark: Boolean,
    highContrast: Boolean,
    surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
    glassOpacity: Float = 1.0f
): ResolvedSlateTheme {
    // পুরনো ৮ preset-এর যেকোনোটা এলেও MedAtlas ৬ রঙের একটাই হবে; mode/dock ছোঁয়া হয় না।
    val preset = MedAtlasThemes.normalize(preset)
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
            accentStart = HighContrastYellow,
            accentEnd = HighContrastYellow,
            secondary = HighContrastCyan,
            secondaryFg = HighContrastBlack,
            radii = preset.radii,
            headingMono = preset.headingMono
        )
    }

    val p = if (isDark) preset.dark else preset.light

    // MedAtlas: surface/dock/popup সব solid, border hairline (dark-এ white 10%, light-এ hue 16%)।
    return ResolvedSlateTheme(
        preset = preset,
        isDark = isDark,
        highContrast = false,
        palette = p,
        bgBase = Color(p.bgBase),
        surface = Color(p.surface),
        solidSurface = Color(p.surface),
        surface2 = Color(p.surface2),
        solidSurface2 = Color(p.surface2),
        border = Color(p.border).copy(alpha = p.borderAlpha),
        dockBg = Color(p.dockBg),
        solidDockBg = Color(p.dockBg),
        dockBorder = Color(p.dockBorder).copy(alpha = p.dockBorderAlpha),
        dockActiveBg = Color(p.dockActiveBg).copy(alpha = p.dockActiveAlpha),
        popupBg = Color(p.surface),
        solidPopupBg = Color(p.surface),
        text = Color(p.text),
        muted = Color(p.muted),
        accent = Color(p.accent),
        accentFg = Color(p.accentFg),
        accentStart = Color(p.accent),
        accentEnd = Color(p.secondary),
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
    resolveSlateTheme(MedAtlasThemes.all.first(), isDark = true, highContrast = false)
}

val LocalDesignTheme = staticCompositionLocalOf {
    designThemeSpecFor(MedAtlasThemes.all.first())
}

fun Modifier.slateThemeBackground(overrideBgColor: Color? = null): Modifier = composed {
    val slateTheme = LocalSlateTheme.current
    this.drawBehind {
        if (overrideBgColor != null) {
            drawRect(color = overrideBgColor)
            return@drawBehind
        }
        val pal = slateTheme.palette
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            drawRect(color = slateTheme.bgBase)
            return@drawBehind
        }
        // MedAtlas: linear-gradient(160deg, bg2, bg) + খুব হালকা hue glow।
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(pal.linearTop ?: pal.bgBase), Color(pal.bgBase)),
                start = Offset.Zero,
                end = Offset(w * 0.35f, h)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(pal.glow1).copy(alpha = pal.glow1Alpha),
                    0.55f to Color(pal.glow1).copy(alpha = pal.glow1Alpha * 0.25f),
                    1.0f to Color.Transparent
                ),
                center = Offset(w * 0.20f, h * 0.15f),
                radius = max(w, h) * 0.60f
            ),
            radius = max(w, h) * 0.60f,
            center = Offset(w * 0.20f, h * 0.15f)
        )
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
            SlateIconPack.NEON_GLOW -> CircleShape
            SlateIconPack.SOFT_CLAY -> RoundedCornerShape(9.dp)
            else -> RoundedCornerShape(defaultRadiusDp)
        }
    }
}

fun resolveUiShape(
    buttonShape: SlateButtonShape = SlateButtonShape.SMOOTH_ROUND,
    radiusDp: Dp = 16.dp
): Shape {
    // MedAtlas: একটাই আকৃতি — rounded, radius যা দেওয়া (সাধারণত 16dp)।
    return RoundedCornerShape(radiusDp.coerceAtLeast(2.dp))
}

fun Modifier.slateStyledSurface(
    shape: Shape,
    baseColor: Color,
    accentColor: Color,
    isAccentFilled: Boolean = false,
    isPopupOrDock: Boolean = false
): Modifier = composed {
    val slateTheme = LocalSlateTheme.current
    // MedAtlas নিয়ম: accent-filled বা selected (dockActiveBg) = গভীর theme gradient;
    // বাকি সব solid surface। কোনো glass/neon/clay variant আর নেই।
    val isSelectedFill = baseColor == slateTheme.dockActiveBg
    if (isAccentFilled || isSelectedFill) {
        this.clip(shape).background(slateTheme.accentGradient(), shape)
    } else {
        val solid = if (baseColor.alpha < 0.99f) {
            Color(ColorUtils.compositeColors(baseColor.toArgb(), slateTheme.bgBase.toArgb()))
        } else {
            baseColor
        }
        this.clip(shape).background(solid, shape)
    }
}

fun Modifier.slateBorderEffect(
    cornerRadiusDp: Dp,
    borderColor: Color,
    glowColor: Color,
    isHighlighted: Boolean = false,
    buttonShape: SlateButtonShape? = null
): Modifier = composed {
    // MedAtlas: hairline border; selected হলে accent border একটু মোটা।
    val resolvedShape = RoundedCornerShape(cornerRadiusDp.coerceAtLeast(2.dp))
    if (isHighlighted) {
        this.border(width = 1.8.dp, color = glowColor, shape = resolvedShape)
    } else {
        this.border(width = 1.dp, color = borderColor, shape = resolvedShape)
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
    slot: SlateIconSlot? = null,
    sampleIdOverride: String? = null
) {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val pack = custom.iconPack
    val accent = accentOverride ?: slateTheme.accent
    val resolvedSlot = slot ?: IconSampleCatalog.inferSlotFor(imageVector)
    val effectiveOverrides = if (resolvedSlot != null && !sampleIdOverride.isNullOrBlank()) {
        custom.iconOverrides + (resolvedSlot to sampleIdOverride)
    } else {
        custom.iconOverrides
    }
    val resolvedDesign = resolvedSlot?.let {
        IconSampleCatalog.resolveSampleDesign(it, effectiveOverrides)
    }
    val resolvedVector = if (resolvedSlot != null) {
        IconSampleCatalog.resolveSlotVector(
            slot = resolvedSlot,
            overrides = effectiveOverrides,
            fallback = imageVector
        )
    } else {
        imageVector
    }
    val multiLayers = resolvedDesign?.layers.orEmpty()
    val iconShape = resolveIconContainerShape(custom, defaultRadiusDp = 8.dp)
    val noFrame = custom.iconFrameShape == SlateIconFrameShape.NO_FRAME
    val glassAlphaBoost = if (custom.buttonStyle == SlateButtonStyle.BLUR_ACRYLIC || custom.buttonStyle == SlateButtonStyle.FROSTED_GLASS) {
        (0.12f + custom.blurIntensity * 0.14f).coerceIn(0.12f, 0.28f)
    } else 0.15f

    val boxModifier = modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)

    @Composable
    fun RenderIconGlyph(
        monochromeFallbackTint: Color,
        surfaceBgForContrast: Color,
        glyphModifier: Modifier,
        forceMonochrome: Boolean = false
    ) {
        if (!forceMonochrome && multiLayers.isNotEmpty()) {
            Canvas(modifier = glyphModifier) {
                drawMultiColorLayers(
                    layers = multiLayers,
                    surfaceBg = surfaceBgForContrast,
                    isDark = slateTheme.isDark,
                    monochromeTint = null
                )
            }
        } else {
            Icon(
                imageVector = resolvedVector,
                contentDescription = contentDescription,
                tint = monochromeFallbackTint,
                modifier = glyphModifier
            )
        }
    }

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
                            .background(slateTheme.accentGradient())
                    )
                }
                RenderIconGlyph(
                    monochromeFallbackTint = if (selected && !noFrame) slateTheme.accentFg else if (selected) accent else tint,
                    surfaceBgForContrast = slateTheme.solidSurface,
                    glyphModifier = Modifier.matchParentSize()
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
                        .background(if (selected) slateTheme.accentGradient() else Brush.linearGradient(listOf(accent.copy(alpha = glassAlphaBoost), accent.copy(alpha = glassAlphaBoost))))
                        .padding(3.dp)
                }
            ) {
                val forceMono = selected && !noFrame
                RenderIconGlyph(
                    monochromeFallbackTint = if (forceMono) slateTheme.accentFg else accent,
                    surfaceBgForContrast = if (forceMono) accent else slateTheme.solidSurface,
                    glyphModifier = Modifier.matchParentSize(),
                    forceMonochrome = forceMono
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
                RenderIconGlyph(
                    monochromeFallbackTint = if (selected) accent else tint,
                    surfaceBgForContrast = slateTheme.solidSurface,
                    glyphModifier = Modifier.matchParentSize()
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
                RenderIconGlyph(
                    monochromeFallbackTint = if (selected) accent else tint,
                    surfaceBgForContrast = slateTheme.solidSurface2,
                    glyphModifier = Modifier.matchParentSize()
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
                RenderIconGlyph(
                    monochromeFallbackTint = if (selected) accent else tint,
                    surfaceBgForContrast = slateTheme.solidSurface,
                    glyphModifier = Modifier.matchParentSize()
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
    val customSpec = LocalThemeCustomization.current
    val resolvedRadius = designSpec.popupRadiusDp
    val resolvedShape = shape ?: resolveUiShape(customSpec.buttonShape, resolvedRadius)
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
            shadowElevation = 0.dp,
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
        val customSpec = LocalThemeCustomization.current
        val popupRadius = designSpec.popupRadiusDp.coerceAtMost(20.dp)
        val popupShape = resolveUiShape(customSpec.buttonShape, popupRadius)
        Surface(
            shape = popupShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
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
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp)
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
    val shape = resolveUiShape(custom.buttonShape, designSpec.cardRadiusDp)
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
            shadowElevation = 0.dp,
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
            shadowElevation = 0.dp,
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
    val custom = LocalThemeCustomization.current
    val accent = slateTheme.accent
    val bgColor = when {
        !enabled -> slateTheme.surface2.copy(alpha = 0.45f)
        checked -> slateTheme.dockActiveBg
        else -> slateTheme.surface2
    }
    val fgColor = when {
        !enabled -> slateTheme.muted.copy(alpha = 0.45f)
        checked -> slateTheme.accentFg
        else -> slateTheme.text
    }
    val borderColor = when {
        !enabled -> slateTheme.border.copy(alpha = 0.4f)
        checked -> accent
        else -> slateTheme.border
    }
    val chipRadius = designSpec.smallRadiusDp.coerceAtLeast(6.dp)
    val chipShape = resolveUiShape(custom.buttonShape, chipRadius)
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
                    .background(if (checked) Color.White.copy(alpha = 0.28f) else Color.Transparent),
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
    themeMode: ThemeMode = ThemeMode.DARK,
    slateTheme: SlateThemePreset = MedAtlasThemes.all.first(),
    highContrast: Boolean = false,
    language: AppLanguage = AppLanguage.ENGLISH,
    fontScale: Float = 1.0f,
    uiScale: Float = 1.0f,
    iconPack: SlateIconPack = SlateIconPack.MODERN_DUOTONE,
    toolIconStyle: SlateToolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
    uiFont: SlateUiFont = SlateUiFont.SYSTEM_BENGALI,
    surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
    bgPattern: SlateBgPattern = SlateBgPattern.NONE,
    dockStyle: SlateDockStyle = SlateDockStyle.SLIM_RAIL,
    soundHaptic: SlateSoundHapticProfile = SlateSoundHapticProfile.CRISP_TAP,
    dynamicMaterialYou: Boolean = false,
    cornerRadiusScale: Float = 1.0f,
    glassOpacity: Float = 0.84f,
    customWallpaperPath: String? = null,
    wallpaperDimAlpha: Float = 0.45f,
    buttonStyle: SlateButtonStyle = SlateButtonStyle.FROSTED_GLASS,
    buttonShape: SlateButtonShape = SlateButtonShape.SMOOTH_ROUND,
    borderStyle: SlateBorderStyle = SlateBorderStyle.HAIRLINE,
    iconFrameShape: SlateIconFrameShape = SlateIconFrameShape.AUTO_PACK,
    folderStyle: SlateFolderStyle = SlateFolderStyle.CLASSIC_TAB,
    blurIntensity: Float = 0.58f,
    borderWidthScale: Float = 1.0f,
    cardRadiusDp: Float = 16f,
    btnRadiusDp: Float = 12f,
    borderWidthDp: Float = 1.2f,
    dockRadiusDp: Float = 22f,
    glassBlurDp: Float = 14f,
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

    val effectivePreset = MedAtlasThemes.normalize(slateTheme)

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
        borderWidthScale = borderWidthScale,
        explicitCardRadiusDp = cardRadiusDp,
        explicitBtnRadiusDp = btnRadiusDp,
        explicitBorderWidthDp = borderWidthDp,
        explicitDockRadiusDp = dockRadiusDp
    )
    val dynamicShapes = Shapes(
        small = RoundedCornerShape(designSpec.smallRadiusDp),
        medium = RoundedCornerShape(designSpec.cardRadiusDp),
        large = RoundedCornerShape(designSpec.popupRadiusDp)
    )

    // MedAtlas হুবহু: পুরনো customization (glass/button style/shape/border/radius/pattern)
    // আর প্রভাব ফেলে না; Abd-এর dock style, font, sound, icon override যেমন আছে থাকে।
    val customizationSpec = ThemeCustomizationSpec(
        iconPack = iconPack,
        toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
        uiFont = uiFont,
        surfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
        bgPattern = SlateBgPattern.NONE,
        dockStyle = dockStyle,
        soundHaptic = soundHaptic,
        cornerScale = 1.0f,
        glassOpacity = 1.0f,
        customWallpaperPath = null,
        wallpaperDimAlpha = 0f,
        buttonStyle = SlateButtonStyle.CRISP_SOLID,
        buttonShape = SlateButtonShape.SMOOTH_ROUND,
        borderStyle = SlateBorderStyle.HAIRLINE,
        iconFrameShape = SlateIconFrameShape.SQUIRCLE,
        folderStyle = folderStyle,
        blurIntensity = 0f,
        borderWidthScale = 1.0f,
        cardRadiusDp = 16f,
        btnRadiusDp = 16f,
        borderWidthDp = 1f,
        dockRadiusDp = 16f,
        glassBlurDp = 0f,
        iconOverrides = iconOverrides,
        toolSelectionRing = SlateToolSelectionRing.SOLID_PILL,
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
