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
import com.example.data.preferences.PresetSlateThemes
import com.example.data.preferences.SlateBgPattern
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateIconPack
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemeHarmony
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateUiFont
import com.example.data.preferences.ThemeMode
import com.example.model.SelectionMode
import com.example.ui.screens.ThemeStoreScreen
import com.example.ui.theme.NotePdfTheme
import com.example.ui.theme.SlateToolIconKind
import com.example.ui.theme.SlateToolSvgIcon
import com.example.ui.theme.ThemedIcon
import com.example.ui.theme.slateThemeBackground
import com.example.viewmodel.MainViewModel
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
  fun `theme store all four tabs render cleanly without adaptive icon crash`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = MainViewModel(app)
    composeRule.setContent {
      NotePdfTheme(themeMode = ThemeMode.DARK, iconPack = SlateIconPack.SOFT_CLAY) {
        ThemeStoreScreen(viewModel = vm, onBack = {})
      }
    }
    composeRule.waitForIdle()

    listOf("THEMES", "ICONS", "LOOK_AND_FONTS", "STUDIO").forEach { tab ->
      composeRule.onNodeWithTag("theme_store_tab_$tab").performClick()
      composeRule.waitForIdle()
    }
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
