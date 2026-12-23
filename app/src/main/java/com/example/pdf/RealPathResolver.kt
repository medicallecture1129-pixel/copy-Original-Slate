package com.example.pdf

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.util.Locale

/**
 * Resolves content://, tree://, file://, MediaStore, and FileProvider URIs
 * into canonical local filesystem paths and human-readable display paths.
 */
object RealPathResolver {

    fun resolveRealPath(context: Context, uri: Uri): String? {
        return runCatching {
            when (uri.scheme?.lowercase(Locale.US)) {
                "file" -> uri.path?.takeIf { it.isNotBlank() }
                "content" -> {
                    val docId = when {
                        DocumentsContract.isDocumentUri(context, uri) ->
                            runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
                        uri.pathSegments.contains("document") ->
                            runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
                        else -> null
                    }
                    if (!docId.isNullOrBlank()) {
                        val authority = uri.authority.orEmpty()
                        resolveFromDocumentId(context, authority, docId)?.let { return@runCatching it }
                    }

                    if (DocumentsContract.isTreeUri(uri)) {
                        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
                        if (!treeDocId.isNullOrBlank()) {
                            resolveExternalStorageDocId(context, treeDocId)?.let { return@runCatching it }
                        }
                    }

                    // Fallback direct MediaStore query on the URI itself
                    queryMediaStoreFilePath(context, uri, null, null)?.let { return@runCatching it }

                    // FileProvider path heuristics for external storage files opened from file managers
                    val uriPath = Uri.decode(uri.path.orEmpty())
                    if (uriPath.contains("/storage/")) {
                        val idx = uriPath.indexOf("/storage/")
                        val candidate = uriPath.substring(idx)
                        if (File(candidate).exists()) return@runCatching candidate
                    }
                    if (uriPath.contains("/document/raw:")) {
                        val candidate = uriPath.substringAfter("/document/raw:")
                        if (File(candidate).exists()) return@runCatching candidate
                    }
                    val rootDir = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
                    for (prefix in listOf(
                        "/external_files/",
                        "/external_storage_root/",
                        "/external/",
                        "/root_path/",
                        "/root/",
                        "/storage_root/",
                        "/sdcard/"
                    )) {
                        val idx = uriPath.indexOf(prefix)
                        if (idx >= 0) {
                            val rel = uriPath.substring(idx + prefix.length).trimStart('/')
                            val candidate = "$rootDir/$rel"
                            if (File(candidate).exists()) return@runCatching candidate
                        }
                    }

                    // Fallback lookup by exact DISPLAY_NAME + SIZE in MediaStore.Files
                    var dispName: String? = null
                    var sizeBytes: Long? = null
                    runCatching {
                        context.contentResolver.query(
                            uri,
                            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                            null,
                            null,
                            null
                        )?.use { c ->
                            if (c.moveToFirst()) {
                                val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                                if (nIdx >= 0) dispName = c.getString(nIdx)
                                if (sIdx >= 0 && !c.isNull(sIdx)) sizeBytes = c.getLong(sIdx)
                            }
                        }
                    }
                    if (!dispName.isNullOrBlank()) {
                        val filesUri = MediaStore.Files.getContentUri("external")
                        val sel = if (sizeBytes != null && sizeBytes!! > 0L) {
                            "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.SIZE}=?"
                        } else {
                            "${MediaStore.MediaColumns.DISPLAY_NAME}=?"
                        }
                        val args = if (sizeBytes != null && sizeBytes!! > 0L) {
                            arrayOf(dispName!!, sizeBytes!!.toString())
                        } else {
                            arrayOf(dispName!!)
                        }
                        // Name+size can match several different files; only
                        // trust it when exactly one candidate exists, else
                        // dedup/write-back could target the wrong document.
                        queryUniqueMediaStoreFilePath(context, filesUri, sel, args)
                            ?.takeIf { File(it).exists() }
                            ?.let { return@runCatching it }
                    }
                    null
                }
                else -> null
            }
        }.getOrNull()
    }

