package com.example.sync

import android.app.Activity
import android.content.Context
import android.content.IntentSender
import com.example.data.local.NotePdfRepository
import com.example.data.local.entity.DocumentEntity
import com.example.pdf.PdfDocumentEngine
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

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

/**
 * §8 Tier 3: Google Drive upload code — NOT a working feature yet.
 * There is no OAuth client configured for this app (no google-services /
 * Drive API console registration), the code only uploads (no download /
 * restore path), and no Settings UI exposes it. Until OAuth is configured
 * and a restore path exists, [authorizeDriveAccess] refuses with an honest
 * error instead of pretending backup can be enabled.
 */
object GoogleDriveSyncManager {
    private const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val FOLDER_NAME = "Slate Backups"

    /** Flip only after a real OAuth client is registered for the app's
     *  applicationId + signing certificate and download/restore is built. */
    private val DRIVE_OAUTH_CONFIGURED = false

    suspend fun authorizeDriveAccess(activity: Activity): DriveAuthOutcome = withContext(Dispatchers.Main) {
        if (!DRIVE_OAUTH_CONFIGURED) {
            return@withContext DriveAuthOutcome.Error(
                "Google Drive backup is not set up in this build yet (no OAuth configuration, upload-only). Use ZIP backup export instead."
            )
        }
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
        repository: NotePdfRepository
    ): DriveSyncOutcome = withContext(Dispatchers.IO) {
        val localFile = File(doc.filePath)
        if (!localFile.exists() || localFile.length() == 0L) {
            return@withContext DriveSyncOutcome.Error("Local PDF file missing.")
        }
        val localHash = PdfDocumentEngine.sha256Hex(localFile)
        if (localHash == doc.driveLastHash && !doc.driveFileId.isNullOrBlank()) {
            // Check whether remote copy wasn't deleted/trashed
            val meta = fetchRemoteFileMetadata(accessToken, doc.driveFileId)
            if (meta != null && !meta.optBoolean("trashed", false)) {
                return@withContext DriveSyncOutcome.SkippedUnchanged(doc.driveFileId)
            }
        }

        val folderId = ensureDriveFolder(accessToken)
            ?: return@withContext DriveSyncOutcome.Error("Could not access Google Drive folder.")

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
                // Conflict detection: remote hash differs from our last synced hash -> preserve both!
                if (remoteHash.isNotBlank() && !doc.driveLastHash.isNullOrBlank() && remoteHash != doc.driveLastHash) {
                    val conflictName = PdfDocumentEngine.buildConflictName(doc.name, deviceName)
                    val newId = uploadMultipartFile(accessToken, folderId, conflictName, localFile, localHash)
                        ?: return@withContext DriveSyncOutcome.Error("Failed uploading conflict backup")
                    repository.updateDocument(doc.copy(driveLastHash = localHash))
                    return@withContext DriveSyncOutcome.Uploaded(newId, localHash, conflictNameUsed = conflictName)
                }
                // Update existing remote file media
                val updatedId = updateDriveFileContent(accessToken, remoteId, localFile, localHash)
                if (updatedId != null) {
                    repository.updateDocument(doc.copy(driveFileId = updatedId, driveLastHash = localHash))
                    return@withContext DriveSyncOutcome.Uploaded(updatedId, localHash)
                }
            }
        }

        val createdId = uploadMultipartFile(accessToken, folderId, doc.name, localFile, localHash)
            ?: return@withContext DriveSyncOutcome.Error("Google Drive upload failed.")
        repository.updateDocument(doc.copy(driveFileId = createdId, driveLastHash = localHash))
        DriveSyncOutcome.Uploaded(createdId, localHash)
    }

    private fun fetchRemoteFileMetadata(accessToken: String, fileId: String): JSONObject? {
        return runCatching {
            val url = URL("https://www.googleapis.com/drive/v3/files/$fileId?fields=id,name,trashed,appProperties")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $accessToken")
                connectTimeout = 15000
                readTimeout = 15000
            }
            if (conn.responseCode in 200..299) {
                val text = conn.inputStream.bufferedReader().readText()
                JSONObject(text)
            } else null
        }.getOrNull()
    }

    private fun ensureDriveFolder(accessToken: String): String? {
        return runCatching {
            val q = "name='$FOLDER_NAME' and mimeType='application/vnd.google-apps.folder' and trashed=false"
            val encodedQ = java.net.URLEncoder.encode(q, "UTF-8")
            val listUrl = URL("https://www.googleapis.com/drive/v3/files?q=$encodedQ&fields=files(id,name)")
            val listConn = (listUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $accessToken")
                connectTimeout = 15000
                readTimeout = 15000
            }
            if (listConn.responseCode in 200..299) {
                val json = JSONObject(listConn.inputStream.bufferedReader().readText())
                val files = json.optJSONArray("files")
                if (files != null && files.length() > 0) {
                    return@runCatching files.getJSONObject(0).getString("id")
                }
            }

            val createUrl = URL("https://www.googleapis.com/drive/v3/files")
            val createConn = (createUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val meta = """{"name":"$FOLDER_NAME","mimeType":"application/vnd.google-apps.folder"}"""
            createConn.outputStream.use { it.write(meta.toByteArray(Charsets.UTF_8)) }
            if (createConn.responseCode in 200..299) {
                JSONObject(createConn.inputStream.bufferedReader().readText()).getString("id")
            } else null
        }.getOrNull()
    }

    private fun uploadMultipartFile(
        accessToken: String,
        folderId: String,
        fileName: String,
        file: File,
        sha256: String
    ): String? {
        return runCatching {
            val boundary = "NotePdfDriveBoundary_${System.currentTimeMillis()}"
            val url = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                connectTimeout = 20000
                readTimeout = 30000
            }
            val safeName = fileName.replace("\"", "_")
            val metaJson = """{"name":"$safeName","parents":["$folderId"],"appProperties":{"notepdf_sha256":"$sha256"}}"""
            conn.outputStream.use { out ->
                val header = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metaJson\r\n--$boundary\r\nContent-Type: application/pdf\r\n\r\n"
                out.write(header.toByteArray(Charsets.UTF_8))
                file.inputStream().use { inp -> inp.copyTo(out) }
                out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
                out.flush()
            }
            if (conn.responseCode in 200..299) {
                JSONObject(conn.inputStream.bufferedReader().readText()).getString("id")
            } else null
        }.getOrNull()
    }

    private fun updateDriveFileContent(
        accessToken: String,
        fileId: String,
        file: File,
        sha256: String
    ): String? {
        return runCatching {
            val boundary = "NotePdfDrivePatch_${System.currentTimeMillis()}"
            val url = URL("https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=multipart")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "PATCH"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                connectTimeout = 20000
                readTimeout = 30000
            }
            val metaJson = """{"appProperties":{"notepdf_sha256":"$sha256"}}"""
            conn.outputStream.use { out ->
                val header = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metaJson\r\n--$boundary\r\nContent-Type: application/pdf\r\n\r\n"
                out.write(header.toByteArray(Charsets.UTF_8))
                file.inputStream().use { inp -> inp.copyTo(out) }
                out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
                out.flush()
            }
            if (conn.responseCode in 200..299) {
                JSONObject(conn.inputStream.bufferedReader().readText()).getString("id")
            } else null
        }.getOrNull()
    }
}
