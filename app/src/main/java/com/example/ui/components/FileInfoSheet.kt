package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.toBanglaDigits
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.TrackedFileEntity
import com.example.pdf.RealPathResolver
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalSlateTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BadgeEmerald = Color(0xFF10B981)
private val BadgeAmber = Color(0xFFF59E0B)
private val BadgeRed = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileInfoBottomSheet(
    doc: DocumentEntity,
    trackedInfo: TrackedFileEntity?,
    allFolders: List<FolderEntity>,
    workspaceTreeUri: String?,
    appLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onOpenInAppFolder: ((String?) -> Unit)? = null,
    onShowMessage: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val slateTheme = LocalSlateTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val folderChainNames = remember(doc.folderId, allFolders) {
        val byId = allFolders.associateBy { it.id }
        val list = mutableListOf<String>()
        var cur = doc.folderId
        var guard = 0
        while (cur != null && guard < 16) {
            val found = byId[cur] ?: break
            list.add(0, found.name)
            cur = found.parentId
            guard++
        }
        list
    }

    val syncRootReal = remember(workspaceTreeUri) {
        RealPathResolver.resolveTreeRealPath(context, workspaceTreeUri)
    }
    val syncRootDisplay = remember(syncRootReal, workspaceTreeUri) {
        when {
            !syncRootReal.isNullOrBlank() -> RealPathResolver.formatRealPathToReadable(syncRootReal)
            !workspaceTreeUri.isNullOrBlank() -> {
                val seg = Uri.parse(workspaceTreeUri).lastPathSegment?.substringAfter(':').orEmpty()
                if (seg.isNotBlank()) "Internal Storage / $seg" else "Sync Folder"
            }
            else -> null
        }
    }

    val effectiveRealPath = trackedInfo?.realPath ?: doc.resolvedPath
    val isMissing = trackedInfo?.isMissing ?: (
        !File(doc.filePath).exists() ||
            (doc.originType == DocumentOrigin.OPEN_WITH.name &&
                !effectiveRealPath.isNullOrBlank() &&
                !File(effectiveRealPath).exists())
        )
    val isExternal = doc.originType == DocumentOrigin.OPEN_WITH.name
    val displayPath = remember(effectiveRealPath, doc.originUri, syncRootDisplay, folderChainNames, doc.name) {
        RealPathResolver.formatDisplayPath(
            context = context,
            resolvedPath = effectiveRealPath,
            originUri = doc.originUri,
            syncRootDisplayPath = syncRootDisplay,
            folderChainNames = folderChainNames,
            docName = doc.name
        )
    }

    val typeLabel = remember(doc.mimeType, doc.name) {
        when {
            doc.mimeType.equals("application/pdf", ignoreCase = true) || doc.name.endsWith(".pdf", true) ->
                "PDF (Editable Vector Layer)"
            doc.mimeType.startsWith("image/", ignoreCase = true) ->
                "Image (${doc.mimeType.substringAfter('/').uppercase(Locale.US)})"
            else -> doc.mimeType
        }
    }

    val sizeLabel = remember(doc.sizeBytes, doc.pageCount, appLanguage) {
        val sz = when {
            doc.sizeBytes < 1024L -> "${doc.sizeBytes} B"
            doc.sizeBytes < 1024L * 1024L -> "${doc.sizeBytes / 1024L} KB"
            else -> String.format(Locale.US, "%.1f MB", doc.sizeBytes / (1024.0 * 1024.0))
        }
        val pages = s.pagesCount(doc.pageCount)
        if (appLanguage == AppLanguage.BANGLA) "${toBanglaDigits(sz)} • $pages" else "$sz • $pages"
    }

    val dateLabel = remember(doc.updatedAt, trackedInfo?.diskLastModified) {
        val ts = maxOf(doc.updatedAt, trackedInfo?.diskLastModified ?: 0L)
        SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(ts))
    }

    val syncEngineLabel = remember(trackedInfo, isExternal, syncRootReal, doc.safDocumentUri) {
        trackedInfo?.syncEngine ?: when {
            isExternal && !effectiveRealPath.isNullOrBlank() -> "Direct File API"
            isExternal -> "Open With (SAF Stream)"
            !doc.safDocumentUri.isNullOrBlank() && !syncRootReal.isNullOrBlank() -> "FileObserver (Real-Time)"
            !doc.safDocumentUri.isNullOrBlank() -> "SAF Tree"
            else -> "App Storage"
        }
    }

    val statusText = when {
        isMissing -> s.missingFileTag
        isExternal -> s.badgeExternal
        else -> s.badgeSynced
    }
    val statusColor = when {
        isMissing -> BadgeRed
        isExternal -> BadgeAmber
        else -> BadgeEmerald
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = slateTheme.solidSurface,
        contentColor = slateTheme.text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${s.fileInfoMenu} — ${doc.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = slateTheme.border)

            FileInfoKvRow(label = s.fileInfoTypeLabel, value = typeLabel, textColor = slateTheme.text, muted = slateTheme.muted)
            FileInfoKvRow(label = s.fileInfoSizePagesLabel, value = sizeLabel, textColor = slateTheme.text, muted = slateTheme.muted)
            FileInfoKvRow(label = s.fileInfoLastEditedLabel, value = dateLabel, textColor = slateTheme.text, muted = slateTheme.muted)
            FileInfoKvRow(label = s.fileInfoSyncEngineLabel, value = syncEngineLabel, textColor = slateTheme.text, muted = slateTheme.muted)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(slateTheme.surface2)
                    .border(1.dp, slateTheme.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = displayPath,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    ),
                    color = slateTheme.accent
                )
            }

            if (effectiveRealPath.isNullOrBlank() && isExternal) {
                Text(
                    text = s.fileInfoVirtualSourceNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = slateTheme.muted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isExternal && onOpenInAppFolder != null) {
                            onDismiss()
                            onOpenInAppFolder(doc.folderId)
                        } else {
                            val opened = openExternalFolderLocation(
                                context = context,
                                realPath = effectiveRealPath,
                                fallbackUriStr = doc.safDocumentUri ?: doc.originUri
                            )
                            if (!opened) {
                                onShowMessage(
                                    if (!effectiveRealPath.isNullOrBlank()) {
                                        File(effectiveRealPath).parent ?: displayPath
                                    } else {
                                        s.fileInfoLocationUnavailable
                                    }
                                )
                            } else {
                                onDismiss()
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(AppIcons.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.fileInfoOpenLocation, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clipValue = effectiveRealPath ?: displayPath
                        cm?.setPrimaryClip(ClipData.newPlainText("File Path", clipValue))
                        onShowMessage(s.fileInfoPathCopied)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = slateTheme.accent,
                        contentColor = slateTheme.accentFg
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.fileInfoCopyPath, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun FileInfoKvRow(
    label: String,
    value: String,
    textColor: Color,
    muted: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun openExternalFolderLocation(
    context: Context,
    realPath: String?,
    fallbackUriStr: String?
): Boolean {
    if (!realPath.isNullOrBlank()) {
        val parent = File(realPath).parentFile
        if (parent != null && parent.exists()) {
            // Try opening parent directory via DocumentsUI / File Manager
            val rootExt = android.os.Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
            val rel = parent.absolutePath.removePrefix(rootExt).trim('/')
            val docUri = DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                if (rel.isEmpty()) "primary:" else "primary:$rel"
            )
            val docIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (runCatching { context.startActivity(docIntent); true }.getOrDefault(false)) {
                return true
            }
            val fileUri = runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(realPath))
            }.getOrNull()
            if (fileUri != null) {
                val fallback = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(fileUri, "*/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                if (runCatching { context.startActivity(fallback); true }.getOrDefault(false)) {
                    return true
                }
            }
        }
    }
    if (!fallbackUriStr.isNullOrBlank()) {
        val uri = runCatching { Uri.parse(fallbackUriStr) }.getOrNull()
        if (uri != null && DocumentsContract.isDocumentUri(context, uri)) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                data = uri
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            return runCatching { context.startActivity(viewIntent); true }.getOrDefault(false)
        }
    }
    return false
}
