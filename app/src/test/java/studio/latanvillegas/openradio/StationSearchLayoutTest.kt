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
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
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
import studio.latanvillegas.openradio.ui.components.DiscoverStationSearchRow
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

    @Test fun discoverProviderMenuKeepsAllSourcesAndFiltersIndependent() {
        val providers = listOf("RadioBrowser", "SomaFM", "iHeartRadio", "FMStream", "Curadas")
        val provider = mutableStateOf(providers.first())
        val query = mutableStateOf("")
        val active = StationFilters(country = "Peru", genre = "90s")
        var filterOpens = 0
        val selected = mutableListOf<String>()
        compose.setContent {
            MyApplicationTheme(allowImageDownloads = false) {
                Box(Modifier.width(360.dp)) {
                    DiscoverStationSearchRow(query.value, { query.value = it }, providers,
                        provider.value, { provider.value = it; selected.add(it) }, active, { filterOpens++ })
                }
            }
        }
        val selector = compose.onNodeWithTag("discover_provider_selector", useUnmergedTree = true)
        selector.assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("discover_search_input").performTextInput("Radio")
        for (next in providers.drop(1) + providers.first()) {
            selector.performClick()
            for (source in providers) {
                val row = compose.onNodeWithTag("discover_provider_$source").assertIsDisplayed()
                if (source == provider.value) row.assertIsSelected() else row.assertIsNotSelected()
            }
            compose.onNodeWithTag("discover_provider_$next").performClick()
            compose.onNodeWithTag("discover_provider_menu").assertDoesNotExist()
            compose.runOnIdle { assertEquals(next, provider.value); assertEquals("Radio", query.value) }
        }
        compose.onNodeWithTag("discover_search_input_filters").assertTextEquals("2").performClick()
        compose.runOnIdle {
            assertEquals(providers.drop(1) + providers.first(), selected)
            assertEquals(1, filterOpens)
            assertEquals("Radio", query.value)
        }
    }

    @Test fun providerAnchorAndFiltersStayAccessibleAcrossThemesAndPaneWidths() {
        val theme = mutableStateOf(AppTheme.COSMICO)
        val width = mutableStateOf(240)
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.3f)) {
                MyApplicationTheme(appTheme = theme.value, appFontSize = AppFontSize.GRANDE,
                    appIconSize = AppIconSize.GRANDE, allowImageDownloads = false) {
                    Box(Modifier.width(width.value.dp)) {
                        DiscoverStationSearchRow("", {}, listOf("RadioBrowser", "Curadas"), "RadioBrowser",
                            {}, StationFilters(country = "Peru"), {})
                    }
                }
            }
        }
        for (preset in AppTheme.entries) {
            for (pane in listOf(240, 360, 600)) {
                compose.runOnIdle { theme.value = preset; width.value = pane }
                val search = compose.onNodeWithTag("discover_search_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val selector = compose.onNodeWithTag("discover_provider_selector", useUnmergedTree = true)
                    .assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                    .fetchSemanticsNode().boundsInRoot
                val filter = compose.onNodeWithTag("discover_search_input_filters").assertIsDisplayed()
                    .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).fetchSemanticsNode().boundsInRoot
                assertTrue(selector.left >= search.left && selector.right <= search.right)
                assertTrue(search.right <= filter.left)
                assertEquals(search.center.y, filter.center.y, 2f)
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
