package studio.latanvillegas.openradio

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import studio.latanvillegas.openradio.data.AppIconSize
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.ui.PlaybackStatus
import studio.latanvillegas.openradio.ui.components.LocalStationAnimationsEnabled
import studio.latanvillegas.openradio.ui.components.PlaybackDashboard
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w600dp-h960dp")
class CompactPlayerLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun fourActionsStayInlineAndFunctionalOnPhoneAcrossThemes() {
        val theme = mutableStateOf(AppTheme.COSMICO)
        val compact = mutableStateOf(true)
        val playing = mutableStateOf(false)
        val events = mutableListOf<String>()
        compose.setContent {
            MyApplicationTheme(appTheme = theme.value, appIconSize = AppIconSize.GRANDE,
                allowImageDownloads = false) {
                CompositionLocalProvider(LocalStationAnimationsEnabled provides false) {
                Box(Modifier.width(336.dp)) {
                    PlaybackDashboard(
                        currentStation = RadioStation(name = "Radio La Caprichosa", url = "https://example.org/live"),
                        currentTrackTitle = "Song", currentTrackArtist = "Artist", currentTrackAlbum = "Album",
                        playbackStatus = if (playing.value) PlaybackStatus.PLAYING else PlaybackStatus.PAUSED,
                        volume = 0.5f, isCompact = compact.value,
                        onToggleCompact = { compact.value = !compact.value },
                        onTogglePlay = { playing.value = !playing.value; events.add("play") },
                        onStopPlayback = {},
                        onPreviousStation = { events.add("previous") },
                        onNextStation = { events.add("next") },
                        onVolumeChange = {},
                        onOpenFullScreen = { events.add("full") }
                    )
                }
                }
            }
        }
        val labels = listOf("Previous", "Play", "Next", "Expand player")
        for (preset in AppTheme.entries) {
            compose.runOnIdle { theme.value = preset }
            compose.onNodeWithTag("compact_player_inline").assertIsDisplayed()
            compose.onNodeWithTag("copy_track").assertDoesNotExist()
            val information = compose.onNodeWithTag("compact_player_information").fetchSemanticsNode().boundsInRoot
            val bounds = labels.map { label ->
                compose.onNodeWithContentDescription(label).assertIsDisplayed()
                    .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                    .fetchSemanticsNode().boundsInRoot
            }
            assertTrue(information.right <= bounds.first().left)
            bounds.zipWithNext().forEach { (left, right) ->
                assertTrue(left.right <= right.left)
                assertEquals(left.center.y, right.center.y, 2f)
            }
            assertEquals(information.center.y, bounds.first().center.y, 2f)
        }
        compose.onNodeWithContentDescription("Previous").performClick()
        compose.onNodeWithContentDescription("Play").performClick()
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Next").performClick()
        compose.onNodeWithTag("compact_player_information").performClick()
        compose.runOnIdle { assertEquals(listOf("previous", "play", "play", "next", "full"), events) }
        compose.onNodeWithContentDescription("Expand player").performClick()
        compose.onNodeWithTag("copy_track").assertIsDisplayed()
        compose.onNodeWithTag("copy_track").performClick()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("Song • Artist • Album", clipboard.primaryClip?.getItemAt(0)?.text.toString())
        compose.onNodeWithContentDescription("Collapse player").assertIsDisplayed().performClick()
        compose.onNodeWithTag("compact_player_inline").assertIsDisplayed()
        compose.onNodeWithTag("copy_track").assertDoesNotExist()
    }

    @Test fun constrainedPaneOrLargeFontKeepsAllActionsAccessible() {
        val pane = mutableStateOf(240)
        val scale = mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = scale.value)) {
                MyApplicationTheme(allowImageDownloads = false) {
                    Box(Modifier.width(pane.value.dp)) {
                        PlaybackDashboard(
                            currentStation = RadioStation(name = "Station", url = "https://example.org/live"),
                            playbackStatus = PlaybackStatus.PAUSED, volume = 0.5f, isCompact = true,
                            onToggleCompact = {}, onTogglePlay = {}, onStopPlayback = {}, onVolumeChange = {}
                        )
                    }
                }
            }
        }
        fun checkActions() {
            compose.onNodeWithTag("copy_track").assertDoesNotExist()
            listOf("Previous", "Play", "Next", "Expand player").forEach { label ->
                compose.onNodeWithContentDescription(label).assertIsDisplayed()
                    .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            }
        }
        compose.onNodeWithTag("compact_player_stacked").assertIsDisplayed()
        checkActions()
        compose.runOnIdle { pane.value = 360 }
        compose.onNodeWithTag("compact_player_inline").assertIsDisplayed()
        checkActions()
        compose.runOnIdle { scale.value = 1.5f }
        compose.onNodeWithTag("compact_player_stacked").assertIsDisplayed()
        checkActions()
    }
}
