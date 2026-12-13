package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.ITunesSongResult
import studio.latanvillegas.openradio.data.MusicMetadata
import studio.latanvillegas.openradio.data.MusicMetadataState
import studio.latanvillegas.openradio.data.MusicTrack
import studio.latanvillegas.openradio.data.TrackEvent
import org.junit.Assert.*
import org.junit.Test

class MusicMetadataTest {
    private fun event(title: String?, artist: String? = null, album: String? = null, artwork: String? = null) =
        MusicMetadata.parse(title, artist, album, artwork, "Radio Example", "Rock", "https://radio.example/logo.png")

    private val original = MusicTrack("Canción", "Artista", "Álbum original")
    private val verified = ITunesSongResult("Canción", "Artista", "Álbum original", "https://example.org/100x100bb.jpg")

    @Test fun streamFieldsTakePriorityAndVersionIsNotDiscarded() {
        assertEquals(TrackEvent.Track(MusicTrack("Song - Live [Remix]", "Artist", "Official album")),
            event("Now Playing: Artist - Song - Live [Remix]", "Artist", "Official album"))
        assertEquals(TrackEvent.Track(MusicTrack("Song / Part II", "Artist")),
            event("Song / Part II", "Artist"))
        assertEquals(TrackEvent.Track(MusicTrack("Song", "Artist")), event("Artist – Song"))
        assertEquals(TrackEvent.Track(MusicTrack("Song [Live]", "Artist")), event("Song [Live]", "Artist"))
        assertEquals(TrackEvent.Ignore, event(null))
        assertEquals(TrackEvent.Clear, event("Radio Example"))
        assertEquals(TrackEvent.Clear, event("UNKNOWN"))
        assertEquals(TrackEvent.Track(MusicTrack("Song")), event("Song", "Rock", "Radio Example", "https://radio.example/logo.png"))
    }

    @Test fun lateArtistFillsTitleOnlyStreamBeforeAlbumArrives() {
        val state = MusicMetadataState()
        state.accept(TrackEvent.Track(MusicTrack("Song")))
        assertTrue(state.acceptSupplementalMetadata(event("Song", "Artist", null)))
        assertEquals(MusicTrack("Song", "Artist"), state.visible)
        assertTrue(state.acceptSupplementalMetadata(event("Song", "Artist", "Album")))
        assertEquals(MusicTrack("Song", "Artist", "Album"), state.visible)
    }

    @Test fun lateAlbumUpdatesOnlyTheCurrentRecording() {
        val state = MusicMetadataState()
        val raw = MusicTrack("Matame", "María Conchita Alonso")
        assertTrue(state.accept(TrackEvent.Track(raw)))
        val previous = state.generation
        assertFalse(state.acceptSupplementalMetadata(event("Other", raw.artist, "Wrong album")))
        assertFalse(state.acceptSupplementalMetadata(event(raw.title, "Other artist", "Wrong album")))
        assertTrue(state.acceptSupplementalMetadata(event(raw.title, raw.artist, "Album from stream")))
        assertEquals(raw.copy(album = "Album from stream"), state.visible)
        assertFalse(state.acceptSupplementalMetadata(event(raw.title, raw.artist, "Other album")))
        assertFalse(state.applyResolved(previous, raw.copy(album = "Old response"), true))
        state.reset()
        assertFalse(state.acceptSupplementalMetadata(event(raw.title, raw.artist, "Album from stream")))
    }

    @Test fun explicitAlbumLabelAndCatalogConfirmedLegacySuffixDoNotChangeTitle() {
        assertEquals(TrackEvent.Track(MusicTrack("Song [Album: Record]", "Artist", "Record")),
            event("Song [Album: Record]", "Artist"))
        val combined = MusicTrack("Song - Record", "Artist")
        val bracket = MusicTrack("Song [Record]", "Artist")
        val result = ITunesSongResult("Song", "Artist", "Record", null)
        for (track in listOf(combined, bracket)) {
            val match = MusicMetadata.confirmAlbumHint(track, listOf(result))!!
            assertEquals(track.copy(album = "Record"), MusicMetadata.merge(track, match, false))
            assertNull(MusicMetadata.confirmAlbumHint(track, listOf(result.copy(collectionName = "Other"))))
        }
        assertNull(MusicMetadata.confirmAlbumHint(MusicTrack("Song [Live]", "Artist"), listOf(result)))
    }

