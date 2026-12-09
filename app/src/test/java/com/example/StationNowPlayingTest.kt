package com.example

import com.example.data.*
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
