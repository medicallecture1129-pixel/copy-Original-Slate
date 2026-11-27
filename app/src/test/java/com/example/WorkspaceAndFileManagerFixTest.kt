package com.example

import android.content.ContentResolver
import android.content.Intent
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import androidx.documentfile.provider.DocumentFile
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.AudioNoteEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.DocumentTagCrossRef
import com.example.data.local.entity.FlashcardEntity
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.FolderTagCrossRef
import com.example.data.local.entity.PageOcrEntity
import com.example.data.local.entity.TagEntity
import com.example.data.local.entity.VersionSnapshotEntity
import com.example.model.AnnotationType
import com.example.model.PageAnnotation
import com.example.model.StrokePoint
import com.example.pdf.BackupAndReminderManager
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.PdfRenderCache
import com.example.sync.WorkspaceSyncManager
import com.example.viewmodel.EditorSaveState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.PdfEditorViewModel
import com.example.viewmodel.descendantFolderIds
import com.example.viewmodel.getLockedFolderHierarchyIds
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkspaceAndFileManagerFixTest {

    private lateinit var app: NotePdfApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(app)
    }

    private fun createValidPdf(dest: File, text: String = "NotePDF Sample"): File {
        dest.parentFile?.mkdirs()
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            PDPageContentStream(doc, page).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA, 12f)
                cs.newLineAtOffset(50f, 700f)
                cs.showText(text)
                cs.endText()
            }
            doc.save(dest)
        }
        return dest
    }

    private fun waitUntil(timeoutMs: Long = 10_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(25)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition timed out after ${timeoutMs}ms", predicate())
    }

    @Test
    fun `deep copyFolder clones subtree safely and deleteFolderRecursively cleans trashed and active docs`() = runBlocking {
        val repo = app.repository
        val uid = UUID.randomUUID().toString()

        val parent = FolderEntity(
            id = "f_parent_$uid",
            name = "CourseRoot_$uid",
            parentId = null,
            isPinned = true,
            safTreeUri = "content://stale/tree/$uid"
        )
        val child = FolderEntity(
            id = "f_child_$uid",
            name = "Lectures",
            parentId = parent.id,
            safTreeUri = "content://stale/child/$uid"
        )
        val grandChild = FolderEntity(
            id = "f_grand_$uid",
            name = "Slides",
            parentId = child.id
        )
        repo.insertOrUpdateFolder(parent)
        repo.insertOrUpdateFolder(child)
        repo.insertOrUpdateFolder(grandChild)

        val pdfFile = createValidPdf(File(repo.documentsDir, "course_${uid}.pdf"), "Course Notes")
        val doc = DocumentEntity(
            id = "doc_course_$uid",
            name = "Week1.pdf",
            folderId = grandChild.id,
            filePath = pdfFile.absolutePath,
            originUri = "content://external/week1.pdf",
            safDocumentUri = "content://saf/week1.pdf",
            safLastModified = 12345L,
            originType = DocumentOrigin.WORKSPACE.name,
            pageCount = 1,
            sizeBytes = pdfFile.length()
        )
        repo.insertDocument(doc)
        repo.savePageAnnotations(
            doc.id,
            listOf(
                PageAnnotation(
                    id = "ann_$uid",
                    pageIndex = 0,
                    type = AnnotationType.INK_STROKE,
                    colorArgb = 0xFF2563EB.toInt(),
                    points = listOf(StrokePoint(0.2f, 0.2f), StrokePoint(0.6f, 0.4f))
                )
            )
        )

        val deletedInsidePdf = createValidPdf(File(repo.documentsDir, "deleted_inside_$uid.pdf"))
        val deletedInsideDoc = DocumentEntity(
            id = "doc_deleted_inside_$uid",
            name = "OldTrashed.pdf",
            folderId = child.id,
            filePath = deletedInsidePdf.absolutePath,
            deletedAt = System.currentTimeMillis(),
            pageCount = 1,
            sizeBytes = deletedInsidePdf.length()
        )
        repo.insertDocument(deletedInsideDoc)
        app.database.tagDao().insertTag(TagEntity("tag_f_$uid", "Physics"))
        app.database.tagDao().addTagToFolder(FolderTagCrossRef(parent.id, "tag_f_$uid"))

        val (clonedFolders, clonedDocs) = repo.copyFolder(parent, targetParentId = null)
        assertEquals(3, clonedFolders.size)
        assertEquals(1, clonedDocs.size)

        val clonedRoot = clonedFolders.first()
        assertEquals("${parent.name} (Copy)", clonedRoot.name)
        assertFalse(clonedRoot.isPinned)
        assertNull(clonedRoot.safTreeUri)
        assertTrue(clonedFolders.all { it.safTreeUri == null })

        val clonedDoc = clonedDocs.first()
        assertEquals("Week1.pdf", clonedDoc.name)
        assertNull(clonedDoc.originUri)
        assertNull(clonedDoc.safDocumentUri)
        assertEquals(DocumentOrigin.WORKSPACE.name, clonedDoc.originType)
        assertTrue(File(clonedDoc.filePath).exists())
        assertEquals(1, repo.getPageAnnotations(clonedDoc.id).size)

        // Delete original subtree recursively
        val removed = repo.deleteFolderRecursively(parent.id)
        assertEquals(1, removed.size)
        assertNull(repo.getFolderById(parent.id))
        assertNull(repo.getFolderById(child.id))
        assertNull(repo.getFolderById(grandChild.id))

        val softDeletedOriginal = repo.getDocumentById(doc.id)!!
        assertNotNull(softDeletedOriginal.deletedAt)
        assertNull(softDeletedOriginal.folderId)
        assertNull(softDeletedOriginal.safDocumentUri)
        assertNull(softDeletedOriginal.safLastModified)

        val cleanedPreDeleted = repo.getDocumentById(deletedInsideDoc.id)!!
        assertNull(cleanedPreDeleted.folderId)
    }

    @Test
    fun `hardDeleteDocument removes all files and DB rows and restoreDocument resolves folder and sibling collision`() = runBlocking {
        val repo = app.repository
        val uid = UUID.randomUUID().toString()

        val pdf = createValidPdf(File(repo.documentsDir, "hard_$uid.pdf"))
        val thumb = File(repo.thumbsDir, "hard_$uid.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val customDraft = File(repo.draftsDir, "custom_draft_$uid.json").apply { writeText("{}") }
        val snapFile = File(repo.versionsDir, "snap_$uid.pdf").apply { writeBytes(byteArrayOf(4, 5)) }
        val audioFile = File(repo.audioDir, "audio_$uid.m4a").apply { writeBytes(byteArrayOf(6, 7)) }

        val doc = DocumentEntity(
            id = "doc_hard_$uid",
            name = "HardDelete.pdf",
            folderId = "missing_folder_$uid",
            filePath = pdf.absolutePath,
            thumbPath = thumb.absolutePath,
            draftPath = customDraft.absolutePath,
            safDocumentUri = "content://stale/saf/$uid",
            safLastModified = 999L,
            deletedAt = System.currentTimeMillis(),
            pageCount = 1,
            sizeBytes = pdf.length()
        )
        repo.insertDocument(doc)
        repo.saveCrashDraft(doc.id, emptyList())
        repo.savePageAnnotations(
            doc.id,
            listOf(
                PageAnnotation(
                    id = "a_h_$uid",
                    pageIndex = 0,
                    type = AnnotationType.TEXT_BOX,
                    colorArgb = 0xFF000000.toInt(),
                    text = "Sample"
                )
            )
        )
        repo.addBookmark(doc.id, 0, "Start")
        repo.createOrAttachTag(doc.id, "CleanTag", "#10B981")
        repo.saveFlashcard(doc.id, 0, "Q", "A")
        repo.saveOcrPageText(doc.id, 0, "OCR Sample")
        app.database.extrasDao().insertAudioNote(
            AudioNoteEntity("aud_$uid", doc.id, 0, audioFile.absolutePath, "Voice 1", 1000L)
        )
        app.database.extrasDao().insertVersion(
            VersionSnapshotEntity("ver_$uid", doc.id, snapFile.absolutePath, "[]", 1, snapFile.length(), "v1")
        )

        // First test restoreDocument on a copy before hard delete: active sibling has same name in Root
        val activeSibling = DocumentEntity(
            id = "doc_sibling_$uid",
            name = "HardDelete.pdf",
            folderId = null,
            filePath = createValidPdf(File(repo.documentsDir, "sib_$uid.pdf")).absolutePath,
            pageCount = 1
        )
        repo.insertDocument(activeSibling)

        val restored = repo.restoreDocument(doc.id)!!
        assertNull(restored.deletedAt)
        assertNull(restored.folderId) // fell back to Root because missing_folder doesn't exist
        assertNull(restored.safDocumentUri)
        assertNull(restored.safLastModified)
        assertEquals("HardDelete (1).pdf", restored.name)

        // Now hard delete restored document and verify complete cleanup
        repo.hardDeleteDocument(restored)
        assertFalse(pdf.exists())
        assertFalse(thumb.exists())
        assertFalse(customDraft.exists())
        assertFalse(repo.draftFileFor(doc.id).exists())
        assertFalse(snapFile.exists())
        assertFalse(audioFile.exists())
        assertNull(repo.getDocumentById(doc.id))
        assertTrue(repo.getPageAnnotations(doc.id).isEmpty())
        assertTrue(app.database.extrasDao().getVersions(doc.id).isEmpty())
        assertTrue(app.database.extrasDao().getAudioNotesForDoc(doc.id).isEmpty())
        assertTrue(repo.getOcrForDocument(doc.id).isEmpty())
    }

    @Test
    fun `locked folder hierarchy propagates to descendants and excludes locked docs from search`() = runBlocking {
        val repo = app.repository
        val uid = UUID.randomUUID().toString()
        val token = "UniqueLockToken_$uid"

        val lockedParent = FolderEntity(id = "lp_$uid", name = "Private_$uid", isLocked = true)
        val unlockedChild = FolderEntity(id = "uc_$uid", name = "Child", parentId = lockedParent.id, isLocked = false)
        val unlockedGrand = FolderEntity(id = "ug_$uid", name = "Grand", parentId = unlockedChild.id, isLocked = false)
        val unlockedOther = FolderEntity(id = "uo_$uid", name = "Public_$uid", isLocked = false)
        repo.insertOrUpdateFolder(lockedParent)
        repo.insertOrUpdateFolder(unlockedChild)
        repo.insertOrUpdateFolder(unlockedGrand)
        repo.insertOrUpdateFolder(unlockedOther)

        val lockedIds = getLockedFolderHierarchyIds(listOf(lockedParent, unlockedChild, unlockedGrand, unlockedOther))
        assertEquals(setOf(lockedParent.id, unlockedChild.id, unlockedGrand.id), lockedIds)
        assertFalse(unlockedOther.id in lockedIds)

        val descendants = descendantFolderIds(listOf(lockedParent, unlockedChild, unlockedGrand, unlockedOther), lockedParent.id)
        assertEquals(setOf(lockedParent.id, unlockedChild.id, unlockedGrand.id), descendants)

        val secretDoc = DocumentEntity(
            id = "doc_secret_$uid",
            name = "${token}_Secret.pdf",
            folderId = unlockedGrand.id,
            filePath = createValidPdf(File(repo.documentsDir, "secret_$uid.pdf")).absolutePath,
            pageCount = 1
        )
        val publicDoc = DocumentEntity(
            id = "doc_public_$uid",
            name = "${token}_Public.pdf",
            folderId = unlockedOther.id,
            filePath = createValidPdf(File(repo.documentsDir, "public_$uid.pdf")).absolutePath,
            pageCount = 1
        )
        repo.insertDocument(secretDoc)
        repo.insertDocument(publicDoc)

        val vm = MainViewModel(app)
        vm.runGlobalSearch(token)
        waitUntil { vm.searchResults.value.any { it.document.id == publicDoc.id } }

        val hitDocIds = vm.searchResults.value.map { it.document.id }
        assertTrue(publicDoc.id in hitDocIds)
        assertFalse("Doc inside locked folder descendant must be excluded from search", secretDoc.id in hitDocIds)
    }

    @Test
    fun `workspace import stays isolated from OPEN_WITH originUri and creates non-colliding copy`() = runBlocking {
        val repo = app.repository
        val uid = UUID.randomUUID().toString()
        val externalPdf = createValidPdf(File(app.cacheDir, "SharedNote_$uid.pdf"), "External Shared")
        val externalUri = Uri.fromFile(externalPdf)

        // Pre-existing OPEN_WITH entry pointing to externalUri
        val openWithDoc = DocumentEntity(
            id = "doc_ow_$uid",
            name = "SharedNote_$uid.pdf",
            folderId = null,
            filePath = createValidPdf(File(repo.documentsDir, "ow_copy_$uid.pdf")).absolutePath,
            originUri = externalUri.toString(),
            originType = DocumentOrigin.OPEN_WITH.name,
            pageCount = 1,
            sizeBytes = externalPdf.length()
        )
        repo.insertDocument(openWithDoc)

        val existingRootPdf = DocumentEntity(
            id = "doc_root_same_$uid",
            name = "SharedNote_$uid.pdf",
            folderId = null,
            filePath = createValidPdf(File(repo.documentsDir, "ws_same_$uid.pdf")).absolutePath,
            originType = DocumentOrigin.WORKSPACE.name,
            pageCount = 1
        )
        repo.insertDocument(existingRootPdf)

        val vm = MainViewModel(app)
        var importedDoc: DocumentEntity? = null
        vm.importPdfsFromUris(listOf(externalUri)) { first ->
            importedDoc = first
        }
        waitUntil { importedDoc != null }

        val created = importedDoc!!
        assertFalse(created.id == openWithDoc.id)
        assertFalse(created.id == existingRootPdf.id)
        assertEquals("SharedNote_$uid (1).pdf", created.name)
        assertNull(created.originUri)
        assertTrue(created.originType != DocumentOrigin.OPEN_WITH.name)
        assertTrue(File(created.filePath).exists())
    }

    @Test
    fun `two-way WorkspaceSyncManager syncs SAF tree pushes local workspace skips OPEN_WITH and cleans external deletes`() = runBlocking {
        val repo = app.repository
        val uid = UUID.randomUUID().toString()
        val authority = "com.example.test.saf.$uid"
        val safRootDir = File(app.cacheDir, "saf_provider_root_$uid").apply { mkdirs() }
        val info = ProviderInfo().apply {
            this.authority = authority
            this.exported = true
            this.grantUriPermissions = true
            this.readPermission = android.Manifest.permission.MANAGE_DOCUMENTS
            this.writePermission = android.Manifest.permission.MANAGE_DOCUMENTS
        }
        val controller = Robolectric.buildContentProvider(TestSafDocumentsProvider::class.java).create(info)
        controller.get().bindRootDir(safRootDir)

        // Seed remote SAF folder with: dotfile, corrupt pdf, and SubA/lecture.pdf
        File(safRootDir, ".hidden.pdf").writeBytes(ByteArray(100))
        File(safRootDir, "corrupt.pdf").writeBytes("not a pdf".toByteArray())
        val subA = File(safRootDir, "SubA_$uid").apply { mkdirs() }
        createValidPdf(File(subA, "lecture.pdf"), "Remote SAF Lecture")

        // Local workspace folder + doc that should be pushed to SAF
        val localFolder = repo.createFolder("LocalFolder_$uid", null, "#3B5BDB", "folder")
        val localWsFile = createValidPdf(File(repo.documentsDir, "local_ws_$uid.pdf"), "Local Workspace Note")
        val localWsDoc = DocumentEntity(
            id = "doc_lws_$uid",
            name = "local_note.pdf",
            folderId = localFolder.id,
            filePath = localWsFile.absolutePath,
            originType = DocumentOrigin.WORKSPACE.name,
            pageCount = 1,
            sizeBytes = localWsFile.length()
        )
        repo.insertDocument(localWsDoc)

        // OPEN_WITH doc that must NOT be pushed to SAF
        val owFile = createValidPdf(File(repo.documentsDir, "ow_keep_$uid.pdf"), "Open With Only")
        val owDoc = DocumentEntity(
            id = "doc_ow_sync_$uid",
            name = "external_view_only.pdf",
            folderId = null,
            filePath = owFile.absolutePath,
            originUri = "content://other/external_view_only.pdf",
            originType = DocumentOrigin.OPEN_WITH.name,
            pageCount = 1,
            sizeBytes = owFile.length()
        )
        repo.insertDocument(owDoc)

        val treeUri = DocumentsContract.buildTreeDocumentUri(authority, "root")
        app.contentResolver.takePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )

        val renderCache = PdfRenderCache()
        val firstSync = WorkspaceSyncManager.syncWorkspace(app, treeUri.toString(), repo, renderCache)
        assertNull(firstSync.error)
        assertEquals(1, firstSync.addedCount) // only SubA/lecture.pdf (.hidden and corrupt skipped)

        val allDocs = repo.getAllActiveDocsSnapshot()
        val pulledLecture = allDocs.firstOrNull { it.name == "lecture.pdf" }
        assertNotNull(pulledLecture)
        assertFalse(allDocs.any { it.name == ".hidden.pdf" || it.name == "corrupt.pdf" })

        // Local folder & doc must now exist on SAF disk and hold SAF URIs in Room
        val pushedSafFolder = File(safRootDir, "LocalFolder_$uid")
        assertTrue(pushedSafFolder.isDirectory)
        assertTrue(File(pushedSafFolder, "local_note.pdf").exists())
        val updatedLocalDoc = repo.getDocumentById(localWsDoc.id)!!
        assertNotNull(updatedLocalDoc.safDocumentUri)
        assertNotNull(repo.getFolderById(localFolder.id)!!.safTreeUri)

        // OPEN_WITH document must NOT exist in SAF root
        assertFalse(File(safRootDir, "external_view_only.pdf").exists())

        // Delete SubA externally from SAF disk -> next sync removes SubA & soft-deletes lecture.pdf
        subA.deleteRecursively()
        val secondSync = WorkspaceSyncManager.syncWorkspace(app, treeUri.toString(), repo, renderCache)
        assertNull(secondSync.error)
        assertTrue(secondSync.deletedCount >= 1)
        val lectureAfterDelete = repo.getDocumentById(pulledLecture!!.id)!!
        assertNotNull(lectureAfterDelete.deletedAt)
        assertNull(lectureAfterDelete.folderId)
        assertNull(lectureAfterDelete.safDocumentUri)

        // Rename pushed folder & doc in SAF via WorkspaceSyncManager
        val pushedFolderEntity = repo.getFolderById(localFolder.id)!!
        val renamedFolder = WorkspaceSyncManager.renameSafFolder(
            app,
            treeUri.toString(),
            pushedFolderEntity,
            "RenamedFolder_$uid",
            repo
        )
        assertEquals("RenamedFolder_$uid", renamedFolder.name)
        assertTrue(File(safRootDir, "RenamedFolder_$uid/local_note.pdf").exists())
    }

    @Test
    fun `PdfEditorViewModel onAppBackgrounded auto-saves editable annotations and onCleared cleans render cache`() = runBlocking {
        val repo = app.repository
        val uid = UUID.randomUUID().toString()
        app.settingsRepository.setAutoSave(enabled = true, sec = 10)

        val pdfFile = createValidPdf(File(repo.documentsDir, "autosave_$uid.pdf"), "Autosave Body")
        // Save an initial /NotePDF stroke so createCleanRenderFile produces clean_render_<id>.pdf on load
        PdfDocumentEngine.saveAnnotatedPdfSafely(
            context = app,
            sourceFile = pdfFile,
            annotations = listOf(
                PageAnnotation(
                    id = "seed_stroke_$uid",
                    pageIndex = 0,
                    type = AnnotationType.INK_STROKE,
                    colorArgb = 0xFF2563EB.toInt(),
                    points = listOf(StrokePoint(0.1f, 0.1f), StrokePoint(0.3f, 0.2f))
                )
            ),
            saveMode = com.example.data.preferences.SaveMode.EDITABLE,
            originUriString = null,
            keepBackup = false,
            backupsDir = repo.backupsDir,
            docName = "AutoSaveNote.pdf"
        )
        val doc = DocumentEntity(
            id = "doc_as_$uid",
            name = "AutoSaveNote.pdf",
            folderId = null,
            filePath = pdfFile.absolutePath,
            originType = DocumentOrigin.WORKSPACE.name,
            canWriteBack = true,
            pageCount = 1,
            sizeBytes = pdfFile.length()
        )
        repo.insertDocument(doc)

        val vm = PdfEditorViewModel(app)
        vm.loadDocument(doc.id)
        waitUntil { vm.document.value?.id == doc.id }

        val cleanCacheFile = File(app.cacheDir, "clean_render_${doc.id}.pdf")
        waitUntil { cleanCacheFile.exists() }

        vm.addAnnotation(
            PageAnnotation(
                id = "stroke_auto_$uid",
                pageIndex = 0,
                type = AnnotationType.INK_STROKE,
                colorArgb = 0xFFDC2626.toInt(),
                points = listOf(StrokePoint(0.15f, 0.25f), StrokePoint(0.75f, 0.45f))
            )
        )
        assertTrue(vm.hasUnsavedChanges.value)

        vm.onAppBackgrounded()
        waitUntil { vm.saveState.value == EditorSaveState.SAVED && !vm.hasUnsavedChanges.value }

        val savedAnns = repo.getPageAnnotations(doc.id)
        assertTrue(savedAnns.any { it.id == "stroke_auto_$uid" })

        val embeddedMeta = PdfDocumentEngine.extractEmbeddedMetadata(pdfFile)
        assertTrue(embeddedMeta.annotations.any { it.id == "stroke_auto_$uid" })
        assertFalse(repo.draftFileFor(doc.id).exists())

        val onClearedMethod = PdfEditorViewModel::class.java.getDeclaredMethod("onCleared")
        onClearedMethod.isAccessible = true
        onClearedMethod.invoke(vm)
        assertFalse("clean_render cache file must be removed in onCleared", cleanCacheFile.exists())
    }

    @Test
    fun `backup restore clears stale safTreeUri and strips ungranted originUri and safDocumentUri`() = runBlocking {
        val repo = app.repository
        val uid = UUID.randomUUID().toString()

        val folder = FolderEntity(
            id = "f_bk_$uid",
            name = "SyncedBackupFolder",
            safTreeUri = "content://ungranted.provider/tree/$uid"
        )
        repo.insertOrUpdateFolder(folder)

        val pdfFile = createValidPdf(File(repo.documentsDir, "bk_doc_$uid.pdf"))
        val wsDoc = DocumentEntity(
            id = "doc_bk_ws_$uid",
            name = "SyncedBackupDoc.pdf",
            folderId = folder.id,
            filePath = pdfFile.absolutePath,
            originType = DocumentOrigin.WORKSPACE.name,
            safDocumentUri = "content://ungranted.provider/doc/$uid",
            safLastModified = 5555L,
            canWriteBack = true,
            pageCount = 1,
            sizeBytes = pdfFile.length()
        )
        val owDoc = DocumentEntity(
            id = "doc_bk_ow_$uid",
            name = "ExternalBackupDoc.pdf",
            folderId = null,
            filePath = createValidPdf(File(repo.documentsDir, "bk_ow_$uid.pdf")).absolutePath,
            originType = DocumentOrigin.OPEN_WITH.name,
            originUri = "content://ungranted.provider/origin/$uid",
            canWriteBack = true,
            pageCount = 1,
            sizeBytes = pdfFile.length()
        )
        repo.insertDocument(wsDoc)
        repo.insertDocument(owDoc)

        val zipFile = File(app.cacheDir, "bk_sanitize_$uid.zip")
        assertTrue(BackupAndReminderManager.exportFullBackupZip(app, Uri.fromFile(zipFile)))

        app.database.folderDao().deleteById(folder.id)
        app.database.documentDao().hardDelete(wsDoc.id)
        app.database.documentDao().hardDelete(owDoc.id)

        assertTrue(BackupAndReminderManager.importBackupZip(app, Uri.fromFile(zipFile)))

        val restoredFolder = repo.getFolderById(folder.id)!!
        assertNull("safTreeUri must be cleared on restore", restoredFolder.safTreeUri)

        val restoredWsDoc = repo.getDocumentById(wsDoc.id)!!
        assertNull("ungranted safDocumentUri must be cleared on restore", restoredWsDoc.safDocumentUri)
        assertNull(restoredWsDoc.safLastModified)
        assertTrue("workspace doc remains locally editable after restore", restoredWsDoc.canWriteBack)

        val restoredOwDoc = repo.getDocumentById(owDoc.id)!!
        assertNull("ungranted originUri must be cleared on restore", restoredOwDoc.originUri)
        assertFalse("ungranted OPEN_WITH doc must not claim external writeBack", restoredOwDoc.canWriteBack)
    }

    /**
     * Lightweight real DocumentsProvider backed by a temp folder for Robolectric SAF sync testing.
     */
    class TestSafDocumentsProvider : DocumentsProvider() {
        private var rootDir: File? = null

        fun bindRootDir(dir: File) {
            rootDir = dir
        }

        override fun onCreate(): Boolean = true

        private fun resolveFile(docId: String): File {
            val root = requireNotNull(rootDir)
            if (docId == "root" || docId.isBlank()) return root
            return File(root, docId)
        }

        private fun toDocId(file: File): String {
            val root = requireNotNull(rootDir)
            if (file.canonicalPath == root.canonicalPath) return "root"
            return file.relativeTo(root).path
        }

        private fun appendDocRow(cursor: MatrixCursor, file: File) {
            val isDir = file.isDirectory
            val mime = if (isDir) DocumentsContract.Document.MIME_TYPE_DIR else "application/pdf"
            var flags = DocumentsContract.Document.FLAG_SUPPORTS_DELETE or
                DocumentsContract.Document.FLAG_SUPPORTS_RENAME or
                DocumentsContract.Document.FLAG_SUPPORTS_MOVE
            flags = flags or if (isDir) {
                DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE
            } else {
                DocumentsContract.Document.FLAG_SUPPORTS_WRITE
            }
            cursor.newRow().apply {
                add(DocumentsContract.Document.COLUMN_DOCUMENT_ID, toDocId(file))
                add(DocumentsContract.Document.COLUMN_DISPLAY_NAME, file.name)
                add(DocumentsContract.Document.COLUMN_MIME_TYPE, mime)
                add(DocumentsContract.Document.COLUMN_LAST_MODIFIED, file.lastModified())
                add(DocumentsContract.Document.COLUMN_FLAGS, flags)
                add(DocumentsContract.Document.COLUMN_SIZE, if (isDir) 0L else file.length())
            }
        }

        private fun defaultProjection(projection: Array<out String>?): Array<String> {
            return projection?.map { it }?.toTypedArray() ?: arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_FLAGS,
                DocumentsContract.Document.COLUMN_SIZE
            )
        }

        override fun queryRoots(projection: Array<out String>?): Cursor {
            val cols = projection?.map { it }?.toTypedArray() ?: arrayOf(
                DocumentsContract.Root.COLUMN_ROOT_ID,
                DocumentsContract.Root.COLUMN_DOCUMENT_ID,
                DocumentsContract.Root.COLUMN_TITLE,
                DocumentsContract.Root.COLUMN_FLAGS
            )
            val cursor = MatrixCursor(cols)
            cursor.newRow().apply {
                add(DocumentsContract.Root.COLUMN_ROOT_ID, "root")
                add(DocumentsContract.Root.COLUMN_DOCUMENT_ID, "root")
                add(DocumentsContract.Root.COLUMN_TITLE, "Test Workspace")
                add(
                    DocumentsContract.Root.COLUMN_FLAGS,
                    DocumentsContract.Root.FLAG_SUPPORTS_CREATE or DocumentsContract.Root.FLAG_LOCAL_ONLY
                )
            }
            return cursor
        }

        override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
            val cursor = MatrixCursor(defaultProjection(projection))
            val file = resolveFile(documentId)
            if (file.exists()) appendDocRow(cursor, file)
            return cursor
        }

        override fun queryChildDocuments(
            parentDocumentId: String,
            projection: Array<out String>?,
            sortOrder: String?
        ): Cursor {
            val cursor = MatrixCursor(defaultProjection(projection))
            val dir = resolveFile(parentDocumentId)
            dir.listFiles()?.forEach { child -> appendDocRow(cursor, child) }
            return cursor
        }

        override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
            val parent = resolveFile(parentDocumentId)
            val target = File(parent, displayName)
            if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                target.mkdirs()
            } else {
                target.parentFile?.mkdirs()
                target.createNewFile()
            }
            return toDocId(target)
        }

        override fun renameDocument(documentId: String, displayName: String): String {
            val src = resolveFile(documentId)
            val dst = File(src.parentFile, displayName)
            src.renameTo(dst)
            return toDocId(dst)
        }

        override fun moveDocument(
            sourceDocumentId: String,
            sourceParentDocumentId: String,
            targetParentDocumentId: String
        ): String {
            val src = resolveFile(sourceDocumentId)
            val dstParent = resolveFile(targetParentDocumentId)
            val dst = File(dstParent, src.name)
            src.renameTo(dst)
            return toDocId(dst)
        }

        override fun deleteDocument(documentId: String) {
            val file = resolveFile(documentId)
            file.deleteRecursively()
        }

        override fun openDocument(
            documentId: String,
            mode: String,
            signal: CancellationSignal?
        ): ParcelFileDescriptor {
            val file = resolveFile(documentId)
            val modeBits = ParcelFileDescriptor.parseMode(mode)
            return ParcelFileDescriptor.open(file, modeBits)
        }
    }
}
