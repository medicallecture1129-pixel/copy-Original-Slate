package com.example.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.example.data.local.NotePdfRepository
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.FolderEntity
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.PdfRenderCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

data class WorkspaceSyncSummary(
    val addedCount: Int = 0,
    val updatedCount: Int = 0,
    val renamedCount: Int = 0,
    val deletedCount: Int = 0,
    val error: String? = null
)

/**
 * §7 On-Device Workspace Folder Sync (SAF ACTION_OPEN_DOCUMENT_TREE).
 * Keeps Room workspace folders and PDFs synchronized with a user-chosen phone storage folder
 * on app launch and ON_RESUME, while mirroring local create/save/rename/delete actions back to SAF.
 */
object WorkspaceSyncManager {

    fun takePersistableTreePermission(context: Context, treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }
    }

    fun hasValidTreePermission(context: Context, treeUriString: String?): Boolean {
        if (treeUriString.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return false
        val hasPerm = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isReadPermission
        }
        if (!hasPerm) return false
        val root = DocumentFile.fromTreeUri(context, uri) ?: return false
        return root.exists() && root.canRead()
    }

    suspend fun syncWorkspace(
        context: Context,
        treeUriString: String,
        repository: NotePdfRepository,
        renderCache: PdfRenderCache
    ): WorkspaceSyncSummary = withContext(Dispatchers.IO) {
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull()
            ?: return@withContext WorkspaceSyncSummary(error = "Invalid workspace URI")
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
        if (rootDoc == null || !rootDoc.exists() || !rootDoc.canRead()) {
            return@withContext WorkspaceSyncSummary(error = "Workspace folder inaccessible")
        }

        var added = 0
        var updated = 0
        var renamed = 0
        var deleted = 0

        val existingSafDocs = repository.getAllSafLinkedDocuments().associateBy { it.safDocumentUri }.toMutableMap()
        val seenSafUris = mutableSetOf<String>()

        suspend fun scanDirectory(dirDoc: DocumentFile, parentFolderId: String?) {
            val children = dirDoc.listFiles()
            for (child in children) {
                if (child.isDirectory) {
                    val dirName = child.name ?: continue
                    if (dirName.startsWith(".")) continue
                    val dirUriStr = child.uri.toString()
                    var folder = repository.getFolderBySafTreeUri(dirUriStr)
                    if (folder == null) {
                        val siblings = repository.getAllFoldersSnapshot()
                            .firstOrNull { it.parentId == parentFolderId && it.name.equals(dirName, ignoreCase = true) }
                        if (siblings != null) {
                            folder = siblings.copy(safTreeUri = dirUriStr)
                            repository.updateFolder(folder)
                        } else {
                            folder = FolderEntity(
                                id = UUID.randomUUID().toString(),
                                name = dirName,
                                parentId = parentFolderId,
                                safTreeUri = dirUriStr
                            )
                            repository.insertOrUpdateFolder(folder)
                        }
                    } else if (folder.name != dirName || folder.parentId != parentFolderId) {
                        folder = folder.copy(name = dirName, parentId = parentFolderId, updatedAt = System.currentTimeMillis())
                        repository.updateFolder(folder)
                    }
                    scanDirectory(child, folder.id)
                } else if (child.isFile) {
                    val fileName = child.name ?: continue
                    val mime = child.type ?: ""
                    val isPdf = fileName.endsWith(".pdf", ignoreCase = true) || mime.equals("application/pdf", ignoreCase = true)
                    if (!isPdf) continue

                    val safUriStr = child.uri.toString()
                    seenSafUris.add(safUriStr)
                    val lastMod = child.lastModified()
                    val matched = existingSafDocs[safUriStr]

                    if (matched != null) {
                        val localFile = File(matched.filePath)
                        var currentDoc = matched
                        if (currentDoc.name != fileName || currentDoc.folderId != parentFolderId) {
                            currentDoc = currentDoc.copy(
                                name = fileName,
                                folderId = parentFolderId,
                                updatedAt = System.currentTimeMillis()
                            )
                            repository.updateDocument(currentDoc)
                            renamed++
                        }
                        if (!localFile.exists() || (lastMod > 0L && lastMod > (currentDoc.safLastModified ?: 0L))) {
                            val tmp = File(context.cacheDir, "saf_pull_${UUID.randomUUID()}.pdf")
                            val copied = copyUriToFile(context, child.uri, tmp)
                            if (copied && tmp.length() > 0L) {
                                val remoteHash = PdfDocumentEngine.sha256Hex(tmp)
                                val hasLocalDraft = repository.draftFileFor(currentDoc.id).exists()
                                if (!hasLocalDraft && remoteHash != currentDoc.lastSavedHash) {
                                    tmp.copyTo(localFile, overwrite = true)
                                    renderCache.invalidateFile(localFile.absolutePath)
                                    val pages = PdfDocumentEngine.getPageCount(localFile)
                                    val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                                        context, localFile, renderCache, emptyList(),
                                        File(repository.thumbsDir, "${currentDoc.id}.png")
                                    ) ?: currentDoc.thumbPath
                                    repository.updateDocument(
                                        currentDoc.copy(
                                            pageCount = pages,
                                            sizeBytes = localFile.length(),
                                            thumbPath = thumbPath,
                                            safLastModified = lastMod,
                                            lastSavedHash = remoteHash,
                                            updatedAt = System.currentTimeMillis()
                                        )
                                    )
                                    updated++
                                } else {
                                    repository.updateDocument(currentDoc.copy(safLastModified = lastMod))
                                }
                            }
                            tmp.delete()
                        }
                    } else {
                        // Also check by name+folder to avoid duplicates on first link
                        val siblingNames = repository.getActiveDocsInFolderSnapshot(parentFolderId)
                        val existingByName = siblingNames.firstOrNull {
                            it.safDocumentUri == null && it.name.equals(fileName, ignoreCase = true)
                        }
                        val id = existingByName?.id ?: UUID.randomUUID().toString()
                        val localFile = if (existingByName != null) File(existingByName.filePath) else File(repository.documentsDir, "$id.pdf")

                        if (existingByName != null && localFile.exists()) {
                            // Link existing doc cleanly without overwriting newer local edits
                            val hash = PdfDocumentEngine.sha256Hex(localFile)
                            repository.updateDocument(
                                existingByName.copy(
                                    safDocumentUri = safUriStr,
                                    safLastModified = lastMod,
                                    lastSavedHash = existingByName.lastSavedHash ?: hash,
                                    canWriteBack = child.canWrite()
                                )
                            )
                        } else {
                            val copied = copyUriToFile(context, child.uri, localFile)
                            if (copied && localFile.length() > 0L) {
                                val hash = PdfDocumentEngine.sha256Hex(localFile)
                                val pageCount = PdfDocumentEngine.getPageCount(localFile)
                                val embeddedAnns = PdfDocumentEngine.extractEmbeddedAnnotations(localFile)
                                val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                                    context, localFile, renderCache, embeddedAnns,
                                    File(repository.thumbsDir, "$id.png")
                                )
                                val docEntity = DocumentEntity(
                                    id = id,
                                    name = fileName,
                                    folderId = parentFolderId,
                                    filePath = localFile.absolutePath,
                                    originUri = null,
                                    sourceKey = "saf:$safUriStr",
                                    thumbPath = thumbPath,
                                    pageCount = pageCount,
                                    sizeBytes = localFile.length(),
                                    originType = DocumentOrigin.WORKSPACE.name,
                                    canWriteBack = child.canWrite(),
                                    lastSavedAt = lastMod.takeIf { it > 0L },
                                    lastSavedHash = hash,
                                    safDocumentUri = safUriStr,
                                    safLastModified = lastMod
                                )
                                repository.insertDocument(docEntity)
                                if (embeddedAnns.isNotEmpty()) {
                                    repository.savePageAnnotations(id, embeddedAnns)
                                }
                                added++
                            } else {
                                localFile.delete()
                            }
                        }
                    }
                }
            }
        }

        scanDirectory(rootDoc, parentFolderId = null)

        // Files deleted externally from linked SAF folder -> soft-delete in Room
        existingSafDocs.forEach { (safUri, doc) ->
            if (safUri != null && safUri !in seenSafUris && !repository.draftFileFor(doc.id).exists()) {
                repository.softDeleteDocument(doc.id)
                deleted++
            }
        }

        WorkspaceSyncSummary(added, updated, renamed, deleted)
    }

    suspend fun mirrorDocumentToWorkspaceTree(
        context: Context,
        treeUriString: String?,
        doc: DocumentEntity,
        repository: NotePdfRepository
    ): DocumentEntity = withContext(Dispatchers.IO) {
        if (treeUriString.isNullOrBlank()) return@withContext doc
        val localFile = File(doc.filePath)
        if (!localFile.exists()) return@withContext doc

        // Already linked? Overwrite existing SAF file in place
        if (!doc.safDocumentUri.isNullOrBlank()) {
            val safUri = runCatching { Uri.parse(doc.safDocumentUri) }.getOrNull()
            if (safUri != null) {
                val ok = writeFileToSafUri(context, safUri, localFile)
                if (ok) {
                    val lastMod = DocumentFile.fromSingleUri(context, safUri)?.lastModified() ?: System.currentTimeMillis()
                    val updated = doc.copy(safLastModified = lastMod)
                    repository.updateDocument(updated)
                    return@withContext updated
                }
            }
        }

        val rootUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return@withContext doc
        val rootDir = DocumentFile.fromTreeUri(context, rootUri) ?: return@withContext doc
        if (!rootDir.canWrite()) return@withContext doc

        val targetDir = resolveTargetSafDirectory(rootDir, doc.folderId, repository)
        val existingNames = targetDir.listFiles().mapNotNull { it.name }.toSet()
        val safeName = PdfDocumentEngine.resolveNonCollidingName(doc.name, existingNames)
        val created = targetDir.createFile("application/pdf", safeName) ?: return@withContext doc
        val copied = writeFileToSafUri(context, created.uri, localFile)
        if (!copied) {
            runCatching { created.delete() }
            return@withContext doc
        }
        val hash = PdfDocumentEngine.sha256Hex(localFile)
        val updated = doc.copy(
            name = created.name ?: safeName,
            safDocumentUri = created.uri.toString(),
            safLastModified = created.lastModified(),
            lastSavedHash = doc.lastSavedHash ?: hash,
            sourceKey = doc.sourceKey ?: "saf:${created.uri}"
        )
        repository.updateDocument(updated)
        updated
    }

    suspend fun mirrorFolderToWorkspaceTree(
        context: Context,
        treeUriString: String?,
        folder: FolderEntity,
        repository: NotePdfRepository
    ) = withContext(Dispatchers.IO) {
        if (treeUriString.isNullOrBlank()) return@withContext
        val rootUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return@withContext
        val rootDir = DocumentFile.fromTreeUri(context, rootUri) ?: return@withContext
        if (!rootDir.canWrite()) return@withContext

        val parentDir = resolveTargetSafDirectory(rootDir, folder.parentId, repository)
        val existing = parentDir.listFiles().firstOrNull { it.isDirectory && it.name.equals(folder.name, ignoreCase = true) }
        val target = existing ?: parentDir.createDirectory(folder.name) ?: return@withContext
        repository.updateFolder(folder.copy(safTreeUri = target.uri.toString()))
    }

    suspend fun renameSafDocument(context: Context, doc: DocumentEntity, newName: String) = withContext(Dispatchers.IO) {
        val safUriStr = doc.safDocumentUri ?: return@withContext
        runCatching {
            val uri = Uri.parse(safUriStr)
            DocumentsContract.renameDocument(context.contentResolver, uri, newName)
        }
    }

    suspend fun deleteSafDocument(context: Context, doc: DocumentEntity) = withContext(Dispatchers.IO) {
        val safUriStr = doc.safDocumentUri ?: return@withContext
        runCatching {
            DocumentFile.fromSingleUri(context, Uri.parse(safUriStr))?.delete()
        }
    }

    private suspend fun resolveTargetSafDirectory(
        rootDir: DocumentFile,
        folderId: String?,
        repository: NotePdfRepository
    ): DocumentFile {
        if (folderId == null) return rootDir
        val chain = mutableListOf<FolderEntity>()
        var cursor: String? = folderId
        var guard = 0
        while (cursor != null && guard < 16) {
            val f = repository.getFolderById(cursor) ?: break
            chain.add(f)
            cursor = f.parentId
            guard++
        }
        var current = rootDir
        for (folder in chain.reversed()) {
            val existing = current.listFiles().firstOrNull {
                it.isDirectory && (it.uri.toString() == folder.safTreeUri || it.name.equals(folder.name, ignoreCase = true))
            }
            current = existing ?: current.createDirectory(folder.name) ?: current
        }
        return current
    }

    private fun copyUriToFile(context: Context, uri: Uri, dest: File): Boolean {
        return runCatching {
            dest.parentFile?.mkdirs()
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    private fun writeFileToSafUri(context: Context, uri: Uri, src: File): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                FileInputStream(src).use { inp -> inp.copyTo(out) }
                out.flush()
                true
            } ?: context.contentResolver.openOutputStream(uri, "w")?.use { out ->
                FileInputStream(src).use { inp -> inp.copyTo(out) }
                out.flush()
                true
            } ?: false
        }.getOrDefault(false)
    }
}
