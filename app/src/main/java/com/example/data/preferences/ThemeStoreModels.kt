package com.example.data.preferences

import androidx.core.graphics.ColorUtils
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.BanglaStrings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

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
    NEON_CORE("Accent Spine", "Colored left accent highlight strip"),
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

@Serializable
enum class TopTabsBarMode(val labelEn: String, val labelBn: String) {
    AUTO_HIDE_PULL_DOWN("Pull-Down Auto", "টেনে নামালে খুলবে"),
    ALWAYS_ON("Always On", "সবসময় চালু"),
    ALWAYS_OFF("Always Off", "বন্ধ")
}

/**
 * Serialized in exact order of the 3 SLATE PDF Editor toolbars + sub-tools:
 * Main Toolbar: Pan/Hand -> Select (+ Box, Lasso, Stroke) -> Pen (+ 7 Nibs) -> Highlighter (+ 7 Modes)
 *               -> Eraser (+ Stroke, Pixel) -> Laser -> Text -> Shapes -> Insert (+ 7 Items)
 * Left Small Bar: Back, Menu, Treasure Box, Search, More
 * Right Small Bar: Undo, Redo, Add Page, Thumbnails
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
    HIGHLIGHTER_FREEHAND("Highlighter: Freehand", "হাইলাইটার: ফ্রিহ্যান্ড", "hl_freehand_classic", "HIGHLIGHTER", "SUB_HIGHLIGHTER"),
    HIGHLIGHTER_STRAIGHT("Highlighter: Straight", "হাইলাইটার: সোজা লাইন", "hl_straight_ruler", "HIGHLIGHTER", "SUB_HIGHLIGHTER"),
    HIGHLIGHTER_TEXT_SNAP("Highlighter: Smart Snap", "হাইলাইটার: স্মার্ট স্ন্যাপ", "hl_snap_text", "HIGHLIGHTER", "SUB_HIGHLIGHTER"),
    HIGHLIGHTER_UNDERLINE("Highlighter: Underline", "হাইলাইটার: আন্ডারলাইন", "hl_under_clean", "HIGHLIGHTER", "SUB_HIGHLIGHTER"),
    HIGHLIGHTER_STRIKEOUT("Highlighter: Strikeout", "হাইলাইটার: স্ট্রাইকআউট", "hl_strike_crimson", "HIGHLIGHTER", "SUB_HIGHLIGHTER"),
    HIGHLIGHTER_SQUIGGLY("Highlighter: Squiggly", "হাইলাইটার: স্কুইগলি", "hl_squiggly_teal", "HIGHLIGHTER", "SUB_HIGHLIGHTER"),
    HIGHLIGHTER_WAVE("Highlighter: Wave", "হাইলাইটার: ওয়েভ", "hl_wave_ocean", "HIGHLIGHTER", "SUB_HIGHLIGHTER"),
    ERASER("Eraser Tool", "ইরেজার টুল", "era_block", null, "MAIN"),
    ERASER_STROKE("Eraser: Stroke", "ইরেজার: স্ট্রোক", "era_block", "ERASER", "SUB_ERASER"),
    ERASER_PIXEL("Eraser: Pixel", "ইরেজার: পিক্সেল", "era_px_grid", "ERASER", "SUB_ERASER"),
    LASER("Laser Pointer", "লেজার পয়েন্টার", "las_wand", null, "MAIN"),
    TEXT("Text Tool", "টেক্সট টুল", "txt_dashed", null, "MAIN"),
    SHAPES("Auto-Shapes", "শেপ টুল", "shp_trio", null, "MAIN"),
    INSERT("Insert (+)", "ইনসার্ট (+)", "ins_badge", null, "MAIN"),
    INSERT_STICKY_NOTE("Insert: Sticky Note", "ইনসার্ট: স্টিকি নোট", "ins_sticky_amber", "INSERT", "SUB_INSERT"),
    INSERT_IMAGE("Insert: Image", "ইনসার্ট: ছবি", "ins_img_sunset", "INSERT", "SUB_INSERT"),
    INSERT_SIGNATURE("Insert: Signature", "ইনসার্ট: স্বাক্ষর", "ins_sig_ink", "INSERT", "SUB_INSERT"),
    INSERT_STAMP("Insert: Stamp", "ইনসার্ট: স্ট্যাম্প", "ins_stamp_teal", "INSERT", "SUB_INSERT"),
    INSERT_STICKER("Insert: Sticker", "ইনসার্ট: স্টিকার", "ins_sticker_smile", "INSERT", "SUB_INSERT"),
    INSERT_LINK("Insert: Link", "ইনসার্ট: লিঙ্ক", "ins_link_blue", "INSERT", "SUB_INSERT"),
    INSERT_VOICE_NOTE("Insert: Voice Note", "ইনসার্ট: ভয়েস নোট", "ins_voice_rose", "INSERT", "SUB_INSERT"),
    TREASURE_BOX("Treasure Box", "ট্রেজার বক্স", "tr_chest", null, "LEFT"),
    UNDO("Undo", "আনডু", "undo_sky", null, "RIGHT"),
    REDO("Redo", "রিডু", "redo_sky", null, "RIGHT"),
    ADD_PAGE("Add Page", "পেজ যোগ", "pg_fold", null, "RIGHT"),
    THUMBNAILS("Page Thumbnails", "পেজ থাম্বনেইল", "thumb_drawer", null, "RIGHT"),
    FULLSCREEN("Fullscreen", "ফুলস্ক্রিন", "fs_emerald", null, "LEGACY"),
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

private fun isBn(s: AppStrings): Boolean = s === BanglaStrings

fun SlateIconSlot.localizedLabel(s: AppStrings): String = if (isBn(s)) labelBn else labelEn

fun SlateButtonStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateButtonStyle.FROSTED_GLASS -> "ফ্রস্টেড গ্লাস"
    SlateButtonStyle.SOFT_CLAY -> "সফট ৩ডি ক্লে"
    SlateButtonStyle.CRISP_SOLID -> "সলিড ক্রিস্প"
    SlateButtonStyle.TINTED_PILL -> "টিন্টেড পিল"
    SlateButtonStyle.BLUR_ACRYLIC -> "ডাবল রিং"
    SlateButtonStyle.SOFT_GRADIENT -> "লুমিনাস রিম"
    SlateButtonStyle.NEON_CORE -> "অ্যাকসেন্ট স্পাইন"
    SlateButtonStyle.OUTLINE_GHOST -> "ড্যাশড স্কেচ"
}

fun SlateButtonStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateButtonStyle.FROSTED_GLASS -> "ট্রান্সলুসেন্ট ব্লার ও গ্লাস এজ"
    SlateButtonStyle.SOFT_CLAY -> "বালিশের মতো নরম ৩ডি শ্যাডো"
    SlateButtonStyle.CRISP_SOLID -> "অস্বচ্ছ স্পষ্ট ক্লিন কার্ড"
    SlateButtonStyle.TINTED_PILL -> "বর্ডারহীন হালকা রঙের ফিল"
    SlateButtonStyle.BLUR_ACRYLIC -> "ভেতর-বাইরে ডুয়াল ফ্রেম বর্ডার"
    SlateButtonStyle.SOFT_GRADIENT -> "হালকা গ্লোয়িং এজ আউটলাইন"
    SlateButtonStyle.NEON_CORE -> "বাম পাশে রঙিন হাইলাইট স্ট্রিপ"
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

fun TopTabsBarMode.localizedLabel(s: AppStrings): String = if (isBn(s)) labelBn else labelEn


/**
 * MedAtlas theme — হুবহু একটাই theme system: Light/Dark + ৬ রঙ, 16px radius,
 * সব button গভীর (gradient g1→g2), selected fill theme gradient থেকে।
 * (Slate-Realistic-Editor.html / MedAtlas "২ নম্বর" depth, hue শুধু বদলায়।)
 *
 * পুরনো ৮ preset-এর id-ই reuse করা হয়েছে (sage/indigo/lavender/ochre/rose/sky),
 * যাতে SettingsRepository-র validation/migration Abd-এর saved config
 * (dark mode, slim rail, বেছে নেওয়া রঙের hue family) না মোছে।
 * বাদ পড়া apricot→Amber Gold, mono→Original Green হিসেবে normalize হয়।
 */
