package com.example.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.model.AnnotationType
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundSpec
import com.example.model.PageLayoutConfig
import com.example.model.EmbeddedMetadataPayload
import com.example.pdf.PdfDocumentEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class SlatePackageManifest(
    val format: String = "SLATE_NOTEBOOK",
    val version: Int = 1,
    val docName: String = "Document.pdf",
    val pageCount: Int = 1,
    val mimeType: String = "application/pdf",
    val createdAt: Long = System.currentTimeMillis()
)

data class ImportedSlateResult(
    val displayName: String,
    val pageCount: Int,
    val mimeType: String,
    val annotations: List<PageAnnotation>,
    val pageBackgrounds: Map<Int, PageBackgroundSpec>,
    val pageLayout: PageLayoutConfig?
)

/**
 * Proprietary `.slate` archive format for SLATE-to-SLATE device sharing (§8).
 *
 * Binary layout:
 * - Bytes 0..7: `SLATEV1\0` proprietary header (cannot be opened by generic PDF/image/ZIP apps)
 * - Bytes 8..N: ZIP container holding:
 *   - `manifest.json` (`SlatePackageManifest`)
 *   - `document.pdf` (clean base PDF without baked `/NotePDF` overlay streams)
 *   - `annotations.json` (`EmbeddedMetadataPayload` with editable annotations, backgrounds, layout)
 *   - `media/<entryName>` (all referenced annotation images & audio voice notes)
 */
object SlatePackageManager {

    const val MIME_TYPE = "application/vnd.slate.notebook"

    // Import size caps (zip-bomb / disk-fill guard). A real .slate package is
    // one PDF + its media, so these are generous for legitimate files.
    private const val MAX_PACKAGE_BYTES = 2L * 1024 * 1024 * 1024
    private const val MAX_ENTRY_BYTES = 2L * 1024 * 1024 * 1024
    private const val MAX_TOTAL_EXTRACTED_BYTES = 4L * 1024 * 1024 * 1024
    private const val MAX_JSON_ENTRY_BYTES = 64L * 1024 * 1024
    private const val MAX_ENTRY_COUNT = 5_000
    val SLATE_MAGIC: ByteArray = byteArrayOf(
        'S'.code.toByte(),
        'L'.code.toByte(),
        'A'.code.toByte(),
        'T'.code.toByte(),
        'E'.code.toByte(),
        'V'.code.toByte(),
        '1'.code.toByte(),
        0x00
    )

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun toSlateFileName(docName: String): String {
        val clean = docName.trim().ifBlank { "SLATE_Document" }
        val base = clean
            .removeSuffix(".slate")
            .removeSuffix(".SLATE")
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .trim()
            .ifBlank { "SLATE_Document" }
        return "$base.slate"
    }

    fun toDisplayPdfName(slateOrDocName: String): String {
        val clean = slateOrDocName.trim().ifBlank { "Document.pdf" }
        val stem = clean
            .removeSuffix(".slate")
            .removeSuffix(".SLATE")
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .ifBlank { "Document" }
        return "$stem.pdf"
    }

    fun hasSlateMagicHeader(file: File): Boolean {
        if (!file.exists() || file.length() < SLATE_MAGIC.size) return false
        return runCatching {
            FileInputStream(file).use { input ->
                val header = ByteArray(SLATE_MAGIC.size)
                val read = input.read(header)
                read == SLATE_MAGIC.size && header.contentEquals(SLATE_MAGIC)
            }
        }.getOrDefault(false)
    }

