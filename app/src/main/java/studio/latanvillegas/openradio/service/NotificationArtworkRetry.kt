package studio.latanvillegas.openradio.service

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Bounded retries for the current track only; never creates a periodic background task. */
internal suspend fun loadNotificationTrackArtworkWithRetry(
    isCurrent: suspend () -> Boolean,
    load: suspend () -> ByteArray?,
    pause: suspend (Long) -> Unit = { delay(it) }
): ByteArray? {
    repeat(3) { attempt ->
        if (!isCurrent()) return null
        val bytes = try { load() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { null }
        if (!isCurrent()) return null
        if (bytes != null && bytes.isNotEmpty()) return bytes
        if (attempt < 2) pause(750L * (attempt + 1))
    }
    return null
}
