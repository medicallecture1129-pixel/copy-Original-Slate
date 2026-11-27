package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.local.entity.AnnotationEntity
import com.example.data.local.entity.AudioNoteEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.DocumentTagCrossRef
import com.example.data.local.entity.FlashcardEntity
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.PageOcrEntity
import com.example.data.local.entity.PenPresetEntity
import com.example.data.local.entity.SavedSignatureEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.TagEntity
import com.example.data.local.entity.TrackedFileEntity
import com.example.data.local.entity.TrackedOrigin
import com.example.data.local.entity.VersionSnapshotEntity
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundSpec
import com.example.model.PageLayoutConfig
import com.example.pdf.RealPathResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Serializable
data class SerializedUndoEntry(
    val kind: String, // "ANNOTATION" or "PAGE_OP"
    val annotations: List<PageAnnotation>,
    val pageBackgrounds: Map<Int, PageBackgroundSpec> = emptyMap(),
    val pageCount: Int = 1,
    val actionPageIndex: Int = 0,
    val backupPdfPath: String? = null
)

@Serializable
data class CrashRecoveryBundle(
    val version: Int = 2,
    val annotations: List<PageAnnotation> = emptyList(),
    val pageBackgrounds: Map<Int, PageBackgroundSpec> = emptyMap(),
    val pageLayout: PageLayoutConfig? = null,
    val undoStack: List<SerializedUndoEntry> = emptyList(),
    val redoStack: List<SerializedUndoEntry> = emptyList(),
    val savedAt: Long = System.currentTimeMillis()
)

data class GlobalSearchHit(
    val document: DocumentEntity,
    val pageIndex: Int?,
    val matchSnippet: String,
    val matchSource: String // TITLE, TEXT, OCR, COMMENT, TAG, NOTE
)

class NotePdfRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val documentsDir: File by lazy { File(context.filesDir, "documents").apply { mkdirs() } }
    val versionsDir: File by lazy { File(context.filesDir, "versions").apply { mkdirs() } }
    val backupsDir: File by lazy { File(context.filesDir, "backups").apply { mkdirs() } }
    val mediaDir: File by lazy { File(context.filesDir, "media").apply { mkdirs() } }
    val audioDir: File by lazy { File(context.filesDir, "audio").apply { mkdirs() } }
    val draftsDir: File by lazy { File(context.filesDir, "drafts").apply { mkdirs() } }
    val thumbsDir: File by lazy { File(context.filesDir, "thumbs").apply { mkdirs() } }

    // Reactive Flows
    val allFolders: Flow<List<FolderEntity>> = db.folderDao().getAllFolders()
    val allActiveDocuments: Flow<List<DocumentEntity>> = db.documentDao().getAllActiveDocuments()
    val recentDocuments: Flow<List<DocumentEntity>> = db.documentDao().getRecentDocuments()
    val favoriteDocuments: Flow<List<DocumentEntity>> = db.documentDao().getFavoriteDocuments()
    val deletedDocuments: Flow<List<DocumentEntity>> = db.documentDao().getDeletedDocuments()
    val allTags: Flow<List<TagEntity>> = db.tagDao().observeAllTags()
    val allDocumentTagRefs: Flow<List<DocumentTagCrossRef>> = db.tagDao().observeAllDocumentTagRefs()
    val penPresets: Flow<List<PenPresetEntity>> = db.penPresetDao().observeAll()
    val savedSignatures: Flow<List<SavedSignatureEntity>> = db.extrasDao().observeSignatures()
    val allFlashcards: Flow<List<FlashcardEntity>> = db.extrasDao().observeAllFlashcards()
    val studySessions: Flow<List<StudySessionEntity>> = db.extrasDao().observeStudySessions()
    val allTrackedFiles: Flow<List<TrackedFileEntity>> = db.trackedFileDao().observeAll()
    val recentTrackedFiles: Flow<List<TrackedFileEntity>> = db.trackedFileDao().observeRecentTop20()

    fun getFoldersIn(parentId: String?) = db.folderDao().getFoldersInParent(parentId)
    fun getDocumentsIn(folderId: String?) = db.documentDao().getActiveDocumentsInFolder(folderId)
    fun observeDocument(docId: String) = db.documentDao().observeById(docId)
    fun observeBookmarks(docId: String) = db.bookmarkDao().observeForDocument(docId)
    fun observeTagsForDoc(docId: String) = db.tagDao().observeTagsForDocument(docId)
    fun observeAudioNotes(docId: String) = db.extrasDao().observeAudioNotes(docId)
    fun observeFlashcardsForDoc(docId: String) = db.extrasDao().observeFlashcardsForDoc(docId)
    fun observeVersions(docId: String) = db.extrasDao().observeVersions(docId)

    fun observePageAnnotations(docId: String): Flow<List<PageAnnotation>> {
        return db.annotationDao().observeForDocument(docId).map { entities ->
            entities.mapNotNull { entity ->
                runCatching { json.decodeFromString<PageAnnotation>(entity.geometryJson) }.getOrNull()
            }
        }
    }

    suspend fun getPageAnnotations(docId: String): List<PageAnnotation> = withContext(Dispatchers.IO) {
        db.annotationDao().getForDocument(docId).mapNotNull { entity ->
            runCatching { json.decodeFromString<PageAnnotation>(entity.geometryJson) }.getOrNull()
        }
    }

    suspend fun savePageAnnotations(docId: String, annotations: List<PageAnnotation>) = withContext(Dispatchers.IO) {
        db.annotationDao().deleteAllForDocument(docId)
        val entities = annotations.map { ann ->
            AnnotationEntity(
                id = ann.id,
                documentId = docId,
                pageIndex = ann.pageIndex,
                type = ann.type.name,
                geometryJson = json.encodeToString(ann),
                colorArgb = ann.colorArgb,
                strokeWidth = ann.strokeWidth,
                opacity = ann.opacity,
                createdAt = ann.createdAt
            )
        }
        if (entities.isNotEmpty()) {
            db.annotationDao().insertAll(entities)
        }
    }

    suspend fun ensureDefaultPenPresets() = withContext(Dispatchers.IO) {
        if (db.penPresetDao().count() == 0) {
            val defaults = listOf(
                PenPresetEntity("preset_1", "Ballpoint Blue", "BALLPOINT", 0xFF3B5BDB.toInt(), 3.2f, 1f, 0),
                PenPresetEntity("preset_2", "Fountain Black", "FOUNTAIN", 0xFF111827.toInt(), 4.5f, 1f, 1),
                PenPresetEntity("preset_3", "Red Correction", "BALLPOINT", 0xFFDC2626.toInt(), 3.0f, 1f, 2),
                PenPresetEntity("preset_4", "Yellow Highlight", "HIGHLIGHTER", 0xFFFDE047.toInt(), 22f, 0.42f, 3),
                PenPresetEntity("preset_5", "Calligraphy Teal", "CALLIGRAPHY", 0xFF0D9488.toInt(), 6.0f, 1f, 4)
            )
            db.penPresetDao().insertAll(defaults)
        }
    }

    suspend fun insertPenPreset(preset: PenPresetEntity) = db.penPresetDao().insert(preset)
    suspend fun deletePenPreset(id: String) = db.penPresetDao().deleteById(id)

    suspend fun createFolder(
        name: String,
        parentId: String?,
        colorHex: String,
        iconName: String,
        iconColorHex: String = "#FFFFFF"
    ): FolderEntity {
        val folder = FolderEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            parentId = parentId,
            colorHex = colorHex,
            iconName = iconName,
            iconColorHex = iconColorHex
        )
        db.folderDao().insert(folder)
        return folder
    }

    suspend fun updateFolder(folder: FolderEntity) {
        db.folderDao().update(folder.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun insertOrUpdateFolder(folder: FolderEntity) {
        val existing = db.folderDao().getById(folder.id)
        if (existing == null) {
            db.folderDao().insert(folder)
        } else {
            db.folderDao().update(folder.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun copyFolder(
        folder: FolderEntity,
        targetParentId: String?
    ): Pair<List<FolderEntity>, List<DocumentEntity>> = withContext(Dispatchers.IO) {
        val allFolders = db.folderDao().getAllSnapshot()
        val childrenByParent = allFolders.groupBy { it.parentId }
        val existingTargetSiblingNames = (childrenByParent[targetParentId] ?: emptyList())
            .map { it.name.lowercase(Locale.US) }
            .toMutableSet()

        fun resolveFolderCopyName(baseName: String, existing: MutableSet<String>): String {
            var candidate = "$baseName (Copy)"
            if (candidate.lowercase(Locale.US) !in existing) {
                existing.add(candidate.lowercase(Locale.US))
                return candidate
            }
            var idx = 2
            while (true) {
                candidate = "$baseName (Copy $idx)"
                if (candidate.lowercase(Locale.US) !in existing) {
                    existing.add(candidate.lowercase(Locale.US))
                    return candidate
                }
                idx++
            }
        }

        val copiedFolders = mutableListOf<FolderEntity>()
        val copiedDocs = mutableListOf<DocumentEntity>()
        val now = System.currentTimeMillis()

        suspend fun cloneSubtree(srcFolder: FolderEntity, newParentId: String?, isRoot: Boolean) {
            val copiedName = if (isRoot) {
                resolveFolderCopyName(srcFolder.name, existingTargetSiblingNames)
            } else {
                srcFolder.name
            }
            val newFolderId = UUID.randomUUID().toString()
            val clonedFolder = srcFolder.copy(
                id = newFolderId,
                name = copiedName,
                parentId = newParentId,
                isPinned = if (isRoot) false else srcFolder.isPinned,
                safTreeUri = null,
                createdAt = now,
                updatedAt = now
            )
            db.folderDao().insert(clonedFolder)
            copiedFolders.add(clonedFolder)

            val docsInSrc = db.documentDao().getActiveDocumentsInFolderSnapshot(srcFolder.id)
            for (doc in docsInSrc) {
                val clonedDoc = duplicateDocument(doc, targetFolderId = newFolderId, preserveName = true)
                copiedDocs.add(clonedDoc)
            }

            for (child in childrenByParent[srcFolder.id].orEmpty()) {
                cloneSubtree(child, newFolderId, isRoot = false)
            }
        }

        cloneSubtree(folder, targetParentId, isRoot = true)
        copiedFolders to copiedDocs
    }

    suspend fun deleteFolderRecursively(folderId: String): List<DocumentEntity> = withContext(Dispatchers.IO) {
        val allFolders = db.folderDao().getAllSnapshot()
        val childrenByParent = allFolders.groupBy { it.parentId }
        val subtreeIds = mutableListOf<String>()
        val queue = ArrayDeque<String>()
        val visited = mutableSetOf<String>()
        queue.add(folderId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (!visited.add(cur)) continue
            subtreeIds.add(cur)
            childrenByParent[cur]?.forEach { child -> queue.add(child.id) }
        }

        val softDeletedDocs = mutableListOf<DocumentEntity>()
        val now = System.currentTimeMillis()
        for (fid in subtreeIds) {
            val activeDocs = db.documentDao().getActiveDocumentsInFolderSnapshot(fid)
            for (doc in activeDocs) {
                val updated = doc.copy(
                    deletedAt = now,
                    folderId = null,
                    safDocumentUri = null,
                    safLastModified = null,
                    updatedAt = now
                )
                db.documentDao().update(updated)
                db.trackedFileDao().deleteById(doc.id)
                softDeletedDocs.add(doc)
            }
            db.documentDao().clearFolderForDeletedDocsIn(fid)
            db.tagDao().deleteAllForFolder(fid)
        }
        for (fid in subtreeIds.reversed()) {
            db.folderDao().deleteById(fid)
        }
        softDeletedDocs
    }

    suspend fun getFolderById(id: String) = db.folderDao().getById(id)
    suspend fun getFolderBySafTreeUri(safUri: String) = db.folderDao().getBySafTreeUri(safUri)
    suspend fun getAllFoldersSnapshot() = db.folderDao().getAllSnapshot()
    suspend fun clearAllDocumentSafLinks() = db.documentDao().clearAllSafLinks()
    suspend fun clearDocumentSafLink(docId: String) = db.documentDao().clearSafLink(docId)
    suspend fun clearAllFolderSafLinks() = withContext(Dispatchers.IO) {
        db.folderDao().getAllSnapshot().filter { it.safTreeUri != null }.forEach { folder ->
            db.folderDao().update(folder.copy(safTreeUri = null))
        }
    }
    suspend fun getActiveDocsInFolderSnapshot(folderId: String?) = db.documentDao().getActiveDocumentsInFolderSnapshot(folderId)
    suspend fun getAllActiveDocsSnapshot() = db.documentDao().getAllActiveSnapshot()

    suspend fun getDocumentById(id: String) = db.documentDao().getById(id)
    suspend fun getDocumentByOriginUri(uri: String) = db.documentDao().getByOriginUri(uri)
    suspend fun getDocumentBySafUri(safUri: String) = db.documentDao().getBySafDocumentUri(safUri)
    suspend fun getAllSafLinkedDocuments() = db.documentDao().getAllSafLinked()
    suspend fun findExistingDocument(
        sourceKey: String?,
        originUri: String?,
        resolvedPath: String?,
        name: String,
        sizeBytes: Long,
        pageCount: Int,
        allowMetaMatch: Boolean = true
    ): DocumentEntity? {
        if (!sourceKey.isNullOrBlank()) {
            db.documentDao().getBySourceKey(sourceKey)?.let { return it }
        }
        if (!originUri.isNullOrBlank()) {
            db.documentDao().getByOriginUri(originUri)?.let { return it }
        }
        if (!resolvedPath.isNullOrBlank()) {
            db.documentDao().getByResolvedPath(resolvedPath)?.let { return it }
        }
        if (allowMetaMatch && sizeBytes > 0L) {
            db.documentDao().getByMeta(name, sizeBytes, pageCount)?.let { return it }
        }
        return null
    }
    suspend fun insertDocument(doc: DocumentEntity) {
        db.documentDao().insert(doc)
        syncTrackedFileForDocument(doc)
    }

    suspend fun updateDocument(doc: DocumentEntity) {
        db.documentDao().update(doc)
        syncTrackedFileForDocument(doc)
    }

    suspend fun syncTrackedFileForDocument(
        doc: DocumentEntity,
        syncEngineHint: String? = null,
        isMissingOverride: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        if (doc.deletedAt != null) {
            db.trackedFileDao().deleteById(doc.id)
            return@withContext
        }
        val existing = db.trackedFileDao().getById(doc.id)
        val isExternal = doc.originType == DocumentOrigin.OPEN_WITH.name
        val originKind = if (isExternal) TrackedOrigin.EXTERNAL.name else TrackedOrigin.SYNCED.name
        val resolvedRealPath = doc.resolvedPath?.takeIf { it.isNotBlank() }
            ?: doc.safDocumentUri?.let { safStr ->
                runCatching { RealPathResolver.resolveRealPath(context, Uri.parse(safStr)) }.getOrNull()
            }
            ?: doc.originUri?.let { origStr ->
                runCatching { RealPathResolver.resolveRealPath(context, Uri.parse(origStr)) }.getOrNull()
            }
            ?: existing?.realPath
        val syncEngine = syncEngineHint ?: when {
            isExternal && !resolvedRealPath.isNullOrBlank() -> "Direct File API"
            isExternal -> "Open With (SAF Stream)"
            !doc.safDocumentUri.isNullOrBlank() && !resolvedRealPath.isNullOrBlank() -> "FileObserver (Real-Time)"
            !doc.safDocumentUri.isNullOrBlank() -> "SAF Tree"
            else -> "App Storage"
        }
        val diskLastMod = resolvedRealPath?.let { p ->
            File(p).takeIf { it.exists() }?.lastModified()
        } ?: doc.safLastModified ?: doc.lastSavedAt ?: doc.updatedAt
        val missing = isMissingOverride ?: computeDocumentMissing(doc, resolvedRealPath)
        val entry = TrackedFileEntity(
            id = doc.id,
            documentId = doc.id,
            name = doc.name,
            originKind = originKind,
            realPath = resolvedRealPath,
            contentUri = doc.originUri,
            safDocumentUri = doc.safDocumentUri,
            mimeType = doc.mimeType,
            syncEngine = syncEngine,
            pageCount = doc.pageCount,
            sizeBytes = doc.sizeBytes,
            diskLastModified = diskLastMod,
            isMissing = missing,
            lastOpenedAt = doc.lastOpenedAt,
            updatedAt = doc.updatedAt
        )
        db.trackedFileDao().upsert(entry)
    }

    private fun computeDocumentMissing(doc: DocumentEntity, resolvedRealPath: String?): Boolean {
        val internalExists = File(doc.filePath).exists()
        if (!internalExists) return true
        if (doc.originType == DocumentOrigin.OPEN_WITH.name) {
            if (!doc.resolvedPath.isNullOrBlank()) {
                return !File(doc.resolvedPath).exists()
            }
            if (!resolvedRealPath.isNullOrBlank()) {
                return !File(resolvedRealPath).exists()
            }
            if (!doc.originUri.isNullOrBlank()) {
                return !RealPathResolver.isSourceAccessible(
                    context = context,
                    resolvedPath = null,
                    originUri = doc.originUri,
                    localFilePath = doc.filePath
                )
            }
        }
        return false
    }

    suspend fun refreshAllTrackedFiles(workspaceTreeUri: String? = null) = withContext(Dispatchers.IO) {
        val activeDocs = db.documentDao().getAllActiveSnapshot()
        val activeIds = activeDocs.map { it.id }.toSet()
        val existingTracked = db.trackedFileDao().getAllSnapshot()
        for (stale in existingTracked) {
            if (stale.id !in activeIds) {
                db.trackedFileDao().deleteById(stale.id)
            }
        }
        val syncRootReal = RealPathResolver.resolveTreeRealPath(context, workspaceTreeUri)
        val updatedItems = activeDocs.map { doc ->
            val prev = existingTracked.find { it.id == doc.id }
            val isExternal = doc.originType == DocumentOrigin.OPEN_WITH.name
            val originKind = if (isExternal) TrackedOrigin.EXTERNAL.name else TrackedOrigin.SYNCED.name
            val resolvedRealPath = doc.resolvedPath?.takeIf { it.isNotBlank() }
                ?: doc.safDocumentUri?.let { safStr ->
                    runCatching { RealPathResolver.resolveRealPath(context, Uri.parse(safStr)) }.getOrNull()
                }
                ?: doc.originUri?.let { origStr ->
                    runCatching { RealPathResolver.resolveRealPath(context, Uri.parse(origStr)) }.getOrNull()
                }
                ?: prev?.realPath
            val syncEngine = when {
                isExternal && !resolvedRealPath.isNullOrBlank() -> "Direct File API"
                isExternal -> "Open With (SAF Stream)"
                !doc.safDocumentUri.isNullOrBlank() && (!syncRootReal.isNullOrBlank() || !resolvedRealPath.isNullOrBlank()) ->
                    "FileObserver (Real-Time)"
                !doc.safDocumentUri.isNullOrBlank() -> "SAF Tree"
                else -> "App Storage"
            }
            val diskLastMod = resolvedRealPath?.let { p ->
                File(p).takeIf { it.exists() }?.lastModified()
            } ?: doc.safLastModified ?: doc.lastSavedAt ?: doc.updatedAt
            val missing = computeDocumentMissing(doc, resolvedRealPath)
            TrackedFileEntity(
                id = doc.id,
                documentId = doc.id,
                name = doc.name,
                originKind = originKind,
                realPath = resolvedRealPath,
                contentUri = doc.originUri,
                safDocumentUri = doc.safDocumentUri,
                mimeType = doc.mimeType,
                syncEngine = syncEngine,
                pageCount = doc.pageCount,
                sizeBytes = doc.sizeBytes,
                diskLastModified = diskLastMod,
                isMissing = missing,
                lastOpenedAt = doc.lastOpenedAt,
                updatedAt = doc.updatedAt
            )
        }
        if (updatedItems.isNotEmpty()) {
            db.trackedFileDao().upsertAll(updatedItems)
        }
    }

    suspend fun getTrackedFileById(id: String): TrackedFileEntity? =
        db.trackedFileDao().getById(id)

    suspend fun relinkDocumentSource(
        doc: DocumentEntity,
        newName: String,
        newOriginUri: String,
        newResolvedPath: String?,
        newSourceKey: String?,
        newSafDocUri: String?,
        canWriteBack: Boolean,
        newPageCount: Int,
        newSizeBytes: Long,
        newHash: String,
        newThumbPath: String?
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = doc.copy(
            name = newName,
            originUri = newOriginUri,
            resolvedPath = newResolvedPath,
            sourceKey = newSourceKey ?: doc.sourceKey,
            safDocumentUri = newSafDocUri ?: doc.safDocumentUri,
            canWriteBack = canWriteBack,
            pageCount = newPageCount,
            sizeBytes = newSizeBytes,
            lastSavedAt = now,
            lastSavedHash = newHash,
            thumbPath = newThumbPath ?: doc.thumbPath,
            updatedAt = now
        )
        db.documentDao().update(updated)
        syncTrackedFileForDocument(updated, isMissingOverride = false)
        updated
    }

    suspend fun duplicateDocument(
        doc: DocumentEntity,
        targetFolderId: String? = doc.folderId,
        preserveName: Boolean = false
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val newId = UUID.randomUUID().toString()
        val srcFile = File(doc.filePath)
        val dstFile = File(documentsDir, "$newId.pdf")
        if (srcFile.exists()) srcFile.copyTo(dstFile, overwrite = true)
        val newThumbFile = File(thumbsDir, "$newId.png")
        val copiedThumb = doc.thumbPath?.let { File(it) }?.takeIf { it.exists() }?.let { srcThumb ->
            runCatching { srcThumb.copyTo(newThumbFile, overwrite = true); newThumbFile.absolutePath }.getOrNull()
        }
        val siblingNames = db.documentDao().getActiveDocumentsInFolderSnapshot(targetFolderId)
            .map { it.name }.toSet()
        val baseDesiredName = if (preserveName) {
            doc.name
        } else {
            if (doc.name.endsWith(".pdf", true)) doc.name.dropLast(4) + " (Copy).pdf" else doc.name + " (Copy)"
        }
        val finalName = com.example.pdf.PdfDocumentEngine.resolveNonCollidingName(baseDesiredName, siblingNames)
        val now = System.currentTimeMillis()
        val newDoc = doc.copy(
            id = newId,
            name = finalName,
            folderId = targetFolderId,
            filePath = dstFile.absolutePath,
            originUri = null,
            sourceKey = null,
            resolvedPath = null,
            safDocumentUri = null,
            safLastModified = null,
            driveFileId = null,
            driveLastHash = null,
            originType = com.example.data.local.entity.DocumentOrigin.WORKSPACE.name,
            canWriteBack = true,
            isReadOnly = false,
            thumbPath = copiedThumb,
            sizeBytes = dstFile.length(),
            lastSavedHash = doc.lastSavedHash,
            createdAt = now,
            updatedAt = now
        )
        db.documentDao().insert(newDoc)
        syncTrackedFileForDocument(newDoc)
        val anns = getPageAnnotations(doc.id)
        if (anns.isNotEmpty()) savePageAnnotations(newId, anns)
        newDoc
    }

    suspend fun softDeleteDocument(docId: String) {
        db.documentDao().softDelete(docId)
        db.trackedFileDao().deleteById(docId)
    }

    suspend fun restoreDocument(docId: String): DocumentEntity? = withContext(Dispatchers.IO) {
        val doc = db.documentDao().getById(docId) ?: return@withContext null
        val targetFolderId = doc.folderId?.takeIf { db.folderDao().getById(it) != null }
        val siblingNames = db.documentDao().getActiveDocumentsInFolderSnapshot(targetFolderId)
            .filter { it.id != doc.id }
            .map { it.name }
            .toSet()
        val safeName = com.example.pdf.PdfDocumentEngine.resolveNonCollidingName(doc.name, siblingNames)
        val restored = doc.copy(
            deletedAt = null,
            folderId = targetFolderId,
            name = safeName,
            safDocumentUri = null,
            safLastModified = null,
            updatedAt = System.currentTimeMillis()
        )
        db.documentDao().update(restored)
        syncTrackedFileForDocument(restored)
        restored
    }

    suspend fun hardDeleteDocument(doc: DocumentEntity) = withContext(Dispatchers.IO) {
        runCatching { File(doc.filePath).delete() }
        doc.thumbPath?.let { runCatching { File(it).delete() } }
        doc.draftPath?.let { runCatching { File(it).delete() } }
        clearCrashDraft(doc.id)
        db.extrasDao().getVersions(doc.id).forEach { snap ->
            runCatching { File(snap.snapshotPath).delete() }
        }
        db.extrasDao().deleteVersionsForDoc(doc.id)
        db.extrasDao().getAudioNotesForDoc(doc.id).forEach { note ->
            runCatching { File(note.filePath).delete() }
        }
        db.extrasDao().deleteAudioNotesForDoc(doc.id)
        db.extrasDao().deleteFlashcardsForDoc(doc.id)
        db.extrasDao().deleteOcrForDoc(doc.id)
        db.tagDao().deleteAllForDocument(doc.id)
        db.annotationDao().deleteAllForDocument(doc.id)
        db.bookmarkDao().deleteAllForDocument(doc.id)
        db.trackedFileDao().deleteById(doc.id)
        db.documentDao().hardDelete(doc.id)
    }

    suspend fun purgeExpiredRecycleBin(retentionDays: Int) = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - retentionDays * 24L * 60L * 60L * 1000L
        db.documentDao().getExpiredDeleted(cutoff).forEach { hardDeleteDocument(it) }
    }

    suspend fun addBookmark(docId: String, pageIndex: Int, title: String) {
        db.bookmarkDao().insert(
            BookmarkEntity(
                id = UUID.randomUUID().toString(),
                documentId = docId,
                pageIndex = pageIndex,
                title = title
            )
        )
    }

    suspend fun deleteBookmark(id: String) = db.bookmarkDao().deleteById(id)

    suspend fun createOrAttachTag(docId: String, name: String, colorHex: String) {
        val tagId = UUID.randomUUID().toString()
        db.tagDao().insertTag(TagEntity(id = tagId, name = name.trim(), colorHex = colorHex))
        db.tagDao().addTagToDocument(DocumentTagCrossRef(docId, tagId))
    }

    suspend fun attachExistingTag(docId: String, tagId: String) {
        db.tagDao().addTagToDocument(DocumentTagCrossRef(docId, tagId))
    }

    suspend fun removeTagFromDoc(docId: String, tagId: String) = db.tagDao().removeTagFromDocument(docId, tagId)

    suspend fun saveSignature(name: String, pointsJson: String, imagePath: String? = null) {
        db.extrasDao().insertSignature(
            SavedSignatureEntity(UUID.randomUUID().toString(), name, pointsJson, imagePath)
        )
    }

    suspend fun deleteSignature(id: String) = db.extrasDao().deleteSignature(id)

    suspend fun saveAudioNote(docId: String, pageIndex: Int, filePath: String, title: String, durationMs: Long) {
        db.extrasDao().insertAudioNote(
            AudioNoteEntity(UUID.randomUUID().toString(), docId, pageIndex, filePath, title, durationMs)
        )
    }

    suspend fun deleteAudioNote(note: AudioNoteEntity) = withContext(Dispatchers.IO) {
        runCatching { File(note.filePath).delete() }
        db.extrasDao().deleteAudioNote(note.id)
    }

    suspend fun saveFlashcard(docId: String, pageIndex: Int, question: String, answer: String) {
        db.extrasDao().insertFlashcard(
            FlashcardEntity(UUID.randomUUID().toString(), docId, pageIndex, question, answer)
        )
    }

    suspend fun updateFlashcard(card: FlashcardEntity) = db.extrasDao().insertFlashcard(card)
    suspend fun deleteFlashcard(id: String) = db.extrasDao().deleteFlashcard(id)

    suspend fun recordVersionSnapshot(
        doc: DocumentEntity,
        annotations: List<PageAnnotation>,
        label: String,
        maxKeep: Int
    ) = withContext(Dispatchers.IO) {
        val src = File(doc.filePath)
        if (!src.exists()) return@withContext
        val snapId = UUID.randomUUID().toString()
        val snapFile = File(versionsDir, "${doc.id}_$snapId.pdf")
        src.copyTo(snapFile, overwrite = true)
        db.extrasDao().insertVersion(
            VersionSnapshotEntity(
                id = snapId,
                documentId = doc.id,
                snapshotPath = snapFile.absolutePath,
                annotationsJson = json.encodeToString(annotations),
                pageCount = doc.pageCount,
                sizeBytes = snapFile.length(),
                label = label
            )
        )
        val all = db.extrasDao().getVersions(doc.id)
        if (all.size > maxKeep) {
            all.drop(maxKeep).forEach { old ->
                runCatching { File(old.snapshotPath).delete() }
                db.extrasDao().deleteVersion(old.id)
            }
        }
    }

    suspend fun restoreVersionSnapshot(doc: DocumentEntity, snapshot: VersionSnapshotEntity): List<PageAnnotation> =
        withContext(Dispatchers.IO) {
            val snapFile = File(snapshot.snapshotPath)
            val target = File(doc.filePath)
            if (snapFile.exists()) {
                snapFile.copyTo(target, overwrite = true)
            }
            val restoredAnns = runCatching {
                json.decodeFromString<List<PageAnnotation>>(snapshot.annotationsJson)
            }.getOrDefault(emptyList())
            savePageAnnotations(doc.id, restoredAnns)
            db.documentDao().update(
                doc.copy(
                    pageCount = snapshot.pageCount,
                    sizeBytes = target.length(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            restoredAnns
        }

    suspend fun recordStudySession(docId: String, pagesRead: Int, durationSec: Long) {
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        db.extrasDao().insertStudySession(
            StudySessionEntity(UUID.randomUUID().toString(), docId, dateKey, pagesRead, durationSec)
        )
    }

    suspend fun saveOcrPageText(docId: String, pageIndex: Int, text: String) {
        db.extrasDao().upsertOcrText(PageOcrEntity(docId, pageIndex, text))
    }

    suspend fun getOcrForDocument(docId: String) = db.extrasDao().getOcrForDocument(docId)

    fun draftFileFor(docId: String): File = File(draftsDir, "draft_$docId.json")

    fun undoDirFor(docId: String): File = File(draftsDir, "undo_$docId").apply { mkdirs() }

    // Crash recovery & draft helpers (annotations + backgrounds + full undo/redo stack)
    fun saveCrashDraft(docId: String, annotations: List<PageAnnotation>) {
        saveCrashDraftBundle(docId, CrashRecoveryBundle(annotations = annotations))
    }

    fun saveCrashDraftBundle(docId: String, bundle: CrashRecoveryBundle) {
        runCatching {
            val target = draftFileFor(docId)
            val tmp = File(draftsDir, "draft_$docId.json.tmp")
            tmp.writeText(json.encodeToString(bundle))
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }
    }

    fun loadCrashDraftBundle(docId: String): CrashRecoveryBundle? {
        val file = draftFileFor(docId)
        if (!file.exists()) return null
        val raw = runCatching { file.readText() }.getOrNull() ?: return null
        return runCatching { json.decodeFromString<CrashRecoveryBundle>(raw) }.getOrNull()
            ?: runCatching {
                val legacy = json.decodeFromString<List<PageAnnotation>>(raw)
                CrashRecoveryBundle(version = 1, annotations = legacy)
            }.getOrNull()
    }

    fun loadCrashDraft(docId: String): List<PageAnnotation>? = loadCrashDraftBundle(docId)?.annotations

    fun clearCrashDraft(docId: String) {
        runCatching { draftFileFor(docId).delete() }
        runCatching { File(draftsDir, "draft_$docId.json.tmp").delete() }
        runCatching { File(draftsDir, "undo_$docId").deleteRecursively() }
    }

    // Global Unified Search (Section 17.3 #11)
    suspend fun globalSearch(query: String): List<GlobalSearchHit> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val hits = mutableListOf<GlobalSearchHit>()
        val seenKeys = mutableSetOf<String>()

        db.documentDao().searchByNameOrNotes(q).forEach { doc ->
            val src = if (doc.name.contains(q, ignoreCase = true)) "TITLE" else "NOTE"
            val snippet = if (src == "TITLE") doc.name else doc.notes.take(120)
            if (seenKeys.add("${doc.id}_$src")) {
                hits.add(GlobalSearchHit(doc, null, snippet, src))
            }
        }

        db.tagDao().searchDocumentIdsByTag(q).forEach { docId ->
            db.documentDao().getById(docId)?.takeIf { it.deletedAt == null }?.let { doc ->
                if (seenKeys.add("${doc.id}_TAG")) {
                    hits.add(GlobalSearchHit(doc, null, "#$q", "TAG"))
                }
            }
        }

        db.extrasDao().searchOcr(q).forEach { ocr ->
            db.documentDao().getById(ocr.documentId)?.takeIf { it.deletedAt == null }?.let { doc ->
                val idx = ocr.extractedText.indexOf(q, ignoreCase = true).coerceAtLeast(0)
                val start = (idx - 30).coerceAtLeast(0)
                val end = (idx + 80).coerceAtMost(ocr.extractedText.length)
                val snippet = ocr.extractedText.substring(start, end).replace("\n", " ")
                if (seenKeys.add("${doc.id}_OCR_${ocr.pageIndex}")) {
                    hits.add(GlobalSearchHit(doc, ocr.pageIndex, snippet, "OCR"))
                }
            }
        }

        db.annotationDao().searchAll(q).forEach { annEntity ->
            val ann = runCatching { json.decodeFromString<PageAnnotation>(annEntity.geometryJson) }.getOrNull()
            if (ann != null && ann.text.contains(q, ignoreCase = true)) {
                db.documentDao().getById(annEntity.documentId)?.takeIf { it.deletedAt == null }?.let { doc ->
                    if (seenKeys.add("${doc.id}_ANN_${ann.pageIndex}_${ann.id}")) {
                        hits.add(GlobalSearchHit(doc, ann.pageIndex, ann.text.take(120), "COMMENT"))
                    }
                }
            }
        }
        hits
    }

    suspend fun findPotentialDuplicates(): List<List<DocumentEntity>> = withContext(Dispatchers.IO) {
        val docs = db.documentDao().searchByNameOrNotes("")
        docs.groupBy { "${it.sizeBytes}_${it.pageCount}" }
            .values
            .filter { it.size > 1 && it.first().sizeBytes > 0 }
    }

    fun calculateStorageUsageBytes(): Map<String, Long> {
        fun dirSize(dir: File): Long = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return mapOf(
            "documents" to dirSize(documentsDir),
            "versions" to dirSize(versionsDir),
            "backups" to dirSize(backupsDir),
            "media" to (dirSize(mediaDir) + dirSize(audioDir)),
            "cache" to dirSize(context.cacheDir)
        )
    }

    fun clearRenderAndTempCache() {
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    }
}
