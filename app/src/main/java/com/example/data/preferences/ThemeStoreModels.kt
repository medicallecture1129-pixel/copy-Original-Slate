package com.example.data.preferences

import androidx.core.graphics.ColorUtils
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.BanglaStrings
import com.example.model.NotebookCoverStyle
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

object SlateThemeHarmony {
    fun adaptAccentForMode(colorArgb: Int, isDark: Boolean): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(colorArgb, hsl)
        hsl[2] = if (isDark) {
            hsl[2].coerceIn(0.56f, 0.76f)
        } else {
            hsl[2].coerceIn(0.32f, 0.50f)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    fun adaptBorderForMode(borderArgb: Int, isDark: Boolean): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(borderArgb, hsl)
        hsl[2] = if (isDark) {
            hsl[2].coerceIn(0.45f, 0.68f)
        } else {
            hsl[2].coerceIn(0.36f, 0.62f)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    fun deriveDarkBgFromLight(lightBgArgb: Int, accentArgb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(lightBgArgb, hsl)
        val accentHsl = FloatArray(3)
        ColorUtils.colorToHSL(accentArgb, accentHsl)
        val hue = if (hsl[1] > 0.08f) hsl[0] else accentHsl[0]
        val sat = (hsl[1].coerceAtLeast(accentHsl[1] * 0.45f)).coerceIn(0.10f, 0.34f)
        return ColorUtils.HSLToColor(floatArrayOf(hue, sat, 0.075f))
    }

    fun deriveDarkSurfaceFromLight(lightSurfArgb: Int, darkBgArgb: Int, accentArgb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(darkBgArgb, hsl)
        val accentHsl = FloatArray(3)
        ColorUtils.colorToHSL(accentArgb, accentHsl)
        val hue = if (hsl[1] > 0.05f) hsl[0] else accentHsl[0]
        val sat = (hsl[1] * 0.9f).coerceIn(0.08f, 0.30f)
        return ColorUtils.HSLToColor(floatArrayOf(hue, sat, 0.135f))
    }

    fun deriveLightBgFromDark(darkBgArgb: Int, accentArgb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(darkBgArgb, hsl)
        val accentHsl = FloatArray(3)
        ColorUtils.colorToHSL(accentArgb, accentHsl)
        val hue = if (hsl[1] > 0.08f) hsl[0] else accentHsl[0]
        val sat = (hsl[1] * 0.65f).coerceIn(0.10f, 0.35f)
        return ColorUtils.HSLToColor(floatArrayOf(hue, sat, 0.955f))
    }

    fun deriveLightSurfaceFromDark(darkSurfArgb: Int, lightBgArgb: Int): Int {
        return ColorUtils.blendARGB(lightBgArgb, 0xFFFFFFFF.toInt(), 0.78f)
    }
}

@Serializable
enum class SlateIconPack(val label: String, val subtitle: String) {
    MODERN_DUOTONE("Modern Duotone", "Crisp accented UI icons"),
    MINIMAL_LINE("Minimal Line", "Clean ultra-light strokes"),
    FILLED_SOLID("Bold Solid", "Filled badge icon containers"),
    NEON_GLOW("Neon Cyber", "Luminous halo accent glow"),
    SOFT_CLAY("Soft 3D Clay", "Tactile rounded squircle pills"),
    SKETCH_INK("Sketch Ink", "Hand-drawn notebook rings")
}

@Serializable
enum class SlateToolIconStyle(val label: String, val subtitle: String) {
    REALISTIC_STUDIO("Studio 3D", "Rich layered pens & brushes"),
    FLAT_MINIMAL("Flat Vector", "Sleek minimal geometric tools"),
    NEON_CYBER("Neon Glow", "Cyber dark core + glow rim"),
    SKETCH_NOTE("Sketch Ink", "Artistic hand-drawn strokes")
}

@Serializable
enum class SlateUiFont(val label: String, val subtitle: String, val sample: String) {
    SYSTEM_BENGALI("Noto Sans", "Clean Bangla & English UI", "SLATE নোট • Abc 123"),
    HIND_SILIGURI("Hind Siliguri", "Friendly modern Bangla", "স্ল্যাট স্টুডিও • Abc 123"),
    PLUS_JAKARTA("Plus Jakarta", "Crisp geometric studio UI", "Modern Studio • বাংলা"),
    JETBRAINS_MONO("JetBrains Mono", "Technical developer font", "SLATE_v2 // নোট 2026"),
    EDITORIAL_SERIF("Editorial Serif", "Classic academic book feel", "Academic Notes • বাংলা")
}

@Serializable
enum class SlateSurfaceStyle(val label: String, val subtitle: String) {
    FROSTED_GLASS("Frosted Glass", "Translucent layered glass"),
    SOLID_CRISP("Solid Crisp", "High-clarity opaque cards"),
    AMOLED_PURE("Pure AMOLED", "True #000000 battery-saving dark"),
    NEON_BORDER("Neon Rim", "Luminous accent edge glow")
}

@Serializable
enum class SlateBgPattern(
    val label: String,
    val labelBn: String,
    val subtitle: String,
    val subtitleBn: String,
    val isDynamic: Boolean
) {
    NONE(
        label = "Pure Static Tint",
        labelBn = "স্থির ক্লিন টিন্ট",
        subtitle = "Zero-distraction serene static backdrop",
        subtitleBn = "একদম স্থির ও শান্ত মিনিমাল ব্যাকগ্রাউন্ড",
        isDynamic = false
    ),
    AURORA_MESH(
        label = "Aurora Soft Breathe",
        labelBn = "অরোরা সফট ব্রিদ",
        subtitle = "Slow dual-corner atmospheric breath",
        subtitleBn = "ধীরে শ্বাস নেওয়া ডুয়াল-কর্নার গ্লো",
        isDynamic = false
    ),
    SOFT_PAPER(
        label = "Paper Micro-Grain",
        labelBn = "পেপার মাইক্রো-গ্রেইন",
        subtitle = "Fine study notebook paper texture",
        subtitleBn = "কাগজের সূক্ষ্ম টেক্সচার ও ফোকাস",
        isDynamic = false
    ),
    CALM_VIGNETTE(
        label = "Calm Corner Vignette",
        labelBn = "প্রশান্ত কর্নার ভিনিয়েট",
        subtitle = "Soft top & bottom ambient halo",
        subtitleBn = "ওপর-নিচে মৃদু স্ট্যাটিক আভা",
        isDynamic = false
    ),
    DOT_MATRIX(
        label = "Dot Matrix Grid",
        labelBn = "ডট ম্যাট্রিক্স গ্রিড",
        subtitle = "Clean study notebook dot pattern",
        subtitleBn = "নোটবুকের সূক্ষ্ম ডট গ্রিড প্যাটার্ন",
        isDynamic = false
    ),
    BLUEPRINT_GRID(
        label = "Blueprint Tech Grid",
        labelBn = "ব্লুপ্রিন্ট টেক গ্রিড",
        subtitle = "Fine architectural drafting grid",
        subtitleBn = "সূক্ষ্ম ইঞ্জিনিয়ারিং গ্রিড লাইন",
        isDynamic = false
    ),
    FLOATING_BOKEH(
        label = "Floating Bokeh Orbs",
        labelBn = "ভাসমান বোকেহ অর্বস",
        subtitle = "Soft translucent drifting light orbs",
        subtitleBn = "নরম ট্রান্সলুসেন্ট আলোক গোলক",
        isDynamic = true
    ),
    SILK_WAVES(
        label = "Drifting Silk Waves",
        labelBn = "সিল্ক আলোর ঢেউ",
        subtitle = "Smooth undulating silk light ribbons",
        subtitleBn = "মসৃণ ঢেউয়ের মতো চলমান আলো",
        isDynamic = true
    ),
    STARLIGHT_PARALLAX(
        label = "Starlight Parallax",
        labelBn = "নক্ষত্র প্যারালাক্স",
        subtitle = "Gentle twinkling night & dusk particles",
        subtitleBn = "মৃদু মিটমিটে নক্ষত্র কণা",
        isDynamic = true
    ),
    ZEN_RIPPLES(
        label = "Zen Ink Ripples",
        labelBn = "জেন ইঙ্ক রিপলস",
        subtitle = "Calm expanding concentric ink rings",
        subtitleBn = "ধীরে ছড়িয়ে পড়া প্রশান্ত রিং",
        isDynamic = true
    ),
    PRISM_SWEEP(
        label = "Prism Light Sweep",
        labelBn = "প্রিজম আলোর রশ্মি",
        subtitle = "Diagonal architectural light beam",
        subtitleBn = "আড়াআড়ি আর্কিটেকচারাল আলোর রশ্মি",
        isDynamic = true
    ),
    FIREFLY_MIST(
        label = "Firefly Margin Mist",
        labelBn = "জোনাকি নোট মিস্ট",
        subtitle = "Warm gentle floating focus sparks",
        subtitleBn = "নরম ভাসমান জোনাকি আলোক কণা",
        isDynamic = true
    )
}

@Serializable
enum class SlateDockStyle(val label: String, val subtitle: String) {
    FLOATING_PILL("Floating Pill", "Rounded floating studio bar"),
    SLIM_RAIL("Slim Edge", "Compact sleek rail look"),
    CLASSIC_BAR("Classic Pro", "Structured studio toolbar")
}

@Serializable
enum class SlateSoundHapticProfile(val label: String, val subtitle: String) {
    SILENT("Silent", "Visual feedback only"),
    CRISP_TAP("Crisp Tap", "Mechanical click + snappy haptic"),
    SOFT_PAPER("Soft Paper", "Gentle tactile rustle feel")
}

@Serializable
enum class SlateLauncherIconStyle(
    val label: String,
    val subtitle: String,
    val aliasClassName: String
) {
    DEFAULT_SLATE("SLATE Classic", "Signature blue studio icon", "com.example.LauncherDefault"),
    DARK_OBSIDIAN("Dark Obsidian", "Matte black & champagne gold", "com.example.LauncherObsidian"),
    NEON_CYBER("Neon Pulse", "Midnight cyber cyan & magenta", "com.example.LauncherNeon"),
    MINIMAL_WHITE("Minimal Paper", "Clean ivory & ink nib", "com.example.LauncherMinimal")
}

@Serializable
enum class SlateButtonStyle(val label: String, val subtitle: String) {
    FROSTED_GLASS("Frosted Glass", "Translucent blur & crisp glass edge"),
    SOFT_CLAY("Soft 3D Clay", "Plush elevated pillow 3D shadow"),
    CRISP_SOLID("Solid Crisp", "High-clarity opaque studio card"),
    TINTED_PILL("Tinted Pill", "Borderless soft accent-tinted fill"),
    BLUR_ACRYLIC("Double Ring", "Dual inner/outer ring frame"),
    SOFT_GRADIENT("Luminous Rim", "Glowing accent edge sheen"),
    NEON_CORE("Neon Cyber", "Deep core with luminous accent edge"),
    OUTLINE_GHOST("Dashed Sketch", "Hand-drawn notebook dash outline")
}

@Serializable
enum class SlateButtonShape(
    val label: String,
    val labelBn: String,
    val subtitle: String,
    val subtitleBn: String
) {
    SMOOTH_ROUND("Smooth Rounded", "স্মুথ রাউন্ডেড", "Follows slider corner radius", "স্লাইডার অনুযায়ী গোল কর্নার"),
    CAPSULE_PILL("Capsule Pill", "ক্যাপসুল পিল", "Full capsule pill endpoints", "সম্পূর্ণ গোল ক্যাপসুল বাটন"),
    SQUIRCLE_PRO("Squircle Pro", "স্কোয়ার্কল প্রো", "Super-ellipse soft square corners", "মসৃণ সুপার-ইলিপ্স কর্নার"),
    CHAMFER_TECH("Chamfer Tech", "চ্যাম্ফার টেক", "45° cut modern tech corners", "৪৫° কাটা আধুনিক টেক কর্নার"),
    DIAGONAL_LEAF("Diagonal Leaf", "ডায়াগোনাল লিফ", "Asymmetric curved & crisp corners", "দুই কোণা গোল ও দুই কোণা সূক্ষ্ম"),
    SIDE_BRACKETS("Side Brackets", "সাইড ব্র্যাকেট", "Open dual side accent brackets", "দুই পাশে খোলা ব্র্যাকেট স্টাইল")
}

@Serializable
enum class SlateBorderStyle(val label: String, val subtitle: String) {
    HAIRLINE("Hairline", "Crisp subtle studio outline"),
    BOLD_FRAME("Bold Frame", "Strong structured frame border"),
    NEON_GLOW_RIM("Luminous Rim", "Glowing outer accent halo rim"),
    DASHED_SKETCH("Dashed Sketch", "Hand-drawn notebook dash stroke"),
    DOUBLE_FRAME("Double Ring", "Editorial dual-border frame"),
    LEFT_ACCENT_BAR("Accent Spine", "Signature colored left highlight bar"),
    BORDERLESS_SHADOW("Borderless Float", "Clean borderless soft float")
}

@Serializable
enum class SlateIconFrameShape(val label: String, val subtitle: String) {
    AUTO_PACK("Auto Pack", "Uses active icon pack shape"),
    SQUIRCLE("Squircle", "Smooth rounded-square badge"),
    CIRCLE("Circle", "Clean circular badge container"),
    CUT_CORNER("Chamfer Cut", "Cyber angled corner badge"),
    NO_FRAME("Pure Glyph", "Floating icon without background")
}

@Serializable
enum class SlateFolderStyle(val label: String, val subtitle: String) {
    CLASSIC_TAB("Classic Tab", "Signature raised folder tab look"),
    GLASS_SLEEVE("Glass Binder", "Translucent glass sleeve & accent bar"),
    MINIMAL_CARD("Minimal Tile", "Clean modern card with soft badge"),
    NEON_HUD("Cyber HUD", "Glowing tech bracket folder frame")
}

@Serializable
enum class SlateIconSlot(
    val labelEn: String,
    val labelBn: String,
    val defaultSampleId: String
) {
    HOME("Home Nav", "হোম ন্যাভ", "home_classic"),
    RECENT("Recent Nav", "সাম্প্রতিক", "recent_clock"),
    FAVORITES("Favorites Star", "ফেভারিট", "fav_star"),
    SETTINGS("Settings Gear", "সেটিংস", "settings_sliders"),
    FOLDER("Folder Card", "ফোল্ডার", "folder_classic"),
    PDF_FILE("Document / PDF", "ডকুমেন্ট / PDF", "pdf_classic"),
    SYNC("Cloud Sync", "সিঙ্ক", "sync_emerald"),
    SEARCH("Search", "খুঁজুন", "search_lens"),
    THEME_STORE("Theme Store", "থিম স্টোর", "theme_palette"),
    SCANNER("Cam Scan", "ক্যাম স্ক্যান", "scan_camera"),
    RECORD("Class Recording", "রেকর্ডিং", "rec_cam"),
    RECYCLE_BIN("Recycle Bin", "রিসাইকেল বিন", "trash_sweep"),
    BOOKMARK("Bookmark", "বুকমার্ক", "bookmark_ribbon"),
    BACK("Back Arrow", "ব্যাক", "back_arrow"),
    MENU("Menu", "মেনু", "menu_drawer"),
    MORE("More Menu", "আরও মেনু", "more_dots"),
    PEN("Pen Tool", "কলম টুল", "pen_fountain"),
    HIGHLIGHTER("Highlighter", "হাইলাইটার", "hl_chisel"),
    ERASER("Eraser", "ইরেজার", "eraser_block"),
    TEXT("Text Tool", "টেক্সট টুল", "text_serif")
}

object IconOverridesCodec {
    private val json = Json { ignoreUnknownKeys = true }
    fun decode(raw: String): Map<SlateIconSlot, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val map = json.decodeFromString<Map<String, String>>(raw)
            buildMap {
                map.forEach { (k, v) ->
                    val slot = runCatching { SlateIconSlot.valueOf(k) }.getOrNull()
                    if (slot != null && v.isNotBlank()) put(slot, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encode(map: Map<SlateIconSlot, String>): String {
        if (map.isEmpty()) return ""
        val raw = map.entries.associate { (k, v) -> k.name to v }
        return runCatching { json.encodeToString(raw) }.getOrDefault("")
    }

    fun decodeRawStringMap(raw: String): Map<String, String> =
        decode(raw).entries.associate { (k, v) -> k.name to v }
}

@Serializable
enum class SlateToolSelectionRing(val label: String, val subtitle: String) {
    SOLID_PILL("Solid Pill", "Tinted pill highlight behind active tool"),
    NEON_HALO("Neon Halo", "Luminous outer glow ring & crisp border"),
    UNDERLINE_BAR("Accent Bar", "Clean underline indicator below active tool"),
    ELEVATED_BADGE("Elevated Pop", "Raised tactile badge with accent ring")
}

/**
 * Serialized in exact order of the 3 SLATE PDF Editor toolbars + sub-tools:
 * Main Toolbar: Pan/Hand -> Select (+ Box, Lasso, Stroke) -> Pen (+ 7 Nibs) -> Highlighter
 *               -> Eraser (+ Stroke, Pixel) -> Laser -> Text -> Shapes -> Insert (+)
 * Left/Right Utility Bars: Treasure Box, Undo, Redo, Thumbnails, Add Page, Fullscreen, More.
 */
@Serializable
enum class EditorToolbarIconSlot(
    val labelEn: String,
    val labelBn: String,
    val defaultSampleId: String,
    val parentSlotName: String? = null,
    val barGroup: String = "MAIN"
) {
    HAND_PAN("Pan / Hand", "হ্যান্ড / প্যান", "pan_open_palm", null, "MAIN"),
    SELECT("Select Tool", "সিলেক্ট টুল", "sel_marquee", null, "MAIN"),
    SELECT_BOX("Select: Box", "সিলেক্ট: বক্স", "sel_marquee", "SELECT", "SUB_SELECT"),
    SELECT_LASSO("Select: Lasso", "সিলেক্ট: ল্যাসো", "sel_lasso_violet", "SELECT", "SUB_SELECT"),
    SELECT_STROKE("Select: Stroke", "সিলেক্ট: স্ট্রোক", "sel_stroke_amber", "SELECT", "SUB_SELECT"),
    PEN("Pen Tool", "কলম টুল", "pen_classic_nib", null, "MAIN"),
    PEN_BALLPOINT("Pen: Ballpoint", "কলম: বলপয়েন্ট", "pen_bp_blue", "PEN", "SUB_PEN"),
    PEN_HARD_TIP("Pen: Hard-Tip", "কলম: হার্ড-টিপ", "pen_ht_fineliner", "PEN", "SUB_PEN"),
    PEN_FOUNTAIN("Pen: Fountain", "কলম: ফাউন্টেন", "pen_classic_nib", "PEN", "SUB_PEN"),
    PEN_PENCIL("Pen: Pencil", "কলম: পেন্সিল", "pen_pc_graphite", "PEN", "SUB_PEN"),
    PEN_MARKER("Pen: Marker", "কলম: মার্কার", "pen_mk_bold", "PEN", "SUB_PEN"),
    PEN_BRUSH("Pen: Brush", "কলম: ব্রাশ", "pen_br_watercolor", "PEN", "SUB_PEN"),
    PEN_CALLIGRAPHY("Pen: Calligraphy", "কলম: ক্যালিগ্রাফি", "pen_cg_quill", "PEN", "SUB_PEN"),
    HIGHLIGHTER("Highlighter", "হাইলাইটার", "hl_chisel", null, "MAIN"),
    ERASER("Eraser Tool", "ইরেজার টুল", "era_block", null, "MAIN"),
    ERASER_STROKE("Eraser: Stroke", "ইরেজার: স্ট্রোক", "era_block", "ERASER", "SUB_ERASER"),
    ERASER_PIXEL("Eraser: Pixel", "ইরেজার: পিক্সেল", "era_px_grid", "ERASER", "SUB_ERASER"),
    LASER("Laser Pointer", "লেজার পয়েন্টার", "las_wand", null, "MAIN"),
    TEXT("Text Tool", "টেক্সট টুল", "txt_dashed", null, "MAIN"),
    SHAPES("Auto-Shapes", "শেপ টুল", "shp_trio", null, "MAIN"),
    INSERT("Insert (+)", "ইনসার্ট (+)", "ins_badge", null, "MAIN"),
    TREASURE_BOX("Treasure Box", "ট্রেজার বক্স", "tr_chest", null, "LEFT"),
    UNDO("Undo", "আনডু", "undo_sky", null, "RIGHT"),
    REDO("Redo", "রিডু", "redo_sky", null, "RIGHT"),
    ADD_PAGE("Add Page", "পেজ যোগ", "pg_fold", null, "RIGHT"),
    THUMBNAILS("Page Thumbnails", "পেজ থাম্বনেইল", "thumb_drawer", null, "RIGHT"),
    FULLSCREEN("Fullscreen", "ফুলস্ক্রিন", "fs_emerald", null, "RIGHT"),
    MORE("More Menu", "আরও মেনু", "more_dots_tri", null, "LEFT");

    fun parentSlotOrNull(): EditorToolbarIconSlot? =
        parentSlotName?.let { name -> runCatching { valueOf(name) }.getOrNull() }
}

object EditorToolOverridesCodec {
    private val json = Json { ignoreUnknownKeys = true }
    fun decode(raw: String): Map<EditorToolbarIconSlot, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val map = json.decodeFromString<Map<String, String>>(raw)
            buildMap {
                map.forEach { (k, v) ->
                    val slot = runCatching { EditorToolbarIconSlot.valueOf(k) }.getOrNull()
                    if (slot != null && v.isNotBlank()) put(slot, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encode(map: Map<EditorToolbarIconSlot, String>): String {
        if (map.isEmpty()) return ""
        val raw = map.entries.associate { (k, v) -> k.name to v }
        return runCatching { json.encodeToString(raw) }.getOrDefault("")
    }

    fun decodeRawStringMap(raw: String): Map<String, String> =
        decode(raw).entries.associate { (k, v) -> k.name to v }
}

data class SlateProLookCombo(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
    val subtitleBn: String,
    val themeId: String,
    val iconPack: SlateIconPack,
    val toolIconStyle: SlateToolIconStyle,
    val uiFont: SlateUiFont,
    val surfaceStyle: SlateSurfaceStyle,
    val bgPattern: SlateBgPattern,
    val dockStyle: SlateDockStyle,
    val buttonStyle: SlateButtonStyle,
    val borderStyle: SlateBorderStyle,
    val iconFrameShape: SlateIconFrameShape,
    val folderStyle: SlateFolderStyle,
    val toolSelectionRing: SlateToolSelectionRing,
    val cornerRadiusScale: Float = 1.0f,
    val blurIntensity: Float = 0.35f,
    val borderWidthScale: Float = 1.0f
) {
    fun localizedTitle(s: AppStrings): String = if (isBn(s)) titleBn else titleEn
    fun localizedSubtitle(s: AppStrings): String = if (isBn(s)) subtitleBn else subtitleEn
}

private fun isBn(s: AppStrings): Boolean = s === BanglaStrings

fun SlateIconSlot.localizedLabel(s: AppStrings): String = if (isBn(s)) labelBn else labelEn

fun SlateButtonStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateButtonStyle.FROSTED_GLASS -> "ফ্রস্টেড গ্লাস"
    SlateButtonStyle.SOFT_CLAY -> "সফট ৩ডি ক্লে"
    SlateButtonStyle.CRISP_SOLID -> "সলিড ক্রিস্প"
    SlateButtonStyle.TINTED_PILL -> "টিন্টেড পিল"
    SlateButtonStyle.BLUR_ACRYLIC -> "ডাবল রিং"
    SlateButtonStyle.SOFT_GRADIENT -> "লুমিনাস রিম"
    SlateButtonStyle.NEON_CORE -> "নিয়ন সাইবার"
    SlateButtonStyle.OUTLINE_GHOST -> "ড্যাশড স্কেচ"
}

fun SlateButtonStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateButtonStyle.FROSTED_GLASS -> "ট্রান্সলুসেন্ট ব্লার ও গ্লাস এজ"
    SlateButtonStyle.SOFT_CLAY -> "বালিশের মতো নরম ৩ডি শ্যাডো"
    SlateButtonStyle.CRISP_SOLID -> "অস্বচ্ছ স্পষ্ট ক্লিন কার্ড"
    SlateButtonStyle.TINTED_PILL -> "বর্ডারহীন হালকা রঙের ফিল"
    SlateButtonStyle.BLUR_ACRYLIC -> "ভেতর-বাইরে ডুয়াল ফ্রেম বর্ডার"
    SlateButtonStyle.SOFT_GRADIENT -> "হালকা গ্লোয়িং এজ আউটলাইন"
    SlateButtonStyle.NEON_CORE -> "ডার্ক কোর ও উজ্জ্বল নিয়ন রিম"
    SlateButtonStyle.OUTLINE_GHOST -> "হাতে আঁকা নোটবুক ড্যাশ বর্ডার"
}

fun SlateButtonShape.localizedLabel(s: AppStrings): String = if (isBn(s)) labelBn else label
fun SlateButtonShape.localizedSubtitle(s: AppStrings): String = if (isBn(s)) subtitleBn else subtitle

fun SlateBorderStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateBorderStyle.HAIRLINE -> "সূক্ষ্ম হেয়ারলাইন"
    SlateBorderStyle.BOLD_FRAME -> "বোল্ড ফ্রেম"
    SlateBorderStyle.NEON_GLOW_RIM -> "লুমিনাস রিম"
    SlateBorderStyle.DASHED_SKETCH -> "ড্যাশড স্কেচ"
    SlateBorderStyle.DOUBLE_FRAME -> "ডাবল রিং"
    SlateBorderStyle.LEFT_ACCENT_BAR -> "অ্যাকসেন্ট স্পাইন"
    SlateBorderStyle.BORDERLESS_SHADOW -> "বর্ডারবিহীন ফ্লোট"
}

fun SlateBorderStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateBorderStyle.HAIRLINE -> "১.২dp পরিচ্ছন্ন স্টুডিও লাইন"
    SlateBorderStyle.BOLD_FRAME -> "স্পষ্ট ফ্রেম বর্ডার"
    SlateBorderStyle.NEON_GLOW_RIM -> "হালকা গ্লোয়িং এজ আউটলাইন"
    SlateBorderStyle.DASHED_SKETCH -> "নোটবুক স্টাইলের ড্যাশড দাগ"
    SlateBorderStyle.DOUBLE_FRAME -> "ভেতর-বাইরে ডুয়াল ফ্রেম বর্ডার"
    SlateBorderStyle.LEFT_ACCENT_BAR -> "বাম পাশে রঙিন হাইলাইট স্ট্রিপ"
    SlateBorderStyle.BORDERLESS_SHADOW -> "বর্ডার ছাড়া নরম ভাসমান কার্ড"
}

fun SlateIconFrameShape.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateIconFrameShape.AUTO_PACK -> "প্যাক অনুযায়ী"
    SlateIconFrameShape.SQUIRCLE -> "স্কোয়ার্কল"
    SlateIconFrameShape.CIRCLE -> "বৃত্তাকার"
    SlateIconFrameShape.CUT_CORNER -> "কাট কর্নার"
    SlateIconFrameShape.NO_FRAME -> "ফ্রেম ছাড়া"
}

fun SlateFolderStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateFolderStyle.CLASSIC_TAB -> "ক্লাসিক ট্যাব"
    SlateFolderStyle.GLASS_SLEEVE -> "গ্লাস বাইন্ডার"
    SlateFolderStyle.MINIMAL_CARD -> "মিনিমাল টাইল"
    SlateFolderStyle.NEON_HUD -> "সাইবার HUD"
}

fun SlateFolderStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateFolderStyle.CLASSIC_TAB -> "উঁচু ট্যাবযুক্ত ক্লাসিক ফোল্ডার"
    SlateFolderStyle.GLASS_SLEEVE -> "স্বচ্ছ গ্লাস ও অ্যাকসেন্ট স্ট্রাইপ"
    SlateFolderStyle.MINIMAL_CARD -> "আধুনিক ফ্ল্যাট মিনিমাল ফোল্ডার"
    SlateFolderStyle.NEON_HUD -> "উজ্জ্বল নিয়ন ব্র্যাকেট ফ্রেম"
}

fun SlateToolSelectionRing.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateToolSelectionRing.SOLID_PILL -> "সলিড পিল"
    SlateToolSelectionRing.NEON_HALO -> "নিয়ন হ্যালো"
    SlateToolSelectionRing.UNDERLINE_BAR -> "আন্ডারলাইন বার"
    SlateToolSelectionRing.ELEVATED_BADGE -> "উঁচু ব্যাজ রিং"
}

