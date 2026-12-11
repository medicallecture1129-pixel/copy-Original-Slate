package com.example.pdf

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import android.util.Xml
import androidx.core.content.res.ResourcesCompat
import androidx.documentfile.provider.DocumentFile
import com.example.R
import com.example.data.preferences.SaveMode
import com.example.model.AnnotationType
import com.example.model.EmbeddedMetadataPayload
import com.example.model.HighlighterMode
import com.example.model.NotebookCoverStyle
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.model.PageLayoutConfig
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.model.PdfFormField
import com.example.model.PdfTextSpan
import com.example.model.PdfTocEntry
import com.example.model.PenStyle
import com.example.model.ShapeKind
import com.example.model.StampKind
import com.example.model.StrokeDashStyle
import com.example.model.TextAlignChoice
import com.example.model.TextFontChoice
import com.example.model.TextVerticalAlign
import com.example.ui.components.ResourceLibraryRenderer
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.multipdf.Splitter
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdfwriter.ContentStreamWriter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionGoTo
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDChoice
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDRadioButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.xmlpull.v1.XmlPullParser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node

sealed interface SaveResult {
    data class Success(
        val replacedOriginalUri: Boolean,
        val fileSize: Long,
        val savedPath: String? = null,
        val savedHash: String = "",
        val textLayerIntact: Boolean = true,
        val savedAt: Long = System.currentTimeMillis(),
        val durationMs: Long = 0L,
        val isIncremental: Boolean = false,
        val newDiskLastModified: Long? = null
    ) : SaveResult
    data class NeedsSaveAsFallback(
        val originUri: String?,
        val reason: String,
        val isExternalOpenWith: Boolean = false
    ) : SaveResult
    data class ConflictDetected(
        val originPathOrUri: String,
        val diskModifiedAt: Long
    ) : SaveResult
    data class NeedsFormatAwareChoice(
        val docName: String,
        val sourceFormat: String,
        val targetPdfName: String,
        val canSaveSameFolder: Boolean
    ) : SaveResult
    data class Error(val message: String) : SaveResult
}

data class MergeInputSource(
    val label: String,
    val file: File? = null,
    val uri: Uri? = null,
    val pageRangeText: String = "", // e.g. "1-3, 5" or blank = all
    val password: String? = null
)

sealed interface MergeOutcome {
    data class Success(val outputFile: File, val totalPages: Int, val skippedFiles: List<String>) : MergeOutcome
    data class PasswordRequired(val sourceIndex: Int, val label: String) : MergeOutcome
    data class Error(val message: String) : MergeOutcome
}

enum class DetectedImportFormat {
    SLATE,
    PDF,
    IMAGE,
    DOCX,
    DOC,
    PPTX,
    PPT,
    UNKNOWN
}

object PdfDocumentEngine {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private const val META_KEY = "NotePDF_Annotations_V1"

    private fun loadPdfDocument(file: File, password: String? = null): PDDocument {
        val mem = MemoryUsageSetting.setupTempFileOnly()
        return if (password != null) PDDocument.load(file, password, mem) else PDDocument.load(file, mem)
    }

    private fun loadPdfDocument(stream: InputStream, password: String? = null): PDDocument {
        val mem = MemoryUsageSetting.setupTempFileOnly()
        return if (password != null) PDDocument.load(stream, password, mem) else PDDocument.load(stream, mem)
    }

    private fun fileContainsAsciiToken(file: File, asciiToken: String): Boolean {
        if (!file.exists() || !file.isFile || file.length() == 0L) return false
        val needle = asciiToken.toByteArray(Charsets.US_ASCII)
        if (needle.isEmpty()) return true
        val chunkSize = 65_536
        val overlap = (needle.size - 1).coerceAtLeast(0)
        val buffer = ByteArray(chunkSize + overlap)
        return runCatching {
            file.inputStream().use { input ->
                var carry = 0
                while (true) {
                    val read = input.read(buffer, carry, chunkSize)
                    if (read <= 0) break
                    val total = carry + read
                    val limit = total - needle.size
                    val firstByte = needle[0]
                    var i = 0
                    while (i <= limit) {
                        if (buffer[i] == firstByte) {
                            var matched = true
                            var j = 1
                            while (j < needle.size) {
                                if (buffer[i + j] != needle[j]) {
                                    matched = false
                                    break
                                }
                                j++
                            }
                            if (matched) return@runCatching true
                        }
                        i++
                    }
                    if (overlap > 0 && total >= overlap) {
                        System.arraycopy(buffer, total - overlap, buffer, 0, overlap)
                        carry = overlap
                    } else {
                        carry = 0
                    }
                }
            }
            false
        }.getOrDefault(true)
    }

    fun detectImportFormatFromBytes(
        rawBytes: ByteArray,
        rawName: String = "",
        mimeHint: String = ""
    ): DetectedImportFormat {
        val lower = rawName.lowercase(Locale.ROOT)
        val mime = mimeHint.lowercase(Locale.ROOT)
        if (lower.endsWith(".slate") || mime.contains("vnd.notepdf.slate")) {
            return DetectedImportFormat.SLATE
        }
        if (isPdfMagicBytes(rawBytes)) return DetectedImportFormat.PDF
        if (isImageMagicBytes(rawBytes)) return DetectedImportFormat.IMAGE
        if (LegacyOfficeParser.isOle2Header(rawBytes)) {
            return when (LegacyOfficeParser.detectOle2Kind(rawBytes)) {
                Ole2DocKind.PPT -> DetectedImportFormat.PPT
                Ole2DocKind.DOC -> DetectedImportFormat.DOC
                else -> when {
                    lower.endsWith(".ppt") || mime.contains("powerpoint") -> DetectedImportFormat.PPT
                    lower.endsWith(".doc") || mime.contains("msword") -> DetectedImportFormat.DOC
                    else -> DetectedImportFormat.UNKNOWN
                }
            }
        }
        val isZip = rawBytes.size >= 4 &&
            rawBytes[0] == 'P'.code.toByte() && rawBytes[1] == 'K'.code.toByte()
        if (isZip) {
            var hasWord = false
            var hasPpt = false
            var hasSlateManifest = false
            runCatching {
                ZipInputStream(rawBytes.inputStream()).use { zis ->
                    var e = zis.nextEntry
                    var guard = 0
                    while (e != null && guard < 120) {
                        val name = e.name.replace('\\', '/').trimStart('/').lowercase(Locale.ROOT)
                        if (name == "manifest.json") hasSlateManifest = true
                        if (name.startsWith("ppt/")) hasPpt = true
                        if (name.startsWith("word/")) hasWord = true
                        if (hasPpt || hasWord) break
                        zis.closeEntry()
                        e = runCatching { zis.nextEntry }.getOrNull()
                        guard++
                    }
                }
            }
            if (hasSlateManifest && !hasWord && !hasPpt) return DetectedImportFormat.SLATE
            if (hasPpt) return DetectedImportFormat.PPTX
            if (hasWord) return DetectedImportFormat.DOCX
        }
        return when {
            mime.contains("presentation") || mime.contains("powerpoint") || lower.endsWith(".pptx") -> DetectedImportFormat.PPTX
            lower.endsWith(".ppt") -> DetectedImportFormat.PPT
            mime.contains("wordprocessingml") || lower.endsWith(".docx") -> DetectedImportFormat.DOCX
            mime.contains("msword") || mime.contains("word") || lower.endsWith(".doc") -> DetectedImportFormat.DOC
            mime.startsWith("image/") || lower.endsWith(".png") || lower.endsWith(".jpg") ||
                lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".bmp") -> DetectedImportFormat.IMAGE
            mime.contains("pdf") || lower.endsWith(".pdf") -> DetectedImportFormat.PDF
            else -> DetectedImportFormat.UNKNOWN
        }
    }

    fun detectImportFormat(
        context: Context,
        uri: Uri,
        rawName: String = "",
        mimeHint: String = ""
    ): DetectedImportFormat {
        if (com.example.sync.SlatePackageManager.isSlateUri(context, uri, rawName)) {
            return DetectedImportFormat.SLATE
        }
        val headBytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val cap = 256 * 1024
                val buf = ByteArray(4096)
                val baos = ByteArrayOutputStream()
                var total = 0
                while (total < cap) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    baos.write(buf, 0, n)
                    total += n
                }
                baos.toByteArray()
            }
        }.getOrNull() ?: ByteArray(0)

        // Small header handles PDF, Image, and many ZIPs immediately; for large OLE2 or large ZIPs inspect on disk without full readBytes()
        val initial = detectImportFormatFromBytes(headBytes, rawName, mimeHint)
        if (initial != DetectedImportFormat.UNKNOWN) return initial

        val tmpProbe = File(context.cacheDir, "probe_${UUID.randomUUID()}.tmp")
        try {
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmpProbe).use { out -> input.copyTo(out) }
                } != null
            }.getOrDefault(false)
            if (!copied || !tmpProbe.exists() || tmpProbe.length() == 0L) return DetectedImportFormat.UNKNOWN

            val magicBuf = ByteArray(1024)
            val magicLen = runCatching {
                FileInputStream(tmpProbe).use { it.read(magicBuf) }
            }.getOrDefault(0).coerceAtLeast(0)
            val headSlice = if (magicLen > 0) magicBuf.copyOf(magicLen) else ByteArray(0)
            if (isPdfMagicBytes(headSlice)) return DetectedImportFormat.PDF
            if (isImageMagicBytes(headSlice)) return DetectedImportFormat.IMAGE
            if (headSlice.size >= 4 && headSlice[0] == 'P'.code.toByte() && headSlice[1] == 'K'.code.toByte()) {
                var hasWord = false
                var hasPpt = false
                var hasSlateManifest = false
                runCatching {
                    ZipFile(tmpProbe).use { zf ->
                        val entries = zf.entries()
                        var guard = 0
                        while (entries.hasMoreElements() && guard < 240) {
                            val name = entries.nextElement().name.replace('\\', '/').trimStart('/').lowercase(Locale.ROOT)
                            if (name == "manifest.json") hasSlateManifest = true
                            if (name.startsWith("ppt/")) hasPpt = true
                            if (name.startsWith("word/")) hasWord = true
                            if (hasPpt || hasWord) break
                            guard++
                        }
                    }
                }
                if (hasSlateManifest && !hasWord && !hasPpt) return DetectedImportFormat.SLATE
                if (hasPpt) return DetectedImportFormat.PPTX
                if (hasWord) return DetectedImportFormat.DOCX
            }
            return detectImportFormatFromBytes(headSlice, rawName, mimeHint)
        } finally {
            runCatching { tmpProbe.delete() }
        }
    }

    private fun isImageMagicBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        // PNG
        if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) return true
        // JPEG
        if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) return true
        // GIF
        if (bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()) return true
        // BMP
        if (bytes[0] == 'B'.code.toByte() && bytes[1] == 'M'.code.toByte()) return true
        // WEBP (RIFF....WEBP)
        if (bytes.size >= 12 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        ) return true
        return false
    }

    fun pageRectFor(
        size: PageSizeOption,
        orientation: PageOrientation,
        customWidthPt: Float? = null,
        customHeightPt: Float? = null
    ): PDRectangle {
        if (customWidthPt != null && customHeightPt != null && customWidthPt > 40f && customHeightPt > 40f) {
            val minDim = min(customWidthPt, customHeightPt).coerceIn(120f, 3600f)
            val maxDim = max(customWidthPt, customHeightPt).coerceIn(120f, 3600f)
            return if (orientation == PageOrientation.LANDSCAPE) PDRectangle(maxDim, minDim) else PDRectangle(minDim, maxDim)
        }
        return when (size) {
            PageSizeOption.WIDESCREEN_16_9 -> if (orientation == PageOrientation.PORTRAIT) PDRectangle(540f, 960f) else PDRectangle(960f, 540f)
            PageSizeOption.STANDARD_4_3 -> if (orientation == PageOrientation.PORTRAIT) PDRectangle(600f, 800f) else PDRectangle(800f, 600f)
            else -> {
                val base = when (size) {
                    PageSizeOption.A2 -> PDRectangle(1190.55f, 1683.78f)
                    PageSizeOption.A3 -> PDRectangle.A3
                    PageSizeOption.A4 -> PDRectangle.A4
                    PageSizeOption.A5 -> PDRectangle.A5
                    PageSizeOption.B5 -> PDRectangle(498.9f, 708.66f)
                    PageSizeOption.LETTER -> PDRectangle.LETTER
                    PageSizeOption.LEGAL -> PDRectangle.LEGAL
                    PageSizeOption.TABLOID -> PDRectangle(792f, 1224f)
                    PageSizeOption.EXECUTIVE -> PDRectangle(522f, 756f)
                    else -> PDRectangle.A4
                }
                if (orientation == PageOrientation.LANDSCAPE) PDRectangle(base.height, base.width) else base
            }
        }
    }

    suspend fun getPageCount(file: File, password: String? = null): Int = withContext(Dispatchers.IO) {
        if (password == null && file.exists() && file.length() > 0L) {
            val fastCount = runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { it.pageCount }
                }
            }.getOrNull()
            if (fastCount != null && fastCount > 0) return@withContext fastCount
        }
        runCatching {
            loadPdfDocument(file, password).use { it.numberOfPages }
        }.getOrDefault(1)
    }

    suspend fun getPageAspectRatios(file: File, password: String? = null): List<Float> = withContext(Dispatchers.IO) {
        if (password == null && file.exists() && file.length() > 0L) {
            val fastRatios = runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val total = renderer.pageCount
                        (0 until total).map { i ->
                            renderer.openPage(i).use { page ->
                                if (page.height > 0) (page.width.toFloat() / page.height.toFloat()).coerceIn(0.35f, 2.8f) else 0.707f
                            }
                        }
                    }
                }
            }.getOrNull()
            if (!fastRatios.isNullOrEmpty()) return@withContext fastRatios
        }
        runCatching {
            loadPdfDocument(file, password).use { d ->
                (0 until d.numberOfPages).map { i ->
                    val page = d.getPage(i)
                    val box = page.cropBox ?: page.mediaBox
                    val rot = ((page.rotation % 360) + 360) % 360
                    val w = if (rot == 90 || rot == 270) box.height else box.width
                    val h = if (rot == 90 || rot == 270) box.width else box.height
                    if (h > 0f) (w / h).coerceIn(0.35f, 2.8f) else 0.707f
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun createBlankOrNotebookPdf(
        context: Context,
        outputFile: File,
        title: String,
        size: PageSizeOption,
        orientation: PageOrientation,
        template: PageTemplate,
        coverStyle: NotebookCoverStyle,
        initialPages: Int = 1,
        initialBackground: PageBackgroundSpec? = null,
        pageColorArgb: Int = 0xFFFFFFFF.toInt(),
        pageLayout: PageLayoutConfig? = PageLayoutConfig(size, orientation, template, pageColorArgb)
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            PDDocument().use { doc ->
                val rect = pageRectFor(
                    size = size,
                    orientation = orientation,
                    customWidthPt = pageLayout?.customSizeWidthPt,
                    customHeightPt = pageLayout?.customSizeHeightPt
                )
                if (coverStyle != NotebookCoverStyle.NONE) {
                    val coverPage = PDPage(rect)
                    doc.addPage(coverPage)
                    drawNotebookCover(context, doc, coverPage, title, coverStyle)
                }
                val bgMap = mutableMapOf<Int, PageBackgroundSpec>()
                val startOffset = if (coverStyle != NotebookCoverStyle.NONE) 1 else 0
                val normalizedColor = if (pageColorArgb == 0xFFFFFFFF.toInt()) null else pageColorArgb
                repeat(initialPages.coerceAtLeast(1)) { idx ->
                    val page = PDPage(rect)
                    doc.addPage(page)
                    drawPageTemplate(doc, page, template, bgColorArgb = normalizedColor)
                    if (initialBackground != null) {
                        bgMap[startOffset + idx] = initialBackground
                    }
                }
                if (bgMap.isNotEmpty() || pageLayout != null) {
                    val info = doc.documentInformation
                    info.setCustomMetadataValue(
                        META_KEY,
                        json.encodeToString(EmbeddedMetadataPayload(2, emptyList(), bgMap, pageLayout))
                    )
                    doc.documentInformation = info
                }
                doc.save(outputFile)
            }
            true
        }.getOrDefault(false)
    }

    private fun drawNotebookCover(
        context: Context,
        doc: PDDocument,
        page: PDPage,
        title: String,
        style: NotebookCoverStyle
    ) {
        val w = page.mediaBox.width
        val h = page.mediaBox.height
        val (bgRgb, accentRgb, textRgb) = when (style) {
            NotebookCoverStyle.CLASSIC_BLUE -> Triple(Triple(29, 78, 216), Triple(245, 158, 11), Triple(255, 255, 255))
            NotebookCoverStyle.EMERALD_GRID -> Triple(Triple(6, 95, 70), Triple(167, 243, 208), Triple(255, 255, 255))
            NotebookCoverStyle.AMBER_KRAFT -> Triple(Triple(180, 83, 9), Triple(254, 243, 199), Triple(255, 255, 255))
            NotebookCoverStyle.MIDNIGHT_GOLD -> Triple(Triple(15, 23, 42), Triple(251, 191, 36), Triple(248, 250, 252))
            else -> Triple(Triple(250, 248, 245), Triple(29, 78, 216), Triple(24, 28, 36))
        }
        PDPageContentStream(doc, page).use { cs ->
            cs.setNonStrokingColor(bgRgb.first / 255f, bgRgb.second / 255f, bgRgb.third / 255f)
            cs.addRect(0f, 0f, w, h)
            cs.fill()
            // Spine band
            cs.setNonStrokingColor(accentRgb.first / 255f, accentRgb.second / 255f, accentRgb.third / 255f)
            cs.addRect(0f, 0f, 28f, h)
            cs.fill()
            cs.addRect(56f, h * 0.56f, w - 112f, 4f)
            cs.fill()
        }
        // Render crisp Bengali + English title using Android StaticLayout bitmap
        val bmp = renderBengaliTextBitmap(
            context = context,
            text = title.ifBlank { "SLATE Notebook" },
            textSizePx = 56f,
            colorArgb = android.graphics.Color.rgb(textRgb.first, textRgb.second, textRgb.third),
            widthPx = 900,
            fontChoice = TextFontChoice.NOTO_SANS_BENGALI,
            bold = true,
            italic = false,
            underline = false,
            align = TextAlignChoice.LEFT
        )
        val pdImg = LosslessFactory.createFromImage(doc, bmp)
        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
            val drawW = w - 112f
            val drawH = drawW * (bmp.height.toFloat() / bmp.width.toFloat())
            cs.drawImage(pdImg, 56f, h * 0.60f, drawW, drawH)
        }
        bmp.recycle()
    }

    fun drawPageTemplate(
        doc: PDDocument,
        page: PDPage,
        template: PageTemplate,
        bgColorArgb: Int?
    ) {
        val w = page.mediaBox.width
        val h = page.mediaBox.height
        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.PREPEND, true, true).use { cs ->
            if (bgColorArgb != null) {
                val r = android.graphics.Color.red(bgColorArgb) / 255f
                val g = android.graphics.Color.green(bgColorArgb) / 255f
                val b = android.graphics.Color.blue(bgColorArgb) / 255f
                cs.setNonStrokingColor(r, g, b)
                cs.addRect(0f, 0f, w, h)
                cs.fill()
            }
            when (template) {
                PageTemplate.BLANK -> Unit
                PageTemplate.RULED -> {
                    cs.setStrokingColor(0.78f, 0.84f, 0.92f)
                    cs.setLineWidth(0.7f)
                    var y = h - 64f
                    while (y > 48f) {
                        cs.moveTo(36f, y)
                        cs.lineTo(w - 36f, y)
                        cs.stroke()
                        y -= 26f
                    }
                    // Margin line
                    cs.setStrokingColor(0.92f, 0.58f, 0.58f)
                    cs.moveTo(64f, 36f)
                    cs.lineTo(64f, h - 36f)
                    cs.stroke()
                }
                PageTemplate.FOUR_LINE -> {
                    var y = h - 54f
                    val gap = 9f
                    while (y - gap * 3f > 44f) {
                        cs.setStrokingColor(0.90f, 0.48f, 0.48f)
                        cs.setLineWidth(0.6f)
                        cs.moveTo(32f, y); cs.lineTo(w - 32f, y); cs.stroke()
                        cs.setStrokingColor(0.55f, 0.72f, 0.92f)
                        cs.moveTo(32f, y - gap); cs.lineTo(w - 32f, y - gap); cs.stroke()
                        cs.moveTo(32f, y - gap * 2f); cs.lineTo(w - 32f, y - gap * 2f); cs.stroke()
                        cs.setStrokingColor(0.90f, 0.48f, 0.48f)
                        cs.moveTo(32f, y - gap * 3f); cs.lineTo(w - 32f, y - gap * 3f); cs.stroke()
                        y -= gap * 5.2f
                    }
                }
                PageTemplate.GRID -> {
                    cs.setStrokingColor(0.84f, 0.88f, 0.92f)
                    cs.setLineWidth(0.5f)
                    val step = 22f
                    var x = 28f
                    while (x < w - 28f) {
                        cs.moveTo(x, 28f); cs.lineTo(x, h - 28f); cs.stroke()
                        x += step
                    }
                    var y = 28f
                    while (y < h - 28f) {
                        cs.moveTo(28f, y); cs.lineTo(w - 28f, y); cs.stroke()
                        y += step
                    }
                }
                PageTemplate.GRAPH_FINE -> {
                    val step = 11f
                    var col = 0
                    var x = 24f
                    while (x <= w - 24f) {
                        val major = col % 5 == 0
                        cs.setStrokingColor(if (major) 0.70f else 0.88f, if (major) 0.80f else 0.92f, if (major) 0.90f else 0.96f)
                        cs.setLineWidth(if (major) 0.75f else 0.35f)
                        cs.moveTo(x, 24f); cs.lineTo(x, h - 24f); cs.stroke()
                        x += step
                        col++
                    }
                    var row = 0
                    var y = 24f
                    while (y <= h - 24f) {
                        val major = row % 5 == 0
                        cs.setStrokingColor(if (major) 0.70f else 0.88f, if (major) 0.80f else 0.92f, if (major) 0.90f else 0.96f)
                        cs.setLineWidth(if (major) 0.75f else 0.35f)
                        cs.moveTo(24f, y); cs.lineTo(w - 24f, y); cs.stroke()
                        y += step
                        row++
                    }
                }
                PageTemplate.DOTTED -> {
                    cs.setNonStrokingColor(0.68f, 0.72f, 0.78f)
                    val step = 20f
                    var x = 30f
                    while (x < w - 30f) {
                        var y = 30f
                        while (y < h - 30f) {
                            cs.addRect(x - 0.7f, y - 0.7f, 1.4f, 1.4f)
                            y += step
                        }
                        x += step
                    }
                    cs.fill()
                }
                PageTemplate.ISOMETRIC -> {
                    cs.setNonStrokingColor(0.62f, 0.68f, 0.76f)
                    val dx = 22f
                    val dy = 12.7f
                    var row = 0
                    var y = 30f
                    while (y < h - 30f) {
                        var x = if (row % 2 == 0) 30f else 30f + dx / 2f
                        while (x < w - 30f) {
                            cs.addRect(x - 0.7f, y - 0.7f, 1.4f, 1.4f)
                            x += dx
                        }
                        y += dy
                        row++
                    }
                    cs.fill()
                }
                PageTemplate.CORNELL -> {
                    // Header line + left cue column + bottom summary area
                    cs.setStrokingColor(0.55f, 0.65f, 0.80f)
                    cs.setLineWidth(1.2f)
                    val cueX = w * 0.30f
                    val sumY = h * 0.22f
                    val headY = h - 72f
                    cs.moveTo(28f, headY); cs.lineTo(w - 28f, headY); cs.stroke()
                    cs.moveTo(cueX, sumY); cs.lineTo(cueX, headY); cs.stroke()
                    cs.moveTo(28f, sumY); cs.lineTo(w - 28f, sumY); cs.stroke()
                    cs.setStrokingColor(0.84f, 0.88f, 0.92f)
                    cs.setLineWidth(0.6f)
                    var y = headY - 26f
                    while (y > sumY + 12f) {
                        cs.moveTo(cueX + 8f, y); cs.lineTo(w - 28f, y); cs.stroke()
                        y -= 26f
                    }
                }
                PageTemplate.MUSIC_STAFF -> {
                    cs.setStrokingColor(0.58f, 0.64f, 0.72f)
                    cs.setLineWidth(0.6f)
                    var baseY = h - 68f
                    while (baseY - 28f > 48f) {
                        for (line in 0 until 5) {
                            val ly = baseY - line * 6.5f
                            cs.moveTo(32f, ly); cs.lineTo(w - 32f, ly); cs.stroke()
                        }
                        baseY -= 58f
                    }
                }
                PageTemplate.PLANNER_WEEKLY -> {
                    cs.setStrokingColor(0.72f, 0.78f, 0.86f)
                    cs.setLineWidth(0.8f)
                    val m = 28f
                    val bw = (w - m * 2f) / 2f
                    val bh = (h - m * 2f) / 4f
                    for (r in 0..3) {
                        for (c in 0..1) {
                            val bx = m + c * bw
                            val by = m + r * bh
                            cs.addRect(bx + 3f, by + 3f, bw - 6f, bh - 6f)
                            cs.stroke()
                        }
                    }
                }
            }
        }
    }

    fun computeEqualWidthPageSize(
        imgWidth: Int,
        imgHeight: Int,
        fixedWidthPt: Float = 595f
    ): Pair<Float, Float> {
        val w = imgWidth.coerceAtLeast(1).toFloat()
        val h = imgHeight.coerceAtLeast(1).toFloat()
        val ratioHOverW = (h / w).coerceIn(0.25f, 4.5f)
        val pageH = (fixedWidthPt * ratioHOverW).coerceIn(180f, 3000f)
        return fixedWidthPt to pageH
    }

    private fun decodeBitmapWithExif(context: Context, uri: Uri, maxDimPx: Int = 2400): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        }
        var sample = 1
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            while ((bounds.outWidth / sample) > maxDimPx || (bounds.outHeight / sample) > maxDimPx) {
                sample *= 2
            }
        }
        val decoded = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(
                    stream,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
                )
            }
        } catch (_: OutOfMemoryError) {
            System.gc()
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(
                        stream,
                        null,
                        BitmapFactory.Options().apply { inSampleSize = (sample * 2).coerceAtLeast(2) }
                    )
                }
            }.getOrNull()
        } ?: return null
        val orientation = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                context.contentResolver.openInputStream(uri)?.use { exifStream ->
                    android.media.ExifInterface(exifStream).getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: android.media.ExifInterface.ORIENTATION_NORMAL
            } else {
                android.media.ExifInterface.ORIENTATION_NORMAL
            }
        }.getOrDefault(android.media.ExifInterface.ORIENTATION_NORMAL)
        val degrees = when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return decoded
        val matrix = android.graphics.Matrix().apply { postRotate(degrees) }
        return runCatching {
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded) decoded.recycle()
            rotated
        }.getOrDefault(decoded)
    }

    suspend fun createPdfFromBitmaps(
        bitmaps: List<Bitmap>,
        outputFile: File,
        onProgress: ((Float) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val unifiedWidthPt = 595f
            PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                val total = bitmaps.size.coerceAtLeast(1)
                bitmaps.forEachIndexed { idx, bmp ->
                    val (pageW, pageH) = computeEqualWidthPageSize(bmp.width, bmp.height, unifiedWidthPt)
                    val rect = PDRectangle(pageW, pageH)
                    val page = PDPage(rect)
                    doc.addPage(page)
                    val pdImage = JPEGFactory.createFromImage(doc, bmp, 0.90f)
                    PDPageContentStream(doc, page).use { cs ->
                        cs.drawImage(pdImage, 0f, 0f, pageW, pageH)
                    }
                    onProgress?.invoke((idx + 1f) / total)
                }
                doc.save(outputFile)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun createPdfFromImageUris(
        context: Context,
        uris: List<Uri>,
        outputFile: File,
        onProgress: ((Float) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext false
        try {
            val unifiedWidthPt = 595f
            var addedPages = 0
            PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                val total = uris.size.coerceAtLeast(1)
                uris.forEachIndexed { idx, uri ->
                    val bmp = decodeBitmapWithExif(context, uri, maxDimPx = 2200)
                    if (bmp != null) {
                        try {
                            val (pageW, pageH) = computeEqualWidthPageSize(bmp.width, bmp.height, unifiedWidthPt)
                            val page = PDPage(PDRectangle(pageW, pageH))
                            doc.addPage(page)
                            val pdImage = JPEGFactory.createFromImage(doc, bmp, 0.90f)
                            PDPageContentStream(doc, page).use { cs ->
                                cs.drawImage(pdImage, 0f, 0f, pageW, pageH)
                            }
                            addedPages++
                        } finally {
                            if (!bmp.isRecycled) bmp.recycle()
                        }
                    }
                    onProgress?.invoke((idx + 1f) / total)
                }
                if (addedPages == 0) return@withContext false
                doc.save(outputFile)
            }
            outputFile.exists() && outputFile.length() > 0L
        } catch (_: Throwable) {
            System.gc()
            false
        }
    }

    /**
     * Converts a standalone opened image (JPG/PNG/WEBP) into a 1-page working PDF canvas
     * matching its exact natural aspect ratio without cropping or losing quality.
     */
    suspend fun createPdfFromSingleImageUri(
        context: Context,
        uri: Uri,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        val bmp = decodeBitmapWithExif(context, uri, maxDimPx = 2400) ?: return@withContext false
        try {
            PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                val maxSide = 1200f
                val w = bmp.width.coerceAtLeast(1).toFloat()
                val h = bmp.height.coerceAtLeast(1).toFloat()
                val scale = if (max(w, h) > maxSide) maxSide / max(w, h) else 1f
                val pageW = (w * scale).coerceAtLeast(100f)
                val pageH = (h * scale).coerceAtLeast(100f)
                val page = PDPage(PDRectangle(pageW, pageH))
                doc.addPage(page)
                val pdImage = try {
                    LosslessFactory.createFromImage(doc, bmp)
                } catch (_: OutOfMemoryError) {
                    JPEGFactory.createFromImage(doc, bmp, 0.92f)
                }
                PDPageContentStream(doc, page).use { cs ->
                    cs.drawImage(pdImage, 0f, 0f, pageW, pageH)
                }
                doc.save(outputFile)
            }
            outputFile.exists() && outputFile.length() > 0L
        } catch (_: Throwable) {
            false
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    suspend fun extractEmbeddedMetadata(file: File): EmbeddedMetadataPayload = withContext(Dispatchers.IO) {
        if (!fileContainsAsciiToken(file, META_KEY)) return@withContext EmbeddedMetadataPayload()
        runCatching {
            loadPdfDocument(file).use { doc ->
                val raw = doc.documentInformation?.getCustomMetadataValue(META_KEY)
                if (!raw.isNullOrBlank()) {
                    return@runCatching json.decodeFromString<EmbeddedMetadataPayload>(raw)
                }
                EmbeddedMetadataPayload()
            }
        }.getOrDefault(EmbeddedMetadataPayload())
    }

    suspend fun extractEmbeddedAnnotations(file: File): List<PageAnnotation> =
        extractEmbeddedMetadata(file).annotations

    suspend fun extractToc(file: File): List<PdfTocEntry> = withContext(Dispatchers.IO) {
        runCatching {
            loadPdfDocument(file).use { doc ->
                val outline = doc.documentCatalog?.documentOutline ?: return@runCatching emptyList()
                val result = mutableListOf<PdfTocEntry>()
                fun walk(item: PDOutlineItem?, level: Int) {
                    var cur = item
                    while (cur != null) {
                        val dest = runCatching {
                            val d = cur.destination ?: (cur.action as? PDActionGoTo)?.destination
                            (d as? PDPageDestination)?.retrievePageNumber()
                        }.getOrNull() ?: 0
                        result.add(PdfTocEntry(cur.title ?: "Section", dest.coerceAtLeast(0), level))
                        walk(cur.firstChild, level + 1)
                        cur = cur.nextSibling
                    }
                }
                walk(outline.firstChild, 0)
                result
            }
        }.getOrDefault(emptyList())
    }

    suspend fun extractTextPerPage(file: File): Map<Int, String> = withContext(Dispatchers.IO) {
        try {
            loadPdfDocument(file).use { doc ->
                val stripper = PDFTextStripper()
                val map = mutableMapOf<Int, String>()
                for (p in 1..doc.numberOfPages) {
                    stripper.startPage = p
                    stripper.endPage = p
                    map[p - 1] = stripper.getText(doc) ?: ""
                    if ((p and 7) == 0) yield()
                }
                map
            }
        } catch (_: OutOfMemoryError) {
            System.gc()
            emptyMap()
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    suspend fun extractTextSpans(file: File): Map<Int, List<PdfTextSpan>> = withContext(Dispatchers.IO) {
        try {
            loadPdfDocument(file).use { doc ->
                val result = mutableMapOf<Int, List<PdfTextSpan>>()
                var activePageIdx = 0
                var activeSpans = mutableListOf<PdfTextSpan>()
                val stripper = object : PDFTextStripper() {
                    override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                        if (text.isNullOrBlank() || textPositions.isNullOrEmpty()) return
                        var wordBuf = StringBuilder()
                        var minX = Float.MAX_VALUE
                        var maxX = -Float.MAX_VALUE
                        var minY = Float.MAX_VALUE
                        var maxY = -Float.MAX_VALUE
                        var pageW = 1f
                        var pageH = 1f

                        fun flushWord() {
                            val wText = wordBuf.toString().trim()
                            if (wText.isNotEmpty() && maxX > minX && maxY > minY && pageW > 0f && pageH > 0f) {
                                activeSpans.add(
                                    PdfTextSpan(
                                        text = wText,
                                        pageIndex = activePageIdx,
                                        left = (minX / pageW).coerceIn(0f, 1f),
                                        top = (minY / pageH).coerceIn(0f, 1f),
                                        right = (maxX / pageW).coerceIn(0f, 1f),
                                        bottom = (maxY / pageH).coerceIn(0f, 1f)
                                    )
                                )
                            }
                            wordBuf = StringBuilder()
                            minX = Float.MAX_VALUE
                            maxX = -Float.MAX_VALUE
                            minY = Float.MAX_VALUE
                            maxY = -Float.MAX_VALUE
                        }

                        for (tp in textPositions) {
                            val u = tp.unicode ?: ""
                            if (u.isBlank()) {
                                flushWord()
                                continue
                            }
                            pageW = tp.pageWidth.coerceAtLeast(1f)
                            pageH = tp.pageHeight.coerceAtLeast(1f)
                            val x0 = tp.xDirAdj
                            val x1 = tp.xDirAdj + tp.widthDirAdj
                            val glyphH = tp.heightDir.coerceAtLeast(6f)
                            val y0 = (tp.yDirAdj - glyphH * 1.05f).coerceAtLeast(0f)
                            val y1 = (tp.yDirAdj + glyphH * 0.25f).coerceAtMost(pageH)
                            if (x0 < minX) minX = x0
                            if (x1 > maxX) maxX = x1
                            if (y0 < minY) minY = y0
                            if (y1 > maxY) maxY = y1
                            wordBuf.append(u)
                        }
                        flushWord()
                    }
                }
                for (p in 1..doc.numberOfPages) {
                    activePageIdx = p - 1
                    activeSpans = mutableListOf()
                    stripper.startPage = p
                    stripper.endPage = p
                    stripper.getText(doc)
                    if (activeSpans.isNotEmpty()) {
                        result[activePageIdx] = activeSpans
                    }
                    if ((p and 7) == 0) yield()
                }
                result
            }
        } catch (_: OutOfMemoryError) {
            System.gc()
            emptyMap()
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    /**
     * Extracts plain page text and word bounding spans in a single PDDocument pass,
     * halving PDFBox parse overhead and avoiding redundant memory pressure on large PDFs.
     */
    suspend fun extractTextAndSpans(file: File): Pair<Map<Int, String>, Map<Int, List<PdfTextSpan>>> =
        withContext(Dispatchers.IO) {
            try {
                loadPdfDocument(file).use { doc ->
                    val textMap = mutableMapOf<Int, String>()
                    val spanMap = mutableMapOf<Int, List<PdfTextSpan>>()
                    var activePageIdx = 0
                    var activeSpans = mutableListOf<PdfTextSpan>()
                    val stripper = object : PDFTextStripper() {
                        override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                            super.writeString(text, textPositions)
                            if (text.isNullOrBlank() || textPositions.isNullOrEmpty()) return
                            var wordBuf = StringBuilder()
                            var minX = Float.MAX_VALUE
                            var maxX = -Float.MAX_VALUE
                            var minY = Float.MAX_VALUE
                            var maxY = -Float.MAX_VALUE
                            var pageW = 1f
                            var pageH = 1f

                            fun flushWord() {
                                val wText = wordBuf.toString().trim()
                                if (wText.isNotEmpty() && maxX > minX && maxY > minY && pageW > 0f && pageH > 0f) {
                                    activeSpans.add(
                                        PdfTextSpan(
                                            text = wText,
                                            pageIndex = activePageIdx,
                                            left = (minX / pageW).coerceIn(0f, 1f),
                                            top = (minY / pageH).coerceIn(0f, 1f),
                                            right = (maxX / pageW).coerceIn(0f, 1f),
                                            bottom = (maxY / pageH).coerceIn(0f, 1f)
                                        )
                                    )
                                }
                                wordBuf = StringBuilder()
                                minX = Float.MAX_VALUE
                                maxX = -Float.MAX_VALUE
                                minY = Float.MAX_VALUE
                                maxY = -Float.MAX_VALUE
                            }

                            for (tp in textPositions) {
                                val u = tp.unicode ?: ""
                                if (u.isBlank()) {
                                    flushWord()
                                    continue
                                }
                                pageW = tp.pageWidth.coerceAtLeast(1f)
                                pageH = tp.pageHeight.coerceAtLeast(1f)
                                val x0 = tp.xDirAdj
                                val x1 = tp.xDirAdj + tp.widthDirAdj
                                val glyphH = tp.heightDir.coerceAtLeast(6f)
                                val y0 = (tp.yDirAdj - glyphH * 1.05f).coerceAtLeast(0f)
                                val y1 = (tp.yDirAdj + glyphH * 0.25f).coerceAtMost(pageH)
                                if (x0 < minX) minX = x0
                                if (x1 > maxX) maxX = x1
                                if (y0 < minY) minY = y0
                                if (y1 > maxY) maxY = y1
                                wordBuf.append(u)
                            }
                            flushWord()
                        }
                    }
                    for (p in 1..doc.numberOfPages) {
                        activePageIdx = p - 1
                        activeSpans = mutableListOf()
                        stripper.startPage = p
                        stripper.endPage = p
                        textMap[activePageIdx] = stripper.getText(doc) ?: ""
                        if (activeSpans.isNotEmpty()) {
                            spanMap[activePageIdx] = activeSpans
                        }
                        if ((p and 7) == 0) yield()
                    }
                    textMap to spanMap
                }
            } catch (_: OutOfMemoryError) {
                System.gc()
                emptyMap<Int, String>() to emptyMap()
            } catch (_: Throwable) {
                emptyMap<Int, String>() to emptyMap()
            }
        }

    suspend fun readFormFields(file: File): List<PdfFormField> = withContext(Dispatchers.IO) {
        runCatching {
            loadPdfDocument(file).use { doc ->
                val form = doc.documentCatalog?.acroForm ?: return@runCatching emptyList()
                val out = mutableListOf<PdfFormField>()
                for (field in form.fields) {
                    for (widget in field.widgets) {
                        val page = widget.page ?: if (doc.pages.count == 1) doc.pages.get(0) else continue
                        val pageIdx = doc.pages.indexOf(page).takeIf { it >= 0 } ?: continue
                        val rect = widget.rectangle ?: continue
                        val pw = page.mediaBox.width.coerceAtLeast(1f)
                        val ph = page.mediaBox.height.coerceAtLeast(1f)
                        val left = (rect.lowerLeftX / pw).coerceIn(0f, 1f)
                        val right = (rect.upperRightX / pw).coerceIn(0f, 1f)
                        val top = (1f - rect.upperRightY / ph).coerceIn(0f, 1f)
                        val bottom = (1f - rect.lowerLeftY / ph).coerceIn(0f, 1f)
                        when (field) {
                            is PDTextField -> out.add(
                                PdfFormField(field.fullyQualifiedName, "TEXT", pageIdx, left, top, right, bottom, value = field.value ?: "")
                            )
                            is PDCheckBox -> out.add(
                                PdfFormField(field.fullyQualifiedName, "CHECKBOX", pageIdx, left, top, right, bottom, isChecked = field.isChecked)
                            )
                            is PDRadioButton -> out.add(
                                PdfFormField(field.fullyQualifiedName, "RADIO", pageIdx, left, top, right, bottom, value = field.value ?: "", options = field.onValues.toList())
                            )
                            is PDChoice -> out.add(
                                PdfFormField(field.fullyQualifiedName, "CHOICE", pageIdx, left, top, right, bottom, value = field.value?.firstOrNull() ?: "", options = field.options.orEmpty().toList())
                            )
                        }
                    }
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveFormFields(file: File, updates: List<PdfFormField>): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("form_", ".pdf", file.parentFile)
            loadPdfDocument(file).use { doc ->
                val form = doc.documentCatalog?.acroForm
                if (form != null) {
                    updates.forEach { u ->
                        val f = form.getField(u.fieldName)
                        when (f) {
                            is PDTextField -> f.value = u.value
                            is PDCheckBox -> if (u.isChecked) f.check() else f.unCheck()
                            is PDRadioButton -> if (u.value.isNotBlank()) f.value = u.value
                            is PDChoice -> if (u.value.isNotBlank()) f.setValue(u.value)
                        }
                    }
                }
                doc.save(temp)
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    fun resolveRealPath(context: Context, uri: Uri): String? =
        RealPathResolver.resolveRealPath(context, uri)

    private fun writeFileToContentUri(context: Context, uri: Uri, srcFile: File): Boolean {
        if (!srcFile.exists() || srcFile.length() <= 0L) return false
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val target = uri.path?.let { File(it) } ?: return false
            return runCatching {
                srcFile.copyTo(target, overwrite = true)
                target.exists() && target.length() == srcFile.length()
            }.getOrDefault(false)
        }
        val wtSuccess = runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                FileInputStream(srcFile).use { input -> input.copyTo(out) }
                out.flush()
                true
            } ?: false
        }.getOrDefault(false)
        if (wtSuccess) return true

        // Some SAF/document providers do not accept "wt" mode string directly; fall back to truncated "rwt" PFD if permitted.
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "rwt")?.use { pfd ->
                FileOutputStream(pfd.fileDescriptor).use { fos ->
                    runCatching { fos.channel.truncate(0) }
                    FileInputStream(srcFile).use { input -> input.copyTo(fos) }
                    fos.flush()
                    runCatching { pfd.fileDescriptor.sync() }
                }
                true
            } ?: false
        }.getOrDefault(false)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(file: File): String {
        if (!file.exists() || !file.isFile) return ""
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun hasManageAllFilesPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)

    /**
     * Checks whether a content/file URI is likely writable WITHOUT truncating or mutating its contents.
     */
    fun canWriteToUri(context: Context, uri: Uri): Boolean {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val f = uri.path?.let { File(it) } ?: return false
            return f.canWrite() || (f.parentFile?.canWrite() == true)
        }
        // Check DocumentsContract flags when available
        runCatching {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                context.contentResolver.query(
                    uri,
                    arrayOf(DocumentsContract.Document.COLUMN_FLAGS),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_FLAGS)
                        if (idx >= 0 && !cursor.isNull(idx)) {
                            val flags = cursor.getInt(idx)
                            if ((flags and DocumentsContract.Document.FLAG_SUPPORTS_WRITE) != 0) {
                                return true
                            }
                            return false
                        }
                    }
                }
            }
        }
        // Check persisted/granted write URI permission
        val persistedWrite = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
        if (persistedWrite) return true
        val uidWrite = context.checkCallingOrSelfUriPermission(
            uri,
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (uidWrite) return true
        // Last non-destructive check: resolved filesystem path writeability
        val resolved = resolveRealPath(context, uri)
        if (!resolved.isNullOrBlank()) {
            val f = File(resolved)
            return f.canWrite() || (f.parentFile?.canWrite() == true)
        }
        return false
    }

    /**
     * Searches all persisted writable SAF directory trees for a writable DocumentFile matching
     * the target filename or resolved storage path (enabling in-place overwrite even after Open-With).
     */
    fun findWritableTreeDocumentUri(
        context: Context,
        displayNameHint: String,
        resolvedPathHint: String? = null
    ): Uri? {
        val targetName = displayNameHint.trim()
        if (targetName.isBlank()) return null
        val rootExt = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
        val relPathSegments = resolvedPathHint
            ?.removePrefix(rootExt)
            ?.trim('/')
            ?.split('/')
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val treePerms = runCatching {
            context.contentResolver.persistedUriPermissions.filter {
                it.isWritePermission && DocumentsContract.isTreeUri(it.uri)
            }
        }.getOrDefault(emptyList())

        for (perm in treePerms) {
            val treeRoot = runCatching { DocumentFile.fromTreeUri(context, perm.uri) }.getOrNull() ?: continue
            if (!treeRoot.exists() || !treeRoot.isDirectory) continue

            // 1. Try resolving exact subpath relative to the granted tree folder
            if (relPathSegments.isNotEmpty()) {
                for (startIdx in relPathSegments.indices) {
                    var cur: DocumentFile? = treeRoot
                    for (segIdx in startIdx until relPathSegments.size) {
                        cur = cur?.findFile(relPathSegments[segIdx])
                        if (cur == null) break
                    }
                    if (cur != null && cur.isFile && cur.canWrite()) {
                        return cur.uri
                    }
                }
            }

            // 2. Shallow BFS matching parent directory hint when provided, or direct child match
            val parentHint = relPathSegments.dropLast(1).lastOrNull()
            treeRoot.findFile(targetName)?.takeIf {
                it.isFile && it.canWrite() && (parentHint == null || treeRoot.name.equals(parentHint, ignoreCase = true))
            }?.let { return it.uri }

            val queue = ArrayDeque<Pair<DocumentFile, Int>>()
            queue.add(treeRoot to 0)
            var visited = 0
            var fallbackCandidate: Uri? = null
            while (queue.isNotEmpty() && visited < 120) {
                val (dir, depth) = queue.removeFirst()
                if (depth >= 3) continue
                val children = runCatching { dir.listFiles() }.getOrNull() ?: continue
                for (child in children) {
                    visited++
                    if (child.isFile && child.name.equals(targetName, ignoreCase = true) && child.canWrite()) {
                        if (parentHint == null || dir.name.equals(parentHint, ignoreCase = true)) {
                            return child.uri
                        }
                        if (fallbackCandidate == null) {
                            fallbackCandidate = child.uri
                        }
                    }
                    if (child.isDirectory && depth + 1 < 3) {
                        queue.add(child to depth + 1)
                    }
                }
            }
            if (fallbackCandidate != null && parentHint == null) {
                return fallbackCandidate
            }
        }
        return null
    }

    /**
     * Removes any `/NotePDF BDC ... EMC` marked-content blocks previously emitted by SLATE from a page,
     * leaving the underlying PDF text, images, and vector graphics completely intact.
     */
    fun stripNotePdfMarkedContentFromPage(doc: PDDocument, page: PDPage): Boolean {
        return runCatching {
            val parser = PDFStreamParser(page)
            parser.parse()
            val tokens = parser.tokens
            if (tokens.isNullOrEmpty()) return@runCatching false

            val outTokens = ArrayList<Any>(tokens.size)
            var i = 0
            var skipDepth = 0
            var stripped = false
            while (i < tokens.size) {
                val t = tokens[i]
                if (skipDepth == 0 && t is COSName && t.name == "NotePDF" &&
                    i + 1 < tokens.size &&
                    ((tokens[i + 1] as? Operator)?.name == "BDC" || (tokens[i + 1] as? Operator)?.name == "BMC")
                ) {
                    skipDepth = 1
                    stripped = true
                    i += 2
                    continue
                }
                if (skipDepth > 0) {
                    if (t is Operator) {
                        if (t.name == "BDC" || t.name == "BMC") skipDepth++
                        else if (t.name == "EMC") skipDepth--
                    }
                    i++
                    continue
                }
                outTokens.add(t)
                i++
            }
            if (!stripped) return@runCatching false

            val newStream = PDStream(doc)
            newStream.createOutputStream(COSName.FLATE_DECODE).use { os ->
                ContentStreamWriter(os).writeTokens(outTokens)
            }
            page.setContents(newStream)
            true
        }.getOrDefault(false)
    }

    /**
     * Writes an un-annotated base PDF into [destFile] by stripping SLATE's `/NotePDF BDC ... EMC` streams
     * so on-screen canvas rendering never double-layers highlights or shows stale baked strokes.
     */
    suspend fun createCleanRenderFile(sourceFile: File, destFile: File): Boolean = withContext(Dispatchers.IO) {
        if (!fileContainsAsciiToken(sourceFile, "/NotePDF")) return@withContext false
        try {
            val temp = File(destFile.parentFile ?: sourceFile.parentFile, "clean_${UUID.randomUUID()}.pdf")
            var anyStripped = false
            loadPdfDocument(sourceFile).use { doc ->
                for (i in 0 until doc.numberOfPages) {
                    if (stripNotePdfMarkedContentFromPage(doc, doc.getPage(i))) {
                        anyStripped = true
                    }
                }
                if (!anyStripped) {
                    return@withContext false
                }
                doc.save(temp)
            }
            temp.copyTo(destFile, overwrite = true)
            temp.delete()
            destFile.exists() && destFile.length() > 0L
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Collision resolution: Hello.pdf -> Hello (1).pdf, Hello (2).pdf, etc.
     */
    fun resolveNonCollidingName(desiredName: String, existingNames: Set<String>): String {
        val clean = desiredName.trim().ifBlank { "Document.pdf" }
        val normalizedExisting = existingNames.map { it.lowercase(Locale.US) }.toSet()
        if (clean.lowercase(Locale.US) !in normalizedExisting) return clean
        val dot = clean.lastIndexOf('.')
        val stem = if (dot > 0) clean.substring(0, dot) else clean
        val ext = if (dot > 0) clean.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "$stem ($index)$ext"
            if (candidate.lowercase(Locale.US) !in normalizedExisting) return candidate
            index++
        }
    }

    /**
     * Multi-device conflict naming rule:
     * Hello.pdf -> Hello (কনফ্লিষ্ট – ডিভাইসের নাম – তারিখ).pdf
     */
    fun buildConflictName(
        originalName: String,
        deviceName: String,
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val clean = originalName.trim().ifBlank { "Document.pdf" }
        val dot = clean.lastIndexOf('.')
        val stem = if (dot > 0) clean.substring(0, dot) else clean
        val ext = if (dot > 0) clean.substring(dot) else ".pdf"
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestampMs))
        val safeDev = deviceName.trim().ifBlank { "Device" }.replace(Regex("[/\\\\:*?\"<>|]"), "_")
        return "$stem (কনফ্লিষ্ট – $safeDev – $dateStr)$ext"
    }

    fun extractSelectableTextSummary(file: File): String {
        return runCatching {
            loadPdfDocument(file).use { doc ->
                val stripper = PDFTextStripper().apply {
                    startPage = 1
                    endPage = min(doc.numberOfPages, 5)
                }
                stripper.getText(doc).trim()
            }
        }.getOrDefault("")
    }

    fun verifyTextLayerPreserved(beforeText: String, afterFile: File): Boolean {
        if (beforeText.isBlank()) return true
        val afterText = extractSelectableTextSummary(afterFile)
        if (afterText.isBlank()) return false
        val probe = beforeText.replace(Regex("\\s+"), " ").trim().take(24)
        val afterNorm = afterText.replace(Regex("\\s+"), " ").trim()
        return afterNorm.contains(probe) || afterNorm.length >= (beforeText.length * 0.5f).toInt()
    }

    fun pruneBackupsMax3(backupsDir: File, safeName: String) {
        if (!backupsDir.exists()) return
        val matching = backupsDir.listFiles { f ->
            f.isFile && f.name.startsWith("backup_") && f.name.endsWith("_$safeName")
        }?.sortedByDescending { it.lastModified() } ?: return
        if (matching.size > 3) {
            matching.drop(3).forEach { runCatching { it.delete() } }
        }
    }

    fun computeSourceKey(
        uri: Uri,
        resolvedPath: String?,
        displayName: String,
        sizeBytes: Long
    ): String {
        if (!resolvedPath.isNullOrBlank()) return "path:${resolvedPath.trim()}"
        val uriStr = uri.toString()
        if (uriStr.isNotBlank()) return "uri:$uriStr"
        return "meta:${displayName.trim()}|$sizeBytes"
    }

    /**
     * Crash-Proof Safe Save Protocol (Android 11+ Scoped Storage & SAF compliant):
     * 1. Build full annotated PDF to temp file in cacheDir (preserving page count, vector quality & text layer).
     * 2. Verify temp file length > 0, PDF opens cleanly with expected pageCount, and compute SHA-256.
     * 3. Capture rolling backup (max 3 kept per doc) of internal working file.
     * 4. Atomically update internal working copy + write directly to original URI via ContentResolver.openOutputStream(uri, "wt").
     * 5. Never silently save to a separate fallback folder or request MANAGE_EXTERNAL_STORAGE;
     *    if original URI cannot be written, return SaveResult.NeedsSaveAsFallback so the user gets Save as copy (ACTION_CREATE_DOCUMENT).
     */
    suspend fun saveAnnotatedPdfSafely(
        context: Context,
        sourceFile: File,
        annotations: List<PageAnnotation>,
        saveMode: SaveMode,
        originUriString: String?,
        resolvedPathHint: String? = null,
        keepBackup: Boolean,
        backupsDir: File,
        docName: String,
        isExternalOpenWith: Boolean = false,
        skipUriWriteBack: Boolean = false,
        pageBackgrounds: Map<Int, PageBackgroundSpec> = emptyMap(),
        safDocumentUriString: String? = null,
        pageLayout: PageLayoutConfig? = null,
        preferIncremental: Boolean = false,
        expectedDiskLastModified: Long? = null,
        forceOverwriteOnConflict: Boolean = false,
        onProgress: ((Int) -> Unit)? = null
    ): SaveResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val tempFile = File(context.cacheDir, "temp_save_${UUID.randomUUID()}.pdf")
        var createdBackup: File? = null
        val safeName = docName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        try {
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                return@withContext SaveResult.Error("Source file missing or empty")
            }

            if (!skipUriWriteBack && !forceOverwriteOnConflict && expectedDiskLastModified != null && expectedDiskLastModified > 0L) {
                val diskMod = queryDiskLastModified(
                    context = context,
                    resolvedPathHint = resolvedPathHint,
                    originUriString = originUriString,
                    safDocumentUriString = safDocumentUriString
                )
                if (diskMod != null && diskMod > expectedDiskLastModified + 1500L) {
                    val label = resolvedPathHint?.takeIf { it.isNotBlank() }
                        ?: originUriString?.takeIf { it.isNotBlank() }
                        ?: safDocumentUriString.orEmpty()
                    return@withContext SaveResult.ConflictDetected(label, diskMod)
                }
            }

            onProgress?.invoke(10)
            // Capture baseline selectable text & page count before mutation
            val beforeText = extractSelectableTextSummary(sourceFile)
            var expectedPageCount = 1
            var usedIncrementalSave = false

            // Step 1: Write PDF with annotations + non-destructive page backgrounds to temp file in cacheDir
            loadPdfDocument(sourceFile).use { doc ->
                expectedPageCount = doc.numberOfPages
                val priorLayout = pageLayout ?: runCatching {
                    val raw = doc.documentInformation?.getCustomMetadataValue(META_KEY)
                    if (!raw.isNullOrBlank()) json.decodeFromString<EmbeddedMetadataPayload>(raw).pageLayout else null
                }.getOrNull()
                val dirtyPages = mutableListOf<PDPage>()
                for (pageIndex in 0 until doc.numberOfPages) {
                    val pct = 15 + ((pageIndex + 1) * 45) / doc.numberOfPages.coerceAtLeast(1)
                    onProgress?.invoke(pct)
                    val page = doc.getPage(pageIndex)
                    val pageAnns = annotations.filter { it.pageIndex == pageIndex }
                    val bgSpec = pageBackgrounds[pageIndex]

                    if (saveMode == SaveMode.EDITABLE) {
                        val hadNotePdf = page.annotations.any { it.annotationName?.startsWith("notepdf_") == true } ||
                            stripNotePdfMarkedContentFromPage(doc, page)
                        val existing = page.annotations.filterNot {
                            it.annotationName?.startsWith("notepdf_") == true
                        }.toMutableList()
                        page.annotations = existing
                        if (pageAnns.isNotEmpty()) {
                            embedStandardAnnotationsAndAppearances(context, doc, page, pageAnns)
                        }
                        if (hadNotePdf || pageAnns.isNotEmpty()) {
                            dirtyPages.add(page)
                        }
                    } else {
                        stripNotePdfMarkedContentFromPage(doc, page)
                        if (bgSpec != null && bgSpec.kind != PageBackgroundKind.NONE) {
                            flattenBackgroundSpecOntoPage(context, doc, page, bgSpec)
                        }
                        if (pageAnns.isNotEmpty()) {
                            flattenAnnotationsOntoPage(context, doc, page, pageAnns)
                        }
                    }
                }

                val info = doc.documentInformation
                if (saveMode == SaveMode.EDITABLE) {
                    info.setCustomMetadataValue(
                        META_KEY,
                        json.encodeToString(EmbeddedMetadataPayload(2, annotations, pageBackgrounds, priorLayout))
                    )
                } else {
                    if (priorLayout != null) {
                        info.setCustomMetadataValue(
                            META_KEY,
                            json.encodeToString(EmbeddedMetadataPayload(2, emptyList(), emptyMap(), priorLayout))
                        )
                    } else {
                        info.setCustomMetadataValue(META_KEY, "")
                    }
                }
                doc.documentInformation = info

                if (preferIncremental && saveMode == SaveMode.EDITABLE && !doc.isEncrypted) {
                    usedIncrementalSave = runCatching {
                        markPdfObjectsDirtyForIncrementalSave(doc, dirtyPages)
                        FileOutputStream(tempFile).use { fos ->
                            doc.saveIncremental(fos)
                            fos.flush()
                        }
                        tempFile.exists() && tempFile.length() > 0L
                    }.getOrDefault(false)
                }
                if (!usedIncrementalSave) {
                    if (tempFile.exists()) tempFile.delete()
                    doc.save(tempFile)
                }
            }
            onProgress?.invoke(72)

            // Step 2: Verify cached temp PDF BEFORE touching original! (size > 0, opens cleanly, page count intact)
            var verifiedPageCount = runCatching {
                loadPdfDocument(tempFile).use { it.numberOfPages }
            }.getOrDefault(0)
            if (usedIncrementalSave && (!tempFile.exists() || tempFile.length() <= 0L || verifiedPageCount != expectedPageCount)) {
                // Automatic safe fallback to full save if incremental verification failed
                usedIncrementalSave = false
                if (tempFile.exists()) tempFile.delete()
                loadPdfDocument(sourceFile).use { doc ->
                    val priorLayout = pageLayout ?: runCatching {
                        val raw = doc.documentInformation?.getCustomMetadataValue(META_KEY)
                        if (!raw.isNullOrBlank()) json.decodeFromString<EmbeddedMetadataPayload>(raw).pageLayout else null
                    }.getOrNull()
                    for (pageIndex in 0 until doc.numberOfPages) {
                        val page = doc.getPage(pageIndex)
                        val pageAnns = annotations.filter { it.pageIndex == pageIndex }
                        stripNotePdfMarkedContentFromPage(doc, page)
                        val existing = page.annotations.filterNot {
                            it.annotationName?.startsWith("notepdf_") == true
                        }.toMutableList()
                        page.annotations = existing
                        if (pageAnns.isNotEmpty()) {
                            embedStandardAnnotationsAndAppearances(context, doc, page, pageAnns)
                        }
                    }
                    val info = doc.documentInformation
                    info.setCustomMetadataValue(
                        META_KEY,
                        json.encodeToString(EmbeddedMetadataPayload(2, annotations, pageBackgrounds, priorLayout))
                    )
                    doc.documentInformation = info
                    doc.save(tempFile)
                }
                verifiedPageCount = runCatching {
                    loadPdfDocument(tempFile).use { it.numberOfPages }
                }.getOrDefault(0)
            }
            if (!tempFile.exists() || tempFile.length() <= 0L || verifiedPageCount <= 0 || verifiedPageCount != expectedPageCount) {
                tempFile.delete()
                return@withContext SaveResult.Error("Cached PDF verification failed before writing original.")
            }
            val tempHash = sha256Hex(tempFile)

            // Step 3: Keep rolling backup of last good internal file
            if (keepBackup && sourceFile.exists()) {
                backupsDir.mkdirs()
                val backupFile = File(backupsDir, "backup_${System.currentTimeMillis()}_$safeName")
                sourceFile.copyTo(backupFile, overwrite = true)
                createdBackup = backupFile
                pruneBackupsMax3(backupsDir, safeName)
            }

            // Step 4: If writing back to original SAF/Open-With URI or resolved real filesystem path
            if (!skipUriWriteBack && (!originUriString.isNullOrBlank() || !safDocumentUriString.isNullOrBlank() || !resolvedPathHint.isNullOrBlank())) {
                val directUri = originUriString?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                var resolvedTargetUri: Uri? = directUri
                var streamSuccess = false

                val effectivePathHint = resolvedPathHint?.takeIf { it.isNotBlank() }
                    ?: directUri?.let { resolveRealPath(context, it) }
                val hasAllFilesAccess = hasManageAllFilesPermission()
                // Prefer direct java.io.File write when MANAGE_EXTERNAL_STORAGE is granted & real path exists
                if (!effectivePathHint.isNullOrBlank()) {
                    val directFile = File(effectivePathHint)
                    if (directFile.exists() && (hasAllFilesAccess || directFile.canWrite())) {
                        streamSuccess = runCatching {
                            tempFile.copyTo(directFile, overwrite = true)
                            directFile.length() == tempFile.length()
                        }.getOrDefault(false)
                    }
                }

                if (!streamSuccess && directUri != null) {
                    streamSuccess = writeFileToContentUri(context, directUri, tempFile)
                }

                if (!streamSuccess && !safDocumentUriString.isNullOrBlank()) {
                    val safUri = Uri.parse(safDocumentUriString)
                    if (writeFileToContentUri(context, safUri, tempFile)) {
                        streamSuccess = true
                        resolvedTargetUri = safUri
                    }
                }

                if (!streamSuccess) {
                    val treeMatchUri = findWritableTreeDocumentUri(context, docName, resolvedPathHint)
                    if (treeMatchUri != null && writeFileToContentUri(context, treeMatchUri, tempFile)) {
                        streamSuccess = true
                        resolvedTargetUri = treeMatchUri
                    }
                }

                if (!streamSuccess) {
                    // Original file was NOT modified (permission denied or virtual/cloud read-only stream).
                    // Update internal working copy so work isn't lost, and return NeedsSaveAsFallback for user grant / Save as copy.
                    tempFile.copyTo(sourceFile, overwrite = true)
                    tempFile.delete()
                    return@withContext SaveResult.NeedsSaveAsFallback(
                        originUri = originUriString,
                        reason = if (isExternalOpenWith) {
                            "Limited Mode: External Open-With URI does not grant direct write access."
                        } else {
                            "Missing write permission for original URI."
                        },
                        isExternalOpenWith = isExternalOpenWith
                    )
                }

                // Commit internal working copy & verify hashes
                tempFile.copyTo(sourceFile, overwrite = true)
                val writtenHash = sha256Hex(sourceFile)
                val textOk = verifyTextLayerPreserved(beforeText, sourceFile)
                val newDiskMod = queryDiskLastModified(
                    context = context,
                    resolvedPathHint = effectivePathHint,
                    originUriString = originUriString,
                    safDocumentUriString = safDocumentUriString
                )
                tempFile.delete()
                return@withContext SaveResult.Success(
                    replacedOriginalUri = true,
                    fileSize = sourceFile.length(),
                    savedPath = effectivePathHint ?: resolvedTargetUri?.toString() ?: originUriString,
                    savedHash = writtenHash,
                    textLayerIntact = textOk,
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                    isIncremental = usedIncrementalSave,
                    newDiskLastModified = newDiskMod
                )
            }

            // Step 5: Internal workspace file (and/or linked SAF Workspace Tree file)
            tempFile.copyTo(sourceFile, overwrite = true)
            val writtenHash = sha256Hex(sourceFile)
            if (writtenHash != tempHash || sourceFile.length() != tempFile.length()) {
                createdBackup?.takeIf { it.exists() }?.copyTo(sourceFile, overwrite = true)
                tempFile.delete()
                return@withContext SaveResult.Error("SHA-256 verification failed; original restored from backup.")
            }
            val textOk = verifyTextLayerPreserved(beforeText, sourceFile)

            var safMirrored = false
            if (!skipUriWriteBack && !safDocumentUriString.isNullOrBlank()) {
                val safUri = Uri.parse(safDocumentUriString)
                safMirrored = writeFileToContentUri(context, safUri, tempFile)
            }

            val newDiskMod = if (safMirrored) {
                queryDiskLastModified(context, resolvedPathHint, originUriString, safDocumentUriString)
            } else null

            tempFile.delete()
            onProgress?.invoke(96)
            SaveResult.Success(
                replacedOriginalUri = safMirrored,
                fileSize = sourceFile.length(),
                savedHash = writtenHash,
                textLayerIntact = textOk,
                durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                isIncremental = usedIncrementalSave,
                newDiskLastModified = newDiskMod
            )
        } catch (e: Exception) {
            runCatching {
                createdBackup?.takeIf { it.exists() }?.copyTo(sourceFile, overwrite = true)
            }
            tempFile.delete()
            SaveResult.Error(e.localizedMessage ?: "Unknown save error")
        }
    }

    private fun markPdfObjectsDirtyForIncrementalSave(doc: PDDocument, dirtyPages: List<PDPage>) {
        doc.documentCatalog.cosObject.isNeedToBeUpdated = true
        doc.documentCatalog.pages.cosObject.isNeedToBeUpdated = true
        doc.documentInformation.cosObject.isNeedToBeUpdated = true
        doc.document.trailer.isNeedToBeUpdated = true
        dirtyPages.forEach { page ->
            page.cosObject.isNeedToBeUpdated = true
            page.resources?.cosObject?.isNeedToBeUpdated = true
            markCosTreeUpdated(page.cosObject.getItem(COSName.CONTENTS), depth = 0)
            markCosTreeUpdated(page.cosObject.getItem(COSName.ANNOTS), depth = 0)
        }
    }

    private fun markCosTreeUpdated(item: COSBase?, depth: Int) {
        if (item == null || depth > 4) return
        if (item is com.tom_roush.pdfbox.cos.COSUpdateInfo) {
            item.isNeedToBeUpdated = true
        }
        when (item) {
            is COSArray -> {
                for (i in 0 until item.size()) {
                    markCosTreeUpdated(item.getObject(i), depth + 1)
                }
            }
            is COSDictionary -> {
                for (entry in item.entrySet()) {
                    val v = entry.value
                    if (entry.key == COSName.AP || entry.key == COSName.N) {
                        markCosTreeUpdated(v, depth + 1)
                    } else if (v is com.tom_roush.pdfbox.cos.COSUpdateInfo) {
                        v.isNeedToBeUpdated = true
                    }
                }
            }
        }
    }

    fun queryDiskLastModified(
        context: Context,
        resolvedPathHint: String?,
        originUriString: String?,
        safDocumentUriString: String?
    ): Long? {
        if (!resolvedPathHint.isNullOrBlank()) {
            val f = File(resolvedPathHint)
            if (f.exists()) return f.lastModified().takeIf { it > 0L }
        }
        safDocumentUriString?.takeIf { it.isNotBlank() }?.let { raw ->
            val lm = runCatching {
                DocumentFile.fromSingleUri(context, Uri.parse(raw))?.lastModified()
            }.getOrNull()
            if (lm != null && lm > 0L) return lm
        }
        originUriString?.takeIf { it.isNotBlank() }?.let { raw ->
            val resolved = runCatching { resolveRealPath(context, Uri.parse(raw)) }.getOrNull()
            if (!resolved.isNullOrBlank()) {
                val f = File(resolved)
                if (f.exists()) return f.lastModified().takeIf { it > 0L }
            }
            val lm = runCatching {
                DocumentFile.fromSingleUri(context, Uri.parse(raw))?.lastModified()
            }.getOrNull()
            if (lm != null && lm > 0L) return lm
        }
        return null
    }

    /**
     * Format-Aware Save helper for DOCX / PPTX / Image sources:
     * Writes `<OriginalStem>.pdf` alongside the original file on disk WITHOUT modifying the source file.
     * Returns Pair(savedRealPath, savedContentUri) on success, or null if folder isn't directly writable.
     */
    suspend fun writeSiblingPdfToSameFolder(
        context: Context,
        resolvedPathHint: String?,
        originUriString: String?,
        targetPdfName: String,
        pdfSourceFile: File
    ): Pair<String?, String?>? = withContext(Dispatchers.IO) {
        if (!pdfSourceFile.exists()) return@withContext null
        val cleanName = if (targetPdfName.endsWith(".pdf", true)) targetPdfName else "$targetPdfName.pdf"
        val effectivePath = resolvedPathHint?.takeIf { it.isNotBlank() }
            ?: originUriString?.takeIf { it.isNotBlank() }?.let { runCatching { resolveRealPath(context, Uri.parse(it)) }.getOrNull() }
        if (!effectivePath.isNullOrBlank()) {
            val parentDir = File(effectivePath).parentFile
            if (parentDir != null && (parentDir.exists() || parentDir.mkdirs()) &&
                (parentDir.canWrite() || hasManageAllFilesPermission())
            ) {
                val outFile = File(parentDir, cleanName)
                val ok = runCatching {
                    pdfSourceFile.copyTo(outFile, overwrite = true)
                    outFile.exists() && outFile.length() == pdfSourceFile.length()
                }.getOrDefault(false)
                if (ok) return@withContext outFile.absolutePath to null
            }
        }
        // Try persisted SAF trees matching folder or file
        val allPerms = context.contentResolver.persistedUriPermissions.filter { it.isWritePermission }
        for (perm in allPerms) {
            val dir = runCatching { DocumentFile.fromTreeUri(context, perm.uri) }.getOrNull() ?: continue
            val existing = dir.findFile(cleanName)
            val targetDoc = existing ?: dir.createFile("application/pdf", cleanName.removeSuffix(".pdf")) ?: continue
            val ok = writeFileToContentUri(context, targetDoc.uri, pdfSourceFile)
            if (ok) return@withContext null to targetDoc.uri.toString()
        }
        null
    }

    /**
     * Crash-Proof Safe Save for annotated image files (PNG/JPEG/WEBP) opened from phone storage:
     * 1. Renders page 0 + annotations + background into a verified temp image in cacheDir.
     * 2. Verifies size > 0 and BitmapFactory.decodeFile succeeds.
     * 3. Overwrites original image URI directly via ContentResolver.openOutputStream(uri, "wt").
     */
    suspend fun saveAnnotatedImageSafely(
        context: Context,
        sourcePdfFile: File,
        renderCache: PdfRenderCache,
        annotations: List<PageAnnotation>,
        pageBackgrounds: Map<Int, PageBackgroundSpec>,
        mimeType: String,
        originUriString: String?,
        isExternalOpenWith: Boolean = false,
        docNameHint: String = "",
        resolvedPathHint: String? = null
    ): SaveResult = withContext(Dispatchers.IO) {
        if (originUriString.isNullOrBlank()) {
            return@withContext SaveResult.NeedsSaveAsFallback(null, "Missing original image URI", isExternalOpenWith)
        }
        val uri = Uri.parse(originUriString)
        val ext = when {
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
        val compressFormat = when (ext) {
            "png" -> Bitmap.CompressFormat.PNG
            "webp" -> Bitmap.CompressFormat.WEBP
            else -> Bitmap.CompressFormat.JPEG
        }
        val tempImg = File(context.cacheDir, "temp_save_img_${UUID.randomUUID()}.$ext")
        try {
            // Render original image page at high resolution (max 2400px) preserving aspect ratio
            val baseBmp = renderCache.renderPage(sourcePdfFile, 0, 2048, false)
                ?: return@withContext SaveResult.Error("Failed to render image canvas")
            val composite = Bitmap.createBitmap(baseBmp.width, baseBmp.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(composite)
            pageBackgrounds[0]?.takeIf { it.kind != PageBackgroundKind.NONE }?.let { bg ->
                drawBackgroundSpecOnCanvas(context, canvas, composite.width.toFloat(), composite.height.toFloat(), bg)
            }
            canvas.drawBitmap(baseBmp, 0f, 0f, null)
            drawAnnotationsOnAndroidCanvas(
                context = context,
                canvas = canvas,
                w = composite.width.toFloat(),
                h = composite.height.toFloat(),
                anns = annotations.filter { it.pageIndex == 0 }
            )
            FileOutputStream(tempImg).use { fos ->
                composite.compress(compressFormat, 95, fos)
                fos.flush()
            }
            composite.recycle()

            // Verify temp image in cache before touching original URI
            val decodedCheck = BitmapFactory.decodeFile(tempImg.absolutePath)
            val valid = tempImg.exists() && tempImg.length() > 0L &&
                decodedCheck != null && decodedCheck.width > 0 && decodedCheck.height > 0
            decodedCheck?.recycle()
            if (!valid) {
                tempImg.delete()
                return@withContext SaveResult.Error("Cached image verification failed.")
            }

            var resolvedTargetUri: Uri = uri
            var streamSuccess = writeFileToContentUri(context, uri, tempImg)
            if (!streamSuccess && docNameHint.isNotBlank()) {
                val treeMatch = findWritableTreeDocumentUri(context, docNameHint, resolvedPathHint)
                if (treeMatch != null && writeFileToContentUri(context, treeMatch, tempImg)) {
                    streamSuccess = true
                    resolvedTargetUri = treeMatch
                }
            }
            val effectiveImgPath = resolvedPathHint?.takeIf { it.isNotBlank() } ?: resolveRealPath(context, uri)
            val hasAllFiles = hasManageAllFilesPermission()
            if (!streamSuccess && !effectiveImgPath.isNullOrBlank()) {
                val directImg = File(effectiveImgPath)
                if (directImg.exists() && (directImg.canWrite() || hasAllFiles)) {
                    streamSuccess = runCatching {
                        tempImg.copyTo(directImg, overwrite = true)
                        directImg.length() == tempImg.length()
                    }.getOrDefault(false)
                }
            }
            if (!streamSuccess) {
                tempImg.delete()
                return@withContext SaveResult.NeedsSaveAsFallback(
                    originUri = originUriString,
                    reason = if (isExternalOpenWith) {
                        "External Open-With image URI does not allow writing back."
                    } else {
                        "Missing write permission for original image URI."
                    },
                    isExternalOpenWith = isExternalOpenWith
                )
            }

            val savedHash = sha256Hex(tempImg)
            val savedLen = tempImg.length()
            tempImg.delete()
            SaveResult.Success(
                replacedOriginalUri = true,
                fileSize = savedLen,
                savedPath = resolvedPathHint ?: resolvedTargetUri.toString(),
                savedHash = savedHash,
                textLayerIntact = true
            )
        } catch (e: Exception) {
            tempImg.delete()
            SaveResult.Error(e.localizedMessage ?: "Image save failed")
        }
    }

    suspend fun writeFileToUri(context: Context, sourceFile: File, targetUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            writeFileToContentUri(context, targetUri, sourceFile)
        }

    private fun embedStandardAnnotationsAndAppearances(
        context: Context,
        doc: PDDocument,
        page: PDPage,
        anns: List<PageAnnotation>
    ) {
        val pw = page.mediaBox.width
        val ph = page.mediaBox.height
        val pdfAnnotations = page.annotations

        anns.sortedBy { it.layerOrder }.forEach { ann ->
            when (ann.type) {
                AnnotationType.INK_STROKE -> {
                    if (ann.penStyle == PenStyle.BRUSH || ann.penStyle == PenStyle.CALLIGRAPHY) {
                        // Brush / Calligraphy drawn directly as crisp vector/alpha content so viewers display exact taper
                        drawStrokeContentStream(doc, page, ann)
                    } else {
                        // Draw in content stream so Chrome/Drive/Adobe render reliably, plus standard annotation tag
                        drawStrokeContentStream(doc, page, ann)
                    }
                }
                AnnotationType.HIGHLIGHTER -> {
                    // Draw translucent highlight directly with Multiply blend mode so underlying PDF text stays crisp & copyable
                    drawStrokeContentStream(doc, page, ann)
                }
                AnnotationType.TEXT_BOX -> {
                    drawBengaliTextBoxOntoPage(context, doc, page, ann)
                }
                AnnotationType.STICKY_NOTE -> {
                    val x = ann.left * pw
                    val y = (1f - ann.top) * ph
                    val note = PDAnnotationText().apply {
                        annotationName = "notepdf_${ann.id}"
                        rectangle = PDRectangle(x, y - 24f, 24f, 24f)
                        contents = ann.text
                        color = toPdColor(ann.colorArgb)
                        name = PDAnnotationText.NAME_COMMENT
                    }
                    pdfAnnotations.add(note)
                    // Also render visual NotePDF badge so external PDF viewers visibly display sticky notes;
                    // stripped automatically by stripNotePdfMarkedContentFromPage when re-opened in SLATE.
                    drawBengaliTextBoxOntoPage(context, doc, page, ann)
                }
                AnnotationType.SHAPE -> {
                    drawShapeContentStream(doc, page, ann)
                }
                AnnotationType.IMAGE, AnnotationType.SIGNATURE, AnnotationType.STAMP, AnnotationType.STICKER, AnnotationType.RESOURCE_OBJECT, AnnotationType.VOICE_NOTE -> {
                    drawVisualAssetOntoPage(context, doc, page, ann)
                }
                AnnotationType.INTERNAL_LINK -> Unit
            }
        }
    }

    private fun flattenBackgroundSpecOntoPage(
        context: Context,
        doc: PDDocument,
        page: PDPage,
        bgSpec: PageBackgroundSpec
    ) {
        val w = page.mediaBox.width.toInt().coerceIn(320, 1440)
        val h = page.mediaBox.height.toInt().coerceIn(240, 1440)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawBackgroundSpecOnCanvas(context, c, w.toFloat(), h.toFloat(), bgSpec)
        val pdImg = LosslessFactory.createFromImage(doc, bmp)
        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.PREPEND, true, true).use { cs ->
            cs.drawImage(pdImg, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
        }
        bmp.recycle()
    }

    private fun flattenAnnotationsOntoPage(
        context: Context,
        doc: PDDocument,
        page: PDPage,
        anns: List<PageAnnotation>
    ) {
        anns.sortedBy { it.layerOrder }.forEach { ann ->
            when (ann.type) {
                AnnotationType.INK_STROKE -> drawStrokeContentStream(doc, page, ann)
                AnnotationType.HIGHLIGHTER -> drawStrokeContentStream(doc, page, ann)
                AnnotationType.TEXT_BOX, AnnotationType.STICKY_NOTE -> drawBengaliTextBoxOntoPage(context, doc, page, ann)
                AnnotationType.SHAPE -> drawShapeContentStream(doc, page, ann)
                AnnotationType.IMAGE, AnnotationType.SIGNATURE, AnnotationType.STAMP, AnnotationType.STICKER, AnnotationType.RESOURCE_OBJECT, AnnotationType.VOICE_NOTE ->
                    drawVisualAssetOntoPage(context, doc, page, ann)
                AnnotationType.INTERNAL_LINK -> Unit
            }
        }
    }

    private fun dedupeStrokePointsForExport(
        points: List<com.example.model.StrokePoint>,
        w: Float,
        h: Float,
        minDistPx: Float = 0.75f
    ): List<com.example.model.StrokePoint> {
        if (points.size <= 2) return points
        val out = ArrayList<com.example.model.StrokePoint>(points.size)
        out.add(points.first())
        var lastKept = points.first()
        for (i in 1 until points.lastIndex) {
            val pt = points[i]
            if (hypot((pt.x - lastKept.x) * w, (pt.y - lastKept.y) * h) >= minDistPx) {
                out.add(pt)
                lastKept = pt
            }
        }
        val endPt = points.last()
        if (out.size == 1 || hypot((endPt.x - lastKept.x) * w, (endPt.y - lastKept.y) * h) >= 0.05f) {
            out.add(endPt)
        } else {
            out[out.lastIndex] = endPt
        }
        return out
    }

    private fun subdivideSmoothPointsForExport(
        points: List<com.example.model.StrokePoint>,
        stepsPerSeg: Int = 5
    ): List<com.example.model.StrokePoint> {
        if (points.size < 3 || stepsPerSeg <= 1) return points
        val out = ArrayList<com.example.model.StrokePoint>(points.size * stepsPerSeg + 4)
        var prevMid = points.first()
        out.add(prevMid)
        for (i in 1 until points.size - 1) {
            val ctrl = points[i]
            val next = points[i + 1]
            val endMid = com.example.model.StrokePoint(
                x = (ctrl.x + next.x) * 0.5f,
                y = (ctrl.y + next.y) * 0.5f,
                pressure = (ctrl.pressure + next.pressure) * 0.5f,
                tilt = (ctrl.tilt + next.tilt) * 0.5f
            )
            for (s in 1..stepsPerSeg) {
                val t = s.toFloat() / stepsPerSeg.toFloat()
                val omt = 1f - t
                val w0 = omt * omt
                val w1 = 2f * omt * t
                val w2 = t * t
                out.add(
                    com.example.model.StrokePoint(
                        x = w0 * prevMid.x + w1 * ctrl.x + w2 * endMid.x,
                        y = w0 * prevMid.y + w1 * ctrl.y + w2 * endMid.y,
                        pressure = w0 * prevMid.pressure + w1 * ctrl.pressure + w2 * endMid.pressure,
                        tilt = w0 * prevMid.tilt + w1 * ctrl.tilt + w2 * endMid.tilt
                    )
                )
            }
            prevMid = endMid
        }
        val endPt = points.last()
        val tailSteps = (stepsPerSeg / 2).coerceAtLeast(2)
        for (s in 1..tailSteps) {
            val t = s.toFloat() / tailSteps.toFloat()
            out.add(
                com.example.model.StrokePoint(
                    x = prevMid.x + (endPt.x - prevMid.x) * t,
                    y = prevMid.y + (endPt.y - prevMid.y) * t,
                    pressure = prevMid.pressure + (endPt.pressure - prevMid.pressure) * t,
                    tilt = prevMid.tilt + (endPt.tilt - prevMid.tilt) * t
                )
            )
        }
        return out
    }

    private fun drawSmoothPdfPath(
        cs: PDPageContentStream,
        points: List<com.example.model.StrokePoint>,
        pw: Float,
        ph: Float
    ) {
        if (points.isEmpty()) return
        var sx = points[0].x * pw
        var sy = (1f - points[0].y) * ph
        cs.moveTo(sx, sy)
        for (i in 1 until points.size - 1) {
            val cx = points[i].x * pw
            val cy = (1f - points[i].y) * ph
            val ex = ((points[i].x + points[i + 1].x) * 0.5f) * pw
            val ey = (1f - ((points[i].y + points[i + 1].y) * 0.5f)) * ph
            val cp1x = sx + (2f / 3f) * (cx - sx)
            val cp1y = sy + (2f / 3f) * (cy - sy)
            val cp2x = ex + (2f / 3f) * (cx - ex)
            val cp2y = ey + (2f / 3f) * (cy - ey)
            cs.curveTo(cp1x, cp1y, cp2x, cp2y, ex, ey)
            sx = ex
            sy = ey
        }
        val last = points.last()
        cs.lineTo(last.x * pw, (1f - last.y) * ph)
    }

    private fun computeExportVariableRadii(
        sub: List<com.example.model.StrokePoint>,
        baseStroke: Float,
        w: Float,
        h: Float,
        isBrush: Boolean
    ): FloatArray {
        val n = sub.size
        val radii = FloatArray(n)
        if (n == 0) return radii
        var minP = 1f
        var maxP = 0f
        for (i in 0 until n) {
            val p = sub[i].pressure
            if (p < minP) minP = p
            if (p > maxP) maxP = p
        }
        val hasDynamicPressure = (maxP - minP) > 0.04f
        val cumDist = FloatArray(n)
        for (i in 1 until n) {
            cumDist[i] = cumDist[i - 1] + hypot((sub[i].x - sub[i - 1].x) * w, (sub[i].y - sub[i - 1].y) * h)
        }
        val totalLen = cumDist[n - 1].coerceAtLeast(1f)
        val baseR = (baseStroke * 0.5f).coerceAtLeast(0.35f)
        for (i in 0 until n) {
            val i0 = (i - 2).coerceAtLeast(0)
            val i1 = (i + 2).coerceAtMost(n - 1)
            val winSpan = (i1 - i0).coerceAtLeast(1)
            val avgStep = hypot((sub[i1].x - sub[i0].x) * w, (sub[i1].y - sub[i0].y) * h) / winSpan.toFloat()
            val normP = if (hasDynamicPressure) sub[i].pressure.coerceIn(0.2f, 1.0f) else 0.62f
            val endDistPx = min(cumDist[i], totalLen - cumDist[i])
            val factor = if (isBrush) {
                val speedMod = (1.24f - (avgStep / 18f).coerceIn(0f, 0.52f))
                val tipLenPx = (baseStroke * 3.4f).coerceIn(12f, 46f)
                val endTaper = (endDistPx / tipLenPx).coerceIn(0f, 1f).let { 0.20f + 0.80f * sin(it * PI * 0.5).toFloat() }
                ((0.38f + normP * 1.24f) * speedMod * endTaper).coerceIn(0.20f, 1.72f)
            } else {
                val speedFactor = (1.08f - (avgStep / 24f).coerceIn(0f, 0.36f))
                val dy = (sub[i1].y - sub[i0].y) * h
                val dxy = hypot((sub[i1].x - sub[i0].x) * w, dy).coerceAtLeast(1e-3f)
                val downBias = 0.82f + (dy / dxy) * 0.46f
                val tipLenPx = (baseStroke * 1.7f).coerceIn(6f, 22f)
                val endTaper = (endDistPx / tipLenPx).coerceIn(0f, 1f).let { 0.50f + 0.50f * it }
                ((0.42f + normP * 0.78f) * speedFactor * downBias * endTaper).coerceIn(0.36f, 1.46f)
            }
            radii[i] = (baseR * factor).coerceAtLeast(0.30f)
        }
        if (n >= 3) {
            val buf = radii.copyOf()
            repeat(4) {
                for (i in 1 until n - 1) {
                    buf[i] = 0.25f * radii[i - 1] + 0.50f * radii[i] + 0.25f * radii[i + 1]
                }
                System.arraycopy(buf, 0, radii, 0, n)
            }
        }
        return radii
    }

    private fun appendPdfCircle(cs: PDPageContentStream, cx: Float, cy: Float, r: Float) {
        val k = r * 0.55228475f
        cs.moveTo(cx + r, cy)
        cs.curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        cs.curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        cs.curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        cs.curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        cs.closePath()
    }

    private fun drawSweptVariablePdfStroke(
        cs: PDPageContentStream,
        sub: List<com.example.model.StrokePoint>,
        radii: FloatArray,
        pw: Float,
        ph: Float
    ) {
        if (sub.size < 2) return
        val n = sub.size
        val px = FloatArray(n) { sub[it].x * pw }
        val py = FloatArray(n) { (1f - sub[it].y) * ph }
        appendPdfCircle(cs, px[0], py[0], radii[0])
        for (i in 0 until n - 1) {
            val x1 = px[i]; val y1 = py[i]; val r1 = radii[i]
            val x2 = px[i + 1]; val y2 = py[i + 1]; val r2 = radii[i + 1]
            val dx = x2 - x1
            val dy = y2 - y1
            val d = hypot(dx, dy)
            if (d > abs(r1 - r2) + 0.02f) {
                val baseAngle = atan2(dy.toDouble(), dx.toDouble())
                val sinBeta = ((r1 - r2) / d).coerceIn(-0.999f, 0.999f).toDouble()
                val alpha = kotlin.math.acos(sinBeta)
                val aPlus = baseAngle + alpha
                val aMinus = baseAngle - alpha
                // CCW winding in Y-up PDF coordinates matches appendPdfCircle
                cs.moveTo((x1 + r1 * cos(aMinus)).toFloat(), (y1 + r1 * sin(aMinus)).toFloat())
                cs.lineTo((x2 + r2 * cos(aMinus)).toFloat(), (y2 + r2 * sin(aMinus)).toFloat())
                cs.lineTo((x2 + r2 * cos(aPlus)).toFloat(), (y2 + r2 * sin(aPlus)).toFloat())
                cs.lineTo((x1 + r1 * cos(aPlus)).toFloat(), (y1 + r1 * sin(aPlus)).toFloat())
                cs.closePath()
            }
            appendPdfCircle(cs, x2, y2, r2)
        }
        cs.fill()
    }

    private fun drawSweptCalligraphyPdfStroke(
        cs: PDPageContentStream,
        sub: List<com.example.model.StrokePoint>,
        baseW: Float,
        pw: Float,
        ph: Float,
        majorMult: Float = 1.02f,
        minorMult: Float = 0.11f,
        angleDegPdf: Double = 42.0
    ) {
        if (sub.isEmpty()) return
        val majorR = (baseW * majorMult).coerceAtLeast(0.55f)
        val minorR = (baseW * minorMult).coerceAtLeast(0.18f)
        val angleRad = Math.toRadians(angleDegPdf) // +angle in Y-up PDF coordinates matches -angle in Y-down screen coordinates
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()
        val kx = majorR * 0.55228475f
        val ky = minorR * 0.55228475f

        fun stampRotatedEllipse(cx: Float, cy: Float) {
            fun tx(lx: Float, ly: Float) = cx + lx * cosA - ly * sinA
            fun ty(lx: Float, ly: Float) = cy + lx * sinA + ly * cosA
            cs.moveTo(tx(majorR, 0f), ty(majorR, 0f))
            cs.curveTo(tx(majorR, ky), ty(majorR, ky), tx(kx, minorR), ty(kx, minorR), tx(0f, minorR), ty(0f, minorR))
            cs.curveTo(tx(-kx, minorR), ty(-kx, minorR), tx(-majorR, ky), ty(-majorR, ky), tx(-majorR, 0f), ty(-majorR, 0f))
            cs.curveTo(tx(-majorR, -ky), ty(-majorR, -ky), tx(-kx, -minorR), ty(-kx, -minorR), tx(0f, -minorR), ty(0f, -minorR))
            cs.curveTo(tx(kx, -minorR), ty(kx, -minorR), tx(majorR, -ky), ty(majorR, -ky), tx(majorR, 0f), ty(majorR, 0f))
            cs.closePath()
        }

        fun supportPdf(nx: Float, ny: Float): Pair<Float, Float> {
            val sx = majorR * (nx * cosA + ny * sinA)
            val sy = minorR * (-nx * sinA + ny * cosA)
            val len = hypot(sx, sy).coerceAtLeast(1e-5f)
            val lx = majorR * (sx / len)
            val ly = minorR * (sy / len)
            return (lx * cosA - ly * sinA) to (lx * sinA + ly * cosA)
        }

        var x0 = sub[0].x * pw
        var y0 = (1f - sub[0].y) * ph
        stampRotatedEllipse(x0, y0)
        for (i in 1 until sub.size) {
            val x1 = sub[i].x * pw
            val y1 = (1f - sub[i].y) * ph
            val dx = x1 - x0
            val dy = y1 - y0
            val d = hypot(dx, dy)
            if (d > 1e-4f) {
                val (px, py) = supportPdf(-dy / d, dx / d)
                // CCW winding in Y-up PDF coordinates matches stampRotatedEllipse
                cs.moveTo(x0 - px, y0 - py)
                cs.lineTo(x1 - px, y1 - py)
                cs.lineTo(x1 + px, y1 + py)
                cs.lineTo(x0 + px, y0 + py)
                cs.closePath()
            }
            stampRotatedEllipse(x1, y1)
            x0 = x1; y0 = y1
        }
        cs.fill()
    }

    private fun drawSweptCirclesOnAndroidCanvasExport(
        canvas: Canvas,
        sub: List<com.example.model.StrokePoint>,
        radii: FloatArray,
        w: Float,
        h: Float,
        paint: Paint
    ) {
        val n = sub.size
        if (n == 0) return
        if (n == 1) {
            canvas.drawCircle(sub[0].x * w, sub[0].y * h, radii[0].coerceAtLeast(0.25f), paint)
            return
        }
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        val envelope = Path().apply { fillType = Path.FillType.WINDING }
        val sx0 = sub[0].x * w
        val sy0 = sub[0].y * h
        val r0 = radii[0].coerceAtLeast(0.22f)
        envelope.addCircle(sx0, sy0, r0, Path.Direction.CW)
        minX = min(minX, sx0 - r0); minY = min(minY, sy0 - r0)
        maxX = max(maxX, sx0 + r0); maxY = max(maxY, sy0 + r0)

        for (i in 0 until n - 1) {
            val x1 = sub[i].x * w; val y1 = sub[i].y * h; val r1 = radii[i].coerceAtLeast(0.22f)
            val x2 = sub[i + 1].x * w; val y2 = sub[i + 1].y * h; val r2 = radii[i + 1].coerceAtLeast(0.22f)
            val dx = x2 - x1
            val dy = y2 - y1
            val d = hypot(dx, dy)
            if (d > abs(r1 - r2) + 0.02f) {
                val baseAngle = atan2(dy.toDouble(), dx.toDouble())
                val alpha = kotlin.math.acos(((r1 - r2) / d).coerceIn(-0.999f, 0.999f).toDouble())
                val aMinus = baseAngle - alpha
                val aPlus = baseAngle + alpha
                envelope.moveTo((x1 + r1 * cos(aMinus)).toFloat(), (y1 + r1 * sin(aMinus)).toFloat())
                envelope.lineTo((x2 + r2 * cos(aMinus)).toFloat(), (y2 + r2 * sin(aMinus)).toFloat())
                envelope.lineTo((x2 + r2 * cos(aPlus)).toFloat(), (y2 + r2 * sin(aPlus)).toFloat())
                envelope.lineTo((x1 + r1 * cos(aPlus)).toFloat(), (y1 + r1 * sin(aPlus)).toFloat())
                envelope.close()
            }
            envelope.addCircle(x2, y2, r2, Path.Direction.CW)
            minX = min(minX, x2 - r2); minY = min(minY, y2 - r2)
            maxX = max(maxX, x2 + r2); maxY = max(maxY, y2 + r2)
        }
        val origAlpha = paint.alpha
        val useLayer = origAlpha < 252
        if (useLayer) {
            canvas.saveLayerAlpha(minX - 4f, minY - 4f, maxX + 4f, maxY + 4f, origAlpha)
            paint.alpha = 255
        }
        paint.style = Paint.Style.FILL
        canvas.drawPath(envelope, paint)
        if (useLayer) {
            canvas.restore()
            paint.alpha = origAlpha
        }
    }

    private fun drawSweptCalligraphyOnAndroidCanvasExport(
        canvas: Canvas,
        sub: List<com.example.model.StrokePoint>,
        baseW: Float,
        w: Float,
        h: Float,
        paint: Paint,
        majorMult: Float = 1.02f,
        minorMult: Float = 0.11f,
        angleDeg: Float = -42f
    ) {
        val n = sub.size
        if (n == 0) return
        val majorR = (baseW * majorMult).coerceAtLeast(0.55f)
        val minorR = (baseW * minorMult).coerceAtLeast(0.18f)
        val angleRad = Math.toRadians(angleDeg.toDouble()).toFloat()
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)
        if (n == 1) {
            canvas.save()
            canvas.translate(sub[0].x * w, sub[0].y * h)
            canvas.rotate(angleDeg)
            canvas.drawOval(-majorR, -minorR, majorR, minorR, paint)
            canvas.restore()
            return
        }
        fun support(nx: Float, ny: Float): Pair<Float, Float> {
            val kx = majorR * (nx * cosA + ny * sinA)
            val ky = minorR * (-nx * sinA + ny * cosA)
            val len = hypot(kx, ky).coerceAtLeast(1e-5f)
            val lx = majorR * (kx / len)
            val ly = minorR * (ky / len)
            return (lx * cosA - ly * sinA) to (lx * sinA + ly * cosA)
        }
        val ovalTemplate = Path().apply {
            addOval(-majorR, -minorR, majorR, minorR, Path.Direction.CW)
            transform(android.graphics.Matrix().apply { setRotate(angleDeg) })
        }
        val hull = Path().apply { fillType = Path.FillType.WINDING }
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        val sx0 = sub[0].x * w; val sy0 = sub[0].y * h
        hull.addPath(ovalTemplate, sx0, sy0)
        minX = min(minX, sx0 - majorR); minY = min(minY, sy0 - majorR)
        maxX = max(maxX, sx0 + majorR); maxY = max(maxY, sy0 + majorR)
        for (i in 0 until n - 1) {
            val x0 = sub[i].x * w; val y0 = sub[i].y * h
            val x1 = sub[i + 1].x * w; val y1 = sub[i + 1].y * h
            val dx = x1 - x0; val dy = y1 - y0
            val len = hypot(dx, dy)
            if (len > 1e-4f) {
                val (px, py) = support(-dy / len, dx / len)
                hull.moveTo(x0 - px, y0 - py); hull.lineTo(x1 - px, y1 - py)
                hull.lineTo(x1 + px, y1 + py); hull.lineTo(x0 + px, y0 + py); hull.close()
            }
            hull.addPath(ovalTemplate, x1, y1)
            minX = min(minX, x1 - majorR); minY = min(minY, y1 - majorR)
            maxX = max(maxX, x1 + majorR); maxY = max(maxY, y1 + majorR)
        }
        val origAlpha = paint.alpha
        val useLayer = origAlpha < 252
        if (useLayer) {
            canvas.saveLayerAlpha(minX - 4f, minY - 4f, maxX + 4f, maxY + 4f, origAlpha)
            paint.alpha = 255
        }
        paint.style = Paint.Style.FILL
        canvas.drawPath(hull, paint)
        if (useLayer) {
            canvas.restore()
            paint.alpha = origAlpha
        }
    }

    private fun decodeSampledBitmap(path: String, maxDimPx: Int = 2400): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, boundsOpts)
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return null
            var sample = 1
            while ((rawW / sample) > maxDimPx || (rawH / sample) > maxDimPx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
            val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
            val exifDeg = runCatching {
                val exif = android.media.ExifInterface(path)
                when (exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
            if (exifDeg == 0f) return decoded
            val matrix = android.graphics.Matrix().apply { postRotate(exifDeg) }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded) decoded.recycle()
            rotated
        } catch (_: OutOfMemoryError) {
            System.gc()
            null
        } catch (_: Throwable) {
            null
        }
    }

    private fun drawPdfFilledEllipse(
        cs: PDPageContentStream,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        angleDeg: Float = 0f
    ) {
        val k = 0.5522847498f
        val rad = Math.toRadians(angleDeg.toDouble())
        val cosA = kotlin.math.cos(rad).toFloat()
        val sinA = kotlin.math.sin(rad).toFloat()
        fun tx(lx: Float, ly: Float): Float = cx + lx * cosA - ly * sinA
        fun ty(lx: Float, ly: Float): Float = cy + lx * sinA + ly * cosA
        val ox = rx * k
        val oy = ry * k
        cs.moveTo(tx(rx, 0f), ty(rx, 0f))
        cs.curveTo(tx(rx, oy), ty(rx, oy), tx(ox, ry), ty(ox, ry), tx(0f, ry), ty(0f, ry))
        cs.curveTo(tx(-ox, ry), ty(-ox, ry), tx(-rx, oy), ty(-rx, oy), tx(-rx, 0f), ty(-rx, 0f))
        cs.curveTo(tx(-rx, -oy), ty(-rx, -oy), tx(-ox, -ry), ty(-ox, -ry), tx(0f, -ry), ty(0f, -ry))
        cs.curveTo(tx(ox, -ry), ty(ox, -ry), tx(rx, -oy), ty(rx, -oy), tx(rx, 0f), ty(rx, 0f))
        cs.closePath()
        cs.fill()
    }

    private fun drawStrokeContentStream(doc: PDDocument, page: PDPage, ann: PageAnnotation) {
        if (ann.points.isEmpty()) return
        val pw = page.mediaBox.width
        val ph = page.mediaBox.height
        val notePdfName = COSName.getPDFName("NotePDF")
        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
            cs.beginMarkedContent(notePdfName)
            val isHighlighter = ann.type == AnnotationType.HIGHLIGHTER
            val hlIsLineMode = isHighlighter && (ann.highlighterMode == HighlighterMode.UNDERLINE ||
                ann.highlighterMode == HighlighterMode.STRIKEOUT ||
                ann.highlighterMode == HighlighterMode.SQUIGGLY ||
                ann.highlighterMode == HighlighterMode.WAVE_UNDERLINE)
            val effectiveAlpha = when {
                hlIsLineMode -> ann.opacity.coerceIn(0.10f, 0.95f)
                isHighlighter -> ann.opacity.coerceIn(0.10f, 0.95f)
                ann.penStyle == PenStyle.PENCIL -> (ann.opacity * 0.48f).coerceIn(0.08f, 0.72f)
                ann.penStyle == PenStyle.MARKER -> (ann.opacity * 0.72f).coerceIn(0.12f, 0.90f)
                ann.penStyle == PenStyle.BRUSH -> (ann.opacity * 0.92f).coerceIn(0.08f, 1f)
                ann.penStyle == PenStyle.BALLPOINT -> (ann.opacity * 0.94f).coerceIn(0.05f, 1f)
                else -> ann.opacity.coerceIn(0.05f, 1f)
            }
            val gs = PDExtendedGraphicsState().apply {
                nonStrokingAlphaConstant = effectiveAlpha
                strokingAlphaConstant = effectiveAlpha
                if (isHighlighter && !hlIsLineMode) {
                    cosObject.setItem(COSName.BM, COSName.MULTIPLY)
                }
            }
            cs.setGraphicsStateParameters(gs)
            val r = android.graphics.Color.red(ann.colorArgb) / 255f
            val g = android.graphics.Color.green(ann.colorArgb) / 255f
            val b = android.graphics.Color.blue(ann.colorArgb) / 255f
            cs.setStrokingColor(r, g, b)
            cs.setNonStrokingColor(r, g, b)
            val capStyle = when {
                isHighlighter && ann.highlighterMode == HighlighterMode.STRAIGHT -> 0
                !isHighlighter && ann.penStyle == PenStyle.MARKER -> 0
                else -> 1
            }
            cs.setLineCapStyle(capStyle)
            cs.setLineJoinStyle(1)

            val baseW = ann.strokeWidth * (pw / 420f)
            if (ann.points.size == 1) {
                val pt = ann.points[0]
                val cx = pt.x * pw
                val cy = (1f - pt.y) * ph
                when {
                    hlIsLineMode -> {
                        val lw = (baseW * 0.28f).coerceIn(1.2f, 12f)
                        val halfDash = (lw * 1.4f).coerceAtLeast(2.5f)
                        cs.setLineWidth(lw)
                        cs.moveTo(cx - halfDash, cy)
                        cs.lineTo(cx + halfDash, cy)
                        cs.stroke()
                    }
                    isHighlighter -> {
                        val rad = (baseW.coerceAtLeast(10f * (pw / 1080f)) * 0.5f).coerceAtLeast(1.5f)
                        drawPdfFilledEllipse(cs, cx, cy, rad, rad)
                    }
                    ann.penStyle == PenStyle.CALLIGRAPHY -> {
                        val majorR = (baseW * 1.02f).coerceAtLeast(0.75f)
                        val minorR = (baseW * 0.11f).coerceAtLeast(0.22f)
                        drawPdfFilledEllipse(cs, cx, cy, majorR, minorR, angleDeg = 42f)
                    }
                    ann.penStyle == PenStyle.MARKER -> {
                        val majorR = (baseW * 1.15f).coerceAtLeast(0.9f)
                        val minorR = (baseW * 0.42f).coerceAtLeast(0.45f)
                        drawPdfFilledEllipse(cs, cx, cy, majorR, minorR, angleDeg = 32f)
                    }
                    else -> {
                        val mult = when (ann.penStyle) {
                            PenStyle.HARD_TIPPED -> 0.62f
                            PenStyle.PENCIL -> 0.61f
                            PenStyle.FOUNTAIN, PenStyle.BRUSH -> 0.52f
                            else -> 0.39f
                        }
                        val rad = (baseW * mult).coerceAtLeast(0.55f)
                        drawPdfFilledEllipse(cs, cx, cy, rad, rad)
                    }
                }
                cs.endMarkedContent()
                return
            }

            val cleanPts = dedupeStrokePointsForExport(ann.points, pw, ph, minDistPx = 0.65f)
            if (hlIsLineMode) {
                val p0 = ann.points.first()
                val p1 = ann.points.last()
                val x0 = p0.x * pw
                val x1 = p1.x * pw
                val yNorm = if (ann.highlighterMode == HighlighterMode.STRIKEOUT) {
                    (p0.y + p1.y) * 0.5f
                } else {
                    p1.y
                }
                val yMid = (1f - yNorm) * ph
                val lw = (baseW * 0.28f).coerceIn(1.2f, 12f)
                cs.setLineWidth(lw)
                if (ann.highlighterMode == HighlighterMode.WAVE_UNDERLINE || ann.highlighterMode == HighlighterMode.SQUIGGLY) {
                    val minX = min(x0, x1)
                    val maxX = max(x0, x1)
                    val span = (maxX - minX).coerceAtLeast(4f)
                    val waveMult = ann.highlighterWaveAmplitude.coerceIn(0.4f, 2.5f)
                    if (ann.highlighterMode == HighlighterMode.SQUIGGLY) {
                        val zigStep = (lw * 2.6f).coerceIn(4.5f, 20f)
                        val zigAmp = (lw * 0.95f * waveMult).coerceIn(1.5f, 12f)
                        cs.moveTo(minX, yMid)
                        var cx = minX
                        var up = true
                        while (cx < maxX) {
                            cx += zigStep
                            cs.lineTo(cx.coerceAtMost(maxX), yMid + if (up) zigAmp else -zigAmp)
                            up = !up
                        }
                        cs.stroke()
                    } else {
                        val wavelength = (lw * 5.8f).coerceIn(12f, 52f)
                        val amp = (lw * 0.95f * waveMult).coerceIn(1.5f, 12f)
                        val steps = (span / (wavelength / 10f).coerceAtLeast(1.5f)).toInt().coerceIn(8, 360)
                        cs.moveTo(minX, yMid)
                        for (s in 1..steps) {
                            val t = s.toFloat() / steps
                            val wx = minX + span * t
                            val phase = (span * t) / wavelength * 2.0 * PI
                            val wy = yMid + (sin(phase) * amp).toFloat()
                            cs.lineTo(wx, wy)
                        }
                        cs.stroke()
                    }
                } else {
                    cs.moveTo(x0, yMid)
                    cs.lineTo(x1, yMid)
                    cs.stroke()
                }
            } else if (isHighlighter && (ann.highlighterMode == HighlighterMode.TEXT_HIGHLIGHT || ann.highlighterMode == HighlighterMode.STRAIGHT)) {
                cs.setLineWidth(baseW.coerceAtLeast(10f * (pw / 1080f)))
                cs.moveTo(ann.points.first().x * pw, (1f - ann.points.first().y) * ph)
                cs.lineTo(ann.points.last().x * pw, (1f - ann.points.last().y) * ph)
                cs.stroke()
            } else if (!isHighlighter && ann.penStyle == PenStyle.CALLIGRAPHY) {
                val sub = dedupeStrokePointsForExport(subdivideSmoothPointsForExport(cleanPts, stepsPerSeg = 4), pw, ph, minDistPx = 0.65f)
                if (sub.size >= 2) {
                    drawSweptCalligraphyPdfStroke(cs, sub, baseW, pw, ph, majorMult = 1.02f, minorMult = 0.11f, angleDegPdf = 42.0)
                }
            } else if (!isHighlighter && ann.penStyle == PenStyle.MARKER) {
                val sub = dedupeStrokePointsForExport(subdivideSmoothPointsForExport(cleanPts, stepsPerSeg = 3), pw, ph, minDistPx = 0.70f)
                if (sub.size >= 2) {
                    drawSweptCalligraphyPdfStroke(cs, sub, baseW, pw, ph, majorMult = 1.15f, minorMult = 0.42f, angleDegPdf = 32.0)
                }
            } else if (!isHighlighter && (ann.penStyle == PenStyle.FOUNTAIN || ann.penStyle == PenStyle.BRUSH)) {
                val sub = dedupeStrokePointsForExport(subdivideSmoothPointsForExport(cleanPts, stepsPerSeg = 4), pw, ph, minDistPx = 0.65f)
                if (sub.size >= 2) {
                    val radii = computeExportVariableRadii(sub, baseW, pw, ph, isBrush = ann.penStyle == PenStyle.BRUSH)
                    if (ann.penStyle == PenStyle.BRUSH) {
                        val haloAlpha = (effectiveAlpha * 0.16f).coerceIn(0.03f, 0.24f)
                        val haloGs = PDExtendedGraphicsState().apply {
                            nonStrokingAlphaConstant = haloAlpha
                            strokingAlphaConstant = haloAlpha
                        }
                        cs.setGraphicsStateParameters(haloGs)
                        val haloRadii = FloatArray(radii.size) { radii[it] * 1.16f }
                        drawSweptVariablePdfStroke(cs, sub, haloRadii, pw, ph)
                        cs.setGraphicsStateParameters(gs)
                    }
                    drawSweptVariablePdfStroke(cs, sub, radii, pw, ph)
                }
            } else if (!isHighlighter && ann.penStyle == PenStyle.PENCIL) {
                val sub = dedupeStrokePointsForExport(subdivideSmoothPointsForExport(cleanPts, stepsPerSeg = 3), pw, ph, minDistPx = 0.75f)
                val pW = (baseW * 1.05f).coerceAtLeast(0.65f)
                val guideAlpha = (ann.opacity * 0.22f).coerceIn(0.05f, 0.32f)
                val guideGs = PDExtendedGraphicsState().apply {
                    strokingAlphaConstant = guideAlpha
                }
                cs.setGraphicsStateParameters(guideGs)
                cs.setLineWidth((pW * 0.72f).coerceAtLeast(0.45f))
                drawSmoothPdfPath(cs, cleanPts, pw, ph)
                cs.stroke()

                val toothGs = PDExtendedGraphicsState().apply {
                    strokingAlphaConstant = (ann.opacity * 0.68f).coerceIn(0.10f, 0.85f)
                }
                cs.setGraphicsStateParameters(toothGs)
                val fleckW = (pW * 0.20f).coerceIn(0.45f, 2.2f)
                cs.setLineWidth(fleckW)
                val stepLen = (pW * 0.42f).coerceIn(1.3f, 5.0f)
                var totalLen = 0f
                for (i in 0 until sub.lastIndex) {
                    val a = sub[i]
                    val b = sub[i + 1]
                    totalLen += hypot((b.x - a.x) * pw, (b.y - a.y) * ph)
                }
                val effStep = max(stepLen, totalLen / 950f)
                var seed = ann.id.hashCode() xor 0x51A7E1
                var carry = 0f
                for (i in 0 until sub.lastIndex) {
                    val ax = sub[i].x * pw
                    val ay = (1f - sub[i].y) * ph
                    val bx = sub[i + 1].x * pw
                    val by = (1f - sub[i + 1].y) * ph
                    val dx = bx - ax
                    val dy = by - ay
                    val segLen = hypot(dx, dy)
                    if (segLen < 0.05f) continue
                    val nx = -dy / segLen
                    val ny = dx / segLen
                    var d = carry
                    while (d < segLen) {
                        val t = d / segLen
                        val px = ax + dx * t
                        val py = ay + dy * t
                        for (g in 0 until 2) {
                            seed = seed * 1664525 + 1013904223
                            val u1 = (((seed ushr 16) and 0xFF) / 127.5f) - 1f
                            seed = seed * 1664525 + 1013904223
                            val u2 = (((seed ushr 16) and 0xFF) / 127.5f) - 1f
                            val lat = u1 * (pW * 0.40f)
                            val along = u2 * (pW * 0.20f)
                            val sx = px + nx * lat + (dx / segLen) * along
                            val sy = py + ny * lat + (dy / segLen) * along
                            val len = fleckW * (1.1f + kotlin.math.abs(u1) * 0.8f)
                            cs.moveTo(sx, sy)
                            cs.lineTo(sx + (dx / segLen) * len + nx * 0.35f, sy + (dy / segLen) * len + ny * 0.35f)
                        }
                        d += effStep
                    }
                    carry = d - segLen
                }
                cs.stroke()
            } else {
                val widthMult = when {
                    isHighlighter -> 1f
                    ann.penStyle == PenStyle.HARD_TIPPED -> 1.24f
                    else -> 0.78f
                }
                val minStroke = if (isHighlighter) 10f * (pw / 1080f) else 0.7f
                cs.setLineWidth((baseW * widthMult).coerceAtLeast(minStroke))
                drawSmoothPdfPath(cs, cleanPts, pw, ph)
                cs.stroke()
            }
            cs.endMarkedContent()
        }
    }

    internal data class ShapeGeometryCircles(
        val cx: Float,
        val cy: Float,
        val inCenterX: Float,
        val inCenterY: Float,
        val inRadius: Float,
        val circumCenterX: Float,
        val circumCenterY: Float,
        val circumRadius: Float
    )

    internal fun computeShapeGeometryCircles(
        shapeKind: ShapeKind,
        minX: Float,
        minY: Float,
        maxX: Float,
        maxY: Float,
        yUpPdf: Boolean
    ): ShapeGeometryCircles {
        val w = (maxX - minX).coerceAtLeast(2f)
        val h = (maxY - minY).coerceAtLeast(2f)
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        return when (shapeKind) {
            ShapeKind.TRIANGLE, ShapeKind.RIGHT_TRIANGLE -> {
                val ax: Float
                val ay: Float
                val bx: Float
                val by: Float
                val cpx: Float
                val cpy: Float
                if (shapeKind == ShapeKind.RIGHT_TRIANGLE) {
                    // Right triangle vertices: bottom-left, top-left, bottom-right (in screen yDown: (minX,minY),(maxX,maxY),(minX,maxY))
                    ax = minX
                    ay = if (yUpPdf) maxY else minY
                    bx = maxX
                    by = if (yUpPdf) minY else maxY
                    cpx = minX
                    cpy = if (yUpPdf) minY else maxY
                } else {
                    ax = cx
                    ay = if (yUpPdf) maxY else minY
                    bx = maxX
                    by = if (yUpPdf) minY else maxY
                    cpx = minX
                    cpy = if (yUpPdf) minY else maxY
                }
                val aLen = hypot((bx - cpx).toDouble(), (by - cpy).toDouble()).toFloat().coerceAtLeast(1f)
                val bLen = hypot((cpx - ax).toDouble(), (cpy - ay).toDouble()).toFloat().coerceAtLeast(1f)
                val cLen = hypot((ax - bx).toDouble(), (ay - by).toDouble()).toFloat().coerceAtLeast(1f)
                val perim = (aLen + bLen + cLen).coerceAtLeast(1f)
                val ix = (aLen * ax + bLen * bx + cLen * cpx) / perim
                val iy = (aLen * ay + bLen * by + cLen * cpy) / perim
                val area2 = abs(ax * (by - cpy) + bx * (cpy - ay) + cpx * (ay - by))
                val inR = (area2 / perim).coerceAtLeast(1f)
                val d = 2f * (ax * (by - cpy) + bx * (cpy - ay) + cpx * (ay - by))
                val (ux, uy, uR) = if (abs(d) > 1e-3f) {
                    val a2 = ax * ax + ay * ay
                    val b2 = bx * bx + by * by
                    val c2 = cpx * cpx + cpy * cpy
                    val x = (a2 * (by - cpy) + b2 * (cpy - ay) + c2 * (ay - by)) / d
                    val y = (a2 * (cpx - bx) + b2 * (ax - cpx) + c2 * (bx - ax)) / d
                    Triple(x, y, hypot((x - ax).toDouble(), (y - ay).toDouble()).toFloat())
                } else {
                    Triple(cx, cy, max(w, h) / 2f)
                }
                ShapeGeometryCircles(cx, cy, ix, iy, inR, ux, uy, uR)
            }
            ShapeKind.RECTANGLE, ShapeKind.ROUNDED_RECT -> {
                val inR = min(w, h) / 2f
                val circumR = hypot((w / 2f).toDouble(), (h / 2f).toDouble()).toFloat()
                ShapeGeometryCircles(cx, cy, cx, cy, inR, cx, cy, circumR)
            }
            ShapeKind.DIAMOND, ShapeKind.RHOMBUS -> {
                val rx = w / 2f
                val ry = h / 2f
                val inR = ((rx * ry) / hypot(rx.toDouble(), ry.toDouble()).coerceAtLeast(1.0)).toFloat()
                val circumR = max(rx, ry)
                ShapeGeometryCircles(cx, cy, cx, cy, inR, cx, cy, circumR)
            }
            ShapeKind.PENTAGON, ShapeKind.HEXAGON, ShapeKind.OCTAGON -> {
                val sides = when (shapeKind) {
                    ShapeKind.PENTAGON -> 5
                    ShapeKind.HEXAGON -> 6
                    else -> 8
                }
                val rMin = min(w, h) / 2f
                val rMax = max(w, h) / 2f
                val inR = (rMin * cos(PI / sides)).toFloat()
                ShapeGeometryCircles(cx, cy, cx, cy, inR, cx, cy, rMax)
            }
            ShapeKind.STAR -> {
                val inR = min(w, h) * 0.21f
                val circumR = max(w, h) / 2f
                ShapeGeometryCircles(cx, cy, cx, cy, inR, cx, cy, circumR)
            }
            else -> {
                val inR = min(w, h) / 2f
                val circumR = max(w, h) / 2f
                ShapeGeometryCircles(cx, cy, cx, cy, inR, cx, cy, circumR)
            }
        }
    }

    private fun drawPdfCirclePath(cs: PDPageContentStream, cx: Float, cy: Float, radius: Float) {
        val k = 0.5522848f
        cs.moveTo(cx + radius, cy)
        cs.curveTo(cx + radius, cy + radius * k, cx + radius * k, cy + radius, cx, cy + radius)
        cs.curveTo(cx - radius * k, cy + radius, cx - radius, cy + radius * k, cx - radius, cy)
        cs.curveTo(cx - radius, cy - radius * k, cx - radius * k, cy - radius, cx, cy - radius)
        cs.curveTo(cx + radius * k, cy - radius, cx + radius, cy - radius * k, cx + radius, cy)
        cs.closePath()
    }

    private fun drawShapeContentStream(doc: PDDocument, page: PDPage, ann: PageAnnotation) {
        val pw = page.mediaBox.width
        val ph = page.mediaBox.height
        val x1 = ann.left * pw
        val y1 = (1f - ann.top) * ph
        val x2 = ann.right * pw
        val y2 = (1f - ann.bottom) * ph
        val minX = min(x1, x2)
        val maxX = max(x1, x2)
        val minY = min(y1, y2)
        val maxY = max(y1, y2)
        val w = (maxX - minX).coerceAtLeast(2f)
        val h = (maxY - minY).coerceAtLeast(2f)
        val notePdfName = COSName.getPDFName("NotePDF")

        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
            cs.beginMarkedContent(notePdfName)
            cs.saveGraphicsState()
            val midX = (minX + maxX) / 2f
            val midY = (minY + maxY) / 2f
            if (ann.rotationDeg != 0f) {
                val rad = Math.toRadians(-ann.rotationDeg.toDouble())
                val m = Matrix.getTranslateInstance(midX, midY)
                m.concatenate(Matrix.getRotateInstance(rad, 0f, 0f))
                m.concatenate(Matrix.getTranslateInstance(-midX, -midY))
                cs.transform(m)
            }
            if (ann.flipX || ann.flipY) {
                val mFlip = Matrix.getTranslateInstance(midX, midY)
                mFlip.concatenate(Matrix.getScaleInstance(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f))
                mFlip.concatenate(Matrix.getTranslateInstance(-midX, -midY))
                cs.transform(mFlip)
            }

            val gs = PDExtendedGraphicsState().apply {
                nonStrokingAlphaConstant = (ann.opacity * ann.fillOpacity).coerceIn(0f, 1f)
                strokingAlphaConstant = ann.opacity.coerceIn(0f, 1f)
            }
            cs.setGraphicsStateParameters(gs)
            val r = android.graphics.Color.red(ann.colorArgb) / 255f
            val g = android.graphics.Color.green(ann.colorArgb) / 255f
            val b = android.graphics.Color.blue(ann.colorArgb) / 255f
            val pxStrokePdf = (ann.strokeWidth * (pw / 420f)).coerceAtLeast(0.6f)
            cs.setStrokingColor(r, g, b)
            cs.setLineWidth(pxStrokePdf)
            when (ann.dashStyle) {
                StrokeDashStyle.SOLID -> Unit
                StrokeDashStyle.DASHED -> cs.setLineDashPattern(floatArrayOf(8f, 5f), 0f)
                StrokeDashStyle.DOTTED -> cs.setLineDashPattern(floatArrayOf(2f, 4f), 0f)
            }
            if (ann.fillColorArgb != null && ann.fillOpacity > 0.01f) {
                val fr = android.graphics.Color.red(ann.fillColorArgb) / 255f
                val fg = android.graphics.Color.green(ann.fillColorArgb) / 255f
                val fb = android.graphics.Color.blue(ann.fillColorArgb) / 255f
                cs.setNonStrokingColor(fr, fg, fb)
            }
            val shouldFill = ann.fillColorArgb != null && ann.fillOpacity > 0.01f

            when (ann.shapeKind) {
                ShapeKind.LINE -> {
                    cs.moveTo(x1, y1); cs.lineTo(x2, y2); cs.stroke()
                }
                ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW -> {
                    val arrowLen = (pxStrokePdf * 3.5f).coerceIn(8f, 24f)
                    cs.moveTo(x1, y1); cs.lineTo(x2, y2); cs.stroke()
                    drawArrowHeadPdf(cs, x1, y1, x2, y2, arrowLen)
                    if (ann.shapeKind == ShapeKind.DOUBLE_ARROW) drawArrowHeadPdf(cs, x2, y2, x1, y1, arrowLen)
                }
                ShapeKind.RECTANGLE, ShapeKind.SQUARE -> {
                    cs.addRect(minX, minY, w, h)
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.ROUNDED_RECT, ShapeKind.ROUNDED_SQUARE -> {
                    val cr = min(w, h) * 0.16f
                    val k = 0.5522848f
                    cs.moveTo(minX + cr, minY)
                    cs.lineTo(maxX - cr, minY)
                    cs.curveTo(maxX - cr + cr * k, minY, maxX, minY + cr - cr * k, maxX, minY + cr)
                    cs.lineTo(maxX, maxY - cr)
                    cs.curveTo(maxX, maxY - cr + cr * k, maxX - cr + cr * k, maxY, maxX - cr, maxY)
                    cs.lineTo(minX + cr, maxY)
                    cs.curveTo(minX + cr - cr * k, maxY, minX, maxY - cr + cr * k, minX, maxY - cr)
                    cs.lineTo(minX, minY + cr)
                    cs.curveTo(minX, minY + cr - cr * k, minX + cr - cr * k, minY, minX + cr, minY)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.HEART -> {
                    val cx = (minX + maxX) / 2f
                    val topY = maxY
                    val botY = minY
                    cs.moveTo(cx, botY + h * 0.08f)
                    cs.curveTo(minX - w * 0.05f, minY + h * 0.42f, minX + w * 0.05f, topY + h * 0.04f, cx, minY + h * 0.68f)
                    cs.curveTo(maxX - w * 0.05f, topY + h * 0.04f, maxX + w * 0.05f, minY + h * 0.42f, cx, botY + h * 0.08f)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.CIRCLE, ShapeKind.OVAL -> {
                    val cx = (minX + maxX) / 2f
                    val cy = (minY + maxY) / 2f
                    val rx = w / 2f
                    val ry = h / 2f
                    val k = 0.5522848f
                    cs.moveTo(cx + rx, cy)
                    cs.curveTo(cx + rx, cy + ry * k, cx + rx * k, cy + ry, cx, cy + ry)
                    cs.curveTo(cx - rx * k, cy + ry, cx - rx, cy + ry * k, cx - rx, cy)
                    cs.curveTo(cx - rx, cy - ry * k, cx - rx * k, cy - ry, cx, cy - ry)
                    cs.curveTo(cx + rx * k, cy - ry, cx + rx, cy - ry * k, cx + rx, cy)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.TRIANGLE -> {
                    cs.moveTo((minX + maxX) / 2f, maxY)
                    cs.lineTo(maxX, minY)
                    cs.lineTo(minX, minY)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.DIAMOND -> {
                    val cx = (minX + maxX) / 2f
                    val cy = (minY + maxY) / 2f
                    cs.moveTo(cx, maxY); cs.lineTo(maxX, cy); cs.lineTo(cx, minY); cs.lineTo(minX, cy)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.PENTAGON, ShapeKind.HEXAGON, ShapeKind.OCTAGON -> {
                    val sides = when (ann.shapeKind) {
                        ShapeKind.PENTAGON -> 5
                        ShapeKind.HEXAGON -> 6
                        else -> 8
                    }
                    val cx = (minX + maxX) / 2f
                    val cy = (minY + maxY) / 2f
                    val rx = w / 2f; val ry = h / 2f
                    val rotOffset = if (ann.shapeKind == ShapeKind.OCTAGON) PI / 8.0 else PI / 2.0
                    for (i in 0 until sides) {
                        val a = rotOffset + i * 2.0 * PI / sides
                        val px = cx + (rx * cos(a)).toFloat()
                        val py = cy + (ry * sin(a)).toFloat()
                        if (i == 0) cs.moveTo(px, py) else cs.lineTo(px, py)
                    }
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.RIGHT_TRIANGLE -> {
                    cs.moveTo(minX, maxY); cs.lineTo(maxX, minY); cs.lineTo(minX, minY)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.RHOMBUS -> {
                    val shift = w * 0.28f
                    cs.moveTo(minX + shift, maxY)
                    cs.lineTo(maxX, maxY)
                    cs.lineTo(maxX - shift, minY)
                    cs.lineTo(minX, minY)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.TRAPEZOID -> {
                    val inset = w * 0.18f
                    cs.moveTo(minX + inset, maxY)
                    cs.lineTo(maxX - inset, maxY)
                    cs.lineTo(maxX, minY)
                    cs.lineTo(minX, minY)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.PARALLELOGRAM -> {
                    val shift = w * 0.20f
                    cs.moveTo(minX + shift, maxY)
                    cs.lineTo(maxX, maxY)
                    cs.lineTo(maxX - shift, minY)
                    cs.lineTo(minX, minY)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.CALLOUT -> {
                    val bodyBot = minY + h * 0.22f
                    cs.moveTo(minX, maxY)
                    cs.lineTo(maxX, maxY)
                    cs.lineTo(maxX, bodyBot)
                    cs.lineTo(minX + w * 0.45f, bodyBot)
                    cs.lineTo(minX + w * 0.22f, minY)
                    cs.lineTo(minX + w * 0.26f, bodyBot)
                    cs.lineTo(minX, bodyBot)
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.STAR -> {
                    val cx = (minX + maxX) / 2f
                    val cy = (minY + maxY) / 2f
                    val rx = w / 2f; val ry = h / 2f
                    for (i in 0 until 10) {
                        val rFactor = if (i % 2 == 0) 1f else 0.42f
                        val a = PI / 2.0 + i * PI / 5.0
                        val px = cx + (rx * rFactor * cos(a)).toFloat()
                        val py = cy + (ry * rFactor * sin(a)).toFloat()
                        if (i == 0) cs.moveTo(px, py) else cs.lineTo(px, py)
                    }
                    cs.closePath()
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
                ShapeKind.CURVED_LINE -> {
                    cs.moveTo(minX, minY + h * 0.15f)
                    cs.curveTo(minX + w * 0.3f, maxY, minX + w * 0.7f, minY, maxX, maxY - h * 0.15f)
                    cs.stroke()
                }
                ShapeKind.BRACKET -> {
                    cs.moveTo(maxX - w * 0.15f, maxY)
                    cs.lineTo(minX + w * 0.25f, maxY)
                    cs.lineTo(minX + w * 0.25f, minY)
                    cs.lineTo(maxX - w * 0.15f, minY)
                    cs.stroke()
                }
                ShapeKind.CHECKMARK -> {
                    cs.moveTo(minX + w * 0.15f, minY + h * 0.45f)
                    cs.lineTo(minX + w * 0.42f, minY + h * 0.15f)
                    cs.lineTo(minX + w * 0.88f, minY + h * 0.85f)
                    cs.stroke()
                }
                ShapeKind.CROSS -> {
                    cs.moveTo(minX, minY); cs.lineTo(maxX, maxY); cs.stroke()
                    cs.moveTo(minX, maxY); cs.lineTo(maxX, minY); cs.stroke()
                }
                else -> {
                    cs.addRect(minX, minY, w, h)
                    if (shouldFill) cs.fillAndStroke() else cs.stroke()
                }
            }

            // Geometric overlays: Center point, Incircle, Circumcircle (honoring per-element custom style/color/thickness)
            if (ann.showCenterPoint || ann.showIncircle || ann.showCircumcircle) {
                val geo = computeShapeGeometryCircles(ann.shapeKind, minX, minY, maxX, maxY, yUpPdf = true)
                if (ann.showIncircle && geo.inRadius > 1f) {
                    val col = ann.incircleColorArgb ?: ann.geometryColorArgb ?: ann.colorArgb
                    cs.setStrokingColor(android.graphics.Color.red(col) / 255f, android.graphics.Color.green(col) / 255f, android.graphics.Color.blue(col) / 255f)
                    val ds = if (ann.incircleColorArgb != null || ann.incircleStrokeWidth != null) ann.incircleDashStyle else ann.geometryDashStyle
                    when (ds) {
                        StrokeDashStyle.SOLID -> cs.setLineDashPattern(floatArrayOf(), 0f)
                        StrokeDashStyle.DASHED -> cs.setLineDashPattern(floatArrayOf(5f, 4f), 0f)
                        StrokeDashStyle.DOTTED -> cs.setLineDashPattern(floatArrayOf(1.8f, 3f), 0f)
                    }
                    val lw = ann.incircleStrokeWidth ?: ann.geometryStrokeWidth ?: (ann.strokeWidth * 0.65f)
                    cs.setLineWidth((lw * (pw / 420f)).coerceIn(0.6f, 16f))
                    drawPdfCirclePath(cs, geo.inCenterX, geo.inCenterY, geo.inRadius)
                    cs.stroke()
                }
                if (ann.showCircumcircle && geo.circumRadius > 1f) {
                    val col = ann.circumcircleColorArgb ?: ann.geometryColorArgb ?: ann.colorArgb
                    cs.setStrokingColor(android.graphics.Color.red(col) / 255f, android.graphics.Color.green(col) / 255f, android.graphics.Color.blue(col) / 255f)
                    val ds = if (ann.circumcircleColorArgb != null || ann.circumcircleStrokeWidth != null) ann.circumcircleDashStyle else ann.geometryDashStyle
                    when (ds) {
                        StrokeDashStyle.SOLID -> cs.setLineDashPattern(floatArrayOf(), 0f)
                        StrokeDashStyle.DASHED -> cs.setLineDashPattern(floatArrayOf(5f, 4f), 0f)
                        StrokeDashStyle.DOTTED -> cs.setLineDashPattern(floatArrayOf(1.8f, 3f), 0f)
                    }
                    val lw = ann.circumcircleStrokeWidth ?: ann.geometryStrokeWidth ?: (ann.strokeWidth * 0.65f)
                    cs.setLineWidth((lw * (pw / 420f)).coerceIn(0.6f, 16f))
                    drawPdfCirclePath(cs, geo.circumCenterX, geo.circumCenterY, geo.circumRadius)
                    cs.stroke()
                }
                if (ann.showCenterPoint) {
                    val col = ann.centerPointColorArgb ?: ann.geometryColorArgb ?: ann.colorArgb
                    cs.setNonStrokingColor(android.graphics.Color.red(col) / 255f, android.graphics.Color.green(col) / 255f, android.graphics.Color.blue(col) / 255f)
                    drawPdfCirclePath(cs, geo.cx, geo.cy, 2.8f)
                    cs.fill()
                }
            }

            cs.restoreGraphicsState()
            cs.endMarkedContent()
        }
    }

    private fun drawArrowHeadPdf(cs: PDPageContentStream, x1: Float, y1: Float, x2: Float, y2: Float, len: Float) {
        val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
        val a1 = angle - Math.toRadians(28.0)
        val a2 = angle + Math.toRadians(28.0)
        cs.moveTo(x2, y2)
        cs.lineTo((x2 - len * cos(a1)).toFloat(), (y2 - len * sin(a1)).toFloat())
        cs.moveTo(x2, y2)
        cs.lineTo((x2 - len * cos(a2)).toFloat(), (y2 - len * sin(a2)).toFloat())
        cs.stroke()
    }

    /**
     * Embeds Bengali TTF subset for searchability + draws HarfBuzz-shaped crisp StaticLayout rendering
     * so complex Bengali যুক্তাক্ষর (conjuncts) render 100% accurately in Chrome, Adobe, and Drive.
     */
    private fun drawBengaliTextBoxOntoPage(
        context: Context,
        doc: PDDocument,
        page: PDPage,
        ann: PageAnnotation
    ) {
        if (ann.text.isBlank()) return
        val pw = page.mediaBox.width
        val ph = page.mediaBox.height
        val boxLeft = min(ann.left, ann.right) * pw
        val boxRight = max(ann.left, ann.right) * pw
        val boxTop = (1f - min(ann.top, ann.bottom)) * ph
        val boxBottom = (1f - max(ann.top, ann.bottom)) * ph
        val boxW = (boxRight - boxLeft).coerceAtLeast(10f)
        val boxH = (boxTop - boxBottom).coerceAtLeast(10f)
        val midX = (boxLeft + boxRight) * 0.5f
        val midY = (boxBottom + boxTop) * 0.5f
        val notePdfName = COSName.getPDFName("NotePDF")

        // Optional background, text highlight, and border
        if (ann.boxBgColorArgb != null || ann.boxBorderColorArgb != null || ann.textHighlightColorArgb != null) {
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.beginMarkedContent(notePdfName)
                cs.saveGraphicsState()
                if (ann.rotationDeg != 0f) {
                    val m = Matrix.getTranslateInstance(midX, midY)
                    m.concatenate(Matrix.getRotateInstance(Math.toRadians(-ann.rotationDeg.toDouble()), 0f, 0f))
                    m.concatenate(Matrix.getTranslateInstance(-midX, -midY))
                    cs.transform(m)
                }
                val gs = PDExtendedGraphicsState().apply {
                    nonStrokingAlphaConstant = (ann.opacity * ann.boxBgOpacity).coerceIn(0f, 1f)
                    strokingAlphaConstant = ann.opacity.coerceIn(0f, 1f)
                }
                cs.setGraphicsStateParameters(gs)
                (ann.boxBgColorArgb ?: ann.textHighlightColorArgb)?.let { bg ->
                    cs.setNonStrokingColor(
                        android.graphics.Color.red(bg) / 255f,
                        android.graphics.Color.green(bg) / 255f,
                        android.graphics.Color.blue(bg) / 255f
                    )
                    cs.addRect(boxLeft, boxBottom, boxW, boxH)
                    cs.fill()
                }
                ann.boxBorderColorArgb?.let { br ->
                    cs.setStrokingColor(
                        android.graphics.Color.red(br) / 255f,
                        android.graphics.Color.green(br) / 255f,
                        android.graphics.Color.blue(br) / 255f
                    )
                    cs.setLineWidth((ann.boxBorderWidth.coerceIn(0.5f, 10f) * (pw / 420f)).coerceAtLeast(0.8f))
                    cs.addRect(boxLeft, boxBottom, boxW, boxH)
                    cs.stroke()
                }
                cs.restoreGraphicsState()
                cs.endMarkedContent()
            }
        }

        val scaledFontSize = (ann.fontSizeSp.coerceIn(4f, 140f) * (pw / 380f)).coerceIn(4f, 600f)

        // 1. Subset-embed invisible selectable text layer (PDF RenderingMode.NEITHER = mode 3)
        runCatching {
            val fontRes = when (ann.fontChoice) {
                TextFontChoice.HIND_SILIGURI -> R.font.hind_siliguri
                TextFontChoice.JETBRAINS_MONO -> R.font.jetbrains_mono
                TextFontChoice.PLUS_JAKARTA_SANS, TextFontChoice.ARIAL_SANS -> R.font.plus_jakarta_sans
                else -> R.font.noto_sans_bengali
            }
            val pdFont = context.resources.openRawResource(fontRes).use { PDType0Font.load(doc, it, true) }
            val leading = scaledFontSize * 1.25f
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.beginMarkedContent(notePdfName)
                cs.beginText()
                cs.setRenderingMode(RenderingMode.NEITHER)
                cs.setFont(pdFont, scaledFontSize)
                cs.setLeading(leading)
                cs.newLineAtOffset(boxLeft + 2f, boxTop - scaledFontSize)
                val lines = ann.text.split("\n")
                lines.forEachIndexed { idx, rawLine ->
                    val safeLine = rawLine.filter { pdFont.hasGlyphSafe(it) }
                    if (safeLine.isNotEmpty()) cs.showText(safeLine)
                    if (idx < lines.lastIndex) cs.newLine()
                }
                cs.endText()
                cs.endMarkedContent()
            }
        }

        // 2. HarfBuzz-shaped crisp text image overlay matching AnnotationCanvas (w / 380f & clipRect)
        val padX = (4f * (pw / 1080f)).coerceIn(1f, 8f)
        val padY = (3f * (pw / 1080f)).coerceIn(0.8f, 6f)
        val innerW = (boxW - padX * 2f).coerceAtLeast(8f)
        val renderScale = 2.5f
        val bmp = renderBengaliTextBitmap(
            context = context,
            text = ann.text,
            textSizePx = scaledFontSize * renderScale,
            colorArgb = ann.colorArgb,
            widthPx = (innerW * renderScale).toInt().coerceIn(32, 2200),
            fontChoice = ann.fontChoice,
            bold = ann.isBold,
            italic = ann.isItalic,
            underline = ann.isUnderline,
            align = ann.textAlign,
            textHighlightColorArgb = ann.textHighlightColorArgb
        )
        val pdImg = LosslessFactory.createFromImage(doc, bmp)
        val drawH = innerW * (bmp.height.toFloat() / bmp.width.toFloat())
        val innerH = (boxH - padY * 2f).coerceAtLeast(8f)
        val textDrawY = when (ann.textVerticalAlign) {
            TextVerticalAlign.TOP -> boxTop - padY - drawH
            TextVerticalAlign.MIDDLE -> if (drawH >= innerH) boxTop - padY - drawH else (boxBottom + boxTop) * 0.5f - drawH * 0.5f
            TextVerticalAlign.BOTTOM -> if (drawH >= innerH) boxTop - padY - drawH else boxBottom + padY
        }
        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
            cs.beginMarkedContent(notePdfName)
            cs.saveGraphicsState()
            if (ann.rotationDeg != 0f) {
                val m = Matrix.getTranslateInstance(midX, midY)
                m.concatenate(Matrix.getRotateInstance(Math.toRadians(-ann.rotationDeg.toDouble()), 0f, 0f))
                m.concatenate(Matrix.getTranslateInstance(-midX, -midY))
                cs.transform(m)
            }
            val gs = PDExtendedGraphicsState().apply {
                nonStrokingAlphaConstant = ann.opacity.coerceIn(0.05f, 1f)
            }
            cs.setGraphicsStateParameters(gs)
            cs.addRect(boxLeft, boxBottom, boxW, boxH)
            cs.clip()
            cs.drawImage(pdImg, boxLeft + padX, textDrawY, innerW, drawH)
            cs.restoreGraphicsState()
            cs.endMarkedContent()
        }
        bmp.recycle()
    }

    private fun PDType0Font.hasGlyphSafe(ch: Char): Boolean {
        return runCatching { encode(ch.toString()); true }.getOrDefault(false)
    }

    private fun embedHiddenSearchableLines(
        cs: PDPageContentStream,
        lines: List<String>,
        bengaliFont: PDType0Font?,
        latinFont: PDType0Font?,
        startX: Float,
        startY: Float,
        minY: Float,
        lineStep: Float,
        fontSize: Float
    ) {
        if (bengaliFont == null && latinFont == null) return
        var y = startY
        for (rawLine in lines) {
            if (y <= minY) break
            val line = rawLine.take(180).trim()
            if (line.isEmpty()) continue

            // Split line into contiguous runs encodable by either latinFont or bengaliFont
            val runs = ArrayList<Pair<PDType0Font, String>>()
            val buf = StringBuilder()
            var activeFont: PDType0Font? = null
            for (ch in line) {
                if (ch.isISOControl() && ch != '\t') continue
                val isBnChar = ch.code in 0x0980..0x09FF
                val chosen: PDType0Font? = when {
                    isBnChar && bengaliFont?.hasGlyphSafe(ch) == true -> bengaliFont
                    !isBnChar && latinFont?.hasGlyphSafe(ch) == true -> latinFont
                    bengaliFont?.hasGlyphSafe(ch) == true -> bengaliFont
                    latinFont?.hasGlyphSafe(ch) == true -> latinFont
                    else -> null
                }
                if (chosen == null) continue
                if (chosen !== activeFont && buf.isNotEmpty()) {
                    activeFont?.let { runs.add(it to buf.toString()) }
                    buf.setLength(0)
                }
                activeFont = chosen
                buf.append(ch)
            }
            if (buf.isNotEmpty()) {
                activeFont?.let { runs.add(it to buf.toString()) }
            }
            if (runs.isEmpty()) continue

            runCatching {
                cs.beginText()
                var ended = false
                try {
                    cs.setRenderingMode(RenderingMode.NEITHER)
                    cs.newLineAtOffset(startX, y)
                    for ((runFont, textChunk) in runs) {
                        cs.setFont(runFont, fontSize)
                        cs.showText(textChunk)
                    }
                    cs.endText()
                    ended = true
                } finally {
                    if (!ended) runCatching { cs.endText() }
                }
            }
            y -= lineStep
        }
    }

    private fun cropBitmapNormalized(src: Bitmap, ann: PageAnnotation): Bitmap {
        val cl = ann.cropLeft.coerceIn(0f, 0.95f)
        val ct = ann.cropTop.coerceIn(0f, 0.95f)
        val cr = ann.cropRight.coerceIn(cl + 0.05f, 1f)
        val cb = ann.cropBottom.coerceIn(ct + 0.05f, 1f)
        if (cl <= 0.005f && ct <= 0.005f && cr >= 0.995f && cb >= 0.995f) return src
        val x = (cl * src.width).toInt().coerceIn(0, src.width - 1)
        val y = (ct * src.height).toInt().coerceIn(0, src.height - 1)
        val cw = ((cr - cl) * src.width).toInt().coerceIn(1, src.width - x)
        val ch = ((cb - ct) * src.height).toInt().coerceIn(1, src.height - y)
        return Bitmap.createBitmap(src, x, y, cw, ch)
    }

    fun buildProImageColorFilter(ann: PageAnnotation): android.graphics.ColorMatrixColorFilter? {
        val isDefault = ann.imageFilterName == "NONE" &&
            kotlin.math.abs(ann.imageBrightness) < 0.01f &&
            kotlin.math.abs(ann.imageContrast - 1f) < 0.01f &&
            kotlin.math.abs(ann.imageSaturation - 1f) < 0.01f &&
            kotlin.math.abs(ann.imageSharpness) < 0.01f
        if (isDefault) return null
        val effBr = ann.imageBrightness + when (ann.imageFilterName) {
            "DOC_SCAN" -> 0.14f
            "VIVID" -> 0.04f
            else -> 0f
        }
        val effCo = (ann.imageContrast * when (ann.imageFilterName) {
            "DOC_SCAN" -> 1.48f
            "VIVID" -> 1.15f
            "BW" -> 1.12f
            else -> 1f
        } + ann.imageSharpness * 0.25f).coerceIn(0.4f, 2.5f)
        val effSat = when (ann.imageFilterName) {
            "BW" -> 0f
            "DOC_SCAN" -> 0.12f
            "VIVID" -> (ann.imageSaturation * 1.4f).coerceAtMost(2f)
            else -> ann.imageSaturation
        }
        val cm = android.graphics.ColorMatrix().apply { setSaturation(effSat) }
        val brShift = effBr * 255f
        val offset = (1f - effCo) * 128f + brShift
        cm.postConcat(
            android.graphics.ColorMatrix(
                floatArrayOf(
                    effCo, 0f, 0f, 0f, offset,
                    0f, effCo, 0f, 0f, offset,
                    0f, 0f, effCo, 0f, offset,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        return android.graphics.ColorMatrixColorFilter(cm)
    }

    private fun renderProImageBitmap(src: Bitmap, ann: PageAnnotation, destW: Float, destH: Float): Bitmap {
        val cropped = cropBitmapNormalized(src, ann)
        val filter = buildProImageColorFilter(ann)
        val hasFrameOrAdjust = filter != null ||
            kotlin.math.abs(ann.imageStraightenDeg) > 0.05f ||
            ann.imageCornerRadiusDp > 0.5f ||
            ann.imageBorderWidthDp > 0.2f
        if (!hasFrameOrAdjust) return cropped

        val targetW = cropped.width.coerceIn(32, 2000)
        val targetH = cropped.height.coerceIn(32, 2000)
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val rect = android.graphics.RectF(0f, 0f, targetW.toFloat(), targetH.toFloat())
        val scaleFactor = if (destW > 1f) targetW / destW else 2f
        val cornerPx = (ann.imageCornerRadiusDp * scaleFactor).coerceIn(0f, min(targetW, targetH) * 0.48f)
        val borderPx = (ann.imageBorderWidthDp * scaleFactor).coerceIn(0f, min(targetW, targetH) * 0.18f)

        canvas.save()
        if (cornerPx > 0.5f) {
            val clipPath = android.graphics.Path().apply {
                addRoundRect(rect, cornerPx, cornerPx, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
        }
        if (kotlin.math.abs(ann.imageStraightenDeg) > 0.05f) {
            canvas.rotate(ann.imageStraightenDeg, targetW * 0.5f, targetH * 0.5f)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = filter
        }
        canvas.drawBitmap(cropped, null, rect, paint)
        canvas.restore()

        if (borderPx > 0.5f) {
            val halfB = borderPx * 0.5f
            val borderRect = android.graphics.RectF(halfB, halfB, targetW - halfB, targetH - halfB)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderPx
                color = ann.imageBorderColorArgb
            }
            if (cornerPx > 0.5f) {
                canvas.drawRoundRect(borderRect, (cornerPx - halfB).coerceAtLeast(0f), (cornerPx - halfB).coerceAtLeast(0f), borderPaint)
            } else {
                canvas.drawRect(borderRect, borderPaint)
            }
        }
        if (cropped !== src) cropped.recycle()
        return out
    }

    private fun drawVisualAssetOntoPage(context: Context, doc: PDDocument, page: PDPage, ann: PageAnnotation) {
        val pw = page.mediaBox.width
        val ph = page.mediaBox.height
        val left = min(ann.left, ann.right) * pw
        val right = max(ann.left, ann.right) * pw
        val top = (1f - min(ann.top, ann.bottom)) * ph
        val bottom = (1f - max(ann.top, ann.bottom)) * ph
        val w = (right - left).coerceAtLeast(24f)
        val h = (top - bottom).coerceAtLeast(24f)

        val rawBmp: Bitmap? = when (ann.type) {
            AnnotationType.IMAGE -> ann.mediaPath?.let { decodeSampledBitmap(it, 2400) }
            AnnotationType.SIGNATURE -> renderSignatureBitmap(ann)
            AnnotationType.STAMP -> renderStampBitmap(context, ann)
            AnnotationType.STICKER -> renderStickerBitmap(ann)
            AnnotationType.VOICE_NOTE -> renderVoiceNoteBadgeBitmap(ann)
            AnnotationType.RESOURCE_OBJECT -> ResourceLibraryRenderer.renderToBitmap(ann.resourceId ?: "chem.beaker", 512, ann.colorArgb)
            else -> null
        }

        if (rawBmp != null) {
            val bmp = if (ann.type == AnnotationType.IMAGE) renderProImageBitmap(rawBmp, ann, w, h) else rawBmp
            val pdImg = LosslessFactory.createFromImage(doc, bmp)
            val midX = left + w / 2f
            val midY = bottom + h / 2f
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.beginMarkedContent(COSName.getPDFName("NotePDF"))
                cs.saveGraphicsState()
                if (ann.opacity < 0.995f) {
                    val gs = PDExtendedGraphicsState().apply {
                        nonStrokingAlphaConstant = ann.opacity.coerceIn(0.05f, 1f)
                    }
                    cs.setGraphicsStateParameters(gs)
                }
                if (ann.rotationDeg != 0f) {
                    val m = Matrix.getTranslateInstance(midX, midY)
                    m.concatenate(Matrix.getRotateInstance(Math.toRadians(-ann.rotationDeg.toDouble()), 0f, 0f))
                    m.concatenate(Matrix.getTranslateInstance(-midX, -midY))
                    cs.transform(m)
                }
                if (ann.flipX || ann.flipY) {
                    val mf = Matrix.getTranslateInstance(midX, midY)
                    mf.concatenate(Matrix.getScaleInstance(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f))
                    mf.concatenate(Matrix.getTranslateInstance(-midX, -midY))
                    cs.transform(mf)
                }
                cs.drawImage(pdImg, left, bottom, w, h)
                cs.restoreGraphicsState()
                cs.endMarkedContent()
            }
            if (bmp !== rawBmp) bmp.recycle()
            rawBmp.recycle()
        }
    }

    private fun renderBengaliTextBitmap(
        context: Context,
        text: String,
        textSizePx: Float,
        colorArgb: Int,
        widthPx: Int,
        fontChoice: TextFontChoice,
        bold: Boolean,
        italic: Boolean,
        underline: Boolean,
        align: TextAlignChoice,
        textHighlightColorArgb: Int? = null
    ): Bitmap {
        val baseTf = if (fontChoice == TextFontChoice.ARIAL_SANS) {
            Typeface.SANS_SERIF
        } else {
            val fontRes = when (fontChoice) {
                TextFontChoice.HIND_SILIGURI -> R.font.hind_siliguri
                TextFontChoice.PLUS_JAKARTA_SANS -> R.font.plus_jakarta_sans
                TextFontChoice.JETBRAINS_MONO -> R.font.jetbrains_mono
                else -> R.font.noto_sans_bengali
            }
            runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull() ?: Typeface.DEFAULT
        }
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            textSize = textSizePx
            typeface = Typeface.create(baseTf, style)
            isUnderlineText = underline
        }
        val alignment = when (align) {
            TextAlignChoice.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignChoice.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
            TextAlignChoice.LEFT -> Layout.Alignment.ALIGN_NORMAL
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, widthPx)
            .setAlignment(alignment)
            .setIncludePad(true)
            .build()
        val bmp = Bitmap.createBitmap(widthPx, layout.height.coerceAtLeast(16), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (textHighlightColorArgb != null) {
            canvas.drawColor(textHighlightColorArgb)
        }
        layout.draw(canvas)
        return bmp
    }

    private fun renderSignatureBitmap(ann: PageAnnotation): Bitmap {
        val bmp = Bitmap.createBitmap(420, 180, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (!ann.mediaPath.isNullOrBlank()) {
            decodeSampledBitmap(ann.mediaPath, 1024)?.let { loaded ->
                val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (ann.opacity.coerceIn(0.1f, 1f) * 255f).roundToInt().coerceIn(20, 255)
                }
                canvas.drawBitmap(loaded, null, android.graphics.Rect(0, 0, 420, 180), imgPaint)
                loaded.recycle()
                return bmp
            }
        }
        val safeStroke = (ann.strokeWidth * 1.4f).coerceIn(2.2f, 22f)
        val pad = (safeStroke * 0.7f + 12f).coerceIn(14f, 34f)
        val innerW = (420f - pad * 2f).coerceAtLeast(40f)
        val innerH = (180f - pad * 2f).coerceAtLeast(30f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ann.colorArgb
            alpha = (ann.opacity.coerceIn(0.1f, 1f) * 255f).roundToInt().coerceIn(20, 255)
            strokeWidth = safeStroke
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        if (ann.points.size >= 2) {
            val path = Path()
            val minX = ann.points.minOf { it.x }
            val maxX = ann.points.maxOf { it.x }.coerceAtLeast(minX + 0.01f)
            val minY = ann.points.minOf { it.y }
            val maxY = ann.points.maxOf { it.y }.coerceAtLeast(minY + 0.01f)
            val firstX = ((ann.points[0].x - minX) / (maxX - minX)) * innerW + pad
            val firstY = ((ann.points[0].y - minY) / (maxY - minY)) * innerH + pad
            path.moveTo(firstX, firstY)
            for (i in 1 until ann.points.size - 1) {
                val cx = ((ann.points[i].x - minX) / (maxX - minX)) * innerW + pad
                val cy = ((ann.points[i].y - minY) / (maxY - minY)) * innerH + pad
                val nx = ((ann.points[i + 1].x - minX) / (maxX - minX)) * innerW + pad
                val ny = ((ann.points[i + 1].y - minY) / (maxY - minY)) * innerH + pad
                path.quadTo(cx, cy, (cx + nx) * 0.5f, (cy + ny) * 0.5f)
            }
            val last = ann.points.last()
            path.lineTo(
                ((last.x - minX) / (maxX - minX)) * innerW + pad,
                ((last.y - minY) / (maxY - minY)) * innerH + pad
            )
            canvas.drawPath(path, paint)
        }
        return bmp
    }

    private fun renderStampBitmap(context: Context, ann: PageAnnotation): Bitmap {
        val label = when (ann.stampKind) {
            StampKind.APPROVED -> "APPROVED"
            StampKind.DRAFT -> "DRAFT"
            StampKind.CONFIDENTIAL -> "CONFIDENTIAL"
            StampKind.IMPORTANT -> "IMPORTANT"
            StampKind.DATE -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            null -> ann.text.ifBlank { "STAMP" }
        }
        val bmp = Bitmap.createBitmap(420, 130, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val baseAlpha = (ann.opacity.coerceIn(0.1f, 1f) * 255f).roundToInt().coerceIn(20, 255)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ann.colorArgb
            alpha = (ann.opacity * 0.14f * 255f).roundToInt().coerceIn(8, 90)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(10f, 10f, 410f, 120f, 18f, 18f, fillPaint)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ann.colorArgb
            alpha = baseAlpha
            style = Paint.Style.STROKE
            strokeWidth = (ann.strokeWidth * 1.15f).coerceIn(2f, 22f)
        }
        canvas.drawRoundRect(10f, 10f, 410f, 120f, 18f, 18f, paint)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ann.colorArgb
            alpha = baseAlpha
            textSize = 44f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = tp.fontMetrics
        val baselineY = 65f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(label, 210f, baselineY, tp)
        return bmp
    }

    private fun renderStickerBitmap(ann: PageAnnotation): Bitmap {
        val textVal = ann.text.ifBlank { "★" }
        val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val fontPx = if (textVal.length > 3) 56f else 124f
        val hasTint = (ann.colorArgb ushr 24) != 0
        val alphaInt = (ann.opacity.coerceIn(0.1f, 1f) * 255f).roundToInt().coerceIn(20, 255)
        val opaqueColor = ann.colorArgb or (0xFF shl 24)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = fontPx
            color = if (hasTint) opaqueColor else android.graphics.Color.BLACK
            alpha = if (hasTint) 255 else alphaInt
            isFakeBoldText = true
        }
        val layout = StaticLayout.Builder.obtain(textVal, 0, textVal.length, tp, 184)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()
        val drawTop = ((200f - layout.height) * 0.5f).coerceAtLeast(0f)
        if (hasTint) {
            val layerPaint = Paint().apply {
                alpha = alphaInt
                colorFilter = PorterDuffColorFilter(opaqueColor, PorterDuff.Mode.SRC_IN)
            }
            val saveId = canvas.saveLayer(0f, 0f, 200f, 200f, layerPaint)
            canvas.translate(8f, drawTop)
            layout.draw(canvas)
            canvas.restoreToCount(saveId)
        } else {
            canvas.save()
            canvas.translate(8f, drawTop)
            layout.draw(canvas)
            canvas.restore()
        }
        return bmp
    }

    private fun renderVoiceNoteBadgeBitmap(ann: PageAnnotation): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ann.colorArgb
            style = Paint.Style.FILL
        }
        canvas.drawCircle(64f, 64f, 56f, bg)
        val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawRoundRect(52f, 30f, 76f, 70f, 12f, 12f, fg)
        fg.style = Paint.Style.STROKE
        canvas.drawArc(40f, 42f, 88f, 84f, 0f, 180f, false, fg)
        canvas.drawLine(64f, 84f, 64f, 98f, fg)
        canvas.drawLine(48f, 98f, 80f, 98f, fg)
        return bmp
    }

    private fun toPdColor(argb: Int): com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor {
        val r = android.graphics.Color.red(argb) / 255f
        val g = android.graphics.Color.green(argb) / 255f
        val b = android.graphics.Color.blue(argb) / 255f
        return com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor(
            floatArrayOf(r, g, b),
            com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB.INSTANCE
        )
    }

    private fun toPdRect(ann: PageAnnotation, pw: Float, ph: Float): PDRectangle {
        val minX = min(ann.left, ann.right) * pw
        val maxX = max(ann.left, ann.right) * pw
        val minY = (1f - max(ann.top, ann.bottom)) * ph
        val maxY = (1f - min(ann.top, ann.bottom)) * ph
        return PDRectangle(minX, minY, (maxX - minX).coerceAtLeast(16f), (maxY - minY).coerceAtLeast(16f))
    }

    // --- Page Operations (Section 6, 16, 20) ---

    suspend fun applyPageOrderAndEdits(
        file: File,
        newOrderIndices: List<Int>,
        rotationsAdded: Map<Int, Int> = emptyMap()
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("reorder_", ".pdf", file.parentFile)
            loadPdfDocument(file).use { srcDoc ->
                PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { dstDoc ->
                    dstDoc.documentInformation = srcDoc.documentInformation
                    newOrderIndices.forEachIndexed { newIdx, oldIdx ->
                        if (oldIdx in 0 until srcDoc.numberOfPages) {
                            val imported = dstDoc.importPage(srcDoc.getPage(oldIdx))
                            val addRot = rotationsAdded[newIdx] ?: 0
                            if (addRot != 0) {
                                imported.rotation = (imported.rotation + addRot) % 360
                            }
                        }
                    }
                    dstDoc.save(temp)
                }
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun insertBlankPageAt(
        file: File,
        insertAt: Int,
        template: PageTemplate,
        size: PageSizeOption = PageSizeOption.A4,
        orientation: PageOrientation = PageOrientation.PORTRAIT,
        bgColorArgb: Int? = null,
        useExplicitSize: Boolean = false,
        customWidthPt: Float? = null,
        customHeightPt: Float? = null
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("addpage_", ".pdf", file.parentFile)
            val effectiveColor = bgColorArgb?.takeIf { it != 0xFFFFFFFF.toInt() }
            loadPdfDocument(file).use { srcDoc ->
                PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { dstDoc ->
                    dstDoc.documentInformation = srcDoc.documentInformation
                    val refBox = if (useExplicitSize || srcDoc.numberOfPages == 0) {
                        pageRectFor(size, orientation, customWidthPt, customHeightPt)
                    } else {
                        srcDoc.getPage(0).mediaBox
                    }
                    val safeInsert = insertAt.coerceIn(0, srcDoc.numberOfPages)
                    for (i in 0 until srcDoc.numberOfPages) {
                        if (i == safeInsert) {
                            val blank = PDPage(refBox)
                            dstDoc.addPage(blank)
                            drawPageTemplate(dstDoc, blank, template, effectiveColor)
                        }
                        dstDoc.importPage(srcDoc.getPage(i))
                    }
                    if (safeInsert == srcDoc.numberOfPages) {
                        val blank = PDPage(refBox)
                        dstDoc.addPage(blank)
                        drawPageTemplate(dstDoc, blank, template, effectiveColor)
                    }
                    dstDoc.save(temp)
                }
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun updateEmbeddedPageLayout(file: File, layout: PageLayoutConfig): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("layout_", ".pdf", file.parentFile)
            loadPdfDocument(file).use { doc ->
                val info = doc.documentInformation
                val existing = info.getCustomMetadataValue(META_KEY)?.takeIf { it.isNotBlank() }?.let { raw ->
                    runCatching { json.decodeFromString<EmbeddedMetadataPayload>(raw) }.getOrNull()
                } ?: EmbeddedMetadataPayload()
                info.setCustomMetadataValue(META_KEY, json.encodeToString(existing.copy(pageLayout = layout)))
                doc.documentInformation = info
                doc.save(temp)
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun writeEmbeddedMetadata(file: File, payload: EmbeddedMetadataPayload): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("meta_", ".pdf", file.parentFile)
            loadPdfDocument(file).use { doc ->
                val info = doc.documentInformation
                info.setCustomMetadataValue(META_KEY, json.encodeToString(payload))
                doc.documentInformation = info
                doc.save(temp)
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun updateDocumentCoverStyle(
        context: Context,
        file: File,
        title: String,
        coverStyle: NotebookCoverStyle
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (coverStyle == NotebookCoverStyle.NONE) return@withContext true
            val temp = File.createTempFile("cover_", ".pdf", file.parentFile)
            loadPdfDocument(file).use { srcDoc ->
                val rect = if (srcDoc.numberOfPages > 0) srcDoc.getPage(0).mediaBox else PDRectangle.A4
                PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { dstDoc ->
                    dstDoc.documentInformation = srcDoc.documentInformation
                    val coverPage = PDPage(rect)
                    dstDoc.addPage(coverPage)
                    drawNotebookCover(context, dstDoc, coverPage, title, coverStyle)
                    for (i in 0 until srcDoc.numberOfPages) {
                        dstDoc.importPage(srcDoc.getPage(i))
                    }
                    dstDoc.save(temp)
                }
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun exportPdfCopy(
        context: Context,
        sourceFile: File,
        annotations: List<PageAnnotation>,
        pageBackgrounds: Map<Int, PageBackgroundSpec>,
        includeAnnotations: Boolean,
        outFile: File,
        uniformWidth: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val flattenedTemp = File.createTempFile("exp_flat_", ".pdf", context.cacheDir)
            try {
                loadPdfDocument(sourceFile).use { doc ->
                    for (pageIndex in 0 until doc.numberOfPages) {
                        val page = doc.getPage(pageIndex)
                        stripNotePdfMarkedContentFromPage(doc, page)
                        val existing = page.annotations.filterNot {
                            it.annotationName?.startsWith("notepdf_") == true
                        }.toMutableList()
                        page.annotations = existing
                        if (includeAnnotations) {
                            val bgSpec = pageBackgrounds[pageIndex]
                            if (bgSpec != null && bgSpec.kind != PageBackgroundKind.NONE) {
                                flattenBackgroundSpecOntoPage(context, doc, page, bgSpec)
                            }
                            val pageAnns = annotations.filter { it.pageIndex == pageIndex }
                            if (pageAnns.isNotEmpty()) {
                                embedStandardAnnotationsAndAppearances(context, doc, page, pageAnns)
                            }
                        }
                    }
                    val info = doc.documentInformation
                    if (includeAnnotations) {
                        val existing = info.getCustomMetadataValue(META_KEY)?.takeIf { it.isNotBlank() }?.let { raw ->
                            runCatching { json.decodeFromString<EmbeddedMetadataPayload>(raw) }.getOrNull()
                        }
                        info.setCustomMetadataValue(
                            META_KEY,
                            json.encodeToString(EmbeddedMetadataPayload(2, annotations, pageBackgrounds, existing?.pageLayout))
                        )
                    } else {
                        info.setCustomMetadataValue(META_KEY, "")
                    }
                    doc.documentInformation = info
                    outFile.parentFile?.mkdirs()

                    // Problem #06: Uniform Width Normalization (W_max) when mixed page sizes/orientations exist
                    val shouldNormalize = uniformWidth && doc.numberOfPages > 1 && run {
                        val widths = (0 until doc.numberOfPages).map { idx ->
                            val pg = doc.getPage(idx)
                            val b = pg.cropBox ?: pg.mediaBox
                            val r = ((pg.rotation % 360) + 360) % 360
                            if (r == 90 || r == 270) b.height else b.width
                        }
                        (widths.maxOrNull() ?: 0f) - (widths.minOrNull() ?: 0f) > 1.0f
                    }
                    if (!shouldNormalize) {
                        doc.save(outFile)
                        return@runCatching outFile.exists() && outFile.length() > 0L
                    }
                    doc.save(flattenedTemp)
                }

                // Second pass: load flattened PDF and scale every page uniformly to W_max keeping 100% aspect ratio
                loadPdfDocument(flattenedTemp).use { srcDoc ->
                    val wMax = (0 until srcDoc.numberOfPages).maxOf { idx ->
                        val pg = srcDoc.getPage(idx)
                        val b = pg.cropBox ?: pg.mediaBox
                        val r = ((pg.rotation % 360) + 360) % 360
                        (if (r == 90 || r == 270) b.height else b.width).coerceAtLeast(72f)
                    }
                    PDDocument().use { dstDoc ->
                        dstDoc.documentInformation = srcDoc.documentInformation
                        val layerUtil = LayerUtility(dstDoc)
                        for (idx in 0 until srcDoc.numberOfPages) {
                            val srcPage = srcDoc.getPage(idx)
                            val box = srcPage.cropBox ?: srcPage.mediaBox
                            val rawW = box.width.coerceAtLeast(72f)
                            val rawH = box.height.coerceAtLeast(72f)
                            val rot = ((srcPage.rotation % 360) + 360) % 360
                            val visW = if (rot == 90 || rot == 270) rawH else rawW
                            val visH = if (rot == 90 || rot == 270) rawW else rawH
                            val s = wMax / visW
                            val outW = wMax
                            val outH = visH * s

                            val dstPage = PDPage(PDRectangle(outW, outH))
                            dstDoc.addPage(dstPage)

                            val importedOk = runCatching {
                                val form = layerUtil.importPageAsForm(srcDoc, srcPage)
                                PDPageContentStream(dstDoc, dstPage).use { cs ->
                                    cs.transform(Matrix.getScaleInstance(s, s))
                                    when (rot) {
                                        90 -> cs.transform(Matrix(0f, -1f, 1f, 0f, 0f, rawW))
                                        180 -> cs.transform(Matrix(-1f, 0f, 0f, -1f, rawW, rawH))
                                        270 -> cs.transform(Matrix(0f, 1f, -1f, 0f, rawH, 0f))
                                    }
                                    cs.transform(Matrix.getTranslateInstance(-box.lowerLeftX, -box.lowerLeftY))
                                    cs.drawForm(form)
                                }
                                true
                            }.getOrDefault(false)

                            if (!importedOk) {
                                dstDoc.importPage(srcPage)
                            } else if (srcPage.annotations.isNotEmpty()) {
                                val clonedAnns = dstDoc.getPage(dstDoc.numberOfPages - 1).annotations
                                srcPage.annotations.forEach { srcAnn ->
                                    runCatching {
                                        val r = srcAnn.rectangle ?: return@runCatching
                                        val transformed = when (rot) {
                                            90 -> PDRectangle(
                                                (r.lowerLeftY - box.lowerLeftY) * s,
                                                (rawW - (r.upperRightX - box.lowerLeftX)) * s,
                                                r.height * s,
                                                r.width * s
                                            )
                                            180 -> PDRectangle(
                                                (rawW - (r.upperRightX - box.lowerLeftX)) * s,
                                                (rawH - (r.upperRightY - box.lowerLeftY)) * s,
                                                r.width * s,
                                                r.height * s
                                            )
                                            270 -> PDRectangle(
                                                (rawH - (r.upperRightY - box.lowerLeftY)) * s,
                                                (r.lowerLeftX - box.lowerLeftX) * s,
                                                r.height * s,
                                                r.width * s
                                            )
                                            else -> PDRectangle(
                                                (r.lowerLeftX - box.lowerLeftX) * s,
                                                (r.lowerLeftY - box.lowerLeftY) * s,
                                                r.width * s,
                                                r.height * s
                                            )
                                        }
                                        srcAnn.rectangle = transformed
                                        clonedAnns.add(srcAnn)
                                    }
                                }
                            }
                        }
                        dstDoc.save(outFile)
                    }
                }
                outFile.exists() && outFile.length() > 0L
            } finally {
                runCatching { flattenedTemp.delete() }
            }
        }.getOrDefault(false)
    }

    suspend fun writeFilesIntoTreeUri(
        context: Context,
        treeUri: Uri,
        files: List<File>,
        mimeType: String = "image/png"
    ): Int = withContext(Dispatchers.IO) {
        val dir = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull() ?: return@withContext 0
        var count = 0
        files.forEach { src ->
            runCatching {
                dir.findFile(src.name)?.delete()
                val created = dir.createFile(mimeType, src.name.substringBeforeLast('.'))
                if (created != null) {
                    context.contentResolver.openOutputStream(created.uri)?.use { out ->
                        FileInputStream(src).use { input -> input.copyTo(out) }
                        out.flush()
                    }
                    count++
                }
            }
        }
        count
    }

    suspend fun cropPage(file: File, pageIndex: Int, marginPercent: Float): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("crop_", ".pdf", file.parentFile)
            loadPdfDocument(file).use { doc ->
                if (pageIndex in 0 until doc.numberOfPages) {
                    val page = doc.getPage(pageIndex)
                    val box = page.cropBox ?: page.mediaBox
                    val dx = box.width * marginPercent.coerceIn(0f, 0.25f)
                    val dy = box.height * marginPercent.coerceIn(0f, 0.25f)
                    page.cropBox = PDRectangle(box.lowerLeftX + dx, box.lowerLeftY + dy, box.width - 2 * dx, box.height - 2 * dy)
                }
                doc.save(temp)
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    @SuppressLint("ResourceType")
    suspend fun applyPageDecoration(
        context: Context,
        file: File,
        addPageNumbers: Boolean,
        headerText: String,
        footerText: String,
        watermarkText: String,
        bgColorArgb: Int?
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("decor_", ".pdf", file.parentFile)
            loadPdfDocument(file).use { doc ->
                val font = context.resources.openRawResource(R.font.noto_sans_bengali).use {
                    PDType0Font.load(doc, it, true)
                }
                for (i in 0 until doc.numberOfPages) {
                    val page = doc.getPage(i)
                    if (bgColorArgb != null) {
                        drawPageTemplate(doc, page, PageTemplate.BLANK, bgColorArgb)
                    }
                    val w = page.mediaBox.width
                    val h = page.mediaBox.height
                    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                        if (headerText.isNotBlank()) {
                            cs.beginText()
                            cs.setNonStrokingColor(0.35f, 0.35f, 0.35f)
                            cs.setFont(font, 10f)
                            cs.newLineAtOffset(36f, h - 24f)
                            cs.showText(headerText)
                            cs.endText()
                        }
                        if (footerText.isNotBlank() || addPageNumbers) {
                            val line = buildString {
                                if (footerText.isNotBlank()) append(footerText).append("  •  ")
                                if (addPageNumbers) append("${i + 1} / ${doc.numberOfPages}")
                            }
                            cs.beginText()
                            cs.setNonStrokingColor(0.35f, 0.35f, 0.35f)
                            cs.setFont(font, 10f)
                            cs.newLineAtOffset(36f, 18f)
                            cs.showText(line)
                            cs.endText()
                        }
                        if (watermarkText.isNotBlank()) {
                            val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 0.14f }
                            cs.setGraphicsStateParameters(gs)
                            cs.beginText()
                            cs.setNonStrokingColor(0.2f, 0.2f, 0.2f)
                            cs.setFont(font, 42f)
                            cs.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(35.0), w * 0.22f, h * 0.35f))
                            cs.showText(watermarkText)
                            cs.endText()
                        }
                    }
                }
                doc.save(temp)
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun extractPagesToNewPdf(sourceFile: File, pageIndices: List<Int>, outputFile: File): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                loadPdfDocument(sourceFile).use { src ->
                    PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { dst ->
                        pageIndices.sorted().forEach { idx ->
                            if (idx in 0 until src.numberOfPages) {
                                dst.importPage(src.getPage(idx))
                            }
                        }
                        dst.save(outputFile)
                    }
                }
                true
            }.getOrDefault(false)
        }

    suspend fun splitPdfByEveryN(sourceFile: File, everyN: Int, outputDir: File, baseName: String): List<File> =
        withContext(Dispatchers.IO) {
            val outFiles = mutableListOf<File>()
            runCatching {
                loadPdfDocument(sourceFile).use { doc ->
                    val splitter = Splitter().apply { setSplitAtPage(everyN.coerceAtLeast(1)) }
                    val parts = splitter.split(doc)
                    parts.forEachIndexed { index, partDoc ->
                        val out = File(outputDir, "${baseName}_part${index + 1}.pdf")
                        partDoc.use { it.save(out) }
                        outFiles.add(out)
                    }
                }
            }
            outFiles
        }

    suspend fun splitPdfByRange(sourceFile: File, rangeText: String, outputFile: File): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                loadPdfDocument(sourceFile).use { src ->
                    val indices = parsePageRanges(rangeText, src.numberOfPages)
                    if (indices.isEmpty()) return@withContext false
                    PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { dst ->
                        indices.forEach { dst.importPage(src.getPage(it)) }
                        dst.save(outputFile)
                    }
                }
                true
            }.getOrDefault(false)
        }

    suspend fun mergePdfs(
        context: Context,
        sources: List<MergeInputSource>,
        outputFile: File,
        fitSameSize: Boolean = false,
        skipCorrupt: Boolean = true,
        onProgress: (Float) -> Unit = {}
    ): MergeOutcome = withContext(Dispatchers.IO) {
        val skipped = mutableListOf<String>()
        val temp = File.createTempFile("merge_", ".pdf", outputFile.parentFile)
        val openDocs = mutableListOf<PDDocument>()
        try {
            PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { dstDoc ->
                var targetBox: PDRectangle? = null
                sources.forEachIndexed { idx, src ->
                    onProgress(idx.toFloat() / sources.size.coerceAtLeast(1))
                    val stream = when {
                        src.file != null -> FileInputStream(src.file)
                        src.uri != null -> context.contentResolver.openInputStream(src.uri)
                        else -> null
                    }
                    if (stream == null) {
                        if (skipCorrupt) {
                            skipped.add(src.label)
                            return@forEachIndexed
                        } else {
                            return@withContext MergeOutcome.Error("Cannot open ${src.label}")
                        }
                    }

                    val loadedDoc = try {
                        stream.use { s -> loadPdfDocument(s, src.password) }
                    } catch (e: com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException) {
                        return@withContext MergeOutcome.PasswordRequired(idx, src.label)
                    } catch (e: Throwable) {
                        if (skipCorrupt) {
                            skipped.add(src.label)
                            return@forEachIndexed
                        } else {
                            return@withContext MergeOutcome.Error("Corrupt PDF: ${src.label}")
                        }
                    }

                    openDocs.add(loadedDoc)
                    val indices = if (src.pageRangeText.isBlank()) {
                        (0 until loadedDoc.numberOfPages).toList()
                    } else {
                        parsePageRanges(src.pageRangeText, loadedDoc.numberOfPages)
                    }

                    for (pIdx in indices) {
                        val imported = dstDoc.importPage(loadedDoc.getPage(pIdx))
                        if (targetBox == null) targetBox = imported.mediaBox
                        if (fitSameSize && targetBox != null) {
                            imported.mediaBox = targetBox
                        }
                    }
                }
                if (dstDoc.numberOfPages == 0) {
                    return@withContext MergeOutcome.Error("No valid pages to merge.")
                }
                dstDoc.save(temp)
                onProgress(1f)
            }
            temp.copyTo(outputFile, overwrite = true)
            temp.delete()
            val count = getPageCount(outputFile)
            MergeOutcome.Success(outputFile, count, skipped)
        } catch (e: Throwable) {
            temp.delete()
            MergeOutcome.Error(e.localizedMessage ?: "Merge failed")
        } finally {
            openDocs.forEach { runCatching { it.close() } }
        }
    }

    suspend fun insertPdfPagesAt(
        context: Context,
        targetFile: File,
        insertSources: List<MergeInputSource>,
        insertPosition: Int,
        fitSameSize: Boolean,
        onProgress: ((Int) -> Unit)? = null
    ): MergeOutcome = withContext(Dispatchers.IO) {
        val mergedInsertFile = File.createTempFile("ins_part_", ".pdf", targetFile.parentFile)
        val mergeRes = mergePdfs(context, insertSources, mergedInsertFile, fitSameSize) { p ->
            onProgress?.invoke((10 + p * 45).roundToInt())
        }
        if (mergeRes !is MergeOutcome.Success) {
            mergedInsertFile.delete()
            return@withContext mergeRes
        }
        val tempOut = File.createTempFile("ins_out_", ".pdf", targetFile.parentFile)
        try {
            loadPdfDocument(targetFile).use { baseDoc ->
                loadPdfDocument(mergedInsertFile).use { addDoc ->
                    PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { finalDoc ->
                        val pos = insertPosition.coerceIn(0, baseDoc.numberOfPages)
                        val totalOut = (baseDoc.numberOfPages + addDoc.numberOfPages).coerceAtLeast(1)
                        var idxOut = 0
                        for (i in 0 until pos) {
                            finalDoc.importPage(baseDoc.getPage(i))
                            idxOut++
                            onProgress?.invoke(55 + (idxOut * 35) / totalOut)
                        }
                        for (j in 0 until addDoc.numberOfPages) {
                            finalDoc.importPage(addDoc.getPage(j))
                            idxOut++
                            onProgress?.invoke(55 + (idxOut * 35) / totalOut)
                        }
                        for (i in pos until baseDoc.numberOfPages) {
                            finalDoc.importPage(baseDoc.getPage(i))
                            idxOut++
                            onProgress?.invoke(55 + (idxOut * 35) / totalOut)
                        }
                        finalDoc.save(tempOut)
                    }
                }
            }
            tempOut.copyTo(targetFile, overwrite = true)
            tempOut.delete()
            mergedInsertFile.delete()
            onProgress?.invoke(96)
            MergeOutcome.Success(targetFile, getPageCount(targetFile), mergeRes.skippedFiles)
        } catch (e: Throwable) {
            tempOut.delete()
            mergedInsertFile.delete()
            MergeOutcome.Error(e.localizedMessage ?: "Insert failed")
        }
    }

    suspend fun protectPdfWithPassword(file: File, password: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("prot_", ".pdf", file.parentFile)
            loadPdfDocument(file).use { doc ->
                val ap = AccessPermission()
                val spp = StandardProtectionPolicy(password, password, ap).apply {
                    encryptionKeyLength = 128
                }
                doc.protect(spp)
                doc.save(temp)
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun unlockPdfWithPassword(file: File, password: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File.createTempFile("unlk_", ".pdf", file.parentFile)
            loadPdfDocument(file, password).use { doc ->
                doc.isAllSecurityToBeRemoved = true
                doc.save(temp)
            }
            temp.copyTo(file, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun compressPdf(
        context: Context,
        file: File,
        renderCache: PdfRenderCache,
        onProgress: ((Float) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val temp = File.createTempFile("comp_", ".pdf", file.parentFile)
        try {
            val count = getPageCount(file)
            if (count <= 0) return@withContext false
            var added = 0
            val unifiedWidthPt = 595f
            PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { dstDoc ->
                for (i in 0 until count) {
                    val bmp = renderCache.renderPage(file, i, 1080, false)
                    if (bmp != null) {
                        val (pageW, pageH) = computeEqualWidthPageSize(bmp.width, bmp.height, unifiedWidthPt)
                        val page = PDPage(PDRectangle(pageW, pageH))
                        dstDoc.addPage(page)
                        val pdImage = JPEGFactory.createFromImage(dstDoc, bmp, 0.80f)
                        PDPageContentStream(dstDoc, page).use { cs ->
                            cs.drawImage(pdImage, 0f, 0f, pageW, pageH)
                        }
                        added++
                    }
                    onProgress?.invoke((i + 1f) / count.coerceAtLeast(1))
                }
                if (added == 0) return@withContext false
                dstDoc.save(temp)
            }
            if (temp.exists() && temp.length() > 0L && temp.length() < file.length()) {
                temp.copyTo(file, overwrite = true)
            }
            true
        } catch (_: Throwable) {
            System.gc()
            false
        } finally {
            runCatching { temp.delete() }
        }
    }

    suspend fun exportPagesAsImages(
        context: Context,
        file: File,
        renderCache: PdfRenderCache,
        pageIndices: List<Int>,
        annotations: List<PageAnnotation>,
        includeAnnotations: Boolean,
        asPng: Boolean,
        outDir: File,
        baseName: String,
        pageBackgrounds: Map<Int, PageBackgroundSpec> = emptyMap()
    ): List<File> = withContext(Dispatchers.IO) {
        val exported = mutableListOf<File>()
        val ext = if (asPng) "png" else "jpg"
        val format = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        pageIndices.forEach { idx ->
            val baseBmp = renderCache.renderPage(file, idx, 1600, false) ?: return@forEach
            val outBmp = baseBmp.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(outBmp)
            val bg = pageBackgrounds[idx]
            if (bg != null && bg.kind != PageBackgroundKind.NONE) {
                drawBackgroundSpecOnCanvas(context, canvas, outBmp.width.toFloat(), outBmp.height.toFloat(), bg)
            }
            if (includeAnnotations) {
                drawAnnotationsOnAndroidCanvas(context, canvas, outBmp.width.toFloat(), outBmp.height.toFloat(), annotations.filter { it.pageIndex == idx })
            }
            val outFile = File(outDir, "${baseName}_p${idx + 1}.$ext")
            FileOutputStream(outFile).use { outBmp.compress(format, 92, it) }
            outBmp.recycle()
            exported.add(outFile)
        }
        exported
    }

    suspend fun exportDocumentAsWordDocx(
        context: Context,
        file: File,
        renderCache: PdfRenderCache,
        pageCount: Int,
        annotations: List<PageAnnotation>,
        pageBackgrounds: Map<Int, PageBackgroundSpec>,
        includeAnnotations: Boolean,
        outFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val renderW = if (pageCount > 12) 1120 else 1440
            val mediaPngs = mutableListOf<Triple<Int, Int, ByteArray>>()
            for (idx in 0 until pageCount) {
                val baseBmp = renderCache.renderPage(file, idx, renderW, false) ?: continue
                val outBmp = baseBmp.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(outBmp)
                val bg = pageBackgrounds[idx]
                if (bg != null && bg.kind != PageBackgroundKind.NONE) {
                    drawBackgroundSpecOnCanvas(context, canvas, outBmp.width.toFloat(), outBmp.height.toFloat(), bg)
                }
                if (includeAnnotations) {
                    drawAnnotationsOnAndroidCanvas(context, canvas, outBmp.width.toFloat(), outBmp.height.toFloat(), annotations.filter { it.pageIndex == idx })
                }
                val baos = ByteArrayOutputStream()
                outBmp.compress(Bitmap.CompressFormat.PNG, 92, baos)
                mediaPngs.add(Triple(outBmp.width, outBmp.height, baos.toByteArray()))
                outBmp.recycle()
            }
            if (mediaPngs.isEmpty()) return@withContext false

            outFile.parentFile?.mkdirs()
            ZipOutputStream(FileOutputStream(outFile)).use { zip ->
                fun putStr(path: String, xml: String) {
                    zip.putNextEntry(ZipEntry(path))
                    zip.write(xml.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
                putStr(
                    "[Content_Types].xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Default Extension="png" ContentType="image/png"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""
                )
                putStr(
                    "_rels/.rels",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""
                )
                val docRels = buildString {
                    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                    append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                    mediaPngs.forEachIndexed { i, _ ->
                        append("""<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/page${i + 1}.png"/>""")
                    }
                    append("</Relationships>")
                }
                putStr("word/_rels/document.xml.rels", docRels)

                val bodyXml = buildString {
                    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                    append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
                    append("<w:body>")
                    mediaPngs.forEachIndexed { i, (pw, ph, _) ->
                        val cxEmu = 5760000L // ~6.3 inches
                        val cyEmu = (cxEmu * ph.toDouble() / pw.coerceAtLeast(1)).toLong().coerceAtLeast(1000000L)
                        val rId = "rId${i + 1}"
                        val docPrId = i + 1
                        append(
                            """<w:p><w:r><w:drawing><wp:inline distT="0" distB="0" distL="0" distR="0">
<wp:extent cx="$cxEmu" cy="$cyEmu"/>
<wp:docPr id="$docPrId" name="Page ${i + 1}"/>
<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
<pic:pic><pic:nvPicPr><pic:cNvPr id="$docPrId" name="page${i + 1}.png"/><pic:cNvPicPr/></pic:nvPicPr>
<pic:blipFill><a:blip r:embed="$rId"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cxEmu" cy="$cyEmu"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>
</pic:pic></a:graphicData></a:graphic>
</wp:inline></w:drawing></w:r></w:p>"""
                        )
                        if (i < mediaPngs.lastIndex) {
                            append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                        }
                    }
                    append("""<w:sectPr><w:pgSz w:w="12240" w:h="15840"/><w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720"/></w:sectPr>""")
                    append("</w:body></w:document>")
                }
                putStr("word/document.xml", bodyXml)
                mediaPngs.forEachIndexed { i, (_, _, bytes) ->
                    zip.putNextEntry(ZipEntry("word/media/page${i + 1}.png"))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun exportDocumentAsPowerPointPptx(
        context: Context,
        file: File,
        renderCache: PdfRenderCache,
        pageCount: Int,
        annotations: List<PageAnnotation>,
        pageBackgrounds: Map<Int, PageBackgroundSpec>,
        includeAnnotations: Boolean,
        outFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val renderW = if (pageCount > 12) 1120 else 1440
            val slidePngs = mutableListOf<Triple<Int, Int, ByteArray>>()
            for (idx in 0 until pageCount) {
                val baseBmp = renderCache.renderPage(file, idx, renderW, false) ?: continue
                val outBmp = baseBmp.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(outBmp)
                val bg = pageBackgrounds[idx]
                if (bg != null && bg.kind != PageBackgroundKind.NONE) {
                    drawBackgroundSpecOnCanvas(context, canvas, outBmp.width.toFloat(), outBmp.height.toFloat(), bg)
                }
                if (includeAnnotations) {
                    drawAnnotationsOnAndroidCanvas(context, canvas, outBmp.width.toFloat(), outBmp.height.toFloat(), annotations.filter { it.pageIndex == idx })
                }
                val baos = ByteArrayOutputStream()
                outBmp.compress(Bitmap.CompressFormat.PNG, 92, baos)
                slidePngs.add(Triple(outBmp.width, outBmp.height, baos.toByteArray()))
                outBmp.recycle()
            }
            if (slidePngs.isEmpty()) return@withContext false

            val slideCx = 12192000L // 16:9 widescreen 13.333 in
            val slideCy = 6858000L  // 7.5 in
            outFile.parentFile?.mkdirs()
            ZipOutputStream(FileOutputStream(outFile)).use { zip ->
                fun putStr(path: String, xml: String) {
                    zip.putNextEntry(ZipEntry(path))
                    zip.write(xml.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
                val ctSlides = slidePngs.indices.joinToString("\n") { i ->
                    """  <Override PartName="/ppt/slides/slide${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>"""
                }
                putStr(
                    "[Content_Types].xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Default Extension="png" ContentType="image/png"/>
  <Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>
  <Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>
  <Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>
  <Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>
$ctSlides
</Types>"""
                )
                putStr(
                    "_rels/.rels",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>"""
                )
                val sldIdLst = slidePngs.indices.joinToString("") { i ->
                    """<p:sldId id="${256 + i}" r:id="rId${i + 2}"/>"""
                }
                putStr(
                    "ppt/presentation.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst>
  <p:sldIdLst>$sldIdLst</p:sldIdLst>
  <p:sldSz cx="$slideCx" cy="$slideCy"/>
  <p:notesSz cx="$slideCy" cy="$slideCx"/>
</p:presentation>"""
                )
                val presRels = buildString {
                    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                    append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                    append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>""")
                    slidePngs.indices.forEach { i ->
                        append("""<Relationship Id="rId${i + 2}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${i + 1}.xml"/>""")
                    }
                    append("</Relationships>")
                }
                putStr("ppt/_rels/presentation.xml.rels", presRels)
                putStr(
                    "ppt/slideMasters/slideMaster1.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/></p:spTree></p:cSld>
  <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
  <p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>
</p:sldMaster>"""
                )
                putStr(
                    "ppt/slideMasters/_rels/slideMaster1.xml.rels",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
</Relationships>"""
                )
                putStr(
                    "ppt/slideLayouts/slideLayout1.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank" preserve="1">
  <p:cSld name="Blank"><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/></p:spTree></p:cSld>
</p:sldLayout>"""
                )
                putStr(
                    "ppt/slideLayouts/_rels/slideLayout1.xml.rels",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/>
</Relationships>"""
                )
                putStr(
                    "ppt/theme/theme1.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="SLATE">
  <a:themeElements><a:clrScheme name="SLATE"><a:dk1><a:srgbClr val="000000"/></a:dk1><a:lt1><a:srgbClr val="FFFFFF"/></a:lt1><a:dk2><a:srgbClr val="1E293B"/></a:dk2><a:lt2><a:srgbClr val="F8FAFC"/></a:lt2><a:accent1><a:srgbClr val="1E90E6"/></a:accent1><a:accent2><a:srgbClr val="2563EB"/></a:accent2><a:accent3><a:srgbClr val="10B981"/></a:accent3><a:accent4><a:srgbClr val="F59E0B"/></a:accent4><a:accent5><a:srgbClr val="EF4444"/></a:accent5><a:accent6><a:srgbClr val="8B5CF6"/></a:accent6><a:hlink><a:srgbClr val="0284C7"/></a:hlink><a:folHlink><a:srgbClr val="6366F1"/></a:folHlink></a:clrScheme>
  <a:fontScheme name="SLATE"><a:majorFont><a:latin typeface="Arial"/></a:majorFont><a:minorFont><a:latin typeface="Arial"/></a:minorFont></a:fontScheme>
  <a:fmtScheme name="SLATE"><a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:fillStyleLst><a:lnStyleLst><a:ln w="9525"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln></a:lnStyleLst><a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst><a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:bgFillStyleLst></a:fmtScheme></a:themeElements>
</a:theme>"""
                )

                slidePngs.forEachIndexed { i, (pw, ph, bytes) ->
                    val slideIdx = i + 1
                    val imgAspect = pw.toDouble() / ph.coerceAtLeast(1)
                    val targetAspect = slideCx.toDouble() / slideCy
                    val (drawCx, drawCy) = if (imgAspect > targetAspect) {
                        slideCx to (slideCx / imgAspect).toLong()
                    } else {
                        (slideCy * imgAspect).toLong() to slideCy
                    }
                    val offX = (slideCx - drawCx) / 2L
                    val offY = (slideCy - drawCy) / 2L

                    putStr(
                        "ppt/slides/slide$slideIdx.xml",
                        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld><p:spTree>
    <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/>
    <p:pic><p:nvPicPr><p:cNvPr id="2" name="Slide$slideIdx"/><p:cNvPicPr/><p:nvPr/></p:nvPicPr>
      <p:blipFill><a:blip r:embed="rId2"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>
      <p:spPr><a:xfrm><a:off x="$offX" y="$offY"/><a:ext cx="$drawCx" cy="$drawCy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>
    </p:pic>
  </p:spTree></p:cSld>
</p:sld>"""
                    )
                    putStr(
                        "ppt/slides/_rels/slide$slideIdx.xml.rels",
                        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/slide$slideIdx.png"/>
</Relationships>"""
                    )
                    zip.putNextEntry(ZipEntry("ppt/media/slide$slideIdx.png"))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun generateAnnotatedThumbnail(
        context: Context,
        pdfFile: File,
        renderCache: PdfRenderCache,
        annotations: List<PageAnnotation>,
        outPngFile: File,
        nightMode: Boolean = false,
        page0Background: PageBackgroundSpec? = null
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val baseBmp = renderCache.renderPage(pdfFile, 0, 420, nightMode) ?: return@withContext null
            val page0Anns = annotations.filter { it.pageIndex == 0 }
            val outBmp = baseBmp.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(outBmp)
            if (page0Background != null && page0Background.kind != PageBackgroundKind.NONE) {
                drawBackgroundSpecOnCanvas(context, canvas, outBmp.width.toFloat(), outBmp.height.toFloat(), page0Background)
            }
            if (page0Anns.isNotEmpty()) {
                drawAnnotationsOnAndroidCanvas(
                    context = context,
                    canvas = canvas,
                    w = outBmp.width.toFloat(),
                    h = outBmp.height.toFloat(),
                    anns = page0Anns
                )
            }
            outPngFile.parentFile?.mkdirs()
            FileOutputStream(outPngFile).use { out ->
                outBmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            outBmp.recycle()
            outPngFile.absolutePath
        }.getOrNull()
    }

    @Volatile
    private var cachedPencilGrainShader: BitmapShader? = null

    private fun pencilHash2d(x: Int, y: Int, salt: Int): Float {
        var h = (x * 374761393) xor (y * 668265263) xor salt
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFF) / 255f
    }

    private fun pencilPeriodicNoise(x: Int, y: Int, tileSize: Int, periodCells: Int, salt: Int): Float {
        val fx = (x.toFloat() / tileSize) * periodCells
        val fy = (y.toFloat() / tileSize) * periodCells
        val x0 = kotlin.math.floor(fx).toInt()
        val y0 = kotlin.math.floor(fy).toInt()
        val tx = fx - x0
        val ty = fy - y0
        val ux = tx * tx * (3f - 2f * tx)
        val uy = ty * ty * (3f - 2f * ty)
        val gx0 = ((x0 % periodCells) + periodCells) % periodCells
        val gy0 = ((y0 % periodCells) + periodCells) % periodCells
        val gx1 = (gx0 + 1) % periodCells
        val gy1 = (gy0 + 1) % periodCells
        val v00 = pencilHash2d(gx0, gy0, salt)
        val v10 = pencilHash2d(gx1, gy0, salt)
        val v01 = pencilHash2d(gx0, gy1, salt)
        val v11 = pencilHash2d(gx1, gy1, salt)
        val a = v00 + (v10 - v00) * ux
        val b = v01 + (v11 - v01) * ux
        return a + (b - a) * uy
    }

    private fun getPencilGrainShader(scaleHint: Float = 1f): BitmapShader {
        val base = cachedPencilGrainShader ?: synchronized(this) {
            cachedPencilGrainShader ?: run {
                val sz = 128
                val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
                val pixels = IntArray(sz * sz)
                val salt = 0x51A7E1
                val valleyFloor = 0.28f
                val crestTop = 0.72f
                for (y in 0 until sz) {
                    for (x in 0 until sz) {
                        val hill = pencilPeriodicNoise(x, y, sz, 24, salt)
                        val fiber = pencilPeriodicNoise(x, y, sz, 56, salt xor 0x9E3779B)
                        val grain = pencilHash2d(x, y, salt xor 0x7F4A7C1)
                        val tooth = hill * 0.46f + fiber * 0.34f + grain * 0.20f
                        val norm = ((tooth - valleyFloor) / (crestTop - valleyFloor)).coerceIn(0f, 1f)
                        val curved = norm * norm * (3f - 2f * norm)
                        val a = (curved * 252f).roundToInt().coerceIn(0, 255)
                        pixels[y * sz + x] = (a shl 24) or 0x00FFFFFF
                    }
                }
                bmp.setPixels(pixels, 0, sz, 0, 0, sz, sz)
                BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).also {
                    cachedPencilGrainShader = it
                }
            }
        }
        val m = android.graphics.Matrix().apply {
            val s = scaleHint.coerceIn(0.6f, 2.8f)
            setScale(s, s)
        }
        base.setLocalMatrix(m)
        return base
    }

    private fun darkenPaperColorForNight(argb: Int): Int {
        val lum = android.graphics.Color.luminance(argb)
        if (lum < 0.35f) return argb
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        return if (hsv[1] < 0.14f) {
            0xFF141820.toInt()
        } else {
            hsv[2] = (0.12f + (1f - lum) * 0.12f).coerceIn(0.10f, 0.22f)
            hsv[1] = (hsv[1] * 0.72f).coerceIn(0.08f, 0.55f)
            android.graphics.Color.HSVToColor(255, hsv)
        }
    }

    fun drawBackgroundSpecOnCanvas(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        spec: PageBackgroundSpec,
        nightMode: Boolean = false
    ) {
        if (spec.kind == PageBackgroundKind.NONE) return
        val bgPaint = Paint().apply { style = Paint.Style.FILL }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (w / 500f).coerceAtLeast(1f)
        }
        when (spec.kind) {
            PageBackgroundKind.SOLID_COLOR -> {
                bgPaint.color = if (nightMode) darkenPaperColorForNight(spec.colorArgb) else spec.colorArgb
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            PageBackgroundKind.CHALKBOARD_GREEN -> {
                bgPaint.color = 0xFF1B4332.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            PageBackgroundKind.CHALKBOARD_DARK -> {
                bgPaint.color = 0xFF0F172A.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            PageBackgroundKind.LINED -> {
                bgPaint.color = if (nightMode) darkenPaperColorForNight(spec.colorArgb) else spec.colorArgb
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val dark = nightMode || android.graphics.Color.luminance(bgPaint.color) < 0.45f
                linePaint.color = if (dark) 0x3DFFFFFF else 0x443B82F6
                val step = (h / 18f).coerceAtLeast(16f)
                var y = step * 1.5f
                while (y < h - step * 0.5f) {
                    canvas.drawLine(w * 0.04f, y, w * 0.96f, y, linePaint)
                    y += step
                }
            }
            PageBackgroundKind.GRID, PageBackgroundKind.PHYSICS_GRID -> {
                val baseBg = if (spec.kind == PageBackgroundKind.PHYSICS_GRID) 0xFFF0F9FF.toInt() else spec.colorArgb
                bgPaint.color = if (nightMode) darkenPaperColorForNight(baseBg) else baseBg
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val dark = nightMode || android.graphics.Color.luminance(bgPaint.color) < 0.45f
                linePaint.color = if (dark) 0x2EFFFFFF else 0x330284C7
                val step = (min(w, h) / 20f).coerceAtLeast(14f)
                var x = step
                while (x < w) { canvas.drawLine(x, 0f, x, h, linePaint); x += step }
                var y = step
                while (y < h) { canvas.drawLine(0f, y, w, y, linePaint); y += step }
            }
            PageBackgroundKind.DOTTED -> {
                bgPaint.color = if (nightMode) darkenPaperColorForNight(spec.colorArgb) else spec.colorArgb
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val dark = nightMode || android.graphics.Color.luminance(bgPaint.color) < 0.45f
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (dark) 0x4CFFFFFF else 0x5564748B
                    style = Paint.Style.FILL
                }
                val step = (min(w, h) / 18f).coerceAtLeast(14f)
                var x = step
                while (x < w) {
                    var y = step
                    while (y < h) { canvas.drawCircle(x, y, 2f, dotP); y += step }
                    x += step
                }
            }
            PageBackgroundKind.CORNELL -> {
                bgPaint.color = if (nightMode) darkenPaperColorForNight(0xFFFFFBEB.toInt()) else 0xFFFFFBEB.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                linePaint.color = if (nightMode) 0x6660A5FA else 0x883B82F6.toInt()
                canvas.drawLine(w * 0.28f, h * 0.14f, w * 0.28f, h * 0.82f, linePaint)
                canvas.drawLine(0f, h * 0.14f, w, h * 0.14f, linePaint)
                canvas.drawLine(0f, h * 0.82f, w, h * 0.82f, linePaint)
            }
            PageBackgroundKind.MUSIC_STAFF -> {
                bgPaint.color = if (nightMode) darkenPaperColorForNight(0xFFFFFDF7.toInt()) else 0xFFFFFDF7.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                linePaint.color = if (nightMode) 0x77CBD5E1 else 0xAA334155.toInt()
                var base = h * 0.16f
                while (base < h * 0.86f) {
                    for (line in 0 until 5) {
                        val y = base + line * (h * 0.015f)
                        canvas.drawLine(w * 0.05f, y, w * 0.95f, y, linePaint)
                    }
                    base += h * 0.16f
                }
            }
            PageBackgroundKind.CHEM_HEX -> {
                bgPaint.color = if (nightMode) darkenPaperColorForNight(0xFFF8FAFC.toInt()) else 0xFFF8FAFC.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                linePaint.color = if (nightMode) 0x382DD4BF else 0x330F766E
                val r = (min(w, h) / 14f).coerceAtLeast(18f)
                val dx = r * 1.5f
                val dy = r * 1.732f
                var col = 0
                var cx = r
                while (cx < w + r) {
                    var cy = if (col % 2 == 0) r else r + dy / 2f
                    while (cy < h + r) {
                        val p = Path()
                        for (k in 0 until 6) {
                            val a = k * PI / 3.0
                            val px = cx + (r * cos(a)).toFloat()
                            val py = cy + (r * sin(a)).toFloat()
                            if (k == 0) p.moveTo(px, py) else p.lineTo(px, py)
                        }
                        p.close()
                        canvas.drawPath(p, linePaint)
                        cy += dy
                    }
                    cx += dx
                    col++
                }
            }
            PageBackgroundKind.MATH_COORDINATES -> {
                bgPaint.color = if (nightMode) 0xFF141820.toInt() else 0xFFFFFFFF.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                linePaint.color = if (nightMode) 0x24FFFFFF else 0x2294A3B8
                val step = (min(w, h) / 18f).coerceAtLeast(14f)
                var x = step
                while (x < w) { canvas.drawLine(x, 0f, x, h, linePaint); x += step }
                var y = step
                while (y < h) { canvas.drawLine(0f, y, w, y, linePaint); y += step }
                val axisPaint = Paint(linePaint).apply {
                    color = if (nightMode) 0xFFDCE7F3.toInt() else 0xFF0F172A.toInt()
                    strokeWidth = (w / 240f).coerceAtLeast(2f)
                }
                canvas.drawLine(w / 2f, h * 0.05f, w / 2f, h * 0.95f, axisPaint)
                canvas.drawLine(w * 0.05f, h / 2f, w * 0.95f, h / 2f, axisPaint)
            }
            PageBackgroundKind.ENGLISH_FOUR_LINE -> {
                bgPaint.color = if (nightMode) 0xFF141820.toInt() else 0xFFFFFFFF.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val redP = Paint(linePaint).apply { color = 0xAAEF4444.toInt() }
                val blueP = Paint(linePaint).apply { color = if (nightMode) 0xAA60A5FA.toInt() else 0xAA3B82F6.toInt() }
                var base = h * 0.12f
                val g = h * 0.025f
                while (base + g * 3 < h * 0.92f) {
                    canvas.drawLine(w * 0.05f, base, w * 0.95f, base, redP)
                    canvas.drawLine(w * 0.05f, base + g, w * 0.95f, base + g, blueP)
                    canvas.drawLine(w * 0.05f, base + g * 2, w * 0.95f, base + g * 2, blueP)
                    canvas.drawLine(w * 0.05f, base + g * 3, w * 0.95f, base + g * 3, redP)
                    base += g * 5.2f
                }
            }
            PageBackgroundKind.CUSTOM_IMAGE -> {
                bgPaint.color = if (nightMode) darkenPaperColorForNight(spec.colorArgb) else spec.colorArgb
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                spec.imagePath?.let { path ->
                    decodeSampledBitmap(path, 2400)?.let { bmp ->
                        canvas.drawBitmap(bmp, null, android.graphics.RectF(0f, 0f, w, h), null)
                        bmp.recycle()
                    }
                }
            }
            PageBackgroundKind.NONE -> Unit
        }
    }

    fun drawAnnotationsOnAndroidCanvas(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        anns: List<PageAnnotation>,
        nightMode: Boolean = false
    ) {
        anns.sortedBy { it.layerOrder }.forEach { ann ->
            val isHighlighter = ann.type == AnnotationType.HIGHLIGHTER
            val hlIsLineMode = isHighlighter && (ann.highlighterMode == HighlighterMode.UNDERLINE ||
                ann.highlighterMode == HighlighterMode.STRIKEOUT ||
                ann.highlighterMode == HighlighterMode.SQUIGGLY ||
                ann.highlighterMode == HighlighterMode.WAVE_UNDERLINE)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ann.colorArgb
                alpha = when {
                    hlIsLineMode -> (ann.opacity.coerceIn(0.05f, 1.0f) * 255).toInt().coerceIn(12, 255)
                    isHighlighter -> (ann.opacity.coerceIn(0.05f, 1.0f) * 255).toInt().coerceIn(12, 255)
                    ann.penStyle == PenStyle.PENCIL -> (ann.opacity * 0.90f * 255).toInt().coerceIn(22, 245)
                    ann.penStyle == PenStyle.MARKER -> (ann.opacity * 0.72f * 255).toInt().coerceIn(28, 232)
                    ann.penStyle == PenStyle.BRUSH -> (ann.opacity * 0.92f * 255).toInt().coerceIn(20, 255)
                    ann.penStyle == PenStyle.BALLPOINT -> (ann.opacity * 0.94f * 255).toInt().coerceIn(0, 255)
                    else -> (ann.opacity * 255).toInt().coerceIn(0, 255)
                }
                strokeWidth = (ann.strokeWidth * (w / 420f)).coerceAtLeast(0.25f)
                style = Paint.Style.STROKE
                strokeCap = when {
                    isHighlighter && ann.highlighterMode == HighlighterMode.STRAIGHT -> Paint.Cap.SQUARE
                    !isHighlighter && ann.penStyle == PenStyle.MARKER -> Paint.Cap.SQUARE
                    else -> Paint.Cap.ROUND
                }
                strokeJoin = if (!isHighlighter && ann.penStyle == PenStyle.MARKER) Paint.Join.BEVEL else Paint.Join.ROUND
                if (!isHighlighter && ann.penStyle == PenStyle.PENCIL) {
                    shader = getPencilGrainShader(scaleHint = w / 680f)
                    colorFilter = PorterDuffColorFilter(ann.colorArgb or (0xFF shl 24), PorterDuff.Mode.SRC_IN)
                }
                if (isHighlighter && !hlIsLineMode && !nightMode) {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                }
            }
            when (ann.type) {
                AnnotationType.INK_STROKE, AnnotationType.HIGHLIGHTER -> {
                    val cleanPts = dedupeStrokePointsForExport(ann.points, w, h, minDistPx = 0.75f)
                    if (cleanPts.size == 1) {
                        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ann.colorArgb
                            alpha = p.alpha
                            style = Paint.Style.FILL
                        }
                        canvas.drawCircle(cleanPts[0].x * w, cleanPts[0].y * h, (p.strokeWidth * 0.5f).coerceAtLeast(0.5f), dotPaint)
                    } else if (cleanPts.size >= 2) {
                        if (hlIsLineMode) {
                            val x0 = ann.points.first().x * w
                            val x1 = ann.points.last().x * w
                            val yNorm = if (ann.highlighterMode == HighlighterMode.STRIKEOUT) {
                                (ann.points.first().y + ann.points.last().y) * 0.5f
                            } else {
                                ann.points.last().y
                            }
                            val yMid = yNorm * h
                            p.strokeWidth = (p.strokeWidth * 0.28f).coerceIn(2f, 12f)
                            if (ann.highlighterMode == HighlighterMode.WAVE_UNDERLINE || ann.highlighterMode == HighlighterMode.SQUIGGLY) {
                                val minX = min(x0, x1)
                                val maxX = max(x0, x1)
                                val span = (maxX - minX).coerceAtLeast(6f)
                                val waveMult = ann.highlighterWaveAmplitude.coerceIn(0.4f, 2.5f)
                                val wp = Path()
                                wp.moveTo(minX, yMid)
                                if (ann.highlighterMode == HighlighterMode.SQUIGGLY) {
                                    val zigStep = (p.strokeWidth * 2.6f).coerceIn(5.5f, 22f)
                                    val zigAmp = (p.strokeWidth * 0.95f * waveMult).coerceIn(1.8f, 14f)
                                    var cx = minX
                                    var up = true
                                    while (cx < maxX) {
                                        cx += zigStep
                                        wp.lineTo(cx.coerceAtMost(maxX), yMid + if (up) -zigAmp else zigAmp)
                                        up = !up
                                    }
                                } else {
                                    val wavelength = (p.strokeWidth * 5.8f).coerceIn(14f, 60f)
                                    val amp = (p.strokeWidth * 0.95f * waveMult).coerceIn(1.8f, 14f)
                                    val steps = (span / 3.5f).roundToInt().coerceIn(8, 360)
                                    for (s in 1..steps) {
                                        val px = minX + span * (s / steps.toFloat())
                                        val phase = ((px - minX) / wavelength) * 2.0 * PI
                                        wp.lineTo(px, yMid + (sin(phase) * amp).toFloat())
                                    }
                                }
                                canvas.drawPath(wp, p)
                            } else {
                                canvas.drawLine(x0, yMid, x1, yMid, p)
                            }
                        } else if (isHighlighter && ann.highlighterMode == HighlighterMode.STRAIGHT) {
                            p.strokeWidth = p.strokeWidth.coerceAtLeast(6f)
                            val layerAlpha = (ann.opacity.coerceIn(0.05f, 1.0f) * 255).toInt().coerceIn(12, 255)
                            p.alpha = 255
                            val saveId = canvas.saveLayerAlpha(0f, 0f, w, h, layerAlpha)
                            canvas.drawLine(
                                ann.points.first().x * w,
                                ann.points.first().y * h,
                                ann.points.last().x * w,
                                ann.points.last().y * h,
                                p
                            )
                            canvas.restoreToCount(saveId)
                        } else if (!isHighlighter && ann.penStyle == PenStyle.CALLIGRAPHY) {
                            val sub = dedupeStrokePointsForExport(subdivideSmoothPointsForExport(cleanPts, stepsPerSeg = 4), w, h, minDistPx = 0.75f)
                            if (sub.size >= 2) {
                                val fillCal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = ann.colorArgb
                                    alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255).toInt()
                                    style = Paint.Style.FILL
                                }
                                drawSweptCalligraphyOnAndroidCanvasExport(
                                    canvas, sub, p.strokeWidth, w, h, fillCal,
                                    majorMult = 1.02f, minorMult = 0.11f, angleDeg = -42f
                                )
                            }
                        } else if (!isHighlighter && ann.penStyle == PenStyle.MARKER) {
                            val sub = dedupeStrokePointsForExport(subdivideSmoothPointsForExport(cleanPts, stepsPerSeg = 3), w, h, minDistPx = 0.75f)
                            if (sub.size >= 2) {
                                val fillMarker = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = ann.colorArgb
                                    alpha = (ann.opacity.coerceIn(0.05f, 1f) * 0.72f * 255).toInt().coerceIn(28, 232)
                                    style = Paint.Style.FILL
                                }
                                drawSweptCalligraphyOnAndroidCanvasExport(
                                    canvas, sub, p.strokeWidth, w, h, fillMarker,
                                    majorMult = 1.15f, minorMult = 0.42f, angleDeg = -32f
                                )
                            }
                        } else if (!isHighlighter && (ann.penStyle == PenStyle.FOUNTAIN || ann.penStyle == PenStyle.BRUSH)) {
                            val baseW = p.strokeWidth
                            val sub = dedupeStrokePointsForExport(subdivideSmoothPointsForExport(cleanPts, stepsPerSeg = 4), w, h, minDistPx = 0.75f)
                            if (sub.size >= 2) {
                                val radii = computeExportVariableRadii(sub, baseW, w, h, isBrush = ann.penStyle == PenStyle.BRUSH)
                                if (ann.penStyle == PenStyle.BRUSH) {
                                    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = ann.colorArgb
                                        alpha = (p.alpha * 0.16f).toInt().coerceIn(8, 60)
                                        style = Paint.Style.FILL
                                    }
                                    val haloRadii = FloatArray(radii.size) { radii[it] * 1.16f }
                                    drawSweptCirclesOnAndroidCanvasExport(canvas, sub, haloRadii, w, h, haloPaint)
                                }
                                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = ann.colorArgb
                                    alpha = p.alpha
                                    style = Paint.Style.FILL
                                }
                                drawSweptCirclesOnAndroidCanvasExport(canvas, sub, radii, w, h, fillPaint)
                            }
                        } else {
                            if (!isHighlighter) {
                                p.strokeWidth = (p.strokeWidth * when (ann.penStyle) {
                                    PenStyle.HARD_TIPPED -> 1.24f
                                    PenStyle.PENCIL -> 1.22f
                                    else -> 0.78f
                                }).coerceAtLeast(0.25f)
                            } else {
                                p.strokeWidth = p.strokeWidth.coerceAtLeast(6f)
                            }
                            val path = Path()
                            val x0 = cleanPts[0].x * w
                            val y0 = cleanPts[0].y * h
                            path.moveTo(x0, y0)
                            for (i in 1 until cleanPts.size - 1) {
                                val cx = cleanPts[i].x * w
                                val cy = cleanPts[i].y * h
                                val nx = cleanPts[i + 1].x * w
                                val ny = cleanPts[i + 1].y * h
                                path.quadTo(cx, cy, (cx + nx) / 2f, (cy + ny) / 2f)
                            }
                            val last = cleanPts.last()
                            path.lineTo(last.x * w, last.y * h)
                            if (isHighlighter && !hlIsLineMode) {
                                val layerAlpha = (ann.opacity.coerceIn(0.05f, 1.0f) * 255).toInt().coerceIn(12, 255)
                                p.alpha = 255
                                p.xfermode = null
                                val saveId = canvas.saveLayerAlpha(0f, 0f, w, h, layerAlpha)
                                canvas.drawPath(path, p)
                                canvas.restoreToCount(saveId)
                            } else {
                                canvas.drawPath(path, p)
                            }
                        }
                    }
                }
                AnnotationType.SHAPE -> {
                    val x1 = ann.left * w
                    val y1 = ann.top * h
                    val x2 = ann.right * w
                    val y2 = ann.bottom * h
                    val minX = min(x1, x2)
                    val maxX = max(x1, x2)
                    val minY = min(y1, y2)
                    val maxY = max(y1, y2)
                    val rectF = android.graphics.RectF(minX, minY, maxX, maxY)
                    val rw = rectF.width().coerceAtLeast(2f)
                    val rh = rectF.height().coerceAtLeast(2f)
                    if (ann.dashStyle == StrokeDashStyle.DASHED) p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(18f, 10f), 0f)
                    else if (ann.dashStyle == StrokeDashStyle.DOTTED) p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f, 10f), 0f)
                    val fillP = ann.fillColorArgb?.takeIf { ann.fillOpacity > 0.01f }?.let { fc ->
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = fc
                            alpha = (ann.opacity * ann.fillOpacity * 255).toInt().coerceIn(0, 255)
                            style = Paint.Style.FILL
                        }
                    }
                    canvas.save()
                    if (ann.rotationDeg != 0f) {
                        canvas.rotate(ann.rotationDeg, rectF.centerX(), rectF.centerY())
                    }
                    if (ann.flipX || ann.flipY) {
                        canvas.scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, rectF.centerX(), rectF.centerY())
                    }
                    when (ann.shapeKind) {
                        ShapeKind.LINE -> canvas.drawLine(x1, y1, x2, y2, p)
                        ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW -> {
                            canvas.drawLine(x1, y1, x2, y2, p)
                            val headLen = (p.strokeWidth * 2.4f + 12f).coerceIn(14f, 44f)
                            val ang = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
                            val a1 = ang - Math.toRadians(28.0)
                            val a2 = ang + Math.toRadians(28.0)
                            canvas.drawLine(x2, y2, (x2 - headLen * cos(a1)).toFloat(), (y2 - headLen * sin(a1)).toFloat(), p)
                            canvas.drawLine(x2, y2, (x2 - headLen * cos(a2)).toFloat(), (y2 - headLen * sin(a2)).toFloat(), p)
                            if (ann.shapeKind == ShapeKind.DOUBLE_ARROW) {
                                val rAng = ang + PI
                                canvas.drawLine(x1, y1, (x1 - headLen * cos(rAng - Math.toRadians(28.0))).toFloat(), (y1 - headLen * sin(rAng - Math.toRadians(28.0))).toFloat(), p)
                                canvas.drawLine(x1, y1, (x1 - headLen * cos(rAng + Math.toRadians(28.0))).toFloat(), (y1 - headLen * sin(rAng + Math.toRadians(28.0))).toFloat(), p)
                            }
                        }
                        ShapeKind.CIRCLE, ShapeKind.OVAL -> {
                            fillP?.let { canvas.drawOval(rectF, it) }
                            canvas.drawOval(rectF, p)
                        }
                        ShapeKind.ROUNDED_RECT, ShapeKind.ROUNDED_SQUARE -> {
                            val cr = min(rw, rh) * 0.14f
                            fillP?.let { canvas.drawRoundRect(rectF, cr, cr, it) }
                            canvas.drawRoundRect(rectF, cr, cr, p)
                        }
                        ShapeKind.TRIANGLE -> {
                            val tp = Path().apply { moveTo(rectF.centerX(), minY); lineTo(maxX, maxY); lineTo(minX, maxY); close() }
                            fillP?.let { canvas.drawPath(tp, it) }
                            canvas.drawPath(tp, p)
                        }
                        ShapeKind.RIGHT_TRIANGLE -> {
                            val tp = Path().apply { moveTo(minX, minY); lineTo(maxX, maxY); lineTo(minX, maxY); close() }
                            fillP?.let { canvas.drawPath(tp, it) }
                            canvas.drawPath(tp, p)
                        }
                        ShapeKind.DIAMOND -> {
                            val dp = Path().apply { moveTo(rectF.centerX(), minY); lineTo(maxX, rectF.centerY()); lineTo(rectF.centerX(), maxY); lineTo(minX, rectF.centerY()); close() }
                            fillP?.let { canvas.drawPath(dp, it) }
                            canvas.drawPath(dp, p)
                        }
                        ShapeKind.RHOMBUS -> {
                            val shift = rw * 0.28f
                            val rp = Path().apply { moveTo(minX + shift, minY); lineTo(maxX, minY); lineTo(maxX - shift, maxY); lineTo(minX, maxY); close() }
                            fillP?.let { canvas.drawPath(rp, it) }
                            canvas.drawPath(rp, p)
                        }
                        ShapeKind.PARALLELOGRAM -> {
                            val shift = rw * 0.20f
                            val rp = Path().apply { moveTo(minX + shift, minY); lineTo(maxX, minY); lineTo(maxX - shift, maxY); lineTo(minX, maxY); close() }
                            fillP?.let { canvas.drawPath(rp, it) }
                            canvas.drawPath(rp, p)
                        }
                        ShapeKind.TRAPEZOID -> {
                            val inset = rw * 0.18f
                            val tp = Path().apply { moveTo(minX + inset, minY); lineTo(maxX - inset, minY); lineTo(maxX, maxY); lineTo(minX, maxY); close() }
                            fillP?.let { canvas.drawPath(tp, it) }
                            canvas.drawPath(tp, p)
                        }
                        ShapeKind.CALLOUT -> {
                            val bodyB = minY + rh * 0.78f
                            val cp = Path().apply {
                                moveTo(minX, minY); lineTo(maxX, minY); lineTo(maxX, bodyB)
                                lineTo(minX + rw * 0.45f, bodyB); lineTo(minX + rw * 0.22f, maxY); lineTo(minX + rw * 0.26f, bodyB)
                                lineTo(minX, bodyB); close()
                            }
                            fillP?.let { canvas.drawPath(cp, it) }
                            canvas.drawPath(cp, p)
                        }
                        ShapeKind.PENTAGON, ShapeKind.HEXAGON, ShapeKind.OCTAGON -> {
                            val sides = when (ann.shapeKind) { ShapeKind.PENTAGON -> 5; ShapeKind.HEXAGON -> 6; else -> 8 }
                            val rotOff = if (ann.shapeKind == ShapeKind.OCTAGON) PI / 8.0 else -PI / 2.0
                            val pp = Path()
                            val rx = rw / 2f; val ry = rh / 2f
                            for (i in 0 until sides) {
                                val a = rotOff + i * 2.0 * PI / sides
                                val px = rectF.centerX() + (rx * cos(a)).toFloat()
                                val py = rectF.centerY() + (ry * sin(a)).toFloat()
                                if (i == 0) pp.moveTo(px, py) else pp.lineTo(px, py)
                            }
                            pp.close()
                            fillP?.let { canvas.drawPath(pp, it) }
                            canvas.drawPath(pp, p)
                        }
                        ShapeKind.STAR -> {
                            val sp = Path()
                            val rx = rw / 2f; val ry = rh / 2f
                            for (i in 0 until 10) {
                                val rf = if (i % 2 == 0) 1f else 0.42f
                                val a = -PI / 2.0 + i * PI / 5.0
                                val px = rectF.centerX() + (rx * rf * cos(a)).toFloat()
                                val py = rectF.centerY() + (ry * rf * sin(a)).toFloat()
                                if (i == 0) sp.moveTo(px, py) else sp.lineTo(px, py)
                            }
                            sp.close()
                            fillP?.let { canvas.drawPath(sp, it) }
                            canvas.drawPath(sp, p)
                        }
                        ShapeKind.HEART -> {
                            val hp = Path().apply {
                                val cx = rectF.centerX()
                                moveTo(cx, maxY - rh * 0.08f)
                                cubicTo(minX - rw * 0.05f, minY + rh * 0.58f, minX + rw * 0.05f, minY - rh * 0.04f, cx, minY + rh * 0.30f)
                                cubicTo(maxX - rw * 0.05f, minY - rh * 0.04f, maxX + rw * 0.05f, minY + rh * 0.58f, cx, maxY - rh * 0.08f)
                                close()
                            }
                            fillP?.let { canvas.drawPath(hp, it) }
                            canvas.drawPath(hp, p)
                        }
                        ShapeKind.CURVED_LINE -> {
                            val dx = x2 - x1
                            val dy = y2 - y1
                            val perpX = -dy * 0.25f
                            val perpY = dx * 0.25f
                            val cp = Path().apply {
                                moveTo(x1, y1)
                                cubicTo(
                                    x1 + dx * 0.33f + perpX, y1 + dy * 0.33f + perpY,
                                    x1 + dx * 0.67f - perpX, y1 + dy * 0.67f - perpY,
                                    x2, y2
                                )
                            }
                            canvas.drawPath(cp, p)
                        }
                        ShapeKind.BRACKET -> {
                            val bp = Path().apply {
                                moveTo(maxX - rw * 0.15f, minY); lineTo(minX + rw * 0.25f, minY)
                                lineTo(minX + rw * 0.25f, maxY); lineTo(maxX - rw * 0.15f, maxY)
                            }
                            canvas.drawPath(bp, p)
                        }
                        ShapeKind.CHECKMARK -> {
                            val ckp = Path().apply {
                                moveTo(minX + rw * 0.15f, minY + rh * 0.55f)
                                lineTo(minX + rw * 0.42f, minY + rh * 0.85f)
                                lineTo(minX + rw * 0.88f, minY + rh * 0.15f)
                            }
                            canvas.drawPath(ckp, p)
                        }
                        ShapeKind.CROSS -> {
                            canvas.drawLine(minX, minY, maxX, maxY, p)
                            canvas.drawLine(minX, maxY, maxX, minY, p)
                        }
                        else -> {
                            fillP?.let { canvas.drawRect(rectF, it) }
                            canvas.drawRect(rectF, p)
                        }
                    }
                    if (ann.showCenterPoint || ann.showIncircle || ann.showCircumcircle) {
                        val geo = computeShapeGeometryCircles(ann.shapeKind, minX, minY, maxX, maxY, yUpPdf = false)
                        if (ann.showIncircle && geo.inRadius > 1f) {
                            val ds = if (ann.incircleColorArgb != null || ann.incircleStrokeWidth != null) ann.incircleDashStyle else ann.geometryDashStyle
                            val lw = ann.incircleStrokeWidth ?: ann.geometryStrokeWidth ?: (ann.strokeWidth * 0.65f)
                            val geoStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = ann.incircleColorArgb ?: ann.geometryColorArgb ?: ann.colorArgb
                                alpha = (ann.opacity * 225).toInt().coerceIn(40, 255)
                                style = Paint.Style.STROKE
                                strokeWidth = (lw * (w / 420f)).coerceIn(1.5f, 16f)
                                when (ds) {
                                    StrokeDashStyle.SOLID -> Unit
                                    StrokeDashStyle.DASHED -> pathEffect = android.graphics.DashPathEffect(floatArrayOf(12f, 8f), 0f)
                                    StrokeDashStyle.DOTTED -> pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 6f), 0f)
                                }
                            }
                            canvas.drawCircle(geo.inCenterX, geo.inCenterY, geo.inRadius, geoStroke)
                        }
                        if (ann.showCircumcircle && geo.circumRadius > 1f) {
                            val ds = if (ann.circumcircleColorArgb != null || ann.circumcircleStrokeWidth != null) ann.circumcircleDashStyle else ann.geometryDashStyle
                            val lw = ann.circumcircleStrokeWidth ?: ann.geometryStrokeWidth ?: (ann.strokeWidth * 0.65f)
                            val geoStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = ann.circumcircleColorArgb ?: ann.geometryColorArgb ?: ann.colorArgb
                                alpha = (ann.opacity * 225).toInt().coerceIn(40, 255)
                                style = Paint.Style.STROKE
                                strokeWidth = (lw * (w / 420f)).coerceIn(1.5f, 16f)
                                when (ds) {
                                    StrokeDashStyle.SOLID -> Unit
                                    StrokeDashStyle.DASHED -> pathEffect = android.graphics.DashPathEffect(floatArrayOf(12f, 8f), 0f)
                                    StrokeDashStyle.DOTTED -> pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 6f), 0f)
                                }
                            }
                            canvas.drawCircle(geo.circumCenterX, geo.circumCenterY, geo.circumRadius, geoStroke)
                        }
                        if (ann.showCenterPoint) {
                            val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = ann.centerPointColorArgb ?: ann.geometryColorArgb ?: ann.colorArgb
                                style = Paint.Style.FILL
                            }
                            canvas.drawCircle(geo.cx, geo.cy, (w / 140f).coerceIn(3f, 8f), dotP)
                        }
                    }
                    canvas.restore()
                }
                AnnotationType.TEXT_BOX -> {
                    val leftPx = min(ann.left, ann.right) * w
                    val topPx = min(ann.top, ann.bottom) * h
                    val rightPx = max(ann.left, ann.right) * w
                    val bottomPx = max(ann.top, ann.bottom) * h
                    val padX = (4f * (w / 1080f)).coerceIn(2f, 10f)
                    val padY = (3f * (w / 1080f)).coerceIn(1f, 8f)
                    val boxW = (rightPx - leftPx - padX * 2f).toInt().coerceAtLeast(16)
                    val boxRect = android.graphics.RectF(leftPx, topPx, rightPx, bottomPx)
                    canvas.save()
                    if (ann.rotationDeg != 0f) {
                        canvas.rotate(ann.rotationDeg, boxRect.centerX(), boxRect.centerY())
                    }
                    ann.boxBgColorArgb?.let { bg ->
                        val bgP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = bg
                            alpha = (ann.opacity * ann.boxBgOpacity * 255).toInt().coerceIn(0, 255)
                            style = Paint.Style.FILL
                        }
                        canvas.drawRect(boxRect, bgP)
                    }
                    ann.boxBorderColorArgb?.let { br ->
                        val brP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = br
                            alpha = (ann.opacity * 255).toInt().coerceIn(0, 255)
                            style = Paint.Style.STROKE
                            strokeWidth = ann.boxBorderWidth * (w / 420f)
                        }
                        canvas.drawRect(boxRect, brP)
                    }
                    canvas.clipRect(boxRect)
                    val targetFontPx = (ann.fontSizeSp.coerceIn(4f, 140f) * (w / 380f)).coerceIn(5f, 600f)
                    val bmp = renderBengaliTextBitmap(
                        context, ann.text, targetFontPx, ann.colorArgb,
                        boxW, ann.fontChoice, ann.isBold, ann.isItalic, ann.isUnderline, ann.textAlign,
                        textHighlightColorArgb = ann.textHighlightColorArgb
                    )
                    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
                    }
                    val innerH = (bottomPx - topPx - padY * 2f).coerceAtLeast(8f)
                    val textDrawY = when (ann.textVerticalAlign) {
                        TextVerticalAlign.TOP -> topPx + padY
                        TextVerticalAlign.MIDDLE -> if (bmp.height >= innerH) topPx + padY else topPx + padY + (innerH - bmp.height) * 0.5f
                        TextVerticalAlign.BOTTOM -> if (bmp.height >= innerH) topPx + padY else bottomPx - padY - bmp.height
                    }
                    canvas.drawBitmap(bmp, leftPx + padX, textDrawY, bmpPaint)
                    canvas.restore()
                    bmp.recycle()
                }
                AnnotationType.IMAGE -> {
                    ann.mediaPath?.let { path ->
                        decodeSampledBitmap(path, 2400)?.let { rawBmp ->
                            val bmp = cropBitmapNormalized(rawBmp, ann)
                            val rf = android.graphics.RectF(min(ann.left, ann.right) * w, min(ann.top, ann.bottom) * h, max(ann.left, ann.right) * w, max(ann.top, ann.bottom) * h)
                            val cornerPx = (ann.imageCornerRadiusDp * (w / 420f)).coerceIn(0f, min(rf.width(), rf.height()) * 0.48f)
                            val borderPx = (ann.imageBorderWidthDp * (w / 420f)).coerceIn(0f, min(rf.width(), rf.height()) * 0.18f)
                            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                                alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
                                colorFilter = buildProImageColorFilter(ann)
                            }
                            canvas.save()
                            if (ann.rotationDeg != 0f) canvas.rotate(ann.rotationDeg, rf.centerX(), rf.centerY())
                            if (kotlin.math.abs(ann.imageStraightenDeg) > 0.05f) canvas.rotate(ann.imageStraightenDeg, rf.centerX(), rf.centerY())
                            if (ann.flipX || ann.flipY) canvas.scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, rf.centerX(), rf.centerY())
                            if (cornerPx > 0.5f) {
                                val clipPath = Path().apply { addRoundRect(rf, cornerPx, cornerPx, Path.Direction.CW) }
                                canvas.clipPath(clipPath)
                            }
                            canvas.drawBitmap(bmp, null, rf, imgPaint)
                            canvas.restore()
                            if (borderPx > 0.5f) {
                                canvas.save()
                                if (ann.rotationDeg != 0f) canvas.rotate(ann.rotationDeg, rf.centerX(), rf.centerY())
                                if (kotlin.math.abs(ann.imageStraightenDeg) > 0.05f) canvas.rotate(ann.imageStraightenDeg, rf.centerX(), rf.centerY())
                                if (ann.flipX || ann.flipY) canvas.scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, rf.centerX(), rf.centerY())
                                val halfB = borderPx * 0.5f
                                val brf = android.graphics.RectF(rf.left + halfB, rf.top + halfB, rf.right - halfB, rf.bottom - halfB)
                                val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    style = Paint.Style.STROKE
                                    strokeWidth = borderPx
                                    color = ann.imageBorderColorArgb
                                    alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
                                }
                                if (cornerPx > 0.5f) {
                                    canvas.drawRoundRect(brf, (cornerPx - halfB).coerceAtLeast(0f), (cornerPx - halfB).coerceAtLeast(0f), borderP)
                                } else {
                                    canvas.drawRect(brf, borderP)
                                }
                                canvas.restore()
                            }
                            if (bmp !== rawBmp) bmp.recycle()
                            rawBmp.recycle()
                        }
                    }
                }
                AnnotationType.SIGNATURE -> {
                    val bmp = renderSignatureBitmap(ann)
                    val rf = android.graphics.RectF(min(ann.left, ann.right) * w, min(ann.top, ann.bottom) * h, max(ann.left, ann.right) * w, max(ann.top, ann.bottom) * h)
                    val assetP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt() }
                    canvas.save()
                    if (ann.rotationDeg != 0f) canvas.rotate(ann.rotationDeg, rf.centerX(), rf.centerY())
                    if (ann.flipX || ann.flipY) canvas.scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, rf.centerX(), rf.centerY())
                    canvas.drawBitmap(bmp, null, rf, assetP)
                    canvas.restore()
                    bmp.recycle()
                }
                AnnotationType.STAMP -> {
                    val bmp = renderStampBitmap(context, ann)
                    val rf = android.graphics.RectF(min(ann.left, ann.right) * w, min(ann.top, ann.bottom) * h, max(ann.left, ann.right) * w, max(ann.top, ann.bottom) * h)
                    val assetP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt() }
                    canvas.save()
                    if (ann.rotationDeg != 0f) canvas.rotate(ann.rotationDeg, rf.centerX(), rf.centerY())
                    if (ann.flipX || ann.flipY) canvas.scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, rf.centerX(), rf.centerY())
                    canvas.drawBitmap(bmp, null, rf, assetP)
                    canvas.restore()
                    bmp.recycle()
                }
                AnnotationType.STICKER -> {
                    val bmp = renderStickerBitmap(ann)
                    val rf = android.graphics.RectF(min(ann.left, ann.right) * w, min(ann.top, ann.bottom) * h, max(ann.left, ann.right) * w, max(ann.top, ann.bottom) * h)
                    val assetP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt() }
                    canvas.save()
                    if (ann.rotationDeg != 0f) canvas.rotate(ann.rotationDeg, rf.centerX(), rf.centerY())
                    if (ann.flipX || ann.flipY) canvas.scale(if (ann.flipX) -1f else 1f, if (ann.flipY) -1f else 1f, rf.centerX(), rf.centerY())
                    canvas.drawBitmap(bmp, null, rf, assetP)
                    canvas.restore()
                    bmp.recycle()
                }
                AnnotationType.VOICE_NOTE -> {
                    val bmp = renderVoiceNoteBadgeBitmap(ann)
                    val rf = android.graphics.RectF(min(ann.left, ann.right) * w, min(ann.top, ann.bottom) * h, max(ann.left, ann.right) * w, max(ann.top, ann.bottom) * h)
                    val voiceP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
                    }
                    canvas.drawBitmap(bmp, null, rf, voiceP)
                    bmp.recycle()
                }
                AnnotationType.STICKY_NOTE -> {
                    val rf = android.graphics.RectF(
                        min(ann.left, ann.right) * w,
                        min(ann.top, ann.bottom) * h,
                        max(ann.left, ann.right) * w,
                        max(ann.top, ann.bottom) * h
                    )
                    val noteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ann.colorArgb
                        alpha = (ann.opacity.coerceIn(0.05f, 1f) * 235f).roundToInt().coerceIn(12, 255)
                        style = Paint.Style.FILL
                    }
                    val cr = (w * 0.012f).coerceIn(4f, 16f)
                    canvas.drawRoundRect(rf, cr, cr, noteBg)
                    if (ann.text.isNotBlank()) {
                        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = 0xFF0F172A.toInt()
                            alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
                            textSize = (rf.height() * 0.22f).coerceIn(10f, 28f)
                        }
                        val layout = StaticLayout.Builder.obtain(ann.text, 0, ann.text.length, tp, (rf.width() - cr).toInt().coerceAtLeast(16)).build()
                        canvas.save()
                        canvas.clipRect(rf)
                        canvas.translate(rf.left + cr * 0.5f, rf.top + cr * 0.5f)
                        layout.draw(canvas)
                        canvas.restore()
                    }
                }
                AnnotationType.INTERNAL_LINK -> {
                    val rf = android.graphics.RectF(
                        min(ann.left, ann.right) * w,
                        min(ann.top, ann.bottom) * h,
                        max(ann.left, ann.right) * w,
                        max(ann.top, ann.bottom) * h
                    )
                    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ann.colorArgb
                        alpha = (ann.opacity.coerceIn(0.05f, 1f) * 230f).roundToInt().coerceIn(12, 255)
                        style = Paint.Style.FILL
                    }
                    val cr = rf.height() * 0.45f
                    canvas.drawRoundRect(rf, cr, cr, bg)
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        alpha = (ann.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(12, 255)
                        textSize = (rf.height() * 0.46f).coerceIn(10f, 26f)
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    val fm = tp.fontMetrics
                    val cy = rf.centerY() - (fm.ascent + fm.descent) * 0.5f
                    val lbl = ann.text.ifBlank { "Page ${(ann.targetPageIndex ?: 0) + 1}" }
                    canvas.drawText(lbl, rf.centerX(), cy, tp)
                }
                AnnotationType.RESOURCE_OBJECT -> {
                    val rectF = android.graphics.RectF(
                        min(ann.left, ann.right) * w,
                        min(ann.top, ann.bottom) * h,
                        max(ann.left, ann.right) * w,
                        max(ann.top, ann.bottom) * h
                    )
                    canvas.save()
                    if (ann.rotationDeg != 0f) {
                        canvas.rotate(ann.rotationDeg, rectF.centerX(), rectF.centerY())
                    }
                    ResourceLibraryRenderer.drawResourceOnAndroidCanvas(
                        canvas = canvas,
                        resourceId = ann.resourceId ?: "chem.beaker",
                        bounds = rectF,
                        tintArgb = ann.colorArgb,
                        alphaFraction = ann.opacity
                    )
                    canvas.restore()
                }
                else -> Unit
            }
        }
    }

    fun printPdfFile(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun shareFile(context: Context, file: File, mimeType: String = "application/pdf") {
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name))
    }

    fun shareFiles(context: Context, files: List<File>, mimeType: String = "application/pdf") {
        val existing = files.filter { it.exists() }
        if (existing.isEmpty()) return
        if (existing.size == 1) {
            shareFile(context, existing.first(), mimeType)
            return
        }
        val uris = ArrayList<Uri>(existing.size)
        for (file in existing) {
            uris.add(
                androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            )
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "${existing.size} files"))
    }

    fun parsePageRanges(rangeText: String, totalPages: Int): List<Int> {
        val result = linkedSetOf<Int>()
        rangeText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
            if (part.contains("-")) {
                val bounds = part.split("-").mapNotNull { it.trim().toIntOrNull() }
                if (bounds.size == 2) {
                    val start = bounds[0].coerceIn(1, totalPages)
                    val end = bounds[1].coerceIn(1, totalPages)
                    if (start <= end) {
                        for (p in start..end) result.add(p - 1)
                    }
                }
            } else {
                part.toIntOrNull()?.let { p ->
                    if (p in 1..totalPages) result.add(p - 1)
                }
            }
        }
        return result.toList()
    }

    fun isPdfMagicBytes(rawBytes: ByteArray): Boolean {
        val scanLimit = min(rawBytes.size, 1024)
        for (i in 0..(scanLimit - 5)) {
            if (rawBytes[i] == '%'.code.toByte() &&
                rawBytes[i + 1] == 'P'.code.toByte() &&
                rawBytes[i + 2] == 'D'.code.toByte() &&
                rawBytes[i + 3] == 'F'.code.toByte() &&
                rawBytes[i + 4] == '-'.code.toByte()
            ) {
                return true
            }
        }
        return false
    }

    fun isUriPdfHeader(context: Context, uri: Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(1024)
            val read = input.read(buf)
            if (read >= 5) isPdfMagicBytes(buf.copyOf(read)) else false
        } ?: false
    }.getOrDefault(false)

    private class OoxmlArchive(file: File) : java.io.Closeable {
        private val zipFile: ZipFile = ZipFile(file)
        private val entriesByKey: Map<String, java.util.zip.ZipEntry>
        val rawKeys: List<String>

        init {
            val map = linkedMapOf<String, java.util.zip.ZipEntry>()
            val originals = mutableListOf<String>()
            val enumeration = zipFile.entries()
            while (enumeration.hasMoreElements()) {
                val entry = enumeration.nextElement()
                if (!entry.isDirectory) {
                    val key = entry.name.replace('\\', '/').trimStart('/')
                    originals.add(key)
                    map[key] = entry
                    map[key.lowercase(Locale.ROOT)] = entry
                }
            }
            entriesByKey = map
            rawKeys = originals
        }

        private fun findEntry(path: String): java.util.zip.ZipEntry? =
            entriesByKey[path] ?: entriesByKey[path.lowercase(Locale.ROOT)]

        fun contains(path: String): Boolean = findEntry(path) != null

        fun resolvePath(path: String): String? = when {
            entriesByKey.containsKey(path) -> path
            entriesByKey.containsKey(path.lowercase(Locale.ROOT)) -> path.lowercase(Locale.ROOT)
            else -> null
        }

        fun getBytes(path: String, maxBytes: Int = 24 * 1024 * 1024): ByteArray? {
            val entry = findEntry(path) ?: return null
            if (entry.size > maxBytes) return null
            return runCatching {
                zipFile.getInputStream(entry).use { it.readBytes() }
            }.getOrNull()
        }

        fun firstEntryBytesMatching(predicate: (String) -> Boolean): ByteArray? {
            val key = rawKeys.firstOrNull(predicate) ?: return null
            return getBytes(key)
        }

        fun decodeBitmap(path: String, maxDim: Int = 1400): Bitmap? {
            val entry = findEntry(path) ?: return null
            return runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                zipFile.getInputStream(entry).use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null
                var sample = 1
                val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
                while (maxSide / sample > maxDim && sample < 32) sample *= 2
                try {
                    val decOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    zipFile.getInputStream(entry).use { BitmapFactory.decodeStream(it, null, decOpts) }
                } catch (_: OutOfMemoryError) {
                    val fallbackOpts = BitmapFactory.Options().apply {
                        inSampleSize = (sample * 2).coerceAtMost(32)
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    zipFile.getInputStream(entry).use { BitmapFactory.decodeStream(it, null, fallbackOpts) }
                }
            }.getOrNull()
        }

        override fun close() {
            runCatching { zipFile.close() }
        }
    }

    private fun copyUriToTempFile(context: Context, uri: Uri, prefix: String): File? {
        val tmp = runCatching { File.createTempFile(prefix, ".tmp", context.cacheDir) }.getOrNull() ?: return null
        val ok = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } != null && tmp.exists() && tmp.length() > 0L
        }.getOrDefault(false)
        if (!ok) {
            runCatching { tmp.delete() }
            return null
        }
        return tmp
    }

    private fun readFilePrefix(file: File, count: Int = 16): ByteArray = runCatching {
        java.io.FileInputStream(file).use { fis ->
            val buf = ByteArray(count)
            val n = fis.read(buf)
            if (n <= 0) ByteArray(0) else buf.copyOf(n)
        }
    }.getOrDefault(ByteArray(0))

    private fun parseXmlDom(bytes: ByteArray): Element? = runCatching {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isValidating = false
        }
        factory.newDocumentBuilder().parse(bytes.inputStream()).documentElement
    }.getOrNull()

    private fun Element.localNameTag(): String = tagName.substringAfter(':')

    private fun Element.directChildren(localName: String): List<Element> {
        val out = mutableListOf<Element>()
        val nl = childNodes
        for (i in 0 until nl.length) {
            val n = nl.item(i)
            if (n is Element && n.localNameTag() == localName) out.add(n)
        }
        return out
    }

    private fun Element.firstDirectChild(localName: String): Element? {
        val nl = childNodes
        for (i in 0 until nl.length) {
            val n = nl.item(i)
            if (n is Element && n.localNameTag() == localName) return n
        }
        return null
    }

    private fun Element.allDescendants(localName: String): List<Element> {
        val out = mutableListOf<Element>()
        fun walk(el: Element) {
            val nl = el.childNodes
            for (i in 0 until nl.length) {
                val n = nl.item(i)
                if (n is Element) {
                    if (n.localNameTag() == localName) out.add(n)
                    walk(n)
                }
            }
        }
        walk(this)
        return out
    }

    private fun Element.attrAny(name: String): String? {
        if (hasAttribute(name)) return getAttribute(name)
        val attrs = attributes
        for (i in 0 until attrs.length) {
            val a = attrs.item(i)
            if (a.nodeName.substringAfter(':') == name) return a.nodeValue
        }
        return null
    }

    private fun parseOoxmlRelationships(relsBytes: ByteArray?, baseFolder: String): Map<String, Pair<String, String>> {
        // Maps rId -> (Type suffix, normalized zip path)
        val result = linkedMapOf<String, Pair<String, String>>()
        val root = relsBytes?.let { parseXmlDom(it) } ?: return result
        root.directChildren("Relationship").forEach { rel ->
            val id = rel.getAttribute("Id")
            val type = rel.getAttribute("Type")
            val target = rel.getAttribute("Target")
            if (id.isNotBlank() && target.isNotBlank() && !rel.getAttribute("TargetMode").equals("External", true)) {
                val resolved = normalizeZipPath(baseFolder, target)
                result[id] = type to resolved
            }
        }
        return result
    }

    private fun normalizeZipPath(baseDir: String, relative: String): String {
        val clean = relative.replace('\\', '/')
        val combined = if (clean.startsWith("/")) clean.trimStart('/') else {
            if (baseDir.isBlank()) clean else "$baseDir/$clean"
        }
        val parts = ArrayList<String>()
        combined.split('/').forEach { seg ->
            when (seg) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(seg)
            }
        }
        return parts.joinToString("/")
    }

    private fun parsePptClrMap(el: Element?): Map<String, String> {
        val map = linkedMapOf<String, String>()
        if (el == null) return map
        val keys = listOf("bg1", "tx1", "bg2", "tx2", "accent1", "accent2", "accent3", "accent4", "accent5", "accent6", "hlink", "folHlink")
        for (k in keys) {
            val v = el.attrAny(k)?.trim()
            if (!v.isNullOrBlank()) map[k] = v
        }
        return map
    }

    private fun parseOoxmlColorNode(
        container: Element?,
        themeColors: Map<String, Int>,
        clrMap: Map<String, String>? = null,
        phClr: Int? = null
    ): Int? {
        if (container == null) return null
        container.firstDirectChild("srgbClr")?.let { srgb ->
            val hex = srgb.getAttribute("val").trim()
            val parsed = when (hex.length) {
                6 -> runCatching { android.graphics.Color.parseColor("#$hex") }.getOrNull()
                8 -> runCatching { android.graphics.Color.parseColor("#$hex") }.getOrNull()
                else -> null
            } ?: return null
            return applyColorModifiers(srgb, parsed)
        }
        container.firstDirectChild("schemeClr")?.let { sc ->
            val key = sc.getAttribute("val").trim()
            if (key == "phClr" && phClr != null) {
                return applyColorModifiers(sc, phClr)
            }
            val mappedKey = clrMap?.get(key) ?: when (key) {
                "tx1" -> "dk1"
                "tx2" -> "dk2"
                "bg1" -> "lt1"
                "bg2" -> "lt2"
                else -> key
            }
            val base = themeColors[mappedKey] ?: themeColors[key] ?: when (mappedKey) {
                "dk1", "dk2", "tx1", "tx2" -> android.graphics.Color.parseColor("#1E293B")
                "lt1", "lt2", "bg1", "bg2" -> android.graphics.Color.WHITE
                else -> android.graphics.Color.parseColor("#2563EB")
            }
            return applyColorModifiers(sc, base)
        }
        container.firstDirectChild("sysClr")?.let { sys ->
            val hex = sys.attrAny("lastClr")?.trim()
            if (!hex.isNullOrBlank() && hex.length == 6) {
                val base = runCatching { android.graphics.Color.parseColor("#$hex") }.getOrNull() ?: return null
                return applyColorModifiers(sys, base)
            }
        }
        container.firstDirectChild("prstClr")?.let { pc ->
            val base = when (pc.getAttribute("val").lowercase(Locale.ROOT)) {
                "black" -> android.graphics.Color.BLACK
                "white" -> android.graphics.Color.WHITE
                "red" -> android.graphics.Color.RED
                "blue" -> android.graphics.Color.BLUE
                "green" -> android.graphics.Color.rgb(0, 128, 0)
                "yellow" -> android.graphics.Color.YELLOW
                "gray", "grey" -> android.graphics.Color.GRAY
                "dkgray", "darkgray", "darkgrey", "dkgrey" -> android.graphics.Color.DKGRAY
                "ltgray", "lightgray", "lightgrey", "ltgrey" -> android.graphics.Color.LTGRAY
                "cyan" -> android.graphics.Color.CYAN
                "magenta" -> android.graphics.Color.MAGENTA
                "orange" -> android.graphics.Color.rgb(255, 165, 0)
                else -> null
            } ?: return null
            return applyColorModifiers(pc, base)
        }
        return null
    }

    private fun applyColorModifiers(node: Element, baseColor: Int): Int {
        var r = android.graphics.Color.red(baseColor)
        var g = android.graphics.Color.green(baseColor)
        var b = android.graphics.Color.blue(baseColor)
        var a = android.graphics.Color.alpha(baseColor)
        node.firstDirectChild("alpha")?.getAttribute("val")?.toIntOrNull()?.let { v ->
            a = ((v / 100000f) * 255f).roundToInt().coerceIn(0, 255)
        }
        val lumMod = node.firstDirectChild("lumMod")?.getAttribute("val")?.toIntOrNull()
        val lumOff = node.firstDirectChild("lumOff")?.getAttribute("val")?.toIntOrNull()
        if (lumMod != null || lumOff != null) {
            // Apply lumMod/lumOff in HSL lightness space per OOXML DrawingML spec
            val rf = r / 255f
            val gf = g / 255f
            val bf = b / 255f
            val maxC = max(rf, max(gf, bf))
            val minC = min(rf, min(gf, bf))
            val d = maxC - minC
            var l = (maxC + minC) * 0.5f
            val s = if (d < 1e-5f) 0f else d / (1f - abs(2f * l - 1f)).coerceAtLeast(1e-5f)
            val h = when {
                d < 1e-5f -> 0f
                maxC == rf -> ((gf - bf) / d + (if (gf < bf) 6f else 0f)) / 6f
                maxC == gf -> ((bf - rf) / d + 2f) / 6f
                else -> ((rf - gf) / d + 4f) / 6f
            }
            if (lumMod != null) l *= (lumMod / 100000f)
            if (lumOff != null) l += (lumOff / 100000f)
            l = l.coerceIn(0f, 1f)
            if (s < 1e-5f) {
                val v = (l * 255f).roundToInt().coerceIn(0, 255)
                r = v; g = v; b = v
            } else {
                fun hue2rgb(p: Float, q: Float, tIn: Float): Float {
                    var t = tIn
                    if (t < 0f) t += 1f
                    if (t > 1f) t -= 1f
                    return when {
                        t < 1f / 6f -> p + (q - p) * 6f * t
                        t < 0.5f -> q
                        t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
                        else -> p
                    }
                }
                val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
                val p = 2f * l - q
                r = (hue2rgb(p, q, h + 1f / 3f) * 255f).roundToInt().coerceIn(0, 255)
                g = (hue2rgb(p, q, h) * 255f).roundToInt().coerceIn(0, 255)
                b = (hue2rgb(p, q, h - 1f / 3f) * 255f).roundToInt().coerceIn(0, 255)
            }
        }
        node.firstDirectChild("tint")?.getAttribute("val")?.toIntOrNull()?.let { v ->
            val f = (v / 100000f).coerceIn(0f, 1f)
            r = (r * f + 255f * (1f - f)).roundToInt().coerceIn(0, 255)
            g = (g * f + 255f * (1f - f)).roundToInt().coerceIn(0, 255)
            b = (b * f + 255f * (1f - f)).roundToInt().coerceIn(0, 255)
        }
        node.firstDirectChild("shade")?.getAttribute("val")?.toIntOrNull()?.let { v ->
            val f = (v / 100000f).coerceIn(0f, 1f)
            r = (r * f).roundToInt().coerceIn(0, 255)
            g = (g * f).roundToInt().coerceIn(0, 255)
            b = (b * f).roundToInt().coerceIn(0, 255)
        }
        return android.graphics.Color.argb(a, r, g, b)
    }

    private fun normalizeOoxmlBulletChar(raw: String?): String {
        if (raw.isNullOrEmpty()) return "•"
        val ch = raw[0]
        return when (ch.code) {
            0xF0B7, 0xF06C, 0xF09F, 0x2022 -> "•"
            0xF0A7, 0xF0A8, 0x25AA, 0x25A0 -> "▪"
            0xF076, 0xF0D8, 0x25B8, 0x27A2 -> "▸"
            0xF0FC, 0x2713, 0x2714 -> "✓"
            0xF02D, 0x2013 -> "–"
            in 0xF000..0xF8FF -> "•"
            else -> raw
        }
    }

    private fun formatOoxmlNumber(numFmt: String?, value: Int): String {
        val v = value.coerceAtLeast(1)
        return when {
            numFmt == null -> "$v."
            numFmt.contains("lowerLetter", true) || numFmt.contains("alphaLc", true) -> {
                val c = ('a'.code + ((v - 1) % 26)).toChar()
                "$c"
            }
            numFmt.contains("upperLetter", true) || numFmt.contains("alphaUc", true) -> {
                val c = ('A'.code + ((v - 1) % 26)).toChar()
                "$c"
            }
            numFmt.contains("lowerRoman", true) || numFmt.contains("romanLc", true) -> toRomanNumeral(v).lowercase(Locale.ROOT)
            numFmt.contains("upperRoman", true) || numFmt.contains("romanUc", true) -> toRomanNumeral(v)
            else -> "$v"
        }
    }

    private fun toRomanNumeral(num: Int): String {
        val vals = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
        val syms = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
        var rem = num.coerceIn(1, 3999)
        val sb = StringBuilder()
        for (i in vals.indices) {
            while (rem >= vals[i]) {
                sb.append(syms[i])
                rem -= vals[i]
            }
        }
        return sb.toString()
    }

    private fun drawBitmapWithSrcRect(
        canvas: Canvas,
        bmp: Bitmap,
        dstRect: android.graphics.RectF,
        blipFillEl: Element?
    ) {
        val srcRectEl = blipFillEl?.firstDirectChild("srcRect")
        val lPct = (srcRectEl?.attrAny("l")?.toFloatOrNull() ?: 0f) / 100000f
        val tPct = (srcRectEl?.attrAny("t")?.toFloatOrNull() ?: 0f) / 100000f
        val rPct = (srcRectEl?.attrAny("r")?.toFloatOrNull() ?: 0f) / 100000f
        val bPct = (srcRectEl?.attrAny("b")?.toFloatOrNull() ?: 0f) / 100000f
        val sl = (bmp.width * lPct).roundToInt().coerceIn(0, (bmp.width - 2).coerceAtLeast(0))
        val st = (bmp.height * tPct).roundToInt().coerceIn(0, (bmp.height - 2).coerceAtLeast(0))
        val sr = (bmp.width * (1f - rPct)).roundToInt().coerceIn(sl + 1, bmp.width)
        val sb = (bmp.height * (1f - bPct)).roundToInt().coerceIn(st + 1, bmp.height)
        val srcRect = if (lPct != 0f || tPct != 0f || rPct != 0f || bPct != 0f) {
            android.graphics.Rect(sl, st, sr, sb)
        } else null
        canvas.drawBitmap(bmp, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    }

    private data class PptFmtScheme(
        val fillStyleNodes: List<Element> = emptyList(),
        val bgFillStyleNodes: List<Element> = emptyList(),
        val lnStyleNodes: List<Element> = emptyList()
    )

    private fun parsePptThemeColorsAndFmt(archive: OoxmlArchive): Pair<Map<String, Int>, PptFmtScheme> {
        val map = linkedMapOf(
            "dk1" to android.graphics.Color.parseColor("#0F172A"),
            "lt1" to android.graphics.Color.WHITE,
            "dk2" to android.graphics.Color.parseColor("#334155"),
            "lt2" to android.graphics.Color.parseColor("#F1F5F9"),
            "accent1" to android.graphics.Color.parseColor("#2563EB"),
            "accent2" to android.graphics.Color.parseColor("#DC2626"),
            "accent3" to android.graphics.Color.parseColor("#16A34A"),
            "accent4" to android.graphics.Color.parseColor("#9333EA"),
            "accent5" to android.graphics.Color.parseColor("#0891B2"),
            "accent6" to android.graphics.Color.parseColor("#EA580C"),
            "hlink" to android.graphics.Color.parseColor("#2563EB"),
            "folHlink" to android.graphics.Color.parseColor("#7C3AED")
        )
        val themeEntry = archive.getBytes("ppt/theme/theme1.xml")
            ?: archive.firstEntryBytesMatching { it.startsWith("ppt/theme/theme", true) && it.endsWith(".xml", true) }
            ?: return map to PptFmtScheme()
        val root = parseXmlDom(themeEntry) ?: return map to PptFmtScheme()
        val clrScheme = root.allDescendants("clrScheme").firstOrNull()
        if (clrScheme != null) {
            val nl = clrScheme.childNodes
            for (i in 0 until nl.length) {
                val node = nl.item(i)
                if (node is Element) {
                    val key = node.localNameTag()
                    val srgb = node.firstDirectChild("srgbClr")?.getAttribute("val")
                    val sysLast = node.firstDirectChild("sysClr")?.getAttribute("lastClr")
                    val hex = srgb ?: sysLast
                    if (!hex.isNullOrBlank()) {
                        runCatching { android.graphics.Color.parseColor("#$hex") }.getOrNull()?.let { map[key] = it }
                    }
                }
            }
        }
        val fmtEl = root.allDescendants("fmtScheme").firstOrNull()
        fun childElements(parent: Element?): List<Element> {
            if (parent == null) return emptyList()
            val res = mutableListOf<Element>()
            val nl = parent.childNodes
            for (i in 0 until nl.length) {
                (nl.item(i) as? Element)?.let { res.add(it) }
            }
            return res
        }
        val fmtScheme = PptFmtScheme(
            fillStyleNodes = childElements(fmtEl?.firstDirectChild("fillStyleLst")),
            bgFillStyleNodes = childElements(fmtEl?.firstDirectChild("bgFillStyleLst")),
            lnStyleNodes = childElements(fmtEl?.firstDirectChild("lnStyleLst"))
        )
        return map to fmtScheme
    }

    private fun applyBengaliTypefaceRuns(
        ssb: SpannableStringBuilder,
        start: Int,
        end: Int,
        bengaliTypeface: Typeface?
    ) {
        if (bengaliTypeface == null || end <= start || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        var i = start
        while (i < end) {
            val isBn = ssb[i].code in 0x0980..0x09FF
            if (isBn) {
                val runStart = i
                while (i < end && (ssb[i].code in 0x0980..0x09FF || ssb[i] == ' ' || ssb[i] == '\u200C' || ssb[i] == '\u200D')) {
                    i++
                }
                ssb.setSpan(TypefaceSpan(bengaliTypeface), runStart, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else {
                i++
            }
        }
    }

    private data class WordStyleSpec(
        val basedOn: String? = null,
        val sizePx: Float? = null,
        val bold: Boolean? = null,
        val italic: Boolean? = null,
        val underline: Boolean? = null,
        val color: Int? = null,
        val align: Layout.Alignment? = null,
        val spaceBeforePx: Float? = null,
        val spaceAfterPx: Float? = null,
        val lineMult: Float? = null,
        val leftIndentPx: Float? = null,
        val firstLineIndentPx: Float? = null
    )

    private data class WordNumLevel(
        val start: Int = 1,
        val numFmt: String = "bullet",
        val lvlText: String = "•",
        val leftPx: Float = 36f,
        val hangingPx: Float = 24f
    )

    private data class WordCellSpec(
        val paragraphs: List<WordBlock.Paragraph>,
        val gridSpan: Int = 1,
        val bgColor: Int? = null,
        val borderColor: Int? = null
    )

    private sealed interface WordBlock {
        data object PageBreak : WordBlock
        data class Paragraph(
            val text: SpannableStringBuilder,
            val plain: String,
            val align: Layout.Alignment,
            val spaceBeforePx: Float,
            val spaceAfterPx: Float,
            val lineMult: Float = 1.15f,
            val leftIndentPx: Float = 0f,
            val rightIndentPx: Float = 0f,
            val firstLineIndentPx: Float = 0f,
            val bgColor: Int? = null,
            val bottomBorderColor: Int? = null,
            val bottomBorderWidthPx: Float = 0f,
            val leftBorderColor: Int? = null,
            val leftBorderWidthPx: Float = 0f
        ) : WordBlock
        data class ImageBlock(val bmp: Bitmap) : WordBlock
        data class TableBlock(
            val rows: List<List<WordCellSpec>>,
            val gridColWeights: List<Float>,
            val hasTableHeaderRow: Boolean = false
        ) : WordBlock
    }

    /**
     * Converts a Word (.docx / .doc) file URI into a crisp multi-page PDF preserving section size, margins,
     * 150 DPI exact typography, docDefaults + basedOn style inheritance, numbering lists, paragraph spacing/borders,
     * headers/footers, textboxes, proportional/merged/shaded tables, inline/anchored images, and binary .doc PieceTables.
     */
    @SuppressLint("ResourceType")
    suspend fun convertWordToPdf(
        context: Context,
        uri: Uri,
        outputFile: File,
        onProgress: ((Float) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        var tempInput: File? = null
        var archive: OoxmlArchive? = null
        val blocks = mutableListOf<WordBlock>()
        try {
            onProgress?.invoke(0.05f)
            tempInput = copyUriToTempFile(context, uri, "word_in_") ?: return@withContext false
            val prefix = readFilePrefix(tempInput, 16)
            if (isPdfMagicBytes(prefix)) {
                outputFile.parentFile?.mkdirs()
                tempInput.copyTo(outputFile, overwrite = true)
                onProgress?.invoke(1f)
                return@withContext outputFile.exists() && outputFile.length() > 0L
            }
            val isZip = prefix.size >= 4 && prefix[0] == 'P'.code.toByte() && prefix[1] == 'K'.code.toByte()
            archive = if (isZip) runCatching { OoxmlArchive(tempInput) }.getOrNull() else null
            onProgress?.invoke(0.2f)

            val bengaliTypeface = runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_bengali) }.getOrNull()
            val wordThemeColors = linkedMapOf<String, Int>().apply {
                archive?.getBytes("word/theme/theme1.xml")?.let { parseXmlDom(it) }?.allDescendants("clrScheme")?.firstOrNull()?.let { clr ->
                    val nl = clr.childNodes
                    for (i in 0 until nl.length) {
                        val node = nl.item(i) as? Element ?: continue
                        val hex = node.firstDirectChild("srgbClr")?.getAttribute("val")
                            ?: node.firstDirectChild("sysClr")?.getAttribute("lastClr")
                        if (!hex.isNullOrBlank()) {
                            runCatching { android.graphics.Color.parseColor("#$hex") }.getOrNull()?.let { put(node.localNameTag(), it) }
                        }
                    }
                }
            }

            // 150 DPI metrics: 1440 twips = 1 inch = 150px; 1 pt = 150/72 px; 1 half-point = 150/144 px
            val pxPerTwip = 150f / 1440f
            val pxPerHalfPt = 150f / 144f

            var pageW = 1240
            var pageH = 1754
            var marginLeft = 104f
            var marginRight = 104f
            var marginTop = 104f
            var marginBottom = 104f
            var headerText = ""
            var footerText = ""

            val docXmlBytes = archive?.getBytes("word/document.xml")
            if (docXmlBytes != null && archive != null) {
                val rels = parseOoxmlRelationships(archive.getBytes("word/_rels/document.xml.rels"), "word")
                val rawStylesMap = linkedMapOf<String, WordStyleSpec>()
                var docDefaultSpec = WordStyleSpec(sizePx = 23f)

                fun extractStyleSpec(pPr: Element?, rPr: Element?, basedOn: String? = null): WordStyleSpec {
                    val szHp = rPr?.firstDirectChild("sz")?.attrAny("val")?.toFloatOrNull()
                    val bEl = rPr?.firstDirectChild("b")
                    val isB = bEl?.let { it.attrAny("val") != "0" && it.attrAny("val") != "false" }
                    val iEl = rPr?.firstDirectChild("i")
                    val isI = iEl?.let { it.attrAny("val") != "0" && it.attrAny("val") != "false" }
                    val uEl = rPr?.firstDirectChild("u")
                    val isU = uEl?.let { it.attrAny("val") != "none" }
                    val colEl = rPr?.firstDirectChild("color")
                    val colHex = colEl?.attrAny("val")?.takeIf { it.length == 6 && !it.equals("auto", true) }
                    val themeKey = colEl?.attrAny("themeColor")
                    val col = colHex?.let { runCatching { android.graphics.Color.parseColor("#$it") }.getOrNull() }
                        ?: themeKey?.let { wordThemeColors[it] }
                    val jc = when (pPr?.firstDirectChild("jc")?.attrAny("val")) {
                        "center" -> Layout.Alignment.ALIGN_CENTER
                        "right", "end" -> Layout.Alignment.ALIGN_OPPOSITE
                        else -> null
                    }
                    val spEl = pPr?.firstDirectChild("spacing")
                    val spBef = spEl?.attrAny("before")?.toFloatOrNull()?.times(pxPerTwip)
                    val spAft = spEl?.attrAny("after")?.toFloatOrNull()?.times(pxPerTwip)
                    val lineRaw = spEl?.attrAny("line")?.toFloatOrNull()
                    val lineRule = spEl?.attrAny("lineRule")
                    val lineMult = if (lineRaw != null && (lineRule == null || lineRule == "auto")) {
                        (lineRaw / 240f).coerceIn(0.95f, 2.2f)
                    } else null
                    val indEl = pPr?.firstDirectChild("ind")
                    val indL = (indEl?.attrAny("left") ?: indEl?.attrAny("start"))?.toFloatOrNull()?.times(pxPerTwip)
                    val indFirst = indEl?.attrAny("firstLine")?.toFloatOrNull()?.times(pxPerTwip)
                        ?: indEl?.attrAny("hanging")?.toFloatOrNull()?.times(-pxPerTwip)
                    return WordStyleSpec(
                        basedOn = basedOn,
                        sizePx = szHp?.let { it * pxPerHalfPt },
                        bold = isB,
                        italic = isI,
                        underline = isU,
                        color = col,
                        align = jc,
                        spaceBeforePx = spBef,
                        spaceAfterPx = spAft,
                        lineMult = lineMult,
                        leftIndentPx = indL,
                        firstLineIndentPx = indFirst
                    )
                }

                val stylesRoot = archive.getBytes("word/styles.xml")?.let { parseXmlDom(it) }
                stylesRoot?.firstDirectChild("docDefaults")?.let { dd ->
                    val rDef = dd.firstDirectChild("rPrDefault")?.firstDirectChild("rPr")
                    val pDef = dd.firstDirectChild("pPrDefault")?.firstDirectChild("pPr")
                    val parsed = extractStyleSpec(pDef, rDef)
                    docDefaultSpec = docDefaultSpec.copy(
                        sizePx = parsed.sizePx ?: docDefaultSpec.sizePx,
                        bold = parsed.bold,
                        italic = parsed.italic,
                        underline = parsed.underline,
                        color = parsed.color,
                        align = parsed.align,
                        spaceBeforePx = parsed.spaceBeforePx,
                        spaceAfterPx = parsed.spaceAfterPx ?: 12f,
                        lineMult = parsed.lineMult ?: 1.15f
                    )
                }
                stylesRoot?.allDescendants("style")?.forEach { st ->
                    val styleId = st.attrAny("styleId") ?: return@forEach
                    val basedOn = st.firstDirectChild("basedOn")?.attrAny("val")
                    rawStylesMap[styleId] = extractStyleSpec(st.firstDirectChild("pPr"), st.firstDirectChild("rPr"), basedOn)
                }

                val resolvedStylesCache = hashMapOf<String, WordStyleSpec>()
                fun resolveStyle(styleId: String?, depth: Int = 0): WordStyleSpec? {
                    if (styleId.isNullOrBlank() || depth > 8) return null
                    resolvedStylesCache[styleId]?.let { return it }
                    val own = rawStylesMap[styleId] ?: return null
                    val parent = resolveStyle(own.basedOn, depth + 1) ?: docDefaultSpec
                    val merged = WordStyleSpec(
                        sizePx = own.sizePx ?: parent.sizePx,
                        bold = own.bold ?: parent.bold,
                        italic = own.italic ?: parent.italic,
                        underline = own.underline ?: parent.underline,
                        color = own.color ?: parent.color,
                        align = own.align ?: parent.align,
                        spaceBeforePx = own.spaceBeforePx ?: parent.spaceBeforePx,
                        spaceAfterPx = own.spaceAfterPx ?: parent.spaceAfterPx,
                        lineMult = own.lineMult ?: parent.lineMult,
                        leftIndentPx = own.leftIndentPx ?: parent.leftIndentPx,
                        firstLineIndentPx = own.firstLineIndentPx ?: parent.firstLineIndentPx
                    )
                    resolvedStylesCache[styleId] = merged
                    return merged
                }

                // Parse word/numbering.xml for numbered & bulleted lists
                val abstractNums = hashMapOf<String, Map<Int, WordNumLevel>>()
                val numToAbstract = hashMapOf<String, String>()
                val numCounters = hashMapOf<Pair<String, Int>, Int>()
                archive.getBytes("word/numbering.xml")?.let { parseXmlDom(it) }?.let { numRoot ->
                    numRoot.directChildren("abstractNum").forEach { absEl ->
                        val absId = absEl.attrAny("abstractNumId") ?: return@forEach
                        val lvls = hashMapOf<Int, WordNumLevel>()
                        absEl.directChildren("lvl").forEach { lvlEl ->
                            val ilvl = lvlEl.attrAny("ilvl")?.toIntOrNull() ?: 0
                            val start = lvlEl.firstDirectChild("start")?.attrAny("val")?.toIntOrNull() ?: 1
                            val fmt = lvlEl.firstDirectChild("numFmt")?.attrAny("val") ?: "bullet"
                            val txt = lvlEl.firstDirectChild("lvlText")?.attrAny("val") ?: "•"
                            val ind = lvlEl.firstDirectChild("pPr")?.firstDirectChild("ind")
                            val leftPx = (ind?.attrAny("left") ?: ind?.attrAny("start"))?.toFloatOrNull()?.times(pxPerTwip) ?: ((ilvl + 1) * 34f)
                            val hangingPx = ind?.attrAny("hanging")?.toFloatOrNull()?.times(pxPerTwip) ?: 22f
                            lvls[ilvl] = WordNumLevel(start, fmt, txt, leftPx, hangingPx)
                        }
                        abstractNums[absId] = lvls
                    }
                    numRoot.directChildren("num").forEach { numEl ->
                        val numId = numEl.attrAny("numId") ?: return@forEach
                        val absId = numEl.firstDirectChild("abstractNumId")?.attrAny("val") ?: return@forEach
                        numToAbstract[numId] = absId
                    }
                }

                val docRoot = parseXmlDom(docXmlBytes)
                val body = docRoot?.firstDirectChild("body")
                if (body != null) {
                    val sectPr = body.firstDirectChild("sectPr")
                        ?: body.allDescendants("sectPr").lastOrNull()
                    sectPr?.firstDirectChild("pgSz")?.let { pgSz ->
                        val wTwips = pgSz.attrAny("w")?.toFloatOrNull()
                        val hTwips = pgSz.attrAny("h")?.toFloatOrNull()
                        if (wTwips != null && hTwips != null && wTwips > 1440f && hTwips > 1440f) {
                            pageW = (wTwips * pxPerTwip).roundToInt().coerceIn(720, 2400)
                            pageH = (hTwips * pxPerTwip).roundToInt().coerceIn(720, 2800)
                        }
                    }
                    sectPr?.firstDirectChild("pgMar")?.let { pgMar ->
                        pgMar.attrAny("left")?.toFloatOrNull()?.let { marginLeft = (it * pxPerTwip).coerceIn(42f, pageW * 0.25f) }
                        pgMar.attrAny("right")?.toFloatOrNull()?.let { marginRight = (it * pxPerTwip).coerceIn(42f, pageW * 0.25f) }
                        pgMar.attrAny("top")?.toFloatOrNull()?.let { marginTop = (it * pxPerTwip).coerceIn(42f, pageH * 0.22f) }
                        pgMar.attrAny("bottom")?.toFloatOrNull()?.let { marginBottom = (it * pxPerTwip).coerceIn(42f, pageH * 0.22f) }
                    }
                    // Extract optional default header / footer label
                    sectPr?.directChildren("headerReference")?.firstOrNull { ref ->
                        val t = ref.attrAny("type")
                        t == null || t == "default"
                    }?.attrAny("id")?.let { rId ->
                        val path = rels[rId]?.second
                        if (path != null) {
                            headerText = archive.getBytes(path)
                                ?.let { parseXmlDom(it) }?.allDescendants("t")
                                ?.joinToString(" ") { it.textContent ?: "" }?.trim().orEmpty()
                        }
                    }
                    sectPr?.directChildren("footerReference")?.firstOrNull { ref ->
                        val t = ref.attrAny("type")
                        t == null || t == "default"
                    }?.attrAny("id")?.let { rId ->
                        val path = rels[rId]?.second
                        if (path != null) {
                            footerText = archive.getBytes(path)
                                ?.let { parseXmlDom(it) }?.allDescendants("t")
                                ?.joinToString(" ") { it.textContent ?: "" }?.trim().orEmpty()
                        }
                    }

                    fun parseParagraphElement(pEl: Element, inTable: Boolean = false): Pair<WordBlock.Paragraph?, List<Bitmap>> {
                        val pPr = pEl.firstDirectChild("pPr")
                        val pStyleId = pPr?.firstDirectChild("pStyle")?.attrAny("val")
                        val pStyle = resolveStyle(pStyleId)
                        val headingLevel = pStyleId?.let {
                            when {
                                it.contains("Title", true) -> 0
                                it.contains("Subtitle", true) -> 2
                                it.contains("Heading1", true) || it == "1" -> 1
                                it.contains("Heading2", true) || it == "2" -> 2
                                it.contains("Heading3", true) || it == "3" -> 3
                                else -> null
                            }
                        }
                        var align = pStyle?.align ?: docDefaultSpec.align ?: Layout.Alignment.ALIGN_NORMAL
                        pPr?.firstDirectChild("jc")?.attrAny("val")?.let { jc ->
                            align = when (jc) {
                                "center" -> Layout.Alignment.ALIGN_CENTER
                                "right", "end" -> Layout.Alignment.ALIGN_OPPOSITE
                                else -> Layout.Alignment.ALIGN_NORMAL
                            }
                        }
                        val paraBgHex = pPr?.firstDirectChild("shd")?.attrAny("fill")
                            ?.takeIf { it.length == 6 && !it.equals("auto", true) }
                        val paraBg = paraBgHex?.let { runCatching { android.graphics.Color.parseColor("#$it") }.getOrNull() }

                        val pBdr = pPr?.firstDirectChild("pBdr")
                        val botBdrEl = pBdr?.firstDirectChild("bottom")?.takeIf { it.attrAny("val") != "none" && it.attrAny("val") != "nil" }
                        val botBdrCol = botBdrEl?.attrAny("color")?.takeIf { it.length == 6 && !it.equals("auto", true) }
                            ?.let { runCatching { android.graphics.Color.parseColor("#$it") }.getOrNull() }
                            ?: if (botBdrEl != null) android.graphics.Color.parseColor("#94A3B8") else null
                        val botBdrW = ((botBdrEl?.attrAny("sz")?.toFloatOrNull() ?: 4f) / 8f * (150f / 72f)).coerceIn(1.5f, 8f)

                        val leftBdrEl = pBdr?.firstDirectChild("left")?.takeIf { it.attrAny("val") != "none" && it.attrAny("val") != "nil" }
                        val leftBdrCol = leftBdrEl?.attrAny("color")?.takeIf { it.length == 6 && !it.equals("auto", true) }
                            ?.let { runCatching { android.graphics.Color.parseColor("#$it") }.getOrNull() }
                            ?: if (leftBdrEl != null) android.graphics.Color.parseColor("#2563EB") else null
                        val leftBdrW = ((leftBdrEl?.attrAny("sz")?.toFloatOrNull() ?: 12f) / 8f * (150f / 72f)).coerceIn(2f, 10f)

                        val spEl = pPr?.firstDirectChild("spacing")
                        val spBef = spEl?.attrAny("before")?.toFloatOrNull()?.times(pxPerTwip)
                            ?: pStyle?.spaceBeforePx
                            ?: docDefaultSpec.spaceBeforePx
                            ?: if (headingLevel != null) 14f else 0f
                        val spAft = spEl?.attrAny("after")?.toFloatOrNull()?.times(pxPerTwip)
                            ?: pStyle?.spaceAfterPx
                            ?: docDefaultSpec.spaceAfterPx
                            ?: if (inTable) 4f else if (headingLevel != null) 12f else 10f
                        val lineRaw = spEl?.attrAny("line")?.toFloatOrNull()
                        val lineRule = spEl?.attrAny("lineRule")
                        val lineMult = if (lineRaw != null && (lineRule == null || lineRule == "auto")) {
                            (lineRaw / 240f).coerceIn(0.95f, 2.2f)
                        } else pStyle?.lineMult ?: docDefaultSpec.lineMult ?: 1.15f

                        val indEl = pPr?.firstDirectChild("ind")
                        var leftIndent = (indEl?.attrAny("left") ?: indEl?.attrAny("start"))?.toFloatOrNull()?.times(pxPerTwip)
                            ?: pStyle?.leftIndentPx ?: 0f
                        val rightIndent = (indEl?.attrAny("right") ?: indEl?.attrAny("end"))?.toFloatOrNull()?.times(pxPerTwip) ?: 0f
                        var firstLineIndent = indEl?.attrAny("firstLine")?.toFloatOrNull()?.times(pxPerTwip)
                            ?: indEl?.attrAny("hanging")?.toFloatOrNull()?.times(-pxPerTwip)
                            ?: pStyle?.firstLineIndentPx ?: 0f

                        val ssb = SpannableStringBuilder()
                        val numPr = pPr?.firstDirectChild("numPr")
                        if (numPr != null) {
                            val numId = numPr.firstDirectChild("numId")?.attrAny("val")
                            val ilvl = numPr.firstDirectChild("ilvl")?.attrAny("val")?.toIntOrNull() ?: 0
                            val absId = numId?.let { numToAbstract[it] }
                            val lvlSpec = absId?.let { abstractNums[it]?.get(ilvl) }
                            val marker = if (lvlSpec != null && numId != null) {
                                if (leftIndent == 0f) leftIndent = lvlSpec.leftPx
                                if (firstLineIndent == 0f) firstLineIndent = -lvlSpec.hangingPx
                                if (lvlSpec.numFmt == "bullet") {
                                    "${normalizeOoxmlBulletChar(lvlSpec.lvlText)}  "
                                } else {
                                    for (sub in (ilvl + 1)..8) numCounters.remove(numId to sub)
                                    val key = numId to ilvl
                                    val nextVal = (numCounters[key] ?: (lvlSpec.start - 1)) + 1
                                    numCounters[key] = nextVal
                                    val numToken = formatOoxmlNumber(lvlSpec.numFmt, nextVal)
                                    val renderedTxt = lvlSpec.lvlText.replace("%${ilvl + 1}", numToken)
                                    "$renderedTxt  "
                                }
                            } else {
                                if (leftIndent == 0f) leftIndent = (ilvl + 1) * 32f
                                "•  "
                            }
                            val mStart = ssb.length
                            ssb.append(marker)
                            val markerSz = pStyle?.sizePx ?: docDefaultSpec.sizePx ?: 23f
                            ssb.setSpan(AbsoluteSizeSpan(markerSz.roundToInt(), false), mStart, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }

                        val inlineImages = mutableListOf<Bitmap>()

                        fun appendParagraphChildren(parent: Element) {
                            val cnl = parent.childNodes
                            for (ci in 0 until cnl.length) {
                                val cn = cnl.item(ci) as? Element ?: continue
                                when (cn.localNameTag()) {
                                    "r" -> {
                                        val rPr = cn.firstDirectChild("rPr")
                                        val rStyle = resolveStyle(rPr?.firstDirectChild("rStyle")?.attrAny("val"))
                                        val bNode = rPr?.firstDirectChild("b")
                                        val isBold = when {
                                            bNode != null -> bNode.attrAny("val") != "0" && bNode.attrAny("val") != "false"
                                            rStyle?.bold != null -> rStyle.bold
                                            pStyle?.bold != null -> pStyle.bold
                                            docDefaultSpec.bold != null -> docDefaultSpec.bold
                                            else -> headingLevel != null
                                        }
                                        val iNode = rPr?.firstDirectChild("i")
                                        val isItalic = when {
                                            iNode != null -> iNode.attrAny("val") != "0" && iNode.attrAny("val") != "false"
                                            rStyle?.italic != null -> rStyle.italic
                                            else -> pStyle?.italic ?: false
                                        }
                                        val isUnder = rPr?.firstDirectChild("u")?.let { uEl -> uEl.attrAny("val") != "none" }
                                            ?: (rStyle?.underline == true || pStyle?.underline == true)
                                        val szHp = rPr?.firstDirectChild("sz")?.attrAny("val")?.toFloatOrNull()
                                        val defaultBasePx = docDefaultSpec.sizePx ?: 23f
                                        val fontPx = when {
                                            szHp != null -> (szHp * pxPerHalfPt).coerceIn(14f, 110f)
                                            rStyle?.sizePx != null -> rStyle.sizePx.coerceIn(14f, 110f)
                                            pStyle?.sizePx != null -> pStyle.sizePx.coerceIn(14f, 110f)
                                            headingLevel == 0 -> 44f
                                            headingLevel == 1 -> 36f
                                            headingLevel == 2 -> 30f
                                            headingLevel == 3 -> 26f
                                            else -> if (inTable) min(21f, defaultBasePx) else defaultBasePx
                                        }
                                        val colNode = rPr?.firstDirectChild("color")
                                        val fgHex = colNode?.attrAny("val")?.takeIf { it.length == 6 && !it.equals("auto", true) }
                                        val fgTheme = colNode?.attrAny("themeColor")?.let { wordThemeColors[it] }
                                        val fgColor = fgHex?.let { runCatching { android.graphics.Color.parseColor("#$it") }.getOrNull() }
                                            ?: fgTheme
                                            ?: rStyle?.color
                                            ?: pStyle?.color
                                            ?: docDefaultSpec.color
                                            ?: if (headingLevel != null) android.graphics.Color.parseColor("#1E3A8A") else android.graphics.Color.parseColor("#111827")
                                        val hlColor = when (rPr?.firstDirectChild("highlight")?.attrAny("val")?.lowercase(Locale.ROOT)) {
                                            "yellow" -> android.graphics.Color.parseColor("#FEF08A")
                                            "green" -> android.graphics.Color.parseColor("#BBF7D0")
                                            "cyan" -> android.graphics.Color.parseColor("#A5F3FC")
                                            "magenta", "pink" -> android.graphics.Color.parseColor("#FBCFE8")
                                            "gray", "lightgray" -> android.graphics.Color.parseColor("#E2E8F0")
                                            else -> null
                                        }

                                        val startIdx = ssb.length
                                        val rChildren = cn.childNodes
                                        for (ri in 0 until rChildren.length) {
                                            val rc = rChildren.item(ri) as? Element ?: continue
                                            when (rc.localNameTag()) {
                                                "t", "delText" -> ssb.append(rc.textContent ?: "")
                                                "tab" -> ssb.append("    ")
                                                "cr" -> ssb.append('\n')
                                                "sym" -> {
                                                    val codeHex = rc.attrAny("char")?.toIntOrNull(16)
                                                    if (codeHex != null) ssb.append(normalizeOoxmlBulletChar(codeHex.toChar().toString()))
                                                }
                                                "br" -> {
                                                    if (!rc.attrAny("type").equals("page", true)) {
                                                        ssb.append('\n')
                                                    }
                                                }
                                                "drawing", "pict" -> {
                                                    val txbx = rc.allDescendants("txbxContent").firstOrNull()
                                                    if (txbx != null) {
                                                        val txTxt = txbx.allDescendants("t").joinToString(" ") { it.textContent ?: "" }.trim()
                                                        if (txTxt.isNotEmpty()) ssb.append(txTxt)
                                                    } else {
                                                        rc.allDescendants("blip").firstOrNull()?.attrAny("embed")?.let { rId ->
                                                            val path = rels[rId]?.second
                                                            if (path != null) {
                                                                archive?.decodeBitmap(path, 1200)?.let { inlineImages.add(it) }
                                                            }
                                                        }
                                                        rc.allDescendants("imagedata").firstOrNull()?.attrAny("id")?.let { rId ->
                                                            val path = rels[rId]?.second
                                                            if (path != null) {
                                                                archive?.decodeBitmap(path, 1200)?.let { inlineImages.add(it) }
                                                            }
                                                        }
                                                    }
                                                }
                                                "AlternateContent" -> {
                                                    val chosen = rc.firstDirectChild("Choice") ?: rc.firstDirectChild("Fallback")
                                                    chosen?.allDescendants("blip")?.firstOrNull()?.attrAny("embed")?.let { rId ->
                                                        val path = rels[rId]?.second
                                                        if (path != null) {
                                                            archive?.decodeBitmap(path, 1200)?.let { inlineImages.add(it) }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        val endIdx = ssb.length
                                        if (endIdx > startIdx) {
                                            ssb.setSpan(AbsoluteSizeSpan(fontPx.roundToInt(), false), startIdx, endIdx, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            val st = when {
                                                isBold && isItalic -> Typeface.BOLD_ITALIC
                                                isBold -> Typeface.BOLD
                                                isItalic -> Typeface.ITALIC
                                                else -> Typeface.NORMAL
                                            }
                                            if (st != Typeface.NORMAL) ssb.setSpan(StyleSpan(st), startIdx, endIdx, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            if (isUnder) ssb.setSpan(UnderlineSpan(), startIdx, endIdx, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            ssb.setSpan(ForegroundColorSpan(fgColor), startIdx, endIdx, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            if (hlColor != null) ssb.setSpan(BackgroundColorSpan(hlColor), startIdx, endIdx, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            applyBengaliTypefaceRuns(ssb, startIdx, endIdx, bengaliTypeface)
                                        }
                                    }
                                    "hyperlink", "sdtContent", "ins" -> appendParagraphChildren(cn)
                                    "sdt" -> cn.firstDirectChild("sdtContent")?.let { appendParagraphChildren(it) }
                                    "AlternateContent" -> {
                                        val chosen = cn.firstDirectChild("Choice") ?: cn.firstDirectChild("Fallback")
                                        if (chosen != null) appendParagraphChildren(chosen)
                                    }
                                }
                            }
                        }
                        appendParagraphChildren(pEl)

                        val plain = ssb.toString().trim()
                        val paraBlock = if (plain.isNotEmpty() || paraBg != null || botBdrCol != null) {
                            if (firstLineIndent < 0f && leftIndent > 0f) {
                                val firstMargin = (leftIndent + firstLineIndent).roundToInt().coerceAtLeast(0)
                                val restMargin = leftIndent.roundToInt().coerceAtLeast(0)
                                ssb.setSpan(LeadingMarginSpan.Standard(firstMargin, restMargin), 0, ssb.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
                            } else if (firstLineIndent > 0f) {
                                val firstMargin = (leftIndent + firstLineIndent).roundToInt().coerceAtLeast(0)
                                val restMargin = leftIndent.roundToInt().coerceAtLeast(0)
                                ssb.setSpan(LeadingMarginSpan.Standard(firstMargin, restMargin), 0, ssb.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
                            }
                            WordBlock.Paragraph(
                                text = ssb,
                                plain = plain,
                                align = align,
                                spaceBeforePx = spBef,
                                spaceAfterPx = spAft,
                                lineMult = lineMult,
                                leftIndentPx = if (firstLineIndent != 0f) 0f else leftIndent,
                                rightIndentPx = rightIndent,
                                firstLineIndentPx = firstLineIndent,
                                bgColor = paraBg,
                                bottomBorderColor = botBdrCol,
                                bottomBorderWidthPx = botBdrW,
                                leftBorderColor = leftBdrCol,
                                leftBorderWidthPx = leftBdrW
                            )
                        } else null
                        return paraBlock to inlineImages
                    }

                    fun processBodyNode(node: Element) {
                        when (node.localNameTag()) {
                            "sdt" -> {
                                node.firstDirectChild("sdtContent")?.let { sdtContent ->
                                    val cnl = sdtContent.childNodes
                                    for (ci in 0 until cnl.length) {
                                        (cnl.item(ci) as? Element)?.let { processBodyNode(it) }
                                    }
                                }
                            }
                            "AlternateContent" -> {
                                val chosen = node.firstDirectChild("Choice") ?: node.firstDirectChild("Fallback")
                                if (chosen != null) {
                                    val cnl = chosen.childNodes
                                    for (ci in 0 until cnl.length) {
                                        (cnl.item(ci) as? Element)?.let { processBodyNode(it) }
                                    }
                                }
                            }
                            "p" -> runCatching {
                                val pPr = node.firstDirectChild("pPr")
                                if (pPr?.firstDirectChild("pageBreakBefore") != null) {
                                    blocks.add(WordBlock.PageBreak)
                                }
                                val hasExplicitPageBreakRun = node.allDescendants("br").any { it.attrAny("type").equals("page", true) }
                                val (para, imgs) = parseParagraphElement(node, inTable = false)
                                if (para != null) {
                                    blocks.add(para)
                                } else if (imgs.isEmpty() && blocks.lastOrNull() is WordBlock.Paragraph) {
                                    blocks.add(WordBlock.Paragraph(SpannableStringBuilder(" "), "", Layout.Alignment.ALIGN_NORMAL, 0f, 10f))
                                }
                                imgs.forEach { blocks.add(WordBlock.ImageBlock(it)) }
                                if (hasExplicitPageBreakRun) blocks.add(WordBlock.PageBreak)
                            }
                            "tbl" -> runCatching {
                                val tblPr = node.firstDirectChild("tblPr")
                                val tblLook = tblPr?.firstDirectChild("tblLook")
                                val hasHeaderRow = tblLook?.attrAny("firstRow") != "0"
                                val tblBorderCol = tblPr?.firstDirectChild("tblBorders")?.let { tb ->
                                    (tb.firstDirectChild("insideH") ?: tb.firstDirectChild("top") ?: tb.firstDirectChild("left"))
                                        ?.attrAny("color")?.takeIf { it.length == 6 && !it.equals("auto", true) }
                                        ?.let { runCatching { android.graphics.Color.parseColor("#$it") }.getOrNull() }
                                }
                                val gridCols = node.firstDirectChild("tblGrid")?.directChildren("gridCol")
                                    ?.mapNotNull { it.attrAny("w")?.toFloatOrNull()?.coerceAtLeast(120f) }
                                    .orEmpty()
                                val rows = node.directChildren("tr").map { tr ->
                                    tr.directChildren("tc").map { tc ->
                                        val tcPr = tc.firstDirectChild("tcPr")
                                        val span = tcPr?.firstDirectChild("gridSpan")?.attrAny("val")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                        val bgHex = tcPr?.firstDirectChild("shd")?.attrAny("fill")
                                            ?.takeIf { it.length == 6 && !it.equals("auto", true) }
                                        val bgCol = bgHex?.let { runCatching { android.graphics.Color.parseColor("#$it") }.getOrNull() }
                                        val cellParas = tc.directChildren("p").mapNotNull { cp ->
                                            parseParagraphElement(cp, inTable = true).first
                                        }
                                        WordCellSpec(
                                            paragraphs = if (cellParas.isNotEmpty()) cellParas else listOf(
                                                WordBlock.Paragraph(SpannableStringBuilder(""), "", Layout.Alignment.ALIGN_NORMAL, 0f, 0f)
                                            ),
                                            gridSpan = span,
                                            bgColor = bgCol,
                                            borderColor = tblBorderCol
                                        )
                                    }
                                }.filter { it.isNotEmpty() }
                                if (rows.isNotEmpty()) {
                                    val totalCols = max(gridCols.size, rows.maxOf { r -> r.sumOf { it.gridSpan } }).coerceAtLeast(1)
                                    val weights = if (gridCols.size == totalCols) {
                                        val sum = gridCols.sum().coerceAtLeast(1f)
                                        gridCols.map { it / sum }
                                    } else {
                                        List(totalCols) { 1f / totalCols }
                                    }
                                    blocks.add(WordBlock.TableBlock(rows, weights, hasHeaderRow))
                                }
                            }
                        }
                    }

                    val nl = body.childNodes
                    for (i in 0 until nl.length) {
                        val node = nl.item(i)
                        if (node is Element) processBodyNode(node)
                    }
                }
            } else if (!isZip) {
                val legacyRaw = runCatching {
                    if (tempInput.length() <= 32L * 1024L * 1024L) tempInput.readBytes() else ByteArray(0)
                }.getOrDefault(ByteArray(0))
                if (legacyRaw.isNotEmpty() && LegacyOfficeParser.isOle2Header(legacyRaw)) {
                    val legacyBlocks = LegacyOfficeParser.extractLegacyDocBlocks(legacyRaw)
                    legacyBlocks.forEach { lb ->
                        when (lb) {
                            LegacyDocBlock.PageBreak -> blocks.add(WordBlock.PageBreak)
                            is LegacyDocBlock.Paragraph -> {
                                val ssb = SpannableStringBuilder(lb.text)
                                val sz = if (lb.isHeading) 30 else 23
                                ssb.setSpan(AbsoluteSizeSpan(sz, false), 0, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                if (lb.isHeading) {
                                    ssb.setSpan(StyleSpan(Typeface.BOLD), 0, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                    ssb.setSpan(ForegroundColorSpan(android.graphics.Color.parseColor("#1E3A8A")), 0, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                }
                                applyBengaliTypefaceRuns(ssb, 0, ssb.length, bengaliTypeface)
                                blocks.add(
                                    WordBlock.Paragraph(
                                        text = ssb,
                                        plain = lb.text,
                                        align = Layout.Alignment.ALIGN_NORMAL,
                                        spaceBeforePx = if (lb.isHeading) 10f else 0f,
                                        spaceAfterPx = if (lb.isHeading) 12f else 9f
                                    )
                                )
                            }
                            is LegacyDocBlock.Table -> {
                                val cols = lb.rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                                val specRows = lb.rows.map { r ->
                                    (0 until cols).map { ci ->
                                        val txt = r.getOrElse(ci) { "" }
                                        val ssb = SpannableStringBuilder(txt).also {
                                            it.setSpan(AbsoluteSizeSpan(21, false), 0, it.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            applyBengaliTypefaceRuns(it, 0, it.length, bengaliTypeface)
                                        }
                                        WordCellSpec(
                                            paragraphs = listOf(WordBlock.Paragraph(ssb, txt, Layout.Alignment.ALIGN_NORMAL, 0f, 3f)),
                                            gridSpan = 1
                                        )
                                    }
                                }
                                blocks.add(WordBlock.TableBlock(specRows, List(cols) { 1f / cols }, hasTableHeaderRow = true))
                            }
                        }
                    }
                }
                if (blocks.isEmpty() && legacyRaw.isNotEmpty()) {
                    val fallbackText = extractReadableStringsFromLegacyOffice(legacyRaw)
                    if (fallbackText.isNotBlank()) {
                        fallbackText.lines().forEach { line ->
                            val ssb = SpannableStringBuilder(line).also { applyBengaliTypefaceRuns(it, 0, it.length, bengaliTypeface) }
                            blocks.add(WordBlock.Paragraph(ssb, line, Layout.Alignment.ALIGN_NORMAL, 0f, 10f))
                        }
                    }
                }
            }
            archive?.close()
            archive = null
            if (blocks.isEmpty()) return@withContext false

            onProgress?.invoke(0.45f)
            val contentW = (pageW - marginLeft - marginRight).toInt().coerceAtLeast(240)
            val maxContentH = (pageH - marginTop - marginBottom).coerceAtLeast(240f)
            val baseTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#111827")
                textSize = 23f
                typeface = Typeface.SANS_SERIF
            }
            val hfPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#64748B")
                textSize = 16f
                typeface = bengaliTypeface ?: Typeface.SANS_SERIF
            }
            val tableBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
            val tableHeaderPaint = Paint().apply {
                color = android.graphics.Color.parseColor("#EFF6FF")
                style = Paint.Style.FILL
            }

            val pagePdfRect = PDRectangle((pageW * 72f / 150f).coerceIn(360f, 1200f), (pageH * 72f / 150f).coerceIn(360f, 1400f))
            PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                val bnFont = runCatching {
                    context.resources.openRawResource(R.font.noto_sans_bengali).use {
                        PDType0Font.load(doc, it, true)
                    }
                }.getOrNull()
                val latinFont = runCatching {
                    context.resources.openRawResource(R.font.plus_jakarta_sans).use {
                        PDType0Font.load(doc, it, true)
                    }
                }.getOrNull()

                var pageCountWritten = 0
                var curBmp = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
                var curCanvas = Canvas(curBmp).apply { drawColor(android.graphics.Color.WHITE) }
                var curY = marginTop
                var curTexts = mutableListOf<String>()

                fun drawHeaderFooterOnPage(canvas: Canvas, pageNum: Int) {
                    if (headerText.isNotBlank()) {
                        canvas.drawText(headerText.take(90), marginLeft, max(28f, marginTop * 0.52f), hfPaint)
                    }
                    if (footerText.isNotBlank()) {
                        canvas.drawText(footerText.take(90), marginLeft, pageH - max(22f, marginBottom * 0.42f), hfPaint)
                    } else {
                        canvas.drawText("$pageNum", pageW - marginRight - 24f, pageH - max(22f, marginBottom * 0.42f), hfPaint)
                    }
                }

                fun writeCurrentPageToDoc(allocateNext: Boolean) {
                    pageCountWritten++
                    drawHeaderFooterOnPage(curCanvas, pageCountWritten)
                    val page = PDPage(pagePdfRect)
                    doc.addPage(page)
                    val pdImg = JPEGFactory.createFromImage(doc, curBmp, 0.90f)
                    curBmp.recycle()
                    PDPageContentStream(doc, page).use { cs ->
                        cs.drawImage(pdImg, 0f, 0f, pagePdfRect.width, pagePdfRect.height)
                        embedHiddenSearchableLines(
                            cs = cs,
                            lines = curTexts,
                            bengaliFont = bnFont,
                            latinFont = latinFont,
                            startX = 46f,
                            startY = pagePdfRect.height - 54f,
                            minY = 40f,
                            lineStep = 16f,
                            fontSize = 11f
                        )
                    }
                    if (allocateNext) {
                        curBmp = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
                        curCanvas = Canvas(curBmp).apply { drawColor(android.graphics.Color.WHITE) }
                        curY = marginTop
                        curTexts = mutableListOf()
                    }
                }

                fun flushPage() = writeCurrentPageToDoc(allocateNext = true)

            blocks.forEach { block ->
                when (block) {
                    WordBlock.PageBreak -> {
                        if (curY > marginTop + 10f) flushPage()
                    }
                    is WordBlock.Paragraph -> {
                        val wrapW = (contentW - block.leftIndentPx - block.rightIndentPx).toInt().coerceAtLeast(80)
                        val layout = StaticLayout.Builder.obtain(block.text, 0, block.text.length, baseTextPaint, wrapW)
                            .setAlignment(block.align)
                            .setLineSpacing(2f, block.lineMult)
                            .build()
                        val totalH = block.spaceBeforePx + layout.height + block.spaceAfterPx
                        if (curY + layout.height + block.spaceBeforePx > pageH - marginBottom && curY > marginTop + 10f) {
                            flushPage()
                        }
                        curY += block.spaceBeforePx
                        val xStart = marginLeft + block.leftIndentPx
                        block.bgColor?.let { bgCol ->
                            val bgP = Paint().apply { color = bgCol; style = Paint.Style.FILL }
                            curCanvas.drawRect(xStart - 6f, curY - 4f, marginLeft + contentW - block.rightIndentPx + 6f, curY + layout.height + 4f, bgP)
                        }
                        block.leftBorderColor?.let { lbCol ->
                            val lbP = Paint().apply { color = lbCol; style = Paint.Style.FILL }
                            curCanvas.drawRect(xStart - 10f, curY - 2f, xStart - 10f + block.leftBorderWidthPx, curY + layout.height + 2f, lbP)
                        }
                        curCanvas.save()
                        curCanvas.translate(xStart, curY)
                        layout.draw(curCanvas)
                        curCanvas.restore()
                        block.bottomBorderColor?.let { bbCol ->
                            val bbP = Paint().apply { color = bbCol; strokeWidth = block.bottomBorderWidthPx }
                            val by = curY + layout.height + 4f
                            curCanvas.drawLine(xStart, by, marginLeft + contentW - block.rightIndentPx, by, bbP)
                        }
                        curY += layout.height + block.spaceAfterPx
                        if (totalH > 0f && block.plain.isNotBlank()) curTexts.add(block.plain)
                    }
                    is WordBlock.ImageBlock -> {
                        val b = block.bmp
                        val aspect = b.height.toFloat() / b.width.coerceAtLeast(1).toFloat()
                        val targetW = min(contentW.toFloat(), b.width.toFloat().coerceAtLeast(contentW * 0.45f))
                        val drawH = (targetW * aspect).coerceAtMost(maxContentH * 0.72f)
                        val finalW = drawH / aspect.coerceAtLeast(0.05f)
                        if (curY + drawH > pageH - marginBottom && curY > marginTop + 10f) {
                            flushPage()
                        }
                        val left = marginLeft + (contentW - finalW) * 0.5f
                        curCanvas.drawBitmap(b, null, android.graphics.RectF(left, curY, left + finalW, curY + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                        b.recycle()
                        curY += drawH + 14f
                    }
                    is WordBlock.TableBlock -> {
                        val colWeights = block.gridColWeights
                        val totalCols = colWeights.size.coerceAtLeast(1)
                        val colWidths = colWeights.map { contentW * it }
                        val cellPadX = 10f
                        val cellPadY = 8f
                        block.rows.forEachIndexed { rIdx, row ->
                            data class CellRender(val xOff: Float, val w: Float, val spec: WordCellSpec, val layouts: List<StaticLayout>, val h: Float)
                            val renderedCells = mutableListOf<CellRender>()
                            var colCursor = 0
                            var xCursor = marginLeft
                            row.forEach { cellSpec ->
                                if (colCursor >= totalCols) return@forEach
                                val span = cellSpec.gridSpan.coerceIn(1, totalCols - colCursor)
                                var cw = 0f
                                for (s in 0 until span) cw += colWidths[colCursor + s]
                                val wrapW = (cw - cellPadX * 2f).toInt().coerceAtLeast(32)
                                val layouts = cellSpec.paragraphs.map { p ->
                                    StaticLayout.Builder.obtain(p.text, 0, p.text.length, baseTextPaint, wrapW)
                                        .setAlignment(p.align)
                                        .setLineSpacing(2f, p.lineMult)
                                        .build()
                                }
                                val ch = layouts.sumOf { it.height + 4 }.toFloat() + cellPadY * 2f
                                renderedCells += CellRender(xCursor, cw, cellSpec, layouts, ch)
                                xCursor += cw
                                colCursor += span
                            }
                            val rowH = (renderedCells.maxOfOrNull { it.h } ?: 32f).coerceAtLeast(32f)
                            if (curY + rowH > pageH - marginBottom && curY > marginTop + 10f) {
                                flushPage()
                            }
                            val rowTextParts = mutableListOf<String>()
                            renderedCells.forEach { rc ->
                                val bgCol = rc.spec.bgColor ?: if (rIdx == 0 && block.hasTableHeaderRow) android.graphics.Color.parseColor("#EFF6FF") else null
                                if (bgCol != null) {
                                    curCanvas.drawRect(rc.xOff, curY, rc.xOff + rc.w, curY + rowH, Paint().apply { color = bgCol; style = Paint.Style.FILL })
                                } else if (rIdx == 0 && block.hasTableHeaderRow) {
                                    curCanvas.drawRect(rc.xOff, curY, rc.xOff + rc.w, curY + rowH, tableHeaderPaint)
                                }
                                val bPaint = rc.spec.borderColor?.let { bc ->
                                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bc; style = Paint.Style.STROKE; strokeWidth = 1.6f }
                                } ?: tableBorderPaint
                                curCanvas.drawRect(rc.xOff, curY, rc.xOff + rc.w, curY + rowH, bPaint)
                                var cy = curY + cellPadY
                                rc.layouts.forEach { ly ->
                                    curCanvas.save()
                                    curCanvas.translate(rc.xOff + cellPadX, cy)
                                    ly.draw(curCanvas)
                                    curCanvas.restore()
                                    cy += ly.height + 4f
                                }
                                val cellPlain = rc.spec.paragraphs.joinToString(" ") { it.plain }.trim()
                                if (cellPlain.isNotEmpty()) rowTextParts.add(cellPlain)
                            }
                            if (rowTextParts.isNotEmpty()) curTexts.add(rowTextParts.joinToString(" | "))
                            curY += rowH
                        }
                        curY += 14f
                    }
                }
            }
                if (curY > marginTop + 4f || pageCountWritten == 0) {
                    writeCurrentPageToDoc(allocateNext = false)
                } else {
                    curBmp.recycle()
                }
                outputFile.parentFile?.mkdirs()
                doc.save(outputFile)
            }
            onProgress?.invoke(1f)
            outputFile.exists() && outputFile.length() > 0L
        } catch (_: Throwable) {
            false
        } finally {
            blocks.forEach { if (it is WordBlock.ImageBlock && !it.bmp.isRecycled) runCatching { it.bmp.recycle() } }
            runCatching { archive?.close() }
            runCatching { tempInput?.delete() }
        }
    }

    private data class PptGroupXfrm(
        val scaleX: Float,
        val scaleY: Float,
        val offX: Float,
        val offY: Float
    )

    private data class PptPhDefaults(
        val xfrmBounds: FloatArray? = null,
        val fontSizePx: Float? = null,
        val bold: Boolean? = null,
        val textColor: Int? = null,
        val align: Layout.Alignment? = null
    )

    /**
     * Converts a PowerPoint (.pptx / .ppt) file URI into a multi-page PDF preserving 100% of presentation slides,
     * slide-exact point scaling, clrMap/clrMapOvr theme mapping, theme fmtScheme fillRef/lnRef, custGeom paths,
     * image srcRect crops, hanging bullets, rich merged tables, and structured binary OLE2 .ppt slides.
     */
    @SuppressLint("ResourceType")
    suspend fun convertPptToPdf(
        context: Context,
        uri: Uri,
        outputFile: File,
        onProgress: ((Float) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        var tempInput: File? = null
        var archive: OoxmlArchive? = null
        try {
            onProgress?.invoke(0.05f)
            tempInput = copyUriToTempFile(context, uri, "ppt_in_") ?: return@withContext false
            val prefix = readFilePrefix(tempInput, 16)
            if (isPdfMagicBytes(prefix)) {
                outputFile.parentFile?.mkdirs()
                tempInput.copyTo(outputFile, overwrite = true)
                onProgress?.invoke(1f)
                return@withContext outputFile.exists() && outputFile.length() > 0L
            }
            val isZip = prefix.size >= 4 && prefix[0] == 'P'.code.toByte() && prefix[1] == 'K'.code.toByte()
            archive = if (isZip) runCatching { OoxmlArchive(tempInput) }.getOrNull() else null

            // Non-ZIP legacy .ppt binary path using structured Ole2 + RT_Slide parser first
            if (archive == null) {
                val rawBytes = runCatching {
                    if (tempInput.length() <= 32L * 1024L * 1024L) tempInput.readBytes() else ByteArray(0)
                }.getOrDefault(ByteArray(0))
                if (rawBytes.isEmpty()) return@withContext false
                val bnTf = runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_bengali) }.getOrNull()
                val legacySlides = if (LegacyOfficeParser.isOle2Header(rawBytes)) {
                    LegacyOfficeParser.extractLegacyPptSlides(rawBytes)
                } else emptyList()
                val rect = pageRectFor(PageSizeOption.WIDESCREEN_16_9, PageOrientation.LANDSCAPE)
                if (legacySlides.isNotEmpty()) {
                    PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                        val baseTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = android.graphics.Color.parseColor("#1E293B")
                            textSize = 26f
                            typeface = Typeface.SANS_SERIF
                        }
                        val hiddenBnFont = runCatching {
                            context.resources.openRawResource(R.font.noto_sans_bengali).use { PDType0Font.load(doc, it, true) }
                        }.getOrNull()
                        val hiddenLatinFont = runCatching {
                            context.resources.openRawResource(R.font.plus_jakarta_sans).use { PDType0Font.load(doc, it, true) }
                        }.getOrNull()
                        legacySlides.forEachIndexed { sIdx, lSlide ->
                            val bmp = Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888)
                            val c = Canvas(bmp).apply { drawColor(lSlide.bgColorArgb) }
                            val slideTexts = mutableListOf<String>()
                            val anchoredBoxes = lSlide.textBoxes.filter {
                                it.normLeft != null && it.normTop != null && it.normRight != null && it.normBottom != null
                            }
                            if (anchoredBoxes.isNotEmpty()) {
                                lSlide.images.forEachIndexed { iIdx, img ->
                                    val w = (img.width.toFloat()).coerceIn(220f, 700f)
                                    val h = (w * (img.height.toFloat() / img.width.coerceAtLeast(1))).coerceAtMost(560f)
                                    val ix = (1600f - w - 64f - iIdx * 24f).coerceAtLeast(64f)
                                    val iy = 180f + iIdx * 40f
                                    c.drawBitmap(img, null, android.graphics.RectF(ix, iy, ix + w, iy + h), null)
                                    img.recycle()
                                }
                                anchoredBoxes.forEach { tb ->
                                    val bx = (tb.normLeft!! * 1600f).coerceIn(24f, 1460f)
                                    val by = (tb.normTop!! * 900f).coerceIn(20f, 840f)
                                    val bw = ((tb.normRight!! - tb.normLeft) * 1600f).coerceIn(140f, 1600f - bx)
                                    val ssb = SpannableStringBuilder(tb.text).also { sb ->
                                        val px = when {
                                            tb.fontSizePt != null -> tb.fontSizePt * 1.66f
                                            tb.isTitle -> 42f
                                            tb.isSubTitle -> 30f
                                            else -> 25f
                                        }.roundToInt().coerceIn(16, 68)
                                        sb.setSpan(AbsoluteSizeSpan(px, false), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                        if (tb.isTitle) sb.setSpan(StyleSpan(Typeface.BOLD), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                        sb.setSpan(ForegroundColorSpan(tb.colorArgb ?: lSlide.textColorArgb), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                        applyBengaliTypefaceRuns(sb, 0, sb.length, bnTf)
                                    }
                                    val ly = StaticLayout.Builder.obtain(ssb, 0, ssb.length, baseTp, bw.toInt().coerceAtLeast(80))
                                        .setAlignment(if (tb.isTitle) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
                                        .setLineSpacing(2f, 1.12f)
                                        .build()
                                    c.save(); c.translate(bx, by); ly.draw(c); c.restore()
                                    slideTexts.add(tb.text)
                                }
                            } else {
                                var y = 64f
                                lSlide.textBoxes.forEach { tb ->
                                    if (y < 830f) {
                                        val ssb = SpannableStringBuilder(if (tb.isTitle) tb.text else "• ${tb.text}").also { sb ->
                                            val px = if (tb.isTitle) 42 else if (tb.isSubTitle) 30 else 25
                                            sb.setSpan(AbsoluteSizeSpan(px, false), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            if (tb.isTitle) sb.setSpan(StyleSpan(Typeface.BOLD), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            sb.setSpan(ForegroundColorSpan(tb.colorArgb ?: lSlide.textColorArgb), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                            applyBengaliTypefaceRuns(sb, 0, sb.length, bnTf)
                                        }
                                        val ly = StaticLayout.Builder.obtain(ssb, 0, ssb.length, baseTp, 1420).build()
                                        c.save(); c.translate(90f, y); ly.draw(c); c.restore()
                                        y += ly.height + 16f
                                        slideTexts.add(tb.text)
                                    }
                                }
                                lSlide.images.forEach { img ->
                                    if (y < 820f) {
                                        val availH = (860f - y).coerceAtLeast(120f)
                                        val w = min(640f, img.width.toFloat())
                                        val h = (w * img.height.toFloat() / img.width.coerceAtLeast(1)).coerceAtMost(availH)
                                        c.drawBitmap(img, null, android.graphics.RectF(90f, y, 90f + w, y + h), null)
                                        y += h + 16f
                                    }
                                    img.recycle()
                                }
                            }
                            val page = PDPage(rect); doc.addPage(page)
                            val pdImg = JPEGFactory.createFromImage(doc, bmp, 0.90f); bmp.recycle()
                            PDPageContentStream(doc, page).use { cs ->
                                cs.drawImage(pdImg, 0f, 0f, rect.width, rect.height)
                                embedHiddenSearchableLines(
                                    cs = cs,
                                    lines = slideTexts,
                                    bengaliFont = hiddenBnFont,
                                    latinFont = hiddenLatinFont,
                                    startX = 40f,
                                    startY = rect.height - 40f,
                                    minY = 30f,
                                    lineStep = 14f,
                                    fontSize = 10f
                                )
                            }
                            onProgress?.invoke(0.18f + 0.78f * ((sIdx + 1f) / legacySlides.size))
                        }
                        doc.save(outputFile)
                    }
                    onProgress?.invoke(1f)
                    return@withContext outputFile.exists() && outputFile.length() > 0L
                }

                val fallback = extractReadableStringsFromLegacyOffice(rawBytes)
                if (fallback.isBlank()) return@withContext false
                val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#1E3A8A"); textSize = 42f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
                val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#1F2937"); textSize = 26f; typeface = Typeface.SANS_SERIF }
                PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                    fallback.lines().chunked(12).forEachIndexed { idx, chunk ->
                        val bmp = Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888)
                        val c = Canvas(bmp).apply { drawColor(android.graphics.Color.WHITE) }
                        val heading = chunk.firstOrNull().orEmpty().ifBlank { "Slide ${idx + 1}" }
                        val hSsb = SpannableStringBuilder(heading).also { applyBengaliTypefaceRuns(it, 0, it.length, bnTf) }
                        val tl = StaticLayout.Builder.obtain(hSsb, 0, hSsb.length, titleP, 1420).build()
                        c.save(); c.translate(90f, 70f); tl.draw(c); c.restore()
                        var y = 70f + tl.height + 28f
                        chunk.drop(1).forEach { ln ->
                            if (y < 820f) {
                                val bSsb = SpannableStringBuilder("• $ln").also { applyBengaliTypefaceRuns(it, 0, it.length, bnTf) }
                                val bl = StaticLayout.Builder.obtain(bSsb, 0, bSsb.length, bodyP, 1390).build()
                                c.save(); c.translate(105f, y); bl.draw(c); c.restore()
                                y += bl.height + 14f
                            }
                        }
                        val page = PDPage(rect); doc.addPage(page)
                        val pdImg = JPEGFactory.createFromImage(doc, bmp, 0.88f); bmp.recycle()
                        PDPageContentStream(doc, page).use { cs -> cs.drawImage(pdImg, 0f, 0f, rect.width, rect.height) }
                    }
                    doc.save(outputFile)
                }
                onProgress?.invoke(1f)
                return@withContext outputFile.exists() && outputFile.length() > 0L
            }

            val (themeColors, fmtScheme) = parsePptThemeColorsAndFmt(archive)
            val presRoot = archive.getBytes("ppt/presentation.xml")?.let { parseXmlDom(it) }
            val presRels = parseOoxmlRelationships(archive.getBytes("ppt/_rels/presentation.xml.rels"), "ppt")

            // Exact slide EMU dimensions (default 16:9 widescreen 12192000 x 6858000 EMU)
            val sldSz = presRoot?.firstDirectChild("sldSz")
            val slideEmuW = sldSz?.attrAny("cx")?.toFloatOrNull()?.coerceAtLeast(914400f) ?: 12192000f
            val slideEmuH = sldSz?.attrAny("cy")?.toFloatOrNull()?.coerceAtLeast(914400f) ?: 6858000f

            // 1. Follow exact <p:sldIdLst> order (including AlternateContent/any-prefix r:id matching presRels)
            val orderedSlidePaths = mutableListOf<String>()
            val seenSlidesLower = hashSetOf<String>()
            val sldIdCandidates = presRoot?.allDescendants("sldId").orEmpty()
            sldIdCandidates.forEach { sldId ->
                var matchedTarget: String? = null
                val rIdDirect = sldId.getAttribute("r:id").takeIf { it.isNotBlank() }
                if (rIdDirect != null) matchedTarget = presRels[rIdDirect]?.second
                if (matchedTarget == null) {
                    val attrs = sldId.attributes
                    for (ai in 0 until attrs.length) {
                        val a = attrs.item(ai)
                        val valStr = a.nodeValue ?: continue
                        val rel = presRels[valStr]
                        if (rel != null && (rel.first.contains("slide", true) || rel.second.contains("slides/slide", true))) {
                            matchedTarget = rel.second
                            break
                        }
                    }
                }
                val resolvedPath = matchedTarget?.let { archive.resolvePath(it) }
                if (resolvedPath != null && seenSlidesLower.add(resolvedPath.lowercase(Locale.ROOT))) {
                    orderedSlidePaths.add(resolvedPath)
                }
            }

            // 2. Append any slide XMLs not indexed via sldIdLst sorted numerically (guarantees full slide count)
            val slideRegex = Regex("""^ppt/slides/slide(\d+)\.xml$""", RegexOption.IGNORE_CASE)
            val allSlideEntries = archive.rawKeys
                .mapNotNull { k -> slideRegex.matchEntire(k)?.let { m -> (m.groupValues[1].toIntOrNull() ?: 0) to k } }
                .distinctBy { it.first }
                .sortedBy { it.first }
            allSlideEntries.forEach { (_, pathKey) ->
                if (seenSlidesLower.add(pathKey.lowercase(Locale.ROOT))) {
                    orderedSlidePaths.add(pathKey)
                }
            }
            if (orderedSlidePaths.isEmpty()) return@withContext false

            val renderW = 1600
            val renderH = (1600f * (slideEmuH / slideEmuW)).roundToInt().coerceIn(720, 1800)
            val emuToPxX = renderW / slideEmuW
            val emuToPxY = renderH / slideEmuH
            // Exact point-to-pixel ratio for this slide geometry (960pt 16:9 -> 1.667, 720pt 4:3 -> 2.222)
            val ptToPx = (renderW / (slideEmuW / 12700f)).coerceIn(0.6f, 4.0f)
            val pdfW = (slideEmuW / 12700f).coerceIn(360f, 1440f)
            val pdfH = (slideEmuH / 12700f).coerceIn(270f, 1440f)
            val slideRect = PDRectangle(pdfW, pdfH)
            val bengaliTypeface = runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_bengali) }.getOrNull()

            fun extractXfrmBounds(spOrPic: Element, xfrmState: PptGroupXfrm): FloatArray? {
                val spPr = spOrPic.firstDirectChild("spPr") ?: spOrPic.firstDirectChild("xfrm")
                val xfrm = if (spPr?.localNameTag() == "xfrm") spPr else spPr?.firstDirectChild("xfrm")
                    ?: spOrPic.firstDirectChild("xfrm")
                    ?: return null
                val off = xfrm.firstDirectChild("off") ?: return null
                val ext = xfrm.firstDirectChild("ext") ?: return null
                val rawX = off.attrAny("x")?.toFloatOrNull() ?: 0f
                val rawY = off.attrAny("y")?.toFloatOrNull() ?: 0f
                val rawW = ext.attrAny("cx")?.toFloatOrNull() ?: 0f
                val rawH = ext.attrAny("cy")?.toFloatOrNull() ?: 0f
                val x = xfrmState.offX + rawX * xfrmState.scaleX
                val y = xfrmState.offY + rawY * xfrmState.scaleY
                val w = rawW * xfrmState.scaleX
                val h = rawH * xfrmState.scaleY
                val rot = (xfrm.attrAny("rot")?.toFloatOrNull() ?: 0f) / 60000f
                val flipH = if (xfrm.attrAny("flipH") == "1") 1f else 0f
                val flipV = if (xfrm.attrAny("flipV") == "1") 1f else 0f
                return floatArrayOf(x, y, w, h, rot, flipH, flipV)
            }

            fun resolveFillPaint(
                container: Element?,
                rect: android.graphics.RectF,
                clrMap: Map<String, String>,
                phClr: Int? = null,
                fallbackColor: Int? = null
            ): Paint? {
                if (container?.firstDirectChild("noFill") != null) return null
                parseOoxmlColorNode(container?.firstDirectChild("solidFill"), themeColors, clrMap, phClr)?.let { col ->
                    return Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.FILL }
                }
                container?.firstDirectChild("gradFill")?.let { grad ->
                    val gsList = grad.firstDirectChild("gsLst")?.directChildren("gs")
                        ?.mapNotNull { gs ->
                            val pos = (gs.attrAny("pos")?.toFloatOrNull() ?: 0f) / 100000f
                            val col = parseOoxmlColorNode(gs, themeColors, clrMap, phClr)
                            if (col != null) pos.coerceIn(0f, 1f) to col else null
                        }
                        ?.sortedBy { it.first }
                    if (!gsList.isNullOrEmpty()) {
                        if (gsList.size == 1) {
                            return Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gsList.first().second; style = Paint.Style.FILL }
                        }
                        val angDeg = (grad.firstDirectChild("lin")?.attrAny("ang")?.toFloatOrNull() ?: 0f) / 60000f
                        val rad = Math.toRadians(angDeg.toDouble())
                        val dx = cos(rad).toFloat() * rect.width() * 0.5f
                        val dy = sin(rad).toFloat() * rect.height() * 0.5f
                        val cx = rect.centerX()
                        val cy = rect.centerY()
                        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                            shader = LinearGradient(
                                cx - dx, cy - dy, cx + dx, cy + dy,
                                gsList.map { it.second }.toIntArray(),
                                gsList.map { it.first }.toFloatArray(),
                                Shader.TileMode.CLAMP
                            )
                        }
                    }
                }
                if (fallbackColor != null) {
                    return Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fallbackColor; style = Paint.Style.FILL }
                }
                return null
            }

            fun resolveDirectThemeFillNode(templateEl: Element?, rect: android.graphics.RectF, clrMap: Map<String, String>, phClr: Int?): Paint? {
                if (templateEl == null) return null
                return when (templateEl.localNameTag()) {
                    "solidFill" -> parseOoxmlColorNode(templateEl, themeColors, clrMap, phClr)?.let { col ->
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.FILL }
                    }
                    "gradFill" -> {
                        val gsList = templateEl.firstDirectChild("gsLst")?.directChildren("gs")
                            ?.mapNotNull { gs ->
                                val pos = (gs.attrAny("pos")?.toFloatOrNull() ?: 0f) / 100000f
                                val col = parseOoxmlColorNode(gs, themeColors, clrMap, phClr)
                                if (col != null) pos.coerceIn(0f, 1f) to col else null
                            }?.sortedBy { it.first }
                        if (!gsList.isNullOrEmpty()) {
                            if (gsList.size == 1) {
                                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gsList.first().second; style = Paint.Style.FILL }
                            } else {
                                val angDeg = (templateEl.firstDirectChild("lin")?.attrAny("ang")?.toFloatOrNull() ?: 0f) / 60000f
                                val rad = Math.toRadians(angDeg.toDouble())
                                val dx = cos(rad).toFloat() * rect.width() * 0.5f
                                val dy = sin(rad).toFloat() * rect.height() * 0.5f
                                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    style = Paint.Style.FILL
                                    shader = LinearGradient(
                                        rect.centerX() - dx, rect.centerY() - dy,
                                        rect.centerX() + dx, rect.centerY() + dy,
                                        gsList.map { it.second }.toIntArray(),
                                        gsList.map { it.first }.toFloatArray(),
                                        Shader.TileMode.CLAMP
                                    )
                                }
                            }
                        } else null
                    }
                    else -> null
                }
            }

            fun drawBackgroundFromNode(
                canvas: Canvas,
                cSld: Element?,
                rels: Map<String, Pair<String, String>>,
                clrMap: Map<String, String>
            ): Boolean {
                val bg = cSld?.firstDirectChild("bg") ?: return false
                val bgPr = bg.firstDirectChild("bgPr")
                val bgRef = bg.firstDirectChild("bgRef")
                val slideBox = android.graphics.RectF(0f, 0f, renderW.toFloat(), renderH.toFloat())
                if (bgPr != null) {
                    resolveFillPaint(bgPr, slideBox, clrMap)?.let { fp ->
                        canvas.drawRect(slideBox, fp)
                        return true
                    }
                    bgPr.firstDirectChild("blipFill")?.let { bf ->
                        bf.firstDirectChild("blip")?.attrAny("embed")?.let { rId ->
                            val imgPath = rels[rId]?.second
                            if (imgPath != null) {
                                val bmp = archive.decodeBitmap(imgPath, 1600)
                                if (bmp != null) {
                                    drawBitmapWithSrcRect(canvas, bmp, slideBox, bf)
                                    bmp.recycle()
                                    return true
                                }
                            }
                        }
                    }
                }
                if (bgRef != null) {
                    val idx = bgRef.attrAny("idx")?.toIntOrNull() ?: 0
                    val phClr = parseOoxmlColorNode(bgRef, themeColors, clrMap)
                    val bgNode = if (idx >= 1001) {
                        fmtScheme.bgFillStyleNodes.getOrNull(idx - 1001)
                    } else if (idx > 0) {
                        fmtScheme.fillStyleNodes.getOrNull(idx - 1)
                    } else null
                    val paint = resolveDirectThemeFillNode(bgNode, slideBox, clrMap, phClr)
                    if (paint != null) {
                        canvas.drawRect(slideBox, paint)
                        return true
                    }
                    if (phClr != null) {
                        canvas.drawColor(phClr)
                        return true
                    }
                }
                return false
            }

            fun extractPlaceholderDefaultsFromNode(
                sp: Element,
                xfrmState: PptGroupXfrm,
                clrMap: Map<String, String>
            ): PptPhDefaults {
                val b = extractXfrmBounds(sp, xfrmState)
                val txBody = sp.firstDirectChild("txBody")
                val lstStyle = txBody?.firstDirectChild("lstStyle")
                val lvl1 = lstStyle?.firstDirectChild("lvl1pPr") ?: lstStyle?.firstDirectChild("defPPr")
                val defRPr = lvl1?.firstDirectChild("defRPr")
                val sz = defRPr?.attrAny("sz")?.toFloatOrNull()?.let { (it / 100f) * ptToPx }
                val bold = defRPr?.attrAny("b")?.let { it == "1" }
                val col = parseOoxmlColorNode(defRPr?.firstDirectChild("solidFill"), themeColors, clrMap)
                    ?: sp.firstDirectChild("style")?.firstDirectChild("fontRef")?.let { parseOoxmlColorNode(it, themeColors, clrMap) }
                val align = when (lvl1?.attrAny("algn")) {
                    "ctr" -> Layout.Alignment.ALIGN_CENTER
                    "r" -> Layout.Alignment.ALIGN_OPPOSITE
                    "l" -> Layout.Alignment.ALIGN_NORMAL
                    else -> null
                }
                return PptPhDefaults(b, sz, bold, col, align)
            }

            fun resolveMasterTxStyle(masterRoot: Element?, phType: String?, lvl: Int, clrMap: Map<String, String>): PptPhDefaults {
                val txStyles = masterRoot?.firstDirectChild("txStyles") ?: return PptPhDefaults()
                val styleGroup = when (phType) {
                    "title", "ctrTitle" -> txStyles.firstDirectChild("titleStyle")
                    "body", "subTitle", "obj" -> txStyles.firstDirectChild("bodyStyle")
                    else -> txStyles.firstDirectChild("otherStyle") ?: txStyles.firstDirectChild("bodyStyle")
                } ?: return PptPhDefaults()
                val lvlTag = "lvl${(lvl + 1).coerceIn(1, 9)}pPr"
                val lvlPr = styleGroup.firstDirectChild(lvlTag) ?: styleGroup.firstDirectChild("lvl1pPr")
                val defRPr = lvlPr?.firstDirectChild("defRPr")
                val sz = defRPr?.attrAny("sz")?.toFloatOrNull()?.let { (it / 100f) * ptToPx }
                val bold = defRPr?.attrAny("b")?.let { it == "1" }
                val col = parseOoxmlColorNode(defRPr?.firstDirectChild("solidFill"), themeColors, clrMap)
                val align = when (lvlPr?.attrAny("algn")) {
                    "ctr" -> Layout.Alignment.ALIGN_CENTER
                    "r" -> Layout.Alignment.ALIGN_OPPOSITE
                    "l" -> Layout.Alignment.ALIGN_NORMAL
                    else -> null
                }
                return PptPhDefaults(null, sz, bold, col, align)
            }

            fun findMatchingPhDefaults(
                cSld: Element?,
                phType: String?,
                phIdx: String?,
                xfrmState: PptGroupXfrm,
                clrMap: Map<String, String>
            ): PptPhDefaults {
                val spTree = cSld?.firstDirectChild("spTree") ?: return PptPhDefaults()
                val allSps = spTree.allDescendants("sp")
                val match = allSps.firstOrNull { sp ->
                    val ph = sp.firstDirectChild("nvSpPr")?.firstDirectChild("nvPr")?.firstDirectChild("ph") ?: return@firstOrNull false
                    val t = ph.attrAny("type")
                    val idx = ph.attrAny("idx")
                    (phIdx != null && idx == phIdx) || (phType != null && t == phType)
                } ?: return PptPhDefaults()
                return extractPlaceholderDefaultsFromNode(match, xfrmState, clrMap)
            }

            fun drawTxBodyIntoRect(
                canvas: Canvas,
                txBody: Element,
                left: Float,
                top: Float,
                width: Float,
                height: Float,
                phType: String?,
                phDefaults: PptPhDefaults,
                masterRoot: Element?,
                shapeStyleFontColor: Int?,
                clrMap: Map<String, String>,
                slidePlainTexts: MutableList<String>,
                defaultSizeOverridePx: Float? = null,
                defaultBoldOverride: Boolean? = null
            ) {
                val bodyPr = txBody.firstDirectChild("bodyPr")
                val anchor = bodyPr?.attrAny("anchor") ?: "t"
                val lIns = ((bodyPr?.attrAny("lIns")?.toFloatOrNull() ?: 91440f) * emuToPxX).coerceIn(2f, width * 0.25f)
                val rIns = ((bodyPr?.attrAny("rIns")?.toFloatOrNull() ?: 91440f) * emuToPxX).coerceIn(2f, width * 0.25f)
                val tIns = ((bodyPr?.attrAny("tIns")?.toFloatOrNull() ?: 45720f) * emuToPxY).coerceIn(2f, height * 0.25f)
                val bIns = ((bodyPr?.attrAny("bIns")?.toFloatOrNull() ?: 45720f) * emuToPxY).coerceIn(2f, height * 0.25f)
                val autofitScale = ((bodyPr?.firstDirectChild("normAutofit")?.attrAny("fontScale")?.toFloatOrNull() ?: 100000f) / 100000f)
                    .coerceIn(0.45f, 1.0f)

                val defaultSzPx = defaultSizeOverridePx ?: phDefaults.fontSizePx ?: when (phType) {
                    "ctrTitle", "title" -> 28f * ptToPx
                    "subTitle" -> 20f * ptToPx
                    else -> 16f * ptToPx
                }
                val defaultBold = defaultBoldOverride ?: phDefaults.bold ?: (phType == "ctrTitle" || phType == "title")
                val lstStyle = txBody.firstDirectChild("lstStyle")
                val paras = txBody.directChildren("p")
                if (paras.isEmpty()) return

                data class RenderedPara(val layout: StaticLayout, val spaceBef: Float, val spaceAfter: Float)
                val baseWrapW = (width - lIns - rIns).toInt().coerceAtLeast(36)
                val baseTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#0F172A")
                    textSize = defaultSzPx
                    typeface = Typeface.SANS_SERIF
                }

                fun buildRenderedParas(extraFitScale: Float): List<RenderedPara> {
                    val out = mutableListOf<RenderedPara>()
                    var autoNumCounter = 1
                    paras.forEach { pEl ->
                        val pPr = pEl.firstDirectChild("pPr")
                        val lvl = pPr?.attrAny("lvl")?.toIntOrNull()?.coerceIn(0, 8) ?: 0
                        val masterLvlDefaults = resolveMasterTxStyle(masterRoot, phType, lvl, clrMap)
                        val lstLvlPr = lstStyle?.firstDirectChild("lvl${lvl + 1}pPr") ?: lstStyle?.firstDirectChild("defPPr")
                        val lstLvlDefRPr = lstLvlPr?.firstDirectChild("defRPr")

                        val align = when (pPr?.attrAny("algn") ?: lstLvlPr?.attrAny("algn")) {
                            "ctr" -> Layout.Alignment.ALIGN_CENTER
                            "r" -> Layout.Alignment.ALIGN_OPPOSITE
                            "l" -> Layout.Alignment.ALIGN_NORMAL
                            else -> phDefaults.align ?: masterLvlDefaults.align ?: Layout.Alignment.ALIGN_NORMAL
                        }
                        val marLEmu = pPr?.attrAny("marL")?.toFloatOrNull()
                            ?: lstLvlPr?.attrAny("marL")?.toFloatOrNull()
                            ?: (lvl * 228600f)
                        val indentEmu = pPr?.attrAny("indent")?.toFloatOrNull()
                            ?: lstLvlPr?.attrAny("indent")?.toFloatOrNull()
                            ?: 0f
                        val marLPx = (marLEmu * emuToPxX).coerceIn(0f, width * 0.45f)
                        val indentPx = (indentEmu * emuToPxX).coerceIn(-marLPx, width * 0.25f)

                        val buAutoNum = pPr?.firstDirectChild("buAutoNum") ?: lstLvlPr?.firstDirectChild("buAutoNum")
                        val buCharEl = pPr?.firstDirectChild("buChar") ?: lstLvlPr?.firstDirectChild("buChar")
                        val hasBuNone = pPr?.firstDirectChild("buNone") != null
                        val hasBullet = !hasBuNone &&
                            (buCharEl != null || buAutoNum != null || (phType == "body" && pPr?.attrAny("lvl") != null))
                        val buChar = if (buAutoNum != null) {
                            val startAt = buAutoNum.attrAny("startAt")?.toIntOrNull()
                            if (startAt != null && autoNumCounter == 1) autoNumCounter = startAt
                            "${formatOoxmlNumber(buAutoNum.attrAny("type"), autoNumCounter++)}."
                        } else {
                            normalizeOoxmlBulletChar(buCharEl?.attrAny("char"))
                        }
                        if (buAutoNum == null) autoNumCounter = 1
                        val buClr = parseOoxmlColorNode(pPr?.firstDirectChild("buClr") ?: lstLvlPr?.firstDirectChild("buClr"), themeColors, clrMap)
                        val buSzPct = ((pPr?.firstDirectChild("buSzPct")?.attrAny("val")?.toFloatOrNull() ?: 100000f) / 100000f)
                            .coerceIn(0.5f, 1.5f)

                        val defRPr = pPr?.firstDirectChild("defRPr") ?: lstLvlDefRPr
                        val paraDefaultSz = defRPr?.attrAny("sz")?.toFloatOrNull()?.let { (it / 100f) * ptToPx }
                            ?: masterLvlDefaults.fontSizePx
                            ?: defaultSzPx
                        val paraDefaultCol = parseOoxmlColorNode(defRPr?.firstDirectChild("solidFill"), themeColors, clrMap)
                            ?: parseOoxmlColorNode(lstLvlDefRPr?.firstDirectChild("solidFill"), themeColors, clrMap)
                            ?: phDefaults.textColor
                            ?: masterLvlDefaults.textColor
                            ?: shapeStyleFontColor
                            ?: if (phType == "ctrTitle" || phType == "title") android.graphics.Color.parseColor("#0F172A")
                            else android.graphics.Color.parseColor("#1E293B")

                        val ssb = SpannableStringBuilder()
                        val runsAndBreaks = mutableListOf<Element>()
                        fun collectRuns(parent: Element) {
                            val nl = parent.childNodes
                            for (k in 0 until nl.length) {
                                val el = nl.item(k) as? Element ?: continue
                                when (el.localNameTag()) {
                                    "r", "fld", "br" -> runsAndBreaks.add(el)
                                    "AlternateContent" -> {
                                        val ch = el.firstDirectChild("Choice") ?: el.firstDirectChild("Fallback")
                                        if (ch != null) collectRuns(ch)
                                    }
                                }
                            }
                        }
                        collectRuns(pEl)

                        runsAndBreaks.forEachIndexed { idx, el ->
                            if (el.localNameTag() == "br") {
                                ssb.append('\n')
                                return@forEachIndexed
                            }
                            val txt = el.firstDirectChild("t")?.textContent ?: ""
                            if (txt.isEmpty()) return@forEachIndexed
                            val rPr = el.firstDirectChild("rPr") ?: defRPr
                            val szHundredthPt = rPr?.attrAny("sz")?.toFloatOrNull()
                            val fontPx = ((if (szHundredthPt != null) ((szHundredthPt / 100f) * ptToPx) else paraDefaultSz) * autofitScale * extraFitScale)
                                .coerceIn(10f, 110f)
                            val bAttr = rPr?.attrAny("b") ?: defRPr?.attrAny("b")
                            val isB = when (bAttr) {
                                "1" -> true
                                "0" -> false
                                else -> phDefaults.bold ?: masterLvlDefaults.bold ?: defaultBold
                            }
                            val isI = rPr?.attrAny("i") == "1"
                            val isU = rPr?.attrAny("u") != null && rPr.attrAny("u") != "none"
                            val fgCol = parseOoxmlColorNode(rPr?.firstDirectChild("solidFill"), themeColors, clrMap)
                                ?: paraDefaultCol

                            if (idx == 0 && hasBullet && txt.isNotBlank() && !txt.trimStart().startsWith(buChar)) {
                                val bStart = ssb.length
                                ssb.append("$buChar ")
                                val bEnd = ssb.length
                                ssb.setSpan(AbsoluteSizeSpan((fontPx * buSzPct).roundToInt(), false), bStart, bEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                ssb.setSpan(ForegroundColorSpan(buClr ?: fgCol), bStart, bEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            val sStart = ssb.length
                            ssb.append(txt)
                            val sEnd = ssb.length
                            ssb.setSpan(AbsoluteSizeSpan(fontPx.roundToInt(), false), sStart, sEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            val st = when {
                                isB && isI -> Typeface.BOLD_ITALIC
                                isB -> Typeface.BOLD
                                isI -> Typeface.ITALIC
                                else -> Typeface.NORMAL
                            }
                            if (st != Typeface.NORMAL) ssb.setSpan(StyleSpan(st), sStart, sEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            if (isU) ssb.setSpan(UnderlineSpan(), sStart, sEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            ssb.setSpan(ForegroundColorSpan(fgCol), sStart, sEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            applyBengaliTypefaceRuns(ssb, sStart, sEnd, bengaliTypeface)
                        }

                        val plain = ssb.toString().trim()
                        if (plain.isNotEmpty()) {
                            if (extraFitScale == 1f) slidePlainTexts.add(plain)
                            if (marLPx > 0f || indentPx != 0f) {
                                val firstMargin = (marLPx + indentPx).roundToInt().coerceAtLeast(0)
                                val restMargin = marLPx.roundToInt().coerceAtLeast(0)
                                ssb.setSpan(LeadingMarginSpan.Standard(firstMargin, restMargin), 0, ssb.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
                            }
                            val spcBefPts = pPr?.firstDirectChild("spcBef")?.firstDirectChild("spcPts")?.attrAny("val")?.toFloatOrNull()
                            val spcAftPts = pPr?.firstDirectChild("spcAft")?.firstDirectChild("spcPts")?.attrAny("val")?.toFloatOrNull()
                            val spBefPx = spcBefPts?.let { (it / 100f) * ptToPx * 0.85f } ?: 0f
                            val spAftPx = spcAftPts?.let { (it / 100f) * ptToPx * 0.85f } ?: (4f * extraFitScale)
                            val lnSpcPct = ((pPr?.firstDirectChild("lnSpc")?.firstDirectChild("spcPct")?.attrAny("val")?.toFloatOrNull() ?: 112000f) / 100000f)
                                .coerceIn(0.95f, 1.85f)
                            val layout = StaticLayout.Builder.obtain(ssb, 0, ssb.length, baseTp, baseWrapW)
                                .setAlignment(align)
                                .setLineSpacing(1f, lnSpcPct)
                                .build()
                            out.add(RenderedPara(layout, spBefPx, spAftPx))
                        }
                    }
                    return out
                }

                var rendered = buildRenderedParas(1.0f)
                if (rendered.isEmpty()) return
                val availH = (height - tIns - bIns).coerceAtLeast(24f)
                var totalTextH = rendered.sumOf { (it.spaceBef + it.layout.height + it.spaceAfter).toDouble() }.toFloat()
                if (totalTextH > availH * 1.06f && height >= 80f) {
                    val shrink = (availH / totalTextH).coerceIn(0.65f, 0.94f)
                    rendered = buildRenderedParas(shrink)
                    totalTextH = rendered.sumOf { (it.spaceBef + it.layout.height + it.spaceAfter).toDouble() }.toFloat()
                }
                var curY = when (anchor) {
                    "ctr" -> top + ((height - totalTextH) * 0.5f).coerceAtLeast(tIns)
                    "b" -> top + (height - totalTextH - bIns).coerceAtLeast(tIns)
                    else -> top + tIns
                }
                canvas.save()
                canvas.clipRect(left, top, left + width, top + height)
                rendered.forEach { rp ->
                    curY += rp.spaceBef
                    if (curY < top + height) {
                        canvas.save()
                        canvas.translate(left + lIns, curY)
                        rp.layout.draw(canvas)
                        canvas.restore()
                        curY += rp.layout.height + rp.spaceAfter
                    }
                }
                canvas.restore()
            }

            fun buildCustGeomPath(spPr: Element?, rf: android.graphics.RectF): Path? {
                val custGeom = spPr?.firstDirectChild("custGeom") ?: return null
                val pathEl = custGeom.firstDirectChild("pathLst")?.firstDirectChild("path") ?: return null
                val pathW = pathEl.attrAny("w")?.toFloatOrNull()?.takeIf { it > 0f } ?: return null
                val pathH = pathEl.attrAny("h")?.toFloatOrNull()?.takeIf { it > 0f } ?: return null
                val sx = rf.width() / pathW
                val sy = rf.height() / pathH
                val p = Path()
                var hasOp = false
                val nl = pathEl.childNodes
                for (i in 0 until nl.length) {
                    val cmd = nl.item(i) as? Element ?: continue
                    when (cmd.localNameTag()) {
                        "moveTo" -> cmd.firstDirectChild("pt")?.let { pt ->
                            val x = rf.left + (pt.attrAny("x")?.toFloatOrNull() ?: 0f) * sx
                            val y = rf.top + (pt.attrAny("y")?.toFloatOrNull() ?: 0f) * sy
                            p.moveTo(x, y); hasOp = true
                        }
                        "lnTo" -> cmd.firstDirectChild("pt")?.let { pt ->
                            val x = rf.left + (pt.attrAny("x")?.toFloatOrNull() ?: 0f) * sx
                            val y = rf.top + (pt.attrAny("y")?.toFloatOrNull() ?: 0f) * sy
                            p.lineTo(x, y); hasOp = true
                        }
                        "quadBezTo" -> {
                            val pts = cmd.directChildren("pt")
                            if (pts.size >= 2) {
                                p.quadTo(
                                    rf.left + (pts[0].attrAny("x")?.toFloatOrNull() ?: 0f) * sx,
                                    rf.top + (pts[0].attrAny("y")?.toFloatOrNull() ?: 0f) * sy,
                                    rf.left + (pts[1].attrAny("x")?.toFloatOrNull() ?: 0f) * sx,
                                    rf.top + (pts[1].attrAny("y")?.toFloatOrNull() ?: 0f) * sy
                                )
                                hasOp = true
                            }
                        }
                        "cubicBezTo" -> {
                            val pts = cmd.directChildren("pt")
                            if (pts.size >= 3) {
                                p.cubicTo(
                                    rf.left + (pts[0].attrAny("x")?.toFloatOrNull() ?: 0f) * sx,
                                    rf.top + (pts[0].attrAny("y")?.toFloatOrNull() ?: 0f) * sy,
                                    rf.left + (pts[1].attrAny("x")?.toFloatOrNull() ?: 0f) * sx,
                                    rf.top + (pts[1].attrAny("y")?.toFloatOrNull() ?: 0f) * sy,
                                    rf.left + (pts[2].attrAny("x")?.toFloatOrNull() ?: 0f) * sx,
                                    rf.top + (pts[2].attrAny("y")?.toFloatOrNull() ?: 0f) * sy
                                )
                                hasOp = true
                            }
                        }
                        "close" -> p.close()
                    }
                }
                return if (hasOp) p else null
            }

            fun buildPrstGeometryPath(prst: String, rf: android.graphics.RectF, avAdj: Float?): Path? {
                val p = Path()
                val l = rf.left; val t = rf.top; val r = rf.right; val b = rf.bottom
                val w = rf.width(); val h = rf.height(); val cx = rf.centerX(); val cy = rf.centerY()
                return when (prst) {
                    "roundRect", "wedgeRoundRectCallout" -> {
                        val ratio = ((avAdj ?: 16667f) / 100000f).coerceIn(0f, 0.5f)
                        val rad = min(w, h) * ratio
                        p.apply { addRoundRect(rf, rad, rad, Path.Direction.CW) }
                    }
                    "triangle" -> p.apply { moveTo(cx, t); lineTo(r, b); lineTo(l, b); close() }
                    "rtTriangle" -> p.apply { moveTo(l, t); lineTo(r, b); lineTo(l, b); close() }
                    "diamond" -> p.apply { moveTo(cx, t); lineTo(r, cy); lineTo(cx, b); lineTo(l, cy); close() }
                    "parallelogram" -> {
                        val skew = w * 0.2f
                        p.apply { moveTo(l + skew, t); lineTo(r, t); lineTo(r - skew, b); lineTo(l, b); close() }
                    }
                    "trapezoid" -> {
                        val inset = w * 0.18f
                        p.apply { moveTo(l + inset, t); lineTo(r - inset, t); lineTo(r, b); lineTo(l, b); close() }
                    }
                    "pentagon", "homePlate" -> p.apply {
                        if (prst == "homePlate") {
                            val tip = w * 0.2f
                            moveTo(l, t); lineTo(r - tip, t); lineTo(r, cy); lineTo(r - tip, b); lineTo(l, b); close()
                        } else {
                            moveTo(cx, t); lineTo(r, t + h * 0.38f); lineTo(r - w * 0.18f, b); lineTo(l + w * 0.18f, b); lineTo(l, t + h * 0.38f); close()
                        }
                    }
                    "chevron" -> p.apply {
                        val tip = w * 0.2f
                        moveTo(l, t); lineTo(r - tip, t); lineTo(r, cy); lineTo(r - tip, b); lineTo(l, b); lineTo(l + tip, cy); close()
                    }
                    "hexagon" -> p.apply {
                        val ix = w * 0.22f
                        moveTo(l + ix, t); lineTo(r - ix, t); lineTo(r, cy); lineTo(r - ix, b); lineTo(l + ix, b); lineTo(l, cy); close()
                    }
                    "plus" -> p.apply {
                        val bw = w * 0.32f; val bh = h * 0.32f
                        moveTo(l + bw, t); lineTo(r - bw, t); lineTo(r - bw, t + bh); lineTo(r, t + bh)
                        lineTo(r, b - bh); lineTo(r - bw, b - bh); lineTo(r - bw, b); lineTo(l + bw, b)
                        lineTo(l + bw, b - bh); lineTo(l, b - bh); lineTo(l, t + bh); lineTo(l + bw, t + bh); close()
                    }
                    "star5" -> p.apply {
                        val rx = w * 0.5f; val ry = h * 0.5f
                        for (i in 0 until 10) {
                            val radScale = if (i % 2 == 0) 1f else 0.42f
                            val ang = Math.toRadians(-90.0 + i * 36.0)
                            val px = cx + (cos(ang) * rx * radScale).toFloat()
                            val py = cy + (sin(ang) * ry * radScale).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    "rightArrow" -> p.apply {
                        val hw = w * 0.35f; val sy1 = t + h * 0.25f; val sy2 = b - h * 0.25f
                        moveTo(l, sy1); lineTo(r - hw, sy1); lineTo(r - hw, t); lineTo(r, cy); lineTo(r - hw, b); lineTo(r - hw, sy2); lineTo(l, sy2); close()
                    }
                    "leftArrow" -> p.apply {
                        val hw = w * 0.35f; val sy1 = t + h * 0.25f; val sy2 = b - h * 0.25f
                        moveTo(r, sy1); lineTo(l + hw, sy1); lineTo(l + hw, t); lineTo(l, cy); lineTo(l + hw, b); lineTo(l + hw, sy2); lineTo(r, sy2); close()
                    }
                    "upArrow" -> p.apply {
                        val hh = h * 0.35f; val sx1 = l + w * 0.25f; val sx2 = r - w * 0.25f
                        moveTo(sx1, b); lineTo(sx1, t + hh); lineTo(l, t + hh); lineTo(cx, t); lineTo(r, t + hh); lineTo(sx2, t + hh); lineTo(sx2, b); close()
                    }
                    "downArrow" -> p.apply {
                        val hh = h * 0.35f; val sx1 = l + w * 0.25f; val sx2 = r - w * 0.25f
                        moveTo(sx1, t); lineTo(sx1, b - hh); lineTo(l, b - hh); lineTo(cx, b); lineTo(r, b - hh); lineTo(sx2, b - hh); lineTo(sx2, t); close()
                    }
                    else -> null
                }
            }

            fun renderShapeTree(
                canvas: Canvas,
                spTree: Element,
                slideRels: Map<String, Pair<String, String>>,
                layoutCSld: Element?,
                masterCSld: Element?,
                masterRoot: Element?,
                xfrmState: PptGroupXfrm,
                clrMap: Map<String, String>,
                slidePlainTexts: MutableList<String>,
                isMasterOrLayout: Boolean
            ) {
                val nl = spTree.childNodes
                for (i in 0 until nl.length) {
                    val el = nl.item(i) as? Element ?: continue
                    when (el.localNameTag()) {
                        "grpSp" -> runCatching {
                            val grpXfrm = el.firstDirectChild("grpSpPr")?.firstDirectChild("xfrm")
                            val childState = if (grpXfrm != null) {
                                val offX = grpXfrm.firstDirectChild("off")?.attrAny("x")?.toFloatOrNull() ?: 0f
                                val offY = grpXfrm.firstDirectChild("off")?.attrAny("y")?.toFloatOrNull() ?: 0f
                                val extCx = grpXfrm.firstDirectChild("ext")?.attrAny("cx")?.toFloatOrNull() ?: 0f
                                val extCy = grpXfrm.firstDirectChild("ext")?.attrAny("cy")?.toFloatOrNull() ?: 0f
                                val chOffX = grpXfrm.firstDirectChild("chOff")?.attrAny("x")?.toFloatOrNull() ?: 0f
                                val chOffY = grpXfrm.firstDirectChild("chOff")?.attrAny("y")?.toFloatOrNull() ?: 0f
                                val chExtCx = grpXfrm.firstDirectChild("chExt")?.attrAny("cx")?.toFloatOrNull() ?: extCx
                                val chExtCy = grpXfrm.firstDirectChild("chExt")?.attrAny("cy")?.toFloatOrNull() ?: extCy
                                val sx = if (chExtCx > 1f) xfrmState.scaleX * (extCx / chExtCx) else xfrmState.scaleX
                                val sy = if (chExtCy > 1f) xfrmState.scaleY * (extCy / chExtCy) else xfrmState.scaleY
                                PptGroupXfrm(
                                    scaleX = sx,
                                    scaleY = sy,
                                    offX = xfrmState.offX + offX * xfrmState.scaleX - chOffX * sx,
                                    offY = xfrmState.offY + offY * xfrmState.scaleY - chOffY * sy
                                )
                            } else xfrmState
                            renderShapeTree(canvas, el, slideRels, layoutCSld, masterCSld, masterRoot, childState, clrMap, slidePlainTexts, isMasterOrLayout)
                        }
                        "AlternateContent" -> runCatching {
                            val chosen = el.firstDirectChild("Choice") ?: el.firstDirectChild("Fallback")
                            if (chosen != null) renderShapeTree(canvas, chosen, slideRels, layoutCSld, masterCSld, masterRoot, xfrmState, clrMap, slidePlainTexts, isMasterOrLayout)
                        }
                        "pic" -> runCatching {
                            val b = extractXfrmBounds(el, xfrmState) ?: floatArrayOf(40f, 40f, renderW - 80f, renderH - 80f, 0f, 0f, 0f)
                            if (b[2] <= 1f || b[3] <= 1f) return@runCatching
                            val blipFillEl = el.firstDirectChild("blipFill")
                            val rId = blipFillEl?.firstDirectChild("blip")?.let { blip ->
                                blip.attrAny("embed")?.takeIf { it.isNotBlank() } ?: blip.attrAny("link")
                            } ?: el.allDescendants("blip").firstOrNull()?.let { blip ->
                                blip.attrAny("embed")?.takeIf { it.isNotBlank() } ?: blip.attrAny("link")
                            }
                            val imgPath = rId?.let { slideRels[it]?.second }
                            if (imgPath != null) {
                                val bmp = archive.decodeBitmap(imgPath, 1600)
                                if (bmp != null) {
                                    canvas.save()
                                    val cx = b[0] + b[2] * 0.5f
                                    val cy = b[1] + b[3] * 0.5f
                                    if (b[4] != 0f) canvas.rotate(b[4], cx, cy)
                                    if (b[5] > 0.5f || b[6] > 0.5f) {
                                        canvas.scale(if (b[5] > 0.5f) -1f else 1f, if (b[6] > 0.5f) -1f else 1f, cx, cy)
                                    }
                                    drawBitmapWithSrcRect(canvas, bmp, android.graphics.RectF(b[0], b[1], b[0] + b[2], b[1] + b[3]), blipFillEl)
                                    canvas.restore()
                                    bmp.recycle()
                                }
                            }
                        }
                        "cxnSp", "sp" -> runCatching {
                            val nvSpPr = el.firstDirectChild("nvSpPr") ?: el.firstDirectChild("nvCxnSpPr")
                            val phEl = nvSpPr?.firstDirectChild("nvPr")?.firstDirectChild("ph")
                            val phType = phEl?.attrAny("type")
                            val phIdx = phEl?.attrAny("idx")
                            if (isMasterOrLayout && phEl != null) {
                                return@runCatching
                            }
                            val layoutDefaults = if (phEl != null) findMatchingPhDefaults(layoutCSld, phType, phIdx, xfrmState, clrMap) else PptPhDefaults()
                            val masterDefaults = if (phEl != null) findMatchingPhDefaults(masterCSld, phType, phIdx, xfrmState, clrMap) else PptPhDefaults()
                            val mergedPh = PptPhDefaults(
                                xfrmBounds = layoutDefaults.xfrmBounds ?: masterDefaults.xfrmBounds,
                                fontSizePx = layoutDefaults.fontSizePx ?: masterDefaults.fontSizePx,
                                bold = layoutDefaults.bold ?: masterDefaults.bold,
                                textColor = layoutDefaults.textColor ?: masterDefaults.textColor,
                                align = layoutDefaults.align ?: masterDefaults.align
                            )

                            val b = extractXfrmBounds(el, xfrmState)
                                ?: mergedPh.xfrmBounds
                                ?: floatArrayOf(72f, 60f, renderW - 144f, renderH - 120f, 0f, 0f, 0f)
                            val spPr = el.firstDirectChild("spPr")
                            val styleEl = el.firstDirectChild("style")
                            val fillRefEl = styleEl?.firstDirectChild("fillRef")?.takeIf { it.attrAny("idx") != "0" }
                            val fillRefCol = fillRefEl?.let { parseOoxmlColorNode(it, themeColors, clrMap) }
                            val lnRefCol = styleEl?.firstDirectChild("lnRef")?.takeIf { it.attrAny("idx") != "0" }?.let {
                                parseOoxmlColorNode(it, themeColors, clrMap)
                            }
                            val fontRefCol = styleEl?.firstDirectChild("fontRef")?.let {
                                parseOoxmlColorNode(it, themeColors, clrMap)
                            }

                            val rf = android.graphics.RectF(b[0], b[1], b[0] + b[2], b[1] + b[3])
                            val fillRefIdx = fillRefEl?.attrAny("idx")?.toIntOrNull() ?: 0
                            val fmtFillPaint = if (fillRefIdx in 1..fmtScheme.fillStyleNodes.size && fillRefCol != null) {
                                resolveDirectThemeFillNode(fmtScheme.fillStyleNodes[fillRefIdx - 1], rf, clrMap, fillRefCol)
                            } else null
                            val fillPaint = if (el.localNameTag() == "cxnSp") null else {
                                resolveFillPaint(spPr, rf, clrMap, fallbackColor = null)
                                    ?: fmtFillPaint
                                    ?: fillRefCol?.let { Paint(Paint.ANTI_ALIAS_FLAG).apply { color = it; style = Paint.Style.FILL } }
                            }
                            val spBlipFill = spPr?.firstDirectChild("blipFill")
                            val blipRid = spBlipFill?.firstDirectChild("blip")?.let { blip ->
                                blip.attrAny("embed")?.takeIf { it.isNotBlank() } ?: blip.attrAny("link")
                            }

                            val lnEl = spPr?.firstDirectChild("ln")
                            val hasNoLine = lnEl?.firstDirectChild("noFill") != null
                            val strokeCol = if (hasNoLine) null else parseOoxmlColorNode(lnEl?.firstDirectChild("solidFill"), themeColors, clrMap) ?: lnRefCol
                            val strokeW = ((lnEl?.attrAny("w")?.toFloatOrNull() ?: 12700f) * emuToPxX).coerceIn(1.5f, 14f)
                            val custPath = buildCustGeomPath(spPr, rf)
                            val prst = spPr?.firstDirectChild("prstGeom")?.attrAny("prst")
                                ?: if (el.localNameTag() == "cxnSp") "straightConnector1" else "rect"
                            val avAdj = spPr?.firstDirectChild("prstGeom")?.firstDirectChild("avLst")
                                ?.firstDirectChild("gd")?.attrAny("val")?.toFloatOrNull()

                            if (b[2] > 0.5f && b[3] > 0.5f) {
                                val strP = strokeCol?.let { sc ->
                                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = sc
                                        style = Paint.Style.STROKE
                                        strokeWidth = strokeW
                                        strokeCap = Paint.Cap.ROUND
                                        strokeJoin = Paint.Join.ROUND
                                        val dashName = lnEl?.firstDirectChild("prstDash")?.attrAny("val")
                                        pathEffect = when (dashName) {
                                            "dot", "sysDot" -> DashPathEffect(floatArrayOf(strokeW * 1.5f, strokeW * 2.2f), 0f)
                                            "dash", "sysDash", "lgDash" -> DashPathEffect(floatArrayOf(strokeW * 4.5f, strokeW * 2.6f), 0f)
                                            "dashDot", "lgDashDot" -> DashPathEffect(floatArrayOf(strokeW * 4.5f, strokeW * 2.2f, strokeW * 1.5f, strokeW * 2.2f), 0f)
                                            else -> null
                                        }
                                    }
                                }

                                canvas.save()
                                if (b[4] != 0f) canvas.rotate(b[4], rf.centerX(), rf.centerY())

                                val imgPath = blipRid?.let { slideRels[it]?.second }
                                if (imgPath != null) {
                                    archive.decodeBitmap(imgPath, 1600)?.let { spBmp ->
                                        drawBitmapWithSrcRect(canvas, spBmp, rf, spBlipFill)
                                        spBmp.recycle()
                                    }
                                }

                                if (custPath != null) {
                                    fillPaint?.let { canvas.drawPath(custPath, it) }
                                    strP?.let { canvas.drawPath(custPath, it) }
                                } else {
                                    when (prst) {
                                        "ellipse", "oval" -> {
                                            fillPaint?.let { canvas.drawOval(rf, it) }
                                            strP?.let { canvas.drawOval(rf, it) }
                                        }
                                        "line", "straightConnector1" -> {
                                            val sx = if (b[5] > 0.5f) rf.right else rf.left
                                            val ex = if (b[5] > 0.5f) rf.left else rf.right
                                            val sy = if (b[6] > 0.5f) rf.bottom else rf.top
                                            val ey = if (b[6] > 0.5f) rf.top else rf.bottom
                                            val pLine = strP ?: fillPaint?.apply { style = Paint.Style.STROKE; strokeWidth = strokeW }
                                            pLine?.let { canvas.drawLine(sx, sy, ex, ey, it) }
                                        }
                                        else -> {
                                            val customPath = buildPrstGeometryPath(prst, rf, avAdj)
                                            if (customPath != null) {
                                                fillPaint?.let { canvas.drawPath(customPath, it) }
                                                strP?.let { canvas.drawPath(customPath, it) }
                                            } else {
                                                fillPaint?.let { canvas.drawRect(rf, it) }
                                                strP?.let { canvas.drawRect(rf, it) }
                                            }
                                        }
                                    }
                                }
                                canvas.restore()
                            }

                            el.firstDirectChild("txBody")?.let { txBody ->
                                val drawRectW = b[2].coerceAtLeast(120f)
                                val drawRectH = b[3].coerceAtLeast(44f)
                                canvas.save()
                                if (b[4] != 0f) canvas.rotate(b[4], b[0] + drawRectW * 0.5f, b[1] + drawRectH * 0.5f)
                                drawTxBodyIntoRect(
                                    canvas = canvas,
                                    txBody = txBody,
                                    left = b[0],
                                    top = b[1],
                                    width = drawRectW,
                                    height = drawRectH,
                                    phType = phType,
                                    phDefaults = mergedPh,
                                    masterRoot = masterRoot,
                                    shapeStyleFontColor = fontRefCol,
                                    clrMap = clrMap,
                                    slidePlainTexts = slidePlainTexts
                                )
                                canvas.restore()
                            }
                        }
                        "graphicFrame" -> runCatching {
                            val b = extractXfrmBounds(el, xfrmState) ?: return@runCatching
                            val tbl = el.allDescendants("tbl").firstOrNull() ?: return@runCatching
                            val tblPr = tbl.firstDirectChild("tblPr")
                            val hasFirstRow = tblPr?.attrAny("firstRow") != "0"
                            val hasBandRow = tblPr?.attrAny("bandRow") != "0"
                            val gridCols = tbl.firstDirectChild("tblGrid")?.directChildren("gridCol")
                                ?.mapNotNull { it.attrAny("w")?.toFloatOrNull()?.times(xfrmState.scaleX) }
                                ?.takeIf { it.isNotEmpty() }
                            val rows = tbl.directChildren("tr")
                            if (rows.isEmpty()) return@runCatching
                            val colWidths = gridCols ?: List(rows.first().directChildren("tc").size.coerceAtLeast(1)) {
                                b[2] / rows.first().directChildren("tc").size.coerceAtLeast(1)
                            }
                            val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.parseColor("#CBD5E1")
                                style = Paint.Style.STROKE
                                strokeWidth = 1.6f
                            }
                            val rowBaseHeights = rows.map { tr ->
                                ((tr.attrAny("h")?.toFloatOrNull() ?: 360000f) * xfrmState.scaleY).coerceAtLeast(28f)
                            }.toMutableList()
                            rows.forEachIndexed { rIdx, tr ->
                                val cells = tr.directChildren("tc")
                                var cCursor = 0
                                while (cCursor < colWidths.size) {
                                    val cell = cells.getOrNull(cCursor)
                                    val hMerge = cell?.attrAny("hMerge") == "1"
                                    val vMerge = cell?.attrAny("vMerge") == "1"
                                    val span = cell?.attrAny("gridSpan")?.toIntOrNull()?.coerceIn(1, colWidths.size - cCursor) ?: 1
                                    if (!hMerge && !vMerge && cell != null) {
                                        var cw = 0f
                                        for (s in 0 until span) cw += colWidths[cCursor + s]
                                        val rowSpan = cell.attrAny("rowSpan")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                        if (rowSpan == 1) {
                                            val plain = cell.allDescendants("t").joinToString(" ") { it.textContent ?: "" }.trim()
                                            val approxTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 14f * ptToPx }
                                            val ly = StaticLayout.Builder.obtain(plain, 0, plain.length, approxTp, (cw - 14f).toInt().coerceAtLeast(24)).build()
                                            rowBaseHeights[rIdx] = max(rowBaseHeights[rIdx], ly.height + 18f)
                                        }
                                    }
                                    cCursor += span
                                }
                            }

                            var ry = b[1]
                            rows.forEachIndexed { rIdx, tr ->
                                val rowH = rowBaseHeights[rIdx]
                                val cells = tr.directChildren("tc")
                                var rx = b[0]
                                var cIdx = 0
                                while (cIdx < colWidths.size) {
                                    val cellEl = cells.getOrNull(cIdx)
                                    val hMerge = cellEl?.attrAny("hMerge") == "1"
                                    val vMerge = cellEl?.attrAny("vMerge") == "1"
                                    val gridSpan = cellEl?.attrAny("gridSpan")?.toIntOrNull()?.coerceIn(1, colWidths.size - cIdx) ?: 1
                                    val rowSpan = cellEl?.attrAny("rowSpan")?.toIntOrNull()?.coerceIn(1, rows.size - rIdx) ?: 1
                                    var cw = 0f
                                    for (s in 0 until gridSpan) cw += colWidths[cIdx + s]
                                    if (!hMerge && !vMerge) {
                                        var ch = 0f
                                        for (rs in 0 until rowSpan) ch += rowBaseHeights[rIdx + rs]
                                        val tcPr = cellEl?.firstDirectChild("tcPr")
                                        val cellFill = resolveFillPaint(
                                            tcPr,
                                            android.graphics.RectF(rx, ry, rx + cw, ry + ch),
                                            clrMap,
                                            fallbackColor = when {
                                                rIdx == 0 && hasFirstRow -> themeColors["accent1"]?.let { c ->
                                                    android.graphics.Color.argb(36, android.graphics.Color.red(c), android.graphics.Color.green(c), android.graphics.Color.blue(c))
                                                } ?: android.graphics.Color.parseColor("#E0E7FF")
                                                hasBandRow && rIdx % 2 == 1 -> android.graphics.Color.parseColor("#F8FAFC")
                                                else -> null
                                            }
                                        )
                                        if (cellFill != null) {
                                            canvas.drawRect(rx, ry, rx + cw, ry + ch, cellFill)
                                        }
                                        canvas.drawRect(rx, ry, rx + cw, ry + ch, borderP)
                                        cellEl?.firstDirectChild("txBody")?.let { txBody ->
                                            drawTxBodyIntoRect(
                                                canvas = canvas,
                                                txBody = txBody,
                                                left = rx,
                                                top = ry,
                                                width = cw,
                                                height = ch,
                                                phType = null,
                                                phDefaults = PptPhDefaults(),
                                                masterRoot = null,
                                                shapeStyleFontColor = null,
                                                clrMap = clrMap,
                                                slidePlainTexts = slidePlainTexts,
                                                defaultSizeOverridePx = 13f * ptToPx,
                                                defaultBoldOverride = rIdx == 0 && hasFirstRow
                                            )
                                        }
                                    }
                                    rx += cw
                                    cIdx++
                                }
                                ry += rowH
                            }
                        }
                    }
                }
            }

            onProgress?.invoke(0.18f)
            val rootXfrm = PptGroupXfrm(emuToPxX, emuToPxY, 0f, 0f)
            PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                val bnFont = runCatching {
                    context.resources.openRawResource(R.font.noto_sans_bengali).use {
                        PDType0Font.load(doc, it, true)
                    }
                }.getOrNull()
                val latinFont = runCatching {
                    context.resources.openRawResource(R.font.plus_jakarta_sans).use {
                        PDType0Font.load(doc, it, true)
                    }
                }.getOrNull()

                orderedSlidePaths.forEachIndexed { slideIdx, slidePath ->
                    val bmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp).apply { drawColor(android.graphics.Color.WHITE) }
                    val slidePlainTexts = mutableListOf<String>()

                    runCatching {
                        val slideFileName = slidePath.substringAfterLast('/')
                        val slideDir = slidePath.substringBeforeLast('/', "")
                        val relsPath = if (slideDir.isBlank()) "_rels/$slideFileName.rels" else "$slideDir/_rels/$slideFileName.rels"
                        val slideRels = parseOoxmlRelationships(archive.getBytes(relsPath), slideDir)

                        val slideRoot = archive.getBytes(slidePath)?.let { parseXmlDom(it) }
                        val slideCSld = slideRoot?.firstDirectChild("cSld")

                        val layoutPath = slideRels.values.firstOrNull { it.first.contains("slideLayout", true) }?.second
                        val layoutRels = layoutPath?.let { lp ->
                            val lf = lp.substringAfterLast('/')
                            val ld = lp.substringBeforeLast('/', "")
                            val lr = if (ld.isBlank()) "_rels/$lf.rels" else "$ld/_rels/$lf.rels"
                            parseOoxmlRelationships(archive.getBytes(lr), ld)
                        } ?: emptyMap()
                        val layoutRoot = layoutPath?.let { archive.getBytes(it) }?.let { parseXmlDom(it) }
                        val layoutCSld = layoutRoot?.firstDirectChild("cSld")

                        val masterPath = layoutRels.values.firstOrNull { it.first.contains("slideMaster", true) }?.second
                        val masterRels = masterPath?.let { mp ->
                            val mf = mp.substringAfterLast('/')
                            val md = mp.substringBeforeLast('/', "")
                            val mr = if (md.isBlank()) "_rels/$mf.rels" else "$md/_rels/$mf.rels"
                            parseOoxmlRelationships(archive.getBytes(mr), md)
                        } ?: emptyMap()
                        val masterRoot = masterPath?.let { archive.getBytes(it) }?.let { parseXmlDom(it) }
                        val masterCSld = masterRoot?.firstDirectChild("cSld")

                        // Resolve master clrMap + per-layout/slide clrMapOvr
                        val effectiveClrMap = LinkedHashMap(parsePptClrMap(masterRoot?.firstDirectChild("clrMap")))
                        layoutRoot?.firstDirectChild("clrMapOvr")?.firstDirectChild("overrideClrMapping")?.let { ov ->
                            effectiveClrMap.putAll(parsePptClrMap(ov))
                        }
                        slideRoot?.firstDirectChild("clrMapOvr")?.firstDirectChild("overrideClrMapping")?.let { ov ->
                            effectiveClrMap.putAll(parsePptClrMap(ov))
                        }

                        // Background precedence: slide -> layout -> master -> crisp white
                        val bgDrawn = drawBackgroundFromNode(canvas, slideCSld, slideRels, effectiveClrMap) ||
                            drawBackgroundFromNode(canvas, layoutCSld, layoutRels, effectiveClrMap) ||
                            drawBackgroundFromNode(canvas, masterCSld, masterRels, effectiveClrMap)
                        if (!bgDrawn) {
                            canvas.drawColor(android.graphics.Color.WHITE)
                        }

                        // Decorative artwork from master & layout (non-placeholder shapes/pics)
                        val showMasterSp = slideRoot?.attrAny("showMasterSp") != "0" && layoutRoot?.attrAny("showMasterSp") != "0"
                        if (showMasterSp) {
                            masterCSld?.firstDirectChild("spTree")?.let {
                                renderShapeTree(canvas, it, masterRels, layoutCSld, masterCSld, masterRoot, rootXfrm, effectiveClrMap, slidePlainTexts, isMasterOrLayout = true)
                            }
                            layoutCSld?.firstDirectChild("spTree")?.let {
                                renderShapeTree(canvas, it, layoutRels, layoutCSld, masterCSld, masterRoot, rootXfrm, effectiveClrMap, slidePlainTexts, isMasterOrLayout = true)
                            }
                        }
                        // Actual slide content
                        slideCSld?.firstDirectChild("spTree")?.let {
                            renderShapeTree(canvas, it, slideRels, layoutCSld, masterCSld, masterRoot, rootXfrm, effectiveClrMap, slidePlainTexts, isMasterOrLayout = false)
                        }
                    }

                    val page = PDPage(slideRect)
                    doc.addPage(page)
                    val pdImg = JPEGFactory.createFromImage(doc, bmp, 0.90f)
                    bmp.recycle()
                    PDPageContentStream(doc, page).use { cs ->
                        cs.drawImage(pdImg, 0f, 0f, slideRect.width, slideRect.height)
                        embedHiddenSearchableLines(
                            cs = cs,
                            lines = slidePlainTexts,
                            bengaliFont = bnFont,
                            latinFont = latinFont,
                            startX = 40f,
                            startY = slideRect.height - 40f,
                            minY = 30f,
                            lineStep = 14f,
                            fontSize = 10f
                        )
                    }
                    onProgress?.invoke(0.18f + 0.78f * ((slideIdx + 1f) / orderedSlidePaths.size.coerceAtLeast(1)))
                }
                outputFile.parentFile?.mkdirs()
                doc.save(outputFile)
            }
            onProgress?.invoke(1f)
            outputFile.exists() && outputFile.length() > 0L
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { archive?.close() }
            runCatching { tempInput?.delete() }
        }
    }

    private fun isPdfSyntaxLine(line: String): Boolean {
        val t = line.trim()
        if (t.isEmpty()) return true
        return t.startsWith("%PDF") ||
            t.contains("NotePDF_Annotations_V1") ||
            t.contains("endobj") ||
            t.contains("endstream") ||
            t.contains("startxref") ||
            t.contains("/Type /") ||
            t.contains("/Type/") ||
            t.contains("/Pages") ||
            t.contains("/Contents") ||
            t.contains("/Resources") ||
            t.contains("/MediaBox") ||
            t.contains("/Filter") ||
            t.contains("/Length ") ||
            Regex("""^\d+\s+\d+\s+obj$""").matches(t)
    }

    private fun extractReadableStringsFromLegacyOffice(bytes: ByteArray): String {
        if (isPdfMagicBytes(bytes)) return ""
        val sb = StringBuilder()
        var pdfSyntaxHits = 0
        // 1. Scan UTF-16LE runs (used by OLE2 .doc / .ppt TextCharsAtom for English + Bangla)
        if (bytes.size >= 16) {
            val u16 = StringBuilder()
            var i = 0
            while (i + 1 < bytes.size) {
                val lo = bytes[i].toInt() and 0xFF
                val hi = bytes[i + 1].toInt() and 0xFF
                val ch = (hi shl 8) or lo
                val isPrintable = (ch in 0x20..0x7E) || (ch in 0x0980..0x09FF) || ch == 10 || ch == 13
                if (isPrintable && !(hi == 0 && lo == 0)) {
                    u16.append(if (ch == 13) '\n' else ch.toChar())
                    i += 2
                } else {
                    if (u16.length >= 6) {
                        val s = u16.toString().trim()
                        if (isPdfSyntaxLine(s)) pdfSyntaxHits++
                        else if (s.any { it.isLetterOrDigit() }) sb.appendLine(s)
                    }
                    u16.setLength(0)
                    i += 2
                }
            }
            if (u16.length >= 6) {
                val s = u16.toString().trim()
                if (isPdfSyntaxLine(s)) pdfSyntaxHits++
                else if (s.any { it.isLetterOrDigit() }) sb.appendLine(s)
            }
        }
        // 2. Also scan UTF-8 / ASCII printable runs (>= 6 chars) if UTF-16LE yielded little
        val current = StringBuilder()
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if (c in 32..126 || c == 10 || c == 13) {
                current.append(c.toChar())
            } else {
                if (current.length >= 6) {
                    val s = current.toString().trim()
                    if (isPdfSyntaxLine(s)) pdfSyntaxHits++
                    else if (s.any { it.isLetterOrDigit() }) sb.appendLine(s)
                }
                current.setLength(0)
            }
        }
        if (current.length >= 6) {
            val s = current.toString().trim()
            if (isPdfSyntaxLine(s)) pdfSyntaxHits++
            else if (s.any { it.isLetterOrDigit() }) sb.appendLine(s)
        }
        if (pdfSyntaxHits >= 3) return ""
        return sb.toString().lines().filterNot { isPdfSyntaxLine(it) }.distinct().take(240).joinToString("\n")
    }

    fun buildStudySummaryMarkdown(
        docName: String,
        annotations: List<PageAnnotation>,
        flashcards: List<com.example.data.local.entity.FlashcardEntity>
    ): String = buildString {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        appendLine("# Study Summary — $docName")
        appendLine("_Generated on $stamp • ${annotations.size} highlights/notes • ${flashcards.size} flashcards_")
        appendLine()
        val grouped = annotations.groupBy { it.pageIndex }.toSortedMap()
        if (grouped.isNotEmpty()) {
            appendLine("## Highlights & Notes")
            grouped.forEach { (pageIdx, items) ->
                appendLine("### Page ${pageIdx + 1}")
                items.forEach { ann ->
                    val tag = when (ann.type) {
                        AnnotationType.HIGHLIGHTER -> "Highlight"
                        AnnotationType.STICKY_NOTE -> "Sticky Note"
                        AnnotationType.TEXT_BOX -> "Note"
                        else -> ann.type.name
                    }
                    val body = ann.text.ifBlank { "Highlighted region (${ann.points.size} pts)" }
                    appendLine("- **[$tag]** $body")
                }
                appendLine()
            }
        }
        if (flashcards.isNotEmpty()) {
            appendLine("## Flashcards")
            flashcards.forEachIndexed { idx, fc ->
                appendLine("${idx + 1}. **Q (p.${fc.pageIndex + 1}):** ${fc.question}")
                appendLine("   - **A:** ${fc.answer}")
            }
        }
    }

    suspend fun exportVisualStudySheetPdf(
        outFile: File,
        docName: String,
        annotations: List<PageAnnotation>,
        flashcards: List<com.example.data.local.entity.FlashcardEntity>
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val pdfDoc = android.graphics.pdf.PdfDocument()
            val pageW = 595
            val pageH = 842
            val margin = 38f
            val contentW = pageW - margin * 2f

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0F172A.toInt() }
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0D9488.toInt() }
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF8FAFC.toInt() }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFCBD5E1.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
            }
            val subTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFCBD5E1.toInt()
                textSize = 10f
            }
            val sectionTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F172A.toInt()
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
            }
            val bodyTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF1E293B.toInt()
                textSize = 10.5f
            }
            val metaTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF475569.toInt()
                textSize = 9f
                typeface = Typeface.DEFAULT_BOLD
            }

            var pageNum = 1
            var page = pdfDoc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            var y = 0f

            // Top Banner
            canvas.drawRect(0f, 0f, pageW.toFloat(), 86f, headerPaint)
            canvas.drawRect(0f, 82f, pageW.toFloat(), 86f, accentPaint)
            canvas.drawText("SLATE Study Sheet — $docName".take(54), margin, 36f, titleTp)
            val stamp = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("${annotations.size} Notes/Highlights  •  ${flashcards.size} Flashcards  •  $stamp", margin, 60f, subTp)
            y = 106f

            fun ensureSpace(neededH: Float) {
                if (y + neededH > pageH - margin) {
                    pdfDoc.finishPage(page)
                    pageNum++
                    page = pdfDoc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    y = margin
                }
            }

            if (annotations.isNotEmpty()) {
                ensureSpace(32f)
                canvas.drawText("Highlights & Page Notes", margin, y, sectionTp)
                y += 14f
                annotations.forEach { ann ->
                    val label = "Page ${ann.pageIndex + 1} • ${ann.type.name.replace('_', ' ')}"
                    val body = ann.text.ifBlank { "Highlighted region (${ann.points.size} points)" }
                    val sl = StaticLayout.Builder.obtain(body, 0, body.length, bodyTp, (contentW - 28f).toInt()).build()
                    val cardH = 26f + sl.height + 10f
                    ensureSpace(cardH + 8f)
                    val rect = android.graphics.RectF(margin, y, margin + contentW, y + cardH)
                    canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
                    canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
                    val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ann.colorArgb or (0xFF shl 24) }
                    canvas.drawRoundRect(android.graphics.RectF(margin, y, margin + 6f, y + cardH), 4f, 4f, swatchPaint)
                    canvas.drawText(label, margin + 14f, y + 15f, metaTp)
                    canvas.save()
                    canvas.translate(margin + 14f, y + 22f)
                    sl.draw(canvas)
                    canvas.restore()
                    y += cardH + 8f
                }
            }

            if (flashcards.isNotEmpty()) {
                ensureSpace(36f)
                y += 8f
                canvas.drawText("Flashcards Review Sheet", margin, y, sectionTp)
                y += 14f
                flashcards.forEachIndexed { idx, fc ->
                    val qTxt = "Q${idx + 1} (p.${fc.pageIndex + 1}): ${fc.question}"
                    val aTxt = "A: ${fc.answer}"
                    val slQ = StaticLayout.Builder.obtain(qTxt, 0, qTxt.length, metaTp, (contentW - 22f).toInt()).build()
                    val slA = StaticLayout.Builder.obtain(aTxt, 0, aTxt.length, bodyTp, (contentW - 22f).toInt()).build()
                    val cardH = 14f + slQ.height + 4f + slA.height + 10f
                    ensureSpace(cardH + 8f)
                    val rect = android.graphics.RectF(margin, y, margin + contentW, y + cardH)
                    canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
                    canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
                    canvas.save()
                    canvas.translate(margin + 12f, y + 10f)
                    slQ.draw(canvas)
                    canvas.translate(0f, slQ.height + 4f)
                    slA.draw(canvas)
                    canvas.restore()
                    y += cardH + 8f
                }
            }

            pdfDoc.finishPage(page)
            FileOutputStream(outFile).use { fos -> pdfDoc.writeTo(fos) }
            pdfDoc.close()
            outFile.exists() && outFile.length() > 0L
        }.getOrDefault(false)
    }
}
