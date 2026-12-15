package studio.latanvillegas.openradio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import studio.latanvillegas.openradio.data.AppFontSize
import studio.latanvillegas.openradio.data.AppIconSize
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.ui.components.StationItem
import studio.latanvillegas.openradio.ui.components.RadioBrowserStationItem
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    private fun showListCards(width: Int, fontScale: Float, appFontSize: AppFontSize) {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = fontScale)) {
                MyApplicationTheme(appFontSize = appFontSize, allowImageDownloads = false) {
                    Column(Modifier.width(width.dp)) {
                        StationItem(RadioStation(id = 41, name = "Radio Station", url = "https://example.org/live",
                            genre = "Pop", country = "Peru", isCustom = false),
                            isPlaying = false, isBuffering = false, onSelect = {}, onToggleFavorite = {},
                            onDelete = {}, onShare = {})
                        RadioBrowserStationItem(RadioStation(id = 42, name = "Radio Station",
                            url = "https://example.org/live", genre = "Pop", country = "Peru"),
                            isPlaying = false, isBuffering = false, isSaved = false,
                            onSelect = {}, onSave = {}, onShare = {})
                    }
                }
            }
        }
    }

    private fun assertInlineActions(cardTag: String, vararg actionTags: String) {
        val card = compose.onNodeWithTag(cardTag).fetchSemanticsNode().boundsInRoot
        for (tag in actionTags) {
            val action = compose.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertEquals("Action must be vertically centered in the station row",
                card.center.y, action.center.y, 2f)
        }
    }

    @Test fun normalWidthKeepsHomeAndDiscoverCardsCompact() {
        showListCards(width = 290, fontScale = 1f, appFontSize = AppFontSize.NORMAL)
        assertInlineActions("station_card_41", "share_button_41", "favorite_button_41")
        assertInlineActions("radio_browser_item_42", "share_browser_button_42", "save_browser_button_42")
        val home = compose.onNodeWithTag("station_card_41").fetchSemanticsNode().boundsInRoot
        val discover = compose.onNodeWithTag("radio_browser_item_42").fetchSemanticsNode().boundsInRoot
        assertEquals("Normal rows should have the same height", home.height, discover.height, 2f)
    }

    @Test fun largeTextFitsInlineWhenTabletPaneIsWideEnough() {
        showListCards(width = 360, fontScale = 1.3f, appFontSize = AppFontSize.GRANDE)
        assertInlineActions("station_card_41", "share_button_41", "favorite_button_41")
        assertInlineActions("radio_browser_item_42", "share_browser_button_42", "save_browser_button_42")
    }

    @Test fun narrowDiscoverCardRetainsAccessibleStackedActions() {
        showListCards(width = 240, fontScale = 1.3f, appFontSize = AppFontSize.GRANDE)
        val card = compose.onNodeWithTag("radio_browser_item_42").fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithTag("save_browser_button_42").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("share_browser_button_42").assertIsDisplayed()
        assertTrue("Actions should move below the text only when necessary", action.center.y > card.center.y)
    }

    @Test fun narrowLargeFontCardKeepsAllActionsAndFavoriteState() {
        val iconSize = mutableStateOf(AppIconSize.PEQUENO)
        compose.setContent {
            var station by remember { mutableStateOf(RadioStation(id = 31, name = "A long radio station name",
                url = "https://example.org/live", isFavorite = true, isCustom = true)) }
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                MyApplicationTheme(appFontSize = AppFontSize.MUY_GRANDE, appIconSize = iconSize.value, allowImageDownloads = false) {
                    Box(Modifier.width(300.dp)) {
                        StationItem(station, isPlaying = false, isBuffering = false,
                            onSelect = {}, onToggleFavorite = { station = it.copy(isFavorite = !it.isFavorite) },
                            onDelete = {}, onShare = {}, onTogglePinned = {})
                    }
                }
            }
        }
        val pin = compose.onNodeWithContentDescription("Pin station", useUnmergedTree = true)
        val delete = compose.onNodeWithContentDescription("Delete A long radio station name", useUnmergedTree = true)
        val smallPin = pin.fetchSemanticsNode().size.width
        val smallDelete = delete.fetchSemanticsNode().size.width
        compose.runOnIdle { iconSize.value = AppIconSize.GRANDE }
        assertTrue(pin.fetchSemanticsNode().size.width > smallPin)
        assertTrue(delete.fetchSemanticsNode().size.width > smallDelete)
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