fun SlateToolSelectionRing.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateToolSelectionRing.SOLID_PILL -> "সক্রিয় টুলের পেছনে পরিচ্ছন্ন পিল"
    SlateToolSelectionRing.NEON_HALO -> "চারপাশে আলোকিত নিয়ন রিং ও বর্ডার"
    SlateToolSelectionRing.UNDERLINE_BAR -> "নিচে রঙিন সূচক লাইন বার"
    SlateToolSelectionRing.ELEVATED_BADGE -> "উঁচু থ্রি-ডি ব্যাজ ও ফোকাস রিং"
}

fun EditorToolbarIconSlot.localizedLabel(s: AppStrings): String = if (isBn(s)) labelBn else labelEn

fun SlateIconPack.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateIconPack.MODERN_DUOTONE -> "মডার্ন ডুওটোন"
    SlateIconPack.MINIMAL_LINE -> "মিনিমাল লাইন"
    SlateIconPack.FILLED_SOLID -> "বোল্ড সলিড"
    SlateIconPack.NEON_GLOW -> "নিয়ন সাইবার"
    SlateIconPack.SOFT_CLAY -> "সফট ৩ডি ক্লে"
    SlateIconPack.SKETCH_INK -> "স্কেচ ইঙ্ক"
}

fun SlateIconPack.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateIconPack.MODERN_DUOTONE -> "ঝকঝকে রঙিন মাল্টি-কালার UI আইকন"
    SlateIconPack.MINIMAL_LINE -> "হালকা পরিচ্ছন্ন আউটলাইন স্ট্রোক"
    SlateIconPack.FILLED_SOLID -> "ভরাট ব্যাজ আইকন কন্টেইনার"
    SlateIconPack.NEON_GLOW -> "উজ্জ্বল হ্যালো নিয়ন গ্লো"
    SlateIconPack.SOFT_CLAY -> "কোমল রাউন্ডেড স্কোয়ার্কল পিল"
    SlateIconPack.SKETCH_INK -> "নোটবুক স্টাইলের ড্যাশড রিং"
}

