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
import android.os.StatFs
import com.example.data.local.entity.TrackedFileEntity
import com.example.data.local.entity.TrackedOrigin
import com.example.data.local.entity.TrashEntryEntity
import com.example.data.local.entity.VersionSnapshotEntity
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundSpec
import com.example.model.PageLayoutConfig
import com.example.pdf.RealPathResolver
import com.example.security.VaultCryptoManager
import com.example.security.VaultFolderKeyRecord
import com.example.security.VaultIndex
import com.example.security.VaultIndexEntry
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Arrays
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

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

@Serializable
data class TrashedDocRecord(
    val id: String,
    val name: String,
    val folderId: String?,
    val originUri: String? = null,
    val sourceKey: String? = null,
    val resolvedPath: String? = null,
    val thumbFileName: String? = null,
    val trashedFileName: String,
    val pageCount: Int = 1,
    val sizeBytes: Long = 0L,
    val isFavorite: Boolean = false,
    val isReadOnly: Boolean = false,
    val notes: String = "",
    val originType: String = DocumentOrigin.WORKSPACE.name,
    val mimeType: String = "application/pdf",
    val sourceFormat: String = "PDF",
    val isSecureLocked: Boolean = false,
    val vaultItemId: String? = null
)

@Serializable
data class TrashedFolderRecord(
    val id: String,
    val name: String,
    val parentId: String?,
    val colorHex: String = "#3B5BDB",
    val iconName: String = "folder",
    val iconColorHex: String = "#FFFFFF",
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val lockMode: String = "SIMPLE",
    val isSecureLocked: Boolean = false,
    val lockSalt: String? = null,
    val recoveryKeyHash: String? = null,
    val vaultBiometricAllowed: Boolean = true
)

@Serializable
data class TrashPayload(
    val docs: List<TrashedDocRecord> = emptyList(),
    val folders: List<TrashedFolderRecord> = emptyList()
)

