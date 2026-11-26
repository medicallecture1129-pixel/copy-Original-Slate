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
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.FlashcardEntity
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.PenPresetEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.TagEntity
import androidx.core.graphics.ColorUtils
import com.example.data.preferences.AppLockType
import com.example.data.preferences.AppSettings
import com.example.data.preferences.EditorToolOverridesCodec
import com.example.data.preferences.IconOverridesCodec
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.SaveMode
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateBorderStyle
import com.example.data.preferences.SlateButtonStyle
import com.example.data.preferences.SlateCustomThemeBundle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateFolderStyle
import com.example.data.preferences.SlateIconFrameShape
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateLauncherIconStyle
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateStorePack
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemeHarmony
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateToolSelectionRing
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.StylusButtonAction
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.localizedLabel
import com.example.ui.theme.LauncherIconManager
import com.example.ui.theme.ThemeWallpaperHelper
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
import com.example.sync.DriveAuthOutcome
import com.example.sync.DriveSyncOutcome
import com.example.sync.GoogleDriveSyncManager
import com.example.sync.SlatePackageManager
import com.example.sync.WorkspaceSyncManager
import kotlinx.coroutines.Dispatchers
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
enum class SmartFilter { NONE, THIS_WEEK, FAVORITES, LARGE_FILES, BY_TAG }

