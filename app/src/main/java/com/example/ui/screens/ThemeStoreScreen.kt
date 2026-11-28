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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.preferences.AppSettings
import com.example.data.preferences.EditorToolOverridesCodec
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.data.preferences.IconOverridesCodec
import com.example.data.preferences.PresetSlateThemes
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateButtonShape
import com.example.data.preferences.SlateButtonStyle
import com.example.data.preferences.SlateIconSlot
import com.example.data.preferences.SlateThemePreset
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
import com.example.ui.theme.ThemeCustomizationSpec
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

private sealed class StoreIconTarget {
    abstract val key: String
    abstract val labelEn: String
    abstract val labelBn: String

    abstract val barGroup: String
    abstract val slotOrder: Int

    data class ToolTarget(
        val slot: EditorToolbarIconSlot,
        val kind: SlateToolIconKind,
        override val labelEn: String,
        override val labelBn: String,
        override val barGroup: String = slot.barGroup,
        override val slotOrder: Int = 0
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
        override val barGroup: String = "APP"
        override val slotOrder: Int = 99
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
    // 1. Main Bottom Toolbar (in exact serial order) + grouped Sub-Tools
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HAND_PAN, SlateToolIconKind.HAND_PAN, "1. Hand / Pan", "১. হ্যান্ড / প্যান", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SELECT, SlateToolIconKind.SELECT_BOX, "2. Select Mode", "২. সিলেক্ট মোড", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SELECT_BOX, SlateToolIconKind.SELECT_BOX, "Select: Box", "সিলেক্ট: বক্স", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SELECT_LASSO, SlateToolIconKind.SELECT_LASSO, "Select: Lasso", "সিলেক্ট: ল্যাসো", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SELECT_STROKE, SlateToolIconKind.SELECT_STROKE, "Select: Stroke", "সিলেক্ট: স্ট্রোক", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN, SlateToolIconKind.PEN_FOUNTAIN, "3. Pen Tool", "৩. কলম টুল", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_BALLPOINT, SlateToolIconKind.PEN_BALLPOINT, "Pen: Ballpoint", "কলম: বলপয়েন্ট", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_HARD_TIP, SlateToolIconKind.PEN_HARD_TIP, "Pen: Hard-Tip", "কলম: হার্ড-টিপ", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_FOUNTAIN, SlateToolIconKind.PEN_FOUNTAIN, "Pen: Fountain", "কলম: ফাউন্টেন", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_PENCIL, SlateToolIconKind.PEN_PENCIL, "Pen: Pencil", "কলম: পেন্সিল", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_MARKER, SlateToolIconKind.PEN_MARKER, "Pen: Marker", "কলম: মার্কার", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_BRUSH, SlateToolIconKind.PEN_BRUSH, "Pen: Brush", "কলম: ব্রাশ", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.PEN_CALLIGRAPHY, SlateToolIconKind.PEN_CALLIGRAPHY, "Pen: Calligraphy", "কলম: ক্যালিগ্রাফি", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER, SlateToolIconKind.HIGHLIGHTER, "4. Highlighter", "৪. হাইলাইটার", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_FREEHAND, SlateToolIconKind.HL_FREEHAND, "Highlighter: Freehand", "হাইলাইটার: ফ্রিহ্যান্ড", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_STRAIGHT, SlateToolIconKind.HL_STRAIGHT, "Highlighter: Straight", "হাইলাইটার: সোজা", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_TEXT_SNAP, SlateToolIconKind.HL_TEXT_SNAP, "Highlighter: Smart Snap", "হাইলাইটার: স্মার্ট স্ন্যাপ", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_UNDERLINE, SlateToolIconKind.HL_UNDERLINE, "Highlighter: Underline", "হাইলাইটার: আন্ডারলাইন", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_STRIKEOUT, SlateToolIconKind.HL_STRIKEOUT, "Highlighter: Strikeout", "হাইলাইটার: স্ট্রাইকআউট", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_SQUIGGLY, SlateToolIconKind.HL_SQUIGGLY, "Highlighter: Squiggly", "হাইলাইটার: স্কুইগলি", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.HIGHLIGHTER_WAVE, SlateToolIconKind.HL_WAVE, "Highlighter: Wave", "হাইলাইটার: ওয়েভ", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.ERASER, SlateToolIconKind.ERASER_STROKE, "5. Eraser", "৫. ইরেজার", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.ERASER_STROKE, SlateToolIconKind.ERASER_STROKE, "Eraser: Stroke", "ইরেজার: স্ট্রোক", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.ERASER_PIXEL, SlateToolIconKind.ERASER_PIXEL, "Eraser: Pixel", "ইরেজার: পিক্সেল", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.LASER, SlateToolIconKind.LASER_POINTER, "6. Laser Pointer", "৬. লেজার", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.TEXT, SlateToolIconKind.TEXT_STYLE, "7. Text Tool", "৭. টেক্সট", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.SHAPES, SlateToolIconKind.SHAPES_DEFAULT, "8. Shapes", "৮. শেপস", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT, SlateToolIconKind.INSERT_PLUS, "9. Insert (+)", "৯. ইনসার্ট (+)", "MAIN"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_STICKY_NOTE, SlateToolIconKind.INSERT_STICKY_NOTE, "Insert: Sticky Note", "ইনসার্ট: স্টিকি নোট", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_IMAGE, SlateToolIconKind.INSERT_IMAGE, "Insert: Image", "ইনসার্ট: ছবি", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_SIGNATURE, SlateToolIconKind.INSERT_SIGNATURE, "Insert: Signature", "ইনসার্ট: স্বাক্ষর", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_STAMP, SlateToolIconKind.INSERT_STAMP, "Insert: Stamp", "ইনসার্ট: স্ট্যাম্প", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_STICKER, SlateToolIconKind.INSERT_STICKER, "Insert: Sticker", "ইনসার্ট: স্টিকার", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_LINK, SlateToolIconKind.INSERT_LINK, "Insert: Link", "ইনসার্ট: লিঙ্ক", "SUB_TOOLS"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.INSERT_VOICE_NOTE, SlateToolIconKind.INSERT_VOICE_NOTE, "Insert: Voice Note", "ইনসার্ট: ভয়েস নোট", "SUB_TOOLS"),

