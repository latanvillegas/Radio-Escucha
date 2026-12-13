package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.*
import org.junit.Assert.*
import org.junit.Test

class MusicBrainzMetadataTest {
    private val track = MusicTrack("Canción", "Artista")
    private val recording = MbRecording("id-one", "Cancion", listOf(MbCredit("Artista")),
        listOf(MbRelease("Álbum", "Official"), MbRelease("Album", "Official")))

    @Test fun acceptsExactRecordingAndSingleOfficialAlbum() {
        assertEquals("Álbum", MusicBrainzPolicy.select(track, MbSearch(1, listOf(recording)))?.collectionName)
        assertNull(MusicBrainzPolicy.select(track, MbSearch(1, listOf(recording)))?.artworkUrl100)
    }

    @Test fun rejectsAmbiguousEditionsAndTruncatedSearch() {
        assertNull(MusicBrainzPolicy.select(track, MbSearch(1, listOf(recording.copy(
            releases = recording.releases + MbRelease("Other", "Official"))))))
        assertNull(MusicBrainzPolicy.select(track, MbSearch(2, listOf(recording))))
        assertNull(MusicBrainzPolicy.select(track, MbSearch(2, listOf(recording, recording.copy(id = "different")))))
    }

    @Test fun rejectsWrongVersionArtistAndUnofficialRelease() {
        assertNull(MusicBrainzPolicy.select(track.copy(title = "Canción (Live)"), MbSearch(1, listOf(recording))))
        assertNull(MusicBrainzPolicy.select(track.copy(artist = null), MbSearch(1, listOf(recording))))
        assertNull(MusicBrainzPolicy.select(track.copy(artist = "Someone else"), MbSearch(1, listOf(recording))))
        assertNull(MusicBrainzPolicy.select(track, MbSearch(1, listOf(recording.copy(
            releases = listOf(MbRelease("Bootleg", "Bootleg")))))))
    }

    @Test fun queryEscapesQuotesAndBackslashes() {
        assertEquals("recording:\"A\\\"B\" AND artist:\"C\\\\D\"",
            MusicBrainzPolicy.query(MusicTrack("A\"B", "C\\D")))
    }
}
