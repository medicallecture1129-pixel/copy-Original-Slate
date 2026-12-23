package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.toRoute
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.IconOverridesCodec
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateIconSlot
import com.example.model.NotebookCoverStyle
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.ui.components.CameraScanScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PdfEditorScreen
import com.example.ui.screens.RecentScreen
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThemeStoreScreen
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.NotePdfTheme
import com.example.ui.theme.SlateNavigationBarScrim
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.PdfEditorViewModel
import kotlinx.serialization.Serializable

@Serializable data object SplashRoute
@Serializable data object HomeRoute
@Serializable data object RecentRoute
@Serializable data object FavoritesRoute
@Serializable data object SettingsRoute
@Serializable data object EditorSettingsRoute
@Serializable data object ThemeStoreRoute
@Serializable data object SearchRoute
@Serializable data object RecycleBinRoute
@Serializable data object ScannerRoute
@Serializable data class EditorRoute(val docId: String, val pageIndex: Int = -1)

sealed interface PendingIntentCommand {
    data class OpenPdfUri(val uri: Uri) : PendingIntentCommand
    data class ImportOrOpenMultipleUris(val uris: List<Uri>) : PendingIntentCommand
    data class OpenDocId(val docId: String) : PendingIntentCommand
    data object NewBlankPdf : PendingIntentCommand
    data object OpenScanner : PendingIntentCommand
    data object OpenLastFile : PendingIntentCommand
}

private data class NavTabEntry(
    val route: Any,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val slot: SlateIconSlot,
    val tag: String
)

