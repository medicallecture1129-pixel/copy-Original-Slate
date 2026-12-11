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
import com.example.pdf.RealPathResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
 * Two-way On-Device Workspace Folder Sync (SAF ACTION_OPEN_DOCUMENT_TREE).
 * Serialized via syncMutex to prevent duplicate imports/mirrors or stale deletes.
 */
object WorkspaceSyncManager {

    private val syncMutex = Mutex()

    private data class SafChildEntry(
        val uri: Uri,
        val name: String,
        val mimeType: String,
        val lastModified: Long,
        val isDirectory: Boolean,
        val canWrite: Boolean
    )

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
        syncMutex.withLock {
            syncWorkspaceLocked(context, treeUriString, repository, renderCache)
        }
    }

    private suspend fun syncWorkspaceLocked(
        context: Context,
        treeUriString: String,
        repository: NotePdfRepository,
        renderCache: PdfRenderCache
    ): WorkspaceSyncSummary {
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull()
            ?: return WorkspaceSyncSummary(error = "Invalid workspace URI")
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
        if (rootDoc == null || !rootDoc.exists() || !rootDoc.canRead()) {
            return WorkspaceSyncSummary(error = "Workspace folder inaccessible")
        }

        var added = 0
        var updated = 0
        var renamed = 0
        var deleted = 0

        val existingSafDocs = repository.getAllSafLinkedDocuments()
            .filter { it.originType != DocumentOrigin.OPEN_WITH.name }
            .associateBy { it.safDocumentUri }
            .toMutableMap()
        val existingSafFolders = repository.getAllFoldersSnapshot()
            .filter { !it.safTreeUri.isNullOrBlank() }
        val seenSafUris = mutableSetOf<String>()
        val seenSafFolderUris = mutableSetOf<String>()

        suspend fun scanDirectory(dirDoc: DocumentFile, parentFolderId: String?) {
            val children = querySafChildren(context, treeUri, dirDoc)
            for (child in children) {
                if (child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    val dirUriStr = child.uri.toString()
                    seenSafFolderUris.add(dirUriStr)
                    var folder = repository.getFolderBySafTreeUri(dirUriStr)
                    if (folder == null) {
                        val sibling = repository.getAllFoldersSnapshot()
                            .firstOrNull { it.parentId == parentFolderId && it.name.equals(child.name, ignoreCase = true) }
                        if (sibling != null) {
                            folder = sibling.copy(safTreeUri = dirUriStr)
                            repository.updateFolder(folder)
                        } else {
                            folder = FolderEntity(
                                id = UUID.randomUUID().toString(),
                                name = child.name,
                                parentId = parentFolderId,
                                safTreeUri = dirUriStr
                            )
                            repository.insertOrUpdateFolder(folder)
                        }
                    } else if (folder.name != child.name || folder.parentId != parentFolderId) {
                        folder = folder.copy(
                            name = child.name,
                            parentId = parentFolderId,
                            updatedAt = System.currentTimeMillis()
                        )
                        repository.updateFolder(folder)
                    }
                    val childDir = DocumentFile.fromTreeUri(context, child.uri)
                        ?: DocumentFile.fromSingleUri(context, child.uri)
                        ?: continue
                    scanDirectory(childDir, folder.id)
                } else {
                    val isPdf = child.name.endsWith(".pdf", ignoreCase = true) ||
                        child.mimeType.equals("application/pdf", ignoreCase = true)
                    if (!isPdf) continue

                    val safUriStr = child.uri.toString()
                    seenSafUris.add(safUriStr)
                    val lastMod = child.lastModified
                    val matched = existingSafDocs[safUriStr]

                    if (matched != null) {
                        val localFile = File(matched.filePath)
                        var currentDoc = matched
                        if (currentDoc.name != child.name || currentDoc.folderId != parentFolderId) {
                            currentDoc = currentDoc.copy(
                                name = child.name,
                                folderId = parentFolderId,
                                updatedAt = System.currentTimeMillis()
                            )
                            repository.updateDocument(currentDoc)
                            renamed++
                        }
                        if (!localFile.exists() || (lastMod > 0L && lastMod > (currentDoc.safLastModified ?: 0L))) {
                            val tmp = File(context.cacheDir, "saf_pull_${UUID.randomUUID()}.pdf")
                            val copied = copyUriToFile(context, child.uri, tmp)
                            val validPages = if (copied && tmp.length() > 0L) PdfDocumentEngine.getPageCount(tmp) else 0
                            if (validPages > 0) {
                                val remoteHash = PdfDocumentEngine.sha256Hex(tmp)
                                val hasLocalDraft = repository.draftFileFor(currentDoc.id).exists()
                                if (!hasLocalDraft && (!localFile.exists() || remoteHash != currentDoc.lastSavedHash)) {
                                    tmp.copyTo(localFile, overwrite = true)
                                    renderCache.invalidateFile(localFile.absolutePath)
                                    val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                                        context, localFile, renderCache, emptyList(),
                                        File(repository.thumbsDir, "${currentDoc.id}.png")
                                    ) ?: currentDoc.thumbPath
                                    repository.updateDocument(
                                        currentDoc.copy(
                                            pageCount = validPages,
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
                        } else if (localFile.exists() && child.canWrite && (currentDoc.lastSavedAt ?: 0L) > (currentDoc.safLastModified ?: 0L)) {
                            val pushed = writeFileToSafUri(context, child.uri, localFile)
                            if (pushed) {
                                val newSafMod = DocumentFile.fromSingleUri(context, child.uri)?.lastModified() ?: System.currentTimeMillis()
                                repository.updateDocument(
                                    currentDoc.copy(
                                        safLastModified = newSafMod,
                                        lastSavedHash = PdfDocumentEngine.sha256Hex(localFile)
                                    )
                                )
                                updated++
                            }
                        }
                    } else {
                        val siblingNames = repository.getActiveDocsInFolderSnapshot(parentFolderId)
                        val existingByName = siblingNames.firstOrNull {
                            it.safDocumentUri == null &&
                                it.originType != DocumentOrigin.OPEN_WITH.name &&
                                it.name.equals(child.name, ignoreCase = true)
                        }
                        val id = existingByName?.id ?: UUID.randomUUID().toString()
                        val localFile = if (existingByName != null) {
                            File(existingByName.filePath)
                        } else {
                            File(repository.documentsDir, "$id.pdf")
                        }

                        if (existingByName != null && localFile.exists()) {
                            val hash = PdfDocumentEngine.sha256Hex(localFile)
                            repository.updateDocument(
                                existingByName.copy(
                                    safDocumentUri = safUriStr,
                                    safLastModified = lastMod,
                                    lastSavedHash = existingByName.lastSavedHash ?: hash,
                                    canWriteBack = child.canWrite
                                )
                            )
                        } else {
                            val copied = copyUriToFile(context, child.uri, localFile)
                            val pageCount = if (copied && localFile.length() > 0L) {
                                PdfDocumentEngine.getPageCount(localFile)
                            } else {
                                0
                            }
                            if (pageCount > 0) {
                                val hash = PdfDocumentEngine.sha256Hex(localFile)
                                val embeddedAnns = PdfDocumentEngine.extractEmbeddedAnnotations(localFile)
                                val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                                    context, localFile, renderCache, embeddedAnns,
                                    File(repository.thumbsDir, "$id.png")
                                )
                                val resolvedDiskPath = RealPathResolver.resolveRealPath(context, child.uri)
                                val docEntity = DocumentEntity(
                                    id = id,
                                    name = child.name,
                                    folderId = parentFolderId,
                                    filePath = localFile.absolutePath,
                                    originUri = null,
                                    sourceKey = "saf:$safUriStr",
                                    resolvedPath = resolvedDiskPath,
                                    thumbPath = thumbPath,
                                    pageCount = pageCount,
                                    sizeBytes = localFile.length(),
                                    originType = DocumentOrigin.WORKSPACE.name,
                                    canWriteBack = child.canWrite,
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

        // Folders deleted externally from SAF -> clean up locally if no pending drafts exist inside
        val deletedFolderIds = mutableSetOf<String>()
        for (folder in existingSafFolders) {
            if (folder.id in deletedFolderIds) continue
            val safUri = folder.safTreeUri ?: continue
            if (safUri !in seenSafFolderUris) {
                val stillExists = runCatching {
                    DocumentFile.fromSingleUri(context, Uri.parse(safUri))?.exists() == true
                }.getOrDefault(false)
                if (!stillExists) {
                    val allFoldersNow = repository.getAllFoldersSnapshot()
                    val subtreeIds = collectSubtreeFolderIds(folder.id, allFoldersNow)
                    val hasAnyDraft = subtreeIds.any { fid ->
                        repository.getActiveDocsInFolderSnapshot(fid).any { repository.draftFileFor(it.id).exists() }
                    }
                    if (!hasAnyDraft && repository.getFolderById(folder.id) != null) {
                        val removedDocs = repository.deleteFolderRecursively(folder.id)
                        removedDocs.forEach { seenSafUris.add(it.safDocumentUri ?: "") }
                        deletedFolderIds.addAll(subtreeIds)
                        deleted += removedDocs.size
                    }
                }
            }
        }

        // Files deleted externally from linked SAF folder -> soft-delete in Room
        existingSafDocs.forEach { (safUri, doc) ->
            if (safUri != null && safUri !in seenSafUris && !repository.draftFileFor(doc.id).exists()) {
                val freshDoc = repository.getDocumentById(doc.id)
                if (freshDoc != null && freshDoc.deletedAt == null) {
                    repository.softDeleteDocument(freshDoc.id)
                    repository.clearDocumentSafLink(freshDoc.id)
                    deleted++
                }
            }
        }

        // Push unlinked local folders (parents-first) and unlinked local workspace PDFs to SAF
        if (rootDoc.canWrite()) {
            val allFolders = repository.getAllFoldersSnapshot()
            val byParent = allFolders.groupBy { it.parentId }
            val orderedFolders = mutableListOf<FolderEntity>()
            val visitedIds = mutableSetOf<String>()
            val queue = ArrayDeque<FolderEntity>()
            queue.addAll(byParent[null].orEmpty())
            while (queue.isNotEmpty()) {
                val f = queue.removeFirst()
                if (!visitedIds.add(f.id)) continue
                orderedFolders.add(f)
                queue.addAll(byParent[f.id].orEmpty())
            }
            allFolders.forEach { f -> if (visitedIds.add(f.id)) orderedFolders.add(f) }

            for (folder in orderedFolders) {
                if (folder.safTreeUri.isNullOrBlank()) {
                    mirrorFolderToWorkspaceTreeLocked(context, treeUriString, folder, repository)
                }
            }

            val unlinkedWorkspaceDocs = repository.getAllActiveDocsSnapshot().filter {
                it.safDocumentUri.isNullOrBlank() &&
                    it.originType != DocumentOrigin.OPEN_WITH.name &&
                    it.deletedAt == null
            }
            for (doc in unlinkedWorkspaceDocs) {
                if (File(doc.filePath).exists()) {
                    mirrorDocumentToWorkspaceTreeLocked(context, treeUriString, doc, repository)
                }
            }
        }

        repository.refreshAllTrackedFiles(treeUriString)
        return WorkspaceSyncSummary(added, updated, renamed, deleted)
    }

    suspend fun mirrorDocumentToWorkspaceTree(
        context: Context,
        treeUriString: String?,
        doc: DocumentEntity,
        repository: NotePdfRepository
    ): DocumentEntity = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            mirrorDocumentToWorkspaceTreeLocked(context, treeUriString, doc, repository)
        }
    }

    private suspend fun mirrorDocumentToWorkspaceTreeLocked(
        context: Context,
        treeUriString: String?,
        doc: DocumentEntity,
        repository: NotePdfRepository
    ): DocumentEntity {
        if (treeUriString.isNullOrBlank()) return doc
        if (doc.originType == DocumentOrigin.OPEN_WITH.name) return doc
        val localFile = File(doc.filePath)
        if (!localFile.exists()) return doc

        if (!doc.safDocumentUri.isNullOrBlank()) {
            val safUri = runCatching { Uri.parse(doc.safDocumentUri) }.getOrNull()
            if (safUri != null) {
                val ok = writeFileToSafUri(context, safUri, localFile)
                if (ok) {
                    val lastMod = DocumentFile.fromSingleUri(context, safUri)?.lastModified() ?: System.currentTimeMillis()
                    val updated = doc.copy(safLastModified = lastMod)
                    repository.updateDocument(updated)
                    return updated
                }
            }
        }

        val rootUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return doc
        val rootDir = DocumentFile.fromTreeUri(context, rootUri) ?: return doc
        if (!rootDir.canWrite()) return doc

        val targetDir = resolveTargetSafDirectory(rootDir, doc.folderId, repository)
        val existingNames = querySafChildren(context, rootUri, targetDir).map { it.name }.toSet()
        val safeName = PdfDocumentEngine.resolveNonCollidingName(doc.name, existingNames)
        val created = targetDir.createFile("application/pdf", safeName) ?: return doc
        val copied = writeFileToSafUri(context, created.uri, localFile)
        if (!copied) {
            runCatching { created.delete() }
            return doc
        }
        val hash = PdfDocumentEngine.sha256Hex(localFile)
        val resolvedDiskPath = doc.resolvedPath ?: RealPathResolver.resolveRealPath(context, created.uri)
        val updated = doc.copy(
            name = created.name ?: safeName,
            safDocumentUri = created.uri.toString(),
            safLastModified = created.lastModified(),
            resolvedPath = resolvedDiskPath,
            lastSavedHash = doc.lastSavedHash ?: hash,
            sourceKey = doc.sourceKey ?: "saf:${created.uri}"
        )
        repository.updateDocument(updated)
        return updated
    }

    suspend fun mirrorFolderToWorkspaceTree(
        context: Context,
        treeUriString: String?,
        folder: FolderEntity,
        repository: NotePdfRepository
    ): FolderEntity = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            mirrorFolderToWorkspaceTreeLocked(context, treeUriString, folder, repository)
        }
    }

    private suspend fun mirrorFolderToWorkspaceTreeLocked(
        context: Context,
        treeUriString: String?,
        folder: FolderEntity,
        repository: NotePdfRepository
    ): FolderEntity {
        if (treeUriString.isNullOrBlank()) return folder
        val rootUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return folder
        val rootDir = DocumentFile.fromTreeUri(context, rootUri) ?: return folder
        if (!rootDir.canWrite()) return folder

        val parentDir = resolveTargetSafDirectory(rootDir, folder.parentId, repository)
        val existing = parentDir.listFiles().firstOrNull {
            it.isDirectory && it.name.equals(folder.name, ignoreCase = true)
        }
        val target = existing ?: parentDir.createDirectory(folder.name) ?: return folder
        val updated = folder.copy(safTreeUri = target.uri.toString())
        repository.updateFolder(updated)
        return updated
    }

    suspend fun renameSafDocument(
        context: Context,
        doc: DocumentEntity,
        newName: String,
        repository: NotePdfRepository? = null
    ): DocumentEntity = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val safUriStr = doc.safDocumentUri ?: return@withLock doc
            val newUri = runCatching {
                val uri = Uri.parse(safUriStr)
                DocumentsContract.renameDocument(context.contentResolver, uri, newName)
            }.getOrNull() ?: return@withLock doc
            val newLastMod = DocumentFile.fromSingleUri(context, newUri)?.lastModified() ?: System.currentTimeMillis()
            val updated = doc.copy(
                safDocumentUri = newUri.toString(),
                sourceKey = "saf:$newUri",
                safLastModified = newLastMod,
                updatedAt = System.currentTimeMillis()
            )
            repository?.updateDocument(updated)
            updated
        }
    }

    suspend fun moveSafDocument(
        context: Context,
        treeUriString: String?,
        doc: DocumentEntity,
        oldFolderId: String?,
        targetFolderId: String?,
        repository: NotePdfRepository
    ): DocumentEntity = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            if (treeUriString.isNullOrBlank() || doc.originType == DocumentOrigin.OPEN_WITH.name) {
                return@withLock doc
            }
            val rootUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return@withLock doc
            val rootDir = DocumentFile.fromTreeUri(context, rootUri) ?: return@withLock doc
            if (!rootDir.canWrite()) return@withLock doc

            val safUriStr = doc.safDocumentUri
            if (safUriStr.isNullOrBlank()) {
                return@withLock mirrorDocumentToWorkspaceTreeLocked(context, treeUriString, doc, repository)
            }

            val srcUri = runCatching { Uri.parse(safUriStr) }.getOrNull() ?: return@withLock doc
            val srcParentDir = resolveTargetSafDirectory(rootDir, oldFolderId, repository)
            val targetDir = resolveTargetSafDirectory(rootDir, targetFolderId, repository)
            if (srcParentDir.uri == targetDir.uri) return@withLock doc

            val movedUri = runCatching {
                DocumentsContract.moveDocument(
                    context.contentResolver,
                    srcUri,
                    srcParentDir.uri,
                    targetDir.uri
                )
            }.getOrNull()

            if (movedUri != null) {
                val lastMod = DocumentFile.fromSingleUri(context, movedUri)?.lastModified() ?: System.currentTimeMillis()
                val updated = doc.copy(
                    safDocumentUri = movedUri.toString(),
                    sourceKey = "saf:$movedUri",
                    safLastModified = lastMod,
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateDocument(updated)
                return@withLock updated
            }

            // Fallback: copy local file into targetDir and delete old SAF file
            val localFile = File(doc.filePath)
            if (!localFile.exists()) return@withLock doc
            val existingNames = querySafChildren(context, rootUri, targetDir).map { it.name }.toSet()
            val safeName = PdfDocumentEngine.resolveNonCollidingName(doc.name, existingNames)
            val created = targetDir.createFile("application/pdf", safeName) ?: return@withLock doc
            val copied = writeFileToSafUri(context, created.uri, localFile)
            if (!copied) {
                runCatching { created.delete() }
                return@withLock doc
            }
            runCatching {
                if (DocumentFile.fromSingleUri(context, srcUri)?.delete() != true) {
                    DocumentsContract.deleteDocument(context.contentResolver, srcUri)
                }
            }
            val updated = doc.copy(
                name = created.name ?: safeName,
                safDocumentUri = created.uri.toString(),
                sourceKey = "saf:${created.uri}",
                safLastModified = created.lastModified(),
                updatedAt = System.currentTimeMillis()
            )
            repository.updateDocument(updated)
            updated
        }
    }

    suspend fun deleteSafDocument(context: Context, doc: DocumentEntity) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val safUriStr = doc.safDocumentUri ?: return@withLock
            runCatching {
                val uri = Uri.parse(safUriStr)
                if (DocumentFile.fromSingleUri(context, uri)?.delete() != true) {
                    DocumentsContract.deleteDocument(context.contentResolver, uri)
                }
            }
        }
    }

    suspend fun renameSafFolder(
        context: Context,
        treeUriString: String?,
        folder: FolderEntity,
        newName: String,
        repository: NotePdfRepository
    ): FolderEntity = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val safUriStr = folder.safTreeUri
            if (safUriStr.isNullOrBlank()) {
                val updated = folder.copy(name = newName, updatedAt = System.currentTimeMillis())
                return@withLock mirrorFolderToWorkspaceTreeLocked(context, treeUriString, updated, repository)
            }
            val newUri = runCatching {
                DocumentsContract.renameDocument(context.contentResolver, Uri.parse(safUriStr), newName)
            }.getOrNull() ?: return@withLock folder

            val updated = folder.copy(
                name = newName,
                safTreeUri = newUri.toString(),
                updatedAt = System.currentTimeMillis()
            )
            repository.updateFolder(updated)

            val rootUri = treeUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
            if (rootUri != null) {
                val dirDoc = DocumentFile.fromTreeUri(context, newUri)
                    ?: DocumentFile.fromSingleUri(context, newUri)
                if (dirDoc != null && dirDoc.exists()) {
                    remapDescendantSafUrisLocked(context, rootUri, dirDoc, updated.id, repository)
                }
            }
            updated
        }
    }

    suspend fun moveSafFolder(
        context: Context,
        treeUriString: String?,
        folder: FolderEntity,
        oldParentId: String?,
        targetParentId: String?,
        repository: NotePdfRepository
    ): FolderEntity = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            if (treeUriString.isNullOrBlank()) return@withLock folder
            val rootUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return@withLock folder
            val rootDir = DocumentFile.fromTreeUri(context, rootUri) ?: return@withLock folder
            if (!rootDir.canWrite()) return@withLock folder

            val safUriStr = folder.safTreeUri
            if (safUriStr.isNullOrBlank()) {
                return@withLock mirrorFolderToWorkspaceTreeLocked(
                    context,
                    treeUriString,
                    folder.copy(parentId = targetParentId),
                    repository
                )
            }

            val srcUri = runCatching { Uri.parse(safUriStr) }.getOrNull() ?: return@withLock folder
            val oldParentDir = resolveTargetSafDirectory(rootDir, oldParentId, repository)
            val targetParentDir = resolveTargetSafDirectory(rootDir, targetParentId, repository)
            if (oldParentDir.uri == targetParentDir.uri) return@withLock folder

            val movedUri = runCatching {
                DocumentsContract.moveDocument(
                    context.contentResolver,
                    srcUri,
                    oldParentDir.uri,
                    targetParentDir.uri
                )
            }.getOrNull()

            val finalUri: Uri = if (movedUri != null) {
                movedUri
            } else {
                val srcDoc = DocumentFile.fromTreeUri(context, srcUri)
                    ?: DocumentFile.fromSingleUri(context, srcUri)
                    ?: return@withLock folder
                val copiedDir = copySafFolderSubtree(context, rootUri, srcDoc, targetParentDir, folder.name)
                    ?: return@withLock folder
                runCatching {
                    if (!srcDoc.delete()) {
                        DocumentsContract.deleteDocument(context.contentResolver, srcUri)
                    }
                }
                copiedDir.uri
            }

            val updated = folder.copy(
                parentId = targetParentId,
                safTreeUri = finalUri.toString(),
                updatedAt = System.currentTimeMillis()
            )
            repository.updateFolder(updated)

            val dirDoc = DocumentFile.fromTreeUri(context, finalUri)
                ?: DocumentFile.fromSingleUri(context, finalUri)
            if (dirDoc != null && dirDoc.exists()) {
                remapDescendantSafUrisLocked(context, rootUri, dirDoc, updated.id, repository)
            }
            updated
        }
    }

    suspend fun deleteSafFolder(context: Context, folder: FolderEntity) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val safUriStr = folder.safTreeUri ?: return@withLock
            runCatching {
                val uri = Uri.parse(safUriStr)
                if (DocumentFile.fromSingleUri(context, uri)?.delete() != true) {
                    DocumentsContract.deleteDocument(context.contentResolver, uri)
                }
            }
        }
    }

    private suspend fun remapDescendantSafUrisLocked(
        context: Context,
        treeUri: Uri,
        dirDoc: DocumentFile,
        folderId: String,
        repository: NotePdfRepository
    ) {
        val children = querySafChildren(context, treeUri, dirDoc)
        val childFolders = repository.getAllFoldersSnapshot().filter { it.parentId == folderId }
        val childDocs = repository.getActiveDocsInFolderSnapshot(folderId)

        for (entry in children) {
            if (entry.isDirectory) {
                val matchFolder = childFolders.firstOrNull { it.name.equals(entry.name, ignoreCase = true) }
                if (matchFolder != null) {
                    repository.updateFolder(matchFolder.copy(safTreeUri = entry.uri.toString()))
                    val subDir = DocumentFile.fromTreeUri(context, entry.uri)
                        ?: DocumentFile.fromSingleUri(context, entry.uri)
                    if (subDir != null) {
                        remapDescendantSafUrisLocked(context, treeUri, subDir, matchFolder.id, repository)
                    }
                }
            } else {
                val matchDoc = childDocs.firstOrNull {
                    it.originType != DocumentOrigin.OPEN_WITH.name && it.name.equals(entry.name, ignoreCase = true)
                }
                if (matchDoc != null) {
                    repository.updateDocument(
                        matchDoc.copy(
                            safDocumentUri = entry.uri.toString(),
                            sourceKey = "saf:${entry.uri}",
                            safLastModified = entry.lastModified
                        )
                    )
                }
            }
        }
    }

    private fun copySafFolderSubtree(
        context: Context,
        treeUri: Uri,
        srcDir: DocumentFile,
        destParentDir: DocumentFile,
        desiredName: String
    ): DocumentFile? {
        val createdDir = destParentDir.listFiles().firstOrNull {
            it.isDirectory && it.name.equals(desiredName, ignoreCase = true)
        } ?: destParentDir.createDirectory(desiredName) ?: return null

        val children = querySafChildren(context, treeUri, srcDir)
        for (child in children) {
            if (child.isDirectory) {
                val sub = DocumentFile.fromTreeUri(context, child.uri)
                    ?: DocumentFile.fromSingleUri(context, child.uri)
                    ?: continue
                copySafFolderSubtree(context, treeUri, sub, createdDir, child.name)
            } else {
                val newFile = createdDir.createFile(child.mimeType.ifBlank { "application/pdf" }, child.name)
                    ?: continue
                val ok = runCatching {
                    context.contentResolver.openInputStream(child.uri)?.use { inp ->
                        context.contentResolver.openOutputStream(newFile.uri, "wt")?.use { out ->
                            inp.copyTo(out)
                            out.flush()
                            true
                        }
                    } ?: false
                }.getOrDefault(false)
                if (!ok) runCatching { newFile.delete() }
            }
        }
        return createdDir
    }

    private fun querySafChildren(
        context: Context,
        treeUri: Uri,
        dirDoc: DocumentFile
    ): List<SafChildEntry> {
        val parentDocId = runCatching {
            if (DocumentsContract.isDocumentUri(context, dirDoc.uri)) {
                DocumentsContract.getDocumentId(dirDoc.uri)
            } else {
                DocumentsContract.getTreeDocumentId(dirDoc.uri)
            }
        }.getOrNull()

        if (!parentDocId.isNullOrBlank()) {
            val childrenUri = runCatching {
                DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            }.getOrNull()

            if (childrenUri != null) {
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                    DocumentsContract.Document.COLUMN_FLAGS
                )
                val queried = runCatching {
                    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                        val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                        val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                        val flagsIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_FLAGS)
                        val result = ArrayList<SafChildEntry>(cursor.count.coerceAtLeast(0))
                        while (cursor.moveToNext()) {
                            val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                            val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                            if (docId.isNullOrBlank() || name.isNullOrBlank()) continue
                            val mime = if (mimeIdx >= 0 && !cursor.isNull(mimeIdx)) cursor.getString(mimeIdx) else ""
                            val lastMod = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                            val flags = if (flagsIdx >= 0 && !cursor.isNull(flagsIdx)) cursor.getInt(flagsIdx) else 0
                            val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            result.add(
                                SafChildEntry(
                                    uri = childUri,
                                    name = name,
                                    mimeType = mime,
                                    lastModified = lastMod,
                                    isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                                    canWrite = (flags and DocumentsContract.Document.FLAG_SUPPORTS_WRITE) != 0
                                )
                            )
                        }
                        result
                    }
                }.getOrNull()
                if (queried != null) return queried
            }
        }

        // Fallback to DocumentFile.listFiles() (also handles Robolectric / custom DocumentFiles)
        return runCatching { dirDoc.listFiles() }.getOrDefault(emptyArray()).mapNotNull { child ->
            val name = child.name ?: return@mapNotNull null
            SafChildEntry(
                uri = child.uri,
                name = name,
                mimeType = child.type ?: "",
                lastModified = child.lastModified(),
                isDirectory = child.isDirectory,
                canWrite = child.canWrite()
            )
        }
    }

    private fun collectSubtreeFolderIds(rootId: String, allFolders: List<FolderEntity>): Set<String> {
        val childrenByParent = allFolders.groupBy { it.parentId }
        val result = linkedSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (!result.add(cur)) continue
            childrenByParent[cur]?.forEach { queue.add(it.id) }
        }
        return result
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
            val next = existing ?: current.createDirectory(folder.name)
            if (next != null) {
                if (folder.safTreeUri != next.uri.toString()) {
                    repository.updateFolder(folder.copy(safTreeUri = next.uri.toString()))
                }
                current = next
            }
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