data class ThemeCustomizationSnapshot(
    val selectedPaletteId: String,
    val themeMode: ThemeMode,
    val highContrast: Boolean,
    val dynamicMaterialYou: Boolean,
    val iconPack: SlateIconPack,
    val toolIconStyle: SlateToolIconStyle,
    val uiFont: SlateUiFont,
    val surfaceStyle: SlateSurfaceStyle,
    val bgPattern: SlateBgPattern,
    val dockStyle: SlateDockStyle,
    val buttonStyle: SlateButtonStyle,
    val borderStyle: SlateBorderStyle,
    val iconFrameShape: SlateIconFrameShape,
    val folderStyle: SlateFolderStyle,
    val toolSelectionRing: SlateToolSelectionRing,
    val cornerRadiusScale: Float,
    val glassOpacity: Float,
    val blurIntensity: Float,
    val borderWidthScale: Float,
    val uiScale: Float,
    val canvasBgColorArgb: Int?,
    val soundHapticProfile: SlateSoundHapticProfile
) {
    companion object {
        fun fromSettings(s: AppSettings) = ThemeCustomizationSnapshot(
            selectedPaletteId = s.selectedPaletteId,
            themeMode = s.themeMode,
            highContrast = s.highContrast,
            dynamicMaterialYou = s.dynamicMaterialYou,
            iconPack = s.iconPack,
            toolIconStyle = s.toolIconStyle,
            uiFont = s.uiFont,
            surfaceStyle = s.surfaceStyle,
            bgPattern = s.bgPattern,
            dockStyle = s.dockStyle,
            buttonStyle = s.buttonStyle,
            borderStyle = s.borderStyle,
            iconFrameShape = s.iconFrameShape,
            folderStyle = s.folderStyle,
            toolSelectionRing = s.toolSelectionRing,
            cornerRadiusScale = s.cornerRadiusScale,
            glassOpacity = s.glassOpacity,
            blurIntensity = s.blurIntensity,
            borderWidthScale = s.borderWidthScale,
            uiScale = s.uiScale,
            canvasBgColorArgb = s.canvasBgColorArgb,
            soundHapticProfile = s.soundHapticProfile
        )
    }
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

    private val _currentFolderId = MutableStateFlow<String?>(null)
    val currentFolderId: StateFlow<String?> = _currentFolderId.asStateFlow()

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

    init {
        viewModelScope.launch {
            try {
                repository.ensureDefaultPenPresets()
                val s = settingsRepository.settingsFlow.first()
                repository.purgeExpiredRecycleBin(s.recycleBinDays)
                refreshStorageStats()
                settingsRepository.ensureDeviceIdentity("${Build.MANUFACTURER} ${Build.MODEL}")
                syncWorkspaceFolderNow(silent = true)
            } finally {
                _appReady.value = true
            }
        }
    }

    fun clearStatusBanner() { _statusBanner.value = null }
    fun showBanner(msg: String) { _statusBanner.value = msg }

    fun navigateToFolder(folderId: String?) {
        _smartFilter.value = SmartFilter.NONE
        _currentFolderId.value = folderId
    }

    fun navigateUpToParentFolder(): Boolean {
        val curId = _currentFolderId.value ?: return false
        val parentId = allFolders.value.find { it.id == curId }?.parentId
        _smartFilter.value = SmartFilter.NONE
        _currentFolderId.value = parentId
        return true
    }

    fun setSmartFilter(filter: SmartFilter, tagId: String? = null) {
        _smartFilter.value = filter
        _selectedTagFilterId.value = tagId
    }

    fun toggleGridView() { _isGridView.value = !_isGridView.value }
    fun setSort(field: SortField, order: SortOrder) {
        _sortField.value = field
        _sortOrder.value = order
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageUsage.value = repository.calculateStorageUsageBytes()
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            renderCache.clearAll()
            repository.clearRenderAndTempCache()
            refreshStorageStats()
        }
    }

    fun createFolder(name: String, colorHex: String, iconName: String, iconColorHex: String = "#FFFFFF") {
        if (name.isBlank()) return
        viewModelScope.launch {
            val folder = repository.createFolder(name, _currentFolderId.value, colorHex, iconName, iconColorHex)
            val s = settingsRepository.settingsFlow.first()
            if (!s.workspaceTreeUri.isNullOrBlank()) {
                WorkspaceSyncManager.mirrorFolderToWorkspaceTree(app, s.workspaceTreeUri, folder, repository)
            }
        }
    }

    fun renameFolder(folder: FolderEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { repository.updateFolder(folder.copy(name = newName.trim())) }
    }

    fun updateFolderDetails(
        folder: FolderEntity,
        newName: String,
        colorHex: String,
        iconName: String,
        iconColorHex: String
    ) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.updateFolder(
                folder.copy(
                    name = newName.trim(),
                    colorHex = colorHex,
                    iconName = iconName,
                    iconColorHex = iconColorHex
                )
            )
        }
    }

    fun changeFolderColor(folder: FolderEntity, hex: String) {
        viewModelScope.launch { repository.updateFolder(folder.copy(colorHex = hex)) }
    }

    fun togglePinFolder(folder: FolderEntity) {
        viewModelScope.launch { repository.updateFolder(folder.copy(isPinned = !folder.isPinned)) }
    }

    fun toggleLockFolder(folder: FolderEntity) {
        viewModelScope.launch { repository.updateFolder(folder.copy(isLocked = !folder.isLocked)) }
    }

    fun setFolderPinAndLock(folder: FolderEntity, pin: String) {
        if (pin.length < 4) return
        viewModelScope.launch {
            val cur = settingsRepository.settingsFlow.first()
            settingsRepository.setAppLock(
                enabled = cur.appLockEnabled,
                pinOrPattern = pin,
                type = cur.appLockType,
                biometric = cur.biometricEnabled
            )
            repository.updateFolder(folder.copy(isLocked = true))
        }
    }

    fun moveFolder(folder: FolderEntity, targetParentId: String?) {
        if (folder.id == targetParentId) return
        viewModelScope.launch { repository.updateFolder(folder.copy(parentId = targetParentId)) }
    }

    fun copyFolder(folder: FolderEntity, targetParentId: String?) {
        viewModelScope.launch { repository.copyFolder(folder, targetParentId) }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch { repository.deleteFolderRecursively(folder.id) }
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
            val desired = (title.ifBlank { "Untitled Note" }).let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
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
                val s = settingsRepository.settingsFlow.first()
                if (!s.workspaceTreeUri.isNullOrBlank()) {
                    doc = WorkspaceSyncManager.mirrorDocumentToWorkspaceTree(app, s.workspaceTreeUri, doc, repository)
                }
                refreshStorageStats()
                onCreated(doc)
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
                if (!s.workspaceTreeUri.isNullOrBlank()) {
                    doc = WorkspaceSyncManager.mirrorDocumentToWorkspaceTree(app, s.workspaceTreeUri, doc, repository)
                }
                refreshStorageStats()
                onCreated(doc)
            }
        }
    }

    fun importPdfsFromUris(uris: List<Uri>, onFirstImported: ((DocumentEntity) -> Unit)? = null) {
        viewModelScope.launch {
            var first: DocumentEntity? = null
            var failedCount = 0
            val total = uris.size.coerceAtLeast(1)
            uris.forEachIndexed { idx, uri ->
                // Take persistent SAF read+write permissions so in-place Save replaces the exact original file across restarts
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
                    folderId = _currentFolderId.value,
                    deduplicate = true,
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
            if (first != null) {
                onFirstImported?.invoke(first!!)
            } else if (failedCount > 0) {
                _statusBanner.value = "Could not import or convert selected file(s)."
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
                val targetFile = File(targetDoc.filePath)
                when (val res = PdfDocumentEngine.insertPdfPagesAt(
                    context = app,
                    targetFile = targetFile,
                    insertSources = sources,
                    insertPosition = insertPosition,
                    fitSameSize = false
                ) { pct -> _mergeProgress.value = (0.6f + 0.4f * (pct / 100f)).coerceIn(0.05f, 1f) }) {
                    is MergeOutcome.Success -> {
                        renderCache.invalidateFile(targetFile.absolutePath)
                        val newThumb = PdfDocumentEngine.generateAnnotatedThumbnail(
                            app, targetFile, renderCache, repository.getPageAnnotations(targetDoc.id),
                            File(repository.thumbsDir, "${targetDoc.id}.png")
                        ) ?: targetDoc.thumbPath
                        val updated = targetDoc.copy(
                            pageCount = res.totalPages,
                            sizeBytes = targetFile.length(),
                            thumbPath = newThumb,
                            updatedAt = System.currentTimeMillis()
                        )
                        repository.updateDocument(updated)
                        refreshStorageStats()
                        _mergeProgress.value = null
                        onDone(updated)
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
                            originType = DocumentOrigin.IMPORTED.name,
                            canWriteBack = true,
                            lastSavedAt = System.currentTimeMillis(),
                            lastSavedHash = PdfDocumentEngine.sha256Hex(outFile)
                        )
                        repository.insertDocument(doc)
                        refreshStorageStats()
                        _mergeProgress.value = null
                        onDone(doc)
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
            val s = settingsRepository.settingsFlow.first()
            if (!s.workspaceTreeUri.isNullOrBlank()) {
                doc = WorkspaceSyncManager.mirrorDocumentToWorkspaceTree(app, s.workspaceTreeUri, doc, repository)
            }
            return@withContext doc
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
        val matchedTreeUri = if (!PdfDocumentEngine.canWriteToUri(app, uri)) {
            PdfDocumentEngine.findWritableTreeDocumentUri(app, rawDisplayName, resolvedPath)
        } else null
        val effectiveSafDocUri = matchedTreeUri?.toString()
        val hasAllFilesAccess = PdfDocumentEngine.hasManageAllFilesPermission() &&
            !resolvedPath.isNullOrBlank() &&
            File(resolvedPath).exists()
        val writable = !isOfficeFile && (PdfDocumentEngine.canWriteToUri(app, uri) || matchedTreeUri != null || hasAllFilesAccess)

        if (deduplicate) {
            val quickMatch = repository.findExistingDocument(
                sourceKey = sourceKey,
                originUri = originUri,
                resolvedPath = resolvedPath,
                name = rawDisplayName,
                sizeBytes = -1L,
                pageCount = -1
            )
            if (quickMatch != null && File(quickMatch.filePath).exists()) {
                val upgradedOrigin = if (originType == DocumentOrigin.IMPORTED) DocumentOrigin.IMPORTED.name else quickMatch.originType
                var targetDoc = quickMatch.copy(
                    lastOpenedAt = System.currentTimeMillis(),
                    originUri = originUri ?: quickMatch.originUri,
                    safDocumentUri = effectiveSafDocUri ?: quickMatch.safDocumentUri,
                    sourceKey = quickMatch.sourceKey ?: sourceKey,
                    resolvedPath = resolvedPath ?: quickMatch.resolvedPath,
                    originType = upgradedOrigin,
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
                        directFile != null && estimatedSize > 0L && estimatedSize == quickMatch.sizeBytes && !quickMatch.lastSavedHash.isNullOrBlank() -> {
                            directFile.inputStream().buffered(65_536).use { fastCopyStreamWithSha256(it, null) }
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

        if (deduplicate) {
            val metaMatch = repository.findExistingDocument(
                sourceKey = sourceKey,
                originUri = originUri,
                resolvedPath = resolvedPath,
                name = rawDisplayName,
                sizeBytes = fileSize,
                pageCount = pageCount
            )
            if (metaMatch != null && File(metaMatch.filePath).exists()) {
                outFile.delete()
                val upgradedOrigin = if (originType == DocumentOrigin.IMPORTED) DocumentOrigin.IMPORTED.name else metaMatch.originType
                val updated = metaMatch.copy(
                    lastOpenedAt = System.currentTimeMillis(),
                    originUri = originUri ?: metaMatch.originUri,
                    safDocumentUri = effectiveSafDocUri ?: metaMatch.safDocumentUri,
                    sourceKey = metaMatch.sourceKey ?: sourceKey,
                    resolvedPath = resolvedPath ?: metaMatch.resolvedPath,
                    originType = upgradedOrigin,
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
        val finalDisplayName = if (originType == DocumentOrigin.IMPORTED && originUri == null) {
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
        val verifiedExternalPath = if (!isOfficeFile && !isImageFile) {
            resolvedPath?.takeIf { File(it).exists() }
        } else {
            null
        }
        val doc = DocumentEntity(
            id = id,
            name = finalDisplayName,
            folderId = folderId,
            filePath = outFile.absolutePath,
            originUri = if (isOfficeFile || isImageFile) null else originUri,
            safDocumentUri = if (isOfficeFile || isImageFile) null else effectiveSafDocUri,
            sourceKey = sourceKey,
            resolvedPath = verifiedExternalPath,
            thumbPath = thumbPath,
            pageCount = pageCount,
            sizeBytes = fileSize,
            originType = originType.name,
            mimeType = mime,
            canWriteBack = writable || isOfficeFile || isImageFile,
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
        doc
    }

    fun createPdfFromImageUris(uris: List<Uri>, title: String, onCreated: (DocumentEntity) -> Unit) {
        viewModelScope.launch {
            _mergeProgress.value = 0.05f
            try {
                val id = UUID.randomUUID().toString()
                val name = title.ifBlank { "Images Note" }.let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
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
                        sizeBytes = outFile.length()
                    )
                    repository.insertDocument(doc)
                    refreshStorageStats()
                    onCreated(doc)
                } else {
                    outFile.delete()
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
                val name = title.ifBlank { "Scan_${System.currentTimeMillis() % 10000}" }.let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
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
                        sizeBytes = outFile.length()
                    )
                    repository.insertDocument(doc)
                    refreshStorageStats()
                    onCreated(doc)
                } else {
                    outFile.delete()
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
            _mergeProgress.value = 0.05f
            val id = UUID.randomUUID().toString()
            val cleanName = outputName.ifBlank { "Merged.pdf" }.let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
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
                        sizeBytes = outFile.length()
                    )
                    repository.insertDocument(doc)
                    _mergeProgress.value = null
                    refreshStorageStats()
                    if (res.skippedFiles.isNotEmpty()) {
                        _statusBanner.value = "Skipped corrupt: ${res.skippedFiles.joinToString()}"
                    }
                    onSuccess(doc)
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
            _mergeProgress.value = 0.08f
            try {
                val base = doc.name.removeSuffix(".pdf")
                if (!rangeText.isNullOrBlank()) {
                    val id = UUID.randomUUID().toString()
                    val out = File(repository.documentsDir, "$id.pdf")
                    if (PdfDocumentEngine.splitPdfByRange(File(doc.filePath), rangeText, out)) {
                        _mergeProgress.value = 0.8f
                        val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                            app, out, renderCache, emptyList(), File(repository.thumbsDir, "$id.png")
                        )
                        repository.insertDocument(
                            DocumentEntity(
                                id = id,
                                name = "${base}_split.pdf",
                                folderId = doc.folderId,
                                filePath = out.absolutePath,
                                thumbPath = thumbPath,
                                pageCount = PdfDocumentEngine.getPageCount(out),
                                sizeBytes = out.length()
                            )
                        )
                    } else {
                        out.delete()
                    }
                } else if (everyN != null && everyN > 0) {
                    val files = PdfDocumentEngine.splitPdfByEveryN(File(doc.filePath), everyN, repository.documentsDir, base)
                    files.forEachIndexed { idx, f ->
                        val id = UUID.randomUUID().toString()
                        val dest = File(repository.documentsDir, "$id.pdf")
                        f.renameTo(dest)
                        val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                            app, dest, renderCache, emptyList(), File(repository.thumbsDir, "$id.png")
                        )
                        repository.insertDocument(
                            DocumentEntity(
                                id = id,
                                name = "${base}_part${idx + 1}.pdf",
                                folderId = doc.folderId,
                                filePath = dest.absolutePath,
                                thumbPath = thumbPath,
                                pageCount = PdfDocumentEngine.getPageCount(dest),
                                sizeBytes = dest.length()
                            )
                        )
                        _mergeProgress.value = 0.2f + 0.78f * ((idx + 1f) / files.size.coerceAtLeast(1))
                    }
                }
                refreshStorageStats()
            } finally {
                _mergeProgress.value = null
            }
        }
    }

    fun renameDocument(doc: DocumentEntity, newName: String) {
        if (newName.isBlank()) return
        val clean = if (newName.trim().endsWith(".pdf", true)) newName.trim() else "${newName.trim()}.pdf"
        viewModelScope.launch {
            repository.updateDocument(doc.copy(name = clean, updatedAt = System.currentTimeMillis()))
            WorkspaceSyncManager.renameSafDocument(app, doc, clean)
        }
    }

    fun toggleFavorite(doc: DocumentEntity) {
        viewModelScope.launch { repository.updateDocument(doc.copy(isFavorite = !doc.isFavorite)) }
    }

    fun moveDocument(doc: DocumentEntity, targetFolderId: String?) {
        viewModelScope.launch { repository.updateDocument(doc.copy(folderId = targetFolderId, updatedAt = System.currentTimeMillis())) }
    }

    fun duplicateDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.duplicateDocument(doc)
            refreshStorageStats()
        }
    }

    fun softDeleteDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.softDeleteDocument(doc.id)
            WorkspaceSyncManager.deleteSafDocument(app, doc)
        }
    }

    fun restoreDocument(doc: DocumentEntity) {
        viewModelScope.launch { repository.restoreDocument(doc.id) }
    }

    fun hardDeleteDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.hardDeleteDocument(doc)
            refreshStorageStats()
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            deletedDocs.value.forEach { repository.hardDeleteDocument(it) }
            refreshStorageStats()
        }
    }

    fun compressDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            _mergeProgress.value = 0.05f
            try {
                val file = File(doc.filePath)
                val ok = PdfDocumentEngine.compressPdf(app, file, renderCache, onProgress = { _mergeProgress.value = it })
                if (ok) {
                    renderCache.invalidateFile(file.absolutePath)
                    repository.updateDocument(doc.copy(sizeBytes = file.length(), updatedAt = System.currentTimeMillis()))
                    refreshStorageStats()
                }
            } finally {
                _mergeProgress.value = null
            }
        }
    }

    fun protectDocument(doc: DocumentEntity, password: String) {
        viewModelScope.launch {
            val file = File(doc.filePath)
            val ok = PdfDocumentEngine.protectPdfWithPassword(file, password)
            if (!ok) _statusBanner.value = "Failed to protect PDF"
        }
    }

    fun unlockDocument(doc: DocumentEntity, password: String) {
        viewModelScope.launch {
            val file = File(doc.filePath)
            val ok = PdfDocumentEngine.unlockPdfWithPassword(file, password)
            if (!ok) _statusBanner.value = "Incorrect password"
        }
    }

    fun updateNotesAndTags(doc: DocumentEntity, notes: String, newTagName: String?, newTagColor: String) {
        viewModelScope.launch {
            repository.updateDocument(doc.copy(notes = notes, updatedAt = System.currentTimeMillis()))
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
        viewModelScope.launch {
            val targetTime = System.currentTimeMillis() + delayMinutes * 60_000L
            repository.updateDocument(doc.copy(reminderAt = targetTime))
            BackupAndReminderManager.scheduleDocumentReminder(app, doc.id, doc.name, delayMinutes)
        }
    }

    fun runGlobalSearch(query: String) {
        viewModelScope.launch {
            _searchResults.value = repository.globalSearch(query)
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
        viewModelScope.launch {
            val ok = BackupAndReminderManager.exportFullBackupZip(app, uri)
            _statusBanner.value = if (ok) "Backup ZIP exported successfully" else "Backup export failed"
        }
    }

    fun restoreBackupZip(uri: Uri) {
        viewModelScope.launch {
            val ok = BackupAndReminderManager.importBackupZip(app, uri)
            _statusBanner.value = if (ok) "Backup restored successfully" else "Restore failed"
            refreshStorageStats()
        }
    }

    private fun activeStrings(): AppStrings =
        if (settings.value.language == AppLanguage.BANGLA) BanglaStrings else EnglishStrings

    // Settings & Theme Store mutations
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun selectSlateTheme(id: String) = viewModelScope.launch {
        if (settings.value.dynamicMaterialYou) settingsRepository.setDynamicMaterialYou(false)
        settingsRepository.selectSlateTheme(id)
        _statusBanner.value = activeStrings().themePaletteAppliedMsg
    }
    fun setHighContrast(v: Boolean) = viewModelScope.launch { settingsRepository.setHighContrast(v) }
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
    fun setDynamicMaterialYou(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDynamicMaterialYou(enabled) }
    fun setWallpaperDimAlpha(alpha: Float) = viewModelScope.launch { settingsRepository.setWallpaperDimAlpha(alpha) }
    fun setCornerRadiusScale(scale: Float) = viewModelScope.launch { settingsRepository.setCornerRadiusScale(scale) }
    fun setGlassOpacity(opacity: Float) = viewModelScope.launch { settingsRepository.setGlassOpacity(opacity) }
    fun setButtonStyle(style: com.example.data.preferences.SlateButtonStyle) = viewModelScope.launch { settingsRepository.setButtonStyle(style) }
    fun setBorderStyle(style: com.example.data.preferences.SlateBorderStyle) = viewModelScope.launch { settingsRepository.setBorderStyle(style) }
    fun setIconFrameShape(shape: com.example.data.preferences.SlateIconFrameShape) = viewModelScope.launch { settingsRepository.setIconFrameShape(shape) }
    fun setFolderStyle(style: com.example.data.preferences.SlateFolderStyle) = viewModelScope.launch { settingsRepository.setFolderStyle(style) }
    fun setBlurIntensity(intensity: Float) = viewModelScope.launch { settingsRepository.setBlurIntensity(intensity) }
    fun setBorderWidthScale(scale: Float) = viewModelScope.launch { settingsRepository.setBorderWidthScale(scale) }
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
    fun applyProLookCombo(combo: com.example.data.preferences.SlateProLookCombo) = viewModelScope.launch {
        val st = activeStrings()
        if (settings.value.dynamicMaterialYou) settingsRepository.setDynamicMaterialYou(false)
        settingsRepository.applyProLookCombo(combo)
        _statusBanner.value = st.themeComboAppliedMsg(combo.localizedTitle(st))
    }
    fun applyThemeStorePack(pack: SlateStorePack) = viewModelScope.launch {
        if (settings.value.dynamicMaterialYou) settingsRepository.setDynamicMaterialYou(false)
        settingsRepository.applyThemeStorePack(pack)
        _statusBanner.value = activeStrings().themePackAppliedMsg
    }
    fun applyCustomThemeBundle(bundle: SlateCustomThemeBundle) = viewModelScope.launch {
        if (settings.value.dynamicMaterialYou) settingsRepository.setDynamicMaterialYou(false)
        settingsRepository.applyCustomThemeBundle(bundle)
        _statusBanner.value = activeStrings().themePackAppliedMsg
    }
    fun saveCustomThemeBundle(bundle: SlateCustomThemeBundle, applyNow: Boolean = true) = viewModelScope.launch {
        if (applyNow && settings.value.dynamicMaterialYou) settingsRepository.setDynamicMaterialYou(false)
        settingsRepository.saveCustomThemeBundle(bundle, applyNow)
        _statusBanner.value = activeStrings().themeCustomSavedMsg(bundle.name)
    }
    fun deleteCustomThemeBundle(id: String) = viewModelScope.launch {
        settingsRepository.deleteCustomThemeBundle(id)
        _statusBanner.value = activeStrings().themeCustomDeletedMsg
    }
    fun resetThemeStoreDefaults() = viewModelScope.launch {
        val prevWallpaper = settings.value.customWallpaperPath
        val prevIcon = settings.value.launcherIconStyle
        settingsRepository.resetThemeStoreDefaults()
        ThemeWallpaperHelper.clearWallpaper(prevWallpaper)
        if (prevIcon != SlateLauncherIconStyle.DEFAULT_SLATE) {
            LauncherIconManager.apply(app, SlateLauncherIconStyle.DEFAULT_SLATE)
        }
        settingsRepository.setLauncherIconStyle(SlateLauncherIconStyle.DEFAULT_SLATE)
        _statusBanner.value = activeStrings().themeResetDoneMsg
    }
    fun importWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val st = activeStrings()
            val prevWallpaper = settings.value.customWallpaperPath
            val path = ThemeWallpaperHelper.importFromUri(app, uri)
            if (path != null) {
                if (prevWallpaper != null && prevWallpaper != path) {
                    ThemeWallpaperHelper.clearWallpaper(prevWallpaper)
                }
                settingsRepository.setCustomWallpaper(path)
                _statusBanner.value = st.themeWallpaperAppliedMsg
            } else {
                _statusBanner.value = st.themeWallpaperFailedMsg
            }
        }
    }
    fun clearCustomWallpaper() {
        viewModelScope.launch {
            val prev = settings.value.customWallpaperPath
            settingsRepository.setCustomWallpaper(null)
            ThemeWallpaperHelper.clearWallpaper(prev)
            _statusBanner.value = activeStrings().themeWallpaperRemovedMsg
        }
    }
    fun applyThemeSnapshot(snapshot: ThemeCustomizationSnapshot) {
        viewModelScope.launch {
            settingsRepository.selectSlateTheme(snapshot.selectedPaletteId)
            settingsRepository.setThemeMode(snapshot.themeMode)
            settingsRepository.setHighContrast(snapshot.highContrast)
            settingsRepository.setDynamicMaterialYou(snapshot.dynamicMaterialYou)
            settingsRepository.setIconPack(snapshot.iconPack)
            settingsRepository.setToolIconStyle(snapshot.toolIconStyle)
            settingsRepository.setUiFont(snapshot.uiFont)
            settingsRepository.setSurfaceStyle(snapshot.surfaceStyle)
            settingsRepository.setBgPattern(snapshot.bgPattern)
            settingsRepository.setDockStyle(snapshot.dockStyle)
            settingsRepository.setButtonStyle(snapshot.buttonStyle)
            settingsRepository.setBorderStyle(snapshot.borderStyle)
            settingsRepository.setIconFrameShape(snapshot.iconFrameShape)
            settingsRepository.setFolderStyle(snapshot.folderStyle)
            settingsRepository.setToolSelectionRing(snapshot.toolSelectionRing)
            settingsRepository.setCornerRadiusScale(snapshot.cornerRadiusScale)
            settingsRepository.setGlassOpacity(snapshot.glassOpacity)
            settingsRepository.setBlurIntensity(snapshot.blurIntensity)
            settingsRepository.setBorderWidthScale(snapshot.borderWidthScale)
            settingsRepository.setUiScale(snapshot.uiScale)
            settingsRepository.setCanvasBgColorArgb(snapshot.canvasBgColorArgb)
            settingsRepository.setSoundHapticProfile(snapshot.soundHapticProfile)
        }
    }
    fun applyWallpaperExtractedColors(extracted: ThemeWallpaperHelper.WallpaperPaletteExtraction) {
        viewModelScope.launch {
            val cur = settings.value
            val lightBg = SlateThemeHarmony.deriveLightBgFromDark(extracted.accent, extracted.accent)
            val lightSurf = ColorUtils.blendARGB(lightBg, 0xFFFFFFFF.toInt(), 0.78f)
            val darkBg = SlateThemeHarmony.deriveDarkBgFromLight(lightBg, extracted.accent)
            val darkSurf = SlateThemeHarmony.deriveDarkSurfaceFromLight(lightSurf, darkBg, extracted.accent)
            val bundle = SlateCustomThemeBundle(
                id = "wallpaper-${System.currentTimeMillis()}",
                name = "Wallpaper Aura",
                badge = "Extracted Palette",
                author = "Wallpaper",
                bgBaseLight = lightBg,
                bgBaseDark = darkBg,
                glow1 = extracted.accent,
                glow2 = extracted.secondary,
                surfaceLight = lightSurf,
                surfaceDark = darkSurf,
                borderColor = SlateThemeHarmony.adaptBorderForMode(extracted.accent, isDark = false),
                accentColor = extracted.accent,
                secondaryColor = extracted.secondary,
                iconPack = cur.iconPack,
                toolIconStyle = cur.toolIconStyle,
                uiFont = cur.uiFont,
                surfaceStyle = cur.surfaceStyle,
                bgPattern = cur.bgPattern,
                dockStyle = cur.dockStyle,
                buttonStyle = cur.buttonStyle,
                borderStyle = cur.borderStyle,
                iconFrameShape = cur.iconFrameShape,
                folderStyle = cur.folderStyle,
                blurIntensity = cur.blurIntensity,
                borderWidthScale = cur.borderWidthScale,
                iconOverrides = IconOverridesCodec.decodeRawStringMap(cur.iconOverridesJson),
                toolSelectionRing = cur.toolSelectionRing,
                toolIconOverrides = EditorToolOverridesCodec.decodeRawStringMap(cur.toolIconOverridesJson)
            )
            if (cur.dynamicMaterialYou) settingsRepository.setDynamicMaterialYou(false)
            settingsRepository.saveCustomThemeBundle(bundle, applyNow = true)
            _statusBanner.value = activeStrings().themeWallpaperColorsExtractedMsg
        }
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
    fun exportThemeBundleToUri(uri: Uri, bundle: SlateCustomThemeBundle) {
        viewModelScope.launch {
            val st = activeStrings()
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = SlateCustomThemeBundle.encodeSingle(bundle)
                    app.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                        os.flush()
                    } ?: return@runCatching false
                    true
                }.getOrDefault(false)
            }
            val safeName = SlateCustomThemeBundle.sanitizeFileName(bundle.name)
            _statusBanner.value = if (ok) st.themeExportedMsg(safeName) else st.themeExportFailedMsg
        }
    }
    fun importThemeBundleFromUri(uri: Uri) {
        viewModelScope.launch {
            val st = activeStrings()
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                        val text = reader.readText()
                        SlateCustomThemeBundle.decodeSingle(text)
                    }
                }.getOrNull()
            }
            if (imported != null) {
                if (settings.value.dynamicMaterialYou) settingsRepository.setDynamicMaterialYou(false)
                val unique = imported.copy(id = "custom-${System.currentTimeMillis()}")
                settingsRepository.saveCustomThemeBundle(unique, applyNow = true)
                _statusBanner.value = st.themeImportedMsg(unique.name)
            } else {
                _statusBanner.value = st.themeImportInvalidMsg
            }
        }
    }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepository.setLanguage(lang) }
    fun setSaveMode(mode: SaveMode) = viewModelScope.launch { settingsRepository.setSaveMode(mode) }
    fun setAutoSave(enabled: Boolean, sec: Int) = viewModelScope.launch { settingsRepository.setAutoSave(enabled, sec) }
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
            settingsRepository.setWorkspaceTreeUri(uri.toString())
            syncWorkspaceFolderNow(silent = false)
        }
    }

    fun dismissWorkspacePrompt() {
        viewModelScope.launch { settingsRepository.setWorkspacePromptDismissed(true) }
    }

    fun syncWorkspaceFolderNow(silent: Boolean = false) {
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            val treeUri = s.workspaceTreeUri ?: return@launch
            if (!WorkspaceSyncManager.hasValidTreePermission(app, treeUri)) {
                if (!silent) _statusBanner.value = "Workspace folder permission expired; please re-link in Settings."
                return@launch
            }
            _isSyncingWorkspace.value = true
            val summary = WorkspaceSyncManager.syncWorkspace(app, treeUri, repository, renderCache)
            _isSyncingWorkspace.value = false
            refreshStorageStats()
            if (!silent) {
                if (summary.error != null) {
                    _statusBanner.value = summary.error
                } else {
                    _statusBanner.value = "Workspace synced (+${summary.addedCount} / updated ${summary.updatedCount})"
                }
            }
        }
    }

    fun onAppResumed() {
        viewModelScope.launch {
            syncWorkspaceFolderNow(silent = true)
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
        viewModelScope.launch {
            when (val auth = GoogleDriveSyncManager.authorizeDriveAccess(activity)) {
                is DriveAuthOutcome.NeedsResolution -> _pendingDriveResolution.value = auth.pendingIntent
                is DriveAuthOutcome.Error -> _statusBanner.value = auth.message
                is DriveAuthOutcome.Authorized -> {
                    _isCloudBusy.value = true
                    val (_, devName) = settingsRepository.ensureDeviceIdentity("${Build.MANUFACTURER} ${Build.MODEL}")
                    val docs = repository.getAllActiveDocsSnapshot()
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