    fun resolveTreeRealPath(context: Context, treeUriString: String?): String? {
        if (treeUriString.isNullOrBlank()) return null
        val uri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return null
        if (uri.scheme.equals("file", ignoreCase = true)) {
            return uri.path?.takeIf { it.isNotBlank() }
        }
        return runCatching {
            val docId = when {
                DocumentsContract.isDocumentUri(context, uri) -> DocumentsContract.getDocumentId(uri)
                DocumentsContract.isTreeUri(uri) -> DocumentsContract.getTreeDocumentId(uri)
                else -> null
            } ?: return@runCatching null
            resolveExternalStorageDocId(context, docId)
        }.getOrNull()
    }

    fun formatDisplayPath(
        context: Context,
        resolvedPath: String?,
        originUri: String?,
        syncRootDisplayPath: String? = null,
        folderChainNames: List<String> = emptyList(),
        docName: String? = null
    ): String {
        if (!resolvedPath.isNullOrBlank()) {
            return formatRealPathToReadable(resolvedPath)
        }
        if (!syncRootDisplayPath.isNullOrBlank() && !docName.isNullOrBlank() && originUri.isNullOrBlank()) {
            val parts = buildList {
                add(syncRootDisplayPath.trim())
                folderChainNames.filter { it.isNotBlank() }.forEach { add(it.trim()) }
                add(docName.trim())
            }
            return parts.joinToString(" / ")
        }
        if (!originUri.isNullOrBlank()) {
            return describeVirtualOrigin(originUri)
        }
        return if (!docName.isNullOrBlank()) {
            val parts = buildList {
                add("App Storage")
                folderChainNames.filter { it.isNotBlank() }.forEach { add(it.trim()) }
                add(docName.trim())
            }
            parts.joinToString(" / ")
        } else {
            "App Storage"
        }
    }

    fun formatRealPathToReadable(realPath: String): String {
        val clean = realPath.replace('\\', '/').trimEnd('/')
        val primaryRoot = runCatching {
            Environment.getExternalStorageDirectory().absolutePath.replace('\\', '/').trimEnd('/')
        }.getOrDefault("/storage/emulated/0")
        val normalized = when {
            clean.equals(primaryRoot, ignoreCase = true) -> "Internal Storage"
            clean.startsWith("$primaryRoot/", ignoreCase = true) -> {
                val rel = clean.substring(primaryRoot.length).trimStart('/')
                if (rel.isBlank()) "Internal Storage" else "Internal Storage/$rel"
            }
            clean.startsWith("/storage/emulated/0/") -> {
                val rel = clean.removePrefix("/storage/emulated/0/").trimStart('/')
                if (rel.isBlank()) "Internal Storage" else "Internal Storage/$rel"
            }
            clean == "/storage/emulated/0" -> "Internal Storage"
            clean.startsWith("/storage/") -> {
                val after = clean.removePrefix("/storage/").trimStart('/')
                val vol = after.substringBefore('/')
                val rel = after.substringAfter('/', "")
                if (rel.isBlank()) "SD Card ($vol)" else "SD Card ($vol)/$rel"
            }
            else -> clean
        }
        return normalized.split('/').filter { it.isNotBlank() }.joinToString(" / ")
    }

