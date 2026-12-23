package com.example.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage { BANGLA, ENGLISH }

interface AppStrings {
    val appName: String
    // Bottom nav
    val navHome: String
    val navRecent: String
    val navFavorites: String
    val navSettings: String
    val openButtonLabel: String
    val addPdfMerge: String
    // Home & File Manager
    val homeTitle: String
    val searchPlaceholder: String
    val smartThisWeek: String
    val smartFavorites: String
    val smartLargeFiles: String
    val recycleBin: String
    val folders: String
    val files: String
    val emptyFolderTitle: String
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
    val share: String
    val mergePdfs: String
    val splitPdf: String
    val compressPdf: String
    val protectPdf: String
    val unlockPdf: String
    val printPdf: String
    val versionHistory: String
    val pinFolder: String
    val unpinFolder: String
    val lockFolder: String
    val unlockFolder: String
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
    val readOnlyMode: String
    val nightMode: String
    val presentationMode: String
    val splitScreenMode: String
    val goToPage: String
    val bookmarksAndToc: String
    val searchInPdf: String
    val studySummary: String
    val flashcards: String
    val aiAssistant: String
    val audioNotes: String
    val voiceTyping: String
    val zoomToWrite: String
    val gridSnap: String
    val shapeRecognition: String
    val palmRejection: String
    val stylusOnly: String
    val pageProperties: String
    val clearPage: String
    val clearDocument: String
    val crashRecoveryTitle: String
    val recoverDraft: String
    val discardDraft: String
    // Page Sidebar
    val thumbnailSidebar: String
    val addPageEnd: String
    val addBookmark: String
    val deletePagesConfirm: (Int) -> String
    val cannotDeleteLastPage: String
    val selectAll: String
    // AI Study
    val aiConsentTitle: String
    val aiAllowAndSend: String
    val aiSummarize: String
    val aiTranslateBnEn: String
    val aiExplainSimple: String
    val aiGenerateMcq: String
    // Settings
    val settingsTitle: String
    val themeSection: String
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
    val appLockSection: String
    val enableAppLock: String
    val blockScreenshots: String
    // Study & Recent
    val recentFiles: String
    val lockPromptTitle: String
    val enterPin: String
    val unlockWithBiometric: String
    val wrongPin: String
    // Upgrade v2 strings
    val moreOptions: String
    val allFilesPermissionTitle: String
    // MozaBook Whiteboard F01-F30 strings
    val backgroundPanelTitle: String
    val treasureBoxTitle: String
    val myComputerTitle: String
    val colorBoardTitle: String
    val unsavedExitTitle: String
    val unsavedExitMessage: String
    val importingFileWait: String
    // Spec Save / Export / Workspace / Cloud Sync Strings
    val saveStatusSaved: String
    val crashRecoveryPromptShort: String
    val sendToDevice: String
    val workspaceFolderTitle: String
    val chooseWorkspaceFolder: String
    val syncWorkspaceNow: String
    val syncWorkspaceBtn: String
    val openWithBadge: String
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
    val searchMatchCounter: (Int, Int) -> String
    val exportLabel: String
    val voiceNoteLabel: String
    val stopwatchLabel: String
    val timerLabel: String
    val blinkLabel: String
    val allFilesAccessTitle: String
    val grantAllFilesAccess: String
    val allFilesAccessGranted: String
    val renameFileLabel: String
    val withNotesLabel: String
    val originalOnlyLabel: String
    val recordingInProgress: String
    val reRecordLabel: String
    val folderIconColorLabel: String
    val classRecordingLabel: String
    val classRecordingSetupTitle: String
    val aspectRatioLabel: String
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
    // 8 Themes & Continuous Voice Dictation
    val voiceListeningContinuous: String
    val voicePausedLabel: String
    val voicePauseBtn: String
    val voiceResumeBtn: String
    val voiceStopBtn: String
    // Theme Store i18n
    val themeStoreTitle: String
    val themeStoreOpenBtn: String
    val themePaletteAppliedMsg: String
    val themeResetDoneMsg: String
    val themeLauncherChangedMsg: (String) -> String
    val themeLauncherFailedMsg: String
    // Individual Icon Designer, Button/Border/Folder Studio & Recording Studio
    val themeIconsResetMsg: String
    val themeToolIconsResetMsg: String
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
    val exportFlattenedPdf: String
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
    val destinationMapperTitle: String
    val destinationMapperSubtitle: String
    val bulkAllOriginal: String
    val bulkAllOneFolder: String
    val bulkCustomize: String
    val destOriginalLocation: String
    val destSyncSubfolder: String
    val plusFabSyncRuleHint: String
    val trashExpiresInDays: String
    val phoneManagerTrashTitle: String
    val phoneManagerTrashBody: String
    val insufficientSpaceTrash: String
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
    val themeBarMainLabel: String
    val themeBarLeftLabel: String
    val themeBarRightLabel: String
}

