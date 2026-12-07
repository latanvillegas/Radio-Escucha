package com.example

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.LanguagePack
import com.example.ui.LocalLanguagePack
import com.example.ui.stringResource
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS")
class LanguagePackUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun composeResolvesExternalTextAndNativeFallback() {
        val pack = LanguagePack("de", "Deutsch", "ltr", "", mapOf("ui_ajustes" to "Einstellungen"))
        compose.setContent {
            CompositionLocalProvider(LocalLanguagePack provides pack, LocalLayoutDirection provides LayoutDirection.Ltr) {
                MyApplicationTheme {
                    androidx.compose.foundation.layout.Column {
                        Text(stringResource(R.string.ui_ajustes))
                        Text(stringResource(R.string.ui_biblioteca))
                    }
                }
            }
        }
        compose.onNodeWithText("Einstellungen").assertIsDisplayed()
        compose.onNodeWithText("Library").assertIsDisplayed()
    }
}
