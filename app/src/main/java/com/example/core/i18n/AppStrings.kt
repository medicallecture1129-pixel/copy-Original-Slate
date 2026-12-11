package com.example.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage { BANGLA, ENGLISH }

interface AppStrings {
    val appName: String
    val tagline: String
    // Bottom nav
    val navHome: String
    val navRecent: String
    val navFavorites: String
    val navSettings: String
    // Home & File Manager
    val homeTitle: String
    val searchPlaceholder: String
    val smartFolders: String
    val smartThisWeek: String
    val smartFavorites: String
    val smartLargeFiles: String
    val smartByTag: String
    val recycleBin: String
    val folders: String
    val files: String
    val emptyFolderTitle: String
    val emptyFolderHint: String
    val newFolder: String
    val importPdf: String
    val newBlankPdf: String
    val pdfFromImages: String
    val scanDocument: String
    val sortName: String
    val sortDate: String
    val sortSize: String
    val ascending: String
    val descending: String
    val gridView: String
    val listView: String
    val selectedCount: (Int) -> String
    val pagesCount: (Int) -> String
    // File & folder actions
    val rename: String
    val move: String
    val copy: String
    val delete: String
    val duplicate: String
    val favorite: String
    val unfavorite: String
    val share: String
    val mergePdfs: String
    val splitPdf: String
    val compressPdf: String
    val protectPdf: String
    val unlockPdf: String
    val exportImages: String
    val printPdf: String
    val versionHistory: String
    val pinFolder: String
    val unpinFolder: String
    val lockFolder: String
    val unlockFolder: String
    val changeColor: String
    val tagsAndNotes: String
    val setReminder: String
    val duplicateCheck: String
    val restore: String
    val deleteForever: String
    val emptyRecycleBin: String
    val cancel: String
    val confirm: String
    val save: String
    val create: String
    val close: String
    val undo: String
    val redo: String
    val ok: String
    // Editor & Tools
    val saveSuccessInternal: String
    val savedToOriginalFile: String
    val saveFailedPrefix: String
    val saveAsCopy: String
    val openButtonLabel: String
    val requestWritePermissionMsg: String
    val openWithReadOnlyUseOpenMsg: String
    val chooseFileForWrite: String
    val saveAsFallbackMsg: String
    val readOnlyMode: String
    val nightMode: String
    val presentationMode: String
    val splitScreenMode: String
    val addPdfMerge: String
    val goToPage: String
    val bookmarksAndToc: String
    val searchInPdf: String
    val studySummary: String
    val flashcards: String
    val aiAssistant: String
    val ocrPage: String
    val audioNotes: String
    val voiceTyping: String
    val zoomToWrite: String
    val quickPenBar: String
    val ruler: String
    val protractor: String
    val gridSnap: String
    val shapeRecognition: String
    val palmRejection: String
    val stylusOnly: String
    val pageProperties: String
    val clearPage: String
    val clearDocument: String
    val exportNotesOnly: String
    val crashRecoveryTitle: String
    val crashRecoveryMessage: String
    val recoverDraft: String
    val discardDraft: String
    // Page Sidebar
    val thumbnailSidebar: String
    val addPageBefore: String
    val addPageAfter: String
    val addPageEnd: String
    val importPdfHere: String
    val duplicatePage: String
    val rotate90: String
    val rotate180: String
    val rotate270: String
    val exportPage: String
    val addBookmark: String
    val copyPage: String
    val cutPage: String
    val pastePage: String
    val deletePagesConfirm: (Int) -> String
    val cannotDeleteLastPage: String
    val selectAll: String
    val deselectAll: String
    val invertSelection: String
    val rangeSelect: String
    val extractPdf: String
    val sendToFile: String
    // AI Study
    val aiConsentTitle: String
    val aiConsentDesc: String
    val aiAllowAndSend: String
    val aiSummarize: String
    val aiTranslateBnEn: String
    val aiExplainSimple: String
    val aiGenerateMcq: String
    val aiOfflineNotice: String
    // Settings
    val settingsTitle: String
    val themeSection: String
    val themeLight: String
    val themeDark: String
    val themeSystem: String
    val highContrast: String
    val languageLabel: String
    val editorDefaults: String
    val saveModeLabel: String
    val saveModeEditable: String
    val saveModeFlatten: String
    val autoSaveLabel: String
    val keepBackupOnReplace: String
    val stylusSection: String
    val handwritingSmoothing: String
    val scribbleToErase: String
    val oneHandedAndAccess: String
    val oneHandedMode: String
    val leftHandedMode: String
    val largeButtonsMode: String
    val storageAndBackup: String
    val clearCache: String
    val recycleRetention: String
    val backupZipExport: String
    val restoreZipImport: String
    val driveBackupSync: String
    val appLockSection: String
    val enableAppLock: String
    val blockScreenshots: String
    val aboutSection: String
    // Study & Recent
    val recentFiles: String
    val studyProgress: String
    val pomodoroTimer: String
    val startTimer: String
    val pauseTimer: String
    val resetTimer: String
    val knowIt: String
    val dontKnow: String
    val flipCard: String
    val lockPromptTitle: String
    val enterPin: String
    val unlockWithBiometric: String
    val wrongPin: String
    // Upgrade v2 strings
    val moreOptions: String
    val toolsLabel: String
    val pagesLabel: String
    val missingSourceFile: String
    val allFilesPermissionTitle: String
    val allFilesPermissionMsg: String
    val grantPermission: String
    val saveCopyAutomatically: String
    val savedAutoFallback: String
    // MozaBook Whiteboard F01-F30 strings
    val newWhiteboard: String
    val backgroundPanelTitle: String
    val treasureBoxTitle: String
    val myComputerTitle: String
    val webSplitMode: String
    val whiteboardMode: String
    val desktopOverlayMode: String
    val colorBoardTitle: String
    val hardTippedPen: String
    val exportWordDocx: String
    val exportPptxSlides: String
    val unsavedExitTitle: String
    val unsavedExitMessage: String
    val importingFileWait: String
    val captureToBoard: String
    val readAloudTts: String
    // Spec Save / Export / Workspace / Cloud Sync Strings
    val saveStatusSaved: String
    val saveStatusSaving: String
    val saveStatusUnsaved: String
    val saveStatusFailed: String
    val openWithReadOnlySaveAsNotice: String
    val pptxJpgImageSlideNote: String
    val crashRecoveryPromptShort: String
    val sendToDevice: String
    val largeFileCloudLimitMsg: String
    val incomingTransferTitle: String
    val incomingTransferPrompt: (String, String) -> String
    val downloadAndSave: String
    val workspaceFolderTitle: String
    val workspaceFolderPromptDesc: String
    val chooseWorkspaceFolder: String
    val syncWorkspaceNow: String
    val syncWorkspaceBtn: String
    val openWithBadge: String
    val deviceConnectionTitle: String
    val deviceConnectionDesc: String
    val googleDriveBackupTitle: String
    val googleDriveBackupDesc: String
    val sparkQuotaLabel: String
    val transferTtlNote: String
    // New feature strings
    val grantWriteAccessFile: String
    val grantFolderAccess: String
    val fullscreenModeLabel: String
    val fillOpacityLabel: String
    val borderWidthLabel: String
    val textHighlightLabel: String
    val boxBackgroundLabel: String
    val boxBorderLabel: String
    val centerPointLabel: String
    val incircleLabel: String
    val circumcircleLabel: String
    val cropImageLabel: String
    val applyCropLabel: String
    val websiteUrlLabel: String
    val pointOnlyLabel: String
    val fadeDurationLabel: String
    val eraserFilterPen: String
    val eraserFilterHighlighter: String
    val eraserFilterShape: String
    val eraserFilterText: String
    val laserPointerLabel: String
    val pageLayoutTitle: String
    val pageColorLabel: String
    val pageSizeLabel: String
    val pageOrientationLabel: String
    val pageTemplateLabel: String
    val importLabel: String
    val displayOverlayMode: String
    val modeLabel: String
    val applyToNewPagesNote: String
    // Feature upgrade v3 strings
    val bringForward: String
    val sendBackward: String
    val flipHorizontal: String
    val flipVertical: String
    val eraserFilterImage: String
    val eraserFilterSticker: String
    val eraserFilterStickyNote: String
    val eraserFilterLink: String
    val eraserFilterStamp: String
    val eraserFilterSignature: String
    val coverPhotoLabel: String
    val yesLabel: String
    val noLabel: String
    val geometryHelperStyleLabel: String
    val doneLabel: String
    val overallOpacityLabel: String
    val searchMatchCounter: (Int, Int) -> String
    val exportLabel: String
    val fitPageToScreen: String
    val voiceNoteLabel: String
    val stopwatchLabel: String
    val timerLabel: String
    val blinkLabel: String
    val allFilesAccessTitle: String
    val allFilesAccessDesc: String
    val grantAllFilesAccess: String
    val allFilesAccessGranted: String
    val renameFileLabel: String
    val withNotesLabel: String
    val originalOnlyLabel: String
    val editingToggleLabel: String
    val speedLabel: String
    val recordVoiceHint: String
    val recordingInProgress: String
    val reRecordLabel: String
    val folderIconColorLabel: String
    val classRecordingLabel: String
    val classRecordingSetupTitle: String
    val aspectRatioLabel: String
    val recordNoiseCancelledAudioLabel: String
    val startRecordingLabel: String
    val savingProgressTitle: String
    val recTabVideoLabel: String
    val recTabCameraSyncLabel: String
    val recTabExtrasLabel: String
    val recFpsQualityLabel: String
    val recFollowZoomLabel: String
    val recCountdownLabel: String
    val recLaserSpotlightLabel: String
    val recFacecamSourceLabel: String
    val recAudioSourceLabel: String
    val recWatermarkLabel: String
    val recIntroCardLabel: String
    val recAutoChaptersLabel: String
    val recSyncOffsetLabel: String
    val recSenderModeBtn: String
    val recMyRecordingsBtn: String
    val recAddChapterLabel: String
    val recMuteMicLabel: String
    val recUnmuteMicLabel: String
    val waveHeightLabel: String
    val customSizeLabel: String
    val openPowerPointWord: String
    // 8 Themes & Continuous Voice Dictation
    val designThemeLabel: String
    val designThemeDesc: String
    val themeCatAll: String
    val themeCatCyber: String
    val themeCatAurora: String
    val themeCatNebula: String
    val themeCatSolar: String
    val activeThemeBadge: String
    val voiceListeningContinuous: String
    val voicePausedLabel: String
    val voicePauseBtn: String
    val voiceResumeBtn: String
    val voiceStopBtn: String
    // Theme Store i18n
    val themeStoreTitle: String
    val themeStoreOpenBtn: String
    val themeTabThemes: String
    val themeTabAnimations: String
    val themeTabIcons: String
    val themeTabButtons: String
    val themeTabLookFonts: String
    val themeTabStudio: String
    val themePreviewContextApp: String
    val themePreviewContextToolbars: String
    val themePreviewContextButtons: String
    val themeAnimStaticTitle: String
    val themeAnimStaticDesc: String
    val themeAnimDynamicTitle: String
    val themeAnimDynamicDesc: String
    val themeButtonShapeTitle: String
    val themeSlidersTitle: String
    val themeSliderBtnRadius: String
    val themeSliderGlassBlur: String
    val themeSerialToolsHint: String
    val themeSearchPlaceholder: String
    val themeCatMinimal: String
    val themeCatAmoled: String
    val themeCatPaper: String
    val themeCatMyStudio: (Int) -> String
    val themeNoMatch: String
    val themeCreateInStudio: String
    val themeApplyFullPack: String
    val themeReapplyFullPack: String
    val themeColorsOnly: String
    val themeActivePack: String
    val themeModeAuto: String
    val themeMaterialYouTitle: String
    val themeMaterialYouDesc: String
    val themeMaterialYouActiveNote: String
    val themeHighContrastWarning: String
    val themeHighContrastTurnOff: String
    val themeUiIconPacksTitle: String
    val themeUiIconPacksDesc: String
    val themeToolIconsTitle: String
    val themeToolIconsDesc: String
    val themeLauncherIconTitle: String
    val themeLauncherIconDesc: String
    val themeUiFontTitle: String
    val themeSurfaceSectionTitle: String
    val themeGlassOpacityLabel: String
    val themeCornerScaleLabel: String
    val themeWallpaperSectionTitle: String
    val themePickWallpaper: String
    val themeChangeWallpaper: String
    val themeRemoveWallpaper: String
    val themeWallpaperDimLabel: String
    val themeDockAudioTitle: String
    val themeSoundProfileLabel: String
    val themeTestTap: String
    val themeStudioTitle: String
    val themeStudioEditTitle: String
    val themeStudioImportBtn: String
    val themeStudioNameLabel: String
    val themeStudioBadgeLabel: String
    val themeStudioPaletteLabel: String
    val themeStudioLinearBg: String
    val themeStudioCardRadius: String
    val themeStudioDockRadius: String
    val themeStudioLivePreview: String
    val themeStudioBundledStyles: String
    val themeStudioSaveApply: String
    val themeStudioUpdateApply: String
    val themeStudioExport: String
    val themeStudioCancelEdit: String
    val themeStudioSavedPacks: (Int, Int) -> String
    val themeStudioLimitWarning: String
    val themeStudioApplyBtn: String
    val themeResetTitle: String
    val themeResetMsg: String
    val themeResetConfirm: String
    val themePackAppliedMsg: String
    val themePaletteAppliedMsg: String
    val themeCustomSavedMsg: (String) -> String
    val themeCustomDeletedMsg: String
    val themeResetDoneMsg: String
    val themeWallpaperAppliedMsg: String
    val themeWallpaperFailedMsg: String
    val themeWallpaperRemovedMsg: String
    val themeExportedMsg: (String) -> String
    val themeExportFailedMsg: String
    val themeImportedMsg: (String) -> String
    val themeImportInvalidMsg: String
    val themeLauncherChangedMsg: (String) -> String
    val themeLauncherFailedMsg: String
    // Individual Icon Designer, Button/Border/Folder Studio & Recording Studio
    val themeIndividualIconsTitle: String
    val themeIndividualIconsDesc: String
    val themeResetIconsBtn: String
    val themeIconsResetMsg: String
    val themeButtonStudioTitle: String
    val themeButtonBlurLabel: String
    val themeBorderStudioTitle: String
    val themeBorderThicknessLabel: String
    val themeIconFrameLabel: String
    val themeFolderStyleTitle: String
    val themeCanvasScaleTitle: String
    val themeProCombosTitle: String
    val themeProCombosDesc: String
    val themeApplyComboBtn: String
    val themeComboAppliedMsg: (String) -> String
    val themeEditorToolIconsTitle: String
    val themeEditorToolIconsDesc: String
    val themeResetToolIconsBtn: String
    val themeToolIconsResetMsg: String
    val themeToolRingLabel: String
    val themeCornerPresetsLabel: String
    val themeContrastOkLabel: String
    val themeContrastLowLabel: String
    val recCleanModeLabel: String
    val recTeleprompterLabel: String
    val recTeleprompterHint: String
    val recSnapshotLabel: String
    val recSnapshotSavedMsg: String
    val recCustomChapterTitle: String
    val recCustomChapterHint: String
    val recMicGainLabel: String
    val recMicCheckBtn: String
    val recFramingPreviewTitle: String
    val recPipToggleLabel: String
    val themePreviewTitle: String
    val themePreviewFixed: String
    val themePreviewOff: String
    val themePreviewHomeLabel: String
    val themePreviewEditorLabel: String
    val themePreviewUndo: String
    val themeExtractWallpaperColors: String
    val themeWallpaperColorsExtractedMsg: String
    val themeSyncHarmonyLabel: String
    val themeSyncHarmonyDesc: String
    val themeSelectionSubToolsLabel: String
    val selectBoxLabel: String
    val selectLassoLabel: String
    val selectStrokeLabel: String
    val themeAllPenNibsLabel: String
    val themeHighlighterSubToolsLabel: String
    val themeEraserSubToolsLabel: String
    val themeActiveStylesSummaryTitle: String
    val themeEditInTabBtn: String
    // v4 Step 1: Onboarding, Synced/External, Recent Locate Missing, File Info
    val onboardingWelcomeSetup: String
    val onboardingTwoStepsBadge: String
    val onboardingStep1Title: String
    val onboardingRequiredBadge: String
    val onboardingGrantedBadge: String
    val onboardingStep1Desc: String
    val onboardingStep2Title: String
    val onboardingTwoWaySyncBadge: String
    val onboardingStep2Desc: String
    val onboardingSyncRootLabel: String
    val onboardingSyncRootEmpty: String
    val onboardingFallbackTitle: String
    val onboardingIfDeniedBadge: String
    val onboardingFallbackDesc: String
    val onboardingContinueBtn: String
    val onboardingSkipLimitedBtn: String
    val filterAll: String
    val filterSynced: String
    val filterExternal: String
    val badgeSynced: String
    val badgeExternal: String
    val badgeVector: String
    val badgeAutoSaved: String
    val recentLast20Title: String
    val missingFileTag: String
    val locateFileBtn: String
    val smartRelinkTitle: String
    val smartRelinkDesc: String
    val relinkSuccessMsg: String
    val relinkFailedMsg: String
    val fileInfoMenu: String
    val fileInfoTypeLabel: String
    val fileInfoSizePagesLabel: String
    val fileInfoLastEditedLabel: String
    val fileInfoSyncEngineLabel: String
    val fileInfoVirtualSourceNote: String
    val fileInfoOpenLocation: String
    val fileInfoCopyPath: String
    val fileInfoPathCopied: String
    val fileInfoLocationUnavailable: String
    val alwaysReplaceOriginalLabel: String
    val alwaysReplaceOriginalDesc: String
    // v4 Remaining Features: Multi-Tab, Incremental Save, Conflict, Format-Aware, Mapper, AppTrash, Secure Lock
    val autoSavedIncrementalStatus: String
    val exportFlattenedPdf: String
    val unsavedTabPrompt: String
    val closeTabLabel: String
    val formatSaveTitle: String
    val formatSaveSubtitle: String
    val savePdfSameFolder: String
    val saveToSyncFolder: String
    val chooseLocation: String
    val conflictDetectedTitle: String
    val conflictDetectedMessage: String
    val conflictOverwrite: String
    val conflictReloadDisk: String
    val limitedModeCloudNotice: String
    val directAutoSaveBadge: String
    val destinationMapperTitle: String
    val destinationMapperSubtitle: String
    val bulkAllOriginal: String
    val bulkAllOneFolder: String
    val bulkCustomize: String
    val destOriginalLocation: String
    val destSyncSubfolder: String
    val destSameFolderPdf: String
    val plusFabSyncRuleHint: String
    val trashOriginalPathLabel: String
    val trashExpiresInDays: String
    val phoneManagerTrashTitle: String
    val phoneManagerTrashBody: String
    val insufficientSpaceTrash: String
    val trashFreeSpaceOk: String
    val lockTypeSimple: String
    val lockTypeSimpleDesc: String
    val lockTypeSecure: String
    val lockTypeSecureDesc: String
    val aes256Badge: String
    val recoveryKeyTitle: String
    val recoveryKeySubtitle: String
    val recoveryKeyConfirmSaved: String
    val unlockWithRecoveryKey: String
    val enterRecoveryKeyLabel: String
    val invalidRecoveryKey: String
    val biometricUnlockLabel: String
    val secureLockTimeoutLabel: String
    val timeoutImmediate: String
    val timeout30s: String
    val timeout1m: String
    val timeout5m: String
    val incrementalAutoSaveTitle: String
    val incrementalAutoSaveSubtitle: String
    val topTabsModeLabel: String
    val topTabsAutoHide: String
    val topTabsAlwaysOn: String
    val topTabsAlwaysOff: String
    val exitReadingModeLabel: String
    val readingModeHint: String
    val themeBarMainLabel: String
    val themeBarLeftLabel: String
    val themeBarRightLabel: String
    val themeBarSubHlLabel: String
    val themeBarSubInsertLabel: String
    // Update 6: Whiteboard Geometry, Split-Screen & Presentation Mode
    val syncScrollLabel: String
    val sendToOtherPane: String
    val speakerNotesLabel: String
    val speakerNotesHint: String
    val blackScreenLabel: String
    val whiteScreenLabel: String
    val tapAnywhereToResume: String
    val stickyNotesOnPageLabel: String
    // Update 7: Inline PDF Forms, Audio-Synced Ink & SM-2 Flashcards
    val pdfFormFillLabel: String
    val inlineFormTapHint: String
    val flashcardsReviewTitle: String
    val dueCardsCount: (Int) -> String
    val sm2Again: String
    val sm2Hard: String
    val sm2Good: String
    val sm2Easy: String
    val createFlashcardLabel: String
    val exportMarkdownLabel: String
    val exportStudySheetPdfLabel: String
    val audioSyncWritingLabel: String
    val writeWhileRecordingLabel: String
    val tapInkToSeekHint: String
    // Update 8: Desktop Overlay Dock, Edge-Peek & One-Tap Capture
    val overlayCaptureToSlate: String
    val overlayCaptureSavedMsg: String
    val overlayEdgePeekTapHint: String
    val overlayServiceActiveTitle: String
    val overlayServiceActiveSubtitle: String
    val overlayStopAction: String
    val overlayOpenInSlate: String
    // Update 9: Home Drag-Drop, Recents Grouping, Global Search Filters & Recycle Bin Preview
    val recentGroupToday: String
    val recentGroupThisWeek: String
    val recentGroupEarlier: String
    val dropOnFolderHint: String
    val filterDateAll: String
    val filterDateToday: String
    val filterDateWeek: String
    val filterDateMonth: String
    val filterTypeAll: String
    val filterTypePdf: String
    val filterTypeAnnotated: String
    val filterTypeOcr: String
    val previewFolderContents: String
    val restoreWholeFolder: String
    val restoreSingleItem: String
    val folderEmptyInside: String
    val globalSearchTitle: String
    val noSearchResults: String
    // Update 10: Google Drive Two-Way Sync, Browser & Incremental Backup
    val driveTwoWaySyncBtn: String
    val driveBrowseFilesBtn: String
    val driveRemoteFilesTitle: String
    val driveRestoreFileBtn: String
    val driveNoFilesFound: String
    val driveSyncingLabel: String
    val incrementalBackupBtn: String
    val fullBackupBtn: String
    val backupProgressTitle: String
    val restoreProgressTitle: String
}

