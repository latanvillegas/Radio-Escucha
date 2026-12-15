package studio.latanvillegas.openradio.service

import android.util.Log
import androidx.media3.common.Player
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.RadioRepository
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.util.stationSnapshot

/** Install once on the player that produces audio, never on its MediaController mirror. */
internal class PlaybackHistoryRecorder(
    private val scope: CoroutineScope,
    private val preferences: AdvancedPreferences,
    private val repository: RadioRepository
) : Player.Listener {
    private var started = false
    private val writes = Mutex()

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) started = false
        if (started || !player.isPlaying) return
        val station = player.currentMediaItem?.stationSnapshot() ?: return
        // Consume the first start even if history is disabled. Resuming is the same selection.
        started = true
        scope.launch {
            try {
                writes.withLock {
                    if (preferences.settings.first().enabled(SettingKey.HISTORY)) {
                        repository.insertHistory(station)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                Log.w("PlaybackHistory", "Could not save playback history")
            }
        }
    }
}
