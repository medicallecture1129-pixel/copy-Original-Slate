package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import androidx.compose.foundation.layout.FlowRow
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.TrackedFileEntity
import com.example.data.preferences.SlateFolderStyle
import com.example.data.preferences.SlateIconSlot
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.SettingsRepository
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.pdf.MergeInputSource
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.PdfRenderCache
import com.example.pdf.RealPathResolver
import com.example.ui.components.CreateBlankPdfDialog
import com.example.ui.components.CreateOrEditFolderDialog
import com.example.ui.components.FileInfoBottomSheet
import com.example.ui.components.ImageCropQueueDialog
import com.example.ui.components.RecordingsLibraryDialog
import com.example.ui.components.RecoveryKeyRevealDialog
import com.example.ui.components.RemoteCamSenderDialog
import com.example.ui.components.SetFolderLockPinDialog
import com.example.ui.components.SmartImportOptionsDialog
import com.example.ui.components.folderIconVector
import com.example.ui.theme.AppCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.FolderColorPalette
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalImmersiveFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.MedAtlasAmberEnd
import com.example.ui.theme.MedAtlasAmberStart
import com.example.ui.theme.MedAtlasBlueEnd
import com.example.ui.theme.MedAtlasBlueStart
import com.example.ui.theme.MedAtlasGreenEnd
import com.example.ui.theme.MedAtlasGreenStart
import com.example.ui.theme.MedAtlasRoseEnd
import com.example.ui.theme.MedAtlasRoseStart
import com.example.ui.theme.MedAtlasTealEnd
import com.example.ui.theme.MedAtlasTealStart
import com.example.ui.theme.MedAtlasVioletEnd
import com.example.ui.theme.MedAtlasVioletStart
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateDropdownMenu
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.contrastContentColorFor
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateSpringPress
import com.example.ui.theme.slateStyledSurface
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.SmartFilter
import com.example.viewmodel.SortField
import com.example.viewmodel.SortOrder
import com.example.viewmodel.descendantFolderIds
import com.example.viewmodel.effectiveLockedFolderIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class PendingMergePasswordPrompt(
    val sources: List<MergeInputSource>,
    val missingPasswordIndex: Int,
    val label: String,
    val outputName: String,
    val fitSameSize: Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenDocument: (DocumentEntity) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenThemeStore: () -> Unit = {},
    onRequestUnlockFolder: (FolderEntity, () -> Unit) -> Unit,
    addRequest: Int = 0
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val customSpec = LocalThemeCustomization.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val allDocs by viewModel.allActiveDocs.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val docTagRefs by viewModel.allDocTagRefs.collectAsStateWithLifecycle()
    val currentFolderId by viewModel.currentFolderId.collectAsStateWithLifecycle()
    val smartFilter by viewModel.smartFilter.collectAsStateWithLifecycle()
    val selectedTagFilterId by viewModel.selectedTagFilterId.collectAsStateWithLifecycle()
    val isGridView by viewModel.isGridView.collectAsStateWithLifecycle()
    val sortField by viewModel.sortField.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val mergeProgress by viewModel.mergeProgress.collectAsStateWithLifecycle()
    val isSyncingWorkspace by viewModel.isSyncingWorkspace.collectAsStateWithLifecycle()
    val trackedFiles by viewModel.trackedFiles.collectAsStateWithLifecycle()
    val trackedMap = remember(trackedFiles) { trackedFiles.associateBy { it.documentId } }
    val allFoldersMap = remember(allFolders) { allFolders.associateBy { it.id } }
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
    val isImmersive = LocalImmersiveFullscreen.current

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val shown = statusBanner
        if (shown != null) {
            snackbarHostState.showSnackbar(shown)
            // Do not clear a newer banner that arrived while this was shown.
            if (viewModel.statusBanner.value == shown) viewModel.clearStatusBanner()
        }
    }

    // Launchers for SAF File Open (ACTION_OPEN_DOCUMENT with Read+Write persistable grant), SAF Workspace folder, & Photo Picker
    val openPersistableDocumentContract = remember {
        object : ActivityResultContracts.OpenMultipleDocuments() {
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
    val openPersistableTreeContract = remember {
        object : ActivityResultContracts.OpenDocumentTree() {
            override fun createIntent(context: Context, input: Uri?): Intent {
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
    var pendingImportUris by remember { mutableStateOf<List<Uri>?>(null) }
    var pendingImportMappings by remember { mutableStateOf<List<com.example.viewmodel.ImportFileMappingItem>>(emptyList()) }
    LaunchedEffect(pendingImportUris) {
        val uris = pendingImportUris
        pendingImportMappings = if (uris != null && uris.size >= 2) {
            viewModel.inspectUrisForDestinationMapping(uris)
        } else {
            emptyList()
        }
    }
    var pendingImageQueueUris by remember { mutableStateOf<List<Uri>?>(null) }
    var pendingSetPinFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var revealedRecoveryKey by remember { mutableStateOf<Pair<String, String>?>(null) }
    var fileInfoDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var relocatingDoc by remember { mutableStateOf<DocumentEntity?>(null) }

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

    val pdfImportLauncher = rememberLauncherForActivityResult(openPersistableDocumentContract) { uris ->
        if (uris.isNotEmpty()) {
            pendingImportUris = uris
        }
    }
    val workspaceTreeLauncher = rememberLauncherForActivityResult(openPersistableTreeContract) { uri ->
        uri?.let { viewModel.linkWorkspaceTree(it) }
    }
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) {
            pendingImageQueueUris = uris
        }
    }

    // #02: Clear active smartFilter first, then navigate up through nested folders on Back press
    BackHandler(enabled = smartFilter != SmartFilter.NONE || currentFolderId != null) {
        if (smartFilter != SmartFilter.NONE) {
            viewModel.setSmartFilter(SmartFilter.NONE, null)
        } else {
            viewModel.navigateUpToParentFolder()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasAllFilesAccess by remember {
        mutableStateOf(com.example.pdf.PdfDocumentEngine.hasManageAllFilesPermission())
    }
    var allFilesBannerDismissed by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAllFilesAccess = com.example.pdf.PdfDocumentEngine.hasManageAllFilesPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // State for Add bottom sheet & dialogs
    var showAddSheet by remember { mutableStateOf(false) }
    LaunchedEffect(addRequest) { if (addRequest > 0) showAddSheet = true }
    var showCreateFolder by remember { mutableStateOf(false) }
    var showCreateBlankPdf by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showRecordingStudioMenu by remember { mutableStateOf(false) }
    var showHomeSenderMode by remember { mutableStateOf(false) }
    var showHomeRecordingsLibrary by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var movingFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var renamingDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var movingDocs by remember { mutableStateOf<List<DocumentEntity>?>(null) }
    var splitTargetDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var passwordDialogState by remember { mutableStateOf<Pair<DocumentEntity, Boolean>?>(null) } // true=protect, false=unlock
    var notesTagsDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var reminderDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var mergeDocsList by remember { mutableStateOf<List<DocumentEntity>?>(null) }
    var duplicateGroups by remember { mutableStateOf<List<List<DocumentEntity>>?>(null) }
    var pendingDeleteDocs by remember { mutableStateOf<List<DocumentEntity>?>(null) }
    var pendingDeleteFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var pendingCompressDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var simplePinFolder by remember { mutableStateOf<Pair<FolderEntity, () -> Unit>?>(null) }
    var mergePasswordPrompt by remember { mutableStateOf<PendingMergePasswordPrompt?>(null) }

    // Multi-select state (cleared when folder or smart filter changes)
    var multiSelectIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(currentFolderId, smartFilter) {
        multiSelectIds = emptySet()
    }
    val inMultiSelect = multiSelectIds.isNotEmpty()
    // Back clears multi-select first; without this it navigated up a folder
    // (or exited the app at root) while items were selected.
    BackHandler(enabled = inMultiSelect) {
        multiSelectIds = emptySet()
    }

    // Folders the user has unlocked with PIN/recovery/biometric in this session.
    // Unlocking does not clear FolderEntity.isLocked, so without this set the
    // guard below kicked the user straight back to root after a correct PIN
    // (locked folders could never be opened). Held in the ViewModel (not
    // rememberSaveable): saved state survives process death and would restore
    // the unlock without a PIN; the ViewModel survives editor trips only.
    val sessionUnlockedFolderIds by viewModel.sessionUnlockedFolderIds.collectAsStateWithLifecycle()
    // Nested folders with their own lock stay locked even when a parent is
    // unlocked (see effectiveLockedFolderIds).
    val effectiveLockedFolderIds = remember(allFolders, sessionUnlockedFolderIds) {
        effectiveLockedFolderIds(allFolders, sessionUnlockedFolderIds)
    }
    val requestUnlockFolder: (FolderEntity, () -> Unit) -> Unit = { folder, action ->
        val done = {
            viewModel.markFolderUnlocked(folder.id)
            action()
        }
        if (!folder.isSecureLocked && !folder.lockSalt.isNullOrBlank()) {
            // SIMPLE lock with its own PIN: verify that PIN, not the app PIN.
            simplePinFolder = folder to done
        } else {
            onRequestUnlockFolder(folder, done)
        }
    }
    LaunchedEffect(currentFolderId, effectiveLockedFolderIds) {
        if (currentFolderId != null && currentFolderId in effectiveLockedFolderIds) {
            viewModel.navigateToFolder(null)
        }
    }

    // Breadcrumb trail calculation
    val breadcrumbs = remember(allFolders, currentFolderId) {
        val list = mutableListOf<FolderEntity>()
        val seen = HashSet<String>()
        var cur = currentFolderId
        while (cur != null && seen.add(cur)) {
            val found = allFolders.find { it.id == cur } ?: break
            list.add(0, found)
            cur = found.parentId
        }
        list
    }

    val folderDocCounts = remember(allFolders, allDocs) {
        val counts = mutableMapOf<String, Pair<Int, Long>>()
        for (folder in allFolders) {
            val subtree = descendantFolderIds(allFolders, folder.id)
            val docs = allDocs.filter { it.folderId in subtree }
            counts[folder.id] = docs.size to docs.sumOf { it.sizeBytes }
        }
        counts
    }
    val visibleFolders = remember(allFolders, currentFolderId, smartFilter, sortField, sortOrder, folderDocCounts) {
        if (smartFilter != SmartFilter.NONE) emptyList()
        else {
            val base = allFolders.filter { it.parentId == currentFolderId }
            val cmp: Comparator<FolderEntity> = when (sortField) {
                SortField.NAME -> compareBy { it.name.lowercase() }
                SortField.DATE -> compareBy { it.updatedAt }
                SortField.SIZE -> compareBy { folderDocCounts[it.id]?.second ?: 0L }
            }
            val sorted = if (sortOrder == SortOrder.ASC) base.sortedWith(cmp) else base.sortedWith(cmp.reversed())
            // Pinned folders stay first regardless of sort.
            sorted.sortedByDescending { it.isPinned }
        }
    }

    val visibleDocs = remember(allDocs, currentFolderId, smartFilter, selectedTagFilterId, docTagRefs, sortField, sortOrder, effectiveLockedFolderIds) {
        val base = when (smartFilter) {
            SmartFilter.NONE -> allDocs.filter { it.folderId == currentFolderId }
            SmartFilter.SYNCED -> allDocs.filter {
                it.originType != DocumentOrigin.OPEN_WITH.name && it.folderId !in effectiveLockedFolderIds
            }
            SmartFilter.EXTERNAL -> allDocs.filter {
                it.originType == DocumentOrigin.OPEN_WITH.name && it.folderId !in effectiveLockedFolderIds
            }
            SmartFilter.THIS_WEEK -> {
                val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600_000L
                allDocs.filter { it.lastOpenedAt >= weekAgo && it.folderId !in effectiveLockedFolderIds }
            }
            SmartFilter.FAVORITES -> allDocs.filter { it.isFavorite && it.folderId !in effectiveLockedFolderIds }
            SmartFilter.LARGE_FILES -> allDocs.filter { it.sizeBytes >= 1024 * 1024 && it.folderId !in effectiveLockedFolderIds }
            SmartFilter.BY_TAG -> {
                val ids = docTagRefs.filter { it.tagId == selectedTagFilterId }.map { it.documentId }.toSet()
                allDocs.filter { it.id in ids && it.folderId !in effectiveLockedFolderIds }
            }
        }
        val cmp: Comparator<DocumentEntity> = when (sortField) {
            SortField.NAME -> compareBy { it.name.lowercase() }
            SortField.DATE -> compareBy { it.updatedAt }
            SortField.SIZE -> compareBy { it.sizeBytes }
        }
        if (sortOrder == SortOrder.ASC) base.sortedWith(cmp) else base.sortedWith(cmp.reversed())
    }

    val slateTheme = LocalSlateTheme.current
    val homeBgColor = settings.homeBgColorArgb?.let { Color(it) } ?: Color.Transparent
    val homeContentColor = contrastContentColorFor(settings.homeBgColorArgb, slateTheme.text)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = homeBgColor,
        contentColor = homeContentColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (inMultiSelect) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = slateTheme.solidSurface2,
                        titleContentColor = slateTheme.text,
                        actionIconContentColor = slateTheme.text,
                        navigationIconContentColor = slateTheme.text
                    ),
                    title = { Text(s.selectedCount(multiSelectIds.size)) },
                    navigationIcon = {
                        IconButton(onClick = { multiSelectIds = emptySet() }) {
                            Icon(Icons.Default.Close, contentDescription = s.close)
                        }
                    },
                    actions = {
                        val selectedDocs = allDocs.filter { it.id in multiSelectIds }
                        val allVisibleIds = visibleDocs.map { it.id }.toSet()
                        IconButton(onClick = {
                            multiSelectIds = if (allVisibleIds.isNotEmpty() && multiSelectIds.containsAll(allVisibleIds)) {
                                emptySet()
                            } else {
                                allVisibleIds
                            }
                        }) {
                            Icon(AppIcons.SelectAll, contentDescription = s.selectAll)
                        }
                        if (selectedDocs.size >= 2) {
                            IconButton(onClick = { mergeDocsList = selectedDocs }) {
                                Icon(AppIcons.CallMerge, contentDescription = s.mergePdfs)
                            }
                        }
                        IconButton(onClick = { movingDocs = selectedDocs }) {
                            Icon(AppIcons.DriveFileMove, contentDescription = s.move)
                        }
                        IconButton(onClick = {
                            selectedDocs.forEach { viewModel.duplicateDocument(it) }
                            multiSelectIds = emptySet()
                        }) {
                            Icon(AppIcons.ContentCopy, contentDescription = s.copy)
                        }
                        IconButton(onClick = {
                            val shareable = selectedDocs.filter { !it.isSecureLocked }
                            if (shareable.isEmpty()) {
                                viewModel.showBanner(
                                    if (settings.language == AppLanguage.BANGLA)
                                        "সিকিউর ফাইল share করা যায় না" else "Secure files cannot be shared"
                                )
                            } else {
                                PdfDocumentEngine.shareFiles(context, shareable.map { File(it.filePath) })
                            }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = s.share)
                        }
                        IconButton(onClick = { pendingDeleteDocs = selectedDocs }) {
                            Icon(Icons.Default.Delete, contentDescription = s.delete)
                        }
                    }
                )
            } else {
                val isBanglaHome = settings.language == AppLanguage.BANGLA
                Column(modifier = Modifier.background(slateTheme.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.navHome,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = slateTheme.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (isBanglaHome) "আপনার নোটবুক ও ডকুমেন্ট" else "Your notebooks and documents",
                                style = MaterialTheme.typography.bodyMedium,
                                color = slateTheme.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                onOpenSearch()
                            },
                            shape = RoundedCornerShape(50),
                            color = slateTheme.solidSurface2,
                            border = BorderStroke(1.dp, slateTheme.border),
                            modifier = Modifier.weight(1f, fill = false).widthIn(max = 300.dp).height(52.dp).testTag("home_search_btn")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = if (isBanglaHome) "খুঁজুন" else "Search", tint = Color.White, modifier = Modifier.size(26.dp))
                                Text(if (isBanglaHome) "খুঁজুন" else "Search", color = slateTheme.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Box {
                            Surface(
                                onClick = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    showSortMenu = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = slateTheme.solidSurface2,
                                border = BorderStroke(1.dp, slateTheme.border),
                                modifier = Modifier.size(52.dp).testTag("home_sort_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    ThemedIcon(AppIcons.ViewList, contentDescription = s.sortName, tint = slateTheme.text, modifier = Modifier.size(24.dp))
                                }
                            }
                            SlateDropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                DropdownMenuItem(text = { Text("${s.sortName} (A-Z)") }, onClick = { showSortMenu = false; viewModel.setSort(SortField.NAME, SortOrder.ASC) })
                                DropdownMenuItem(text = { Text("${s.sortName} (Z-A)") }, onClick = { showSortMenu = false; viewModel.setSort(SortField.NAME, SortOrder.DESC) })
                                DropdownMenuItem(text = { Text("${s.sortDate} (${s.descending})") }, onClick = { showSortMenu = false; viewModel.setSort(SortField.DATE, SortOrder.DESC) })
                                DropdownMenuItem(text = { Text("${s.sortDate} (${s.ascending})") }, onClick = { showSortMenu = false; viewModel.setSort(SortField.DATE, SortOrder.ASC) })
                                DropdownMenuItem(text = { Text("${s.sortSize} (${s.descending})") }, onClick = { showSortMenu = false; viewModel.setSort(SortField.SIZE, SortOrder.DESC) })
                                DropdownMenuItem(text = { Text(s.duplicateCheck) }, onClick = {
                                    showSortMenu = false
                                    viewModel.findDuplicates { groups ->
                                        duplicateGroups = groups.map { grp ->
                                            grp.filter { it.folderId !in effectiveLockedFolderIds }
                                        }.filter { it.size > 1 }
                                    }
                                })
                                HorizontalDivider(color = slateTheme.border)
                                DropdownMenuItem(text = { Text(s.filterAll) }, onClick = { showSortMenu = false; viewModel.setSmartFilter(SmartFilter.NONE, null); viewModel.navigateToFolder(null) })
                                DropdownMenuItem(text = { Text(s.filterSynced) }, onClick = { showSortMenu = false; viewModel.setSmartFilter(SmartFilter.SYNCED) })
                                DropdownMenuItem(text = { Text(s.filterExternal) }, onClick = { showSortMenu = false; viewModel.setSmartFilter(SmartFilter.EXTERNAL) })
                                DropdownMenuItem(text = { Text(s.smartThisWeek) }, onClick = { showSortMenu = false; viewModel.setSmartFilter(SmartFilter.THIS_WEEK) })
                                DropdownMenuItem(text = { Text(s.smartFavorites) }, onClick = { showSortMenu = false; viewModel.setSmartFilter(SmartFilter.FAVORITES) })
                                DropdownMenuItem(text = { Text(s.smartLargeFiles) }, onClick = { showSortMenu = false; viewModel.setSmartFilter(SmartFilter.LARGE_FILES) })
                                allTags.forEach { tag ->
                                    DropdownMenuItem(text = { Text("#${tag.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) }, onClick = { showSortMenu = false; viewModel.setSmartFilter(SmartFilter.BY_TAG, tag.id) })
                                }
                                HorizontalDivider(color = slateTheme.border)
                                DropdownMenuItem(
                                    text = { Text(if (isGridView) s.listView else s.gridView) },
                                    leadingIcon = { ThemedIcon(if (isGridView) AppIcons.ViewList else AppIcons.GridView, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        showSortMenu = false
                                        viewModel.toggleGridView()
                                    },
                                    modifier = Modifier.testTag("home_view_toggle")
                                )
                                if (!settings.workspaceTreeUri.isNullOrBlank()) {
                                    DropdownMenuItem(
                                        text = { Text(s.syncWorkspaceBtn) },
                                        leadingIcon = { ThemedIcon(AppIcons.SyncRefresh, contentDescription = null, slot = SlateIconSlot.SYNC, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            showSortMenu = false
                                            viewModel.syncWorkspaceFolderNow(silent = false)
                                        },
                                        modifier = Modifier.testTag("home_sync_btn")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(s.themeStoreTitle) },
                                    leadingIcon = { ThemedIcon(AppIcons.ColorLens, contentDescription = null, accentOverride = slateTheme.accent, slot = SlateIconSlot.THEME_STORE, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        showSortMenu = false
                                        onOpenThemeStore()
                                    },
                                    modifier = Modifier.testTag("home_theme_store_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text(s.recMyRecordingsBtn) },
                                    leadingIcon = { ThemedIcon(AppIcons.Videocam, contentDescription = null, slot = SlateIconSlot.RECORD, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        showSortMenu = false
                                        showHomeRecordingsLibrary = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(s.recSenderModeBtn) },
                                    leadingIcon = { ThemedIcon(AppIcons.Devices, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        showSortMenu = false
                                        showHomeSenderMode = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(s.recycleBin) },
                                    leadingIcon = { ThemedIcon(AppIcons.DeleteSweep, contentDescription = null, slot = SlateIconSlot.RECYCLE_BIN, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        showSortMenu = false
                                        onOpenRecycleBin()
                                    },
                                    modifier = Modifier.testTag("home_recycle_btn")
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            val safeScale = settings.uiScale.coerceIn(0.85f, 1.25f)
            val fabShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End))
                    .padding(bottom = 16.dp, end = 8.dp)
            ) {
                Surface(
                    onClick = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        showAddSheet = true
                    },
                    interactionSource = fabInteraction,
                    shape = fabShape,
                    color = Color.Transparent,
                    contentColor = slateTheme.accentFg,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .height((56f / safeScale).dp)
                        .slateSpringPress(fabInteraction, pressedScale = 0.92f)
                        .slateStyledSurface(
                            shape = fabShape,
                            baseColor = slateTheme.accent,
                            accentColor = slateTheme.accent,
                            isAccentFilled = true
                        )
                        .slateBorderEffect(
                            cornerRadiusDp = 999.dp,
                            borderColor = slateTheme.dockBorder,
                            glowColor = slateTheme.accent,
                            isHighlighted = true
                        )
                        .testTag("home_add_fab")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = s.addPdfMerge, modifier = Modifier.size((26f / safeScale).dp))
                        Text(
                            if (settings.language == AppLanguage.BANGLA) "যোগ করুন" else "Add",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = slateTheme.accentFg
                        )
                    }
                }
            }
        }
    ) { padding ->
        val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (mergeProgress != null) {
                LinearProgressIndicator(progress = { mergeProgress ?: 0f }, modifier = Modifier.fillMaxWidth())
                Text(
                    text = "${s.importingFileWait} ${((mergeProgress ?: 0f) * 100).toInt().coerceIn(1, 100)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            } else if (isSyncingWorkspace) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasAllFilesAccess && !allFilesBannerDismissed) {
                AppCard(
                    innerPadding = 12.dp,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                AppIcons.FileOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                s.allFilesAccessTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { allFilesBannerDismissed = true }) {
                                Text(s.close)
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(onClick = {
                                val appPermIntent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(appPermIntent) }.onFailure {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                    }
                                }
                            }) {
                                Text(s.grantAllFilesAccess)
                            }
                        }
                    }
                }
            }

            if (settings.workspaceTreeUri.isNullOrBlank() && !settings.workspacePromptDismissed) {
                AppCard(
                    innerPadding = 12.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                AppIcons.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                s.workspaceFolderTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { viewModel.dismissWorkspacePrompt() }) {
                                Text(s.close)
                            }
                            Spacer(Modifier.width(6.dp))
                            OutlinedButton(onClick = { workspaceTreeLauncher.launch(null) }) {
                                Text(s.chooseWorkspaceFolder)
                            }
                        }
                    }
                }
            }

            // Smart Folders Quick Strip: hidden in the default All view (image-exact);
            // filters are activated from the sort menu and this row only appears
            // while a filter is active so it can be cleared/changed.
            if (smartFilter != SmartFilter.NONE) {
            val chipShape = resolveUiShape(customSpec.buttonShape, 999.dp)
            val chipColors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = slateTheme.accent,
                selectedLabelColor = slateTheme.accentFg,
                containerColor = slateTheme.surface,
                labelColor = slateTheme.muted
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allSel = smartFilter == SmartFilter.NONE && currentFolderId == null
                FilterChip(
                    selected = allSel,
                    onClick = { viewModel.navigateToFolder(null) },
                    shape = chipShape,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = allSel,
                        borderColor = slateTheme.border,
                        selectedBorderColor = slateTheme.accent
                    ),
                    label = { Text(s.filterAll) }
                )
                val syncedSel = smartFilter == SmartFilter.SYNCED
                FilterChip(
                    selected = syncedSel,
                    onClick = { viewModel.setSmartFilter(SmartFilter.SYNCED) },
                    shape = chipShape,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = syncedSel,
                        borderColor = slateTheme.border,
                        selectedBorderColor = slateTheme.accent
                    ),
                    label = { Text(s.filterSynced) }
                )
                val extSel = smartFilter == SmartFilter.EXTERNAL
                FilterChip(
                    selected = extSel,
                    onClick = { viewModel.setSmartFilter(SmartFilter.EXTERNAL) },
                    shape = chipShape,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = extSel,
                        borderColor = slateTheme.border,
                        selectedBorderColor = slateTheme.accent
                    ),
                    label = { Text(s.filterExternal) }
                )
                val weekSel = smartFilter == SmartFilter.THIS_WEEK
                FilterChip(
                    selected = weekSel,
                    onClick = { viewModel.setSmartFilter(SmartFilter.THIS_WEEK) },
                    shape = chipShape,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = weekSel,
                        borderColor = slateTheme.border,
                        selectedBorderColor = slateTheme.accent
                    ),
                    label = { Text(s.smartThisWeek) }
                )
                val favSel = smartFilter == SmartFilter.FAVORITES
                FilterChip(
                    selected = favSel,
                    onClick = { viewModel.setSmartFilter(SmartFilter.FAVORITES) },
                    shape = chipShape,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = favSel,
                        borderColor = slateTheme.border,
                        selectedBorderColor = slateTheme.accent
                    ),
                    label = { Text(s.smartFavorites) }
                )
                val largeSel = smartFilter == SmartFilter.LARGE_FILES
                FilterChip(
                    selected = largeSel,
                    onClick = { viewModel.setSmartFilter(SmartFilter.LARGE_FILES) },
                    shape = chipShape,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = largeSel,
                        borderColor = slateTheme.border,
                        selectedBorderColor = slateTheme.accent
                    ),
                    label = { Text(s.smartLargeFiles) }
                )
                allTags.forEach { tag ->
                    val tagSel = smartFilter == SmartFilter.BY_TAG && selectedTagFilterId == tag.id
                    FilterChip(
                        selected = tagSel,
                        onClick = { viewModel.setSmartFilter(SmartFilter.BY_TAG, tag.id) },
                        shape = chipShape,
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = tagSel,
                            borderColor = slateTheme.border,
                            selectedBorderColor = slateTheme.accent
                        ),
                        label = { Text("#${tag.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
            }

            // Breadcrumb Navigation (Sync Root > Folder > Subfolder)
            if (smartFilter == SmartFilter.NONE && (syncRootName != null || breadcrumbs.isNotEmpty())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clickable { viewModel.navigateToFolder(null) }
                    ) {
                        Icon(
                            AppIcons.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = syncRootName ?: s.navHome,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    breadcrumbs.forEach { folder ->
                        Icon(AppIcons.ChevronRight, null, tint = homeContentColor.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (folder.id == currentFolderId) homeContentColor else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { viewModel.navigateToFolder(folder.id) }
                        )
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = isSyncingWorkspace,
                onRefresh = { viewModel.syncWorkspaceFolderNow(silent = false) },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
            if (visibleFolders.isEmpty() && visibleDocs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(AppIcons.Description, null, modifier = Modifier.size(64.dp), tint = homeContentColor.copy(alpha = 0.55f))
                        Text(s.emptyFolderTitle, style = MaterialTheme.typography.titleMedium, color = homeContentColor)
                    }
                }
            } else if (isGridView) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = when {
                        maxWidth >= 700.dp -> GridCells.Fixed(3)
                        maxWidth >= 480.dp -> GridCells.Fixed(2)
                        else -> GridCells.Adaptive(minSize = 156.dp)
                    },
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 92.dp + navBottomInset),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (currentFolderId == null && smartFilter == SmartFilter.NONE) {
                        item(key = "hdr_all_files_grid", span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (settings.language == AppLanguage.BANGLA) "সব ফাইল" else "All Files",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = homeContentColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${visibleFolders.size + visibleDocs.size} " + if (settings.language == AppLanguage.BANGLA) "আইটেম" else "items",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = slateTheme.muted
                                )
                            }
                        }
                    }
                    if (visibleFolders.isNotEmpty()) {
                        items(visibleFolders, key = { "f_${it.id}" }) { folder ->
                            FolderGridCard(
                                folder = folder,
                                docCount = folderDocCounts[folder.id]?.first ?: 0,
                                totalSizeBytes = folderDocCounts[folder.id]?.second ?: 0L,
                                isBangla = settings.language == AppLanguage.BANGLA,
                                onClick = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { viewModel.navigateToFolder(folder.id) }
                                    } else {
                                        viewModel.navigateToFolder(folder.id)
                                    }
                                },
                                onRename = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { editingFolder = folder }
                                    } else {
                                        editingFolder = folder
                                    }
                                },
                                onMove = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { movingFolder = folder }
                                    } else {
                                        movingFolder = folder
                                    }
                                },
                                onCopy = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { viewModel.copyFolder(folder, currentFolderId) }
                                    } else {
                                        viewModel.copyFolder(folder, currentFolderId)
                                    }
                                },
                                onToggleFavorite = { viewModel.toggleFavoriteFolder(folder) },
                                onPin = { viewModel.togglePinFolder(folder) },
                                onLock = {
                                    when {
                                        folder.isLocked && folder.id !in sessionUnlockedFolderIds ->
                                            requestUnlockFolder(folder) {
                                                viewModel.markFolderRelocked(folder.id)
                                                viewModel.toggleLockFolder(folder)
                                            }
                                        folder.isLocked -> {
                                            // Already authenticated this session: remove lock directly.
                                            viewModel.markFolderRelocked(folder.id)
                                            viewModel.toggleLockFolder(folder)
                                        }
                                        else -> pendingSetPinFolder = folder
                                    }
                                },
                                onDelete = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { pendingDeleteFolder = folder }
                                    } else {
                                        pendingDeleteFolder = folder
                                    }
                                }
                            )
                        }
                    }
                    if (visibleDocs.isNotEmpty()) {
                        items(visibleDocs, key = { "d_${it.id}" }) { doc ->
                            val isSel = doc.id in multiSelectIds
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
                                isBangla = settings.language == AppLanguage.BANGLA,
                                isGrid = true,
                                isSelected = isSel,
                                renderCache = viewModel.renderCache,
                                trackedInfo = tracked,
                                folderPathLabel = compactLoc,
                                onClick = {
                                    if (inMultiSelect) {
                                        multiSelectIds = if (isSel) multiSelectIds - doc.id else multiSelectIds + doc.id
                                    } else {
                                        onOpenDocument(doc)
                                    }
                                },
                                onLongClick = {
                                    multiSelectIds = if (isSel) multiSelectIds - doc.id else multiSelectIds + doc.id
                                },
                                onFavorite = { viewModel.toggleFavorite(doc) },
                                onRename = { renamingDoc = doc },
                                onDuplicate = { viewModel.duplicateDocument(doc) },
                                onMove = { movingDocs = listOf(doc) },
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
                                onSplit = { splitTargetDoc = doc },
                                onCompress = { pendingCompressDoc = doc },
                                onProtect = { passwordDialogState = doc to true },
                                onUnlock = { passwordDialogState = doc to false },
                                onTagsNotes = { notesTagsDoc = doc },
                                onReminder = { reminderDoc = doc },
                                onPrint = {
                                    if (doc.isSecureLocked) {
                                        viewModel.showBanner(
                                            if (settings.language == AppLanguage.BANGLA)
                                                "সিকিউর ফাইল print করা যায় না" else "Secure files cannot be printed"
                                        )
                                    } else {
                                        PdfDocumentEngine.printPdfFile(context, File(doc.filePath), doc.name)
                                    }
                                },
                                onSendToDevice = { viewModel.shareDocumentAsSlate(context, doc) },
                                onDelete = { pendingDeleteDocs = listOf(doc) },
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
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 92.dp + navBottomInset),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (visibleFolders.isNotEmpty()) {
                        item(key = "hdr_folders_list") {
                            HomeSectionHeader(title = "${s.folders} (${visibleFolders.size})")
                        }
                        items(visibleFolders, key = { "fl_${it.id}" }) { folder ->
                            FolderGridCard(
                                folder = folder,
                                docCount = folderDocCounts[folder.id]?.first ?: 0,
                                totalSizeBytes = folderDocCounts[folder.id]?.second ?: 0L,
                                isBangla = settings.language == AppLanguage.BANGLA,
                                onClick = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { viewModel.navigateToFolder(folder.id) }
                                    } else {
                                        viewModel.navigateToFolder(folder.id)
                                    }
                                },
                                onRename = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { editingFolder = folder }
                                    } else {
                                        editingFolder = folder
                                    }
                                },
                                onMove = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { movingFolder = folder }
                                    } else {
                                        movingFolder = folder
                                    }
                                },
                                onCopy = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { viewModel.copyFolder(folder, currentFolderId) }
                                    } else {
                                        viewModel.copyFolder(folder, currentFolderId)
                                    }
                                },
                                onToggleFavorite = { viewModel.toggleFavoriteFolder(folder) },
                                onPin = { viewModel.togglePinFolder(folder) },
                                onLock = {
                                    when {
                                        folder.isLocked && folder.id !in sessionUnlockedFolderIds ->
                                            requestUnlockFolder(folder) {
                                                viewModel.markFolderRelocked(folder.id)
                                                viewModel.toggleLockFolder(folder)
                                            }
                                        folder.isLocked -> {
                                            // Already authenticated this session: remove lock directly.
                                            viewModel.markFolderRelocked(folder.id)
                                            viewModel.toggleLockFolder(folder)
                                        }
                                        else -> pendingSetPinFolder = folder
                                    }
                                },
                                onDelete = {
                                    if (folder.isLocked && folder.id !in sessionUnlockedFolderIds) {
                                        requestUnlockFolder(folder) { pendingDeleteFolder = folder }
                                    } else {
                                        pendingDeleteFolder = folder
                                    }
                                }
                            )
                        }
                    }
                    if (visibleDocs.isNotEmpty()) {
                        item(key = "hdr_docs_list") {
                            HomeSectionHeader(
                                title = "${if (settings.language == AppLanguage.BANGLA) "ডকুমেন্ট" else "Documents"} (${visibleDocs.size})",
                                modifier = Modifier.padding(top = if (visibleFolders.isNotEmpty()) 6.dp else 0.dp)
                            )
                        }
                        items(visibleDocs, key = { "dl_${it.id}" }) { doc ->
                            val isSel = doc.id in multiSelectIds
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
                                isBangla = settings.language == AppLanguage.BANGLA,
                                isGrid = false,
                                isSelected = isSel,
                                renderCache = viewModel.renderCache,
                                trackedInfo = tracked,
                                folderPathLabel = compactLoc,
                                onClick = {
                                    if (inMultiSelect) {
                                        multiSelectIds = if (isSel) multiSelectIds - doc.id else multiSelectIds + doc.id
                                    } else {
                                        onOpenDocument(doc)
                                    }
                                },
                                onLongClick = {
                                    multiSelectIds = if (isSel) multiSelectIds - doc.id else multiSelectIds + doc.id
                                },
                                onFavorite = { viewModel.toggleFavorite(doc) },
                                onRename = { renamingDoc = doc },
                                onDuplicate = { viewModel.duplicateDocument(doc) },
                                onMove = { movingDocs = listOf(doc) },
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
                                onSplit = { splitTargetDoc = doc },
                                onCompress = { pendingCompressDoc = doc },
                                onProtect = { passwordDialogState = doc to true },
                                onUnlock = { passwordDialogState = doc to false },
                                onTagsNotes = { notesTagsDoc = doc },
                                onReminder = { reminderDoc = doc },
                                onPrint = {
                                    if (doc.isSecureLocked) {
                                        viewModel.showBanner(
                                            if (settings.language == AppLanguage.BANGLA)
                                                "সিকিউর ফাইল print করা যায় না" else "Secure files cannot be printed"
                                        )
                                    } else {
                                        PdfDocumentEngine.printPdfFile(context, File(doc.filePath), doc.name)
                                    }
                                },
                                onSendToDevice = { viewModel.shareDocumentAsSlate(context, doc) },
                                onDelete = { pendingDeleteDocs = listOf(doc) },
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

    // Dialogs
    if (showHomeSenderMode) {
        RemoteCamSenderDialog(
            isFullscreen = false,
            onDismiss = { showHomeSenderMode = false }
        )
    }

    if (showHomeRecordingsLibrary) {
        RecordingsLibraryDialog(
            isFullscreen = false,
            onDismiss = { showHomeRecordingsLibrary = false }
        )
    }

    if (showCreateFolder) {
        CreateOrEditFolderDialog(
            title = s.newFolder,
            onDismiss = { showCreateFolder = false },
            onConfirm = { name, hex, icon, iconColor ->
                viewModel.createFolder(name, hex, icon, iconColor)
                showCreateFolder = false
            }
        )
    }

    editingFolder?.let { folder ->
        CreateOrEditFolderDialog(
            initialName = folder.name,
            initialColor = folder.colorHex,
            initialIcon = folder.iconName,
            initialIconColor = folder.iconColorHex,
            title = if (settings.language == AppLanguage.BANGLA) "ফোল্ডার সম্পাদনা" else "Edit Folder",
            onDismiss = { editingFolder = null },
            onConfirm = { name, hex, icon, iconColor ->
                viewModel.updateFolderDetails(folder, name, hex, icon, iconColor)
                editingFolder = null
            }
        )
    }

    if (showCreateBlankPdf) {
        val defaultSize = runCatching { PageSizeOption.valueOf(settings.defaultPageSize) }.getOrDefault(PageSizeOption.A4)
        val defaultOrient = runCatching { PageOrientation.valueOf(settings.defaultPageOrientation) }.getOrDefault(PageOrientation.PORTRAIT)
        val defaultTpl = runCatching { PageTemplate.valueOf(settings.defaultPagePattern) }.getOrDefault(PageTemplate.RULED)
        val customSizes = remember(settings.customPageSizesJson) {
            SettingsRepository.decodeCustomPageSizes(settings.customPageSizesJson)
        }
        val pageQuickColors = remember(settings.pageColorPaletteCsv, settings.pagePaletteCustomized) {
            SettingsRepository.resolvePageQuickPalette(settings)
        }
        CreateBlankPdfDialog(
            initialSize = defaultSize,
            initialOrientation = defaultOrient,
            initialTemplate = defaultTpl,
            initialPageColorArgb = settings.pageBgColorArgb,
            customPageColors = pageQuickColors,
            onAddCustomPageColor = { picked -> viewModel.addToolCustomColor(PaletteTarget.PAGE_COLOR, picked) },
            onRemoveCustomPageColor = { picked -> viewModel.removeToolCustomColor(PaletteTarget.PAGE_COLOR, picked) },
            onResetPageColors = { viewModel.resetToolQuickPalette(PaletteTarget.PAGE_COLOR) },
            customSizes = customSizes,
            onAddCustomSize = { spec -> viewModel.addCustomPageSize(spec) },
            onDeleteCustomSize = { id -> viewModel.deleteCustomPageSize(id) },
            onCreateWithCustomSize = { title, size, orient, tpl, cover, pageColor, customSpec ->
                showCreateBlankPdf = false
                viewModel.createBlankPdf(title, size, orient, tpl, cover, pageColor, customSpec) { created ->
                    onOpenDocument(created)
                }
            },
            onDismiss = { showCreateBlankPdf = false },
            onCreate = { title, size, orient, tpl, cover, pageColor ->
                showCreateBlankPdf = false
                viewModel.createBlankPdf(title, size, orient, tpl, cover, pageColor) { created ->
                    onOpenDocument(created)
                }
            }
        )
    }

    renamingDoc?.let { doc ->
        var name by remember(doc.id) { mutableStateOf(doc.name.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")) }
        SlateAlertDialog(
            onDismissRequest = { renamingDoc = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(s.rename)
            },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = {
                Button(
                    onClick = { viewModel.renameDocument(doc, name); renamingDoc = null },
                    enabled = name.isNotBlank()
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { renamingDoc = null }) { Text(s.cancel) } }
        )
    }

    movingDocs?.let { docs ->
        FolderPickerDialog(
            folders = allFolders,
            title = s.move,
            onSelect = { targetId ->
                docs.forEach { viewModel.moveDocument(it, targetId) }
                movingDocs = null
                multiSelectIds = emptySet()
            },
            onDismiss = { movingDocs = null }
        )
    }

    movingFolder?.let { folder ->
        val excludedIds = remember(folder.id, allFolders) { descendantFolderIds(allFolders, folder.id) }
        FolderPickerDialog(
            folders = allFolders.filter { it.id !in excludedIds },
            title = s.move,
            onSelect = { targetId ->
                viewModel.moveFolder(folder, targetId)
                movingFolder = null
            },
            onDismiss = { movingFolder = null }
        )
    }

    splitTargetDoc?.let { doc ->
        var rangeText by remember { mutableStateOf("1-2") }
        var everyNText by remember { mutableStateOf("") }
        SlateAlertDialog(
            onDismissRequest = { splitTargetDoc = null },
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
                        label = { Text(if (settings.language == AppLanguage.BANGLA) "পেজ range (যেমন 1-3, 5)" else "Page Range (e.g. 1-3, 5)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = everyNText,
                        onValueChange = { everyNText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(if (settings.language == AppLanguage.BANGLA) "অথবা প্রতি N পেজে ভাগ" else "Or Split Every N Pages") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val n = everyNText.toIntOrNull()
                    viewModel.splitDocument(doc, if (n == null) rangeText else null, n)
                    splitTargetDoc = null
                }) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { splitTargetDoc = null }) { Text(s.cancel) } }
        )
    }

    passwordDialogState?.let { (doc, isProtect) ->
        var pwd by remember { mutableStateOf("") }
        SlateAlertDialog(
            onDismissRequest = { passwordDialogState = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(if (isProtect) s.protectPdf else s.unlockPdf)
            },
            text = {
                OutlinedTextField(
                    value = pwd, onValueChange = { pwd = it },
                    label = { Text(if (settings.language == AppLanguage.BANGLA) "পাসওয়ার্ড" else "Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (isProtect) viewModel.protectDocument(doc, pwd) else viewModel.unlockDocument(doc, pwd)
                    passwordDialogState = null
                }, enabled = pwd.isNotBlank()) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { passwordDialogState = null }) { Text(s.cancel) } }
        )
    }

    notesTagsDoc?.let { doc ->
        var notes by remember { mutableStateOf(doc.notes) }
        var tagName by remember { mutableStateOf("") }
        var tagColor by remember { mutableStateOf(FolderColorPalette.first()) }
        SlateAlertDialog(
            onDismissRequest = { notesTagsDoc = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(s.tagsAndNotes)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (settings.language == AppLanguage.BANGLA) "ফাইলের নোট" else "File Notes") }, minLines = 2)
                    OutlinedTextField(value = tagName, onValueChange = { tagName = it.take(40) }, label = { Text(if (settings.language == AppLanguage.BANGLA) "নতুন ট্যাগ" else "New Tag") }, singleLine = true)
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
                    notesTagsDoc = null
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { notesTagsDoc = null }) { Text(s.cancel) } }
        )
    }

    reminderDoc?.let { doc ->
        var mins by remember { mutableStateOf("60") }
        SlateAlertDialog(
            onDismissRequest = { reminderDoc = null },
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
                        label = { Text(if (settings.language == AppLanguage.BANGLA) "কত মিনিট পরে মনে করাবে" else "Remind after (minutes)") },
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
                    reminderDoc = null
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { reminderDoc = null }) { Text(s.cancel) } }
        )
    }

    mergeDocsList?.let { initialDocs ->
        var ordered by remember { mutableStateOf(initialDocs) }
        var outName by remember { mutableStateOf("Merged_Notes.pdf") }
        var fitSame by remember { mutableStateOf(settings.fitMergedPagesSameSize) }
        SlateAlertDialog(
            onDismissRequest = { mergeDocsList = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(s.mergePdfs)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text(if (settings.language == AppLanguage.BANGLA) "নতুন ফাইলের নাম" else "New File Name") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = fitSame, onCheckedChange = { fitSame = it })
                        Text(if (settings.language == AppLanguage.BANGLA) "সব পেজ একই সাইজে মেলাও" else "Fit all pages to same size", style = MaterialTheme.typography.bodySmall)
                    }
                    ordered.forEachIndexed { idx, d ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("${idx + 1}. ${d.name}", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (idx > 0) {
                                IconButton(
                                    onClick = {
                                        ordered = ordered.toMutableList().apply { val t = removeAt(idx); add(idx - 1, t) }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(AppIcons.ArrowUpward, contentDescription = s.move, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val sources = ordered.map { MergeInputSource(it.name, file = File(it.filePath)) }
                    mergeDocsList = null
                    multiSelectIds = emptySet()
                    viewModel.mergeDocuments(
                        sources = sources,
                        outputName = outName,
                        targetFolderId = currentFolderId,
                        fitSameSize = fitSame,
                        onSuccess = { created -> onOpenDocument(created) },
                        onPasswordNeeded = { idx, lbl ->
                            mergePasswordPrompt = PendingMergePasswordPrompt(sources, idx, lbl, outName, fitSame)
                        }
                    )
                }) { Text(s.mergePdfs) }
            },
            dismissButton = { TextButton(onClick = { mergeDocsList = null }) { Text(s.cancel) } }
        )
    }

    mergePasswordPrompt?.let { prompt ->
        var pwd by remember { mutableStateOf("") }
        SlateAlertDialog(
            onDismissRequest = { mergePasswordPrompt = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text("Password Required: ${prompt.label}")
            },
            text = {
                OutlinedTextField(
                    value = pwd, onValueChange = { pwd = it },
                    label = { Text("PDF Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val updated = prompt.sources.mapIndexed { i, src ->
                        if (i == prompt.missingPasswordIndex) src.copy(password = pwd) else src
                    }
                    mergePasswordPrompt = null
                    viewModel.mergeDocuments(updated, prompt.outputName, currentFolderId, prompt.fitSameSize, onOpenDocument) { ni, nl ->
                        mergePasswordPrompt = PendingMergePasswordPrompt(updated, ni, nl, prompt.outputName, prompt.fitSameSize)
                    }
                }) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { mergePasswordPrompt = null }) { Text(s.cancel) } }
        )
    }

    if (showAddSheet) {
        val sheetSpec = LocalDesignTheme.current
        val sheetShape = RoundedCornerShape(topStart = sheetSpec.popupRadiusDp, topEnd = sheetSpec.popupRadiusDp)
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            shape = sheetShape,
            containerColor = slateTheme.solidPopupBg,
            contentColor = slateTheme.text
        ) {
            EnforceImmersiveStickyIfFullscreen(isImmersive)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .slateStyledSurface(
                        shape = sheetShape,
                        baseColor = slateTheme.popupBg,
                        accentColor = slateTheme.accent,
                        isPopupOrDock = true
                    )
                    .padding(horizontal = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = s.plusFabSyncRuleHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = slateTheme.muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                ListItem(
                    headlineContent = { Text(s.newBlankPdf) },
                    leadingContent = { Icon(AppIcons.NoteAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { showAddSheet = false; showCreateBlankPdf = true }
                )
                ListItem(
                    headlineContent = { Text(s.importPdf) },
                    leadingContent = { Icon(AppIcons.FileOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable {
                        showAddSheet = false
                        pdfImportLauncher.launch(
                            arrayOf(
                                "application/pdf",
                                "image/*",
                                "application/vnd.slate.notebook",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/msword",
                                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                "application/vnd.ms-powerpoint",
                                "application/zip",
                                "application/x-zip-compressed",
                                "application/octet-stream"
                            )
                        )
                    }
                )
                ListItem(
                    headlineContent = { Text(s.scanDocument) },
                    leadingContent = { Icon(AppIcons.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { showAddSheet = false; onOpenScanner() }
                )
                ListItem(
                    headlineContent = { Text(s.pdfFromImages) },
                    leadingContent = { Icon(AppIcons.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable {
                        showAddSheet = false
                        imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                ListItem(
                    headlineContent = { Text(s.newFolder) },
                    leadingContent = { Icon(AppIcons.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { showAddSheet = false; showCreateFolder = true }
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    duplicateGroups?.let { groups ->
        SlateAlertDialog(
            onDismissRequest = { duplicateGroups = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersive)
                Text(s.duplicateCheck)
            },
            text = {
                if (groups.isEmpty()) {
                    Text(if (settings.language == AppLanguage.BANGLA) "কোনো ডুপ্লিকেট পাওয়া যায়নি।" else "No duplicate PDFs found.")
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groups.forEach { grp ->
                            Text(
                                "Duplicate (${grp.first().pageCount}p, ${grp.first().sizeBytes / 1024} KB):",
                                fontWeight = FontWeight.Bold
                            )
                            grp.forEach { d ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        d.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = {
                                        duplicateGroups = null
                                        onOpenDocument(d)
                                    }) { Text(s.openButtonLabel) }
                                    IconButton(
                                        onClick = {
                                            pendingDeleteDocs = listOf(d)
                                            duplicateGroups = groups.map { it.filterNot { x -> x.id == d.id } }
                                                .filter { it.size > 1 }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = s.delete,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { duplicateGroups = null }) { Text(s.ok) } }
        )
    }

    // Destructive-action confirmations
    pendingDeleteDocs?.let { docs ->
        SlateAlertDialog(
            onDismissRequest = { pendingDeleteDocs = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = { Text(s.delete) },
            text = {
                Text(
                    if (docs.size == 1) {
                        if (settings.language == AppLanguage.BANGLA) "\"${docs.first().name}\" রিসাইকেল বিনে পাঠানো হবে।"
                        else "\"${docs.first().name}\" will be moved to the recycle bin."
                    } else {
                        if (settings.language == AppLanguage.BANGLA) "${docs.size}টি ফাইল রিসাইকেল বিনে পাঠানো হবে।"
                        else "${docs.size} files will be moved to the recycle bin."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    docs.forEach { viewModel.softDeleteDocument(it) }
                    pendingDeleteDocs = null
                    multiSelectIds = emptySet()
                }) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteDocs = null }) { Text(s.cancel) } }
        )
    }
    pendingDeleteFolder?.let { folder ->
        SlateAlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = { Text(s.delete) },
            text = {
                Text(
                    if (settings.language == AppLanguage.BANGLA)
                        "\"${folder.name}\" ফোল্ডার ও ভেতরের সব ফাইল রিসাইকেল বিনে পাঠানো হবে।"
                    else
                        "Folder \"${folder.name}\" and everything inside will be moved to the recycle bin."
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
    pendingCompressDoc?.let { doc ->
        SlateAlertDialog(
            onDismissRequest = { pendingCompressDoc = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = { Text(s.compressPdf) },
            text = {
                Text(
                    if (settings.language == AppLanguage.BANGLA)
                        "Compress করলে পেজ ছবিতে পরিণত হবে — লেখা select/search করা যাবে না, link ও annotation হারাতে পারে। আসল ফাইল বদলে যাবে।"
                    else
                        "Compressing rasterizes pages: text will no longer be selectable/searchable and links/annotations may be lost. The original file is replaced."
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.compressDocument(doc)
                    pendingCompressDoc = null
                }) { Text(s.compressPdf) }
            },
            dismissButton = { TextButton(onClick = { pendingCompressDoc = null }) { Text(s.cancel) } }
        )
    }
    simplePinFolder?.let { (folder, action) ->
        var pin by remember(folder.id) { mutableStateOf("") }
        SlateAlertDialog(
            onDismissRequest = { simplePinFolder = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
            title = { Text("${s.lockFolder}: ${folder.name}") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8) },
                    label = { Text("PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.verifySimpleFolderPin(folder, pin) { ok ->
                            if (ok) {
                                simplePinFolder = null
                                action()
                            } else {
                                pin = ""
                            }
                        }
                    },
                    enabled = pin.length >= 4
                ) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { simplePinFolder = null }) { Text(s.cancel) } }
        )
    }

    pendingSetPinFolder?.let { folder ->
        SetFolderLockPinDialog(
            folderName = folder.name,
            onDismiss = { pendingSetPinFolder = null },
            onConfirm = { pin, secureAes ->
                pendingSetPinFolder = null
                // A freshly locked folder must ask for its PIN on next entry,
                // even if it was session-unlocked before the lock was removed.
                viewModel.markFolderRelocked(folder.id)
                viewModel.lockFolderWithMode(folder, pin, secureAes) { recKey ->
                    if (!recKey.isNullOrBlank()) {
                        revealedRecoveryKey = folder.name to recKey
                    }
                }
            }
        )
    }

    revealedRecoveryKey?.let { (fName, recKey) ->
        RecoveryKeyRevealDialog(
            folderName = fName,
            recoveryKey = recKey,
            onConfirmed = { revealedRecoveryKey = null }
        )
    }

    pendingImportUris?.let { uris ->
        SmartImportOptionsDialog(
            fileCount = uris.size,
            allDocs = allDocs.filter { it.folderId !in effectiveLockedFolderIds },
            defaultFitSameSize = settings.fitMergedPagesSameSize,
            initialMappingItems = pendingImportMappings,
            availableFolders = allFolders.filter { !it.isLocked },
            currentFolderId = currentFolderId,
            onDismiss = { pendingImportUris = null },
            onOpenSeparate = {
                pendingImportUris = null
                viewModel.importPdfsFromUris(uris) { opened ->
                    onOpenDocument(opened)
                }
            },
            onConfirmSeparateWithMapping = { mapped, folderId ->
                pendingImportUris = null
                viewModel.importPdfsWithDestinations(mapped, folderId) { opened ->
                    onOpenDocument(opened)
                }
            },
            onMergeAll = { outName, fitSame ->
                pendingImportUris = null
                viewModel.mergeImportedUrisToSinglePdf(uris, outName, fitSame) { merged ->
                    onOpenDocument(merged)
                }
            },
            onAddToExisting = { targetDoc, insertPos ->
                pendingImportUris = null
                viewModel.appendImportedUrisToDocument(uris, targetDoc, insertPos) { updatedDoc ->
                    onOpenDocument(updatedDoc)
                }
            }
        )
    }

    pendingImageQueueUris?.let { uris ->
        ImageCropQueueDialog(
            uris = uris,
            onDismiss = { pendingImageQueueUris = null },
            onCreatePdf = { bitmaps, title ->
                pendingImageQueueUris = null
                viewModel.createPdfFromScannedBitmaps(bitmaps, title) { created ->
                    onOpenDocument(created)
                }
            }
        )
    }

    fileInfoDoc?.let { doc ->
        FileInfoBottomSheet(
            doc = doc,
            trackedInfo = trackedMap[doc.id],
            allFolders = allFolders,
            workspaceTreeUri = settings.workspaceTreeUri,
            appLanguage = settings.language,
            onDismiss = { fileInfoDoc = null },
            onOpenInAppFolder = { targetFolderId ->
                fileInfoDoc = null
                viewModel.navigateToFolder(targetFolderId)
            },
            onShowMessage = { msg -> viewModel.showBanner(msg) }
        )
    }
}

private fun slateCoverColors(seed: String): Pair<Color, Color> {
    val pairs = listOf(
        MedAtlasGreenStart to MedAtlasGreenEnd,
        MedAtlasBlueStart to MedAtlasBlueEnd,
        MedAtlasVioletStart to MedAtlasVioletEnd,
        MedAtlasAmberStart to MedAtlasAmberEnd,
        MedAtlasRoseStart to MedAtlasRoseEnd,
        MedAtlasTealStart to MedAtlasTealEnd
    )
    return pairs[(seed.hashCode() and Int.MAX_VALUE) % pairs.size]
}

private fun slateCoverGradient(seed: String): Brush {
    val pair = slateCoverColors(seed)
    return Brush.linearGradient(listOf(pair.first, pair.second))
}

private fun formatSlateCardDate(millis: Long, isBangla: Boolean): String {
    if (millis <= 0L) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameDay -> {
            val time = SimpleDateFormat("h:mm a", Locale.US).format(Date(millis))
            if (isBangla) "আজ, $time" else "Today, $time"
        }
        isYesterday -> {
            val time = SimpleDateFormat("h:mm a", Locale.US).format(Date(millis))
            if (isBangla) "গতকাল, $time" else "Yesterday, $time"
        }
        else -> SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(millis))
    }
}

@Composable
private fun SlatePageGraphic(
    modifier: Modifier = Modifier,
    accentColor: Color = MedAtlasGreenStart
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val marginX = w * 0.18f
            val lineStartX = w * 0.10f
            val lineEndX = w * 0.90f
            // Red margin line
            drawLine(
                color = Color(0xFFF2A0A0),
                start = Offset(marginX, h * 0.08f),
                end = Offset(marginX, h * 0.92f),
                strokeWidth = 2f
            )
            // Grey ruled lines
            listOf(0.24f, 0.40f, 0.56f, 0.72f, 0.86f).forEach { fy ->
                drawLine(
                    color = Color(0xFFC3CFD2),
                    start = Offset(lineStartX, h * fy),
                    end = Offset(lineEndX, h * fy),
                    strokeWidth = 2f
                )
            }
            // Two wavy handwriting lines in the cover colour / slate
            fun wavy(yFraction: Float, color: Color) {
                val y = h * yFraction
                val x0 = w * 0.30f
                val x1 = w * 0.82f
                val amp = h * 0.022f
                val segments = 8
                val segW = (x1 - x0) / segments
                val path = Path().apply {
                    moveTo(x0, y)
                    for (i in 0 until segments) {
                        val cx = x0 + segW * i + segW / 2f
                        val cy = if (i % 2 == 0) y - amp else y + amp
                        val ex = x0 + segW * (i + 1)
                        quadraticTo(cx, cy, ex, y)
                    }
                }
                drawPath(path = path, color = color, style = DrawStroke(width = 3f))
            }
            wavy(0.20f, accentColor)
            wavy(0.36f, Color(0xFF334155))
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = LocalSlateTheme.current.text
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FolderGridCard(
    folder: FolderEntity,
    docCount: Int = 0,
    totalSizeBytes: Long = 0L,
    isBangla: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onClick: () -> Unit,
    // Nullable: screens without rename/move/lock dialogs (Recent/Favorites)
    // pass null and those menu items are hidden instead of dead.
    onRename: (() -> Unit)? = null,
    onMove: (() -> Unit)? = null,
    onCopy: () -> Unit,
    onPin: () -> Unit,
    onLock: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current
    val view = LocalView.current
    val customSpec = LocalThemeCustomization.current
    var menu by remember { mutableStateOf(false) }
    val folderColor = runCatching { Color(AndroidColor.parseColor(folder.colorHex)) }.getOrDefault(MedAtlasTealStart)
    val iconColor = runCatching { Color(AndroidColor.parseColor(folder.iconColorHex)) }.getOrDefault(Color.White)
    val slateTheme = LocalSlateTheme.current

    AppCard(
        innerPadding = 14.dp,
        borderColor = slateTheme.border,
        modifier = Modifier.fillMaxWidth()
            .combinedClickable(onClick = { ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic); onClick() }, onLongClick = { menu = true })
            .testTag("folder_card_${folder.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.05f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                folderColor,
                                Color(
                                    red = folderColor.red * 0.58f,
                                    green = folderColor.green * 0.58f,
                                    blue = folderColor.blue * 0.58f,
                                    alpha = 1f
                                )
                            )
                        )
                    )
            ) {
                SlatePageGraphic(
                    accentColor = folderColor,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 18.dp)
                        .fillMaxWidth(0.34f)
                        .aspectRatio(0.78f)
                )
                // Amber folder shape with tab, centred in the right half
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.5f),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .aspectRatio(1.25f)
                    ) {
                        // Tab
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth(0.45f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(Color(0xFFF7C948))
                        )
                        // Body
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF2A41F)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (folder.iconName != "folder") {
                                Icon(
                                    imageVector = folderIconVector(folder.iconName),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                }
                if (folder.isPinned || folder.isLocked || folder.isSecureLocked) {
                    Row(
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (folder.isPinned) ThemedIcon(AppIcons.PushPin, null, modifier = Modifier.size(16.dp), tint = Color.White)
                        if (folder.isLocked) ThemedIcon(Icons.Default.Lock, null, modifier = Modifier.size(16.dp), tint = Color.White)
                        if (folder.isSecureLocked) {
                            Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.errorContainer) {
                                Text(
                                    text = s.aes256Badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    onToggleFavorite()
                }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        AppIcons.StarFilled,
                        contentDescription = s.favorite,
                        tint = if (folder.isFavorite) Color(0xFFF5B921) else slateTheme.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box {
                    IconButton(onClick = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        menu = true
                    }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = s.moreOptions, tint = slateTheme.text)
                    }
                    SlateDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (onRename != null) {
                            DropdownMenuItem(text = { Text(if (isBangla) "ফোল্ডার সম্পাদনা" else "Edit Folder") }, onClick = { menu = false; onRename() })
                        }
                        DropdownMenuItem(text = { Text(if (folder.isPinned) s.unpinFolder else s.pinFolder) }, onClick = { menu = false; onPin() })
                        if (onLock != null) {
                            DropdownMenuItem(text = { Text(if (folder.isLocked) s.unlockFolder else s.lockFolder) }, onClick = { menu = false; onLock() })
                        }
                        if (onMove != null) {
                            DropdownMenuItem(text = { Text(s.move) }, onClick = { menu = false; onMove() })
                        }
                        DropdownMenuItem(text = { Text(s.copy) }, onClick = { menu = false; onCopy() })
                        DropdownMenuItem(text = { Text(s.delete, color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; onDelete() })
                    }
                }
            }
            Text(
                text = if (isBangla)
                    "ফোল্ডার • ${com.example.core.i18n.toBanglaDigits(docCount)}টি ফাইল"
                else "Folder • $docCount files",
                style = MaterialTheme.typography.bodySmall,
                color = slateTheme.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val folderDate = formatSlateCardDate(folder.updatedAt, isBangla)
            if (folderDate.isNotBlank()) {
                Text(
                    text = folderDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = slateTheme.muted,
                    maxLines = 1
                )
            }
        }
    }
}

private fun formatFileSizeCompact(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

internal fun buildFolderChainNames(
    folderId: String?,
    allFoldersById: Map<String, FolderEntity>
): List<String> {
    val result = mutableListOf<String>()
    var cur = folderId
    var guard = 0
    while (cur != null && guard < 16) {
        val f = allFoldersById[cur] ?: break
        result.add(0, f.name)
        cur = f.parentId
        guard++
    }
    return result
}

@Composable
private fun MiniSemanticChip(
    text: String,
    accent: Color,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.38f)),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DocumentCardItem(
    doc: DocumentEntity,
    isGrid: Boolean,
    isSelected: Boolean,
    renderCache: PdfRenderCache,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFavorite: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onMove: () -> Unit,
    onShare: () -> Unit,
    onSplit: () -> Unit,
    onCompress: () -> Unit,
    onProtect: () -> Unit,
    onUnlock: () -> Unit,
    onTagsNotes: () -> Unit,
    onReminder: () -> Unit,
    onPrint: () -> Unit,
    onDelete: () -> Unit,
    onSendToDevice: (() -> Unit)? = null,
    trackedInfo: TrackedFileEntity? = null,
    folderPathLabel: String? = null,
    onFileInfo: (() -> Unit)? = null,
    onLocateMissing: (() -> Unit)? = null,
    isBangla: Boolean = false
) {
    val s = LocalAppStrings.current
    var menu by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    val thumb by produceState<Bitmap?>(initialValue = null, doc.thumbPath, doc.filePath, doc.updatedAt) {
        value = withContext(Dispatchers.IO) {
            val tp = doc.thumbPath?.let { File(it) }
            if (tp != null && tp.exists()) {
                BitmapFactory.decodeFile(tp.absolutePath)
            } else {
                renderCache.renderPage(File(doc.filePath), 0, 440, false)
            }
        }
    }
    val effectiveRealPath = trackedInfo?.realPath ?: doc.resolvedPath
    val sourceMissing = remember(trackedInfo?.isMissing, doc.filePath, effectiveRealPath, doc.originType) {
        trackedInfo?.isMissing ?: (
            !File(doc.filePath).exists() ||
                (doc.originType == DocumentOrigin.OPEN_WITH.name &&
                    !effectiveRealPath.isNullOrBlank() &&
                    !File(effectiveRealPath).exists())
            )
    }
    val isExternal = doc.originType == DocumentOrigin.OPEN_WITH.name
    val missingRed = MaterialTheme.colorScheme.error
    val syncedEmerald = LocalSlateTheme.current.accent
    val externalAmber = LocalSlateTheme.current.secondary
    val vectorCyan = MaterialTheme.colorScheme.tertiary

    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val cardBorderColor = when {
        isSelected -> slateTheme.accent
        sourceMissing -> missingRed.copy(alpha = 0.72f)
        else -> slateTheme.border
    }
    AppCard(
        innerPadding = 0.dp,
        borderColor = cardBorderColor,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    isSelected -> Modifier.border(2.dp, slateTheme.accent, RoundedCornerShape(designSpec.cardRadiusDp))
                    sourceMissing -> Modifier.border(1.25.dp, missingRed.copy(alpha = 0.65f), RoundedCornerShape(designSpec.cardRadiusDp))
                    else -> Modifier
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("doc_card_${doc.id}")
    ) {
        if (isGrid) {
            Column(modifier = Modifier.padding(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.05f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(slateCoverGradient(doc.id + doc.name))
                ) {
                    SlatePageGraphic(
                        accentColor = slateCoverColors(doc.id + doc.name).first,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 18.dp)
                            .fillMaxWidth(0.34f)
                            .aspectRatio(0.78f)
                    )
                    val isPdfDoc = doc.name.endsWith(".pdf", ignoreCase = true) ||
                        doc.filePath.endsWith(".pdf", ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxWidth(0.5f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPdfDoc) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(0.52f)
                                    .aspectRatio(0.78f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(26.dp)
                                        .background(Color(0xFFD93A3A)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "PDF",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    repeat(4) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color(0xFFC3CFD2))
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = doc.name.trim().firstOrNull()?.uppercase() ?: "S",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 44.sp
                            )
                        }
                    }
                    if (isSelected) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            shape = CircleShape,
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        ) {
                            Icon(
                                AppIcons.CheckCircle,
                                contentDescription = s.selectedCount(1),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(3.dp).size(18.dp)
                            )
                        }
                    }
                    if (sourceMissing) {
                        Surface(
                            color = missingRed.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(AppIcons.Warning, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Text(s.missingFileTag, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        doc.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = slateTheme.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val favView = LocalView.current
                    val favSpec = LocalThemeCustomization.current
                    IconButton(
                        onClick = {
                            ThemeSoundHapticEngine.playTap(favView, favSpec.soundHaptic)
                            onFavorite()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            AppIcons.StarFilled,
                            contentDescription = s.favorite,
                            tint = if (doc.isFavorite) Color(0xFFF5B921) else slateTheme.muted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    DocumentMenuBox(menu, { menu = it }, doc, onRename, onDuplicate, onMove, onShare, onSplit, onCompress, onProtect, onUnlock, onTagsNotes, onReminder, onPrint, onDelete, onSendToDevice, onFileInfo)
                }
                val isPdfMeta = doc.name.endsWith(".pdf", ignoreCase = true) ||
                    doc.filePath.endsWith(".pdf", ignoreCase = true)
                Text(
                    text = "${if (isPdfMeta) "Document" else "Notebook"} • ${s.pagesCount(doc.pageCount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = slateTheme.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatSlateCardDate(doc.updatedAt, isBangla),
                    style = MaterialTheme.typography.bodySmall,
                    color = slateTheme.muted,
                    maxLines = 1
                )
                if (sourceMissing) {
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MiniSemanticChip(text = s.missingFileTag, accent = missingRed)
                        if (onLocateMissing != null) {
                            MiniSemanticChip(text = s.locateFileBtn, accent = syncedEmerald, onClick = onLocateMissing)
                        }
                    }
                }
            }
        } else {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp, 68.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    val listThumbImage = remember(thumb) { thumb?.takeIf { !it.isRecycled }?.asImageBitmap() }
                    if (listThumbImage != null) {
                        Image(
                            bitmap = listThumbImage,
                            contentDescription = doc.name,
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            AppIcons.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(doc.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val metaParts = buildList {
                        add(s.pagesCount(doc.pageCount))
                        add(formatFileSizeCompact(doc.sizeBytes))
                        if (!folderPathLabel.isNullOrBlank()) add(folderPathLabel)
                        else add(dateFmt.format(Date(doc.updatedAt)))
                    }
                    Text(
                        metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (sourceMissing) {
                            MiniSemanticChip(text = s.missingFileTag, accent = missingRed)
                            if (onLocateMissing != null) {
                                MiniSemanticChip(text = s.locateFileBtn, accent = syncedEmerald, onClick = onLocateMissing)
                            }
                        } else if (isExternal) {
                            MiniSemanticChip(text = s.openWithBadge, accent = externalAmber)
                            MiniSemanticChip(text = s.badgeExternal, accent = externalAmber)
                        } else {
                            MiniSemanticChip(text = s.badgeSynced, accent = syncedEmerald)
                            MiniSemanticChip(text = s.badgeVector, accent = vectorCyan)
                        }
                    }
                }
                val listFavView = LocalView.current
                val listFavSpec = LocalThemeCustomization.current
                IconButton(onClick = {
                    ThemeSoundHapticEngine.playTap(listFavView, listFavSpec.soundHaptic)
                    onFavorite()
                }) {
                    Icon(
                        AppIcons.StarFilled,
                        contentDescription = s.favorite,
                        tint = if (doc.isFavorite) Color(0xFFF5B921) else slateTheme.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
                DocumentMenuBox(menu, { menu = it }, doc, onRename, onDuplicate, onMove, onShare, onSplit, onCompress, onProtect, onUnlock, onTagsNotes, onReminder, onPrint, onDelete, onSendToDevice, onFileInfo)
            }
        }
    }
}

@Composable
private fun DocumentMenuBox(
    expanded: Boolean,
    onToggle: (Boolean) -> Unit,
    doc: DocumentEntity,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onMove: () -> Unit,
    onShare: () -> Unit,
    onSplit: () -> Unit,
    onCompress: () -> Unit,
    onProtect: () -> Unit,
    onUnlock: () -> Unit,
    onTagsNotes: () -> Unit,
    onReminder: () -> Unit,
    onPrint: () -> Unit,
    onDelete: () -> Unit,
    onSendToDevice: (() -> Unit)? = null,
    onFileInfo: (() -> Unit)? = null
) {
    val s = LocalAppStrings.current
    Box {
        IconButton(onClick = { onToggle(true) }, modifier = Modifier.size(32.dp)) {
            ThemedIcon(Icons.Default.MoreVert, contentDescription = s.moreOptions)
        }
        SlateDropdownMenu(expanded = expanded, onDismissRequest = { onToggle(false) }) {
            if (onFileInfo != null) {
                DropdownMenuItem(text = { Text(s.fileInfoMenu) }, onClick = { onToggle(false); onFileInfo() })
            }
            DropdownMenuItem(text = { Text(s.rename) }, onClick = { onToggle(false); onRename() })
            DropdownMenuItem(text = { Text(s.duplicate) }, onClick = { onToggle(false); onDuplicate() })
            DropdownMenuItem(text = { Text(s.move) }, onClick = { onToggle(false); onMove() })
            DropdownMenuItem(text = { Text(s.tagsAndNotes) }, onClick = { onToggle(false); onTagsNotes() })
            DropdownMenuItem(text = { Text(s.setReminder) }, onClick = { onToggle(false); onReminder() })
            DropdownMenuItem(text = { Text(s.share) }, onClick = { onToggle(false); onShare() })
            if (onSendToDevice != null) {
                DropdownMenuItem(text = { Text(s.sendToDevice) }, onClick = { onToggle(false); onSendToDevice() })
            }
            DropdownMenuItem(text = { Text(s.splitPdf) }, onClick = { onToggle(false); onSplit() })
            DropdownMenuItem(text = { Text(s.compressPdf) }, onClick = { onToggle(false); onCompress() })
            DropdownMenuItem(text = { Text(s.protectPdf) }, onClick = { onToggle(false); onProtect() })
            DropdownMenuItem(text = { Text(s.unlockPdf) }, onClick = { onToggle(false); onUnlock() })
            DropdownMenuItem(text = { Text(s.printPdf) }, onClick = { onToggle(false); onPrint() })
            DropdownMenuItem(text = { Text(s.delete, color = MaterialTheme.colorScheme.error) }, onClick = { onToggle(false); onDelete() })
        }
    }
}

@Composable
internal fun FolderPickerDialog(
    folders: List<FolderEntity>,
    title: String,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val isImmersive = LocalImmersiveFullscreen.current
    val folderPaths = remember(folders) {
        val byId = folders.associateBy { it.id }
        folders.map { f ->
            val chain = mutableListOf<String>()
            var cur: FolderEntity? = f
            var guard = 0
            while (cur != null && guard < 16) {
                chain.add(0, cur.name)
                cur = cur.parentId?.let { byId[it] }
                guard++
            }
            f to chain.joinToString(" > ")
        }.sortedBy { it.second.lowercase() }
    }
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isImmersive),
        title = {
            EnforceImmersiveStickyIfFullscreen(isImmersive)
            Text(title)
        },
        text = {
            LazyColumn(modifier = Modifier.height(260.dp)) {
                item {
                    TextButton(onClick = { onSelect(null) }, modifier = Modifier.fillMaxWidth()) {
                        Text("${s.navHome} (Root)")
                    }
                }
                items(folderPaths, key = { it.first.id }) { (f, pathLabel) ->
                    TextButton(onClick = { onSelect(f.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                AppIcons.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(pathLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
