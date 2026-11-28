package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentEntity
import com.example.data.preferences.SettingsRepository
import com.example.model.HighlighterMode
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.model.PenStyle
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateToggleChip
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.toSlateToolIconKind
import com.example.viewmodel.EditorTool
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private val MozaBoardSwatches = listOf(
    0xFF1E90E6.toInt(), // Moza Classic Blue
    0xFF1B4332.toInt(), // Chalkboard Green
    0xFF16A34A.toInt(), // Vivid Green
    0xFF84CC16.toInt(), // Lime Green
    0xFF0F172A.toInt(), // Slate Chalkboard Dark
    0xFFFFFFFF.toInt(), // Crisp White
    0xFFFAF8F5.toInt(), // Warm Ivory
    0xFFFEF3C7.toInt(), // Cream Paper
    0xFFDBEAFE.toInt(), // Sky Blue
    0xFFD1FAE5.toInt(), // Mint
    0xFFEDE9FE.toInt(), // Lavender
    0xFFFEE2E2.toInt(), // Soft Rose
    0xFF2563EB.toInt(), // Cobalt
    0xFF0D9488.toInt(), // Teal
    0xFFD97706.toInt(), // Amber
    0xFFDC2626.toInt(), // Crimson
    0xFF7C3AED.toInt(), // Violet
    0xFF334155.toInt(), // Charcoal
    0xFF475569.toInt(), // Cool Gray
    0xFF0284C7.toInt(), // Azure
    0xFF000000.toInt()  // Pure Black
)

/** F13 & F27: Non-destructive Background Drawer */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackgroundPanel(
    currentSpec: PageBackgroundSpec?,
    onApplyBackground: (spec: PageBackgroundSpec, applyToAll: Boolean) -> Unit,
    onOpenColorBoardForBg: (applyToAll: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var applyAll by remember { mutableStateOf(false) }

    val bgImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val out = File(context.filesDir, "bg_${UUID.randomUUID()}.jpg")
                val ok = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { inp ->
                        FileOutputStream(out).use { o -> inp.copyTo(o) }
                    } != null
                }.getOrDefault(false)
                if (ok) {
                    onApplyBackground(
                        PageBackgroundSpec(PageBackgroundKind.CUSTOM_IMAGE, currentSpec?.colorArgb ?: 0xFFFFFFFF.toInt(), out.absolutePath),
                        applyAll
                    )
                }
            }
        }
    }

    val slateTheme = LocalSlateTheme.current
    val customSpec = LocalThemeCustomization.current
    val bgPanelRadius = slateTheme.radii.cardDp.coerceAtMost(22f).dp
    val bgPanelShape = resolveUiShape(customSpec.buttonShape, bgPanelRadius)
    Surface(
        shape = bgPanelShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .widthIn(min = 280.dp, max = 380.dp)
            .slateStyledSurface(shape = bgPanelShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
            .slateBorderEffect(cornerRadiusDp = bgPanelRadius, borderColor = slateTheme.dockBorder, glowColor = slateTheme.accent)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.backgroundPanelTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = slateTheme.text)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onApplyBackground(PageBackgroundSpec(PageBackgroundKind.NONE), applyAll) }) {
                        Text("Reset", color = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, s.close, tint = slateTheme.text, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Apply to all pages", style = MaterialTheme.typography.labelMedium, color = slateTheme.muted)
                Switch(checked = applyAll, onCheckedChange = { applyAll = it })
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = slateTheme.solidSurface2,
                contentColor = slateTheme.text
            ) {
                listOf("Color", "Discipline", "Template", "Image").forEachIndexed { idx, lbl ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(lbl, fontSize = 11.sp, maxLines = 1) }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MozaBoardSwatches.chunked(7).forEach { rowColors ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowColors.forEach { argb ->
                                    val isSel = currentSpec?.kind == PageBackgroundKind.SOLID_COLOR && currentSpec.colorArgb == argb
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(argb))
                                            .border(if (isSel) 2.5.dp else 1.dp, if (isSel) Color(0xFF38BDF8) else Color(0xFF475569), RoundedCornerShape(6.dp))
                                            .clickable {
                                                onApplyBackground(PageBackgroundSpec(PageBackgroundKind.SOLID_COLOR, argb), applyAll)
                                            }
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { onOpenColorBoardForBg(applyAll) },
                            border = BorderStroke(1.dp, slateTheme.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(AppIcons.Pipette, null, tint = slateTheme.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.colorBoardTitle, color = slateTheme.text)
                        }
                    }
                }
                1 -> {
                    val items = listOf(
                        PageBackgroundKind.CHALKBOARD_GREEN to "Chalkboard Green",
                        PageBackgroundKind.CHALKBOARD_DARK to "Slate Dark Board",
                        PageBackgroundKind.CHEM_HEX to "Chemistry Hex",
                        PageBackgroundKind.PHYSICS_GRID to "Physics Graph",
                        PageBackgroundKind.MATH_COORDINATES to "Math XY Plane",
                        PageBackgroundKind.ENGLISH_FOUR_LINE to "English 4-Line",
                        PageBackgroundKind.MUSIC_STAFF to "Music Staff"
                    )
                    val bgChipShape = resolveUiShape(customSpec.buttonShape, 10.dp)
                    val bgChipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = slateTheme.dockActiveBg,
                        selectedLabelColor = slateTheme.accent,
                        containerColor = slateTheme.surface2,
                        labelColor = slateTheme.text
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.forEach { (kind, lbl) ->
                            val isSel = currentSpec?.kind == kind
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    val col = when (kind) {
                                        PageBackgroundKind.CHALKBOARD_GREEN -> 0xFF1B4332.toInt()
                                        PageBackgroundKind.CHALKBOARD_DARK -> 0xFF0F172A.toInt()
                                        else -> 0xFFFFFFFF.toInt()
                                    }
                                    onApplyBackground(PageBackgroundSpec(kind, col), applyAll)
                                },
                                shape = bgChipShape,
                                colors = bgChipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSel,
                                    borderColor = slateTheme.border,
                                    selectedBorderColor = slateTheme.accent
                                ),
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
                2 -> {
                    val items = listOf(
                        PageBackgroundKind.NONE to "Original PDF",
                        PageBackgroundKind.LINED to "Ruled Notebook",
                        PageBackgroundKind.GRID to "Square Grid",
                        PageBackgroundKind.DOTTED to "Dot Grid",
                        PageBackgroundKind.CORNELL to "Cornell Notes"
                    )
                    val tplChipShape = resolveUiShape(customSpec.buttonShape, 10.dp)
                    val tplChipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = slateTheme.dockActiveBg,
                        selectedLabelColor = slateTheme.accent,
                        containerColor = slateTheme.surface2,
                        labelColor = slateTheme.text
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.forEach { (kind, lbl) ->
                            val isSel = currentSpec?.kind == kind
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    onApplyBackground(PageBackgroundSpec(kind, currentSpec?.colorArgb ?: 0xFFFFFFFF.toInt()), applyAll)
                                },
                                shape = tplChipShape,
                                colors = tplChipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSel,
                                    borderColor = slateTheme.border,
                                    selectedBorderColor = slateTheme.accent
                                ),
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
                3 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { bgImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(AppIcons.Image, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Choose Background Image")
                        }
                        if (currentSpec?.kind == PageBackgroundKind.CUSTOM_IMAGE) {
                            OutlinedButton(
                                onClick = { onApplyBackground(PageBackgroundSpec(PageBackgroundKind.NONE), applyAll) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Remove Image Background", color = Color(0xFFFCA5A5)) }
                        }
                    }
                }
            }
        }
    }
}

