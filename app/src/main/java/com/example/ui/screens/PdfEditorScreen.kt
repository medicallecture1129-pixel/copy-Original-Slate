package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.ContentValues
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentOrigin
import com.example.data.preferences.AppSettings
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.StylusButtonAction
import com.example.data.preferences.TopTabsBarMode
import com.example.model.AnnotationType
import com.example.model.NotebookCoverStyle
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundKind
import com.example.model.PenStyle
import com.example.model.SelectionMode
import com.example.model.StampKind
import com.example.model.StrokeDashStyle
import com.example.model.TextVerticalAlign
import com.example.overlay.OverlayDrawService
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.SaveResult
import com.example.recording.CanvasClassRecorder
import com.example.recording.ClassCanvasSnapshot
import com.example.recording.ClassRecordingOutput
import com.example.recording.ClassSplitPaneSnapshot
import com.example.recording.FacecamSourceOption
import com.example.recording.LocalFacecamCapturer
import com.example.recording.PipCorner
import com.example.recording.PipShape
import com.example.recording.RecordingAspectRatio
import com.example.recording.RecordingAudioSourceOption
import com.example.recording.RecordingConfig
import com.example.recording.RecordingLaserStroke
import com.example.recording.RemoteCamMicReceiver
import com.example.recording.SLATE_REMOTE_AV_PORT
import com.example.recording.NoiseCancelledVoiceRecorder
import com.example.ui.components.AiAssistantDialog
import com.example.ui.components.AnchoredToolOptionsPopup
import com.example.ui.components.AudioNotesDialog
import com.example.ui.components.BookmarksAndTocDialog
import com.example.ui.components.FormFieldsDialog
import com.example.ui.components.GoToPageDialog
import com.example.ui.components.PagePropertiesDialog
import com.example.ui.components.StudySummaryDialog
import com.example.ui.components.CamScannerFilesEditorDialog
import com.example.ui.components.CameraScanScreen
import com.example.ui.components.ClassRecordingSetupDialog
import com.example.ui.components.ClassroomMiniToolsOverlay
import com.example.ui.components.RecordingsLibraryDialog
import com.example.ui.components.RemoteCamSenderDialog
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.ColorSwatchDot
import com.example.ui.components.EditorCenterToolBar
import com.example.ui.components.EditorLeftSmallBar
import com.example.ui.components.EditorPopupType
import com.example.ui.components.EditorRightPageBar
import com.example.ui.components.EditorSearchBarStrip
import com.example.ui.components.ExportOptionsDialog
import com.example.ui.components.FloatingVerticalAssistantBar
import com.example.ui.components.FullscreenObjectEditModal
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.ImageSourcePickerDialog
import com.example.ui.components.ImportDocumentInEditorDialog
import com.example.ui.components.ImportProgressOverlay
import com.example.ui.components.InteractivePdfPageCanvas
import com.example.ui.components.InternalLinkDialog
import com.example.ui.components.LinkPreviewPopoverCard
import com.example.ui.components.MozaMainMenuPopup
import com.example.ui.components.PageLayoutDialog
import com.example.ui.components.PowerPointThumbnailSidebar
import com.example.ui.components.SaveProgressModalDialog
import com.example.ui.components.SavedSignaturesPickerDialog
import com.example.ui.components.SelectionBarCategory
import com.example.ui.components.SelectionFloatingActionBar
import com.example.ui.components.ShapeEditDialog
import com.example.ui.components.SignaturePadDialog
import com.example.ui.components.StampAndStickerDialog
import com.example.ui.components.StickyNoteEditorDialog
import com.example.ui.components.StickyNoteReadOnlyDialog
import com.example.ui.components.TreasureBoxPanel
import com.example.ui.components.UnifiedTextStylePopup
import com.example.ui.components.UnsavedChangesDialog
import com.example.ui.components.VersionHistoryDialog
import com.example.ui.components.VoiceNoteAudioPlayerBar
import com.example.ui.components.VoiceNoteRecorderDialog
import com.example.MainActivity
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalImmersiveFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.PresetInkPalette
import com.example.ui.theme.contrastContentColorFor
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateToggleChip
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.EditorTool
import com.example.viewmodel.FormatSaveChoice
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.PdfEditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfEditorScreen(
    docId: String,
    initialPage: Int?,
    editorViewModel: PdfEditorViewModel,
    mainViewModel: MainViewModel,
    onNavigateToDoc: (String, Int) -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenThemeStore: () -> Unit = {},
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    LaunchedEffect(docId) { editorViewModel.loadDocument(docId, initialPage) }

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val allDocs by mainViewModel.allActiveDocs.collectAsStateWithLifecycle()
    val allFolders by mainViewModel.allFolders.collectAsStateWithLifecycle()
    val splitDoc by editorViewModel.splitScreenDoc.collectAsStateWithLifecycle()
    // Editor pickers (split, link target, import, object edit) must never
    // expose secure docs or docs/folders inside a locked folder subtree.
    val lockedSubtreeFolderIds = remember(allFolders) {
        val lockedRoots = allFolders.filter { it.isLocked || it.isSecureLocked }.map { it.id }.toSet()
        val hidden = lockedRoots.toMutableSet()
        var grew = true
        while (grew) {
            grew = false
            for (f in allFolders) {
                if (f.parentId != null && f.parentId in hidden && hidden.add(f.id)) grew = true
            }
        }
        hidden
    }
    val pickerDocs = remember(allDocs, lockedSubtreeFolderIds) {
        allDocs.filter { !it.isSecureLocked && it.folderId !in lockedSubtreeFolderIds }
    }
    val pickerFolders = remember(allFolders, lockedSubtreeFolderIds) {
        allFolders.filter { it.id !in lockedSubtreeFolderIds }
    }

    // Independent secondary ViewModel for interactive Dual-Pane Split Mode (§13.3)
    val secondaryVm = remember(splitDoc?.id) {
        splitDoc?.let {
            val app = activity?.application ?: context.applicationContext as Application
            PdfEditorViewModel(app)
        }
    }
    LaunchedEffect(splitDoc?.id) {
        splitDoc?.let {
            secondaryVm?.loadDocument(it.id, null)
            secondaryVm?.syncToolStateFrom(editorViewModel)
        }
    }
    DisposableEffect(secondaryVm) {
        onDispose {
            // Full cleanup, not just backgrounding: this VM is not in a
            // ViewModelStore, so nothing else would ever cancel its scope,
            // collectors or decrypted vault cache.
            secondaryVm?.disposeSplitPane()
        }
    }
    var activeSplitPane by remember(splitDoc?.id) { mutableIntStateOf(0) } // 0 = left primary, 1 = right split
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    val activeVm = if (splitDoc != null && activeSplitPane == 1 && secondaryVm != null) secondaryVm else editorViewModel

    val doc by activeVm.document.collectAsStateWithLifecycle()
    val annotations by activeVm.annotations.collectAsStateWithLifecycle()
    val currentPageIndex by activeVm.currentPageIndex.collectAsStateWithLifecycle()
    val pageCount by activeVm.pageCount.collectAsStateWithLifecycle()
    val activeTool by activeVm.activeTool.collectAsStateWithLifecycle()
    val penStyle by activeVm.penStyle.collectAsStateWithLifecycle()
    val highlighterMode by activeVm.highlighterMode.collectAsStateWithLifecycle()
    val hlWaveAmplitude by activeVm.hlWaveAmplitude.collectAsStateWithLifecycle()
    val eraserIsPixel by activeVm.eraserIsPixel.collectAsStateWithLifecycle()
    val eraserSize by activeVm.eraserSize.collectAsStateWithLifecycle()
    val selectIsLasso by activeVm.selectIsLasso.collectAsStateWithLifecycle()
    val selectionMode by activeVm.selectionMode.collectAsStateWithLifecycle()
    val textFontChoice by activeVm.textFontChoice.collectAsStateWithLifecycle()
    val textSizeSp by activeVm.textSizeSp.collectAsStateWithLifecycle()
    val textBold by activeVm.textBold.collectAsStateWithLifecycle()
    val textItalic by activeVm.textItalic.collectAsStateWithLifecycle()
    val textUnderline by activeVm.textUnderline.collectAsStateWithLifecycle()
    val textAlign by activeVm.textAlign.collectAsStateWithLifecycle()
    val textVerticalAlign by activeVm.textVerticalAlign.collectAsStateWithLifecycle()
    val textBoxBgArgb by activeVm.textBoxBgArgb.collectAsStateWithLifecycle()
    val shapeKind by activeVm.shapeKind.collectAsStateWithLifecycle()
    val dashStyle by activeVm.dashStyle.collectAsStateWithLifecycle()
    val activeColor by activeVm.activeColor.collectAsStateWithLifecycle()
    val fillColor by activeVm.fillColor.collectAsStateWithLifecycle()
    val strokeWidth by activeVm.strokeWidth.collectAsStateWithLifecycle()
    val opacity by activeVm.opacity.collectAsStateWithLifecycle()
    val selectedIds by activeVm.selectedAnnotationIds.collectAsStateWithLifecycle()
    val canUndo by activeVm.canUndo.collectAsStateWithLifecycle()
    val canRedo by activeVm.canRedo.collectAsStateWithLifecycle()
    val verticalScroll by activeVm.verticalScrollMode.collectAsStateWithLifecycle()
    val nightMode by activeVm.nightMode.collectAsStateWithLifecycle()
    val orientationLocked by activeVm.orientationLocked.collectAsStateWithLifecycle()
    val readOnly by activeVm.readOnlyMode.collectAsStateWithLifecycle()
    val presentationMode by activeVm.presentationMode.collectAsStateWithLifecycle()
    val gridSnap by activeVm.gridSnapEnabled.collectAsStateWithLifecycle()
    val showRuler by activeVm.showRuler.collectAsStateWithLifecycle()
    val showProtractor by activeVm.showProtractor.collectAsStateWithLifecycle()
    val pdfPageRevision by activeVm.pdfPageRevision.collectAsStateWithLifecycle()
    val pageAspectRatios by activeVm.pageAspectRatios.collectAsStateWithLifecycle()
    val searchHits by activeVm.searchHits.collectAsStateWithLifecycle()
    val activeSearchHitIndex by activeVm.activeSearchHitIndex.collectAsStateWithLifecycle()
    val docPageLayout by activeVm.docPageLayout.collectAsStateWithLifecycle()
    val hasPageClipboard by activeVm.hasPageClipboard.collectAsStateWithLifecycle()
    val bookmarks by activeVm.bookmarks.collectAsStateWithLifecycle()
    val bookmarkedPages = remember(bookmarks) { bookmarks.map { it.pageIndex }.toSet() }
    val versions by activeVm.versions.collectAsStateWithLifecycle()
    val tocEntries by activeVm.tocEntries.collectAsStateWithLifecycle()
    val audioNotes by activeVm.audioNotes.collectAsStateWithLifecycle()
    val formFields by activeVm.formFields.collectAsStateWithLifecycle()
    val aiState by activeVm.aiState.collectAsStateWithLifecycle()
    val savedSignatures by activeVm.savedSignatures.collectAsStateWithLifecycle()
    val pendingCrashDraft by activeVm.pendingCrashDraft.collectAsStateWithLifecycle()
    val saveEvent by activeVm.saveEvent.collectAsStateWithLifecycle()
    val editorMessage by activeVm.editorMessage.collectAsStateWithLifecycle()
    val pageBackgrounds by activeVm.pageBackgrounds.collectAsStateWithLifecycle()
    val hasUnsavedChanges by activeVm.hasUnsavedChanges.collectAsStateWithLifecycle()
    val importProgressMessage by activeVm.importProgressMessage.collectAsStateWithLifecycle()
    val importProgressPercent by activeVm.importProgressPercent.collectAsStateWithLifecycle()
    val saveProgressPercent by activeVm.saveProgressPercent.collectAsStateWithLifecycle()
    val cleanRenderFile by activeVm.cleanRenderFile.collectAsStateWithLifecycle()
    val openTabs by mainViewModel.openEditorTabs.collectAsStateWithLifecycle()
    val vaultAutoLockedTick by mainViewModel.vaultAutoLockedTick.collectAsStateWithLifecycle()
    val workingPdfPath by activeVm.workingPdfPath.collectAsStateWithLifecycle()
    val primaryWorkPath by editorViewModel.workingPdfPath.collectAsStateWithLifecycle()
    val autoSaveBanner by activeVm.autoSaveBanner.collectAsStateWithLifecycle()
    val pendingConflict by activeVm.pendingConflict.collectAsStateWithLifecycle()
    val pendingFormatSave by activeVm.pendingFormatSave.collectAsStateWithLifecycle()
    val limitedModeReason by activeVm.limitedModeReason.collectAsStateWithLifecycle()

    LaunchedEffect(doc?.id, doc?.name, hasUnsavedChanges, currentPageIndex, doc?.isSecureLocked) {
        doc?.let { d ->
            mainViewModel.openOrFocusTab(d)
            mainViewModel.updateTabUnsaved(d.id, hasUnsavedChanges, currentPageIndex, d.name)
        }
    }
    LaunchedEffect(vaultAutoLockedTick) {
        // Check both panes: a secure doc in the inactive split pane must
        // also leave the screen when the vault auto-locks.
        val anySecureOpen = doc?.isSecureLocked == true ||
            editorViewModel.document.value?.isSecureLocked == true ||
            secondaryVm?.document?.value?.isSecureLocked == true ||
            splitDoc?.isSecureLocked == true
        if (vaultAutoLockedTick > 0 && anySecureOpen) {
            onBack()
        }
    }
    val erasePen by activeVm.erasePen.collectAsStateWithLifecycle()
    val eraseHighlighter by activeVm.eraseHighlighter.collectAsStateWithLifecycle()
    val eraseShape by activeVm.eraseShape.collectAsStateWithLifecycle()
    val eraseText by activeVm.eraseText.collectAsStateWithLifecycle()
    val eraseImage by activeVm.eraseImage.collectAsStateWithLifecycle()
    val eraseSticker by activeVm.eraseSticker.collectAsStateWithLifecycle()
    val eraseStickyNote by activeVm.eraseStickyNote.collectAsStateWithLifecycle()
    val eraseLink by activeVm.eraseLink.collectAsStateWithLifecycle()
    val eraseStamp by activeVm.eraseStamp.collectAsStateWithLifecycle()
    val eraseSignature by activeVm.eraseSignature.collectAsStateWithLifecycle()
    val eraseOther by activeVm.eraseOther.collectAsStateWithLifecycle()
    val textColorArgb by activeVm.textColorArgb.collectAsStateWithLifecycle()
    val textHighlightColorArgb by activeVm.textHighlightColorArgb.collectAsStateWithLifecycle()
    val textBoxBgOpacity by activeVm.textBoxBgOpacity.collectAsStateWithLifecycle()
    val textBoxBorderColorArgb by activeVm.textBoxBorderColorArgb.collectAsStateWithLifecycle()
    val textBoxBorderWidth by activeVm.textBoxBorderWidth.collectAsStateWithLifecycle()
    val laserColorArgb by activeVm.laserColorArgb.collectAsStateWithLifecycle()
    val laserWidth by activeVm.laserWidth.collectAsStateWithLifecycle()
    val laserFadeSec by activeVm.laserFadeSec.collectAsStateWithLifecycle()
    val laserPointOnly by activeVm.laserPointOnly.collectAsStateWithLifecycle()
    val laserBlink by activeVm.laserBlink.collectAsStateWithLifecycle()
    val coverStyle by activeVm.coverStyle.collectAsStateWithLifecycle()
    val shapeFillOpacity by activeVm.shapeFillOpacity.collectAsStateWithLifecycle()
    val penColorArgb by activeVm.penColorArgb.collectAsStateWithLifecycle()
    val highlighterColorArgb by activeVm.highlighterColorArgb.collectAsStateWithLifecycle()
    val highlighterOpacity by activeVm.highlighterOpacity.collectAsStateWithLifecycle()
    val shapeColorArgb by activeVm.shapeColorArgb.collectAsStateWithLifecycle()
    val shapeFillColorArgb by activeVm.shapeFillColorArgb.collectAsStateWithLifecycle()
    val shapeShowCenterPoint by activeVm.shapeShowCenterPoint.collectAsStateWithLifecycle()
    val shapeShowIncircle by activeVm.shapeShowIncircle.collectAsStateWithLifecycle()
    val shapeShowCircumcircle by activeVm.shapeShowCircumcircle.collectAsStateWithLifecycle()
    val shapeAutoMode by activeVm.shapeAutoMode.collectAsStateWithLifecycle()

    // Keep tool selection & styles synchronized across Dual-Pane Split Screen (#32)
    LaunchedEffect(
        splitDoc?.id,
        activeSplitPane,
        activeTool,
        penStyle,
        highlighterMode,
        hlWaveAmplitude,
        eraserIsPixel,
        eraserSize,
        shapeKind,
        dashStyle,
        activeColor,
        fillColor,
        strokeWidth,
        opacity,
        laserColorArgb,
        laserWidth,
        laserFadeSec,
        laserPointOnly,
        laserBlink,
        penColorArgb,
        highlighterColorArgb,
        highlighterOpacity,
        shapeColorArgb,
        shapeFillColorArgb,
        shapeFillOpacity,
        shapeShowCenterPoint,
        shapeShowIncircle,
        shapeShowCircumcircle,
        shapeAutoMode,
        selectIsLasso,
        selectionMode,
        textFontChoice,
        textSizeSp,
        textColorArgb,
        textBold,
        textItalic,
        textUnderline,
        textAlign,
        textVerticalAlign,
        textHighlightColorArgb,
        textBoxBgArgb,
        textBoxBgOpacity,
        textBoxBorderColorArgb,
        textBoxBorderWidth,
        erasePen,
        eraseHighlighter,
        eraseShape,
        eraseText,
        eraseImage,
        eraseSticker,
        eraseStickyNote,
        eraseLink,
        eraseStamp,
        eraseSignature
    ) {
        val sec = secondaryVm ?: return@LaunchedEffect
        if (splitDoc == null) return@LaunchedEffect
        val other = if (activeSplitPane == 1) editorViewModel else sec
        other.syncToolStateFrom(activeVm)
    }

    // Isolated per-tool palettes parsed from SettingsRepository (§10.1)
    val penCustomColors = remember(settings.penPaletteCsv, settings.penPaletteCustomized, settings.defaultPenColor) {
        SettingsRepository.resolvePenQuickPalette(settings)
    }
    val hlCustomColors = remember(settings.highlighterPaletteCsv, settings.highlighterPaletteCustomized, settings.hlColorArgb) {
        SettingsRepository.resolveHighlighterQuickPalette(settings)
    }
    val laserCustomColors = remember(settings.laserPaletteCsv) {
        SettingsRepository.resolveLaserQuickPalette(settings)
    }
    val textCustomColors = remember(settings.textColorPaletteCsv) { SettingsRepository.parseColorCsv(settings.textColorPaletteCsv) }
    val textHighlightCustomColors = remember(settings.textHighlightPaletteCsv) { SettingsRepository.parseColorCsv(settings.textHighlightPaletteCsv) }
    val textBgCustomColors = remember(settings.textBgPaletteCsv) { SettingsRepository.parseColorCsv(settings.textBgPaletteCsv) }
    val textBorderCustomColors = remember(settings.textBorderPaletteCsv) { SettingsRepository.parseColorCsv(settings.textBorderPaletteCsv) }
    val shapeStrokeCustomColors = remember(settings.shapeStrokePaletteCsv) { SettingsRepository.parseColorCsv(settings.shapeStrokePaletteCsv) }
    val shapeFillCustomColors = remember(settings.shapeFillPaletteCsv) { SettingsRepository.parseColorCsv(settings.shapeFillPaletteCsv) }
    val insertIconCustomColors = remember(settings.insertIconPaletteCsv) { SettingsRepository.parseColorCsv(settings.insertIconPaletteCsv) }
    val pageCustomColors = remember(settings.pageColorPaletteCsv) { SettingsRepository.parseColorCsv(settings.pageColorPaletteCsv) }

    // Fullscreen & Presentation states
    var isFullscreen by remember { mutableStateOf(settings.editorFullscreen) }
    LaunchedEffect(settings.editorFullscreen) {
        isFullscreen = settings.editorFullscreen
    }
    var presentationEditingEnabled by remember { mutableStateOf(true) }
    val immersiveActive = isFullscreen || presentationMode
    val statusBarMod = if (immersiveActive) Modifier else Modifier.statusBarsPadding()
    val navBarMod = if (immersiveActive) Modifier else Modifier.navigationBarsPadding()

    DisposableEffect(immersiveActive) {
        (activity as? MainActivity)?.setImmersiveFullscreen(immersiveActive)
        onDispose {
            (activity as? MainActivity)?.setImmersiveFullscreen(false)
        }
    }

    var pendingSaveAsFallback by remember { mutableStateOf<SaveResult.NeedsSaveAsFallback?>(null) }
    var hasAllFilesAccess by remember {
        mutableStateOf(com.example.pdf.PdfDocumentEngine.hasManageAllFilesPermission())
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, secondaryVm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                editorViewModel.onAppBackgrounded()
                secondaryVm?.onAppBackgrounded()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                val granted = com.example.pdf.PdfDocumentEngine.hasManageAllFilesPermission()
                val wasMissing = !hasAllFilesAccess
                hasAllFilesAccess = granted
                if (granted && wasMissing && pendingSaveAsFallback != null) {
                    pendingSaveAsFallback = null
                    activeVm.saveDocument()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(orientationLocked) {
        if (orientationLocked) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(editorMessage) {
        editorMessage?.let {
            snackbarHostState.showSnackbar(it)
            activeVm.clearEditorMessage()
        }
    }

    // Save As Copy + Export SAF Launchers (§3 & §5)
    val saveAsPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let { activeVm.saveCopyToUri(it) }
    }
    val saveAsImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        uri?.let { activeVm.saveCopyToUri(it) }
    }
    fun launchSaveAsCopy() {
        val current = doc
        val isImage = current?.mimeType?.startsWith("image/", ignoreCase = true) == true
        val origName = current?.name?.takeIf { it.isNotBlank() } ?: if (isImage) "SLATE_image.png" else "SLATE_note.pdf"
        if (isImage) {
            val dot = origName.lastIndexOf('.')
            val copyName = if (dot > 0) "${origName.substring(0, dot)}_copy${origName.substring(dot)}" else "${origName}_copy.png"
            saveAsImageLauncher.launch(copyName)
        } else {
            val baseName = origName.removeSuffix(".pdf")
            saveAsPdfLauncher.launch("${baseName}_copy.pdf")
        }
    }
    val exportFlattenedLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let { activeVm.exportFlattenedPdfCopy(it) }
    }

    var pendingExportParams by remember { mutableStateOf<PendingExportReq?>(null) }
    val exportPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val p = pendingExportParams
        if (uri != null && p != null) {
            activeVm.exportToSafUri(uri, "PDF", p.includeAnnotations, p.uniformPageWidth)
        }
        pendingExportParams = null
    }
    val exportDocxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    ) { uri ->
        val p = pendingExportParams
        if (uri != null && p != null) {
            activeVm.exportToSafUri(uri, "DOCX", p.includeAnnotations, p.uniformPageWidth)
        }
        pendingExportParams = null
    }
    val exportPptxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.presentationml.presentation")
    ) { uri ->
        val p = pendingExportParams
        if (uri != null && p != null) {
            activeVm.exportToSafUri(uri, "PPTX", p.includeAnnotations, p.uniformPageWidth)
        }
        pendingExportParams = null
    }
    val exportSinglePngLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val p = pendingExportParams
        if (uri != null && p != null) {
            activeVm.exportToSafUri(uri, "PNG", p.includeAnnotations, p.uniformPageWidth)
        }
        pendingExportParams = null
    }
    val exportPngTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        val p = pendingExportParams
        if (treeUri != null && p != null) {
            activeVm.exportPngsToSafTree(treeUri, p.cleanName, p.includeAnnotations)
        }
        pendingExportParams = null
    }

    val grantFileWriteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { activeVm.rebindOriginUriAndOverwrite(it) }
    }
    val grantFolderTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        treeUri?.let { activeVm.linkFolderTreeAndOverwrite(it) }
    }
    val mediaWriteRequestLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            doc?.originUri?.let { raw ->
                runCatching { Uri.parse(raw) }.getOrNull()?.let { uri ->
                    activeVm.rebindOriginUriAndOverwrite(uri)
                }
            }
        }
    }

    LaunchedEffect(saveEvent) {
        when (val ev = saveEvent) {
            is SaveResult.Success -> {
                activeVm.clearSaveEvent()
                snackbarHostState.showSnackbar(
                    if (ev.replacedOriginalUri) s.savedToOriginalFile else s.saveSuccessInternal
                )
            }
            is SaveResult.NeedsSaveAsFallback -> {
                pendingSaveAsFallback = ev
                activeVm.clearSaveEvent()
            }
            is SaveResult.Error -> {
                activeVm.clearSaveEvent()
                val res = snackbarHostState.showSnackbar(
                    message = "${s.saveFailedPrefix}${ev.message}",
                    actionLabel = s.saveAsCopy
                )
                if (res == SnackbarResult.ActionPerformed) {
                    launchSaveAsCopy()
                }
            }
            is SaveResult.ConflictDetected,
            is SaveResult.NeedsFormatAwareChoice -> {
                activeVm.clearSaveEvent()
            }
            null -> Unit
        }
    }

    fun startOverlayAndGoHome() {
        OverlayDrawService.startOverlay(context)
        scope.launch {
            kotlinx.coroutines.delay(160)
            runCatching {
                val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(homeIntent)
            }
        }
    }
    val overlayPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        scope.launch {
            var granted = Settings.canDrawOverlays(context)
            var tries = 0
            while (!granted && tries < 6) {
                kotlinx.coroutines.delay(100)
                granted = Settings.canDrawOverlays(context)
                tries++
            }
            if (granted) {
                startOverlayAndGoHome()
            } else {
                snackbarHostState.showSnackbar("Allow Display Over Other Apps permission in Settings.")
            }
        }
    }
    fun launchDesktopOverlay() {
        if (Settings.canDrawOverlays(context)) {
            startOverlayAndGoHome()
        } else {
            val permIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            runCatching { overlayPermissionLauncher.launch(permIntent) }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Allow Display Over Other Apps permission in Settings.") }
            }
        }
    }

    var pendingVoiceCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var voiceSessionActive by remember { mutableStateOf(false) }
    var voiceListeningActive by remember { mutableStateOf(false) }
    var voicePaused by remember { mutableStateOf(false) }
    var voiceRms by remember { mutableFloatStateOf(0f) }
    var voicePartialText by remember { mutableStateOf("") }
    var voiceErrorText by remember { mutableStateOf<String?>(null) }
    var voiceLangMode by remember { mutableStateOf("BN_EN") } // BN, EN, BN_EN
    var activeSpeechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var voiceRestartJob by remember { mutableStateOf<Job?>(null) }
    var lastCommittedPhrase by remember { mutableStateOf("") }
    var lastCommittedAtMs by remember { mutableLongStateOf(0L) }

    fun commitSpokenPhrase(raw: String) {
        val clean = raw.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        if (clean.equals(lastCommittedPhrase, ignoreCase = false) && (now - lastCommittedAtMs) < 900L) {
            return
        }
        lastCommittedPhrase = clean
        lastCommittedAtMs = now
        pendingVoiceCallback?.invoke(clean)
    }

    val voiceFallbackLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) commitSpokenPhrase(spoken)
        voiceSessionActive = false
        voiceListeningActive = false
        voicePaused = false
        voiceRms = 0f
        pendingVoiceCallback = null
    }

    fun resolveVoiceLocaleTag(): String = when (voiceLangMode) {
        "BN" -> "bn-BD"
        "EN" -> "en-US"
        else -> "bn-BD"
    }

    fun applyBilingualVoiceExtras(intent: Intent, langTag: String) {
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 6000L)
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 15000L)
        if (voiceLangMode == "BN_EN") {
            intent.putExtra(RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES, arrayListOf("bn-BD", "en-US"))
            intent.putExtra("android.speech.extra.ENABLE_LANGUAGE_DETECTION", true)
            intent.putExtra("android.speech.extra.ENABLE_LANGUAGE_SWITCH", "high_precision")
        }
    }

    fun destroyActiveRecognizerOnly() {
        voiceRestartJob?.cancel()
        voiceRestartJob = null
        val prev = activeSpeechRecognizer
        activeSpeechRecognizer = null
        if (prev != null) {
            runCatching { prev.cancel() }
            runCatching { prev.destroy() }
        }
    }

    fun stopContinuousVoice() {
        voiceSessionActive = false
        voiceListeningActive = false
        voicePaused = false
        voiceRms = 0f
        voicePartialText = ""
        voiceErrorText = null
        destroyActiveRecognizerOnly()
        pendingVoiceCallback = null
    }

    fun pauseContinuousVoice() {
        if (!voiceSessionActive && !voiceListeningActive) return
        voicePaused = true
        voiceListeningActive = false
        voiceRms = 0f
        val partialSnap = voicePartialText.trim()
        if (partialSnap.isNotBlank()) commitSpokenPhrase(partialSnap)
        voicePartialText = ""
        destroyActiveRecognizerOnly()
    }

    fun startContinuousVoiceInternal() {
        val langTag = resolveVoiceLocaleTag()
        voiceErrorText = null
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                applyBilingualVoiceExtras(this, langTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, s.voiceTyping)
            }
            runCatching { voiceFallbackLauncher.launch(intent) }.onFailure {
                stopContinuousVoice()
                voiceErrorText = "Speech recognizer unavailable on device"
            }
            return
        }
        destroyActiveRecognizerOnly()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        activeSpeechRecognizer = recognizer
        voiceSessionActive = true
        voicePaused = false
        voicePartialText = ""
        voiceErrorText = null
        voiceListeningActive = true

        fun scheduleReArm(delayMs: Long) {
            voiceRestartJob?.cancel()
            voiceRestartJob = scope.launch {
                delay(delayMs)
                if (voiceSessionActive && !voicePaused && pendingVoiceCallback != null) {
                    startContinuousVoiceInternal()
                }
            }
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (activeSpeechRecognizer === recognizer) {
                    voiceErrorText = null
                }
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                if (activeSpeechRecognizer === recognizer && voiceListeningActive) {
                    voiceRms = ((rmsdB + 2f) / 10f).coerceIn(0f, 1f)
                }
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                if (activeSpeechRecognizer !== recognizer) return
                val partialSnap = voicePartialText.trim()
                if (partialSnap.isNotBlank()) {
                    commitSpokenPhrase(partialSnap)
                }
                voicePartialText = ""
                voiceRms = 0f
                runCatching { recognizer.destroy() }
                if (activeSpeechRecognizer === recognizer) activeSpeechRecognizer = null

                val transientPauseError = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                    error == SpeechRecognizer.ERROR_CLIENT

                if (transientPauseError && voiceSessionActive && !voicePaused && pendingVoiceCallback != null) {
                    // Temporary pause or silence must NOT stop dictation: seamlessly re-arm
                    val retryDelay = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 360L else 220L
                    scheduleReArm(retryDelay)
                    return
                }

                voiceListeningActive = false
                if (voiceSessionActive && pendingVoiceCallback != null) {
                    voicePaused = true
                } else {
                    voiceSessionActive = false
                }
                voiceErrorText = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording interrupted — tap Resume"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network unavailable — tap Resume"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission required"
                    SpeechRecognizer.ERROR_NO_MATCH -> null
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
                    else -> "Voice paused ($error) — tap Resume"
                }
            }
            override fun onResults(results: Bundle?) {
                if (activeSpeechRecognizer !== recognizer) return
                val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                val bestSpoken = if (candidates.isEmpty()) {
                    ""
                } else if (scores != null && scores.size == candidates.size) {
                    var bestIdx = 0
                    var bestScore = scores[0]
                    for (idx in 1 until candidates.size) {
                        if (scores[idx] > bestScore) {
                            bestScore = scores[idx]
                            bestIdx = idx
                        }
                    }
                    candidates[bestIdx]
                } else {
                    candidates.first()
                }
                val committed = bestSpoken.ifBlank { voicePartialText.trim() }
                if (committed.isNotBlank()) {
                    commitSpokenPhrase(committed)
                }
                voicePartialText = ""
                voiceRms = 0f
                voiceErrorText = null
                runCatching { recognizer.destroy() }
                if (activeSpeechRecognizer === recognizer) activeSpeechRecognizer = null

                if (voiceSessionActive && !voicePaused && pendingVoiceCallback != null) {
                    scheduleReArm(150L)
                } else {
                    voiceListeningActive = false
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                if (activeSpeechRecognizer !== recognizer) return
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) voicePartialText = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            applyBilingualVoiceExtras(this, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        runCatching { recognizer.startListening(intent) }.onFailure {
            voiceListeningActive = false
            voicePaused = true
            voiceRms = 0f
            destroyActiveRecognizerOnly()
            voiceErrorText = "Speech recognizer unavailable — tap Resume"
        }
    }

    fun resumeContinuousVoice() {
        if (pendingVoiceCallback == null) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startContinuousVoiceInternal()
        }
    }

    val voicePermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && pendingVoiceCallback != null) {
            startContinuousVoiceInternal()
        } else {
            stopContinuousVoice()
            if (!granted) voiceErrorText = "Microphone permission required"
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            stopContinuousVoice()
        }
    }
    fun requestBanglaVoice(cb: (String) -> Unit) {
        if (voiceListeningActive) {
            pauseContinuousVoice()
            return
        }
        if (voicePaused && pendingVoiceCallback != null) {
            pendingVoiceCallback = cb
            resumeContinuousVoice()
            return
        }
        pendingVoiceCallback = cb
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startContinuousVoiceInternal()
        } else {
            voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Image Placement with Aspect-Ratio Preservation (§12.2) + Universal CamScanner Flow 3
    var pendingTapCoords by remember { mutableStateOf(0.5f to 0.5f) }
    // Page the insert tap actually landed on. Inserts must land there even if
    // the current page changes while a picker/dialog is open.
    var pendingTapPageIndex by remember { mutableIntStateOf(0) }
    var pendingInsertAnchor by remember { mutableStateOf(0.5f to 0.5f) }
    var pendingInsertPageIndex by remember { mutableIntStateOf(0) }
    var pendingInsertScanFiles by remember { mutableStateOf<List<File>?>(null) }
    var showCameraPhotoCapture by remember { mutableStateOf(false) }
    fun insertAspectPreservedImage(
        imageFile: File,
        imgW: Int,
        imgH: Int,
        centerNorm: Pair<Float, Float> = pendingTapCoords,
        targetPageIndex: Int = pendingTapPageIndex
    ) {
        val (nx, ny) = centerNorm
        val pageAspect = pageAspectRatios.getOrNull(targetPageIndex) ?: 0.707f
        val safeW = imgW.coerceAtLeast(1).toFloat()
        val safeH = imgH.coerceAtLeast(1).toFloat()
        val normW = 0.28f
        val normH = (normW * (safeH / safeW) * pageAspect).coerceIn(0.06f, 0.70f)
        val left = (nx - normW / 2f).coerceIn(0f, (1f - normW).coerceAtLeast(0f))
        val top = (ny - normH / 2f).coerceIn(0f, (1f - normH).coerceAtLeast(0f))
        val right = (left + normW).coerceAtMost(1f)
        val bottom = (top + normH).coerceAtMost(1f)
        activeVm.addAndSelectAnnotation(
            PageAnnotation(
                id = UUID.randomUUID().toString(),
                pageIndex = targetPageIndex,
                type = AnnotationType.IMAGE,
                colorArgb = activeColor,
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                mediaPath = imageFile.absolutePath
            )
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) {
            val anchorSnap = pendingTapCoords
            val anchorPageSnap = pendingTapPageIndex
            scope.launch {
                val tempFiles = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        val tmp = File(context.cacheDir, "pick_${UUID.randomUUID()}.jpg")
                        val copied = runCatching {
                            context.contentResolver.openInputStream(uri)?.use { inp ->
                                FileOutputStream(tmp).use { o -> inp.copyTo(o) }
                            } != null
                        }.getOrDefault(false)
                        if (copied) tmp else {
                            tmp.delete()
                            null
                        }
                    }
                }
                if (tempFiles.isNotEmpty()) {
                    pendingInsertAnchor = anchorSnap
                    pendingInsertPageIndex = anchorPageSnap
                    pendingInsertScanFiles = tempFiles
                }
            }
        }
    }

    // Modal, Popup & Canvas Selection States
    var showThumbnailSidebar by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showTreasureBox by remember { mutableStateOf(false) }
    var showMainMenu by remember { mutableStateOf(false) }
    var openPopup by remember { mutableStateOf(EditorPopupType.NONE) }
    var isWritingActive by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var topTabsRevealed by remember { mutableStateOf(false) }
    var readingModeOverlayVisible by remember(readOnly) { mutableStateOf(readOnly) }

    LaunchedEffect(topTabsRevealed, settings.topTabsBarMode) {
        if (settings.topTabsBarMode == TopTabsBarMode.AUTO_HIDE_PULL_DOWN && topTabsRevealed) {
            delay(3600L)
            topTabsRevealed = false
        }
    }
    LaunchedEffect(readOnly, readingModeOverlayVisible) {
        if (readOnly && readingModeOverlayVisible) {
            delay(3000L)
            readingModeOverlayVisible = false
        }
    }
    LaunchedEffect(readOnly) {
        if (readOnly) {
            openPopup = EditorPopupType.NONE
            showMainMenu = false
            showTreasureBox = false
            showMoreMenu = false
            showThumbnailSidebar = false
            topTabsRevealed = false
        }
    }

    // Selection bounds + viewport tracking (declared ahead of recording snapshot for Zoom-Follow)
    var currentSelectionBounds by remember { mutableStateOf<Rect?>(null) }
    var canvasRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var currentPageCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var floatingBarSize by remember { mutableStateOf(IntSize.Zero) }

    // Per-pane Zoom & Pan state
    var leftZoomScale by remember { mutableFloatStateOf(1f) }
    var leftPanOffset by remember { mutableStateOf(Offset.Zero) }
    var rightZoomScale by remember { mutableFloatStateOf(1f) }
    var rightPanOffset by remember { mutableStateOf(Offset.Zero) }

    val activeZoomScale = if (splitDoc != null && activeSplitPane == 1) rightZoomScale else leftZoomScale
    fun resetActiveZoom() {
        if (splitDoc != null && activeSplitPane == 1) {
            rightZoomScale = 1f
            rightPanOffset = Offset.Zero
        } else {
            leftZoomScale = 1f
            leftPanOffset = Offset.Zero
        }
    }

    // Class & Canvas Video Recording State
    var showRecordingSetupDialog by remember { mutableStateOf(false) }
    var showSenderModeDialog by remember { mutableStateOf(false) }
    var showRecordingsLibraryDialog by remember { mutableStateOf(false) }
    var isClassRecording by remember { mutableStateOf(false) }
    var isClassRecordingPaused by remember { mutableStateOf(false) }
    var isRecordingMicMuted by remember { mutableStateOf(false) }
    var recordingMicLevelNorm by remember { mutableFloatStateOf(0f) }
    var recordingCountdownSec by remember { mutableIntStateOf(0) }
    var recordingElapsedSec by remember { mutableLongStateOf(0L) }
    var pendingRecordingConfig by remember { mutableStateOf(RecordingConfig()) }
    var activeLiveRecordingStroke by remember { mutableStateOf<Pair<Int, PageAnnotation>?>(null) }
    var activeLiveRecordingPane by remember { mutableIntStateOf(0) }
    var activeRecordingLaserStrokes by remember { mutableStateOf<List<RecordingLaserStroke>>(emptyList()) }
    var recordingSpotlightShadeFrac by remember { mutableStateOf<Float?>(null) }
    var finishedRecordingPrompt by remember { mutableStateOf<ClassRecordingOutput.Success?>(null) }
    var recordingCountdownJob by remember { mutableStateOf<Job?>(null) }
    var cleanRecordModeActive by remember { mutableStateOf(false) }
    var showTeleprompterOverlay by remember { mutableStateOf(false) }
    var livePipVisible by remember { mutableStateOf(true) }
    var livePipCorner by remember { mutableStateOf(PipCorner.BOTTOM_RIGHT) }
    var liveMicGain by remember { mutableFloatStateOf(1.0f) }
    var showGainStrip by remember { mutableStateOf(false) }
    var recDockCollapsed by remember { mutableStateOf(false) }
    var recDockOffsetX by remember { mutableFloatStateOf(0f) }
    var recDockOffsetY by remember { mutableFloatStateOf(0f) }
    var teleprompterOffsetX by remember { mutableFloatStateOf(0f) }
    var teleprompterOffsetY by remember { mutableFloatStateOf(0f) }
    var showCustomChapterDialog by remember { mutableStateOf(false) }
    var customChapterInput by remember { mutableStateOf("") }

    val classRecorder = remember(editorViewModel) { CanvasClassRecorder(context, editorViewModel.renderCache) }
    val localFacecam = remember { LocalFacecamCapturer(context) }
    val remoteCamReceiver = remember { RemoteCamMicReceiver() }
    val remoteRttMs by remoteCamReceiver.measuredRttMs.collectAsStateWithLifecycle()
    val remoteConnected by remoteCamReceiver.isConnected.collectAsStateWithLifecycle()
    val remoteRecommendedSync by remoteCamReceiver.recommendedSyncOffsetMs.collectAsStateWithLifecycle()

    LaunchedEffect(isClassRecording, remoteConnected, remoteRecommendedSync) {
        if (isClassRecording && remoteConnected && pendingRecordingConfig.syncOffsetMs == 0L) {
            classRecorder.setSyncOffsetMs(remoteRecommendedSync)
        }
    }

    val splitSecondSnapshot = if (splitDoc != null && secondaryVm != null) {
        collectSplitPaneSnapshot(
            vm = secondaryVm,
            liveStroke = if (activeLiveRecordingPane == 1) activeLiveRecordingStroke else null
        )
    } else null
    val primaryDocRec by editorViewModel.document.collectAsStateWithLifecycle()
    val primaryAnnsRec by editorViewModel.annotations.collectAsStateWithLifecycle()
    val primaryPageIdxRec by editorViewModel.currentPageIndex.collectAsStateWithLifecycle()
    val primaryPageCountRec by editorViewModel.pageCount.collectAsStateWithLifecycle()
    val primaryExplicitJumpTickRec by editorViewModel.explicitJumpTick.collectAsStateWithLifecycle()
    val primaryBgsRec by editorViewModel.pageBackgrounds.collectAsStateWithLifecycle()
    val primaryNightRec by editorViewModel.nightMode.collectAsStateWithLifecycle()
    val primaryRatiosRec by editorViewModel.pageAspectRatios.collectAsStateWithLifecycle()
    val primaryCleanRec by editorViewModel.cleanRenderFile.collectAsStateWithLifecycle()
    var activeRecordingPageIndex by remember { mutableIntStateOf(0) }
    var presentationDismissSubmenuTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(primaryExplicitJumpTickRec, primaryPageIdxRec) {
        activeRecordingPageIndex = primaryPageIdxRec
    }
    val recRootW = (canvasRootCoords?.size?.width?.toFloat() ?: 1080f).coerceAtLeast(100f)
    val recRootH = (canvasRootCoords?.size?.height?.toFloat() ?: 1920f).coerceAtLeast(100f)
    val latestRecordingSnapshot by rememberUpdatedState(
        primaryDocRec?.let { d ->
            val src = primaryCleanRec?.takeIf { it.exists() } ?: File(primaryWorkPath ?: d.filePath)
            val pIdx = activeRecordingPageIndex.coerceIn(0, (primaryPageCountRec - 1).coerceAtLeast(0))
            ClassCanvasSnapshot(
                docFile = src,
                pageIndex = pIdx,
                annotations = primaryAnnsRec,
                pageBackground = primaryBgsRec[pIdx],
                nightMode = primaryNightRec,
                pageAspectRatio = primaryRatiosRec.getOrNull(pIdx) ?: 0.707f,
                activeStroke = if (activeLiveRecordingPane == 0) activeLiveRecordingStroke?.takeIf { it.first == pIdx }?.second else null,
                splitSecondPane = splitSecondSnapshot,
                zoomScale = leftZoomScale,
                panNormX = (leftPanOffset.x / recRootW).coerceIn(-1.5f, 1.5f),
                panNormY = (leftPanOffset.y / recRootH).coerceIn(-1.5f, 1.5f),
                laserStrokes = activeRecordingLaserStrokes,
                laserColorArgb = laserColorArgb,
                laserWidth = laserWidth,
                laserPointOnly = laserPointOnly,
                laserBlink = laserBlink,
                spotlightShadeFrac = recordingSpotlightShadeFrac
            )
        }
    )

    fun startRecorderNow(cfg: RecordingConfig) {
        if (isClassRecording || recordingCountdownJob?.isActive == true) return
        pendingRecordingConfig = cfg
        recordingCountdownJob = scope.launch {
            try {
                if (cfg.countdownSec > 0) {
                    for (c in cfg.countdownSec downTo 1) {
                        recordingCountdownSec = c
                        delay(1000L)
                    }
                    recordingCountdownSec = 0
                }

                if (cfg.facecamSource == FacecamSourceOption.FRONT ||
                    cfg.facecamSource == FacecamSourceOption.BACK ||
                    cfg.facecamSource == FacecamSourceOption.USB_EXTERNAL
                ) {
                    localFacecam.start(lifecycleOwner, cfg.facecamSource) { errMsg ->
                        scope.launch { snackbarHostState.showSnackbar(errMsg) }
                    }
                }
                if ((cfg.facecamSource == FacecamSourceOption.REMOTE_DEVICE ||
                        cfg.audioSource == RecordingAudioSourceOption.REMOTE_DEVICE_MIC) &&
                    cfg.remoteHostIp.isNotBlank() && !remoteCamReceiver.isConnected.value
                ) {
                    remoteCamReceiver.connect(cfg.remoteHostIp, SLATE_REMOTE_AV_PORT)
                }

                val pipProvider: (() -> Bitmap?)? = when (cfg.facecamSource) {
                    FacecamSourceOption.NONE -> null
                    FacecamSourceOption.REMOTE_DEVICE -> ({ remoteCamReceiver.getLatestBitmapUnsafe() })
                    else -> ({ localFacecam.getLatestBitmapUnsafe() })
                }

                val started = classRecorder.startWithConfig(
                    config = cfg,
                    docName = doc?.name ?: "SLATE_Class",
                    snapshotProvider = { latestRecordingSnapshot },
                    pipBitmapProvider = pipProvider,
                    remoteReceiver = remoteCamReceiver
                )
                if (started) {
                    recordingElapsedSec = 0L
                    isClassRecordingPaused = false
                    isRecordingMicMuted = false
                    cleanRecordModeActive = cfg.cleanRecordHideUi
                    showTeleprompterOverlay = cfg.teleprompterEnabled && cfg.teleprompterText.isNotBlank()
                    livePipVisible = true
                    livePipCorner = cfg.pipCorner
                    liveMicGain = cfg.initialMicGain.coerceIn(0.5f, 2.0f)
                    showGainStrip = false
                    recDockCollapsed = false
                    recDockOffsetX = 0f
                    recDockOffsetY = 0f
                    teleprompterOffsetX = 0f
                    teleprompterOffsetY = 0f
                    isClassRecording = true
                } else {
                    localFacecam.stop()
                    snackbarHostState.showSnackbar("Unable to start class recording")
                }
            } finally {
                recordingCountdownSec = 0
                recordingCountdownJob = null
            }
        }
    }

    val recordPermsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        var cfg = pendingRecordingConfig
        if (cfg.withAudio && cfg.audioSource != RecordingAudioSourceOption.REMOTE_DEVICE_MIC &&
            grants[Manifest.permission.RECORD_AUDIO] != true
        ) {
            cfg = cfg.copy(audioSource = RecordingAudioSourceOption.NONE)
        }
        val needsCam = cfg.facecamSource == FacecamSourceOption.FRONT ||
            cfg.facecamSource == FacecamSourceOption.BACK ||
            cfg.facecamSource == FacecamSourceOption.USB_EXTERNAL
        if (needsCam && grants[Manifest.permission.CAMERA] != true) {
            cfg = cfg.copy(facecamSource = FacecamSourceOption.NONE)
        }
        startRecorderNow(cfg)
    }

    fun startClassRecordingWithPermission(cfg: RecordingConfig) {
        pendingRecordingConfig = cfg
        val missing = mutableListOf<String>()
        val needsMic = cfg.audioSource == RecordingAudioSourceOption.INTERNAL_MIC ||
            cfg.audioSource == RecordingAudioSourceOption.USB_WIRED_MIC
        val needsCam = cfg.facecamSource == FacecamSourceOption.FRONT ||
            cfg.facecamSource == FacecamSourceOption.BACK ||
            cfg.facecamSource == FacecamSourceOption.USB_EXTERNAL
        if (needsMic && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.RECORD_AUDIO)
        }
        if (needsCam && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.CAMERA)
        }
        if (missing.isNotEmpty()) {
            recordPermsLauncher.launch(missing.toTypedArray())
        } else {
            startRecorderNow(cfg)
        }
    }

    fun stopAndSaveClassRecording() {
        val docName = doc?.name ?: "SLATE_Class"
        isClassRecording = false
        isClassRecordingPaused = false
        isRecordingMicMuted = false
        cleanRecordModeActive = false
        showTeleprompterOverlay = false
        showGainStrip = false
        showCustomChapterDialog = false
        recordingMicLevelNorm = 0f
        activeLiveRecordingStroke = null
        activeRecordingLaserStrokes = emptyList()
        localFacecam.stop()
        scope.launch {
            when (val out = classRecorder.stopAndSave(docName)) {
                is ClassRecordingOutput.Success -> {
                    finishedRecordingPrompt = out
                }
                is ClassRecordingOutput.Error -> {
                    snackbarHostState.showSnackbar(out.message)
                }
            }
        }
    }

    suspend fun captureAndSaveAnnotatedPageSnapshot() {
        val snap = latestRecordingSnapshot
        if (snap == null) {
            snackbarHostState.showSnackbar("No active page to capture")
            return
        }
        val savedName = withContext(Dispatchers.IO) {
            runCatching {
                val targetW = 1920
                val ratio = snap.pageAspectRatio.coerceIn(0.4f, 2.2f)
                val targetH = (targetW / ratio).roundToInt().coerceIn(720, 3200)
                val baseBmp = editorViewModel.renderCache.renderPage(snap.docFile, snap.pageIndex, targetW, snap.nightMode)
                val outBmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(outBmp)
                canvas.drawColor(if (snap.nightMode) 0xFF121212.toInt() else android.graphics.Color.WHITE)
                if (baseBmp != null && !baseBmp.isRecycled) {
                    canvas.drawBitmap(baseBmp, null, android.graphics.RectF(0f, 0f, targetW.toFloat(), targetH.toFloat()), null)
                }
                val bg = snap.pageBackground
                if (bg != null && bg.kind != PageBackgroundKind.NONE) {
                    PdfDocumentEngine.drawBackgroundSpecOnCanvas(context, canvas, targetW.toFloat(), targetH.toFloat(), bg, snap.nightMode)
                }
                val pageAnns = snap.annotations.filter { it.pageIndex == snap.pageIndex } +
                    listOfNotNull(snap.activeStroke?.takeIf { it.pageIndex == snap.pageIndex })
                if (pageAnns.isNotEmpty()) {
                    PdfDocumentEngine.drawAnnotationsOnAndroidCanvas(context, canvas, targetW.toFloat(), targetH.toFloat(), pageAnns, snap.nightMode)
                }
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val fileName = "Slate_Snap_P${snap.pageIndex + 1}_$stamp.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val cv = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SLATE")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
                    if (uri != null) {
                        resolver.openOutputStream(uri)?.use { out ->
                            outBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                        cv.clear()
                        cv.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, cv, null, null)
                    }
                } else {
                    val picDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "SLATE").apply { mkdirs() }
                    FileOutputStream(File(picDir, fileName)).use { out ->
                        outBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
                outBmp.recycle()
                fileName
            }.getOrNull()
        }
        if (savedName != null) {
            snackbarHostState.showSnackbar("${s.recSnapshotSavedMsg}: $savedName")
        } else {
            snackbarHostState.showSnackbar("Failed to save snapshot")
        }
    }

    LaunchedEffect(isClassRecording, isClassRecordingPaused) {
        var tick = 0
        while (isClassRecording) {
            delay(100L)
            recordingMicLevelNorm = classRecorder.currentMicLevelNorm
            tick++
            if (tick >= 10) {
                tick = 0
                if (!isClassRecordingPaused) {
                    recordingElapsedSec += 1L
                }
            }
        }
    }

    DisposableEffect(editorViewModel) {
        onDispose {
            recordingCountdownJob?.cancel()
            recordingCountdownJob = null
            recordingCountdownSec = 0
            if (isClassRecording) {
                classRecorder.cancelDiscard()
            }
            localFacecam.stop()
            remoteCamReceiver.disconnect()
        }
    }

    var showColorPicker by remember { mutableStateOf(false) }
    var showImageSourceDialog by remember { mutableStateOf(false) }
    var showSignaturePicker by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var stampStickerMode by remember { mutableStateOf<Boolean?>(null) }
    var editingTextBox by remember { mutableStateOf<Triple<Float, Float, PageAnnotation?>?>(null) }
    var editingShapeGeometry by remember { mutableStateOf<PageAnnotation?>(null) }
    var editingStickyNote by remember { mutableStateOf<Triple<Float, Float, PageAnnotation?>?>(null) }
    var editingLink by remember { mutableStateOf<Triple<Float, Float, PageAnnotation?>?>(null) }
    var editingVoiceNote by remember { mutableStateOf<Triple<Float, Float, PageAnnotation?>?>(null) }
    var editingTextBoxPage by remember { mutableIntStateOf(0) }
    var editingStickyNotePage by remember { mutableIntStateOf(0) }
    var editingLinkPage by remember { mutableIntStateOf(0) }
    var editingVoiceNotePage by remember { mutableIntStateOf(0) }
    var activePlayingVoiceAnn by remember { mutableStateOf<PageAnnotation?>(null) }
    var croppingImageAnn by remember { mutableStateOf<PageAnnotation?>(null) }
    var showMergeDialogAt by remember { mutableStateOf<Int?>(null) }
    var showPageLayoutDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showVersionsDialog by remember { mutableStateOf(false) }
    var showBookmarksTocDialog by remember { mutableStateOf(false) }
    var showGoToPageDialog by remember { mutableStateOf(false) }
    var showAudioNotesDialog by remember { mutableStateOf(false) }
    var showStudySummaryDialog by remember { mutableStateOf(false) }
    var showPagePropertiesDialog by remember { mutableStateOf(false) }
    var showFormFieldsDialog by remember { mutableStateOf(false) }
    var showStudyHelperDialog by remember { mutableStateOf(false) }
    var studyHelperConsent by remember { mutableStateOf(false) }
    var audioNoteRecorder by remember { mutableStateOf<NoiseCancelledVoiceRecorder?>(null) }
    var audioNoteFile by remember { mutableStateOf<File?>(null) }
    var audioNoteStartMs by remember { mutableLongStateOf(0L) }
    var isRecordingAudioNote by remember { mutableStateOf(false) }
    var playingAudioNoteId by remember { mutableStateOf<String?>(null) }
    var audioNotePlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }

    fun stopAudioNotePlayback() {
        runCatching { audioNotePlayer?.stop() }
        runCatching { audioNotePlayer?.release() }
        audioNotePlayer = null
        playingAudioNoteId = null
    }
    fun startAudioNoteRecording() {
        val dir = mainViewModel.repository.audioDir
        val target = File(dir, "audionote_${UUID.randomUUID()}.m4a")
        runCatching {
            if (!dir.exists()) dir.mkdirs()
            val recorder = NoiseCancelledVoiceRecorder(context)
            if (recorder.start(target)) {
                audioNoteRecorder = recorder
                audioNoteFile = target
                audioNoteStartMs = System.currentTimeMillis()
                isRecordingAudioNote = true
            } else {
                runCatching { target.delete() }
                scope.launch { snackbarHostState.showSnackbar("Microphone unavailable") }
            }
        }.onFailure {
            runCatching { target.delete() }
            scope.launch { snackbarHostState.showSnackbar("Microphone unavailable") }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            // Leaving the editor mid-record/playback must not leak the
            // recorder (mic stays hot) or the player.
            runCatching { audioNoteRecorder?.stop() }
            audioNoteRecorder = null
            if (isRecordingAudioNote) {
                isRecordingAudioNote = false
                audioNoteFile?.delete()
                audioNoteFile = null
            }
            stopAudioNotePlayback()
        }
    }
    val audioNotePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startAudioNoteRecording()
        else scope.launch { snackbarHostState.showSnackbar("Microphone permission required") }
    }
    var showSplitPickerDialog by remember { mutableStateOf(false) }
    var showClearMenuConfirm by remember { mutableStateOf<Boolean?>(null) }
    var styleInspectorSelectionKey by remember { mutableStateOf<Set<String>?>(null) }
    var editingObjectsModal by remember { mutableStateOf<List<PageAnnotation>?>(null) }
    var readingStickyNote by remember { mutableStateOf<PageAnnotation?>(null) }
    var previewingLink by remember { mutableStateOf<PageAnnotation?>(null) }

    // Interactive Whiteboard States
    var sidebarOnRight by remember { mutableStateOf(false) }
    var pendingExitAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var toolSpotlight by remember { mutableStateOf(false) }
    var toolTimer by remember { mutableStateOf(false) }
    var toolCalculator by remember { mutableStateOf(false) }

    fun requestProtectedNavigation(action: () -> Unit) {
        val anyUnsaved = hasUnsavedChanges ||
            editorViewModel.hasUnsavedChanges.value ||
            (secondaryVm?.hasUnsavedChanges?.value == true)
        if (anyUnsaved) pendingExitAction = action else action()
    }

    BackHandler {
        when {
            pendingInsertScanFiles != null -> {
                pendingInsertScanFiles?.forEach { it.delete() }
                pendingInsertScanFiles = null
            }
            showCameraPhotoCapture -> showCameraPhotoCapture = false
            editingObjectsModal != null -> editingObjectsModal = null
            readingStickyNote != null -> readingStickyNote = null
            previewingLink != null -> previewingLink = null
            activePlayingVoiceAnn != null -> activePlayingVoiceAnn = null
            editingVoiceNote != null -> editingVoiceNote = null
            showMainMenu -> showMainMenu = false
            showTreasureBox -> showTreasureBox = false
            editingShapeGeometry != null -> editingShapeGeometry = null
            editingTextBox != null -> editingTextBox = null
            openPopup != EditorPopupType.NONE -> openPopup = EditorPopupType.NONE
            selectedIds.isNotEmpty() -> activeVm.setSelectedAnnotations(emptySet())
            readOnly -> activeVm.toggleReadOnly()
            presentationMode -> activeVm.togglePresentationMode()
            isFullscreen -> {
                isFullscreen = false
                mainViewModel.setEditorFullscreen(false)
            }
            showThumbnailSidebar -> showThumbnailSidebar = false
            else -> requestProtectedNavigation {
                editorViewModel.recordStudySessionOnExit()
                onBack()
            }
        }
    }

    pendingInsertScanFiles?.let { scanFiles ->
        CamScannerFilesEditorDialog(
            files = scanFiles,
            isFullscreen = isFullscreen,
            onDismiss = {
                scanFiles.forEach { it.delete() }
                pendingInsertScanFiles = null
            },
            onConfirm = { processedBmps ->
                val anchorSnap = pendingInsertAnchor
                val anchorPageSnap = pendingInsertPageIndex
                scanFiles.forEach { it.delete() }
                pendingInsertScanFiles = null
                scope.launch {
                    val savedPairs = withContext(Dispatchers.IO) {
                        processedBmps.map { bmp ->
                            val out = File(mainViewModel.repository.mediaDir, "img_${UUID.randomUUID()}.jpg")
                            FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                            Triple(out, bmp.width, bmp.height)
                        }
                    }
                    savedPairs.forEachIndexed { idx, (out, w, h) ->
                        val step = (idx % 5) * 0.03f
                        val cx = (anchorSnap.first + step).coerceIn(0.15f, 0.85f)
                        val cy = (anchorSnap.second + step).coerceIn(0.15f, 0.85f)
                        insertAspectPreservedImage(out, w, h, cx to cy, anchorPageSnap)
                    }
                }
            }
        )
    }

    if (showCameraPhotoCapture) {
        CameraScanScreen(
            singlePhotoMode = true,
            isFullscreen = isFullscreen,
            onDone = { bmps ->
                showCameraPhotoCapture = false
                bmps.firstOrNull()?.let { bmp ->
                    val tapSnap = pendingTapCoords
                    val tapPageSnap = pendingTapPageIndex
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            val out = File(mainViewModel.repository.mediaDir, "cam_${UUID.randomUUID()}.jpg")
                            FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                            Triple(out, bmp.width, bmp.height)
                        }
                        insertAspectPreservedImage(saved.first, saved.second, saved.third, tapSnap, tapPageSnap)
                    }
                }
            },
            onCancel = { showCameraPhotoCapture = false }
        )
        return
    }

    val primaryDoc by editorViewModel.document.collectAsStateWithLifecycle()
    val currentDoc = doc ?: primaryDoc
    if (currentDoc == null) {
        Box(modifier = Modifier.fillMaxSize().slateThemeBackground(), contentAlignment = Alignment.Center) {
            Text("Loading PDF...", color = LocalSlateTheme.current.text)
        }
        return
    }
    val pdfFile = File(workingPdfPath ?: currentDoc.filePath)
    val renderSourceFile = cleanRenderFile?.takeIf { it.exists() } ?: pdfFile

    val slateTheme = LocalSlateTheme.current
    val canvasBackdropColor = settings.canvasBgColorArgb?.let { Color(it) }
        ?: if (nightMode) Color(0xFF0F172A) else Color.Transparent

    val toggleToolPopupAction: (EditorTool, EditorPopupType) -> Unit = { tappedTool, targetPopup ->
        showMainMenu = false
        showTreasureBox = false
        val currentlySameTool = when (tappedTool) {
            EditorTool.SELECT -> activeTool == EditorTool.SELECT ||
                activeTool == EditorTool.LASSO_SELECT ||
                activeTool == EditorTool.RECT_SELECT ||
                activeTool == EditorTool.STROKE_SELECT
            EditorTool.ERASER -> activeTool == EditorTool.ERASER ||
                activeTool == EditorTool.ERASER_STROKE ||
                activeTool == EditorTool.ERASER_PIXEL
            else -> activeTool == tappedTool
        }
        if (currentlySameTool) {
            openPopup = if (openPopup == targetPopup) EditorPopupType.NONE else targetPopup
        } else {
            openPopup = EditorPopupType.NONE
            activeVm.setTool(tappedTool)
        }
    }

    CompositionLocalProvider(LocalImmersiveFullscreen provides immersiveActive) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .slateThemeBackground(
                    overrideBgColor = if (canvasBackdropColor != Color.Transparent) canvasBackdropColor else null
                )
        ) {
        val isPhone = maxWidth < 600.dp
        val isTabletLandscape = maxWidth >= 900.dp
        val isWideScreen = maxWidth >= 700.dp
        val density = LocalDensity.current.density
        var sidebarWidthDp by remember {
            mutableFloatStateOf((maxWidth.value * 0.20f).coerceIn(150f, 220f))
        }
        val overlaySidebarWidth = (maxWidth * 0.62f).coerceIn(180.dp, 260.dp)

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color.Transparent,
            contentColor = contrastContentColorFor(
                settings.canvasBgColorArgb ?: if (nightMode) 0xFF0F172A.toInt() else null,
                slateTheme.text
            ),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                val chromeVisible = !presentationMode && !readOnly && !(isClassRecording && cleanRecordModeActive)
                val topTabsMode = settings.topTabsBarMode
                val hasOpenTabs = openTabs.isNotEmpty()
                val showTabsPanel = chromeVisible && hasOpenTabs && (
                    topTabsMode == TopTabsBarMode.ALWAYS_ON ||
                        (topTabsMode == TopTabsBarMode.AUTO_HIDE_PULL_DOWN && topTabsRevealed)
                    )
                val showPullHandle = chromeVisible && hasOpenTabs &&
                    topTabsMode == TopTabsBarMode.AUTO_HIDE_PULL_DOWN && !topTabsRevealed
                val showLimitedStrip = chromeVisible && limitedModeReason != null
                val showAutoSavedStrip = !presentationMode && autoSaveBanner != null
                val showSearchVisible = showSearchBar && chromeVisible
                val anyTopVisible = showSearchVisible || showTabsPanel || showPullHandle || showLimitedStrip || showAutoSavedStrip
                val customSpecTop = LocalThemeCustomization.current
                val tabChipShape = resolveUiShape(customSpecTop.buttonShape, 10.dp)
                Column(modifier = Modifier.fillMaxWidth().then(if (anyTopVisible) statusBarMod else Modifier)) {
                    if (showPullHandle) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 3.dp, bottom = 2.dp)
                                .pointerInput(topTabsMode) {
                                    var totalDragY = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { totalDragY = 0f },
                                        onVerticalDrag = { _, dragAmount ->
                                            totalDragY += dragAmount
                                            if (totalDragY > 10f) {
                                                topTabsRevealed = true
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                onClick = { topTabsRevealed = true },
                                shape = CircleShape,
                                color = slateTheme.dockBg.copy(alpha = 0.90f),
                                contentColor = slateTheme.text,
                                border = BorderStroke(1.dp, slateTheme.dockBorder),
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(slateTheme.muted.copy(alpha = 0.7f))
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = s.topTabsModeLabel,
                                        tint = slateTheme.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showTabsPanel,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it },
                        exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { -it }
                    ) {
                        Surface(
                            color = Color.Transparent,
                            contentColor = slateTheme.text,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (topTabsMode == TopTabsBarMode.AUTO_HIDE_PULL_DOWN) {
                                        Modifier.pointerInput(Unit) {
                                            var totalDragY = 0f
                                            detectVerticalDragGestures(
                                                onDragStart = { totalDragY = 0f },
                                                onVerticalDrag = { _, dragAmount ->
                                                    totalDragY += dragAmount
                                                    if (totalDragY < -14f) {
                                                        topTabsRevealed = false
                                                    }
                                                }
                                            )
                                        }
                                    } else Modifier
                                )
                                .slateStyledSurface(
                                    shape = RoundedCornerShape(0.dp),
                                    baseColor = slateTheme.dockBg,
                                    accentColor = slateTheme.accent,
                                    isPopupOrDock = true
                                )
                        ) {
                            Column {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(openTabs, key = { it.docId }) { tab ->
                                        val isCurrentTab = tab.docId == currentDoc.id
                                        val isTabDirty = if (isCurrentTab) hasUnsavedChanges else tab.hasUnsaved
                                        Surface(
                                            onClick = {
                                                if (!isCurrentTab) {
                                                    if (hasUnsavedChanges) {
                                                        activeVm.saveDocument(
                                                            isAutoSave = true,
                                                            preferIncremental = settings.incrementalAutoSaveEnabled
                                                        )
                                                    }
                                                    onNavigateToDoc(tab.docId, tab.lastPageIndex)
                                                }
                                                if (topTabsMode == TopTabsBarMode.AUTO_HIDE_PULL_DOWN) {
                                                    topTabsRevealed = false
                                                }
                                            },
                                            shape = tabChipShape,
                                            color = if (isCurrentTab) slateTheme.dockActiveBg else slateTheme.surface.copy(alpha = 0.65f),
                                            border = BorderStroke(
                                                width = if (isCurrentTab) 1.5.dp else 1.dp,
                                                color = if (isCurrentTab) slateTheme.accent else slateTheme.dockBorder
                                            )
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp)
                                            ) {
                                                if (isTabDirty) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFFF59E0B))
                                                    )
                                                }
                                                Text(
                                                    text = tab.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isCurrentTab) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isCurrentTab) slateTheme.accent else slateTheme.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.widthIn(max = 136.dp)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val closeTabNow: () -> Unit = {
                                                            val remaining = openTabs.filterNot { it.docId == tab.docId }
                                                            mainViewModel.closeEditorTab(tab.docId)
                                                            if (isCurrentTab) {
                                                                val nextTab = remaining.lastOrNull()
                                                                if (nextTab != null) {
                                                                    onNavigateToDoc(nextTab.docId, nextTab.lastPageIndex)
                                                                } else {
                                                                    editorViewModel.recordStudySessionOnExit()
                                                                    onBack()
                                                                }
                                                            }
                                                        }
                                                        if (isCurrentTab && hasUnsavedChanges) {
                                                            requestProtectedNavigation(closeTabNow)
                                                        } else {
                                                            closeTabNow()
                                                        }
                                                    },
                                                    modifier = Modifier.size(20.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = s.closeTabLabel,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = slateTheme.dockBorder)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showLimitedStrip,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(180))
                    ) {
                        limitedModeReason?.let { reason ->
                            Surface(
                                color = slateTheme.dockBg.copy(alpha = 0.94f),
                                contentColor = slateTheme.text,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = slateTheme.text,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { launchSaveAsCopy() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(s.saveAsCopy, color = slateTheme.accent, style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(
                                            onClick = { grantFileWriteLauncher.launch(arrayOf("application/pdf")) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(s.chooseLocation, color = slateTheme.accent, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    HorizontalDivider(color = slateTheme.dockBorder)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showAutoSavedStrip,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(240))
                    ) {
                        autoSaveBanner?.let { banner ->
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF15803D).copy(alpha = 0.92f),
                                    contentColor = Color.White,
                                    shadowElevation = 2.dp
                                ) {
                                    Text(
                                        text = banner,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showSearchVisible,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { -it },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it }
                    ) {
                        Surface(
                            color = Color.Transparent,
                            contentColor = slateTheme.text,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .slateStyledSurface(
                                    shape = RoundedCornerShape(0.dp),
                                    baseColor = slateTheme.dockBg,
                                    accentColor = slateTheme.accent,
                                    isPopupOrDock = true
                                )
                        ) {
                            Column {
                                EditorSearchBarStrip(
                                    searchQuery = searchQuery,
                                    activeMatchIndex = activeSearchHitIndex,
                                    totalMatches = searchHits.size,
                                    onSearchQueryChange = { searchQuery = it; activeVm.searchInPdf(it) },
                                    onPrevMatch = { activeVm.stepSearchMatch(-1) },
                                    onNextMatch = { activeVm.stepSearchMatch(1) },
                                    onClose = {
                                        showSearchBar = false
                                        searchQuery = ""
                                        activeVm.searchInPdf("")
                                    }
                                )
                                HorizontalDivider(color = slateTheme.dockBorder)
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!presentationMode && !readOnly && !(isClassRecording && cleanRecordModeActive)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = Color.Transparent,
                            contentColor = slateTheme.text,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .slateStyledSurface(
                                    shape = RoundedCornerShape(0.dp),
                                    baseColor = slateTheme.dockBg,
                                    accentColor = slateTheme.accent,
                                    isPopupOrDock = true
                                )
                        ) {
                            Column {
                                HorizontalDivider(color = slateTheme.dockBorder)

                            val leftBar: @Composable (Modifier) -> Unit = { barMod ->
                                EditorLeftSmallBar(
                                    compact = isPhone,
                                    showMainMenu = showMainMenu,
                                    showTreasureBox = showTreasureBox,
                                    showSearchBar = showSearchBar,
                                    onBack = {
                                        showMainMenu = false
                                        showTreasureBox = false
                                        requestProtectedNavigation {
                                            editorViewModel.recordStudySessionOnExit()
                                            onBack()
                                        }
                                    },
                                    onToggleMainMenu = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = !showMainMenu
                                        showTreasureBox = false
                                    },
                                    onToggleTreasureBox = {
                                        openPopup = EditorPopupType.NONE
                                        showTreasureBox = !showTreasureBox
                                        showMainMenu = false
                                    },
                                    onToggleSearch = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        showSearchBar = !showSearchBar
                                    },
                                    onOpenMore = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        showMoreMenu = !showMoreMenu
                                    },
                                    moreMenuExpanded = showMoreMenu,
                                    onDismissMoreMenu = { showMoreMenu = false },
                                    moreMenuContent = {
                                        val editorThemeCustom = LocalThemeCustomization.current
                                        Text(
                                            "View & Layout",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (verticalScroll) "Horizontal Page Flip" else "Vertical Scroll") },
                                            leadingIcon = {
                                                ThemedIcon(
                                                    if (verticalScroll) AppIcons.SwapHoriz else AppIcons.ViewList,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                activeVm.toggleVerticalScroll()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.nightMode) },
                                            leadingIcon = { ThemedIcon(AppIcons.FilterBAndW, contentDescription = null, selected = nightMode, modifier = Modifier.size(18.dp)) },
                                            trailingIcon = {
                                                if (nightMode) {
                                                    ThemedIcon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, selected = true, modifier = Modifier.size(16.dp))
                                                }
                                            },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                activeVm.toggleNightMode()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.readOnlyMode) },
                                            leadingIcon = {
                                                ThemedIcon(
                                                    if (readOnly) Icons.Default.Lock else AppIcons.LockOpen,
                                                    contentDescription = null,
                                                    selected = readOnly,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            trailingIcon = {
                                                if (readOnly) {
                                                    ThemedIcon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, selected = true, modifier = Modifier.size(16.dp))
                                                }
                                            },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                activeVm.toggleReadOnly()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Orientation Lock") },
                                            leadingIcon = { ThemedIcon(AppIcons.RotateRight, contentDescription = null, selected = orientationLocked, modifier = Modifier.size(18.dp)) },
                                            trailingIcon = {
                                                if (orientationLocked) {
                                                    ThemedIcon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, selected = true, modifier = Modifier.size(16.dp))
                                                }
                                            },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                activeVm.toggleOrientationLock()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.presentationMode) },
                                            leadingIcon = { ThemedIcon(AppIcons.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                activeVm.togglePresentationMode()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.splitScreenMode) },
                                            leadingIcon = { ThemedIcon(AppIcons.LaptopWindows, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showSplitPickerDialog = true
                                            }
                                        )
                                        val tabsModeLabel = when (settings.topTabsBarMode) {
                                            TopTabsBarMode.AUTO_HIDE_PULL_DOWN -> s.topTabsAutoHide
                                            TopTabsBarMode.ALWAYS_ON -> s.topTabsAlwaysOn
                                            TopTabsBarMode.ALWAYS_OFF -> s.topTabsAlwaysOff
                                        }
                                        DropdownMenuItem(
                                            text = { Text("${s.topTabsModeLabel}: $tabsModeLabel") },
                                            leadingIcon = { ThemedIcon(AppIcons.ViewList, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                val nextMode = when (settings.topTabsBarMode) {
                                                    TopTabsBarMode.AUTO_HIDE_PULL_DOWN -> TopTabsBarMode.ALWAYS_ON
                                                    TopTabsBarMode.ALWAYS_ON -> TopTabsBarMode.ALWAYS_OFF
                                                    TopTabsBarMode.ALWAYS_OFF -> TopTabsBarMode.AUTO_HIDE_PULL_DOWN
                                                }
                                                mainViewModel.setTopTabsBarMode(nextMode)
                                                if (nextMode != TopTabsBarMode.AUTO_HIDE_PULL_DOWN) topTabsRevealed = false
                                            }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            "Document Tools",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.themeStoreTitle) },
                                            leadingIcon = { ThemedIcon(AppIcons.ColorLens, contentDescription = null, selected = true, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                onOpenThemeStore()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.classRecordingLabel) },
                                            leadingIcon = { ThemedIcon(AppIcons.Videocam, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showRecordingSetupDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.versionHistory) },
                                            leadingIcon = { ThemedIcon(AppIcons.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showVersionsDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.bookmarksAndToc) },
                                            leadingIcon = { ThemedIcon(AppIcons.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showBookmarksTocDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.goToPage) },
                                            leadingIcon = { ThemedIcon(AppIcons.Description, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showGoToPageDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.audioNotes) },
                                            leadingIcon = { ThemedIcon(AppIcons.Mic, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showAudioNotesDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.studySummary) },
                                            leadingIcon = { ThemedIcon(AppIcons.Description, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showStudySummaryDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Offline Study Helper (not AI)") },
                                            leadingIcon = { ThemedIcon(AppIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showStudyHelperDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.pageProperties) },
                                            leadingIcon = { ThemedIcon(AppIcons.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showPagePropertiesDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Fill PDF Form") },
                                            leadingIcon = { ThemedIcon(AppIcons.Description, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showFormFieldsDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.clearDocument, color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = {
                                                ThemedIcon(
                                                    Icons.Default.Delete,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, editorThemeCustom.soundHaptic)
                                                showMoreMenu = false
                                                showClearMenuConfirm = true
                                            }
                                        )
                                    },
                                    modifier = barMod
                                )
                            }

                            val rightBar: @Composable (Modifier) -> Unit = { barMod ->
                                EditorRightPageBar(
                                    compact = isPhone,
                                    currentPageIndex = currentPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
                                    pageCount = pageCount,
                                    language = settings.language,
                                    showThumbnailSidebar = showThumbnailSidebar,
                                    canUndo = canUndo,
                                    canRedo = canRedo,
                                    isFullscreen = presentationMode,
                                    onUndo = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        activeVm.undo()
                                    },
                                    onRedo = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        activeVm.redo()
                                    },
                                    onAddBlankPage = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        activeVm.addBlankPage((currentPageIndex + 1).coerceIn(0, pageCount), null)
                                    },
                                    onPrevPage = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        if (currentPageIndex > 0) activeVm.onPageSelected(currentPageIndex - 1)
                                    },
                                    onToggleThumbnailSidebar = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        showThumbnailSidebar = !showThumbnailSidebar
                                    },
                                    onNextPage = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        if (currentPageIndex < pageCount - 1) activeVm.onPageSelected(currentPageIndex + 1)
                                    },
                                    modifier = barMod
                                )
                            }

                            val centerBar: @Composable (Boolean, Boolean, Modifier) -> Unit = { inline, centerWide, barMod ->
                                EditorCenterToolBar(
                                    activeTool = activeTool,
                                    openPopup = openPopup,
                                    activeColor = activeColor,
                                    penColorArgb = penColorArgb,
                                    highlighterColorArgb = highlighterColorArgb,
                                    highlighterOpacity = highlighterOpacity,
                                    laserColorArgb = laserColorArgb,
                                    textColorArgb = textColorArgb,
                                    penStyle = penStyle,
                                    highlighterMode = highlighterMode,
                                    shapeKind = shapeKind,
                                    shapeColorArgb = shapeColorArgb,
                                    shapeFillColorArgb = shapeFillColorArgb,
                                    shapeFillOpacity = shapeFillOpacity,
                                    dashStyle = dashStyle,
                                    shapeShowCenterPoint = shapeShowCenterPoint,
                                    shapeShowIncircle = shapeShowIncircle,
                                    shapeShowCircumcircle = shapeShowCircumcircle,
                                    eraserIsPixel = eraserIsPixel,
                                    selectIsLasso = selectIsLasso,
                                    selectionMode = selectionMode,
                                    readOnly = readOnly,
                                    largeButtons = settings.largeButtonsMode,
                                    inlineBordered = inline,
                                    centerAlignedOnWide = centerWide,
                                    onSelectPan = {
                                        openPopup = EditorPopupType.NONE
                                        showMainMenu = false
                                        showTreasureBox = false
                                        activeVm.setTool(EditorTool.PAN_READ)
                                    },
                                    onTapToolOrTogglePopup = toggleToolPopupAction,
                                    onToggleInsertPopup = {
                                        showMainMenu = false
                                        showTreasureBox = false
                                        openPopup = if (openPopup == EditorPopupType.INSERT) EditorPopupType.NONE else EditorPopupType.INSERT
                                    },
                                    modifier = barMod
                                )
                            }

                            // 3-Tier Responsive Layout (§1)
                            if (isPhone) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        leftBar(Modifier.weight(1f))
                                        rightBar(Modifier.weight(1f))
                                    }
                                    centerBar(false, false, Modifier.fillMaxWidth())
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    leftBar(Modifier)
                                    centerBar(true, isTabletLandscape, Modifier.weight(1f))
                                    rightBar(Modifier)
                                }
                            }
                            }
                        }
                        if (!immersiveActive) {
                            com.example.ui.theme.SlateNavigationBarScrim()
                        }
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen && !isFullscreen && showThumbnailSidebar && !presentationMode && !readOnly && !(isClassRecording && cleanRecordModeActive) && !sidebarOnRight) {
                        key(currentDoc.id) {
                            PowerPointThumbnailSidebar(
                            pdfFile = renderSourceFile,
                            pageCount = pageCount,
                            currentPageIndex = currentPageIndex,
                            annotations = annotations,
                            renderCache = activeVm.renderCache,
                            pdfPageRevision = pdfPageRevision,
                            nightMode = nightMode,
                            isBangla = settings.language == com.example.core.i18n.AppLanguage.BANGLA,
                            hasClipboard = hasPageClipboard,
                            pageAspectRatios = pageAspectRatios,
                            pageBackgrounds = pageBackgrounds,
                            bookmarkedPages = bookmarkedPages,
                            onSelectPage = { activeVm.onPageSelected(it) },
                            onDeletePages = { activeVm.deletePages(it) },
                            onDuplicatePages = { activeVm.duplicatePages(it) },
                            onRotatePages = { idxSet, deg -> activeVm.rotatePages(idxSet, deg) },
                            onReorderPages = { newOrder, focusNewIdx -> activeVm.reorderPages(newOrder, focusNewIdx) },
                            onAddBlankPageAt = { pos, tpl -> activeVm.addBlankPage(pos, tpl) },
                            onImportPdfAt = { pos -> showMergeDialogAt = pos },
                            onExportSinglePage = { p -> activeVm.exportAsImages(true, true, p) },
                            onToggleDockSide = { sidebarOnRight = !sidebarOnRight },
                            onAddBookmark = { p -> activeVm.onPageSelected(p); activeVm.addBookmarkOnCurrentPage("Page ${p + 1}") },
                            onCopyPage = { activeVm.copyOrCutPage(it, false) },
                            onCutPage = { activeVm.copyOrCutPage(it, true) },
                            onCopyPages = { activeVm.copyOrCutPages(it, false) },
                            onCutPages = { activeVm.copyOrCutPages(it, true) },
                            onPastePageAfter = { activeVm.pasteCopiedPageAfter(it) },
                            onExtractPages = { list -> activeVm.extractPagesAsNewDocument(list, "AppNote_${currentDoc.name}") },
                            onSendPagesToFile = { list -> activeVm.exportPagesWithFormat(list, "PDF", shareAfter = false) },
                            onSharePages = { activeVm.sharePages(it) },
                            onExportPagesWithFormat = { pages, fmt, shareAfter -> activeVm.exportPagesWithFormat(pages, fmt, shareAfter) },
                            onCloseDrawer = { showThumbnailSidebar = false },
                            isFullscreen = isFullscreen,
                            modifier = Modifier.width(sidebarWidthDp.dp)
                        )
                        }
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        sidebarWidthDp = (sidebarWidthDp + dragAmount.x / density).coerceIn(130f, 300f)
                                    }
                                }
                        )
                    }

                    // Main Workspace Area (Left Primary Pane + Optional Draggable Divider + Right Split Pane)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(canvasBackdropColor)
                            .onGloballyPositioned { canvasRootCoords = it }
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            val leftWeight = if (splitDoc != null && !presentationMode) splitFraction.coerceIn(0.25f, 0.75f) else 1f
                            EditorDocumentPane(
                                paneIndex = 0,
                                isSplitMode = splitDoc != null && !presentationMode,
                                isActivePane = activeSplitPane == 0 || splitDoc == null,
                                vm = editorViewModel,
                                docId = docId,
                                settings = settings,
                                presentationMode = presentationMode,
                                presentationEditingEnabled = presentationEditingEnabled,
                                isWritingActive = isWritingActive,
                                zoomScale = leftZoomScale,
                                panOffset = leftPanOffset,
                                onZoomPanChange = { z, p -> leftZoomScale = z; leftPanOffset = p },
                                onActivatePane = { activeSplitPane = 0 },
                                onWritingActiveChanged = { active ->
                                    isWritingActive = active
                                    if (active) {
                                        openPopup = EditorPopupType.NONE
                                        topTabsRevealed = false
                                    }
                                },
                                onClearPopups = { openPopup = EditorPopupType.NONE },
                                onCurrentPageCoords = { coords ->
                                    if (activeSplitPane == 0 || splitDoc == null) currentPageCoords = coords
                                },
                                onSelectionBoundsChanged = { pageIdxCb, normRect ->
                                    if ((activeSplitPane == 0 || splitDoc == null) && pageIdxCb == editorViewModel.currentPageIndex.value) {
                                        currentSelectionBounds = normRect
                                    }
                                },
                                onTapPlaceTextBox = { pg, x, y, ex -> openPopup = EditorPopupType.NONE; editingTextBoxPage = ex?.pageIndex ?: pg; editingTextBox = Triple(x, y, ex) },
                                onTapPlaceStickyNote = { pg, x, y, ex ->
                                    openPopup = EditorPopupType.NONE
                                    val tNow = editorViewModel.activeTool.value
                                    if (ex != null && tNow != EditorTool.STICKY_NOTE) {
                                        readingStickyNote = ex
                                    } else {
                                        editingStickyNotePage = ex?.pageIndex ?: pg
                                        editingStickyNote = Triple(x, y, ex)
                                    }
                                },
                                onTapPlaceImage = { pg, x, y -> openPopup = EditorPopupType.NONE; pendingTapCoords = x to y; pendingTapPageIndex = pg; showImageSourceDialog = true },
                                onTapPlaceSignature = { pg, x, y -> openPopup = EditorPopupType.NONE; pendingTapCoords = x to y; pendingTapPageIndex = pg; showSignaturePicker = true },
                                onTapPlaceStamp = { pg, x, y -> openPopup = EditorPopupType.NONE; pendingTapCoords = x to y; pendingTapPageIndex = pg; stampStickerMode = true },
                                onTapPlaceSticker = { pg, x, y -> openPopup = EditorPopupType.NONE; pendingTapCoords = x to y; pendingTapPageIndex = pg; stampStickerMode = false },
                                onTapInternalLink = { pg, x, y, ex ->
                                    openPopup = EditorPopupType.NONE
                                    val tNow = editorViewModel.activeTool.value
                                    if (ex != null && tNow != EditorTool.INTERNAL_LINK) {
                                        previewingLink = ex
                                    } else {
                                        editingLinkPage = ex?.pageIndex ?: pg
                                        editingLink = Triple(x, y, ex)
                                    }
                                },
                                onTapVoiceNote = { pg, x, y, ex ->
                                    openPopup = EditorPopupType.NONE
                                    val tNow = editorViewModel.activeTool.value
                                    if (ex != null && tNow != EditorTool.VOICE_NOTE) {
                                        activePlayingVoiceAnn = if (activePlayingVoiceAnn?.id == ex.id) null else ex
                                    } else {
                                        editingVoiceNotePage = ex?.pageIndex ?: pg
                                        editingVoiceNote = Triple(x, y, ex)
                                    }
                                },
                                onFollowUrl = { rawUrl ->
                                    runCatching {
                                        val normalized = if (rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true)) rawUrl else "https://$rawUrl"
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                    }.onFailure {
                                        scope.launch { snackbarHostState.showSnackbar("Unable to open link") }
                                    }
                                },
                                onFollowPageLink = { tDoc, tPage ->
                                    if (tDoc == null || tDoc == docId) editorViewModel.onPageSelected(tPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                                    else onNavigateToDoc(tDoc, tPage)
                                },
                                onLiveStrokeChanged = { pIdx, ann ->
                                    if (isClassRecording && (activeSplitPane == 0 || splitDoc == null)) {
                                        activeLiveRecordingPane = 0
                                        activeLiveRecordingStroke = if (ann != null) pIdx to ann else null
                                    }
                                },
                                onPageInteraction = { pIdx ->
                                    if (isClassRecording && activeRecordingPageIndex != pIdx) activeRecordingPageIndex = pIdx
                                },
                                onTouchDownCanvas = {
                                    topTabsRevealed = false
                                    if (presentationMode) presentationDismissSubmenuTick++
                                },
                                onTapInReadOnly = { readingModeOverlayVisible = !readingModeOverlayVisible },
                                trackLiveStroke = isClassRecording,
                                onLaserStrokesChanged = { activeRecordingLaserStrokes = it },
                                onCloseSplitPane = null,
                                modifier = Modifier.weight(leftWeight).fillMaxHeight()
                            )

                            if (splitDoc != null && secondaryVm != null && !presentationMode) {
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val totalW = canvasRootCoords?.size?.width?.toFloat()?.coerceAtLeast(300f) ?: 1000f
                                                splitFraction = (splitFraction + dragAmount.x / totalW).coerceIn(0.25f, 0.75f)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }

                                val rightDocId = splitDoc!!.id
                                EditorDocumentPane(
                                    paneIndex = 1,
                                    isSplitMode = true,
                                    isActivePane = activeSplitPane == 1,
                                    vm = secondaryVm,
                                    docId = rightDocId,
                                    settings = settings,
                                    presentationMode = false,
                                    presentationEditingEnabled = true,
                                    isWritingActive = isWritingActive,
                                    zoomScale = rightZoomScale,
                                    panOffset = rightPanOffset,
                                    onZoomPanChange = { z, p -> rightZoomScale = z; rightPanOffset = p },
                                    onActivatePane = { activeSplitPane = 1 },
                                    onWritingActiveChanged = { active ->
                                        isWritingActive = active
                                        if (active) openPopup = EditorPopupType.NONE
                                    },
                                    onClearPopups = { openPopup = EditorPopupType.NONE },
                                    onCurrentPageCoords = { coords ->
                                        if (activeSplitPane == 1) currentPageCoords = coords
                                    },
                                    onSelectionBoundsChanged = { pageIdxCb, normRect ->
                                        if (activeSplitPane == 1 && pageIdxCb == secondaryVm.currentPageIndex.value) {
                                            currentSelectionBounds = normRect
                                        }
                                    },
                                    onTapPlaceTextBox = { pg, x, y, ex -> activeSplitPane = 1; openPopup = EditorPopupType.NONE; editingTextBoxPage = ex?.pageIndex ?: pg; editingTextBox = Triple(x, y, ex) },
                                    onTapPlaceStickyNote = { pg, x, y, ex ->
                                        activeSplitPane = 1
                                        openPopup = EditorPopupType.NONE
                                        val tNow = secondaryVm.activeTool.value
                                        if (ex != null && tNow != EditorTool.STICKY_NOTE) {
                                            readingStickyNote = ex
                                        } else {
                                            editingStickyNotePage = ex?.pageIndex ?: pg
                                            editingStickyNote = Triple(x, y, ex)
                                        }
                                    },
                                    onTapPlaceImage = { pg, x, y -> activeSplitPane = 1; openPopup = EditorPopupType.NONE; pendingTapCoords = x to y; pendingTapPageIndex = pg; showImageSourceDialog = true },
                                    onTapPlaceSignature = { pg, x, y -> activeSplitPane = 1; openPopup = EditorPopupType.NONE; pendingTapCoords = x to y; pendingTapPageIndex = pg; showSignaturePicker = true },
                                    onTapPlaceStamp = { pg, x, y -> activeSplitPane = 1; openPopup = EditorPopupType.NONE; pendingTapCoords = x to y; pendingTapPageIndex = pg; stampStickerMode = true },
                                    onTapPlaceSticker = { pg, x, y -> activeSplitPane = 1; openPopup = EditorPopupType.NONE; pendingTapCoords = x to y; pendingTapPageIndex = pg; stampStickerMode = false },
                                    onTapInternalLink = { pg, x, y, ex ->
                                        activeSplitPane = 1
                                        openPopup = EditorPopupType.NONE
                                        val tNow = secondaryVm.activeTool.value
                                        if (ex != null && tNow != EditorTool.INTERNAL_LINK) {
                                            previewingLink = ex
                                        } else {
                                            editingLinkPage = ex?.pageIndex ?: pg
                                            editingLink = Triple(x, y, ex)
                                        }
                                    },
                                    onTapVoiceNote = { pg, x, y, ex ->
                                        activeSplitPane = 1
                                        openPopup = EditorPopupType.NONE
                                        val tNow = secondaryVm.activeTool.value
                                        if (ex != null && tNow != EditorTool.VOICE_NOTE) {
                                            activePlayingVoiceAnn = if (activePlayingVoiceAnn?.id == ex.id) null else ex
                                        } else {
                                            editingVoiceNotePage = ex?.pageIndex ?: pg
                                            editingVoiceNote = Triple(x, y, ex)
                                        }
                                    },
                                    onFollowUrl = { rawUrl ->
                                        runCatching {
                                            val normalized = if (rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true)) rawUrl else "https://$rawUrl"
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                        }
                                    },
                                    onFollowPageLink = { tDoc, tPage ->
                                        if (tDoc == null || tDoc == rightDocId) secondaryVm.onPageSelected(tPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                                        else onNavigateToDoc(tDoc, tPage)
                                    },
                                    onLiveStrokeChanged = { pIdx, ann ->
                                        if (isClassRecording && activeSplitPane == 1) {
                                            activeLiveRecordingPane = 1
                                            activeLiveRecordingStroke = if (ann != null) pIdx to ann else null
                                        }
                                    },
                                    trackLiveStroke = isClassRecording,
                                    onCloseSplitPane = {
                                        secondaryVm.onAppBackgrounded()
                                        activeSplitPane = 0
                                        editorViewModel.setSplitScreenDoc(null)
                                    },
                                    modifier = Modifier.weight((1f - splitFraction).coerceIn(0.25f, 0.75f)).fillMaxHeight()
                                )
                            }
                        }

                        if (activeZoomScale > 1.05f) {
                            val zoomPillShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, slateTheme.radii.pillDp.dp)
                            Surface(
                                onClick = { resetActiveZoom() },
                                shape = zoomPillShape,
                                color = Color.Transparent,
                                contentColor = slateTheme.text,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .then(statusBarMod)
                                    .padding(top = if (presentationMode || readOnly) 56.dp else 8.dp, end = 10.dp)
                                    .slateStyledSurface(
                                        shape = zoomPillShape,
                                        baseColor = slateTheme.popupBg,
                                        accentColor = slateTheme.accent,
                                        isPopupOrDock = true
                                    )
                                    .slateBorderEffect(
                                        cornerRadiusDp = slateTheme.radii.pillDp.dp,
                                        borderColor = slateTheme.dockBorder,
                                        glowColor = slateTheme.accent
                                    )
                            ) {
                                Text(
                                    "${"%.1fx".format(activeZoomScale)} • Reset",
                                    color = slateTheme.text,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Auto-fading Reading Mode Exit Pill (Google Drive PDF viewer behavior)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = readOnly && readingModeOverlayVisible,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(240)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .then(statusBarMod)
                                .padding(top = 10.dp, end = 10.dp)
                        ) {
                            val readPillShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, slateTheme.radii.pillDp.dp)
                            Surface(
                                onClick = { activeVm.toggleReadOnly() },
                                shape = readPillShape,
                                color = Color.Transparent,
                                contentColor = slateTheme.text,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .slateStyledSurface(
                                        shape = readPillShape,
                                        baseColor = slateTheme.popupBg,
                                        accentColor = slateTheme.accent,
                                        isPopupOrDock = true
                                    )
                                    .slateBorderEffect(
                                        cornerRadiusDp = slateTheme.radii.pillDp.dp,
                                        borderColor = slateTheme.dockBorder,
                                        glowColor = slateTheme.accent
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.LockOpen,
                                        contentDescription = s.exitReadingModeLabel,
                                        tint = slateTheme.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${s.exitReadingModeLabel} • ${currentPageIndex + 1}/${pageCount.coerceAtLeast(1)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = slateTheme.text
                                    )
                                }
                            }
                        }

                        // Selection Floating Action Bar (§10.2 & §12.4)
                        if (selectedIds.isNotEmpty() && !presentationMode && !readOnly && openPopup == EditorPopupType.NONE) {
                            val selList = remember(selectedIds, annotations) {
                                annotations.filter { it.id in selectedIds }
                            }
                            val allLocked = selList.isNotEmpty() && selList.all { it.isLocked }
                            val hasTextSelection = selList.any { it.type == AnnotationType.TEXT_BOX }
                            val hasShapeSelection = selList.any { it.type == AnnotationType.SHAPE }

                            val selectionCategory = remember(selList) {
                                when {
                                    selList.isEmpty() -> SelectionBarCategory.MIXED
                                    selList.all { it.type == AnnotationType.INK_STROKE || it.type == AnnotationType.HIGHLIGHTER } ->
                                        SelectionBarCategory.INK
                                    selList.all { it.type == AnnotationType.TEXT_BOX } ->
                                        SelectionBarCategory.TEXT
                                    selList.all { it.type == AnnotationType.SHAPE } ->
                                        SelectionBarCategory.SHAPE
                                    selList.all { it.type == AnnotationType.IMAGE } ->
                                        SelectionBarCategory.IMAGE
                                    selList.all {
                                        it.type == AnnotationType.STAMP ||
                                            it.type == AnnotationType.STICKER ||
                                            it.type == AnnotationType.SIGNATURE ||
                                            it.type == AnnotationType.RESOURCE_OBJECT
                                    } -> SelectionBarCategory.DECORATION
                                    selList.all {
                                        it.type == AnnotationType.STICKY_NOTE ||
                                            it.type == AnnotationType.INTERNAL_LINK ||
                                            it.type == AnnotationType.VOICE_NOTE
                                    } -> SelectionBarCategory.PIN
                                    else -> SelectionBarCategory.MIXED
                                }
                            }

                            val primaryEditable = selList.singleOrNull {
                                it.type == AnnotationType.TEXT_BOX ||
                                    it.type == AnnotationType.SHAPE ||
                                    it.type == AnnotationType.IMAGE ||
                                    it.type == AnnotationType.STICKY_NOTE ||
                                    it.type == AnnotationType.INTERNAL_LINK ||
                                    it.type == AnnotationType.VOICE_NOTE
                            }
                            val editActionLabel = when (primaryEditable?.type) {
                                AnnotationType.IMAGE -> s.cropImageLabel
                                AnnotationType.SHAPE -> "Edit Shape"
                                else -> "Edit"
                            }

                            val densityLocal = LocalDensity.current
                            val rootCoords = canvasRootCoords
                            val pageCoords = currentPageCoords
                            val selBounds = currentSelectionBounds

                            val computedOffset: IntOffset? = remember(rootCoords, pageCoords, selBounds, floatingBarSize, activeZoomScale, leftPanOffset, rightPanOffset) {
                                if (rootCoords != null && rootCoords.isAttached &&
                                    pageCoords != null && pageCoords.isAttached &&
                                    selBounds != null
                                ) {
                                    val originInRoot = rootCoords.localPositionOf(pageCoords, Offset.Zero)
                                    val pw = pageCoords.size.width.toFloat() * activeZoomScale
                                    val ph = pageCoords.size.height.toFloat() * activeZoomScale
                                    val selLeft = originInRoot.x + selBounds.left * pw
                                    val selRight = originInRoot.x + selBounds.right * pw
                                    val selTop = originInRoot.y + selBounds.top * ph
                                    val selBottom = originInRoot.y + selBounds.bottom * ph

                                    val barW = floatingBarSize.width.takeIf { it > 0 }?.toFloat()
                                        ?: with(densityLocal) { 210.dp.toPx() }
                                    val barH = floatingBarSize.height.takeIf { it > 0 }?.toFloat()
                                        ?: with(densityLocal) { 46.dp.toPx() }
                                    val padPx = with(densityLocal) { 10.dp.toPx() }
                                    val handleClearancePx = with(densityLocal) { 22.dp.toPx() }
                                    val topHandleClearancePx = with(densityLocal) { 42.dp.toPx() }
                                    val rootW = rootCoords.size.width.toFloat()
                                    val rootH = rootCoords.size.height.toFloat()
                                    val maxX = (rootW - barW - padPx).coerceAtLeast(padPx)
                                    val maxY = (rootH - barH - padPx).coerceAtLeast(padPx)

                                    val rightCandX = selRight + handleClearancePx
                                    val leftCandX = selLeft - handleClearancePx - barW
                                    val midY = ((selTop + selBottom) * 0.5f - barH * 0.5f).coerceIn(padPx, maxY)

                                    val (targetX, targetY) = when {
                                        rightCandX <= rootW - padPx - barW -> rightCandX to midY
                                        leftCandX >= padPx -> leftCandX to midY
                                        else -> {
                                            val centeredX = ((selLeft + selRight) * 0.5f - barW * 0.5f).coerceIn(padPx, maxX)
                                            val belowY = selBottom + with(densityLocal) { 26.dp.toPx() }
                                            val fallbackY = if (belowY <= maxY) belowY else (selTop - topHandleClearancePx - barH).coerceIn(padPx, maxY)
                                            centeredX to fallbackY
                                        }
                                    }
                                    IntOffset(targetX.roundToInt(), targetY.roundToInt())
                                } else null
                            }

                            val barModifier = if (computedOffset != null) {
                                Modifier
                                    .offset { computedOffset }
                                    .onSizeChanged { floatingBarSize = it }
                            } else {
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                                    .onSizeChanged { floatingBarSize = it }
                            }

                            val firstSel = selList.firstOrNull()
                            val firstSize = firstSel?.let {
                                if (it.type == AnnotationType.TEXT_BOX) it.fontSizeSp else it.strokeWidth
                            }
                            val effectiveSizeRange = if (selectionCategory == SelectionBarCategory.TEXT) 4f..120f else 0.25f..48f

                            SelectionFloatingActionBar(
                                count = selectedIds.size,
                                selectionCategory = selectionCategory,
                                allLocked = allLocked,
                                hasTextSelection = hasTextSelection,
                                hasShapeSelection = hasShapeSelection,
                                showStyleButton = true,
                                canEditContent = selList.isNotEmpty(),
                                editActionLabel = editActionLabel,
                                selectedColorArgb = firstSel?.colorArgb ?: activeColor,
                                selectedSizeValue = firstSize,
                                sizeValueRange = effectiveSizeRange,
                                selectedOverallOpacity = firstSel?.opacity,
                                onColor = { showColorPicker = true },
                                onColorPickDirect = { col -> activeVm.setColor(col) },
                                onSizeChange = { sz -> activeVm.setSelectedSize(sz) },
                                onOverallOpacityChange = { op ->
                                    val clamped = op.coerceIn(0.1f, 1f)
                                    activeVm.modifySelectedAnnotations { it.copy(opacity = clamped) }
                                },
                                onEditContent = {
                                    val singleImg = selList.singleOrNull()?.takeIf { it.type == AnnotationType.IMAGE }
                                    if (singleImg != null) {
                                        croppingImageAnn = singleImg
                                    } else if (selList.isNotEmpty()) {
                                        editingObjectsModal = selList
                                    }
                                },
                                onDuplicate = { activeVm.duplicateSelectedAnnotationsInPlace() },
                                onBringFront = { activeVm.bringSelectedToFront() },
                                onBringForward = { activeVm.bringSelectedForward() },
                                onSendBackward = { activeVm.sendSelectedBackward() },
                                onSendBack = { activeVm.sendSelectedToBack() },
                                onFlipHorizontal = { activeVm.flipSelectedAnnotations(true) },
                                onFlipVertical = { activeVm.flipSelectedAnnotations(false) },
                                onLock = { activeVm.toggleLockSelected() },
                                onGroup = { activeVm.groupOrUngroupSelected() },
                                onCopy = { activeVm.copySelectedAnnotations() },
                                onCut = { activeVm.cutSelectedAnnotations() },
                                onPaste = { activeVm.pasteAnnotationsOnCurrentPage() },
                                onDelete = { activeVm.deleteSelectedAnnotations() },
                                isFullscreen = isFullscreen,
                                modifier = barModifier
                            )

                            if (styleInspectorSelectionKey == selectedIds && selList.isNotEmpty() && primaryEditable == null) {
                                val cardPad = Modifier
                                    .align(Alignment.BottomCenter)
                                    .then(navBarMod)
                                    .imePadding()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                SelectionStyleInspectorCard(
                                    selList = selList,
                                    onColorPick = { col ->
                                        activeVm.setColor(col)
                                        activeVm.modifySelectedAnnotations { ann ->
                                            when (ann.type) {
                                                AnnotationType.STICKER, AnnotationType.STAMP, AnnotationType.SIGNATURE, AnnotationType.RESOURCE_OBJECT, AnnotationType.INK_STROKE, AnnotationType.HIGHLIGHTER, AnnotationType.SHAPE, AnnotationType.TEXT_BOX -> ann.copy(colorArgb = col)
                                                else -> ann
                                            }
                                        }
                                    },
                                    onOpenFullColorPicker = { showColorPicker = true },
                                    onSizeChange = { sz -> activeVm.setSelectedSize(sz) },
                                    onOpacityChange = { op ->
                                        val clamped = op.coerceIn(0.1f, 1f)
                                        activeVm.modifySelectedAnnotations { it.copy(opacity = clamped) }
                                    },
                                    onPenStyleChange = { ps ->
                                        activeVm.modifySelectedAnnotations { ann ->
                                            if (ann.type == AnnotationType.INK_STROKE) ann.copy(penStyle = ps) else ann
                                        }
                                    },
                                    onDashStyleChange = { ds ->
                                        activeVm.modifySelectedAnnotations { ann ->
                                            if (ann.type == AnnotationType.INK_STROKE || ann.type == AnnotationType.SHAPE) ann.copy(dashStyle = ds) else ann
                                        }
                                    },
                                    onStampKindChange = { sk ->
                                        activeVm.modifySelectedAnnotations { ann ->
                                            if (ann.type != AnnotationType.STAMP) ann else ann.copy(
                                                stampKind = sk,
                                                text = when {
                                                    sk == StampKind.DATE && ann.stampKind == StampKind.DATE &&
                                                        ann.text.isNotBlank() && ann.text != StampKind.DATE.name -> ann.text
                                                    sk == StampKind.DATE -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ann.createdAt))
                                                    else -> sk.name
                                                }
                                            )
                                        }
                                    },
                                    onRotate90 = {
                                        activeVm.modifySelectedAnnotations { ann ->
                                            ann.copy(rotationDeg = (ann.rotationDeg + 90f) % 360f)
                                        }
                                    },
                                    onFlipH = { activeVm.flipSelectedAnnotations(true) },
                                    onFlipV = { activeVm.flipSelectedAnnotations(false) },
                                    onDismiss = { styleInspectorSelectionKey = null },
                                    modifier = cardPad
                                )
                            }
                        }

                        if (presentationMode) {
                            val exitPresentationAction: () -> Unit = {
                                if (activeVm.hasUnsavedChanges.value) {
                                    activeVm.saveDocument(isAutoSave = true, showProgressDialog = false)
                                }
                                activeVm.togglePresentationMode()
                            }
                            OutlinedButton(
                                onClick = exitPresentationAction,
                                modifier = Modifier.align(Alignment.TopEnd).then(statusBarMod).padding(12.dp)
                            ) { Text("Exit Presentation") }

                            FloatingVerticalAssistantBar(
                                activeTool = activeTool,
                                editingEnabled = presentationEditingEnabled,
                                currentPageIndex = currentPageIndex,
                                pageCount = pageCount,
                                activeColor = activeColor,
                                penColorArgb = penColorArgb,
                                highlighterColorArgb = highlighterColorArgb,
                                strokeWidth = strokeWidth,
                                opacity = opacity,
                                penStyle = penStyle,
                                highlighterMode = highlighterMode,
                                hlWaveAmplitude = hlWaveAmplitude,
                                eraserIsPixel = eraserIsPixel,
                                eraserSize = eraserSize,
                                laserColorArgb = laserColorArgb,
                                laserWidth = laserWidth,
                                laserFadeSec = laserFadeSec,
                                laserPointOnly = laserPointOnly,
                                laserBlink = laserBlink,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                penPaletteColors = penCustomColors,
                                highlighterPaletteColors = hlCustomColors,
                                laserPaletteColors = laserCustomColors,
                                dismissSubmenuTick = presentationDismissSubmenuTick,
                                onSelectTool = { tool ->
                                    presentationEditingEnabled = true
                                    activeVm.setTool(tool)
                                },
                                onSelectPenStyle = { activeVm.setPenStyle(it) },
                                onSelectHighlighterMode = { activeVm.setHighlighterMode(it) },
                                onHlWaveAmplitudeChange = { activeVm.setHighlighterWaveAmplitude(it) },
                                onSelectColor = { activeVm.setColor(it) },
                                onStrokeWidthChange = { activeVm.setStrokeWidth(it) },
                                onOpacityChange = { activeVm.setOpacity(it) },
                                onSetEraserPixel = { activeVm.setEraserMode(it) },
                                onEraserSizeChange = { activeVm.setEraserSize(it) },
                                onSelectLaserColor = { c ->
                                    activeVm.setLaserConfig(c, laserWidth, laserFadeSec, laserPointOnly, laserBlink)
                                },
                                onLaserConfigChange = { c, w, f, po, bl ->
                                    activeVm.setLaserConfig(c, w, f, po, bl)
                                },
                                onUndo = { activeVm.undo() },
                                onRedo = { activeVm.redo() },
                                onClearCurrentPage = { showClearMenuConfirm = false },
                                onToggleEditing = { presentationEditingEnabled = !presentationEditingEnabled },
                                onPrevPage = { if (currentPageIndex > 0) activeVm.onPageSelected(currentPageIndex - 1) },
                                onNextPage = { if (currentPageIndex < pageCount - 1) activeVm.onPageSelected(currentPageIndex + 1) },
                                onExitPresentation = exitPresentationAction,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (toolSpotlight || toolTimer || toolCalculator) {
                            ClassroomMiniToolsOverlay(
                                showSpotlight = toolSpotlight,
                                showTimer = toolTimer,
                                showCalculator = toolCalculator,
                                onCloseSpotlight = { toolSpotlight = false },
                                onCloseTimer = { toolTimer = false },
                                onCloseCalculator = { toolCalculator = false },
                                onSpotlightShadeChanged = { recordingSpotlightShadeFrac = it }
                            )
                        }

                        activePlayingVoiceAnn?.let { vn ->
                            VoiceNoteAudioPlayerBar(
                                ann = vn,
                                onClose = { activePlayingVoiceAnn = null },
                                isFullscreen = isFullscreen,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 12.dp, vertical = 14.dp)
                            )
                        }

                        ImportProgressOverlay(
                            message = importProgressMessage,
                            progressPercent = importProgressPercent,
                            modifier = Modifier.align(Alignment.TopCenter).then(statusBarMod).padding(top = 12.dp)
                        )

                        // Live Facecam / External Camera / Remote Device PiP Preview during Recording
                        if (isClassRecording && livePipVisible && pendingRecordingConfig.facecamSource != FacecamSourceOption.NONE) {
                            val localTick by localFacecam.previewTick.collectAsStateWithLifecycle()
                            val remoteTick by remoteCamReceiver.previewTick.collectAsStateWithLifecycle()
                            val pipBmp = remember(localTick, remoteTick, pendingRecordingConfig.facecamSource) {
                                if (pendingRecordingConfig.facecamSource == FacecamSourceOption.REMOTE_DEVICE) {
                                    remoteCamReceiver.getLatestBitmapUnsafe()
                                } else {
                                    localFacecam.getLatestBitmapUnsafe()
                                }
                            }
                            val pipAlign = when (livePipCorner) {
                                PipCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
                                PipCorner.BOTTOM_LEFT -> Alignment.BottomStart
                                PipCorner.TOP_RIGHT -> Alignment.TopEnd
                                PipCorner.TOP_LEFT -> Alignment.TopStart
                            }
                            val pipShapeClip = if (pendingRecordingConfig.pipShape == PipShape.CIRCLE) {
                                CircleShape
                            } else {
                                RoundedCornerShape(14.dp)
                            }
                            Surface(
                                shape = pipShapeClip,
                                color = Color(0xFF0F172A),
                                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.9f)),
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .align(pipAlign)
                                    .padding(16.dp)
                                    .size(
                                        width = 96.dp,
                                        height = if (pendingRecordingConfig.pipShape == PipShape.CIRCLE) 96.dp else 74.dp
                                    )
                                    .clickable {
                                        val nextCorner = when (livePipCorner) {
                                            PipCorner.BOTTOM_RIGHT -> PipCorner.BOTTOM_LEFT
                                            PipCorner.BOTTOM_LEFT -> PipCorner.TOP_LEFT
                                            PipCorner.TOP_LEFT -> PipCorner.TOP_RIGHT
                                            PipCorner.TOP_RIGHT -> PipCorner.BOTTOM_RIGHT
                                        }
                                        livePipCorner = nextCorner
                                        classRecorder.setLivePipCorner(nextCorner)
                                    }
                            ) {
                                if (pipBmp != null && !pipBmp.isRecycled) {
                                    Image(
                                        bitmap = pipBmp.asImageBitmap(),
                                        contentDescription = "Facecam PiP",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(pipShapeClip)
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(AppIcons.Videocam, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
                                    }
                                }
                            }
                        }

                        // Floating Draggable Teleprompter / Lecture Notes Overlay
                        if (isClassRecording && showTeleprompterOverlay && pendingRecordingConfig.teleprompterText.isNotBlank()) {
                            val teleShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, 14.dp)
                            Surface(
                                shape = teleShape,
                                color = Color.Transparent,
                                contentColor = slateTheme.text,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .offset { IntOffset(teleprompterOffsetX.roundToInt(), teleprompterOffsetY.roundToInt()) }
                                    .padding(14.dp)
                                    .widthIn(min = 210.dp, max = 300.dp)
                                    .heightIn(max = 170.dp)
                                    .slateStyledSurface(shape = teleShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
                                    .slateBorderEffect(cornerRadiusDp = 14.dp, borderColor = slateTheme.accent.copy(alpha = 0.55f), glowColor = slateTheme.accent)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pointerInput(Unit) {
                                                detectDragGestures { change, drag ->
                                                    change.consume()
                                                    teleprompterOffsetX += drag.x
                                                    teleprompterOffsetY += drag.y
                                                }
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(AppIcons.DragHandleDots, contentDescription = null, tint = slateTheme.accent, modifier = Modifier.size(15.dp))
                                            Text(s.recTeleprompterLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = slateTheme.accent)
                                        }
                                        IconButton(onClick = { showTeleprompterOverlay = false }, modifier = Modifier.size(22.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = s.close, tint = slateTheme.muted, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                        Text(
                                            text = pendingRecordingConfig.teleprompterText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = slateTheme.text
                                        )
                                    }
                                }
                            }
                        }

                        // 3-2-1 Countdown Overlay
                        if (recordingCountdownSec > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x88000000))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {},
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = slateTheme.accent,
                                        shadowElevation = 16.dp,
                                        modifier = Modifier.size(110.dp)
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$recordingCountdownSec",
                                                color = Color.White,
                                                fontSize = 48.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            recordingCountdownJob?.cancel()
                                            recordingCountdownJob = null
                                            recordingCountdownSec = 0
                                        },
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Text("Cancel", color = Color.White)
                                    }
                                }
                            }
                        }

                        if (isClassRecording) {
                            val mins = recordingElapsedSec / 60L
                            val secs = recordingElapsedSec % 60L
                            val timeStr = String.format("%02d:%02d", mins, secs)
                            val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
                            val pulseAlpha by pulseTransition.animateFloat(
                                initialValue = 0.35f,
                                targetValue = 1.0f,
                                animationSpec = infiniteRepeatable(animation = tween(650), repeatMode = RepeatMode.Reverse),
                                label = "rec_dot_alpha"
                            )
                            val dockShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, slateTheme.radii.pillDp.dp)
                            val dockBorderCol = if (isClassRecordingPaused) Color(0xFFF59E0B) else Color(0xFFEF4444)

                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .then(statusBarMod)
                                    .offset { IntOffset(recDockOffsetX.roundToInt(), recDockOffsetY.roundToInt()) }
                                    .padding(top = if (importProgressMessage != null) 72.dp else 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = dockShape,
                                    color = Color.Transparent,
                                    contentColor = slateTheme.text,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .slateStyledSurface(shape = dockShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
                                        .slateBorderEffect(cornerRadiusDp = slateTheme.radii.pillDp.dp, borderColor = dockBorderCol, glowColor = dockBorderCol)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        // Drag handle
                                        Icon(
                                            AppIcons.DragHandleDots,
                                            contentDescription = "Drag Studio Dock",
                                            tint = slateTheme.muted,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .pointerInput(Unit) {
                                                    detectDragGestures { change, drag ->
                                                        change.consume()
                                                        recDockOffsetX += drag.x
                                                        recDockOffsetY += drag.y
                                                    }
                                                }
                                        )

                                        // Pulsing REC dot & Timer
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    (if (isClassRecordingPaused) Color(0xFFF59E0B) else Color(0xFFEF4444))
                                                        .copy(alpha = if (isClassRecordingPaused) 1f else pulseAlpha)
                                                )
                                        )
                                        Text(
                                            text = "${if (isClassRecordingPaused) "PAUSED" else "REC"} $timeStr",
                                            color = slateTheme.text,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )

                                        if (!recDockCollapsed) {
                                            if (pendingRecordingConfig.withAudio) {
                                                // Live VU Level Bar
                                                Box(
                                                    modifier = Modifier
                                                        .width(30.dp)
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(slateTheme.solidSurface2)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxHeight()
                                                            .fillMaxWidth(
                                                                if (isRecordingMicMuted || isClassRecordingPaused) 0f
                                                                else recordingMicLevelNorm.coerceIn(0.08f, 1f)
                                                            )
                                                            .background(
                                                                if (recordingMicLevelNorm > 0.72f) Color(0xFFEF4444) else Color(0xFF22C55E)
                                                            )
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val nextMuted = !isRecordingMicMuted
                                                        isRecordingMicMuted = nextMuted
                                                        classRecorder.setMicMuted(nextMuted)
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        if (isRecordingMicMuted) AppIcons.MicOff else AppIcons.Mic,
                                                        contentDescription = if (isRecordingMicMuted) s.recUnmuteMicLabel else s.recMuteMicLabel,
                                                        tint = if (isRecordingMicMuted) Color(0xFFEF4444) else slateTheme.text,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                // Quick Mic Gain Toggle
                                                Surface(
                                                    onClick = { showGainStrip = !showGainStrip },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (showGainStrip) slateTheme.accent.copy(alpha = 0.22f) else slateTheme.solidSurface2
                                                ) {
                                                    Text(
                                                        String.format(Locale.US, "%.1fx", liveMicGain),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (showGainStrip) slateTheme.accent else slateTheme.text,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }

                                            // Live Facecam PiP toggle (tap PiP preview directly to cycle corners)
                                            if (pendingRecordingConfig.facecamSource != FacecamSourceOption.NONE) {
                                                IconButton(
                                                    onClick = {
                                                        val nextVis = !livePipVisible
                                                        livePipVisible = nextVis
                                                        classRecorder.setLivePipEnabled(nextVis)
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        AppIcons.Videocam,
                                                        contentDescription = s.recPipToggleLabel,
                                                        tint = if (livePipVisible) slateTheme.accent else slateTheme.muted.copy(alpha = 0.45f),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            }

                                            // Clean Record Mode Toggle
                                            IconButton(
                                                onClick = { cleanRecordModeActive = !cleanRecordModeActive },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    if (cleanRecordModeActive) AppIcons.FullscreenExit else AppIcons.Fullscreen,
                                                    contentDescription = s.recCleanModeLabel,
                                                    tint = if (cleanRecordModeActive) slateTheme.accent else slateTheme.text,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }

                                            // Teleprompter Toggle (if script was provided)
                                            if (pendingRecordingConfig.teleprompterText.isNotBlank()) {
                                                IconButton(
                                                    onClick = { showTeleprompterOverlay = !showTeleprompterOverlay },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        AppIcons.Description,
                                                        contentDescription = s.recTeleprompterLabel,
                                                        tint = if (showTeleprompterOverlay) slateTheme.accent else slateTheme.text,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            }

                                            // Instant Annotated Page Snapshot
                                            IconButton(
                                                onClick = { scope.launch { captureAndSaveAnnotatedPageSnapshot() } },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    AppIcons.CameraAlt,
                                                    contentDescription = s.recSnapshotLabel,
                                                    tint = slateTheme.text,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }

                                            if (remoteConnected) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color(0x2216A34A)
                                                ) {
                                                    Text(
                                                        "0ms (${remoteRttMs}ms)",
                                                        color = Color(0xFF16A34A),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            if (pendingRecordingConfig.autoChaptersEnabled) {
                                                Surface(
                                                    onClick = {
                                                        customChapterInput = "Page ${activeRecordingPageIndex + 1} Key Point"
                                                        showCustomChapterDialog = true
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = slateTheme.solidSurface2
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(AppIcons.BookmarkAdd, contentDescription = null, tint = slateTheme.accent, modifier = Modifier.size(14.dp))
                                                        Text(s.recAddChapterLabel, style = MaterialTheme.typography.labelSmall, color = slateTheme.text)
                                                    }
                                                }
                                            }
                                        }

                                        IconButton(
                                            onClick = {
                                                if (isClassRecordingPaused) {
                                                    classRecorder.resume()
                                                    isClassRecordingPaused = false
                                                } else {
                                                    classRecorder.pause()
                                                    isClassRecordingPaused = true
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                if (isClassRecordingPaused) AppIcons.PlayArrow else AppIcons.Pause,
                                                contentDescription = if (isClassRecordingPaused) "Resume" else "Pause",
                                                tint = slateTheme.text,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                recDockCollapsed = !recDockCollapsed
                                                if (recDockCollapsed) showGainStrip = false
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                if (recDockCollapsed) AppIcons.ChevronRight else AppIcons.ExpandMore,
                                                contentDescription = "Collapse/Expand",
                                                tint = slateTheme.muted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        Surface(
                                            onClick = { stopAndSaveClassRecording() },
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFDC2626)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .background(Color.White, RoundedCornerShape(2.dp))
                                                )
                                                Text(
                                                    "Stop",
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                // Expandable live Mic Gain mini slider bar
                                if (!recDockCollapsed && showGainStrip && pendingRecordingConfig.withAudio) {
                                    val gainShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, 12.dp)
                                    Surface(
                                        shape = gainShape,
                                        color = Color.Transparent,
                                        contentColor = slateTheme.text,
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .width(240.dp)
                                            .slateStyledSurface(shape = gainShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
                                            .slateBorderEffect(cornerRadiusDp = 12.dp, borderColor = slateTheme.dockBorder, glowColor = slateTheme.accent)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                "${s.recMicGainLabel} ${String.format(Locale.US, "%.1fx", liveMicGain)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Slider(
                                                value = liveMicGain,
                                                onValueChange = {
                                                    liveMicGain = it
                                                    classRecorder.setMicGain(it)
                                                },
                                                valueRange = 0.5f..2.0f,
                                                modifier = Modifier.weight(1f).height(26.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Resizable Sidebar Docked on Right
                    if (isWideScreen && !isFullscreen && showThumbnailSidebar && !presentationMode && !readOnly && !(isClassRecording && cleanRecordModeActive) && sidebarOnRight) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        sidebarWidthDp = (sidebarWidthDp - dragAmount.x / density).coerceIn(130f, 300f)
                                    }
                                }
                        )
                        key(currentDoc.id) {
                            PowerPointThumbnailSidebar(
                            pdfFile = renderSourceFile,
                            pageCount = pageCount,
                            currentPageIndex = currentPageIndex,
                            annotations = annotations,
                            renderCache = activeVm.renderCache,
                            pdfPageRevision = pdfPageRevision,
                            nightMode = nightMode,
                            isBangla = settings.language == com.example.core.i18n.AppLanguage.BANGLA,
                            hasClipboard = hasPageClipboard,
                            pageAspectRatios = pageAspectRatios,
                            pageBackgrounds = pageBackgrounds,
                            bookmarkedPages = bookmarkedPages,
                            onSelectPage = { activeVm.onPageSelected(it) },
                            onDeletePages = { activeVm.deletePages(it) },
                            onDuplicatePages = { activeVm.duplicatePages(it) },
                            onRotatePages = { idxSet, deg -> activeVm.rotatePages(idxSet, deg) },
                            onReorderPages = { newOrder, focusNewIdx -> activeVm.reorderPages(newOrder, focusNewIdx) },
                            onAddBlankPageAt = { pos, tpl -> activeVm.addBlankPage(pos, tpl) },
                            onImportPdfAt = { pos -> showMergeDialogAt = pos },
                            onExportSinglePage = { p -> activeVm.exportAsImages(true, true, p) },
                            onToggleDockSide = { sidebarOnRight = !sidebarOnRight },
                            onAddBookmark = { p -> activeVm.onPageSelected(p); activeVm.addBookmarkOnCurrentPage("Page ${p + 1}") },
                            onCopyPage = { activeVm.copyOrCutPage(it, false) },
                            onCutPage = { activeVm.copyOrCutPage(it, true) },
                            onCopyPages = { activeVm.copyOrCutPages(it, false) },
                            onCutPages = { activeVm.copyOrCutPages(it, true) },
                            onPastePageAfter = { activeVm.pasteCopiedPageAfter(it) },
                            onExtractPages = { list -> activeVm.extractPagesAsNewDocument(list, "AppNote_${currentDoc.name}") },
                            onSendPagesToFile = { list -> activeVm.exportPagesWithFormat(list, "PDF", shareAfter = false) },
                            onSharePages = { activeVm.sharePages(it) },
                            onExportPagesWithFormat = { pages, fmt, shareAfter -> activeVm.exportPagesWithFormat(pages, fmt, shareAfter) },
                            onCloseDrawer = { showThumbnailSidebar = false },
                            isFullscreen = isFullscreen,
                            modifier = Modifier.width(sidebarWidthDp.dp)
                        )
                        }
                    }
                }

                // Slide-in Thumbnail Sidebar Overlay (Small screens or Fullscreen toggle)
                if (showThumbnailSidebar && !presentationMode && !readOnly && !(isClassRecording && cleanRecordModeActive) && (!isWideScreen || isFullscreen)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showThumbnailSidebar = false }
                    ) {
                        Box(
                            modifier = Modifier
                                .align(if (sidebarOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                                .clickable(enabled = false) {}
                        ) {
                            key(currentDoc.id) {
                                PowerPointThumbnailSidebar(
                                pdfFile = renderSourceFile,
                                pageCount = pageCount,
                                currentPageIndex = currentPageIndex,
                                annotations = annotations,
                                renderCache = activeVm.renderCache,
                                pdfPageRevision = pdfPageRevision,
                                nightMode = nightMode,
                                isBangla = settings.language == com.example.core.i18n.AppLanguage.BANGLA,
                                hasClipboard = hasPageClipboard,
                                pageAspectRatios = pageAspectRatios,
                                pageBackgrounds = pageBackgrounds,
                                bookmarkedPages = bookmarkedPages,
                                onSelectPage = { activeVm.onPageSelected(it) },
                                onDeletePages = { activeVm.deletePages(it) },
                                onDuplicatePages = { activeVm.duplicatePages(it) },
                                onRotatePages = { idxSet, deg -> activeVm.rotatePages(idxSet, deg) },
                                onReorderPages = { newOrder, focusNewIdx -> activeVm.reorderPages(newOrder, focusNewIdx) },
                                onAddBlankPageAt = { pos, tpl -> activeVm.addBlankPage(pos, tpl) },
                                onImportPdfAt = { pos -> showThumbnailSidebar = false; showMergeDialogAt = pos },
                                onExportSinglePage = { p -> activeVm.exportAsImages(true, true, p) },
                                onToggleDockSide = { sidebarOnRight = !sidebarOnRight },
                                onAddBookmark = { p -> activeVm.onPageSelected(p); activeVm.addBookmarkOnCurrentPage("Page ${p + 1}") },
                                onCopyPage = { activeVm.copyOrCutPage(it, false) },
                                onCutPage = { activeVm.copyOrCutPage(it, true) },
                                onCopyPages = { activeVm.copyOrCutPages(it, false) },
                                onCutPages = { activeVm.copyOrCutPages(it, true) },
                                onPastePageAfter = { activeVm.pasteCopiedPageAfter(it) },
                                onExtractPages = { list -> activeVm.extractPagesAsNewDocument(list, "AppNote_${currentDoc.name}") },
                                onSendPagesToFile = { list -> activeVm.exportPagesWithFormat(list, "PDF", shareAfter = false) },
                                onSharePages = { activeVm.sharePages(it) },
                                onExportPagesWithFormat = { pages, fmt, shareAfter -> activeVm.exportPagesWithFormat(pages, fmt, shareAfter) },
                                onCloseDrawer = { showThumbnailSidebar = false },
                                isFullscreen = isFullscreen,
                                modifier = Modifier.width(overlaySidebarWidth)
                            )
                            }
                        }
                    }
                }
            }
        }

        // Global outside-tap dismissal scrim + anchored popups at root BoxWithConstraints
        val hasRootOverlayPopup = (showMainMenu || showTreasureBox || openPopup != EditorPopupType.NONE || editingTextBox != null) && !presentationMode && !readOnly
        if (hasRootOverlayPopup) {
            val panelBottomOffset = if (isPhone) 104.dp else 58.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showMainMenu = false
                        showTreasureBox = false
                        openPopup = EditorPopupType.NONE
                        editingTextBox = null
                    }
            )
            if (showTreasureBox) {
                TreasureBoxPanel(
                    activeSpotlight = toolSpotlight,
                    activeTimer = toolTimer,
                    activeCalc = toolCalculator,
                    onInsertResource = { item ->
                        activeVm.insertResourceObject(item.id, 0.5f, 0.5f, item.defaultColorArgb)
                        showTreasureBox = false
                    },
                    onToggleSpotlight = { toolSpotlight = !toolSpotlight },
                    onToggleTimer = { toolTimer = !toolTimer },
                    onToggleCalc = { toolCalculator = !toolCalculator },
                    onDismiss = { showTreasureBox = false },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .then(navBarMod)
                        .padding(start = 8.dp, bottom = panelBottomOffset)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }
            if (showMainMenu) {
                MozaMainMenuPopup(
                    isFullscreen = isFullscreen,
                    isSaved = !hasUnsavedChanges,
                    onImport = { showMainMenu = false; showMergeDialogAt = pageCount },
                    onOpenExport = { showMainMenu = false; showExportDialog = true },
                    onExportFlattenedPdf = {
                        showMainMenu = false
                        val stem = currentDoc.name.removeSuffix(".pdf").ifBlank { "Note" }
                        exportFlattenedLauncher.launch("${stem}_flattened.pdf")
                    },
                    onSave = { showMainMenu = false; activeVm.saveDocument(isAutoSave = false, showProgressDialog = true) },
                    onSendToDevice = {
                        showMainMenu = false
                        activeVm.prepareCurrentSlateForTransfer { _, slateFile ->
                            com.example.sync.SlatePackageManager.shareSlateFile(context, slateFile)
                        }
                    },
                    onOpenPageLayout = { showMainMenu = false; showPageLayoutDialog = true },
                    onModeFullscreen = {
                        showMainMenu = false
                        val next = !isFullscreen
                        isFullscreen = next
                        mainViewModel.setEditorFullscreen(next)
                    },
                    onModeDesktopOverlay = {
                        showMainMenu = false
                        launchDesktopOverlay()
                    },
                    onDismiss = { showMainMenu = false },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .then(navBarMod)
                        .padding(start = 8.dp, bottom = panelBottomOffset)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }
            if (openPopup != EditorPopupType.NONE && !readOnly) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .then(navBarMod)
                        .imePadding()
                        .padding(start = 12.dp, end = 12.dp, bottom = panelBottomOffset)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    AnchoredToolOptionsPopup(
                        popupType = openPopup,
                        penStyle = penStyle,
                        highlighterMode = highlighterMode,
                        eraserIsPixel = eraserIsPixel,
                        eraserSize = eraserSize,
                        erasePen = erasePen,
                        eraseHighlighter = eraseHighlighter,
                        eraseShape = eraseShape,
                        eraseText = eraseText,
                        eraseImage = eraseImage,
                        eraseSticker = eraseSticker,
                        eraseStickyNote = eraseStickyNote,
                        eraseLink = eraseLink,
                        eraseStamp = eraseStamp,
                        eraseSignature = eraseSignature,
                        eraseOther = eraseOther,
                        laserColorArgb = laserColorArgb,
                        laserWidth = laserWidth,
                        laserFadeSec = laserFadeSec,
                        laserPointOnly = laserPointOnly,
                        laserBlink = laserBlink,
                        shapeKind = shapeKind,
                        dashStyle = dashStyle,
                        activeColor = if (openPopup == EditorPopupType.TEXT) textColorArgb else activeColor,
                        fillColor = fillColor,
                        shapeFillOpacity = shapeFillOpacity,
                        shapeShowCenterPoint = shapeShowCenterPoint,
                        shapeShowIncircle = shapeShowIncircle,
                        shapeShowCircumcircle = shapeShowCircumcircle,
                        shapeAutoMode = shapeAutoMode,
                        strokeWidth = strokeWidth,
                        opacity = opacity,
                        hlWaveAmplitude = hlWaveAmplitude,
                        isFullscreen = isFullscreen,
                        selectIsLasso = selectIsLasso,
                        selectionMode = selectionMode,
                        textFontChoice = textFontChoice,
                        textSizeSp = textSizeSp,
                        textBold = textBold,
                        textItalic = textItalic,
                        textUnderline = textUnderline,
                        textAlign = textAlign,
                        textVerticalAlign = textVerticalAlign,
                        textBoxBgArgb = textBoxBgArgb,
                        textHighlightColorArgb = textHighlightColorArgb,
                        textBoxBgOpacity = textBoxBgOpacity,
                        textBoxBorderColorArgb = textBoxBorderColorArgb,
                        textBoxBorderWidth = textBoxBorderWidth,
                        smoothingEnabled = settings.handwritingSmoothing,
                        shapeRecognitionEnabled = settings.shapeRecognition,
                        penCustomColors = penCustomColors,
                        highlighterCustomColors = hlCustomColors,
                        laserCustomColors = laserCustomColors,
                        shapeStrokeCustomColors = shapeStrokeCustomColors,
                        shapeFillCustomColors = shapeFillCustomColors,
                        textCustomColors = textCustomColors,
                        textHighlightCustomColors = textHighlightCustomColors,
                        textBgCustomColors = textBgCustomColors,
                        textBorderCustomColors = textBorderCustomColors,
                        onAddCustomColor = { target, col -> activeVm.addToolCustomColor(target, col) },
                        onRemoveCustomColor = { target, col -> activeVm.removeToolCustomColor(target, col) },
                        onResetQuickPalette = { target -> activeVm.resetToolQuickPalette(target) },
                        onSelectPenStyle = { activeVm.setPenStyle(it) },
                        onSelectHighlighterMode = { activeVm.setHighlighterMode(it) },
                        onSetEraserPixel = { activeVm.setEraserMode(it) },
                        onEraserSizeChange = { activeVm.setEraserSize(it) },
                        onToggleEraserFilter = { cat ->
                            when (cat) {
                                "PEN" -> activeVm.setEraserFilters(pen = !erasePen)
                                "HIGHLIGHTER" -> activeVm.setEraserFilters(highlighter = !eraseHighlighter)
                                "SHAPE" -> activeVm.setEraserFilters(shape = !eraseShape)
                                "TEXT" -> activeVm.setEraserFilters(text = !eraseText)
                                "IMAGE" -> activeVm.setEraserFilters(image = !eraseImage)
                                "STICKER" -> activeVm.setEraserFilters(sticker = !eraseSticker)
                                "STICKY_NOTE" -> activeVm.setEraserFilters(stickyNote = !eraseStickyNote)
                                "LINK" -> activeVm.setEraserFilters(link = !eraseLink)
                                "STAMP" -> activeVm.setEraserFilters(stamp = !eraseStamp)
                                "SIGNATURE" -> activeVm.setEraserFilters(signature = !eraseSignature)
                                "OTHER" -> activeVm.setEraserFilters(other = !eraseOther)
                            }
                        },
                        onClearCurrentPage = { showClearMenuConfirm = false },
                        onLaserConfigChange = { c, w, f, po, bl -> activeVm.setLaserConfig(c, w, f, po, bl) },
                        onSelectShapeKind = { activeVm.setShapeKind(it) },
                        onSelectDashStyle = { activeVm.setDashStyle(it) },
                        onShapeFillOpacityChange = { activeVm.setShapeFillOpacity(it) },
                        onToggleShapeGeometry = { activeVm.toggleShapeGeometry(it) },
                        onToggleShapeAutoMode = { activeVm.toggleShapeAutoMode() },
                        onColorChange = {
                            if (openPopup == EditorPopupType.TEXT) activeVm.setTextColorArgb(it)
                            else activeVm.setColor(it)
                        },
                        onFillColorChange = { activeVm.setFillColor(it) },
                        onOpenCustomColorPicker = { _ -> showColorPicker = true },
                        onStrokeWidthChange = { activeVm.setStrokeWidth(it) },
                        onOpacityChange = { activeVm.setOpacity(it) },
                        onHlWaveAmplitudeChange = { activeVm.setHighlighterWaveAmplitude(it) },
                        onToggleSmoothing = { mainViewModel.setHandwritingSmoothing(!settings.handwritingSmoothing) },
                        onToggleShapeRecognition = { mainViewModel.setShapeRecognition(!settings.shapeRecognition) },
                        onSetTextFont = { activeVm.setTextFontChoice(it) },
                        onSetTextSize = { activeVm.setTextSizeSp(it) },
                        onToggleTextBold = { activeVm.setTextBold(!textBold) },
                        onToggleTextItalic = { activeVm.setTextItalic(!textItalic) },
                        onToggleTextUnderline = { activeVm.setTextUnderline(!textUnderline) },
                        onSetTextAlign = { activeVm.setTextAlign(it) },
                        onSetTextVerticalAlign = { activeVm.setTextVerticalAlign(it) },
                        onSetTextBoxBg = { activeVm.setTextBoxBgArgb(it) },
                        onSetTextHighlightColor = { activeVm.setTextHighlightColorArgb(it) },
                        onSetTextBoxBgOpacity = { activeVm.setTextBoxBgOpacity(it) },
                        onSetTextBoxBorderColor = { activeVm.setTextBoxBorderColorArgb(it) },
                        onSetTextBoxBorderWidth = { activeVm.setTextBoxBorderWidth(it) },
                        onSetSelectLasso = { activeVm.setSelectLassoMode(it) },
                        onSetSelectionMode = { activeVm.setSelectionMode(it) },
                        onSelectAllOnPage = { activeVm.selectAllOnCurrentPage() },
                        onActivateInsertTool = { tool ->
                            if (tool == EditorTool.FORM_FILL) {
                                openPopup = EditorPopupType.NONE
                                showFormFieldsDialog = true
                            } else if (tool == EditorTool.IMAGE) {
                                pendingTapCoords = 0.5f to 0.5f
                                pendingTapPageIndex = currentPageIndex
                                activeVm.setTool(EditorTool.IMAGE)
                                showImageSourceDialog = true
                            } else {
                                activeVm.setTool(tool)
                            }
                        },
                        onStartClassRecording = {
                            openPopup = EditorPopupType.NONE
                            showRecordingSetupDialog = true
                        },
                        onDismiss = { openPopup = EditorPopupType.NONE }
                    )
                }
            }
            editingTextBox?.let { (nx, ny, existing) ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .then(navBarMod)
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    UnifiedTextStylePopup(
                        title = if (existing == null) "New Text Box" else "Edit Text Box",
                        showTextInput = true,
                        initialText = existing?.text ?: "",
                        fontChoice = existing?.fontChoice ?: textFontChoice,
                        sizeSp = existing?.fontSizeSp ?: textSizeSp,
                        textColorArgb = existing?.colorArgb ?: textColorArgb,
                        textBold = existing?.isBold ?: textBold,
                        textItalic = existing?.isItalic ?: textItalic,
                        textUnderline = existing?.isUnderline ?: textUnderline,
                        textAlign = existing?.textAlign ?: textAlign,
                        textVerticalAlign = existing?.textVerticalAlign ?: textVerticalAlign,
                        textHighlightColorArgb = existing?.textHighlightColorArgb ?: textHighlightColorArgb,
                        boxBgArgb = existing?.boxBgColorArgb ?: textBoxBgArgb,
                        boxBgOpacity = existing?.boxBgOpacity ?: textBoxBgOpacity,
                        boxBorderArgb = existing?.boxBorderColorArgb ?: textBoxBorderColorArgb,
                        boxBorderWidth = existing?.boxBorderWidth ?: textBoxBorderWidth,
                        isFullscreen = isFullscreen,
                        customTextColors = textCustomColors,
                        customHighlightColors = textHighlightCustomColors,
                        customBgColors = textBgCustomColors,
                        customBorderColors = textBorderCustomColors,
                        onAddCustomColor = { target, col -> activeVm.addToolCustomColor(target, col) },
                        onSetVerticalAlign = { vAl -> activeVm.setTextVerticalAlign(vAl) },
                        onVoiceInputRequest = { requestBanglaVoice(it) },
                        voiceLangMode = voiceLangMode,
                        onSelectVoiceLangMode = { mode ->
                            voiceLangMode = mode
                            if (voiceListeningActive) {
                                startContinuousVoiceInternal()
                            }
                        },
                        voiceListening = voiceListeningActive,
                        voicePaused = voicePaused,
                        voiceRms = voiceRms,
                        voicePartialText = voicePartialText,
                        voiceErrorText = voiceErrorText,
                        onPauseVoice = { pauseContinuousVoice() },
                        onResumeVoice = { resumeContinuousVoice() },
                        onStopVoice = { stopContinuousVoice() },
                        onConfirmTextBox = { txt, font, sizeSp, bold, italic, underline, align, textCol, highlightCol, bg, bgOp, border, borderW, vAlign ->
                            stopContinuousVoice()
                            val pAsp = pageAspectRatios.getOrNull(editingTextBoxPage)?.coerceIn(0.45f, 2.2f) ?: 0.707f
                            val existingWidthNorm = existing?.let { kotlin.math.abs(it.right - it.left).coerceAtLeast(0.06f) }
                            val existingHeightNorm = existing?.let { kotlin.math.abs(it.bottom - it.top).coerceAtLeast(0.03f) }
                            val (fitL, fitT, fitR, fitB) = computeFittedTextBoxBounds(
                                text = txt,
                                fontSizeSp = sizeSp,
                                isBold = bold,
                                isItalic = italic,
                                pageAspect = pAsp,
                                anchorLeft = existing?.left ?: nx,
                                anchorTop = existing?.top ?: ny,
                                existingWidthNorm = existingWidthNorm,
                                existingHeightNorm = existingHeightNorm
                            )
                            if (existing != null) {
                                activeVm.updateSingleAnnotation(
                                    existing.copy(
                                        text = txt,
                                        fontChoice = font,
                                        fontSizeSp = sizeSp.coerceIn(4f, 140f),
                                        isBold = bold,
                                        isItalic = italic,
                                        isUnderline = underline,
                                        textAlign = align,
                                        textVerticalAlign = vAlign,
                                        colorArgb = textCol,
                                        textHighlightColorArgb = highlightCol,
                                        boxBgColorArgb = bg,
                                        boxBgOpacity = bgOp,
                                        boxBorderColorArgb = border,
                                        boxBorderWidth = borderW,
                                        left = fitL,
                                        top = fitT,
                                        right = fitR,
                                        bottom = fitB
                                    )
                                )
                            } else {
                                activeVm.addAndSelectAnnotation(
                                    PageAnnotation(
                                        id = UUID.randomUUID().toString(),
                                        pageIndex = editingTextBoxPage,
                                        type = AnnotationType.TEXT_BOX,
                                        colorArgb = textCol,
                                        left = fitL,
                                        top = fitT,
                                        right = fitR,
                                        bottom = fitB,
                                        text = txt,
                                        fontChoice = font,
                                        fontSizeSp = sizeSp.coerceIn(4f, 140f),
                                        isBold = bold,
                                        isItalic = italic,
                                        isUnderline = underline,
                                        textAlign = align,
                                        textVerticalAlign = vAlign,
                                        textHighlightColorArgb = highlightCol,
                                        boxBgColorArgb = bg,
                                        boxBgOpacity = bgOp,
                                        boxBorderColorArgb = border,
                                        boxBorderWidth = borderW
                                    )
                                )
                            }
                            editingTextBox = null
                        },
                        onDismiss = {
                            stopContinuousVoice()
                            editingTextBox = null
                        }
                    )
                }
            }
        }

        // Fixed Bottom Center floating Shape Style bar above IME/nav bar so edits stay stable
        editingShapeGeometry?.let { targetRef ->
            val liveShape = annotations.find { it.id == targetRef.id } ?: targetRef
            val pAspect = pageAspectRatios.getOrNull(liveShape.pageIndex) ?: 0.707f
            val shapeBoxMod = Modifier
                .align(Alignment.BottomCenter)
                .then(navBarMod)
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
            Box(modifier = shapeBoxMod) {
                ShapeEditDialog(
                    ann = liveShape,
                    pageAspect = pAspect,
                    customStrokeColors = shapeStrokeCustomColors,
                    customFillColors = shapeFillCustomColors,
                    isFullscreen = isFullscreen,
                    onAddCustomColor = { target, col -> activeVm.addToolCustomColor(target, col) },
                    onApply = { newDash, newStrokeCol, newStrokeW, newFillCol, newFillOp, showCenter, centerCol, showIn, inCol, inDash, inW, showCirc, circCol, circDash, circW ->
                        activeVm.updateSingleAnnotation(
                            liveShape.copy(
                                dashStyle = newDash,
                                colorArgb = newStrokeCol,
                                strokeWidth = newStrokeW,
                                fillColorArgb = newFillCol,
                                fillOpacity = newFillOp,
                                showCenterPoint = showCenter,
                                centerPointColorArgb = centerCol,
                                showIncircle = showIn,
                                incircleColorArgb = inCol,
                                incircleDashStyle = inDash,
                                incircleStrokeWidth = inW,
                                showCircumcircle = showCirc,
                                circumcircleColorArgb = circCol,
                                circumcircleDashStyle = circDash,
                                circumcircleStrokeWidth = circW
                            )
                        )
                    },
                    onDismiss = { editingShapeGeometry = null }
                )
            }
        }
        }
    }

    // --- Dialog Wiring ---
    finishedRecordingPrompt?.let { recOut ->
        var recName by remember(recOut.displayName) { mutableStateOf("") }
        val clipboard = LocalClipboardManager.current
        SlateAlertDialog(
            onDismissRequest = {
                finishedRecordingPrompt = null
                scope.launch { snackbarHostState.showSnackbar("Saved recording: Movies/SLATE/${recOut.displayName}") }
            },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text("Recording Saved (${recOut.durationSec}s)")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saved to Movies/SLATE", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = recName,
                        onValueChange = { recName = it },
                        label = { Text("Recording File Name") },
                        placeholder = { Text(recOut.displayName.removeSuffix(".mp4"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (recOut.chaptersText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = slateTheme.solidSurface2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Chapters (.txt & .srt saved)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    TextButton(onClick = {
                                        clipboard.setText(AnnotatedString(recOut.chaptersText))
                                        scope.launch { snackbarHostState.showSnackbar("Chapters copied") }
                                    }) { Text("Copy", style = MaterialTheme.typography.labelSmall) }
                                }
                                Text(
                                    recOut.chaptersText,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            finishedRecordingPrompt = null
                            showRecordingsLibraryDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Preview / Trim / Share in Library")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val requestedName = recName.trim()
                    finishedRecordingPrompt = null
                    scope.launch {
                        val finalOut = if (requestedName.isNotBlank() && requestedName != recOut.displayName.removeSuffix(".mp4")) {
                            classRecorder.renameSavedRecording(recOut, requestedName)
                        } else recOut
                        snackbarHostState.showSnackbar("Saved recording: Movies/SLATE/${finalOut.displayName}")
                    }
                }) { Text(s.confirm) }
            },
            dismissButton = {
                TextButton(onClick = {
                    finishedRecordingPrompt = null
                    scope.launch { snackbarHostState.showSnackbar("Saved recording: Movies/SLATE/${recOut.displayName}") }
                }) { Text(s.close) }
            }
        )
    }

    if (pendingCrashDraft != null) {
        SlateAlertDialog(
            onDismissRequest = { activeVm.discardCrashDraft() },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text(s.crashRecoveryTitle)
            },
            text = { Text(s.crashRecoveryPromptShort) },
            confirmButton = { Button(onClick = { activeVm.recoverCrashDraft() }) { Text(s.recoverDraft) } },
            dismissButton = { TextButton(onClick = { activeVm.discardCrashDraft() }) { Text(s.discardDraft) } }
        )
    }

    pendingSaveAsFallback?.let { fallback ->
        val isImageDoc = currentDoc.mimeType.startsWith("image/", ignoreCase = true)
        val mediaOriginUri = currentDoc.originUri
            ?.takeIf { it.startsWith("content://media/", ignoreCase = true) }
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
        SlateAlertDialog(
            onDismissRequest = { pendingSaveAsFallback = null },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text(s.allFilesPermissionTitle)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasAllFilesAccess) {
                        Button(
                            onClick = {
                                val appPermIntent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(appPermIntent) }.onFailure {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(s.grantAllFilesAccess) }
                    }
                    if (isImageDoc && mediaOriginUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        OutlinedButton(
                            onClick = {
                                pendingSaveAsFallback = null
                                runCatching {
                                    val pi = MediaStore.createWriteRequest(context.contentResolver, listOf(mediaOriginUri))
                                    mediaWriteRequestLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                                }.onFailure {
                                    grantFileWriteLauncher.launch(arrayOf("image/*"))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(s.grantWriteAccessFile) }
                    } else {
                        OutlinedButton(
                            onClick = {
                                pendingSaveAsFallback = null
                                grantFileWriteLauncher.launch(arrayOf(if (isImageDoc) "image/*" else "application/pdf"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(s.grantWriteAccessFile) }
                    }
                    OutlinedButton(
                        onClick = {
                            pendingSaveAsFallback = null
                            grantFolderTreeLauncher.launch(null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.grantFolderAccess) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    pendingSaveAsFallback = null
                    launchSaveAsCopy()
                }) { Text(s.saveAsCopy) }
            },
            dismissButton = {
                TextButton(onClick = { pendingSaveAsFallback = null }) { Text(s.cancel) }
            }
        )
    }

    if (showCustomChapterDialog) {
        SlateAlertDialog(
            onDismissRequest = { showCustomChapterDialog = false },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = { Text(s.recCustomChapterTitle, style = MaterialTheme.typography.titleMedium) },
            text = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                OutlinedTextField(
                    value = customChapterInput,
                    onValueChange = { customChapterInput = it },
                    placeholder = { Text(s.recCustomChapterHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val lbl = customChapterInput.trim().ifBlank { "Page ${activeRecordingPageIndex + 1}" }
                        classRecorder.addChapterMarker(lbl)
                        showCustomChapterDialog = false
                        val mins = recordingElapsedSec / 60L
                        val secs = recordingElapsedSec % 60L
                        val ts = String.format("%02d:%02d", mins, secs)
                        scope.launch { snackbarHostState.showSnackbar("Chapter '$lbl' added at $ts") }
                    },
                    shape = RoundedCornerShape(10.dp)
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomChapterDialog = false }) { Text(s.cancel) }
            }
        )
    }

    if (showRecordingSetupDialog) {
        ClassRecordingSetupDialog(
            initialConfig = pendingRecordingConfig,
            remoteReceiver = remoteCamReceiver,
            isFullscreen = isFullscreen,
            onStartRecording = { cfg ->
                startClassRecordingWithPermission(cfg)
            },
            onOpenSenderMode = { showSenderModeDialog = true },
            onOpenRecordingsLibrary = { showRecordingsLibraryDialog = true },
            onDismiss = { showRecordingSetupDialog = false }
        )
    }

    if (showSenderModeDialog) {
        RemoteCamSenderDialog(
            isFullscreen = isFullscreen,
            onDismiss = { showSenderModeDialog = false }
        )
    }

    if (showRecordingsLibraryDialog) {
        RecordingsLibraryDialog(
            isFullscreen = isFullscreen,
            onDismiss = { showRecordingsLibraryDialog = false }
        )
    }

    SaveProgressModalDialog(progressPercent = saveProgressPercent, isFullscreen = isFullscreen)

    if (showColorPicker) {
        ColorPickerDialog(
            initialColorArgb = activeColor,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = activeTool == EditorTool.HIGHLIGHTER,
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onSelectColor = { chosen ->
                val target = when (activeTool) {
                    EditorTool.HIGHLIGHTER -> PaletteTarget.HIGHLIGHTER
                    EditorTool.LASER_POINTER -> PaletteTarget.LASER
                    else -> PaletteTarget.PEN
                }
                activeVm.addToolCustomColor(target, chosen)
                activeVm.setColor(chosen)
            },
            onDismiss = { showColorPicker = false }
        )
    }

    if (showImageSourceDialog) {
        ImageSourcePickerDialog(
            isFullscreen = isFullscreen,
            onPickGallery = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onOpenCamera = { showCameraPhotoCapture = true },
            onDismiss = { showImageSourceDialog = false }
        )
    }
    if (showSignaturePicker) {
        SavedSignaturesPickerDialog(
            signatures = savedSignatures,
            isFullscreen = isFullscreen,
            onSelectSignature = { sig ->
                val pts = runCatching { Json.decodeFromString<List<com.example.model.StrokePoint>>(sig.pointsJson) }.getOrDefault(emptyList())
                val (nx, ny) = pendingTapCoords
                activeVm.addAndSelectAnnotation(
                    PageAnnotation(
                        id = UUID.randomUUID().toString(), pageIndex = pendingTapPageIndex, type = AnnotationType.SIGNATURE,
                        colorArgb = 0xFF2563EB.toInt(), left = (nx - 0.14f).coerceIn(0f, 0.72f), top = (ny - 0.06f).coerceIn(0f, 0.85f),
                        right = (nx + 0.14f).coerceIn(0.2f, 1f), bottom = (ny + 0.06f).coerceIn(0.1f, 1f), points = pts
                    )
                )
            },
            onDrawNew = { showSignaturePad = true },
            onDismiss = { showSignaturePicker = false }
        )
    }
    if (showSignaturePad) {
        SignaturePadDialog(
            isFullscreen = isFullscreen,
            onSaveSignature = { name, pts ->
                scope.launch { mainViewModel.repository.saveSignature(name, Json.encodeToString(pts)) }
                val (nx, ny) = pendingTapCoords
                activeVm.addAndSelectAnnotation(
                    PageAnnotation(
                        id = UUID.randomUUID().toString(), pageIndex = pendingTapPageIndex, type = AnnotationType.SIGNATURE,
                        colorArgb = 0xFF2563EB.toInt(), left = (nx - 0.14f).coerceIn(0f, 0.72f), top = (ny - 0.06f).coerceIn(0f, 0.85f),
                        right = (nx + 0.14f).coerceIn(0.2f, 1f), bottom = (ny + 0.06f).coerceIn(0.1f, 1f), points = pts
                    )
                )
            },
            onDismiss = { showSignaturePad = false }
        )
    }
    stampStickerMode?.let { isStamp ->
        StampAndStickerDialog(
            isStamp = isStamp,
            isFullscreen = isFullscreen,
            onSelectStamp = { st ->
                val (nx, ny) = pendingTapCoords
                activeVm.addAndSelectAnnotation(
                    PageAnnotation(
                        id = UUID.randomUUID().toString(), pageIndex = pendingTapPageIndex, type = AnnotationType.STAMP,
                        colorArgb = if (st == StampKind.APPROVED) 0xFF16A34A.toInt() else 0xFFDC2626.toInt(),
                        left = (nx - 0.12f).coerceIn(0f, 0.75f), top = (ny - 0.04f).coerceIn(0f, 0.9f),
                        right = (nx + 0.12f).coerceIn(0.2f, 1f), bottom = (ny + 0.04f).coerceIn(0.1f, 1f),
                        stampKind = st,
                        // DATE stamp text is frozen at insert time; it must not change tomorrow.
                        text = if (st == StampKind.DATE) {
                            java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
                                .format(java.util.Date())
                        } else st.name
                    )
                )
            },
            onSelectSticker = { sym ->
                val (nx, ny) = pendingTapCoords
                val isEmojiSticker = sym.any { ch -> ch.isSurrogate() || ch.code > 0x2600 }
                activeVm.addAndSelectAnnotation(
                    PageAnnotation(
                        id = UUID.randomUUID().toString(),
                        pageIndex = pendingTapPageIndex,
                        type = AnnotationType.STICKER,
                        colorArgb = if (isEmojiSticker) 0 else activeColor,
                        // Centred on the tap, same anchor rule as stamp/signature.
                        left = (nx - 0.04f).coerceIn(0f, 0.92f),
                        top = (ny - 0.04f).coerceIn(0f, 0.92f),
                        right = (nx + 0.04f).coerceIn(0.08f, 1f),
                        bottom = (ny + 0.04f).coerceIn(0.08f, 1f),
                        text = sym,
                        stickerIconName = sym
                    )
                )
            },
            onDismiss = { stampStickerMode = null }
        )
    }
    croppingImageAnn?.let { imgAnn ->
        ImageCropDialog(
            ann = imgAnn,
            isFullscreen = isFullscreen,
            onDismiss = { croppingImageAnn = null },
            onApplyCrop = { cl, ct, cr, cb ->
                val bounds = computeCroppedImageNormBounds(
                    imgAnn = imgAnn,
                    cl = cl,
                    ct = ct,
                    cr = cr,
                    cb = cb,
                    pageAspect = pageAspectRatios.getOrNull(imgAnn.pageIndex)?.coerceIn(0.45f, 2.2f) ?: 0.707f
                )
                activeVm.updateSingleAnnotation(
                    imgAnn.copy(
                        cropLeft = cl,
                        cropTop = ct,
                        cropRight = cr,
                        cropBottom = cb,
                        left = bounds.first,
                        top = bounds.second,
                        right = bounds.third,
                        bottom = bounds.fourth
                    )
                )
            },
            onApplyProEdit = { cl, ct, cr, cb, rot, str, fx, fy, flt, br, co, sat, shp, crDp, bwDp, bc, op ->
                val bounds = computeCroppedImageNormBounds(
                    imgAnn = imgAnn,
                    cl = cl,
                    ct = ct,
                    cr = cr,
                    cb = cb,
                    pageAspect = pageAspectRatios.getOrNull(imgAnn.pageIndex)?.coerceIn(0.45f, 2.2f) ?: 0.707f
                )
                activeVm.updateSingleAnnotation(
                    imgAnn.copy(
                        cropLeft = cl,
                        cropTop = ct,
                        cropRight = cr,
                        cropBottom = cb,
                        left = bounds.first,
                        top = bounds.second,
                        right = bounds.third,
                        bottom = bounds.fourth,
                        rotationDeg = rot,
                        imageStraightenDeg = str,
                        flipX = fx,
                        flipY = fy,
                        imageFilterName = flt,
                        imageBrightness = br,
                        imageContrast = co,
                        imageSaturation = sat,
                        imageSharpness = shp,
                        imageCornerRadiusDp = crDp,
                        imageBorderWidthDp = bwDp,
                        imageBorderColorArgb = bc,
                        opacity = op
                    )
                )
            }
        )
    }
    editingStickyNote?.let { (nx, ny, existing) ->
        StickyNoteEditorDialog(
            existing = existing,
            customIconColors = insertIconCustomColors,
            isFullscreen = isFullscreen,
            voiceLangMode = voiceLangMode,
            voiceListening = voiceListeningActive,
            voicePaused = voicePaused,
            voiceRms = voiceRms,
            voicePartialText = voicePartialText,
            voiceErrorText = voiceErrorText,
            onSelectVoiceLangMode = { mode ->
                voiceLangMode = mode
                if (voiceListeningActive) startContinuousVoiceInternal()
            },
            onPauseVoice = { pauseContinuousVoice() },
            onResumeVoice = { resumeContinuousVoice() },
            onStopVoice = { stopContinuousVoice() },
            onAddCustomColor = { col -> activeVm.addToolCustomColor(PaletteTarget.INSERT_ICON, col) },
            onVoiceInputRequest = { requestBanglaVoice(it) },
            onSave = { txt, col ->
                if (existing != null) {
                    activeVm.updateSingleAnnotation(existing.copy(text = txt, colorArgb = col))
                } else {
                    activeVm.addAnnotation(
                        PageAnnotation(
                            id = UUID.randomUUID().toString(),
                            pageIndex = editingStickyNotePage,
                            type = AnnotationType.STICKY_NOTE,
                            colorArgb = col,
                            left = nx.coerceIn(0f, 0.94f),
                            top = ny.coerceIn(0f, 0.94f),
                            right = (nx + 0.055f).coerceAtMost(1f),
                            bottom = (ny + 0.055f).coerceAtMost(1f),
                            text = txt
                        )
                    )
                }
            },
            onDelete = existing?.let { { activeVm.eraseAnnotationsByIds(it.pageIndex, setOf(it.id), respectEraserFilter = false) } },
            onDismiss = {
                stopContinuousVoice()
                editingStickyNote = null
            }
        )
    }
    editingLink?.let { (nx, ny, existing) ->
        InternalLinkDialog(
            existing = existing,
            totalPages = pageCount,
            otherDocs = pickerDocs.filter { it.id != currentDoc.id },
            customIconColors = insertIconCustomColors,
            isFullscreen = isFullscreen,
            onAddCustomColor = { col -> activeVm.addToolCustomColor(PaletteTarget.INSERT_ICON, col) },
            onCreateLink = { lbl, tDoc, tPage, tUrl, col ->
                if (existing != null) {
                    activeVm.updateSingleAnnotation(
                        existing.copy(text = lbl, targetDocumentId = tDoc, targetPageIndex = tPage, targetUrl = tUrl, colorArgb = col)
                    )
                } else {
                    activeVm.addAnnotation(
                        PageAnnotation(
                            id = UUID.randomUUID().toString(),
                            pageIndex = editingLinkPage,
                            type = AnnotationType.INTERNAL_LINK,
                            colorArgb = col,
                            left = nx.coerceIn(0f, 0.94f),
                            top = ny.coerceIn(0f, 0.94f),
                            right = (nx + 0.055f).coerceAtMost(1f),
                            bottom = (ny + 0.055f).coerceAtMost(1f),
                            text = lbl,
                            targetDocumentId = tDoc,
                            targetPageIndex = tPage,
                            targetUrl = tUrl
                        )
                    )
                }
            },
            onFollowLink = { tDoc, tPage ->
                if (tDoc == null || tDoc == currentDoc.id) activeVm.onPageSelected(tPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                else onNavigateToDoc(tDoc, tPage)
            },
            onFollowUrl = { rawUrl ->
                runCatching {
                    val normalized = if (rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true)) rawUrl else "https://$rawUrl"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar("Unable to open link") }
                }
            },
            onDismiss = { editingLink = null }
        )
    }
    editingVoiceNote?.let { (nx, ny, existing) ->
        VoiceNoteRecorderDialog(
            existing = existing,
            mediaDir = mainViewModel.repository.audioDir,
            customIconColors = insertIconCustomColors,
            isFullscreen = isFullscreen,
            onAddCustomColor = { col -> activeVm.addToolCustomColor(PaletteTarget.INSERT_ICON, col) },
            onSave = { path, dur, labelText, col ->
                if (existing != null) {
                    activeVm.updateSingleAnnotation(
                        existing.copy(mediaPath = path, audioDurationMs = dur, text = labelText, colorArgb = col)
                    )
                } else {
                    activeVm.addAnnotation(
                        PageAnnotation(
                            id = UUID.randomUUID().toString(),
                            pageIndex = editingVoiceNotePage,
                            type = AnnotationType.VOICE_NOTE,
                            colorArgb = col,
                            left = nx.coerceIn(0f, 0.94f),
                            top = ny.coerceIn(0f, 0.94f),
                            right = (nx + 0.06f).coerceAtMost(1f),
                            bottom = (ny + 0.06f).coerceAtMost(1f),
                            text = labelText,
                            mediaPath = path,
                            audioDurationMs = dur
                        )
                    )
                }
            },
            onDelete = existing?.let { { activeVm.eraseAnnotationsByIds(it.pageIndex, setOf(it.id), respectEraserFilter = false) } },
            onDismiss = { editingVoiceNote = null }
        )
    }

    editingObjectsModal?.let { editSel ->
        val editPageIdx = editSel.firstOrNull()?.pageIndex ?: currentPageIndex
        FullscreenObjectEditModal(
            selectedAnnotations = editSel,
            pageBackground = pageBackgrounds[editPageIdx],
            nightMode = nightMode,
            totalPages = pageCount,
            otherDocs = pickerDocs.filter { it.id != currentDoc.id },
            penCustomColors = penCustomColors,
            highlighterCustomColors = hlCustomColors,
            shapeStrokeCustomColors = shapeStrokeCustomColors,
            shapeFillCustomColors = shapeFillCustomColors,
            textCustomColors = textCustomColors,
            textHighlightCustomColors = textHighlightCustomColors,
            textBgCustomColors = textBgCustomColors,
            textBorderCustomColors = textBorderCustomColors,
            insertIconCustomColors = insertIconCustomColors,
            isFullscreen = isFullscreen,
            voiceLangMode = voiceLangMode,
            voiceListening = voiceListeningActive,
            voicePaused = voicePaused,
            voiceRms = voiceRms,
            voicePartialText = voicePartialText,
            voiceErrorText = voiceErrorText,
            onCycleVoiceLangMode = {
                voiceLangMode = when (voiceLangMode) {
                    "BN_EN" -> "BN"
                    "BN" -> "EN"
                    else -> "BN_EN"
                }
                if (voiceListeningActive) startContinuousVoiceInternal()
            },
            onSelectVoiceLangMode = { mode ->
                voiceLangMode = mode
                if (voiceListeningActive) startContinuousVoiceInternal()
            },
            onPauseVoice = { pauseContinuousVoice() },
            onResumeVoice = { resumeContinuousVoice() },
            onStopVoice = { stopContinuousVoice() },
            onVoiceInputRequest = { requestBanglaVoice(it) },
            onAddCustomColor = { target, col -> activeVm.addToolCustomColor(target, col) },
            onFollowLink = { tDoc, tPage ->
                if (tDoc == null || tDoc == currentDoc.id) activeVm.onPageSelected(tPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                else onNavigateToDoc(tDoc, tPage)
            },
            onFollowUrl = { rawUrl ->
                runCatching {
                    val normalized = if (rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true)) rawUrl else "https://$rawUrl"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar("Unable to open link") }
                }
            },
            onReRecordVoiceNote = { vn -> editingVoiceNotePage = vn.pageIndex; editingVoiceNote = Triple(vn.left, vn.top, vn) },
            onDelete = editSel.singleOrNull()?.let { singleItem ->
                { activeVm.eraseAnnotationsByIds(singleItem.pageIndex, setOf(singleItem.id), respectEraserFilter = false) }
            },
            onSave = { updatedList ->
                stopContinuousVoice()
                val map = updatedList.associateBy { it.id }
                // Only record undo when something actually changed (locked
                // items are excluded — the VM keeps their current state);
                // an unchanged save must not wipe the redo stack.
                val currentById = activeVm.annotations.value.associateBy { it.id }
                val hasRealChange = map.any { (id, ann) ->
                    val cur = currentById[id]
                    cur != null && !cur.isLocked && cur != ann
                }
                if (hasRealChange) {
                    activeVm.beginSelectionGestureUndo(editPageIdx)
                    activeVm.updateMultipleAnnotationsLive(map)
                }
                activeVm.setSelectedAnnotations(map.keys)
            },
            onDismiss = {
                stopContinuousVoice()
                editingObjectsModal = null
            }
        )
    }

    readingStickyNote?.let { sn ->
        StickyNoteReadOnlyDialog(
            ann = sn,
            isFullscreen = isFullscreen,
            onCopySuccess = { scope.launch { snackbarHostState.showSnackbar("Copied note") } },
            onEdit = if (!readOnly) {
                { editingStickyNotePage = sn.pageIndex; editingStickyNote = Triple(sn.left, sn.top, sn) }
            } else null,
            onDismiss = { readingStickyNote = null }
        )
    }

    previewingLink?.let { ln ->
        LinkPreviewPopoverCard(
            ann = ln,
            otherDocs = pickerDocs.filter { it.id != currentDoc.id },
            isFullscreen = isFullscreen,
            onOpenUrl = { rawUrl ->
                runCatching {
                    val normalized = if (rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true)) rawUrl else "https://$rawUrl"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar("Unable to open link") }
                }
            },
            onOpenPageLink = { tDoc, tPage ->
                if (tDoc == null || tDoc == currentDoc.id) activeVm.onPageSelected(tPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                else onNavigateToDoc(tDoc, tPage)
            },
            onCopyUrl = { scope.launch { snackbarHostState.showSnackbar("Copied link") } },
            onEdit = if (!readOnly) {
                { editingLinkPage = ln.pageIndex; editingLink = Triple(ln.left, ln.top, ln) }
            } else null,
            onDismiss = { previewingLink = null }
        )
    }

    showMergeDialogAt?.let { defaultPos ->
        ImportDocumentInEditorDialog(
            availableDocs = pickerDocs.filter { it.id != currentDoc.id },
            currentPageIndex = currentPageIndex,
            totalPages = pageCount,
            defaultInsertAt = defaultPos,
            isFullscreen = isFullscreen,
            onImportSelection = { uris, libDoc, insertAt, pageRange ->
                activeVm.importDocumentsOrImagesIntoCurrent(
                    externalUris = uris,
                    libraryDoc = libDoc,
                    insertPosition = insertAt,
                    pageRangeText = pageRange,
                    fitSameSize = false,
                    onPasswordNeeded = { _, lbl ->
                        scope.launch { snackbarHostState.showSnackbar("Password-protected PDF: $lbl") }
                    }
                )
            },
            onDismiss = { showMergeDialogAt = null }
        )
    }
    if (showPageLayoutDialog) {
        val isInApp = currentDoc.originType == DocumentOrigin.WORKSPACE.name
        val customPageSizes = remember(settings.customPageSizesJson) {
            SettingsRepository.decodeCustomPageSizes(settings.customPageSizesJson)
        }
        PageLayoutDialog(
            currentLayout = docPageLayout,
            isInAppDocument = isInApp,
            currentCoverStyle = coverStyle,
            customPageColors = pageCustomColors,
            onAddCustomPageColor = { col -> activeVm.addToolCustomColor(PaletteTarget.PAGE_COLOR, col) },
            onRemoveCustomPageColor = { col -> activeVm.removeToolCustomColor(PaletteTarget.PAGE_COLOR, col) },
            onResetPageColors = { activeVm.resetToolQuickPalette(PaletteTarget.PAGE_COLOR) },
            customSizes = customPageSizes,
            onAddCustomSize = { spec -> activeVm.addCustomPageSize(spec) },
            onDeleteCustomSize = { id -> activeVm.deleteCustomPageSize(id) },
            isFullscreen = isFullscreen,
            onApplyCover = if (isInApp) { cover -> activeVm.updateCurrentDocumentCover(cover) } else null,
            onApply = { newLayout ->
                activeVm.updateCurrentDocumentPageLayout(newLayout)
            },
            onDismiss = { showPageLayoutDialog = false }
        )
    }
    if (showExportDialog) {
        ExportOptionsDialog(
            initialFileName = currentDoc.name,
            isFullscreen = isFullscreen,
            onExportSaveAsCopy = { fmt, inc, uniW, cleanName ->
                pendingExportParams = PendingExportReq(fmt, inc, uniW, cleanName)
                when (fmt.uppercase()) {
                    "PDF" -> exportPdfLauncher.launch("$cleanName.pdf")
                    "DOCX" -> exportDocxLauncher.launch("$cleanName.docx")
                    "PPTX" -> exportPptxLauncher.launch("$cleanName.pptx")
                    "PNG" -> {
                        if (pageCount <= 1) exportSinglePngLauncher.launch("$cleanName.png")
                        else exportPngTreeLauncher.launch(null)
                    }
                }
            },
            onDismiss = { showExportDialog = false }
        )
    }
    if (showVersionsDialog) {
        VersionHistoryDialog(
            versions = versions,
            onRestore = { activeVm.restoreVersion(it) },
            isFullscreen = isFullscreen,
            onDismiss = { showVersionsDialog = false }
        )
    }
    if (showBookmarksTocDialog) {
        BookmarksAndTocDialog(
            toc = tocEntries,
            bookmarks = bookmarks,
            currentPage = currentPageIndex,
            isFullscreen = isFullscreen,
            onJumpToPage = { activeVm.onPageSelected(it.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) },
            onAddBookmark = { activeVm.addBookmarkOnCurrentPage(it) },
            onDeleteBookmark = { activeVm.deleteBookmark(it) },
            onDismiss = { showBookmarksTocDialog = false }
        )
    }
    if (showGoToPageDialog) {
        GoToPageDialog(
            currentPage = currentPageIndex,
            pageCount = pageCount,
            isFullscreen = isFullscreen,
            onGoToPage = { activeVm.onPageSelected(it.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) },
            onDismiss = { showGoToPageDialog = false }
        )
    }
    if (showAudioNotesDialog) {
        AudioNotesDialog(
            audioNotes = audioNotes,
            isRecording = isRecordingAudioNote,
            playingId = playingAudioNoteId,
            isFullscreen = isFullscreen,
            onToggleRecord = {
                if (isRecordingAudioNote) {
                    runCatching { audioNoteRecorder?.stop() }
                    audioNoteRecorder = null
                    isRecordingAudioNote = false
                    val file = audioNoteFile
                    val duration = (System.currentTimeMillis() - audioNoteStartMs).coerceAtLeast(0L)
                    if (file != null && file.exists() && file.length() > 0L) {
                        activeVm.saveAudioNote(
                            file.absolutePath,
                            "Audio note • Page ${currentPageIndex + 1}",
                            duration
                        )
                    } else if (file != null) {
                        // Empty/failed take is never saved: don't orphan it.
                        runCatching { file.delete() }
                    }
                    audioNoteFile = null
                } else {
                    val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (granted) startAudioNoteRecording()
                    else audioNotePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onPlayOrStop = { note ->
                if (playingAudioNoteId == note.id) {
                    stopAudioNotePlayback()
                } else {
                    stopAudioNotePlayback()
                    val player = android.media.MediaPlayer()
                    runCatching {
                        player.setDataSource(note.filePath)
                        player.setOnCompletionListener { stopAudioNotePlayback() }
                        player.setOnErrorListener { _, _, _ ->
                            if (audioNotePlayer === player) stopAudioNotePlayback()
                            scope.launch { snackbarHostState.showSnackbar("Could not play audio note") }
                            true
                        }
                        // prepare() blocks the main thread on file I/O.
                        player.setOnPreparedListener {
                            // Stopped/replaced while preparing: don't start.
                            if (audioNotePlayer === player) {
                                runCatching { player.start() }
                            }
                        }
                        audioNotePlayer = player
                        playingAudioNoteId = note.id
                        player.prepareAsync()
                    }.onFailure {
                        if (audioNotePlayer === player) {
                            audioNotePlayer = null
                            playingAudioNoteId = null
                        }
                        runCatching { player.release() }
                        scope.launch { snackbarHostState.showSnackbar("Could not play audio note") }
                    }
                }
            },
            onDelete = { note ->
                if (playingAudioNoteId == note.id) stopAudioNotePlayback()
                activeVm.deleteAudioNote(note)
            },
            onDismiss = {
                if (isRecordingAudioNote) {
                    runCatching { audioNoteRecorder?.stop() }
                    audioNoteRecorder = null
                    isRecordingAudioNote = false
                    audioNoteFile?.delete()
                    audioNoteFile = null
                }
                stopAudioNotePlayback()
                showAudioNotesDialog = false
            }
        )
    }
    if (showStudySummaryDialog) {
        StudySummaryDialog(
            annotations = annotations,
            isFullscreen = isFullscreen,
            onJumpToPage = { activeVm.onPageSelected(it.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) },
            onCreateFlashcard = { q, a -> activeVm.addFlashcardFromHighlight(q, a) },
            onExportSummaryText = { summary ->
                runCatching {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Study Summary")
                        putExtra(Intent.EXTRA_TEXT, summary)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share study summary"))
                }
            },
            onDismiss = { showStudySummaryDialog = false }
        )
    }
    if (showStudyHelperDialog) {
        AiAssistantDialog(
            aiState = aiState,
            hasConsent = studyHelperConsent,
            isOnline = false,
            isFullscreen = isFullscreen,
            onGrantConsent = { studyHelperConsent = true },
            onRunTask = { activeVm.runAiStudyTask(it) },
            onInsertAsNote = { activeVm.insertCapturedText(it) },
            onDismiss = {
                activeVm.resetAiState()
                showStudyHelperDialog = false
            }
        )
    }
    if (showPagePropertiesDialog) {
        PagePropertiesDialog(
            isFullscreen = isFullscreen,
            onApplyCrop = { activeVm.cropCurrentPage(it) },
            onApplyDecorations = { addNums, header, footer, watermark, bg ->
                activeVm.applyPageDecorations(addNums, header, footer, watermark, bg)
            },
            onDismiss = { showPagePropertiesDialog = false }
        )
    }
    if (showFormFieldsDialog) {
        FormFieldsDialog(
            fields = formFields,
            isFullscreen = isFullscreen,
            onSaveFields = { activeVm.updateFormFields(it) },
            onDismiss = { showFormFieldsDialog = false }
        )
    }
    if (showSplitPickerDialog) {
        var splitFolderId by remember { mutableStateOf<String?>(null) }
        var splitSearchQuery by remember { mutableStateOf("") }
        val activeSplitFolder = remember(pickerFolders, splitFolderId) {
            splitFolderId?.let { fid -> pickerFolders.find { it.id == fid } }
        }
        val childFolders = remember(pickerFolders, splitFolderId, splitSearchQuery) {
            if (splitSearchQuery.isNotBlank()) emptyList()
            else pickerFolders.filter { it.parentId == splitFolderId }.sortedBy { it.name.lowercase() }
        }
        val matchingDocs = remember(pickerDocs, docId, splitFolderId, splitSearchQuery) {
            val pool = pickerDocs.filter { it.id != docId }
            if (splitSearchQuery.isNotBlank()) {
                val q = splitSearchQuery.trim().lowercase()
                pool.filter { it.name.lowercase().contains(q) }
            } else {
                pool.filter { it.folderId == splitFolderId }
            }.sortedByDescending { it.updatedAt }
        }
        SlateAlertDialog(
            onDismissRequest = { showSplitPickerDialog = false },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (splitFolderId != null && splitSearchQuery.isBlank()) {
                        IconButton(
                            onClick = { splitFolderId = activeSplitFolder?.parentId },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = if (activeSplitFolder != null && splitSearchQuery.isBlank()) activeSplitFolder.name else s.splitScreenMode,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = splitSearchQuery,
                        onValueChange = { splitSearchQuery = it },
                        placeholder = { Text("Search documents...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        childFolders.forEach { folder ->
                            Surface(
                                onClick = { splitFolderId = folder.id },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val fCol = runCatching { Color(android.graphics.Color.parseColor(folder.colorHex)) }
                                        .getOrDefault(MaterialTheme.colorScheme.primary)
                                    Icon(AppIcons.Folder, contentDescription = null, tint = fCol, modifier = Modifier.size(18.dp))
                                    Text(folder.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Icon(AppIcons.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (matchingDocs.isEmpty() && childFolders.isEmpty()) {
                            Text(
                                text = "No documents in this folder.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            matchingDocs.forEach { candidate ->
                                Surface(
                                    onClick = {
                                        editorViewModel.setSplitScreenDoc(candidate)
                                        activeSplitPane = 1
                                        showSplitPickerDialog = false
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(AppIcons.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(candidate.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${candidate.pageCount.coerceAtLeast(1)} pages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showSplitPickerDialog = false }) { Text(s.close) } }
        )
    }
    showClearMenuConfirm?.let { clearAll ->
        SlateAlertDialog(
            onDismissRequest = { showClearMenuConfirm = null },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text(if (clearAll) s.clearDocument else s.clearPage)
            },
            text = { Text("Are you sure? You can undo right after.") },
            confirmButton = {
                Button(onClick = {
                    if (clearAll) activeVm.clearAllDocumentAnnotations() else activeVm.clearCurrentPageAnnotations()
                    showClearMenuConfirm = null
                }) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { showClearMenuConfirm = null }) { Text(s.cancel) } }
        )
    }

    pendingExitAction?.let { proceed ->
        UnsavedChangesDialog(
            isFullscreen = isFullscreen,
            onSaveAndProceed = {
                pendingExitAction = null
                editorViewModel.saveDocument(isAutoSave = false, showProgressDialog = true) { primaryRes ->
                    if (primaryRes is SaveResult.Success) {
                        val sec = secondaryVm
                        if (sec != null && sec.hasUnsavedChanges.value) {
                            sec.saveDocument(isAutoSave = false, showProgressDialog = true) { secRes ->
                                if (secRes is SaveResult.Success) {
                                    proceed()
                                }
                            }
                        } else {
                            proceed()
                        }
                    }
                }
            },
            onDiscardAndProceed = {
                editorViewModel.discardCrashDraft()
                secondaryVm?.discardCrashDraft()
                pendingExitAction = null
                proceed()
            },
            onCancel = { pendingExitAction = null }
        )
    }

    pendingConflict?.let { conflict ->
        SlateAlertDialog(
            onDismissRequest = { activeVm.dismissConflictPrompt() },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text(s.conflictDetectedTitle)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.conflictDetectedMessage, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = conflict.originLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { activeVm.resolveConflictOverwrite() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.conflictOverwrite) }
                    OutlinedButton(
                        onClick = {
                            activeVm.dismissConflictPrompt()
                            launchSaveAsCopy()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.saveAsCopy) }
                    OutlinedButton(
                        onClick = { activeVm.reloadDocumentFromDisk() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.conflictReloadDisk) }
                }
            },
            dismissButton = {
                TextButton(onClick = { activeVm.dismissConflictPrompt() }) { Text(s.cancel) }
            }
        )
    }

    pendingFormatSave?.let { prompt ->
        SlateAlertDialog(
            onDismissRequest = { activeVm.dismissFormatSavePrompt() },
            properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
            title = {
                EnforceImmersiveStickyIfFullscreen(isFullscreen)
                Text(s.formatSaveTitle)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.formatSaveSubtitle, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "${prompt.sourceFormat}: ${prompt.docName} -> ${prompt.targetPdfName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        enabled = prompt.canSaveSameFolder,
                        onClick = { activeVm.confirmFormatAwareSave(FormatSaveChoice.SAME_FOLDER_PDF) {} },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("${s.savePdfSameFolder} (${prompt.targetPdfName})") }
                    OutlinedButton(
                        onClick = { activeVm.confirmFormatAwareSave(FormatSaveChoice.SYNC_FOLDER) {} },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.saveToSyncFolder) }
                    OutlinedButton(
                        onClick = {
                            activeVm.confirmFormatAwareSave(FormatSaveChoice.CHOOSE_LOCATION) {
                                launchSaveAsCopy()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.chooseLocation) }
                }
            },
            dismissButton = {
                TextButton(onClick = { activeVm.dismissFormatSavePrompt() }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun EditorDocumentPane(
    paneIndex: Int,
    isSplitMode: Boolean,
    isActivePane: Boolean,
    vm: PdfEditorViewModel,
    docId: String,
    settings: AppSettings,
    presentationMode: Boolean,
    presentationEditingEnabled: Boolean,
    isWritingActive: Boolean,
    zoomScale: Float,
    panOffset: Offset,
    onZoomPanChange: (Float, Offset) -> Unit,
    onActivatePane: () -> Unit,
    onWritingActiveChanged: (Boolean) -> Unit,
    onClearPopups: () -> Unit,
    onCurrentPageCoords: (LayoutCoordinates) -> Unit,
    onSelectionBoundsChanged: (Int, Rect?) -> Unit,
    onTapPlaceTextBox: (Int, Float, Float, PageAnnotation?) -> Unit,
    onTapPlaceStickyNote: (Int, Float, Float, PageAnnotation?) -> Unit,
    onTapPlaceImage: (Int, Float, Float) -> Unit,
    onTapPlaceSignature: (Int, Float, Float) -> Unit,
    onTapPlaceStamp: (Int, Float, Float) -> Unit,
    onTapPlaceSticker: (Int, Float, Float) -> Unit,
    onTapInternalLink: (Int, Float, Float, PageAnnotation?) -> Unit,
    onTapVoiceNote: (Int, Float, Float, PageAnnotation?) -> Unit,
    onFollowUrl: (String) -> Unit,
    onFollowPageLink: (String?, Int) -> Unit,
    onLiveStrokeChanged: (Int, PageAnnotation?) -> Unit = { _, _ -> },
    onPageInteraction: (Int) -> Unit = {},
    onTouchDownCanvas: () -> Unit = {},
    onTapInReadOnly: () -> Unit = {},
    trackLiveStroke: Boolean = false,
    onLaserStrokesChanged: ((List<RecordingLaserStroke>) -> Unit)? = null,
    onCloseSplitPane: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val doc by vm.document.collectAsStateWithLifecycle()
    val annotations by vm.annotations.collectAsStateWithLifecycle()
    val currentPageIndex by vm.currentPageIndex.collectAsStateWithLifecycle()
    val explicitJumpTick by vm.explicitJumpTick.collectAsStateWithLifecycle()
    val pageCount by vm.pageCount.collectAsStateWithLifecycle()
    val activeTool by vm.activeTool.collectAsStateWithLifecycle()
    val penStyle by vm.penStyle.collectAsStateWithLifecycle()
    val highlighterMode by vm.highlighterMode.collectAsStateWithLifecycle()
    val hlWaveAmplitude by vm.hlWaveAmplitude.collectAsStateWithLifecycle()
    val shapeKind by vm.shapeKind.collectAsStateWithLifecycle()
    val dashStyle by vm.dashStyle.collectAsStateWithLifecycle()
    val activeColor by vm.activeColor.collectAsStateWithLifecycle()
    val fillColor by vm.fillColor.collectAsStateWithLifecycle()
    val strokeWidth by vm.strokeWidth.collectAsStateWithLifecycle()
    val opacity by vm.opacity.collectAsStateWithLifecycle()
    val selectedIds by vm.selectedAnnotationIds.collectAsStateWithLifecycle()
    val verticalScroll by vm.verticalScrollMode.collectAsStateWithLifecycle()
    val nightMode by vm.nightMode.collectAsStateWithLifecycle()
    val readOnly by vm.readOnlyMode.collectAsStateWithLifecycle()
    val gridSnap by vm.gridSnapEnabled.collectAsStateWithLifecycle()
    val showRuler by vm.showRuler.collectAsStateWithLifecycle()
    val showProtractor by vm.showProtractor.collectAsStateWithLifecycle()
    val pdfPageRevision by vm.pdfPageRevision.collectAsStateWithLifecycle()
    val pageAspectRatios by vm.pageAspectRatios.collectAsStateWithLifecycle()
    val pageTextSpans by vm.pageTextSpans.collectAsStateWithLifecycle()
    val searchHits by vm.searchHits.collectAsStateWithLifecycle()
    val activeSearchHitIndex by vm.activeSearchHitIndex.collectAsStateWithLifecycle()
    val pageBackgrounds by vm.pageBackgrounds.collectAsStateWithLifecycle()
    val cleanRenderFile by vm.cleanRenderFile.collectAsStateWithLifecycle()
    val workingPdfPath by vm.workingPdfPath.collectAsStateWithLifecycle()
    val eraserIsPixel by vm.eraserIsPixel.collectAsStateWithLifecycle()
    val eraserSize by vm.eraserSize.collectAsStateWithLifecycle()
    val erasePen by vm.erasePen.collectAsStateWithLifecycle()
    val eraseHighlighter by vm.eraseHighlighter.collectAsStateWithLifecycle()
    val eraseShape by vm.eraseShape.collectAsStateWithLifecycle()
    val eraseText by vm.eraseText.collectAsStateWithLifecycle()
    val eraseOther by vm.eraseOther.collectAsStateWithLifecycle()
    val eraseImage by vm.eraseImage.collectAsStateWithLifecycle()
    val eraseSticker by vm.eraseSticker.collectAsStateWithLifecycle()
    val eraseStickyNote by vm.eraseStickyNote.collectAsStateWithLifecycle()
    val eraseLink by vm.eraseLink.collectAsStateWithLifecycle()
    val eraseStamp by vm.eraseStamp.collectAsStateWithLifecycle()
    val eraseSignature by vm.eraseSignature.collectAsStateWithLifecycle()
    val selectIsLasso by vm.selectIsLasso.collectAsStateWithLifecycle()
    val selectionMode by vm.selectionMode.collectAsStateWithLifecycle()
    val shapeFillOpacity by vm.shapeFillOpacity.collectAsStateWithLifecycle()
    val shapeShowCenterPoint by vm.shapeShowCenterPoint.collectAsStateWithLifecycle()
    val shapeShowIncircle by vm.shapeShowIncircle.collectAsStateWithLifecycle()
    val shapeShowCircumcircle by vm.shapeShowCircumcircle.collectAsStateWithLifecycle()
    val shapeAutoMode by vm.shapeAutoMode.collectAsStateWithLifecycle()
    val laserColorArgb by vm.laserColorArgb.collectAsStateWithLifecycle()
    val laserWidth by vm.laserWidth.collectAsStateWithLifecycle()
    val laserFadeSec by vm.laserFadeSec.collectAsStateWithLifecycle()
    val laserPointOnly by vm.laserPointOnly.collectAsStateWithLifecycle()
    val laserBlink by vm.laserBlink.collectAsStateWithLifecycle()
    val hasAnnotationClipboard by vm.hasAnnotationClipboard.collectAsStateWithLifecycle()

    val curDoc = doc
    if (curDoc == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Loading...")
        }
        return
    }
    val renderSourceFile = cleanRenderFile?.takeIf { it.exists() } ?: File(workingPdfPath ?: curDoc.filePath)

    val lazyListState = rememberLazyListState()
    val pagerState = rememberPagerState(initialPage = currentPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) { pageCount.coerceAtLeast(1) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var lastScrolledHitKey by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    fun clampPan(raw: Offset, scale: Float): Offset {
        if (scale <= 1.0005f) return Offset.Zero
        // Content scaled about the centre overflows by viewport*(scale-1)/2 per
        // side; allow that plus a quarter-viewport overscroll so page edges are
        // actually reachable (the old 0.55 factor trapped pan in vertical scroll,
        // where the content is far taller than the viewport).
        val maxX = (viewportSize.width * ((scale - 1f) * 0.5f + 0.25f)).coerceAtLeast(0f)
        val maxY = (viewportSize.height * ((scale - 1f) * 0.5f + 0.25f)).coerceAtLeast(0f)
        return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
    }

    // Reset zoom/pan on page flip (§9)
    LaunchedEffect(currentPageIndex, verticalScroll) {
        if (!verticalScroll && zoomScale != 1f) {
            onZoomPanChange(1f, Offset.Zero)
        }
    }

    // Real-time viewport-center page sync during vertical scrolling (#27)
    LaunchedEffect(lazyListState, verticalScroll, presentationMode, pageCount) {
        if (!verticalScroll || presentationMode || pageCount <= 1) return@LaunchedEffect
        snapshotFlow {
            val info = lazyListState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) return@snapshotFlow null
            val vpCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
            val centerItem = visible.minByOrNull { item ->
                val itemCenter = item.offset + item.size / 2
                kotlin.math.abs(itemCenter - vpCenter)
            }
            centerItem?.index?.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        }.collect { centerIdx ->
            if (centerIdx != null && !isProgrammaticScroll && lazyListState.isScrollInProgress) {
                vm.onPageSelected(centerIdx, clearSelection = false, isExplicitJump = false)
            }
        }
    }

    // Page synchronization & auto-scroll ONLY on explicit jump actions or search hits
    LaunchedEffect(explicitJumpTick, verticalScroll, searchHits, activeSearchHitIndex) {
        val hit = searchHits.getOrNull(activeSearchHitIndex)
        val hitKey = hit?.let { it.pageIndex to activeSearchHitIndex }
        if (hit != null && hitKey != lastScrolledHitKey && isActivePane) {
            lastScrolledHitKey = hitKey
            val targetP = hit.pageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            isProgrammaticScroll = true
            try {
                if (verticalScroll && !presentationMode) {
                    val firstRect = hit.rects.firstOrNull()
                    val visibleItem = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetP }
                    val itemHeightPx = visibleItem?.size ?: viewportSize.height.coerceAtLeast(800)
                    val scrollOffsetPx = if (firstRect != null) {
                        ((firstRect.top - 0.18f).coerceAtLeast(0f) * itemHeightPx).roundToInt()
                    } else 0
                    lazyListState.animateScrollToItem(targetP, scrollOffsetPx)
                } else {
                    if (pagerState.currentPage != targetP) pagerState.animateScrollToPage(targetP)
                }
            } finally {
                isProgrammaticScroll = false
            }
            val firstRect = hit.rects.firstOrNull()
            if (firstRect != null && zoomScale > 1.05f && viewportSize.width > 0 && viewportSize.height > 0) {
                val cx = (firstRect.left + firstRect.right) / 2f
                val cy = (firstRect.top + firstRect.bottom) / 2f
                val desired = Offset(
                    x = (0.5f - cx) * viewportSize.width * (zoomScale - 1f),
                    y = (0.5f - cy) * viewportSize.height * (zoomScale - 1f)
                )
                onZoomPanChange(zoomScale, clampPan(desired, zoomScale))
            }
        } else {
            if (verticalScroll && !presentationMode) {
                val safeIdx = currentPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                val visibleCenterIdx = lazyListState.layoutInfo.visibleItemsInfo.let { vis ->
                    if (vis.isEmpty()) null else {
                        val vpC = (lazyListState.layoutInfo.viewportStartOffset + lazyListState.layoutInfo.viewportEndOffset) / 2
                        vis.minByOrNull { kotlin.math.abs((it.offset + it.size / 2) - vpC) }?.index
                    }
                }
                if (currentPageIndex in 0 until pageCount && visibleCenterIdx != safeIdx && !lazyListState.isScrollInProgress) {
                    isProgrammaticScroll = true
                    try {
                        lazyListState.animateScrollToItem(safeIdx)
                    } finally {
                        isProgrammaticScroll = false
                    }
                }
            } else {
                val safeIdx = currentPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                if (pagerState.currentPage != safeIdx) {
                    pagerState.animateScrollToPage(safeIdx)
                }
            }
        }
    }

    LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress, verticalScroll, pageCount) {
        if ((!verticalScroll || presentationMode) && !pagerState.isScrollInProgress && pageCount > 0) {
            vm.onPageSelected(
                pagerState.settledPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
                clearSelection = false,
                isExplicitJump = false
            )
        }
    }

    val paneBorderModifier = if (isSplitMode) {
        Modifier.border(
            BorderStroke(if (isActivePane) 2.dp else 1.dp, if (isActivePane) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
        )
    } else Modifier

    Column(
        modifier = modifier
            .then(paneBorderModifier)
            .pointerInput("activate_pane", paneIndex) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onActivatePane()
                }
            }
    ) {
        if (isSplitMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isActivePane) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onActivatePane() }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${curDoc.name} • ${currentPageIndex + 1}/$pageCount",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isActivePane) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActivePane) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onCloseSplitPane != null) {
                    IconButton(onClick = onCloseSplitPane, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close Split", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        val pageContent: @Composable (Int, Modifier) -> Unit = { pIdx, boxSizeMod ->
            var debouncedRenderWidth by remember { mutableIntStateOf(1400) }
            LaunchedEffect(zoomScale) {
                val target = when {
                    zoomScale >= 8.0f -> 3600
                    zoomScale >= 4.5f -> 2800
                    zoomScale >= 2.2f -> 2100
                    else -> 1400
                }
                if (target != debouncedRenderWidth) {
                    kotlinx.coroutines.delay(220L)
                    debouncedRenderWidth = target
                }
            }
            var bmp by remember(renderSourceFile.absolutePath, pIdx) { mutableStateOf<Bitmap?>(null) }
            LaunchedEffect(renderSourceFile.absolutePath, pIdx, pdfPageRevision, nightMode, debouncedRenderWidth) {
                val rendered = vm.renderCache.renderPage(renderSourceFile, pIdx, debouncedRenderWidth, nightMode)
                if (rendered != null) bmp = rendered
            }
            val aspect = remember(bmp, pIdx, pageAspectRatios) {
                pageAspectRatios.getOrNull(pIdx)?.coerceIn(0.45f, 2.2f)
                    ?: if (bmp != null && bmp!!.height > 0) (bmp!!.width.toFloat() / bmp!!.height.toFloat()).coerceIn(0.45f, 2.2f) else 0.707f
            }
            Box(
                modifier = boxSizeMod
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(6.dp))
                    .onGloballyPositioned { coords ->
                        if (pIdx == currentPageIndex) onCurrentPageCoords(coords)
                    }
            ) {
                InteractivePdfPageCanvas(
                    pageIndex = pIdx,
                    pageBitmap = bmp,
                    annotations = annotations,
                    activeTool = activeTool,
                    penStyle = penStyle,
                    highlighterMode = highlighterMode,
                    hlWaveAmplitude = hlWaveAmplitude,
                    shapeKind = shapeKind,
                    dashStyle = dashStyle,
                    activeColor = activeColor,
                    fillColor = fillColor,
                    strokeWidth = strokeWidth,
                    opacity = opacity,
                    selectedIds = selectedIds,
                    settings = settings,
                    readOnly = readOnly,
                    gridSnap = gridSnap,
                    showRuler = showRuler,
                    showProtractor = showProtractor,
                    presentationMode = presentationMode,
                    presentationEditingEnabled = presentationEditingEnabled,
                    textSpans = pageTextSpans[pIdx].orEmpty(),
                    eraserIsPixel = eraserIsPixel,
                    eraserSize = eraserSize,
                    erasePen = erasePen,
                    eraseHighlighter = eraseHighlighter,
                    eraseShape = eraseShape,
                    eraseText = eraseText,
                    eraseOther = eraseOther,
                    eraseImage = eraseImage,
                    eraseSticker = eraseSticker,
                    eraseStickyNote = eraseStickyNote,
                    eraseLink = eraseLink,
                    eraseStamp = eraseStamp,
                    eraseSignature = eraseSignature,
                    zoomScale = zoomScale,
                    selectIsLasso = selectIsLasso,
                    selectionMode = selectionMode,
                    shapeFillOpacity = shapeFillOpacity,
                    shapeShowCenterPoint = shapeShowCenterPoint,
                    shapeShowIncircle = shapeShowIncircle,
                    shapeShowCircumcircle = shapeShowCircumcircle,
                    shapeAutoMode = shapeAutoMode,
                    laserColorArgb = laserColorArgb,
                    laserWidth = laserWidth,
                    laserFadeSec = laserFadeSec,
                    laserPointOnly = laserPointOnly,
                    laserBlink = laserBlink,
                    pageAspect = aspect,
                    pageBackground = pageBackgrounds[pIdx],
                    nightMode = nightMode,
                    searchHits = searchHits,
                    activeSearchHitIndex = activeSearchHitIndex,
                    hasAnnotationClipboard = hasAnnotationClipboard,
                    onPasteAtPosition = { pg, nx, ny -> onActivatePane(); vm.pasteAnnotationsAt(pg, nx, ny) },
                    onAddAnnotation = { ann ->
                        onActivatePane()
                        onClearPopups()
                        val finalAnn = if (ann.type == AnnotationType.SHAPE) ann.copy(fillOpacity = shapeFillOpacity) else ann
                        vm.addAnnotation(finalAnn)
                    },
                    onAddAnnotations = { anns -> onActivatePane(); onClearPopups(); vm.addAnnotations(anns) },
                    onUpdateAnnotation = { ann, rec -> onActivatePane(); vm.updateSingleAnnotation(ann, rec) },
                    onBeginSelectionUndo = { onActivatePane(); vm.beginSelectionGestureUndo(pIdx) },
                    onUpdateAnnotationsLive = { map -> vm.updateMultipleAnnotationsLive(map) },
                    onSelectAnnotations = { ids ->
                        onActivatePane()
                        onClearPopups()
                        if (pIdx != currentPageIndex) vm.onPageSelected(pIdx, clearSelection = false, isExplicitJump = false)
                        vm.setSelectedAnnotations(ids)
                    },
                    onSelectionBoundsChanged = onSelectionBoundsChanged,
                    onLiveStrokeChanged = onLiveStrokeChanged,
                    trackLiveStroke = trackLiveStroke,
                    onLaserStrokesChanged = onLaserStrokesChanged,
                    onEraseByIds = { ids ->
                        onActivatePane()
                        onClearPopups()
                        vm.eraseAnnotationsByIds(pIdx, ids)
                    },
                    onBeginPixelErase = {
                        onActivatePane()
                        onClearPopups()
                        vm.beginPixelEraseSession(pIdx)
                    },
                    onBeginStrokeErase = {
                        onActivatePane()
                        onClearPopups()
                        vm.beginStrokeEraseSession(pIdx)
                    },
                    onEndEraseSession = { vm.endEraseSession() },
                    onLockedSelectionTap = {
                        vm.showEditorMessage("Locked — unlock it first to move or resize")
                    },
                    onPixelEraseAt = { x, y, r, asp -> vm.pixelEraseAt(pIdx, x, y, r, asp) },
                    onPickColor = { col ->
                        onActivatePane()
                        vm.setColor(col)
                        vm.setTool(EditorTool.PEN)
                    },
                    onTapPlaceTextBox = { pg, x, y, ex -> onActivatePane(); onTapPlaceTextBox(pg, x, y, ex) },
                    onTapPlaceStickyNote = { pg, x, y, ex -> onActivatePane(); onTapPlaceStickyNote(pg, x, y, ex) },
                    onTapPlaceImage = { pg, x, y -> onActivatePane(); onTapPlaceImage(pg, x, y) },
                    onTapPlaceSignature = { pg, x, y -> onActivatePane(); onTapPlaceSignature(pg, x, y) },
                    onTapPlaceStamp = { pg, x, y -> onActivatePane(); onTapPlaceStamp(pg, x, y) },
                    onTapPlaceSticker = { pg, x, y -> onActivatePane(); onTapPlaceSticker(pg, x, y) },
                    onTapInternalLink = { pg, x, y, ex -> onActivatePane(); onTapInternalLink(pg, x, y, ex) },
                    onTapVoiceNote = { pg, x, y, ex -> onActivatePane(); onTapVoiceNote(pg, x, y, ex) },
                    onFollowUrl = onFollowUrl,
                    onFollowPageLink = onFollowPageLink,
                    onTriggerStylusAction = { act ->
                        onActivatePane()
                        when (act) {
                            StylusButtonAction.ERASER -> vm.setTool(EditorTool.ERASER_STROKE)
                            StylusButtonAction.LASSO -> vm.setTool(EditorTool.LASSO_SELECT)
                            StylusButtonAction.NEXT_TOOL -> {
                                val next = if (activeTool == EditorTool.PEN) EditorTool.HIGHLIGHTER else EditorTool.PEN
                                vm.setTool(next)
                            }
                        }
                    },
                    onWritingActiveChanged = onWritingActiveChanged,
                    onPageInteraction = onPageInteraction,
                    onTouchDownCanvas = onTouchDownCanvas,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        val curZoomScale by rememberUpdatedState(zoomScale)
        val curPanOffset by rememberUpdatedState(panOffset)
        val curActiveTool by rememberUpdatedState(activeTool)
        val curReadOnly by rememberUpdatedState(readOnly)
        val curPresentationMode by rememberUpdatedState(presentationMode)
        val curViewportSize by rememberUpdatedState(viewportSize)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { viewportSize = it }
                .then(
                    if ((readOnly || activeTool == EditorTool.PAN_READ) && !presentationMode) {
                        Modifier.pointerInput("double_tap_zoom", paneIndex, readOnly) {
                            detectTapGestures(
                                onTap = if (curReadOnly) {
                                    { onTapInReadOnly() }
                                } else null,
                                onDoubleTap = { tapOffset ->
                                    onActivatePane()
                                    val zNow = curZoomScale
                                    val vp = curViewportSize
                                    if (zNow > 1.05f) {
                                        onZoomPanChange(1f, Offset.Zero)
                                    } else {
                                        val targetScale = 2.5f
                                        val cx = vp.width / 2f
                                        val cy = vp.height / 2f
                                        val rawPan = Offset(
                                            x = (cx - tapOffset.x) * (targetScale - 1f),
                                            y = (cy - tapOffset.y) * (targetScale - 1f)
                                        )
                                        onZoomPanChange(targetScale, clampPan(rawPan, targetScale))
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
                .pointerInput("pinch_zoom", paneIndex) {
                    val panTouchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var wasMultiTouch = false
                        var singleFingerPanStarted = false
                        var singleFingerPanAccum = 0f
                        var event = currentEvent
                        while (true) {
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                wasMultiTouch = true
                                if (pressed.count { it.previousPressed } >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = true)
                                    val oldZoom = curZoomScale
                                    val oldPan = curPanOffset
                                    val vp = curViewportSize
                                    val newZoom = (oldZoom * zoomChange).coerceIn(1f, 15f)
                                    if (newZoom <= 1.0005f) {
                                        if (oldZoom != 1f || oldPan != Offset.Zero) {
                                            onZoomPanChange(1f, Offset.Zero)
                                        }
                                    } else {
                                        val center = Offset(vp.width / 2f, vp.height / 2f)
                                        val pivot = if (centroid != Offset.Unspecified) centroid - center else Offset.Zero
                                        val ratio = if (oldZoom > 0f) newZoom / oldZoom else 1f
                                        val newPan = Offset(
                                            x = (oldPan.x - pivot.x) * ratio + pivot.x + panChange.x,
                                            y = (oldPan.y - pivot.y) * ratio + pivot.y + panChange.y
                                        )
                                        onZoomPanChange(newZoom, clampPan(newPan, newZoom))
                                    }
                                }
                                event.changes.forEach { it.consume() }
                            } else if (wasMultiTouch) {
                                event.changes.forEach { it.consume() }
                            } else if (
                                pressed.size == 1 &&
                                curZoomScale > 1.05f &&
                                (curReadOnly || curActiveTool == EditorTool.PAN_READ) &&
                                !curPresentationMode
                            ) {
                                val ch = pressed.first()
                                if (ch.previousPressed) {
                                    val panChange = event.calculatePan()
                                    singleFingerPanAccum += panChange.getDistance()
                                    if (!singleFingerPanStarted && singleFingerPanAccum > panTouchSlop) {
                                        singleFingerPanStarted = true
                                    }
                                    if (singleFingerPanStarted && panChange != Offset.Zero) {
                                        val curZ = curZoomScale
                                        onZoomPanChange(curZ, clampPan(curPanOffset + panChange, curZ))
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                            if (!event.changes.any { it.pressed }) {
                                if (wasMultiTouch && curZoomScale < 1.02f && (curZoomScale != 1f || curPanOffset != Offset.Zero)) {
                                    onZoomPanChange(1f, Offset.Zero)
                                }
                                break
                            }
                            event = awaitPointerEvent(PointerEventPass.Initial)
                        }
                    }
                }
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
        ) {
            if (verticalScroll && !presentationMode) {
                LazyColumn(
                    state = lazyListState,
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    userScrollEnabled = !isWritingActive && (readOnly || activeTool == EditorTool.PAN_READ || settings.stylusOnlyMode),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(pageCount, key = { "${docId}_$it" }) { idx ->
                        pageContent(idx, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp))
                    }
                }
            } else {
                val pagerScrollEnabled = if (presentationMode) {
                    !presentationEditingEnabled && !isWritingActive
                } else {
                    !isWritingActive && (readOnly || activeTool == EditorTool.PAN_READ || settings.stylusOnlyMode)
                }
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = pagerScrollEnabled,
                    modifier = Modifier.fillMaxSize()
                ) { idx ->
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val pageAsp = pageAspectRatios.getOrNull(idx)?.coerceIn(0.45f, 2.2f) ?: 0.707f
                        val vpAsp = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else pageAsp
                        val fitMod = if (vpAsp > pageAsp) Modifier.fillMaxHeight() else Modifier.fillMaxWidth()
                        pageContent(idx, fitMod)
                    }
                }
            }
        }
    }
}

private data class PendingExportReq(
    val format: String,
    val includeAnnotations: Boolean,
    val uniformPageWidth: Boolean,
    val cleanName: String
)

private data class QuadFloat(val first: Float, val second: Float, val third: Float, val fourth: Float)

private fun computeFittedTextBoxBounds(
    text: String,
    fontSizeSp: Float,
    isBold: Boolean,
    isItalic: Boolean,
    pageAspect: Float,
    anchorLeft: Float,
    anchorTop: Float,
    existingWidthNorm: Float?,
    existingHeightNorm: Float? = null
): QuadFloat {
    val refPageW = 1080f
    val refPageH = refPageW / pageAspect.coerceIn(0.45f, 2.2f)
    val fontPx = (fontSizeSp.coerceIn(4f, 140f) * (refPageW / 380f)).coerceIn(6f, 600f)
    val paint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize = fontPx
        val styleBits = when {
            isBold && isItalic -> Typeface.BOLD_ITALIC
            isBold -> Typeface.BOLD
            isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        typeface = Typeface.create(Typeface.DEFAULT, styleBits)
    }
    val sampleText = text.ifBlank { "Text" }
    val desiredLinePx = StaticLayout.getDesiredWidth(sampleText, paint) + 22f
    val targetBoxPxW = if (existingWidthNorm != null) {
        (existingWidthNorm * refPageW).coerceIn(36f, refPageW * 0.94f)
    } else {
        desiredLinePx.coerceIn(44f, refPageW * 0.72f)
    }
    val layout = StaticLayout.Builder.obtain(
        sampleText,
        0,
        sampleText.length,
        paint,
        (targetBoxPxW - 10f).toInt().coerceAtLeast(16)
    ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).build()

    val normW = (targetBoxPxW / refPageW).coerceIn(0.04f, 0.94f)
    val fittedH = ((layout.height + 16f) / refPageH).coerceIn(0.025f, 0.92f)
    val normH = if (existingHeightNorm != null) kotlin.math.max(fittedH, existingHeightNorm).coerceIn(0.025f, 0.92f) else fittedH
    val l = anchorLeft.coerceIn(0f, (0.98f - normW).coerceAtLeast(0f))
    val t = anchorTop.coerceIn(0f, (0.98f - normH).coerceAtLeast(0f))
    return QuadFloat(l, t, (l + normW).coerceAtMost(0.99f), (t + normH).coerceAtMost(0.99f))
}

private fun computeCroppedImageNormBounds(
    imgAnn: PageAnnotation,
    cl: Float,
    ct: Float,
    cr: Float,
    cb: Float,
    pageAspect: Float
): QuadFloat {
    val curL = kotlin.math.min(imgAnn.left, imgAnn.right)
    val curT = kotlin.math.min(imgAnn.top, imgAnn.bottom)
    val curR = kotlin.math.max(imgAnn.left, imgAnn.right)
    val curB = kotlin.math.max(imgAnn.top, imgAnn.bottom)
    val curW = (curR - curL).coerceAtLeast(0.04f)
    val curH = (curB - curT).coerceAtLeast(0.04f)
    val cx = (curL + curR) * 0.5f
    val cy = (curT + curB) * 0.5f

    val path = imgAnn.mediaPath
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    if (!path.isNullOrBlank()) BitmapFactory.decodeFile(path, opts)
    val exifOri = if (!path.isNullOrBlank()) {
        runCatching {
            ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    } else ExifInterface.ORIENTATION_NORMAL
    val swapExif = exifOri == ExifInterface.ORIENTATION_ROTATE_90 ||
        exifOri == ExifInterface.ORIENTATION_ROTATE_270 ||
        exifOri == ExifInterface.ORIENTATION_TRANSPOSE ||
        exifOri == ExifInterface.ORIENTATION_TRANSVERSE
    val rawW = (if (swapExif) opts.outHeight else opts.outWidth).takeIf { it > 0 }?.toFloat() ?: 1000f
    val rawH = (if (swapExif) opts.outWidth else opts.outHeight).takeIf { it > 0 }?.toFloat() ?: 1000f

    val newSpanX = (cr - cl).coerceAtLeast(0.05f)
    val newSpanY = (cb - ct).coerceAtLeast(0.05f)
    val prevSpanX = (imgAnn.cropRight - imgAnn.cropLeft).coerceAtLeast(0.05f)

    val croppedAspectPx = (newSpanX * rawW) / (newSpanY * rawH)
    val targetNormAspect = (croppedAspectPx / pageAspect.coerceIn(0.45f, 2.2f)).coerceIn(0.12f, 6.0f)

    var newW = curW * (newSpanX / prevSpanX)
    var newH = newW / targetNormAspect
    if (kotlin.math.max(newW, newH) < 0.08f) {
        val boost = 0.08f / kotlin.math.max(newW, newH).coerceAtLeast(1e-4f)
        newW *= boost
        newH *= boost
    }
    if (newW > 0.92f) {
        val shrink = 0.92f / newW
        newW = 0.92f
        newH *= shrink
    }
    if (newH > 0.92f) {
        val shrink = 0.92f / newH
        newH = 0.92f
        newW *= shrink
    }
    val nl = (cx - newW * 0.5f).coerceIn(0f, (1f - newW).coerceAtLeast(0f))
    val nt = (cy - newH * 0.5f).coerceIn(0f, (1f - newH).coerceAtLeast(0f))
    return QuadFloat(nl, nt, (nl + newW).coerceAtMost(1f), (nt + newH).coerceAtMost(1f))
}

@Composable
private fun collectSplitPaneSnapshot(
    vm: PdfEditorViewModel,
    liveStroke: Pair<Int, PageAnnotation>?
): ClassSplitPaneSnapshot? {
    val d by vm.document.collectAsStateWithLifecycle()
    val anns by vm.annotations.collectAsStateWithLifecycle()
    val pIdx by vm.currentPageIndex.collectAsStateWithLifecycle()
    val bgs by vm.pageBackgrounds.collectAsStateWithLifecycle()
    val night by vm.nightMode.collectAsStateWithLifecycle()
    val ratios by vm.pageAspectRatios.collectAsStateWithLifecycle()
    val clean by vm.cleanRenderFile.collectAsStateWithLifecycle()
    val workingPath by vm.workingPdfPath.collectAsStateWithLifecycle()
    val doc = d ?: return null
    val src = clean?.takeIf { it.exists() } ?: File(workingPath ?: doc.filePath)
    return ClassSplitPaneSnapshot(
        docFile = src,
        pageIndex = pIdx,
        annotations = anns,
        activeStroke = liveStroke?.takeIf { it.first == pIdx }?.second,
        pageBackground = bgs[pIdx],
        nightMode = night,
        pageAspectRatio = ratios.getOrNull(pIdx) ?: 0.707f
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectionStyleInspectorCard(
    selList: List<PageAnnotation>,
    onColorPick: (Int) -> Unit,
    onOpenFullColorPicker: () -> Unit,
    onSizeChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onPenStyleChange: (PenStyle) -> Unit,
    onDashStyleChange: (StrokeDashStyle) -> Unit,
    onStampKindChange: (StampKind) -> Unit,
    onRotate90: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val first = selList.firstOrNull() ?: return
    val hasInk = selList.any { it.type == AnnotationType.INK_STROKE }
    val hasShape = selList.any { it.type == AnnotationType.SHAPE }
    val hasStamp = selList.any { it.type == AnnotationType.STAMP }
    val hasTransformable = selList.any {
        it.type == AnnotationType.STICKER ||
            it.type == AnnotationType.STAMP ||
            it.type == AnnotationType.SIGNATURE ||
            it.type == AnnotationType.RESOURCE_OBJECT
    }
    val hasText = selList.any { it.type == AnnotationType.TEXT_BOX }
    val sizeVal = if (hasText && selList.all { it.type == AnnotationType.TEXT_BOX }) first.fontSizeSp else first.strokeWidth
    val sizeRange = if (hasText && selList.all { it.type == AnnotationType.TEXT_BOX }) 4f..120f else 0.25f..48f
    val sizeLabel = if (sizeVal < 1f) String.format("%.2f", sizeVal) else "${sizeVal.roundToInt()}"

    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpecCard = LocalThemeCustomization.current
    val quickCardRadius = slateTheme.radii.cardDp.coerceAtMost(22f).dp
    val quickCardShape = resolveUiShape(customSpecCard.buttonShape, quickCardRadius)
    Surface(
        shape = quickCardShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .widthIn(max = 420.dp)
            .slateStyledSurface(
                shape = quickCardShape,
                baseColor = slateTheme.popupBg,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = quickCardRadius,
                borderColor = slateTheme.dockBorder,
                glowColor = slateTheme.accent
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selList.size > 1) "Edit Selection (${selList.size})" else "Edit Style",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PresetInkPalette.take(8).forEach { col ->
                    ColorSwatchDot(
                        colorArgb = col,
                        selected = (first.colorArgb ushr 24) != 0 && (first.colorArgb and 0xFFFFFF) == (col and 0xFFFFFF),
                        onClick = { onColorPick(col) }
                    )
                }
                Surface(
                    onClick = onOpenFullColorPicker,
                    shape = CircleShape,
                    color = slateTheme.solidSurface2,
                    border = BorderStroke(1.dp, slateTheme.border),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.ColorLens, contentDescription = "Palette", tint = slateTheme.text, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Size $sizeLabel${if (sizeRange.endInclusive > 60f) "sp" else "px"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = sizeVal.coerceIn(sizeRange.start, sizeRange.endInclusive),
                        onValueChange = onSizeChange,
                        valueRange = sizeRange,
                        modifier = Modifier.height(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Opacity ${(first.opacity.coerceIn(0.1f, 1f) * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = first.opacity.coerceIn(0.1f, 1f),
                        onValueChange = onOpacityChange,
                        valueRange = 0.1f..1f,
                        modifier = Modifier.height(24.dp)
                    )
                }
            }

            if (hasInk) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(
                        PenStyle.BALLPOINT to "Ballpoint",
                        PenStyle.FOUNTAIN to "Fountain",
                        PenStyle.BRUSH to "Brush",
                        PenStyle.CALLIGRAPHY to "Callig",
                        PenStyle.PENCIL to "Pencil"
                    ).forEach { (ps, lbl) ->
                        SlateToggleChip(
                            checked = first.penStyle == ps,
                            onClick = { onPenStyleChange(ps) },
                            label = lbl
                        )
                    }
                }
            }

            if (hasInk || hasShape) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        StrokeDashStyle.SOLID to "Solid",
                        StrokeDashStyle.DASHED to "Dashed",
                        StrokeDashStyle.DOTTED to "Dotted"
                    ).forEach { (ds, lbl) ->
                        SlateToggleChip(
                            checked = first.dashStyle == ds,
                            onClick = { onDashStyleChange(ds) },
                            label = lbl
                        )
                    }
                }
            }

            if (hasStamp) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    StampKind.entries.forEach { sk ->
                        SlateToggleChip(
                            checked = first.stampKind == sk,
                            onClick = { onStampKindChange(sk) },
                            label = sk.name.lowercase().replaceFirstChar { it.uppercase() }
                        )
                    }
                }
            }

            if (hasTransformable) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SlateToggleChip(checked = false, onClick = onRotate90, label = "Rotate 90°")
                    SlateToggleChip(checked = first.flipX, onClick = onFlipH, label = "Flip H")
                    SlateToggleChip(checked = first.flipY, onClick = onFlipV, label = "Flip V")
                }
            }
        }
    }
}
