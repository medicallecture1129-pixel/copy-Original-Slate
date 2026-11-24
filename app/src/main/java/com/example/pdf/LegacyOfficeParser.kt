package com.example.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import kotlin.math.min

enum class Ole2DocKind {
    NONE,
    PPT,
    DOC,
    XLS,
    UNKNOWN
}

data class LegacyPptTextBox(
    val text: String,
    val isTitle: Boolean = false,
    val isSubTitle: Boolean = false,
    val normLeft: Float? = null,
    val normTop: Float? = null,
    val normRight: Float? = null,
    val normBottom: Float? = null,
    val colorArgb: Int? = null,
    val fontSizePt: Float? = null
)

data class LegacyPptSlide(
    val index: Int,
    val bgColorArgb: Int = Color.WHITE,
    val titleColorArgb: Int = Color.parseColor("#0F172A"),
    val textColorArgb: Int = Color.parseColor("#1E293B"),
    val accentColorArgb: Int = Color.parseColor("#2563EB"),
    val textBoxes: List<LegacyPptTextBox> = emptyList(),
    val images: List<Bitmap> = emptyList()
)

sealed interface LegacyDocBlock {
    data object PageBreak : LegacyDocBlock
    data class Paragraph(val text: String, val isHeading: Boolean = false) : LegacyDocBlock
    data class Table(val rows: List<List<String>>) : LegacyDocBlock
}

/**
 * Pure-Kotlin structured parser for OLE2 binary MS Office documents (.doc / .ppt)
 * plus ByteArray-level magic/container detection so files without extensions are handled accurately.
 */
object LegacyOfficeParser {
    private val OLE2_MAGIC = byteArrayOf(
        0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(),
        0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte()
    )
    private const val END_OF_CHAIN = -2 // 0xFFFFFFFE
    private const val FREE_SECTOR = -1  // 0xFFFFFFFF

    fun isOle2Header(bytes: ByteArray): Boolean {
        if (bytes.size < 512) return false
        for (i in OLE2_MAGIC.indices) {
            if (bytes[i] != OLE2_MAGIC[i]) return false
        }
        return true
    }

    fun detectOle2Kind(bytes: ByteArray): Ole2DocKind {
        if (!isOle2Header(bytes)) return Ole2DocKind.NONE
        val ole = Ole2File.parse(bytes) ?: return Ole2DocKind.UNKNOWN
        val names = ole.streamNamesLower()
        return when {
            "powerpoint document" in names -> Ole2DocKind.PPT
            "worddocument" in names -> Ole2DocKind.DOC
            "workbook" in names || "book" in names -> Ole2DocKind.XLS
            else -> Ole2DocKind.UNKNOWN
        }
    }

    private class Ole2DirectoryEntry(
        val name: String,
        val type: Int, // 1=storage, 2=stream, 5=root
        val startSector: Int,
        val size: Long
    )

