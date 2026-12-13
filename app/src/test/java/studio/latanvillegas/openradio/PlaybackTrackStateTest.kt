package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.MusicTrack
import studio.latanvillegas.openradio.data.PlaybackTrackState
import studio.latanvillegas.openradio.data.ServiceTrackSnapshot
import org.junit.Assert.*
import org.junit.Test

class PlaybackTrackStateTest {
    @Test fun lastTrackIsReplayableWithoutAnotherMediaEvent() {
        try {
            val track = MusicTrack("Matame", "María Conchita Alonso")
            PlaybackTrackState.publish("49", track)
            assertEquals(track, PlaybackTrackState.snapshots.value?.track)
            assertEquals(track, PlaybackTrackState.matching(PlaybackTrackState.snapshots.value, "49", "49", true)?.track)
            PlaybackTrackState.publish("49", track.copy(album = "Verified album"))
            assertEquals("Verified album", PlaybackTrackState.snapshots.value?.track?.album)
        } finally { PlaybackTrackState.clear() }
    }

    @Test fun differentStationAndInactivePlaybackRejectStaleSnapshot() {
        val snapshot = ServiceTrackSnapshot("49", MusicTrack("Song", "Artist"))
        assertNull(PlaybackTrackState.matching(snapshot, "50", "49", true))
        assertNull(PlaybackTrackState.matching(snapshot, "50", "50", true))
        assertNull(PlaybackTrackState.matching(snapshot, "49", "49", false))
        assertNull(PlaybackTrackState.matching(snapshot, null, "49", true))
        assertEquals(snapshot, PlaybackTrackState.matching(snapshot, "49", "49", true))
    }

    @Test fun clearForSameStationIsAnExplicitSnapshot() {
        try {
            PlaybackTrackState.publish("49", MusicTrack("Song", "Artist"))
            PlaybackTrackState.publish("49", null)
            val snapshot = PlaybackTrackState.matching(PlaybackTrackState.snapshots.value, "49", "49", true)
            assertNotNull(snapshot)
            assertNull(snapshot?.track)
            PlaybackTrackState.clear()
            assertNull(PlaybackTrackState.snapshots.value)
        } finally { PlaybackTrackState.clear() }
    }
}
