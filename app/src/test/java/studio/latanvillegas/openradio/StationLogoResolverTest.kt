package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StationLogoResolverTest {
    private val identity = StationLogoIdentity("Radio Uno", "https://shared.example/uno", "OpenRadioCurated", "1")
    private val radio = RadioBrowserStationDto(stationuuid = "uuid-one", name = "Radio Uno",
        url = identity.stream, favicon = "https://radio.example/logo.png")

    @Test fun matchesExactStationNotSharedHostOrSameName() {
        assertEquals(radio.favicon, StationLogoMatch.choose(identity, listOf(radio)))
        assertNull(StationLogoMatch.choose(identity, listOf(radio.copy(url = "https://shared.example/dos"))))
        assertNull(StationLogoMatch.choose(identity, listOf(radio.copy(name = "Radio Dos"))))
        assertEquals(radio.favicon, StationLogoMatch.choose(identity, listOf(radio, radio.copy(stationuuid = "uuid-two"))))
        assertNull(StationLogoMatch.choose(identity, listOf(radio, radio.copy(stationuuid = "uuid-two",
            favicon = "https://other.example/logo.png"))))
    }

    @Test fun publicLogoFallbackDoesNotDependOnStreamMountOrToken() {
        val root = identity.copy(stream = "https://radio.example/")
        assertTrue(StationLogoMatch.eligible(root))
        assertEquals(radio.favicon, StationLogoMatch.choose(root, listOf(radio.copy(url = "http://radio.example"))))
        val token = identity.copy(stream = "https://radio.example/stream?token=secret")
        assertTrue(StationLogoMatch.publicCatalog(token))
        assertFalse(StationLogoMatch.eligible(token))
        assertFalse(StationLogoMatch.publicCatalog(identity.copy(source = "local")))
    }

    @Test fun directoryEntryWithoutArtworkCanUseVerifiedDuplicate() {
        val rb = identity.copy(source = "RadioBrowser", sourceId = radio.stationuuid)
        val missing = radio.copy(favicon = "")
        val duplicate = radio.copy(stationuuid = "other-id")
        assertEquals(radio.favicon, StationLogoMatch.choose(rb, listOf(missing, duplicate)))
        assertNull(StationLogoMatch.choose(rb, listOf(missing, duplicate.copy(url = identity.stream + "2"))))
    }

    @Test fun sameDirectoryIdCanRecoverMovedStream() {
        val rb = identity.copy(source = "RadioBrowser", sourceId = "uuid-one")
        assertEquals(radio.favicon, StationLogoMatch.choose(rb, listOf(radio.copy(url = "https://other.example/new"))))
    }

    @Test fun localAndCredentialBearingStationsAreNotQueried() {
        assertFalse(StationLogoMatch.eligible(identity.copy(source = "local")))
        assertFalse(StationLogoMatch.eligible(identity.copy(source = null)))
        assertFalse(StationLogoMatch.eligible(identity.copy(stream = "https://shared.example/uno?token=secret")))
        assertFalse(StationLogoMatch.eligible(identity.copy(stream = "https://u:p@shared.example/uno")))
        assertFalse(StationLogoMatch.eligible(identity.copy(source = "SomaFM")))
    }

    @Test fun rejectsKnownGenericAvatarAndHtml() {
        assertNull(StationLogoMatch.choose(identity, listOf(radio.copy(
            favicon = "https://a1.sndcdn.com/images/default_avatar_large.png"))))
        assertNull(StationLogoMatch.choose(identity, listOf(radio.copy(favicon = "https://radio.example/index.html"))))
    }
}
