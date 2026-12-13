package studio.latanvillegas.openradio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import studio.latanvillegas.openradio.data.AppFontSize
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.ui.components.StationItem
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
class AccessibilityLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun narrowLargeFontCardKeepsAllActionsAndFavoriteState() {
        compose.setContent {
            var station by remember { mutableStateOf(RadioStation(id = 31, name = "A long radio station name",
                url = "https://example.org/live", isFavorite = true, isCustom = true)) }
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                MyApplicationTheme(appFontSize = AppFontSize.MUY_GRANDE, allowImageDownloads = false) {
                    Box(Modifier.width(300.dp)) {
                        StationItem(station, isPlaying = false, isBuffering = false,
                            onSelect = {}, onToggleFavorite = { station = it.copy(isFavorite = !it.isFavorite) },
                            onDelete = {}, onShare = {}, onTogglePinned = {})
                    }
                }
            }
        }
        compose.onNodeWithTag("share_button_31").assertIsDisplayed()
        compose.onNodeWithTag("delete_button_31").assertIsDisplayed()
        compose.onNodeWithTag("pin_button_31").assertIsDisplayed()
        compose.onNodeWithTag("favorite_button_31").assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Marked as favorite"))
            .performClick()
        compose.onNodeWithTag("favorite_button_31")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not marked as favorite"))
    }
}
