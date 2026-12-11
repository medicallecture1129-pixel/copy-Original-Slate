package com.example.pdf

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.NotePdfApp
import com.example.R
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupManifestEntry(
    val zipPath: String,
    val sizeBytes: Long,
    val lastModified: Long
)

@Serializable
data class BackupManifest(
    val version: Int = 2,
    val incremental: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val includedCount: Int = 0,
    val skippedUnchangedCount: Int = 0,
    val entries: List<BackupManifestEntry> = emptyList()
)

data class BackupExportResult(
    val success: Boolean,
    val exportedCount: Int = 0,
    val skippedUnchangedCount: Int = 0,
    val isIncremental: Boolean = false
)

data class BackupProgressState(
    val fraction: Float,
    val processedFiles: Int,
    val totalFiles: Int,
    val isIncremental: Boolean,
    val isRestore: Boolean
)

object BackupAndReminderManager {
    private val manifestJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private const val MANIFEST_ZIP_NAME = "backup_manifest.json"
    private const val MANIFEST_LOCAL_NAME = "last_backup_manifest.json"

    suspend fun exportFullBackupZip(context: Context, targetUri: Uri): Boolean =
        exportBackupZipDetailed(context, targetUri, incremental = false).success

    suspend fun exportBackupZipDetailed(
        context: Context,
        targetUri: Uri,
        incremental: Boolean,
        onProgress: (processed: Int, total: Int, fraction: Float) -> Unit = { _, _, _ -> }
    ): BackupExportResult = withContext(Dispatchers.IO) {
        val snapDb = File(context.cacheDir, "backup_snapshot_${System.currentTimeMillis()}.db")
        try {
            val app = context.applicationContext as NotePdfApp
            val writableDb = app.database.openHelper.writableDatabase
            val vacuumed = runCatching {
                snapDb.delete()
                writableDb.execSQL("VACUUM INTO '${snapDb.absolutePath.replace("'", "''")}'")
                snapDb.exists() && snapDb.length() > 0L
            }.getOrDefault(false)

            val dbFile = writableDb.path?.takeIf { it.isNotBlank() }?.let { File(it) }
                ?: context.getDatabasePath("notepdf_database.db")
            if (!vacuumed) {
                runCatching {
                    writableDb.query("PRAGMA wal_checkpoint(TRUNCATE)").use { c ->
                        c.moveToFirst()
                    }
                }
            }
            val walFile = File(dbFile.absolutePath + "-wal")
            val shmFile = File(dbFile.absolutePath + "-shm")
            val dsFile = File(context.filesDir, "datastore/notepdf_settings.preferences_pb")
            val vaultPrefs = File(context.applicationInfo.dataDir, "shared_prefs/slate_vault_index_key.xml")
            val treeUriStr = runCatching { app.settingsRepository.settingsFlow.first().workspaceTreeUri }.getOrNull()
            val vaultRoot = app.repository.resolveVaultRoot(treeUriStr)
            val syncReal = RealPathResolver.resolveTreeRealPath(context, treeUriStr)

            // Always include atomic DB + prefs files
            val coreFiles = mutableListOf<Pair<File, String>>()
            if (vacuumed) {
                coreFiles.add(snapDb to "db/notepdf_database.db")
            } else {
                if (dbFile.exists()) coreFiles.add(dbFile to "db/notepdf_database.db")
                if (walFile.exists() && walFile.length() > 0L) coreFiles.add(walFile to "db/notepdf_database.db-wal")
                if (shmFile.exists() && shmFile.length() > 0L) coreFiles.add(shmFile to "db/notepdf_database.db-shm")
            }
            if (dsFile.exists()) coreFiles.add(dsFile to "datastore/notepdf_settings.preferences_pb")
            if (vaultPrefs.exists()) coreFiles.add(vaultPrefs to "vault_prefs/slate_vault_index_key.xml")

            // Collect data files whose changes we can diff against last_backup_manifest.json
            val assetFiles = mutableListOf<Pair<File, String>>()
            collectDirFiles(app.repository.documentsDir, "documents", assetFiles)
            collectDirFiles(app.repository.mediaDir, "media", assetFiles)
            collectDirFiles(app.repository.audioDir, "audio", assetFiles)
            collectDirFiles(app.repository.thumbsDir, "thumbs", assetFiles)
            collectDirFiles(app.repository.versionsDir, "versions", assetFiles)
            collectDirFiles(vaultRoot, "vault", assetFiles)
            if (!syncReal.isNullOrBlank()) {
                val syncDir = File(syncReal)
                if (syncDir.exists() && syncDir.isDirectory) {
                    syncDir.walkTopDown()
                        .filter { it.isFile && !it.absolutePath.contains("/.AppTrash/") && !it.absolutePath.contains("/.Vault/") }
                        .forEach { f ->
                            val rel = f.relativeTo(syncDir).path.replace('\\', '/')
                            assetFiles.add(f to "sync_workspace/$rel")
                        }
                }
            }

            val manifestFile = File(app.repository.backupsDir, MANIFEST_LOCAL_NAME)
            val prevEntries = if (incremental && manifestFile.exists()) {
                runCatching {
                    manifestJson.decodeFromString<BackupManifest>(manifestFile.readText()).entries
                }.getOrDefault(emptyList()).associateBy { it.zipPath }
            } else {
                emptyMap()
            }

            val filesToPack = mutableListOf<Pair<File, String>>()
            filesToPack.addAll(coreFiles)
            var skippedUnchanged = 0
            val newManifestEntries = ArrayList<BackupManifestEntry>(assetFiles.size)

            for ((file, zipPath) in assetFiles) {
                val len = file.length()
                val mod = file.lastModified()
                newManifestEntries.add(BackupManifestEntry(zipPath = zipPath, sizeBytes = len, lastModified = mod))
                val prev = prevEntries[zipPath]
                if (incremental && prev != null && prev.sizeBytes == len && prev.lastModified == mod) {
                    skippedUnchanged++
                } else {
                    filesToPack.add(file to zipPath)
                }
            }

            val totalToPack = filesToPack.size.coerceAtLeast(1)
            onProgress(0, totalToPack, 0.02f)

            val manifestPayload = BackupManifest(
                version = 2,
                incremental = incremental && prevEntries.isNotEmpty(),
                createdAt = System.currentTimeMillis(),
                includedCount = filesToPack.size,
                skippedUnchangedCount = skippedUnchanged,
                entries = newManifestEntries
            )

            val wrote = context.contentResolver.openOutputStream(targetUri)?.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                    var processed = 0
                    filesToPack.forEach { (file, entryName) ->
                        if (file.exists()) {
                            addFileToZip(zos, file, entryName)
                        }
                        processed++
                        onProgress(processed, totalToPack, (processed.toFloat() / totalToPack).coerceIn(0.02f, 0.96f))
                    }
                    val manifestBytes = manifestJson.encodeToString(manifestPayload).toByteArray(Charsets.UTF_8)
                    zos.putNextEntry(ZipEntry(MANIFEST_ZIP_NAME))
                    zos.write(manifestBytes)
                    zos.closeEntry()
                }
                true
            } ?: false

            if (!wrote) {
                return@withContext BackupExportResult(success = false)
            }

            runCatching {
                manifestFile.parentFile?.mkdirs()
                manifestFile.writeText(manifestJson.encodeToString(manifestPayload))
            }
            onProgress(totalToPack, totalToPack, 1f)
            BackupExportResult(
                success = true,
                exportedCount = filesToPack.size,
                skippedUnchangedCount = skippedUnchanged,
                isIncremental = incremental && prevEntries.isNotEmpty()
            )
        } catch (_: Throwable) {
            BackupExportResult(success = false)
        } finally {
            runCatching { snapDb.delete() }
        }
    }

    suspend fun importBackupZip(context: Context, sourceUri: Uri): Boolean =
        importBackupZipWithProgress(context, sourceUri)

    suspend fun importBackupZipWithProgress(
        context: Context,
        sourceUri: Uri,
        onProgress: (processed: Int, total: Int, fraction: Float) -> Unit = { _, _, _ -> }
    ): Boolean = withContext(Dispatchers.IO) {
        val app = context.applicationContext as NotePdfApp
        val stamp = System.currentTimeMillis()
        val tempDb = File(context.cacheDir, "restore_db_$stamp.db")
        val tempWal = File(tempDb.absolutePath + "-wal")
        val tempShm = File(tempDb.absolutePath + "-shm")
        var restoredAnyData = false
        try {
            val treeUriStr = runCatching { app.settingsRepository.settingsFlow.first().workspaceTreeUri }.getOrNull()
            val vaultRoot = app.repository.resolveVaultRoot(treeUriStr)
            val syncReal = RealPathResolver.resolveTreeRealPath(context, treeUriStr)?.let { File(it) }
            var totalZipEntries = 0
            context.contentResolver.openInputStream(sourceUri)?.use { countIn ->
                ZipInputStream(BufferedInputStream(countIn)).use { countZis ->
                    var e = countZis.nextEntry
                    while (e != null) {
                        if (!e.isDirectory) totalZipEntries++
                        countZis.closeEntry()
                        e = countZis.nextEntry
                    }
                }
            }
            val safeTotal = totalZipEntries.coerceAtLeast(1)
            onProgress(0, safeTotal, 0.02f)

            var hasDbEntry = false
            var processed = 0
            context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
                ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                    var entry: ZipEntry? = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!entry.isDirectory && !name.contains("..")) {
                            val targetFile: File? = when {
                                name == MANIFEST_ZIP_NAME -> null
                                name == "db/notepdf_database.db" -> {
                                    hasDbEntry = true
                                    tempDb
                                }
                                name == "db/notepdf_database.db-wal" -> tempWal
                                name == "db/notepdf_database.db-shm" -> tempShm
                                name == "datastore/notepdf_settings.preferences_pb" ->
                                    File(context.filesDir, "datastore/notepdf_settings.preferences_pb")
                                name == "vault_prefs/slate_vault_index_key.xml" ->
                                    File(context.applicationInfo.dataDir, "shared_prefs/slate_vault_index_key.xml")
                                name.startsWith("documents/") ->
                                    File(app.repository.documentsDir, name.removePrefix("documents/"))
                                name.startsWith("media/") ->
                                    File(app.repository.mediaDir, name.removePrefix("media/"))
                                name.startsWith("audio/") ->
                                    File(app.repository.audioDir, name.removePrefix("audio/"))
                                name.startsWith("thumbs/") ->
                                    File(app.repository.thumbsDir, name.removePrefix("thumbs/"))
                                name.startsWith("versions/") ->
                                    File(app.repository.versionsDir, name.removePrefix("versions/"))
                                name.startsWith("vault/") ->
                                    File(vaultRoot, name.removePrefix("vault/"))
                                name.startsWith("sync_workspace/") && syncReal != null && syncReal.canWrite() ->
                                    File(syncReal, name.removePrefix("sync_workspace/"))
                                else -> null
                            }
                            if (targetFile != null) {
                                targetFile.parentFile?.mkdirs()
                                FileOutputStream(targetFile).use { out -> zis.copyTo(out) }
                                restoredAnyData = true
                            }
                            processed++
                            onProgress(processed, safeTotal, ((processed.toFloat() / safeTotal) * 0.88f).coerceIn(0.02f, 0.88f))
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: return@withContext false

            if (hasDbEntry && tempDb.exists() && tempDb.length() > 0L) {
                onProgress(safeTotal, safeTotal, 0.92f)
                importDatabaseIntoLiveRoom(app, tempDb)
                restoredAnyData = true
            }
            onProgress(safeTotal, safeTotal, 1f)
            restoredAnyData
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { tempDb.delete() }
            runCatching { tempWal.delete() }
            runCatching { tempShm.delete() }
        }
    }

    private suspend fun importDatabaseIntoLiveRoom(app: NotePdfApp, backupDbFile: File) {
        val db = SQLiteDatabase.openDatabase(backupDbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            val existingTables = HashSet<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                while (c.moveToNext()) {
                    existingTables.add(c.getString(0))
                }
            }

            fun remapLocalPath(oldPath: String?, targetDir: File): String? {
                if (oldPath.isNullOrBlank()) return null
                val candidate = File(targetDir, File(oldPath).name)
                return if (candidate.exists()) candidate.absolutePath else oldPath
            }

            fun remapRequiredPath(oldPath: String, targetDir: File): String {
                val candidate = File(targetDir, File(oldPath).name)
                return if (candidate.exists()) candidate.absolutePath else oldPath
            }

            val grantedReadUris = runCatching {
                app.contentResolver.persistedUriPermissions.filter { it.isReadPermission }.map { it.uri.toString() }.toSet()
            }.getOrDefault(emptySet())
            val grantedWriteUris = runCatching {
                app.contentResolver.persistedUriPermissions.filter { it.isWritePermission }.map { it.uri.toString() }.toSet()
            }.getOrDefault(emptySet())

            val folders = mutableListOf<FolderEntity>()
            if ("folders" in existingTables) {
                db.rawQuery("SELECT * FROM folders", null).use { c ->
                    while (c.moveToNext()) {
                        folders.add(
                            FolderEntity(
                                id = c.str("id"),
                                name = c.str("name"),
                                parentId = c.strOrNull("parentId"),
                                colorHex = c.strOrNull("colorHex") ?: "#3B5BDB",
                                iconName = c.strOrNull("iconName") ?: "folder",
                                iconColorHex = c.strOrNull("iconColorHex") ?: "#FFFFFF",
                                isPinned = c.bool("isPinned"),
                                isLocked = c.bool("isLocked"),
                                lockMode = c.strOrNull("lockMode") ?: "SIMPLE",
                                isSecureLocked = c.bool("isSecureLocked", false),
                                lockSalt = c.strOrNull("lockSalt"),
                                recoveryKeyHash = c.strOrNull("recoveryKeyHash"),
                                vaultBiometricAllowed = c.bool("vaultBiometricAllowed", true),
                                safTreeUri = null,
                                createdAt = c.lng("createdAt"),
                                updatedAt = c.lng("updatedAt")
                            )
                        )
                    }
                }
            }

            val vaultRoot = app.repository.resolveVaultRoot(
                runCatching { app.settingsRepository.settingsFlow.first().workspaceTreeUri }.getOrNull()
            )
            val documents = mutableListOf<DocumentEntity>()
            if ("documents" in existingTables) {
                db.rawQuery("SELECT * FROM documents", null).use { c ->
                    while (c.moveToNext()) {
                        val rawFilePath = c.str("filePath")
                        val rawResolved = c.strOrNull("resolvedPath")
                        val rawThumb = c.strOrNull("thumbPath")
                        val rawDraft = c.strOrNull("draftPath")
                        val rawOriginUri = c.strOrNull("originUri")?.takeIf { it in grantedReadUris }
                        val rawSafUri = c.strOrNull("safDocumentUri")?.takeIf { it in grantedReadUris }
                        val originType = c.strOrNull("originType") ?: "WORKSPACE"
                        val isSecure = c.bool("isSecureLocked", false)
                        val vaultItem = c.strOrNull("vaultItemId")
                        val recomputedWriteBack = when {
                            rawSafUri != null -> rawSafUri in grantedWriteUris
                            rawOriginUri != null -> rawOriginUri in grantedWriteUris
                            originType == "OPEN_WITH" -> false
                            else -> true
                        }
                        val targetDir = if (isSecure) vaultRoot else app.repository.documentsDir
                        documents.add(
                            DocumentEntity(
                                id = c.str("id"),
                                name = c.str("name"),
                                folderId = c.strOrNull("folderId"),
                                filePath = remapRequiredPath(rawFilePath, targetDir),
                                originUri = rawOriginUri,
                                sourceKey = if (rawSafUri == null && rawOriginUri == null) null else c.strOrNull("sourceKey"),
                                resolvedPath = remapLocalPath(rawResolved, app.repository.documentsDir),
                                thumbPath = remapLocalPath(rawThumb, app.repository.thumbsDir),
                                pageCount = c.integer("pageCount", 1),
                                sizeBytes = c.lng("sizeBytes"),
                                isFavorite = c.bool("isFavorite"),
                                isReadOnly = c.bool("isReadOnly"),
                                lastOpenedPage = c.integer("lastOpenedPage", 0),
                                lastOpenedAt = c.lng("lastOpenedAt"),
                                notes = c.strOrNull("notes") ?: "",
                                reminderAt = c.lngOrNull("reminderAt"),
                                deletedAt = c.lngOrNull("deletedAt"),
                                originType = originType,
                                mimeType = c.strOrNull("mimeType") ?: "application/pdf",
                                sourceFormat = c.strOrNull("sourceFormat") ?: "PDF",
                                canWriteBack = recomputedWriteBack,
                                lastSavedAt = c.lngOrNull("lastSavedAt"),
                                lastSavedHash = c.strOrNull("lastSavedHash"),
                                openedDiskLastModified = c.lngOrNull("openedDiskLastModified"),
                                draftPath = remapLocalPath(rawDraft, app.repository.draftsDir),
                                safDocumentUri = rawSafUri,
                                safLastModified = if (rawSafUri != null) c.lngOrNull("safLastModified") else null,
                                driveFileId = c.strOrNull("driveFileId"),
                                driveLastHash = c.strOrNull("driveLastHash"),
                                isSecureLocked = isSecure,
                                vaultItemId = vaultItem,
                                lastSaveMs = c.lngOrNull("lastSaveMs"),
                                lastSaveWasIncremental = c.bool("lastSaveWasIncremental", false),
                                createdAt = c.lng("createdAt"),
                                updatedAt = c.lng("updatedAt")
                            )
                        )
                    }
                }
            }

            val annotations = mutableListOf<AnnotationEntity>()
            if ("annotations" in existingTables) {
                db.rawQuery("SELECT * FROM annotations", null).use { c ->
                    while (c.moveToNext()) {
                        annotations.add(
                            AnnotationEntity(
                                id = c.str("id"),
                                documentId = c.str("documentId"),
                                pageIndex = c.integer("pageIndex", 0),
                                type = c.str("type"),
                                geometryJson = c.str("geometryJson"),
                                colorArgb = c.integer("colorArgb", 0xFF000000.toInt()),
                                strokeWidth = c.flt("strokeWidth", 3f),
                                opacity = c.flt("opacity", 1f),
                                createdAt = c.lng("createdAt")
                            )
                        )
                    }
                }
            }

            val bookmarks = mutableListOf<BookmarkEntity>()
            if ("bookmarks" in existingTables) {
                db.rawQuery("SELECT * FROM bookmarks", null).use { c ->
                    while (c.moveToNext()) {
                        bookmarks.add(
                            BookmarkEntity(
                                id = c.str("id"),
                                documentId = c.str("documentId"),
                                pageIndex = c.integer("pageIndex", 0),
                                title = c.str("title"),
                                createdAt = c.lng("createdAt")
                            )
                        )
                    }
                }
            }

            val tags = mutableListOf<TagEntity>()
            if ("tags" in existingTables) {
                db.rawQuery("SELECT * FROM tags", null).use { c ->
                    while (c.moveToNext()) {
                        tags.add(
                            TagEntity(
                                id = c.str("id"),
                                name = c.str("name"),
                                colorHex = c.strOrNull("colorHex") ?: "#0D9488"
                            )
                        )
                    }
                }
            }

            val docTagRefs = mutableListOf<DocumentTagCrossRef>()
            if ("document_tags" in existingTables) {
                db.rawQuery("SELECT * FROM document_tags", null).use { c ->
                    while (c.moveToNext()) {
                        docTagRefs.add(DocumentTagCrossRef(c.str("documentId"), c.str("tagId")))
                    }
                }
            }

            val folderTagRefs = mutableListOf<FolderTagCrossRef>()
            if ("folder_tags" in existingTables) {
                db.rawQuery("SELECT * FROM folder_tags", null).use { c ->
                    while (c.moveToNext()) {
                        folderTagRefs.add(FolderTagCrossRef(c.str("folderId"), c.str("tagId")))
                    }
                }
            }

            val penPresets = mutableListOf<PenPresetEntity>()
            if ("pen_presets" in existingTables) {
                db.rawQuery("SELECT * FROM pen_presets", null).use { c ->
                    while (c.moveToNext()) {
                        penPresets.add(
                            PenPresetEntity(
                                id = c.str("id"),
                                name = c.str("name"),
                                tool = c.str("tool"),
                                colorArgb = c.integer("colorArgb", 0xFF2563EB.toInt()),
                                width = c.flt("width", 3.5f),
                                opacity = c.flt("opacity", 1f),
                                sortOrder = c.integer("sortOrder", 0)
                            )
                        )
                    }
                }
            }

            val signatures = mutableListOf<SavedSignatureEntity>()
            if ("saved_signatures" in existingTables) {
                db.rawQuery("SELECT * FROM saved_signatures", null).use { c ->
                    while (c.moveToNext()) {
                        signatures.add(
                            SavedSignatureEntity(
                                id = c.str("id"),
                                name = c.str("name"),
                                pointsJson = c.str("pointsJson"),
                                imagePath = remapLocalPath(c.strOrNull("imagePath"), app.repository.mediaDir),
                                createdAt = c.lng("createdAt")
                            )
                        )
                    }
                }
            }

            val audioNotes = mutableListOf<AudioNoteEntity>()
            if ("audio_notes" in existingTables) {
                db.rawQuery("SELECT * FROM audio_notes", null).use { c ->
                    while (c.moveToNext()) {
                        audioNotes.add(
                            AudioNoteEntity(
                                id = c.str("id"),
                                documentId = c.str("documentId"),
                                pageIndex = c.integer("pageIndex", 0),
                                filePath = remapRequiredPath(c.str("filePath"), app.repository.audioDir),
                                title = c.str("title"),
                                durationMs = c.lng("durationMs"),
                                createdAt = c.lng("createdAt")
                            )
                        )
                    }
                }
            }

            val flashcards = mutableListOf<FlashcardEntity>()
            if ("flashcards" in existingTables) {
                db.rawQuery("SELECT * FROM flashcards", null).use { c ->
                    val idxEf = c.getColumnIndex("easeFactor")
                    val idxInt = c.getColumnIndex("intervalDays")
                    val idxRep = c.getColumnIndex("repetitions")
                    val idxLast = c.getColumnIndex("lastReviewedAt")
                    while (c.moveToNext()) {
                        flashcards.add(
                            FlashcardEntity(
                                id = c.str("id"),
                                documentId = c.str("documentId"),
                                pageIndex = c.integer("pageIndex", 0),
                                question = c.str("question"),
                                answer = c.str("answer"),
                                status = c.strOrNull("status") ?: "NEW",
                                nextReviewAt = c.lng("nextReviewAt"),
                                easeFactor = if (idxEf >= 0 && !c.isNull(idxEf)) c.getFloat(idxEf) else 2.5f,
                                intervalDays = if (idxInt >= 0 && !c.isNull(idxInt)) c.getInt(idxInt) else 0,
                                repetitions = if (idxRep >= 0 && !c.isNull(idxRep)) c.getInt(idxRep) else 0,
                                lastReviewedAt = if (idxLast >= 0 && !c.isNull(idxLast)) c.getLong(idxLast) else null,
                                createdAt = c.lng("createdAt")
                            )
                        )
                    }
                }
            }

            val snapshots = mutableListOf<VersionSnapshotEntity>()
            if ("version_snapshots" in existingTables) {
                db.rawQuery("SELECT * FROM version_snapshots", null).use { c ->
                    while (c.moveToNext()) {
                        snapshots.add(
                            VersionSnapshotEntity(
                                id = c.str("id"),
                                documentId = c.str("documentId"),
                                snapshotPath = remapRequiredPath(c.str("snapshotPath"), app.repository.versionsDir),
                                annotationsJson = c.str("annotationsJson"),
                                pageCount = c.integer("pageCount", 1),
                                sizeBytes = c.lng("sizeBytes"),
                                label = c.strOrNull("label") ?: "",
                                createdAt = c.lng("createdAt")
                            )
                        )
                    }
                }
            }

            val studySessions = mutableListOf<StudySessionEntity>()
            if ("study_sessions" in existingTables) {
                db.rawQuery("SELECT * FROM study_sessions", null).use { c ->
                    while (c.moveToNext()) {
                        studySessions.add(
                            StudySessionEntity(
                                id = c.str("id"),
                                documentId = c.str("documentId"),
                                dateKey = c.str("dateKey"),
                                pagesRead = c.integer("pagesRead", 0),
                                durationSeconds = c.lng("durationSeconds"),
                                createdAt = c.lng("createdAt")
                            )
                        )
                    }
                }
            }

            val pageOcrs = mutableListOf<PageOcrEntity>()
            if ("page_ocr_text" in existingTables) {
                db.rawQuery("SELECT * FROM page_ocr_text", null).use { c ->
                    while (c.moveToNext()) {
                        pageOcrs.add(
                            PageOcrEntity(
                                documentId = c.str("documentId"),
                                pageIndex = c.integer("pageIndex", 0),
                                extractedText = c.str("extractedText"),
                                updatedAt = c.lng("updatedAt")
                            )
                        )
                    }
                }
            }

            val trackedFiles = mutableListOf<TrackedFileEntity>()
            if ("tracked_files" in existingTables) {
                db.rawQuery("SELECT * FROM tracked_files", null).use { c ->
                    while (c.moveToNext()) {
                        trackedFiles.add(
                            TrackedFileEntity(
                                id = c.str("id"),
                                documentId = c.str("documentId"),
                                name = c.str("name"),
                                originKind = c.strOrNull("originKind") ?: "SYNCED",
                                realPath = c.strOrNull("realPath"),
                                contentUri = c.strOrNull("contentUri"),
                                safDocumentUri = c.strOrNull("safDocumentUri"),
                                mimeType = c.strOrNull("mimeType") ?: "application/pdf",
                                syncEngine = c.strOrNull("syncEngine") ?: "App Storage",
                                pageCount = c.integer("pageCount", 1),
                                sizeBytes = c.lng("sizeBytes"),
                                diskLastModified = c.lng("diskLastModified"),
                                isMissing = c.bool("isMissing", false),
                                lastOpenedAt = c.lng("lastOpenedAt"),
                                updatedAt = c.lng("updatedAt")
                            )
                        )
                    }
                }
            }

            val trashEntries = mutableListOf<TrashEntryEntity>()
            if ("trash_entries" in existingTables) {
                db.rawQuery("SELECT * FROM trash_entries", null).use { c ->
                    while (c.moveToNext()) {
                        trashEntries.add(
                            TrashEntryEntity(
                                trashId = c.str("trashId"),
                                documentId = c.strOrNull("documentId"),
                                folderId = c.strOrNull("folderId"),
                                originalName = c.str("originalName"),
                                originalFolderId = c.strOrNull("originalFolderId"),
                                originalRelativePath = c.strOrNull("originalRelativePath") ?: "",
                                originalDiskPath = c.strOrNull("originalDiskPath"),
                                mimeType = c.strOrNull("mimeType") ?: "application/pdf",
                                sizeBytes = c.lng("sizeBytes"),
                                pageCount = c.integer("pageCount", 1),
                                deletedAt = c.lng("deletedAt"),
                                expiresAt = c.lng("expiresAt"),
                                isFolder = c.bool("isFolder", false),
                                trashDirPath = c.str("trashDirPath"),
                                payloadJson = c.strOrNull("payloadJson") ?: "{}"
                            )
                        )
                    }
                }
            }

            val liveDb = app.database
            liveDb.withTransaction {
                folders.forEach { liveDb.folderDao().insert(it) }
                documents.forEach { liveDb.documentDao().insert(it) }
                if (annotations.isNotEmpty()) liveDb.annotationDao().insertAll(annotations)
                bookmarks.forEach { liveDb.bookmarkDao().insert(it) }
                tags.forEach { liveDb.tagDao().insertTag(it) }
                docTagRefs.forEach { liveDb.tagDao().addTagToDocument(it) }
                folderTagRefs.forEach { liveDb.tagDao().addTagToFolder(it) }
                if (penPresets.isNotEmpty()) liveDb.penPresetDao().insertAll(penPresets)
                signatures.forEach { liveDb.extrasDao().insertSignature(it) }
                audioNotes.forEach { liveDb.extrasDao().insertAudioNote(it) }
                flashcards.forEach { liveDb.extrasDao().insertFlashcard(it) }
                snapshots.forEach { liveDb.extrasDao().insertVersion(it) }
                studySessions.forEach { liveDb.extrasDao().insertStudySession(it) }
                pageOcrs.forEach { liveDb.extrasDao().upsertOcrText(it) }
                if (trackedFiles.isNotEmpty()) {
                    liveDb.trackedFileDao().upsertAll(trackedFiles)
                }
                trashEntries.forEach { liveDb.trashDao().insert(it) }
            }
            app.repository.refreshAllTrackedFiles(null)
        } finally {
            runCatching { db.close() }
        }
    }

    private fun Cursor.str(col: String): String {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else ""
    }

    private fun Cursor.strOrNull(col: String): String? {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else null
    }

    private fun Cursor.integer(col: String, fallback: Int): Int {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) else fallback
    }

    private fun Cursor.lng(col: String, fallback: Long = 0L): Long {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else fallback
    }

    private fun Cursor.lngOrNull(col: String): Long? {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else null
    }

    private fun Cursor.flt(col: String, fallback: Float): Float {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getFloat(idx) else fallback
    }

    private fun Cursor.bool(col: String, fallback: Boolean = false): Boolean {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) != 0 else fallback
    }

    private fun collectDirFiles(dir: File, prefix: String, out: MutableList<Pair<File, String>>) {
        if (!dir.exists()) return
        dir.walkTopDown().filter { it.isFile }.forEach { f ->
            val rel = f.relativeTo(dir).path.replace("\\", "/")
            out.add(f to "$prefix/$rel")
        }
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryName: String) {
        zos.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { it.copyTo(zos) }
        zos.closeEntry()
    }

    fun scheduleDocumentReminder(context: Context, docId: String, docName: String, delayMinutes: Long) {
        val data = Data.Builder()
            .putString("docId", docId)
            .putString("docName", docName)
            .build()
        val req = OneTimeWorkRequestBuilder<DocumentReminderWorker>()
            .setInitialDelay(delayMinutes.coerceAtLeast(1), TimeUnit.MINUTES)
            .setInputData(data)
            .build()
        WorkManager.getInstance(context).enqueue(req)
    }

    fun setPeriodicAutoBackup(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (enabled) {
            val req = PeriodicWorkRequestBuilder<AutoBackupWorker>(24, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork("notepdf_auto_backup", ExistingPeriodicWorkPolicy.KEEP, req)
        } else {
            wm.cancelUniqueWork("notepdf_auto_backup")
        }
    }
}

class DocumentReminderWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val docId = inputData.getString("docId") ?: return Result.success()
        val docName = inputData.getString("docName") ?: "PDF Note"
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.aistudio.notepdf.ACTION_OPEN_DOC"
            putExtra("doc_id", docId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            docId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, NotePdfApp.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("SLATE Reminder")
            .setContentText(docName)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(docId.hashCode(), notif)
        return Result.success()
    }
}

class AutoBackupWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = context.applicationContext as NotePdfApp
        val autoFile = File(app.repository.backupsDir, "auto_backup_latest.zip")
        val uri = Uri.fromFile(autoFile)
        BackupAndReminderManager.exportFullBackupZip(context, uri)
        return Result.success()
    }
}
