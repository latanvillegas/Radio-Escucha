package studio.latanvillegas.openradio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import studio.latanvillegas.openradio.data.AppFontSize
import studio.latanvillegas.openradio.data.AppIconSize
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.data.StationFilters
import studio.latanvillegas.openradio.ui.components.StationSearchRow
import studio.latanvillegas.openradio.ui.components.activeStationFilterCount
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w600dp-h960dp")
class StationSearchLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun countsOnlyExplicitNonBlankFilterFields() {
        assertEquals(0, activeStationFilterCount(StationFilters(country = "  ")))
        assertEquals(1, activeStationFilterCount(StationFilters(genre = "90s")))
        assertEquals(5, activeStationFilterCount(StationFilters("Peru", "Cajamarca", "Jaen", "Pop", "Spanish")))
    }

    @Test fun searchAndFilterRemainInlineAcrossThemesAndPaneWidths() {
        val theme = mutableStateOf(AppTheme.COSMICO)
        val width = mutableStateOf(240)
        val query = mutableStateOf("")
        val active = mutableStateOf(StationFilters(country = "Peru", genre = "90s"))
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.3f)) {
                MyApplicationTheme(appTheme = theme.value, appFontSize = AppFontSize.GRANDE,
                    appIconSize = AppIconSize.GRANDE, allowImageDownloads = false) {
                    Box(Modifier.width(width.value.dp)) {
                        StationSearchRow(query.value, { query.value = it }, "Search stations",
                            Icons.Default.Search, MaterialTheme.colorScheme.onSurfaceVariant,
                            "Clear", active.value, {}, "search")
                    }
                }
            }
        }
        for (currentTheme in AppTheme.entries) {
            for (pane in listOf(240, 360, 600)) {
                compose.runOnIdle { theme.value = currentTheme; width.value = pane }
                val input = compose.onNodeWithTag("search").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val action = compose.onNodeWithTag("search_filters").assertIsDisplayed()
                    .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                    .fetchSemanticsNode().boundsInRoot
                assertTrue("Search and filter must not overlap: $currentTheme / $pane", input.right <= action.left)
                assertEquals("Search and filter must share a row", input.center.y, action.center.y, 2f)
                compose.onNodeWithTag("search_filter_count", useUnmergedTree = true).assertIsDisplayed()
            }
        }
    }

    @Test fun badgeTracksFiltersAndButtonKeepsItsAction() {
        val active = mutableStateOf(StationFilters())
        val query = mutableStateOf("")
        var opened = 0
        compose.setContent {
            MyApplicationTheme(allowImageDownloads = false) {
                Box(Modifier.width(320.dp)) {
                    StationSearchRow(query.value, { query.value = it }, "Search",
                        Icons.Default.Search, MaterialTheme.colorScheme.onSurfaceVariant,
                        "Clear", active.value, { opened++ }, "search")
                }
            }
        }
        val badge = compose.onNodeWithTag("search_filter_count", useUnmergedTree = true)
        badge.assertDoesNotExist()
        compose.onNodeWithTag("search").performTextInput("Radio")
        compose.runOnIdle { assertEquals("Radio", query.value); active.value = StationFilters(genre = "90s") }
        compose.onNodeWithTag("search_filters").assertTextEquals("1").performClick()
        compose.runOnIdle {
            assertEquals(1, opened)
            active.value = StationFilters(country = "Peru", region = "Cajamarca", genre = "90s")
        }
        compose.onNodeWithTag("search_filters").assertTextEquals("3")
        compose.runOnIdle { active.value = StationFilters() }
        badge.assertDoesNotExist()
    }
}