/** F24 + F25: MozaBook Treasure Box / Discipline Tools & Utilities */
@Composable
fun TreasureBoxPanel(
    activeSpotlight: Boolean,
    activeTimer: Boolean,
    activeCalc: Boolean,
    onInsertResource: (ResourceCatalogItem) -> Unit,
    onToggleSpotlight: () -> Unit,
    onToggleTimer: () -> Unit,
    onToggleCalc: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDiscipline by remember { mutableStateOf(ResourceDiscipline.CHEMISTRY) }
    var search by remember { mutableStateOf("") }

    val slateTheme = LocalSlateTheme.current
    val customSpec = LocalThemeCustomization.current
    val tbRadius = slateTheme.radii.cardDp.coerceAtMost(22f).dp
    val tbShape = resolveUiShape(customSpec.buttonShape, tbRadius)
    Surface(
        shape = tbShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .widthIn(min = 290.dp, max = 380.dp)
            .fillMaxHeight(0.76f)
            .slateStyledSurface(shape = tbShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
            .slateBorderEffect(cornerRadiusDp = tbRadius, borderColor = slateTheme.dockBorder, glowColor = slateTheme.accent)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    s.treasureBoxTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Close, s.close, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                listOf("Discipline tool", "Tools").forEachIndexed { idx, lbl ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(lbl, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    val discChipShape = resolveUiShape(customSpec.buttonShape, 10.dp)
                    val discChipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = slateTheme.dockActiveBg,
                        selectedLabelColor = slateTheme.accent,
                        containerColor = slateTheme.surface2,
                        labelColor = slateTheme.text
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ResourceDiscipline.entries.forEach { disc ->
                            val isSel = selectedDiscipline == disc
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedDiscipline = disc },
                                shape = discChipShape,
                                colors = discChipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSel,
                                    borderColor = slateTheme.border,
                                    selectedBorderColor = slateTheme.accent
                                ),
                                label = { Text(disc.titleEn) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search tools...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val filtered = remember(selectedDiscipline, search) {
                        ResourceCatalog.allItems.filter {
                            it.discipline == selectedDiscipline &&
                                (search.isBlank() || it.name.contains(search, true) || it.nameBn.contains(search, true))
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            Surface(
                                onClick = { onInsertResource(item) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White)
                                            .padding(4.dp)
                                    ) {
                                        ResourceItemVectorPreview(
                                            resourceId = item.id,
                                            tintArgb = item.defaultColorArgb,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Text(
                                        item.name,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 10.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val toolsList = listOf(
                        Triple("Spotlight Reveal", activeSpotlight, onToggleSpotlight),
                        Triple("Class Timer", activeTimer, onToggleTimer),
                        Triple("Calculator", activeCalc, onToggleCalc)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(toolsList) { (label, active, action) ->
                            Surface(
                                onClick = action,
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (active) 1.5.dp else 1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        label,
                                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** F26: My Computer File Explorer Side Panel */
@Composable
fun FileExplorerSidePanel(
    allDocs: List<DocumentEntity>,
    currentDocId: String,
    pinned: Boolean,
    onTogglePin: () -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    onInsertDocIntoBoard: (DocumentEntity) -> Unit,
    onOpenSystemPdfPicker: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, RECENT, FAVORITE
    var selectedDoc by remember { mutableStateOf<DocumentEntity?>(allDocs.firstOrNull { it.id == currentDocId }) }

    val filteredDocs = remember(allDocs, searchQuery, filterMode) {
        val base = when (filterMode) {
            "RECENT" -> allDocs.sortedByDescending { it.lastOpenedAt }.take(12)
            "FAVORITE" -> allDocs.filter { it.isFavorite }
            else -> allDocs
        }
        if (searchQuery.isBlank()) base else base.filter { it.name.contains(searchQuery, true) }
    }

    val slateTheme = LocalSlateTheme.current
    val customSpec = LocalThemeCustomization.current
    val explorerRadius = slateTheme.radii.cardDp.coerceAtMost(22f).dp
    val explorerShape = resolveUiShape(customSpec.buttonShape, explorerRadius)
    Surface(
        shape = explorerShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .widthIn(min = 270.dp, max = 350.dp)
            .fillMaxHeight(0.84f)
            .slateStyledSurface(shape = explorerShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
            .slateBorderEffect(cornerRadiusDp = explorerRadius, borderColor = slateTheme.dockBorder, glowColor = slateTheme.accent)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.myComputerTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = slateTheme.text)
                Row {
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(30.dp)) {
                        Icon(AppIcons.PushPin, "Pin", tint = if (pinned) slateTheme.accent else slateTheme.muted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, s.close, tint = slateTheme.text, modifier = Modifier.size(18.dp))
                    }
                }
            }

            val expChipShape = resolveUiShape(customSpec.buttonShape, 10.dp)
            val expChipColors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = slateTheme.dockActiveBg,
                selectedLabelColor = slateTheme.accent,
                containerColor = slateTheme.surface2,
                labelColor = slateTheme.text
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "Library", "RECENT" to "Recent", "FAVORITE" to "Starred").forEach { (key, lbl) ->
                    val isSel = filterMode == key
                    FilterChip(
                        selected = isSel,
                        onClick = { filterMode = key },
                        shape = expChipShape,
                        colors = expChipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSel,
                            borderColor = slateTheme.border,
                            selectedBorderColor = slateTheme.accent
                        ),
                        label = { Text(lbl) }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search files...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(onClick = onOpenSystemPdfPicker, border = BorderStroke(1.dp, slateTheme.border), modifier = Modifier.fillMaxWidth()) {
                Icon(AppIcons.FileOpen, null, tint = slateTheme.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Browse Device Storage...", color = slateTheme.text)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredDocs, key = { it.id }) { doc ->
                    val isSel = selectedDoc?.id == doc.id
                    Surface(
                        onClick = { selectedDoc = doc },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) slateTheme.dockActiveBg else slateTheme.solidSurface2,
                        border = BorderStroke(1.dp, if (isSel) slateTheme.accent else slateTheme.border)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(AppIcons.Folder, null, tint = slateTheme.secondary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.name, color = slateTheme.text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${doc.pageCount} pages • ${doc.sizeBytes / 1024} KB", color = slateTheme.muted, style = MaterialTheme.typography.labelSmall)
                            }
                            if (doc.isFavorite) Icon(Icons.Default.Star, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            selectedDoc?.let { sel ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = slateTheme.solidSurface,
                    border = BorderStroke(1.dp, slateTheme.border)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onOpenDocument(sel); if (!pinned) onDismiss() },
                            enabled = sel.id != currentDocId,
                            modifier = Modifier.weight(1f)
                        ) { Text("Open", maxLines = 1) }
                        OutlinedButton(
                            onClick = { onInsertDocIntoBoard(sel); if (!pinned) onDismiss() },
                            enabled = sel.id != currentDocId,
                            border = BorderStroke(1.dp, slateTheme.border),
                            modifier = Modifier.weight(1f)
                        ) { Text("Merge In", color = slateTheme.text, maxLines = 1) }
                    }
                }
            }
        }
    }
}

/** Main 3-Dash Menu Popup matching PopupCard styling */
@Composable
fun MozaMainMenuPopup(
    initialSection: String = "ROOT",
    isFullscreen: Boolean = false,
    isSaved: Boolean = true,
    onImport: () -> Unit,
    onOpenExport: () -> Unit,
    onExportFlattenedPdf: () -> Unit = {},
    onSave: () -> Unit,
    onSendToDevice: () -> Unit = {},
    onOpenPageLayout: () -> Unit,
    onModeFullscreen: () -> Unit,
    onModeDesktopOverlay: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var section by remember(initialSection) { mutableStateOf(initialSection) }

    val slateTheme = LocalSlateTheme.current
    val menuRadius = slateTheme.radii.cardDp.coerceAtMost(22f).dp
    val menuShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, menuRadius)
    Surface(
        shape = menuShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .width(244.dp)
            .slateStyledSurface(shape = menuShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
            .slateBorderEffect(cornerRadiusDp = menuRadius, borderColor = slateTheme.dockBorder, glowColor = slateTheme.accent)
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (section != "ROOT") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { section = "ROOT" }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        s.modeLabel,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            when (section) {
                "ROOT" -> {
                    MenuPopupRow(s.importLabel, AppIcons.FileOpen) { onDismiss(); onImport() }
                    MenuPopupRow(s.exportLabel, AppIcons.DriveFileMove) { onDismiss(); onOpenExport() }
                    MenuPopupRow(s.exportFlattenedPdf, AppIcons.ExportPdf) { onDismiss(); onExportFlattenedPdf() }
                    MenuPopupRow(
                        label = s.save,
                        icon = AppIcons.Save,
                        trailingContent = if (isSaved) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Saved",
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null
                    ) { onDismiss(); onSave() }
                    MenuPopupRow(s.sendToDevice, Icons.Default.Share) { onDismiss(); onSendToDevice() }
                    MenuPopupRow(s.pageLayoutTitle, AppIcons.Layers) { onDismiss(); onOpenPageLayout() }
                    MenuPopupRow(s.modeLabel, AppIcons.LaptopWindows) { section = "MODE" }
                }
                "MODE" -> {
                    val pillTrackColor by animateColorAsState(
                        targetValue = if (isFullscreen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        label = "fullscreenTrack"
                    )
                    val thumbOffset by animateDpAsState(
                        targetValue = if (isFullscreen) 18.dp else 2.dp,
                        label = "fullscreenThumb"
                    )
                    MenuPopupRow(
                        label = s.fullscreenModeLabel,
                        icon = if (isFullscreen) AppIcons.FullscreenExit else AppIcons.Fullscreen,
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    if (isFullscreen) "ON" else "OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFullscreen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(20.dp)
                                        .clip(CircleShape)
                                        .background(pillTrackColor)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = thumbOffset, y = 2.dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    ) {
                        onModeFullscreen()
                    }
                    MenuPopupRow(s.displayOverlayMode, AppIcons.LaptopWindows) { onDismiss(); onModeDesktopOverlay() }
                }
            }
        }
    }
}

@Composable
private fun MenuPopupRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            label,
            color = tint,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        trailingContent?.invoke()
    }
}

/** F15 + F22: Unsaved Changes Confirmation Dialog on Exit / Open / New */
@Composable
fun UnsavedChangesDialog(
    isFullscreen: Boolean = false,
    onSaveAndProceed: () -> Unit,
    onDiscardAndProceed: () -> Unit,
    onCancel: () -> Unit
) {
    val s = LocalAppStrings.current
    SlateAlertDialog(
        onDismissRequest = onCancel,
        properties = androidx.compose.ui.window.DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            com.example.ui.theme.EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text(s.unsavedExitTitle)
        },
        text = { Text(s.unsavedExitMessage) },
        confirmButton = {
            Button(onClick = onSaveAndProceed) { Text("Yes, Save") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onCancel) { Text(s.cancel) }
                TextButton(
                    onClick = onDiscardAndProceed,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("No, Discard") }
            }
        }
    )
}

/** F23: In-app Floating Presentation Assistant Bar delegating to SharedFloatingToolDock */
@Composable
fun FloatingVerticalAssistantBar(
    activeTool: EditorTool,
    editingEnabled: Boolean,
    currentPageIndex: Int = 0,
    pageCount: Int = 1,
    activeColor: Int = 0xFF2563EB.toInt(),
    penColorArgb: Int = activeColor,
    highlighterColorArgb: Int = activeColor,
    strokeWidth: Float = 3.5f,
    opacity: Float = 1f,
    penStyle: PenStyle = PenStyle.BALLPOINT,
    highlighterMode: HighlighterMode = HighlighterMode.FREEHAND,
    hlWaveAmplitude: Float = 1.0f,
    eraserIsPixel: Boolean = false,
    eraserSize: Float = 18f,
    laserColorArgb: Int = 0xFFEF4444.toInt(),
    laserWidth: Float = 6f,
    laserFadeSec: Float = 1.5f,
    laserPointOnly: Boolean = false,
    laserBlink: Boolean = true,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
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
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onExitPresentation: () -> Unit,
    modifier: Modifier = Modifier
) {
    SharedFloatingToolDock(
        activeTool = activeTool,
        editingEnabled = editingEnabled,
        showPageArrows = true,
        currentPageIndex = currentPageIndex,
        pageCount = pageCount,
        activeColor = activeColor,
        penColorArgb = penColorArgb,
        highlighterColorArgb = highlighterColorArgb,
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
        dismissSubmenuTick = dismissSubmenuTick,
        onSelectTool = onSelectTool,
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
        onClearCurrentPage = onClearCurrentPage,
        onToggleEditing = onToggleEditing,
        onPrevPage = onPrevPage,
        onNextPage = onNextPage,
        onExitPresentation = onExitPresentation,
        modifier = modifier
    )
}

/** F24: Classroom Mini-Tools Overlays (Spotlight Shade, Analog Timer, Scientific Calculator) */
@Composable
fun ClassroomMiniToolsOverlay(
    showSpotlight: Boolean,
    showTimer: Boolean,
    showCalculator: Boolean,
    onCloseSpotlight: () -> Unit,
    onCloseTimer: () -> Unit,
    onCloseCalculator: () -> Unit,
    onSpotlightShadeChanged: ((Float?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerW = with(density) { maxWidth.toPx() }.coerceAtLeast(300f)
        val containerH = with(density) { maxHeight.toPx() }.coerceAtLeast(300f)

        // Spotlight Curtain / Reveal Shade
        if (showSpotlight) {
            var shadeYFrac by remember { mutableFloatStateOf(0.5f) }
            LaunchedEffect(showSpotlight, shadeYFrac) {
                onSpotlightShadeChanged?.invoke(shadeYFrac)
            }
            DisposableEffect(Unit) {
                onDispose { onSpotlightShadeChanged?.invoke(null) }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(shadeYFrac.coerceIn(0.15f, 0.92f))
                    .background(Color(0xEB0F172A))
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            shadeYFrac = (shadeYFrac + drag.y / 1200f).coerceIn(0.15f, 0.92f)
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Drag shade edge • Spotlight Curtain", color = Color.White, fontSize = 12.sp)
                    IconButton(onClick = onCloseSpotlight, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, "Close Shade", tint = Color(0xFFFCA5A5))
                    }
                }
            }
        }

        // Movable & Resizable Classroom Timer / Stopwatch with Analog Clock Dial (§8)
        if (showTimer) {
            val s = LocalAppStrings.current
            var isTimerMode by remember { mutableStateOf(true) }
            var presetTotalMinutes by remember { mutableIntStateOf(5) }
            var remainingSec by remember { mutableIntStateOf(5 * 60) }
            var stopwatchSec by remember { mutableIntStateOf(0) }
            var running by remember { mutableStateOf(false) }

            LaunchedEffect(running, isTimerMode) {
                while (running) {
                    delay(1000L)
                    if (isTimerMode) {
                        if (remainingSec > 0) {
                            remainingSec--
                        } else {
                            running = false
                        }
                    } else {
                        stopwatchSec++
                    }
                }
            }

            val displayTotal = if (isTimerMode) remainingSec else stopwatchSec
            val hh = displayTotal / 3600
            val mm = (displayTotal % 3600) / 60
            val ss = displayTotal % 60

            val timerTheme = LocalSlateTheme.current
            MovableResizableToolWindow(
                title = if (isTimerMode) s.timerLabel else s.stopwatchLabel,
                minimizedBadgeText = if (hh > 0) "⏱ %02d:%02d:%02d".format(hh, mm, ss) else "⏱ %02d:%02d".format(mm, ss),
                accentColor = timerTheme.accent,
                baseWidthDp = 244f,
                initialX = (containerW - with(density) { 260.dp.toPx() }).coerceAtLeast(16f),
                initialY = 80f,
                containerW = containerW,
                containerH = containerH,
                onClose = onCloseTimer
            ) { uiScale ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((6f * uiScale).coerceAtLeast(3f).dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy((5f * uiScale).coerceAtLeast(3f).dp)
                    ) {
                        Surface(
                            onClick = { running = false; isTimerMode = true },
                            shape = RoundedCornerShape((8f * uiScale).coerceAtLeast(5f).dp),
                            color = if (isTimerMode) timerTheme.dockActiveBg else timerTheme.solidSurface2,
                            border = BorderStroke(1.dp, if (isTimerMode) timerTheme.accent else timerTheme.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = s.timerLabel,
                                color = if (isTimerMode) timerTheme.accent else timerTheme.text,
                                fontSize = (10.5f * uiScale).coerceIn(8f, 15f).sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = (6f * uiScale).coerceAtLeast(3f).dp, vertical = (4.5f * uiScale).coerceAtLeast(2.5f).dp)
                            )
                        }
                        Surface(
                            onClick = { running = false; isTimerMode = false },
                            shape = RoundedCornerShape((8f * uiScale).coerceAtLeast(5f).dp),
                            color = if (!isTimerMode) timerTheme.dockActiveBg else timerTheme.solidSurface2,
                            border = BorderStroke(1.dp, if (!isTimerMode) timerTheme.accent else timerTheme.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = s.stopwatchLabel,
                                color = if (!isTimerMode) timerTheme.accent else timerTheme.text,
                                fontSize = (10.5f * uiScale).coerceIn(8f, 15f).sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = (6f * uiScale).coerceAtLeast(3f).dp, vertical = (4.5f * uiScale).coerceAtLeast(2.5f).dp)
                            )
                        }
                    }

                    if (isTimerMode) {
                        val dialMinutesFloat = if (running) {
                            (remainingSec / 60f).coerceAtLeast(0f)
                        } else {
                            presetTotalMinutes.toFloat()
                        }
                        AnalogTimerDial(
                            totalMinutes = dialMinutesFloat,
                            interactive = !running,
                            dialSizeDp = (156f * uiScale).coerceIn(84f, 240f),
                            onMinutesChanged = { newMins ->
                                presetTotalMinutes = newMins.coerceIn(1, 180)
                                remainingSec = presetTotalMinutes * 60
                            }
                        )

                        if (!running) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy((4f * uiScale).coerceAtLeast(2f).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(5 to "5m", 15 to "15m", 25 to "25m", 30 to "30m", 60 to "1h").forEach { (mins, lbl) ->
                                    val selected = presetTotalMinutes == mins
                                    Surface(
                                        onClick = {
                                            presetTotalMinutes = mins
                                            remainingSec = mins * 60
                                        },
                                        shape = RoundedCornerShape((7f * uiScale).coerceAtLeast(4f).dp),
                                        color = if (selected) timerTheme.accent else timerTheme.solidSurface2,
                                        border = BorderStroke(1.dp, if (selected) timerTheme.accent else timerTheme.border),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = if (selected) timerTheme.accentFg else timerTheme.text,
                                            fontSize = (9.5f * uiScale).coerceIn(7.5f, 14f).sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = (2f * uiScale).coerceAtLeast(1f).dp, vertical = (3.5f * uiScale).coerceAtLeast(2f).dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "%02d:%02d:%02d".format(hh, mm, ss),
                        color = if (isTimerMode && remainingSec == 0) MaterialTheme.colorScheme.error else timerTheme.text,
                        fontSize = (22f * uiScale).coerceIn(13f, 34f).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy((6f * uiScale).coerceAtLeast(3f).dp)
                    ) {
                        Button(
                            onClick = {
                                if (isTimerMode && remainingSec == 0) {
                                    remainingSec = presetTotalMinutes.coerceAtLeast(1) * 60
                                }
                                running = !running
                            },
                            contentPadding = PaddingValues(horizontal = (8f * uiScale).coerceAtLeast(4f).dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height((32f * uiScale).coerceIn(22f, 44f).dp)
                        ) {
                            Text(
                                if (running) "Pause" else "Start",
                                fontSize = (11f * uiScale).coerceIn(8.5f, 15f).sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                running = false
                                if (isTimerMode) {
                                    remainingSec = presetTotalMinutes * 60
                                } else {
                                    stopwatchSec = 0
                                }
                            },
                            contentPadding = PaddingValues(horizontal = (8f * uiScale).coerceAtLeast(4f).dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height((32f * uiScale).coerceIn(22f, 44f).dp)
                        ) {
                            Text(
                                "Reset",
                                color = Color(0xFFFCA5A5),
                                fontSize = (11f * uiScale).coerceIn(8.5f, 15f).sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Movable & Resizable Classroom Calculator Widget (Dual-Line History + Collapsible Scientific Mode)
        if (showCalculator) {
            var historyExpr by remember { mutableStateOf("") }
            var expr by remember { mutableStateOf("0") }
            var pendingOp by remember { mutableStateOf<Char?>(null) }
            var acc by remember { mutableStateOf(0.0) }
            var freshEntry by remember { mutableStateOf(true) }
            var scientificExpanded by remember { mutableStateOf(false) }

            fun formatCalcNum(v: Double): String {
                if (v.isNaN() || v.isInfinite()) return "Error"
                val clean = if (abs(v) < 1e-12) 0.0 else v
                return if (clean % 1.0 == 0.0 && abs(clean) < 1e14) {
                    clean.toLong().toString()
                } else {
                    "%.6f".format(clean).trimEnd('0').trimEnd('.')
                }
            }

            fun pressDigit(d: String) {
                if (d == ".") {
                    if (freshEntry) {
                        expr = "0."
                        freshEntry = false
                    } else if (!expr.contains('.')) {
                        expr += "."
                    }
                } else {
                    expr = if (freshEntry || expr == "0" || expr == "Error") d else expr + d
                    freshEntry = false
                }
            }

            fun applyOp(op: Char?) {
                val cur = expr.toDoubleOrNull() ?: 0.0
                val result = when (pendingOp) {
                    '+' -> acc + cur
                    '-' -> acc - cur
                    '×' -> acc * cur
                    '÷' -> if (cur != 0.0) acc / cur else Double.NaN
                    else -> cur
                }
                if (op == null) {
                    historyExpr = if (pendingOp != null) "${formatCalcNum(acc)} $pendingOp ${formatCalcNum(cur)} =" else "${formatCalcNum(cur)} ="
                } else {
                    historyExpr = "${formatCalcNum(result)} $op"
                }
                acc = if (result.isNaN()) 0.0 else result
                expr = formatCalcNum(result)
                pendingOp = op
                freshEntry = true
            }

            fun applyUnary(opName: String, fn: (Double) -> Double) {
                val cur = expr.toDoubleOrNull() ?: 0.0
                val res = fn(cur)
                historyExpr = "$opName(${formatCalcNum(cur)}) ="
                expr = formatCalcNum(res)
                if (pendingOp == null) acc = if (res.isNaN()) 0.0 else res
                freshEntry = true
            }

            val calcTheme = LocalSlateTheme.current
            MovableResizableToolWindow(
                title = "Calculator",
                minimizedBadgeText = "🧮 $expr",
                accentColor = calcTheme.accent,
                baseWidthDp = 248f,
                initialX = (containerW * 0.5f - with(density) { 124.dp.toPx() }).coerceAtLeast(16f),
                initialY = (containerH * 0.30f).coerceAtLeast(80f),
                containerW = containerW,
                containerH = containerH,
                onClose = onCloseCalculator
            ) { uiScale ->
                Column(verticalArrangement = Arrangement.spacedBy((5f * uiScale).dp)) {
                    Surface(
                        color = calcTheme.solidSurface2,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, calcTheme.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = (9f * uiScale).dp, vertical = (6f * uiScale).dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = historyExpr.ifEmpty { " " },
                                color = calcTheme.muted,
                                fontSize = (11f * uiScale).coerceIn(8.5f, 15f).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End
                            )
                            Text(
                                text = expr,
                                color = calcTheme.text,
                                fontSize = (20f * uiScale).coerceIn(13f, 28f).sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { scientificExpanded = !scientificExpanded },
                            shape = RoundedCornerShape(7.dp),
                            color = if (scientificExpanded) calcTheme.dockActiveBg else calcTheme.solidSurface2,
                            border = BorderStroke(1.dp, if (scientificExpanded) calcTheme.accent else calcTheme.border)
                        ) {
                            Text(
                                text = if (scientificExpanded) "Scientific ▲" else "Scientific ▼",
                                color = if (scientificExpanded) calcTheme.accent else calcTheme.text,
                                fontSize = (10f * uiScale).coerceIn(8f, 13f).sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = (8f * uiScale).dp, vertical = (3f * uiScale).dp)
                            )
                        }
                        Text(
                            text = if (pendingOp != null) "deg" else "ready",
                            color = calcTheme.muted,
                            fontSize = (9.5f * uiScale).coerceIn(7.5f, 12f).sp
                        )
                    }

                    if (scientificExpanded) {
                        listOf(
                            listOf("sin", "cos", "tan", "π"),
                            listOf("log", "ln", "√", "x²")
                        ).forEach { sciRow ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((4f * uiScale).dp)) {
                                sciRow.forEach { fnKey ->
                                    Surface(
                                        onClick = {
                                            when (fnKey) {
                                                "sin" -> applyUnary("sin") { sin(it * PI / 180.0) }
                                                "cos" -> applyUnary("cos") { cos(it * PI / 180.0) }
                                                "tan" -> applyUnary("tan") { tan(it * PI / 180.0) }
                                                "log" -> applyUnary("log") { if (it > 0.0) log10(it) else Double.NaN }
                                                "ln" -> applyUnary("ln") { if (it > 0.0) ln(it) else Double.NaN }
                                                "√" -> applyUnary("√") { if (it >= 0.0) sqrt(it) else Double.NaN }
                                                "x²" -> applyUnary("sq") { it * it }
                                                "π" -> {
                                                    expr = formatCalcNum(PI)
                                                    freshEntry = false
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(7.dp),
                                        color = calcTheme.solidSurface,
                                        border = BorderStroke(0.8.dp, calcTheme.border),
                                        modifier = Modifier.weight(1f).height((27f * uiScale).coerceIn(22f, 38f).dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(fnKey, color = calcTheme.accent, fontWeight = FontWeight.SemiBold, fontSize = (11f * uiScale).sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    listOf(
                        listOf("C", "⌫", "±", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "-"),
                        listOf("1", "2", "3", "+"),
                        listOf("0", ".", "=")
                    ).forEach { rowBtns ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((4f * uiScale).dp)) {
                            rowBtns.forEach { key ->
                                val weightVal = if (key == "0") 2f else 1f
                                val isOp = key in listOf("=", "+", "-", "×", "÷")
                                val isFn = key in listOf("C", "⌫", "±")
                                Surface(
                                    onClick = {
                                        when (key) {
                                            "C" -> { historyExpr = ""; expr = "0"; acc = 0.0; pendingOp = null; freshEntry = true }
                                            "⌫" -> {
                                                if (!freshEntry && expr != "Error") {
                                                    expr = if (expr.length <= 1 || (expr.length == 2 && expr.startsWith("-"))) "0" else expr.dropLast(1)
                                                }
                                            }
                                            "±" -> {
                                                val v = expr.toDoubleOrNull()
                                                if (v != null && v != 0.0) expr = formatCalcNum(-v)
                                            }
                                            "=" -> applyOp(null)
                                            "+", "-", "×", "÷" -> applyOp(key[0])
                                            else -> pressDigit(key)
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isOp -> calcTheme.accent
                                        isFn -> calcTheme.dockActiveBg
                                        else -> calcTheme.solidSurface2
                                    },
                                    border = BorderStroke(0.75.dp, calcTheme.border),
                                    modifier = Modifier.weight(weightVal).height((31f * uiScale).coerceIn(24f, 44f).dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            key,
                                            color = if (isOp) calcTheme.accentFg else calcTheme.text,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (13f * uiScale).sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovableResizableToolWindow(
    title: String,
    accentColor: Color,
    baseWidthDp: Float,
    initialX: Float,
    initialY: Float,
    containerW: Float,
    containerH: Float,
    minimizedBadgeText: String? = null,
    onClose: () -> Unit,
    content: @Composable (uiScale: Float) -> Unit
) {
    var offsetX by remember { mutableFloatStateOf(initialX) }
    var offsetY by remember { mutableFloatStateOf(initialY) }
    var uiScale by remember { mutableFloatStateOf(1f) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    var isMinimized by remember { mutableStateOf(false) }

    val maxAllowedX = (containerW - cardSize.width.toFloat()).coerceAtLeast(0f)
    val maxAllowedY = (containerH - cardSize.height.toFloat()).coerceAtLeast(0f)
    val clampedX = offsetX.coerceIn(0f, maxAllowedX)
    val clampedY = offsetY.coerceIn(0f, maxAllowedY)

    val slateTheme = LocalSlateTheme.current
    if (isMinimized) {
        val pillShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, 999.dp)
        Surface(
            shape = pillShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .onSizeChanged { cardSize = it }
                .slateStyledSurface(shape = pillShape, baseColor = slateTheme.popupBg, accentColor = accentColor, isPopupOrDock = true)
                .slateBorderEffect(cornerRadiusDp = 24.dp, borderColor = accentColor, glowColor = accentColor, isHighlighted = true)
                .pointerInput(containerW, containerH) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val mX = (containerW - cardSize.width.toFloat()).coerceAtLeast(0f)
                        val mY = (containerH - cardSize.height.toFloat()).coerceAtLeast(0f)
                        offsetX = (offsetX + drag.x).coerceIn(0f, mX)
                        offsetY = (offsetY + drag.y).coerceIn(0f, mY)
                    }
                }
                .clickable { isMinimized = false }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = minimizedBadgeText ?: title,
                    color = slateTheme.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close $title",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .size(15.dp)
                        .clickable { onClose() }
                )
            }
        }
        return
    }

    val floatCardRadius = slateTheme.radii.cardDp.coerceAtMost(22f).dp
    val floatCardShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, floatCardRadius)
    Surface(
        shape = floatCardShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = Modifier
            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
            .width((baseWidthDp * uiScale).dp)
            .onSizeChanged { cardSize = it }
            .slateStyledSurface(shape = floatCardShape, baseColor = slateTheme.popupBg, accentColor = accentColor, isPopupOrDock = true)
            .slateBorderEffect(cornerRadiusDp = floatCardRadius, borderColor = accentColor, glowColor = accentColor)
    ) {
        Box {
            Column(
                modifier = Modifier.padding((10f * uiScale).coerceAtLeast(6f).dp),
                verticalArrangement = Arrangement.spacedBy((6f * uiScale).coerceAtLeast(3f).dp)
            ) {
                // Draggable Top Header Handle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(containerW, containerH) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val mX = (containerW - cardSize.width.toFloat()).coerceAtLeast(0f)
                                val mY = (containerH - cardSize.height.toFloat()).coerceAtLeast(0f)
                                offsetX = (offsetX + drag.x).coerceIn(0f, mX)
                                offsetY = (offsetY + drag.y).coerceIn(0f, mY)
                            }
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⋮⋮ $title",
                        color = accentColor,
                        fontSize = (12f * uiScale).coerceIn(9f, 16f).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { isMinimized = true }, modifier = Modifier.size((24f * uiScale).coerceIn(18f, 32f).dp)) {
                        Icon(
                            AppIcons.Remove,
                            contentDescription = "Minimize $title",
                            tint = slateTheme.muted,
                            modifier = Modifier.size((15f * uiScale).coerceIn(12f, 20f).dp)
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size((24f * uiScale).coerceIn(18f, 32f).dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close $title",
                            tint = slateTheme.text,
                            modifier = Modifier.size((15f * uiScale).coerceIn(12f, 20f).dp)
                        )
                    }
                }

                content(uiScale)

                Spacer(Modifier.height(6.dp))
            }

            // Bottom-Right Corner Resize Handle (shrink or expand freely)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            uiScale = (uiScale + (drag.x + drag.y) / 360f).coerceIn(0.60f, 1.55f)
                        }
                    },
                contentAlignment = Alignment.BottomEnd
            ) {
                Text(
                    text = "◢",
                    color = accentColor.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(end = 5.dp, bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun AnalogTimerDial(
    totalMinutes: Float,
    interactive: Boolean,
    dialSizeDp: Float,
    onMinutesChanged: (Int) -> Unit
) {
    val labelPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#CBD5E1")
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    var isDragging by remember { mutableStateOf(false) }
    var accumulatedDeg by remember { mutableFloatStateOf((totalMinutes * 6f).coerceIn(6f, 1080f)) }
    LaunchedEffect(totalMinutes, interactive) {
        if (!isDragging) {
            accumulatedDeg = (totalMinutes * 6f).coerceIn(6f, 1080f)
        }
    }

    Box(
        modifier = Modifier
            .size(dialSizeDp.dp)
            .then(
                if (interactive) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            isDragging = true
                            try {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                down.consume()
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                fun degFromPos(pos: Offset): Float {
                                    var deg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat() + 90f
                                    if (deg < 0f) deg += 360f
                                    return deg
                                }
                                var prevDeg = degFromPos(down.position)
                                val curTurnBase = (accumulatedDeg / 360f).toInt() * 360f
                                val tappedMinInTurn = (prevDeg / 6f).roundToInt().coerceIn(0, 59)
                                val initialTarget = if (curTurnBase == 0f && tappedMinInTurn == 0) 60 else (curTurnBase / 6f).roundToInt() + tappedMinInTurn
                                accumulatedDeg = (initialTarget * 6f).coerceIn(6f, 1080f)
                                onMinutesChanged(initialTarget.coerceIn(1, 180))

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull() ?: break
                                    if (!ch.pressed) break
                                    ch.consume()
                                    val curDeg = degFromPos(ch.position)
                                    var delta = curDeg - prevDeg
                                    if (delta > 180f) delta -= 360f
                                    if (delta < -180f) delta += 360f
                                    accumulatedDeg = (accumulatedDeg + delta).coerceIn(6f, 1080f)
                                    prevDeg = curDeg
                                    val nextMins = (accumulatedDeg / 6f).roundToInt().coerceIn(1, 180)
                                    onMinutesChanged(nextMins)
                                }
                            } finally {
                                isDragging = false
                            }
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = (min(w, h) / 2f) * 0.86f
            val ringRadius = radius * 0.90f

            // Outer clock dial circle
            drawCircle(color = Color(0xFF0F172A), radius = radius, center = Offset(cx, cy))
            drawCircle(
                color = Color(0xFF334155),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = (w * 0.025f).coerceAtLeast(2f))
            )

            // Extra full-hour subtle outer halo if >= 60 minutes
            if (totalMinutes > 60f) {
                drawCircle(
                    color = Color(0xFF0EA5E9).copy(alpha = 0.22f),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = (w * 0.06f).coerceAtLeast(4f))
                )
            }

            // Sweeping active progress arc
            val minsWithinTurn = (totalMinutes % 60f).let { rem ->
                if (rem <= 0.001f && totalMinutes > 0f) 60f else rem
            }
            val sweepDeg = ((minsWithinTurn / 60f) * 360f).coerceIn(0f, 360f)
            drawArc(
                color = Color(0xFF38BDF8).copy(alpha = 0.85f),
                startAngle = -90f,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(cx - ringRadius, cy - ringRadius),
                size = Size(ringRadius * 2f, ringRadius * 2f),
                style = Stroke(width = (w * 0.055f).coerceAtLeast(4f), cap = StrokeCap.Round)
            )

            // 60 tick marks around perimeter
            for (tick in 0 until 60) {
                val isMajor = tick % 5 == 0
                val angRad = Math.toRadians((tick * 6.0) - 90.0)
                val innerR = if (isMajor) radius * 0.72f else radius * 0.80f
                val outerR = radius * 0.86f
                drawLine(
                    color = if (isMajor) Color(0xFFE2E8F0) else Color(0xFF64748B),
                    start = Offset(cx + (innerR * cos(angRad)).toFloat(), cy + (innerR * sin(angRad)).toFloat()),
                    end = Offset(cx + (outerR * cos(angRad)).toFloat(), cy + (outerR * sin(angRad)).toFloat()),
                    strokeWidth = if (isMajor) (w * 0.015f).coerceAtLeast(1.8f) else (w * 0.008f).coerceAtLeast(1f),
                    cap = StrokeCap.Round
                )
            }

            // Hour/Quarter labels (60, 15, 30, 45)
            labelPaint.textSize = (w * 0.085f).coerceIn(9f, 22f)
            val labelDist = radius * 0.54f
            listOf(0 to "60", 15 to "15", 30 to "30", 45 to "45").forEach { (m, txt) ->
                val angRad = Math.toRadians((m * 6.0) - 90.0)
                val lx = cx + (labelDist * cos(angRad)).toFloat()
                val ly = cy + (labelDist * sin(angRad)).toFloat() + labelPaint.textSize * 0.35f
                drawContext.canvas.nativeCanvas.drawText(txt, lx, ly, labelPaint)
            }

            // Analog pointer hand + draggable knob at tip
            val handAngleRad = Math.toRadians(sweepDeg.toDouble() - 90.0)
            val hx = cx + (ringRadius * cos(handAngleRad)).toFloat()
            val hy = cy + (ringRadius * sin(handAngleRad)).toFloat()
            drawLine(
                color = Color(0xFF7DD3FC),
                start = Offset(cx, cy),
                end = Offset(hx, hy),
                strokeWidth = (w * 0.022f).coerceAtLeast(2.2f),
                cap = StrokeCap.Round
            )
            drawCircle(color = Color(0xFF38BDF8), radius = (w * 0.032f).coerceAtLeast(3.5f), center = Offset(cx, cy))
            val knobR = (w * 0.068f).coerceAtLeast(6f)
            drawCircle(color = Color(0xFF38BDF8), radius = knobR, center = Offset(hx, hy))
            drawCircle(color = Color.White, radius = knobR * 0.45f, center = Offset(hx, hy))
        }
    }
}

/** F16: Importing Progress Indicator Pill with optional determinate percentage */
@Composable
fun ImportProgressOverlay(
    message: String?,
    progressPercent: Int? = null,
    modifier: Modifier = Modifier
) {
    if (message != null) {
        val slateTheme = LocalSlateTheme.current
        val progRadius = slateTheme.radii.cardDp.coerceAtMost(18f).dp
        val progShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, progRadius)
        Surface(
            shape = progShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = modifier
                .widthIn(min = 210.dp, max = 340.dp)
                .slateStyledSurface(shape = progShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
                .slateBorderEffect(cornerRadiusDp = progRadius, borderColor = slateTheme.accent, glowColor = slateTheme.accent, isHighlighted = true)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = slateTheme.accent)
                    Text(
                        message,
                        color = slateTheme.text,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (progressPercent != null) {
                        Text(
                            "${progressPercent.coerceIn(0, 100)}%",
                            color = slateTheme.accent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (progressPercent != null) {
                    LinearProgressIndicator(
                        progress = { (progressPercent.coerceIn(0, 100) / 100f) },
                        color = slateTheme.accent,
                        trackColor = slateTheme.solidSurface2,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}