    fun formatCompactLocationLabel(
        resolvedPath: String?,
        originUri: String?,
        syncRootName: String? = null,
        folderChainNames: List<String> = emptyList()
    ): String? {
        if (!resolvedPath.isNullOrBlank()) {
            val primaryRoot = runCatching {
                Environment.getExternalStorageDirectory().absolutePath.replace('\\', '/').trimEnd('/')
            }.getOrDefault("/storage/emulated/0")
            val parent = File(resolvedPath).parent?.replace('\\', '/').orEmpty()
            val rel = when {
                parent.startsWith("$primaryRoot/", ignoreCase = true) ->
                    parent.substring(primaryRoot.length).trim('/')
                parent.startsWith("/storage/emulated/0/", ignoreCase = true) ->
                    parent.removePrefix("/storage/emulated/0/").trim('/')
                parent.startsWith("/storage/") ->
                    parent.removePrefix("/storage/").substringAfter('/', "").trim('/')
                else -> parent.trim('/')
            }
            if (rel.isNotBlank()) {
                val segments = rel.split('/').filter { it.isNotBlank() }
                return segments.takeLast(2).joinToString("/")
            }
        }
        if (originUri.isNullOrBlank()) {
            val chain = buildList {
                if (!syncRootName.isNullOrBlank()) add(syncRootName)
                addAll(folderChainNames)
            }
            return chain.takeLast(2).joinToString("/").takeIf { it.isNotBlank() }
        }
        val lower = originUri.lowercase(Locale.US)
        return when {
            lower.contains("downloads") -> "Downloads"
            lower.contains("whatsapp") -> "WhatsApp"
            lower.contains("drive") -> "Google Drive"
            lower.contains("telegram") -> "Telegram"
            else -> "External"
        }
    }

    fun describeVirtualOrigin(originUri: String): String {
        val lower = originUri.lowercase(Locale.US)
        val source = when {
            lower.contains("downloads") -> "Downloads"
            lower.contains("whatsapp") -> "WhatsApp"
            lower.contains("google.android.apps.docs") || lower.contains("drive") -> "Google Drive"
            lower.contains("telegram") -> "Telegram"
            lower.contains("media") -> "Media Store"
            else -> {
                val authority = runCatching { Uri.parse(originUri).authority }.getOrNull().orEmpty()
                when {
                    authority.contains("downloads") -> "Downloads"
                    authority.isNotBlank() -> authority.substringBefore('.').replaceFirstChar { it.uppercase() }
                    else -> "External Source"
                }
            }
        }
        return "Unknown (Opened from $source)"
    }

