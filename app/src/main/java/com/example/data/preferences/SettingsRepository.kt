package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.model.SelectionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "notepdf_settings")

enum class ThemeMode { LIGHT, DARK, SYSTEM }

enum class SlateThemeCategory { ALL, MINIMAL, CYBER, AURORA, NEBULA, SOLAR, PAPER, AMOLED, CUSTOM }

enum class SlateBgType { RADIAL_DUAL, LINEAR }

data class SlateThemeRadii(
    val cardDp: Float,
    val btnDp: Float,
    val pillDp: Float,
    val fabDp: Float,
    val dockDp: Float
)

data class SlateThemePaletteColors(
    val bgBase: Int,
    val glow1: Int,
    val glow1Alpha: Float,
    val glow1X: Float,
    val glow1Y: Float,
    val glow2: Int,
    val glow2Alpha: Float,
    val glow2X: Float,
    val glow2Y: Float,
    val bgType: SlateBgType = SlateBgType.RADIAL_DUAL,
    val linearAngleDeg: Float = 145f,
    val linearMid: Int? = null,
    val surface: Int,
    val surfaceAlpha: Float,
    val surface2: Int,
    val surface2Alpha: Float,
    val border: Int,
    val borderAlpha: Float,
    val dockBg: Int,
    val dockBgAlpha: Float,
    val dockBorder: Int,
    val dockBorderAlpha: Float,
    val dockActiveBg: Int,
    val dockActiveAlpha: Float,
    val text: Int,
    val muted: Int,
    val accent: Int,
    val accentFg: Int,
    val secondary: Int,
    val secondaryFg: Int
)

data class SlateThemePreset(
    val id: String,
    val name: String,
    val badge: String,
    val category: SlateThemeCategory,
    val headingMono: Boolean = false,
    val radii: SlateThemeRadii,
    val light: SlateThemePaletteColors,
    val dark: SlateThemePaletteColors
)

