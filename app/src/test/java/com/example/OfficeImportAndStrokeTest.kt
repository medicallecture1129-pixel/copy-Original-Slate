package com.example

import android.app.Application
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.model.StrokePoint
import com.example.pdf.DetectedImportFormat
import com.example.pdf.LegacyDocBlock
import com.example.pdf.LegacyOfficeParser
import com.example.pdf.Ole2DocKind
import com.example.pdf.PdfDocumentEngine
import com.example.ui.components.computeSmoothVariableRadii
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfficeImportAndStrokeTest {

    @Test
    fun `detectImportFormatFromBytes sniffs extensionless PDF image OOXML SLATE and OLE2 containers`() {
        val pdfBytes = "%PDF-1.4\n%fake".toByteArray()
        assertEquals(
            DetectedImportFormat.PDF,
            PdfDocumentEngine.detectImportFormatFromBytes(pdfBytes, "download", "application/octet-stream")
        )

        val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00)
        assertEquals(
            DetectedImportFormat.IMAGE,
            PdfDocumentEngine.detectImportFormatFromBytes(pngBytes, "image_file", "application/octet-stream")
        )

        val docxZip = buildZipBytes(
            "[Content_Types].xml" to "<Types/>",
            "word/document.xml" to "<w:document/>"
        )
        assertEquals(
            DetectedImportFormat.DOCX,
            PdfDocumentEngine.detectImportFormatFromBytes(docxZip, "document_blob", "application/zip")
        )

        val pptxZip = buildZipBytes(
            "[Content_Types].xml" to "<Types/>",
            "ppt/presentation.xml" to "<p:presentation/>"
        )
        assertEquals(
            DetectedImportFormat.PPTX,
            PdfDocumentEngine.detectImportFormatFromBytes(pptxZip, "deck_blob", "application/octet-stream")
        )

        val slateZip = buildZipBytes(
            "manifest.json" to """{"version":1}""",
            "document.pdf" to "%PDF-1.4"
        )
        assertEquals(
            DetectedImportFormat.SLATE,
            PdfDocumentEngine.detectImportFormatFromBytes(slateZip, "notebook_backup", "application/zip")
        )

        val legacyDoc = buildMinimalOle2(listOf("WordDocument" to ByteArray(512)))
        assertEquals(Ole2DocKind.DOC, LegacyOfficeParser.detectOle2Kind(legacyDoc))
        assertEquals(
            DetectedImportFormat.DOC,
            PdfDocumentEngine.detectImportFormatFromBytes(legacyDoc, "legacy_blob", "application/octet-stream")
        )

        val legacyPpt = buildMinimalOle2(listOf("PowerPoint Document" to ByteArray(64)))
        assertEquals(Ole2DocKind.PPT, LegacyOfficeParser.detectOle2Kind(legacyPpt))
        assertEquals(
            DetectedImportFormat.PPT,
            PdfDocumentEngine.detectImportFormatFromBytes(legacyPpt, "legacy_slides", "application/octet-stream")
        )
    }

    @Test
    fun `legacy OLE2 doc parser extracts paragraphs tables and page breaks cleanly`() {
        // Text uses Word binary markers: \r (paragraph), \u0007 (cell/row end), \u000C (page break)
        val rawText = "Introduction\rCellA\u0007CellB\u0007\u0007\u000CSecond Page\r"
        val textBytes = rawText.toByteArray(Charsets.ISO_8859_1)

        // Place compressed CP1252 text at WordDocument offset 0x200
        val wordStream = ByteArray(0x200 + textBytes.size)
        System.arraycopy(textBytes, 0, wordStream, 0x200, textBytes.size)
        val fib = ByteBuffer.wrap(wordStream).order(ByteOrder.LITTLE_ENDIAN)
        fib.putShort(0x0A, 0x0000) // 0Table, unencrypted
        fib.putInt(0x4C, rawText.length) // ccpText

        // Clx with ClxtPcdt (0x02): lcbPcdt = 4*(1+1) + 8*1 = 16
        val tableStream = ByteArray(1 + 4 + 16)
        val tb = ByteBuffer.wrap(tableStream).order(ByteOrder.LITTLE_ENDIAN)
        tb.put(0, 0x02.toByte())
        tb.putInt(1, 16)
        tb.putInt(5, 0) // cp[0]
        tb.putInt(9, rawText.length) // cp[1]
        // PCD struct at offset 13 (8 bytes): fc compressed flag at +2 => (0x200 * 2) | 0x40000000
        tb.putInt(13 + 2, (0x200 * 2) or 0x40000000)

        fib.putInt(0x01A2, 0) // fcClx
        fib.putInt(0x01A6, tableStream.size) // lcbClx

        val docBytes = buildMinimalOle2(
            listOf(
                "WordDocument" to wordStream,
                "0Table" to tableStream
            )
        )

        val blocks = LegacyOfficeParser.extractLegacyDocBlocks(docBytes)
        assertTrue(blocks.any { it is LegacyDocBlock.Paragraph && it.text == "Introduction" })
        val tables = blocks.filterIsInstance<LegacyDocBlock.Table>()
        assertEquals(1, tables.size)
        assertEquals(listOf("CellA", "CellB"), tables.first().rows.first())
        assertTrue(blocks.any { it is LegacyDocBlock.PageBreak })
        assertTrue(blocks.any { it is LegacyDocBlock.Paragraph && it.text == "Second Page" })
    }

    @Test
    fun `legacy OLE2 ppt parser preserves ColorScheme coordinates and Bangla UTF-16LE slides`() {
        val docAtom = ByteArray(16)
        ByteBuffer.wrap(docAtom).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(0, 5760)
            putInt(4, 4320)
        }

        val schemeBytes = ByteArray(32).apply {
            // palette[0] = #FFFBEB background, palette[3] = #1E3A8A title
            this[0] = 0xFF.toByte(); this[1] = 0xFB.toByte(); this[2] = 0xEB.toByte()
            this[12] = 0x1E.toByte(); this[13] = 0x3A.toByte(); this[14] = 0x8A.toByte()
        }

        val clientAnchor = ByteArray(8)
        ByteBuffer.wrap(clientAnchor).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0, 300) // top
            putShort(2, 400) // left
            putShort(4, 5200) // right
            putShort(6, 1200) // bottom
        }

        val textHeader = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(0).array() // 0 = Title
        val slideText = "বাংলা ক্লাস\rদ্বিতীয় লাইন".toByteArray(Charsets.UTF_16LE)

        val clientTextbox = concatRecords(
            pptRecord(0x0000, 3999, textHeader),
            pptRecord(0x0000, 4000, slideText)
        )
        val spContainer = pptRecord(
            0x000F, 0xF004,
            concatRecords(
                pptRecord(0x0000, 0xF010, clientAnchor),
                pptRecord(0x000F, 0xF00D, clientTextbox)
            )
        )
        val slideContainer = pptRecord(
            0x000F, 1006,
            concatRecords(
                pptRecord(0x0000, 2032, schemeBytes),
                spContainer
            )
        )
        val pptStream = concatRecords(
            pptRecord(0x0000, 1001, docAtom),
            slideContainer
        )

        val pptBytes = buildMinimalOle2(listOf("PowerPoint Document" to pptStream))
        val slides = LegacyOfficeParser.extractLegacyPptSlides(pptBytes)
        assertEquals(1, slides.size)
        val s = slides.first()
        assertEquals(Color.rgb(0xFF, 0xFB, 0xEB), s.bgColorArgb)
        assertEquals(Color.rgb(0x1E, 0x3A, 0x8A), s.titleColorArgb)
        assertEquals(1, s.textBoxes.size)
        val box = s.textBoxes.first()
        assertTrue(box.isTitle)
        assertTrue(box.text.contains("বাংলা ক্লাস"))
        assertTrue((box.normLeft ?: 0f) > 0.05f && (box.normRight ?: 0f) < 0.95f)
    }

    @Test
    fun `convertWordToPdf and convertPptToPdf produce valid PDFs preserving text and layout`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        PDFBoxResourceLoader.init(app)

        // 1. Synthetic DOCX with docDefaults, basedOn Heading1, numbering list, and proportional tblGrid table
        val docxBytes = buildZipBytes(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="xml" ContentType="application/xml"/>
                </Types>""".trimIndent(),
            "word/styles.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:docDefaults>
                    <w:rPrDefault><w:rPr><w:sz w:val="22"/><w:color w:val="1E293B"/></w:rPr></w:rPrDefault>
                    <w:pPrDefault><w:pPr><w:spacing w:after="160" w:line="276"/></w:pPr></w:pPrDefault>
                  </w:docDefaults>
                  <w:style w:type="paragraph" w:styleId="BaseHead">
                    <w:rPr><w:b/><w:color w:val="1D4ED8"/></w:rPr>
                  </w:style>
                  <w:style w:type="paragraph" w:styleId="Heading1">
                    <w:basedOn w:val="BaseHead"/>
                    <w:rPr><w:sz w:val="36"/></w:rPr>
                  </w:style>
                </w:styles>""".trimIndent(),
            "word/numbering.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                <w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:abstractNum w:abstractNumId="1">
                    <w:lvl w:ilvl="0">
                      <w:start w:val="1"/>
                      <w:numFmt w:val="decimal"/>
                      <w:lvlText w:val="%1."/>
                      <w:pPr><w:ind w:left="720" w:hanging="360"/></w:pPr>
                    </w:lvl>
                  </w:abstractNum>
                  <w:num w:numId="5"><w:abstractNumId w:val="1"/></w:num>
                </w:numbering>""".trimIndent(),
            "word/document.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:body>
                    <w:p>
                      <w:pPr><w:pStyle w:val="Heading1"/></w:pPr>
                      <w:r><w:t>Physics Lecture Notes — বাংলা নোট</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:numPr><w:ilvl w:val="0"/><w:numId w:val="5"/></w:numPr></w:pPr>
                      <w:r><w:t>First numbered concept</w:t></w:r>
                    </w:p>
                    <w:tbl>
                      <w:tblGrid><w:gridCol w:w="3000"/><w:gridCol w:w="6000"/></w:tblGrid>
                      <w:tr>
                        <w:tc><w:p><w:r><w:t>Topic</w:t></w:r></w:p></w:tc>
                        <w:tc><w:p><w:r><w:t>Formula &amp; Notes</w:t></w:r></w:p></w:tc>
                      </w:tr>
                    </w:tbl>
                    <w:sectPr><w:pgSz w:w="11906" w:h="16838"/></w:sectPr>
                  </w:body>
                </w:document>""".trimIndent()
        )

        val docxInput = File(app.cacheDir, "in_${UUID.randomUUID()}.docx").apply { writeBytes(docxBytes) }
        val docxPdfOut = File(app.cacheDir, "out_docx_${UUID.randomUUID()}.pdf")
        val wordOk = PdfDocumentEngine.convertWordToPdf(app, Uri.fromFile(docxInput), docxPdfOut)
        assertTrue("DOCX conversion should succeed", wordOk)
        assertTrue(docxPdfOut.length() > 1024L)
        PDDocument.load(docxPdfOut).use { doc ->
            assertTrue(doc.numberOfPages >= 1)
            val txt = PDFTextStripper().getText(doc)
            assertTrue(txt.contains("Physics Lecture Notes"))
            assertTrue(txt.contains("First numbered concept"))
            assertTrue(txt.contains("Formula"))
        }

        // 2. Synthetic PPTX with slide size, clrMapOvr, theme fillRef, shape txBody, and table
        val pptxBytes = buildZipBytes(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"/>""".trimIndent(),
            "ppt/presentation.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                <p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"
                                xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <p:sldIdLst><p:sldId id="256" r:id="rId1"/></p:sldIdLst>
                  <p:sldSz cx="12192000" cy="6858000"/>
                </p:presentation>""".trimIndent(),
            "ppt/_rels/presentation.xml.rels" to """<?xml version="1.0" encoding="UTF-8"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide1.xml"/>
                </Relationships>""".trimIndent(),
            "ppt/theme/theme1.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                <a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
                  <a:themeElements>
                    <a:clrScheme name="Custom">
                      <a:dk1><a:srgbClr val="0F172A"/></a:dk1>
                      <a:lt1><a:srgbClr val="FFFFFF"/></a:lt1>
                      <a:dk2><a:srgbClr val="1E293B"/></a:dk2>
                      <a:lt2><a:srgbClr val="F8FAFC"/></a:lt2>
                      <a:accent1><a:srgbClr val="2563EB"/></a:accent1>
                    </a:clrScheme>
                    <a:fmtScheme name="Office">
                      <a:fillStyleLst>
                        <a:solidFill><a:schemeClr val="phClr"/></a:solidFill>
                      </a:fillStyleLst>
                    </a:fmtScheme>
                  </a:themeElements>
                </a:theme>""".trimIndent(),
            "ppt/slides/slide1.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"
                       xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
                  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
                  <p:cSld>
                    <p:bg><p:bgPr><a:solidFill><a:schemeClr val="lt2"/></a:solidFill></p:bgPr></p:bg>
                    <p:spTree>
                      <p:sp>
                        <p:nvSpPr><p:cNvPr id="2" name="Title"/><p:nvPr><p:ph type="title"/></p:nvPr></p:nvSpPr>
                        <p:spPr>
                          <a:xfrm><a:off x="609600" y="457200"/><a:ext cx="10972800" cy="1143000"/></a:xfrm>
                          <a:prstGeom prst="roundRect"/>
                        </p:spPr>
                        <p:style><a:fillRef idx="1"><a:schemeClr val="accent1"/></a:fillRef></p:style>
                        <p:txBody>
                          <a:p><a:r><a:rPr sz="3200" b="1"><a:solidFill><a:schemeClr val="lt1"/></a:solidFill></a:rPr><a:t>Cardiology Slide Title</a:t></a:r></a:p>
                        </p:txBody>
                      </p:sp>
                      <p:graphicFrame>
                        <p:xfrm><a:off x="609600" y="2000000"/><a:ext cx="8000000" cy="1800000"/></p:xfrm>
                        <a:graphic><a:graphicData><a:tbl>
                          <a:tblGrid><a:gridCol w="4000000"/><a:gridCol w="4000000"/></a:tblGrid>
                          <a:tr h="700000">
                            <a:tc><a:txBody><a:p><a:r><a:t>Parameter</a:t></a:r></a:p></a:txBody></a:tc>
                            <a:tc><a:txBody><a:p><a:r><a:t>Normal Range</a:t></a:r></a:p></a:txBody></a:tc>
                          </a:tr>
                        </a:tbl></a:graphicData></a:graphic>
                      </p:graphicFrame>
                    </p:spTree>
                  </p:cSld>
                </p:sld>""".trimIndent()
        )

        val pptxInput = File(app.cacheDir, "in_${UUID.randomUUID()}.pptx").apply { writeBytes(pptxBytes) }
        val pptxPdfOut = File(app.cacheDir, "out_pptx_${UUID.randomUUID()}.pdf")
        val pptOk = PdfDocumentEngine.convertPptToPdf(app, Uri.fromFile(pptxInput), pptxPdfOut)
        assertTrue("PPTX conversion should succeed", pptOk)
        assertTrue(pptxPdfOut.length() > 1024L)
        PDDocument.load(pptxPdfOut).use { doc ->
            assertEquals(1, doc.numberOfPages)
            val pageBox = doc.getPage(0).mediaBox
            assertTrue("16:9 slide width should exceed height", pageBox.width > pageBox.height)
            val txt = PDFTextStripper().getText(doc)
            assertTrue(txt.contains("Cardiology Slide Title"))
            assertTrue(txt.contains("Normal Range"))
        }
    }

    @Test
    fun `computeSmoothVariableRadii avoids sharp pinch collapse and NaN artifacts`() {
        val points = listOf(
            StrokePoint(0.10f, 0.20f, pressure = 0.2f),
            StrokePoint(0.18f, 0.20f, pressure = 0.7f),
            StrokePoint(0.25f, 0.20f, pressure = 0.9f),
            StrokePoint(0.25f, 0.35f, pressure = 0.8f), // 90-degree sharp corner
            StrokePoint(0.32f, 0.42f, pressure = 0.1f)
        )
        val baseRadius = 8f
        val pxStroke = baseRadius * 2f
        val radiiFountain = computeSmoothVariableRadii(points, pxStroke, 1000f, 1400f, isBrush = false)
        val radiiBrush = computeSmoothVariableRadii(points, pxStroke, 1000f, 1400f, isBrush = true)

        assertEquals(points.size, radiiFountain.size)
        assertEquals(points.size, radiiBrush.size)
        for (i in points.indices) {
            assertTrue("Fountain radius[$i] must be finite and positive", radiiFountain[i].isFinite() && radiiFountain[i] >= baseRadius * 0.4f)
            assertTrue("Fountain radius[$i] must stay bounded", radiiFountain[i] <= baseRadius * 1.4f)
            assertTrue("Brush radius[$i] must be finite and positive", radiiBrush[i].isFinite() && radiiBrush[i] >= baseRadius * 0.22f)
            assertTrue("Brush radius[$i] must stay bounded", radiiBrush[i] <= baseRadius * 1.6f)
        }
    }

    private fun buildZipBytes(vararg entries: Pair<String, String>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    private fun pptRecord(verInst: Int, recType: Int, body: ByteArray): ByteArray {
        val out = ByteArray(8 + body.size)
        ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0, verInst.toShort())
            putShort(2, recType.toShort())
            putInt(4, body.size)
        }
        System.arraycopy(body, 0, out, 8, body.size)
        return out
    }

    private fun concatRecords(vararg parts: ByteArray): ByteArray {
        val total = parts.sumOf { it.size }
        val out = ByteArray(total)
        var off = 0
        parts.forEach { p ->
            System.arraycopy(p, 0, out, off, p.size)
            off += p.size
        }
        return out
    }

    /**
     * Builds a valid minimal OLE2 container (512-byte sectors) storing arbitrary streams for testing.
     * Sector 0 = FAT, Sector 1 = Directory (Root + up to 3 stream entries), Sector 2+ = stream payloads.
     */
    private fun buildMinimalOle2(streams: List<Pair<String, ByteArray>>): ByteArray {
        require(streams.size <= 3)
        val secSize = 512
        var nextSec = 2
        val streamStartSectors = IntArray(streams.size)
        val sectorChain = mutableListOf<Pair<Int, Int>>() // sec -> nextSec

        streams.forEachIndexed { idx, (_, data) ->
            val neededSectors = ((data.size + secSize - 1) / secSize).coerceAtLeast(1)
            streamStartSectors[idx] = nextSec
            for (k in 0 until neededSectors) {
                val cur = nextSec + k
                val nxt = if (k + 1 < neededSectors) cur + 1 else -2 // END_OF_CHAIN
                sectorChain.add(cur to nxt)
            }
            nextSec += neededSectors
        }

        val totalSectors = nextSec
        val fileBytes = ByteArray(512 + totalSectors * secSize)
        val hdr = ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN)
        // Magic
        val magic = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte())
        System.arraycopy(magic, 0, fileBytes, 0, 8)
        hdr.putShort(24, 0x003E) // minor version
        hdr.putShort(26, 0x0003) // major version 3
        hdr.putShort(28, 0xFFFE.toShort()) // BOM
        hdr.putShort(30, 9) // sectorShift -> 512
        hdr.putShort(32, 6) // miniSectorShift -> 64
        hdr.putInt(44, 1) // numFatSectors
        hdr.putInt(48, 1) // firstDirSector
        hdr.putInt(56, 0) // miniCutoff = 0 -> read all from main FAT for simplicity
        hdr.putInt(60, -2) // no miniFAT
        hdr.putInt(68, -2) // no DIFAT
        for (i in 0 until 109) hdr.putInt(76 + i * 4, if (i == 0) 0 else -1)

        // Sector 0 = FAT
        val fatBase = 512
        for (i in 0 until 128) hdr.putInt(fatBase + i * 4, -1)
        hdr.putInt(fatBase + 0 * 4, -3) // FATSEC
        hdr.putInt(fatBase + 1 * 4, -2) // Dir END_OF_CHAIN
        sectorChain.forEach { (sec, nxt) -> hdr.putInt(fatBase + sec * 4, nxt) }

        // Sector 1 = Directory
        fun writeDirEntry(slot: Int, name: String, type: Int, startSec: Int, size: Int) {
            val base = 512 + secSize + slot * 128
            val nameUtf16 = (name + "\u0000").toByteArray(Charsets.UTF_16LE)
            System.arraycopy(nameUtf16, 0, fileBytes, base, nameUtf16.size.coerceAtMost(64))
            hdr.putShort(base + 64, nameUtf16.size.coerceAtMost(64).toShort())
            fileBytes[base + 66] = type.toByte()
            hdr.putInt(base + 116, startSec)
            hdr.putInt(base + 120, size)
        }
        writeDirEntry(0, "Root Entry", 5, -2, 0)
        streams.forEachIndexed { idx, (name, data) ->
            writeDirEntry(idx + 1, name, 2, streamStartSectors[idx], data.size)
            val dataOff = 512 + streamStartSectors[idx] * secSize
            System.arraycopy(data, 0, fileBytes, dataOff, data.size)
        }

        return fileBytes
    }
}
