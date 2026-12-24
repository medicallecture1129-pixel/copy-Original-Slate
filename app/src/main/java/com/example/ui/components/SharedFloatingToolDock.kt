package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateDockStyle
import com.example.model.HighlighterMode
import com.example.model.PenStyle
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.toSlateToolIconKind
import com.example.viewmodel.EditorTool
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class DockEdge {
    LEFT, RIGHT, TOP, BOTTOM
}

data class DockPrefState(
    val edge: DockEdge = DockEdge.RIGHT,
    val offsetFrac: Float = 0.45f,
    val isHorizontal: Boolean = false
)

object SharedDockPrefs {
    private const val KEY_EDGE = "dock_edge"
    private const val KEY_OFFSET_FRAC = "dock_offset_frac"
    private const val KEY_HORIZONTAL = "dock_horizontal"

    fun load(context: Context): DockPrefState {
        val prefs = context.getSharedPreferences(SettingsRepository.OVERLAY_PREFS_NAME, Context.MODE_PRIVATE)
        val edge = runCatching {
            DockEdge.valueOf(prefs.getString(KEY_EDGE, DockEdge.RIGHT.name) ?: DockEdge.RIGHT.name)
        }.getOrDefault(DockEdge.RIGHT)
        val frac = prefs.getFloat(KEY_OFFSET_FRAC, 0.45f).coerceIn(0f, 1f)
        val defaultHoriz = (edge == DockEdge.TOP || edge == DockEdge.BOTTOM)
        val horiz = if (prefs.contains(KEY_HORIZONTAL)) prefs.getBoolean(KEY_HORIZONTAL, defaultHoriz) else defaultHoriz
        return DockPrefState(edge = edge, offsetFrac = frac, isHorizontal = horiz)
    }

    fun save(context: Context, edge: DockEdge, offsetFrac: Float, isHorizontal: Boolean) {
        context.getSharedPreferences(SettingsRepository.OVERLAY_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EDGE, edge.name)
            .putFloat(KEY_OFFSET_FRAC, offsetFrac.coerceIn(0f, 1f))
            .putBoolean(KEY_HORIZONTAL, isHorizontal)
            .apply()
    }
}

