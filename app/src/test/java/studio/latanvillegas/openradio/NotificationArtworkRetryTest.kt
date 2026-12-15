package studio.latanvillegas.openradio

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import studio.latanvillegas.openradio.service.loadNotificationTrackArtworkWithRetry

class NotificationArtworkRetryTest {
    @Test fun failedArtworkCanRecoverAndRetriesAreBounded() = runBlocking {
        var loads = 0
        val waits = mutableListOf<Long>()
        val result = loadNotificationTrackArtworkWithRetry({ true }, {
            when (++loads) { 1 -> null; 2 -> byteArrayOf(); else -> byteArrayOf(7) }
        }, { waits.add(it) })
        assertArrayEquals(byteArrayOf(7), result)
        assertEquals(3, loads)
        assertEquals(listOf(750L, 1500L), waits)
        loads = 0
        assertNull(loadNotificationTrackArtworkWithRetry({ true }, { loads++; null }, {}))
        assertEquals(3, loads)
    }

    @Test fun obsoleteTrackAndCancellationDoNotPublish() = runBlocking {
        var current = true
        var loads = 0
        val result = loadNotificationTrackArtworkWithRetry({ current }, {
            loads++; current = false; byteArrayOf(9)
        }, { fail("Obsolete request must not retry") })
        assertNull(result)
        assertEquals(1, loads)
        try {
            loadNotificationTrackArtworkWithRetry({ true }, { throw CancellationException() }, {})
            fail("Cancellation must propagate")
        } catch (_: CancellationException) { }
    }

    @Test fun immediateSuccessAndDisabledImagesNeverRetry() = runBlocking {
        var loads = 0
        assertArrayEquals(byteArrayOf(1), loadNotificationTrackArtworkWithRetry(
            { true }, { loads++; byteArrayOf(1) }, { fail("Unexpected retry") }))
        assertEquals(1, loads)
        assertNull(loadNotificationTrackArtworkWithRetry(
            { false }, { fail("Images disabled"); null }, { fail("Unexpected retry") }))
    }
}
