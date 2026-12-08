package com.example

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.LanguagePack
import com.example.data.RemoteLanguageEntry
import com.example.ui.rememberCatalogHashes
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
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

    @Test
    fun remoteReceiptRefreshesWhenCatalogOrInstalledPackChanges() {
        val original = LanguagePack("de", "Deutsch", "ltr", "", mapOf("ui_ajustes" to "Einstellungen"))
        val entry = RemoteLanguageEntry("de", "Deutsch", "openradio-de.json", "a".repeat(64), 100, 1)
        val catalog = mutableStateOf(listOf(entry))
        val installed = mutableStateOf(mapOf(original.code to original))
        val observed = AtomicReference<Map<String, Boolean>>(emptyMap())
        compose.setContent {
            val hashes = rememberCatalogHashes(catalog.value, installed.value) { pack, sha ->
                pack == original && sha == entry.sha256
            }
            SideEffect { observed.set(hashes) }
        }
        compose.waitUntil(10_000) { observed.get()["de"] == true }
        compose.runOnIdle { catalog.value = listOf(entry.copy(sha256 = "b".repeat(64))) }
        compose.waitUntil(10_000) { observed.get()["de"] == false }
        compose.runOnIdle { catalog.value = listOf(entry) }
        compose.waitUntil(10_000) { observed.get()["de"] == true }
        compose.runOnIdle { installed.value = mapOf("de" to original.copy(name = "Deutsch neu")) }
        compose.waitUntil(10_000) { observed.get()["de"] == false }
        compose.runOnIdle { installed.value = mapOf(original.code to original) }
        compose.waitUntil(10_000) { observed.get()["de"] == true }
        compose.runOnIdle { installed.value = emptyMap() }
        compose.waitUntil(10_000) { observed.get()["de"] == false }
        assertEquals(mapOf("de" to false), observed.get())
    }

}
