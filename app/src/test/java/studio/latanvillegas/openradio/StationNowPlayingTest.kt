package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StationNowPlayingTest {
    private val station = StationLogoIdentity("Radio One", "https://radio.example/listen/one/radio.mp3",
        "RadioBrowser", "uuid-one")
    private val endpoint = checkNotNull(StationNowPlayingPolicy.endpoint(station))

    private fun json() = JSONObject("""{
        "is_online":true,
        "station":{"shortcode":"one","listen_url":"https://radio.example/listen/one/radio.mp3"},
        "now_playing":{"played_at":1000,"duration":180,
            "song":{"title":"Song","artist":"Artist","album":"Album"}}
        }""")

    @Test fun routeRequiresPublicCatalogAndCanonicalHttpsMount() {
        assertEquals("https://radio.example/api/nowplaying/one", endpoint.url)
        assertNull(StationNowPlayingPolicy.endpoint(station.copy(source = "local")))
        assertNull(StationNowPlayingPolicy.endpoint(station.copy(source = "SomaFM")))
        assertNull(StationNowPlayingPolicy.endpoint(station.copy(stream = station.stream + "?token=secret")))
        assertNull(StationNowPlayingPolicy.endpoint(station.copy(stream = "http://radio.example/listen/one/radio.mp3")))
        assertNull(StationNowPlayingPolicy.endpoint(station.copy(stream = "https://u:p@radio.example/listen/one/radio.mp3")))
        assertNull(StationNowPlayingPolicy.endpoint(station.copy(stream = "https://radio.example/live")))
    }

    @Test fun rejectsExpiredOfflineOrWrongStation() {
        assertEquals(MusicTrack("Song","Artist","Album"),
            StationNowPlayingPolicy.parse(endpoint, station, json(), 1100)?.track)
        assertNull(StationNowPlayingPolicy.parse(endpoint, station, json(), 1180))
        assertNull(StationNowPlayingPolicy.parse(endpoint, station, json(), 999))
        assertNull(StationNowPlayingPolicy.parse(endpoint, station, json().put("is_online", false), 1100))
        val wrong = json()
        wrong.getJSONObject("station").put("listen_url", "https://radio.example/listen/two/radio.mp3")
        assertNull(StationNowPlayingPolicy.parse(endpoint, station, wrong, 1100))
    }

    @Test fun fillsMissingFieldsWithoutReplacingStreamIdentity() {
        val original = MusicTrack("Song")
        val other = MusicTrack("Song","Artist","Album")
        assertEquals(other, StationNowPlayingPolicy.merge(original, other))
        assertEquals(original, StationNowPlayingPolicy.merge(original, other.copy(title = "New song")))
        val authoritative = original.copy(artist = "Other")
        assertEquals(authoritative, StationNowPlayingPolicy.merge(authoritative, other))
    }

    @Test fun rejectsPrivateAndLocalAddresses() {
        for (ip in listOf("127.0.0.1","10.1.2.3","192.168.1.1","169.254.169.254",
            "100.64.0.1","::1","fc00::1","fe80::1"))
            assertFalse(ip, StationNowPlayingPolicy.publicAddress(InetAddress.getByName(ip)))
        assertTrue(StationNowPlayingPolicy.publicAddress(InetAddress.getByName("8.8.8.8")))
    }

    @Test fun verifiedFeedCanPopulateAllFieldsWithoutStreamTitle() {
        val state = MusicMetadataState()
        val snapshot = checkNotNull(StationNowPlayingPolicy.parse(endpoint, station, json(), 1100))
        assertTrue(state.applyStationSnapshot(state.generation, snapshot.track, false))
        assertEquals(MusicTrack("Song","Artist","Album"), state.visible)
        assertNull(state.original)
        assertFalse(state.accept(TrackEvent.Ignore))
        assertFalse(state.accept(TrackEvent.Clear))
        assertEquals(snapshot.track, state.visible)
    }

    @Test fun newFeedSongReplacesOldFeedAndExpiryClearsIt() {
        val state = MusicMetadataState()
        val generation = state.generation
        assertTrue(state.applyStationSnapshot(generation, MusicTrack("First","Artist","Old"), false))
        assertTrue(state.applyStationSnapshot(generation, MusicTrack("Second","Artist"), false))
        assertNull(state.visible?.album)
        assertTrue(state.applyStationSnapshot(generation, null, false))
        assertNull(state.visible)
    }

    @Test fun authoritativeStreamImmediatelyWinsEvenWithSameTitle() {
        val state = MusicMetadataState()
        val generation = state.generation
        assertTrue(state.applyStationSnapshot(generation, MusicTrack("Song","Feed artist","Feed album"), false))
        val stream = MusicTrack("Song","Stream artist")
        assertTrue(state.accept(TrackEvent.Track(stream)))
        assertEquals(stream, state.visible)
        assertFalse(state.applyStationSnapshot(generation, MusicTrack("Late","Artist"), false))
        assertFalse(state.applyStationSnapshot(state.generation, null, false))
        assertEquals(stream, state.visible)
    }

    @Test fun invalidationAndImagePolicyApplyToFeedOnlyTrack() {
        val state = MusicMetadataState()
        val generation = state.generation
        val track = MusicTrack("Song","Artist",artwork = "https://example.org/cover.png")
        assertTrue(state.applyStationSnapshot(generation, track, false))
        assertNull(state.visible?.artwork)
        assertTrue(state.discardEnrichment())
        assertNull(state.visible)
        assertFalse(state.applyStationSnapshot(generation, track, true))
        val current = state.generation
        assertFalse(state.applyStationSnapshot(current, MusicTrack("Song"), false))
        assertTrue(state.applyStationSnapshot(current, track, true))
        state.reset()
        assertFalse(state.applyStationSnapshot(current, track, true))
        assertNull(state.visible)
    }

    @Test fun refreshIntervalNeverExceedsRemainingSongLifetime() {
        val snapshot = checkNotNull(StationNowPlayingPolicy.parse(endpoint, station, json(), 1100))
        assertEquals(30_000L, snapshot.nextPollDelay(1_100_000L))
        assertEquals(250L, snapshot.nextPollDelay(1_179_750L))
        assertEquals(0L, snapshot.remainingMillis(1_180_000L))
    }

    @Test fun obsoleteOrConflictingResultsCannotBePublished() {
        val state = MusicMetadataState()
        state.accept(TrackEvent.Track(MusicTrack("Song")))
        val generation = state.generation
        assertTrue(state.applyResolved(generation, MusicTrack("Song","Artist","Album"), false))
        assertNull(state.original?.artist)
        state.discardEnrichment()
        assertNull(state.visible?.artist)
        assertFalse(state.applyResolved(generation, MusicTrack("Song","Artist","Album"), false))
        state.accept(TrackEvent.Track(MusicTrack("Other")))
        assertFalse(state.applyResolved(state.generation, MusicTrack("Song","Artist","Album"), false))
    }
}
