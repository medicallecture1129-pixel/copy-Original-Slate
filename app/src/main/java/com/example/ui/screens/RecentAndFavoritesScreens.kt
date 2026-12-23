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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentEntity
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
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.contrastContentColorFor
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.effectiveLockedFolderIds
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentScreen(
    viewModel: MainViewModel,
    onOpenDocument: (DocumentEntity) -> Unit,
    onNavigateToHomeFolder: ((String?) -> Unit)? = null
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val allRecents by viewModel.recentDocs.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val trackedFiles by viewModel.trackedFiles.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val mergeProgress by viewModel.mergeProgress.collectAsStateWithLifecycle()
    val sessionUnlockedFolderIds by viewModel.sessionUnlockedFolderIds.collectAsStateWithLifecycle()
    val lockedFolderIds = remember(allFolders, sessionUnlockedFolderIds) {
        effectiveLockedFolderIds(allFolders, sessionUnlockedFolderIds)
    }
    val recents = remember(allRecents, lockedFolderIds) {
        allRecents.filter { it.folderId !in lockedFolderIds }.take(20)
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

    val designSpec = com.example.ui.theme.LocalDesignTheme.current
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        contentColor = contentColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(s.recentLast20Title) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = slateTheme.surface,
                        scrolledContainerColor = slateTheme.solidSurface,
                        titleContentColor = slateTheme.text,
                        navigationIconContentColor = slateTheme.text,
                        actionIconContentColor = slateTheme.text
                    )
                )
                HorizontalDivider(
                    thickness = if (designSpec.crispGridLines) 1.dp else 0.75.dp,
                    color = slateTheme.border
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (mergeProgress != null) {
                LinearProgressIndicator(progress = { mergeProgress ?: 0f }, modifier = Modifier.fillMaxWidth())
            }
            if (recents.isEmpty()) {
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recents, key = { it.id }) { doc ->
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
                            isGrid = false,
                            isSelected = false,
                            renderCache = viewModel.renderCache,
                            trackedInfo = tracked,
                            folderPathLabel = compactLoc,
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
                    item(key = "smart_relink_card") {
                        val missingDocs = recents.filter { trackedMap[it.id]?.isMissing == true }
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
    onNavigateToHomeFolder: ((String?) -> Unit)? = null
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val allFavorites by viewModel.favoriteDocs.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val trackedFiles by viewModel.trackedFiles.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val mergeProgress by viewModel.mergeProgress.collectAsStateWithLifecycle()
    val sessionUnlockedFolderIds by viewModel.sessionUnlockedFolderIds.collectAsStateWithLifecycle()
    val lockedFolderIds = remember(allFolders, sessionUnlockedFolderIds) {
        effectiveLockedFolderIds(allFolders, sessionUnlockedFolderIds)
    }
    val favorites = remember(allFavorites, lockedFolderIds) {
        allFavorites.filter { it.folderId !in lockedFolderIds }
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

    val favDesign = com.example.ui.theme.LocalDesignTheme.current
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        contentColor = contentColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(s.navFavorites) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = slateTheme.surface,
                        scrolledContainerColor = slateTheme.solidSurface,
                        titleContentColor = slateTheme.text,
                        navigationIconContentColor = slateTheme.text,
                        actionIconContentColor = slateTheme.text
                    )
                )
                HorizontalDivider(
                    thickness = if (favDesign.crispGridLines) 1.dp else 0.75.dp,
                    color = slateTheme.border
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (mergeProgress != null) {
                LinearProgressIndicator(progress = { mergeProgress ?: 0f }, modifier = Modifier.fillMaxWidth())
            }
            if (favorites.isEmpty()) {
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favorites, key = { it.id }) { doc ->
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
                            isGrid = false,
                            isSelected = false,
                            renderCache = viewModel.renderCache,
                            trackedInfo = tracked,
                            folderPathLabel = compactLoc,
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
