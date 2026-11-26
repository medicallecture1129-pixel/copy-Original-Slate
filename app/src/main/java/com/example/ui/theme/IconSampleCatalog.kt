package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.example.data.preferences.SlateIconSlot

data class IconSampleDesign(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val vector: ImageVector
) {
    fun localizedName(isBn: Boolean): String = if (isBn) nameBn else nameEn
}

object IconSampleCatalog {

    private fun strokeVec(name: String, width: Float = 1.9f, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply { block() }.build()
    }

    private fun ImageVector.Builder.sPath(width: Float = 1.9f, block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero
        ) { block() }
    }

    private fun ImageVector.Builder.fPath(alpha: Float = 1f, block: PathBuilder.() -> Unit) {
        path(
            fill = SolidColor(Color.Black),
            fillAlpha = alpha,
            pathFillType = PathFillType.NonZero
        ) { block() }
    }

    private fun PathBuilder.circleSub(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + r, cy)
        close()
    }

    private fun PathBuilder.roundRectSub(l: Float, t: Float, r: Float, b: Float, rad: Float) {
        moveTo(l + rad, t)
        lineTo(r - rad, t)
        quadTo(r, t, r, t + rad)
        lineTo(r, b - rad)
        quadTo(r, b, r - rad, b)
        lineTo(l + rad, b)
        quadTo(l, b, l, b - rad)
        lineTo(l, t + rad)
        quadTo(l, t, l + rad, t)
        close()
    }

    // ---- HOME SAMPLES ----
    private val homeSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("home_classic", "Roof Home", "ক্লাসিক বাড়ি", AppIcons.NavHomeOutline),
            IconSampleDesign("home_villa", "Filled Cottage", "ভরাট হোম", strokeVec("home_villa") {
                fPath {
                    moveTo(12f, 3f); lineTo(3f, 10.5f); horizontalLineTo(5.5f); verticalLineTo(20f)
                    horizontalLineTo(10f); verticalLineTo(14.5f); horizontalLineTo(14f); verticalLineTo(20f)
                    horizontalLineTo(18.5f); verticalLineTo(10.5f); horizontalLineTo(21f); close()
                }
            }),
            IconSampleDesign("home_arch", "Studio Arch", "স্টুডিও আর্চ", strokeVec("home_arch") {
                sPath(2f) {
                    moveTo(3.5f, 10.5f); lineTo(12f, 3.5f); lineTo(20.5f, 10.5f)
                    moveTo(5.5f, 9f); verticalLineTo(19f); quadTo(5.5f, 20.5f, 7f, 20.5f)
                    horizontalLineTo(17f); quadTo(18.5f, 20.5f, 18.5f, 19f); verticalLineTo(9f)
                    moveTo(9.5f, 20.5f); verticalLineTo(15f)
                    arcTo(2.5f, 2.5f, 0f, false, true, 14.5f, 15f); verticalLineTo(20.5f)
                }
            }),
            IconSampleDesign("home_desk", "Study Grid", "স্টাডি ড্যাশবোর্ড", strokeVec("home_desk") {
                sPath(1.9f) {
                    roundRectSub(3.5f, 3.5f, 10.5f, 10.5f, 2f)
                    roundRectSub(13.5f, 3.5f, 20.5f, 10.5f, 2f)
                    roundRectSub(3.5f, 13.5f, 10.5f, 20.5f, 2f)
                    roundRectSub(13.5f, 13.5f, 20.5f, 20.5f, 2f)
                }
            }),
            IconSampleDesign("home_tent", "A-Frame Cabin", "কেবিন হোম", strokeVec("home_tent") {
                sPath(2f) {
                    moveTo(12f, 3.5f); lineTo(3f, 20f); horizontalLineTo(21f); close()
                    moveTo(10f, 20f); verticalLineTo(14.5f); horizontalLineTo(14f); verticalLineTo(20f)
                }
            })
        )
    }

    // ---- RECENT SAMPLES ----
    private val recentSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("recent_clock", "Wall Clock", "ক্লাসিক ঘড়ি", AppIcons.NavRecentClock),
            IconSampleDesign("recent_rewind", "History Loop", "রিওয়াইন্ড ঘড়ি", strokeVec("recent_rewind") {
                sPath(2f) {
                    moveTo(4f, 5f); verticalLineTo(9.5f); horizontalLineTo(8.5f)
                    moveTo(4.6f, 9.2f); arcTo(8.2f, 8.2f, 0f, true, true, 4.5f, 15.5f)
                    moveTo(12f, 7.5f); verticalLineTo(12.2f); lineTo(15.5f, 14.2f)
                }
            }),
            IconSampleDesign("recent_hourglass", "Hourglass", "বালুঘড়ি", strokeVec("recent_hourglass") {
                sPath(1.9f) {
                    moveTo(6f, 3.5f); horizontalLineTo(18f)
                    moveTo(6f, 20.5f); horizontalLineTo(18f)
                    moveTo(7.5f, 3.5f); verticalLineTo(6.5f); lineTo(12f, 12f); lineTo(16.5f, 6.5f); verticalLineTo(3.5f)
                    moveTo(7.5f, 20.5f); verticalLineTo(17.5f); lineTo(12f, 12f); lineTo(16.5f, 17.5f); verticalLineTo(20.5f)
                }
            }),
            IconSampleDesign("recent_timeline", "Log Feed", "সময়রেখা", strokeVec("recent_timeline") {
                sPath(1.9f) {
                    circleSub(6f, 6.5f, 1.8f); moveTo(10f, 6.5f); horizontalLineTo(20f)
                    circleSub(6f, 12f, 1.8f); moveTo(10f, 12f); horizontalLineTo(18f)
                    circleSub(6f, 17.5f, 1.8f); moveTo(10f, 17.5f); horizontalLineTo(20f)
                }
            })
        )
    }

    // ---- FAVORITES SAMPLES ----
    private val favoritesSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("fav_star", "Classic Star", "তারকা", AppIcons.NavStarOutline),
            IconSampleDesign("fav_solid_star", "Golden Star", "ভরাট তারা", AppIcons.StarFilled),
            IconSampleDesign("fav_heart", "Heart", "হার্ট", strokeVec("fav_heart") {
                sPath(2f) {
                    moveTo(12f, 20.2f)
                    curveTo(12f, 20.2f, 4f, 14.8f, 4f, 9.2f)
                    curveTo(4f, 6.2f, 6.4f, 4.2f, 9f, 4.2f)
                    curveTo(10.6f, 4.2f, 11.5f, 5.1f, 12f, 6.2f)
                    curveTo(12.5f, 5.1f, 13.4f, 4.2f, 15f, 4.2f)
                    curveTo(17.6f, 4.2f, 20f, 6.2f, 20f, 9.2f)
                    curveTo(20f, 14.8f, 12f, 20.2f, 12f, 20.2f)
                    close()
                }
            }),
            IconSampleDesign("fav_crown", "VIP Crown", "মুকুট", strokeVec("fav_crown") {
                sPath(1.9f) {
                    moveTo(3.5f, 17.5f); lineTo(5f, 7.5f); lineTo(9.5f, 11.5f); lineTo(12f, 5.5f)
                    lineTo(14.5f, 11.5f); lineTo(19f, 7.5f); lineTo(20.5f, 17.5f); close()
                    moveTo(4.5f, 20f); horizontalLineTo(19.5f)
                }
            }),
            IconSampleDesign("fav_sparkle", "Sparkle Gem", "হীরা জ্যোতি", strokeVec("fav_sparkle") {
                sPath(1.9f) {
                    moveTo(12f, 2.5f); lineTo(14.5f, 9.5f); lineTo(21.5f, 12f); lineTo(14.5f, 14.5f)
                    lineTo(12f, 21.5f); lineTo(9.5f, 14.5f); lineTo(2.5f, 12f); lineTo(9.5f, 9.5f); close()
                }
            })
        )
    }

    // ---- SETTINGS SAMPLES ----
    private val settingsSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("settings_sliders", "Equalizer Sliders", "স্লাইডার্স", AppIcons.SettingsSliders),
            IconSampleDesign("settings_gear", "Studio Gear", "গিয়ার", strokeVec("settings_gear") {
                sPath(1.9f) {
                    circleSub(12f, 12f, 3.2f)
                    circleSub(12f, 12f, 7.2f)
                    moveTo(12f, 2.2f); verticalLineTo(4.8f)
                    moveTo(12f, 19.2f); verticalLineTo(21.8f)
                    moveTo(2.2f, 12f); horizontalLineTo(4.8f)
                    moveTo(19.2f, 12f); horizontalLineTo(21.8f)
                    moveTo(5.1f, 5.1f); lineTo(7f, 7f)
                    moveTo(17f, 17f); lineTo(18.9f, 18.9f)
                    moveTo(18.9f, 5.1f); lineTo(17f, 7f)
                    moveTo(7f, 17f); lineTo(5.1f, 18.9f)
                }
            }),
            IconSampleDesign("settings_nut", "Hex Nut", "হেক্স নাট", strokeVec("settings_nut") {
                sPath(2f) {
                    moveTo(12f, 3f); lineTo(20f, 7.5f); verticalLineTo(16.5f)
                    lineTo(12f, 21f); lineTo(4f, 16.5f); verticalLineTo(7.5f); close()
                    circleSub(12f, 12f, 3.3f)
                }
            }),
            IconSampleDesign("settings_switches", "Toggle Switches", "টগল সুইচ", strokeVec("settings_switches") {
                sPath(1.9f) {
                    roundRectSub(3f, 5f, 21f, 10.5f, 2.7f)
                    circleSub(16.5f, 7.75f, 1.5f)
                    roundRectSub(3f, 13.5f, 21f, 19f, 2.7f)
                    circleSub(7.5f, 16.25f, 1.5f)
                }
            })
        )
    }

    // ---- FOLDER SAMPLES ----
    private val folderSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("folder_classic", "Classic Solid", "ক্লাসিক ফোল্ডার", AppIcons.Folder),
            IconSampleDesign("folder_tab_outline", "Crisp Tabbed", "আউটলাইন ট্যাব", strokeVec("folder_tab_outline") {
                sPath(1.9f) {
                    moveTo(3f, 6.5f); quadTo(3f, 5f, 4.5f, 5f); horizontalLineTo(9.2f); lineTo(11.4f, 7.5f)
                    horizontalLineTo(19.5f); quadTo(21f, 7.5f, 21f, 9f); verticalLineTo(17.5f)
                    quadTo(21f, 19f, 19.5f, 19f); horizontalLineTo(4.5f); quadTo(3f, 19f, 3f, 17.5f); close()
                    moveTo(3.5f, 10.5f); horizontalLineTo(20.5f)
                }
            }),
            IconSampleDesign("folder_binder", "Ring Binder", "নোট বাইন্ডার", strokeVec("folder_binder") {
                sPath(1.9f) {
                    roundRectSub(5f, 3.5f, 19.5f, 20.5f, 2f)
                    moveTo(9f, 3.5f); verticalLineTo(20.5f)
                    moveTo(3.5f, 7.5f); horizontalLineTo(6.5f)
                    moveTo(3.5f, 12f); horizontalLineTo(6.5f)
                    moveTo(3.5f, 16.5f); horizontalLineTo(6.5f)
                    moveTo(12f, 9f); horizontalLineTo(16.5f)
                }
            }),
            IconSampleDesign("folder_open", "Open Pocket", "খোলা ফোল্ডার", strokeVec("folder_open") {
                sPath(1.9f) {
                    moveTo(3f, 17.5f); verticalLineTo(6.5f); quadTo(3f, 5f, 4.5f, 5f)
                    horizontalLineTo(9f); lineTo(11f, 7.5f); horizontalLineTo(18.5f); verticalLineTo(10f)
                    moveTo(3f, 18.5f); lineTo(6f, 11f); horizontalLineTo(21.5f); lineTo(18.5f, 18.5f); close()
                }
            }),
            IconSampleDesign("folder_brief", "Archive Box", "আর্কাইভ বক্স", strokeVec("folder_brief") {
                sPath(1.9f) {
                    roundRectSub(3f, 4.5f, 21f, 8.5f, 1.5f)
                    moveTo(4.5f, 8.5f); verticalLineTo(18.5f); quadTo(4.5f, 20f, 6f, 20f)
                    horizontalLineTo(18f); quadTo(19.5f, 20f, 19.5f, 18.5f); verticalLineTo(8.5f)
                    moveTo(9.5f, 12.5f); horizontalLineTo(14.5f)
                }
            })
        )
    }

    // ---- PDF / FILE SAMPLES ----
    private val pdfSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("pdf_classic", "Ruled Page", "রুল্ড পেজ", AppIcons.Description),
            IconSampleDesign("pdf_folded", "Folded Sheet", "ভাঁজ করা পাতা", strokeVec("pdf_folded") {
                sPath(1.9f) {
                    moveTo(6f, 3f); horizontalLineTo(14f); lineTo(19f, 8f); verticalLineTo(19.5f)
                    quadTo(19f, 21f, 17.5f, 21f); horizontalLineTo(6.5f); quadTo(5f, 21f, 5f, 19.5f); verticalLineTo(4.5f)
                    quadTo(5f, 3f, 6f, 3f)
                    moveTo(14f, 3f); verticalLineTo(8f); horizontalLineTo(19f)
                    moveTo(8.5f, 12.5f); horizontalLineTo(15.5f)
                    moveTo(8.5f, 16f); horizontalLineTo(13.5f)
                }
            }),
            IconSampleDesign("pdf_stack", "Note Stack", "নোট স্ট্যাক", strokeVec("pdf_stack") {
                sPath(1.9f) {
                    roundRectSub(4f, 5.5f, 16.5f, 20.5f, 2f)
                    moveTo(8f, 5.5f); verticalLineTo(3.5f); horizontalLineTo(19.5f); verticalLineTo(17.5f); horizontalLineTo(16.5f)
                    moveTo(7f, 10.5f); horizontalLineTo(13.5f)
                    moveTo(7f, 14.5f); horizontalLineTo(12f)
                }
            }),
            IconSampleDesign("pdf_notebook", "Hardcover Book", "নোটবুক", strokeVec("pdf_notebook") {
                sPath(1.9f) {
                    roundRectSub(5f, 3.5f, 19f, 20.5f, 2f)
                    moveTo(8.5f, 3.5f); verticalLineTo(20.5f)
                    moveTo(11.5f, 8.5f); horizontalLineTo(16f)
                    moveTo(11.5f, 12f); horizontalLineTo(16f)
                }
            })
        )
    }

    // ---- SEARCH SAMPLES ----
    private val searchSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("search_lens", "Classic Loupe", "ম্যাগনিফায়ার", strokeVec("search_lens") {
                sPath(2.1f) {
                    circleSub(10.5f, 10.5f, 6.5f)
                    moveTo(15.5f, 15.5f); lineTo(20.5f, 20.5f)
                }
            }),
            IconSampleDesign("search_radar", "Smart Target", "টার্গেট লেন্স", strokeVec("search_radar") {
                sPath(1.9f) {
                    circleSub(10.5f, 10.5f, 6.5f)
                    circleSub(10.5f, 10.5f, 2.2f)
                    moveTo(15.5f, 15.5f); lineTo(20.5f, 20.5f)
                }
            }),
            IconSampleDesign("search_doc", "Find in Page", "পেজ সার্চ", strokeVec("search_doc") {
                sPath(1.9f) {
                    moveTo(4f, 6f); horizontalLineTo(12f)
                    moveTo(4f, 11f); horizontalLineTo(9.5f)
                    moveTo(4f, 16f); horizontalLineTo(11f)
                    circleSub(15f, 14f, 4f)
                    moveTo(18f, 17f); lineTo(21f, 20f)
                }
            }),
            IconSampleDesign("search_spark", "Instant Finder", "দ্রুত খোঁজ", strokeVec("search_spark") {
                sPath(2f) {
                    circleSub(10f, 10f, 6f)
                    moveTo(14.5f, 14.5f); lineTo(19.5f, 19.5f)
                    moveTo(19f, 4f); verticalLineTo(8f)
                    moveTo(17f, 6f); horizontalLineTo(21f)
                }
            })
        )
    }

    // ---- THEME STORE SAMPLES ----
    private val themeStoreSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("theme_palette", "Color Palette", "রঙের প্যালেট", AppIcons.ColorLens),
            IconSampleDesign("theme_brush", "Paint Brush", "তুলি ব্রাশ", strokeVec("theme_brush") {
                sPath(1.9f) {
                    moveTo(18.5f, 4f); lineTo(10.5f, 12f); lineTo(12f, 13.5f); lineTo(20f, 5.5f); close()
                    moveTo(10.5f, 12f); curveTo(7.5f, 12f, 6f, 14.5f, 6f, 17f)
                    curveTo(6f, 18.2f, 4.5f, 19.5f, 3.5f, 19.5f)
                    curveTo(7f, 20.5f, 11f, 19f, 12f, 15.5f)
                }
            }),
            IconSampleDesign("theme_swatches", "Color Deck", "সোয়াচ কার্ড", strokeVec("theme_swatches") {
                sPath(1.9f) {
                    roundRectSub(4f, 4f, 10f, 20f, 2f)
                    moveTo(10f, 6f); lineTo(15.5f, 7.5f); lineTo(11.5f, 20f)
                    moveTo(14.5f, 10f); lineTo(20f, 13.5f); lineTo(13.5f, 20f)
                    circleSub(7f, 17f, 1.1f)
                }
            }),
            IconSampleDesign("theme_wand", "Magic Style", "ম্যাজিক স্টাইল", strokeVec("theme_wand") {
                sPath(1.9f) {
                    moveTo(4f, 20f); lineTo(14.5f, 9.5f)
                    moveTo(16.5f, 3.5f); verticalLineTo(7.5f); moveTo(14.5f, 5.5f); horizontalLineTo(18.5f)
                    moveTo(9.5f, 4f); verticalLineTo(7f); moveTo(8f, 5.5f); horizontalLineTo(11f)
                    moveTo(19f, 12f); verticalLineTo(15f); moveTo(17.5f, 13.5f); horizontalLineTo(20.5f)
                }
            })
        )
    }

    // ---- SCANNER SAMPLES ----
    private val scannerSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("scan_camera", "Cam Lens", "ক্যামেরা লেন্স", AppIcons.CameraAlt),
            IconSampleDesign("scan_doc_frame", "Doc Frame", "ডক স্ক্যানার", strokeVec("scan_doc_frame") {
                sPath(2f) {
                    moveTo(4f, 8f); verticalLineTo(5f); quadTo(4f, 4f, 5f, 4f); horizontalLineTo(8f)
                    moveTo(16f, 4f); horizontalLineTo(19f); quadTo(20f, 4f, 20f, 5f); verticalLineTo(8f)
                    moveTo(20f, 16f); verticalLineTo(19f); quadTo(20f, 20f, 19f, 20f); horizontalLineTo(16f)
                    moveTo(8f, 20f); horizontalLineTo(5f); quadTo(4f, 20f, 4f, 19f); verticalLineTo(16f)
                    moveTo(5f, 12f); horizontalLineTo(19f)
                }
            }),
            IconSampleDesign("scan_shutter", "Aperture Shutter", "শাটার", strokeVec("scan_shutter") {
                sPath(1.9f) {
                    circleSub(12f, 12f, 8.5f)
                    circleSub(12f, 12f, 3f)
                    moveTo(12f, 3.5f); lineTo(14.8f, 10.5f)
                    moveTo(19.5f, 8f); lineTo(13.5f, 14f)
                    moveTo(12f, 20.5f); lineTo(9.2f, 13.5f)
                    moveTo(4.5f, 16f); lineTo(10.5f, 10f)
                }
            }),
            IconSampleDesign("scan_page", "Laser Sweep", "লেজার স্ক্যান", strokeVec("scan_page") {
                sPath(1.9f) {
                    roundRectSub(5.5f, 3.5f, 18.5f, 20.5f, 2f)
                    moveTo(3f, 12f); horizontalLineTo(21f)
                    moveTo(8.5f, 8f); horizontalLineTo(15.5f)
                    moveTo(8.5f, 16f); horizontalLineTo(13.5f)
                }
            })
        )
    }

    // ---- RECORD SAMPLES ----
    private val recordSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("rec_cam", "Studio Cam", "স্টুডিও ক্যাম", AppIcons.Videocam),
            IconSampleDesign("rec_dot", "Rec Target", "REC ডট", strokeVec("rec_dot") {
                sPath(2f) { circleSub(12f, 12f, 8.5f) }
                fPath { circleSub(12f, 12f, 4.2f) }
            }),
            IconSampleDesign("rec_clapper", "Lecture Slate", "ক্লাস স্লেট", strokeVec("rec_clapper") {
                sPath(1.9f) {
                    roundRectSub(3.5f, 5f, 20.5f, 19.5f, 2f)
                    moveTo(3.5f, 9.5f); horizontalLineTo(20.5f)
                    moveTo(7.5f, 5f); lineTo(9.5f, 9.5f)
                    moveTo(13f, 5f); lineTo(15f, 9.5f)
                    moveTo(10.5f, 12.5f); lineTo(15f, 15f); lineTo(10.5f, 17.5f); close()
                }
            }),
            IconSampleDesign("rec_broadcast", "Live Stream", "লাইভ কাস্ট", strokeVec("rec_broadcast") {
                sPath(1.9f) {
                    circleSub(12f, 12f, 2.5f)
                    moveTo(7.8f, 7.8f); arcTo(6f, 6f, 0f, false, false, 7.8f, 16.2f)
                    moveTo(16.2f, 7.8f); arcTo(6f, 6f, 0f, false, true, 16.2f, 16.2f)
                    moveTo(5f, 5f); arcTo(10f, 10f, 0f, false, false, 5f, 19f)
                    moveTo(19f, 5f); arcTo(10f, 10f, 0f, false, true, 19f, 19f)
                }
            })
        )
    }

    // ---- RECYCLE BIN SAMPLES ----
    private val recycleBinSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("trash_sweep", "Sweep Bin", "সুইপ বিন", AppIcons.DeleteSweep),
            IconSampleDesign("trash_can", "Clean Can", "ক্লিন ট্র্যাশ", strokeVec("trash_can") {
                sPath(1.9f) {
                    moveTo(4.5f, 6.5f); horizontalLineTo(19.5f)
                    moveTo(9f, 6.5f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(6.5f)
                    moveTo(6.5f, 6.5f); lineTo(7.5f, 19.5f); quadTo(7.6f, 20.5f, 8.8f, 20.5f)
                    horizontalLineTo(15.2f); quadTo(16.4f, 20.5f, 16.5f, 19.5f); lineTo(17.5f, 6.5f)
                    moveTo(10f, 10f); verticalLineTo(17f)
                    moveTo(14f, 10f); verticalLineTo(17f)
                }
            }),
            IconSampleDesign("trash_recycle", "Restore Loop", "রিসাইকেল লুপ", strokeVec("trash_recycle") {
                sPath(2f) {
                    moveTo(12f, 4f); lineTo(17.5f, 12f)
                    moveTo(17.5f, 12f); lineTo(15f, 19f); horizontalLineTo(6.5f); lineTo(9.5f, 8f)
                    moveTo(10f, 4f); horizontalLineTo(14f); lineTo(12f, 7f)
                }
            }),
            IconSampleDesign("trash_shred", "Shredder", "শ্রেডার", strokeVec("trash_shred") {
                sPath(1.9f) {
                    roundRectSub(4f, 7f, 20f, 14f, 2f)
                    moveTo(7f, 7f); verticalLineTo(4f); horizontalLineTo(17f); verticalLineTo(7f)
                    moveTo(7f, 14f); verticalLineTo(20f)
                    moveTo(10.5f, 14f); verticalLineTo(19f)
                    moveTo(13.5f, 14f); verticalLineTo(20f)
                    moveTo(17f, 14f); verticalLineTo(19f)
                }
            })
        )
    }

    // ---- BOOKMARK SAMPLES ----
    private val bookmarkSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("bookmark_ribbon", "Classic Ribbon", "রিবন", AppIcons.BookmarkRibbon),
            IconSampleDesign("bookmark_tag", "Flag Tag", "পতাকা ট্যাগ", strokeVec("bookmark_tag") {
                sPath(1.9f) {
                    moveTo(6f, 3.5f); verticalLineTo(20.5f)
                    moveTo(6f, 4.5f); horizontalLineTo(18f); lineTo(15.5f, 9f); lineTo(18f, 13.5f); horizontalLineTo(6f)
                }
            }),
            IconSampleDesign("bookmark_plus", "Quick Pin", "দ্রুত বুকমার্ক", AppIcons.BookmarkAdd),
            IconSampleDesign("bookmark_solid", "Bold Badge", "ভরাট রিবন", AppIcons.Bookmark)
        )
    }

    // ---- PEN SAMPLES ----
    private val penSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("pen_fountain", "Fountain Nib", "ফাউন্টেন নিব", strokeVec("pen_fountain") {
                sPath(1.9f) {
                    moveTo(12f, 3f); lineTo(7.5f, 13f); lineTo(10f, 19f); horizontalLineTo(14f); lineTo(16.5f, 13f); close()
                    moveTo(12f, 3f); verticalLineTo(11f)
                    circleSub(12f, 12.2f, 1.4f)
                    moveTo(8f, 21f); horizontalLineTo(16f)
                }
            }),
            IconSampleDesign("pen_ballpoint", "Classic Pen", "বলপেন", AppIcons.Brush),
            IconSampleDesign("pen_quill", "Feather Quill", "পালক কলম", strokeVec("pen_quill") {
                sPath(1.9f) {
                    moveTo(20f, 4f); curveTo(13f, 4f, 7f, 10f, 4f, 20f)
                    curveTo(10f, 18f, 17f, 13f, 20f, 4f)
                    moveTo(4f, 20f); lineTo(15f, 9f)
                }
            }),
            IconSampleDesign("pen_technical", "CAD Fineliner", "ফাইনলাইনার", strokeVec("pen_technical") {
                sPath(1.9f) {
                    moveTo(15.5f, 3.5f); lineTo(20.5f, 8.5f); lineTo(9f, 20f); lineTo(4f, 20f); verticalLineTo(15f); close()
                    moveTo(13f, 6f); lineTo(18f, 11f)
                    moveTo(7f, 14f); lineTo(10f, 17f)
                }
            })
        )
    }

    // ---- HIGHLIGHTER SAMPLES ----
    private val highlighterSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("hl_chisel", "Chisel Tip", "চিজেল টিপ", AppIcons.HighlighterTool),
            IconSampleDesign("hl_sweep", "Marker Glow", "মার্কার গ্লো", AppIcons.Highlight),
            IconSampleDesign("hl_underline", "Accent Stripe", "আন্ডারলাইন স্ট্রাইপ", strokeVec("hl_underline") {
                sPath(2.2f) {
                    moveTo(6f, 13f); lineTo(15f, 4f); lineTo(19f, 8f); lineTo(10f, 17f); horizontalLineTo(6f); close()
                    moveTo(4f, 20.5f); horizontalLineTo(20f)
                }
            }),
            IconSampleDesign("hl_roller", "Brush Roller", "হাইলাইট ব্রাশ", strokeVec("hl_roller") {
                sPath(1.9f) {
                    roundRectSub(4f, 4f, 17f, 9.5f, 2f)
                    moveTo(17f, 6.75f); horizontalLineTo(19.5f); verticalLineTo(12f); lineTo(11f, 14f); verticalLineTo(20f)
                }
            })
        )
    }

    // ---- ERASER SAMPLES ----
    private val eraserSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("eraser_block", "Rubber Block", "রাবার ব্লক", AppIcons.AutoFixHigh),
            IconSampleDesign("eraser_diagonal", "Bevel Eraser", "কৌণিক ইরেজার", strokeVec("eraser_diagonal") {
                sPath(2f) {
                    moveTo(14f, 4f); lineTo(20f, 10f); lineTo(11f, 19f); horizontalLineTo(6f)
                    lineTo(3.5f, 16.5f); close()
                    moveTo(9f, 9f); lineTo(15f, 15f)
                    moveTo(11f, 19f); horizontalLineTo(20.5f)
                }
            }),
            IconSampleDesign("eraser_wipe", "Clean Sweep", "ক্লিন সুইপ", strokeVec("eraser_wipe") {
                sPath(1.9f) {
                    roundRectSub(5f, 6f, 15f, 18f, 2.2f)
                    moveTo(5f, 13f); horizontalLineTo(15f)
                    moveTo(17.5f, 16.5f); lineTo(20.5f, 19.5f)
                    moveTo(17.5f, 19.5f); lineTo(20.5f, 16.5f)
                }
            }),
            IconSampleDesign("eraser_sponge", "Soft Pad", "সফট প্যাড", strokeVec("eraser_sponge") {
                sPath(1.9f) {
                    roundRectSub(4f, 7f, 20f, 17f, 4f)
                    moveTo(11f, 7f); verticalLineTo(17f)
                    moveTo(4f, 20f); horizontalLineTo(20f)
                }
            })
        )
    }

    // ---- TEXT SAMPLES ----
    private val textSamples: List<IconSampleDesign> by lazy {
        listOf(
            IconSampleDesign("text_serif", "Classic Tt", "ক্লাসিক Tt", AppIcons.TextFields),
            IconSampleDesign("text_box", "Framed Text", "টেক্সট বক্স", strokeVec("text_box") {
                sPath(1.9f) {
                    roundRectSub(3.5f, 4.5f, 20.5f, 19.5f, 2.5f)
                    moveTo(7.5f, 9f); horizontalLineTo(16.5f)
                    moveTo(12f, 9f); verticalLineTo(16.5f)
                }
            }),
            IconSampleDesign("text_paragraph", "Article Lines", "আর্টিকেল", strokeVec("text_paragraph") {
                sPath(1.9f) {
                    moveTo(4f, 6f); horizontalLineTo(20f)
                    moveTo(4f, 10.5f); horizontalLineTo(14f)
                    moveTo(4f, 15f); horizontalLineTo(18f)
                    moveTo(4f, 19.5f); horizontalLineTo(12f)
                }
            }),
            IconSampleDesign("text_bangla_a", "Aa Typography", "Aa টাইপো", strokeVec("text_bangla_a") {
                sPath(2f) {
                    moveTo(4f, 18f); lineTo(8.5f, 6f); lineTo(13f, 18f)
                    moveTo(5.5f, 14f); horizontalLineTo(11.5f)
                    circleSub(17.2f, 14.8f, 3.2f)
                    moveTo(20.4f, 11.6f); verticalLineTo(18f)
                }
            })
        )
    }

    fun samplesFor(slot: SlateIconSlot): List<IconSampleDesign> = when (slot) {
        SlateIconSlot.HOME -> homeSamples
        SlateIconSlot.RECENT -> recentSamples
        SlateIconSlot.FAVORITES -> favoritesSamples
        SlateIconSlot.SETTINGS -> settingsSamples
        SlateIconSlot.FOLDER -> folderSamples
        SlateIconSlot.PDF_FILE -> pdfSamples
        SlateIconSlot.SEARCH -> searchSamples
        SlateIconSlot.THEME_STORE -> themeStoreSamples
        SlateIconSlot.SCANNER -> scannerSamples
        SlateIconSlot.RECORD -> recordSamples
        SlateIconSlot.RECYCLE_BIN -> recycleBinSamples
        SlateIconSlot.BOOKMARK -> bookmarkSamples
        SlateIconSlot.PEN -> penSamples
        SlateIconSlot.HIGHLIGHTER -> highlighterSamples
        SlateIconSlot.ERASER -> eraserSamples
        SlateIconSlot.TEXT -> textSamples
    }

    fun resolveSlotVector(
        slot: SlateIconSlot,
        overrides: Map<SlateIconSlot, String>,
        fallback: ImageVector? = null
    ): ImageVector {
        val chosenId = overrides[slot] ?: return fallback ?: samplesFor(slot).first().vector
        return samplesFor(slot).find { it.id == chosenId }?.vector ?: fallback ?: samplesFor(slot).first().vector
    }

    fun inferSlotFor(vector: ImageVector): SlateIconSlot? = when {
        vector === AppIcons.Folder || vector === AppIcons.CreateNewFolder -> SlateIconSlot.FOLDER
        vector === AppIcons.Description -> SlateIconSlot.PDF_FILE
        vector === AppIcons.NavHomeOutline || vector === Icons.Default.Home -> SlateIconSlot.HOME
        vector === AppIcons.NavRecentClock -> SlateIconSlot.RECENT
        vector === AppIcons.NavStarOutline || vector === AppIcons.StarBorder ||
            vector === AppIcons.StarFilled || vector === Icons.Default.Star -> SlateIconSlot.FAVORITES
        vector === AppIcons.SettingsSliders || vector === Icons.Default.Settings -> SlateIconSlot.SETTINGS
        vector === Icons.Default.Search -> SlateIconSlot.SEARCH
        vector === AppIcons.ColorLens -> SlateIconSlot.THEME_STORE
        vector === AppIcons.CameraAlt -> SlateIconSlot.SCANNER
        vector === AppIcons.Videocam -> SlateIconSlot.RECORD
        vector === AppIcons.DeleteSweep -> SlateIconSlot.RECYCLE_BIN
        vector === AppIcons.Bookmark || vector === AppIcons.BookmarkAdd ||
            vector === AppIcons.BookmarkRibbon -> SlateIconSlot.BOOKMARK
        vector === AppIcons.Brush -> SlateIconSlot.PEN
        vector === AppIcons.Highlight || vector === AppIcons.HighlighterTool -> SlateIconSlot.HIGHLIGHTER
        vector === AppIcons.AutoFixHigh -> SlateIconSlot.ERASER
        vector === AppIcons.TextFields -> SlateIconSlot.TEXT
        else -> null
    }
}