val PresetSlateThemes: List<SlateThemePreset> = listOf(
    SlateThemePreset(
        id = "cyber-hud",
        name = "Cyber Neon HUD",
        badge = "Sci-Fi Glow",
        category = SlateThemeCategory.CYBER,
        radii = SlateThemeRadii(11f, 7f, 8f, 10f, 14f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFEEF6FF.toInt(),
            glow1 = 0xFF00AEFF.toInt(), glow1Alpha = 0.24f, glow1X = 0.10f, glow1Y = 0.08f,
            glow2 = 0xFFFF2E93.toInt(), glow2Alpha = 0.20f, glow2X = 0.90f, glow2Y = 0.85f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.76f,
            surface2 = 0xFFE0F2FE.toInt(), surface2Alpha = 0.72f,
            border = 0xFF0084FF.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFFF8FCFF.toInt(), dockBgAlpha = 0.85f,
            dockBorder = 0xFF0084FF.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFF0077FF.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF07132B.toInt(), muted = 0xFF3B537D.toInt(),
            accent = 0xFF0077FF.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFE6007A.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF060816.toInt(),
            glow1 = 0xFFFF2E93.toInt(), glow1Alpha = 0.22f, glow1X = 0.82f, glow1Y = 0.10f,
            glow2 = 0xFF00F0FF.toInt(), glow2Alpha = 0.20f, glow2X = 0.15f, glow2Y = 0.88f,
            surface = 0xFF0D1228.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF151D3E.toInt(), surface2Alpha = 0.78f,
            border = 0xFF00F0FF.toInt(), borderAlpha = 0.35f,
            dockBg = 0xFF0B1024.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFF00F0FF.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFF00F0FF.toInt(), dockActiveAlpha = 0.16f,
            text = 0xFFE8F8FF.toInt(), muted = 0xFF7F97C4.toInt(),
            accent = 0xFF00F0FF.toInt(), accentFg = 0xFF031521.toInt(),
            secondary = 0xFFFF2E93.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        )
    ),
    SlateThemePreset(
        id = "midnight-aurora",
        name = "Midnight Aurora",
        badge = "Northern Lights",
        category = SlateThemeCategory.AURORA,
        radii = SlateThemeRadii(18f, 12f, 999f, 999f, 24f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFECFDF7.toInt(),
            glow1 = 0xFF10B981.toInt(), glow1Alpha = 0.25f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFF6366F1.toInt(), glow2Alpha = 0.22f, glow2X = 0.88f, glow2Y = 0.82f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFD1FAE5.toInt(), surface2Alpha = 0.65f,
            border = 0xFF059669.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFF6FFFB.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFF059669.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFF059669.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF052E22.toInt(), muted = 0xFF2D6A58.toInt(),
            accent = 0xFF059669.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF4F46E5.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF060C18.toInt(),
            glow1 = 0xFF10B981.toInt(), glow1Alpha = 0.28f, glow1X = 0.18f, glow1Y = 0.04f,
            glow2 = 0xFF818CF8.toInt(), glow2Alpha = 0.26f, glow2X = 0.85f, glow2Y = 0.90f,
            surface = 0xFF0E182C.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFF172644.toInt(), surface2Alpha = 0.78f,
            border = 0xFF34D399.toInt(), borderAlpha = 0.30f,
            dockBg = 0xFF0B1424.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFF34D399.toInt(), dockBorderAlpha = 0.36f,
            dockActiveBg = 0xFF34D399.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFECFDF5.toInt(), muted = 0xFF86A6BF.toInt(),
            accent = 0xFF34D399.toInt(), accentFg = 0xFF03261B.toInt(),
            secondary = 0xFF818CF8.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        )
    ),
    SlateThemePreset(
        id = "quantum-violet",
        name = "Quantum Violet",
        badge = "Plasma Nebula",
        category = SlateThemeCategory.NEBULA,
        radii = SlateThemeRadii(18f, 12f, 999f, 16f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF5F1FF.toInt(),
            glow1 = 0xFF7C3AED.toInt(), glow1Alpha = 0.22f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFFEC4899.toInt(), glow2Alpha = 0.20f, glow2X = 0.88f, glow2Y = 0.85f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFEDE9FE.toInt(), surface2Alpha = 0.72f,
            border = 0xFF7C3AED.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFFCF9FF.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFF7C3AED.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFF7C3AED.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF1E103C.toInt(), muted = 0xFF5A4685.toInt(),
            accent = 0xFF7C3AED.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFEC4899.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF0B0718.toInt(),
            glow1 = 0xFFA855F7.toInt(), glow1Alpha = 0.28f, glow1X = 0.15f, glow1Y = 0.08f,
            glow2 = 0xFFF472B6.toInt(), glow2Alpha = 0.22f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFF160F2C.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF241844.toInt(), surface2Alpha = 0.78f,
            border = 0xFFA855F7.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFF120C24.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFA855F7.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFFA855F7.toInt(), dockActiveAlpha = 0.20f,
            text = 0xFFF5F0FF.toInt(), muted = 0xFFA695CC.toInt(),
            accent = 0xFFA855F7.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFF472B6.toInt(), secondaryFg = 0xFF2B091C.toInt()
        )
    ),
    SlateThemePreset(
        id = "solaris-nova",
        name = "Solaris Nova",
        badge = "Radiant Flare",
        category = SlateThemeCategory.SOLAR,
        radii = SlateThemeRadii(14f, 9f, 999f, 12f, 16f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFFF8ED.toInt(),
            glow1 = 0xFFF59E0B.toInt(), glow1Alpha = 0.26f, glow1X = 0.12f, glow1Y = 0.08f,
            glow2 = 0xFFE11D48.toInt(), glow2Alpha = 0.18f, glow2X = 0.88f, glow2Y = 0.86f,
            surface = 0xFFFFFDF8.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFFFEF3C7.toInt(), surface2Alpha = 0.70f,
            border = 0xFFD97706.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFFFFFBF2.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFD97706.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFFD97706.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF2A1404.toInt(), muted = 0xFF7C4A21.toInt(),
            accent = 0xFFD97706.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFE11D48.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF120906.toInt(),
            glow1 = 0xFFFBBF24.toInt(), glow1Alpha = 0.22f, glow1X = 0.82f, glow1Y = 0.10f,
            glow2 = 0xFFFB7185.toInt(), glow2Alpha = 0.22f, glow2X = 0.15f, glow2Y = 0.86f,
            surface = 0xFF1C100C.toInt(), surfaceAlpha = 0.84f,
            surface2 = 0xFF2E1A12.toInt(), surface2Alpha = 0.78f,
            border = 0xFFFBBF24.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFF180E0A.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFFBBF24.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFFFBBF24.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFFFF7ED.toInt(), muted = 0xFFC29C82.toInt(),
            accent = 0xFFFBBF24.toInt(), accentFg = 0xFF261202.toInt(),
            secondary = 0xFFFB7185.toInt(), secondaryFg = 0xFF2B060E.toInt()
        )
    ),
    SlateThemePreset(
        id = "hyper-cobalt",
        name = "Hyper Cobalt",
        badge = "Orbital Deck",
        category = SlateThemeCategory.CYBER,
        radii = SlateThemeRadii(16f, 10f, 999f, 999f, 999f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFEEF4FF.toInt(),
            glow1 = 0xFF2563EB.toInt(), glow1Alpha = 0.22f, glow1X = 0.15f, glow1Y = 0.10f,
            glow2 = 0xFF06B6D4.toInt(), glow2Alpha = 0.22f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFFDBEAFE.toInt(), surface2Alpha = 0.72f,
            border = 0xFF2563EB.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFF5F9FF.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF2563EB.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFF2563EB.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF0A1938.toInt(), muted = 0xFF3D5A8A.toInt(),
            accent = 0xFF2563EB.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0891B2.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF040919.toInt(),
            glow1 = 0xFF3B82F6.toInt(), glow1Alpha = 0.28f, glow1X = 0.20f, glow1Y = 0.05f,
            glow2 = 0xFF22D3EE.toInt(), glow2Alpha = 0.20f, glow2X = 0.85f, glow2Y = 0.90f,
            surface = 0xFF0B1530.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF12224A.toInt(), surface2Alpha = 0.78f,
            border = 0xFF3B82F6.toInt(), borderAlpha = 0.38f,
            dockBg = 0xFF0A122A.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF3B82F6.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFF3B82F6.toInt(), dockActiveAlpha = 0.20f,
            text = 0xFFEFF6FF.toInt(), muted = 0xFF84A4D4.toInt(),
            accent = 0xFF3B82F6.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF22D3EE.toInt(), secondaryFg = 0xFF031E26.toInt()
        )
    ),
    SlateThemePreset(
        id = "crimson-matrix",
        name = "Crimson Matrix",
        badge = "Tactical HUD",
        category = SlateThemeCategory.CYBER,
        radii = SlateThemeRadii(9f, 6f, 7f, 8f, 12f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFFF2F4.toInt(),
            glow1 = 0xFFDC2626.toInt(), glow1Alpha = 0.20f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFFF59E0B.toInt(), glow2Alpha = 0.20f, glow2X = 0.88f, glow2Y = 0.85f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFFFEE2E2.toInt(), surface2Alpha = 0.72f,
            border = 0xFFDC2626.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFFFFF8F9.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFDC2626.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFFDC2626.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF2A080D.toInt(), muted = 0xFF7D3F48.toInt(),
            accent = 0xFFDC2626.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFEA580C.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF110509.toInt(),
            glow1 = 0xFFFF2A54.toInt(), glow1Alpha = 0.24f, glow1X = 0.82f, glow1Y = 0.08f,
            glow2 = 0xFFFB923C.toInt(), glow2Alpha = 0.18f, glow2X = 0.15f, glow2Y = 0.88f,
            surface = 0xFF1C0A10.toInt(), surfaceAlpha = 0.84f,
            surface2 = 0xFF2E101A.toInt(), surface2Alpha = 0.78f,
            border = 0xFFFF2A54.toInt(), borderAlpha = 0.38f,
            dockBg = 0xFF18090E.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFFF2A54.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFFFF2A54.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFFFF0F3.toInt(), muted = 0xFFBF8492.toInt(),
            accent = 0xFFFF2A54.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFFB923C.toInt(), secondaryFg = 0xFF260E02.toInt()
        )
    ),
    SlateThemePreset(
        id = "bio-jade",
        name = "Bio-Luminescent Jade",
        badge = "Deep Ocean",
        category = SlateThemeCategory.AURORA,
        radii = SlateThemeRadii(20f, 14f, 999f, 999f, 26f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFEBFCF9.toInt(),
            glow1 = 0xFF0D9488.toInt(), glow1Alpha = 0.24f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFF65A30D.toInt(), glow2Alpha = 0.20f, glow2X = 0.88f, glow2Y = 0.85f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFCCFBF1.toInt(), surface2Alpha = 0.70f,
            border = 0xFF0D9488.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFF4FFFD.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFF0D9488.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFF0D9488.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF062A28.toInt(), muted = 0xFF346964.toInt(),
            accent = 0xFF0D9488.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF65A30D.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF041212.toInt(),
            glow1 = 0xFF2DD4BF.toInt(), glow1Alpha = 0.24f, glow1X = 0.18f, glow1Y = 0.08f,
            glow2 = 0xFFA3E635.toInt(), glow2Alpha = 0.18f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFF091E1E.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF103030.toInt(), surface2Alpha = 0.78f,
            border = 0xFF2DD4BF.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFF081919.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF2DD4BF.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFF2DD4BF.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFE8FFFB.toInt(), muted = 0xFF7CB3AD.toInt(),
            accent = 0xFF2DD4BF.toInt(), accentFg = 0xFF03211D.toInt(),
            secondary = 0xFFA3E635.toInt(), secondaryFg = 0xFF142402.toInt()
        )
    ),
    SlateThemePreset(
        id = "synthwave-sunset",
        name = "Synthwave Sunset",
        badge = "Vapor Glow",
        category = SlateThemeCategory.NEBULA,
        radii = SlateThemeRadii(13f, 9f, 999f, 12f, 16f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFFE8D6.toInt(),
            glow1 = 0xFFFFE8D6.toInt(), glow1Alpha = 1f, glow1X = 0f, glow1Y = 0f,
            glow2 = 0xFFEDE9FE.toInt(), glow2Alpha = 1f, glow2X = 1f, glow2Y = 1f,
            bgType = SlateBgType.LINEAR, linearAngleDeg = 155f, linearMid = 0xFFFCE7F3.toInt(),
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFFFEDD5.toInt(), surface2Alpha = 0.72f,
            border = 0xFFEA580C.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFFFF9F6.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFFEA580C.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFFEA580C.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF290E24.toInt(), muted = 0xFF78426C.toInt(),
            accent = 0xFFEA580C.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF9333EA.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF12081C.toInt(),
            glow1 = 0xFFFF6B35.toInt(), glow1Alpha = 0.24f, glow1X = 0.80f, glow1Y = 0.10f,
            glow2 = 0xFFE879F9.toInt(), glow2Alpha = 0.24f, glow2X = 0.18f, glow2Y = 0.88f,
            surface = 0xFF1D0E2C.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF2E1644.toInt(), surface2Alpha = 0.78f,
            border = 0xFFFF6B35.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFF180B24.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFE879F9.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFFFF6B35.toInt(), dockActiveAlpha = 0.20f,
            text = 0xFFFDF2FF.toInt(), muted = 0xFFBA90CC.toInt(),
            accent = 0xFFFF6B35.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFE879F9.toInt(), secondaryFg = 0xFF2B0733.toInt()
        )
    ),
    SlateThemePreset(
        id = "arctic-prism",
        name = "Arctic Prism",
        badge = "Crystal Glass",
        category = SlateThemeCategory.AURORA,
        radii = SlateThemeRadii(22f, 14f, 999f, 999f, 999f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFDFF6FF.toInt(),
            glow1 = 0xFFDFF6FF.toInt(), glow1Alpha = 1f, glow1X = 0f, glow1Y = 0f,
            glow2 = 0xFFFAE8FF.toInt(), glow2Alpha = 1f, glow2X = 1f, glow2Y = 1f,
            bgType = SlateBgType.LINEAR, linearAngleDeg = 145f, linearMid = 0xFFEEF2FF.toInt(),
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.68f,
            surface2 = 0xFFFFFFFF.toInt(), surface2Alpha = 0.48f,
            border = 0xFF0284C7.toInt(), borderAlpha = 0.32f,
            dockBg = 0xFFFFFFFF.toInt(), dockBgAlpha = 0.76f,
            dockBorder = 0xFFFFFFFF.toInt(), dockBorderAlpha = 0.92f,
            dockActiveBg = 0xFF0284C7.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF081C36.toInt(), muted = 0xFF426085.toInt(),
            accent = 0xFF0284C7.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF6366F1.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF07111E.toInt(),
            glow1 = 0xFF38BDF8.toInt(), glow1Alpha = 0.24f, glow1X = 0.15f, glow1Y = 0.10f,
            glow2 = 0xFF818CF8.toInt(), glow2Alpha = 0.22f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFF0E1D30.toInt(), surfaceAlpha = 0.68f,
            surface2 = 0xFF19304E.toInt(), surface2Alpha = 0.65f,
            border = 0xFF38BDF8.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFF0C182A.toInt(), dockBgAlpha = 0.80f,
            dockBorder = 0xFF38BDF8.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFF38BDF8.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFF0F9FF.toInt(), muted = 0xFF8AB0D4.toInt(),
            accent = 0xFF38BDF8.toInt(), accentFg = 0xFF041D2E.toInt(),
            secondary = 0xFF818CF8.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        )
    ),
    SlateThemePreset(
        id = "emerald-cybergrid",
        name = "Emerald Cybergrid",
        badge = "Terminal HUD",
        category = SlateThemeCategory.CYBER,
        headingMono = true,
        radii = SlateThemeRadii(8f, 5f, 6f, 8f, 10f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFEBFBF2.toInt(),
            glow1 = 0xFF10B981.toInt(), glow1Alpha = 0.22f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFF06B6D4.toInt(), glow2Alpha = 0.18f, glow2X = 0.88f, glow2Y = 0.85f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFFD1FAE5.toInt(), surface2Alpha = 0.72f,
            border = 0xFF059669.toInt(), borderAlpha = 0.38f,
            dockBg = 0xFFF4FFF8.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF059669.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFF059669.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF042414.toInt(), muted = 0xFF2D694C.toInt(),
            accent = 0xFF059669.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0284C7.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF030D08.toInt(),
            glow1 = 0xFF10B981.toInt(), glow1Alpha = 0.22f, glow1X = 0.20f, glow1Y = 0.08f,
            glow2 = 0xFF22D3EE.toInt(), glow2Alpha = 0.16f, glow2X = 0.85f, glow2Y = 0.90f,
            surface = 0xFF081910.toInt(), surfaceAlpha = 0.84f,
            surface2 = 0xFF0E2A1B.toInt(), surface2Alpha = 0.80f,
            border = 0xFF10B981.toInt(), borderAlpha = 0.38f,
            dockBg = 0xFF07150E.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFF10B981.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFF10B981.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFE6FFEF.toInt(), muted = 0xFF6EB38C.toInt(),
            accent = 0xFF10B981.toInt(), accentFg = 0xFF021F13.toInt(),
            secondary = 0xFF22D3EE.toInt(), secondaryFg = 0xFF031E24.toInt()
        )
    ),
    SlateThemePreset(
        id = "sakura-neon",
        name = "Sakura Neon",
        badge = "Tokyo Night",
        category = SlateThemeCategory.NEBULA,
        radii = SlateThemeRadii(20f, 14f, 999f, 999f, 24f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFFF0F7.toInt(),
            glow1 = 0xFFEC4899.toInt(), glow1Alpha = 0.22f, glow1X = 0.15f, glow1Y = 0.10f,
            glow2 = 0xFF38BDF8.toInt(), glow2Alpha = 0.22f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFFCE7F3.toInt(), surface2Alpha = 0.74f,
            border = 0xFFDB2777.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFFFF6FB.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFFDB2777.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFFDB2777.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF32081F.toInt(), muted = 0xFF824466.toInt(),
            accent = 0xFFDB2777.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0284C7.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF120814.toInt(),
            glow1 = 0xFFFF4D94.toInt(), glow1Alpha = 0.24f, glow1X = 0.18f, glow1Y = 0.08f,
            glow2 = 0xFF38BDF8.toInt(), glow2Alpha = 0.22f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFF1D0F22.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF2E1836.toInt(), surface2Alpha = 0.78f,
            border = 0xFFFF4D94.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFF180C1C.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFFF4D94.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFFFF4D94.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFFFF0F7.toInt(), muted = 0xFFC28EB0.toInt(),
            accent = 0xFFFF4D94.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF38BDF8.toInt(), secondaryFg = 0xFF031E2C.toInt()
        )
    ),
    SlateThemePreset(
        id = "cosmic-indigo",
        name = "Cosmic Indigo",
        badge = "Celestial",
        category = SlateThemeCategory.AURORA,
        radii = SlateThemeRadii(16f, 11f, 999f, 14f, 20f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF0F2FF.toInt(),
            glow1 = 0xFF4338CA.toInt(), glow1Alpha = 0.22f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFFD97706.toInt(), glow2Alpha = 0.20f, glow2X = 0.88f, glow2Y = 0.85f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFE0E7FF.toInt(), surface2Alpha = 0.72f,
            border = 0xFF4338CA.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFF6F8FF.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFF4338CA.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFF4338CA.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF111338.toInt(), muted = 0xFF484C82.toInt(),
            accent = 0xFF4338CA.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFD97706.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF060718.toInt(),
            glow1 = 0xFF818CF8.toInt(), glow1Alpha = 0.26f, glow1X = 0.18f, glow1Y = 0.06f,
            glow2 = 0xFFFCD34D.toInt(), glow2Alpha = 0.18f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF0F122B.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF191E44.toInt(), surface2Alpha = 0.78f,
            border = 0xFF818CF8.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFF0D1026.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF818CF8.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFF818CF8.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFEEF2FF.toInt(), muted = 0xFF9197C9.toInt(),
            accent = 0xFF818CF8.toInt(), accentFg = 0xFF0B0E2E.toInt(),
            secondary = 0xFFFCD34D.toInt(), secondaryFg = 0xFF261A02.toInt()
        )
    ),
    SlateThemePreset(
        id = "plasma-lime",
        name = "Plasma Lime",
        badge = "Volt Cyber",
        category = SlateThemeCategory.CYBER,
        radii = SlateThemeRadii(14f, 9f, 999f, 12f, 18f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF3FCE9.toInt(),
            glow1 = 0xFF84CC16.toInt(), glow1Alpha = 0.25f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFF7C3AED.toInt(), glow2Alpha = 0.18f, glow2X = 0.88f, glow2Y = 0.85f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFFECFCCB.toInt(), surface2Alpha = 0.74f,
            border = 0xFF4D7C0F.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFFF8FFF0.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF4D7C0F.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFF65A30D.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF132404.toInt(), muted = 0xFF456625.toInt(),
            accent = 0xFF4D7C0F.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF7C3AED.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF080C07.toInt(),
            glow1 = 0xFFA3E635.toInt(), glow1Alpha = 0.22f, glow1X = 0.80f, glow1Y = 0.10f,
            glow2 = 0xFFC084FC.toInt(), glow2Alpha = 0.22f, glow2X = 0.15f, glow2Y = 0.88f,
            surface = 0xFF10180E.toInt(), surfaceAlpha = 0.84f,
            surface2 = 0xFF1B2817.toInt(), surface2Alpha = 0.80f,
            border = 0xFFA3E635.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFF0D140B.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFA3E635.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFFA3E635.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFF3FFE5.toInt(), muted = 0xFF8FB376.toInt(),
            accent = 0xFFA3E635.toInt(), accentFg = 0xFF142402.toInt(),
            secondary = 0xFFC084FC.toInt(), secondaryFg = 0xFF200738.toInt()
        )
    ),
    SlateThemePreset(
        id = "obsidian-frost",
        name = "Obsidian Frost",
        badge = "Stealth Luxe",
        category = SlateThemeCategory.AURORA,
        radii = SlateThemeRadii(15f, 10f, 999f, 14f, 18f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFF1F5F9.toInt(),
            glow1 = 0xFF0EA5E9.toInt(), glow1Alpha = 0.20f, glow1X = 0.20f, glow1Y = 0.08f,
            glow2 = 0xFF64748B.toInt(), glow2Alpha = 0.18f, glow2X = 0.85f, glow2Y = 0.90f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFE2E8F0.toInt(), surface2Alpha = 0.72f,
            border = 0xFF0EA5E9.toInt(), borderAlpha = 0.30f,
            dockBg = 0xFFF8FAFC.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFF0EA5E9.toInt(), dockBorderAlpha = 0.34f,
            dockActiveBg = 0xFF0EA5E9.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF0F172A.toInt(), muted = 0xFF475569.toInt(),
            accent = 0xFF0284C7.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF334155.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF07080C.toInt(),
            glow1 = 0xFF94A3B8.toInt(), glow1Alpha = 0.20f, glow1X = 0.50f, glow1Y = 0.00f,
            glow2 = 0xFF38BDF8.toInt(), glow2Alpha = 0.18f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFF11131A.toInt(), surfaceAlpha = 0.84f,
            surface2 = 0xFF1C202C.toInt(), surface2Alpha = 0.78f,
            border = 0xFF94A3B8.toInt(), borderAlpha = 0.28f,
            dockBg = 0xFF0F1118.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF38BDF8.toInt(), dockBorderAlpha = 0.32f,
            dockActiveBg = 0xFF38BDF8.toInt(), dockActiveAlpha = 0.16f,
            text = 0xFFF8FAFC.toInt(), muted = 0xFF94A3B8.toInt(),
            accent = 0xFFE2E8F0.toInt(), accentFg = 0xFF090B10.toInt(),
            secondary = 0xFF38BDF8.toInt(), secondaryFg = 0xFF041D2E.toInt()
        )
    ),
    SlateThemePreset(
        id = "amber-reactor",
        name = "Amber Reactor",
        badge = "Mech HUD",
        category = SlateThemeCategory.SOLAR,
        radii = SlateThemeRadii(9f, 6f, 7f, 9f, 12f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFFF5ED.toInt(),
            glow1 = 0xFFEA580C.toInt(), glow1Alpha = 0.22f, glow1X = 0.12f, glow1Y = 0.08f,
            glow2 = 0xFF0891B2.toInt(), glow2Alpha = 0.18f, glow2X = 0.88f, glow2Y = 0.86f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.80f,
            surface2 = 0xFFFFEDD5.toInt(), surface2Alpha = 0.72f,
            border = 0xFFEA580C.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFFFFF8F2.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFEA580C.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFFEA580C.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF291103.toInt(), muted = 0xFF7C492C.toInt(),
            accent = 0xFFEA580C.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0891B2.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF100B07.toInt(),
            glow1 = 0xFFFF7B00.toInt(), glow1Alpha = 0.24f, glow1X = 0.18f, glow1Y = 0.08f,
            glow2 = 0xFF00E5FF.toInt(), glow2Alpha = 0.18f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF1B130C.toInt(), surfaceAlpha = 0.84f,
            surface2 = 0xFF2C1E12.toInt(), surface2Alpha = 0.80f,
            border = 0xFFFF7B00.toInt(), borderAlpha = 0.38f,
            dockBg = 0xFF160F0A.toInt(), dockBgAlpha = 0.92f,
            dockBorder = 0xFFFF7B00.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFFFF7B00.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFFFF5EB.toInt(), muted = 0xFFBD9677.toInt(),
            accent = 0xFFFF7B00.toInt(), accentFg = 0xFF1F0D00.toInt(),
            secondary = 0xFF00E5FF.toInt(), secondaryFg = 0xFF032126.toInt()
        )
    ),
    SlateThemePreset(
        id = "aether-rose",
        name = "Aether Rose",
        badge = "Dreamy Glow",
        category = SlateThemeCategory.NEBULA,
        radii = SlateThemeRadii(22f, 14f, 999f, 999f, 26f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFFF1F5.toInt(),
            glow1 = 0xFFE11D48.toInt(), glow1Alpha = 0.20f, glow1X = 0.15f, glow1Y = 0.10f,
            glow2 = 0xFF0D9488.toInt(), glow2Alpha = 0.20f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFFFE4EC.toInt(), surface2Alpha = 0.72f,
            border = 0xFFE11D48.toInt(), borderAlpha = 0.32f,
            dockBg = 0xFFFFF7FA.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFFE11D48.toInt(), dockBorderAlpha = 0.36f,
            dockActiveBg = 0xFFE11D48.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF300A17.toInt(), muted = 0xFF7D4557.toInt(),
            accent = 0xFFE11D48.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF0D9488.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF140912.toInt(),
            glow1 = 0xFFFB7185.toInt(), glow1Alpha = 0.24f, glow1X = 0.18f, glow1Y = 0.08f,
            glow2 = 0xFF2DD4BF.toInt(), glow2Alpha = 0.20f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFF210F1E.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF34182F.toInt(), surface2Alpha = 0.78f,
            border = 0xFFFB7185.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFF1C0C19.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFFB7185.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFFFB7185.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFFFF1F5.toInt(), muted = 0xFFC28DA3.toInt(),
            accent = 0xFFFB7185.toInt(), accentFg = 0xFF2B0611.toInt(),
            secondary = 0xFF2DD4BF.toInt(), secondaryFg = 0xFF03211D.toInt()
        )
    ),
    SlateThemePreset(
        id = "electric-orchid",
        name = "Electric Orchid",
        badge = "Holo Prism",
        category = SlateThemeCategory.NEBULA,
        radii = SlateThemeRadii(18f, 12f, 999f, 16f, 22f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFFAE8FF.toInt(),
            glow1 = 0xFFFAE8FF.toInt(), glow1Alpha = 1f, glow1X = 0f, glow1Y = 0f,
            glow2 = 0xFFDBEAFE.toInt(), glow2Alpha = 1f, glow2X = 1f, glow2Y = 1f,
            bgType = SlateBgType.LINEAR, linearAngleDeg = 150f, linearMid = 0xFFEDE9FE.toInt(),
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.76f,
            surface2 = 0xFFFAE8FF.toInt(), surface2Alpha = 0.72f,
            border = 0xFFC026D3.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFFEF7FF.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFFC026D3.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFFC026D3.toInt(), dockActiveAlpha = 0.14f,
            text = 0xFF280933.toInt(), muted = 0xFF6F4685.toInt(),
            accent = 0xFFC026D3.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFF2563EB.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF0F071A.toInt(),
            glow1 = 0xFFE879F9.toInt(), glow1Alpha = 0.24f, glow1X = 0.18f, glow1Y = 0.08f,
            glow2 = 0xFF60A5FA.toInt(), glow2Alpha = 0.22f, glow2X = 0.85f, glow2Y = 0.88f,
            surface = 0xFF1A0E2C.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF2A1648.toInt(), surface2Alpha = 0.78f,
            border = 0xFFE879F9.toInt(), borderAlpha = 0.36f,
            dockBg = 0xFF150B24.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFFE879F9.toInt(), dockBorderAlpha = 0.42f,
            dockActiveBg = 0xFFE879F9.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFFDF4FF.toInt(), muted = 0xFFB892CC.toInt(),
            accent = 0xFFE879F9.toInt(), accentFg = 0xFF2B0633.toInt(),
            secondary = 0xFF60A5FA.toInt(), secondaryFg = 0xFF051833.toInt()
        )
    ),
    SlateThemePreset(
        id = "deep-horizon",
        name = "Deep Horizon",
        badge = "Dual Aurora",
        category = SlateThemeCategory.SOLAR,
        radii = SlateThemeRadii(16f, 11f, 999f, 999f, 20f),
        light = SlateThemePaletteColors(
            bgBase = 0xFFECFBFF.toInt(),
            glow1 = 0xFF0891B2.toInt(), glow1Alpha = 0.24f, glow1X = 0.12f, glow1Y = 0.10f,
            glow2 = 0xFFF43F5E.toInt(), glow2Alpha = 0.18f, glow2X = 0.88f, glow2Y = 0.85f,
            surface = 0xFFFFFFFF.toInt(), surfaceAlpha = 0.78f,
            surface2 = 0xFFCFFAFE.toInt(), surface2Alpha = 0.72f,
            border = 0xFF0891B2.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFFF4FDFF.toInt(), dockBgAlpha = 0.88f,
            dockBorder = 0xFF0891B2.toInt(), dockBorderAlpha = 0.38f,
            dockActiveBg = 0xFF0891B2.toInt(), dockActiveAlpha = 0.15f,
            text = 0xFF062530.toInt(), muted = 0xFF386878.toInt(),
            accent = 0xFF0891B2.toInt(), accentFg = 0xFFFFFFFF.toInt(),
            secondary = 0xFFE11D48.toInt(), secondaryFg = 0xFFFFFFFF.toInt()
        ),
        dark = SlateThemePaletteColors(
            bgBase = 0xFF051017.toInt(),
            glow1 = 0xFF22D3EE.toInt(), glow1Alpha = 0.24f, glow1X = 0.18f, glow1Y = 0.08f,
            glow2 = 0xFFFB7185.toInt(), glow2Alpha = 0.20f, glow2X = 0.86f, glow2Y = 0.88f,
            surface = 0xFF0B1C26.toInt(), surfaceAlpha = 0.82f,
            surface2 = 0xFF122C3B.toInt(), surface2Alpha = 0.78f,
            border = 0xFF22D3EE.toInt(), borderAlpha = 0.34f,
            dockBg = 0xFF091720.toInt(), dockBgAlpha = 0.90f,
            dockBorder = 0xFF22D3EE.toInt(), dockBorderAlpha = 0.40f,
            dockActiveBg = 0xFF22D3EE.toInt(), dockActiveAlpha = 0.18f,
            text = 0xFFECFEFF.toInt(), muted = 0xFF80AFC2.toInt(),
            accent = 0xFF22D3EE.toInt(), accentFg = 0xFF032129.toInt(),
            secondary = 0xFFFB7185.toInt(), secondaryFg = 0xFF2B0611.toInt()
        )
    )
) + ExtraStoreSlateThemes

