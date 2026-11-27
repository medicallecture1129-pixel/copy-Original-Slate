package com.example

import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.NotePdfRepository
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.TrackedFileEntity
import com.example.data.local.entity.TrackedOrigin
import com.example.pdf.RealPathResolver
import com.example.sync.WorkspaceFileObserverManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Step1FileManagementTest {

    private lateinit var app: NotePdfApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun realPathResolver_resolvesFileTreeExternalDownloadsAndFormatsDisplay() {
        val extRoot = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')

        val fileUri = Uri.fromFile(File(extRoot, "Documents/Lecture.pdf"))
        assertEquals(
            File(extRoot, "Documents/Lecture.pdf").absolutePath,
            RealPathResolver.resolveRealPath(app, fileUri)
        )

        val primaryDocUri = DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            "primary:Notes/Physics.pdf"
        )
        assertEquals("$extRoot/Notes/Physics.pdf", RealPathResolver.resolveRealPath(app, primaryDocUri))

        val homeDocUri = DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            "home:Study/Chem.pdf"
        )
        assertEquals("$extRoot/Documents/Study/Chem.pdf", RealPathResolver.resolveRealPath(app, homeDocUri))

        val sdDocUri = DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            "1234-5678:Archive/Math.pdf"
        )
        assertEquals("/storage/1234-5678/Archive/Math.pdf", RealPathResolver.resolveRealPath(app, sdDocUri))

        val rawDownloadsUri = DocumentsContract.buildDocumentUri(
            "com.android.providers.downloads.documents",
            "raw:/storage/emulated/0/Download/Sheet.pdf"
        )
        assertEquals("/storage/emulated/0/Download/Sheet.pdf", RealPathResolver.resolveRealPath(app, rawDownloadsUri))

        val treeUri = DocumentsContract.buildTreeDocumentUri(
            "com.android.externalstorage.documents",
            "primary:SLATE_Sync"
        )
        assertEquals("$extRoot/SLATE_Sync", RealPathResolver.resolveTreeRealPath(app, treeUri.toString()))

        assertEquals(
            "Internal Storage / Notes / Physics.pdf",
            RealPathResolver.formatDisplayPath(app, "/storage/emulated/0/Notes/Physics.pdf", null)
        )
        assertEquals(
            "Unknown (Opened from Downloads)",
            RealPathResolver.formatDisplayPath(
                context = app,
                resolvedPath = null,
                originUri = "content://com.android.providers.downloads.documents/document/msf%3A42"
            )
        )
    }

    @Test
    fun databaseMigration4To5_createsTrackedFilesAndRecentTop20RespectsLimit() = runBlocking {
        val dbFile = File(app.cacheDir, "mig_test_${UUID.randomUUID()}.db")
        val callback = object : SupportSQLiteOpenHelper.Callback(4) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `folders` (`id` TEXT NOT NULL PRIMARY KEY)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(app)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.use { db ->
            AppDatabase.MIGRATION_4_5.migrate(db)
            val cursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='tracked_files'")
            cursor.use {
                assertTrue(it.moveToFirst())
            }
        }
        dbFile.delete()

        val roomDb = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = roomDb.trackedFileDao()
            val items = (1..25).map { idx ->
                TrackedFileEntity(
                    id = "doc_$idx",
                    documentId = "doc_$idx",
                    name = "Doc_$idx.pdf",
                    originKind = if (idx % 2 == 0) TrackedOrigin.EXTERNAL.name else TrackedOrigin.SYNCED.name,
                    realPath = "/storage/emulated/0/SLATE/Doc_$idx.pdf",
                    contentUri = null,
                    safDocumentUri = null,
                    mimeType = "application/pdf",
                    syncEngine = "FileObserver (Real-Time)",
                    pageCount = idx,
                    sizeBytes = idx * 1024L,
                    diskLastModified = 1000L + idx,
                    isMissing = false,
                    lastOpenedAt = 10_000L + idx,
                    updatedAt = 10_000L + idx
                )
            }
            dao.upsertAll(items)
            val top20 = dao.observeRecentTop20().first()
            assertEquals(20, top20.size)
            assertEquals("doc_25", top20.first().id)
            assertEquals("doc_6", top20.last().id)

            dao.markMissing("doc_25", true, 999_999L)
            assertTrue(dao.getById("doc_25")?.isMissing == true)

            dao.deleteById("doc_25")
            assertEquals(null, dao.getById("doc_25"))
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun repository_tracksMissingFilesAndRelinksWithoutLosingMetadata() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = NotePdfRepository(app, db)
        val localCopy = File(app.filesDir, "step1_local_${UUID.randomUUID()}.pdf").apply {
            writeText("cached pdf bytes")
        }
        val missingExternal = File(app.cacheDir, "step1_missing_${UUID.randomUUID()}.pdf")
        val relocatedExternal = File(app.cacheDir, "step1_relocated_${UUID.randomUUID()}.pdf").apply {
            writeText("updated pdf bytes")
        }
        try {
            val docId = "ext_${UUID.randomUUID()}"
            val doc = DocumentEntity(
                id = docId,
                folderId = null,
                name = "ExternalSheet.pdf",
                filePath = localCopy.absolutePath,
                originUri = Uri.fromFile(missingExternal).toString(),
                resolvedPath = missingExternal.absolutePath,
                originType = DocumentOrigin.OPEN_WITH.name,
                mimeType = "application/pdf",
                canWriteBack = true,
                isFavorite = true,
                notes = "Important chapter note",
                pageCount = 4,
                sizeBytes = 1234L,
                lastOpenedAt = 5000L,
                createdAt = 4000L,
                updatedAt = 5000L
            )
            repo.insertDocument(doc)
            repo.refreshAllTrackedFiles(null)

            val missingEntry = repo.getTrackedFileById(docId)
            assertNotNull(missingEntry)
            assertTrue(missingEntry!!.isMissing)
            assertEquals(TrackedOrigin.EXTERNAL.name, missingEntry.originKind)

            val relinked = repo.relinkDocumentSource(
                doc = doc,
                newName = "ExternalSheet_Moved.pdf",
                newOriginUri = Uri.fromFile(relocatedExternal).toString(),
                newResolvedPath = relocatedExternal.absolutePath,
                newSourceKey = "key_moved",
                newSafDocUri = null,
                canWriteBack = true,
                newPageCount = 6,
                newSizeBytes = relocatedExternal.length(),
                newHash = "abc123",
                newThumbPath = null
            )
            assertTrue(relinked.isFavorite)
            assertEquals("Important chapter note", relinked.notes)
            assertEquals(relocatedExternal.absolutePath, relinked.resolvedPath)

            val fixedEntry = repo.getTrackedFileById(docId)
            assertNotNull(fixedEntry)
            assertFalse(fixedEntry!!.isMissing)
            assertEquals("ExternalSheet_Moved.pdf", fixedEntry.name)
        } finally {
            localCopy.delete()
            missingExternal.delete()
            relocatedExternal.delete()
            db.close()
        }
    }

    @Test
    fun fileObserverManager_attachesRecursivelySkippingHiddenAndTrashDirs() {
        val tempRoot = File(app.cacheDir, "obs_root_${UUID.randomUUID()}").apply { mkdirs() }
        val subDir = File(tempRoot, "Physics/Optics").apply { mkdirs() }
        val trashDir = File(tempRoot, ".AppTrash").apply { mkdirs() }
        val hiddenDir = File(tempRoot, ".git").apply { mkdirs() }

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val manager = WorkspaceFileObserverManager(
            context = app,
            scope = scope,
            onWorkspaceChanged = {},
            onExternalMediaChanged = {}
        )
        try {
            manager.start(tempRoot.absolutePath)
            // tempRoot + Physics + Optics = 3 directories; .AppTrash and .git must be excluded
            assertEquals(3, manager.activeWatchCount())
            assertTrue(subDir.exists() && trashDir.exists() && hiddenDir.exists())
            manager.stop()
            assertEquals(0, manager.activeWatchCount())
        } finally {
            scope.cancel()
            tempRoot.deleteRecursively()
        }
    }
}
