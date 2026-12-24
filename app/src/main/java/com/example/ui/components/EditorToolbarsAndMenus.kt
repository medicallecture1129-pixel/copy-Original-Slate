package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.toBanglaDigits
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.PenPresetEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.SettingsRepository
import com.example.model.HighlighterMode
import com.example.model.NotebookCoverStyle
import com.example.model.PageAnnotation
import com.example.model.PageLayoutConfig
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.model.PenStyle
import com.example.model.SelectionMode
import com.example.model.ShapeGeometryRules
import com.example.model.ShapeKind
import com.example.model.StrokeDashStyle
import com.example.model.TextAlignChoice
import com.example.model.TextFontChoice
import com.example.model.TextVerticalAlign
import com.example.pdf.PdfRenderCache
import com.example.ui.theme.AppIcons
import com.example.ui.theme.contrastContentColorFor
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.PresetHighlighterPalette
import com.example.ui.theme.PresetInkPalette
import com.example.ui.theme.PresetShapeFillPalette
import com.example.ui.theme.SlateDropdownMenu
import com.example.ui.theme.SlateMotion
import com.example.ui.theme.SlateToggleChip
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.toSlateToolIconKind
import com.example.viewmodel.EditorTool
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

enum class EditorPopupType {
    NONE, PEN, HIGHLIGHTER, ERASER, LASER, TEXT, SHAPE, SELECT, INSERT
}

enum class SelectionBarCategory {
    INK, TEXT, SHAPE, IMAGE, DECORATION, PIN, MIXED
}

@Composable
fun PopupCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cfg = LocalConfiguration.current
    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val isLandscape = cfg.screenWidthDp > cfg.screenHeightDp
    // Note 3 ধাঁচ: panel scroll হবে না — সব option একসাথে এক screen-এ।
    // তাই panel screen-এর প্রায় পুরো উচ্চতা/প্রস্থ নিতে পারে, ভেতরের
    // layout grid-এ সাজানো যাতে কিছুই লুকিয়ে না থাকে।
    val maxHeightDp = (cfg.screenHeightDp * 0.94f).coerceAtLeast(180f).dp
    val maxWidthDp = minOf(
        if (isLandscape) 680.dp else 440.dp,
        (cfg.screenWidthDp * 0.96f).dp
    )
    val popupShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
    Surface(
        shape = popupShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .imePadding()
            .widthIn(max = maxWidthDp)
            .heightIn(max = maxHeightDp)
            .slateStyledSurface(
                shape = popupShape,
                baseColor = slateTheme.popupBg,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = designSpec.popupRadiusDp,
                borderColor = slateTheme.dockBorder,
                glowColor = slateTheme.accent
            )
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TooltipIconButton(
    icon: ImageVector? = null,
    tooltip: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    tint: Color? = null,
    indicatorColorArgb: Int? = null,
    buttonSize: Dp = 44.dp,
    testTagName: String? = null,
    customContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val custom = LocalThemeCustomization.current
    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val resolvedTint = when {
        !enabled -> slateTheme.muted.copy(alpha = 0.35f)
        tint != null -> tint
        selected -> slateTheme.accentFg
        else -> slateTheme.text
    }
    val btnRadius = designSpec.smallRadiusDp.coerceIn(6.dp, 18.dp)
    val scaleAnim by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = SlateMotion.toolbarSpringSpec(),
        label = "tooltip_icon_scale"
    )
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState()
    ) {
        val btnShape = resolveUiShape(custom.buttonShape, btnRadius)
        val ringStyle = custom.toolSelectionRing
        val surfaceModifier = when {
            !selected -> Modifier
            ringStyle == com.example.data.preferences.SlateToolSelectionRing.NEON_HALO -> Modifier
                .slateStyledSurface(
                    shape = btnShape,
                    baseColor = slateTheme.dockActiveBg,
                    accentColor = slateTheme.accent
                )
                .border(1.dp, Color.White.copy(alpha = 0.18f), btnShape)
            ringStyle == com.example.data.preferences.SlateToolSelectionRing.UNDERLINE_BAR -> Modifier
                .background(slateTheme.dockActiveBg, btnShape)
            ringStyle == com.example.data.preferences.SlateToolSelectionRing.ELEVATED_BADGE -> Modifier
                .slateStyledSurface(
                    shape = btnShape,
                    baseColor = slateTheme.dockActiveBg,
                    accentColor = slateTheme.accent
                )
                .border(1.dp, Color.White.copy(alpha = 0.18f), btnShape)
            else -> Modifier
                .slateStyledSurface(
                    shape = btnShape,
                    baseColor = slateTheme.dockActiveBg,
                    accentColor = slateTheme.accent
                )
                .slateBorderEffect(
                    cornerRadiusDp = btnRadius,
                    borderColor = Color.White.copy(alpha = 0.18f),
                    glowColor = Color.White.copy(alpha = 0.18f),
                    isHighlighted = true
                )
        }
        Surface(
            shape = btnShape,
            color = Color.Transparent,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(buttonSize)
                .scale(scaleAnim)
                .clip(btnShape)
                .then(surfaceModifier)
                .clickable(enabled = enabled) {
                    if (custom.soundHaptic == com.example.data.preferences.SlateSoundHapticProfile.SILENT) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        ThemeSoundHapticEngine.playTap(view, custom.soundHaptic)
                    }
                    onClick()
                }
                .let { m -> if (testTagName != null) m.testTag(testTagName) else m }
        ) {
            Box(contentAlignment = Alignment.Center) {
                val iconDp = (buttonSize * 0.62f).coerceIn(18.dp, 26.dp)
                if (customContent != null) {
                    Box(
                        modifier = Modifier
                            .size((buttonSize * 0.84f).coerceIn(24.dp, 36.dp))
                            .graphicsLayer(alpha = if (enabled) 1f else 0.36f),
                        contentAlignment = Alignment.Center
                    ) {
                        customContent()
                    }
                } else if (icon != null) {
                    ThemedIcon(
                        imageVector = icon,
                        contentDescription = tooltip,
                        tint = resolvedTint,
                        selected = selected,
                        drawSelectedBackground = false,
                        modifier = Modifier.size(iconDp)
                    )
                }
                if (selected && ringStyle == com.example.data.preferences.SlateToolSelectionRing.UNDERLINE_BAR) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .width((buttonSize * 0.52f).coerceAtLeast(14.dp))
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White)
                    )
                }
                if (indicatorColorArgb != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.5.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(indicatorColorArgb))
                            .border(1.dp, slateTheme.solidDockBg, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun EditorLeftSmallBar(
    compact: Boolean,
    showMainMenu: Boolean,
    showTreasureBox: Boolean,
    showSearchBar: Boolean,
    isFullscreen: Boolean = false,
    onBack: () -> Unit,
    onToggleMainMenu: () -> Unit,
    onToggleTreasureBox: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenMore: () -> Unit = {},
    moreMenuExpanded: Boolean = false,
    onDismissMoreMenu: () -> Unit = {},
    moreMenuContent: (@Composable ColumnScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current

    val leftBarShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.toolbarRadiusDp)
    Surface(
        shape = leftBarShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .height(48.dp)
            .slateStyledSurface(
                shape = leftBarShape,
                baseColor = slateTheme.dockBg,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = designSpec.toolbarRadiusDp,
                borderColor = slateTheme.dockBorder,
                glowColor = slateTheme.accent
            )
    ) {
        if (compact) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val btnSize = ((maxWidth - 4.dp) / 5.2f).coerceIn(26.dp, 36.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TooltipIconButton(
                        customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.BACK_ARROW, modifier = Modifier.fillMaxSize()) },
                        tooltip = "Back",
                        buttonSize = btnSize,
                        testTagName = "editor_back_btn",
                        onClick = onBack
                    )
                    TooltipIconButton(
                        customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.MENU_LINES, modifier = Modifier.fillMaxSize()) },
                        tooltip = "Menu",
                        selected = showMainMenu,
                        buttonSize = btnSize,
                        testTagName = "editor_menu_btn",
                        onClick = onToggleMainMenu
                    )
                    TooltipIconButton(
                        tooltip = s.treasureBoxTitle,
                        selected = showTreasureBox,
                        buttonSize = btnSize,
                        testTagName = "editor_treasure_btn",
                        customContent = {
                            SlateToolSvgIcon(
                                kind = SlateToolIconKind.TREASURE_BOX,
                                isSelected = showTreasureBox,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        onClick = onToggleTreasureBox
                    )
                    TooltipIconButton(
                        customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.SEARCH_LENS, modifier = Modifier.fillMaxSize()) },
                        tooltip = s.searchInPdf,
                        selected = showSearchBar,
                        buttonSize = btnSize,
                        testTagName = "editor_search_btn",
                        onClick = onToggleSearch
                    )
                    Box {
                        TooltipIconButton(
                            tooltip = s.moreOptions,
                            selected = moreMenuExpanded,
                            buttonSize = btnSize,
                            testTagName = "editor_more_btn",
                            customContent = {
                                SlateToolSvgIcon(
                                    kind = SlateToolIconKind.MORE_MENU,
                                    isSelected = moreMenuExpanded,
                                    modifier = Modifier.fillMaxSize()
                                )
                            },
                            onClick = onOpenMore
                        )
                        if (moreMenuContent != null) {
                            SlateDropdownMenu(
                                expanded = moreMenuExpanded,
                                onDismissRequest = onDismissMoreMenu,
                                isFullscreen = isFullscreen,
                                containerColor = slateTheme.popupBg,
                                modifier = Modifier.widthIn(min = 232.dp, max = 276.dp),
                                content = moreMenuContent
                            )
                        }
                    }
                }
            }
        } else {
            val btnSize = 40.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                TooltipIconButton(
                    customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.BACK_ARROW, modifier = Modifier.fillMaxSize()) },
                    tooltip = "Back",
                    buttonSize = btnSize,
                    testTagName = "editor_back_btn",
                    onClick = onBack
                )
                TooltipIconButton(
                    customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.MENU_LINES, modifier = Modifier.fillMaxSize()) },
                    tooltip = "Menu",
                    selected = showMainMenu,
                    buttonSize = btnSize,
                    testTagName = "editor_menu_btn",
                    onClick = onToggleMainMenu
                )
                TooltipIconButton(
                    tooltip = s.treasureBoxTitle,
                    selected = showTreasureBox,
                    buttonSize = btnSize,
                    testTagName = "editor_treasure_btn",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = SlateToolIconKind.TREASURE_BOX,
                            isSelected = showTreasureBox,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = onToggleTreasureBox
                )
                TooltipIconButton(
                    customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.SEARCH_LENS, modifier = Modifier.fillMaxSize()) },
                    tooltip = s.searchInPdf,
                    selected = showSearchBar,
                    buttonSize = btnSize,
                    testTagName = "editor_search_btn",
                    onClick = onToggleSearch
                )
                Box {
                    TooltipIconButton(
                        tooltip = s.moreOptions,
                        selected = moreMenuExpanded,
                        buttonSize = btnSize,
                        testTagName = "editor_more_btn",
                        customContent = {
                            SlateToolSvgIcon(
                                kind = SlateToolIconKind.MORE_MENU,
                                isSelected = moreMenuExpanded,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        onClick = onOpenMore
                    )
                    if (moreMenuContent != null) {
                        SlateDropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = onDismissMoreMenu,
                            isFullscreen = isFullscreen,
                            containerColor = slateTheme.popupBg,
                            modifier = Modifier.widthIn(min = 232.dp, max = 276.dp),
                            content = moreMenuContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditorRightPageBar(
    compact: Boolean,
    currentPageIndex: Int,
    pageCount: Int,
    language: AppLanguage,
    showThumbnailSidebar: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isFullscreen: Boolean = false,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddBlankPage: () -> Unit,
    onPrevPage: () -> Unit,
    onToggleThumbnailSidebar: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val customSpec = LocalThemeCustomization.current
    val total = pageCount.coerceAtLeast(1)
    val pageLabel = "${currentPageIndex + 1}/$total"

    val pageBarShape = resolveUiShape(customSpec.buttonShape, designSpec.toolbarRadiusDp)
    Surface(
        shape = pageBarShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .height(48.dp)
            .slateStyledSurface(
                shape = pageBarShape,
                baseColor = slateTheme.dockBg,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = designSpec.toolbarRadiusDp,
                borderColor = slateTheme.dockBorder,
                glowColor = slateTheme.accent
            )
    ) {
        if (compact) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val btnSize = ((maxWidth - 8.dp) / 6.9f).coerceIn(22.dp, 34.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TooltipIconButton(
                        tooltip = s.undo,
                        enabled = canUndo,
                        buttonSize = btnSize,
                        testTagName = "editor_undo_btn",
                        customContent = {
                            SlateToolSvgIcon(
                                kind = SlateToolIconKind.UNDO_ARROW,
                                isSelected = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        onClick = onUndo
                    )
                    TooltipIconButton(
                        tooltip = s.redo,
                        enabled = canRedo,
                        buttonSize = btnSize,
                        testTagName = "editor_redo_btn",
                        customContent = {
                            SlateToolSvgIcon(
                                kind = SlateToolIconKind.REDO_ARROW,
                                isSelected = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        onClick = onRedo
                    )
                    TooltipIconButton(
                        tooltip = s.addPageEnd,
                        buttonSize = btnSize,
                        testTagName = "editor_add_page_btn",
                        customContent = {
                            SlateToolSvgIcon(
                                kind = SlateToolIconKind.ADD_PAGE,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        onClick = onAddBlankPage
                    )
                    TooltipIconButton(
                        customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.PREV_PAGE, modifier = Modifier.fillMaxSize()) },
                        tooltip = "Previous Page",
                        enabled = currentPageIndex > 0,
                        buttonSize = btnSize,
                        testTagName = "editor_prev_page_btn",
                        onClick = onPrevPage
                    )
                    Surface(
                        onClick = onToggleThumbnailSidebar,
                        shape = RoundedCornerShape(16.dp),
                        color = if (showThumbnailSidebar) slateTheme.dockActiveBg else slateTheme.solidSurface2,
                        border = BorderStroke(
                            width = if (showThumbnailSidebar) 1.5.dp else 1.dp,
                            color = if (showThumbnailSidebar) Color.White.copy(alpha = 0.18f) else slateTheme.border
                        ),
                        modifier = Modifier.testTag("editor_page_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            SlateToolSvgIcon(
                                kind = SlateToolIconKind.PAGES_GRID,
                                isSelected = showThumbnailSidebar,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = pageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                color = if (showThumbnailSidebar) slateTheme.accentFg else slateTheme.text
                            )
                        }
                    }
                    TooltipIconButton(
                        customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.NEXT_PAGE, modifier = Modifier.fillMaxSize()) },
                        tooltip = "Next Page",
                        enabled = currentPageIndex < pageCount - 1,
                        buttonSize = btnSize,
                        testTagName = "editor_next_page_btn",
                        onClick = onNextPage
                    )
                }
            }
        } else {
            val btnSize = 40.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                TooltipIconButton(
                    tooltip = s.undo,
                    enabled = canUndo,
                    buttonSize = btnSize,
                    testTagName = "editor_undo_btn",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = SlateToolIconKind.UNDO_ARROW,
                            isSelected = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = onUndo
                )
                TooltipIconButton(
                    tooltip = s.redo,
                    enabled = canRedo,
                    buttonSize = btnSize,
                    testTagName = "editor_redo_btn",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = SlateToolIconKind.REDO_ARROW,
                            isSelected = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = onRedo
                )
                TooltipIconButton(
                    tooltip = s.addPageEnd,
                    buttonSize = btnSize,
                    testTagName = "editor_add_page_btn",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = SlateToolIconKind.ADD_PAGE,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = onAddBlankPage
                )
                TooltipIconButton(
                    customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.PREV_PAGE, modifier = Modifier.fillMaxSize()) },
                    tooltip = "Previous Page",
                    enabled = currentPageIndex > 0,
                    buttonSize = btnSize,
                    testTagName = "editor_prev_page_btn",
                    onClick = onPrevPage
                )
                Surface(
                    onClick = onToggleThumbnailSidebar,
                    shape = RoundedCornerShape(16.dp),
                    color = if (showThumbnailSidebar) slateTheme.dockActiveBg else slateTheme.solidSurface2,
                    border = BorderStroke(
                        width = if (showThumbnailSidebar) 1.5.dp else 1.dp,
                        color = if (showThumbnailSidebar) Color.White.copy(alpha = 0.18f) else slateTheme.border
                    ),
                    modifier = Modifier.testTag("editor_page_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SlateToolSvgIcon(
                            kind = SlateToolIconKind.PAGES_GRID,
                            isSelected = showThumbnailSidebar,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = pageLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            color = if (showThumbnailSidebar) slateTheme.accentFg else slateTheme.text
                        )
                    }
                }
                TooltipIconButton(
                    customContent = { SlateToolSvgIcon(kind = SlateToolIconKind.NEXT_PAGE, modifier = Modifier.fillMaxSize()) },
                    tooltip = "Next Page",
                    enabled = currentPageIndex < pageCount - 1,
                    buttonSize = btnSize,
                    testTagName = "editor_next_page_btn",
                    onClick = onNextPage
                )
            }
        }
    }
}

