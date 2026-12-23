package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AnnotationDao
import com.example.data.local.dao.BookmarkDao
import com.example.data.local.dao.DocumentDao
import com.example.data.local.dao.ExtrasDao
import com.example.data.local.dao.FolderDao
import com.example.data.local.dao.PenPresetDao
import com.example.data.local.dao.TagDao
import com.example.data.local.dao.TrackedFileDao
import com.example.data.local.dao.TrashDao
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

@Database(
    entities = [
        FolderEntity::class,
        DocumentEntity::class,
        AnnotationEntity::class,
        BookmarkEntity::class,
        TagEntity::class,
        DocumentTagCrossRef::class,
        FolderTagCrossRef::class,
        PenPresetEntity::class,
        SavedSignatureEntity::class,
        AudioNoteEntity::class,
        FlashcardEntity::class,
        VersionSnapshotEntity::class,
        StudySessionEntity::class,
        PageOcrEntity::class,
        TrackedFileEntity::class,
        TrashEntryEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun documentDao(): DocumentDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun tagDao(): TagDao
    abstract fun penPresetDao(): PenPresetDao
    abstract fun extrasDao(): ExtrasDao
    abstract fun trackedFileDao(): TrackedFileDao
    abstract fun trashDao(): TrashDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null


        /** ALTER ADD COLUMN that tolerates a partially-applied earlier migration. */
        private fun addColumnIfMissing(db: SupportSQLiteDatabase, table: String, column: String, sql: String) {
            val exists = runCatching {
                db.query("PRAGMA table_info($table)").use { c ->
                    val idx = c.getColumnIndex("name")
                    var found = false
                    while (c.moveToNext()) {
                        if (idx >= 0 && c.getString(idx) == column) found = true
                    }
                    found
                }
            }.getOrDefault(false)
            if (!exists) db.execSQL(sql)
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "documents", "sourceKey", "ALTER TABLE documents ADD COLUMN sourceKey TEXT")
                addColumnIfMissing(db, "documents", "resolvedPath", "ALTER TABLE documents ADD COLUMN resolvedPath TEXT")
                addColumnIfMissing(db, "documents", "thumbPath", "ALTER TABLE documents ADD COLUMN thumbPath TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_documents_sourceKey ON documents(sourceKey)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "folders", "safTreeUri", "ALTER TABLE folders ADD COLUMN safTreeUri TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_folders_safTreeUri ON folders(safTreeUri)")

                addColumnIfMissing(db, "documents", "originType", "ALTER TABLE documents ADD COLUMN originType TEXT NOT NULL DEFAULT 'WORKSPACE'")
                addColumnIfMissing(db, "documents", "mimeType", "ALTER TABLE documents ADD COLUMN mimeType TEXT NOT NULL DEFAULT 'application/pdf'")
                addColumnIfMissing(db, "documents", "canWriteBack", "ALTER TABLE documents ADD COLUMN canWriteBack INTEGER NOT NULL DEFAULT 1")
                addColumnIfMissing(db, "documents", "lastSavedAt", "ALTER TABLE documents ADD COLUMN lastSavedAt INTEGER")
                addColumnIfMissing(db, "documents", "lastSavedHash", "ALTER TABLE documents ADD COLUMN lastSavedHash TEXT")
                addColumnIfMissing(db, "documents", "draftPath", "ALTER TABLE documents ADD COLUMN draftPath TEXT")
                addColumnIfMissing(db, "documents", "safDocumentUri", "ALTER TABLE documents ADD COLUMN safDocumentUri TEXT")
                addColumnIfMissing(db, "documents", "safLastModified", "ALTER TABLE documents ADD COLUMN safLastModified INTEGER")
                addColumnIfMissing(db, "documents", "driveFileId", "ALTER TABLE documents ADD COLUMN driveFileId TEXT")
                addColumnIfMissing(db, "documents", "driveLastHash", "ALTER TABLE documents ADD COLUMN driveLastHash TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_documents_safDocumentUri ON documents(safDocumentUri)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "folders", "iconColorHex", "ALTER TABLE folders ADD COLUMN iconColorHex TEXT NOT NULL DEFAULT '#FFFFFF'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tracked_files` (
                        `id` TEXT NOT NULL,
                        `documentId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `originKind` TEXT NOT NULL,
                        `realPath` TEXT,
                        `contentUri` TEXT,
                        `safDocumentUri` TEXT,
                        `mimeType` TEXT NOT NULL,
                        `syncEngine` TEXT NOT NULL,
                        `pageCount` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `diskLastModified` INTEGER NOT NULL,
                        `isMissing` INTEGER NOT NULL,
                        `lastOpenedAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_documentId` ON `tracked_files` (`documentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_originKind` ON `tracked_files` (`originKind`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_isMissing` ON `tracked_files` (`isMissing`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_lastOpenedAt` ON `tracked_files` (`lastOpenedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_realPath` ON `tracked_files` (`realPath`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "folders", "lockMode", "ALTER TABLE folders ADD COLUMN lockMode TEXT NOT NULL DEFAULT 'SIMPLE'")
                addColumnIfMissing(db, "folders", "isSecureLocked", "ALTER TABLE folders ADD COLUMN isSecureLocked INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "folders", "lockSalt", "ALTER TABLE folders ADD COLUMN lockSalt TEXT")
                addColumnIfMissing(db, "folders", "recoveryKeyHash", "ALTER TABLE folders ADD COLUMN recoveryKeyHash TEXT")
                addColumnIfMissing(db, "folders", "vaultBiometricAllowed", "ALTER TABLE folders ADD COLUMN vaultBiometricAllowed INTEGER NOT NULL DEFAULT 1")

                addColumnIfMissing(db, "documents", "sourceFormat", "ALTER TABLE documents ADD COLUMN sourceFormat TEXT NOT NULL DEFAULT 'PDF'")
                addColumnIfMissing(db, "documents", "openedDiskLastModified", "ALTER TABLE documents ADD COLUMN openedDiskLastModified INTEGER")
                addColumnIfMissing(db, "documents", "isSecureLocked", "ALTER TABLE documents ADD COLUMN isSecureLocked INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "documents", "vaultItemId", "ALTER TABLE documents ADD COLUMN vaultItemId TEXT")
                addColumnIfMissing(db, "documents", "lastSaveMs", "ALTER TABLE documents ADD COLUMN lastSaveMs INTEGER")
                addColumnIfMissing(db, "documents", "lastSaveWasIncremental", "ALTER TABLE documents ADD COLUMN lastSaveWasIncremental INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trash_entries` (
                        `trashId` TEXT NOT NULL,
                        `documentId` TEXT,
                        `folderId` TEXT,
                        `originalName` TEXT NOT NULL,
                        `originalFolderId` TEXT,
                        `originalRelativePath` TEXT NOT NULL,
                        `originalDiskPath` TEXT,
                        `mimeType` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `pageCount` INTEGER NOT NULL,
                        `deletedAt` INTEGER NOT NULL,
                        `expiresAt` INTEGER NOT NULL,
                        `isFolder` INTEGER NOT NULL,
                        `trashDirPath` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        PRIMARY KEY(`trashId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_entries_documentId` ON `trash_entries` (`documentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_entries_folderId` ON `trash_entries` (`folderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_entries_expiresAt` ON `trash_entries` (`expiresAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_entries_deletedAt` ON `trash_entries` (`deletedAt`)")
            }
        }

        // v7: real ForeignKeys (cascade for document-owned rows, SET NULL for
        // folder links). SQLite cannot add FKs via ALTER, so each affected
        // table is recreated; orphan rows are cleaned first so the copy
        // cannot fail on dangling references.
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runCatching { db.execSQL("UPDATE folders SET parentId = NULL WHERE parentId IS NOT NULL AND (parentId = id OR parentId NOT IN (SELECT id FROM folders))") }
                runCatching { db.execSQL("UPDATE documents SET folderId = NULL WHERE folderId IS NOT NULL AND folderId NOT IN (SELECT id FROM folders)") }
                runCatching { db.execSQL("UPDATE trash_entries SET documentId = NULL WHERE documentId IS NOT NULL AND documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("UPDATE trash_entries SET folderId = NULL WHERE folderId IS NOT NULL AND folderId NOT IN (SELECT id FROM folders)") }
                runCatching { db.execSQL("DELETE FROM tracked_files WHERE documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("DELETE FROM annotations WHERE documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("DELETE FROM bookmarks WHERE documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("DELETE FROM audio_notes WHERE documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("DELETE FROM flashcards WHERE documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("DELETE FROM version_snapshots WHERE documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("DELETE FROM study_sessions WHERE documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("DELETE FROM page_ocr_text WHERE documentId NOT IN (SELECT id FROM documents)") }
                runCatching { db.execSQL("DELETE FROM document_tags WHERE documentId NOT IN (SELECT id FROM documents) OR tagId NOT IN (SELECT id FROM tags)") }
                runCatching { db.execSQL("DELETE FROM folder_tags WHERE folderId NOT IN (SELECT id FROM folders) OR tagId NOT IN (SELECT id FROM tags)") }
                db.execSQL("CREATE TABLE IF NOT EXISTS `folders_new` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `parentId` TEXT, `colorHex` TEXT NOT NULL, `iconName` TEXT NOT NULL, `iconColorHex` TEXT NOT NULL, `isPinned` INTEGER NOT NULL, `isLocked` INTEGER NOT NULL, `lockMode` TEXT NOT NULL, `isSecureLocked` INTEGER NOT NULL, `lockSalt` TEXT, `recoveryKeyHash` TEXT, `vaultBiometricAllowed` INTEGER NOT NULL, `safTreeUri` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`parentId`) REFERENCES `folders_new`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                // Self-FK: insert with NULL parent first (child rows may come
                // before parents), then restore parentId from the old table.
                // Referencing old `folders` would SET NULL every parentId on DROP.
                db.execSQL("INSERT OR IGNORE INTO `folders_new` (`id`, `name`, `parentId`, `colorHex`, `iconName`, `iconColorHex`, `isPinned`, `isLocked`, `lockMode`, `isSecureLocked`, `lockSalt`, `recoveryKeyHash`, `vaultBiometricAllowed`, `safTreeUri`, `createdAt`, `updatedAt`) SELECT `id`, `name`, NULL, `colorHex`, `iconName`, `iconColorHex`, `isPinned`, `isLocked`, `lockMode`, `isSecureLocked`, `lockSalt`, `recoveryKeyHash`, `vaultBiometricAllowed`, `safTreeUri`, `createdAt`, `updatedAt` FROM `folders`")
                db.execSQL("UPDATE `folders_new` SET `parentId` = (SELECT `parentId` FROM `folders` WHERE `folders`.`id` = `folders_new`.`id`)")
                db.execSQL("DROP TABLE `folders`")
                db.execSQL("ALTER TABLE `folders_new` RENAME TO `folders`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_folders_safTreeUri` ON `folders` (`safTreeUri`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `documents_new` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `folderId` TEXT, `filePath` TEXT NOT NULL, `originUri` TEXT, `sourceKey` TEXT, `resolvedPath` TEXT, `thumbPath` TEXT, `pageCount` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `isReadOnly` INTEGER NOT NULL, `lastOpenedPage` INTEGER NOT NULL, `lastOpenedAt` INTEGER NOT NULL, `notes` TEXT NOT NULL, `reminderAt` INTEGER, `deletedAt` INTEGER, `originType` TEXT NOT NULL, `mimeType` TEXT NOT NULL, `sourceFormat` TEXT NOT NULL, `canWriteBack` INTEGER NOT NULL, `lastSavedAt` INTEGER, `lastSavedHash` TEXT, `openedDiskLastModified` INTEGER, `draftPath` TEXT, `safDocumentUri` TEXT, `safLastModified` INTEGER, `driveFileId` TEXT, `driveLastHash` TEXT, `isSecureLocked` INTEGER NOT NULL, `vaultItemId` TEXT, `lastSaveMs` INTEGER, `lastSaveWasIncremental` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("INSERT OR IGNORE INTO `documents_new` (`id`, `name`, `folderId`, `filePath`, `originUri`, `sourceKey`, `resolvedPath`, `thumbPath`, `pageCount`, `sizeBytes`, `isFavorite`, `isReadOnly`, `lastOpenedPage`, `lastOpenedAt`, `notes`, `reminderAt`, `deletedAt`, `originType`, `mimeType`, `sourceFormat`, `canWriteBack`, `lastSavedAt`, `lastSavedHash`, `openedDiskLastModified`, `draftPath`, `safDocumentUri`, `safLastModified`, `driveFileId`, `driveLastHash`, `isSecureLocked`, `vaultItemId`, `lastSaveMs`, `lastSaveWasIncremental`, `createdAt`, `updatedAt`) SELECT `id`, `name`, `folderId`, `filePath`, `originUri`, `sourceKey`, `resolvedPath`, `thumbPath`, `pageCount`, `sizeBytes`, `isFavorite`, `isReadOnly`, `lastOpenedPage`, `lastOpenedAt`, `notes`, `reminderAt`, `deletedAt`, `originType`, `mimeType`, `sourceFormat`, `canWriteBack`, `lastSavedAt`, `lastSavedHash`, `openedDiskLastModified`, `draftPath`, `safDocumentUri`, `safLastModified`, `driveFileId`, `driveLastHash`, `isSecureLocked`, `vaultItemId`, `lastSaveMs`, `lastSaveWasIncremental`, `createdAt`, `updatedAt` FROM `documents`")
                db.execSQL("DROP TABLE `documents`")
                db.execSQL("ALTER TABLE `documents_new` RENAME TO `documents`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_folderId` ON `documents` (`folderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_deletedAt` ON `documents` (`deletedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_updatedAt` ON `documents` (`updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_sourceKey` ON `documents` (`sourceKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_safDocumentUri` ON `documents` (`safDocumentUri`)")
                // tracked_files recreated only after documents: creating it
                // earlier would let DROP TABLE documents cascade-delete its rows.
                db.execSQL("CREATE TABLE IF NOT EXISTS `tracked_files_new` (`id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `name` TEXT NOT NULL, `originKind` TEXT NOT NULL, `realPath` TEXT, `contentUri` TEXT, `safDocumentUri` TEXT, `mimeType` TEXT NOT NULL, `syncEngine` TEXT NOT NULL, `pageCount` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, `diskLastModified` INTEGER NOT NULL, `isMissing` INTEGER NOT NULL, `lastOpenedAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `tracked_files_new` (`id`, `documentId`, `name`, `originKind`, `realPath`, `contentUri`, `safDocumentUri`, `mimeType`, `syncEngine`, `pageCount`, `sizeBytes`, `diskLastModified`, `isMissing`, `lastOpenedAt`, `updatedAt`) SELECT `id`, `documentId`, `name`, `originKind`, `realPath`, `contentUri`, `safDocumentUri`, `mimeType`, `syncEngine`, `pageCount`, `sizeBytes`, `diskLastModified`, `isMissing`, `lastOpenedAt`, `updatedAt` FROM `tracked_files`")
                db.execSQL("DROP TABLE `tracked_files`")
                db.execSQL("ALTER TABLE `tracked_files_new` RENAME TO `tracked_files`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_documentId` ON `tracked_files` (`documentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_originKind` ON `tracked_files` (`originKind`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_isMissing` ON `tracked_files` (`isMissing`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_lastOpenedAt` ON `tracked_files` (`lastOpenedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracked_files_realPath` ON `tracked_files` (`realPath`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `trash_entries_new` (`trashId` TEXT NOT NULL, `documentId` TEXT, `folderId` TEXT, `originalName` TEXT NOT NULL, `originalFolderId` TEXT, `originalRelativePath` TEXT NOT NULL, `originalDiskPath` TEXT, `mimeType` TEXT NOT NULL, `sizeBytes` INTEGER NOT NULL, `pageCount` INTEGER NOT NULL, `deletedAt` INTEGER NOT NULL, `expiresAt` INTEGER NOT NULL, `isFolder` INTEGER NOT NULL, `trashDirPath` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, PRIMARY KEY(`trashId`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("INSERT OR IGNORE INTO `trash_entries_new` (`trashId`, `documentId`, `folderId`, `originalName`, `originalFolderId`, `originalRelativePath`, `originalDiskPath`, `mimeType`, `sizeBytes`, `pageCount`, `deletedAt`, `expiresAt`, `isFolder`, `trashDirPath`, `payloadJson`) SELECT `trashId`, `documentId`, `folderId`, `originalName`, `originalFolderId`, `originalRelativePath`, `originalDiskPath`, `mimeType`, `sizeBytes`, `pageCount`, `deletedAt`, `expiresAt`, `isFolder`, `trashDirPath`, `payloadJson` FROM `trash_entries`")
                db.execSQL("DROP TABLE `trash_entries`")
                db.execSQL("ALTER TABLE `trash_entries_new` RENAME TO `trash_entries`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_entries_documentId` ON `trash_entries` (`documentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_entries_folderId` ON `trash_entries` (`folderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_entries_expiresAt` ON `trash_entries` (`expiresAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_entries_deletedAt` ON `trash_entries` (`deletedAt`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `annotations_new` (`id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `type` TEXT NOT NULL, `geometryJson` TEXT NOT NULL, `colorArgb` INTEGER NOT NULL, `strokeWidth` REAL NOT NULL, `opacity` REAL NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `annotations_new` (`id`, `documentId`, `pageIndex`, `type`, `geometryJson`, `colorArgb`, `strokeWidth`, `opacity`, `createdAt`) SELECT `id`, `documentId`, `pageIndex`, `type`, `geometryJson`, `colorArgb`, `strokeWidth`, `opacity`, `createdAt` FROM `annotations`")
                db.execSQL("DROP TABLE `annotations`")
                db.execSQL("ALTER TABLE `annotations_new` RENAME TO `annotations`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_annotations_documentId` ON `annotations` (`documentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_annotations_pageIndex` ON `annotations` (`pageIndex`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `bookmarks_new` (`id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `title` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `bookmarks_new` (`id`, `documentId`, `pageIndex`, `title`, `createdAt`) SELECT `id`, `documentId`, `pageIndex`, `title`, `createdAt` FROM `bookmarks`")
                db.execSQL("DROP TABLE `bookmarks`")
                db.execSQL("ALTER TABLE `bookmarks_new` RENAME TO `bookmarks`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_documentId` ON `bookmarks` (`documentId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `document_tags_new` (`documentId` TEXT NOT NULL, `tagId` TEXT NOT NULL, PRIMARY KEY(`documentId`, `tagId`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `document_tags_new` (`documentId`, `tagId`) SELECT `documentId`, `tagId` FROM `document_tags`")
                db.execSQL("DROP TABLE `document_tags`")
                db.execSQL("ALTER TABLE `document_tags_new` RENAME TO `document_tags`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_tags_tagId` ON `document_tags` (`tagId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `folder_tags_new` (`folderId` TEXT NOT NULL, `tagId` TEXT NOT NULL, PRIMARY KEY(`folderId`, `tagId`), FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `folder_tags_new` (`folderId`, `tagId`) SELECT `folderId`, `tagId` FROM `folder_tags`")
                db.execSQL("DROP TABLE `folder_tags`")
                db.execSQL("ALTER TABLE `folder_tags_new` RENAME TO `folder_tags`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_folder_tags_tagId` ON `folder_tags` (`tagId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `audio_notes_new` (`id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `filePath` TEXT NOT NULL, `title` TEXT NOT NULL, `durationMs` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `audio_notes_new` (`id`, `documentId`, `pageIndex`, `filePath`, `title`, `durationMs`, `createdAt`) SELECT `id`, `documentId`, `pageIndex`, `filePath`, `title`, `durationMs`, `createdAt` FROM `audio_notes`")
                db.execSQL("DROP TABLE `audio_notes`")
                db.execSQL("ALTER TABLE `audio_notes_new` RENAME TO `audio_notes`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audio_notes_documentId` ON `audio_notes` (`documentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audio_notes_pageIndex` ON `audio_notes` (`pageIndex`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `flashcards_new` (`id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `question` TEXT NOT NULL, `answer` TEXT NOT NULL, `status` TEXT NOT NULL, `nextReviewAt` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `flashcards_new` (`id`, `documentId`, `pageIndex`, `question`, `answer`, `status`, `nextReviewAt`, `createdAt`) SELECT `id`, `documentId`, `pageIndex`, `question`, `answer`, `status`, `nextReviewAt`, `createdAt` FROM `flashcards`")
                db.execSQL("DROP TABLE `flashcards`")
                db.execSQL("ALTER TABLE `flashcards_new` RENAME TO `flashcards`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_documentId` ON `flashcards` (`documentId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `version_snapshots_new` (`id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `snapshotPath` TEXT NOT NULL, `annotationsJson` TEXT NOT NULL, `pageCount` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, `label` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `version_snapshots_new` (`id`, `documentId`, `snapshotPath`, `annotationsJson`, `pageCount`, `sizeBytes`, `label`, `createdAt`) SELECT `id`, `documentId`, `snapshotPath`, `annotationsJson`, `pageCount`, `sizeBytes`, `label`, `createdAt` FROM `version_snapshots`")
                db.execSQL("DROP TABLE `version_snapshots`")
                db.execSQL("ALTER TABLE `version_snapshots_new` RENAME TO `version_snapshots`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_version_snapshots_documentId` ON `version_snapshots` (`documentId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `study_sessions_new` (`id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `dateKey` TEXT NOT NULL, `pagesRead` INTEGER NOT NULL, `durationSeconds` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `study_sessions_new` (`id`, `documentId`, `dateKey`, `pagesRead`, `durationSeconds`, `createdAt`) SELECT `id`, `documentId`, `dateKey`, `pagesRead`, `durationSeconds`, `createdAt` FROM `study_sessions`")
                db.execSQL("DROP TABLE `study_sessions`")
                db.execSQL("ALTER TABLE `study_sessions_new` RENAME TO `study_sessions`")
                db.execSQL("CREATE TABLE IF NOT EXISTS `page_ocr_text_new` (`documentId` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `extractedText` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`documentId`, `pageIndex`), FOREIGN KEY(`documentId`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT OR IGNORE INTO `page_ocr_text_new` (`documentId`, `pageIndex`, `extractedText`, `updatedAt`) SELECT `documentId`, `pageIndex`, `extractedText`, `updatedAt` FROM `page_ocr_text`")
                db.execSQL("DROP TABLE `page_ocr_text`")
                db.execSQL("ALTER TABLE `page_ocr_text_new` RENAME TO `page_ocr_text`")
            }
        }

        // v8: folder favourite star (Slate design). New column only,
        // default false; existing folder rows are untouched.
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "folders", "isFavorite", "ALTER TABLE folders ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "notepdf_database.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8).build().also { INSTANCE = it }
            }
        }
    }
}
