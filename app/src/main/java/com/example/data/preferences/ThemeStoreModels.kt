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
enum class SlateBgPattern(val label: String) {
    NONE("Clean"),
    DOT_MATRIX("Dot Grid"),
    BLUEPRINT_GRID("Blueprint"),
    SOFT_PAPER("Paper Grain"),
    AURORA_MESH("Bokeh Orbs")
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
    FROSTED_GLASS("Frosted Glass", "Translucent luminous glass surface"),
    BLUR_ACRYLIC("Acrylic Blur", "Soft misty blurred translucent core"),
    CRISP_SOLID("Crisp Solid", "High-clarity opaque studio surface"),
    SOFT_GRADIENT("Gradient Sheen", "Dual-tone accent light gradient"),
    SOFT_CLAY("Soft 3D Clay", "Plush elevated tactile pill finish"),
    NEON_CORE("Neon Cyber", "Deep core with luminous accent edge"),
    OUTLINE_GHOST("Ghost Outline", "Ultra-clean transparent framed button")
}

@Serializable
enum class SlateBorderStyle(val label: String, val subtitle: String) {
    HAIRLINE("Hairline", "Crisp subtle 1dp studio outline"),
    BOLD_FRAME("Bold Frame", "Strong structured 2dp border"),
    NEON_GLOW_RIM("Neon Glow", "Luminous outer glow halo rim"),
    DASHED_SKETCH("Dashed Ink", "Hand-drawn notebook dash stroke"),
    DOUBLE_FRAME("Double Ring", "Editorial dual-border frame"),
    LEFT_ACCENT_BAR("Accent Bar", "Signature colored left edge stripe"),
    BORDERLESS_SHADOW("Borderless", "Clean floating card with zero lines")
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
    HOME("Home", "হোম", "home_classic"),
    RECENT("Recent", "সাম্প্রতিক", "recent_clock"),
    FAVORITES("Favorites", "ফেভারিট", "fav_star"),
    SETTINGS("Settings", "সেটিংস", "settings_sliders"),
    FOLDER("Folder", "ফোল্ডার", "folder_classic"),
    PDF_FILE("Document / PDF", "ডকুমেন্ট / PDF", "pdf_classic"),
    SEARCH("Search", "খুঁজুন", "search_lens"),
    THEME_STORE("Theme Store", "থিম স্টোর", "theme_palette"),
    SCANNER("Cam Scanner", "ক্যাম স্ক্যানার", "scan_camera"),
    RECORD("Class Recording", "ক্লাস রেকর্ডিং", "rec_cam"),
    RECYCLE_BIN("Recycle Bin", "রিসাইকেল বিন", "trash_sweep"),
    BOOKMARK("Bookmark", "বুকমার্ক", "bookmark_ribbon"),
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
enum class EditorToolbarIconSlot(
    val labelEn: String,
    val labelBn: String,
    val defaultSampleId: String
) {
    HAND_PAN("Pan / Hand", "হ্যান্ড / প্যান", "pan_open_palm"),
    SELECT("Select / Lasso", "সিলেক্ট / ল্যাসো", "sel_marquee"),
    PEN("Pen Tools", "কলম টুল", "pen_classic_nib"),
    HIGHLIGHTER("Highlighter", "হাইলাইটার", "hl_chisel"),
    ERASER("Eraser", "ইরেজার", "era_block"),
    LASER("Laser Pointer", "লেজার পয়েন্টার", "las_wand"),
    TEXT("Text Tool", "টেক্সট টুল", "txt_dashed"),
    SHAPES("Shapes", "শেপ টুল", "shp_trio"),
    INSERT("Insert (+)", "ইনসার্ট (+)", "ins_badge"),
    TREASURE_BOX("Treasure Box", "ট্রেজার বক্স", "tr_chest"),
    ADD_PAGE("Add Page", "পেজ যোগ", "pg_fold")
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
    SlateButtonStyle.BLUR_ACRYLIC -> "ব্লার অ্যাক্রিলিক"
    SlateButtonStyle.CRISP_SOLID -> "ক্রিস্প সলিড"
    SlateButtonStyle.SOFT_GRADIENT -> "গ্রেডিয়েন্ট শিন"
    SlateButtonStyle.SOFT_CLAY -> "সফট ৩ডি ক্লে"
    SlateButtonStyle.NEON_CORE -> "নিয়ন সাইবার"
    SlateButtonStyle.OUTLINE_GHOST -> "ঘোস্ট আউটলাইন"
}

fun SlateButtonStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateButtonStyle.FROSTED_GLASS -> "হালকা স্বচ্ছ কাঁচের মতো বাটন"
    SlateButtonStyle.BLUR_ACRYLIC -> "কুয়াশাচ্ছন্ন ব্লারি গ্লাস পিল"
    SlateButtonStyle.CRISP_SOLID -> "স্পষ্ট ভরাট ওপেক সারফেস"
    SlateButtonStyle.SOFT_GRADIENT -> "ডুয়াল-টোন আলোকিত গ্রেডিয়েন্ট"
    SlateButtonStyle.SOFT_CLAY -> "কোমল ৩ডি উঁচু ক্লে বাটন"
    SlateButtonStyle.NEON_CORE -> "ডার্ক কোর ও উজ্জ্বল নিয়ন রিম"
    SlateButtonStyle.OUTLINE_GHOST -> "পরিচ্ছন্ন ট্রান্সপারেন্ট বর্ডার বাটন"
}

