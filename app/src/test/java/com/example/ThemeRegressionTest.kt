package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import androidx.core.graphics.ColorUtils
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.EditorToolOverridesCodec
import com.example.data.preferences.EditorToolbarIconSlot
import com.example.data.preferences.PresetSlateThemes
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateButtonShape
import com.example.data.preferences.SlateButtonStyle
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemeHarmony
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.ThemeMode
import com.example.model.SelectionMode
import com.example.ui.screens.ThemeStoreScreen
import com.example.ui.theme.AppCard
import com.example.ui.theme.NotePdfTheme
import com.example.ui.theme.SlateIconContrastAdapter
import com.example.ui.theme.SlateToggleChip
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.EditorToolSampleCatalog
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.ThemeCustomizationSpec
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeRegressionTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `themed icons maintain bounded compact dimensions for every icon pack inside loose and fixed parents`() {
    composeRule.setContent {
      NotePdfTheme(themeMode = ThemeMode.DARK, iconPack = SlateIconPack.SOFT_CLAY) {
        Column(modifier = Modifier.fillMaxSize()) {
          SlateIconPack.entries.forEach { pack ->
            androidx.compose.runtime.CompositionLocalProvider(
              com.example.ui.theme.LocalThemeCustomization provides com.example.ui.theme.ThemeCustomizationSpec(
                iconPack = pack
              )
            ) {
              // Unconstrained modifier inside Box(fillMaxSize) parent must still measure ~24.dp, never expanding or collapsing to 0
              Box(modifier = Modifier.weight(1f)) {
                ThemedIcon(
                  imageVector = Icons.Default.Home,
                  contentDescription = pack.name,
                  selected = true,
                  modifier = Modifier.testTag("icon_default_${pack.name}")
                )
              }
              // Explicit 16.dp modifier must stay ~16.dp
              ThemedIcon(
                imageVector = Icons.Default.Settings,
                contentDescription = "${pack.name}_small",
                selected = false,
                modifier = Modifier.size(16.dp).testTag("icon_small_${pack.name}")
              )
            }
          }

          NavigationBar(modifier = Modifier.testTag("test_nav_bar")) {
            NavigationBarItem(
              selected = true,
              onClick = {},
              icon = { ThemedIcon(Icons.Default.Home, contentDescription = "Home", selected = true) },
              label = { Text("Home") }
            )
          }
        }
      }
    }
    composeRule.waitForIdle()

    SlateIconPack.entries.forEach { pack ->
      val defBounds = composeRule.onNodeWithTag("icon_default_${pack.name}").getUnclippedBoundsInRoot()
      assertTrue(
        "Default icon ${pack.name} width out of range: ${defBounds.width}",
        defBounds.width.value in 20f..32f
      )
      assertTrue(
        "Default icon ${pack.name} height out of range: ${defBounds.height}",
        defBounds.height.value in 20f..32f
      )

      val smallBounds = composeRule.onNodeWithTag("icon_small_${pack.name}").getUnclippedBoundsInRoot()
      assertTrue(
        "Small icon ${pack.name} width out of range: ${smallBounds.width}",
        smallBounds.width.value in 14f..18f
      )
      assertTrue(
        "Small icon ${pack.name} height out of range: ${smallBounds.height}",
        smallBounds.height.value in 14f..18f
      )
    }

    val navBounds = composeRule.onNodeWithTag("test_nav_bar").getUnclippedBoundsInRoot()
    assertTrue("NavigationBar height exploded: ${navBounds.height}", navBounds.height.value in 56f..110f)
  }

  @Test
  fun `all theme customizations render tool icons fonts surfaces and backgrounds without crashing`() {
    composeRule.setContent {
      Column(modifier = Modifier.fillMaxSize()) {
        SlateUiFont.entries.forEach { font ->
          SlateSurfaceStyle.entries.forEach { surf ->
            SlateBgPattern.entries.forEach { pat ->
              NotePdfTheme(
                themeMode = ThemeMode.DARK,
                slateTheme = PresetSlateThemes.first(),
                uiFont = font,
                surfaceStyle = surf,
                bgPattern = pat,
                dockStyle = SlateDockStyle.SLIM_RAIL
              ) {
                Box(modifier = Modifier.size(40.dp).slateThemeBackground()) {
                  Text("Aaঅ", maxLines = 1)
                }
              }
            }
          }
        }
        SlateToolIconStyle.entries.forEach { tStyle ->
          NotePdfTheme(toolIconStyle = tStyle) {
            SlateToolSvgIcon(SlateToolIconKind.PEN_FOUNTAIN, isSelected = true)
            SlateToolSvgIcon(SlateToolIconKind.TEXT_STYLE, isSelected = true)
          }
        }
      }
    }
    composeRule.waitForIdle()
  }

  @Test
  fun `all 6 button shapes and 8 button styles render cleanly across AppCard and SlateToggleChip`() {
    composeRule.setContent {
      Column(modifier = Modifier.fillMaxSize()) {
        SlateButtonShape.entries.forEach { bShape ->
          SlateButtonStyle.entries.forEach { bStyle ->
            NotePdfTheme(
              themeMode = ThemeMode.LIGHT,
              buttonStyle = bStyle,
              buttonShape = bShape,
              cardRadiusDp = 16f,
              btnRadiusDp = 12f,
              borderWidthDp = 1.5f
            ) {
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .slateStyledSurface(
                    shape = RoundedCornerShape(12.dp),
                    baseColor = Color(0xFFF8FAFC),
                    accentColor = Color(0xFF2563EB)
                  )
                  .slateBorderEffect(
                    cornerRadiusDp = 12.dp,
                    borderColor = Color(0xFFCBD5E1),
                    glowColor = Color(0xFF2563EB)
                  )
              ) {
                AppCard {
                  SlateToggleChip(checked = true, onClick = {}, label = "OK")
                }
              }
            }
          }
        }
      }
    }
    composeRule.waitForIdle()
  }

  @Test
  fun `theme store all four tabs render cleanly without adaptive icon crash`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = MainViewModel(app)
    composeRule.setContent {
      NotePdfTheme(themeMode = ThemeMode.DARK, iconPack = SlateIconPack.SOFT_CLAY) {
        ThemeStoreScreen(viewModel = vm, onBack = {})
      }
    }
    composeRule.waitForIdle()

    listOf("THEMES", "ANIMATIONS", "ICONS", "BUTTONS").forEach { tab ->
      composeRule.onNodeWithTag("theme_store_tab_$tab").performClick()
      composeRule.waitForIdle()
    }
  }

  @Test
  fun `all 8 minimalist rainbow themes maintain comfortable light and dark luminance and high text contrast`() {
    val allThemes = SettingsRepository.resolveAllSlateThemes()
    assertEquals(8, allThemes.size)
    allThemes.forEach { theme ->
      val lightBgLum = ColorUtils.calculateLuminance(theme.light.bgBase.toInt())
      val darkBgLum = ColorUtils.calculateLuminance(theme.dark.bgBase.toInt())
      val lightTextContrast = ColorUtils.calculateContrast(theme.light.text.toInt(), theme.light.bgBase.toInt())
      val darkTextContrast = ColorUtils.calculateContrast(theme.dark.text.toInt(), theme.dark.bgBase.toInt())

      assertTrue("${theme.id} light bg luminance $lightBgLum should be > 0.70", lightBgLum > 0.70)
      assertTrue("${theme.id} dark bg luminance $darkBgLum should be < 0.15", darkBgLum < 0.15)
      assertTrue("${theme.id} light text contrast $lightTextContrast should be >= 4.5", lightTextContrast >= 4.5)
      assertTrue("${theme.id} dark text contrast $darkTextContrast should be >= 4.5", darkTextContrast >= 4.5)
    }
  }

  @Test
  fun `adaptive icon contrast guard lifts low-contrast hues on light, dark, and same-hue surfaces`() {
    val lightBg = androidx.compose.ui.graphics.Color(0xFFFAFDF9)
    val darkBg = androidx.compose.ui.graphics.Color(0xFF0E1412)
    val sameHueBlue = androidx.compose.ui.graphics.Color(0xFF2563EB)

    val pastelSample = androidx.compose.ui.graphics.Color(0xFFD9F99D)
    val adaptedOnLight = SlateIconContrastAdapter.adaptStroke(pastelSample, lightBg, isDark = false)
    val contrastOnLight = ColorUtils.calculateContrast(
      android.graphics.Color.argb(255, (adaptedOnLight.red * 255).toInt(), (adaptedOnLight.green * 255).toInt(), (adaptedOnLight.blue * 255).toInt()),
      android.graphics.Color.argb(255, (lightBg.red * 255).toInt(), (lightBg.green * 255).toInt(), (lightBg.blue * 255).toInt())
    )
    assertTrue("Adapted icon contrast on light surface should be >= 2.8, was $contrastOnLight", contrastOnLight >= 2.8)

    val deepSample = androidx.compose.ui.graphics.Color(0xFF1E293B)
    val adaptedOnDark = SlateIconContrastAdapter.adaptStroke(deepSample, darkBg, isDark = true)
    val contrastOnDark = ColorUtils.calculateContrast(
      android.graphics.Color.argb(255, (adaptedOnDark.red * 255).toInt(), (adaptedOnDark.green * 255).toInt(), (adaptedOnDark.blue * 255).toInt()),
      android.graphics.Color.argb(255, (darkBg.red * 255).toInt(), (darkBg.green * 255).toInt(), (darkBg.blue * 255).toInt())
    )
    assertTrue("Adapted icon contrast on dark surface should be >= 2.8, was $contrastOnDark", contrastOnDark >= 2.8)

    val adaptedSameHue = SlateIconContrastAdapter.adaptStroke(sameHueBlue, sameHueBlue, isDark = false)
    val contrastSameHue = ColorUtils.calculateContrast(
      android.graphics.Color.argb(255, (adaptedSameHue.red * 255).toInt(), (adaptedSameHue.green * 255).toInt(), (adaptedSameHue.blue * 255).toInt()),
      android.graphics.Color.argb(255, (sameHueBlue.red * 255).toInt(), (sameHueBlue.green * 255).toInt(), (sameHueBlue.blue * 255).toInt())
    )
    assertTrue("Adapted icon contrast on same hue should be >= 2.8, was $contrastSameHue", contrastSameHue >= 2.8)
  }

  @Test
  fun `editor tool parent selection cascades to sub-tools in SettingsRepository`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = SettingsRepository(app)

    repo.setEditorToolIconSample(EditorToolbarIconSlot.PEN, "pen_emerald")
    val penOverrides = EditorToolOverridesCodec.decode(repo.settingsFlow.first().toolIconOverridesJson)
    val penCustom = ThemeCustomizationSpec(toolIconOverrides = penOverrides)
    assertEquals("pen_emerald", penOverrides[EditorToolbarIconSlot.PEN])
    assertEquals("pen_emerald", EditorToolSampleCatalog.resolveSampleId(SlateToolIconKind.PEN_BALLPOINT, penCustom, null))
    assertEquals("pen_emerald", EditorToolSampleCatalog.resolveSampleId(SlateToolIconKind.PEN_FOUNTAIN, penCustom, null))
    assertEquals("pen_emerald", EditorToolSampleCatalog.resolveSampleId(SlateToolIconKind.PEN_CALLIGRAPHY, penCustom, null))

    repo.setEditorToolIconSample(EditorToolbarIconSlot.SELECT, "sel_teal")
    val selOverrides = EditorToolOverridesCodec.decode(repo.settingsFlow.first().toolIconOverridesJson)
    val selCustom = ThemeCustomizationSpec(toolIconOverrides = selOverrides)
    assertEquals("sel_teal", EditorToolSampleCatalog.resolveSampleId(SlateToolIconKind.SELECT_BOX, selCustom, null))
    assertEquals("sel_teal", EditorToolSampleCatalog.resolveSampleId(SlateToolIconKind.SELECT_LASSO, selCustom, null))
    assertEquals("sel_teal", EditorToolSampleCatalog.resolveSampleId(SlateToolIconKind.SELECT_STROKE, selCustom, null))

    repo.setEditorToolIconSample(EditorToolbarIconSlot.ERASER, "erase_mint")
    val eraseOverrides = EditorToolOverridesCodec.decode(repo.settingsFlow.first().toolIconOverridesJson)
    val eraseCustom = ThemeCustomizationSpec(toolIconOverrides = eraseOverrides)
    assertEquals("erase_mint", EditorToolSampleCatalog.resolveSampleId(SlateToolIconKind.ERASER_STROKE, eraseCustom, null))
    assertEquals("erase_mint", EditorToolSampleCatalog.resolveSampleId(SlateToolIconKind.ERASER_PIXEL, eraseCustom, null))
  }

  @Test
  fun `slate theme harmony preserves cohesive light dark contrast and selection stroke renders`() {
    val accent = 0xFF2563EB.toInt()
    val lightBg = 0xFFF3F6FC.toInt()
    val lightSurf = 0xFFFFFFFF.toInt()
    val darkBg = SlateThemeHarmony.deriveDarkBgFromLight(lightBg, accent)
    val darkSurf = SlateThemeHarmony.deriveDarkSurfaceFromLight(lightSurf, darkBg, accent)
    val derivedLightBg = SlateThemeHarmony.deriveLightBgFromDark(darkBg, accent)

    assertTrue("Derived dark background should remain dark", ColorUtils.calculateLuminance(darkBg) < 0.12)
    assertTrue("Derived dark surface should be slightly elevated over bg", ColorUtils.calculateLuminance(darkSurf) > ColorUtils.calculateLuminance(darkBg))
    assertTrue("Derived light background should remain light", ColorUtils.calculateLuminance(derivedLightBg) > 0.75)

    assertEquals(listOf(SelectionMode.BOX, SelectionMode.LASSO, SelectionMode.STROKE), SelectionMode.entries)

    composeRule.setContent {
      NotePdfTheme(themeMode = ThemeMode.DARK) {
        SlateToolSvgIcon(SlateToolIconKind.SELECT_BOX, isSelected = false)
        SlateToolSvgIcon(SlateToolIconKind.SELECT_LASSO, isSelected = false)
        SlateToolSvgIcon(SlateToolIconKind.SELECT_STROKE, isSelected = true)
      }
    }
    composeRule.waitForIdle()
  }
}
