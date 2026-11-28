package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.toBanglaDigits
import com.example.data.preferences.AppSettings
import com.example.data.preferences.EditorToolOverridesCodec
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.data.preferences.IconOverridesCodec
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateBgType
import com.example.data.preferences.SlateBorderStyle
import com.example.data.preferences.SlateButtonShape
import com.example.data.preferences.SlateButtonStyle
import com.example.data.preferences.SlateCustomThemeBundle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateFolderStyle
import com.example.data.preferences.SlateIconFrameShape
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateIconSlot
import com.example.data.preferences.SlateLauncherIconStyle
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateStorePack
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemeCategory
import com.example.data.preferences.SlateThemeHarmony
import com.example.data.preferences.SlateThemePreset
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateToolSelectionRing
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.ThemeStoreCatalog
import com.example.data.preferences.localizedLabel
import com.example.data.preferences.localizedSubtitle
import com.example.model.HighlighterMode
import com.example.model.PenStyle
import com.example.model.SelectionMode
import com.example.ui.components.ColorPickerDialog
import com.example.ui.theme.AppCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EditorToolSampleCatalog
import com.example.ui.theme.IconSampleCatalog
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.ResolvedSlateTheme
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateNavigationBarScrim
import com.example.ui.theme.SlateToggleChip
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemeWallpaperHelper
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.designThemeSpecFor
import com.example.ui.theme.resolveSlateTheme
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.slateThemeBackground
import com.example.ui.theme.toFontFamily
import com.example.ui.theme.toSlateToolIconKind
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.ThemeCustomizationSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ThemeStoreTab {
    THEMES,
    ANIMATIONS,
    ICONS,
    BUTTONS;

    fun localizedTitle(s: AppStrings): String = when (this) {
        THEMES -> s.themeTabThemes
        ANIMATIONS -> s.themeTabAnimations
        ICONS -> s.themeTabIcons
        BUTTONS -> s.themeTabButtons
    }

    fun defaultPreviewContext(): PreviewContextMode = when (this) {
        THEMES, ANIMATIONS -> PreviewContextMode.APP_AND_TOOLBARS
        ICONS -> PreviewContextMode.EDITOR_BARS
        BUTTONS -> PreviewContextMode.ALL_BUTTONS
    }
}

private enum class PreviewContextMode {
    APP_AND_TOOLBARS,
    EDITOR_BARS,
    ALL_BUTTONS;

    fun localizedLabel(s: AppStrings): String = when (this) {
        APP_AND_TOOLBARS -> s.themePreviewContextApp
        EDITOR_BARS -> s.themePreviewContextToolbars
        ALL_BUTTONS -> s.themePreviewContextButtons
    }
}

private enum class StudioColorSlot {
    ACCENT,
    SECONDARY,
    BORDER,
    BG_LIGHT,
    BG_DARK,
    SURFACE_LIGHT,
    SURFACE_DARK;

    fun localizedLabel(s: AppStrings): String {
        val bn = s === BanglaStrings
        return when (this) {
            ACCENT -> if (bn) "অ্যাকসেন্ট রঙ" else "Accent Color"
            SECONDARY -> if (bn) "সেকেন্ডারি রঙ" else "Secondary Color"
            BORDER -> if (bn) "বর্ডার রঙ" else "Border Color"
            BG_LIGHT -> if (bn) "লাইট ক্যানভাস" else "Light Canvas Bg"
            BG_DARK -> if (bn) "ডার্ক ক্যানভাস" else "Dark Canvas Bg"
            SURFACE_LIGHT -> if (bn) "লাইট কার্ড" else "Light Card Surface"
            SURFACE_DARK -> if (bn) "ডার্ক কার্ড" else "Dark Card Surface"
        }
    }
}

private enum class IconTabSection {
    ALL,
    EDITOR_TOOLS,
    APP_ICONS,
    UI_PACKS,
    LAUNCHER;

    fun localizedTitle(isBn: Boolean): String = when (this) {
        ALL -> if (isBn) "সব" else "All"
        EDITOR_TOOLS -> if (isBn) "টুলবার আইকন" else "Editor Toolbars"
        APP_ICONS -> if (isBn) "অ্যাপ আইকন" else "App UI Icons"
        UI_PACKS -> if (isBn) "আইকন প্যাক" else "UI Packs"
        LAUNCHER -> if (isBn) "লঞ্চার" else "Launcher"
    }
}