fun SlateToolIconStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateToolIconStyle.REALISTIC_STUDIO -> "স্টুডিও ৩ডি"
    SlateToolIconStyle.FLAT_MINIMAL -> "ফ্ল্যাট ভেক্টর"
    SlateToolIconStyle.NEON_CYBER -> "নিয়ন গ্লো"
    SlateToolIconStyle.SKETCH_NOTE -> "স্কেচ ইঙ্ক"
}

fun SlateToolIconStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateToolIconStyle.REALISTIC_STUDIO -> "বাস্তবসম্মত রঙিন কলম ও ব্রাশ"
    SlateToolIconStyle.FLAT_MINIMAL -> "স্লিক মিনিমাল জ্যামিতিক টুলস"
    SlateToolIconStyle.NEON_CYBER -> "ডার্ক কোর ও নিয়ন রিম গ্লো"
    SlateToolIconStyle.SKETCH_NOTE -> "হাতে আঁকা শিল্পসম্মত স্ট্রোক"
}

fun SlateUiFont.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateUiFont.SYSTEM_BENGALI -> "নোটো স্যান্স (Noto Sans)"
    SlateUiFont.HIND_SILIGURI -> "হিন্দ শিলিগুড়ি (Hind Siliguri)"
    SlateUiFont.PLUS_JAKARTA -> "প্লাস জাকার্তা (Plus Jakarta)"
    SlateUiFont.JETBRAINS_MONO -> "জেটব্রেইনস মনো (Mono)"
    SlateUiFont.EDITORIAL_SERIF -> "এডিটোরিয়াল সেরিফ (Serif)"
}

