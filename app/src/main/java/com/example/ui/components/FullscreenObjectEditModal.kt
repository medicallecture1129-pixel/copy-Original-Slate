package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentEntity
import com.example.data.preferences.PaletteTarget
import com.example.model.AnnotationType
import com.example.model.HighlighterMode
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundSpec
import com.example.model.PenStyle
import com.example.model.ShapeGeometryRules
import com.example.model.ShapeKind
import com.example.model.StampKind
import com.example.model.StrokeDashStyle
import com.example.model.StrokePoint
import com.example.model.TextAlignChoice
import com.example.model.TextFontChoice
import com.example.model.TextVerticalAlign
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.PresetHighlighterPalette
import com.example.ui.theme.PresetInkPalette
import com.example.ui.theme.PresetShapeFillPalette
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateToggleChip
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.toSlateToolIconKind
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Fullscreen Unified Object Edit Modal (#15, #16, #17, #19, #20, #21, #22)
 * Top ~33%: Live Object Preview Box on active page paper background.
 * Bottom ~67%: Full creation features + Overall Opacity (10%..100%) slider.
 * Tapping outside / top preview box auto-saves & dismisses.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullscreenObjectEditModal(
    selectedAnnotations: List<PageAnnotation>,
    pageBackground: PageBackgroundSpec?,
    nightMode: Boolean,
    totalPages: Int,
    otherDocs: List<DocumentEntity>,
    penCustomColors: List<Int>,
    highlighterCustomColors: List<Int>,
    shapeStrokeCustomColors: List<Int>,
    shapeFillCustomColors: List<Int>,
    textCustomColors: List<Int>,
    textHighlightCustomColors: List<Int>,
    textBgCustomColors: List<Int>,
    textBorderCustomColors: List<Int>,
    insertIconCustomColors: List<Int>,
    isFullscreen: Boolean,
    voiceLangMode: String = "BN_EN",
    voiceListening: Boolean = false,
    voicePaused: Boolean = false,
    voiceRms: Float = 0f,
    voicePartialText: String = "",
    voiceErrorText: String? = null,
    onCycleVoiceLangMode: () -> Unit = {},
    onSelectVoiceLangMode: ((String) -> Unit)? = null,
    onPauseVoice: (() -> Unit)? = null,
    onResumeVoice: (() -> Unit)? = null,
    onStopVoice: (() -> Unit)? = null,
    onVoiceInputRequest: ((String) -> Unit) -> Unit = {},
    onAddCustomColor: (PaletteTarget, Int) -> Unit = { _, _ -> },
    onFollowLink: (targetDocId: String?, targetPageIdx: Int) -> Unit = { _, _ -> },
    onFollowUrl: (String) -> Unit = {},
    onReRecordVoiceNote: ((PageAnnotation) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onSave: (List<PageAnnotation>) -> Unit,
    onDismiss: () -> Unit
) {
    val first = selectedAnnotations.firstOrNull() ?: return
    val s = LocalAppStrings.current
    val single = selectedAnnotations.singleOrNull()
    val primaryType = first.type

    var colorArgb by remember(first.id) { mutableIntStateOf(first.colorArgb) }
    var strokeWidth by remember(first.id) { mutableFloatStateOf(first.strokeWidth) }
    var opacity by remember(first.id) { mutableFloatStateOf(first.opacity.coerceIn(0.1f, 1f)) }
    var penStyle by remember(first.id) { mutableStateOf(first.penStyle) }
    var dashStyle by remember(first.id) { mutableStateOf(first.dashStyle) }
    var hlMode by remember(first.id) { mutableStateOf(first.highlighterMode) }
    var hlWaveAmp by remember(first.id) { mutableFloatStateOf(first.highlighterWaveAmplitude) }
    var rotationDeg by remember(first.id) { mutableFloatStateOf(first.rotationDeg) }
    var flipX by remember(first.id) { mutableStateOf(first.flipX) }
    var flipY by remember(first.id) { mutableStateOf(first.flipY) }

    // Text Box states
    var textContent by remember(first.id) { mutableStateOf(first.text) }
    var fontChoice by remember(first.id) { mutableStateOf(first.fontChoice) }
    var fontSizeSp by remember(first.id) { mutableFloatStateOf(first.fontSizeSp.coerceIn(4f, 120f)) }
    var isBold by remember(first.id) { mutableStateOf(first.isBold) }
    var isItalic by remember(first.id) { mutableStateOf(first.isItalic) }
    var isUnderline by remember(first.id) { mutableStateOf(first.isUnderline) }
    var textAlign by remember(first.id) { mutableStateOf(first.textAlign) }
    var textVAlign by remember(first.id) { mutableStateOf(first.textVerticalAlign) }
    var textHighlightColor by remember(first.id) { mutableStateOf(first.textHighlightColorArgb) }
    var boxBgColor by remember(first.id) { mutableStateOf(first.boxBgColorArgb) }
    var boxBgOpacity by remember(first.id) { mutableFloatStateOf(first.boxBgOpacity) }
    var boxBorderColor by remember(first.id) { mutableStateOf(first.boxBorderColorArgb) }
    var boxBorderWidth by remember(first.id) { mutableFloatStateOf(first.boxBorderWidth) }

    // Shape states
    var shapeKind by remember(first.id) { mutableStateOf(first.shapeKind) }
    var fillColorArgb by remember(first.id) { mutableStateOf(first.fillColorArgb) }
    var fillOpacity by remember(first.id) { mutableFloatStateOf(first.fillOpacity) }
    var showCenterPoint by remember(first.id) { mutableStateOf(first.showCenterPoint) }
    var centerColorArgb by remember(first.id) { mutableStateOf(first.centerPointColorArgb) }
    var showCircumcircle by remember(first.id) { mutableStateOf(first.showCircumcircle) }
    var circumColorArgb by remember(first.id) { mutableStateOf(first.circumcircleColorArgb) }
    var circumDash by remember(first.id) { mutableStateOf(first.circumcircleDashStyle) }
    var circumWidth by remember(first.id) { mutableFloatStateOf(first.circumcircleStrokeWidth ?: 2f) }
    var showIncircle by remember(first.id) { mutableStateOf(first.showIncircle) }
    var incircleColorArgb by remember(first.id) { mutableStateOf(first.incircleColorArgb) }
    var incircleDash by remember(first.id) { mutableStateOf(first.incircleDashStyle) }
    var incircleWidth by remember(first.id) { mutableFloatStateOf(first.incircleStrokeWidth ?: 2f) }

    // Stamp & Sticker states
    var stampKind by remember(first.id) { mutableStateOf(first.stampKind) }

    // Image states
    var imageBrightness by remember(first.id) { mutableFloatStateOf(first.imageBrightness) }
    var imageContrast by remember(first.id) { mutableFloatStateOf(first.imageContrast) }
    var imageSaturation by remember(first.id) { mutableFloatStateOf(first.imageSaturation) }
    var imageCornerRadius by remember(first.id) { mutableFloatStateOf(first.imageCornerRadiusDp) }

    // Link states
    val initLinkTab = when {
        !first.targetUrl.isNullOrBlank() -> 2
        first.targetDocumentId != null -> 1
        else -> 0
    }
    var linkTab by remember(first.id) { mutableIntStateOf(initLinkTab) }
    var linkPage by remember(first.id) { mutableStateOf(((first.targetPageIndex ?: 0) + 1).toString()) }
    // No firstOrNull() fallback: if the original target is gone (or not
    // in the picker list), keep it unset instead of silently retargeting
    // the link to an unrelated document on save.
    var linkDoc by remember(first.id) { mutableStateOf(otherDocs.find { it.id == first.targetDocumentId }) }
    var linkUrl by remember(first.id) { mutableStateOf(first.targetUrl ?: "https://") }

    var activeColorBoardTag by remember { mutableStateOf<String?>(null) }

    fun buildUpdatedList(): List<PageAnnotation> {
        return selectedAnnotations.map { ann ->
            val rotDelta = rotationDeg - first.rotationDeg
            val nextRot = (ann.rotationDeg + rotDelta + 360f) % 360f
            val doFlipX = flipX != first.flipX
            val doFlipY = flipY != first.flipY
            when (ann.type) {
                AnnotationType.INK_STROKE -> ann.copy(
                    colorArgb = colorArgb,
                    strokeWidth = strokeWidth.coerceIn(0.25f, 48f),
                    opacity = opacity.coerceIn(0.1f, 1f),
                    penStyle = penStyle,
                    dashStyle = dashStyle
                )
                AnnotationType.HIGHLIGHTER -> ann.copy(
                    colorArgb = colorArgb,
                    strokeWidth = strokeWidth.coerceIn(2f, 64f),
                    opacity = opacity.coerceIn(0.1f, 1f),
                    highlighterMode = hlMode,
                    highlighterWaveAmplitude = hlWaveAmp
                )
                AnnotationType.SHAPE -> ann.copy(
                    shapeKind = if (single != null) shapeKind else ann.shapeKind,
                    colorArgb = colorArgb,
                    strokeWidth = strokeWidth.coerceIn(0.5f, 36f),
                    dashStyle = dashStyle,
                    fillColorArgb = fillColorArgb,
                    fillOpacity = fillOpacity.coerceIn(0f, 1f),
                    opacity = opacity.coerceIn(0.1f, 1f),
                    showCenterPoint = showCenterPoint,
                    centerPointColorArgb = centerColorArgb,
                    showCircumcircle = showCircumcircle,
                    circumcircleColorArgb = circumColorArgb,
                    circumcircleDashStyle = circumDash,
                    circumcircleStrokeWidth = circumWidth,
                    showIncircle = showIncircle,
                    incircleColorArgb = incircleColorArgb,
                    incircleDashStyle = incircleDash,
                    incircleStrokeWidth = incircleWidth
                )
                AnnotationType.TEXT_BOX -> ann.copy(
                    text = if (single != null) textContent else ann.text,
                    fontChoice = fontChoice,
                    fontSizeSp = fontSizeSp.coerceIn(4f, 120f),
                    isBold = isBold,
                    isItalic = isItalic,
                    isUnderline = isUnderline,
                    textAlign = textAlign,
                    textVerticalAlign = textVAlign,
                    colorArgb = colorArgb,
                    textHighlightColorArgb = textHighlightColor,
                    boxBgColorArgb = boxBgColor,
                    boxBgOpacity = boxBgOpacity.coerceIn(0f, 1f),
                    boxBorderColorArgb = boxBorderColor,
                    boxBorderWidth = boxBorderWidth.coerceIn(0f, 10f),
                    opacity = opacity.coerceIn(0.1f, 1f)
                )
                AnnotationType.SIGNATURE -> ann.copy(
                    colorArgb = colorArgb,
                    strokeWidth = strokeWidth.coerceIn(1f, 14f),
                    opacity = opacity.coerceIn(0.1f, 1f),
                    rotationDeg = nextRot,
                    flipX = if (doFlipX) !ann.flipX else ann.flipX,
                    flipY = if (doFlipY) !ann.flipY else ann.flipY
                )
                AnnotationType.STAMP -> ann.copy(
                    stampKind = if (single != null) stampKind else ann.stampKind,
                    text = if (single == null) ann.text else when {
                        // DATE stamps carry the date in text; editing must
                        // not overwrite it with the literal word "DATE".
                        stampKind == StampKind.DATE && ann.stampKind == StampKind.DATE &&
                            ann.text.isNotBlank() && ann.text != StampKind.DATE.name -> ann.text
                        stampKind == StampKind.DATE ->
                            java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
                                .format(java.util.Date(ann.createdAt))
                        else -> stampKind?.name ?: ann.text
                    },
                    colorArgb = colorArgb,
                    opacity = opacity.coerceIn(0.1f, 1f),
                    rotationDeg = nextRot,
                    flipX = if (doFlipX) !ann.flipX else ann.flipX,
                    flipY = if (doFlipY) !ann.flipY else ann.flipY
                )
                AnnotationType.STICKER, AnnotationType.RESOURCE_OBJECT -> ann.copy(
                    colorArgb = colorArgb,
                    opacity = opacity.coerceIn(0.1f, 1f),
                    rotationDeg = nextRot,
                    flipX = if (doFlipX) !ann.flipX else ann.flipX,
                    flipY = if (doFlipY) !ann.flipY else ann.flipY
                )
                AnnotationType.STICKY_NOTE -> ann.copy(
                    text = if (single != null) textContent.ifBlank { ann.text } else ann.text,
                    colorArgb = colorArgb,
                    opacity = opacity.coerceIn(0.1f, 1f)
                )
                AnnotationType.IMAGE -> ann.copy(
                    opacity = opacity.coerceIn(0.1f, 1f),
                    rotationDeg = nextRot,
                    flipX = if (doFlipX) !ann.flipX else ann.flipX,
                    flipY = if (doFlipY) !ann.flipY else ann.flipY,
                    imageBrightness = imageBrightness.coerceIn(-1f, 1f),
                    imageContrast = imageContrast.coerceIn(0.2f, 2.5f),
                    imageSaturation = imageSaturation.coerceIn(0f, 2.5f),
                    imageCornerRadiusDp = imageCornerRadius.coerceIn(0f, 64f)
                )
                AnnotationType.INTERNAL_LINK -> {
                    val rawPIdx = ((linkPage.toIntOrNull() ?: 1) - 1).coerceAtLeast(0)
                    val pIdx = if (linkTab == 0) {
                        rawPIdx.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                    } else rawPIdx
                    when (linkTab) {
                        0 -> ann.copy(
                            text = if (single != null) textContent.ifBlank { "Page ${pIdx + 1}" } else ann.text,
                            targetDocumentId = null,
                            targetPageIndex = pIdx,
                            targetUrl = null,
                            colorArgb = colorArgb,
                            opacity = opacity.coerceIn(0.1f, 1f)
                        )
                        1 -> ann.copy(
                            text = if (single != null) textContent.ifBlank { linkDoc?.name ?: ann.text } else ann.text,
                            targetDocumentId = linkDoc?.id ?: ann.targetDocumentId,
                            targetPageIndex = pIdx,
                            targetUrl = null,
                            colorArgb = colorArgb,
                            opacity = opacity.coerceIn(0.1f, 1f)
                        )
                        else -> {
                            val trimmed = linkUrl.trim()
                            val normalized = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) trimmed else "https://$trimmed"
                            ann.copy(
                                text = if (single != null) textContent.ifBlank { normalized } else ann.text,
                                targetDocumentId = null,
                                targetPageIndex = 0,
                                targetUrl = normalized,
                                colorArgb = colorArgb,
                                opacity = opacity.coerceIn(0.1f, 1f)
                            )
                        }
                    }
                }
                AnnotationType.VOICE_NOTE -> ann.copy(
                    text = if (single != null) textContent.ifBlank { "Voice Note" } else ann.text,
                    colorArgb = colorArgb,
                    opacity = opacity.coerceIn(0.1f, 1f)
                )
                else -> ann.copy(
                    colorArgb = colorArgb,
                    opacity = opacity.coerceIn(0.1f, 1f)
                )
            }
        }
    }

    fun commitAndClose() {
        onSave(buildUpdatedList())
        onDismiss()
    }

    val previewItems = remember(
        selectedAnnotations, colorArgb, strokeWidth, opacity, penStyle, dashStyle, hlMode, hlWaveAmp,
        rotationDeg, flipX, flipY, textContent, fontChoice, fontSizeSp, isBold, isItalic, isUnderline,
        textAlign, textVAlign, textHighlightColor, boxBgColor, boxBgOpacity, boxBorderColor, boxBorderWidth,
        shapeKind, fillColorArgb, fillOpacity, showCenterPoint, centerColorArgb, showCircumcircle,
        circumColorArgb, circumDash, circumWidth, showIncircle, incircleColorArgb, incircleDash, incircleWidth,
        stampKind, linkTab, linkPage, linkDoc, linkUrl,
        imageBrightness, imageContrast, imageSaturation, imageCornerRadius
    ) { buildUpdatedList() }

    val textMeasurer = rememberTextMeasurer()
    val slateTheme = LocalSlateTheme.current

    Dialog(
        // Back / outside tap = Cancel. Only the Confirm button saves.
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        ) {
            val isLandscape = maxWidth > maxHeight || maxHeight < 520.dp
            val insetsMod = if (isFullscreen) {
                Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                )
            } else {
                Modifier.statusBarsPadding().navigationBarsPadding()
            }

            val paperBg = if (nightMode) Color(0xFF0F172A)
            else Color(pageBackground?.colorArgb ?: 0xFFFFFFFF.toInt())

            val previewCard: @Composable (Modifier) -> Unit = { cardModifier ->
                Surface(
                    shape = RoundedCornerShape(slateTheme.radii.cardDp.coerceAtMost(24f).dp),
                    color = paperBg,
                    border = BorderStroke(1.5.dp, slateTheme.dockBorder),
                    shadowElevation = 8.dp,
                    // Preview tap only consumes the touch; saving is Confirm-only.
                    modifier = cardModifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (primaryType == AnnotationType.STICKY_NOTE ||
                            primaryType == AnnotationType.INTERNAL_LINK ||
                            primaryType == AnnotationType.VOICE_NOTE
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center).padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(colorArgb).copy(alpha = opacity.coerceIn(0.1f, 1f)),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = when (primaryType) {
                                                AnnotationType.STICKY_NOTE -> AppIcons.Comment
                                                AnnotationType.INTERNAL_LINK -> AppIcons.Link
                                                else -> AppIcons.Mic
                                            },
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = opacity.coerceIn(0.1f, 1f)),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = textContent.ifBlank { primaryType.name.replace("_", " ") },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (nightMode) Color.White else Color(0xFF0F172A),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                                val normalizedPreviews = normalizePreviewAnnotations(previewItems)
                                normalizedPreviews.forEach { pAnn ->
                                    drawSingleAnnotation(
                                        ann = pAnn,
                                        textMeasurer = textMeasurer,
                                        nightMode = nightMode,
                                        imageBitmapProvider = null
                                    )
                                }
                            }
                        }

                        val badgeRadius = slateTheme.radii.btnDp.coerceAtMost(14f).dp
                        val badgeShape = RoundedCornerShape(badgeRadius)
                        Surface(
                            shape = badgeShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                                .slateStyledSurface(shape = badgeShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
                                .slateBorderEffect(cornerRadiusDp = badgeRadius, borderColor = slateTheme.dockBorder, glowColor = slateTheme.accent)
                        ) {
                            Text(
                                text = "Live Preview • Confirm to save, tap outside to cancel",
                                style = MaterialTheme.typography.labelSmall,
                                color = slateTheme.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            @Composable
            fun ControlsSheet(sheetModifier: Modifier, body: @Composable ColumnScope.() -> Unit) {
                val sheetRadius = slateTheme.radii.cardDp.coerceAtMost(24f).dp
                val sheetShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, sheetRadius)
                Surface(
                    shape = sheetShape,
                    color = Color.Transparent,
                    contentColor = slateTheme.text,
                    shadowElevation = 0.dp,
                    modifier = sheetModifier
                        .slateStyledSurface(shape = sheetShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
                        .slateBorderEffect(cornerRadiusDp = sheetRadius, borderColor = slateTheme.dockBorder, glowColor = slateTheme.accent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val titleText = when {
                                selectedAnnotations.size > 1 -> "Edit Selection (${selectedAnnotations.size})"
                                primaryType == AnnotationType.INK_STROKE -> "Edit Pen Stroke"
                                primaryType == AnnotationType.HIGHLIGHTER -> "Edit Highlighter"
                                primaryType == AnnotationType.SHAPE -> "Edit Shape"
                                primaryType == AnnotationType.TEXT_BOX -> "Edit Text Box"
                                primaryType == AnnotationType.SIGNATURE -> "Edit Signature"
                                primaryType == AnnotationType.STAMP -> "Edit Stamp"
                                primaryType == AnnotationType.STICKER -> "Edit Sticker"
                                primaryType == AnnotationType.RESOURCE_OBJECT -> "Edit Graphic"
                                primaryType == AnnotationType.STICKY_NOTE -> "Edit Sticky Note"
                                primaryType == AnnotationType.INTERNAL_LINK -> "Edit Link"
                                primaryType == AnnotationType.VOICE_NOTE -> "Edit Voice Note"
                                else -> "Edit Object"
                            }
                            Text(
                                titleText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (onDelete != null && single != null && (primaryType == AnnotationType.STICKY_NOTE || primaryType == AnnotationType.VOICE_NOTE)) {
                                    TextButton(onClick = { onDelete(); onDismiss() }) {
                                        Text(s.delete, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                TextButton(onClick = onDismiss) { Text(s.cancel) }
                                Button(onClick = { commitAndClose() }, shape = RoundedCornerShape(10.dp)) {
                                    Text(s.confirm)
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            content = body
                        )
                    }
                }
            }

            val controlsBody: @Composable ColumnScope.() -> Unit = {
                            // Overall Opacity Slider (Unified #15, #17, #18, #19, #20, #21, #22)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Opacity",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(72.dp)
                                )
                                Slider(
                                    value = opacity,
                                    onValueChange = { opacity = it },
                                    valueRange = 0.1f..1f,
                                    modifier = Modifier.weight(1f).height(26.dp)
                                )
                                Text(
                                    "${(opacity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(42.dp)
                                )
                            }

                            when (primaryType) {
                                AnnotationType.INK_STROKE -> {
                                    Text("Pen Style", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PenStyle.entries.forEach { st ->
                                            val lbl = if (st == PenStyle.HARD_TIPPED) "Hard-Tip" else st.name.lowercase().replaceFirstChar { it.uppercase() }
                                            SlateToggleChip(
                                                checked = penStyle == st,
                                                onClick = { penStyle = st },
                                                label = lbl,
                                                leadingContent = {
                                                    SlateToolSvgIcon(
                                                        kind = st.toSlateToolIconKind(),
                                                        dynamicColor = Color(colorArgb),
                                                        isSelected = penStyle == st,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                    Text("Stroke Line", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(StrokeDashStyle.SOLID to "Solid", StrokeDashStyle.DASHED to "Dashed", StrokeDashStyle.DOTTED to "Dotted").forEach { (ds, lbl) ->
                                            SlateToggleChip(checked = dashStyle == ds, onClick = { dashStyle = ds }, label = lbl)
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Color:",
                                        palette = (penCustomColors + PresetInkPalette).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "MAIN_INK" }
                                    )
                                    SizeSliderRow(
                                        label = "Size",
                                        value = strokeWidth,
                                        range = 0.25f..48f,
                                        unit = "px",
                                        onChange = { strokeWidth = it }
                                    )
                                }

                                AnnotationType.HIGHLIGHTER -> {
                                    Text("Mode", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        HighlighterMode.entries.forEach { m ->
                                            SlateToggleChip(
                                                checked = hlMode == m,
                                                onClick = { hlMode = m },
                                                label = m.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
                                            )
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Color:",
                                        palette = (highlighterCustomColors + PresetHighlighterPalette).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "HIGHLIGHTER" }
                                    )
                                    SizeSliderRow(
                                        label = "Width",
                                        value = strokeWidth,
                                        range = 4f..60f,
                                        unit = "px",
                                        onChange = { strokeWidth = it }
                                    )
                                    if (hlMode == HighlighterMode.SQUIGGLY || hlMode == HighlighterMode.WAVE_UNDERLINE) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Wave", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(72.dp))
                                            Slider(
                                                value = hlWaveAmp,
                                                onValueChange = { hlWaveAmp = it },
                                                valueRange = 1.5f..10f,
                                                modifier = Modifier.weight(1f).height(26.dp)
                                            )
                                            Text("${hlWaveAmp.roundToInt()}dp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                        }
                                    }
                                }

                                AnnotationType.SHAPE -> {
                                    if (single != null) {
                                        Text("Shape Type", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ShapeKind.entries.forEach { sk ->
                                                val isSel = shapeKind == sk
                                                Surface(
                                                    onClick = { shapeKind = sk },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                                    border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.size(38.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        ShapeCanvasPreview(
                                                            kind = sk,
                                                            strokeColor = Color(colorArgb),
                                                            fillColor = fillColorArgb?.let { Color(it).copy(alpha = fillOpacity) },
                                                            dashStyle = dashStyle,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(StrokeDashStyle.SOLID to "Solid", StrokeDashStyle.DASHED to "Dashed", StrokeDashStyle.DOTTED to "Dotted").forEach { (ds, lbl) ->
                                            SlateToggleChip(checked = dashStyle == ds, onClick = { dashStyle = ds }, label = lbl)
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Stroke:",
                                        palette = (shapeStrokeCustomColors + PresetInkPalette).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "SHAPE_STROKE" }
                                    )
                                    SizeSliderRow(
                                        label = "Thickness",
                                        value = strokeWidth,
                                        range = 1f..24f,
                                        unit = "px",
                                        onChange = { strokeWidth = it }
                                    )
                                    ColorPaletteStripRow(
                                        label = "Fill:",
                                        palette = (shapeFillCustomColors + PresetShapeFillPalette).distinct(),
                                        selectedColor = fillColorArgb,
                                        includeNone = true,
                                        onSelect = { fillColorArgb = it },
                                        onSelectNone = { fillColorArgb = null },
                                        onOpenBoard = { activeColorBoardTag = "SHAPE_FILL" }
                                    )
                                    if (fillColorArgb != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Fill Opacity", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(72.dp))
                                            Slider(
                                                value = fillOpacity,
                                                onValueChange = { fillOpacity = it },
                                                valueRange = 0f..1f,
                                                modifier = Modifier.weight(1f).height(26.dp)
                                            )
                                            Text("${(fillOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                        }
                                    }
                                    val supCenter = ShapeGeometryRules.supportsCenterPoint(shapeKind)
                                    val supCirc = ShapeGeometryRules.supportsCircumcircle(shapeKind)
                                    val supIn = ShapeGeometryRules.supportsIncircle(shapeKind)
                                    if (supCenter || supCirc || supIn) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (supCenter) SlateToggleChip(checked = showCenterPoint, onClick = { showCenterPoint = !showCenterPoint }, label = s.centerPointLabel)
                                            if (supCirc) SlateToggleChip(checked = showCircumcircle, onClick = { showCircumcircle = !showCircumcircle }, label = s.circumcircleLabel)
                                            if (supIn) SlateToggleChip(checked = showIncircle, onClick = { showIncircle = !showIncircle }, label = s.incircleLabel)
                                        }
                                    }
                                }

                                AnnotationType.TEXT_BOX -> {
                                    if (single != null) {
                                        OutlinedTextField(
                                            value = textContent,
                                            onValueChange = { textContent = it },
                                            placeholder = { Text("Text") },
                                            trailingIcon = {
                                                val micTint = when {
                                                    voiceListening -> Color(0xFF4285F4)
                                                    voicePaused -> Color(0xFFF59E0B)
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                                IconButton(onClick = {
                                                    onVoiceInputRequest { spoken ->
                                                        textContent = if (textContent.isBlank()) spoken else "$textContent $spoken"
                                                    }
                                                }) {
                                                    Icon(AppIcons.Mic, contentDescription = s.voiceTyping, tint = micTint)
                                                }
                                            },
                                            minLines = 2,
                                            maxLines = 4,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        ContinuousVoiceOverlayBar(
                                            voiceListening = voiceListening,
                                            voicePaused = voicePaused,
                                            voiceRms = voiceRms,
                                            voicePartialText = voicePartialText,
                                            voiceErrorText = voiceErrorText,
                                            voiceLangMode = voiceLangMode,
                                            onSelectVoiceLangMode = onSelectVoiceLangMode ?: { onCycleVoiceLangMode() },
                                            onPause = onPauseVoice,
                                            onResume = onResumeVoice,
                                            onStop = onStopVoice
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("Mic:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            SlateToggleChip(
                                                checked = true,
                                                onClick = onCycleVoiceLangMode,
                                                label = when (voiceLangMode) {
                                                    "BN" -> "বাংলা"
                                                    "EN" -> "English"
                                                    else -> "Auto BN+EN"
                                                }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TextFontChoice.entries.forEach { fc ->
                                            val fontLabel = when (fc) {
                                                TextFontChoice.ARIAL_SANS -> "Sans"
                                                TextFontChoice.NOTO_SANS_BENGALI -> "Noto BN"
                                                TextFontChoice.HIND_SILIGURI -> "Hind"
                                                TextFontChoice.SOLAIMAN_STYLE -> "Noto BN 2"
                                                TextFontChoice.PLUS_JAKARTA_SANS -> "Jakarta"
                                                TextFontChoice.JETBRAINS_MONO -> "Mono"
                                            }
                                            SlateToggleChip(checked = fontChoice == fc, onClick = { fontChoice = fc }, label = fontLabel)
                                        }
                                    }
                                    SizeSliderRow(
                                        label = "Font Size",
                                        value = fontSizeSp,
                                        range = 6f..96f,
                                        unit = "sp",
                                        onChange = { fontSizeSp = it }
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SlateToggleChip(checked = isBold, onClick = { isBold = !isBold }, label = "B")
                                        SlateToggleChip(checked = isItalic, onClick = { isItalic = !isItalic }, label = "I")
                                        SlateToggleChip(checked = isUnderline, onClick = { isUnderline = !isUnderline }, label = "U")
                                        listOf(TextAlignChoice.LEFT to "Left", TextAlignChoice.CENTER to "Center", TextAlignChoice.RIGHT to "Right").forEach { (k, lbl) ->
                                            SlateToggleChip(checked = textAlign == k, onClick = { textAlign = k }, label = lbl)
                                        }
                                        listOf(TextVerticalAlign.TOP to "Top", TextVerticalAlign.MIDDLE to "Middle", TextVerticalAlign.BOTTOM to "Bottom").forEach { (va, lbl) ->
                                            SlateToggleChip(checked = textVAlign == va, onClick = { textVAlign = va }, label = lbl)
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Text:",
                                        palette = (textCustomColors + PresetInkPalette).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "TEXT_COLOR" }
                                    )
                                    ColorPaletteStripRow(
                                        label = "Highlight:",
                                        palette = (textHighlightCustomColors + listOf(0xFFFDE047.toInt(), 0xFF86EFAC.toInt(), 0xFF93C5FD.toInt(), 0xFFFCA5A5.toInt())).distinct(),
                                        selectedColor = textHighlightColor,
                                        includeNone = true,
                                        onSelect = { textHighlightColor = it },
                                        onSelectNone = { textHighlightColor = null },
                                        onOpenBoard = { activeColorBoardTag = "TEXT_HIGHLIGHT" }
                                    )
                                    ColorPaletteStripRow(
                                        label = "Background:",
                                        palette = (textBgCustomColors + listOf(0xFFFFFFFF.toInt(), 0xFFFEF3C7.toInt(), 0xFFE0F2FE.toInt(), 0xFFDCFCE7.toInt(), 0xFFF1F5F9.toInt())).distinct(),
                                        selectedColor = boxBgColor,
                                        includeNone = true,
                                        onSelect = { boxBgColor = it },
                                        onSelectNone = { boxBgColor = null },
                                        onOpenBoard = { activeColorBoardTag = "TEXT_BG" }
                                    )
                                    if (boxBgColor != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Bg Opacity", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(82.dp))
                                            Slider(value = boxBgOpacity, onValueChange = { boxBgOpacity = it }, valueRange = 0.05f..1f, modifier = Modifier.weight(1f).height(26.dp))
                                            Text("${(boxBgOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Border:",
                                        palette = (textBorderCustomColors + PresetInkPalette).distinct(),
                                        selectedColor = boxBorderColor,
                                        includeNone = true,
                                        onSelect = {
                                            boxBorderColor = it
                                            if (boxBorderWidth <= 0f) boxBorderWidth = 1.5f
                                        },
                                        onSelectNone = { boxBorderColor = null; boxBorderWidth = 0f },
                                        onOpenBoard = { activeColorBoardTag = "TEXT_BORDER" }
                                    )
                                    if (boxBorderColor != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Border W", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(82.dp))
                                            Slider(value = boxBorderWidth, onValueChange = { boxBorderWidth = it }, valueRange = 0f..8f, modifier = Modifier.weight(1f).height(26.dp))
                                            Text("${boxBorderWidth.roundToInt()}dp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                        }
                                    }
                                }

                                AnnotationType.SIGNATURE -> {
                                    ColorPaletteStripRow(
                                        label = "Ink:",
                                        palette = (penCustomColors + PresetInkPalette).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "MAIN_INK" }
                                    )
                                    // Safe signature stroke width range 1f..14f (#19)
                                    SizeSliderRow(
                                        label = "Stroke",
                                        value = strokeWidth.coerceIn(1f, 14f),
                                        range = 1f..14f,
                                        unit = "px",
                                        onChange = { strokeWidth = it.coerceIn(1f, 14f) }
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SlateToggleChip(checked = false, onClick = { rotationDeg = (rotationDeg + 90f) % 360f }, label = "Rotate 90°")
                                        SlateToggleChip(checked = flipX, onClick = { flipX = !flipX }, label = "Flip H")
                                        SlateToggleChip(checked = flipY, onClick = { flipY = !flipY }, label = "Flip V")
                                    }
                                }

                                AnnotationType.STAMP -> {
                                    if (single != null) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StampKind.entries.forEach { sk ->
                                                SlateToggleChip(
                                                    checked = stampKind == sk,
                                                    onClick = { stampKind = sk },
                                                    label = sk.name.lowercase().replaceFirstChar { it.uppercase() }
                                                )
                                            }
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Color:",
                                        palette = (insertIconCustomColors + PresetInkPalette).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "INSERT_ICON" }
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SlateToggleChip(checked = false, onClick = { rotationDeg = (rotationDeg + 90f) % 360f }, label = "Rotate 90°")
                                        SlateToggleChip(checked = flipX, onClick = { flipX = !flipX }, label = "Flip H")
                                        SlateToggleChip(checked = flipY, onClick = { flipY = !flipY }, label = "Flip V")
                                    }
                                }

                                AnnotationType.STICKER, AnnotationType.RESOURCE_OBJECT -> {
                                    ColorPaletteStripRow(
                                        label = "Color:",
                                        palette = (insertIconCustomColors + PresetInkPalette).distinct(),
                                        selectedColor = colorArgb,
                                        includeNone = primaryType == AnnotationType.STICKER,
                                        onSelect = { colorArgb = it },
                                        onSelectNone = { colorArgb = 0 },
                                        onOpenBoard = { activeColorBoardTag = "INSERT_ICON" }
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SlateToggleChip(checked = false, onClick = { rotationDeg = (rotationDeg + 90f) % 360f }, label = "Rotate 90°")
                                        SlateToggleChip(checked = flipX, onClick = { flipX = !flipX }, label = "Flip H")
                                        SlateToggleChip(checked = flipY, onClick = { flipY = !flipY }, label = "Flip V")
                                    }
                                }

                                AnnotationType.STICKY_NOTE -> {
                                    if (single != null) {
                                        OutlinedTextField(
                                            value = textContent,
                                            onValueChange = { textContent = it },
                                            label = { Text("Note") },
                                            trailingIcon = {
                                                val micTint = when {
                                                    voiceListening -> Color(0xFF4285F4)
                                                    voicePaused -> Color(0xFFF59E0B)
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                                IconButton(onClick = {
                                                    onVoiceInputRequest { spoken ->
                                                        textContent = if (textContent.isBlank()) spoken else "$textContent $spoken"
                                                    }
                                                }) {
                                                    Icon(AppIcons.Mic, contentDescription = s.voiceTyping, tint = micTint)
                                                }
                                            },
                                            minLines = 3,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        ContinuousVoiceOverlayBar(
                                            voiceListening = voiceListening,
                                            voicePaused = voicePaused,
                                            voiceRms = voiceRms,
                                            voicePartialText = voicePartialText,
                                            voiceErrorText = voiceErrorText,
                                            voiceLangMode = voiceLangMode,
                                            onSelectVoiceLangMode = onSelectVoiceLangMode ?: { onCycleVoiceLangMode() },
                                            onPause = onPauseVoice,
                                            onResume = onResumeVoice,
                                            onStop = onStopVoice
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Mic:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            SlateToggleChip(
                                                checked = true,
                                                onClick = onCycleVoiceLangMode,
                                                label = when (voiceLangMode) {
                                                    "BN" -> "বাংলা"
                                                    "EN" -> "English"
                                                    else -> "Auto BN+EN"
                                                }
                                            )
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Badge:",
                                        palette = (insertIconCustomColors + listOf(0xFFF59E0B.toInt(), 0xFFEF4444.toInt(), 0xFF2563EB.toInt(), 0xFF16A34A.toInt(), 0xFF9333EA.toInt())).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "INSERT_ICON" }
                                    )
                                }

                                AnnotationType.INTERNAL_LINK -> {
                                    if (single != null) {
                                        Button(
                                            onClick = {
                                                val updated = buildUpdatedList().first()
                                                onSave(listOf(updated))
                                                onDismiss()
                                                if (!updated.targetUrl.isNullOrBlank()) onFollowUrl(updated.targetUrl)
                                                else onFollowLink(updated.targetDocumentId, updated.targetPageIndex ?: 0)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(if (linkTab == 2) "Open URL" else "Open Target")
                                        }
                                        OutlinedTextField(
                                            value = textContent,
                                            onValueChange = { textContent = it },
                                            label = { Text("Label") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            SlateToggleChip(checked = linkTab == 0, onClick = { linkTab = 0 }, label = "This PDF")
                                            if (otherDocs.isNotEmpty()) {
                                                SlateToggleChip(checked = linkTab == 1, onClick = { linkTab = 1 }, label = "Other PDF")
                                            }
                                            SlateToggleChip(checked = linkTab == 2, onClick = { linkTab = 2 }, label = s.websiteUrlLabel)
                                        }
                                        when (linkTab) {
                                            0 -> OutlinedTextField(
                                                value = linkPage,
                                                onValueChange = { linkPage = it.filter { c -> c.isDigit() } },
                                                label = { Text("Target Page (1..$totalPages)") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            1 -> {
                                                OutlinedTextField(
                                                    value = linkPage,
                                                    onValueChange = { linkPage = it.filter { c -> c.isDigit() } },
                                                    label = { Text("Target Page") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    otherDocs.forEach { doc ->
                                                        SlateToggleChip(checked = linkDoc?.id == doc.id, onClick = { linkDoc = doc }, label = doc.name)
                                                    }
                                                }
                                            }
                                            else -> OutlinedTextField(
                                                value = linkUrl,
                                                onValueChange = { linkUrl = it },
                                                label = { Text(s.websiteUrlLabel) },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Badge:",
                                        palette = (insertIconCustomColors + listOf(0xFF2563EB.toInt(), 0xFF16A34A.toInt(), 0xFF7C3AED.toInt(), 0xFFEF4444.toInt(), 0xFFF59E0B.toInt())).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "INSERT_ICON" }
                                    )
                                }

                                AnnotationType.VOICE_NOTE -> {
                                    if (single != null) {
                                        OutlinedTextField(
                                            value = textContent,
                                            onValueChange = { textContent = it },
                                            label = { Text("Label") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (onReRecordVoiceNote != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    val updated = buildUpdatedList().first()
                                                    onSave(listOf(updated))
                                                    onDismiss()
                                                    onReRecordVoiceNote(updated)
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(AppIcons.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(s.reRecordLabel)
                                            }
                                        }
                                    }
                                    ColorPaletteStripRow(
                                        label = "Badge:",
                                        palette = (insertIconCustomColors + listOf(0xFF7C3AED.toInt(), 0xFFEF4444.toInt(), 0xFF2563EB.toInt(), 0xFF16A34A.toInt(), 0xFFF59E0B.toInt())).distinct(),
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "INSERT_ICON" }
                                    )
                                }

                                AnnotationType.IMAGE -> {
                                    SizeSliderRow(
                                        label = "Brightness",
                                        value = imageBrightness,
                                        range = -1f..1f,
                                        unit = "",
                                        onChange = { imageBrightness = it }
                                    )
                                    SizeSliderRow(
                                        label = "Contrast",
                                        value = imageContrast,
                                        range = 0.2f..2.5f,
                                        unit = "x",
                                        onChange = { imageContrast = it }
                                    )
                                    SizeSliderRow(
                                        label = "Saturation",
                                        value = imageSaturation,
                                        range = 0f..2.5f,
                                        unit = "x",
                                        onChange = { imageSaturation = it }
                                    )
                                    SizeSliderRow(
                                        label = "Corners",
                                        value = imageCornerRadius,
                                        range = 0f..64f,
                                        unit = "dp",
                                        onChange = { imageCornerRadius = it }
                                    )
                                }

                                else -> {
                                    ColorPaletteStripRow(
                                        label = "Color:",
                                        palette = PresetInkPalette,
                                        selectedColor = colorArgb,
                                        onSelect = { colorArgb = it },
                                        onOpenBoard = { activeColorBoardTag = "MAIN_INK" }
                                    )
                                }
                            }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(insetsMod)
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    previewCard(Modifier.weight(0.36f).fillMaxHeight())
                    ControlsSheet(Modifier.weight(0.64f).fillMaxHeight(), body = controlsBody)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(insetsMod)
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    previewCard(Modifier.fillMaxWidth().weight(0.31f))
                    ControlsSheet(Modifier.fillMaxWidth().weight(0.69f), body = controlsBody)
                }
            }
        }
    }

    activeColorBoardTag?.let { tag ->
        val (paletteTarget, initCol) = when (tag) {
            "HIGHLIGHTER" -> PaletteTarget.HIGHLIGHTER to colorArgb
            "SHAPE_STROKE" -> PaletteTarget.SHAPE_STROKE to colorArgb
            "SHAPE_FILL" -> PaletteTarget.SHAPE_FILL to (fillColorArgb ?: 0x442563EB)
            "TEXT_COLOR" -> PaletteTarget.TEXT_COLOR to colorArgb
            "TEXT_HIGHLIGHT" -> PaletteTarget.TEXT_HIGHLIGHT to (textHighlightColor ?: 0xFFFDE047.toInt())
            "TEXT_BG" -> PaletteTarget.TEXT_BG to (boxBgColor ?: 0xFFFFFFFF.toInt())
            "TEXT_BORDER" -> PaletteTarget.TEXT_BORDER to (boxBorderColor ?: 0xFF0F172A.toInt())
            "INSERT_ICON" -> PaletteTarget.INSERT_ICON to colorArgb
            else -> PaletteTarget.PEN to colorArgb
        }
        ColorPickerDialog(
            initialColorArgb = initCol,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = tag == "HIGHLIGHTER",
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onClearColor = if (tag in setOf("SHAPE_FILL", "TEXT_HIGHLIGHT", "TEXT_BG", "TEXT_BORDER")) {
                {
                    when (tag) {
                        "SHAPE_FILL" -> fillColorArgb = null
                        "TEXT_HIGHLIGHT" -> textHighlightColor = null
                        "TEXT_BG" -> boxBgColor = null
                        "TEXT_BORDER" -> { boxBorderColor = null; boxBorderWidth = 0f }
                    }
                }
            } else null,
            onSelectColor = { picked ->
                onAddCustomColor(paletteTarget, picked)
                when (tag) {
                    "SHAPE_FILL" -> fillColorArgb = picked
                    "TEXT_HIGHLIGHT" -> textHighlightColor = picked
                    "TEXT_BG" -> boxBgColor = picked
                    "TEXT_BORDER" -> {
                        boxBorderColor = picked
                        if (boxBorderWidth <= 0f) boxBorderWidth = 1.5f
                    }
                    else -> colorArgb = picked
                }
            },
            onDismiss = { activeColorBoardTag = null }
        )
    }
}

private fun normalizePreviewAnnotations(items: List<PageAnnotation>): List<PageAnnotation> {
    if (items.isEmpty()) return items
    var minX = 1f
    var maxX = 0f
    var minY = 1f
    var maxY = 0f
    items.forEach { a ->
        val b = annotationBounds(a)
        minX = min(minX, b.left)
        maxX = max(maxX, b.right)
        minY = min(minY, b.top)
        maxY = max(maxY, b.bottom)
    }
    val spanX = (maxX - minX).coerceAtLeast(0.05f)
    val spanY = (maxY - minY).coerceAtLeast(0.05f)
    val targetSpan = 0.72f
    val scale = min(targetSpan / spanX, targetSpan / spanY).coerceIn(0.6f, 6f)
    val cx = (minX + maxX) * 0.5f
    val cy = (minY + maxY) * 0.5f

    fun mapX(x: Float) = (0.5f + (x - cx) * scale).coerceIn(0.04f, 0.96f)
    fun mapY(y: Float) = (0.5f + (y - cy) * scale).coerceIn(0.04f, 0.96f)

    return items.map { a ->
        if (a.type == AnnotationType.SIGNATURE) {
            val l = min(a.left, a.right)
            val r = max(a.left, a.right)
            val t = min(a.top, a.bottom)
            val b = max(a.top, a.bottom)
            a.copy(left = mapX(l), top = mapY(t), right = mapX(r), bottom = mapY(b))
        } else {
            val mappedPts = if (a.points.isNotEmpty()) {
                a.points.map { StrokePoint(mapX(it.x), mapY(it.y), it.pressure) }
            } else a.points
            a.copy(
                left = mapX(a.left),
                top = mapY(a.top),
                right = mapX(a.right),
                bottom = mapY(a.bottom),
                points = mappedPts
            )
        }
    }
}

@Composable
private fun ColorPaletteStripRow(
    label: String,
    palette: List<Int>,
    selectedColor: Int?,
    includeNone: Boolean = false,
    onSelect: (Int) -> Unit,
    onSelectNone: (() -> Unit)? = null,
    onOpenBoard: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(82.dp)
        )
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (includeNone && onSelectNone != null) {
                SlateToggleChip(
                    checked = selectedColor == null,
                    onClick = onSelectNone,
                    label = "None"
                )
            }
            palette.take(10).forEach { col ->
                val isSel = selectedColor != null && (selectedColor and 0xFFFFFF) == (col and 0xFFFFFF)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(col))
                        .border(
                            if (isSel) 2.5.dp else 1.dp,
                            if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            CircleShape
                        )
                        .clickable { onSelect(col) }
                )
            }
            Surface(
                onClick = onOpenBoard,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(AppIcons.ColorLens, contentDescription = "Palette", modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun SizeSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(72.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f).height(26.dp)
        )
        val numStr = if (value < 1f) String.format("%.1f", value) else "${value.roundToInt()}"
        Text("$numStr$unit", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
    }
}

/**
 * Clean Read-Only Sticky Note Viewer in Hand/Read Mode (#17)
 */
@Composable
fun StickyNoteReadOnlyDialog(
    ann: PageAnnotation,
    isFullscreen: Boolean = false,
    onCopySuccess: () -> Unit = {},
    onEdit: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(ann.colorArgb),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Comment, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Text("Sticky Note", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            SelectionContainer {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp, max = 260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = ann.text.ifBlank { "(Empty note)" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onEdit != null) {
                    OutlinedButton(onClick = {
                        onDismiss()
                        onEdit()
                    }) {
                        Text("Edit")
                    }
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(ann.text))
                        onCopySuccess()
                    },
                    enabled = ann.text.isNotBlank()
                ) {
                    Text(s.copy)
                }
                Button(onClick = onDismiss) {
                    Text(s.close)
                }
            }
        }
    )
}

/**
 * Hand-Mode First-Tap Link Preview Card (#21)
 */
@Composable
fun LinkPreviewPopoverCard(
    ann: PageAnnotation,
    otherDocs: List<DocumentEntity>,
    isFullscreen: Boolean = false,
    onOpenUrl: (String) -> Unit,
    onOpenPageLink: (targetDocId: String?, targetPageIndex: Int) -> Unit,
    onCopyUrl: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val hasUrl = !ann.targetUrl.isNullOrBlank()
    val targetDocName = ann.targetDocumentId?.let { tid -> otherDocs.find { it.id == tid }?.name }
    val targetDisplay = when {
        hasUrl -> ann.targetUrl!!
        targetDocName != null -> "$targetDocName • Page ${(ann.targetPageIndex ?: 0) + 1}"
        else -> "This PDF • Page ${(ann.targetPageIndex ?: 0) + 1}"
    }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(ann.colorArgb),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Link, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = ann.text.ifBlank { "Hyperlink" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (hasUrl) "Destination URL" else "Destination Page",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SelectionContainer {
                        Text(
                            text = targetDisplay,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onEdit != null) {
                    OutlinedButton(onClick = {
                        onDismiss()
                        onEdit()
                    }) {
                        Text("Edit")
                    }
                }
                if (hasUrl && onCopyUrl != null) {
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(ann.targetUrl!!))
                        onCopyUrl()
                    }) {
                        Text(s.copy)
                    }
                }
                Button(
                    onClick = {
                        onDismiss()
                        if (hasUrl) onOpenUrl(ann.targetUrl!!)
                        else onOpenPageLink(ann.targetDocumentId, ann.targetPageIndex ?: 0)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Open")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.close) }
        }
    )
}
