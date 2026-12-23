package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class DocumentOrigin {
    WORKSPACE,
    OPEN_WITH,
    IMPORTED
}

enum class TrackedOrigin {
    SYNCED,
    EXTERNAL
}

@Entity(
    tableName = "tracked_files",
    foreignKeys = [ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)],

    indices = [
        Index("documentId"),
        Index("originKind"),
        Index("isMissing"),
        Index("lastOpenedAt"),
        Index("realPath")
    ]
)
data class TrackedFileEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val name: String,
    val originKind: String = TrackedOrigin.SYNCED.name,
    val realPath: String? = null,
    val contentUri: String? = null,
    val safDocumentUri: String? = null,
    val mimeType: String = "application/pdf",
    val syncEngine: String = "App Storage",
    val pageCount: Int = 1,
    val sizeBytes: Long = 0L,
    val diskLastModified: Long = 0L,
    val isMissing: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "folders",
    foreignKeys = [ForeignKey(entity = FolderEntity::class, parentColumns = ["id"], childColumns = ["parentId"], onDelete = ForeignKey.SET_NULL)],

    indices = [Index("safTreeUri")]
)
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val parentId: String? = null,
    val colorHex: String = "#3B5BDB",
    val iconName: String = "folder",
    val iconColorHex: String = "#FFFFFF",
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val isLocked: Boolean = false,
    val lockMode: String = "SIMPLE",
    val isSecureLocked: Boolean = false,
    val lockSalt: String? = null,
    val recoveryKeyHash: String? = null,
    val vaultBiometricAllowed: Boolean = true,
    val safTreeUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "documents",
    foreignKeys = [ForeignKey(entity = FolderEntity::class, parentColumns = ["id"], childColumns = ["folderId"], onDelete = ForeignKey.SET_NULL)],

    indices = [Index("folderId"), Index("deletedAt"), Index("updatedAt"), Index("sourceKey"), Index("safDocumentUri")]
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val folderId: String? = null,
    val filePath: String,
    val originUri: String? = null,
    val sourceKey: String? = null,
    val resolvedPath: String? = null,
    val thumbPath: String? = null,
    val pageCount: Int = 1,
    val sizeBytes: Long = 0L,
    val isFavorite: Boolean = false,
    val isReadOnly: Boolean = false,
    val lastOpenedPage: Int = 0,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val notes: String = "",
    val reminderAt: Long? = null,
    val deletedAt: Long? = null,
    val originType: String = DocumentOrigin.WORKSPACE.name,
    val mimeType: String = "application/pdf",
    val sourceFormat: String = "PDF",
    val canWriteBack: Boolean = true,
    val lastSavedAt: Long? = null,
    val lastSavedHash: String? = null,
    val openedDiskLastModified: Long? = null,
    val draftPath: String? = null,
    val safDocumentUri: String? = null,
    val safLastModified: Long? = null,
    val driveFileId: String? = null,
    val driveLastHash: String? = null,
    val isSecureLocked: Boolean = false,
    val vaultItemId: String? = null,
    val lastSaveMs: Long? = null,
    val lastSaveWasIncremental: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "trash_entries",
    foreignKeys = [
        ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = FolderEntity::class, parentColumns = ["id"], childColumns = ["folderId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("documentId"), Index("folderId"), Index("expiresAt"), Index("deletedAt")]
)
data class TrashEntryEntity(
    @PrimaryKey val trashId: String,
    val documentId: String? = null,
    val folderId: String? = null,
    val originalName: String,
    val originalFolderId: String? = null,
    val originalRelativePath: String = "",
    val originalDiskPath: String? = null,
    val mimeType: String = "application/pdf",
    val sizeBytes: Long = 0L,
    val pageCount: Int = 1,
    val deletedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long,
    val isFolder: Boolean = false,
    val trashDirPath: String,
    val payloadJson: String = "{}"
)

@Entity(
    tableName = "annotations",
    foreignKeys = [ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)],

    indices = [Index("documentId"), Index("pageIndex")]
)
data class AnnotationEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val pageIndex: Int,
    val type: String,
    val geometryJson: String,
    val colorArgb: Int,
    val strokeWidth: Float,
    val opacity: Float,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)],

    indices = [Index("documentId")]
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val pageIndex: Int,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String = "#0D9488"
)

@Entity(
    tableName = "document_tags",
    foreignKeys = [
        ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TagEntity::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    primaryKeys = ["documentId", "tagId"],
    indices = [Index("tagId")]
)
data class DocumentTagCrossRef(
    val documentId: String,
    val tagId: String
)

@Entity(
    tableName = "folder_tags",
    foreignKeys = [
        ForeignKey(entity = FolderEntity::class, parentColumns = ["id"], childColumns = ["folderId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TagEntity::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    primaryKeys = ["folderId", "tagId"],
    indices = [Index("tagId")]
)
data class FolderTagCrossRef(
    val folderId: String,
    val tagId: String
)

@Entity(tableName = "pen_presets")
data class PenPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tool: String,
    val colorArgb: Int,
    val width: Float,
    val opacity: Float,
    val sortOrder: Int = 0
)

@Entity(tableName = "saved_signatures")
data class SavedSignatureEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pointsJson: String,
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audio_notes",
    foreignKeys = [ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)],

    indices = [Index("documentId"), Index("pageIndex")]
)
data class AudioNoteEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val pageIndex: Int,
    val filePath: String,
    val title: String,
    val durationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "flashcards",
    foreignKeys = [ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)],

    indices = [Index("documentId")]
)
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val pageIndex: Int,
    val question: String,
    val answer: String,
    val status: String = "NEW", // NEW, KNOWN, UNKNOWN
    val nextReviewAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "version_snapshots",
    foreignKeys = [ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)],

    indices = [Index("documentId")]
)
data class VersionSnapshotEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val snapshotPath: String,
    val annotationsJson: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val label: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "study_sessions",
    foreignKeys = [ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)]
)
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val dateKey: String, // yyyy-MM-dd
    val pagesRead: Int,
    val durationSeconds: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "page_ocr_text",
    foreignKeys = [ForeignKey(entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)],

    primaryKeys = ["documentId", "pageIndex"]
)
data class PageOcrEntity(
    val documentId: String,
    val pageIndex: Int,
    val extractedText: String,
    val updatedAt: Long = System.currentTimeMillis()
)