fun SlateSurfaceStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateSurfaceStyle.FROSTED_GLASS -> "ফ্রস্টেড গ্লাস"
    SlateSurfaceStyle.SOLID_CRISP -> "সলিড ক্রিস্প"
    SlateSurfaceStyle.AMOLED_PURE -> "পিওর AMOLED"
    SlateSurfaceStyle.NEON_BORDER -> "নিয়ন রিম"
}

fun SlateSurfaceStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateSurfaceStyle.FROSTED_GLASS -> "স্বচ্ছ লেয়ার্ড গ্লাস ফিনিশ"
    SlateSurfaceStyle.SOLID_CRISP -> "স্পষ্ট ওপেক কার্ড ব্যাকগ্রাউন্ড"
    SlateSurfaceStyle.AMOLED_PURE -> "ব্যাটারি-সাশ্রয়ী পিওর #000000 ডার্ক"
    SlateSurfaceStyle.NEON_BORDER -> "কার্ডের কিনারায় উজ্জ্বল অ্যাকসেন্ট বর্ডার"
}

fun SlateBgPattern.localizedLabel(s: AppStrings): String = if (isBn(s)) labelBn else label
fun SlateBgPattern.localizedSubtitle(s: AppStrings): String = if (isBn(s)) subtitleBn else subtitle

