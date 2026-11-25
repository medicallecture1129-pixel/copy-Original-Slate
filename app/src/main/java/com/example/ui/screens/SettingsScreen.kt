package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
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
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.LocalAppStrings
import com.example.data.preferences.AppLockType
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.PresetSlateThemes
import com.example.data.preferences.SaveMode
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateBgType
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemeCategory
import com.example.data.preferences.SlateThemePreset
import com.example.data.preferences.StylusButtonAction
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.localizedLabel
import com.example.model.NotebookCoverStyle
import com.example.model.PageLayoutConfig
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.ui.components.AnimatedPaperStagePreview
import com.example.ui.components.ColorPickerDialog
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
import com.example.ui.theme.ThemeSoundHapticEngine
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.designThemeSpecFor
import com.example.ui.theme.resolveSlateTheme
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.MainViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: (() -> Unit)? = null,
    onOpenThemeStore: () -> Unit = {}
) {
    val s = LocalAppStrings.current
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
    var showCanvasColorBoard by remember { mutableStateOf(false) }
    var showPageLayoutDialog by remember { mutableStateOf(false) }
    var selectedThemeCategory by remember { mutableStateOf(SlateThemeCategory.ALL) }
    var biometricErrorMsg by remember { mutableStateOf<String?>(null) }

    val allThemes = remember(settings.customThemesJson) {
        SettingsRepository.resolveAllSlateThemes(settings)
    }
    val filteredThemes = remember(selectedThemeCategory, allThemes) {
        if (selectedThemeCategory == SlateThemeCategory.ALL) allThemes
        else allThemes.filter { it.category == selectedThemeCategory }
    }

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
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Unified Appearance & 18 Themes Card
            item {
                val designSpec = LocalDesignTheme.current
                val isBn = s === BanglaStrings
                val customCount = remember(settings.customThemesJson) {
                    com.example.data.preferences.SlateCustomThemeBundle.decodeList(settings.customThemesJson).size
                }
                SettingsCard(s.themeSection) {
                    Surface(
                        onClick = {
                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                            onOpenThemeStore()
                        },
                        shape = RoundedCornerShape(designSpec.cardRadiusDp),
                        color = slateTheme.dockActiveBg,
                        border = BorderStroke(1.5.dp, slateTheme.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    s.themeStoreTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = slateTheme.accent
                                )
                                Text(
                                    "${allThemes.size}+ • ${settings.iconPack.localizedLabel(s)} • ${settings.uiFont.localizedLabel(s)} • ${settings.surfaceStyle.localizedLabel(s)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = slateTheme.text,
                                    maxLines = 2
                                )
                                if (settings.highContrast || settings.dynamicMaterialYou) {
                                    Text(
                                        text = if (settings.highContrast) s.themeHighContrastWarning else s.themeMaterialYouActiveNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = slateTheme.accent,
                                        maxLines = 2
                                    )
                                }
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

                    Text(if (isBn) "থিম মোড" else "Theme Mode", style = MaterialTheme.typography.labelMedium, color = slateTheme.text)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(ThemeMode.LIGHT, s.themeLight, AppIcons.ThemeSun),
                            Triple(ThemeMode.DARK, s.themeDark, AppIcons.ThemeMoon),
                            Triple(ThemeMode.SYSTEM, s.themeSystem, AppIcons.ThemeMonitor)
                        ).forEach { (mode, label, icon) ->
                            val isSel = settings.themeMode == mode
                            val borderColor by animateColorAsState(
                                targetValue = if (isSel) slateTheme.accent else slateTheme.border,
                                animationSpec = tween(180),
                                label = "themeModeBorder"
                            )
                            val containerColor by animateColorAsState(
                                targetValue = if (isSel) slateTheme.dockActiveBg else slateTheme.surface2,
                                animationSpec = tween(180),
                                label = "themeModeBg"
                            )
                            Surface(
                                onClick = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    viewModel.setThemeMode(mode)
                                },
                                shape = RoundedCornerShape(designSpec.smallRadiusDp),
                                color = containerColor,
                                border = BorderStroke(if (isSel) 2.dp else designSpec.cardBorderWidthDp, borderColor),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    ThemedIcon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSel) slateTheme.accent else slateTheme.muted,
                                        selected = isSel,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSel) slateTheme.accent else slateTheme.text,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = slateTheme.border.copy(alpha = 0.65f))

                    Text(s.designThemeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = slateTheme.text)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val allCatLabel = if (isBn) "সব (${com.example.core.i18n.toBanglaDigits(allThemes.size)})" else "All (${allThemes.size})"
                        listOf(
                            SlateThemeCategory.ALL to allCatLabel,
                            SlateThemeCategory.MINIMAL to s.themeCatMinimal,
                            SlateThemeCategory.AMOLED to s.themeCatAmoled,
                            SlateThemeCategory.PAPER to s.themeCatPaper,
                            SlateThemeCategory.CYBER to s.themeCatCyber,
                            SlateThemeCategory.AURORA to s.themeCatAurora,
                            SlateThemeCategory.NEBULA to s.themeCatNebula,
                            SlateThemeCategory.SOLAR to s.themeCatSolar,
                            SlateThemeCategory.CUSTOM to s.themeCatMyStudio(customCount)
                        ).forEach { (cat, label) ->
                            val active = selectedThemeCategory == cat
                            Surface(
                                onClick = {
                                    ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                    selectedThemeCategory = cat
                                },
                                shape = RoundedCornerShape(designSpec.pillRadiusDp),
                                color = if (active) slateTheme.accent else slateTheme.surface2,
                                border = BorderStroke(1.dp, if (active) slateTheme.accent else slateTheme.border)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) slateTheme.accentFg else slateTheme.text,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredThemes.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { preset ->
                                    SlateThemePreviewCard(
                                        preset = preset,
                                        previewDark = slateTheme.isDark,
                                        surfaceStyle = settings.surfaceStyle,
                                        bgPattern = settings.bgPattern,
                                        glassOpacity = settings.glassOpacity,
                                        cornerRadiusScale = settings.cornerRadiusScale,
                                        activeLabel = s.activeThemeBadge,
                                        selected = settings.selectedPaletteId == preset.id,
                                        onClick = {
                                            ThemeSoundHapticEngine.playTap(view, customSpec.soundHaptic)
                                            viewModel.selectSlateTheme(preset.id)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = slateTheme.border.copy(alpha = 0.65f))

                    Text("Editor Canvas Background", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorSwatchChip(
                            argb = null,
                            label = "Theme",
                            selected = settings.canvasBgColorArgb == null,
                            onClick = { viewModel.setCanvasBgColorArgb(null) }
                        )
                        settings.canvasBgColorArgb?.let { picked ->
                            ColorSwatchChip(
                                argb = picked,
                                label = "#%06X".format(0xFFFFFF and picked),
                                selected = true,
                                onClick = { showCanvasColorBoard = true }
                            )
                        }
                        ColorBoardTriggerButton(label = s.colorBoardTitle) {
                            showCanvasColorBoard = true
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "UI Scale: ${(settings.uiScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.scale(settings.uiScale)
                            ) {
                                Text(
                                    text = "Aa Preview",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (kotlin.math.abs(settings.uiScale - 1.0f) > 0.02f) {
                            TextButton(onClick = { viewModel.setUiScale(1.0f) }) { Text("Reset 100%") }
                        }
                    }
                    Slider(
                        value = settings.uiScale,
                        onValueChange = { viewModel.setUiScale(it) },
                        valueRange = 0.85f..1.25f
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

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
                            Surface(
                                onClick = { viewModel.setLanguage(lang) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (isSel) 2.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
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
                    Surface(
                        onClick = { showPageLayoutDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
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
                SettingsCard(s.editorDefaults) {
                    Text(s.saveModeLabel, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.saveMode == SaveMode.EDITABLE,
                            onClick = { viewModel.setSaveMode(SaveMode.EDITABLE) },
                            label = { Text(s.saveModeEditable) }
                        )
                        FilterChip(
                            selected = settings.saveMode == SaveMode.FLATTEN,
                            onClick = { viewModel.setSaveMode(SaveMode.FLATTEN) },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportZipLauncher.launch("SLATE_Backup_${System.currentTimeMillis() % 10000}.zip") },
                            modifier = Modifier.weight(1f)
                        ) { Text(s.backupZipExport) }
                        OutlinedButton(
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

            // 8. SAF Workspace Folder Sync
            item {
                SettingsCard(s.workspaceFolderTitle) {
                    val linkedUriLabel = remember(settings.workspaceTreeUri) {
                        settings.workspaceTreeUri?.let {
                            runCatching { Uri.parse(it).lastPathSegment ?: it }.getOrDefault(it)
                        }
                    }
                    if (!linkedUriLabel.isNullOrBlank()) {
                        Text(
                            "Linked Folder: $linkedUriLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            "No workspace folder linked yet",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
        }
    }

    if (showCanvasColorBoard) {
        ColorPickerDialog(
            initialColorArgb = settings.canvasBgColorArgb ?: 0xFFE2E8F0.toInt(),
            recentColors = SettingsRepository.parseColorCsv(settings.recentColorsCsv),
            favoriteColors = SettingsRepository.parseColorCsv(settings.favoriteColorsCsv),
            isHighlighter = false,
            title = "Canvas ${s.colorBoardTitle}",
            onClearColor = {
                viewModel.setCanvasBgColorArgb(null)
                showCanvasColorBoard = false
            },
            onToggleFavorite = { col -> viewModel.toggleFavoriteColor(col) },
            onSelectColor = { picked ->
                viewModel.addRecentColor(picked)
                viewModel.setCanvasBgColorArgb(picked)
                showCanvasColorBoard = false
            },
            onDismiss = { showCanvasColorBoard = false }
        )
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
}

@Composable
private fun ColorBoardTriggerButton(label: String, onClick: () -> Unit) {
    val slateTheme = LocalSlateTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(LocalDesignTheme.current.smallRadiusDp),
        color = slateTheme.surface2,
        border = BorderStroke(1.dp, slateTheme.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(AppIcons.ColorLens, contentDescription = label, tint = slateTheme.accent, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = slateTheme.text)
        }
    }
}

@Composable
private fun ColorSwatchChip(
    argb: Int?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(LocalDesignTheme.current.smallRadiusDp),
        color = if (selected) slateTheme.dockActiveBg else slateTheme.surface2,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) slateTheme.accent else slateTheme.border
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(argb?.let { Color(it) } ?: slateTheme.bgBase)
                    .border(1.dp, slateTheme.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    val fg = argb?.let { if (Color(it).luminance() > 0.5f) Color.Black else Color.White } ?: slateTheme.accent
                    Icon(Icons.Default.Check, null, tint = fg, modifier = Modifier.size(12.dp))
                }
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = slateTheme.text)
        }
    }
}

@Composable
private fun SlateThemePreviewCard(
    preset: SlateThemePreset,
    previewDark: Boolean,
    surfaceStyle: SlateSurfaceStyle,
    bgPattern: SlateBgPattern,
    glassOpacity: Float,
    cornerRadiusScale: Float,
    activeLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewResolved = remember(preset.id, previewDark, surfaceStyle, glassOpacity) {
        resolveSlateTheme(
            preset = preset,
            isDark = previewDark,
            highContrast = false,
            surfaceStyle = surfaceStyle,
            glassOpacity = glassOpacity
        )
    }
    val previewSpec = remember(preset.id, cornerRadiusScale, surfaceStyle) {
        designThemeSpecFor(preset, cornerScale = cornerRadiusScale, surfaceStyle = surfaceStyle)
    }
    val p = previewResolved.palette
    val cardBorder = if (selected) previewResolved.accent else previewResolved.border

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(previewSpec.cardRadiusDp),
        color = previewResolved.solidSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .clip(RoundedCornerShape((previewSpec.cardRadiusDp - 3.dp).coerceAtLeast(4.dp)))
                    .border(
                        width = 0.9.dp,
                        color = previewResolved.border,
                        shape = RoundedCornerShape((previewSpec.cardRadiusDp - 3.dp).coerceAtLeast(4.dp))
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (surfaceStyle == SlateSurfaceStyle.AMOLED_PURE && previewDark) {
                        drawRect(color = Color.Black)
                    } else if (p.bgType == SlateBgType.LINEAR) {
                        val rad = (p.linearAngleDeg - 90f) * (PI / 180.0)
                        val dx = cos(rad).toFloat() * w * 0.55f
                        val dy = sin(rad).toFloat() * h * 0.55f
                        val center = Offset(w * 0.5f, h * 0.5f)
                        val stops = buildList {
                            add(Color(p.glow1))
                            p.linearMid?.let { add(Color(it)) }
                            add(Color(p.glow2))
                        }
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = stops,
                                start = Offset(center.x - dx, center.y - dy),
                                end = Offset(center.x + dx, center.y + dy)
                            )
                        )
                    } else {
                        drawRect(color = previewResolved.bgBase)
                        val r = max(w, h) * 0.72f
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(p.glow1).copy(alpha = p.glow1Alpha * 1.4f), Color.Transparent),
                                center = Offset(w * p.glow1X, h * p.glow1Y),
                                radius = r
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(p.glow2).copy(alpha = p.glow2Alpha * 1.4f), Color.Transparent),
                                center = Offset(w * p.glow2X, h * p.glow2Y),
                                radius = r
                            )
                        )
                    }
                    if (bgPattern == SlateBgPattern.DOT_MATRIX) {
                        val step = 14.dp.toPx()
                        var x = step * 0.5f
                        while (x < w) {
                            var y = step * 0.5f
                            while (y < h) {
                                drawCircle(previewResolved.accent.copy(alpha = 0.22f), 1.dp.toPx(), Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                    } else if (bgPattern == SlateBgPattern.BLUEPRINT_GRID) {
                        val step = 16.dp.toPx()
                        val col = previewResolved.accent.copy(alpha = 0.16f)
                        var x = 0f
                        while (x < w) { drawLine(col, Offset(x, 0f), Offset(x, h), 0.7f); x += step }
                        var y = 0f
                        while (y < h) { drawLine(col, Offset(0f, y), Offset(w, y), 0.7f); y += step }
                    }

                    // Mini wireframe inside preview: top bar + two folder tiles + floating dock
                    val pad = 6.dp.toPx()
                    val cornerPx = (preset.radii.cardDp * cornerRadiusScale * 0.42f).coerceIn(2f, 12f).dp.toPx()
                    val tileW = (w - pad * 3f) / 2f
                    val tileH = 19.dp.toPx()
                    val topY = 14.dp.toPx()
                    for (idx in 0..1) {
                        val left = pad + idx * (tileW + pad)
                        drawRoundRect(
                            color = previewResolved.surface,
                            topLeft = Offset(left, topY),
                            size = androidx.compose.ui.geometry.Size(tileW, tileH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
                        )
                        drawRoundRect(
                            color = previewResolved.border,
                            topLeft = Offset(left, topY),
                            size = androidx.compose.ui.geometry.Size(tileW, tileH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx),
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                        drawCircle(
                            color = if (idx == 0) previewResolved.accent else previewResolved.secondary,
                            radius = 3.dp.toPx(),
                            center = Offset(left + 7.dp.toPx(), topY + tileH * 0.5f)
                        )
                    }

                    // Mini Floating Dock
                    val dockH = 14.dp.toPx()
                    val dockW = w - pad * 2f
                    val dockY = h - dockH - 6.dp.toPx()
                    val dockR = (preset.radii.dockDp * 0.4f).coerceIn(3f, 8f).dp.toPx()
                    drawRoundRect(
                        color = previewResolved.dockBg,
                        topLeft = Offset(pad, dockY),
                        size = androidx.compose.ui.geometry.Size(dockW, dockH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(dockR, dockR)
                    )
                    drawRoundRect(
                        color = previewResolved.dockBorder,
                        topLeft = Offset(pad, dockY),
                        size = androidx.compose.ui.geometry.Size(dockW, dockH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(dockR, dockR),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                    drawCircle(
                        color = previewResolved.accent,
                        radius = 2.6.dp.toPx(),
                        center = Offset(pad + dockW * 0.2f, dockY + dockH * 0.5f)
                    )
                    drawCircle(
                        color = previewResolved.secondary,
                        radius = 2.4.dp.toPx(),
                        center = Offset(pad + dockW * 0.5f, dockY + dockH * 0.5f)
                    )
                }

                // Dual neon color dots + Active badge
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(previewResolved.accent)
                    )
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(previewResolved.secondary)
                    )
                }

                if (selected) {
                    Surface(
                        color = previewResolved.accent,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = activeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = previewResolved.accentFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) previewResolved.accent else previewResolved.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = previewResolved.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