    @Test fun compatibleTypographyAndMissingAlbumResultsDoNotHideValidAlbum() {
        val track = MusicTrack("Don't Go – Live", "Artist")
        val result = ITunesSongResult("Don’t Go - Live", "Artist", "Live album", null)
        assertEquals(result, MusicMetadata.select(track, listOf(result.copy(collectionName = null), result)))
        assertNull(MusicMetadata.select(track, listOf(result.copy(trackName = "Don't Go"))))
        assertEquals(TrackEvent.Track(MusicTrack("Song", "Artist")), event("Artist / Song"))
        assertEquals(TrackEvent.Track(MusicTrack("Song / Part II", "Artist")), event("Song / Part II", "Artist"))
    }

    @Test fun wrongFirstResultDoesNotWinAndOriginalAlbumIsPreserved() {
        val wrong = ITunesSongResult("Canción", "Other artist", "Other album", "https://example.org/wrong.jpg")
        assertEquals(verified, MusicMetadata.select(original, listOf(wrong, verified)))
        assertNull(MusicMetadata.select(original, listOf(verified.copy(collectionName = "Compilation"))))
        val merged = MusicMetadata.merge(original, verified, true)
        assertEquals("Álbum original", merged.album)
        assertEquals("Artista", merged.artist)
        assertEquals("https://example.org/600x600bb.jpg", merged.artwork)
        assertEquals(original.copy(artwork = "https://radio.example/cover.png"),
            MusicMetadata.merge(original.copy(artwork = "https://radio.example/cover.png"), verified, true))
    }

    @Test fun lookupNeedsBothFieldsAndUsesRelevantMatchingAlbum() {
        assertNull(MusicMetadata.select(original.copy(artist = null), listOf(verified)))
        assertNull(MusicMetadata.select(original.copy(title = "Canción [Live]"), listOf(verified)))
        val other = verified.copy(collectionName = "Other", artworkUrl100 = "https://example.org/other.jpg")
        assertEquals(verified, MusicMetadata.select(original.copy(album = null), listOf(verified, other)))
        assertEquals(other, MusicMetadata.select(original.copy(album = null), listOf(other, verified)))
        assertEquals(verified, MusicMetadata.select(original, listOf(other, verified)))
        val sameAlbum = verified.copy(artworkUrl100 = "https://example.org/other.jpg")
        assertEquals(verified.artworkUrl100, MusicMetadata.select(original, listOf(verified, sameAlbum))?.artworkUrl100)
        assertNull(MusicMetadata.merge(original, verified, false).artwork)
    }

    @Test fun albumOnlyFallbackNeverReplacesTitleArtistOrArtwork() {
        val raw = MusicTrack("Mátame", "María Conchita Alonso")
        val wrong = ITunesSongResult("Another song", raw.artist, "Wrong album", "https://example.org/wrong.jpg")
        val match = ITunesSongResult("Matame", "Maria Conchita Alonso feat. Guest", "Catalog album", "https://example.org/cover.jpg")
        val album = MusicMetadata.rankedAlbum(raw, listOf(wrong, match))
        assertEquals("Catalog album", album)
        val result = studio.latanvillegas.openradio.data.CatalogMusicResult(null, album)
        assertEquals(raw.copy(album = album), result.applyTo(raw, true))
        assertEquals(raw.copy(album = "Stream album"), result.applyTo(raw.copy(album = "Stream album"), true))
        assertNull(MusicMetadata.rankedAlbum(raw, listOf(wrong, match.copy(artistName = "Other artist"))))
        assertEquals("Catalog album", MusicMetadata.rankedAlbum(raw.copy(artist = null), listOf(match)))
    }

    @Test fun mainRankedFallbackRecoversAlbumWithoutExactCatalogStrings() {
        val raw = MusicTrack("Mátame (versión radio)", "María Conchita Alonso")
        val result = ITunesSongResult("Matame", "Maria Conchita Alonso", "Ranked album", "https://example.org/cover.jpg")
        assertNull(MusicMetadata.select(raw, listOf(result)))
        assertNull(MusicMetadata.rankedAlbum(raw, listOf(result)))
        val album = MusicMetadata.mainRankedAlbum(raw, listOf(result))
        assertEquals("Ranked album", album)
        val fallback = studio.latanvillegas.openradio.data.CatalogMusicResult(null, album)
        assertEquals(raw.copy(album = album), fallback.applyTo(raw, true))
        assertEquals(raw.copy(album = "Stream album"), fallback.applyTo(raw.copy(album = "Stream album"), true))
        val state = MusicMetadataState()
        state.accept(TrackEvent.Track(raw))
        assertTrue(state.applyResolved(state.generation, fallback.applyTo(raw, true), true))
        assertEquals("Ranked album", state.visible?.album)
        assertEquals(raw.title, state.visible?.title)
        assertEquals(raw.artist, state.visible?.artist)
    }