fun SlateDockStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateDockStyle.FLOATING_PILL -> "ফ্লোটিং পিল"
    SlateDockStyle.SLIM_RAIL -> "স্লিম রেল"
    SlateDockStyle.CLASSIC_BAR -> "ক্লাসিক প্রো"
}

fun SlateDockStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateDockStyle.FLOATING_PILL -> "ভাসমান রাউন্ডেড স্টুডিও বার"
    SlateDockStyle.SLIM_RAIL -> "কম্প্যাক্ট চিকন রেল লেআউট"
    SlateDockStyle.CLASSIC_BAR -> "পূর্ণ-প্রস্থের ক্লাসিক টুলবার"
}

fun SlateSoundHapticProfile.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateSoundHapticProfile.SILENT -> "সাইলেন্ট"
    SlateSoundHapticProfile.CRISP_TAP -> "ক্রিস্প ট্যাপ"
    SlateSoundHapticProfile.SOFT_PAPER -> "সফট পেপার"
}

fun SlateSoundHapticProfile.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateSoundHapticProfile.SILENT -> "শুধু ভিজ্যুয়াল ফিডব্যাক"
    SlateSoundHapticProfile.CRISP_TAP -> "মেকানিক্যাল ক্লিক ও হ্যাপটিক"
    SlateSoundHapticProfile.SOFT_PAPER -> "নরম কাগজের স্পর্শ অনুভূতি"
}

fun SlateLauncherIconStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateLauncherIconStyle.DEFAULT_SLATE -> "SLATE ক্লাসিক"
    SlateLauncherIconStyle.DARK_OBSIDIAN -> "ডার্ক অবসিডিয়ান"
    SlateLauncherIconStyle.NEON_CYBER -> "নিয়ন পালস"
    SlateLauncherIconStyle.MINIMAL_WHITE -> "মিনিমাল পেপার"
}

fun SlateLauncherIconStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateLauncherIconStyle.DEFAULT_SLATE -> "সিগনেচার নীল স্টুডিও আইকন"
    SlateLauncherIconStyle.DARK_OBSIDIAN -> "ম্যাট ব্ল্যাক ও শ্যাম্পেন গোল্ড"
    SlateLauncherIconStyle.NEON_CYBER -> "মিডনাইট সায়ান ও ম্যাজেন্টা"
    SlateLauncherIconStyle.MINIMAL_WHITE -> "আইভরি পেপার ও কালি নিব"
}

@Serializable
data class SlateCustomThemeBundle(
    val id: String,
    val name: String,
    val badge: String = "Custom Studio",
    val author: String = "You",
    val bgBaseLight: Int = 0xFFF4F7FC.toInt(),
    val bgBaseDark: Int = 0xFF0A0E1A.toInt(),
    val glow1: Int = 0xFF2563EB.toInt(),
    val glow2: Int = 0xFF10B981.toInt(),
    val surfaceLight: Int = 0xFFFFFFFF.toInt(),
    val surfaceDark: Int = 0xFF141B2D.toInt(),
    val borderColor: Int = 0xFF3B82F6.toInt(),
    val accentColor: Int = 0xFF2563EB.toInt(),
    val secondaryColor: Int = 0xFF10B981.toInt(),
    val textLight: Int = 0xFF0F172A.toInt(),
    val textDark: Int = 0xFFF8FAFC.toInt(),
    val isLinearBg: Boolean = false,
    val linearAngleDeg: Float = 145f,
    val cardRadiusDp: Float = 16f,
    val btnRadiusDp: Float = 11f,
    val dockRadiusDp: Float = 20f,
    val iconPack: SlateIconPack = SlateIconPack.MODERN_DUOTONE,
    val toolIconStyle: SlateToolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
    val uiFont: SlateUiFont = SlateUiFont.SYSTEM_BENGALI,
    val surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
    val bgPattern: SlateBgPattern = SlateBgPattern.NONE,
    val dockStyle: SlateDockStyle = SlateDockStyle.FLOATING_PILL,
    val buttonStyle: SlateButtonStyle = SlateButtonStyle.FROSTED_GLASS,
    val borderStyle: SlateBorderStyle = SlateBorderStyle.HAIRLINE,
    val iconFrameShape: SlateIconFrameShape = SlateIconFrameShape.AUTO_PACK,
    val folderStyle: SlateFolderStyle = SlateFolderStyle.CLASSIC_TAB,
    val blurIntensity: Float = 0.35f,
    val borderWidthScale: Float = 1.0f,
    val iconOverrides: Map<String, String> = emptyMap(),
    val toolSelectionRing: SlateToolSelectionRing = SlateToolSelectionRing.SOLID_PILL,
    val toolIconOverrides: Map<String, String> = emptyMap()
) {
    fun toSlateThemePreset(): SlateThemePreset {
        val safeTextLight = ensureContrast(textLight, bgBaseLight, preferDark = true)
        val safeTextDark = ensureContrast(textDark, bgBaseDark, preferDark = false)
        val lightAccent = SlateThemeHarmony.adaptAccentForMode(accentColor, isDark = false)
        val lightSecondary = SlateThemeHarmony.adaptAccentForMode(secondaryColor, isDark = false)
        val lightBorder = SlateThemeHarmony.adaptBorderForMode(borderColor, isDark = false)
        val darkAccent = SlateThemeHarmony.adaptAccentForMode(accentColor, isDark = true)
        val darkSecondary = SlateThemeHarmony.adaptAccentForMode(secondaryColor, isDark = true)
        val darkBorder = SlateThemeHarmony.adaptBorderForMode(borderColor, isDark = true)

        val safeLightAccentFg = if (ColorUtils.calculateLuminance(lightAccent) > 0.45) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()
        val safeLightSecondaryFg = if (ColorUtils.calculateLuminance(lightSecondary) > 0.45) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()
        val safeDarkAccentFg = if (ColorUtils.calculateLuminance(darkAccent) > 0.45) 0xFF0A1120.toInt() else 0xFFFFFFFF.toInt()
        val safeDarkSecondaryFg = if (ColorUtils.calculateLuminance(darkSecondary) > 0.45) 0xFF0A1120.toInt() else 0xFFFFFFFF.toInt()

        val bgTypeVal = if (isLinearBg) SlateBgType.LINEAR else SlateBgType.RADIAL_DUAL
        val lightSurface2 = ColorUtils.blendARGB(surfaceLight, lightAccent, 0.08f)
        val darkSurface2 = ColorUtils.blendARGB(surfaceDark, darkAccent, 0.14f)
        val lightMuted = ColorUtils.blendARGB(safeTextLight, bgBaseLight, 0.36f)
        val darkMuted = ColorUtils.blendARGB(safeTextDark, bgBaseDark, 0.34f)
        val lightDock = ColorUtils.blendARGB(surfaceLight, bgBaseLight, 0.12f)
        val darkDock = ColorUtils.blendARGB(surfaceDark, bgBaseDark, 0.25f)

        return SlateThemePreset(
            id = id,
            name = name.ifBlank { "My Theme" },
            badge = badge.ifBlank { "Custom Studio" },
            category = SlateThemeCategory.CUSTOM,
            headingMono = uiFont == SlateUiFont.JETBRAINS_MONO,
            radii = SlateThemeRadii(
                cardDp = cardRadiusDp.coerceIn(6f, 26f),
                btnDp = btnRadiusDp.coerceIn(4f, 20f),
                pillDp = if (dockRadiusDp >= 18f) 999f else dockRadiusDp.coerceIn(6f, 20f),
                fabDp = (cardRadiusDp + 2f).coerceIn(10f, 28f),
                dockDp = dockRadiusDp.coerceIn(8f, 28f)
            ),
            light = SlateThemePaletteColors(
                bgBase = bgBaseLight,
                glow1 = if (isLinearBg) ColorUtils.blendARGB(bgBaseLight, lightAccent, 0.18f) else glow1,
                glow1Alpha = if (isLinearBg) 1f else 0.22f,
                glow1X = 0.14f,
                glow1Y = 0.10f,
                glow2 = if (isLinearBg) ColorUtils.blendARGB(bgBaseLight, lightSecondary, 0.16f) else glow2,
                glow2Alpha = if (isLinearBg) 1f else 0.18f,
                glow2X = 0.88f,
                glow2Y = 0.84f,
                bgType = bgTypeVal,
                linearAngleDeg = linearAngleDeg,
                linearMid = if (isLinearBg) bgBaseLight else null,
                surface = surfaceLight,
                surfaceAlpha = 0.82f,
                surface2 = lightSurface2,
                surface2Alpha = 0.78f,
                border = lightBorder,
                borderAlpha = 0.34f,
                dockBg = lightDock,
                dockBgAlpha = 0.90f,
                dockBorder = lightBorder,
                dockBorderAlpha = 0.40f,
                dockActiveBg = lightAccent,
                dockActiveAlpha = 0.16f,
                text = safeTextLight,
                muted = lightMuted,
                accent = lightAccent,
                accentFg = safeLightAccentFg,
                secondary = lightSecondary,
                secondaryFg = safeLightSecondaryFg
            ),
            dark = SlateThemePaletteColors(
                bgBase = bgBaseDark,
                glow1 = if (isLinearBg) ColorUtils.blendARGB(bgBaseDark, darkAccent, 0.24f) else darkAccent,
                glow1Alpha = if (isLinearBg) 1f else 0.24f,
                glow1X = 0.16f,
                glow1Y = 0.10f,
                glow2 = if (isLinearBg) ColorUtils.blendARGB(bgBaseDark, darkSecondary, 0.22f) else darkSecondary,
                glow2Alpha = if (isLinearBg) 1f else 0.20f,
                glow2X = 0.86f,
                glow2Y = 0.86f,
                bgType = bgTypeVal,
                linearAngleDeg = linearAngleDeg,
                linearMid = if (isLinearBg) bgBaseDark else null,
                surface = surfaceDark,
                surfaceAlpha = 0.84f,
                surface2 = darkSurface2,
                surface2Alpha = 0.82f,
                border = darkBorder,
                borderAlpha = 0.34f,
                dockBg = darkDock,
                dockBgAlpha = 0.92f,
                dockBorder = darkBorder,
                dockBorderAlpha = 0.42f,
                dockActiveBg = darkAccent,
                dockActiveAlpha = 0.20f,
                text = safeTextDark,
                muted = darkMuted,
                accent = darkAccent,
                accentFg = safeDarkAccentFg,
                secondary = darkSecondary,
                secondaryFg = safeDarkSecondaryFg
            )
        )
    }

    companion object {
        const val MAX_CUSTOM_BUNDLES = 32
        private val bundleJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun sanitizeFileName(rawName: String): String {
            val cleaned = rawName.trim()
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .replace(Regex("_+"), "_")
                .trim('_', '.')
            val base = cleaned.ifBlank { "slate_custom_theme" }.take(48)
            return "$base.slatetheme"
        }

        fun decodeList(json: String): List<SlateCustomThemeBundle> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                bundleJson.decodeFromString<List<SlateCustomThemeBundle>>(json).take(MAX_CUSTOM_BUNDLES)
            }.getOrDefault(emptyList())
        }

        fun encodeList(list: List<SlateCustomThemeBundle>): String =
            if (list.isEmpty()) "" else runCatching { bundleJson.encodeToString(list.take(MAX_CUSTOM_BUNDLES)) }.getOrDefault("")

        fun encodeSingle(bundle: SlateCustomThemeBundle): String =
            runCatching { bundleJson.encodeToString(bundle) }.getOrDefault("")

        fun decodeSingle(json: String): SlateCustomThemeBundle? {
            val trimmed = json.trim()
            if (trimmed.isEmpty() || trimmed.length > 64_000) return null
            return runCatching {
                val parsed = bundleJson.decodeFromString<SlateCustomThemeBundle>(trimmed)
                parsed.copy(
                    id = parsed.id.ifBlank { "custom-${System.currentTimeMillis()}" }.take(64),
                    name = parsed.name.trim().ifBlank { "Imported Theme" }.take(40),
                    badge = parsed.badge.trim().ifBlank { "Imported Pack" }.take(32),
                    author = parsed.author.trim().ifBlank { "Community" }.take(32)
                )
            }.getOrNull()
        }

        fun ensureContrast(fg: Int, bg: Int, preferDark: Boolean): Int {
            val ratio = ColorUtils.calculateContrast(fg, bg)
            if (ratio >= 4.2) return fg
            return if (preferDark || ColorUtils.calculateLuminance(bg) > 0.45) {
                0xFF0A1120.toInt()
            } else {
                0xFFF8FAFC.toInt()
            }
        }
    }
}

