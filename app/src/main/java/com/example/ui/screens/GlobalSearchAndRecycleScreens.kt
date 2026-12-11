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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentEntity
import com.example.data.preferences.SlateIconSlot
import com.example.ui.theme.AppCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.SlateNavigationBarScrim
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.getLockedFolderHierarchyIds
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val lockedFolderIds = remember(allFolders) { getLockedFolderHierarchyIds(allFolders) }

    val filtered = remember(results, filterSource, lockedFolderIds) {
        results.filter { hit ->
            hit.document.folderId !in lockedFolderIds &&
                (filterSource == null || hit.matchSource == filterSource)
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
                    title = { Text("Global Search") },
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
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.runGlobalSearch(it)
                },
                placeholder = { Text(s.searchPlaceholder) },
                leadingIcon = { ThemedIcon(Icons.Default.Search, contentDescription = null, slot = SlateIconSlot.SEARCH, tint = slateTheme.muted) },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(designSpec.smallRadiusDp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(null to "All", "TITLE" to "Name", "OCR" to "PDF/OCR", "COMMENT" to "Comments", "TAG" to "Tags", "NOTE" to "Notes").forEach { (src, lbl) ->
                    FilterChip(
                        selected = filterSource == src,
                        onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            filterSource = src
                        },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(designSpec.smallRadiusDp),
                        label = { Text(lbl, maxLines = 1) }
                    )
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered) { hit ->
                    AppCard(
                        onClick = { onOpenDocumentAtPage(hit.document, hit.pageIndex) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(hit.document.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${hit.matchSource}${if (hit.pageIndex != null) " • Page ${hit.pageIndex + 1}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(hit.matchSnippet, style = MaterialTheme.typography.bodySmall, maxLines = 2)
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
                    AppCard(modifier = Modifier.fillMaxWidth()) {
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
}
