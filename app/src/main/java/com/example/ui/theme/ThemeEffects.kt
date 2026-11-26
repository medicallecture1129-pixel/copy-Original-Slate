package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.AudioManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.data.preferences.SlateBgType
import com.example.data.preferences.SlateLauncherIconStyle
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateThemeCategory
import com.example.data.preferences.SlateThemePaletteColors
import com.example.data.preferences.SlateThemePreset
import java.io.File
import java.io.FileOutputStream

object LauncherIconManager {
    fun apply(context: Context, style: SlateLauncherIconStyle): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        // Enable the target alias FIRST so launchers never see zero active launcher components
        val targetEnabled = runCatching {
            pm.setComponentEnabledSetting(
                ComponentName(pkg, style.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            true
        }.getOrDefault(false)
        if (!targetEnabled) return false

        SlateLauncherIconStyle.entries.forEach { entry ->
            if (entry != style) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, entry.aliasClassName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
        return true
    }
}

object ThemeSoundHapticEngine {
    fun playTap(view: View?, profile: SlateSoundHapticProfile) {
        if (view == null || profile == SlateSoundHapticProfile.SILENT) return
        val audio = runCatching {
            view.context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }.getOrNull()
        val ringerNormal = audio == null || audio.ringerMode == AudioManager.RINGER_MODE_NORMAL
        when (profile) {
            SlateSoundHapticProfile.SILENT -> Unit
            SlateSoundHapticProfile.CRISP_TAP -> {
                val hCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    HapticFeedbackConstants.KEYBOARD_PRESS
                } else {
                    HapticFeedbackConstants.KEYBOARD_TAP
                }
                runCatching { view.performHapticFeedback(hCode) }
                if (ringerNormal) {
                    runCatching {
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        audio?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.35f)
                    }
                }
            }
            SlateSoundHapticProfile.SOFT_PAPER -> {
                val hCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
                runCatching { view.performHapticFeedback(hCode) }
                if (ringerNormal) {
                    runCatching {
                        audio?.playSoundEffect(AudioManager.FX_KEYPRESS_SPACEBAR, 0.18f)
                    }
                }
            }
        }
    }
}

object ThemeWallpaperHelper {
    private const val WALLPAPER_DIR = "theme_wallpapers"