    // 2. Left Small Toolbar
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.TREASURE_BOX, SlateToolIconKind.TREASURE_BOX, "Treasure Box", "ট্রেজার বক্স", "LEFT"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.MORE, SlateToolIconKind.MORE_MENU, "More Menu", "আরও মেনু", "LEFT"),

    // 3. Right Small Toolbar
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.UNDO, SlateToolIconKind.UNDO_ARROW, "Undo", "আনডু", "RIGHT"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.REDO, SlateToolIconKind.REDO_ARROW, "Redo", "রিডু", "RIGHT"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.ADD_PAGE, SlateToolIconKind.ADD_PAGE, "Add Page", "পেজ যোগ", "RIGHT"),
    StoreIconTarget.ToolTarget(EditorToolbarIconSlot.THUMBNAILS, SlateToolIconKind.THUMBNAILS_SIDEBAR, "Page Thumbnails", "পেজ থাম্বনেইল", "RIGHT"),

    // 4. Home & App UI Icons
    StoreIconTarget.AppTarget(SlateIconSlot.FOLDER, AppIcons.Folder, "Folder Card", "ফোল্ডার কার্ড"),
    StoreIconTarget.AppTarget(SlateIconSlot.PDF_FILE, AppIcons.Description, "Document / PDF", "ডকুমেন্ট / PDF"),
    StoreIconTarget.AppTarget(SlateIconSlot.HOME, AppIcons.NavHomeOutline, "Home Nav", "হোম ন্যাভ"),
    StoreIconTarget.AppTarget(SlateIconSlot.RECENT, AppIcons.NavRecentClock, "Recent Nav", "সাম্প্রতিক ন্যাভ"),
    StoreIconTarget.AppTarget(SlateIconSlot.FAVORITES, AppIcons.NavStarOutline, "Favorites Star", "ফেভারিট স্টার"),
    StoreIconTarget.AppTarget(SlateIconSlot.SETTINGS, AppIcons.SettingsSliders, "Settings Gear", "সেটিংস গিয়ার"),
    StoreIconTarget.AppTarget(SlateIconSlot.SYNC, AppIcons.SyncRefresh, "Sync", "সিঙ্ক"),
    StoreIconTarget.AppTarget(SlateIconSlot.SEARCH, Icons.Default.Search, "Search", "সার্চ"),
    StoreIconTarget.AppTarget(SlateIconSlot.THEME_STORE, AppIcons.ColorLens, "Theme Store", "থিম স্টোর"),
    StoreIconTarget.AppTarget(SlateIconSlot.SCANNER, AppIcons.CameraAlt, "Cam Scan", "ক্যাম স্ক্যান"),
    StoreIconTarget.AppTarget(SlateIconSlot.RECORD, AppIcons.Videocam, "Recording", "রেকর্ডিং"),
    StoreIconTarget.AppTarget(SlateIconSlot.RECYCLE_BIN, AppIcons.DeleteSweep, "Trash Bin", "ট্র্যাশ বিন")
)

