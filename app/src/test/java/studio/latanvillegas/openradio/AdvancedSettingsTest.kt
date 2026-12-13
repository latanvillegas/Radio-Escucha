package studio.latanvillegas.openradio

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.data.RadioDatabase
import studio.latanvillegas.openradio.data.RadioRepository
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.data.ThemePreferences
import studio.latanvillegas.openradio.ui.audioOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdvancedSettingsTest {
    @Test
    fun resetPreservesLibraryAndRestoresPreferenceDefaults() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = AdvancedPreferences(context)
        val theme = ThemePreferences(context)
        val db = Room.inMemoryDatabaseBuilder(context, RadioDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo = RadioRepository(db.radioDao(), db.playbackHistoryDao())
            val station = RadioStation(name = "Favorite", url = "https://example.org/radio", isFavorite = true, isPinned = true, isCustom = true)
            val id = repo.insert(station)
            repo.insertHistory(station.copy(id = id.toInt()))
            preferences.set(SettingKey.RECONNECT, "off")
            preferences.set(SettingKey.DENSITY, "compact")
            theme.setTheme(AppTheme.PAPER_MODERN)
            assertEquals("compact", preferences.settings.first()[SettingKey.DENSITY])
            preferences.reset()
            for (key in SettingKey.entries) assertEquals(key.defaultValue, preferences.settings.first()[key])
            assertEquals(AppTheme.COSMICO, theme.themeFlow.first())
            assertTrue(repo.getStationById(id)!!.isPinned)
            assertTrue(repo.getStationById(id)!!.isFavorite)
            assertTrue(repo.getStationById(id)!!.isCustom)
            assertEquals(1, repo.recentHistory.first().size)
        } finally {
            preferences.reset()
            db.close()
        }
    }

    @Test
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    fun diagnosticsExposeOnlySupportedAudioTracksAndRealBitrates() {
        fun format(mime: String, bitrate: Int) = Format.Builder().setSampleMimeType(mime).setAverageBitrate(bitrate).build()
        val audio = Tracks.Group(TrackGroup("audio", format("audio/mp4a-latm", 64000), format("audio/mp4a-latm", 128000), format("audio/mp4a-latm", 320000)), true,
            intArrayOf(C.FORMAT_HANDLED, C.FORMAT_HANDLED, C.FORMAT_UNSUPPORTED_TYPE), booleanArrayOf(true, false, false))
        val video = Tracks.Group(TrackGroup("video", format("video/avc", 500000)), false,
            intArrayOf(C.FORMAT_HANDLED), booleanArrayOf(true))
        val options = audioOptions(Tracks(listOf(audio, video)))
        assertEquals(listOf(64000, 128000), options.map { it.bitrate })
        assertEquals(1, options.count { it.selected })
        assertTrue(audioOptions(Tracks.EMPTY).isEmpty())
    }
}
