package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.util.PlaybackRequestGeneration
import studio.latanvillegas.openradio.util.PlaybackRequestPolicy
import org.junit.Assert.*
import org.junit.Test

class PlaybackRequestPolicyTest {
    private val saved = RadioStation(id = 12, name = "Local", url = "https://local.example/live")
    private val remote = RadioStation(id = 12, name = "Remote", url = "https://remote.example/live")

    @Test fun selectionErrorsExposeOnlyStableDiagnosticCodes() {
        assertEquals("PLAYER_UNAVAILABLE", PlaybackRequestPolicy.selectionErrorCode(IllegalStateException("PLAYER_UNAVAILABLE")))
        assertEquals("INVALID_STREAM_URL", PlaybackRequestPolicy.selectionErrorCode(IllegalArgumentException("INVALID_STREAM_URL")))
        assertEquals("STREAM_RESOLUTION_FAILED",
            PlaybackRequestPolicy.selectionErrorCode(java.io.IOException("https://example.org/live?secret=private")))
    }

    @Test fun unknownIdsNeverResolveToAnUnrelatedStation() {
        assertNull(PlaybackRequestPolicy.catalogStation("99", listOf(saved)))
        assertNull(PlaybackRequestPolicy.catalogStation("external:12", listOf(saved)))
        assertNull(PlaybackRequestPolicy.catalogStation("0", listOf(saved)))
        assertEquals(saved, PlaybackRequestPolicy.catalogStation("12", listOf(saved)))
    }

    @Test fun collidingRemoteIdsDoNotSelectLocalStations() {
        assertNull(PlaybackRequestPolicy.localMatch(remote, listOf(saved)))
        assertTrue(PlaybackRequestPolicy.mediaId(remote, listOf(saved)).startsWith("external:"))
        assertEquals("12", PlaybackRequestPolicy.mediaId(saved, listOf(saved)))
        assertNotEquals(PlaybackRequestPolicy.mediaId(remote, listOf(saved)),
            PlaybackRequestPolicy.mediaId(remote.copy(url = "https://remote.example/other"), listOf(saved)))
    }

    @Test fun onlyLatestSelectionMayCommitAndCancellationInvalidatesIt() {
        val gate = PlaybackRequestGeneration()
        val old = gate.next()
        val current = gate.next()
        assertFalse(gate.isCurrent(old))
        assertTrue(gate.isCurrent(current))
        gate.next()
        assertFalse(gate.isCurrent(current))
    }

    @Test fun onlyHttpStreamsWithoutEmbeddedCredentialsAreAccepted() {
        assertTrue(PlaybackRequestPolicy.validStreamUrl("http://radio.example:8000/live"))
        assertTrue(PlaybackRequestPolicy.validStreamUrl("https://radio.example/live"))
        for (url in listOf("", "file:///sdcard/music.mp3", "https://", "https://user:pass@radio.example/live", "content://station/12")) {
            assertFalse(url, PlaybackRequestPolicy.validStreamUrl(url))
        }
    }

    @Test fun notificationTransportCannotBrowseOrSelectCatalog() {
        assertTrue(PlaybackRequestPolicy.canBrowse(true, false, false))
        assertTrue(PlaybackRequestPolicy.canBrowse(false, true, false))
        assertFalse(PlaybackRequestPolicy.canBrowse(false, true, true))
        assertFalse(PlaybackRequestPolicy.canSelectCatalog(false, false, true))
        assertFalse(PlaybackRequestPolicy.canSelectCatalog(false, false, false))
        assertTrue(PlaybackRequestPolicy.validSelectionSize(1))
        assertFalse(PlaybackRequestPolicy.validSelectionSize(0))
        assertFalse(PlaybackRequestPolicy.validSelectionSize(51))
    }

    @Test fun browserPaginationIsBoundedWithoutIntegerOverflow() {
        val items = listOf(1, 2, 3, 4, 5)
        assertEquals(listOf(3, 4), PlaybackRequestPolicy.page(items, 1, 2))
        assertEquals(listOf(5), PlaybackRequestPolicy.page(items, 2, 2))
        assertEquals(items, PlaybackRequestPolicy.page(items, 0, Int.MAX_VALUE))
        assertTrue(PlaybackRequestPolicy.page(items, Int.MAX_VALUE, Int.MAX_VALUE).isEmpty())
        assertTrue(PlaybackRequestPolicy.page(items, -1, 2).isEmpty())
    }

    @Test fun customCommandsAreRestrictedToAppAndApprovedNotificationActions() {
        assertFalse(PlaybackRequestPolicy.canConnect(false, false, false))
        assertTrue(PlaybackRequestPolicy.canConnect(false, true, false))
        assertTrue(PlaybackRequestPolicy.canConnect(false, false, true))
        assertTrue(PlaybackRequestPolicy.allowsCustomCommand(true, false, false))
        assertFalse(PlaybackRequestPolicy.allowsCustomCommand(false, false, true))
        assertTrue(PlaybackRequestPolicy.allowsCustomCommand(false, true, true))
        assertFalse(PlaybackRequestPolicy.allowsCustomCommand(false, true, false))
    }
}
