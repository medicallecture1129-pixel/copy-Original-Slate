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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateBgType
import com.example.data.preferences.SlateCustomThemeBundle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateLauncherIconStyle
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateStorePack
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemeCategory
import com.example.data.preferences.SlateThemePreset
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.ThemeStoreCatalog
import com.example.data.preferences.localizedLabel
import com.example.data.preferences.localizedSubtitle
import com.example.ui.components.ColorPickerDialog
import com.example.ui.theme.AppCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.ThemeCustomizationSpec
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.designThemeSpecFor
import com.example.ui.theme.resolveSlateTheme
import com.example.ui.theme.slateThemeBackground
import com.example.ui.theme.toFontFamily
import com.example.viewmodel.MainViewModel
import kotlin.math.PI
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
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveableEnum(SlateThemeCategory.ALL)
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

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
    var studioIconPack by rememberSaveableEnum(settings.iconPack)
    var studioToolStyle by rememberSaveableEnum(settings.toolIconStyle)
    var studioFont by rememberSaveableEnum(settings.uiFont)
    var studioSurface by rememberSaveableEnum(settings.surfaceStyle)
    var studioPattern by rememberSaveableEnum(settings.bgPattern)
    var studioDock by rememberSaveableEnum(settings.dockStyle)
    var editingCustomId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeColorSlot by remember { mutableStateOf<StudioColorSlot?>(null) }

    fun loadBundleIntoStudio(bundle: SlateCustomThemeBundle) {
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
        studioIconPack = bundle.iconPack
        studioToolStyle = bundle.toolIconStyle
        studioFont = bundle.uiFont
        studioSurface = bundle.surfaceStyle
        studioPattern = bundle.bgPattern
        studioDock = bundle.dockStyle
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
            iconPack = studioIconPack,
            toolIconStyle = studioToolStyle,
            uiFont = studioFont,
            surfaceStyle = studioSurface,
            bgPattern = studioPattern,
            dockStyle = studioDock
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        contentColor = slateTheme.text,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(14.dp),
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

            // Shared Live Studio Preview Header across tabs
            item {
                LiveThemeShowcaseBanner(
                    s = s,
                    settings = settings,
                    onModeChange = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        viewModel.setThemeMode(it)
                    },
                    onToggleMaterialYou = {
                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                        viewModel.setDynamicMaterialYou(it)
                    }
                )
            }

            when (activeTab) {
                ThemeStoreTab.THEMES -> {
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
                                    viewModel.applyThemeStorePack(pack)
                                },
                                onApplyColorsOnly = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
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
                    // 1. UI Icon Packs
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

                    // 2. Canvas Pen & Tool Icon Style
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

                    // 3. Home Screen Launcher App Icon Switcher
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

                ThemeStoreTab.LOOK_AND_FONTS -> {
                    // 1. UI Typography
                    item {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(s.themeUiFontTitle, style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                SlateUiFont.entries.forEach { fontChoice ->
                                    val sel = settings.uiFont == fontChoice
                                    Surface(
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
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

                    // 2. Surface Finish, Glass Opacity & Corner Radius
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
                                Slider(
                                    value = settings.cornerRadiusScale,
                                    onValueChange = { viewModel.setCornerRadiusScale(it) },
                                    valueRange = 0.4f..1.5f
                                )
                            }
                        }
                    }

                    // 3. Background Patterns & Custom Wallpaper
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
                                }
                            }
                        }
                    }

                    // 4. Dock Style & Sound / Haptics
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

                                Text(s.themeStudioBundledStyles, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SlateIconPack.entries.forEach { p ->
                                        val sel = studioIconPack == p
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                studioIconPack = p
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.accent else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                        ) {
                                            Text(p.localizedLabel(s), style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.accentFg else slateTheme.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        }
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SlateToolIconStyle.entries.forEach { tStyle ->
                                        val sel = studioToolStyle == tStyle
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                studioToolStyle = tStyle
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.accent else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                        ) {
                                            Text(tStyle.localizedLabel(s), style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.accentFg else slateTheme.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        }
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SlateUiFont.entries.forEach { f ->
                                        val sel = studioFont == f
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                studioFont = f
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.secondary else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.secondary else slateTheme.border)
                                        ) {
                                            Text(f.localizedLabel(s), style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.secondaryFg else slateTheme.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        }
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SlateSurfaceStyle.entries.forEach { surf ->
                                        val sel = studioSurface == surf
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                studioSurface = surf
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.accent else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                        ) {
                                            Text(surf.localizedLabel(s), style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.accentFg else slateTheme.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        }
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SlateBgPattern.entries.forEach { pat ->
                                        val sel = studioPattern == pat
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                studioPattern = pat
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.secondary else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.secondary else slateTheme.border)
                                        ) {
                                            Text(pat.localizedLabel(s), style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.secondaryFg else slateTheme.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        }
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SlateDockStyle.entries.forEach { dk ->
                                        val sel = studioDock == dk
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                studioDock = dk
                                            },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.accent else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                        ) {
                                            Text(dk.localizedLabel(s), style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.accentFg else slateTheme.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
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
                    }
                    StudioColorSlot.SECONDARY -> studioSecondary = chosen
                    StudioColorSlot.BORDER -> {
                        studioBorderColor = chosen
                        studioBorderCustom = true
                    }
                    StudioColorSlot.BG_LIGHT -> studioBgLight = chosen
                    StudioColorSlot.BG_DARK -> studioBgDark = chosen
                    StudioColorSlot.SURFACE_LIGHT -> studioSurfLight = chosen
                    StudioColorSlot.SURFACE_DARK -> studioSurfDark = chosen
                }
                activeColorSlot = null
            },
            onDismiss = { activeColorSlot = null }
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
private fun LiveThemeShowcaseBanner(
    s: AppStrings,
    settings: AppSettings,
    onModeChange: (ThemeMode) -> Unit,
    onToggleMaterialYou: (Boolean) -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slateTheme.preset.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = slateTheme.accent
                    )
                    Text(
                        text = "${settings.surfaceStyle.localizedLabel(s)} • ${settings.uiFont.localizedLabel(s)} • ${settings.dockStyle.localizedLabel(s)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = slateTheme.muted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SlateToolSvgIcon(SlateToolIconKind.PEN_FOUNTAIN, Modifier.size(26.dp), isSelected = true)
                    SlateToolSvgIcon(SlateToolIconKind.HIGHLIGHTER, Modifier.size(26.dp), dynamicColor = Color(0xFFFACC15))
                    ThemedIcon(AppIcons.Folder, null, selected = true, modifier = Modifier.size(22.dp))
                }
            }

            // Light / Dark / System quick switcher
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        border = BorderStroke(if (sel) 1.6.dp else 1.dp, if (sel) slateTheme.accent else slateTheme.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThemedIcon(icon, null, tint = if (sel) slateTheme.accent else slateTheme.muted, selected = sel, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) slateTheme.accent else slateTheme.text)
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.themeMaterialYouTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (settings.dynamicMaterialYou) s.themeMaterialYouActiveNote else s.themeMaterialYouDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.dynamicMaterialYou) slateTheme.accent else slateTheme.muted
                        )
                    }
                    Switch(checked = settings.dynamicMaterialYou, onCheckedChange = onToggleMaterialYou)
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
