package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Upsert
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AnnotationEntity
import com.example.data.local.entity.AudioNoteEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentTagCrossRef
import com.example.data.local.entity.FlashcardEntity
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.FolderTagCrossRef
import com.example.data.local.entity.PageOcrEntity
import com.example.data.local.entity.PenPresetEntity
import com.example.data.local.entity.SavedSignatureEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.TagEntity
import com.example.data.local.entity.TrackedFileEntity
import com.example.data.local.entity.TrashEntryEntity
import com.example.data.local.entity.VersionSnapshotEntity
import kotlinx.coroutines.flow.Flow

// NOTE: every insert here is @Upsert, never INSERT OR REPLACE. With the v7
// ForeignKeys, REPLACE deletes the conflicting parent row first, which fires
// ON DELETE CASCADE / SET NULL on children (replacing a folder orphaned its
// documents; replacing a document deleted its annotations). Upsert updates
// the row in place and leaves children untouched.
@Dao
interface FolderDao {
    @Query("SELECT * FROM folders WHERE parentId IS :parentId ORDER BY isPinned DESC, name COLLATE NOCASE ASC")
    fun getFoldersInParent(parentId: String?): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY isPinned DESC, name COLLATE NOCASE ASC")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAllSnapshot(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun getById(id: String): FolderEntity?

    @Query("SELECT * FROM folders WHERE safTreeUri = :safUri LIMIT 1")
    suspend fun getBySafTreeUri(safUri: String): FolderEntity?

    @Upsert
    suspend fun insert(folder: FolderEntity)

