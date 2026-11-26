package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.luminance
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
import com.example.data.preferences.AppSettings
import com.example.data.preferences.EditorToolOverridesCodec
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.data.preferences.IconOverridesCodec
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateBgType
import com.example.data.preferences.SlateBorderStyle
import com.example.data.preferences.SlateButtonStyle
import com.example.data.preferences.SlateCustomThemeBundle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateFolderStyle
import com.example.data.preferences.SlateIconFrameShape
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateIconSlot
import com.example.data.preferences.SlateLauncherIconStyle
import com.example.data.preferences.SlateProLookCombo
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
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateNavigationBarScrim
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.ThemeCustomizationSpec
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemeWallpaperHelper
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.designThemeSpecFor
import com.example.ui.theme.resolveSlateTheme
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
    ICONS,
    LOOK_AND_FONTS,
    STUDIO;

    fun localizedTitle(s: AppStrings): String = when (this) {
        THEMES -> s.themeTabThemes
        ICONS -> s.themeTabIcons
        LOOK_AND_FONTS -> s.themeTabLookFonts
        STUDIO -> s.themeTabStudio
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
    UI_PACKS,
    APP_ICONS,
    EDITOR_TOOLS,
    LAUNCHER;

    fun localizedTitle(isBn: Boolean): String = when (this) {
        ALL -> if (isBn) "সব" else "All"
        UI_PACKS -> if (isBn) "আইকন প্যাক" else "UI Packs"
        APP_ICONS -> if (isBn) "অ্যাপ আইকন" else "App Icons"
        EDITOR_TOOLS -> if (isBn) "টুলবার আইকন" else "Toolbar Tools"
        LAUNCHER -> if (isBn) "লঞ্চার" else "Launcher"
    }
}

private enum class LookTabSection {
    ALL,
    BUTTONS,
    BORDERS_TOOLS,
    FOLDERS_LAYOUT,
    FONTS_AUDIO,
    WALLPAPER;