@Composable
private inline fun <reified T : Enum<T>> rememberSaveableEnum(initial: T): MutableState<T> {
    return rememberSaveable(
        stateSaver = Saver(
            save = { it.name },
            restore = { raw -> runCatching { enumValueOf<T>(raw) }.getOrDefault(initial) }
        )
    ) {
        mutableStateOf(initial)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeStoreScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val isBn = s === BanglaStrings
    val view = LocalView.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpec = LocalThemeCustomization.current

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusBanner()
        }
    }

    var activeTab by rememberSaveableEnum(ThemeStoreTab.THEMES)
    var previewContext by rememberSaveableEnum(PreviewContextMode.APP_AND_TOOLBARS)
    var iconTabSection by rememberSaveableEnum(IconTabSection.ALL)
    var isPreviewFixed by rememberSaveable { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveableEnum(SlateThemeCategory.ALL)
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    var showCustomStudioPanel by rememberSaveable { mutableStateOf(false) }
    var selectedIconSlot by rememberSaveableEnum(SlateIconSlot.HOME)
    var selectedToolSlot by rememberSaveableEnum(EditorToolbarIconSlot.HAND_PAN)
    var showCanvasBgColorPicker by rememberSaveable { mutableStateOf(false) }
    val undoStack = remember { mutableStateListOf<ThemeCustomizationSnapshot>() }

    fun recordUndoSnapshot() {
        val snap = ThemeCustomizationSnapshot.fromSettings(settings)
        if (undoStack.lastOrNull() != snap) {
            undoStack.add(snap)
            if (undoStack.size > 15) undoStack.removeAt(0)
        }
    }

    val currentIconOverrides = remember(settings.iconOverridesJson) {
        IconOverridesCodec.decode(settings.iconOverridesJson)
    }
    val currentToolIconOverrides = remember(settings.toolIconOverridesJson) {
        EditorToolOverridesCodec.decode(settings.toolIconOverridesJson)
    }

    // Custom Theme Studio state
    var studioName by rememberSaveable { mutableStateOf("My Pastel Studio") }
    var studioBadge by rememberSaveable { mutableStateOf("Custom Pack") }
    var studioAuthor by rememberSaveable { mutableStateOf("You") }
    var studioAccent by rememberSaveable { mutableIntStateOf(0xFF3E8E6E.toInt()) }
    var studioSecondary by rememberSaveable { mutableIntStateOf(0xFF4AAAD8.toInt()) }
    var studioBorderColor by rememberSaveable { mutableIntStateOf(0xFF3E8E6E.toInt()) }
    var studioBorderCustom by rememberSaveable { mutableStateOf(false) }
    var studioBgLight by rememberSaveable { mutableIntStateOf(0xFFF6F9F6.toInt()) }
    var studioBgDark by rememberSaveable { mutableIntStateOf(0xFF101512.toInt()) }
    var studioSurfLight by rememberSaveable { mutableIntStateOf(0xFFFFFFFF.toInt()) }
    var studioSurfDark by rememberSaveable { mutableIntStateOf(0xFF17201B.toInt()) }
    var studioTextLight by rememberSaveable { mutableIntStateOf(0xFF1A2820.toInt()) }
    var studioTextDark by rememberSaveable { mutableIntStateOf(0xFFEDF5F0.toInt()) }
    var studioLinearAngleDeg by rememberSaveable { mutableFloatStateOf(155f) }
    var studioLinearBg by rememberSaveable { mutableStateOf(true) }
    var syncLightDarkHarmony by rememberSaveable { mutableStateOf(true) }
    var editingCustomId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeColorSlot by remember { mutableStateOf<StudioColorSlot?>(null) }

    fun loadBundleIntoStudio(bundle: SlateCustomThemeBundle) {
        recordUndoSnapshot()
        editingCustomId = bundle.id
        studioName = bundle.name
        studioBadge = bundle.badge
        studioAuthor = bundle.author
        studioAccent = bundle.accentColor
        studioSecondary = bundle.secondaryColor
        studioBorderColor = bundle.borderColor
        studioBorderCustom = true
        studioBgLight = bundle.bgBaseLight
        studioBgDark = bundle.bgBaseDark
        studioSurfLight = bundle.surfaceLight
        studioSurfDark = bundle.surfaceDark
        studioTextLight = bundle.textLight
        studioTextDark = bundle.textDark
        studioLinearAngleDeg = bundle.linearAngleDeg
        studioLinearBg = bundle.isLinearBg
        viewModel.applyCustomThemeBundle(bundle)
        activeTab = ThemeStoreTab.THEMES
        showCustomStudioPanel = true
    }

    fun resetStudioEditingMetadata() {
        editingCustomId = null
        studioAuthor = "You"
        studioBorderCustom = false
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.importWallpaperFromUri(it) }
    }
    val importThemeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importThemeBundleFromUri(it) }
    }
    var pendingExportBundle by remember { mutableStateOf<SlateCustomThemeBundle?>(null) }
    val exportThemeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val b = pendingExportBundle
        if (uri != null && b != null) {
            viewModel.exportThemeBundleToUri(uri, b)
        }
        pendingExportBundle = null
    }

    val allThemes = remember(settings.customThemesJson) {
        SettingsRepository.resolveAllSlateThemes(settings)
    }
    val customBundles = remember(settings.customThemesJson) {
        SlateCustomThemeBundle.decodeList(settings.customThemesJson)
    }
    val filteredThemes = remember(allThemes, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allThemes.filter { t ->
            val catOk = selectedCategory == SlateThemeCategory.ALL || t.category == selectedCategory
            val qOk = q.isEmpty() || t.name.lowercase().contains(q) || t.badge.lowercase().contains(q)
            catOk && qOk
        }
    }

    fun buildStudioDraftBundle(stableId: String = editingCustomId ?: "studio-preview"): SlateCustomThemeBundle {
        return SlateCustomThemeBundle(
            id = stableId,
            name = studioName.trim().ifBlank { "My SLATE Theme" },
            badge = studioBadge.trim().ifBlank { "Custom Studio" },
            author = studioAuthor.ifBlank { "You" },
            bgBaseLight = studioBgLight,
            bgBaseDark = studioBgDark,
            glow1 = studioAccent,
            glow2 = studioSecondary,
            surfaceLight = studioSurfLight,
            surfaceDark = studioSurfDark,
            borderColor = if (studioBorderCustom) studioBorderColor else studioAccent,
            accentColor = studioAccent,
            secondaryColor = studioSecondary,
            textLight = studioTextLight,
            textDark = studioTextDark,
            isLinearBg = studioLinearBg,
            linearAngleDeg = studioLinearAngleDeg,
            cardRadiusDp = settings.cardRadiusDp,
            btnRadiusDp = settings.btnRadiusDp,
            dockRadiusDp = settings.dockRadiusDp,
            iconPack = settings.iconPack,
            toolIconStyle = settings.toolIconStyle,
            uiFont = settings.uiFont,
            surfaceStyle = settings.surfaceStyle,
            bgPattern = settings.bgPattern,
            dockStyle = settings.dockStyle,
            buttonStyle = settings.buttonStyle,
            borderStyle = settings.borderStyle,
            iconFrameShape = settings.iconFrameShape,
            folderStyle = settings.folderStyle,
            blurIntensity = settings.blurIntensity,
            borderWidthScale = settings.borderWidthScale,
            iconOverrides = IconOverridesCodec.decodeRawStringMap(settings.iconOverridesJson),
            toolSelectionRing = settings.toolSelectionRing,
            toolIconOverrides = EditorToolOverridesCodec.decodeRawStringMap(settings.toolIconOverridesJson)
        )
    }

    val previewSlateTheme = if (showCustomStudioPanel && activeTab == ThemeStoreTab.THEMES) {
        val draftPreset = buildStudioDraftBundle().toSlateThemePreset()
        resolveSlateTheme(
            preset = draftPreset,
            isDark = slateTheme.isDark,
            highContrast = settings.highContrast,
            surfaceStyle = settings.surfaceStyle,
            glassOpacity = settings.glassOpacity
        )
    } else {
        slateTheme
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        contentColor = slateTheme.text,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { SlateNavigationBarScrim() },
        modifier = Modifier
            .fillMaxSize()
            .slateThemeBackground(),
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                s.themeStoreTitle,
                                color = slateTheme.text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${slateTheme.preset.name} • ${settings.buttonStyle.localizedLabel(s)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = slateTheme.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            onBack()
                        }) {
                            ThemedIcon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = slateTheme.text
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            showResetConfirm = true
                        }) {
                            ThemedIcon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = s.themeResetTitle,
                                tint = slateTheme.text
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = slateTheme.dockBg,
                        scrolledContainerColor = slateTheme.solidDockBg
                    )
                )
                TabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = slateTheme.dockBg,
                    contentColor = slateTheme.accent
                ) {
                    ThemeStoreTab.entries.forEach { tab ->
                        Tab(
                            selected = activeTab == tab,
                            onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                activeTab = tab
                                previewContext = tab.defaultPreviewContext()
                            },
                            text = {
                                Text(
                                    text = tab.localizedTitle(s),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("theme_store_tab_${tab.name}")
                        )
                    }
                }
                HorizontalDivider(color = slateTheme.border)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            CompositionLocalProvider(LocalSlateTheme provides previewSlateTheme) {
                StickyContextAwareLivePreview(
                    s = s,
                    settings = settings,
                    previewContext = previewContext,
                    selectedToolSlot = selectedToolSlot,
                    isFixed = isPreviewFixed,
                    canUndo = undoStack.isNotEmpty(),
                    onSelectPreviewContext = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        previewContext = it
                    },
                    onSelectToolInPreview = { slot ->
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        selectedToolSlot = slot
                        if (activeTab != ThemeStoreTab.ICONS) {
                            activeTab = ThemeStoreTab.ICONS
                            iconTabSection = IconTabSection.EDITOR_TOOLS
                        }
                    },
                    onToggleFixed = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        isPreviewFixed = !isPreviewFixed
                    },
                    onUndo = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        if (undoStack.isNotEmpty()) {
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            viewModel.applyThemeSnapshot(prev)
                        }
                    },
                    onModeChange = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        recordUndoSnapshot()
                        viewModel.setThemeMode(it)
                    },
                    onToggleMaterialYou = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        recordUndoSnapshot()
                        viewModel.setDynamicMaterialYou(it)
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (settings.highContrast) {
                    item {
                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = slateTheme.accent
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ThemedIcon(
                                    imageVector = AppIcons.Warning,
                                    contentDescription = null,
                                    tint = slateTheme.accent,
                                    selected = true,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = s.themeHighContrastWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = slateTheme.text,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        recordUndoSnapshot()
                                        viewModel.setHighContrast(false)
                                    },
                                    border = BorderStroke(1.dp, slateTheme.accent)
                                ) {
                                    Text(s.themeHighContrastTurnOff, color = slateTheme.accent, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                when (activeTab) {
                    ThemeStoreTab.THEMES -> {
                        // Search, Categories & Custom Studio Toggle
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isBn) "রংধনু-প্যাস্টেল থিম (${filteredThemes.size})" else "Minimalist Rainbow Themes (${filteredThemes.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = slateTheme.accent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilledTonalButton(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                showCustomStudioPanel = !showCustomStudioPanel
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            ThemedIcon(AppIcons.Tune, null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (showCustomStudioPanel) s.close else s.themeTabStudio,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        placeholder = { Text(s.themeSearchPlaceholder) },
                                        leadingIcon = {
                                            ThemedIcon(Icons.Default.Search, contentDescription = null, tint = slateTheme.muted)
                                        },
                                        trailingIcon = {
                                            if (searchQuery.isNotEmpty()) {
                                                IconButton(onClick = { searchQuery = "" }) {
                                                    ThemedIcon(Icons.Default.Close, contentDescription = "Clear", tint = slateTheme.muted)
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val allLabel = if (isBn) "সব (${toBanglaDigits(allThemes.size)})" else "All (${allThemes.size})"
                                        listOf(
                                            SlateThemeCategory.ALL to allLabel,
                                            SlateThemeCategory.MINIMAL to s.themeCatMinimal,
                                            SlateThemeCategory.PAPER to s.themeCatPaper,
                                            SlateThemeCategory.AURORA to s.themeCatAurora,
                                            SlateThemeCategory.SOLAR to s.themeCatSolar,
                                            SlateThemeCategory.CYBER to s.themeCatCyber,
                                            SlateThemeCategory.NEBULA to s.themeCatNebula,
                                            SlateThemeCategory.CUSTOM to s.themeCatMyStudio(customBundles.size)
                                        ).forEach { (cat, label) ->
                                            val active = selectedCategory == cat
                                            val chipShape = resolveUiShape(settings.buttonShape, designSpec.pillRadiusDp)
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    selectedCategory = cat
                                                },
                                                shape = chipShape,
                                                color = if (active) slateTheme.accent else slateTheme.surface2,
                                                border = BorderStroke(1.dp, if (active) slateTheme.accent else slateTheme.border)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (active) slateTheme.accentFg else slateTheme.text,
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Expandable Custom Theme Studio & .slatetheme Import/Export
                        if (showCustomStudioPanel) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                if (editingCustomId != null) s.themeStudioEditTitle else s.themeStudioTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = slateTheme.accent,
                                                fontWeight = FontWeight.Bold
                                            )
                                            OutlinedButton(onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                importThemeLauncher.launch(arrayOf("*/*"))
                                            }) {
                                                ThemedIcon(AppIcons.FileOpen, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(s.themeStudioImportBtn)
                                            }
                                        }
                                        OutlinedTextField(
                                            value = studioName,
                                            onValueChange = { studioName = it.take(40) },
                                            label = { Text(s.themeStudioNameLabel) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = studioBadge,
                                            onValueChange = { studioBadge = it.take(32) },
                                            label = { Text(s.themeStudioBadgeLabel) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(s.themeSyncHarmonyLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text(s.themeSyncHarmonyDesc, style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
                                            }
                                            Switch(checked = syncLightDarkHarmony, onCheckedChange = { syncLightDarkHarmony = it })
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StudioColorPill(StudioColorSlot.ACCENT.localizedLabel(s), studioAccent) {
                                                activeColorSlot = StudioColorSlot.ACCENT
                                            }
                                            StudioColorPill(StudioColorSlot.SECONDARY.localizedLabel(s), studioSecondary) {
                                                activeColorSlot = StudioColorSlot.SECONDARY
                                            }
                                            StudioColorPill(StudioColorSlot.BORDER.localizedLabel(s), if (studioBorderCustom) studioBorderColor else studioAccent) {
                                                activeColorSlot = StudioColorSlot.BORDER
                                            }
                                            StudioColorPill(StudioColorSlot.BG_LIGHT.localizedLabel(s), studioBgLight) {
                                                activeColorSlot = StudioColorSlot.BG_LIGHT
                                            }
                                            StudioColorPill(StudioColorSlot.BG_DARK.localizedLabel(s), studioBgDark) {
                                                activeColorSlot = StudioColorSlot.BG_DARK
                                            }
                                            StudioColorPill(StudioColorSlot.SURFACE_LIGHT.localizedLabel(s), studioSurfLight) {
                                                activeColorSlot = StudioColorSlot.SURFACE_LIGHT
                                            }
                                            StudioColorPill(StudioColorSlot.SURFACE_DARK.localizedLabel(s), studioSurfDark) {
                                                activeColorSlot = StudioColorSlot.SURFACE_DARK
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(s.themeStudioLinearBg, style = MaterialTheme.typography.bodyMedium)
                                            Switch(checked = studioLinearBg, onCheckedChange = { studioLinearBg = it })
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    val saveId = editingCustomId ?: "custom-${System.currentTimeMillis()}"
                                                    val bundle = buildStudioDraftBundle(stableId = saveId)
                                                    viewModel.saveCustomThemeBundle(bundle, applyNow = true)
                                                    resetStudioEditingMetadata()
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                ThemedIcon(AppIcons.Save, null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (editingCustomId != null) s.themeStudioUpdateApply else s.themeStudioSaveApply)
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    val exportId = editingCustomId ?: "custom-${System.currentTimeMillis()}"
                                                    val bundle = buildStudioDraftBundle(stableId = exportId)
                                                    pendingExportBundle = bundle
                                                    exportThemeLauncher.launch(SlateCustomThemeBundle.sanitizeFileName(bundle.name))
                                                }
                                            ) {
                                                ThemedIcon(AppIcons.Share, null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(s.themeStudioExport)
                                            }
                                        }
                                        if (editingCustomId != null) {
                                            TextButton(onClick = { resetStudioEditingMetadata() }) {
                                                Text(s.themeStudioCancelEdit)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2-Column 14 Rainbow-Spectrum Theme Cards
                        if (filteredThemes.isEmpty()) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(s.themeNoMatch, style = MaterialTheme.typography.titleSmall)
                                        OutlinedButton(onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            showCustomStudioPanel = true
                                        }) {
                                            Text(s.themeCreateInStudio)
                                        }
                                    }
                                }
                            }
                        } else {
                            val pairs = filteredThemes.chunked(2)
                            items(pairs.size, key = { idx -> pairs[idx].joinToString("_") { it.id } }) { pairIdx ->
                                val pair = pairs[pairIdx]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { preset ->
                                        val customBundle = customBundles.find { it.id == preset.id }
                                        val pack = remember(preset.id, customBundle) {
                                            if (customBundle != null) {
                                                SlateStorePack(
                                                    themeId = customBundle.id,
                                                    author = customBundle.author,
                                                    tagline = "${customBundle.iconPack.localizedLabel(s)} • ${customBundle.uiFont.localizedLabel(s)}",
                                                    iconPack = customBundle.iconPack,
                                                    toolIconStyle = customBundle.toolIconStyle,
                                                    uiFont = customBundle.uiFont,
                                                    surfaceStyle = customBundle.surfaceStyle,
                                                    bgPattern = customBundle.bgPattern,
                                                    dockStyle = customBundle.dockStyle
                                                )
                                            } else {
                                                ThemeStoreCatalog.packFor(preset)
                                            }
                                        }
                                        RainbowThemeGridCard(
                                            s = s,
                                            preset = preset,
                                            pack = pack,
                                            isDarkPreview = slateTheme.isDark,
                                            isSelected = settings.selectedPaletteId == preset.id,
                                            isCustom = customBundle != null,
                                            onSelectColors = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                recordUndoSnapshot()
                                                viewModel.selectSlateTheme(preset.id)
                                            },
                                            onApplyFullPack = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                recordUndoSnapshot()
                                                viewModel.applyThemeStorePack(pack)
                                            },
                                            onEditCustom = customBundle?.let { bundle ->
                                                {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    loadBundleIntoStudio(bundle)
                                                }
                                            },
                                            onDeleteCustom = customBundle?.let { bundle ->
                                                {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    viewModel.deleteCustomThemeBundle(bundle.id)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }

                        // Curated Pro Look Combos
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            s.themeProCombosTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = slateTheme.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            s.themeProCombosDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = slateTheme.muted
                                        )
                                    }
                                    ThemeStoreCatalog.proLookCombos.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { combo ->
                                                val comboPreset = remember(combo.themeId, allThemes) {
                                                    allThemes.find { it.id == combo.themeId } ?: allThemes.first()
                                                }
                                                val comboPalette = if (slateTheme.isDark) comboPreset.dark else comboPreset.light
                                                val isComboActive = settings.selectedPaletteId == combo.themeId &&
                                                    settings.buttonStyle == combo.buttonStyle &&
                                                    settings.borderStyle == combo.borderStyle &&
                                                    settings.folderStyle == combo.folderStyle &&
                                                    settings.toolSelectionRing == combo.toolSelectionRing
                                                val cShape = resolveUiShape(settings.buttonShape, designSpec.smallRadiusDp)
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        recordUndoSnapshot()
                                                        viewModel.applyProLookCombo(combo)
                                                    },
                                                    shape = cShape,
                                                    color = Color.Transparent,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .slateStyledSurface(
                                                            shape = cShape,
                                                            baseColor = if (isComboActive) slateTheme.dockActiveBg else slateTheme.surface2,
                                                            accentColor = Color(comboPalette.accent)
                                                        )
                                                        .border(
                                                            width = if (isComboActive) 2.dp else 1.dp,
                                                            color = if (isComboActive) Color(comboPalette.accent) else slateTheme.border,
                                                            shape = cShape
                                                        )
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                Box(Modifier.size(11.dp).clip(CircleShape).background(Color(comboPalette.accent)))
                                                                Box(Modifier.size(11.dp).clip(CircleShape).background(Color(comboPalette.secondary)))
                                                                Box(Modifier.size(11.dp).clip(CircleShape).background(Color(comboPalette.bgBase)).border(1.dp, slateTheme.border, CircleShape))
                                                            }
                                                            Surface(
                                                                color = Color(comboPalette.accent).copy(alpha = 0.16f),
                                                                shape = RoundedCornerShape(999.dp)
                                                            ) {
                                                                Text(
                                                                    text = if (isComboActive) "✓" else s.themeApplyComboBtn,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color(comboPalette.accent),
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = combo.localizedTitle(s),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = slateTheme.text,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = combo.localizedSubtitle(s),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = slateTheme.muted,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ThemeStoreTab.ANIMATIONS -> {
                        val staticPatterns = SlateBgPattern.entries.filter { !it.isDynamic }
                        val dynamicPatterns = SlateBgPattern.entries.filter { it.isDynamic }

                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        s.themeAnimStaticTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = slateTheme.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        s.themeAnimStaticDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = slateTheme.muted
                                    )
                                    staticPatterns.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { pat ->
                                                AnimationPatternCard(
                                                    s = s,
                                                    pattern = pat,
                                                    selected = settings.bgPattern == pat,
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        recordUndoSnapshot()
                                                        viewModel.setBgPattern(pat)
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        s.themeAnimDynamicTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = slateTheme.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        s.themeAnimDynamicDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = slateTheme.muted
                                    )
                                    dynamicPatterns.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { pat ->
                                                AnimationPatternCard(
                                                    s = s,
                                                    pattern = pat,
                                                    selected = settings.bgPattern == pat,
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        recordUndoSnapshot()
                                                        viewModel.setBgPattern(pat)
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Wallpaper Picker & 1-Tap Extract Palette
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        s.themeWallpaperSectionTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = slateTheme.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                wallpaperPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            ThemedIcon(AppIcons.Image, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (settings.customWallpaperPath != null) s.themeChangeWallpaper else s.themePickWallpaper)
                                        }
                                        if (settings.customWallpaperPath != null) {
                                            OutlinedButton(onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                viewModel.clearCustomWallpaper()
                                            }) {
                                                Text(s.themeRemoveWallpaper)
                                            }
                                        }
                                    }
                                    if (settings.customWallpaperPath != null) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(s.themeWallpaperDimLabel, style = MaterialTheme.typography.labelMedium)
                                            Text("${(settings.wallpaperDimAlpha * 100).roundToInt()}%", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                        }
                                        Slider(
                                            value = settings.wallpaperDimAlpha,
                                            onValueChange = { viewModel.setWallpaperDimAlpha(it) },
                                            valueRange = 0.15f..0.85f
                                        )
                                        val extractedPalette by produceState<ThemeWallpaperHelper.WallpaperPaletteExtraction?>(
                                            initialValue = null,
                                            key1 = settings.customWallpaperPath
                                        ) {
                                            value = withContext(Dispatchers.IO) {
                                                ThemeWallpaperHelper.extractPaletteColors(settings.customWallpaperPath)
                                            }
                                        }
                                        extractedPalette?.let { palette ->
                                            HorizontalDivider(color = slateTheme.border.copy(alpha = 0.4f))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                palette.swatches.take(6).forEach { colArgb ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(colArgb))
                                                            .border(1.dp, slateTheme.border, CircleShape)
                                                    )
                                                }
                                                Spacer(Modifier.weight(1f))
                                                FilledTonalButton(onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    viewModel.applyWallpaperExtractedColors(palette)
                                                }) {
                                                    Text(
                                                        text = s.themeExtractWallpaperColors,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ThemeStoreTab.ICONS -> {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconTabSection.entries.forEach { sec ->
                                    val active = iconTabSection == sec
                                    Surface(
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            iconTabSection = sec
                                        },
                                        shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                        color = if (active) slateTheme.accent else slateTheme.surface2,
                                        border = BorderStroke(1.dp, if (active) slateTheme.accent else slateTheme.border)
                                    ) {
                                        Text(
                                            text = sec.localizedTitle(isBn),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) slateTheme.accentFg else slateTheme.text,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 1. Serial Editor Toolbar + Sub-Tool Icon Studio (matches live editor toolbar order!)
                        if (iconTabSection == IconTabSection.ALL || iconTabSection == IconTabSection.EDITOR_TOOLS) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    s.themeEditorToolIconsTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = slateTheme.accent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    s.themeSerialToolsHint,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = slateTheme.muted
                                                )
                                            }
                                            if (currentToolIconOverrides.isNotEmpty()) {
                                                TextButton(onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    viewModel.resetAllEditorToolIcons()
                                                }) {
                                                    Text(s.themeResetToolIconsBtn, maxLines = 1)
                                                }
                                            }
                                        }

                                        // Horizontal Serial Strip of all 28 Editor Toolbar & Sub-Tool slots
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            EditorToolbarIconSlot.entries.forEach { tSlot ->
                                                val isSlotSelected = selectedToolSlot == tSlot
                                                val hasOverride = currentToolIconOverrides[tSlot] != null
                                                val samples = remember(tSlot) { EditorToolSampleCatalog.samplesFor(tSlot) }
                                                val activeSample = currentToolIconOverrides[tSlot] ?: tSlot.defaultSampleId
                                                val previewKind = samples.first().previewKind
                                                val isSub = tSlot.parentSlotName != null
                                                val slotShape = resolveUiShape(settings.buttonShape, designSpec.smallRadiusDp)
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        selectedToolSlot = tSlot
                                                    },
                                                    shape = slotShape,
                                                    color = Color.Transparent,
                                                    modifier = Modifier
                                                        .slateStyledSurface(
                                                            shape = slotShape,
                                                            baseColor = if (isSlotSelected) slateTheme.dockActiveBg else slateTheme.surface2,
                                                            accentColor = slateTheme.accent
                                                        )
                                                        .slateBorderEffect(
                                                            cornerRadiusDp = designSpec.smallRadiusDp,
                                                            borderColor = if (isSlotSelected) slateTheme.accent else slateTheme.border,
                                                            glowColor = slateTheme.accent,
                                                            isHighlighted = isSlotSelected
                                                        )
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = if (isSub) 8.dp else 10.dp, vertical = 7.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Box {
                                                            SlateToolSvgIcon(
                                                                kind = previewKind,
                                                                isSelected = isSlotSelected,
                                                                sampleIdOverride = activeSample,
                                                                modifier = Modifier.size(if (isSub) 22.dp else 26.dp)
                                                            )
                                                            if (hasOverride) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .align(Alignment.TopEnd)
                                                                        .size(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(slateTheme.secondary)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = tSlot.localizedLabel(s),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            fontWeight = if (isSlotSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSlotSelected) slateTheme.accent else slateTheme.text,
                                                            maxLines = 1
                                                        )
                                                        if (isSub) {
                                                            Text(
                                                                text = "SUB",
                                                                fontSize = 8.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = slateTheme.secondary,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                        val toolSamples = remember(selectedToolSlot) {
                                            EditorToolSampleCatalog.samplesFor(selectedToolSlot)
                                        }
                                        val activeToolSampleId = currentToolIconOverrides[selectedToolSlot] ?: selectedToolSlot.defaultSampleId
                                        Text(
                                            text = "${selectedToolSlot.localizedLabel(s)} • ${toolSamples.size} ${if (isBn) "টি রঙিন স্যাম্পল" else "Multi-Color Samples"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = slateTheme.text
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            toolSamples.forEach { sample ->
                                                val isSampleSelected = activeToolSampleId == sample.id
                                                val cardShape = resolveUiShape(settings.buttonShape, designSpec.smallRadiusDp)
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        viewModel.setEditorToolIconSample(selectedToolSlot, sample.id)
                                                    },
                                                    shape = cardShape,
                                                    color = Color.Transparent,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .slateStyledSurface(
                                                            shape = cardShape,
                                                            baseColor = if (isSampleSelected) slateTheme.dockActiveBg else slateTheme.surface2,
                                                            accentColor = slateTheme.accent
                                                        )
                                                        .slateBorderEffect(
                                                            cornerRadiusDp = designSpec.smallRadiusDp,
                                                            borderColor = if (isSampleSelected) slateTheme.accent else slateTheme.border,
                                                            glowColor = slateTheme.accent,
                                                            isHighlighted = isSampleSelected
                                                        )
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        SlateToolSvgIcon(
                                                            kind = sample.previewKind,
                                                            isSelected = isSampleSelected,
                                                            sampleIdOverride = sample.id,
                                                            modifier = Modifier.size(32.dp)
                                                        )
                                                        Text(
                                                            text = sample.localizedName(isBn),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            fontWeight = if (isSampleSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSampleSelected) slateTheme.accent else slateTheme.text,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Active Sub-Tool Selector (Box/Lasso/Stroke, 7 Pen Nibs, Highlighter, Eraser)
                            item {
                                EditorSubToolsShowcaseCard(
                                    s = s,
                                    settings = settings,
                                    onSelectSelectionMode = { mode ->
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        viewModel.setSelectionMode(mode)
                                    },
                                    onSelectPenStyle = { pStyle ->
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        viewModel.setPenStyle(pStyle)
                                    },
                                    onSelectHighlighterMode = { hlMode ->
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        viewModel.setHighlighterMode(hlMode)
                                    },
                                    onSelectEraserPixel = { isPixel ->
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        viewModel.setEraserIsPixel(isPixel)
                                    }
                                )
                            }

                            // Global Canvas Tool Style & Selection Ring
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            s.themeToolIconsTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = slateTheme.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        SlateToolIconStyle.entries.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                pair.forEach { style ->
                                                    val sel = settings.toolIconStyle == style
                                                    Surface(
                                                        onClick = {
                                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                            viewModel.setToolIconStyle(style)
                                                        },
                                                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                        color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            CompositionLocalProvider(
                                                                LocalThemeCustomization provides customSpec.copy(toolIconStyle = style)
                                                            ) {
                                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                    SlateToolSvgIcon(SlateToolIconKind.PEN_FOUNTAIN, Modifier.size(24.dp), isSelected = true)
                                                                    SlateToolSvgIcon(SlateToolIconKind.HIGHLIGHTER, Modifier.size(24.dp), dynamicColor = Color(0xFFFACC15))
                                                                    SlateToolSvgIcon(SlateToolIconKind.ERASER_STROKE, Modifier.size(24.dp))
                                                                }
                                                            }
                                                            Text(style.localizedLabel(s), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = if (sel) slateTheme.accent else slateTheme.text)
                                                            Text(style.localizedSubtitle(s), style = MaterialTheme.typography.labelSmall, color = slateTheme.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                                            }
                                        }

                                        HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                        Text(
                                            s.themeToolRingLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = slateTheme.accent
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            SlateToolSelectionRing.entries.forEach { ring ->
                                                val sel = settings.toolSelectionRing == ring
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        recordUndoSnapshot()
                                                        viewModel.setToolSelectionRing(ring)
                                                    },
                                                    shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                    color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        ToolRingMiniPreviewBadge(ring = ring)
                                                        Text(ring.localizedLabel(s), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2. App UI Individual Multi-Color Adaptive Icon Studio (20 Slots)
                        if (iconTabSection == IconTabSection.ALL || iconTabSection == IconTabSection.APP_ICONS) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    s.themeIndividualIconsTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = slateTheme.accent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    s.themeIndividualIconsDesc,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = slateTheme.muted
                                                )
                                            }
                                            if (currentIconOverrides.isNotEmpty()) {
                                                TextButton(onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    viewModel.resetAllCustomIcons()
                                                }) {
                                                    Text(s.themeResetIconsBtn, maxLines = 1)
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SlateIconSlot.entries.forEach { slot ->
                                                val isSlotSelected = selectedIconSlot == slot
                                                val hasOverride = currentIconOverrides[slot] != null
                                                val samples = remember(slot) { IconSampleCatalog.samplesFor(slot) }
                                                val fallbackVec = samples.first().vector
                                                val slotShape = resolveUiShape(settings.buttonShape, designSpec.smallRadiusDp)
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        selectedIconSlot = slot
                                                    },
                                                    shape = slotShape,
                                                    color = Color.Transparent,
                                                    modifier = Modifier
                                                        .slateStyledSurface(
                                                            shape = slotShape,
                                                            baseColor = if (isSlotSelected) slateTheme.dockActiveBg else slateTheme.surface2,
                                                            accentColor = slateTheme.accent
                                                        )
                                                        .slateBorderEffect(
                                                            cornerRadiusDp = designSpec.smallRadiusDp,
                                                            borderColor = if (isSlotSelected) slateTheme.accent else slateTheme.border,
                                                            glowColor = slateTheme.accent,
                                                            isHighlighted = isSlotSelected
                                                        )
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        ThemedIcon(
                                                            imageVector = fallbackVec,
                                                            contentDescription = slot.labelEn,
                                                            tint = if (isSlotSelected) slateTheme.accent else slateTheme.text,
                                                            selected = isSlotSelected,
                                                            slot = slot,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = if (isBn) slot.labelBn else slot.labelEn,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (isSlotSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSlotSelected) slateTheme.accent else slateTheme.text,
                                                            maxLines = 1
                                                        )
                                                        if (hasOverride) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(6.dp)
                                                                    .clip(CircleShape)
                                                                    .background(slateTheme.secondary)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                        val slotSamples = remember(selectedIconSlot) {
                                            IconSampleCatalog.samplesFor(selectedIconSlot)
                                        }
                                        val activeSampleId = currentIconOverrides[selectedIconSlot] ?: selectedIconSlot.defaultSampleId
                                        Text(
                                            text = "${selectedIconSlot.localizedLabel(s)} • ${slotSamples.size} ${if (isBn) "টি মাল্টি-কালার ডিজাইন" else "Multi-Color Designs"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = slateTheme.text
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            slotSamples.forEach { sample ->
                                                val isSampleSelected = activeSampleId == sample.id
                                                val cardShape = resolveUiShape(settings.buttonShape, designSpec.smallRadiusDp)
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        viewModel.setIconSlotSample(selectedIconSlot, sample.id)
                                                    },
                                                    shape = cardShape,
                                                    color = Color.Transparent,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .slateStyledSurface(
                                                            shape = cardShape,
                                                            baseColor = if (isSampleSelected) slateTheme.dockActiveBg else slateTheme.surface2,
                                                            accentColor = slateTheme.accent
                                                        )
                                                        .slateBorderEffect(
                                                            cornerRadiusDp = designSpec.smallRadiusDp,
                                                            borderColor = if (isSampleSelected) slateTheme.accent else slateTheme.border,
                                                            glowColor = slateTheme.accent,
                                                            isHighlighted = isSampleSelected
                                                        )
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        CompositionLocalProvider(
                                                            LocalThemeCustomization provides customSpec.copy(
                                                                iconOverrides = customSpec.iconOverrides + (selectedIconSlot to sample.id)
                                                            )
                                                        ) {
                                                            ThemedIcon(
                                                                imageVector = sample.vector,
                                                                contentDescription = sample.nameEn,
                                                                tint = if (isSampleSelected) slateTheme.accent else slateTheme.text,
                                                                selected = isSampleSelected,
                                                                slot = selectedIconSlot,
                                                                modifier = Modifier.size(30.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = sample.localizedName(isBn),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            fontWeight = if (isSampleSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSampleSelected) slateTheme.accent else slateTheme.text,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. UI Icon Packs
                        if (iconTabSection == IconTabSection.ALL || iconTabSection == IconTabSection.UI_PACKS) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            s.themeUiIconPacksTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = slateTheme.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            s.themeUiIconPacksDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = slateTheme.muted
                                        )
                                        SlateIconPack.entries.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                pair.forEach { pack ->
                                                    val sel = settings.iconPack == pack
                                                    Surface(
                                                        onClick = {
                                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                            viewModel.setIconPack(pack)
                                                        },
                                                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                        color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            CompositionLocalProvider(
                                                                LocalThemeCustomization provides customSpec.copy(iconPack = pack)
                                                            ) {
                                                                Row(
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    ThemedIcon(AppIcons.NavHomeOutline, null, selected = true, slot = SlateIconSlot.HOME, modifier = Modifier.size(22.dp))
                                                                    ThemedIcon(AppIcons.Folder, null, selected = false, slot = SlateIconSlot.FOLDER, modifier = Modifier.size(22.dp))
                                                                    ThemedIcon(AppIcons.NavStarOutline, null, selected = false, slot = SlateIconSlot.FAVORITES, modifier = Modifier.size(22.dp))
                                                                    ThemedIcon(AppIcons.SettingsSliders, null, selected = false, slot = SlateIconSlot.SETTINGS, modifier = Modifier.size(22.dp))
                                                                }
                                                            }
                                                            Text(pack.localizedLabel(s), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = if (sel) slateTheme.accent else slateTheme.text)
                                                            Text(pack.localizedSubtitle(s), style = MaterialTheme.typography.labelSmall, color = slateTheme.muted, maxLines = 2)
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Home Screen Launcher Icon Switcher
                        if (iconTabSection == IconTabSection.ALL || iconTabSection == IconTabSection.LAUNCHER) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            s.themeLauncherIconTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = slateTheme.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            s.themeLauncherIconDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = slateTheme.muted
                                        )
                                        SlateLauncherIconStyle.entries.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                pair.forEach { launcherStyle ->
                                                    val sel = settings.launcherIconStyle == launcherStyle
                                                    val vectorPreviewRes = when (launcherStyle) {
                                                        SlateLauncherIconStyle.DEFAULT_SLATE -> null
                                                        SlateLauncherIconStyle.DARK_OBSIDIAN -> R.drawable.ic_launcher_obsidian
                                                        SlateLauncherIconStyle.NEON_CYBER -> R.drawable.ic_launcher_neon
                                                        SlateLauncherIconStyle.MINIMAL_WHITE -> R.drawable.ic_launcher_minimal
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                            viewModel.setLauncherIconStyle(launcherStyle)
                                                        },
                                                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                        color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(42.dp)
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .then(
                                                                        if (vectorPreviewRes == null) {
                                                                            Modifier.background(Color(0xFF1F2A2C))
                                                                        } else {
                                                                            Modifier
                                                                        }
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (vectorPreviewRes == null) {
                                                                    Image(
                                                                        painter = painterResource(R.drawable.ic_notepdf_foreground),
                                                                        contentDescription = launcherStyle.localizedLabel(s),
                                                                        modifier = Modifier.fillMaxSize(0.88f)
                                                                    )
                                                                } else {
                                                                    Image(
                                                                        painter = painterResource(vectorPreviewRes),
                                                                        contentDescription = launcherStyle.localizedLabel(s),
                                                                        modifier = Modifier
                                                                            .fillMaxSize()
                                                                            .graphicsLayer(scaleX = 1.24f, scaleY = 1.24f)
                                                                    )
                                                                }
                                                            }
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    launcherStyle.localizedLabel(s),
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (sel) slateTheme.accent else slateTheme.text,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    launcherStyle.localizedSubtitle(s),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = slateTheme.muted,
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ThemeStoreTab.BUTTONS -> {
                        // 1. 8 Surface & Button Styles
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        s.themeButtonStudioTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = slateTheme.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    SlateButtonStyle.entries.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { bStyle ->
                                                val sel = settings.buttonStyle == bStyle
                                                val previewShape = resolveUiShape(settings.buttonShape, designSpec.smallRadiusDp)
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        recordUndoSnapshot()
                                                        viewModel.setButtonStyle(bStyle)
                                                    },
                                                    shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                    color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        CompositionLocalProvider(
                                                            LocalThemeCustomization provides customSpec.copy(buttonStyle = bStyle)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(30.dp)
                                                                    .slateStyledSurface(
                                                                        shape = previewShape,
                                                                        baseColor = slateTheme.surface,
                                                                        accentColor = slateTheme.accent,
                                                                        isAccentFilled = true
                                                                    )
                                                                    .slateBorderEffect(
                                                                        cornerRadiusDp = designSpec.smallRadiusDp,
                                                                        borderColor = slateTheme.border,
                                                                        glowColor = slateTheme.accent,
                                                                        isHighlighted = true,
                                                                        buttonShape = settings.buttonShape
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                val lblCol = if (bStyle == SlateButtonStyle.OUTLINE_GHOST) {
                                                                    slateTheme.accent
                                                                } else {
                                                                    slateTheme.accentFg
                                                                }
                                                                Text(
                                                                    text = bStyle.localizedLabel(s),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = lblCol,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            bStyle.localizedSubtitle(s),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = slateTheme.muted,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // 2. 6 Button Shape Geometries
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        s.themeButtonShapeTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = slateTheme.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    SlateButtonShape.entries.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { bShape ->
                                                val sel = settings.buttonShape == bShape
                                                val shapeObj = resolveUiShape(bShape, designSpec.smallRadiusDp)
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        recordUndoSnapshot()
                                                        viewModel.setButtonShape(bShape)
                                                    },
                                                    shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                    color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        CompositionLocalProvider(
                                                            LocalThemeCustomization provides customSpec.copy(buttonShape = bShape)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(28.dp)
                                                                    .slateStyledSurface(
                                                                        shape = shapeObj,
                                                                        baseColor = slateTheme.surface,
                                                                        accentColor = slateTheme.accent,
                                                                        isAccentFilled = false
                                                                    )
                                                                    .slateBorderEffect(
                                                                        cornerRadiusDp = designSpec.smallRadiusDp,
                                                                        borderColor = slateTheme.accent,
                                                                        glowColor = slateTheme.accent,
                                                                        isHighlighted = true,
                                                                        buttonShape = bShape
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Text(
                                                                    text = bShape.localizedLabel(s),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = slateTheme.text,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            bShape.localizedSubtitle(s),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = slateTheme.muted,
                                                            maxLines = 2
                                                        )
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // 3. 5 Live Geometry, Border & Glass Sliders
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            s.themeSlidersTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = slateTheme.accent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            recordUndoSnapshot()
                                            viewModel.setCardRadiusDp(16f)
                                            viewModel.setBtnRadiusDp(12f)
                                            viewModel.setBorderWidthDp(1.2f)
                                            viewModel.setDockRadiusDp(22f)
                                            viewModel.setGlassBlurDp(14f)
                                        }) {
                                            Text("Reset")
                                        }
                                    }

                                    LiveDpSliderRow(
                                        label = s.themeStudioCardRadius,
                                        valueText = "${settings.cardRadiusDp.roundToInt()} dp",
                                        value = settings.cardRadiusDp,
                                        range = 2f..28f,
                                        onValueChange = { viewModel.setCardRadiusDp(it) }
                                    )
                                    LiveDpSliderRow(
                                        label = s.themeSliderBtnRadius,
                                        valueText = "${settings.btnRadiusDp.roundToInt()} dp",
                                        value = settings.btnRadiusDp,
                                        range = 2f..24f,
                                        onValueChange = { viewModel.setBtnRadiusDp(it) }
                                    )
                                    LiveDpSliderRow(
                                        label = s.themeBorderThicknessLabel,
                                        valueText = "${"%.1f".format(settings.borderWidthDp)} dp",
                                        value = settings.borderWidthDp,
                                        range = 0f..3.5f,
                                        onValueChange = { viewModel.setBorderWidthDp(it) }
                                    )
                                    LiveDpSliderRow(
                                        label = s.themeStudioDockRadius,
                                        valueText = "${settings.dockRadiusDp.roundToInt()} dp",
                                        value = settings.dockRadiusDp,
                                        range = 6f..32f,
                                        onValueChange = { viewModel.setDockRadiusDp(it) }
                                    )
                                    LiveDpSliderRow(
                                        label = s.themeSliderGlassBlur,
                                        valueText = "${settings.glassBlurDp.roundToInt()} dp",
                                        value = settings.glassBlurDp,
                                        range = 0f..24f,
                                        onValueChange = { viewModel.setGlassBlurDp(it) }
                                    )
                                }
                            }
                        }

                        // 4. Borders, Folder Style & Surface Finish
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(s.themeBorderStudioTitle, style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SlateBorderStyle.entries.forEach { bStyle ->
                                            val sel = settings.borderStyle == bStyle
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    viewModel.setBorderStyle(bStyle)
                                                },
                                                shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                            ) {
                                                Text(
                                                    text = bStyle.localizedLabel(s),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (sel) slateTheme.accent else slateTheme.text,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                    Text(s.themeFolderStyleTitle, style = MaterialTheme.typography.labelLarge, color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SlateFolderStyle.entries.forEach { fStyle ->
                                            val sel = settings.folderStyle == fStyle
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    viewModel.setFolderStyle(fStyle)
                                                },
                                                shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                            ) {
                                                Text(
                                                    text = fStyle.localizedLabel(s),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (sel) slateTheme.accent else slateTheme.text,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                    Text(s.themeSurfaceSectionTitle, style = MaterialTheme.typography.labelLarge, color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SlateSurfaceStyle.entries.forEach { st ->
                                            val sel = settings.surfaceStyle == st
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    viewModel.setSurfaceStyle(st)
                                                },
                                                shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                color = if (sel) slateTheme.accent else slateTheme.surface2,
                                                border = BorderStroke(1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                            ) {
                                                Text(
                                                    text = st.localizedLabel(s),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (sel) slateTheme.accentFg else slateTheme.text,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }

                                    LiveDpSliderRow(
                                        label = s.themeGlassOpacityLabel,
                                        valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                                        value = settings.glassOpacity,
                                        range = 0.45f..1.0f,
                                        onValueChange = { viewModel.setGlassOpacity(it) }
                                    )
                                }
                            }
                        }

                        // 5. Typography, Dock, Canvas & Sound/Haptic
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(s.themeUiFontTitle, style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                    SlateUiFont.entries.forEach { fontChoice ->
                                        val sel = settings.uiFont == fontChoice
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                recordUndoSnapshot()
                                                viewModel.setUiFont(fontChoice)
                                            },
                                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                            color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                            border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(fontChoice.localizedLabel(s), fontFamily = fontChoice.toFontFamily(), fontWeight = FontWeight.Bold, color = if (sel) slateTheme.accent else slateTheme.text)
                                                    Text(fontChoice.sample, fontFamily = fontChoice.toFontFamily(), style = MaterialTheme.typography.bodySmall, color = slateTheme.muted)
                                                }
                                                if (sel) {
                                                    ThemedIcon(Icons.Default.Check, null, tint = slateTheme.accent, selected = true, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                    Text(s.themeDockAudioTitle, style = MaterialTheme.typography.labelLarge, color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SlateDockStyle.entries.forEach { d ->
                                            val sel = settings.dockStyle == d
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    viewModel.setDockStyle(d)
                                                },
                                                shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                            ) {
                                                Text(d.localizedLabel(s), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(s.themeSoundProfileLabel, style = MaterialTheme.typography.labelMedium)
                                        TextButton(onClick = { ThemeSoundHapticEngine.playTap(view, settings.soundHapticProfile) }) {
                                            ThemedIcon(AppIcons.VolumeUp, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.themeTestTap)
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SlateSoundHapticProfile.entries.forEach { prof ->
                                            val sel = settings.soundHapticProfile == prof
                                            Surface(
                                                onClick = {
                                                    viewModel.setSoundHapticProfile(prof)
                                                    ThemeSoundHapticEngine.playTap(view, prof)
                                                },
                                                shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                                color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                            ) {
                                                Text(prof.localizedLabel(s), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                    LiveDpSliderRow(
                                        label = "UI Scale",
                                        valueText = "${(settings.uiScale * 100).roundToInt()}%",
                                        value = settings.uiScale,
                                        range = 0.85f..1.25f,
                                        onValueChange = { viewModel.setUiScale(it) }
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = { viewModel.setCanvasBgColorArgb(null) },
                                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                            color = if (settings.canvasBgColorArgb == null) slateTheme.dockActiveBg else slateTheme.surface2,
                                            border = BorderStroke(if (settings.canvasBgColorArgb == null) 2.dp else 1.dp, if (settings.canvasBgColorArgb == null) slateTheme.accent else slateTheme.border)
                                        ) {
                                            Text(
                                                text = if (isBn) "ক্যানভাস: থিম" else "Canvas: Theme",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                        OutlinedButton(onClick = { showCanvasBgColorPicker = true }) {
                                            ThemedIcon(AppIcons.ColorLens, null, tint = slateTheme.accent, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(s.colorBoardTitle, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeColorSlot?.let { slot ->
        val initial = when (slot) {
            StudioColorSlot.ACCENT -> studioAccent
            StudioColorSlot.SECONDARY -> studioSecondary
            StudioColorSlot.BORDER -> if (studioBorderCustom) studioBorderColor else studioAccent
            StudioColorSlot.BG_LIGHT -> studioBgLight
            StudioColorSlot.BG_DARK -> studioBgDark
            StudioColorSlot.SURFACE_LIGHT -> studioSurfLight
            StudioColorSlot.SURFACE_DARK -> studioSurfDark
        }
        ColorPickerDialog(
            initialColorArgb = initial,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            title = slot.localizedLabel(s),
            onSelectColor = { chosen ->
                when (slot) {
                    StudioColorSlot.ACCENT -> {
                        studioAccent = chosen
                        if (!studioBorderCustom) studioBorderColor = chosen
                        if (syncLightDarkHarmony) {
                            studioBgDark = SlateThemeHarmony.deriveDarkBgFromLight(studioBgLight, chosen)
                            studioSurfDark = SlateThemeHarmony.deriveDarkSurfaceFromLight(studioSurfLight, studioBgDark, chosen)
                        }
                    }
                    StudioColorSlot.SECONDARY -> studioSecondary = chosen
                    StudioColorSlot.BORDER -> {
                        studioBorderColor = chosen
                        studioBorderCustom = true
                    }
                    StudioColorSlot.BG_LIGHT -> {
                        studioBgLight = chosen
                        if (syncLightDarkHarmony) {
                            studioBgDark = SlateThemeHarmony.deriveDarkBgFromLight(chosen, studioAccent)
                            studioSurfDark = SlateThemeHarmony.deriveDarkSurfaceFromLight(studioSurfLight, studioBgDark, studioAccent)
                        }
                    }
                    StudioColorSlot.BG_DARK -> {
                        studioBgDark = chosen
                        if (syncLightDarkHarmony) {
                            studioBgLight = SlateThemeHarmony.deriveLightBgFromDark(chosen, studioAccent)
                            studioSurfLight = SlateThemeHarmony.deriveLightSurfaceFromDark(studioSurfDark, studioBgLight)
                        }
                    }
                    StudioColorSlot.SURFACE_LIGHT -> {
                        studioSurfLight = chosen
                        if (syncLightDarkHarmony) {
                            studioSurfDark = SlateThemeHarmony.deriveDarkSurfaceFromLight(chosen, studioBgDark, studioAccent)
                        }
                    }
                    StudioColorSlot.SURFACE_DARK -> {
                        studioSurfDark = chosen
                        if (syncLightDarkHarmony) {
                            studioSurfLight = SlateThemeHarmony.deriveLightSurfaceFromDark(chosen, studioBgLight)
                        }
                    }
                }
                activeColorSlot = null
            },
            onDismiss = { activeColorSlot = null }
        )
    }

    if (showCanvasBgColorPicker) {
        ColorPickerDialog(
            initialColorArgb = settings.canvasBgColorArgb ?: 0xFFE2E8F0.toInt(),
            recentColors = SettingsRepository.parseColorCsv(settings.recentColorsCsv),
            favoriteColors = SettingsRepository.parseColorCsv(settings.favoriteColorsCsv),
            isHighlighter = false,
            title = "Canvas ${s.colorBoardTitle}",
            onClearColor = {
                viewModel.setCanvasBgColorArgb(null)
                showCanvasBgColorPicker = false
            },
            onToggleFavorite = { col -> viewModel.toggleFavoriteColor(col) },
            onSelectColor = { picked ->
                viewModel.addRecentColor(picked)
                viewModel.setCanvasBgColorArgb(picked)
                showCanvasBgColorPicker = false
            },
            onDismiss = { showCanvasBgColorPicker = false }
        )
    }

    if (showResetConfirm) {
        SlateAlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(s.themeResetTitle) },
            text = { Text(s.themeResetMsg) },
            confirmButton = {
                Button(onClick = {
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    recordUndoSnapshot()
                    viewModel.resetThemeStoreDefaults()
                    showResetConfirm = false
                }) { Text(s.themeResetConfirm) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun LiveDpSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = slateTheme.text)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
private fun RainbowThemeGridCard(
    s: AppStrings,
    preset: SlateThemePreset,
    pack: SlateStorePack,
    isDarkPreview: Boolean,
    isSelected: Boolean,
    isCustom: Boolean,
    onSelectColors: () -> Unit,
    onApplyFullPack: () -> Unit,
    onEditCustom: (() -> Unit)? = null,
    onDeleteCustom: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val resolved = remember(preset.id, isDarkPreview, pack.surfaceStyle) {
        resolveSlateTheme(preset, isDark = isDarkPreview, highContrast = false, surfaceStyle = pack.surfaceStyle)
    }
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        onClick = onSelectColors,
        shape = cardShape,
        color = resolved.solidSurface,
        border = BorderStroke(if (isSelected) 2.2.dp else 1.dp, if (isSelected) resolved.accent else resolved.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Dual Light/Dark mini backdrop preview strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(0.8.dp, resolved.border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Light half
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(Color(preset.light.bgBase)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(preset.light.accent)))
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(preset.light.secondary)))
                        }
                    }
                    // Dark half
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(Color(preset.dark.bgBase)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(preset.dark.accent)))
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(preset.dark.secondary)))
                        }
                    }
                }
                if (isSelected) {
                    Surface(
                        color = resolved.accent,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "✓",
                            color = resolved.accentFg,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = resolved.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = resolved.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onApplyFullPack,
                    shape = RoundedCornerShape(999.dp),
                    color = resolved.accent.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, resolved.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isSelected) s.activeThemeBadge else s.themeApplyComboBtn,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = resolved.accent,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                if (isCustom && onEditCustom != null) {
                    IconButton(onClick = onEditCustom, modifier = Modifier.size(26.dp)) {
                        ThemedIcon(AppIcons.Tune, contentDescription = "Edit", tint = resolved.text, modifier = Modifier.size(15.dp))
                    }
                }
                if (isCustom && onDeleteCustom != null) {
                    IconButton(onClick = onDeleteCustom, modifier = Modifier.size(26.dp)) {
                        ThemedIcon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimationPatternCard(
    s: AppStrings,
    pattern: SlateBgPattern,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val custom = LocalThemeCustomization.current
    val cardShape = resolveUiShape(custom.buttonShape, designSpec.smallRadiusDp)
    val animProgress = if (pattern.isDynamic) {
        val inf = rememberInfiniteTransition(label = "card_anim_${pattern.name}")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
            label = "phase"
        )
        v
    } else {
        0.35f
    }

    Surface(
        onClick = onClick,
        shape = cardShape,
        color = if (selected) slateTheme.dockActiveBg else slateTheme.surface2,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) slateTheme.accent else slateTheme.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(slateTheme.bgBase)
                    .border(0.8.dp, slateTheme.border.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawMiniBgPatternThumbnail(pattern, slateTheme, animProgress)
                }
                if (pattern.isDynamic) {
                    Surface(
                        color = slateTheme.accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = slateTheme.accent,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = pattern.localizedLabel(s),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) slateTheme.accent else slateTheme.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = pattern.localizedSubtitle(s),
                style = MaterialTheme.typography.labelSmall,
                color = slateTheme.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMiniBgPatternThumbnail(
    pattern: SlateBgPattern,
    slateTheme: ResolvedSlateTheme,
    phase: Float
) {
    val w = size.width
    val h = size.height
    val t = phase * (2f * PI.toFloat())
    val accent = slateTheme.accent
    val secondary = slateTheme.secondary
    val alphaMul = if (slateTheme.isDark) 1.3f else 1.0f

    when (pattern) {
        SlateBgPattern.NONE -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.14f), Color.Transparent), Offset(w * 0.2f, h * 0.25f), w * 0.65f),
                radius = w * 0.65f,
                center = Offset(w * 0.2f, h * 0.25f)
            )
        }
        SlateBgPattern.AURORA_MESH -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.28f * alphaMul), Color.Transparent), Offset(w * 0.22f, h * 0.22f), w * 0.7f),
                radius = w * 0.7f, center = Offset(w * 0.22f, h * 0.22f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(secondary.copy(alpha = 0.24f * alphaMul), Color.Transparent), Offset(w * 0.80f, h * 0.78f), w * 0.65f),
                radius = w * 0.65f, center = Offset(w * 0.80f, h * 0.78f)
            )
        }
        SlateBgPattern.SOFT_PAPER -> {
            val step = 9.dp.toPx()
            val col = slateTheme.text.copy(alpha = if (slateTheme.isDark) 0.14f else 0.08f)
            var y = step
            while (y < h) { drawLine(col, Offset(0f, y), Offset(w, y), 1f); y += step }
        }
        SlateBgPattern.CALM_VIGNETTE -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.22f), Color.Transparent, secondary.copy(alpha = 0.20f))
                )
            )
        }
        SlateBgPattern.DOT_MATRIX -> {
            val step = 10.dp.toPx()
            var x = step * 0.5f
            while (x < w) {
                var y = step * 0.5f
                while (y < h) {
                    drawCircle(accent.copy(alpha = 0.34f), 1.1.dp.toPx(), Offset(x, y))
                    y += step
                }
                x += step
            }
        }
        SlateBgPattern.BLUEPRINT_GRID -> {
            val step = 11.dp.toPx()
            val col = accent.copy(alpha = 0.25f)
            var x = 0f
            while (x < w) { drawLine(col, Offset(x, 0f), Offset(x, h), 0.9f); x += step }
            var y = 0f
            while (y < h) { drawLine(col, Offset(0f, y), Offset(w, y), 0.9f); y += step }
        }
        SlateBgPattern.FLOATING_BOKEH -> {
            for (i in 0..3) {
                val cx = w * (0.18f + i * 0.22f) + cos(t + i * 1.4f) * 8f
                val cy = h * (0.28f + (i % 2) * 0.42f) + sin(t + i) * 6f
                val r = 16.dp.toPx()
                val col = if (i % 2 == 0) accent else secondary
                drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.32f), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
            }
        }
        SlateBgPattern.SILK_WAVES -> {
            val p = Path()
            p.moveTo(0f, h * 0.55f)
            var x = 0f
            while (x <= w + 8f) {
                val y = h * 0.5f + sin((x / w) * 6f + t) * 9f
                p.lineTo(x, y)
                x += 8f
            }
            drawPath(p, accent.copy(alpha = 0.45f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
        SlateBgPattern.STARLIGHT_PARALLAX -> {
            for (i in 0..8) {
                val sx = w * (((i * 0.31f + 0.12f) % 0.85f) + 0.08f)
                val sy = h * (((i * 0.43f + 0.14f) % 0.80f) + 0.10f)
                val tw = 0.35f + 0.65f * ((sin(t + i * 1.1f) + 1f) * 0.5f)
                drawCircle((if (i % 2 == 0) accent else secondary).copy(alpha = 0.65f * tw), (1.3f + i % 2).dp.toPx(), Offset(sx, sy))
            }
        }
        SlateBgPattern.ZEN_RIPPLES -> {
            val c = Offset(w * 0.5f, h * 0.5f)
            for (i in 0..2) {
                val rp = ((phase + i / 3f) % 1f)
                val rad = max(w, h) * 0.5f * rp
                drawCircle(accent.copy(alpha = (1f - rp) * 0.45f), rad, c, style = Stroke(1.5.dp.toPx()))
            }
        }
        SlateBgPattern.PRISM_SWEEP -> {
            val shift = (phase * 1.4f - 0.2f) * w
            drawLine(
                brush = Brush.linearGradient(listOf(Color.Transparent, accent.copy(alpha = 0.32f), secondary.copy(alpha = 0.24f), Color.Transparent)),
                start = Offset(shift, 0f),
                end = Offset(shift + w * 0.35f, h),
                strokeWidth = 18.dp.toPx()
            )
        }
        SlateBgPattern.FIREFLY_MIST -> {
            for (i in 0..5) {
                val fx = w * (0.14f + i * 0.14f) + cos(t + i) * 5f
                val fy = h * (0.25f + (i % 3) * 0.24f) + sin(t * 2f + i) * 4f
                val c = if (i % 2 == 0) secondary else accent
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.35f), Color.Transparent), Offset(fx, fy), 9.dp.toPx()), 9.dp.toPx(), Offset(fx, fy))
                drawCircle(c.copy(alpha = 0.8f), 1.4.dp.toPx(), Offset(fx, fy))
            }
        }
    }
}

@Composable
private fun StickyContextAwareLivePreview(
    s: AppStrings,
    settings: AppSettings,
    previewContext: PreviewContextMode,
    selectedToolSlot: EditorToolbarIconSlot,
    isFixed: Boolean,
    canUndo: Boolean,
    onSelectPreviewContext: (PreviewContextMode) -> Unit,
    onSelectToolInPreview: (EditorToolbarIconSlot) -> Unit,
    onToggleFixed: () -> Unit,
    onUndo: () -> Unit,
    onModeChange: (ThemeMode) -> Unit,
    onToggleMaterialYou: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpec = LocalThemeCustomization.current
    val isBn = s === BanglaStrings
    val contrastRatio = remember(slateTheme.text, slateTheme.solidSurface) {
        ColorUtils.calculateContrast(slateTheme.text.toArgb(), slateTheme.solidSurface.toArgb())
    }
    val contrastOk = contrastRatio >= 4.5
    val contrastColor = if (contrastOk) Color(0xFF10B981) else Color(0xFFF59E0B)

    val cardShape = resolveUiShape(customSpec.buttonShape, designSpec.cardRadiusDp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .slateStyledSurface(
                shape = cardShape,
                baseColor = slateTheme.surface,
                accentColor = slateTheme.accent,
                isPopupOrDock = false
            )
            .slateBorderEffect(
                cornerRadiusDp = designSpec.cardRadiusDp,
                borderColor = slateTheme.border,
                glowColor = slateTheme.accent
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Top Header: Theme Name + Contrast + Undo + Fixed Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = slateTheme.preset.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = slateTheme.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = contrastColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, contrastColor.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${"%.1f".format(contrastRatio)}:1",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = contrastColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                maxLines = 1
                            )
                        }
                    }
                    if (isFixed) {
                        Text(
                            text = "${settings.bgPattern.localizedLabel(s)} • ${settings.buttonShape.localizedLabel(s)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = slateTheme.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (canUndo) {
                    Surface(
                        onClick = onUndo,
                        shape = RoundedCornerShape(designSpec.pillRadiusDp),
                        color = slateTheme.surface2,
                        border = BorderStroke(1.dp, slateTheme.border)
                    ) {
                        Text(
                            text = "↶ ${s.themePreviewUndo}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = slateTheme.text,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onToggleFixed,
                    shape = RoundedCornerShape(designSpec.pillRadiusDp),
                    color = if (isFixed) slateTheme.accent else slateTheme.surface2,
                    border = BorderStroke(1.dp, if (isFixed) slateTheme.accent else slateTheme.border)
                ) {
                    Text(
                        text = if (isFixed) "${s.themePreviewFixed}: ON" else s.themePreviewOff,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isFixed) slateTheme.accentFg else slateTheme.text,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }

            if (isFixed) {
                // Context Pill Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PreviewContextMode.entries.forEach { ctx ->
                        val active = previewContext == ctx
                        Surface(
                            onClick = { onSelectPreviewContext(ctx) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) slateTheme.dockActiveBg else slateTheme.surface2,
                            border = BorderStroke(1.dp, if (active) slateTheme.accent else slateTheme.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = ctx.localizedLabel(s),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) slateTheme.accent else slateTheme.text,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Context Body
                when (previewContext) {
                    PreviewContextMode.APP_AND_TOOLBARS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeScreenMiniPreview(s, settings, isBn, Modifier.weight(1f))
                            PdfEditorMiniPreview(s, settings, Modifier.weight(1f))
                        }
                    }
                    PreviewContextMode.EDITOR_BARS -> {
                        EditorThreeBarsLivePreview(
                            s = s,
                            settings = settings,
                            selectedToolSlot = selectedToolSlot,
                            onSelectToolInPreview = onSelectToolInPreview
                        )
                    }
                    PreviewContextMode.ALL_BUTTONS -> {
                        AllButtonsLivePreview(s = s, settings = settings)
                    }
                }

                // Bottom Quick Light / Dark / Auto & Material You Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple(ThemeMode.LIGHT, s.themeLight, AppIcons.ThemeSun),
                        Triple(ThemeMode.DARK, s.themeDark, AppIcons.ThemeMoon),
                        Triple(ThemeMode.SYSTEM, s.themeModeAuto, AppIcons.ThemeMonitor)
                    ).forEach { (mode, label, icon) ->
                        val sel = settings.themeMode == mode
                        Surface(
                            onClick = { onModeChange(mode) },
                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                            color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                            border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ThemedIcon(icon, null, tint = if (sel) slateTheme.accent else slateTheme.muted, selected = sel, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) slateTheme.accent else slateTheme.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val matSel = settings.dynamicMaterialYou
                        Surface(
                            onClick = { onToggleMaterialYou(!matSel) },
                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                            color = if (matSel) slateTheme.accent else slateTheme.surface2,
                            border = BorderStroke(1.dp, if (matSel) slateTheme.accent else slateTheme.border)
                        ) {
                            Text(
                                text = "M3",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (matSel) slateTheme.accentFg else slateTheme.text,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorThreeBarsLivePreview(
    s: AppStrings,
    settings: AppSettings,
    selectedToolSlot: EditorToolbarIconSlot,
    onSelectToolInPreview: (EditorToolbarIconSlot) -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val dockShape = RoundedCornerShape(designSpec.toolbarRadiusDp)

    val activePenStyle = remember(settings.defaultPenStyle) {
        runCatching { PenStyle.valueOf(settings.defaultPenStyle) }.getOrDefault(PenStyle.BALLPOINT)
    }
    val activeSelectionMode = remember(settings.selectionModeName, settings.selectIsLasso) {
        runCatching { SelectionMode.valueOf(settings.selectionModeName) }.getOrElse {
            if (settings.selectIsLasso) SelectionMode.LASSO else SelectionMode.BOX
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .slateThemeBackground()
            .border(0.8.dp, slateTheme.border.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 1: Left Utility Bar + Right Page Utility Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Utility Bar: Back, Menu, TreasureBox, Search, More
            Surface(
                shape = dockShape,
                color = Color.Transparent,
                modifier = Modifier
                    .slateStyledSurface(dockShape, slateTheme.dockBg, slateTheme.accent, isPopupOrDock = true)
                    .border(0.8.dp, slateTheme.dockBorder, dockShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemedIcon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = slateTheme.text, slot = SlateIconSlot.BACK, modifier = Modifier.size(14.dp))
                    ThemedIcon(Icons.Default.Menu, null, tint = slateTheme.text, slot = SlateIconSlot.MENU, modifier = Modifier.size(14.dp))
                    Box(Modifier.clickable { onSelectToolInPreview(EditorToolbarIconSlot.TREASURE_BOX) }) {
                        SlateToolSvgIcon(SlateToolIconKind.TREASURE_BOX, Modifier.size(16.dp), isSelected = selectedToolSlot == EditorToolbarIconSlot.TREASURE_BOX)
                    }
                    ThemedIcon(Icons.Default.Search, null, tint = slateTheme.text, slot = SlateIconSlot.SEARCH, modifier = Modifier.size(14.dp))
                    Box(Modifier.clickable { onSelectToolInPreview(EditorToolbarIconSlot.MORE) }) {
                        SlateToolSvgIcon(SlateToolIconKind.MORE_MENU, Modifier.size(15.dp), isSelected = selectedToolSlot == EditorToolbarIconSlot.MORE)
                    }
                }
            }

            // Right Page Utility Bar: Undo, Redo, AddPage, Page/Thumbnails, Fullscreen
            Surface(
                shape = dockShape,
                color = Color.Transparent,
                modifier = Modifier
                    .slateStyledSurface(dockShape, slateTheme.dockBg, slateTheme.accent, isPopupOrDock = true)
                    .border(0.8.dp, slateTheme.dockBorder, dockShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.clickable { onSelectToolInPreview(EditorToolbarIconSlot.UNDO) }) {
                        SlateToolSvgIcon(SlateToolIconKind.UNDO_ARROW, Modifier.size(15.dp), isSelected = selectedToolSlot == EditorToolbarIconSlot.UNDO)
                    }
                    Box(Modifier.clickable { onSelectToolInPreview(EditorToolbarIconSlot.REDO) }) {
                        SlateToolSvgIcon(SlateToolIconKind.REDO_ARROW, Modifier.size(15.dp), isSelected = selectedToolSlot == EditorToolbarIconSlot.REDO)
                    }
                    Box(Modifier.clickable { onSelectToolInPreview(EditorToolbarIconSlot.ADD_PAGE) }) {
                        SlateToolSvgIcon(SlateToolIconKind.ADD_PAGE, Modifier.size(15.dp), isSelected = selectedToolSlot == EditorToolbarIconSlot.ADD_PAGE)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(slateTheme.solidSurface2)
                            .clickable { onSelectToolInPreview(EditorToolbarIconSlot.THUMBNAILS) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            SlateToolSvgIcon(SlateToolIconKind.THUMBNAILS_SIDEBAR, Modifier.size(11.dp), isSelected = selectedToolSlot == EditorToolbarIconSlot.THUMBNAILS)
                            Text("1/8", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = slateTheme.text)
                        }
                    }
                    Box(Modifier.clickable { onSelectToolInPreview(EditorToolbarIconSlot.FULLSCREEN) }) {
                        SlateToolSvgIcon(SlateToolIconKind.FULLSCREEN_EXPAND, Modifier.size(15.dp), isSelected = selectedToolSlot == EditorToolbarIconSlot.FULLSCREEN)
                    }
                }
            }
        }

        // Row 2: Main Serial Editor Toolbar (9 Core Tools)
        Surface(
            shape = dockShape,
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .slateStyledSurface(dockShape, slateTheme.dockBg, slateTheme.accent, isPopupOrDock = true)
                .border(0.8.dp, slateTheme.dockBorder, dockShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val selectKind = when (activeSelectionMode) {
                    SelectionMode.BOX -> SlateToolIconKind.SELECT_BOX
                    SelectionMode.LASSO -> SlateToolIconKind.SELECT_LASSO
                    SelectionMode.STROKE -> SlateToolIconKind.SELECT_STROKE
                }
                val serialTools = listOf(
                    EditorToolbarIconSlot.HAND_PAN to SlateToolIconKind.HAND_PAN,
                    EditorToolbarIconSlot.SELECT to selectKind,
                    EditorToolbarIconSlot.PEN to activePenStyle.toSlateToolIconKind(),
                    EditorToolbarIconSlot.HIGHLIGHTER to SlateToolIconKind.HIGHLIGHTER,
                    EditorToolbarIconSlot.ERASER to (if (settings.eraserIsPixel) SlateToolIconKind.ERASER_PIXEL else SlateToolIconKind.ERASER_STROKE),
                    EditorToolbarIconSlot.LASER to SlateToolIconKind.LASER_POINTER,
                    EditorToolbarIconSlot.TEXT to SlateToolIconKind.TEXT_STYLE,
                    EditorToolbarIconSlot.SHAPES to SlateToolIconKind.SHAPES_DEFAULT,
                    EditorToolbarIconSlot.INSERT to SlateToolIconKind.INSERT_PLUS
                )
                serialTools.forEach { (slot, kind) ->
                    val isSel = selectedToolSlot == slot || selectedToolSlot.parentSlotOrNull() == slot
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .then(
                                if (isSel) {
                                    Modifier
                                        .background(slateTheme.dockActiveBg)
                                        .border(1.dp, slateTheme.accent, RoundedCornerShape(7.dp))
                                } else Modifier
                            )
                            .clickable { onSelectToolInPreview(slot) }
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SlateToolSvgIcon(
                            kind = kind,
                            isSelected = isSel,
                            shapeKind = null,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllButtonsLivePreview(
    s: AppStrings,
    settings: AppSettings
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val btnShape = resolveUiShape(settings.buttonShape, designSpec.smallRadiusDp)
    val cardShape = resolveUiShape(settings.buttonShape, designSpec.cardRadiusDp)
    val isBn = s === BanglaStrings

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .slateThemeBackground()
            .border(0.8.dp, slateTheme.border.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Primary Styled Button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .slateStyledSurface(btnShape, slateTheme.surface, slateTheme.accent, isAccentFilled = true)
                    .slateBorderEffect(designSpec.smallRadiusDp, slateTheme.border, slateTheme.accent, isHighlighted = true),
                contentAlignment = Alignment.Center
            ) {
                val fg = if (settings.buttonStyle == SlateButtonStyle.OUTLINE_GHOST) slateTheme.accent else slateTheme.accentFg
                Text(
                    text = if (isBn) "প্রাইমারি বাটন" else "Primary Action",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1
                )
            }

            // Secondary Styled Button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .slateStyledSurface(btnShape, slateTheme.surface2, slateTheme.accent, isAccentFilled = false)
                    .slateBorderEffect(designSpec.smallRadiusDp, slateTheme.border, slateTheme.accent, isHighlighted = false),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isBn) "সেকেন্ডারি কার্ড" else "Secondary Surface",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = slateTheme.text,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SlateToggleChip(
                checked = true,
                onClick = {},
                label = if (isBn) "অ্যাক্টিভ চিপ" else "Active Chip"
            )
            Surface(
                shape = cardShape,
                color = Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .slateStyledSurface(cardShape, slateTheme.surface, slateTheme.accent)
                    .slateBorderEffect(designSpec.cardRadiusDp, slateTheme.border, slateTheme.accent)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemedIcon(AppIcons.Folder, null, tint = slateTheme.accent, selected = true, slot = SlateIconSlot.FOLDER, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${settings.cardRadiusDp.roundToInt()}dp • ${"%.1f".format(settings.borderWidthDp)}dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = slateTheme.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreenMiniPreview(
    s: AppStrings,
    settings: AppSettings,
    isBn: Boolean,
    modifier: Modifier = Modifier
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpec = LocalThemeCustomization.current
    val frameRadius = (designSpec.smallRadiusDp.value * 0.85f).coerceIn(6f, 16f).dp
    val frameShape = RoundedCornerShape(frameRadius)

    Box(
        modifier = modifier
            .height(98.dp)
            .clip(frameShape)
            .slateThemeBackground()
            .border(1.dp, slateTheme.border, frameShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.themePreviewHomeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(slateTheme.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    ThemedIcon(Icons.Default.Search, null, tint = slateTheme.accent, slot = SlateIconSlot.SEARCH, modifier = Modifier.size(9.dp))
                }
            }

            val folderShape = resolveUiShape(customSpec.buttonShape, (designSpec.smallRadiusDp.value * 0.65f).coerceIn(4f, 14f).dp)
            Surface(
                shape = folderShape,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .slateStyledSurface(
                        shape = folderShape,
                        baseColor = slateTheme.surface2,
                        accentColor = slateTheme.accent
                    )
                    .slateBorderEffect(
                        cornerRadiusDp = (designSpec.smallRadiusDp.value * 0.65f).coerceIn(4f, 14f).dp,
                        borderColor = slateTheme.border,
                        glowColor = slateTheme.accent
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (customSpec.folderStyle == SlateFolderStyle.GLASS_SLEEVE) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(14.dp)
                                .clip(CircleShape)
                                .background(slateTheme.accent)
                        )
                    }
                    ThemedIcon(
                        imageVector = AppIcons.Folder,
                        contentDescription = null,
                        tint = slateTheme.accent,
                        selected = true,
                        slot = SlateIconSlot.FOLDER,
                        modifier = Modifier.size(15.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "পদার্থবিজ্ঞান" else "Physics Notes",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = slateTheme.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = settings.folderStyle.localizedLabel(s),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 7.5.sp,
                            color = slateTheme.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val dockShape = RoundedCornerShape(designSpec.toolbarRadiusDp)
            Surface(
                shape = dockShape,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth(if (settings.dockStyle == SlateDockStyle.FLOATING_PILL) 0.90f else 1f)
                    .align(Alignment.CenterHorizontally)
                    .slateStyledSurface(
                        shape = dockShape,
                        baseColor = slateTheme.dockBg,
                        accentColor = slateTheme.accent,
                        isPopupOrDock = true
                    )
                    .border(0.8.dp, slateTheme.dockBorder, dockShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemedIcon(AppIcons.NavHomeOutline, null, tint = slateTheme.accent, selected = true, slot = SlateIconSlot.HOME, modifier = Modifier.size(13.dp))
                    ThemedIcon(AppIcons.NavRecentClock, null, tint = slateTheme.muted, selected = false, slot = SlateIconSlot.RECENT, modifier = Modifier.size(13.dp))
                    ThemedIcon(AppIcons.NavStarOutline, null, tint = slateTheme.muted, selected = false, slot = SlateIconSlot.FAVORITES, modifier = Modifier.size(13.dp))
                    ThemedIcon(AppIcons.SettingsSliders, null, tint = slateTheme.muted, selected = false, slot = SlateIconSlot.SETTINGS, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun PdfEditorMiniPreview(
    s: AppStrings,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpec = LocalThemeCustomization.current
    val frameRadius = (designSpec.smallRadiusDp.value * 0.85f).coerceIn(6f, 16f).dp
    val frameShape = RoundedCornerShape(frameRadius)
    val backdropColor = settings.canvasBgColorArgb?.let { Color(it) } ?: slateTheme.bgBase
    val penColor = Color(settings.defaultPenColor)
    val hlColor = Color(settings.hlColorArgb).copy(alpha = 0.45f)
    val activeSelectionMode = remember(settings.selectionModeName, settings.selectIsLasso) {
        runCatching { SelectionMode.valueOf(settings.selectionModeName) }.getOrElse {
            if (settings.selectIsLasso) SelectionMode.LASSO else SelectionMode.BOX
        }
    }
    val activePenStyle = remember(settings.defaultPenStyle) {
        runCatching { PenStyle.valueOf(settings.defaultPenStyle) }.getOrDefault(PenStyle.BALLPOINT)
    }
    val activeHlMode = remember(settings.hlMode) {
        runCatching { HighlighterMode.valueOf(settings.hlMode) }.getOrDefault(HighlighterMode.FREEHAND)
    }

    Box(
        modifier = modifier
            .height(98.dp)
            .clip(frameShape)
            .background(backdropColor)
            .border(1.dp, slateTheme.border, frameShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.themePreviewEditorLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text,
                    maxLines = 1
                )
                Surface(
                    color = slateTheme.dockActiveBg,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "1 / 8",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = slateTheme.accent,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 3.dp)
                    .shadow(2.dp, RoundedCornerShape(4.dp))
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(settings.pageBgColorArgb))
                    .border(0.6.dp, slateTheme.border.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val lineCol = Color(0xFF94A3B8).copy(alpha = 0.25f)
                    val step = h / 4f
                    for (i in 1..3) {
                        drawLine(lineCol, Offset(0f, step * i), Offset(w, step * i), 1f)
                    }
                    drawLine(
                        color = hlColor,
                        start = Offset(w * 0.14f, h * 0.42f),
                        end = Offset(w * 0.62f, h * 0.42f),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val p = Path().apply {
                        moveTo(w * 0.16f, h * 0.68f)
                        quadraticTo(w * 0.38f, h * 0.24f, w * 0.58f, h * 0.64f)
                        quadraticTo(w * 0.72f, h * 0.84f, w * 0.86f, h * 0.42f)
                    }
                    drawPath(p, color = penColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            val dockShape = RoundedCornerShape(designSpec.toolbarRadiusDp)
            Surface(
                shape = dockShape,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .slateStyledSurface(
                        shape = dockShape,
                        baseColor = slateTheme.dockBg,
                        accentColor = slateTheme.accent,
                        isPopupOrDock = true
                    )
                    .border(0.8.dp, slateTheme.dockBorder, dockShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val selectIconKind = when (activeSelectionMode) {
                        SelectionMode.BOX -> SlateToolIconKind.SELECT_BOX
                        SelectionMode.LASSO -> SlateToolIconKind.SELECT_LASSO
                        SelectionMode.STROKE -> SlateToolIconKind.SELECT_STROKE
                    }
                    SlateToolSvgIcon(selectIconKind, Modifier.size(15.dp))
                    val activeRingModifier = when (customSpec.toolSelectionRing) {
                        SlateToolSelectionRing.SOLID_PILL -> Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(slateTheme.dockActiveBg)
                        SlateToolSelectionRing.NEON_HALO -> Modifier
                            .shadow(3.dp, RoundedCornerShape(6.dp), ambientColor = slateTheme.accent, spotColor = slateTheme.accent)
                            .clip(RoundedCornerShape(6.dp))
                            .background(slateTheme.dockActiveBg)
                            .border(1.dp, slateTheme.accent, RoundedCornerShape(6.dp))
                        SlateToolSelectionRing.UNDERLINE_BAR -> Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(slateTheme.accent.copy(alpha = 0.08f))
                        SlateToolSelectionRing.ELEVATED_BADGE -> Modifier
                            .shadow(2.dp, RoundedCornerShape(6.dp))
                            .clip(RoundedCornerShape(6.dp))
                            .background(slateTheme.solidSurface)
                            .border(1.dp, slateTheme.accent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .then(activeRingModifier)
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        SlateToolSvgIcon(
                            kind = activePenStyle.toSlateToolIconKind(),
                            modifier = Modifier.size(15.dp),
                            dynamicColor = penColor,
                            isSelected = true
                        )
                        if (customSpec.toolSelectionRing == SlateToolSelectionRing.UNDERLINE_BAR) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(1.5.dp)
                                    .clip(CircleShape)
                                    .background(slateTheme.accent)
                            )
                        }
                    }
                    SlateToolSvgIcon(
                        kind = SlateToolIconKind.HIGHLIGHTER,
                        modifier = Modifier.size(15.dp),
                        dynamicColor = Color(settings.hlColorArgb),
                        highlighterMode = activeHlMode
                    )
                    SlateToolSvgIcon(
                        kind = if (settings.eraserIsPixel) SlateToolIconKind.ERASER_PIXEL else SlateToolIconKind.ERASER_STROKE,
                        modifier = Modifier.size(15.dp)
                    )
                    SlateToolSvgIcon(SlateToolIconKind.TEXT_STYLE, Modifier.size(15.dp), textGlyphSize = 9.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorSubToolsShowcaseCard(
    s: AppStrings,
    settings: AppSettings,
    onSelectSelectionMode: (SelectionMode) -> Unit,
    onSelectPenStyle: (PenStyle) -> Unit,
    onSelectHighlighterMode: (HighlighterMode) -> Unit,
    onSelectEraserPixel: (Boolean) -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val activeSelectionMode = remember(settings.selectionModeName, settings.selectIsLasso) {
        runCatching { SelectionMode.valueOf(settings.selectionModeName) }.getOrElse {
            if (settings.selectIsLasso) SelectionMode.LASSO else SelectionMode.BOX
        }
    }
    val activePenStyle = remember(settings.defaultPenStyle) {
        runCatching { PenStyle.valueOf(settings.defaultPenStyle) }.getOrDefault(PenStyle.BALLPOINT)
    }
    val activeHlMode = remember(settings.hlMode) {
        runCatching { HighlighterMode.valueOf(settings.hlMode) }.getOrDefault(HighlighterMode.FREEHAND)
    }
    val chipShape = RoundedCornerShape(designSpec.smallRadiusDp)

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = s.themeSelectionSubToolsLabel,
                style = MaterialTheme.typography.titleSmall,
                color = slateTheme.accent,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(SelectionMode.BOX, SlateToolIconKind.SELECT_BOX, s.selectBoxLabel),
                    Triple(SelectionMode.LASSO, SlateToolIconKind.SELECT_LASSO, s.selectLassoLabel),
                    Triple(SelectionMode.STROKE, SlateToolIconKind.SELECT_STROKE, s.selectStrokeLabel)
                ).forEach { (mode, iconKind, label) ->
                    val sel = activeSelectionMode == mode
                    Surface(
                        onClick = { onSelectSelectionMode(mode) },
                        shape = chipShape,
                        color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SlateToolSvgIcon(iconKind, Modifier.size(26.dp), isSelected = sel)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) slateTheme.accent else slateTheme.text,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

            Text(
                text = s.themeAllPenNibsLabel,
                style = MaterialTheme.typography.titleSmall,
                color = slateTheme.accent,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PenStyle.entries.forEach { pen ->
                    val sel = activePenStyle == pen
                    val penLabel = when (pen) {
                        PenStyle.BALLPOINT -> "Ballpoint"
                        PenStyle.HARD_TIPPED -> "Hard-Tip"
                        PenStyle.FOUNTAIN -> "Fountain"
                        PenStyle.PENCIL -> "Pencil"
                        PenStyle.MARKER -> "Marker"
                        PenStyle.BRUSH -> "Brush"
                        PenStyle.CALLIGRAPHY -> "Calligraphy"
                    }
                    Surface(
                        onClick = { onSelectPenStyle(pen) },
                        shape = chipShape,
                        color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SlateToolSvgIcon(
                                kind = pen.toSlateToolIconKind(),
                                modifier = Modifier.size(26.dp),
                                dynamicColor = Color(settings.defaultPenColor),
                                isSelected = sel
                            )
                            Text(
                                text = penLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) slateTheme.accent else slateTheme.text,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

            Text(
                text = s.themeHighlighterSubToolsLabel,
                style = MaterialTheme.typography.titleSmall,
                color = slateTheme.accent,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HighlighterMode.entries.forEach { hl ->
                    val sel = activeHlMode == hl
                    val hlLabel = when (hl) {
                        HighlighterMode.FREEHAND -> "Freehand"
                        HighlighterMode.STRAIGHT -> "Straight"
                        HighlighterMode.TEXT_HIGHLIGHT -> "Text Snap"
                        HighlighterMode.UNDERLINE -> "Underline"
                        HighlighterMode.STRIKEOUT -> "Strikeout"
                        HighlighterMode.SQUIGGLY -> "Squiggly"
                        HighlighterMode.WAVE_UNDERLINE -> "Wave Line"
                    }
                    Surface(
                        onClick = { onSelectHighlighterMode(hl) },
                        shape = chipShape,
                        color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SlateToolSvgIcon(
                                kind = SlateToolIconKind.HIGHLIGHTER,
                                modifier = Modifier.size(22.dp),
                                dynamicColor = Color(settings.hlColorArgb),
                                isSelected = sel,
                                highlighterMode = hl
                            )
                            Text(
                                text = hlLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) slateTheme.accent else slateTheme.text,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

            Text(
                text = s.themeEraserSubToolsLabel,
                style = MaterialTheme.typography.titleSmall,
                color = slateTheme.accent,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val strokeLabel = if (s === BanglaStrings) "স্ট্রোক" else "Stroke"
                val pixelLabel = if (s === BanglaStrings) "পিক্সেল" else "Pixel"
                listOf(
                    Triple(false, SlateToolIconKind.ERASER_STROKE, strokeLabel),
                    Triple(true, SlateToolIconKind.ERASER_PIXEL, pixelLabel)
                ).forEach { (isPixel, kind, label) ->
                    val sel = settings.eraserIsPixel == isPixel
                    Surface(
                        onClick = { onSelectEraserPixel(isPixel) },
                        shape = chipShape,
                        color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            SlateToolSvgIcon(kind, Modifier.size(24.dp), isSelected = sel)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) slateTheme.accent else slateTheme.text,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolRingMiniPreviewBadge(ring: SlateToolSelectionRing) {
    val slateTheme = LocalSlateTheme.current
    val ringModifier = when (ring) {
        SlateToolSelectionRing.SOLID_PILL -> Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(slateTheme.dockActiveBg)
        SlateToolSelectionRing.NEON_HALO -> Modifier
            .shadow(4.dp, RoundedCornerShape(10.dp), ambientColor = slateTheme.accent, spotColor = slateTheme.accent)
            .clip(RoundedCornerShape(10.dp))
            .background(slateTheme.dockActiveBg)
            .border(1.4.dp, slateTheme.accent, RoundedCornerShape(10.dp))
        SlateToolSelectionRing.UNDERLINE_BAR -> Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(slateTheme.accent.copy(alpha = 0.08f))
        SlateToolSelectionRing.ELEVATED_BADGE -> Modifier
            .shadow(3.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(slateTheme.solidSurface)
            .border(1.2.dp, slateTheme.accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .then(ringModifier)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        SlateToolSvgIcon(SlateToolIconKind.PEN_FOUNTAIN, Modifier.size(22.dp), isSelected = true)
        if (ring == SlateToolSelectionRing.UNDERLINE_BAR) {
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(slateTheme.accent)
            )
        }
    }
}

@Composable
private fun StudioColorPill(
    label: String,
    colorArgb: Int,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(designSpec.smallRadiusDp),
        color = slateTheme.surface2,
        border = BorderStroke(1.dp, slateTheme.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(colorArgb))
                    .border(1.dp, slateTheme.border, CircleShape)
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = slateTheme.text)
        }
    }
}
