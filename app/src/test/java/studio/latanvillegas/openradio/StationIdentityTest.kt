package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.RadioBrowserStationDto
import studio.latanvillegas.openradio.data.IHeartStationDto
import studio.latanvillegas.openradio.data.SomaFmChannelDto
import studio.latanvillegas.openradio.data.FmStreamStationDto
import studio.latanvillegas.openradio.data.StationIdentity
import studio.latanvillegas.openradio.util.PlaybackRequestPolicy
import org.junit.Assert.*
import org.junit.Test

class StationIdentityTest {
    @Test fun mappingsPreserveOriginalProviderIdentifiers() {
        val radio = RadioBrowserStationDto(stationuuid = "uuid-1").toRadioStation()
        val iheart = IHeartStationDto(id = 4294967300L).toRadioStation()
        val soma = SomaFmChannelDto(id = "groovesalad").toRadioStation()
        val fm = FmStreamStationDto(id = 4294967300L).toRadioStation()
        assertEquals("uuid-1", radio.sourceId)
        assertEquals("4294967300", iheart.sourceId)
        assertEquals("groovesalad", soma.sourceId)
        assertEquals("4294967300", fm.sourceId)
        assertNotEquals(StationIdentity.origin(iheart), StationIdentity.origin(fm))
    }

    @Test fun sameSourceKeepsIdentityWhenUrlOrNameChanges() {
        val station = RadioStation(id = 12, name = "Radio", url = "https://example.org/live",
            source = "RadioBrowser", sourceId = "uuid")
        val changed = station.copy(name = "New name", url = "https://example.org/new")
        assertTrue(StationIdentity.same(station, changed))
        assertEquals(PlaybackRequestPolicy.mediaId(station, emptyList()), PlaybackRequestPolicy.mediaId(changed, emptyList()))
        assertFalse(StationIdentity.same(station, station.copy(source = "SomaFM")))
        assertFalse(StationIdentity.same(station, station.copy(source = null, sourceId = null)))
    }

    @Test fun snapshotsAreNeverPresentedAsOriginalProviderIds() {
        val station = RadioStation(name = "Radio", url = "https://example.org/live")
        val snapshot = StationIdentity.fromProvider(station, "FMStream", null)
        assertEquals("snapshot:FMStream", snapshot.source)
        assertEquals(snapshot, StationIdentity.fromProvider(station, "FMStream", null))
        assertFalse(StationIdentity.same(snapshot, StationIdentity.fromProvider(station.copy(url = "https://example.org/new"), "FMStream", null)))
    }
}
