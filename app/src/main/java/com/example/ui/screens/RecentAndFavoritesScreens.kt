package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.FolderEntity
import com.example.data.preferences.SlateIconSlot
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.RealPathResolver
import com.example.ui.components.FileInfoBottomSheet
import com.example.ui.theme.AppCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.FolderColorPalette
import com.example.ui.theme.LocalImmersiveFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateDropdownMenu
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.contrastContentColorFor
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.effectiveLockedFolderIds
import com.example.viewmodel.descendantFolderIds
import java.io.File

private enum class DocSortOption { NAME_ASC, NAME_DESC, DATE_DESC, DATE_ASC, SIZE_DESC }

/** One grid cell in Recent/Favorites: a document or a folder card. */
private sealed interface GridEntry {
    val key: String
    val name: String
    val date: Long
    val sizeBytes: Long

    data class Doc(val doc: DocumentEntity) : GridEntry {
        override val key get() = "d_${doc.id}"
        override val name get() = doc.name
        override val date get() = doc.lastOpenedAt
        override val sizeBytes get() = doc.sizeBytes
    }

    data class Folder(val folder: FolderEntity, override val sizeBytes: Long) : GridEntry {
        override val key get() = "f_${folder.id}"
        override val name get() = folder.name
        override val date get() = folder.updatedAt
    }
}

private fun sortedEntries(entries: List<GridEntry>, option: DocSortOption?): List<GridEntry> =
    when (option) {
        null -> entries
        DocSortOption.NAME_ASC -> entries.sortedBy { it.name.lowercase() }
        DocSortOption.NAME_DESC -> entries.sortedByDescending { it.name.lowercase() }
        DocSortOption.DATE_DESC -> entries.sortedByDescending { it.date }
        DocSortOption.DATE_ASC -> entries.sortedBy { it.date }
        DocSortOption.SIZE_DESC -> entries.sortedByDescending { it.sizeBytes }
    }

