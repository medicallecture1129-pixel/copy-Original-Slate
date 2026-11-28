package com.example

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CrashRecoveryBundle
import com.example.data.local.SerializedUndoEntry
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.FolderEntity
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.EnglishStrings
import com.example.data.preferences.AppSettings
import com.example.data.preferences.ExtraStoreSlateThemes
import com.example.data.preferences.PaletteTarget
import com.example.data.preferences.PresetSlateThemes
import com.example.data.preferences.SaveMode
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateCustomThemeBundle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.localizedLabel
import com.example.data.preferences.localizedSubtitle
import com.example.model.AnnotationType
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.model.PageLayoutConfig
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PageTemplate
import com.example.model.StrokePoint
import com.example.overlay.OverlayDrawService
import com.example.pdf.BackupAndReminderManager
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.SaveResult
import com.example.sync.SlatePackageManager
import com.example.ui.components.computeRotationSnap
import com.example.ui.components.normalizeAngle360
import com.example.ui.theme.buildDynamicColorScheme
import com.example.ui.theme.resolveSlateTheme
import kotlinx.coroutines.flow.first
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotePdfSpecTest {

    @Test
    fun `7-step save verifies sha256 keeps max 3 backups and preserves text layer in editable and flatten modes`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        PDFBoxResourceLoader.init(app)

        val workPdf = File(app.cacheDir, "spec_save_${UUID.randomUUID()}.pdf")
        val backupsDir = File(app.cacheDir, "spec_backups_${UUID.randomUUID()}").apply { mkdirs() }
        val docName = "Lecture Notes.pdf"
        val safeName = docName.replace(Regex("[^a-zA-Z0-9._-]"), "_")

        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            PDPageContentStream(doc, page).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA, 14f)
                cs.newLineAtOffset(50f, 740f)
                cs.showText("Vector Text Integrity Check Phrase")
                cs.endText()
            }
            doc.save(workPdf)
        }

        val sampleAnn = listOf(
            PageAnnotation(
                id = "ink-1",
                pageIndex = 0,
                type = AnnotationType.INK_STROKE,
                colorArgb = 0xFF2563EB.toInt(),
                points = listOf(StrokePoint(0.1f, 0.2f), StrokePoint(0.5f, 0.3f))
            )
        )

        // Run 4 sequential EDITABLE saves so rolling backups exceed 3 and get pruned cleanly
        repeat(4) { attempt ->
            val res = PdfDocumentEngine.saveAnnotatedPdfSafely(
                context = app,
                sourceFile = workPdf,
                annotations = sampleAnn,
                saveMode = SaveMode.EDITABLE,
                originUriString = null,
                keepBackup = true,
                backupsDir = backupsDir,
                docName = docName
            )
            assertTrue("Attempt $attempt should succeed", res is SaveResult.Success)
            val ok = res as SaveResult.Success
            assertEquals(PdfDocumentEngine.sha256Hex(workPdf), ok.savedHash)
            assertTrue(ok.textLayerIntact)
            Thread.sleep(10)
        }

        val retainedBackups = backupsDir.listFiles { f ->
            f.isFile && f.name.startsWith("backup_") && f.name.endsWith("_$safeName")
        }?.toList().orEmpty()
        assertEquals("Max 3 backups must be kept", 3, retainedBackups.size)

        // Now save once in FLATTEN mode and confirm the original vector text layer stays selectable
        val flattenRes = PdfDocumentEngine.saveAnnotatedPdfSafely(
            context = app,
            sourceFile = workPdf,
            annotations = sampleAnn,
            saveMode = SaveMode.FLATTEN,
            originUriString = null,
            keepBackup = true,
            backupsDir = backupsDir,
            docName = docName
        )
        assertTrue(flattenRes is SaveResult.Success)
        val okFlatten = flattenRes as SaveResult.Success
        assertEquals(PdfDocumentEngine.sha256Hex(workPdf), okFlatten.savedHash)
        assertTrue(okFlatten.textLayerIntact)

        PDDocument.load(workPdf).use { doc ->
            val text = PDFTextStripper().getText(doc)
            assertTrue(text.contains("Vector Text Integrity Check Phrase"))
        }

        val afterFlattenBackups = backupsDir.listFiles { f ->
            f.isFile && f.name.startsWith("backup_") && f.name.endsWith("_$safeName")
        }?.toList().orEmpty()
        assertEquals(3, afterFlattenBackups.size)
    }

    @Test
    fun `collision naming and conflict naming follow spec format`() {
        val existing = setOf("Hello.pdf", "hello (1).pdf")
        assertEquals("Unique.pdf", PdfDocumentEngine.resolveNonCollidingName("Unique.pdf", existing))
        assertEquals("Hello (2).pdf", PdfDocumentEngine.resolveNonCollidingName("Hello.pdf", existing))

        val ts = 1_760_000_000_000L
        val expectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts))
        val conflict = PdfDocumentEngine.buildConflictName("Hello.pdf", "Pixel 9", ts)
        assertEquals("Hello (কনফ্লিষ্ট – Pixel 9 – $expectedDate).pdf", conflict)
    }

    @Test
    fun `crash recovery bundle serializes annotations undo and redo stacks cleanly`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val ann1 = PageAnnotation(
            id = "a1",
            pageIndex = 0,
            type = AnnotationType.INK_STROKE,
            colorArgb = 0xFF111827.toInt(),
            points = listOf(StrokePoint(0.1f, 0.1f), StrokePoint(0.4f, 0.4f))
        )
        val bundle = CrashRecoveryBundle(
            version = 2,
            annotations = listOf(ann1),
            pageBackgrounds = mapOf(0 to PageBackgroundSpec(PageBackgroundKind.GRID, 0xFFFFFFFF.toInt())),
            undoStack = listOf(
                SerializedUndoEntry(kind = "ANNOTATION", annotations = emptyList(), actionPageIndex = 0),
                SerializedUndoEntry(
                    kind = "PAGE_OP",
                    annotations = emptyList(),
                    pageCount = 2,
                    actionPageIndex = 1,
                    backupPdfPath = "/tmp/undo_1.pdf"
                )
            ),
            redoStack = listOf(
                SerializedUndoEntry(kind = "ANNOTATION", annotations = listOf(ann1), actionPageIndex = 0)
            ),
            savedAt = 123456789L
        )

        val encoded = json.encodeToString(bundle)
        val decoded = json.decodeFromString<CrashRecoveryBundle>(encoded)
        assertEquals(bundle.annotations, decoded.annotations)
        assertEquals(bundle.pageBackgrounds, decoded.pageBackgrounds)
        assertEquals(2, decoded.undoStack.size)
        assertEquals("PAGE_OP", decoded.undoStack[1].kind)
        assertEquals("/tmp/undo_1.pdf", decoded.undoStack[1].backupPdfPath)
        assertEquals(1, decoded.redoStack.size)
    }

    @Test
    fun `slate container uses proprietary SLATEV1 header and round-trips editable annotations and media`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        PDFBoxResourceLoader.init(app)

        val srcPdf = File(app.cacheDir, "slate_src_${UUID.randomUUID()}.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle.A4))
            doc.save(srcPdf)
        }
        val mediaFile = File(app.cacheDir, "sample_media_${UUID.randomUUID()}.png")
        mediaFile.writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))

        val anns = listOf(
            PageAnnotation(
                id = "ink-share-1",
                pageIndex = 0,
                type = AnnotationType.INK_STROKE,
                colorArgb = 0xFF2563EB.toInt(),
                points = listOf(StrokePoint(0.2f, 0.2f), StrokePoint(0.7f, 0.6f))
            ),
            PageAnnotation(
                id = "img-share-2",
                pageIndex = 0,
                type = AnnotationType.IMAGE,
                colorArgb = 0xFF000000.toInt(),
                left = 0.1f,
                top = 0.1f,
                right = 0.5f,
                bottom = 0.5f,
                mediaPath = mediaFile.absolutePath
            )
        )
        val layout = PageLayoutConfig(
            pageSize = PageSizeOption.A4,
            orientation = PageOrientation.LANDSCAPE,
            template = PageTemplate.GRID,
            pageColorArgb = 0xFFFAF6EB.toInt()
        )
        val bgs = mapOf(0 to PageBackgroundSpec(PageBackgroundKind.SOLID_COLOR, 0xFFFAF6EB.toInt()))

        val slateFile = File(app.cacheDir, SlatePackageManager.toSlateFileName("Physics Lecture.pdf"))
        assertEquals("Physics Lecture.slate", slateFile.name)
        assertEquals("Physics Lecture.pdf", SlatePackageManager.toDisplayPdfName(slateFile.name))

        val exported = SlatePackageManager.exportSlatePackage(
            context = app,
            sourcePdfFile = srcPdf,
            docName = "Physics Lecture.pdf",
            annotations = anns,
            pageBackgrounds = bgs,
            pageLayout = layout,
            outSlateFile = slateFile
        )
        assertTrue(exported)
        assertTrue(SlatePackageManager.hasSlateMagicHeader(slateFile))

        // Generic viewers must not recognize the container as raw %PDF or PK\x03\x04 ZIP at byte 0
        val head = FileInputStream(slateFile).use { ByteArray(8).also { b -> it.read(b) } }
        assertFalse(head.copyOfRange(0, 4).contentEquals("%PDF".toByteArray()))
        assertTrue(head.contentEquals(SlatePackageManager.SLATE_MAGIC))

        val destPdf = File(app.cacheDir, "slate_recv_${UUID.randomUUID()}.pdf")
        val recvMediaDir = File(app.cacheDir, "recv_media_${UUID.randomUUID()}")
        val recvAudioDir = File(app.cacheDir, "recv_audio_${UUID.randomUUID()}")
        val imported = SlatePackageManager.importSlatePackageFromFile(
            slateFile = slateFile,
            destPdfFile = destPdf,
            mediaDir = recvMediaDir,
            audioDir = recvAudioDir
        )
        assertNotNull(imported)
        assertEquals("Physics Lecture.pdf", imported!!.displayName)
        assertEquals(2, imported.annotations.size)
        assertEquals(layout, imported.pageLayout)
        assertEquals(bgs, imported.pageBackgrounds)
        val restoredMediaPath = imported.annotations.first { it.id == "img-share-2" }.mediaPath
        assertNotNull(restoredMediaPath)
        assertTrue(File(restoredMediaPath!!).exists())
        assertTrue(destPdf.exists() && PdfDocumentEngine.getPageCount(destPdf) == 1)
    }

    @Test
    fun `rotation snap locks onto 0 90 180 270 quadrant axes and preserves free angles outside threshold`() {
        assertEquals(0f, normalizeAngle360(360f), 0.001f)
        assertEquals(270f, normalizeAngle360(-90f), 0.001f)

        val snap90 = computeRotationSnap(baseStartDeg = 0f, rawDeltaDeg = 86.5f)
        assertEquals(90f, snap90.snappedAxisDeg)
        assertEquals(90f, snap90.displayAngleDeg, 0.001f)
        assertEquals(90f, snap90.effectiveDeltaDeg, 0.001f)

        val snap180 = computeRotationSnap(baseStartDeg = 45f, rawDeltaDeg = 138f)
        assertEquals(180f, snap180.snappedAxisDeg)
        assertEquals(180f, snap180.displayAngleDeg, 0.001f)
        assertEquals(135f, snap180.effectiveDeltaDeg, 0.001f)

        val snap270 = computeRotationSnap(baseStartDeg = 0f, rawDeltaDeg = -87f)
        assertEquals(270f, snap270.snappedAxisDeg)
        assertEquals(270f, snap270.displayAngleDeg, 0.001f)
        assertEquals(-90f, snap270.effectiveDeltaDeg, 0.001f)

        val snap0Wrap = computeRotationSnap(baseStartDeg = 350f, rawDeltaDeg = 13f)
        assertEquals(0f, snap0Wrap.snappedAxisDeg)
        assertEquals(0f, snap0Wrap.displayAngleDeg, 0.001f)
        assertEquals(10f, snap0Wrap.effectiveDeltaDeg, 0.001f)

        val free45 = computeRotationSnap(baseStartDeg = 0f, rawDeltaDeg = 45f)
        assertEquals(null, free45.snappedAxisDeg)
        assertEquals(45f, free45.displayAngleDeg, 0.001f)
        assertEquals(45f, free45.effectiveDeltaDeg, 0.001f)
    }

    @Test
    fun `14 slate preset themes have unique ids distinct light dark modes and build dynamic color schemes`() {
        assertEquals(8, PresetSlateThemes.size)
        assertEquals(6, ExtraStoreSlateThemes.size)
        val all = SettingsRepository.resolveAllSlateThemes()
        assertEquals(14, all.size)
        assertEquals(14, all.map { it.id }.distinct().size)

        // Unknown / legacy palette ID safely falls back to first preset ("sage")
        val fallback = SettingsRepository.resolveActiveSlateTheme(AppSettings(selectedPaletteId = "legacy_deleted_theme"))
        assertEquals(PresetSlateThemes.first().id, fallback.id)

        all.forEach { preset ->
            val light = resolveSlateTheme(preset, isDark = false, highContrast = false)
            val dark = resolveSlateTheme(preset, isDark = true, highContrast = false)
            assertFalse("${preset.id} light vs dark bg must be distinct", light.bgBase == dark.bgBase)
            assertFalse("${preset.id} light vs dark text must be distinct", light.text == dark.text)

            val lightScheme = buildDynamicColorScheme(preset, isDark = false, highContrast = false)
            val darkScheme = buildDynamicColorScheme(preset, isDark = true, highContrast = false)
            assertEquals(Color(preset.light.accent), lightScheme.primary)
            assertEquals(Color(preset.light.text), lightScheme.onBackground)
            assertEquals(Color(preset.dark.accent), darkScheme.primary)
            assertEquals(Color(preset.dark.text), darkScheme.onBackground)
        }
    }

    @Test
    fun `customizable pen and highlighter quick palettes support add delete and reset`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = SettingsRepository(app)

        repo.resetToolQuickPalette(PaletteTarget.PEN)
        repo.resetToolQuickPalette(PaletteTarget.HIGHLIGHTER)

        val initial = repo.settingsFlow.first()
        val defPen = SettingsRepository.resolvePenQuickPalette(initial)
        assertEquals(SettingsRepository.DefaultPenQuickPalette, defPen)

        val customColor = 0xFF0EA5E9.toInt()
        repo.addToolCustomColor(PaletteTarget.PEN, customColor)
        val afterAdd = SettingsRepository.resolvePenQuickPalette(repo.settingsFlow.first())
        assertTrue(afterAdd.contains(customColor))
        assertEquals(customColor, afterAdd.first())

        val toRemove = defPen.first()
        repo.removeToolCustomColor(PaletteTarget.PEN, toRemove)
        val afterRemove = SettingsRepository.resolvePenQuickPalette(repo.settingsFlow.first())
        assertFalse(afterRemove.contains(toRemove))
        assertTrue(afterRemove.contains(customColor))

        repo.resetToolQuickPalette(PaletteTarget.PEN)
        val afterReset = SettingsRepository.resolvePenQuickPalette(repo.settingsFlow.first())
        assertEquals(SettingsRepository.DefaultPenQuickPalette, afterReset)
    }

    @Test
    fun `overlay geometric area eraser splits strokes cleanly and eliminates residual boundary specks`() {
        val longLine = OverlayDrawService.OverlayPolyline(
            points = mutableListOf(0f to 100f, 200f to 100f),
            color = 0xFF1D4ED8.toInt(),
            width = 6f
        )
        // Tiny segment ending just outside circle boundary (length ~2px < 6px threshold)
        val tinyEdgeStub = OverlayDrawService.OverlayPolyline(
            points = mutableListOf(77f to 100f, 120f to 100f),
            color = 0xFF1D4ED8.toInt(),
            width = 4f
        )
        val result = OverlayDrawService.eraseCircleFromPolylines(
            strokes = listOf(longLine, tinyEdgeStub),
            cx = 100f,
            cy = 100f,
            radiusPx = 20f
        )
        // longLine splits into [0..~77.9] and [~122.1..200], while tinyEdgeStub leaves < 6px and must be dropped!
        assertEquals(2, result.size)
        assertTrue(result[0].points.last().first < 85f)
        assertTrue(result[1].points.first().first > 115f)
    }

    @Test
    fun `full zip backup exports and restores room database documents and annotations`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<NotePdfApp>()
        val repo = app.repository
        val pdfFile = File(repo.documentsDir, "backup_test_${UUID.randomUUID()}.pdf")
        PDDocument().use { doc ->
            doc.addPage(PDPage(PDRectangle.A4))
            doc.save(pdfFile)
        }
        val docId = "doc_backup_${UUID.randomUUID()}"
        val entity = DocumentEntity(
            id = docId,
            name = "Backup Lecture.pdf",
            folderId = null,
            filePath = pdfFile.absolutePath,
            pageCount = 1,
            sizeBytes = pdfFile.length(),
            createdAt = 1000L,
            updatedAt = 2000L
        )
        repo.insertDocument(entity)
        repo.savePageAnnotations(
            docId,
            listOf(
                PageAnnotation(
                    id = "ann_b1",
                    pageIndex = 0,
                    type = AnnotationType.INK_STROKE,
                    colorArgb = 0xFF1D4ED8.toInt(),
                    points = listOf(StrokePoint(0.1f, 0.2f), StrokePoint(0.5f, 0.6f))
                )
            )
        )

        val zipFile = File(app.cacheDir, "slate_backup_${UUID.randomUUID()}.zip")
        val exported = BackupAndReminderManager.exportFullBackupZip(app, Uri.fromFile(zipFile))
        assertTrue("ZIP backup export must succeed", exported)
        assertTrue(zipFile.exists() && zipFile.length() > 100L)

        // Clear live Room tables and delete PDF file to simulate fresh device / wiped state
        app.database.annotationDao().deleteAllForDocument(docId)
        app.database.documentDao().hardDelete(docId)
        pdfFile.delete()
        assertFalse(pdfFile.exists())
        assertTrue(repo.getPageAnnotations(docId).isEmpty())

        val imported = BackupAndReminderManager.importBackupZip(app, Uri.fromFile(zipFile))
        assertTrue("ZIP backup import must succeed", imported)

        assertTrue("Restored PDF file must exist", pdfFile.exists())
        val restoredDoc = repo.getDocumentById(docId)
        assertNotNull("Document must be restored in live Room DB", restoredDoc)
        assertEquals("Backup Lecture.pdf", restoredDoc!!.name)
        val restoredAnns = repo.getPageAnnotations(docId)
        assertEquals(1, restoredAnns.size)
        assertEquals("ann_b1", restoredAnns.first().id)
    }

    @Test
    fun `equal-width multi-image PDF page calculation keeps identical width for portrait and landscape images`() {
        val portraitSize = PdfDocumentEngine.computeEqualWidthPageSize(1080, 1920)
        val landscapeSize = PdfDocumentEngine.computeEqualWidthPageSize(1920, 1080)
        val squareSize = PdfDocumentEngine.computeEqualWidthPageSize(1000, 1000)

        assertEquals(595f, portraitSize.first, 0.01f)
        assertEquals(595f, landscapeSize.first, 0.01f)
        assertEquals(595f, squareSize.first, 0.01f)
        assertEquals(595f * (1920f / 1080f), portraitSize.second, 0.2f)
        assertEquals(595f * (1080f / 1920f), landscapeSize.second, 0.2f)
        assertEquals(595f, squareSize.second, 0.2f)
    }

    @Test
    fun `folder entity defaults iconColorHex to white and supports custom icon color`() {
        val defFolder = FolderEntity(
            id = "f_def",
            name = "Default Folder",
            createdAt = 100L
        )
        assertEquals("#FFFFFF", defFolder.iconColorHex)

        val customFolder = defFolder.copy(iconColorHex = "#1E293B")
        assertEquals("#1E293B", customFolder.iconColorHex)
    }

    @Test
    fun `theme store custom bundle sanitizeFileName amoled surface applyCustomThemeBundle and i18n behave properly`() = runBlocking {
        // 1. Safe export filenames for invalid/blank/path-like names
        assertEquals("slate_custom_theme.slatetheme", SlateCustomThemeBundle.sanitizeFileName("   ///..  "))
        assertTrue(SlateCustomThemeBundle.sanitizeFileName("../../My Cool: Theme?").endsWith(".slatetheme"))
        assertFalse(SlateCustomThemeBundle.sanitizeFileName("../evil/path").contains("/"))

        // 2. AMOLED_PURE overrides dark Material3 background to pure black
        val amoledScheme = buildDynamicColorScheme(
            preset = PresetSlateThemes.first(),
            isDark = true,
            highContrast = false,
            surfaceStyle = SlateSurfaceStyle.AMOLED_PURE,
            glassOpacity = 0.84f
        )
        assertEquals(Color.Black, amoledScheme.background)

        // 3. applyCustomThemeBundle applies pack styles without reordering saved bundles
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = SettingsRepository(app)
        val firstBundle = SlateCustomThemeBundle(
            id = "custom_first_pack",
            name = "First Studio Pack",
            iconPack = SlateIconPack.NEON_GLOW,
            toolIconStyle = SlateToolIconStyle.NEON_CYBER,
            uiFont = SlateUiFont.JETBRAINS_MONO,
            surfaceStyle = SlateSurfaceStyle.NEON_BORDER,
            bgPattern = SlateBgPattern.BLUEPRINT_GRID,
            dockStyle = SlateDockStyle.SLIM_RAIL
        )
        val secondBundle = SlateCustomThemeBundle(
            id = "custom_second_pack",
            name = "Second Studio Pack",
            iconPack = SlateIconPack.SKETCH_INK,
            toolIconStyle = SlateToolIconStyle.SKETCH_NOTE,
            uiFont = SlateUiFont.HIND_SILIGURI,
            surfaceStyle = SlateSurfaceStyle.SOLID_CRISP,
            bgPattern = SlateBgPattern.DOT_MATRIX,
            dockStyle = SlateDockStyle.CLASSIC_BAR
        )
        repo.saveCustomThemeBundle(firstBundle, applyNow = false)
        repo.saveCustomThemeBundle(secondBundle, applyNow = false)
        val orderBefore = SlateCustomThemeBundle.decodeList(repo.settingsFlow.first().customThemesJson).map { it.id }
        assertEquals(listOf("custom_second_pack", "custom_first_pack"), orderBefore.take(2))

        repo.applyCustomThemeBundle(firstBundle)
        val afterApply = repo.settingsFlow.first()
        val orderAfter = SlateCustomThemeBundle.decodeList(afterApply.customThemesJson).map { it.id }
        assertEquals(orderBefore, orderAfter)
        assertEquals("custom_first_pack", afterApply.selectedPaletteId)
        assertEquals(SlateIconPack.NEON_GLOW, afterApply.iconPack)
        assertEquals(SlateToolIconStyle.NEON_CYBER, afterApply.toolIconStyle)
        assertEquals(SlateUiFont.JETBRAINS_MONO, afterApply.uiFont)
        assertEquals(SlateSurfaceStyle.NEON_BORDER, afterApply.surfaceStyle)
        assertEquals(SlateBgPattern.BLUEPRINT_GRID, afterApply.bgPattern)
        assertEquals(SlateDockStyle.SLIM_RAIL, afterApply.dockStyle)

        // 4. Localized Theme Store enum labels & subtitles cover Bangla and English cleanly
        SlateIconPack.entries.forEach {
            assertTrue(it.localizedLabel(BanglaStrings).isNotBlank())
            assertTrue(it.localizedLabel(EnglishStrings).isNotBlank())
            assertTrue(it.localizedSubtitle(BanglaStrings).isNotBlank())
            assertTrue(it.localizedSubtitle(EnglishStrings).isNotBlank())
        }
        SlateDockStyle.entries.forEach {
            assertTrue(it.localizedLabel(BanglaStrings).isNotBlank())
            assertTrue(it.localizedLabel(EnglishStrings).isNotBlank())
        }
    }
}