    @Test fun mainRankedAlbumAndCoverAreFromTheSameRelease() {
        val raw = MusicTrack("Cambio Mi Corazón", "Grupo 5")
        val live = ITunesSongResult("Cambio Mi Corazón (En Vivo)", "Grupo 5", "50 Aniversario desde el Estadio San Marcos",
            "https://is1-ssl.mzstatic.com/image/100x100bb.jpg")
        val studio = ITunesSongResult(raw.title, raw.artist, "Llorar Llorar",
            "https://is2-ssl.mzstatic.com/image/100x100bb.jpg")
        val result = MusicMetadata.mainRankedResult(raw, listOf(live, studio))!!
        assertEquals(raw.copy(album = live.collectionName, artwork = "https://is1-ssl.mzstatic.com/image/600x600bb.jpg"),
            result.applyTo(raw, true))
        assertNull(result.applyTo(raw, false).artwork)
        assertEquals(raw.copy(album = studio.collectionName), result.applyTo(raw.copy(album = studio.collectionName), true))
        val known = raw.copy(album = studio.collectionName)
        assertEquals("https://is2-ssl.mzstatic.com/image/600x600bb.jpg",
            MusicMetadata.mainRankedResult(known, listOf(live, studio))!!.applyTo(known, true).artwork)
        val state = MusicMetadataState()
        state.accept(TrackEvent.Track(raw))
        assertTrue(state.applyResolved(state.generation, result.applyTo(raw, true), true))
        assertEquals(result.applyTo(raw, true), state.visible)
        state.accept(TrackEvent.Track(raw.copy(artist = null)))
        assertEquals(live.collectionName, state.visible?.album)
        assertEquals("https://is1-ssl.mzstatic.com/image/600x600bb.jpg", state.visible?.artwork)
        state.accept(TrackEvent.Track(MusicTrack("Next", raw.artist)))
        assertNull(state.visible?.artwork)
    }

    @Test fun repeatedIncompleteMetadataRetainsAlbumUntilRealTrackChange() {
        val state = MusicMetadataState()
        val raw = original.copy(album = null)
        assertTrue(state.accept(TrackEvent.Track(raw)))
        assertTrue(state.enrich(state.generation, verified, true))
        assertTrue(state.accept(TrackEvent.Track(raw.copy(artist = null))))
        assertEquals(original.album, state.visible?.album)
        state.applyResolved(state.generation, raw.copy(artist = null), true)
        assertEquals(original.album, state.visible?.album)
        assertTrue(state.accept(TrackEvent.Track(raw)))
        assertEquals(original.album, state.visible?.album)
        assertTrue(state.accept(TrackEvent.Track(raw.copy(artist = "Different artist"))))
        assertNull(state.visible?.album)
        state.accept(TrackEvent.Track(original))
        state.accept(TrackEvent.Track(MusicTrack("Different song", original.artist)))
        assertNull(state.visible?.album)
    }

    @Test fun newSongClearsAlbumAndArtworkAndOldResponseCannotReturn() {
        val state = MusicMetadataState()
        assertTrue(state.accept(TrackEvent.Track(original)))
        val first = state.generation
        assertTrue(state.enrich(first, verified, true))
        assertNotNull(state.visible?.artwork)
        assertFalse(state.accept(TrackEvent.Track(original.copy(album = null))))
        assertTrue(state.accept(TrackEvent.Track(MusicTrack("New", "Other"))))
        assertNull(state.visible?.album)
        assertNull(state.visible?.artwork)
        assertFalse(state.enrich(first, verified, true))
        assertTrue(state.accept(TrackEvent.Track(original)))
        assertFalse(state.enrich(first, verified, true))
    }

    @Test fun stationChangeAndDisabledLookupInvalidateEvenIdenticalTracks() {
        val state = MusicMetadataState()
        state.accept(TrackEvent.Track(original.copy(album = null)))
        val previous = state.generation
        assertTrue(state.enrich(previous, verified, true))
        assertTrue(state.discardEnrichment())
        assertNull(state.visible?.album)
        assertFalse(state.enrich(previous, verified, true))
        state.reset()
        state.accept(TrackEvent.Track(original))
        assertFalse(state.enrich(previous, verified, true))
        assertTrue(state.accept(TrackEvent.Clear))
        assertNull(state.visible)
    }
}
