package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NotePdfApp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.EnglishStrings
import com.example.data.local.GlobalSearchHit
import com.example.data.local.TrashActionOutcome
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.FlashcardEntity
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.PenPresetEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.TagEntity
import com.example.data.local.entity.TrackedFileEntity
import com.example.data.local.entity.TrashEntryEntity
import com.example.data.preferences.AppLockType
import com.example.data.preferences.AppSettings
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.SaveMode
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateFolderStyle
import com.example.data.preferences.SlateIconFrameShape
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateLauncherIconStyle
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.StylusButtonAction
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.localizedLabel
import com.example.ui.theme.LauncherIconManager
import com.example.model.CustomPageSizeSpec
import com.example.model.HighlighterMode
import com.example.model.NotebookCoverStyle
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.model.PageLayoutConfig
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.model.PenStyle
import com.example.model.SelectionMode
import com.example.pdf.BackupAndReminderManager
import com.example.model.EmbeddedMetadataPayload
import com.example.pdf.DetectedImportFormat
import com.example.pdf.MergeInputSource
import com.example.pdf.MergeOutcome
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.PdfRenderCache
import com.example.pdf.RealPathResolver
import com.example.security.VaultCryptoManager
import com.example.sync.DriveAuthOutcome
import com.example.sync.DriveSyncOutcome
import com.example.sync.GoogleDriveSyncManager
import com.example.sync.SlatePackageManager
import com.example.sync.WorkspaceFileObserverManager
import com.example.sync.WorkspaceSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.UUID

enum class SortField { NAME, DATE, SIZE }
enum class SortOrder { ASC, DESC }
enum class SmartFilter { NONE, SYNCED, EXTERNAL, THIS_WEEK, FAVORITES, LARGE_FILES, BY_TAG }
enum class ImportDestinationTarget { ORIGINAL_LOCATION, SYNC_SUBFOLDER, SAME_FOLDER_PDF }

data class EditorTabInfo(
    val docId: String,
    val title: String,
    val hasUnsaved: Boolean = false,
    val lastPageIndex: Int = 0,
    val isSecureLocked: Boolean = false,
    val sourceFormat: String = "PDF"
)

data class ImportFileMappingItem(
    val uri: Uri,
    val displayName: String,
    val detectedFormat: DetectedImportFormat,
    val target: ImportDestinationTarget = ImportDestinationTarget.SYNC_SUBFOLDER,
    val resolvedRealPath: String? = null
)

fun descendantFolderIds(allFolders: List<FolderEntity>, rootId: String): Set<String> {
    val childrenByParent = allFolders.groupBy { it.parentId }
    val result = linkedSetOf<String>()
    val queue = ArrayDeque<String>()
    queue.add(rootId)
    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        if (!result.add(cur)) continue
        childrenByParent[cur]?.forEach { queue.add(it.id) }
    }
    return result
}

fun getLockedFolderHierarchyIds(allFolders: List<FolderEntity>): Set<String> {
    val childrenByParent = allFolders.groupBy { it.parentId }
    val locked = linkedSetOf<String>()
    val queue = ArrayDeque<String>()
    allFolders.filter { it.isLocked }.forEach { queue.add(it.id) }
    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        if (!locked.add(cur)) continue
        childrenByParent[cur]?.forEach { queue.add(it.id) }
    }
    return locked
}

/**
 * Locked-hierarchy ids minus what this session has unlocked. Unlocking a
 * folder opens its plain subfolders, but a nested folder with its OWN lock
 * stays locked (and so does everything under it) until it is unlocked too —
 * subtracting the whole descendant set leaked nested-locked documents into
 * search / smart filters.
 */
