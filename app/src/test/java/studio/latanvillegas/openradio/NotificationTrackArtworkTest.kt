package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.service.NotificationTrackArtwork
import org.junit.Assert.*
import org.junit.Test

class NotificationTrackArtworkTest {
    @Test fun coverIsClearedOnChangeAndLateResultsCannotOverwriteCurrentCover() {
        val state = NotificationTrackArtwork()
        assertTrue(state.select(1, "cover-a"))
        val a = state.request!!
        assertTrue(state.complete(a, byteArrayOf(1)))
        assertArrayEquals(byteArrayOf(1), state.bytes)
        assertFalse(state.select(1, "cover-a"))
        assertTrue(state.select(1, "cover-b"))
        val b = state.request!!
        assertNull(state.bytes)
        assertFalse(state.complete(a, byteArrayOf(2)))
        assertTrue(state.complete(b, byteArrayOf(3)))
        assertTrue(state.select(1, "cover-a"))
        assertFalse(state.complete(a, byteArrayOf(4)))
        assertTrue(state.complete(state.request!!, byteArrayOf(5)))
        assertTrue(state.select(2, "cover-a"))
        assertNull(state.bytes)
        val next = state.request!!
        assertTrue(state.select(2, null))
        assertFalse(state.complete(next, byteArrayOf(6)))
        assertNull(state.bytes)
    }
}
