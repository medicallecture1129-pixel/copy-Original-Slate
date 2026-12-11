package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.EditorToolOverridesCodec
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.data.preferences.IconOverridesCodec
import com.example.data.preferences.PresetSlateThemes
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateBorderStyle
import com.example.data.preferences.SlateButtonShape
import com.example.data.preferences.SlateButtonStyle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateFolderStyle
import com.example.data.preferences.SlateIconFrameShape
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateIconSlot
import com.example.data.preferences.SlateLauncherIconStyle
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemePreset
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateToolSelectionRing
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.localizedLabel
import com.example.data.preferences.localizedSubtitle
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EditorToolSampleCatalog
import com.example.ui.theme.IconSampleCatalog
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.drawMultiColorLayers
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.MainViewModel
import java.util.Locale
import kotlin.math.roundToInt

private enum class ThemeStoreTab {
    THEMES,
    ANIMATIONS,
    ICONS,
    BUTTONS
}

private enum class PreviewContextMode {
    APP_AND_TOOLBARS,
    EDITOR_BARS,
    ALL_BUTTONS
}

private enum class IconsSubMode {
    PER_ICON,
    GLOBAL_STYLE
}

private enum class IconTargetCategory {
    MAIN_BAR,
    PENS,
    HIGHLIGHTERS,
    SELECT_ERASER_INSERT,
    SIDE_BARS,
    APP_UI
}

private sealed class StoreIconTarget {
    abstract val key: String
    abstract val labelEn: String
    abstract val labelBn: String
    abstract val category: IconTargetCategory

    data class ToolTarget(
        val slot: EditorToolbarIconSlot,
        val kind: SlateToolIconKind,
        override val labelEn: String,
        override val labelBn: String,
        override val category: IconTargetCategory
    ) : StoreIconTarget() {
        override val key: String = "tool:${slot.name}"
    }

    data class AppTarget(
        val slot: SlateIconSlot,
        val fallbackVector: ImageVector,
        override val labelEn: String,
        override val labelBn: String
    ) : StoreIconTarget() {
        override val key: String = "app:${slot.name}"
        override val category: IconTargetCategory = IconTargetCategory.APP_UI
    }
}

private val StoreRainbowThemeOrder = listOf(
    "rose", "apricot", "ochre", "sage", "sky", "indigo", "lavender", "mono"
)

private val StoreStaticAnimations = listOf(
    SlateBgPattern.NONE,
    SlateBgPattern.AURORA_MESH,
    SlateBgPattern.SOFT_PAPER,
    SlateBgPattern.CALM_VIGNETTE,
    SlateBgPattern.BLUEPRINT_GRID
)

private val StoreDynamicAnimations = listOf(
    SlateBgPattern.FLOATING_BOKEH,
    SlateBgPattern.SILK_WAVES,
    SlateBgPattern.STARLIGHT_PARALLAX,
    SlateBgPattern.ZEN_RIPPLES,
    SlateBgPattern.PRISM_SWEEP
)

