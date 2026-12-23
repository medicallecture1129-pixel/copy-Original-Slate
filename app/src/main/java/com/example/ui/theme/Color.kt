package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Curated Cohesive Palette Accents
val AccentBlueLight = Color(0xFF2563EB)
val AccentBlueDark = Color(0xFF60A5FA)
val AccentContainerLight = Color(0xFFE0EBFF)
val OnAccentContainerLight = Color(0xFF0F296B)
val AccentContainerDark = Color(0xFF172554)

val TealNib = Color(0xFF0D9488)
val TealNibLight = Color(0xFF5EEAD4)
val TealContainer = Color(0xFFCCFBF1)
val OnTealContainer = Color(0xFF064E47)

val AmberBookmark = Color(0xFFD97706)
val AmberBookmarkLight = Color(0xFFFBBF24)
val AmberContainer = Color(0xFFFEF3C7)

// High-Contrast Crisp Light Surfaces
val MinimalLightBg = Color(0xFFEDF1F7)
val MinimalLightSurface = Color(0xFFFFFFFF)
val MinimalLightSurfaceLow = Color(0xFFF4F7FC)
val MinimalLightSurfaceHigh = Color(0xFFE1E8F4)
val MinimalLightSurfaceVariant = Color(0xFFDDE5F2)
val MinimalLightOutline = Color(0xFFBFCADD)
val MinimalLightOnSurface = Color(0xFF0A1120)
val MinimalLightOnSurfaceVariant = Color(0xFF475569)

// High-Contrast Obsidian Dark Surfaces (clear foreground-to-background separation)
val MinimalDarkBg = Color(0xFF070A10)
val MinimalDarkSurface = Color(0xFF141B29)
val MinimalDarkSurfaceLow = Color(0xFF101622)
val MinimalDarkSurfaceContainer = Color(0xFF1A2233)
val MinimalDarkSurfaceHigh = Color(0xFF232D42)
val MinimalDarkSurfaceHighest = Color(0xFF2D3A54)
val MinimalDarkSurfaceVariant = Color(0xFF263147)
val MinimalDarkOutline = Color(0xFF3E4E6E)
val MinimalDarkOnSurface = Color(0xFFF8FAFC)
val MinimalDarkOnSurfaceVariant = Color(0xFFCBD5E1)

val HighContrastBlack = Color(0xFF000000)
val HighContrastWhite = Color(0xFFFFFFFF)
val HighContrastYellow = Color(0xFFFFEA00)
val HighContrastCyan = Color(0xFF00E5FF)

// 24 Preset Ink & Highlight Colors
val PresetInkPalette = listOf(
    0xFF0F172A.toInt(), // Deep Ink Slate
    0xFF2563EB.toInt(), // Cobalt Blue
    0xFFDC2626.toInt(), // Crimson Red
    0xFF059669.toInt(), // Emerald Green
    0xFFD97706.toInt(), // Amber Gold
    0xFF7C3AED.toInt(), // Royal Violet
    0xFF0D9488.toInt(), // Teal
    0xFFDB2777.toInt(), // Rose Pink
    0xFF3B82F6.toInt(), // Bright Blue
    0xFFEA580C.toInt(), // Vivid Orange
    0xFF4B5563.toInt(), // Slate Gray
    0xFF65A30D.toInt(), // Lime Leaf
    0xFF0891B2.toInt(), // Cyan
    0xFF9333EA.toInt(), // Purple
    0xFF9F1239.toInt(), // Burgundy
    0xFF78350F.toInt(), // Sepia Brown
    0xFF1E3A8A.toInt(), // Navy
    0xFF14532D.toInt(), // Forest
    0xFF0284C7.toInt(), // Sky
    0xFFE11D48.toInt(), // Coral
    0xFFCA8A04.toInt(), // Mustard
    0xFF6366F1.toInt(), // Indigo
    0xFF9CA3AF.toInt(), // Silver
    0xFFFFFFFF.toInt()  // Pure White
)

// Soft & Vibrant Fill Palette for Shapes
val PresetShapeFillPalette = listOf(
    0x332563EB, // Soft Blue Wash
    0x3310B981, // Soft Mint Wash
    0x33F59E0B, // Soft Amber Wash
    0x33EF4444, // Soft Coral Wash
    0x338B5CF6, // Soft Lavender Wash
    0x3306B6D4, // Soft Aqua Wash
    0xFFDBEAFE.toInt(), // Pastel Sky
    0xFFD1FAE5.toInt(), // Pastel Mint
    0xFFFEF3C7.toInt(), // Pastel Cream
    0xFFFEE2E2.toInt(), // Pastel Rose
    0xFFEDE9FE.toInt(), // Pastel Lilac
    0xFFFFFFFF.toInt(), // Crisp White
    0xFF1E293B.toInt()  // Solid Slate
)

// 10 Highlighter Colors (translucent friendly)
val PresetHighlighterPalette = listOf(
    0xFFFDE047.toInt(), // Classic Yellow
    0xFF86EFAC.toInt(), // Mint Green
    0xFF93C5FD.toInt(), // Sky Blue
    0xFFF9A8D4.toInt(), // Blossom Pink
    0xFFFDBA74.toInt(), // Peach Orange
    0xFFC4B5FD.toInt(), // Lavender
    0xFF67E8F9.toInt(), // Aqua Cyan
    0xFFFCA5A5.toInt(), // Soft Coral
    0xFFBEF264.toInt(), // Lime
    0xFFE5E7EB.toInt()  // Soft Gray
)

// Folder Color Palette
val FolderColorPalette = listOf(
    "#2563EB", "#0D9488", "#D97706", "#DC2626",
    "#7C3AED", "#DB2777", "#059669", "#0284C7",
    "#EA580C", "#4B5563"
)

// MedAtlas theme gradient প্রান্ত (g1 → g2) — ৬ রঙ, Light/Dark দুটোতেই একই গভীরতা
val MedAtlasGreenStart = Color(0xFF129E76)
val MedAtlasGreenEnd = Color(0xFF065F4A)
val MedAtlasBlueStart = Color(0xFF155DA8)
val MedAtlasBlueEnd = Color(0xFF0A3D75)
val MedAtlasVioletStart = Color(0xFF6A3EC9)
val MedAtlasVioletEnd = Color(0xFF45208F)
val MedAtlasAmberStart = Color(0xFFA86A12)
val MedAtlasAmberEnd = Color(0xFF744606)
val MedAtlasRoseStart = Color(0xFFC22A6D)
val MedAtlasRoseEnd = Color(0xFF841747)
val MedAtlasTealStart = Color(0xFF0F828D)
val MedAtlasTealEnd = Color(0xFF07525C)