@Composable
fun EditorSearchBarStrip(
    searchQuery: String,
    activeMatchIndex: Int,
    totalMatches: Int,
    onSearchQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val counterLabel = if (totalMatches > 0 && activeMatchIndex >= 0) {
        s.searchMatchCounter(activeMatchIndex + 1, totalMatches)
    } else {
        "0"
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(s.searchInPdf) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = counterLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (totalMatches > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        SlateIconButton(
            onClick = onPrevMatch,
            enabled = totalMatches > 0,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(AppIcons.KeyboardArrowLeft, contentDescription = "Previous Match", modifier = Modifier.size(20.dp))
        }
        SlateIconButton(
            onClick = onNextMatch,
            enabled = totalMatches > 0,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(AppIcons.KeyboardArrowRight, contentDescription = "Next Match", modifier = Modifier.size(20.dp))
        }
        SlateIconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun EditorCenterToolBar(
    activeTool: EditorTool,
    openPopup: EditorPopupType,
    activeColor: Int,
    penColorArgb: Int = activeColor,
    highlighterColorArgb: Int = activeColor,
    highlighterOpacity: Float = 0.42f,
    laserColorArgb: Int = 0xFFEF4444.toInt(),
    textColorArgb: Int = 0xFF0F172A.toInt(),
    penStyle: PenStyle = PenStyle.BALLPOINT,
    highlighterMode: HighlighterMode = HighlighterMode.FREEHAND,
    shapeKind: ShapeKind = ShapeKind.RECTANGLE,
    shapeColorArgb: Int = activeColor,
    shapeFillColorArgb: Int? = null,
    shapeFillOpacity: Float = 0.55f,
    dashStyle: StrokeDashStyle = StrokeDashStyle.SOLID,
    shapeShowCenterPoint: Boolean = false,
    shapeShowIncircle: Boolean = false,
    shapeShowCircumcircle: Boolean = false,
    eraserIsPixel: Boolean = false,
    selectIsLasso: Boolean = false,
    selectionMode: SelectionMode = if (selectIsLasso) SelectionMode.LASSO else SelectionMode.BOX,
    textFontChoice: TextFontChoice = TextFontChoice.ARIAL_SANS,
    readOnly: Boolean,
    largeButtons: Boolean,
    inlineBordered: Boolean = true,
    centerAlignedOnWide: Boolean = false,
    onSelectPan: () -> Unit,
    onTapToolOrTogglePopup: (EditorTool, EditorPopupType) -> Unit,
    onToggleInsertPopup: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenMore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val toolsRow: @Composable (Modifier, Dp?) -> Unit = { rowMod, minWidthDp ->
        // সব tool একসাথে দেখা যাবে — scroll নয়; জায়গা অনুযায়ী button মাপ 36..44dp
        val btnSize = if (minWidthDp != null) {
            ((minWidthDp - 32.dp) / 9f).coerceIn(36.dp, 44.dp)
        } else {
            40.dp
        }
        Box(modifier = rowMod) {
        Row(
            modifier = Modifier
                .let { m -> if (minWidthDp != null) m.defaultMinSize(minWidth = minWidthDp) else m },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centerAlignedOnWide) {
                Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            } else {
                Arrangement.spacedBy(if (inlineBordered) 2.dp else 4.dp, Alignment.CenterHorizontally)
            }
        ) {
            val panSel = activeTool == EditorTool.PAN_READ && openPopup == EditorPopupType.NONE
            TooltipIconButton(
                tooltip = "Pan & Read",
                selected = panSel,
                buttonSize = btnSize,
                testTagName = "tool_pan",
                customContent = {
                    SlateToolSvgIcon(SlateToolIconKind.HAND_PAN, isSelected = panSel, modifier = Modifier.fillMaxSize())
                },
                onClick = onSelectPan
            )

            if (!readOnly) {
                val isSelectActive = activeTool == EditorTool.SELECT ||
                    activeTool == EditorTool.LASSO_SELECT ||
                    activeTool == EditorTool.RECT_SELECT
                val selBtnActive = isSelectActive || openPopup == EditorPopupType.SELECT
                val resolvedSelectIcon = when {
                    activeTool == EditorTool.LASSO_SELECT -> SlateToolIconKind.SELECT_LASSO
                    activeTool == EditorTool.RECT_SELECT -> SlateToolIconKind.SELECT_BOX
                    selectionMode == SelectionMode.LASSO || selectIsLasso -> SlateToolIconKind.SELECT_LASSO
                    else -> SlateToolIconKind.SELECT_BOX
                }
                TooltipIconButton(
                    tooltip = "Select & Edit",
                    selected = selBtnActive,
                    buttonSize = btnSize,
                    testTagName = "tool_select",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = resolvedSelectIcon,
                            isSelected = selBtnActive,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = { onTapToolOrTogglePopup(EditorTool.SELECT, EditorPopupType.SELECT) }
                )

                val penSel = activeTool == EditorTool.PEN || openPopup == EditorPopupType.PEN
                TooltipIconButton(
                    tooltip = "Pen",
                    selected = penSel,
                    indicatorColorArgb = penColorArgb,
                    buttonSize = btnSize,
                    testTagName = "tool_pen",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = penStyle.toSlateToolIconKind(),
                            dynamicColor = Color(penColorArgb),
                            isSelected = penSel,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = { onTapToolOrTogglePopup(EditorTool.PEN, EditorPopupType.PEN) }
                )

                val hlSel = activeTool == EditorTool.HIGHLIGHTER || openPopup == EditorPopupType.HIGHLIGHTER
                TooltipIconButton(
                    tooltip = "Highlighter",
                    selected = hlSel,
                    indicatorColorArgb = highlighterColorArgb,
                    buttonSize = btnSize,
                    testTagName = "tool_highlighter",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = highlighterMode.toSlateToolIconKind(),
                            dynamicColor = Color(highlighterColorArgb).copy(alpha = highlighterOpacity.coerceIn(0.6f, 1f)),
                            isSelected = hlSel,
                            highlighterMode = highlighterMode,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = { onTapToolOrTogglePopup(EditorTool.HIGHLIGHTER, EditorPopupType.HIGHLIGHTER) }
                )

                val isEraserActive = activeTool == EditorTool.ERASER ||
                    activeTool == EditorTool.ERASER_STROKE ||
                    activeTool == EditorTool.ERASER_PIXEL
                val eraserSel = isEraserActive || openPopup == EditorPopupType.ERASER
                TooltipIconButton(
                    tooltip = "Eraser",
                    selected = eraserSel,
                    buttonSize = btnSize,
                    testTagName = "tool_eraser",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = if (eraserIsPixel || activeTool == EditorTool.ERASER_PIXEL) SlateToolIconKind.ERASER_PIXEL else SlateToolIconKind.ERASER_STROKE,
                            isSelected = eraserSel,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = { onTapToolOrTogglePopup(EditorTool.ERASER, EditorPopupType.ERASER) }
                )

                val laserSel = activeTool == EditorTool.LASER_POINTER || openPopup == EditorPopupType.LASER
                TooltipIconButton(
                    tooltip = "Laser Pointer",
                    selected = laserSel,
                    indicatorColorArgb = laserColorArgb,
                    buttonSize = btnSize,
                    testTagName = "tool_laser",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = SlateToolIconKind.LASER_POINTER,
                            dynamicColor = Color(laserColorArgb),
                            isSelected = laserSel,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = { onTapToolOrTogglePopup(EditorTool.LASER_POINTER, EditorPopupType.LASER) }
                )

                val textSel = activeTool == EditorTool.TEXT_BOX || openPopup == EditorPopupType.TEXT
                TooltipIconButton(
                    tooltip = "Text",
                    selected = textSel,
                    indicatorColorArgb = textColorArgb,
                    buttonSize = btnSize,
                    testTagName = "tool_text",
                    customContent = {
                        SlateToolSvgIcon(
                            kind = SlateToolIconKind.TEXT_STYLE,
                            dynamicColor = Color(textColorArgb),
                            isSelected = textSel,
                            textFontChoice = textFontChoice,
                            textGlyphSize = 18.sp,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    onClick = { onTapToolOrTogglePopup(EditorTool.TEXT_BOX, EditorPopupType.TEXT) }
                )

                val shapeSel = activeTool == EditorTool.SHAPE || openPopup == EditorPopupType.SHAPE
                TooltipIconButton(
                    tooltip = "Shapes",
                    selected = shapeSel,
                    indicatorColorArgb = shapeColorArgb,
                    buttonSize = btnSize,
                    testTagName = "tool_shape",
                    customContent = {
                        ShapeCanvasPreview(
                            kind = shapeKind,
                            strokeColor = Color(shapeColorArgb),
                            fillColor = shapeFillColorArgb?.let { Color(it) },
                            fillOpacity = shapeFillOpacity,
                            dashStyle = dashStyle,
                            strokeWidthPx = 3.2f,
                            showCenterPoint = shapeShowCenterPoint && ShapeGeometryRules.supportsCenterPoint(shapeKind),
                            showIncircle = shapeShowIncircle && ShapeGeometryRules.supportsIncircle(shapeKind),
                            showCircumcircle = shapeShowCircumcircle && ShapeGeometryRules.supportsCircumcircle(shapeKind),
                            modifier = Modifier.fillMaxSize().padding(2.dp)
                        )
                    },
                    onClick = { onTapToolOrTogglePopup(EditorTool.SHAPE, EditorPopupType.SHAPE) }
                )

                val insertSel = openPopup == EditorPopupType.INSERT
                TooltipIconButton(
                    tooltip = "Insert",
                    selected = insertSel,
                    buttonSize = btnSize,
                    testTagName = "tool_insert",
                    customContent = {
                        SlateToolSvgIcon(SlateToolIconKind.INSERT_PLUS, isSelected = insertSel, modifier = Modifier.fillMaxSize())
                    },
                    onClick = onToggleInsertPopup
                )
            }
        }
        }
    }

    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val toolbarShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.toolbarRadiusDp)
    val toolbarShadow = 0.dp
    val styledToolbarMod = Modifier
        .slateStyledSurface(
            shape = toolbarShape,
            baseColor = slateTheme.dockBg,
            accentColor = slateTheme.accent,
            isPopupOrDock = true
        )
        .slateBorderEffect(
            cornerRadiusDp = designSpec.toolbarRadiusDp,
            borderColor = slateTheme.dockBorder,
            glowColor = slateTheme.accent
        )

    if (inlineBordered) {
        Surface(
            shape = toolbarShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = toolbarShadow,
            modifier = modifier.height(56.dp).then(styledToolbarMod)
        ) {
            if (centerAlignedOnWide) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    toolsRow(Modifier, maxWidth)
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    toolsRow(Modifier, null)
                }
            }
        }
    } else {
        Surface(
            shape = toolbarShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = toolbarShadow,
            modifier = modifier.fillMaxWidth().height(56.dp).then(styledToolbarMod)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                toolsRow(Modifier, maxWidth)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnchoredToolOptionsPopup(
    popupType: EditorPopupType,
    penStyle: PenStyle,
    highlighterMode: HighlighterMode,
    eraserIsPixel: Boolean,
    eraserSize: Float,
    erasePen: Boolean = true,
    eraseHighlighter: Boolean = true,
    eraseShape: Boolean = true,
    eraseText: Boolean = true,
    eraseImage: Boolean = true,
    eraseSticker: Boolean = true,
    eraseStickyNote: Boolean = true,
    eraseLink: Boolean = true,
    eraseStamp: Boolean = true,
    eraseSignature: Boolean = true,
    eraseOther: Boolean = true,
    laserColorArgb: Int = 0xFFEF4444.toInt(),
    laserWidth: Float = 6f,
    laserFadeSec: Float = 1.5f,
    laserPointOnly: Boolean = false,
    laserBlink: Boolean = true,
    shapeKind: ShapeKind,
    dashStyle: StrokeDashStyle,
    activeColor: Int,
    fillColor: Int?,
    shapeFillOpacity: Float = 0.55f,
    shapeShowCenterPoint: Boolean = false,
    shapeShowIncircle: Boolean = false,
    shapeShowCircumcircle: Boolean = false,
    shapeAutoMode: Boolean = false,
    strokeWidth: Float,
    opacity: Float,
    hlWaveAmplitude: Float = 1.0f,
    isFullscreen: Boolean = false,
    selectIsLasso: Boolean,
    selectionMode: SelectionMode = if (selectIsLasso) SelectionMode.LASSO else SelectionMode.BOX,
    textFontChoice: TextFontChoice,
    textSizeSp: Float,
    textBold: Boolean,
    textItalic: Boolean,
    textUnderline: Boolean,
    textAlign: TextAlignChoice,
    textVerticalAlign: TextVerticalAlign = TextVerticalAlign.TOP,
    textBoxBgArgb: Int?,
    textHighlightColorArgb: Int? = null,
    textBoxBgOpacity: Float = 1f,
    textBoxBorderColorArgb: Int? = null,
    textBoxBorderWidth: Float = 1.5f,
    smoothingEnabled: Boolean,
    shapeRecognitionEnabled: Boolean,
    penCustomColors: List<Int> = emptyList(),
    highlighterCustomColors: List<Int> = emptyList(),
    laserCustomColors: List<Int> = emptyList(),
    shapeStrokeCustomColors: List<Int> = emptyList(),
    shapeFillCustomColors: List<Int> = emptyList(),
    textCustomColors: List<Int> = emptyList(),
    textHighlightCustomColors: List<Int> = emptyList(),
    textBgCustomColors: List<Int> = emptyList(),
    textBorderCustomColors: List<Int> = emptyList(),
    onAddCustomColor: (PaletteTarget, Int) -> Unit = { _, _ -> },
    onRemoveCustomColor: (PaletteTarget, Int) -> Unit = { _, _ -> },
    onResetQuickPalette: (PaletteTarget) -> Unit = {},
    onSelectPenStyle: (PenStyle) -> Unit,
    onSelectHighlighterMode: (HighlighterMode) -> Unit,
    onSetEraserPixel: (Boolean) -> Unit,
    onEraserSizeChange: (Float) -> Unit,
    onToggleEraserFilter: (String) -> Unit = {},
    onClearCurrentPage: () -> Unit,
    onLaserConfigChange: (colorArgb: Int, width: Float, fadeSec: Float, pointOnly: Boolean, blink: Boolean) -> Unit = { _, _, _, _, _ -> },
    onSelectShapeKind: (ShapeKind) -> Unit,
    onSelectDashStyle: (StrokeDashStyle) -> Unit,
    onShapeFillOpacityChange: (Float) -> Unit = {},
    onToggleShapeGeometry: (String) -> Unit = {},
    onToggleShapeAutoMode: () -> Unit = {},
    onColorChange: (Int) -> Unit,
    onFillColorChange: (Int?) -> Unit,
    onOpenCustomColorPicker: (forFill: Boolean) -> Unit = {},
    onStrokeWidthChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onHlWaveAmplitudeChange: (Float) -> Unit = {},
    onToggleSmoothing: () -> Unit,
    onToggleShapeRecognition: () -> Unit,
    onSetTextFont: (TextFontChoice) -> Unit,
    onSetTextSize: (Float) -> Unit,
    onToggleTextBold: () -> Unit,
    onToggleTextItalic: () -> Unit,
    onToggleTextUnderline: () -> Unit,
    onSetTextAlign: (TextAlignChoice) -> Unit,
    onSetTextVerticalAlign: (TextVerticalAlign) -> Unit = {},
    onSetTextBoxBg: (Int?) -> Unit,
    onSetTextHighlightColor: (Int?) -> Unit = {},
    onSetTextBoxBgOpacity: (Float) -> Unit = {},
    onSetTextBoxBorderColor: (Int?) -> Unit = {},
    onSetTextBoxBorderWidth: (Float) -> Unit = {},
    onSetSelectLasso: (Boolean) -> Unit,
    onSetSelectionMode: (SelectionMode) -> Unit = { onSetSelectLasso(it == SelectionMode.LASSO) },
    onSelectAllOnPage: () -> Unit,
    onActivateInsertTool: (EditorTool) -> Unit,
    onStartClassRecording: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (popupType == EditorPopupType.NONE) return
    val s = LocalAppStrings.current
    var activeBoardTarget by remember { mutableStateOf<PaletteTarget?>(null) }
    var editingPenPalette by remember(popupType) { mutableStateOf(false) }
    var editingHlPalette by remember(popupType) { mutableStateOf(false) }

    if (popupType == EditorPopupType.TEXT) {
        UnifiedTextStylePopup(
            title = "Text Style",
            showTextInput = false,
            initialText = "",
            fontChoice = textFontChoice,
            sizeSp = textSizeSp,
            textColorArgb = activeColor,
            textBold = textBold,
            textItalic = textItalic,
            textUnderline = textUnderline,
            textAlign = textAlign,
            textVerticalAlign = textVerticalAlign,
            textHighlightColorArgb = textHighlightColorArgb,
            boxBgArgb = textBoxBgArgb,
            boxBgOpacity = textBoxBgOpacity,
            boxBorderArgb = textBoxBorderColorArgb,
            boxBorderWidth = textBoxBorderWidth,
            isFullscreen = isFullscreen,
            customTextColors = textCustomColors,
            customHighlightColors = textHighlightCustomColors,
            customBgColors = textBgCustomColors,
            customBorderColors = textBorderCustomColors,
            onAddCustomColor = onAddCustomColor,
            onSetFont = onSetTextFont,
            onSetSizeSp = onSetTextSize,
            onToggleBold = onToggleTextBold,
            onToggleItalic = onToggleTextItalic,
            onToggleUnderline = onToggleTextUnderline,
            onSetAlign = onSetTextAlign,
            onSetVerticalAlign = onSetTextVerticalAlign,
            onSetTextColor = onColorChange,
            onSetTextHighlightColor = onSetTextHighlightColor,
            onSetBoxBgColor = onSetTextBoxBg,
            onSetBoxBgOpacity = onSetTextBoxBgOpacity,
            onSetBoxBorderColor = onSetTextBoxBorderColor,
            onSetBoxBorderWidth = onSetTextBoxBorderWidth,
            onDismiss = onDismiss,
            modifier = modifier
        )
        return
    }

    PopupCard(modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (popupType) {
                EditorPopupType.PEN -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pen", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        SlateIconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(19.dp))
                        }
                    }

                    // Live Stroke Preview Strip (#11: High-contrast paper backdrop so black/dark ink stays visible in Dark Mode)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(16.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val baseW = (strokeWidth * 1.35f).coerceIn(2f, 30f)
                            val inkCol = Color(activeColor).copy(alpha = opacity)
                            val steps = 32
                            val pts = (0..steps).map { i ->
                                val t = i / steps.toFloat()
                                val x = 16f + t * (size.width - 32f)
                                val y = size.height / 2f + sin(t * PI * 2.0).toFloat() * (size.height * 0.25f)
                                Offset(x, y)
                            }
                            when (penStyle) {
                                PenStyle.BRUSH -> {
                                    for (i in 0 until pts.size - 1) {
                                        val t = i / steps.toFloat()
                                        val wMul = (0.22f + 1.36f * sin(t * PI).toFloat())
                                        val col = inkCol.copy(alpha = (opacity * 0.92f).coerceIn(0.15f, 1f))
                                        drawCircle(
                                            col,
                                            radius = (baseW * wMul * 0.50f).coerceAtLeast(0.75f),
                                            center = pts[i]
                                        )
                                        drawLine(
                                            col,
                                            pts[i], pts[i + 1],
                                            strokeWidth = (baseW * wMul).coerceAtLeast(1.1f),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                                PenStyle.CALLIGRAPHY -> {
                                    val angleCos = 0.743f
                                    val angleSin = -0.669f
                                    val halfMaj = (baseW * 0.94f).coerceAtLeast(2.0f)
                                    for (i in 0 until pts.size - 1) {
                                        val p0 = pts[i]
                                        val p1 = pts[i + 1]
                                        for (sub in 0..4) {
                                            val f = sub / 5f
                                            val cx = p0.x + (p1.x - p0.x) * f
                                            val cy = p0.y + (p1.y - p0.y) * f
                                            drawLine(
                                                color = inkCol,
                                                start = Offset(cx - angleCos * halfMaj, cy - angleSin * halfMaj),
                                                end = Offset(cx + angleCos * halfMaj, cy + angleSin * halfMaj),
                                                strokeWidth = (baseW * 0.20f).coerceAtLeast(0.95f),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }
                                }
                                PenStyle.FOUNTAIN -> {
                                    for (i in 0 until pts.size - 1) {
                                        val dy = pts[i + 1].y - pts[i].y
                                        val dx = pts[i + 1].x - pts[i].x
                                        val dxy = kotlin.math.hypot(dx, dy).coerceAtLeast(1e-3f)
                                        val wMul = (0.50f + (dy / dxy) * 0.44f + 0.34f * sin((i / steps.toFloat()) * PI).toFloat()).coerceIn(0.42f, 1.40f)
                                        drawLine(inkCol, pts[i], pts[i + 1], strokeWidth = (baseW * wMul).coerceAtLeast(1.0f), cap = StrokeCap.Round)
                                    }
                                }
                                PenStyle.PENCIL -> {
                                    val wCore = (baseW * 1.18f).coerceAtLeast(1.8f)
                                    for (i in 0 until pts.size - 1) {
                                        val a = pts[i]
                                        val b = pts[i + 1]
                                        val grains = 11
                                        for (g in 0..grains) {
                                            val f = g / grains.toFloat()
                                            val gx = a.x + (b.x - a.x) * f
                                            val gy = a.y + (b.y - a.y) * f
                                            val h1 = ((i * 73856093 xor g * 19349663) ushr 12) and 0xFF
                                            val h2 = ((i * 83492791 xor g * 297121507) ushr 12) and 0xFF
                                            if (h1 < 68) continue
                                            val jx = ((h1 / 255f) - 0.5f) * (wCore * 0.96f)
                                            val jy = ((h2 / 255f) - 0.5f) * (wCore * 0.96f)
                                            val toothAlpha = (opacity * (0.28f + 0.58f * (h1 / 255f))).coerceIn(0.16f, 0.88f)
                                            drawCircle(
                                                color = Color(activeColor).copy(alpha = toothAlpha),
                                                radius = (wCore * (0.12f + 0.14f * (h2 / 255f))).coerceIn(0.55f, 2.5f),
                                                center = Offset(gx + jx, gy + jy)
                                            )
                                        }
                                    }
                                }
                                PenStyle.MARKER -> {
                                    val p = Path()
                                    pts.forEachIndexed { idx, pt -> if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y) }
                                    drawPath(p, color = inkCol.copy(alpha = (opacity * 0.62f).coerceIn(0.20f, 0.82f)), style = Stroke(width = (baseW * 2.15f).coerceIn(5f, 36f), cap = StrokeCap.Square, join = StrokeJoin.Bevel))
                                }
                                PenStyle.HARD_TIPPED -> {
                                    val p = Path()
                                    pts.forEachIndexed { idx, pt -> if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y) }
                                    drawPath(p, color = inkCol, style = Stroke(width = (baseW * 1.28f).coerceAtLeast(2.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                                PenStyle.BALLPOINT -> {
                                    val p = Path()
                                    pts.forEachIndexed { idx, pt -> if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y) }
                                    drawPath(p, color = inkCol.copy(alpha = (opacity * 0.94f).coerceIn(0.15f, 1f)), style = Stroke(width = (baseW * 0.78f).coerceAtLeast(1.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                            }
                        }
                    }

                    // 7 Pen Styles — সমান মাপের grid, সব একসাথে দেখা যায় (scroll নয়)
                    val penCfg = LocalConfiguration.current
                    val penPerRow = if (penCfg.screenWidthDp > penCfg.screenHeightDp) 7 else 4
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PenStyle.entries.chunked(penPerRow).forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowStyles.forEach { st ->
                                    val selected = st == penStyle
                                    val displayName = when (st) {
                                        PenStyle.HARD_TIPPED -> "Hard-Tip"
                                        else -> st.name.lowercase().replaceFirstChar { it.uppercase() }
                                    }
                                    SlateToolTile(
                                        selected = selected,
                                        label = displayName,
                                        onClick = { onSelectPenStyle(st) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        SlateToolSvgIcon(
                                            kind = st.toSlateToolIconKind(),
                                            dynamicColor = Color(activeColor),
                                            isSelected = selected,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                repeat(penPerRow - rowStyles.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }

                    val sizeStr = if (strokeWidth < 1f) String.format("%.2f", strokeWidth) else "${strokeWidth.roundToInt()}"
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Size ${sizeStr}px", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                        Slider(
                            value = strokeWidth.coerceIn(0.25f, 28f),
                            onValueChange = onStrokeWidthChange,
                            valueRange = 0.25f..28f,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Opacity ${(opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                        Slider(
                            value = opacity.coerceIn(0f, 1f),
                            onValueChange = onOpacityChange,
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }

                    // Customizable Pen Quick Color Palette (Add / Delete / Reset)
                    val penQuickColors = penCustomColors.ifEmpty { SettingsRepository.DefaultPenQuickPalette }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Quick Colors (${penQuickColors.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = LocalSlateTheme.current.muted
                            )
                            val slateT = LocalSlateTheme.current
                            val chipShp = resolveUiShape(LocalThemeCustomization.current.buttonShape, 16.dp)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { editingPenPalette = !editingPenPalette },
                                    shape = chipShp,
                                    color = if (editingPenPalette) slateT.dockActiveBg else slateT.solidSurface2,
                                    contentColor = if (editingPenPalette) slateT.accentFg else slateT.text,
                                    border = BorderStroke(
                                        1.dp,
                                        if (editingPenPalette) Color.White.copy(alpha = 0.18f) else slateT.border
                                    )
                                ) {
                                    Text(
                                        text = if (editingPenPalette) "Done" else "Edit",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        editingPenPalette = false
                                        onResetQuickPalette(PaletteTarget.PEN)
                                    },
                                    shape = chipShp,
                                    color = slateT.solidSurface2,
                                    contentColor = slateT.text,
                                    border = BorderStroke(1.dp, slateT.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reset", modifier = Modifier.size(12.dp))
                                        Text("Reset", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            penQuickColors.forEach { col ->
                                RemovableQuickSwatch(
                                    colorArgb = col,
                                    selected = activeColor == col,
                                    showDelete = editingPenPalette && penQuickColors.size > 1,
                                    onSelect = { onColorChange(col) },
                                    onDelete = { onRemoveCustomColor(PaletteTarget.PEN, col) }
                                )
                            }
                            Surface(
                                onClick = { activeBoardTarget = PaletteTarget.PEN },
                                shape = resolveUiShape(LocalThemeCustomization.current.buttonShape, 16.dp),
                                color = LocalSlateTheme.current.solidSurface2,
                                contentColor = LocalSlateTheme.current.text,
                                border = BorderStroke(1.dp, LocalSlateTheme.current.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                                    Text("Color", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                EditorPopupType.HIGHLIGHTER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Highlighter", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        SlateIconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(19.dp))
                        }
                    }

                    val hlCfg = LocalConfiguration.current
                    val hlPerRow = if (hlCfg.screenWidthDp > hlCfg.screenHeightDp) 7 else 4
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HighlighterMode.entries.chunked(hlPerRow).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    val selected = mode == highlighterMode
                                    val label = when (mode) {
                                        HighlighterMode.FREEHAND -> "Freehand"
                                        HighlighterMode.STRAIGHT -> "Straight"
                                        HighlighterMode.TEXT_HIGHLIGHT -> "Text Snap"
                                        HighlighterMode.UNDERLINE -> "Underline"
                                        HighlighterMode.STRIKEOUT -> "Strikeout"
                                        HighlighterMode.SQUIGGLY -> "Squiggly"
                                        HighlighterMode.WAVE_UNDERLINE -> "Wave Line"
                                    }
                                    SlateToolTile(
                                        selected = selected,
                                        label = label,
                                        onClick = { onSelectHighlighterMode(mode) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        SlateToolSvgIcon(
                                            kind = mode.toSlateToolIconKind(),
                                            dynamicColor = Color(activeColor),
                                            isSelected = selected,
                                            highlighterMode = mode,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                repeat(hlPerRow - rowModes.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Size ${strokeWidth.roundToInt()}px", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                        Slider(value = strokeWidth.coerceIn(6f, 48f), onValueChange = onStrokeWidthChange, valueRange = 6f..48f, modifier = Modifier.weight(1f).height(26.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(AppIcons.OpacityEye, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Opacity ${(opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
                        Slider(value = opacity.coerceIn(0f, 1f), onValueChange = onOpacityChange, valueRange = 0f..1f, modifier = Modifier.weight(1f).height(26.dp))
                    }
                    if (highlighterMode == HighlighterMode.SQUIGGLY || highlighterMode == HighlighterMode.WAVE_UNDERLINE) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${s.waveHeightLabel} ${String.format("%.1fx", hlWaveAmplitude)}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(96.dp)
                            )
                            Slider(
                                value = hlWaveAmplitude.coerceIn(0.4f, 2.5f),
                                onValueChange = onHlWaveAmplitudeChange,
                                valueRange = 0.4f..2.5f,
                                modifier = Modifier.weight(1f).height(26.dp)
                            )
                        }
                    }

                    val hlSwatches = highlighterCustomColors.ifEmpty { SettingsRepository.DefaultHighlighterQuickPalette }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Quick Colors (${hlSwatches.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = LocalSlateTheme.current.muted
                            )
                            val hlThemeChips = LocalSlateTheme.current
                            val hlChipShp = resolveUiShape(LocalThemeCustomization.current.buttonShape, 16.dp)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { editingHlPalette = !editingHlPalette },
                                    shape = hlChipShp,
                                    color = if (editingHlPalette) hlThemeChips.dockActiveBg else hlThemeChips.solidSurface2,
                                    contentColor = if (editingHlPalette) hlThemeChips.accentFg else hlThemeChips.text,
                                    border = BorderStroke(
                                        1.dp,
                                        if (editingHlPalette) Color.White.copy(alpha = 0.18f) else hlThemeChips.border
                                    )
                                ) {
                                    Text(
                                        text = if (editingHlPalette) "Done" else "Edit",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        editingHlPalette = false
                                        onResetQuickPalette(PaletteTarget.HIGHLIGHTER)
                                    },
                                    shape = hlChipShp,
                                    color = hlThemeChips.solidSurface2,
                                    contentColor = hlThemeChips.text,
                                    border = BorderStroke(1.dp, hlThemeChips.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reset", modifier = Modifier.size(12.dp))
                                        Text("Reset", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            hlSwatches.forEach { col ->
                                RemovableQuickSwatch(
                                    colorArgb = col,
                                    selected = activeColor == col,
                                    showDelete = editingHlPalette && hlSwatches.size > 1,
                                    onSelect = { onColorChange(col) },
                                    onDelete = { onRemoveCustomColor(PaletteTarget.HIGHLIGHTER, col) }
                                )
                            }
                            Surface(
                                onClick = { activeBoardTarget = PaletteTarget.HIGHLIGHTER },
                                shape = resolveUiShape(LocalThemeCustomization.current.buttonShape, 16.dp),
                                color = LocalSlateTheme.current.solidSurface2,
                                contentColor = LocalSlateTheme.current.text,
                                border = BorderStroke(1.dp, LocalSlateTheme.current.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                                    Text("Color", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                EditorPopupType.ERASER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Eraser", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        SlateIconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(19.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SlateToggleChip(
                            checked = !eraserIsPixel,
                            onClick = { onSetEraserPixel(false) },
                            label = "Stroke",
                            leadingContent = {
                                SlateToolSvgIcon(
                                    kind = SlateToolIconKind.ERASER_STROKE,
                                    isSelected = !eraserIsPixel,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SlateToggleChip(
                            checked = eraserIsPixel,
                            onClick = { onSetEraserPixel(true) },
                            label = "Pixel",
                            leadingContent = {
                                SlateToolSvgIcon(
                                    kind = SlateToolIconKind.ERASER_PIXEL,
                                    isSelected = eraserIsPixel,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Size ${eraserSize.roundToInt()}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(56.dp))
                        Slider(value = eraserSize, onValueChange = onEraserSizeChange, valueRange = 3f..60f, modifier = Modifier.weight(1f).height(26.dp))
                        Box(
                            modifier = Modifier
                                .size((eraserSize * 0.55f).coerceIn(6f, 30f).dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SlateToggleChip(checked = erasePen, onClick = { onToggleEraserFilter("PEN") }, label = s.eraserFilterPen)
                        SlateToggleChip(checked = eraseHighlighter, onClick = { onToggleEraserFilter("HIGHLIGHTER") }, label = s.eraserFilterHighlighter)
                        SlateToggleChip(checked = eraseShape, onClick = { onToggleEraserFilter("SHAPE") }, label = s.eraserFilterShape)
                        SlateToggleChip(checked = eraseText, onClick = { onToggleEraserFilter("TEXT") }, label = s.eraserFilterText)
                        SlateToggleChip(checked = eraseImage, onClick = { onToggleEraserFilter("IMAGE") }, label = s.eraserFilterImage)
                        SlateToggleChip(checked = eraseSticker, onClick = { onToggleEraserFilter("STICKER") }, label = s.eraserFilterSticker)
                        SlateToggleChip(checked = eraseStickyNote, onClick = { onToggleEraserFilter("STICKY_NOTE") }, label = s.eraserFilterStickyNote)
                        SlateToggleChip(checked = eraseLink, onClick = { onToggleEraserFilter("LINK") }, label = s.eraserFilterLink)
                        SlateToggleChip(checked = eraseStamp, onClick = { onToggleEraserFilter("STAMP") }, label = s.eraserFilterStamp)
                        SlateToggleChip(checked = eraseSignature, onClick = { onToggleEraserFilter("SIGNATURE") }, label = s.eraserFilterSignature)
                        SlateToggleChip(checked = eraseOther, onClick = { onToggleEraserFilter("OTHER") }, label = "Other")
                    }

                    SlateOutlinedButton(
                        onClick = { onDismiss(); onClearCurrentPage() },
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.clearPage, color = MaterialTheme.colorScheme.error)
                    }
                }

                EditorPopupType.LASER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.laserPointerLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        SlateIconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(19.dp))
                        }
                    }

                    val laserPalette = laserCustomColors.ifEmpty { SettingsRepository.DefaultLaserQuickPalette }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        laserPalette.forEach { col ->
                            ColorSwatchDot(colorArgb = col, selected = laserColorArgb == col) {
                                onLaserConfigChange(col, laserWidth, laserFadeSec, laserPointOnly, laserBlink)
                            }
                        }
                        Surface(
                            onClick = { activeBoardTarget = PaletteTarget.LASER },
                            shape = CircleShape,
                            color = LocalSlateTheme.current.solidSurface2,
                            contentColor = LocalSlateTheme.current.text,
                            border = BorderStroke(1.dp, LocalSlateTheme.current.border),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("W ${laserWidth.roundToInt()}px", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(50.dp))
                        Slider(
                            value = laserWidth,
                            onValueChange = { onLaserConfigChange(laserColorArgb, it, laserFadeSec, laserPointOnly, laserBlink) },
                            valueRange = 2f..20f,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "${s.fadeDurationLabel} ${String.format("%.1fs", laserFadeSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(82.dp)
                        )
                        Slider(
                            value = laserFadeSec,
                            onValueChange = { onLaserConfigChange(laserColorArgb, laserWidth, it, laserPointOnly, laserBlink) },
                            valueRange = 0.6f..4.0f,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Label is "Laser Trail": checked means trail on,
                        // i.e. NOT point-only. Do not invert.
                        SlateToggleChip(
                            checked = !laserPointOnly,
                            onClick = { onLaserConfigChange(laserColorArgb, laserWidth, laserFadeSec, !laserPointOnly, laserBlink) },
                            label = s.pointOnlyLabel
                        )
                        SlateToggleChip(
                            checked = laserBlink,
                            onClick = { onLaserConfigChange(laserColorArgb, laserWidth, laserFadeSec, laserPointOnly, !laserBlink) },
                            label = s.blinkLabel
                        )
                    }
                }

                EditorPopupType.TEXT -> Unit

                EditorPopupType.SHAPE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Shapes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            SlateToggleChip(
                                checked = shapeAutoMode,
                                onClick = onToggleShapeAutoMode,
                                label = "Auto",
                                leadingIcon = AppIcons.AutoAwesome
                            )
                        }
                        SlateIconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(19.dp))
                        }
                    }

                    // 1. Shape grid — portrait 6x2, landscape সব এক সারি; scroll নয়
                    val shapeCfg = LocalConfiguration.current
                    val shapePerRow = if (shapeCfg.screenWidthDp > shapeCfg.screenHeightDp) 12 else 6
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShapeKind.entries.chunked(shapePerRow).forEach { rowKinds ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowKinds.forEach { sk ->
                                    val selected = !shapeAutoMode && sk == shapeKind
                                    val shpTheme = LocalSlateTheme.current
                                    Surface(
                                        onClick = { onSelectShapeKind(sk) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color.White.copy(alpha = 0.18f) else shpTheme.border
                                        ),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .then(
                                                if (selected) Modifier.background(shpTheme.accentGradient(), RoundedCornerShape(16.dp))
                                                else Modifier.background(shpTheme.surface2, RoundedCornerShape(16.dp))
                                            )
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                            ShapeCanvasPreview(
                                                kind = sk,
                                                strokeColor = Color(activeColor),
                                                fillColor = fillColor?.let { Color(it) },
                                                fillOpacity = shapeFillOpacity,
                                                dashStyle = dashStyle,
                                                strokeWidthPx = 2.8f,
                                                showCenterPoint = shapeShowCenterPoint && ShapeGeometryRules.supportsCenterPoint(sk),
                                                showIncircle = shapeShowIncircle && ShapeGeometryRules.supportsIncircle(sk),
                                                showCircumcircle = shapeShowCircumcircle && ShapeGeometryRules.supportsCircumcircle(sk),
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                                repeat(shapePerRow - rowKinds.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }

                    // 2. Geometry Helpers + Line Style unified pills (#11, #18)
                    val suppCenter = shapeAutoMode || ShapeGeometryRules.supportsCenterPoint(shapeKind)
                    val suppIncircle = shapeAutoMode || ShapeGeometryRules.supportsIncircle(shapeKind)
                    val suppCircum = shapeAutoMode || ShapeGeometryRules.supportsCircumcircle(shapeKind)
                    if (suppCenter || suppIncircle || suppCircum) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (suppCenter) {
                                SlateToggleChip(
                                    checked = shapeShowCenterPoint,
                                    onClick = { onToggleShapeGeometry("CENTER") },
                                    label = s.centerPointLabel
                                )
                            }
                            if (suppIncircle) {
                                SlateToggleChip(
                                    checked = shapeShowIncircle,
                                    onClick = { onToggleShapeGeometry("INCIRCLE") },
                                    label = s.incircleLabel
                                )
                            }
                            if (suppCircum) {
                                SlateToggleChip(
                                    checked = shapeShowCircumcircle,
                                    onClick = { onToggleShapeGeometry("CIRCUMCIRCLE") },
                                    label = s.circumcircleLabel
                                )
                            }
                        }
                    }

                    // 3. Line Style (Solid / Dashed / Dotted) with Eraser-style SlateToggleChip (#11)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StrokeDashStyle.entries.forEach { ds ->
                            SlateToggleChip(
                                checked = ds == dashStyle,
                                onClick = { onSelectDashStyle(ds) },
                                label = ds.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        }
                    }

                    // 4. Stroke Color + Thickness
                    val shapeStrokeSwatches = (PresetInkPalette.take(7) + shapeStrokeCustomColors).distinct()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Stroke:", style = MaterialTheme.typography.labelSmall)
                        shapeStrokeSwatches.forEach { col ->
                            ColorSwatchDot(colorArgb = col, selected = activeColor == col) { onColorChange(col) }
                        }
                        Surface(
                            onClick = { activeBoardTarget = PaletteTarget.SHAPE_STROKE },
                            shape = CircleShape,
                            color = LocalSlateTheme.current.solidSurface2,
                            contentColor = LocalSlateTheme.current.text,
                            border = BorderStroke(1.dp, LocalSlateTheme.current.border),
                            modifier = Modifier.size(26.dp)
                        ) { Box(contentAlignment = Alignment.Center) { Icon(AppIcons.ColorLens, "Custom", modifier = Modifier.size(14.dp)) } }
                    }

                    val strokeStr = if (strokeWidth < 1f) String.format("%.2f", strokeWidth) else "${strokeWidth.roundToInt()}"
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${s.borderWidthLabel} ${strokeStr}px", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(86.dp))
                        Slider(value = strokeWidth.coerceIn(0.25f, 24f), onValueChange = onStrokeWidthChange, valueRange = 0.25f..24f, modifier = Modifier.weight(1f).height(24.dp))
                    }

                    // 5. Fill Color + Opacity
                    val shapeFillSwatches = (PresetShapeFillPalette.take(6) + shapeFillCustomColors).distinct()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Fill:", style = MaterialTheme.typography.labelSmall)
                        SlateToggleChip(checked = fillColor == null, onClick = { onFillColorChange(null) }, label = "None")
                        shapeFillSwatches.forEach { col ->
                            ColorSwatchDot(colorArgb = col, selected = fillColor == col) { onFillColorChange(col) }
                        }
                        Surface(
                            onClick = { activeBoardTarget = PaletteTarget.SHAPE_FILL },
                            shape = CircleShape,
                            color = LocalSlateTheme.current.solidSurface2,
                            contentColor = LocalSlateTheme.current.text,
                            border = BorderStroke(1.dp, LocalSlateTheme.current.border),
                            modifier = Modifier.size(26.dp)
                        ) { Box(contentAlignment = Alignment.Center) { Icon(AppIcons.ColorLens, "Custom Fill", modifier = Modifier.size(14.dp)) } }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            AppIcons.OpacityEye,
                            contentDescription = null,
                            tint = if (fillColor != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "${s.fillOpacityLabel} ${(shapeFillOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (fillColor != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.width(84.dp)
                        )
                        Slider(
                            value = shapeFillOpacity,
                            onValueChange = onShapeFillOpacityChange,
                            enabled = fillColor != null,
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f).height(24.dp)
                        )
                    }
                }

                EditorPopupType.SELECT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Selection", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        SlateIconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(19.dp))
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SlateToggleChip(
                            checked = selectionMode == SelectionMode.BOX,
                            onClick = { onSetSelectionMode(SelectionMode.BOX) },
                            leadingContent = {
                                SlateToolSvgIcon(
                                    kind = SlateToolIconKind.SELECT_BOX,
                                    isSelected = selectionMode == SelectionMode.BOX,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = "Box / Tap"
                        )
                        SlateToggleChip(
                            checked = selectionMode == SelectionMode.LASSO,
                            onClick = { onSetSelectionMode(SelectionMode.LASSO) },
                            leadingContent = {
                                SlateToolSvgIcon(
                                    kind = SlateToolIconKind.SELECT_LASSO,
                                    isSelected = selectionMode == SelectionMode.LASSO,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = "Lasso"
                        )
                    }

                    SlateOutlinedButton(
                        onClick = { onSelectAllOnPage(); onDismiss() },
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.SelectAll, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.selectAll)
                    }
                }

                EditorPopupType.INSERT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Insert", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        SlateIconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(19.dp))
                        }
                    }

                    val insCfg = LocalConfiguration.current
                    val insPerRow = if (insCfg.screenWidthDp > insCfg.screenHeightDp) 5 else 3
                    val insertTiles: List<@Composable () -> Unit> = listOf(
                        { InsertActionTile(customIcon = { SlateToolSvgIcon(SlateToolIconKind.INSERT_STICKY_NOTE, Modifier.fillMaxSize()) }, label = "Sticky Note") { onActivateInsertTool(EditorTool.STICKY_NOTE); onDismiss() } },
                        { InsertActionTile(customIcon = { SlateToolSvgIcon(SlateToolIconKind.INSERT_IMAGE, Modifier.fillMaxSize()) }, label = "Image") { onActivateInsertTool(EditorTool.IMAGE); onDismiss() } },
                        { InsertActionTile(customIcon = { SlateToolSvgIcon(SlateToolIconKind.INSERT_SIGNATURE, Modifier.fillMaxSize()) }, label = "Signature") { onActivateInsertTool(EditorTool.SIGNATURE); onDismiss() } },
                        { InsertActionTile(customIcon = { SlateToolSvgIcon(SlateToolIconKind.INSERT_STAMP, Modifier.fillMaxSize()) }, label = "Stamp") { onActivateInsertTool(EditorTool.STAMP); onDismiss() } },
                        { InsertActionTile(customIcon = { SlateToolSvgIcon(SlateToolIconKind.INSERT_STICKER, Modifier.fillMaxSize()) }, label = "Sticker") { onActivateInsertTool(EditorTool.STICKER); onDismiss() } },
                        { InsertActionTile(customIcon = { SlateToolSvgIcon(SlateToolIconKind.INSERT_LINK, Modifier.fillMaxSize()) }, label = "Link") { onActivateInsertTool(EditorTool.INTERNAL_LINK); onDismiss() } },
                        { InsertActionTile(customIcon = { SlateToolSvgIcon(SlateToolIconKind.INSERT_VOICE_NOTE, Modifier.fillMaxSize()) }, label = s.voiceNoteLabel) { onActivateInsertTool(EditorTool.VOICE_NOTE); onDismiss() } },
                        { InsertActionTile(icon = AppIcons.Description, label = "Form Fill") { onActivateInsertTool(EditorTool.FORM_FILL); onDismiss() } },
                        { InsertActionTile(icon = AppIcons.ColorLens, label = "Eyedropper") { onActivateInsertTool(EditorTool.EYEDROPPER); onDismiss() } }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        insertTiles.chunked(insPerRow).forEach { rowTiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowTiles.forEach { tile ->
                                    Box(Modifier.weight(1f)) { tile() }
                                }
                                repeat(insPerRow - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                EditorPopupType.NONE -> Unit
            }
        }
    }

    activeBoardTarget?.let { target ->
        val initColor = when (target) {
            PaletteTarget.LASER -> laserColorArgb
            PaletteTarget.SHAPE_FILL -> fillColor ?: 0x442563EB
            else -> activeColor
        }
        ColorPickerDialog(
            initialColorArgb = initColor,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = target == PaletteTarget.HIGHLIGHTER,
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onClearColor = if (target == PaletteTarget.SHAPE_FILL) {
                { onFillColorChange(null) }
            } else null,
            onSelectColor = { picked ->
                onAddCustomColor(target, picked)
                when (target) {
                    PaletteTarget.LASER -> onLaserConfigChange(picked, laserWidth, laserFadeSec, laserPointOnly, laserBlink)
                    PaletteTarget.SHAPE_FILL -> onFillColorChange(picked)
                    else -> onColorChange(picked)
                }
            },
            onDismiss = { activeBoardTarget = null }
        )
    }
}

@Composable
fun RemovableQuickSwatch(
    colorArgb: Int,
    selected: Boolean,
    showDelete: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        ColorSwatchDot(colorArgb = colorArgb, selected = selected, onClick = onSelect)
        if (showDelete) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .border(1.dp, Color.White, CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Remove color",
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@Composable
fun ColorSwatchDot(
    colorArgb: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color(colorArgb))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) slateTheme.accent else slateTheme.border,
                    shape = CircleShape
                )
        )
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = contrastContentColorFor(colorArgb, Color.White),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun InsertActionTile(
    icon: ImageVector? = null,
    label: String,
    customIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val tileShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.smallRadiusDp)
    Surface(
        onClick = onClick,
        shape = tileShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = Modifier
            .clip(tileShape)
            .slateStyledSurface(
                shape = tileShape,
                baseColor = if (designSpec.useTonalCards) slateTheme.solidSurface2 else slateTheme.surface2,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = designSpec.smallRadiusDp,
                borderColor = slateTheme.border,
                glowColor = slateTheme.accent
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 76.dp)
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
        ) {
            if (customIcon != null) {
                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    customIcon()
                }
            } else if (icon != null) {
                Icon(icon, contentDescription = label, modifier = Modifier.size(30.dp), tint = slateTheme.accent)
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedTextStylePopup(
    title: String = "Text Style",
    showTextInput: Boolean,
    initialText: String = "",
    fontChoice: TextFontChoice,
    sizeSp: Float,
    textColorArgb: Int,
    textBold: Boolean,
    textItalic: Boolean,
    textUnderline: Boolean,
    textAlign: TextAlignChoice,
    textVerticalAlign: TextVerticalAlign = TextVerticalAlign.TOP,
    textHighlightColorArgb: Int?,
    boxBgArgb: Int?,
    boxBgOpacity: Float,
    boxBorderArgb: Int?,
    boxBorderWidth: Float,
    isFullscreen: Boolean = false,
    customTextColors: List<Int> = emptyList(),
    customHighlightColors: List<Int> = emptyList(),
    customBgColors: List<Int> = emptyList(),
    customBorderColors: List<Int> = emptyList(),
    onAddCustomColor: (PaletteTarget, Int) -> Unit = { _, _ -> },
    onSetFont: (TextFontChoice) -> Unit = {},
    onSetSizeSp: (Float) -> Unit = {},
    onToggleBold: () -> Unit = {},
    onToggleItalic: () -> Unit = {},
    onToggleUnderline: () -> Unit = {},
    onSetAlign: (TextAlignChoice) -> Unit = {},
    onSetVerticalAlign: (TextVerticalAlign) -> Unit = {},
    onSetTextColor: (Int) -> Unit = {},
    onSetTextHighlightColor: (Int?) -> Unit = {},
    onSetBoxBgColor: (Int?) -> Unit = {},
    onSetBoxBgOpacity: (Float) -> Unit = {},
    onSetBoxBorderColor: (Int?) -> Unit = {},
    onSetBoxBorderWidth: (Float) -> Unit = {},
    onOpenCustomTextColor: (() -> Unit)? = null,
    onVoiceInputRequest: (((String) -> Unit) -> Unit)? = null,
    voiceLangMode: String = "BN_EN",
    onSelectVoiceLangMode: ((String) -> Unit)? = null,
    voiceListening: Boolean = false,
    voicePaused: Boolean = false,
    voiceRms: Float = 0f,
    voicePartialText: String = "",
    voiceErrorText: String? = null,
    onPauseVoice: (() -> Unit)? = null,
    onResumeVoice: (() -> Unit)? = null,
    onStopVoice: (() -> Unit)? = null,
    onConfirmTextBox: ((
        text: String,
        font: TextFontChoice,
        sizeSp: Float,
        bold: Boolean,
        italic: Boolean,
        underline: Boolean,
        align: TextAlignChoice,
        textColorArgb: Int,
        textHighlightColorArgb: Int?,
        bgArgb: Int?,
        bgOpacity: Float,
        borderArgb: Int?,
        borderWidth: Float,
        verticalAlign: TextVerticalAlign
    ) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var textFieldValue by remember(initialText, showTextInput) {
        mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length)))
    }
    var localFont by remember(fontChoice, showTextInput) { mutableStateOf(fontChoice) }
    var localSizeSp by remember(sizeSp, showTextInput) { mutableFloatStateOf(sizeSp) }
    var localColor by remember(textColorArgb, showTextInput) { mutableIntStateOf(textColorArgb) }
    var localBold by remember(textBold, showTextInput) { mutableStateOf(textBold) }
    var localItalic by remember(textItalic, showTextInput) { mutableStateOf(textItalic) }
    var localUnderline by remember(textUnderline, showTextInput) { mutableStateOf(textUnderline) }
    var localAlign by remember(textAlign, showTextInput) { mutableStateOf(textAlign) }
    var localVAlign by remember(textVerticalAlign, showTextInput) { mutableStateOf(textVerticalAlign) }
    var localHighlight by remember(textHighlightColorArgb, showTextInput) { mutableStateOf(textHighlightColorArgb) }
    var localBoxBg by remember(boxBgArgb, showTextInput) { mutableStateOf(boxBgArgb) }
    var localBoxBgOpacity by remember(boxBgOpacity, showTextInput) { mutableFloatStateOf(boxBgOpacity) }
    var localBoxBorder by remember(boxBorderArgb, showTextInput) { mutableStateOf(boxBorderArgb) }
    var localBoxBorderWidth by remember(boxBorderWidth, showTextInput) { mutableFloatStateOf(boxBorderWidth) }
    var activeBoardTarget by remember { mutableStateOf<PaletteTarget?>(null) }

    val curFont = if (showTextInput) localFont else fontChoice
    val curSize = if (showTextInput) localSizeSp else sizeSp
    val curColor = if (showTextInput) localColor else textColorArgb
    val curBold = if (showTextInput) localBold else textBold
    val curItalic = if (showTextInput) localItalic else textItalic
    val curUnderline = if (showTextInput) localUnderline else textUnderline
    val curAlign = if (showTextInput) localAlign else textAlign
    val curVAlign = if (showTextInput) localVAlign else textVerticalAlign
    val curHighlight = if (showTextInput) localHighlight else textHighlightColorArgb
    val curBoxBg = if (showTextInput) localBoxBg else boxBgArgb
    val curBoxBgOpacity = if (showTextInput) localBoxBgOpacity else boxBgOpacity
    val curBoxBorder = if (showTextInput) localBoxBorder else boxBorderArgb
    val curBoxBorderWidth = if (showTextInput) localBoxBorderWidth else boxBorderWidth

    PopupCard(modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                SlateIconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(19.dp))
                }
            }

            if (showTextInput) {
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = { textFieldValue = it },
                    label = { Text("Text") },
                    trailingIcon = if (onVoiceInputRequest != null) {
                        {
                            SlateIconButton(
                                onClick = {
                                    onVoiceInputRequest { spoken ->
                                        val cleanSpoken = spoken.trim()
                                        if (cleanSpoken.isNotEmpty()) {
                                            val raw = textFieldValue.text
                                            val selStart = textFieldValue.selection.min.coerceIn(0, raw.length)
                                            val selEnd = textFieldValue.selection.max.coerceIn(selStart, raw.length)
                                            val prefix = raw.substring(0, selStart)
                                            val suffix = raw.substring(selEnd)
                                            val needLeadSpace = prefix.isNotEmpty() && !prefix.last().isWhitespace()
                                            val needTrailSpace = suffix.isNotEmpty() && !suffix.first().isWhitespace()
                                            val insertion = buildString {
                                                if (needLeadSpace) append(' ')
                                                append(cleanSpoken)
                                                if (needTrailSpace) append(' ')
                                            }
                                            val updated = prefix + insertion + suffix
                                            val newCursor = (prefix.length + insertion.length - if (needTrailSpace) 1 else 0).coerceIn(0, updated.length)
                                            textFieldValue = TextFieldValue(updated, TextRange(newCursor))
                                        }
                                    }
                                }
                            ) {
                                    val tintCol = when {
                                        voiceListening -> Color(0xFF4285F4)
                                        voicePaused -> Color(0xFFF59E0B)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    val bgCol = when {
                                        voiceListening -> Color(0xFF4285F4).copy(alpha = 0.16f)
                                        voicePaused -> Color(0xFFF59E0B).copy(alpha = 0.16f)
                                        else -> Color.Transparent
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(bgCol),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            AppIcons.Mic,
                                            contentDescription = s.voiceTyping,
                                            tint = tintCol,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        } else null,
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(LocalDesignTheme.current.smallRadiusDp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (onVoiceInputRequest != null) {
                    ContinuousVoiceOverlayBar(
                        voiceListening = voiceListening,
                        voicePaused = voicePaused,
                        voiceRms = voiceRms,
                        voicePartialText = voicePartialText,
                        voiceErrorText = voiceErrorText,
                        voiceLangMode = voiceLangMode,
                        onSelectVoiceLangMode = onSelectVoiceLangMode,
                        onPause = onPauseVoice,
                        onResume = onResumeVoice,
                        onStop = onStopVoice
                    )
                }
            }

            // Note 3 ধাঁচ: landscape-এ দুই column, portrait-এ এক column —
            // কোনো অবস্থাতেই panel scroll হবে না, সব option একসাথে।
            val textCfg = LocalConfiguration.current
            if (textCfg.screenWidthDp > textCfg.screenHeightDp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
            // 1. Font family (compact wrapping pills, zero-scroll)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(
                    TextFontChoice.ARIAL_SANS to "Sans",
                    TextFontChoice.SOLAIMAN_STYLE to "Noto BN 2",
                    TextFontChoice.NOTO_SANS_BENGALI to "Noto BN",
                    TextFontChoice.HIND_SILIGURI to "Hind",
                    TextFontChoice.PLUS_JAKARTA_SANS to "Jakarta",
                    TextFontChoice.JETBRAINS_MONO to "Mono"
                ).forEach { (choice, lbl) ->
                    SlateToggleChip(
                        checked = curFont == choice,
                        onClick = { if (showTextInput) localFont = choice else onSetFont(choice) },
                        label = lbl
                    )
                }
            }

            // 2. Font size slider + B/I/U & H-Align & V-Align compact rows
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${curSize.roundToInt()}sp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(38.dp))
                Slider(
                    value = curSize.coerceIn(4f, 120f),
                    onValueChange = { if (showTextInput) localSizeSp = it else onSetSizeSp(it) },
                    valueRange = 4f..120f,
                    modifier = Modifier.weight(1f).height(24.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TooltipIconButton(AppIcons.FormatBold, "Bold", selected = curBold, buttonSize = 40.dp) {
                        if (showTextInput) localBold = !localBold else onToggleBold()
                    }
                    TooltipIconButton(AppIcons.FormatItalic, "Italic", selected = curItalic, buttonSize = 40.dp) {
                        if (showTextInput) localItalic = !localItalic else onToggleItalic()
                    }
                    TooltipIconButton(AppIcons.FormatUnderlined, "Underline", selected = curUnderline, buttonSize = 40.dp) {
                        if (showTextInput) localUnderline = !localUnderline else onToggleUnderline()
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TooltipIconButton(AppIcons.FormatAlignLeft, "Align Left", selected = curAlign == TextAlignChoice.LEFT, buttonSize = 40.dp) {
                        if (showTextInput) localAlign = TextAlignChoice.LEFT else onSetAlign(TextAlignChoice.LEFT)
                    }
                    TooltipIconButton(AppIcons.FormatAlignCenter, "Align Center", selected = curAlign == TextAlignChoice.CENTER, buttonSize = 40.dp) {
                        if (showTextInput) localAlign = TextAlignChoice.CENTER else onSetAlign(TextAlignChoice.CENTER)
                    }
                    TooltipIconButton(AppIcons.FormatAlignRight, "Align Right", selected = curAlign == TextAlignChoice.RIGHT, buttonSize = 40.dp) {
                        if (showTextInput) localAlign = TextAlignChoice.RIGHT else onSetAlign(TextAlignChoice.RIGHT)
                    }
                }
            }

            // Box Vertical Alignment (#16: Top / Center / Bottom)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Box Align:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SlateToggleChip(
                    checked = curVAlign == TextVerticalAlign.TOP,
                    onClick = { if (showTextInput) localVAlign = TextVerticalAlign.TOP else onSetVerticalAlign(TextVerticalAlign.TOP) },
                    label = "Top",
                    modifier = Modifier.weight(1f)
                )
                SlateToggleChip(
                    checked = curVAlign == TextVerticalAlign.MIDDLE,
                    onClick = { if (showTextInput) localVAlign = TextVerticalAlign.MIDDLE else onSetVerticalAlign(TextVerticalAlign.MIDDLE) },
                    label = "Center",
                    modifier = Modifier.weight(1f)
                )
                SlateToggleChip(
                    checked = curVAlign == TextVerticalAlign.BOTTOM,
                    onClick = { if (showTextInput) localVAlign = TextVerticalAlign.BOTTOM else onSetVerticalAlign(TextVerticalAlign.BOTTOM) },
                    label = "Bottom",
                    modifier = Modifier.weight(1f)
                )
            }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
            // 3. Text Color & Highlight (compact inline strips)
            val textPalette = (PresetInkPalette.take(7) + customTextColors).distinct()
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Text:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(82.dp)
                )
                textPalette.forEach { col ->
                    ColorSwatchDot(colorArgb = col, selected = (curColor and 0xFFFFFF) == (col and 0xFFFFFF)) {
                        if (showTextInput) localColor = col else onSetTextColor(col)
                    }
                }
                Surface(
                    onClick = { activeBoardTarget = PaletteTarget.TEXT_COLOR },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(14.dp))
                    }
                }
            }

            val highlightPalette = (listOf(
                0xFFFDE047.toInt(),
                0xFFBBF7D0.toInt(),
                0xFFFBCFE8.toInt(),
                0xFFA5F3FC.toInt()
            ) + customHighlightColors).distinct()
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "Highlight:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(82.dp)
                )
                SlateToggleChip(
                    checked = curHighlight == null,
                    onClick = { if (showTextInput) localHighlight = null else onSetTextHighlightColor(null) },
                    label = "None"
                )
                highlightPalette.forEach { col ->
                    ColorSwatchDot(colorArgb = col, selected = curHighlight == col) {
                        if (showTextInput) localHighlight = col else onSetTextHighlightColor(col)
                    }
                }
                Surface(
                    onClick = { activeBoardTarget = PaletteTarget.TEXT_HIGHLIGHT },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // 4. Box Background Color + Opacity
            val bgPalette = (listOf(
                0xFFFEF3C7.toInt(),
                0xFFD1FAE5.toInt(),
                0xFFDBEAFE.toInt(),
                0xFFFFFFFF.toInt()
            ) + customBgColors).distinct()
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "Background:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(82.dp)
                )
                SlateToggleChip(
                    checked = curBoxBg == null,
                    onClick = { if (showTextInput) localBoxBg = null else onSetBoxBgColor(null) },
                    label = "None"
                )
                bgPalette.forEach { col ->
                    ColorSwatchDot(colorArgb = col, selected = curBoxBg == col) {
                        if (showTextInput) localBoxBg = col else onSetBoxBgColor(col)
                    }
                }
                Surface(
                    onClick = { activeBoardTarget = PaletteTarget.TEXT_BG },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (curBoxBg != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(AppIcons.OpacityEye, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${s.fillOpacityLabel} ${(curBoxBgOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(84.dp))
                    Slider(
                        value = curBoxBgOpacity.coerceIn(0.1f, 1f),
                        onValueChange = { if (showTextInput) localBoxBgOpacity = it else onSetBoxBgOpacity(it) },
                        valueRange = 0.1f..1f,
                        modifier = Modifier.weight(1f).height(22.dp)
                    )
                }
            }

            // 5. Box Border Color + Width
            val borderPalette = (PresetInkPalette.take(5) + customBorderColors).distinct()
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "Border:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(82.dp)
                )
                SlateToggleChip(
                    checked = curBoxBorder == null,
                    onClick = { if (showTextInput) localBoxBorder = null else onSetBoxBorderColor(null) },
                    label = "None"
                )
                borderPalette.forEach { col ->
                    ColorSwatchDot(colorArgb = col, selected = curBoxBorder == col) {
                        if (showTextInput) localBoxBorder = col else onSetBoxBorderColor(col)
                    }
                }
                Surface(
                    onClick = { activeBoardTarget = PaletteTarget.TEXT_BORDER },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (curBoxBorder != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${s.borderWidthLabel} ${curBoxBorderWidth.roundToInt()}dp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(84.dp))
                    Slider(
                        value = curBoxBorderWidth.coerceIn(1f, 8f),
                        onValueChange = { if (showTextInput) localBoxBorderWidth = it else onSetBoxBorderWidth(it) },
                        valueRange = 1f..8f,
                        modifier = Modifier.weight(1f).height(22.dp)
                    )
                }
            }
                    }
                }
            } else {
            // 1. Font family (compact wrapping pills, zero-scroll)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(
                    TextFontChoice.ARIAL_SANS to "Sans",
                    TextFontChoice.SOLAIMAN_STYLE to "Noto BN 2",
                    TextFontChoice.NOTO_SANS_BENGALI to "Noto BN",
                    TextFontChoice.HIND_SILIGURI to "Hind",
                    TextFontChoice.PLUS_JAKARTA_SANS to "Jakarta",
                    TextFontChoice.JETBRAINS_MONO to "Mono"
                ).forEach { (choice, lbl) ->
                    SlateToggleChip(
                        checked = curFont == choice,
                        onClick = { if (showTextInput) localFont = choice else onSetFont(choice) },
                        label = lbl
                    )
                }
            }

            // 2. Font size slider + B/I/U & H-Align & V-Align compact rows
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${curSize.roundToInt()}sp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(38.dp))
                Slider(
                    value = curSize.coerceIn(4f, 120f),
                    onValueChange = { if (showTextInput) localSizeSp = it else onSetSizeSp(it) },
                    valueRange = 4f..120f,
                    modifier = Modifier.weight(1f).height(24.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TooltipIconButton(AppIcons.FormatBold, "Bold", selected = curBold, buttonSize = 40.dp) {
                        if (showTextInput) localBold = !localBold else onToggleBold()
                    }
                    TooltipIconButton(AppIcons.FormatItalic, "Italic", selected = curItalic, buttonSize = 40.dp) {
                        if (showTextInput) localItalic = !localItalic else onToggleItalic()
                    }
                    TooltipIconButton(AppIcons.FormatUnderlined, "Underline", selected = curUnderline, buttonSize = 40.dp) {
                        if (showTextInput) localUnderline = !localUnderline else onToggleUnderline()
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TooltipIconButton(AppIcons.FormatAlignLeft, "Align Left", selected = curAlign == TextAlignChoice.LEFT, buttonSize = 40.dp) {
                        if (showTextInput) localAlign = TextAlignChoice.LEFT else onSetAlign(TextAlignChoice.LEFT)
                    }
                    TooltipIconButton(AppIcons.FormatAlignCenter, "Align Center", selected = curAlign == TextAlignChoice.CENTER, buttonSize = 40.dp) {
                        if (showTextInput) localAlign = TextAlignChoice.CENTER else onSetAlign(TextAlignChoice.CENTER)
                    }
                    TooltipIconButton(AppIcons.FormatAlignRight, "Align Right", selected = curAlign == TextAlignChoice.RIGHT, buttonSize = 40.dp) {
                        if (showTextInput) localAlign = TextAlignChoice.RIGHT else onSetAlign(TextAlignChoice.RIGHT)
                    }
                }
            }

            // Box Vertical Alignment (#16: Top / Center / Bottom)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Box Align:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SlateToggleChip(
                    checked = curVAlign == TextVerticalAlign.TOP,
                    onClick = { if (showTextInput) localVAlign = TextVerticalAlign.TOP else onSetVerticalAlign(TextVerticalAlign.TOP) },
                    label = "Top",
                    modifier = Modifier.weight(1f)
                )
                SlateToggleChip(
                    checked = curVAlign == TextVerticalAlign.MIDDLE,
                    onClick = { if (showTextInput) localVAlign = TextVerticalAlign.MIDDLE else onSetVerticalAlign(TextVerticalAlign.MIDDLE) },
                    label = "Center",
                    modifier = Modifier.weight(1f)
                )
                SlateToggleChip(
                    checked = curVAlign == TextVerticalAlign.BOTTOM,
                    onClick = { if (showTextInput) localVAlign = TextVerticalAlign.BOTTOM else onSetVerticalAlign(TextVerticalAlign.BOTTOM) },
                    label = "Bottom",
                    modifier = Modifier.weight(1f)
                )
            }
            // 3. Text Color & Highlight (compact inline strips)
            val textPalette = (PresetInkPalette.take(7) + customTextColors).distinct()
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Text:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(82.dp)
                )
                textPalette.forEach { col ->
                    ColorSwatchDot(colorArgb = col, selected = (curColor and 0xFFFFFF) == (col and 0xFFFFFF)) {
                        if (showTextInput) localColor = col else onSetTextColor(col)
                    }
                }
                Surface(
                    onClick = { activeBoardTarget = PaletteTarget.TEXT_COLOR },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(14.dp))
                    }
                }
            }

            val highlightPalette = (listOf(
                0xFFFDE047.toInt(),
                0xFFBBF7D0.toInt(),
                0xFFFBCFE8.toInt(),
                0xFFA5F3FC.toInt()
            ) + customHighlightColors).distinct()
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "Highlight:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(82.dp)
                )
                SlateToggleChip(
                    checked = curHighlight == null,
                    onClick = { if (showTextInput) localHighlight = null else onSetTextHighlightColor(null) },
                    label = "None"
                )
                highlightPalette.forEach { col ->
                    ColorSwatchDot(colorArgb = col, selected = curHighlight == col) {
                        if (showTextInput) localHighlight = col else onSetTextHighlightColor(col)
                    }
                }
                Surface(
                    onClick = { activeBoardTarget = PaletteTarget.TEXT_HIGHLIGHT },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // 4. Box Background Color + Opacity
            val bgPalette = (listOf(
                0xFFFEF3C7.toInt(),
                0xFFD1FAE5.toInt(),
                0xFFDBEAFE.toInt(),
                0xFFFFFFFF.toInt()
            ) + customBgColors).distinct()
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "Background:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(82.dp)
                )
                SlateToggleChip(
                    checked = curBoxBg == null,
                    onClick = { if (showTextInput) localBoxBg = null else onSetBoxBgColor(null) },
                    label = "None"
                )
                bgPalette.forEach { col ->
                    ColorSwatchDot(colorArgb = col, selected = curBoxBg == col) {
                        if (showTextInput) localBoxBg = col else onSetBoxBgColor(col)
                    }
                }
                Surface(
                    onClick = { activeBoardTarget = PaletteTarget.TEXT_BG },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (curBoxBg != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(AppIcons.OpacityEye, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${s.fillOpacityLabel} ${(curBoxBgOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(84.dp))
                    Slider(
                        value = curBoxBgOpacity.coerceIn(0.1f, 1f),
                        onValueChange = { if (showTextInput) localBoxBgOpacity = it else onSetBoxBgOpacity(it) },
                        valueRange = 0.1f..1f,
                        modifier = Modifier.weight(1f).height(22.dp)
                    )
                }
            }

            // 5. Box Border Color + Width
            val borderPalette = (PresetInkPalette.take(5) + customBorderColors).distinct()
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "Border:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(82.dp)
                )
                SlateToggleChip(
                    checked = curBoxBorder == null,
                    onClick = { if (showTextInput) localBoxBorder = null else onSetBoxBorderColor(null) },
                    label = "None"
                )
                borderPalette.forEach { col ->
                    ColorSwatchDot(colorArgb = col, selected = curBoxBorder == col) {
                        if (showTextInput) localBoxBorder = col else onSetBoxBorderColor(col)
                    }
                }
                Surface(
                    onClick = { activeBoardTarget = PaletteTarget.TEXT_BORDER },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (curBoxBorder != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${s.borderWidthLabel} ${curBoxBorderWidth.roundToInt()}dp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(84.dp))
                    Slider(
                        value = curBoxBorderWidth.coerceIn(1f, 8f),
                        onValueChange = { if (showTextInput) localBoxBorderWidth = it else onSetBoxBorderWidth(it) },
                        valueRange = 1f..8f,
                        modifier = Modifier.weight(1f).height(22.dp)
                    )
                }
            }
            }

            if (showTextInput && onConfirmTextBox != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SlateTextButton(onClick = onDismiss) { Text(s.cancel) }
                    Spacer(Modifier.width(8.dp))
                    SlatePrimaryButton(
                        onClick = {
                            onConfirmTextBox(
                                textFieldValue.text,
                                localFont,
                                localSizeSp,
                                localBold,
                                localItalic,
                                localUnderline,
                                localAlign,
                                localColor,
                                localHighlight,
                                localBoxBg,
                                localBoxBgOpacity,
                                localBoxBorder,
                                localBoxBorderWidth,
                                localVAlign
                            )
                        },
                        enabled = textFieldValue.text.isNotBlank(),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(s.confirm) }
                }
            } else {
                SlatePrimaryButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.doneLabel)
                }
            }
        }
    }

    activeBoardTarget?.let { target ->
        val initCol = when (target) {
            PaletteTarget.TEXT_HIGHLIGHT -> curHighlight ?: 0xFFFDE047.toInt()
            PaletteTarget.TEXT_BG -> curBoxBg ?: 0xFFFEF3C7.toInt()
            PaletteTarget.TEXT_BORDER -> curBoxBorder ?: curColor
            else -> curColor
        }
        ColorPickerDialog(
            initialColorArgb = initCol,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onClearColor = if (target != PaletteTarget.TEXT_COLOR) {
                {
                    when (target) {
                        PaletteTarget.TEXT_HIGHLIGHT -> if (showTextInput) localHighlight = null else onSetTextHighlightColor(null)
                        PaletteTarget.TEXT_BG -> if (showTextInput) localBoxBg = null else onSetBoxBgColor(null)
                        PaletteTarget.TEXT_BORDER -> if (showTextInput) localBoxBorder = null else onSetBoxBorderColor(null)
                        else -> Unit
                    }
                }
            } else null,
            onSelectColor = { picked ->
                onAddCustomColor(target, picked)
                when (target) {
                    PaletteTarget.TEXT_COLOR -> if (showTextInput) localColor = picked else onSetTextColor(picked)
                    PaletteTarget.TEXT_HIGHLIGHT -> if (showTextInput) localHighlight = picked else onSetTextHighlightColor(picked)
                    PaletteTarget.TEXT_BG -> if (showTextInput) localBoxBg = picked else onSetBoxBgColor(picked)
                    PaletteTarget.TEXT_BORDER -> if (showTextInput) localBoxBorder = picked else onSetBoxBorderColor(picked)
                    else -> Unit
                }
            },
            onDismiss = { activeBoardTarget = null }
        )
    }
}

