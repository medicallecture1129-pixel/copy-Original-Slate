package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.SavedSignatureEntity
import com.example.data.preferences.PaletteTarget
import com.example.model.HighlighterMode
import com.example.model.PageAnnotation
import com.example.model.PenStyle
import com.example.model.ShapeGeometryRules
import com.example.model.StrokeDashStyle
import com.example.model.StrokePoint
import com.example.recording.NoiseCancelledVoiceRecorder
import com.example.recording.RecordingAspectRatio
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.PresetInkPalette
import com.example.ui.theme.PresetShapeFillPalette
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateDropdownMenu
import com.example.ui.theme.SlateToggleChip
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.resolveUiShape
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.toSlateToolIconKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun PenStylesDialog(
    currentStyle: PenStyle,
    activeColorArgb: Int = 0xFF2563EB.toInt(),
    isFullscreen: Boolean = false,
    onSelectStyle: (PenStyle) -> Unit,
    onSavePreset: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val previewColor = Color(activeColorArgb)

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text("Pen Styles / পেন") },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PenStyle.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { st ->
                            val isSel = currentStyle == st
                            val label = when (st) {
                                PenStyle.HARD_TIPPED -> "Hard-Tip"
                                else -> st.name.lowercase().replaceFirstChar { it.uppercase() }
                            }
                            androidx.compose.material3.Surface(
                                onClick = { onSelectStyle(st); onDismiss() },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = androidx.compose.foundation.BorderStroke(
                                    if (isSel) 2.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SlateToolSvgIcon(
                                        kind = st.toSlateToolIconKind(),
                                        dynamicColor = previewColor,
                                        isSelected = isSel,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun HighlighterModesDialog(
    currentMode: HighlighterMode,
    activeColorArgb: Int = 0xFFFDE047.toInt(),
    isFullscreen: Boolean = false,
    onSelectMode: (HighlighterMode) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val previewColor = Color(activeColorArgb)

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text("Highlighter Modes") },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HighlighterMode.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { m ->
                            val isSel = currentMode == m
                            androidx.compose.material3.Surface(
                                onClick = { onSelectMode(m); onDismiss() },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = androidx.compose.foundation.BorderStroke(
                                    if (isSel) 2.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    HighlighterModeCanvasPreview(
                                        mode = m,
                                        color = previewColor,
                                        modifier = Modifier.fillMaxWidth().height(26.dp)
                                    )
                                    Text(
                                        text = m.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun GoToPageDialog(
    currentPage: Int,
    pageCount: Int,
    isFullscreen: Boolean = false,
    onGoToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var pageInput by remember { mutableStateOf("${currentPage + 1}") }
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text(s.goToPage) },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            OutlinedTextField(
                value = pageInput,
                onValueChange = { pageInput = it.filter { c -> c.isDigit() } },
                label = { Text("Page (1..$pageCount)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = {
                val target = ((pageInput.toIntOrNull() ?: 1) - 1).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                onGoToPage(target)
                onDismiss()
            }) { Text(s.confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun ImageSourcePickerDialog(
    isFullscreen: Boolean = false,
    onPickGallery: () -> Unit,
    onOpenCamera: () -> Unit,
    onDismiss: () -> Unit
) {
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text("Insert Image / ছবি যোগ") },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onPickGallery(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(AppIcons.Image, null)
                    Text(" Photo Picker (Gallery)")
                }
                OutlinedButton(
                    onClick = { onOpenCamera(); onDismiss() },
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(AppIcons.CameraAlt, null)
                    Text(" Take Camera Photo")
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SavedSignaturesPickerDialog(
    signatures: List<SavedSignatureEntity>,
    isFullscreen: Boolean = false,
    onSelectSignature: (SavedSignatureEntity) -> Unit,
    onDrawNew: () -> Unit,
    onDismiss: () -> Unit
) {
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text("Signature / স্বাক্ষর") },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onDrawNew(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                    Text("+ Draw New Signature")
                }
                if (signatures.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.height(180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(signatures, key = { it.id }) { sig ->
                            val pts = remember(sig.id) {
                                runCatching { Json.decodeFromString<List<StrokePoint>>(sig.pointsJson) }.getOrDefault(emptyList())
                            }
                            Card(modifier = Modifier.fillMaxWidth().clickable { onSelectSignature(sig); onDismiss() }) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(sig.name, modifier = Modifier.weight(1f))
                                    val sigTint = MaterialTheme.colorScheme.primary
                                    Canvas(modifier = Modifier.weight(1f).height(36.dp)) {
                                        if (pts.size >= 2) {
                                            val p = Path()
                                            p.moveTo(pts[0].x * size.width, pts[0].y * size.height)
                                            for (i in 1 until pts.size) p.lineTo(pts[i].x * size.width, pts[i].y * size.height)
                                            drawPath(p, sigTint, style = Stroke(3f, cap = StrokeCap.Round))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun StickyNoteEditorDialog(
    existing: PageAnnotation?,
    initialColorArgb: Int = 0xFFF59E0B.toInt(),
    customIconColors: List<Int> = emptyList(),
    isFullscreen: Boolean = false,
    voiceLangMode: String = "BN_EN",
    voiceListening: Boolean = false,
    voicePaused: Boolean = false,
    voiceRms: Float = 0f,
    voicePartialText: String = "",
    voiceErrorText: String? = null,
    onSelectVoiceLangMode: ((String) -> Unit)? = null,
    onPauseVoice: (() -> Unit)? = null,
    onResumeVoice: (() -> Unit)? = null,
    onStopVoice: (() -> Unit)? = null,
    onAddCustomColor: (Int) -> Unit = {},
    onVoiceInputRequest: ((String) -> Unit) -> Unit,
    onSave: (text: String, colorArgb: Int) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var note by remember { mutableStateOf(existing?.text ?: "") }
    var iconColorArgb by remember { mutableIntStateOf(existing?.colorArgb ?: initialColorArgb) }
    var showColorBoard by remember { mutableStateOf(false) }

    val baseIconPalette = (listOf(
        0xFFF59E0B.toInt(),
        0xFFEF4444.toInt(),
        0xFF2563EB.toInt(),
        0xFF16A34A.toInt(),
        0xFF9333EA.toInt(),
        0xFF0EA5E9.toInt()
    ) + customIconColors).distinct()

    SlateAlertDialog(
        onDismissRequest = { onStopVoice?.invoke(); onDismiss() },
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text("Sticky Note / নোট") },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Comment / বাংলা নোট") },
                    trailingIcon = {
                        val micTint = when {
                            voiceListening -> Color(0xFF4285F4)
                            voicePaused -> Color(0xFFF59E0B)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        IconButton(onClick = { onVoiceInputRequest { spoken -> note = if (note.isBlank()) spoken else "$note $spoken" } }) {
                            Icon(AppIcons.Mic, "Voice Typing", tint = micTint)
                        }
                    },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                ContinuousVoiceOverlayBar(
                    voiceListening = voiceListening,
                    voicePaused = voicePaused,
                    voiceRms = voiceRms,
                    voicePartialText = voicePartialText,
                    voiceErrorText = voiceErrorText,
                    voiceLangMode = voiceLangMode,
                    onSelectVoiceLangMode = onSelectVoiceLangMode,
                    onPause = onPauseVoice,
                    onResume = onResumeVoice,
                    onStop = onStopVoice
                )
                Text("Icon Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    baseIconPalette.forEach { col ->
                        val isSel = (iconColorArgb and 0xFFFFFF) == (col and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(
                                    if (isSel) 2.5.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                                .clickable { iconColorArgb = col }
                        )
                    }
                    Surface(
                        onClick = { showColorBoard = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = { onStopVoice?.invoke(); onDelete(); onDismiss() }) {
                        Text(s.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(onClick = { onStopVoice?.invoke(); onSave(note, iconColorArgb); onDismiss() }, enabled = note.isNotBlank()) { Text(s.save) }
            }
        },
        dismissButton = { TextButton(onClick = { onStopVoice?.invoke(); onDismiss() }) { Text(s.cancel) } }
    )

    if (showColorBoard) {
        ColorPickerDialog(
            initialColorArgb = iconColorArgb,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onSelectColor = { picked ->
                onAddCustomColor(picked)
                iconColorArgb = picked
            },
            onDismiss = { showColorBoard = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InternalLinkDialog(
    existing: PageAnnotation?,
    totalPages: Int,
    otherDocs: List<DocumentEntity>,
    initialColorArgb: Int = 0xFF2563EB.toInt(),
    customIconColors: List<Int> = emptyList(),
    isFullscreen: Boolean = false,
    onAddCustomColor: (Int) -> Unit = {},
    onCreateLink: (label: String, targetDocId: String?, targetPageIdx: Int, targetUrl: String?, colorArgb: Int) -> Unit,
    onFollowLink: (targetDocId: String?, targetPageIdx: Int) -> Unit,
    onFollowUrl: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val initialTab = when {
        !existing?.targetUrl.isNullOrBlank() -> 2
        existing?.targetDocumentId != null -> 1
        else -> 0
    }
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var label by remember { mutableStateOf(existing?.text ?: "Link") }
    var targetPage by remember { mutableStateOf(((existing?.targetPageIndex ?: 0) + 1).toString()) }
    var selectedDoc by remember { mutableStateOf<DocumentEntity?>(otherDocs.find { it.id == existing?.targetDocumentId } ?: otherDocs.firstOrNull()) }
    var urlInput by remember { mutableStateOf(existing?.targetUrl ?: "https://") }
    var iconColorArgb by remember { mutableIntStateOf(existing?.colorArgb ?: initialColorArgb) }
    var showColorBoard by remember { mutableStateOf(false) }

    val baseIconPalette = (listOf(
        0xFF2563EB.toInt(),
        0xFF16A34A.toInt(),
        0xFF7C3AED.toInt(),
        0xFFEF4444.toInt(),
        0xFFF59E0B.toInt(),
        0xFF0EA5E9.toInt()
    ) + customIconColors).distinct()

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text("Link / Hyperlink") },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existing != null) {
                    val hasUrl = !existing.targetUrl.isNullOrBlank()
                    val existingDocName = existing.targetDocumentId?.let { tid ->
                        otherDocs.find { it.id == tid }?.name
                    }
                    val targetSummary = when {
                        hasUrl -> "Target: ${existing.targetUrl}"
                        existingDocName != null -> "Target: $existingDocName • Page ${(existing.targetPageIndex ?: 0) + 1}"
                        else -> "Target: This PDF • Page ${(existing.targetPageIndex ?: 0) + 1}"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = targetSummary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Button(
                        onClick = {
                            if (hasUrl) onFollowUrl(existing.targetUrl!!)
                            else onFollowLink(existing.targetDocumentId, existing.targetPageIndex ?: 0)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (hasUrl) "Open URL" else "Open Target (Page ${(existing.targetPageIndex ?: 0) + 1})"
                        )
                    }
                }
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SlateToggleChip(checked = selectedTab == 0, onClick = { selectedTab = 0 }, label = "This PDF")
                    if (otherDocs.isNotEmpty()) {
                        SlateToggleChip(checked = selectedTab == 1, onClick = { selectedTab = 1 }, label = "Other PDF")
                    }
                    SlateToggleChip(checked = selectedTab == 2, onClick = { selectedTab = 2 }, label = s.websiteUrlLabel)
                }

                when (selectedTab) {
                    0 -> {
                        OutlinedTextField(
                            value = targetPage,
                            onValueChange = { targetPage = it.filter { c -> c.isDigit() } },
                            label = { Text("Target Page (1..$totalPages)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    1 -> {
                        OutlinedTextField(
                            value = targetPage,
                            onValueChange = { targetPage = it.filter { c -> c.isDigit() } },
                            label = { Text("Target Page") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            otherDocs.take(8).forEach { doc ->
                                SlateToggleChip(
                                    checked = selectedDoc?.id == doc.id,
                                    onClick = { selectedDoc = doc },
                                    label = doc.name
                                )
                            }
                        }
                    }
                    2 -> {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text(s.websiteUrlLabel) },
                            placeholder = { Text("https://example.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text("Icon Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    baseIconPalette.forEach { col ->
                        val isSel = (iconColorArgb and 0xFFFFFF) == (col and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(
                                    if (isSel) 2.5.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                                .clickable { iconColorArgb = col }
                        )
                    }
                    Surface(
                        onClick = { showColorBoard = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pIdx = ((targetPage.toIntOrNull() ?: 1) - 1).coerceAtLeast(0)
                    when (selectedTab) {
                        0 -> onCreateLink(label.ifBlank { "Page ${pIdx + 1}" }, null, pIdx, null, iconColorArgb)
                        1 -> onCreateLink(label.ifBlank { selectedDoc?.name ?: "PDF" }, selectedDoc?.id, pIdx, null, iconColorArgb)
                        2 -> {
                            val trimmed = urlInput.trim()
                            val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
                            onCreateLink(label.ifBlank { normalized }, null, 0, normalized, iconColorArgb)
                        }
                    }
                    onDismiss()
                },
                enabled = selectedTab != 2 || urlInput.trim().length > 3
            ) { Text("Save Link") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    if (showColorBoard) {
        ColorPickerDialog(
            initialColorArgb = iconColorArgb,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onSelectColor = { picked ->
                onAddCustomColor(picked)
                iconColorArgb = picked
            },
            onDismiss = { showColorBoard = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportOptionsDialog(
    initialFileName: String = "SLATE_Export",
    isFullscreen: Boolean = false,
    onExportSaveAsCopy: (format: String, includeAnnotations: Boolean, uniformPageWidth: Boolean, customFileName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var includeAnn by remember { mutableStateOf(true) }
    var uniformPageWidth by remember { mutableStateOf(true) }
    var selectedFormat by remember { mutableStateOf("PDF") }
    var fileName by remember(initialFileName) {
        mutableStateOf(initialFileName.substringBeforeLast('.').ifBlank { "SLATE_Export" })
    }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text(s.exportLabel) },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(true to s.withNotesLabel, false to s.originalOnlyLabel).forEach { (withNotes, lbl) ->
                        val isSel = includeAnn == withNotes
                        Surface(
                            onClick = { includeAnn = withNotes },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                if (isSel) 2.dp else 1.dp,
                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val accentColor = MaterialTheme.colorScheme.primary
                                Canvas(modifier = Modifier.height(24.dp).fillMaxWidth()) {
                                    val w = size.width
                                    val h = size.height
                                    drawLine(Color(0xFF94A3B8), Offset(w * 0.2f, h * 0.35f), Offset(w * 0.8f, h * 0.35f), 4f, StrokeCap.Round)
                                    drawLine(Color(0xFF94A3B8), Offset(w * 0.2f, h * 0.68f), Offset(w * 0.7f, h * 0.68f), 4f, StrokeCap.Round)
                                    if (withNotes) {
                                        drawLine(accentColor.copy(alpha = 0.5f), Offset(w * 0.2f, h * 0.35f), Offset(w * 0.65f, h * 0.35f), 11f, StrokeCap.Round)
                                    }
                                }
                                Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }

                Text("Format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val formats = listOf(
                    Triple("PDF", "PDF", AppIcons.ExportPdf),
                    Triple("DOCX", "Word", AppIcons.ExportWord),
                    Triple("PPTX", "PowerPoint", AppIcons.ExportPowerPoint),
                    Triple("PNG", "Image (PNG)", AppIcons.ExportImage)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    formats.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (fmt, label, icon) ->
                                val isSel = selectedFormat == fmt
                                Surface(
                                    onClick = { selectedFormat = fmt },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        if (isSel) 2.dp else 1.dp,
                                        if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedFormat == "PDF") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Uniform Page Width (W_max)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Switch(checked = uniformPageWidth, onCheckedChange = { uniformPageWidth = it })
                    }
                }

                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text(s.renameFileLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = fileName.trim().ifBlank { "SLATE_Export" }
                    onExportSaveAsCopy(selectedFormat, includeAnn, uniformPageWidth, cleanName)
                    onDismiss()
                }
            ) {
                Text(s.saveAsCopy)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageCropDialog(
    ann: PageAnnotation,
    onDismiss: () -> Unit,
    onApplyCrop: (cropLeft: Float, cropTop: Float, cropRight: Float, cropBottom: Float) -> Unit,
    isFullscreen: Boolean = false,
    onApplyProEdit: ((
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float,
        rotationDeg: Float,
        straightenDeg: Float,
        flipH: Boolean,
        flipV: Boolean,
        filterName: String,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        sharpness: Float,
        cornerRadiusDp: Float,
        borderWidthDp: Float,
        borderColorArgb: Int,
        opacity: Float
    ) -> Unit)? = null
) {
    val s = LocalAppStrings.current
    val density = LocalDensity.current
    val view = LocalView.current
    val hitRadiusPx = with(density) { max(48.dp.toPx(), 108f) }

    val bmp by produceState<Bitmap?>(initialValue = null, ann.mediaPath) {
        value = withContext(Dispatchers.IO) {
            ann.mediaPath?.let { path ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 1400 || bounds.outHeight / sample > 1400) sample *= 2
                val raw = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
                if (raw == null) return@let null
                val exifRot = runCatching {
                    val exif = android.media.ExifInterface(path)
                    when (exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)) {
                        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                }.getOrDefault(0f)
                if (exifRot != 0f) {
                    val m = android.graphics.Matrix().apply { postRotate(exifRot) }
                    val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                    if (rotated !== raw) raw.recycle()
                    rotated
                } else raw
            }
        }
    }

    var studioTab by remember(ann.id) { mutableIntStateOf(0) } // 0: Crop, 1: Transform, 2: Filters & Adjust, 3: Frame & Opacity
    val initCrop = remember(ann.id) {
        rawCropToVisualCrop(
            ann.cropLeft.coerceIn(0f, 0.9f),
            ann.cropTop.coerceIn(0f, 0.9f),
            ann.cropRight.coerceIn(0.1f, 1f),
            ann.cropBottom.coerceIn(0.1f, 1f),
            ann.rotationDeg,
            ann.flipX,
            ann.flipY
        )
    }
    var cropL by remember(ann.id) { mutableFloatStateOf(initCrop[0]) }
    var cropT by remember(ann.id) { mutableFloatStateOf(initCrop[1]) }
    var cropR by remember(ann.id) { mutableFloatStateOf(initCrop[2]) }
    var cropB by remember(ann.id) { mutableFloatStateOf(initCrop[3]) }
    var aspectPreset by remember(ann.id) { mutableStateOf("FREE") }

    var rotationDeg by remember(ann.id) { mutableFloatStateOf(ann.rotationDeg) }
    var straightenDeg by remember(ann.id) { mutableFloatStateOf(ann.imageStraightenDeg) }
    var flipH by remember(ann.id) { mutableStateOf(ann.flipX) }
    var flipV by remember(ann.id) { mutableStateOf(ann.flipY) }

    var filterName by remember(ann.id) { mutableStateOf(ann.imageFilterName) }
    var brightness by remember(ann.id) { mutableFloatStateOf(ann.imageBrightness) }
    var contrast by remember(ann.id) { mutableFloatStateOf(ann.imageContrast) }
    var saturation by remember(ann.id) { mutableFloatStateOf(ann.imageSaturation) }
    var sharpness by remember(ann.id) { mutableFloatStateOf(ann.imageSharpness) }

    var cornerRadiusDp by remember(ann.id) { mutableFloatStateOf(ann.imageCornerRadiusDp) }
    var borderWidthDp by remember(ann.id) { mutableFloatStateOf(ann.imageBorderWidthDp) }
    var borderColorArgb by remember(ann.id) { mutableIntStateOf(ann.imageBorderColorArgb) }
    var opacity by remember(ann.id) { mutableFloatStateOf(ann.opacity.coerceIn(0.1f, 1f)) }

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var activeHandle by remember { mutableStateOf<String?>(null) }

    val previewMatrix = remember(filterName, brightness, contrast, saturation, sharpness) {
        val effBr = brightness + when (filterName) {
            "DOC_SCAN" -> 0.14f
            "VIVID" -> 0.04f
            else -> 0f
        }
        val effCo = (contrast * when (filterName) {
            "DOC_SCAN" -> 1.48f
            "VIVID" -> 1.15f
            "BW" -> 1.12f
            else -> 1f
        } + sharpness * 0.25f).coerceIn(0.4f, 2.5f)
        val effSat = when (filterName) {
            "BW" -> 0f
            "DOC_SCAN" -> 0.12f
            "VIVID" -> (saturation * 1.4f).coerceAtMost(2f)
            else -> saturation
        }
        val m = android.graphics.ColorMatrix()
        val satMat = android.graphics.ColorMatrix().apply { setSaturation(effSat) }
        m.postConcat(satMat)
        val t = 128f * (1f - effCo) + effBr * 120f
        val bcMat = android.graphics.ColorMatrix(
            floatArrayOf(
                effCo, 0f, 0f, 0f, t,
                0f, effCo, 0f, 0f, t,
                0f, 0f, effCo, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        m.postConcat(bcMat)
        ColorMatrix(m.array)
    }

    fun applyAndDismiss() {
        if (bmp != null) {
            val raw = visualCropToRawCrop(cropL, cropT, cropR, cropB, rotationDeg, flipH, flipV)
            if (onApplyProEdit != null) {
                onApplyProEdit(
                    raw[0], raw[1], raw[2], raw[3],
                    rotationDeg, straightenDeg, flipH, flipV,
                    filterName, brightness, contrast, saturation, sharpness,
                    cornerRadiusDp, borderWidthDp, borderColorArgb, opacity
                )
            } else {
                onApplyCrop(raw[0], raw[1], raw[2], raw[3])
            }
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = { applyAndDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val screenCfg = LocalConfiguration.current
        val isCompactScreen = screenCfg.screenWidthDp > screenCfg.screenHeightDp || screenCfg.screenHeightDp < 540
        val maxCropCardH = (screenCfg.screenHeightDp * 0.92f).coerceAtLeast(240f).dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { applyAndDismiss() },
            contentAlignment = Alignment.Center
        ) {
        val slateTheme = LocalSlateTheme.current
        val designSpec = LocalDesignTheme.current
        val cropRadius = designSpec.popupRadiusDp.coerceAtMost(24.dp)
        val cropShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, cropRadius)
        Surface(
            shape = cropShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = if (isCompactScreen) 640.dp else 560.dp)
                .heightIn(max = maxCropCardH)
                .slateStyledSurface(
                    shape = cropShape,
                    baseColor = slateTheme.popupBg,
                    accentColor = slateTheme.accent,
                    isPopupOrDock = true
                )
                .slateBorderEffect(
                    cornerRadiusDp = cropRadius,
                    borderColor = slateTheme.dockBorder,
                    glowColor = slateTheme.accent
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState(), enabled = activeHandle == null)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 8.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.cropImageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            cropL = 0f; cropT = 0f; cropR = 1f; cropB = 1f
                            aspectPreset = "FREE"
                            rotationDeg = 0f; straightenDeg = 0f; flipH = false; flipV = false
                            filterName = "NONE"; brightness = 0f; contrast = 1f; saturation = 1f; sharpness = 0f
                            cornerRadiusDp = 0f; borderWidthDp = 0f; opacity = 1f
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset")
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                val currentBmp = bmp
                val transformedPreviewBmp = remember(currentBmp, rotationDeg, flipH, flipV) {
                    val b = currentBmp ?: return@remember null
                    val normRot = ((rotationDeg.roundToInt() % 360) + 360) % 360
                    if (normRot == 0 && !flipH && !flipV) return@remember b
                    val m = android.graphics.Matrix().apply {
                        if (flipH || flipV) postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
                        if (normRot != 0) postRotate(normRot.toFloat())
                    }
                    runCatching { Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true) }.getOrDefault(b)
                }
                val activeDisplayBmp = remember(transformedPreviewBmp, studioTab, cropL, cropT, cropR, cropB) {
                    val full = transformedPreviewBmp ?: return@remember null
                    if (studioTab == 0) return@remember full
                    val sx = (cropL * full.width).roundToInt().coerceIn(0, (full.width - 2).coerceAtLeast(0))
                    val sy = (cropT * full.height).roundToInt().coerceIn(0, (full.height - 2).coerceAtLeast(0))
                    val ex = (cropR * full.width).roundToInt().coerceIn(sx + 1, full.width)
                    val ey = (cropB * full.height).roundToInt().coerceIn(sy + 1, full.height)
                    val cw = (ex - sx).coerceAtLeast(2)
                    val ch = (ey - sy).coerceAtLeast(2)
                    if (sx == 0 && sy == 0 && cw == full.width && ch == full.height) full
                    else runCatching { Bitmap.createBitmap(full, sx, sy, cw, ch) }.getOrDefault(full)
                }
                if (activeDisplayBmp == null) {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Text("Loading image...")
                    }
                } else {
                    val imgAspect = (activeDisplayBmp.width.toFloat() / activeDisplayBmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 135.dp, max = if (isCompactScreen) 190.dp else 280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val maxW = maxWidth
                        val maxH = maxHeight
                        val boxAspect = maxW / maxH
                        val fittedW = if (imgAspect > boxAspect) maxW else maxH * imgAspect
                        val fittedH = if (imgAspect > boxAspect) maxW / imgAspect else maxH

                        Box(
                            modifier = Modifier
                                .size(width = fittedW, height = fittedH)
                                .background(Color.Black.copy(alpha = 0.85f))
                                .onSizeChanged { boxSize = it }
                                .let { baseMod ->
                                    if (studioTab == 0) {
                                        baseMod.pointerInput(transformedPreviewBmp, hitRadiusPx) {
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                                    val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                                    val lPx = cropL * w
                                                    val rPx = cropR * w
                                                    val tPx = cropT * h
                                                    val bPx = cropB * h
                                                    val corners = mapOf(
                                                        "TL" to Offset(lPx, tPx),
                                                        "TR" to Offset(rPx, tPx),
                                                        "BL" to Offset(lPx, bPx),
                                                        "BR" to Offset(rPx, bPx)
                                                    )
                                                    val edges = mapOf(
                                                        "L" to (Offset(lPx, tPx) to Offset(lPx, bPx)),
                                                        "R" to (Offset(rPx, tPx) to Offset(rPx, bPx)),
                                                        "T" to (Offset(lPx, tPx) to Offset(rPx, tPx)),
                                                        "B" to (Offset(lPx, bPx) to Offset(rPx, bPx))
                                                    )
                                                    val nearCorner = corners.minByOrNull { hypot(it.value.x - offset.x, it.value.y - offset.y) }
                                                    val nearEdge = edges.minByOrNull { (_, seg) ->
                                                        pointToSegmentDistance(offset, seg.first, seg.second)
                                                    }
                                                    val nearCornerDist = nearCorner?.let { hypot(it.value.x - offset.x, it.value.y - offset.y) } ?: Float.MAX_VALUE
                                                    val nearEdgeDist = nearEdge?.let { (_, seg) ->
                                                        pointToSegmentDistance(offset, seg.first, seg.second)
                                                    } ?: Float.MAX_VALUE
                                                    activeHandle = when {
                                                        nearCorner != null && nearCornerDist <= hitRadiusPx -> nearCorner.key
                                                        nearEdge != null && nearEdgeDist <= hitRadiusPx -> nearEdge.key
                                                        offset.x in lPx..rPx && offset.y in tPx..bPx -> "MOVE"
                                                        else -> null
                                                    }
                                                },
                                                onDrag = { change, drag ->
                                                    change.consume()
                                                    val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                                    val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                                    val dx = drag.x / w
                                                    val dy = drag.y / h
                                                    val minGap = 0.08f
                                                    when (activeHandle) {
                                                        "TL" -> {
                                                            cropL = (cropL + dx).coerceIn(0f, cropR - minGap)
                                                            cropT = (cropT + dy).coerceIn(0f, cropB - minGap)
                                                        }
                                                        "TR" -> {
                                                            cropR = (cropR + dx).coerceIn(cropL + minGap, 1f)
                                                            cropT = (cropT + dy).coerceIn(0f, cropB - minGap)
                                                        }
                                                        "BL" -> {
                                                            cropL = (cropL + dx).coerceIn(0f, cropR - minGap)
                                                            cropB = (cropB + dy).coerceIn(cropT + minGap, 1f)
                                                        }
                                                        "BR" -> {
                                                            cropR = (cropR + dx).coerceIn(cropL + minGap, 1f)
                                                            cropB = (cropB + dy).coerceIn(cropT + minGap, 1f)
                                                        }
                                                        "L" -> cropL = (cropL + dx).coerceIn(0f, cropR - minGap)
                                                        "R" -> cropR = (cropR + dx).coerceIn(cropL + minGap, 1f)
                                                        "T" -> cropT = (cropT + dy).coerceIn(0f, cropB - minGap)
                                                        "B" -> cropB = (cropB + dy).coerceIn(cropT + minGap, 1f)
                                                        "MOVE" -> {
                                                            val cw = cropR - cropL
                                                            val ch = cropB - cropT
                                                            val nl = (cropL + dx).coerceIn(0f, 1f - cw)
                                                            val nt = (cropT + dy).coerceIn(0f, 1f - ch)
                                                            cropL = nl; cropR = nl + cw
                                                            cropT = nt; cropB = nt + ch
                                                        }
                                                    }
                                                },
                                                onDragEnd = { activeHandle = null },
                                                onDragCancel = { activeHandle = null }
                                            )
                                        }
                                    } else baseMod
                                }
                        ) {
                            val cornerShape = RoundedCornerShape(cornerRadiusDp.dp)
                            val appliedCornerShape = if (studioTab != 0) cornerShape else RoundedCornerShape(0.dp)
                            Image(
                                bitmap = activeDisplayBmp.asImageBitmap(),
                                contentDescription = "Edit Image",
                                contentScale = ContentScale.FillBounds,
                                colorFilter = ColorFilter.colorMatrix(previewMatrix),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = opacity
                                        rotationZ = straightenDeg
                                        clip = studioTab != 0 && cornerRadiusDp > 0f
                                        shape = appliedCornerShape
                                    }
                                    .let { mod ->
                                        if (studioTab != 0 && borderWidthDp > 0.2f) mod.border(borderWidthDp.dp, Color(borderColorArgb), appliedCornerShape)
                                        else mod
                                    }
                            )
                            if (studioTab == 0) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val l = cropL * size.width
                                    val t = cropT * size.height
                                    val r = cropR * size.width
                                    val b = cropB * size.height
                                    val shade = Color.Black.copy(alpha = 0.56f)
                                    drawRect(shade, Offset.Zero, Size(size.width, t))
                                    drawRect(shade, Offset(0f, b), Size(size.width, size.height - b))
                                    drawRect(shade, Offset(0f, t), Size(l, b - t))
                                    drawRect(shade, Offset(r, t), Size(size.width - r, b - t))
                                    drawRect(Color.White.copy(alpha = 0.92f), Offset(l, t), Size(r - l, b - t), style = Stroke(2.2f))
                                    for (i in 1..2) {
                                        val gx = l + (r - l) * i / 3f
                                        val gy = t + (b - t) * i / 3f
                                        drawLine(Color.White.copy(alpha = 0.45f), Offset(gx, t), Offset(gx, b), 1.2f)
                                        drawLine(Color.White.copy(alpha = 0.45f), Offset(l, gy), Offset(r, gy), 1.2f)
                                    }
                                    // Thick, high-visibility L-brackets & edge bars (#18: >= 44dp hit target, bold 5dp handles)
                                    val arm = 28.dp.toPx().coerceAtMost(min(r - l, b - t) * 0.42f)
                                    val outerSw = 7.dp.toPx()
                                    val innerSw = 4.8.dp.toPx()
                                    val haloCol = Color.Black.copy(alpha = 0.55f)
                                    listOf(haloCol to outerSw, Color.White to innerSw).forEach { (col, sw) ->
                                        drawLine(col, Offset(l, t), Offset(l + arm, t), sw, StrokeCap.Round)
                                        drawLine(col, Offset(l, t), Offset(l, t + arm), sw, StrokeCap.Round)
                                        drawLine(col, Offset(r - arm, t), Offset(r, t), sw, StrokeCap.Round)
                                        drawLine(col, Offset(r, t), Offset(r, t + arm), sw, StrokeCap.Round)
                                        drawLine(col, Offset(l, b), Offset(l + arm, b), sw, StrokeCap.Round)
                                        drawLine(col, Offset(l, b - arm), Offset(l, b), sw, StrokeCap.Round)
                                        drawLine(col, Offset(r - arm, b), Offset(r, b), sw, StrokeCap.Round)
                                        drawLine(col, Offset(r, b - arm), Offset(r, b), sw, StrokeCap.Round)
                                        // Bold mid-edge capsule grips (>= 48dp invisible touch zone centered along each edge)
                                        val mx = (l + r) * 0.5f
                                        val my = (t + b) * 0.5f
                                        val edgeArm = 16.dp.toPx().coerceAtMost(arm)
                                        drawLine(col, Offset(mx - edgeArm, t), Offset(mx + edgeArm, t), sw * 1.15f, StrokeCap.Round)
                                        drawLine(col, Offset(mx - edgeArm, b), Offset(mx + edgeArm, b), sw * 1.15f, StrokeCap.Round)
                                        drawLine(col, Offset(l, my - edgeArm), Offset(l, my + edgeArm), sw * 1.15f, StrokeCap.Round)
                                        drawLine(col, Offset(r, my - edgeArm), Offset(r, my + edgeArm), sw * 1.15f, StrokeCap.Round)
                                    }
                                }
                            }
                        }
                    }
                }

                // Studio Tabs (#11 SlateToggleChip)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Crop", 1 to "Transform", 2 to "Adjust", 3 to "Frame").forEach { (idx, label) ->
                        SlateToggleChip(
                            checked = studioTab == idx,
                            onClick = { studioTab = idx },
                            label = label
                        )
                    }
                }

                when (studioTab) {
                    0 -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("FREE" to "Free", "1:1" to "1:1", "4:3" to "4:3", "16:9" to "16:9", "A4" to "A4").forEach { (key, lbl) ->
                                SlateToggleChip(
                                    checked = aspectPreset == key,
                                    onClick = {
                                        aspectPreset = key
                                        val b = transformedPreviewBmp ?: return@SlateToggleChip
                                        val imgAsp = b.width.toFloat() / b.height.coerceAtLeast(1).toFloat()
                                        val targetAsp = when (key) {
                                            "1:1" -> 1f
                                            "4:3" -> 4f / 3f
                                            "16:9" -> 16f / 9f
                                            "A4" -> 210f / 297f
                                            else -> null
                                        }
                                        if (targetAsp == null) {
                                            cropL = 0f; cropT = 0f; cropR = 1f; cropB = 1f
                                        } else {
                                            val normRatio = targetAsp / imgAsp
                                            val cw = if (normRatio >= 1f) 0.9f else (0.9f * normRatio).coerceIn(0.15f, 0.9f)
                                            val ch = if (normRatio >= 1f) (0.9f / normRatio).coerceIn(0.15f, 0.9f) else 0.9f
                                            cropL = (0.5f - cw / 2f).coerceIn(0f, 1f)
                                            cropR = (0.5f + cw / 2f).coerceIn(0f, 1f)
                                            cropT = (0.5f - ch / 2f).coerceIn(0f, 1f)
                                            cropB = (0.5f + ch / 2f).coerceIn(0f, 1f)
                                        }
                                    },
                                    label = lbl
                                )
                            }
                        }
                    }
                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    rotationDeg = (rotationDeg + 90f) % 360f
                                    val next = transformVisualCropOnDelta(cropL, cropT, cropR, cropB, rotDeltaDeg = 90, flipDeltaH = false, flipDeltaV = false)
                                    cropL = next[0]; cropT = next[1]; cropR = next[2]; cropB = next[3]
                                },
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(AppIcons.Rotate90, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("90°")
                            }
                            SlateToggleChip(
                                checked = flipH,
                                onClick = {
                                    flipH = !flipH
                                    val next = transformVisualCropOnDelta(cropL, cropT, cropR, cropB, rotDeltaDeg = 0, flipDeltaH = true, flipDeltaV = false)
                                    cropL = next[0]; cropT = next[1]; cropR = next[2]; cropB = next[3]
                                },
                                label = "Flip H"
                            )
                            SlateToggleChip(
                                checked = flipV,
                                onClick = {
                                    flipV = !flipV
                                    val next = transformVisualCropOnDelta(cropL, cropT, cropR, cropB, rotDeltaDeg = 0, flipDeltaH = false, flipDeltaV = true)
                                    cropL = next[0]; cropT = next[1]; cropR = next[2]; cropB = next[3]
                                },
                                label = "Flip V"
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tilt ${straightenDeg.roundToInt()}°", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
                            Slider(
                                value = straightenDeg,
                                onValueChange = { raw ->
                                    val snapped = if (abs(raw) <= 2.5f) 0f else raw
                                    if (snapped == 0f && straightenDeg != 0f) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    straightenDeg = snapped
                                },
                                valueRange = -15f..15f,
                                modifier = Modifier.weight(1f).height(26.dp)
                            )
                        }
                    }
                    2 -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("NONE" to "Original", "VIVID" to "Vivid", "DOC_SCAN" to "Doc Scan", "BW" to "B&W").forEach { (key, lbl) ->
                                SlateToggleChip(checked = filterName == key, onClick = { filterName = key }, label = lbl)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bright ${(brightness * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(74.dp))
                            Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.5f..0.5f, modifier = Modifier.weight(1f).height(24.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Contr ${(contrast * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(74.dp))
                            Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..2f, modifier = Modifier.weight(1f).height(24.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Sat ${(saturation * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(74.dp))
                            Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0f..2f, modifier = Modifier.weight(1f).height(24.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Sharp ${(sharpness * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(74.dp))
                            Slider(value = sharpness, onValueChange = { sharpness = it }, valueRange = 0f..1f, modifier = Modifier.weight(1f).height(24.dp))
                        }
                    }
                    3 -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Opacity ${(opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(82.dp))
                            Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.1f..1f, modifier = Modifier.weight(1f).height(24.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Radius ${cornerRadiusDp.roundToInt()}dp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(82.dp))
                            Slider(value = cornerRadiusDp, onValueChange = { cornerRadiusDp = it }, valueRange = 0f..36f, modifier = Modifier.weight(1f).height(24.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Border ${borderWidthDp.roundToInt()}dp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(82.dp))
                            Slider(value = borderWidthDp, onValueChange = { borderWidthDp = it }, valueRange = 0f..10f, modifier = Modifier.weight(1f).height(24.dp))
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PresetInkPalette.take(7).forEach { col ->
                                val isSel = (borderColorArgb and 0xFFFFFF) == (col and 0xFFFFFF)
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(col))
                                        .border(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                        .clickable { borderColorArgb = col }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text(s.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { applyAndDismiss() },
                        enabled = bmp != null
                    ) { Text(s.applyCropLabel) }
                }
            }
        }
        }
    }
}

private fun rawCropToVisualCrop(
    l: Float,
    t: Float,
    r: Float,
    b: Float,
    rotationDeg: Float,
    flipH: Boolean,
    flipV: Boolean
): FloatArray {
    val sL = if (flipH) 1f - r else l
    val sR = if (flipH) 1f - l else r
    val sT = if (flipV) 1f - b else t
    val sB = if (flipV) 1f - t else b
    val normRot = ((rotationDeg.roundToInt() % 360) + 360) % 360
    return when (normRot) {
        90 -> floatArrayOf(1f - sB, sL, 1f - sT, sR)
        180 -> floatArrayOf(1f - sR, 1f - sB, 1f - sL, 1f - sT)
        270 -> floatArrayOf(sT, 1f - sR, sB, 1f - sL)
        else -> floatArrayOf(sL, sT, sR, sB)
    }
}

private fun visualCropToRawCrop(
    l: Float,
    t: Float,
    r: Float,
    b: Float,
    rotationDeg: Float,
    flipH: Boolean,
    flipV: Boolean
): FloatArray {
    val normRot = ((rotationDeg.roundToInt() % 360) + 360) % 360
    val (uL, uT, uR, uB) = when (normRot) {
        90 -> floatArrayOf(t, 1f - r, b, 1f - l)
        180 -> floatArrayOf(1f - r, 1f - b, 1f - l, 1f - t)
        270 -> floatArrayOf(1f - b, l, 1f - t, r)
        else -> floatArrayOf(l, t, r, b)
    }
    val rawL = (if (flipH) 1f - uR else uL).coerceIn(0f, 0.92f)
    val rawT = (if (flipV) 1f - uB else uT).coerceIn(0f, 0.92f)
    val rawR = (if (flipH) 1f - uL else uR).coerceIn((rawL + 0.05f).coerceAtMost(1f), 1f)
    val rawB = (if (flipV) 1f - uT else uB).coerceIn((rawT + 0.05f).coerceAtMost(1f), 1f)
    return floatArrayOf(rawL, rawT, rawR, rawB)
}

private fun transformVisualCropOnDelta(
    l: Float,
    t: Float,
    r: Float,
    b: Float,
    rotDeltaDeg: Int,
    flipDeltaH: Boolean,
    flipDeltaV: Boolean
): FloatArray {
    val sL = if (flipDeltaH) 1f - r else l
    val sR = if (flipDeltaH) 1f - l else r
    val sT = if (flipDeltaV) 1f - b else t
    val sB = if (flipDeltaV) 1f - t else b
    val normRot = ((rotDeltaDeg % 360) + 360) % 360
    return when (normRot) {
        90 -> floatArrayOf(1f - sB, sL, 1f - sT, sR)
        180 -> floatArrayOf(1f - sR, 1f - sB, 1f - sL, 1f - sT)
        270 -> floatArrayOf(sT, 1f - sR, sB, 1f - sL)
        else -> floatArrayOf(sL, sT, sR, sB)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShapeEditDialog(
    ann: PageAnnotation,
    pageAspect: Float,
    customStrokeColors: List<Int> = emptyList(),
    customFillColors: List<Int> = emptyList(),
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier,
    onAddCustomColor: (PaletteTarget, Int) -> Unit = { _, _ -> },
    onApply: (
        dashStyle: StrokeDashStyle,
        strokeColorArgb: Int,
        strokeWidth: Float,
        fillColorArgb: Int?,
        fillOpacity: Float,
        showCenterPoint: Boolean,
        centerPointColorArgb: Int?,
        showIncircle: Boolean,
        incircleColorArgb: Int?,
        incircleDashStyle: StrokeDashStyle,
        incircleStrokeWidth: Float?,
        showCircumcircle: Boolean,
        circumcircleColorArgb: Int?,
        circumcircleDashStyle: StrokeDashStyle,
        circumcircleStrokeWidth: Float?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var dashStyle by remember(ann.id) { mutableStateOf(ann.dashStyle) }
    var strokeColorArgb by remember(ann.id) { mutableIntStateOf(ann.colorArgb) }
    var strokeWidth by remember(ann.id) { mutableFloatStateOf(ann.strokeWidth) }
    var fillColorArgb by remember(ann.id) { mutableStateOf(ann.fillColorArgb) }
    var fillOpacity by remember(ann.id) { mutableFloatStateOf(ann.fillOpacity) }

    var showCenterPoint by remember(ann.id) { mutableStateOf(ann.showCenterPoint) }
    var centerColorArgb by remember(ann.id) { mutableStateOf(ann.centerPointColorArgb ?: ann.geometryColorArgb) }

    var showCircumcircle by remember(ann.id) { mutableStateOf(ann.showCircumcircle) }
    var circumColorArgb by remember(ann.id) { mutableStateOf(ann.circumcircleColorArgb ?: ann.geometryColorArgb) }
    var circumDash by remember(ann.id) { mutableStateOf(ann.circumcircleDashStyle) }
    var circumWidth by remember(ann.id) { mutableFloatStateOf(ann.circumcircleStrokeWidth ?: ann.geometryStrokeWidth ?: 2f) }

    var showIncircle by remember(ann.id) { mutableStateOf(ann.showIncircle) }
    var incircleColorArgb by remember(ann.id) { mutableStateOf(ann.incircleColorArgb ?: ann.geometryColorArgb) }
    var incircleDash by remember(ann.id) { mutableStateOf(ann.incircleDashStyle) }
    var incircleWidth by remember(ann.id) { mutableFloatStateOf(ann.incircleStrokeWidth ?: ann.geometryStrokeWidth ?: 2f) }

    var activeBoardKind by remember { mutableStateOf<String?>(null) } // STROKE, FILL, CENTER, CIRCUM, INCIRCLE

    fun emitLiveUpdate() {
        onApply(
            dashStyle,
            strokeColorArgb,
            strokeWidth,
            fillColorArgb,
            fillOpacity,
            showCenterPoint,
            centerColorArgb,
            showIncircle,
            incircleColorArgb,
            incircleDash,
            incircleWidth,
            showCircumcircle,
            circumColorArgb,
            circumDash,
            circumWidth
        )
    }

    val shapeKind = ann.shapeKind
    val supportsCenter = shapeKind != null && ShapeGeometryRules.supportsCenterPoint(shapeKind)
    val supportsIncircle = shapeKind != null && ShapeGeometryRules.supportsIncircle(
        shapeKind,
        (ann.right - ann.left).coerceAtLeast(0.01f),
        (ann.bottom - ann.top).coerceAtLeast(0.01f),
        pageAspect
    )
    val supportsCircum = shapeKind != null && ShapeGeometryRules.supportsCircumcircle(shapeKind)

    val strokePalette = (PresetInkPalette.take(8) + customStrokeColors).distinct()
    val fillPalette = (PresetShapeFillPalette.take(6) + customFillColors).distinct()

    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val shapeInspectorRadius = designSpec.popupRadiusDp.coerceAtMost(22.dp)
    val shapeInspectorShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, shapeInspectorRadius)
    val shapeInspectorMaxH = (LocalConfiguration.current.screenHeightDp * 0.72f).coerceAtLeast(200f).dp
    Surface(
        shape = shapeInspectorShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .imePadding()
            .fillMaxWidth(0.96f)
            .widthIn(max = 540.dp)
            .heightIn(max = shapeInspectorMaxH)
            .slateStyledSurface(
                shape = shapeInspectorShape,
                baseColor = slateTheme.popupBg,
                accentColor = slateTheme.accent,
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = shapeInspectorRadius,
                borderColor = slateTheme.dockBorder,
                glowColor = slateTheme.accent
            )
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shape Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StrokeDashStyle.entries.forEach { ds ->
                        SlateToggleChip(
                            checked = dashStyle == ds,
                            onClick = { dashStyle = ds; emitLiveUpdate() },
                            label = ds.name.lowercase().replaceFirstChar { it.uppercase() }
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Check, s.doneLabel, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Stroke Color + Fill Color compactly stacked so Fill Opacity is always visible without scrolling
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Stroke", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp))
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    strokePalette.forEach { col ->
                        val isSel = (strokeColorArgb and 0xFFFFFF) == (col and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { strokeColorArgb = col; emitLiveUpdate() }
                        )
                    }
                    Surface(
                        onClick = { activeBoardKind = "STROKE" },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }

            // Border Thickness Slider (0.25f..24f #17)
            val strokeLbl = if (strokeWidth < 1f) String.format(java.util.Locale.US, "%.2f", strokeWidth) else "${strokeWidth.roundToInt()}"
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${s.borderWidthLabel} ${strokeLbl}px", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(88.dp))
                Slider(value = strokeWidth.coerceIn(0.25f, 24f), onValueChange = { strokeWidth = it; emitLiveUpdate() }, valueRange = 0.25f..24f, modifier = Modifier.weight(1f).height(22.dp))
            }

            // Fill Color + Fill Opacity (always visible without scroll #18)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Fill", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp))
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SlateToggleChip(checked = fillColorArgb == null, onClick = { fillColorArgb = null; emitLiveUpdate() }, label = "None")
                    fillPalette.forEach { col ->
                        val isSel = fillColorArgb == col
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { fillColorArgb = col; emitLiveUpdate() }
                        )
                    }
                    Surface(
                        onClick = { activeBoardKind = "FILL" },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    AppIcons.OpacityEye,
                    contentDescription = null,
                    tint = if (fillColorArgb != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    "${s.fillOpacityLabel} ${(fillOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fillColorArgb != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.width(82.dp)
                )
                Slider(
                    value = fillOpacity,
                    onValueChange = { fillOpacity = it; emitLiveUpdate() },
                    enabled = fillColorArgb != null,
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f).height(22.dp)
                )
            }

            // Geometric Elements (Center Point, Circumcircle, Incircle)
            if (supportsCenter || supportsCircum || supportsIncircle) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.geometryHelperStyleLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    if (supportsCenter) {
                        SlateToggleChip(
                            checked = showCenterPoint,
                            onClick = { showCenterPoint = !showCenterPoint; emitLiveUpdate() },
                            label = s.centerPointLabel
                        )
                    }
                    if (supportsCircum) {
                        SlateToggleChip(
                            checked = showCircumcircle,
                            onClick = { showCircumcircle = !showCircumcircle; emitLiveUpdate() },
                            label = s.circumcircleLabel
                        )
                    }
                    if (supportsIncircle) {
                        SlateToggleChip(
                            checked = showIncircle,
                            onClick = { showIncircle = !showIncircle; emitLiveUpdate() },
                            label = s.incircleLabel
                        )
                    }
                }

                if (supportsCenter && showCenterPoint) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.centerPointLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SlateToggleChip(checked = centerColorArgb == null, onClick = { centerColorArgb = null; emitLiveUpdate() }, label = "Auto")
                        strokePalette.take(6).forEach { col ->
                            val isSel = centerColorArgb == col
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable { centerColorArgb = col; emitLiveUpdate() }
                            )
                        }
                        Surface(
                            onClick = { activeBoardKind = "CENTER" },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(20.dp)
                        ) { Box(contentAlignment = Alignment.Center) { Icon(AppIcons.ColorLens, null, modifier = Modifier.size(12.dp)) } }
                    }
                }

                if (supportsCircum && showCircumcircle) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.circumcircleLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(StrokeDashStyle.SOLID, StrokeDashStyle.DASHED).forEach { ds ->
                            SlateToggleChip(
                                checked = circumDash == ds,
                                onClick = { circumDash = ds; emitLiveUpdate() },
                                label = ds.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        }
                        SlateToggleChip(checked = circumColorArgb == null, onClick = { circumColorArgb = null; emitLiveUpdate() }, label = "Auto")
                        strokePalette.take(5).forEach { col ->
                            val isSel = circumColorArgb == col
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable { circumColorArgb = col; emitLiveUpdate() }
                            )
                        }
                        Surface(
                            onClick = { activeBoardKind = "CIRCUM" },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(20.dp)
                        ) { Box(contentAlignment = Alignment.Center) { Icon(AppIcons.ColorLens, null, modifier = Modifier.size(12.dp)) } }
                        Text("${circumWidth.roundToInt()}px", style = MaterialTheme.typography.labelSmall)
                        Slider(value = circumWidth, onValueChange = { circumWidth = it; emitLiveUpdate() }, valueRange = 1f..10f, modifier = Modifier.width(84.dp).height(20.dp))
                    }
                }

                if (supportsIncircle && showIncircle) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.incircleLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(StrokeDashStyle.SOLID, StrokeDashStyle.DASHED).forEach { ds ->
                            SlateToggleChip(
                                checked = incircleDash == ds,
                                onClick = { incircleDash = ds; emitLiveUpdate() },
                                label = ds.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        }
                        SlateToggleChip(checked = incircleColorArgb == null, onClick = { incircleColorArgb = null; emitLiveUpdate() }, label = "Auto")
                        strokePalette.take(5).forEach { col ->
                            val isSel = incircleColorArgb == col
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable { incircleColorArgb = col; emitLiveUpdate() }
                            )
                        }
                        Surface(
                            onClick = { activeBoardKind = "INCIRCLE" },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(20.dp)
                        ) { Box(contentAlignment = Alignment.Center) { Icon(AppIcons.ColorLens, null, modifier = Modifier.size(12.dp)) } }
                        Text("${incircleWidth.roundToInt()}px", style = MaterialTheme.typography.labelSmall)
                        Slider(value = incircleWidth, onValueChange = { incircleWidth = it; emitLiveUpdate() }, valueRange = 1f..10f, modifier = Modifier.width(84.dp).height(20.dp))
                    }
                }
            }
        }
    }

    activeBoardKind?.let { target ->
        val initColor = when (target) {
            "FILL" -> fillColorArgb ?: 0x442563EB
            "CENTER" -> centerColorArgb ?: strokeColorArgb
            "CIRCUM" -> circumColorArgb ?: strokeColorArgb
            "INCIRCLE" -> incircleColorArgb ?: strokeColorArgb
            else -> strokeColorArgb
        }
        ColorPickerDialog(
            initialColorArgb = initColor,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onClearColor = if (target == "FILL") {
                { fillColorArgb = null; emitLiveUpdate() }
            } else null,
            onSelectColor = { picked ->
                when (target) {
                    "STROKE" -> {
                        onAddCustomColor(PaletteTarget.SHAPE_STROKE, picked)
                        strokeColorArgb = picked
                    }
                    "FILL" -> {
                        onAddCustomColor(PaletteTarget.SHAPE_FILL, picked)
                        fillColorArgb = picked
                    }
                    "CENTER" -> {
                        onAddCustomColor(PaletteTarget.SHAPE_STROKE, picked)
                        centerColorArgb = picked
                    }
                    "CIRCUM" -> {
                        onAddCustomColor(PaletteTarget.SHAPE_STROKE, picked)
                        circumColorArgb = picked
                    }
                    "INCIRCLE" -> {
                        onAddCustomColor(PaletteTarget.SHAPE_STROKE, picked)
                        incircleColorArgb = picked
                    }
                }
                emitLiveUpdate()
            },
            onDismiss = { activeBoardKind = null }
        )
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun VoiceNoteRecorderDialog(
    existing: PageAnnotation?,
    mediaDir: File,
    initialColorArgb: Int = 0xFF7C3AED.toInt(),
    customIconColors: List<Int> = emptyList(),
    isFullscreen: Boolean = false,
    onAddCustomColor: (Int) -> Unit = {},
    onWriteWhileRecording: ((noteId: String, audioPath: String, title: String, colorArgb: Int, recorder: NoiseCancelledVoiceRecorder) -> Unit)? = null,
    onSave: (audioPath: String, durationMs: Long, title: String, colorArgb: Int) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val targetNoteId = remember(existing?.id) { existing?.id ?: UUID.randomUUID().toString() }
    var title by remember { mutableStateOf(existing?.text ?: "Voice Note") }
    var iconColorArgb by remember { mutableIntStateOf(existing?.colorArgb ?: initialColorArgb) }
    var audioPath by remember { mutableStateOf(existing?.mediaPath ?: "") }
    var durationMs by remember { mutableLongStateOf(existing?.audioDurationMs ?: 0L) }
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var handedOffRecorder by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showColorBoard by remember { mutableStateOf(false) }
    var waveLevels by remember { mutableStateOf(List(18) { 0.15f }) }
    var recorder by remember { mutableStateOf<NoiseCancelledVoiceRecorder?>(null) }

    fun stopRecordingInternal() {
        runCatching { recorder?.stop() }
        recorder = null
        isRecording = false
        isPaused = false
    }

    fun startNewRecording() {
        errorMsg = null
        runCatching {
            if (!mediaDir.exists()) mediaDir.mkdirs()
            val targetFile = File(mediaDir, "voice_${UUID.randomUUID()}.m4a")
            val nr = NoiseCancelledVoiceRecorder(context)
            val started = nr.start(targetFile)
            if (started) {
                recorder = nr
                audioPath = targetFile.absolutePath
                durationMs = 0L
                isRecording = true
                isPaused = false
            } else {
                errorMsg = "Microphone unavailable"
                recorder = null
                isRecording = false
                isPaused = false
            }
        }.onFailure { err ->
            errorMsg = err.localizedMessage ?: "Microphone unavailable"
            recorder = null
            isRecording = false
            isPaused = false
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startNewRecording() else errorMsg = "Microphone permission required"
    }

    LaunchedEffect(isRecording, isPaused) {
        while (isRecording && !isPaused) {
            delay(150L)
            durationMs += 150L
            val ampNorm = runCatching {
                recorder?.pollAmplitudeNorm()?.coerceIn(0.12f, 1f) ?: 0.15f
            }.getOrDefault(0.15f)
            waveLevels = waveLevels.drop(1) + ampNorm
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!handedOffRecorder && recorder != null) {
                stopRecordingInternal()
            }
        }
    }

    val iconPalette = (listOf(
        0xFF7C3AED.toInt(),
        0xFFEF4444.toInt(),
        0xFF2563EB.toInt(),
        0xFF16A34A.toInt(),
        0xFFF59E0B.toInt(),
        0xFF0EA5E9.toInt()
    ) + customIconColors).distinct()

    SlateAlertDialog(
        onDismissRequest = {
            if (isRecording) stopRecordingInternal()
            onDismiss()
        },
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = { Text(s.voiceNoteLabel) },
        text = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when {
                                isRecording && isPaused -> "Paused • ${formatDurationMs(durationMs)}"
                                isRecording -> "${s.recordingInProgress} • ${formatDurationMs(durationMs)}"
                                audioPath.isNotBlank() && File(audioPath).exists() -> "Recorded • ${formatDurationMs(durationMs)}"
                                else -> "00:00"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isRecording && !isPaused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )

                        Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
                            val barW = size.width / (waveLevels.size * 2f)
                            waveLevels.forEachIndexed { idx, level ->
                                val h = (size.height * level).coerceAtLeast(4f)
                                val x = idx * (barW * 2f) + barW * 0.5f
                                val y = (size.height - h) / 2f
                                drawRoundRect(
                                    color = Color(iconColorArgb),
                                    topLeft = Offset(x, y),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isRecording) {
                                Button(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) startNewRecording() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                ) {
                                    Icon(AppIcons.Mic, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (audioPath.isNotBlank()) s.reRecordLabel else "Record")
                                }
                            } else {
                                OutlinedButton(onClick = {
                                    runCatching {
                                        if (isPaused) {
                                            recorder?.resume()
                                            isPaused = false
                                        } else {
                                            recorder?.pause()
                                            isPaused = true
                                        }
                                    }
                                }) {
                                    Text(if (isPaused) "Resume" else "Pause")
                                }
                                Button(onClick = { stopRecordingInternal() }) {
                                    Icon(AppIcons.Stop, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            }
                        }

                        if (isRecording && recorder != null && onWriteWhileRecording != null) {
                            OutlinedButton(
                                onClick = {
                                    val rec = recorder ?: return@OutlinedButton
                                    handedOffRecorder = true
                                    recorder = null
                                    isRecording = false
                                    onWriteWhileRecording(
                                        targetNoteId,
                                        audioPath,
                                        title.ifBlank { "Voice Note" },
                                        iconColorArgb,
                                        rec
                                    )
                                    onDismiss()
                                }
                            ) {
                                Icon(AppIcons.Edit, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.writeWhileRecordingLabel, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        errorMsg?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Text("Icon Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    iconPalette.forEach { col ->
                        val isSel = (iconColorArgb and 0xFFFFFF) == (col and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(
                                    if (isSel) 2.5.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                                .clickable { iconColorArgb = col }
                        )
                    }
                    Surface(
                        onClick = { showColorBoard = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.ColorLens, contentDescription = s.colorBoardTitle, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = {
                        if (isRecording) stopRecordingInternal()
                        onDelete()
                        onDismiss()
                    }) {
                        Text(s.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        if (isRecording) stopRecordingInternal()
                        onSave(audioPath, durationMs, title.ifBlank { "Voice Note" }, iconColorArgb)
                        onDismiss()
                    },
                    enabled = audioPath.isNotBlank() && File(audioPath).exists() && !isRecording
                ) { Text(s.save) }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (isRecording) stopRecordingInternal()
                onDismiss()
            }) { Text(s.cancel) }
        }
    )

    if (showColorBoard) {
        ColorPickerDialog(
            initialColorArgb = iconColorArgb,
            recentColors = emptyList(),
            favoriteColors = emptyList(),
            isHighlighter = false,
            isFullscreen = isFullscreen,
            title = s.colorBoardTitle,
            onSelectColor = { picked ->
                onAddCustomColor(picked)
                iconColorArgb = picked
            },
            onDismiss = { showColorBoard = false }
        )
    }
}

@Composable
fun VoiceNoteAudioPlayerBar(
    ann: PageAnnotation,
    seekRequestMs: Pair<Long, Long>? = null,
    onPlaybackPositionChanged: ((String, Long) -> Unit)? = null,
    onClose: () -> Unit,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var isPlaying by remember(ann.id) { mutableStateOf(false) }
    var currentMs by remember(ann.id) { mutableLongStateOf(0L) }
    var totalMs by remember(ann.id) { mutableLongStateOf(ann.audioDurationMs.coerceAtLeast(1000L)) }
    var speed by remember(ann.id) { mutableFloatStateOf(1.0f) }
    var mediaPlayer by remember(ann.id) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(ann.id, ann.mediaPath) {
        val path = ann.mediaPath
        val mp = if (!path.isNullOrBlank() && File(path).exists()) {
            runCatching {
                MediaPlayer().apply {
                    setDataSource(path)
                    prepare()
                    totalMs = duration.toLong().coerceAtLeast(1000L)
                    setOnCompletionListener {
                        isPlaying = false
                        currentMs = 0L
                        onPlaybackPositionChanged?.invoke(ann.id, 0L)
                        runCatching { seekTo(0) }
                    }
                    start()
                    isPlaying = true
                }
            }.getOrNull()
        } else null
        mediaPlayer = mp
        onDispose {
            runCatching { mp?.stop() }
            runCatching { mp?.release() }
            mediaPlayer = null
        }
    }

    LaunchedEffect(seekRequestMs, mediaPlayer) {
        val req = seekRequestMs ?: return@LaunchedEffect
        val mp = mediaPlayer ?: return@LaunchedEffect
        val target = req.first.coerceIn(0L, totalMs)
        runCatching {
            mp.seekTo(target.toInt())
            currentMs = target
            onPlaybackPositionChanged?.invoke(ann.id, target)
            if (!isPlaying) {
                mp.start()
                isPlaying = true
            }
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying && mediaPlayer != null) {
            delay(120L)
            runCatching {
                val pos = (mediaPlayer?.currentPosition ?: 0).toLong()
                currentMs = pos
                onPlaybackPositionChanged?.invoke(ann.id, pos)
            }
        }
    }

    val slateTheme = LocalSlateTheme.current
    val designSpec = LocalDesignTheme.current
    val playerRadius = designSpec.popupRadiusDp.coerceAtMost(22.dp)
    val playerShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, playerRadius)
    Surface(
        shape = playerShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 520.dp)
            .slateStyledSurface(
                shape = playerShape,
                baseColor = slateTheme.popupBg,
                accentColor = Color(ann.colorArgb),
                isPopupOrDock = true
            )
            .slateBorderEffect(
                cornerRadiusDp = playerRadius,
                borderColor = Color(ann.colorArgb),
                glowColor = Color(ann.colorArgb),
                isHighlighted = true
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = {
                            val mp = mediaPlayer ?: return@IconButton
                            if (isPlaying) {
                                runCatching { mp.pause() }
                                isPlaying = false
                            } else {
                                runCatching {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        mp.playbackParams = mp.playbackParams.setSpeed(speed)
                                    }
                                    mp.start()
                                }
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            if (isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color(ann.colorArgb)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            ann.text.ifBlank { s.voiceNoteLabel },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${formatDurationMs(currentMs)} / ${formatDurationMs(totalMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    var showSpeedMenu by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(
                            onClick = { showSpeedMenu = true },
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            val spStr = if (speed == speed.toInt().toFloat()) "${speed.toInt()}x" else "${speed}x"
                            Text(spStr, style = MaterialTheme.typography.labelSmall)
                        }
                        SlateDropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }, isFullscreen = isFullscreen) {
                            listOf(1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { sp ->
                                val spLbl = if (sp == sp.toInt().toFloat()) "${sp.toInt()}x" else "${sp}x"
                                DropdownMenuItem(
                                    text = { Text(spLbl, fontWeight = if (abs(speed - sp) < 0.05f) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = {
                                        showSpeedMenu = false
                                        speed = sp
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            runCatching {
                                                mediaPlayer?.let { mp ->
                                                    if (isPlaying) mp.playbackParams = mp.playbackParams.setSpeed(sp)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Slider(
                value = currentMs.toFloat().coerceIn(0f, totalMs.toFloat().coerceAtLeast(1f)),
                onValueChange = { pos ->
                    currentMs = pos.toLong()
                    runCatching { mediaPlayer?.seekTo(currentMs.toInt()) }
                },
                valueRange = 0f..totalMs.toFloat().coerceAtLeast(1f),
                modifier = Modifier.fillMaxWidth().height(24.dp)
            )
        }
    }
}


@Composable
fun SaveProgressModalDialog(
    progressPercent: Int?,
    isFullscreen: Boolean = false
) {
    if (progressPercent == null) return
    val s = LocalAppStrings.current
    val pct = progressPercent.coerceIn(0, 100)
    val done = pct >= 100
    val checkScale by animateFloatAsState(
        targetValue = if (done) 1f else 0.72f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "save_done_scale"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        val slateTheme = LocalSlateTheme.current
        val designSpec = LocalDesignTheme.current
        val saveRadius = designSpec.popupRadiusDp.coerceAtMost(24.dp)
        val saveShape = resolveUiShape(LocalThemeCustomization.current.buttonShape, saveRadius)
        Surface(
            shape = saveShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            shadowElevation = 0.dp,
            modifier = Modifier
                .widthIn(min = 250.dp, max = 340.dp)
                .slateStyledSurface(
                    shape = saveShape,
                    baseColor = slateTheme.popupBg,
                    accentColor = slateTheme.accent,
                    isPopupOrDock = true
                )
                .slateBorderEffect(
                    cornerRadiusDp = saveRadius,
                    borderColor = slateTheme.dockBorder,
                    glowColor = slateTheme.accent
                )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (done) {
                    Box(
                        modifier = Modifier
                            .size((46f * checkScale).dp)
                            .clip(CircleShape)
                            .background(Color(0xFF16A34A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(AppIcons.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Text(s.saveStatusSaved, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF16A34A))
                } else {
                    Text(s.savingProgressTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }

                LinearProgressIndicator(
                    progress = { pct / 100f },
                    color = if (done) Color(0xFF16A34A) else slateTheme.accent,
                    trackColor = slateTheme.solidSurface2,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )

                Text(
                    "$pct%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (done) Color(0xFF16A34A) else slateTheme.accent
                )
            }
        }
    }
}

