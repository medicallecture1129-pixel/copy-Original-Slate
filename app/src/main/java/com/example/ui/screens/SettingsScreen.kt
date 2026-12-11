package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.AppLockType
import com.example.data.preferences.IconOverridesCodec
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: (() -> Unit)? = null,
    onOpenThemeStore: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val storageUsage by viewModel.storageUsage.collectAsStateWithLifecycle()
    val isSyncingWorkspace by viewModel.isSyncingWorkspace.collectAsStateWithLifecycle()
    val isCloudBusy by viewModel.isCloudBusy.collectAsStateWithLifecycle()
    val driveProgress by viewModel.driveProgress.collectAsStateWithLifecycle()
    val driveRemoteFiles by viewModel.driveRemoteFiles.collectAsStateWithLifecycle()
    val backupProgress by viewModel.backupProgress.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val slateTheme = LocalSlateTheme.current
    val customSpec = LocalThemeCustomization.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.refreshStorageStats() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusBanner()
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let { viewModel.exportBackupZip(it, incremental = false) }
    }
    val exportIncrementalZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let { viewModel.exportBackupZip(it, incremental = true) }
    }
    val importZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.restoreBackupZip(it) }
    }
    val workspaceTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.linkWorkspaceTree(it) }
    }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPageLayoutDialog by remember { mutableStateOf(false) }
    var showDriveBrowserDialog by remember { mutableStateOf(false) }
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.fillMaxSize().slateThemeBackground(),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(s.settingsTitle, color = slateTheme.text) },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = {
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
                                borderColor = slateTheme.accent,
                                glowColor = slateTheme.accent,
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
                                        tint = slateTheme.accent,
                                        selected = true,
                                        slot = com.example.data.preferences.SlateIconSlot.THEME_STORE,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        s.themeStoreTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = slateTheme.accent
                                    )
                                }
                                Text(
                                    "${slateTheme.preset.name} (${if (slateTheme.isDark) "Dark" else "Light"}) • ${settings.bgPattern.localizedLabel(s)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = slateTheme.text,
                                    maxLines = 2
                                )
                                Text(
                                    "${settings.buttonStyle.localizedLabel(s)} • ${settings.buttonShape.localizedLabel(s)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = slateTheme.muted,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                onOpenThemeStore()
                            }) {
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
                            AppLanguage.ENGLISH to "English",
                            AppLanguage.BANGLA to "বাংলা"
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
                                        borderColor = if (isSel) slateTheme.accent else slateTheme.border,
                                        glowColor = slateTheme.accent,
                                        isHighlighted = isSel
                                    )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) slateTheme.accent else slateTheme.text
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
                    Button(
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
                                        borderColor = if (isSel) slateTheme.accent else slateTheme.border,
                                        glowColor = slateTheme.accent,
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
                                        color = if (isSel) slateTheme.accent else slateTheme.text,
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
                        selectedLabelColor = slateTheme.accent,
                        containerColor = slateTheme.surface2,
                        labelColor = slateTheme.text
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.saveMode == SaveMode.EDITABLE,
                            onClick = { viewModel.setSaveMode(SaveMode.EDITABLE) },
                            shape = chipShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = settings.saveMode == SaveMode.EDITABLE,
                                borderColor = slateTheme.border,
                                selectedBorderColor = slateTheme.accent
                            ),
                            label = { Text(s.saveModeEditable) }
                        )
                        FilterChip(
                            selected = settings.saveMode == SaveMode.FLATTEN,
                            onClick = { viewModel.setSaveMode(SaveMode.FLATTEN) },
                            shape = chipShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = settings.saveMode == SaveMode.FLATTEN,
                                borderColor = slateTheme.border,
                                selectedBorderColor = slateTheme.accent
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
                            FilterChip(
                                selected = settings.autoSaveIntervalSec == sec,
                                onClick = { viewModel.setAutoSave(settings.autoSaveEnabled, sec) },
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
                    Text("Version History Limit: ${settings.maxVersionHistory}", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = settings.maxVersionHistory.toFloat(),
                        onValueChange = { viewModel.setMaxVersionHistory(it.toInt()) },
                        valueRange = 3f..20f
                    )
                }
            }

            // 4. Stylus & Handwriting
            item {
                SettingsCard(s.stylusSection) {
                    SettingsToggleRow(s.palmRejection, settings.palmRejection) { viewModel.setPalmRejection(it) }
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
                            FilterChip(selected = settings.stylusButtonAction == act, onClick = { viewModel.setStylusButton(act) }, label = { Text(act.name) })
                        }
                    }
                }
            }

            // 5. One-Handed & Accessibility
            item {
                SettingsCard(s.oneHandedAndAccess) {
                    SettingsToggleRow(s.oneHandedMode, settings.oneHandedMode) { viewModel.setOneHandedMode(it) }
                    SettingsToggleRow(s.leftHandedMode, settings.leftHandedMode) { viewModel.setLeftHandedMode(it) }
                    Text("Font Scale: ${(settings.fontScale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = settings.fontScale, onValueChange = { viewModel.setFontScale(it) }, valueRange = 0.85f..1.35f)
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
                            viewModel.setAppLock(false)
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
                            if (lockEnabled && settings.pinHash.isNotEmpty() && settings.biometricEnabled) {
                                TextButton(onClick = { viewModel.setAppLock(settings.appLockEnabled, "", AppLockType.PIN, true) }) {
                                    Text("Remove")
                                }
                            }
                            OutlinedButton(
                                onClick = { if (lockEnabled) showPinSetupDialog = true },
                                enabled = lockEnabled
                            ) {
                                Text(if (settings.pinHash.isNotEmpty()) "Change PIN" else "Set PIN")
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
                            FilterChip(
                                selected = settings.secureLockTimeoutSec == sec,
                                onClick = { viewModel.setSecureLockTimeoutSec(sec) },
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
                    OutlinedButton(onClick = { viewModel.clearCache() }, modifier = Modifier.fillMaxWidth()) {
                        Text(s.clearCache)
                    }
                    Text(s.recycleRetention, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 30).forEach { d ->
                            FilterChip(selected = settings.recycleBinDays == d, onClick = { viewModel.setRecycleBinDays(d) }, label = { Text("$d days") })
                        }
                    }
                    SettingsToggleRow(
                        label = "Scheduled Auto-Backup (24h)",
                        checked = settings.autoBackupEnabled
                    ) { viewModel.setAutoBackup(it) }
                    SettingsToggleRow(
                        label = "Wi-Fi Only Cloud Backup",
                        checked = settings.wifiOnlyCloudSync
                    ) { viewModel.setWifiOnlySync(it) }
                    backupProgress?.let { bp ->
                        val title = if (bp.isRestore) s.restoreProgressTitle else s.backupProgressTitle
                        val pct = (bp.fraction * 100f).toInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "$title • $pct% (${bp.processedFiles}/${bp.totalFiles})",
                                style = MaterialTheme.typography.labelMedium,
                                color = slateTheme.accent
                            )
                            LinearProgressIndicator(
                                progress = { bp.fraction.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportZipLauncher.launch("SLATE_Full_${System.currentTimeMillis() % 10000}.zip") },
                            enabled = backupProgress == null,
                            modifier = Modifier.weight(1f)
                        ) { Text(s.fullBackupBtn, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        Button(
                            onClick = { exportIncrementalZipLauncher.launch("SLATE_Inc_${System.currentTimeMillis() % 10000}.zip") },
                            enabled = backupProgress == null,
                            modifier = Modifier.weight(1f)
                        ) { Text(s.incrementalBackupBtn, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    OutlinedButton(
                        onClick = { importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                        enabled = backupProgress == null,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.restoreZipImport) }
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
                            OutlinedButton(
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
                        Button(
                            onClick = { workspaceTreeLauncher.launch(null) },
                            modifier = Modifier.weight(1f)
                        ) { Text(s.chooseWorkspaceFolder) }
                        OutlinedButton(
                            onClick = { viewModel.syncWorkspaceFolderNow(silent = false) },
                            enabled = !settings.workspaceTreeUri.isNullOrBlank() && !isSyncingWorkspace,
                            modifier = Modifier.weight(1f)
                        ) { Text(s.syncWorkspaceNow) }
                    }
                }
            }

            // 9. Google Drive Two-Way Sync & Remote Browser
            item {
                SettingsCard(s.googleDriveBackupTitle) {
                    Text(
                        text = s.googleDriveBackupDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = slateTheme.muted
                    )
                    SettingsToggleRow(
                        label = s.driveBackupSync,
                        checked = settings.googleDriveBackupEnabled
                    ) { enabled ->
                        viewModel.setGoogleDriveBackupEnabled(enabled, activity)
                    }
                    if (isCloudBusy || driveProgress != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (driveProgress != null) {
                                    "${s.driveSyncingLabel} ${((driveProgress ?: 0f) * 100).toInt().coerceIn(0, 100)}%"
                                } else {
                                    s.driveSyncingLabel
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = slateTheme.accent
                            )
                            if (driveProgress != null) {
                                LinearProgressIndicator(
                                    progress = { (driveProgress ?: 0f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { activity?.let { viewModel.syncTwoWayWithGoogleDrive(it) } },
                            enabled = activity != null && !isCloudBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.driveTwoWaySyncBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                showDriveBrowserDialog = true
                                activity?.let { viewModel.loadDriveFilesForBrowser(it) }
                            },
                            enabled = activity != null && !isCloudBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.driveBrowseFilesBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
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
        var pin by remember { mutableStateOf("") }
        val isImmersivePin = LocalImmersiveFullscreen.current || (onBack != null && settings.editorFullscreen)
        SlateAlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersivePin),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersivePin)
                Text("Set 4-Digit PIN")
            },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
                    label = { Text("4-Digit PIN") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setAppLock(true, pin, AppLockType.PIN, settings.biometricEnabled)
                        showPinSetupDialog = false
                    },
                    enabled = pin.length == 4
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showPinSetupDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showDriveBrowserDialog) {
        val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
        val isImmersiveDrive = LocalImmersiveFullscreen.current || (onBack != null && settings.editorFullscreen)
        SlateAlertDialog(
            onDismissRequest = { showDriveBrowserDialog = false },
            properties = DialogProperties(decorFitsSystemWindows = !isImmersiveDrive),
            title = {
                EnforceImmersiveStickyIfFullscreen(isImmersiveDrive)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.driveRemoteFilesTitle, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(
                        onClick = { activity?.let { viewModel.loadDriveFilesForBrowser(it) } },
                        enabled = !isCloudBusy
                    ) {
                        ThemedIcon(AppIcons.SyncRefresh, contentDescription = null, tint = slateTheme.accent)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isCloudBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (!isCloudBusy && driveRemoteFiles.isEmpty()) {
                        Text(s.driveNoFilesFound, style = MaterialTheme.typography.bodySmall, color = slateTheme.muted)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(driveRemoteFiles, key = { it.id }) { entry ->
                                val sizeLabel = if (entry.sizeBytes < 1024L * 1024L) {
                                    "${(entry.sizeBytes / 1024L).coerceAtLeast(1L)} KB"
                                } else {
                                    String.format(Locale.US, "%.1f MB", entry.sizeBytes / (1024.0 * 1024.0))
                                }
                                val dateLabel = if (entry.modifiedTimeMs > 0L) dateFmt.format(Date(entry.modifiedTimeMs)) else ""
                                AppCard(innerPadding = 8.dp, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ThemedIcon(AppIcons.Description, contentDescription = null, tint = slateTheme.accent, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (entry.folderPath.isNotEmpty()) {
                                                Text(entry.folderPath.joinToString("/"), style = MaterialTheme.typography.labelSmall, color = slateTheme.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Text(
                                                listOfNotNull(sizeLabel, dateLabel.takeIf { it.isNotBlank() }).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = slateTheme.muted
                                            )
                                        }
                                        TextButton(
                                            onClick = { activity?.let { viewModel.restoreFileFromGoogleDrive(it, entry) } },
                                            enabled = !isCloudBusy
                                        ) {
                                            Text(s.driveRestoreFileBtn)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDriveBrowserDialog = false }) { Text(s.close) }
            }
        )
    }
}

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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.42f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                checkedTrackColor = MaterialTheme.colorScheme.secondary,
                checkedBorderColor = MaterialTheme.colorScheme.secondary
            )
        )
    }
}