    @Update
    suspend fun update(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND folderId IS :folderId ORDER BY lastOpenedAt DESC, updatedAt DESC")
    fun getActiveDocumentsInFolder(folderId: String?): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND folderId IS :folderId")
    suspend fun getActiveDocumentsInFolderSnapshot(folderId: String?): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL")
    suspend fun getAllActiveSnapshot(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL ORDER BY lastOpenedAt DESC, updatedAt DESC")
    fun getAllActiveDocuments(): Flow<List<DocumentEntity>>

    // Fetch well past 20: locked-folder docs are filtered out in the UI, so a
    // hard LIMIT 20 here made Recent show fewer than 20 unlocked files.
    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND isSecureLocked = 0 ORDER BY lastOpenedAt DESC, updatedAt DESC LIMIT 100")
    fun getRecentDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND isFavorite = 1 AND isSecureLocked = 0 ORDER BY lastOpenedAt DESC, updatedAt DESC")
    fun getFavoriteDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun getDeletedDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun getById(id: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE id = :id")
    fun observeById(id: String): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE originUri = :uri AND deletedAt IS NULL ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getByOriginUri(uri: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE sourceKey = :key AND deletedAt IS NULL ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getBySourceKey(key: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE resolvedPath = :path AND deletedAt IS NULL ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getByResolvedPath(path: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE safDocumentUri = :safUri AND deletedAt IS NULL ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getBySafDocumentUri(safUri: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE safDocumentUri IS NOT NULL AND deletedAt IS NULL")
    suspend fun getAllSafLinked(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE name = :name AND sizeBytes = :sizeBytes AND pageCount = :pageCount AND deletedAt IS NULL ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getByMeta(name: String, sizeBytes: Long, pageCount: Int): DocumentEntity?

    @Upsert
    suspend fun insert(doc: DocumentEntity)

    @Update
    suspend fun update(doc: DocumentEntity)

    @Query("UPDATE documents SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET deletedAt = :timestamp WHERE id = :id")
    suspend fun softDelete(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: String)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("UPDATE documents SET folderId = NULL WHERE deletedAt IS NOT NULL AND folderId = :folderId")
    suspend fun clearFolderForDeletedDocsIn(folderId: String)

    @Query("UPDATE documents SET safDocumentUri = NULL, safLastModified = NULL WHERE safDocumentUri IS NOT NULL")
    suspend fun clearAllSafLinks()

    @Query("UPDATE documents SET safDocumentUri = NULL, safLastModified = NULL WHERE id = :id")
    suspend fun clearSafLink(id: String)

    @Query("SELECT * FROM documents WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun getExpiredDeleted(cutoff: Long): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND isSecureLocked = 0 AND (name LIKE '%' || :query || '%' ESCAPE '\\' OR notes LIKE '%' || :query || '%' ESCAPE '\\')")
    suspend fun searchByNameOrNotes(query: String): List<DocumentEntity>
}

@Dao
interface AnnotationDao {
    @Query("SELECT * FROM annotations WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt ASC")
    fun observeForDocument(docId: String): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getForDocument(docId: String): List<AnnotationEntity>

    @Query("SELECT * FROM annotations WHERE documentId = :docId AND geometryJson LIKE '%' || :query || '%' ESCAPE '\\'")
    suspend fun searchInDocument(docId: String, query: String): List<AnnotationEntity>

    @Query("SELECT * FROM annotations WHERE geometryJson LIKE '%' || :query || '%' ESCAPE '\\'")
    suspend fun searchAll(query: String): List<AnnotationEntity>

    @Upsert
    suspend fun insertAll(items: List<AnnotationEntity>)

    @Query("DELETE FROM annotations WHERE documentId = :docId")
    suspend fun deleteAllForDocument(docId: String)

    @Query("DELETE FROM annotations WHERE documentId = :docId AND pageIndex = :pageIndex")
    suspend fun deleteForPage(docId: String, pageIndex: Int)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE documentId = :docId ORDER BY pageIndex ASC")
    fun observeForDocument(docId: String): Flow<List<BookmarkEntity>>

    @Upsert
    suspend fun insert(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM bookmarks WHERE documentId = :docId")
    suspend fun deleteAllForDocument(docId: String)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE ASC")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT t.* FROM tags t INNER JOIN document_tags dt ON t.id = dt.tagId WHERE dt.documentId = :docId")
    fun observeTagsForDocument(docId: String): Flow<List<TagEntity>>

    @Query("SELECT * FROM document_tags")
    fun observeAllDocumentTagRefs(): Flow<List<DocumentTagCrossRef>>

    @Query("SELECT * FROM tags WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun getTagByName(name: String): TagEntity?

    @Query("SELECT * FROM tags WHERE id = :id LIMIT 1")
    suspend fun getTagById(id: String): TagEntity?

    @Query("DELETE FROM tags WHERE id NOT IN (SELECT tagId FROM document_tags) AND id NOT IN (SELECT tagId FROM folder_tags)")
    suspend fun deleteOrphanTags()

    @Upsert
    suspend fun insertTag(tag: TagEntity)

    @Upsert
    suspend fun addTagToDocument(ref: DocumentTagCrossRef)

    @Query("DELETE FROM document_tags WHERE documentId = :docId AND tagId = :tagId")
    suspend fun removeTagFromDocument(docId: String, tagId: String)

    @Upsert
    suspend fun addTagToFolder(ref: FolderTagCrossRef)

    @Query("SELECT documentId FROM document_tags dt INNER JOIN tags t ON dt.tagId = t.id WHERE t.name LIKE '%' || :query || '%' ESCAPE '\\'")
    suspend fun searchDocumentIdsByTag(query: String): List<String>

    @Query("DELETE FROM document_tags WHERE documentId = :docId")
    suspend fun deleteAllForDocument(docId: String)

    @Query("DELETE FROM folder_tags WHERE folderId = :folderId")
    suspend fun deleteAllForFolder(folderId: String)

    @Query("DELETE FROM tags WHERE id = :tagId")
    suspend fun deleteTag(tagId: String)
}

@Dao
interface PenPresetDao {
    @Query("SELECT * FROM pen_presets ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<PenPresetEntity>>

    @Query("SELECT COUNT(*) FROM pen_presets")
    suspend fun count(): Int

    @Upsert
    suspend fun insert(preset: PenPresetEntity)

    @Upsert
    suspend fun insertAll(presets: List<PenPresetEntity>)

    @Query("DELETE FROM pen_presets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExtrasDao {
    // Signatures
    @Query("SELECT * FROM saved_signatures ORDER BY createdAt DESC")
    fun observeSignatures(): Flow<List<SavedSignatureEntity>>

    @Upsert
    suspend fun insertSignature(sig: SavedSignatureEntity)

    @Query("DELETE FROM saved_signatures WHERE id = :id")
    suspend fun deleteSignature(id: String)

    // Audio Notes
    @Query("SELECT * FROM audio_notes WHERE documentId = :docId ORDER BY createdAt DESC")
    fun observeAudioNotes(docId: String): Flow<List<AudioNoteEntity>>

    @Upsert
    suspend fun insertAudioNote(note: AudioNoteEntity)

    @Query("DELETE FROM audio_notes WHERE id = :id")
    suspend fun deleteAudioNote(id: String)

    // Flashcards
    @Query("SELECT * FROM flashcards ORDER BY nextReviewAt ASC")
    fun observeAllFlashcards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE documentId = :docId ORDER BY createdAt DESC")
    fun observeFlashcardsForDoc(docId: String): Flow<List<FlashcardEntity>>

    @Upsert
    suspend fun insertFlashcard(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: String)

    // Version Snapshots
    @Query("SELECT * FROM version_snapshots WHERE documentId = :docId ORDER BY createdAt DESC")
    fun observeVersions(docId: String): Flow<List<VersionSnapshotEntity>>

    @Query("SELECT * FROM version_snapshots WHERE documentId = :docId ORDER BY createdAt DESC")
    suspend fun getVersions(docId: String): List<VersionSnapshotEntity>

    @Upsert
    suspend fun insertVersion(v: VersionSnapshotEntity)

    @Query("DELETE FROM version_snapshots WHERE id = :id")
    suspend fun deleteVersion(id: String)

    // Study Sessions
    @Query("SELECT * FROM study_sessions ORDER BY createdAt DESC")
    fun observeStudySessions(): Flow<List<StudySessionEntity>>

    @Upsert
    suspend fun insertStudySession(session: StudySessionEntity)

    @Query("SELECT * FROM audio_notes WHERE documentId = :docId ORDER BY createdAt DESC")
    suspend fun getAudioNotesForDoc(docId: String): List<AudioNoteEntity>

    @Query("DELETE FROM audio_notes WHERE documentId = :docId")
    suspend fun deleteAudioNotesForDoc(docId: String)

    @Query("DELETE FROM flashcards WHERE documentId = :docId")
    suspend fun deleteFlashcardsForDoc(docId: String)

    @Query("DELETE FROM version_snapshots WHERE documentId = :docId")
    suspend fun deleteVersionsForDoc(docId: String)

    @Query("DELETE FROM page_ocr_text WHERE documentId = :docId")
    suspend fun deleteOcrForDoc(docId: String)

    // OCR Page Text
    @Upsert
    suspend fun upsertOcrText(ocr: PageOcrEntity)

    @Query("SELECT * FROM page_ocr_text WHERE documentId = :docId ORDER BY pageIndex ASC")
    suspend fun getOcrForDocument(docId: String): List<PageOcrEntity>

    @Query("SELECT * FROM page_ocr_text WHERE extractedText LIKE '%' || :query || '%' ESCAPE '\\'")
    suspend fun searchOcr(query: String): List<PageOcrEntity>
}

@Dao
interface TrackedFileDao {
    @Query("SELECT * FROM tracked_files ORDER BY lastOpenedAt DESC, updatedAt DESC")
    fun observeAll(): Flow<List<TrackedFileEntity>>

    @Query("SELECT * FROM tracked_files ORDER BY lastOpenedAt DESC LIMIT 20")
    fun observeRecentTop20(): Flow<List<TrackedFileEntity>>

    @Query("SELECT * FROM tracked_files WHERE originKind = :originKind ORDER BY updatedAt DESC")
    fun observeByOrigin(originKind: String): Flow<List<TrackedFileEntity>>

    @Query("SELECT COUNT(*) FROM tracked_files WHERE isMissing = 1")
    fun observeMissingCount(): Flow<Int>

    @Query("SELECT * FROM tracked_files WHERE id = :id")
    suspend fun getById(id: String): TrackedFileEntity?

    @Query("SELECT * FROM tracked_files")
    suspend fun getAllSnapshot(): List<TrackedFileEntity>

    @Upsert
    suspend fun upsert(item: TrackedFileEntity)

    @Upsert
    suspend fun upsertAll(items: List<TrackedFileEntity>)

    @Query("UPDATE tracked_files SET isMissing = :missing, updatedAt = :updatedAt WHERE id = :id")
    suspend fun markMissing(id: String, missing: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM tracked_files WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TrashDao {
    @Query("SELECT * FROM trash_entries ORDER BY deletedAt DESC")
    fun observeAll(): Flow<List<TrashEntryEntity>>

    @Query("SELECT * FROM trash_entries ORDER BY deletedAt DESC")
    suspend fun getAllSnapshot(): List<TrashEntryEntity>

    @Query("SELECT * FROM trash_entries WHERE trashId = :trashId LIMIT 1")
    suspend fun getById(trashId: String): TrashEntryEntity?

    @Query("SELECT * FROM trash_entries WHERE documentId = :docId LIMIT 1")
    suspend fun getByDocumentId(docId: String): TrashEntryEntity?

    @Upsert
    suspend fun insert(entry: TrashEntryEntity)

    @Query("DELETE FROM trash_entries WHERE trashId = :trashId")
    suspend fun deleteById(trashId: String)

    @Query("SELECT * FROM trash_entries WHERE expiresAt < :now")
    suspend fun getExpired(now: Long): List<TrashEntryEntity>

    @Query("DELETE FROM trash_entries")
    suspend fun clearAll()
}
