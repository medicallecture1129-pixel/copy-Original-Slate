package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.model.HighlighterMode
import com.example.model.PenStyle
import com.example.model.ShapeKind
import com.example.model.TextFontChoice
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class EditorToolSampleDesign(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val previewKind: SlateToolIconKind
) {
    fun localizedName(isBn: Boolean): String = if (isBn) nameBn else nameEn
}

object EditorToolSampleCatalog {
    fun slotFor(kind: SlateToolIconKind): EditorToolbarIconSlot? = when (kind) {
        SlateToolIconKind.HAND_PAN -> EditorToolbarIconSlot.HAND_PAN
        SlateToolIconKind.SELECT_BOX -> EditorToolbarIconSlot.SELECT_BOX
        SlateToolIconKind.SELECT_LASSO -> EditorToolbarIconSlot.SELECT_LASSO
        SlateToolIconKind.SELECT_STROKE -> EditorToolbarIconSlot.SELECT_STROKE
        SlateToolIconKind.PEN_BALLPOINT -> EditorToolbarIconSlot.PEN_BALLPOINT
        SlateToolIconKind.PEN_HARD_TIP -> EditorToolbarIconSlot.PEN_HARD_TIP
        SlateToolIconKind.PEN_FOUNTAIN -> EditorToolbarIconSlot.PEN_FOUNTAIN
        SlateToolIconKind.PEN_PENCIL -> EditorToolbarIconSlot.PEN_PENCIL
        SlateToolIconKind.PEN_MARKER -> EditorToolbarIconSlot.PEN_MARKER
        SlateToolIconKind.PEN_BRUSH -> EditorToolbarIconSlot.PEN_BRUSH
        SlateToolIconKind.PEN_CALLIGRAPHY -> EditorToolbarIconSlot.PEN_CALLIGRAPHY
        SlateToolIconKind.HIGHLIGHTER -> EditorToolbarIconSlot.HIGHLIGHTER
        SlateToolIconKind.HL_FREEHAND -> EditorToolbarIconSlot.HIGHLIGHTER_FREEHAND
        SlateToolIconKind.HL_STRAIGHT -> EditorToolbarIconSlot.HIGHLIGHTER_STRAIGHT
        SlateToolIconKind.HL_TEXT_SNAP -> EditorToolbarIconSlot.HIGHLIGHTER_TEXT_SNAP
        SlateToolIconKind.HL_UNDERLINE -> EditorToolbarIconSlot.HIGHLIGHTER_UNDERLINE
        SlateToolIconKind.HL_STRIKEOUT -> EditorToolbarIconSlot.HIGHLIGHTER_STRIKEOUT
        SlateToolIconKind.HL_SQUIGGLY -> EditorToolbarIconSlot.HIGHLIGHTER_SQUIGGLY
        SlateToolIconKind.HL_WAVE -> EditorToolbarIconSlot.HIGHLIGHTER_WAVE
        SlateToolIconKind.ERASER_STROKE -> EditorToolbarIconSlot.ERASER_STROKE
        SlateToolIconKind.ERASER_PIXEL -> EditorToolbarIconSlot.ERASER_PIXEL
        SlateToolIconKind.LASER_POINTER -> EditorToolbarIconSlot.LASER
        SlateToolIconKind.TEXT_STYLE -> EditorToolbarIconSlot.TEXT
        SlateToolIconKind.SHAPES_DEFAULT -> EditorToolbarIconSlot.SHAPES
        SlateToolIconKind.INSERT_PLUS -> EditorToolbarIconSlot.INSERT
        SlateToolIconKind.INSERT_STICKY_NOTE -> EditorToolbarIconSlot.INSERT_STICKY_NOTE
        SlateToolIconKind.INSERT_IMAGE -> EditorToolbarIconSlot.INSERT_IMAGE
        SlateToolIconKind.INSERT_SIGNATURE -> EditorToolbarIconSlot.INSERT_SIGNATURE
        SlateToolIconKind.INSERT_STAMP -> EditorToolbarIconSlot.INSERT_STAMP
        SlateToolIconKind.INSERT_STICKER -> EditorToolbarIconSlot.INSERT_STICKER
        SlateToolIconKind.INSERT_LINK -> EditorToolbarIconSlot.INSERT_LINK
        SlateToolIconKind.INSERT_VOICE_NOTE -> EditorToolbarIconSlot.INSERT_VOICE_NOTE
        SlateToolIconKind.TREASURE_BOX -> EditorToolbarIconSlot.TREASURE_BOX
        SlateToolIconKind.UNDO_ARROW -> EditorToolbarIconSlot.UNDO
        SlateToolIconKind.REDO_ARROW -> EditorToolbarIconSlot.REDO
        SlateToolIconKind.ADD_PAGE -> EditorToolbarIconSlot.ADD_PAGE
        SlateToolIconKind.THUMBNAILS_SIDEBAR -> EditorToolbarIconSlot.THUMBNAILS
        SlateToolIconKind.FULLSCREEN_EXPAND -> EditorToolbarIconSlot.FULLSCREEN
        SlateToolIconKind.MORE_MENU -> EditorToolbarIconSlot.MORE
        else -> null
    }

    fun samplesFor(slot: EditorToolbarIconSlot): List<EditorToolSampleDesign> = when (slot) {
        EditorToolbarIconSlot.HAND_PAN -> listOf(
            EditorToolSampleDesign("pan_open_palm", "Warm Tactile Palm", "Warm Tactile Palm", SlateToolIconKind.HAND_PAN),
            EditorToolSampleDesign("pan_grab_hand", "Violet Drag Grab", "Violet Drag Grab", SlateToolIconKind.HAND_PAN),
            EditorToolSampleDesign("pan_move_arrows", "4-Way Move Compass", "4-Way Move Compass", SlateToolIconKind.HAND_PAN),
            EditorToolSampleDesign("pan_touch_glide", "Sky Touch Glide", "Sky Touch Glide", SlateToolIconKind.HAND_PAN)
        )
        EditorToolbarIconSlot.SELECT,
        EditorToolbarIconSlot.SELECT_BOX -> listOf(
            EditorToolSampleDesign("sel_marquee", "Blue Box Marquee", "Blue Box Marquee", SlateToolIconKind.SELECT_BOX),
            EditorToolSampleDesign("sel_corner_brackets", "Emerald Target Box", "Emerald Target Box", SlateToolIconKind.SELECT_BOX),
            EditorToolSampleDesign("sel_magic_spark", "Amber Magic Spark", "Amber Magic Spark", SlateToolIconKind.SELECT_BOX),
            EditorToolSampleDesign("sel_cursor_pointer", "Precision Pointer", "Precision Pointer", SlateToolIconKind.SELECT_BOX)
        )
        EditorToolbarIconSlot.SELECT_LASSO -> listOf(
            EditorToolSampleDesign("sel_lasso_violet", "Violet Lasso Loop", "Violet Lasso Loop", SlateToolIconKind.SELECT_LASSO),
            EditorToolSampleDesign("sel_lasso_rose", "Rose Freehand Ribbon", "Rose Freehand Ribbon", SlateToolIconKind.SELECT_LASSO),
            EditorToolSampleDesign("sel_lasso_cyan", "Cyan Orbit Ring", "Cyan Orbit Ring", SlateToolIconKind.SELECT_LASSO),
            EditorToolSampleDesign("sel_lasso_solid", "Crisp Emerald Loop", "Crisp Emerald Loop", SlateToolIconKind.SELECT_LASSO)
        )
        EditorToolbarIconSlot.SELECT_STROKE -> listOf(
            EditorToolSampleDesign("sel_stroke_amber", "Amber Stroke Wand", "Amber Stroke Wand", SlateToolIconKind.SELECT_STROKE),
            EditorToolSampleDesign("sel_stroke_sky", "Sky Vector Wave", "Sky Vector Wave", SlateToolIconKind.SELECT_STROKE),
            EditorToolSampleDesign("sel_stroke_spark", "Magic Spark Slash", "Magic Spark Slash", SlateToolIconKind.SELECT_STROKE),
            EditorToolSampleDesign("sel_stroke_dash", "Dashed Curve Cut", "Dashed Curve Cut", SlateToolIconKind.SELECT_STROKE)
        )
        EditorToolbarIconSlot.PEN,
        EditorToolbarIconSlot.PEN_FOUNTAIN -> listOf(
            EditorToolSampleDesign("pen_classic_nib", "Gold Fountain Nib", "Gold Fountain Nib", SlateToolIconKind.PEN_FOUNTAIN),
            EditorToolSampleDesign("pen_grip_banded", "Executive Gold Ring", "Executive Gold Ring", SlateToolIconKind.PEN_FOUNTAIN),
            EditorToolSampleDesign("pen_hex_architect", "Drafting Fineliner", "Drafting Fineliner", SlateToolIconKind.PEN_FOUNTAIN),
            EditorToolSampleDesign("pen_minimal_needle", "Violet Quill Ink", "Violet Quill Ink", SlateToolIconKind.PEN_FOUNTAIN)
        )
        EditorToolbarIconSlot.PEN_BALLPOINT -> listOf(
            EditorToolSampleDesign("pen_bp_blue", "Classic Blue Gel", "Classic Blue Gel", SlateToolIconKind.PEN_BALLPOINT),
            EditorToolSampleDesign("pen_bp_gold", "Executive Gold Trim", "Executive Gold Trim", SlateToolIconKind.PEN_BALLPOINT),
            EditorToolSampleDesign("pen_bp_hex", "Tech Hex Ballpoint", "Tech Hex Ballpoint", SlateToolIconKind.PEN_BALLPOINT),
            EditorToolSampleDesign("pen_bp_slim", "Minimal Needle Gel", "Minimal Needle Gel", SlateToolIconKind.PEN_BALLPOINT)
        )
        EditorToolbarIconSlot.PEN_HARD_TIP -> listOf(
            EditorToolSampleDesign("pen_ht_fineliner", "Architectural 0.4", "Architectural 0.4", SlateToolIconKind.PEN_HARD_TIP),
            EditorToolSampleDesign("pen_ht_gold", "Brass Sleeve Tip", "Brass Sleeve Tip", SlateToolIconKind.PEN_HARD_TIP),
            EditorToolSampleDesign("pen_ht_blueprint", "Blueprint Technical", "Blueprint Technical", SlateToolIconKind.PEN_HARD_TIP),
            EditorToolSampleDesign("pen_ht_minimal", "Ultra Fine Needle", "Ultra Fine Needle", SlateToolIconKind.PEN_HARD_TIP)
        )
        EditorToolbarIconSlot.PEN_PENCIL -> listOf(
            EditorToolSampleDesign("pen_pc_graphite", "Classic Yellow HB", "Classic Yellow HB", SlateToolIconKind.PEN_PENCIL),
            EditorToolSampleDesign("pen_pc_charcoal", "Charcoal Slate", "Charcoal Slate", SlateToolIconKind.PEN_PENCIL),
            EditorToolSampleDesign("pen_pc_pastel", "Mint Mechanical", "Mint Mechanical", SlateToolIconKind.PEN_PENCIL),
            EditorToolSampleDesign("pen_pc_crimson", "Warm Coral 2B", "Warm Coral 2B", SlateToolIconKind.PEN_PENCIL)
        )
        EditorToolbarIconSlot.PEN_MARKER -> listOf(
            EditorToolSampleDesign("pen_mk_bold", "Studio Chisel Bold", "Studio Chisel Bold", SlateToolIconKind.PEN_MARKER),
            EditorToolSampleDesign("pen_mk_aqua", "Cyan Broad Poster", "Cyan Broad Poster", SlateToolIconKind.PEN_MARKER),
            EditorToolSampleDesign("pen_mk_coral", "Coral Paint Marker", "Coral Paint Marker", SlateToolIconKind.PEN_MARKER),
            EditorToolSampleDesign("pen_mk_amber", "Gold Craft Marker", "Gold Craft Marker", SlateToolIconKind.PEN_MARKER)
        )
        EditorToolbarIconSlot.PEN_BRUSH -> listOf(
            EditorToolSampleDesign("pen_br_watercolor", "Sumi Ink Plume", "Sumi Ink Plume", SlateToolIconKind.PEN_BRUSH),
            EditorToolSampleDesign("pen_br_bamboo", "Bamboo Soft Tip", "Bamboo Soft Tip", SlateToolIconKind.PEN_BRUSH),
            EditorToolSampleDesign("pen_br_rose", "Sakura Rose Brush", "Sakura Rose Brush", SlateToolIconKind.PEN_BRUSH),
            EditorToolSampleDesign("pen_br_teal", "Aqua Wash Brush", "Aqua Wash Brush", SlateToolIconKind.PEN_BRUSH)
        )
        EditorToolbarIconSlot.PEN_CALLIGRAPHY -> listOf(
            EditorToolSampleDesign("pen_cg_quill", "Gold Italic Nib", "Gold Italic Nib", SlateToolIconKind.PEN_CALLIGRAPHY),
            EditorToolSampleDesign("pen_cg_feather", "Violet Feather Quill", "Violet Feather Quill", SlateToolIconKind.PEN_CALLIGRAPHY),
            EditorToolSampleDesign("pen_cg_ebony", "Broad Ebony Chisel", "Broad Ebony Chisel", SlateToolIconKind.PEN_CALLIGRAPHY),
            EditorToolSampleDesign("pen_cg_emerald", "Emerald Reed Pen", "Emerald Reed Pen", SlateToolIconKind.PEN_CALLIGRAPHY)
        )
        EditorToolbarIconSlot.HIGHLIGHTER -> listOf(
            EditorToolSampleDesign("hl_chisel", "Fluorescent Chisel", "Fluorescent Chisel", SlateToolIconKind.HIGHLIGHTER),
            EditorToolSampleDesign("hl_broad_wave", "Aqua Broad Wave", "Aqua Broad Wave", SlateToolIconKind.HIGHLIGHTER),
            EditorToolSampleDesign("hl_dual_cap", "Coral Rose Glow", "Coral Rose Glow", SlateToolIconKind.HIGHLIGHTER),
            EditorToolSampleDesign("hl_slim_neon", "Mint Text Snapper", "Mint Text Snapper", SlateToolIconKind.HIGHLIGHTER)
        )
        EditorToolbarIconSlot.HIGHLIGHTER_FREEHAND -> listOf(
            EditorToolSampleDesign("hl_freehand_classic", "Classic Neon Chisel", "Classic Neon Chisel", SlateToolIconKind.HL_FREEHAND),
            EditorToolSampleDesign("hl_freehand_wave", "Fluid Brush Glow", "Fluid Brush Glow", SlateToolIconKind.HL_FREEHAND),
            EditorToolSampleDesign("hl_freehand_glow", "Dual Band Marker", "Dual Band Marker", SlateToolIconKind.HL_FREEHAND),
            EditorToolSampleDesign("hl_freehand_marker", "Slim Pastel Ribbon", "Slim Pastel Ribbon", SlateToolIconKind.HL_FREEHAND)
        )
        EditorToolbarIconSlot.HIGHLIGHTER_STRAIGHT -> listOf(
            EditorToolSampleDesign("hl_straight_ruler", "Laser Edge Strip", "Laser Edge Strip", SlateToolIconKind.HL_STRAIGHT),
            EditorToolSampleDesign("hl_straight_bar", "Architectural Bar", "Architectural Bar", SlateToolIconKind.HL_STRAIGHT),
            EditorToolSampleDesign("hl_straight_dual", "Twin Parallel Guide", "Twin Parallel Guide", SlateToolIconKind.HL_STRAIGHT),
            EditorToolSampleDesign("hl_straight_glow", "Neon Ruler Snap", "Neon Ruler Snap", SlateToolIconKind.HL_STRAIGHT)
        )
        EditorToolbarIconSlot.HIGHLIGHTER_TEXT_SNAP -> listOf(
            EditorToolSampleDesign("hl_snap_text", "Smart Text Block", "Smart Text Block", SlateToolIconKind.HL_TEXT_SNAP),
            EditorToolSampleDesign("hl_snap_bracket", "Target Bracket Glow", "Target Bracket Glow", SlateToolIconKind.HL_TEXT_SNAP),
            EditorToolSampleDesign("hl_snap_emerald", "Mint Line Snapper", "Mint Line Snapper", SlateToolIconKind.HL_TEXT_SNAP),
            EditorToolSampleDesign("hl_snap_pill", "Soft Capsule Band", "Soft Capsule Band", SlateToolIconKind.HL_TEXT_SNAP)
        )
        EditorToolbarIconSlot.HIGHLIGHTER_UNDERLINE -> listOf(
            EditorToolSampleDesign("hl_under_clean", "Crisp Solid Rule", "Crisp Solid Rule", SlateToolIconKind.HL_UNDERLINE),
            EditorToolSampleDesign("hl_under_double", "Editorial Double Line", "Editorial Double Line", SlateToolIconKind.HL_UNDERLINE),
            EditorToolSampleDesign("hl_under_glow", "Luminous Under-Glow", "Luminous Under-Glow", SlateToolIconKind.HL_UNDERLINE),
            EditorToolSampleDesign("hl_under_accent", "Callout Bracket Rule", "Callout Bracket Rule", SlateToolIconKind.HL_UNDERLINE)
        )
        EditorToolbarIconSlot.HIGHLIGHTER_STRIKEOUT -> listOf(
            EditorToolSampleDesign("hl_strike_crimson", "Sharp Cross-Out", "Sharp Cross-Out", SlateToolIconKind.HL_STRIKEOUT),
            EditorToolSampleDesign("hl_strike_dual", "Double Redaction Cut", "Double Redaction Cut", SlateToolIconKind.HL_STRIKEOUT),
            EditorToolSampleDesign("hl_strike_dash", "Dashed Editorial Cut", "Dashed Editorial Cut", SlateToolIconKind.HL_STRIKEOUT),
            EditorToolSampleDesign("hl_strike_bold", "Heavy Mask Bar", "Heavy Mask Bar", SlateToolIconKind.HL_STRIKEOUT)
        )
        EditorToolbarIconSlot.HIGHLIGHTER_SQUIGGLY -> listOf(
            EditorToolSampleDesign("hl_squiggly_teal", "Sharp Zigzag Note", "Sharp Zigzag Note", SlateToolIconKind.HL_SQUIGGLY),
            EditorToolSampleDesign("hl_squiggly_violet", "Proofread Violet Zip", "Proofread Violet Zip", SlateToolIconKind.HL_SQUIGGLY),
            EditorToolSampleDesign("hl_squiggly_amber", "Warm Amber Stitch", "Warm Amber Stitch", SlateToolIconKind.HL_SQUIGGLY),
            EditorToolSampleDesign("hl_squiggly_dense", "Tight Fine Zigzag", "Tight Fine Zigzag", SlateToolIconKind.HL_SQUIGGLY)
        )
        EditorToolbarIconSlot.HIGHLIGHTER_WAVE -> listOf(
            EditorToolSampleDesign("hl_wave_ocean", "Silk Ocean Sine", "Silk Ocean Sine", SlateToolIconKind.HL_WAVE),
            EditorToolSampleDesign("hl_wave_rose", "Ribbon Petal Wave", "Ribbon Petal Wave", SlateToolIconKind.HL_WAVE),
            EditorToolSampleDesign("hl_wave_emerald", "Smooth Mint Curve", "Smooth Mint Curve", SlateToolIconKind.HL_WAVE),
            EditorToolSampleDesign("hl_wave_neon", "Luminous Double Wave", "Luminous Double Wave", SlateToolIconKind.HL_WAVE)
        )
        EditorToolbarIconSlot.ERASER,
        EditorToolbarIconSlot.ERASER_STROKE -> listOf(
            EditorToolSampleDesign("era_block", "Pink & Blue Rubber", "Pink & Blue Rubber", SlateToolIconKind.ERASER_STROKE),
            EditorToolSampleDesign("era_angled_wedge", "Coral Wedged Tip", "Coral Wedged Tip", SlateToolIconKind.ERASER_STROKE),
            EditorToolSampleDesign("era_brush_sweep", "Dust Sweep Brush", "Dust Sweep Brush", SlateToolIconKind.ERASER_STROKE),
            EditorToolSampleDesign("era_grid_clean", "Mint Precision Clean", "Mint Precision Clean", SlateToolIconKind.ERASER_STROKE)
        )
        EditorToolbarIconSlot.ERASER_PIXEL -> listOf(
            EditorToolSampleDesign("era_px_grid", "Pixel Checker Wipe", "Pixel Checker Wipe", SlateToolIconKind.ERASER_PIXEL),
            EditorToolSampleDesign("era_px_vinyl", "Teal Vinyl Sleeve", "Teal Vinyl Sleeve", SlateToolIconKind.ERASER_PIXEL),
            EditorToolSampleDesign("era_px_spark", "Violet Spark Erase", "Violet Spark Erase", SlateToolIconKind.ERASER_PIXEL),
            EditorToolSampleDesign("era_px_mint", "Mint Micro Eraser", "Mint Micro Eraser", SlateToolIconKind.ERASER_PIXEL)
        )
        EditorToolbarIconSlot.LASER -> listOf(
            EditorToolSampleDesign("las_wand", "Ruby Beam Wand", "Ruby Beam Wand", SlateToolIconKind.LASER_POINTER),
            EditorToolSampleDesign("las_crosshair", "Emerald Target Dot", "Emerald Target Dot", SlateToolIconKind.LASER_POINTER),
            EditorToolSampleDesign("las_comet", "Amber Halo Trail", "Amber Halo Trail", SlateToolIconKind.LASER_POINTER),
            EditorToolSampleDesign("las_orb", "Cyan Laser Pulse", "Cyan Laser Pulse", SlateToolIconKind.LASER_POINTER)
        )
        EditorToolbarIconSlot.TEXT -> listOf(
            EditorToolSampleDesign("txt_dashed", "Amber Cursor Box", "Amber Cursor Box", SlateToolIconKind.TEXT_STYLE),
            EditorToolSampleDesign("txt_solid_card", "Emerald Modern Aa", "Emerald Modern Aa", SlateToolIconKind.TEXT_STYLE),
            EditorToolSampleDesign("txt_serif_badge", "Editorial Serif T", "Editorial Serif T", SlateToolIconKind.TEXT_STYLE),
            EditorToolSampleDesign("txt_cursor_bar", "Violet Ribbon T|", "Violet Ribbon T|", SlateToolIconKind.TEXT_STYLE)
        )
        EditorToolbarIconSlot.SHAPES -> listOf(
            EditorToolSampleDesign("shp_trio", "Color Trio Shapes", "Color Trio Shapes", SlateToolIconKind.SHAPES_DEFAULT),
            EditorToolSampleDesign("shp_nested_geo", "Hex & Orbit", "Hex & Orbit", SlateToolIconKind.SHAPES_DEFAULT),
            EditorToolSampleDesign("shp_ruler_angle", "Set Square Ruler", "Set Square Ruler", SlateToolIconKind.SHAPES_DEFAULT),
            EditorToolSampleDesign("shp_3d_cube", "3D Cube Prism", "3D Cube Prism", SlateToolIconKind.SHAPES_DEFAULT)
        )
        EditorToolbarIconSlot.INSERT -> listOf(
            EditorToolSampleDesign("ins_badge", "Sticky Note & Media", "Sticky Note & Media", SlateToolIconKind.INSERT_PLUS),
            EditorToolSampleDesign("ins_grid_plus", "4-Tile Plus Grid", "4-Tile Plus Grid", SlateToolIconKind.INSERT_PLUS),
            EditorToolSampleDesign("ins_layer_stack", "Image Layer Stack", "Image Layer Stack", SlateToolIconKind.INSERT_PLUS),
            EditorToolSampleDesign("ins_clean_ring", "Emerald Plus Ring", "Emerald Plus Ring", SlateToolIconKind.INSERT_PLUS)
        )
        EditorToolbarIconSlot.INSERT_STICKY_NOTE -> listOf(
            EditorToolSampleDesign("ins_sticky_amber", "Sunny Canary Note", "Sunny Canary Note", SlateToolIconKind.INSERT_STICKY_NOTE),
            EditorToolSampleDesign("ins_sticky_mint", "Fresh Mint Memo", "Fresh Mint Memo", SlateToolIconKind.INSERT_STICKY_NOTE),
            EditorToolSampleDesign("ins_sticky_pink", "Sakura Rose Card", "Sakura Rose Card", SlateToolIconKind.INSERT_STICKY_NOTE),
            EditorToolSampleDesign("ins_sticky_sky", "Sky Tabbed Note", "Sky Tabbed Note", SlateToolIconKind.INSERT_STICKY_NOTE)
        )
        EditorToolbarIconSlot.INSERT_IMAGE -> listOf(
            EditorToolSampleDesign("ins_img_sunset", "Sky Sunset Frame", "Sky Sunset Frame", SlateToolIconKind.INSERT_IMAGE),
            EditorToolSampleDesign("ins_img_polaroid", "Classic Polaroid Snap", "Classic Polaroid Snap", SlateToolIconKind.INSERT_IMAGE),
            EditorToolSampleDesign("ins_img_emerald", "Emerald Landscape", "Emerald Landscape", SlateToolIconKind.INSERT_IMAGE),
            EditorToolSampleDesign("ins_img_gallery", "Dual Photo Stack", "Dual Photo Stack", SlateToolIconKind.INSERT_IMAGE)
        )
        EditorToolbarIconSlot.INSERT_SIGNATURE -> listOf(
            EditorToolSampleDesign("ins_sig_ink", "Emerald Quill Sign", "Emerald Quill Sign", SlateToolIconKind.INSERT_SIGNATURE),
            EditorToolSampleDesign("ins_sig_gold", "Executive Gold Nib", "Executive Gold Nib", SlateToolIconKind.INSERT_SIGNATURE),
            EditorToolSampleDesign("ins_sig_violet", "Violet Flourish Line", "Violet Flourish Line", SlateToolIconKind.INSERT_SIGNATURE),
            EditorToolSampleDesign("ins_sig_scroll", "Verified Sign Box", "Verified Sign Box", SlateToolIconKind.INSERT_SIGNATURE)
        )
        EditorToolbarIconSlot.INSERT_STAMP -> listOf(
            EditorToolSampleDesign("ins_stamp_teal", "Crimson Rubber Pad", "Crimson Rubber Pad", SlateToolIconKind.INSERT_STAMP),
            EditorToolSampleDesign("ins_stamp_crimson", "Approved Ribbon Seal", "Approved Ribbon Seal", SlateToolIconKind.INSERT_STAMP),
            EditorToolSampleDesign("ins_stamp_star", "Gold Crest Medallion", "Gold Crest Medallion", SlateToolIconKind.INSERT_STAMP),
            EditorToolSampleDesign("ins_stamp_royal", "Royal Blue Press", "Royal Blue Press", SlateToolIconKind.INSERT_STAMP)
        )
        EditorToolbarIconSlot.INSERT_STICKER -> listOf(
            EditorToolSampleDesign("ins_sticker_smile", "Amber Star Peel", "Amber Star Peel", SlateToolIconKind.INSERT_STICKER),
            EditorToolSampleDesign("ins_sticker_sparkle", "Mint Sparkle Badge", "Mint Sparkle Badge", SlateToolIconKind.INSERT_STICKER),
            EditorToolSampleDesign("ins_sticker_heart", "Rose Heart Tag", "Rose Heart Tag", SlateToolIconKind.INSERT_STICKER),
            EditorToolSampleDesign("ins_sticker_rocket", "Cobalt Flame Badge", "Cobalt Flame Badge", SlateToolIconKind.INSERT_STICKER)
        )
        EditorToolbarIconSlot.INSERT_LINK -> listOf(
            EditorToolSampleDesign("ins_link_blue", "Sky Chain Bridge", "Sky Chain Bridge", SlateToolIconKind.INSERT_LINK),
            EditorToolSampleDesign("ins_link_emerald", "Emerald Anchor Link", "Emerald Anchor Link", SlateToolIconKind.INSERT_LINK),
            EditorToolSampleDesign("ins_link_chain", "Violet Double Loop", "Violet Double Loop", SlateToolIconKind.INSERT_LINK),
            EditorToolSampleDesign("ins_link_portal", "Amber Jump Portal", "Amber Jump Portal", SlateToolIconKind.INSERT_LINK)
        )
        EditorToolbarIconSlot.INSERT_VOICE_NOTE -> listOf(
            EditorToolSampleDesign("ins_voice_rose", "Emerald Studio Mic", "Emerald Studio Mic", SlateToolIconKind.INSERT_VOICE_NOTE),
            EditorToolSampleDesign("ins_voice_teal", "Audio Wave Bubble", "Audio Wave Bubble", SlateToolIconKind.INSERT_VOICE_NOTE),
            EditorToolSampleDesign("ins_voice_violet", "Podcast Violet Mic", "Podcast Violet Mic", SlateToolIconKind.INSERT_VOICE_NOTE),
            EditorToolSampleDesign("ins_voice_amber", "Warm EQ Equalizer", "Warm EQ Equalizer", SlateToolIconKind.INSERT_VOICE_NOTE)
        )
        EditorToolbarIconSlot.TREASURE_BOX -> listOf(
            EditorToolSampleDesign("tr_chest", "Golden Clasp Chest", "Golden Clasp Chest", SlateToolIconKind.TREASURE_BOX),
            EditorToolSampleDesign("tr_briefcase", "Science Formula Kit", "Science Formula Kit", SlateToolIconKind.TREASURE_BOX),
            EditorToolSampleDesign("tr_vault_gem", "Violet Star Vault", "Violet Star Vault", SlateToolIconKind.TREASURE_BOX),
            EditorToolSampleDesign("tr_drawer_grid", "Pro Geometry Case", "Pro Geometry Case", SlateToolIconKind.TREASURE_BOX)
        )
        EditorToolbarIconSlot.UNDO -> listOf(
            EditorToolSampleDesign("undo_sky", "Sky Curved Arrow", "Sky Curved Arrow", SlateToolIconKind.UNDO_ARROW),
            EditorToolSampleDesign("undo_emerald", "Emerald Loop Back", "Emerald Loop Back", SlateToolIconKind.UNDO_ARROW),
            EditorToolSampleDesign("undo_amber", "Amber Step Back", "Amber Step Back", SlateToolIconKind.UNDO_ARROW),
            EditorToolSampleDesign("undo_violet", "Violet Pill Arrow", "Violet Pill Arrow", SlateToolIconKind.UNDO_ARROW)
        )
        EditorToolbarIconSlot.REDO -> listOf(
            EditorToolSampleDesign("redo_sky", "Sky Forward Arrow", "Sky Forward Arrow", SlateToolIconKind.REDO_ARROW),
            EditorToolSampleDesign("redo_emerald", "Emerald Loop Next", "Emerald Loop Next", SlateToolIconKind.REDO_ARROW),
            EditorToolSampleDesign("redo_amber", "Amber Step Next", "Amber Step Next", SlateToolIconKind.REDO_ARROW),
            EditorToolSampleDesign("redo_violet", "Violet Pill Next", "Violet Pill Next", SlateToolIconKind.REDO_ARROW)
        )
        EditorToolbarIconSlot.ADD_PAGE -> listOf(
            EditorToolSampleDesign("pg_fold", "Mint Sheet +", "Mint Sheet +", SlateToolIconKind.ADD_PAGE),
            EditorToolSampleDesign("pg_stack", "Amber Stacked +", "Amber Stacked +", SlateToolIconKind.ADD_PAGE),
            EditorToolSampleDesign("pg_ruled_pad", "Blue Ruled Page +", "Blue Ruled Page +", SlateToolIconKind.ADD_PAGE),
            EditorToolSampleDesign("pg_tab_slide", "Violet Grid Page +", "Violet Grid Page +", SlateToolIconKind.ADD_PAGE)
        )
        EditorToolbarIconSlot.THUMBNAILS -> listOf(
            EditorToolSampleDesign("thumb_drawer", "Indigo Sidebar Drawer", "Indigo Sidebar Drawer", SlateToolIconKind.THUMBNAILS_SIDEBAR),
            EditorToolSampleDesign("thumb_mosaic", "4-Page Color Mosaic", "4-Page Color Mosaic", SlateToolIconKind.THUMBNAILS_SIDEBAR),
            EditorToolSampleDesign("thumb_stack", "Teal Page Stack", "Teal Page Stack", SlateToolIconKind.THUMBNAILS_SIDEBAR),
            EditorToolSampleDesign("thumb_book", "Book Outline View", "Book Outline View", SlateToolIconKind.THUMBNAILS_SIDEBAR)
        )
        EditorToolbarIconSlot.FULLSCREEN -> listOf(
            EditorToolSampleDesign("fs_emerald", "Emerald Expand", "Emerald Expand", SlateToolIconKind.FULLSCREEN_EXPAND),
            EditorToolSampleDesign("fs_diagonal", "Sky Diagonal Zoom", "Sky Diagonal Zoom", SlateToolIconKind.FULLSCREEN_EXPAND),
            EditorToolSampleDesign("fs_frame", "Amber Frame Focus", "Amber Frame Focus", SlateToolIconKind.FULLSCREEN_EXPAND),
            EditorToolSampleDesign("fs_dual", "Violet Dual Arrow", "Violet Dual Arrow", SlateToolIconKind.FULLSCREEN_EXPAND)
        )
        EditorToolbarIconSlot.MORE -> listOf(
            EditorToolSampleDesign("more_dots_tri", "Color 3-Dots", "Color 3-Dots", SlateToolIconKind.MORE_MENU),
            EditorToolSampleDesign("more_pill", "Emerald Horizontal Pill", "Emerald Horizontal Pill", SlateToolIconKind.MORE_MENU),
            EditorToolSampleDesign("more_bento", "Bento 4-Grid", "Bento 4-Grid", SlateToolIconKind.MORE_MENU),
            EditorToolSampleDesign("more_sliders", "Sliders Toggle", "Sliders Toggle", SlateToolIconKind.MORE_MENU)
        )
    }