enum class SaveMode { EDITABLE, FLATTEN }
enum class StylusButtonAction { ERASER, LASSO, NEXT_TOOL }
enum class AppLockType { NONE, PIN, PATTERN }
enum class PaletteTarget {
    PEN,
    HIGHLIGHTER,
    LASER,
    TEXT_COLOR,
    TEXT_HIGHLIGHT,
    TEXT_BG,
    TEXT_BORDER,
    SHAPE_STROKE,
    SHAPE_FILL,
    INSERT_ICON,
    PAGE_COLOR
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val selectedPaletteId: String = "cyber-hud",
    val highContrast: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val defaultPenStyle: String = "BALLPOINT",
    val defaultPenColor: Int = 0xFF2563EB.toInt(),
    val defaultPenWidth: Float = 3.5f,
    val saveMode: SaveMode = SaveMode.EDITABLE,
    val autoSaveEnabled: Boolean = true,
    val autoSaveIntervalSec: Int = 15,
    val keepBackupBeforeReplace: Boolean = true,
    val palmRejection: Boolean = true,
    val stylusOnlyMode: Boolean = false,
    val stylusButtonAction: StylusButtonAction = StylusButtonAction.ERASER,
    val handwritingSmoothing: Boolean = true,
    val scribbleToErase: Boolean = true,
    val shapeRecognition: Boolean = true,
    val oneHandedMode: Boolean = false,
    val leftHandedMode: Boolean = false,
    val largeButtonsMode: Boolean = false,
    val fontScale: Float = 1.0f,
    val recycleBinDays: Int = 30,
    val maxVersionHistory: Int = 10,
    val appLockEnabled: Boolean = false,
    val appLockType: AppLockType = AppLockType.PIN,
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val blockScreenshots: Boolean = false,
    val recentColorsCsv: String = "",
    val favoriteColorsCsv: String = "",
    val fitMergedPagesSameSize: Boolean = false,
    val autoBackupEnabled: Boolean = false,
    val wifiOnlyCloudSync: Boolean = true,
    // Appearance & Editor Polish (Sections A, B, C, F)
    val pageBgColorArgb: Int = 0xFFFFFFFF.toInt(),
    val canvasBgColorArgb: Int? = null,
    val homeBgColorArgb: Int? = null,
    val appFgColorArgb: Int? = null,
    val uiScale: Float = 1.0f,
    val defaultPagePattern: String = "RULED",
    val defaultPageSize: String = "A4",
    val defaultPageOrientation: String = "PORTRAIT",
    val customPageSizesJson: String = "",
    val touchDebugOverlay: Boolean = false,
    val editorFullscreen: Boolean = false,
    // Independent per-tool persisted settings (Section C)
    val lastToolName: String = "PEN",
    val defaultPenOpacity: Float = 1.0f,
    val hlMode: String = "FREEHAND",
    val hlColorArgb: Int = 0xFFFDE047.toInt(),
    val hlWidth: Float = 20f,
    val hlOpacity: Float = 0.42f,
    val hlWaveAmplitude: Float = 1.0f,
    val eraserIsPixel: Boolean = false,
    val eraserSize: Float = 18f,
    val erasePen: Boolean = true,
    val eraseHighlighter: Boolean = true,
    val eraseShape: Boolean = true,
    val eraseText: Boolean = true,
    val eraseOther: Boolean = true,
    val eraseImage: Boolean = true,
    val eraseSticker: Boolean = true,
    val eraseStickyNote: Boolean = true,
    val eraseLink: Boolean = true,
    val eraseStamp: Boolean = true,
    val eraseSignature: Boolean = true,
    val laserColorArgb: Int = 0xFFEF4444.toInt(),
    val laserWidth: Float = 6f,
    val laserFadeSec: Float = 1.5f,
    val laserPointOnly: Boolean = false,
    val laserBlink: Boolean = true,
    val shapeKindName: String = "RECTANGLE",
    val shapeColorArgb: Int = 0xFF2563EB.toInt(),
    val shapeFillArgb: Int? = null,
    val shapeFillOpacity: Float = 0.55f,
    val shapeWidth: Float = 3.5f,
    val shapeDashName: String = "SOLID",
    val textFontName: String = "NOTO_SANS_BENGALI",
    val textSizeSp: Float = 16f,
    val textColorArgb: Int = 0xFF0F172A.toInt(),
    val textBold: Boolean = false,
    val textItalic: Boolean = false,
    val textUnderline: Boolean = false,
    val textAlignName: String = "LEFT",
    val textVerticalAlignName: String = "TOP",
    val textHighlightColorArgb: Int? = null,
    val textBoxBgArgb: Int? = null,
    val textBoxBgOpacity: Float = 1.0f,
    val textBoxBorderColorArgb: Int? = null,
    val textBoxBorderWidth: Float = 1.5f,
    val selectIsLasso: Boolean = false,
    val selectionModeName: String = SelectionMode.BOX.name,
    // Isolated per-tool persistent color palettes (§10.1)
    val penPaletteCsv: String = "",
    val highlighterPaletteCsv: String = "",
    val laserPaletteCsv: String = "",
    val textColorPaletteCsv: String = "",
    val textHighlightPaletteCsv: String = "",
    val textBgPaletteCsv: String = "",
    val textBorderPaletteCsv: String = "",
    val shapeStrokePaletteCsv: String = "",
    val shapeFillPaletteCsv: String = "",
    val insertIconPaletteCsv: String = "",
    val pageColorPaletteCsv: String = "",
    val pagePaletteCustomized: Boolean = false,
    // MozaBook Whiteboard F19 Settings
    val speechSpeed: String = "NORMAL",
    val autoUpdateEnabled: Boolean = true,
    val pptAssistantEnabled: Boolean = true,
    val morningCheckEnabled: Boolean = false,
    val groupDrawingIconColorArgb: Int = 0xFF2563EB.toInt(),
    val defaultFillColorArgb: Int? = null,
    val defaultBackgroundColorArgb: Int = 0xFF1E90E6.toInt(),
    val pageProportion: String = "16:9",
    val penPaletteCustomized: Boolean = false,
    val highlighterPaletteCustomized: Boolean = false,
    val workspaceTreeUri: String? = null,
    val workspacePromptDismissed: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val alwaysReplaceOriginalOnOpenWith: Boolean = true,
    val deviceId: String = "",
    val deviceName: String = "",
    val googleDriveBackupEnabled: Boolean = false,
    val googleDriveEmail: String? = null,
    val verticalScrollMode: Boolean = true,
    // SLATE Theme Store & Full Customization
    val iconPack: SlateIconPack = SlateIconPack.MODERN_DUOTONE,
    val toolIconStyle: SlateToolIconStyle = SlateToolIconStyle.REALISTIC_STUDIO,
    val uiFont: SlateUiFont = SlateUiFont.SYSTEM_BENGALI,
    val surfaceStyle: SlateSurfaceStyle = SlateSurfaceStyle.FROSTED_GLASS,
    val bgPattern: SlateBgPattern = SlateBgPattern.NONE,
    val dockStyle: SlateDockStyle = SlateDockStyle.FLOATING_PILL,
    val soundHapticProfile: SlateSoundHapticProfile = SlateSoundHapticProfile.CRISP_TAP,
    val launcherIconStyle: SlateLauncherIconStyle = SlateLauncherIconStyle.DEFAULT_SLATE,
    val dynamicMaterialYou: Boolean = false,
    val customWallpaperPath: String? = null,
    val wallpaperDimAlpha: Float = 0.45f,
    val cornerRadiusScale: Float = 1.0f,
    val glassOpacity: Float = 0.84f,
    val buttonStyle: SlateButtonStyle = SlateButtonStyle.FROSTED_GLASS,
    val borderStyle: SlateBorderStyle = SlateBorderStyle.HAIRLINE,
    val iconFrameShape: SlateIconFrameShape = SlateIconFrameShape.AUTO_PACK,
    val folderStyle: SlateFolderStyle = SlateFolderStyle.CLASSIC_TAB,
    val blurIntensity: Float = 0.35f,
    val borderWidthScale: Float = 1.0f,
    val iconOverridesJson: String = "",
    val toolSelectionRing: SlateToolSelectionRing = SlateToolSelectionRing.SOLID_PILL,
    val toolIconOverridesJson: String = "",
    val customThemesJson: String = "",
    val incrementalAutoSaveEnabled: Boolean = true,
    val secureLockTimeoutSec: Int = 60
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val LANGUAGE = stringPreferencesKey("language")
        val DEFAULT_PEN_STYLE = stringPreferencesKey("default_pen_style")
        val DEFAULT_PEN_COLOR = intPreferencesKey("default_pen_color")
        val DEFAULT_PEN_WIDTH = floatPreferencesKey("default_pen_width")
        val SAVE_MODE = stringPreferencesKey("save_mode")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val AUTO_SAVE_SEC = intPreferencesKey("auto_save_sec")
        val KEEP_BACKUP = booleanPreferencesKey("keep_backup")
        val PALM_REJECTION = booleanPreferencesKey("palm_rejection")
        val STYLUS_ONLY = booleanPreferencesKey("stylus_only")
        val STYLUS_BTN = stringPreferencesKey("stylus_btn")
        val SMOOTHING = booleanPreferencesKey("smoothing")
        val SCRIBBLE_ERASE = booleanPreferencesKey("scribble_erase")
        val SHAPE_REC = booleanPreferencesKey("shape_rec")
        val ONE_HANDED = booleanPreferencesKey("one_handed")
        val LEFT_HANDED = booleanPreferencesKey("left_handed")
        val LARGE_BUTTONS = booleanPreferencesKey("large_buttons")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val RECYCLE_DAYS = intPreferencesKey("recycle_days")
        val MAX_VERSIONS = intPreferencesKey("max_versions")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val APP_LOCK_TYPE = stringPreferencesKey("app_lock_type")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC = booleanPreferencesKey("biometric")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val RECENT_COLORS = stringPreferencesKey("recent_colors")
        val FAVORITE_COLORS = stringPreferencesKey("favorite_colors")
        val FIT_MERGED = booleanPreferencesKey("fit_merged")
        val AUTO_BACKUP = booleanPreferencesKey("auto_backup")
        val WIFI_ONLY_SYNC = booleanPreferencesKey("wifi_only_sync")
        // New Appearance & Per-tool keys
        val PAGE_BG_COLOR = intPreferencesKey("page_bg_color")
        val CANVAS_BG_COLOR = intPreferencesKey("canvas_bg_color")
        val CANVAS_BG_SET = booleanPreferencesKey("canvas_bg_set")
        val HOME_BG_COLOR = intPreferencesKey("home_bg_color")
        val HOME_BG_SET = booleanPreferencesKey("home_bg_set")
        val APP_FG_COLOR = intPreferencesKey("app_fg_color")
        val APP_FG_SET = booleanPreferencesKey("app_fg_set")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val DEFAULT_PAGE_PATTERN = stringPreferencesKey("default_page_pattern")
        val DEFAULT_PAGE_SIZE = stringPreferencesKey("default_page_size")
        val DEFAULT_PAGE_ORIENTATION = stringPreferencesKey("default_page_orientation")
        val TOUCH_DEBUG_OVERLAY = booleanPreferencesKey("touch_debug_overlay")
        val EDITOR_FULLSCREEN = booleanPreferencesKey("editor_fullscreen")
        val LAST_TOOL_NAME = stringPreferencesKey("last_tool_name")
        val DEFAULT_PEN_OPACITY = floatPreferencesKey("default_pen_opacity")
        val HL_MODE = stringPreferencesKey("hl_mode")
        val HL_COLOR = intPreferencesKey("hl_color")
        val HL_WIDTH = floatPreferencesKey("hl_width")
        val HL_OPACITY = floatPreferencesKey("hl_opacity")
        val HL_WAVE_AMPLITUDE = floatPreferencesKey("hl_wave_amplitude")
        val CUSTOM_PAGE_SIZES_JSON = stringPreferencesKey("custom_page_sizes_json")
        val PAGE_PALETTE_CUSTOMIZED = booleanPreferencesKey("page_palette_customized")
        val ERASER_IS_PIXEL = booleanPreferencesKey("eraser_is_pixel")
        val ERASER_SIZE = floatPreferencesKey("eraser_size")
        val ERASE_PEN = booleanPreferencesKey("erase_pen")
        val ERASE_HIGHLIGHTER = booleanPreferencesKey("erase_highlighter")
        val ERASE_SHAPE = booleanPreferencesKey("erase_shape")
        val ERASE_TEXT = booleanPreferencesKey("erase_text")
        val ERASE_OTHER = booleanPreferencesKey("erase_other")
        val ERASE_IMAGE = booleanPreferencesKey("erase_image")
        val ERASE_STICKER = booleanPreferencesKey("erase_sticker")
        val ERASE_STICKY_NOTE = booleanPreferencesKey("erase_sticky_note")
        val ERASE_LINK = booleanPreferencesKey("erase_link")
        val ERASE_STAMP = booleanPreferencesKey("erase_stamp")
        val ERASE_SIGNATURE = booleanPreferencesKey("erase_signature")
        val LASER_COLOR = intPreferencesKey("laser_color")
        val LASER_WIDTH = floatPreferencesKey("laser_width")
        val LASER_FADE_SEC = floatPreferencesKey("laser_fade_sec")
        val LASER_POINT_ONLY = booleanPreferencesKey("laser_point_only")
        val LASER_BLINK = booleanPreferencesKey("laser_blink")
        val SHAPE_KIND = stringPreferencesKey("shape_kind")
        val SHAPE_COLOR = intPreferencesKey("shape_color")
        val SHAPE_FILL = intPreferencesKey("shape_fill")
        val SHAPE_FILL_SET = booleanPreferencesKey("shape_fill_set")
        val SHAPE_FILL_OPACITY = floatPreferencesKey("shape_fill_opacity")
        val SHAPE_WIDTH = floatPreferencesKey("shape_width")
        val SHAPE_DASH = stringPreferencesKey("shape_dash")
        val TEXT_FONT = stringPreferencesKey("text_font")
        val TEXT_SIZE = floatPreferencesKey("text_size")
        val TEXT_COLOR = intPreferencesKey("text_color")
        val TEXT_BOLD = booleanPreferencesKey("text_bold")
        val TEXT_ITALIC = booleanPreferencesKey("text_italic")
        val TEXT_UNDERLINE = booleanPreferencesKey("text_underline")
        val TEXT_ALIGN = stringPreferencesKey("text_align")
        val TEXT_VERTICAL_ALIGN = stringPreferencesKey("text_vertical_align")
        val TEXT_HIGHLIGHT_COLOR = intPreferencesKey("text_highlight_color")
        val TEXT_HIGHLIGHT_SET = booleanPreferencesKey("text_highlight_set")
        val TEXT_BOX_BG = intPreferencesKey("text_box_bg")
        val TEXT_BOX_BG_SET = booleanPreferencesKey("text_box_bg_set")
        val TEXT_BOX_BG_OPACITY = floatPreferencesKey("text_box_bg_opacity")
        val TEXT_BOX_BORDER_COLOR = intPreferencesKey("text_box_border_color")
        val TEXT_BOX_BORDER_SET = booleanPreferencesKey("text_box_border_set")
        val TEXT_BOX_BORDER_WIDTH = floatPreferencesKey("text_box_border_width")
        val SELECT_IS_LASSO = booleanPreferencesKey("select_is_lasso")
        val SELECTION_MODE = stringPreferencesKey("selection_mode")
        // Isolated per-tool palettes (§10.1)
        val PEN_PALETTE_CSV = stringPreferencesKey("pen_palette_csv")
        val HIGHLIGHTER_PALETTE_CSV = stringPreferencesKey("highlighter_palette_csv")
        val LASER_PALETTE_CSV = stringPreferencesKey("laser_palette_csv")
        val TEXT_COLOR_PALETTE_CSV = stringPreferencesKey("text_color_palette_csv")
        val TEXT_HIGHLIGHT_PALETTE_CSV = stringPreferencesKey("text_highlight_palette_csv")
        val TEXT_BG_PALETTE_CSV = stringPreferencesKey("text_bg_palette_csv")
        val TEXT_BORDER_PALETTE_CSV = stringPreferencesKey("text_border_palette_csv")
        val SHAPE_STROKE_PALETTE_CSV = stringPreferencesKey("shape_stroke_palette_csv")
        val SHAPE_FILL_PALETTE_CSV = stringPreferencesKey("shape_fill_palette_csv")
        val INSERT_ICON_PALETTE_CSV = stringPreferencesKey("insert_icon_palette_csv")
        val PAGE_COLOR_PALETTE_CSV = stringPreferencesKey("page_color_palette_csv")
        // F19 keys
        val SPEECH_SPEED = stringPreferencesKey("speech_speed")
        val AUTO_UPDATE = booleanPreferencesKey("auto_update")
        val PPT_ASSISTANT = booleanPreferencesKey("ppt_assistant")
        val MORNING_CHECK = booleanPreferencesKey("morning_check")
        val GROUP_DRAWING_COLOR = intPreferencesKey("group_drawing_color")
        val DEFAULT_FILL_COLOR = intPreferencesKey("default_fill_color")
        val DEFAULT_FILL_COLOR_SET = booleanPreferencesKey("default_fill_color_set")
        val DEFAULT_BACKGROUND_COLOR = intPreferencesKey("default_background_color")
        val PAGE_PROPORTION = stringPreferencesKey("page_proportion")
        val SELECTED_PALETTE_ID = stringPreferencesKey("selected_palette_id")
        val PALETTE_OVERRIDES_JSON = stringPreferencesKey("palette_overrides_json")
        val CUSTOM_PALETTES_JSON = stringPreferencesKey("custom_palettes_json")
        val PEN_PALETTE_CUSTOMIZED = booleanPreferencesKey("pen_palette_customized")
        val HL_PALETTE_CUSTOMIZED = booleanPreferencesKey("hl_palette_customized")
        val WORKSPACE_TREE_URI = stringPreferencesKey("workspace_tree_uri")
        val WORKSPACE_PROMPT_DISMISSED = booleanPreferencesKey("workspace_prompt_dismissed")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ALWAYS_REPLACE_ORIGINAL_OPEN_WITH = booleanPreferencesKey("always_replace_original_open_with")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val DEVICE_NAME = stringPreferencesKey("device_name")
        val GOOGLE_DRIVE_BACKUP_ENABLED = booleanPreferencesKey("google_drive_backup_enabled")
        val GOOGLE_DRIVE_EMAIL = stringPreferencesKey("google_drive_email")
        val VERTICAL_SCROLL_MODE = booleanPreferencesKey("vertical_scroll_mode")
        // SLATE Theme Store keys
        val THEME_ICON_PACK = stringPreferencesKey("theme_icon_pack")
        val THEME_TOOL_ICON_STYLE = stringPreferencesKey("theme_tool_icon_style")
        val THEME_UI_FONT = stringPreferencesKey("theme_ui_font")
        val THEME_SURFACE_STYLE = stringPreferencesKey("theme_surface_style")
        val THEME_BG_PATTERN = stringPreferencesKey("theme_bg_pattern")
        val THEME_DOCK_STYLE = stringPreferencesKey("theme_dock_style")
        val THEME_SOUND_HAPTIC = stringPreferencesKey("theme_sound_haptic")
        val THEME_LAUNCHER_ICON = stringPreferencesKey("theme_launcher_icon")
        val THEME_DYNAMIC_MATERIAL_YOU = booleanPreferencesKey("theme_dynamic_material_you")
        val THEME_WALLPAPER_PATH = stringPreferencesKey("theme_wallpaper_path")
        val THEME_WALLPAPER_DIM = floatPreferencesKey("theme_wallpaper_dim")
        val THEME_CORNER_SCALE = floatPreferencesKey("theme_corner_scale")
        val THEME_GLASS_OPACITY = floatPreferencesKey("theme_glass_opacity")
        val THEME_BUTTON_STYLE = stringPreferencesKey("theme_button_style")
        val THEME_BORDER_STYLE = stringPreferencesKey("theme_border_style")
        val THEME_ICON_FRAME_SHAPE = stringPreferencesKey("theme_icon_frame_shape")
        val THEME_FOLDER_STYLE = stringPreferencesKey("theme_folder_style")
        val THEME_BLUR_INTENSITY = floatPreferencesKey("theme_blur_intensity")
        val THEME_BORDER_WIDTH_SCALE = floatPreferencesKey("theme_border_width_scale")
        val THEME_ICON_OVERRIDES_JSON = stringPreferencesKey("theme_icon_overrides_json")
        val THEME_TOOL_SELECTION_RING = stringPreferencesKey("theme_tool_selection_ring")
        val THEME_TOOL_ICON_OVERRIDES_JSON = stringPreferencesKey("theme_tool_icon_overrides_json")
        val INCREMENTAL_AUTO_SAVE_ENABLED = booleanPreferencesKey("incremental_auto_save_enabled")
        val SECURE_LOCK_TIMEOUT_SEC = intPreferencesKey("secure_lock_timeout_sec")
    }

    private fun migrateThemeId(rawId: String?, customThemes: List<SlateCustomThemeBundle> = emptyList()): String {
        val id = rawId?.trim().orEmpty()
        if (PresetSlateThemes.any { it.id == id } || customThemes.any { it.id == id }) return id
        return when (id) {
            "cobalt_slate", "COBALT_SLATE" -> "hyper-cobalt"
            "emerald_noir", "EMERALD_NOIR", "cyber_mint" -> "emerald-cybergrid"
            "plum_twilight", "PLUM_TWILIGHT", "aurora_violet" -> "quantum-violet"
            "amber_sand", "AMBER_SAND" -> "solaris-nova"
            "crimson_steel" -> "crimson-matrix"
            "oceanic_teal", "forest_sage" -> "bio-jade"
            "midnight_rose" -> "sakura-neon"
            "royal_indigo" -> "cosmic-indigo"
            "sunset_coral" -> "synthwave-sunset"
            else -> PresetSlateThemes.first().id
        }
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        val customThemesRaw = p[Keys.CUSTOM_PALETTES_JSON] ?: ""
        val customThemes = SlateCustomThemeBundle.decodeList(customThemesRaw)
        val resolvedThemeId = migrateThemeId(p[Keys.SELECTED_PALETTE_ID], customThemes)
        val built = AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "LIGHT") }.getOrDefault(ThemeMode.LIGHT),
            selectedPaletteId = resolvedThemeId,
            highContrast = p[Keys.HIGH_CONTRAST] ?: false,
            language = runCatching { AppLanguage.valueOf(p[Keys.LANGUAGE] ?: "ENGLISH") }.getOrDefault(AppLanguage.ENGLISH),
            defaultPenStyle = p[Keys.DEFAULT_PEN_STYLE] ?: "BALLPOINT",
            defaultPenColor = p[Keys.DEFAULT_PEN_COLOR] ?: 0xFF2563EB.toInt(),
            defaultPenWidth = p[Keys.DEFAULT_PEN_WIDTH] ?: 3.5f,
            saveMode = runCatching { SaveMode.valueOf(p[Keys.SAVE_MODE] ?: "EDITABLE") }.getOrDefault(SaveMode.EDITABLE),
            autoSaveEnabled = p[Keys.AUTO_SAVE] ?: true,
            autoSaveIntervalSec = (p[Keys.AUTO_SAVE_SEC] ?: 15).coerceIn(10, 60),
            keepBackupBeforeReplace = p[Keys.KEEP_BACKUP] ?: true,
            palmRejection = p[Keys.PALM_REJECTION] ?: true,
            stylusOnlyMode = p[Keys.STYLUS_ONLY] ?: false,
            stylusButtonAction = runCatching { StylusButtonAction.valueOf(p[Keys.STYLUS_BTN] ?: "ERASER") }.getOrDefault(StylusButtonAction.ERASER),
            handwritingSmoothing = p[Keys.SMOOTHING] ?: true,
            scribbleToErase = p[Keys.SCRIBBLE_ERASE] ?: true,
            shapeRecognition = p[Keys.SHAPE_REC] ?: true,
            oneHandedMode = p[Keys.ONE_HANDED] ?: false,
            leftHandedMode = p[Keys.LEFT_HANDED] ?: false,
            largeButtonsMode = false,
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            recycleBinDays = p[Keys.RECYCLE_DAYS] ?: 30,
            maxVersionHistory = p[Keys.MAX_VERSIONS] ?: 10,
            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            appLockType = runCatching { AppLockType.valueOf(p[Keys.APP_LOCK_TYPE] ?: "PIN") }.getOrDefault(AppLockType.PIN),
            pinHash = p[Keys.PIN_HASH] ?: "",
            biometricEnabled = p[Keys.BIOMETRIC] ?: false,
            blockScreenshots = p[Keys.BLOCK_SCREENSHOTS] ?: false,
            recentColorsCsv = p[Keys.RECENT_COLORS] ?: "",
            favoriteColorsCsv = p[Keys.FAVORITE_COLORS] ?: "",
            fitMergedPagesSameSize = p[Keys.FIT_MERGED] ?: false,
            autoBackupEnabled = p[Keys.AUTO_BACKUP] ?: false,
            wifiOnlyCloudSync = p[Keys.WIFI_ONLY_SYNC] ?: true,
            pageBgColorArgb = p[Keys.PAGE_BG_COLOR] ?: 0xFFFFFFFF.toInt(),
            canvasBgColorArgb = if (p[Keys.CANVAS_BG_SET] == true) p[Keys.CANVAS_BG_COLOR] else null,
            homeBgColorArgb = if (p[Keys.HOME_BG_SET] == true) p[Keys.HOME_BG_COLOR] else null,
            appFgColorArgb = if (p[Keys.APP_FG_SET] == true) p[Keys.APP_FG_COLOR] else null,
            uiScale = (p[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            defaultPagePattern = p[Keys.DEFAULT_PAGE_PATTERN] ?: "RULED",
            defaultPageSize = p[Keys.DEFAULT_PAGE_SIZE] ?: "A4",
            defaultPageOrientation = p[Keys.DEFAULT_PAGE_ORIENTATION] ?: "PORTRAIT",
            customPageSizesJson = p[Keys.CUSTOM_PAGE_SIZES_JSON] ?: "",
            touchDebugOverlay = p[Keys.TOUCH_DEBUG_OVERLAY] ?: false,
            editorFullscreen = p[Keys.EDITOR_FULLSCREEN] ?: false,
            lastToolName = p[Keys.LAST_TOOL_NAME] ?: "PEN",
            defaultPenOpacity = (p[Keys.DEFAULT_PEN_OPACITY] ?: 1.0f).coerceIn(0f, 1f),
            hlMode = p[Keys.HL_MODE] ?: "FREEHAND",
            hlColorArgb = p[Keys.HL_COLOR] ?: 0xFFFDE047.toInt(),
            hlWidth = (p[Keys.HL_WIDTH] ?: 20f).coerceIn(6f, 48f),
            hlOpacity = (p[Keys.HL_OPACITY] ?: 0.42f).coerceIn(0f, 1f),
            hlWaveAmplitude = (p[Keys.HL_WAVE_AMPLITUDE] ?: 1.0f).coerceIn(0.4f, 2.5f),
            eraserIsPixel = p[Keys.ERASER_IS_PIXEL] ?: false,
            eraserSize = (p[Keys.ERASER_SIZE] ?: 18f).coerceIn(3f, 60f),
            erasePen = p[Keys.ERASE_PEN] ?: true,
            eraseHighlighter = p[Keys.ERASE_HIGHLIGHTER] ?: true,
            eraseShape = p[Keys.ERASE_SHAPE] ?: true,
            eraseText = p[Keys.ERASE_TEXT] ?: true,
            eraseOther = p[Keys.ERASE_OTHER] ?: true,
            eraseImage = p[Keys.ERASE_IMAGE] ?: true,
            eraseSticker = p[Keys.ERASE_STICKER] ?: true,
            eraseStickyNote = p[Keys.ERASE_STICKY_NOTE] ?: true,
            eraseLink = p[Keys.ERASE_LINK] ?: true,
            eraseStamp = p[Keys.ERASE_STAMP] ?: true,
            eraseSignature = p[Keys.ERASE_SIGNATURE] ?: true,
            laserColorArgb = p[Keys.LASER_COLOR] ?: 0xFFEF4444.toInt(),
            laserWidth = (p[Keys.LASER_WIDTH] ?: 6f).coerceIn(2f, 20f),
            laserFadeSec = (p[Keys.LASER_FADE_SEC] ?: 1.5f).coerceIn(0.6f, 4.0f),
            laserPointOnly = p[Keys.LASER_POINT_ONLY] ?: false,
            laserBlink = p[Keys.LASER_BLINK] ?: true,
            shapeKindName = p[Keys.SHAPE_KIND] ?: "RECTANGLE",
            shapeColorArgb = p[Keys.SHAPE_COLOR] ?: 0xFF2563EB.toInt(),
            shapeFillArgb = if (p[Keys.SHAPE_FILL_SET] == true) p[Keys.SHAPE_FILL] else null,
            shapeFillOpacity = (p[Keys.SHAPE_FILL_OPACITY] ?: 0.55f).coerceIn(0f, 1f),
            shapeWidth = (p[Keys.SHAPE_WIDTH] ?: 3.5f).coerceIn(1f, 24f),
            shapeDashName = p[Keys.SHAPE_DASH] ?: "SOLID",
            textFontName = p[Keys.TEXT_FONT] ?: "NOTO_SANS_BENGALI",
            textSizeSp = (p[Keys.TEXT_SIZE] ?: 16f).coerceIn(4f, 140f),
            textColorArgb = p[Keys.TEXT_COLOR] ?: 0xFF0F172A.toInt(),
            textBold = p[Keys.TEXT_BOLD] ?: false,
            textItalic = p[Keys.TEXT_ITALIC] ?: false,
            textUnderline = p[Keys.TEXT_UNDERLINE] ?: false,
            textAlignName = p[Keys.TEXT_ALIGN] ?: "LEFT",
            textVerticalAlignName = p[Keys.TEXT_VERTICAL_ALIGN] ?: "TOP",
            textHighlightColorArgb = if (p[Keys.TEXT_HIGHLIGHT_SET] == true) p[Keys.TEXT_HIGHLIGHT_COLOR] else null,
            textBoxBgArgb = if (p[Keys.TEXT_BOX_BG_SET] == true) p[Keys.TEXT_BOX_BG] else null,
            textBoxBgOpacity = (p[Keys.TEXT_BOX_BG_OPACITY] ?: 1.0f).coerceIn(0f, 1f),
            textBoxBorderColorArgb = if (p[Keys.TEXT_BOX_BORDER_SET] == true) p[Keys.TEXT_BOX_BORDER_COLOR] else null,
            textBoxBorderWidth = (p[Keys.TEXT_BOX_BORDER_WIDTH] ?: 1.5f).coerceIn(0.5f, 10f),
            selectIsLasso = (p[Keys.SELECTION_MODE]?.let { it == SelectionMode.LASSO.name } ?: (p[Keys.SELECT_IS_LASSO] ?: false)),
            selectionModeName = p[Keys.SELECTION_MODE] ?: if (p[Keys.SELECT_IS_LASSO] == true) SelectionMode.LASSO.name else SelectionMode.BOX.name,
            penPaletteCsv = p[Keys.PEN_PALETTE_CSV] ?: "",
            highlighterPaletteCsv = p[Keys.HIGHLIGHTER_PALETTE_CSV] ?: "",
            laserPaletteCsv = p[Keys.LASER_PALETTE_CSV] ?: "",
            textColorPaletteCsv = p[Keys.TEXT_COLOR_PALETTE_CSV] ?: "",
            textHighlightPaletteCsv = p[Keys.TEXT_HIGHLIGHT_PALETTE_CSV] ?: "",
            textBgPaletteCsv = p[Keys.TEXT_BG_PALETTE_CSV] ?: "",
            textBorderPaletteCsv = p[Keys.TEXT_BORDER_PALETTE_CSV] ?: "",
            shapeStrokePaletteCsv = p[Keys.SHAPE_STROKE_PALETTE_CSV] ?: "",
            shapeFillPaletteCsv = p[Keys.SHAPE_FILL_PALETTE_CSV] ?: "",
            insertIconPaletteCsv = p[Keys.INSERT_ICON_PALETTE_CSV] ?: "",
            pageColorPaletteCsv = p[Keys.PAGE_COLOR_PALETTE_CSV] ?: "",
            pagePaletteCustomized = p[Keys.PAGE_PALETTE_CUSTOMIZED] ?: false,
            speechSpeed = p[Keys.SPEECH_SPEED] ?: "NORMAL",
            autoUpdateEnabled = p[Keys.AUTO_UPDATE] ?: true,
            pptAssistantEnabled = p[Keys.PPT_ASSISTANT] ?: true,
            morningCheckEnabled = p[Keys.MORNING_CHECK] ?: false,
            groupDrawingIconColorArgb = p[Keys.GROUP_DRAWING_COLOR] ?: 0xFF2563EB.toInt(),
            defaultFillColorArgb = if (p[Keys.DEFAULT_FILL_COLOR_SET] == true) p[Keys.DEFAULT_FILL_COLOR] else null,
            defaultBackgroundColorArgb = p[Keys.DEFAULT_BACKGROUND_COLOR] ?: 0xFF1E90E6.toInt(),
            pageProportion = p[Keys.PAGE_PROPORTION] ?: "16:9",
            penPaletteCustomized = p[Keys.PEN_PALETTE_CUSTOMIZED] ?: false,
            highlighterPaletteCustomized = p[Keys.HL_PALETTE_CUSTOMIZED] ?: false,
            workspaceTreeUri = p[Keys.WORKSPACE_TREE_URI]?.takeIf { it.isNotBlank() },
            workspacePromptDismissed = p[Keys.WORKSPACE_PROMPT_DISMISSED] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            alwaysReplaceOriginalOnOpenWith = p[Keys.ALWAYS_REPLACE_ORIGINAL_OPEN_WITH] ?: true,
            deviceId = p[Keys.DEVICE_ID] ?: "",
            deviceName = p[Keys.DEVICE_NAME] ?: "",
            googleDriveBackupEnabled = false,
            googleDriveEmail = null,
            verticalScrollMode = p[Keys.VERTICAL_SCROLL_MODE] ?: true,
            iconPack = runCatching { SlateIconPack.valueOf(p[Keys.THEME_ICON_PACK] ?: "") }.getOrDefault(SlateIconPack.MODERN_DUOTONE),
            toolIconStyle = runCatching { SlateToolIconStyle.valueOf(p[Keys.THEME_TOOL_ICON_STYLE] ?: "") }.getOrDefault(SlateToolIconStyle.REALISTIC_STUDIO),
            uiFont = runCatching { SlateUiFont.valueOf(p[Keys.THEME_UI_FONT] ?: "") }.getOrDefault(SlateUiFont.SYSTEM_BENGALI),
            surfaceStyle = runCatching { SlateSurfaceStyle.valueOf(p[Keys.THEME_SURFACE_STYLE] ?: "") }.getOrDefault(SlateSurfaceStyle.FROSTED_GLASS),
            bgPattern = runCatching { SlateBgPattern.valueOf(p[Keys.THEME_BG_PATTERN] ?: "") }.getOrDefault(SlateBgPattern.NONE),
            dockStyle = runCatching { SlateDockStyle.valueOf(p[Keys.THEME_DOCK_STYLE] ?: "") }.getOrDefault(SlateDockStyle.FLOATING_PILL),
            soundHapticProfile = runCatching { SlateSoundHapticProfile.valueOf(p[Keys.THEME_SOUND_HAPTIC] ?: "") }.getOrDefault(SlateSoundHapticProfile.CRISP_TAP),
            launcherIconStyle = runCatching { SlateLauncherIconStyle.valueOf(p[Keys.THEME_LAUNCHER_ICON] ?: "") }.getOrDefault(SlateLauncherIconStyle.DEFAULT_SLATE),
            dynamicMaterialYou = p[Keys.THEME_DYNAMIC_MATERIAL_YOU] ?: false,
            customWallpaperPath = p[Keys.THEME_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            wallpaperDimAlpha = (p[Keys.THEME_WALLPAPER_DIM] ?: 0.45f).coerceIn(0.15f, 0.85f),
            cornerRadiusScale = (p[Keys.THEME_CORNER_SCALE] ?: 1.0f).coerceIn(0.4f, 1.6f),
            glassOpacity = (p[Keys.THEME_GLASS_OPACITY] ?: 0.84f).coerceIn(0.45f, 1.0f),
            buttonStyle = runCatching { SlateButtonStyle.valueOf(p[Keys.THEME_BUTTON_STYLE] ?: "") }.getOrDefault(SlateButtonStyle.FROSTED_GLASS),
            borderStyle = runCatching { SlateBorderStyle.valueOf(p[Keys.THEME_BORDER_STYLE] ?: "") }.getOrDefault(SlateBorderStyle.HAIRLINE),
            iconFrameShape = runCatching { SlateIconFrameShape.valueOf(p[Keys.THEME_ICON_FRAME_SHAPE] ?: "") }.getOrDefault(SlateIconFrameShape.AUTO_PACK),
            folderStyle = runCatching { SlateFolderStyle.valueOf(p[Keys.THEME_FOLDER_STYLE] ?: "") }.getOrDefault(SlateFolderStyle.CLASSIC_TAB),
            blurIntensity = (p[Keys.THEME_BLUR_INTENSITY] ?: 0.35f).coerceIn(0f, 1f),
            borderWidthScale = (p[Keys.THEME_BORDER_WIDTH_SCALE] ?: 1.0f).coerceIn(0.5f, 2.2f),
            iconOverridesJson = p[Keys.THEME_ICON_OVERRIDES_JSON] ?: "",
            toolSelectionRing = runCatching { SlateToolSelectionRing.valueOf(p[Keys.THEME_TOOL_SELECTION_RING] ?: "") }.getOrDefault(SlateToolSelectionRing.SOLID_PILL),
            toolIconOverridesJson = p[Keys.THEME_TOOL_ICON_OVERRIDES_JSON] ?: "",
            customThemesJson = customThemesRaw,
            incrementalAutoSaveEnabled = p[Keys.INCREMENTAL_AUTO_SAVE_ENABLED] ?: true,
            secureLockTimeoutSec = (p[Keys.SECURE_LOCK_TIMEOUT_SEC] ?: 60).let { v -> if (v in setOf(0, 30, 60, 300)) v else 60 }
        )
        built
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun selectSlateTheme(id: String) = context.dataStore.edit { prefs ->
        val customThemes = SlateCustomThemeBundle.decodeList(prefs[Keys.CUSTOM_PALETTES_JSON] ?: "")
        val valid = when {
            PresetSlateThemes.any { t -> t.id == id } -> id
            customThemes.any { t -> t.id == id } -> id
            else -> PresetSlateThemes.first().id
        }
        prefs[Keys.SELECTED_PALETTE_ID] = valid
    }
    suspend fun setIconPack(pack: SlateIconPack) = context.dataStore.edit { it[Keys.THEME_ICON_PACK] = pack.name }
    suspend fun setToolIconStyle(style: SlateToolIconStyle) = context.dataStore.edit { it[Keys.THEME_TOOL_ICON_STYLE] = style.name }
    suspend fun setUiFont(font: SlateUiFont) = context.dataStore.edit { it[Keys.THEME_UI_FONT] = font.name }
    suspend fun setSurfaceStyle(style: SlateSurfaceStyle) = context.dataStore.edit { it[Keys.THEME_SURFACE_STYLE] = style.name }
    suspend fun setBgPattern(pattern: SlateBgPattern) = context.dataStore.edit { it[Keys.THEME_BG_PATTERN] = pattern.name }
    suspend fun setDockStyle(style: SlateDockStyle) = context.dataStore.edit { it[Keys.THEME_DOCK_STYLE] = style.name }
    suspend fun setSoundHapticProfile(profile: SlateSoundHapticProfile) = context.dataStore.edit { it[Keys.THEME_SOUND_HAPTIC] = profile.name }
    suspend fun setLauncherIconStyle(style: SlateLauncherIconStyle) = context.dataStore.edit { it[Keys.THEME_LAUNCHER_ICON] = style.name }
    suspend fun setDynamicMaterialYou(enabled: Boolean) = context.dataStore.edit { it[Keys.THEME_DYNAMIC_MATERIAL_YOU] = enabled }
    suspend fun setCustomWallpaper(path: String?, dimAlpha: Float? = null) = context.dataStore.edit {
        it[Keys.THEME_WALLPAPER_PATH] = path.orEmpty()
        if (dimAlpha != null) it[Keys.THEME_WALLPAPER_DIM] = dimAlpha.coerceIn(0.15f, 0.85f)
    }
    suspend fun setWallpaperDimAlpha(alpha: Float) = context.dataStore.edit {
        it[Keys.THEME_WALLPAPER_DIM] = alpha.coerceIn(0.15f, 0.85f)
    }
    suspend fun setCornerRadiusScale(scale: Float) = context.dataStore.edit {
        it[Keys.THEME_CORNER_SCALE] = scale.coerceIn(0.4f, 1.6f)
    }
    suspend fun setGlassOpacity(opacity: Float) = context.dataStore.edit {
        it[Keys.THEME_GLASS_OPACITY] = opacity.coerceIn(0.45f, 1.0f)
    }
    suspend fun setButtonStyle(style: SlateButtonStyle) = context.dataStore.edit {
        it[Keys.THEME_BUTTON_STYLE] = style.name
    }
    suspend fun setBorderStyle(style: SlateBorderStyle) = context.dataStore.edit {
        it[Keys.THEME_BORDER_STYLE] = style.name
    }
    suspend fun setIconFrameShape(shape: SlateIconFrameShape) = context.dataStore.edit {
        it[Keys.THEME_ICON_FRAME_SHAPE] = shape.name
    }
    suspend fun setFolderStyle(style: SlateFolderStyle) = context.dataStore.edit {
        it[Keys.THEME_FOLDER_STYLE] = style.name
    }
    suspend fun setBlurIntensity(intensity: Float) = context.dataStore.edit {
        it[Keys.THEME_BLUR_INTENSITY] = intensity.coerceIn(0f, 1f)
    }
    suspend fun setBorderWidthScale(scale: Float) = context.dataStore.edit {
        it[Keys.THEME_BORDER_WIDTH_SCALE] = scale.coerceIn(0.5f, 2.2f)
    }
    suspend fun setIconSlotSample(slot: SlateIconSlot, sampleId: String) = context.dataStore.edit { prefs ->
        val map = IconOverridesCodec.decode(prefs[Keys.THEME_ICON_OVERRIDES_JSON] ?: "").toMutableMap()
        if (sampleId == slot.defaultSampleId || sampleId.isBlank()) {
            map.remove(slot)
        } else {
            map[slot] = sampleId
        }
        prefs[Keys.THEME_ICON_OVERRIDES_JSON] = IconOverridesCodec.encode(map)
    }
    suspend fun resetAllCustomIcons() = context.dataStore.edit {
        it[Keys.THEME_ICON_OVERRIDES_JSON] = ""
    }
    suspend fun setToolSelectionRing(ring: SlateToolSelectionRing) = context.dataStore.edit {
        it[Keys.THEME_TOOL_SELECTION_RING] = ring.name
    }
    suspend fun setEditorToolIconSample(slot: EditorToolbarIconSlot, sampleId: String) = context.dataStore.edit { prefs ->
        val map = EditorToolOverridesCodec.decode(prefs[Keys.THEME_TOOL_ICON_OVERRIDES_JSON] ?: "").toMutableMap()
        if (sampleId == slot.defaultSampleId || sampleId.isBlank()) {
            map.remove(slot)
        } else {
            map[slot] = sampleId
        }
        prefs[Keys.THEME_TOOL_ICON_OVERRIDES_JSON] = EditorToolOverridesCodec.encode(map)
    }
    suspend fun resetAllEditorToolIcons() = context.dataStore.edit {
        it[Keys.THEME_TOOL_ICON_OVERRIDES_JSON] = ""
    }
    suspend fun applyProLookCombo(combo: SlateProLookCombo) = context.dataStore.edit { prefs ->
        val customThemes = SlateCustomThemeBundle.decodeList(prefs[Keys.CUSTOM_PALETTES_JSON] ?: "")
        if (PresetSlateThemes.any { it.id == combo.themeId } || customThemes.any { it.id == combo.themeId }) {
            prefs[Keys.SELECTED_PALETTE_ID] = combo.themeId
        }
        prefs[Keys.THEME_ICON_PACK] = combo.iconPack.name
        prefs[Keys.THEME_TOOL_ICON_STYLE] = combo.toolIconStyle.name
        prefs[Keys.THEME_UI_FONT] = combo.uiFont.name
        prefs[Keys.THEME_SURFACE_STYLE] = combo.surfaceStyle.name
        prefs[Keys.THEME_BG_PATTERN] = combo.bgPattern.name
        prefs[Keys.THEME_DOCK_STYLE] = combo.dockStyle.name
        prefs[Keys.THEME_BUTTON_STYLE] = combo.buttonStyle.name
        prefs[Keys.THEME_BORDER_STYLE] = combo.borderStyle.name
        prefs[Keys.THEME_ICON_FRAME_SHAPE] = combo.iconFrameShape.name
        prefs[Keys.THEME_FOLDER_STYLE] = combo.folderStyle.name
        prefs[Keys.THEME_TOOL_SELECTION_RING] = combo.toolSelectionRing.name
        prefs[Keys.THEME_CORNER_SCALE] = combo.cornerRadiusScale.coerceIn(0.4f, 1.6f)
        prefs[Keys.THEME_BLUR_INTENSITY] = combo.blurIntensity.coerceIn(0f, 1f)
        prefs[Keys.THEME_BORDER_WIDTH_SCALE] = combo.borderWidthScale.coerceIn(0.5f, 2.2f)
    }

    suspend fun applyThemeStorePack(pack: SlateStorePack) = context.dataStore.edit { prefs ->
        val customThemes = SlateCustomThemeBundle.decodeList(prefs[Keys.CUSTOM_PALETTES_JSON] ?: "")
        if (PresetSlateThemes.any { it.id == pack.themeId } || customThemes.any { it.id == pack.themeId }) {
            prefs[Keys.SELECTED_PALETTE_ID] = pack.themeId
        }
        prefs[Keys.THEME_ICON_PACK] = pack.iconPack.name
        prefs[Keys.THEME_TOOL_ICON_STYLE] = pack.toolIconStyle.name
        prefs[Keys.THEME_UI_FONT] = pack.uiFont.name
        prefs[Keys.THEME_SURFACE_STYLE] = pack.surfaceStyle.name
        prefs[Keys.THEME_BG_PATTERN] = pack.bgPattern.name
        prefs[Keys.THEME_DOCK_STYLE] = pack.dockStyle.name
    }

    suspend fun applyCustomThemeBundle(bundle: SlateCustomThemeBundle) = context.dataStore.edit { prefs ->
        val customThemes = SlateCustomThemeBundle.decodeList(prefs[Keys.CUSTOM_PALETTES_JSON] ?: "")
        if (customThemes.any { it.id == bundle.id }) {
            prefs[Keys.SELECTED_PALETTE_ID] = bundle.id
        }
        prefs[Keys.THEME_ICON_PACK] = bundle.iconPack.name
        prefs[Keys.THEME_TOOL_ICON_STYLE] = bundle.toolIconStyle.name
        prefs[Keys.THEME_UI_FONT] = bundle.uiFont.name
        prefs[Keys.THEME_SURFACE_STYLE] = bundle.surfaceStyle.name
        prefs[Keys.THEME_BG_PATTERN] = bundle.bgPattern.name
        prefs[Keys.THEME_DOCK_STYLE] = bundle.dockStyle.name
        prefs[Keys.THEME_BUTTON_STYLE] = bundle.buttonStyle.name
        prefs[Keys.THEME_BORDER_STYLE] = bundle.borderStyle.name
        prefs[Keys.THEME_ICON_FRAME_SHAPE] = bundle.iconFrameShape.name
        prefs[Keys.THEME_FOLDER_STYLE] = bundle.folderStyle.name
        prefs[Keys.THEME_BLUR_INTENSITY] = bundle.blurIntensity.coerceIn(0f, 1f)
        prefs[Keys.THEME_BORDER_WIDTH_SCALE] = bundle.borderWidthScale.coerceIn(0.5f, 2.2f)
        prefs[Keys.THEME_TOOL_SELECTION_RING] = bundle.toolSelectionRing.name
        if (bundle.iconOverrides.isNotEmpty()) {
            val mapped = buildMap {
                bundle.iconOverrides.forEach { (k, v) ->
                    runCatching { SlateIconSlot.valueOf(k) }.getOrNull()?.let { slot -> put(slot, v) }
                }
            }
            prefs[Keys.THEME_ICON_OVERRIDES_JSON] = IconOverridesCodec.encode(mapped)
        }
        if (bundle.toolIconOverrides.isNotEmpty()) {
            val mappedTools = buildMap {
                bundle.toolIconOverrides.forEach { (k, v) ->
                    runCatching { EditorToolbarIconSlot.valueOf(k) }.getOrNull()?.let { slot -> put(slot, v) }
                }
            }
            prefs[Keys.THEME_TOOL_ICON_OVERRIDES_JSON] = EditorToolOverridesCodec.encode(mappedTools)
        }
    }

    suspend fun saveCustomThemeBundle(bundle: SlateCustomThemeBundle, applyNow: Boolean = true) = context.dataStore.edit { prefs ->
        val existing = SlateCustomThemeBundle.decodeList(prefs[Keys.CUSTOM_PALETTES_JSON] ?: "")
            .filterNot { it.id == bundle.id }
        val updated = (listOf(bundle) + existing).take(SlateCustomThemeBundle.MAX_CUSTOM_BUNDLES)
        prefs[Keys.CUSTOM_PALETTES_JSON] = SlateCustomThemeBundle.encodeList(updated)
        if (applyNow) {
            prefs[Keys.SELECTED_PALETTE_ID] = bundle.id
            prefs[Keys.THEME_ICON_PACK] = bundle.iconPack.name
            prefs[Keys.THEME_TOOL_ICON_STYLE] = bundle.toolIconStyle.name
            prefs[Keys.THEME_UI_FONT] = bundle.uiFont.name
            prefs[Keys.THEME_SURFACE_STYLE] = bundle.surfaceStyle.name
            prefs[Keys.THEME_BG_PATTERN] = bundle.bgPattern.name
            prefs[Keys.THEME_DOCK_STYLE] = bundle.dockStyle.name
            prefs[Keys.THEME_BUTTON_STYLE] = bundle.buttonStyle.name
            prefs[Keys.THEME_BORDER_STYLE] = bundle.borderStyle.name
            prefs[Keys.THEME_ICON_FRAME_SHAPE] = bundle.iconFrameShape.name
            prefs[Keys.THEME_FOLDER_STYLE] = bundle.folderStyle.name
            prefs[Keys.THEME_TOOL_SELECTION_RING] = bundle.toolSelectionRing.name
            prefs[Keys.THEME_BLUR_INTENSITY] = bundle.blurIntensity.coerceIn(0f, 1f)
            prefs[Keys.THEME_BORDER_WIDTH_SCALE] = bundle.borderWidthScale.coerceIn(0.5f, 2.2f)
            val mapped = buildMap {
                bundle.iconOverrides.forEach { (k, v) ->
                    runCatching { SlateIconSlot.valueOf(k) }.getOrNull()?.let { slot -> put(slot, v) }
                }
            }
            prefs[Keys.THEME_ICON_OVERRIDES_JSON] = IconOverridesCodec.encode(mapped)
            val mappedTools = buildMap {
                bundle.toolIconOverrides.forEach { (k, v) ->
                    runCatching { EditorToolbarIconSlot.valueOf(k) }.getOrNull()?.let { slot -> put(slot, v) }
                }
            }
            prefs[Keys.THEME_TOOL_ICON_OVERRIDES_JSON] = EditorToolOverridesCodec.encode(mappedTools)
        }
    }

    suspend fun deleteCustomThemeBundle(id: String) = context.dataStore.edit { prefs ->
        val existing = SlateCustomThemeBundle.decodeList(prefs[Keys.CUSTOM_PALETTES_JSON] ?: "")
            .filterNot { it.id == id }
        prefs[Keys.CUSTOM_PALETTES_JSON] = SlateCustomThemeBundle.encodeList(existing)
        if (prefs[Keys.SELECTED_PALETTE_ID] == id) {
            prefs[Keys.SELECTED_PALETTE_ID] = PresetSlateThemes.first().id
        }
    }

    suspend fun resetThemeStoreDefaults() = context.dataStore.edit { prefs ->
        prefs[Keys.THEME_MODE] = ThemeMode.LIGHT.name
        prefs[Keys.SELECTED_PALETTE_ID] = PresetSlateThemes.first().id
        prefs[Keys.HIGH_CONTRAST] = false
        prefs[Keys.THEME_ICON_PACK] = SlateIconPack.MODERN_DUOTONE.name
        prefs[Keys.THEME_TOOL_ICON_STYLE] = SlateToolIconStyle.REALISTIC_STUDIO.name
        prefs[Keys.THEME_UI_FONT] = SlateUiFont.SYSTEM_BENGALI.name
        prefs[Keys.THEME_SURFACE_STYLE] = SlateSurfaceStyle.FROSTED_GLASS.name
        prefs[Keys.THEME_BG_PATTERN] = SlateBgPattern.NONE.name
        prefs[Keys.THEME_DOCK_STYLE] = SlateDockStyle.FLOATING_PILL.name
        prefs[Keys.THEME_SOUND_HAPTIC] = SlateSoundHapticProfile.CRISP_TAP.name
        prefs[Keys.THEME_DYNAMIC_MATERIAL_YOU] = false
        prefs[Keys.THEME_WALLPAPER_PATH] = ""
        prefs[Keys.THEME_WALLPAPER_DIM] = 0.45f
        prefs[Keys.THEME_CORNER_SCALE] = 1.0f
        prefs[Keys.THEME_GLASS_OPACITY] = 0.84f
        prefs[Keys.THEME_BUTTON_STYLE] = SlateButtonStyle.FROSTED_GLASS.name
        prefs[Keys.THEME_BORDER_STYLE] = SlateBorderStyle.HAIRLINE.name
        prefs[Keys.THEME_ICON_FRAME_SHAPE] = SlateIconFrameShape.AUTO_PACK.name
        prefs[Keys.THEME_FOLDER_STYLE] = SlateFolderStyle.CLASSIC_TAB.name
        prefs[Keys.THEME_BLUR_INTENSITY] = 0.35f
        prefs[Keys.THEME_BORDER_WIDTH_SCALE] = 1.0f
        prefs[Keys.THEME_ICON_OVERRIDES_JSON] = ""
        prefs[Keys.THEME_TOOL_SELECTION_RING] = SlateToolSelectionRing.SOLID_PILL.name
        prefs[Keys.THEME_TOOL_ICON_OVERRIDES_JSON] = ""
        prefs[Keys.CANVAS_BG_SET] = false
        prefs[Keys.HOME_BG_SET] = false
    }
    suspend fun setHighContrast(v: Boolean) = context.dataStore.edit { it[Keys.HIGH_CONTRAST] = v }
    suspend fun setLanguage(lang: AppLanguage) = context.dataStore.edit { it[Keys.LANGUAGE] = lang.name }
    suspend fun setDefaultPen(style: String, color: Int, width: Float, opacity: Float = 1.0f) = context.dataStore.edit {
        it[Keys.DEFAULT_PEN_STYLE] = style
        it[Keys.DEFAULT_PEN_COLOR] = color
        it[Keys.DEFAULT_PEN_WIDTH] = width
        it[Keys.DEFAULT_PEN_OPACITY] = opacity.coerceIn(0f, 1f)
    }
    suspend fun setSaveMode(mode: SaveMode) = context.dataStore.edit { it[Keys.SAVE_MODE] = mode.name }
    suspend fun setAutoSave(enabled: Boolean, sec: Int) = context.dataStore.edit {
        it[Keys.AUTO_SAVE] = enabled
        it[Keys.AUTO_SAVE_SEC] = sec.coerceIn(10, 60)
    }
    suspend fun setKeepBackup(v: Boolean) = context.dataStore.edit { it[Keys.KEEP_BACKUP] = v }
    suspend fun setPalmRejection(v: Boolean) = context.dataStore.edit { it[Keys.PALM_REJECTION] = v }
    suspend fun setStylusOnly(v: Boolean) = context.dataStore.edit { it[Keys.STYLUS_ONLY] = v }
    suspend fun setStylusButton(action: StylusButtonAction) = context.dataStore.edit { it[Keys.STYLUS_BTN] = action.name }
    suspend fun setHandwritingSmoothing(v: Boolean) = context.dataStore.edit { it[Keys.SMOOTHING] = v }
    suspend fun setScribbleToErase(v: Boolean) = context.dataStore.edit { it[Keys.SCRIBBLE_ERASE] = v }
    suspend fun setShapeRecognition(v: Boolean) = context.dataStore.edit { it[Keys.SHAPE_REC] = v }
    suspend fun setOneHandedMode(v: Boolean) = context.dataStore.edit { it[Keys.ONE_HANDED] = v }
    suspend fun setLeftHandedMode(v: Boolean) = context.dataStore.edit { it[Keys.LEFT_HANDED] = v }
    suspend fun setLargeButtonsMode(v: Boolean) = context.dataStore.edit { it[Keys.LARGE_BUTTONS] = v }
    suspend fun setFontScale(v: Float) = context.dataStore.edit { it[Keys.FONT_SCALE] = v.coerceIn(0.85f, 1.4f) }
    suspend fun setRecycleBinDays(days: Int) = context.dataStore.edit { it[Keys.RECYCLE_DAYS] = days }
    suspend fun setMaxVersionHistory(max: Int) = context.dataStore.edit { it[Keys.MAX_VERSIONS] = max }
    suspend fun setAppLock(enabled: Boolean, pinOrPattern: String? = null, type: AppLockType = AppLockType.PIN, biometric: Boolean? = null) {
        context.dataStore.edit {
            it[Keys.APP_LOCK] = enabled
            it[Keys.APP_LOCK_TYPE] = type.name
            if (pinOrPattern != null) {
                it[Keys.PIN_HASH] = if (pinOrPattern.isEmpty()) "" else hashSecret(pinOrPattern)
            }
            if (biometric != null) {
                it[Keys.BIOMETRIC] = biometric
            }
        }
    }
    suspend fun setBlockScreenshots(v: Boolean) = context.dataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = v }
    suspend fun setFitMergedPages(v: Boolean) = context.dataStore.edit { it[Keys.FIT_MERGED] = v }
    suspend fun setAutoBackup(v: Boolean) = context.dataStore.edit { it[Keys.AUTO_BACKUP] = v }
    suspend fun setWifiOnlySync(v: Boolean) = context.dataStore.edit { it[Keys.WIFI_ONLY_SYNC] = v }

    // Section A, B, C, F setters
    suspend fun setPageBgColorArgb(colorArgb: Int) = context.dataStore.edit { it[Keys.PAGE_BG_COLOR] = colorArgb }
    suspend fun setCanvasBgColorArgb(colorArgb: Int?) = context.dataStore.edit {
        if (colorArgb == null) {
            it[Keys.CANVAS_BG_SET] = false
        } else {
            it[Keys.CANVAS_BG_SET] = true
            it[Keys.CANVAS_BG_COLOR] = colorArgb
        }
    }
    suspend fun setHomeBgColorArgb(colorArgb: Int?) = context.dataStore.edit {
        if (colorArgb == null) {
            it[Keys.HOME_BG_SET] = false
        } else {
            it[Keys.HOME_BG_SET] = true
            it[Keys.HOME_BG_COLOR] = colorArgb
        }
    }
    suspend fun setAppFgColorArgb(colorArgb: Int?) = context.dataStore.edit {
        if (colorArgb == null) {
            it[Keys.APP_FG_SET] = false
        } else {
            it[Keys.APP_FG_SET] = true
            it[Keys.APP_FG_COLOR] = colorArgb
        }
    }
    suspend fun setUiScale(scale: Float) = context.dataStore.edit { it[Keys.UI_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    suspend fun setDefaultPagePattern(pattern: String) = context.dataStore.edit { it[Keys.DEFAULT_PAGE_PATTERN] = pattern }
    suspend fun setDefaultPageSize(sizeName: String) = context.dataStore.edit { it[Keys.DEFAULT_PAGE_SIZE] = sizeName }
    suspend fun setDefaultPageOrientation(orientationName: String) = context.dataStore.edit { it[Keys.DEFAULT_PAGE_ORIENTATION] = orientationName }
    suspend fun setDefaultPageLayout(size: String, orientation: String, pattern: String, bgArgb: Int) = context.dataStore.edit {
        it[Keys.DEFAULT_PAGE_SIZE] = size
        it[Keys.DEFAULT_PAGE_ORIENTATION] = orientation
        it[Keys.DEFAULT_PAGE_PATTERN] = pattern
        it[Keys.PAGE_BG_COLOR] = bgArgb
    }
    suspend fun setTouchDebugOverlay(enabled: Boolean) = context.dataStore.edit { it[Keys.TOUCH_DEBUG_OVERLAY] = enabled }
    suspend fun setEditorFullscreen(fullscreen: Boolean) = context.dataStore.edit { it[Keys.EDITOR_FULLSCREEN] = fullscreen }
    suspend fun setVerticalScrollMode(vertical: Boolean) = context.dataStore.edit { it[Keys.VERTICAL_SCROLL_MODE] = vertical }
    suspend fun setLastToolName(name: String) = context.dataStore.edit { it[Keys.LAST_TOOL_NAME] = name }
    suspend fun setIncrementalAutoSaveEnabled(enabled: Boolean) = context.dataStore.edit {
        it[Keys.INCREMENTAL_AUTO_SAVE_ENABLED] = enabled
    }
    suspend fun setSecureLockTimeoutSec(seconds: Int) = context.dataStore.edit {
        it[Keys.SECURE_LOCK_TIMEOUT_SEC] = if (seconds in setOf(0, 30, 60, 300)) seconds else 60
    }
    suspend fun setHighlighterConfig(
        mode: String,
        colorArgb: Int,
        width: Float,
        opacity: Float,
        waveAmplitude: Float = 1.0f
    ) = context.dataStore.edit {
        it[Keys.HL_MODE] = mode
        it[Keys.HL_COLOR] = colorArgb
        it[Keys.HL_WIDTH] = width.coerceIn(6f, 48f)
        it[Keys.HL_OPACITY] = opacity.coerceIn(0f, 1f)
        it[Keys.HL_WAVE_AMPLITUDE] = waveAmplitude.coerceIn(0.4f, 2.5f)
    }

    suspend fun addCustomPageSize(spec: com.example.model.CustomPageSizeSpec) = context.dataStore.edit { prefs ->
        val list = decodeCustomPageSizes(prefs[Keys.CUSTOM_PAGE_SIZES_JSON] ?: "").filterNot { it.id == spec.id } + spec
        prefs[Keys.CUSTOM_PAGE_SIZES_JSON] = encodeCustomPageSizes(list)
    }

    suspend fun deleteCustomPageSize(id: String) = context.dataStore.edit { prefs ->
        val list = decodeCustomPageSizes(prefs[Keys.CUSTOM_PAGE_SIZES_JSON] ?: "").filterNot { it.id == id }
        prefs[Keys.CUSTOM_PAGE_SIZES_JSON] = encodeCustomPageSizes(list)
    }
    suspend fun setEraserConfig(isPixel: Boolean, size: Float) = context.dataStore.edit {
        it[Keys.ERASER_IS_PIXEL] = isPixel
        it[Keys.ERASER_SIZE] = size.coerceIn(3f, 60f)
    }
    suspend fun setEraserFilters(
        pen: Boolean,
        highlighter: Boolean,
        shape: Boolean,
        text: Boolean,
        other: Boolean,
        image: Boolean = other,
        sticker: Boolean = other,
        stickyNote: Boolean = other,
        link: Boolean = other,
        stamp: Boolean = other,
        signature: Boolean = other
    ) = context.dataStore.edit {
        it[Keys.ERASE_PEN] = pen
        it[Keys.ERASE_HIGHLIGHTER] = highlighter
        it[Keys.ERASE_SHAPE] = shape
        it[Keys.ERASE_TEXT] = text
        it[Keys.ERASE_OTHER] = other
        it[Keys.ERASE_IMAGE] = image
        it[Keys.ERASE_STICKER] = sticker
        it[Keys.ERASE_STICKY_NOTE] = stickyNote
        it[Keys.ERASE_LINK] = link
        it[Keys.ERASE_STAMP] = stamp
        it[Keys.ERASE_SIGNATURE] = signature
    }
    suspend fun setLaserConfig(
        colorArgb: Int,
        width: Float,
        fadeSec: Float,
        pointOnly: Boolean,
        blink: Boolean = true
    ) = context.dataStore.edit {
        it[Keys.LASER_COLOR] = colorArgb
        it[Keys.LASER_WIDTH] = width.coerceIn(2f, 20f)
        it[Keys.LASER_FADE_SEC] = fadeSec.coerceIn(0.6f, 4.0f)
        it[Keys.LASER_POINT_ONLY] = pointOnly
        it[Keys.LASER_BLINK] = blink
    }
    suspend fun setShapeConfig(
        kind: String,
        strokeColor: Int,
        fillColor: Int?,
        width: Float,
        dash: String,
        fillOpacity: Float = 0.55f
    ) = context.dataStore.edit {
        it[Keys.SHAPE_KIND] = kind
        it[Keys.SHAPE_COLOR] = strokeColor
        if (fillColor == null) {
            it[Keys.SHAPE_FILL_SET] = false
        } else {
            it[Keys.SHAPE_FILL_SET] = true
            it[Keys.SHAPE_FILL] = fillColor
        }
        it[Keys.SHAPE_FILL_OPACITY] = fillOpacity.coerceIn(0f, 1f)
        it[Keys.SHAPE_WIDTH] = width.coerceIn(1f, 24f)
        it[Keys.SHAPE_DASH] = dash
    }
    suspend fun setTextConfig(
        fontName: String,
        sizeSp: Float,
        colorArgb: Int,
        bold: Boolean,
        italic: Boolean,
        underline: Boolean,
        alignName: String,
        boxBgArgb: Int?,
        highlightColorArgb: Int? = null,
        boxBgOpacity: Float = 1.0f,
        boxBorderColorArgb: Int? = null,
        boxBorderWidth: Float = 1.5f,
        verticalAlignName: String = "TOP"
    ) = context.dataStore.edit {
        it[Keys.TEXT_FONT] = fontName
        it[Keys.TEXT_SIZE] = sizeSp.coerceIn(4f, 140f)
        it[Keys.TEXT_COLOR] = colorArgb
        it[Keys.TEXT_BOLD] = bold
        it[Keys.TEXT_ITALIC] = italic
        it[Keys.TEXT_UNDERLINE] = underline
        it[Keys.TEXT_ALIGN] = alignName
        it[Keys.TEXT_VERTICAL_ALIGN] = verticalAlignName
        if (boxBgArgb == null) {
            it[Keys.TEXT_BOX_BG_SET] = false
        } else {
            it[Keys.TEXT_BOX_BG_SET] = true
            it[Keys.TEXT_BOX_BG] = boxBgArgb
        }
        if (highlightColorArgb == null) {
            it[Keys.TEXT_HIGHLIGHT_SET] = false
        } else {
            it[Keys.TEXT_HIGHLIGHT_SET] = true
            it[Keys.TEXT_HIGHLIGHT_COLOR] = highlightColorArgb
        }
        it[Keys.TEXT_BOX_BG_OPACITY] = boxBgOpacity.coerceIn(0f, 1f)
        if (boxBorderColorArgb == null) {
            it[Keys.TEXT_BOX_BORDER_SET] = false
        } else {
            it[Keys.TEXT_BOX_BORDER_SET] = true
            it[Keys.TEXT_BOX_BORDER_COLOR] = boxBorderColorArgb
        }
        it[Keys.TEXT_BOX_BORDER_WIDTH] = boxBorderWidth.coerceIn(0.5f, 10f)
    }
    suspend fun setSelectIsLasso(isLasso: Boolean) = context.dataStore.edit {
        it[Keys.SELECT_IS_LASSO] = isLasso
        it[Keys.SELECTION_MODE] = if (isLasso) SelectionMode.LASSO.name else SelectionMode.BOX.name
    }
    suspend fun setSelectionMode(mode: SelectionMode) = context.dataStore.edit {
        it[Keys.SELECTION_MODE] = mode.name
        it[Keys.SELECT_IS_LASSO] = (mode == SelectionMode.LASSO)
    }

    suspend fun setSpeechSpeed(speed: String) = context.dataStore.edit { it[Keys.SPEECH_SPEED] = speed }
    suspend fun setAutoUpdateEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_UPDATE] = enabled }
    suspend fun setPptAssistantEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.PPT_ASSISTANT] = enabled }
    suspend fun setMorningCheckEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.MORNING_CHECK] = enabled }
    suspend fun setGroupDrawingIconColorArgb(argb: Int) = context.dataStore.edit { it[Keys.GROUP_DRAWING_COLOR] = argb }
    suspend fun setDefaultFillColorArgb(argb: Int?) = context.dataStore.edit {
        if (argb == null) {
            it[Keys.DEFAULT_FILL_COLOR_SET] = false
        } else {
            it[Keys.DEFAULT_FILL_COLOR_SET] = true
            it[Keys.DEFAULT_FILL_COLOR] = argb
        }
    }
    suspend fun setDefaultBackgroundColorArgb(argb: Int) = context.dataStore.edit { it[Keys.DEFAULT_BACKGROUND_COLOR] = argb }
    suspend fun setPageProportion(proportion: String) = context.dataStore.edit { it[Keys.PAGE_PROPORTION] = proportion }

    // Workspace SAF Sync + Local Device Identity + Drive Setters
    suspend fun setWorkspaceTreeUri(uri: String?) = context.dataStore.edit {
        it[Keys.WORKSPACE_TREE_URI] = uri.orEmpty()
        if (!uri.isNullOrBlank()) {
            it[Keys.WORKSPACE_PROMPT_DISMISSED] = true
        }
    }

    suspend fun setWorkspacePromptDismissed(dismissed: Boolean) = context.dataStore.edit {
        it[Keys.WORKSPACE_PROMPT_DISMISSED] = dismissed
    }

    suspend fun ensureDeviceIdentity(defaultName: String): Pair<String, String> {
        var outId = ""
        var outName = ""
        context.dataStore.edit { prefs ->
            val curId = prefs[Keys.DEVICE_ID]
            val curName = prefs[Keys.DEVICE_NAME]
            outId = if (!curId.isNullOrBlank()) curId else UUID.randomUUID().toString()
            outName = if (!curName.isNullOrBlank()) curName else defaultName.ifBlank { "Android Device" }
            prefs[Keys.DEVICE_ID] = outId
            prefs[Keys.DEVICE_NAME] = outName
        }
        return outId to outName
    }

    suspend fun setDeviceName(name: String) = context.dataStore.edit {
        if (name.isNotBlank()) it[Keys.DEVICE_NAME] = name.trim()
    }

    suspend fun setGoogleDriveBackup(enabled: Boolean, email: String? = null) = context.dataStore.edit {
        it[Keys.GOOGLE_DRIVE_BACKUP_ENABLED] = enabled
        if (email != null) it[Keys.GOOGLE_DRIVE_EMAIL] = email
        else if (!enabled) it[Keys.GOOGLE_DRIVE_EMAIL] = ""
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = context.dataStore.edit {
        it[Keys.ONBOARDING_COMPLETED] = completed
    }

    suspend fun setAlwaysReplaceOriginalOnOpenWith(enabled: Boolean) = context.dataStore.edit {
        it[Keys.ALWAYS_REPLACE_ORIGINAL_OPEN_WITH] = enabled
    }

    suspend fun addRecentColor(colorArgb: Int) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.RECENT_COLORS] ?: "")
                .split(",")
                .filter { it.isNotBlank() }
                .mapNotNull { it.toIntOrNull() }
                .filter { it != colorArgb }
            val updated = (listOf(colorArgb) + current).take(8)
            prefs[Keys.RECENT_COLORS] = updated.joinToString(",")
        }
    }

    suspend fun toggleFavoriteColor(colorArgb: Int) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_COLORS] ?: "")
                .split(",")
                .filter { it.isNotBlank() }
                .mapNotNull { it.toIntOrNull() }
                .toMutableList()
            if (current.contains(colorArgb)) current.remove(colorArgb) else current.add(0, colorArgb)
            prefs[Keys.FAVORITE_COLORS] = current.take(12).joinToString(",")
        }
    }

    private fun paletteKeyFor(target: PaletteTarget): Preferences.Key<String> = when (target) {
        PaletteTarget.PEN -> Keys.PEN_PALETTE_CSV
        PaletteTarget.HIGHLIGHTER -> Keys.HIGHLIGHTER_PALETTE_CSV
        PaletteTarget.LASER -> Keys.LASER_PALETTE_CSV
        PaletteTarget.TEXT_COLOR -> Keys.TEXT_COLOR_PALETTE_CSV
        PaletteTarget.TEXT_HIGHLIGHT -> Keys.TEXT_HIGHLIGHT_PALETTE_CSV
        PaletteTarget.TEXT_BG -> Keys.TEXT_BG_PALETTE_CSV
        PaletteTarget.TEXT_BORDER -> Keys.TEXT_BORDER_PALETTE_CSV
        PaletteTarget.SHAPE_STROKE -> Keys.SHAPE_STROKE_PALETTE_CSV
        PaletteTarget.SHAPE_FILL -> Keys.SHAPE_FILL_PALETTE_CSV
        PaletteTarget.INSERT_ICON -> Keys.INSERT_ICON_PALETTE_CSV
        PaletteTarget.PAGE_COLOR -> Keys.PAGE_COLOR_PALETTE_CSV
    }

    suspend fun addToolCustomColor(target: PaletteTarget, colorArgb: Int) {
        val key = paletteKeyFor(target)
        context.dataStore.edit { prefs ->
            when (target) {
                PaletteTarget.PEN -> {
                    val base = if (prefs[Keys.PEN_PALETTE_CUSTOMIZED] == true) {
                        parseColorCsv(prefs[key] ?: "")
                    } else {
                        (parseColorCsv(prefs[key] ?: "") + DefaultPenQuickPalette).distinct()
                    }
                    prefs[Keys.PEN_PALETTE_CUSTOMIZED] = true
                    prefs[key] = (listOf(colorArgb) + base.filter { it != colorArgb }).take(12).joinToString(",")
                }
                PaletteTarget.HIGHLIGHTER -> {
                    val base = if (prefs[Keys.HL_PALETTE_CUSTOMIZED] == true) {
                        parseColorCsv(prefs[key] ?: "")
                    } else {
                        (parseColorCsv(prefs[key] ?: "") + DefaultHighlighterQuickPalette).distinct()
                    }
                    prefs[Keys.HL_PALETTE_CUSTOMIZED] = true
                    prefs[key] = (listOf(colorArgb) + base.filter { it != colorArgb }).take(12).joinToString(",")
                }
                PaletteTarget.PAGE_COLOR -> {
                    val base = if (prefs[Keys.PAGE_PALETTE_CUSTOMIZED] == true) {
                        parseColorCsv(prefs[key] ?: "")
                    } else {
                        (parseColorCsv(prefs[key] ?: "") + DefaultPageQuickPalette).distinct()
                    }
                    prefs[Keys.PAGE_PALETTE_CUSTOMIZED] = true
                    prefs[key] = (listOf(colorArgb) + base.filter { it != colorArgb }).take(16).joinToString(",")
                }
                else -> {
                    val cur = parseColorCsv(prefs[key] ?: "").filter { it != colorArgb }
                    prefs[key] = (listOf(colorArgb) + cur).take(16).joinToString(",")
                }
            }
        }
    }

    suspend fun removeToolCustomColor(target: PaletteTarget, colorArgb: Int) {
        val key = paletteKeyFor(target)
        context.dataStore.edit { prefs ->
            when (target) {
                PaletteTarget.PEN -> {
                    val base = if (prefs[Keys.PEN_PALETTE_CUSTOMIZED] == true) {
                        parseColorCsv(prefs[key] ?: "")
                    } else {
                        (parseColorCsv(prefs[key] ?: "") + DefaultPenQuickPalette).distinct()
                    }
                    val updated = base.filter { it != colorArgb }
                    prefs[Keys.PEN_PALETTE_CUSTOMIZED] = true
                    prefs[key] = updated.joinToString(",")
                }
                PaletteTarget.HIGHLIGHTER -> {
                    val base = if (prefs[Keys.HL_PALETTE_CUSTOMIZED] == true) {
                        parseColorCsv(prefs[key] ?: "")
                    } else {
                        (parseColorCsv(prefs[key] ?: "") + DefaultHighlighterQuickPalette).distinct()
                    }
                    val updated = base.filter { it != colorArgb }
                    prefs[Keys.HL_PALETTE_CUSTOMIZED] = true
                    prefs[key] = updated.joinToString(",")
                }
                PaletteTarget.PAGE_COLOR -> {
                    val base = if (prefs[Keys.PAGE_PALETTE_CUSTOMIZED] == true) {
                        parseColorCsv(prefs[key] ?: "")
                    } else {
                        (parseColorCsv(prefs[key] ?: "") + DefaultPageQuickPalette).distinct()
                    }
                    val updated = base.filter { it != colorArgb }.ifEmpty { listOf(0xFFFFFFFF.toInt()) }
                    prefs[Keys.PAGE_PALETTE_CUSTOMIZED] = true
                    prefs[key] = updated.joinToString(",")
                }
                else -> {
                    val cur = parseColorCsv(prefs[key] ?: "").filter { it != colorArgb }
                    prefs[key] = cur.joinToString(",")
                }
            }
        }
    }

    suspend fun resetToolQuickPalette(target: PaletteTarget) {
        val key = paletteKeyFor(target)
        context.dataStore.edit { prefs ->
            when (target) {
                PaletteTarget.PEN -> {
                    prefs[Keys.PEN_PALETTE_CUSTOMIZED] = false
                    prefs[key] = ""
                }
                PaletteTarget.HIGHLIGHTER -> {
                    prefs[Keys.HL_PALETTE_CUSTOMIZED] = false
                    prefs[key] = ""
                }
                PaletteTarget.PAGE_COLOR -> {
                    prefs[Keys.PAGE_PALETTE_CUSTOMIZED] = false
                    prefs[key] = ""
                }
                else -> prefs[key] = ""
            }
        }
    }

    companion object {
        const val OVERLAY_PREFS_NAME = "slate_overlay_prefs"

        val DefaultPenQuickPalette: List<Int> = listOf(
            0xFF0F172A.toInt(), // Ink Black
            0xFF1D4ED8.toInt(), // Cobalt Blue
            0xFFDC2626.toInt(), // Crimson Red
            0xFF16A34A.toInt(), // Forest Green
            0xFF7C3AED.toInt(), // Purple
            0xFFD97706.toInt()  // Amber
        )

        val DefaultHighlighterQuickPalette: List<Int> = listOf(
            0xFFFDE047.toInt(), // Yellow
            0xFF4ADE80.toInt(), // Mint Green
            0xFF38BDF8.toInt(), // Sky Cyan
            0xFFF472B6.toInt(), // Rose Pink
            0xFFFB923C.toInt()  // Warm Orange
        )

        val DefaultLaserQuickPalette: List<Int> = listOf(
            0xFFEF4444.toInt(), // Red
            0xFF22C55E.toInt(), // Green
            0xFF3B82F6.toInt(), // Blue
            0xFFFACC15.toInt()  // Yellow
        )

        val DefaultPageQuickPalette: List<Int> = listOf(
            0xFFFFFFFF.toInt(), // White
            0xFFFAF6EE.toInt(), // Warm Cream
            0xFFECFEFF.toInt(), // Pale Sky
            0xFFECFDF5.toInt(), // Mint Paper
            0xFFFEF3C7.toInt(), // Soft Ivory
            0xFF14532D.toInt(), // Chalkboard Green
            0xFF0F172A.toInt()  // Dark Slate
        )

        private val paletteJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun decodeCustomPageSizes(json: String): List<com.example.model.CustomPageSizeSpec> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                paletteJson.decodeFromString<List<com.example.model.CustomPageSizeSpec>>(json)
            }.getOrDefault(emptyList())
        }

        fun encodeCustomPageSizes(list: List<com.example.model.CustomPageSizeSpec>): String =
            if (list.isEmpty()) "" else runCatching { paletteJson.encodeToString(list) }.getOrDefault("")

        fun parseColorCsv(csv: String): List<Int> =
            csv.split(",").filter { it.isNotBlank() }.mapNotNull { it.toIntOrNull() }

        fun resolvePenQuickPalette(settings: AppSettings): List<Int> {
            val raw = if (settings.penPaletteCustomized) {
                parseColorCsv(settings.penPaletteCsv).distinct()
            } else {
                (parseColorCsv(settings.penPaletteCsv) + DefaultPenQuickPalette).distinct()
            }
            return raw.ifEmpty { listOf(settings.defaultPenColor) }
        }

        fun resolveHighlighterQuickPalette(settings: AppSettings): List<Int> {
            val raw = if (settings.highlighterPaletteCustomized) {
                parseColorCsv(settings.highlighterPaletteCsv).distinct()
            } else {
                (parseColorCsv(settings.highlighterPaletteCsv) + DefaultHighlighterQuickPalette).distinct()
            }
            return raw.ifEmpty { listOf(settings.hlColorArgb) }
        }

        fun resolvePageQuickPalette(settings: AppSettings): List<Int> {
            val raw = if (settings.pagePaletteCustomized) {
                parseColorCsv(settings.pageColorPaletteCsv).distinct()
            } else {
                (parseColorCsv(settings.pageColorPaletteCsv) + DefaultPageQuickPalette).distinct()
            }
            return raw.ifEmpty { listOf(0xFFFFFFFF.toInt()) }
        }

        fun resolveLaserQuickPalette(settings: AppSettings): List<Int> =
            (DefaultLaserQuickPalette + parseColorCsv(settings.laserPaletteCsv)).distinct()

        fun resolveAllSlateThemes(settings: AppSettings? = null): List<SlateThemePreset> {
            val custom = settings?.let {
                SlateCustomThemeBundle.decodeList(it.customThemesJson).map { b -> b.toSlateThemePreset() }
            }.orEmpty()
            return PresetSlateThemes + custom
        }

        fun resolveActiveSlateTheme(settings: AppSettings): SlateThemePreset {
            val all = resolveAllSlateThemes(settings)
            return all.find { it.id == settings.selectedPaletteId } ?: PresetSlateThemes.first()
        }

        fun syncOverlayPrefs(context: Context, settings: AppSettings) {
            runCatching {
                val penCols = resolvePenQuickPalette(settings)
                val hlCols = resolveHighlighterQuickPalette(settings)
                val laserCols = resolveLaserQuickPalette(settings)
                val activeTheme = resolveActiveSlateTheme(settings)
                val accentArgb = if (settings.themeMode == ThemeMode.DARK) activeTheme.dark.accent else activeTheme.light.accent
                context.getSharedPreferences(OVERLAY_PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putInt("theme_accent_argb", accentArgb)
                    .putString("pen_colors_csv", penCols.joinToString(","))
                    .putString("hl_colors_csv", hlCols.joinToString(","))
                    .putString("laser_colors_csv", laserCols.joinToString(","))
                    .putString("pen_style", settings.defaultPenStyle)
                    .putInt("pen_color", settings.defaultPenColor)
                    .putFloat("pen_width", settings.defaultPenWidth)
                    .putFloat("pen_opacity", settings.defaultPenOpacity)
                    .putString("hl_mode", settings.hlMode)
                    .putInt("hl_color", settings.hlColorArgb)
                    .putFloat("hl_width", settings.hlWidth)
                    .putFloat("hl_opacity", settings.hlOpacity)
                    .putFloat("hl_wave_amp", settings.hlWaveAmplitude)
                    .putBoolean("eraser_is_pixel", settings.eraserIsPixel)
                    .putFloat("eraser_size", settings.eraserSize)
                    .putInt("laser_color", settings.laserColorArgb)
                    .putFloat("laser_width", settings.laserWidth)
                    .putFloat("laser_fade", settings.laserFadeSec)
                    .putBoolean("laser_point_only", settings.laserPointOnly)
                    .putBoolean("laser_blink", settings.laserBlink)
                    .apply()
            }
        }

        fun currentDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun hashSecret(raw: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(("NotePDF_Salt_$raw").toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