    fun localizedTitle(isBn: Boolean): String = when (this) {
        ALL -> if (isBn) "সব" else "All"
        BUTTONS -> if (isBn) "বাটন ও ব্লার" else "Buttons"
        BORDERS_TOOLS -> if (isBn) "বর্ডার ও রিং" else "Borders & Ring"
        FOLDERS_LAYOUT -> if (isBn) "ফোল্ডার ও লেআউট" else "Folders & Layout"
        FONTS_AUDIO -> if (isBn) "ফন্ট ও ডক" else "Fonts & Dock"
        WALLPAPER -> if (isBn) "ওয়ালপেপার" else "Wallpaper"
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
    var iconTabSection by rememberSaveableEnum(IconTabSection.ALL)
    var lookTabSection by rememberSaveableEnum(LookTabSection.ALL)
    var isPreviewFixed by rememberSaveable { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveableEnum(SlateThemeCategory.ALL)
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    var selectedIconSlot by rememberSaveableEnum(SlateIconSlot.HOME)
    var selectedToolSlot by rememberSaveableEnum(EditorToolbarIconSlot.PEN)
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

    // Custom theme studio draft state (persisted across rotation / configuration changes)
    var studioName by rememberSaveable { mutableStateOf("My Galaxy Studio") }
    var studioBadge by rememberSaveable { mutableStateOf("Custom Pack") }
    var studioAuthor by rememberSaveable { mutableStateOf("You") }
    var studioAccent by rememberSaveable { mutableIntStateOf(0xFF2563EB.toInt()) }
    var studioSecondary by rememberSaveable { mutableIntStateOf(0xFF10B981.toInt()) }
    var studioBorderColor by rememberSaveable { mutableIntStateOf(0xFF2563EB.toInt()) }
    var studioBorderCustom by rememberSaveable { mutableStateOf(false) }
    var studioBgLight by rememberSaveable { mutableIntStateOf(0xFFF3F6FC.toInt()) }
    var studioBgDark by rememberSaveable { mutableIntStateOf(0xFF0A0E1A.toInt()) }
    var studioSurfLight by rememberSaveable { mutableIntStateOf(0xFFFFFFFF.toInt()) }
    var studioSurfDark by rememberSaveable { mutableIntStateOf(0xFF151C2F.toInt()) }
    var studioTextLight by rememberSaveable { mutableIntStateOf(0xFF0F172A.toInt()) }
    var studioTextDark by rememberSaveable { mutableIntStateOf(0xFFF8FAFC.toInt()) }
    var studioLinearAngleDeg by rememberSaveable { mutableFloatStateOf(145f) }
    var studioCardRadius by rememberSaveable { mutableFloatStateOf(18f) }
    var studioBtnRadius by rememberSaveable { mutableFloatStateOf(12f) }
    var studioBtnRadiusOverridden by rememberSaveable { mutableStateOf(false) }
    var studioDockRadius by rememberSaveable { mutableFloatStateOf(22f) }
    var studioLinearBg by rememberSaveable { mutableStateOf(false) }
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
        studioCardRadius = bundle.cardRadiusDp
        studioBtnRadius = bundle.btnRadiusDp
        studioBtnRadiusOverridden = true
        studioDockRadius = bundle.dockRadiusDp
        studioLinearBg = bundle.isLinearBg
        viewModel.applyCustomThemeBundle(bundle)
        activeTab = ThemeStoreTab.STUDIO
    }

    fun resetStudioEditingMetadata() {
        editingCustomId = null
        studioAuthor = "You"
        studioTextLight = 0xFF0F172A.toInt()
        studioTextDark = 0xFFF8FAFC.toInt()
        studioLinearAngleDeg = 145f
        studioBorderCustom = false
        studioBtnRadiusOverridden = false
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
            cardRadiusDp = studioCardRadius,
            btnRadiusDp = if (studioBtnRadiusOverridden) studioBtnRadius else (studioCardRadius * 0.68f).coerceIn(4f, 20f),
            dockRadiusDp = studioDockRadius,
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

    val previewSlateTheme = if (activeTab == ThemeStoreTab.STUDIO) {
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
    val previewDesignSpec = if (activeTab == ThemeStoreTab.STUDIO) {
        val draftPreset = buildStudioDraftBundle().toSlateThemePreset()
        designThemeSpecFor(
            preset = draftPreset,
            cornerScale = settings.cornerRadiusScale,
            dockStyle = settings.dockStyle,
            surfaceStyle = settings.surfaceStyle,
            borderStyle = settings.borderStyle,
            borderWidthScale = settings.borderWidthScale
        )
    } else {
        designSpec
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
                                "${slateTheme.preset.name} • ${settings.iconPack.localizedLabel(s)}",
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
            CompositionLocalProvider(
                LocalSlateTheme provides previewSlateTheme,
                LocalDesignTheme provides previewDesignSpec
            ) {
                DualScreenThemeLivePreview(
                    s = s,
                    settings = settings,
                    isFixed = isPreviewFixed,
                    canUndo = undoStack.isNotEmpty(),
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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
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
                    // Curated One-Tap Pro Look Combos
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
                                            val cShape = RoundedCornerShape(designSpec.smallRadiusDp)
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
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Box(
                                                                Modifier
                                                                    .size(12.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color(comboPalette.accent))
                                                            )
                                                            Box(
                                                                Modifier
                                                                    .size(12.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color(comboPalette.secondary))
                                                            )
                                                            Box(
                                                                Modifier
                                                                    .size(12.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color(comboPalette.bgBase))
                                                                    .border(1.dp, slateTheme.border, CircleShape)
                                                            )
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

                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val allLabel = if (isBn) "সব (${com.example.core.i18n.toBanglaDigits(allThemes.size)})" else "All (${allThemes.size})"
                                    listOf(
                                        SlateThemeCategory.ALL to allLabel,
                                        SlateThemeCategory.MINIMAL to s.themeCatMinimal,
                                        SlateThemeCategory.AMOLED to s.themeCatAmoled,
                                        SlateThemeCategory.PAPER to s.themeCatPaper,
                                        SlateThemeCategory.CYBER to s.themeCatCyber,
                                        SlateThemeCategory.AURORA to s.themeCatAurora,
                                        SlateThemeCategory.NEBULA to s.themeCatNebula,
                                        SlateThemeCategory.SOLAR to s.themeCatSolar,
                                        SlateThemeCategory.CUSTOM to s.themeCatMyStudio(customBundles.size)
                                    ).forEach { (cat, label) ->
                                        val active = selectedCategory == cat
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                selectedCategory = cat
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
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
                                        activeTab = ThemeStoreTab.STUDIO
                                    }) {
                                        Text(s.themeCreateInStudio)
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredThemes.size, key = { idx -> filteredThemes[idx].id }) { idx ->
                            val preset = filteredThemes[idx]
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
                            ThemeStorePackCard(
                                s = s,
                                preset = preset,
                                pack = pack,
                                isDarkPreview = slateTheme.isDark,
                                isSelected = settings.selectedPaletteId == preset.id,
                                isCustom = customBundle != null,
                                onApplyFullPack = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    recordUndoSnapshot()
                                    viewModel.applyThemeStorePack(pack)
                                },
                                onApplyColorsOnly = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    recordUndoSnapshot()
                                    viewModel.selectSlateTheme(preset.id)
                                },
                                onEditCustom = customBundle?.let { bundle ->
                                    {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        loadBundleIntoStudio(bundle)
                                    }
                                },
                                onExportCustom = customBundle?.let { bundle ->
                                    {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        pendingExportBundle = bundle
                                        exportThemeLauncher.launch(SlateCustomThemeBundle.sanitizeFileName(bundle.name))
                                    }
                                },
                                onDeleteCustom = customBundle?.let { bundle ->
                                    {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        viewModel.deleteCustomThemeBundle(bundle.id)
                                    }
                                }
                            )
                        }
                    }
                }

                ThemeStoreTab.ICONS -> {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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

                    // 1. UI Icon Packs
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
                                                            ThemedIcon(AppIcons.NavHomeOutline, null, selected = true, modifier = Modifier.size(22.dp))
                                                            ThemedIcon(AppIcons.Folder, null, selected = false, modifier = Modifier.size(22.dp))
                                                            ThemedIcon(AppIcons.NavStarOutline, null, selected = false, modifier = Modifier.size(22.dp))
                                                            ThemedIcon(AppIcons.SettingsSliders, null, selected = false, modifier = Modifier.size(22.dp))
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

                    // 1b. Individual Icon Studio (16 app slots x 4-5 distinct samples each)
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

                                // Slot chips
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SlateIconSlot.entries.forEach { slot ->
                                        val isSlotSelected = selectedIconSlot == slot
                                        val hasOverride = currentIconOverrides[slot] != null
                                        val samples = remember(slot) { IconSampleCatalog.samplesFor(slot) }
                                        val fallbackVec = samples.first().vector
                                        val slotShape = RoundedCornerShape(designSpec.smallRadiusDp)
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

                                // Sample design choices for the active slot
                                val slotSamples = remember(selectedIconSlot) {
                                    IconSampleCatalog.samplesFor(selectedIconSlot)
                                }
                                val activeSampleId = currentIconOverrides[selectedIconSlot] ?: selectedIconSlot.defaultSampleId
                                Text(
                                    text = "${if (isBn) selectedIconSlot.labelBn else selectedIconSlot.labelEn} • ${slotSamples.size} ${if (isBn) "টি ডিজাইন স্যাম্পল" else "Design Samples"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = slateTheme.text
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    slotSamples.forEach { sample ->
                                        val isSampleSelected = activeSampleId == sample.id
                                        val cardShape = RoundedCornerShape(designSpec.smallRadiusDp)
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                viewModel.setIconSlotSample(selectedIconSlot, sample.id)
                                            },
                                            shape = cardShape,
                                            color = Color.Transparent,
                                            modifier = Modifier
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
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                                Text(
                                                    text = sample.localizedName(isBn),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSampleSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSampleSelected) slateTheme.accent else slateTheme.text,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }

                    // 2. Canvas Pen & Tool Icon Style
                    if (iconTabSection == IconTabSection.ALL || iconTabSection == IconTabSection.EDITOR_TOOLS) {
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    s.themeToolIconsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = slateTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    s.themeToolIconsDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = slateTheme.muted
                                )
                                SlateToolIconStyle.entries.forEach { style ->
                                    val sel = settings.toolIconStyle == style
                                    Surface(
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setToolIconStyle(style)
                                        },
                                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                        color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(style.localizedLabel(s), fontWeight = FontWeight.Bold, color = if (sel) slateTheme.accent else slateTheme.text)
                                                Text(style.localizedSubtitle(s), style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
                                            }
                                            CompositionLocalProvider(
                                                LocalThemeCustomization provides customSpec.copy(toolIconStyle = style)
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    SlateToolSvgIcon(SlateToolIconKind.PEN_FOUNTAIN, Modifier.size(28.dp), isSelected = true)
                                                    SlateToolSvgIcon(SlateToolIconKind.HIGHLIGHTER, Modifier.size(28.dp), dynamicColor = Color(0xFFFACC15))
                                                    SlateToolSvgIcon(SlateToolIconKind.ERASER_STROKE, Modifier.size(28.dp))
                                                    SlateToolSvgIcon(SlateToolIconKind.TEXT_STYLE, Modifier.size(28.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2a-extra. Editor Sub-Tools Showcase (Selection Box/Lasso/Stroke, All 7 Pen Nibs, Highlighter, Eraser)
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

                    // 2b. Per-Tool Editor Toolbar Icon Studio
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
                                            s.themeEditorToolIconsDesc,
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

                                // Tool Slot Chips
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    EditorToolbarIconSlot.entries.forEach { tSlot ->
                                        val isSlotSelected = selectedToolSlot == tSlot
                                        val hasOverride = currentToolIconOverrides[tSlot] != null
                                        val firstKind = remember(tSlot) {
                                            EditorToolSampleCatalog.samplesFor(tSlot).first().previewKind
                                        }
                                        val slotShape = RoundedCornerShape(designSpec.smallRadiusDp)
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
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                SlateToolSvgIcon(
                                                    kind = firstKind,
                                                    isSelected = isSlotSelected,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = tSlot.localizedLabel(s),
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

                                val toolSamples = remember(selectedToolSlot) {
                                    EditorToolSampleCatalog.samplesFor(selectedToolSlot)
                                }
                                val activeToolSampleId = currentToolIconOverrides[selectedToolSlot] ?: selectedToolSlot.defaultSampleId
                                Text(
                                    text = "${selectedToolSlot.localizedLabel(s)} • ${toolSamples.size} ${if (isBn) "টি টুল ডিজাইন" else "Tool Designs"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = slateTheme.text
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    toolSamples.forEach { sample ->
                                        val isSampleSelected = activeToolSampleId == sample.id
                                        val cardShape = RoundedCornerShape(designSpec.smallRadiusDp)
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                viewModel.setEditorToolIconSample(selectedToolSlot, sample.id)
                                            },
                                            shape = cardShape,
                                            color = Color.Transparent,
                                            modifier = Modifier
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
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                                    fontWeight = if (isSampleSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSampleSelected) slateTheme.accent else slateTheme.text,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }

                    // 3. Home Screen Launcher App Icon Switcher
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
                                                            .size(44.dp)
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

                ThemeStoreTab.LOOK_AND_FONTS -> {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LookTabSection.entries.forEach { sec ->
                                val active = lookTabSection == sec
                                Surface(
                                    onClick = {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        lookTabSection = sec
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

                    // 1. UI Typography
                    if (lookTabSection == LookTabSection.ALL || lookTabSection == LookTabSection.FONTS_AUDIO) {
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    fontChoice.localizedLabel(s),
                                                    fontFamily = fontChoice.toFontFamily(),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (sel) slateTheme.accent else slateTheme.text
                                                )
                                                Text(
                                                    fontChoice.sample,
                                                    fontFamily = fontChoice.toFontFamily(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = slateTheme.muted
                                                )
                                            }
                                            if (sel) {
                                                ThemedIcon(Icons.Default.Check, null, tint = slateTheme.accent, selected = true, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }

                    // 2. Surface Finish, Glass Opacity & Corner Radius
                    if (lookTabSection == LookTabSection.ALL || lookTabSection == LookTabSection.FOLDERS_LAYOUT) {
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(s.themeSurfaceSectionTitle, style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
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
                                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                Text(st.localizedLabel(s), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (sel) slateTheme.accentFg else slateTheme.text)
                                                Text(st.localizedSubtitle(s), style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.accentFg.copy(alpha = 0.8f) else slateTheme.muted)
                                            }
                                        }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.themeGlassOpacityLabel, style = MaterialTheme.typography.labelMedium)
                                    Text("${(settings.glassOpacity * 100).roundToInt()}%", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = settings.glassOpacity,
                                    onValueChange = { viewModel.setGlassOpacity(it) },
                                    valueRange = 0.45f..1.0f
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.themeCornerScaleLabel, style = MaterialTheme.typography.labelMedium)
                                    Text("${(settings.cornerRadiusScale * 100).roundToInt()}%", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        s.themeCornerPresetsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = slateTheme.muted
                                    )
                                    listOf(
                                        (if (isBn) "তীক্ষ্ণ ০.৫x" else "Sharp 0.5x") to 0.5f,
                                        (if (isBn) "ব্যালেন্সড ১.০x" else "Balanced 1.0x") to 1.0f,
                                        (if (isBn) "রাউন্ডেড ১.৪x" else "Plush 1.4x") to 1.4f
                                    ).forEach { (pLabel, pVal) ->
                                        val isPresetActive = abs(settings.cornerRadiusScale - pVal) < 0.08f
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                recordUndoSnapshot()
                                                viewModel.setCornerRadiusScale(pVal)
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (isPresetActive) slateTheme.dockActiveBg else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (isPresetActive) slateTheme.accent else slateTheme.border)
                                        ) {
                                            Text(
                                                text = pLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isPresetActive) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isPresetActive) slateTheme.accent else slateTheme.text,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                Slider(
                                    value = settings.cornerRadiusScale,
                                    onValueChange = { viewModel.setCornerRadiusScale(it) },
                                    valueRange = 0.4f..1.5f
                                )
                            }
                        }
                    }
                    }

                    // 2b. Button Interior, Glass & Blur Engine
                    if (lookTabSection == LookTabSection.ALL || lookTabSection == LookTabSection.BUTTONS) {
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    s.themeButtonStudioTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = slateTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )

                                // Interactive live button showcase strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val btnShape = RoundedCornerShape(designSpec.smallRadiusDp)
                                    Surface(
                                        onClick = { ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic) },
                                        shape = btnShape,
                                        color = Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .slateStyledSurface(
                                                shape = btnShape,
                                                baseColor = slateTheme.accent,
                                                accentColor = slateTheme.accent,
                                                isAccentFilled = true
                                            )
                                            .slateBorderEffect(
                                                cornerRadiusDp = designSpec.smallRadiusDp,
                                                borderColor = slateTheme.accent,
                                                glowColor = slateTheme.accent,
                                                isHighlighted = true
                                            )
                                    ) {
                                        Text(
                                            text = if (isBn) "প্রাইমারি বাটন" else "Primary Action",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (settings.buttonStyle == SlateButtonStyle.OUTLINE_GHOST) slateTheme.accent else slateTheme.accentFg,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic) },
                                        shape = btnShape,
                                        color = Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .slateStyledSurface(
                                                shape = btnShape,
                                                baseColor = slateTheme.surface2,
                                                accentColor = slateTheme.accent
                                            )
                                            .slateBorderEffect(
                                                cornerRadiusDp = designSpec.smallRadiusDp,
                                                borderColor = slateTheme.border,
                                                glowColor = slateTheme.accent
                                            )
                                    ) {
                                        Text(
                                            text = if (isBn) "গ্লাস কার্ড" else "Surface Card",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = slateTheme.text,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                        )
                                    }
                                }

                                SlateButtonStyle.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { bStyle ->
                                            val sel = settings.buttonStyle == bStyle
                                            val previewShape = RoundedCornerShape(designSpec.smallRadiusDp)
                                            CompositionLocalProvider(
                                                LocalThemeCustomization provides customSpec.copy(buttonStyle = bStyle)
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        recordUndoSnapshot()
                                                        viewModel.setButtonStyle(bStyle)
                                                    },
                                                    shape = previewShape,
                                                    color = Color.Transparent,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .slateStyledSurface(
                                                            shape = previewShape,
                                                            baseColor = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                            accentColor = slateTheme.accent
                                                        )
                                                        .border(
                                                            width = if (sel) 2.dp else 1.dp,
                                                            color = if (sel) slateTheme.accent else slateTheme.border,
                                                            shape = previewShape
                                                        )
                                                ) {
                                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                                        Text(
                                                            bStyle.localizedLabel(s),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (sel) slateTheme.accent else slateTheme.text,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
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
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.themeButtonBlurLabel, style = MaterialTheme.typography.labelMedium)
                                    Text("${(settings.blurIntensity * 100).roundToInt()}%", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = settings.blurIntensity,
                                    onValueChange = { viewModel.setBlurIntensity(it) },
                                    valueRange = 0f..1f
                                )
                            }
                        }
                    }
                    }

                    // 2c. Border, Icon Frame & Tool Selection Ring Studio
                    if (lookTabSection == LookTabSection.ALL || lookTabSection == LookTabSection.BORDERS_TOOLS) {
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    s.themeBorderStudioTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = slateTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )

                                SlateBorderStyle.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { brStyle ->
                                            val sel = settings.borderStyle == brStyle
                                            val brShape = RoundedCornerShape(designSpec.smallRadiusDp)
                                            CompositionLocalProvider(
                                                LocalThemeCustomization provides customSpec.copy(borderStyle = brStyle)
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        recordUndoSnapshot()
                                                        viewModel.setBorderStyle(brStyle)
                                                    },
                                                    shape = brShape,
                                                    color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .slateBorderEffect(
                                                            cornerRadiusDp = designSpec.smallRadiusDp,
                                                            borderColor = slateTheme.border,
                                                            glowColor = slateTheme.accent,
                                                            isHighlighted = sel
                                                        )
                                                ) {
                                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                                        Text(
                                                            brStyle.localizedLabel(s),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (sel) slateTheme.accent else slateTheme.text,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            brStyle.localizedSubtitle(s),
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

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.themeBorderThicknessLabel, style = MaterialTheme.typography.labelMedium)
                                    Text("${"%.1f".format(settings.borderWidthScale)}x", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = settings.borderWidthScale,
                                    onValueChange = { viewModel.setBorderWidthScale(it) },
                                    valueRange = 0.6f..2.2f
                                )

                                HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                Text(s.themeIconFrameLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SlateIconFrameShape.entries.forEach { frameShape ->
                                        val sel = settings.iconFrameShape == frameShape
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                recordUndoSnapshot()
                                                viewModel.setIconFrameShape(frameShape)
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
                                                CompositionLocalProvider(
                                                    LocalThemeCustomization provides customSpec.copy(
                                                        iconFrameShape = frameShape,
                                                        iconPack = SlateIconPack.SOFT_CLAY
                                                    )
                                                ) {
                                                    ThemedIcon(
                                                        imageVector = AppIcons.Folder,
                                                        contentDescription = null,
                                                        tint = if (sel) slateTheme.accent else slateTheme.text,
                                                        selected = sel,
                                                        slot = SlateIconSlot.FOLDER,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Text(
                                                    frameShape.localizedLabel(s),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (sel) slateTheme.accent else slateTheme.text
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                Text(s.themeToolRingLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                SlateToolSelectionRing.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { ring ->
                                            val sel = settings.toolSelectionRing == ring
                                            val rShape = RoundedCornerShape(designSpec.smallRadiusDp)
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    viewModel.setToolSelectionRing(ring)
                                                },
                                                shape = rShape,
                                                color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    ToolRingMiniPreviewBadge(ring = ring)
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            ring.localizedLabel(s),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (sel) slateTheme.accent else slateTheme.text,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            ring.localizedSubtitle(s),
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

                    // 2d. Folder Card Style Studio
                    if (lookTabSection == LookTabSection.ALL || lookTabSection == LookTabSection.FOLDERS_LAYOUT) {
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    s.themeFolderStyleTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = slateTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                SlateFolderStyle.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { fStyle ->
                                            val sel = settings.folderStyle == fStyle
                                            val fShape = RoundedCornerShape(designSpec.smallRadiusDp)
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    viewModel.setFolderStyle(fStyle)
                                                },
                                                shape = fShape,
                                                color = if (sel) slateTheme.dockActiveBg else slateTheme.surface2,
                                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    // Mini visual preview of folder silhouette
                                                    Canvas(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(34.dp)
                                                    ) {
                                                        val w = size.width
                                                        val h = size.height
                                                        val accent = slateTheme.accent
                                                        val surf = slateTheme.solidSurface
                                                        when (fStyle) {
                                                            SlateFolderStyle.CLASSIC_TAB -> {
                                                                drawRoundRect(accent.copy(alpha = 0.85f), topLeft = Offset(0f, 0f), size = Size(w * 0.42f, h * 0.35f), cornerRadius = CornerRadius(6f, 6f))
                                                                drawRoundRect(surf, topLeft = Offset(0f, h * 0.22f), size = Size(w, h * 0.78f), cornerRadius = CornerRadius(10f, 10f))
                                                                drawRoundRect(accent, topLeft = Offset(0f, h * 0.22f), size = Size(w, h * 0.78f), cornerRadius = CornerRadius(10f, 10f), style = Stroke(2f))
                                                            }
                                                            SlateFolderStyle.GLASS_SLEEVE -> {
                                                                drawRoundRect(accent.copy(alpha = 0.18f), size = Size(w, h), cornerRadius = CornerRadius(12f, 12f))
                                                                drawRoundRect(accent, topLeft = Offset(0f, 4f), size = Size(6.dp.toPx(), h - 8f), cornerRadius = CornerRadius(4f, 4f))
                                                                drawRoundRect(slateTheme.border, size = Size(w, h), cornerRadius = CornerRadius(12f, 12f), style = Stroke(1.5f))
                                                            }
                                                            SlateFolderStyle.MINIMAL_CARD -> {
                                                                drawRoundRect(surf, size = Size(w, h), cornerRadius = CornerRadius(10f, 10f))
                                                                drawRoundRect(slateTheme.border, size = Size(w, h), cornerRadius = CornerRadius(10f, 10f), style = Stroke(1.5f))
                                                                drawCircle(accent, radius = 5.dp.toPx(), center = Offset(14.dp.toPx(), h * 0.5f))
                                                            }
                                                            SlateFolderStyle.NEON_HUD -> {
                                                                drawRoundRect(slateTheme.bgBase.copy(alpha = 0.8f), size = Size(w, h), cornerRadius = CornerRadius(8f, 8f))
                                                                drawRoundRect(accent.copy(alpha = 0.35f), size = Size(w, h), cornerRadius = CornerRadius(8f, 8f), style = Stroke(6f))
                                                                drawRoundRect(accent, size = Size(w, h), cornerRadius = CornerRadius(8f, 8f), style = Stroke(2f))
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        fStyle.localizedLabel(s),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (sel) slateTheme.accent else slateTheme.text,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        fStyle.localizedSubtitle(s),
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

                    // 2e. Editor Canvas Background & Global UI Scale (Moved cleanly from Settings)
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    s.themeCanvasScaleTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = slateTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isBn) "এডিটর ক্যানভাস ব্যাকগ্রাউন্ড" else "Editor Canvas Background",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { viewModel.setCanvasBgColorArgb(null) },
                                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                        color = if (settings.canvasBgColorArgb == null) slateTheme.dockActiveBg else slateTheme.surface2,
                                        border = BorderStroke(
                                            if (settings.canvasBgColorArgb == null) 2.dp else 1.dp,
                                            if (settings.canvasBgColorArgb == null) slateTheme.accent else slateTheme.border
                                        )
                                    ) {
                                        Text(
                                            text = if (isBn) "থিম ডিফল্ট" else "Theme",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = slateTheme.text,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                    settings.canvasBgColorArgb?.let { picked ->
                                        Surface(
                                            onClick = { showCanvasBgColorPicker = true },
                                            shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                            color = slateTheme.dockActiveBg,
                                            border = BorderStroke(2.dp, slateTheme.accent)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(picked))
                                                        .border(1.dp, slateTheme.border, CircleShape)
                                                )
                                                Text("#%06X".format(0xFFFFFF and picked), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                    OutlinedButton(onClick = { showCanvasBgColorPicker = true }) {
                                        ThemedIcon(AppIcons.ColorLens, null, tint = slateTheme.accent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(s.colorBoardTitle, style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            "UI Scale: ${(settings.uiScale * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = slateTheme.dockActiveBg,
                                            border = BorderStroke(1.dp, slateTheme.accent.copy(alpha = 0.5f)),
                                            modifier = Modifier.scale(settings.uiScale)
                                        ) {
                                            Text(
                                                text = "Aa Preview",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = slateTheme.accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (kotlin.math.abs(settings.uiScale - 1.0f) > 0.02f) {
                                        TextButton(onClick = { viewModel.setUiScale(1.0f) }) { Text("Reset 100%") }
                                    }
                                }
                                Slider(
                                    value = settings.uiScale,
                                    onValueChange = { viewModel.setUiScale(it) },
                                    valueRange = 0.85f..1.25f
                                )
                            }
                        }
                    }
                    }

                    // 3. Background Patterns & Custom Wallpaper
                    if (lookTabSection == LookTabSection.ALL || lookTabSection == LookTabSection.WALLPAPER) {
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(s.themeWallpaperSectionTitle, style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SlateBgPattern.entries.forEach { pat ->
                                        val sel = settings.bgPattern == pat
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                recordUndoSnapshot()
                                                viewModel.setBgPattern(pat)
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.accent else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                        ) {
                                            Text(
                                                pat.localizedLabel(s),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (sel) slateTheme.accentFg else slateTheme.text,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = slateTheme.border.copy(alpha = 0.5f))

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

                    // 4. Dock Style & Sound / Haptics
                    if (lookTabSection == LookTabSection.ALL || lookTabSection == LookTabSection.FONTS_AUDIO) {
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(s.themeDockAudioTitle, style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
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
                                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                Text(d.localizedLabel(s), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = if (sel) slateTheme.accent else slateTheme.text)
                                                Text(d.localizedSubtitle(s), style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = slateTheme.border.copy(alpha = 0.5f))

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
                                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                Text(prof.localizedLabel(s), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = if (sel) slateTheme.accent else slateTheme.text)
                                                Text(prof.localizedSubtitle(s), style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                ThemeStoreTab.STUDIO -> {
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            importThemeLauncher.launch(arrayOf("*/*"))
                                        }) {
                                            ThemedIcon(AppIcons.FileOpen, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.themeStudioImportBtn)
                                        }
                                    }
                                }

                                if (editingCustomId == null && customBundles.size >= SlateCustomThemeBundle.MAX_CUSTOM_BUNDLES) {
                                    Surface(
                                        shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                        color = slateTheme.dockActiveBg,
                                        border = BorderStroke(1.dp, slateTheme.accent.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = s.themeStudioLimitWarning,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = slateTheme.accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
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
                                        Text(
                                            s.themeSyncHarmonyLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = slateTheme.text
                                        )
                                        Text(
                                            s.themeSyncHarmonyDesc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = slateTheme.muted
                                        )
                                    }
                                    Switch(
                                        checked = syncLightDarkHarmony,
                                        onCheckedChange = { syncLightDarkHarmony = it }
                                    )
                                }

                                Text(s.themeStudioPaletteLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioColorPill(StudioColorSlot.ACCENT.localizedLabel(s), studioAccent) {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeColorSlot = StudioColorSlot.ACCENT
                                    }
                                    StudioColorPill(StudioColorSlot.SECONDARY.localizedLabel(s), studioSecondary) {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeColorSlot = StudioColorSlot.SECONDARY
                                    }
                                    StudioColorPill(StudioColorSlot.BORDER.localizedLabel(s), if (studioBorderCustom) studioBorderColor else studioAccent) {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeColorSlot = StudioColorSlot.BORDER
                                    }
                                    StudioColorPill(StudioColorSlot.BG_LIGHT.localizedLabel(s), studioBgLight) {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeColorSlot = StudioColorSlot.BG_LIGHT
                                    }
                                    StudioColorPill(StudioColorSlot.BG_DARK.localizedLabel(s), studioBgDark) {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeColorSlot = StudioColorSlot.BG_DARK
                                    }
                                    StudioColorPill(StudioColorSlot.SURFACE_LIGHT.localizedLabel(s), studioSurfLight) {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeColorSlot = StudioColorSlot.SURFACE_LIGHT
                                    }
                                    StudioColorPill(StudioColorSlot.SURFACE_DARK.localizedLabel(s), studioSurfDark) {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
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

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.themeStudioCardRadius, style = MaterialTheme.typography.labelMedium)
                                    Text("${studioCardRadius.roundToInt()} dp", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(value = studioCardRadius, onValueChange = { studioCardRadius = it }, valueRange = 6f..26f)

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.themeStudioDockRadius, style = MaterialTheme.typography.labelMedium)
                                    Text("${studioDockRadius.roundToInt()} dp", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(value = studioDockRadius, onValueChange = { studioDockRadius = it }, valueRange = 8f..28f)

                                HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                // Active Styles Summary (reads directly from Icons & Look tabs; no duplicate pickers!)
                                val summaryShape = RoundedCornerShape(designSpec.smallRadiusDp)
                                Surface(
                                    shape = summaryShape,
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .slateStyledSurface(
                                            shape = summaryShape,
                                            baseColor = slateTheme.surface2,
                                            accentColor = slateTheme.accent
                                        )
                                        .slateBorderEffect(
                                            cornerRadiusDp = designSpec.smallRadiusDp,
                                            borderColor = slateTheme.border,
                                            glowColor = slateTheme.accent
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = s.themeActiveStylesSummaryTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = slateTheme.accent
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                settings.iconPack.localizedLabel(s),
                                                settings.toolIconStyle.localizedLabel(s),
                                                settings.uiFont.localizedLabel(s),
                                                settings.surfaceStyle.localizedLabel(s),
                                                settings.buttonStyle.localizedLabel(s),
                                                settings.borderStyle.localizedLabel(s),
                                                settings.folderStyle.localizedLabel(s),
                                                settings.bgPattern.localizedLabel(s),
                                                settings.dockStyle.localizedLabel(s),
                                                settings.toolSelectionRing.localizedLabel(s)
                                            ).forEach { chipLabel ->
                                                Surface(
                                                    shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                                    color = slateTheme.dockBg,
                                                    border = BorderStroke(1.dp, slateTheme.border.copy(alpha = 0.6f))
                                                ) {
                                                    Text(
                                                        text = chipLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = slateTheme.text,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    activeTab = ThemeStoreTab.ICONS
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("${s.themeEditInTabBtn}: ${s.themeTabIcons}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    activeTab = ThemeStoreTab.LOOK_AND_FONTS
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("${s.themeEditInTabBtn}: ${s.themeTabLookFonts}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                                Text(s.themeStudioLivePreview, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                val draftBundle = buildStudioDraftBundle()
                                val draftPreset = draftBundle.toSlateThemePreset()
                                val draftPack = SlateStorePack(
                                    themeId = draftBundle.id,
                                    author = draftBundle.author,
                                    tagline = "${draftBundle.iconPack.localizedLabel(s)} • ${draftBundle.uiFont.localizedLabel(s)}",
                                    iconPack = draftBundle.iconPack,
                                    toolIconStyle = draftBundle.toolIconStyle,
                                    uiFont = draftBundle.uiFont,
                                    surfaceStyle = draftBundle.surfaceStyle,
                                    bgPattern = draftBundle.bgPattern,
                                    dockStyle = draftBundle.dockStyle
                                )
                                ThemePackCanvasPreview(
                                    preset = draftPreset,
                                    pack = draftPack,
                                    resolved = resolveSlateTheme(
                                        draftPreset,
                                        isDark = slateTheme.isDark,
                                        highContrast = false,
                                        surfaceStyle = draftPack.surfaceStyle
                                    ),
                                    spec = designThemeSpecFor(
                                        draftPreset,
                                        dockStyle = draftPack.dockStyle,
                                        surfaceStyle = draftPack.surfaceStyle
                                    ),
                                    badgeText = draftPreset.badge.uppercase(),
                                    iconPackLabel = draftPack.iconPack.localizedLabel(s),
                                    isDarkPreview = slateTheme.isDark
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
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
                                    TextButton(onClick = {
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        resetStudioEditingMetadata()
                                    }) {
                                        Text(s.themeStudioCancelEdit)
                                    }
                                }
                            }
                        }
                    }

                    if (customBundles.isNotEmpty()) {
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        s.themeStudioSavedPacks(customBundles.size, SlateCustomThemeBundle.MAX_CUSTOM_BUNDLES),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    customBundles.forEach { bundle ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(designSpec.smallRadiusDp))
                                                .background(slateTheme.surface2)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(bundle.accentColor))
                                                )
                                                Column {
                                                    Text(bundle.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${bundle.iconPack.localizedLabel(s)} • ${bundle.uiFont.localizedLabel(s)}", style = MaterialTheme.typography.labelSmall, color = slateTheme.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                TextButton(onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    recordUndoSnapshot()
                                                    viewModel.applyCustomThemeBundle(bundle)
                                                }) {
                                                    Text(s.themeStudioApplyBtn)
                                                }
                                                IconButton(onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    loadBundleIntoStudio(bundle)
                                                }) {
                                                    ThemedIcon(AppIcons.Tune, contentDescription = "Edit")
                                                }
                                                IconButton(onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    pendingExportBundle = bundle
                                                    exportThemeLauncher.launch(SlateCustomThemeBundle.sanitizeFileName(bundle.name))
                                                }) {
                                                    ThemedIcon(AppIcons.Share, contentDescription = s.themeStudioExport)
                                                }
                                                IconButton(onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    if (editingCustomId == bundle.id) {
                                                        resetStudioEditingMetadata()
                                                    }
                                                    viewModel.deleteCustomThemeBundle(bundle.id)
                                                }) {
                                                    ThemedIcon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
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
private fun DualScreenThemeLivePreview(
    s: AppStrings,
    settings: AppSettings,
    isFixed: Boolean,
    canUndo: Boolean,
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

    val cardShape = RoundedCornerShape(designSpec.cardRadiusDp)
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Top Control Bar: Theme Name + Contrast + Undo + Fixed/Off Toggle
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
                                text = "${if (contrastOk) s.themeContrastOkLabel else s.themeContrastLowLabel} ${"%.1f".format(contrastRatio)}:1",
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
                            text = "${settings.surfaceStyle.localizedLabel(s)} • ${settings.uiFont.localizedLabel(s)}",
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
                        text = if (isFixed) "${s.themePreviewFixed}: ON" else "${s.themePreviewOff} • ${s.themePreviewFixed}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isFixed) slateTheme.accentFg else slateTheme.text,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }

            if (isFixed) {
                // Dual Side-by-Side Mini Screens: Home Page (Left) + PDF Editor (Right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeScreenMiniPreview(
                        s = s,
                        settings = settings,
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                    PdfEditorMiniPreview(
                        s = s,
                        settings = settings,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Light / Dark / Auto Switcher + Material You Pill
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
                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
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
            .height(106.dp)
            .clip(frameShape)
            .background(slateTheme.bgBase)
            .border(1.dp, slateTheme.border, frameShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (customSpec.surfaceStyle == SlateSurfaceStyle.AMOLED_PURE && slateTheme.isDark) {
                drawRect(color = Color.Black)
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(slateTheme.accent.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(w * 0.16f, h * 0.18f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.16f, h * 0.18f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(slateTheme.secondary.copy(alpha = 0.15f), Color.Transparent),
                        center = Offset(w * 0.86f, h * 0.84f),
                        radius = w * 0.60f
                    ),
                    radius = w * 0.60f,
                    center = Offset(w * 0.86f, h * 0.84f)
                )
            }
            when (customSpec.bgPattern) {
                SlateBgPattern.DOT_MATRIX -> {
                    val step = 10.dp.toPx()
                    var x = step * 0.5f
                    while (x < w) {
                        var y = step * 0.5f
                        while (y < h) {
                            drawCircle(slateTheme.accent.copy(alpha = 0.22f), 0.9.dp.toPx(), Offset(x, y))
                            y += step
                        }
                        x += step
                    }
                }
                SlateBgPattern.BLUEPRINT_GRID -> {
                    val step = 12.dp.toPx()
                    val col = slateTheme.accent.copy(alpha = 0.16f)
                    var x = 0f
                    while (x < w) { drawLine(col, Offset(x, 0f), Offset(x, h), 0.7f); x += step }
                    var y = 0f
                    while (y < h) { drawLine(col, Offset(0f, y), Offset(w, y), 0.7f); y += step }
                }
                SlateBgPattern.SOFT_PAPER -> {
                    val step = 8.dp.toPx()
                    val col = slateTheme.text.copy(alpha = if (slateTheme.isDark) 0.08f else 0.045f)
                    var y = step
                    while (y < h) { drawLine(col, Offset(0f, y), Offset(w, y), 0.7f); y += step }
                }
                else -> Unit
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Mini top header pill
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
                    ThemedIcon(Icons.Default.Search, null, tint = slateTheme.accent, modifier = Modifier.size(9.dp))
                }
            }

            // Mini Folder Card showing active folderStyle, surfaceStyle, buttonStyle, borderStyle
            val folderShape = RoundedCornerShape((designSpec.smallRadiusDp.value * 0.65f).coerceIn(4f, 12f).dp)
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
                        cornerRadiusDp = (designSpec.smallRadiusDp.value * 0.65f).coerceIn(4f, 12f).dp,
                        borderColor = slateTheme.border,
                        glowColor = slateTheme.accent
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (customSpec.folderStyle == SlateFolderStyle.GLASS_SLEEVE) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(16.dp)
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
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = slateTheme.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = settings.folderStyle.localizedLabel(s),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.sp,
                            color = slateTheme.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Mini Bottom Navigation Bar reflecting dockStyle
            val dockShape = when (settings.dockStyle) {
                SlateDockStyle.FLOATING_PILL -> RoundedCornerShape(999.dp)
                SlateDockStyle.SLIM_RAIL -> RoundedCornerShape(8.dp)
                SlateDockStyle.CLASSIC_BAR -> RoundedCornerShape(4.dp)
            }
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
                    ThemedIcon(AppIcons.NavHomeOutline, null, tint = slateTheme.accent, selected = true, modifier = Modifier.size(13.dp))
                    ThemedIcon(AppIcons.NavRecentClock, null, tint = slateTheme.muted, selected = false, modifier = Modifier.size(13.dp))
                    ThemedIcon(AppIcons.NavStarOutline, null, tint = slateTheme.muted, selected = false, modifier = Modifier.size(13.dp))
                    ThemedIcon(AppIcons.SettingsSliders, null, tint = slateTheme.muted, selected = false, modifier = Modifier.size(13.dp))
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
            .height(106.dp)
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
            // Mini top editor bar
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

            // Mini PDF page canvas with ruled lines + ink + highlighter stroke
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
                    // Highlighter ribbon
                    drawLine(
                        color = hlColor,
                        start = Offset(w * 0.14f, h * 0.42f),
                        end = Offset(w * 0.62f, h * 0.42f),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Pen stroke curve
                    val p = Path().apply {
                        moveTo(w * 0.16f, h * 0.68f)
                        quadraticTo(w * 0.38f, h * 0.24f, w * 0.58f, h * 0.64f)
                        quadraticTo(w * 0.72f, h * 0.84f, w * 0.86f, h * 0.42f)
                    }
                    drawPath(p, color = penColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            // Live Mini Bottom Editor Toolbar syncing sub-tools & selection ring
            val dockShape = when (settings.dockStyle) {
                SlateDockStyle.FLOATING_PILL -> RoundedCornerShape(999.dp)
                SlateDockStyle.SLIM_RAIL -> RoundedCornerShape(8.dp)
                SlateDockStyle.CLASSIC_BAR -> RoundedCornerShape(4.dp)
            }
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
                    SlateToolSvgIcon(selectIconKind, Modifier.size(16.dp))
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
                            modifier = Modifier.size(16.dp),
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
                        modifier = Modifier.size(16.dp),
                        dynamicColor = Color(settings.hlColorArgb),
                        highlighterMode = activeHlMode
                    )
                    SlateToolSvgIcon(
                        kind = if (settings.eraserIsPixel) SlateToolIconKind.ERASER_PIXEL else SlateToolIconKind.ERASER_STROKE,
                        modifier = Modifier.size(16.dp)
                    )
                    SlateToolSvgIcon(SlateToolIconKind.TEXT_STYLE, Modifier.size(16.dp), textGlyphSize = 9.sp)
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
            // 1. Selection Sub-Tools: Box / Lasso / Stroke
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

            // 2. All 7 Pen Nibs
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

            // 3. Highlighter Modes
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

            // 4. Eraser Sub-Tools: Stroke vs Pixel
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
private fun ThemePackCanvasPreview(
    preset: SlateThemePreset,
    pack: SlateStorePack,
    resolved: com.example.ui.theme.ResolvedSlateTheme,
    spec: com.example.ui.theme.DesignThemeSpec,
    badgeText: String,
    iconPackLabel: String,
    isDarkPreview: Boolean
) {
    val p = resolved.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape((spec.cardRadiusDp - 3.dp).coerceAtLeast(6.dp)))
            .border(1.dp, resolved.border, RoundedCornerShape((spec.cardRadiusDp - 3.dp).coerceAtLeast(6.dp)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (pack.surfaceStyle == SlateSurfaceStyle.AMOLED_PURE && isDarkPreview) {
                drawRect(color = Color.Black)
            } else if (p.bgType == SlateBgType.LINEAR) {
                val rad = (p.linearAngleDeg - 90f) * (PI / 180.0)
                val dx = cos(rad).toFloat() * w * 0.55f
                val dy = sin(rad).toFloat() * h * 0.55f
                val c = Offset(w * 0.5f, h * 0.5f)
                val stops = buildList {
                    add(Color(p.glow1))
                    p.linearMid?.let { add(Color(it)) }
                    add(Color(p.glow2))
                }
                drawRect(brush = Brush.linearGradient(stops, start = Offset(c.x - dx, c.y - dy), end = Offset(c.x + dx, c.y + dy)))
            } else {
                drawRect(color = resolved.bgBase)
                val r = max(w, h) * 0.72f
                drawRect(brush = Brush.radialGradient(listOf(Color(p.glow1).copy(alpha = p.glow1Alpha * 1.4f), Color.Transparent), center = Offset(w * p.glow1X, h * p.glow1Y), radius = r))
                drawRect(brush = Brush.radialGradient(listOf(Color(p.glow2).copy(alpha = p.glow2Alpha * 1.4f), Color.Transparent), center = Offset(w * p.glow2X, h * p.glow2Y), radius = r))
            }
            if (pack.bgPattern == SlateBgPattern.DOT_MATRIX) {
                val step = 18.dp.toPx()
                var x = step * 0.5f
                while (x < w) {
                    var y = step * 0.5f
                    while (y < h) {
                        drawCircle(resolved.accent.copy(alpha = 0.2f), 1.2.dp.toPx(), Offset(x, y))
                        y += step
                    }
                    x += step
                }
            } else if (pack.bgPattern == SlateBgPattern.BLUEPRINT_GRID) {
                val step = 20.dp.toPx()
                val col = resolved.accent.copy(alpha = 0.16f)
                var x = 0f
                while (x < w) { drawLine(col, Offset(x, 0f), Offset(x, h), 0.8f); x += step }
                var y = 0f
                while (y < h) { drawLine(col, Offset(0f, y), Offset(w, y), 0.8f); y += step }
            } else if (pack.bgPattern == SlateBgPattern.SOFT_PAPER) {
                val step = 12.dp.toPx()
                val col = resolved.text.copy(alpha = if (isDarkPreview) 0.08f else 0.045f)
                var y = step
                while (y < h) { drawLine(col, Offset(0f, y), Offset(w, y), 0.9f); y += step }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = resolved.accent,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = resolved.accentFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = preset.name,
                    fontFamily = pack.uiFont.toFontFamily(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = resolved.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${pack.author} • $iconPackLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = resolved.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = resolved.dockBg,
                shape = RoundedCornerShape(spec.toolbarRadiusDp),
                border = BorderStroke(1.dp, resolved.dockBorder)
            ) {
                CompositionLocalProvider(
                    LocalSlateTheme provides resolved,
                    LocalThemeCustomization provides ThemeCustomizationSpec(
                        iconPack = pack.iconPack,
                        toolIconStyle = pack.toolIconStyle,
                        uiFont = pack.uiFont,
                        surfaceStyle = pack.surfaceStyle,
                        bgPattern = pack.bgPattern,
                        dockStyle = pack.dockStyle
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ThemedIcon(AppIcons.Folder, null, selected = true, modifier = Modifier.size(18.dp))
                        SlateToolSvgIcon(SlateToolIconKind.PEN_BALLPOINT, Modifier.size(20.dp), isSelected = true)
                        SlateToolSvgIcon(SlateToolIconKind.HIGHLIGHTER, Modifier.size(20.dp), dynamicColor = resolved.secondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeStorePackCard(
    s: AppStrings,
    preset: SlateThemePreset,
    pack: SlateStorePack,
    isDarkPreview: Boolean,
    isSelected: Boolean,
    isCustom: Boolean,
    onApplyFullPack: () -> Unit,
    onApplyColorsOnly: () -> Unit,
    onEditCustom: (() -> Unit)? = null,
    onExportCustom: (() -> Unit)? = null,
    onDeleteCustom: (() -> Unit)? = null
) {
    val resolved = remember(preset.id, isDarkPreview, pack.surfaceStyle) {
        resolveSlateTheme(preset, isDark = isDarkPreview, highContrast = false, surfaceStyle = pack.surfaceStyle)
    }
    val spec = remember(preset.id, pack.dockStyle, pack.surfaceStyle) {
        designThemeSpecFor(preset, dockStyle = pack.dockStyle, surfaceStyle = pack.surfaceStyle)
    }

    Surface(
        shape = RoundedCornerShape(spec.cardRadiusDp),
        color = resolved.solidSurface,
        border = BorderStroke(if (isSelected) 2.2.dp else 1.dp, if (isSelected) resolved.accent else resolved.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ThemePackCanvasPreview(
                preset = preset,
                pack = pack,
                resolved = resolved,
                spec = spec,
                badgeText = if (isSelected) s.themeActivePack else preset.badge.uppercase(),
                iconPackLabel = pack.iconPack.localizedLabel(s),
                isDarkPreview = isDarkPreview
            )

            Text(
                text = pack.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = resolved.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onApplyFullPack,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = resolved.accent,
                        contentColor = resolved.accentFg
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isSelected) s.themeReapplyFullPack else s.themeApplyFullPack, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onApplyColorsOnly,
                    border = BorderStroke(1.dp, resolved.border)
                ) {
                    Text(s.themeColorsOnly, color = resolved.text, maxLines = 1)
                }
                if (isCustom && onEditCustom != null) {
                    IconButton(onClick = onEditCustom) {
                        ThemedIcon(AppIcons.Tune, contentDescription = "Edit", tint = resolved.text)
                    }
                }
                if (isCustom && onExportCustom != null) {
                    IconButton(onClick = onExportCustom) {
                        ThemedIcon(AppIcons.Share, contentDescription = s.themeStudioExport, tint = resolved.text)
                    }
                }
                if (isCustom && onDeleteCustom != null) {
                    IconButton(onClick = onDeleteCustom) {
                        ThemedIcon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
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