    fun resolveSampleId(
        kind: SlateToolIconKind,
        custom: ThemeCustomizationSpec,
        overrideSampleId: String?
    ): String? {
        if (!overrideSampleId.isNullOrBlank()) return overrideSampleId
        val slot = slotFor(kind) ?: return null
        return custom.toolIconOverrides[slot]
            ?: slot.parentSlotOrNull()?.let { custom.toolIconOverrides[it] }
            ?: slot.defaultSampleId
    }
}

enum class SlateToolIconKind {
    HAND_PAN,
    SELECT_BOX,
    SELECT_LASSO,
    SELECT_STROKE,
    PEN_BALLPOINT,
    PEN_HARD_TIP,
    PEN_FOUNTAIN,
    PEN_PENCIL,
    PEN_MARKER,
    PEN_BRUSH,
    PEN_CALLIGRAPHY,
    HIGHLIGHTER,
    HL_FREEHAND,
    HL_STRAIGHT,
    HL_TEXT_SNAP,
    HL_UNDERLINE,
    HL_STRIKEOUT,
    HL_SQUIGGLY,
    HL_WAVE,
    ERASER_STROKE,
    ERASER_PIXEL,
    LASER_POINTER,
    TEXT_STYLE,
    SHAPES_DEFAULT,
    INSERT_PLUS,
    INSERT_IMAGE,
    INSERT_SIGNATURE,
    INSERT_STAMP,
    INSERT_STICKER,
    INSERT_LINK,
    INSERT_VOICE_NOTE,
    INSERT_STICKY_NOTE,
    TREASURE_BOX,
    UNDO_ARROW,
    REDO_ARROW,
    ADD_PAGE,
    THUMBNAILS_SIDEBAR,
    FULLSCREEN_EXPAND,
    MORE_MENU,
    BACK_ARROW,
    MENU_LINES,
    SEARCH_LENS,
    PREV_PAGE,
    NEXT_PAGE,
    PAGES_GRID
}

fun PenStyle.toSlateToolIconKind(): SlateToolIconKind = when (this) {
    PenStyle.BALLPOINT -> SlateToolIconKind.PEN_BALLPOINT
    PenStyle.HARD_TIPPED -> SlateToolIconKind.PEN_HARD_TIP
    PenStyle.FOUNTAIN -> SlateToolIconKind.PEN_FOUNTAIN
    PenStyle.PENCIL -> SlateToolIconKind.PEN_PENCIL
    PenStyle.MARKER -> SlateToolIconKind.PEN_MARKER
    PenStyle.BRUSH -> SlateToolIconKind.PEN_BRUSH
    PenStyle.CALLIGRAPHY -> SlateToolIconKind.PEN_CALLIGRAPHY
}

fun HighlighterMode.toSlateToolIconKind(): SlateToolIconKind = when (this) {
    HighlighterMode.FREEHAND -> SlateToolIconKind.HL_FREEHAND
    HighlighterMode.STRAIGHT -> SlateToolIconKind.HL_STRAIGHT
    HighlighterMode.TEXT_HIGHLIGHT -> SlateToolIconKind.HL_TEXT_SNAP
    HighlighterMode.UNDERLINE -> SlateToolIconKind.HL_UNDERLINE
    HighlighterMode.STRIKEOUT -> SlateToolIconKind.HL_STRIKEOUT
    HighlighterMode.SQUIGGLY -> SlateToolIconKind.HL_SQUIGGLY
    HighlighterMode.WAVE_UNDERLINE -> SlateToolIconKind.HL_WAVE
}

fun TextFontChoice.toComposeFontFamily(): FontFamily = when (this) {
    TextFontChoice.ARIAL_SANS -> FontFamily.SansSerif
    TextFontChoice.NOTO_SANS_BENGALI -> NotoSansBengaliFamily
    TextFontChoice.HIND_SILIGURI -> HindSiliguriFamily
    TextFontChoice.SOLAIMAN_STYLE -> NotoSansBengaliFamily
    TextFontChoice.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
    TextFontChoice.JETBRAINS_MONO -> JetBrainsMonoFamily
}

/**
 * High-craft, layered 48x48 vector tool icons designed around each tool's exact name
 * and function, automatically harmonizing with the active SLATE theme in Light & Dark modes.
 */
