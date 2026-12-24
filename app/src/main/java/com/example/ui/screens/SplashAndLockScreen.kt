package com.example.ui.screens

import com.example.ui.components.SlateTextButton

import com.example.ui.components.SlateOutlinedButton
import com.example.ui.components.SlatePrimaryButton

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import android.content.Context
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.SettingsRepository
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.slateThemeBackground
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .slateThemeBackground()
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.slate_logo_splash),
            contentDescription = "SLATE",
            modifier = Modifier.size(164.dp)
        )
    }
}

@Composable
fun LockScreen(
    expectedPinHash: String,
    biometricEnabled: Boolean,
    titleOverride: String? = null,
    recoveryKeySupported: Boolean = false,
    onVerifySecret: ((secret: String, isRecoveryKey: Boolean, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onUnlocked: () -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var entered by remember { mutableStateOf("") }
    var useRecoveryMode by remember { mutableStateOf(false) }
    var recoveryInput by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // PIN attempt limit: 5 wrong tries -> lockout 30s, doubling per further
    // failure (max 15 min). Persisted in SharedPreferences so killing the app
    // or switching between app-lock and folder-lock does not reset it.
    // Biometric unlock stays available during lockout (strong auth) and a
    // success resets the counter.
    val attemptPrefs = remember(context) {
        context.getSharedPreferences("slate_lock_attempts", Context.MODE_PRIVATE)
    }
    var lockoutUntilMs by remember {
        mutableLongStateOf(attemptPrefs.getLong("lockout_until_ms", 0L))
    }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lockoutRemainingSec = ((lockoutUntilMs - nowMs + 999L) / 1000L).coerceAtLeast(0L)
    val isLockedOut = lockoutRemainingSec > 0L
    LaunchedEffect(lockoutUntilMs) {
        while (System.currentTimeMillis() < lockoutUntilMs) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
        nowMs = System.currentTimeMillis()
    }
    val isBanglaUi = s.wrongPin.any { it in '\u0980'..'\u09FF' }
    fun lockoutMessage(): String {
        val sec = ((lockoutUntilMs - System.currentTimeMillis() + 999L) / 1000L).coerceAtLeast(1L)
        return "Too many wrong attempts. Try again in ${sec}s."
    }
    fun registerFailedAttempt() {
        val fails = attemptPrefs.getInt("fail_count", 0) + 1
        val editor = attemptPrefs.edit().putInt("fail_count", fails)
        if (fails >= 5) {
            val shift = (fails - 5).coerceAtMost(5)
            val lockoutMs = (30_000L shl shift).coerceAtMost(15 * 60_000L)
            lockoutUntilMs = System.currentTimeMillis() + lockoutMs
            editor.putLong("lockout_until_ms", lockoutUntilMs)
        }
        editor.apply()
    }
    fun registerSuccessfulUnlock() {
        attemptPrefs.edit().remove("fail_count").remove("lockout_until_ms").apply()
        lockoutUntilMs = 0L
    }
    val hasPin = expectedPinHash.isNotEmpty() || onVerifySecret != null
    val canBiometric = remember(context, onVerifySecret) {
        if (onVerifySecret != null) false else {
            val mgr = BiometricManager.from(context)
            mgr.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
        }
    }

    fun launchBiometric() {
        val activity = context as? FragmentActivity ?: return
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    registerSuccessfulUnlock()
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        errorMsg = errString.toString()
                    }
                }
            }
        )
        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(titleOverride ?: s.lockPromptTitle)
            .setSubtitle(s.unlockWithBiometric)
        if (hasPin) {
            infoBuilder.setNegativeButtonText(s.enterPin)
        } else {
            infoBuilder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        }
        prompt.authenticate(infoBuilder.build())
    }

    val canDeviceCredential = remember(context, onVerifySecret) {
        if (onVerifySecret != null) false else {
            BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }
    }
    LaunchedEffect(biometricEnabled, hasPin, canBiometric, canDeviceCredential) {
        if (!hasPin && biometricEnabled && !canBiometric && !canDeviceCredential) {
            // Fingerprint + device lock were both removed in Android
            // Settings after enabling biometric-only unlock: there is
            // nothing left to authenticate against, so do not lock out.
            onUnlocked()
        } else if (biometricEnabled && (canBiometric || !hasPin)) {
            // PIN না থাকলে device credential-ও চলবে (launchBiometric-এ সেট করা),
            // তাই biometric না থাকলেও lockout নয়; আবার PIN ছাড়া auto-unlock-ও নয়।
            launchBiometric()
        } else if (!hasPin && !biometricEnabled) {
            onUnlocked()
        }
    }

    LaunchedEffect(entered, onVerifySecret) {
        if (onVerifySecret == null && entered.length == 4 && expectedPinHash.isNotEmpty()) {
            delay(220L)
            if (isLockedOut) {
                errorMsg = lockoutMessage()
                entered = ""
            } else if (SettingsRepository.hashSecret(entered) == expectedPinHash) {
                registerSuccessfulUnlock()
                onUnlocked()
            } else {
                registerFailedAttempt()
                errorMsg = if (isLockedOut) lockoutMessage() else s.wrongPin
                entered = ""
            }
        }
    }

    val slateTheme = LocalSlateTheme.current
    Surface(
        modifier = Modifier.fillMaxSize().slateThemeBackground(),
        color = Color.Transparent,
        contentColor = slateTheme.text
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = slateTheme.dockActiveBg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(titleOverride ?: s.lockPromptTitle, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    useRecoveryMode -> s.enterRecoveryKeyLabel
                    hasPin -> s.enterPin
                    else -> s.unlockWithBiometric
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (recoveryKeySupported && onVerifySecret != null) {
                Spacer(Modifier.height(10.dp))
                SlateTextButton(
                    onClick = {
                        useRecoveryMode = !useRecoveryMode
                        errorMsg = null
                    }
                ) {
                    Text(if (useRecoveryMode) s.enterPin else s.unlockWithRecoveryKey)
                }
            }

            if (useRecoveryMode && onVerifySecret != null) {
                Spacer(Modifier.height(14.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = recoveryInput,
                    onValueChange = { recoveryInput = it.uppercase() },
                    label = { Text(s.enterRecoveryKeyLabel) },
                    singleLine = true
                )
                errorMsg?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                SlatePrimaryButton(
                    enabled = recoveryInput.trim().length >= 8 && !isVerifying && !isLockedOut,
                    onClick = {
                        isVerifying = true
                        onVerifySecret(recoveryInput.trim(), true) { ok ->
                            isVerifying = false
                            if (ok) {
                                registerSuccessfulUnlock()
                                onUnlocked()
                            } else {
                                registerFailedAttempt()
                                errorMsg = if (isLockedOut) lockoutMessage() else s.invalidRecoveryKey
                            }
                        }
                    }
                ) {
                    Text(s.unlockFolder)
                }
            } else {
                if (hasPin) {
                    val dotCount = if (onVerifySecret != null) entered.length.coerceAtLeast(4).coerceAtMost(8) else 4
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(dotCount) { idx ->
                            val filled = idx < entered.length
                            val dotColor by animateColorAsState(
                                targetValue = if (filled) MaterialTheme.colorScheme.primary else Color.Transparent,
                                animationSpec = tween(durationMillis = 150),
                                label = "pinDotColor"
                            )
                            val dotScale by animateFloatAsState(
                                targetValue = if (filled) 1.15f else 1f,
                                animationSpec = tween(durationMillis = 150),
                                label = "pinDotScale"
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .scale(dotScale)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            )
                        }
                    }
                }

                errorMsg?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (isLockedOut) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        lockoutMessage(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (hasPin) {
                    val maxLen = if (onVerifySecret != null) 8 else 4
                    Spacer(Modifier.height(24.dp))
                    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("BIO", "0", "DEL"))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                row.forEach { key ->
                                    Surface(
                                        shape = CircleShape,
                                        color = slateTheme.solidSurface2,
                                        contentColor = slateTheme.text,
                                        border = BorderStroke(1.dp, slateTheme.border),
                                        tonalElevation = 2.dp,
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = !isVerifying && (!isLockedOut || key == "BIO")) {
                                                errorMsg = null
                                                when (key) {
                                                    "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                                    "BIO" -> if (biometricEnabled && canBiometric) launchBiometric()
                                                    else -> {
                                                        if (entered.length < maxLen) {
                                                            entered += key
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("pin_key_$key")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            when (key) {
                                                "DEL" -> Icon(AppIcons.Backspace, contentDescription = "Delete")
                                                "BIO" -> if (biometricEnabled && canBiometric) Icon(AppIcons.Fingerprint, contentDescription = s.unlockWithBiometric) else Spacer(Modifier.size(1.dp))
                                                else -> Text(key, style = MaterialTheme.typography.titleLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (onVerifySecret != null) {
                    Spacer(Modifier.height(18.dp))
                    SlatePrimaryButton(
                        enabled = entered.length >= 4 && !isVerifying && !isLockedOut,
                        onClick = {
                            isVerifying = true
                            onVerifySecret(entered, false) { ok ->
                                isVerifying = false
                                if (ok) {
                                    registerSuccessfulUnlock()
                                    onUnlocked()
                                } else {
                                    registerFailedAttempt()
                                    errorMsg = if (isLockedOut) lockoutMessage() else s.wrongPin
                                    entered = ""
                                }
                            }
                        }
                    ) {
                        Text(s.unlockFolder)
                    }
                } else if (biometricEnabled && (canBiometric || !hasPin)) {
                    Spacer(Modifier.height(20.dp))
                    SlatePrimaryButton(onClick = { launchBiometric() }) {
                        Icon(AppIcons.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.unlockWithBiometric)
                    }
                } else if (!hasPin) {
                    Spacer(Modifier.height(20.dp))
                    SlatePrimaryButton(onClick = onUnlocked) { Text(s.ok) }
                }
            }

            if (onCancel != null) {
                Spacer(Modifier.height(14.dp))
                SlateOutlinedButton(onClick = onCancel) { Text(s.cancel) }
            }
        }
    }
}
