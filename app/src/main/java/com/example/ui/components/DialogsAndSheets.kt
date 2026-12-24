package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentEntity
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.SettingsRepository
import com.example.model.CustomPageSizeSpec
import com.example.model.NotebookCoverStyle
import com.example.model.PageAnnotation
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.model.ShapeKind
import com.example.model.StampKind
import com.example.model.StrokeDashStyle
import com.example.model.StrokePoint
import com.example.model.TextAlignChoice
import com.example.model.TextFontChoice
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.FolderColorPalette
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalImmersiveFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.PresetHighlighterPalette
import com.example.ui.theme.PresetInkPalette
import com.example.ui.theme.PresetShapeFillPalette
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateFilterChipColors
import com.example.ui.theme.slateStyledSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun CreateBlankPdfDialog(
    initialSize: PageSizeOption = PageSizeOption.A4,
    initialOrientation: PageOrientation = PageOrientation.PORTRAIT,
    initialTemplate: PageTemplate = PageTemplate.RULED,
    initialPageColorArgb: Int = 0xFFFFFFFF.toInt(),
    customPageColors: List<Int> = SettingsRepository.DefaultPageQuickPalette,
    onAddCustomPageColor: (Int) -> Unit = {},
    onRemoveCustomPageColor: (Int) -> Unit = {},
    onResetPageColors: () -> Unit = {},
    customSizes: List<CustomPageSizeSpec> = emptyList(),
    onAddCustomSize: (CustomPageSizeSpec) -> Unit = {},
    onDeleteCustomSize: (String) -> Unit = {},
    onCreateWithCustomSize: ((title: String, size: PageSizeOption, orient: PageOrientation, template: PageTemplate, cover: NotebookCoverStyle, pageColorArgb: Int, customSize: CustomPageSizeSpec?) -> Unit)? = null,
    onDismiss: () -> Unit,
    onCreate: (title: String, size: PageSizeOption, orient: PageOrientation, template: PageTemplate, cover: NotebookCoverStyle, pageColorArgb: Int) -> Unit
) {
    val s = LocalAppStrings.current
    var title by remember { mutableStateOf("My Note") }
    var size by remember(initialSize) { mutableStateOf(initialSize) }
    var orientation by remember(initialOrientation) { mutableStateOf(initialOrientation) }
    var template by remember(initialTemplate) { mutableStateOf(initialTemplate) }
    var pageColorArgb by remember(initialPageColorArgb) { mutableStateOf(initialPageColorArgb) }
    var selectedCustomSize by remember(customSizes) { mutableStateOf<CustomPageSizeSpec?>(null) }
    var includeCover by remember { mutableStateOf(true) }
    var lastSelectedCover by remember { mutableStateOf(NotebookCoverStyle.CLASSIC_BLUE) }
    val cover = if (includeCover) lastSelectedCover else NotebookCoverStyle.NONE
    var showColorBoard by remember { mutableStateOf(false) }
    var editingCustomColors by remember { mutableStateOf(false) }
    var showCustomSizeBuilder by remember { mutableStateOf(false) }

    val allPageColors = customPageColors.ifEmpty { listOf(0xFFFFFFFF.toInt()) }

    val isFullscreen = LocalImmersiveFullscreen.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val slateTheme = LocalSlateTheme.current
        val designSpec = LocalDesignTheme.current
        val dialogShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
        Surface(
            shape = dialogShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.newBlankPdf, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    SlateIconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.close)
                    }
                }

                AnimatedPaperStagePreview(
                    size = size,
                    orientation = orientation,
                    template = template,
                    cover = cover,
                    title = title,
                    pageColorArgb = pageColorArgb,
                    customSpec = selectedCustomSize
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.pageColorLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (editingCustomColors) {
                            Surface(
                                onClick = { onResetPageColors() },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Surface(
                            onClick = { editingCustomColors = !editingCustomColors },
                            shape = RoundedCornerShape(16.dp),
                            color = if (editingCustomColors) slateTheme.dockActiveBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = if (editingCustomColors) "Done" else "Edit",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (editingCustomColors) FontWeight.Bold else FontWeight.Medium,
                                color = if (editingCustomColors) Color.White else MaterialTheme.colorScheme.onSurface,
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
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                    Text(s.pageSizeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(
                        onClick = { showCustomSizeBuilder = true },
                        shape = RoundedCornerShape(16.dp),
                        color = slateTheme.dockActiveBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Text(
                            "+ Custom Size",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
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
                            selected = selectedCustomSize == null && size == opt,
                            onClick = { selectedCustomSize = null; size = opt },
                            modifier = Modifier.width(74.dp)
                        )
                    }
                    customSizes.forEach { cs ->
                        val isCsSel = selectedCustomSize?.id == cs.id
                        Surface(
                            onClick = { selectedCustomSize = cs },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCsSel) slateTheme.dockActiveBg
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = if (isCsSel) Color.White else MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, if (isCsSel) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outline),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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

                Text(s.coverPhotoLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                        selected = includeCover,
                        onClick = { includeCover = true },
                        label = { Text(s.yesLabel) },
                        modifier = Modifier.weight(1f)
                    )
                    SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                        selected = !includeCover,
                        onClick = { includeCover = false },
                        label = { Text(s.noLabel) },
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
                                selected = lastSelectedCover == opt,
                                onClick = { lastSelectedCover = opt },
                                modifier = Modifier.width(72.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SlateOutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) { Text(s.cancel) }
                    Spacer(Modifier.width(8.dp))
                    SlatePrimaryButton(
                        onClick = {
                            if (onCreateWithCustomSize != null) {
                                onCreateWithCustomSize(title, size, orientation, template, cover, pageColorArgb, selectedCustomSize)
                            } else {
                                onCreate(title, size, orientation, template, cover, pageColorArgb)
                            }
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(s.create)
                    }
                }
            }
        }
    }

    if (showCustomSizeBuilder) {
        CustomPageSizeBuilderDialog(
            isFullscreen = false,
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
            title = s.colorBoardTitle,
            onToggleFavorite = {},
            onSelectColor = { picked ->
                pageColorArgb = picked
                onAddCustomPageColor(picked)
            },
            onDismiss = { showColorBoard = false }
        )
    }
}

@Composable
fun CustomPageSizeBuilderDialog(
    isFullscreen: Boolean = false,
    onAdd: (CustomPageSizeSpec) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf("Custom") }
    var unit by remember { mutableStateOf("mm") }
    var widthStr by remember { mutableStateOf("210") }
    var heightStr by remember { mutableStateOf("297") }

    val wVal = widthStr.toFloatOrNull()?.coerceAtLeast(1f)
    val hVal = heightStr.toFloatOrNull()?.coerceAtLeast(1f)
    val valid = wVal != null && hVal != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val slateTheme = LocalSlateTheme.current
        val designSpec = LocalDesignTheme.current
        val dialogShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
        Surface(
            shape = dialogShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 420.dp)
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
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.customSizeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    SlateIconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Size Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "mm" to "mm",
                        "px" to "px",
                        "ratio" to "Aspect Ratio"
                    ).forEach { (key, label) ->
                        SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                            selected = unit == key,
                            onClick = {
                                unit = key
                                when (key) {
                                    "mm" -> { widthStr = "210"; heightStr = "297" }
                                    "px" -> { widthStr = "1920"; heightStr = "1080" }
                                    "ratio" -> { widthStr = "16"; heightStr = "9" }
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = widthStr,
                        onValueChange = { widthStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(if (unit == "ratio") "W Ratio" else "Width ($unit)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightStr,
                        onValueChange = { heightStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(if (unit == "ratio") "H Ratio" else "Height ($unit)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (valid && wVal != null && hVal != null) {
                    val previewSpec = CustomPageSizeSpec(
                        id = "preview",
                        name = name.ifBlank { "Custom" },
                        width = wVal,
                        height = hVal,
                        unit = unit
                    )
                    val (ptW, ptH) = previewSpec.toPdfPoints()
                    Text(
                        text = "${previewSpec.subtitleLabel()} • ${ptW.toInt()}×${ptH.toInt()} pt",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SlateTextButton(onClick = onDismiss) { Text(s.cancel) }
                    Spacer(Modifier.width(8.dp))
                    SlatePrimaryButton(
                        onClick = {
                            if (valid && wVal != null && hVal != null) {
                                onAdd(
                                    CustomPageSizeSpec(
                                        id = UUID.randomUUID().toString(),
                                        name = name.ifBlank { "Custom" },
                                        width = wVal,
                                        height = hVal,
                                        unit = unit
                                    )
                                )
                            }
                        },
                        enabled = valid,
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(s.save) }
                }
            }
        }
    }
}

fun folderIconVector(iconName: String) = when (iconName.lowercase()) {
    "school" -> AppIcons.School
    "book" -> AppIcons.Description
    "science" -> AppIcons.AutoFixHigh
    "work" -> AppIcons.Work
    "star" -> AppIcons.StarFilled
    else -> AppIcons.Folder
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditFolderDialog(
    initialName: String = "",
    initialColor: String = "#2563EB",
    initialIcon: String = "folder",
    initialIconColor: String = "#FFFFFF",
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: String, iconName: String, iconColorHex: String) -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf(initialName) }
    var colorHex by remember { mutableStateOf(initialColor) }
    var iconName by remember { mutableStateOf(initialIcon) }
    var iconColorHex by remember { mutableStateOf(initialIconColor) }
    var showColorBoardFor by remember { mutableStateOf<String?>(null) } // "folder" or "icon"
    val icons = listOf("folder", "school", "book", "science", "work", "star")
    val iconColorPalette = listOf(
        "#FFFFFF", "#0F172A", "#FDE047", "#38BDF8", "#34D399", "#FB7185", "#F97316", "#A78BFA"
    )
    val parsedFolderColor = runCatching { Color(AndroidColor.parseColor(colorHex)) }.getOrDefault(Color(0xFF2563EB))
    val parsedIconColor = runCatching { Color(AndroidColor.parseColor(iconColorHex)) }.getOrDefault(Color.White)

    val isFullscreen = LocalImmersiveFullscreen.current
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text(title)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = parsedFolderColor,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                folderIconVector(iconName),
                                contentDescription = null,
                                tint = parsedIconColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Folder Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Color", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolderColorPalette.forEach { hex ->
                        val c = Color(AndroidColor.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (colorHex.equals(hex, true)) 3.dp else 1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), CircleShape)
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex.equals(hex, true)) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                    Surface(
                        onClick = { showColorBoardFor = "folder" },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Text(s.folderIconColorLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    iconColorPalette.forEach { hex ->
                        val c = Color(AndroidColor.parseColor(hex))
                        val isSel = iconColorHex.equals(hex, true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { iconColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSel) {
                                val checkTint = if (hex.equals("#FFFFFF", true) || hex.equals("#FDE047", true)) Color.Black else Color.White
                                Icon(Icons.Default.Check, null, tint = checkTint, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Surface(
                        onClick = { showColorBoardFor = "icon" },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(15.dp))
                        }
                    }
                }

                Text("Icon", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    icons.forEach { ic ->
                        val sel = iconName.equals(ic, ignoreCase = true)
                        SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                            selected = sel,
                            onClick = { iconName = ic },
                            leadingIcon = {
                                Icon(
                                    folderIconVector(ic),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(ic) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            SlatePrimaryButton(onClick = { onConfirm(name, colorHex, iconName, iconColorHex) }, enabled = name.isNotBlank()) {
                Text(s.save)
            }
        },
        dismissButton = {
            SlateOutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) { Text(s.cancel) }
        }
    )

    showColorBoardFor?.let { target ->
        val initArgb = runCatching {
            AndroidColor.parseColor(if (target == "icon") iconColorHex else colorHex)
        }.getOrDefault(0xFF2563EB.toInt())
        ColorPickerDialog(
            initialColorArgb = initArgb,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            title = s.colorBoardTitle,
            onSelectColor = { picked ->
                val hex = "#%06X".format(0xFFFFFF and picked)
                if (target == "icon") iconColorHex = hex else colorHex = hex
                showColorBoardFor = null
            },
            onDismiss = { showColorBoardFor = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    initialColorArgb: Int,
    recentColors: List<Int>,
    favoriteColors: List<Int>,
    isHighlighter: Boolean,
    title: String = "Color board",
    isFullscreen: Boolean = false,
    onClearColor: (() -> Unit)? = null,
    onToggleFavorite: (Int) -> Unit = {},
    onActivateEyedropper: (() -> Unit)? = null,
    onSelectColor: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val hsv = remember { FloatArray(3).also { AndroidColor.colorToHSV(initialColorArgb, it) } }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var bri by remember { mutableFloatStateOf(hsv[2]) }
    var hexText by remember { mutableStateOf("#%06X".format(0xFFFFFF and initialColorArgb)) }

    fun currentArgb(): Int = AndroidColor.HSVToColor(floatArrayOf(hue, sat, bri))
    fun updateHexFromHsv() {
        hexText = "#%06X".format(0xFFFFFF and currentArgb())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val slateTheme = LocalSlateTheme.current
        val designSpec = LocalDesignTheme.current
        val dialogShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
        Surface(
            shape = dialogShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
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
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (title == "Color Picker") s.colorBoardTitle else title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = slateTheme.text
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SlateIconButton(onClick = { onToggleFavorite(currentArgb()) }, modifier = Modifier.size(34.dp)) {
                            val isFav = currentArgb() in favoriteColors
                            Icon(
                                if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite Color",
                                tint = if (isFav) Color(0xFFF43F5E) else slateTheme.text
                            )
                        }
                        SlateIconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, tint = slateTheme.text)
                        }
                    }
                }

                // 2D Saturation/Value Color Spectrum + Old/New preview + 3x7 palette grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val pureHueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(166.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, slateTheme.dockBorder, RoundedCornerShape(16.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    sat = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    bri = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    updateHexFromHsv()
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val pos = change.position
                                    sat = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    bri = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    updateHexFromHsv()
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
                            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                            val cx = sat * size.width
                            val cy = (1f - bri) * size.height
                            drawCircle(Color.White, radius = 9f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
                            drawCircle(Color.Black, radius = 6.5f, center = Offset(cx, cy), style = Stroke(width = 1.5f))
                        }
                    }

                    // Dual Old / New comparison + OK
                    Column(
                        modifier = Modifier.width(64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .size(width = 56.dp, height = 84.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, slateTheme.dockBorder, RoundedCornerShape(16.dp))
                        ) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(currentArgb())))
                            Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(initialColorArgb)))
                        }
                        Surface(
                            onClick = { onSelectColor(currentArgb()); onDismiss() },
                            shape = RoundedCornerShape(16.dp),
                            color = slateTheme.accent,
                            modifier = Modifier.size(width = 56.dp, height = 56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Check, contentDescription = "Apply", tint = slateTheme.accentFg)
                            }
                        }
                    }
                }

                // Rainbow Hue Slider Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, slateTheme.dockBorder, RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width.coerceAtLeast(1)) * 360f).coerceIn(0f, 360f)
                                updateHexFromHsv()
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width.coerceAtLeast(1)) * 360f).coerceIn(0f, 360f)
                                updateHexFromHsv()
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rainbow = listOf(
                            Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                        )
                        drawRect(Brush.horizontalGradient(rainbow))
                        val tx = (hue / 360f) * size.width
                        drawRect(
                            color = Color.White,
                            topLeft = Offset((tx - 4f).coerceIn(0f, size.width - 8f), 1f),
                            size = androidx.compose.ui.geometry.Size(8f, size.height - 2f),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }

                // 21-color (3x7) preset palette grid
                val palette = (if (isHighlighter) PresetHighlighterPalette else PresetInkPalette).take(21)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    palette.chunked(7).forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowColors.forEach { argb ->
                                val isPicked = (argb and 0xFFFFFF) == (currentArgb() and 0xFFFFFF)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(argb))
                                        .border(
                                            if (isPicked) 2.5.dp else 1.dp,
                                            if (isPicked) slateTheme.accent else slateTheme.border,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable {
                                            AndroidColor.colorToHSV(argb, hsv)
                                            hue = hsv[0]; sat = hsv[1]; bri = hsv[2]
                                            hexText = "#%06X".format(0xFFFFFF and argb)
                                        }
                                )
                            }
                            repeat(7 - rowColors.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }

                if (favoriteColors.isNotEmpty() || recentColors.isNotEmpty()) {
                    Text("Recent & Favorite", style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (favoriteColors + recentColors).distinct().take(10).forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(1.dp, slateTheme.border, CircleShape)
                                    .clickable { onSelectColor(argb); onDismiss() }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { input ->
                            hexText = input
                            runCatching {
                                val parsed = AndroidColor.parseColor(if (input.startsWith("#")) input else "#$input")
                                AndroidColor.colorToHSV(parsed, hsv)
                                hue = hsv[0]; sat = hsv[1]; bri = hsv[2]
                            }
                        },
                        label = { Text("HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (onClearColor != null) {
                        SlateTextButton(onClick = { onClearColor(); onDismiss() }) { Text("No Fill", color = slateTheme.muted) }
                    }
                    SlatePrimaryButton(onClick = { onSelectColor(currentArgb()); onDismiss() }) {
                        Text(s.confirm)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextBoxEditorDialog(
    existing: PageAnnotation?,
    initialColor: Int,
    defaultFont: TextFontChoice = TextFontChoice.ARIAL_SANS,
    defaultSizeSp: Float = 16f,
    defaultBold: Boolean = false,
    defaultItalic: Boolean = false,
    defaultUnderline: Boolean = false,
    defaultAlign: TextAlignChoice = TextAlignChoice.LEFT,
    defaultTextHighlightColorArgb: Int? = null,
    defaultBgColorArgb: Int? = null,
    defaultBgOpacity: Float = 1.0f,
    defaultBorderColorArgb: Int? = null,
    defaultBorderWidth: Float = 2.0f,
    customTextColors: List<Int> = emptyList(),
    customHighlightColors: List<Int> = emptyList(),
    customBgColors: List<Int> = emptyList(),
    customBorderColors: List<Int> = emptyList(),
    isFullscreen: Boolean = false,
    voiceLangMode: String = "BN_EN",
    voiceListening: Boolean = false,
    voicePaused: Boolean = false,
    voiceRms: Float = 0f,
    voicePartialText: String = "",
    voiceErrorText: String? = null,
    onSelectVoiceLangMode: ((String) -> Unit)? = null,
    onPauseVoice: (() -> Unit)? = null,
    onResumeVoice: (() -> Unit)? = null,
    onStopVoice: (() -> Unit)? = null,
    onAddCustomColor: (PaletteTarget, Int) -> Unit = { _, _ -> },
    onVoiceInputRequest: ((String) -> Unit) -> Unit,
    onConfirm: (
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
        borderWidth: Float
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val designSpec = com.example.ui.theme.LocalDesignTheme.current
    var text by remember { mutableStateOf(existing?.text ?: "") }
    var font by remember { mutableStateOf(existing?.fontChoice ?: defaultFont) }
    var sizeSp by remember { mutableFloatStateOf(existing?.fontSizeSp ?: defaultSizeSp) }
    var bold by remember { mutableStateOf(existing?.isBold ?: defaultBold) }
    var italic by remember { mutableStateOf(existing?.isItalic ?: defaultItalic) }
    var underline by remember { mutableStateOf(existing?.isUnderline ?: defaultUnderline) }
    var align by remember { mutableStateOf(existing?.textAlign ?: defaultAlign) }
    var textColorArgb by remember { mutableStateOf(existing?.colorArgb ?: initialColor) }
    var textHighlightColorArgb by remember { mutableStateOf(if (existing != null) existing.textHighlightColorArgb else defaultTextHighlightColorArgb) }
    var boxBgArgb by remember { mutableStateOf(if (existing != null) existing.boxBgColorArgb else defaultBgColorArgb) }
    var boxBgOpacity by remember { mutableFloatStateOf(existing?.boxBgOpacity ?: defaultBgOpacity) }
    var boxBorderArgb by remember { mutableStateOf(if (existing != null) existing.boxBorderColorArgb else defaultBorderColorArgb) }
    var boxBorderWidth by remember { mutableFloatStateOf(existing?.boxBorderWidth ?: defaultBorderWidth) }
    var activeBoardTarget by remember { mutableStateOf<PaletteTarget?>(null) }

    Dialog(
        onDismissRequest = { onStopVoice?.invoke(); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val slateTheme = LocalSlateTheme.current
        val dialogShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
        Surface(
            shape = dialogShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (existing != null) "Edit Text Box" else "New Text Box",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    SlateIconButton(onClick = { onStopVoice?.invoke(); onDismiss() }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Text") },
                    trailingIcon = {
                        val micTint = when {
                            voiceListening -> Color(0xFF4285F4)
                            voicePaused -> Color(0xFFF59E0B)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        SlateIconButton(onClick = { onVoiceInputRequest { spoken -> text = if (text.isBlank()) spoken else "$text $spoken" } }) {
                            Icon(AppIcons.Mic, contentDescription = s.voiceTyping, tint = micTint)
                        }
                    },
                    minLines = 3,
                    shape = RoundedCornerShape(designSpec.smallRadiusDp),
                    modifier = Modifier.fillMaxWidth()
                )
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

                // 1. Font
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        TextFontChoice.ARIAL_SANS to "Arial",
                        TextFontChoice.SOLAIMAN_STYLE to "Solaiman",
                        TextFontChoice.NOTO_SANS_BENGALI to "Noto BN",
                        TextFontChoice.HIND_SILIGURI to "Hind",
                        TextFontChoice.PLUS_JAKARTA_SANS to "Jakarta",
                        TextFontChoice.JETBRAINS_MONO to "Mono"
                    ).forEach { (choice, lbl) ->
                        SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(), selected = font == choice, onClick = { font = choice }, label = { Text(lbl) })
                    }
                }

                // 2. Font Size
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${sizeSp.toInt()}sp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(38.dp))
                    Slider(value = sizeSp.coerceIn(4f, 120f), onValueChange = { sizeSp = it }, valueRange = 4f..120f, modifier = Modifier.weight(1f).height(26.dp))
                }

                // 3. B/I/U + Alignment
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TooltipIconButton(AppIcons.FormatBold, "Bold", selected = bold, buttonSize = 36.dp) { bold = !bold }
                    TooltipIconButton(AppIcons.FormatItalic, "Italic", selected = italic, buttonSize = 36.dp) { italic = !italic }
                    TooltipIconButton(AppIcons.FormatUnderlined, "Underline", selected = underline, buttonSize = 36.dp) { underline = !underline }
                    TooltipIconButton(AppIcons.FormatAlignLeft, "Align Left", selected = align == TextAlignChoice.LEFT, buttonSize = 36.dp) { align = TextAlignChoice.LEFT }
                    TooltipIconButton(AppIcons.FormatAlignCenter, "Align Center", selected = align == TextAlignChoice.CENTER, buttonSize = 36.dp) { align = TextAlignChoice.CENTER }
                    TooltipIconButton(AppIcons.FormatAlignRight, "Align Right", selected = align == TextAlignChoice.RIGHT, buttonSize = 36.dp) { align = TextAlignChoice.RIGHT }
                }

                // 4. Text Color + Color Board
                val textPalette = (PresetInkPalette.take(9) + customTextColors).distinct()
                Text("Text Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    textPalette.forEach { col ->
                        val isSel = (textColorArgb and 0xFFFFFF) == (col and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { textColorArgb = col }
                        )
                    }
                    Surface(
                        onClick = { activeBoardTarget = PaletteTarget.TEXT_COLOR },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(15.dp))
                        }
                    }
                }

                // 5. Text Highlight Color + Color Board
                val highlightPalette = (listOf(
                    0xFFFDE047.toInt(),
                    0xFFBBF7D0.toInt(),
                    0xFFFBCFE8.toInt(),
                    0xFFA5F3FC.toInt()
                ) + customHighlightColors).distinct()
                Text(s.textHighlightLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(), selected = textHighlightColorArgb == null, onClick = { textHighlightColorArgb = null }, label = { Text("None") })
                    highlightPalette.forEach { col ->
                        val isSel = textHighlightColorArgb == col
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { textHighlightColorArgb = col }
                        )
                    }
                    Surface(
                        onClick = { activeBoardTarget = PaletteTarget.TEXT_HIGHLIGHT },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(15.dp))
                        }
                    }
                }

                // 6. Box Background Color + Opacity Slider
                val bgPalette = (listOf(
                    0xFFFEF3C7.toInt(),
                    0xFFD1FAE5.toInt(),
                    0xFFDBEAFE.toInt(),
                    0xFFFFFFFF.toInt(),
                    0xFF1E293B.toInt()
                ) + customBgColors).distinct()
                Text(s.boxBackgroundLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(), selected = boxBgArgb == null, onClick = { boxBgArgb = null }, label = { Text("None") })
                    bgPalette.forEach { col ->
                        val isSel = boxBgArgb == col
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { boxBgArgb = col }
                        )
                    }
                    Surface(
                        onClick = { activeBoardTarget = PaletteTarget.TEXT_BG },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${s.fillOpacityLabel} ${(boxBgOpacity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (boxBgArgb != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.width(84.dp)
                    )
                    Slider(
                        value = boxBgOpacity,
                        onValueChange = { boxBgOpacity = it },
                        enabled = boxBgArgb != null,
                        valueRange = 0.1f..1f,
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                }

                // 7. Box Border Color + Thickness Slider
                val borderPalette = (listOf(
                    0xFF0F172A.toInt(),
                    0xFF64748B.toInt(),
                    0xFFEF4444.toInt(),
                    0xFF2563EB.toInt(),
                    0xFF16A34A.toInt()
                ) + customBorderColors).distinct()
                Text(s.boxBorderLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(), selected = boxBorderArgb == null, onClick = { boxBorderArgb = null }, label = { Text("None") })
                    borderPalette.forEach { col ->
                        val isSel = boxBorderArgb == col
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { boxBorderArgb = col }
                        )
                    }
                    Surface(
                        onClick = { activeBoardTarget = PaletteTarget.TEXT_BORDER },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${s.borderWidthLabel} ${boxBorderWidth.toInt()}px",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (boxBorderArgb != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.width(84.dp)
                    )
                    Slider(
                        value = boxBorderWidth,
                        onValueChange = { boxBorderWidth = it },
                        enabled = boxBorderArgb != null,
                        valueRange = 1f..8f,
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SlateTextButton(onClick = onDismiss) { Text(s.cancel) }
                    Spacer(Modifier.width(8.dp))
                    SlatePrimaryButton(
                        onClick = {
                            onConfirm(
                                text, font, sizeSp, bold, italic, underline, align,
                                textColorArgb, textHighlightColorArgb,
                                boxBgArgb, boxBgOpacity, boxBorderArgb, boxBorderWidth
                            )
                        },
                        enabled = text.isNotBlank(),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(s.confirm) }
                }
            }
        }
    }

    activeBoardTarget?.let { target ->
        val initColor = when (target) {
            PaletteTarget.TEXT_HIGHLIGHT -> textHighlightColorArgb ?: 0xFFFDE047.toInt()
            PaletteTarget.TEXT_BG -> boxBgArgb ?: 0xFFFEF3C7.toInt()
            PaletteTarget.TEXT_BORDER -> boxBorderArgb ?: 0xFF0F172A.toInt()
            else -> textColorArgb
        }
        ColorPickerDialog(
            initialColorArgb = initColor,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            title = s.colorBoardTitle,
            onClearColor = if (target != PaletteTarget.TEXT_COLOR) {
                {
                    when (target) {
                        PaletteTarget.TEXT_HIGHLIGHT -> textHighlightColorArgb = null
                        PaletteTarget.TEXT_BG -> boxBgArgb = null
                        PaletteTarget.TEXT_BORDER -> boxBorderArgb = null
                        else -> Unit
                    }
                }
            } else null,
            onSelectColor = { picked ->
                onAddCustomColor(target, picked)
                when (target) {
                    PaletteTarget.TEXT_COLOR -> textColorArgb = picked
                    PaletteTarget.TEXT_HIGHLIGHT -> textHighlightColorArgb = picked
                    PaletteTarget.TEXT_BG -> boxBgArgb = picked
                    PaletteTarget.TEXT_BORDER -> boxBorderArgb = picked
                    else -> Unit
                }
            },
            onDismiss = { activeBoardTarget = null }
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SignaturePadDialog(
    isFullscreen: Boolean = false,
    onSaveSignature: (name: String, points: List<StrokePoint>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("My Signature") }
    val strokes = remember { mutableStateListOf<List<StrokePoint>>() }
    val activeStroke = remember { ArrayList<StrokePoint>(64) }
    var activeTick by remember { mutableIntStateOf(0) }
    val sigStrokeColor = Color(0xFF0F172A)

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text("Draw Signature")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    activeStroke.clear()
                                    activeStroke.add(
                                        StrokePoint(
                                            (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        )
                                    )
                                    activeTick++
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val hist = change.historical
                                    for (h in hist) {
                                        val hp = h.position
                                        activeStroke.add(
                                            StrokePoint(
                                                (hp.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                                (hp.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            )
                                        )
                                    }
                                    val p = change.position
                                    val nx = (p.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (p.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val last = activeStroke.lastOrNull()
                                    if (last == null || hypot((nx - last.x) * size.width, (ny - last.y) * size.height) >= 1.5f) {
                                        activeStroke.add(StrokePoint(nx, ny))
                                    }
                                    activeTick++
                                },
                                onDragEnd = {
                                    if (activeStroke.size >= 2) {
                                        strokes.add(activeStroke.toList())
                                    } else if (activeStroke.size == 1) {
                                        val p0 = activeStroke[0]
                                        strokes.add(listOf(p0, p0.copy(x = (p0.x + 0.002f).coerceAtMost(1f))))
                                    }
                                    activeStroke.clear()
                                    activeTick++
                                },
                                onDragCancel = {
                                    activeStroke.clear()
                                    activeTick++
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        @Suppress("UNUSED_VARIABLE")
                        val trigger = activeTick
                        fun drawSmoothList(list: List<StrokePoint>) {
                            if (list.size < 2) return
                            val path = Path()
                            val x0 = list[0].x * size.width
                            val y0 = list[0].y * size.height
                            path.moveTo(x0, y0)
                            if (list.size == 2) {
                                path.lineTo(list[1].x * size.width, list[1].y * size.height)
                            } else {
                                for (i in 1 until list.size - 1) {
                                    val cx = list[i].x * size.width
                                    val cy = list[i].y * size.height
                                    val nx = list[i + 1].x * size.width
                                    val ny = list[i + 1].y * size.height
                                    path.quadraticTo(cx, cy, (cx + nx) * 0.5f, (cy + ny) * 0.5f)
                                }
                                val last = list.last()
                                path.lineTo(last.x * size.width, last.y * size.height)
                            }
                            drawPath(
                                path,
                                sigStrokeColor,
                                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        strokes.forEach { drawSmoothList(it) }
                        drawSmoothList(activeStroke)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SlateOutlinedButton(
                        onClick = { strokes.clear(); activeStroke.clear(); activeTick++ },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) { Text("Clear Pad") }
                    if (strokes.isNotEmpty()) {
                        SlateOutlinedButton(
                            onClick = { strokes.removeAt(strokes.lastIndex); activeTick++ },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) { Text("Undo") }
                    }
                }
            }
        },
        confirmButton = {
            SlatePrimaryButton(
                onClick = {
                    val merged = strokes.flatten()
                    if (merged.size >= 2) {
                        val minX = merged.minOf { it.x }
                        val maxX = merged.maxOf { it.x }
                        val minY = merged.minOf { it.y }
                        val maxY = merged.maxOf { it.y }
                        val spanX = (maxX - minX).coerceAtLeast(0.02f)
                        val spanY = (maxY - minY).coerceAtLeast(0.02f)
                        val pad = 0.04f
                        val scaleSpan = 1f - pad * 2f
                        val normalized = merged.map { pt ->
                            StrokePoint(
                                x = (pad + ((pt.x - minX) / spanX) * scaleSpan).coerceIn(0f, 1f),
                                y = (pad + ((pt.y - minY) / spanY) * scaleSpan).coerceIn(0f, 1f),
                                pressure = pt.pressure
                            )
                        }
                        onSaveSignature(name, normalized)
                    }
                    onDismiss()
                },
                enabled = strokes.isNotEmpty()
            ) { Text("Save & Place") }
        },
        dismissButton = {
            SlateOutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StampAndStickerDialog(
    isStamp: Boolean,
    isFullscreen: Boolean = false,
    onSelectStamp: (StampKind) -> Unit,
    onSelectSticker: (String) -> Unit,
    onDismiss: () -> Unit
) {
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text(if (isStamp) "Stamps" else "Stickers, Badges & Symbols")
        },
        text = {
            if (isStamp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StampKind.entries.forEach { st ->
                        StampBadgePreview(stamp = st, onClick = { onSelectStamp(st); onDismiss() })
                    }
                }
            } else {
                val badgeStickers = listOf(
                    AppIcons.BookmarkRibbon to "IMPORTANT",
                    AppIcons.StarBorder to "PRIORITY",
                    AppIcons.Bookmark to "PINNED",
                    AppIcons.CheckCircle to "VERIFIED",
                    AppIcons.Draw to "HOMEWORK",
                    AppIcons.AutoFixHigh to "TIP",
                    AppIcons.Comment to "QUESTION",
                    AppIcons.AutoAwesome to "A+",
                    AppIcons.Verified to "100%",
                    AppIcons.School to "EXCELLENT",
                    Icons.Default.Check to "GOOD JOB",
                    Icons.Default.Search to "REVIEW",
                    AppIcons.Description to "EXAM",
                    AppIcons.Description to "VIVA",
                    AppIcons.AutoFixHigh to "FORMULA",
                    AppIcons.BookmarkRibbon to "REVISE",
                    AppIcons.Timer to "DEADLINE",
                    AppIcons.ThemeSun to "NOTE"
                )
                val arrowAndReactionSymbols = listOf(
                    "→", "←", "↑", "↓", "⇄", "⇒", "⇔", "↗", "↘",
                    "⭐", "🔥", "💡", "👍", "✅", "❌", "❗", "❓", "📌"
                )
                val mathScienceSymbols = listOf(
                    "+", "-", "×", "÷", "=", "≈", "≠", "≤", "≥", "±",
                    "π", "∑", "∫", "∂", "√", "∞", "°", "Δ", "λ", "μ",
                    "Ω", "α", "β", "θ", "∴", "∵", "∠", "⊥", "∥", "H₂O"
                )
                Column(
                    modifier = Modifier.height(340.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Academic & Study Labels",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        badgeStickers.forEach { (vec, label) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(38.dp)
                                    .clickable { onSelectSticker(label); onDismiss() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(vec, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                    Text(
                        "Arrows & Reactions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        arrowAndReactionSymbols.forEach { sym ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .size(42.dp)
                                    .clickable { onSelectSticker(sym); onDismiss() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sym,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "Math & Science Symbols",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        mathScienceSymbols.forEach { sym ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .size(42.dp)
                                    .clickable { onSelectSticker(sym); onDismiss() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sym,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            SlateOutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShapePickerDialog(
    selectedShape: ShapeKind,
    strokeColorArgb: Int,
    fillColorArgb: Int?,
    dashStyle: StrokeDashStyle,
    isFullscreen: Boolean = false,
    onSelect: (ShapeKind) -> Unit,
    onSelectStrokeColor: (Int) -> Unit,
    onSelectFillColor: (Int?) -> Unit,
    onSelectDashStyle: (StrokeDashStyle) -> Unit,
    onOpenCustomStrokeColor: () -> Unit,
    onOpenCustomFillColor: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val strokeColor = Color(strokeColorArgb)
    val fillColor = fillColorArgb?.let { Color(it) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val slateTheme = LocalSlateTheme.current
        val designSpec = LocalDesignTheme.current
        val dialogShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
        Surface(
            shape = dialogShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shapes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    SlateIconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.close)
                    }
                }

                // Live Animated Preview Stage
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().height(98.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ShapeCanvasPreview(
                            kind = selectedShape,
                            strokeColor = strokeColor,
                            fillColor = fillColor,
                            dashStyle = dashStyle,
                            strokeWidthPx = 6f,
                            animatePulse = true,
                            modifier = Modifier.size(84.dp)
                        )
                    }
                }

                // Visual 5-column Shape Geometry Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShapeKind.entries.chunked(5).forEach { rowKinds ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowKinds.forEach { kind ->
                                val isSel = kind == selectedShape
                                Surface(
                                    onClick = { onSelect(kind) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = slateTheme.surface2,
                                    border = BorderStroke(
                                        if (isSel) 2.dp else 1.dp,
                                        if (isSel) slateTheme.accent else slateTheme.border
                                    ),
                                    modifier = Modifier.weight(1f).height(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        ShapeCanvasPreview(
                                            kind = kind,
                                            strokeColor = if (isSel) strokeColor else MaterialTheme.colorScheme.onSurface,
                                            fillColor = if (isSel) fillColor else null,
                                            dashStyle = StrokeDashStyle.SOLID,
                                            strokeWidthPx = 3.5f,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }
                            repeat(5 - rowKinds.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Stroke Color Row
                Text("Stroke Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetInkPalette.take(10).forEach { argb ->
                        val isSel = (argb and 0xFFFFFF) == (strokeColorArgb and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { onSelectStrokeColor(argb) }
                        )
                    }
                    Surface(
                        onClick = onOpenCustomStrokeColor,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = "Custom Stroke", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Fill Color Row (No-Fill + Swatches + Custom)
                Text("Fill Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isNoFill = fillColorArgb == null
                    Surface(
                        onClick = { onSelectFillColor(null) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(if (isNoFill) 2.5.dp else 1.dp, if (isNoFill) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            drawLine(Color(0xFFEF4444), Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = 2.5f)
                        }
                    }
                    PresetShapeFillPalette.forEach { argb ->
                        val isSel = fillColorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { onSelectFillColor(argb) }
                        )
                    }
                    Surface(
                        onClick = onOpenCustomFillColor,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = "Custom Fill", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Visual Dash Style Row
                Text("Line Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StrokeDashStyle.entries.forEach { ds ->
                        val isSel = ds == dashStyle
                        Surface(
                            onClick = { onSelectDashStyle(ds) },
                            shape = RoundedCornerShape(16.dp),
                            color = slateTheme.surface2,
                            border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) slateTheme.accent else slateTheme.border),
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                                val effect = when (ds) {
                                    StrokeDashStyle.SOLID -> null
                                    StrokeDashStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(12f, 7f))
                                    StrokeDashStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(3.5f, 6f))
                                }
                                drawLine(
                                    color = if (isSel) strokeColor else Color(0xFF64748B),
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 4.5f,
                                    cap = StrokeCap.Round,
                                    pathEffect = effect
                                )
                            }
                        }
                    }
                }

                SlatePrimaryButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.confirm)
                }
            }
        }
    }
}

/**
 * #01: Prompt to create a Folder Lock PIN when the user locks a folder for the first time
 * even if global App Lock is turned OFF.
 */
@Composable
fun SetFolderLockPinDialog(
    folderName: String,
    onDismiss: () -> Unit,
    onConfirm: (pin: String, secureAes: Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var secureAes by remember { mutableStateOf(true) }
    val slateTheme = LocalSlateTheme.current
    val valid = pin.length in 4..8 && pin == confirmPin

    val isFullscreen = LocalImmersiveFullscreen.current
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        icon = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = { Text("${s.lockFolder}: $folderName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.lockTypeSimple, style = MaterialTheme.typography.labelLarge)
                Surface(
                    onClick = { secureAes = false },
                    shape = RoundedCornerShape(16.dp),
                    color = if (!secureAes) slateTheme.dockActiveBg else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (!secureAes) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(selected = !secureAes, onClick = { secureAes = false }, colors = RadioButtonDefaults.colors(selectedColor = Color.White, unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.lockTypeSimple, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (!secureAes) Color.White else MaterialTheme.colorScheme.onSurface)
                            Text(s.lockTypeSimpleDesc, style = MaterialTheme.typography.labelSmall, color = if (!secureAes) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Surface(
                    onClick = { secureAes = true },
                    shape = RoundedCornerShape(16.dp),
                    color = if (secureAes) slateTheme.dockActiveBg else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (secureAes) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(selected = secureAes, onClick = { secureAes = true }, colors = RadioButtonDefaults.colors(selectedColor = Color.White, unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.lockTypeSecure, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (secureAes) Color.White else MaterialTheme.colorScheme.onSurface)
                            Text(s.lockTypeSecureDesc, style = MaterialTheme.typography.labelSmall, color = if (secureAes) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    label = { Text("Enter PIN (4–8 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = confirmPin.isNotEmpty() && confirmPin != pin,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            SlatePrimaryButton(onClick = { onConfirm(pin, secureAes) }, enabled = valid) {
                Text(s.lockFolder)
            }
        },
        dismissButton = {
            SlateOutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(s.cancel)
            }
        }
    )
}

@Composable
fun RecoveryKeyRevealDialog(
    folderName: String,
    recoveryKey: String,
    onConfirmed: () -> Unit
) {
    val s = LocalAppStrings.current
    var ackChecked by remember { mutableStateOf(false) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val isFullscreen = LocalImmersiveFullscreen.current
    SlateAlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, decorFitsSystemWindows = !isFullscreen),
        icon = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = { Text("${s.recoveryKeyTitle} ($folderName)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.recoveryKeySubtitle, style = MaterialTheme.typography.bodySmall)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = recoveryKey,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        SlateTextButton(onClick = {
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(recoveryKey))
                        }) {
                            Text("Copy")
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { ackChecked = !ackChecked }
                ) {
                    Checkbox(checked = ackChecked, onCheckedChange = { ackChecked = it })
                    Text(s.recoveryKeyConfirmSaved, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            SlatePrimaryButton(onClick = onConfirmed, enabled = ackChecked) {
                Text(s.ok)
            }
        }
    )
}

/**
 * #04 & Spec 3: Smart Import Options Dialog + Multi-File Destination Mapper
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SmartImportOptionsDialog(
    fileCount: Int,
    allDocs: List<DocumentEntity>,
    defaultFitSameSize: Boolean,
    initialMappingItems: List<com.example.viewmodel.ImportFileMappingItem> = emptyList(),
    availableFolders: List<com.example.data.local.entity.FolderEntity> = emptyList(),
    currentFolderId: String? = null,
    onDismiss: () -> Unit,
    onOpenSeparate: () -> Unit,
    onConfirmSeparateWithMapping: ((List<com.example.viewmodel.ImportFileMappingItem>, String?) -> Unit)? = null,
    onMergeAll: (outputName: String, fitSameSize: Boolean) -> Unit,
    onAddToExisting: (targetDoc: DocumentEntity, insertPositionZeroBased: Int) -> Unit
) {
    val s = LocalAppStrings.current
    var mode by remember { mutableStateOf("choice") } // "choice", "mapper", "merge", "append"
    var mergeName by remember { mutableStateOf("Merged_Import_${System.currentTimeMillis() % 1000}") }
    var fitSameSize by remember { mutableStateOf(defaultFitSameSize) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDoc by remember { mutableStateOf<DocumentEntity?>(allDocs.firstOrNull()) }
    var positionMode by remember { mutableStateOf("end") } // "start", "end", "after"
    var afterPageInput by remember { mutableStateOf("1") }
    var mappingItems by remember(initialMappingItems) { mutableStateOf(initialMappingItems) }
    var sharedSyncFolderId by remember(currentFolderId) { mutableStateOf(currentFolderId) }

    val isFullscreen = LocalImmersiveFullscreen.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val slateTheme = LocalSlateTheme.current
        val designSpec = LocalDesignTheme.current
        val dialogShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, designSpec.popupRadiusDp)
        Surface(
            shape = dialogShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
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
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (mode == "mapper") s.destinationMapperTitle else if (fileCount <= 1) "Import File Option" else "Import $fileCount Files",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    SlateIconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                    }
                }

                when (mode) {
                    "choice" -> {
                        Surface(
                            onClick = {
                                if (fileCount >= 2 && onConfirmSeparateWithMapping != null && mappingItems.isNotEmpty()) {
                                    mode = "mapper"
                                } else {
                                    onOpenSeparate()
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = slateTheme.dockActiveBg,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(
                                    text = if (fileCount <= 1) "Open as Separate New File" else "Open as Separate Files ($fileCount)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        if (fileCount >= 2) {
                            Surface(
                                onClick = { mode = "merge" },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text(
                                        text = "Merge All into Single File",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (allDocs.isNotEmpty()) {
                            Surface(
                                onClick = { mode = "append" },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text(
                                        text = if (fileCount <= 1) "Add to an Existing File" else "Add All to an Existing File",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            SlateOutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) { Text(s.cancel) }
                        }
                    }

                    "mapper" -> {
                        Text(s.destinationMapperSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SlateOutlinedButton(
                                onClick = {
                                    mappingItems = mappingItems.map { item ->
                                        val isConv = item.detectedFormat == com.example.pdf.DetectedImportFormat.DOCX ||
                                            item.detectedFormat == com.example.pdf.DetectedImportFormat.DOC ||
                                            item.detectedFormat == com.example.pdf.DetectedImportFormat.PPTX ||
                                            item.detectedFormat == com.example.pdf.DetectedImportFormat.PPT ||
                                            item.detectedFormat == com.example.pdf.DetectedImportFormat.IMAGE
                                        val best = if (isConv) {
                                            com.example.viewmodel.ImportDestinationTarget.SAME_FOLDER_PDF
                                        } else {
                                            com.example.viewmodel.ImportDestinationTarget.ORIGINAL_LOCATION
                                        }
                                        item.copy(target = best)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) { Text(s.bulkAllOriginal, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            SlateOutlinedButton(
                                onClick = {
                                    mappingItems = mappingItems.map { item ->
                                        item.copy(target = com.example.viewmodel.ImportDestinationTarget.SYNC_SUBFOLDER)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) { Text(s.bulkAllOneFolder, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            SlateOutlinedButton(
                                onClick = {
                                    mappingItems = mappingItems.map { item ->
                                        val isConv = item.detectedFormat == com.example.pdf.DetectedImportFormat.DOCX ||
                                            item.detectedFormat == com.example.pdf.DetectedImportFormat.DOC ||
                                            item.detectedFormat == com.example.pdf.DetectedImportFormat.PPTX ||
                                            item.detectedFormat == com.example.pdf.DetectedImportFormat.PPT ||
                                            item.detectedFormat == com.example.pdf.DetectedImportFormat.IMAGE
                                        val splitTarget = when {
                                            isConv -> com.example.viewmodel.ImportDestinationTarget.SAME_FOLDER_PDF
                                            !item.resolvedRealPath.isNullOrBlank() -> com.example.viewmodel.ImportDestinationTarget.ORIGINAL_LOCATION
                                            else -> com.example.viewmodel.ImportDestinationTarget.SYNC_SUBFOLDER
                                        }
                                        item.copy(target = splitTarget)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) { Text(s.bulkCustomize, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                        }

                        if (mappingItems.any { it.target == com.example.viewmodel.ImportDestinationTarget.SYNC_SUBFOLDER } &&
                            availableFolders.isNotEmpty()
                        ) {
                            FlowRow(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(s.destSyncSubfolder + ":", style = MaterialTheme.typography.labelSmall)
                                SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                                    selected = sharedSyncFolderId == null,
                                    onClick = { sharedSyncFolderId = null },
                                    label = { Text("Sync Root") }
                                )
                                availableFolders.take(8).forEach { folder ->
                                    SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                                        selected = sharedSyncFolderId == folder.id,
                                        onClick = { sharedSyncFolderId = folder.id },
                                        label = { Text(folder.name, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(mappingItems.size) { index ->
                                val item = mappingItems[index]
                                val canOrig = !item.resolvedRealPath.isNullOrBlank() ||
                                    item.detectedFormat == com.example.pdf.DetectedImportFormat.PDF
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                item.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                item.detectedFormat.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        FlowRow(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (canOrig) {
                                                SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                                                    selected = item.target == com.example.viewmodel.ImportDestinationTarget.ORIGINAL_LOCATION,
                                                    onClick = {
                                                        mappingItems = mappingItems.toMutableList().also {
                                                            it[index] = item.copy(target = com.example.viewmodel.ImportDestinationTarget.ORIGINAL_LOCATION)
                                                        }
                                                    },
                                                    label = { Text(s.destOriginalLocation) }
                                                )
                                            }
                                            SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                                                selected = item.target == com.example.viewmodel.ImportDestinationTarget.SYNC_SUBFOLDER,
                                                onClick = {
                                                    mappingItems = mappingItems.toMutableList().also {
                                                        it[index] = item.copy(target = com.example.viewmodel.ImportDestinationTarget.SYNC_SUBFOLDER)
                                                    }
                                                },
                                                label = { Text(s.destSyncSubfolder) }
                                            )
                                            val stem = item.displayName.substringBeforeLast('.').ifBlank { item.displayName }
                                            SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                                                selected = item.target == com.example.viewmodel.ImportDestinationTarget.SAME_FOLDER_PDF,
                                                onClick = {
                                                    mappingItems = mappingItems.toMutableList().also {
                                                        it[index] = item.copy(target = com.example.viewmodel.ImportDestinationTarget.SAME_FOLDER_PDF)
                                                    }
                                                },
                                                label = { Text("$stem.pdf") }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        ) {
                            SlateOutlinedButton(
                                onClick = { mode = "choice" },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) { Text("Back") }
                            SlatePrimaryButton(onClick = {
                                onConfirmSeparateWithMapping?.invoke(mappingItems, sharedSyncFolderId)
                            }) { Text(s.confirm) }
                        }
                    }

                    "merge" -> {
                        OutlinedTextField(
                            value = mergeName,
                            onValueChange = { mergeName = it },
                            label = { Text("Merged PDF File Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = fitSameSize, onCheckedChange = { fitSameSize = it })
                            Text("Fit all pages to consistent paper width", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        ) {
                            SlateOutlinedButton(
                                onClick = { mode = "choice" },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) { Text("Back") }
                            SlatePrimaryButton(
                                onClick = { onMergeAll(mergeName.ifBlank { "Merged_Import" }, fitSameSize) }
                            ) { Text("Merge & Open") }
                        }
                    }

                    "append" -> {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search Existing Notebooks") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val filtered = remember(allDocs, searchQuery) {
                            if (searchQuery.isBlank()) allDocs
                            else allDocs.filter { it.name.contains(searchQuery, ignoreCase = true) }
                        }
                        LazyColumn(modifier = Modifier.height(170.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(filtered, key = { it.id }) { doc ->
                                val isSel = selectedDoc?.id == doc.id
                                Surface(
                                    onClick = { selectedDoc = doc },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSel) slateTheme.dockActiveBg else MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(1.dp, if (isSel) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            doc.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("${doc.pageCount}p", style = MaterialTheme.typography.labelSmall, color = if (isSel) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        val target = selectedDoc
                        if (target != null) {
                            Text("Insert Position:", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                                    selected = positionMode == "start",
                                    onClick = { positionMode = "start" },
                                    label = { Text("Beginning") }
                                )
                                SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                                    selected = positionMode == "end",
                                    onClick = { positionMode = "end" },
                                    label = { Text("End (${target.pageCount}p)") }
                                )
                                SlateFilterChip(shape = RoundedCornerShape(16.dp), colors = slateFilterChipColors(),
                                    selected = positionMode == "after",
                                    onClick = { positionMode = "after" },
                                    label = { Text("After Page") }
                                )
                            }
                            if (positionMode == "after") {
                                OutlinedTextField(
                                    value = afterPageInput,
                                    onValueChange = { afterPageInput = it.filter(Char::isDigit) },
                                    label = { Text("After Page (1..${target.pageCount.coerceAtLeast(1)})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        ) {
                            SlateOutlinedButton(
                                onClick = { mode = "choice" },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) { Text("Back") }
                            SlatePrimaryButton(
                                enabled = target != null,
                                onClick = {
                                    target?.let { doc ->
                                        val insertIdx = when (positionMode) {
                                            "start" -> 0
                                            "after" -> (afterPageInput.toIntOrNull() ?: doc.pageCount).coerceIn(0, doc.pageCount)
                                            else -> doc.pageCount
                                        }
                                        onAddToExisting(doc, insertIdx)
                                    }
                                }
                            ) { Text("Add Pages") }
                        }
                    }
                }
            }
        }
    }
}

/**
 * #07 / Universal CamScanner Queue: Review, Auto/Manual Perspective Crop, Rotate,
 * 6 Pro Effects, Extract Text, Sign, Reorder & Save/Create PDF from gallery images.
 */
@Composable
fun ImageCropQueueDialog(
    uris: List<Uri>,
    onDismiss: () -> Unit,
    onCreatePdf: (bitmaps: List<Bitmap>, title: String) -> Unit
) {
    val context = LocalContext.current
    val batchItems = remember { mutableStateListOf<CamScannerBatchItem>() }
    var title by remember { mutableStateOf("Images_${System.currentTimeMillis() % 1000}") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(uris) {
        isLoading = true
        val loaded = withContext(Dispatchers.IO) {
            uris.mapNotNull { uri ->
                runCatching {
                    val bmp = decodeRotatedBitmapFromUri(context, uri, maxDim = 2000) ?: return@mapNotNull null
                    val autoQuad = withContext(Dispatchers.Default) { detectDocumentQuad(bmp) }
                    CamScannerBatchItem(
                        sourceBitmap = bmp,
                        defaultAutoQuad = autoQuad,
                        quad = autoQuad,
                        autoCropEnabled = true,
                        filter = CamScannerFilter.ORIGINAL
                    )
                }.getOrNull()
            }
        }
        batchItems.clear()
        batchItems.addAll(loaded)
        isLoading = false
    }

    val isFullscreen = LocalImmersiveFullscreen.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Loading & detecting edges...",
                            color = MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            batchItems.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "No readable images selected.",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            SlatePrimaryButton(onClick = onDismiss) { Text("Close") }
                        }
                    }
                }
            }
            else -> {
                UniversalCamScannerEditor(
                    items = batchItems,
                    title = "PDF from Images",
                    showTitleInput = true,
                    documentTitle = title,
                    onDocumentTitleChange = { title = it },
                    confirmLabel = "Create PDF",
                    allowSaveGallery = true,
                    isFullscreen = isFullscreen,
                    onConfirm = { processed ->
                        onCreatePdf(
                            processed,
                            title.ifBlank { "Images_${System.currentTimeMillis() % 1000}" }
                        )
                    },
                    onCancel = onDismiss
                )
            }
        }
    }
}