/** Subtree doc count + total size per folder, same rule as Home. */
private fun folderStats(
    allFolders: List<FolderEntity>,
    allDocs: List<DocumentEntity>
): Map<String, Pair<Int, Long>> {
    val counts = mutableMapOf<String, Pair<Int, Long>>()
    for (folder in allFolders) {
        val subtree = descendantFolderIds(allFolders, folder.id)
        val docs = allDocs.filter { it.folderId in subtree }
        counts[folder.id] = docs.size to docs.sumOf { it.sizeBytes }
    }
    return counts
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocGridHeader(
    title: String,
    subtitle: String,
    searchLabel: String,
    onOpenSearch: () -> Unit,
    sortOption: DocSortOption?,
    onSortChange: (DocSortOption) -> Unit
) {
    val s = LocalAppStrings.current
    val slateTheme = LocalSlateTheme.current
    var showSortMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1.2f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = slateTheme.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = slateTheme.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            onClick = onOpenSearch,
            shape = RoundedCornerShape(50),
            color = slateTheme.surface,
            contentColor = slateTheme.muted,
            border = androidx.compose.foundation.BorderStroke(1.dp, slateTheme.border),
            modifier = Modifier.weight(1f, fill = false).widthIn(max = 300.dp).height(52.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = searchLabel, tint = slateTheme.text, modifier = Modifier.size(22.dp))
                Text(
                    text = searchLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = slateTheme.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box {
            Surface(
                onClick = { showSortMenu = true },
                shape = RoundedCornerShape(14.dp),
                color = slateTheme.surface,
                contentColor = slateTheme.text,
                border = androidx.compose.foundation.BorderStroke(1.dp, slateTheme.border),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(AppIcons.ViewList, contentDescription = s.sortName, tint = slateTheme.text, modifier = Modifier.size(24.dp))
                }
            }
            SlateDropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                val sortItems = listOf(
                    DocSortOption.NAME_ASC to "${s.sortName} (A-Z)",
                    DocSortOption.NAME_DESC to "${s.sortName} (Z-A)",
                    DocSortOption.DATE_DESC to "${s.sortDate} (${s.descending})",
                    DocSortOption.DATE_ASC to "${s.sortDate} (${s.ascending})",
                    DocSortOption.SIZE_DESC to "${s.sortSize} (${s.descending})"
                )
                sortItems.forEach { (option, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        leadingIcon = {
                            if (sortOption == option) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = slateTheme.accent, modifier = Modifier.size(18.dp))
                            } else {
                                Box(modifier = Modifier.size(18.dp))
                            }
                        },
                        onClick = { showSortMenu = false; onSortChange(option) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DocSectionHeader(title: String, count: Int, isBangla: Boolean) {
    val slateTheme = LocalSlateTheme.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 10.dp, end = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = slateTheme.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (isBangla) "$countটি আইটেম" else "$count items",
            style = MaterialTheme.typography.bodySmall,
            color = slateTheme.muted
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPillFab(label: String, onAdd: () -> Unit) {
    val slateTheme = LocalSlateTheme.current
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onAdd,
        shape = shape,
        color = Color.Transparent,
        contentColor = slateTheme.accentFg,
        shadowElevation = 6.dp,
        modifier = Modifier.padding(end = 8.dp, bottom = 16.dp)
            .clip(shape)
            .background(slateTheme.accentGradient(), shape)
    ) {
        Row(
            modifier = Modifier.height(56.dp).padding(horizontal = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = label, modifier = Modifier.size(24.dp))
            Text(text = label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentScreen(
    viewModel: MainViewModel,
    onOpenDocument: (DocumentEntity) -> Unit,
    onNavigateToHomeFolder: ((String?) -> Unit)? = null,
    onOpenSearch: () -> Unit = {},
    onAdd: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val allRecents by viewModel.recentDocs.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val allActiveDocs by viewModel.allActiveDocs.collectAsStateWithLifecycle()
    val trackedFiles by viewModel.trackedFiles.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val mergeProgress by viewModel.mergeProgress.collectAsStateWithLifecycle()
    val sessionUnlockedFolderIds by viewModel.sessionUnlockedFolderIds.collectAsStateWithLifecycle()
    val lockedFolderIds = remember(allFolders, sessionUnlockedFolderIds) {
        effectiveLockedFolderIds(allFolders, sessionUnlockedFolderIds)
    }
    val recentsBase = remember(allRecents, lockedFolderIds) {
        allRecents.filter { it.folderId !in lockedFolderIds }.take(20)
    }
    var recentSortName by rememberSaveable { mutableStateOf(DocSortOption.DATE_DESC.name) }
    val recentSort = DocSortOption.entries.firstOrNull { it.name == recentSortName }
    val recentFolderStats = remember(allFolders, allActiveDocs) { folderStats(allFolders, allActiveDocs) }
    // Recently updated folders sit in the same grid as recent documents
    // (locked folders excluded, same rule as documents).
    val recentFolders = remember(allFolders, lockedFolderIds) {
        allFolders.filter { it.id !in lockedFolderIds }
            .sortedByDescending { it.updatedAt }
            .take(6)
    }
    val recentEntries = remember(recentsBase, recentFolders, recentFolderStats, recentSort) {
        sortedEntries(
            recentsBase.map { GridEntry.Doc(it) } +
                recentFolders.map { GridEntry.Folder(it, recentFolderStats[it.id]?.second ?: 0L) },
            recentSort
        )
    }
    val missingDocs = remember(recentsBase, trackedFiles) {
        val tracked = trackedFiles.associateBy { it.documentId }
        recentsBase.filter { tracked[it.id]?.isMissing == true }
    }
    val trackedMap = remember(trackedFiles) { trackedFiles.associateBy { it.documentId } }
    val allFoldersMap = remember(allFolders) { allFolders.associateBy { it.id } }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncRootReal = remember(settings.workspaceTreeUri) {
        RealPathResolver.resolveTreeRealPath(context, settings.workspaceTreeUri)
    }
    val syncRootName = remember(syncRootReal, settings.workspaceTreeUri) {
        when {
            !syncRootReal.isNullOrBlank() -> File(syncRootReal).name.takeIf { it.isNotBlank() } ?: "Sync Root"
            !settings.workspaceTreeUri.isNullOrBlank() -> {
                Uri.parse(settings.workspaceTreeUri).lastPathSegment?.substringAfter(':')?.substringAfterLast('/')
                    ?.takeIf { it.isNotBlank() } ?: "Sync Root"
            }
            else -> null
        }
    }
    val slateTheme = LocalSlateTheme.current
    val bgColor = settings.homeBgColorArgb?.let { Color(it) } ?: Color.Transparent
    val contentColor = contrastContentColorFor(settings.homeBgColorArgb, slateTheme.text)
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.refreshTrackedFilesAvailability()
    }
    LaunchedEffect(statusBanner) {
        val shown = statusBanner
        if (shown != null) {
            snackbarHostState.showSnackbar(shown)
            if (viewModel.statusBanner.value == shown) viewModel.clearStatusBanner()
        }
    }

    var renamingDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var movingDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var splitDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var passwordDialogState by remember { mutableStateOf<Pair<DocumentEntity, Boolean>?>(null) }
    var notesTagsDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var reminderDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var fileInfoDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var relocatingDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingDeleteDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingCompressDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingDeleteFolder by remember { mutableStateOf<FolderEntity?>(null) }

    val openSinglePersistableContract = remember {
        object : ActivityResultContracts.OpenDocument() {
            override fun createIntent(context: Context, input: Array<String>): Intent {
                return super.createIntent(context, input).apply {
                    addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                    )
                }
            }
        }
    }
    val relocateLauncher = rememberLauncherForActivityResult(openSinglePersistableContract) { uri ->
        val target = relocatingDoc
        relocatingDoc = null
        if (target != null && uri != null) {
            viewModel.relocateMissingDocument(target, uri)
        }
    }

    val isBangla = settings.language == AppLanguage.BANGLA
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        contentColor = contentColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AddPillFab(label = if (isBangla) "যোগ করুন" else "Add", onAdd = onAdd)
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            DocGridHeader(
                title = s.navRecent,
                subtitle = if (isBangla) "সম্প্রতি খোলা নোটবুক ও ডকুমেন্ট" else "Recently opened notebooks and documents",
                searchLabel = if (isBangla) "খুঁজুন" else "Search",
                onOpenSearch = onOpenSearch,
                sortOption = recentSort,
                onSortChange = { recentSortName = it.name }
            )
            DocSectionHeader(
                title = if (isBangla) "সম্প্রতি খোলা" else "Opened Recently",
                count = recentEntries.size,
                isBangla = isBangla
            )
            if (mergeProgress != null) {
                LinearProgressIndicator(progress = { mergeProgress ?: 0f }, modifier = Modifier.fillMaxWidth())
            }
            if (recentEntries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemedIcon(AppIcons.History, null, slot = SlateIconSlot.RECENT, modifier = Modifier.size(48.dp), tint = contentColor.copy(alpha = 0.65f))
                        Text(s.recentFiles, style = MaterialTheme.typography.titleMedium, color = contentColor)
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = when {
                        maxWidth >= 700.dp -> GridCells.Fixed(3)
                        maxWidth >= 480.dp -> GridCells.Fixed(2)
                        else -> GridCells.Adaptive(156.dp)
                    }
                    LazyVerticalGrid(
                        columns = columns,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 110.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                    items(recentEntries, key = { it.key }) { entry ->
                      when (entry) {
                        is GridEntry.Folder -> {
                            val folder = entry.folder
                            FolderGridCard(
                                folder = folder,
                                docCount = recentFolderStats[folder.id]?.first ?: 0,
                                totalSizeBytes = recentFolderStats[folder.id]?.second ?: 0L,
                                isBangla = isBangla,
                                onToggleFavorite = { viewModel.toggleFavoriteFolder(folder) },
                                onClick = { onNavigateToHomeFolder?.invoke(folder.id) },
                                onCopy = { viewModel.copyFolder(folder, folder.parentId) },
                                onPin = { viewModel.togglePinFolder(folder) },
                                onDelete = { pendingDeleteFolder = folder }
                            )
                        }
                        is GridEntry.Doc -> {
                        val doc = entry.doc
                        val tracked = trackedMap[doc.id]
                        val folderChain = remember(doc.folderId, allFoldersMap) {
                            buildFolderChainNames(doc.folderId, allFoldersMap)
                        }
                        val compactLoc = remember(tracked?.realPath, doc.resolvedPath, doc.originUri, syncRootName, folderChain) {
                            RealPathResolver.formatCompactLocationLabel(
                                resolvedPath = tracked?.realPath ?: doc.resolvedPath,
                                originUri = doc.originUri,
                                syncRootName = syncRootName,
                                folderChainNames = folderChain
                            )
                        }
                        DocumentCardItem(
                            doc = doc,
                            isGrid = true,
                            isSelected = false,
                            renderCache = viewModel.renderCache,
                            trackedInfo = tracked,
                            folderPathLabel = compactLoc,
                            isBangla = isBangla,
                            onClick = { onOpenDocument(doc) },
                            onLongClick = { fileInfoDoc = doc },
                            onFavorite = { viewModel.toggleFavorite(doc) },
                            onRename = { renamingDoc = doc },
                            onDuplicate = { viewModel.duplicateDocument(doc) },
                            onMove = { movingDoc = doc },
                            onShare = {
                                if (doc.isSecureLocked) {
                                    viewModel.showBanner(
                                        if (settings.language == AppLanguage.BANGLA)
                                            "সিকিউর ফাইল share করা যায় না" else "Secure files cannot be shared"
                                    )
                                } else {
                                    PdfDocumentEngine.shareFile(context, File(doc.filePath))
                                }
                            },
                            onSplit = { splitDoc = doc },
                            onCompress = { pendingCompressDoc = doc },
                            onProtect = { passwordDialogState = doc to true },
                            onUnlock = { passwordDialogState = doc to false },
                            onTagsNotes = { notesTagsDoc = doc },
                            onReminder = { reminderDoc = doc },
                            onPrint = { PdfDocumentEngine.printPdfFile(context, File(doc.filePath), doc.name) },
                            onSendToDevice = { viewModel.shareDocumentAsSlate(context, doc) },
                            onDelete = { pendingDeleteDoc = doc },
                            onFileInfo = { fileInfoDoc = doc },
                            onLocateMissing = {
                                relocatingDoc = doc
                                relocateLauncher.launch(arrayOf("application/pdf", "*/*"))
                            }
                        )
                        }
                      }
                    }
                    if (missingDocs.isNotEmpty()) {
                    item(key = "smart_relink_card", span = { GridItemSpan(maxLineSpan) }) {
                        AppCard(
                            innerPadding = 12.dp,
                            containerColor = slateTheme.surface2,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val target = missingDocs.firstOrNull()
                                if (target != null) {
                                    relocatingDoc = target
                                    relocateLauncher.launch(arrayOf("application/pdf", "*/*"))
                                } else {
                                    viewModel.showBanner(
                                        if (settings.language == AppLanguage.BANGLA)
                                            "কোনো হারানো ফাইল নেই" else "No missing files"
                                    )
                                }
                            }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = s.smartRelinkTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = slateTheme.text
                                )
                                Text(
                                    text = s.smartRelinkDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = slateTheme.muted
                                )
                                Text(
                                    text = if (settings.language == AppLanguage.BANGLA)
                                        "${missingDocs.size}টি হারানো ফাইল — tap করে খুঁজুন"
                                    else "${missingDocs.size} missing file(s) — tap to locate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = slateTheme.accent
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

    pendingDeleteFolder?.let { folder ->
        SlateAlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            title = { Text(s.delete) },
            text = {
                Text(
                    if (isBangla) "\"${folder.name}\" ফোল্ডারটি রিসাইকেল বিনে পাঠানো হবে।"
                    else "Folder \"${folder.name}\" will be moved to the recycle bin."
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteFolder(folder)
                    pendingDeleteFolder = null
                }) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteFolder = null }) { Text(s.cancel) } }
        )
    }

    DocListActionDialogs(
        viewModel = viewModel,
        renamingDoc = renamingDoc,
        onDismissRename = { renamingDoc = null },
        movingDoc = movingDoc,
        onDismissMove = { movingDoc = null },
        splitDoc = splitDoc,
        onDismissSplit = { splitDoc = null },
        passwordDialogState = passwordDialogState,
        onDismissPassword = { passwordDialogState = null },
        notesTagsDoc = notesTagsDoc,
        onDismissNotesTags = { notesTagsDoc = null },
        reminderDoc = reminderDoc,
        onDismissReminder = { reminderDoc = null },
        pendingDeleteDoc = pendingDeleteDoc,
        onDismissDelete = { pendingDeleteDoc = null },
        pendingCompressDoc = pendingCompressDoc,
        onDismissCompress = { pendingCompressDoc = null },
        isBangla = settings.language == AppLanguage.BANGLA
    )

    fileInfoDoc?.let { doc ->
        FileInfoBottomSheet(
            doc = doc,
            trackedInfo = trackedMap[doc.id],
            allFolders = allFolders,
            workspaceTreeUri = settings.workspaceTreeUri,
            appLanguage = settings.language,
            onDismiss = { fileInfoDoc = null },
            onOpenInAppFolder = onNavigateToHomeFolder?.let { navFn ->
                { targetFolderId ->
                    fileInfoDoc = null
                    navFn(targetFolderId)
                }
            },
            onShowMessage = { msg -> viewModel.showBanner(msg) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: MainViewModel,
    onOpenDocument: (DocumentEntity) -> Unit,
    onNavigateToHomeFolder: ((String?) -> Unit)? = null,
    onOpenSearch: () -> Unit = {},
    onAdd: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val allFavorites by viewModel.favoriteDocs.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val allActiveDocs by viewModel.allActiveDocs.collectAsStateWithLifecycle()
    val trackedFiles by viewModel.trackedFiles.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val mergeProgress by viewModel.mergeProgress.collectAsStateWithLifecycle()
    val sessionUnlockedFolderIds by viewModel.sessionUnlockedFolderIds.collectAsStateWithLifecycle()
    val lockedFolderIds = remember(allFolders, sessionUnlockedFolderIds) {
        effectiveLockedFolderIds(allFolders, sessionUnlockedFolderIds)
    }
    val favoritesBase = remember(allFavorites, lockedFolderIds) {
        allFavorites.filter { it.folderId !in lockedFolderIds }
    }
    var favoritesSortName by rememberSaveable { mutableStateOf("") }
    val favoritesSort = DocSortOption.entries.firstOrNull { it.name == favoritesSortName }
    val favoriteFolderStats = remember(allFolders, allActiveDocs) { folderStats(allFolders, allActiveDocs) }
    val favoriteFolders = remember(allFolders, lockedFolderIds) {
        allFolders.filter { it.isFavorite && it.id !in lockedFolderIds }
    }
    val favoriteEntries = remember(favoritesBase, favoriteFolders, favoriteFolderStats, favoritesSort) {
        sortedEntries(
            favoritesBase.map { GridEntry.Doc(it) } +
                favoriteFolders.map { GridEntry.Folder(it, favoriteFolderStats[it.id]?.second ?: 0L) },
            favoritesSort
        )
    }
    val trackedMap = remember(trackedFiles) { trackedFiles.associateBy { it.documentId } }
    val allFoldersMap = remember(allFolders) { allFolders.associateBy { it.id } }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncRootReal = remember(settings.workspaceTreeUri) {
        RealPathResolver.resolveTreeRealPath(context, settings.workspaceTreeUri)
    }
    val syncRootName = remember(syncRootReal, settings.workspaceTreeUri) {
        when {
            !syncRootReal.isNullOrBlank() -> File(syncRootReal).name.takeIf { it.isNotBlank() } ?: "Sync Root"
            !settings.workspaceTreeUri.isNullOrBlank() -> {
                Uri.parse(settings.workspaceTreeUri).lastPathSegment?.substringAfter(':')?.substringAfterLast('/')
                    ?.takeIf { it.isNotBlank() } ?: "Sync Root"
            }
            else -> null
        }
    }
    val slateTheme = LocalSlateTheme.current
    val bgColor = settings.homeBgColorArgb?.let { Color(it) } ?: Color.Transparent
    val contentColor = contrastContentColorFor(settings.homeBgColorArgb, slateTheme.text)
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val shown = statusBanner
        if (shown != null) {
            snackbarHostState.showSnackbar(shown)
            if (viewModel.statusBanner.value == shown) viewModel.clearStatusBanner()
        }
    }

    var renamingDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var movingDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var splitDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var passwordDialogState by remember { mutableStateOf<Pair<DocumentEntity, Boolean>?>(null) }
    var notesTagsDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var reminderDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var fileInfoDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var relocatingDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingDeleteDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingCompressDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingDeleteFolder by remember { mutableStateOf<FolderEntity?>(null) }

    val openSinglePersistableContract = remember {
        object : ActivityResultContracts.OpenDocument() {
            override fun createIntent(context: Context, input: Array<String>): Intent {
                return super.createIntent(context, input).apply {
                    addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                    )
                }
            }
        }
    }
    val relocateLauncher = rememberLauncherForActivityResult(openSinglePersistableContract) { uri ->
        val target = relocatingDoc
        relocatingDoc = null
        if (target != null && uri != null) {
            viewModel.relocateMissingDocument(target, uri)
        }
    }

    val isBangla = settings.language == AppLanguage.BANGLA
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        contentColor = contentColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AddPillFab(label = if (isBangla) "যোগ করুন" else "Add", onAdd = onAdd)
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            DocGridHeader(
                title = s.navFavorites,
                subtitle = if (isBangla) "আপনার তারকা দেওয়া নোটবুক ও ডকুমেন্ট" else "Your starred notebooks and documents",
                searchLabel = if (isBangla) "খুঁজুন" else "Search",
                onOpenSearch = onOpenSearch,
                sortOption = favoritesSort,
                onSortChange = { favoritesSortName = it.name }
            )
            DocSectionHeader(
                title = if (isBangla) "তারকা দেওয়া আইটেম" else "Starred Items",
                count = favoriteEntries.size,
                isBangla = isBangla
            )
            if (mergeProgress != null) {
                LinearProgressIndicator(progress = { mergeProgress ?: 0f }, modifier = Modifier.fillMaxWidth())
            }
            if (favoriteEntries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemedIcon(Icons.Default.Star, null, slot = SlateIconSlot.FAVORITES, modifier = Modifier.size(48.dp), tint = contentColor.copy(alpha = 0.65f))
                        Text(s.navFavorites, style = MaterialTheme.typography.titleMedium, color = contentColor)
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = when {
                        maxWidth >= 700.dp -> GridCells.Fixed(3)
                        maxWidth >= 480.dp -> GridCells.Fixed(2)
                        else -> GridCells.Adaptive(156.dp)
                    }
                    LazyVerticalGrid(
                        columns = columns,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 110.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                    items(favoriteEntries, key = { it.key }) { entry ->
                      when (entry) {
                        is GridEntry.Folder -> {
                            val folder = entry.folder
                            FolderGridCard(
                                folder = folder,
                                docCount = favoriteFolderStats[folder.id]?.first ?: 0,
                                totalSizeBytes = favoriteFolderStats[folder.id]?.second ?: 0L,
                                isBangla = isBangla,
                                onToggleFavorite = { viewModel.toggleFavoriteFolder(folder) },
                                onClick = { onNavigateToHomeFolder?.invoke(folder.id) },
                                onCopy = { viewModel.copyFolder(folder, folder.parentId) },
                                onPin = { viewModel.togglePinFolder(folder) },
                                onDelete = { pendingDeleteFolder = folder }
                            )
                        }
                        is GridEntry.Doc -> {
                        val doc = entry.doc
                        val tracked = trackedMap[doc.id]
                        val folderChain = remember(doc.folderId, allFoldersMap) {
                            buildFolderChainNames(doc.folderId, allFoldersMap)
                        }
                        val compactLoc = remember(tracked?.realPath, doc.resolvedPath, doc.originUri, syncRootName, folderChain) {
                            RealPathResolver.formatCompactLocationLabel(
                                resolvedPath = tracked?.realPath ?: doc.resolvedPath,
                                originUri = doc.originUri,
                                syncRootName = syncRootName,
                                folderChainNames = folderChain
                            )
                        }
                        DocumentCardItem(
                            doc = doc,
                            isGrid = true,
                            isSelected = false,
                            renderCache = viewModel.renderCache,
                            trackedInfo = tracked,
                            folderPathLabel = compactLoc,
                            isBangla = isBangla,
                            onClick = { onOpenDocument(doc) },
                            onLongClick = { fileInfoDoc = doc },
                            onFavorite = { viewModel.toggleFavorite(doc) },
                            onRename = { renamingDoc = doc },
                            onDuplicate = { viewModel.duplicateDocument(doc) },
                            onMove = { movingDoc = doc },
                            onShare = {
                                if (doc.isSecureLocked) {
                                    viewModel.showBanner(
                                        if (settings.language == AppLanguage.BANGLA)
                                            "সিকিউর ফাইল share করা যায় না" else "Secure files cannot be shared"
                                    )
                                } else {
                                    PdfDocumentEngine.shareFile(context, File(doc.filePath))
                                }
                            },
                            onSplit = { splitDoc = doc },
                            onCompress = { pendingCompressDoc = doc },
                            onProtect = { passwordDialogState = doc to true },
                            onUnlock = { passwordDialogState = doc to false },
                            onTagsNotes = { notesTagsDoc = doc },
                            onReminder = { reminderDoc = doc },
                            onPrint = { PdfDocumentEngine.printPdfFile(context, File(doc.filePath), doc.name) },
                            onSendToDevice = { viewModel.shareDocumentAsSlate(context, doc) },
                            onDelete = { pendingDeleteDoc = doc },
                            onFileInfo = { fileInfoDoc = doc },
                            onLocateMissing = {
                                relocatingDoc = doc
                                relocateLauncher.launch(arrayOf("application/pdf", "*/*"))
                            }
                        )
                        }
                      }
                    }
                    }
                }
            }
        }
    }

    pendingDeleteFolder?.let { folder ->
        SlateAlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            title = { Text(s.delete) },
            text = {
                Text(
                    if (isBangla) "\"${folder.name}\" ফোল্ডারটি রিসাইকেল বিনে পাঠানো হবে।"
                    else "Folder \"${folder.name}\" will be moved to the recycle bin."
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteFolder(folder)
                    pendingDeleteFolder = null
                }) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteFolder = null }) { Text(s.cancel) } }
        )
    }

    DocListActionDialogs(
        viewModel = viewModel,
        renamingDoc = renamingDoc,
        onDismissRename = { renamingDoc = null },
        movingDoc = movingDoc,
        onDismissMove = { movingDoc = null },
        splitDoc = splitDoc,
        onDismissSplit = { splitDoc = null },
        passwordDialogState = passwordDialogState,
        onDismissPassword = { passwordDialogState = null },
        notesTagsDoc = notesTagsDoc,
        onDismissNotesTags = { notesTagsDoc = null },
        reminderDoc = reminderDoc,
        onDismissReminder = { reminderDoc = null },
        pendingDeleteDoc = pendingDeleteDoc,
        onDismissDelete = { pendingDeleteDoc = null },
        pendingCompressDoc = pendingCompressDoc,
        onDismissCompress = { pendingCompressDoc = null },
        isBangla = settings.language == AppLanguage.BANGLA
    )

    fileInfoDoc?.let { doc ->
        FileInfoBottomSheet(
            doc = doc,
            trackedInfo = trackedMap[doc.id],
            allFolders = allFolders,
            workspaceTreeUri = settings.workspaceTreeUri,
            appLanguage = settings.language,
            onDismiss = { fileInfoDoc = null },
            onOpenInAppFolder = onNavigateToHomeFolder?.let { navFn ->
                { targetFolderId ->
                    fileInfoDoc = null
                    navFn(targetFolderId)
                }
            },
            onShowMessage = { msg -> viewModel.showBanner(msg) }
        )
    }
}

