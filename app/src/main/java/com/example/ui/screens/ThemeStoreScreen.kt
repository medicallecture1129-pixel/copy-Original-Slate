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
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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

private enum class ThemeStoreTab(val title: String) {
    THEMES("Themes"),
    ICONS("Icons"),
    LOOK_AND_FONTS("Look & Fonts"),
    STUDIO("Studio")
}

private enum class StudioColorSlot(val label: String) {
    ACCENT("Accent Color"),
    SECONDARY("Secondary Color"),
    BG_LIGHT("Light Canvas Bg"),
    BG_DARK("Dark Canvas Bg"),
    SURFACE_LIGHT("Light Card Surface"),
    SURFACE_DARK("Dark Card Surface")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeStoreScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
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

    var activeTab by remember { mutableStateOf(ThemeStoreTab.THEMES) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SlateThemeCategory.ALL) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Custom theme studio draft state
    var studioName by remember { mutableStateOf("My Galaxy Studio") }
    var studioBadge by remember { mutableStateOf("Custom Pack") }
    var studioAccent by remember { mutableIntStateOf(0xFF2563EB.toInt()) }
    var studioSecondary by remember { mutableIntStateOf(0xFF10B981.toInt()) }
    var studioBgLight by remember { mutableIntStateOf(0xFFF3F6FC.toInt()) }
    var studioBgDark by remember { mutableIntStateOf(0xFF0A0E1A.toInt()) }
    var studioSurfLight by remember { mutableIntStateOf(0xFFFFFFFF.toInt()) }
    var studioSurfDark by remember { mutableIntStateOf(0xFF151C2F.toInt()) }
    var studioCardRadius by remember { mutableFloatStateOf(18f) }
    var studioDockRadius by remember { mutableFloatStateOf(22f) }
    var studioLinearBg by remember { mutableStateOf(false) }
    var studioIconPack by remember { mutableStateOf(settings.iconPack) }
    var studioToolStyle by remember { mutableStateOf(settings.toolIconStyle) }
    var studioFont by remember { mutableStateOf(settings.uiFont) }
    var studioSurface by remember { mutableStateOf(settings.surfaceStyle) }
    var studioPattern by remember { mutableStateOf(settings.bgPattern) }
    var studioDock by remember { mutableStateOf(settings.dockStyle) }
    var editingCustomId by remember { mutableStateOf<String?>(null) }
    var activeColorSlot by remember { mutableStateOf<StudioColorSlot?>(null) }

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