@Composable
fun SlateToolSvgIcon(
    kind: SlateToolIconKind,
    modifier: Modifier = Modifier,
    dynamicColor: Color = Color.Unspecified,
    isSelected: Boolean = false,
    textFontChoice: TextFontChoice = TextFontChoice.ARIAL_SANS,
    textGlyphSize: TextUnit = 15.sp,
    sampleIdOverride: String? = null,
    highlighterMode: HighlighterMode = HighlighterMode.FREEHAND,
    shapeKind: ShapeKind? = null
) {
    val slateTheme = LocalSlateTheme.current
    val custom = LocalThemeCustomization.current
    val toolStyle = com.example.data.preferences.SlateToolIconStyle.REALISTIC_STUDIO // always real-object look
    val resolvedSampleId = EditorToolSampleCatalog.resolveSampleId(kind, custom, sampleIdOverride)
    val isDarkSurface = slateTheme.solidDockBg.luminance() < 0.45f
    val selectAnim by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "slate_tool_icon_select"
    )

    val safeModifier = modifier.defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
    if (kind == SlateToolIconKind.TEXT_STYLE) {
        val textSample = resolvedSampleId ?: "txt_dashed"
        val safeInk = when {
            textSample == "txt_dashed" -> Color(0xFF263238)
            dynamicColor == Color.Unspecified -> if (toolStyle == com.example.data.preferences.SlateToolIconStyle.NEON_CYBER) slateTheme.accent else slateTheme.text
            !isDarkSurface && dynamicColor.luminance() > 0.88f -> slateTheme.text
            isDarkSurface && dynamicColor.luminance() < 0.12f -> Color(0xFFF1F5F9)
            else -> dynamicColor
        }
        val frameColor = when {
            toolStyle == com.example.data.preferences.SlateToolIconStyle.NEON_CYBER -> slateTheme.accent
            isSelected -> slateTheme.accent
            else -> slateTheme.muted.copy(alpha = 0.72f)
        }
        Box(modifier = safeModifier, contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val u = minOf(size.width, size.height) / 48f
                val ox = (size.width - 48f * u) * 0.5f
                val oy = (size.height - 48f * u) * 0.5f
                fun px(v: Float) = ox + v * u
                fun py(v: Float) = oy + v * u
                val sw = (1.7f * u * if (toolStyle == com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE) 1.2f else 1f).coerceAtLeast(1.2f)
                if (toolStyle == com.example.data.preferences.SlateToolIconStyle.NEON_CYBER) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(frameColor.copy(alpha = if (isSelected) 0.42f else 0.22f), Color.Transparent),
                            radius = 23f * u
                        ),
                        radius = 23f * u,
                        center = Offset(px(24f), py(24f))
                    )
                }
                when (textSample) {
                    "txt_solid_card" -> {
                        drawRoundRect(
                            color = frameColor.copy(alpha = if (isSelected) 0.24f else 0.12f),
                            topLeft = Offset(px(7.5f), py(8.5f)),
                            size = Size(33f * u, 31f * u),
                            cornerRadius = CornerRadius(7f * u, 7f * u)
                        )
                        drawRoundRect(
                            color = frameColor,
                            topLeft = Offset(px(7.5f), py(8.5f)),
                            size = Size(33f * u, 31f * u),
                            cornerRadius = CornerRadius(7f * u, 7f * u),
                            style = Stroke(width = sw * 1.1f)
                        )
                    }
                    "txt_serif_badge" -> {
                        drawLine(frameColor, Offset(px(9f), py(9.5f)), Offset(px(39f), py(9.5f)), strokeWidth = sw * 1.25f, cap = StrokeCap.Round)
                        drawLine(frameColor, Offset(px(9f), py(38.5f)), Offset(px(39f), py(38.5f)), strokeWidth = sw * 1.25f, cap = StrokeCap.Round)
                        drawCircle(slateTheme.secondary, radius = 2.1f * u, center = Offset(px(39f), py(9.5f)))
                    }
                    "txt_cursor_bar" -> {
                        drawRoundRect(
                            color = frameColor.copy(alpha = 0.08f),
                            topLeft = Offset(px(8f), py(9f)),
                            size = Size(32f * u, 30f * u),
                            cornerRadius = CornerRadius(5f * u, 5f * u)
                        )
                        drawLine(
                            color = slateTheme.accent,
                            start = Offset(px(34f), py(13f)),
                            end = Offset(px(34f), py(35f)),
                            strokeWidth = (2.3f * u).coerceAtLeast(1.6f),
                            cap = StrokeCap.Round
                        )
                    }
                    else -> {
                        // HTML text: silver card, ওপরে highlight band
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFF4F7FA), Color(0xFFB9C4CF), Color(0xFF7C8A97)),
                                start = Offset(px(8f), py(8f)), end = Offset(px(40f), py(40f))
                            ),
                            topLeft = Offset(px(8.5f), py(8.5f)),
                            size = Size(31f * u, 31f * u),
                            cornerRadius = CornerRadius(6.5f * u, 6.5f * u)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.45f),
                            topLeft = Offset(px(8.5f), py(8.5f)),
                            size = Size(31f * u, 10f * u),
                            cornerRadius = CornerRadius(6.5f * u, 6.5f * u)
                        )
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 1.dp)
            ) {
                Text(
                    text = when (textSample) {
                        "txt_serif_badge", "txt_cursor_bar" -> "T"
                        else -> "Aa"
                    },
                    color = safeInk,
                    fontFamily = when (textSample) {
                        "txt_serif_badge" -> FontFamily.Serif
                        "txt_cursor_bar" -> JetBrainsMonoFamily
                        else -> textFontChoice.toComposeFontFamily()
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (textSample == "txt_solid_card") (textGlyphSize.value * 0.82f).sp else textGlyphSize,
                    lineHeight = textGlyphSize
                )
                if (textSample == "txt_serif_badge") {
                    Spacer(Modifier.height(1.dp))
                    Box(
                        modifier = Modifier
                            .width((10f + 4f * selectAnim).dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(safeInk.copy(alpha = 0.9f))
                    )
                }
            }
        }
        return
    }

    Canvas(modifier = safeModifier) {
        val sx = size.width / 48f
        val sy = size.height / 48f
        val u = minOf(sx, sy)
        val ox = (size.width - 48f * u) * 0.5f
        val oy = (size.height - 48f * u) * 0.5f

        fun px(v: Float) = ox + v * u
        fun py(v: Float) = oy + v * u
        fun pt(x: Float, y: Float) = Offset(px(x), py(y))
        val strokeMul = when (toolStyle) {
            com.example.data.preferences.SlateToolIconStyle.FLAT_MINIMAL -> 0.82f
            com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE -> 1.18f
            else -> 1.0f
        }
        fun sw(w: Float) = (w * u * strokeMul).coerceAtLeast(1.1f)

        val outline = when (toolStyle) {
            com.example.data.preferences.SlateToolIconStyle.NEON_CYBER ->
                if (isSelected) slateTheme.accent else slateTheme.accent.copy(alpha = 0.86f)
            com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE ->
                if (isDarkSurface) Color(0xFFFDE68A) else Color(0xFF1E1B4B)
            com.example.data.preferences.SlateToolIconStyle.FLAT_MINIMAL ->
                if (isDarkSurface) Color(0xFFE2E8F0) else Color(0xFF334155)
            com.example.data.preferences.SlateToolIconStyle.REALISTIC_STUDIO ->
                if (isDarkSurface) Color(0xFFF1F5F9) else Color(0xFF0F172A)
        }
        val barrelLight = when (toolStyle) {
            com.example.data.preferences.SlateToolIconStyle.NEON_CYBER -> Color(0xFF0D1322)
            com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE ->
                if (isDarkSurface) Color(0xFF1F2430) else Color(0xFFFFFBF0)
            else -> if (isDarkSurface) Color(0xFF1E293B) else Color(0xFFFFFFFF)
        }
        val barrelMid = if (isDarkSurface) Color(0xFF475569) else Color(0xFFE2E8F0)
        val metallicSilver = when (toolStyle) {
            com.example.data.preferences.SlateToolIconStyle.NEON_CYBER -> slateTheme.secondary.copy(alpha = 0.72f)
            com.example.data.preferences.SlateToolIconStyle.FLAT_MINIMAL ->
                if (isDarkSurface) Color(0xFF64748B) else Color(0xFFCBD5E1)
            else -> if (isDarkSurface) Color(0xFFE2E8F0) else Color(0xFFDCE4EF)
        }
        val themeAccent = slateTheme.accent
        fun cStroke(c: Color): Color = SlateIconContrastAdapter.adaptStroke(c, slateTheme.solidDockBg, isDarkSurface)
        fun cFill(c: Color, alpha: Float = 1f): Color = SlateIconContrastAdapter.adaptFill(c, slateTheme.solidDockBg, isDarkSurface, alpha)
        val inkColor = when {
            dynamicColor == Color.Unspecified -> themeAccent
            else -> SlateIconContrastAdapter.adaptStroke(dynamicColor, slateTheme.solidDockBg, isDarkSurface, minContrast = 2.8f)
        }

        if (toolStyle == com.example.data.preferences.SlateToolIconStyle.NEON_CYBER) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(inkColor.copy(alpha = if (isSelected) 0.42f else 0.22f), Color.Transparent),
                    center = pt(24f, 24f),
                    radius = 22f * u
                ),
                radius = 22f * u,
                center = pt(24f, 24f)
            )
        } else if (toolStyle == com.example.data.preferences.SlateToolIconStyle.SKETCH_NOTE && isSelected) {
            drawCircle(
                color = themeAccent.copy(alpha = 0.35f),
                radius = 21.5f * u,
                center = pt(24f, 24f),
                style = Stroke(width = 1.3f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * u, 3f * u)))
            )
        }

        val isWritingTool = kind in setOf(
            SlateToolIconKind.PEN_BALLPOINT,
            SlateToolIconKind.PEN_HARD_TIP,
            SlateToolIconKind.PEN_FOUNTAIN,
            SlateToolIconKind.PEN_PENCIL,
            SlateToolIconKind.PEN_MARKER,
            SlateToolIconKind.PEN_BRUSH,
            SlateToolIconKind.PEN_CALLIGRAPHY,
            SlateToolIconKind.HIGHLIGHTER,
            SlateToolIconKind.HL_FREEHAND,
            SlateToolIconKind.HL_STRAIGHT,
            SlateToolIconKind.HL_TEXT_SNAP,
            SlateToolIconKind.HL_UNDERLINE,
            SlateToolIconKind.HL_STRIKEOUT,
            SlateToolIconKind.HL_SQUIGGLY,
            SlateToolIconKind.HL_WAVE,
            SlateToolIconKind.ERASER_STROKE,
            SlateToolIconKind.ERASER_PIXEL
        )
        val pivot = Offset(px(24f), py(24f))
        val liftY = if (isWritingTool) -0.9f * u * selectAnim else 0f
        val tiltDeg = if (isWritingTool) -2.5f * selectAnim else 0f
        val scaleF = 1f + 0.045f * selectAnim

        withTransform({
            translate(left = 0f, top = liftY)
            scale(scaleX = scaleF, scaleY = scaleF, pivot = pivot)
            if (tiltDeg != 0f) rotate(degrees = tiltDeg, pivot = pivot)
        }) {
            if (isWritingTool) {
                // HTML ground shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.20f),
                    topLeft = pt(13f, 40.5f),
                    size = Size(25f * u, 5f * u)
                )
            }
            // Real-object shading helpers: cylindrical metal/paint gradients
            // and a thin edge line instead of a thick cartoon outline.
            val edge = outline.copy(alpha = 0.55f)
            fun silverBrush(x0: Float, x1: Float) = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF7E8B99), 0.3f to Color(0xFFF2F6FA),
                    0.55f to Color(0xFFC3CEDA), 0.8f to Color(0xFF8A97A6), 1f to Color(0xFF5F6B78)
                ),
                start = pt(x0, 0f), end = pt(x1, 0f)
            )
            fun goldBrush(x0: Float, x1: Float) = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF8A5A00), 0.3f to Color(0xFFFFE9A8),
                    0.55f to Color(0xFFE8B93E), 0.8f to Color(0xFFB57E0A), 1f to Color(0xFF7A5503)
                ),
                start = pt(x0, 0f), end = pt(x1, 0f)
            )
            fun blackBarrelBrush(x0: Float, x1: Float) = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF05070A), 0.3f to Color(0xFF46525F),
                    0.52f to Color(0xFF1B232E), 0.8f to Color(0xFF0A0E13), 1f to Color(0xFF000000)
                ),
                start = pt(x0, 0f), end = pt(x1, 0f)
            )
            fun inkBarrelBrush(x0: Float, x1: Float, ink: Color) = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to ink.copy(alpha = 0.95f), 0.3f to Color.White.copy(alpha = 0.55f),
                    0.42f to ink.copy(alpha = 0.75f), 0.75f to ink, 1f to ink.copy(alpha = 0.9f)
                ),
                start = pt(x0, 0f), end = pt(x1, 0f)
            )
            when (kind) {
                SlateToolIconKind.HAND_PAN -> {
                    val handFill = Color(0xFFF2B183) // HTML skin tone
                    val palmTint = Color(0xFFFFD9B3).copy(alpha = 0.55f)
                    when (resolvedSampleId) {
                        "pan_grab_hand" -> {
                            // Closed gripping fist + tactile drag arc
                            val fist = Path().apply {
                                moveTo(px(14f), py(21f))
                                cubicTo(px(14f), py(14f), px(20f), py(12f), px(26f), py(12.5f))
                                cubicTo(px(33f), py(13f), px(37f), py(17f), px(37f), py(25f))
                                cubicTo(px(37f), py(34f), px(32f), py(39f), px(24.5f), py(39f))
                                cubicTo(px(17f), py(39f), px(11.5f), py(33f), px(11f), py(25f))
                                cubicTo(px(10.8f), py(21.8f), px(12.2f), py(20.5f), px(14f), py(21f))
                                close()
                            }
                            drawPath(fist, handFill)
                            drawPath(fist, palmTint)
                            drawPath(fist, outline, style = Stroke(sw(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawLine(outline, pt(19.5f, 13.5f), pt(19.5f, 22f), strokeWidth = sw(1.9f), cap = StrokeCap.Round)
                            drawLine(outline, pt(25f, 13f), pt(25f, 22f), strokeWidth = sw(1.9f), cap = StrokeCap.Round)
                            drawLine(outline, pt(30.5f, 14.5f), pt(30.5f, 22.5f), strokeWidth = sw(1.9f), cap = StrokeCap.Round)
                            drawLine(themeAccent, pt(17f, 28.5f), pt(31f, 28.5f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                        }
                        "pan_move_arrows" -> {
                            // 4-way pan cross arrows + center grab orb
                            drawLine(outline, pt(24f, 8.5f), pt(24f, 39.5f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                            drawLine(outline, pt(8.5f, 24f), pt(39.5f, 24f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                            val n = poly(::px, ::py, 24f to 6.5f, 19f to 13f, 29f to 13f)
                            val s = poly(::px, ::py, 24f to 41.5f, 19f to 35f, 29f to 35f)
                            val w = poly(::px, ::py, 6.5f to 24f, 13f to 19f, 13f to 29f)
                            val e = poly(::px, ::py, 41.5f to 24f, 35f to 19f, 35f to 29f)
                            listOf(n, s, w, e).forEach { arr -> drawPath(arr, themeAccent) }
                            drawCircle(barrelLight, radius = 5.4f * u, center = pt(24f, 24f))
                            drawCircle(themeAccent, radius = 5.4f * u, center = pt(24f, 24f), style = Stroke(sw(2.2f)))
                            drawCircle(themeAccent, radius = 2.0f * u, center = pt(24f, 24f))
                        }
                        "pan_touch_glide" -> {
                            // Pointing touch-swipe finger + horizontal glide motion arcs
                            drawArc(
                                color = themeAccent.copy(alpha = 0.85f),
                                startAngle = 210f,
                                sweepAngle = 120f,
                                useCenter = false,
                                topLeft = pt(10f, 6.5f),
                                size = Size(28f * u, 16f * u),
                                style = Stroke(sw(2.2f), cap = StrokeCap.Round)
                            )
                            val touchFinger = Path().apply {
                                moveTo(px(21f), py(23.5f))
                                lineTo(px(21f), py(14.5f))
                                cubicTo(px(21f), py(12.2f), px(25.5f), py(12.2f), px(25.5f), py(14.5f))
                                lineTo(px(25.5f), py(22f))
                                lineTo(px(33f), py(23f))
                                cubicTo(px(36f), py(23.6f), px(37f), py(26f), px(36f), py(30.5f))
                                cubicTo(px(35f), py(37f), px(31f), py(41f), px(24f), py(41f))
                                cubicTo(px(18f), py(41f), px(14f), py(36.5f), px(13f), py(30f))
                                lineTo(px(12f), py(25.5f))
                                cubicTo(px(12f), py(23.5f), px(15f), py(23f), px(17f), py(24.8f))
                                lineTo(px(21f), py(28f))
                                close()
                            }
                            drawPath(touchFinger, handFill)
                            drawPath(touchFinger, palmTint)
                            drawPath(touchFinger, outline, style = Stroke(sw(2.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawCircle(themeAccent, radius = 2.6f * u, center = pt(23.2f, 15.2f))
                        }
                        else -> {
                            val p = Path().apply {
                                moveTo(px(17.5f), py(24.5f))
                                lineTo(px(17.5f), py(12.2f))
                                cubicTo(px(17.5f), py(10.7f), px(18.6f), py(9.6f), px(20f), py(9.6f))
                                cubicTo(px(21.4f), py(9.6f), px(22.5f), py(10.7f), px(22.5f), py(12.2f))
                                lineTo(px(22.5f), py(21.5f))
                                lineTo(px(22.5f), py(8.6f))
                                cubicTo(px(22.5f), py(7.1f), px(23.6f), py(6f), px(25f), py(6f))
                                cubicTo(px(26.4f), py(6f), px(27.5f), py(7.1f), px(27.5f), py(8.6f))
                                lineTo(px(27.5f), py(21.5f))
                                lineTo(px(27.5f), py(10.6f))
                                cubicTo(px(27.5f), py(9.2f), px(28.6f), py(8.1f), px(30f), py(8.1f))
                                cubicTo(px(31.4f), py(8.1f), px(32.5f), py(9.2f), px(32.5f), py(10.6f))
                                lineTo(px(32.5f), py(22f))
                                lineTo(px(32.5f), py(14.5f))
                                cubicTo(px(32.5f), py(13.2f), px(33.5f), py(12.2f), px(34.8f), py(12.2f))
                                cubicTo(px(36.1f), py(12.2f), px(37.2f), py(13.2f), px(37.2f), py(14.5f))
                                lineTo(px(37.2f), py(28.5f))
                                cubicTo(px(37.2f), py(35.5f), px(32f), py(41f), px(25f), py(41f))
                                cubicTo(px(19.8f), py(41f), px(16f), py(38f), px(13.8f), py(33.6f))
                                lineTo(px(10.2f), py(25.8f))
                                cubicTo(px(9.5f), py(24.4f), px(10.2f), py(22.8f), px(11.6f), py(22.2f))
                                cubicTo(px(12.9f), py(21.6f), px(14.4f), py(22.2f), px(15.1f), py(23.4f))
                                lineTo(px(17.5f), py(27.5f))
                                close()
                            }
                            drawPath(p, color = handFill)
                            drawPath(p, color = palmTint)
                            drawPath(p, color = outline, style = Stroke(sw(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val palmCrease = Path().apply {
                                moveTo(px(21f), py(28.5f))
                                quadraticTo(px(26.5f), py(27.2f), px(31.5f), py(31f))
                            }
                            drawPath(palmCrease, color = themeAccent.copy(alpha = 0.72f), style = Stroke(sw(1.8f), cap = StrokeCap.Round))
                        }
                    }
                }

                SlateToolIconKind.SELECT_BOX -> {
                    val marqueeCol = themeAccent
                    when (resolvedSampleId) {
                        "sel_corner_brackets" -> {
                            // 4 precision L-brackets + center focus cross
                            val s = 7.5f
                            val l = 9f
                            val r = 39f
                            val t = 9f
                            val b = 39f
                            listOf(
                                pt(l, t + s) to pt(l, t) to pt(l + s, t),
                                pt(r - s, t) to pt(r, t) to pt(r, t + s),
                                pt(l, b - s) to pt(l, b) to pt(l + s, b),
                                pt(r - s, b) to pt(r, b) to pt(r, b - s)
                            ).forEach { (p12, p3) ->
                                val (p1, p2) = p12
                                val bp = Path().apply { moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y) }
                                drawPath(bp, marqueeCol, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            drawRoundRect(marqueeCol.copy(alpha = 0.16f), pt(15f, 15f), Size(18f * u, 18f * u), CornerRadius(3f * u, 3f * u))
                            drawCircle(marqueeCol, radius = 3.2f * u, center = pt(24f, 24f))
                        }
                        "sel_magic_spark" -> {
                            drawRoundRect(marqueeCol.copy(alpha = 0.14f), pt(8.5f, 10.5f), Size(25f * u, 25f * u), CornerRadius(5f * u, 5f * u))
                            drawRoundRect(
                                marqueeCol,
                                pt(8.5f, 10.5f),
                                Size(25f * u, 25f * u),
                                CornerRadius(5f * u, 5f * u),
                                style = Stroke(sw(2.2f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.8f * u, 3.2f * u)))
                            )
                            val spark = poly(::px, ::py, 34.5f to 8f, 36.2f to 13.8f, 42f to 15.5f, 36.2f to 17.2f, 34.5f to 23f, 32.8f to 17.2f, 27f to 15.5f, 32.8f to 13.8f)
                            drawPath(spark, slateTheme.secondary)
                            drawCircle(marqueeCol, radius = 2.5f * u, center = pt(21f, 23f))
                        }
                        "sel_cursor_pointer" -> {
                            drawCircle(marqueeCol.copy(alpha = 0.2f), radius = 8.5f * u, center = pt(15f, 15f))
                            drawCircle(marqueeCol, radius = 8.5f * u, center = pt(15f, 15f), style = Stroke(sw(2.0f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * u, 2.5f * u))))
                            val cursor = poly(::px, ::py, 15f to 13f, 17f to 39f, 24.5f to 32f, 30f to 41f, 34f to 38.8f, 28.5f to 29.8f, 38f to 28.2f)
                            drawPath(cursor, Color.White)
                            drawPath(cursor, outline, style = Stroke(sw(2.3f), join = StrokeJoin.Round))
                        }
                        else -> {
                            drawRoundRect(
                                color = marqueeCol.copy(alpha = 0.16f),
                                topLeft = pt(8.5f, 8.5f),
                                size = Size(24f * u, 24f * u),
                                cornerRadius = CornerRadius(3f * u, 3f * u)
                            )
                            drawRoundRect(
                                color = marqueeCol,
                                topLeft = pt(8.5f, 8.5f),
                                size = Size(24f * u, 24f * u),
                                cornerRadius = CornerRadius(3f * u, 3f * u),
                                style = Stroke(
                                    width = sw(2.4f),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.2f * u, 3.0f * u))
                                )
                            )
                            listOf(pt(8.5f, 8.5f), pt(32.5f, 8.5f), pt(8.5f, 32.5f)).forEach { corner ->
                                drawCircle(barrelLight, radius = 2.3f * u, center = corner)
                                drawCircle(marqueeCol, radius = 2.3f * u, center = corner, style = Stroke(sw(1.6f)))
                            }
                            val cursor = poly(::px, ::py, 25.5f to 21.5f, 25.5f to 40f, 30.6f to 35.4f, 34.4f to 42f, 37.8f to 40.2f, 34f to 33.6f, 40.2f to 33f)
                            drawPath(cursor, Color.White)
                            drawPath(cursor, Color(0xFF0F172A), style = Stroke(sw(2.0f), join = StrokeJoin.Round))
                        }
                    }
                }

                SlateToolIconKind.SELECT_LASSO -> {
                    val lassoCol = themeAccent
                    val loop = Path().apply {
                        moveTo(px(16f), py(30.5f))
                        cubicTo(px(7f), py(27.5f), px(7.8f), py(12f), px(22.2f), py(10.5f))
                        cubicTo(px(35.5f), py(9.2f), px(40.5f), py(19f), px(35f), py(26.5f))
                        cubicTo(px(30f), py(33f), px(18.5f), py(32f), px(16f), py(30.5f))
                        close()
                    }
                    drawPath(loop, lassoCol.copy(alpha = 0.18f))
                    drawPath(
                        loop,
                        color = lassoCol,
                        style = Stroke(
                            width = sw(2.6f),
                            cap = StrokeCap.Round,
                            pathEffect = if (resolvedSampleId == "sel_corner_brackets" || resolvedSampleId == "sel_lasso_solid") null
                            else PathEffect.dashPathEffect(floatArrayOf(3.8f * u, 3.0f * u))
                        )
                    )
                    val tail = Path().apply {
                        moveTo(px(14.8f), py(33.4f))
                        cubicTo(px(11.5f), py(38.5f), px(16.5f), py(42.5f), px(21.5f), py(40.2f))
                    }
                    drawPath(tail, color = lassoCol, style = Stroke(sw(2.6f), cap = StrokeCap.Round))
                    drawCircle(color = barrelLight, radius = 3.6f * u, center = pt(16f, 30.5f))
                    drawCircle(color = lassoCol, radius = 3.6f * u, center = pt(16f, 30.5f), style = Stroke(sw(2.2f)))
                    drawCircle(color = cFill(Color(0xFFF59E0B)), radius = 1.9f * u, center = pt(27f, 19.5f))
                }

                SlateToolIconKind.SELECT_STROKE -> {
                    val strokeSelCol = when (resolvedSampleId) {
                        "sel_stroke_amber", "pen_grip_banded" -> cStroke(Color(0xFFF59E0B))
                        "sel_stroke_sky", "sel_cursor_pointer" -> cStroke(Color(0xFF0EA5E9))
                        "sel_stroke_spark", "sel_magic_spark" -> cStroke(Color(0xFFA855F7))
                        else -> themeAccent
                    }
                    val strokePath = Path().apply {
                        moveTo(px(8f), py(32.5f))
                        cubicTo(px(13.5f), py(18f), px(23f), py(40f), px(29.5f), py(22.5f))
                        quadraticTo(px(33.5f), py(13f), px(40f), py(15.5f))
                    }
                    drawPath(
                        strokePath,
                        color = strokeSelCol.copy(alpha = 0.24f),
                        style = Stroke(sw(7.2f), cap = StrokeCap.Round)
                    )
                    drawPath(
                        strokePath,
                        color = strokeSelCol,
                        style = Stroke(
                            sw(2.8f),
                            cap = StrokeCap.Round,
                            pathEffect = if (resolvedSampleId == "sel_marquee" || resolvedSampleId == "sel_stroke_dash") {
                                PathEffect.dashPathEffect(floatArrayOf(4.2f * u, 2.8f * u))
                            } else null
                        )
                    )
                    drawLine(
                        color = cStroke(slateTheme.secondary),
                        start = pt(17.5f, 10f),
                        end = pt(31.5f, 38.5f),
                        strokeWidth = sw(2.1f),
                        cap = StrokeCap.Round
                    )
                    if (resolvedSampleId == "sel_magic_spark" || resolvedSampleId == "sel_stroke_spark") {
                        val spark = poly(::px, ::py, 36.5f to 27f, 38f to 31.2f, 42f to 32.5f, 38f to 33.8f, 36.5f to 38f, 35f to 33.8f, 31f to 32.5f, 35f to 31.2f)
                        drawPath(spark, cFill(Color(0xFFFBBF24)))
                    } else {
                        drawCircle(barrelLight, radius = 3.0f * u, center = pt(8f, 32.5f))
                        drawCircle(strokeSelCol, radius = 3.0f * u, center = pt(8f, 32.5f), style = Stroke(sw(1.8f)))
                        drawCircle(barrelLight, radius = 3.0f * u, center = pt(40f, 15.5f))
                        drawCircle(strokeSelCol, radius = 3.0f * u, center = pt(40f, 15.5f), style = Stroke(sw(1.8f)))
                    }
                }

                SlateToolIconKind.PEN_BALLPOINT -> {
                    // Real retractable ballpoint: click button, slim barrel, pocket
                    // clip, grip rings, metal cone and the tiny ball at the tip.
                    val bpInk = if (dynamicColor == Color.Unspecified) cStroke(Color(0xFF1D4ED8)) else inkColor
                    val trim = if (resolvedSampleId == "pen_bp_gold") goldBrush(20.6f, 27.4f) else silverBrush(20.6f, 27.4f)
                    rotate(42f, pivot = pt(24f, 24f)) {
                        // click button
                        drawRoundRect(silverBrush(22.7f, 25.3f), pt(22.7f, 4.2f), Size(2.6f * u, 3.4f * u), CornerRadius(1.1f * u, 1.1f * u))
                        drawRoundRect(edge, pt(22.7f, 4.2f), Size(2.6f * u, 3.4f * u), CornerRadius(1.1f * u, 1.1f * u), style = Stroke(sw(0.7f)))
                        // pocket clip hugging the barrel
                        val clip = Path().apply {
                            moveTo(px(27.4f), py(8.6f))
                            cubicTo(px(29.3f), py(9.4f), px(29.6f), py(11f), px(29.5f), py(14f))
                            lineTo(px(29.2f), py(20.5f))
                            quadraticTo(px(29.1f), py(22.2f), px(27.8f), py(22.4f))
                        }
                        drawPath(clip, trim, style = Stroke(sw(1.7f), cap = StrokeCap.Round))
                        drawPath(clip, edge, style = Stroke(sw(0.6f), cap = StrokeCap.Round))
                        // barrel with cylindrical shading
                        val barrel = Path().apply {
                            moveTo(px(20.7f), py(8.2f))
                            quadraticTo(px(20.7f), py(7.4f), px(21.6f), py(7.4f))
                            lineTo(px(26.4f), py(7.4f))
                            quadraticTo(px(27.3f), py(7.4f), px(27.3f), py(8.2f))
                            lineTo(px(26.9f), py(27.5f))
                            lineTo(px(21.1f), py(27.5f))
                            close()
                        }
                        drawPath(barrel, blackBarrelBrush(20.7f, 27.3f)) // Abd choice Ballpoint 1 Slim Matte
                        drawPath(barrel, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        // centre band + grip rings
                        drawRect(trim, pt(21.0f, 17.6f), Size(6.0f * u, 1.5f * u))
                        listOf(23.4f, 24.9f, 26.4f).forEach { gy ->
                            drawLine(Color.Black.copy(alpha = 0.35f), pt(21.2f, gy), pt(26.8f, gy), strokeWidth = sw(0.8f))
                        }
                        // metal cone tapering to the ball
                        val cone = Path().apply {
                            moveTo(px(21.1f), py(27.5f))
                            lineTo(px(26.9f), py(27.5f))
                            cubicTo(px(26.2f), py(32.5f), px(25.2f), py(35.8f), px(24.7f), py(38.6f))
                            lineTo(px(23.3f), py(38.6f))
                            cubicTo(px(22.8f), py(35.8f), px(21.8f), py(32.5f), px(21.1f), py(27.5f))
                            close()
                        }
                        drawPath(cone, silverBrush(21.1f, 26.9f))
                        drawPath(cone, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        drawCircle(bpInk, radius = 1.05f * u, center = pt(24f, 39.7f))
                        drawCircle(Color.White.copy(alpha = 0.75f), radius = 0.38f * u, center = pt(23.65f, 39.35f))
                    }
                }

                SlateToolIconKind.PEN_HARD_TIP -> {
                    // Real fineliner: slim matte barrel, cap band, long metal
                    // needle sleeve with a fine fibre point.
                    val htInk = if (dynamicColor == Color.Unspecified) cStroke(Color(0xFF111827)) else inkColor
                    rotate(42f, pivot = pt(24f, 24f)) {
                        val barrel = Path().apply {
                            moveTo(px(20.9f), py(6.0f))
                            quadraticTo(px(20.9f), py(4.8f), px(22.1f), py(4.8f))
                            lineTo(px(25.9f), py(4.8f))
                            quadraticTo(px(27.1f), py(4.8f), px(27.1f), py(6.0f))
                            lineTo(px(26.8f), py(28.5f))
                            lineTo(px(21.2f), py(28.5f))
                            close()
                        }
                        drawPath(barrel, blackBarrelBrush(20.9f, 27.1f))
                        drawPath(barrel, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        // printed colour band showing the ink, like a real fineliner
                        drawRect(htInk, pt(21.05f, 12.5f), Size(5.9f * u, 2.6f * u))
                        drawLine(Color.White.copy(alpha = 0.28f), pt(22.3f, 6f), pt(22.5f, 27.5f), strokeWidth = sw(0.9f), cap = StrokeCap.Round)
                        // collar then needle sleeve
                        val collar = poly(::px, ::py, 21.2f to 28.5f, 26.8f to 28.5f, 25.9f to 31.6f, 22.1f to 31.6f)
                        drawPath(collar, silverBrush(21.2f, 26.8f))
                        drawPath(collar, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        drawRect(silverBrush(22.9f, 25.1f), pt(22.9f, 31.6f), Size(2.2f * u, 5.6f * u))
                        drawRect(edge, pt(22.9f, 31.6f), Size(2.2f * u, 5.6f * u), style = Stroke(sw(0.6f)))
                        val point = poly(::px, ::py, 23.2f to 37.2f, 24.8f to 37.2f, 24f to 41.6f)
                        drawPath(point, htInk)
                    }
                }

                SlateToolIconKind.PEN_FOUNTAIN -> {
                    // Real fountain pen: tapered barrel, gold cap ring, black
                    // grip section, feed and a gold nib with breather hole + slit.
                    val trimGold = false // Abd choice Fountain 4 Flat Top: grey + silver
                    rotate(42f, pivot = pt(24f, 24f)) {
                        val barrel = Path().apply {
                            moveTo(px(20.4f), py(7.0f))
                            cubicTo(px(20.4f), py(5.2f), px(21.8f), py(4.4f), px(24f), py(4.4f))
                            cubicTo(px(26.2f), py(4.4f), px(27.6f), py(5.2f), px(27.6f), py(7.0f))
                            lineTo(px(27.2f), py(21.5f))
                            lineTo(px(20.8f), py(21.5f))
                            close()
                        }
                        drawPath(barrel, Brush.linearGradient(listOf(Color(0xFF3A4148), Color(0xFF6B747D), Color(0xFF2E343B)), start = pt(20.4f, 0f), end = pt(27.6f, 0f)))
                        drawPath(barrel, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        // pocket clip
                        val clip = Path().apply {
                            moveTo(px(27.5f), py(8.0f))
                            cubicTo(px(29.2f), py(8.8f), px(29.5f), py(10.4f), px(29.3f), py(13.5f))
                            lineTo(px(29.0f), py(18.5f))
                            quadraticTo(px(28.9f), py(20.0f), px(27.7f), py(20.2f))
                        }
                        drawPath(clip, if (trimGold) goldBrush(27f, 30f) else silverBrush(27f, 30f), style = Stroke(sw(1.6f), cap = StrokeCap.Round))
                        // cap ring
                        drawRect(if (trimGold) goldBrush(20.6f, 27.4f) else silverBrush(20.6f, 27.4f), pt(20.6f, 19.9f), Size(6.8f * u, 1.7f * u))
                        drawRect(edge, pt(20.6f, 19.9f), Size(6.8f * u, 1.7f * u), style = Stroke(sw(0.6f)))
                        // grip section
                        val grip = Path().apply {
                            moveTo(px(20.9f), py(21.6f))
                            lineTo(px(27.1f), py(21.6f))
                            cubicTo(px(26.8f), py(24.5f), px(26.2f), py(26.2f), px(25.7f), py(27.6f))
                            lineTo(px(22.3f), py(27.6f))
                            cubicTo(px(21.8f), py(26.2f), px(21.2f), py(24.5f), px(20.9f), py(21.6f))
                            close()
                        }
                        drawPath(grip, blackBarrelBrush(20.9f, 27.1f))
                        drawPath(grip, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        // feed under the nib
                        val feed = poly(::px, ::py, 22.4f to 27.6f, 25.6f to 27.6f, 24.9f to 36.5f, 23.1f to 36.5f)
                        drawPath(feed, Color(0xFF1A1F26))
                        // gold nib: shoulders, breather hole, slit to the tipping
                        val nib = Path().apply {
                            moveTo(px(21.9f), py(27.8f))
                            lineTo(px(26.1f), py(27.8f))
                            cubicTo(px(27.6f), py(30.6f), px(27.9f), py(33.2f), px(26.9f), py(36.2f))
                            cubicTo(px(25.9f), py(39.2f), px(24.9f), py(41.2f), px(24f), py(42.6f))
                            cubicTo(px(23.1f), py(41.2f), px(22.1f), py(39.2f), px(21.1f), py(36.2f))
                            cubicTo(px(20.1f), py(33.2f), px(20.4f), py(30.6f), px(21.9f), py(27.8f))
                            close()
                        }
                        drawPath(nib, silverBrush(20.1f, 27.9f))
                        drawPath(nib, Color(0xFF7A5503).copy(alpha = 0.8f), style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        drawLine(Color(0xFF7A5503).copy(alpha = 0.55f), pt(21.6f, 30.2f), pt(26.4f, 30.2f), strokeWidth = sw(0.7f))
                        drawCircle(Color(0xFF4A3403), radius = 0.95f * u, center = pt(24f, 33.6f))
                        drawLine(Color(0xFF4A3403), pt(24f, 34.5f), pt(24f, 42.2f), strokeWidth = sw(0.85f), cap = StrokeCap.Round)
                        drawCircle(inkColor, radius = 0.8f * u, center = pt(24f, 43.0f))
                    }
                }

                SlateToolIconKind.PEN_PENCIL -> {
                    // Real wooden pencil: pink eraser, crimped ferrule, hex
                    // painted barrel, sharpened wood cone, graphite lead.
                    val paint = when (resolvedSampleId) {
                        "pen_pc_charcoal" -> listOf(Color(0xFF6B7280), Color(0xFF9CA3AF), Color(0xFF374151))
                        "pen_pc_pastel" -> listOf(Color(0xFF34D399), Color(0xFFA7F3D0), Color(0xFF059669))
                        "pen_pc_crimson" -> listOf(Color(0xFFE11D48), Color(0xFFFDA4AF), Color(0xFF9F1239))
                        else -> listOf(Color(0xFF4A5560), Color(0xFF7A8794), Color(0xFF2E363E)) // Abd choice Pencil 4 Minimal Ferrule
                    }
                    rotate(42f, pivot = pt(24f, 24f)) {
                        // eraser
                        drawRoundRect(
                            Brush.linearGradient(listOf(Color(0xFFF9A8C9), Color(0xFFF472B6), Color(0xFFDB2777)), start = pt(20.8f, 0f), end = pt(27.2f, 0f)),
                            pt(20.8f, 4.6f), Size(6.4f * u, 3.8f * u), CornerRadius(1.6f * u, 1.6f * u)
                        )
                        drawRoundRect(edge, pt(20.8f, 4.6f), Size(6.4f * u, 3.8f * u), CornerRadius(1.6f * u, 1.6f * u), style = Stroke(sw(0.7f)))
                        // ferrule with crimp grooves
                        drawRect(silverBrush(20.8f, 27.2f), pt(20.8f, 8.4f), Size(6.4f * u, 3.6f * u))
                        drawRect(edge, pt(20.8f, 8.4f), Size(6.4f * u, 3.6f * u), style = Stroke(sw(0.6f)))
                        listOf(9.5f, 10.8f).forEach { fy ->
                            drawLine(Color(0xFF5B6774).copy(alpha = 0.8f), pt(20.8f, fy), pt(27.2f, fy), strokeWidth = sw(0.7f))
                        }
                        // hex barrel: three painted facets
                        drawRect(paint[2], pt(20.8f, 12.0f), Size(2.1f * u, 17.5f * u))
                        drawRect(paint[1], pt(22.9f, 12.0f), Size(2.2f * u, 17.5f * u))
                        drawRect(paint[0], pt(25.1f, 12.0f), Size(2.1f * u, 17.5f * u))
                        drawRect(edge, pt(20.8f, 12.0f), Size(6.4f * u, 17.5f * u), style = Stroke(sw(0.7f)))
                        // sharpened wood cone with grain
                        val wood = Path().apply {
                            moveTo(px(20.8f), py(29.5f))
                            lineTo(px(27.2f), py(29.5f))
                            cubicTo(px(26.4f), py(33.5f), px(25.4f), py(36.8f), px(24.8f), py(38.8f))
                            lineTo(px(23.2f), py(38.8f))
                            cubicTo(px(22.6f), py(36.8f), px(21.6f), py(33.5f), px(20.8f), py(29.5f))
                            close()
                        }
                        drawPath(wood, Brush.linearGradient(listOf(Color(0xFFF3D9A4), Color(0xFFEBCB8B), Color(0xFFD9AE62)), start = pt(20.8f, 0f), end = pt(27.2f, 0f)))
                        drawPath(wood, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        drawLine(Color(0xFFC79A4B).copy(alpha = 0.8f), pt(22.2f, 30.2f), pt(23.4f, 37.5f), strokeWidth = sw(0.6f))
                        drawLine(Color(0xFFC79A4B).copy(alpha = 0.8f), pt(25.8f, 30.2f), pt(24.7f, 37.5f), strokeWidth = sw(0.6f))
                        // graphite lead
                        val lead = poly(::px, ::py, 23.1f to 38.7f, 24.9f to 38.7f, 24f to 42.8f)
                        drawPath(lead, Brush.linearGradient(listOf(Color(0xFF4B5563), Color(0xFF111827)), start = pt(23f, 0f), end = pt(25f, 0f)))
                    }
                }

                SlateToolIconKind.PEN_MARKER -> {
                    // Real broad marker: wide flat barrel, cap ridges, colour
                    // band and a slanted chisel felt tip.
                    val mk = inkColor
                    rotate(42f, pivot = pt(24f, 24f)) {
                        val barrel = Path().apply {
                            moveTo(px(18.6f), py(6.4f))
                            quadraticTo(px(18.6f), py(5.0f), px(20.0f), py(5.0f))
                            lineTo(px(28.0f), py(5.0f))
                            quadraticTo(px(29.4f), py(5.0f), px(29.4f), py(6.4f))
                            lineTo(px(29.0f), py(27.0f))
                            lineTo(px(19.0f), py(27.0f))
                            close()
                        }
                        drawPath(barrel, blackBarrelBrush(18.6f, 29.4f))
                        drawPath(barrel, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        // cap grip ridges
                        listOf(20.6f, 22.4f, 24.2f, 26.0f).forEach { rx ->
                            drawLine(Color.White.copy(alpha = 0.16f), pt(rx, 6.2f), pt(rx - 0.2f, 13.5f), strokeWidth = sw(0.9f), cap = StrokeCap.Round)
                        }
                        drawLine(Color.Black.copy(alpha = 0.45f), pt(18.8f, 14.6f), pt(29.2f, 14.6f), strokeWidth = sw(0.9f))
                        // ink colour band
                        drawRect(mk, pt(18.95f, 21.5f), Size(10.1f * u, 3.4f * u))
                        drawLine(Color.White.copy(alpha = 0.35f), pt(20.4f, 21.5f), pt(20.4f, 24.9f), strokeWidth = sw(1.1f))
                        // neck + chisel felt
                        val neck = poly(::px, ::py, 19.6f to 27.0f, 28.4f to 27.0f, 27.6f to 30.6f, 20.4f to 30.6f)
                        drawPath(neck, silverBrush(19.6f, 28.4f))
                        drawPath(neck, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        val chisel = Path().apply {
                            moveTo(px(20.6f), py(30.6f))
                            lineTo(px(27.4f), py(30.6f))
                            lineTo(px(27.4f), py(37.4f))
                            lineTo(px(20.6f), py(41.2f))
                            close()
                        }
                        drawPath(chisel, Brush.linearGradient(listOf(mk.copy(alpha = 0.75f), mk, mk.copy(alpha = 0.9f)), start = pt(20.6f, 0f), end = pt(27.4f, 0f)))
                        drawPath(chisel, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                    }
                }

                SlateToolIconKind.PEN_BRUSH -> {
                    // Real paint brush: long tapered wooden handle, metal
                    // ferrule with crimps, ink-loaded bristles to a fine point.
                    val plume = inkColor
                    rotate(42f, pivot = pt(24f, 24f)) {
                        val handle = Path().apply {
                            moveTo(px(22.9f), py(4.2f))
                            quadraticTo(px(24f), py(3.4f), px(25.1f), py(4.2f))
                            cubicTo(px(25.9f), py(10f), px(26.6f), py(16f), px(27.0f), py(21.5f))
                            lineTo(px(21.0f), py(21.5f))
                            cubicTo(px(21.4f), py(16f), px(22.1f), py(10f), px(22.9f), py(4.2f))
                            close()
                        }
                        drawPath(handle, Brush.linearGradient(
                            colorStops = arrayOf(0f to Color(0xFF8A5A24), 0.35f to Color(0xFFE8BC7E), 0.62f to Color(0xFFC68A3E), 1f to Color(0xFF6E4212)),
                            start = pt(21f, 0f), end = pt(27f, 0f)
                        ))
                        drawPath(handle, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        drawLine(Color(0xFF8A5A24).copy(alpha = 0.55f), pt(23.8f, 6f), pt(23.2f, 20f), strokeWidth = sw(0.6f))
                        // ferrule
                        val ferrule = Path().apply {
                            moveTo(px(21.0f), py(21.5f))
                            lineTo(px(27.0f), py(21.5f))
                            lineTo(px(26.6f), py(27.5f))
                            lineTo(px(21.4f), py(27.5f))
                            close()
                        }
                        drawPath(ferrule, silverBrush(21f, 27f))
                        drawPath(ferrule, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        listOf(23.2f, 25.4f).forEach { fy ->
                            drawLine(Color(0xFF5B6774).copy(alpha = 0.75f), pt(21.15f, fy), pt(26.85f, fy), strokeWidth = sw(0.7f))
                        }
                        // bristles: full at the ferrule, sweeping to one point
                        val bristles = Path().apply {
                            moveTo(px(21.4f), py(27.5f))
                            lineTo(px(26.6f), py(27.5f))
                            cubicTo(px(27.2f), py(33f), px(26.0f), py(38.5f), px(22.6f), py(43.2f))
                            cubicTo(px(21.2f), py(38.8f), px(20.9f), py(33f), px(21.4f), py(27.5f))
                            close()
                        }
                        drawPath(bristles, Brush.linearGradient(listOf(plume.copy(alpha = 0.72f), plume, plume.copy(alpha = 0.92f)), start = pt(21f, 0f), end = pt(27f, 0f)))
                        drawPath(bristles, edge, style = Stroke(sw(0.6f), join = StrokeJoin.Round))
                        // individual hair strands
                        drawLine(Color.White.copy(alpha = 0.30f), pt(23.2f, 28.5f), pt(22.9f, 40.5f), strokeWidth = sw(0.6f), cap = StrokeCap.Round)
                        drawLine(Color.Black.copy(alpha = 0.28f), pt(25.2f, 28.5f), pt(24.0f, 39.5f), strokeWidth = sw(0.6f), cap = StrokeCap.Round)
                    }
                }

                SlateToolIconKind.PEN_CALLIGRAPHY -> {
                    // Real dip pen: slender holder, flange and a flat broad
                    // metal nib with reservoir slit, ink along the edge.
                    val nibInk = inkColor
                    rotate(42f, pivot = pt(24f, 24f)) {
                        val holder = Path().apply {
                            moveTo(px(22.6f), py(4.4f))
                            quadraticTo(px(24f), py(3.6f), px(25.4f), py(4.4f))
                            cubicTo(px(26.2f), py(10f), px(26.9f), py(15f), px(27.2f), py(19.5f))
                            lineTo(px(20.8f), py(19.5f))
                            cubicTo(px(21.1f), py(15f), px(21.8f), py(10f), px(22.6f), py(4.4f))
                            close()
                        }
                        drawPath(holder, Brush.linearGradient(
                            colorStops = arrayOf(0f to Color(0xFF3B2410), 0.35f to Color(0xFF9A6630), 0.65f to Color(0xFF5E3A16), 1f to Color(0xFF241305)),
                            start = pt(20.8f, 0f), end = pt(27.2f, 0f)
                        ))
                        drawPath(holder, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        drawLine(Color(0xFFE8BC7E).copy(alpha = 0.5f), pt(23.4f, 6f), pt(22.9f, 18f), strokeWidth = sw(0.7f), cap = StrokeCap.Round)
                        // flange ring
                        drawRect(goldBrush(20.6f, 27.4f), pt(20.6f, 19.5f), Size(6.8f * u, 2.0f * u))
                        drawRect(edge, pt(20.6f, 19.5f), Size(6.8f * u, 2.0f * u), style = Stroke(sw(0.6f)))
                        // flat nib, angled writing edge
                        val nib = Path().apply {
                            moveTo(px(21.6f), py(21.5f))
                            lineTo(px(26.4f), py(21.5f))
                            cubicTo(px(28.2f), py(27f), px(29.4f), py(32f), px(29.8f), py(36.6f))
                            lineTo(px(18.6f), py(40.6f))
                            cubicTo(px(19.2f), py(34f), px(20.2f), py(27.5f), px(21.6f), py(21.5f))
                            close()
                        }
                        drawPath(nib, goldBrush(18.6f, 29.8f))
                        drawPath(nib, Color(0xFF7A5503).copy(alpha = 0.8f), style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        drawCircle(Color(0xFF4A3403), radius = 0.9f * u, center = pt(24.2f, 28.5f))
                        drawLine(Color(0xFF4A3403), pt(24.2f, 29.4f), pt(24.0f, 37.8f), strokeWidth = sw(0.8f), cap = StrokeCap.Round)
                        // ink held along the writing edge
                        val inkEdge = poly(::px, ::py, 18.6f to 40.6f, 29.8f to 36.6f, 30.1f to 39.4f, 19.0f to 43.4f)
                        drawPath(inkEdge, nibInk)
                        drawPath(inkEdge, edge, style = Stroke(sw(0.6f), join = StrokeJoin.Round))
                    }
                }

                SlateToolIconKind.HIGHLIGHTER,
                SlateToolIconKind.HL_FREEHAND,
                SlateToolIconKind.HL_STRAIGHT,
                SlateToolIconKind.HL_TEXT_SNAP,
                SlateToolIconKind.HL_UNDERLINE,
                SlateToolIconKind.HL_STRIKEOUT,
                SlateToolIconKind.HL_SQUIGGLY,
                SlateToolIconKind.HL_WAVE -> {
                    // Real highlighter: wide flat translucent barrel so the ink
                    // reservoir shows, cap band, chisel felt tip. The mark
                    // under the tip shows the mode (underline, strike, wave...).
                    val hl = inkColor
                    val effectiveHlMode = when (kind) {
                        SlateToolIconKind.HL_FREEHAND -> HighlighterMode.FREEHAND
                        SlateToolIconKind.HL_STRAIGHT -> HighlighterMode.STRAIGHT
                        SlateToolIconKind.HL_TEXT_SNAP -> HighlighterMode.TEXT_HIGHLIGHT
                        SlateToolIconKind.HL_UNDERLINE -> HighlighterMode.UNDERLINE
                        SlateToolIconKind.HL_STRIKEOUT -> HighlighterMode.STRIKEOUT
                        SlateToolIconKind.HL_SQUIGGLY -> HighlighterMode.SQUIGGLY
                        SlateToolIconKind.HL_WAVE -> HighlighterMode.WAVE_UNDERLINE
                        else -> highlighterMode
                    }
                    // mode mark on the paper
                    when (effectiveHlMode) {
                        HighlighterMode.FREEHAND, HighlighterMode.STRAIGHT -> {
                            drawRoundRect(hl.copy(alpha = 0.55f), pt(7f, 39.5f), Size(30f * u, 4.6f * u), CornerRadius(2.2f * u, 2.2f * u))
                        }
                        HighlighterMode.TEXT_HIGHLIGHT -> {
                            drawRoundRect(hl.copy(alpha = 0.55f), pt(7f, 37.5f), Size(30f * u, 6.4f * u), CornerRadius(1.6f * u, 1.6f * u))
                            drawLine(outline.copy(alpha = 0.65f), pt(10.5f, 40.7f), pt(33.5f, 40.7f), strokeWidth = sw(1.7f), cap = StrokeCap.Round)
                        }
                        HighlighterMode.UNDERLINE -> {
                            drawLine(outline.copy(alpha = 0.6f), pt(10f, 37.8f), pt(34f, 37.8f), strokeWidth = sw(1.7f), cap = StrokeCap.Round)
                            drawLine(hl, pt(7.5f, 42.2f), pt(36.5f, 42.2f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                        }
                        HighlighterMode.STRIKEOUT -> {
                            drawLine(outline.copy(alpha = 0.6f), pt(10f, 40.6f), pt(34f, 40.6f), strokeWidth = sw(1.7f), cap = StrokeCap.Round)
                            drawLine(hl, pt(7.5f, 40.6f), pt(36.5f, 40.6f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                        }
                        HighlighterMode.SQUIGGLY -> {
                            val zz = Path().apply {
                                moveTo(px(7.5f), py(42f))
                                lineTo(px(12f), py(37.8f)); lineTo(px(16.5f), py(42f)); lineTo(px(21f), py(37.8f))
                                lineTo(px(25.5f), py(42f)); lineTo(px(30f), py(37.8f)); lineTo(px(36.5f), py(42f))
                            }
                            drawPath(zz, hl, style = Stroke(sw(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        HighlighterMode.WAVE_UNDERLINE -> {
                            val wv = Path().apply {
                                moveTo(px(7.5f), py(40.5f))
                                cubicTo(px(13f), py(36.5f), px(18f), py(44.5f), px(23.5f), py(40.5f))
                                cubicTo(px(28.5f), py(37f), px(32.5f), py(43.5f), px(36.5f), py(40f))
                            }
                            drawPath(wv, hl, style = Stroke(sw(2.6f), cap = StrokeCap.Round))
                        }
                    }
                    rotate(42f, pivot = pt(24f, 21f)) {
                        val barrel = Path().apply {
                            moveTo(px(18.4f), py(6.2f))
                            quadraticTo(px(18.4f), py(4.8f), px(19.8f), py(4.8f))
                            lineTo(px(28.2f), py(4.8f))
                            quadraticTo(px(29.6f), py(4.8f), px(29.6f), py(6.2f))
                            lineTo(px(29.2f), py(25.5f))
                            lineTo(px(18.8f), py(25.5f))
                            close()
                        }
                        // translucent body: ink colour washed with white, darker edges
                        drawPath(barrel, Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to hl.copy(alpha = 0.85f),
                                0.3f to hl.copy(alpha = 0.38f),
                                0.55f to hl.copy(alpha = 0.62f),
                                1f to hl.copy(alpha = 0.95f)
                            ),
                            start = pt(18.4f, 0f), end = pt(29.6f, 0f)
                        ))
                        drawPath(barrel, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        // ink reservoir visible inside
                        drawRoundRect(hl.copy(alpha = 0.75f), pt(21.2f, 10.5f), Size(5.6f * u, 12.5f * u), CornerRadius(2.4f * u, 2.4f * u))
                        drawLine(Color.White.copy(alpha = 0.55f), pt(20.2f, 6.5f), pt(20.0f, 23.5f), strokeWidth = sw(1.2f), cap = StrokeCap.Round)
                        // cap band
                        drawRect(hl, pt(18.7f, 15.8f), Size(10.6f * u, 2.2f * u))
                        // neck + chisel felt
                        val neck = poly(::px, ::py, 19.4f to 25.5f, 28.6f to 25.5f, 27.8f to 29.2f, 20.2f to 29.2f)
                        drawPath(neck, silverBrush(19.4f, 28.6f))
                        drawPath(neck, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        val chisel = Path().apply {
                            moveTo(px(20.4f), py(29.2f))
                            lineTo(px(27.6f), py(29.2f))
                            lineTo(px(27.6f), py(35.6f))
                            lineTo(px(20.4f), py(39.2f))
                            close()
                        }
                        drawPath(chisel, Brush.linearGradient(listOf(hl.copy(alpha = 0.8f), hl), start = pt(20.4f, 0f), end = pt(27.6f, 0f)))
                        drawPath(chisel, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                    }
                }

                SlateToolIconKind.ERASER_STROKE, SlateToolIconKind.ERASER_PIXEL -> {
                    // Real block eraser in 3D: top, front and side faces with
                    // paper sleeve around the middle, bevelled rubber end.
                    val sleeve = if (kind == SlateToolIconKind.ERASER_PIXEL) Color(0xFF2563EB) else Color(0xFF0F766E)
                    // ground shadow
                    drawOval(Color.Black.copy(alpha = 0.18f), topLeft = pt(9f, 38.5f), size = Size(30f * u, 5.5f * u))
                    // side face (right)
                    val side = poly(::px, ::py, 33f to 17f, 39.5f to 12.5f, 39.5f to 27.5f, 33f to 32f)
                    drawPath(side, Color(0xFFD8DEE6))
                    drawPath(side, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                    // top face
                    val top = poly(::px, ::py, 11f to 17f, 17.5f to 12.5f, 39.5f to 12.5f, 33f to 17f)
                    drawPath(top, Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE8EDF3)), start = pt(11f, 12f), end = pt(39f, 17f)))
                    drawPath(top, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                    // front face
                    val front = Path().apply {
                        moveTo(px(11f), py(17f))
                        lineTo(px(33f), py(17f))
                        lineTo(px(33f), py(32f))
                        quadraticTo(px(33f), py(33.6f), px(31.4f), py(33.6f))
                        lineTo(px(12.6f), py(33.6f))
                        quadraticTo(px(11f), py(33.6f), px(11f), py(32f))
                        close()
                    }
                    drawPath(front, Brush.linearGradient(listOf(Color(0xFFF4F7FA), Color(0xFFDDE5EE)), start = pt(11f, 0f), end = pt(33f, 0f)))
                    drawPath(front, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                    // paper sleeve wrapping front + top + side
                    drawRect(
                        Brush.linearGradient(listOf(sleeve.copy(alpha = 0.82f), sleeve, sleeve.copy(alpha = 0.9f)), start = pt(17f, 0f), end = pt(29f, 0f)),
                        pt(17.5f, 17f), Size(11f * u, 16.6f * u)
                    )
                    val sleeveTop = poly(::px, ::py, 17.5f to 17f, 24f to 12.5f, 35f to 12.5f, 28.5f to 17f)
                    drawPath(sleeveTop, sleeve.copy(alpha = 0.88f))
                    drawPath(sleeveTop, edge, style = Stroke(sw(0.6f), join = StrokeJoin.Round))
                    // sleeve side only where it overlaps the side face band
                    drawPath(poly(::px, ::py, 33f to 17f, 35f to 15.6f, 35f to 27.5f, 33f to 29f), sleeve.copy(alpha = 0.75f))
                    drawRect(edge, pt(17.5f, 17f), Size(11f * u, 16.6f * u), style = Stroke(sw(0.6f)))
                    // white stripe + label line on the sleeve
                    drawRect(Color.White.copy(alpha = 0.92f), pt(17.5f, 22.6f), Size(11f * u, 3.2f * u))
                    drawLine(sleeve, pt(19.5f, 24.2f), pt(26.5f, 24.2f), strokeWidth = sw(1.3f), cap = StrokeCap.Round)
                    if (kind == SlateToolIconKind.ERASER_PIXEL) {
                        // pixel squares dissolving at the rubber end
                        drawRect(sleeve, pt(35.5f, 33.5f), Size(4.6f * u, 4.6f * u))
                        drawRect(sleeve.copy(alpha = 0.35f), pt(41f, 33.5f), Size(4.6f * u, 4.6f * u))
                        drawRect(sleeve.copy(alpha = 0.35f), pt(35.5f, 39f), Size(4.6f * u, 4.6f * u))
                        drawRect(sleeve.copy(alpha = 0.75f), pt(41f, 39f), Size(4.6f * u, 4.6f * u))
                    } else {
                        // erased clean line trailing from the rubber
                        drawLine(sleeve.copy(alpha = 0.85f), pt(8f, 40.5f), pt(20f, 40.5f), strokeWidth = sw(2.2f), cap = StrokeCap.Round)
                        drawLine(
                            sleeve.copy(alpha = 0.4f), pt(24f, 40.5f), pt(40f, 40.5f),
                            strokeWidth = sw(2.2f), cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.4f * u, 3f * u))
                        )
                    }
                }

                SlateToolIconKind.LASER_POINTER -> {
                    // Real laser pointer: slim metal cylinder with button and
                    // aperture, thin beam to a glowing dot on the paper.
                    val dot = if (dynamicColor == Color.Unspecified) Color(0xFFEF4444) else dynamicColor
                    // beam
                    drawLine(dot.copy(alpha = 0.30f), pt(31.5f, 31.5f), pt(39f, 39f), strokeWidth = sw(3.4f), cap = StrokeCap.Round)
                    drawLine(dot.copy(alpha = 0.9f), pt(31.5f, 31.5f), pt(39f, 39f), strokeWidth = sw(1.3f), cap = StrokeCap.Round)
                    // glowing dot
                    drawCircle(dot.copy(alpha = 0.22f), radius = 5.2f * u, center = pt(39.5f, 39.5f))
                    drawCircle(Brush.radialGradient(listOf(Color.White, dot, dot.copy(alpha = 0.85f)), center = pt(39.5f, 39.5f), radius = 3.2f * u), radius = 3.0f * u, center = pt(39.5f, 39.5f))
                    rotate(45f, pivot = pt(24f, 24f)) {
                        val body = Path().apply {
                            moveTo(px(21.2f), py(6.2f))
                            quadraticTo(px(21.2f), py(4.8f), px(22.6f), py(4.8f))
                            lineTo(px(25.4f), py(4.8f))
                            quadraticTo(px(26.8f), py(4.8f), px(26.8f), py(6.2f))
                            lineTo(px(26.5f), py(30.5f))
                            lineTo(px(21.5f), py(30.5f))
                            close()
                        }
                        drawPath(body, blackBarrelBrush(21.2f, 26.8f))
                        drawPath(body, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        // pocket clip
                        val clip = Path().apply {
                            moveTo(px(26.7f), py(8f))
                            cubicTo(px(28.3f), py(8.8f), px(28.6f), py(10.4f), px(28.4f), py(13.5f))
                            lineTo(px(28.1f), py(18f))
                            quadraticTo(px(28f), py(19.4f), px(26.9f), py(19.6f))
                        }
                        drawPath(clip, silverBrush(26f, 29f), style = Stroke(sw(1.5f), cap = StrokeCap.Round))
                        // power button
                        drawRoundRect(dot, pt(22.9f, 13.5f), Size(2.2f * u, 5.5f * u), CornerRadius(1.1f * u, 1.1f * u))
                        drawRoundRect(edge, pt(22.9f, 13.5f), Size(2.2f * u, 5.5f * u), CornerRadius(1.1f * u, 1.1f * u), style = Stroke(sw(0.6f)))
                        // head + aperture
                        val head = poly(::px, ::py, 21.5f to 30.5f, 26.5f to 30.5f, 25.8f to 34.5f, 22.2f to 34.5f)
                        drawPath(head, silverBrush(21.5f, 26.5f))
                        drawPath(head, edge, style = Stroke(sw(0.7f), join = StrokeJoin.Round))
                        drawCircle(dot, radius = 1.15f * u, center = pt(24f, 35.6f))
                        drawCircle(Color.White.copy(alpha = 0.8f), radius = 0.42f * u, center = pt(23.65f, 35.25f))
                    }
                }

                SlateToolIconKind.SHAPES_DEFAULT -> {
                    val blue = cStroke(if (dynamicColor == Color.Unspecified) Color(0xFF38BDF8) else dynamicColor)
                    val teal = cStroke(Color(0xFF10B981))
                    val amber = cStroke(Color(0xFFF59E0B))
                    val useCustomSample = shapeKind == null ||
                        (resolvedSampleId != null && resolvedSampleId != EditorToolbarIconSlot.SHAPES.defaultSampleId)
                    if (!useCustomSample && shapeKind != null) {
                        val sCol = blue
                        val fillCol = sCol.copy(alpha = 0.22f)
                        when (shapeKind) {
                            ShapeKind.LINE -> {
                                drawLine(sCol, pt(9f, 38f), pt(39f, 10f), strokeWidth = sw(3.0f), cap = StrokeCap.Round)
                                drawCircle(sCol, radius = 2.6f * u, center = pt(9f, 38f))
                                drawCircle(sCol, radius = 2.6f * u, center = pt(39f, 10f))
                            }
                            ShapeKind.ARROW -> {
                                drawLine(sCol, pt(9f, 38f), pt(36f, 13f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                                val head = poly(::px, ::py, 39f to 10f, 35.5f to 22f, 27f to 13.5f)
                                drawPath(head, sCol)
                            }
                            ShapeKind.DOUBLE_ARROW -> {
                                drawLine(sCol, pt(13f, 34f), pt(35f, 14f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                                drawPath(poly(::px, ::py, 39f to 10f, 35.5f to 20f, 29f to 13.5f), sCol)
                                drawPath(poly(::px, ::py, 9f to 38f, 19f to 34.5f, 12.5f to 28f), sCol)
                            }
                            ShapeKind.CURVED_LINE -> {
                                val curve = Path().apply {
                                    moveTo(px(8f), py(36f))
                                    cubicTo(px(16f), py(8f), px(32f), py(40f), px(40f), py(12f))
                                }
                                drawPath(curve, sCol, style = Stroke(sw(2.8f), cap = StrokeCap.Round))
                            }
                            ShapeKind.CIRCLE, ShapeKind.OVAL -> {
                                drawRoundRect(
                                    fillCol,
                                    pt(8f, if (shapeKind == ShapeKind.OVAL) 13f else 9f),
                                    Size(32f * u, (if (shapeKind == ShapeKind.OVAL) 22f else 30f) * u),
                                    CornerRadius(16f * u, 16f * u)
                                )
                                drawRoundRect(
                                    sCol,
                                    pt(8f, if (shapeKind == ShapeKind.OVAL) 13f else 9f),
                                    Size(32f * u, (if (shapeKind == ShapeKind.OVAL) 22f else 30f) * u),
                                    CornerRadius(16f * u, 16f * u),
                                    style = Stroke(sw(2.7f))
                                )
                            }
                            ShapeKind.RECTANGLE, ShapeKind.ROUNDED_RECT -> {
                                val cr = if (shapeKind == ShapeKind.ROUNDED_RECT) 8f * u else 2.2f * u
                                drawRoundRect(fillCol, pt(9f, 12f), Size(30f * u, 24f * u), CornerRadius(cr, cr))
                                drawRoundRect(sCol, pt(9f, 12f), Size(30f * u, 24f * u), CornerRadius(cr, cr), style = Stroke(sw(2.7f)))
                            }
                            ShapeKind.SQUARE, ShapeKind.ROUNDED_SQUARE -> {
                                val cr = if (shapeKind == ShapeKind.ROUNDED_SQUARE) 8f * u else 2.2f * u
                                drawRoundRect(fillCol, pt(10f, 10f), Size(28f * u, 28f * u), CornerRadius(cr, cr))
                                drawRoundRect(sCol, pt(10f, 10f), Size(28f * u, 28f * u), CornerRadius(cr, cr), style = Stroke(sw(2.7f)))
                            }
                            ShapeKind.TRIANGLE, ShapeKind.RIGHT_TRIANGLE -> {
                                val tri = if (shapeKind == ShapeKind.RIGHT_TRIANGLE) {
                                    poly(::px, ::py, 10f to 38f, 10f to 10f, 38f to 38f)
                                } else {
                                    poly(::px, ::py, 24f to 9f, 39f to 38f, 9f to 38f)
                                }
                                drawPath(tri, fillCol)
                                drawPath(tri, sCol, style = Stroke(sw(2.7f), join = StrokeJoin.Round))
                            }
                            ShapeKind.PARALLELOGRAM -> {
                                val p = poly(::px, ::py, 15f to 13f, 40f to 13f, 33f to 35f, 8f to 35f)
                                drawPath(p, fillCol)
                                drawPath(p, sCol, style = Stroke(sw(2.6f), join = StrokeJoin.Round))
                            }
                            ShapeKind.TRAPEZOID -> {
                                val t = poly(::px, ::py, 15f to 13f, 33f to 13f, 40f to 35f, 8f to 35f)
                                drawPath(t, fillCol)
                                drawPath(t, sCol, style = Stroke(sw(2.6f), join = StrokeJoin.Round))
                            }
                            ShapeKind.DIAMOND, ShapeKind.RHOMBUS -> {
                                val d = poly(::px, ::py, 24f to 7f, 40f to 24f, 24f to 41f, 8f to 24f)
                                drawPath(d, fillCol)
                                drawPath(d, sCol, style = Stroke(sw(2.6f), join = StrokeJoin.Round))
                            }
                            ShapeKind.PENTAGON, ShapeKind.HEXAGON, ShapeKind.OCTAGON -> {
                                val sides = when (shapeKind) {
                                    ShapeKind.PENTAGON -> 5
                                    ShapeKind.HEXAGON -> 6
                                    else -> 8
                                }
                                val gp = Path().apply {
                                    for (i in 0 until sides) {
                                        val ang = (i * (360.0 / sides) - 90.0) * PI / 180.0
                                        val hx = 24f + 15f * cos(ang).toFloat()
                                        val hy = 24f + 15f * sin(ang).toFloat()
                                        if (i == 0) moveTo(px(hx), py(hy)) else lineTo(px(hx), py(hy))
                                    }
                                    close()
                                }
                                drawPath(gp, fillCol)
                                drawPath(gp, sCol, style = Stroke(sw(2.6f), join = StrokeJoin.Round))
                            }
                            ShapeKind.STAR -> {
                                val star = poly(
                                    ::px, ::py,
                                    24f to 7.5f, 28.4f to 17.5f, 39.5f to 18.8f, 31.2f to 26.2f, 33.4f to 37.5f,
                                    24f to 31.8f, 14.6f to 37.5f, 16.8f to 26.2f, 8.5f to 18.8f, 19.6f to 17.5f
                                )
                                drawPath(star, fillCol)
                                drawPath(star, sCol, style = Stroke(sw(2.4f), join = StrokeJoin.Round))
                            }
                            ShapeKind.HEART -> {
                                val hp = Path().apply {
                                    moveTo(px(24f), py(39f))
                                    cubicTo(px(8f), py(29f), px(8f), py(12f), px(17.5f), py(11f))
                                    cubicTo(px(22f), py(10.5f), px(24f), py(15f), px(24f), py(16.5f))
                                    cubicTo(px(24f), py(15f), px(26f), py(10.5f), px(30.5f), py(11f))
                                    cubicTo(px(40f), py(12f), px(40f), py(29f), px(24f), py(39f))
                                    close()
                                }
                                drawPath(hp, fillCol)
                                drawPath(hp, sCol, style = Stroke(sw(2.4f), join = StrokeJoin.Round))
                            }
                            ShapeKind.CALLOUT -> {
                                val cb = poly(::px, ::py, 9f to 10f, 39f to 10f, 39f to 31f, 23f to 31f, 15f to 39f, 16f to 31f, 9f to 31f)
                                drawPath(cb, fillCol)
                                drawPath(cb, sCol, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                            }
                            ShapeKind.BRACKET -> {
                                val bp = Path().apply {
                                    moveTo(px(28f), py(9f))
                                    lineTo(px(18f), py(9f))
                                    lineTo(px(18f), py(39f))
                                    lineTo(px(28f), py(39f))
                                }
                                drawPath(bp, sCol, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            ShapeKind.CHECKMARK -> {
                                val ck = Path().apply {
                                    moveTo(px(10f), py(25f))
                                    lineTo(px(20f), py(35f))
                                    lineTo(px(38f), py(13f))
                                }
                                drawPath(ck, sCol, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            ShapeKind.CROSS -> {
                                drawLine(sCol, pt(12f, 12f), pt(36f, 36f), strokeWidth = sw(3.0f), cap = StrokeCap.Round)
                                drawLine(sCol, pt(36f, 12f), pt(12f, 36f), strokeWidth = sw(3.0f), cap = StrokeCap.Round)
                            }
                        }
                    } else {
                        when (resolvedSampleId) {
                            "shp_nested_geo" -> {
                                val hex = Path().apply {
                                    for (i in 0 until 6) {
                                        val ang = (i * 60.0 - 90.0) * PI / 180.0
                                        val hx = 22f + 13f * cos(ang).toFloat()
                                        val hy = 25f + 13f * sin(ang).toFloat()
                                        if (i == 0) moveTo(px(hx), py(hy)) else lineTo(px(hx), py(hy))
                                    }
                                    close()
                                }
                                drawPath(hex, blue.copy(alpha = 0.20f))
                                drawPath(hex, blue, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                                drawCircle(teal.copy(alpha = 0.26f), radius = 8.5f * u, center = pt(32f, 16f))
                                drawCircle(teal, radius = 8.5f * u, center = pt(32f, 16f), style = Stroke(sw(2.3f)))
                            }
                            "shp_ruler_angle" -> {
                                val tri = poly(::px, ::py, 9f to 38f, 9f to 10f, 38f to 38f)
                                drawPath(tri, blue.copy(alpha = 0.20f))
                                drawPath(tri, blue, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                                val cut = poly(::px, ::py, 15f to 32f, 15f to 22f, 25f to 32f)
                                drawPath(cut, barrelLight)
                                drawPath(cut, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                                drawCircle(amber, radius = 6.2f * u, center = pt(33f, 15.5f), style = Stroke(sw(2.4f)))
                            }
                            "shp_3d_cube" -> {
                                val topFace = poly(::px, ::py, 24f to 8f, 38f to 16f, 24f to 24f, 10f to 16f)
                                val leftFace = poly(::px, ::py, 10f to 16f, 24f to 24f, 24f to 40f, 10f to 32f)
                                val rightFace = poly(::px, ::py, 24f to 24f, 38f to 16f, 38f to 32f, 24f to 40f)
                                drawPath(topFace, blue.copy(alpha = 0.36f))
                                drawPath(leftFace, teal.copy(alpha = 0.28f))
                                drawPath(rightFace, blue.copy(alpha = 0.16f))
                                listOf(topFace, leftFace, rightFace).forEach {
                                    drawPath(it, blue, style = Stroke(sw(2.2f), join = StrokeJoin.Round))
                                }
                            }
                            else -> {
                                drawCircle(blue.copy(alpha = 0.22f), radius = 9.5f * u, center = pt(31f, 17f))
                                drawCircle(blue, radius = 9.5f * u, center = pt(31f, 17f), style = Stroke(sw(2.5f)))
                                drawRoundRect(teal.copy(alpha = 0.24f), pt(8.5f, 21f), Size(16.5f * u, 16.5f * u), CornerRadius(2.4f * u, 2.4f * u))
                                drawRoundRect(teal, pt(8.5f, 21f), Size(16.5f * u, 16.5f * u), CornerRadius(2.4f * u, 2.4f * u), style = Stroke(sw(2.5f)))
                                val tri = poly(::px, ::py, 30.5f to 22f, 40f to 39.5f, 21f to 39.5f)
                                drawPath(tri, barrelLight)
                                drawPath(tri, amber.copy(alpha = 0.30f))
                                drawPath(tri, amber, style = Stroke(sw(2.5f), join = StrokeJoin.Round))
                            }
                        }
                    }
                }

                SlateToolIconKind.INSERT_PLUS -> {
                    when (resolvedSampleId) {
                        "ins_grid_plus" -> {
                            listOf(pt(9f, 9f), pt(26f, 9f), pt(9f, 26f)).forEach { p ->
                                drawRoundRect(outline.copy(alpha = 0.16f), p, Size(13f * u, 13f * u), CornerRadius(3.5f * u, 3.5f * u))
                                drawRoundRect(outline.copy(alpha = 0.72f), p, Size(13f * u, 13f * u), CornerRadius(3.5f * u, 3.5f * u), style = Stroke(sw(1.8f)))
                            }
                            drawRoundRect(themeAccent, pt(26f, 26f), Size(13f * u, 13f * u), CornerRadius(4f * u, 4f * u))
                            drawLine(slateTheme.accentFg, pt(32.5f, 29f), pt(32.5f, 36f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29f, 32.5f), pt(36f, 32.5f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                        "ins_layer_stack" -> {
                            drawRoundRect(slateTheme.secondary.copy(alpha = 0.25f), pt(12f, 8f), Size(25f * u, 25f * u), CornerRadius(6f * u, 6f * u))
                            drawRoundRect(barrelLight, pt(8.5f, 12.5f), Size(25f * u, 25f * u), CornerRadius(6f * u, 6f * u))
                            drawRoundRect(themeAccent, pt(8.5f, 12.5f), Size(25f * u, 25f * u), CornerRadius(6f * u, 6f * u), style = Stroke(sw(2.2f)))
                            drawLine(themeAccent, pt(21f, 18.5f), pt(21f, 31.5f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                            drawLine(themeAccent, pt(14.5f, 25f), pt(27.5f, 25f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                        }
                        "ins_clean_ring" -> {
                            drawCircle(themeAccent.copy(alpha = 0.16f), radius = 16.5f * u, center = pt(24f, 24f))
                            drawCircle(themeAccent, radius = 16.5f * u, center = pt(24f, 24f), style = Stroke(sw(2.5f)))
                            drawLine(themeAccent, pt(24f, 15f), pt(24f, 33f), strokeWidth = sw(3.2f), cap = StrokeCap.Round)
                            drawLine(themeAccent, pt(15f, 24f), pt(33f, 24f), strokeWidth = sw(3.2f), cap = StrokeCap.Round)
                        }
                        else -> {
                            // HTML insert: নীল gradient বৃত্ত, সাদা plus
                            drawCircle(
                                Brush.linearGradient(listOf(Color(0xFF7DB4F2), Color(0xFF2F7FE0), Color(0xFF155DA8)), start = pt(8f, 8f), end = pt(40f, 40f)),
                                radius = 17f * u, center = pt(24f, 24f)
                            )
                            drawCircle(Color.White.copy(alpha = 0.35f), radius = 6f * u, center = pt(18f, 16.5f))
                            drawLine(Color.White, pt(24f, 15f), pt(24f, 33f), strokeWidth = sw(4.8f), cap = StrokeCap.Round)
                            drawLine(Color.White, pt(15f, 24f), pt(33f, 24f), strokeWidth = sw(4.8f), cap = StrokeCap.Round)
                        }
                    }
                }

                SlateToolIconKind.TREASURE_BOX -> {
                    val woodDark = if (isDarkSurface) Color(0xFFB45309) else Color(0xFF92400E)
                    val woodWarm = Color(0xFFD97706)
                    val gold = Color(0xFFFBBF24)
                    when (resolvedSampleId) {
                        "tr_briefcase" -> {
                            drawRoundRect(outline, pt(18f, 8.5f), Size(12f * u, 6.5f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(2.4f)))
                            drawRoundRect(themeAccent, pt(8f, 14.5f), Size(32f * u, 23f * u), CornerRadius(4.5f * u, 4.5f * u))
                            drawRoundRect(outline, pt(8f, 14.5f), Size(32f * u, 23f * u), CornerRadius(4.5f * u, 4.5f * u), style = Stroke(sw(2.0f)))
                            drawLine(Color.White.copy(alpha = 0.7f), pt(8f, 24.5f), pt(40f, 24.5f), strokeWidth = sw(1.8f))
                            drawRoundRect(gold, pt(21f, 21.5f), Size(6f * u, 6f * u), CornerRadius(1.5f * u, 1.5f * u))
                        }
                        "tr_vault_gem" -> {
                            val gem = poly(::px, ::py, 15f to 10f, 33f to 10f, 40f to 19f, 24f to 38f, 8f to 19f)
                            drawPath(gem, slateTheme.secondary.copy(alpha = 0.35f))
                            drawPath(gem, slateTheme.accent, style = Stroke(sw(2.4f), join = StrokeJoin.Round))
                            drawLine(slateTheme.accent, pt(8f, 19f), pt(40f, 19f), strokeWidth = sw(1.8f))
                            drawLine(slateTheme.accent, pt(18f, 19f), pt(24f, 38f), strokeWidth = sw(1.6f))
                            drawLine(slateTheme.accent, pt(30f, 19f), pt(24f, 38f), strokeWidth = sw(1.6f))
                        }
                        "tr_drawer_grid" -> {
                            drawRoundRect(barrelMid, pt(9f, 9f), Size(30f * u, 30f * u), CornerRadius(4.5f * u, 4.5f * u))
                            drawRoundRect(outline, pt(9f, 9f), Size(30f * u, 30f * u), CornerRadius(4.5f * u, 4.5f * u), style = Stroke(sw(2.1f)))
                            drawLine(outline, pt(9f, 24f), pt(39f, 24f), strokeWidth = sw(1.9f))
                            drawRoundRect(gold, pt(19f, 14.5f), Size(10f * u, 3.8f * u), CornerRadius(1.9f * u, 1.9f * u))
                            drawRoundRect(gold, pt(19f, 29.5f), Size(10f * u, 3.8f * u), CornerRadius(1.9f * u, 1.9f * u))
                        }
                        else -> {
                            val lid = Path().apply {
                                moveTo(px(8.5f), py(21.5f))
                                cubicTo(px(9.5f), py(11.5f), px(38.5f), py(11.5f), px(39.5f), py(21.5f))
                                close()
                            }
                            drawPath(lid, woodWarm)
                            drawPath(lid, outline, style = Stroke(sw(2.0f), join = StrokeJoin.Round))
                            drawRoundRect(woodDark, pt(8.5f, 21.5f), Size(31f * u, 16.5f * u), CornerRadius(3.2f * u, 3.2f * u))
                            drawRoundRect(outline, pt(8.5f, 21.5f), Size(31f * u, 16.5f * u), CornerRadius(3.2f * u, 3.2f * u), style = Stroke(sw(2.0f)))
                            drawRect(gold, pt(14.5f, 14.8f), Size(3.6f * u, 23.0f * u))
                            drawRect(gold, pt(29.9f, 14.8f), Size(3.6f * u, 23.0f * u))
                            drawRoundRect(gold, pt(20.6f, 18.8f), Size(6.8f * u, 8.2f * u), CornerRadius(1.8f * u, 1.8f * u))
                            drawRoundRect(outline, pt(20.6f, 18.8f), Size(6.8f * u, 8.2f * u), CornerRadius(1.8f * u, 1.8f * u), style = Stroke(sw(1.6f)))
                            drawCircle(outline, radius = 1.2f * u, center = pt(24f, 22.8f))
                            drawLine(gold, pt(37.5f, 7.5f), pt(37.5f, 12.5f), strokeWidth = sw(1.8f), cap = StrokeCap.Round)
                            drawLine(gold, pt(35f, 10f), pt(40f, 10f), strokeWidth = sw(1.8f), cap = StrokeCap.Round)
                        }
                    }
                }

                SlateToolIconKind.ADD_PAGE -> {
                    when (resolvedSampleId) {
                        "pg_stack" -> {
                            drawRoundRect(barrelMid, pt(13f, 6.5f), Size(22f * u, 28f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(outline.copy(alpha = 0.6f), pt(13f, 6.5f), Size(22f * u, 28f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(1.6f)))
                            drawRoundRect(barrelLight, pt(8.5f, 10.5f), Size(22f * u, 28f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(outline, pt(8.5f, 10.5f), Size(22f * u, 28f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(2.0f)))
                            drawCircle(themeAccent, radius = 8.4f * u, center = pt(33.5f, 34.0f))
                            drawLine(slateTheme.accentFg, pt(33.5f, 29.8f), pt(33.5f, 38.2f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29.3f, 34.0f), pt(37.7f, 34.0f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                        "pg_ruled_pad" -> {
                            drawRoundRect(barrelLight, pt(9.5f, 9f), Size(25f * u, 30f * u), CornerRadius(3.5f * u, 3.5f * u))
                            drawRoundRect(outline, pt(9.5f, 9f), Size(25f * u, 30f * u), CornerRadius(3.5f * u, 3.5f * u), style = Stroke(sw(2.0f)))
                            listOf(14f, 20f, 26f, 31f).forEach { rx ->
                                drawLine(themeAccent, pt(rx, 6.5f), pt(rx, 11.5f), strokeWidth = sw(2.0f), cap = StrokeCap.Round)
                            }
                            drawLine(outline.copy(alpha = 0.45f), pt(13.5f, 18f), pt(30f, 18f), strokeWidth = sw(1.6f))
                            drawLine(outline.copy(alpha = 0.45f), pt(13.5f, 24f), pt(27f, 24f), strokeWidth = sw(1.6f))
                            drawCircle(themeAccent, radius = 8.4f * u, center = pt(33.5f, 34.0f))
                            drawLine(slateTheme.accentFg, pt(33.5f, 29.8f), pt(33.5f, 38.2f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29.3f, 34.0f), pt(37.7f, 34.0f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                        "pg_tab_slide" -> {
                            drawRoundRect(barrelLight, pt(7f, 11f), Size(32f * u, 22f * u), CornerRadius(4f * u, 4f * u))
                            drawRoundRect(outline, pt(7f, 11f), Size(32f * u, 22f * u), CornerRadius(4f * u, 4f * u), style = Stroke(sw(2.1f)))
                            drawRect(themeAccent.copy(alpha = 0.25f), pt(10f, 14f), Size(26f * u, 5f * u))
                            drawCircle(themeAccent, radius = 8.4f * u, center = pt(34.0f, 33.5f))
                            drawLine(slateTheme.accentFg, pt(34.0f, 29.3f), pt(34.0f, 37.7f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29.8f, 33.5f), pt(38.2f, 33.5f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                        else -> {
                            val pageShape = Path().apply {
                                moveTo(px(10f), py(7f))
                                lineTo(px(27f), py(7f))
                                lineTo(px(34f), py(14f))
                                lineTo(px(34f), py(39f))
                                lineTo(px(10f), py(39f))
                                close()
                            }
                            drawPath(pageShape, barrelLight)
                            drawPath(pageShape, outline, style = Stroke(sw(2.1f), join = StrokeJoin.Round))
                            val fold = poly(::px, ::py, 27f to 7f, 27f to 14f, 34f to 14f)
                            drawPath(fold, metallicSilver)
                            drawPath(fold, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                            drawLine(outline.copy(alpha = 0.4f), pt(14.5f, 19.5f), pt(26.5f, 19.5f), strokeWidth = sw(1.6f), cap = StrokeCap.Round)
                            drawLine(outline.copy(alpha = 0.4f), pt(14.5f, 25.0f), pt(23.5f, 25.0f), strokeWidth = sw(1.6f), cap = StrokeCap.Round)
                            drawCircle(themeAccent, radius = 8.4f * u, center = pt(33.5f, 34.0f))
                            drawCircle(barrelLight, radius = 8.4f * u, center = pt(33.5f, 34.0f), style = Stroke(sw(1.4f)))
                            drawLine(slateTheme.accentFg, pt(33.5f, 29.8f), pt(33.5f, 38.2f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                            drawLine(slateTheme.accentFg, pt(29.3f, 34.0f), pt(37.7f, 34.0f), strokeWidth = sw(2.3f), cap = StrokeCap.Round)
                        }
                    }
                }

                SlateToolIconKind.INSERT_IMAGE -> {
                    when (resolvedSampleId) {
                        "ins_img_polaroid" -> {
                            drawRoundRect(barrelLight, pt(9f, 8f), Size(30f * u, 33f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(outline, pt(9f, 8f), Size(30f * u, 33f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(1.9f)))
                            drawRect(cFill(Color(0xFF0EA5E9), 0.25f), pt(12f, 11f), Size(24f * u, 20f * u))
                            drawCircle(Color(0xFFF59E0B), radius = 2.8f * u, center = pt(30f, 16f))
                            val mtn = poly(::px, ::py, 13f to 31f, 20f to 20f, 26f to 27f, 30f to 23f, 35f to 31f)
                            drawPath(mtn, cFill(Color(0xFF6366F1)))
                        }
                        "ins_img_emerald" -> {
                            val em = cStroke(Color(0xFF10B981))
                            drawRoundRect(em.copy(alpha = 0.16f), pt(7.5f, 10f), Size(33f * u, 28f * u), CornerRadius(5f * u, 5f * u))
                            drawRoundRect(em, pt(7.5f, 10f), Size(33f * u, 28f * u), CornerRadius(5f * u, 5f * u), style = Stroke(sw(2.5f)))
                            drawCircle(Color(0xFFF59E0B), radius = 3.2f * u, center = pt(16f, 18f))
                            val mtn = poly(::px, ::py, 11f to 34f, 21f to 20f, 29f to 30f, 33f to 25f, 38f to 34f)
                            drawPath(mtn, em)
                        }
                        "ins_img_gallery" -> {
                            val vio = cStroke(Color(0xFF8B5CF6))
                            drawRoundRect(vio.copy(alpha = 0.18f), pt(7f, 13f), Size(25f * u, 24f * u), CornerRadius(4f * u, 4f * u))
                            drawRoundRect(vio, pt(7f, 13f), Size(25f * u, 24f * u), CornerRadius(4f * u, 4f * u), style = Stroke(sw(2.0f)))
                            drawRoundRect(barrelLight, pt(15f, 9f), Size(26f * u, 26f * u), CornerRadius(4f * u, 4f * u))
                            drawRoundRect(cStroke(Color(0xFF0EA5E9)), pt(15f, 9f), Size(26f * u, 26f * u), CornerRadius(4f * u, 4f * u), style = Stroke(sw(2.3f)))
                            drawCircle(Color(0xFFF43F5E), radius = 2.8f * u, center = pt(33f, 16f))
                            val mtn = poly(::px, ::py, 18f to 31f, 24f to 21f, 29f to 28f, 33f to 24f, 38f to 31f)
                            drawPath(mtn, cFill(Color(0xFF0EA5E9)))
                        }
                        else -> {
                            val frameCol = if (isDarkSurface) Color(0xFF38BDF8) else Color(0xFF0284C7)
                            drawRoundRect(barrelLight, pt(8f, 10f), Size(32f * u, 28f * u), CornerRadius(4.4f * u, 4.4f * u))
                            drawRoundRect(frameCol, pt(8f, 10f), Size(32f * u, 28f * u), CornerRadius(4.4f * u, 4.4f * u), style = Stroke(sw(2.5f)))
                            drawCircle(Color(0xFFF59E0B), radius = 3.2f * u, center = pt(31f, 18f))
                            val mtn = poly(::px, ::py, 11.5f to 34f, 20f to 22f, 26.5f to 30.5f, 30.8f to 25.5f, 36.5f to 34f)
                            drawPath(mtn, if (isDarkSurface) Color(0xFF2DD4BF) else Color(0xFF0F766E))
                        }
                    }
                }

                SlateToolIconKind.INSERT_SIGNATURE -> {
                    val sigCol = when (resolvedSampleId) {
                        "ins_sig_gold" -> cStroke(Color(0xFFF59E0B))
                        "ins_sig_violet" -> cStroke(Color(0xFF8B5CF6))
                        "ins_sig_scroll" -> cStroke(Color(0xFF0EA5E9))
                        else -> if (isDarkSurface) Color(0xFF4ADE80) else Color(0xFF15803D)
                    }
                    if (resolvedSampleId == "ins_sig_scroll") {
                        drawRoundRect(sigCol.copy(alpha = 0.14f), pt(7f, 10f), Size(34f * u, 28f * u), CornerRadius(5f * u, 5f * u))
                        drawRoundRect(sigCol, pt(7f, 10f), Size(34f * u, 28f * u), CornerRadius(5f * u, 5f * u), style = Stroke(sw(2.1f)))
                    }
                    val wave = Path().apply {
                        moveTo(px(9f), py(33f))
                        cubicTo(px(12.5f), py(24f), px(17f), py(24f), px(19f), py(32.5f))
                        cubicTo(px(21f), py(38f), px(24.5f), py(37.5f), px(27.5f), py(30.5f))
                        quadraticTo(px(31f), py(26f), px(38.5f), py(31f))
                    }
                    drawPath(wave, sigCol, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    rotate(40f, pivot = pt(31f, 17f)) {
                        val penBody = poly(::px, ::py, 28.2f to 7.5f, 33.8f to 7.5f, 33.8f to 22f, 31f to 27.5f, 28.2f to 22f)
                        drawPath(penBody, sigCol)
                        drawPath(penBody, outline, style = Stroke(sw(1.6f), join = StrokeJoin.Round))
                    }
                }

                SlateToolIconKind.INSERT_STAMP -> {
                    val stampCol = when (resolvedSampleId) {
                        "ins_stamp_crimson" -> cStroke(Color(0xFF059669))
                        "ins_stamp_star" -> cStroke(Color(0xFFF59E0B))
                        "ins_stamp_royal" -> cStroke(Color(0xFF2563EB))
                        else -> if (isDarkSurface) Color(0xFFFB7185) else Color(0xFFDC2626)
                    }
                    if (resolvedSampleId == "ins_stamp_star") {
                        drawCircle(stampCol.copy(alpha = 0.18f), radius = 16.5f * u, center = pt(24f, 24f))
                        drawCircle(stampCol, radius = 16.5f * u, center = pt(24f, 24f), style = Stroke(sw(2.5f)))
                        drawCircle(stampCol, radius = 12.2f * u, center = pt(24f, 24f), style = Stroke(sw(1.4f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * u, 2.5f * u))))
                        val star = poly(::px, ::py, 24f to 14f, 26.8f to 20.5f, 33.8f to 21.1f, 28.5f to 25.6f, 30.1f to 32.5f, 24f to 28.8f, 17.9f to 32.5f, 19.5f to 25.6f, 14.2f to 21.1f, 21.2f to 20.5f)
                        drawPath(star, stampCol)
                    } else {
                        drawCircle(Color(0xFFF59E0B), radius = 5.5f * u, center = pt(24f, 12.5f))
                        drawCircle(outline, radius = 5.5f * u, center = pt(24f, 12.5f), style = Stroke(sw(2f)))
                        val neck = poly(::px, ::py, 20.5f to 16.5f, 27.5f to 16.5f, 29f to 26.5f, 19f to 26.5f)
                        drawPath(neck, Color(0xFFD97706))
                        drawPath(neck, outline, style = Stroke(sw(2f), join = StrokeJoin.Round))
                        drawRoundRect(metallicSilver, pt(10f, 26.5f), Size(28f * u, 6.5f * u), CornerRadius(2.5f * u, 2.5f * u))
                        drawRoundRect(outline, pt(10f, 26.5f), Size(28f * u, 6.5f * u), CornerRadius(2.5f * u, 2.5f * u), style = Stroke(sw(2f)))
                        drawRoundRect(stampCol, pt(10f, 35.5f), Size(28f * u, 4.5f * u), CornerRadius(2f * u, 2f * u))
                    }
                }

                SlateToolIconKind.INSERT_STICKER -> {
                    val (stickerBg, borderCol, badgeCol) = when (resolvedSampleId) {
                        "ins_sticker_sparkle" -> Triple(Color(0xFFD1FAE5), cStroke(Color(0xFF10B981)), Color(0xFF059669))
                        "ins_sticker_heart" -> Triple(Color(0xFFFCE7F3), cStroke(Color(0xFFEC4899)), Color(0xFFE11D48))
                        "ins_sticker_rocket" -> Triple(Color(0xFFDBEAFE), cStroke(Color(0xFF2563EB)), Color(0xFFEA580C))
                        else -> Triple(Color(0xFFFEF08A), if (isDarkSurface) Color(0xFFFBBF24) else Color(0xFFD97706), Color(0xFFEA580C))
                    }
                    val sheet = Path().apply {
                        moveTo(px(10f), py(10f))
                        lineTo(px(38f), py(10f))
                        lineTo(px(38f), py(28.5f))
                        lineTo(px(28.5f), py(38f))
                        lineTo(px(10f), py(38f))
                        close()
                    }
                    drawPath(sheet, stickerBg)
                    drawPath(sheet, borderCol, style = Stroke(sw(2.4f), join = StrokeJoin.Round))
                    val fold = poly(::px, ::py, 28.5f to 28.5f, 38f to 28.5f, 28.5f to 38f)
                    drawPath(fold, borderCol.copy(alpha = 0.5f))
                    drawPath(fold, borderCol, style = Stroke(sw(1.8f), join = StrokeJoin.Round))
                    val star = poly(
                        ::px, ::py,
                        22.5f to 15f, 24.4f to 19.6f, 29.2f to 20.1f, 25.6f to 23.3f, 26.6f to 28f,
                        22.5f to 25.5f, 18.4f to 28f, 19.4f to 23.3f, 15.8f to 20.1f, 20.6f to 19.6f
                    )
                    drawPath(star, badgeCol)
                }

                SlateToolIconKind.INSERT_LINK -> {
                    val linkCol = when (resolvedSampleId) {
                        "ins_link_emerald" -> cStroke(Color(0xFF10B981))
                        "ins_link_chain" -> cStroke(Color(0xFF8B5CF6))
                        "ins_link_portal" -> cStroke(Color(0xFFF59E0B))
                        else -> if (isDarkSurface) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    }
                    val angle = if (resolvedSampleId == "ins_link_portal") 0f else -45f
                    rotate(angle, pivot = pt(24f, 24f)) {
                        drawRoundRect(
                            color = linkCol,
                            topLeft = pt(7.5f, 18.5f),
                            size = Size(16f * u, 11f * u),
                            cornerRadius = CornerRadius(5.5f * u, 5.5f * u),
                            style = Stroke(sw(3.1f))
                        )
                        drawRoundRect(
                            color = linkCol,
                            topLeft = pt(24.5f, 18.5f),
                            size = Size(16f * u, 11f * u),
                            cornerRadius = CornerRadius(5.5f * u, 5.5f * u),
                            style = Stroke(sw(3.1f))
                        )
                        drawLine(linkCol, pt(18.5f, 24f), pt(29.5f, 24f), strokeWidth = sw(3.1f), cap = StrokeCap.Round)
                    }
                }

                SlateToolIconKind.INSERT_VOICE_NOTE -> {
                    val micCol = when (resolvedSampleId) {
                        "ins_voice_teal" -> cStroke(Color(0xFF0EA5E9))
                        "ins_voice_violet" -> cStroke(Color(0xFF8B5CF6))
                        "ins_voice_amber" -> cStroke(Color(0xFFF59E0B))
                        else -> if (isDarkSurface) Color(0xFF34D399) else Color(0xFF059669)
                    }
                    if (resolvedSampleId == "ins_voice_amber") {
                        listOf(10f to 16f, 17f to 10f, 24f to 7f, 31f to 12f, 38f to 18f).forEach { (xPos, topY) ->
                            drawLine(micCol, pt(xPos, topY), pt(xPos, 48f - topY), strokeWidth = sw(3.5f), cap = StrokeCap.Round)
                        }
                    } else {
                        drawRoundRect(micCol.copy(alpha = 0.22f), pt(18.5f, 9f), Size(11f * u, 18.5f * u), CornerRadius(5.5f * u, 5.5f * u))
                        drawRoundRect(micCol, pt(18.5f, 9f), Size(11f * u, 18.5f * u), CornerRadius(5.5f * u, 5.5f * u), style = Stroke(sw(2.5f)))
                        val cradle = Path().apply {
                            moveTo(px(14f), py(23f))
                            cubicTo(px(14f), py(32.5f), px(34f), py(32.5f), px(34f), py(23f))
                        }
                        drawPath(cradle, micCol, style = Stroke(sw(2.5f), cap = StrokeCap.Round))
                        drawLine(micCol, pt(24f, 30.5f), pt(24f, 38.5f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                        drawLine(micCol, pt(18f, 38.5f), pt(30f, 38.5f), strokeWidth = sw(2.6f), cap = StrokeCap.Round)
                        val wave = Path().apply {
                            moveTo(px(37.5f), py(16f))
                            quadraticTo(px(41f), py(21f), px(37.5f), py(26f))
                        }
                        drawPath(wave, micCol, style = Stroke(sw(2.2f), cap = StrokeCap.Round))
                    }
                }

                SlateToolIconKind.INSERT_STICKY_NOTE -> {
                    val (noteFill, noteEdge, foldCol) = when (resolvedSampleId) {
                        "ins_sticky_mint" -> Triple(Color(0xFFD1FAE5), cStroke(Color(0xFF059669)), Color(0xFF6EE7B7))
                        "ins_sticky_pink" -> Triple(Color(0xFFFCE7F3), cStroke(Color(0xFFDB2777)), Color(0xFFF9A8D4))
                        "ins_sticky_sky" -> Triple(Color(0xFFE0F2FE), cStroke(Color(0xFF0284C7)), Color(0xFF7DD3FC))
                        else -> Triple(Color(0xFFFEF08A), if (isDarkSurface) Color(0xFFFACC15) else Color(0xFFD97706), Color(0xFFFDE047))
                    }
                    val body = Path().apply {
                        moveTo(px(10f), py(9.5f))
                        lineTo(px(38f), py(9.5f))
                        lineTo(px(38f), py(29f))
                        lineTo(px(29f), py(38.5f))
                        lineTo(px(10f), py(38.5f))
                        close()
                    }
                    drawPath(body, noteFill)
                    drawPath(body, noteEdge, style = Stroke(sw(2.3f), join = StrokeJoin.Round))
                    val fold = poly(::px, ::py, 29f to 29f, 38f to 29f, 29f to 38.5f)
                    drawPath(fold, foldCol)
                    drawPath(fold, noteEdge, style = Stroke(sw(1.8f), join = StrokeJoin.Round))
                    drawLine(noteEdge.copy(alpha = 0.85f), pt(15.5f, 17f), pt(32f, 17f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                    drawLine(noteEdge.copy(alpha = 0.85f), pt(15.5f, 23f), pt(29f, 23f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                    drawLine(noteEdge.copy(alpha = 0.85f), pt(15.5f, 29f), pt(24f, 29f), strokeWidth = sw(2.1f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.UNDO_ARROW -> {
                    val sky = cStroke(Color(0xFF38BDF8))
                    val em = cStroke(Color(0xFF10B981))
                    val amb = cStroke(Color(0xFFF59E0B))
                    val vio = cStroke(Color(0xFFA78bfa))
                    when (resolvedSampleId) {
                        "undo_emerald" -> {
                            drawCircle(em.copy(alpha = 0.18f), radius = 17.5f * u, center = pt(24f, 24f))
                            drawPath(Path().apply { moveTo(px(18f), py(24f)); lineTo(px(12f), py(18f)); lineTo(px(18f), py(12f)) }, em, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val arc = Path().apply {
                                moveTo(px(12f), py(18f))
                                lineTo(px(26f), py(18f))
                                cubicTo(px(36f), py(18f), px(36f), py(34f), px(26f), py(34f))
                                lineTo(px(21f), py(34f))
                            }
                            drawPath(arc, em, style = Stroke(sw(3.0f), cap = StrokeCap.Round))
                        }
                        "undo_amber" -> {
                            val step = Path().apply {
                                moveTo(px(14f), py(20f)); lineTo(px(7f), py(26f)); lineTo(px(14f), py(32f))
                            }
                            drawPath(step, amb, style = Stroke(sw(3.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val curve = Path().apply {
                                moveTo(px(7f), py(26f))
                                lineTo(px(29f), py(26f))
                                cubicTo(px(39f), py(26f), px(39f), py(11f), px(29f), py(11f))
                                lineTo(px(23f), py(11f))
                            }
                            drawPath(curve, amb, style = Stroke(sw(3.2f), cap = StrokeCap.Round))
                        }
                        "undo_violet" -> {
                            drawRoundRect(vio.copy(alpha = 0.20f), pt(7f, 9f), Size(34f * u, 30f * u), CornerRadius(9f * u, 9f * u))
                            drawPath(Path().apply { moveTo(px(20f), py(28f)); lineTo(px(14f), py(22f)); lineTo(px(20f), py(16f)) }, vio, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val p = Path().apply {
                                moveTo(px(14f), py(22f))
                                lineTo(px(27f), py(22f))
                                cubicTo(px(35f), py(22f), px(35f), py(34f), px(27f), py(34f))
                                lineTo(px(23f), py(34f))
                            }
                            drawPath(p, vio, style = Stroke(sw(3.0f), cap = StrokeCap.Round))
                        }
                        else -> {
                            val head = Path().apply { moveTo(px(18f), py(28f)); lineTo(px(8.5f), py(18.5f)); lineTo(px(18f), py(9f)) }
                            drawPath(head, sky, style = Stroke(sw(3.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val sweep = Path().apply {
                                moveTo(px(8.5f), py(18.5f))
                                lineTo(px(29f), py(18.5f))
                                cubicTo(px(40f), py(18.5f), px(40f), py(39f), px(29f), py(39f))
                                lineTo(px(22f), py(39f))
                            }
                            drawPath(sweep, cStroke(Color(0xFF60A5FA)), style = Stroke(sw(3.3f), cap = StrokeCap.Round))
                        }
                    }
                }

                SlateToolIconKind.REDO_ARROW -> {
                    val sky = cStroke(Color(0xFF38BDF8))
                    val em = cStroke(Color(0xFF10B981))
                    val amb = cStroke(Color(0xFFF59E0B))
                    val vio = cStroke(Color(0xFFA78BFA))
                    when (resolvedSampleId) {
                        "redo_emerald" -> {
                            drawCircle(em.copy(alpha = 0.18f), radius = 17.5f * u, center = pt(24f, 24f))
                            drawPath(Path().apply { moveTo(px(30f), py(24f)); lineTo(px(36f), py(18f)); lineTo(px(30f), py(12f)) }, em, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val arc = Path().apply {
                                moveTo(px(36f), py(18f))
                                lineTo(px(22f), py(18f))
                                cubicTo(px(12f), py(18f), px(12f), py(34f), px(22f), py(34f))
                                lineTo(px(27f), py(34f))
                            }
                            drawPath(arc, em, style = Stroke(sw(3.0f), cap = StrokeCap.Round))
                        }
                        "redo_amber" -> {
                            drawPath(Path().apply { moveTo(px(34f), py(20f)); lineTo(px(41f), py(26f)); lineTo(px(34f), py(32f)) }, amb, style = Stroke(sw(3.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val curve = Path().apply {
                                moveTo(px(41f), py(26f))
                                lineTo(px(19f), py(26f))
                                cubicTo(px(9f), py(26f), px(9f), py(11f), px(19f), py(11f))
                                lineTo(px(25f), py(11f))
                            }
                            drawPath(curve, amb, style = Stroke(sw(3.2f), cap = StrokeCap.Round))
                        }
                        "redo_violet" -> {
                            drawRoundRect(vio.copy(alpha = 0.20f), pt(7f, 9f), Size(34f * u, 30f * u), CornerRadius(9f * u, 9f * u))
                            drawPath(Path().apply { moveTo(px(28f), py(28f)); lineTo(px(34f), py(22f)); lineTo(px(28f), py(16f)) }, vio, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val p = Path().apply {
                                moveTo(px(34f), py(22f))
                                lineTo(px(21f), py(22f))
                                cubicTo(px(13f), py(22f), px(13f), py(34f), px(21f), py(34f))
                                lineTo(px(25f), py(34f))
                            }
                            drawPath(p, vio, style = Stroke(sw(3.0f), cap = StrokeCap.Round))
                        }
                        else -> {
                            drawPath(Path().apply { moveTo(px(30f), py(28f)); lineTo(px(39.5f), py(18.5f)); lineTo(px(30f), py(9f)) }, sky, style = Stroke(sw(3.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            val sweep = Path().apply {
                                moveTo(px(39.5f), py(18.5f))
                                lineTo(px(19f), py(18.5f))
                                cubicTo(px(8f), py(18.5f), px(8f), py(39f), px(19f), py(39f))
                                lineTo(px(26f), py(39f))
                            }
                            drawPath(sweep, cStroke(Color(0xFF60A5FA)), style = Stroke(sw(3.3f), cap = StrokeCap.Round))
                        }
                    }
                }

                SlateToolIconKind.THUMBNAILS_SIDEBAR -> {
                    val ind = cStroke(Color(0xFF6366F1))
                    val sky = cStroke(Color(0xFF38BDF8))
                    val em = cStroke(Color(0xFF10B981))
                    val amb = cStroke(Color(0xFFF59E0B))
                    val rose = cStroke(Color(0xFFEC4899))
                    when (resolvedSampleId) {
                        "thumb_mosaic" -> {
                            drawRoundRect(sky.copy(alpha = 0.30f), pt(8f, 8f), Size(14f * u, 14f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(sky, pt(8f, 8f), Size(14f * u, 14f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(2.2f)))
                            drawRoundRect(em.copy(alpha = 0.30f), pt(26f, 8f), Size(14f * u, 14f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(em, pt(26f, 8f), Size(14f * u, 14f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(2.2f)))
                            drawRoundRect(amb.copy(alpha = 0.30f), pt(8f, 26f), Size(14f * u, 14f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(amb, pt(8f, 26f), Size(14f * u, 14f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(2.2f)))
                            drawRoundRect(rose.copy(alpha = 0.30f), pt(26f, 26f), Size(14f * u, 14f * u), CornerRadius(3f * u, 3f * u))
                            drawRoundRect(rose, pt(26f, 26f), Size(14f * u, 14f * u), CornerRadius(3f * u, 3f * u), style = Stroke(sw(2.2f)))
                        }
                        "thumb_stack" -> {
                            val tl = cStroke(Color(0xFF14B8A6))
                            drawRoundRect(tl.copy(alpha = 0.25f), pt(8f, 10f), Size(22f * u, 28f * u), CornerRadius(4f * u, 4f * u))
                            drawRoundRect(tl, pt(8f, 10f), Size(22f * u, 28f * u), CornerRadius(4f * u, 4f * u), style = Stroke(sw(2.4f)))
                            val back = Path().apply {
                                moveTo(px(36f), py(14f))
                                lineTo(px(36f), py(38f))
                                cubicTo(px(36f), py(41f), px(34f), py(42f), px(31f), py(42f))
                                lineTo(px(16f), py(42f))
                            }
                            drawPath(back, sky, style = Stroke(sw(2.4f), cap = StrokeCap.Round))
                        }
                        "thumb_book" -> {
                            drawRoundRect(outline.copy(alpha = 0.14f), pt(7f, 8.5f), Size(34f * u, 31f * u), CornerRadius(4f * u, 4f * u))
                            drawRoundRect(outline, pt(7f, 8.5f), Size(34f * u, 31f * u), CornerRadius(4f * u, 4f * u), style = Stroke(sw(2.2f)))
                            drawLine(sky, pt(14f, 18f), pt(34f, 18f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                            drawLine(sky, pt(14f, 26f), pt(28f, 26f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                            drawLine(sky, pt(14f, 34f), pt(22f, 34f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                        }
                        else -> {
                            drawRoundRect(ind.copy(alpha = 0.20f), pt(7f, 8.5f), Size(34f * u, 31f * u), CornerRadius(4.5f * u, 4.5f * u))
                            drawRoundRect(ind, pt(7f, 8.5f), Size(34f * u, 31f * u), CornerRadius(4.5f * u, 4.5f * u), style = Stroke(sw(2.4f)))
                            drawLine(ind, pt(18f, 8.5f), pt(18f, 39.5f), strokeWidth = sw(2.3f))
                            drawLine(amb, pt(11f, 16f), pt(14.5f, 16f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                            drawLine(amb, pt(11f, 24f), pt(14.5f, 24f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                            drawLine(amb, pt(11f, 32f), pt(14.5f, 32f), strokeWidth = sw(2.5f), cap = StrokeCap.Round)
                        }
                    }
                }

                SlateToolIconKind.FULLSCREEN_EXPAND -> {
                    val em = cStroke(Color(0xFF10B981))
                    val sky = cStroke(Color(0xFF0EA5E9))
                    val amb = cStroke(Color(0xFFF59E0B))
                    val vio = cStroke(Color(0xFF8B5CF6))
                    when (resolvedSampleId) {
                        "fs_diagonal" -> {
                            drawPath(Path().apply { moveTo(px(28f), py(8f)); lineTo(px(40f), py(8f)); lineTo(px(40f), py(20f)) }, sky, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawLine(sky, pt(40f, 8f), pt(28f, 20f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                            drawPath(Path().apply { moveTo(px(20f), py(40f)); lineTo(px(8f), py(40f)); lineTo(px(8f), py(28f)) }, sky, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawLine(sky, pt(8f, 40f), pt(20f, 28f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                        }
                        "fs_frame" -> {
                            drawRoundRect(amb.copy(alpha = 0.20f), pt(8f, 10f), Size(32f * u, 28f * u), CornerRadius(5f * u, 5f * u))
                            drawRoundRect(amb, pt(8f, 10f), Size(32f * u, 28f * u), CornerRadius(5f * u, 5f * u), style = Stroke(sw(2.5f)))
                            drawRoundRect(amb.copy(alpha = 0.38f), pt(16f, 18f), Size(16f * u, 12f * u), CornerRadius(2.5f * u, 2.5f * u))
                        }
                        "fs_dual" -> {
                            drawPath(Path().apply { moveTo(px(10f), py(18f)); lineTo(px(10f), py(10f)); lineTo(px(18f), py(10f)) }, vio, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(Path().apply { moveTo(px(30f), py(38f)); lineTo(px(38f), py(38f)); lineTo(px(38f), py(30f)) }, vio, style = Stroke(sw(2.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawLine(vio, pt(10f, 10f), pt(20f, 20f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                            drawLine(vio, pt(38f, 38f), pt(28f, 28f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                        }
                        else -> {
                            listOf(
                                pt(8f, 18f) to pt(8f, 8f) to pt(18f, 8f),
                                pt(30f, 8f) to pt(40f, 8f) to pt(40f, 18f),
                                pt(8f, 30f) to pt(8f, 40f) to pt(18f, 40f),
                                pt(30f, 40f) to pt(40f, 40f) to pt(40f, 30f)
                            ).forEach { (p12, p3) ->
                                drawPath(Path().apply { moveTo(p12.first.x, p12.first.y); lineTo(p12.second.x, p12.second.y); lineTo(p3.x, p3.y) }, em, style = Stroke(sw(3.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            drawRoundRect(em.copy(alpha = 0.28f), pt(16f, 16f), Size(16f * u, 16f * u), CornerRadius(3f * u, 3f * u))
                        }
                    }
                }

                SlateToolIconKind.MORE_MENU -> {
                    val sky = cFill(Color(0xFF38BDF8))
                    val em = cFill(Color(0xFF10B981))
                    val amb = cFill(Color(0xFFF59E0B))
                    val rose = cFill(Color(0xFFEC4899))
                    val vio = cStroke(Color(0xFFA78BFA))
                    when (resolvedSampleId) {
                        "more_pill" -> {
                            drawRoundRect(em.copy(alpha = 0.22f), pt(6f, 14f), Size(36f * u, 20f * u), CornerRadius(10f * u, 10f * u))
                            drawRoundRect(em, pt(6f, 14f), Size(36f * u, 20f * u), CornerRadius(10f * u, 10f * u), style = Stroke(sw(2.2f)))
                            drawCircle(em, radius = 2.8f * u, center = pt(16f, 24f))
                            drawCircle(em, radius = 2.8f * u, center = pt(24f, 24f))
                            drawCircle(em, radius = 2.8f * u, center = pt(32f, 24f))
                        }
                        "more_bento" -> {
                            drawCircle(rose, radius = 4.2f * u, center = pt(17f, 17f))
                            drawCircle(sky, radius = 4.2f * u, center = pt(31f, 17f))
                            drawCircle(amb, radius = 4.2f * u, center = pt(17f, 31f))
                            drawCircle(em, radius = 4.2f * u, center = pt(31f, 31f))
                        }
                        "more_sliders" -> {
                            drawLine(vio, pt(8f, 14f), pt(40f, 14f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                            drawLine(vio, pt(8f, 24f), pt(40f, 24f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                            drawLine(vio, pt(8f, 34f), pt(40f, 34f), strokeWidth = sw(2.8f), cap = StrokeCap.Round)
                            drawCircle(sky, radius = 3.6f * u, center = pt(18f, 14f))
                            drawCircle(amb, radius = 3.6f * u, center = pt(30f, 24f))
                            drawCircle(em, radius = 3.6f * u, center = pt(20f, 34f))
                        }
                        else -> {
                            drawCircle(sky, radius = 3.6f * u, center = pt(24f, 11f))
                            drawCircle(em, radius = 3.6f * u, center = pt(24f, 24f))
                            drawCircle(amb, radius = 3.6f * u, center = pt(24f, 37f))
                        }
                    }
                }

                SlateToolIconKind.BACK_ARROW -> {
                    drawLine(themeAccent, pt(30f, 9f), pt(15f, 24f), strokeWidth = sw(5.2f), cap = StrokeCap.Round)
                    drawLine(themeAccent, pt(15f, 24f), pt(30f, 39f), strokeWidth = sw(5.2f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.MENU_LINES -> {
                    drawLine(themeAccent, pt(10.5f, 15f), pt(37.5f, 15f), strokeWidth = sw(4.5f), cap = StrokeCap.Round)
                    drawLine(Color(0xFFFB8C00), pt(10.5f, 24f), pt(27f, 24f), strokeWidth = sw(4.5f), cap = StrokeCap.Round)
                    drawLine(themeAccent, pt(27f, 24f), pt(37.5f, 24f), strokeWidth = sw(4.5f), cap = StrokeCap.Round)
                    drawLine(themeAccent, pt(10.5f, 33f), pt(37.5f, 33f), strokeWidth = sw(4.5f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.SEARCH_LENS -> {
                    drawCircle(Color(0xFF8CC8FF).copy(alpha = 0.30f), radius = 12f * u, center = pt(20.5f, 20.5f))
                    drawCircle(themeAccent, radius = 12f * u, center = pt(20.5f, 20.5f), style = Stroke(sw(4.0f)))
                    val glint = Path().apply {
                        moveTo(px(14.5f), py(16f))
                        quadraticTo(px(16.5f), py(12.5f), px(20f), py(11.5f))
                    }
                    drawPath(glint, Color.White, style = Stroke(sw(3.0f), cap = StrokeCap.Round))
                    drawLine(Color(0xFF37474F), pt(29.5f, 29.5f), pt(40.5f, 40.5f), strokeWidth = sw(5.5f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.PREV_PAGE -> {
                    drawLine(slateTheme.muted, pt(30f, 10.5f), pt(16.5f, 24f), strokeWidth = sw(4.8f), cap = StrokeCap.Round)
                    drawLine(slateTheme.muted, pt(16.5f, 24f), pt(30f, 37.5f), strokeWidth = sw(4.8f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.NEXT_PAGE -> {
                    drawLine(slateTheme.text, pt(18f, 10.5f), pt(31.5f, 24f), strokeWidth = sw(4.8f), cap = StrokeCap.Round)
                    drawLine(slateTheme.text, pt(31.5f, 24f), pt(18f, 37.5f), strokeWidth = sw(4.8f), cap = StrokeCap.Round)
                }

                SlateToolIconKind.PAGES_GRID -> {
                    drawRoundRect(Color(0xFF29B6F6), pt(6f, 6f), Size(15.5f * u, 15.5f * u), CornerRadius(3f * u, 3f * u))
                    drawRoundRect(Color(0xFFFB8C00), pt(26.5f, 6f), Size(15.5f * u, 15.5f * u), CornerRadius(3f * u, 3f * u))
                    drawRoundRect(themeAccent, pt(6f, 26.5f), Size(15.5f * u, 15.5f * u), CornerRadius(3f * u, 3f * u))
                    drawRoundRect(Color(0xFFAB47BC), pt(26.5f, 26.5f), Size(15.5f * u, 15.5f * u), CornerRadius(3f * u, 3f * u))
                }

                SlateToolIconKind.TEXT_STYLE -> Unit
            }
        }
    }
}

private fun poly(px: (Float) -> Float, py: (Float) -> Float, vararg pts: Pair<Float, Float>): Path {
    return Path().apply {
        pts.forEachIndexed { i, (x, y) ->
            if (i == 0) moveTo(px(x), py(y)) else lineTo(px(x), py(y))
        }
        close()
    }
}