    fun importFromUri(context: Context, uri: Uri): String? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 1600) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            var bmp = decoded
            val rotation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    val exif = ExifInterface(inp)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            if (rotation != 0f) {
                val m = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                if (rotated != bmp) {
                    bmp.recycle()
                    bmp = rotated
                }
            }

            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
            val keepPng = mime.contains("png") || bmp.hasAlpha()
            val ext = if (keepPng) "png" else "jpg"
            val dir = File(context.filesDir, WALLPAPER_DIR).apply { mkdirs() }
            val outFile = File(dir, "wallpaper_${System.currentTimeMillis()}.$ext")
            FileOutputStream(outFile).use { fos ->
                if (keepPng) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                } else {
                    bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                }
            }
            bmp.recycle()

            // Only clean previous saved wallpaper files AFTER the new wallpaper is safely written
            dir.listFiles()?.forEach { old ->
                if (old.name != outFile.name) {
                    runCatching { old.delete() }
                }
            }
            outFile.absolutePath
        }.getOrNull()
    }

    fun clearWallpaper(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    fun loadScaledBitmap(path: String?, maxSidePx: Int = 1440): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val largest = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (largest / sample > maxSidePx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    data class WallpaperPaletteExtraction(
        val accent: Int,
        val secondary: Int,
        val swatches: List<Int>
    )

    fun extractPaletteColors(path: String?): WallpaperPaletteExtraction? {
        val bmp = loadScaledBitmap(path, maxSidePx = 96) ?: return null
        return runCatching {
            val w = bmp.width
            val h = bmp.height
            val stepX = (w / 24).coerceAtLeast(1)
            val stepY = (h / 24).coerceAtLeast(1)
            val buckets = HashMap<Int, IntArray>(64) // quantized key -> [count, rSum, gSum, bSum, scoreSum]
            val hsl = FloatArray(3)
            var y = 0
            while (y < h) {
                var x = 0
                while (x < w) {
                    val px = bmp.getPixel(x, y)
                    val a = android.graphics.Color.alpha(px)
                    if (a >= 180) {
                        ColorUtils.colorToHSL(px, hsl)
                        val hueBucket = ((hsl[0] / 15f).toInt()).coerceIn(0, 23)
                        val satBucket = ((hsl[1] * 3f).toInt()).coerceIn(0, 2)
                        val lumBucket = ((hsl[2] * 3f).toInt()).coerceIn(0, 2)
                        val key = (hueBucket shl 6) or (satBucket shl 3) or lumBucket
                        val vibrantBonus = ((hsl[1] * 100f) * (1f - kotlin.math.abs(hsl[2] - 0.5f))).toInt().coerceAtLeast(5)
                        val acc = buckets.getOrPut(key) { IntArray(5) }
                        acc[0] += 1
                        acc[1] += android.graphics.Color.red(px)
                        acc[2] += android.graphics.Color.green(px)
                        acc[3] += android.graphics.Color.blue(px)
                        acc[4] += vibrantBonus
                    }
                    x += stepX
                }
                y += stepY
            }
            bmp.recycle()
            if (buckets.isEmpty()) return null
            val sorted = buckets.values
                .sortedByDescending { it[0] * 2 + it[4] }
                .map { arr ->
                    val c = arr[0].coerceAtLeast(1)
                    android.graphics.Color.rgb(
                        (arr[1] / c).coerceIn(0, 255),
                        (arr[2] / c).coerceIn(0, 255),
                        (arr[3] / c).coerceIn(0, 255)
                    )
                }
            val distinct = mutableListOf<Int>()
            val h1 = FloatArray(3)
            val h2 = FloatArray(3)
            for (cand in sorted) {
                ColorUtils.colorToHSL(cand, h1)
                if (distinct.none { existing ->
                        ColorUtils.colorToHSL(existing, h2)
                        val dh = kotlin.math.min(kotlin.math.abs(h1[0] - h2[0]), 360f - kotlin.math.abs(h1[0] - h2[0]))
                        dh < 26f && kotlin.math.abs(h1[2] - h2[2]) < 0.22f
                    }
                ) {
                    distinct.add(cand)
                    if (distinct.size >= 6) break
                }
            }
            val accent = distinct.firstOrNull { col ->
                ColorUtils.colorToHSL(col, h1)
                h1[1] > 0.22f && h1[2] in 0.22f..0.78f
            } ?: distinct.firstOrNull() ?: 0xFF2563EB.toInt()
            val secondary = distinct.firstOrNull { col ->
                col != accent && run {
                    ColorUtils.colorToHSL(col, h1)
                    h1[1] > 0.18f && h1[2] in 0.22f..0.80f
                }
            } ?: distinct.getOrNull(1) ?: ColorUtils.blendARGB(accent, 0xFF10B981.toInt(), 0.45f)
            WallpaperPaletteExtraction(
                accent = accent,
                secondary = secondary,
                swatches = distinct.ifEmpty { listOf(accent, secondary) }
            )
        }.getOrNull()
    }
}

object MaterialYouThemeHelper {
    fun applyDynamicColors(context: Context, basePreset: SlateThemePreset): SlateThemePreset {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return basePreset
        return runCatching {
            val l = dynamicLightColorScheme(context)
            val d = dynamicDarkColorScheme(context)

            val lightPalette = SlateThemePaletteColors(
                bgBase = l.background.toArgb(),
                glow1 = l.primary.toArgb(),
                glow1Alpha = 0.16f,
                glow1X = 0.12f,
                glow1Y = 0.08f,
                glow2 = l.tertiary.toArgb(),
                glow2Alpha = 0.14f,
                glow2X = 0.88f,
                glow2Y = 0.86f,
                bgType = SlateBgType.RADIAL_DUAL,
                surface = l.surfaceContainerLow.toArgb(),
                surfaceAlpha = 0.86f,
                surface2 = l.surfaceContainer.toArgb(),
                surface2Alpha = 0.84f,
                border = l.outline.toArgb(),
                borderAlpha = 0.34f,
                dockBg = l.surfaceContainerHigh.toArgb(),
                dockBgAlpha = 0.92f,
                dockBorder = l.primary.toArgb(),
                dockBorderAlpha = 0.36f,
                dockActiveBg = l.primary.toArgb(),
                dockActiveAlpha = 0.16f,
                text = l.onBackground.toArgb(),
                muted = l.onSurfaceVariant.toArgb(),
                accent = l.primary.toArgb(),
                accentFg = l.onPrimary.toArgb(),
                secondary = l.secondary.toArgb(),
                secondaryFg = l.onSecondary.toArgb()
            )
            val darkBg = ColorUtils.blendARGB(d.background.toArgb(), 0xFF000000.toInt(), 0.25f)
            val darkPalette = SlateThemePaletteColors(
                bgBase = darkBg,
                glow1 = d.primary.toArgb(),
                glow1Alpha = 0.20f,
                glow1X = 0.14f,
                glow1Y = 0.08f,
                glow2 = d.tertiary.toArgb(),
                glow2Alpha = 0.16f,
                glow2X = 0.86f,
                glow2Y = 0.88f,
                bgType = SlateBgType.RADIAL_DUAL,
                surface = d.surfaceContainerLow.toArgb(),
                surfaceAlpha = 0.86f,
                surface2 = d.surfaceContainer.toArgb(),
                surface2Alpha = 0.84f,
                border = d.outline.toArgb(),
                borderAlpha = 0.36f,
                dockBg = d.surfaceContainerHigh.toArgb(),
                dockBgAlpha = 0.92f,
                dockBorder = d.primary.toArgb(),
                dockBorderAlpha = 0.40f,
                dockActiveBg = d.primary.toArgb(),
                dockActiveAlpha = 0.20f,
                text = d.onBackground.toArgb(),
                muted = d.onSurfaceVariant.toArgb(),
                accent = d.primary.toArgb(),
                accentFg = d.onPrimary.toArgb(),
                secondary = d.secondary.toArgb(),
                secondaryFg = d.onSecondary.toArgb()
            )
            basePreset.copy(
                name = "${basePreset.name} • Material You",
                badge = "Wallpaper Synced",
                category = SlateThemeCategory.MINIMAL,
                light = lightPalette,
                dark = darkPalette
            )
        }.getOrDefault(basePreset)
    }
}