private val StoreIconTargets: List<StoreIconTarget> = listOf(
    // 1. Main Bottom Toolbar
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HAND_PAN, SlateToolIconKind.HAND_PAN, "Hand / Pan", "হ্যান্ড / প্যান", IconTargetCategory.MAIN_BAR),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SELECT, SlateToolIconKind.SELECT_BOX, "Select", "সিলেক্ট", IconTargetCategory.MAIN_BAR),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN, SlateToolIconKind.PEN_FOUNTAIN, "Pen", "কলম", IconTargetCategory.MAIN_BAR),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER, SlateToolIconKind.HIGHLIGHTER, "Highlighter", "হাইলাইটার", IconTargetCategory.MAIN_BAR),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.ERASER, SlateToolIconKind.ERASER_STROKE, "Eraser", "ইরেজার", IconTargetCategory.MAIN_BAR),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.LASER, SlateToolIconKind.LASER_POINTER, "Laser", "লেজার", IconTargetCategory.MAIN_BAR),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.TEXT, SlateToolIconKind.TEXT_STYLE, "Text", "টেক্সট", IconTargetCategory.MAIN_BAR),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SHAPES, SlateToolIconKind.SHAPES_DEFAULT, "Shapes", "শেপস", IconTargetCategory.MAIN_BAR),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT, SlateToolIconKind.INSERT_PLUS, "Insert (+)", "ইনসার্ট (+)", IconTargetCategory.MAIN_BAR),

    // 2. 7 Pen Nibs
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_BALLPOINT, SlateToolIconKind.PEN_BALLPOINT, "Ballpoint", "বলপয়েন্ট", IconTargetCategory.PENS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_HARD_TIP, SlateToolIconKind.PEN_HARD_TIP, "Hard-Tip", "হার্ড-টিপ", IconTargetCategory.PENS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_FOUNTAIN, SlateToolIconKind.PEN_FOUNTAIN, "Fountain", "ফাউন্টেন", IconTargetCategory.PENS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_PENCIL, SlateToolIconKind.PEN_PENCIL, "Pencil", "পেন্সিল", IconTargetCategory.PENS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_MARKER, SlateToolIconKind.PEN_MARKER, "Marker", "মার্কার", IconTargetCategory.PENS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_BRUSH, SlateToolIconKind.PEN_BRUSH, "Brush", "ব্রাশ", IconTargetCategory.PENS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_CALLIGRAPHY, SlateToolIconKind.PEN_CALLIGRAPHY, "Calligraphy", "ক্যালিগ্রাফি", IconTargetCategory.PENS),

    // 3. 7 Highlighter Modes
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_FREEHAND, SlateToolIconKind.HL_FREEHAND, "Freehand", "ফ্রিহ্যান্ড", IconTargetCategory.HIGHLIGHTERS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_STRAIGHT, SlateToolIconKind.HL_STRAIGHT, "Straight", "সোজা লাইন", IconTargetCategory.HIGHLIGHTERS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_TEXT_SNAP, SlateToolIconKind.HL_TEXT_SNAP, "Smart Snap", "স্মার্ট স্ন্যাপ", IconTargetCategory.HIGHLIGHTERS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_UNDERLINE, SlateToolIconKind.HL_UNDERLINE, "Underline", "আন্ডারলাইন", IconTargetCategory.HIGHLIGHTERS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_STRIKEOUT, SlateToolIconKind.HL_STRIKEOUT, "Strikeout", "স্ট্রাইকআউট", IconTargetCategory.HIGHLIGHTERS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_SQUIGGLY, SlateToolIconKind.HL_SQUIGGLY, "Squiggly", "স্কুইগলি", IconTargetCategory.HIGHLIGHTERS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_WAVE, SlateToolIconKind.HL_WAVE, "Wave Line", "ওয়েভ লাইন", IconTargetCategory.HIGHLIGHTERS),

    // 4. Select, Eraser & Insert Sub-Tools
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SELECT_BOX, SlateToolIconKind.SELECT_BOX, "Select: Box", "বক্স সিলেক্ট", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SELECT_LASSO, SlateToolIconKind.SELECT_LASSO, "Select: Lasso", "ল্যাসো সিলেক্ট", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SELECT_STROKE, SlateToolIconKind.SELECT_STROKE, "Select: Stroke", "স্ট্রোক সিলেক্ট", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.ERASER_STROKE, SlateToolIconKind.ERASER_STROKE, "Eraser: Stroke", "স্ট্রোক ইরেজার", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.ERASER_PIXEL, SlateToolIconKind.ERASER_PIXEL, "Eraser: Pixel", "পিক্সেল ইরেজার", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_STICKY_NOTE, SlateToolIconKind.INSERT_STICKY_NOTE, "Sticky Note", "স্টিকি নোট", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_IMAGE, SlateToolIconKind.INSERT_IMAGE, "Image", "ছবি", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_SIGNATURE, SlateToolIconKind.INSERT_SIGNATURE, "Signature", "স্বাক্ষর", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_STAMP, SlateToolIconKind.INSERT_STAMP, "Stamp", "স্ট্যাম্প", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_STICKER, SlateToolIconKind.INSERT_STICKER, "Sticker", "স্টিকার", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_LINK, SlateToolIconKind.INSERT_LINK, "Link", "লিঙ্ক", IconTargetCategory.SELECT_ERASER_INSERT),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_VOICE_NOTE, SlateToolIconKind.INSERT_VOICE_NOTE, "Voice Note", "ভয়েস নোট", IconTargetCategory.SELECT_ERASER_INSERT),

    // 5. Left & Right Small Bars
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.TREASURE_BOX, SlateToolIconKind.TREASURE_BOX, "Treasure Box", "ট্রেজার বক্স", IconTargetCategory.SIDE_BARS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.MORE, SlateToolIconKind.MORE_MENU, "More Menu", "আরও মেনু", IconTargetCategory.SIDE_BARS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.UNDO, SlateToolIconKind.UNDO_ARROW, "Undo", "আনডু", IconTargetCategory.SIDE_BARS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.REDO, SlateToolIconKind.REDO_ARROW, "Redo", "রিডু", IconTargetCategory.SIDE_BARS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.ADD_PAGE, SlateToolIconKind.ADD_PAGE, "Add Page", "পেজ যোগ", IconTargetCategory.SIDE_BARS),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.THUMBNAILS, SlateToolIconKind.THUMBNAILS_SIDEBAR, "Thumbnails", "থাম্বনেইল", IconTargetCategory.SIDE_BARS),

    // 6. Home & App UI Icons
    StoreIconTarget.AppTarget(SlateIconSlot.FOLDER, AppIcons.Folder, "Folder Card", "ফোল্ডার কার্ড"),
    StoreIconTarget.AppTarget(SlateIconSlot.PDF_FILE, AppIcons.Description, "Document / PDF", "ডকুমেন্ট / PDF"),
    StoreIconTarget.AppTarget(SlateIconSlot.HOME, AppIcons.NavHomeOutline, "Home Nav", "হোম ন্যাভ"),
    StoreIconTarget.AppTarget(SlateIconSlot.RECENT, AppIcons.NavRecentClock, "Recent Nav", "সাম্প্রতিক ন্যাভ"),
    StoreIconTarget.AppTarget(SlateIconSlot.FAVORITES, AppIcons.NavStarOutline, "Favorites Star", "ফেভারিট স্টার"),
    StoreIconTarget.AppTarget(SlateIconSlot.BOOKMARK, AppIcons.BookmarkRibbon, "Bookmark", "বুকমার্ক"),
    StoreIconTarget.AppTarget(SlateIconSlot.SETTINGS, AppIcons.SettingsSliders, "Settings Gear", "সেটিংস গিয়ার"),
    StoreIconTarget.AppTarget(SlateIconSlot.SYNC, AppIcons.SyncRefresh, "Sync", "সিঙ্ক"),
    StoreIconTarget.AppTarget(SlateIconSlot.SEARCH, Icons.Default.Search, "Search", "সার্চ"),
    StoreIconTarget.AppTarget(SlateIconSlot.THEME_STORE, AppIcons.ColorLens, "Theme Store", "থিম স্টোর"),
    StoreIconTarget.AppTarget(SlateIconSlot.SCANNER, AppIcons.CameraAlt, "Cam Scan", "ক্যাম স্ক্যান"),
    StoreIconTarget.AppTarget(SlateIconSlot.RECORD, AppIcons.Videocam, "Recording", "রেকর্ডিং"),
    StoreIconTarget.AppTarget(SlateIconSlot.RECYCLE_BIN, AppIcons.DeleteSweep, "Trash Bin", "ট্র্যাশ বিন")
)

private val StoreIndexedTargets = StoreIconTargets.withIndex().toList()
private val StoreTargetsByCategory: Map<IconTargetCategory, List<IndexedValue<StoreIconTarget>>> =
    StoreIndexedTargets.groupBy { it.value.category }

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

