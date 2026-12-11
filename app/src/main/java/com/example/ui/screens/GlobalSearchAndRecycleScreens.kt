package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.TrashPayload
import com.example.data.local.entity.DocumentEntity
import com.example.data.preferences.SlateIconSlot
import com.example.ui.theme.AppCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateNavigationBarScrim
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.getLockedFolderHierarchyIds
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class SearchDateFilter { ALL, TODAY, THIS_WEEK, THIS_MONTH }
private enum class SearchTypeFilter { ALL, PDF, ANNOTATED, OCR }

private fun buildHighlightedMatchText(
    text: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        var startIndex = 0
        while (startIndex < text.length) {
            val idx = text.indexOf(cleanQuery, startIndex = startIndex, ignoreCase = true)
            if (idx < 0) break
            addStyle(
                style = SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = FontWeight.Bold
                ),
                start = idx,
                end = idx + cleanQuery.length
            )
            startIndex = idx + cleanQuery.length
        }
    }
}

private fun formatTrashBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    viewModel: MainViewModel,
    onOpenDocumentAtPage: (DocumentEntity, Int?) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var filterSource by remember { mutableStateOf<String?>(null) }
    var dateFilter by remember { mutableStateOf(SearchDateFilter.ALL) }
    var typeFilter by remember { mutableStateOf(SearchTypeFilter.ALL) }
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val annotatedDocIds by viewModel.annotatedDocIds.collectAsStateWithLifecycle()
    val lockedFolderIds = remember(allFolders) { getLockedFolderHierarchyIds(allFolders) }

    val dateCutoffs = remember {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        Triple(
            todayStart,
            todayStart - 6L * 86_400_000L,
            todayStart - 29L * 86_400_000L
        )
    }

    val filtered = remember(results, filterSource, dateFilter, typeFilter, lockedFolderIds, annotatedDocIds) {
        results.filter { hit ->
            val doc = hit.document
            val passesLock = doc.folderId !in lockedFolderIds
            val passesSource = filterSource == null || hit.matchSource == filterSource
            val passesDate = when (dateFilter) {
                SearchDateFilter.ALL -> true
                SearchDateFilter.TODAY -> doc.updatedAt >= dateCutoffs.first
                SearchDateFilter.THIS_WEEK -> doc.updatedAt >= dateCutoffs.second
                SearchDateFilter.THIS_MONTH -> doc.updatedAt >= dateCutoffs.third
            }
            val passesType = when (typeFilter) {
                SearchTypeFilter.ALL -> true
                SearchTypeFilter.PDF -> doc.sourceFormat.equals("PDF", ignoreCase = true)
                SearchTypeFilter.ANNOTATED -> doc.id in annotatedDocIds || hit.matchSource == "COMMENT"
                SearchTypeFilter.OCR -> hit.matchSource == "OCR" || hit.matchSource == "TEXT"
            }
            passesLock && passesSource && passesDate && passesType
        }
    }

    val designSpec = com.example.ui.theme.LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val view = LocalView.current
    val customSpec = LocalThemeCustomization.current
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.fillMaxSize().slateThemeBackground(),
        containerColor = Color.Transparent,
        contentColor = slateTheme.text,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(s.globalSearchTitle) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = slateTheme.surface,
                        scrolledContainerColor = slateTheme.solidSurface,
                        titleContentColor = slateTheme.text,
                        navigationIconContentColor = slateTheme.text,
                        actionIconContentColor = slateTheme.text
                    ),
                    navigationIcon = {
                        IconButton(onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            onBack()
                        }) {
                            ThemedIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = slateTheme.text)
                        }
                    }
                )
                HorizontalDivider(
                    thickness = if (designSpec.crispGridLines) 1.dp else 0.75.dp,
                    color = slateTheme.border
                )
            }
        },
        bottomBar = { SlateNavigationBarScrim() }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.runGlobalSearch(it)
                },
                placeholder = { Text(s.searchPlaceholder) },
                leadingIcon = { ThemedIcon(Icons.Default.Search, contentDescription = null, slot = SlateIconSlot.SEARCH, tint = slateTheme.muted) },
                shape = RoundedCornerShape(designSpec.smallRadiusDp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            // Source & Type Filter Row
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    SearchTypeFilter.ALL to s.filterTypeAll,
                    SearchTypeFilter.PDF to s.filterTypePdf,
                    SearchTypeFilter.ANNOTATED to s.filterTypeAnnotated,
                    SearchTypeFilter.OCR to s.filterTypeOcr
                ).forEach { (tf, lbl) ->
                    FilterChip(
                        selected = typeFilter == tf,
                        onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            typeFilter = tf
                        },
                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                        label = { Text(lbl, maxLines = 1) }
                    )
                }
                listOf("TITLE" to s.sortName, "COMMENT" to "Comments", "TAG" to "Tags", "NOTE" to "Notes").forEach { (src, lbl) ->
                    FilterChip(
                        selected = filterSource == src,
                        onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            filterSource = if (filterSource == src) null else src
                        },
                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                        label = { Text(lbl, maxLines = 1) }
                    )
                }
            }
            // Date Range Filter Row
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    SearchDateFilter.ALL to s.filterDateAll,
                    SearchDateFilter.TODAY to s.filterDateToday,
                    SearchDateFilter.THIS_WEEK to s.filterDateWeek,
                    SearchDateFilter.THIS_MONTH to s.filterDateMonth
                ).forEach { (df, lbl) ->
                    FilterChip(
                        selected = dateFilter == df,
                        onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            dateFilter = df
                        },
                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                        label = { Text(lbl, maxLines = 1) }
                    )
                }
            }

            if (query.isNotBlank() && filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(s.noSearchResults, color = slateTheme.muted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered) { hit ->
                        val highlightBg = slateTheme.accent.copy(alpha = 0.28f)
                        val highlightFg = slateTheme.text
                        val titleAnnotated = remember(hit.document.name, query, highlightBg, highlightFg) {
                            buildHighlightedMatchText(hit.document.name, query, highlightBg, highlightFg)
                        }
                        val snippetAnnotated = remember(hit.matchSnippet, query, highlightBg, highlightFg) {
                            buildHighlightedMatchText(hit.matchSnippet, query, highlightBg, highlightFg)
                        }
                        AppCard(
                            onClick = { onOpenDocumentAtPage(hit.document, hit.pageIndex) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(titleAnnotated, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${hit.matchSource}${if (hit.pageIndex != null) " • Page ${hit.pageIndex + 1}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(snippetAnnotated, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecycleBinScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val trashEntries by viewModel.trashEntries.collectAsStateWithLifecycle()
    val deleted by viewModel.deletedDocs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val trashJson = remember { Json { ignoreUnknownKeys = true } }
    var previewingTrashId by remember { mutableStateOf<String?>(null) }

    val entryDocIds = remember(trashEntries) { trashEntries.mapNotNull { it.documentId }.toSet() }
    val legacyDocs = remember(deleted, entryDocIds) { deleted.filter { it.id !in entryDocIds } }
    val isEmptyAll = trashEntries.isEmpty() && legacyDocs.isEmpty()

    val recycleDesign = com.example.ui.theme.LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val view = LocalView.current
    val customSpec = LocalThemeCustomization.current
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.fillMaxSize().slateThemeBackground(),
        containerColor = Color.Transparent,
        contentColor = slateTheme.text,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("${s.recycleBin} (${settings.recycleBinDays}d)") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = slateTheme.surface,
                        scrolledContainerColor = slateTheme.solidSurface,
                        titleContentColor = slateTheme.text,
                        navigationIconContentColor = slateTheme.text,
                        actionIconContentColor = slateTheme.text
                    ),
                    navigationIcon = {
                        IconButton(onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            onBack()
                        }) { ThemedIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = slateTheme.text) }
                    },
                    actions = {
                        if (!isEmptyAll) {
                            TextButton(onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                viewModel.emptyRecycleBin()
                            }) { Text(s.emptyRecycleBin) }
                        }
                    }
                )
                HorizontalDivider(
                    thickness = if (recycleDesign.crispGridLines) 1.dp else 0.75.dp,
                    color = slateTheme.border
                )
            }
        },
        bottomBar = { SlateNavigationBarScrim() }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "phone_mgr_notice") {
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = s.phoneManagerTrashTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = s.phoneManagerTrashBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = slateTheme.muted
                        )
                    }
                }
            }

            if (isEmptyAll) {
                item(key = "empty_trash") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Recycle Bin is empty", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(trashEntries, key = { it.trashId }) { entry ->
                    val daysLeft = ((entry.expiresAt - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
                    AppCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (entry.isFolder) {
                                    Modifier.clickable {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        previewingTrashId = entry.trashId
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            ThemedIcon(
                                imageVector = if (entry.isFolder) AppIcons.Folder else AppIcons.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(entry.originalName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Original: ${entry.originalRelativePath}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = slateTheme.muted
                                )
                                Text(
                                    ".AppTrash/${entry.trashId.take(8)} • $daysLeft ${s.trashExpiresInDays} • ${fmt.format(Date(entry.deletedAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (entry.isFolder) {
                                IconButton(onClick = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    previewingTrashId = entry.trashId
                                }) {
                                    ThemedIcon(AppIcons.Visibility, contentDescription = s.previewFolderContents, tint = slateTheme.accent)
                                }
                            }
                            IconButton(onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                viewModel.restoreTrashEntry(entry)
                            }) {
                                ThemedIcon(AppIcons.RestoreFromTrash, contentDescription = s.restore, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                viewModel.permanentlyDeleteTrashEntry(entry)
                            }) {
                                ThemedIcon(AppIcons.DeleteForever, contentDescription = s.deleteForever, slot = SlateIconSlot.RECYCLE_BIN, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                items(legacyDocs, key = { "legacy_${it.id}" }) { doc ->
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Deleted: ${fmt.format(Date(doc.deletedAt ?: doc.updatedAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                viewModel.restoreDocument(doc)
                            }) {
                                ThemedIcon(AppIcons.RestoreFromTrash, contentDescription = s.restore, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                viewModel.hardDeleteDocument(doc)
                            }) {
                                ThemedIcon(AppIcons.DeleteForever, contentDescription = s.deleteForever, slot = SlateIconSlot.RECYCLE_BIN, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    val previewEntry = remember(previewingTrashId, trashEntries) {
        previewingTrashId?.let { id -> trashEntries.firstOrNull { it.trashId == id } }
    }
    previewEntry?.let { entry ->
        val payload = remember(entry.payloadJson) {
            runCatching { trashJson.decodeFromString<TrashPayload>(entry.payloadJson) }.getOrNull() ?: TrashPayload()
        }
        val nestedFolders = remember(payload.folders, entry.folderId) {
            payload.folders.filter { it.id != entry.folderId }
        }
        SlateAlertDialog(
            onDismissRequest = { previewingTrashId = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedIcon(AppIcons.Folder, contentDescription = null, tint = slateTheme.accent, modifier = Modifier.size(20.dp))
                    Text(entry.originalName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${nestedFolders.size} ${s.folders} • ${payload.docs.size} ${s.files}",
                        style = MaterialTheme.typography.labelMedium,
                        color = slateTheme.muted
                    )
                    if (payload.docs.isEmpty() && nestedFolders.isEmpty()) {
                        Text(s.folderEmptyInside, style = MaterialTheme.typography.bodySmall, color = slateTheme.muted)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(nestedFolders, key = { "tf_${it.id}" }) { sub ->
                                AppCard(innerPadding = 8.dp, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ThemedIcon(AppIcons.Folder, contentDescription = null, tint = slateTheme.accent, modifier = Modifier.size(18.dp))
                                        Text(sub.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            items(payload.docs, key = { "td_${it.id}" }) { dr ->
                                AppCard(innerPadding = 8.dp, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ThemedIcon(AppIcons.Description, contentDescription = null, tint = slateTheme.accent, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(dr.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${s.pagesCount(dr.pageCount)} • ${formatTrashBytes(dr.sizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = slateTheme.muted
                                            )
                                        }
                                        TextButton(onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.restoreSingleDocFromTrashFolder(entry, dr.id)
                                        }) {
                                            Text(s.restoreSingleItem)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    viewModel.restoreTrashEntry(entry)
                    previewingTrashId = null
                }) {
                    Text(s.restoreWholeFolder)
                }
            },
            dismissButton = {
                TextButton(onClick = { previewingTrashId = null }) {
                    Text(s.close)
                }
            }
        )
    }
}
