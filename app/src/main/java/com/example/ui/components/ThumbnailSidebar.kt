package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.toBanglaDigits
import com.example.model.AnnotationType
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.model.PageTemplate
import com.example.pdf.PdfRenderCache
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateDropdownMenu
import com.example.ui.theme.SlateMotion
import com.example.ui.theme.slateStyledSurface
import java.io.File
import kotlin.math.abs

fun computeReorderedPageOrder(
    pageCount: Int,
    movingIndices: List<Int>,
    dropSlot: Int
): List<Int>? {
    if (pageCount <= 1 || movingIndices.isEmpty()) return null
    val validMoving = movingIndices.filter { it in 0 until pageCount }.distinct().sorted()
    if (validMoving.isEmpty() || validMoving.size >= pageCount) return null
    val clampedSlot = dropSlot.coerceIn(0, pageCount)
    val remaining = (0 until pageCount).filterNot { it in validMoving }.toMutableList()
    val movedBeforeSlot = validMoving.count { it < clampedSlot }
    val insertAt = (clampedSlot - movedBeforeSlot).coerceIn(0, remaining.size)
    remaining.addAll(insertAt, validMoving)
    val original = (0 until pageCount).toList()
    return if (remaining == original) null else remaining
}

@Composable
fun PowerPointThumbnailSidebar(
    pdfFile: File,
    pageCount: Int,
    currentPageIndex: Int,
    annotations: List<PageAnnotation>,
    renderCache: PdfRenderCache,
    pdfPageRevision: Int,
    nightMode: Boolean,
    isBangla: Boolean,
    hasClipboard: Boolean = false,
    pageAspectRatios: List<Float> = emptyList(),
    pageBackgrounds: Map<Int, PageBackgroundSpec> = emptyMap(),
    bookmarkedPages: Set<Int> = emptySet(),
    onSelectPage: (Int) -> Unit,
    onDeletePages: (Set<Int>) -> Unit,
    onDuplicatePages: (Set<Int>) -> Unit,
    onRotatePages: (Set<Int>, Int) -> Unit,
    onReorderPages: (List<Int>, Int?) -> Unit,
    onAddBlankPageAt: (Int, PageTemplate) -> Unit,
    onImportPdfAt: (Int) -> Unit,
    onExportSinglePage: (Int) -> Unit,
    onAddBookmark: (Int) -> Unit,
    onCopyPage: (Int) -> Unit,
    onCutPage: (Int) -> Unit,
    onCopyPages: (List<Int>) -> Unit = { list -> list.firstOrNull()?.let(onCopyPage) },
    onCutPages: (List<Int>) -> Unit = { list -> list.firstOrNull()?.let(onCutPage) },
    onPastePageAfter: (Int) -> Unit,
    onExtractPages: (List<Int>) -> Unit,
    onSendPagesToFile: (List<Int>) -> Unit,
    onSharePages: (List<Int>) -> Unit,
    onExportPagesWithFormat: ((pages: List<Int>, format: String, shareAfter: Boolean) -> Unit)? = null,
    onToggleDockSide: (() -> Unit)? = null,
    onCloseDrawer: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPages by remember { mutableStateOf<Set<Int>>(emptySet()) }

    // Drag-to-reorder state using before/after slot (0..pageCount) + continuous edge auto-scroll
    var draggingFromIndex by remember { mutableStateOf<Int?>(null) }
    var dropSlot by remember { mutableStateOf<Int?>(null) }
    var dragPointerViewportY by remember { mutableFloatStateOf(0f) }
    var dragFingerOffsetInItemY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableMapOf<Int, Int>() }
    val spacingPx = with(density) { 10.dp.toPx() }
    val edgeScrollZonePx = with(density) { 72.dp.toPx() }
    val latestSelectionMode by rememberUpdatedState(selectionMode)
    val latestSelectedPages by rememberUpdatedState(selectedPages)
    val latestPageCount by rememberUpdatedState(pageCount)

    fun updateDropSlotForPointer(pointerY: Float) {
        val count = latestPageCount
        val pageItems = listState.layoutInfo.visibleItemsInfo.filter { it.index in 0 until count }
        val closest = pageItems.minByOrNull { info ->
            val centerY = info.offset + info.size / 2f
            abs(pointerY - centerY)
        }
        if (closest != null) {
            val centerY = closest.offset + closest.size / 2f
            dropSlot = if (pointerY < centerY) {
                closest.index.coerceIn(0, count)
            } else {
                (closest.index + 1).coerceIn(0, count)
            }
        }
    }

    // Confirm delete, blank template & export/share format picker dialogs
    var pendingDeleteSet by remember { mutableStateOf<Set<Int>?>(null) }
    var blankPageTemplateTarget by remember { mutableStateOf<Int?>(null) }
    var formatPickerRequest by remember { mutableStateOf<Pair<List<Int>, Boolean>?>(null) }

    // Prune stale selection/drag state when pages are added/removed.
    LaunchedEffect(pageCount) {
        selectedPages = selectedPages.filter { it in 0 until pageCount }.toSet()
        if (selectedPages.isEmpty()) selectionMode = false
        if (draggingFromIndex != null && draggingFromIndex !in 0 until pageCount) {
            draggingFromIndex = null
            dropSlot = null
        }
    }

    // Scroll sidebar to active page ONLY if off-screen (preserves scroll position when tapping page #16 etc.)
    LaunchedEffect(currentPageIndex) {
        if (currentPageIndex in 0 until pageCount && draggingFromIndex == null) {
            val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
            if (currentPageIndex !in visibleIndices) {
                listState.animateScrollToItem(currentPageIndex)
            }
        }
    }

    // Continuous smooth auto-scroll loop while long-press drag finger hovers near top or bottom edge
    LaunchedEffect(draggingFromIndex) {
        if (draggingFromIndex == null) return@LaunchedEffect
        while (draggingFromIndex != null) {
            val layoutInfo = listState.layoutInfo
            val vpStart = layoutInfo.viewportStartOffset.toFloat()
            val vpEnd = layoutInfo.viewportEndOffset.toFloat()
            val py = dragPointerViewportY
            val speedPx = when {
                py < vpStart + edgeScrollZonePx -> {
                    val ratio = ((vpStart + edgeScrollZonePx - py) / edgeScrollZonePx).coerceIn(0.15f, 1f)
                    -(10f + 26f * ratio)
                }
                py > vpEnd - edgeScrollZonePx -> {
                    val ratio = ((py - (vpEnd - edgeScrollZonePx)) / edgeScrollZonePx).coerceIn(0.15f, 1f)
                    10f + 26f * ratio
                }
                else -> 0f
            }
            if (speedPx != 0f) {
                listState.scrollBy(speedPx)
                updateDropSlotForPointer(dragPointerViewportY)
            }
            delay(16L)
        }
    }

    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val thumbRenderWidth = if (pageCount >= 120) 380 else 520
    val annsByPage = remember(annotations) { annotations.groupBy { it.pageIndex } }
    val thumbCardRadius = (designSpec.cardRadiusDp * 0.55f).coerceIn(4.dp, 12.dp)

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .slateStyledSurface(
                shape = RoundedCornerShape(0.dp),
                baseColor = slateTheme.dockBg,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            ),
        color = Color.Transparent,
        contentColor = slateTheme.text,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Title + Multi-Select + Dock Side + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (selectionMode) s.selectedCount(selectedPages.size) else s.thumbnailSidebar,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            selectionMode = !selectionMode
                            if (!selectionMode) {
                                selectedPages = emptySet()
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            AppIcons.SelectAll,
                            contentDescription = s.selectAll,
                            tint = if (selectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (onToggleDockSide != null) {
                        IconButton(onClick = onToggleDockSide, modifier = Modifier.size(32.dp)) {
                            Icon(AppIcons.SwapHoriz, contentDescription = "Swap Sidebar Dock", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (onCloseDrawer != null) {
                        IconButton(
                            onClick = onCloseDrawer,
                            modifier = Modifier.size(32.dp).testTag("sidebar_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Multi-select Batch Toolbar (All, Clear, Invert + 3x3 clearly labeled action tiles + long-press help #05)
            if (selectionMode) {
                val hasSelection = selectedPages.isNotEmpty()
                val sortedSelected = selectedPages.sorted()
                val pasteAfterIndex = selectedPages.maxOrNull() ?: currentPageIndex
                var tooltipHint by remember { mutableStateOf<String?>(null) }

                Surface(
                    color = slateTheme.solidSurface,
                    border = BorderStroke(1.dp, slateTheme.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(
                                onClick = { selectedPages = (0 until pageCount).toSet() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(if (isBangla) "সব" else "All", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(
                                onClick = { selectedPages = emptySet(); selectionMode = false },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(if (isBangla) "মুছুন" else "Clear", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(
                                onClick = {
                                    selectedPages = (0 until pageCount).filterNot { it in selectedPages }.toSet()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(if (isBangla) "উল্টো" else "Invert", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // Row 1: Delete, Cut, Copy
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            ThumbActionTile(
                                icon = Icons.Default.Delete,
                                label = if (isBangla) "ডিলিট" else "Delete",
                                enabled = hasSelection,
                                isDanger = true,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Delete selected pages from this notebook" }
                            ) {
                                if (hasSelection) pendingDeleteSet = selectedPages
                            }
                            ThumbActionTile(
                                icon = AppIcons.ContentCut,
                                label = if (isBangla) "কাট" else "Cut",
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Cut selected pages to paste in a new spot" }
                            ) {
                                if (hasSelection) {
                                    onCutPages(sortedSelected)
                                    selectedPages = emptySet()
                                    selectionMode = false
                                }
                            }
                            ThumbActionTile(
                                icon = AppIcons.ContentCopy,
                                label = if (isBangla) "কপি" else "Copy",
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Copy selected pages to clipboard" }
                            ) {
                                if (hasSelection) onCopyPages(sortedSelected)
                            }
                        }

                        // Row 2: Paste, Duplicate, Rotate
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            ThumbActionTile(
                                icon = AppIcons.ContentPaste,
                                label = if (isBangla) "পেস্ট" else "Paste",
                                enabled = hasClipboard,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Paste copied/cut pages after selection" }
                            ) {
                                onPastePageAfter(pasteAfterIndex)
                                selectedPages = emptySet()
                                selectionMode = false
                            }
                            ThumbActionTile(
                                icon = AppIcons.NoteAdd,
                                label = if (isBangla) "ডুপ্লিকেট" else "Duplicate",
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Clone selected pages right next to originals" }
                            ) {
                                if (hasSelection) {
                                    onDuplicatePages(selectedPages)
                                    selectedPages = emptySet()
                                    selectionMode = false
                                }
                            }
                            ThumbActionTile(
                                icon = AppIcons.Rotate90,
                                label = if (isBangla) "ঘোরান" else "Rotate",
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Rotate selected pages + annotations 90° clockwise" }
                            ) {
                                if (hasSelection) {
                                    onRotatePages(selectedPages, 90)
                                    selectedPages = emptySet()
                                    selectionMode = false
                                }
                            }
                        }

                        // Row 3: Save in App (New Note), Export to Device (PDF), Share
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            ThumbActionTile(
                                icon = AppIcons.FileOpen,
                                label = "To App",
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Save in App (New Note): Creates a new editable SLATE note" }
                            ) {
                                if (hasSelection) {
                                    onExtractPages(sortedSelected)
                                    selectedPages = emptySet()
                                    selectionMode = false
                                }
                            }
                            ThumbActionTile(
                                icon = AppIcons.DriveFileMove,
                                label = "Save PDF",
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Export to Device (PDF): Saves PDF copy to Downloads" }
                            ) {
                                if (hasSelection) {
                                    onSendPagesToFile(sortedSelected)
                                    selectedPages = emptySet()
                                    selectionMode = false
                                }
                            }
                            ThumbActionTile(
                                icon = Icons.Default.Share,
                                label = if (isBangla) "শেয়ার" else "Share",
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onLongClick = { tooltipHint = "Share selected pages as PDF, PNG, PPTX, or DOCX" }
                            ) {
                                if (hasSelection) {
                                    if (onExportPagesWithFormat != null) {
                                        formatPickerRequest = sortedSelected to true
                                    } else {
                                        onSharePages(sortedSelected)
                                        selectedPages = emptySet()
                                        selectionMode = false
                                    }
                                }
                            }
                        }

                        if (!tooltipHint.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tooltipHint.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Lazy Thumbnail List with Outer Container Gesture Detector + Floating Ghost Drag + Auto-Scroll
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(pageCount, pdfPageRevision) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                                val count = latestPageCount
                                val hitItem = listState.layoutInfo.visibleItemsInfo
                                    .filter { it.index in 0 until count }
                                    .firstOrNull { info ->
                                        startOffset.y >= info.offset.toFloat() &&
                                            startOffset.y <= (info.offset + info.size).toFloat()
                                    }
                                if (hitItem != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggingFromIndex = hitItem.index
                                    dropSlot = hitItem.index
                                    dragPointerViewportY = startOffset.y
                                    dragFingerOffsetInItemY = startOffset.y - hitItem.offset.toFloat()
                                }
                            },
                            onDrag = { change, dragAmount ->
                                if (draggingFromIndex != null) {
                                    change.consume()
                                    dragPointerViewportY += dragAmount.y
                                    updateDropSlotForPointer(dragPointerViewportY)
                                }
                            },
                            onDragEnd = {
                                val from = draggingFromIndex
                                val slot = dropSlot
                                draggingFromIndex = null
                                dropSlot = null
                                if (from != null && slot != null) {
                                    val movingSet = if (latestSelectionMode && from in latestSelectedPages) {
                                        latestSelectedPages.sorted()
                                    } else {
                                        listOf(from)
                                    }
                                    val reordered = computeReorderedPageOrder(latestPageCount, movingSet, slot)
                                    if (reordered != null) {
                                        val movedNewIdx = reordered.indexOf(from).takeIf { it in reordered.indices }
                                        onReorderPages(reordered, movedNewIdx)
                                        selectedPages = emptySet()
                                        selectionMode = false
                                    }
                                }
                            },
                            onDragCancel = {
                                draggingFromIndex = null
                                dropSlot = null
                            }
                        )
                    }
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(pageCount, key = { idx -> idx }, contentType = { "thumb_page" }) { pageIdx ->
                        val isCurrent = pageIdx == currentPageIndex
                        val isChecked = pageIdx in selectedPages
                        var showMenu by remember { mutableStateOf(false) }

                        var cachedThumb by remember(pageIdx, pdfFile.absolutePath, pdfFile.lastModified(), pdfFile.length(), pdfPageRevision, nightMode, thumbRenderWidth) {
                            mutableStateOf(renderCache.peekCachedPage(pdfFile, pageIdx, thumbRenderWidth, nightMode))
                        }
                        LaunchedEffect(pageIdx, pdfPageRevision, nightMode, thumbRenderWidth, pdfFile.absolutePath, pdfFile.lastModified(), pdfFile.length()) {
                            val fastHit = renderCache.peekCachedPage(pdfFile, pageIdx, thumbRenderWidth, nightMode)
                            if (fastHit != null) {
                                cachedThumb = fastHit
                                return@LaunchedEffect
                            }
                            if (listState.isScrollInProgress) {
                                androidx.compose.runtime.snapshotFlow { listState.isScrollInProgress }.first { !it }
                            }
                            delay(16L)
                            val rendered = renderCache.renderPage(pdfFile, pageIdx, thumbRenderWidth, nightMode)
                            if (rendered != null) cachedThumb = rendered
                        }
                        val thumbBmp = cachedThumb

                        val aspectRatio = remember(pageIdx, pageAspectRatios) {
                            pageAspectRatios.getOrNull(pageIdx)?.coerceIn(0.45f, 2.2f) ?: 0.707f
                        }
                        val isDraggingThis = draggingFromIndex == pageIdx
                        val movingSetForAnim = remember(draggingFromIndex, selectionMode, selectedPages) {
                            val from = draggingFromIndex
                            if (from == null) emptyList()
                            else if (selectionMode && from in selectedPages) selectedPages.sorted()
                            else listOf(from)
                        }

                        val draggedSlotPx = remember(draggingFromIndex) {
                            val from = draggingFromIndex ?: pageIdx
                            (itemHeights[from] ?: 160).toFloat() + spacingPx
                        }

                        val targetSiblingShift = remember(draggingFromIndex, dropSlot, pageIdx, pageCount, draggedSlotPx, movingSetForAnim) {
                            val from = draggingFromIndex
                            val slot = dropSlot
                            if (from == null || slot == null || pageIdx in movingSetForAnim) {
                                0f
                            } else if (movingSetForAnim.size == 1) {
                                val targetIdx = if (slot > from) (slot - 1).coerceIn(0, pageCount - 1) else slot.coerceIn(0, pageCount - 1)
                                when {
                                    from < targetIdx && pageIdx in (from + 1)..targetIdx -> -draggedSlotPx
                                    from > targetIdx && pageIdx in targetIdx until from -> draggedSlotPx
                                    else -> 0f
                                }
                            } else {
                                val clampedSlot = slot.coerceIn(0, pageCount)
                                if (clampedSlot <= from && pageIdx in clampedSlot until from && pageIdx !in movingSetForAnim) {
                                    draggedSlotPx * 0.65f
                                } else if (clampedSlot > from + 1 && pageIdx in (from + 1) until clampedSlot && pageIdx !in movingSetForAnim) {
                                    -draggedSlotPx * 0.65f
                                } else 0f
                            }
                        }

                        val animatedSiblingShift by animateFloatAsState(
                            targetValue = targetSiblingShift,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "thumbSiblingShift"
                        )

                        val isValidDropMove = draggingFromIndex?.let { from ->
                            dropSlot?.let { slot ->
                                val moving = if (latestSelectionMode && from in latestSelectedPages) latestSelectedPages.sorted() else listOf(from)
                                computeReorderedPageOrder(pageCount, moving, slot) != null
                            }
                        } == true

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { itemHeights[pageIdx] = it.height }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationY = if (isDraggingThis) 0f else animatedSiblingShift
                                    }
                                    .alpha(
                                        when {
                                            isDraggingThis -> 0.18f
                                            draggingFromIndex != null && pageIdx in movingSetForAnim -> 0.45f
                                            else -> 1f
                                        }
                                    )
                            ) {
                                if (isValidDropMove && dropSlot == pageIdx && !isDraggingThis) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .padding(bottom = 4.dp)
                                            .height(3.dp)
                                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .aspectRatio(aspectRatio)
                                        .clip(RoundedCornerShape(thumbCardRadius))
                                        .border(
                                            width = if (isCurrent) 2.5.dp else designSpec.cardBorderWidthDp,
                                            color = if (isCurrent) slateTheme.accent else slateTheme.dockBorder,
                                            shape = RoundedCornerShape(thumbCardRadius)
                                        )
                                        .background(if (nightMode) Color(0xFF12151C) else Color.White)
                                        .clickable {
                                            if (selectionMode) {
                                                selectedPages = if (isChecked) selectedPages - pageIdx else selectedPages + pageIdx
                                            } else {
                                                onSelectPage(pageIdx)
                                            }
                                        }
                                        .testTag("sidebar_thumb_$pageIdx")
                                ) {
                                    if (thumbBmp != null && !thumbBmp.isRecycled) {
                                        val imageBmp = remember(thumbBmp) { thumbBmp.asImageBitmap() }
                                        Image(
                                            bitmap = imageBmp,
                                            contentDescription = "Thumbnail ${pageIdx + 1}",
                                            contentScale = ContentScale.FillBounds,
                                            filterQuality = FilterQuality.High,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    val bgSpec = pageBackgrounds[pageIdx]
                                    if (bgSpec != null && bgSpec.kind != PageBackgroundKind.NONE) {
                                        val tintColor = when (bgSpec.kind) {
                                            PageBackgroundKind.CHALKBOARD_GREEN -> Color(0xFF1B4332)
                                            PageBackgroundKind.CHALKBOARD_DARK -> Color(0xFF0F172A)
                                            else -> Color(bgSpec.colorArgb)
                                        }
                                        val isChalk = bgSpec.kind == PageBackgroundKind.CHALKBOARD_GREEN ||
                                            bgSpec.kind == PageBackgroundKind.CHALKBOARD_DARK
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            if (isChalk) {
                                                drawRect(tintColor.copy(alpha = 0.85f))
                                            } else {
                                                // Multiply tints white paper while preserving crisp black PDF text
                                                drawRect(tintColor, blendMode = BlendMode.Multiply)
                                            }
                                        }
                                    }

                                    val pageAnns = annsByPage[pageIdx].orEmpty()
                                    if (pageAnns.isNotEmpty()) {
                                        val strokePreviews = remember(pageAnns) {
                                            pageAnns.take(40).filter { it.points.size >= 2 }.map { ann ->
                                                val step = if (ann.points.size > 48) (ann.points.size / 36).coerceAtLeast(2) else 1
                                                val sampled = if (step > 1) ann.points.filterIndexed { i, _ -> i == 0 || i == ann.points.lastIndex || i % step == 0 } else ann.points
                                                Triple(sampled, Color(ann.colorArgb).copy(alpha = ann.opacity), 2.2f)
                                            }
                                        }
                                        val boxPreviews = remember(pageAnns) {
                                            pageAnns.filter { it.points.size < 2 && (it.type == AnnotationType.SHAPE || it.type == AnnotationType.TEXT_BOX) }
                                        }
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            strokePreviews.forEach { (pts, col, sw) ->
                                                val p = Path()
                                                p.moveTo(pts[0].x * size.width, pts[0].y * size.height)
                                                for (k in 1 until pts.size) {
                                                    p.lineTo(pts[k].x * size.width, pts[k].y * size.height)
                                                }
                                                drawPath(p, col, style = Stroke(width = sw, cap = StrokeCap.Round))
                                            }
                                            boxPreviews.forEach { ann ->
                                                val c = Color(ann.colorArgb).copy(alpha = ann.opacity)
                                                drawRect(
                                                    c,
                                                    Offset(ann.left * size.width, ann.top * size.height),
                                                    androidx.compose.ui.geometry.Size(
                                                        ((ann.right - ann.left) * size.width).coerceAtLeast(4f),
                                                        ((ann.bottom - ann.top) * size.height).coerceAtLeast(4f)
                                                    ),
                                                    style = Stroke(width = 1.5f)
                                                )
                                            }
                                        }
                                    }

                                    if (selectionMode) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                selectedPages = if (checked) selectedPages + pageIdx else selectedPages - pageIdx
                                            },
                                            modifier = Modifier.align(Alignment.TopStart).size(28.dp)
                                        )
                                    } else if (pageIdx in bookmarkedPages) {
                                        // Passive bookmark status dot (bookmark action lives inside ⋮ menu)
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFF59E0B))
                                                .border(1.5.dp, Color.White, CircleShape)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                    ) {
                                        Surface(
                                            onClick = { showMenu = true },
                                            shape = RoundedCornerShape(7.dp),
                                            color = slateTheme.solidDockBg.copy(alpha = 0.92f),
                                            border = BorderStroke(0.8.dp, slateTheme.dockBorder),
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.MoreVert,
                                                    contentDescription = "Page Menu",
                                                    modifier = Modifier.size(14.dp),
                                                    tint = slateTheme.text
                                                )
                                            }
                                        }
                                        SlateDropdownMenu(
                                            expanded = showMenu,
                                            onDismissRequest = { showMenu = false },
                                            isFullscreen = isFullscreen
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .width(236.dp)
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    ThumbActionTile(AppIcons.NoteAdd, if (isBangla) "+ আগে" else "+ Before", modifier = Modifier.weight(1f)) {
                                                        showMenu = false; blankPageTemplateTarget = pageIdx
                                                    }
                                                    ThumbActionTile(AppIcons.NoteAdd, if (isBangla) "+ পরে" else "+ After", modifier = Modifier.weight(1f)) {
                                                        showMenu = false; blankPageTemplateTarget = pageIdx + 1
                                                    }
                                                    ThumbActionTile(AppIcons.FileOpen, if (isBangla) "PDF ঢোকান" else "Insert PDF", modifier = Modifier.weight(1f)) {
                                                        showMenu = false; onImportPdfAt(pageIdx + 1)
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    ThumbActionTile(AppIcons.Rotate90, if (isBangla) "৯০° ঘোরান" else "Rotate 90°", modifier = Modifier.weight(1f)) {
                                                        showMenu = false; onRotatePages(setOf(pageIdx), 90)
                                                    }
                                                    ThumbActionTile(AppIcons.ContentCopy, if (isBangla) "ডুপ্লিকেট" else "Duplicate", modifier = Modifier.weight(1f)) {
                                                        showMenu = false; onDuplicatePages(setOf(pageIdx))
                                                    }
                                                    ThumbActionTile(AppIcons.BookmarkRibbon, if (isBangla) "বুকমার্ক" else "Bookmark", modifier = Modifier.weight(1f)) {
                                                        showMenu = false; onAddBookmark(pageIdx)
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    ThumbActionTile(AppIcons.ExportPdf, if (isBangla) "এক্সপোর্ট" else "Export", modifier = Modifier.weight(1f)) {
                                                        showMenu = false
                                                        if (onExportPagesWithFormat != null) {
                                                            formatPickerRequest = listOf(pageIdx) to false
                                                        } else {
                                                            onExportSinglePage(pageIdx)
                                                        }
                                                    }
                                                    ThumbActionTile(AppIcons.ContentCopy, s.copy, modifier = Modifier.weight(1f)) {
                                                        showMenu = false; onCopyPage(pageIdx)
                                                    }
                                                    ThumbActionTile(AppIcons.ContentCut, if (isBangla) "কাট" else "Cut", modifier = Modifier.weight(1f)) {
                                                        showMenu = false; onCutPage(pageIdx)
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    ThumbActionTile(
                                                        icon = AppIcons.ContentPaste,
                                                        label = if (isBangla) "পেস্ট" else "Paste",
                                                        enabled = hasClipboard,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        showMenu = false; onPastePageAfter(pageIdx)
                                                    }
                                                    ThumbActionTile(Icons.Default.Share, s.share, modifier = Modifier.weight(1f)) {
                                                        showMenu = false
                                                        if (onExportPagesWithFormat != null) {
                                                            formatPickerRequest = listOf(pageIdx) to true
                                                        } else {
                                                            onSharePages(listOf(pageIdx))
                                                        }
                                                    }
                                                    ThumbActionTile(
                                                        icon = Icons.Default.Delete,
                                                        label = s.delete,
                                                        isDanger = true,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        showMenu = false; pendingDeleteSet = setOf(pageIdx)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = if (isBangla) toBanglaDigits(pageIdx + 1) else "${pageIdx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp)
                                )

                                if (isValidDropMove && pageIdx == pageCount - 1 && dropSlot == pageCount) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .padding(top = 4.dp)
                                            .height(3.dp)
                                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                        }
                    }

                    item {
                        TextButton(
                            onClick = { blankPageTemplateTarget = pageCount },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.addPageEnd, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Floating Drag Ghost Thumbnail Overlay (never uncomposed during long drags across 25+ pages)
                val activeDragIdx = draggingFromIndex
                if (activeDragIdx != null && activeDragIdx in 0 until pageCount) {
                    val ghostBmp by produceState<Bitmap?>(initialValue = null, activeDragIdx, pdfPageRevision, nightMode) {
                        value = renderCache.renderPage(pdfFile, activeDragIdx, thumbRenderWidth, nightMode)
                    }
                    val ghostAspect = pageAspectRatios.getOrNull(activeDragIdx)?.coerceIn(0.45f, 2.2f) ?: 0.707f
                    val vpH = listState.layoutInfo.viewportSize.height.toFloat().coerceAtLeast(200f)
                    val cardH = (itemHeights[activeDragIdx] ?: 160).toFloat()
                    val ghostTopPx = (dragPointerViewportY - dragFingerOffsetInItemY)
                        .coerceIn(0f, (vpH - cardH * 0.5f).coerceAtLeast(0f))
                        .toInt()
                    val movingCount = if (selectionMode && activeDragIdx in selectedPages) selectedPages.size else 1

                    val ghostScale by animateFloatAsState(
                        targetValue = 1.05f,
                        animationSpec = tween(durationMillis = SlateMotion.DragLiftDurationMs, easing = SlateMotion.DragLiftEasing),
                        label = "thumbDragLift"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .offset { IntOffset(0, ghostTopPx) }
                            .zIndex(20f)
                            .graphicsLayer {
                                scaleX = ghostScale
                                scaleY = ghostScale
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .aspectRatio(ghostAspect)
                                .shadow(12.dp, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                .background(Color.White)
                        ) {
                            if (ghostBmp != null && !ghostBmp!!.isRecycled) {
                                Image(
                                    bitmap = ghostBmp!!.asImageBitmap(),
                                    contentDescription = "Dragging Page ${activeDragIdx + 1}",
                                    contentScale = ContentScale.FillBounds,
                                    filterQuality = FilterQuality.High,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (movingCount > 1) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.align(Alignment.Center)
                                ) {
                                    Text(
                                        "$movingCount pages",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                text = if (isBangla) toBanglaDigits(activeDragIdx + 1) else "${activeDragIdx + 1}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Confirm Delete Dialog
    pendingDeleteSet?.let { delSet ->
        SlateAlertDialog(
            onDismissRequest = { pendingDeleteSet = null },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text(s.delete)
            },
            text = {
                Text(
                    if (delSet.size >= pageCount) s.cannotDeleteLastPage
                    else s.deletePagesConfirm(delSet.size)
                )
            },
            confirmButton = {
                if (delSet.size < pageCount) {
                    Button(onClick = {
                        onDeletePages(delSet)
                        selectedPages = emptySet()
                        selectionMode = false
                        pendingDeleteSet = null
                    }) { Text(s.confirm) }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSet = null }) { Text(s.cancel) }
            }
        )
    }

    // Export / Share Format Picker Dialog (PDF | PNG | PPTX | DOCX)
    formatPickerRequest?.let { (pages, shareAfter) ->
        SlateAlertDialog(
            onDismissRequest = { formatPickerRequest = null },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text(if (shareAfter) (if (isBangla) "শেয়ার করুন..." else "Share As...") else (if (isBangla) "এক্সপোর্ট করুন..." else "Export As..."))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (pages.size == 1) "Page ${pages.first() + 1}" else "${pages.size} pages selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = slateTheme.muted
                    )
                    listOf(
                        "PDF" to "PDF Document (.pdf)",
                        "PNG" to "Image (.png)",
                        "PPTX" to "PowerPoint (.pptx)",
                        "DOCX" to "Word Document (.docx)"
                    ).forEach { (fmt, label) ->
                        OutlinedButton(
                            onClick = {
                                formatPickerRequest = null
                                onExportPagesWithFormat?.invoke(pages, fmt, shareAfter)
                                if (selectionMode) {
                                    selectedPages = emptySet()
                                    selectionMode = false
                                }
                            },
                            border = BorderStroke(1.5.dp, slateTheme.dockBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { formatPickerRequest = null }) { Text(s.cancel) }
            }
        )
    }

    // Pick Template for Blank Page
    blankPageTemplateTarget?.let { insertAt ->
        SlateAlertDialog(
            onDismissRequest = { blankPageTemplateTarget = null },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text(if (isBangla) "পেজ টেমপ্লেট" else "Page Template")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageTemplate.entries.chunked(3).forEach { rowTemplates ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTemplates.forEach { tpl ->
                                PageTemplateMiniCard(
                                    template = tpl,
                                    selected = false,
                                    onClick = {
                                        onAddBlankPageAt(insertAt, tpl)
                                        blankPageTemplateTarget = null
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowTemplates.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { blankPageTemplateTarget = null }) { Text(s.cancel) } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThumbActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val bg = when {
        isDanger && enabled -> MaterialTheme.colorScheme.errorContainer
        !enabled -> slateTheme.solidDockBg.copy(alpha = 0.55f)
        else -> slateTheme.solidSurface
    }
    val fg = when {
        isDanger && enabled -> MaterialTheme.colorScheme.onErrorContainer
        !enabled -> slateTheme.muted.copy(alpha = 0.55f)
        else -> slateTheme.text
    }
    val strokeColor = when {
        isDanger && enabled -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        !enabled -> slateTheme.dockBorder.copy(alpha = 0.45f)
        else -> slateTheme.dockBorder
    }
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = bg,
        border = BorderStroke(0.8.dp, strokeColor),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(9.dp))
            .combinedClickable(
                enabled = enabled || onLongClick != null,
                onClick = { if (enabled) onClick() },
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