    fun isSourceAccessible(
        context: Context,
        resolvedPath: String?,
        originUri: String?,
        localFilePath: String?
    ): Boolean {
        if (!resolvedPath.isNullOrBlank()) {
            val f = File(resolvedPath)
            return f.exists() && f.canRead()
        }
        if (!originUri.isNullOrBlank()) {
            val uri = runCatching { Uri.parse(originUri) }.getOrNull() ?: return false
            if (uri.scheme.equals("file", ignoreCase = true)) {
                val p = uri.path ?: return false
                return File(p).exists()
            }
            val existsDoc = runCatching {
                DocumentFile.fromSingleUri(context, uri)?.exists() == true
            }.getOrDefault(false)
            if (existsDoc) return true
            return runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
            }.getOrDefault(false)
        }
        return !localFilePath.isNullOrBlank() && File(localFilePath).exists()
    }

    private fun resolveFromDocumentId(context: Context, authority: String, docId: String): String? {
        if (authority == "com.android.externalstorage.documents") {
            return resolveExternalStorageDocId(context, docId)
        }
        if (authority == "com.android.providers.downloads.documents") {
            if (docId.startsWith("raw:")) {
                return docId.removePrefix("raw:").takeIf { File(it).exists() }
            }
            val numericId = docId.removePrefix("msf:").removePrefix("msd:").toLongOrNull()
            if (numericId != null) {
                val candidates = buildList {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        add(MediaStore.Downloads.EXTERNAL_CONTENT_URI)
                    }
                    add(MediaStore.Files.getContentUri("external"))
                }
                for (tableUri in candidates) {
                    queryMediaStoreFilePath(
                        context = context,
                        queryUri = tableUri,
                        selection = "${MediaStore.MediaColumns._ID}=?",
                        selectionArgs = arrayOf(numericId.toString())
                    )?.let { return it }
                }
            }
            return null
        }
        if (authority == "com.android.providers.media.documents") {
            val parts = docId.split(":", limit = 2)
            val mediaType = parts.getOrNull(0).orEmpty()
            val mediaId = parts.getOrNull(1).orEmpty()
            val tableUri = when (mediaType) {
                "image" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                "video" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                "audio" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                else -> MediaStore.Files.getContentUri("external")
            }
            if (mediaId.isNotBlank()) {
                queryMediaStoreFilePath(
                    context = context,
                    queryUri = tableUri,
                    selection = "${MediaStore.MediaColumns._ID}=?",
                    selectionArgs = arrayOf(mediaId)
                )?.let { return it }
            }
        }
        return null
    }

    private fun resolveExternalStorageDocId(context: Context, docId: String): String? {
        val parts = docId.split(":", limit = 2)
        val type = parts.getOrNull(0).orEmpty()
        val rel = Uri.decode(parts.getOrNull(1).orEmpty()).trimStart('/')
            .split('/').filter { it.isNotBlank() && it != "." && it != ".." }.joinToString("/")
        if (type.equals("primary", ignoreCase = true)) {
            val base = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
            return if (rel.isEmpty()) base else "$base/$rel"
        }
        if (type.equals("home", ignoreCase = true)) {
            val base = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
            return if (rel.isEmpty()) "$base/Documents" else "$base/Documents/$rel"
        }
        if (type.isNotBlank()) {
            val volumeRoot = findVolumeRootPath(context, type) ?: "/storage/$type"
            val trimmed = volumeRoot.trimEnd('/')
            return if (rel.isEmpty()) trimmed else "$trimmed/$rel"
        }
        return null
    }

    private fun findVolumeRootPath(context: Context, volumeId: String): String? {
        val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager ?: return null
        return runCatching {
            sm.storageVolumes.firstNotNullOfOrNull { vol ->
                val uuid = vol.uuid
                val matches = uuid != null && uuid.equals(volumeId, ignoreCase = true)
                if (!matches) return@firstNotNullOfOrNull null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    vol.directory?.absolutePath
                } else {
                    val method = vol.javaClass.getMethod("getPath")
                    method.invoke(vol) as? String
                }
            }
        }.getOrNull()
    }

    private fun queryUniqueMediaStoreFilePath(
        context: Context,
        queryUri: Uri,
        selection: String?,
        selectionArgs: Array<String>?
    ): String? {
        val paths = runCatching {
            context.contentResolver.query(
                queryUri,
                arrayOf(MediaStore.MediaColumns.DATA),
                selection, selectionArgs, null
            )?.use { c ->
                val idx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
                val out = mutableListOf<String>()
                while (c.moveToNext() && out.size <= 2) {
                    if (idx >= 0) c.getString(idx)?.takeIf { it.isNotBlank() }?.let { out.add(it) }
                }
                out
            } ?: emptyList()
        }.getOrDefault(emptyList())
        return paths.singleOrNull()
    }

    private fun queryMediaStoreFilePath(
        context: Context,
        queryUri: Uri,
        selection: String?,
        selectionArgs: Array<String>?
    ): String? {
        val cols = buildList {
            add(MediaStore.MediaColumns.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.RELATIVE_PATH)
                add(MediaStore.MediaColumns.DISPLAY_NAME)
            }
        }.toTypedArray()
        return runCatching {
            context.contentResolver.query(queryUri, cols, selection, selectionArgs, null)?.use { c ->
                if (!c.moveToFirst()) return@use null
                val dataIdx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
                if (dataIdx >= 0) {
                    val direct = c.getString(dataIdx)
                    if (!direct.isNullOrBlank()) return@use direct
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val relIdx = c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                    val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                    val rel = if (relIdx >= 0) c.getString(relIdx) else null
                    val name = if (nameIdx >= 0) c.getString(nameIdx) else null
                    if (!rel.isNullOrBlank() && !name.isNullOrBlank()) {
                        val root = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
                        val candidate = "$root/${rel.trimStart('/')}$name"
                        if (File(candidate).exists()) return@use candidate
                    }
                }
                null
            }
        }.getOrNull()
    }
}
