package com.example.sync

import android.app.Activity
import android.content.Context
import android.content.IntentSender
import com.example.data.local.NotePdfRepository
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.local.entity.FolderEntity
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.PdfRenderCache
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsResolution(val pendingIntent: IntentSender) : DriveAuthOutcome
    data class Error(val message: String) : DriveAuthOutcome
}

sealed interface DriveSyncOutcome {
    data class Uploaded(val driveFileId: String, val sha256: String, val conflictNameUsed: String? = null) : DriveSyncOutcome
    data class SkippedUnchanged(val driveFileId: String) : DriveSyncOutcome
    data class SoftDeletedRemote(val fileName: String) : DriveSyncOutcome
    data class Error(val message: String) : DriveSyncOutcome
}

data class DriveRemoteFileEntry(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val modifiedTimeMs: Long,
    val md5Checksum: String?,
    val sha256AppProp: String?,
    val folderPath: List<String>
) {
    val displayPath: String
        get() = if (folderPath.isEmpty()) name else "${folderPath.joinToString("/")}/$name"
}

data class DriveTwoWaySummary(
    val uploaded: Int = 0,
    val downloaded: Int = 0,
    val skipped: Int = 0,
    val conflicts: Int = 0,
    val errors: Int = 0
)

/**
 * Optional Google Drive Two-Way Sync & Resumable Backup via Drive REST v3.
 * - Uses chunked Resumable Uploads (uploadType=resumable + 308 range resume).
 * - Mirrors local FolderEntity hierarchy recursively inside SLATE Backups on Drive.
 * - Supports in-app remote file browsing, selective restore, and two-way sync.
 */
object GoogleDriveSyncManager {
    private const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val PRIMARY_FOLDER_NAME = "SLATE Backups"
    private const val LEGACY_FOLDER_NAME = "NotePDF Backups"
    private const val RESUMABLE_CHUNK_BYTES = 512 * 1024 // 512 KB chunks (multiple of 256 KB required by Drive)

    suspend fun authorizeDriveAccess(activity: Activity): DriveAuthOutcome = withContext(Dispatchers.Main) {
        runCatching {
            val req = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
                .build()
            val result = withContext(Dispatchers.IO) {
                Identity.getAuthorizationClient(activity).authorize(req).awaitResult()
            }
            val token = result.accessToken
            val resolution = result.pendingIntent
            when {
                !token.isNullOrBlank() -> DriveAuthOutcome.Authorized(token)
                resolution != null -> DriveAuthOutcome.NeedsResolution(resolution.intentSender)
                else -> DriveAuthOutcome.Error("Google Drive authorization failed.")
            }
        }.getOrElse { e ->
            DriveAuthOutcome.Error(e.localizedMessage ?: "Drive authorization unavailable")
        }
    }

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { cont ->
            addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            addOnFailureListener { error ->
                if (cont.isActive) cont.resumeWithException(error)
            }
            addOnCanceledListener {
                cont.cancel()
            }
        }