@OptIn(ExperimentalLayoutApi::class)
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
    var previewMode by rememberSaveableEnum(PreviewContextMode.APP_AND_TOOLBARS)
    var iconsSubMode by rememberSaveableEnum(IconsSubMode.PER_ICON)
    var activeIconCategory by rememberSaveableEnum(IconTargetCategory.MAIN_BAR)
    var activeIconTargetIndex by rememberSaveable { mutableIntStateOf(0) }

    val activeIconTarget = StoreIconTargets.getOrElse(activeIconTargetIndex) { StoreIconTargets.first() }
    val appIconOverrides = remember(settings.iconOverridesJson) {
        IconOverridesCodec.decode(settings.iconOverridesJson)
    }
    val toolIconOverrides = remember(settings.toolIconOverridesJson) {
        EditorToolOverridesCodec.decode(settings.toolIconOverridesJson)
    }

    var sliderCardRadius by remember(settings.cardRadiusDp) { mutableFloatStateOf(settings.cardRadiusDp) }
    var sliderBtnRadius by remember(settings.btnRadiusDp) { mutableFloatStateOf(settings.btnRadiusDp) }
    var sliderBorderWidth by remember(settings.borderWidthDp) { mutableFloatStateOf(settings.borderWidthDp) }
    var sliderDockRadius by remember(settings.dockRadiusDp) { mutableFloatStateOf(settings.dockRadiusDp) }
    var sliderGlassBlur by remember(settings.glassBlurDp) { mutableFloatStateOf(settings.glassBlurDp) }
    var sliderGlassOpacity by remember(settings.glassOpacity) { mutableFloatStateOf(settings.glassOpacity) }

    val rainbowThemes = remember {
        val byId = PresetSlateThemes.associateBy { it.id }
        StoreRainbowThemeOrder.mapNotNull { byId[it] }
    }

    fun jumpToToolTarget(slot: EditorToolbarIconSlot) {
        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
        val idx = StoreIconTargets.indexOfFirst {
            it is StoreIconTarget.ToolTarget && it.slot == slot
        }
        if (idx >= 0) {
            activeIconTargetIndex = idx
            activeIconCategory = StoreIconTargets[idx].category
            iconsSubMode = IconsSubMode.PER_ICON
            activeTab = ThemeStoreTab.ICONS
            previewMode = PreviewContextMode.EDITOR_BARS
        }
    }

    fun jumpToAppTarget(slot: SlateIconSlot) {
        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
        val idx = StoreIconTargets.indexOfFirst {
            it is StoreIconTarget.AppTarget && it.slot == slot
        }
        if (idx >= 0) {
            activeIconTargetIndex = idx
            activeIconCategory = IconTargetCategory.APP_UI
            iconsSubMode = IconsSubMode.PER_ICON
            activeTab = ThemeStoreTab.ICONS
            previewMode = PreviewContextMode.APP_AND_TOOLBARS
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .slateThemeBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Clean Top Bar with accessible 40dp touch targets
            StoreTopBar(
                title = "SLATE Theme Store",
                subtitle = "${slateTheme.preset.name} • ${if (slateTheme.isDark) (if (isBn) "ডার্ক" else "Dark") else (if (isBn) "লাইট" else "Light")}",
                isDark = slateTheme.isDark,
                isBn = isBn,
                onBack = {
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    onBack()
                },
                onToggleMode = {
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    viewModel.setThemeMode(if (slateTheme.isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                },
                onReset = {
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    sliderCardRadius = 16f
                    sliderBtnRadius = 12f
                    sliderBorderWidth = 1.2f
                    sliderDockRadius = 22f
                    sliderGlassBlur = 14f
                    sliderGlassOpacity = 0.84f
                    activeIconCategory = IconTargetCategory.MAIN_BAR
                    activeIconTargetIndex = 0
                    viewModel.resetThemeStoreDefaults()
                }
            )

            // 2. Sticky Context-Aware Live Preview
            StickyLivePreviewCard(
                themeName = slateTheme.preset.name,
                animName = settings.bgPattern.localizedLabel(s),
                previewMode = previewMode,
                isBn = isBn,
                toolOverrides = toolIconOverrides,
                onSelectPreviewMode = { mode ->
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    previewMode = mode
                },
                onJumpToToolTarget = ::jumpToToolTarget,
                onJumpToAppTarget = ::jumpToAppTarget
            )

            Spacer(Modifier.height(6.dp))

            // 3. Four Organized Segment Tabs
            StoreSegmentTabs(
                activeTab = activeTab,
                isBn = isBn,
                onSelectTab = { tab ->
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    activeTab = tab
                    previewMode = when (tab) {
                        ThemeStoreTab.THEMES, ThemeStoreTab.ANIMATIONS -> PreviewContextMode.APP_AND_TOOLBARS
                        ThemeStoreTab.ICONS -> PreviewContextMode.EDITOR_BARS
                        ThemeStoreTab.BUTTONS -> PreviewContextMode.ALL_BUTTONS
                    }
                }
            )

            // 4. Scrollable Content Pane
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val columns = if (maxWidth >= 600.dp) 4 else 2

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        ThemeStoreTab.THEMES -> {
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "রঙিন থিম প্যালেট (৮টি — লাইট ও ডার্ক)"
                                    else "Color Themes (8 • Light & Dark Synced)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = rainbowThemes,
                                    columns = columns
                                ) { theme ->
                                    ThemePaletteCard(
                                        theme = theme,
                                        selected = settings.selectedPaletteId == theme.id,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.selectSlateTheme(theme.id)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "ফন্ট ও লেখার ধরন (৫টি)" else "UI Typography & Fonts (5)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateUiFont.entries,
                                    columns = columns
                                ) { font ->
                                    SelectionPickCard(
                                        title = font.localizedLabel(s),
                                        subtitle = font.sample,
                                        selected = settings.uiFont == font,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setUiFont(font)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "ফোল্ডার কার্ড স্টাইল (৪টি)" else "Folder Card Style (4)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateFolderStyle.entries,
                                    columns = columns
                                ) { folderStyle ->
                                    SelectionPickCard(
                                        title = folderStyle.localizedLabel(s),
                                        subtitle = folderStyle.localizedSubtitle(s),
                                        selected = settings.folderStyle == folderStyle,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setFolderStyle(folderStyle)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "এডিটর ডক ও নেভিগেশন বার স্টাইল (৩টি)" else "Dock & Navigation Bar Layout (3)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateDockStyle.entries,
                                    columns = columns
                                ) { dockStyle ->
                                    SelectionPickCard(
                                        title = dockStyle.localizedLabel(s),
                                        subtitle = dockStyle.localizedSubtitle(s),
                                        selected = settings.dockStyle == dockStyle,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setDockStyle(dockStyle)
                                        }
                                    )
                                }
                            }
                        }

                        ThemeStoreTab.ANIMATIONS -> {
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "স্থির ও প্রশান্ত ব্যাকগ্রাউন্ড (৫টি)"
                                    else "Static & Calm Backdrops (5)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = StoreStaticAnimations,
                                    columns = columns
                                ) { pattern ->
                                    SelectionPickCard(
                                        title = pattern.localizedLabel(s),
                                        subtitle = pattern.localizedSubtitle(s),
                                        selected = settings.bgPattern == pattern,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setBgPattern(pattern)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "প্রবহমান অ্যানিমেশন (৫টি)"
                                    else "Dynamic Flowing Animations (5)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = StoreDynamicAnimations,
                                    columns = columns
                                ) { pattern ->
                                    SelectionPickCard(
                                        title = pattern.localizedLabel(s),
                                        subtitle = pattern.localizedSubtitle(s),
                                        selected = settings.bgPattern == pattern,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setBgPattern(pattern)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "সাউন্ড ও হ্যাপটিক ফিডব্যাক (৩টি)"
                                    else "Sound & Haptic Feedback (3)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateSoundHapticProfile.entries,
                                    columns = columns
                                ) { profile ->
                                    SelectionPickCard(
                                        title = profile.localizedLabel(s),
                                        subtitle = profile.localizedSubtitle(s),
                                        selected = settings.soundHapticProfile == profile,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, profile)
                                            viewModel.setSoundHapticProfile(profile)
                                        }
                                    )
                                }
                            }
                        }

                        ThemeStoreTab.ICONS -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconsSubMode.entries.forEach { mode ->
                                        val selected = iconsSubMode == mode
                                        val label = when (mode) {
                                            IconsSubMode.PER_ICON -> if (isBn) "প্রতিটি আইকন কাস্টম" else "Per-Icon Customizer"
                                            IconsSubMode.GLOBAL_STYLE -> if (isBn) "গ্লোবাল প্যাক ও রিং" else "Global Packs & Rings"
                                        }
                                        val subShape = resolveUiShape(customSpec.buttonShape, designSpec.smallRadiusDp)
                                        Surface(
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                iconsSubMode = mode
                                            },
                                            shape = subShape,
                                            color = if (selected) slateTheme.accent else slateTheme.surface,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (selected) slateTheme.accent else slateTheme.border
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) slateTheme.accentFg else slateTheme.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (iconsSubMode == IconsSubMode.PER_ICON) {
                                // Step 1: Organized Category Selector
                                item {
                                    StoreSectionLabel(
                                        text = if (isBn) "১. টুল বা আইকন গ্রুপ বেছে নিন" else "1. Choose Category"
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IconTargetCategory.entries.forEach { cat ->
                                            val catTargets = StoreTargetsByCategory[cat].orEmpty()
                                            val catLabel = when (cat) {
                                                IconTargetCategory.MAIN_BAR -> if (isBn) "মূল বার (${catTargets.size})" else "Main Bar (${catTargets.size})"
                                                IconTargetCategory.PENS -> if (isBn) "কলম (${catTargets.size})" else "Pens (${catTargets.size})"
                                                IconTargetCategory.HIGHLIGHTERS -> if (isBn) "হাইলাইটার (${catTargets.size})" else "Highlighters (${catTargets.size})"
                                                IconTargetCategory.SELECT_ERASER_INSERT -> if (isBn) "সিলেক্ট/ইরেজার/ইনসার্ট (${catTargets.size})" else "Select/Eraser/Insert (${catTargets.size})"
                                                IconTargetCategory.SIDE_BARS -> if (isBn) "সাইড বার (${catTargets.size})" else "Side Bars (${catTargets.size})"
                                                IconTargetCategory.APP_UI -> if (isBn) "অ্যাপ UI (${catTargets.size})" else "App UI (${catTargets.size})"
                                            }
                                            val isSelectedCat = activeIconCategory == cat
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    activeIconCategory = cat
                                                    val firstInCat = catTargets.firstOrNull()?.index
                                                    if (firstInCat != null && activeIconTarget.category != cat) {
                                                        activeIconTargetIndex = firstInCat
                                                    }
                                                },
                                                shape = CircleShape,
                                                color = if (isSelectedCat) slateTheme.accent else slateTheme.surface,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (isSelectedCat) slateTheme.accent else slateTheme.border
                                                )
                                            ) {
                                                Text(
                                                    text = catLabel,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelectedCat) slateTheme.accentFg else slateTheme.text,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Step 2: Clean FlowRow of ONLY targets in active category
                                item {
                                    val categoryTargets = StoreTargetsByCategory[activeIconCategory].orEmpty()
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        categoryTargets.forEach { (globalIndex, target) ->
                                            val selected = target.key == activeIconTarget.key
                                            val isCustomized = when (target) {
                                                is StoreIconTarget.ToolTarget -> toolIconOverrides.containsKey(target.slot)
                                                is StoreIconTarget.AppTarget -> appIconOverrides.containsKey(target.slot)
                                            }
                                            IconTargetChip(
                                                target = target,
                                                selected = selected,
                                                isCustomized = isCustomized,
                                                appOverrides = appIconOverrides,
                                                toolOverrides = toolIconOverrides,
                                                isBn = isBn,
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    activeIconTargetIndex = globalIndex
                                                }
                                            )
                                        }
                                    }
                                }

                                // Step 3: Samples for Selected Target + Reset button for current type
                                item {
                                    val targetLabel = if (isBn) activeIconTarget.labelBn else activeIconTarget.labelEn
                                    val isAppTarget = activeIconTarget is StoreIconTarget.AppTarget
                                    val hasOverrides = if (isAppTarget) appIconOverrides.isNotEmpty() else toolIconOverrides.isNotEmpty()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isBn) "২. \"$targetLabel\" ডিজাইন বেছে নিন" else "2. Designs for \"$targetLabel\"",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = slateTheme.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hasOverrides) {
                                            Surface(
                                                onClick = {
                                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                    if (isAppTarget) viewModel.resetAllCustomIcons() else viewModel.resetAllEditorToolIcons()
                                                },
                                                shape = CircleShape,
                                                color = slateTheme.surface2,
                                                border = BorderStroke(1.dp, slateTheme.border)
                                            ) {
                                                Text(
                                                    text = if (isBn) "ডিফল্ট আইকন" else "Reset Icons",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = slateTheme.text,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                item {
                                    when (val target = activeIconTarget) {
                                        is StoreIconTarget.ToolTarget -> {
                                            val variants = EditorToolSampleCatalog.samplesFor(target.slot)
                                            val chosenId = toolIconOverrides[target.slot] ?: target.slot.defaultSampleId
                                            StoreGrid(
                                                items = variants.withIndex().toList(),
                                                columns = columns
                                            ) { (idx, variant) ->
                                                ToolVariantCard(
                                                    kind = variant.previewKind,
                                                    sampleId = variant.id,
                                                    title = variant.localizedName(isBn),
                                                    sampleIndex = idx + 1,
                                                    selected = chosenId == variant.id,
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        viewModel.setEditorToolIconSample(target.slot, variant.id)
                                                    }
                                                )
                                            }
                                        }

                                        is StoreIconTarget.AppTarget -> {
                                            val variants = IconSampleCatalog.samplesFor(target.slot)
                                            val chosenId = appIconOverrides[target.slot] ?: target.slot.defaultSampleId
                                            StoreGrid(
                                                items = variants.withIndex().toList(),
                                                columns = columns
                                            ) { (idx, variant) ->
                                                AppIconVariantCard(
                                                    design = variant,
                                                    title = variant.localizedName(isBn),
                                                    sampleIndex = idx + 1,
                                                    selected = chosenId == variant.id,
                                                    onClick = {
                                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                        viewModel.setIconSlotSample(target.slot, variant.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Global Tool & App Icon Styles
                                item {
                                    StoreSectionLabel(
                                        text = if (isBn) "এডিটর টুলবার আইকন রেন্ডার স্টাইল (৪টি)"
                                        else "Toolbar Icon Render Style (4)"
                                    )
                                }
                                item {
                                    StoreGrid(
                                        items = SlateToolIconStyle.entries,
                                        columns = columns
                                    ) { toolStyle ->
                                        SelectionPickCard(
                                            title = toolStyle.localizedLabel(s),
                                            subtitle = toolStyle.localizedSubtitle(s),
                                            selected = settings.toolIconStyle == toolStyle,
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                viewModel.setToolIconStyle(toolStyle)
                                            }
                                        )
                                    }
                                }
                                item {
                                    StoreSectionLabel(
                                        text = if (isBn) "সক্রিয় টুল সিলেকশন রিং (৪টি)"
                                        else "Active Tool Selection Highlight (4)"
                                    )
                                }
                                item {
                                    StoreGrid(
                                        items = SlateToolSelectionRing.entries,
                                        columns = columns
                                    ) { ring ->
                                        SelectionPickCard(
                                            title = ring.localizedLabel(s),
                                            subtitle = ring.localizedSubtitle(s),
                                            selected = settings.toolSelectionRing == ring,
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                viewModel.setToolSelectionRing(ring)
                                            }
                                        )
                                    }
                                }
                                item {
                                    StoreSectionLabel(
                                        text = if (isBn) "অ্যাপ UI আইকন প্যাক (৬টি)"
                                        else "App UI Icon Pack (6)"
                                    )
                                }
                                item {
                                    StoreGrid(
                                        items = SlateIconPack.entries,
                                        columns = columns
                                    ) { pack ->
                                        SelectionPickCard(
                                            title = pack.localizedLabel(s),
                                            subtitle = pack.localizedSubtitle(s),
                                            selected = settings.iconPack == pack,
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                viewModel.setIconPack(pack)
                                            }
                                        )
                                    }
                                }
                                item {
                                    StoreSectionLabel(
                                        text = if (isBn) "আইকন ব্যাজ ফ্রেম শেপ (৫টি)"
                                        else "Icon Badge Frame Shape (5)"
                                    )
                                }
                                item {
                                    StoreGrid(
                                        items = SlateIconFrameShape.entries,
                                        columns = columns
                                    ) { frameShape ->
                                        SelectionPickCard(
                                            title = frameShape.localizedLabel(s),
                                            subtitle = frameShape.subtitle,
                                            selected = settings.iconFrameShape == frameShape,
                                            onClick = {
                                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                                viewModel.setIconFrameShape(frameShape)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        ThemeStoreTab.BUTTONS -> {
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "লাইভ রাউন্ডনেস, বর্ডার ও গ্লাস স্লাইডার"
                                    else "Live Roundness, Border & Glass Sliders"
                                )
                            }
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StoreSliderRow(
                                        label = if (isBn) "কার্ড কর্নার রাউন্ডনেস" else "Card Corner Roundness",
                                        valueText = "${sliderCardRadius.roundToInt()}dp",
                                        value = sliderCardRadius,
                                        valueRange = 2f..28f,
                                        onValueChange = { raw ->
                                            val snapped = raw.roundToInt().toFloat().coerceIn(2f, 28f)
                                            sliderCardRadius = snapped
                                            viewModel.setCardRadiusDp(snapped)
                                        }
                                    )
                                    StoreSliderRow(
                                        label = if (isBn) "বাটন ও আইকন রাউন্ডনেস" else "Button & Icon Roundness",
                                        valueText = "${sliderBtnRadius.roundToInt()}dp",
                                        value = sliderBtnRadius,
                                        valueRange = 2f..24f,
                                        onValueChange = { raw ->
                                            val snapped = raw.roundToInt().toFloat().coerceIn(2f, 24f)
                                            sliderBtnRadius = snapped
                                            viewModel.setBtnRadiusDp(snapped)
                                        }
                                    )
                                    StoreSliderRow(
                                        label = if (isBn) "বর্ডার স্ট্রোক পুরুত্ব" else "Border Stroke Thickness",
                                        valueText = "${String.format(Locale.US, "%.1f", sliderBorderWidth)}dp",
                                        value = sliderBorderWidth,
                                        valueRange = 0f..3.5f,
                                        onValueChange = { raw ->
                                            val snapped = ((raw * 5f).roundToInt() / 5f).coerceIn(0f, 3.5f)
                                            sliderBorderWidth = snapped
                                            viewModel.setBorderWidthDp(snapped)
                                        }
                                    )
                                    StoreSliderRow(
                                        label = if (isBn) "টুলবার ও ডক রাউন্ডনেস" else "Toolbar & Dock Roundness",
                                        valueText = "${sliderDockRadius.roundToInt()}dp",
                                        value = sliderDockRadius,
                                        valueRange = 6f..32f,
                                        onValueChange = { raw ->
                                            val snapped = raw.roundToInt().toFloat().coerceIn(6f, 32f)
                                            sliderDockRadius = snapped
                                            viewModel.setDockRadiusDp(snapped)
                                        }
                                    )
                                    StoreSliderRow(
                                        label = if (isBn) "গ্লাস ব্লার তীব্রতা" else "Glass Blur Intensity",
                                        valueText = "${sliderGlassBlur.roundToInt()}dp",
                                        value = sliderGlassBlur,
                                        valueRange = 0f..24f,
                                        onValueChange = { raw ->
                                            val snapped = raw.roundToInt().toFloat().coerceIn(0f, 24f)
                                            sliderGlassBlur = snapped
                                            viewModel.setGlassBlurDp(snapped)
                                        }
                                    )
                                    StoreSliderRow(
                                        label = if (isBn) "সারফেস গ্লাস ওপাসিটি" else "Glass Surface Opacity",
                                        valueText = "${(sliderGlassOpacity * 100f).roundToInt()}%",
                                        value = sliderGlassOpacity,
                                        valueRange = 0.35f..1.0f,
                                        onValueChange = { raw ->
                                            val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.35f, 1.0f)
                                            sliderGlassOpacity = snapped
                                            viewModel.setGlassOpacity(snapped)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "কার্ড সারফেস ফিনিশ (৪টি)"
                                    else "Card Surface Finish (4)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateSurfaceStyle.entries,
                                    columns = columns
                                ) { surface ->
                                    SelectionPickCard(
                                        title = surface.localizedLabel(s),
                                        subtitle = surface.localizedSubtitle(s),
                                        selected = settings.surfaceStyle == surface,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setSurfaceStyle(surface)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "বাটন ডিজাইন স্টাইল (৮টি)"
                                    else "Button Design Styles (8)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateButtonStyle.entries,
                                    columns = columns
                                ) { style ->
                                    SelectionPickCard(
                                        title = style.localizedLabel(s),
                                        subtitle = style.localizedSubtitle(s),
                                        selected = settings.buttonStyle == style,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setButtonStyle(style)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "বর্ডার ও ফ্রেম স্টাইল (৭টি)"
                                    else "Border & Frame Styles (7)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateBorderStyle.entries,
                                    columns = columns
                                ) { border ->
                                    SelectionPickCard(
                                        title = border.localizedLabel(s),
                                        subtitle = border.localizedSubtitle(s),
                                        selected = settings.borderStyle == border,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setBorderStyle(border)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "বাটন শেপ জ্যামিতি (৬টি)"
                                    else "Button Shape Geometry (6)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateButtonShape.entries,
                                    columns = columns
                                ) { shape ->
                                    SelectionPickCard(
                                        title = shape.localizedLabel(s),
                                        subtitle = shape.localizedSubtitle(s),
                                        selected = settings.buttonShape == shape,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setButtonShape(shape)
                                        }
                                    )
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "অ্যাপ লঞ্চার আইকন (৪টি)"
                                    else "App Launcher Icon (4)"
                                )
                            }
                            item {
                                StoreGrid(
                                    items = SlateLauncherIconStyle.entries,
                                    columns = columns
                                ) { launcherStyle ->
                                    SelectionPickCard(
                                        title = launcherStyle.localizedLabel(s),
                                        subtitle = launcherStyle.localizedSubtitle(s),
                                        selected = settings.launcherIconStyle == launcherStyle,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.setLauncherIconStyle(launcherStyle)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun StoreTopBar(
    title: String,
    subtitle: String,
    isDark: Boolean,
    isBn: Boolean,
    onBack: () -> Unit,
    onToggleMode: () -> Unit,
    onReset: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpec = LocalThemeCustomization.current
    val btnShape = resolveUiShape(customSpec.buttonShape, designSpec.smallRadiusDp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .slateStyledSurface(
                        shape = btnShape,
                        baseColor = slateTheme.surface,
                        accentColor = slateTheme.accent
                    )
                    .slateBorderEffect(
                        cornerRadiusDp = designSpec.smallRadiusDp,
                        borderColor = slateTheme.border,
                        glowColor = slateTheme.accent
                    )
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = slateTheme.text,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = slateTheme.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .slateStyledSurface(
                        shape = btnShape,
                        baseColor = slateTheme.surface,
                        accentColor = slateTheme.accent
                    )
                    .slateBorderEffect(
                        cornerRadiusDp = designSpec.smallRadiusDp,
                        borderColor = slateTheme.border,
                        glowColor = slateTheme.accent
                    )
                    .clickable(onClick = onToggleMode),
                contentAlignment = Alignment.Center
            ) {
                val glyphCol = slateTheme.text
                Canvas(modifier = Modifier.size(18.dp)) {
                    drawCircle(
                        color = glyphCol,
                        radius = size.minDimension * 0.44f,
                        style = Stroke(width = 1.7.dp.toPx())
                    )
                    drawArc(
                        color = glyphCol,
                        startAngle = if (isDark) 90f else -90f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(size.width * 0.06f, size.height * 0.06f),
                        size = Size(size.width * 0.88f, size.height * 0.88f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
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
                    .clickable(onClick = onReset)
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = slateTheme.text,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isBn) "রিসেট" else "Reset",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = slateTheme.text,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StickyLivePreviewCard(
    themeName: String,
    animName: String,
    previewMode: PreviewContextMode,
    isBn: Boolean,
    toolOverrides: Map<EditorToolbarIconSlot, String>,
    onSelectPreviewMode: (PreviewContextMode) -> Unit,
    onJumpToToolTarget: (EditorToolbarIconSlot) -> Unit,
    onJumpToAppTarget: (SlateIconSlot) -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpec = LocalThemeCustomization.current
    val cardShape = resolveUiShape(customSpec.buttonShape, designSpec.cardRadiusDp)
    val btnShape = resolveUiShape(customSpec.buttonShape, designSpec.smallRadiusDp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(cardShape)
            .background(slateTheme.solidSurface, cardShape)
            .border(1.5.dp, slateTheme.accent.copy(alpha = 0.65f), cardShape)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$themeName • $animName",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = slateTheme.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PreviewContextMode.entries.forEach { mode ->
                        val active = previewMode == mode
                        val label = when (mode) {
                            PreviewContextMode.APP_AND_TOOLBARS -> if (isBn) "অ্যাপ ও বার" else "App + Bars"
                            PreviewContextMode.EDITOR_BARS -> if (isBn) "৩ এডিটর বার" else "3 Editor Bars"
                            PreviewContextMode.ALL_BUTTONS -> if (isBn) "সব বাটন" else "All Buttons"
                        }
                        Surface(
                            onClick = { onSelectPreviewMode(mode) },
                            shape = CircleShape,
                            color = if (active) slateTheme.accent else slateTheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) slateTheme.accent else slateTheme.border
                            )
                        ) {
                            Text(
                                text = label,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) slateTheme.accentFg else slateTheme.muted,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                            )
                        }
                    }
                }
            }

            when (previewMode) {
                PreviewContextMode.APP_AND_TOOLBARS -> {
                    val miniShape = RoundedCornerShape((designSpec.cardRadiusDp.value * 0.7f).coerceAtLeast(4f).dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Left Mini Home Box
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(miniShape)
                                .slateThemeBackground()
                                .border(1.dp, slateTheme.border, miniShape)
                                .padding(6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isBn) "ফাইলস" else "Files",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = slateTheme.text
                                    )
                                    Box(modifier = Modifier.clickable { onJumpToAppTarget(SlateIconSlot.SEARCH) }) {
                                        ThemedIcon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search",
                                            tint = slateTheme.text,
                                            slot = SlateIconSlot.SEARCH,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .slateStyledSurface(
                                            shape = cardShape,
                                            baseColor = slateTheme.surface,
                                            accentColor = slateTheme.accent
                                        )
                                        .slateBorderEffect(
                                            cornerRadiusDp = designSpec.cardRadiusDp,
                                            borderColor = slateTheme.border,
                                            glowColor = slateTheme.accent
                                        )
                                        .clickable { onJumpToAppTarget(SlateIconSlot.FOLDER) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    ThemedIcon(
                                        imageVector = AppIcons.Folder,
                                        contentDescription = "Folder",
                                        tint = slateTheme.accent,
                                        slot = SlateIconSlot.FOLDER,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Chemistry",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = slateTheme.text,
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .slateStyledSurface(
                                            shape = btnShape,
                                            baseColor = slateTheme.accent,
                                            accentColor = slateTheme.accent,
                                            isAccentFilled = true
                                        )
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isBn) "নোট খুলুন" else "Open Note",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = slateTheme.accentFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Right Mini Editor Box
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(miniShape)
                                .slateThemeBackground()
                                .border(1.dp, slateTheme.border, miniShape)
                                .padding(6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFCFCFA))
                                        .border(1.dp, slateTheme.border, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "d/dx (sin x) = cos x",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF182226),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val dockShape = RoundedCornerShape(designSpec.toolbarRadiusDp)
                                Row(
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
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        SlateToolIconKind.HAND_PAN to EditorToolbarIconSlot.HAND_PAN,
                                        SlateToolIconKind.PEN_FOUNTAIN to EditorToolbarIconSlot.PEN,
                                        SlateToolIconKind.HIGHLIGHTER to EditorToolbarIconSlot.HIGHLIGHTER,
                                        SlateToolIconKind.ERASER_STROKE to EditorToolbarIconSlot.ERASER,
                                        SlateToolIconKind.SHAPES_DEFAULT to EditorToolbarIconSlot.SHAPES
                                    ).forEach { (kind, slot) ->
                                        val isPen = slot == EditorToolbarIconSlot.PEN
                                        Box(modifier = Modifier.clickable { onJumpToToolTarget(slot) }) {
                                            SlateToolSvgIcon(
                                                kind = kind,
                                                sampleIdOverride = toolOverrides[slot],
                                                isSelected = isPen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PreviewContextMode.EDITOR_BARS -> {
                    val dockShape = RoundedCornerShape(designSpec.toolbarRadiusDp)
                    val ringStyle = customSpec.toolSelectionRing
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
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
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = slateTheme.muted,
                                    modifier = Modifier.size(15.dp)
                                )
                                listOf(
                                    SlateToolIconKind.TREASURE_BOX to EditorToolbarIconSlot.TREASURE_BOX,
                                    SlateToolIconKind.MORE_MENU to EditorToolbarIconSlot.MORE
                                ).forEach { (kind, slot) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(btnShape)
                                            .clickable { onJumpToToolTarget(slot) }
                                            .padding(2.dp)
                                    ) {
                                        SlateToolSvgIcon(
                                            kind = kind,
                                            sampleIdOverride = toolOverrides[slot],
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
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
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    SlateToolIconKind.UNDO_ARROW to EditorToolbarIconSlot.UNDO,
                                    SlateToolIconKind.REDO_ARROW to EditorToolbarIconSlot.REDO,
                                    SlateToolIconKind.ADD_PAGE to EditorToolbarIconSlot.ADD_PAGE
                                ).forEach { (kind, slot) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(btnShape)
                                            .clickable { onJumpToToolTarget(slot) }
                                            .padding(2.dp)
                                    ) {
                                        SlateToolSvgIcon(
                                            kind = kind,
                                            sampleIdOverride = toolOverrides[slot],
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = slateTheme.dockActiveBg,
                                    border = BorderStroke(1.dp, slateTheme.accent.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = "3/174",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = slateTheme.accent,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(btnShape)
                                        .clickable { onJumpToToolTarget(EditorToolbarIconSlot.THUMBNAILS) }
                                        .padding(2.dp)
                                ) {
                                    SlateToolSvgIcon(
                                        kind = SlateToolIconKind.THUMBNAILS_SIDEBAR,
                                        sampleIdOverride = toolOverrides[EditorToolbarIconSlot.THUMBNAILS],
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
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
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                SlateToolIconKind.HAND_PAN to EditorToolbarIconSlot.HAND_PAN,
                                SlateToolIconKind.SELECT_BOX to EditorToolbarIconSlot.SELECT,
                                SlateToolIconKind.PEN_FOUNTAIN to EditorToolbarIconSlot.PEN,
                                SlateToolIconKind.HIGHLIGHTER to EditorToolbarIconSlot.HIGHLIGHTER,
                                SlateToolIconKind.ERASER_STROKE to EditorToolbarIconSlot.ERASER,
                                SlateToolIconKind.LASER_POINTER to EditorToolbarIconSlot.LASER,
                                SlateToolIconKind.TEXT_STYLE to EditorToolbarIconSlot.TEXT,
                                SlateToolIconKind.SHAPES_DEFAULT to EditorToolbarIconSlot.SHAPES,
                                SlateToolIconKind.INSERT_PLUS to EditorToolbarIconSlot.INSERT
                            ).forEach { (kind, slot) ->
                                val isPen = slot == EditorToolbarIconSlot.PEN
                                val activeModifier = if (isPen) {
                                    when (ringStyle) {
                                        SlateToolSelectionRing.SOLID_PILL -> Modifier
                                            .background(slateTheme.dockActiveBg, btnShape)
                                            .border(1.dp, slateTheme.accent.copy(alpha = 0.7f), btnShape)
                                        SlateToolSelectionRing.NEON_HALO -> Modifier
                                            .background(slateTheme.accent.copy(alpha = 0.16f), btnShape)
                                            .border(1.6.dp, slateTheme.accent, btnShape)
                                        SlateToolSelectionRing.UNDERLINE_BAR -> Modifier
                                            .background(slateTheme.surface2, btnShape)
                                        SlateToolSelectionRing.ELEVATED_BADGE -> Modifier
                                            .background(slateTheme.dockActiveBg, CircleShape)
                                            .border(1.3.dp, slateTheme.accent, CircleShape)
                                    }
                                } else Modifier
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(if (isPen && ringStyle == SlateToolSelectionRing.ELEVATED_BADGE) CircleShape else btnShape)
                                            .then(activeModifier)
                                            .clickable { onJumpToToolTarget(slot) }
                                            .padding(3.dp)
                                    ) {
                                        SlateToolSvgIcon(
                                            kind = kind,
                                            sampleIdOverride = toolOverrides[slot],
                                            isSelected = isPen,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    if (isPen && ringStyle == SlateToolSelectionRing.UNDERLINE_BAR) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 1.5.dp)
                                                .width(12.dp)
                                                .height(2.dp)
                                                .clip(CircleShape)
                                                .background(slateTheme.accent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PreviewContextMode.ALL_BUTTONS -> {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .slateStyledSurface(
                                    shape = btnShape,
                                    baseColor = slateTheme.accent,
                                    accentColor = slateTheme.accent,
                                    isAccentFilled = true
                                )
                                .slateBorderEffect(
                                    cornerRadiusDp = designSpec.smallRadiusDp,
                                    borderColor = slateTheme.accent,
                                    glowColor = slateTheme.accent
                                )
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isBn) "প্রাইমারি" else "Primary",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = slateTheme.accentFg
                            )
                        }

                        Box(
                            modifier = Modifier
                                .slateStyledSurface(
                                    shape = btnShape,
                                    baseColor = slateTheme.surface2,
                                    accentColor = slateTheme.accent,
                                    isAccentFilled = false
                                )
                                .slateBorderEffect(
                                    cornerRadiusDp = designSpec.smallRadiusDp,
                                    borderColor = slateTheme.border,
                                    glowColor = slateTheme.accent
                                )
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isBn) "সেকেন্ডারি" else "Secondary",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = slateTheme.text
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = slateTheme.accent,
                            border = BorderStroke(1.dp, slateTheme.accent)
                        ) {
                            Text(
                                text = if (isBn) "চিপ" else "Chip",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = slateTheme.accentFg,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .slateStyledSurface(
                                    shape = cardShape,
                                    baseColor = slateTheme.surface,
                                    accentColor = slateTheme.accent,
                                    isAccentFilled = false
                                )
                                .slateBorderEffect(
                                    cornerRadiusDp = designSpec.cardRadiusDp,
                                    borderColor = slateTheme.border,
                                    glowColor = slateTheme.accent
                                )
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isBn) "কার্ড বক্স" else "Card Box",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = slateTheme.text
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .slateStyledSurface(
                                    shape = btnShape,
                                    baseColor = slateTheme.surface,
                                    accentColor = slateTheme.accent,
                                    isAccentFilled = false
                                )
                                .slateBorderEffect(
                                    cornerRadiusDp = designSpec.smallRadiusDp,
                                    borderColor = slateTheme.border,
                                    glowColor = slateTheme.accent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            SlateToolSvgIcon(
                                kind = SlateToolIconKind.PEN_FOUNTAIN,
                                sampleIdOverride = toolOverrides[EditorToolbarIconSlot.PEN],
                                isSelected = true,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreSegmentTabs(
    activeTab: ThemeStoreTab,
    isBn: Boolean,
    onSelectTab: (ThemeStoreTab) -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ThemeStoreTab.entries.forEach { tab ->
            val selected = activeTab == tab
            val label = when (tab) {
                ThemeStoreTab.THEMES -> if (isBn) "থিম ও ফন্ট" else "Themes & Font"
                ThemeStoreTab.ANIMATIONS -> if (isBn) "অ্যানিমেশন" else "Animations"
                ThemeStoreTab.ICONS -> if (isBn) "আইকন ও টুল" else "Icons & Tools"
                ThemeStoreTab.BUTTONS -> if (isBn) "বাটন ও গ্লাস" else "Buttons & Glass"
            }
            Surface(
                onClick = { onSelectTab(tab) },
                shape = CircleShape,
                color = if (selected) slateTheme.accent else slateTheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) slateTheme.accent else slateTheme.border
                ),
                modifier = Modifier.testTag("theme_store_tab_${tab.name}")
            ) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) slateTheme.accentFg else slateTheme.muted,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun StoreSectionLabel(text: String) {
    val slateTheme = LocalSlateTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = slateTheme.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = slateTheme.border
        )
    }
}

@Composable
private fun <T> StoreGrid(
    items: List<T>,
    columns: Int,
    gap: Dp = 8.dp,
    itemContent: @Composable (T) -> Unit
) {
    val rows = remember(items, columns) { items.chunked(columns.coerceAtLeast(1)) }
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                rowItems.forEach { item ->
                    Box(modifier = Modifier.weight(1f)) {
                        itemContent(item)
                    }
                }
                val emptySlots = columns - rowItems.size
                repeat(emptySlots.coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemePaletteCard(
    theme: SlateThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val cardRadius = designSpec.smallRadiusDp.coerceIn(6.dp, 22.dp)
    val shape = RoundedCornerShape(cardRadius)

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) slateTheme.dockActiveBg else slateTheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.2.dp,
            color = if (selected) slateTheme.accent else slateTheme.border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = theme.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(Color(theme.dark.accent))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(Color(theme.light.linearTop ?: theme.light.bgBase))
                            .border(1.dp, Color.Gray.copy(alpha = 0.35f), CircleShape)
                    )
                }
            }
            Text(
                text = theme.badge,
                fontSize = 10.sp,
                color = slateTheme.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SelectionPickCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val shape = RoundedCornerShape(designSpec.smallRadiusDp.coerceIn(6.dp, 22.dp))

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) slateTheme.dockActiveBg else slateTheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.2.dp,
            color = if (selected) slateTheme.accent else slateTheme.border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = slateTheme.accent,
                        modifier = Modifier.padding(start = 4.dp).size(14.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                color = slateTheme.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IconTargetChip(
    target: StoreIconTarget,
    selected: Boolean,
    isCustomized: Boolean,
    appOverrides: Map<SlateIconSlot, String>,
    toolOverrides: Map<EditorToolbarIconSlot, String>,
    isBn: Boolean,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpec = LocalThemeCustomization.current
    val chipShape = resolveUiShape(customSpec.buttonShape, designSpec.smallRadiusDp.coerceIn(6.dp, 20.dp))

    Surface(
        onClick = onClick,
        shape = chipShape,
        color = if (selected) slateTheme.dockActiveBg else slateTheme.surface,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) slateTheme.accent else slateTheme.border
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            when (target) {
                is StoreIconTarget.ToolTarget -> {
                    val parentSlot = target.slot.parentSlotOrNull()
                    val chosenId = toolOverrides[target.slot]
                        ?: parentSlot?.let { toolOverrides[it] }
                        ?: target.slot.defaultSampleId
                    SlateToolSvgIcon(
                        kind = target.kind,
                        sampleIdOverride = chosenId,
                        isSelected = true,
                        modifier = Modifier.size(18.dp)
                    )
                }

                is StoreIconTarget.AppTarget -> {
                    val design = IconSampleCatalog.resolveSampleDesign(target.slot, appOverrides)
                    AppIconMultiColorGlyph(
                        layers = design.layers,
                        fallback = target.fallbackVector,
                        fallbackTint = if (selected) slateTheme.accent else slateTheme.text,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = if (isBn) target.labelBn else target.labelEn,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) slateTheme.accent else slateTheme.text,
                maxLines = 1
            )
            if (isCustomized) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(slateTheme.accent)
                )
            }
        }
    }
}

@Composable
private fun ToolVariantCard(
    kind: SlateToolIconKind,
    sampleId: String,
    title: String,
    sampleIndex: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val shape = RoundedCornerShape(designSpec.smallRadiusDp.coerceIn(6.dp, 22.dp))

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) slateTheme.dockActiveBg else slateTheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.2.dp,
            color = if (selected) slateTheme.accent else slateTheme.border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(slateTheme.surface2, RoundedCornerShape(10.dp))
                    .border(1.dp, slateTheme.border, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                SlateToolSvgIcon(
                    kind = kind,
                    sampleIdOverride = sampleId,
                    isSelected = true,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Sample $sampleIndex",
                    fontSize = 9.5.sp,
                    color = slateTheme.muted,
                    maxLines = 1
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = slateTheme.accent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun AppIconVariantCard(
    design: com.example.ui.theme.IconSampleDesign,
    title: String,
    sampleIndex: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val shape = RoundedCornerShape(designSpec.smallRadiusDp.coerceIn(6.dp, 22.dp))

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) slateTheme.dockActiveBg else slateTheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.2.dp,
            color = if (selected) slateTheme.accent else slateTheme.border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(slateTheme.surface2, RoundedCornerShape(10.dp))
                    .border(1.dp, slateTheme.border, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                AppIconMultiColorGlyph(
                    layers = design.layers,
                    fallback = design.vector,
                    fallbackTint = slateTheme.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Sample $sampleIndex",
                    fontSize = 9.5.sp,
                    color = slateTheme.muted,
                    maxLines = 1
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = slateTheme.accent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun AppIconMultiColorGlyph(
    layers: List<com.example.ui.theme.MultiColorLayer>,
    fallback: ImageVector,
    fallbackTint: Color,
    modifier: Modifier = Modifier
) {
    val slateTheme = LocalSlateTheme.current
    if (layers.isNotEmpty()) {
        Canvas(modifier = modifier) {
            drawMultiColorLayers(
                layers = layers,
                surfaceBg = slateTheme.solidSurface2,
                isDark = slateTheme.isDark,
                monochromeTint = null
            )
        }
    } else {
        Icon(
            imageVector = fallback,
            contentDescription = null,
            tint = fallbackTint,
            modifier = modifier
        )
    }
}

@Composable
private fun StoreSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val shape = RoundedCornerShape(designSpec.smallRadiusDp.coerceIn(6.dp, 20.dp))

    Surface(
        shape = shape,
        color = slateTheme.surface,
        border = BorderStroke(1.dp, slateTheme.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.text
                )
                Text(
                    text = valueText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = slateTheme.accent
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = slateTheme.accent,
                    activeTrackColor = slateTheme.accent,
                    inactiveTrackColor = slateTheme.border
                ),
                modifier = Modifier.fillMaxWidth().height(30.dp)
            )
        }
    }
}
