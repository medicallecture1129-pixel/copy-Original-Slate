package com.example.pdf

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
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
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupAndReminderManager {

    /**
     * Exports a full backup ZIP.
     *
     * Deliberately EXCLUDED (security): the vault index key
     * (shared_prefs/slate_vault_index_key.xml — with it, anyone holding the ZIP
     * could decrypt locked_index.enc and brute-force the folder PIN offline),
     * the settings DataStore (contains the app PIN hash, trivially reversible
     * for a 4-digit PIN), and folders.recoveryKeyHash (nulled in the DB copy).
     * Consequence: settings/PIN are not restored from backup, and secure-folder
     * contents can only be unlocked after a restore on a device that still has
     * the original vault index key. The ZIP itself is still unencrypted —
     * treat it as sensitive.
     */
    suspend fun exportFullBackupZip(context: Context, targetUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val stamp = System.currentTimeMillis()
        val snapDb = File(context.cacheDir, "backup_snapshot_$stamp.db")
        val snapWal = File(snapDb.absolutePath + "-wal")
        val snapShm = File(snapDb.absolutePath + "-shm")
        try {
            val app = context.applicationContext as NotePdfApp
            val writableDb = app.database.openHelper.writableDatabase
            val vacuumed = runCatching {
                snapDb.delete()
                writableDb.execSQL("VACUUM INTO '${snapDb.absolutePath.replace("'", "''")}'")
                snapDb.exists() && snapDb.length() > 0L
            }.getOrDefault(false)

            if (!vacuumed) {
                // Fall back to copying the live DB + WAL into cache and letting
                // SQLite recover it there, so the copy can still be sanitized
                // below. Never export the raw live files unsanitized.
                val dbFile = writableDb.path?.takeIf { it.isNotBlank() }?.let { File(it) }
                    ?: context.getDatabasePath("notepdf_database.db")
                if (!dbFile.exists()) return@withContext false
                runCatching {
                    writableDb.query("PRAGMA wal_checkpoint(TRUNCATE)").use { c -> c.moveToFirst() }
                }
                dbFile.copyTo(snapDb, overwrite = true)
                File(dbFile.absolutePath + "-wal").takeIf { it.exists() }?.copyTo(snapWal, overwrite = true)
                File(dbFile.absolutePath + "-shm").takeIf { it.exists() }?.copyTo(snapShm, overwrite = true)
            }
            if (!snapDb.exists() || snapDb.length() == 0L) return@withContext false
            if (!sanitizeBackupDbCopy(snapDb)) return@withContext false

            // Build the ZIP in cache first: opening the target stream
            // truncates the previous backup immediately, so a mid-export
            // failure used to destroy the last good backup too.
            val tmpZip = File(context.cacheDir, "backup_export_$stamp.zip")
            try {
                ZipOutputStream(BufferedOutputStream(FileOutputStream(tmpZip))).use { zos ->
                    addFileToZip(zos, snapDb, "db/notepdf_database.db")
                    // NOTE: datastore/notepdf_settings.preferences_pb (PIN hash)
                    // and vault_prefs/slate_vault_index_key.xml (vault key) are
                    // intentionally NOT included. See KDoc above.
                    addDirToZip(zos, app.repository.documentsDir, "documents")
                    addDirToZip(zos, app.repository.mediaDir, "media")
                    addDirToZip(zos, app.repository.audioDir, "audio")
                    addDirToZip(zos, app.repository.thumbsDir, "thumbs")
                    addDirToZip(zos, app.repository.versionsDir, "versions")
                    val treeUriStr = runCatching { app.settingsRepository.settingsFlow.first().workspaceTreeUri }.getOrNull()
                    val vaultRoot = app.repository.resolveVaultRoot(treeUriStr)
                    addDirToZip(zos, vaultRoot, "vault")
                    val syncReal = RealPathResolver.resolveTreeRealPath(context, treeUriStr)
                    if (!syncReal.isNullOrBlank()) {
                        val syncDir = File(syncReal)
                        if (syncDir.exists() && syncDir.isDirectory) {
                            syncDir.walkTopDown()
                                .filter { it.isFile && !it.absolutePath.contains("/.AppTrash/") && !it.absolutePath.contains("/.Vault/") }
                                .forEach { f ->
                                    val rel = f.relativeTo(syncDir).path.replace('\\', '/')
                                    addFileToZip(zos, f, "sync_workspace/$rel")
                                }
                        }
                    }
                }
                if (!tmpZip.exists() || tmpZip.length() == 0L) return@withContext false
                val copied = runCatching {
                    context.contentResolver.openOutputStream(targetUri)?.use { rawOut ->
                        FileInputStream(tmpZip).use { it.copyTo(rawOut) }
                    } != null
                }.getOrDefault(false)
                if (!copied) return@withContext false
            } finally {
                runCatching { tmpZip.delete() }
            }
            true
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { snapDb.delete() }
            runCatching { snapWal.delete() }
            runCatching { snapShm.delete() }
        }
    }

    /** Nulls secret hashes in a backup DB copy and checkpoints it into a single file. */
    private fun sanitizeBackupDbCopy(dbCopy: File): Boolean {
        return runCatching {
            val db = SQLiteDatabase.openDatabase(
                dbCopy.absolutePath, null, SQLiteDatabase.OPEN_READWRITE
            )
            try {
                val folderCols = HashSet<String>()
                db.rawQuery("PRAGMA table_info(folders)", null).use { c ->
                    val nameIdx = c.getColumnIndex("name")
                    while (c.moveToNext()) {
                        if (nameIdx >= 0) c.getString(nameIdx)?.let { folderCols.add(it) }
                    }
                }
                if ("recoveryKeyHash" in folderCols) {
                    // Null only SECURE recovery hashes; a SIMPLE folder's
                    // salted PIN hash must survive or the restored folder
                    // could never be unlocked with its own PIN.
                    db.execSQL(
                        "UPDATE folders SET recoveryKeyHash = NULL " +
                            "WHERE recoveryKeyHash IS NOT NULL AND isSecureLocked = 1"
                    )
                }
                // Trash files are not exported, so exporting their rows would
                // resurrect ghost documents with missing files on restore.
                runCatching { db.execSQL("DELETE FROM trash_entries") }
                runCatching { db.execSQL("DELETE FROM documents WHERE deletedAt IS NOT NULL") }
                // Child rows of those deleted documents would dangle.
                listOf(
                    "annotations", "bookmarks", "audio_notes", "flashcards",
                    "version_snapshots", "study_sessions", "page_ocr_text",
                    "tracked_files", "document_tags"
                ).forEach { table ->
                    runCatching {
                        db.execSQL(
                            "DELETE FROM $table WHERE documentId NOT IN (SELECT id FROM documents)"
                        )
                    }
                }
                runCatching {
                    db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { c -> c.moveToFirst() }
                }
            } finally {
                db.close()
            }
            dbCopy.exists() && dbCopy.length() > 0L
        }.getOrDefault(false)
    }

    /**
     * Restores a backup ZIP safely:
     * 1. Extract everything into a private staging dir first (canonical-path
     *    Zip-Slip guard, size caps). Nothing live is touched yet.
     * 2. Validate the staged DB (integrity_check + required tables).
     * 3. Apply files, keeping a rollback copy of every overwritten file; then
     *    merge the DB in one Room transaction. Any failure rolls the files
     *    back, leaving the previous state intact.
     * Merge semantics are kept (existing data not in the backup is preserved).
     * The vault index key entry of old backups is ignored on purpose.
     */
    suspend fun importBackupZip(context: Context, sourceUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val app = context.applicationContext as NotePdfApp
        val stamp = System.currentTimeMillis()
        val stagingDir = File(context.cacheDir, "restore_staging_$stamp")
        val rollbackDir = File(context.cacheDir, "restore_rollback_$stamp")
        try {
            val treeUriStr = runCatching { app.settingsRepository.settingsFlow.first().workspaceTreeUri }.getOrNull()
            val vaultRoot = app.repository.resolveVaultRoot(treeUriStr)
            val syncReal = RealPathResolver.resolveTreeRealPath(context, treeUriStr)?.let { File(it) }

            // category prefix -> (staging subdir, live destination root)
            val categories: List<Triple<String, File, File?>> = listOf(
                Triple("db/", File(stagingDir, "db"), null),
                Triple("documents/", File(stagingDir, "documents"), app.repository.documentsDir),
                Triple("media/", File(stagingDir, "media"), app.repository.mediaDir),
                Triple("audio/", File(stagingDir, "audio"), app.repository.audioDir),
                Triple("thumbs/", File(stagingDir, "thumbs"), app.repository.thumbsDir),
                Triple("versions/", File(stagingDir, "versions"), app.repository.versionsDir),
                Triple("vault/", File(stagingDir, "vault"), vaultRoot),
                Triple(
                    "sync_workspace/", File(stagingDir, "sync_workspace"),
                    syncReal?.takeIf { it.exists() && it.canWrite() }
                )
            )
            val stagedFiles = mutableListOf<Pair<File, File>>() // staged file -> live target
            var stagedDb: File? = null
            var totalExtracted = 0L
            var entryCount = 0
            val maxEntryBytes = 2L * 1024 * 1024 * 1024
            val maxTotalBytes = 8L * 1024 * 1024 * 1024

            val input = context.contentResolver.openInputStream(sourceUri)
                ?: return@withContext false
            input.use { rawIn ->
                ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                    var entry: ZipEntry? = zis.nextEntry
                    while (entry != null) {
                        val rawName = entry.name.replace('\\', '/')
                        if (!entry.isDirectory) {
                            if (++entryCount > 20_000) return@withContext false
                            // Never restore into synced vault/trash folders.
                            if (rawName.startsWith("sync_workspace/.Vault/") ||
                                rawName.startsWith("sync_workspace/.AppTrash/")
                            ) {
                                zis.closeEntry()
                                entry = zis.nextEntry
                                continue
                            }
                            // Never restore the vault index key from a backup file.
                            if (rawName.startsWith("vault_prefs/") || rawName.startsWith("datastore/")) {
                                zis.closeEntry()
                                entry = zis.nextEntry
                                continue
                            }
                            val cat = categories.firstOrNull { rawName.startsWith(it.first) }
                            if (cat != null) {
                                val rel = rawName.removePrefix(cat.first)
                                val staged = safeChildFile(cat.second, rel)
                                    ?: return@withContext false // Zip-Slip attempt: abort, nothing touched
                                if (cat.first == "sync_workspace/" && cat.third == null) {
                                    // No writable sync folder: skip, as before.
                                } else {
                                    staged.parentFile?.mkdirs()
                                    var entryBytes = 0L
                                    FileOutputStream(staged).use { out ->
                                        val buf = ByteArray(64 * 1024)
                                        while (true) {
                                            val read = zis.read(buf)
                                            if (read <= 0) break
                                            entryBytes += read
                                            totalExtracted += read
                                            if (entryBytes > maxEntryBytes || totalExtracted > maxTotalBytes) {
                                                return@withContext false
                                            }
                                            out.write(buf, 0, read)
                                        }
                                    }
                                    when {
                                        // Preserve an existing vault index: overwriting
                                        // it would orphan every secure doc already on
                                        // this device that is not in the backup.
                                        cat.first == "vault/" && rel == "locked_index.enc" &&
                                            File(vaultRoot, "locked_index.enc").exists() -> Unit
                                        cat.first == "db/" && rel == "notepdf_database.db" -> stagedDb = staged
                                        cat.first == "db/" -> Unit // wal/shm stay beside the staged DB
                                        else -> {
                                            val destRoot = cat.third
                                            if (destRoot != null) {
                                                val target = safeChildFile(destRoot, rel)
                                                    ?: return@withContext false
                                                stagedFiles.add(staged to target)
                                            }
                                        }
                                    }
                                }
                            }
                            // Unknown top-level entries are ignored (forward compatibility).
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            if (stagedDb == null && stagedFiles.isEmpty()) return@withContext false

            // Validate BEFORE touching anything live.
            val dbToImport = stagedDb?.takeIf { it.exists() && it.length() > 0L }
            if (stagedDb != null && dbToImport == null) return@withContext false
            if (dbToImport != null && !isValidBackupDb(dbToImport)) return@withContext false

            // Apply files with rollback copies, then the DB. Any failure
            // restores the previous files and leaves the DB transaction uncommitted.
            val applied = mutableListOf<Pair<File, File?>>() // live target -> rollback copy (null = newly created)
            // Duplicate entries for one target: keep only the last, so rollback
            // copies always hold the true pre-restore file.
            val uniqueStagedFiles = stagedFiles.asReversed()
                .distinctBy { it.second.absolutePath }
                .asReversed()
            try {
                for ((staged, target) in uniqueStagedFiles) {
                    target.parentFile?.mkdirs()
                    val rollbackCopy = if (target.exists()) {
                        val relToStaging = staged.relativeTo(stagingDir).path
                        File(rollbackDir, relToStaging).also { copy ->
                            copy.parentFile?.mkdirs()
                            target.copyTo(copy, overwrite = true)
                        }
                    } else null
                    // Register for rollback BEFORE touching the target: a
                    // failure mid-overwrite must still restore this file.
                    applied.add(target to rollbackCopy)
                    if (!PdfDocumentEngine.copyFileAtomically(staged, target)) {
                        throw java.io.IOException("restore write failed: ${target.name}")
                    }
                }
                if (dbToImport != null) {
                    importDatabaseIntoLiveRoom(app, dbToImport)
                }
            } catch (t: Throwable) {
                // Roll back in reverse order.
                for ((target, rollbackCopy) in applied.asReversed()) {
                    runCatching {
                        if (rollbackCopy != null && rollbackCopy.exists()) {
                            PdfDocumentEngine.copyFileAtomically(rollbackCopy, target)
                        } else {
                            target.delete()
                        }
                    }
                }
                return@withContext false
            }
            true
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { stagingDir.deleteRecursively() }
            runCatching { rollbackDir.deleteRecursively() }
        }
    }

    /** Returns [rel] resolved inside [base], or null if it would escape [base] (Zip-Slip). */
    private fun safeChildFile(base: File, rel: String): File? {
        if (rel.isBlank() || rel.startsWith("/")) return null
        val segments = rel.split('/')
        if (segments.any { it == ".." || it.isEmpty() }) return null
        val baseCanon = base.canonicalFile
        val child = File(baseCanon, rel).canonicalFile
        return if (child.path.startsWith(baseCanon.path + File.separator)) child else null
    }

    /** integrity_check + required tables, read-only, before any live data is touched. */
    private fun isValidBackupDb(dbFile: File): Boolean {
        return runCatching {
            val db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY
            )
            try {
                val integrityOk = db.rawQuery("PRAGMA integrity_check", null).use { c ->
                    c.moveToFirst() && c.getString(0)?.equals("ok", ignoreCase = true) == true
                }
                if (!integrityOk) return@runCatching false
                val tables = HashSet<String>()
                db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) c.getString(0)?.let { tables.add(it) }
                }
                "folders" in tables && "documents" in tables
            } finally {
                db.close()
            }
        }.getOrDefault(false)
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

            // v7 ForeignKeys: dangling references in an old/partial backup
            // (or a child row read before its parent) must not fail the
            // whole restore. Null folder links that resolve nowhere, drop
            // child rows whose document/tag exists neither in the backup
            // nor live, and insert folders parentless first.
            val liveFolderIds = app.repository.getAllFoldersSnapshot().map { it.id }.toSet()
            val liveDocIds = app.repository.getAllActiveDocsSnapshot().map { it.id }.toSet()
            // Blank ids (missing column read as "") would upsert-collapse
            // distinct rows into one; duplicates keep the last copy.
            val cleanFolders = folders.filter { it.id.isNotBlank() }.distinctBy { it.id }
            val cleanDocuments = documents.filter { it.id.isNotBlank() }.distinctBy { it.id }
            val cleanTags = tags.filter { it.id.isNotBlank() }.distinctBy { it.id }
            val knownFolderIds = liveFolderIds + cleanFolders.map { it.id }
            val knownDocIds = liveDocIds + cleanDocuments.map { it.id }
            // Live tags too: a cross-ref to a tag that exists only live
            // (not in this backup) was silently dropped.
            val liveTagIds = runCatching {
                app.database.tagDao().observeAllTags().first().map { it.id }.toSet()
            }.getOrDefault(emptySet())
            val knownTagIds = liveTagIds + cleanTags.map { it.id }
            // Break parent cycles in the backup (A->B->A passed the FK
            // check and then recursed forever in copy/breadcrumb walks).
            val parentOf = cleanFolders.associate { it.id to it.parentId }.toMutableMap()
            for (f in cleanFolders) {
                var cur = f.parentId
                val seen = HashSet<String>()
                while (cur != null && seen.add(cur)) {
                    if (cur == f.id) { parentOf[f.id] = null; break }
                    cur = parentOf[cur]
                }
            }
            val safeFolders = cleanFolders.map { f ->
                f.copy(parentId = parentOf[f.id]?.takeIf { it in knownFolderIds && it != f.id })
            }
            val safeDocuments = cleanDocuments.map { d ->
                d.copy(folderId = d.folderId?.takeIf { it in knownFolderIds })
            }
            val liveDb = app.database
            liveDb.withTransaction {
                safeFolders.forEach { liveDb.folderDao().insert(it.copy(parentId = null)) }
                safeFolders.forEach { liveDb.folderDao().update(it) }
                safeDocuments.forEach { liveDb.documentDao().insert(it) }
                val safeAnnotations = annotations.filter { it.documentId in knownDocIds }
                if (safeAnnotations.isNotEmpty()) liveDb.annotationDao().insertAll(safeAnnotations)
                bookmarks.filter { it.documentId in knownDocIds }
                    .forEach { liveDb.bookmarkDao().insert(it) }
                cleanTags.forEach { liveDb.tagDao().insertTag(it) }
                docTagRefs.filter { it.documentId in knownDocIds && it.tagId in knownTagIds }
                    .forEach { liveDb.tagDao().addTagToDocument(it) }
                folderTagRefs.filter { it.folderId in knownFolderIds && it.tagId in knownTagIds }
                    .forEach { liveDb.tagDao().addTagToFolder(it) }
                if (penPresets.isNotEmpty()) liveDb.penPresetDao().insertAll(penPresets)
                signatures.forEach { liveDb.extrasDao().insertSignature(it) }
                audioNotes.filter { it.documentId in knownDocIds }
                    .forEach { liveDb.extrasDao().insertAudioNote(it) }
                flashcards.filter { it.documentId in knownDocIds }
                    .forEach { liveDb.extrasDao().insertFlashcard(it) }
                snapshots.filter { it.documentId in knownDocIds }
                    .forEach { liveDb.extrasDao().insertVersion(it) }
                studySessions.filter { it.documentId in knownDocIds }
                    .forEach { liveDb.extrasDao().insertStudySession(it) }
                pageOcrs.filter { it.documentId in knownDocIds }
                    .forEach { liveDb.extrasDao().upsertOcrText(it) }
                val safeTracked = trackedFiles.filter { it.documentId in knownDocIds }
                if (safeTracked.isNotEmpty()) {
                    liveDb.trackedFileDao().upsertAll(safeTracked)
                }
                trashEntries.map { e ->
                    e.copy(
                        documentId = e.documentId?.takeIf { it in knownDocIds },
                        folderId = e.folderId?.takeIf { it in knownFolderIds }
                    )
                }.forEach { liveDb.trashDao().insert(it) }
            }
            runCatching { app.repository.refreshAllTrackedFiles(null) }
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

    private fun addDirToZip(zos: ZipOutputStream, dir: File, prefix: String) {
        if (!dir.exists()) return
        dir.walkTopDown().filter { it.isFile }.forEach { f ->
            val rel = f.relativeTo(dir).path.replace("\\", "/")
            addFileToZip(zos, f, "$prefix/$rel")
        }
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryName: String) {
        zos.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { it.copyTo(zos) }
        zos.closeEntry()
    }

    /**
     * Android 13+ needs POST_NOTIFICATIONS at runtime; without it the
     * reminder worker's notification is silently dropped. Call this from
     * the reminder UI right before scheduling. No-op below API 33 or when
     * already granted.
     */
    fun requestNotificationPermissionIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) return
        var ctx: Context? = context
        while (ctx is ContextWrapper && ctx !is Activity) ctx = ctx.baseContext
        val activity = ctx as? Activity ?: return
        ActivityCompat.requestPermissions(
            activity,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            7105
        )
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
        WorkManager.getInstance(context).enqueueUniqueWork(
            "doc_reminder_$docId",
            androidx.work.ExistingWorkPolicy.REPLACE,
            req
        )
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
            action = "com.slate.notepdf.ACTION_OPEN_DOC"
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
        val ok = BackupAndReminderManager.exportFullBackupZip(context, uri)
        return if (ok) Result.success() else Result.retry()
    }
}
