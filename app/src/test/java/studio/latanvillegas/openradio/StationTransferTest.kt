package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.StationTransfer
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream

class StationTransferTest {
    @Test fun inputIsBoundedAndMalformedUtf8IsRejected() {
        assertEquals("[]", StationTransfer.readText(ByteArrayInputStream("[]".toByteArray())))
        assertTrue(runCatching {
            StationTransfer.readText(ByteArrayInputStream(ByteArray(StationTransfer.MAX_BYTES + 1)))
        }.isFailure)
        assertTrue(runCatching {
            StationTransfer.readText(ByteArrayInputStream(byteArrayOf(0xc3.toByte(), 0x28)))
        }.isFailure)
    }

    @Test fun playlistCannotInjectAnAdditionalDirectiveOrStream() {
        val station = RadioStation(name = "Radio\n#EXTINF:-1,Other", url = "https://example.org/live",
            genre = "Rock\"\n", country = "PE\r\n", faviconUrl = "https://example.org/logo.png")
        val (playlist, count) = StationTransfer.playlist(listOf(station,
            station.copy(url = "file:///private/data")))
        assertEquals(1, count)
        val lines = playlist.trimEnd().lines()
        assertEquals(3, lines.size)
        assertEquals("#EXTM3U", lines.first())
        assertEquals("https://example.org/live", lines.last())
        assertFalse(playlist.contains("file:///private/data"))
    }
}
