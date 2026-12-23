package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import com.example.data.preferences.SlateLauncherIconStyle
import com.example.data.preferences.SlateSoundHapticProfile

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
                    runCatching { view.playSoundEffect(SoundEffectConstants.CLICK) }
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
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
            }
        }
    }
}
