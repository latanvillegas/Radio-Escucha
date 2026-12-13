package studio.latanvillegas.openradio

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.Density
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.ui.PlaybackStatus
import studio.latanvillegas.openradio.ui.components.FullPlayerScreen
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme
import studio.latanvillegas.openradio.util.ConnectivityObserver
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w600dp-h960dp")
class FullPlayerLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun largeTextDoesNotPackFullPlayerAtTopOfTablet() {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.3f)) {
                MyApplicationTheme(allowImageDownloads = false) {
                    FullPlayerScreen(
                        currentStation = RadioStation(name = "Radio Santa Lucia", url = "https://example.org/live"),
                        currentTrackTitle = "Recuerdos", currentTrackArtist = "Puro Sentimiento",
                        currentTrackAlbum = "Dias Felices", currentTrackArtworkUrl = null,
                        playbackStatus = PlaybackStatus.PAUSED, volume = 1f, sleepSecondsLeft = null,
                        networkStatus = ConnectivityObserver.Status.Available, isFavorite = false,
                        onToggleFavorite = {}, onTogglePlay = {}, onStopPlayback = {},
                        onPreviousStation = {}, onNextStation = {}, onRandomStation = {},
                        onVolumeChange = {}, onOpenSleepTimer = {}, onShare = {}, onDismiss = {}
                    )
                }
            }
        }
        val viewport = compose.onNodeWithTag("full_player_viewport").fetchSemanticsNode().boundsInRoot
        val controls = compose.onNodeWithTag("full_player_transport").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Transport controls should use the lower part of the available viewport",
            controls.bottom >= viewport.top + viewport.height * 0.80f)
    }
}