    private class Ole2File private constructor(
        private val bytes: ByteArray,
        private val sectorSize: Int,
        private val miniSectorSize: Int,
        private val miniCutoff: Int,
        private val fat: IntArray,
        private val miniFat: IntArray,
        private val miniStream: ByteArray,
        private val entries: List<Ole2DirectoryEntry>
    ) {
        fun streamNamesLower(): Set<String> =
            entries.filter { it.type == 2 }.map { it.name.lowercase() }.toSet()

        fun getStream(name: String): ByteArray? {
            val e = entries.firstOrNull { it.type == 2 && it.name.equals(name, ignoreCase = true) } ?: return null
            if (e.size <= 0L || e.startSector < 0) return ByteArray(0)
            val targetLen = e.size.coerceAtMost(64L * 1024L * 1024L).toInt()
            return if (e.size < miniCutoff && miniStream.isNotEmpty()) {
                readChain(miniStream, 0, miniSectorSize, miniFat, e.startSector, targetLen, isRootOffset = false)
            } else {
                readChain(bytes, 512, sectorSize, fat, e.startSector, targetLen, isRootOffset = true)
            }
        }

        companion object {
            fun parse(bytes: ByteArray): Ole2File? {
                if (!isOle2Header(bytes) || bytes.size < 512) return null
                val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                val sectorShift = buf.getShort(30).toInt() and 0xFFFF
                val miniSectorShift = buf.getShort(32).toInt() and 0xFFFF
                if (sectorShift !in 9..13 || miniSectorShift !in 5..8) return null
                val sectorSize = 1 shl sectorShift
                val miniSectorSize = 1 shl miniSectorShift

                val firstDirSector = buf.getInt(48)
                val miniCutoff = buf.getInt(56).takeIf { it > 0 } ?: 4096
                val firstMiniFatSector = buf.getInt(60)
                val numMiniFatSectors = buf.getInt(64).coerceIn(0, 4096)
                var difatSector = buf.getInt(68)
                val numDifatSectors = buf.getInt(72).coerceIn(0, 1024)

                fun sectorOffset(sec: Int): Int = 512 + sec * sectorSize

                // 1. Collect FAT sector indices from header + DIFAT chain
                val fatSectors = ArrayList<Int>(128)
                for (i in 0 until 109) {
                    val s = buf.getInt(76 + i * 4)
                    if (s >= 0) fatSectors.add(s)
                }
                val intsPerSector = sectorSize / 4
                val seenDifat = hashSetOf<Int>()
                var difatGuard = 0
                while (difatSector >= 0 && difatGuard < numDifatSectors + 2 && seenDifat.add(difatSector)) {
                    val off = sectorOffset(difatSector)
                    if (off < 512 || off + sectorSize > bytes.size) break
                    for (i in 0 until intsPerSector - 1) {
                        val s = buf.getInt(off + i * 4)
                        if (s >= 0) fatSectors.add(s)
                    }
                    difatSector = buf.getInt(off + (intsPerSector - 1) * 4)
                    difatGuard++
                }

                // 2. Build FAT array
                val fat = IntArray(fatSectors.size * intsPerSector) { END_OF_CHAIN }
                fatSectors.forEachIndexed { fIdx, sec ->
                    val off = sectorOffset(sec)
                    if (off >= 512 && off + sectorSize <= bytes.size) {
                        val base = fIdx * intsPerSector
                        for (i in 0 until intsPerSector) {
                            fat[base + i] = buf.getInt(off + i * 4)
                        }
                    }
                }

                // 3. Read directory stream
                val dirBytes = readChain(bytes, 512, sectorSize, fat, firstDirSector, 8 * 1024 * 1024, isRootOffset = true)
                if (dirBytes.size < 128) return null
                val dirBuf = ByteBuffer.wrap(dirBytes).order(ByteOrder.LITTLE_ENDIAN)
                val entries = ArrayList<Ole2DirectoryEntry>(dirBytes.size / 128)
                val count = dirBytes.size / 128
                for (i in 0 until count) {
                    val off = i * 128
                    val nameByteLen = (dirBuf.getShort(off + 64).toInt() and 0xFFFF).coerceIn(0, 64)
                    val charBytes = (nameByteLen - 2).coerceAtLeast(0)
                    val name = if (charBytes > 0) {
                        String(dirBytes, off, charBytes, Charsets.UTF_16LE)
                    } else ""
                    val type = dirBytes[off + 66].toInt() and 0xFF
                    val startSec = dirBuf.getInt(off + 116)
                    val sizeLow = dirBuf.getInt(off + 120).toLong() and 0xFFFFFFFFL
                    val sizeHigh = if (sectorSize >= 4096) dirBuf.getInt(off + 124).toLong() and 0xFFFFFFFFL else 0L
                    val size = (sizeHigh shl 32) or sizeLow
                    if (type != 0) {
                        entries.add(Ole2DirectoryEntry(name, type, startSec, size))
                    }
                }

                // 4. Read MiniFAT and Root MiniStream
                val miniFatBytes = if (firstMiniFatSector >= 0 && numMiniFatSectors > 0) {
                    readChain(bytes, 512, sectorSize, fat, firstMiniFatSector, numMiniFatSectors * sectorSize, isRootOffset = true)
                } else ByteArray(0)
                val miniFatCount = miniFatBytes.size / 4
                val miniFatBuf = ByteBuffer.wrap(miniFatBytes).order(ByteOrder.LITTLE_ENDIAN)
                val miniFat = IntArray(miniFatCount) { idx -> miniFatBuf.getInt(idx * 4) }

                val rootEntry = entries.firstOrNull { it.type == 5 }
                val miniStream = if (rootEntry != null && rootEntry.startSector >= 0 && rootEntry.size > 0L) {
                    readChain(bytes, 512, sectorSize, fat, rootEntry.startSector, rootEntry.size.coerceAtMost(32L * 1024L * 1024L).toInt(), isRootOffset = true)
                } else ByteArray(0)

                return Ole2File(bytes, sectorSize, miniSectorSize, miniCutoff, fat, miniFat, miniStream, entries)
            }

            private fun readChain(
                src: ByteArray,
                baseOffset: Int,
                secSize: Int,
                table: IntArray,
                startSector: Int,
                maxBytes: Int,
                isRootOffset: Boolean
            ): ByteArray {
                if (startSector < 0 || maxBytes <= 0) return ByteArray(0)
                val out = ByteArrayOutputStream(min(maxBytes, 65536))
                var cur = startSector
                val seen = hashSetOf<Int>()
                val maxHops = (src.size / secSize.coerceAtLeast(1)) + 8
                var hops = 0
                while (cur >= 0 && cur != END_OF_CHAIN && cur != FREE_SECTOR && hops < maxHops && out.size() < maxBytes && seen.add(cur)) {
                    val off = if (isRootOffset) baseOffset + cur * secSize else cur * secSize
                    if (off < 0 || off >= src.size) break
                    val avail = min(secSize, min(src.size - off, maxBytes - out.size()))
                    if (avail <= 0) break
                    out.write(src, off, avail)
                    cur = if (cur < table.size) table[cur] else END_OF_CHAIN
                    hops++
                }
                return out.toByteArray()
            }
        }
    }