object MedAtlasThemes {

    const val DEFAULT_ID = "sage" // Original Green

    private fun palette(
        bgTop: Int, bgBase: Int, bar: Int, panel: Int, card: Int,
        text: Int, muted: Int, g1: Int, g2: Int, isDark: Boolean
    ): SlateThemePaletteColors = SlateThemePaletteColors(
        bgBase = bgBase,
        glow1 = g1, glow1Alpha = if (isDark) 0.07f else 0.05f, glow1X = 0.20f, glow1Y = 0.15f,
        glow2 = g2, glow2Alpha = if (isDark) 0.05f else 0.04f, glow2X = 0.80f, glow2Y = 0.78f,
        bgType = SlateBgType.LINEAR, linearAngleDeg = 160f,
        linearMid = bgBase, linearTop = bgTop, linearBot = bgBase,
        surface = panel, surfaceAlpha = 1.0f,
        surface2 = card, surface2Alpha = 1.0f,
        border = if (isDark) 0xFFFFFFFF.toInt() else g2,
        borderAlpha = if (isDark) 0.10f else 0.16f,
        dockBg = bar, dockBgAlpha = 1.0f,
        dockBorder = if (isDark) 0xFFFFFFFF.toInt() else g2,
        dockBorderAlpha = if (isDark) 0.10f else 0.16f,
        dockActiveBg = g1, dockActiveAlpha = if (isDark) 0.32f else 0.18f,
        text = text, muted = muted,
        accent = g1, accentFg = 0xFFFFFFFF.toInt(),
        secondary = g2, secondaryFg = 0xFFFFFFFF.toInt()
    )

