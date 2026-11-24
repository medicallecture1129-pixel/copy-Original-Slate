package com.example

import com.example.data.preferences.AppSettings
import com.example.model.AnnotationType
import com.example.model.EmbeddedMetadataPayload
import com.example.model.HighlighterMode
import com.example.model.PageAnnotation
import com.example.model.PageBackgroundKind
import com.example.model.PageBackgroundSpec
import com.example.model.PageOrientation
import com.example.model.PageSizeOption
import com.example.model.PenStyle
import com.example.model.ShapeGeometryRules
import com.example.model.ShapeKind
import com.example.model.StrokeDashStyle
import com.example.model.TextFontChoice
import com.example.pdf.PdfDocumentEngine
import com.example.ui.components.ResourceCatalog
import com.example.ui.components.ResourceDiscipline
import com.example.ui.components.computeReorderedPageOrder
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.contrastContentColorFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun embeddedMetadataV2_roundTripPreservesBackgroundsAndResourceObjects() {
        val ann = PageAnnotation(
            id = "res-1",
            pageIndex = 0,
            type = AnnotationType.RESOURCE_OBJECT,
            colorArgb = 0xFF2563EB.toInt(),
            left = 0.2f,
            top = 0.2f,
            right = 0.5f,
            bottom = 0.5f,
            resourceId = "chem_erlenmeyer",
            fontChoice = TextFontChoice.ARIAL_SANS,
            penStyle = PenStyle.HARD_TIPPED
        )
        val payload = EmbeddedMetadataPayload(
            version = 2,
            annotations = listOf(ann),
            pageBackgrounds = mapOf(
                0 to PageBackgroundSpec(PageBackgroundKind.CHALKBOARD_GREEN, 0xFF1B4332.toInt()),
                1 to PageBackgroundSpec(PageBackgroundKind.CHEM_HEX, 0xFFFFFFFF.toInt())
            )
        )
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<EmbeddedMetadataPayload>(encoded)

        assertEquals(2, decoded.version)
        assertEquals(1, decoded.annotations.size)
        assertEquals("chem_erlenmeyer", decoded.annotations.first().resourceId)
        assertEquals(PenStyle.HARD_TIPPED, decoded.annotations.first().penStyle)
        assertEquals(TextFontChoice.ARIAL_SANS, decoded.annotations.first().fontChoice)
        assertEquals(PageBackgroundKind.CHALKBOARD_GREEN, decoded.pageBackgrounds[0]?.kind)
        assertEquals(PageBackgroundKind.CHEM_HEX, decoded.pageBackgrounds[1]?.kind)
    }

    @Test
    fun resourceCatalog_containsAllDisciplinesIncludingFifteenChemistryTools() {
        val chemItems = ResourceCatalog.allItems.filter { it.discipline == ResourceDiscipline.CHEMISTRY }
        val physItems = ResourceCatalog.allItems.filter { it.discipline == ResourceDiscipline.PHYSICS }
        val mathItems = ResourceCatalog.allItems.filter { it.discipline == ResourceDiscipline.MATH }
        val engItems = ResourceCatalog.allItems.filter { it.discipline == ResourceDiscipline.ENGLISH }

        assertTrue(chemItems.size >= 15)
        assertTrue(physItems.isNotEmpty())
        assertTrue(mathItems.isNotEmpty())
        assertTrue(engItems.isNotEmpty())
    }

    @Test
    fun pageProportions_widescreen16x9AndStandard4x3_haveCorrectAspectRatios() {
        val wide = PdfDocumentEngine.pageRectFor(PageSizeOption.WIDESCREEN_16_9, PageOrientation.LANDSCAPE)
        val std = PdfDocumentEngine.pageRectFor(PageSizeOption.STANDARD_4_3, PageOrientation.LANDSCAPE)

        assertEquals(16f / 9f, wide.width / wide.height, 0.02f)
        assertEquals(4f / 3f, std.width / std.height, 0.02f)
    }

    @Test
    fun computeReorderedPageOrder_handlesBeforeAfterMultiSelectAndNoOp() {
        // Move page 0 after last page (dropSlot = 4)
        assertEquals(listOf(1, 2, 3, 0), computeReorderedPageOrder(4, listOf(0), dropSlot = 4))
        // Move page 3 before page 1 (dropSlot = 1)
        assertEquals(listOf(0, 3, 1, 2), computeReorderedPageOrder(4, listOf(3), dropSlot = 1))
        // Multi-select pages 0 and 2 moved before page 4 (end)
        assertEquals(listOf(1, 3, 0, 2), computeReorderedPageOrder(4, listOf(0, 2), dropSlot = 4))
        // Dropping page right before itself or right after itself is a no-op -> returns null
        assertNull(computeReorderedPageOrder(4, listOf(1), dropSlot = 1))
        assertNull(computeReorderedPageOrder(4, listOf(1), dropSlot = 2))
    }

    @Test
    fun shapeGeometryRules_andNewShapesSerialization_behaveAsExpected() {
        assertTrue(ShapeKind.entries.containsAll(listOf(
            ShapeKind.RIGHT_TRIANGLE,
            ShapeKind.OCTAGON,
            ShapeKind.RHOMBUS,
            ShapeKind.TRAPEZOID,
            ShapeKind.PARALLELOGRAM,
            ShapeKind.CALLOUT
        )))
        assertEquals(7, PenStyle.entries.size)
        assertEquals(7, HighlighterMode.entries.size)

        // Square rectangle supports incircle, stretched rectangle does not
        assertTrue(ShapeGeometryRules.supportsIncircle(ShapeKind.RECTANGLE, normWidth = 0.2828f, normHeight = 0.20f, pageAspect = 0.707f))
        assertFalse(ShapeGeometryRules.supportsIncircle(ShapeKind.RECTANGLE, normWidth = 0.50f, normHeight = 0.15f, pageAspect = 0.707f))
        assertFalse(ShapeGeometryRules.supportsCenterPoint(ShapeKind.LINE))
        assertFalse(ShapeGeometryRules.supportsCircumcircle(ShapeKind.CALLOUT))
        assertTrue(ShapeGeometryRules.supportsCircumcircle(ShapeKind.RIGHT_TRIANGLE))

        val ann = PageAnnotation(
            id = "sh-1",
            pageIndex = 0,
            type = AnnotationType.SHAPE,
            colorArgb = 0xFF2563EB.toInt(),
            shapeKind = ShapeKind.OCTAGON,
            flipX = true,
            flipY = false,
            geometryDashStyle = StrokeDashStyle.DOTTED,
            geometryColorArgb = 0xFFDC2626.toInt(),
            geometryStrokeWidth = 4.5f
        )
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val decoded = json.decodeFromString<PageAnnotation>(json.encodeToString(ann))
        assertEquals(ShapeKind.OCTAGON, decoded.shapeKind)
        assertTrue(decoded.flipX)
        assertFalse(decoded.flipY)
        assertEquals(StrokeDashStyle.DOTTED, decoded.geometryDashStyle)
        assertEquals(0xFFDC2626.toInt(), decoded.geometryColorArgb)
        assertEquals(4.5f, decoded.geometryStrokeWidth ?: 0f, 0.01f)
    }

    @Test
    fun defaultAppSettings_exposeAllTenEraserFiltersAndTextDefaults() {
        val defaults = AppSettings()
        assertTrue(defaults.erasePen)
        assertTrue(defaults.eraseHighlighter)
        assertTrue(defaults.eraseShape)
        assertTrue(defaults.eraseText)
        assertTrue(defaults.eraseImage)
        assertTrue(defaults.eraseSticker)
        assertTrue(defaults.eraseStickyNote)
        assertTrue(defaults.eraseLink)
        assertTrue(defaults.eraseStamp)
        assertTrue(defaults.eraseSignature)
        assertEquals(1.0f, defaults.textBoxBgOpacity, 0.01f)
        assertEquals(1.5f, defaults.textBoxBorderWidth, 0.01f)
    }

    @Test
    fun contrastContentColorFor_ensuresReadableTextOnDarkAndLightBackgrounds() {
        val fallbackDark = Color(0xFF0F172A)
        val fallbackLight = Color(0xFFF8FAFC)
        // Dark background (#0F172A) must return light text, never black/dark
        assertEquals(Color(0xFFF8FAFC), contrastContentColorFor(0xFF0F172A.toInt(), fallbackDark))
        // Light background (#FFFFFF) must return dark text, never white
        assertEquals(Color(0xFF0F172A), contrastContentColorFor(0xFFFFFFFF.toInt(), fallbackLight))
        // Null background returns fallback directly
        assertEquals(fallbackLight, contrastContentColorFor(null, fallbackLight))
    }
}