    /**
     * Parses binary MS Word (.doc) using the FIB + Piece Table (Clx / PlcPcd) in WordDocument + Table stream,
     * preserving exact paragraph breaks, UTF-16LE Bangla / CP1252 runs, page breaks, and tables.
     */
    fun extractLegacyDocBlocks(bytes: ByteArray): List<LegacyDocBlock> {
        val ole = Ole2File.parse(bytes) ?: return emptyList()
        val wordStream = ole.getStream("WordDocument") ?: return emptyList()
        if (wordStream.size < 0x200) return emptyList()
        val fib = ByteBuffer.wrap(wordStream).order(ByteOrder.LITTLE_ENDIAN)
        val flags = fib.getShort(0x0A).toInt() and 0xFFFF
        val fEncrypted = (flags and 0x0100) != 0
        if (fEncrypted) return emptyList()

        val tableName = if ((flags and 0x0200) != 0) "1Table" else "0Table"
        val tableStream = ole.getStream(tableName)
        val ccpText = fib.getInt(0x4C).coerceAtLeast(0)
        val cp1252 = runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)

        val fullText = StringBuilder()
        var parsedViaPieceTable = false

        // Standard Word 97-2003 FIB: fcClx at 0x01A2, lcbClx at 0x01A6
        if (tableStream != null && wordStream.size > 0x01AA) {
            val fcClx = fib.getInt(0x01A2)
            val lcbClx = fib.getInt(0x01A6)
            if (fcClx >= 0 && lcbClx > 5 && fcClx + lcbClx <= tableStream.size) {
                var pos = fcClx
                val endPos = fcClx + lcbClx
                // Skip any Prc records (clxt == 0x01)
                while (pos + 3 <= endPos && tableStream[pos] == 0x01.toByte()) {
                    val cbGrpprl = ((tableStream[pos + 1].toInt() and 0xFF) or
                        ((tableStream[pos + 2].toInt() and 0xFF) shl 8))
                    pos += 3 + cbGrpprl
                }
                if (pos + 5 <= endPos && tableStream[pos] == 0x02.toByte()) {
                    val tb = ByteBuffer.wrap(tableStream).order(ByteOrder.LITTLE_ENDIAN)
                    val lcbPcdt = tb.getInt(pos + 1)
                    val plcStart = pos + 5
                    if (lcbPcdt >= 12 && plcStart + lcbPcdt <= endPos) {
                        val pieceCount = (lcbPcdt - 4) / 12
                        if (pieceCount in 1..65536) {
                            val cps = IntArray(pieceCount + 1) { i -> tb.getInt(plcStart + i * 4) }
                            val pcdBase = plcStart + (pieceCount + 1) * 4
                            for (i in 0 until pieceCount) {
                                val charCount = (cps[i + 1] - cps[i]).coerceAtLeast(0)
                                if (charCount == 0) continue
                                val rawFc = tb.getInt(pcdBase + i * 8 + 2)
                                val isCompressed = (rawFc and 0x40000000) != 0
                                val fcOffset = rawFc and 0x3FFFFFFF
                                if (isCompressed) {
                                    val byteOff = fcOffset / 2
                                    if (byteOff in 0 until wordStream.size) {
                                        val len = min(charCount, wordStream.size - byteOff)
                                        fullText.append(String(wordStream, byteOff, len, cp1252))
                                    }
                                } else {
                                    val byteLen = charCount * 2
                                    if (fcOffset in 0 until wordStream.size) {
                                        val len = min(byteLen, wordStream.size - fcOffset)
                                        fullText.append(String(wordStream, fcOffset, len - (len % 2), Charsets.UTF_16LE))
                                    }
                                }
                            }
                            parsedViaPieceTable = fullText.isNotEmpty()
                        }
                    }
                }
            }
        }

