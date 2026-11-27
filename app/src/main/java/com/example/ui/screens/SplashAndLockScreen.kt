package com.example.ui.screens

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

    LaunchedEffect(biometricEnabled, hasPin, canBiometric) {
        if (biometricEnabled && canBiometric) {
            launchBiometric()
        } else if (!hasPin && !(biometricEnabled && canBiometric)) {
            onUnlocked()
        }
    }

    LaunchedEffect(entered, onVerifySecret) {
        if (onVerifySecret == null && entered.length == 4 && expectedPinHash.isNotEmpty()) {
            delay(220L)
            if (SettingsRepository.hashSecret(entered) == expectedPinHash) {
                onUnlocked()
            } else {
                errorMsg = s.wrongPin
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
                border = BorderStroke(1.dp, slateTheme.dockBorder),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = slateTheme.accent, modifier = Modifier.size(30.dp))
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
                androidx.compose.material3.TextButton(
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
                Button(
                    enabled = recoveryInput.trim().length >= 8 && !isVerifying,
                    onClick = {
                        isVerifying = true
                        onVerifySecret(recoveryInput.trim(), true) { ok ->
                            isVerifying = false
                            if (ok) onUnlocked() else errorMsg = s.invalidRecoveryKey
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
                                            .clickable(enabled = !isVerifying) {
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
                    Button(
                        enabled = entered.length >= 4 && !isVerifying,
                        onClick = {
                            isVerifying = true
                            onVerifySecret(entered, false) { ok ->
                                isVerifying = false
                                if (ok) onUnlocked() else {
                                    errorMsg = s.wrongPin
                                    entered = ""
                                }
                            }
                        }
                    ) {
                        Text(s.unlockFolder)
                    }
                } else if (biometricEnabled && canBiometric) {
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { launchBiometric() }) {
                        Icon(AppIcons.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.unlockWithBiometric)
                    }
                } else if (!hasPin) {
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onUnlocked) { Text(s.ok) }
                }
            }

            if (onCancel != null) {
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onCancel) { Text(s.cancel) }
            }
        }
    }
}
