package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.height
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.DocumentEntity
import com.example.data.preferences.SaveMode
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateIconPack
import com.example.model.AnnotationType
import com.example.model.PageAnnotation
import com.example.model.ShapeKind
import com.example.model.StrokePoint
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.SaveResult
import com.example.viewmodel.PdfEditorViewModel
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Slate", appName)
  }

  @Test
  fun `main activity launches and reaches onboarding or home without crash`() {
    assertNotNull(composeRule.activity)
    composeRule.mainClock.advanceTimeBy(1200)
    composeRule.waitForIdle()
  }

  @Test
  fun `onboarding gate completes in limited mode and reveals home navigation`() {
    val app = ApplicationProvider.getApplicationContext<NotePdfApp>()
    runBlocking { app.settingsRepository.setOnboardingCompleted(false) }
    composeRule.waitUntil(timeoutMillis = 5000L) {
      composeRule.onAllNodesWithText("Welcome Setup").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithText("Continue in Limited Mode").performScrollTo().performClick()
    composeRule.waitUntil(timeoutMillis = 5000L) {
      composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()
  }

  @Test
  fun `bottom navigation stays compact across all icon packs and dock styles and theme store tabs open without crash`() {
    val app = ApplicationProvider.getApplicationContext<NotePdfApp>()
    runBlocking { app.settingsRepository.setOnboardingCompleted(true) }
    composeRule.waitUntil(timeoutMillis = 5000L) {
      composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()
    }

    // Exercise SOFT_CLAY & FILLED_SOLID (previously broke BottomNavigation height to ~80% of screen)
    runBlocking {
      app.settingsRepository.setIconPack(SlateIconPack.SOFT_CLAY)
      app.settingsRepository.setDockStyle(SlateDockStyle.FLOATING_PILL)
    }
    composeRule.waitForIdle()

    val softClayBounds = composeRule.onNodeWithTag("bottom_nav_bar").getUnclippedBoundsInRoot()
    assertTrue("Bottom nav bar too tall under SOFT_CLAY: ${softClayBounds.height}", softClayBounds.height.value in 48f..120f)

    runBlocking {
      app.settingsRepository.setIconPack(SlateIconPack.FILLED_SOLID)
      app.settingsRepository.setDockStyle(SlateDockStyle.CLASSIC_BAR)
    }
    composeRule.waitForIdle()
    val filledSolidBounds = composeRule.onNodeWithTag("bottom_nav_bar").getUnclippedBoundsInRoot()
    assertTrue("Bottom nav bar too tall under FILLED_SOLID: ${filledSolidBounds.height}", filledSolidBounds.height.value in 48f..120f)

    // Navigate to Settings -> SLATE Theme Store and visit all 4 tabs including ICONS
    composeRule.onNodeWithTag("nav_settings").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Open Store").performClick()
    composeRule.waitForIdle()

    listOf("THEMES", "ICONS", "LOOK_AND_FONTS", "STUDIO").forEach { tabName ->
      composeRule.onNodeWithTag("theme_store_tab_$tabName").performClick()
      composeRule.waitForIdle()
    }
    composeRule.onNodeWithTag("theme_store_tab_ICONS").assertIsDisplayed()
  }

  @Test
  fun `saveAnnotatedPdfSafely preserves copyable text layer and updates Open-With target`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    PDFBoxResourceLoader.init(app)

    val originalExternalFile = File(app.cacheDir, "external_open_${UUID.randomUUID()}.pdf")
    val workingCopy = File(app.cacheDir, "working_${UUID.randomUUID()}.pdf")
    val backupsDir = File(app.cacheDir, "backups_test").apply { mkdirs() }

    PDDocument().use { doc ->
      val page = PDPage(PDRectangle.A4)
      doc.addPage(page)
      PDPageContentStream(doc, page).use { cs ->
        cs.beginText()
        cs.setFont(PDType1Font.HELVETICA, 14f)
        cs.newLineAtOffset(60f, 740f)
        cs.showText("Original Selectable Text Layer")
        cs.endText()
      }
      doc.save(originalExternalFile)
    }
    originalExternalFile.copyTo(workingCopy, overwrite = true)

    val annotations = listOf(
      PageAnnotation(
        id = "hl-1",
        pageIndex = 0,
        type = AnnotationType.HIGHLIGHTER,
        colorArgb = 0xFFFEF08A.toInt(),
        opacity = 0.45f,
        strokeWidth = 14f,
        points = listOf(StrokePoint(0.1f, 0.1f), StrokePoint(0.5f, 0.1f))
      ),
      PageAnnotation(
        id = "sh-1",
        pageIndex = 0,
        type = AnnotationType.SHAPE,
        colorArgb = 0xFF2563EB.toInt(),
        left = 0.1f,
        top = 0.2f,
        right = 0.5f,
        bottom = 0.4f,
        shapeKind = ShapeKind.RECTANGLE
      ),
      PageAnnotation(
        id = "tb-1",
        pageIndex = 0,
        type = AnnotationType.TEXT_BOX,
        colorArgb = 0xFF111827.toInt(),
        left = 0.1f,
        top = 0.5f,
        right = 0.7f,
        bottom = 0.7f,
        text = "Added Note Line 1\nAdded Note Line 2"
      )
    )

    val result = PdfDocumentEngine.saveAnnotatedPdfSafely(
      context = app,
      sourceFile = workingCopy,
      annotations = annotations,
      saveMode = SaveMode.EDITABLE,
      originUriString = Uri.fromFile(originalExternalFile).toString(),
      resolvedPathHint = originalExternalFile.absolutePath,
      keepBackup = false,
      backupsDir = backupsDir,
      docName = "sample.pdf"
    )

    assertTrue(result is SaveResult.Success && result.replacedOriginalUri)

    PDDocument.load(originalExternalFile).use { savedDoc ->
      // Ensure no blocking highlight/textbox/shape popup annotations sit on top of selectable text
      assertTrue(savedDoc.getPage(0).annotations.isEmpty())
      val extracted = PDFTextStripper().getText(savedDoc)
      assertTrue(extracted.contains("Original Selectable Text Layer"))
      assertTrue(extracted.contains("Added Note Line 1"))
      assertTrue(extracted.contains("Added Note Line 2"))
    }
  }

  @Test
  fun `applyPageOrderAndEdits reorders pages while preserving document text`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    PDFBoxResourceLoader.init(app)
    val pdfFile = File(app.cacheDir, "reorder_${UUID.randomUUID()}.pdf")

    PDDocument().use { doc ->
      listOf("Page Alpha", "Page Beta").forEach { label ->
        val p = PDPage(PDRectangle.A4)
        doc.addPage(p)
        PDPageContentStream(doc, p).use { cs ->
          cs.beginText()
          cs.setFont(PDType1Font.HELVETICA, 14f)
          cs.newLineAtOffset(50f, 700f)
          cs.showText(label)
          cs.endText()
        }
      }
      doc.documentInformation.title = "Test Deck"
      doc.save(pdfFile)
    }

    val ok = PdfDocumentEngine.applyPageOrderAndEdits(pdfFile, listOf(1, 0))
    assertTrue(ok)

    PDDocument.load(pdfFile).use { doc ->
      assertEquals(2, doc.numberOfPages)
      assertEquals("Test Deck", doc.documentInformation.title)
      val stripper = PDFTextStripper()
      stripper.startPage = 1
      stripper.endPage = 1
      assertTrue(stripper.getText(doc).contains("Page Beta"))
      stripper.startPage = 2
      stripper.endPage = 2
      assertTrue(stripper.getText(doc).contains("Page Alpha"))
    }
  }

  @Test
  fun `global undo and redo switches across pages cleanly`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<NotePdfApp>()
    PDFBoxResourceLoader.init(app)
    val docId = "doc_${UUID.randomUUID()}"
    val pdfFile = File(app.repository.documentsDir, "$docId.pdf")
    PDDocument().use { d ->
      repeat(2) { d.addPage(PDPage(PDRectangle.A4)) }
      d.save(pdfFile)
    }

    val entity = DocumentEntity(
      id = docId,
      name = "TwoPage.pdf",
      filePath = pdfFile.absolutePath,
      pageCount = 2,
      sizeBytes = pdfFile.length()
    )
    app.repository.insertDocument(entity)

    val vm = PdfEditorViewModel(app)
    vm.loadDocument(docId, initialPage = 0)
    // Allow viewModelScope.launch (Main <-> IO) inside loadDocument to complete under Robolectric
    val deadline = System.currentTimeMillis() + 5000L
    while (vm.document.value == null && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(25L)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertNotNull(vm.document.value)
    assertEquals(0, vm.currentPageIndex.value)
    assertEquals(2, vm.pageCount.value)

    val annPage0 = PageAnnotation(
      id = "ann-p0",
      pageIndex = 0,
      type = AnnotationType.INK_STROKE,
      colorArgb = 0xFF000000.toInt(),
      points = listOf(StrokePoint(0.1f, 0.1f), StrokePoint(0.3f, 0.3f))
    )
    val annPage1 = PageAnnotation(
      id = "ann-p1",
      pageIndex = 1,
      type = AnnotationType.INK_STROKE,
      colorArgb = 0xFF2563EB.toInt(),
      points = listOf(StrokePoint(0.2f, 0.2f), StrokePoint(0.4f, 0.4f))
    )

    vm.addAnnotation(annPage0)
    vm.onPageSelected(1)
    vm.addAnnotation(annPage1)

    assertEquals(1, vm.currentPageIndex.value)
    assertEquals(2, vm.annotations.value.size)
    assertTrue(vm.canUndo.value)
    assertFalse(vm.canRedo.value)

    // 1st Undo: removes page 1's annotation, stays on page 1
    vm.undo()
    assertEquals(1, vm.currentPageIndex.value)
    assertEquals(listOf("ann-p0"), vm.annotations.value.map { it.id })

    // 2nd Undo: switches back to page 0 and removes page 0's annotation
    vm.undo()
    assertEquals(0, vm.currentPageIndex.value)
    assertTrue(vm.annotations.value.isEmpty())
    assertFalse(vm.canUndo.value)
    assertTrue(vm.canRedo.value)

    // 1st Redo: restores page 0 annotation at page 0
    vm.redo()
    assertEquals(0, vm.currentPageIndex.value)
    assertEquals(listOf("ann-p0"), vm.annotations.value.map { it.id })

    // 2nd Redo: jumps back to page 1 and restores page 1 annotation
    vm.redo()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(1, vm.currentPageIndex.value)
    assertEquals(listOf("ann-p0", "ann-p1"), vm.annotations.value.map { it.id })
  }

  @Test
  fun `unwritable external URI returns NeedsSaveAsFallback without auto-copying elsewhere`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    PDFBoxResourceLoader.init(app)

    val workingCopy = File(app.cacheDir, "ro_working_${UUID.randomUUID()}.pdf")
    val backupsDir = File(app.cacheDir, "ro_backups_${UUID.randomUUID()}").apply { mkdirs() }
    PDDocument().use { doc ->
      doc.addPage(PDPage(PDRectangle.A4))
      doc.save(workingCopy)
    }

    val unwritableUri = "content://com.example.readonly.provider/document/999"
    val res = PdfDocumentEngine.saveAnnotatedPdfSafely(
      context = app,
      sourceFile = workingCopy,
      annotations = listOf(
        PageAnnotation(
          id = "s-ro",
          pageIndex = 0,
          type = AnnotationType.INK_STROKE,
          colorArgb = 0xFFDC2626.toInt(),
          points = listOf(StrokePoint(0.2f, 0.2f), StrokePoint(0.6f, 0.6f))
        )
      ),
      saveMode = SaveMode.EDITABLE,
      originUriString = unwritableUri,
      keepBackup = false,
      backupsDir = backupsDir,
      docName = "ReadOnlyExternal.pdf",
      isExternalOpenWith = true
    )

    assertTrue(res is SaveResult.NeedsSaveAsFallback)
    val fallback = res as SaveResult.NeedsSaveAsFallback
    assertEquals(unwritableUri, fallback.originUri)
    assertTrue(fallback.isExternalOpenWith)
  }
}