    private fun preset(
        id: String, name: String, badge: String, g1: Int, g2: Int,
        darkBgTop: Int, darkBg: Int, darkBar: Int, darkPanel: Int, darkCard: Int, darkMuted: Int,
        lightBgTop: Int, lightBg: Int, lightCard: Int, lightText: Int, lightMuted: Int
    ): SlateThemePreset = SlateThemePreset(
        id = id, name = name, badge = badge,
        category = SlateThemeCategory.MINIMAL,
        headingMono = false,
        radii = SlateThemeRadii(16f, 16f, 999f, 16f, 16f),
        light = palette(
            bgTop = lightBgTop, bgBase = lightBg, bar = 0xFFFFFFFF.toInt(),
            panel = 0xFFFFFFFF.toInt(), card = lightCard,
            text = lightText, muted = lightMuted, g1 = g1, g2 = g2, isDark = false
        ),
        dark = palette(
            bgTop = darkBgTop, bgBase = darkBg, bar = darkBar,
            panel = darkPanel, card = darkCard,
            text = 0xFFEEF5F1.toInt(), muted = darkMuted, g1 = g1, g2 = g2, isDark = true
        )
    )

    val all: List<SlateThemePreset> = listOf(
        preset(
            id = "sage", name = "Original Green", badge = "সবুজ • MedAtlas",
            g1 = 0xFF129E76.toInt(), g2 = 0xFF065F4A.toInt(),
            darkBgTop = 0xFF101714.toInt(), darkBg = 0xFF0C120F.toInt(),
            darkBar = 0xFF16211C.toInt(), darkPanel = 0xFF182420.toInt(),
            darkCard = 0xFF1E2D27.toInt(), darkMuted = 0xFF9DB8AC.toInt(),
            lightBgTop = 0xFFEEF3EE.toInt(), lightBg = 0xFFE3EDE4.toInt(),
            lightCard = 0xFFF2F7F3.toInt(), lightText = 0xFF17352A.toInt(),
            lightMuted = 0xFF5D7A6C.toInt()
        ),
        preset(
            id = "indigo", name = "Royal Blue", badge = "নীল • MedAtlas",
            g1 = 0xFF155DA8.toInt(), g2 = 0xFF0A3D75.toInt(),
            darkBgTop = 0xFF0E1622.toInt(), darkBg = 0xFF0A1018.toInt(),
            darkBar = 0xFF13202F.toInt(), darkPanel = 0xFF152635.toInt(),
            darkCard = 0xFF1B3045.toInt(), darkMuted = 0xFF9DB4C8.toInt(),
            lightBgTop = 0xFFEDF2F8.toInt(), lightBg = 0xFFE1EAF3.toInt(),
            lightCard = 0xFFF1F6FA.toInt(), lightText = 0xFF16324F.toInt(),
            lightMuted = 0xFF5C748C.toInt()
        ),
        preset(
            id = "lavender", name = "Violet", badge = "বেগুনি • MedAtlas",
            g1 = 0xFF6A3EC9.toInt(), g2 = 0xFF45208F.toInt(),
            darkBgTop = 0xFF161022.toInt(), darkBg = 0xFF100C18.toInt(),
            darkBar = 0xFF1D1530.toInt(), darkPanel = 0xFF211838.toInt(),
            darkCard = 0xFF2A1F47.toInt(), darkMuted = 0xFFB3A6D4.toInt(),
            lightBgTop = 0xFFF1EEF9.toInt(), lightBg = 0xFFE6E0F3.toInt(),
            lightCard = 0xFFF5F2FB.toInt(), lightText = 0xFF2C1D52.toInt(),
            lightMuted = 0xFF6E5F94.toInt()
        ),
        preset(
            id = "ochre", name = "Amber Gold", badge = "সোনালি • MedAtlas",
            g1 = 0xFFA86A12.toInt(), g2 = 0xFF744606.toInt(),
            darkBgTop = 0xFF1F180A.toInt(), darkBg = 0xFF171106.toInt(),
            darkBar = 0xFF2A2010.toInt(), darkPanel = 0xFF2F2413.toInt(),
            darkCard = 0xFF3B2D18.toInt(), darkMuted = 0xFFCBB28A.toInt(),
            lightBgTop = 0xFFF8F1E2.toInt(), lightBg = 0xFFF1E6CF.toInt(),
            lightCard = 0xFFFBF6EA.toInt(), lightText = 0xFF45300D.toInt(),
            lightMuted = 0xFF85704B.toInt()
        ),
        preset(
            id = "rose", name = "Rose", badge = "গোলাপি • MedAtlas",
            g1 = 0xFFC22A6D.toInt(), g2 = 0xFF841747.toInt(),
            darkBgTop = 0xFF200E17.toInt(), darkBg = 0xFF180A11.toInt(),
            darkBar = 0xFF2C1420.toInt(), darkPanel = 0xFF331827.toInt(),
            darkCard = 0xFF40202F.toInt(), darkMuted = 0xFFD4A9BC.toInt(),
            lightBgTop = 0xFFF9EDF2.toInt(), lightBg = 0xFFF3DFE8.toInt(),
            lightCard = 0xFFFCF3F7.toInt(), lightText = 0xFF4A1830.toInt(),
            lightMuted = 0xFF8C5C70.toInt()
        ),
        preset(
            id = "sky", name = "Teal", badge = "টিল • MedAtlas",
            g1 = 0xFF0F828D.toInt(), g2 = 0xFF07525C.toInt(),
            darkBgTop = 0xFF0A1C1F.toInt(), darkBg = 0xFF071416.toInt(),
            darkBar = 0xFF10282C.toInt(), darkPanel = 0xFF123035.toInt(),
            darkCard = 0xFF183C42.toInt(), darkMuted = 0xFF9FC6CB.toInt(),
            lightBgTop = 0xFFEAF3F4.toInt(), lightBg = 0xFFDDEBEC.toInt(),
            lightCard = 0xFFF0F7F7.toInt(), lightText = 0xFF123A40.toInt(),
            lightMuted = 0xFF55767B.toInt()
        )
    )