data class SlateStorePack(
    val themeId: String,
    val author: String,
    val tagline: String,
    val iconPack: SlateIconPack,
    val toolIconStyle: SlateToolIconStyle,
    val uiFont: SlateUiFont,
    val surfaceStyle: SlateSurfaceStyle,
    val bgPattern: SlateBgPattern,
    val dockStyle: SlateDockStyle,
    val recommendedCover: NotebookCoverStyle = NotebookCoverStyle.CLASSIC_BLUE,
    val featured: Boolean = false
)

/**
 * 6 curated soft rainbow-pastel additions harmonizing across Light & Dark modes without harsh glare.
 */
val ExtraStoreSlateThemes: List<SlateThemePreset> = listOf(
    SlateThemePreset(
        id = "coral",
        name = "Soft Coral",
        badge = "Red-Orange • Warm",
        category = SlateThemeCategory.SOLAR,
        radii = SlateThemeRadii(16f, 12f, 999f, 18f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFCF4F1.toInt(),
            glow1 = 0xFFE68369.toInt(), glow1Alpha = 0.13f, glow1X = 0.14f, glow1Y = 0.10f,
            glow2 = 0xFFF0B37E.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.86f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.86f,
            surface2 = 0xFFFDF0EB.toInt(), surface2Alpha = 0.92f,
            border = 0xFFC85D44.toInt(), borderAlpha = 0.24f,
            dockBg = 0xFFFFFBF9.toInt(), dockBgAlpha = 0.95f,
            dockBorder = 0xFFC85D44.toInt(), dockBorderAlpha = 0.28f,
            dockActiveBg = 0xFFC85D44.toInt(), dockActiveAlpha = 0.12f,
            text = 0xFF2B1712.toInt(), muted = 0xFF75554D.toInt(),
            accent = 0xFFC85D44.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFD0834A.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF16100F.toInt(),
            glow1 = 0xFFE68369.toInt(), glow1Alpha = 0.15f, glow1X = 0.16f, glow1Y = 0.08f,
            glow2 = 0xFFF0B37E.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF231917.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFF2F221F.toInt(), surface2Alpha = 0.86f,
            border = 0xFFE68369.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFF1A1210.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFFE68369.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFFE68369.toInt(), dockActiveAlpha = 0.17f,
            text = 0xFFF6ECE9.toInt(), muted = 0xFFB89B94.toInt(),
            accent = 0xFFE68369.toInt(), accentFg = 0xFF290F09.toInt(),
            secondary = 0xFFF0B37E.toInt(), secondaryFg = 0xFF281706.toInt()
        )
    ),
    SlateThemePreset(
        id = "teal",
        name = "Seafoam Teal",
        badge = "Cyan-Green • Fresh",
        category = SlateThemeCategory.AURORA,
        radii = SlateThemeRadii(16f, 12f, 999f, 18f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF1F9F9.toInt(),
            glow1 = 0xFF39A9A9.toInt(), glow1Alpha = 0.13f, glow1X = 0.14f, glow1Y = 0.10f,
            glow2 = 0xFF5FB89A.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.86f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.86f,
            surface2 = 0xFFEAF6F6.toInt(), surface2Alpha = 0.92f,
            border = 0xFF1F7F80.toInt(), borderAlpha = 0.24f,
            dockBg = 0xFFFAFEFE.toInt(), dockBgAlpha = 0.95f,
            dockBorder = 0xFF1F7F80.toInt(), dockBorderAlpha = 0.28f,
            dockActiveBg = 0xFF1F7F80.toInt(), dockActiveAlpha = 0.12f,
            text = 0xFF0E2627.toInt(), muted = 0xFF4C6A6B.toInt(),
            accent = 0xFF1F7F80.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF338A6C.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF0C1517.toInt(),
            glow1 = 0xFF44B8B8.toInt(), glow1Alpha = 0.15f, glow1X = 0.16f, glow1Y = 0.08f,
            glow2 = 0xFF63C29F.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF132225.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFF1A2E32.toInt(), surface2Alpha = 0.86f,
            border = 0xFF44B8B8.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFF0E1A1D.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFF44B8B8.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFF44B8B8.toInt(), dockActiveAlpha = 0.17f,
            text = 0xFFECF6F6.toInt(), muted = 0xFF91B1B2.toInt(),
            accent = 0xFF44B8B8.toInt(), accentFg = 0xFF052021.toInt(),
            secondary = 0xFF63C29F.toInt(), secondaryFg = 0xFF062117.toInt()
        )
    ),
    SlateThemePreset(
        id = "periwinkle",
        name = "Periwinkle Mist",
        badge = "Blue-Violet • Serene",
        category = SlateThemeCategory.MINIMAL,
        radii = SlateThemeRadii(16f, 12f, 999f, 18f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF3F5FC.toInt(),
            glow1 = 0xFF6E8AE8.toInt(), glow1Alpha = 0.13f, glow1X = 0.14f, glow1Y = 0.10f,
            glow2 = 0xFF8FB4EE.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.86f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.86f,
            surface2 = 0xFFEDF1FB.toInt(), surface2Alpha = 0.92f,
            border = 0xFF4A66C2.toInt(), borderAlpha = 0.24f,
            dockBg = 0xFFFCFDFF.toInt(), dockBgAlpha = 0.95f,
            dockBorder = 0xFF4A66C2.toInt(), dockBorderAlpha = 0.28f,
            dockActiveBg = 0xFF4A66C2.toInt(), dockActiveAlpha = 0.12f,
            text = 0xFF151C36.toInt(), muted = 0xFF535E80.toInt(),
            accent = 0xFF4A66C2.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF4F82C9.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF0F1320.toInt(),
            glow1 = 0xFF7D97EC.toInt(), glow1Alpha = 0.15f, glow1X = 0.16f, glow1Y = 0.08f,
            glow2 = 0xFF8DB5EB.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF181E30.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFF212940.toInt(), surface2Alpha = 0.86f,
            border = 0xFF7D97EC.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFF121726.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFF7D97EC.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFF7D97EC.toInt(), dockActiveAlpha = 0.17f,
            text = 0xFFEDF0FA.toInt(), muted = 0xFF99A5C7.toInt(),
            accent = 0xFF7D97EC.toInt(), accentFg = 0xFF08102B.toInt(),
            secondary = 0xFF8DB5EB.toInt(), secondaryFg = 0xFF071629.toInt()
        )
    ),
    SlateThemePreset(
        id = "olive",
        name = "Meadow Olive",
        badge = "Yellow-Green • Calm",
        category = SlateThemeCategory.PAPER,
        radii = SlateThemeRadii(16f, 12f, 999f, 18f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF5F8F0.toInt(),
            glow1 = 0xFF8FB256.toInt(), glow1Alpha = 0.13f, glow1X = 0.14f, glow1Y = 0.10f,
            glow2 = 0xFF6BA878.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.86f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.86f,
            surface2 = 0xFFEFF4E6.toInt(), surface2Alpha = 0.92f,
            border = 0xFF5D7F2D.toInt(), borderAlpha = 0.24f,
            dockBg = 0xFFFCFDF9.toInt(), dockBgAlpha = 0.95f,
            dockBorder = 0xFF5D7F2D.toInt(), dockBorderAlpha = 0.28f,
            dockActiveBg = 0xFF5D7F2D.toInt(), dockActiveAlpha = 0.12f,
            text = 0xFF1D2612.toInt(), muted = 0xFF5A6647.toInt(),
            accent = 0xFF5D7F2D.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF3E8454.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF12160E.toInt(),
            glow1 = 0xFF9DC068.toInt(), glow1Alpha = 0.15f, glow1X = 0.16f, glow1Y = 0.08f,
            glow2 = 0xFF74B883.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF1B2115.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFF252D1D.toInt(), surface2Alpha = 0.86f,
            border = 0xFF9DC068.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFF151910.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFF9DC068.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFF9DC068.toInt(), dockActiveAlpha = 0.17f,
            text = 0xFFF1F5EA.toInt(), muted = 0xFFA2AE90.toInt(),
            accent = 0xFF9DC068.toInt(), accentFg = 0xFF132005.toInt(),
            secondary = 0xFF74B883.toInt(), secondaryFg = 0xFF07210D.toInt()
        )
    ),
    SlateThemePreset(
        id = "blossom",
        name = "Soft Blossom",
        badge = "Violet-Rose • Gentle",
        category = SlateThemeCategory.NEBULA,
        radii = SlateThemeRadii(16f, 12f, 999f, 18f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFAF3F8.toInt(),
            glow1 = 0xFFD17BA8.toInt(), glow1Alpha = 0.13f, glow1X = 0.14f, glow1Y = 0.10f,
            glow2 = 0xFFAA8AD8.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.86f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.86f,
            surface2 = 0xFFF7EAF3.toInt(), surface2Alpha = 0.92f,
            border = 0xFFA54E7C.toInt(), borderAlpha = 0.24f,
            dockBg = 0xFFFFFAFD.toInt(), dockBgAlpha = 0.95f,
            dockBorder = 0xFFA54E7C.toInt(), dockBorderAlpha = 0.28f,
            dockActiveBg = 0xFFA54E7C.toInt(), dockActiveAlpha = 0.12f,
            text = 0xFF2B1623.toInt(), muted = 0xFF735366.toInt(),
            accent = 0xFFA54E7C.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF7C5BB2.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF171016.toInt(),
            glow1 = 0xFFD984B0.toInt(), glow1Alpha = 0.15f, glow1X = 0.16f, glow1Y = 0.08f,
            glow2 = 0xFFB594E2.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF241922.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFF30212D.toInt(), surface2Alpha = 0.86f,
            border = 0xFFD984B0.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFF1A1218.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFFD984B0.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFFD984B0.toInt(), dockActiveAlpha = 0.17f,
            text = 0xFFF6EDF4.toInt(), muted = 0xFFB99AB0.toInt(),
            accent = 0xFFD984B0.toInt(), accentFg = 0xFF290B1B.toInt(),
            secondary = 0xFFB594E2.toInt(), secondaryFg = 0xFF1B0D30.toInt()
        )
    ),
    SlateThemePreset(
        id = "sand",
        name = "Warm Sandstone",
        badge = "Earth • Paper Focus",
        category = SlateThemeCategory.PAPER,
        radii = SlateThemeRadii(16f, 12f, 999f, 18f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF9F6F0.toInt(),
            glow1 = 0xFFC5A47E.toInt(), glow1Alpha = 0.14f, glow1X = 0.14f, glow1Y = 0.10f,
            glow2 = 0xFF8FA89B.toInt(), glow2Alpha = 0.10f, glow2X = 0.86f, glow2Y = 0.86f,
            surface = 0xFFFFFEFA.toInt(), surfaceAlpha = 0.88f,
            surface2 = 0xFFF3ECE0.toInt(), surface2Alpha = 0.92f,
            border = 0xFF8C6B43.toInt(), borderAlpha = 0.24f,
            dockBg = 0xFFFFFDF8.toInt(), dockBgAlpha = 0.95f,
            dockBorder = 0xFF8C6B43.toInt(), dockBorderAlpha = 0.28f,
            dockActiveBg = 0xFF8C6B43.toInt(), dockActiveAlpha = 0.12f,
            text = 0xFF241D15.toInt(), muted = 0xFF6B5E4E.toInt(),
            accent = 0xFF8C6B43.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF537D6B.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF14120F.toInt(),
            glow1 = 0xFFCDB08B.toInt(), glow1Alpha = 0.14f, glow1X = 0.16f, glow1Y = 0.08f,
            glow2 = 0xFF88B0A0.toInt(), glow2Alpha = 0.09f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF201D18.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF2B2720.toInt(), surface2Alpha = 0.86f,
            border = 0xFFCDB08B.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFF171411.toInt(), dockBgAlpha = 0.93f,
            dockBorder = 0xFFCDB08B.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFFCDB08B.toInt(), dockActiveAlpha = 0.17f,
            text = 0xFFF4EFE6.toInt(), muted = 0xFFAFA495.toInt(),
            accent = 0xFFCDB08B.toInt(), accentFg = 0xFF241B0D.toInt(),
            secondary = 0xFF88B0A0.toInt(), secondaryFg = 0xFF0A2018.toInt()
        )
    )
)