    fun isSlateUri(context: Context, uri: Uri, displayNameHint: String? = null): Boolean {
        val lowerHint = (displayNameHint ?: "").lowercase(Locale.US)
        if (lowerHint.endsWith(".slate")) return true
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        if (mime.equals(MIME_TYPE, ignoreCase = true)) return true
        if (uri.lastPathSegment?.lowercase(Locale.US)?.endsWith(".slate") == true) return true
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val header = ByteArray(SLATE_MAGIC.size)
                var totalRead = 0
                while (totalRead < header.size) {
                    val n = input.read(header, totalRead, header.size - totalRead)
                    if (n <= 0) break
                    totalRead += n
                }
                totalRead == SLATE_MAGIC.size && header.contentEquals(SLATE_MAGIC)
            } ?: false
        }.getOrDefault(false)
    }

    /**
     * Packages [sourcePdfFile] + editable [annotations] + [pageBackgrounds] + [pageLayout] + linked media files
     * into a proprietary `<docName>.slate` file at [outSlateFile].
     */
    suspend fun exportSlatePackage(
        context: Context,
        sourcePdfFile: File,
        docName: String,
        mimeType: String = "application/pdf",
        annotations: List<PageAnnotation>,
        pageBackgrounds: Map<Int, PageBackgroundSpec> = emptyMap(),
        pageLayout: PageLayoutConfig? = null,
        outSlateFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        if (!sourcePdfFile.exists() || sourcePdfFile.length() == 0L) return@withContext false
        val cleanPdf = File(context.cacheDir, "slate_clean_${UUID.randomUUID()}.pdf")
        try {
            val cleanedOk = PdfDocumentEngine.createCleanRenderFile(sourcePdfFile, cleanPdf)
            val basePdf = if (cleanedOk && cleanPdf.exists() && cleanPdf.length() > 0L) cleanPdf else sourcePdfFile
            val pageCount = PdfDocumentEngine.getPageCount(basePdf).coerceAtLeast(1)

            // Collect and rewrite media paths cleanly inside ZIP `media/`
            val mediaEntries = linkedMapOf<String, File>()
            val rewrittenAnnotations = annotations.map { ann ->
                val rawMedia = ann.mediaPath
                if (!rawMedia.isNullOrBlank()) {
                    val mediaFile = File(rawMedia)
                    if (mediaFile.exists() && mediaFile.isFile) {
                        val safeMediaName = "${ann.id.take(12)}_${mediaFile.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
                        val entryPath = "media/$safeMediaName"
                        mediaEntries[entryPath] = mediaFile
                        ann.copy(mediaPath = entryPath)
                    } else ann
                } else ann
            }

            val manifest = SlatePackageManifest(
                version = 1,
                docName = toDisplayPdfName(docName),
                pageCount = pageCount,
                mimeType = "application/pdf"
            )
            val payload = EmbeddedMetadataPayload(
                version = 2,
                annotations = rewrittenAnnotations,
                pageBackgrounds = pageBackgrounds,
                pageLayout = pageLayout
            )

            outSlateFile.parentFile?.mkdirs()
            FileOutputStream(outSlateFile).use { fos ->
                fos.write(SLATE_MAGIC)
                ZipOutputStream(fos).use { zos ->
                    // 1. manifest.json
                    zos.putNextEntry(ZipEntry("manifest.json"))
                    zos.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    // 2. annotations.json
                    zos.putNextEntry(ZipEntry("annotations.json"))
                    zos.write(json.encodeToString(payload).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    // 3. document.pdf
                    zos.putNextEntry(ZipEntry("document.pdf"))
                    FileInputStream(basePdf).use { it.copyTo(zos) }
                    zos.closeEntry()

                    // 4. media/* (images, voice notes, stickers, etc.)
                    mediaEntries.forEach { (entryPath, f) ->
                        zos.putNextEntry(ZipEntry(entryPath))
                        FileInputStream(f).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            outSlateFile.exists() && outSlateFile.length() > SLATE_MAGIC.size
        } catch (_: Exception) {
            runCatching { outSlateFile.delete() }
            false
        } finally {
            runCatching { cleanPdf.delete() }
        }
    }

    /**
     * Unpacks a `.slate` package from [slateUri] into [destPdfFile], restoring embedded media into [mediaDir]/[audioDir]
     * and returning all editable [PageAnnotation]s, backgrounds, and page layout.
     */
    suspend fun importSlatePackageFromUri(
        context: Context,
        slateUri: Uri,
        destPdfFile: File,
        mediaDir: File,
        audioDir: File,
        displayNameFallback: String = "Shared_Note"
    ): ImportedSlateResult? = withContext(Dispatchers.IO) {
        val tempSlate = File(context.cacheDir, "import_slate_${UUID.randomUUID()}.slate")
        try {
            val copied = context.contentResolver.openInputStream(slateUri)?.use { input ->
                FileOutputStream(tempSlate).use { output ->
                    copyBounded(input, output, MAX_PACKAGE_BYTES)
                }
            } ?: false
            if (!copied || !tempSlate.exists()) return@withContext null
            importSlatePackageFromFile(tempSlate, destPdfFile, mediaDir, audioDir, displayNameFallback)
        } finally {
            runCatching { tempSlate.delete() }
        }
    }

    suspend fun importSlatePackageFromFile(
        slateFile: File,
        destPdfFile: File,
        mediaDir: File,
        audioDir: File,
        displayNameFallback: String = "Shared_Note"
    ): ImportedSlateResult? = withContext(Dispatchers.IO) {
        if (!hasSlateMagicHeader(slateFile)) return@withContext null
        mediaDir.mkdirs()
        audioDir.mkdirs()
        destPdfFile.parentFile?.mkdirs()

        var manifest: SlatePackageManifest? = null
        var payload = EmbeddedMetadataPayload()
        var pdfWritten = false
        val extractedMediaMap = mutableMapOf<String, String>()

        try {
            BufferedInputStream(FileInputStream(slateFile)).use { bis ->
                val magicBuf = ByteArray(SLATE_MAGIC.size)
                val read = bis.read(magicBuf)
                if (read != SLATE_MAGIC.size || !magicBuf.contentEquals(SLATE_MAGIC)) {
                    return@withContext null
                }
                var entryCount = 0
                var totalExtracted = 0L
                ZipInputStream(bis).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!entry.isDirectory) {
                            if (++entryCount > MAX_ENTRY_COUNT) {
                                throw java.io.IOException("Too many entries in .slate package")
                            }
                            when {
                                name == "manifest.json" -> {
                                    val text = readEntryBytes(zis).toString(Charsets.UTF_8)
                                    manifest = runCatching { json.decodeFromString<SlatePackageManifest>(text) }.getOrNull()
                                }
                                name == "annotations.json" -> {
                                    val text = readEntryBytes(zis).toString(Charsets.UTF_8)
                                    payload = runCatching { json.decodeFromString<EmbeddedMetadataPayload>(text) }
                                        .getOrDefault(EmbeddedMetadataPayload())
                                }
                                name == "document.pdf" -> {
                                    val written = FileOutputStream(destPdfFile).use { fos ->
                                        copyBounded(zis, fos, MAX_ENTRY_BYTES)
                                    }
                                    totalExtracted += destPdfFile.length()
                                    if (!written || totalExtracted > MAX_TOTAL_EXTRACTED_BYTES) {
                                        throw java.io.IOException(".slate package too large")
                                    }
                                    pdfWritten = destPdfFile.exists() && destPdfFile.length() > 0L
                                }
                                name.startsWith("media/") -> {
                                    val fileName = name.substringAfter("media/").replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                    if (fileName.isNotBlank()) {
                                        val isAudio = fileName.endsWith(".m4a", true) ||
                                            fileName.endsWith(".aac", true) ||
                                            fileName.endsWith(".mp3", true) ||
                                            fileName.startsWith("voice_", true)
                                        val targetDir = if (isAudio) audioDir else mediaDir
                                        val destMedia = File(targetDir, "${UUID.randomUUID().toString().take(8)}_$fileName")
                                        val written = FileOutputStream(destMedia).use { fos ->
                                            copyBounded(zis, fos, MAX_ENTRY_BYTES)
                                        }
                                        totalExtracted += destMedia.length()
                                        if (!written || totalExtracted > MAX_TOTAL_EXTRACTED_BYTES) {
                                            runCatching { destMedia.delete() }
                                            throw java.io.IOException(".slate package too large")
                                        }
                                        extractedMediaMap[name] = destMedia.absolutePath
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            if (!pdfWritten) return@withContext null

            val restoredAnnotations = payload.annotations.map { ann ->
                val mappedMedia = ann.mediaPath?.let { extractedMediaMap[it] } ?: ann.mediaPath
                if (mappedMedia != ann.mediaPath) ann.copy(mediaPath = mappedMedia) else ann
            }
            val pageCount = PdfDocumentEngine.getPageCount(destPdfFile).coerceAtLeast(manifest?.pageCount ?: 1)
            val resolvedName = toDisplayPdfName(manifest?.docName ?: displayNameFallback)
            ImportedSlateResult(
                displayName = resolvedName,
                pageCount = pageCount,
                mimeType = manifest?.mimeType ?: "application/pdf",
                annotations = restoredAnnotations,
                pageBackgrounds = payload.pageBackgrounds,
                pageLayout = payload.pageLayout
            )
        } catch (_: Exception) {
            // Aborted/oversized/corrupt package: leave no partial PDF or
            // orphaned media behind.
            runCatching { destPdfFile.delete() }
            extractedMediaMap.values.forEach { runCatching { File(it).delete() } }
            null
        }
    }

    fun shareSlateFile(context: Context, slateFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            slateFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, slateFile.name)
            putExtra(Intent.EXTRA_TITLE, slateFile.name)
            clipData = android.content.ClipData.newUri(context.contentResolver, slateFile.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, slateFile.name).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun readEntryBytes(zis: ZipInputStream): ByteArray {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        while (true) {
            val n = zis.read(buf)
            if (n <= 0) break
            total += n
            if (total > MAX_JSON_ENTRY_BYTES) {
                throw java.io.IOException("JSON entry too large in .slate package")
            }
            baos.write(buf, 0, n)
        }
        return baos.toByteArray()
    }

    /** Copies at most [maxBytes]; returns false (stopping early) if exceeded. */
    private fun copyBounded(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        maxBytes: Long
    ): Boolean {
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) return false
            output.write(buf, 0, n)
        }
        return true
    }
}