    suspend fun backupDocumentToDrive(
        context: Context,
        accessToken: String,
        doc: DocumentEntity,
        deviceName: String,
        repository: NotePdfRepository,
        folderHierarchyCache: MutableMap<String, String>? = null,
        onProgress: ((Float) -> Unit)? = null
    ): DriveSyncOutcome = withContext(Dispatchers.IO) {
        if (doc.isSecureLocked) {
            return@withContext DriveSyncOutcome.SkippedUnchanged(doc.driveFileId ?: "")
        }
        val localFile = File(doc.filePath)
        if (!localFile.exists() || localFile.length() == 0L) {
            return@withContext DriveSyncOutcome.Error("Local PDF file missing.")
        }
        val localHash = PdfDocumentEngine.sha256Hex(localFile)
        if (localHash == doc.driveLastHash && !doc.driveFileId.isNullOrBlank()) {
            val meta = fetchRemoteFileMetadata(accessToken, doc.driveFileId)
            if (meta != null && !meta.optBoolean("trashed", false)) {
                return@withContext DriveSyncOutcome.SkippedUnchanged(doc.driveFileId)
            }
        }

        val folderId = ensureDriveFolderHierarchy(
            accessToken = accessToken,
            docFolderId = doc.folderId,
            repository = repository,
            cache = folderHierarchyCache
        ) ?: return@withContext DriveSyncOutcome.Error("Could not access Google Drive folder.")

        val remoteId = doc.driveFileId
        if (!remoteId.isNullOrBlank()) {
            val remoteMeta = fetchRemoteFileMetadata(accessToken, remoteId)
            if (remoteMeta != null) {
                if (remoteMeta.optBoolean("trashed", false)) {
                    return@withContext DriveSyncOutcome.SoftDeletedRemote(doc.name)
                }
                val remoteHash = remoteMeta.optJSONObject("appProperties")?.optString("notepdf_sha256").orEmpty()
                if (remoteHash.isNotBlank() && remoteHash == localHash) {
                    repository.updateDocument(doc.copy(driveLastHash = localHash))
                    return@withContext DriveSyncOutcome.SkippedUnchanged(remoteId)
                }
                if (remoteHash.isNotBlank() && !doc.driveLastHash.isNullOrBlank() && remoteHash != doc.driveLastHash) {
                    val conflictName = PdfDocumentEngine.buildConflictName(doc.name, deviceName)
                    val newId = uploadFileResumable(
                        accessToken = accessToken,
                        existingFileId = null,
                        parentFolderId = folderId,
                        fileName = conflictName,
                        file = localFile,
                        sha256 = localHash,
                        onProgress = onProgress
                    ) ?: return@withContext DriveSyncOutcome.Error("Failed uploading conflict backup")
                    repository.updateDocument(doc.copy(driveLastHash = localHash))
                    return@withContext DriveSyncOutcome.Uploaded(newId, localHash, conflictNameUsed = conflictName)
                }
                val updatedId = uploadFileResumable(
                    accessToken = accessToken,
                    existingFileId = remoteId,
                    parentFolderId = folderId,
                    fileName = doc.name,
                    file = localFile,
                    sha256 = localHash,
                    onProgress = onProgress
                )
                if (updatedId != null) {
                    repository.updateDocument(doc.copy(driveFileId = updatedId, driveLastHash = localHash))
                    return@withContext DriveSyncOutcome.Uploaded(updatedId, localHash)
                }
            }
        }

        val createdId = uploadFileResumable(
            accessToken = accessToken,
            existingFileId = null,
            parentFolderId = folderId,
            fileName = doc.name,
            file = localFile,
            sha256 = localHash,
            onProgress = onProgress
        ) ?: return@withContext DriveSyncOutcome.Error("Google Drive resumable upload failed.")
        repository.updateDocument(doc.copy(driveFileId = createdId, driveLastHash = localHash))
        DriveSyncOutcome.Uploaded(createdId, localHash)
    }

    suspend fun listDriveFilesRecursively(accessToken: String): List<DriveRemoteFileEntry> = withContext(Dispatchers.IO) {
        val rootFolderId = findExistingRootDriveFolder(accessToken) ?: return@withContext emptyList()
        val result = mutableListOf<DriveRemoteFileEntry>()
        val queue = ArrayDeque<Pair<String, List<String>>>()
        queue.add(rootFolderId to emptyList())
        val visitedFolders = HashSet<String>()

        while (queue.isNotEmpty()) {
            val (folderId, path) = queue.removeFirst()
            if (!visitedFolders.add(folderId)) continue
            val children = listChildrenInDriveFolder(accessToken, folderId)
            for (obj in children) {
                val id = obj.optString("id")
                val name = obj.optString("name")
                val mime = obj.optString("mimeType")
                if (id.isBlank() || name.isBlank()) continue
                if (mime == "application/vnd.google-apps.folder") {
                    queue.add(id to (path + name))
                } else if (mime == "application/pdf" || name.endsWith(".pdf", ignoreCase = true)) {
                    val size = obj.optString("size").toLongOrNull() ?: 0L
                    val modifiedMs = parseIso8601Millis(obj.optString("modifiedTime"))
                    val md5 = obj.optString("md5Checksum").takeIf { it.isNotBlank() }
                    val appSha = obj.optJSONObject("appProperties")?.optString("notepdf_sha256")?.takeIf { it.isNotBlank() }
                    result.add(
                        DriveRemoteFileEntry(
                            id = id,
                            name = name,
                            mimeType = mime.ifBlank { "application/pdf" },
                            sizeBytes = size,
                            modifiedTimeMs = modifiedMs,
                            md5Checksum = md5,
                            sha256AppProp = appSha,
                            folderPath = path
                        )
                    )
                }
            }
        }
        result.sortedByDescending { it.modifiedTimeMs }
    }