object BanglaStrings : AppStrings {
    override val appName = "SLATE"
    override val tagline = "WRITE EVERYTHING • অফলাইন বাংলা + English স্টুডিও"
    override val navHome = "হোম"
    override val navRecent = "সাম্প্রতিক"
    override val navFavorites = "ফেভারিট"
    override val navSettings = "সেটিংস"
    override val homeTitle = "ফাইলসমূহ"
    override val searchPlaceholder = "ফাইল, PDF টেক্সট, ট্যাগ বা নোট খুঁজুন..."
    override val smartFolders = "স্মার্ট ফোল্ডার"
    override val smartThisWeek = "এই সপ্তাহে খোলা"
    override val smartFavorites = "ফেভারিট"
    override val smartLargeFiles = "বড় ফাইল"
    override val smartByTag = "ট্যাগ অনুযায়ী"
    override val recycleBin = " রিসাইকেল বিন"
    override val folders = "ফোল্ডারসমূহ"
    override val files = "PDF ফাইলসমূহ"
    override val emptyFolderTitle = "এখানে কোনো ফাইল বা ফোল্ডার নেই"
    override val emptyFolderHint = "নতুন নোটবুক, স্ক্যান বা ফোনের PDF/ছবি/Word/PPT খুলতে Open বা + বাটনে ট্যাপ করুন"
    override val newFolder = "নতুন ফোল্ডার"
    override val importPdf = "ফাইল খুলুন (PDF / ছবি / Word / PPT)"
    override val newBlankPdf = "নতুন ফাঁকা PDF / নোটবুক"
    override val pdfFromImages = "ছবি থেকে নতুন PDF"
    override val scanDocument = "স্ক্যান থেকে PDF"
    override val sortName = "নাম"
    override val sortDate = "তারিখ"
    override val sortSize = "সাইজ"
    override val ascending = "ঊর্ধ্বক্রম"
    override val descending = "নিম্নক্রম"
    override val gridView = "গ্রিড ভিউ"
    override val listView = "লিস্ট ভিউ"
    override val selectedCount: (Int) -> String = { count -> "${toBanglaDigits(count)}টি নির্বাচিত" }
    override val pagesCount: (Int) -> String = { count -> "${toBanglaDigits(count)} পৃষ্ঠা" }
    override val rename = "রিনেম"
    override val move = "মুভ"
    override val copy = "কপি"
    override val delete = "ডিলিট"
    override val duplicate = "ডুপ্লিকেট"
    override val favorite = "ফেভারিট করুন"
    override val unfavorite = "ফেভারিট সরান"
    override val share = "শেয়ার"
    override val mergePdfs = "মার্জ করুন"
    override val splitPdf = "ভাগ করুন (Split)"
    override val compressPdf = "কম্প্রেস"
    override val protectPdf = "পাসওয়ার্ড প্রোটেক্ট"
    override val unlockPdf = "পাসওয়ার্ড আনলক"
    override val exportImages = "ছবি এক্সপোর্ট (PNG/JPG)"
    override val printPdf = "প্রিন্ট"
    override val versionHistory = "সংস্করণ ইতিহাস"
    override val pinFolder = "পিন করুন"
    override val unpinFolder = "আনপিন করুন"
    override val lockFolder = "ফোল্ডার লক"
    override val unlockFolder = "লক সরান"
    override val changeColor = "রঙ পরিবর্তন"
    override val tagsAndNotes = "ট্যাগ ও নোট"
    override val setReminder = "রিমাইন্ডার"
    override val duplicateCheck = "ডুপ্লিকেট চেক"
    override val restore = "রিস্টোর"
    override val deleteForever = "স্থায়ীভাবে ডিলিট"
    override val emptyRecycleBin = "বিন খালি করুন"
    override val cancel = "বাতিল"
    override val confirm = "নিশ্চিত করুন"
    override val save = "সেভ"
    override val create = "তৈরি করুন"
    override val close = "বন্ধ"
    override val undo = "আনডু"
    override val redo = "রিডু"
    override val ok = "ঠিক আছে"
    override val saveSuccessInternal = "অ্যাপ ফোল্ডারে সেভ হয়েছে"
    override val savedToOriginalFile = "Saved to original location"
    override val saveFailedPrefix = "সেভ করা যায়নি: "
    override val saveAsCopy = "Save as copy"
    override val openButtonLabel = "Open"
    override val requestWritePermissionMsg = "মূল ফাইলে লেখা সম্ভব হয়নি। নিচে অনুমতি দিন অথবা \"Save as copy\" ব্যবহার করুন।"
    override val openWithReadOnlyUseOpenMsg = "এই এক্সটার্নাল ফাইলে সরাসরি সেভের অনুমতি নেই। \"Save as copy\" দিয়ে সেভ করুন।"
    override val chooseFileForWrite = "স্থায়ী অনুমতি দিন"
    override val saveAsFallbackMsg = "Save as copy দিয়ে সেভ করুন"
    override val readOnlyMode = "Read-Only লক"
    override val nightMode = "নাইট মোড"
    override val presentationMode = "প্রেজেন্টেশন মোড"
    override val splitScreenMode = "স্প্লিট স্ক্রিন"
    override val addPdfMerge = "PDF যোগ / মার্জ"
    override val goToPage = "পেজে যান"
    override val bookmarksAndToc = "বুকমার্ক ও সূচিপত্র"
    override val searchInPdf = "PDF-এ খুঁজুন"
    override val studySummary = "স্টাডি সামারি"
    override val flashcards = "ফ্ল্যাশকার্ড"
    override val aiAssistant = "AI সহায়তা"
    override val ocrPage = "OCR টেক্সট রূপান্তর"
    override val audioNotes = "অডিও নোট"
    override val voiceTyping = "বাংলা ভয়েস টাইপিং"
    override val zoomToWrite = "জুম করে লিখুন"
    override val quickPenBar = "কুইক পেন বার"
    override val ruler = "রুলার"
    override val protractor = "প্রটেক্টর"
    override val gridSnap = "গ্রিড ও স্ন্যাপ"
    override val shapeRecognition = "অটো শেপ রিকগনিশন"
    override val palmRejection = "পাম রিজেকশন"
    override val stylusOnly = "শুধু স্টাইলাস মোড"
    override val pageProperties = "পেজ প্রপার্টি"
    override val clearPage = "এই পেজ মুছুন"
    override val clearDocument = "পুরো ডকুমেন্টের অ্যানোটেশন মুছুন"
    override val exportNotesOnly = "শুধু অ্যানোটেশনসহ/ছাড়া এক্সপোর্ট"
    override val crashRecoveryTitle = "অসেভড কাজ পাওয়া গেছে"
    override val crashRecoveryMessage = "আগের সেশনে কিছু অসেভড অ্যানোটেশন ছিল। সেগুলো কি পুনরুদ্ধার করতে চান?"
    override val recoverDraft = "পুনরুদ্ধার করুন"
    override val discardDraft = "বাদ দিন"
    override val thumbnailSidebar = "থাম্বনেইল সাইডবার"
    override val addPageBefore = "আগে ফাঁকা পেজ যোগ"
    override val addPageAfter = "পরে ফাঁকা পেজ যোগ"
    override val addPageEnd = "শেষে ফাঁকা পেজ যোগ"
    override val importPdfHere = "এখানে অন্য PDF যোগ"
    override val duplicatePage = "পেজ ডুপ্লিকেট"
    override val rotate90 = "৯০° ঘোরান"
    override val rotate180 = "১৮০° ঘোরান"
    override val rotate270 = "২৭০° ঘোরান"
    override val exportPage = "এই পেজ এক্সপোর্ট"
    override val addBookmark = "বুকমার্ক যোগ"
    override val copyPage = "পেজ কপি"
    override val cutPage = "পেজ কাট"
    override val pastePage = "পেজ পেস্ট"
    override val deletePagesConfirm: (Int) -> String = { count -> "${toBanglaDigits(count)}টি পেজ ডিলিট হবে। আপনি কি নিশ্চিত?" }
    override val cannotDeleteLastPage = "শেষ একটি পেজ ডিলিট করা যাবে না (PDF ফাঁকা থাকতে পারে না)।"
    override val selectAll = "সব নির্বাচন"
    override val deselectAll = "নির্বাচন বাতিল"
    override val invertSelection = "উল্টো নির্বাচন"
    override val rangeSelect = "রেঞ্জ সিলেক্ট"
    override val extractPdf = "নতুন PDF এক্সট্র্যাক্ট"
    override val sendToFile = "অন্য ফাইলে পাঠান"
    override val aiConsentTitle = "অফলাইন স্টাডি সহায়তা ও গোপনীয়তা"
    override val aiConsentDesc = "সব তথ্য আপনার ফোনে অফলাইনেই প্রক্রিয়াজাত হয়।"
    override val aiAllowAndSend = "চালু করুন"
    override val aiSummarize = "সারসংক্ষেপ"
    override val aiTranslateBnEn = "বাংলা ↔ ইংরেজি অনুবাদ"
    override val aiExplainSimple = "সহজ ব্যাখ্যা"
    override val aiGenerateMcq = "MCQ প্রশ্ন তৈরি"
    override val aiOfflineNotice = "সব স্টাডি সহায়তা অফলাইনেই কাজ করে।"
    override val settingsTitle = "সেটিংস"
    override val themeSection = "থিম ও ভাষা"
    override val themeLight = "লাইট"
    override val themeDark = "ডার্ক"
    override val themeSystem = "সিস্টেম"
    override val highContrast = "হাই-কন্ট্রাস্ট থিম"
    override val languageLabel = "অ্যাপের ভাষা"
    override val editorDefaults = "এডিটর ও সেভ সেটিংস"
    override val saveModeLabel = "অ্যানোটেশন সেভ মোড"
    override val saveModeEditable = "Editable (স্ট্যান্ডার্ড অবজেক্ট)"
    override val saveModeFlatten = "Flatten (পেজের সাথে মিশিয়ে ফেলা)"
    override val autoSaveLabel = "অটো-সেভ"
    override val keepBackupOnReplace = "মূল ফাইল রিপ্লেসের আগে ব্যাকআপ রাখুন"
    override val stylusSection = "স্টাইলাস ও লেখা"
    override val handwritingSmoothing = "হাতের লেখা স্মুথিং"
    override val scribbleToErase = "আঁচড় কেটে মোছা (Scribble to Erase)"
    override val oneHandedAndAccess = "একহাতে ব্যবহার ও অ্যাক্সেসিবিলিটি"
    override val oneHandedMode = "একহাতে ব্যবহার মোড (নিচে টুলবার)"
    override val leftHandedMode = "বাম-হাতি লেআউট"
    override val largeButtonsMode = "বড় বাটন মোড"
    override val storageAndBackup = "স্টোরেজ, ক্যাশ ও ব্যাকআপ"
    override val clearCache = "ক্যাশ পরিষ্কার করুন"
    override val recycleRetention = "রিসাইকেল বিন সময়সীমা"
    override val backupZipExport = "সম্পূর্ণ ZIP ব্যাকআপ এক্সপোর্ট"
    override val restoreZipImport = "ZIP ব্যাকআপ থেকে রিস্টোর"
    override val driveBackupSync = "Google Drive / ক্লাউড ব্যাকআপ"
    override val appLockSection = "নিরাপত্তা ও অ্যাপ লক"
    override val enableAppLock = "অ্যাপ লক (পিন / বায়োমেট্রিক)"
    override val blockScreenshots = "স্ক্রিনশট ও Recent Apps প্রিভিউ বন্ধ"
    override val aboutSection = "অ্যাপ সম্পর্কে"
    override val recentFiles = "সাম্প্রতিক ফাইল (শেষ ২০টি)"
    override val studyProgress = "পড়ার অগ্রগতি ও সাপ্তাহিক রিপোর্ট"
    override val pomodoroTimer = "পোমোডোরো স্টাডি টাইমার"
    override val startTimer = "শুরু"
    override val pauseTimer = "বিরতি"
    override val resetTimer = "রিসেট"
    override val knowIt = "জানি"
    override val dontKnow = "জানি না"
    override val flipCard = "কার্ড ঘোরান"
    override val lockPromptTitle = "SLATE লক করা আছে"
    override val enterPin = "পিন দিন"
    override val unlockWithBiometric = "ফিঙ্গারপ্রিন্ট দিয়ে খুলুন"
    override val wrongPin = "ভুল পিন, আবার চেষ্টা করুন"
    override val moreOptions = "আরও অপশন"
    override val toolsLabel = "টুলস"
    override val pagesLabel = "পেজ"
    override val missingSourceFile = "মূল ফাইল অনুপস্থিত"
    override val allFilesPermissionTitle = "ফাইলে লেখা সম্ভব হয়নি"
    override val allFilesPermissionMsg = "মূল ফাইলের ওপর লেখার অনুমতি না থাকায় Save ব্যর্থ হয়েছে। \"Save as copy\" দিয়ে নতুন কপি সেভ করুন।"
    override val grantPermission = "Save as copy"
    override val saveCopyAutomatically = "বাতিল"
    override val savedAutoFallback = "নতুন কপি হিসেবে সেভ হয়েছে"
    override val newWhiteboard = "নতুন হোয়াইটবোর্ড (MozaBook 16:9)"
    override val backgroundPanelTitle = "ব্যাকগ্রাউন্ড"
    override val treasureBoxTitle = "ট্রেজার বক্স"
    override val myComputerTitle = "মাই কম্পিউটার"
    override val webSplitMode = "ওয়েব ব্রাউজার স্প্লিট"
    override val whiteboardMode = "হোয়াইটবোর্ড মোড"
    override val desktopOverlayMode = "ডেস্কটপ ওভারলে (সব অ্যাপের ওপর আঁকা)"
    override val colorBoardTitle = "কালার বোর্ড"
    override val hardTippedPen = "হার্ড-টিপড কলম"
    override val exportWordDocx = "Word (.docx)"
    override val exportPptxSlides = "PowerPoint (.pptx)"
    override val unsavedExitTitle = "বর্তমান ফাইল সেভ করা হয়নি"
    override val unsavedExitMessage = "বর্তমান ফাইলের পরিবর্তন সেভ করা হয়নি, সেভ করবেন?"
    override val importingFileWait = "ফাইল ইমপোর্ট হচ্ছে..."
    override val captureToBoard = "বোর্ডে ক্যাপচার"
    override val readAloudTts = "পড়ে শোনান (TTS)"
    override val saveStatusSaved = "সেভ হয়েছে"
    override val saveStatusSaving = "সেভ হচ্ছে..."
    override val saveStatusUnsaved = "অসংরক্ষিত পরিবর্তন আছে"
    override val saveStatusFailed = "সেভ ব্যর্থ"
    override val openWithReadOnlySaveAsNotice = "আসল ফাইলে লেখার অনুমতি নেই। অ্যাপের ভেতরের \"Open\" বাটন দিয়ে ফাইলটি খুলুন অথবা \"Save as copy\" ব্যবহার করুন।"
    override val pptxJpgImageSlideNote = "PPTX ও JPG এক্সপোর্টে প্রতিটি পেজ ছবি হিসেবে রেন্ডার হবে (প্রতি স্লাইডে একটা পেজের ছবি)।"
    override val crashRecoveryPromptShort = "অসংরক্ষিত কাজ পুনরুদ্ধার করবেন?"
    override val sendToDevice = "অন্য ডিভাইসে পাঠাও (.slate)"
    override val largeFileCloudLimitMsg = "অন্য ডিভাইসে এডিটেবল নোটসহ পাঠাতে .slate শেয়ার ব্যবহার করুন।"
    override val incomingTransferTitle = "SLATE নোটবুক (.slate)"
    override val incomingTransferPrompt: (String, String) -> String = { name, mb -> "ফাইল: $name ($mb MB)" }
    override val downloadAndSave = "ইমপোর্ট ও সেভ"
    override val workspaceFolderTitle = "ওয়ার্কস্পেস ফোল্ডার সিঙ্ক"
    override val workspaceFolderPromptDesc = "ফোনের একটি ফোল্ডার বেছে নিন। ওই ফোল্ডারের সব PDF স্বয়ংক্রিয়ভাবে SLATE-এ সিঙ্ক হবে ও সেখানেই সেভ থাকবে।"
    override val chooseWorkspaceFolder = "ওয়ার্কস্পেস ফোল্ডার বাছাই করুন"
    override val syncWorkspaceNow = "ফোল্ডার এখনই স্ক্যান করুন"
    override val syncWorkspaceBtn = "সিঙ্ক করুন"
    override val openWithBadge = "Open With"
    override val deviceConnectionTitle = "ডিভাইস শেয়ারিং (.slate)"
    override val deviceConnectionDesc = "অন্য ডিভাইসের SLATE অ্যাপে এডিটেবল নোটসহ পাঠাতে .slate ফরম্যাট ব্যবহৃত হয়।"
    override val googleDriveBackupTitle = "Google Drive ব্যাকআপ (ঐচ্ছিক)"
    override val googleDriveBackupDesc = "নিজের ব্যক্তিগত Google Drive-এ PDF ব্যাকআপ রাখুন। বড় ফাইলের জন্য আদর্শ।"
    override val sparkQuotaLabel = "লোকাল স্টোরেজ ব্যবহার"
    override val transferTtlNote = "শেয়ার করা .slate ফাইল সরাসরি অন্য ডিভাইসের SLATE অ্যাপে খোলে।"
    override val grantWriteAccessFile = "আসল ফাইলে অনুমতি দিন"
    override val grantFolderAccess = "প্যারেন্ট ফোল্ডার লিংক করুন"
    override val fullscreenModeLabel = "ফুলস্ক্রিন মোড"
    override val fillOpacityLabel = "ভরাট স্বচ্ছতা (Fill Opacity)"
    override val borderWidthLabel = "বর্ডার প্রস্থ"
    override val textHighlightLabel = "টেক্সট হাইলাইট"
    override val boxBackgroundLabel = "বক্স ব্যাকগ্রাউন্ড"
    override val boxBorderLabel = "বক্স বর্ডার"
    override val centerPointLabel = "কেন্দ্রবিন্দু"
    override val incircleLabel = "অন্তরবৃত্ত"
    override val circumcircleLabel = "পরিবৃত্ত"
    override val cropImageLabel = "ছবি ক্রপ করুন"
    override val applyCropLabel = "ক্রপ প্রয়োগ করুন"
    override val websiteUrlLabel = "ওয়েবসাইট URL"
    override val pointOnlyLabel = "লেজার ট্রেইল"
    override val fadeDurationLabel = "মিলিয়ে যাওয়ার সময়"
    override val eraserFilterPen = "কলম"
    override val eraserFilterHighlighter = "হাইলাইটার"
    override val eraserFilterShape = "আকৃতি"
    override val eraserFilterText = "টেক্সট"
    override val laserPointerLabel = "লেজার পয়েন্টার"
    override val pageLayoutTitle = "পেজ লেআউট"
    override val pageColorLabel = "পেজের রঙ"
    override val pageSizeLabel = "পেজের সাইজ"
    override val pageOrientationLabel = "ওরিয়েন্টেশন"
    override val pageTemplateLabel = "পেজের টেম্পলেট"
    override val importLabel = "ইমপোর্ট"
    override val displayOverlayMode = "ডিসপ্লে ওভারলে"
    override val modeLabel = "মোড"
    override val applyToNewPagesNote = "এই পরিবর্তন শুধু নতুন যুক্ত করা পেজগুলোতে প্রয়োগ হবে; আগের পেজ অপরিবর্তিত থাকবে।"
    override val bringForward = "এক ধাপ সামনে আনুন"
    override val sendBackward = "এক ধাপ পেছনে নিন"
    override val flipHorizontal = "আনুভূমিক ফ্লিপ (H)"
    override val flipVertical = "উল্লম্ব ফ্লিপ (V)"
    override val eraserFilterImage = "ছবি"
    override val eraserFilterSticker = "স্টিকার"
    override val eraserFilterStickyNote = "স্টিকি নোট"
    override val eraserFilterLink = "লিংক"
    override val eraserFilterStamp = "স্ট্যাম্প"
    override val eraserFilterSignature = "স্বাক্ষর"
    override val coverPhotoLabel = "কভার ফটো"
    override val yesLabel = "হ্যাঁ"
    override val noLabel = "না"
    override val geometryHelperStyleLabel = "সহায়ক রেখার ধরন"
    override val doneLabel = "সম্পন্ন"
    override val overallOpacityLabel = "স্বচ্ছতা (Opacity)"
    override val searchMatchCounter: (Int, Int) -> String = { cur, total -> "${toBanglaDigits(cur)} / ${toBanglaDigits(total)}" }
    override val exportLabel = "Export"
    override val fitPageToScreen = "Fit Page to Screen"
    override val voiceNoteLabel = "Voice Note"
    override val stopwatchLabel = "Stopwatch"
    override val timerLabel = "Timer"
    override val blinkLabel = "ব্লিঙ্ক (Blink)"
    override val allFilesAccessTitle = "সব ফাইলে সরাসরি সেভ অনুমতি"
    override val allFilesAccessDesc = "ফোনের স্টোরেজ থেকে Open with দিয়ে খোলা PDF-এ সরাসরি একই ফাইলে সেভ করতে All Files Access চালু করুন।"
    override val grantAllFilesAccess = "অনুমতি চালু করুন"
    override val allFilesAccessGranted = "সব ফাইলে সেভ অনুমতি চালু আছে"
    override val renameFileLabel = "ফাইলের নাম (Rename)"
    override val withNotesLabel = "With Notes (নোটসহ)"
    override val originalOnlyLabel = "Original Only (নোট ছাড়া)"
    override val editingToggleLabel = "এডিটিং"
    override val speedLabel = "স্পিড"
    override val recordVoiceHint = "ভয়েস নোট রেকর্ড করতে মাইকে ট্যাপ করুন"
    override val recordingInProgress = "রেকর্ডিং চলছে..."
    override val reRecordLabel = "আবার রেকর্ড"
    override val folderIconColorLabel = "আইকনের রঙ"
    override val classRecordingLabel = "রেকর্ডিং"
    override val classRecordingSetupTitle = "ক্লাস ও ক্যানভাস রেকর্ডিং"
    override val aspectRatioLabel = "ভিডিও অনুপাত (Aspect Ratio)"
    override val recordNoiseCancelledAudioLabel = "নয়েজ-মুক্ত অডিও রেকর্ড করুন"
    override val startRecordingLabel = "রেকর্ডিং শুরু করুন"
    override val savingProgressTitle = "ফাইল সেভ হচ্ছে"
    override val recTabVideoLabel = "ভিডিও"
    override val recTabCameraSyncLabel = "ক্যামেরা ও সিঙ্ক"
    override val recTabExtrasLabel = "ব্র্যান্ডিং ও চ্যাপ্টার"
    override val recFpsQualityLabel = "ফ্রেম রেট ও কোয়ালিটি"
    override val recFollowZoomLabel = "Zoom-Follow ক্যামেরা (জুম করলে ভিডিওতেও জুম হবে)"
    override val recCountdownLabel = "৩-২-১ কাউন্টডাউন"
    override val recLaserSpotlightLabel = "লেজার ও স্পটলাইট রেকর্ড করুন"
    override val recFacecamSourceLabel = "ফেসক্যাম / এক্সটার্নাল ক্যামেরা (PiP)"
    override val recAudioSourceLabel = "অডিও / মাইক সোর্স"
    override val recWatermarkLabel = "ওয়াটারমার্ক (শিক্ষক/চ্যানেলের নাম)"
    override val recIntroCardLabel = "শুরুতে ২ সেকেন্ডের ইন্ট্রো কার্ড"
    override val recAutoChaptersLabel = "অটো পেজ চ্যাপ্টার ও টাইমস্ট্যাম্প (.txt/.srt)"
    override val recSyncOffsetLabel = "০ms সিঙ্ক ক্যালিব্রেশন (Pen-to-AV Offset)"
    override val recSenderModeBtn = "এই ডিভাইস Webcam/Mic বানান"
    override val recMyRecordingsBtn = "আমার রেকর্ডিংসমূহ"
    override val recAddChapterLabel = "চ্যাপ্টার"
    override val recMuteMicLabel = "মিউট"
    override val recUnmuteMicLabel = "আনমিউট"
    override val waveHeightLabel = "ঢেউয়ের উচ্চতা"
    override val customSizeLabel = "কাস্টম সাইজ"
    override val openPowerPointWord = "PowerPoint / Word খুলুন (.pptx, .ppt, .docx, .doc)"
    override val designThemeLabel = "অ্যাপ থিম ও অরোরা স্টাইল (৮টি)"
    override val designThemeDesc = "সিলেক্ট করা থিমের রঙ, বর্ডার গ্লো ও অ্যাটমোস্ফিয়ার লাইট ও ডার্ক দুই মোডেই পুরো অ্যাপে থাকবে"
    override val themeCatAll = "সব (৮)"
    override val themeCatCyber = "সাইবার"
    override val themeCatAurora = "অরোরা"
    override val themeCatNebula = "নেবুলা"
    override val themeCatSolar = "সোলার"
    override val activeThemeBadge = "সক্রিয়"
    override val voiceListeningContinuous = "শুনছি... (বিরতিতে বন্ধ হবে না)"
    override val voicePausedLabel = "ভয়েস বিরতিতে আছে"
    override val voicePauseBtn = "বিরতি"
    override val voiceResumeBtn = "চালু করুন"
    override val voiceStopBtn = "শেষ"
    override val themeStoreTitle = "SLATE থিম ও আইকন স্টোর"
    override val themeStoreOpenBtn = "স্টোর খুলুন"
    override val themeTabThemes = "থিম"
    override val themeTabAnimations = "অ্যানিমেশন"
    override val themeTabIcons = "আইকন"
    override val themeTabButtons = "বাটন ও শেপ"
    override val themeTabLookFonts = "লুক ও ফন্ট"
    override val themeTabStudio = "স্টুডিও"
    override val themePreviewContextApp = "অ্যাপ + টুলবার"
    override val themePreviewContextToolbars = "৩ এডিটর বার"
    override val themePreviewContextButtons = "সব বাটন"
    override val themeAnimStaticTitle = "স্ট্যাটিক ও প্রশান্ত অ্যাম্বিয়েন্ট (৫)"
    override val themeAnimStaticDesc = "শূন্য-ব্যাটারি খরচ, চোখে আরামদায়ক ও মনোযোগ ধরে রাখার উপযোগী"
    override val themeAnimDynamicTitle = "ডাইনামিক প্রবহমান অ্যানিমেশন (৫)"
    override val themeAnimDynamicDesc = "লাইট ও ডার্ক উভয় মোডে কোমল আলোক-প্রবাহ ও ফোকাস"
    override val themeButtonShapeTitle = "বাটন শেপ জ্যামিতি (৬)"
    override val themeSlidersTitle = "রিয়েল-টাইম রেডিয়াস, বর্ডার ও গ্লাস স্লাইডার"
    override val themeSliderBtnRadius = "বাটন রেডিয়াস"
    override val themeSliderGlassBlur = "গ্লাস ব্লার (dp)"
    override val themeSerialToolsHint = "টুলবারের হুবহু সিরিয়াল অনুযায়ী স্লাইড করে টুল ও সাব-টুল বেছে নিন"
    override val themeSearchPlaceholder = "থিম খুঁজুন (Sage, Coral, Teal, Sky...)"
    override val themeCatMinimal = "মিনিমাল ও One UI"
    override val themeCatAmoled = "অ্যামোলেড (AMOLED)"
    override val themeCatPaper = "পেপার স্টাডি"
    override val themeCatMyStudio: (Int) -> String = { n -> "আমার স্টুডিও (${toBanglaDigits(n)})" }
    override val themeNoMatch = "কোনো থিম পাওয়া যায়নি"
    override val themeCreateInStudio = "স্টুডিওতে কাস্টম থিম বানান"
    override val themeApplyFullPack = "সম্পূর্ণ প্যাক প্রয়োগ"
    override val themeReapplyFullPack = "পুনরায় প্রয়োগ করুন"
    override val themeColorsOnly = "শুধু রঙ"
    override val themeActivePack = "সক্রিয় প্যাক"
    override val themeModeAuto = "অটো"
    override val themeMaterialYouTitle = "Material You ওয়ালপেপার রঙ"
    override val themeMaterialYouDesc = "সিস্টেম ওয়ালপেপারের রঙের সাথে স্বয়ংক্রিয়ভাবে মিলিয়ে নেবে"
    override val themeMaterialYouActiveNote = "Material You চালু থাকায় প্রিসেটের মূল রঙ ওভাররাইড হচ্ছে। নতুন থিম বাছলে এটি অটো বন্ধ হবে।"
    override val themeHighContrastWarning = "হাই-কন্ট্রাস্ট মোড চালু আছে — এটি সব থিমের রঙ, সারফেস, প্যাটার্ন এবং ওয়ালপেপার ওভাররাইট করে রেখেছে।"
    override val themeHighContrastTurnOff = "হাই-কন্ট্রাস্ট বন্ধ করুন"
    override val themeUiIconPacksTitle = "১. অ্যাপ UI আইকন প্যাক"
    override val themeUiIconPacksDesc = "নেভিগেশন বার, ফোল্ডার, সেটিংস ও এডিটর বাটনের আইকন স্টাইল বদলায়।"
    override val themeToolIconsTitle = "২. ক্যানভাস পেন ও টুল আইকন"
    override val themeToolIconsDesc = "ফ্লোটিং ডকের পেন, হাইলাইটার, ইরেজার, শেপ ও টেক্সট টুলের আইকন বদলায়।"
    override val themeLauncherIconTitle = "৩. হোম স্ক্রিন অ্যাপ আইকন"
    override val themeLauncherIconDesc = "অ্যান্ড্রয়েড হোম স্ক্রিনে SLATE অ্যাপের লঞ্চার আইকন পরিবর্তন করুন।"
    override val themeUiFontTitle = "UI ফন্ট ফ্যামিলি (বাংলা ও ইংরেজি)"
    override val themeSurfaceSectionTitle = "সারফেস ফিনিশ, গ্লাস ও কর্নার"
    override val themeGlassOpacityLabel = "কার্ড স্বচ্ছতা / গ্লাস"
    override val themeCornerScaleLabel = "কর্নার রাউন্ডনেস স্কেল"
    override val themeWallpaperSectionTitle = "ওয়ালপেপার ও ব্যাকগ্রাউন্ড প্যাটার্ন"
    override val themePickWallpaper = "গ্যালারি থেকে ওয়ালপেপার"
    override val themeChangeWallpaper = "ওয়ালপেপার পরিবর্তন"
    override val themeRemoveWallpaper = "সরান"
    override val themeWallpaperDimLabel = "ওয়ালপেপার ডার্ক/ডিম ওভারলে"
    override val themeDockAudioTitle = "টুলবার ডক ও ট্যাপ সাউন্ড/হ্যাপটিক"
    override val themeSoundProfileLabel = "ট্যাপ সাউন্ড ও হ্যাপটিক প্রোফাইল"
    override val themeTestTap = "টেস্ট ট্যাপ"
    override val themeStudioTitle = "কাস্টম থিম স্টুডিও"
    override val themeStudioEditTitle = "কাস্টম থিম এডিট করুন"
    override val themeStudioImportBtn = "ইমপোর্ট"
    override val themeStudioNameLabel = "থিমের নাম"
    override val themeStudioBadgeLabel = "ট্যাগলাইন / ব্যাজ"
    override val themeStudioPaletteLabel = "রঙের প্যালেট"
    override val themeStudioLinearBg = "লিনিয়ার গ্রেডিয়েন্ট ক্যানভাস"
    override val themeStudioCardRadius = "কার্ড কর্নার রেডিয়াস"
    override val themeStudioDockRadius = "ডক কর্নার রেডিয়াস"
    override val themeStudioLivePreview = "লাইভ প্রিভিউ"
    override val themeStudioBundledStyles = "সংযুক্ত স্টাইল প্যাক"
    override val themeStudioSaveApply = "সেভ ও প্রয়োগ"
    override val themeStudioUpdateApply = "আপডেট ও প্রয়োগ"
    override val themeStudioExport = "এক্সপোর্ট"
    override val themeStudioCancelEdit = "এডিটিং বাতিল"
    override val themeStudioSavedPacks: (Int, Int) -> String = { cur, max -> "সেভ করা কাস্টম প্যাক (${toBanglaDigits(cur)}/${toBanglaDigits(max)})" }
    override val themeStudioLimitWarning = "সর্বোচ্চ ৩২টি কাস্টম থিম রাখা যায় — নতুন সেভ করলে সবচেয়ে পুরোনো প্যাকটি সরে যাবে।"
    override val themeStudioApplyBtn = "প্রয়োগ"
    override val themeResetTitle = "থিম স্টোর রিসেট করবেন?"
    override val themeResetMsg = "ডিফল্ট থিমের রঙ, আইকন প্যাক, টুল আইকন, ফন্ট, সারফেস, ওয়ালপেপার ও লঞ্চার আইকন ফিরিয়ে আনা হবে।"
    override val themeResetConfirm = "সব রিসেট করুন"
    override val themePackAppliedMsg = "সম্পূর্ণ থিম প্যাক প্রয়োগ হয়েছে"
    override val themePaletteAppliedMsg = "থিমের রঙ প্রয়োগ হয়েছে"
    override val themeCustomSavedMsg: (String) -> String = { name -> "কাস্টম থিম \"$name\" সেভ হয়েছে" }
    override val themeCustomDeletedMsg = "কাস্টম থিম ডিলিট হয়েছে"
    override val themeResetDoneMsg = "থিম ও আইকন ডিফল্টে রিসেট হয়েছে"
    override val themeWallpaperAppliedMsg = "কাস্টম থিম ওয়ালপেপার প্রয়োগ হয়েছে"
    override val themeWallpaperFailedMsg = "নির্বাচিত ছবি লোড করা যায়নি"
    override val themeWallpaperRemovedMsg = "ওয়ালপেপার সরানো হয়েছে"
    override val themeExportedMsg: (String) -> String = { name -> "থিম এক্সপোর্ট হয়েছে ($name)" }
    override val themeExportFailedMsg = "থিম এক্সপোর্ট ব্যর্থ হয়েছে"
    override val themeImportedMsg: (String) -> String = { name -> "\"$name\" ইমপোর্ট ও প্রয়োগ হয়েছে" }
    override val themeImportInvalidMsg = "সঠিক থিম ফাইল নয়"
    override val themeLauncherChangedMsg: (String) -> String = { label -> "অ্যাপ আইকন \"$label\"-এ পরিবর্তন হয়েছে।" }
    override val themeLauncherFailedMsg = "এই ডিভাইসে লঞ্চার আইকন পরিবর্তন করা যায়নি"
    override val themeIndividualIconsTitle = "প্রতিটি আইকন আলাদাভাবে কাস্টমাইজ"
    override val themeIndividualIconsDesc = "যেকোনো আইকনে ট্যাপ করে তার নাম ও কাজের সাথে মানানসই ভিন্ন ডিজাইন বেছে নিন"
    override val themeResetIconsBtn = "ডিফল্ট আইকন"
    override val themeIconsResetMsg = "সব কাস্টম আইকন ডিফল্টে রিসেট হয়েছে"
    override val themeButtonStudioTitle = "বাটন স্টাইল ও গ্লাস / ব্লার ফিনিশ"
    override val themeButtonBlurLabel = "গ্লাস ব্লার / হ্যালো তীব্রতা"
    override val themeBorderStudioTitle = "বর্ডার ও আইকন ফ্রেম"
    override val themeBorderThicknessLabel = "বর্ডার পুরুত্ব"
    override val themeIconFrameLabel = "আইকন ফ্রেমের আকার"
    override val themeFolderStyleTitle = "ফোল্ডার কার্ড ডিজাইন"
    override val themeCanvasScaleTitle = "এডিটর ক্যানভাস ও UI স্কেল"
    override val themeProCombosTitle = "ওয়ান-ট্যাপ প্রো লুক কম্বো"
    override val themeProCombosDesc = "থিম, বাটন, বর্ডার, ফোল্ডার, ফন্ট ও টুলবার এক ট্যাপে পরিপূর্ণ প্রফেশনাল লুকে সেট করুন"
    override val themeApplyComboBtn = "লুক প্রয়োগ"
    override val themeComboAppliedMsg: (String) -> String = { name -> "\"$name\" সম্পূর্ণ প্রো লুক প্রয়োগ হয়েছে" }
    override val themeEditorToolIconsTitle = "এডিটর টুলবার আইকন স্টুডিও"
    override val themeEditorToolIconsDesc = "কলম, হাইলাইটার, ইরেজার, হ্যান্ড, সিলেক্ট, লেজার, টেক্সট, শেপ ও ট্রেজার বক্সের স্যাম্পল ডিজাইন বাছুন"
    override val themeResetToolIconsBtn = "ডিফল্ট টুলস"
    override val themeToolIconsResetMsg = "এডিটর টুলবারের সব আইকন ডিফল্টে রিসেট হয়েছে"
    override val themeToolRingLabel = "সক্রিয় টুল সিলেকশন রিং"
    override val themeCornerPresetsLabel = "কর্নার প্রিসেট"
    override val themeContrastOkLabel = "কন্ট্রাস্ট ঠিক আছে"
    override val themeContrastLowLabel = "কম কন্ট্রাস্ট"
    override val recCleanModeLabel = "ক্লিন রেকর্ড (টুলবার লুকান)"
    override val recTeleprompterLabel = "টেলিপ্রম্পটার / লেকচার নোট"
    override val recTeleprompterHint = "এখানে আপনার লেকচার স্ক্রিপ্ট বা পয়েন্ট লিখুন (ভিডিওতে দেখা যাবে না)..."
    override val recSnapshotLabel = "স্ন্যাপশট"
    override val recSnapshotSavedMsg = "বর্তমান পেজের স্ন্যাপশট Pictures/SLATE-এ সেভ হয়েছে"
    override val recCustomChapterTitle = "চ্যাপ্টার বুকমার্ক যোগ"
    override val recCustomChapterHint = "যেমন: উপপাদ্য ২ বা গুরুত্বপূর্ণ সূত্র"
    override val recMicGainLabel = "মাইক ভলিউম / গেইন"
    override val recMicCheckBtn = "মাইক টেস্ট"
    override val recFramingPreviewTitle = "লাইভ ফ্রেম ও PiP প্রিভিউ"
    override val recPipToggleLabel = "ফেসক্যাম চালু/বন্ধ"
    override val themePreviewTitle = "লাইভ প্রিভিউ"
    override val themePreviewFixed = "Fixed"
    override val themePreviewOff = "Off"
    override val themePreviewHomeLabel = "হোম পেজ"
    override val themePreviewEditorLabel = "PDF এডিটর"
    override val themePreviewUndo = "Undo"
    override val themeExtractWallpaperColors = "ওয়ালপেপার থেকে রঙ নিন (১-ট্যাপ)"
    override val themeWallpaperColorsExtractedMsg = "ওয়ালপেপার থেকে সামঞ্জস্যপূর্ণ লাইট ও ডার্ক থিম তৈরি হয়েছে"
    override val themeSyncHarmonyLabel = "লাইট ↔ ডার্ক অটো হারমোনি"
    override val themeSyncHarmonyDesc = "এক মোডে রঙ বদলালে অন্য মোড স্বয়ংক্রিয়ভাবে মানানসই ও স্পষ্ট থাকবে"
    override val themeSelectionSubToolsLabel = "সিলেকশন সাব-টুল (এডিটর বারেও দেখাবে)"
    override val selectBoxLabel = "বক্স"
    override val selectLassoLabel = "ল্যাসো"
    override val selectStrokeLabel = "স্ট্রোক"
    override val themeAllPenNibsLabel = "কলমের সব নিব ও স্টাইল"
    override val themeHighlighterSubToolsLabel = "হাইলাইটার মোড"
    override val themeEraserSubToolsLabel = "ইরেজার মোড"
    override val themeActiveStylesSummaryTitle = "সক্রিয় স্টাইল সারসংক্ষেপ (Icons ও Look ট্যাব থেকে)"
    override val themeEditInTabBtn = "পরিবর্তন"
    override val onboardingWelcomeSetup = "Welcome Setup"
    override val onboardingTwoStepsBadge = "২টি ধাপ"
    override val onboardingStep1Title = "Step 1: All Files Access (অটো-সেভ)"
    override val onboardingRequiredBadge = "প্রয়োজনীয়"
    override val onboardingGrantedBadge = "অনুমতি আছে"
    override val onboardingStep1Desc = "অ্যাপ নিজেই পারমিশন নিচ্ছে যাতে Phone Manager থেকে Open With করা যেকোনো ফাইল এডিট করলে সরাসরি মূল লোকেশনেই অটো-সেভ হয়। Phone Manager-এর পারমিশন লাগবে না।"
    override val onboardingStep2Title = "Step 2: Sync Folder নির্বাচন"
    override val onboardingTwoWaySyncBadge = "Two-Way Sync"
    override val onboardingStep2Desc = "যে ফোল্ডারটি অ্যাপের File Manager ও Phone Manager-এর সাথে রিয়েল-টাইম সিঙ্ক থাকবে তা বেছে নিন।"
    override val onboardingSyncRootLabel = "Sync Root"
    override val onboardingSyncRootEmpty = "কোনো Sync Folder এখনো নির্বাচন করা হয়নি"
    override val onboardingFallbackTitle = "Fallback: Limited Mode"
    override val onboardingIfDeniedBadge = "না দিলে"
    override val onboardingFallbackDesc = "পারমিশন না দিলে শুধু Sync Folder-এ অটো-সেভ হবে; বাইরের ফাইলে Save As / Choose Location দেখাবে।"
    override val onboardingContinueBtn = "সেটআপ সম্পন্ন করুন"
    override val onboardingSkipLimitedBtn = "Limited Mode-এ চালিয়ে যান"
    override val filterAll = "All"
    override val filterSynced = "Synced"
    override val filterExternal = "External"
    override val badgeSynced = "Synced"
    override val badgeExternal = "External"
    override val badgeVector = "Vector"
    override val badgeAutoSaved = "Auto-Saved"
    override val recentLast20Title = "সাম্প্রতিক ফাইল (সর্বশেষ ২০)"
    override val missingFileTag = "ফাইল পাওয়া যায়নি"
    override val locateFileBtn = "Locate File"
    override val smartRelinkTitle = "Smart Re-Link"
    override val smartRelinkDesc = "\"Locate File\" চাপলে নতুন লোকেশন দেখিয়ে দিলে পুরোনো ফেভারিট ও রিসেন্ট হিস্ট্রি অক্ষত থাকে।"
    override val relinkSuccessMsg = "ফাইল সফলভাবে রি-লিংক হয়েছে (ইতিহাস অক্ষত)"
    override val relinkFailedMsg = "নির্বাচিত ফাইলটি রি-লিংক করা যায়নি"
    override val fileInfoMenu = "File Info"
    override val fileInfoTypeLabel = "Type"
    override val fileInfoSizePagesLabel = "Size / Pages"
    override val fileInfoLastEditedLabel = "Last Edited"
    override val fileInfoSyncEngineLabel = "Sync Engine"
    override val fileInfoVirtualSourceNote = "ভার্চুয়াল/ক্লাউড সোর্স হলে দেখাবে: \"Unknown (Opened from Downloads)\""
    override val fileInfoOpenLocation = "Open Location"
    override val fileInfoCopyPath = "Copy Path"
    override val fileInfoPathCopied = "ফাইলের পথ ক্লিপবোর্ডে কপি হয়েছে"
    override val fileInfoLocationUnavailable = "ভার্চুয়াল উৎসের ফোল্ডার সরাসরি খোলা যায় না"
    override val alwaysReplaceOriginalLabel = "সবসময় Original রিপ্লেস (Open With)"
    override val alwaysReplaceOriginalDesc = "ডায়ালগ ছাড়াই মূল লোকেশনে অটো-সেভ"
    override val autoSavedIncrementalStatus = "ইনক্রিমেন্টাল অটো-সেভড"
    override val exportFlattenedPdf = "Export Flattened PDF"
    override val unsavedTabPrompt = "এই ট্যাবে অসংরক্ষিত পরিবর্তন রয়েছে।"
    override val closeTabLabel = "ট্যাব বন্ধ করুন"
    override val formatSaveTitle = "Format-Aware সেভ অপশন"
    override val formatSaveSubtitle = "মূল ফাইলটি অক্ষত রেখে PDF সংস্করণ হিসেবে সেভ করুন।"
    override val savePdfSameFolder = "একই ফোল্ডারে .pdf হিসেবে সেভ"
    override val saveToSyncFolder = "Sync Folder-এ সেভ করুন"
    override val chooseLocation = "নতুন লোকেশন বাছুন"
    override val conflictDetectedTitle = "ফাইল কনফ্লিক্ট শনাক্ত হয়েছে"
    override val conflictDetectedMessage = "ফাইলটি খোলা অবস্থায় বাইরে থেকে ডিস্কে পরিবর্তিত হয়েছে। আপনি কী করতে চান?"
    override val conflictOverwrite = "Overwrite করুন"
    override val conflictReloadDisk = "ডিস্ক থেকে Reload করুন"
    override val limitedModeCloudNotice = "Limited Mode: ক্লাউড/পারমিশন সীমাবদ্ধতার কারণে সরাসরি মূল ফাইলে লেখা যাচ্ছে না — Save as Copy বা Choose Location ব্যবহার করুন।"
    override val directAutoSaveBadge = "Direct Save"
    override val destinationMapperTitle = "ফাইল গন্তব্য ম্যাপার"
    override val destinationMapperSubtitle = "প্রতিটি ফাইলের জন্য কোথায় সেভ বা সিঙ্ক হবে নির্ধারণ করুন:"
    override val bulkAllOriginal = "সবগুলো Original-এ"
    override val bulkAllOneFolder = "সবগুলো এক ফোল্ডারে"
    override val bulkCustomize = "বেছে ভাগ করুন"
    override val destOriginalLocation = "Original লোকেশন"
    override val destSyncSubfolder = "Sync Subfolder"
    override val destSameFolderPdf = "একই ফোল্ডার (.pdf)"
    override val plusFabSyncRuleHint = "Sync Folder-এর ভেতর নতুন ফাইল/ফোল্ডার তৈরি হবে"
    override val trashOriginalPathLabel = "মূল অবস্থান"
    override val trashExpiresInDays = "দিন বাকি"
    override val phoneManagerTrashTitle = "Phone Manager Recycle Bin সতর্কতা"
    override val phoneManagerTrashBody = "Phone Manager থেকে সরাসরি কোনো ফাইল ডিলিট করলে তা ডিভাইসের নিজস্ব Trash-এ যায়; অ্যাপ ভেতর থেকে ডিলিট করা ফাইল নিরাপদ .AppTrash/<id>/ ফোল্ডারে থাকে।"
    override val insufficientSpaceTrash = "ডিলিট/রিস্টোর করার জন্য পর্যাপ্ত ফ্রি স্টোরেজ নেই"
    override val trashFreeSpaceOk = "ফ্রি স্পেস যাচাই সম্পন্ন"
    override val lockTypeSimple = "Simple Lock"
    override val lockTypeSimpleDesc = "দ্রুত পিন/বায়োমেট্রিক লক স্ক্রিন (ফাইল প্লেইনটেক্সটে থাকে)"
    override val lockTypeSecure = "Secure Lock (AES-256-GCM)"
    override val lockTypeSecureDesc = "র‍্যান্ডম .enc নামে রিয়েল স্ট্রিমিং এনক্রিপশন + Recovery Key"
    override val aes256Badge = "AES-256"
    override val recoveryKeyTitle = "Recovery Key সংরক্ষণ করুন"
    override val recoveryKeySubtitle = "পিন ভুলে গেলে ফোল্ডারের এনক্রিপ্টেড ফাইল ডিক্রিপ্ট করার একমাত্র উপায় এই কী-টি। নিরাপদ জায়গায় লিখে রাখুন।"
    override val recoveryKeyConfirmSaved = "আমি এটি সংরক্ষণ করেছি"
    override val unlockWithRecoveryKey = "Recovery Key দিয়ে আনলক"
    override val enterRecoveryKeyLabel = "Recovery Key লিখুন (RK-...)"
    override val invalidRecoveryKey = "সঠিক Recovery Key নয়"
    override val biometricUnlockLabel = "বায়োমেট্রিক দিয়ে আনলক"
    override val secureLockTimeoutLabel = "Secure Lock অটো-লক সময়"
    override val timeoutImmediate = "তাৎক্ষণিক"
    override val timeout30s = "৩০ সেকেন্ড"
    override val timeout1m = "১ মিনিট"
    override val timeout5m = "৫ মিনিট"
    override val incrementalAutoSaveTitle = "ইনক্রিমেন্টাল PDF অটো-সেভ (৩ সেকেন্ড)"
    override val incrementalAutoSaveSubtitle = "বড় PDF পুরো রি-রাইট না করে ৩ সেকেন্ড পরপর শুধু নতুন পরিবর্তন শেষে যোগ করে"
    override val topTabsModeLabel = "উপরের ডকুমেন্ট ট্যাব বার"
    override val topTabsAutoHide = "টেনে নামালে খুলবে"
    override val topTabsAlwaysOn = "সবসময় দেখাবে"
    override val topTabsAlwaysOff = "বন্ধ থাকবে"
    override val exitReadingModeLabel = "রিডিং মোড বন্ধ করুন"
    override val readingModeHint = "জুম, স্ক্রল এবং পেজ উল্টাতে ট্যাপ বা সোয়াইপ করুন"
    override val themeBarMainLabel = "মূল নিচের টুলবার (সিরিয়াল অনুযায়ী)"
    override val themeBarLeftLabel = "বাম ছোট টুলবার"
    override val themeBarRightLabel = "ডান ছোট টুলবার"
    override val themeBarSubHlLabel = "হাইলাইটার সাব-টুল (৭টি)"
    override val themeBarSubInsertLabel = "ইনসার্ট (+) সাব-টুল (৭টি)"
    override val syncScrollLabel = "সিঙ্ক স্ক্রল"
    override val sendToOtherPane = "অন্য প্যানে পাঠান"
    override val speakerNotesLabel = "স্পিকার নোটস"
    override val speakerNotesHint = "প্রেজেন্টারের গোপন নোট লিখুন (শুধু আপনার স্ক্রিনের জন্য)..."
    override val blackScreenLabel = "ব্ল্যাক স্ক্রিন"
    override val whiteScreenLabel = "হোয়াইট স্ক্রিন"
    override val tapAnywhereToResume = "স্লাইডে ফিরে যেতে ট্যাপ করুন"
    override val stickyNotesOnPageLabel = "এই পেজের স্টিকি নোট"
    override val pdfFormFillLabel = "PDF ফর্ম পূরণ"
    override val inlineFormTapHint = "সরাসরি পেজের ফর্ম বক্সে ট্যাপ করে পূরণ করুন"
    override val flashcardsReviewTitle = "SM-2 ফ্ল্যাশকার্ড রিভিউ"
    override val dueCardsCount: (Int) -> String = { n -> "${toBanglaDigits(n)}টি কার্ড রিভিউ বাকি" }
    override val sm2Again = "আবার"
    override val sm2Hard = "কঠিন"
    override val sm2Good = "ভালো"
    override val sm2Easy = "সহজ"
    override val createFlashcardLabel = "নতুন কার্ড"
    override val exportMarkdownLabel = "Markdown (.md)"
    override val exportStudySheetPdfLabel = "স্টাডি শীট PDF"
    override val audioSyncWritingLabel = "অডিও-সিঙ্কড লেখা চালু"
    override val writeWhileRecordingLabel = "পেজে লিখতে থাকুন"
    override val tapInkToSeekHint = "সিঙ্ক করা লেখায় ট্যাপ করলে অডিও সেই সময় থেকে বাজবে"
    override val overlayCaptureToSlate = "SLATE-এ ক্যাপচার"
    override val overlayCaptureSavedMsg = "স্ক্রিন ও লেখা PDF হিসেবে SLATE-এ সেভ হয়েছে"
    override val overlayEdgePeekTapHint = "ওভারলে খুলতে ট্যাপ করুন"
    override val overlayServiceActiveTitle = "SLATE স্ক্রিন ওভারলে চালু আছে"
    override val overlayServiceActiveSubtitle = "এডিটরে ফিরে যেতে ট্যাপ করুন বা ওভারলে বন্ধ করুন"
    override val overlayStopAction = "বন্ধ করুন"
    override val overlayOpenInSlate = "SLATE-এ খুলুন"
    override val recentGroupToday = "আজ"
    override val recentGroupThisWeek = "এই সপ্তাহ"
    override val recentGroupEarlier = "আগে"
    override val dropOnFolderHint = "ফোল্ডারে ছেড়ে দিন"
    override val filterDateAll = "সব সময়"
    override val filterDateToday = "আজ"
    override val filterDateWeek = "এই সপ্তাহ"
    override val filterDateMonth = "এই মাস"
    override val filterTypeAll = "সব ফরম্যাট"
    override val filterTypePdf = "PDF"
    override val filterTypeAnnotated = "অ্যানোটেটেড"
    override val filterTypeOcr = "টেক্সট/OCR"
    override val previewFolderContents = "ভেতরের ফাইল দেখুন"
    override val restoreWholeFolder = "পুরো ফোল্ডার রিস্টোর"
    override val restoreSingleItem = "রিস্টোর"
    override val folderEmptyInside = "এই ফোল্ডারে কোনো ফাইল ছিল না"
    override val globalSearchTitle = "গ্লোবাল সার্চ"
    override val noSearchResults = "কোনো মিল পাওয়া যায়নি"
    override val driveTwoWaySyncBtn = "দুই-মুখী সিঙ্ক (Drive)"
    override val driveBrowseFilesBtn = "Drive ফাইল দেখুন / রিস্টোর"
    override val driveRemoteFilesTitle = "Google Drive ব্যাকআপ ফাইলসমূহ"
    override val driveRestoreFileBtn = "ইম্পোর্ট"
    override val driveNoFilesFound = "Google Drive-এ এখনো কোনো SLATE PDF পাওয়া যায়নি"
    override val driveSyncingLabel = "Google Drive সিঙ্ক হচ্ছে..."
    override val incrementalBackupBtn = "ইনক্রিমেন্টাল ব্যাকআপ"
    override val fullBackupBtn = "ফুল ZIP ব্যাকআপ"
    override val backupProgressTitle = "ব্যাকআপ তৈরি হচ্ছে"
    override val restoreProgressTitle = "ব্যাকআপ রিস্টোর হচ্ছে"
}