fun SlateBorderStyle.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateBorderStyle.HAIRLINE -> "সূক্ষ্ম হেয়ারলাইন"
    SlateBorderStyle.BOLD_FRAME -> "বোল্ড ফ্রেম"
    SlateBorderStyle.NEON_GLOW_RIM -> "নিয়ন গ্লো"
    SlateBorderStyle.DASHED_SKETCH -> "ড্যাশড স্কেচ"
    SlateBorderStyle.DOUBLE_FRAME -> "ডাবল রিং"
    SlateBorderStyle.LEFT_ACCENT_BAR -> "অ্যাকসেন্ট স্ট্রাইপ"
    SlateBorderStyle.BORDERLESS_SHADOW -> "বর্ডারবিহীন ফ্লোট"
}

fun SlateBorderStyle.localizedSubtitle(s: AppStrings): String = if (!isBn(s)) subtitle else when (this) {
    SlateBorderStyle.HAIRLINE -> "১dp পরিচ্ছন্ন স্টুডিও লাইন"
    SlateBorderStyle.BOLD_FRAME -> "স্পষ্ট ২dp ফ্রেম বর্ডার"
    SlateBorderStyle.NEON_GLOW_RIM -> "চারপাশে আলোকিত হ্যালো বর্ডার"
    SlateBorderStyle.DASHED_SKETCH -> "নোটবুক স্টাইলের ড্যাশড দাগ"
    SlateBorderStyle.DOUBLE_FRAME -> "ক্লাসিক জোড়া লাইন বর্ডার"
    SlateBorderStyle.LEFT_ACCENT_BAR -> "বাম পাশে রঙিন অ্যাকসেন্ট বার"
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
    SlateIconPack.MODERN_DUOTONE -> "ঝকঝকে অ্যাকসেন্ট UI আইকন"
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
    SlateToolIconStyle.REALISTIC_STUDIO -> "বাস্তবসম্মত লেয়ার্ড কলম ও ব্রাশ"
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

fun SlateBgPattern.localizedLabel(s: AppStrings): String = if (!isBn(s)) label else when (this) {
    SlateBgPattern.NONE -> "পরিষ্কার"
    SlateBgPattern.DOT_MATRIX -> "ডট গ্রিড"
    SlateBgPattern.BLUEPRINT_GRID -> "ব্লুপ্রিন্ট"
    SlateBgPattern.SOFT_PAPER -> "পেপার গ্রেইন"
    SlateBgPattern.AURORA_MESH -> "বোকেহ অর্বস"
}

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

val ExtraStoreSlateThemes: List<SlateThemePreset> = listOf(
    SlateThemePreset(
        id = "oneui-galaxy-glass",
        name = "Galaxy One UI Glass",
        badge = "Signature Studio",
        category = SlateThemeCategory.MINIMAL,
        radii = SlateThemeRadii(22f, 14f, 999f, 20f, 26f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF3F6FC.toInt(),
            glow1 = 0xFF3E7BFA.toInt(), glow1Alpha = 0.16f, glow1X = 0.14f, glow1Y = 0.08f,
            glow2 = 0xFF38BDF8.toInt(), glow2Alpha = 0.14f, glow2X = 0.88f, glow2Y = 0.86f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.84f,
            surface2 = 0xFFE8EFFC.toInt(), surface2Alpha = 0.82f,
            border = 0xFF608EEB.toInt(), borderAlpha = 0.24f,
            dockBg = 0xFFFFFFFF.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF3E7BFA.toInt(), dockBorderAlpha = 0.28f,
            dockActiveBg = 0xFF1265F1.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF0A1224.toInt(), muted = 0xFF4C5E7E.toInt(),
            accent = 0xFF1265F1.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0EA5E9.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF0B0E14.toInt(),
            glow1 = 0xFF2F6FED.toInt(), glow1Alpha = 0.20f, glow1X = 0.18f, glow1Y = 0.08f,
            glow2 = 0xFF0EA5E9.toInt(), glow2Alpha = 0.16f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF171C26.toInt(), surfaceAlpha = 0.86f,
            surface2 = 0xFF212838.toInt(), surface2Alpha = 0.86f,
            border = 0xFF5B8DEF.toInt(), borderAlpha = 0.26f,
            dockBg = 0xFF141A24.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFF5B8DEF.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFF4F8BFF.toInt(), dockActiveAlpha = 0.20f,
            text = 0xFFF5F8FF.toInt(), muted = 0xFF9AA9C7.toInt(),
            accent = 0xFF4F8BFF.toInt(), accentFg = 0xFF04132D.toInt(),
            secondary = 0xFF38BDF8.toInt(), secondaryFg = 0xFF031F2E.toInt()
        )
    ),
    SlateThemePreset(
        id = "oled-pure-obsidian",
        name = "Pure OLED Obsidian",
        badge = "AMOLED Zero-Glow",
        category = SlateThemeCategory.AMOLED,
        radii = SlateThemeRadii(18f, 12f, 999f, 18f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFAF8F3.toInt(),
            glow1 = 0xFFD97706.toInt(), glow1Alpha = 0.12f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFF0F172A.toInt(), glow2Alpha = 0.08f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.94f,
            surface2 = 0xFFF2EDE0.toInt(), surface2Alpha = 0.90f,
            border = 0xFFB48A2C.toInt(), borderAlpha = 0.30f,
            dockBg = 0xFFFFFFFF.toInt(), dockBgAlpha = 0.96f,
            dockBorder = 0xFFB48A2C.toInt(), dockBorderAlpha = 0.36f,
            dockActiveBg = 0xFFB45309.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF14110B.toInt(), muted = 0xFF5F5645.toInt(),
            accent = 0xFFB45309.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0F766E.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF000000.toInt(),
            glow1 = 0xFFF5C451.toInt(), glow1Alpha = 0.08f, glow1X = 0.85f, glow1Y = 0.08f,
            glow2 = 0xFF10B981.toInt(), glow2Alpha = 0.07f, glow2X = 0.14f, glow2Y = 0.90f,
            surface = 0xFF08090C.toInt(), surfaceAlpha = 0.96f,
            surface2 = 0xFF12141A.toInt(), surface2Alpha = 0.96f,
            border = 0xFFF5C451.toInt(), borderAlpha = 0.32f,
            dockBg = 0xFF06070A.toInt(), dockBgAlpha = 0.98f,
            dockBorder = 0xFFF5C451.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFFF5C451.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFFAFAFA.toInt(), muted = 0xFFA3A3A3.toInt(),
            accent = 0xFFF5C451.toInt(), accentFg = 0xFF1C1302.toInt(),
            secondary = 0xFF34D399.toInt(), secondaryFg = 0xFF022117.toInt()
        )
    ),
    SlateThemePreset(
        id = "warm-academic-paper",
        name = "Academic Warm Paper",
        badge = "Eye-Comfort Study",
        category = SlateThemeCategory.PAPER,
        radii = SlateThemeRadii(14f, 10f, 14f, 16f, 18f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF8F3E8.toInt(),
            glow1 = 0xFFEADBC0.toInt(), glow1Alpha = 0.35f, glow1X = 0.14f, glow1Y = 0.10f,
            glow2 = 0xFFCB6E4F.toInt(), glow2Alpha = 0.10f, glow2X = 0.88f, glow2Y = 0.86f,
            surface = 0xFFFFFDF8.toInt(), surfaceAlpha = 0.92f,
            surface2 = 0xFFF2E8D5.toInt(), surface2Alpha = 0.88f,
            border = 0xFFB09B78.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFFFFFCF5.toInt(), dockBgAlpha = 0.95f,
            dockBorder = 0xFF9C8461.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFF1D4E89.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF231B12.toInt(), muted = 0xFF6B5B47.toInt(),
            accent = 0xFF1D4E89.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFC2410C.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF171310.toInt(),
            glow1 = 0xFF8C6239.toInt(), glow1Alpha = 0.16f, glow1X = 0.16f, glow1Y = 0.10f,
            glow2 = 0xFF3B82F6.toInt(), glow2Alpha = 0.12f, glow2X = 0.86f, glow2Y = 0.86f,
            surface = 0xFF211C17.toInt(), surfaceAlpha = 0.92f,
            surface2 = 0xFF2D2620.toInt(), surface2Alpha = 0.90f,
            border = 0xFFD9A66C.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFF1D1814.toInt(), dockBgAlpha = 0.95f,
            dockBorder = 0xFFD9A66C.toInt(), dockBorderAlpha = 0.36f,
            dockActiveBg = 0xFFE5A96D.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFF7EFE4.toInt(), muted = 0xFFB8A690.toInt(),
            accent = 0xFFE5A96D.toInt(), accentFg = 0xFF261708.toInt(),
            secondary = 0xFF60A5FA.toInt(), secondaryFg = 0xFF071E3E.toInt()
        )
    ),
    SlateThemePreset(
        id = "matcha-zen-studio",
        name = "Matcha Zen Studio",
        badge = "Calm Focus",
        category = SlateThemeCategory.PAPER,
        radii = SlateThemeRadii(20f, 13f, 999f, 18f, 24f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF1F6F0.toInt(),
            glow1 = 0xFF65A30D.toInt(), glow1Alpha = 0.16f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFF0D9488.toInt(), glow2Alpha = 0.14f, glow2X = 0.88f, glow2Y = 0.84f,
            surface = 0xFFFCFDFB.toInt(), surfaceAlpha = 0.88f,
            surface2 = 0xFFE3EFE0.toInt(), surface2Alpha = 0.85f,
            border = 0xFF4D7C0F.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFFF7FBF6.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFF4D7C0F.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFF3F6212.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF162415.toInt(), muted = 0xFF4C6348.toInt(),
            accent = 0xFF3F6212.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0F766E.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF0D140E.toInt(),
            glow1 = 0xFF84CC16.toInt(), glow1Alpha = 0.16f, glow1X = 0.14f, glow1Y = 0.08f,
            glow2 = 0xFF14B8A6.toInt(), glow2Alpha = 0.14f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF152017.toInt(), surfaceAlpha = 0.88f,
            surface2 = 0xFF1F2F22.toInt(), surface2Alpha = 0.86f,
            border = 0xFFA3E635.toInt(), borderAlpha = 0.26f,
            dockBg = 0xFF121C14.toInt(), dockBgAlpha = 0.94f,
            dockBorder = 0xFFA3E635.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFFA3E635.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFEDF7EC.toInt(), muted = 0xFF93AE92.toInt(),
            accent = 0xFFA3E635.toInt(), accentFg = 0xFF112103.toInt(),
            secondary = 0xFF2DD4BF.toInt(), secondaryFg = 0xFF042622.toInt()
        )
    ),
    SlateThemePreset(
        id = "blueprint-architect",
        name = "Blueprint Architect",
        badge = "CAD Drafting",
        category = SlateThemeCategory.MINIMAL,
        headingMono = true,
        radii = SlateThemeRadii(8f, 6f, 8f, 10f, 10f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFEDF4FC.toInt(),
            glow1 = 0xFF0284C7.toInt(), glow1Alpha = 0.16f, glow1X = 0.10f, glow1Y = 0.08f,
            glow2 = 0xFF1D4ED8.toInt(), glow2Alpha = 0.14f, glow2X = 0.90f, glow2Y = 0.90f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.90f,
            surface2 = 0xFFDCEBFA.toInt(), surface2Alpha = 0.86f,
            border = 0xFF0284C7.toInt(), borderAlpha = 0.42f,
            dockBg = 0xFFF5FAFF.toInt(), dockBgAlpha = 0.94f,
            dockBorder = 0xFF0284C7.toInt(), dockBorderAlpha = 0.50f,
            dockActiveBg = 0xFF0369A1.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF082038.toInt(), muted = 0xFF3A5C80.toInt(),
            accent = 0xFF0369A1.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFEA580C.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF08172B.toInt(),
            glow1 = 0xFF0EA5E9.toInt(), glow1Alpha = 0.20f, glow1X = 0.12f, glow1Y = 0.08f,
            glow2 = 0xFF38BDF8.toInt(), glow2Alpha = 0.16f, glow2X = 0.88f, glow2Y = 0.88f,
            surface = 0xFF0E233F.toInt(), surfaceAlpha = 0.90f,
            surface2 = 0xFF153154.toInt(), surface2Alpha = 0.88f,
            border = 0xFF38BDF8.toInt(), borderAlpha = 0.40f,
            dockBg = 0xFF0B1C33.toInt(), dockBgAlpha = 0.94f,
            dockBorder = 0xFF38BDF8.toInt(), dockBorderAlpha = 0.48f,
            dockActiveBg = 0xFF38BDF8.toInt(), dockActiveAlpha = 0.20f,
            text = 0xFFE6F4FF.toInt(), muted = 0xFF8BB7DB.toInt(),
            accent = 0xFF38BDF8.toInt(), accentFg = 0xFF031B2E.toInt(),
            secondary = 0xFFFB923C.toInt(), secondaryFg = 0xFF2E1202.toInt()
        )
    ),
    SlateThemePreset(
        id = "midnight-cyber-gold",
        name = "Cyber Gold Matrix",
        badge = "AMOLED Luxe",
        category = SlateThemeCategory.AMOLED,
        headingMono = true,
        radii = SlateThemeRadii(12f, 8f, 10f, 12f, 14f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFFFBEB.toInt(),
            glow1 = 0xFFF59E0B.toInt(), glow1Alpha = 0.22f, glow1X = 0.12f, glow1Y = 0.08f,
            glow2 = 0xFF06B6D4.toInt(), glow2Alpha = 0.16f, glow2X = 0.88f, glow2Y = 0.86f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.90f,
            surface2 = 0xFFFEF3C7.toInt(), surface2Alpha = 0.82f,
            border = 0xFFD97706.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFFFFFDF7.toInt(), dockBgAlpha = 0.94f,
            dockBorder = 0xFFD97706.toInt(), dockBorderAlpha = 0.44f,
            dockActiveBg = 0xFFB45309.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF1F1604.toInt(), muted = 0xFF6E5724.toInt(),
            accent = 0xFFD97706.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0891B2.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF000000.toInt(),
            glow1 = 0xFFFBBF24.toInt(), glow1Alpha = 0.14f, glow1X = 0.16f, glow1Y = 0.08f,
            glow2 = 0xFF22D3EE.toInt(), glow2Alpha = 0.12f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF09090B.toInt(), surfaceAlpha = 0.95f,
            surface2 = 0xFF141418.toInt(), surface2Alpha = 0.95f,
            border = 0xFFFBBF24.toInt(), borderAlpha = 0.42f,
            dockBg = 0xFF070709.toInt(), dockBgAlpha = 0.98f,
            dockBorder = 0xFF22D3EE.toInt(), dockBorderAlpha = 0.44f,
            dockActiveBg = 0xFFFBBF24.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFFEFCE8.toInt(), muted = 0xFFB5A982.toInt(),
            accent = 0xFFFBBF24.toInt(), accentFg = 0xFF221602.toInt(),
            secondary = 0xFF22D3EE.toInt(), secondaryFg = 0xFF022026.toInt()
        )
    )
)

object ThemeStoreCatalog {
    private val packsByThemeId: Map<String, SlateStorePack> = listOf(
        SlateStorePack(
            themeId = "oneui-galaxy-glass",
            author = "SLATE Flagship",
            tagline = "Samsung One UI-inspired frosted glass, bold pill dock & smooth rounded icons",
            iconPack = SlateIconPack.SOFT_CLAY,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.PLUS_JAKARTA,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.AURORA_MESH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            recommendedCover = NotebookCoverStyle.CLASSIC_BLUE,
            featured = true
        ),
        SlateStorePack(
            themeId = "oled-pure-obsidian",
            author = "SLATE Pro",
            tagline = "True #000000 OLED dark canvas with gold ink & zero eye strain",
            iconPack = SlateIconPack.MINIMAL_LINE,
            toolIconStyle = SlateToolIconStyle.FLAT_MINIMAL,
            uiFont = SlateUiFont.PLUS_JAKARTA,
            surfaceStyle = SlateSurfaceStyle.AMOLED_PURE,
            bgPattern = SlateBgPattern.NONE,
            dockStyle = SlateDockStyle.SLIM_RAIL,
            recommendedCover = NotebookCoverStyle.MIDNIGHT_GOLD,
            featured = true
        ),
        SlateStorePack(
            themeId = "cyber-hud",
            author = "SLATE Cyber Lab",
            tagline = "Sci-fi neon cyan/magenta HUD with glowing icon halos",
            iconPack = SlateIconPack.NEON_GLOW,
            toolIconStyle = SlateToolIconStyle.NEON_CYBER,
            uiFont = SlateUiFont.JETBRAINS_MONO,
            surfaceStyle = SlateSurfaceStyle.NEON_BORDER,
            bgPattern = SlateBgPattern.DOT_MATRIX,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            recommendedCover = NotebookCoverStyle.MIDNIGHT_GOLD,
            featured = true
        ),
        SlateStorePack(
            themeId = "warm-academic-paper",
            author = "SLATE Scholar",
            tagline = "Warm parchment notebook feel with editorial serif & sketch tools",
            iconPack = SlateIconPack.SKETCH_INK,
            toolIconStyle = SlateToolIconStyle.SKETCH_NOTE,
            uiFont = SlateUiFont.EDITORIAL_SERIF,
            surfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
            bgPattern = SlateBgPattern.SOFT_PAPER,
            dockStyle = SlateDockStyle.CLASSIC_BAR,
            recommendedCover = NotebookCoverStyle.AMBER_KRAFT,
            featured = true
        ),
        SlateStorePack(
            themeId = "matcha-zen-studio",
            author = "SLATE Calm",
            tagline = "Soft matcha sage & Hind Siliguri Bangla font for long study hours",
            iconPack = SlateIconPack.SOFT_CLAY,
            toolIconStyle = SlateToolIconStyle.FLAT_MINIMAL,
            uiFont = SlateUiFont.HIND_SILIGURI,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.DOT_MATRIX,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            recommendedCover = NotebookCoverStyle.EMERALD_GRID
        ),
        SlateStorePack(
            themeId = "blueprint-architect",
            author = "SLATE Engineering",
            tagline = "Drafting CAD blueprint grid with sharp corners & mono headers",
            iconPack = SlateIconPack.MINIMAL_LINE,
            toolIconStyle = SlateToolIconStyle.FLAT_MINIMAL,
            uiFont = SlateUiFont.JETBRAINS_MONO,
            surfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
            bgPattern = SlateBgPattern.BLUEPRINT_GRID,
            dockStyle = SlateDockStyle.CLASSIC_BAR,
            recommendedCover = NotebookCoverStyle.CLASSIC_BLUE
        ),
        SlateStorePack(
            themeId = "midnight-cyber-gold",
            author = "SLATE Luxe",
            tagline = "AMOLED obsidian black fused with champagne gold & cyan glow",
            iconPack = SlateIconPack.NEON_GLOW,
            toolIconStyle = SlateToolIconStyle.NEON_CYBER,
            uiFont = SlateUiFont.JETBRAINS_MONO,
            surfaceStyle = SlateSurfaceStyle.AMOLED_PURE,
            bgPattern = SlateBgPattern.DOT_MATRIX,
            dockStyle = SlateDockStyle.SLIM_RAIL,
            recommendedCover = NotebookCoverStyle.MIDNIGHT_GOLD
        ),
        SlateStorePack(
            themeId = "midnight-aurora",
            author = "SLATE Studio",
            tagline = "Northern emerald & indigo glow with duotone crisp icons",
            iconPack = SlateIconPack.MODERN_DUOTONE,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.SYSTEM_BENGALI,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.AURORA_MESH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            recommendedCover = NotebookCoverStyle.EMERALD_GRID
        ),
        SlateStorePack(
            themeId = "quantum-violet",
            author = "SLATE Nebula",
            tagline = "Deep plasma violet with soft clay icon containers",
            iconPack = SlateIconPack.SOFT_CLAY,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.PLUS_JAKARTA,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.AURORA_MESH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            recommendedCover = NotebookCoverStyle.CLASSIC_BLUE
        )
    ).associateBy { it.themeId }

    fun packFor(preset: SlateThemePreset): SlateStorePack {
        packsByThemeId[preset.id]?.let { return it }
        return when (preset.category) {
            SlateThemeCategory.CYBER -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Cyber",
                tagline = preset.badge,
                iconPack = SlateIconPack.NEON_GLOW,
                toolIconStyle = SlateToolIconStyle.NEON_CYBER,
                uiFont = if (preset.headingMono) SlateUiFont.JETBRAINS_MONO else SlateUiFont.PLUS_JAKARTA,
                surfaceStyle = SlateSurfaceStyle.NEON_BORDER,
                bgPattern = SlateBgPattern.DOT_MATRIX,
                dockStyle = SlateDockStyle.FLOATING_PILL
            )
            SlateThemeCategory.AURORA -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Aurora",
                tagline = preset.badge,
                iconPack = SlateIconPack.MODERN_DUOTONE,
                toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
                uiFont = SlateUiFont.SYSTEM_BENGALI,
                surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
                bgPattern = SlateBgPattern.AURORA_MESH,
                dockStyle = SlateDockStyle.FLOATING_PILL
            )
            SlateThemeCategory.NEBULA -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Nebula",
                tagline = preset.badge,
                iconPack = SlateIconPack.SOFT_CLAY,
                toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
                uiFont = SlateUiFont.PLUS_JAKARTA,
                surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
                bgPattern = SlateBgPattern.AURORA_MESH,
                dockStyle = SlateDockStyle.FLOATING_PILL
            )
            SlateThemeCategory.SOLAR -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Solar",
                tagline = preset.badge,
                iconPack = SlateIconPack.FILLED_SOLID,
                toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
                uiFont = SlateUiFont.HIND_SILIGURI,
                surfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
                bgPattern = SlateBgPattern.SOFT_PAPER,
                dockStyle = SlateDockStyle.CLASSIC_BAR
            )
            SlateThemeCategory.MINIMAL -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Minimal",
                tagline = preset.badge,
                iconPack = SlateIconPack.MINIMAL_LINE,
                toolIconStyle = SlateToolIconStyle.FLAT_MINIMAL,
                uiFont = SlateUiFont.PLUS_JAKARTA,
                surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
                bgPattern = SlateBgPattern.NONE,
                dockStyle = SlateDockStyle.SLIM_RAIL
            )
            SlateThemeCategory.PAPER -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE Paper",
                tagline = preset.badge,
                iconPack = SlateIconPack.SKETCH_INK,
                toolIconStyle = SlateToolIconStyle.SKETCH_NOTE,
                uiFont = SlateUiFont.EDITORIAL_SERIF,
                surfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
                bgPattern = SlateBgPattern.SOFT_PAPER,
                dockStyle = SlateDockStyle.CLASSIC_BAR
            )
            SlateThemeCategory.AMOLED -> SlateStorePack(
                themeId = preset.id,
                author = "SLATE AMOLED",
                tagline = preset.badge,
                iconPack = SlateIconPack.NEON_GLOW,
                toolIconStyle = SlateToolIconStyle.NEON_CYBER,
                uiFont = SlateUiFont.PLUS_JAKARTA,
                surfaceStyle = SlateSurfaceStyle.AMOLED_PURE,
                bgPattern = SlateBgPattern.NONE,
                dockStyle = SlateDockStyle.SLIM_RAIL
            )
            SlateThemeCategory.CUSTOM, SlateThemeCategory.ALL -> SlateStorePack(
                themeId = preset.id,
                author = "Custom Studio",
                tagline = preset.badge,
                iconPack = SlateIconPack.MODERN_DUOTONE,
                toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
                uiFont = SlateUiFont.SYSTEM_BENGALI,
                surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
                bgPattern = SlateBgPattern.NONE,
                dockStyle = SlateDockStyle.FLOATING_PILL
            )
        }
    }

    val proLookCombos: List<SlateProLookCombo> = listOf(
        SlateProLookCombo(
            id = "combo_glass_studio",
            titleEn = "Glass Studio Pro",
            titleBn = "গ্লাস স্টুডিও প্রো",
            subtitleEn = "Frosted glass buttons, glass folders & crisp studio tools",
            subtitleBn = "ফ্রস্টেড গ্লাস বাটন, গ্লাস ফোল্ডার ও ঝকঝকে টুলস",
            themeId = "hyper-cobalt",
            iconPack = SlateIconPack.MODERN_DUOTONE,
            toolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
            uiFont = SlateUiFont.PLUS_JAKARTA,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.DOT_MATRIX,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            buttonStyle = SlateButtonStyle.FROSTED_GLASS,
            borderStyle = SlateBorderStyle.HAIRLINE,
            iconFrameShape = SlateIconFrameShape.SQUIRCLE,
            folderStyle = SlateFolderStyle.GLASS_SLEEVE,
            toolSelectionRing = SlateToolSelectionRing.SOLID_PILL,
            cornerRadiusScale = 1.05f,
            blurIntensity = 0.55f,
            borderWidthScale = 1.0f
        ),
        SlateProLookCombo(
            id = "combo_cyber_hud",
            titleEn = "Cyber Neon HUD",
            titleBn = "সাইবার নিয়ন HUD",
            subtitleEn = "Neon glow rims, cyber bracket folders & glowing tool halo",
            subtitleBn = "নিয়ন গ্লো বর্ডার, সাইবার ফোল্ডার ও হ্যালো রিং",
            themeId = "emerald-cybergrid",
            iconPack = SlateIconPack.NEON_GLOW,
            toolIconStyle = SlateToolIconStyle.NEON_CYBER,
            uiFont = SlateUiFont.JETBRAINS_MONO,
            surfaceStyle = SlateSurfaceStyle.NEON_BORDER,
            bgPattern = SlateBgPattern.BLUEPRINT_GRID,
            dockStyle = SlateDockStyle.SLIM_RAIL,
            buttonStyle = SlateButtonStyle.NEON_CORE,
            borderStyle = SlateBorderStyle.NEON_GLOW_RIM,
            iconFrameShape = SlateIconFrameShape.CUT_CORNER,
            folderStyle = SlateFolderStyle.NEON_HUD,
            toolSelectionRing = SlateToolSelectionRing.NEON_HALO,
            cornerRadiusScale = 0.88f,
            blurIntensity = 0.45f,
            borderWidthScale = 1.25f
        ),
        SlateProLookCombo(
            id = "combo_minimal_ivory",
            titleEn = "Minimal Ink Paper",
            titleBn = "মিনিমাল পেপার স্টাডি",
            subtitleEn = "Dashed notebook ink borders, classic tabs & serif feel",
            subtitleBn = "ড্যাশড ইঙ্ক বর্ডার, ক্লাসিক ট্যাব ও পেপার স্টাইল",
            themeId = "matcha-zen-studio",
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
            titleEn = "Soft 3D Clay",
            titleBn = "সফট ৩ডি ক্লে",
            subtitleEn = "Plush borderless clay buttons, circular icons & Aurora glow",
            subtitleBn = "কোমল ৩ডি ক্লে বাটন, বৃত্তাকার আইকন ও অরোরা গ্লো",
            themeId = "quantum-violet",
            iconPack = SlateIconPack.SOFT_CLAY,
            toolIconStyle = SlateToolIconStyle.FLAT_MINIMAL,
            uiFont = SlateUiFont.HIND_SILIGURI,
            surfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
            bgPattern = SlateBgPattern.AURORA_MESH,
            dockStyle = SlateDockStyle.FLOATING_PILL,
            buttonStyle = SlateButtonStyle.SOFT_CLAY,
            borderStyle = SlateBorderStyle.BORDERLESS_SHADOW,
            iconFrameShape = SlateIconFrameShape.CIRCLE,
            folderStyle = SlateFolderStyle.MINIMAL_CARD,
            toolSelectionRing = SlateToolSelectionRing.ELEVATED_BADGE,
            cornerRadiusScale = 1.25f,
            blurIntensity = 0.40f,
            borderWidthScale = 1.0f
        )
    )
}