object ThemeStoreCatalog {
    private val packsByThemeId: Map<String, SlateStorePack> = listOf(
        SlateStorePack(
            themeId = "sage",
            author = "SLATE Signature",
            tagline = "Green • Signature serene emerald studio harmony",
            iconPack = SlateIconPack.MODERN_DUOTONE,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.PLUS_JAKARTA,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.AURORA_MESH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            recommendedCover = NotebookCoverStyle.EMERALD_GRID,
            featured = true
        ),
        SlateStorePack(
            themeId = "sky",
            author = "SLATE Studio",
            tagline = "Sky • Crisp glacial mist for effortless reading",
            iconPack = SlateIconPack.MODERN_DUOTONE,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.PLUS_JAKARTA,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.AURORA_MESH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            recommendedCover = NotebookCoverStyle.CLASSIC_BLUE,
            featured = true
        ),
        SlateStorePack(
            themeId = "rose",
            author = "SLATE Studio",
            tagline = "Red • Minimal low-glare soft rose tint",
            iconPack = SlateIconPack.MODERN_DUOTONE,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.SYSTEM_BENGALI,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.AURORA_MESH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            featured = true
        ),
        SlateStorePack(
            themeId = "mono",
            author = "SLATE E-Ink",
            tagline = "Neutral • Pure distraction-free e-ink contrast",
            iconPack = SlateIconPack.MINIMAL_LINE,
            toolIconStyle = SlateToolIconStyle.FLAT_MINIMAL,
            uiFont = SlateUiFont.PLUS_JAKARTA,
            surfaceStyle = SlateSurfaceStyle.AMOLED_PURE,
            bgPattern = SlateBgPattern.NONE,
            dockStyle = SlateDockStyle.SLIM_RAIL,
            recommendedCover = NotebookCoverStyle.MIDNIGHT_GOLD,
            featured = true
        )
    ).associateBy { it.themeId }

