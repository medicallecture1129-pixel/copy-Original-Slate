package com.example.ui.screens

import com.example.ui.components.SlateFilterChip
import com.example.ui.components.SlateIconButton
import com.example.ui.components.SlateOutlinedButton
import com.example.ui.components.SlatePrimaryButton
import com.example.ui.components.SlateTextButton

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.AppLockType
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.SaveMode
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.StylusButtonAction
import com.example.data.preferences.localizedLabel
import com.example.model.NotebookCoverStyle
import com.example.model.PageLayoutConfig
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.pdf.RealPathResolver
import com.example.ui.components.AnimatedPaperStagePreview
import com.example.ui.components.PageLayoutDialog
import com.example.ui.components.pageSizeSpec
import com.example.ui.theme.AppCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalImmersiveFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateNavigationBarScrim
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: (() -> Unit)? = null,
    onOpenThemeStore: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val isBn = s === BanglaStrings
    val context = LocalContext.current
    val view = LocalView.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val storageUsage by viewModel.storageUsage.collectAsStateWithLifecycle()
    val isSyncingWorkspace by viewModel.isSyncingWorkspace.collectAsStateWithLifecycle()
    val slateTheme = LocalSlateTheme.current
    val customSpec = LocalThemeCustomization.current

    LaunchedEffect(Unit) { viewModel.refreshStorageStats() }

    val exportZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let { viewModel.exportBackupZip(it) }
    }
    val importZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.restoreBackupZip(it) }
    }
    val workspaceTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.linkWorkspaceTree(it) }
    }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var pinAction by remember { mutableStateOf<String?>(null) } // "remove" | "disable"
    var showPageLayoutDialog by remember { mutableStateOf(false) }
    var biometricErrorMsg by remember { mutableStateOf<String?>(null) }

    val biometricStatus = remember(context) {
        runCatching {
            BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
        }.getOrDefault(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasAllFilesAccess by remember {
        mutableStateOf(com.example.pdf.PdfDocumentEngine.hasManageAllFilesPermission())
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAllFilesAccess = com.example.pdf.PdfDocumentEngine.hasManageAllFilesPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        contentColor = slateTheme.text,
        modifier = Modifier.fillMaxSize().slateThemeBackground(),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(s.settingsTitle, color = slateTheme.text) },
                    navigationIcon = {
                        if (onBack != null) {
                            SlateIconButton(onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                onBack()
                            }) {
                                ThemedIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = slateTheme.text)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = slateTheme.dockBg,
                        scrolledContainerColor = slateTheme.solidDockBg,
                        titleContentColor = slateTheme.text,
                        navigationIconContentColor = slateTheme.text,
                        actionIconContentColor = slateTheme.text
                    )
                )
                HorizontalDivider(color = slateTheme.border)
            }
        },
        bottomBar = {
            if (onBack != null) {
                SlateNavigationBarScrim()
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Clean SLATE Theme Store Launcher & Language Card
            item {
                val designSpec = LocalDesignTheme.current
                SettingsCard(s.themeSection) {
                    val bannerShape = RoundedCornerShape(designSpec.cardRadiusDp)
                    Surface(
                        onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            onOpenThemeStore()
                        },
                        shape = bannerShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .slateStyledSurface(
                                shape = bannerShape,
                                baseColor = slateTheme.dockActiveBg,
                                accentColor = slateTheme.accent
                            )
                            .slateBorderEffect(
                                cornerRadiusDp = designSpec.cardRadiusDp,
                                borderColor = Color.White.copy(alpha = 0.18f),
                                glowColor = Color.White.copy(alpha = 0.18f),
                                isHighlighted = true
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemedIcon(
                                        imageVector = AppIcons.ColorLens,
                                        contentDescription = s.themeStoreTitle,
                                        tint = Color.White,
                                        selected = true,
                                        drawSelectedBackground = false,
                                        slot = com.example.data.preferences.SlateIconSlot.THEME_STORE,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        s.themeStoreTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    "${slateTheme.preset.name} • " + when (settings.themeMode) {
                                        com.example.data.preferences.ThemeMode.LIGHT -> "Light"
                                        com.example.data.preferences.ThemeMode.DARK -> "Dark"
                                        com.example.data.preferences.ThemeMode.SYSTEM ->
                                            ("System") +
                                                " (${if (slateTheme.isDark) ("Dark") else ("Light")})"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 2
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            SlatePrimaryButton(
                                onClick = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    onOpenThemeStore()
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = slateTheme.accentEnd
                                )
                            ) {
                                Text(s.themeStoreOpenBtn)
                            }
                        }
                    }

                    HorizontalDivider(color = slateTheme.border.copy(alpha = 0.45f))

                    Text(s.languageLabel, style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            AppLanguage.ENGLISH to "English"
                        ).forEach { (lang, label) ->
                            val isSel = settings.language == lang
                            val langShape = RoundedCornerShape(designSpec.smallRadiusDp)
                            Surface(
                                onClick = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    viewModel.setLanguage(lang)
                                },
                                shape = langShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .slateStyledSurface(
                                        shape = langShape,
                                        baseColor = if (isSel) slateTheme.dockActiveBg else slateTheme.surface2,
                                        accentColor = slateTheme.accent
                                    )
                                    .slateBorderEffect(
                                        cornerRadiusDp = designSpec.smallRadiusDp,
                                        borderColor = if (isSel) Color.White.copy(alpha = 0.18f) else slateTheme.border,
                                        glowColor = Color.White.copy(alpha = 0.18f),
                                        isHighlighted = isSel
                                    )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isSel) "✓ $label" else label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) Color.White else slateTheme.text
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Page Layout
            item {
                val curSize = runCatching { PageSizeOption.valueOf(settings.defaultPageSize) }.getOrDefault(PageSizeOption.A4)
                val curOrient = runCatching { PageOrientation.valueOf(settings.defaultPageOrientation) }.getOrDefault(PageOrientation.PORTRAIT)
                val curTpl = runCatching { PageTemplate.valueOf(settings.defaultPagePattern) }.getOrDefault(PageTemplate.RULED)
                val (sizeTitle, sizeDims, _) = pageSizeSpec(curSize)
                SettingsCard(s.pageLayoutTitle) {
                    val layoutDesign = LocalDesignTheme.current
                    val layoutShape = RoundedCornerShape(layoutDesign.cardRadiusDp)
                    Surface(
                        onClick = { showPageLayoutDialog = true },
                        shape = layoutShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .slateStyledSurface(
                                shape = layoutShape,
                                baseColor = slateTheme.surface2,
                                accentColor = slateTheme.accent
                            )
                            .slateBorderEffect(
                                cornerRadiusDp = layoutDesign.cardRadiusDp,
                                borderColor = slateTheme.border,
                                glowColor = slateTheme.accent
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimatedPaperStagePreview(
                                size = curSize,
                                orientation = curOrient,
                                template = curTpl,
                                cover = NotebookCoverStyle.NONE,
                                title = "",
                                pageColorArgb = settings.pageBgColorArgb
                            )
                            Text(
                                "$sizeTitle • $sizeDims • ${curOrient.name.lowercase().replaceFirstChar { it.uppercase() }} • ${curTpl.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    SlatePrimaryButton(
                        onClick = { showPageLayoutDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.ViewList, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Configure ${s.pageLayoutTitle}")
                    }
                }
            }

            // 3. Editor & Save Behavior
            item {
                val designSpec = LocalDesignTheme.current
                SettingsCard(s.editorDefaults) {
                    Text(s.topTabsModeLabel, style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.data.preferences.TopTabsBarMode.entries.forEach { mode ->
                            val isSel = settings.topTabsBarMode == mode
                            val tabShape = resolveUiShape(customSpec.buttonShape, designSpec.smallRadiusDp)
                            Surface(
                                onClick = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    viewModel.setTopTabsBarMode(mode)
                                },
                                shape = tabShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .slateStyledSurface(
                                        shape = tabShape,
                                        baseColor = if (isSel) slateTheme.dockActiveBg else slateTheme.surface2,
                                        accentColor = slateTheme.accent
                                    )
                                    .slateBorderEffect(
                                        cornerRadiusDp = designSpec.smallRadiusDp,
                                        borderColor = if (isSel) Color.White.copy(alpha = 0.18f) else slateTheme.border,
                                        glowColor = Color.White.copy(alpha = 0.18f),
                                        isHighlighted = isSel
                                    )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.localizedLabel(s),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) Color.White else slateTheme.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = slateTheme.border.copy(alpha = 0.35f))
                    Text(s.saveModeLabel, style = MaterialTheme.typography.labelMedium)
                    val chipShape = resolveUiShape(customSpec.buttonShape, designSpec.smallRadiusDp)
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = slateTheme.dockActiveBg,
                        selectedLabelColor = Color.White,
                        containerColor = slateTheme.surface2,
                        labelColor = slateTheme.text
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SlateFilterChip(
                            selected = settings.saveMode == SaveMode.EDITABLE,
                            onClick = { viewModel.setSaveMode(SaveMode.EDITABLE) },
                            shape = chipShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = settings.saveMode == SaveMode.EDITABLE,
                                borderColor = slateTheme.border,
                                selectedBorderColor = Color.White.copy(alpha = 0.18f)
                            ),
                            label = { Text(s.saveModeEditable) }
                        )
                        SlateFilterChip(
                            selected = settings.saveMode == SaveMode.FLATTEN,
                            onClick = { viewModel.setSaveMode(SaveMode.FLATTEN) },
                            shape = chipShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = settings.saveMode == SaveMode.FLATTEN,
                                borderColor = slateTheme.border,
                                selectedBorderColor = Color.White.copy(alpha = 0.18f)
                            ),
                            label = { Text(s.saveModeFlatten) }
                        )
                    }
                    SettingsToggleRow(
                        label = s.autoSaveLabel,
                        checked = settings.autoSaveEnabled
                    ) {
                        viewModel.setAutoSave(it, settings.autoSaveIntervalSec)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { sec ->
                            SlateFilterChip(
                                selected = settings.autoSaveIntervalSec == sec,
                                onClick = { viewModel.setAutoSave(settings.autoSaveEnabled, sec) },
                                shape = RoundedCornerShape(16.dp),
                                colors = slateSettingsChipColors(),
                                label = { Text("${sec}s") }
                            )
                        }
                    }
                    SettingsToggleRow(
                        label = s.incrementalAutoSaveTitle,
                        checked = settings.incrementalAutoSaveEnabled
                    ) { viewModel.setIncrementalAutoSaveEnabled(it) }
                    Text(
                        text = s.incrementalAutoSaveSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingsToggleRow(
                        label = s.keepBackupOnReplace,
                        checked = settings.keepBackupBeforeReplace
                    ) { viewModel.setKeepBackup(it) }
                    var versionDraft by remember(settings.maxVersionHistory) {
                        mutableFloatStateOf(settings.maxVersionHistory.toFloat())
                    }
                    Text(
                        "Version History Limit: ${versionDraft.toInt()}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = versionDraft,
                        onValueChange = { versionDraft = it },
                        onValueChangeFinished = { viewModel.setMaxVersionHistory(versionDraft.toInt()) },
                        valueRange = 3f..20f,
                        steps = 16
                    )
                }
            }

            // 4. Stylus & Handwriting
            item {
                SettingsCard(s.stylusSection) {
                    SettingsToggleRow(s.stylusOnly, settings.stylusOnlyMode) { viewModel.setStylusOnly(it) }
                    SettingsToggleRow(
                        label = s.handwritingSmoothing,
                        checked = settings.handwritingSmoothing
                    ) { viewModel.setHandwritingSmoothing(it) }
                    SettingsToggleRow(s.scribbleToErase, settings.scribbleToErase) { viewModel.setScribbleToErase(it) }
                    SettingsToggleRow(s.shapeRecognition, settings.shapeRecognition) { viewModel.setShapeRecognition(it) }
                    Text("Stylus Button Action", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StylusButtonAction.entries.forEach { act ->
                            SlateFilterChip(selected = settings.stylusButtonAction == act, onClick = { viewModel.setStylusButton(act) }, shape = RoundedCornerShape(16.dp), colors = slateSettingsChipColors(), label = { Text(when (act) {
                                StylusButtonAction.ERASER -> "Eraser"
                                StylusButtonAction.LASSO -> "Lasso"
                                StylusButtonAction.NEXT_TOOL -> "Next Tool"
                            }) })
                        }
                    }
                }
            }

            // 5. One-Handed & Accessibility
            item {
                SettingsCard(s.oneHandedAndAccess) {
                    var fontDraft by remember(settings.fontScale) { mutableFloatStateOf(settings.fontScale) }
                    Text(
                        "Font Scale: ${(fontDraft * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = fontDraft,
                        onValueChange = { fontDraft = it },
                        onValueChangeFinished = { viewModel.setFontScale(fontDraft) },
                        valueRange = 0.85f..1.35f
                    )
                }
            }

            // 6. Security & App Lock
            item {
                val lockEnabled = settings.appLockEnabled
                val bioAllowed = lockEnabled && settings.pinHash.isNotEmpty()
                SettingsCard(s.appLockSection) {
                    SettingsToggleRow(
                        label = s.enableAppLock,
                        checked = lockEnabled
                    ) { enable ->
                        biometricErrorMsg = null
                        if (!enable) {
                            if (settings.pinHash.isNotEmpty()) {
                                pinAction = "disable"
                                showPinSetupDialog = true
                            } else {
                                viewModel.setAppLock(false, "", AppLockType.PIN, false)
                            }
                        } else if (settings.pinHash.isEmpty()) {
                            showPinSetupDialog = true
                        } else {
                            viewModel.setAppLock(true)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (lockEnabled) 1f else 0.42f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Password / 4-Digit PIN", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = when {
                                    !lockEnabled -> "Locked while App Lock is OFF"
                                settings.pinHash.isNotEmpty() -> "PIN is configured (••••)"
                                    else -> "Not configured"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (lockEnabled && settings.pinHash.isNotEmpty()) {
                                SlateTextButton(onClick = {
                                    pinAction = "remove"
                                    showPinSetupDialog = true
                                }) {
                                    Text("Remove")
                                }
                            }
                            SlateOutlinedButton(
                                onClick = { if (lockEnabled) showPinSetupDialog = true },
                                enabled = lockEnabled
                            ) {
                                Text(if (settings.pinHash.isNotEmpty()) ("Change PIN") else ("Set PIN"))
                            }
                        }
                    }
                    SettingsToggleRow(
                        label = "Fingerprint (Biometric Unlock)",
                        checked = bioAllowed && settings.biometricEnabled,
                        enabled = bioAllowed
                    ) { enableBio ->
                        if (!bioAllowed) return@SettingsToggleRow
                        if (enableBio) {
                            if (biometricStatus == BiometricManager.BIOMETRIC_SUCCESS) {
                                biometricErrorMsg = null
                                viewModel.setAppLock(true, null, AppLockType.PIN, true)
                            } else {
                                biometricErrorMsg = when (biometricStatus) {
                                    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                                        "No fingerprint enrolled on this device. Add one in Android Security Settings."
                                else ->
                                        "Biometric hardware unavailable on this device."
                                }
                            }
                        } else {
                            biometricErrorMsg = null
                            viewModel.setAppLock(true, null, AppLockType.PIN, false)
                        }
                    }
                    biometricErrorMsg?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    SettingsToggleRow(s.blockScreenshots, settings.blockScreenshots) { viewModel.setBlockScreenshots(it) }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(s.secureLockTimeoutLabel, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0 to s.timeoutImmediate,
                            30 to s.timeout30s,
                            60 to s.timeout1m,
                            300 to s.timeout5m
                        ).forEach { (sec, label) ->
                            SlateFilterChip(
                                selected = settings.secureLockTimeoutSec == sec,
                                onClick = { viewModel.setSecureLockTimeoutSec(sec) },
                                shape = RoundedCornerShape(16.dp),
                                colors = slateSettingsChipColors(),
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // 7. Storage, Recycle Bin & Full ZIP Backup
            item {
                SettingsCard(s.storageAndBackup) {
                    val totalKb = storageUsage.values.sum() / 1024L
                    val cacheKb = (storageUsage["cache"] ?: 0L) / 1024L
                    Text("Total Local Usage: ${totalKb} KB (Cache: ${cacheKb} KB)", style = MaterialTheme.typography.bodySmall)
                    SlateOutlinedButton(onClick = { viewModel.clearCache() }, modifier = Modifier.fillMaxWidth()) {
                        Text(s.clearCache)
                    }
                    Text(s.recycleRetention, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 30).forEach { d ->
                            SlateFilterChip(selected = settings.recycleBinDays == d, onClick = { viewModel.setRecycleBinDays(d) }, shape = RoundedCornerShape(16.dp), colors = slateSettingsChipColors(), label = { Text("$d days") })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SlatePrimaryButton(
                            onClick = { exportZipLauncher.launch("SLATE_Backup_${System.currentTimeMillis() % 10000}.zip") },
                            modifier = Modifier.weight(1f)
                        ) { Text(s.backupZipExport) }
                        SlateOutlinedButton(
                            onClick = { importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                            modifier = Modifier.weight(1f)
                        ) { Text(s.restoreZipImport) }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(s.allFilesAccessTitle, style = MaterialTheme.typography.labelMedium)
                        if (hasAllFilesAccess) {
                            Text(
                                text = s.allFilesAccessGranted,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF16A34A)
                            )
                        }
                        if (!hasAllFilesAccess) {
                            SlateOutlinedButton(
                                onClick = {
                                    val appPermIntent = Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    runCatching { context.startActivity(appPermIntent) }.onFailure {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.grantAllFilesAccess)
                            }
                        }
                    }
                }
            }

            // 8. SAF Workspace Folder Sync & Open With Direct Replace Rule
            item {
                SettingsCard(s.workspaceFolderTitle) {
                    val linkedUriLabel = remember(settings.workspaceTreeUri) {
                        val uriStr = settings.workspaceTreeUri ?: return@remember null
                        val real = RealPathResolver.resolveTreeRealPath(context, uriStr)
                        if (!real.isNullOrBlank()) {
                            RealPathResolver.formatRealPathToReadable(real)
                        } else {
                            runCatching { Uri.parse(uriStr).lastPathSegment ?: uriStr }.getOrDefault(uriStr)
                        }
                    }
                    if (!linkedUriLabel.isNullOrBlank()) {
                        Text(
                            "Sync Root: $linkedUriLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            s.onboardingSyncRootEmpty,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SettingsToggleRow(
                        label = s.alwaysReplaceOriginalLabel,
                        checked = settings.alwaysReplaceOriginalOnOpenWith
                    ) { viewModel.setAlwaysReplaceOriginalOnOpenWith(it) }
                    Text(
                        text = s.alwaysReplaceOriginalDesc,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isSyncingWorkspace) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SlatePrimaryButton(
                            onClick = { workspaceTreeLauncher.launch(null) },
                            modifier = Modifier.weight(1f)
                        ) { Text(s.chooseWorkspaceFolder) }
                        SlateOutlinedButton(
                            onClick = { viewModel.syncWorkspaceFolderNow(silent = false) },
                            enabled = !settings.workspaceTreeUri.isNullOrBlank() && !isSyncingWorkspace,
                            modifier = Modifier.weight(1f)
                        ) { Text(s.syncWorkspaceNow) }
                    }
                }
            }
        }
    }

    if (showPageLayoutDialog) {
        val curLayout = PageLayoutConfig(
            pageSize = runCatching { PageSizeOption.valueOf(settings.defaultPageSize) }.getOrDefault(PageSizeOption.A4),
            orientation = runCatching { PageOrientation.valueOf(settings.defaultPageOrientation) }.getOrDefault(PageOrientation.PORTRAIT),
            template = runCatching { PageTemplate.valueOf(settings.defaultPagePattern) }.getOrDefault(PageTemplate.RULED),
            pageColorArgb = settings.pageBgColorArgb
        )
        val customSizes = remember(settings.customPageSizesJson) {
            SettingsRepository.decodeCustomPageSizes(settings.customPageSizesJson)
        }
        val pageColors = remember(settings.pageColorPaletteCsv, settings.pagePaletteCustomized) {
            SettingsRepository.resolvePageQuickPalette(settings)
        }
        PageLayoutDialog(
            currentLayout = curLayout,
            isInAppDocument = false,
            customPageColors = pageColors,
            onAddCustomPageColor = { picked -> viewModel.addToolCustomColor(PaletteTarget.PAGE_COLOR, picked) },
            onRemoveCustomPageColor = { picked -> viewModel.removeToolCustomColor(PaletteTarget.PAGE_COLOR, picked) },
            onResetPageColors = { viewModel.resetToolQuickPalette(PaletteTarget.PAGE_COLOR) },
            customSizes = customSizes,
            onAddCustomSize = { spec -> viewModel.addCustomPageSize(spec) },
            onDeleteCustomSize = { id -> viewModel.deleteCustomPageSize(id) },
            isFullscreen = LocalImmersiveFullscreen.current || (onBack != null && settings.editorFullscreen),
            onApply = { updatedLayout -> viewModel.setDefaultPageLayout(updatedLayout) },
            onDismiss = { showPageLayoutDialog = false }
        )
    }

    if (showPinSetupDialog) {
        val hasCurrentPin = settings.pinHash.isNotEmpty()
        var currentPin by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        val isImmersivePin = LocalImmersiveFullscreen.current || (onBack != null && settings.editorFullscreen)
        val action = pinAction
        SlateAlertDialog(
            onDismissRequest = { showPinSetupDialog = false; pinAction = null },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersivePin),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersivePin)
                Text(
                    when (action) {
                        "remove" -> "Remove PIN?"
                            "disable" -> "Disable App Lock?"
                            else -> if (hasCurrentPin) ("Change PIN")
                        else ("Set 4-Digit PIN")
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (action == "remove") {
                        Text(
                            "Removing the PIN also turns off App Lock and fingerprint unlock, so you cannot be locked out with biometric only.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (hasCurrentPin) {
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) currentPin = it },
                            label = { Text("Current PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                    }
                    if (action == null) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
                            label = { Text("New 4-Digit PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) confirmPin = it },
                            label = { Text("Confirm New PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                    }
                    pinError?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                SlatePrimaryButton(
                    onClick = {
                        val currentOk = !hasCurrentPin ||
                            SettingsRepository.hashSecret(currentPin) == settings.pinHash
                        when {
                            !currentOk -> pinError =
                                "Current PIN is wrong"
                            action == "remove" || action == "disable" -> {
                                viewModel.setAppLock(false, "", AppLockType.PIN, false)
                                showPinSetupDialog = false
                                pinAction = null
                            }
                            pin != confirmPin -> pinError =
                                "PINs do not match"
                            else -> {
                                viewModel.setAppLock(true, pin, AppLockType.PIN, settings.biometricEnabled)
                                showPinSetupDialog = false
                                pinAction = null
                            }
                        }
                    },
                    enabled = (!hasCurrentPin || currentPin.length == 4) &&
                        (action != null || (pin.length == 4 && confirmPin.length == 4))
                ) { Text(if (action == null) s.save else ("Confirm")) }
            },
            dismissButton = {
                SlateTextButton(onClick = { showPinSetupDialog = false; pinAction = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun slateSettingsChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = LocalSlateTheme.current.dockActiveBg,
    selectedLabelColor = Color.White,
    selectedLeadingIconColor = Color.White,
    containerColor = LocalSlateTheme.current.surface2,
    labelColor = LocalSlateTheme.current.text
)

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val view = LocalView.current
    val customSpec = LocalThemeCustomization.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.42f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = { ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic); onCheckedChange(it) },
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                checkedTrackColor = MaterialTheme.colorScheme.secondary,
                checkedBorderColor = MaterialTheme.colorScheme.secondary
            )
        )
    }
}