object BanglaStrings : AppStrings {
    override val appName = "SLATE"
    override val navHome = "হোম"
    override val navRecent = "সাম্প্রতিক"
    override val navFavorites = "ফেভারিট"
    override val navSettings = "সেটিংস"
    override val openButtonLabel = "খুলুন"
    override val addPdfMerge = "PDF যোগ / মার্জ"
    override val homeTitle = "ফাইলসমূহ"
    override val searchPlaceholder = "ফাইল, PDF টেক্সট, ট্যাগ বা নোট খুঁজুন..."
    override val smartThisWeek = "এই সপ্তাহে খোলা"
    override val smartFavorites = "ফেভারিট"
    override val smartLargeFiles = "বড় ফাইল"
    override val recycleBin = " রিসাইকেল বিন"
    override val folders = "ফোল্ডারসমূহ"
    override val files = "PDF ফাইলসমূহ"
    override val emptyFolderTitle = "এখানে কোনো ফাইল বা ফোল্ডার নেই"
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
    override val share = "শেয়ার"
    override val mergePdfs = "মার্জ করুন"
    override val splitPdf = "ভাগ করুন (Split)"
    override val compressPdf = "কম্প্রেস"
    override val protectPdf = "পাসওয়ার্ড প্রোটেক্ট"
    override val unlockPdf = "পাসওয়ার্ড আনলক"
    override val printPdf = "প্রিন্ট"
    override val versionHistory = "সংস্করণ ইতিহাস"
    override val pinFolder = "পিন করুন"
    override val unpinFolder = "আনপিন করুন"
    override val lockFolder = "ফোল্ডার লক"
    override val unlockFolder = "লক সরান"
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
    override val savedToOriginalFile = "মূল ফাইলে সেভ হয়েছে"
    override val saveFailedPrefix = "সেভ করা যায়নি: "
    override val saveAsCopy = "কপি হিসেবে সেভ করুন"
    override val readOnlyMode = "Read-Only লক"
    override val nightMode = "নাইট মোড"
    override val presentationMode = "প্রেজেন্টেশন মোড"
    override val splitScreenMode = "স্প্লিট স্ক্রিন"
    override val goToPage = "পেজে যান"
    override val bookmarksAndToc = "বুকমার্ক ও সূচিপত্র"
    override val searchInPdf = "PDF-এ খুঁজুন"
    override val studySummary = "স্টাডি সামারি"
    override val flashcards = "ফ্ল্যাশকার্ড"
    override val aiAssistant = "AI সহায়তা"
    override val audioNotes = "অডিও নোট"
    override val voiceTyping = "বাংলা ভয়েস টাইপিং"
    override val zoomToWrite = "জুম করে লিখুন"
    override val gridSnap = "গ্রিড ও স্ন্যাপ"
    override val shapeRecognition = "অটো শেপ রিকগনিশন"
    override val palmRejection = "পাম রিজেকশন"
    override val stylusOnly = "শুধু স্টাইলাস মোড"
    override val pageProperties = "পেজ প্রপার্টি"
    override val clearPage = "এই পেজ মুছুন"
    override val clearDocument = "পুরো ডকুমেন্টের অ্যানোটেশন মুছুন"
    override val crashRecoveryTitle = "অসেভড কাজ পাওয়া গেছে"
    override val recoverDraft = "পুনরুদ্ধার করুন"
    override val discardDraft = "বাদ দিন"
    override val thumbnailSidebar = "থাম্বনেইল সাইডবার"
    override val addPageEnd = "শেষে ফাঁকা পেজ যোগ"
    override val addBookmark = "বুকমার্ক যোগ"
    override val deletePagesConfirm: (Int) -> String = { count -> "${toBanglaDigits(count)}টি পেজ ডিলিট হবে। আপনি কি নিশ্চিত?" }
    override val cannotDeleteLastPage = "শেষ একটি পেজ ডিলিট করা যাবে না (PDF ফাঁকা থাকতে পারে না)।"
    override val selectAll = "সব নির্বাচন"
    override val aiConsentTitle = "অফলাইন স্টাডি সহায়তা ও গোপনীয়তা"
    override val aiAllowAndSend = "চালু করুন"
    override val aiSummarize = "সারসংক্ষেপ"
    override val aiTranslateBnEn = "বাংলা ↔ ইংরেজি অনুবাদ"
    override val aiExplainSimple = "সহজ ব্যাখ্যা"
    override val aiGenerateMcq = "MCQ প্রশ্ন তৈরি"
    override val settingsTitle = "সেটিংস"
    override val themeSection = "থিম ও ভাষা"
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
    override val appLockSection = "নিরাপত্তা ও অ্যাপ লক"
    override val enableAppLock = "অ্যাপ লক (পিন / বায়োমেট্রিক)"
    override val blockScreenshots = "স্ক্রিনশট ও Recent Apps প্রিভিউ বন্ধ"
    override val recentFiles = "সাম্প্রতিক ফাইল (শেষ ২০টি)"
    override val lockPromptTitle = "SLATE লক করা আছে"
    override val enterPin = "পিন দিন"
    override val unlockWithBiometric = "ফিঙ্গারপ্রিন্ট দিয়ে খুলুন"
    override val wrongPin = "ভুল পিন, আবার চেষ্টা করুন"
    override val moreOptions = "আরও অপশন"
    override val allFilesPermissionTitle = "ফাইলে লেখা সম্ভব হয়নি"
    override val backgroundPanelTitle = "ব্যাকগ্রাউন্ড"
    override val treasureBoxTitle = "ট্রেজার বক্স"
    override val myComputerTitle = "মাই কম্পিউটার"
    override val colorBoardTitle = "কালার বোর্ড"
    override val unsavedExitTitle = "বর্তমান ফাইল সেভ করা হয়নি"
    override val unsavedExitMessage = "বর্তমান ফাইলের পরিবর্তন সেভ করা হয়নি, সেভ করবেন?"
    override val importingFileWait = "ফাইল ইমপোর্ট হচ্ছে..."
    override val saveStatusSaved = "সেভ হয়েছে"
    override val crashRecoveryPromptShort = "অসংরক্ষিত কাজ পুনরুদ্ধার করবেন?"
    override val sendToDevice = "অন্য ডিভাইসে পাঠাও (.slate)"
    override val workspaceFolderTitle = "ওয়ার্কস্পেস ফোল্ডার সিঙ্ক"
    override val chooseWorkspaceFolder = "ওয়ার্কস্পেস ফোল্ডার বাছাই করুন"
    override val syncWorkspaceNow = "ফোল্ডার এখনই স্ক্যান করুন"
    override val syncWorkspaceBtn = "সিঙ্ক করুন"
    override val openWithBadge = "দিয়ে খুলুন"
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
    override val searchMatchCounter: (Int, Int) -> String = { cur, total -> "${toBanglaDigits(cur)} / ${toBanglaDigits(total)}" }
    override val exportLabel = "রপ্তানি"
    override val voiceNoteLabel = "ভয়েস নোট"
    override val stopwatchLabel = "স্টপওয়াচ"
    override val timerLabel = "টাইমার"
    override val blinkLabel = "ব্লিঙ্ক (Blink)"
    override val allFilesAccessTitle = "সব ফাইলে সরাসরি সেভ অনুমতি"
    override val grantAllFilesAccess = "অনুমতি চালু করুন"
    override val allFilesAccessGranted = "সব ফাইলে সেভ অনুমতি চালু আছে"
    override val renameFileLabel = "ফাইলের নাম (Rename)"
    override val withNotesLabel = "With Notes (নোটসহ)"
    override val originalOnlyLabel = "Original Only (নোট ছাড়া)"
    override val recordingInProgress = "রেকর্ডিং চলছে..."
    override val reRecordLabel = "আবার রেকর্ড"
    override val folderIconColorLabel = "আইকনের রঙ"
    override val classRecordingLabel = "রেকর্ডিং"
    override val classRecordingSetupTitle = "ক্লাস ও ক্যানভাস রেকর্ডিং"
    override val aspectRatioLabel = "ভিডিও অনুপাত (Aspect Ratio)"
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
    override val voiceListeningContinuous = "শুনছি... (বিরতিতে বন্ধ হবে না)"
    override val voicePausedLabel = "ভয়েস বিরতিতে আছে"
    override val voicePauseBtn = "বিরতি"
    override val voiceResumeBtn = "চালু করুন"
    override val voiceStopBtn = "শেষ"
    override val themeStoreTitle = "SLATE থিম ও আইকন স্টোর"
    override val themeStoreOpenBtn = "স্টোর খুলুন"
    override val themePaletteAppliedMsg = "থিমের রঙ প্রয়োগ হয়েছে"
    override val themeResetDoneMsg = "থিম ও আইকন ডিফল্টে রিসেট হয়েছে"
    override val themeLauncherChangedMsg: (String) -> String = { label -> "অ্যাপ আইকন \"$label\"-এ পরিবর্তন হয়েছে।" }
    override val themeLauncherFailedMsg = "এই ডিভাইসে লঞ্চার আইকন পরিবর্তন করা যায়নি"
    override val themeIconsResetMsg = "সব কাস্টম আইকন ডিফল্টে রিসেট হয়েছে"
    override val themeToolIconsResetMsg = "এডিটর টুলবারের সব আইকন ডিফল্টে রিসেট হয়েছে"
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
    override val onboardingWelcomeSetup = "স্বাগতম সেটআপ"
    override val onboardingTwoStepsBadge = "২টি ধাপ"
    override val onboardingStep1Title = "Step 1: All Files Access (অটো-সেভ)"
    override val onboardingRequiredBadge = "প্রয়োজনীয়"
    override val onboardingGrantedBadge = "অনুমতি আছে"
    override val onboardingStep1Desc = "অ্যাপ নিজেই পারমিশন নিচ্ছে যাতে Phone Manager থেকে Open With করা যেকোনো ফাইল এডিট করলে সরাসরি মূল লোকেশনেই অটো-সেভ হয়। Phone Manager-এর পারমিশন লাগবে না।"
    override val onboardingStep2Title = "Step 2: Sync Folder নির্বাচন"
    override val onboardingTwoWaySyncBadge = "দুই-মুখী সিঙ্ক"
    override val onboardingStep2Desc = "যে ফোল্ডারটি অ্যাপের File Manager ও Phone Manager-এর সাথে রিয়েল-টাইম সিঙ্ক থাকবে তা বেছে নিন।"
    override val onboardingSyncRootLabel = "সিঙ্ক রুট"
    override val onboardingSyncRootEmpty = "কোনো Sync Folder এখনো নির্বাচন করা হয়নি"
    override val onboardingFallbackTitle = "বিকল্প: সীমিত মোড"
    override val onboardingIfDeniedBadge = "না দিলে"
    override val onboardingFallbackDesc = "পারমিশন না দিলে শুধু Sync Folder-এ অটো-সেভ হবে; বাইরের ফাইলে Save As / Choose Location দেখাবে।"
    override val onboardingContinueBtn = "সেটআপ সম্পন্ন করুন"
    override val onboardingSkipLimitedBtn = "Limited Mode-এ চালিয়ে যান"
    override val filterAll = "সব"
    override val filterSynced = "সিঙ্ক হয়েছে"
    override val filterExternal = "বাইরের"
    override val badgeSynced = "সিঙ্ক হয়েছে"
    override val badgeExternal = "বাইরের"
    override val badgeVector = "ভেক্টর"
    override val recentLast20Title = "সাম্প্রতিক ফাইল (সর্বশেষ ২০)"
    override val missingFileTag = "ফাইল পাওয়া যায়নি"
    override val locateFileBtn = "ফাইল খুঁজুন"
    override val smartRelinkTitle = "স্মার্ট রি-লিঙ্ক"
    override val smartRelinkDesc = "\"Locate File\" চাপলে নতুন লোকেশন দেখিয়ে দিলে পুরোনো ফেভারিট ও রিসেন্ট হিস্ট্রি অক্ষত থাকে।"
    override val relinkSuccessMsg = "ফাইল সফলভাবে রি-লিংক হয়েছে (ইতিহাস অক্ষত)"
    override val relinkFailedMsg = "নির্বাচিত ফাইলটি রি-লিংক করা যায়নি"
    override val fileInfoMenu = "ফাইলের তথ্য"
    override val fileInfoTypeLabel = "ধরন"
    override val fileInfoSizePagesLabel = "আকার / পেজ"
    override val fileInfoLastEditedLabel = "শেষ সম্পাদনা"
    override val fileInfoSyncEngineLabel = "সিঙ্ক ইঞ্জিন"
    override val fileInfoVirtualSourceNote = "ভার্চুয়াল/ক্লাউড সোর্স হলে দেখাবে: \"Unknown (Opened from Downloads)\""
    override val fileInfoOpenLocation = "অবস্থান খুলুন"
    override val fileInfoCopyPath = "পাথ কপি করুন"
    override val fileInfoPathCopied = "ফাইলের পথ ক্লিপবোর্ডে কপি হয়েছে"
    override val fileInfoLocationUnavailable = "ভার্চুয়াল উৎসের ফোল্ডার সরাসরি খোলা যায় না"
    override val alwaysReplaceOriginalLabel = "সবসময় Original রিপ্লেস (Open With)"
    override val alwaysReplaceOriginalDesc = "ডায়ালগ ছাড়াই মূল লোকেশনে অটো-সেভ"
    override val exportFlattenedPdf = "ফ্ল্যাটেন PDF রপ্তানি"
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
    override val destinationMapperTitle = "ফাইল গন্তব্য ম্যাপার"
    override val destinationMapperSubtitle = "প্রতিটি ফাইলের জন্য কোথায় সেভ বা সিঙ্ক হবে নির্ধারণ করুন:"
    override val bulkAllOriginal = "সবগুলো Original-এ"
    override val bulkAllOneFolder = "সবগুলো এক ফোল্ডারে"
    override val bulkCustomize = "বেছে ভাগ করুন"
    override val destOriginalLocation = "Original লোকেশন"
    override val destSyncSubfolder = "সিঙ্ক সাবফোল্ডার"
    override val plusFabSyncRuleHint = "Sync Folder-এর ভেতর নতুন ফাইল/ফোল্ডার তৈরি হবে"
    override val trashExpiresInDays = "দিন বাকি"
    override val phoneManagerTrashTitle = "Phone Manager Recycle Bin সতর্কতা"
    override val phoneManagerTrashBody = "Phone Manager থেকে সরাসরি কোনো ফাইল ডিলিট করলে তা ডিভাইসের নিজস্ব Trash-এ যায়; অ্যাপ ভেতর থেকে ডিলিট করা ফাইল নিরাপদ .AppTrash/<id>/ ফোল্ডারে থাকে।"
    override val insufficientSpaceTrash = "ডিলিট/রিস্টোর করার জন্য পর্যাপ্ত ফ্রি স্টোরেজ নেই"
    override val lockTypeSimple = "সাধারণ লক"
    override val lockTypeSimpleDesc = "দ্রুত পিন/বায়োমেট্রিক লক স্ক্রিন (ফাইল প্লেইনটেক্সটে থাকে)"
    override val lockTypeSecure = "নিরাপদ লক (AES-256-GCM)"
    override val lockTypeSecureDesc = "র‍্যান্ডম .enc নামে রিয়েল স্ট্রিমিং এনক্রিপশন + Recovery Key"
    override val aes256Badge = "AES-256"
    override val recoveryKeyTitle = "Recovery Key সংরক্ষণ করুন"
    override val recoveryKeySubtitle = "পিন ভুলে গেলে ফোল্ডারের এনক্রিপ্টেড ফাইল ডিক্রিপ্ট করার একমাত্র উপায় এই কী-টি। নিরাপদ জায়গায় লিখে রাখুন।"
    override val recoveryKeyConfirmSaved = "আমি এটি সংরক্ষণ করেছি"
    override val unlockWithRecoveryKey = "Recovery Key দিয়ে আনলক"
    override val enterRecoveryKeyLabel = "Recovery Key লিখুন (RK-...)"
    override val invalidRecoveryKey = "সঠিক Recovery Key নয়"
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
    override val themeBarMainLabel = "মূল নিচের টুলবার (সিরিয়াল অনুযায়ী)"
    override val themeBarLeftLabel = "বাম ছোট টুলবার"
    override val themeBarRightLabel = "ডান ছোট টুলবার"
}

