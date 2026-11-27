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
        TrackedFileEntity::class
    ],
    version = 5,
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

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE documents ADD COLUMN sourceKey TEXT")
                db.execSQL("ALTER TABLE documents ADD COLUMN resolvedPath TEXT")
                db.execSQL("ALTER TABLE documents ADD COLUMN thumbPath TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_documents_sourceKey ON documents(sourceKey)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE folders ADD COLUMN safTreeUri TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_folders_safTreeUri ON folders(safTreeUri)")

                db.execSQL("ALTER TABLE documents ADD COLUMN originType TEXT NOT NULL DEFAULT 'WORKSPACE'")
                db.execSQL("ALTER TABLE documents ADD COLUMN mimeType TEXT NOT NULL DEFAULT 'application/pdf'")
                db.execSQL("ALTER TABLE documents ADD COLUMN canWriteBack INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE documents ADD COLUMN lastSavedAt INTEGER")
                db.execSQL("ALTER TABLE documents ADD COLUMN lastSavedHash TEXT")
                db.execSQL("ALTER TABLE documents ADD COLUMN draftPath TEXT")
                db.execSQL("ALTER TABLE documents ADD COLUMN safDocumentUri TEXT")
                db.execSQL("ALTER TABLE documents ADD COLUMN safLastModified INTEGER")
                db.execSQL("ALTER TABLE documents ADD COLUMN driveFileId TEXT")
                db.execSQL("ALTER TABLE documents ADD COLUMN driveLastHash TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_documents_safDocumentUri ON documents(safDocumentUri)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE folders ADD COLUMN iconColorHex TEXT NOT NULL DEFAULT '#FFFFFF'")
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "notepdf_database.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { INSTANCE = it }
            }
        }
    }
}
