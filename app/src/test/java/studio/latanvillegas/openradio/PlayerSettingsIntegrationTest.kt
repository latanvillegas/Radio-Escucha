package studio.latanvillegas.openradio

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.session.MediaLibraryService
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.AppIconSize
import studio.latanvillegas.openradio.data.RadioDatabase
import studio.latanvillegas.openradio.data.RadioRepository
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.service.PlaybackService
import studio.latanvillegas.openradio.ui.PlaybackStatus
import studio.latanvillegas.openradio.ui.RadioApp
import studio.latanvillegas.openradio.ui.RadioViewModel
import studio.latanvillegas.openradio.ui.RadioViewModelFactory
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w600dp-h960dp")
class PlayerSettingsIntegrationTest {
    @get:Rule val compose = createComposeRule()

    private fun showPlayer(service: PlaybackService? = null): RadioViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val component = ComponentName(app, PlaybackService::class.java)
        if (service == null) {
            shadowOf(app).declareComponentUnbindable(component)
        } else {
            val intent = Intent(MediaLibraryService.SERVICE_INTERFACE).setComponent(component)
            shadowOf(app).setComponentNameAndServiceForBindService(component, service.onBind(intent))
        }
        val db = RadioDatabase.getDatabase(app)
        val repository = RadioRepository(db.radioDao(), db.playbackHistoryDao())
        val factory = RadioViewModelFactory(app, repository)
        runBlocking {
            val preferences = AdvancedPreferences(app)
            preferences.set(SettingKey.PLAYER_MODE, "compact")
            preferences.set(SettingKey.RECONNECT, "off")
            preferences.set(SettingKey.ARTWORK, "off")
            preferences.set(SettingKey.METADATA, "off")
        }
        lateinit var model: RadioViewModel
        compose.setContent {
            model = viewModel(factory = factory)
            MyApplicationTheme(appIconSize = AppIconSize.GRANDE, allowImageDownloads = false) {
                RadioApp(viewModel = model, onNavigateToSettings = {})
            }
        }
        compose.waitUntil(10_000) { model.advancedSettings.value[SettingKey.PLAYER_MODE] == "compact" }
        return model
    }

    @Test fun tabletUsesSavedModeAndCanToggleInBothDirections() {
        val model = showPlayer()
        compose.runOnIdle {
            model.playStation(RadioStation(name = "Station", url = "https://bad host/private"))
        }
        fun assertControl(label: String) {
            compose.onNodeWithContentDescription(label).assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        val transport = listOf("Previous", "Play", "Next")
        transport.forEach(::assertControl)
        compose.onNodeWithContentDescription("Copy track information").assertDoesNotExist()
        val expand = compose.onNodeWithContentDescription("Expand player")
        expand.assertIsDisplayed().assertWidthIsAtLeast(48.dp).performClick()
        (transport + listOf("Copy track information", "Stop", "Shuffle", "Full screen", "Collapse player")).forEach(::assertControl)
        fun centerY(label: String) = compose.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot.center.y
        assertEquals(centerY("Previous"), centerY("Play"), 1f)
        assertEquals(centerY("Play"), centerY("Next"), 1f)
        compose.onNodeWithContentDescription("Collapse player").assertIsDisplayed().performClick()
        expand.assertIsDisplayed()
        compose.onNodeWithContentDescription("Copy track information").assertDoesNotExist()
    }

    @Test fun invalidUrlAppearsInDiagnosticsEvenBeforeAPlayerAcceptsTheStation() {
        val model = showPlayer()
        compose.runOnIdle {
            model.playStation(RadioStation(name = "Invalid", url = "https://bad host/private"))
        }
        compose.waitUntil(10_000) { model.playbackStatus.value == PlaybackStatus.ERROR }
        assertEquals("INVALID_STREAM_URL", model.diagnostics.value.lastErrorCode)
        compose.runOnIdle {
            model.playStation(RadioStation(name = "New selection", url = "https://127.0.0.1:1/live.mp3"))
            assertNull(model.diagnostics.value.lastErrorCode)
            model.stopPlayback()
        }
    }

    @Test fun stoppingBeforeAudioStartsDoesNotChangeHistory() {
        val model = showPlayer()
        compose.runOnIdle {
            model.playStation(RadioStation(name = "Offline", url = "https://127.0.0.1:1/live.mp3"))
            assertEquals(PlaybackStatus.BUFFERING, model.playbackStatus.value)
            model.stopPlayback()
        }
        compose.waitForIdle()
        val db = RadioDatabase.getDatabase(ApplicationProvider.getApplicationContext<Application>())
        val history = runBlocking { db.playbackHistoryDao().getRecentHistory().first() }
        assertTrue("An unplayed stream was saved", history.isEmpty())
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    @Test fun aFailedSkipFromTheServiceReportsOnlyTheErrorCode() {
        val lifecycle = Robolectric.buildService(PlaybackService::class.java).create()
        try {
            val service = lifecycle.get()
            val db = RadioDatabase.getDatabase(service)
            runBlocking {
                db.radioDao().insertStation(RadioStation(name = "! Invalid", url = "https://bad host/private", isCustom = true))
            }
            val model = showPlayer(service)
            compose.waitUntil(5_000) {
                shadowOf(Looper.getMainLooper()).idle()
                service.sessions.any { session ->
                    session.connectedControllers.any {
                        it.uid == service.applicationInfo.uid && !session.isMediaNotificationController(it)
                    }
                }
            }
            compose.runOnIdle { service.sessions.single().player.seekToNext() }
            compose.waitUntil(5_000) {
                shadowOf(Looper.getMainLooper()).idle()
                model.diagnostics.value.lastErrorCode != null
            }
            assertEquals("INVALID_STREAM_URL", model.diagnostics.value.lastErrorCode)
            assertTrue(runBlocking { db.playbackHistoryDao().getRecentHistory().first().isEmpty() })
        } finally {
            lifecycle.destroy()
        }
    }
}
