package studio.latanvillegas.openradio

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.FlagSet
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.RadioDatabase
import studio.latanvillegas.openradio.data.RadioRepository
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.service.PlaybackHistoryRecorder
import studio.latanvillegas.openradio.util.playbackItem

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(UnstableApi::class)
class PlaybackHistoryRecorderTest {
    @Test fun savesOnlyTheFirstPlayingEventForEachSelectionAndHonorsPrivacy() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = AdvancedPreferences(context)
        val db = Room.inMemoryDatabaseBuilder(context, RadioDatabase::class.java).build()
        val repository = RadioRepository(db.radioDao(), db.playbackHistoryDao())
        val recorder = PlaybackHistoryRecorder(this, preferences, repository)
        val player = object : ForwardingPlayer(ExoPlayer.Builder(context).build()) {
            var playing = false
            override fun isPlaying() = playing
        }
        suspend fun event(playing: Boolean, flag: Int = Player.EVENT_IS_PLAYING_CHANGED) {
            player.playing = playing
            recorder.onEvents(player, Player.Events(FlagSet.Builder().add(flag).build()))
            coroutineContext.job.children.toList().joinAll()
        }
        val remote = RadioStation(name = "Remote", url = "https://example.org/list.m3u",
            source = "provider", sourceId = "Radio-42", country = "PE", region = "Lima")
        val local = RadioStation(name = "Local", url = "https://example.org/live.mp3",
            source = "local", sourceId = "saved")
        try {
            val id = repository.insert(local)
            player.setMediaItem(remote.playbackItem("external:radio", "https://example.org/temp?token=1", false))
            event(false, Player.EVENT_MEDIA_ITEM_TRANSITION)
            event(false, Player.EVENT_PLAYER_ERROR)
            assertTrue(repository.recentHistory.first().isEmpty())

            event(true)
            val first = repository.recentHistory.first().single()
            assertEquals(remote.url, first.stationUrl)
            assertEquals(remote.sourceId, first.stationSourceId)
            assertEquals(remote.region, first.stationRegion)
            event(false)
            event(true)
            assertEquals(first, repository.recentHistory.first().single())

            // A seamless transition can keep isPlaying true throughout.
            player.setMediaItem(local.copy(id = id.toInt()).playbackItem(id.toString(), local.url, false))
            event(true, Player.EVENT_MEDIA_ITEM_TRANSITION)
            assertEquals(setOf(0L, id), repository.recentHistory.first().map { it.stationId }.toSet())

            preferences.set(SettingKey.HISTORY, "off")
            repository.clearHistory()
            event(true, Player.EVENT_MEDIA_ITEM_TRANSITION)
            preferences.set(SettingKey.HISTORY, "on")
            event(false)
            event(true)
            assertTrue(repository.recentHistory.first().isEmpty())
            event(true, Player.EVENT_MEDIA_ITEM_TRANSITION)
            assertEquals(id, repository.recentHistory.first().single().stationId)
        } finally {
            player.release()
            db.close()
        }
    }
}