private val StoreIndexedTargets = StoreIconTargets.withIndex().toList()
private val StoreMainBarTargets = StoreIndexedTargets.filter { it.value.barGroup == "MAIN" }
private val StoreSubToolTargets = StoreIndexedTargets.filter { it.value.barGroup == "SUB_TOOLS" }
private val StoreLeftAndRightTargets = StoreIndexedTargets.filter { it.value.barGroup == "LEFT" || it.value.barGroup == "RIGHT" }
private val StoreAppUiTargets = StoreIndexedTargets.filter { it.value.barGroup == "APP" }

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

    val rainbowThemes = remember {
        val byId = PresetSlateThemes.associateBy { it.id }
        StoreRainbowThemeOrder.mapNotNull { byId[it] }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .slateThemeBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Bar: Back arrow, "SLATE Theme Store", Light/Dark half-moon toggle, Reset pill
            StoreTopBar(
                title = "SLATE Theme Store",
                isDark = slateTheme.isDark,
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
                    viewModel.resetThemeStoreDefaults()
                }
            )

            // 2. Sticky Context-Aware Live Preview
            StickyLivePreviewCard(
                themeName = slateTheme.preset.name,
                animName = settings.bgPattern.localizedLabel(s),
                previewMode = previewMode,
                onSelectPreviewMode = { mode ->
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    previewMode = mode
                },
                onJumpToToolTarget = { slot ->
                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                    val idx = StoreIconTargets.indexOfFirst {
                        it is StoreIconTarget.ToolTarget && it.slot == slot
                    }
                    if (idx >= 0) {
                        activeIconTargetIndex = idx
                        activeTab = ThemeStoreTab.ICONS
                        previewMode = PreviewContextMode.EDITOR_BARS
                    }
                }
            )

            Spacer(Modifier.height(4.dp))

            // 3. Four Horizontal Segment Tabs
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
                    contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 6.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        ThemeStoreTab.THEMES -> {
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "মিনিমালিস্ট রেইনবো থিম (লাইট ও ডার্ক সিঙ্ক)"
                                    else "Minimalist Rainbow Themes (Light & Dark Synced)"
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
                        }

                        ThemeStoreTab.ANIMATIONS -> {
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "স্থির ও প্রশান্ত অ্যাম্বিয়েন্ট অ্যানিমেশন"
                                    else "Static & Calm Ambient Animations"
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
                                    text = if (isBn) "ডাইনামিক প্রবহমান অ্যানিমেশন"
                                    else "Dynamic Flowing Animations"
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
                        }

                        ThemeStoreTab.ICONS -> {
                            item {
                                StoreSectionLabel(text = s.themeBarMainLabel)
                                Spacer(Modifier.height(4.dp))
                                IconTargetSelectorBar(
                                    targets = StoreMainBarTargets,
                                    activeTarget = activeIconTarget,
                                    appOverrides = appIconOverrides,
                                    toolOverrides = toolIconOverrides,
                                    isBn = isBn,
                                    onSelect = { idx ->
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeIconTargetIndex = idx
                                    }
                                )
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "সাব-টুল ও মেনু আইটেম (সিলেক্ট, ৭ কলম, ৭ হাইলাইটার, ইরেজার, ৭ ইনসার্ট)"
                                    else "Sub-Tools (Select, 7 Pens, 7 Highlighters, Eraser, 7 Insert Items)"
                                )
                                Spacer(Modifier.height(4.dp))
                                IconTargetSelectorBar(
                                    targets = StoreSubToolTargets,
                                    activeTarget = activeIconTarget,
                                    appOverrides = appIconOverrides,
                                    toolOverrides = toolIconOverrides,
                                    isBn = isBn,
                                    onSelect = { idx ->
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeIconTargetIndex = idx
                                    }
                                )
                            }
                            item {
                                StoreSectionLabel(text = "${s.themeBarLeftLabel} & ${s.themeBarRightLabel}")
                                Spacer(Modifier.height(4.dp))
                                IconTargetSelectorBar(
                                    targets = StoreLeftAndRightTargets,
                                    activeTarget = activeIconTarget,
                                    appOverrides = appIconOverrides,
                                    toolOverrides = toolIconOverrides,
                                    isBn = isBn,
                                    onSelect = { idx ->
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeIconTargetIndex = idx
                                    }
                                )
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "হোম ও অ্যাপ আইকন" else "Home & App Icons"
                                )
                                Spacer(Modifier.height(4.dp))
                                IconTargetSelectorBar(
                                    targets = StoreAppUiTargets,
                                    activeTarget = activeIconTarget,
                                    appOverrides = appIconOverrides,
                                    toolOverrides = toolIconOverrides,
                                    isBn = isBn,
                                    onSelect = { idx ->
                                        ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                        activeIconTargetIndex = idx
                                    }
                                )
                            }
                            item {
                                val targetLabel = if (isBn) activeIconTarget.labelBn else activeIconTarget.labelEn
                                StoreSectionLabel(
                                    text = if (isBn) "২. \"$targetLabel\"-এর রঙিন স্যাম্পল বেছে নিন"
                                    else "2. Pick Colorful Sample for \"$targetLabel\""
                                )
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
                        }

                        ThemeStoreTab.BUTTONS -> {
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "রিয়েল-টাইম বর্ডার ও রাউন্ডনেস স্লাইডার"
                                    else "Real-Time Border & Roundness Sliders"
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
                                }
                            }
                            item {
                                StoreSectionLabel(
                                    text = if (isBn) "৮টি বাটন ও সারফেস ডিজাইন স্যাম্পল"
                                    else "8 Button & Surface Design Samples"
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
                                    text = if (isBn) "৬টি বাটন শেপ জ্যামিতি স্যাম্পল"
                                    else "6 Button Shape Geometry Samples"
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
    isDark: Boolean,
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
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
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = slateTheme.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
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
                // Crisp ◐ Light/Dark contrast symbol
                val glyphCol = slateTheme.text
                Canvas(modifier = Modifier.size(16.dp)) {
                    drawCircle(
                        color = glyphCol,
                        radius = size.minDimension * 0.44f,
                        style = Stroke(width = 1.6.dp.toPx())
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

            Box(
                modifier = Modifier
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
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Reset",
                    fontSize = 11.sp,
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
    onSelectPreviewMode: (PreviewContextMode) -> Unit,
    onJumpToToolTarget: (EditorToolbarIconSlot) -> Unit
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
            // Preview Header Row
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
                            PreviewContextMode.APP_AND_TOOLBARS -> "App + Toolbars"
                            PreviewContextMode.EDITOR_BARS -> "3 Editor Bars"
                            PreviewContextMode.ALL_BUTTONS -> "All Buttons"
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Preview Pane Body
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
                                        text = "Files",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = slateTheme.text
                                    )
                                    ThemedIcon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = slateTheme.text,
                                        slot = SlateIconSlot.SEARCH,
                                        modifier = Modifier.size(15.dp)
                                    )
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
                                        text = "Open Note",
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
                                    SlateToolSvgIcon(SlateToolIconKind.HAND_PAN, modifier = Modifier.size(18.dp))
                                    SlateToolSvgIcon(SlateToolIconKind.PEN_FOUNTAIN, isSelected = true, modifier = Modifier.size(18.dp))
                                    SlateToolSvgIcon(SlateToolIconKind.HIGHLIGHTER, modifier = Modifier.size(18.dp))
                                    SlateToolSvgIcon(SlateToolIconKind.ERASER_STROKE, modifier = Modifier.size(18.dp))
                                    SlateToolSvgIcon(SlateToolIconKind.SHAPES_DEFAULT, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                PreviewContextMode.EDITOR_BARS -> {
                    val dockShape = RoundedCornerShape(designSpec.toolbarRadiusDp)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        // Top Row: Left Small Toolbar + Right Small Toolbar (matching actual editor bars)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left Small Toolbar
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
                                        SlateToolSvgIcon(kind, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            // Right Small Toolbar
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
                                        SlateToolSvgIcon(kind, modifier = Modifier.size(18.dp))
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
                                    SlateToolSvgIcon(SlateToolIconKind.THUMBNAILS_SIDEBAR, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // Bottom Row: Main 9-tool Toolbar in exact serial order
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
                                Box(
                                    modifier = Modifier
                                        .clip(btnShape)
                                        .then(
                                            if (isPen) {
                                                Modifier
                                                    .background(slateTheme.dockActiveBg, btnShape)
                                                    .border(1.dp, slateTheme.accent.copy(alpha = 0.7f), btnShape)
                                            } else Modifier
                                        )
                                        .clickable { onJumpToToolTarget(slot) }
                                        .padding(3.dp)
                                ) {
                                    SlateToolSvgIcon(
                                        kind = kind,
                                        isSelected = isPen,
                                        modifier = Modifier.size(19.dp)
                                    )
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
                        // Primary button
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
                                text = "Primary",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = slateTheme.accentFg
                            )
                        }

                        // Secondary button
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
                                text = "Secondary",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = slateTheme.text
                            )
                        }

                        // Chip
                        Surface(
                            shape = CircleShape,
                            color = slateTheme.accent,
                            border = BorderStroke(1.dp, slateTheme.accent)
                        ) {
                            Text(
                                text = "Chip",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = slateTheme.accentFg,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }

                        // Card Box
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
                                text = "Card Box",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = slateTheme.text
                            )
                        }

                        // Icon Button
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
                ThemeStoreTab.THEMES -> if (isBn) "থিম (৮)" else "Themes (8)"
                ThemeStoreTab.ANIMATIONS -> if (isBn) "অ্যানিমেশন (১০)" else "Animations (10)"
                ThemeStoreTab.ICONS -> if (isBn) "সব আইকন ও টুল" else "All Icons & Tools"
                ThemeStoreTab.BUTTONS -> if (isBn) "বাটন, বর্ডার ও স্লাইডার" else "Buttons, Borders & Sliders"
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
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = slateTheme.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
private fun IconTargetSelectorBar(
    targets: List<IndexedValue<StoreIconTarget>>,
    activeTarget: StoreIconTarget,
    appOverrides: Map<SlateIconSlot, String>,
    toolOverrides: Map<EditorToolbarIconSlot, String>,
    isBn: Boolean,
    onSelect: (Int) -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val customSpec = LocalThemeCustomization.current
    val chipShape = resolveUiShape(customSpec.buttonShape, designSpec.smallRadiusDp.coerceIn(6.dp, 20.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        targets.forEach { (globalIndex, target) ->
            val selected = target.key == activeTarget.key
            Surface(
                onClick = { onSelect(globalIndex) },
                shape = chipShape,
                color = if (selected) slateTheme.dockActiveBg else slateTheme.surface,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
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
                }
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