sealed interface TrashActionOutcome {
    data class Success(val trashId: String, val movedCount: Int = 1) : TrashActionOutcome
    data class InsufficientSpace(val requiredBytes: Long, val availableBytes: Long) : TrashActionOutcome
    data class Error(val message: String) : TrashActionOutcome
}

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

    /** Session-only AES-256 keys in memory for currently unlocked Secure Lock folders. */
    private val unlockedVaultKeys = ConcurrentHashMap<String, ByteArray>()

    val documentsDir: File by lazy { File(context.filesDir, "documents").apply { mkdirs() } }
    val versionsDir: File by lazy { File(context.filesDir, "versions").apply { mkdirs() } }
    val backupsDir: File by lazy { File(context.filesDir, "backups").apply { mkdirs() } }
    val mediaDir: File by lazy { File(context.filesDir, "media").apply { mkdirs() } }
    val audioDir: File by lazy { File(context.filesDir, "audio").apply { mkdirs() } }
    val draftsDir: File by lazy { File(context.filesDir, "drafts").apply { mkdirs() } }
    val thumbsDir: File by lazy { File(context.filesDir, "thumbs").apply { mkdirs() } }
    val fallbackTrashRoot: File by lazy { File(context.filesDir, ".AppTrash").apply { mkdirs() } }
    val fallbackVaultRoot: File by lazy { File(context.filesDir, ".Vault").apply { mkdirs() } }

    // Reactive Flows
    val allFolders: Flow<List<FolderEntity>> = db.folderDao().getAllFolders()
    val allActiveDocuments: Flow<List<DocumentEntity>> = db.documentDao().getAllActiveDocuments()
    val recentDocuments: Flow<List<DocumentEntity>> = db.documentDao().getRecentDocuments()
    val favoriteDocuments: Flow<List<DocumentEntity>> = db.documentDao().getFavoriteDocuments()
    val deletedDocuments: Flow<List<DocumentEntity>> = db.documentDao().getDeletedDocuments()
    val trashEntries: Flow<List<TrashEntryEntity>> = db.trashDao().observeAll()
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
        if (!docExists(docId)) return@withContext
        // Serialize BEFORE touching the DB, then delete+insert in ONE transaction:
        // a crash/failure in between can no longer wipe the saved annotations.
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
        db.withTransaction {
            db.annotationDao().deleteAllForDocument(docId)
            if (entities.isNotEmpty()) {
                db.annotationDao().insertAll(entities)
            }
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

    // v7 ForeignKeys: a stale folder/document id (deleted while a screen or
    // sync pass still held it) must degrade to root / no-op, never throw an
    // FK constraint crash on save.
    private suspend fun validFolderId(folderId: String?): String? =
        folderId?.takeIf { db.folderDao().getById(it) != null }

    private suspend fun docExists(docId: String): Boolean =
        db.documentDao().getById(docId) != null

    /** Rename [tmp] over [target]; never copyTo(overwrite) the live file
     *  (that truncates it first). Falls back via a sibling staging file. */
    private fun commitTmpFile(tmp: File, target: File): Boolean = runCatching {
        if (!tmp.exists() || tmp.length() == 0L) return@runCatching false
        if (tmp.renameTo(target)) return@runCatching true
        val staging = File(target.parentFile, ".commit_${target.name}_${UUID.randomUUID()}.tmp")
        try {
            tmp.copyTo(staging, overwrite = true)
            if (staging.length() != tmp.length()) return@runCatching false
            if (!staging.renameTo(target)) return@runCatching false
            tmp.delete()
            true
        } finally {
            runCatching { staging.delete() }
        }
    }.getOrDefault(false)

    /** True if making [parentId] the parent of [folderId] would create a cycle. */
    private suspend fun wouldCycle(folderId: String, parentId: String?): Boolean {
        var cur = parentId
        val seen = HashSet<String>()
        while (cur != null && seen.add(cur)) {
            if (cur == folderId) return true
            cur = db.folderDao().getById(cur)?.parentId
        }
        return false
    }

    suspend fun createFolder(
        name: String,
        parentId: String?,
        colorHex: String,
        iconName: String,
        iconColorHex: String = "#FFFFFF"
    ): FolderEntity {
        val folder = FolderEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_").take(80).ifBlank { "Folder" },
            parentId = validFolderId(parentId),
            colorHex = colorHex,
            iconName = iconName,
            iconColorHex = iconColorHex
        )
        db.folderDao().insert(folder)
        return folder
    }

    suspend fun updateFolder(folder: FolderEntity) {
        // Stale-entity guard: a caller holding an old copy must not silently
        // undo a lock change made since. Lock fields always come from the DB
        // unless the caller is at least as fresh as the stored row.
        val existing = db.folderDao().getById(folder.id)
        val merged = if (existing != null && folder.updatedAt < existing.updatedAt) {
            folder.copy(
                isLocked = existing.isLocked,
                lockMode = existing.lockMode,
                isSecureLocked = existing.isSecureLocked,
                lockSalt = existing.lockSalt,
                recoveryKeyHash = existing.recoveryKeyHash,
                vaultBiometricAllowed = existing.vaultBiometricAllowed,
                safTreeUri = existing.safTreeUri
            )
        } else folder
        val safeParent = if (merged.parentId == merged.id || wouldCycle(merged.id, merged.parentId)) {
            existing?.parentId
        } else validFolderId(merged.parentId)
        db.folderDao().update(merged.copy(parentId = safeParent, updatedAt = System.currentTimeMillis()))
    }

    suspend fun insertOrUpdateFolder(folder: FolderEntity) {
        // Sync may discover a child before its parent row exists.
        val existing = db.folderDao().getById(folder.id)
        // Same stale-entity guard as updateFolder: sync holding an old copy
        // must not undo a lock change (this path bypassed it).
        val guarded = if (existing != null && folder.updatedAt < existing.updatedAt) {
            folder.copy(
                isLocked = existing.isLocked,
                lockMode = existing.lockMode,
                isSecureLocked = existing.isSecureLocked,
                lockSalt = existing.lockSalt,
                recoveryKeyHash = existing.recoveryKeyHash,
                vaultBiometricAllowed = existing.vaultBiometricAllowed,
                safTreeUri = existing.safTreeUri
            )
        } else folder
        val safe = guarded.copy(
            parentId = if (guarded.parentId == guarded.id || wouldCycle(guarded.id, guarded.parentId)) {
                existing?.parentId
            } else validFolderId(guarded.parentId)
        )
        if (existing == null) {
            db.folderDao().insert(safe)
        } else {
            db.folderDao().update(safe.copy(updatedAt = System.currentTimeMillis()))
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

        val cloneVisited = HashSet<String>()
        suspend fun cloneSubtree(srcFolder: FolderEntity, newParentId: String?, isRoot: Boolean) {
            // A parent cycle in stored data must not recurse forever.
            if (!cloneVisited.add(srcFolder.id)) return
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
                // A copy must not clone the lock identity (salt/hash/vault key
                // record belong to the original folder only).
                isLocked = false,
                lockMode = "SIMPLE",
                isSecureLocked = false,
                lockSalt = null,
                recoveryKeyHash = null,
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

        cloneSubtree(folder, validFolderId(targetParentId), isRoot = true)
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
        if (allowMetaMatch && sizeBytes > 0L && pageCount > 0) {
            db.documentDao().getByMeta(name, sizeBytes, pageCount)?.let { return it }
        }
        return null
    }
    suspend fun insertDocument(doc: DocumentEntity) {
        // Ghost-duplicate guard: an active doc with the same sourceKey already
        // exists (e.g. concurrent open-with imports) -> refresh it instead of
        // inserting a second row pointing at a different internal copy.
        val key = doc.sourceKey
        if (!key.isNullOrBlank()) {
            val existing = db.documentDao().getBySourceKey(key)
            if (existing != null && existing.id != doc.id && File(existing.filePath).exists()) {
                val merged = existing.copy(
                    lastOpenedAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                db.documentDao().update(merged)
                syncTrackedFileForDocument(merged)
                return
            }
        }
        val safeDoc = doc.copy(folderId = validFolderId(doc.folderId))
        db.documentDao().insert(safeDoc)
        syncTrackedFileForDocument(safeDoc)
    }

    suspend fun updateDocument(doc: DocumentEntity) {
        val safeDoc = doc.copy(folderId = validFolderId(doc.folderId))
        db.documentDao().update(safeDoc)
        syncTrackedFileForDocument(safeDoc)
    }

    suspend fun syncTrackedFileForDocument(
        doc: DocumentEntity,
        syncEngineHint: String? = null,
        isMissingOverride: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        if (doc.deletedAt != null || !docExists(doc.id)) {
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
        val safeUpdated = updated.copy(folderId = validFolderId(updated.folderId))
        db.documentDao().update(safeUpdated)
        syncTrackedFileForDocument(safeUpdated, isMissingOverride = false)
        safeUpdated
    }

    suspend fun duplicateDocument(
        doc: DocumentEntity,
        targetFolderId: String? = doc.folderId,
        preserveName: Boolean = false
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val srcFile = File(doc.filePath)
        // No source file: do not mint an empty broken copy row.
        if (!srcFile.exists() || srcFile.length() == 0L) return@withContext doc
        val newId = UUID.randomUUID().toString()
        val dstFile = File(documentsDir, "$newId.pdf")
        if (srcFile.exists()) com.example.pdf.PdfDocumentEngine.copyFileAtomically(srcFile, dstFile)
        val newThumbFile = File(thumbsDir, "$newId.png")
        val copiedThumb = doc.thumbPath?.let { File(it) }?.takeIf { it.exists() }?.let { srcThumb ->
            runCatching { srcThumb.copyTo(newThumbFile, overwrite = true); newThumbFile.absolutePath }.getOrNull()
        }
        val safeTargetFolderId = validFolderId(targetFolderId)
        val siblingNames = db.documentDao().getActiveDocumentsInFolderSnapshot(safeTargetFolderId)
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
            folderId = safeTargetFolderId,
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
            // Never clone vault identity: a copy of a secure doc stays marked
            // secure (ciphertext, hidden) but owns no vault entry.
            vaultItemId = null,
            deletedAt = null,
            reminderAt = null,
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

    private fun resolveAppTrashRoot(workspaceTreeUri: String? = null): File {
        // Trash always stays in app-private storage: putting it in the synced
        // workspace folder exposed deleted (incl. formerly locked) files in
        // plaintext to every synced device / file manager.
        return fallbackTrashRoot.apply { mkdirs() }
    }

    fun resolveVaultRoot(workspaceTreeUri: String? = null): File {
        // Vault ciphertext + index stay app-private; in the synced folder the
        // index was copied to other devices and invited offline PIN attacks.
        val priv = fallbackVaultRoot.apply { mkdirs() }
        // Legacy vaults lived in the sync folder: copy (not move) the index
        // into private storage so unlock keeps working; the encrypted files
        // themselves are migrated + wiped from sync on next successful unlock
        // (see migrateLegacyVaultFiles), because document rows still point at
        // the old absolute paths until then.
        val privIndex = File(priv, "locked_index.enc")
        if (!privIndex.exists()) {
            val syncReal = RealPathResolver.resolveTreeRealPath(context, workspaceTreeUri)
            if (!syncReal.isNullOrBlank()) {
                val legacyIndex = File(File(syncReal, ".Vault"), "locked_index.enc")
                if (legacyIndex.exists()) {
                    runCatching { legacyIndex.copyTo(privIndex, overwrite = false) }
                }
            }
        }
        return priv
    }

    /** After a successful unlock: move legacy sync-folder ciphertext into
     *  private storage, repoint document rows, wipe the synced copies. */
    private suspend fun migrateLegacyVaultFiles(workspaceTreeUri: String?) {
        val syncReal = RealPathResolver.resolveTreeRealPath(context, workspaceTreeUri) ?: return
        val legacyRoot = File(syncReal, ".Vault")
        if (!legacyRoot.isDirectory) return
        val priv = fallbackVaultRoot.apply { mkdirs() }
        if (legacyRoot.canonicalPath == priv.canonicalPath) return
        val docs = db.documentDao().getAllActiveSnapshot().filter { it.isSecureLocked }
        for (doc in docs) {
            val src = File(doc.filePath)
            if (src.parentFile?.canonicalPath == legacyRoot.canonicalPath && src.exists()) {
                val dst = File(priv, src.name)
                // Never overwrite a private copy that already exists: it may
                // be newer than the legacy synced one.
                val ok = runCatching {
                    if (!dst.exists()) src.copyTo(dst, overwrite = false)
                    dst.exists() && dst.length() == src.length()
                }.getOrDefault(false)
                if (ok) {
                    db.documentDao().update(doc.copy(filePath = dst.absolutePath))
                    VaultCryptoManager.secureWipeFile(src)
                }
            }
        }
        // Index now lives privately; remove the synced copy — but only if
        // the private copy really exists, else wiping the legacy index
        // would destroy the only key for any not-yet-migrated ciphertext.
        if (File(priv, "locked_index.enc").exists()) {
            runCatching { VaultCryptoManager.secureWipeFile(File(legacyRoot, "locked_index.enc")) }
        }
    }

    private fun checkAvailableSpaceBytes(dir: File): Long {
        return runCatching {
            val probe = if (dir.exists()) dir else context.filesDir
            val stat = StatFs(probe.absolutePath)
            stat.availableBytes
        }.getOrDefault(Long.MAX_VALUE)
    }

    private fun buildFolderRelativePath(folderId: String?, allFolders: List<FolderEntity>): String {
        if (folderId == null) return ""
        val byId = allFolders.associateBy { it.id }
        val parts = ArrayDeque<String>()
        var cur: String? = folderId
        val seen = HashSet<String>()
        while (cur != null && seen.add(cur)) {
            val f = byId[cur] ?: break
            parts.addFirst(f.name)
            cur = f.parentId
        }
        return parts.joinToString("/")
    }

    suspend fun moveDocumentToAppTrash(
        docId: String,
        retentionDays: Int = 30,
        workspaceTreeUri: String? = null
    ): TrashActionOutcome = withContext(Dispatchers.IO) {
        val doc = db.documentDao().getById(docId) ?: return@withContext TrashActionOutcome.Error("Document not found")
        // Already trashed: a second pass would copy the trash file into a
        // new entry and delete the first entry's only copy.
        if (doc.deletedAt != null) return@withContext TrashActionOutcome.Error("Already in recycle bin")
        val srcFile = File(doc.filePath)
        val requiredBytes = (srcFile.takeIf { it.exists() }?.length() ?: doc.sizeBytes) + 1_048_576L
        val trashRoot = resolveAppTrashRoot(workspaceTreeUri)
        val avail = checkAvailableSpaceBytes(trashRoot)
        if (avail < requiredBytes) {
            return@withContext TrashActionOutcome.InsufficientSpace(requiredBytes, avail)
        }

        val trashId = UUID.randomUUID().toString()
        val trashDir = File(trashRoot, trashId).apply { mkdirs() }
        val trashedFileName = "${doc.id}.pdf"
        val destFile = File(trashDir, trashedFileName)
        // Copy first; the source is deleted only AFTER the DB transaction
        // commits, so a failure cannot strand the file in an unknown
        // trash dir while the row still points at the deleted source.
        if (srcFile.exists()) com.example.pdf.PdfDocumentEngine.copyFileAtomically(srcFile, destFile)
        val thumbName = if (doc.isSecureLocked) {
            null
        } else doc.thumbPath?.let { File(it) }?.takeIf { it.exists() }?.let { thumb ->
            val dstThumb = File(trashDir, "thumb_${doc.id}.png")
            runCatching { thumb.copyTo(dstThumb, overwrite = true); dstThumb.name }.getOrNull()
        }

        val allFolders = db.folderDao().getAllSnapshot()
        val relFolder = buildFolderRelativePath(doc.folderId, allFolders)
        val relPath = listOf(relFolder, doc.name).filter { it.isNotBlank() }.joinToString("/")
        val now = System.currentTimeMillis()
        val expiresAt = now + retentionDays.coerceAtLeast(1) * 24L * 60L * 60L * 1000L
        val payload = TrashPayload(
            docs = listOf(
                TrashedDocRecord(
                    id = doc.id,
                    name = doc.name,
                    folderId = doc.folderId,
                    originUri = doc.originUri,
                    sourceKey = doc.sourceKey,
                    resolvedPath = doc.resolvedPath,
                    thumbFileName = thumbName,
                    trashedFileName = trashedFileName,
                    pageCount = doc.pageCount,
                    sizeBytes = destFile.takeIf { it.exists() }?.length() ?: doc.sizeBytes,
                    isFavorite = doc.isFavorite,
                    isReadOnly = doc.isReadOnly,
                    notes = doc.notes,
                    originType = doc.originType,
                    mimeType = doc.mimeType,
                    sourceFormat = doc.sourceFormat,
                    isSecureLocked = doc.isSecureLocked,
                    vaultItemId = doc.vaultItemId
                )
            )
        )
        val updatedDoc = doc.copy(
            deletedAt = now,
            filePath = destFile.absolutePath,
            thumbPath = thumbName?.let { File(trashDir, it).absolutePath } ?: doc.thumbPath,
            safDocumentUri = null,
            safLastModified = null,
            updatedAt = now
        )
        val safeFolderId = validFolderId(doc.folderId)
        db.withTransaction {
            db.documentDao().update(updatedDoc)
            db.trackedFileDao().deleteById(doc.id)
            db.trashDao().insert(
            TrashEntryEntity(
                trashId = trashId,
                documentId = doc.id,
                folderId = safeFolderId,
                originalName = doc.name,
                originalFolderId = doc.folderId,
                originalRelativePath = relPath,
                originalDiskPath = doc.resolvedPath,
                mimeType = doc.mimeType,
                sizeBytes = destFile.takeIf { it.exists() }?.length() ?: doc.sizeBytes,
                pageCount = doc.pageCount,
                deletedAt = now,
                expiresAt = expiresAt,
                isFolder = false,
                trashDirPath = trashDir.absolutePath,
                payloadJson = json.encodeToString(payload)
            )
            )
        }
        if (srcFile.exists() && srcFile.absolutePath != destFile.absolutePath) {
            if (doc.isSecureLocked) VaultCryptoManager.secureWipeFile(srcFile) else srcFile.delete()
        }
        doc.thumbPath?.let { tp ->
            if (doc.isSecureLocked) runCatching { VaultCryptoManager.secureWipeFile(File(tp)) }
            else if (thumbName != null) runCatching { File(tp).delete() }
        }
        TrashActionOutcome.Success(trashId = trashId, movedCount = 1)
    }

    suspend fun moveFolderToAppTrash(
        folderId: String,
        retentionDays: Int = 30,
        workspaceTreeUri: String? = null
    ): TrashActionOutcome = withContext(Dispatchers.IO) {
        val allFolders = db.folderDao().getAllSnapshot()
        val rootFolder = allFolders.find { it.id == folderId }
            ?: return@withContext TrashActionOutcome.Error("Folder not found")
        val childrenByParent = allFolders.groupBy { it.parentId }
        val subtreeFolders = mutableListOf<FolderEntity>()
        val queue = ArrayDeque<FolderEntity>()
        val visited = mutableSetOf<String>()
        queue.add(rootFolder)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (!visited.add(cur.id)) continue
            subtreeFolders.add(cur)
            childrenByParent[cur.id]?.forEach { queue.add(it) }
        }
        val docsToTrash = mutableListOf<DocumentEntity>()
        for (f in subtreeFolders) {
            docsToTrash.addAll(db.documentDao().getActiveDocumentsInFolderSnapshot(f.id))
        }
        val totalBytes = docsToTrash.sumOf { d ->
            File(d.filePath).takeIf { it.exists() }?.length() ?: d.sizeBytes
        } + 1_048_576L
        val trashRoot = resolveAppTrashRoot(workspaceTreeUri)
        val avail = checkAvailableSpaceBytes(trashRoot)
        if (avail < totalBytes) {
            return@withContext TrashActionOutcome.InsufficientSpace(totalBytes, avail)
        }

        val trashId = UUID.randomUUID().toString()
        val trashDir = File(trashRoot, trashId).apply { mkdirs() }
        val trashedDocRecords = mutableListOf<TrashedDocRecord>()
        val now = System.currentTimeMillis()
        val expiresAt = now + retentionDays.coerceAtLeast(1) * 24L * 60L * 60L * 1000L

        val pendingDocUpdates = mutableListOf<DocumentEntity>()
        for (doc in docsToTrash) {
            val srcFile = File(doc.filePath)
            val trashedFileName = "${doc.id}.pdf"
            val destFile = File(trashDir, trashedFileName)
            // Copy only; sources deleted after the DB transaction commits.
            if (srcFile.exists()) com.example.pdf.PdfDocumentEngine.copyFileAtomically(srcFile, destFile)
            // A plaintext thumbnail of a secure doc must not ride into trash.
            val thumbName = if (doc.isSecureLocked) {
                null
            } else doc.thumbPath?.let { File(it) }?.takeIf { it.exists() }?.let { thumb ->
                val dstThumb = File(trashDir, "thumb_${doc.id}.png")
                runCatching { thumb.copyTo(dstThumb, overwrite = true); dstThumb.name }.getOrNull()
            }
            trashedDocRecords.add(
                TrashedDocRecord(
                    id = doc.id,
                    name = doc.name,
                    folderId = doc.folderId,
                    originUri = doc.originUri,
                    sourceKey = doc.sourceKey,
                    resolvedPath = doc.resolvedPath,
                    thumbFileName = thumbName,
                    trashedFileName = trashedFileName,
                    pageCount = doc.pageCount,
                    sizeBytes = destFile.takeIf { it.exists() }?.length() ?: doc.sizeBytes,
                    isFavorite = doc.isFavorite,
                    isReadOnly = doc.isReadOnly,
                    notes = doc.notes,
                    originType = doc.originType,
                    mimeType = doc.mimeType,
                    sourceFormat = doc.sourceFormat,
                    isSecureLocked = doc.isSecureLocked,
                    vaultItemId = doc.vaultItemId
                )
            )
            pendingDocUpdates.add(
                doc.copy(
                    deletedAt = now,
                    folderId = null,
                    filePath = destFile.absolutePath,
                    thumbPath = thumbName?.let { File(trashDir, it).absolutePath } ?: doc.thumbPath,
                    safDocumentUri = null,
                    safLastModified = null,
                    updatedAt = now
                )
            )
        }
        val trashedFolderRecords = subtreeFolders.map { f ->
            TrashedFolderRecord(
                f.id, f.name, f.parentId, f.colorHex, f.iconName, f.iconColorHex, f.isPinned,
                isLocked = f.isLocked, lockMode = f.lockMode, isSecureLocked = f.isSecureLocked,
                lockSalt = f.lockSalt, recoveryKeyHash = f.recoveryKeyHash,
                vaultBiometricAllowed = f.vaultBiometricAllowed
            )
        }
        val relPath = buildFolderRelativePath(rootFolder.id, allFolders)
        val payload = TrashPayload(docs = trashedDocRecords, folders = trashedFolderRecords)
        // One transaction: doc rows, folder deletes and the trash entry
        // commit together — a crash cannot delete the folders with no
        // trash entry to restore from.
        db.withTransaction {
            pendingDocUpdates.forEach { upd ->
                db.documentDao().update(upd)
                db.trackedFileDao().deleteById(upd.id)
            }
            for (f in subtreeFolders.reversed()) {
                db.documentDao().clearFolderForDeletedDocsIn(f.id)
                db.tagDao().deleteAllForFolder(f.id)
                db.folderDao().deleteById(f.id)
            }
            db.trashDao().insert(
            TrashEntryEntity(
                trashId = trashId,
                documentId = null,
                // Folder rows are already deleted above; referencing the
                // root here would violate the v7 FK. Payload holds structure.
                folderId = null,
                originalName = rootFolder.name,
                originalFolderId = rootFolder.parentId,
                originalRelativePath = relPath.ifBlank { rootFolder.name },
                originalDiskPath = null,
                mimeType = "inode/directory",
                sizeBytes = totalBytes - 1_048_576L,
                pageCount = trashedDocRecords.size,
                deletedAt = now,
                expiresAt = expiresAt,
                isFolder = true,
                trashDirPath = trashDir.absolutePath,
                payloadJson = json.encodeToString(payload)
            )
            )
        }
        for (doc in docsToTrash) {
            val src = File(doc.filePath)
            if (src.exists()) {
                if (doc.isSecureLocked) VaultCryptoManager.secureWipeFile(src) else src.delete()
            }
            doc.thumbPath?.let { tp ->
                if (doc.isSecureLocked) runCatching { VaultCryptoManager.secureWipeFile(File(tp)) }
                else runCatching { File(tp).delete() }
            }
        }
        TrashActionOutcome.Success(trashId = trashId, movedCount = trashedDocRecords.size.coerceAtLeast(1))
    }

    suspend fun softDeleteDocument(docId: String, retentionDays: Int = 30, workspaceTreeUri: String? = null) {
        moveDocumentToAppTrash(docId, retentionDays, workspaceTreeUri)
    }

    suspend fun restoreTrashEntry(trashId: String): TrashActionOutcome = withContext(Dispatchers.IO) {
        val entry = db.trashDao().getById(trashId) ?: return@withContext TrashActionOutcome.Error("Trash entry missing")
        val avail = checkAvailableSpaceBytes(documentsDir)
        if (avail < entry.sizeBytes + 1_048_576L) {
            return@withContext TrashActionOutcome.InsufficientSpace(entry.sizeBytes + 1_048_576L, avail)
        }
        val trashDir = File(entry.trashDirPath)
        val payload = runCatching { json.decodeFromString<TrashPayload>(entry.payloadJson) }.getOrNull() ?: TrashPayload()
        val now = System.currentTimeMillis()
        if (entry.isFolder) {
            val allExistingFolders = db.folderDao().getAllSnapshot().map { it.id }.toSet()
            // Two passes, parentless first: payload order is not guaranteed
            // (child before parent violated the FK mid-restore), and a
            // folder that already exists live must not be overwritten
            // (its current lock identity wins over the trashed copy).
            val foldersToInsert = payload.folders.filter { it.id !in allExistingFolders }
            foldersToInsert.forEach { fr ->
                db.folderDao().insert(
                    FolderEntity(
                        id = fr.id,
                        name = fr.name,
                        parentId = null,
                        colorHex = fr.colorHex,
                        iconName = fr.iconName,
                        iconColorHex = fr.iconColorHex,
                        isPinned = fr.isPinned,
                        // Restore must not silently drop the lock.
                        isLocked = fr.isLocked,
                        lockMode = fr.lockMode,
                        isSecureLocked = fr.isSecureLocked,
                        lockSalt = fr.lockSalt,
                        recoveryKeyHash = fr.recoveryKeyHash,
                        vaultBiometricAllowed = fr.vaultBiometricAllowed,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            foldersToInsert.forEach { fr ->
                val safeParent = fr.parentId?.takeIf { p ->
                    p != fr.id && (p in allExistingFolders || payload.folders.any { it.id == p })
                }
                db.folderDao().getById(fr.id)?.let { inserted ->
                    db.folderDao().update(inserted.copy(parentId = safeParent))
                }
            }
            payload.docs.forEach { dr ->
                // An active live doc with this id (already restored / id
                // reused) must not be overwritten by the trashed copy.
                val liveDoc = db.documentDao().getById(dr.id)
                if (liveDoc != null && liveDoc.deletedAt == null) return@forEach
                val trashFile = File(trashDir, dr.trashedFileName)
                val destFile = if (dr.isSecureLocked) {
                    File(fallbackVaultRoot.apply { mkdirs() }, "${dr.vaultItemId ?: dr.id}.enc")
                } else {
                    File(documentsDir, "${dr.id}.pdf")
                }
                if (trashFile.exists()) {
                    com.example.pdf.PdfDocumentEngine.copyFileAtomically(trashFile, destFile)
                    trashFile.delete()
                }
                val thumbDest = dr.thumbFileName?.let { fn ->
                    val tf = File(trashDir, fn)
                    val outThumb = File(thumbsDir, "${dr.id}.png")
                    if (tf.exists()) runCatching { tf.copyTo(outThumb, overwrite = true); tf.delete(); outThumb.absolutePath }.getOrNull() else null
                }
                val existingDoc = db.documentDao().getById(dr.id)
                val siblingNames = db.documentDao().getActiveDocumentsInFolderSnapshot(dr.folderId)
                    .filter { it.id != dr.id }
                    .map { it.name }
                    .toSet()
                val safeName = com.example.pdf.PdfDocumentEngine.resolveNonCollidingName(dr.name, siblingNames)
                val restored = (existingDoc ?: DocumentEntity(id = dr.id, name = safeName, filePath = destFile.absolutePath)).copy(
                    name = safeName,
                    folderId = dr.folderId?.takeIf { fid ->
                        payload.folders.any { it.id == fid } ||
                            db.folderDao().getById(fid) != null
                    },
                    filePath = destFile.absolutePath,
                    thumbPath = if (dr.isSecureLocked) null else thumbDest ?: existingDoc?.thumbPath,
                    isSecureLocked = dr.isSecureLocked,
                    vaultItemId = dr.vaultItemId,
                    deletedAt = null,
                    updatedAt = now
                )
                db.documentDao().insert(restored)
                syncTrackedFileForDocument(restored)
            }
            runCatching { trashDir.deleteRecursively() }
            db.trashDao().deleteById(trashId)
            return@withContext TrashActionOutcome.Success(trashId, payload.docs.size.coerceAtLeast(1))
        } else {
            val docId = entry.documentId ?: return@withContext TrashActionOutcome.Error("Missing doc id")
            restoreDocument(docId)
            return@withContext TrashActionOutcome.Success(trashId, 1)
        }
    }

    suspend fun restoreDocument(docId: String): DocumentEntity? = withContext(Dispatchers.IO) {
        val doc = db.documentDao().getById(docId) ?: return@withContext null
        if (doc.deletedAt == null) return@withContext doc
        val entry = db.trashDao().getByDocumentId(docId)
        val trashDir = entry?.let { File(it.trashDirPath) }
        val srcFile = File(doc.filePath)
        val restoredWorkFile = if (doc.isSecureLocked) {
            File(fallbackVaultRoot.apply { mkdirs() }, "${doc.vaultItemId ?: doc.id}.enc")
        } else {
            File(documentsDir, "${doc.id}.pdf")
        }
        if (srcFile.exists() && srcFile.absolutePath != restoredWorkFile.absolutePath) {
            com.example.pdf.PdfDocumentEngine.copyFileAtomically(srcFile, restoredWorkFile)
            srcFile.delete()
        }
        val restoredThumbPath = if (doc.isSecureLocked) null else doc.thumbPath?.let { tp ->
            val srcThumb = File(tp)
            val dstThumb = File(thumbsDir, "${doc.id}.png")
            if (srcThumb.exists() && srcThumb.absolutePath != dstThumb.absolutePath) {
                runCatching { srcThumb.copyTo(dstThumb, overwrite = true); srcThumb.delete(); dstThumb.absolutePath }.getOrDefault(tp)
            } else tp
        }
        val targetFolderId = (entry?.originalFolderId ?: doc.folderId)?.takeIf { db.folderDao().getById(it) != null }
        val siblingNames = db.documentDao().getActiveDocumentsInFolderSnapshot(targetFolderId)
            .filter { it.id != doc.id }
            .map { it.name }
            .toSet()
        val safeName = com.example.pdf.PdfDocumentEngine.resolveNonCollidingName(doc.name, siblingNames)
        val restored = doc.copy(
            deletedAt = null,
            folderId = targetFolderId,
            name = safeName,
            filePath = restoredWorkFile.absolutePath,
            thumbPath = restoredThumbPath,
            safDocumentUri = null,
            safLastModified = null,
            updatedAt = System.currentTimeMillis()
        )
        db.documentDao().update(restored)
        syncTrackedFileForDocument(restored)
        if (entry != null) {
            runCatching { trashDir?.deleteRecursively() }
            db.trashDao().deleteById(entry.trashId)
        }
        restored
    }

    suspend fun permanentlyDeleteTrashEntry(trashId: String) = withContext(Dispatchers.IO) {
        val entry = db.trashDao().getById(trashId) ?: return@withContext
        val trashDir = File(entry.trashDirPath)
        // Secure-wipe contents (may hold formerly-locked ciphertext/plaintext
        // thumbnails) instead of a plain recursive delete.
        runCatching {
            trashDir.walkBottomUp().forEach { f ->
                if (f.isFile) VaultCryptoManager.secureWipeFile(f) else f.delete()
            }
        }
        val payload = runCatching { json.decodeFromString<TrashPayload>(entry.payloadJson) }.getOrNull()
        // Only soft-deleted rows: a doc already restored (entry left over
        // after a partial restore) must not be hard-deleted from here.
        payload?.docs?.forEach { dr ->
            db.documentDao().getById(dr.id)?.takeIf { it.deletedAt != null }
                ?.let { hardDeleteDocument(it) }
        }
        entry.documentId?.let { did ->
            db.documentDao().getById(did)?.takeIf { it.deletedAt != null }
                ?.let { hardDeleteDocument(it) }
        }
        db.trashDao().deleteById(trashId)
    }

    suspend fun emptyRecycleBin() = withContext(Dispatchers.IO) {
        val entries = db.trashDao().getAllSnapshot()
        entries.forEach { entry ->
            permanentlyDeleteTrashEntry(entry.trashId)
        }
        val leftovers = db.documentDao().getExpiredDeleted(Long.MAX_VALUE)
        leftovers.forEach { hardDeleteDocument(it) }
        db.trashDao().clearAll()
    }

    suspend fun hardDeleteDocument(doc: DocumentEntity) = withContext(Dispatchers.IO) {
        val entry = db.trashDao().getByDocumentId(doc.id)
        if (entry != null) {
            runCatching { File(entry.trashDirPath).deleteRecursively() }
            db.trashDao().deleteById(entry.trashId)
        }
        if (doc.isSecureLocked) {
            runCatching { VaultCryptoManager.secureWipeFile(File(doc.filePath)) }
            doc.thumbPath?.let { runCatching { VaultCryptoManager.secureWipeFile(File(it)) } }
        } else {
            runCatching { File(doc.filePath).delete() }
            doc.thumbPath?.let { runCatching { File(it).delete() } }
        }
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
        val now = System.currentTimeMillis()
        db.trashDao().getExpired(now).forEach { entry ->
            permanentlyDeleteTrashEntry(entry.trashId)
        }
        val cutoff = now - retentionDays * 24L * 60L * 60L * 1000L
        db.documentDao().getExpiredDeleted(cutoff).forEach { hardDeleteDocument(it) }
    }

    // --- Secure Lock AES-256-GCM Vault helpers ---

    @Synchronized
    private fun getOrCreateVaultIndexKey(): ByteArray {
        val prefs = context.getSharedPreferences("slate_vault_index_key", Context.MODE_PRIVATE)
        val existing = prefs.getString("idx_k", null)
        if (!existing.isNullOrBlank()) {
            val decoded = runCatching { android.util.Base64.decode(existing, android.util.Base64.NO_WRAP) }.getOrNull()
            if (decoded != null && decoded.size == 32) return decoded
        }
        val created = ByteArray(32).also { SecureRandom().nextBytes(it) }
        // commit(), not apply(): if the process dies before an async write
        // flushes, the next launch mints a different key and every vault
        // index encrypted with this one becomes unreadable.
        prefs.edit().putString("idx_k", android.util.Base64.encodeToString(created, android.util.Base64.NO_WRAP)).commit()
        return created
    }

    private fun vaultIndexFile(workspaceTreeUri: String? = null): File =
        File(resolveVaultRoot(workspaceTreeUri), "locked_index.enc")

    fun isSecureFolderUnlocked(folderId: String): Boolean = unlockedVaultKeys.containsKey(folderId)

    fun getUnlockedVaultKeyCopy(folderId: String): ByteArray? = unlockedVaultKeys[folderId]?.copyOf()

    fun lockSecureFoldersAndWipeCache(folderIds: Set<String>? = null) {
        val keys = if (folderIds == null) unlockedVaultKeys.keys.toList() else folderIds.toList()
        keys.forEach { fid ->
            unlockedVaultKeys.remove(fid)?.let { Arrays.fill(it, 0.toByte()) }
        }
        // Wiping every vault_open_ cache when only SOME folders lock would
        // yank the working file of a still-unlocked folder's open editor.
        if (folderIds == null) {
            context.cacheDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("vault_open_")) {
                    VaultCryptoManager.secureWipeFile(file)
                }
            }
        }
    }

    suspend fun enableSecureLockOnFolder(
        folder: FolderEntity,
        pin: String,
        workspaceTreeUri: String? = null
    ): Pair<FolderEntity, String>? = withContext(Dispatchers.IO) {
        // Re-enabling on an already-secure folder would replace its wrapped
        // key record with a NEW key: every existing ciphertext (skipped
        // below as already-secure) would become permanently undecryptable.
        val liveFolder = db.folderDao().getById(folder.id) ?: return@withContext null
        if (liveFolder.isSecureLocked) return@withContext null
        val salt = VaultCryptoManager.generateSaltBase64()
        val recoveryKey = VaultCryptoManager.generateRecoveryKey()
        val folderKey = VaultCryptoManager.generateRandomAes256Key()
        val pinWrapKey = VaultCryptoManager.deriveKey256(pin, salt)
        val recWrapKey = VaultCryptoManager.deriveKey256(recoveryKey, salt)
        val wrappedByPin = VaultCryptoManager.wrapVaultKey(folderKey, pinWrapKey)
        val wrappedByRecovery = VaultCryptoManager.wrapVaultKey(folderKey, recWrapKey)
        val recHash = VaultCryptoManager.hashSecret(recoveryKey, salt)
        Arrays.fill(pinWrapKey, 0.toByte())
        Arrays.fill(recWrapKey, 0.toByte())

        val idxKey = getOrCreateVaultIndexKey()
        val vaultRoot = resolveVaultRoot(workspaceTreeUri)
        val idxFile = File(vaultRoot, "locked_index.enc")
        val currentIdx = VaultCryptoManager.loadVaultIndex(idxFile, idxKey)

        val allFolders = db.folderDao().getAllSnapshot()
        val byParent = allFolders.groupBy { it.parentId }
        val subtreeIds = mutableListOf<String>()
        val q = ArrayDeque<String>().apply { add(folder.id) }
        val seen = HashSet<String>()
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            if (!seen.add(cur)) continue
            subtreeIds.add(cur)
            byParent[cur]?.forEach { q.add(it.id) }
        }

        // Phase 1: encrypt everything to temp files. Nothing live is touched,
        // so any failure leaves the folder exactly as it was (previously a
        // mid-loop failure left earlier docs encrypted with no index entry:
        // permanent data loss). Already-secure docs (nested secure folder)
        // are left under their own key.
        data class Pending(val doc: DocumentEntity, val fid: String, val vaultItemId: String, val tmpEnc: File, val encFile: File)
        val pending = mutableListOf<Pending>()
        var phase1Ok = true
        for (fid in subtreeIds) {
            if (!phase1Ok) break
            for (doc in db.documentDao().getActiveDocumentsInFolderSnapshot(fid)) {
                if (doc.isSecureLocked) continue
                val plainFile = File(doc.filePath)
                if (!plainFile.exists()) { phase1Ok = false; break }
                val vaultItemId = UUID.randomUUID().toString()
                val encFile = File(vaultRoot, "$vaultItemId.enc")
                val tmpEnc = File(vaultRoot, "$vaultItemId.enc.tmp")
                if (!VaultCryptoManager.encryptFileStreaming(plainFile, tmpEnc, folderKey) ||
                    !tmpEnc.exists() || tmpEnc.length() == 0L
                ) {
                    runCatching { tmpEnc.delete() }
                    phase1Ok = false
                    break
                }
                pending.add(Pending(doc, fid, vaultItemId, tmpEnc, encFile))
            }
        }
        if (!phase1Ok) {
            pending.forEach { runCatching { it.tmpEnc.delete() } }
            Arrays.fill(folderKey, 0.toByte())
            return@withContext null
        }

        // Phase 2: save the index FIRST (with the wrapped key), only then
        // commit files + DB rows and wipe plaintext. If the index cannot be
        // saved, abort with plaintext untouched.
        val now = System.currentTimeMillis()
        val newEntries = currentIdx.entries.toMutableList()
        pending.forEach { pen ->
            newEntries.removeAll { it.documentId == pen.doc.id }
            newEntries.add(
                VaultIndexEntry(
                    documentId = pen.doc.id,
                    folderId = pen.fid,
                    vaultItemId = pen.vaultItemId,
                    encryptedFileName = pen.encFile.name,
                    originalName = pen.doc.name,
                    mimeType = pen.doc.mimeType,
                    sourceFormat = pen.doc.sourceFormat,
                    pageCount = pen.doc.pageCount,
                    sizeBytes = pen.doc.sizeBytes,
                    originalDiskPath = pen.doc.resolvedPath,
                    createdAt = pen.doc.createdAt,
                    updatedAt = now
                )
            )
        }
        val newFolderKeys = currentIdx.folderKeys.filterNot { it.folderId == folder.id } + VaultFolderKeyRecord(
            folderId = folder.id,
            saltBase64 = salt,
            wrappedByPinBase64 = wrappedByPin,
            wrappedByRecoveryBase64 = wrappedByRecovery,
            recoveryHashHex = recHash
        )
        if (!VaultCryptoManager.saveVaultIndex(
                idxFile,
                currentIdx.copy(entries = newEntries, folderKeys = newFolderKeys),
                idxKey
            )
        ) {
            pending.forEach { runCatching { it.tmpEnc.delete() } }
            Arrays.fill(folderKey, 0.toByte())
            return@withContext null
        }
        val committedPens = mutableListOf<Pending>()
        var anyCommitFailed = false
        for (pen in pending) {
            val committed = commitTmpFile(pen.tmpEnc, pen.encFile)
            // Ciphertext not safely in place: leave this doc's plaintext and
            // DB row exactly as they were instead of wiping the only copy.
            if (!committed) { anyCommitFailed = true; continue }
            committedPens.add(pen)
        }
        if (anyCommitFailed) {
            // Roll back: a half-encrypted folder (some plaintext docs left
            // in a folder about to be marked secure, index entries pointing
            // at missing ciphertext) is worse than not locking at all.
            committedPens.forEach { runCatching { VaultCryptoManager.secureWipeFile(it.encFile) } }
            pending.forEach { runCatching { it.tmpEnc.delete() } }
            VaultCryptoManager.saveVaultIndex(idxFile, currentIdx, idxKey)
            Arrays.fill(folderKey, 0.toByte())
            return@withContext null
        }
        for (pen in committedPens) {
            // Plaintext thumbnail/draft would leak the first page: wipe them.
            pen.doc.thumbPath?.let { runCatching { VaultCryptoManager.secureWipeFile(File(it)) } }
            clearCrashDraft(pen.doc.id)
            db.documentDao().update(
                pen.doc.copy(
                    filePath = pen.encFile.absolutePath,
                    thumbPath = null,
                    isSecureLocked = true,
                    vaultItemId = pen.vaultItemId,
                    updatedAt = now
                )
            )
            db.trackedFileDao().deleteById(pen.doc.id)
            VaultCryptoManager.secureWipeFile(File(pen.doc.filePath))
        }
        val updatedFolder = folder.copy(
            isLocked = true,
            lockMode = "SECURE",
            isSecureLocked = true,
            lockSalt = salt,
            recoveryKeyHash = recHash,
            updatedAt = now
        )
        db.folderDao().update(updatedFolder)
        Arrays.fill(folderKey, 0.toByte())
        updatedFolder to recoveryKey
    }

    suspend fun unlockSecureFolderWithSecret(
        folderId: String,
        secret: String,
        isRecoveryKey: Boolean,
        workspaceTreeUri: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val idxKey = getOrCreateVaultIndexKey()
        val idx = VaultCryptoManager.loadVaultIndex(vaultIndexFile(workspaceTreeUri), idxKey)
        val rec = idx.folderKeys.find { it.folderId == folderId } ?: return@withContext false
        if (isRecoveryKey) {
            val hash = VaultCryptoManager.hashSecret(secret, rec.saltBase64)
            if (hash != rec.recoveryHashHex) return@withContext false
        }
        val wrapKey = VaultCryptoManager.deriveKey256(secret, rec.saltBase64)
        val unwrapped = try {
            val blob = if (isRecoveryKey) rec.wrappedByRecoveryBase64 else rec.wrappedByPinBase64
            VaultCryptoManager.unwrapVaultKey(blob, wrapKey)
        } finally {
            Arrays.fill(wrapKey, 0.toByte())
        } ?: return@withContext false
        unlockedVaultKeys[folderId] = unwrapped
        runCatching { migrateLegacyVaultFiles(workspaceTreeUri) }
        true
    }

    suspend fun decryptSecureDocToCache(
        doc: DocumentEntity,
        owningSecureFolderId: String
    ): File? = withContext(Dispatchers.IO) {
        val key = unlockedVaultKeys[owningSecureFolderId] ?: return@withContext null
        val encFile = File(doc.filePath)
        if (!encFile.exists()) return@withContext null
        val cacheOut = File(context.cacheDir, "vault_open_${doc.id}.pdf")
        val ok = VaultCryptoManager.decryptFileStreaming(encFile, cacheOut, key)
        if (ok && cacheOut.exists() && cacheOut.length() > 0L) cacheOut else null
    }

    suspend fun reencryptSecureDocFromCache(
        doc: DocumentEntity,
        plainWorkingFile: File,
        owningSecureFolderId: String,
        workspaceTreeUri: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val key = unlockedVaultKeys[owningSecureFolderId] ?: return@withContext false
        val vaultRoot = resolveVaultRoot(workspaceTreeUri)
        val vaultId = doc.vaultItemId ?: UUID.randomUUID().toString()
        val encFile = File(vaultRoot, "$vaultId.enc")
        // Encrypt to a temp file first: writing straight over the live
        // ciphertext meant a mid-write failure destroyed the only copy.
        val tmpEnc = File(vaultRoot, "$vaultId.enc.tmp")
        val ok = VaultCryptoManager.encryptFileStreaming(plainWorkingFile, tmpEnc, key) &&
            tmpEnc.exists() && tmpEnc.length() > 0L
        if (!ok) {
            runCatching { tmpEnc.delete() }
            return@withContext false
        }
        val idxKey = getOrCreateVaultIndexKey()
        val idxFile = vaultIndexFile(workspaceTreeUri)
        val idx = VaultCryptoManager.loadVaultIndex(idxFile, idxKey)
        val now = System.currentTimeMillis()
        val updatedEntries = idx.entries.filterNot { it.documentId == doc.id } + VaultIndexEntry(
            documentId = doc.id,
            folderId = doc.folderId ?: owningSecureFolderId,
            vaultItemId = vaultId,
            encryptedFileName = encFile.name,
            originalName = doc.name,
            mimeType = doc.mimeType,
            sourceFormat = doc.sourceFormat,
            pageCount = doc.pageCount,
            sizeBytes = plainWorkingFile.length(),
            originalDiskPath = doc.resolvedPath,
            createdAt = doc.createdAt,
            updatedAt = now
        )
        if (!VaultCryptoManager.saveVaultIndex(idxFile, idx.copy(entries = updatedEntries), idxKey)) {
            runCatching { tmpEnc.delete() }
            return@withContext false
        }
        if (!commitTmpFile(tmpEnc, encFile)) return@withContext false
        // A plaintext thumbnail/draft of a now-secure doc must not survive.
        doc.thumbPath?.let { runCatching { VaultCryptoManager.secureWipeFile(File(it)) } }
        clearCrashDraft(doc.id)
        db.documentDao().update(
            doc.copy(
                filePath = encFile.absolutePath,
                thumbPath = null,
                folderId = validFolderId(doc.folderId),
                isSecureLocked = true,
                vaultItemId = vaultId,
                sizeBytes = plainWorkingFile.length(),
                updatedAt = now
            )
        )
        true
    }

    suspend fun disableSecureLockOnFolder(
        folder: FolderEntity,
        workspaceTreeUri: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val key = unlockedVaultKeys[folder.id] ?: return@withContext false
        val idxKey = getOrCreateVaultIndexKey()
        val vaultRoot = resolveVaultRoot(workspaceTreeUri)
        val idxFile = File(vaultRoot, "locked_index.enc")
        val idx = VaultCryptoManager.loadVaultIndex(idxFile, idxKey)
        val allFolders = db.folderDao().getAllSnapshot()
        val byParent = allFolders.groupBy { it.parentId }
        val subtreeIds = mutableListOf<String>()
        val q = ArrayDeque<String>().apply { add(folder.id) }
        val seen = HashSet<String>()
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            if (!seen.add(cur)) continue
            subtreeIds.add(cur)
            byParent[cur]?.forEach { q.add(it.id) }
        }
        // Phase 1: decrypt everything to temp files and verify. Previously a
        // failed decrypt still wiped the ciphertext: permanent loss.
        data class Pending(val doc: DocumentEntity, val tmpPlain: File, val plainOut: File)
        val pending = mutableListOf<Pending>()
        val subtreeDocIds = HashSet<String>()
        var phase1Ok = true
        for (fid in subtreeIds) {
            if (!phase1Ok) break
            for (doc in db.documentDao().getActiveDocumentsInFolderSnapshot(fid)) {
                subtreeDocIds.add(doc.id)
                if (!doc.isSecureLocked) continue
                // Only docs owned by THIS folder's key: nested secure folders
                // keep their own encryption.
                val entry = idx.entries.find { it.documentId == doc.id }
                val owningFolderId = entry?.folderId
                val ownedHere = owningFolderId == null || owningFolderId in subtreeIds &&
                    allFolders.none { it.id == owningFolderId && it.isSecureLocked && it.id != folder.id }
                if (!ownedHere) continue
                val encFile = File(doc.filePath)
                if (!encFile.exists()) { phase1Ok = false; break }
                val plainOut = File(documentsDir, "${doc.id}.pdf")
                val tmpPlain = File(documentsDir, "${doc.id}.pdf.dec.tmp")
                if (!VaultCryptoManager.decryptFileStreaming(encFile, tmpPlain, key) ||
                    !tmpPlain.exists() || tmpPlain.length() == 0L
                ) {
                    runCatching { tmpPlain.delete() }
                    phase1Ok = false
                    break
                }
                pending.add(Pending(doc, tmpPlain, plainOut))
            }
        }
        if (!phase1Ok) {
            pending.forEach { runCatching { it.tmpPlain.delete() } }
            return@withContext false
        }
        // Phase 2: commit.
        val decryptedDocIds = HashSet<String>()
        var anyCommitFailed = false
        for (pen in pending) {
            val committed = commitTmpFile(pen.tmpPlain, pen.plainOut)
            if (!committed) { anyCommitFailed = true; continue }
            val restored = pen.doc.copy(
                filePath = pen.plainOut.absolutePath,
                isSecureLocked = false,
                vaultItemId = null,
                sizeBytes = pen.plainOut.length(),
                updatedAt = System.currentTimeMillis()
            )
            db.documentDao().update(restored)
            // Only now that the DB points at the plaintext is the
            // ciphertext safe to wipe.
            VaultCryptoManager.secureWipeFile(File(pen.doc.filePath))
            syncTrackedFileForDocument(restored)
            decryptedDocIds.add(pen.doc.id)
        }
        if (anyCommitFailed) {
            // Some docs are still ciphertext under this folder's key.
            // Removing the key record / unlocking the folder here would
            // strand them forever. Keep key + lock; only drop the index
            // entries of docs that really decrypted, and report failure so
            // the user can retry (already-plain docs are skipped then).
            VaultCryptoManager.saveVaultIndex(
                idxFile,
                idx.copy(entries = idx.entries.filterNot { it.documentId in decryptedDocIds }),
                idxKey
            )
            return@withContext false
        }
        val indexSaved = VaultCryptoManager.saveVaultIndex(
            idxFile,
            idx.copy(
                entries = idx.entries.filterNot { it.documentId in decryptedDocIds },
                folderKeys = idx.folderKeys.filterNot { it.folderId == folder.id }
            ),
            idxKey
        )
        if (!indexSaved) return@withContext false
        lockSecureFoldersAndWipeCache(setOf(folder.id))
        db.folderDao().update(
            folder.copy(
                isLocked = false,
                lockMode = "SIMPLE",
                isSecureLocked = false,
                lockSalt = null,
                recoveryKeyHash = null,
                updatedAt = System.currentTimeMillis()
            )
        )
        true
    }

    suspend fun setFavorite(docId: String, favorite: Boolean) {
        db.documentDao().setFavorite(docId, favorite)
        db.documentDao().getById(docId)?.let { syncTrackedFileForDocument(it) }
    }

    /** Shift DB annotations at/after [insertPosition] by [count] pages. */
    suspend fun shiftAnnotationsForInsert(docId: String, insertPosition: Int, count: Int) =
        withContext(Dispatchers.IO) {
            if (count <= 0) return@withContext
            val anns = getPageAnnotations(docId)
            if (anns.none { it.pageIndex >= insertPosition }) return@withContext
            savePageAnnotations(
                docId,
                anns.map { if (it.pageIndex >= insertPosition) it.copy(pageIndex = it.pageIndex + count) else it }
            )
        }

    /** Decrypt one secure doc back to a plain working file (move-out). */
    suspend fun decryptSecureDocToPlain(
        doc: DocumentEntity,
        owningSecureFolderId: String,
        workspaceTreeUri: String? = null
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val key = unlockedVaultKeys[owningSecureFolderId] ?: return@withContext null
        val encFile = File(doc.filePath)
        if (!encFile.exists()) return@withContext null
        val plainOut = File(documentsDir, "${doc.id}.pdf")
        val tmp = File(documentsDir, "${doc.id}.pdf.dec.tmp")
        if (!VaultCryptoManager.decryptFileStreaming(encFile, tmp, key) ||
            !tmp.exists() || tmp.length() == 0L
        ) {
            runCatching { tmp.delete() }
            return@withContext null
        }
        if (!docExists(doc.id)) {
            runCatching { tmp.delete() }
            return@withContext null
        }
        if (!commitTmpFile(tmp, plainOut)) return@withContext null
        val restored = doc.copy(
            filePath = plainOut.absolutePath,
            folderId = validFolderId(doc.folderId),
            isSecureLocked = false,
            vaultItemId = null,
            sizeBytes = plainOut.length(),
            updatedAt = System.currentTimeMillis()
        )
        // DB first: removing the index entry before the row pointed at the
        // plaintext meant a failure in between stranded the doc (row still
        // secure, ciphertext about to be wiped, index entry gone). A stale
        // index entry after this point is harmless.
        db.documentDao().update(restored)
        val idxKey = getOrCreateVaultIndexKey()
        val idxFile = vaultIndexFile(workspaceTreeUri)
        val idx = VaultCryptoManager.loadVaultIndex(idxFile, idxKey)
        VaultCryptoManager.saveVaultIndex(
            idxFile,
            idx.copy(entries = idx.entries.filterNot { it.documentId == doc.id }),
            idxKey
        )
        // Ciphertext wiped only after DB no longer points at it.
        VaultCryptoManager.secureWipeFile(encFile)
        syncTrackedFileForDocument(restored)
        restored
    }

    suspend fun addBookmark(docId: String, pageIndex: Int, title: String) {
        if (!docExists(docId)) return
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
        val clean = name.trim().replace(Regex("\\s+"), " ").take(40)
        if (clean.isBlank() || !docExists(docId)) return
        // Reuse an existing tag of the same name instead of minting a
        // duplicate chip every time (tag filter then missed older docs).
        val existing = db.tagDao().getTagByName(clean)
        val tagId = existing?.id ?: UUID.randomUUID().toString().also { id ->
            db.tagDao().insertTag(TagEntity(id = id, name = clean, colorHex = colorHex))
        }
        db.tagDao().addTagToDocument(DocumentTagCrossRef(docId, tagId))
    }

    suspend fun attachExistingTag(docId: String, tagId: String) {
        // FK guard: a tag deleted while the picker was open must no-op.
        if (!docExists(docId) || db.tagDao().getTagById(tagId) == null) return
        db.tagDao().addTagToDocument(DocumentTagCrossRef(docId, tagId))
    }

    suspend fun removeTagFromDoc(docId: String, tagId: String) {
        db.tagDao().removeTagFromDocument(docId, tagId)
        db.tagDao().deleteOrphanTags()
    }

    suspend fun saveSignature(name: String, pointsJson: String, imagePath: String? = null) {
        db.extrasDao().insertSignature(
            SavedSignatureEntity(UUID.randomUUID().toString(), name, pointsJson, imagePath)
        )
    }

    suspend fun deleteSignature(id: String) = db.extrasDao().deleteSignature(id)

    suspend fun saveAudioNote(docId: String, pageIndex: Int, filePath: String, title: String, durationMs: Long) {
        if (!docExists(docId)) return
        db.extrasDao().insertAudioNote(
            AudioNoteEntity(UUID.randomUUID().toString(), docId, pageIndex, filePath, title, durationMs)
        )
    }

    suspend fun deleteAudioNote(note: AudioNoteEntity) = withContext(Dispatchers.IO) {
        runCatching { File(note.filePath).delete() }
        db.extrasDao().deleteAudioNote(note.id)
    }

    suspend fun saveFlashcard(docId: String, pageIndex: Int, question: String, answer: String) {
        if (!docExists(docId)) return
        db.extrasDao().insertFlashcard(
            FlashcardEntity(UUID.randomUUID().toString(), docId, pageIndex, question, answer)
        )
    }

    suspend fun updateFlashcard(card: FlashcardEntity) {
        if (docExists(card.documentId)) db.extrasDao().insertFlashcard(card)
    }
    suspend fun deleteFlashcard(id: String) = db.extrasDao().deleteFlashcard(id)

    suspend fun recordVersionSnapshot(
        doc: DocumentEntity,
        annotations: List<PageAnnotation>,
        label: String,
        maxKeep: Int
    ) = withContext(Dispatchers.IO) {
        val src = File(doc.filePath)
        // Secure doc: filePath is ciphertext; a "snapshot" of it restored
        // later would overwrite the live ciphertext behind the editor.
        if (doc.isSecureLocked || !src.exists() || !docExists(doc.id)) return@withContext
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
        val keep = maxKeep.coerceAtLeast(1)
        if (all.size > keep) {
            all.drop(keep).forEach { old ->
                runCatching { File(old.snapshotPath).delete() }
                db.extrasDao().deleteVersion(old.id)
            }
        }
    }

    suspend fun restoreVersionSnapshot(doc: DocumentEntity, snapshot: VersionSnapshotEntity): List<PageAnnotation> =
        withContext(Dispatchers.IO) {
            val snapFile = File(snapshot.snapshotPath)
            val target = File(doc.filePath)
            // Missing snapshot / wrong doc / secure doc: change NOTHING.
            // Previously annotations + pageCount were still replaced,
            // wiping current annotations for a file that never restored.
            if (doc.isSecureLocked || snapshot.documentId != doc.id ||
                !snapFile.exists() || snapFile.length() == 0L || !docExists(doc.id)
            ) {
                return@withContext getPageAnnotations(doc.id)
            }
            val tmpRestore = File(target.parentFile, ".restore_${doc.id}_${UUID.randomUUID()}.tmp")
            try {
                snapFile.copyTo(tmpRestore, overwrite = true)
                if (!com.example.pdf.PdfDocumentEngine.replaceFileAtomically(tmpRestore, target)) {
                    return@withContext getPageAnnotations(doc.id)
                }
            } finally {
                runCatching { tmpRestore.delete() }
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
        if (!docExists(docId)) return
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        db.extrasDao().insertStudySession(
            StudySessionEntity(UUID.randomUUID().toString(), docId, dateKey, pagesRead, durationSec)
        )
    }

    suspend fun saveOcrPageText(docId: String, pageIndex: Int, text: String) {
        if (!docExists(docId)) return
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
            // Rename replaces atomically; deleting the target first left a
            // crash window with no draft at all, and the result was ignored.
            if (!tmp.renameTo(target)) {
                val staging = File(draftsDir, "draft_$docId.json.staging")
                tmp.copyTo(staging, overwrite = true)
                if (!staging.renameTo(target)) staging.delete()
                tmp.delete()
            }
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

    // Global Unified Search (Section 17.3 #11) — excludes Secure Locked Vault items
    suspend fun globalSearch(query: String): List<GlobalSearchHit> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        // Escape LIKE wildcards so "%"/"_" in the query match literally.
        val likeQ = q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        val hits = mutableListOf<GlobalSearchHit>()
        val seenKeys = mutableSetOf<String>()

        db.documentDao().searchByNameOrNotes(likeQ).filterNot { it.isSecureLocked }.forEach { doc ->
            val src = if (doc.name.contains(q, ignoreCase = true)) "TITLE" else "NOTE"
            val snippet = if (src == "TITLE") doc.name else doc.notes.take(120)
            if (seenKeys.add("${doc.id}_$src")) {
                hits.add(GlobalSearchHit(doc, null, snippet, src))
            }
        }

        db.tagDao().searchDocumentIdsByTag(likeQ).forEach { docId ->
            db.documentDao().getById(docId)?.takeIf { it.deletedAt == null && !it.isSecureLocked }?.let { doc ->
                if (seenKeys.add("${doc.id}_TAG")) {
                    hits.add(GlobalSearchHit(doc, null, "#$q", "TAG"))
                }
            }
        }

        db.extrasDao().searchOcr(likeQ).forEach { ocr ->
            db.documentDao().getById(ocr.documentId)?.takeIf { it.deletedAt == null && !it.isSecureLocked }?.let { doc ->
                val idx = ocr.extractedText.indexOf(q, ignoreCase = true).coerceAtLeast(0)
                val start = (idx - 30).coerceAtLeast(0)
                val end = (idx + 80).coerceAtMost(ocr.extractedText.length)
                val snippet = ocr.extractedText.substring(start, end).replace("\n", " ")
                if (seenKeys.add("${doc.id}_OCR_${ocr.pageIndex}")) {
                    hits.add(GlobalSearchHit(doc, ocr.pageIndex, snippet, "OCR"))
                }
            }
        }

        db.annotationDao().searchAll(likeQ).forEach { annEntity ->
            val ann = runCatching { json.decodeFromString<PageAnnotation>(annEntity.geometryJson) }.getOrNull()
            if (ann != null && ann.text.contains(q, ignoreCase = true)) {
                db.documentDao().getById(annEntity.documentId)?.takeIf { it.deletedAt == null && !it.isSecureLocked }?.let { doc ->
                    if (seenKeys.add("${doc.id}_ANN_${ann.pageIndex}_${ann.id}")) {
                        hits.add(GlobalSearchHit(doc, ann.pageIndex, ann.text.take(120), "COMMENT"))
                    }
                }
            }
        }
        hits.take(200)
    }

    suspend fun findPotentialDuplicates(): List<List<DocumentEntity>> = withContext(Dispatchers.IO) {
        // Same size+pageCount is NOT a duplicate. Group by content hash
        // (stored lastSavedHash, computed when missing) so only truly
        // identical files are reported.
        val docs = db.documentDao().getAllActiveSnapshot().filter { !it.isSecureLocked && it.sizeBytes > 0 }
        docs.groupBy { doc ->
            // Hash the file as it is now: lastSavedHash goes stale when the
            // file changes outside a save, which flagged different files.
            runCatching { com.example.pdf.PdfDocumentEngine.sha256Hex(File(doc.filePath)) }.getOrNull()
                ?: "unhashable_${doc.id}"
        }.values.filter { it.size > 1 }
    }

    fun calculateStorageUsageBytes(): Map<String, Long> {
        fun dirSize(dir: File): Long = runCatching { dir.walkTopDown().maxDepth(8).filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
        return mapOf(
            "documents" to dirSize(documentsDir),
            "versions" to dirSize(versionsDir),
            "backups" to dirSize(backupsDir),
            "media" to (dirSize(mediaDir) + dirSize(audioDir)),
            "cache" to dirSize(context.cacheDir)
        )
    }

    fun clearRenderAndTempCache(protectedDocIds: Set<String> = emptySet()) {
        val now = System.currentTimeMillis()
        context.cacheDir.listFiles()?.forEach { f ->
            // Never yank the working files of a document open in the editor.
            if (protectedDocIds.any { id ->
                    f.name == "vault_open_$id.pdf" || f.name == "clean_render_$id.pdf"
                }
            ) return@forEach
            // Never yank a file an in-flight save/export just created.
            if (now - f.lastModified() < 60_000L) return@forEach
            if (f.name.startsWith("vault_open_") || f.name.startsWith("temp_save")) {
                // Decrypted secure plaintext: overwrite, don't just unlink.
                if (f.isFile) VaultCryptoManager.secureWipeFile(f) else f.deleteRecursively()
            } else {
                f.deleteRecursively()
            }
        }
    }
}