@Composable
private fun DockOrientationToggleGlyph(
    isHorizontal: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.10f).coerceIn(1.3f, 2.4f)
        // Small rounded pill showing target orientation when tapped + curved corner arrow
        if (isHorizontal) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.16f, h * 0.20f),
                size = Size(w * 0.30f, h * 0.60f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                style = Stroke(width = stroke)
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.60f, h * 0.28f),
                end = Offset(w * 0.80f, h * 0.48f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.80f, h * 0.48f),
                end = Offset(w * 0.60f, h * 0.68f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        } else {
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.20f, h * 0.18f),
                size = Size(w * 0.60f, h * 0.30f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                style = Stroke(width = stroke)
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.30f, h * 0.64f),
                end = Offset(w * 0.50f, h * 0.82f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.50f, h * 0.82f),
                end = Offset(w * 0.70f, h * 0.64f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun SharedDockBarContent(
    isHorizontal: Boolean,
    activeTool: EditorTool,
    editingEnabled: Boolean,
    showPageArrows: Boolean,
    currentPageIndex: Int = 0,
    pageCount: Int = 1,
    activeColor: Int,
    penColorArgb: Int = activeColor,
    highlighterColorArgb: Int = activeColor,
    penStyle: PenStyle,
    highlighterMode: HighlighterMode = HighlighterMode.FREEHAND,
    eraserIsPixel: Boolean,
    laserColorArgb: Int,
    canUndo: Boolean,
    canRedo: Boolean,
    expandedTool: EditorTool?,
    onToggleOrientation: () -> Unit,
    onSelectOrToggleTool: (EditorTool) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    onToggleEditing: () -> Unit,
    onPrevPage: () -> Unit = {},
    onNextPage: () -> Unit = {},
    onClose: () -> Unit,
    buttonSizeDp: Dp = 30.dp,
    spacingDp: Dp = 3.dp,
    contentPaddingDp: Dp = 6.dp
) {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val view = LocalView.current
    val themeAccent = slateTheme.accent
    val themeOnAccent = slateTheme.accentFg
    val iconTint = slateTheme.text
    val mutedTint = slateTheme.muted
    val dangerTint = if (slateTheme.isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
    val effectivePadDp = when (custom.dockStyle) {
        SlateDockStyle.SLIM_RAIL -> (contentPaddingDp * 0.7f).coerceAtLeast(3.dp)
        SlateDockStyle.CLASSIC_BAR -> contentPaddingDp + 1.dp
        SlateDockStyle.FLOATING_PILL -> contentPaddingDp
    }
    val effectiveBtnDp = when (custom.dockStyle) {
        SlateDockStyle.SLIM_RAIL -> (buttonSizeDp - 2.dp).coerceAtLeast(24.dp)
        else -> buttonSizeDp
    }
    val toolBtnShape = RoundedCornerShape(16.dp) // MedAtlas radius 16, সব dock style-এ
    val iconSize = (effectiveBtnDp * 0.65f).coerceIn(14.dp, 22.dp)
    val dotSize = (effectiveBtnDp * 0.26f).coerceIn(7.dp, 9.dp)
    fun tap() = ThemeSoundHapticEngine.playTap(view, custom.soundHaptic)

    @Composable
    fun Items() {
        Icon(
            imageVector = AppIcons.DragHandleDots,
            contentDescription = "Drag toolbar",
            tint = mutedTint.copy(alpha = 0.90f),
            modifier = Modifier
                .size(16.dp)
                .rotate(if (isHorizontal) 0f else 90f)
        )

        SlateIconButton(
            onClick = { tap(); onToggleOrientation() },
            modifier = Modifier.size(effectiveBtnDp)
        ) {
            DockOrientationToggleGlyph(
                isHorizontal = isHorizontal,
                tint = iconTint.copy(alpha = 0.88f),
                modifier = Modifier.size(iconSize * 0.88f)
            )
        }

        val penActive = editingEnabled && activeTool == EditorTool.PEN
        Box(contentAlignment = Alignment.BottomEnd) {
            Surface(
                onClick = { tap(); onSelectOrToggleTool(EditorTool.PEN) },
                shape = toolBtnShape,
                color = if (penActive) slateTheme.dockActiveBg else Color.Transparent,
                border = if (penActive) BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)) else null,
                modifier = Modifier.size(effectiveBtnDp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SlateToolSvgIcon(
                        kind = penStyle.toSlateToolIconKind(),
                        dynamicColor = Color(penColorArgb),
                        isSelected = penActive,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(Color(penColorArgb))
                    .border(1.dp, slateTheme.solidDockBg, CircleShape)
            )
        }

        val hlActive = editingEnabled && activeTool == EditorTool.HIGHLIGHTER
        Box(contentAlignment = Alignment.BottomEnd) {
            Surface(
                onClick = { tap(); onSelectOrToggleTool(EditorTool.HIGHLIGHTER) },
                shape = toolBtnShape,
                color = if (hlActive) slateTheme.dockActiveBg else Color.Transparent,
                border = if (hlActive) BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)) else null,
                modifier = Modifier.size(effectiveBtnDp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SlateToolSvgIcon(
                        kind = SlateToolIconKind.HIGHLIGHTER,
                        dynamicColor = Color(highlighterColorArgb),
                        isSelected = hlActive,
                        highlighterMode = highlighterMode,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(Color(highlighterColorArgb))
                    .border(1.dp, slateTheme.solidDockBg, CircleShape)
            )
        }

        val isEraserActive = activeTool == EditorTool.ERASER ||
            activeTool == EditorTool.ERASER_STROKE ||
            activeTool == EditorTool.ERASER_PIXEL
        Surface(
            onClick = { tap(); onSelectOrToggleTool(EditorTool.ERASER) },
            shape = toolBtnShape,
            color = if (editingEnabled && isEraserActive) slateTheme.dockActiveBg else Color.Transparent,
            border = if (editingEnabled && isEraserActive) BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)) else null,
            modifier = Modifier.size(effectiveBtnDp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                SlateToolSvgIcon(
                    kind = if (eraserIsPixel) SlateToolIconKind.ERASER_PIXEL else SlateToolIconKind.ERASER_STROKE,
                    dynamicColor = Color.Unspecified,
                    isSelected = editingEnabled && isEraserActive,
                    modifier = Modifier.size(iconSize)
                )
            }
        }

        val laserActive = editingEnabled && activeTool == EditorTool.LASER_POINTER
        Box(contentAlignment = Alignment.BottomEnd) {
            Surface(
                onClick = { tap(); onSelectOrToggleTool(EditorTool.LASER_POINTER) },
                shape = toolBtnShape,
                color = if (laserActive) slateTheme.dockActiveBg else Color.Transparent,
                border = if (laserActive) BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)) else null,
                modifier = Modifier.size(effectiveBtnDp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SlateToolSvgIcon(
                        kind = SlateToolIconKind.LASER_POINTER,
                        dynamicColor = Color(laserColorArgb),
                        isSelected = laserActive,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(Color(laserColorArgb))
                    .border(1.dp, slateTheme.solidDockBg, CircleShape)
            )
        }

        if (isHorizontal) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(slateTheme.dockBorder)
            )
        } else {
            HorizontalDivider(color = slateTheme.dockBorder, modifier = Modifier.width(22.dp))
        }

        SlateIconButton(
            onClick = { tap(); onUndo() },
            enabled = canUndo,
            modifier = Modifier.size(effectiveBtnDp).alpha(if (canUndo) 1f else 0.45f)
        ) {
            ThemedIcon(AppIcons.Undo, contentDescription = "Undo", tint = iconTint, modifier = Modifier.size(iconSize * 0.85f))
        }
        SlateIconButton(
            onClick = { tap(); onRedo() },
            enabled = canRedo,
            modifier = Modifier.size(effectiveBtnDp).alpha(if (canRedo) 1f else 0.45f)
        ) {
            ThemedIcon(AppIcons.Redo, contentDescription = "Redo", tint = iconTint, modifier = Modifier.size(iconSize * 0.85f))
        }
        SlateIconButton(
            onClick = { tap(); onClear() },
            modifier = Modifier.size(effectiveBtnDp)
        ) {
            ThemedIcon(Icons.Default.Delete, contentDescription = "Clear", tint = dangerTint, modifier = Modifier.size(iconSize * 0.82f))
        }

        if (showPageArrows) {
            val canPrev = currentPageIndex > 0
            val canNext = currentPageIndex < pageCount - 1
            SlateIconButton(
                onClick = { tap(); onPrevPage() },
                enabled = canPrev,
                modifier = Modifier.size(effectiveBtnDp).alpha(if (canPrev) 1f else 0.45f)
            ) {
                ThemedIcon(
                    AppIcons.KeyboardArrowLeft,
                    contentDescription = "Prev Page",
                    tint = iconTint,
                    modifier = Modifier.size(iconSize * 0.9f)
                )
            }
            SlateIconButton(
                onClick = { tap(); onNextPage() },
                enabled = canNext,
                modifier = Modifier.size(effectiveBtnDp).alpha(if (canNext) 1f else 0.45f)
            ) {
                ThemedIcon(
                    AppIcons.KeyboardArrowRight,
                    contentDescription = "Next Page",
                    tint = iconTint,
                    modifier = Modifier.size(iconSize * 0.9f)
                )
            }
        }

        Surface(
            onClick = { tap(); onToggleEditing() },
            shape = toolBtnShape,
            color = if (editingEnabled) slateTheme.dockActiveBg else slateTheme.solidSurface2,
            border = BorderStroke(1.dp, if (editingEnabled) Color.White.copy(alpha = 0.18f) else slateTheme.border)
        ) {
            Text(
                text = if (editingEnabled) "ON" else "OFF",
                color = if (editingEnabled) themeOnAccent else iconTint,
                fontSize = if (effectiveBtnDp < 28.dp) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = if (effectiveBtnDp < 28.dp) 5.dp else 7.dp, vertical = 4.dp)
            )
        }

        SlateIconButton(
            onClick = { tap(); onClose() },
            modifier = Modifier.size(effectiveBtnDp)
        ) {
            ThemedIcon(Icons.Default.Close, contentDescription = "Close", tint = dangerTint, modifier = Modifier.size(iconSize * 0.85f))
        }
    }

    if (isHorizontal) {
        Row(
            modifier = Modifier.padding(horizontal = effectivePadDp, vertical = if (custom.dockStyle == SlateDockStyle.SLIM_RAIL) 3.dp else 5.dp),
            horizontalArrangement = Arrangement.spacedBy(spacingDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Items()
        }
    } else {
        Column(
            modifier = Modifier.padding(effectivePadDp),
            verticalArrangement = Arrangement.spacedBy(spacingDp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Items()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedToolOptionsPopup(
    tool: EditorTool,
    activeColor: Int,
    strokeWidth: Float,
    opacity: Float,
    penStyle: PenStyle,
    highlighterMode: HighlighterMode,
    hlWaveAmplitude: Float,
    eraserIsPixel: Boolean,
    eraserSize: Float,
    laserColorArgb: Int,
    laserWidth: Float,
    laserFadeSec: Float,
    laserPointOnly: Boolean,
    laserBlink: Boolean,
    @Suppress("UNUSED_PARAMETER") canUndo: Boolean,
    @Suppress("UNUSED_PARAMETER") canRedo: Boolean,
    penPaletteColors: List<Int>,
    highlighterPaletteColors: List<Int>,
    laserPaletteColors: List<Int>,
    onSelectPenStyle: (PenStyle) -> Unit,
    onSelectHighlighterMode: (HighlighterMode) -> Unit,
    onHlWaveAmplitudeChange: (Float) -> Unit,
    onSelectColor: (Int) -> Unit,
    onStrokeWidthChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onSetEraserPixel: (Boolean) -> Unit,
    onEraserSizeChange: (Float) -> Unit,
    onSelectLaserColor: (Int) -> Unit,
    onLaserConfigChange: (colorArgb: Int, width: Float, fadeSec: Float, pointOnly: Boolean, blink: Boolean) -> Unit,
    @Suppress("UNUSED_PARAMETER") onUndo: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onRedo: () -> Unit,
    onClearAll: () -> Unit,
    onClosePopup: () -> Unit,
    maxHeightDp: Dp = 360.dp,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val themeAccent = slateTheme.accent
    val themeOnAccent = slateTheme.accentFg
    val swatchBorderNormal = slateTheme.border
    val sliderInactive = slateTheme.border
    val dangerBg = if (slateTheme.isDark) Color(0x33EF4444) else Color(0x1AEF4444)
    val dangerText = if (slateTheme.isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)

    val sharedPopupRadius = designSpec.popupRadiusDp.coerceAtMost(18.dp)
    val sharedPopupShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, sharedPopupRadius)
    Surface(
        shape = sharedPopupShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .width(336.dp)
            .slateStyledSurface(
                shape = sharedPopupShape,
                baseColor = slateTheme.popupBg,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = sharedPopupRadius,
                borderColor = slateTheme.dockBorder,
                glowColor = slateTheme.accent
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val title = when (tool) {
                    EditorTool.PEN -> "Pen Options"
                    EditorTool.HIGHLIGHTER -> "Highlighter Options"
                    EditorTool.ERASER, EditorTool.ERASER_STROKE, EditorTool.ERASER_PIXEL -> "Eraser Options"
                    EditorTool.LASER_POINTER -> "Laser Options"
                    else -> "Options"
                }
                Text(
                    text = title,
                    color = slateTheme.text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                SlateIconButton(
                    onClick = onClosePopup,
                    modifier = Modifier.size(22.dp)
                ) {
                    ThemedIcon(Icons.Default.Close, contentDescription = "Close", tint = slateTheme.text, modifier = Modifier.size(18.dp))
                }
            }

            when (tool) {
                EditorTool.PEN -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PenStyle.entries.forEach { st ->
                            val selectedSt = penStyle == st
                            Surface(
                                onClick = { onSelectPenStyle(st) },
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, if (selectedSt) Color.White.copy(alpha = 0.18f) else slateTheme.border),
                                modifier = Modifier.size(44.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .then(
                                        if (selectedSt) Modifier.background(slateTheme.accentGradient(), RoundedCornerShape(16.dp))
                                        else Modifier.background(slateTheme.solidSurface2, RoundedCornerShape(16.dp))
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    SlateToolSvgIcon(
                                        kind = st.toSlateToolIconKind(),
                                        dynamicColor = Color(activeColor),
                                        isSelected = selectedSt,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    }
                    val cols = penPaletteColors.ifEmpty { SettingsRepository.DefaultPenQuickPalette }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        cols.forEach { col ->
                            val selected = activeColor == col
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) themeAccent else swatchBorderNormal,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectColor(col) }
                            )
                        }
                    }
                    val sizeLbl = if (strokeWidth < 1f) String.format("%.2f", strokeWidth) else "${strokeWidth.roundToInt()}"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Size ${sizeLbl}px", color = slateTheme.text, fontSize = 12.sp, modifier = Modifier.width(64.dp), maxLines = 1)
                        Slider(
                            value = strokeWidth.coerceIn(0.25f, 28f),
                            onValueChange = onStrokeWidthChange,
                            valueRange = 0.25f..28f,
                            colors = SliderDefaults.colors(
                                thumbColor = slateTheme.accentStart,
                                activeTrackColor = slateTheme.accentStart,
                                inactiveTrackColor = sliderInactive
                            ),
                            modifier = Modifier.weight(1f).height(32.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Opacity ${(opacity * 100).roundToInt()}%", color = slateTheme.text, fontSize = 12.sp, modifier = Modifier.width(64.dp), maxLines = 1)
                        Slider(
                            value = opacity.coerceIn(0.1f, 1f),
                            onValueChange = onOpacityChange,
                            valueRange = 0.1f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = slateTheme.accentStart,
                                activeTrackColor = slateTheme.accentStart,
                                inactiveTrackColor = sliderInactive
                            ),
                            modifier = Modifier.weight(1f).height(32.dp)
                        )
                    }
                }

                EditorTool.HIGHLIGHTER -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HighlighterMode.entries.forEach { hm ->
                            val selectedHm = highlighterMode == hm
                            val shortLabel = when (hm) {
                                HighlighterMode.FREEHAND -> "Free"
                                HighlighterMode.STRAIGHT -> "Line"
                                HighlighterMode.TEXT_HIGHLIGHT -> "Text"
                                HighlighterMode.UNDERLINE -> "U-Line"
                                HighlighterMode.STRIKEOUT -> "Strike"
                                HighlighterMode.SQUIGGLY -> "Squiggle"
                                HighlighterMode.WAVE_UNDERLINE -> "Wave"
                            }
                            Surface(
                                onClick = { onSelectHighlighterMode(hm) },
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, if (selectedHm) Color.White.copy(alpha = 0.18f) else slateTheme.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .then(
                                        if (selectedHm) Modifier.background(slateTheme.accentGradient(), RoundedCornerShape(16.dp))
                                        else Modifier.background(slateTheme.solidSurface2, RoundedCornerShape(16.dp))
                                    )
                            ) {
                                Text(
                                    text = shortLabel,
                                    color = if (selectedHm) Color.White else slateTheme.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedHm) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                    if (highlighterMode == HighlighterMode.SQUIGGLY || highlighterMode == HighlighterMode.WAVE_UNDERLINE) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("${s.waveHeightLabel} ${"%.1fx".format(hlWaveAmplitude)}", color = slateTheme.text, fontSize = 12.sp)
                            Slider(
                                value = hlWaveAmplitude.coerceIn(0.4f, 2.5f),
                                onValueChange = onHlWaveAmplitudeChange,
                                valueRange = 0.4f..2.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = slateTheme.accentStart,
                                    activeTrackColor = slateTheme.accentStart,
                                    inactiveTrackColor = sliderInactive
                                ),
                                modifier = Modifier.weight(1f).height(32.dp)
                            )
                        }
                    }
                    val cols = highlighterPaletteColors.ifEmpty { SettingsRepository.DefaultHighlighterQuickPalette }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        cols.forEach { col ->
                            val selected = activeColor == col
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) themeAccent else swatchBorderNormal,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectColor(col) }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("W ${strokeWidth.roundToInt()}px", color = slateTheme.text, fontSize = 12.sp, modifier = Modifier.width(64.dp), maxLines = 1)
                        Slider(
                            value = strokeWidth.coerceIn(6f, 48f),
                            onValueChange = onStrokeWidthChange,
                            valueRange = 6f..48f,
                            colors = SliderDefaults.colors(
                                thumbColor = slateTheme.accentStart,
                                activeTrackColor = slateTheme.accentStart,
                                inactiveTrackColor = sliderInactive
                            ),
                            modifier = Modifier.weight(1f).height(32.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Opacity ${(opacity * 100).roundToInt()}%", color = slateTheme.text, fontSize = 12.sp, modifier = Modifier.width(64.dp), maxLines = 1)
                        Slider(
                            value = opacity.coerceIn(0.1f, 1f),
                            onValueChange = onOpacityChange,
                            valueRange = 0.1f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = slateTheme.accentStart,
                                activeTrackColor = slateTheme.accentStart,
                                inactiveTrackColor = sliderInactive
                            ),
                            modifier = Modifier.weight(1f).height(32.dp)
                        )
                    }
                }

                EditorTool.ERASER, EditorTool.ERASER_STROKE, EditorTool.ERASER_PIXEL -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { onSetEraserPixel(false) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (!eraserIsPixel) slateTheme.dockActiveBg else slateTheme.solidSurface2,
                            border = BorderStroke(1.dp, if (!eraserIsPixel) Color.White.copy(alpha = 0.18f) else slateTheme.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SlateToolSvgIcon(SlateToolIconKind.ERASER_STROKE, modifier = Modifier.size(24.dp))
                                Text(
                                    "Stroke",
                                    color = if (!eraserIsPixel) themeOnAccent else slateTheme.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            onClick = { onSetEraserPixel(true) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (eraserIsPixel) slateTheme.dockActiveBg else slateTheme.solidSurface2,
                            border = BorderStroke(1.dp, if (eraserIsPixel) Color.White.copy(alpha = 0.18f) else slateTheme.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SlateToolSvgIcon(SlateToolIconKind.ERASER_PIXEL, modifier = Modifier.size(24.dp))
                                Text(
                                    "Pixel",
                                    color = if (eraserIsPixel) themeOnAccent else slateTheme.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Size ${eraserSize.roundToInt()}px", color = slateTheme.text, fontSize = 12.sp, modifier = Modifier.width(60.dp), maxLines = 1)
                        Slider(
                            value = eraserSize.coerceIn(3f, 60f),
                            onValueChange = onEraserSizeChange,
                            valueRange = 3f..60f,
                            colors = SliderDefaults.colors(
                                thumbColor = slateTheme.accentStart,
                                activeTrackColor = slateTheme.accentStart,
                                inactiveTrackColor = sliderInactive
                            ),
                            modifier = Modifier.weight(1f).height(32.dp)
                        )
                    }
                    Surface(
                        onClick = { onClosePopup(); onClearAll() },
                        shape = RoundedCornerShape(16.dp),
                        color = dangerBg,
                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.clearPage,
                            color = dangerText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }

                EditorTool.LASER_POINTER -> {
                    val cols = laserPaletteColors.ifEmpty { SettingsRepository.DefaultLaserQuickPalette }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cols.forEach { col ->
                            val selected = laserColorArgb == col
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) themeAccent else swatchBorderNormal,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onSelectLaserColor(col)
                                        onLaserConfigChange(col, laserWidth, laserFadeSec, laserPointOnly, laserBlink)
                                    }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Size ${laserWidth.roundToInt()}px", color = slateTheme.text, fontSize = 12.sp, modifier = Modifier.width(58.dp), maxLines = 1)
                        Slider(
                            value = laserWidth.coerceIn(2f, 20f),
                            onValueChange = { onLaserConfigChange(laserColorArgb, it, laserFadeSec, laserPointOnly, laserBlink) },
                            valueRange = 2f..20f,
                            colors = SliderDefaults.colors(
                                thumbColor = slateTheme.accentStart,
                                activeTrackColor = slateTheme.accentStart,
                                inactiveTrackColor = sliderInactive
                            ),
                            modifier = Modifier.weight(1f).height(32.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Fade ${"%.1fs".format(laserFadeSec)}", color = slateTheme.text, fontSize = 12.sp, modifier = Modifier.width(58.dp), maxLines = 1)
                        Slider(
                            value = laserFadeSec.coerceIn(0.5f, 4.5f),
                            onValueChange = { onLaserConfigChange(laserColorArgb, laserWidth, it, laserPointOnly, laserBlink) },
                            valueRange = 0.5f..4.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = slateTheme.accentStart,
                                activeTrackColor = slateTheme.accentStart,
                                inactiveTrackColor = sliderInactive
                            ),
                            modifier = Modifier.weight(1f).height(32.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { onLaserConfigChange(laserColorArgb, laserWidth, laserFadeSec, !laserPointOnly, laserBlink) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (!laserPointOnly) slateTheme.dockActiveBg else slateTheme.solidSurface2,
                            border = BorderStroke(1.dp, if (!laserPointOnly) Color.White.copy(alpha = 0.18f) else slateTheme.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = s.pointOnlyLabel,
                                color = if (!laserPointOnly) themeOnAccent else slateTheme.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 5.dp)
                            )
                        }
                        Surface(
                            onClick = { onLaserConfigChange(laserColorArgb, laserWidth, laserFadeSec, laserPointOnly, !laserBlink) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (laserBlink) slateTheme.dockActiveBg else slateTheme.solidSurface2,
                            border = BorderStroke(1.dp, if (laserBlink) Color.White.copy(alpha = 0.18f) else slateTheme.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = s.blinkLabel,
                                color = if (laserBlink) themeOnAccent else slateTheme.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 5.dp)
                            )
                        }
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
fun SharedFloatingToolDock(
    activeTool: EditorTool,
    editingEnabled: Boolean,
    showPageArrows: Boolean = true,
    currentPageIndex: Int = 0,
    pageCount: Int = 1,
    activeColor: Int,
    penColorArgb: Int = activeColor,
    highlighterColorArgb: Int = activeColor,
    strokeWidth: Float,
    opacity: Float,
    penStyle: PenStyle,
    highlighterMode: HighlighterMode,
    hlWaveAmplitude: Float,
    eraserIsPixel: Boolean,
    eraserSize: Float,
    laserColorArgb: Int,
    laserWidth: Float,
    laserFadeSec: Float,
    laserPointOnly: Boolean,
    laserBlink: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    penPaletteColors: List<Int> = SettingsRepository.DefaultPenQuickPalette,
    highlighterPaletteColors: List<Int> = SettingsRepository.DefaultHighlighterQuickPalette,
    laserPaletteColors: List<Int> = SettingsRepository.DefaultLaserQuickPalette,
    dismissSubmenuTick: Int = 0,
    onSelectTool: (EditorTool) -> Unit,
    onSelectPenStyle: (PenStyle) -> Unit = {},
    onSelectHighlighterMode: (HighlighterMode) -> Unit = {},
    onHlWaveAmplitudeChange: (Float) -> Unit = {},
    onSelectColor: (Int) -> Unit = {},
    onStrokeWidthChange: (Float) -> Unit = {},
    onOpacityChange: (Float) -> Unit = {},
    onSetEraserPixel: (Boolean) -> Unit = {},
    onEraserSizeChange: (Float) -> Unit = {},
    onSelectLaserColor: (Int) -> Unit = {},
    onLaserConfigChange: (colorArgb: Int, width: Float, fadeSec: Float, pointOnly: Boolean, blink: Boolean) -> Unit = { _, _, _, _, _ -> },
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onClearCurrentPage: () -> Unit = {},
    onToggleEditing: () -> Unit,
    onPrevPage: () -> Unit = {},
    onNextPage: () -> Unit = {},
    onExitPresentation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val initialPrefs = remember { SharedDockPrefs.load(context) }

    var dockEdge by remember { mutableStateOf(initialPrefs.edge) }
    var offsetFrac by remember { mutableFloatStateOf(initialPrefs.offsetFrac) }
    var isHorizontal by remember { mutableStateOf(initialPrefs.isHorizontal) }
    var expandedTool by remember { mutableStateOf<EditorTool?>(null) }
    var posX by remember { mutableFloatStateOf(0f) }
    var posY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dockSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(dismissSubmenuTick) {
        if (dismissSubmenuTick > 0) {
            expandedTool = null
        }
    }

    val topSafeInsetPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx() }
    val bottomSafeInsetPx = with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerW = with(density) { maxWidth.toPx() }.coerceAtLeast(300f)
        val containerH = with(density) { maxHeight.toPx() }.coerceAtLeast(300f)
        val marginPx = with(density) { 10.dp.toPx() }
        val minYBound = marginPx + topSafeInsetPx
        val maxYBottomPad = marginPx + bottomSafeInsetPx
        val gapPx = with(density) { 8.dp.toPx() }

        val dockW = dockSize.width.toFloat().coerceAtLeast(with(density) { 44.dp.toPx() })
        val dockH = dockSize.height.toFloat().coerceAtLeast(with(density) { 44.dp.toPx() })
        val maxDockX = (containerW - dockW - marginPx).coerceAtLeast(marginPx)
        val maxDockY = (containerH - dockH - maxYBottomPad).coerceAtLeast(minYBound)

        val compactButtonDp = remember(isHorizontal, maxWidth) {
            if (isHorizontal && maxWidth < 460.dp) 23.dp
            else if (!isHorizontal && maxHeight < 520.dp) 24.dp
            else 30.dp
        }
        val compactSpacingDp = if (compactButtonDp < 26.dp) 1.5.dp else 3.dp
        val compactPadDp = if (compactButtonDp < 26.dp) 4.dp else 6.dp

        fun computeSnappedPosition(edge: DockEdge, frac: Float, w: Float, h: Float): Pair<Float, Float> {
            val mX = (containerW - w - marginPx).coerceAtLeast(marginPx)
            val mY = (containerH - h - maxYBottomPad).coerceAtLeast(minYBound)
            var sx = when (edge) {
                DockEdge.LEFT -> marginPx
                DockEdge.RIGHT -> mX
                DockEdge.TOP, DockEdge.BOTTOM -> (marginPx + (mX - marginPx) * frac).coerceIn(marginPx, mX)
            }
            var sy = when (edge) {
                DockEdge.TOP -> minYBound
                DockEdge.BOTTOM -> mY
                DockEdge.LEFT, DockEdge.RIGHT -> (minYBound + (mY - minYBound) * frac).coerceIn(minYBound, mY)
            }
            if (showPageArrows) {
                val exitZoneLeft = containerW - with(density) { 166.dp.toPx() }
                val exitZoneBottom = minYBound + with(density) { 54.dp.toPx() }
                if (sy < exitZoneBottom && sx + w > exitZoneLeft) {
                    if (isHorizontal) {
                        sx = (exitZoneLeft - w - gapPx).coerceIn(marginPx, mX)
                    } else {
                        sy = exitZoneBottom.coerceIn(minYBound, mY)
                    }
                }
            }
            return sx to sy
        }

        if (!isDragging && dockSize.width > 0 && dockSize.height > 0) {
            val (sx, sy) = computeSnappedPosition(dockEdge, offsetFrac, dockW, dockH)
            posX = sx
            posY = sy
        }

        val clampedDockX = posX.coerceIn(marginPx, maxDockX)
        val clampedDockY = posY.coerceIn(minYBound, maxDockY)

        val dockCustom = LocalThemeCustomization.current
        val dockRadiusDp = when (dockCustom.dockStyle) {
            SlateDockStyle.FLOATING_PILL -> designSpec.toolbarRadiusDp.coerceAtLeast(22.dp)
            SlateDockStyle.SLIM_RAIL -> designSpec.toolbarRadiusDp
            SlateDockStyle.CLASSIC_BAR -> designSpec.toolbarRadiusDp.coerceAtMost(8.dp)
        }
        val dockShape = resolveUiShape(dockCustom.buttonShape, dockRadiusDp)
        Surface(
            shape = dockShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .offset { IntOffset(clampedDockX.roundToInt(), clampedDockY.roundToInt()) }
                .onSizeChanged { dockSize = it }
                .slateStyledSurface(
                    shape = dockShape,
                    baseColor = slateTheme.dockBg,
                    accentColor = slateTheme.accent,
                    isPopupOrDock = true
                )
                .slateBorderEffect(
                    cornerRadiusDp = dockRadiusDp,
                    borderColor = slateTheme.dockBorder,
                    glowColor = slateTheme.accent
                )
                .pointerInput(containerW, containerH, minYBound, maxYBottomPad, isHorizontal) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var draggingThis = false
                        var accumX = 0f
                        var accumY = 0f
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                if (draggingThis) {
                                    ch.consume()
                                    val dW = dockSize.width.toFloat().coerceAtLeast(with(density) { 44.dp.toPx() })
                                    val dH = dockSize.height.toFloat().coerceAtLeast(with(density) { 44.dp.toPx() })
                                    val centerX = posX + dW * 0.5f
                                    val centerY = posY + dH * 0.5f
                                    val distTop = (centerY - minYBound).coerceAtLeast(0f)
                                    val distBottom = (containerH - maxYBottomPad - centerY).coerceAtLeast(0f)
                                    val distLeft = (centerX - marginPx).coerceAtLeast(0f)
                                    val distRight = (containerW - marginPx - centerX).coerceAtLeast(0f)
                                    val minEdge = minOf(distTop, distBottom, distLeft, distRight)
                                    val newEdge = when (minEdge) {
                                        distTop -> DockEdge.TOP
                                        distBottom -> DockEdge.BOTTOM
                                        distLeft -> DockEdge.LEFT
                                        else -> DockEdge.RIGHT
                                    }
                                    val targetHoriz = (newEdge == DockEdge.TOP || newEdge == DockEdge.BOTTOM)
                                    val estW = if (targetHoriz != isHorizontal) dH else dW
                                    val estH = if (targetHoriz != isHorizontal) dW else dH
                                    val mX = (containerW - estW - marginPx).coerceAtLeast(marginPx)
                                    val mY = (containerH - estH - maxYBottomPad).coerceAtLeast(minYBound)
                                    val newFrac = when (newEdge) {
                                        DockEdge.TOP, DockEdge.BOTTOM -> {
                                            val span = (mX - marginPx).coerceAtLeast(1f)
                                            ((centerX - estW * 0.5f - marginPx) / span).coerceIn(0f, 1f)
                                        }
                                        DockEdge.LEFT, DockEdge.RIGHT -> {
                                            val span = (mY - minYBound).coerceAtLeast(1f)
                                            ((centerY - estH * 0.5f - minYBound) / span).coerceIn(0f, 1f)
                                        }
                                    }
                                    dockEdge = newEdge
                                    offsetFrac = newFrac
                                    isHorizontal = targetHoriz
                                    SharedDockPrefs.save(context, newEdge, newFrac, targetHoriz)
                                    isDragging = false
                                    val (sx, sy) = computeSnappedPosition(newEdge, newFrac, estW, estH)
                                    posX = sx
                                    posY = sy
                                }
                                break
                            }
                            val delta = ch.positionChange()
                            if (!draggingThis) {
                                accumX += delta.x
                                accumY += delta.y
                                if (hypot(accumX, accumY) > slop) {
                                    draggingThis = true
                                    isDragging = true
                                    ch.consume()
                                    val dW = dockSize.width.toFloat().coerceAtLeast(with(density) { 44.dp.toPx() })
                                    val dH = dockSize.height.toFloat().coerceAtLeast(with(density) { 44.dp.toPx() })
                                    val mX = (containerW - dW - marginPx).coerceAtLeast(marginPx)
                                    val mY = (containerH - dH - maxYBottomPad).coerceAtLeast(minYBound)
                                    posX = (posX + accumX).coerceIn(marginPx, mX)
                                    posY = (posY + accumY).coerceIn(minYBound, mY)
                                }
                            } else {
                                ch.consume()
                                val dW = dockSize.width.toFloat().coerceAtLeast(with(density) { 44.dp.toPx() })
                                val dH = dockSize.height.toFloat().coerceAtLeast(with(density) { 44.dp.toPx() })
                                val mX = (containerW - dW - marginPx).coerceAtLeast(marginPx)
                                val mY = (containerH - dH - maxYBottomPad).coerceAtLeast(minYBound)
                                posX = (posX + delta.x).coerceIn(marginPx, mX)
                                posY = (posY + delta.y).coerceIn(minYBound, mY)
                            }
                        }
                    }
                }
        ) {
            SharedDockBarContent(
                isHorizontal = isHorizontal,
                activeTool = activeTool,
                editingEnabled = editingEnabled,
                showPageArrows = showPageArrows,
                currentPageIndex = currentPageIndex,
                pageCount = pageCount,
                activeColor = activeColor,
                penColorArgb = penColorArgb,
                highlighterColorArgb = highlighterColorArgb,
                penStyle = penStyle,
                highlighterMode = highlighterMode,
                eraserIsPixel = eraserIsPixel,
                laserColorArgb = laserColorArgb,
                canUndo = canUndo,
                canRedo = canRedo,
                expandedTool = expandedTool,
                onToggleOrientation = {
                    val nextHoriz = !isHorizontal
                    isHorizontal = nextHoriz
                    SharedDockPrefs.save(context, dockEdge, offsetFrac, nextHoriz)
                },
                onSelectOrToggleTool = { clicked ->
                    val isEraserGroup = clicked == EditorTool.ERASER && (
                        activeTool == EditorTool.ERASER ||
                            activeTool == EditorTool.ERASER_STROKE ||
                            activeTool == EditorTool.ERASER_PIXEL
                        )
                    val sameActive = editingEnabled && (activeTool == clicked || isEraserGroup)
                    if (sameActive) {
                        expandedTool = if (expandedTool == clicked) null else clicked
                    } else {
                        onSelectTool(clicked)
                        expandedTool = clicked
                    }
                },
                onUndo = onUndo,
                onRedo = onRedo,
                onClear = {
                    expandedTool = null
                    onClearCurrentPage()
                },
                onToggleEditing = {
                    expandedTool = null
                    onToggleEditing()
                },
                onPrevPage = onPrevPage,
                onNextPage = onNextPage,
                onClose = {
                    expandedTool = null
                    onExitPresentation()
                },
                buttonSizeDp = compactButtonDp,
                spacingDp = compactSpacingDp,
                contentPaddingDp = compactPadDp
            )
        }

        expandedTool?.let { tool ->
            val availPopupH = (containerH - minYBound - maxYBottomPad).coerceAtLeast(with(density) { 140.dp.toPx() })
            val maxPopupHeightDp = with(density) { availPopupH.toDp() }
            val mW = menuSize.width.toFloat().coerceAtLeast(with(density) { 248.dp.toPx() })
            val mH = menuSize.height.toFloat()
                .coerceAtLeast(with(density) { 140.dp.toPx() })
                .coerceAtMost(availPopupH)
            val dockCenterX = clampedDockX + dockW / 2f
            val dockCenterY = clampedDockY + dockH / 2f
            val rawMenuX = if (isHorizontal) {
                dockCenterX - mW / 2f
            } else if (dockCenterX > containerW * 0.5f) {
                clampedDockX - mW - gapPx
            } else {
                clampedDockX + dockW + gapPx
            }
            val rawMenuY = if (isHorizontal) {
                if (dockCenterY > containerH * 0.5f) clampedDockY - mH - gapPx else clampedDockY + dockH + gapPx
            } else {
                dockCenterY - mH / 2f
            }
            val clampedMenuX = rawMenuX.coerceIn(marginPx, (containerW - mW - marginPx).coerceAtLeast(marginPx))
            val clampedMenuY = rawMenuY.coerceIn(minYBound, (containerH - mH - maxYBottomPad).coerceAtLeast(minYBound))
            Box(
                modifier = Modifier
                    .offset { IntOffset(clampedMenuX.roundToInt(), clampedMenuY.roundToInt()) }
                    .onSizeChanged { menuSize = it }
            ) {
                SharedToolOptionsPopup(
                    tool = tool,
                    activeColor = activeColor,
                    strokeWidth = strokeWidth,
                    opacity = opacity,
                    penStyle = penStyle,
                    highlighterMode = highlighterMode,
                    hlWaveAmplitude = hlWaveAmplitude,
                    eraserIsPixel = eraserIsPixel,
                    eraserSize = eraserSize,
                    laserColorArgb = laserColorArgb,
                    laserWidth = laserWidth,
                    laserFadeSec = laserFadeSec,
                    laserPointOnly = laserPointOnly,
                    laserBlink = laserBlink,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    penPaletteColors = penPaletteColors,
                    highlighterPaletteColors = highlighterPaletteColors,
                    laserPaletteColors = laserPaletteColors,
                    onSelectPenStyle = onSelectPenStyle,
                    onSelectHighlighterMode = onSelectHighlighterMode,
                    onHlWaveAmplitudeChange = onHlWaveAmplitudeChange,
                    onSelectColor = onSelectColor,
                    onStrokeWidthChange = onStrokeWidthChange,
                    onOpacityChange = onOpacityChange,
                    onSetEraserPixel = onSetEraserPixel,
                    onEraserSizeChange = onEraserSizeChange,
                    onSelectLaserColor = onSelectLaserColor,
                    onLaserConfigChange = onLaserConfigChange,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onClearAll = onClearCurrentPage,
                    onClosePopup = { expandedTool = null },
                    maxHeightDp = maxPopupHeightDp
                )
            }
        }
    }
}