fun effectiveLockedFolderIds(
    allFolders: List<FolderEntity>,
    sessionUnlockedFolderIds: Set<String>
): Set<String> {
    val locked = getLockedFolderHierarchyIds(allFolders)
    if (sessionUnlockedFolderIds.isEmpty()) return locked
    val childrenByParent = allFolders.groupBy { it.parentId }
    val byId = allFolders.associateBy { it.id }
    val opened = linkedSetOf<String>()
    val queue = ArrayDeque<String>()
    // An unlocked folder only opens if every LOCKED ancestor is also
    // unlocked: after the parent relocks, a stale nested unlock in the
    // session set must not keep exposing the nested folder's documents.
    sessionUnlockedFolderIds.forEach { fid ->
        var cur = byId[fid]?.parentId
        var blocked = false
        val seen = HashSet<String>()
        while (cur != null && seen.add(cur)) {
            val anc = byId[cur] ?: break
            if (anc.isLocked && anc.id !in sessionUnlockedFolderIds) { blocked = true; break }
            cur = anc.parentId
        }
        if (!blocked) queue.add(fid)
    }
    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        if (!opened.add(cur)) continue
        childrenByParent[cur]?.forEach { child ->
            // Prune at a nested lock that has not itself been unlocked.
            if (!child.isLocked || child.id in sessionUnlockedFolderIds) {
                queue.add(child.id)
            }
        }
    }
    return locked - opened
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NotePdfApp
    val repository = app.repository
    val settingsRepository = app.settingsRepository
    val renderCache = PdfRenderCache()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val allFolders: StateFlow<List<FolderEntity>> = repository.allFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allActiveDocs: StateFlow<List<DocumentEntity>> = repository.allActiveDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentDocs: StateFlow<List<DocumentEntity>> = repository.recentDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteDocs: StateFlow<List<DocumentEntity>> = repository.favoriteDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedDocs: StateFlow<List<DocumentEntity>> = repository.deletedDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashEntries: StateFlow<List<TrashEntryEntity>> = repository.trashEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTags: StateFlow<List<TagEntity>> = repository.allTags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDocTagRefs = repository.allDocumentTagRefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val penPresets: StateFlow<List<PenPresetEntity>> = repository.penPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFlashcards: StateFlow<List<FlashcardEntity>> = repository.allFlashcards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studySessions: StateFlow<List<StudySessionEntity>> = repository.studySessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trackedFiles: StateFlow<List<TrackedFileEntity>> = repository.allTrackedFiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTrackedFiles: StateFlow<List<TrackedFileEntity>> = repository.recentTrackedFiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentFolderId = MutableStateFlow<String?>(null)
    val currentFolderId: StateFlow<String?> = _currentFolderId.asStateFlow()

    // Folders unlocked in this process only. Deliberately NOT persisted /
    // rememberSaveable: saved state survives process death, which would
    // restore the unlock without a PIN. ViewModel scope survives editor
    // trips and rotation, but not process death.
    private val _sessionUnlockedFolderIds = MutableStateFlow<Set<String>>(emptySet())
    val sessionUnlockedFolderIds: StateFlow<Set<String>> = _sessionUnlockedFolderIds.asStateFlow()

    fun markFolderUnlocked(folderId: String) {
        _sessionUnlockedFolderIds.value = _sessionUnlockedFolderIds.value + folderId
    }

    fun markFolderRelocked(folderId: String) {
        _sessionUnlockedFolderIds.value = _sessionUnlockedFolderIds.value - folderId
    }

    private val _smartFilter = MutableStateFlow(SmartFilter.NONE)
    val smartFilter: StateFlow<SmartFilter> = _smartFilter.asStateFlow()

    private val _selectedTagFilterId = MutableStateFlow<String?>(null)
    val selectedTagFilterId: StateFlow<String?> = _selectedTagFilterId.asStateFlow()

    private val _isGridView = MutableStateFlow(true)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    private val _sortField = MutableStateFlow(SortField.DATE)
    val sortField: StateFlow<SortField> = _sortField.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.DESC)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _mergeProgress = MutableStateFlow<Float?>(null)
    val mergeProgress: StateFlow<Float?> = _mergeProgress.asStateFlow()

    private val _searchResults = MutableStateFlow<List<GlobalSearchHit>>(emptyList())
    val searchResults: StateFlow<List<GlobalSearchHit>> = _searchResults.asStateFlow()
    private val _searchInFlight = MutableStateFlow(false)
    val searchInFlight: StateFlow<Boolean> = _searchInFlight.asStateFlow()

    private val _storageUsage = MutableStateFlow<Map<String, Long>>(emptyMap())
    val storageUsage: StateFlow<Map<String, Long>> = _storageUsage.asStateFlow()

    private val _isSyncingWorkspace = MutableStateFlow(false)
    val isSyncingWorkspace: StateFlow<Boolean> = _isSyncingWorkspace.asStateFlow()

    private val _isCloudBusy = MutableStateFlow(false)
    val isCloudBusy: StateFlow<Boolean> = _isCloudBusy.asStateFlow()

    private val _appReady = MutableStateFlow(false)
    val appReady: StateFlow<Boolean> = _appReady.asStateFlow()

    private val _pendingDriveResolution = MutableStateFlow<IntentSender?>(null)
    val pendingDriveResolution: StateFlow<IntentSender?> = _pendingDriveResolution.asStateFlow()

    private val _openEditorTabs = MutableStateFlow<List<EditorTabInfo>>(emptyList())
    val openEditorTabs: StateFlow<List<EditorTabInfo>> = _openEditorTabs.asStateFlow()

    private val _vaultAutoLockedTick = MutableStateFlow(0)
    val vaultAutoLockedTick: StateFlow<Int> = _vaultAutoLockedTick.asStateFlow()

    private var lastAppBackgroundedMs: Long = 0L

    // Process-death-proof home UI state (folder/sort/view/filter survive).
    private val uiPrefs = app.getSharedPreferences("slate_home_ui", Context.MODE_PRIVATE)
    private val syncMutex = Mutex()
    private var searchJob: Job? = null
    private var searchSeq = 0L

    private fun msg(bn: String, en: String): String =
        if (settings.value.language == AppLanguage.BANGLA) bn else en

    private fun persistUiState() {
        uiPrefs.edit()
            .putString("folder", _currentFolderId.value)
            .putString("filter", _smartFilter.value.name)
            .putString("tag", _selectedTagFilterId.value)
            .putBoolean("grid", _isGridView.value)
            .putString("sortField", _sortField.value.name)
            .putString("sortOrder", _sortOrder.value.name)
            .apply()
    }

    private fun restoreUiState() {
        _currentFolderId.value = uiPrefs.getString("folder", null)
        _smartFilter.value = runCatching {
            SmartFilter.valueOf(uiPrefs.getString("filter", SmartFilter.NONE.name)!!)
        }.getOrDefault(SmartFilter.NONE)
        _selectedTagFilterId.value = uiPrefs.getString("tag", null)
        _isGridView.value = uiPrefs.getBoolean("grid", true)
        _sortField.value = runCatching {
            SortField.valueOf(uiPrefs.getString("sortField", SortField.DATE.name)!!)
        }.getOrDefault(SortField.DATE)
        _sortOrder.value = runCatching {
            SortOrder.valueOf(uiPrefs.getString("sortOrder", SortOrder.DESC.name)!!)
        }.getOrDefault(SortOrder.DESC)
    }

    private val workspaceObserverManager = WorkspaceFileObserverManager(
        context = app,
        scope = viewModelScope,
        onWorkspaceChanged = {
            performWorkspaceSync(silent = true)
        },
        onExternalMediaChanged = {
            val s = settingsRepository.settingsFlow.first()
            repository.refreshAllTrackedFiles(s.workspaceTreeUri)
        }
    )

    init {
        restoreUiState()
        viewModelScope.launch {
            // Each startup step is isolated: one failure (e.g. a corrupt
            // tracked file) must not crash or hang the whole app launch.
            try {
                runCatching { settingsRepository.ensureHtmlThemeStoreMigration() }
                runCatching { repository.ensureDefaultPenPresets() }
                val s = runCatching { settingsRepository.settingsFlow.first() }
                    .getOrDefault(AppSettings())
                runCatching { repository.purgeExpiredRecycleBin(s.recycleBinDays) }
                runCatching { refreshStorageStats() }
                runCatching {
                    settingsRepository.ensureDeviceIdentity("${Build.MANUFACTURER} ${Build.MODEL}")
                }
                runCatching { repository.refreshAllTrackedFiles(s.workspaceTreeUri) }
                runCatching { syncWorkspaceFolderNow(silent = true) }
                runCatching { startOrUpdateWorkspaceObservers(s.workspaceTreeUri) }
                // Ghost-folder guard: restored folder may have been deleted.
                val restoredFolder = _currentFolderId.value
                if (restoredFolder != null &&
                    repository.getAllFoldersSnapshot().none { it.id == restoredFolder }
                ) {
                    _currentFolderId.value = null
                    persistUiState()
                }
            } finally {
                _appReady.value = true
            }
        }
    }

    override fun onCleared() {
        workspaceObserverManager.stop()
        super.onCleared()
    }

    private fun startOrUpdateWorkspaceObservers(treeUriString: String?) {
        val realRoot = RealPathResolver.resolveTreeRealPath(app, treeUriString)
        workspaceObserverManager.start(realRoot)
    }

    fun clearStatusBanner() { _statusBanner.value = null }
    fun showBanner(msg: String) { _statusBanner.value = msg }

    fun navigateToFolder(folderId: String?) {
        _smartFilter.value = SmartFilter.NONE
        _selectedTagFilterId.value = null
        // Ignore navigation into a folder that no longer exists (ghost).
        _currentFolderId.value = if (folderId != null && allFolders.value.isNotEmpty() &&
            allFolders.value.none { it.id == folderId }
        ) null else folderId
        persistUiState()
    }

    fun navigateUpToParentFolder(): Boolean {
        val curId = _currentFolderId.value ?: return false
        val parentId = allFolders.value.find { it.id == curId }?.parentId
        _smartFilter.value = SmartFilter.NONE
        _selectedTagFilterId.value = null
        _currentFolderId.value = parentId
        persistUiState()
        return true
    }

    fun setSmartFilter(filter: SmartFilter, tagId: String? = null) {
        _smartFilter.value = filter
        _selectedTagFilterId.value = tagId
        persistUiState()
    }

    fun toggleGridView() { _isGridView.value = !_isGridView.value; persistUiState() }
    fun setSort(field: SortField, order: SortOrder) {
        _sortField.value = field
        _sortOrder.value = order
        persistUiState()
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageUsage.value = repository.calculateStorageUsageBytes()
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            renderCache.clearAll()
            repository.clearRenderAndTempCache(_openEditorTabs.value.map { it.docId }.toSet())
            refreshStorageStats()
            _statusBanner.value = msg("ক্যাশ পরিষ্কার হয়েছে", "Cache cleared")
        }
    }

    private suspend fun mirrorDocIfWorkspaceLinked(doc: DocumentEntity): DocumentEntity {
        if (doc.originType == DocumentOrigin.OPEN_WITH.name) return doc
        val s = settingsRepository.settingsFlow.first()
        if (!s.workspaceTreeUri.isNullOrBlank()) {
            return WorkspaceSyncManager.mirrorDocumentToWorkspaceTree(app, s.workspaceTreeUri, doc, repository)
        }
        return doc
    }

    private fun cleanFolderName(raw: String): String =
        PdfDocumentEngine.sanitizeFileName(raw, "").take(80)

    private suspend fun folderNameTaken(parentId: String?, name: String, excludeId: String? = null): Boolean =
        repository.getAllFoldersSnapshot().any {
            it.parentId == parentId && it.id != excludeId &&
                it.name.equals(name, ignoreCase = true)
        }

    fun createFolder(name: String, colorHex: String, iconName: String, iconColorHex: String = "#FFFFFF") {
        val clean = cleanFolderName(name)
        if (clean.isBlank()) {
            _statusBanner.value = msg("ফোল্ডারের নাম দিন", "Enter a folder name")
            return
        }
        viewModelScope.launch {
            if (folderNameTaken(_currentFolderId.value, clean)) {
                _statusBanner.value = msg("এই নামে ফোল্ডার আগেই আছে", "A folder with this name already exists")
                return@launch
            }
            val folder = runCatching {
                repository.createFolder(clean, _currentFolderId.value, colorHex, iconName, iconColorHex)
            }.getOrNull() ?: run {
                _statusBanner.value = msg("ফোল্ডার তৈরি হয়নি", "Could not create folder")
                return@launch
            }
            val s = settingsRepository.settingsFlow.first()
            if (!s.workspaceTreeUri.isNullOrBlank()) {
                WorkspaceSyncManager.mirrorFolderToWorkspaceTree(app, s.workspaceTreeUri, folder, repository)
            }
        }
    }

    fun renameFolder(folder: FolderEntity, newName: String) {
        val trimmed = cleanFolderName(newName)
        if (trimmed.isBlank()) {
            _statusBanner.value = msg("ফোল্ডারের নাম দিন", "Enter a folder name")
            return
        }
        viewModelScope.launch {
            val fresh = repository.getFolderById(folder.id) ?: folder
            if (folderNameTaken(fresh.parentId, trimmed, excludeId = fresh.id)) {
                _statusBanner.value = msg("এই নামে ফোল্ডার আগেই আছে", "A folder with this name already exists")
                return@launch
            }
            val updated = fresh.copy(name = trimmed)
            repository.updateFolder(updated)
            val s = settingsRepository.settingsFlow.first()
            if (!s.workspaceTreeUri.isNullOrBlank()) {
                WorkspaceSyncManager.renameSafFolder(app, s.workspaceTreeUri, updated, trimmed, repository)
            }
        }
    }

    fun updateFolderDetails(
        folder: FolderEntity,
        newName: String,
        colorHex: String,
        iconName: String,
        iconColorHex: String
    ) {
        val trimmed = cleanFolderName(newName)
        if (trimmed.isBlank()) {
            _statusBanner.value = msg("ফোল্ডারের নাম দিন", "Enter a folder name")
            return
        }
        viewModelScope.launch {
            val fresh = repository.getFolderById(folder.id) ?: folder
            if (folderNameTaken(fresh.parentId, trimmed, excludeId = fresh.id)) {
                _statusBanner.value = msg("এই নামে ফোল্ডার আগেই আছে", "A folder with this name already exists")
                return@launch
            }
            val updated = fresh.copy(
                name = trimmed,
                colorHex = colorHex,
                iconName = iconName,
                iconColorHex = iconColorHex
            )
            repository.updateFolder(updated)
            if (trimmed != fresh.name) {
                val s = settingsRepository.settingsFlow.first()
                if (!s.workspaceTreeUri.isNullOrBlank()) {
                    WorkspaceSyncManager.renameSafFolder(app, s.workspaceTreeUri, updated, trimmed, repository)
                }
            }
        }
    }

    fun changeFolderColor(folder: FolderEntity, hex: String) {
        viewModelScope.launch {
            val fresh = repository.getFolderById(folder.id) ?: return@launch
            repository.updateFolder(fresh.copy(colorHex = hex))
        }
    }

    fun togglePinFolder(folder: FolderEntity) {
        viewModelScope.launch {
            val fresh = repository.getFolderById(folder.id) ?: return@launch
            repository.updateFolder(fresh.copy(isPinned = !fresh.isPinned))
        }
    }

    fun toggleFavoriteFolder(folder: FolderEntity) {
        viewModelScope.launch {
            val fresh = repository.getFolderById(folder.id) ?: return@launch
            repository.updateFolder(fresh.copy(isFavorite = !fresh.isFavorite))
        }
    }

    fun openOrFocusTab(doc: DocumentEntity) {
        val current = _openEditorTabs.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.docId == doc.id }
        val updatedEntry = EditorTabInfo(
            docId = doc.id,
            title = doc.name,
            hasUnsaved = if (existingIdx >= 0) current[existingIdx].hasUnsaved else false,
            lastPageIndex = doc.lastOpenedPage,
            isSecureLocked = doc.isSecureLocked,
            sourceFormat = doc.sourceFormat
        )
        if (existingIdx >= 0) {
            current[existingIdx] = updatedEntry
        } else {
            current.add(updatedEntry)
        }
        _openEditorTabs.value = current
    }

    fun updateTabUnsaved(docId: String, dirty: Boolean, pageIdx: Int? = null, title: String? = null) {
        _openEditorTabs.value = _openEditorTabs.value.map { tab ->
            if (tab.docId == docId) {
                tab.copy(
                    hasUnsaved = dirty,
                    lastPageIndex = pageIdx ?: tab.lastPageIndex,
                    title = title ?: tab.title
                )
            } else tab
        }
    }

    fun closeEditorTab(docId: String) {
        _openEditorTabs.value = _openEditorTabs.value.filterNot { it.docId == docId }
    }

    suspend fun findOwningSecureFolder(folderId: String?): FolderEntity? {
        if (folderId.isNullOrBlank()) return null
        val allById = repository.getAllFoldersSnapshot().associateBy { it.id }
        var cur: String? = folderId
        val seen = HashSet<String>()
        while (cur != null && seen.add(cur)) {
            val f = allById[cur] ?: break
            if (f.isLocked && f.isSecureLocked) return f
            cur = f.parentId
        }
        return null
    }

    /** True if the folder subtree contains a secure-locked folder. */
    private suspend fun subtreeHasSecureFolder(folderId: String): Boolean {
        val all = repository.getAllFoldersSnapshot()
        val ids = descendantFolderIds(all, folderId)
        return all.any { it.id in ids && it.isSecureLocked }
    }

    suspend fun findOwningLockedFolder(folderId: String?): FolderEntity? {
        if (folderId.isNullOrBlank()) return null
        val allById = repository.getAllFoldersSnapshot().associateBy { it.id }
        var cur: String? = folderId
        val seen = HashSet<String>()
        while (cur != null && seen.add(cur)) {
            val f = allById[cur] ?: break
            if (f.isLocked) return f
            cur = f.parentId
        }
        return null
    }

    private suspend fun encryptNewDocIfInsideSecureFolder(doc: DocumentEntity): DocumentEntity {
        val secureOwner = findOwningSecureFolder(doc.folderId) ?: return doc
        if (!repository.isSecureFolderUnlocked(secureOwner.id)) return doc
        val s = settingsRepository.settingsFlow.first()
        val plain = File(doc.filePath)
        val ok = repository.reencryptSecureDocFromCache(doc, plain, secureOwner.id, s.workspaceTreeUri)
        if (ok && plain.exists()) {
            VaultCryptoManager.secureWipeFile(plain)
        }
        return repository.getDocumentById(doc.id) ?: doc
    }

    /**
     * Route a brand-new document correctly: inside a secure folder it is
     * encrypted and NEVER mirrored in plaintext to the workspace; elsewhere
     * it is mirrored as before. Returns null when it cannot be secured
     * (secure folder currently locked) — the plaintext copy is removed.
     */
    private suspend fun finalizeNewDoc(doc: DocumentEntity): DocumentEntity? {
        val secureOwner = findOwningSecureFolder(doc.folderId)
        if (secureOwner == null) return mirrorDocIfWorkspaceLinked(doc)
        if (!repository.isSecureFolderUnlocked(secureOwner.id)) {
            repository.hardDeleteDocument(doc)
            _statusBanner.value = msg(
                "সিকিউর ফোল্ডার লক থাকায় ফাইল রাখা যায়নি",
                "Secure folder is locked; file was not kept"
            )
            return null
        }
        val encrypted = encryptNewDocIfInsideSecureFolder(doc)
        if (!encrypted.isSecureLocked) {
            repository.hardDeleteDocument(doc)
            _statusBanner.value = msg("এনক্রিপশন ব্যর্থ হয়েছে", "Encryption failed")
            return null
        }
        return encrypted
    }

    fun toggleLockFolder(folder: FolderEntity) {
        viewModelScope.launch {
            val fresh = repository.getFolderById(folder.id) ?: return@launch
            if (fresh.isLocked && fresh.isSecureLocked) {
                val s = settingsRepository.settingsFlow.first()
                val ok = runCatching { repository.disableSecureLockOnFolder(fresh, s.workspaceTreeUri) }.getOrDefault(false)
                if (!ok) {
                    _statusBanner.value = msg(
                        "সিকিউর লক খোলা যায়নি — আগে ফোল্ডার আনলক করুন",
                        "Could not remove secure lock — unlock the folder first"
                    )
                }
            } else if (fresh.isLocked) {
                repository.updateFolder(
                    fresh.copy(isLocked = false, lockMode = "SIMPLE", lockSalt = null, recoveryKeyHash = null)
                )
            } else {
                repository.updateFolder(fresh.copy(isLocked = true))
            }
        }
    }

    private val pinAttemptPrefs by lazy {
        app.getSharedPreferences("slate_folder_pin_attempts", Context.MODE_PRIVATE)
    }

    private fun pinLockoutUntil(folderId: String): Long =
        pinAttemptPrefs.getLong("lockout_until_$folderId", 0L)

    private fun registerPinFailure(folderId: String) {
        val fails = pinAttemptPrefs.getInt("fail_count_$folderId", 0) + 1
        val until = if (fails >= 5) {
            System.currentTimeMillis() + (30_000L shl (fails - 5).coerceAtMost(5))
        } else 0L
        pinAttemptPrefs.edit()
            .putInt("fail_count_$folderId", fails)
            .putLong("lockout_until_$folderId", until)
            .apply()
    }

    private fun clearPinFailures(folderId: String) {
        pinAttemptPrefs.edit()
            .remove("fail_count_$folderId")
            .remove("lockout_until_$folderId")
            .apply()
    }

    /** Verify a SIMPLE folder's own PIN (separate from the app PIN). */
    fun verifySimpleFolderPin(folder: FolderEntity, pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (System.currentTimeMillis() < pinLockoutUntil(folder.id)) {
                _statusBanner.value = msg(
                    "অনেকবার ভুল PIN — কিছুক্ষণ পরে চেষ্টা করুন",
                    "Too many wrong PIN attempts — try again later"
                )
                onResult(false)
                return@launch
            }
            val fresh = repository.getFolderById(folder.id) ?: folder
            val salt = fresh.lockSalt
            val expected = fresh.recoveryKeyHash
            val ok = if (!salt.isNullOrBlank() && !expected.isNullOrBlank()) {
                VaultCryptoManager.hashSecret(pin, salt) == expected
            } else {
                // Legacy simple folders (locked before per-folder PINs) used
                // the app PIN; keep accepting it so they stay openable.
                val s = settingsRepository.settingsFlow.first()
                s.pinHash.isNotEmpty() &&
                    SettingsRepository.hashSecret(pin) == s.pinHash
            }
            if (ok) {
                clearPinFailures(folder.id)
            } else {
                registerPinFailure(folder.id)
                _statusBanner.value = activeStrings().wrongPin
            }
            onResult(ok)
        }
    }

    fun setFolderPinAndLock(folder: FolderEntity, pin: String) {
        lockFolderWithMode(folder, pin, secureAes = false) {}
    }

    fun lockFolderWithMode(
        folder: FolderEntity,
        pin: String,
        secureAes: Boolean,
        onRecoveryKeyGenerated: (String?) -> Unit
    ) {
        if (pin.length < 4) {
            _statusBanner.value = msg("PIN কমপক্ষে ৪ সংখ্যার হতে হবে", "PIN must be at least 4 digits")
            onRecoveryKeyGenerated(null)
            return
        }
        viewModelScope.launch {
            // Folder PIN is its own secret: locking a folder must never set
            // or change the app PIN as a side effect.
            val cur = settingsRepository.settingsFlow.first()
            val fresh = repository.getFolderById(folder.id) ?: folder
            if (fresh.isSecureLocked) {
                // Already secure: re-locking (either mode) would overwrite
                // salt/hash/key record and strand the ciphertext.
                _statusBanner.value = msg(
                    "ফোল্ডার আগেই সিকিউর লক করা আছে",
                    "Folder is already secure-locked"
                )
                onRecoveryKeyGenerated(null)
                return@launch
            }
            if (secureAes) {
                val res = runCatching { repository.enableSecureLockOnFolder(fresh, pin, cur.workspaceTreeUri) }.getOrNull()
                if (res != null) {
                    WorkspaceSyncManager.deleteSafFolder(app, fresh)
                    refreshStorageStats()
                    onRecoveryKeyGenerated(res.second)
                } else {
                    _statusBanner.value = "Encryption failed"
                    onRecoveryKeyGenerated(null)
                }
            } else {
                val salt = VaultCryptoManager.generateSaltBase64()
                repository.updateFolder(
                    fresh.copy(
                        isLocked = true,
                        lockMode = "SIMPLE",
                        isSecureLocked = false,
                        lockSalt = salt,
                        recoveryKeyHash = VaultCryptoManager.hashSecret(pin, salt)
                    )
                )
                onRecoveryKeyGenerated(null)
            }
        }
    }

    fun unlockSecureFolder(
        folder: FolderEntity,
        secret: String,
        isRecoveryKey: Boolean,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            if (System.currentTimeMillis() < pinLockoutUntil(folder.id)) {
                _statusBanner.value = msg(
                    "অনেকবার ভুল PIN — কিছুক্ষণ পরে চেষ্টা করুন",
                    "Too many wrong PIN attempts — try again later"
                )
                onResult(false)
                return@launch
            }
            val s = settingsRepository.settingsFlow.first()
            val ok = repository.unlockSecureFolderWithSecret(folder.id, secret, isRecoveryKey, s.workspaceTreeUri)
            if (ok) {
                clearPinFailures(folder.id)
            } else {
                registerPinFailure(folder.id)
                _statusBanner.value = if (isRecoveryKey) activeStrings().invalidRecoveryKey else activeStrings().wrongPin
            }
            onResult(ok)
        }
    }

    fun lockAllSecureFoldersNow() {
        val currentOpenSecure = _openEditorTabs.value.filter { it.isSecureLocked }.map { it.docId }.toSet()
        repository.lockSecureFoldersAndWipeCache()
        // Session unlocks must die with the vault keys, otherwise
        // effectiveLockedFolderIds keeps treating secure folders as open
        // in search/smart filters after auto-lock.
        _sessionUnlockedFolderIds.value = emptySet()
        if (currentOpenSecure.isNotEmpty()) {
            _openEditorTabs.value = _openEditorTabs.value.filterNot { it.docId in currentOpenSecure }
        }
        _vaultAutoLockedTick.value++
    }

    fun moveFolder(folder: FolderEntity, targetParentId: String?) {
        if (folder.id == targetParentId || folder.parentId == targetParentId) return
        viewModelScope.launch {
            if (folder.isSecureLocked || findOwningSecureFolder(targetParentId) != null ||
                findOwningSecureFolder(folder.id) != null || subtreeHasSecureFolder(folder.id)
            ) {
                _statusBanner.value = msg(
                    "সিকিউর ফোল্ডার সরানো যায় না — আগে লক খুলুন",
                    "Secure folders cannot be moved — remove the lock first"
                )
                return@launch
            }
            val allFolders = repository.getAllFoldersSnapshot()
            val invalidTargets = descendantFolderIds(allFolders, folder.id)
            if (targetParentId != null && targetParentId in invalidTargets) return@launch
            val oldParentId = folder.parentId
            val updated = folder.copy(parentId = targetParentId)
            repository.updateFolder(updated)
            val s = settingsRepository.settingsFlow.first()
            if (!s.workspaceTreeUri.isNullOrBlank()) {
                WorkspaceSyncManager.moveSafFolder(app, s.workspaceTreeUri, updated, oldParentId, targetParentId, repository)
            }
        }
    }

    fun copyFolder(folder: FolderEntity, targetParentId: String?) {
        viewModelScope.launch {
            // Descendant check too: copying a plain parent of a nested
            // secure folder cloned it unlocked with stranded ciphertext.
            if (folder.isSecureLocked || findOwningSecureFolder(folder.id) != null ||
                findOwningSecureFolder(targetParentId) != null || subtreeHasSecureFolder(folder.id)
            ) {
                _statusBanner.value = msg(
                    "সিকিউর ফোল্ডার কপি করা যায় না",
                    "Secure folders cannot be copied"
                )
                return@launch
            }
            val allFolders = repository.getAllFoldersSnapshot()
            val invalidTargets = descendantFolderIds(allFolders, folder.id)
            if (targetParentId != null && targetParentId in invalidTargets) return@launch
            val (copiedFolders, copiedDocs) = repository.copyFolder(folder, targetParentId)
            val s = settingsRepository.settingsFlow.first()
            if (!s.workspaceTreeUri.isNullOrBlank()) {
                for (f in copiedFolders) {
                    WorkspaceSyncManager.mirrorFolderToWorkspaceTree(app, s.workspaceTreeUri, f, repository)
                }
                for (d in copiedDocs) {
                    WorkspaceSyncManager.mirrorDocumentToWorkspaceTree(app, s.workspaceTreeUri, d, repository)
                }
            }
            refreshStorageStats()
        }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            when (val res = repository.moveFolderToAppTrash(folder.id, s.recycleBinDays, s.workspaceTreeUri)) {
                is TrashActionOutcome.InsufficientSpace -> {
                    _statusBanner.value = activeStrings().insufficientSpaceTrash
                    return@launch
                }
                is TrashActionOutcome.Error -> {
                    _statusBanner.value = res.message
                    return@launch
                }
                is TrashActionOutcome.Success -> {
                    WorkspaceSyncManager.deleteSafFolder(app, folder)
                    refreshStorageStats()
                }
            }
        }
    }

    fun createBlankPdf(
        title: String,
        size: PageSizeOption,
        orientation: PageOrientation,
        template: PageTemplate,
        cover: NotebookCoverStyle,
        pageColorArgb: Int = 0xFFFFFFFF.toInt(),
        customSizeSpec: CustomPageSizeSpec? = null,
        onCreated: (DocumentEntity) -> Unit
    ) {
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            val desired = PdfDocumentEngine.sanitizeFileName(title.ifBlank { "Untitled Note" })
                .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
            val existingNames = repository.getActiveDocsInFolderSnapshot(_currentFolderId.value).map { it.name }.toSet()
            val cleanName = PdfDocumentEngine.resolveNonCollidingName(desired, existingNames)
            val outFile = File(repository.documentsDir, "$id.pdf")
            val customPts = customSizeSpec?.toPdfPoints()
            val layout = PageLayoutConfig(
                pageSize = size,
                orientation = orientation,
                template = template,
                pageColorArgb = pageColorArgb,
                customSizeWidthPt = customPts?.first,
                customSizeHeightPt = customPts?.second,
                customSizeLabel = customSizeSpec?.let { "${it.name} (${it.subtitleLabel()})" }
            )
            val ok = PdfDocumentEngine.createBlankOrNotebookPdf(
                context = app,
                outputFile = outFile,
                title = title,
                size = size,
                orientation = orientation,
                template = template,
                coverStyle = cover,
                initialPages = 1,
                initialBackground = null,
                pageColorArgb = pageColorArgb,
                pageLayout = layout
            )
            if (ok) {
                val pages = PdfDocumentEngine.getPageCount(outFile)
                val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                    app, outFile, renderCache, emptyList(), File(repository.thumbsDir, "$id.png")
                )
                val initialHash = PdfDocumentEngine.sha256Hex(outFile)
                var doc = DocumentEntity(
                    id = id,
                    name = cleanName,
                    folderId = _currentFolderId.value,
                    filePath = outFile.absolutePath,
                    thumbPath = thumbPath,
                    pageCount = pages,
                    sizeBytes = outFile.length(),
                    originType = DocumentOrigin.WORKSPACE.name,
                    canWriteBack = true,
                    lastSavedAt = System.currentTimeMillis(),
                    lastSavedHash = initialHash
                )
                repository.insertDocument(doc)
                val finalized = finalizeNewDoc(doc)
                refreshStorageStats()
                if (finalized != null) onCreated(finalized)
            } else {
                outFile.delete()
                _statusBanner.value = msg("নোট তৈরি হয়নি", "Could not create note")
            }
        }
    }

    fun createWhiteboardPdf(
        title: String = "Whiteboard Note",
        onCreated: (DocumentEntity) -> Unit
    ) {
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            val (size, orientation) = when (s.pageProportion) {
                "4:3" -> PageSizeOption.STANDARD_4_3 to PageOrientation.LANDSCAPE
                "A4" -> PageSizeOption.A4 to PageOrientation.PORTRAIT
                "Letter" -> PageSizeOption.LETTER to PageOrientation.PORTRAIT
                else -> PageSizeOption.WIDESCREEN_16_9 to PageOrientation.LANDSCAPE
            }
            val initBg = PageBackgroundSpec(PageBackgroundKind.SOLID_COLOR, s.defaultBackgroundColorArgb)
            val id = UUID.randomUUID().toString()
            val desired = (title.ifBlank { "Whiteboard Note" }).let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
            val existingNames = repository.getActiveDocsInFolderSnapshot(_currentFolderId.value).map { it.name }.toSet()
            val cleanName = PdfDocumentEngine.resolveNonCollidingName(desired, existingNames)
            val outFile = File(repository.documentsDir, "$id.pdf")
            val ok = PdfDocumentEngine.createBlankOrNotebookPdf(
                context = app,
                outputFile = outFile,
                title = title,
                size = size,
                orientation = orientation,
                template = PageTemplate.BLANK,
                coverStyle = NotebookCoverStyle.NONE,
                initialPages = 1,
                initialBackground = initBg
            )
            if (ok) {
                val pages = PdfDocumentEngine.getPageCount(outFile)
                val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                    app, outFile, renderCache, emptyList(), File(repository.thumbsDir, "$id.png"),
                    nightMode = false, page0Background = initBg
                )
                val initialHash = PdfDocumentEngine.sha256Hex(outFile)
                var doc = DocumentEntity(
                    id = id,
                    name = cleanName,
                    folderId = _currentFolderId.value,
                    filePath = outFile.absolutePath,
                    thumbPath = thumbPath,
                    pageCount = pages,
                    sizeBytes = outFile.length(),
                    originType = DocumentOrigin.WORKSPACE.name,
                    canWriteBack = true,
                    lastSavedAt = System.currentTimeMillis(),
                    lastSavedHash = initialHash
                )
                repository.insertDocument(doc)
                val finalized = finalizeNewDoc(doc)
                refreshStorageStats()
                if (finalized != null) onCreated(finalized)
            } else {
                outFile.delete()
                _statusBanner.value = msg("হোয়াইটবোর্ড তৈরি হয়নি", "Could not create whiteboard")
            }
        }
    }

    fun importPdfsFromUris(uris: List<Uri>, onFirstImported: ((DocumentEntity) -> Unit)? = null) {
        viewModelScope.launch {
            var first: DocumentEntity? = null
            var failedCount = 0
            val total = uris.size.coerceAtLeast(1)
            uris.forEachIndexed { idx, uri ->
                val doc = copyUriToInternalDocument(
                    uri = uri,
                    originUri = null,
                    folderId = _currentFolderId.value,
                    deduplicate = false,
                    originType = DocumentOrigin.IMPORTED,
                    onConversionProgress = { pct ->
                        _mergeProgress.value = ((idx + pct) / total).coerceIn(0.02f, 0.99f)
                    }
                )
                if (doc != null && first == null) first = doc
                if (doc == null) failedCount++
            }
            _mergeProgress.value = null
            refreshStorageStats()
            if (failedCount > 0) {
                _statusBanner.value = msg(
                    "${failedCount}টি ফাইল import হয়নি",
                    "$failedCount file(s) could not be imported"
                )
            }
            if (first != null) {
                onFirstImported?.invoke(first!!)
            }
        }
    }

    suspend fun inspectUrisForDestinationMapping(uris: List<Uri>): List<ImportFileMappingItem> = withContext(Dispatchers.IO) {
        uris.map { uri ->
            val rawName = resolveUriDisplayName(uri) ?: "Document_${UUID.randomUUID().toString().take(6)}.pdf"
            val mime = app.contentResolver.getType(uri).orEmpty()
            val fmt = PdfDocumentEngine.detectImportFormat(app, uri, rawName, mime)
            val real = PdfDocumentEngine.resolveRealPath(app, uri)
            val defaultTarget = when {
                fmt == DetectedImportFormat.DOCX || fmt == DetectedImportFormat.DOC ||
                    fmt == DetectedImportFormat.PPTX || fmt == DetectedImportFormat.PPT ||
                    fmt == DetectedImportFormat.IMAGE -> ImportDestinationTarget.SAME_FOLDER_PDF
                !real.isNullOrBlank() || PdfDocumentEngine.canWriteToUri(app, uri) -> ImportDestinationTarget.ORIGINAL_LOCATION
                else -> ImportDestinationTarget.SYNC_SUBFOLDER
            }
            ImportFileMappingItem(
                uri = uri,
                displayName = rawName,
                detectedFormat = fmt,
                target = defaultTarget,
                resolvedRealPath = real
            )
        }
    }

    fun importPdfsWithDestinations(
        items: List<ImportFileMappingItem>,
        customSubfolderId: String?,
        onFirstImported: ((DocumentEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            var first: DocumentEntity? = null
            var failedCount = 0
            val total = items.size.coerceAtLeast(1)
            items.forEachIndexed { idx, item ->
                val targetFolderId = when (item.target) {
                    ImportDestinationTarget.SYNC_SUBFOLDER -> customSubfolderId ?: _currentFolderId.value
                    ImportDestinationTarget.ORIGINAL_LOCATION -> null
                    ImportDestinationTarget.SAME_FOLDER_PDF -> _currentFolderId.value
                }
                val originMode = when (item.target) {
                    ImportDestinationTarget.ORIGINAL_LOCATION -> DocumentOrigin.OPEN_WITH
                    ImportDestinationTarget.SAME_FOLDER_PDF -> if (!item.resolvedRealPath.isNullOrBlank()) DocumentOrigin.OPEN_WITH else DocumentOrigin.IMPORTED
                    ImportDestinationTarget.SYNC_SUBFOLDER -> DocumentOrigin.IMPORTED
                }
                var doc = copyUriToInternalDocument(
                    uri = item.uri,
                    originUri = item.uri.toString(),
                    folderId = targetFolderId,
                    deduplicate = false,
                    originType = originMode,
                    onConversionProgress = { pct ->
                        _mergeProgress.value = ((idx + pct) / total).coerceIn(0.02f, 0.99f)
                    }
                )
                if (doc != null && doc.isSecureLocked &&
                    item.target == ImportDestinationTarget.SAME_FOLDER_PDF
                ) {
                    // Encrypted doc: never write a plaintext sibling copy.
                    _statusBanner.value = msg(
                        "সিকিউর ফোল্ডারের ফাইল বাইরে কপি করা হয়নি",
                        "Secure-folder file was not copied outside"
                    )
                } else if (doc != null && item.target == ImportDestinationTarget.SAME_FOLDER_PDF) {
                    val stem = item.displayName.substringBeforeLast('.').ifBlank { "Document" }
                    val targetPdfName = if (item.displayName.endsWith(".pdf", true)) item.displayName else "$stem.pdf"
                    val written = PdfDocumentEngine.writeSiblingPdfToSameFolder(
                        context = app,
                        resolvedPathHint = item.resolvedRealPath ?: doc.resolvedPath,
                        originUriString = item.uri.toString(),
                        targetPdfName = targetPdfName,
                        pdfSourceFile = File(doc.filePath)
                    )
                    if (written != null) {
                        val updated = doc.copy(
                            // Sibling may have been renamed to avoid overwrite.
                            name = written.first?.let { File(it).name } ?: targetPdfName,
                            resolvedPath = written.first ?: doc.resolvedPath,
                            safDocumentUri = written.second ?: doc.safDocumentUri,
                            sourceFormat = "PDF",
                            openedDiskLastModified = PdfDocumentEngine.queryDiskLastModified(
                                app, written.first, doc.originUri, written.second
                            )
                        )
                        repository.updateDocument(updated)
                        doc = updated
                    }
                }
                if (doc != null && first == null) first = doc
                if (doc == null) failedCount++
            }
            _mergeProgress.value = null
            refreshStorageStats()
            if (failedCount > 0) {
                _statusBanner.value = msg(
                    "${failedCount}টি ফাইল import হয়নি",
                    "$failedCount file(s) could not be imported"
                )
            }
            if (first != null) {
                onFirstImported?.invoke(first!!)
            }
        }
    }

    private fun fastCopyStreamWithSha256(
        input: InputStream,
        output: OutputStream?,
        totalBytes: Long = -1L,
        onProgress: ((Float) -> Unit)? = null
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(65_536)
        var copied = 0L
        var lastEmitAt = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
            output?.write(buffer, 0, read)
            copied += read
            if (onProgress != null && totalBytes > 0L) {
                val now = android.os.SystemClock.uptimeMillis()
                if (now - lastEmitAt >= 60L) {
                    lastEmitAt = now
                    onProgress((copied.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.92f))
                }
            }
        }
        output?.flush()
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private suspend fun convertAnyUriToTempPdfFile(
        uri: Uri,
        onProgress: ((Float) -> Unit)? = null
    ): File? = withContext(Dispatchers.IO) {
        val rawName = resolveUriDisplayName(uri) ?: "import_${UUID.randomUUID()}.pdf"
        val mime = app.contentResolver.getType(uri) ?: ""
        val detectedFmt = PdfDocumentEngine.detectImportFormat(app, uri, rawName, mime)
        val expectedBytes = resolveUriSizeBytes(uri) ?: -1L
        val tmpFile = File.createTempFile("imp_src_", ".pdf", app.cacheDir)
        val ok = when {
            detectedFmt == DetectedImportFormat.SLATE || SlatePackageManager.isSlateUri(app, uri, rawName) -> {
                SlatePackageManager.importSlatePackageFromUri(
                    context = app,
                    slateUri = uri,
                    destPdfFile = tmpFile,
                    mediaDir = repository.mediaDir,
                    audioDir = repository.audioDir,
                    displayNameFallback = rawName
                ) != null
            }
            detectedFmt == DetectedImportFormat.PDF -> runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        fastCopyStreamWithSha256(input, output, expectedBytes, onProgress)
                    }
                } != null
            }.getOrDefault(false)
            detectedFmt == DetectedImportFormat.IMAGE -> PdfDocumentEngine.createPdfFromSingleImageUri(app, uri, tmpFile)
            detectedFmt == DetectedImportFormat.DOCX || detectedFmt == DetectedImportFormat.DOC ->
                PdfDocumentEngine.convertWordToPdf(app, uri, tmpFile, onProgress)
            detectedFmt == DetectedImportFormat.PPTX || detectedFmt == DetectedImportFormat.PPT ->
                PdfDocumentEngine.convertPptToPdf(app, uri, tmpFile, onProgress)
            else -> runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        fastCopyStreamWithSha256(input, output, expectedBytes, onProgress)
                    }
                } != null
            }.getOrDefault(false)
        }
        if (ok && tmpFile.exists() && tmpFile.length() > 0L && PdfDocumentEngine.getPageCount(tmpFile) > 0) {
            tmpFile
        } else {
            tmpFile.delete()
            null
        }
    }

    fun appendImportedUrisToDocument(
        uris: List<Uri>,
        targetDoc: DocumentEntity,
        insertPosition: Int,
        onDone: (DocumentEntity) -> Unit
    ) {
        viewModelScope.launch {
            if (targetDoc.isSecureLocked) {
                _statusBanner.value = msg(
                    "সিকিউর ফোল্ডারের ফাইলে সরাসরি পেজ যোগ করা যায় না",
                    "Cannot append pages directly to a secure-folder file"
                )
                return@launch
            }
            _mergeProgress.value = 0.08f
            val tempFiles = mutableListOf<File>()
            try {
                val total = uris.size.coerceAtLeast(1)
                val sources = uris.mapIndexedNotNull { idx, uri ->
                    val label = resolveUriDisplayName(uri) ?: "Imported.pdf"
                    convertAnyUriToTempPdfFile(uri) { pct ->
                        _mergeProgress.value = (0.05f + 0.55f * ((idx + pct) / total)).coerceIn(0.05f, 0.65f)
                    }?.also { tempFiles.add(it) }?.let { f ->
                        MergeInputSource(label = label, file = f)
                    }
                }
                if (sources.isEmpty()) {
                    _mergeProgress.value = null
                    _statusBanner.value = "Could not import selected file(s)"
                    return@launch
                }
                if (sources.size < uris.size) {
                    _statusBanner.value = msg(
                        "${uris.size - sources.size}টি ফাইল যোগ হয়নি",
                        "${uris.size - sources.size} file(s) could not be appended"
                    )
                }
                val targetFile = File(targetDoc.filePath)
                when (val res = PdfDocumentEngine.insertPdfPagesAt(
                    context = app,
                    targetFile = targetFile,
                    insertSources = sources,
                    insertPosition = insertPosition,
                    fitSameSize = false
                ) { pct -> _mergeProgress.value = (0.6f + 0.4f * (pct / 100f)).coerceIn(0.05f, 1f) }) {
                    is MergeOutcome.Success -> {
                        // Shift existing DB annotations past the inserted pages
                        // so they stay on their original pages.
                        val insertedCount = (res.totalPages - targetDoc.pageCount).coerceAtLeast(0)
                        val pos = insertPosition.coerceIn(0, targetDoc.pageCount)
                        repository.shiftAnnotationsForInsert(targetDoc.id, pos, insertedCount)
                        // Annotations embedded in the inserted pages live only
                        // in the file metadata; the editor reads the DB, so
                        // copy the inserted range in or they vanish on save.
                        if (insertedCount > 0) {
                            val embedded = PdfDocumentEngine.extractEmbeddedMetadata(targetFile)
                            val insertedAnns = embedded.annotations.filter {
                                it.pageIndex in pos until pos + insertedCount
                            }
                            if (insertedAnns.isNotEmpty()) {
                                val existing = repository.getPageAnnotations(targetDoc.id)
                                repository.savePageAnnotations(
                                    targetDoc.id,
                                    existing + insertedAnns.map {
                                        it.copy(id = UUID.randomUUID().toString())
                                    }
                                )
                            }
                        }
                        renderCache.invalidateFile(targetFile.absolutePath)
                        val newThumb = PdfDocumentEngine.generateAnnotatedThumbnail(
                            app, targetFile, renderCache, repository.getPageAnnotations(targetDoc.id),
                            File(repository.thumbsDir, "${targetDoc.id}.png")
                        ) ?: targetDoc.thumbPath
                        val updated = targetDoc.copy(
                            pageCount = res.totalPages,
                            sizeBytes = targetFile.length(),
                            thumbPath = newThumb,
                            lastSavedHash = PdfDocumentEngine.sha256Hex(targetFile),
                            updatedAt = System.currentTimeMillis()
                        )
                        repository.updateDocument(updated)
                        val finalDoc = mirrorDocIfWorkspaceLinked(updated)
                        refreshStorageStats()
                        _mergeProgress.value = null
                        onDone(finalDoc)
                    }
                    is MergeOutcome.PasswordRequired -> {
                        _mergeProgress.value = null
                        _statusBanner.value = "Password protected PDF cannot be appended directly: ${res.label}"
                    }
                    is MergeOutcome.Error -> {
                        _mergeProgress.value = null
                        _statusBanner.value = res.message
                    }
                }
            } finally {
                tempFiles.forEach { runCatching { it.delete() } }
            }
        }
    }

    fun mergeImportedUrisToSinglePdf(
        uris: List<Uri>,
        outputName: String,
        fitSameSize: Boolean,
        onDone: (DocumentEntity) -> Unit
    ) {
        viewModelScope.launch {
            _mergeProgress.value = 0.08f
            val tempFiles = mutableListOf<File>()
            try {
                val total = uris.size.coerceAtLeast(1)
                val sources = uris.mapIndexedNotNull { idx, uri ->
                    val label = resolveUriDisplayName(uri) ?: "Imported.pdf"
                    convertAnyUriToTempPdfFile(uri) { pct ->
                        _mergeProgress.value = (0.05f + 0.55f * ((idx + pct) / total)).coerceIn(0.05f, 0.65f)
                    }?.also { tempFiles.add(it) }?.let { f ->
                        MergeInputSource(label = label, file = f)
                    }
                }
                if (sources.isEmpty()) {
                    _mergeProgress.value = null
                    _statusBanner.value = "No valid files to merge"
                    return@launch
                }
                val id = UUID.randomUUID().toString()
                val desired = outputName.ifBlank { "Merged_Import.pdf" }.let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
                val existingNames = repository.getActiveDocsInFolderSnapshot(_currentFolderId.value).map { it.name }.toSet()
                val cleanName = PdfDocumentEngine.resolveNonCollidingName(desired, existingNames)
                val outFile = File(repository.documentsDir, "$id.pdf")
                when (val res = PdfDocumentEngine.mergePdfs(app, sources, outFile, fitSameSize) { _mergeProgress.value = (0.6f + 0.4f * it).coerceIn(0.05f, 1f) }) {
                    is MergeOutcome.Success -> {
                        val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                            app, outFile, renderCache, emptyList(), File(repository.thumbsDir, "$id.png")
                        )
                        val doc = DocumentEntity(
                            id = id,
                            name = cleanName,
                            folderId = _currentFolderId.value,
                            filePath = outFile.absolutePath,
                            thumbPath = thumbPath,
                            pageCount = res.totalPages,
                            sizeBytes = outFile.length(),
                            originType = DocumentOrigin.WORKSPACE.name,
                            canWriteBack = true,
                            lastSavedAt = System.currentTimeMillis(),
                            lastSavedHash = PdfDocumentEngine.sha256Hex(outFile)
                        )
                        repository.insertDocument(doc)
                        // Embedded annotations carried by mergePdfs.
                        val embedded = PdfDocumentEngine.extractEmbeddedMetadata(outFile)
                        if (embedded.annotations.isNotEmpty()) {
                            repository.savePageAnnotations(id, embedded.annotations)
                        }
                        val finalDoc = finalizeNewDoc(doc)
                        refreshStorageStats()
                        _mergeProgress.value = null
                        if (finalDoc != null) onDone(finalDoc)
                    }
                    is MergeOutcome.PasswordRequired -> {
                        _mergeProgress.value = null
                        outFile.delete()
                        _statusBanner.value = "Password required: ${res.label}"
                    }
                    is MergeOutcome.Error -> {
                        _mergeProgress.value = null
                        outFile.delete()
                        _statusBanner.value = res.message
                    }
                }
            } finally {
                tempFiles.forEach { runCatching { it.delete() } }
            }
        }
    }

    fun openExternalPdfUri(uri: Uri, onReady: (DocumentEntity) -> Unit) {
        viewModelScope.launch {
            val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            val rwTaken = runCatching {
                app.contentResolver.takePersistableUriPermission(uri, rwFlags)
                true
            }.getOrDefault(false)
            if (!rwTaken) {
                runCatching {
                    app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val doc = copyUriToInternalDocument(
                uri = uri,
                originUri = uri.toString(),
                folderId = null,
                deduplicate = true,
                originType = DocumentOrigin.OPEN_WITH,
                onConversionProgress = { pct ->
                    _mergeProgress.value = pct.coerceIn(0.02f, 0.99f)
                }
            )
            _mergeProgress.value = null
            if (doc != null) {
                onReady(doc)
            } else {
                _statusBanner.value = "Could not open or convert file."
            }
        }
    }

    private suspend fun copyUriToInternalDocument(
        uri: Uri,
        originUri: String?,
        folderId: String?,
        deduplicate: Boolean,
        originType: DocumentOrigin = DocumentOrigin.IMPORTED,
        onConversionProgress: ((Float) -> Unit)? = null
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val resolvedPath = PdfDocumentEngine.resolveRealPath(app, uri)
        val rawDisplayName = resolveUriDisplayName(uri) ?: "Document_${UUID.randomUUID().toString().take(6)}.pdf"
        val rawMime = app.contentResolver.getType(uri) ?: ""
        val detectedFmt = PdfDocumentEngine.detectImportFormat(app, uri, rawDisplayName, rawMime)

        // Proprietary .slate package received from another SLATE device
        if (detectedFmt == DetectedImportFormat.SLATE || SlatePackageManager.isSlateUri(app, uri, rawDisplayName)) {
            val id = UUID.randomUUID().toString()
            val outFile = File(repository.documentsDir, "$id.pdf")
            val imported = SlatePackageManager.importSlatePackageFromUri(
                context = app,
                slateUri = uri,
                destPdfFile = outFile,
                mediaDir = repository.mediaDir,
                audioDir = repository.audioDir,
                displayNameFallback = rawDisplayName
            ) ?: run {
                outFile.delete()
                return@withContext null
            }
            val baseDisplayName = SlatePackageManager.toDisplayPdfName(imported.displayName)
            val finalDisplayName = if (originType == DocumentOrigin.IMPORTED) {
                val existingNames = repository.getActiveDocsInFolderSnapshot(folderId).map { it.name }.toSet()
                PdfDocumentEngine.resolveNonCollidingName(baseDisplayName, existingNames)
            } else {
                baseDisplayName
            }
            PdfDocumentEngine.writeEmbeddedMetadata(
                file = outFile,
                payload = EmbeddedMetadataPayload(
                    version = 2,
                    annotations = imported.annotations,
                    pageBackgrounds = imported.pageBackgrounds,
                    pageLayout = imported.pageLayout
                )
            )
            val fileSize = outFile.length()
            val fileHash = PdfDocumentEngine.sha256Hex(outFile)
            val pageCount = PdfDocumentEngine.getPageCount(outFile).coerceAtLeast(imported.pageCount)
            val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                context = app,
                pdfFile = outFile,
                renderCache = renderCache,
                annotations = imported.annotations,
                outPngFile = File(repository.thumbsDir, "$id.png"),
                nightMode = false,
                page0Background = imported.pageBackgrounds[0]
            )
            var doc = DocumentEntity(
                id = id,
                name = finalDisplayName,
                folderId = folderId,
                filePath = outFile.absolutePath,
                originUri = null,
                safDocumentUri = null,
                sourceKey = null,
                resolvedPath = null,
                thumbPath = thumbPath,
                pageCount = pageCount,
                sizeBytes = fileSize,
                originType = DocumentOrigin.IMPORTED.name,
                mimeType = "application/pdf",
                canWriteBack = true,
                lastSavedAt = System.currentTimeMillis(),
                lastSavedHash = fileHash
            )
            repository.insertDocument(doc)
            if (imported.annotations.isNotEmpty()) {
                repository.savePageAnnotations(id, imported.annotations)
            }
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    PdfDocumentEngine.extractTextPerPage(outFile).forEach { (pIdx, txt) ->
                        if (txt.isNotBlank()) repository.saveOcrPageText(id, pIdx, txt)
                    }
                }
            }
            return@withContext finalizeNewDoc(doc)
        }

        val estimatedSize = resolveUriSizeBytes(uri) ?: (resolvedPath?.let { File(it).takeIf { f -> f.exists() }?.length() } ?: 0L)
        val sourceKey = PdfDocumentEngine.computeSourceKey(uri, resolvedPath, rawDisplayName, estimatedSize)
        val lowerName = rawDisplayName.lowercase(java.util.Locale.US)
        val hasPdfMagic = detectedFmt == DetectedImportFormat.PDF
        val detectedMime = rawMime.ifBlank {
            when (detectedFmt) {
                DetectedImportFormat.PDF -> "application/pdf"
                DetectedImportFormat.IMAGE -> when {
                    lowerName.endsWith(".png") -> "image/png"
                    lowerName.endsWith(".webp") -> "image/webp"
                    else -> "image/jpeg"
                }
                else -> "application/pdf"
            }
        }
        val isImageFile = detectedFmt == DetectedImportFormat.IMAGE
        val isWordFile = detectedFmt == DetectedImportFormat.DOCX || detectedFmt == DetectedImportFormat.DOC
        val isPptFile = detectedFmt == DetectedImportFormat.PPTX || detectedFmt == DetectedImportFormat.PPT
        val isOfficeFile = isWordFile || isPptFile
        val mime = when {
            hasPdfMagic -> "application/pdf"
            isImageFile && !detectedMime.startsWith("image/", ignoreCase = true) -> when {
                lowerName.endsWith(".png") -> "image/png"
                lowerName.endsWith(".webp") -> "image/webp"
                else -> "image/jpeg"
            }
            isOfficeFile -> "application/pdf"
            else -> detectedMime
        }
        val isOpenWith = originType == DocumentOrigin.OPEN_WITH
        val effectiveOriginUri = if (isOpenWith) originUri else null
        val matchedTreeUri = if (isOpenWith && !PdfDocumentEngine.canWriteToUri(app, uri)) {
            PdfDocumentEngine.findWritableTreeDocumentUri(app, rawDisplayName, resolvedPath)
        } else null
        val effectiveSafDocUri = if (isOpenWith) matchedTreeUri?.toString() else null
        val hasAllFilesAccess = isOpenWith && PdfDocumentEngine.hasManageAllFilesPermission() &&
            !resolvedPath.isNullOrBlank() &&
            File(resolvedPath).exists()
        val writable = if (!isOpenWith) {
            true
        } else {
            !isOfficeFile && (PdfDocumentEngine.canWriteToUri(app, uri) || matchedTreeUri != null || hasAllFilesAccess)
        }

        if (deduplicate && isOpenWith) {
            val quickMatch = repository.findExistingDocument(
                sourceKey = sourceKey,
                originUri = effectiveOriginUri,
                resolvedPath = resolvedPath,
                name = rawDisplayName,
                sizeBytes = -1L,
                pageCount = -1,
                allowMetaMatch = false
            )
            if (quickMatch != null && quickMatch.originType == DocumentOrigin.OPEN_WITH.name && File(quickMatch.filePath).exists()) {
                var targetDoc = quickMatch.copy(
                    lastOpenedAt = System.currentTimeMillis(),
                    originUri = effectiveOriginUri ?: quickMatch.originUri,
                    safDocumentUri = effectiveSafDocUri ?: quickMatch.safDocumentUri,
                    sourceKey = quickMatch.sourceKey ?: sourceKey,
                    resolvedPath = resolvedPath ?: quickMatch.resolvedPath,
                    mimeType = mime,
                    canWriteBack = writable || quickMatch.canWriteBack
                )
                // Verify whether the external PDF file changed on disk since last SLATE save (without redundant temp disk writes)
                if (!isImageFile && !isOfficeFile) {
                    val directFile = resolvedPath?.let { File(it) }?.takeIf { it.exists() && it.canRead() }
                    val savedAt = quickMatch.lastSavedAt
                    val extHash = when {
                        directFile != null &&
                            savedAt != null &&
                            directFile.length() == quickMatch.sizeBytes &&
                            directFile.lastModified() <= savedAt + 1500L &&
                            !quickMatch.lastSavedHash.isNullOrBlank() -> {
                            quickMatch.lastSavedHash
                        }
                        directFile != null -> {
                            directFile.inputStream().buffered(65_536).use { fastCopyStreamWithSha256(it, null) }
                        }
                        else -> runCatching {
                            app.contentResolver.openInputStream(uri)?.use { input ->
                                fastCopyStreamWithSha256(input, null, estimatedSize, onConversionProgress)
                            }
                        }.getOrNull().orEmpty()
                    }
                    if (extHash.isNotBlank() && extHash != quickMatch.lastSavedHash) {
                        val internalFile = File(quickMatch.filePath)
                        val copiedExt = runCatching {
                            if (directFile != null) {
                                directFile.inputStream().use { input ->
                                    FileOutputStream(internalFile).use { output ->
                                        fastCopyStreamWithSha256(input, output, estimatedSize, onConversionProgress)
                                    }
                                }
                                true
                            } else {
                                app.contentResolver.openInputStream(uri)?.use { input ->
                                    FileOutputStream(internalFile).use { output ->
                                        fastCopyStreamWithSha256(input, output, estimatedSize, onConversionProgress)
                                    }
                                } != null
                            }
                        }.getOrDefault(false)
                        if (copiedExt) {
                            renderCache.invalidateFile(internalFile.absolutePath)
                            val extMeta = PdfDocumentEngine.extractEmbeddedMetadata(internalFile)
                            if (extMeta.annotations.isNotEmpty()) {
                                repository.savePageAnnotations(quickMatch.id, extMeta.annotations)
                            }
                            val thumbAnns = extMeta.annotations.ifEmpty { repository.getPageAnnotations(quickMatch.id) }
                            val newThumb = PdfDocumentEngine.generateAnnotatedThumbnail(
                                app, internalFile, renderCache, thumbAnns, File(repository.thumbsDir, "${quickMatch.id}.png")
                            ) ?: quickMatch.thumbPath
                            targetDoc = targetDoc.copy(
                                thumbPath = newThumb,
                                pageCount = PdfDocumentEngine.getPageCount(internalFile),
                                sizeBytes = internalFile.length(),
                                lastSavedHash = extHash,
                                updatedAt = System.currentTimeMillis()
                            )
                        }
                    }
                }
                repository.updateDocument(targetDoc)
                return@withContext targetDoc
            }
        }

        val id = UUID.randomUUID().toString()
        val outFile = File(repository.documentsDir, "$id.pdf")
        var streamComputedHash: String? = null
        val prepared = when {
            hasPdfMagic -> runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        streamComputedHash = fastCopyStreamWithSha256(input, output, estimatedSize, onConversionProgress)
                    }
                } != null
            }.getOrDefault(false)
            isImageFile -> PdfDocumentEngine.createPdfFromSingleImageUri(app, uri, outFile)
            isWordFile -> PdfDocumentEngine.convertWordToPdf(app, uri, outFile, onConversionProgress)
            isPptFile -> PdfDocumentEngine.convertPptToPdf(app, uri, outFile, onConversionProgress)
            else -> runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        streamComputedHash = fastCopyStreamWithSha256(input, output, estimatedSize, onConversionProgress)
                    }
                } != null
            }.getOrDefault(false)
        }
        if (!prepared || !outFile.exists() || outFile.length() == 0L) {
            outFile.delete()
            return@withContext null
        }

        val fileSize = outFile.length()
        val pageCount = PdfDocumentEngine.getPageCount(outFile)
        if (!isImageFile && pageCount <= 0) {
            outFile.delete()
            return@withContext null
        }
        val fileHash = streamComputedHash ?: PdfDocumentEngine.sha256Hex(outFile)

        if (deduplicate && isOpenWith) {
            val metaMatch = repository.findExistingDocument(
                sourceKey = sourceKey,
                originUri = effectiveOriginUri,
                resolvedPath = resolvedPath,
                name = rawDisplayName,
                sizeBytes = fileSize,
                pageCount = pageCount,
                allowMetaMatch = true
            )
            // Name+size+pages alone can collide for different files: only
            // dedup when the content hash also matches.
            val metaHashMatches = metaMatch != null && runCatching {
                PdfDocumentEngine.sha256Hex(File(metaMatch.filePath)) == fileHash
            }.getOrDefault(false)
            if (metaMatch != null && metaHashMatches &&
                metaMatch.originType == DocumentOrigin.OPEN_WITH.name && File(metaMatch.filePath).exists()
            ) {
                outFile.delete()
                val updated = metaMatch.copy(
                    lastOpenedAt = System.currentTimeMillis(),
                    originUri = effectiveOriginUri ?: metaMatch.originUri,
                    safDocumentUri = effectiveSafDocUri ?: metaMatch.safDocumentUri,
                    sourceKey = metaMatch.sourceKey ?: sourceKey,
                    resolvedPath = resolvedPath ?: metaMatch.resolvedPath,
                    mimeType = mime,
                    canWriteBack = writable || metaMatch.canWriteBack
                )
                repository.updateDocument(updated)
                return@withContext updated
            }
        }

        val normalizedDisplayName = if (isOfficeFile) {
            val stem = rawDisplayName.substringBeforeLast('.').ifBlank { "Document" }
            "$stem.pdf"
        } else {
            rawDisplayName
        }
        val finalDisplayName = if (!isOpenWith) {
            val existingNames = repository.getActiveDocsInFolderSnapshot(folderId).map { it.name }.toSet()
            PdfDocumentEngine.resolveNonCollidingName(normalizedDisplayName, existingNames)
        } else {
            normalizedDisplayName
        }

        val embeddedMeta = PdfDocumentEngine.extractEmbeddedMetadata(outFile)
        val embeddedAnns = embeddedMeta.annotations
        val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
            app, outFile, renderCache, embeddedAnns, File(repository.thumbsDir, "$id.png"),
            nightMode = false, page0Background = embeddedMeta.pageBackgrounds[0]
        )
        val sourceFormatStr = when {
            isWordFile -> "DOCX"
            isPptFile -> "PPTX"
            isImageFile -> "IMAGE"
            else -> "PDF"
        }
        val verifiedExternalPath = resolvedPath?.takeIf { File(it).exists() }
        val diskLastMod = PdfDocumentEngine.queryDiskLastModified(
            context = app,
            resolvedPathHint = verifiedExternalPath,
            originUriString = originUri ?: effectiveOriginUri,
            safDocumentUriString = effectiveSafDocUri
        )
        var doc = DocumentEntity(
            id = id,
            name = finalDisplayName,
            folderId = folderId,
            filePath = outFile.absolutePath,
            originUri = originUri ?: effectiveOriginUri,
            safDocumentUri = effectiveSafDocUri,
            sourceKey = if (isOpenWith) sourceKey else null,
            resolvedPath = verifiedExternalPath,
            thumbPath = thumbPath,
            pageCount = pageCount,
            sizeBytes = fileSize,
            originType = originType.name,
            mimeType = mime,
            canWriteBack = writable || isOfficeFile || isImageFile,
            sourceFormat = sourceFormatStr,
            openedDiskLastModified = diskLastMod,
            lastSavedAt = System.currentTimeMillis(),
            lastSavedHash = fileHash
        )
        repository.insertDocument(doc)
        if (embeddedAnns.isNotEmpty()) {
            repository.savePageAnnotations(id, embeddedAnns)
        }
        if (!isImageFile) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    PdfDocumentEngine.extractTextPerPage(outFile).forEach { (pIdx, txt) ->
                        if (txt.isNotBlank()) repository.saveOcrPageText(id, pIdx, txt)
                    }
                }
            }
        }
        if (isOpenWith) {
            // External file opened in place; secure-folder routing does not
            // apply (folderId is null for open-with).
            doc
        } else {
            finalizeNewDoc(doc)
        }
    }

    fun createPdfFromImageUris(uris: List<Uri>, title: String, onCreated: (DocumentEntity) -> Unit) {
        viewModelScope.launch {
            _mergeProgress.value = 0.05f
            try {
                val id = UUID.randomUUID().toString()
                val desired = title.ifBlank { "Images Note" }.let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
                val existingNames = repository.getActiveDocsInFolderSnapshot(_currentFolderId.value).map { it.name }.toSet()
                val name = PdfDocumentEngine.resolveNonCollidingName(desired, existingNames)
                val outFile = File(repository.documentsDir, "$id.pdf")
                if (PdfDocumentEngine.createPdfFromImageUris(app, uris, outFile) { _mergeProgress.value = it }) {
                    val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                        app, outFile, renderCache, emptyList(), File(repository.thumbsDir, "$id.png")
                    )
                    val doc = DocumentEntity(
                        id = id,
                        name = name,
                        folderId = _currentFolderId.value,
                        filePath = outFile.absolutePath,
                        thumbPath = thumbPath,
                        pageCount = PdfDocumentEngine.getPageCount(outFile),
                        sizeBytes = outFile.length(),
                        originType = DocumentOrigin.WORKSPACE.name,
                        canWriteBack = true,
                        lastSavedAt = System.currentTimeMillis(),
                        lastSavedHash = PdfDocumentEngine.sha256Hex(outFile)
                    )
                    repository.insertDocument(doc)
                    val finalDoc = finalizeNewDoc(doc)
                    refreshStorageStats()
                    if (finalDoc != null) onCreated(finalDoc)
                } else {
                    outFile.delete()
                    _statusBanner.value = msg("PDF তৈরি হয়নি", "Could not create PDF")
                }
            } finally {
                _mergeProgress.value = null
            }
        }
    }

    fun createPdfFromScannedBitmaps(bitmaps: List<Bitmap>, title: String, onCreated: (DocumentEntity) -> Unit) {
        viewModelScope.launch {
            _mergeProgress.value = 0.1f
            try {
                val id = UUID.randomUUID().toString()
                val desired = title.ifBlank { "Scan_${System.currentTimeMillis() % 10000}" }.let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
                val existingNames = repository.getActiveDocsInFolderSnapshot(_currentFolderId.value).map { it.name }.toSet()
                val name = PdfDocumentEngine.resolveNonCollidingName(desired, existingNames)
                val outFile = File(repository.documentsDir, "$id.pdf")
                if (PdfDocumentEngine.createPdfFromBitmaps(bitmaps, outFile)) {
                    _mergeProgress.value = 0.85f
                    val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                        app, outFile, renderCache, emptyList(), File(repository.thumbsDir, "$id.png")
                    )
                    val doc = DocumentEntity(
                        id = id,
                        name = name,
                        folderId = _currentFolderId.value,
                        filePath = outFile.absolutePath,
                        thumbPath = thumbPath,
                        pageCount = PdfDocumentEngine.getPageCount(outFile),
                        sizeBytes = outFile.length(),
                        originType = DocumentOrigin.WORKSPACE.name,
                        canWriteBack = true,
                        lastSavedAt = System.currentTimeMillis(),
                        lastSavedHash = PdfDocumentEngine.sha256Hex(outFile)
                    )
                    repository.insertDocument(doc)
                    val finalDoc = finalizeNewDoc(doc)
                    refreshStorageStats()
                    if (finalDoc != null) onCreated(finalDoc)
                } else {
                    outFile.delete()
                    _statusBanner.value = msg("PDF তৈরি হয়নি", "Could not create PDF")
                }
            } finally {
                _mergeProgress.value = null
            }
        }
    }

    fun mergeDocuments(
        sources: List<MergeInputSource>,
        outputName: String,
        targetFolderId: String?,
        fitSameSize: Boolean,
        onSuccess: (DocumentEntity) -> Unit,
        onPasswordNeeded: (Int, String) -> Unit
    ) {
        viewModelScope.launch {
            if (sources.any { it.file?.name?.endsWith(".enc", true) == true }) {
                _statusBanner.value = msg(
                    "সিকিউর ফোল্ডারের ফাইল merge করা যায় না",
                    "Secure-folder files cannot be merged"
                )
                return@launch
            }
            _mergeProgress.value = 0.05f
            val id = UUID.randomUUID().toString()
            val desired = PdfDocumentEngine.sanitizeFileName(outputName.ifBlank { "Merged.pdf" }).let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
            val existingNames = repository.getActiveDocsInFolderSnapshot(targetFolderId).map { it.name }.toSet()
            val cleanName = PdfDocumentEngine.resolveNonCollidingName(desired, existingNames)
            val outFile = File(repository.documentsDir, "$id.pdf")
            when (val res = PdfDocumentEngine.mergePdfs(app, sources, outFile, fitSameSize) { _mergeProgress.value = it }) {
                is MergeOutcome.Success -> {
                    val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                        app, outFile, renderCache, emptyList(), File(repository.thumbsDir, "$id.png")
                    )
                    val doc = DocumentEntity(
                        id = id,
                        name = cleanName,
                        folderId = targetFolderId,
                        filePath = outFile.absolutePath,
                        thumbPath = thumbPath,
                        pageCount = res.totalPages,
                        sizeBytes = outFile.length(),
                        originType = DocumentOrigin.WORKSPACE.name,
                        canWriteBack = true,
                        lastSavedAt = System.currentTimeMillis(),
                        lastSavedHash = PdfDocumentEngine.sha256Hex(outFile)
                    )
                    repository.insertDocument(doc)
                    // Carry DB annotations of the source documents, offset by
                    // cumulative page counts (embedded ones already remapped
                    // inside the file by mergePdfs).
                    val allDocs = repository.getAllActiveDocsSnapshot()
                    val carried = mutableListOf<com.example.model.PageAnnotation>()
                    var offset = 0
                    // Identify skipped sources by index, not label: two
                    // sources can share a label.
                    for ((srcIdx, src) in sources.withIndex()) {
                        val srcDoc = allDocs.find { it.filePath == src.file?.absolutePath }
                        val srcPages = src.file?.let { PdfDocumentEngine.getPageCount(it) } ?: 0
                        val wasSkipped = srcIdx in res.skippedIndices
                        // Page-range sources contribute only the selected
                        // pages: annotations outside the range must not be
                        // carried, and the offset advances by the selected
                        // count, not the whole document.
                        val selectedPages = if (src.pageRangeText.isBlank()) {
                            (0 until srcPages).toList()
                        } else {
                            PdfDocumentEngine.parsePageRanges(src.pageRangeText, srcPages)
                        }
                        if (srcDoc != null && !wasSkipped) {
                            repository.getPageAnnotations(srcDoc.id).forEach { ann ->
                                val posInSelection = selectedPages.indexOf(ann.pageIndex)
                                if (posInSelection >= 0) {
                                    carried.add(
                                        ann.copy(
                                            id = UUID.randomUUID().toString(),
                                            pageIndex = offset + posInSelection
                                        )
                                    )
                                }
                            }
                        }
                        if (!wasSkipped) offset += selectedPages.size
                    }
                    if (carried.isNotEmpty()) repository.savePageAnnotations(id, carried)
                    val finalDoc = finalizeNewDoc(doc)
                    _mergeProgress.value = null
                    refreshStorageStats()
                    if (res.skippedFiles.isNotEmpty()) {
                        _statusBanner.value = "Skipped corrupt: ${res.skippedFiles.joinToString()}"
                    }
                    if (finalDoc != null) onSuccess(finalDoc)
                }
                is MergeOutcome.PasswordRequired -> {
                    _mergeProgress.value = null
                    outFile.delete()
                    onPasswordNeeded(res.sourceIndex, res.label)
                }
                is MergeOutcome.Error -> {
                    _mergeProgress.value = null
                    outFile.delete()
                    _statusBanner.value = res.message
                }
            }
        }
    }

    fun splitDocument(doc: DocumentEntity, rangeText: String?, everyN: Int?) {
        viewModelScope.launch {
            if (doc.isSecureLocked) {
                _statusBanner.value = msg(
                    "সিকিউর ফোল্ডারের ফাইল split করা যায় না",
                    "Secure-folder files cannot be split"
                )
                return@launch
            }
            if (rangeText.isNullOrBlank() && (everyN == null || everyN <= 0)) {
                _statusBanner.value = msg("সঠিক page range দিন", "Enter a valid page range")
                return@launch
            }
            _mergeProgress.value = 0.08f
            try {
                val fresh = repository.getDocumentById(doc.id) ?: doc
                val base = PdfDocumentEngine.sanitizeFileName(
                    fresh.name.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), ""), "Document"
                )
                val existingNames = repository.getActiveDocsInFolderSnapshot(fresh.folderId)
                    .map { it.name }.toMutableSet()
                val sourceAnns = repository.getPageAnnotations(fresh.id)
                suspend fun registerSplitPart(
                    out: File,
                    desiredName: String,
                    pageIndices: List<Int>
                ): Boolean {
                    val id = UUID.randomUUID().toString()
                    val dest = File(repository.documentsDir, "$id.pdf")
                    val moved = out.renameTo(dest) || runCatching {
                        out.copyTo(dest, overwrite = false); out.delete(); true
                    }.getOrDefault(false)
                    if (!moved || !dest.exists() || PdfDocumentEngine.getPageCount(dest) <= 0) {
                        dest.delete()
                        return false
                    }
                    val safeName = PdfDocumentEngine.resolveNonCollidingName(desiredName, existingNames)
                    existingNames.add(safeName)
                    val partAnns = sourceAnns
                        .filter { it.pageIndex in pageIndices }
                        .map {
                            it.copy(
                                id = UUID.randomUUID().toString(),
                                pageIndex = pageIndices.indexOf(it.pageIndex)
                            )
                        }
                    val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                        app, dest, renderCache, partAnns, File(repository.thumbsDir, "$id.png")
                    )
                    val created = DocumentEntity(
                        id = id,
                        name = safeName,
                        folderId = fresh.folderId,
                        filePath = dest.absolutePath,
                        thumbPath = thumbPath,
                        pageCount = PdfDocumentEngine.getPageCount(dest),
                        sizeBytes = dest.length(),
                        originType = DocumentOrigin.WORKSPACE.name,
                        canWriteBack = true,
                        lastSavedAt = System.currentTimeMillis(),
                        lastSavedHash = PdfDocumentEngine.sha256Hex(dest)
                    )
                    repository.insertDocument(created)
                    if (partAnns.isNotEmpty()) repository.savePageAnnotations(id, partAnns)
                    return finalizeNewDoc(created) != null
                }
                var anySuccess = false
                if (!rangeText.isNullOrBlank()) {
                    val indices = PdfDocumentEngine.parsePageRanges(rangeText, fresh.pageCount)
                    val tmp = File(repository.documentsDir, "split_${UUID.randomUUID()}.pdf")
                    if (indices.isNotEmpty() &&
                        PdfDocumentEngine.splitPdfByRange(File(fresh.filePath), rangeText, tmp)
                    ) {
                        _mergeProgress.value = 0.8f
                        anySuccess = registerSplitPart(tmp, "${base}_split.pdf", indices)
                    } else {
                        tmp.delete()
                    }
                } else if (everyN != null && everyN > 0) {
                    val files = PdfDocumentEngine.splitPdfByEveryN(
                        File(fresh.filePath), everyN, repository.documentsDir, base
                    )
                    files.forEachIndexed { idx, f ->
                        val start = idx * everyN
                        val indices = (start until minOf(start + everyN, fresh.pageCount)).toList()
                        if (registerSplitPart(f, "${base}_part${idx + 1}.pdf", indices)) {
                            anySuccess = true
                        }
                        _mergeProgress.value = 0.2f + 0.78f * ((idx + 1f) / files.size.coerceAtLeast(1))
                    }
                }
                if (!anySuccess) {
                    _statusBanner.value = msg("Split হয়নি — range যাচাই করুন", "Split failed — check the range")
                }
                refreshStorageStats()
            } finally {
                _mergeProgress.value = null
            }
        }
    }

    fun renameDocument(doc: DocumentEntity, newName: String) {
        val cleanBase = PdfDocumentEngine.sanitizeFileName(newName, "")
        if (cleanBase.isBlank()) {
            _statusBanner.value = msg("ফাইলের নাম দিন", "Enter a file name")
            return
        }
        val desired = if (cleanBase.endsWith(".pdf", true)) cleanBase else "$cleanBase.pdf"
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: return@launch
            val siblingNames = repository.getActiveDocsInFolderSnapshot(fresh.folderId)
                .filter { it.id != fresh.id }
                .map { it.name }
                .toSet()
            val clean = PdfDocumentEngine.resolveNonCollidingName(desired, siblingNames)
            val updated = fresh.copy(name = clean, updatedAt = System.currentTimeMillis())
            repository.updateDocument(updated)
            if (fresh.originType != DocumentOrigin.OPEN_WITH.name && !fresh.isSecureLocked) {
                WorkspaceSyncManager.renameSafDocument(app, updated, clean, repository)
            }
        }
    }

    fun toggleFavorite(doc: DocumentEntity) {
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: return@launch
            repository.setFavorite(fresh.id, !fresh.isFavorite)
        }
    }

    fun moveDocument(doc: DocumentEntity, targetFolderId: String?) {
        if (doc.folderId == targetFolderId) return
        viewModelScope.launch {
            val freshDoc = repository.getDocumentById(doc.id) ?: return@launch
            val targetSecure = findOwningSecureFolder(targetFolderId)
            val sourceSecure = findOwningSecureFolder(freshDoc.folderId)
            // Moving INTO a secure folder encrypts; moving OUT decrypts.
            // Either needs that folder unlocked — never leave plaintext
            // inside, or ciphertext outside, by accident.
            if (targetSecure != null && !freshDoc.isSecureLocked &&
                !repository.isSecureFolderUnlocked(targetSecure.id)
            ) {
                _statusBanner.value = msg(
                    "আগে সিকিউর ফোল্ডার আনলক করুন",
                    "Unlock the secure folder first"
                )
                return@launch
            }
            if (freshDoc.isSecureLocked && targetSecure != null &&
                sourceSecure?.id != targetSecure.id
            ) {
                // The ciphertext is wrapped with the SOURCE folder's key.
                // Dropping it into another secure folder would strand it
                // when the source lock is later removed (key record gone).
                _statusBanner.value = msg(
                    "আগে সিকিউর ফোল্ডার থেকে বের করে তারপর সরান",
                    "Move it out of the secure folder first, then move it in"
                )
                return@launch
            }
            if (freshDoc.isSecureLocked && targetSecure == null) {
                val owner = sourceSecure
                if (owner == null || !repository.isSecureFolderUnlocked(owner.id)) {
                    _statusBanner.value = msg(
                        "আগে সিকিউর ফোল্ডার আনলক করুন",
                        "Unlock the secure folder first"
                    )
                    return@launch
                }
                val s0 = settingsRepository.settingsFlow.first()
                val plain = repository.decryptSecureDocToPlain(freshDoc, owner.id, s0.workspaceTreeUri)
                if (plain == null) {
                    _statusBanner.value = msg("ডিক্রিপশন ব্যর্থ হয়েছে", "Decryption failed")
                    return@launch
                }
                moveDocument(plain, targetFolderId)
                return@launch
            }
            val doc = freshDoc
            val oldFolderId = doc.folderId
            val siblingNames = repository.getActiveDocsInFolderSnapshot(targetFolderId)
                .filter { it.id != doc.id }
                .map { it.name }
                .toSet()
            val cleanName = PdfDocumentEngine.resolveNonCollidingName(doc.name, siblingNames)
            val updated = doc.copy(
                folderId = targetFolderId,
                name = cleanName,
                updatedAt = System.currentTimeMillis()
            )
            repository.updateDocument(updated)
            if (targetSecure != null && !updated.isSecureLocked) {
                // Encrypt in place and drop any synced plaintext copy.
                if (doc.originType != DocumentOrigin.OPEN_WITH.name) {
                    WorkspaceSyncManager.deleteSafDocument(app, doc)
                    repository.clearDocumentSafLink(doc.id)
                }
                finalizeNewDoc(updated)
                refreshStorageStats()
                return@launch
            }
            if (doc.originType != DocumentOrigin.OPEN_WITH.name && !doc.isSecureLocked) {
                val s = settingsRepository.settingsFlow.first()
                if (!s.workspaceTreeUri.isNullOrBlank()) {
                    if (cleanName != doc.name && !doc.safDocumentUri.isNullOrBlank()) {
                        val renamed = WorkspaceSyncManager.renameSafDocument(app, updated, cleanName, repository)
                        WorkspaceSyncManager.moveSafDocument(app, s.workspaceTreeUri, renamed, oldFolderId, targetFolderId, repository)
                    } else {
                        WorkspaceSyncManager.moveSafDocument(app, s.workspaceTreeUri, updated, oldFolderId, targetFolderId, repository)
                    }
                }
            }
        }
    }

    fun duplicateDocument(doc: DocumentEntity) {
        if (doc.isSecureLocked) {
            _statusBanner.value = msg(
                "সিকিউর ফোল্ডারের ফাইল কপি করা যায় না",
                "Secure-folder files cannot be copied"
            )
            return
        }
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: return@launch
            val newDoc = repository.duplicateDocument(fresh)
            mirrorDocIfWorkspaceLinked(newDoc)
            refreshStorageStats()
        }
    }

    fun softDeleteDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            when (val res = repository.moveDocumentToAppTrash(doc.id, s.recycleBinDays, s.workspaceTreeUri)) {
                is TrashActionOutcome.InsufficientSpace -> {
                    _statusBanner.value = activeStrings().insufficientSpaceTrash
                }
                is TrashActionOutcome.Error -> {
                    _statusBanner.value = res.message
                }
                is TrashActionOutcome.Success -> {
                    if (doc.originType != DocumentOrigin.OPEN_WITH.name) {
                        WorkspaceSyncManager.deleteSafDocument(app, doc)
                        repository.clearDocumentSafLink(doc.id)
                    }
                    closeEditorTab(doc.id)
                    refreshStorageStats()
                    _statusBanner.value = msg("রিসাইকেল বিনে পাঠানো হয়েছে", "Moved to recycle bin")
                }
            }
        }
    }

    fun restoreDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            val restored = repository.restoreDocument(doc.id)
            if (restored != null) {
                if (!restored.isSecureLocked) mirrorDocIfWorkspaceLinked(restored)
                refreshStorageStats()
                _statusBanner.value = msg("ফিরিয়ে আনা হয়েছে", "Restored")
            } else {
                _statusBanner.value = msg("ফিরিয়ে আনা যায়নি", "Could not restore")
            }
        }
    }

    fun restoreTrashEntry(entry: TrashEntryEntity) {
        viewModelScope.launch {
            when (val res = repository.restoreTrashEntry(entry.trashId)) {
                is TrashActionOutcome.InsufficientSpace -> {
                    _statusBanner.value = activeStrings().insufficientSpaceTrash
                }
                is TrashActionOutcome.Error -> {
                    _statusBanner.value = res.message
                }
                is TrashActionOutcome.Success -> {
                    val s = settingsRepository.settingsFlow.first()
                    if (!s.workspaceTreeUri.isNullOrBlank()) {
                        performWorkspaceSync(silent = true)
                    }
                    refreshStorageStats()
                }
            }
        }
    }

    fun permanentlyDeleteTrashEntry(entry: TrashEntryEntity) {
        viewModelScope.launch {
            repository.permanentlyDeleteTrashEntry(entry.trashId)
            refreshStorageStats()
        }
    }

    fun hardDeleteDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.hardDeleteDocument(doc)
            refreshStorageStats()
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            repository.emptyRecycleBin()
            refreshStorageStats()
        }
    }

    fun compressDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: return@launch
            if (fresh.isSecureLocked) {
                _statusBanner.value = msg("সিকিউর ফাইল compress করা যায় না", "Secure files cannot be compressed")
                return@launch
            }
            _mergeProgress.value = 0.05f
            try {
                val file = File(fresh.filePath)
                val ok = PdfDocumentEngine.compressPdf(app, file, renderCache, onProgress = { _mergeProgress.value = it })
                if (ok) {
                    renderCache.invalidateFile(file.absolutePath)
                    val updated = fresh.copy(
                        sizeBytes = file.length(),
                        lastSavedHash = PdfDocumentEngine.sha256Hex(file),
                        updatedAt = System.currentTimeMillis()
                    )
                    repository.updateDocument(updated)
                    mirrorDocIfWorkspaceLinked(updated)
                    refreshStorageStats()
                    _statusBanner.value = msg("Compress হয়েছে", "Compressed")
                } else {
                    _statusBanner.value = msg(
                        "Compress হয়নি — ফাইল আগের মতোই আছে",
                        "Compression did not shrink the file; original kept"
                    )
                }
            } finally {
                _mergeProgress.value = null
            }
        }
    }

    fun protectDocument(doc: DocumentEntity, password: String) {
        if (password.length < 4) {
            _statusBanner.value = msg("পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে", "Password must be at least 4 characters")
            return
        }
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: return@launch
            if (fresh.isSecureLocked) {
                _statusBanner.value = msg("সিকিউর ফাইলে আলাদা পাসওয়ার্ড লাগবে না", "Secure files do not need a separate password")
                return@launch
            }
            val file = File(fresh.filePath)
            val ok = PdfDocumentEngine.protectPdfWithPassword(file, password)
            if (ok) {
                val updated = fresh.copy(
                    sizeBytes = file.length(),
                    lastSavedHash = PdfDocumentEngine.sha256Hex(file),
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateDocument(updated)
                mirrorDocIfWorkspaceLinked(updated)
                _statusBanner.value = msg("পাসওয়ার্ড দেওয়া হয়েছে", "PDF protected")
            } else {
                _statusBanner.value = msg("পাসওয়ার্ড দেওয়া যায়নি", "Failed to protect PDF")
            }
        }
    }

    fun unlockDocument(doc: DocumentEntity, password: String) {
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: return@launch
            val file = File(fresh.filePath)
            val ok = PdfDocumentEngine.unlockPdfWithPassword(file, password)
            if (ok) {
                val updated = fresh.copy(
                    sizeBytes = file.length(),
                    lastSavedHash = PdfDocumentEngine.sha256Hex(file),
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateDocument(updated)
                mirrorDocIfWorkspaceLinked(updated)
                _statusBanner.value = msg("পাসওয়ার্ড সরানো হয়েছে", "Password removed")
            } else {
                _statusBanner.value = msg("ভুল পাসওয়ার্ড", "Incorrect password")
            }
        }
    }

    fun updateNotesAndTags(doc: DocumentEntity, notes: String, newTagName: String?, newTagColor: String) {
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: return@launch
            repository.updateDocument(fresh.copy(notes = notes.take(2000), updatedAt = System.currentTimeMillis()))
            if (!newTagName.isNullOrBlank()) {
                repository.createOrAttachTag(doc.id, newTagName, newTagColor)
            }
        }
    }

    fun attachTag(docId: String, tagId: String) {
        viewModelScope.launch { repository.attachExistingTag(docId, tagId) }
    }

    fun removeTag(docId: String, tagId: String) {
        viewModelScope.launch { repository.removeTagFromDoc(docId, tagId) }
    }

    fun scheduleReminder(doc: DocumentEntity, delayMinutes: Long) {
        val safeDelay = delayMinutes.coerceIn(1L, 60L * 24L * 30L)
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: return@launch
            val targetTime = System.currentTimeMillis() + safeDelay * 60_000L
            repository.updateDocument(fresh.copy(reminderAt = targetTime))
            BackupAndReminderManager.scheduleDocumentReminder(app, fresh.id, fresh.name, safeDelay)
            _statusBanner.value = msg("রিমাইন্ডার দেওয়া হয়েছে", "Reminder set")
        }
    }

    fun findDuplicates(onResult: (List<List<DocumentEntity>>) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { repository.findPotentialDuplicates() }.getOrDefault(emptyList()))
        }
    }

    fun runGlobalSearch(query: String) {
        searchJob?.cancel()
        val seq = ++searchSeq
        // Never show the previous query's hits under the new query.
        _searchResults.value = emptyList()
        if (query.isBlank()) {
            _searchInFlight.value = false
            return
        }
        _searchInFlight.value = true
        searchJob = viewModelScope.launch {
            try {
                val lockedIds = effectiveLockedFolderIds(
                    repository.getAllFoldersSnapshot(), _sessionUnlockedFolderIds.value
                )
                val results = repository.globalSearch(query)
                    .filter { it.document.folderId !in lockedIds && !it.document.isSecureLocked }
                // A slower earlier query must not overwrite a newer one.
                if (seq == searchSeq) _searchResults.value = results
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (seq == searchSeq) _searchResults.value = emptyList()
            } finally {
                if (seq == searchSeq) _searchInFlight.value = false
            }
        }
    }

    fun reviewFlashcard(card: FlashcardEntity, known: Boolean) {
        viewModelScope.launch {
            val next = if (known) System.currentTimeMillis() + 3L * 24 * 3600_000L else System.currentTimeMillis() + 3600_000L
            repository.updateFlashcard(card.copy(status = if (known) "KNOWN" else "UNKNOWN", nextReviewAt = next))
        }
    }

    fun addFlashcard(docId: String, pageIndex: Int, q: String, a: String) {
        viewModelScope.launch { repository.saveFlashcard(docId, pageIndex, q, a) }
    }

    fun deleteFlashcard(id: String) {
        viewModelScope.launch { repository.deleteFlashcard(id) }
    }

    fun exportBackupZip(uri: Uri) {
        if (_isCloudBusy.value) return
        viewModelScope.launch {
            _isCloudBusy.value = true
            try {
                val ok = BackupAndReminderManager.exportFullBackupZip(app, uri)
                _statusBanner.value = if (ok) {
                    msg("ব্যাকআপ export হয়েছে — ZIP-টি সংবেদনশীল, নিরাপদে রাখুন",
                        "Backup exported — the ZIP is sensitive, keep it safe")
                } else msg("ব্যাকআপ export হয়নি", "Backup export failed")
            } finally {
                _isCloudBusy.value = false
            }
        }
    }

    fun restoreBackupZip(uri: Uri) {
        if (_isCloudBusy.value) return
        viewModelScope.launch {
            _isCloudBusy.value = true
            try {
                val ok = BackupAndReminderManager.importBackupZip(app, uri)
                _statusBanner.value = if (ok) {
                    msg("ব্যাকআপ ফিরিয়ে আনা হয়েছে", "Backup restored")
                } else msg("Restore হয়নি", "Restore failed")
                refreshStorageStats()
            } finally {
                _isCloudBusy.value = false
            }
        }
    }

    private fun activeStrings(): AppStrings =
        if (settings.value.language == AppLanguage.BANGLA) BanglaStrings else EnglishStrings

    // Settings & Theme Store mutations
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun selectSlateTheme(id: String) = viewModelScope.launch {
        settingsRepository.selectSlateTheme(id)
        _statusBanner.value = activeStrings().themePaletteAppliedMsg
    }
    fun setIconPack(pack: SlateIconPack) = viewModelScope.launch { settingsRepository.setIconPack(pack) }
    fun setToolIconStyle(style: SlateToolIconStyle) = viewModelScope.launch { settingsRepository.setToolIconStyle(style) }
    fun setUiFont(font: SlateUiFont) = viewModelScope.launch { settingsRepository.setUiFont(font) }
    fun setSurfaceStyle(style: SlateSurfaceStyle) = viewModelScope.launch { settingsRepository.setSurfaceStyle(style) }
    fun setBgPattern(pattern: SlateBgPattern) = viewModelScope.launch { settingsRepository.setBgPattern(pattern) }
    fun setDockStyle(style: SlateDockStyle) = viewModelScope.launch { settingsRepository.setDockStyle(style) }
    fun setSoundHapticProfile(profile: SlateSoundHapticProfile) = viewModelScope.launch { settingsRepository.setSoundHapticProfile(profile) }
    fun setLauncherIconStyle(style: SlateLauncherIconStyle) = viewModelScope.launch {
        val st = activeStrings()
        settingsRepository.setLauncherIconStyle(style)
        val ok = LauncherIconManager.apply(app, style)
        _statusBanner.value = if (ok) {
            st.themeLauncherChangedMsg(style.localizedLabel(st))
        } else {
            st.themeLauncherFailedMsg
        }
    }
    fun setCornerRadiusScale(scale: Float) = viewModelScope.launch { settingsRepository.setCornerRadiusScale(scale) }
    fun setGlassOpacity(opacity: Float) = viewModelScope.launch { settingsRepository.setGlassOpacity(opacity) }
    fun setButtonStyle(style: com.example.data.preferences.SlateButtonStyle) = viewModelScope.launch { settingsRepository.setButtonStyle(style) }
    fun setButtonShape(shape: com.example.data.preferences.SlateButtonShape) = viewModelScope.launch { settingsRepository.setButtonShape(shape) }
    fun setBorderStyle(style: com.example.data.preferences.SlateBorderStyle) = viewModelScope.launch { settingsRepository.setBorderStyle(style) }
    fun setIconFrameShape(shape: com.example.data.preferences.SlateIconFrameShape) = viewModelScope.launch { settingsRepository.setIconFrameShape(shape) }
    fun setFolderStyle(style: com.example.data.preferences.SlateFolderStyle) = viewModelScope.launch { settingsRepository.setFolderStyle(style) }
    fun setBlurIntensity(intensity: Float) = viewModelScope.launch { settingsRepository.setBlurIntensity(intensity) }
    fun setBorderWidthScale(scale: Float) = viewModelScope.launch { settingsRepository.setBorderWidthScale(scale) }
    fun setCardRadiusDp(dp: Float) = viewModelScope.launch { settingsRepository.setCardRadiusDp(dp) }
    fun setBtnRadiusDp(dp: Float) = viewModelScope.launch { settingsRepository.setBtnRadiusDp(dp) }
    fun setBorderWidthDp(dp: Float) = viewModelScope.launch { settingsRepository.setBorderWidthDp(dp) }
    fun setDockRadiusDp(dp: Float) = viewModelScope.launch { settingsRepository.setDockRadiusDp(dp) }
    fun setGlassBlurDp(dp: Float) = viewModelScope.launch { settingsRepository.setGlassBlurDp(dp) }
    fun setIconSlotSample(slot: com.example.data.preferences.SlateIconSlot, sampleId: String) = viewModelScope.launch {
        settingsRepository.setIconSlotSample(slot, sampleId)
    }
    fun resetAllCustomIcons() = viewModelScope.launch {
        settingsRepository.resetAllCustomIcons()
        _statusBanner.value = activeStrings().themeIconsResetMsg
    }
    fun setToolSelectionRing(ring: com.example.data.preferences.SlateToolSelectionRing) = viewModelScope.launch {
        settingsRepository.setToolSelectionRing(ring)
    }
    fun setEditorToolIconSample(slot: com.example.data.preferences.EditorToolbarIconSlot, sampleId: String) = viewModelScope.launch {
        settingsRepository.setEditorToolIconSample(slot, sampleId)
    }
    fun resetAllEditorToolIcons() = viewModelScope.launch {
        settingsRepository.resetAllEditorToolIcons()
        _statusBanner.value = activeStrings().themeToolIconsResetMsg
    }
    fun resetThemeStoreDefaults() = viewModelScope.launch {
        val prevIcon = settings.value.launcherIconStyle
        settingsRepository.resetThemeStoreDefaults()
        if (prevIcon != SlateLauncherIconStyle.DEFAULT_SLATE) {
            LauncherIconManager.apply(app, SlateLauncherIconStyle.DEFAULT_SLATE)
        }
        settingsRepository.setLauncherIconStyle(SlateLauncherIconStyle.DEFAULT_SLATE)
        _statusBanner.value = activeStrings().themeResetDoneMsg
    }
    fun setSelectionMode(mode: SelectionMode) = viewModelScope.launch {
        settingsRepository.setSelectionMode(mode)
    }
    fun setPenStyle(style: PenStyle) = viewModelScope.launch {
        val cur = settings.value
        settingsRepository.setDefaultPen(
            style = style.name,
            color = cur.defaultPenColor,
            width = cur.defaultPenWidth,
            opacity = cur.defaultPenOpacity
        )
    }
    fun setHighlighterMode(mode: HighlighterMode) = viewModelScope.launch {
        val cur = settings.value
        settingsRepository.setHighlighterConfig(
            mode = mode.name,
            colorArgb = cur.hlColorArgb,
            width = cur.hlWidth,
            opacity = cur.hlOpacity,
            waveAmplitude = cur.hlWaveAmplitude
        )
    }
    fun setEraserIsPixel(isPixel: Boolean) = viewModelScope.launch {
        val cur = settings.value
        settingsRepository.setEraserConfig(
            isPixel = isPixel,
            size = cur.eraserSize
        )
    }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepository.setLanguage(lang) }
    fun setTopTabsBarMode(mode: com.example.data.preferences.TopTabsBarMode) = viewModelScope.launch {
        settingsRepository.setTopTabsBarMode(mode)
    }
    fun setSaveMode(mode: SaveMode) = viewModelScope.launch { settingsRepository.setSaveMode(mode) }
    fun setAutoSave(enabled: Boolean, sec: Int) = viewModelScope.launch { settingsRepository.setAutoSave(enabled, sec) }
    fun setIncrementalAutoSaveEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setIncrementalAutoSaveEnabled(enabled)
    }
    fun setSecureLockTimeoutSec(sec: Int) = viewModelScope.launch {
        settingsRepository.setSecureLockTimeoutSec(sec)
    }
    fun setKeepBackup(v: Boolean) = viewModelScope.launch { settingsRepository.setKeepBackup(v) }
    fun setPalmRejection(v: Boolean) = viewModelScope.launch { settingsRepository.setPalmRejection(v) }
    fun setStylusOnly(v: Boolean) = viewModelScope.launch { settingsRepository.setStylusOnly(v) }
    fun setStylusButton(action: StylusButtonAction) = viewModelScope.launch { settingsRepository.setStylusButton(action) }
    fun setHandwritingSmoothing(v: Boolean) = viewModelScope.launch { settingsRepository.setHandwritingSmoothing(v) }
    fun setScribbleToErase(v: Boolean) = viewModelScope.launch { settingsRepository.setScribbleToErase(v) }
    fun setShapeRecognition(v: Boolean) = viewModelScope.launch { settingsRepository.setShapeRecognition(v) }
    fun setOneHandedMode(v: Boolean) = viewModelScope.launch { settingsRepository.setOneHandedMode(v) }
    fun setLeftHandedMode(v: Boolean) = viewModelScope.launch { settingsRepository.setLeftHandedMode(v) }
    fun setLargeButtonsMode(v: Boolean) = viewModelScope.launch { settingsRepository.setLargeButtonsMode(v) }
    fun setFontScale(v: Float) = viewModelScope.launch { settingsRepository.setFontScale(v) }
    fun setRecycleBinDays(d: Int) = viewModelScope.launch { settingsRepository.setRecycleBinDays(d) }
    fun setMaxVersionHistory(m: Int) = viewModelScope.launch { settingsRepository.setMaxVersionHistory(m) }
    fun setAppLock(enabled: Boolean, secret: String? = null, type: AppLockType = AppLockType.PIN, biometric: Boolean? = null) =
        viewModelScope.launch { settingsRepository.setAppLock(enabled, secret, type, biometric) }
    fun setBlockScreenshots(v: Boolean) = viewModelScope.launch { settingsRepository.setBlockScreenshots(v) }
    fun setAutoBackup(v: Boolean) = viewModelScope.launch {
        settingsRepository.setAutoBackup(v)
        BackupAndReminderManager.setPeriodicAutoBackup(app, v)
    }
    fun setWifiOnlySync(v: Boolean) = viewModelScope.launch { settingsRepository.setWifiOnlySync(v) }
    fun setDefaultPen(style: String, color: Int, width: Float) =
        viewModelScope.launch { settingsRepository.setDefaultPen(style, color, width) }
    fun setPageBgColorArgb(colorArgb: Int) =
        viewModelScope.launch { settingsRepository.setPageBgColorArgb(colorArgb) }
    fun setCanvasBgColorArgb(colorArgb: Int?) =
        viewModelScope.launch { settingsRepository.setCanvasBgColorArgb(colorArgb) }
    fun toggleFavoriteColor(colorArgb: Int) =
        viewModelScope.launch { settingsRepository.toggleFavoriteColor(colorArgb) }
    fun addRecentColor(colorArgb: Int) =
        viewModelScope.launch { settingsRepository.addRecentColor(colorArgb) }
    fun addToolCustomColor(target: PaletteTarget, colorArgb: Int) =
        viewModelScope.launch { settingsRepository.addToolCustomColor(target, colorArgb) }
    fun removeToolCustomColor(target: PaletteTarget, colorArgb: Int) =
        viewModelScope.launch { settingsRepository.removeToolCustomColor(target, colorArgb) }
    fun resetToolQuickPalette(target: PaletteTarget) =
        viewModelScope.launch { settingsRepository.resetToolQuickPalette(target) }
    fun addCustomPageSize(spec: CustomPageSizeSpec) =
        viewModelScope.launch { settingsRepository.addCustomPageSize(spec) }
    fun deleteCustomPageSize(id: String) =
        viewModelScope.launch { settingsRepository.deleteCustomPageSize(id) }
    fun setDefaultPageLayout(layout: PageLayoutConfig) = viewModelScope.launch {
        settingsRepository.setDefaultPageLayout(
            size = layout.pageSize.name,
            orientation = layout.orientation.name,
            pattern = layout.template.name,
            bgArgb = layout.pageColorArgb
        )
    }
    fun setUiScale(scale: Float) =
        viewModelScope.launch { settingsRepository.setUiScale(scale) }
    fun setDefaultPagePattern(pattern: String) =
        viewModelScope.launch { settingsRepository.setDefaultPagePattern(pattern) }
    fun setDefaultPageSize(size: PageSizeOption) =
        viewModelScope.launch { settingsRepository.setDefaultPageSize(size.name) }
    fun setDefaultPageOrientation(orientation: PageOrientation) =
        viewModelScope.launch { settingsRepository.setDefaultPageOrientation(orientation.name) }
    fun setTouchDebugOverlay(enabled: Boolean) =
        viewModelScope.launch { settingsRepository.setTouchDebugOverlay(enabled) }
    fun setEditorFullscreen(fullscreen: Boolean) =
        viewModelScope.launch { settingsRepository.setEditorFullscreen(fullscreen) }

    // F19 MozaBook Whiteboard Settings Mutators
    fun setSpeechSpeed(speed: String) = viewModelScope.launch { settingsRepository.setSpeechSpeed(speed) }
    fun setAutoUpdateEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAutoUpdateEnabled(enabled) }
    fun setPptAssistantEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setPptAssistantEnabled(enabled) }
    fun setMorningCheckEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setMorningCheckEnabled(enabled) }
    fun setGroupDrawingIconColorArgb(colorArgb: Int) = viewModelScope.launch { settingsRepository.setGroupDrawingIconColorArgb(colorArgb) }
    fun setDefaultFillColorArgb(colorArgb: Int?) = viewModelScope.launch { settingsRepository.setDefaultFillColorArgb(colorArgb) }
    fun setDefaultBackgroundColorArgb(colorArgb: Int) = viewModelScope.launch { settingsRepository.setDefaultBackgroundColorArgb(colorArgb) }
    fun setPageProportion(proportion: String) = viewModelScope.launch { settingsRepository.setPageProportion(proportion) }

    fun setDefaultTextStyle(fontName: String, sizeSp: Float) {
        viewModelScope.launch {
            val cur = settingsRepository.settingsFlow.first()
            settingsRepository.setTextConfig(
                fontName = fontName,
                sizeSp = sizeSp,
                colorArgb = cur.textColorArgb,
                bold = cur.textBold,
                italic = cur.textItalic,
                underline = cur.textUnderline,
                alignName = cur.textAlignName,
                boxBgArgb = cur.textBoxBgArgb
            )
        }
    }

    // --- §7 SAF Workspace Sync & §8 Proprietary .slate Device Share ---
    fun shareDocumentAsSlate(context: Context, doc: DocumentEntity) {
        viewModelScope.launch {
            val fresh = repository.getDocumentById(doc.id) ?: doc
            if (fresh.isSecureLocked) {
                _statusBanner.value = msg(
                    "সিকিউর ফোল্ডারের ফাইল share করা যায় না",
                    "Secure-folder files cannot be shared"
                )
                return@launch
            }
            val doc = fresh
            val file = File(doc.filePath)
            if (!file.exists()) {
                _statusBanner.value = "Document file missing"
                return@launch
            }
            val savedAnns = repository.getPageAnnotations(doc.id)
            val embedded = PdfDocumentEngine.extractEmbeddedMetadata(file)
            val anns = savedAnns.ifEmpty { embedded.annotations }
            val slateFile = File(app.cacheDir, "shared/${SlatePackageManager.toSlateFileName(doc.name)}")
            val ok = SlatePackageManager.exportSlatePackage(
                context = app,
                sourcePdfFile = file,
                docName = doc.name,
                mimeType = doc.mimeType,
                annotations = anns,
                pageBackgrounds = embedded.pageBackgrounds,
                pageLayout = embedded.pageLayout,
                outSlateFile = slateFile
            )
            if (ok) {
                SlatePackageManager.shareSlateFile(context, slateFile)
            } else {
                _statusBanner.value = "Failed to package .slate notebook"
            }
        }
    }

    fun linkWorkspaceTree(uri: Uri) {
        WorkspaceSyncManager.takePersistableTreePermission(app, uri)
        viewModelScope.launch {
            val oldTree = settingsRepository.settingsFlow.first().workspaceTreeUri
            val newTree = uri.toString()
            if (oldTree != null && oldTree != newTree) {
                repository.clearAllDocumentSafLinks()
                repository.clearAllFolderSafLinks()
            }
            settingsRepository.setWorkspaceTreeUri(newTree)
            startOrUpdateWorkspaceObservers(newTree)
            performWorkspaceSync(silent = false)
        }
    }

    fun dismissWorkspacePrompt() {
        viewModelScope.launch { settingsRepository.setWorkspacePromptDismissed(true) }
    }

    fun completeOnboarding(limitedMode: Boolean = false) {
        viewModelScope.launch {
            if (limitedMode) {
                settingsRepository.setWorkspacePromptDismissed(true)
            }
            settingsRepository.setOnboardingCompleted(true)
        }
    }

    fun setAlwaysReplaceOriginalOnOpenWith(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAlwaysReplaceOriginalOnOpenWith(enabled) }
    }

    fun refreshTrackedFilesAvailability() {
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            repository.refreshAllTrackedFiles(s.workspaceTreeUri)
        }
    }

    fun relocateMissingDocument(doc: DocumentEntity, newUri: Uri, onRelinked: ((DocumentEntity) -> Unit)? = null) {
        viewModelScope.launch {
            val st = activeStrings()
            val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            val rwTaken = runCatching {
                app.contentResolver.takePersistableUriPermission(newUri, rwFlags)
                true
            }.getOrDefault(false)
            if (!rwTaken) {
                runCatching {
                    app.contentResolver.takePersistableUriPermission(newUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val relinked = withContext(Dispatchers.IO) {
                val resolvedPath = RealPathResolver.resolveRealPath(app, newUri)
                val displayName = resolveUriDisplayName(newUri) ?: doc.name
                val rawMime = app.contentResolver.getType(newUri).orEmpty()
                val detectedFmt = PdfDocumentEngine.detectImportFormat(app, newUri, displayName, rawMime)
                val targetFile = File(doc.filePath)
                val tmpFile = File(app.cacheDir, "relink_${UUID.randomUUID()}.pdf")
                val prepared = when (detectedFmt) {
                    DetectedImportFormat.PDF -> runCatching {
                        app.contentResolver.openInputStream(newUri)?.use { input ->
                            FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
                        } != null
                    }.getOrDefault(false)
                    DetectedImportFormat.IMAGE -> PdfDocumentEngine.createPdfFromSingleImageUri(app, newUri, tmpFile)
                    DetectedImportFormat.DOCX, DetectedImportFormat.DOC -> PdfDocumentEngine.convertWordToPdf(app, newUri, tmpFile)
                    DetectedImportFormat.PPTX, DetectedImportFormat.PPT -> PdfDocumentEngine.convertPptToPdf(app, newUri, tmpFile)
                    else -> runCatching {
                        app.contentResolver.openInputStream(newUri)?.use { input ->
                            FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
                        } != null
                    }.getOrDefault(false)
                }
                if (!prepared || !tmpFile.exists() || tmpFile.length() == 0L) {
                    tmpFile.delete()
                    return@withContext null
                }
                val pageCount = PdfDocumentEngine.getPageCount(tmpFile)
                if (pageCount <= 0) {
                    tmpFile.delete()
                    return@withContext null
                }
                PdfDocumentEngine.replaceFileAtomically(tmpFile, targetFile)
                renderCache.invalidateFile(targetFile.absolutePath)

                val newHash = PdfDocumentEngine.sha256Hex(targetFile)
                val sizeBytes = targetFile.length()
                val sourceKey = PdfDocumentEngine.computeSourceKey(newUri, resolvedPath, displayName, sizeBytes)
                val matchedTreeUri = if (!PdfDocumentEngine.canWriteToUri(app, newUri)) {
                    PdfDocumentEngine.findWritableTreeDocumentUri(app, displayName, resolvedPath)
                } else null
                val canWrite = PdfDocumentEngine.canWriteToUri(app, newUri) ||
                    matchedTreeUri != null ||
                    (PdfDocumentEngine.hasManageAllFilesPermission() &&
                        !resolvedPath.isNullOrBlank() &&
                        File(resolvedPath).exists())
                val anns = repository.getPageAnnotations(doc.id)
                val newThumb = PdfDocumentEngine.generateAnnotatedThumbnail(
                    app, targetFile, renderCache, anns, File(repository.thumbsDir, "${doc.id}.png")
                )
                repository.relinkDocumentSource(
                    doc = doc,
                    newName = if (detectedFmt == DetectedImportFormat.PDF) displayName else doc.name,
                    newOriginUri = newUri.toString(),
                    newResolvedPath = resolvedPath,
                    newSourceKey = sourceKey,
                    newSafDocUri = matchedTreeUri?.toString(),
                    canWriteBack = canWrite,
                    newPageCount = pageCount,
                    newSizeBytes = sizeBytes,
                    newHash = newHash,
                    newThumbPath = newThumb
                )
            }
            if (relinked != null) {
                refreshStorageStats()
                _statusBanner.value = st.relinkSuccessMsg
                onRelinked?.invoke(relinked)
            } else {
                _statusBanner.value = st.relinkFailedMsg
            }
        }
    }

    fun syncWorkspaceFolderNow(silent: Boolean = false) {
        viewModelScope.launch {
            performWorkspaceSync(silent)
        }
    }

    private suspend fun performWorkspaceSync(silent: Boolean) {
        // One sync at a time: observer + pull-to-refresh + resume used to
        // run concurrently and race each other's file writes.
        if (!syncMutex.tryLock()) return
        try {
            performWorkspaceSyncLocked(silent)
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun performWorkspaceSyncLocked(silent: Boolean) {
        val s = settingsRepository.settingsFlow.first()
        val treeUri = s.workspaceTreeUri
        if (treeUri == null) {
            repository.refreshAllTrackedFiles(null)
            return
        }
        startOrUpdateWorkspaceObservers(treeUri)
        if (!WorkspaceSyncManager.hasValidTreePermission(app, treeUri)) {
            if (!silent) _statusBanner.value = "Workspace folder permission expired; please re-link in Settings."
            return
        }
        _isSyncingWorkspace.value = true
        val summary = try {
            WorkspaceSyncManager.syncWorkspace(app, treeUri, repository, renderCache)
        } finally {
            _isSyncingWorkspace.value = false
        }
        refreshStorageStats()
        if (!silent) {
            if (summary.error != null) {
                _statusBanner.value = summary.error
            } else {
                _statusBanner.value = "Workspace synced (+${summary.addedCount} / updated ${summary.updatedCount})"
            }
        }
    }

    fun onAppBackgroundedForLockTimeout() {
        lastAppBackgroundedMs = System.currentTimeMillis()
        if (settings.value.secureLockTimeoutSec == 0) {
            lockAllSecureFoldersNow()
        }
    }

    fun onAppResumed() {
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            if (lastAppBackgroundedMs > 0L) {
                val elapsed = System.currentTimeMillis() - lastAppBackgroundedMs
                val timeoutMs = s.secureLockTimeoutSec.coerceAtLeast(0) * 1000L
                if (elapsed >= timeoutMs) {
                    lockAllSecureFoldersNow()
                }
                lastAppBackgroundedMs = 0L
            }
            startOrUpdateWorkspaceObservers(s.workspaceTreeUri)
            performWorkspaceSync(silent = true)
            repository.refreshAllTrackedFiles(s.workspaceTreeUri)
        }
    }

    // --- §8 Tier 3: Optional Google Drive Backup ---
    fun clearPendingDriveResolution() { _pendingDriveResolution.value = null }

    fun setGoogleDriveBackupEnabled(enabled: Boolean, activity: Activity?) {
        viewModelScope.launch {
            if (!enabled) {
                settingsRepository.setGoogleDriveBackup(false, null)
                return@launch
            }
            if (activity == null) {
                settingsRepository.setGoogleDriveBackup(true)
                return@launch
            }
            when (val auth = GoogleDriveSyncManager.authorizeDriveAccess(activity)) {
                is DriveAuthOutcome.Authorized -> {
                    settingsRepository.setGoogleDriveBackup(true)
                    _statusBanner.value = "Google Drive backup enabled"
                }
                is DriveAuthOutcome.NeedsResolution -> _pendingDriveResolution.value = auth.pendingIntent
                is DriveAuthOutcome.Error -> _statusBanner.value = auth.message
            }
        }
    }

    fun backupAllWorkspaceToGoogleDrive(activity: Activity) {
        if (_isCloudBusy.value) return
        viewModelScope.launch {
            when (val auth = GoogleDriveSyncManager.authorizeDriveAccess(activity)) {
                is DriveAuthOutcome.NeedsResolution -> _pendingDriveResolution.value = auth.pendingIntent
                is DriveAuthOutcome.Error -> _statusBanner.value = auth.message
                is DriveAuthOutcome.Authorized -> {
                    _isCloudBusy.value = true
                    val (_, devName) = settingsRepository.ensureDeviceIdentity("${Build.MANUFACTURER} ${Build.MODEL}")
                    // Secure-folder ciphertext is never uploaded.
                    val docs = repository.getAllActiveDocsSnapshot().filter { !it.isSecureLocked }
                    var uploaded = 0
                    var skipped = 0
                    for (doc in docs) {
                        when (GoogleDriveSyncManager.backupDocumentToDrive(app, auth.accessToken, doc, devName, repository)) {
                            is DriveSyncOutcome.Uploaded -> uploaded++
                            is DriveSyncOutcome.SkippedUnchanged -> skipped++
                            else -> Unit
                        }
                    }
                    _isCloudBusy.value = false
                    _statusBanner.value = "Google Drive: uploaded $uploaded, unchanged $skipped"
                }
            }
        }
    }

    private fun resolveUriDisplayName(uri: Uri): String? {
        runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun resolveUriSizeBytes(uri: Uri): Long? {
        runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) return cursor.getLong(idx)
                }
            }
        }
        return null
    }
}