object EnglishStrings : AppStrings {
    override val appName = "SLATE"
    override val navHome = "Home"
    override val navRecent = "Recent"
    override val navFavorites = "Favorites"
    override val navSettings = "Settings"
    override val openButtonLabel = "Open"
    override val addPdfMerge = "Add / Merge PDF"
    override val homeTitle = "Files"
    override val searchPlaceholder = "Search files, PDF text, tags, notes..."
    override val smartThisWeek = "Opened This Week"
    override val smartFavorites = "Favorites"
    override val smartLargeFiles = "Large Files"
    override val recycleBin = "Recycle Bin"
    override val folders = "Folders"
    override val files = "PDF Documents"
    override val emptyFolderTitle = "Nothing here yet"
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
    override val share = "Share"
    override val mergePdfs = "Merge PDFs"
    override val splitPdf = "Split PDF"
    override val compressPdf = "Compress"
    override val protectPdf = "Password Protect"
    override val unlockPdf = "Unlock PDF"
    override val printPdf = "Print"
    override val versionHistory = "Version History"
    override val pinFolder = "Pin to Top"
    override val unpinFolder = "Unpin"
    override val lockFolder = "Lock Folder"
    override val unlockFolder = "Unlock Folder"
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
    override val readOnlyMode = "Read-Only Lock"
    override val nightMode = "Night Mode"
    override val presentationMode = "Presentation Mode"
    override val splitScreenMode = "Split Screen"
    override val goToPage = "Go to Page"
    override val bookmarksAndToc = "Bookmarks & TOC"
    override val searchInPdf = "Search in PDF"
    override val studySummary = "Study Summary"
    override val flashcards = "Flashcards"
    override val aiAssistant = "AI Assistant"
    override val audioNotes = "Audio Notes"
    override val voiceTyping = "Bangla Voice Typing"
    override val zoomToWrite = "Zoom to Write"
    override val gridSnap = "Grid & Snap"
    override val shapeRecognition = "Auto Shape Recognition"
    override val palmRejection = "Palm Rejection"
    override val stylusOnly = "Stylus-Only Mode"
    override val pageProperties = "Page Properties"
    override val clearPage = "Clear Current Page"
    override val clearDocument = "Clear All Annotations"
    override val crashRecoveryTitle = "Unsaved Work Found"
    override val recoverDraft = "Recover"
    override val discardDraft = "Discard"
    override val thumbnailSidebar = "Thumbnail Sidebar"
    override val addPageEnd = "Add Blank Page at End"
    override val addBookmark = "Add Bookmark"
    override val deletePagesConfirm: (Int) -> String = { count -> "Delete $count page(s)? You can undo right after." }
    override val cannotDeleteLastPage = "Cannot delete the last remaining page (a PDF cannot be empty)."
    override val selectAll = "Select All"
    override val aiConsentTitle = "Offline Study Assistant Privacy"
    override val aiAllowAndSend = "Enable Tools"
    override val aiSummarize = "Summarize"
    override val aiTranslateBnEn = "Translate BN ↔ EN"
    override val aiExplainSimple = "Explain Simply"
    override val aiGenerateMcq = "Generate MCQs"
    override val settingsTitle = "Settings"
    override val themeSection = "Appearance & Language"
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
    override val appLockSection = "Security & App Lock"
    override val enableAppLock = "App Lock (PIN / Biometric)"
    override val blockScreenshots = "Block Screenshots & Recents Preview"
    override val recentFiles = "Recent Files (Last 20)"
    override val lockPromptTitle = "SLATE is Locked"
    override val enterPin = "Enter PIN"
    override val unlockWithBiometric = "Unlock with Biometric"
    override val wrongPin = "Incorrect PIN, try again"
    override val moreOptions = "More Options"
    override val allFilesPermissionTitle = "Cannot Overwrite Original File"
    override val backgroundPanelTitle = "Background"
    override val treasureBoxTitle = "Treasure box"
    override val myComputerTitle = "My computer"
    override val colorBoardTitle = "Color board"
    override val unsavedExitTitle = "Unsaved Changes"
    override val unsavedExitMessage = "Current file has unsaved changes. Save before closing?"
    override val importingFileWait = "Importing file..."
    override val saveStatusSaved = "Saved"
    override val crashRecoveryPromptShort = "Recover unsaved work?"
    override val sendToDevice = "Share to Device (.slate)"
    override val workspaceFolderTitle = "Workspace Folder Sync"
    override val chooseWorkspaceFolder = "Choose Workspace Folder"
    override val syncWorkspaceNow = "Scan Folder Now"
    override val syncWorkspaceBtn = "Sync Workspace"
    override val openWithBadge = "Open With"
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
    override val searchMatchCounter: (Int, Int) -> String = { cur, total -> "$cur of $total" }
    override val exportLabel = "Export"
    override val voiceNoteLabel = "Voice Note"
    override val stopwatchLabel = "Stopwatch"
    override val timerLabel = "Timer"
    override val blinkLabel = "Blink"
    override val allFilesAccessTitle = "All Files Access (Direct Overwrite)"
    override val grantAllFilesAccess = "Grant Access"
    override val allFilesAccessGranted = "All Files Access Active"
    override val renameFileLabel = "Rename"
    override val withNotesLabel = "With Notes"
    override val originalOnlyLabel = "Original Only"
    override val recordingInProgress = "Recording..."
    override val reRecordLabel = "Re-record"
    override val folderIconColorLabel = "Icon Color"
    override val classRecordingLabel = "Recording"
    override val classRecordingSetupTitle = "Class & Canvas Recording"
    override val aspectRatioLabel = "Video Aspect Ratio"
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
    override val voiceListeningContinuous = "Listening continuously..."
    override val voicePausedLabel = "Voice dictation paused"
    override val voicePauseBtn = "Pause"
    override val voiceResumeBtn = "Resume"
    override val voiceStopBtn = "Done"
    override val themeStoreTitle = "SLATE Theme Store"
    override val themeStoreOpenBtn = "Open Store"
    override val themePaletteAppliedMsg = "Applied theme colors"
    override val themeResetDoneMsg = "Reset theme & icons to default"
    override val themeLauncherChangedMsg: (String) -> String = { label -> "App icon changed to $label. Launcher updates in a moment." }
    override val themeLauncherFailedMsg = "Could not switch launcher icon on this device"
    override val themeIconsResetMsg = "Reset all custom icons to defaults"
    override val themeToolIconsResetMsg = "Reset all editor toolbar icons to default"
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
    override val exportFlattenedPdf = "Export Flattened PDF"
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
    override val destinationMapperTitle = "File Destination Mapper"
    override val destinationMapperSubtitle = "Choose the destination for each selected file:"
    override val bulkAllOriginal = "All to Original"
    override val bulkAllOneFolder = "All in One Folder"
    override val bulkCustomize = "Customize Each"
    override val destOriginalLocation = "Original location"
    override val destSyncSubfolder = "Sync Subfolder"
    override val plusFabSyncRuleHint = "Creates inside your Sync Folder only"
    override val trashExpiresInDays = "days left"
    override val phoneManagerTrashTitle = "Phone Manager Recycle Bin Notice"
    override val phoneManagerTrashBody = "Files deleted directly inside your Phone Manager go to your device's native Trash. Files deleted inside SLATE are stored safely in .AppTrash/<trashId>/."
    override val insufficientSpaceTrash = "Not enough free storage space for this Trash operation"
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
    override val themeBarMainLabel = "Main Bottom Toolbar (Serial Order)"
    override val themeBarLeftLabel = "Left Small Toolbar"
    override val themeBarRightLabel = "Right Small Toolbar"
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