@Composable
private fun DocListActionDialogs(
    viewModel: MainViewModel,
    renamingDoc: DocumentEntity?,
    onDismissRename: () -> Unit,
    movingDoc: DocumentEntity?,
    onDismissMove: () -> Unit,
    splitDoc: DocumentEntity?,
    onDismissSplit: () -> Unit,
    passwordDialogState: Pair<DocumentEntity, Boolean>?,
    onDismissPassword: () -> Unit,
    notesTagsDoc: DocumentEntity?,
    onDismissNotesTags: () -> Unit,
    reminderDoc: DocumentEntity?,
    onDismissReminder: () -> Unit,
    pendingDeleteDoc: DocumentEntity? = null,
    onDismissDelete: () -> Unit = {},
    pendingCompressDoc: DocumentEntity? = null,
    onDismissCompress: () -> Unit = {},
    isBangla: Boolean = false
) {
    val s = LocalAppStrings.current
    val isImmersive = LocalImmersiveFullscreen.current
    val context = LocalContext.current
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()

    pendingDeleteDoc?.let { doc ->
        SlateAlertDialog(
            onDismissRequest = onDismissDelete,
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = { Text(s.delete) },
            text = {
                Text(
                    if (isBangla) "\"${doc.name}\" রিসাইকেল বিনে পাঠানো হবে।"
                    else "\"${doc.name}\" will be moved to the recycle bin."
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.softDeleteDocument(doc); onDismissDelete() }) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = onDismissDelete) { Text(s.cancel) } }
        )
    }

    pendingCompressDoc?.let { doc ->
        SlateAlertDialog(
            onDismissRequest = onDismissCompress,
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = { Text(s.compressPdf) },
            text = {
                Text(
                    if (isBangla)
                        "Compress করলে পেজ ছবিতে পরিণত হবে — লেখা select/search করা যাবে না, link ও annotation হারাতে পারে। আসল ফাইল বদলে যাবে।"
                    else
                        "Compressing rasterizes pages: text will no longer be selectable/searchable and links/annotations may be lost. The original file is replaced."
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.compressDocument(doc); onDismissCompress() }) { Text(s.compressPdf) }
            },
            dismissButton = { TextButton(onClick = onDismissCompress) { Text(s.cancel) } }
        )
    }

    renamingDoc?.let { doc ->
        var name by remember(doc.id) { mutableStateOf(doc.name.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")) }
        SlateAlertDialog(
            onDismissRequest = onDismissRename,
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(s.rename)
            },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = { viewModel.renameDocument(doc, name); onDismissRename() }, enabled = name.isNotBlank()) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = onDismissRename) { Text(s.cancel) } }
        )
    }

    movingDoc?.let { doc ->
        FolderPickerDialog(
            folders = allFolders,
            title = s.move,
            onSelect = { targetId ->
                viewModel.moveDocument(doc, targetId)
                onDismissMove()
            },
            onDismiss = onDismissMove
        )
    }

    splitDoc?.let { doc ->
        var rangeText by remember(doc.id) { mutableStateOf("1-2") }
        var everyNText by remember(doc.id) { mutableStateOf("") }
        SlateAlertDialog(
            onDismissRequest = onDismissSplit,
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(s.splitPdf)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rangeText,
                        onValueChange = { rangeText = it.filter { c -> c.isDigit() || c == '-' || c == ',' || c == ' ' } },
                        label = { Text(if (isBangla) "পেজ range (যেমন 1-3, 5)" else "Page Range (e.g. 1-3, 5)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = everyNText,
                        onValueChange = { everyNText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(if (isBangla) "অথবা প্রতি N পেজে ভাগ" else "Or Split Every N Pages") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val n = everyNText.toIntOrNull()
                    viewModel.splitDocument(doc, if (n == null) rangeText else null, n)
                    onDismissSplit()
                }) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = onDismissSplit) { Text(s.cancel) } }
        )
    }

    passwordDialogState?.let { (doc, isProtect) ->
        var pwd by remember(doc.id, isProtect) { mutableStateOf("") }
        SlateAlertDialog(
            onDismissRequest = onDismissPassword,
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(if (isProtect) s.protectPdf else s.unlockPdf)
            },
            text = {
                OutlinedTextField(
                    value = pwd, onValueChange = { pwd = it },
                    label = { Text(if (isBangla) "পাসওয়ার্ড" else "Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (isProtect) viewModel.protectDocument(doc, pwd) else viewModel.unlockDocument(doc, pwd)
                    onDismissPassword()
                }, enabled = pwd.isNotBlank()) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = onDismissPassword) { Text(s.cancel) } }
        )
    }

    notesTagsDoc?.let { doc ->
        var notes by remember(doc.id) { mutableStateOf(doc.notes) }
        var tagName by remember(doc.id) { mutableStateOf("") }
        var tagColor by remember(doc.id) { mutableStateOf(FolderColorPalette.first()) }
        SlateAlertDialog(
            onDismissRequest = onDismissNotesTags,
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(s.tagsAndNotes)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isBangla) "ফাইলের নোট" else "File Notes") }, minLines = 2)
                    OutlinedTextField(value = tagName, onValueChange = { tagName = it.take(40) }, label = { Text(if (isBangla) "নতুন ট্যাগ" else "New Tag") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FolderColorPalette.take(6).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(AndroidColor.parseColor(hex)))
                                    .border(if (tagColor == hex) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    .clickable { tagColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateNotesAndTags(doc, notes, tagName.ifBlank { null }, tagColor)
                    onDismissNotesTags()
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = onDismissNotesTags) { Text(s.cancel) } }
        )
    }

    reminderDoc?.let { doc ->
        var mins by remember(doc.id) { mutableStateOf("60") }
        SlateAlertDialog(
            onDismissRequest = onDismissReminder,
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(s.setReminder)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(doc.name, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = mins,
                        onValueChange = { mins = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text(if (isBangla) "কত মিনিট পরে মনে করাবে" else "Remind after (minutes)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    com.example.pdf.BackupAndReminderManager
                        .requestNotificationPermissionIfNeeded(context)
                    viewModel.scheduleReminder(doc, mins.toLongOrNull() ?: 60L)
                    onDismissReminder()
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = onDismissReminder) { Text(s.cancel) } }
        )
    }
}
