package studio.latanvillegas.openradio

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import studio.latanvillegas.openradio.data.LanguagePack
import studio.latanvillegas.openradio.data.RemoteLanguageEntry
import studio.latanvillegas.openradio.ui.rememberCatalogHashes
import kotlinx.coroutines.Dispatchers
import studio.latanvillegas.openradio.ui.LocalLanguagePack
import studio.latanvillegas.openradio.ui.stringResource
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme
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
        val revision = mutableStateOf(0L)
        var receiptMatches = true
        compose.setContent {
            // The test checker is synchronous and has no I/O. Production keeps Dispatchers.IO.
            val hashes = rememberCatalogHashes(catalog.value, installed.value,
                receiptRevision = revision.value, dispatcher = Dispatchers.Unconfined) { pack, sha ->
                receiptMatches && pack == original && sha == entry.sha256
            }
            MyApplicationTheme {
                Text(when (hashes["de"]) {
                    true -> "current"
                    false -> "outdated"
                    null -> "checking"
                })
            }
        }
        compose.onNodeWithText("current").assertIsDisplayed()
        compose.runOnIdle { catalog.value = listOf(entry.copy(sha256 = "b".repeat(64))) }
        compose.onNodeWithText("outdated").assertIsDisplayed()
        compose.runOnIdle { catalog.value = listOf(entry) }
        compose.onNodeWithText("current").assertIsDisplayed()
        compose.runOnIdle { installed.value = mapOf("de" to original.copy(name = "Deutsch neu")) }
        compose.onNodeWithText("outdated").assertIsDisplayed()
        compose.runOnIdle { installed.value = mapOf(original.code to original) }
        compose.onNodeWithText("current").assertIsDisplayed()
        // Same pack and same catalog, but a manual reinstall invalidated its receipt.
        compose.runOnIdle { receiptMatches = false; revision.value++ }
        compose.onNodeWithText("outdated").assertIsDisplayed()
        compose.runOnIdle { receiptMatches = true; revision.value++ }
        compose.onNodeWithText("current").assertIsDisplayed()
        compose.runOnIdle { installed.value = emptyMap() }
        compose.onNodeWithText("outdated").assertIsDisplayed()
    }

}