        // Fallback for older Word 6/95 FIB without Clx
        if (!parsedViaPieceTable) {
            val fcMin = fib.getInt(0x18).coerceIn(0, wordStream.size)
            val fcMac = fib.getInt(0x1C).coerceIn(fcMin, wordStream.size)
            if (fcMac > fcMin) {
                val slice = String(wordStream, fcMin, fcMac - fcMin, cp1252)
                fullText.append(slice)
            }
        }

        val mainText = if (ccpText in 1..fullText.length) {
            fullText.substring(0, ccpText)
        } else {
            fullText.toString()
        }
        return parseWordCharacterStreamToBlocks(mainText)
    }

    private fun parseWordCharacterStreamToBlocks(raw: String): List<LegacyDocBlock> {
        val cleaned = StringBuilder(raw.length)
        var fieldDepth = 0
        var skipFieldResult = false
        for (ch in raw) {
            when (ch.code) {
                0x13 -> { // field begin
                    fieldDepth++
                    skipFieldResult = true
                }
                0x14 -> { // field separator -> visible text starts here
                    if (fieldDepth > 0) skipFieldResult = false
                }
                0x15 -> { // field end
                    if (fieldDepth > 0) fieldDepth--
                    if (fieldDepth == 0) skipFieldResult = false
                }
                0x01, 0x02, 0x03, 0x04, 0x05, 0x08 -> Unit // inline picture/footnote markers
                else -> if (!skipFieldResult) cleaned.append(ch)
            }
        }

        val blocks = mutableListOf<LegacyDocBlock>()
        val pendingTableRows = mutableListOf<List<String>>()
        val currentRowCells = mutableListOf<String>()
        val paraBuf = StringBuilder()

        fun flushTable() {
            if (currentRowCells.isNotEmpty()) {
                pendingTableRows.add(currentRowCells.toList())
                currentRowCells.clear()
            }
            if (pendingTableRows.isNotEmpty()) {
                blocks.add(LegacyDocBlock.Table(pendingTableRows.toList()))
                pendingTableRows.clear()
            }
        }

        for (ch in cleaned) {
            when (ch.code) {
                0x0C -> { // page break
                    val p = paraBuf.toString().trim()
                    paraBuf.setLength(0)
                    flushTable()
                    if (p.isNotEmpty()) blocks.add(LegacyDocBlock.Paragraph(p))
                    blocks.add(LegacyDocBlock.PageBreak)
                }
                0x07 -> { // cell or end-of-row marker
                    val cellText = paraBuf.toString().replace('\u000B', '\n').trim()
                    paraBuf.setLength(0)
                    if (cellText.isEmpty() && currentRowCells.isNotEmpty()) {
                        // Second \u0007 immediately after a cell closes the row!
                        pendingTableRows.add(currentRowCells.toList())
                        currentRowCells.clear()
                    } else {
                        currentRowCells.add(cellText)
                    }
                }
                0x0D, 0x0A -> {
                    val p = paraBuf.toString().replace('\u000B', '\n').trim()
                    paraBuf.setLength(0)
                    flushTable()
                    if (p.isNotEmpty()) {
                        val looksLikeHeading = p.length <= 72 && !p.endsWith(".") && p.count { it == '\n' } == 0 &&
                            (p == p.uppercase() || p.split(' ').size <= 7)
                        blocks.add(LegacyDocBlock.Paragraph(p, isHeading = looksLikeHeading && blocks.size % 4 == 0))
                    }
                }
                0x0B -> paraBuf.append('\n')
                0x09 -> paraBuf.append("    ")
                else -> if (ch.code >= 0x20) paraBuf.append(ch)
            }
        }
        val tail = paraBuf.toString().trim()
        flushTable()
        if (tail.isNotEmpty()) blocks.add(LegacyDocBlock.Paragraph(tail))
        return blocks
    }

    /**
     * Parses binary MS PowerPoint (.ppt) record containers from "PowerPoint Document" & "Pictures",
     * separating actual Slides (RT_Slide 1006) cleanly from Notes/Masters and mapping Escher anchors + ColorScheme.
     */
    fun extractLegacyPptSlides(bytes: ByteArray): List<LegacyPptSlide> {
        val ole = Ole2File.parse(bytes) ?: return emptyList()
        val pptDoc = ole.getStream("PowerPoint Document") ?: return emptyList()
        if (pptDoc.size < 16) return emptyList()
        val picturesStream = ole.getStream("Pictures")
        val blips = if (picturesStream != null && picturesStream.size > 25) {
            extractPptPicturesBlips(picturesStream)
        } else emptyList()

        val buf = ByteBuffer.wrap(pptDoc).order(ByteOrder.LITTLE_ENDIAN)
        val slides = mutableListOf<LegacyPptSlide>()
        val cp1252 = runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)

        // Master coordinate space in binary PPT is 576 DPI: standard 10"x7.5" = 5760x4320
        var slideCoordW = 5760f
        var slideCoordH = 4320f

        fun parseTextAtomList(
            startOff: Int,
            endOff: Int,
            boxes: MutableList<LegacyPptTextBox>,
            normRect: FloatArray?,
            defaultTextColor: Int,
            titleColor: Int
        ) {
            var pos = startOff
            var curTextType = -1
            var pendingText: String? = null
            var pendingColor: Int? = null
            var pendingSizePt: Float? = null

            fun flushBox() {
                val txt = pendingText?.replace('\r', '\n')?.trim()
                if (!txt.isNullOrBlank()) {
                    val isTitle = curTextType == 0 || curTextType == 6
                    val isSub = curTextType == 1 || curTextType == 5
                    boxes.add(
                        LegacyPptTextBox(
                            text = txt,
                            isTitle = isTitle,
                            isSubTitle = isSub,
                            normLeft = normRect?.get(0),
                            normTop = normRect?.get(1),
                            normRight = normRect?.get(2),
                            normBottom = normRect?.get(3),
                            colorArgb = pendingColor ?: if (isTitle) titleColor else defaultTextColor,
                            fontSizePt = pendingSizePt
                        )
                    )
                }
                pendingText = null
                pendingColor = null
                pendingSizePt = null
            }

            while (pos + 8 <= endOff) {
                val verInst = buf.getShort(pos).toInt() and 0xFFFF
                val recType = buf.getShort(pos + 2).toInt() and 0xFFFF
                val recLen = buf.getInt(pos + 4)
                val bodyStart = pos + 8
                if (recLen < 0 || bodyStart + recLen > endOff) break
                val isContainer = (verInst and 0x0F) == 0x0F
                if (isContainer) {
                    parseTextAtomList(bodyStart, bodyStart + recLen, boxes, normRect, defaultTextColor, titleColor)
                } else {
                    when (recType) {
                        3999 -> { // TextHeaderAtom
                            flushBox()
                            if (recLen >= 4) curTextType = buf.getInt(bodyStart)
                        }
                        4000 -> { // TextCharsAtom (UTF-16LE)
                            flushBox()
                            val evenLen = recLen - (recLen % 2)
                            if (evenLen > 0) pendingText = String(pptDoc, bodyStart, evenLen, Charsets.UTF_16LE)
                        }
                        4008 -> { // TextBytesAtom (CP1252)
                            flushBox()
                            if (recLen > 0) pendingText = String(pptDoc, bodyStart, recLen, cp1252)
                        }
                    }
                }
                pos = bodyStart + recLen
            }
            flushBox()
        }

        fun walkSpContainer(
            startOff: Int,
            endOff: Int,
            boxes: MutableList<LegacyPptTextBox>,
            imgs: MutableList<Bitmap>,
            defaultTextColor: Int,
            titleColor: Int
        ) {
            // Find ClientAnchor (0xF010) in this SpContainer first
            var pos = startOff
            var normRect: FloatArray? = null
            while (pos + 8 <= endOff) {
                val recType = buf.getShort(pos + 2).toInt() and 0xFFFF
                val recLen = buf.getInt(pos + 4)
                val bodyStart = pos + 8
                if (recLen < 0 || bodyStart + recLen > endOff) break
                if (recType == 0xF010 && recLen >= 8) {
                    val top = buf.getShort(bodyStart).toInt()
                    val left = buf.getShort(bodyStart + 2).toInt()
                    val right = buf.getShort(bodyStart + 4).toInt()
                    val bottom = buf.getShort(bodyStart + 6).toInt()
                    if (right > left && bottom > top) {
                        normRect = floatArrayOf(
                            (left / slideCoordW).coerceIn(0f, 0.98f),
                            (top / slideCoordH).coerceIn(0f, 0.98f),
                            (right / slideCoordW).coerceIn(0.02f, 1f),
                            (bottom / slideCoordH).coerceIn(0.02f, 1f)
                        )
                    }
                } else if (recType == 0xF00B && recLen >= 6) {
                    // Opt record -> look for property 260 (pib, 1-based blip index)
                    val propCount = (buf.getShort(pos).toInt() and 0xFFFF) ushr 4
                    var pOff = bodyStart
                    for (pi in 0 until propCount) {
                        if (pOff + 6 > bodyStart + recLen) break
                        val pid = buf.getShort(pOff).toInt() and 0x3FFF
                        val pVal = buf.getInt(pOff + 2)
                        if (pid == 260 && pVal in 1..blips.size) {
                            decodeBitmapSampled(blips[pVal - 1], 1400)?.let { imgs.add(it) }
                        }
                        pOff += 6
                    }
                } else if (recType == 0xF00D) {
                    parseTextAtomList(bodyStart, bodyStart + recLen, boxes, normRect, defaultTextColor, titleColor)
                }
                pos = bodyStart + recLen
            }
        }

        fun walkSlideContainer(startOff: Int, endOff: Int, outBoxes: MutableList<LegacyPptTextBox>, outImgs: MutableList<Bitmap>, palette: IntArray) {
            var pos = startOff
            val bgCol = palette[0]
            val textCol = palette[1]
            val titleCol = palette[3]
            while (pos + 8 <= endOff) {
                val verInst = buf.getShort(pos).toInt() and 0xFFFF
                val recType = buf.getShort(pos + 2).toInt() and 0xFFFF
                val recLen = buf.getInt(pos + 4)
                val bodyStart = pos + 8
                if (recLen < 0 || bodyStart + recLen > endOff) break
                val isContainer = (verInst and 0x0F) == 0x0F
                if (recType == 0xF004) {
                    walkSpContainer(bodyStart, bodyStart + recLen, outBoxes, outImgs, textCol, titleCol)
                } else if (recType == 2032 && recLen >= 32) {
                    // ColorSchemeAtom: 8 x 4-byte RGBX entries
                    for (ci in 0 until 8) {
                        val r = pptDoc[bodyStart + ci * 4].toInt() and 0xFF
                        val g = pptDoc[bodyStart + ci * 4 + 1].toInt() and 0xFF
                        val b = pptDoc[bodyStart + ci * 4 + 2].toInt() and 0xFF
                        palette[ci] = Color.rgb(r, g, b)
                    }
                } else if (isContainer && recType != 1008 && recType != 1016) {
                    walkSlideContainer(bodyStart, bodyStart + recLen, outBoxes, outImgs, palette)
                } else if (recType == 4000 || recType == 4008) {
                    parseTextAtomList(pos, bodyStart + recLen, outBoxes, null, textCol, titleCol)
                }
                pos = bodyStart + recLen
            }
            if (bgCol != palette[0] && outBoxes.isNotEmpty()) Unit
        }

        // First scan top-level records for DocumentAtom slideSize (type 1001) and Slide containers (type 1006)
        fun scanRoot(startOff: Int, endOff: Int) {
            var pos = startOff
            while (pos + 8 <= endOff) {
                val verInst = buf.getShort(pos).toInt() and 0xFFFF
                val recType = buf.getShort(pos + 2).toInt() and 0xFFFF
                val recLen = buf.getInt(pos + 4)
                val bodyStart = pos + 8
                if (recLen < 0 || bodyStart + recLen > endOff) break
                val isContainer = (verInst and 0x0F) == 0x0F
                when {
                    recType == 1001 && recLen >= 8 -> {
                        val w = buf.getInt(bodyStart).toFloat()
                        val h = buf.getInt(bodyStart + 4).toFloat()
                        if (w in 1000f..20000f && h in 1000f..20000f) {
                            slideCoordW = w
                            slideCoordH = h
                        }
                    }
                    recType == 1006 && isContainer -> { // RT_Slide
                        val palette = intArrayOf(
                            Color.WHITE,
                            Color.parseColor("#1E293B"),
                            Color.parseColor("#64748B"),
                            Color.parseColor("#0F172A"),
                            Color.parseColor("#E2E8F0"),
                            Color.parseColor("#2563EB"),
                            Color.parseColor("#DC2626"),
                            Color.parseColor("#0D9488")
                        )
                        val boxes = mutableListOf<LegacyPptTextBox>()
                        val imgs = mutableListOf<Bitmap>()
                        walkSlideContainer(bodyStart, bodyStart + recLen, boxes, imgs, palette)
                        if (boxes.isNotEmpty() || imgs.isNotEmpty()) {
                            slides.add(
                                LegacyPptSlide(
                                    index = slides.size,
                                    bgColorArgb = palette[0],
                                    titleColorArgb = palette[3],
                                    textColorArgb = palette[1],
                                    accentColorArgb = palette[5],
                                    textBoxes = boxes,
                                    images = imgs
                                )
                            )
                        }
                    }
                    isContainer && recType != 1008 && recType != 1016 && recType != 4041 -> {
                        scanRoot(bodyStart, bodyStart + recLen)
                    }
                }
                pos = bodyStart + recLen
            }
        }
        scanRoot(0, pptDoc.size)
        return slides
    }

    private fun extractPptPicturesBlips(picStream: ByteArray): List<ByteArray> {
        val out = mutableListOf<ByteArray>()
        val buf = ByteBuffer.wrap(picStream).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 0
        while (pos + 8 <= picStream.size) {
            val verInst = buf.getShort(pos).toInt() and 0xFFFF
            val recType = buf.getShort(pos + 2).toInt() and 0xFFFF
            val recLen = buf.getInt(pos + 4)
            val bodyStart = pos + 8
            if (recLen <= 0 || bodyStart + recLen > picStream.size) break
            // JPEG (0xF01D), PNG (0xF01E), DIB (0xF01F)
            if (recType == 0xF01D || recType == 0xF01E) {
                val inst = verInst ushr 4
                val skipUid = if (inst == 0x46B || inst == 0x6E1 || inst == 0x6E3 || inst == 0x6E5) 33 else 17
                if (recLen > skipUid) {
                    out.add(picStream.copyOfRange(bodyStart + skipUid, bodyStart + recLen))
                }
            } else {
                out.add(ByteArray(0)) // keep blip index aligned
            }
            pos = bodyStart + recLen
        }
        return out
    }

    private fun decodeBitmapSampled(bytes: ByteArray, maxDim: Int): Bitmap? {
        if (bytes.isEmpty()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            var sample = 1
            val side = maxOf(opts.outWidth, opts.outHeight)
            while (side / sample > maxDim && sample < 16) sample *= 2
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }
}
