package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.ui.theme.SlateAlertDialog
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
import com.example.viewmodel.effectiveLockedFolderIds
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
    var query by rememberSaveable { mutableStateOf("") }
    var filterSource by rememberSaveable { mutableStateOf<String?>(null) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isBangla = settings.language == AppLanguage.BANGLA
    // Debounce: one search per pause, not per keystroke (VM also cancels).
    LaunchedEffect(query) {
        delay(250)
        viewModel.runGlobalSearch(query)
    }
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val searchInFlight by viewModel.searchInFlight.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val sessionUnlockedFolderIds by viewModel.sessionUnlockedFolderIds.collectAsStateWithLifecycle()
    val lockedFolderIds = remember(allFolders, sessionUnlockedFolderIds) {
        effectiveLockedFolderIds(allFolders, sessionUnlockedFolderIds)
    }

    val filtered = remember(results, filterSource, lockedFolderIds) {
        results.filter { hit ->
            hit.document.folderId !in lockedFolderIds &&
                (filterSource == null || hit.matchSource == filterSource)
        }
    }

    val slateTheme = LocalSlateTheme.current
    val view = LocalView.current
    val customSpec = LocalThemeCustomization.current
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.fillMaxSize().slateThemeBackground(),
        containerColor = Color.Transparent,
        contentColor = slateTheme.text,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (isWideScreen) 20.dp else 12.dp, end = 20.dp, top = 18.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isWideScreen) {
                    IconButton(onClick = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        onBack()
                    }) {
                        ThemedIcon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = s.cancel,
                            tint = slateTheme.text,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isBangla) "সার্চ" else "Search",
                        color = slateTheme.text,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isBangla) "ফাইল, লেখা, মন্তব্য, ট্যাগ ও নোট খুঁজুন"
                        else "Find files, text, comments, tags and notes",
                        color = slateTheme.muted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        bottomBar = { SlateNavigationBarScrim() }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (isBangla) "খুঁজুন" else "Search") },
                leadingIcon = { ThemedIcon(Icons.Default.Search, contentDescription = null, slot = SlateIconSlot.SEARCH, tint = slateTheme.muted) },
                shape = RoundedCornerShape(50),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = slateTheme.accent,
                    unfocusedBorderColor = slateTheme.border,
                    focusedContainerColor = slateTheme.surface,
                    unfocusedContainerColor = slateTheme.surface,
                    cursorColor = slateTheme.accent,
                    focusedTextColor = slateTheme.text,
                    unfocusedTextColor = slateTheme.text,
                    focusedPlaceholderColor = slateTheme.muted,
                    unfocusedPlaceholderColor = slateTheme.muted
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    null to if (isBangla) "সব" else "All",
                    "TITLE" to if (isBangla) "নাম" else "Name",
                    "OCR" to "PDF / OCR",
                    "COMMENT" to if (isBangla) "মন্তব্য" else "Comments",
                    "TAG" to if (isBangla) "ট্যাগ" else "Tags",
                    "NOTE" to if (isBangla) "নোট" else "Notes"
                ).forEach { (src, lbl) ->
                    FilterChip(
                        selected = filterSource == src,
                        onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            filterSource = src
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = slateTheme.surface2,
                            labelColor = slateTheme.muted,
                            selectedContainerColor = slateTheme.accentStart,
                            selectedLabelColor = Color.White
                        ),
                        label = { Text(lbl, maxLines = 1) }
                    )
                }
            }
            if (query.isNotBlank() && filtered.isEmpty()) {
                Text(
                    when {
                        searchInFlight -> if (isBangla) "খোঁজা হচ্ছে…" else "Searching…"
                        else -> if (isBangla) "কিছু পাওয়া যায়নি" else "No results"
                    },
                    color = slateTheme.muted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered) { hit ->
                    AppCard(
                        onClick = { onOpenDocumentAtPage(hit.document, hit.pageIndex) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val isPdfDocument = hit.document.name.endsWith(".pdf", ignoreCase = true)
                        val typeLabel = when {
                            isPdfDocument && isBangla -> "ডকুমেন্ট"
                            isPdfDocument -> "Document"
                            isBangla -> "নোটবুক"
                            else -> "Notebook"
                        }
                        val sourceLabel = when (hit.matchSource) {
                            "TITLE", "OCR" -> typeLabel
                            "COMMENT" -> if (isBangla) "মন্তব্য" else "Comments"
                            "TAG" -> if (isBangla) "ট্যাগ" else "Tags"
                            "NOTE" -> if (isBangla) "নোট" else "Notes"
                            else -> hit.matchSource
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(slateTheme.accentGradient()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = hit.document.name.trim().firstOrNull()
                                        ?.uppercaseChar()?.toString() ?: "S",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    hit.document.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = slateTheme.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "$sourceLabel${if (hit.pageIndex != null) " • ${if (isBangla) "পেজ" else "Page"} ${hit.pageIndex + 1}" else ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = slateTheme.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (hit.matchSnippet.isNotBlank()) {
                                    Text(
                                        hit.matchSnippet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = slateTheme.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
    val isBangla = settings.language == AppLanguage.BANGLA
    var confirmEmpty by remember { mutableStateOf(false) }
    var pendingPermanent by remember {
        mutableStateOf<com.example.data.local.entity.TrashEntryEntity?>(null)
    }
    var pendingLegacyPermanent by remember { mutableStateOf<DocumentEntity?>(null) }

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
                        }) { ThemedIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.cancel, tint = slateTheme.text) }
                    },
                    actions = {
                        if (!isEmptyAll) {
                            TextButton(onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                confirmEmpty = true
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
                        Text(if (isBangla) "রিসাইকেল বিন খালি" else "Recycle Bin is empty", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    "${if (isBangla) "আসল জায়গা" else "Original"}: ${entry.originalRelativePath}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = slateTheme.muted
                                )
                                Text(
                                    "$daysLeft ${s.trashExpiresInDays} • ${fmt.format(Date(entry.deletedAt))}",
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
                                pendingPermanent = entry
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
                                    "${if (isBangla) "ডিলিট" else "Deleted"}: ${fmt.format(Date(doc.deletedAt ?: doc.updatedAt))}",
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
                                pendingLegacyPermanent = doc
                            }) {
                                ThemedIcon(AppIcons.DeleteForever, contentDescription = s.deleteForever, slot = SlateIconSlot.RECYCLE_BIN, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        SlateAlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text(s.emptyRecycleBin) },
            text = {
                Text(
                    if (isBangla) "সবকিছু স্থায়ীভাবে ডিলিট হবে। ফিরিয়ে আনা যাবে না।"
                    else "Everything will be permanently deleted. This cannot be undone."
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.emptyRecycleBin(); confirmEmpty = false }) {
                    Text(s.emptyRecycleBin)
                }
            },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text(s.cancel) } }
        )
    }
    pendingPermanent?.let { entry ->
        SlateAlertDialog(
            onDismissRequest = { pendingPermanent = null },
            title = { Text(s.deleteForever) },
            text = {
                Text(
                    if (isBangla) "\"${entry.originalName}\" স্থায়ীভাবে ডিলিট হবে।"
                    else "\"${entry.originalName}\" will be permanently deleted."
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.permanentlyDeleteTrashEntry(entry)
                    pendingPermanent = null
                }) { Text(s.deleteForever) }
            },
            dismissButton = { TextButton(onClick = { pendingPermanent = null }) { Text(s.cancel) } }
        )
    }
    pendingLegacyPermanent?.let { doc ->
        SlateAlertDialog(
            onDismissRequest = { pendingLegacyPermanent = null },
            title = { Text(s.deleteForever) },
            text = {
                Text(
                    if (isBangla) "\"${doc.name}\" স্থায়ীভাবে ডিলিট হবে।"
                    else "\"${doc.name}\" will be permanently deleted."
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.hardDeleteDocument(doc)
                    pendingLegacyPermanent = null
                }) { Text(s.deleteForever) }
            },
            dismissButton = { TextButton(onClick = { pendingLegacyPermanent = null }) { Text(s.cancel) } }
        )
    }
}