object EnglishStrings : AppStrings {
    override val appName = "SLATE"
    override val tagline = "WRITE EVERYTHING • Offline Bangla + English Studio"
    override val navHome = "Home"
    override val navRecent = "Recent"
    override val navFavorites = "Favorites"
    override val navSettings = "Settings"
    override val homeTitle = "Files"
    override val searchPlaceholder = "Search files, PDF text, tags, notes..."
    override val smartFolders = "Smart Folders"
    override val smartThisWeek = "Opened This Week"
    override val smartFavorites = "Favorites"
    override val smartLargeFiles = "Large Files"
    override val smartByTag = "By Tag"
    override val recycleBin = "Recycle Bin"
    override val folders = "Folders"
    override val files = "PDF Documents"
    override val emptyFolderTitle = "Nothing here yet"
    override val emptyFolderHint = "Tap Open or + to create a notebook, scan, or open a PDF, Image, Word, or PPT file from storage"
    override val newFolder = "New Folder"
    override val importPdf = "Open File (PDF / Image / Word / PPT)"
    override val newBlankPdf = "New Blank PDF / Notebook"
    override val pdfFromImages = "PDF from Images"
    override val scanDocument = "Scan Document to PDF"
    override val sortName = "Name"
    override val sortDate = "Date"
    override val sortSize = "Size"
    override val ascending = "Ascending"
    override val descending = "Descending"
    override val gridView = "Grid View"
    override val listView = "List View"
    override val selectedCount: (Int) -> String = { count -> "$count selected" }
    override val pagesCount: (Int) -> String = { count -> "$count pages" }
    override val rename = "Rename"
    override val move = "Move"
    override val copy = "Copy"
    override val delete = "Delete"
    override val duplicate = "Duplicate"
    override val favorite = "Add to Favorites"
    override val unfavorite = "Remove Favorite"
    override val share = "Share"
    override val mergePdfs = "Merge PDFs"
    override val splitPdf = "Split PDF"
    override val compressPdf = "Compress"
    override val protectPdf = "Password Protect"
    override val unlockPdf = "Unlock PDF"
    override val exportImages = "Export Images (PNG/JPG)"
    override val printPdf = "Print"
    override val versionHistory = "Version History"
    override val pinFolder = "Pin to Top"
    override val unpinFolder = "Unpin"
    override val lockFolder = "Lock Folder"
    override val unlockFolder = "Unlock Folder"
    override val changeColor = "Change Color"
    override val tagsAndNotes = "Tags & Notes"
    override val setReminder = "Set Reminder"
    override val duplicateCheck = "Duplicate Check"
    override val restore = "Restore"
    override val deleteForever = "Delete Permanently"
    override val emptyRecycleBin = "Empty Bin"
    override val cancel = "Cancel"
    override val confirm = "Confirm"
    override val save = "Save"
    override val create = "Create"
    override val close = "Close"
    override val undo = "Undo"
    override val redo = "Redo"
    override val ok = "OK"
    override val saveSuccessInternal = "Saved in app folder"
    override val savedToOriginalFile = "Saved to original location"
    override val saveFailedPrefix = "Save failed: "
    override val saveAsCopy = "Save as copy"
    override val openButtonLabel = "Open"
    override val requestWritePermissionMsg = "Write access unavailable. Grant access below or use \"Save as copy\"."
    override val openWithReadOnlyUseOpenMsg = "External URI is read-only. Use \"Save as copy\" or reopen inside SLATE."
    override val chooseFileForWrite = "Grant Write Access"
    override val saveAsFallbackMsg = "Save as copy"
    override val readOnlyMode = "Read-Only Lock"
    override val nightMode = "Night Mode"
    override val presentationMode = "Presentation Mode"
    override val splitScreenMode = "Split Screen"
    override val addPdfMerge = "Add / Merge PDF"
    override val goToPage = "Go to Page"
    override val bookmarksAndToc = "Bookmarks & TOC"
    override val searchInPdf = "Search in PDF"
    override val studySummary = "Study Summary"
    override val flashcards = "Flashcards"
    override val aiAssistant = "AI Assistant"
    override val ocrPage = "OCR Text Recognition"
    override val audioNotes = "Audio Notes"
    override val voiceTyping = "Bangla Voice Typing"
    override val zoomToWrite = "Zoom to Write"
    override val quickPenBar = "Quick Pen Bar"
    override val ruler = "Ruler"
    override val protractor = "Protractor"
    override val gridSnap = "Grid & Snap"
    override val shapeRecognition = "Auto Shape Recognition"
    override val palmRejection = "Palm Rejection"
    override val stylusOnly = "Stylus-Only Mode"
    override val pageProperties = "Page Properties"
    override val clearPage = "Clear Current Page"
    override val clearDocument = "Clear All Annotations"
    override val exportNotesOnly = "Export With/Without Annotations"
    override val crashRecoveryTitle = "Unsaved Work Found"
    override val crashRecoveryMessage = "Unsaved annotations were recovered from your last session. Would you like to restore them?"
    override val recoverDraft = "Recover"
    override val discardDraft = "Discard"
    override val thumbnailSidebar = "Thumbnail Sidebar"
    override val addPageBefore = "Add Blank Page Before"
    override val addPageAfter = "Add Blank Page After"
    override val addPageEnd = "Add Blank Page at End"
    override val importPdfHere = "Insert PDF Here"
    override val duplicatePage = "Duplicate Page"
    override val rotate90 = "Rotate 90°"
    override val rotate180 = "Rotate 180°"
    override val rotate270 = "Rotate 270°"
    override val exportPage = "Export Page"
    override val addBookmark = "Add Bookmark"
    override val copyPage = "Copy Page"
    override val cutPage = "Cut Page"
    override val pastePage = "Paste Page"
    override val deletePagesConfirm: (Int) -> String = { count -> "Delete $count page(s)? You can undo right after." }
    override val cannotDeleteLastPage = "Cannot delete the last remaining page (a PDF cannot be empty)."
    override val selectAll = "Select All"
    override val deselectAll = "Deselect All"
    override val invertSelection = "Invert Selection"
    override val rangeSelect = "Range Select"
    override val extractPdf = "Extract New PDF"
    override val sendToFile = "Send to File"
    override val aiConsentTitle = "Offline Study Assistant Privacy"
    override val aiConsentDesc = "Processed 100% offline on your device."
    override val aiAllowAndSend = "Enable Tools"
    override val aiSummarize = "Summarize"
    override val aiTranslateBnEn = "Translate BN ↔ EN"
    override val aiExplainSimple = "Explain Simply"
    override val aiGenerateMcq = "Generate MCQs"
    override val aiOfflineNotice = "Offline study tools are ready to use on your device."
    override val settingsTitle = "Settings"
    override val themeSection = "Appearance & Language"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val themeSystem = "System"
    override val highContrast = "High-Contrast Theme"
    override val languageLabel = "App Language"
    override val editorDefaults = "Editor & Save Behavior"
    override val saveModeLabel = "Annotation Save Mode"
    override val saveModeEditable = "Editable (Standard PDF Objects)"
    override val saveModeFlatten = "Flatten (Burned into Pages)"
    override val autoSaveLabel = "Auto-Save"
    override val keepBackupOnReplace = "Backup original before replacing"
    override val stylusSection = "Stylus & Handwriting"
    override val handwritingSmoothing = "Handwriting Smoothing"
    override val scribbleToErase = "Scribble to Erase"
    override val oneHandedAndAccess = "One-Handed & Accessibility"
    override val oneHandedMode = "One-Handed Mode (Bottom Bar)"
    override val leftHandedMode = "Left-Handed Layout"
    override val largeButtonsMode = "Large Buttons Mode"
    override val storageAndBackup = "Storage, Cache & Backup"
    override val clearCache = "Clear Render Cache"
    override val recycleRetention = "Recycle Bin Retention"
    override val backupZipExport = "Export Full ZIP Backup"
    override val restoreZipImport = "Restore from ZIP Backup"
    override val driveBackupSync = "Google Drive / Cloud Backup"
    override val appLockSection = "Security & App Lock"
    override val enableAppLock = "App Lock (PIN / Biometric)"
    override val blockScreenshots = "Block Screenshots & Recents Preview"
    override val aboutSection = "About SLATE"
    override val recentFiles = "Recent Files (Last 20)"
    override val studyProgress = "Reading Progress & Weekly Report"
    override val pomodoroTimer = "Pomodoro Study Timer"
    override val startTimer = "Start"
    override val pauseTimer = "Pause"
    override val resetTimer = "Reset"
    override val knowIt = "Know"
    override val dontKnow = "Review"
    override val flipCard = "Flip Card"
    override val lockPromptTitle = "SLATE is Locked"
    override val enterPin = "Enter PIN"
    override val unlockWithBiometric = "Unlock with Biometric"
    override val wrongPin = "Incorrect PIN, try again"
    override val moreOptions = "More Options"
    override val toolsLabel = "Tools"
    override val pagesLabel = "Pages"
    override val missingSourceFile = "Source missing"
    override val allFilesPermissionTitle = "Cannot Overwrite Original File"
    override val allFilesPermissionMsg = "Write permission to the original file is unavailable. Use \"Save as copy\" to save your annotations."
    override val grantPermission = "Save as copy"
    override val saveCopyAutomatically = "Cancel"
    override val savedAutoFallback = "Saved as copy"
    override val newWhiteboard = "New Whiteboard (MozaBook 16:9)"
    override val backgroundPanelTitle = "Background"
    override val treasureBoxTitle = "Treasure box"
    override val myComputerTitle = "My computer"
    override val webSplitMode = "Web Browser Split"
    override val whiteboardMode = "Whiteboard Mode"
    override val desktopOverlayMode = "Desktop Overlay (Draw over apps)"
    override val colorBoardTitle = "Color board"
    override val hardTippedPen = "Hard-tipped pen"
    override val exportWordDocx = "Word (.docx)"
    override val exportPptxSlides = "PowerPoint (.pptx)"
    override val unsavedExitTitle = "Unsaved Changes"
    override val unsavedExitMessage = "Current file has unsaved changes. Save before closing?"
    override val importingFileWait = "Importing file..."
    override val captureToBoard = "Capture to Board"
    override val readAloudTts = "Read Aloud (TTS)"
    override val saveStatusSaved = "Saved"
    override val saveStatusSaving = "Saving..."
    override val saveStatusUnsaved = "Unsaved changes"
    override val saveStatusFailed = "Save failed"
    override val openWithReadOnlySaveAsNotice = "Cannot overwrite this external URI. Open via the in-app Open button, or use Save as copy."
    override val pptxJpgImageSlideNote = "In PPTX & JPG export, each page is rendered as an image (one page image per slide)."
    override val crashRecoveryPromptShort = "Recover unsaved work?"
    override val sendToDevice = "Share to Device (.slate)"
    override val largeFileCloudLimitMsg = "Share the .slate file directly to another device with SLATE."
    override val incomingTransferTitle = "SLATE Notebook (.slate)"
    override val incomingTransferPrompt: (String, String) -> String = { name, mb -> "File: $name ($mb MB)" }
    override val downloadAndSave = "Import & Save"
    override val workspaceFolderTitle = "Workspace Folder Sync"
    override val workspaceFolderPromptDesc = "Pick a folder on phone storage. PDFs inside stay synced with SLATE automatically."
    override val chooseWorkspaceFolder = "Choose Workspace Folder"
    override val syncWorkspaceNow = "Scan Folder Now"
    override val syncWorkspaceBtn = "Sync Workspace"
    override val openWithBadge = "Open With"
    override val deviceConnectionTitle = "Device Sharing (.slate)"
    override val deviceConnectionDesc = "Uses the proprietary .slate container so editable annotations & notes open in SLATE on another device."
    override val googleDriveBackupTitle = "Google Drive Backup (Optional)"
    override val googleDriveBackupDesc = "Back up PDFs to your personal Google Drive. Recommended for larger files."
    override val sparkQuotaLabel = "Local Storage"
    override val transferTtlNote = "Shared .slate files open exclusively in SLATE with full editable annotations."
    override val grantWriteAccessFile = "Grant Write Access to Original File"
    override val grantFolderAccess = "Link Parent Folder"
    override val fullscreenModeLabel = "Fullscreen Mode"
    override val fillOpacityLabel = "Fill Opacity"
    override val borderWidthLabel = "Border Width"
    override val textHighlightLabel = "Text Highlight"
    override val boxBackgroundLabel = "Box Background"
    override val boxBorderLabel = "Box Border"
    override val centerPointLabel = "Center Point"
    override val incircleLabel = "Incircle"
    override val circumcircleLabel = "Circumcircle"
    override val cropImageLabel = "Crop Image"
    override val applyCropLabel = "Apply Crop"
    override val websiteUrlLabel = "Website URL"
    override val pointOnlyLabel = "Laser Trail"
    override val fadeDurationLabel = "Fade Time"
    override val eraserFilterPen = "Pen"
    override val eraserFilterHighlighter = "Highlighter"
    override val eraserFilterShape = "Shape"
    override val eraserFilterText = "Text"
    override val laserPointerLabel = "Laser Pointer"
    override val pageLayoutTitle = "Page Layout"
    override val pageColorLabel = "Page Color"
    override val pageSizeLabel = "Page Size"
    override val pageOrientationLabel = "Orientation"
    override val pageTemplateLabel = "Page Template"
    override val importLabel = "Import"
    override val displayOverlayMode = "Display Overlay"
    override val modeLabel = "Mode"
    override val applyToNewPagesNote = "Applies only to newly added pages in this PDF; existing pages stay unchanged."
    override val bringForward = "Bring Forward"
    override val sendBackward = "Send Backward"
    override val flipHorizontal = "Flip Horizontal"
    override val flipVertical = "Flip Vertical"
    override val eraserFilterImage = "Images"
    override val eraserFilterSticker = "Stickers"
    override val eraserFilterStickyNote = "Sticky Notes"
    override val eraserFilterLink = "Links"
    override val eraserFilterStamp = "Stamps"
    override val eraserFilterSignature = "Signatures"
    override val coverPhotoLabel = "Cover Photo"
    override val yesLabel = "Yes"
    override val noLabel = "No"
    override val geometryHelperStyleLabel = "Helper Line Style"
    override val doneLabel = "Done"
    override val overallOpacityLabel = "Opacity"
    override val searchMatchCounter: (Int, Int) -> String = { cur, total -> "$cur of $total" }
    override val exportLabel = "Export"
    override val fitPageToScreen = "Fit Page to Screen"
    override val voiceNoteLabel = "Voice Note"
    override val stopwatchLabel = "Stopwatch"
    override val timerLabel = "Timer"
    override val blinkLabel = "Blink"
    override val allFilesAccessTitle = "All Files Access (Direct Overwrite)"
    override val allFilesAccessDesc = "Allow overwriting PDFs opened via 'Open with' directly in their original folder without extra prompts."
    override val grantAllFilesAccess = "Grant Access"
    override val allFilesAccessGranted = "All Files Access Active"
    override val renameFileLabel = "Rename"
    override val withNotesLabel = "With Notes"
    override val originalOnlyLabel = "Original Only"
    override val editingToggleLabel = "Editing"
    override val speedLabel = "Speed"
    override val recordVoiceHint = "Tap mic to record a voice note"
    override val recordingInProgress = "Recording..."
    override val reRecordLabel = "Re-record"
    override val folderIconColorLabel = "Icon Color"
    override val classRecordingLabel = "Recording"
    override val classRecordingSetupTitle = "Class & Canvas Recording"
    override val aspectRatioLabel = "Video Aspect Ratio"
    override val recordNoiseCancelledAudioLabel = "Record Noise-Cancelled Audio"
    override val startRecordingLabel = "Start Recording"
    override val savingProgressTitle = "Saving Document"
    override val recTabVideoLabel = "Video"
    override val recTabCameraSyncLabel = "Cam & Sync"
    override val recTabExtrasLabel = "Extras"
    override val recFpsQualityLabel = "Frame Rate & Quality"
    override val recFollowZoomLabel = "Follow Viewport Zoom (Pan & Zoom in video)"
    override val recCountdownLabel = "3-2-1 Pre-Roll Countdown"
    override val recLaserSpotlightLabel = "Capture Laser Pointer & Spotlight"
    override val recFacecamSourceLabel = "Facecam / External Camera (PiP)"
    override val recAudioSourceLabel = "Audio / Mic Source"
    override val recWatermarkLabel = "Corner Watermark (Name / Channel)"
    override val recIntroCardLabel = "2s Intro Title Card"
    override val recAutoChaptersLabel = "Auto Page Chapters & Captions (.txt/.srt)"
    override val recSyncOffsetLabel = "0ms Sync Calibration (Pen-to-AV Offset)"
    override val recSenderModeBtn = "Use Device as Webcam & Mic"
    override val recMyRecordingsBtn = "My Recordings"
    override val recAddChapterLabel = "Chapter"
    override val recMuteMicLabel = "Mute"
    override val recUnmuteMicLabel = "Unmute"
    override val waveHeightLabel = "Wave Height"
    override val customSizeLabel = "Custom Size"
    override val openPowerPointWord = "Open PowerPoint / Word (.pptx, .ppt, .docx, .doc)"
    override val designThemeLabel = "App Theme Studio (8 Themes)"
    override val designThemeDesc = "Infuses aura, frosted glass, borders, and dual-accent harmony across the entire app in both Light & Dark mode"
    override val themeCatAll = "All (8)"
    override val themeCatCyber = "Cyber"
    override val themeCatAurora = "Aurora"
    override val themeCatNebula = "Nebula"
    override val themeCatSolar = "Solar"
    override val activeThemeBadge = "ACTIVE"
    override val voiceListeningContinuous = "Listening continuously..."
    override val voicePausedLabel = "Voice dictation paused"
    override val voicePauseBtn = "Pause"
    override val voiceResumeBtn = "Resume"
    override val voiceStopBtn = "Done"
    override val themeStoreTitle = "SLATE Theme Store"
    override val themeStoreOpenBtn = "Open Store"
    override val themeTabThemes = "Themes"
    override val themeTabAnimations = "Animations"
    override val themeTabIcons = "Icons"
    override val themeTabButtons = "Buttons"
    override val themeTabLookFonts = "Look & Fonts"
    override val themeTabStudio = "Studio"
    override val themePreviewContextApp = "App + Toolbars"
    override val themePreviewContextToolbars = "3 Editor Bars"
    override val themePreviewContextButtons = "All Buttons"
    override val themeAnimStaticTitle = "Static & Calm Ambient (5)"
    override val themeAnimStaticDesc = "Zero-distraction subtle gradients and study paper textures"
    override val themeAnimDynamicTitle = "Dynamic Flowing Animations (5)"
    override val themeAnimDynamicDesc = "Soft atmospheric motion tuned for both Light & Dark modes"
    override val themeButtonShapeTitle = "Button Shape Geometry (6)"
    override val themeSlidersTitle = "Live Geometry, Border & Glass Sliders"
    override val themeSliderBtnRadius = "Button Radius"
    override val themeSliderGlassBlur = "Glass Blur Radius"
    override val themeSerialToolsHint = "Ordered left-to-right matching the live SLATE editor toolbars"
    override val themeSearchPlaceholder = "Search themes (Sage, Coral, Teal, Sky...)"
    override val themeCatMinimal = "One UI & Minimal"
    override val themeCatAmoled = "AMOLED"
    override val themeCatPaper = "Paper Study"
    override val themeCatMyStudio: (Int) -> String = { n -> "My Studio ($n)" }
    override val themeNoMatch = "No themes matched"
    override val themeCreateInStudio = "Create Custom Theme in Studio"
    override val themeApplyFullPack = "Apply Full Pack"
    override val themeReapplyFullPack = "Re-Apply Full Pack"
    override val themeColorsOnly = "Colors Only"
    override val themeActivePack = "ACTIVE PACK"
    override val themeModeAuto = "Auto"
    override val themeMaterialYouTitle = "Material You Wallpaper Colors"
    override val themeMaterialYouDesc = "Auto-sync palette with Android system wallpaper"
    override val themeMaterialYouActiveNote = "Material You is active and tinting theme colors. Applying a pack will switch it off."
    override val themeHighContrastWarning = "High Contrast mode is enabled — it overrides theme colors, surfaces, patterns, and wallpapers."
    override val themeHighContrastTurnOff = "Turn Off"
    override val themeUiIconPacksTitle = "1. App UI Icon Packs"
    override val themeUiIconPacksDesc = "Changes navigation bar, folder, settings, and editor button icon styles everywhere."
    override val themeToolIconsTitle = "2. PDF Editor Canvas Tool Icons"
    override val themeToolIconsDesc = "Customizes Pens, Highlighter, Eraser, Shapes, and Text tools on the floating dock."
    override val themeLauncherIconTitle = "3. Home Screen App Icon"
    override val themeLauncherIconDesc = "Switch the SLATE launcher icon on your Android home screen (Samsung / Pixel / OneUI style)."
    override val themeUiFontTitle = "UI Font Family (Bangla & English)"
    override val themeSurfaceSectionTitle = "Surface Finish, Glass & Corners"
    override val themeGlassOpacityLabel = "Card Transparency / Glass"
    override val themeCornerScaleLabel = "Corner Roundness Scale"
    override val themeWallpaperSectionTitle = "Wallpaper & Background Pattern"
    override val themePickWallpaper = "Pick Gallery Wallpaper"
    override val themeChangeWallpaper = "Change Wallpaper"
    override val themeRemoveWallpaper = "Remove"
    override val themeWallpaperDimLabel = "Wallpaper Dimming Overlay"
    override val themeDockAudioTitle = "Toolbar Dock & Tactile Audio"
    override val themeSoundProfileLabel = "Tap Sound & Haptic Profile"
    override val themeTestTap = "Test Tap"
    override val themeStudioTitle = "Custom Theme Studio"
    override val themeStudioEditTitle = "Edit Custom Theme"
    override val themeStudioImportBtn = "Import"
    override val themeStudioNameLabel = "Theme Name"
    override val themeStudioBadgeLabel = "Tagline / Badge"
    override val themeStudioPaletteLabel = "Color Palette"
    override val themeStudioLinearBg = "Linear Gradient Canvas"
    override val themeStudioCardRadius = "Card Corner Radius"
    override val themeStudioDockRadius = "Dock Corner Radius"
    override val themeStudioLivePreview = "Live Preview"
    override val themeStudioBundledStyles = "Bundled Pack Styles"
    override val themeStudioSaveApply = "Save & Apply"
    override val themeStudioUpdateApply = "Update & Apply"
    override val themeStudioExport = "Export"
    override val themeStudioCancelEdit = "Cancel Editing"
    override val themeStudioSavedPacks: (Int, Int) -> String = { cur, max -> "Saved Custom Packs ($cur/$max)" }
    override val themeStudioLimitWarning = "Max 32 custom packs supported — saving a new one removes the oldest pack."
    override val themeStudioApplyBtn = "Apply"
    override val themeResetTitle = "Reset Theme Store?"
    override val themeResetMsg = "Restore default theme colors, icon pack, tool icons, font, surface, wallpaper, and launcher icon?"
    override val themeResetConfirm = "Reset All"
    override val themePackAppliedMsg = "Applied full theme pack"
    override val themePaletteAppliedMsg = "Applied theme colors"
    override val themeCustomSavedMsg: (String) -> String = { name -> "Saved custom theme \"$name\"" }
    override val themeCustomDeletedMsg = "Deleted custom theme"
    override val themeResetDoneMsg = "Reset theme & icons to default"
    override val themeWallpaperAppliedMsg = "Custom theme wallpaper applied"
    override val themeWallpaperFailedMsg = "Failed to load selected image"
    override val themeWallpaperRemovedMsg = "Wallpaper removed"
    override val themeExportedMsg: (String) -> String = { name -> "Theme exported ($name)" }
    override val themeExportFailedMsg = "Theme export failed"
    override val themeImportedMsg: (String) -> String = { name -> "Imported & applied \"$name\"" }
    override val themeImportInvalidMsg = "Invalid theme file"
    override val themeLauncherChangedMsg: (String) -> String = { label -> "App icon changed to $label. Launcher updates in a moment." }
    override val themeLauncherFailedMsg = "Could not switch launcher icon on this device"
    override val themeIndividualIconsTitle = "Individual Icon Studio"
    override val themeIndividualIconsDesc = "Tap any icon to pick a distinct design tailored to its name and function"
    override val themeResetIconsBtn = "Reset Icons"
    override val themeIconsResetMsg = "Reset all custom icons to defaults"
    override val themeButtonStudioTitle = "Button Interior & Glass / Blur"
    override val themeButtonBlurLabel = "Glass Blur / Sheen Intensity"
    override val themeBorderStudioTitle = "Borders & Icon Frames"
    override val themeBorderThicknessLabel = "Border Thickness"
    override val themeIconFrameLabel = "Icon Badge Shape"
    override val themeFolderStyleTitle = "Folder Appearance"
    override val themeCanvasScaleTitle = "Editor Canvas & UI Scale"
    override val themeProCombosTitle = "One-Tap Pro Look Combos"
    override val themeProCombosDesc = "Apply curated palette, button glass, border, folder, font & toolbar presets together"
    override val themeApplyComboBtn = "Apply Look"
    override val themeComboAppliedMsg: (String) -> String = { name -> "Applied Pro Look \"$name\"" }
    override val themeEditorToolIconsTitle = "Editor Toolbar Icon Studio"
    override val themeEditorToolIconsDesc = "Pick function-matched icon styles for Pen, Highlighter, Eraser, Hand, Select, Laser, Text, Shapes & more"
    override val themeResetToolIconsBtn = "Reset Tools"
    override val themeToolIconsResetMsg = "Reset all editor toolbar icons to default"
    override val themeToolRingLabel = "Active Tool Selection Ring"
    override val themeCornerPresetsLabel = "Corner Presets"
    override val themeContrastOkLabel = "Contrast OK"
    override val themeContrastLowLabel = "Low Contrast"
    override val recCleanModeLabel = "Clean Record (Hide Toolbars)"
    override val recTeleprompterLabel = "Teleprompter / Lecture Notes"
    override val recTeleprompterHint = "Type lecture script or talking points (hidden from recorded MP4)..."
    override val recSnapshotLabel = "Snapshot"
    override val recSnapshotSavedMsg = "Saved annotated page snapshot to Pictures/SLATE"
    override val recCustomChapterTitle = "Add Chapter Bookmark"
    override val recCustomChapterHint = "e.g., Theorem 2 or Key Formula"
    override val recMicGainLabel = "Mic Gain"
    override val recMicCheckBtn = "Test Mic"
    override val recFramingPreviewTitle = "Framing & PiP Preview"
    override val recPipToggleLabel = "Toggle Facecam PiP"
    override val themePreviewTitle = "Live Preview"
    override val themePreviewFixed = "Fixed"
    override val themePreviewOff = "Off"
    override val themePreviewHomeLabel = "Home Page"
    override val themePreviewEditorLabel = "PDF Editor"
    override val themePreviewUndo = "Undo"
    override val themeExtractWallpaperColors = "1-Tap Extract Colors from Wallpaper"
    override val themeWallpaperColorsExtractedMsg = "Created & applied balanced Light & Dark theme from wallpaper"
    override val themeSyncHarmonyLabel = "Sync Light & Dark Harmony"
    override val themeSyncHarmonyDesc = "Keep Light & Dark surfaces, borders, and accents balanced when editing either mode"
    override val themeSelectionSubToolsLabel = "Selection Sub-Tools (Syncs to Editor Bar)"
    override val selectBoxLabel = "Box"
    override val selectLassoLabel = "Lasso"
    override val selectStrokeLabel = "Stroke"
    override val themeAllPenNibsLabel = "All Pen Nibs & Styles"
    override val themeHighlighterSubToolsLabel = "Highlighter Modes"
    override val themeEraserSubToolsLabel = "Eraser Modes"
    override val themeActiveStylesSummaryTitle = "Active Styles Summary (From Icons & Look Tabs)"
    override val themeEditInTabBtn = "Edit"
    override val onboardingWelcomeSetup = "Welcome Setup"
    override val onboardingTwoStepsBadge = "2 Steps"
    override val onboardingStep1Title = "Step 1: All Files Access (Auto-Save)"
    override val onboardingRequiredBadge = "Required"
    override val onboardingGrantedBadge = "Granted"
    override val onboardingStep1Desc = "The app requests direct permission so any file opened via Open With from Phone Manager auto-saves straight back to its original path without needing extra Phone Manager grants."
    override val onboardingStep2Title = "Step 2: Choose Sync Folder"
    override val onboardingTwoWaySyncBadge = "Two-Way Sync"
    override val onboardingStep2Desc = "Select the folder that stays in real-time two-way sync between the app's File Manager and your Phone Manager."
    override val onboardingSyncRootLabel = "Sync Root"
    override val onboardingSyncRootEmpty = "No Sync Folder selected yet"
    override val onboardingFallbackTitle = "Fallback: Limited Mode"
    override val onboardingIfDeniedBadge = "If Denied"
    override val onboardingFallbackDesc = "If denied, only the Sync Folder auto-saves; external files will prompt Save As / Choose Location."
    override val onboardingContinueBtn = "Continue"
    override val onboardingSkipLimitedBtn = "Continue in Limited Mode"
    override val filterAll = "All"
    override val filterSynced = "Synced"
    override val filterExternal = "External"
    override val badgeSynced = "Synced"
    override val badgeExternal = "External"
    override val badgeVector = "Vector"
    override val badgeAutoSaved = "Auto-Saved"
    override val recentLast20Title = "Recent Files (Last 20)"
    override val missingFileTag = "Missing File"
    override val locateFileBtn = "Locate File"
    override val smartRelinkTitle = "Smart Re-Link"
    override val smartRelinkDesc = "Tap \"Locate File\" to point to the moved or renamed file while keeping favorites, notes, and recent history intact."
    override val relinkSuccessMsg = "File re-linked successfully (history preserved)"
    override val relinkFailedMsg = "Could not re-link selected file"
    override val fileInfoMenu = "File Info"
    override val fileInfoTypeLabel = "Type"
    override val fileInfoSizePagesLabel = "Size / Pages"
    override val fileInfoLastEditedLabel = "Last Edited"
    override val fileInfoSyncEngineLabel = "Sync Engine"
    override val fileInfoVirtualSourceNote = "Virtual/cloud sources display: \"Unknown (Opened from Downloads)\""
    override val fileInfoOpenLocation = "Open Location"
    override val fileInfoCopyPath = "Copy Path"
    override val fileInfoPathCopied = "Path copied to clipboard"
    override val fileInfoLocationUnavailable = "Folder location is unavailable for virtual streams"
    override val alwaysReplaceOriginalLabel = "Always replace original on Open With"
    override val alwaysReplaceOriginalDesc = "Auto-save directly to original path without dialog"
    override val autoSavedIncrementalStatus = "Incremental Auto-Saved"
    override val exportFlattenedPdf = "Export Flattened PDF"
    override val unsavedTabPrompt = "This tab has unsaved changes."
    override val closeTabLabel = "Close Tab"
    override val formatSaveTitle = "Format-Aware Save Options"
    override val formatSaveSubtitle = "Keep the original source file untouched and save your edits as a PDF."
    override val savePdfSameFolder = "Save <Name>.pdf in same folder"
    override val saveToSyncFolder = "Save to Sync Folder"
    override val chooseLocation = "Choose Location"
    override val conflictDetectedTitle = "Conflict Detected"
    override val conflictDetectedMessage = "This file was modified externally on disk while open. Choose how to proceed."
    override val conflictOverwrite = "Overwrite"
    override val conflictReloadDisk = "Reload Disk File"
    override val limitedModeCloudNotice = "Limited Mode: Direct write-back unavailable for this virtual/protected URI. Use Save as Copy or Choose Location."
    override val directAutoSaveBadge = "Direct Save"
    override val destinationMapperTitle = "File Destination Mapper"
    override val destinationMapperSubtitle = "Choose the destination for each selected file:"
    override val bulkAllOriginal = "All to Original"
    override val bulkAllOneFolder = "All in One Folder"
    override val bulkCustomize = "Customize Each"
    override val destOriginalLocation = "Original location"
    override val destSyncSubfolder = "Sync Subfolder"
    override val destSameFolderPdf = "Same folder (.pdf)"
    override val plusFabSyncRuleHint = "Creates inside your Sync Folder only"
    override val trashOriginalPathLabel = "Origin"
    override val trashExpiresInDays = "days left"
    override val phoneManagerTrashTitle = "Phone Manager Recycle Bin Notice"
    override val phoneManagerTrashBody = "Files deleted directly inside your Phone Manager go to your device's native Trash. Files deleted inside SLATE are stored safely in .AppTrash/<trashId>/."
    override val insufficientSpaceTrash = "Not enough free storage space for this Trash operation"
    override val trashFreeSpaceOk = "Free space verified"
    override val lockTypeSimple = "Simple Lock"
    override val lockTypeSimpleDesc = "Fast PIN/biometric screen lock (files stay unencrypted)"
    override val lockTypeSecure = "Secure Lock (AES-256-GCM)"
    override val lockTypeSecureDesc = "True streaming AES-256 encryption with random .enc names & Recovery Key"
    override val aes256Badge = "AES-256"
    override val recoveryKeyTitle = "Save Your Recovery Key"
    override val recoveryKeySubtitle = "This key is the only way to decrypt your Secure Lock vault if you forget your PIN. Store it safely."
    override val recoveryKeyConfirmSaved = "I've Saved It"
    override val unlockWithRecoveryKey = "Unlock with Recovery Key"
    override val enterRecoveryKeyLabel = "Enter Recovery Key (RK-...)"
    override val invalidRecoveryKey = "Invalid Recovery Key"
    override val biometricUnlockLabel = "Unlock with Biometrics"
    override val secureLockTimeoutLabel = "Secure Lock Auto-Lock Timeout"
    override val timeoutImmediate = "Immediate"
    override val timeout30s = "30s"
    override val timeout1m = "1m"
    override val timeout5m = "5m"
    override val incrementalAutoSaveTitle = "Incremental Auto-Save (3s)"
    override val incrementalAutoSaveSubtitle = "Appends modified vector objects every 3s without rewriting huge PDFs"
    override val topTabsModeLabel = "Top Document Tabs Bar"
    override val topTabsAutoHide = "Pull-Down Auto"
    override val topTabsAlwaysOn = "Always On"
    override val topTabsAlwaysOff = "Always Off"
    override val exitReadingModeLabel = "Exit Reading Mode"
    override val readingModeHint = "Pinch to zoom, swipe or scroll to read"
    override val themeBarMainLabel = "Main Bottom Toolbar (Serial Order)"
    override val themeBarLeftLabel = "Left Small Toolbar"
    override val themeBarRightLabel = "Right Small Toolbar"
    override val themeBarSubHlLabel = "Highlighter Sub-Tools (7)"
    override val themeBarSubInsertLabel = "Insert (+) Sub-Tools (7)"
    override val syncScrollLabel = "Sync Scroll"
    override val sendToOtherPane = "To Other Pane"
    override val speakerNotesLabel = "Speaker Notes"
    override val speakerNotesHint = "Write private presenter notes (saved per page)..."
    override val blackScreenLabel = "Black Screen"
    override val whiteScreenLabel = "White Screen"
    override val tapAnywhereToResume = "Tap anywhere to resume slide"
    override val stickyNotesOnPageLabel = "Sticky Notes on Page"
    override val pdfFormFillLabel = "PDF Form Fill"
    override val inlineFormTapHint = "Tap any highlighted form box on the page to edit inline"
    override val flashcardsReviewTitle = "SM-2 Flashcards Review"
    override val dueCardsCount: (Int) -> String = { n -> "$n due for review" }
    override val sm2Again = "Again"
    override val sm2Hard = "Hard"
    override val sm2Good = "Good"
    override val sm2Easy = "Easy"
    override val createFlashcardLabel = "New Card"
    override val exportMarkdownLabel = "Markdown (.md)"
    override val exportStudySheetPdfLabel = "Study Sheet PDF"
    override val audioSyncWritingLabel = "Audio-Synced Ink"
    override val writeWhileRecordingLabel = "Write on Page"
    override val tapInkToSeekHint = "Tap synced ink on page to jump audio playback"
    override val overlayCaptureToSlate = "Capture to SLATE"
    override val overlayCaptureSavedMsg = "Screen & ink captured as PDF in SLATE"
    override val overlayEdgePeekTapHint = "Tap to expand SLATE overlay"
    override val overlayServiceActiveTitle = "SLATE Screen Overlay Active"
    override val overlayServiceActiveSubtitle = "Tap to return to editor or stop floating overlay"
    override val overlayStopAction = "Stop"
    override val overlayOpenInSlate = "Open in SLATE"
    override val recentGroupToday = "Today"
    override val recentGroupThisWeek = "This Week"
    override val recentGroupEarlier = "Earlier"
    override val dropOnFolderHint = "Drop into folder"
    override val filterDateAll = "Any Time"
    override val filterDateToday = "Today"
    override val filterDateWeek = "This Week"
    override val filterDateMonth = "This Month"
    override val filterTypeAll = "All Types"
    override val filterTypePdf = "PDF"
    override val filterTypeAnnotated = "Annotated"
    override val filterTypeOcr = "Text / OCR"
    override val previewFolderContents = "Preview contents"
    override val restoreWholeFolder = "Restore Whole Folder"
    override val restoreSingleItem = "Restore"
    override val folderEmptyInside = "This trashed folder has no files"
    override val globalSearchTitle = "Global Search"
    override val noSearchResults = "No matching results found"
    override val driveTwoWaySyncBtn = "Two-Way Sync"
    override val driveBrowseFilesBtn = "Browse & Restore Drive"
    override val driveRemoteFilesTitle = "Google Drive Backup Files"
    override val driveRestoreFileBtn = "Restore"
    override val driveNoFilesFound = "No SLATE PDF backups found on Google Drive yet"
    override val driveSyncingLabel = "Syncing with Google Drive..."
    override val incrementalBackupBtn = "Incremental Backup"
    override val fullBackupBtn = "Full ZIP Backup"
    override val backupProgressTitle = "Creating Backup"
    override val restoreProgressTitle = "Restoring Backup"
}

fun toBanglaDigits(number: Int): String = toBanglaDigits(number.toString())

fun toBanglaDigits(input: String): String {
    val bangla = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString(input.length) {
        for (ch in input) {
            if (ch in '0'..'9') append(bangla[ch - '0']) else append(ch)
        }
    }
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { BanglaStrings }