    fun buildStudioDraftBundle(): SlateCustomThemeBundle {
        val id = editingCustomId ?: "custom-${System.currentTimeMillis()}"
        return SlateCustomThemeBundle(
            id = id,
            name = studioName.trim().ifBlank { "My SLATE Theme" },
            badge = studioBadge.trim().ifBlank { "Custom Studio" },
            author = "You",
            bgBaseLight = studioBgLight,
            bgBaseDark = studioBgDark,
            glow1 = studioAccent,
            glow2 = studioSecondary,
            surfaceLight = studioSurfLight,
            surfaceDark = studioSurfDark,
            borderColor = studioAccent,
            accentColor = studioAccent,
            secondaryColor = studioSecondary,
            isLinearBg = studioLinearBg,
            cardRadiusDp = studioCardRadius,
            btnRadiusDp = (studioCardRadius * 0.68f).coerceIn(4f, 20f),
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
                                "SLATE Theme Store",
                                color = slateTheme.text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${slateTheme.preset.name} • ${settings.iconPack.label}",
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
                                contentDescription = "Reset Theme Store",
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
                                    text = tab.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium
                                )
                            }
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
            // Shared Live Studio Preview Header across tabs
            item {
                LiveThemeShowcaseBanner(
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
                                    placeholder = { Text("Search themes (OLED, Glass, Cyber, Paper...)") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear")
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
                                    listOf(
                                        SlateThemeCategory.ALL to "All (${allThemes.size})",
                                        SlateThemeCategory.MINIMAL to "One UI & Minimal",
                                        SlateThemeCategory.AMOLED to "AMOLED",
                                        SlateThemeCategory.PAPER to "Paper Study",
                                        SlateThemeCategory.CYBER to s.themeCatCyber,
                                        SlateThemeCategory.AURORA to s.themeCatAurora,
                                        SlateThemeCategory.NEBULA to s.themeCatNebula,
                                        SlateThemeCategory.SOLAR to s.themeCatSolar,
                                        SlateThemeCategory.CUSTOM to "My Studio (${customBundles.size})"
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
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("No themes matched", style = MaterialTheme.typography.titleSmall)
                                    OutlinedButton(onClick = { activeTab = ThemeStoreTab.STUDIO }) {
                                        Text("Create Custom Theme in Studio")
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredThemes.size) { idx ->
                            val preset = filteredThemes[idx]
                            val customBundle = customBundles.find { it.id == preset.id }
                            val pack = remember(preset.id, customBundle) {
                                if (customBundle != null) {
                                    SlateStorePack(
                                        themeId = customBundle.id,
                                        author = customBundle.author,
                                        tagline = "${customBundle.iconPack.label} • ${customBundle.uiFont.label}",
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
                                        editingCustomId = bundle.id
                                        studioName = bundle.name
                                        studioBadge = bundle.badge
                                        studioAccent = bundle.accentColor
                                        studioSecondary = bundle.secondaryColor
                                        studioBgLight = bundle.bgBaseLight
                                        studioBgDark = bundle.bgBaseDark
                                        studioSurfLight = bundle.surfaceLight
                                        studioSurfDark = bundle.surfaceDark
                                        studioCardRadius = bundle.cardRadiusDp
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
                                },
                                onExportCustom = customBundle?.let { bundle ->
                                    {
                                        pendingExportBundle = bundle
                                        exportThemeLauncher.launch("${bundle.name.replace(" ", "_")}.slatetheme")
                                    }
                                },
                                onDeleteCustom = customBundle?.let { bundle ->
                                    { viewModel.deleteCustomThemeBundle(bundle.id) }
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
                                    "1. App UI Icon Packs",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = slateTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Changes navigation bar, folder, settings, and editor button icon styles everywhere.",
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
                                                    Text(pack.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = if (sel) slateTheme.accent else slateTheme.text)
                                                    Text(pack.subtitle, style = MaterialTheme.typography.labelSmall, color = slateTheme.muted, maxLines = 2)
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
                                    "2. PDF Editor Canvas Tool Icons",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = slateTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Customizes Pens, Highlighter, Eraser, Shapes, and Text tools on the floating dock.",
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
                                                Text(style.label, fontWeight = FontWeight.Bold, color = if (sel) slateTheme.accent else slateTheme.text)
                                                Text(style.subtitle, style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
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
                                    "3. Home Screen App Icon",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = slateTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Switch the SLATE launcher icon on your Android home screen (Samsung / Pixel / OneUI style).",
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
                                            val previewRes = when (launcherStyle) {
                                                SlateLauncherIconStyle.DEFAULT_SLATE -> R.mipmap.ic_launcher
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
                                                    Image(
                                                        painter = painterResource(previewRes),
                                                        contentDescription = launcherStyle.label,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            launcherStyle.label,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (sel) slateTheme.accent else slateTheme.text,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            launcherStyle.subtitle,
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
                                Text("UI Font Family (Bangla & English)", style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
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
                                                    fontChoice.label,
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
                                                Icon(Icons.Default.Check, null, tint = slateTheme.accent)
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
                                Text("Surface Finish, Glass & Corners", style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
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
                                                Text(st.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (sel) slateTheme.accentFg else slateTheme.text)
                                                Text(st.subtitle, style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.accentFg.copy(alpha = 0.8f) else slateTheme.muted)
                                            }
                                        }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Card Transparency / Glass", style = MaterialTheme.typography.labelMedium)
                                    Text("${(settings.glassOpacity * 100).roundToInt()}%", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = settings.glassOpacity,
                                    onValueChange = { viewModel.setGlassOpacity(it) },
                                    valueRange = 0.45f..1.0f
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Corner Roundness Scale", style = MaterialTheme.typography.labelMedium)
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
                                Text("Wallpaper & Background Pattern", style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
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
                                                pat.label,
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
                                            wallpaperPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(AppIcons.Image, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (settings.customWallpaperPath != null) "Change Wallpaper" else "Pick Gallery Wallpaper")
                                    }
                                    if (settings.customWallpaperPath != null) {
                                        OutlinedButton(onClick = { viewModel.clearCustomWallpaper() }) {
                                            Text("Remove")
                                        }
                                    }
                                }
                                if (settings.customWallpaperPath != null) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Wallpaper Dimming Overlay", style = MaterialTheme.typography.labelMedium)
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
                                Text("Toolbar Dock & Tactile Audio", style = MaterialTheme.typography.titleMedium, color = slateTheme.accent, fontWeight = FontWeight.Bold)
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
                                                Text(d.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = if (sel) slateTheme.accent else slateTheme.text)
                                                Text(d.subtitle, style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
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
                                    Text("Tap Sound & Haptic Profile", style = MaterialTheme.typography.labelMedium)
                                    TextButton(onClick = { ThemeSoundHapticEngine.playTap(view, settings.soundHapticProfile) }) {
                                        Icon(AppIcons.VolumeUp, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Test Tap")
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
                                                Text(prof.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = if (sel) slateTheme.accent else slateTheme.text)
                                                Text(prof.subtitle, style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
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
                                        if (editingCustomId != null) "Edit Custom Theme" else "Custom Theme Studio",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = slateTheme.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { importThemeLauncher.launch(arrayOf("*/*")) }) {
                                            Icon(AppIcons.FileOpen, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Import")
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = studioName,
                                    onValueChange = { studioName = it.take(40) },
                                    label = { Text("Theme Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = studioBadge,
                                    onValueChange = { studioBadge = it.take(32) },
                                    label = { Text("Tagline / Badge") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Color Palette", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioColorPill(StudioColorSlot.ACCENT.label, studioAccent) { activeColorSlot = StudioColorSlot.ACCENT }
                                    StudioColorPill(StudioColorSlot.SECONDARY.label, studioSecondary) { activeColorSlot = StudioColorSlot.SECONDARY }
                                    StudioColorPill(StudioColorSlot.BG_LIGHT.label, studioBgLight) { activeColorSlot = StudioColorSlot.BG_LIGHT }
                                    StudioColorPill(StudioColorSlot.BG_DARK.label, studioBgDark) { activeColorSlot = StudioColorSlot.BG_DARK }
                                    StudioColorPill(StudioColorSlot.SURFACE_LIGHT.label, studioSurfLight) { activeColorSlot = StudioColorSlot.SURFACE_LIGHT }
                                    StudioColorPill(StudioColorSlot.SURFACE_DARK.label, studioSurfDark) { activeColorSlot = StudioColorSlot.SURFACE_DARK }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Linear Gradient Canvas", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = studioLinearBg, onCheckedChange = { studioLinearBg = it })
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Card Corner Radius", style = MaterialTheme.typography.labelMedium)
                                    Text("${studioCardRadius.roundToInt()} dp", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(value = studioCardRadius, onValueChange = { studioCardRadius = it }, valueRange = 6f..26f)

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Dock Corner Radius", style = MaterialTheme.typography.labelMedium)
                                    Text("${studioDockRadius.roundToInt()} dp", color = slateTheme.accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(value = studioDockRadius, onValueChange = { studioDockRadius = it }, valueRange = 8f..28f)

                                Text("Bundled Icon & Font Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SlateIconPack.entries.forEach { p ->
                                        val sel = studioIconPack == p
                                        Surface(
                                            onClick = { studioIconPack = p },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.accent else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.accent else slateTheme.border)
                                        ) {
                                            Text(p.label, style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.accentFg else slateTheme.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        }
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SlateUiFont.entries.forEach { f ->
                                        val sel = studioFont == f
                                        Surface(
                                            onClick = { studioFont = f },
                                            shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                            color = if (sel) slateTheme.secondary else slateTheme.surface2,
                                            border = BorderStroke(1.dp, if (sel) slateTheme.secondary else slateTheme.border)
                                        ) {
                                            Text(f.label, style = MaterialTheme.typography.labelSmall, color = if (sel) slateTheme.secondaryFg else slateTheme.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val bundle = buildStudioDraftBundle()
                                            viewModel.saveCustomThemeBundle(bundle, applyNow = true)
                                            editingCustomId = null
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(AppIcons.Save, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (editingCustomId != null) "Update & Apply" else "Save & Apply")
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            val bundle = buildStudioDraftBundle()
                                            pendingExportBundle = bundle
                                            exportThemeLauncher.launch("${bundle.name.replace(" ", "_")}.slatetheme")
                                        }
                                    ) {
                                        Icon(AppIcons.Share, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Export")
                                    }
                                }
                                if (editingCustomId != null) {
                                    TextButton(onClick = { editingCustomId = null }) {
                                        Text("Cancel Editing")
                                    }
                                }
                            }
                        }
                    }

                    if (customBundles.isNotEmpty()) {
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Saved Custom Packs (${customBundles.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                                                    Text(bundle.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                                    Text("${bundle.iconPack.label} • ${bundle.uiFont.label}", style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                TextButton(onClick = { viewModel.saveCustomThemeBundle(bundle, applyNow = true) }) {
                                                    Text("Apply")
                                                }
                                                IconButton(onClick = {
                                                    pendingExportBundle = bundle
                                                    exportThemeLauncher.launch("${bundle.name.replace(" ", "_")}.slatetheme")
                                                }) {
                                                    Icon(AppIcons.Share, contentDescription = "Export")
                                                }
                                                IconButton(onClick = { viewModel.deleteCustomThemeBundle(bundle.id) }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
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
            title = slot.label,
            onSelectColor = { chosen ->
                when (slot) {
                    StudioColorSlot.ACCENT -> studioAccent = chosen
                    StudioColorSlot.SECONDARY -> studioSecondary = chosen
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
            title = { Text("Reset Theme Store?") },
            text = { Text("Restore default theme colors, icon pack, tool icons, font, surface, wallpaper, and launcher icon?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.resetThemeStoreDefaults()
                    showResetConfirm = false
                }) { Text("Reset All") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LiveThemeShowcaseBanner(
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
                        text = "${settings.surfaceStyle.label} • ${settings.uiFont.label} • ${settings.dockStyle.label}",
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
                    Triple(ThemeMode.LIGHT, "Light", AppIcons.ThemeSun),
                    Triple(ThemeMode.DARK, "Dark", AppIcons.ThemeMoon),
                    Triple(ThemeMode.SYSTEM, "Auto", AppIcons.ThemeMonitor)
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
                            Icon(icon, null, tint = if (sel) slateTheme.accent else slateTheme.muted, modifier = Modifier.size(15.dp))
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
                        Text("Material You Wallpaper Colors", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Auto-sync palette with Android system wallpaper", style = MaterialTheme.typography.labelSmall, color = slateTheme.muted)
                    }
                    Switch(checked = settings.dynamicMaterialYou, onCheckedChange = onToggleMaterialYou)
                }
            }
        }
    }
}

@Composable
private fun ThemeStorePackCard(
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
    val spec = remember(preset.id, pack.dockStyle) {
        designThemeSpecFor(preset, dockStyle = pack.dockStyle, surfaceStyle = pack.surfaceStyle)
    }
    val p = resolved.palette

    Surface(
        shape = RoundedCornerShape(spec.cardRadiusDp),
        color = resolved.solidSurface,
        border = BorderStroke(if (isSelected) 2.2.dp else 1.dp, if (isSelected) resolved.accent else resolved.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Mini Visual Canvas Preview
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
                    // Pattern hint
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
                    }
                }

                // Overlay mini cards + dock inside preview
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            color = resolved.accent,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (isSelected) "ACTIVE PACK" else preset.badge.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = resolved.accentFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = preset.name,
                            fontFamily = pack.uiFont.toFontFamily(),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = resolved.text
                        )
                        Text(
                            text = "${pack.author} • ${pack.iconPack.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = resolved.muted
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
                    Text(if (isSelected) "Re-Apply Full Pack" else "Apply Full Pack", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onApplyColorsOnly,
                    border = BorderStroke(1.dp, resolved.border)
                ) {
                    Text("Colors Only", color = resolved.text, maxLines = 1)
                }
                if (isCustom && onEditCustom != null) {
                    IconButton(onClick = onEditCustom) {
                        Icon(AppIcons.Tune, contentDescription = "Edit", tint = resolved.text)
                    }
                }
                if (isCustom && onExportCustom != null) {
                    IconButton(onClick = onExportCustom) {
                        Icon(AppIcons.Share, contentDescription = "Export", tint = resolved.text)
                    }
                }
                if (isCustom && onDeleteCustom != null) {
                    IconButton(onClick = onDeleteCustom) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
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
