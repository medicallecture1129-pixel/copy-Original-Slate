package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.AudioNoteEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.FlashcardEntity
import com.example.data.local.entity.VersionSnapshotEntity
import com.example.viewmodel.MainViewModel
import com.example.model.AnnotationType
import com.example.model.PageAnnotation
import com.example.model.PdfFormField
import com.example.model.PdfTocEntry
import com.example.pdf.AiStudyTask
import com.example.pdf.AiUiState
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.SlateToggleChip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudySummaryDialog(
    annotations: List<PageAnnotation>,
    flashcards: List<FlashcardEntity> = emptyList(),
    isFullscreen: Boolean = false,
    onJumpToPage: (Int) -> Unit,
    onCreateFlashcard: (question: String, answer: String) -> Unit,
    onExportSummaryText: (String) -> Unit,
    onExportMarkdown: ((List<PageAnnotation>) -> Unit)? = null,
    onExportStudySheetPdf: ((List<PageAnnotation>) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val highlightsAndComments = remember(annotations) {
        annotations.filter {
            it.type == AnnotationType.HIGHLIGHTER ||
                it.type == AnnotationType.STICKY_NOTE ||
                it.type == AnnotationType.TEXT_BOX
        }
    }
    var filterColor by remember { mutableStateOf<Int?>(null) }
    val filtered = remember(highlightsAndComments, filterColor) {
        if (filterColor == null) highlightsAndComments else highlightsAndComments.filter { it.colorArgb == filterColor }
    }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text("${s.studySummary} (${filtered.size})")
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(370.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val uniqueColors = highlightsAndComments.map { it.colorArgb }.distinct()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SlateToggleChip(checked = filterColor == null, onClick = { filterColor = null }, label = "All")
                    uniqueColors.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .clickable { filterColor = if (filterColor == argb) null else argb }
                        )
                    }
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { ann ->
                        Card(
                            onClick = { onJumpToPage(ann.pageIndex); onDismiss() },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(ann.colorArgb)))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Page ${ann.pageIndex + 1} • ${ann.type.name}", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        ann.text.ifBlank { "Highlighted region (${ann.points.size} pts)" },
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2
                                    )
                                }
                                if (ann.text.isNotBlank()) {
                                    TextButton(onClick = { onCreateFlashcard("Page ${ann.pageIndex + 1} Note", ann.text) }) {
                                        Text("+Card", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
                if (onExportMarkdown != null || onExportStudySheetPdf != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onExportMarkdown != null) {
                            OutlinedButton(
                                onClick = { onExportMarkdown(filtered) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(s.exportMarkdownLabel, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (onExportStudySheetPdf != null) {
                            Button(
                                onClick = { onExportStudySheetPdf(filtered) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(s.exportStudySheetPdfLabel, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val summaryTxt = filtered.joinToString("\n") {
                    "Page ${it.pageIndex + 1} [${it.type.name}]: ${it.text.ifBlank { "Highlight" }}"
                }
                onExportSummaryText(summaryTxt)
            }) { Text("Share TXT") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun AiAssistantDialog(
    aiState: AiUiState,
    hasConsent: Boolean,
    isOnline: Boolean,
    isFullscreen: Boolean = false,
    onGrantConsent: () -> Unit,
    onRunTask: (AiStudyTask) -> Unit,
    onInsertAsNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(AppIcons.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(s.aiAssistant)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasConsent) {
                    Text(s.aiConsentTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Button(onClick = onGrantConsent, modifier = Modifier.fillMaxWidth()) {
                        Text(s.aiAllowAndSend)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val outline = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                        OutlinedButton(onClick = { onRunTask(AiStudyTask.SUMMARIZE) }, border = outline, modifier = Modifier.fillMaxWidth()) { Text(s.aiSummarize) }
                        OutlinedButton(onClick = { onRunTask(AiStudyTask.TRANSLATE_BN_EN) }, border = outline, modifier = Modifier.fillMaxWidth()) { Text(s.aiTranslateBnEn) }
                        OutlinedButton(onClick = { onRunTask(AiStudyTask.EXPLAIN_SIMPLE) }, border = outline, modifier = Modifier.fillMaxWidth()) { Text(s.aiExplainSimple) }
                        OutlinedButton(onClick = { onRunTask(AiStudyTask.GENERATE_MCQ) }, border = outline, modifier = Modifier.fillMaxWidth()) { Text(s.aiGenerateMcq) }
                    }
                    when (aiState) {
                        AiUiState.Idle -> Unit
                        AiUiState.Loading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        is AiUiState.Streaming -> Text(aiState.text, style = MaterialTheme.typography.bodySmall)
                        is AiUiState.Success -> {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                                Text(aiState.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                            }
                            Button(onClick = { onInsertAsNote(aiState.text); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Add to Page as Note")
                            }
                        }
                        is AiUiState.Error -> Text(aiState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun BookmarksAndTocDialog(
    toc: List<PdfTocEntry>,
    bookmarks: List<BookmarkEntity>,
    currentPage: Int,
    isFullscreen: Boolean = false,
    onJumpToPage: (Int) -> Unit,
    onAddBookmark: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var newTitle by remember { mutableStateOf("Page ${currentPage + 1}") }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text(s.bookmarksAndToc)
        },
        text = {
            Column(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Bookmark") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onAddBookmark(newTitle) }) { Text("+") }
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (bookmarks.isNotEmpty()) {
                        item { Text("Bookmarks", style = MaterialTheme.typography.labelMedium) }
                        items(bookmarks, key = { it.id }) { bm ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(bm.pageIndex); onDismiss() }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(AppIcons.Bookmark, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${bm.title} (p.${bm.pageIndex + 1})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    if (toc.isNotEmpty()) {
                        item { HorizontalDivider(); Text("Table of Contents", style = MaterialTheme.typography.labelMedium) }
                        items(toc) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onJumpToPage(entry.pageIndex); onDismiss() }
                                    .padding(start = (entry.level * 12).dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Text("${entry.title} — p.${entry.pageIndex + 1}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun AudioNotesDialog(
    audioNotes: List<AudioNoteEntity>,
    isRecording: Boolean,
    playingId: String?,
    isFullscreen: Boolean = false,
    onToggleRecord: () -> Unit,
    onPlayOrStop: (AudioNoteEntity) -> Unit,
    onDelete: (AudioNoteEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text(s.audioNotes)
        },
        text = {
            Column(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onToggleRecord, modifier = Modifier.fillMaxWidth()) {
                    Icon(if (isRecording) AppIcons.Stop else AppIcons.Mic, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isRecording) "Stop Recording" else "Record Voice Note on Page")
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(audioNotes, key = { it.id }) { note ->
                        Card {
                            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onPlayOrStop(note) }) {
                                    Icon(if (playingId == note.id) AppIcons.Stop else AppIcons.PlayArrow, null)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.title, style = MaterialTheme.typography.bodyMedium)
                                    Text("Page ${note.pageIndex + 1} • ${note.durationMs / 1000}s", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { onDelete(note) }) {
                                    Icon(Icons.Default.Delete, null)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun VersionHistoryDialog(
    versions: List<VersionSnapshotEntity>,
    onRestore: (VersionSnapshotEntity) -> Unit,
    isFullscreen: Boolean = false,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()) }
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text(s.versionHistory)
        },
        text = {
            LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(versions, key = { it.id }) { v ->
                    Card {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fmt.format(Date(v.createdAt)), style = MaterialTheme.typography.bodyMedium)
                                Text("${v.pageCount} pages • ${v.sizeBytes / 1024} KB • ${v.label}", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onRestore(v); onDismiss() }) {
                                Icon(AppIcons.Restore, contentDescription = s.restore)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun PagePropertiesDialog(
    isFullscreen: Boolean = false,
    onApplyCrop: (Float) -> Unit,
    onApplyDecorations: (addPageNumbers: Boolean, header: String, footer: String, watermark: String, bgArgb: Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var cropPercent by remember { mutableFloatStateOf(0f) }
    var addPageNums by remember { mutableStateOf(false) }
    var header by remember { mutableStateOf("") }
    var footer by remember { mutableStateOf("") }
    var watermark by remember { mutableStateOf("") }
    var bgArgb by remember { mutableStateOf<Int?>(null) }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text(s.pageProperties)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Crop Margin (${(cropPercent * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                CropMarginPreviewBox(marginPercent = cropPercent)
                Slider(value = cropPercent, onValueChange = { cropPercent = it }, valueRange = 0f..0.22f)
                if (cropPercent > 0.01f) {
                    OutlinedButton(
                        onClick = { onApplyCrop(cropPercent); onDismiss() },
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Apply Crop Now")
                    }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = addPageNums, onCheckedChange = { addPageNums = it })
                    Text("Page Numbers (1 / N)")
                }
                OutlinedTextField(value = header, onValueChange = { header = it }, label = { Text("Header") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Footer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = watermark, onValueChange = { watermark = it }, label = { Text("Watermark") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Paper Tint", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        null to "Plain",
                        0xFFFEF9C3.toInt() to "Cream",
                        0xFFE0F2FE.toInt() to "Sky",
                        0xFFDCFCE7.toInt() to "Mint"
                    ).forEach { (col, lbl) ->
                        PaperTintMiniCard(
                            tintArgb = col,
                            label = lbl,
                            selected = bgArgb == col,
                            onClick = { bgArgb = col },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onApplyDecorations(addPageNums, header, footer, watermark, bgArgb)
                onDismiss()
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun FormFieldsDialog(
    fields: List<PdfFormField>,
    isFullscreen: Boolean = false,
    onSaveFields: (List<PdfFormField>) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var editable by remember(fields) { mutableStateOf(fields) }
    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text("PDF Form Filling")
        },
        text = {
            if (editable.isEmpty()) {
                Text("No interactive AcroForm fields detected in this PDF.")
            } else {
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(editable.size) { idx ->
                        val f = editable[idx]
                        when (f.fieldType) {
                            "TEXT" -> OutlinedTextField(
                                value = f.value,
                                onValueChange = { newVal ->
                                    editable = editable.toMutableList().also { it[idx] = f.copy(value = newVal) }
                                },
                                label = { Text("${f.fieldName} (p.${f.pageIndex + 1})") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            "CHECKBOX" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = f.isChecked,
                                    onCheckedChange = { c -> editable = editable.toMutableList().also { it[idx] = f.copy(isChecked = c) } }
                                )
                                Text("${f.fieldName} (p.${f.pageIndex + 1})")
                            }
                            else -> Column {
                                Text("${f.fieldName} (p.${f.pageIndex + 1})", style = MaterialTheme.typography.labelMedium)
                                f.options.forEach { opt ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(
                                            selected = f.value == opt,
                                            onClick = { editable = editable.toMutableList().also { it[idx] = f.copy(value = opt) } }
                                        )
                                        Text(opt)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (editable.isNotEmpty()) {
                Button(onClick = { onSaveFields(editable); onDismiss() }) { Text(s.save) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun InlineFormFieldEditorDialog(
    field: PdfFormField,
    isFullscreen: Boolean = false,
    onSaveField: (PdfFormField) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var textValue by remember(field) { mutableStateOf(field.value) }
    var checkedValue by remember(field) { mutableStateOf(field.isChecked) }

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Text(field.fieldName.ifBlank { s.pdfFormFillLabel }, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Page ${field.pageIndex + 1} • ${field.fieldType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when (field.fieldType) {
                    "CHECKBOX" -> Row(
                        modifier = Modifier.fillMaxWidth().clickable { checkedValue = !checkedValue },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checkedValue, onCheckedChange = { checkedValue = it })
                        Spacer(Modifier.width(8.dp))
                        Text(field.fieldName)
                    }
                    "RADIO", "CHOICE" -> {
                        if (field.options.isEmpty()) {
                            OutlinedTextField(
                                value = textValue,
                                onValueChange = { textValue = it },
                                label = { Text("Value") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LazyColumn(modifier = Modifier.height(200.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(field.options) { opt ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { textValue = opt }.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = textValue == opt, onClick = { textValue = opt })
                                        Spacer(Modifier.width(6.dp))
                                        Text(opt, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                    else -> OutlinedTextField(
                        value = textValue,
                        onValueChange = { textValue = it },
                        label = { Text(field.fieldName) },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val updated = when (field.fieldType) {
                    "CHECKBOX" -> field.copy(isChecked = checkedValue)
                    else -> field.copy(value = textValue)
                }
                onSaveField(updated)
                onDismiss()
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun FlashcardsSm2DeckDialog(
    flashcards: List<FlashcardEntity>,
    currentPageIndex: Int,
    isFullscreen: Boolean = false,
    onReviewSm2: (FlashcardEntity, quality: Int) -> Unit,
    onAddCard: (question: String, answer: String) -> Unit,
    onDeleteCard: (String) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val nowMs = remember(flashcards) { System.currentTimeMillis() }
    val dueCards = remember(flashcards, nowMs) {
        flashcards.filter { it.nextReviewAt <= nowMs }.sortedBy { it.nextReviewAt }
    }
    var showAllCards by remember { mutableStateOf(false) }
    val activeQueue = if (showAllCards || dueCards.isEmpty()) flashcards else dueCards
    var cardIndex by remember(activeQueue.size, showAllCards) { mutableIntStateOf(0) }
    var isFlipped by remember(cardIndex, activeQueue.size) { mutableStateOf(false) }
    var showCreateForm by remember { mutableStateOf(false) }
    var newQuestion by remember { mutableStateOf("") }
    var newAnswer by remember { mutableStateOf("") }

    val safeIndex = if (activeQueue.isEmpty()) 0 else cardIndex.coerceIn(0, activeQueue.lastIndex)
    val currentCard = activeQueue.getOrNull(safeIndex)

    SlateAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = !isFullscreen),
        title = {
            EnforceImmersiveStickyIfFullscreen(isFullscreen)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.flashcardsReviewTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { showCreateForm = !showCreateForm }) {
                    Text("+ ${s.createFlashcardLabel}", style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(380.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        s.dueCardsCount(dueCards.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SlateToggleChip(checked = !showAllCards, onClick = { showAllCards = false }, label = "Due (${dueCards.size})")
                        SlateToggleChip(checked = showAllCards, onClick = { showAllCards = true }, label = "All (${flashcards.size})")
                    }
                }

                if (showCreateForm) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = newQuestion,
                                onValueChange = { newQuestion = it },
                                label = { Text("Question (p.${currentPageIndex + 1})") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newAnswer,
                                onValueChange = { newAnswer = it },
                                label = { Text("Answer") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { showCreateForm = false }) { Text(s.cancel) }
                                Button(
                                    onClick = {
                                        if (newQuestion.isNotBlank() && newAnswer.isNotBlank()) {
                                            onAddCard(newQuestion.trim(), newAnswer.trim())
                                            newQuestion = ""
                                            newAnswer = ""
                                            showCreateForm = false
                                        }
                                    },
                                    enabled = newQuestion.isNotBlank() && newAnswer.isNotBlank()
                                ) { Text(s.save) }
                            }
                        }
                    }
                }

                if (currentCard == null) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            if (flashcards.isEmpty()) "No flashcards yet. Create one or add from Study Summary!"
                            else "All due flashcards reviewed! Toggle 'All' to practice early.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Surface(
                        onClick = { isFlipped = !isFlipped },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isFlipped) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${safeIndex + 1}/${activeQueue.size} • p.${currentCard.pageIndex + 1} • EF ${"%.1f".format(Locale.US, currentCard.easeFactor)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    TextButton(onClick = { onJumpToPage(currentCard.pageIndex); onDismiss() }) {
                                        Text("Go p.${currentCard.pageIndex + 1}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = { onDeleteCard(currentCard.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = s.delete, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (isFlipped) currentCard.answer else currentCard.question,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isFlipped) FontWeight.Normal else FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (isFlipped) "Answer" else s.flipCard,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (isFlipped) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple(1, s.sm2Again, Color(0xFFDC2626)),
                                Triple(2, s.sm2Hard, Color(0xFFD97706)),
                                Triple(4, s.sm2Good, Color(0xFF2563EB)),
                                Triple(5, s.sm2Easy, Color(0xFF16A34A))
                            ).forEach { (qVal, label, btnCol) ->
                                val preview = MainViewModel.previewSm2IntervalLabel(currentCard, qVal)
                                Button(
                                    onClick = {
                                        onReviewSm2(currentCard, qVal)
                                        isFlipped = false
                                        cardIndex = if (safeIndex + 1 < activeQueue.size) safeIndex + 1 else 0
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = btnCol),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        Text(preview, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                    }
                                }
                            }
                        }
                    } else {
                        Button(onClick = { isFlipped = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(s.flipCard)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}