@Composable
fun SelectionFloatingActionBar(
    count: Int,
    selectionCategory: SelectionBarCategory = SelectionBarCategory.MIXED,
    allLocked: Boolean = false,
    hasTextSelection: Boolean = false,
    hasShapeSelection: Boolean = false,
    showStyleButton: Boolean = true,
    canEditContent: Boolean = false,
    editActionLabel: String = "Edit",
    selectedColorArgb: Int = 0xFF2563EB.toInt(),
    selectedSizeValue: Float? = null,
    sizeValueRange: ClosedFloatingPointRange<Float> = 1f..48f,
    selectedOverallOpacity: Float? = null,
    onColor: () -> Unit = {},
    onColorPickDirect: ((Int) -> Unit)? = null,
    onSizeChange: ((Float) -> Unit)? = null,
    onOverallOpacityChange: ((Float) -> Unit)? = null,
    onEditContent: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onBringFront: () -> Unit,
    onBringForward: () -> Unit = onBringFront,
    onSendBack: () -> Unit,
    onSendBackward: () -> Unit = onSendBack,
    onFlipHorizontal: (() -> Unit)? = null,
    onFlipVertical: (() -> Unit)? = null,
    onLock: () -> Unit,
    onGroup: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPaste: () -> Unit,
    onConvertToText: (() -> Unit)? = null,
    onDelete: () -> Unit,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var showLayerMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val allowEditButton = canEditContent && onEditContent != null
    val allowFlip = selectionCategory != SelectionBarCategory.PIN &&
        selectionCategory != SelectionBarCategory.IMAGE

    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val barRadius = designSpec.popupRadiusDp.coerceAtMost(20.dp)
    val barShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, barRadius)
    Surface(
        shape = barShape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        modifier = modifier
            .slateStyledSurface(
                shape = barShape,
                baseColor = slateTheme.dockBg,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = barRadius,
                borderColor = slateTheme.dockBorder,
                glowColor = slateTheme.accent
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // 1. Unified Edit (✏️) (#15 & #18: same standard Edit icon for all object types including Image)
            if (allowEditButton && onEditContent != null) {
                TooltipIconButton(
                    icon = Icons.Default.Edit,
                    tooltip = editActionLabel,
                    buttonSize = 36.dp,
                    onClick = onEditContent
                )
            }

            // 2. Layers (Bring to Front, Bring Forward, Send Backward, Send to Back)
            Box {
                TooltipIconButton(AppIcons.FlipToFront, "Layers", buttonSize = 36.dp) {
                    showLayerMenu = true
                }
                SlateDropdownMenu(
                    expanded = showLayerMenu,
                    onDismissRequest = { showLayerMenu = false },
                    isFullscreen = isFullscreen
                ) {
                    SlateMenuItem(
                        text = { Text("Bring to Front") },
                        leadingIcon = { Icon(AppIcons.FlipToFront, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showLayerMenu = false; onBringFront() }
                    )
                    SlateMenuItem(
                        text = { Text(s.bringForward) },
                        leadingIcon = { Icon(AppIcons.ArrowUpward, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showLayerMenu = false; onBringForward() }
                    )
                    SlateMenuItem(
                        text = { Text(s.sendBackward) },
                        leadingIcon = { Icon(AppIcons.ArrowDownward, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showLayerMenu = false; onSendBackward() }
                    )
                    SlateMenuItem(
                        text = { Text("Send to Back") },
                        leadingIcon = { Icon(AppIcons.FlipToBack, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showLayerMenu = false; onSendBack() }
                    )
                }
            }

            // 3. Lock / Unlock (middle Palette/Opacity button removed per #15; Edit handles all style & opacity)
            TooltipIconButton(
                icon = if (allLocked) Icons.Default.Lock else AppIcons.LockOpen,
                tooltip = if (allLocked) "Unlock" else "Lock",
                selected = allLocked,
                buttonSize = 36.dp,
                onClick = onLock
            )

            // 4. Overflow (...)
            Box {
                TooltipIconButton(Icons.Default.MoreVert, s.moreOptions, buttonSize = 36.dp) {
                    showMoreMenu = true
                }
                SlateDropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    isFullscreen = isFullscreen
                ) {
                    if (onDuplicate != null) {
                        SlateMenuItem(
                            text = { Text(s.duplicate) },
                            leadingIcon = { Icon(AppIcons.NoteAdd, null, modifier = Modifier.size(18.dp)) },
                            onClick = { showMoreMenu = false; onDuplicate() }
                        )
                    }
                    SlateMenuItem(
                        text = { Text(s.copy) },
                        leadingIcon = { Icon(AppIcons.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showMoreMenu = false; onCopy() }
                    )
                    SlateMenuItem(
                        text = { Text("Cut") },
                        leadingIcon = { Icon(AppIcons.ContentCut, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showMoreMenu = false; onCut() }
                    )
                    SlateMenuItem(
                        text = { Text("Paste") },
                        leadingIcon = { Icon(AppIcons.ContentPaste, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showMoreMenu = false; onPaste() }
                    )
                    if (allowFlip && onFlipHorizontal != null) {
                        SlateMenuItem(
                            text = { Text(s.flipHorizontal) },
                            leadingIcon = { Icon(AppIcons.SwapHoriz, null, modifier = Modifier.size(18.dp)) },
                            onClick = { showMoreMenu = false; onFlipHorizontal() }
                        )
                    }
                    if (allowFlip && onFlipVertical != null) {
                        SlateMenuItem(
                            text = { Text(s.flipVertical) },
                            leadingIcon = { Icon(AppIcons.FlipToFront, null, modifier = Modifier.size(18.dp)) },
                            onClick = { showMoreMenu = false; onFlipVertical() }
                        )
                    }
                    if (count >= 2 && selectionCategory != SelectionBarCategory.PIN) {
                        SlateMenuItem(
                            text = { Text("Group") },
                            leadingIcon = { Icon(AppIcons.GroupWork, null, modifier = Modifier.size(18.dp)) },
                            onClick = { showMoreMenu = false; onGroup() }
                        )
                    }
                    HorizontalDivider()
                    SlateMenuItem(
                        text = { Text(s.delete, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                        onClick = { showMoreMenu = false; onDelete() }
                    )
                }
            }
        }
    }
}

private fun queryDisplayNameForUri(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "Selected file"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportDocumentInEditorDialog(
    availableDocs: List<DocumentEntity>,
    currentPageIndex: Int,
    totalPages: Int,
    defaultInsertAt: Int,
    isFullscreen: Boolean = false,
    onImportSelection: (externalUris: List<Uri>, libraryDoc: DocumentEntity?, insertAt: Int, pageRangeText: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    // No default selection: confirming must never silently import the
    // first document in the list.
    var selectedDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var externalUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pageRangeText by remember { mutableStateOf("") }
    var positionChoice by remember { mutableStateOf("CUSTOM") }
    var customPageNum by remember { mutableStateOf((defaultInsertAt + 1).coerceIn(1, totalPages + 1).toString()) }

    val safLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            externalUris = uris
            selectedDoc = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val maxDialogH = (LocalConfiguration.current.screenHeightDp * 0.90f).coerceAtLeast(240f).dp
        val designSpec = LocalDesignTheme.current
        val slateTheme = LocalSlateTheme.current
        val dialogShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
        Surface(
            shape = dialogShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .imePadding()
                .fillMaxWidth(0.92f)
                .widthIn(max = 480.dp)
                .heightIn(max = maxDialogH)
                .slateStyledSurface(
                    shape = dialogShape,
                    baseColor = slateTheme.popupBg,
                    accentColor = slateTheme.accent,
                    isPopupOrDock = true
                )
                .slateBorderEffect(
                    cornerRadiusDp = designSpec.popupRadiusDp,
                    borderColor = slateTheme.dockBorder,
                    glowColor = slateTheme.accent
                )
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.importLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    SlateIconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                    }
                }

                SlateOutlinedButton(
                    onClick = { safLauncher.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        if (externalUris.isNotEmpty()) Icons.Default.Check else AppIcons.FileOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (externalUris.isNotEmpty()) {
                            if (externalUris.size == 1) queryDisplayNameForUri(context, externalUris.first())
                            else "${externalUris.size} files selected"
                        } else {
                            "PDF / Image / Word / PPT"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (availableDocs.isNotEmpty()) {
                    Text("App Library:", style = MaterialTheme.typography.labelMedium, color = slateTheme.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableDocs.forEach { doc ->
                            SlateToggleChip(
                                checked = selectedDoc?.id == doc.id && externalUris.isEmpty(),
                                onClick = { selectedDoc = doc; externalUris = emptyList() },
                                label = doc.name
                            )
                        }
                    }
                }

                Text("Insert Position:", style = MaterialTheme.typography.labelMedium, color = slateTheme.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "START" to "Start",
                        "BEFORE" to "Before p.${currentPageIndex + 1}",
                        "AFTER" to "After p.${currentPageIndex + 1}",
                        "END" to "End",
                        "CUSTOM" to "Page #"
                    ).forEach { (k, lbl) ->
                        SlateToggleChip(checked = positionChoice == k, onClick = { positionChoice = k }, label = lbl)
                    }
                }
                if (positionChoice == "CUSTOM") {
                    OutlinedTextField(
                        value = customPageNum,
                        onValueChange = { customPageNum = it.filter { c -> c.isDigit() } },
                        label = { Text("Insert at Page (1..${totalPages + 1})") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = pageRangeText,
                    onValueChange = { pageRangeText = it },
                    label = { Text("PDF Page Range (optional, e.g. 1-3, 5)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SlateTextButton(onClick = onDismiss) { Text(s.cancel) }
                    Spacer(Modifier.width(8.dp))
                    SlatePrimaryButton(
                        onClick = {
                            val insertPos = when (positionChoice) {
                                "START" -> 0
                                "BEFORE" -> currentPageIndex
                                "AFTER" -> currentPageIndex + 1
                                "END" -> totalPages
                                else -> ((customPageNum.toIntOrNull() ?: (defaultInsertAt + 1)) - 1).coerceIn(0, totalPages)
                            }
                            onImportSelection(externalUris, if (externalUris.isEmpty()) selectedDoc else null, insertPos, pageRangeText)
                            onDismiss()
                        },
                        enabled = externalUris.isNotEmpty() || selectedDoc != null,
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(s.confirm) }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun PageLayoutDialog(
    currentLayout: PageLayoutConfig,
    isInAppDocument: Boolean = false,
    currentCoverStyle: NotebookCoverStyle = NotebookCoverStyle.CLASSIC_BLUE,
    customPageColors: List<Int> = com.example.data.preferences.SettingsRepository.DefaultPageQuickPalette,
    onAddCustomPageColor: (Int) -> Unit = {},
    onRemoveCustomPageColor: (Int) -> Unit = {},
    onResetPageColors: () -> Unit = {},
    customSizes: List<com.example.model.CustomPageSizeSpec> = emptyList(),
    onAddCustomSize: (com.example.model.CustomPageSizeSpec) -> Unit = {},
    onDeleteCustomSize: (String) -> Unit = {},
    isFullscreen: Boolean = false,
    onApplyCover: ((NotebookCoverStyle) -> Unit)? = null,
    onApply: (PageLayoutConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var pageSize by remember(currentLayout) { mutableStateOf(currentLayout.pageSize) }
    var orientation by remember(currentLayout) { mutableStateOf(currentLayout.orientation) }
    var template by remember(currentLayout) { mutableStateOf(currentLayout.template) }
    var pageColorArgb by remember(currentLayout) { mutableStateOf(currentLayout.pageColorArgb) }
    var selectedCustomSize by remember(currentLayout, customSizes) {
        mutableStateOf(
            if (currentLayout.customSizeWidthPt != null && currentLayout.customSizeHeightPt != null) {
                customSizes.find {
                    val (pw, ph) = it.toPdfPoints()
                    kotlin.math.abs(pw - currentLayout.customSizeWidthPt) < 1f &&
                        kotlin.math.abs(ph - currentLayout.customSizeHeightPt) < 1f
                }
            } else null
        )
    }
    var includeCover by remember(currentCoverStyle) { mutableStateOf(currentCoverStyle != NotebookCoverStyle.NONE) }
    var chosenCover by remember(currentCoverStyle) { mutableStateOf(if (currentCoverStyle == NotebookCoverStyle.NONE) NotebookCoverStyle.CLASSIC_BLUE else currentCoverStyle) }
    var showColorBoard by remember { mutableStateOf(false) }
    var editingCustomColors by remember { mutableStateOf(false) }
    var showCustomSizeBuilder by remember { mutableStateOf(false) }

    val allPageColors = customPageColors.ifEmpty { listOf(0xFFFFFFFF.toInt()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        com.example.ui.theme.EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val maxLayoutH = (LocalConfiguration.current.screenHeightDp * 0.90f).coerceAtLeast(240f).dp
        val slateTheme = LocalSlateTheme.current
        val designSpec = LocalDesignTheme.current
        val layoutDialogShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
        Surface(
            shape = layoutDialogShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .imePadding()
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .heightIn(max = maxLayoutH)
                .slateStyledSurface(
                    shape = layoutDialogShape,
                    baseColor = slateTheme.popupBg,
                    accentColor = slateTheme.accent,
                    isPopupOrDock = true
                )
                .slateBorderEffect(
                    cornerRadiusDp = designSpec.popupRadiusDp,
                    borderColor = slateTheme.dockBorder,
                    glowColor = slateTheme.accent
                )
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.pageLayoutTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    SlateIconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                    }
                }

                AnimatedPaperStagePreview(
                    size = pageSize,
                    orientation = orientation,
                    template = template,
                    cover = if (isInAppDocument && includeCover) chosenCover else NotebookCoverStyle.NONE,
                    title = "",
                    pageColorArgb = pageColorArgb,
                    customSpec = selectedCustomSize
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.pageColorLabel, style = MaterialTheme.typography.labelMedium, color = slateTheme.muted)
                    val layoutChipShp = resolveUiShape(LocalThemeCustomization.current.buttonShape, 16.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (editingCustomColors) {
                            Surface(
                                onClick = { onResetPageColors() },
                                shape = layoutChipShp,
                                color = slateTheme.solidSurface2,
                                contentColor = slateTheme.text,
                                border = BorderStroke(1.dp, slateTheme.border)
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Surface(
                            onClick = { editingCustomColors = !editingCustomColors },
                            shape = layoutChipShp,
                            color = if (editingCustomColors) slateTheme.dockActiveBg else slateTheme.solidSurface2,
                            contentColor = if (editingCustomColors) slateTheme.accentFg else slateTheme.text,
                            border = BorderStroke(1.dp, if (editingCustomColors) Color.White.copy(alpha = 0.18f) else slateTheme.border)
                        ) {
                            Text(
                                text = if (editingCustomColors) "Done" else "Edit",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allPageColors.forEach { argb ->
                        RemovableQuickSwatch(
                            colorArgb = argb,
                            selected = pageColorArgb == argb,
                            showDelete = editingCustomColors && allPageColors.size > 1,
                            onSelect = { pageColorArgb = argb },
                            onDelete = {
                                onRemoveCustomPageColor(argb)
                                if (pageColorArgb == argb) {
                                    pageColorArgb = allPageColors.firstOrNull { it != argb } ?: 0xFFFFFFFF.toInt()
                                }
                            }
                        )
                    }
                    Surface(
                        onClick = { showColorBoard = true },
                        shape = resolveUiShape(LocalThemeCustomization.current.buttonShape, 16.dp),
                        color = slateTheme.solidSurface2,
                        contentColor = slateTheme.text,
                        border = BorderStroke(1.dp, slateTheme.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(16.dp))
                            Text(s.colorBoardTitle, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.pageSizeLabel, style = MaterialTheme.typography.labelMedium, color = slateTheme.muted)
                    Surface(
                        onClick = { showCustomSizeBuilder = true },
                        shape = resolveUiShape(LocalThemeCustomization.current.buttonShape, 16.dp),
                        color = slateTheme.dockActiveBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Text(
                            "+ Custom Size",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = slateTheme.accentFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PageSizeOption.entries.forEach { opt ->
                        PageSizeMiniCard(
                            option = opt,
                            selected = selectedCustomSize == null && pageSize == opt,
                            onClick = { selectedCustomSize = null; pageSize = opt },
                            modifier = Modifier.width(74.dp)
                        )
                    }
                    customSizes.forEach { cs ->
                        val isCsSel = selectedCustomSize?.id == cs.id
                        Surface(
                            onClick = { selectedCustomSize = cs },
                            shape = resolveUiShape(LocalThemeCustomization.current.buttonShape, 16.dp),
                            color = if (isCsSel) slateTheme.dockActiveBg else slateTheme.surface2,
                            contentColor = if (isCsSel) slateTheme.accentFg else slateTheme.text,
                            border = BorderStroke(1.dp, if (isCsSel) Color.White.copy(alpha = 0.18f) else slateTheme.border),
                            modifier = Modifier.width(86.dp).height(68.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                SlateIconButton(
                                    onClick = {
                                        onDeleteCustomSize(cs.id)
                                        if (isCsSel) selectedCustomSize = null
                                    },
                                    modifier = Modifier.align(Alignment.TopEnd).size(16.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Delete", modifier = Modifier.size(11.dp))
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.CenterStart),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(cs.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(cs.subtitleLabel(), style = MaterialTheme.typography.labelSmall, color = if (isCsSel) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Text(s.pageOrientationLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PageOrientation.entries.forEach { opt ->
                        OrientationMiniCard(
                            orientation = opt,
                            selected = orientation == opt,
                            onClick = { orientation = opt },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(s.pageTemplateLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PageTemplate.entries.forEach { opt ->
                        PageTemplateMiniCard(
                            template = opt,
                            selected = template == opt,
                            onClick = { template = opt },
                            modifier = Modifier.width(68.dp)
                        )
                    }
                }

                if (isInAppDocument && onApplyCover != null) {
                    Text(s.coverPhotoLabel, style = MaterialTheme.typography.labelMedium, color = slateTheme.muted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SlateToggleChip(
                            checked = includeCover,
                            onClick = { includeCover = true },
                            label = s.yesLabel,
                            modifier = Modifier.weight(1f)
                        )
                        SlateToggleChip(
                            checked = !includeCover,
                            onClick = { includeCover = false },
                            label = s.noLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (includeCover) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NotebookCoverStyle.entries.filter { it != NotebookCoverStyle.NONE }.forEach { opt ->
                                NotebookCoverMiniCard(
                                    style = opt,
                                    selected = chosenCover == opt,
                                    onClick = { chosenCover = opt },
                                    modifier = Modifier.width(72.dp)
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SlateTextButton(onClick = onDismiss) { Text(s.cancel) }
                    Spacer(Modifier.width(8.dp))
                    SlatePrimaryButton(
                        onClick = {
                            val csPts = selectedCustomSize?.toPdfPoints()
                            onApply(
                                PageLayoutConfig(
                                    pageSize = pageSize,
                                    orientation = orientation,
                                    template = template,
                                    pageColorArgb = pageColorArgb,
                                    customSizeWidthPt = csPts?.first,
                                    customSizeHeightPt = csPts?.second,
                                    customSizeLabel = selectedCustomSize?.let { "${it.name} (${it.subtitleLabel()})" }
                                )
                            )
                            if (isInAppDocument) {
                                // NONE removes an existing cover page.
                                onApplyCover?.invoke(if (includeCover) chosenCover else NotebookCoverStyle.NONE)
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(s.save) }
                }
            }
        }
    }

    if (showCustomSizeBuilder) {
        CustomPageSizeBuilderDialog(
            isFullscreen = isFullscreen,
            onAdd = { spec ->
                onAddCustomSize(spec)
                selectedCustomSize = spec
                showCustomSizeBuilder = false
            },
            onDismiss = { showCustomSizeBuilder = false }
        )
    }

    if (showColorBoard) {
        ColorPickerDialog(
            initialColorArgb = pageColorArgb,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onSelectColor = { picked ->
                onAddCustomPageColor(picked)
                pageColorArgb = picked
            },
            onDismiss = { showColorBoard = false }
        )
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContinuousVoiceOverlayBar(
    voiceListening: Boolean,
    voicePaused: Boolean,
    voiceRms: Float,
    voicePartialText: String,
    voiceErrorText: String?,
    voiceLangMode: String,
    onSelectVoiceLangMode: ((String) -> Unit)? = null,
    onPause: (() -> Unit)? = null,
    onResume: (() -> Unit)? = null,
    onStop: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val designSpec = LocalDesignTheme.current
    val visible = voiceListening || voicePaused || !voiceErrorText.isNullOrBlank()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
        exit = fadeOut(tween(160)) + shrinkVertically(tween(180)),
        modifier = modifier
    ) {
        val inf = rememberInfiniteTransition(label = "geminiVoiceShimmer")
        val wavePhase by inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * kotlin.math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200),
                repeatMode = RepeatMode.Restart
            ),
            label = "voicePhase"
        )

        val borderBrush = when {
            voiceListening -> Brush.horizontalGradient(
                listOf(Color(0xFF4285F4), Color(0xFF8B5CF6), Color(0xFFEC4899))
            )
            voicePaused -> Brush.horizontalGradient(
                listOf(Color(0xFFF59E0B), Color(0xFFD97706))
            )
            else -> Brush.horizontalGradient(
                listOf(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
            )
        }

        val statusTitle = when {
            voiceListening -> s.voiceListeningContinuous
            voicePaused -> s.voicePausedLabel
            else -> voiceErrorText.orEmpty()
        }

        Surface(
            shape = RoundedCornerShape(designSpec.smallRadiusDp),
            color = if (voiceListening) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
            } else if (voicePaused) {
                Color(0xFFF59E0B).copy(alpha = 0.10f)
            } else {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            },
            border = BorderStroke(if (voiceListening) 1.5.dp else 1.dp, borderBrush),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Animated Gemini-style Mic & 7-bar RMS waveform
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    voiceListening -> Color(0xFF4285F4)
                                    voicePaused -> Color(0xFFF59E0B)
                                    else -> MaterialTheme.colorScheme.error
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.Mic,
                            contentDescription = statusTitle,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (voiceListening || voicePaused) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                            modifier = Modifier.height(20.dp)
                        ) {
                            val clampedRms = voiceRms.coerceIn(0f, 1f)
                            for (i in 0 until 7) {
                                val env = 1f - (kotlin.math.abs(i - 3) / 4.2f)
                                val osc = if (voiceListening) {
                                    0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(wavePhase + i * 0.75f))
                                } else 0.18f
                                val normH = (0.18f + (clampedRms * 0.62f + osc * 0.38f) * env)
                                    .coerceIn(0.18f, 1f)
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height((4f + 16f * normH).dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            when {
                                                voicePaused -> Color(0xFFF59E0B)
                                                i % 3 == 0 -> Color(0xFF4285F4)
                                                i % 3 == 1 -> Color(0xFF8B5CF6)
                                                else -> Color(0xFFEC4899)
                                            }
                                        )
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                voiceListening -> MaterialTheme.colorScheme.primary
                                voicePaused -> Color(0xFFB45309)
                                else -> MaterialTheme.colorScheme.error
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (voicePartialText.isNotBlank()) {
                            Text(
                                text = "“${voicePartialText.trim()}”",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (!voiceErrorText.isNullOrBlank() && (voiceListening || voicePaused)) {
                            Text(
                                text = voiceErrorText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onSelectVoiceLangMode != null) {
                        val nextMode = when (voiceLangMode) {
                            "BN_EN" -> "BN"
                            "BN" -> "EN"
                            else -> "BN_EN"
                        }
                        val langLbl = when (voiceLangMode) {
                            "BN" -> "Bangla"
                            "EN" -> "English"
                            else -> "Auto BN+EN"
                        }
                        Surface(
                            onClick = { onSelectVoiceLangMode(nextMode) },
                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = langLbl,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (voiceListening && onPause != null) {
                        Surface(
                            onClick = onPause,
                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                            color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B))
                        ) {
                            Text(
                                text = s.voicePauseBtn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFB45309),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else if ((voicePaused || !voiceErrorText.isNullOrBlank()) && onResume != null) {
                        Surface(
                            onClick = onResume,
                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                            color = Color(0xFF4285F4).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFF4285F4))
                        ) {
                            Text(
                                text = s.voiceResumeBtn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2563EB),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (onStop != null) {
                        Surface(
                            onClick = onStop,
                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(
                                text = s.voiceStopBtn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

