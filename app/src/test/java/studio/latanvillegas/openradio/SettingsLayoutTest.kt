package studio.latanvillegas.openradio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
import studio.latanvillegas.openradio.data.AppFontSize
import studio.latanvillegas.openradio.data.AppIconSize
import studio.latanvillegas.openradio.data.AppLanguage
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.ui.SettingsContent
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w360dp-h640dp")
class SettingsLayoutTest {
    @get:Rule val compose = createComposeRule()

    private fun showSettings() {
        compose.setContent {
            var language by remember { mutableStateOf(AppLanguage.SYSTEM) }
            var theme by remember { mutableStateOf(AppTheme.COSMICO) }
            var font by remember { mutableStateOf(AppFontSize.NORMAL) }
            var icons by remember { mutableStateOf(AppIconSize.NORMAL) }
            var animations by remember { mutableStateOf(true) }
            MyApplicationTheme(appTheme = theme, appFontSize = font, appIconSize = icons) {
                SettingsContent(
                    currentLanguage = language,
                    currentTheme = theme,
                    currentFontSize = font,
                    currentIconSize = icons,
                    animationsEnabled = animations,
                    onBack = {},
                    onLanguageChange = { language = it },
                    onThemeChange = { theme = it },
                    onFontSizeChange = { font = it },
                    onIconSizeChange = { icons = it },
                    onAnimationsChange = { animations = it }
                )
            }
        }
    }

    @Test
    fun languageAndThemePickersRetainSelectedValues() {
        showSettings()
        compose.onNodeWithTag("settings_language").performClick()
        compose.onNodeWithTag("option_SYSTEM").assertIsSelected()
        compose.onNodeWithTag("option_ENGLISH").performClick()
        compose.onNodeWithTag("settings_language").performClick()
        compose.onNodeWithTag("option_ENGLISH").assertIsSelected().performClick()
        compose.onNodeWithTag("settings_language").performClick()
        compose.onNodeWithTag("option_FRENCH").performScrollTo().performClick()
        compose.onNodeWithTag("settings_language").performClick()
        compose.onNodeWithTag("option_FRENCH").performScrollTo().assertIsSelected().performClick()
        compose.onNodeWithTag("settings_group_appearance").performScrollTo().performClick()
        compose.onNodeWithTag("settings_theme").performScrollTo().performClick()
        compose.onNodeWithTag("option_VIVID_VIOLET").performScrollTo().performClick()
        compose.onNodeWithTag("settings_theme").performScrollTo().performClick()
        compose.onNodeWithTag("option_VIVID_VIOLET").performScrollTo().assertIsSelected()
    }

    @Test
    fun softwareLicensesOpenOfflineAndClose() {
        showSettings()
        compose.onNodeWithTag("settings_group_about").performScrollTo().performClick()
        compose.onNodeWithTag("settings_licenses").performScrollTo().performClick()
        compose.onNodeWithTag("third_party_licenses").assertIsDisplayed()
        compose.onNodeWithTag("third_party_licenses_close").performClick()
        compose.onNodeWithTag("third_party_licenses").assertDoesNotExist()
    }

    @Test
    fun fontIconAndAnimationControlsRemainFunctional() {
        showSettings()
        compose.onNodeWithTag("settings_group_accessibility").performScrollTo().performClick()
        compose.onNodeWithTag("settings_font_size").performScrollTo().performClick()
        compose.onNodeWithTag("option_MUY_GRANDE").performScrollTo().performClick()
        compose.onNodeWithTag("settings_font_size").performScrollTo().performClick()
        compose.onNodeWithTag("option_MUY_GRANDE").performScrollTo().assertIsSelected().performClick()
        compose.onNodeWithTag("settings_icon_size").performScrollTo().performClick()
        compose.onNodeWithTag("option_GRANDE").performScrollTo().performClick()
        compose.onNodeWithTag("settings_icon_size").performScrollTo().performClick()
        compose.onNodeWithTag("option_GRANDE").performScrollTo().assertIsSelected().performClick()
        compose.onNodeWithTag("settings_animations").performScrollTo().assertIsOn().performClick().assertIsOff()
    }
    @Test
    fun searchExpandsMatchingSection() {
        showSettings()
        compose.onNodeWithTag("settings_search").performTextInput("font")
        compose.onNodeWithTag("settings_font_size").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("settings_group_music").assertDoesNotExist()
        compose.onNodeWithTag("settings_icon_size").assertDoesNotExist()
        compose.onNodeWithTag("settings_animations").assertDoesNotExist()
    }

    @Test
    fun searchForSpecificThemeControlDoesNotShowOtherRows() {
        showSettings()
        compose.onNodeWithTag("settings_search").performTextInput("HEX")
        compose.onNodeWithTag("settings_custom_theme").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("settings_theme").assertDoesNotExist()
        compose.onNodeWithTag("settings_theme_schedule").assertDoesNotExist()
    }

    @Test
    fun searchDoesNotCombineWordsFromUnrelatedRows() {
        showSettings()
        compose.onNodeWithTag("settings_search").performTextInput("font animations")
        compose.onNodeWithTag("settings_group_accessibility").assertDoesNotExist()
    }
}