    suspend fun downloadAndImportDriveFile(
        context: Context,
        accessToken: String,
        entry: DriveRemoteFileEntry,
        repository: NotePdfRepository,
        renderCache: PdfRenderCache,
        existingDoc: DocumentEntity? = null
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "drive_pull_${UUID.randomUUID()}.pdf")
        try {
            val url = URL("https://www.googleapis.com/drive/v3/files/${entry.id}?alt=media")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $accessToken")
                connectTimeout = 20_000
                readTimeout = 45_000
            }
            if (conn.responseCode !in 200..299) return@withContext null
            conn.inputStream.use { inp ->
                FileOutputStream(tempFile).use { out -> inp.copyTo(out) }
            }
            if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
            val pageCount = PdfDocumentEngine.getPageCount(tempFile)
            if (pageCount <= 0) return@withContext null

            val downloadedHash = PdfDocumentEngine.sha256Hex(tempFile)
            val embeddedAnns = PdfDocumentEngine.extractEmbeddedAnnotations(tempFile)
            val now = System.currentTimeMillis()

            if (existingDoc != null) {
                val destFile = File(existingDoc.filePath)
                tempFile.copyTo(destFile, overwrite = true)
                renderCache.invalidateFile(destFile.absolutePath)
                val annsToSave = embeddedAnns.ifEmpty { repository.getPageAnnotations(existingDoc.id) }
                val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                    context, destFile, renderCache, annsToSave,
                    File(repository.thumbsDir, "${existingDoc.id}.png")
                ) ?: existingDoc.thumbPath
                val updated = existingDoc.copy(
                    pageCount = pageCount,
                    sizeBytes = destFile.length(),
                    thumbPath = thumbPath,
                    driveFileId = entry.id,
                    driveLastHash = downloadedHash,
                    lastSavedHash = downloadedHash,
                    updatedAt = now
                )
                repository.updateDocument(updated)
                if (embeddedAnns.isNotEmpty()) {
                    repository.savePageAnnotations(existingDoc.id, embeddedAnns)
                }
                repository.syncTrackedFileForDocument(updated)
                return@withContext updated
            }

            val targetFolderId = ensureLocalFolderHierarchy(entry.folderPath, repository)
            val siblingNames = repository.getActiveDocsInFolderSnapshot(targetFolderId).map { it.name }.toSet()
            val safeName = PdfDocumentEngine.resolveNonCollidingName(entry.name, siblingNames)
            val newId = UUID.randomUUID().toString()
            val destFile = File(repository.documentsDir, "$newId.pdf")
            tempFile.copyTo(destFile, overwrite = true)
            val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                context, destFile, renderCache, embeddedAnns,
                File(repository.thumbsDir, "$newId.png")
            )
            val docEntity = DocumentEntity(
                id = newId,
                name = safeName,
                folderId = targetFolderId,
                filePath = destFile.absolutePath,
                thumbPath = thumbPath,
                pageCount = pageCount,
                sizeBytes = destFile.length(),
                originType = DocumentOrigin.WORKSPACE.name,
                lastSavedAt = entry.modifiedTimeMs.takeIf { it > 0L } ?: now,
                lastSavedHash = downloadedHash,
                driveFileId = entry.id,
                driveLastHash = downloadedHash,
                createdAt = now,
                updatedAt = now
            )
            repository.insertDocument(docEntity)
            if (embeddedAnns.isNotEmpty()) {
                repository.savePageAnnotations(newId, embeddedAnns)
            }
            repository.syncTrackedFileForDocument(docEntity)
            docEntity
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    suspend fun syncTwoWayWithDrive(
        context: Context,
        accessToken: String,
        deviceName: String,
        repository: NotePdfRepository,
        renderCache: PdfRenderCache,
        onProgress: ((Float) -> Unit)? = null
    ): DriveTwoWaySummary = withContext(Dispatchers.IO) {
        val hierarchyCache = mutableMapOf<String, String>()
        val remoteFiles = listDriveFilesRecursively(accessToken)
        val remoteById = remoteFiles.associateBy { it.id }
        val allFoldersMap = repository.getAllFoldersSnapshot().associateBy { it.id }
        val localDocs = repository.getAllActiveDocsSnapshot().filter { !it.isSecureLocked }

        fun localFolderChainNames(folderId: String?): List<String> {
            val chain = mutableListOf<String>()
            var cur = folderId
            var guard = 0
            while (cur != null && guard < 16) {
                val f = allFoldersMap[cur] ?: break
                chain.add(0, f.name)
                cur = f.parentId
                guard++
            }
            return chain
        }

        val remoteByPath = remoteFiles.associateBy { entry ->
            (entry.folderPath + entry.name).joinToString("/").lowercase(Locale.ROOT)
        }

        var uploaded = 0
        var downloaded = 0
        var skipped = 0
        var conflicts = 0
        var errors = 0

        val handledRemoteIds = mutableSetOf<String>()
        val totalOps = (localDocs.size + remoteFiles.size).coerceAtLeast(1)
        var doneOps = 0

        for (doc in localDocs) {
            val matchedRemote = doc.driveFileId?.let { remoteById[it] }
                ?: remoteByPath[(localFolderChainNames(doc.folderId) + doc.name).joinToString("/").lowercase(Locale.ROOT)]

            if (matchedRemote != null) {
                handledRemoteIds.add(matchedRemote.id)
                val localFile = File(doc.filePath)
                if (!localFile.exists()) {
                    val pulled = downloadAndImportDriveFile(context, accessToken, matchedRemote, repository, renderCache, existingDoc = doc)
                    if (pulled != null) downloaded++ else errors++
                } else {
                    val localHash = PdfDocumentEngine.sha256Hex(localFile)
                    val remoteHash = matchedRemote.sha256AppProp
                    val localChangedSinceSync = doc.driveLastHash.isNullOrBlank() || localHash != doc.driveLastHash
                    val remoteChangedSinceSync = !remoteHash.isNullOrBlank() && remoteHash != doc.driveLastHash

                    when {
                        !localChangedSinceSync && remoteChangedSinceSync && matchedRemote.modifiedTimeMs > doc.updatedAt -> {
                            val pulled = downloadAndImportDriveFile(context, accessToken, matchedRemote, repository, renderCache, existingDoc = doc)
                            if (pulled != null) downloaded++ else errors++
                        }
                        !localChangedSinceSync && (!remoteChangedSinceSync || remoteHash == localHash) -> {
                            if (doc.driveFileId != matchedRemote.id || doc.driveLastHash != localHash) {
                                repository.updateDocument(doc.copy(driveFileId = matchedRemote.id, driveLastHash = localHash))
                            }
                            skipped++
                        }
                        else -> {
                            val docWithId = if (doc.driveFileId == null) doc.copy(driveFileId = matchedRemote.id) else doc
                            when (val res = backupDocumentToDrive(context, accessToken, docWithId, deviceName, repository, hierarchyCache)) {
                                is DriveSyncOutcome.Uploaded -> {
                                    if (res.conflictNameUsed != null) conflicts++ else uploaded++
                                }
                                is DriveSyncOutcome.SkippedUnchanged -> skipped++
                                else -> errors++
                            }
                        }
                    }
                }
            } else {
                when (val res = backupDocumentToDrive(context, accessToken, doc, deviceName, repository, hierarchyCache)) {
                    is DriveSyncOutcome.Uploaded -> {
                        if (res.conflictNameUsed != null) conflicts++ else uploaded++
                    }
                    is DriveSyncOutcome.SkippedUnchanged -> skipped++
                    else -> errors++
                }
            }
            doneOps++
            onProgress?.invoke((doneOps.toFloat() / totalOps).coerceIn(0f, 1f))
        }

        for (remote in remoteFiles) {
            if (remote.id in handledRemoteIds) continue
            val imported = downloadAndImportDriveFile(context, accessToken, remote, repository, renderCache, existingDoc = null)
            if (imported != null) downloaded++ else errors++
            doneOps++
            onProgress?.invoke((doneOps.toFloat() / totalOps).coerceIn(0f, 1f))
        }

        onProgress?.invoke(1f)
        DriveTwoWaySummary(
            uploaded = uploaded,
            downloaded = downloaded,
            skipped = skipped,
            conflicts = conflicts,
            errors = errors
        )
    }

    private suspend fun ensureLocalFolderHierarchy(path: List<String>, repository: NotePdfRepository): String? {
        if (path.isEmpty()) return null
        var parentId: String? = null
        val allFolders = repository.getAllFoldersSnapshot().toMutableList()
        for (segment in path) {
            val existing = allFolders.firstOrNull {
                it.parentId == parentId && it.name.equals(segment, ignoreCase = true)
            }
            if (existing != null) {
                parentId = existing.id
            } else {
                val created = FolderEntity(
                    id = UUID.randomUUID().toString(),
                    name = segment,
                    parentId = parentId
                )
                repository.insertOrUpdateFolder(created)
                allFolders.add(created)
                parentId = created.id
            }
        }
        return parentId
    }

    private suspend fun ensureDriveFolderHierarchy(
        accessToken: String,
        docFolderId: String?,
        repository: NotePdfRepository,
        cache: MutableMap<String, String>?
    ): String? {
        val rootId = cache?.get("__root__") ?: ensureRootDriveFolder(accessToken)?.also {
            cache?.put("__root__", it)
        } ?: return null
        if (docFolderId == null) return rootId

        val chain = mutableListOf<FolderEntity>()
        var cur: String? = docFolderId
        var guard = 0
        while (cur != null && guard < 16) {
            val f = repository.getFolderById(cur) ?: break
            chain.add(0, f)
            cur = f.parentId
            guard++
        }

        var parentDriveId = rootId
        for (folder in chain) {
            val cached = cache?.get(folder.id)
            if (cached != null) {
                parentDriveId = cached
                continue
            }
            val nextId = findOrCreateDriveChildFolder(accessToken, parentDriveId, folder.name) ?: return parentDriveId
            cache?.put(folder.id, nextId)
            parentDriveId = nextId
        }
        return parentDriveId
    }

    private fun findExistingRootDriveFolder(accessToken: String): String? {
        return findDriveFolderByName(accessToken, PRIMARY_FOLDER_NAME, parentId = null)
            ?: findDriveFolderByName(accessToken, LEGACY_FOLDER_NAME, parentId = null)
    }

    private fun ensureRootDriveFolder(accessToken: String): String? {
        findExistingRootDriveFolder(accessToken)?.let { return it }
        return createDriveFolder(accessToken, PRIMARY_FOLDER_NAME, parentId = null)
    }

    private fun findOrCreateDriveChildFolder(accessToken: String, parentId: String, name: String): String? {
        return findDriveFolderByName(accessToken, name, parentId)
            ?: createDriveFolder(accessToken, name, parentId)
    }

    private fun findDriveFolderByName(accessToken: String, name: String, parentId: String?): String? {
        return runCatching {
            val escapedName = name.replace("\\", "\\\\").replace("'", "\\'")
            val parentFilter = if (parentId != null) " and '$parentId' in parents" else ""
            val q = "name='$escapedName' and mimeType='application/vnd.google-apps.folder'$parentFilter and trashed=false"
            val encodedQ = URLEncoder.encode(q, "UTF-8")
            val listUrl = URL("https://www.googleapis.com/drive/v3/files?q=$encodedQ&fields=files(id,name)")
            val listConn = (listUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $accessToken")
                connectTimeout = 15_000
                readTimeout = 15_000
            }
            if (listConn.responseCode in 200..299) {
                val json = JSONObject(listConn.inputStream.bufferedReader().readText())
                val files = json.optJSONArray("files")
                if (files != null && files.length() > 0) {
                    files.getJSONObject(0).getString("id")
                } else null
            } else null
        }.getOrNull()
    }

    private fun createDriveFolder(accessToken: String, name: String, parentId: String?): String? {
        return runCatching {
            val createUrl = URL("https://www.googleapis.com/drive/v3/files?fields=id")
            val createConn = (createUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 15_000
                readTimeout = 15_000
            }
            val metaObj = JSONObject().apply {
                put("name", name)
                put("mimeType", "application/vnd.google-apps.folder")
                if (parentId != null) put("parents", JSONArray(listOf(parentId)))
            }
            createConn.outputStream.use { it.write(metaObj.toString().toByteArray(Charsets.UTF_8)) }
            if (createConn.responseCode in 200..299) {
                JSONObject(createConn.inputStream.bufferedReader().readText()).getString("id")
            } else null
        }.getOrNull()
    }

    private fun listChildrenInDriveFolder(accessToken: String, folderId: String): List<JSONObject> {
        val items = mutableListOf<JSONObject>()
        var pageToken: String? = null
        do {
            val q = URLEncoder.encode("'$folderId' in parents and trashed=false", "UTF-8")
            val tokenPart = pageToken?.let { "&pageToken=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
            val fields = URLEncoder.encode("nextPageToken,files(id,name,mimeType,size,modifiedTime,md5Checksum,appProperties)", "UTF-8")
            val url = URL("https://www.googleapis.com/drive/v3/files?q=$q&fields=$fields&pageSize=200$tokenPart")
            val ok = runCatching {
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    connectTimeout = 15_000
                    readTimeout = 20_000
                }
                if (conn.responseCode in 200..299) {
                    val json = JSONObject(conn.inputStream.bufferedReader().readText())
                    val arr = json.optJSONArray("files")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            items.add(arr.getJSONObject(i))
                        }
                    }
                    pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() }
                    true
                } else {
                    pageToken = null
                    false
                }
            }.getOrDefault(false)
            if (!ok) break
        } while (pageToken != null)
        return items
    }

    private fun fetchRemoteFileMetadata(accessToken: String, fileId: String): JSONObject? {
        return runCatching {
            val url = URL("https://www.googleapis.com/drive/v3/files/$fileId?fields=id,name,trashed,modifiedTime,md5Checksum,appProperties")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $accessToken")
                connectTimeout = 15_000
                readTimeout = 15_000
            }
            if (conn.responseCode in 200..299) {
                val text = conn.inputStream.bufferedReader().readText()
                JSONObject(text)
            } else null
        }.getOrNull()
    }

    /**
     * Chunked Google Drive v3 Resumable Upload (`uploadType=resumable`).
     * Supports creating new files and patching existing files, resuming cleanly from HTTP 308 Range offsets.
     */
    private fun uploadFileResumable(
        accessToken: String,
        existingFileId: String?,
        parentFolderId: String,
        fileName: String,
        file: File,
        sha256: String,
        onProgress: ((Float) -> Unit)? = null
    ): String? {
        val totalBytes = file.length()
        if (totalBytes <= 0L) return null

        val sessionUri = initiateResumableSession(
            accessToken = accessToken,
            existingFileId = existingFileId,
            parentFolderId = parentFolderId,
            fileName = fileName,
            totalBytes = totalBytes,
            sha256 = sha256
        ) ?: return null

        val buffer = ByteArray(RESUMABLE_CHUNK_BYTES)
        var offset = 0L
        var retryBudget = 3

        FileInputStream(file).use { fis ->
            while (offset < totalBytes) {
                val remaining = (totalBytes - offset).toInt().coerceAtMost(RESUMABLE_CHUNK_BYTES)
                var readTotal = 0
                while (readTotal < remaining) {
                    val r = fis.read(buffer, readTotal, remaining - readTotal)
                    if (r < 0) break
                    readTotal += r
                }
                if (readTotal <= 0) break

                val endByte = offset + readTotal - 1
                val putResult = runCatching {
                    val chunkConn = (URL(sessionUri).openConnection() as HttpURLConnection).apply {
                        requestMethod = "PUT"
                        doOutput = true
                        setFixedLengthStreamingMode(readTotal)
                        setRequestProperty("Authorization", "Bearer $accessToken")
                        setRequestProperty("Content-Type", "application/pdf")
                        setRequestProperty("Content-Range", "bytes $offset-$endByte/$totalBytes")
                        connectTimeout = 20_000
                        readTimeout = 45_000
                    }
                    chunkConn.outputStream.use { out ->
                        out.write(buffer, 0, readTotal)
                        out.flush()
                    }
                    val code = chunkConn.responseCode
                    when {
                        code in 200..299 -> {
                            onProgress?.invoke(1f)
                            val id = JSONObject(chunkConn.inputStream.bufferedReader().readText()).optString("id")
                            return id.takeIf { it.isNotBlank() }
                        }
                        code == 308 -> {
                            val rangeHeader = chunkConn.getHeaderField("Range")
                            val serverAckEnd = parseRangeEndByte(rangeHeader)
                            val nextOffset = if (serverAckEnd != null) serverAckEnd + 1 else (endByte + 1)
                            if (nextOffset != offset + readTotal) {
                                // Realign stream if server requested a specific offset
                                fis.channel.position(nextOffset)
                            }
                            offset = nextOffset
                            onProgress?.invoke((offset.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f))
                            true
                        }
                        else -> false
                    }
                }.getOrDefault(false)

                if (!putResult) {
                    if (retryBudget-- <= 0) return null
                    val queriedOffset = queryResumableUploadOffset(sessionUri, totalBytes)
                    if (queriedOffset != null) {
                        offset = queriedOffset
                        fis.channel.position(offset)
                    } else {
                        fis.channel.position(offset)
                    }
                }
            }
        }
        return null
    }

    private fun initiateResumableSession(
        accessToken: String,
        existingFileId: String?,
        parentFolderId: String,
        fileName: String,
        totalBytes: Long,
        sha256: String
    ): String? {
        return runCatching {
            val urlStr = if (existingFileId != null) {
                "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=resumable&fields=id"
            } else {
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id"
            }
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                if (existingFileId != null) {
                    setRequestProperty("X-HTTP-Method-Override", "PATCH")
                }
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("X-Upload-Content-Type", "application/pdf")
                setRequestProperty("X-Upload-Content-Length", totalBytes.toString())
                connectTimeout = 20_000
                readTimeout = 20_000
            }
            val meta = JSONObject().apply {
                if (existingFileId == null) {
                    put("name", fileName)
                    put("parents", JSONArray(listOf(parentFolderId)))
                }
                put("appProperties", JSONObject().put("notepdf_sha256", sha256))
            }
            conn.outputStream.use { it.write(meta.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                conn.getHeaderField("Location")?.takeIf { it.isNotBlank() }
            } else null
        }.getOrNull()
    }

    private fun queryResumableUploadOffset(sessionUri: String, totalBytes: Long): Long? {
        return runCatching {
            val conn = (URL(sessionUri).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                setFixedLengthStreamingMode(0)
                setRequestProperty("Content-Range", "bytes */$totalBytes")
                connectTimeout = 15_000
                readTimeout = 15_000
            }
            if (conn.responseCode == 308) {
                val endByte = parseRangeEndByte(conn.getHeaderField("Range"))
                if (endByte != null) endByte + 1 else 0L
            } else null
        }.getOrNull()
    }

    private fun parseRangeEndByte(rangeHeader: String?): Long? {
        if (rangeHeader.isNullOrBlank()) return null
        val dashIdx = rangeHeader.lastIndexOf('-')
        if (dashIdx < 0 || dashIdx + 1 >= rangeHeader.length) return null
        return rangeHeader.substring(dashIdx + 1).trim().toLongOrNull()
    }

    private fun parseIso8601Millis(iso: String): Long {
        if (iso.isBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(iso)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }
}