class MainActivity : FragmentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val pendingIntentState = mutableStateOf<PendingIntentCommand?>(null)
    @Volatile
    private var immersiveFullscreenActive: Boolean = false

    fun setImmersiveFullscreen(active: Boolean) {
        if (immersiveFullscreenActive == active) {
            if (active) applySystemBarsVisibility()
            return
        }
        immersiveFullscreenActive = active
        applySystemBarsVisibility()
    }

    private fun applySystemBarsVisibility() {
        val decor = window?.decorView ?: return
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, decor)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (immersiveFullscreenActive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { v, insets ->
            if (immersiveFullscreenActive && insets.isVisible(WindowInsetsCompat.Type.systemBars())) {
                v.post {
                    if (immersiveFullscreenActive) applySystemBarsVisibility()
                }
            }
            ViewCompat.onApplyWindowInsets(v, insets)
        }
        parseIncomingIntent(intent)

        setContent {
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            val allFolders by mainViewModel.allFolders.collectAsStateWithLifecycle()
            val currentFolderId by mainViewModel.currentFolderId.collectAsStateWithLifecycle()
            val openEditorTabs by mainViewModel.openEditorTabs.collectAsStateWithLifecycle()
            val viewingSecureContent = remember(allFolders, currentFolderId, openEditorTabs) {
                allFolders.any { it.id == currentFolderId && it.isSecureLocked } ||
                    openEditorTabs.any { it.isSecureLocked }
            }

            LaunchedEffect(settings.blockScreenshots, viewingSecureContent) {
                if (settings.blockScreenshots || viewingSecureContent) {
                    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val activeSlateTheme = remember(settings.selectedPaletteId) {
                SettingsRepository.resolveActiveSlateTheme(settings)
            }
            val iconOverrides = remember(settings.iconOverridesJson) {
                IconOverridesCodec.decode(settings.iconOverridesJson)
            }
            val toolIconOverrides = remember(settings.toolIconOverridesJson) {
                com.example.data.preferences.EditorToolOverridesCodec.decode(settings.toolIconOverridesJson)
            }

            NotePdfTheme(
                themeMode = settings.themeMode,
                slateTheme = activeSlateTheme,
                highContrast = false,
                language = settings.language,
                fontScale = settings.fontScale,
                uiScale = settings.uiScale,
                iconPack = settings.iconPack,
                toolIconStyle = settings.toolIconStyle,
                uiFont = settings.uiFont,
                surfaceStyle = settings.surfaceStyle,
                bgPattern = settings.bgPattern,
                dockStyle = settings.dockStyle,
                soundHaptic = settings.soundHapticProfile,
                dynamicMaterialYou = false,
                cornerRadiusScale = settings.cornerRadiusScale,
                glassOpacity = settings.glassOpacity,
                customWallpaperPath = null,
                wallpaperDimAlpha = 0f,
                buttonStyle = settings.buttonStyle,
                buttonShape = settings.buttonShape,
                borderStyle = settings.borderStyle,
                iconFrameShape = settings.iconFrameShape,
                folderStyle = settings.folderStyle,
                blurIntensity = settings.blurIntensity,
                borderWidthScale = settings.borderWidthScale,
                cardRadiusDp = settings.cardRadiusDp,
                btnRadiusDp = settings.btnRadiusDp,
                borderWidthDp = settings.borderWidthDp,
                dockRadiusDp = settings.dockRadiusDp,
                glassBlurDp = settings.glassBlurDp,
                iconOverrides = iconOverrides,
                toolSelectionRing = settings.toolSelectionRing,
                toolIconOverrides = toolIconOverrides
            ) {
                NotePdfRootApp(
                    mainViewModel = mainViewModel,
                    pendingCommand = pendingIntentState.value,
                    onConsumePendingCommand = { pendingIntentState.value = null }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (immersiveFullscreenActive) {
            applySystemBarsVisibility()
            window?.decorView?.post {
                if (immersiveFullscreenActive) applySystemBarsVisibility()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && immersiveFullscreenActive) {
            applySystemBarsVisibility()
            window?.decorView?.post {
                if (immersiveFullscreenActive) applySystemBarsVisibility()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIncomingIntent(intent)
    }

    private fun parseIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW, Intent.ACTION_EDIT -> {
                val uri = intent.data ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                if (uri != null) {
                    pendingIntentState.value = PendingIntentCommand.OpenPdfUri(uri)
                }
            }
            Intent.ACTION_SEND -> {
                val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                    ?: intent.data
                if (uri != null) {
                    pendingIntentState.value = PendingIntentCommand.OpenPdfUri(uri)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val streamUris = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.filterNotNull()
                    ?: buildList {
                        intent.clipData?.let { clip ->
                            for (i in 0 until clip.itemCount) {
                                clip.getItemAt(i)?.uri?.let(::add)
                            }
                        }
                    }
                if (streamUris.size == 1) {
                    pendingIntentState.value = PendingIntentCommand.OpenPdfUri(streamUris.first())
                } else if (streamUris.size > 1) {
                    pendingIntentState.value = PendingIntentCommand.ImportOrOpenMultipleUris(streamUris)
                }
            }
            "com.slate.notepdf.ACTION_NEW_PDF" -> {
                pendingIntentState.value = PendingIntentCommand.NewBlankPdf
            }
            "com.slate.notepdf.ACTION_SCAN" -> {
                pendingIntentState.value = PendingIntentCommand.OpenScanner
            }
            "com.slate.notepdf.ACTION_OPEN_LAST" -> {
                pendingIntentState.value = PendingIntentCommand.OpenLastFile
            }
            "com.slate.notepdf.ACTION_OPEN_DOC" -> {
                val docId = intent.getStringExtra("doc_id")
                if (!docId.isNullOrBlank()) {
                    pendingIntentState.value = PendingIntentCommand.OpenDocId(docId)
                }
            }
        }
    }
}

@Composable
private fun NotePdfRootApp(
    mainViewModel: MainViewModel,
    pendingCommand: PendingIntentCommand?,
    onConsumePendingCommand: () -> Unit
) {
    val s = LocalAppStrings.current
    val navController = rememberNavController()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val recentDocs by mainViewModel.recentDocs.collectAsStateWithLifecycle()
    val pendingDriveResolution by mainViewModel.pendingDriveResolution.collectAsStateWithLifecycle()
    val appReady by mainViewModel.appReady.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Dismiss splash immediately when background initialization finishes (no artificial timer).
    val splashGateOpen = appReady
    var appUnlocked by remember { mutableStateOf(false) }
    var pendingFolderUnlock by remember { mutableStateOf<Pair<com.example.data.local.entity.FolderEntity, () -> Unit>?>(null) }
    var homeAddRequest by remember { mutableIntStateOf(0) }

    val driveResolutionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK) {
            mainViewModel.setGoogleDriveBackupEnabled(true, null)
        }
        mainViewModel.clearPendingDriveResolution()
    }

    LaunchedEffect(pendingDriveResolution) {
        pendingDriveResolution?.let { sender ->
            runCatching {
                driveResolutionLauncher.launch(IntentSenderRequest.Builder(sender).build())
            }.onFailure {
                mainViewModel.clearPendingDriveResolution()
            }
        }
    }

    // §7 & §8 & Spec 4: Rescan SAF workspace on ON_RESUME & enforce Secure Lock timeout on ON_STOP
    DisposableEffect(lifecycleOwner, splashGateOpen) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && splashGateOpen) {
                mainViewModel.onAppResumed()
            } else if (event == Lifecycle.Event.ON_STOP && splashGateOpen) {
                mainViewModel.onAppBackgroundedForLockTimeout()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Execute incoming Open-With / Shortcut / Widget intents cleanly after splash & onboarding gates open
    LaunchedEffect(pendingCommand, splashGateOpen, settings.onboardingCompleted) {
        if (pendingCommand != null && splashGateOpen && settings.onboardingCompleted) {
            when (pendingCommand) {
                is PendingIntentCommand.OpenPdfUri -> {
                    mainViewModel.openExternalPdfUri(pendingCommand.uri) { doc ->
                        navController.navigate(EditorRoute(doc.id, doc.lastOpenedPage)) {
                            launchSingleTop = true
                        }
                    }
                }
                is PendingIntentCommand.ImportOrOpenMultipleUris -> {
                    mainViewModel.importPdfsFromUris(pendingCommand.uris) { doc ->
                        navController.navigate(EditorRoute(doc.id, doc.lastOpenedPage)) {
                            launchSingleTop = true
                        }
                    }
                }
                is PendingIntentCommand.OpenDocId -> {
                    navController.navigate(EditorRoute(pendingCommand.docId, -1)) {
                        launchSingleTop = true
                    }
                }
                PendingIntentCommand.NewBlankPdf -> {
                    val defTpl = runCatching { PageTemplate.valueOf(settings.defaultPagePattern) }.getOrDefault(PageTemplate.RULED)
                    mainViewModel.createBlankPdf(
                        title = "Quick Note",
                        size = PageSizeOption.A4,
                        orientation = PageOrientation.PORTRAIT,
                        template = defTpl,
                        cover = NotebookCoverStyle.CLASSIC_BLUE
                    ) { doc ->
                        navController.navigate(EditorRoute(doc.id, 0)) { launchSingleTop = true }
                    }
                }
                PendingIntentCommand.OpenScanner -> {
                    navController.navigate(ScannerRoute) { launchSingleTop = true }
                }
                PendingIntentCommand.OpenLastFile -> {
                    val last = recentDocs.firstOrNull()
                    if (last != null) {
                        navController.navigate(EditorRoute(last.id, last.lastOpenedPage)) {
                            launchSingleTop = true
                        }
                    } else {
                        navController.navigate(HomeRoute) { launchSingleTop = true }
                    }
                }
            }
            onConsumePendingCommand()
        }
    }

    if (!splashGateOpen) {
        SplashScreen()
        return
    }

    if (settings.appLockEnabled && !appUnlocked && (settings.pinHash.isNotEmpty() || settings.biometricEnabled)) {
        LockScreen(
            expectedPinHash = settings.pinHash,
            biometricEnabled = settings.biometricEnabled,
            onUnlocked = { appUnlocked = true }
        )
        return
    }

    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            viewModel = mainViewModel,
            onComplete = { limited -> mainViewModel.completeOnboarding(limited) }
        )
        return
    }

    pendingFolderUnlock?.let { (folder, onUnlockAction) ->
        LockScreen(
            expectedPinHash = if (folder.isSecureLocked) "" else settings.pinHash,
            biometricEnabled = settings.biometricEnabled && !folder.isSecureLocked,
            titleOverride = "${s.lockFolder}: ${folder.name}",
            recoveryKeySupported = folder.isSecureLocked,
            onVerifySecret = if (folder.isSecureLocked) { secret, isRecKey, cb ->
                mainViewModel.unlockSecureFolder(folder, secret, isRecKey, cb)
            } else null,
            onUnlocked = {
                pendingFolderUnlock = null
                onUnlockAction()
            },
            onCancel = { pendingFolderUnlock = null }
        )
        return
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val isSearchRoute = currentDest?.hasRoute<SearchRoute>() == true
    val showTopLevelNav = currentDest?.hasRoute<HomeRoute>() == true ||
        currentDest?.hasRoute<RecentRoute>() == true ||
        currentDest?.hasRoute<FavoritesRoute>() == true ||
        currentDest?.hasRoute<SettingsRoute>() == true ||
        isSearchRoute

    val navItems = listOf(
        NavTabEntry(HomeRoute, s.navHome, Icons.Default.Home, SlateIconSlot.HOME, "nav_home"),
        NavTabEntry(RecentRoute, s.navRecent, AppIcons.NavRecentClock, SlateIconSlot.RECENT, "nav_recent"),
        NavTabEntry(FavoritesRoute, s.navFavorites, AppIcons.StarFilled, SlateIconSlot.FAVORITES, "nav_favorites"),
        NavTabEntry(SettingsRoute, s.navSettings, Icons.Default.Settings, SlateIconSlot.SETTINGS, "nav_settings")
    )

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val designSpec = LocalDesignTheme.current
    val slateTheme = LocalSlateTheme.current
    val view = LocalView.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize().slateThemeBackground()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color.Transparent,
            contentColor = slateTheme.text,
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    val navContent: @Composable () -> Unit = {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.testTag("bottom_nav_bar")
                        ) {
                            navItems.forEach { entry ->
                                val selected = currentDest?.hasRoute(entry.route::class) == true ||
                                    (isSearchRoute && entry.route == HomeRoute)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        ThemeSoundHapticEngine.playTap(view, settings.soundHapticProfile)
                                        navigateTopLevel(entry.route)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = entry.label,
                                            tint = when {
                                                entry.route == FavoritesRoute -> Color(0xFFF5B921)
                                                selected -> slateTheme.accent
                                                else -> slateTheme.text.copy(alpha = 0.75f)
                                            },
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = entry.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = slateTheme.accent,
                                        selectedTextColor = slateTheme.accent,
                                        unselectedIconColor = slateTheme.text.copy(alpha = 0.75f),
                                        unselectedTextColor = slateTheme.text.copy(alpha = 0.75f),
                                        indicatorColor = slateTheme.dockActiveBg
                                    ),
                                    modifier = Modifier.testTag(entry.tag)
                                )
                            }
                        }
                    }
                    val customSpec = LocalThemeCustomization.current
                    when (customSpec.dockStyle) {
                        SlateDockStyle.CLASSIC_BAR -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(0.dp),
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
                                        HorizontalDivider(color = slateTheme.dockBorder, thickness = designSpec.cardBorderWidthDp)
                                        navContent()
                                    }
                                }
                                SlateNavigationBarScrim()
                            }
                        }
                        SlateDockStyle.SLIM_RAIL -> {
                            val dockShape = RoundedCornerShape(designSpec.toolbarRadiusDp)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SlateNavigationBarScrim(modifier = Modifier.align(Alignment.BottomCenter))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 24.dp, vertical = 6.dp)
                                ) {
                                    Surface(
                                        shape = dockShape,
                                        color = Color.Transparent,
                                        contentColor = slateTheme.text,
                                        tonalElevation = 0.dp,
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .slateStyledSurface(
                                                shape = dockShape,
                                                baseColor = slateTheme.dockBg,
                                                accentColor = slateTheme.accent,
                                                isPopupOrDock = true
                                            )
                                            .slateBorderEffect(
                                                cornerRadiusDp = designSpec.toolbarRadiusDp,
                                                borderColor = slateTheme.dockBorder,
                                                glowColor = slateTheme.accent
                                            )
                                    ) {
                                        navContent()
                                    }
                                }
                            }
                        }
                        SlateDockStyle.FLOATING_PILL -> {
                            val dockShape = RoundedCornerShape(designSpec.toolbarRadiusDp)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SlateNavigationBarScrim(modifier = Modifier.align(Alignment.BottomCenter))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Surface(
                                        shape = dockShape,
                                        color = Color.Transparent,
                                        contentColor = slateTheme.text,
                                        tonalElevation = 0.dp,
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .slateStyledSurface(
                                                shape = dockShape,
                                                baseColor = slateTheme.dockBg,
                                                accentColor = slateTheme.accent,
                                                isPopupOrDock = true
                                            )
                                            .slateBorderEffect(
                                                cornerRadiusDp = designSpec.toolbarRadiusDp,
                                                borderColor = slateTheme.dockBorder,
                                                glowColor = slateTheme.accent
                                            )
                                    ) {
                                        navContent()
                                    }
                                }
                            }
                        }
                    }
                } else if (showTopLevelNav && useNavRail) {
                    SlateNavigationBarScrim()
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    val railShape = RoundedCornerShape(24.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
                    ) {
                        Surface(
                            color = Color.Transparent,
                            contentColor = slateTheme.text,
                            border = BorderStroke(designSpec.cardBorderWidthDp, slateTheme.dockBorder),
                            shape = railShape,
                            modifier = Modifier
                                .width(100.dp)
                                .fillMaxHeight()
                                .slateStyledSurface(
                                    shape = railShape,
                                    baseColor = slateTheme.dockBg,
                                    accentColor = slateTheme.accent,
                                    isPopupOrDock = true
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 10.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(slateTheme.accentGradient()),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "S",
                                            color = Color.White,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "SLATE",
                                        color = slateTheme.text,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(20.dp))
                                navItems.forEach { entry ->
                                    val selected = currentDest?.hasRoute(entry.route::class) == true ||
                                        (isSearchRoute && entry.route == HomeRoute)
                                    val isFavorites = entry.route == FavoritesRoute
                                    val tileShape = RoundedCornerShape(16.dp)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .clip(tileShape)
                                            .then(
                                                if (selected) Modifier.background(slateTheme.accentGradient())
                                                else Modifier
                                            )
                                            .clickable {
                                                ThemeSoundHapticEngine.playTap(view, settings.soundHapticProfile)
                                                navigateTopLevel(entry.route)
                                            }
                                            .testTag(entry.tag),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = entry.icon,
                                                contentDescription = entry.label,
                                                tint = when {
                                                    isFavorites -> Color(0xFFF5B921)
                                                    selected -> Color.White
                                                    else -> slateTheme.text.copy(alpha = 0.75f)
                                                },
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Text(
                                                text = entry.label,
                                                color = if (selected) Color.White else slateTheme.text.copy(alpha = 0.75f),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val navHostContent: @Composable () -> Unit = {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            viewModel = mainViewModel,
                            onOpenDocument = { doc -> navController.navigate(EditorRoute(doc.id, doc.lastOpenedPage)) },
                            onOpenSearch = { navController.navigate(SearchRoute) },
                            onOpenRecycleBin = { navController.navigate(RecycleBinRoute) },
                            onOpenScanner = { navController.navigate(ScannerRoute) },
                            onOpenThemeStore = { navController.navigate(ThemeStoreRoute) },
                            onRequestUnlockFolder = { folder, action ->
                                pendingFolderUnlock = folder to action
                            },
                            addRequest = homeAddRequest
                        )
                    }
                    composable<RecentRoute> {
                        RecentScreen(
                            viewModel = mainViewModel,
                            onOpenDocument = { doc -> navController.navigate(EditorRoute(doc.id, doc.lastOpenedPage)) },
                            onNavigateToHomeFolder = { folderId ->
                                mainViewModel.navigateToFolder(folderId)
                                navigateTopLevel(HomeRoute)
                            },
                            onOpenSearch = { navController.navigate(SearchRoute) },
                            onAdd = {
                                homeAddRequest++
                                navigateTopLevel(HomeRoute)
                            }
                        )
                    }
                    composable<FavoritesRoute> {
                        FavoritesScreen(
                            viewModel = mainViewModel,
                            onOpenDocument = { doc -> navController.navigate(EditorRoute(doc.id, doc.lastOpenedPage)) },
                            onNavigateToHomeFolder = { folderId ->
                                mainViewModel.navigateToFolder(folderId)
                                navigateTopLevel(HomeRoute)
                            },
                            onOpenSearch = { navController.navigate(SearchRoute) },
                            onAdd = {
                                homeAddRequest++
                                navigateTopLevel(HomeRoute)
                            }
                        )
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            viewModel = mainViewModel,
                            onOpenThemeStore = { navController.navigate(ThemeStoreRoute) }
                        )
                    }
                    composable<EditorSettingsRoute> {
                        SettingsScreen(
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenThemeStore = { navController.navigate(ThemeStoreRoute) }
                        )
                    }
                    composable<ThemeStoreRoute> {
                        ThemeStoreScreen(
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<SearchRoute> {
                        GlobalSearchScreen(
                            viewModel = mainViewModel,
                            onOpenDocumentAtPage = { doc, pageIdx ->
                                navController.navigate(EditorRoute(doc.id, pageIdx ?: doc.lastOpenedPage))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<RecycleBinRoute> {
                        RecycleBinScreen(
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<ScannerRoute> {
                        CameraScanScreen(
                            singlePhotoMode = false,
                            onDone = { bitmaps ->
                                mainViewModel.createPdfFromScannedBitmaps(bitmaps, "Scan_${System.currentTimeMillis() % 10000}") { doc ->
                                    navController.popBackStack()
                                    navController.navigate(EditorRoute(doc.id, 0))
                                }
                            },
                            onCancel = { navController.popBackStack() }
                        )
                    }
                    composable<EditorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<EditorRoute>()
                        val editorVm: PdfEditorViewModel = viewModel()
                        PdfEditorScreen(
                            docId = route.docId,
                            initialPage = if (route.pageIndex >= 0) route.pageIndex else null,
                            editorViewModel = editorVm,
                            mainViewModel = mainViewModel,
                            onNavigateToDoc = { targetId, targetPage ->
                                navController.navigate(EditorRoute(targetId, targetPage))
                            },
                            onOpenSettings = { navController.navigate(EditorSettingsRoute) },
                            onOpenThemeStore = { navController.navigate(ThemeStoreRoute) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
                }
                if (showTopLevelNav && useNavRail) {
                    val panelShape = RoundedCornerShape(24.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 6.dp, top = 10.dp, end = 10.dp, bottom = 10.dp)
                            .clip(panelShape)
                            .background(slateTheme.surface, panelShape)
                            .border(1.dp, slateTheme.border, panelShape)
                    ) {
                        navHostContent()
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        navHostContent()
                    }
                }
            }
        }
    }
}