    fun packFor(preset: SlateThemePreset): SlateStorePack {
        packsByThemeId[preset.id]?.let { return it }
        return when (preset.category) {
            SlateThemeCategory.CYBER -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Spectrum",
                tagline = preset.badge,
                iconPack = SlateIconPack.MODERN_DUOTONE,
                toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
                uiFont = SlateUiFont.PLUS_JAKARTA,
                surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
                bgPattern = SlateBgPattern.BLUEPRINT_GRID,
                dockStyle = SlateDockStyle.FLOATING_PILL
            )
            SlateThemeCategory.AURORA -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Spectrum",
                tagline = preset.badge,
                iconPack = SlateIconPack.MODERN_DUOTONE,
                toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
                uiFont = SlateUiFont.PLUS_JAKARTA,
                surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
                bgPattern = SlateBgPattern.AURORA_MESH,
                dockStyle = SlateDockStyle.FLOATING_PILL
            )
            SlateThemeCategory.PAPER -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Paper",
                tagline = preset.badge,
                iconPack = SlateIconPack.SKETCH_INK,
                toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
                uiFont = SlateUiFont.EDITORIAL_SERIF,
                surfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
                bgPattern = SlateBgPattern.SOFT_PAPER,
                dockStyle = SlateDockStyle.CLASSIC_BAR
            )
            SlateThemeCategory.AMOLED -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Mono",
                tagline = preset.badge,
                iconPack = SlateIconPack.MINIMAL_LINE,
                toolIconStyle = SlateToolIconStyle.FLAT_MINIMAL,
                uiFont = SlateUiFont.PLUS_JAKARTA,
                surfaceStyle = SlateSurfaceStyle.AMOLED_PURE,
                bgPattern = SlateBgPattern.NONE,
                dockStyle = SlateDockStyle.SLIM_RAIL
            )
            else -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Spectrum",
                tagline = preset.badge,
                iconPack = SlateIconPack.MODERN_DUOTONE,
                toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
                uiFont = SlateUiFont.SYSTEM_BENGALI,
                surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
                bgPattern = SlateBgPattern.AURORA_MESH,
                dockStyle = SlateDockStyle.FLOATING_PILL
            )
        }
    }

    val proLookCombos: List<SlateProLookCombo> = listOf(
        SlateProLookCombo(
            id = "combo_glass_studio",
            titleEn = "Frosted Sage Studio",
            titleBn = "ফ্রস্টেড সেজ স্টুডিও",
            subtitleEn = "Minimalist Sage Emerald with frosted glass & aurora breathe",
            subtitleBn = "সেজ এমারেল্ডের সাথে ফ্রস্টেড গ্লাস ও অরোরা আভা",
            themeId = "sage",
            iconPack = SlateIconPack.MODERN_DUOTONE,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.PLUS_JAKARTA,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.AURORA_MESH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            buttonStyle = SlateButtonStyle.FROSTED_GLASS,
            borderStyle = SlateBorderStyle.HAIRLINE,
            iconFrameShape = SlateIconFrameShape.SQUIRCLE,
            folderStyle = SlateFolderStyle.GLASS_SLEEVE,
            toolSelectionRing = SlateToolSelectionRing.SOLID_PILL,
            cornerRadiusScale = 1.0f,
            blurIntensity = 0.58f,
            borderWidthScale = 1.0f
        ),
        SlateProLookCombo(
            id = "combo_cyber_hud",
            titleEn = "Glacial Blueprint",
            titleBn = "গ্ল্যাসিয়াল ব্লুপ্রিন্ট",
            subtitleEn = "Crisp sky blue drafting grid with luminous rims",
            subtitleBn = "আকাশি ব্লুপ্রিন্ট গ্রিড ও উজ্জ্বল রিম ফিনিশ",
            themeId = "sky",
            iconPack = SlateIconPack.MODERN_DUOTONE,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.JETBRAINS_MONO,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.BLUEPRINT_GRID,
            dockStyle = SlateDockStyle.SLIM_RAIL,
            buttonStyle = SlateButtonStyle.SOFT_GRADIENT,
            borderStyle = SlateBorderStyle.NEON_GLOW_RIM,
            iconFrameShape = SlateIconFrameShape.CUT_CORNER,
            folderStyle = SlateFolderStyle.NEON_HUD,
            toolSelectionRing = SlateToolSelectionRing.NEON_HALO,
            cornerRadiusScale = 0.88f,
            blurIntensity = 0.50f,
            borderWidthScale = 1.25f
        ),
        SlateProLookCombo(
            id = "combo_minimal_ivory",
            titleEn = "Warm Paper Sketch",
            titleBn = "ওয়ার্ম পেপার স্কেচ",
            subtitleEn = "Champagne ochre parchment feel with dashed ink lines",
            subtitleBn = "নরম কাগজের আভায় ড্যাশড ইঙ্ক বর্ডার ও সেরিফ ফন্ট",
            themeId = "ochre",
            iconPack = SlateIconPack.SKETCH_INK,
            toolIconStyle = SlateToolIconStyle.SKETCH_NOTE,
            uiFont = SlateUiFont.EDITORIAL_SERIF,
            surfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
            bgPattern = SlateBgPattern.SOFT_PAPER,
            dockStyle = SlateDockStyle.CLASSIC_BAR,
            buttonStyle = SlateButtonStyle.OUTLINE_GHOST,
            borderStyle = SlateBorderStyle.DASHED_SKETCH,
            iconFrameShape = SlateIconFrameShape.NO_FRAME,
            folderStyle = SlateFolderStyle.CLASSIC_TAB,
            toolSelectionRing = SlateToolSelectionRing.UNDERLINE_BAR,
            cornerRadiusScale = 0.92f,
            blurIntensity = 0.20f,
            borderWidthScale = 1.0f
        ),
        SlateProLookCombo(
            id = "combo_soft_clay",
            titleEn = "Dusty Lavender Clay",
            titleBn = "ল্যাভেন্ডার সফট ক্লে",
            subtitleEn = "Plush 3D clay surfaces with drifting bokeh orbs",
            subtitleBn = "কোমল ৩ডি ক্লে বাটন ও ভাসমান বোকেহ অ্যানিমেশন",
            themeId = "lavender",
            iconPack = SlateIconPack.SOFT_CLAY,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.HIND_SILIGURI,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.FLOATING_BOKEH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            buttonStyle = SlateButtonStyle.SOFT_CLAY,
            borderStyle = SlateBorderStyle.BORDERLESS_SHADOW,
            iconFrameShape = SlateIconFrameShape.CIRCLE,
            folderStyle = SlateFolderStyle.MINIMAL_CARD,
            toolSelectionRing = SlateToolSelectionRing.ELEVATED_BADGE,
            cornerRadiusScale = 1.2f,
            blurIntensity = 0.50f,
            borderWidthScale = 1.0f
        )
    )
}
