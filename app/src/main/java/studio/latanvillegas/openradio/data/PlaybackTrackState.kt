package studio.latanvillegas.openradio.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Replayable, in-process state for OpenRadio's service and own UI (same Android process).
 * MediaSession remains the transport for system/external clients. The UI never has to
 * wait for a second ICY event or depend on delivery of a custom MediaMetadata callback.
 */
internal data class ServiceTrackSnapshot(val mediaId: String, val track: MusicTrack?)

internal object PlaybackTrackState {
    private val mutable = MutableStateFlow<ServiceTrackSnapshot?>(null)
    val snapshots = mutable.asStateFlow()

    fun publish(mediaId: String?, track: MusicTrack?) {
        mutable.value = mediaId?.let { ServiceTrackSnapshot(it, track) }
    }

    fun clear() { mutable.value = null }

    fun matching(snapshot: ServiceTrackSnapshot?, selectedId: String?, currentId: String?,
                 active: Boolean): ServiceTrackSnapshot? =
        snapshot?.takeIf { active && selectedId != null && selectedId == currentId && it.mediaId == currentId }
}
