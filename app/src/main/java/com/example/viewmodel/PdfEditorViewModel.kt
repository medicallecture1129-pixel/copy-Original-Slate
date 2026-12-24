package com.example.viewmodel

import android.app.Application
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NotePdfApp
import com.example.core.i18n.AppLanguage
import com.example.data.local.CrashRecoveryBundle
import com.example.data.local.SerializedUndoEntry
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.SaveMode
import com.example.data.local.entity.AudioNoteEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.PenPresetEntity
import com.example.data.local.entity.SavedSignatureEntity
import com.example.data.local.entity.VersionSnapshotEntity
import com.example.model.AnnotationType
import com.example.model.HighlighterMode
import com.example.model.NormalizedSearchRect
import com.example.model.NotebookCoverStyle
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.model.PageLayoutConfig
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.model.PdfFormField
import com.example.model.PdfSearchHit
import com.example.model.PdfTextSpan
import com.example.model.PdfTocEntry
import com.example.model.PenStyle
import com.example.model.SelectionMode
import com.example.model.ShapeKind
import com.example.model.StrokeDashStyle
import com.example.model.TextAlignChoice
import com.example.model.TextFontChoice
import com.example.model.TextVerticalAlign
import com.example.pdf.AiStudyTask
import com.example.pdf.AiUiState
import com.example.pdf.DetectedImportFormat
import com.example.pdf.MergeInputSource
import com.example.pdf.MergeOutcome
import com.example.pdf.OcrAndAiService
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.PdfRenderCache
import com.example.pdf.SaveResult
import com.example.sync.SlatePackageManager
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.hypot
import kotlin.math.sqrt

enum class EditorSaveState { SAVED, SAVING, UNSAVED, FAILED }

enum class FormatSaveChoice { SAME_FOLDER_PDF, SYNC_FOLDER, CHOOSE_LOCATION }

data class FormatSavePrompt(
    val docName: String,
    val sourceFormat: String,
    val targetPdfName: String,
    val canSaveSameFolder: Boolean
)

data class SaveConflictPrompt(
    val originLabel: String,
    val diskModifiedAt: Long
)

enum class EditorTool {
    SELECT,
    PAN_READ,
    PEN,
    HIGHLIGHTER,
    ERASER,
    ERASER_STROKE,
    ERASER_PIXEL,
    TEXT_BOX,
    STICKY_NOTE,
    SHAPE,
    LASSO_SELECT,
    RECT_SELECT,
    STROKE_SELECT,
    EYEDROPPER,
    IMAGE,
    SIGNATURE,
    STAMP,
    STICKER,
    INTERNAL_LINK,
    VOICE_NOTE,
    FORM_FILL,
    LASER_POINTER
}

data class PageClipboardItem(
    val sourceFile: File,
    val sourcePageIndices: List<Int>,
    val annotationsByOffset: Map<Int, List<PageAnnotation>>,
    val backgroundsByOffset: Map<Int, PageBackgroundSpec> = emptyMap(),
    val isCut: Boolean
)

sealed interface GlobalUndoEntry {
    val actionPageIndex: Int

    data class AnnotationChange(
        val annotations: List<PageAnnotation>,
        val pageBackgrounds: Map<Int, PageBackgroundSpec>,
        override val actionPageIndex: Int
    ) : GlobalUndoEntry

    data class PageOpChange(
        val backupPdfFile: File,
        val annotations: List<PageAnnotation>,
        val pageBackgrounds: Map<Int, PageBackgroundSpec>,
        val pageCount: Int,
        override val actionPageIndex: Int
    ) : GlobalUndoEntry
}

class PdfEditorViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NotePdfApp
    val repository = app.repository
    val settingsRepository = app.settingsRepository
    val renderCache = PdfRenderCache()

    private val _document = MutableStateFlow<DocumentEntity?>(null)
    val document: StateFlow<DocumentEntity?> = _document.asStateFlow()

    private val _annotations = MutableStateFlow<List<PageAnnotation>>(emptyList())
    val annotations: StateFlow<List<PageAnnotation>> = _annotations.asStateFlow()

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    private val _explicitJumpTick = MutableStateFlow(0L)
    val explicitJumpTick: StateFlow<Long> = _explicitJumpTick.asStateFlow()

    private val _pageCount = MutableStateFlow(1)
    val pageCount: StateFlow<Int> = _pageCount.asStateFlow()

    // Global cross-page Undo/Redo timeline (annotations, backgrounds, and page operations)
    private val globalUndoStack = ArrayDeque<GlobalUndoEntry>()
    private val globalRedoStack = ArrayDeque<GlobalUndoEntry>()
    private var isUndoRedoBusy = false

    // Snapshot of the last saved annotation state, so undo/redo landing exactly
    // back on it can clear the unsaved flag instead of staying dirty forever.
    private var savedAnnotationsSnapshot: List<PageAnnotation>? = null
    private var savedBackgroundsSnapshot: Map<Int, PageBackgroundSpec>? = null

    // One eraser drag = one undo entry. The session is armed on pointer-down and
    // the undo snapshot is pushed lazily on the first actual erase, so touching
    // empty canvas with the eraser never wipes the redo stack.
    private var eraseSessionActive = false
    private var eraseSessionUndoPushed = false
    private var eraseSessionPageIndex = 0

    // Serializes structural page operations; a second one is refused with a
    // message instead of racing the first on the same PDF file.
    private val pageOpMutex = Mutex()
    @Volatile private var pageOpBusy = false

    private fun launchPageOp(block: suspend () -> Unit) {
        if (_readOnlyMode.value) {
            _editorMessage.value = "Read-only mode — page changes are disabled"
            return
        }
        if (pageOpBusy || isUndoRedoBusy) {
            _editorMessage.value = "Another page operation is still running — please wait"
            return
        }
        pageOpBusy = true
        viewModelScope.launch {
            try {
                pageOpMutex.withLock { block() }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                _editorMessage.value = "Page operation failed: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                pageOpBusy = false
            }
        }
    }

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    // Tool & drawing configuration
    private val _activeTool = MutableStateFlow(EditorTool.PEN)
    val activeTool: StateFlow<EditorTool> = _activeTool.asStateFlow()

    private val _penStyle = MutableStateFlow(PenStyle.BALLPOINT)
    val penStyle: StateFlow<PenStyle> = _penStyle.asStateFlow()

    private val _highlighterMode = MutableStateFlow(HighlighterMode.FREEHAND)
    val highlighterMode: StateFlow<HighlighterMode> = _highlighterMode.asStateFlow()

    private val _shapeKind = MutableStateFlow(ShapeKind.RECTANGLE)
    val shapeKind: StateFlow<ShapeKind> = _shapeKind.asStateFlow()

    private val _dashStyle = MutableStateFlow(StrokeDashStyle.SOLID)
    val dashStyle: StateFlow<StrokeDashStyle> = _dashStyle.asStateFlow()

    // Default active color updated to crisp cobalt (#2563EB)
    private val _activeColor = MutableStateFlow(0xFF2563EB.toInt())
    val activeColor: StateFlow<Int> = _activeColor.asStateFlow()

    private val _fillColor = MutableStateFlow<Int?>(null)
    val fillColor: StateFlow<Int?> = _fillColor.asStateFlow()

    private val _strokeWidth = MutableStateFlow(3.5f)
    val strokeWidth: StateFlow<Float> = _strokeWidth.asStateFlow()

    private val _opacity = MutableStateFlow(1.0f)
    val opacity: StateFlow<Float> = _opacity.asStateFlow()

    private val _selectedAnnotationIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedAnnotationIds: StateFlow<Set<String>> = _selectedAnnotationIds.asStateFlow()

    // Independent tool settings (Section C)
    private val _eraserIsPixel = MutableStateFlow(false)
    val eraserIsPixel: StateFlow<Boolean> = _eraserIsPixel.asStateFlow()

    private val _eraserSize = MutableStateFlow(18f)
    val eraserSize: StateFlow<Float> = _eraserSize.asStateFlow()

    private val _erasePen = MutableStateFlow(true)
    val erasePen: StateFlow<Boolean> = _erasePen.asStateFlow()

    private val _eraseHighlighter = MutableStateFlow(true)
    val eraseHighlighter: StateFlow<Boolean> = _eraseHighlighter.asStateFlow()

    private val _eraseShape = MutableStateFlow(true)
    val eraseShape: StateFlow<Boolean> = _eraseShape.asStateFlow()

    private val _eraseText = MutableStateFlow(true)
    val eraseText: StateFlow<Boolean> = _eraseText.asStateFlow()

    private val _eraseOther = MutableStateFlow(true)
    val eraseOther: StateFlow<Boolean> = _eraseOther.asStateFlow()

    private val _eraseImage = MutableStateFlow(true)
    val eraseImage: StateFlow<Boolean> = _eraseImage.asStateFlow()

    private val _eraseSticker = MutableStateFlow(true)
    val eraseSticker: StateFlow<Boolean> = _eraseSticker.asStateFlow()

    private val _eraseStickyNote = MutableStateFlow(true)
    val eraseStickyNote: StateFlow<Boolean> = _eraseStickyNote.asStateFlow()

    private val _eraseLink = MutableStateFlow(true)
    val eraseLink: StateFlow<Boolean> = _eraseLink.asStateFlow()

    private val _eraseStamp = MutableStateFlow(true)
    val eraseStamp: StateFlow<Boolean> = _eraseStamp.asStateFlow()

    private val _eraseSignature = MutableStateFlow(true)
    val eraseSignature: StateFlow<Boolean> = _eraseSignature.asStateFlow()

    private val _laserColorArgb = MutableStateFlow(0xFFEF4444.toInt())
    val laserColorArgb: StateFlow<Int> = _laserColorArgb.asStateFlow()

    private val _laserWidth = MutableStateFlow(6f)
    val laserWidth: StateFlow<Float> = _laserWidth.asStateFlow()

    private val _laserFadeSec = MutableStateFlow(1.5f)
    val laserFadeSec: StateFlow<Float> = _laserFadeSec.asStateFlow()

    private val _laserPointOnly = MutableStateFlow(false)
    val laserPointOnly: StateFlow<Boolean> = _laserPointOnly.asStateFlow()

    private val _laserBlink = MutableStateFlow(true)
    val laserBlink: StateFlow<Boolean> = _laserBlink.asStateFlow()

    private val _shapeFillOpacity = MutableStateFlow(0.55f)
    val shapeFillOpacity: StateFlow<Float> = _shapeFillOpacity.asStateFlow()

    private val _penColorArgb = MutableStateFlow(0xFF2563EB.toInt())
    val penColorArgb: StateFlow<Int> = _penColorArgb.asStateFlow()

    private val _highlighterColorArgb = MutableStateFlow(0xFFFDE047.toInt())
    val highlighterColorArgb: StateFlow<Int> = _highlighterColorArgb.asStateFlow()

    private val _highlighterOpacity = MutableStateFlow(0.42f)
    val highlighterOpacity: StateFlow<Float> = _highlighterOpacity.asStateFlow()

    private val _hlWaveAmplitude = MutableStateFlow(1.0f)
    val hlWaveAmplitude: StateFlow<Float> = _hlWaveAmplitude.asStateFlow()

    private val _shapeColorArgb = MutableStateFlow(0xFF2563EB.toInt())
    val shapeColorArgb: StateFlow<Int> = _shapeColorArgb.asStateFlow()

    private val _shapeFillColorArgb = MutableStateFlow<Int?>(null)
    val shapeFillColorArgb: StateFlow<Int?> = _shapeFillColorArgb.asStateFlow()

    private val _shapeShowCenterPoint = MutableStateFlow(false)
    val shapeShowCenterPoint: StateFlow<Boolean> = _shapeShowCenterPoint.asStateFlow()

    private val _shapeShowIncircle = MutableStateFlow(false)
    val shapeShowIncircle: StateFlow<Boolean> = _shapeShowIncircle.asStateFlow()

    private val _shapeShowCircumcircle = MutableStateFlow(false)
    val shapeShowCircumcircle: StateFlow<Boolean> = _shapeShowCircumcircle.asStateFlow()

    private val _shapeAutoMode = MutableStateFlow(false)
    val shapeAutoMode: StateFlow<Boolean> = _shapeAutoMode.asStateFlow()

    private val _selectIsLasso = MutableStateFlow(false)
    val selectIsLasso: StateFlow<Boolean> = _selectIsLasso.asStateFlow()

    private val _selectionMode = MutableStateFlow(SelectionMode.BOX)
    val selectionMode: StateFlow<SelectionMode> = _selectionMode.asStateFlow()

    private val _textFontChoice = MutableStateFlow(TextFontChoice.NOTO_SANS_BENGALI)
    val textFontChoice: StateFlow<TextFontChoice> = _textFontChoice.asStateFlow()

    private val _textSizeSp = MutableStateFlow(16f)
    val textSizeSp: StateFlow<Float> = _textSizeSp.asStateFlow()

    private val _textColorArgb = MutableStateFlow(0xFF0F172A.toInt())
    val textColorArgb: StateFlow<Int> = _textColorArgb.asStateFlow()

    private val _textBold = MutableStateFlow(false)
    val textBold: StateFlow<Boolean> = _textBold.asStateFlow()

    private val _textItalic = MutableStateFlow(false)
    val textItalic: StateFlow<Boolean> = _textItalic.asStateFlow()

    private val _textUnderline = MutableStateFlow(false)
    val textUnderline: StateFlow<Boolean> = _textUnderline.asStateFlow()

    private val _textAlign = MutableStateFlow(TextAlignChoice.LEFT)
    val textAlign: StateFlow<TextAlignChoice> = _textAlign.asStateFlow()

    private val _textVerticalAlign = MutableStateFlow(TextVerticalAlign.TOP)
    val textVerticalAlign: StateFlow<TextVerticalAlign> = _textVerticalAlign.asStateFlow()

    private val _textHighlightColorArgb = MutableStateFlow<Int?>(null)
    val textHighlightColorArgb: StateFlow<Int?> = _textHighlightColorArgb.asStateFlow()

    private val _textBoxBgArgb = MutableStateFlow<Int?>(null)
    val textBoxBgArgb: StateFlow<Int?> = _textBoxBgArgb.asStateFlow()

    private val _textBoxBgOpacity = MutableStateFlow(1.0f)
    val textBoxBgOpacity: StateFlow<Float> = _textBoxBgOpacity.asStateFlow()

    private val _textBoxBorderColorArgb = MutableStateFlow<Int?>(null)
    val textBoxBorderColorArgb: StateFlow<Int?> = _textBoxBorderColorArgb.asStateFlow()

    private val _textBoxBorderWidth = MutableStateFlow(1.5f)
    val textBoxBorderWidth: StateFlow<Float> = _textBoxBorderWidth.asStateFlow()

    private val _cleanRenderFile = MutableStateFlow<File?>(null)
    val cleanRenderFile: StateFlow<File?> = _cleanRenderFile.asStateFlow()

    // Cached per-tool settings in memory so switching tools is instantaneous
    private var penColorCache: Int = 0xFF2563EB.toInt()
    private var penWidthCache: Float = 3.5f
    private var penOpacityCache: Float = 1.0f
    private var hlColorCache: Int = 0xFFFDE047.toInt()
    private var hlWidthCache: Float = 20f
    private var hlOpacityCache: Float = 0.42f
    private var shapeColorCache: Int = 0xFF2563EB.toInt()
    private var shapeFillCache: Int? = null
    private var shapeWidthCache: Float = 3.5f

    private var annotationClipboard: List<PageAnnotation> = emptyList()
    private val _hasAnnotationClipboard = MutableStateFlow(false)
    val hasAnnotationClipboard: StateFlow<Boolean> = _hasAnnotationClipboard.asStateFlow()

    private var pageClipboard: PageClipboardItem? = null

    private val _hasPageClipboard = MutableStateFlow(false)
    val hasPageClipboard: StateFlow<Boolean> = _hasPageClipboard.asStateFlow()

    private val _docPageLayout = MutableStateFlow(PageLayoutConfig())
    val docPageLayout: StateFlow<PageLayoutConfig> = _docPageLayout.asStateFlow()

    // View & UI states
    private val _verticalScrollMode = MutableStateFlow(true)
    val verticalScrollMode: StateFlow<Boolean> = _verticalScrollMode.asStateFlow()

    private val _nightMode = MutableStateFlow(false)
    val nightMode: StateFlow<Boolean> = _nightMode.asStateFlow()

    private val _orientationLocked = MutableStateFlow(false)
    val orientationLocked: StateFlow<Boolean> = _orientationLocked.asStateFlow()

    private val _readOnlyMode = MutableStateFlow(false)
    val readOnlyMode: StateFlow<Boolean> = _readOnlyMode.asStateFlow()

    private val _presentationMode = MutableStateFlow(false)
    val presentationMode: StateFlow<Boolean> = _presentationMode.asStateFlow()

    private val _gridSnapEnabled = MutableStateFlow(false)
    val gridSnapEnabled: StateFlow<Boolean> = _gridSnapEnabled.asStateFlow()

    private val _showRuler = MutableStateFlow(false)
    val showRuler: StateFlow<Boolean> = _showRuler.asStateFlow()

    private val _showProtractor = MutableStateFlow(false)
    val showProtractor: StateFlow<Boolean> = _showProtractor.asStateFlow()

    private val _zoomToWrite = MutableStateFlow(false)
    val zoomToWrite: StateFlow<Boolean> = _zoomToWrite.asStateFlow()

    private val _showQuickPenBar = MutableStateFlow(true)
    val showQuickPenBar: StateFlow<Boolean> = _showQuickPenBar.asStateFlow()

    private val _splitScreenDoc = MutableStateFlow<DocumentEntity?>(null)
    val splitScreenDoc: StateFlow<DocumentEntity?> = _splitScreenDoc.asStateFlow()

    // Base PDF structural invalidation counter (ONLY incremented on structural page edits / night mode, NEVER on ink strokes)
    private val _pdfPageRevision = MutableStateFlow(0)
    val pdfPageRevision: StateFlow<Int> = _pdfPageRevision.asStateFlow()

    // Per-page aspect ratios & text spans for proportional thumbnails & text-snap highlighter
    private val _pageAspectRatios = MutableStateFlow<List<Float>>(emptyList())
    val pageAspectRatios: StateFlow<List<Float>> = _pageAspectRatios.asStateFlow()

    private val _pageTextSpans = MutableStateFlow<Map<Int, List<PdfTextSpan>>>(emptyMap())
    val pageTextSpans: StateFlow<Map<Int, List<PdfTextSpan>>> = _pageTextSpans.asStateFlow()

    // Document metadata
    private val _tocEntries = MutableStateFlow<List<PdfTocEntry>>(emptyList())
    val tocEntries: StateFlow<List<PdfTocEntry>> = _tocEntries.asStateFlow()

    private val _formFields = MutableStateFlow<List<PdfFormField>>(emptyList())
    val formFields: StateFlow<List<PdfFormField>> = _formFields.asStateFlow()

    private val _pageTextMap = MutableStateFlow<Map<Int, String>>(emptyMap())
    val pageTextMap: StateFlow<Map<Int, String>> = _pageTextMap.asStateFlow()

    private val _inPdfSearchMatches = MutableStateFlow<List<Int>>(emptyList())
    val inPdfSearchMatches: StateFlow<List<Int>> = _inPdfSearchMatches.asStateFlow()

    private val _searchHits = MutableStateFlow<List<PdfSearchHit>>(emptyList())
    val searchHits: StateFlow<List<PdfSearchHit>> = _searchHits.asStateFlow()

    private val _activeSearchHitIndex = MutableStateFlow(-1)
    val activeSearchHitIndex: StateFlow<Int> = _activeSearchHitIndex.asStateFlow()

    private var lastSearchQuery: String = ""

    private val _bookmarks = MutableStateFlow<List<BookmarkEntity>>(emptyList())
    val bookmarks: StateFlow<List<BookmarkEntity>> = _bookmarks.asStateFlow()

    private val _audioNotes = MutableStateFlow<List<AudioNoteEntity>>(emptyList())
    val audioNotes: StateFlow<List<AudioNoteEntity>> = _audioNotes.asStateFlow()

    private val _versions = MutableStateFlow<List<VersionSnapshotEntity>>(emptyList())
    val versions: StateFlow<List<VersionSnapshotEntity>> = _versions.asStateFlow()

    val penPresets: StateFlow<List<PenPresetEntity>> = repository.penPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedSignatures: StateFlow<List<SavedSignatureEntity>> = repository.savedSignatures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pendingCrashDraft = MutableStateFlow<CrashRecoveryBundle?>(null)
    val pendingCrashDraft: StateFlow<CrashRecoveryBundle?> = _pendingCrashDraft.asStateFlow()

    private val _saveState = MutableStateFlow(EditorSaveState.SAVED)
    val saveState: StateFlow<EditorSaveState> = _saveState.asStateFlow()

    private val _saveEvent = MutableStateFlow<SaveResult?>(null)
    val saveEvent: StateFlow<SaveResult?> = _saveEvent.asStateFlow()

    private val _editorMessage = MutableStateFlow<String?>(null)
    val editorMessage: StateFlow<String?> = _editorMessage.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _pageBackgrounds = MutableStateFlow<Map<Int, PageBackgroundSpec>>(emptyMap())
    val pageBackgrounds: StateFlow<Map<Int, PageBackgroundSpec>> = _pageBackgrounds.asStateFlow()

    private val _importProgressMessage = MutableStateFlow<String?>(null)
    val importProgressMessage: StateFlow<String?> = _importProgressMessage.asStateFlow()

    private val _importProgressPercent = MutableStateFlow<Int?>(null)
    val importProgressPercent: StateFlow<Int?> = _importProgressPercent.asStateFlow()

    private val _saveProgressPercent = MutableStateFlow<Int?>(null)
    val saveProgressPercent: StateFlow<Int?> = _saveProgressPercent.asStateFlow()

    private val _isTtsSpeaking = MutableStateFlow(false)
    val isTtsSpeaking: StateFlow<Boolean> = _isTtsSpeaking.asStateFlow()

    private var textToSpeech: TextToSpeech? = null
    private var ttsReady: Boolean = false

    private val _hasUnsavedChanges = MutableStateFlow(false)
    val hasUnsavedChanges: StateFlow<Boolean> = _hasUnsavedChanges.asStateFlow()

    /**
     * Bumped on every edit (see markDirtyAndScheduleAutoSave). A save snapshots
     * this value at start; when it finishes it may only clear the unsaved flag
     * if the generation is unchanged — otherwise the user drew during the save
     * and those newer edits are still unsaved.
     */
    private val editGeneration = AtomicLong(0L)

    /**
     * True while a stroke/gesture is actively writing on the canvas.
     * Auto-save waits for this to clear (see awaitWritingIdle) so a save
     * never lands mid-stroke and interferes with writing.
     */
    @Volatile
    var isWritingActive: Boolean = false
        private set

    fun setWritingActive(active: Boolean) {
        isWritingActive = active
    }

    /** Poll until writing stops, capped so a stuck flag cannot block saving forever. */
    private suspend fun awaitWritingIdle(maxWaitMs: Long = 30_000L) {
        var waitedMs = 0L
        while (isWritingActive && waitedMs < maxWaitMs) {
            delay(300L)
            waitedMs += 300L
        }
    }

    /** Guards disposeSplitPane() so a second dispose is a no-op. */
    private val splitPaneDisposed = AtomicBoolean(false)

    /** Clears unsaved state only if nothing was edited since [generationAtSaveStart]. Returns true if cleared. */
    private fun clearUnsavedIfUnchanged(generationAtSaveStart: Long): Boolean {
        val unchanged = editGeneration.get() == generationAtSaveStart
        if (unchanged) {
            savedAnnotationsSnapshot = _annotations.value
            savedBackgroundsSnapshot = _pageBackgrounds.value
            _hasUnsavedChanges.value = false
            _saveState.value = EditorSaveState.SAVED
        } else {
            _hasUnsavedChanges.value = true
            _saveState.value = EditorSaveState.UNSAVED
        }
        return unchanged
    }

    private val _workingPdfPath = MutableStateFlow<String?>(null)
    val workingPdfPath: StateFlow<String?> = _workingPdfPath.asStateFlow()

    private val _autoSaveBanner = MutableStateFlow<String?>(null)
    val autoSaveBanner: StateFlow<String?> = _autoSaveBanner.asStateFlow()

    private val _pendingConflict = MutableStateFlow<SaveConflictPrompt?>(null)
    val pendingConflict: StateFlow<SaveConflictPrompt?> = _pendingConflict.asStateFlow()

    private val _pendingFormatSave = MutableStateFlow<FormatSavePrompt?>(null)
    val pendingFormatSave: StateFlow<FormatSavePrompt?> = _pendingFormatSave.asStateFlow()

    private val _limitedModeReason = MutableStateFlow<String?>(null)
    val limitedModeReason: StateFlow<String?> = _limitedModeReason.asStateFlow()

    private var activeOwningSecureFolderId: String? = null
    private var autoSaveJob: Job? = null
    private var incrementalDebounceJob: Job? = null
    private var autoSaveBannerJob: Job? = null
    private var draftDebounceJob: Job? = null
    private var searchJob: Job? = null
    private var loadJob: Job? = null
    private var metadataJob: Job? = null
    private val docCollectorJobs = mutableListOf<Job>()
    private val _coverStyle = MutableStateFlow(NotebookCoverStyle.NONE)
    val coverStyle: StateFlow<NotebookCoverStyle> = _coverStyle.asStateFlow()
    private val saveMutex = Mutex()
    private var studyStartTimeMs = System.currentTimeMillis()
    private val visitedPages = mutableSetOf<Int>()

    private fun workingPdfFileFor(doc: DocumentEntity): File {
        if (doc.isSecureLocked) {
            _workingPdfPath.value?.takeIf { it.isNotBlank() }?.let { return File(it) }
        }
        return File(doc.filePath)
    }

    /** Secure-vault plaintext must never leave the vault: no extract, share,
     *  export or transfer of a secure doc, in any format. */
    private fun blockIfSecure(doc: DocumentEntity): Boolean {
        if (!doc.isSecureLocked) return false
        _editorMessage.value = "Secure-folder files cannot be shared or exported"
        return true
    }

    private suspend fun resolveOwningSecureFolderId(folderId: String?): String? {
        if (folderId.isNullOrBlank()) return null
        val all = repository.getAllFoldersSnapshot().associateBy { it.id }
        var cur: String? = folderId
        while (!cur.isNullOrBlank()) {
            val f = all[cur] ?: break
            if (f.isLocked && f.isSecureLocked) return f.id
            cur = f.parentId
        }
        return null
    }

    private fun markDirtyAndScheduleAutoSave() {
        editGeneration.incrementAndGet()
        _hasUnsavedChanges.value = true
        _saveState.value = EditorSaveState.UNSAVED
        incrementalDebounceJob?.cancel()
        incrementalDebounceJob = viewModelScope.launch {
            delay(3000L)
            awaitWritingIdle()
            val s = settingsRepository.settingsFlow.first()
            val doc = _document.value
            if (_hasUnsavedChanges.value && doc != null && !_readOnlyMode.value && s.autoSaveEnabled && s.incrementalAutoSaveEnabled) {
                saveDocumentInternal(
                    isAutoSave = true,
                    overrideSaveMode = SaveMode.EDITABLE,
                    showProgressDialog = false,
                    preferIncremental = true
                )
            }
        }
    }

    fun loadDocument(docId: String, initialPage: Int? = null) {
        // Cancel the previous load and its collectors first: a slow load of
        // doc A must never land after doc B and overwrite B's state, and
        // A's bookmark/audio/version collectors must not keep writing.
        loadJob?.cancel()
        metadataJob?.cancel()
        docCollectorJobs.forEach { it.cancel() }
        docCollectorJobs.clear()
        searchJob?.cancel()
        loadJob = viewModelScope.launch {
            clearUndoRedoStacks(deleteFiles = false)
            incrementalDebounceJob?.cancel()
            draftDebounceJob?.cancel()
            // Clipboards hold page/annotation content of the previous doc;
            // carrying them across docs would paste one doc's (possibly
            // secure) pages into another.
            pageClipboard = null
            _hasPageClipboard.value = false
            annotationClipboard = emptyList()
            _hasAnnotationClipboard.value = false
            // Clear every per-document state so the previous doc's content
            // is never shown/saved against the new doc while it loads.
            _document.value = null
            _annotations.value = emptyList()
            _pageBackgrounds.value = emptyMap()
            _selectedAnnotationIds.value = emptySet()
            _bookmarks.value = emptyList()
            _audioNotes.value = emptyList()
            _versions.value = emptyList()
            _tocEntries.value = emptyList()
            _formFields.value = emptyList()
            _pageTextMap.value = emptyMap()
            _pageTextSpans.value = emptyMap()
            _pageAspectRatios.value = emptyList()
            _searchHits.value = emptyList()
            _inPdfSearchMatches.value = emptyList()
            _activeSearchHitIndex.value = -1
            lastSearchQuery = ""
            _pendingCrashDraft.value = null
            _pendingConflict.value = null
            _pendingFormatSave.value = null
            _limitedModeReason.value = null
            _cleanRenderFile.value = null
            _workingPdfPath.value = null
            _coverStyle.value = NotebookCoverStyle.NONE
            _hasUnsavedChanges.value = false
            _saveState.value = EditorSaveState.SAVED
            savedAnnotationsSnapshot = emptyList()
            savedBackgroundsSnapshot = emptyMap()
            val doc = repository.getDocumentById(docId) ?: return@launch
            if (!isActive) return@launch

            val secureOwnerId = if (doc.isSecureLocked) resolveOwningSecureFolderId(doc.folderId) else null
            activeOwningSecureFolderId = secureOwnerId
            val file: File = if (doc.isSecureLocked) {
                val decrypted = secureOwnerId?.let { repository.decryptSecureDocToCache(doc, it) }
                if (decrypted == null || !decrypted.exists()) {
                    _document.value = doc
                    _readOnlyMode.value = true
                    _workingPdfPath.value = null
                    _editorMessage.value = "Encrypted vault folder is locked. Unlock to open."
                    return@launch
                }
                decrypted
            } else {
                File(doc.filePath)
            }
            if (!isActive) return@launch
            _workingPdfPath.value = file.absolutePath

            val pages = PdfDocumentEngine.getPageCount(file)
            val startPage = (initialPage ?: doc.lastOpenedPage).coerceIn(0, (pages - 1).coerceAtLeast(0))

            repository.updateDocument(doc.copy(lastOpenedAt = System.currentTimeMillis()))

            val savedAnns = repository.getPageAnnotations(docId)
            val embedded = PdfDocumentEngine.extractEmbeddedMetadata(file)
            val embeddedAnns = if (savedAnns.isEmpty()) embedded.annotations else emptyList()
            val initialAnns = savedAnns.ifEmpty { embeddedAnns }

            // Load independent per-tool & default page layout settings from DataStore
            val s = settingsRepository.settingsFlow.first()
            val defaultLayoutFromSettings = PageLayoutConfig(
                pageSize = runCatching { PageSizeOption.valueOf(s.defaultPageSize) }.getOrDefault(PageSizeOption.A4),
                orientation = runCatching { PageOrientation.valueOf(s.defaultPageOrientation) }.getOrDefault(PageOrientation.PORTRAIT),
                template = runCatching { PageTemplate.valueOf(s.defaultPagePattern) }.getOrDefault(PageTemplate.RULED),
                pageColorArgb = s.pageBgColorArgb
            )

            // Detect Limited Mode for Open-With PDFs when MANAGE_EXTERNAL_STORAGE or writable URI is missing
            if (doc.originType == DocumentOrigin.OPEN_WITH.name && doc.sourceFormat == "PDF") {
                val hasDirectDisk = PdfDocumentEngine.hasManageAllFilesPermission() &&
                    !doc.resolvedPath.isNullOrBlank() &&
                    File(doc.resolvedPath).exists()
                val hasWritableSaf = !doc.safDocumentUri.isNullOrBlank() ||
                    (!doc.originUri.isNullOrBlank() && PdfDocumentEngine.canWriteToUri(app, Uri.parse(doc.originUri)))
                _limitedModeReason.value = if (!hasDirectDisk && !hasWritableSaf) {
                    if (s.language == AppLanguage.BANGLA) {
                        "সীমিত মোড: সরাসরি সেভের পারমিশন নেই — Save as Copy বা Choose Location ব্যবহার করুন"
                    } else {
                        "Limited Mode: Direct file overwrite unavailable — use Save as Copy or Choose Location"
                    }
                } else {
                    null
                }
            } else {
                _limitedModeReason.value = null
            }

            if (!isActive) return@launch
            _coverStyle.value = PdfDocumentEngine.readCoverStyle(file)
            _pageCount.value = pages
            _currentPageIndex.value = startPage
            if (startPage > 0) _explicitJumpTick.value++
            _verticalScrollMode.value = s.verticalScrollMode
            _readOnlyMode.value = doc.isReadOnly
            _annotations.value = initialAnns
            _pageBackgrounds.value = embedded.pageBackgrounds
            savedAnnotationsSnapshot = initialAnns
            savedBackgroundsSnapshot = embedded.pageBackgrounds
            _docPageLayout.value = embedded.pageLayout ?: defaultLayoutFromSettings
            _hasUnsavedChanges.value = false
            _saveState.value = EditorSaveState.SAVED
            _document.value = doc
            visitedPages.clear()
            visitedPages.add(startPage)
            studyStartTimeMs = System.currentTimeMillis()

            // Crash recovery check (§6): annotations + backgrounds + global undo/redo stack
            val draft = repository.loadCrashDraftBundle(docId)
            if (draft != null && (draft.annotations != initialAnns ||
                    draft.pageBackgrounds != embedded.pageBackgrounds ||
                    draft.undoStack.isNotEmpty() ||
                    draft.redoStack.isNotEmpty())
            ) {
                _pendingCrashDraft.value = draft
            }
            _penStyle.value = runCatching { PenStyle.valueOf(s.defaultPenStyle) }.getOrDefault(PenStyle.BALLPOINT)
            penColorCache = s.defaultPenColor
            penWidthCache = s.defaultPenWidth
            penOpacityCache = s.defaultPenOpacity
            _penColorArgb.value = penColorCache

            _highlighterMode.value = runCatching { HighlighterMode.valueOf(s.hlMode) }.getOrDefault(HighlighterMode.FREEHAND)
            hlColorCache = s.hlColorArgb
            hlWidthCache = s.hlWidth
            hlOpacityCache = s.hlOpacity
            _highlighterColorArgb.value = hlColorCache
            _highlighterOpacity.value = hlOpacityCache
            _hlWaveAmplitude.value = s.hlWaveAmplitude.coerceIn(0.4f, 2.5f)

            _eraserIsPixel.value = s.eraserIsPixel
            _eraserSize.value = s.eraserSize
            _erasePen.value = s.erasePen
            _eraseHighlighter.value = s.eraseHighlighter
            _eraseShape.value = s.eraseShape
            _eraseText.value = s.eraseText
            _eraseOther.value = s.eraseOther
            _eraseImage.value = s.eraseImage
            _eraseSticker.value = s.eraseSticker
            _eraseStickyNote.value = s.eraseStickyNote
            _eraseLink.value = s.eraseLink
            _eraseStamp.value = s.eraseStamp
            _eraseSignature.value = s.eraseSignature

            _laserColorArgb.value = s.laserColorArgb
            _laserWidth.value = s.laserWidth
            _laserFadeSec.value = s.laserFadeSec
            _laserPointOnly.value = s.laserPointOnly
            _laserBlink.value = s.laserBlink

            _shapeKind.value = runCatching { ShapeKind.valueOf(s.shapeKindName) }.getOrDefault(ShapeKind.RECTANGLE)
            shapeColorCache = s.shapeColorArgb
            shapeFillCache = s.shapeFillArgb
            _shapeColorArgb.value = shapeColorCache
            _shapeFillColorArgb.value = shapeFillCache
            _shapeFillOpacity.value = s.shapeFillOpacity
            shapeWidthCache = s.shapeWidth
            _dashStyle.value = runCatching { StrokeDashStyle.valueOf(s.shapeDashName) }.getOrDefault(StrokeDashStyle.SOLID)
            _shapeShowCenterPoint.value = false
            _shapeShowIncircle.value = false
            _shapeShowCircumcircle.value = false
            _shapeAutoMode.value = false

            _textFontChoice.value = runCatching { TextFontChoice.valueOf(s.textFontName) }.getOrDefault(TextFontChoice.ARIAL_SANS)
            _textSizeSp.value = s.textSizeSp
            _textColorArgb.value = s.textColorArgb
            _textBold.value = s.textBold
            _textItalic.value = s.textItalic
            _textUnderline.value = s.textUnderline
            _textAlign.value = runCatching { TextAlignChoice.valueOf(s.textAlignName) }.getOrDefault(TextAlignChoice.LEFT)
            _textVerticalAlign.value = runCatching { TextVerticalAlign.valueOf(s.textVerticalAlignName) }.getOrDefault(TextVerticalAlign.TOP)
            _textHighlightColorArgb.value = s.textHighlightColorArgb
            _textBoxBgArgb.value = s.textBoxBgArgb
            _textBoxBgOpacity.value = s.textBoxBgOpacity
            _textBoxBorderColorArgb.value = s.textBoxBorderColorArgb
            _textBoxBorderWidth.value = s.textBoxBorderWidth
            val loadedSelMode = runCatching { SelectionMode.valueOf(s.selectionModeName) }.getOrDefault(
                if (s.selectIsLasso) SelectionMode.LASSO else SelectionMode.BOX
            )
            _selectionMode.value = loadedSelMode
            _selectIsLasso.value = (loadedSelMode == SelectionMode.LASSO)

            val restoredTool = runCatching { EditorTool.valueOf(s.lastToolName) }.getOrDefault(EditorTool.PEN)
            applyToolValuesFor(restoredTool)

            // Prepare un-annotated clean base PDF for single-layer canvas rendering (prevents double-layered highlighter)
            val cleanDest = File(app.cacheDir, "clean_render_${doc.id}.pdf")
            if (PdfDocumentEngine.createCleanRenderFile(file, cleanDest)) {
                renderCache.invalidateFile(cleanDest.absolutePath)
                _cleanRenderFile.value = cleanDest
                _pdfPageRevision.value++
            } else {
                if (cleanDest.exists()) cleanDest.delete()
                _cleanRenderFile.value = file
            }

            // Observe bookmarks, audio, versions (tracked so the next
            // loadDocument / cleanup cancels them)
            docCollectorJobs += launch {
                repository.observeBookmarks(docId).collect { if (_document.value?.id == docId) _bookmarks.value = it }
            }
            docCollectorJobs += launch {
                repository.observeAudioNotes(docId).collect { if (_document.value?.id == docId) _audioNotes.value = it }
            }
            docCollectorJobs += launch {
                repository.observeVersions(docId).collect { if (_document.value?.id == docId) _versions.value = it }
            }

            // Background TOC, aspect ratios, forms, single-pass text + span extraction
            metadataJob = launch(Dispatchers.IO) {
                val ratios = PdfDocumentEngine.getPageAspectRatios(file)
                val toc = runCatching { PdfDocumentEngine.extractToc(file) }.getOrDefault(emptyList())
                val forms = runCatching { PdfDocumentEngine.readFormFields(file) }.getOrDefault(emptyList())
                val (texts, spans) = runCatching { PdfDocumentEngine.extractTextAndSpans(file) }
                    .getOrDefault(emptyMap<Int, String>() to emptyMap())
                if (!isActive || _document.value?.id != docId) return@launch
                _pageAspectRatios.value = ratios
                _tocEntries.value = toc
                _formFields.value = forms
                _pageTextSpans.value = spans
                _pageTextMap.value = texts
                texts.forEach { (idx, txt) ->
                    if (txt.isNotBlank()) repository.saveOcrPageText(docId, idx, txt)
                }
                if (lastSearchQuery.isNotBlank()) {
                    withContext(Dispatchers.Main) {
                        searchInPdf(lastSearchQuery)
                    }
                }
            }

            startAutoSaveLoop()
        }
    }

    private fun refreshPageMetadataAsync(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            val docId = _document.value?.id
            if (!docId.isNullOrBlank()) {
                val cleanDest = File(app.cacheDir, "clean_render_$docId.pdf")
                if (PdfDocumentEngine.createCleanRenderFile(file, cleanDest)) {
                    renderCache.invalidateFile(cleanDest.absolutePath)
                    if (_document.value?.id == docId) _cleanRenderFile.value = cleanDest
                } else {
                    if (cleanDest.exists()) cleanDest.delete()
                    renderCache.invalidateFile(file.absolutePath)
                    if (_document.value?.id == docId) _cleanRenderFile.value = file
                }
                if (_document.value?.id == docId) _pdfPageRevision.value++
            }
            val ratios = PdfDocumentEngine.getPageAspectRatios(file)
            val (texts, spans) = runCatching { PdfDocumentEngine.extractTextAndSpans(file) }
                .getOrDefault(emptyMap<Int, String>() to emptyMap())
            // Doc may have changed while extracting; never land stale
            // metadata on the newly loaded document.
            if (!isActive || _document.value?.id != docId) return@launch
            _pageAspectRatios.value = ratios
            _pageTextSpans.value = spans
            _pageTextMap.value = texts
            if (lastSearchQuery.isNotBlank()) {
                withContext(Dispatchers.Main) {
                    searchInPdf(lastSearchQuery)
                }
            }
        }
    }

    /**
     * Periodic auto-save: saves editable annotations/changes to internal PDF and mirrors to SAF workspace.
     */
    private fun startAutoSaveLoop() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            while (isActive) {
                val s = settingsRepository.settingsFlow.first()
                val intervalMs = s.autoSaveIntervalSec.coerceIn(10, 60) * 1000L
                delay(intervalMs)
                awaitWritingIdle()
                val doc = _document.value
                if (!isWritingActive && s.autoSaveEnabled && _hasUnsavedChanges.value && doc != null && !doc.isReadOnly) {
                    saveDocumentInternal(
                        isAutoSave = true,
                        overrideSaveMode = SaveMode.EDITABLE,
                        showProgressDialog = false,
                        preferIncremental = s.incrementalAutoSaveEnabled
                    )
                }
            }
        }
    }

    fun onAppBackgrounded() {
        val doc = _document.value ?: return
        if (!_hasUnsavedChanges.value) return
        viewModelScope.launch {
            withContext(NonCancellable) {
                val s = settingsRepository.settingsFlow.first()
                if (s.autoSaveEnabled && !doc.isReadOnly) {
                    saveDocumentInternal(
                        isAutoSave = true,
                        overrideSaveMode = SaveMode.EDITABLE,
                        showProgressDialog = false,
                        preferIncremental = s.incrementalAutoSaveEnabled
                    )
                } else {
                    saveDraftSnapshotNow()
                }
            }
        }
    }

    private suspend fun saveDraftSnapshotNow() {
        val doc = _document.value ?: return
        val bundle = CrashRecoveryBundle(
            version = 2,
            annotations = _annotations.value,
            pageBackgrounds = _pageBackgrounds.value,
            pageLayout = _docPageLayout.value,
            undoStack = globalUndoStack.map { it.toSerialized() },
            redoStack = globalRedoStack.map { it.toSerialized() },
            savedAt = System.currentTimeMillis()
        )
        withContext(Dispatchers.IO) {
            repository.saveCrashDraftBundle(doc.id, bundle)
            val draftPath = repository.draftFileFor(doc.id).absolutePath
            // Guard against a stale captured doc: only touch _document if it
            // still holds this same document, and copy from its current
            // value so newer fields are never rolled back.
            val current = _document.value
            if (current != null && current.id == doc.id && current.draftPath != draftPath) {
                repository.updateDocument(current.copy(draftPath = draftPath))
                val latest = _document.value
                if (latest != null && latest.id == doc.id && latest.draftPath != draftPath) {
                    _document.value = latest.copy(draftPath = draftPath)
                }
            }
        }
    }

    private fun scheduleDraftSnapshot() {
        draftDebounceJob?.cancel()
        draftDebounceJob = viewModelScope.launch {
            delay(1500L)
            if (_hasUnsavedChanges.value) saveDraftSnapshotNow()
        }
    }

    fun recoverCrashDraft() {
        _pendingCrashDraft.value?.let { bundle ->
            _annotations.value = bundle.annotations
            _pageBackgrounds.value = bundle.pageBackgrounds
            bundle.pageLayout?.let { _docPageLayout.value = it }
            globalUndoStack.clear()
            globalRedoStack.clear()
            bundle.undoStack.mapNotNull { it.toRuntimeEntry() }.forEach { globalUndoStack.addLast(it) }
            bundle.redoStack.mapNotNull { it.toRuntimeEntry() }.forEach { globalRedoStack.addLast(it) }
            refreshUndoRedoFlags()
            markDirtyAndScheduleAutoSave()
        }
        _pendingCrashDraft.value = null
    }

    fun discardCrashDraft() {
        _document.value?.let { doc ->
            viewModelScope.launch(Dispatchers.IO) {
                repository.clearCrashDraft(doc.id)
            }
        }
        _pendingCrashDraft.value = null
        _hasUnsavedChanges.value = false
        _saveState.value = EditorSaveState.SAVED
    }

    fun onPageSelected(
        pageIndex: Int,
        clearSelection: Boolean = true,
        isExplicitJump: Boolean = true
    ) {
        val clamped = pageIndex.coerceIn(0, (_pageCount.value - 1).coerceAtLeast(0))
        if (isExplicitJump) {
            _explicitJumpTick.value++
        }
        if (_currentPageIndex.value != clamped) {
            _currentPageIndex.value = clamped
            visitedPages.add(clamped)
            if (clearSelection) {
                _selectedAnnotationIds.value = emptySet()
            }
            viewModelScope.launch {
                val doc = _document.value ?: return@launch
                repository.updateDocument(doc.copy(lastOpenedPage = clamped))
                if (_hasUnsavedChanges.value) {
                    saveDraftSnapshotNow()
                }
            }
        }
    }

    private fun applyToolValuesFor(tool: EditorTool) {
        _activeTool.value = tool
        when (tool) {
            EditorTool.PEN -> {
                _activeColor.value = penColorCache
                _strokeWidth.value = penWidthCache
                _opacity.value = penOpacityCache
            }
            EditorTool.HIGHLIGHTER -> {
                _activeColor.value = hlColorCache
                _strokeWidth.value = hlWidthCache
                _opacity.value = hlOpacityCache
            }
            EditorTool.SHAPE -> {
                _activeColor.value = shapeColorCache
                _fillColor.value = shapeFillCache
                _strokeWidth.value = shapeWidthCache
                _opacity.value = 1.0f
            }
            EditorTool.TEXT_BOX -> {
                _activeColor.value = _textColorArgb.value
                _fillColor.value = _textBoxBgArgb.value
            }
            EditorTool.ERASER, EditorTool.ERASER_STROKE, EditorTool.ERASER_PIXEL -> {
                if (tool == EditorTool.ERASER_PIXEL) _eraserIsPixel.value = true
                if (tool == EditorTool.ERASER_STROKE) _eraserIsPixel.value = false
                _strokeWidth.value = _eraserSize.value
            }
            EditorTool.LASSO_SELECT -> {
                _selectionMode.value = SelectionMode.LASSO
                _selectIsLasso.value = true
            }
            EditorTool.RECT_SELECT -> {
                _selectionMode.value = SelectionMode.BOX
                _selectIsLasso.value = false
            }
            EditorTool.STROKE_SELECT -> {
                _selectionMode.value = SelectionMode.BOX
                _selectIsLasso.value = false
            }
            else -> Unit
        }
    }

    // --- Tool & Style Controls ---
    fun setTool(tool: EditorTool) {
        val normalizedTool = when (tool) {
            EditorTool.ERASER_STROKE -> {
                _eraserIsPixel.value = false
                EditorTool.ERASER
            }
            EditorTool.ERASER_PIXEL -> {
                _eraserIsPixel.value = true
                EditorTool.ERASER
            }
            EditorTool.LASSO_SELECT -> {
                _selectionMode.value = SelectionMode.LASSO
                _selectIsLasso.value = true
                EditorTool.SELECT
            }
            EditorTool.RECT_SELECT -> {
                _selectionMode.value = SelectionMode.BOX
                _selectIsLasso.value = false
                EditorTool.SELECT
            }
            EditorTool.STROKE_SELECT -> {
                _selectionMode.value = SelectionMode.BOX
                _selectIsLasso.value = false
                EditorTool.SELECT
            }
            else -> tool
        }
        val isSelectTool = normalizedTool == EditorTool.SELECT
        if (!isSelectTool) {
            _selectedAnnotationIds.value = emptySet()
        }
        applyToolValuesFor(normalizedTool)
        viewModelScope.launch { settingsRepository.setLastToolName(normalizedTool.name) }
    }

    fun setPenStyle(style: PenStyle) {
        _penStyle.value = style
        penOpacityCache = if (style == PenStyle.PENCIL) 0.78f else 1.0f
        if (_activeTool.value == EditorTool.PEN) {
            _opacity.value = penOpacityCache
        } else {
            applyToolValuesFor(EditorTool.PEN)
        }
        viewModelScope.launch {
            settingsRepository.setDefaultPen(style.name, penColorCache, penWidthCache, penOpacityCache)
            settingsRepository.setLastToolName(EditorTool.PEN.name)
        }
    }

    fun applyPreset(preset: PenPresetEntity) {
        if (preset.tool == "HIGHLIGHTER") {
            hlColorCache = preset.colorArgb
            hlWidthCache = preset.width
            hlOpacityCache = preset.opacity
            _highlighterColorArgb.value = hlColorCache
            _highlighterOpacity.value = hlOpacityCache
            applyToolValuesFor(EditorTool.HIGHLIGHTER)
            viewModelScope.launch {
                settingsRepository.setHighlighterConfig(_highlighterMode.value.name, hlColorCache, hlWidthCache, hlOpacityCache, _hlWaveAmplitude.value)
            }
        } else {
            _penStyle.value = runCatching { PenStyle.valueOf(preset.tool) }.getOrDefault(PenStyle.BALLPOINT)
            penColorCache = preset.colorArgb
            penWidthCache = if (preset.width.isFinite()) preset.width.coerceIn(0.25f, 28f) else 3.5f
            penOpacityCache = preset.opacity
            _penColorArgb.value = penColorCache
            applyToolValuesFor(EditorTool.PEN)
            viewModelScope.launch {
                settingsRepository.setDefaultPen(_penStyle.value.name, penColorCache, penWidthCache, penOpacityCache)
            }
        }
    }

    fun saveCurrentAsPreset(name: String) {
        viewModelScope.launch {
            val toolName = if (_activeTool.value == EditorTool.HIGHLIGHTER) "HIGHLIGHTER" else _penStyle.value.name
            repository.insertPenPreset(
                PenPresetEntity(
                    id = UUID.randomUUID().toString(),
                    name = name.ifBlank { "Custom Pen" },
                    tool = toolName,
                    colorArgb = _activeColor.value,
                    width = _strokeWidth.value,
                    opacity = _opacity.value,
                    sortOrder = penPresets.value.size
                )
            )
        }
    }

    fun setHighlighterMode(mode: HighlighterMode) {
        _highlighterMode.value = mode
        applyToolValuesFor(EditorTool.HIGHLIGHTER)
        viewModelScope.launch {
            settingsRepository.setHighlighterConfig(mode.name, hlColorCache, hlWidthCache, hlOpacityCache, _hlWaveAmplitude.value)
        }
    }

    fun setHighlighterWaveAmplitude(amplitude: Float) {
        val clamped = amplitude.coerceIn(0.4f, 2.5f)
        _hlWaveAmplitude.value = clamped
        viewModelScope.launch {
            settingsRepository.setHighlighterConfig(_highlighterMode.value.name, hlColorCache, hlWidthCache, hlOpacityCache, clamped)
        }
    }

    fun setEraserMode(isPixel: Boolean) {
        _eraserIsPixel.value = isPixel
        _activeTool.value = EditorTool.ERASER
        viewModelScope.launch {
            settingsRepository.setEraserConfig(isPixel, _eraserSize.value)
        }
    }

    fun setEraserSize(size: Float) {
        val clamped = size.coerceIn(3f, 60f)
        _eraserSize.value = clamped
        if (_activeTool.value == EditorTool.ERASER) _strokeWidth.value = clamped
        viewModelScope.launch {
            settingsRepository.setEraserConfig(_eraserIsPixel.value, clamped)
        }
    }

    fun setEraserFilters(
        pen: Boolean = _erasePen.value,
        highlighter: Boolean = _eraseHighlighter.value,
        shape: Boolean = _eraseShape.value,
        text: Boolean = _eraseText.value,
        other: Boolean = _eraseOther.value,
        image: Boolean = _eraseImage.value,
        sticker: Boolean = _eraseSticker.value,
        stickyNote: Boolean = _eraseStickyNote.value,
        link: Boolean = _eraseLink.value,
        stamp: Boolean = _eraseStamp.value,
        signature: Boolean = _eraseSignature.value
    ) {
        _erasePen.value = pen
        _eraseHighlighter.value = highlighter
        _eraseShape.value = shape
        _eraseText.value = text
        _eraseOther.value = other
        _eraseImage.value = image
        _eraseSticker.value = sticker
        _eraseStickyNote.value = stickyNote
        _eraseLink.value = link
        _eraseStamp.value = stamp
        _eraseSignature.value = signature
        viewModelScope.launch {
            settingsRepository.setEraserFilters(
                pen = pen,
                highlighter = highlighter,
                shape = shape,
                text = text,
                other = other,
                image = image,
                sticker = sticker,
                stickyNote = stickyNote,
                link = link,
                stamp = stamp,
                signature = signature
            )
        }
    }

    fun canEraseAnnotation(ann: PageAnnotation): Boolean {
        if (ann.isLocked) return false
        return when (ann.type) {
            AnnotationType.INK_STROKE -> _erasePen.value
            AnnotationType.HIGHLIGHTER -> _eraseHighlighter.value
            AnnotationType.SHAPE -> _eraseShape.value
            AnnotationType.TEXT_BOX -> _eraseText.value
            AnnotationType.IMAGE -> _eraseImage.value
            AnnotationType.STICKER -> _eraseSticker.value
            AnnotationType.STICKY_NOTE -> _eraseStickyNote.value
            AnnotationType.INTERNAL_LINK -> _eraseLink.value
            AnnotationType.STAMP -> _eraseStamp.value
            AnnotationType.SIGNATURE -> _eraseSignature.value
            else -> _eraseOther.value
        }
    }

    fun setLaserConfig(
        colorArgb: Int = _laserColorArgb.value,
        width: Float = _laserWidth.value,
        fadeSec: Float = _laserFadeSec.value,
        pointOnly: Boolean = _laserPointOnly.value,
        blink: Boolean = _laserBlink.value
    ) {
        _laserColorArgb.value = colorArgb
        _laserWidth.value = width.coerceIn(2f, 20f)
        _laserFadeSec.value = fadeSec.coerceIn(0.6f, 4.0f)
        _laserPointOnly.value = pointOnly
        _laserBlink.value = blink
        viewModelScope.launch {
            settingsRepository.setLaserConfig(
                _laserColorArgb.value,
                _laserWidth.value,
                _laserFadeSec.value,
                _laserPointOnly.value,
                _laserBlink.value
            )
        }
    }

    fun addToolCustomColor(target: PaletteTarget, colorArgb: Int) {
        viewModelScope.launch {
            settingsRepository.addToolCustomColor(target, colorArgb)
        }
    }

    fun removeToolCustomColor(target: PaletteTarget, colorArgb: Int) {
        viewModelScope.launch {
            settingsRepository.removeToolCustomColor(target, colorArgb)
        }
    }

    fun resetToolQuickPalette(target: PaletteTarget) {
        viewModelScope.launch {
            settingsRepository.resetToolQuickPalette(target)
        }
    }

    fun addCustomPageSize(spec: com.example.model.CustomPageSizeSpec) {
        viewModelScope.launch {
            settingsRepository.addCustomPageSize(spec)
        }
    }

    fun deleteCustomPageSize(id: String) {
        viewModelScope.launch {
            settingsRepository.deleteCustomPageSize(id)
        }
    }

    fun setShapeFillOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0f, 1f)
        _shapeFillOpacity.value = clamped
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations {
                if (it.type == AnnotationType.SHAPE) it.copy(fillOpacity = clamped) else it
            }
        }
        viewModelScope.launch {
            settingsRepository.setShapeConfig(
                _shapeKind.value.name, shapeColorCache, shapeFillCache, shapeWidthCache, _dashStyle.value.name, clamped
            )
        }
    }

    fun setSelectionMode(mode: SelectionMode) {
        _selectionMode.value = mode
        _selectIsLasso.value = (mode == SelectionMode.LASSO)
        _activeTool.value = EditorTool.SELECT
        viewModelScope.launch {
            settingsRepository.setSelectionMode(mode)
            settingsRepository.setLastToolName(EditorTool.SELECT.name)
        }
    }

    fun setSelectLassoMode(isLasso: Boolean) {
        setSelectionMode(if (isLasso) SelectionMode.LASSO else SelectionMode.BOX)
    }

    fun setShapeKind(kind: ShapeKind) {
        _shapeKind.value = kind
        _shapeAutoMode.value = false
        if (!com.example.model.ShapeGeometryRules.supportsCenterPoint(kind)) {
            _shapeShowCenterPoint.value = false
        }
        if (!com.example.model.ShapeGeometryRules.supportsIncircle(kind)) {
            _shapeShowIncircle.value = false
        }
        if (!com.example.model.ShapeGeometryRules.supportsCircumcircle(kind)) {
            _shapeShowCircumcircle.value = false
        }
        applyToolValuesFor(EditorTool.SHAPE)
        viewModelScope.launch {
            settingsRepository.setShapeConfig(kind.name, shapeColorCache, shapeFillCache, shapeWidthCache, _dashStyle.value.name, _shapeFillOpacity.value)
        }
    }

    fun setShapeAutoMode(enabled: Boolean) {
        _shapeAutoMode.value = enabled
        applyToolValuesFor(EditorTool.SHAPE)
    }

    fun toggleShapeAutoMode() {
        setShapeAutoMode(!_shapeAutoMode.value)
    }

    fun toggleShapeGeometry(part: String) {
        when (part.uppercase()) {
            "CENTER" -> {
                val next = !_shapeShowCenterPoint.value
                _shapeShowCenterPoint.value = next
                if (_selectedAnnotationIds.value.isNotEmpty()) {
                    modifySelectedAnnotations { ann ->
                        if (ann.type == AnnotationType.SHAPE && com.example.model.ShapeGeometryRules.supportsCenterPoint(ann.shapeKind)) {
                            ann.copy(showCenterPoint = next)
                        } else ann
                    }
                }
            }
            "INCIRCLE" -> {
                val next = !_shapeShowIncircle.value
                _shapeShowIncircle.value = next
                if (_selectedAnnotationIds.value.isNotEmpty()) {
                    modifySelectedAnnotations { ann ->
                        if (ann.type == AnnotationType.SHAPE && com.example.model.ShapeGeometryRules.supportsIncircle(
                                ann.shapeKind,
                                kotlin.math.abs(ann.right - ann.left),
                                kotlin.math.abs(ann.bottom - ann.top),
                                _pageAspectRatios.value.getOrNull(ann.pageIndex) ?: 0.707f
                            )
                        ) {
                            ann.copy(showIncircle = next)
                        } else ann
                    }
                }
            }
            "CIRCUMCIRCLE" -> {
                val next = !_shapeShowCircumcircle.value
                _shapeShowCircumcircle.value = next
                if (_selectedAnnotationIds.value.isNotEmpty()) {
                    modifySelectedAnnotations { ann ->
                        if (ann.type == AnnotationType.SHAPE && com.example.model.ShapeGeometryRules.supportsCircumcircle(ann.shapeKind)) {
                            ann.copy(showCircumcircle = next)
                        } else ann
                    }
                }
            }
        }
    }

    fun setDashStyle(style: StrokeDashStyle) {
        _dashStyle.value = style
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { it.copy(dashStyle = style) }
        }
        viewModelScope.launch {
            settingsRepository.setShapeConfig(_shapeKind.value.name, shapeColorCache, shapeFillCache, shapeWidthCache, style.name, _shapeFillOpacity.value)
        }
    }

    fun setColor(colorArgb: Int) {
        _activeColor.value = colorArgb
        viewModelScope.launch { settingsRepository.addRecentColor(colorArgb) }
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { it.copy(colorArgb = colorArgb) }
        }
        when (_activeTool.value) {
            EditorTool.PEN -> {
                penColorCache = colorArgb
                _penColorArgb.value = colorArgb
                viewModelScope.launch {
                    settingsRepository.setDefaultPen(_penStyle.value.name, penColorCache, penWidthCache, penOpacityCache)
                }
            }
            EditorTool.HIGHLIGHTER -> {
                hlColorCache = colorArgb
                _highlighterColorArgb.value = colorArgb
                viewModelScope.launch {
                    settingsRepository.setHighlighterConfig(_highlighterMode.value.name, hlColorCache, hlWidthCache, hlOpacityCache, _hlWaveAmplitude.value)
                }
            }
            EditorTool.SHAPE -> {
                shapeColorCache = colorArgb
                _shapeColorArgb.value = colorArgb
                viewModelScope.launch {
                    settingsRepository.setShapeConfig(_shapeKind.value.name, shapeColorCache, shapeFillCache, shapeWidthCache, _dashStyle.value.name, _shapeFillOpacity.value)
                }
            }
            EditorTool.TEXT_BOX -> {
                _textColorArgb.value = colorArgb
                persistTextConfig()
            }
            else -> Unit
        }
    }

    fun setFillColor(colorArgb: Int?) {
        _fillColor.value = colorArgb
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations {
                if (it.type == AnnotationType.TEXT_BOX) it.copy(boxBgColorArgb = colorArgb)
                else it.copy(fillColorArgb = colorArgb)
            }
        }
        if (_activeTool.value == EditorTool.TEXT_BOX) {
            _textBoxBgArgb.value = colorArgb
            persistTextConfig()
        } else {
            shapeFillCache = colorArgb
            _shapeFillColorArgb.value = colorArgb
            viewModelScope.launch {
                settingsRepository.setShapeConfig(_shapeKind.value.name, shapeColorCache, shapeFillCache, shapeWidthCache, _dashStyle.value.name, _shapeFillOpacity.value)
            }
        }
    }

    fun setStrokeWidth(w: Float) {
        // Clamp to each tool's slider range (pen 0.25..28); a corrupt or
        // NaN width must never reach annotations or persisted settings.
        val clamped = when (_activeTool.value) {
            EditorTool.PEN -> if (w.isFinite()) w.coerceIn(0.25f, 28f) else penWidthCache
            EditorTool.HIGHLIGHTER -> if (w.isFinite()) w.coerceIn(6f, 48f) else hlWidthCache
            EditorTool.SHAPE -> if (w.isFinite()) w.coerceIn(0.25f, 24f) else shapeWidthCache
            EditorTool.ERASER -> if (w.isFinite()) w.coerceIn(3f, 60f) else _eraserSize.value
            else -> if (w.isFinite()) w.coerceIn(0.25f, 48f) else _strokeWidth.value
        }
        _strokeWidth.value = clamped
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { it.copy(strokeWidth = clamped) }
        }
        when (_activeTool.value) {
            EditorTool.PEN -> {
                penWidthCache = clamped
                viewModelScope.launch {
                    settingsRepository.setDefaultPen(_penStyle.value.name, penColorCache, penWidthCache, penOpacityCache)
                }
            }
            EditorTool.HIGHLIGHTER -> {
                hlWidthCache = clamped
                viewModelScope.launch {
                    settingsRepository.setHighlighterConfig(_highlighterMode.value.name, hlColorCache, hlWidthCache, hlOpacityCache, _hlWaveAmplitude.value)
                }
            }
            EditorTool.SHAPE -> {
                shapeWidthCache = clamped
                viewModelScope.launch {
                    settingsRepository.setShapeConfig(_shapeKind.value.name, shapeColorCache, shapeFillCache, shapeWidthCache, _dashStyle.value.name, _shapeFillOpacity.value)
                }
            }
            EditorTool.ERASER -> setEraserSize(clamped)
            else -> Unit
        }
    }

    fun setOpacity(op: Float) {
        val clamped = op.coerceIn(0.1f, 1f)
        _opacity.value = clamped
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { it.copy(opacity = clamped) }
        }
        when (_activeTool.value) {
            EditorTool.PEN -> {
                penOpacityCache = clamped
                viewModelScope.launch {
                    settingsRepository.setDefaultPen(_penStyle.value.name, penColorCache, penWidthCache, penOpacityCache)
                }
            }
            EditorTool.HIGHLIGHTER -> {
                hlOpacityCache = clamped.coerceAtMost(0.9f)
                _highlighterOpacity.value = hlOpacityCache
                viewModelScope.launch {
                    settingsRepository.setHighlighterConfig(_highlighterMode.value.name, hlColorCache, hlWidthCache, hlOpacityCache, _hlWaveAmplitude.value)
                }
            }
            else -> Unit
        }
    }

    // Text tool configuration & live persistence
    fun setTextFontChoice(font: TextFontChoice) {
        _textFontChoice.value = font
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(fontChoice = font) else it }
        }
        persistTextConfig()
    }

    fun setTextSizeSp(sp: Float) {
        val clamped = sp.coerceIn(4f, 140f)
        _textSizeSp.value = clamped
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(fontSizeSp = clamped) else it }
        }
        persistTextConfig()
    }

    fun setTextBold(bold: Boolean) {
        _textBold.value = bold
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(isBold = bold) else it }
        }
        persistTextConfig()
    }

    fun setTextItalic(italic: Boolean) {
        _textItalic.value = italic
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(isItalic = italic) else it }
        }
        persistTextConfig()
    }

    fun setTextUnderline(underline: Boolean) {
        _textUnderline.value = underline
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(isUnderline = underline) else it }
        }
        persistTextConfig()
    }

    fun setTextAlign(align: TextAlignChoice) {
        _textAlign.value = align
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(textAlign = align) else it }
        }
        persistTextConfig()
    }

    fun setTextVerticalAlign(vAlign: TextVerticalAlign) {
        _textVerticalAlign.value = vAlign
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(textVerticalAlign = vAlign) else it }
        }
        persistTextConfig()
    }

    fun setTextColorArgb(colorArgb: Int) {
        _textColorArgb.value = colorArgb
        if (_activeTool.value == EditorTool.TEXT_BOX) _activeColor.value = colorArgb
        viewModelScope.launch { settingsRepository.addRecentColor(colorArgb) }
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations {
                if (it.type == AnnotationType.TEXT_BOX) it.copy(colorArgb = colorArgb) else it
            }
        }
        persistTextConfig()
    }

    fun setTextHighlightColorArgb(colorArgb: Int?) {
        _textHighlightColorArgb.value = colorArgb
        if (colorArgb != null) viewModelScope.launch { settingsRepository.addRecentColor(colorArgb) }
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations {
                if (it.type == AnnotationType.TEXT_BOX) it.copy(textHighlightColorArgb = colorArgb) else it
            }
        }
        persistTextConfig()
    }

    fun setTextBoxBgArgb(colorArgb: Int?) {
        _textBoxBgArgb.value = colorArgb
        if (colorArgb != null) viewModelScope.launch { settingsRepository.addRecentColor(colorArgb) }
        if (_activeTool.value == EditorTool.TEXT_BOX) _fillColor.value = colorArgb
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations {
                if (it.type == AnnotationType.TEXT_BOX) it.copy(boxBgColorArgb = colorArgb) else it
            }
        }
        persistTextConfig()
    }

    fun setTextBoxBgOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0f, 1f)
        _textBoxBgOpacity.value = clamped
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations {
                if (it.type == AnnotationType.TEXT_BOX) it.copy(boxBgOpacity = clamped) else it
            }
        }
        persistTextConfig()
    }

    fun setTextBoxBorderColorArgb(colorArgb: Int?) {
        _textBoxBorderColorArgb.value = colorArgb
        if (colorArgb != null) viewModelScope.launch { settingsRepository.addRecentColor(colorArgb) }
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations {
                if (it.type == AnnotationType.TEXT_BOX) it.copy(boxBorderColorArgb = colorArgb) else it
            }
        }
        persistTextConfig()
    }

    fun setTextBoxBorderWidth(width: Float) {
        val clamped = width.coerceIn(0.5f, 10f)
        _textBoxBorderWidth.value = clamped
        if (_selectedAnnotationIds.value.isNotEmpty()) {
            modifySelectedAnnotations {
                if (it.type == AnnotationType.TEXT_BOX) it.copy(boxBorderWidth = clamped) else it
            }
        }
        persistTextConfig()
    }

    private fun persistTextConfig() {
        viewModelScope.launch {
            settingsRepository.setTextConfig(
                fontName = _textFontChoice.value.name,
                sizeSp = _textSizeSp.value,
                colorArgb = _textColorArgb.value,
                bold = _textBold.value,
                italic = _textItalic.value,
                underline = _textUnderline.value,
                alignName = _textAlign.value.name,
                verticalAlignName = _textVerticalAlign.value.name,
                boxBgArgb = _textBoxBgArgb.value,
                highlightColorArgb = _textHighlightColorArgb.value,
                boxBgOpacity = _textBoxBgOpacity.value,
                boxBorderColorArgb = _textBoxBorderColorArgb.value,
                boxBorderWidth = _textBoxBorderWidth.value
            )
        }
    }

    fun toggleFavoriteColor(colorArgb: Int) = viewModelScope.launch { settingsRepository.toggleFavoriteColor(colorArgb) }
    fun toggleVerticalScroll() {
        val next = !_verticalScrollMode.value
        _verticalScrollMode.value = next
        viewModelScope.launch { settingsRepository.setVerticalScrollMode(next) }
    }
    fun toggleNightMode() { _nightMode.value = !_nightMode.value; _pdfPageRevision.value++ }
    fun toggleOrientationLock() { _orientationLocked.value = !_orientationLocked.value }
    fun toggleReadOnly() {
        val next = !_readOnlyMode.value
        _readOnlyMode.value = next
        viewModelScope.launch {
            _document.value?.let { repository.updateDocument(it.copy(isReadOnly = next)) }
        }
    }
    fun togglePresentationMode() {
        val was = _presentationMode.value
        val next = !was
        _presentationMode.value = next
        if (was && !next && _hasUnsavedChanges.value) {
            viewModelScope.launch {
                saveDraftSnapshotNow()
                saveDocument(isAutoSave = true)
            }
        }
    }
    fun toggleGridSnap() { _gridSnapEnabled.value = !_gridSnapEnabled.value }
    fun toggleRuler() { _showRuler.value = !_showRuler.value }
    fun toggleProtractor() { _showProtractor.value = !_showProtractor.value }
    fun toggleZoomToWrite() { _zoomToWrite.value = !_zoomToWrite.value }
    fun toggleQuickPenBar() { _showQuickPenBar.value = !_showQuickPenBar.value }
    fun setSplitScreenDoc(doc: DocumentEntity?) { _splitScreenDoc.value = doc }

    fun syncToolStateFrom(other: PdfEditorViewModel) {
        if (other === this) return
        _penStyle.value = other._penStyle.value
        penColorCache = other.penColorCache
        penWidthCache = other.penWidthCache
        penOpacityCache = other.penOpacityCache
        _penColorArgb.value = other._penColorArgb.value

        _highlighterMode.value = other._highlighterMode.value
        hlColorCache = other.hlColorCache
        hlWidthCache = other.hlWidthCache
        hlOpacityCache = other.hlOpacityCache
        _highlighterColorArgb.value = other._highlighterColorArgb.value
        _highlighterOpacity.value = other._highlighterOpacity.value
        _hlWaveAmplitude.value = other._hlWaveAmplitude.value

        _eraserIsPixel.value = other._eraserIsPixel.value
        _eraserSize.value = other._eraserSize.value
        _erasePen.value = other._erasePen.value
        _eraseHighlighter.value = other._eraseHighlighter.value
        _eraseShape.value = other._eraseShape.value
        _eraseText.value = other._eraseText.value
        _eraseOther.value = other._eraseOther.value
        _eraseImage.value = other._eraseImage.value
        _eraseSticker.value = other._eraseSticker.value
        _eraseStickyNote.value = other._eraseStickyNote.value
        _eraseLink.value = other._eraseLink.value
        _eraseStamp.value = other._eraseStamp.value
        _eraseSignature.value = other._eraseSignature.value

        _laserColorArgb.value = other._laserColorArgb.value
        _laserWidth.value = other._laserWidth.value
        _laserFadeSec.value = other._laserFadeSec.value
        _laserPointOnly.value = other._laserPointOnly.value
        _laserBlink.value = other._laserBlink.value

        _shapeKind.value = other._shapeKind.value
        shapeColorCache = other.shapeColorCache
        shapeFillCache = other.shapeFillCache
        shapeWidthCache = other.shapeWidthCache
        _shapeColorArgb.value = other._shapeColorArgb.value
        _shapeFillColorArgb.value = other._shapeFillColorArgb.value
        _shapeFillOpacity.value = other._shapeFillOpacity.value
        _dashStyle.value = other._dashStyle.value
        _shapeShowCenterPoint.value = other._shapeShowCenterPoint.value
        _shapeShowIncircle.value = other._shapeShowIncircle.value
        _shapeShowCircumcircle.value = other._shapeShowCircumcircle.value
        _shapeAutoMode.value = other._shapeAutoMode.value
        _selectIsLasso.value = other._selectIsLasso.value
        _selectionMode.value = other._selectionMode.value

        _textFontChoice.value = other._textFontChoice.value
        _textSizeSp.value = other._textSizeSp.value
        _textColorArgb.value = other._textColorArgb.value
        _textBold.value = other._textBold.value
        _textItalic.value = other._textItalic.value
        _textUnderline.value = other._textUnderline.value
        _textAlign.value = other._textAlign.value
        _textVerticalAlign.value = other._textVerticalAlign.value
        _textHighlightColorArgb.value = other._textHighlightColorArgb.value
        _textBoxBgArgb.value = other._textBoxBgArgb.value
        _textBoxBgOpacity.value = other._textBoxBgOpacity.value
        _textBoxBorderColorArgb.value = other._textBoxBorderColorArgb.value
        _textBoxBorderWidth.value = other._textBoxBorderWidth.value

        if (other._activeTool.value != EditorTool.SELECT) {
            _selectedAnnotationIds.value = emptySet()
        }
        _activeTool.value = other._activeTool.value
        _activeColor.value = other._activeColor.value
        _fillColor.value = other._fillColor.value
        _strokeWidth.value = other._strokeWidth.value
        _opacity.value = other._opacity.value
    }

    // --- Annotation & Document-Wide Global Undo/Redo ---
    private fun clearRedoStack(deleteFiles: Boolean = true) {
        if (deleteFiles) {
            globalRedoStack.forEach { entry ->
                if (entry is GlobalUndoEntry.PageOpChange) {
                    entry.backupPdfFile.delete()
                }
            }
        }
        globalRedoStack.clear()
    }

    private fun clearUndoRedoStacks(deleteFiles: Boolean = true) {
        if (deleteFiles) {
            globalUndoStack.forEach { entry ->
                if (entry is GlobalUndoEntry.PageOpChange) {
                    entry.backupPdfFile.delete()
                }
            }
        }
        globalUndoStack.clear()
        clearRedoStack(deleteFiles = deleteFiles)
        refreshUndoRedoFlags()
    }

    private fun GlobalUndoEntry.toSerialized(): SerializedUndoEntry = when (this) {
        is GlobalUndoEntry.AnnotationChange -> SerializedUndoEntry(
            kind = "ANNOTATION",
            annotations = annotations,
            pageBackgrounds = pageBackgrounds,
            actionPageIndex = actionPageIndex
        )
        is GlobalUndoEntry.PageOpChange -> SerializedUndoEntry(
            kind = "PAGE_OP",
            annotations = annotations,
            pageBackgrounds = pageBackgrounds,
            pageCount = pageCount,
            actionPageIndex = actionPageIndex,
            backupPdfPath = backupPdfFile.absolutePath
        )
    }

    private fun SerializedUndoEntry.toRuntimeEntry(): GlobalUndoEntry? {
        return if (kind == "PAGE_OP") {
            val f = backupPdfPath?.let { File(it) }?.takeIf { it.exists() } ?: return null
            GlobalUndoEntry.PageOpChange(
                backupPdfFile = f,
                annotations = annotations,
                pageBackgrounds = pageBackgrounds,
                pageCount = pageCount,
                actionPageIndex = actionPageIndex
            )
        } else {
            GlobalUndoEntry.AnnotationChange(
                annotations = annotations,
                pageBackgrounds = pageBackgrounds,
                actionPageIndex = actionPageIndex
            )
        }
    }

    private fun trimUndoStackIfNeeded() {
        if (globalUndoStack.size > 80) {
            _editorMessage.value = "Undo history full (80 steps) — oldest step dropped"
        }
        while (globalUndoStack.size > 80) {
            val oldest = globalUndoStack.removeFirst()
            if (oldest is GlobalUndoEntry.PageOpChange) {
                oldest.backupPdfFile.delete()
            }
        }
    }

    private fun pushGlobalAnnotationUndo(actionPageIndex: Int) {
        clearRedoStack()
        globalUndoStack.addLast(
            GlobalUndoEntry.AnnotationChange(
                annotations = _annotations.value,
                pageBackgrounds = _pageBackgrounds.value,
                actionPageIndex = actionPageIndex
            )
        )
        trimUndoStackIfNeeded()
        refreshUndoRedoFlags()
    }

    private fun refreshUndoRedoFlags() {
        _canUndo.value = globalUndoStack.isNotEmpty()
        _canRedo.value = globalRedoStack.isNotEmpty()
    }

    fun addAnnotation(ann: PageAnnotation) {
        if (_readOnlyMode.value) return
        pushGlobalAnnotationUndo(ann.pageIndex)
        val maxLayer = _annotations.value.filter { it.pageIndex == ann.pageIndex }.maxOfOrNull { it.layerOrder } ?: 0
        val updated = _annotations.value + ann.copy(layerOrder = maxLayer + 1)
        updateAnnotationsState(updated)
    }

    /** Adds several annotations as ONE undo step (e.g. multi-line text highlight). */
    fun addAnnotations(anns: List<PageAnnotation>) {
        if (_readOnlyMode.value || anns.isEmpty()) return
        pushGlobalAnnotationUndo(anns.first().pageIndex)
        var maxLayer = _annotations.value.maxOfOrNull { it.layerOrder } ?: 0
        val withLayers = anns.map { ann -> ann.copy(layerOrder = ++maxLayer) }
        updateAnnotationsState(_annotations.value + withLayers)
    }

    fun addAndSelectAnnotation(ann: PageAnnotation) {
        if (_readOnlyMode.value) return
        addAnnotation(ann)
        _selectedAnnotationIds.value = setOf(ann.id)
        _activeTool.value = EditorTool.SELECT
    }

    fun beginSelectionGestureUndo(pageIndex: Int) {
        if (!_readOnlyMode.value) pushGlobalAnnotationUndo(pageIndex)
    }

    fun updateSingleAnnotation(updatedAnn: PageAnnotation, recordUndo: Boolean = true) {
        if (_readOnlyMode.value) return
        val existing = _annotations.value.firstOrNull { it.id == updatedAnn.id } ?: return
        if (existing == updatedAnn) return
        // Locked items must not be editable through dialogs either; only a
        // pure lock-flag change may pass.
        if (existing.isLocked && updatedAnn.copy(isLocked = existing.isLocked) != existing) {
            _editorMessage.value = "Locked — unlock it first to edit"
            return
        }
        if (recordUndo) pushGlobalAnnotationUndo(updatedAnn.pageIndex)
        val updated = _annotations.value.map { if (it.id == updatedAnn.id) updatedAnn else it }
        updateAnnotationsState(updated)
    }

    fun updateMultipleAnnotationsLive(updatedMap: Map<String, PageAnnotation>) {
        if (_readOnlyMode.value || updatedMap.isEmpty()) return
        // Locked items keep their current state even if a dialog/gesture
        // map carries a modified copy of them.
        val updated = _annotations.value.map { ann ->
            if (ann.isLocked) ann else updatedMap[ann.id] ?: ann
        }
        if (updated == _annotations.value) return
        updateAnnotationsState(updated)
    }

    fun beginStrokeEraseSession(pageIndex: Int) {
        if (_readOnlyMode.value) return
        eraseSessionActive = true
        eraseSessionUndoPushed = false
        eraseSessionPageIndex = pageIndex
    }

    fun endEraseSession() {
        eraseSessionActive = false
        eraseSessionUndoPushed = false
    }

    /** Pushes the undo snapshot for an erase, grouping one drag into one step. */
    private fun pushEraseUndoIfNeeded(fallbackPageIndex: Int) {
        if (eraseSessionActive) {
            if (!eraseSessionUndoPushed) {
                pushGlobalAnnotationUndo(eraseSessionPageIndex)
                eraseSessionUndoPushed = true
            }
        } else {
            pushGlobalAnnotationUndo(fallbackPageIndex)
        }
    }

    /**
     * @param respectEraserFilter true for eraser-tool erasing (category filters
     * apply); false for explicit Selection Delete/Cut and dialog Delete, which
     * must not be silently blocked by eraser category filters. Locked
     * annotations are protected in both cases.
     */
    fun eraseAnnotationsByIds(
        pageIndex: Int,
        idsToRemove: Set<String>,
        respectEraserFilter: Boolean = true
    ) {
        if (idsToRemove.isEmpty()) return
        if (_readOnlyMode.value) {
            _editorMessage.value = "Read-only mode — nothing was deleted"
            return
        }
        val targets = _annotations.value.filter { it.id in idsToRemove }
        val actualRemove = targets
            .filter { ann -> !ann.isLocked && (!respectEraserFilter || canEraseAnnotation(ann)) }
            .map { it.id }
            .toSet()
        if (actualRemove.isEmpty()) {
            if (targets.isNotEmpty()) {
                _editorMessage.value = when {
                    targets.all { it.isLocked } -> "Locked — unlock it first to delete"
                    respectEraserFilter -> "Eraser filter is off for this type — enable it in Eraser options"
                    else -> "Nothing was deleted"
                }
            }
            return
        }
        pushEraseUndoIfNeeded(pageIndex)
        val updated = _annotations.value.filterNot { it.id in actualRemove }
        updateAnnotationsState(updated)
        val skippedLocked = targets.count { it.isLocked }
        if (skippedLocked > 0) {
            _editorMessage.value = "$skippedLocked locked item(s) kept — unlock to delete"
        }
    }

    /**
     * Aspect-corrected geometric pixel eraser: clips segments cleanly at circle entry/exit points
     * so strokes erase smoothly at the exact eraser boundary instead of dropping whole lines at once.
     */
    fun pixelEraseAt(
        pageIndex: Int,
        normX: Float,
        normY: Float,
        radiusNorm: Float,
        pageAspect: Float = 0.707f
    ) {
        if (_readOnlyMode.value) return
        val current = _annotations.value
        val asp = pageAspect.coerceIn(0.35f, 2.8f)
        var changed = false
        val newList = mutableListOf<PageAnnotation>()

        fun lerpPt(a: com.example.model.StrokePoint, b: com.example.model.StrokePoint, t: Float) =
            com.example.model.StrokePoint(
                x = a.x + (b.x - a.x) * t,
                y = a.y + (b.y - a.y) * t,
                pressure = a.pressure + (b.pressure - a.pressure) * t,
                tilt = a.tilt + (b.tilt - a.tilt) * t
            )

        for (ann in current) {
            if (ann.pageIndex != pageIndex || !canEraseAnnotation(ann) ||
                (ann.type != AnnotationType.INK_STROKE && ann.type != AnnotationType.HIGHLIGHTER) ||
                ann.points.isEmpty()
            ) {
                newList.add(ann)
                continue
            }

            // Visual cursor radiusNorm is in width-units (rPx / w); normalize
            // dy by / asp for a 1:1 visual circle match. The centreline is
            // cut at radiusNorm + true rendered half-width, so the remaining
            // ink edge lands exactly on the visible eraser ring: everything
            // whose visible ink lies inside the ring is removed, everything
            // outside stays. The old guess (0.35x, capped at 0.014) was far
            // below the real half-width of Fountain (up to 0.69x), Brush
            // (0.79x), Calligraphy (0.96x) and Marker (1.075x), which left a
            // visible ink rim inside the circle — the eraser looked like it
            // was not deleting pixel-by-pixel. Keep in sync with
            // inkHalfWidthNorm in AnnotationCanvas.
            val unit = ann.strokeWidth / 420f
            val strokeHalfNorm = when {
                ann.type == AnnotationType.HIGHLIGHTER ->
                    (unit * 0.5f).coerceIn(0.006f, 0.06f)
                else -> (unit * when (ann.penStyle) {
                    PenStyle.BALLPOINT -> 0.39f
                    PenStyle.HARD_TIPPED -> 0.64f
                    PenStyle.FOUNTAIN -> 0.69f
                    PenStyle.BRUSH -> 0.79f
                    PenStyle.CALLIGRAPHY -> 0.96f
                    PenStyle.PENCIL -> 0.61f
                    PenStyle.MARKER -> 1.075f
                }).coerceIn(0f, 0.06f)
            }
            val effR = radiusNorm + strokeHalfNorm

            // A tap-dot stroke has a single point; it must still erase when
            // the ring covers it (previously points.size < 2 skipped it).
            if (ann.points.size == 1) {
                val p = ann.points[0]
                val dx = p.x - normX
                val dy = (p.y - normY) / asp
                if (dx * dx + dy * dy <= effR * effR) {
                    changed = true
                } else {
                    newList.add(ann)
                }
                continue
            }
            val r2 = effR * effR
            fun inside(x: Float, y: Float): Boolean {
                val dx = x - normX
                val dy = (y - normY) / asp
                return dx * dx + dy * dy <= r2
            }

            var strokeModified = false
            val segments = mutableListOf<List<com.example.model.StrokePoint>>()
            var curSeg = mutableListOf<com.example.model.StrokePoint>()
            val pts = ann.points
            if (!inside(pts[0].x, pts[0].y)) {
                curSeg.add(pts[0])
            } else {
                strokeModified = true
            }

            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val dx = p1.x - p0.x
                val dy = (p1.y - p0.y) / asp
                val fx = p0.x - normX
                val fy = (p0.y - normY) / asp
                val a = dx * dx + dy * dy
                val b = 2f * (fx * dx + fy * dy)
                val c = fx * fx + fy * fy - r2

                if (a < 1e-8f) {
                    if (inside(p1.x, p1.y)) {
                        strokeModified = true
                        if (curSeg.size >= 2) segments.add(curSeg)
                        curSeg = mutableListOf()
                    } else if (curSeg.isEmpty() || curSeg.last() != p1) {
                        curSeg.add(p1)
                    }
                    continue
                }

                val disc = b * b - 4f * a * c
                if (disc <= 0f) {
                    if (inside(p0.x, p0.y) && inside(p1.x, p1.y)) {
                        strokeModified = true
                        if (curSeg.size >= 2) segments.add(curSeg)
                        curSeg = mutableListOf()
                    } else {
                        if (curSeg.isEmpty()) curSeg.add(p0)
                        curSeg.add(p1)
                    }
                } else {
                    val sq = sqrt(disc)
                    val rawTEnter = (-b - sq) / (2f * a)
                    val rawTExit = (-b + sq) / (2f * a)
                    val p0In = inside(p0.x, p0.y)
                    val p1In = inside(p1.x, p1.y)
                    if (rawTExit <= 0f || rawTEnter >= 1f) {
                        if (curSeg.isEmpty()) curSeg.add(p0)
                        curSeg.add(p1)
                    } else if (p0In && p1In) {
                        strokeModified = true
                        if (curSeg.size >= 2) segments.add(curSeg)
                        curSeg = mutableListOf()
                    } else if (!p0In && p1In) {
                        strokeModified = true
                        curSeg.add(lerpPt(p0, p1, rawTEnter.coerceIn(0f, 1f)))
                        if (curSeg.size >= 2) segments.add(curSeg)
                        curSeg = mutableListOf()
                    } else if (p0In && !p1In) {
                        strokeModified = true
                        if (curSeg.size >= 2) segments.add(curSeg)
                        curSeg = mutableListOf(lerpPt(p0, p1, rawTExit.coerceIn(0f, 1f)), p1)
                    } else {
                        strokeModified = true
                        val entryPt = lerpPt(p0, p1, rawTEnter.coerceIn(0f, 1f))
                        val exitPt = lerpPt(p0, p1, rawTExit.coerceIn(0f, 1f))
                        curSeg.add(entryPt)
                        if (curSeg.size >= 2) segments.add(curSeg)
                        curSeg = mutableListOf(exitPt, p1)
                    }
                }
            }

            if (curSeg.size >= 2) segments.add(curSeg)
            fun segmentLength(sPts: List<com.example.model.StrokePoint>): Float {
                var sum = 0f
                for (i in 0 until sPts.size - 1) {
                    val dx = sPts[i + 1].x - sPts[i].x
                    val dy = (sPts[i + 1].y - sPts[i].y) / asp
                    sum += hypot(dx, dy)
                }
                return sum
            }
            // Keep every surviving piece outside the ring, however short:
            // the old 0.003 length filter silently deleted small stroke
            // tails that lay outside the circle, so the eraser removed more
            // than the ring covered. Only sub-pixel dust (< ~0.5px on a
            // 1000px-wide page) is dropped.
            val cleanSegments = segments.filter { sPts ->
                sPts.size >= 2 && segmentLength(sPts) >= 0.0005f
            }
            if (!strokeModified) {
                newList.add(ann)
            } else {
                changed = true
                cleanSegments.forEachIndexed { idx, sPts ->
                    newList.add(
                        ann.copy(
                            id = if (idx == 0) ann.id else UUID.randomUUID().toString(),
                            points = sPts
                        )
                    )
                }
            }
        }
        if (changed) {
            pushEraseUndoIfNeeded(pageIndex)
            updateAnnotationsState(newList)
        }
    }

    fun beginPixelEraseSession(pageIndex: Int) = beginStrokeEraseSession(pageIndex)

    fun clearCurrentPageAnnotations() {
        if (_readOnlyMode.value) {
            _editorMessage.value = "Read-only mode — nothing was cleared"
            return
        }
        val p = _currentPageIndex.value
        val lockedKept = _annotations.value.count { it.pageIndex == p && it.isLocked }
        if (_annotations.value.none { it.pageIndex == p && !it.isLocked }) {
            if (lockedKept > 0) {
                _editorMessage.value = "$lockedKept locked item(s) kept — unlock to clear"
            }
            return
        }
        pushGlobalAnnotationUndo(p)
        updateAnnotationsState(_annotations.value.filterNot { it.pageIndex == p && !it.isLocked })
        if (lockedKept > 0) {
            _editorMessage.value = "$lockedKept locked item(s) kept — unlock to clear"
        }
    }

    fun clearAllDocumentAnnotations() {
        if (_readOnlyMode.value) {
            _editorMessage.value = "Read-only mode — nothing was cleared"
            return
        }
        val lockedKept = _annotations.value.count { it.isLocked }
        if (_annotations.value.none { !it.isLocked }) {
            if (lockedKept > 0) {
                _editorMessage.value = "$lockedKept locked item(s) kept — unlock to clear"
            }
            return
        }
        pushGlobalAnnotationUndo(_currentPageIndex.value)
        updateAnnotationsState(_annotations.value.filter { it.isLocked })
        if (lockedKept > 0) {
            _editorMessage.value = "$lockedKept locked item(s) kept — unlock to clear"
        }
    }

    private fun clearUnsavedIfBackAtSavedState() {
        val savedAnns = savedAnnotationsSnapshot ?: return
        val savedBgs = savedBackgroundsSnapshot ?: return
        if (_annotations.value == savedAnns && _pageBackgrounds.value == savedBgs) {
            _hasUnsavedChanges.value = false
            _saveState.value = EditorSaveState.SAVED
        }
    }

    fun undo() {
        if (pageOpBusy) {
            _editorMessage.value = "Page operation running — undo unavailable for a moment"
            return
        }
        if (isUndoRedoBusy || globalUndoStack.isEmpty()) return
        when (val entry = globalUndoStack.removeLast()) {
            is GlobalUndoEntry.AnnotationChange -> {
                globalRedoStack.addLast(
                    GlobalUndoEntry.AnnotationChange(
                        annotations = _annotations.value,
                        pageBackgrounds = _pageBackgrounds.value,
                        actionPageIndex = entry.actionPageIndex
                    )
                )
                _selectedAnnotationIds.value = emptySet()
                _pageBackgrounds.value = entry.pageBackgrounds
                updateAnnotationsState(entry.annotations)
                clearUnsavedIfBackAtSavedState()
                val targetPage = entry.actionPageIndex.coerceIn(0, (_pageCount.value - 1).coerceAtLeast(0))
                if (_currentPageIndex.value != targetPage) {
                    _currentPageIndex.value = targetPage
                    _explicitJumpTick.value++
                    viewModelScope.launch {
                        _document.value?.let { repository.updateDocument(it.copy(lastOpenedPage = targetPage)) }
                    }
                }
                refreshUndoRedoFlags()
            }
            is GlobalUndoEntry.PageOpChange -> {
                val doc = _document.value ?: run {
                    entry.backupPdfFile.delete()
                    refreshUndoRedoFlags()
                    return
                }
                isUndoRedoBusy = true
                viewModelScope.launch {
                    var redoSnap: File? = null
                    var redoEntry: GlobalUndoEntry.PageOpChange? = null
                    try {
                        val file = workingPdfFileFor(doc)
                        val snap = File(repository.undoDirFor(doc.id), "pageredo_${UUID.randomUUID()}.pdf")
                        redoSnap = snap
                        withContext(Dispatchers.IO) { file.copyTo(snap, overwrite = true) }
                        val added = GlobalUndoEntry.PageOpChange(
                            backupPdfFile = snap,
                            annotations = _annotations.value,
                            pageBackgrounds = _pageBackgrounds.value,
                            pageCount = _pageCount.value,
                            actionPageIndex = entry.actionPageIndex
                        )
                        redoEntry = added
                        globalRedoStack.addLast(added)
                        withContext(Dispatchers.IO) { PdfDocumentEngine.copyFileAtomically(entry.backupPdfFile, file) }
                        entry.backupPdfFile.delete()
                        syncCleanRenderBeforeRevision(doc.id, file)
                        _selectedAnnotationIds.value = emptySet()
                        _pageBackgrounds.value = entry.pageBackgrounds
                        _pageCount.value = entry.pageCount
                        val targetPage = entry.actionPageIndex.coerceIn(0, (entry.pageCount - 1).coerceAtLeast(0))
                        _currentPageIndex.value = targetPage
                        _explicitJumpTick.value++
                        _pdfPageRevision.value++
                        updateAnnotationsState(entry.annotations)
                        refreshUndoRedoFlags()
                        refreshPageMetadataAsync(file)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        // Failure must not lose the undo step or leave a phantom
                        // redo entry: drop the redo snapshot and put the entry
                        // back so the user can retry.
                        redoEntry?.let { globalRedoStack.remove(it) }
                        redoSnap?.delete()
                        if (entry.backupPdfFile.exists()) {
                            globalUndoStack.addLast(entry)
                        }
                        _editorMessage.value = "Page undo/redo failed: ${e.message ?: e.javaClass.simpleName}"
                        refreshUndoRedoFlags()
                    } finally {
                        isUndoRedoBusy = false
                    }
                }
            }
        }
    }

    fun redo() {
        if (pageOpBusy) {
            _editorMessage.value = "Page operation running — redo unavailable for a moment"
            return
        }
        if (isUndoRedoBusy || globalRedoStack.isEmpty()) return
        when (val entry = globalRedoStack.removeLast()) {
            is GlobalUndoEntry.AnnotationChange -> {
                globalUndoStack.addLast(
                    GlobalUndoEntry.AnnotationChange(
                        annotations = _annotations.value,
                        pageBackgrounds = _pageBackgrounds.value,
                        actionPageIndex = entry.actionPageIndex
                    )
                )
                _selectedAnnotationIds.value = emptySet()
                _pageBackgrounds.value = entry.pageBackgrounds
                updateAnnotationsState(entry.annotations)
                clearUnsavedIfBackAtSavedState()
                val targetPage = entry.actionPageIndex.coerceIn(0, (_pageCount.value - 1).coerceAtLeast(0))
                if (_currentPageIndex.value != targetPage) {
                    _currentPageIndex.value = targetPage
                    _explicitJumpTick.value++
                    viewModelScope.launch {
                        _document.value?.let { repository.updateDocument(it.copy(lastOpenedPage = targetPage)) }
                    }
                }
                refreshUndoRedoFlags()
            }
            is GlobalUndoEntry.PageOpChange -> {
                val doc = _document.value ?: run {
                    entry.backupPdfFile.delete()
                    refreshUndoRedoFlags()
                    return
                }
                isUndoRedoBusy = true
                viewModelScope.launch {
                    var undoSnap: File? = null
                    var undoEntry: GlobalUndoEntry.PageOpChange? = null
                    try {
                        val file = workingPdfFileFor(doc)
                        val snap = File(repository.undoDirFor(doc.id), "pageundo_${UUID.randomUUID()}.pdf")
                        undoSnap = snap
                        withContext(Dispatchers.IO) { file.copyTo(snap, overwrite = true) }
                        val added = GlobalUndoEntry.PageOpChange(
                            backupPdfFile = snap,
                            annotations = _annotations.value,
                            pageBackgrounds = _pageBackgrounds.value,
                            pageCount = _pageCount.value,
                            actionPageIndex = entry.actionPageIndex
                        )
                        undoEntry = added
                        globalUndoStack.addLast(added)
                        withContext(Dispatchers.IO) { PdfDocumentEngine.copyFileAtomically(entry.backupPdfFile, file) }
                        entry.backupPdfFile.delete()
                        syncCleanRenderBeforeRevision(doc.id, file)
                        _selectedAnnotationIds.value = emptySet()
                        _pageBackgrounds.value = entry.pageBackgrounds
                        _pageCount.value = entry.pageCount
                        val targetPage = entry.actionPageIndex.coerceIn(0, (entry.pageCount - 1).coerceAtLeast(0))
                        _currentPageIndex.value = targetPage
                        _explicitJumpTick.value++
                        _pdfPageRevision.value++
                        updateAnnotationsState(entry.annotations)
                        refreshUndoRedoFlags()
                        refreshPageMetadataAsync(file)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        undoEntry?.let { globalUndoStack.remove(it) }
                        undoSnap?.delete()
                        if (entry.backupPdfFile.exists()) {
                            globalRedoStack.addLast(entry)
                        }
                        _editorMessage.value = "Page undo/redo failed: ${e.message ?: e.javaClass.simpleName}"
                        refreshUndoRedoFlags()
                    } finally {
                        isUndoRedoBusy = false
                    }
                }
            }
        }
    }

    // --- Selection & Edit (Section 5.8) ---
    fun setSelectedAnnotations(ids: Set<String>) { _selectedAnnotationIds.value = ids }

    fun modifySelectedAnnotations(transform: (PageAnnotation) -> PageAnnotation) {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty() || _readOnlyMode.value) return
        val updated = _annotations.value.map { if (it.id in sel && !it.isLocked) transform(it) else it }
        // No-op (all locked, stale ids, or transform changed nothing):
        // pushing undo here would wipe redo and mark the doc dirty.
        if (updated == _annotations.value) return
        pushGlobalAnnotationUndo(_currentPageIndex.value)
        updateAnnotationsState(updated)
    }

    fun bringSelectedToFront() {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty()) return
        val maxLayer = _annotations.value.maxOfOrNull { it.layerOrder } ?: 0
        var next = maxLayer + 1
        modifySelectedAnnotations { it.copy(layerOrder = next++) }
    }

    fun sendSelectedToBack() {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty()) return
        val minLayer = _annotations.value.minOfOrNull { it.layerOrder } ?: 0
        var next = minLayer - sel.size
        modifySelectedAnnotations { it.copy(layerOrder = next++) }
    }

    fun bringSelectedForward() {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty() || _readOnlyMode.value) return
        val page = _currentPageIndex.value
        val ordered = _annotations.value
            .withIndex()
            .filter { it.value.pageIndex == page }
            .sortedWith(compareBy<IndexedValue<PageAnnotation>> { it.value.layerOrder }.thenBy { it.index })
            .map { it.value }
            .toMutableList()
        if (ordered.size < 2) return
        var moved = false
        for (i in ordered.size - 2 downTo 0) {
            if (ordered[i].id in sel && !ordered[i].isLocked && ordered[i + 1].id !in sel) {
                val tmp = ordered[i]
                ordered[i] = ordered[i + 1]
                ordered[i + 1] = tmp
                moved = true
            }
        }
        if (!moved) return
        val layerById = ordered.withIndex().associate { (idx, ann) -> ann.id to idx }
        pushGlobalAnnotationUndo(page)
        val updated = _annotations.value.map { ann ->
            layerById[ann.id]?.let { newLayer -> ann.copy(layerOrder = newLayer) } ?: ann
        }
        updateAnnotationsState(updated)
    }

    fun sendSelectedBackward() {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty() || _readOnlyMode.value) return
        val page = _currentPageIndex.value
        val ordered = _annotations.value
            .withIndex()
            .filter { it.value.pageIndex == page }
            .sortedWith(compareBy<IndexedValue<PageAnnotation>> { it.value.layerOrder }.thenBy { it.index })
            .map { it.value }
            .toMutableList()
        if (ordered.size < 2) return
        var moved = false
        for (i in 1 until ordered.size) {
            if (ordered[i].id in sel && !ordered[i].isLocked && ordered[i - 1].id !in sel) {
                val tmp = ordered[i]
                ordered[i] = ordered[i - 1]
                ordered[i - 1] = tmp
                moved = true
            }
        }
        if (!moved) return
        val layerById = ordered.withIndex().associate { (idx, ann) -> ann.id to idx }
        pushGlobalAnnotationUndo(page)
        val updated = _annotations.value.map { ann ->
            layerById[ann.id]?.let { newLayer -> ann.copy(layerOrder = newLayer) } ?: ann
        }
        updateAnnotationsState(updated)
    }

    fun flipSelectedAnnotations(horizontal: Boolean) {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty() || _readOnlyMode.value) return
        modifySelectedAnnotations { ann ->
            if (ann.points.isNotEmpty()) {
                val minX = ann.points.minOf { it.x }
                val maxX = ann.points.maxOf { it.x }
                val minY = ann.points.minOf { it.y }
                val maxY = ann.points.maxOf { it.y }
                val newPts = ann.points.map { pt ->
                    if (horizontal) pt.copy(x = (minX + maxX - pt.x).coerceIn(0f, 1f))
                    else pt.copy(y = (minY + maxY - pt.y).coerceIn(0f, 1f))
                }
                ann.copy(points = newPts)
            } else {
                val mirroredRot = if (ann.rotationDeg != 0f) (-ann.rotationDeg + 360f) % 360f else 0f
                if (horizontal) ann.copy(flipX = !ann.flipX, rotationDeg = mirroredRot)
                else ann.copy(flipY = !ann.flipY, rotationDeg = mirroredRot)
            }
        }
    }

    fun updateSelectedShapeGeometryHelper(
        showCenterPoint: Boolean? = null,
        showIncircle: Boolean? = null,
        showCircumcircle: Boolean? = null,
        geometryDashStyle: StrokeDashStyle? = null,
        geometryColorArgb: Int? = null,
        clearGeometryColor: Boolean = false,
        geometryStrokeWidth: Float? = null,
        centerPointColorArgb: Int? = null,
        incircleColorArgb: Int? = null,
        incircleDashStyle: StrokeDashStyle? = null,
        incircleStrokeWidth: Float? = null,
        circumcircleColorArgb: Int? = null,
        circumcircleDashStyle: StrokeDashStyle? = null,
        circumcircleStrokeWidth: Float? = null
    ) {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty() || _readOnlyMode.value) return
        modifySelectedAnnotations { ann ->
            if (ann.type != AnnotationType.SHAPE) ann
            else ann.copy(
                showCenterPoint = showCenterPoint ?: ann.showCenterPoint,
                showIncircle = showIncircle ?: ann.showIncircle,
                showCircumcircle = showCircumcircle ?: ann.showCircumcircle,
                geometryDashStyle = geometryDashStyle ?: ann.geometryDashStyle,
                geometryColorArgb = if (clearGeometryColor) null else (geometryColorArgb ?: ann.geometryColorArgb),
                geometryStrokeWidth = geometryStrokeWidth?.coerceIn(1f, 16f) ?: ann.geometryStrokeWidth,
                centerPointColorArgb = centerPointColorArgb ?: ann.centerPointColorArgb,
                incircleColorArgb = incircleColorArgb ?: ann.incircleColorArgb,
                incircleDashStyle = incircleDashStyle ?: ann.incircleDashStyle,
                incircleStrokeWidth = incircleStrokeWidth?.coerceIn(1f, 16f) ?: ann.incircleStrokeWidth,
                circumcircleColorArgb = circumcircleColorArgb ?: ann.circumcircleColorArgb,
                circumcircleDashStyle = circumcircleDashStyle ?: ann.circumcircleDashStyle,
                circumcircleStrokeWidth = circumcircleStrokeWidth?.coerceIn(1f, 16f) ?: ann.circumcircleStrokeWidth
            )
        }
    }

    fun toggleLockSelected() {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty()) return
        if (_readOnlyMode.value) {
            _editorMessage.value = "Read-only mode — lock state unchanged"
            return
        }
        if (_annotations.value.none { it.id in sel }) return
        pushGlobalAnnotationUndo(_currentPageIndex.value)
        val allLocked = _annotations.value.filter { it.id in sel }.all { it.isLocked }
        updateAnnotationsState(_annotations.value.map { if (it.id in sel) it.copy(isLocked = !allLocked) else it })
    }

    fun groupOrUngroupSelected() {
        val sel = _selectedAnnotationIds.value
        if (sel.size < 2 || _readOnlyMode.value) return
        // Locked items keep their grouping; stale ids don't count.
        val selected = _annotations.value.filter { it.id in sel && !it.isLocked }
        if (selected.size < 2) return
        val selectedIds = selected.mapTo(HashSet()) { it.id }
        val sameGroup = selected.mapNotNull { it.groupId }.distinct().size == 1 && selected.all { it.groupId != null }
        val newGroupId = if (sameGroup) null else UUID.randomUUID().toString()
        pushGlobalAnnotationUndo(_currentPageIndex.value)
        updateAnnotationsState(_annotations.value.map { if (it.id in selectedIds) it.copy(groupId = newGroupId) else it })
    }

    fun copySelectedAnnotations() {
        val sel = _selectedAnnotationIds.value
        annotationClipboard = _annotations.value.filter { it.id in sel }
        _hasAnnotationClipboard.value = annotationClipboard.isNotEmpty()
    }

    fun cutSelectedAnnotations() {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty()) return
        if (_readOnlyMode.value) {
            _editorMessage.value = "Read-only mode — nothing was cut"
            return
        }
        val deletable = _annotations.value.filter { it.id in sel && !it.isLocked }
        if (deletable.isEmpty()) {
            _editorMessage.value = "Locked — unlock it first to cut"
            return
        }
        annotationClipboard = deletable
        _hasAnnotationClipboard.value = true
        deleteSelectedAnnotations()
    }

    fun duplicateSelectedAnnotationsInPlace() {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty() || _readOnlyMode.value) return
        val p = _currentPageIndex.value
        val toDup = _annotations.value.filter { it.id in sel && it.pageIndex == p }
        if (toDup.isEmpty()) return
        pushGlobalAnnotationUndo(p)
        var maxLayer = _annotations.value.filter { it.pageIndex == p }.maxOfOrNull { it.layerOrder } ?: 0
        val groupRemap = mutableMapOf<String, String>()
        val duped = toDup.map { ann ->
            maxLayer++
            ann.copy(
                id = UUID.randomUUID().toString(),
                isLocked = false,
                groupId = ann.groupId?.let { gid -> groupRemap.getOrPut(gid) { UUID.randomUUID().toString() } },
                layerOrder = maxLayer,
                left = (ann.left + 0.025f).coerceAtMost(0.95f),
                top = (ann.top + 0.025f).coerceAtMost(0.95f),
                right = (ann.right + 0.025f).coerceAtMost(0.98f),
                bottom = (ann.bottom + 0.025f).coerceAtMost(0.98f),
                points = ann.points.map { it.copy(x = (it.x + 0.025f).coerceIn(0f, 1f), y = (it.y + 0.025f).coerceIn(0f, 1f)) }
            )
        }
        updateAnnotationsState(_annotations.value + duped)
        _selectedAnnotationIds.value = duped.map { it.id }.toSet()
    }

    fun adjustSelectedSize(delta: Float) {
        if (_selectedAnnotationIds.value.isEmpty() || _readOnlyMode.value) return
        modifySelectedAnnotations { ann ->
            if (ann.type == AnnotationType.TEXT_BOX) {
                ann.copy(fontSizeSp = (ann.fontSizeSp + delta * 1.5f).coerceIn(4f, 140f))
            } else {
                ann.copy(strokeWidth = (ann.strokeWidth + delta).coerceIn(0.25f, 48f))
            }
        }
    }

    fun setSelectedSize(sizeValue: Float) {
        if (_selectedAnnotationIds.value.isEmpty() || _readOnlyMode.value) return
        modifySelectedAnnotations { ann ->
            when (ann.type) {
                AnnotationType.TEXT_BOX -> {
                    ann.copy(fontSizeSp = sizeValue.coerceIn(4f, 140f))
                }
                AnnotationType.STICKER, AnnotationType.RESOURCE_OBJECT -> {
                    val clamped = sizeValue.coerceIn(0.25f, 48f)
                    val prev = ann.strokeWidth.coerceAtLeast(0.25f)
                    val ratio = (clamped / prev).coerceIn(0.35f, 3.0f)
                    val cx = (ann.left + ann.right) * 0.5f
                    val cy = (ann.top + ann.bottom) * 0.5f
                    val halfW = ((kotlin.math.abs(ann.right - ann.left) * 0.5f) * ratio).coerceIn(0.015f, 0.48f)
                    val halfH = ((kotlin.math.abs(ann.bottom - ann.top) * 0.5f) * ratio).coerceIn(0.015f, 0.48f)
                    val nl = (cx - halfW).coerceIn(0f, (1f - halfW * 2f).coerceAtLeast(0f))
                    val nt = (cy - halfH).coerceIn(0f, (1f - halfH * 2f).coerceAtLeast(0f))
                    ann.copy(
                        strokeWidth = clamped,
                        left = nl,
                        top = nt,
                        right = (nl + halfW * 2f).coerceAtMost(1f),
                        bottom = (nt + halfH * 2f).coerceAtMost(1f)
                    )
                }
                else -> {
                    ann.copy(strokeWidth = sizeValue.coerceIn(0.25f, 48f))
                }
            }
        }
    }

    fun toggleSelectedBold() {
        val sel = _selectedAnnotationIds.value
        val texts = _annotations.value.filter { it.id in sel && it.type == AnnotationType.TEXT_BOX }
        if (texts.isEmpty()) return
        val next = !texts.all { it.isBold }
        modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(isBold = next) else it }
    }

    fun toggleSelectedItalic() {
        val sel = _selectedAnnotationIds.value
        val texts = _annotations.value.filter { it.id in sel && it.type == AnnotationType.TEXT_BOX }
        if (texts.isEmpty()) return
        val next = !texts.all { it.isItalic }
        modifySelectedAnnotations { if (it.type == AnnotationType.TEXT_BOX) it.copy(isItalic = next) else it }
    }

    fun selectAllOnCurrentPage() {
        val p = _currentPageIndex.value
        _selectedAnnotationIds.value = _annotations.value.filter { it.pageIndex == p && !it.isLocked }.map { it.id }.toSet()
        _activeTool.value = EditorTool.SELECT
    }

    fun pasteAnnotationsOnCurrentPage(targetPageIndex: Int = _currentPageIndex.value) {
        if (annotationClipboard.isEmpty() || _readOnlyMode.value) return
        val p = targetPageIndex.coerceIn(0, (_pageCount.value - 1).coerceAtLeast(0))
        pushGlobalAnnotationUndo(p)
        var maxLayer = _annotations.value.filter { it.pageIndex == p }.maxOfOrNull { it.layerOrder } ?: 0
        val groupRemap = mutableMapOf<String, String>()
        val pasted = annotationClipboard.map { ann ->
            maxLayer++
            ann.copy(
                id = UUID.randomUUID().toString(),
                // Copies start unlocked (like paste-at-position selection
                // expects) and on top of the target page's existing items.
                isLocked = false,
                layerOrder = maxLayer,
                groupId = ann.groupId?.let { gid -> groupRemap.getOrPut(gid) { UUID.randomUUID().toString() } },
                pageIndex = p,
                left = (ann.left + 0.03f).coerceAtMost(0.95f),
                top = (ann.top + 0.03f).coerceAtMost(0.95f),
                right = (ann.right + 0.03f).coerceAtMost(0.98f),
                bottom = (ann.bottom + 0.03f).coerceAtMost(0.98f),
                points = ann.points.map { it.copy(x = (it.x + 0.03f).coerceIn(0f, 1f), y = (it.y + 0.03f).coerceIn(0f, 1f)) }
            )
        }
        updateAnnotationsState(_annotations.value + pasted)
        _selectedAnnotationIds.value = pasted.map { it.id }.toSet()
    }

    fun pasteAnnotationsOnCurrentPageAt(normX: Float, normY: Float) =
        pasteAnnotationsAt(_currentPageIndex.value, normX, normY)

    /** Pastes onto [targetPageIndex] — the page actually long-pressed, not whichever page is current. */
    fun pasteAnnotationsAt(targetPageIndex: Int, normX: Float, normY: Float) {
        if (annotationClipboard.isEmpty() || _readOnlyMode.value) return
        val p = targetPageIndex.coerceIn(0, (_pageCount.value - 1).coerceAtLeast(0))
        var minL = Float.MAX_VALUE
        var minT = Float.MAX_VALUE
        var maxR = -Float.MAX_VALUE
        var maxB = -Float.MAX_VALUE
        annotationClipboard.forEach { ann ->
            if (ann.points.isNotEmpty()) {
                ann.points.forEach { pt ->
                    minL = minOf(minL, pt.x)
                    maxR = maxOf(maxR, pt.x)
                    minT = minOf(minT, pt.y)
                    maxB = maxOf(maxB, pt.y)
                }
            } else {
                minL = minOf(minL, minOf(ann.left, ann.right))
                maxR = maxOf(maxR, maxOf(ann.left, ann.right))
                minT = minOf(minT, minOf(ann.top, ann.bottom))
                maxB = maxOf(maxB, maxOf(ann.top, ann.bottom))
            }
        }
        if (minL > maxR || minT > maxB) {
            pasteAnnotationsOnCurrentPage(p)
            return
        }
        val cx = (minL + maxR) * 0.5f
        val cy = (minT + maxB) * 0.5f
        val rawDx = normX.coerceIn(0.02f, 0.98f) - cx
        val rawDy = normY.coerceIn(0.02f, 0.98f) - cy
        val dx = rawDx.coerceIn(-minL, 1f - maxR)
        val dy = rawDy.coerceIn(-minT, 1f - maxB)

        pushGlobalAnnotationUndo(p)
        var maxLayer = _annotations.value.filter { it.pageIndex == p }.maxOfOrNull { it.layerOrder } ?: 0
        val groupRemap = mutableMapOf<String, String>()
        val pasted = annotationClipboard.map { ann ->
            maxLayer++
            ann.copy(
                id = UUID.randomUUID().toString(),
                isLocked = false,
                groupId = ann.groupId?.let { gid -> groupRemap.getOrPut(gid) { UUID.randomUUID().toString() } },
                pageIndex = p,
                layerOrder = maxLayer,
                left = (ann.left + dx).coerceIn(0f, 1f),
                top = (ann.top + dy).coerceIn(0f, 1f),
                right = (ann.right + dx).coerceIn(0f, 1f),
                bottom = (ann.bottom + dy).coerceIn(0f, 1f),
                points = ann.points.map { it.copy(x = (it.x + dx).coerceIn(0f, 1f), y = (it.y + dy).coerceIn(0f, 1f)) }
            )
        }
        updateAnnotationsState(_annotations.value + pasted)
        _selectedAnnotationIds.value = pasted.map { it.id }.toSet()
        _activeTool.value = EditorTool.SELECT
    }

    fun deleteSelectedAnnotations() {
        val sel = _selectedAnnotationIds.value
        if (sel.isEmpty()) return
        // Explicit Delete must not be blocked by eraser category filters.
        eraseAnnotationsByIds(_currentPageIndex.value, sel, respectEraserFilter = false)
        // Keep any locked survivors selected so the user sees what remains.
        val remainingIds = _annotations.value.mapTo(HashSet()) { it.id }
        _selectedAnnotationIds.value = sel.filterTo(HashSet()) { it in remainingIds }
    }

    private fun updateAnnotationsState(newList: List<PageAnnotation>) {
        _annotations.value = newList
        val currentSel = _selectedAnnotationIds.value
        if (currentSel.isNotEmpty()) {
            val validIds = newList.mapTo(HashSet(newList.size)) { it.id }
            val pruned = currentSel.filterTo(HashSet()) { it in validIds }
            if (pruned.size != currentSel.size) {
                _selectedAnnotationIds.value = pruned
            }
        }
        markDirtyAndScheduleAutoSave()
        scheduleDraftSnapshot()
    }

    private suspend fun syncCleanRenderBeforeRevision(docId: String, file: File) {
        renderCache.invalidateFile(file.absolutePath)
        val cleanDest = File(app.cacheDir, "clean_render_$docId.pdf")
        val ok = withContext(Dispatchers.IO) {
            PdfDocumentEngine.createCleanRenderFile(file, cleanDest)
        }
        if (ok) {
            renderCache.invalidateFile(cleanDest.absolutePath)
            _cleanRenderFile.value = cleanDest
        } else {
            if (cleanDest.exists()) cleanDest.delete()
            _cleanRenderFile.value = file
        }
    }

    // --- Page Operations (Section 6, 16, 20) ---
    private suspend fun createPageOpSnapshot(actionPageIndex: Int = _currentPageIndex.value): GlobalUndoEntry.PageOpChange? {
        val doc = _document.value ?: return null
        val file = workingPdfFileFor(doc)
        val snapFile = File(repository.undoDirFor(doc.id), "pageop_${UUID.randomUUID()}.pdf")
        withContext(Dispatchers.IO) { file.copyTo(snapFile, overwrite = true) }
        return GlobalUndoEntry.PageOpChange(
            backupPdfFile = snapFile,
            annotations = _annotations.value,
            pageBackgrounds = _pageBackgrounds.value,
            pageCount = _pageCount.value,
            actionPageIndex = actionPageIndex
        )
    }

    private fun commitPageOpSnapshot(snapshot: GlobalUndoEntry.PageOpChange?) {
        snapshot ?: return
        clearRedoStack()
        globalUndoStack.addLast(snapshot)
        trimUndoStackIfNeeded()
        refreshUndoRedoFlags()
    }

    fun deletePages(indicesToDelete: Set<Int>) {
        val doc = _document.value ?: return
        val total = _pageCount.value
        val remaining = (0 until total).filterNot { it in indicesToDelete }
        if (remaining.isEmpty()) {
            _editorMessage.value = "Cannot delete last page"
            return
        }
        launchPageOp {
            val snap = createPageOpSnapshot(_currentPageIndex.value)
            val file = workingPdfFileFor(doc)
            if (PdfDocumentEngine.applyPageOrderAndEdits(file, remaining)) {
                val indexMap = remaining.withIndex().associate { (newIdx, oldIdx) -> oldIdx to newIdx }
                val remappedAnns = _annotations.value.mapNotNull { ann ->
                    indexMap[ann.pageIndex]?.let { newP -> ann.copy(pageIndex = newP) }
                }
                _pageBackgrounds.value = _pageBackgrounds.value.mapNotNull { (oldP, spec) ->
                    indexMap[oldP]?.let { newP -> newP to spec }
                }.toMap()
                syncCleanRenderBeforeRevision(doc.id, file)
                _pageCount.value = remaining.size
                _currentPageIndex.value = _currentPageIndex.value.coerceIn(0, remaining.size - 1)
                _explicitJumpTick.value++
                _pdfPageRevision.value++
                updateAnnotationsState(remappedAnns)
                commitPageOpSnapshot(snap)
                refreshPageMetadataAsync(file)
            } else {
                snap?.backupPdfFile?.delete()
            }
        }
    }

    fun duplicatePages(indicesToDup: Set<Int>) {
        val doc = _document.value ?: return
        launchPageOp {
            val snap = createPageOpSnapshot(_currentPageIndex.value)
            val total = _pageCount.value
            val newOrder = mutableListOf<Int>()
            val newAnns = mutableListOf<PageAnnotation>()
            val newBgs = mutableMapOf<Int, PageBackgroundSpec>()
            var newPageCursor = 0
            for (oldIdx in 0 until total) {
                newOrder.add(oldIdx)
                newAnns.addAll(_annotations.value.filter { it.pageIndex == oldIdx }.map { it.copy(pageIndex = newPageCursor) })
                _pageBackgrounds.value[oldIdx]?.let { newBgs[newPageCursor] = it }
                newPageCursor++
                if (oldIdx in indicesToDup) {
                    newOrder.add(oldIdx)
                    newAnns.addAll(
                        _annotations.value.filter { it.pageIndex == oldIdx }
                            .map { it.copy(id = UUID.randomUUID().toString(), pageIndex = newPageCursor) }
                    )
                    _pageBackgrounds.value[oldIdx]?.let { newBgs[newPageCursor] = it }
                    newPageCursor++
                }
            }
            val file = workingPdfFileFor(doc)
            if (PdfDocumentEngine.applyPageOrderAndEdits(file, newOrder)) {
                syncCleanRenderBeforeRevision(doc.id, file)
                _pageBackgrounds.value = newBgs
                _pageCount.value = newOrder.size
                _pdfPageRevision.value++
                updateAnnotationsState(newAnns)
                commitPageOpSnapshot(snap)
                refreshPageMetadataAsync(file)
                _editorMessage.value = "Duplicated ${indicesToDup.size} page(s)"
            } else {
                snap?.backupPdfFile?.delete()
            }
        }
    }

    private fun rotateAnnotationSingleCw90(ann: PageAnnotation, oldAspect: Float): PageAnnotation {
        val safeOldAsp = oldAspect.coerceIn(0.25f, 4f)
        if (ann.type == AnnotationType.INK_STROKE || ann.type == AnnotationType.HIGHLIGHTER) {
            if (ann.points.isNotEmpty()) {
                val rotatedPts = ann.points.map { pt ->
                    pt.copy(x = (1f - pt.y).coerceIn(0f, 1f), y = pt.x.coerceIn(0f, 1f))
                }
                return ann.copy(
                    points = rotatedPts,
                    left = rotatedPts.minOf { it.x },
                    top = rotatedPts.minOf { it.y },
                    right = rotatedPts.maxOf { it.x },
                    bottom = rotatedPts.maxOf { it.y }
                )
            }
        }
        val oldL = ann.left
        val oldR = ann.right
        val oldT = ann.top
        val oldB = ann.bottom
        val cx = (oldL + oldR) * 0.5f
        val cy = (oldT + oldB) * 0.5f
        val ncx = 1f - cy
        val ncy = cx
        val halfDx = (oldR - oldL) * 0.5f * safeOldAsp
        val halfDy = (oldB - oldT) * 0.5f / safeOldAsp
        val isPinBadge = ann.type == AnnotationType.STICKY_NOTE ||
            ann.type == AnnotationType.INTERNAL_LINK ||
            ann.type == AnnotationType.VOICE_NOTE
        val nextRot = if (isPinBadge) ann.rotationDeg else (((ann.rotationDeg + 90f) % 360f) + 360f) % 360f
        val nl = ncx - halfDx
        val nr = ncx + halfDx
        val nt = ncy - halfDy
        val nb = ncy + halfDy
        val rotatedPts = if (ann.type == AnnotationType.SHAPE && ann.points.isNotEmpty()) {
            ann.points.map { pt -> pt.copy(x = (1f - pt.y).coerceIn(0f, 1f), y = pt.x.coerceIn(0f, 1f)) }
        } else ann.points
        return ann.copy(
            points = rotatedPts,
            left = nl,
            right = nr,
            top = nt,
            bottom = nb,
            rotationDeg = nextRot
        )
    }

    fun rotatePages(indices: Set<Int>, degrees: Int) {
        val doc = _document.value ?: return
        if (indices.isEmpty()) return
        launchPageOp {
            val snap = createPageOpSnapshot(_currentPageIndex.value)
            val total = _pageCount.value
            val order = (0 until total).toList()
            val rotMap = indices.associateWith { degrees }
            val file = workingPdfFileFor(doc)
            if (PdfDocumentEngine.applyPageOrderAndEdits(file, order, rotMap)) {
                renderCache.invalidateFile(file.absolutePath)
                _cleanRenderFile.value?.let { cleanF ->
                    if (cleanF.absolutePath != file.absolutePath) {
                        withContext(Dispatchers.IO) { runCatching { file.copyTo(cleanF, overwrite = true) } }
                        renderCache.invalidateFile(cleanF.absolutePath)
                    }
                }
                val cwSteps = (((degrees / 90) % 4) + 4) % 4
                val oldAspects = _pageAspectRatios.value
                val nextAnns = if (cwSteps > 0) {
                    _annotations.value.map { ann ->
                        if (ann.pageIndex in indices) {
                            var cur = ann
                            var stepAspect = oldAspects.getOrNull(ann.pageIndex)?.takeIf { it > 0f } ?: 0.707f
                            repeat(cwSteps) {
                                cur = rotateAnnotationSingleCw90(cur, stepAspect)
                                stepAspect = (1f / stepAspect).coerceIn(0.35f, 3.0f)
                            }
                            cur
                        } else ann
                    }
                } else {
                    _annotations.value
                }

                val isQuarterTurn = (kotlin.math.abs(degrees) % 180) == 90
                if (isQuarterTurn && oldAspects.isNotEmpty()) {
                    _pageAspectRatios.value = oldAspects.mapIndexed { idx, oldAsp ->
                        if (idx in indices && oldAsp > 0f) (1f / oldAsp).coerceIn(0.45f, 2.2f) else oldAsp
                    }
                }
                if (nextAnns != _annotations.value) {
                    updateAnnotationsState(nextAnns)
                }
                _pdfPageRevision.value++
                markDirtyAndScheduleAutoSave()
                commitPageOpSnapshot(snap)
                refreshPageMetadataAsync(file)
                scheduleDraftSnapshot()
                _editorMessage.value = "Rotated ${indices.size} page(s)"
            } else {
                snap?.backupPdfFile?.delete()
            }
        }
    }

    fun reorderPages(newOrder: List<Int>, focusPageIndex: Int? = null) {
        val doc = _document.value ?: return
        if (newOrder.size != _pageCount.value) return
        launchPageOp {
            val prevPage = _currentPageIndex.value
            val snap = createPageOpSnapshot(prevPage)
            val file = workingPdfFileFor(doc)
            if (PdfDocumentEngine.applyPageOrderAndEdits(file, newOrder)) {
                val oldToNew = newOrder.withIndex().associate { (newIdx, oldIdx) -> oldIdx to newIdx }
                val remapped = _annotations.value.mapNotNull { ann ->
                    oldToNew[ann.pageIndex]?.let { np -> ann.copy(pageIndex = np) }
                }
                _pageBackgrounds.value = _pageBackgrounds.value.mapNotNull { (oldP, spec) ->
                    oldToNew[oldP]?.let { np -> np to spec }
                }.toMap()
                val oldAspects = _pageAspectRatios.value
                if (oldAspects.size == newOrder.size) {
                    _pageAspectRatios.value = newOrder.map { oldIdx -> oldAspects.getOrElse(oldIdx) { 0.707f } }
                }
                renderCache.invalidateFile(file.absolutePath)
                _cleanRenderFile.value?.let { cleanF ->
                    if (cleanF.absolutePath != file.absolutePath) {
                        withContext(Dispatchers.IO) { runCatching { file.copyTo(cleanF, overwrite = true) } }
                        renderCache.invalidateFile(cleanF.absolutePath)
                    }
                }
                _currentPageIndex.value = focusPageIndex?.takeIf { it in newOrder.indices } ?: (oldToNew[prevPage] ?: 0)
                _explicitJumpTick.value++
                _pdfPageRevision.value++
                updateAnnotationsState(remapped)
                commitPageOpSnapshot(snap)
                refreshPageMetadataAsync(file)
            } else {
                snap?.backupPdfFile?.delete()
            }
        }
    }

    fun updateCurrentDocumentPageLayout(layout: PageLayoutConfig) {
        _docPageLayout.value = layout
        val doc = _document.value ?: return
        launchPageOp {
            PdfDocumentEngine.updateEmbeddedPageLayout(workingPdfFileFor(doc), layout)
            settingsRepository.setDefaultPageLayout(
                size = layout.pageSize.name,
                orientation = layout.orientation.name,
                pattern = layout.template.name,
                bgArgb = layout.pageColorArgb
            )
            markDirtyAndScheduleAutoSave()
            scheduleDraftSnapshot()
        }
    }

    fun updateCurrentDocumentCover(coverStyle: NotebookCoverStyle) {
        val doc = _document.value ?: return
        if (doc.originType != DocumentOrigin.WORKSPACE.name) return
        if (coverStyle == _coverStyle.value) return
        launchPageOp {
            val snap = createPageOpSnapshot(_currentPageIndex.value)
            val file = workingPdfFileFor(doc)
            // Delta: +1 cover page added, 0 existing cover restyled,
            // -1 cover page removed (NONE), null = failed.
            val delta = PdfDocumentEngine.updateDocumentCoverStyle(app, file, doc.name.removeSuffix(".pdf"), coverStyle)
            if (delta != null) {
                if (delta != 0) {
                    val shiftedAnns = _annotations.value.mapNotNull { ann ->
                        val np = ann.pageIndex + delta
                        if (np < 0) null else ann.copy(pageIndex = np)
                    }
                    _pageBackgrounds.value = _pageBackgrounds.value
                        .mapKeys { (p, _) -> p + delta }
                        .filterKeys { it >= 0 }
                    updateAnnotationsState(shiftedAnns)
                }
                _coverStyle.value = coverStyle
                syncCleanRenderBeforeRevision(doc.id, file)
                _pageCount.value = PdfDocumentEngine.getPageCount(file)
                _currentPageIndex.value = 0
                _explicitJumpTick.value++
                _pdfPageRevision.value++
                commitPageOpSnapshot(snap)
                refreshPageMetadataAsync(file)
                _editorMessage.value = if (coverStyle == NotebookCoverStyle.NONE) "Cover removed" else "Cover photo added"
            } else {
                snap?.backupPdfFile?.delete()
            }
        }
    }

    fun addBlankPage(insertPosition: Int, template: PageTemplate? = null) {
        val doc = _document.value ?: return
        val layout = _docPageLayout.value
        val effectiveTemplate = template ?: layout.template
        launchPageOp {
            val snap = createPageOpSnapshot(_currentPageIndex.value)
            val file = workingPdfFileFor(doc)
            if (
                PdfDocumentEngine.insertBlankPageAt(
                    file = file,
                    insertAt = insertPosition,
                    template = effectiveTemplate,
                    size = layout.pageSize,
                    orientation = layout.orientation,
                    bgColorArgb = layout.pageColorArgb,
                    useExplicitSize = true,
                    customWidthPt = layout.customSizeWidthPt,
                    customHeightPt = layout.customSizeHeightPt
                )
            ) {
                val shifted = _annotations.value.map { ann ->
                    if (ann.pageIndex >= insertPosition) ann.copy(pageIndex = ann.pageIndex + 1) else ann
                }
                _pageBackgrounds.value = _pageBackgrounds.value.mapKeys { (p, _) ->
                    if (p >= insertPosition) p + 1 else p
                }
                syncCleanRenderBeforeRevision(doc.id, file)
                _pageCount.value = PdfDocumentEngine.getPageCount(file)
                _currentPageIndex.value = insertPosition.coerceIn(0, (_pageCount.value - 1).coerceAtLeast(0))
                _explicitJumpTick.value++
                _pdfPageRevision.value++
                updateAnnotationsState(shifted)
                commitPageOpSnapshot(snap)
                refreshPageMetadataAsync(file)
            } else {
                snap?.backupPdfFile?.delete()
            }
        }
    }

    fun copyOrCutPage(pageIndex: Int, isCut: Boolean) {
        copyOrCutPages(listOf(pageIndex), isCut)
    }

    fun copyOrCutPages(pageIndices: List<Int>, isCut: Boolean) {
        if (isCut && _readOnlyMode.value) {
            _editorMessage.value = "Read-only mode — pages cannot be cut"
            return
        }
        val doc = _document.value ?: return
        val clean = pageIndices.filter { it in 0 until _pageCount.value }.distinct().sorted()
        if (clean.isEmpty()) return
        val file = workingPdfFileFor(doc)
        val annsByOffset = mutableMapOf<Int, List<PageAnnotation>>()
        val bgsByOffset = mutableMapOf<Int, PageBackgroundSpec>()
        clean.forEachIndexed { offset, pIdx ->
            annsByOffset[offset] = _annotations.value.filter { it.pageIndex == pIdx }
            _pageBackgrounds.value[pIdx]?.let { bgsByOffset[offset] = it }
        }
        pageClipboard = PageClipboardItem(file, clean, annsByOffset, bgsByOffset, isCut)
        _hasPageClipboard.value = true
        _editorMessage.value = if (isCut) "Cut ${clean.size} page(s)" else "Copied ${clean.size} page(s)"
    }

    fun pasteCopiedPageAfter(targetIndex: Int) {
        val clip = pageClipboard ?: run {
            _editorMessage.value = "Clipboard empty — copy page(s) first"
            return
        }
        val doc = _document.value ?: return
        launchPageOp {
            val snap = createPageOpSnapshot(_currentPageIndex.value)
            val file = workingPdfFileFor(doc)
            val tempExtract = File.createTempFile("clip_pages_", ".pdf", app.cacheDir)
            if (PdfDocumentEngine.extractPagesToNewPdf(clip.sourceFile, clip.sourcePageIndices, tempExtract)) {
                val insertPos = (targetIndex + 1).coerceIn(0, _pageCount.value)
                val insertedCount = clip.sourcePageIndices.size
                val res = PdfDocumentEngine.insertPdfPagesAt(
                    app, file, listOf(MergeInputSource("Clip", file = tempExtract)), insertPos, false
                )
                tempExtract.delete()
                if (res is MergeOutcome.Success) {
                    val pastedAnns = buildList {
                        clip.annotationsByOffset.forEach { (offset, list) ->
                            val targetP = insertPos + offset
                            addAll(list.map { it.copy(id = UUID.randomUUID().toString(), pageIndex = targetP) })
                        }
                    }
                    var nextAnns = _annotations.value.map { ann ->
                        if (ann.pageIndex >= insertPos) ann.copy(pageIndex = ann.pageIndex + insertedCount) else ann
                    } + pastedAnns

                    val nextBgMap = _pageBackgrounds.value.mapKeys { (p, _) ->
                        if (p >= insertPos) p + insertedCount else p
                    }.toMutableMap()
                    clip.backgroundsByOffset.forEach { (offset, spec) ->
                        nextBgMap[insertPos + offset] = spec
                    }
                    var nextBgs: Map<Int, PageBackgroundSpec> = nextBgMap
                    var nextTotal = res.totalPages
                    var finalFocusPage = insertPos

                    if (clip.isCut && clip.sourceFile == file && res.totalPages > insertedCount) {
                        var cutRemoved = false
                        val cutSet = clip.sourcePageIndices.map { orig ->
                            if (orig >= insertPos) orig + insertedCount else orig
                        }.toSet()
                        val remaining = (0 until res.totalPages).filterNot { it in cutSet }
                        if (remaining.isNotEmpty() && PdfDocumentEngine.applyPageOrderAndEdits(file, remaining)) {
                            val indexMap = remaining.withIndex().associate { (newIdx, oldIdx) -> oldIdx to newIdx }
                            nextAnns = nextAnns.mapNotNull { ann ->
                                indexMap[ann.pageIndex]?.let { newP -> ann.copy(pageIndex = newP) }
                            }
                            nextBgs = nextBgs.mapNotNull { (oldP, spec) ->
                                indexMap[oldP]?.let { newP -> newP to spec }
                            }.toMap()
                            nextTotal = remaining.size
                            finalFocusPage = indexMap[insertPos] ?: (insertPos - 1).coerceAtLeast(0)
                            cutRemoved = true
                        }
                        // Only clear the clipboard when the cut actually
                        // removed the originals; on failure it silently
                        // became a copy and the clipboard was lost.
                        if (cutRemoved) {
                            pageClipboard = null
                            _hasPageClipboard.value = false
                        }
                    } else if (clip.isCut && clip.sourceFile == file) {
                        // Cut every page and pasted them back: nothing to
                        // remove, clipboard is spent.
                        pageClipboard = null
                        _hasPageClipboard.value = false
                    }

                    syncCleanRenderBeforeRevision(doc.id, file)
                    _pageBackgrounds.value = nextBgs
                    _pageCount.value = nextTotal
                    _currentPageIndex.value = finalFocusPage.coerceIn(0, (nextTotal - 1).coerceAtLeast(0))
                    _explicitJumpTick.value++
                    _pdfPageRevision.value++
                    updateAnnotationsState(nextAnns)
                    commitPageOpSnapshot(snap)
                    refreshPageMetadataAsync(file)
                    _editorMessage.value = "Pasted $insertedCount page(s)"
                } else {
                    snap?.backupPdfFile?.delete()
                }
            } else {
                tempExtract.delete()
                snap?.backupPdfFile?.delete()
            }
        }
    }

    fun insertExternalPdfsIntoCurrent(
        sources: List<MergeInputSource>,
        insertPosition: Int,
        fitSameSize: Boolean,
        onPasswordNeeded: (Int, String) -> Unit
    ) {
        val doc = _document.value ?: return
        launchPageOp {
            _importProgressMessage.value = "Importing pages..."
            _importProgressPercent.value = 5
            var snap: GlobalUndoEntry.PageOpChange? = null
            try {
                snap = createPageOpSnapshot(_currentPageIndex.value)
                val file = workingPdfFileFor(doc)
                val prevCount = _pageCount.value
                val clampedPos = insertPosition.coerceIn(0, prevCount)
                val res = PdfDocumentEngine.insertPdfPagesAt(
                    app, file, sources, clampedPos, fitSameSize,
                    onProgress = { pct -> _importProgressPercent.value = pct }
                )
                when (res) {
                    is MergeOutcome.Success -> {
                        val addedCount = (res.totalPages - prevCount).coerceAtLeast(0)
                        val shifted = _annotations.value.map { ann ->
                            if (ann.pageIndex >= clampedPos) ann.copy(pageIndex = ann.pageIndex + addedCount) else ann
                        }
                        _pageBackgrounds.value = _pageBackgrounds.value.mapKeys { (p, _) ->
                            if (p >= clampedPos) p + addedCount else p
                        }
                        syncCleanRenderBeforeRevision(doc.id, file)
                        _pageCount.value = res.totalPages
                        _currentPageIndex.value = clampedPos.coerceIn(0, (res.totalPages - 1).coerceAtLeast(0))
                        _explicitJumpTick.value++
                        _pdfPageRevision.value++
                        updateAnnotationsState(shifted)
                        commitPageOpSnapshot(snap)
                        snap = null
                        refreshPageMetadataAsync(file)
                        _importProgressPercent.value = 100
                        _editorMessage.value = "Imported $addedCount page(s)"
                    }
                    is MergeOutcome.PasswordRequired -> onPasswordNeeded(res.sourceIndex, res.label)
                    is MergeOutcome.Error -> _editorMessage.value = res.message
                }
            } finally {
                snap?.backupPdfFile?.delete()
                _importProgressMessage.value = null
                _importProgressPercent.value = null
            }
        }
    }

    fun importDocumentsOrImagesIntoCurrent(
        externalUris: List<Uri>,
        libraryDoc: DocumentEntity?,
        insertPosition: Int,
        pageRangeText: String = "",
        fitSameSize: Boolean = false,
        onPasswordNeeded: (Int, String) -> Unit = { _, _ -> }
    ) {
        val doc = _document.value ?: return
        // A secure library doc must never be merged into another document.
        if (libraryDoc?.isSecureLocked == true) {
            _editorMessage.value = "Secure-folder files cannot be imported into another document"
            return
        }
        launchPageOp {
            _importProgressMessage.value = "Converting & importing..."
            _importProgressPercent.value = 5
            val tempPdfs = mutableListOf<File>()
            var snap: GlobalUndoEntry.PageOpChange? = null
            try {
                val sources = mutableListOf<MergeInputSource>()
                if (libraryDoc != null) {
                    sources += MergeInputSource(libraryDoc.name, file = File(libraryDoc.filePath), pageRangeText = pageRangeText)
                }
                val uriTotal = externalUris.size.coerceAtLeast(1)
                for ((idx, uri) in externalUris.withIndex()) {
                    _importProgressPercent.value = (5 + ((idx + 1) * 45) / uriTotal).coerceIn(5, 50)
                    val mime = app.contentResolver.getType(uri)?.lowercase(Locale.US).orEmpty()
                    val disp = resolveUriDisplayName(uri) ?: ""
                    val fmt = PdfDocumentEngine.detectImportFormat(app, uri, disp, mime)
                    val tempPdf = File.createTempFile("imp_src_", ".pdf", app.cacheDir)
                    tempPdfs += tempPdf

                    val prepared = when (fmt) {
                        DetectedImportFormat.IMAGE -> {
                            PdfDocumentEngine.createPdfFromSingleImageUri(app, uri, tempPdf)
                        }
                        DetectedImportFormat.DOCX, DetectedImportFormat.DOC -> {
                            PdfDocumentEngine.convertWordToPdf(app, uri, tempPdf)
                        }
                        DetectedImportFormat.PPTX, DetectedImportFormat.PPT -> {
                            PdfDocumentEngine.convertPptToPdf(app, uri, tempPdf)
                        }
                        DetectedImportFormat.SLATE -> {
                            SlatePackageManager.importSlatePackageFromUri(
                                context = app,
                                slateUri = uri,
                                destPdfFile = tempPdf,
                                mediaDir = repository.mediaDir,
                                audioDir = repository.audioDir,
                                displayNameFallback = disp
                            ) != null
                        }
                        DetectedImportFormat.PDF, DetectedImportFormat.UNKNOWN -> {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    app.contentResolver.openInputStream(uri)?.use { inp ->
                                        FileOutputStream(tempPdf).use { out -> inp.copyTo(out) }
                                    } != null
                                }.getOrDefault(false)
                            }
                        }
                    }

                    if (prepared && tempPdf.exists() && tempPdf.length() > 0L) {
                        val range = if (fmt == DetectedImportFormat.PDF) pageRangeText else ""
                        sources += MergeInputSource(disp.ifBlank { "Imported File" }, file = tempPdf, pageRangeText = range)
                    }
                }

                if (sources.isEmpty()) {
                    _editorMessage.value = "Unsupported or unreadable file"
                    return@launchPageOp
                }

                snap = createPageOpSnapshot(_currentPageIndex.value)
                val file = workingPdfFileFor(doc)
                val prevCount = _pageCount.value
                val clampedPos = insertPosition.coerceIn(0, prevCount)
                val res = PdfDocumentEngine.insertPdfPagesAt(
                    app, file, sources, clampedPos, fitSameSize,
                    onProgress = { pct -> _importProgressPercent.value = (50 + pct / 2).coerceIn(50, 99) }
                )
                when (res) {
                    is MergeOutcome.Success -> {
                        val addedCount = (res.totalPages - prevCount).coerceAtLeast(0)
                        val shifted = _annotations.value.map { ann ->
                            if (ann.pageIndex >= clampedPos) ann.copy(pageIndex = ann.pageIndex + addedCount) else ann
                        }
                        _pageBackgrounds.value = _pageBackgrounds.value.mapKeys { (p, _) ->
                            if (p >= clampedPos) p + addedCount else p
                        }
                        syncCleanRenderBeforeRevision(doc.id, file)
                        _pageCount.value = res.totalPages
                        _currentPageIndex.value = clampedPos.coerceIn(0, (res.totalPages - 1).coerceAtLeast(0))
                        _explicitJumpTick.value++
                        _pdfPageRevision.value++
                        updateAnnotationsState(shifted)
                        commitPageOpSnapshot(snap)
                        snap = null
                        refreshPageMetadataAsync(file)
                        _importProgressPercent.value = 100
                        _editorMessage.value = "Imported $addedCount page(s)"
                    }
                    is MergeOutcome.PasswordRequired -> onPasswordNeeded(res.sourceIndex, res.label)
                    is MergeOutcome.Error -> _editorMessage.value = res.message
                }
            } finally {
                snap?.backupPdfFile?.delete()
                tempPdfs.forEach { runCatching { it.delete() } }
                _importProgressMessage.value = null
                _importProgressPercent.value = null
            }
        }
    }

    fun extractPagesAsNewDocument(pageIndices: List<Int>, title: String) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        val sorted = pageIndices.filter { it in 0 until _pageCount.value }.distinct().sorted()
        if (sorted.isEmpty()) return
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            val desired = title.ifBlank { "Extracted_${doc.name}" }.let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
            val existingNames = repository.getActiveDocsInFolderSnapshot(doc.folderId).map { it.name }.toSet()
            val name = PdfDocumentEngine.resolveNonCollidingName(desired, existingNames)
            val outFile = File(repository.documentsDir, "$id.pdf")
            if (PdfDocumentEngine.extractPagesToNewPdf(workingPdfFileFor(doc), sorted, outFile)) {
                val indexMap = sorted.withIndex().associate { (newIdx, oldIdx) -> oldIdx to newIdx }
                val remappedAnns = _annotations.value.mapNotNull { ann ->
                    indexMap[ann.pageIndex]?.let { np -> ann.copy(id = UUID.randomUUID().toString(), pageIndex = np) }
                }
                val remappedBgs = _pageBackgrounds.value.mapNotNull { (oldP, spec) ->
                    indexMap[oldP]?.let { np -> np to spec }
                }.toMap()
                if (remappedAnns.isNotEmpty() || remappedBgs.isNotEmpty()) {
                    PdfDocumentEngine.saveAnnotatedPdfSafely(
                        context = app,
                        sourceFile = outFile,
                        annotations = remappedAnns,
                        saveMode = SaveMode.EDITABLE,
                        originUriString = null,
                        keepBackup = false,
                        backupsDir = repository.backupsDir,
                        docName = name,
                        pageBackgrounds = remappedBgs,
                        pageLayout = _docPageLayout.value
                    )
                }
                val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                    app, outFile, renderCache, remappedAnns, File(repository.thumbsDir, "$id.png"),
                    nightMode = false, page0Background = remappedBgs[0]
                )
                repository.insertDocument(
                    DocumentEntity(
                        id = id,
                        name = name,
                        folderId = doc.folderId,
                        filePath = outFile.absolutePath,
                        thumbPath = thumbPath,
                        pageCount = sorted.size,
                        sizeBytes = outFile.length(),
                        originType = DocumentOrigin.WORKSPACE.name,
                        canWriteBack = true
                    )
                )
                if (remappedAnns.isNotEmpty()) {
                    repository.savePageAnnotations(id, remappedAnns)
                }
                _editorMessage.value = "Saved ${sorted.size} page(s) to \"$name\""
            } else {
                _editorMessage.value = "Failed to extract selected pages"
            }
        }
    }

    fun sharePages(pageIndices: List<Int>) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        val sorted = pageIndices.filter { it in 0 until _pageCount.value }.distinct().sorted()
        if (sorted.isEmpty()) return
        if (sorted.size == 1) {
            exportAsImages(includeAnnotations = true, asPng = false, singlePageOnly = sorted.first())
            return
        }
        viewModelScope.launch {
            val outFile = File(app.cacheDir, "Share_${doc.name.removeSuffix(".pdf")}_${sorted.size}p.pdf")
            if (PdfDocumentEngine.extractPagesToNewPdf(workingPdfFileFor(doc), sorted, outFile)) {
                val indexMap = sorted.withIndex().associate { (newIdx, oldIdx) -> oldIdx to newIdx }
                val remappedAnns = _annotations.value.mapNotNull { ann ->
                    indexMap[ann.pageIndex]?.let { np -> ann.copy(pageIndex = np) }
                }
                val remappedBgs = _pageBackgrounds.value.mapNotNull { (oldP, spec) ->
                    indexMap[oldP]?.let { np -> np to spec }
                }.toMap()
                if (remappedAnns.isNotEmpty() || remappedBgs.isNotEmpty()) {
                    PdfDocumentEngine.saveAnnotatedPdfSafely(
                        context = app,
                        sourceFile = outFile,
                        annotations = remappedAnns,
                        saveMode = SaveMode.FLATTEN,
                        originUriString = null,
                        keepBackup = false,
                        backupsDir = repository.backupsDir,
                        docName = outFile.name,
                        pageBackgrounds = remappedBgs
                    )
                }
                PdfDocumentEngine.shareFile(app, outFile, "application/pdf")
            } else {
                _editorMessage.value = "Failed to prepare selected pages for sharing"
            }
        }
    }

    fun cropCurrentPage(marginPercent: Float) {
        val doc = _document.value ?: return
        launchPageOp {
            val p = _currentPageIndex.value
            val snap = createPageOpSnapshot(p)
            val file = workingPdfFileFor(doc)
            if (PdfDocumentEngine.cropPage(file, p, marginPercent)) {
                renderCache.invalidateFile(file.absolutePath)
                _pdfPageRevision.value++
                markDirtyAndScheduleAutoSave()
                commitPageOpSnapshot(snap)
                refreshPageMetadataAsync(file)
            } else {
                snap?.backupPdfFile?.delete()
            }
        }
    }

    fun applyPageDecorations(
        addPageNumbers: Boolean,
        header: String,
        footer: String,
        watermark: String,
        bgColorArgb: Int?
    ) {
        val doc = _document.value ?: return
        launchPageOp {
            val snap = createPageOpSnapshot(_currentPageIndex.value)
            val file = workingPdfFileFor(doc)
            if (PdfDocumentEngine.applyPageDecoration(app, file, addPageNumbers, header, footer, watermark, bgColorArgb)) {
                renderCache.invalidateFile(file.absolutePath)
                _pdfPageRevision.value++
                markDirtyAndScheduleAutoSave()
                commitPageOpSnapshot(snap)
                refreshPageMetadataAsync(file)
            } else {
                snap?.backupPdfFile?.delete()
            }
        }
    }

    // --- Bookmarks, OCR, Audio, Flashcards, Forms, Offline Study Helper (not AI) ---
    fun addBookmarkOnCurrentPage(title: String) {
        val doc = _document.value ?: return
        viewModelScope.launch {
            repository.addBookmark(doc.id, _currentPageIndex.value, title.ifBlank { "Page ${_currentPageIndex.value + 1}" })
        }
    }

    fun deleteBookmark(id: String) = viewModelScope.launch { repository.deleteBookmark(id) }

    fun searchInPdf(query: String) {
        lastSearchQuery = query
        searchJob?.cancel()
        val q = query.trim()
        if (q.isEmpty()) {
            _inPdfSearchMatches.value = emptyList()
            _searchHits.value = emptyList()
            _activeSearchHitIndex.value = -1
            return
        }
        val spansSnapshot = _pageTextSpans.value
        val textMapSnapshot = _pageTextMap.value
        val annsSnapshot = _annotations.value
        val total = _pageCount.value
        searchJob = viewModelScope.launch(Dispatchers.Default) {
            delay(80L)
            val hits = mutableListOf<PdfSearchHit>()
            var hitCounter = 0

            fun buildJoinedText(
                pageSpans: List<PdfTextSpan>,
                smartJoin: Boolean
            ): Pair<String, List<Pair<IntRange, PdfTextSpan>>> {
                val joined = StringBuilder()
                val spanRanges = mutableListOf<Pair<IntRange, PdfTextSpan>>()
                var prevSpan: PdfTextSpan? = null
                pageSpans.forEach { sp ->
                    val cleaned = sp.text.filter { !it.isISOControl() && it != '\uFFFD' }
                    if (cleaned.isNotBlank()) {
                        if (joined.isNotEmpty()) {
                            val needsSpace = if (!smartJoin) {
                                true
                            } else {
                                val p = prevSpan
                                if (p == null) false
                                else {
                                    val sameLine = kotlin.math.abs((p.top + p.bottom) * 0.5f - (sp.top + sp.bottom) * 0.5f) <
                                        maxOf(p.bottom - p.top, sp.bottom - sp.top) * 0.65f
                                    val gap = sp.left - p.right
                                    !sameLine || gap > 0.0025f
                                }
                            }
                            if (needsSpace) joined.append(' ')
                        }
                        val start = joined.length
                        joined.append(cleaned)
                        val end = joined.length - 1
                        val copy = sp.copy(text = cleaned)
                        spanRanges.add((start..end) to copy)
                        prevSpan = copy
                    }
                }
                return joined.toString() to spanRanges
            }

            fun extractRectsForMatch(
                foundIdx: Int,
                matchEnd: Int,
                spanRanges: List<Pair<IntRange, PdfTextSpan>>
            ): List<NormalizedSearchRect> {
                return spanRanges.mapNotNull { (range, sp) ->
                    if (range.last >= foundIdx && range.first <= matchEnd) {
                        val spanLen = (range.last - range.first + 1).coerceAtLeast(1)
                        val localStart = (foundIdx - range.first).coerceIn(0, spanLen)
                        val localEnd = (matchEnd - range.first + 1).coerceIn(0, spanLen)
                        val w = (sp.right - sp.left).coerceAtLeast(0.005f)
                        val subLeft = sp.left + w * (localStart.toFloat() / spanLen)
                        val subRight = sp.left + w * (localEnd.toFloat() / spanLen)
                        NormalizedSearchRect(
                            left = subLeft.coerceIn(0f, 1f),
                            top = sp.top.coerceIn(0f, 1f),
                            right = subRight.coerceIn(subLeft + 0.004f, 1f),
                            bottom = sp.bottom.coerceIn(sp.top + 0.004f, 1f)
                        )
                    } else null
                }
            }

            for (p in 0 until total) {
                if (!isActive) return@launch
                val pageSpans = spansSnapshot[p].orEmpty()
                var pageSpanHits = 0
                val seenRectKeys = HashSet<String>()
                if (pageSpans.isNotEmpty()) {
                    // Pass 1: Kerning-aware smart join (catches split characters/syllables like "Hel" + "lo")
                    val (smartText, smartRanges) = buildJoinedText(pageSpans, smartJoin = true)
                    var fromIdx = 0
                    while (fromIdx < smartText.length) {
                        val foundIdx = smartText.indexOf(q, startIndex = fromIdx, ignoreCase = true)
                        if (foundIdx < 0) break
                        val matchEnd = foundIdx + q.length - 1
                        val rects = extractRectsForMatch(foundIdx, matchEnd, smartRanges)
                        val key = rects.joinToString("|") {
                            "${(it.left * 1000).toInt()},${(it.top * 1000).toInt()}"
                        }
                        if (seenRectKeys.add(key)) {
                            hits.add(PdfSearchHit(pageIndex = p, occurrenceInDoc = hitCounter++, rects = rects))
                            pageSpanHits++
                        }
                        fromIdx = foundIdx + q.length.coerceAtLeast(1)
                    }

                    // Pass 2: Space-joined fallback for multi-word queries across line breaks
                    if (q.contains(' ')) {
                        val (spacedText, spacedRanges) = buildJoinedText(pageSpans, smartJoin = false)
                        fromIdx = 0
                        while (fromIdx < spacedText.length) {
                            val foundIdx = spacedText.indexOf(q, startIndex = fromIdx, ignoreCase = true)
                            if (foundIdx < 0) break
                            val matchEnd = foundIdx + q.length - 1
                            val rects = extractRectsForMatch(foundIdx, matchEnd, spacedRanges)
                            val key = rects.joinToString("|") {
                                "${(it.left * 1000).toInt()},${(it.top * 1000).toInt()}"
                            }
                            if (seenRectKeys.add(key)) {
                                hits.add(PdfSearchHit(pageIndex = p, occurrenceInDoc = hitCounter++, rects = rects))
                                pageSpanHits++
                            }
                            fromIdx = foundIdx + q.length.coerceAtLeast(1)
                        }
                    }
                }

                if (pageSpanHits == 0) {
                    val txt = textMapSnapshot[p].orEmpty()
                    if (txt.isNotEmpty()) {
                        var fromIdx = 0
                        while (fromIdx < txt.length) {
                            val foundIdx = txt.indexOf(q, startIndex = fromIdx, ignoreCase = true)
                            if (foundIdx < 0) break
                            hits.add(PdfSearchHit(pageIndex = p, occurrenceInDoc = hitCounter++, rects = emptyList()))
                            fromIdx = foundIdx + q.length.coerceAtLeast(1)
                        }
                    }
                }

                annsSnapshot
                    .filter { it.pageIndex == p && (it.type == AnnotationType.TEXT_BOX || it.type == AnnotationType.STICKY_NOTE) && it.text.isNotBlank() }
                    .forEach { ann ->
                        var fromIdx = 0
                        while (fromIdx < ann.text.length) {
                            val foundIdx = ann.text.indexOf(q, startIndex = fromIdx, ignoreCase = true)
                            if (foundIdx < 0) break
                            val rect = NormalizedSearchRect(
                                left = minOf(ann.left, ann.right).coerceIn(0f, 1f),
                                top = minOf(ann.top, ann.bottom).coerceIn(0f, 1f),
                                right = maxOf(ann.left, ann.right).coerceIn(0.05f, 1f),
                                bottom = maxOf(ann.top, ann.bottom).coerceIn(0.05f, 1f)
                            )
                            hits.add(PdfSearchHit(pageIndex = p, occurrenceInDoc = hitCounter++, rects = listOf(rect)))
                            fromIdx = foundIdx + q.length.coerceAtLeast(1)
                        }
                    }
            }

            if (!isActive) return@launch
            withContext(Dispatchers.Main) {
                _searchHits.value = hits
                _inPdfSearchMatches.value = hits.map { it.pageIndex }.distinct()
                if (hits.isNotEmpty()) {
                    _activeSearchHitIndex.value = 0
                    onPageSelected(hits.first().pageIndex)
                } else {
                    _activeSearchHitIndex.value = -1
                }
            }
        }
    }

    fun stepSearchMatch(delta: Int) {
        val hits = _searchHits.value
        if (hits.isEmpty()) return
        val current = _activeSearchHitIndex.value.coerceAtLeast(0)
        val next = ((current + delta) % hits.size + hits.size) % hits.size
        _activeSearchHitIndex.value = next
        onPageSelected(hits[next].pageIndex)
    }

    fun saveAudioNote(filePath: String, title: String, durationMs: Long) {
        val doc = _document.value ?: return
        viewModelScope.launch {
            repository.saveAudioNote(doc.id, _currentPageIndex.value, filePath, title, durationMs)
        }
    }

    fun deleteAudioNote(note: AudioNoteEntity) {
        viewModelScope.launch { repository.deleteAudioNote(note) }
    }

    fun addFlashcardFromHighlight(question: String, answer: String) {
        val doc = _document.value ?: return
        viewModelScope.launch {
            repository.saveFlashcard(doc.id, _currentPageIndex.value, question, answer)
        }
    }

    fun updateFormFields(updates: List<PdfFormField>) {
        val doc = _document.value ?: return
        launchPageOp {
            val file = workingPdfFileFor(doc)
            if (PdfDocumentEngine.saveFormFields(file, updates)) {
                _formFields.value = updates
                renderCache.invalidateFile(file.absolutePath)
                _pdfPageRevision.value++
                markDirtyAndScheduleAutoSave()
            }
        }
    }

    fun runAiStudyTask(task: AiStudyTask) {
        val doc = _document.value ?: return
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            val pageText = _pageTextMap.value[_currentPageIndex.value].orEmpty()
            val bmp = if (pageText.isBlank()) {
                renderCache.renderPage(workingPdfFileFor(doc), _currentPageIndex.value, 1024, false)
            } else null
            OcrAndAiService.runAiStudyTaskStream(
                task = task,
                pageText = pageText,
                pageBitmap = bmp,
                isBanglaUi = false
            ) { state ->
                _aiState.value = state
            }
        }
    }

    fun resetAiState() { _aiState.value = AiUiState.Idle }

    // --- F13/F27 Background, F24/F25 Resources, F28/F29 Capture, F20/F21 Export, F25 TTS ---
    fun setPageBackground(spec: PageBackgroundSpec, applyToAll: Boolean) {
        if (_readOnlyMode.value) {
            _editorMessage.value = "Read-only mode — background unchanged"
            return
        }
        pushGlobalAnnotationUndo(_currentPageIndex.value)
        val updated = _pageBackgrounds.value.toMutableMap()
        if (applyToAll) {
            if (spec.kind == PageBackgroundKind.NONE) {
                updated.clear()
            } else {
                for (i in 0 until _pageCount.value) {
                    updated[i] = spec
                }
            }
        } else {
            val p = _currentPageIndex.value
            if (spec.kind == PageBackgroundKind.NONE) updated.remove(p) else updated[p] = spec
        }
        _pageBackgrounds.value = updated
        markDirtyAndScheduleAutoSave()
    }

    fun insertResourceObject(resourceId: String, nx: Float = 0.5f, ny: Float = 0.5f, tintArgb: Int) {
        if (_readOnlyMode.value) return
        addAndSelectAnnotation(
            PageAnnotation(
                id = UUID.randomUUID().toString(),
                pageIndex = _currentPageIndex.value,
                type = AnnotationType.RESOURCE_OBJECT,
                colorArgb = tintArgb,
                left = (nx - 0.09f).coerceIn(0.05f, 0.78f),
                top = (ny - 0.11f).coerceIn(0.05f, 0.72f),
                right = (nx + 0.09f).coerceIn(0.22f, 0.95f),
                bottom = (ny + 0.11f).coerceIn(0.22f, 0.95f),
                resourceId = resourceId
            )
        )
    }

    fun insertCapturedText(text: String) {
        if (_readOnlyMode.value || text.isBlank()) return
        addAndSelectAnnotation(
            PageAnnotation(
                id = UUID.randomUUID().toString(),
                pageIndex = _currentPageIndex.value,
                type = AnnotationType.TEXT_BOX,
                colorArgb = _textColorArgb.value,
                left = 0.10f,
                top = 0.14f,
                right = 0.80f,
                bottom = 0.36f,
                text = text,
                fontChoice = _textFontChoice.value,
                fontSizeSp = _textSizeSp.value,
                isBold = _textBold.value,
                isItalic = _textItalic.value,
                isUnderline = _textUnderline.value,
                textAlign = _textAlign.value,
                textHighlightColorArgb = _textHighlightColorArgb.value,
                boxBgColorArgb = _textBoxBgArgb.value,
                boxBgOpacity = _textBoxBgOpacity.value,
                boxBorderColorArgb = _textBoxBorderColorArgb.value,
                boxBorderWidth = _textBoxBorderWidth.value
            )
        )
    }

    fun insertCapturedBitmap(bmp: Bitmap) {
        if (_readOnlyMode.value) return
        viewModelScope.launch {
            val out = File(repository.mediaDir, "webcap_${UUID.randomUUID()}.png")
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                addAndSelectAnnotation(
                    PageAnnotation(
                        id = UUID.randomUUID().toString(),
                        pageIndex = _currentPageIndex.value,
                        type = AnnotationType.IMAGE,
                        colorArgb = _activeColor.value,
                        left = 0.16f,
                        top = 0.16f,
                        right = 0.82f,
                        bottom = 0.56f,
                        mediaPath = out.absolutePath
                    )
                )
            }
        }
    }

    fun insertDocumentIntoCurrent(sourceDoc: DocumentEntity) {
        insertExternalPdfsIntoCurrent(
            sources = listOf(MergeInputSource(sourceDoc.name, file = File(sourceDoc.filePath))),
            insertPosition = _pageCount.value,
            fitSameSize = false
        ) { _, _ ->
            _editorMessage.value = "Password-protected document cannot be merged directly."
        }
    }

    fun importUriPdfIntoCurrent(uri: Uri) {
        val doc = _document.value ?: return
        launchPageOp {
            _importProgressMessage.value = "Loading external PDF..."
            _importProgressPercent.value = 5
            val tempFile = File.createTempFile("ext_import_", ".pdf", app.cacheDir)
            try {
                val copied = withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openInputStream(uri)?.use { inp ->
                            FileOutputStream(tempFile).use { out -> inp.copyTo(out) }
                        } != null
                    }.getOrDefault(false)
                }
                _importProgressPercent.value = 25
                if (copied && tempFile.length() > 0L) {
                    val snap = createPageOpSnapshot(_currentPageIndex.value)
                    val file = workingPdfFileFor(doc)
                    val prevCount = _pageCount.value
                    val res = PdfDocumentEngine.insertPdfPagesAt(
                        app,
                        file,
                        listOf(MergeInputSource("Imported PDF", file = tempFile)),
                        _pageCount.value,
                        false,
                        onProgress = { pct -> _importProgressPercent.value = (25 + (pct * 75) / 100).coerceIn(25, 99) }
                    )
                    when (res) {
                        is MergeOutcome.Success -> {
                            renderCache.invalidateFile(file.absolutePath)
                            _pageCount.value = res.totalPages
                            _currentPageIndex.value = prevCount.coerceIn(0, (res.totalPages - 1).coerceAtLeast(0))
                            _explicitJumpTick.value++
                            _pdfPageRevision.value++
                            markDirtyAndScheduleAutoSave()
                            commitPageOpSnapshot(snap)
                            refreshPageMetadataAsync(file)
                            _importProgressPercent.value = 100
                        }
                        is MergeOutcome.PasswordRequired -> {
                            snap?.backupPdfFile?.delete()
                            _editorMessage.value = "PDF is password protected."
                        }
                        is MergeOutcome.Error -> {
                            snap?.backupPdfFile?.delete()
                            _editorMessage.value = res.message
                        }
                    }
                } else {
                    _editorMessage.value = "Could not read selected PDF."
                }
            } finally {
                tempFile.delete()
                _importProgressMessage.value = null
                _importProgressPercent.value = null
            }
        }
    }

    fun toggleReadAloudCurrentPage(speedPref: String, appLanguage: AppLanguage) {
        if (_isTtsSpeaking.value) {
            stopTts()
            return
        }
        val doc = _document.value ?: return
        viewModelScope.launch {
            val pageIdx = _currentPageIndex.value
            val cachedText = _pageTextMap.value[pageIdx].orEmpty().ifBlank {
                _annotations.value
                    .filter { it.pageIndex == pageIdx && !it.text.isNullOrBlank() }
                    .joinToString(". ") { it.text.orEmpty() }
            }
            val textToSpeak = cachedText.ifBlank {
                val bmp = renderCache.renderPage(workingPdfFileFor(doc), pageIdx, 1200, false)
                if (bmp != null) runCatching { OcrAndAiService.recognizeTextFromBitmap(bmp) }.getOrDefault("") else ""
            }
            if (textToSpeak.isBlank()) {
                _editorMessage.value = "No readable text found on current page."
                return@launch
            }

            val rate = when (speedPref.lowercase(Locale.US)) {
                "slow" -> 0.72f
                "fast" -> 1.45f
                else -> 1.0f
            }
            val locale = if (appLanguage == AppLanguage.BANGLA) Locale("bn", "BD") else Locale.getDefault()

            val speakNow: (TextToSpeech) -> Unit = { tts ->
                tts.language = locale
                tts.setSpeechRate(rate)
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { _isTtsSpeaking.value = true }
                    override fun onDone(utteranceId: String?) { _isTtsSpeaking.value = false }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { _isTtsSpeaking.value = false }
                })
                _isTtsSpeaking.value = true
                tts.speak(textToSpeak.take(3500), TextToSpeech.QUEUE_FLUSH, null, "notepdf_page_$pageIdx")
            }

            val existing = textToSpeech
            if (existing != null && ttsReady) {
                speakNow(existing)
            } else {
                textToSpeech = TextToSpeech(app) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        textToSpeech?.let(speakNow)
                    } else {
                        _isTtsSpeaking.value = false
                        _editorMessage.value = "Text-to-Speech engine unavailable."
                    }
                }
            }
        }
    }

    fun stopTts() {
        runCatching { textToSpeech?.stop() }
        _isTtsSpeaking.value = false
    }

    // --- Save, Direct Open With, Incremental Auto-Save, Format-Aware Save, Conflict Resolution, Export Flattened ---
    fun saveDocument(
        isAutoSave: Boolean = false,
        overrideSaveMode: SaveMode? = null,
        showProgressDialog: Boolean = false,
        preferIncremental: Boolean = false,
        forceOverwriteConflict: Boolean = false,
        onCompleted: ((SaveResult) -> Unit)? = null
    ) {
        if (_document.value == null) {
            onCompleted?.invoke(SaveResult.Error("No document open"))
            return
        }
        viewModelScope.launch {
            val res = saveDocumentInternal(
                isAutoSave = isAutoSave,
                overrideSaveMode = overrideSaveMode,
                showProgressDialog = showProgressDialog,
                preferIncremental = preferIncremental,
                forceOverwriteConflict = forceOverwriteConflict
            )
            onCompleted?.invoke(res)
        }
    }

    fun dismissConflictPrompt() {
        _pendingConflict.value = null
    }

    fun resolveConflictOverwrite(onCompleted: ((SaveResult) -> Unit)? = null) {
        _pendingConflict.value = null
        saveDocument(isAutoSave = false, forceOverwriteConflict = true, onCompleted = onCompleted)
    }

    fun reloadDocumentFromDisk() {
        val doc = _document.value ?: return
        _pendingConflict.value = null
        viewModelScope.launch {
            val file = workingPdfFileFor(doc)
            val copied = withContext(Dispatchers.IO) {
                val direct = doc.resolvedPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.canRead() }
                if (direct != null) {
                    PdfDocumentEngine.copyFileAtomically(direct, file)
                } else {
                    val uri = (doc.safDocumentUri ?: doc.originUri)?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                    if (uri != null) {
                        runCatching {
                            app.contentResolver.openInputStream(uri)?.use { inp ->
                                FileOutputStream(file).use { out -> inp.copyTo(out) }
                            } != null
                        }.getOrDefault(false)
                    } else false
                }
            }
            if (!copied) {
                _editorMessage.value = "Could not reload external file from disk"
                return@launch
            }
            val newLm = withContext(Dispatchers.IO) {
                PdfDocumentEngine.queryDiskLastModified(app, doc.resolvedPath, doc.originUri, doc.safDocumentUri)
            }
            val updated = doc.copy(
                openedDiskLastModified = newLm ?: System.currentTimeMillis(),
                sizeBytes = file.length(),
                updatedAt = System.currentTimeMillis()
            )
            repository.updateDocument(updated)
            repository.clearCrashDraft(doc.id)
            _document.value = updated
            renderCache.invalidateFile(file.absolutePath)
            loadDocument(doc.id, _currentPageIndex.value)
            _editorMessage.value = "Reloaded latest version from disk"
        }
    }

    fun dismissFormatSavePrompt() {
        _pendingFormatSave.value = null
    }

    fun confirmFormatAwareSave(choice: FormatSaveChoice, onChooseLocationRequested: () -> Unit) {
        val doc = _document.value ?: return
        _pendingFormatSave.value = null
        if (choice == FormatSaveChoice.CHOOSE_LOCATION) {
            onChooseLocationRequested()
            return
        }
        viewModelScope.launch {
            val res = saveDocumentInternal(
                isAutoSave = false,
                overrideSaveMode = SaveMode.EDITABLE,
                showProgressDialog = true,
                preferIncremental = false,
                forceOverwriteConflict = false,
                formatChoiceOverride = choice
            )
            if (res is SaveResult.Success && choice == FormatSaveChoice.SAME_FOLDER_PDF) {
                val stem = doc.name.substringBeforeLast('.').ifBlank { doc.name }
                val targetPdfName = "$stem.pdf"
                val file = workingPdfFileFor(doc)
                val sibling = PdfDocumentEngine.writeSiblingPdfToSameFolder(
                    context = app,
                    resolvedPathHint = doc.resolvedPath,
                    originUriString = doc.originUri,
                    targetPdfName = targetPdfName,
                    pdfSourceFile = file
                )
                if (sibling != null) {
                    val (sibPath, sibUri) = sibling
                    val newLm = withContext(Dispatchers.IO) {
                        PdfDocumentEngine.queryDiskLastModified(app, sibPath, sibUri, sibUri)
                    }
                    val updated = _document.value?.let { cur ->
                        cur.copy(
                            name = targetPdfName,
                            mimeType = "application/pdf",
                            sourceFormat = "PDF",
                            resolvedPath = sibPath ?: cur.resolvedPath,
                            originUri = sibUri ?: cur.originUri,
                            safDocumentUri = sibUri ?: cur.safDocumentUri,
                            openedDiskLastModified = newLm,
                            canWriteBack = true,
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                    if (updated != null) {
                        repository.updateDocument(updated)
                        _document.value = updated
                    }
                    _limitedModeReason.value = null
                    _editorMessage.value = "Saved $targetPdfName alongside original ${doc.sourceFormat}"
                } else {
                    _saveEvent.value = SaveResult.NeedsSaveAsFallback(
                        originUri = doc.originUri,
                        reason = "Folder write access unavailable — use Choose Location",
                        isExternalOpenWith = doc.originType == DocumentOrigin.OPEN_WITH.name
                    )
                }
            }
        }
    }

    private suspend fun saveDocumentInternal(
        isAutoSave: Boolean,
        overrideSaveMode: SaveMode?,
        showProgressDialog: Boolean,
        preferIncremental: Boolean = false,
        forceOverwriteConflict: Boolean = false,
        formatChoiceOverride: FormatSaveChoice? = null
    ): SaveResult = saveMutex.withLock {
        val doc = _document.value ?: return@withLock SaveResult.Error("No document open")
        val file = workingPdfFileFor(doc)
        if (isAutoSave && !_hasUnsavedChanges.value) {
            return@withLock SaveResult.Success(
                replacedOriginalUri = false,
                fileSize = if (file.exists()) file.length() else doc.sizeBytes,
                savedPath = file.absolutePath,
                savedHash = doc.lastSavedHash.orEmpty(),
                savedAt = doc.lastSavedAt ?: System.currentTimeMillis()
            )
        }

        val isFormatAwareSource = !doc.isSecureLocked && doc.sourceFormat in setOf("DOCX", "PPTX", "IMAGE")
        if (!isAutoSave && isFormatAwareSource && formatChoiceOverride == null) {
            val stem = doc.name.substringBeforeLast('.').ifBlank { doc.name }
            val targetPdfName = "$stem.pdf"
            val canSame = !doc.resolvedPath.isNullOrBlank() || !doc.originUri.isNullOrBlank()
            _pendingFormatSave.value = FormatSavePrompt(
                docName = doc.name,
                sourceFormat = doc.sourceFormat,
                targetPdfName = targetPdfName,
                canSaveSameFolder = canSame
            )
            return@withLock SaveResult.NeedsFormatAwareChoice(doc.name, doc.sourceFormat, targetPdfName, canSame)
        }

        // Snapshot everything this save will write. Edits made while the save
        // runs bump editGeneration and must survive (see clearUnsavedIfUnchanged).
        val generationAtSaveStart = editGeneration.get()
        val annotationsSnapshot = _annotations.value
        val pageBackgroundsSnapshot = _pageBackgrounds.value
        val pageLayoutSnapshot = _docPageLayout.value
        _saveState.value = EditorSaveState.SAVING
        if (showProgressDialog && !isAutoSave) {
            _saveProgressPercent.value = 5
        }
        val s = settingsRepository.settingsFlow.first()
        val mode = overrideSaveMode ?: s.saveMode
        val isExternalOpenWith = doc.originType == DocumentOrigin.OPEN_WITH.name

        val hasDirectOpenWithPath = PdfDocumentEngine.hasManageAllFilesPermission() &&
            !doc.resolvedPath.isNullOrBlank() &&
            File(doc.resolvedPath).exists()
        val hasDirectOpenWithSaf = !doc.safDocumentUri.isNullOrBlank() ||
            (!doc.originUri.isNullOrBlank() && PdfDocumentEngine.canWriteToUri(app, Uri.parse(doc.originUri)))

        val skipWriteBack = when {
            doc.isSecureLocked -> true
            isFormatAwareSource -> true
            isExternalOpenWith -> {
                if (isAutoSave) {
                    !(s.alwaysReplaceOriginalOnOpenWith && (hasDirectOpenWithPath || hasDirectOpenWithSaf))
                } else {
                    false
                }
            }
            else -> isAutoSave && s.workspaceTreeUri.isNullOrBlank()
        }

        val res: SaveResult = PdfDocumentEngine.saveAnnotatedPdfSafely(
            context = app,
            sourceFile = file,
            annotations = annotationsSnapshot,
            saveMode = mode,
            originUriString = if (skipWriteBack) null else doc.originUri,
            resolvedPathHint = if (skipWriteBack) null else doc.resolvedPath,
            keepBackup = s.keepBackupBeforeReplace && !doc.isSecureLocked,
            backupsDir = repository.backupsDir,
            docName = doc.name,
            isExternalOpenWith = isExternalOpenWith,
            skipUriWriteBack = skipWriteBack,
            pageBackgrounds = pageBackgroundsSnapshot,
            safDocumentUriString = if (skipWriteBack) null else doc.safDocumentUri,
            pageLayout = pageLayoutSnapshot,
            preferIncremental = preferIncremental && mode == SaveMode.EDITABLE,
            expectedDiskLastModified = if (skipWriteBack) null else doc.openedDiskLastModified,
            forceOverwriteOnConflict = forceOverwriteConflict,
            onProgress = if (showProgressDialog && !isAutoSave) { pct -> _saveProgressPercent.value = pct } else null
        )

        when (res) {
            is SaveResult.Success -> {
                if (showProgressDialog && !isAutoSave) _saveProgressPercent.value = 97
                val editedDuringSave = editGeneration.get() != generationAtSaveStart
                // Only drop the crash draft if it cannot contain newer edits.
                if (!editedDuringSave) repository.clearCrashDraft(doc.id)
                if (!doc.isSecureLocked && mode == SaveMode.FLATTEN && !isAutoSave) {
                    // The snapshot is now baked into the PDF. Remove exactly those
                    // annotations; anything drawn/changed during the save stays.
                    val baked = annotationsSnapshot.toSet()
                    val remaining = _annotations.value.filterNot { it in baked }
                    _annotations.value = remaining
                    repository.savePageAnnotations(doc.id, remaining)
                    renderCache.invalidateFile(file.absolutePath)
                    val cleanDest = File(app.cacheDir, "clean_render_${doc.id}.pdf")
                    PdfDocumentEngine.createCleanRenderFile(file, cleanDest)
                    renderCache.invalidateFile(cleanDest.absolutePath)
                    _cleanRenderFile.value = cleanDest
                    _pdfPageRevision.value++
                } else {
                    // If the user kept writing during the save, persist the
                    // current annotations, not the stale snapshot, so the
                    // newer strokes are not overwritten in the DB.
                    repository.savePageAnnotations(
                        doc.id,
                        if (editedDuringSave) _annotations.value else annotationsSnapshot
                    )
                    // Invalidating the render cache mid-writing forces page
                    // re-renders under the pen; auto-save skips it (the
                    // editable annotations are drawn live anyway).
                    if (!isAutoSave) renderCache.invalidateFile(file.absolutePath)

                    // Root cause of "cannot erase after auto-save": an
                    // EDITABLE save also draws the ink into the working
                    // file's page content stream (inside /NotePDF marked
                    // content) so external viewers see it. On screen the
                    // page bitmap must therefore come from the stripped
                    // clean-render copy, never from the working file. For a
                    // document Slate had never saved before, loadDocument
                    // found no /NotePDF content and set _cleanRenderFile to
                    // the working file itself; after the first auto-save
                    // that file contained baked ink, and the render cache
                    // key (path + lastModified + length) changed, so the
                    // next page render showed the ink inside the bitmap.
                    // Erasing then removed the editable overlay but the
                    // baked copy stayed visible — writing could not be
                    // erased. Fix: once a save has written ink into the
                    // working file, switch rendering to a stripped clean
                    // copy (only needed when rendering still points at the
                    // working file; an existing separate clean copy stays
                    // valid because annotation saves never change the base
                    // page, so no re-render churn on later auto-saves).
                    val cleanNow = _cleanRenderFile.value
                    if (annotationsSnapshot.isNotEmpty() &&
                        (cleanNow == null || cleanNow.absolutePath == file.absolutePath)
                    ) {
                        val cleanDest = File(app.cacheDir, "clean_render_${doc.id}.pdf")
                        if (PdfDocumentEngine.createCleanRenderFile(file, cleanDest)) {
                            renderCache.invalidateFile(cleanDest.absolutePath)
                            renderCache.invalidateFile(file.absolutePath)
                            if (_document.value?.id == doc.id) {
                                _cleanRenderFile.value = cleanDest
                                _pdfPageRevision.value++
                            }
                        }
                    }
                }
                // A plaintext thumbnail would leak a secure doc's first page
                // outside the vault; secure docs keep no thumbnail at all.
                val newThumb = if (doc.isSecureLocked) {
                    runCatching { File(repository.thumbsDir, "${doc.id}.png").delete() }
                    null
                } else if (isAutoSave) {
                    // Thumbnail regeneration renders the first page and can
                    // jank writing; keep the existing thumbnail on auto-save
                    // (a manual save refreshes it).
                    doc.thumbPath
                } else {
                    val thumbSrcFile = _cleanRenderFile.value?.takeIf { it.exists() } ?: file
                    PdfDocumentEngine.generateAnnotatedThumbnail(
                        app, thumbSrcFile, renderCache, annotationsSnapshot,
                        File(repository.thumbsDir, "${doc.id}.png"), _nightMode.value,
                        pageBackgroundsSnapshot[0]
                    ) ?: doc.thumbPath
                }
                var updatedDoc = doc.copy(
                    pageCount = _pageCount.value,
                    sizeBytes = if (file.exists()) file.length() else res.fileSize,
                    lastOpenedPage = _currentPageIndex.value,
                    thumbPath = newThumb,
                    lastSavedAt = res.savedAt,
                    lastSavedHash = res.savedHash.ifBlank { doc.lastSavedHash },
                    openedDiskLastModified = res.newDiskLastModified ?: doc.openedDiskLastModified,
                    lastSaveMs = res.durationMs,
                    lastSaveWasIncremental = res.isIncremental,
                    draftPath = if (editedDuringSave) doc.draftPath else null,
                    updatedAt = res.savedAt
                )
                if (updatedDoc.isSecureLocked && !activeOwningSecureFolderId.isNullOrBlank()) {
                    val reencOk = repository.reencryptSecureDocFromCache(
                        doc = updatedDoc,
                        plainWorkingFile = file,
                        owningSecureFolderId = activeOwningSecureFolderId!!,
                        workspaceTreeUri = s.workspaceTreeUri
                    )
                    if (reencOk) {
                        updatedDoc = repository.getDocumentById(updatedDoc.id) ?: updatedDoc
                    }
                } else if (!s.workspaceTreeUri.isNullOrBlank() &&
                    updatedDoc.originType != DocumentOrigin.OPEN_WITH.name &&
                    (!isFormatAwareSource || formatChoiceOverride == FormatSaveChoice.SYNC_FOLDER)
                ) {
                    updatedDoc = com.example.sync.WorkspaceSyncManager.mirrorDocumentToWorkspaceTree(
                        app, s.workspaceTreeUri, updatedDoc, repository
                    )
                } else {
                    repository.updateDocument(updatedDoc)
                }
                if (res.replacedOriginalUri) {
                    _limitedModeReason.value = null
                }
                _document.value = updatedDoc
                clearUnsavedIfUnchanged(generationAtSaveStart)
                if (isAutoSave && res.isIncremental) {
                    autoSaveBannerJob?.cancel()
                    val label = if (s.language == AppLanguage.BANGLA) {
                        "✓ ইনক্রিমেন্টাল অটো-সেভড (${res.durationMs} ms)"
                    } else {
                        "✓ Incremental Auto-Saved (${res.durationMs} ms)"
                    }
                    _autoSaveBanner.value = label
                    autoSaveBannerJob = viewModelScope.launch {
                        delay(3500L)
                        _autoSaveBanner.value = null
                    }
                }
                if (!isAutoSave) {
                    repository.recordVersionSnapshot(updatedDoc, annotationsSnapshot, "Manual save", s.maxVersionHistory)
                    _saveEvent.value = res
                }
                if (showProgressDialog && !isAutoSave) {
                    _saveProgressPercent.value = 100
                    delay(350L)
                    _saveProgressPercent.value = null
                }
                res
            }
            is SaveResult.ConflictDetected -> {
                _saveProgressPercent.value = null
                _saveState.value = EditorSaveState.UNSAVED
                if (!isAutoSave) {
                    _pendingConflict.value = SaveConflictPrompt(res.originPathOrUri, res.diskModifiedAt)
                }
                res
            }
            is SaveResult.NeedsFormatAwareChoice -> {
                _saveProgressPercent.value = null
                _saveState.value = EditorSaveState.UNSAVED
                res
            }
            is SaveResult.NeedsSaveAsFallback -> {
                _saveProgressPercent.value = null
                if (isAutoSave) {
                    if (isExternalOpenWith) {
                        _limitedModeReason.value = res.reason
                    }
                    _saveState.value = EditorSaveState.UNSAVED
                } else {
                    val readOnlyUpdated = doc.copy(canWriteBack = false)
                    repository.updateDocument(readOnlyUpdated)
                    _document.value = readOnlyUpdated
                    _saveState.value = EditorSaveState.FAILED
                    _saveEvent.value = res
                }
                res
            }
            is SaveResult.Error -> {
                _saveProgressPercent.value = null
                if (isAutoSave) {
                    _saveState.value = EditorSaveState.UNSAVED
                } else {
                    _saveState.value = EditorSaveState.FAILED
                    _saveEvent.value = res
                }
                res
            }
        }
    }

    /**
     * Exports a standalone Flattened PDF copy to [targetUri] while keeping current document annotations editable.
     */
    fun exportFlattenedPdfCopy(targetUri: Uri) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            _importProgressMessage.value = "Exporting flattened PDF..."
            val sourceFile = workingPdfFileFor(doc)
            val tempOut = File(app.cacheDir, "flat_export_${UUID.randomUUID()}.pdf")
            try {
                val ok = PdfDocumentEngine.exportPdfCopy(
                    context = app,
                    sourceFile = sourceFile,
                    annotations = _annotations.value,
                    pageBackgrounds = _pageBackgrounds.value,
                    includeAnnotations = true,
                    outFile = tempOut,
                    uniformWidth = false
                )
                if (ok && PdfDocumentEngine.writeFileToUri(app, tempOut, targetUri)) {
                    _editorMessage.value = "Exported flattened PDF copy (open doc remains editable)"
                } else {
                    _editorMessage.value = "Failed to export flattened PDF"
                }
            } finally {
                runCatching { tempOut.delete() }
                _importProgressMessage.value = null
            }
        }
    }

    /**
     * Links a writable SAF document URI (picked via OpenDocument) to the open doc and immediately saves in place.
     */
    fun rebindOriginUriAndOverwrite(grantedUri: Uri) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { app.contentResolver.takePersistableUriPermission(grantedUri, rwFlags) }
            val resolvedName = resolveUriDisplayName(grantedUri) ?: doc.name
            val resolvedPath = PdfDocumentEngine.resolveRealPath(app, grantedUri) ?: doc.resolvedPath
            val file = workingPdfFileFor(doc)
            val diskLm = withContext(Dispatchers.IO) {
                PdfDocumentEngine.queryDiskLastModified(app, resolvedPath, grantedUri.toString(), grantedUri.toString())
            }
            val updated = doc.copy(
                name = resolvedName,
                originUri = grantedUri.toString(),
                safDocumentUri = grantedUri.toString(),
                resolvedPath = resolvedPath,
                sourceKey = PdfDocumentEngine.computeSourceKey(grantedUri, resolvedPath, resolvedName, file.length()),
                originType = DocumentOrigin.IMPORTED.name,
                sourceFormat = "PDF",
                openedDiskLastModified = diskLm,
                canWriteBack = true,
                updatedAt = System.currentTimeMillis()
            )
            repository.updateDocument(updated)
            _document.value = updated
            _limitedModeReason.value = null
            saveDocument(isAutoSave = false)
        }
    }

    /**
     * Grants persistent SAF folder tree access and overwrites the matching original file in place.
     */
    fun linkFolderTreeAndOverwrite(treeUri: Uri) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { app.contentResolver.takePersistableUriPermission(treeUri, rwFlags) }
            val matchUri = withContext(Dispatchers.IO) {
                PdfDocumentEngine.findWritableTreeDocumentUri(app, doc.name, doc.resolvedPath)
            }
            if (matchUri != null) {
                val diskLm = withContext(Dispatchers.IO) {
                    PdfDocumentEngine.queryDiskLastModified(app, doc.resolvedPath, matchUri.toString(), matchUri.toString())
                }
                val updated = doc.copy(
                    originUri = matchUri.toString(),
                    safDocumentUri = matchUri.toString(),
                    openedDiskLastModified = diskLm,
                    canWriteBack = true,
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateDocument(updated)
                _document.value = updated
                _limitedModeReason.value = null
                saveDocument(isAutoSave = false)
            } else {
                _editorMessage.value = "Could not find ${doc.name} inside the selected folder. Please select the file directly or use Save as copy."
            }
        }
    }

    /**
     * Save as copy (ACTION_CREATE_DOCUMENT): writes verified annotated file to newly created SAF URI and rebinds open record.
     */
    fun saveCopyToUri(targetUri: Uri, newDisplayName: String? = null) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            val generationAtSaveStart = editGeneration.get()
            val annotationsSnapshot = _annotations.value
            val pageBackgroundsSnapshot = _pageBackgrounds.value
            val pageLayoutSnapshot = _docPageLayout.value
            _saveState.value = EditorSaveState.SAVING
            val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { app.contentResolver.takePersistableUriPermission(targetUri, rwFlags) }

            val s = settingsRepository.settingsFlow.first()
            val file = workingPdfFileFor(doc)
            val resolvedName = resolveUriDisplayName(targetUri) ?: newDisplayName ?: doc.name
            val resolvedMime = app.contentResolver.getType(targetUri) ?: doc.mimeType
            val isImageTarget = resolvedMime.startsWith("image/", ignoreCase = true) ||
                resolvedName.lowercase(Locale.US).let { it.endsWith(".png") || it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".webp") }

            if (isImageTarget) {
                val imgRes = PdfDocumentEngine.saveAnnotatedImageSafely(
                    context = app,
                    sourcePdfFile = file,
                    renderCache = renderCache,
                    annotations = annotationsSnapshot,
                    pageBackgrounds = pageBackgroundsSnapshot,
                    mimeType = resolvedMime,
                    originUriString = targetUri.toString(),
                    isExternalOpenWith = false
                )
                if (imgRes is SaveResult.Success) {
                    val resolvedPath = PdfDocumentEngine.resolveRealPath(app, targetUri)
                    if (editGeneration.get() == generationAtSaveStart) repository.clearCrashDraft(doc.id)
                    repository.savePageAnnotations(doc.id, annotationsSnapshot)
                    val now = System.currentTimeMillis()
                    val rebound = doc.copy(
                        name = resolvedName,
                        originUri = targetUri.toString(),
                        resolvedPath = resolvedPath ?: doc.resolvedPath,
                        sourceKey = PdfDocumentEngine.computeSourceKey(targetUri, resolvedPath, resolvedName, imgRes.fileSize),
                        originType = DocumentOrigin.IMPORTED.name,
                        mimeType = resolvedMime,
                        canWriteBack = true,
                        lastSavedAt = now,
                        lastSavedHash = imgRes.savedHash,
                        draftPath = null,
                        updatedAt = now
                    )
                    repository.updateDocument(rebound)
                    _document.value = rebound
                    clearUnsavedIfUnchanged(generationAtSaveStart)
                    _limitedModeReason.value = null
                    _saveEvent.value = imgRes
                } else {
                    _saveState.value = EditorSaveState.FAILED
                    _saveEvent.value = if (imgRes is SaveResult.Error) imgRes else SaveResult.Error("Save as copy failed")
                }
                return@launch
            }

            val tempOut = File(app.cacheDir, "saveas_${UUID.randomUUID()}.pdf")
            withContext(Dispatchers.IO) { file.copyTo(tempOut, overwrite = true) }

            val prepRes = PdfDocumentEngine.saveAnnotatedPdfSafely(
                context = app,
                sourceFile = tempOut,
                annotations = annotationsSnapshot,
                saveMode = s.saveMode,
                originUriString = null,
                resolvedPathHint = null,
                keepBackup = false,
                backupsDir = repository.backupsDir,
                docName = doc.name,
                pageBackgrounds = pageBackgroundsSnapshot,
                pageLayout = pageLayoutSnapshot
            )
            if (prepRes is SaveResult.Success) {
                val ok = PdfDocumentEngine.writeFileToUri(app, tempOut, targetUri)
                if (ok) {
                    val resolvedPath = PdfDocumentEngine.resolveRealPath(app, targetUri)
                    val diskLm = withContext(Dispatchers.IO) {
                        PdfDocumentEngine.queryDiskLastModified(app, resolvedPath, targetUri.toString(), targetUri.toString())
                    }
                    withContext(Dispatchers.IO) {
                        PdfDocumentEngine.copyFileAtomically(tempOut, file)
                    }
                    renderCache.invalidateFile(file.absolutePath)
                    if (editGeneration.get() == generationAtSaveStart) repository.clearCrashDraft(doc.id)
                    repository.savePageAnnotations(doc.id, annotationsSnapshot)
                    val now = System.currentTimeMillis()
                    var rebound = doc.copy(
                        name = resolvedName,
                        originUri = targetUri.toString(),
                        safDocumentUri = targetUri.toString(),
                        resolvedPath = resolvedPath ?: doc.resolvedPath,
                        sourceKey = PdfDocumentEngine.computeSourceKey(targetUri, resolvedPath, resolvedName, file.length()),
                        originType = DocumentOrigin.IMPORTED.name,
                        sourceFormat = "PDF",
                        mimeType = "application/pdf",
                        canWriteBack = true,
                        openedDiskLastModified = diskLm,
                        sizeBytes = file.length(),
                        lastSavedAt = now,
                        lastSavedHash = prepRes.savedHash,
                        draftPath = null,
                        updatedAt = now
                    )
                    if (rebound.isSecureLocked && !activeOwningSecureFolderId.isNullOrBlank()) {
                        val reencOk = repository.reencryptSecureDocFromCache(
                            doc = rebound,
                            plainWorkingFile = file,
                            owningSecureFolderId = activeOwningSecureFolderId!!,
                            workspaceTreeUri = s.workspaceTreeUri
                        )
                        if (reencOk) {
                            rebound = repository.getDocumentById(rebound.id) ?: rebound
                        }
                    } else {
                        repository.updateDocument(rebound)
                    }
                    _document.value = rebound
                    clearUnsavedIfUnchanged(generationAtSaveStart)
                    _limitedModeReason.value = null
                    _saveEvent.value = SaveResult.Success(
                        replacedOriginalUri = true,
                        fileSize = file.length(),
                        savedHash = prepRes.savedHash,
                        textLayerIntact = prepRes.textLayerIntact,
                        savedAt = now
                    )
                } else {
                    _saveState.value = EditorSaveState.FAILED
                    _saveEvent.value = SaveResult.Error("Save as copy write failed")
                }
            } else {
                _saveState.value = EditorSaveState.FAILED
                _saveEvent.value = SaveResult.Error("Could not build PDF for Save as copy")
            }
            tempOut.delete()
        }
    }

    fun prepareCurrentSlateForTransfer(onReady: (DocumentEntity, File) -> Unit) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            val file = workingPdfFileFor(doc)
            val slateFile = File(app.cacheDir, "shared/${SlatePackageManager.toSlateFileName(doc.name)}")
            val ok = SlatePackageManager.exportSlatePackage(
                context = app,
                sourcePdfFile = file,
                docName = doc.name,
                mimeType = doc.mimeType,
                annotations = _annotations.value,
                pageBackgrounds = _pageBackgrounds.value,
                pageLayout = _docPageLayout.value,
                outSlateFile = slateFile
            )
            if (ok) {
                onReady(doc, slateFile)
            } else {
                slateFile.delete()
                _editorMessage.value = "Failed to package .slate notebook"
            }
        }
    }

    fun prepareCurrentPdfForTransfer(onReady: (DocumentEntity, File) -> Unit) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            val file = workingPdfFileFor(doc)
            val exportFile = File(app.cacheDir, "xfer_${UUID.randomUUID()}.pdf")
            withContext(Dispatchers.IO) { file.copyTo(exportFile, overwrite = true) }
            val prepRes = PdfDocumentEngine.saveAnnotatedPdfSafely(
                context = app,
                sourceFile = exportFile,
                annotations = _annotations.value,
                saveMode = s.saveMode,
                originUriString = null,
                keepBackup = false,
                backupsDir = repository.backupsDir,
                docName = doc.name,
                pageBackgrounds = _pageBackgrounds.value,
                pageLayout = _docPageLayout.value
            )
            if (prepRes is SaveResult.Success) {
                onReady(doc, exportFile)
            } else {
                exportFile.delete()
                _editorMessage.value = "Failed to prepare PDF for transfer"
            }
        }
    }

    private fun resolveUriDisplayName(uri: Uri): String? {
        runCatching {
            app.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    fun restoreVersion(snapshot: VersionSnapshotEntity) {
        val doc = _document.value ?: return
        if (doc.isSecureLocked) {
            _editorMessage.value = "Secure-folder files cannot restore version snapshots"
            return
        }
        launchPageOp {
            val restored = repository.restoreVersionSnapshot(doc, snapshot)
            val file = workingPdfFileFor(doc)
            renderCache.invalidateFile(file.absolutePath)
            _annotations.value = restored
            _pageCount.value = snapshot.pageCount
            _pdfPageRevision.value++
            markDirtyAndScheduleAutoSave()
            scheduleDraftSnapshot()
            refreshPageMetadataAsync(file)
        }
    }

    fun exportAsImages(includeAnnotations: Boolean, asPng: Boolean, singlePageOnly: Int? = null) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            val indices = if (singlePageOnly != null) listOf(singlePageOnly) else (0 until _pageCount.value).toList()
            val files = PdfDocumentEngine.exportPagesAsImages(
                context = app,
                file = workingPdfFileFor(doc),
                renderCache = renderCache,
                pageIndices = indices,
                annotations = _annotations.value,
                includeAnnotations = includeAnnotations,
                asPng = asPng,
                outDir = app.cacheDir,
                baseName = doc.name.removeSuffix(".pdf"),
                pageBackgrounds = _pageBackgrounds.value
            )
            if (files.isNotEmpty()) {
                PdfDocumentEngine.shareFile(app, files.first(), if (asPng) "image/png" else "image/jpeg")
            }
        }
    }

    fun exportPagesWithFormat(pageIndices: List<Int>, format: String, shareAfter: Boolean, uniformPageWidth: Boolean = true) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        val sorted = pageIndices.filter { it in 0 until _pageCount.value }.distinct().sorted()
        if (sorted.isEmpty()) return
        val cleanDocName = doc.name.removeSuffix(".pdf").ifBlank { "SLATE_Page" }

        viewModelScope.launch {
            _importProgressMessage.value = if (shareAfter) "Preparing $format to share..." else "Exporting $format..."
            val subsetPdf = File(app.cacheDir, "subset_${UUID.randomUUID()}.pdf")
            var outFile: File? = null
            try {
                val origFile = workingPdfFileFor(doc)
                val (targetPdf, mappedAnns, mappedBgs, targetCount) = if (sorted.size == _pageCount.value) {
                    QuadSubset(origFile, _annotations.value, _pageBackgrounds.value, _pageCount.value)
                } else {
                    val okExtract = PdfDocumentEngine.extractPagesToNewPdf(origFile, sorted, subsetPdf)
                    if (!okExtract || !subsetPdf.exists()) {
                        _editorMessage.value = "Failed to prepare selected pages"
                        return@launch
                    }
                    val idxMap = sorted.withIndex().associate { (newI, oldI) -> oldI to newI }
                    val anns = _annotations.value.mapNotNull { a -> idxMap[a.pageIndex]?.let { np -> a.copy(pageIndex = np) } }
                    val bgs = _pageBackgrounds.value.mapNotNull { (op, sp) -> idxMap[op]?.let { np -> np to sp } }.toMap()
                    QuadSubset(subsetPdf, anns, bgs, sorted.size)
                }

                val tag = if (sorted.size == 1) "p${sorted.first() + 1}" else "${sorted.size}p"
                val fmtUpper = format.uppercase(Locale.US)
                val mimeType: String
                val preparedFile: File? = when (fmtUpper) {
                    "PDF" -> {
                        mimeType = "application/pdf"
                        val f = File(app.cacheDir, "${cleanDocName}_${tag}.pdf")
                        if (PdfDocumentEngine.exportPdfCopy(app, targetPdf, mappedAnns, mappedBgs, true, f, uniformPageWidth)) f else null
                    }
                    "IMAGE", "PNG" -> {
                        mimeType = "image/png"
                        val imgs = PdfDocumentEngine.exportPagesAsImages(
                            context = app,
                            file = targetPdf,
                            renderCache = renderCache,
                            pageIndices = (0 until targetCount).toList(),
                            annotations = mappedAnns,
                            includeAnnotations = true,
                            asPng = true,
                            outDir = app.cacheDir,
                            baseName = "${cleanDocName}_exp",
                            pageBackgrounds = mappedBgs
                        )
                        imgs.firstOrNull()
                    }
                    "DOCX", "WORD" -> {
                        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        val f = File(app.cacheDir, "${cleanDocName}_${tag}.docx")
                        if (PdfDocumentEngine.exportDocumentAsWordDocx(app, targetPdf, renderCache, targetCount, mappedAnns, mappedBgs, true, f)) f else null
                    }
                    "PPTX", "PPT", "POWERPOINT" -> {
                        mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                        val f = File(app.cacheDir, "${cleanDocName}_${tag}.pptx")
                        if (PdfDocumentEngine.exportDocumentAsPowerPointPptx(app, targetPdf, renderCache, targetCount, mappedAnns, mappedBgs, true, f)) f else null
                    }
                    else -> {
                        mimeType = "application/pdf"
                        null
                    }
                }
                outFile = preparedFile

                if (preparedFile == null || !preparedFile.exists()) {
                    _editorMessage.value = "Export failed for $fmtUpper"
                    return@launch
                }

                if (shareAfter) {
                    PdfDocumentEngine.shareFile(app, preparedFile, mimeType)
                } else {
                    val savedOk = withContext(Dispatchers.IO) {
                        saveFileToPublicDownloads(preparedFile, preparedFile.name, mimeType)
                    }
                    _editorMessage.value = if (savedOk) "Saved to Downloads/SLATE/${preparedFile.name}" else "Export failed"
                }
            } finally {
                if (subsetPdf.exists() && subsetPdf.absolutePath != outFile?.absolutePath) {
                    runCatching { subsetPdf.delete() }
                }
                _importProgressMessage.value = null
            }
        }
    }

    private fun saveFileToPublicDownloads(source: File, displayName: String, mimeType: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/SLATE")
                }
                val uri = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    source.inputStream().use { inp -> inp.copyTo(out) }
                } ?: return false
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "SLATE").apply { mkdirs() }
                val dest = File(dir, displayName)
                PdfDocumentEngine.copyFileAtomically(source, dest)
                true
            }
        }.getOrDefault(false)
    }

    private data class QuadSubset(
        val pdfFile: File,
        val anns: List<PageAnnotation>,
        val bgs: Map<Int, PageBackgroundSpec>,
        val count: Int
    )

    fun exportAsWordDocx(includeAnnotations: Boolean = true) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            val outFile = File(app.cacheDir, "${doc.name.removeSuffix(".pdf")}.docx")
            val ok = PdfDocumentEngine.exportDocumentAsWordDocx(
                context = app,
                file = workingPdfFileFor(doc),
                renderCache = renderCache,
                pageCount = _pageCount.value,
                annotations = _annotations.value,
                pageBackgrounds = _pageBackgrounds.value,
                includeAnnotations = includeAnnotations,
                outFile = outFile
            )
            if (ok) {
                PdfDocumentEngine.shareFile(
                    app,
                    outFile,
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                )
            } else {
                _editorMessage.value = "Word (.docx) export failed."
            }
        }
    }

    fun exportAsPowerPointPptx(includeAnnotations: Boolean = true) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            val outFile = File(app.cacheDir, "${doc.name.removeSuffix(".pdf")}.pptx")
            val ok = PdfDocumentEngine.exportDocumentAsPowerPointPptx(
                context = app,
                file = workingPdfFileFor(doc),
                renderCache = renderCache,
                pageCount = _pageCount.value,
                annotations = _annotations.value,
                pageBackgrounds = _pageBackgrounds.value,
                includeAnnotations = includeAnnotations,
                outFile = outFile
            )
            if (ok) {
                PdfDocumentEngine.shareFile(
                    app,
                    outFile,
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                )
            } else {
                _editorMessage.value = "PowerPoint (.pptx) export failed."
            }
        }
    }

    fun exportToSafUri(
        targetUri: Uri,
        format: String,
        includeAnnotations: Boolean,
        uniformPageWidth: Boolean = true
    ) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            _importProgressMessage.value = "Exporting $format..."
            val sourceFile = workingPdfFileFor(doc)
            val tempOut = File(app.cacheDir, "export_${UUID.randomUUID()}.${format.lowercase(Locale.US)}")
            val ok = try {
                when (format.uppercase(Locale.US)) {
                    "PDF" -> PdfDocumentEngine.exportPdfCopy(
                        context = app,
                        sourceFile = sourceFile,
                        annotations = _annotations.value,
                        pageBackgrounds = _pageBackgrounds.value,
                        includeAnnotations = includeAnnotations,
                        outFile = tempOut,
                        uniformWidth = uniformPageWidth
                    )
                    "DOCX", "WORD" -> PdfDocumentEngine.exportDocumentAsWordDocx(
                        context = app,
                        file = sourceFile,
                        renderCache = renderCache,
                        pageCount = _pageCount.value,
                        annotations = _annotations.value,
                        pageBackgrounds = _pageBackgrounds.value,
                        includeAnnotations = includeAnnotations,
                        outFile = tempOut
                    )
                    "PPTX", "PPT", "POWERPOINT" -> PdfDocumentEngine.exportDocumentAsPowerPointPptx(
                        context = app,
                        file = sourceFile,
                        renderCache = renderCache,
                        pageCount = _pageCount.value,
                        annotations = _annotations.value,
                        pageBackgrounds = _pageBackgrounds.value,
                        includeAnnotations = includeAnnotations,
                        outFile = tempOut
                    )
                    "PNG", "IMAGE" -> {
                        val imgs = PdfDocumentEngine.exportPagesAsImages(
                            context = app,
                            file = sourceFile,
                            renderCache = renderCache,
                            pageIndices = listOf(_currentPageIndex.value),
                            annotations = _annotations.value,
                            includeAnnotations = includeAnnotations,
                            asPng = true,
                            outDir = app.cacheDir,
                            baseName = "export_${UUID.randomUUID()}",
                            pageBackgrounds = _pageBackgrounds.value
                        )
                        if (imgs.isNotEmpty()) {
                            imgs.first().copyTo(tempOut, overwrite = true)
                            imgs.forEach { it.delete() }
                            true
                        } else false
                    }
                    else -> false
                }
            } finally {
                _importProgressMessage.value = null
            }
            if (ok && PdfDocumentEngine.writeFileToUri(app, tempOut, targetUri)) {
                _editorMessage.value = "Export saved successfully"
            } else {
                _editorMessage.value = "Export failed"
            }
            tempOut.delete()
        }
    }

    fun exportPngsToSafTree(
        treeUri: Uri,
        baseName: String,
        includeAnnotations: Boolean
    ) {
        val doc = _document.value ?: return
        if (blockIfSecure(doc)) return
        viewModelScope.launch {
            _importProgressMessage.value = "Exporting PNG pages..."
            val cleanBase = baseName.trim().removeSuffix(".png").removeSuffix(".pdf").ifBlank { "SLATE_Export" }
            val tempDir = File(app.cacheDir, "png_batch_${UUID.randomUUID()}").apply { mkdirs() }
            try {
                val files = PdfDocumentEngine.exportPagesAsImages(
                    context = app,
                    file = workingPdfFileFor(doc),
                    renderCache = renderCache,
                    pageIndices = (0 until _pageCount.value).toList(),
                    annotations = _annotations.value,
                    includeAnnotations = includeAnnotations,
                    asPng = true,
                    outDir = tempDir,
                    baseName = cleanBase,
                    pageBackgrounds = _pageBackgrounds.value
                )
                val written = PdfDocumentEngine.writeFilesIntoTreeUri(app, treeUri, files, "image/png")
                _editorMessage.value = if (written > 0) "Saved $written PNG page(s)" else "Failed to save PNG pages"
            } finally {
                tempDir.deleteRecursively()
                _importProgressMessage.value = null
            }
        }
    }

    fun renameRecordedMediaUri(uri: Uri, newBaseName: String): String? {
        val clean = newBaseName.trim()
            .removeSuffix(".mp4")
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .ifBlank { return null }
        val finalName = "$clean.mp4"
        return runCatching {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, finalName)
            }
            val updated = app.contentResolver.update(uri, values, null, null)
            if (updated > 0) {
                _editorMessage.value = "Renamed recording to $finalName"
                finalName
            } else {
                null
            }
        }.getOrNull()
    }

    fun clearSaveEvent() { _saveEvent.value = null }
    fun clearEditorMessage() { _editorMessage.value = null }
    fun showEditorMessage(message: String) { _editorMessage.value = message }

    fun recordStudySessionOnExit() {
        val doc = _document.value ?: return
        val sec = ((System.currentTimeMillis() - studyStartTimeMs) / 1000L).coerceAtLeast(1L)
        viewModelScope.launch {
            repository.recordStudySession(doc.id, visitedPages.size.coerceAtLeast(1), sec)
        }
    }

    /** Cleanup for a manually-created split-pane VM, which is not in a
     *  ViewModelStore so onCleared() would never run: without this its
     *  viewModelScope (auto-save, collectors, decrypted vault cache)
     *  leaks for the life of the process. */
    fun disposeSplitPane() {
        // Idempotent: DisposableEffect can fire more than once for the
        // same VM; a second pass must not re-run onCleared()/save.
        if (!splitPaneDisposed.compareAndSet(false, true)) return
        loadJob?.cancel()
        metadataJob?.cancel()
        docCollectorJobs.forEach { it.cancel() }
        docCollectorJobs.clear()
        searchJob?.cancel()
        pageClipboard = null
        _hasPageClipboard.value = false
        annotationClipboard = emptyList()
        _hasAnnotationClipboard.value = false
        val doc = _document.value
        if (doc != null && _hasUnsavedChanges.value) {
            // Save first (in an independent scope, since this VM's scope is
            // about to die), then run the rest of the cleanup — wiping the
            // decrypted vault cache before the save would lose the edits.
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    withContext(NonCancellable) {
                        val s = settingsRepository.settingsFlow.first()
                        if (s.autoSaveEnabled && !doc.isReadOnly) {
                            saveDocumentInternal(
                                isAutoSave = true,
                                overrideSaveMode = SaveMode.EDITABLE,
                                showProgressDialog = false,
                                preferIncremental = s.incrementalAutoSaveEnabled
                            )
                        } else {
                            saveDraftSnapshotNow()
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // A failed final save must not crash the process from
                    // this orphan scope, nor skip the cleanup below.
                } finally {
                    runCatching { onCleared() }
                    viewModelScope.cancel()
                }
            }
        } else {
            try {
                onCleared()
            } finally {
                viewModelScope.cancel()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        loadJob?.cancel()
        metadataJob?.cancel()
        docCollectorJobs.forEach { it.cancel() }
        docCollectorJobs.clear()
        searchJob?.cancel()
        autoSaveJob?.cancel()
        incrementalDebounceJob?.cancel()
        autoSaveBannerJob?.cancel()
        draftDebounceJob?.cancel()
        runCatching { textToSpeech?.stop(); textToSpeech?.shutdown() }
        clearUndoRedoStacks(deleteFiles = !_hasUnsavedChanges.value)
        _document.value?.let { doc ->
            runCatching { File(app.cacheDir, "clean_render_${doc.id}.pdf").delete() }
            if (doc.isSecureLocked) {
                VaultCryptoManager.secureWipeFile(File(app.cacheDir, "vault_open_${doc.id}.pdf"))
            }
        }
    }
}