    /** যেকোনো পুরনো/নতুন id → ৬ রঙের একটার id। Config মোছে না, hue family রাখে। */
    fun normalizeId(rawId: String?): String = when (rawId?.trim()?.lowercase()) {
        "sage", "green", "original_green", "mono", "emerald", "forest" -> "sage"
        "indigo", "blue", "royal_blue", "cobalt" -> "indigo"
        "lavender", "violet", "purple", "plum" -> "lavender"
        "ochre", "amber", "amber_gold", "gold", "apricot", "orange", "sand", "olive" -> "ochre"
        "rose", "pink", "crimson", "coral" -> "rose"
        "sky", "teal", "cyan", "ocean" -> "sky"
        else -> DEFAULT_ID
    }

    fun presetForId(rawId: String?): SlateThemePreset =
        all.firstOrNull { it.id == normalizeId(rawId) } ?: all.first()

    /** পুরনো preset object এলেও MedAtlas palette-ই ফিরবে (id অনুযায়ী)। */
    fun normalize(preset: SlateThemePreset): SlateThemePreset = presetForId(preset.id)

    /** Gradient-এর দুই প্রান্ত (g1, g2) — selected fill / deep button-এর জন্য। */
    fun gradientForId(rawId: String?): Pair<Int, Int> {
        val p = presetForId(rawId)
        return p.dark.accent to p.dark.secondary
    }
}
