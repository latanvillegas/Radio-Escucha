package studio.latanvillegas.openradio

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import studio.latanvillegas.openradio.data.StationFilters
import studio.latanvillegas.openradio.ui.components.SearchFiltersDialog
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w600dp-h960dp")
class StationFiltersResetTest {
    @get:Rule val compose = createComposeRule()

    @Test fun resetIsTransactionalInHomeAndDiscover() {
        val original = StationFilters("Peru", "Cajamarca", "Jaen", "Pop", "Spanish")
        val committed = mutableStateOf(original)
        val open = mutableStateOf(true)
        val language = mutableStateOf(false)
        compose.setContent {
            MyApplicationTheme(allowImageDownloads = false) {
                if (open.value) SearchFiltersDialog(committed.value, language.value,
                    onDismiss = { open.value = false },
                    onApply = { committed.value = it; open.value = false })
            }
        }
        for (includeLanguage in listOf(false, true)) {
            compose.runOnIdle { language.value = includeLanguage; committed.value = original; open.value = true }
            compose.onNodeWithTag("station_filters_reset").assertIsDisplayed().performClick()
            compose.onNodeWithTag("station_filters_reset").assertIsNotEnabled()
            compose.runOnIdle { assertEquals(original, committed.value) }
            compose.onNodeWithTag("station_filters_cancel").performClick()
            compose.runOnIdle { assertEquals(original, committed.value); open.value = true }
            compose.onNodeWithTag("station_filters_reset").performClick()
            compose.onNodeWithTag("station_filters_apply").performClick()
            compose.runOnIdle { assertEquals(StationFilters(), committed.value) }
        }
    }
}
