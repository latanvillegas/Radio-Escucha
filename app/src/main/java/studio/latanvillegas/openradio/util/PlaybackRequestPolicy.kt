package studio.latanvillegas.openradio.util

import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.StationIdentity
import java.net.URI

/** Main-thread generation guard: only the latest selection may commit a resolved stream. */
internal class PlaybackRequestGeneration {
    private var generation = 0L
    fun next(): Long = ++generation
    fun isCurrent(request: Long): Boolean = generation == request
}

internal object PlaybackRequestPolicy {
    /** Exceptions from the resolver may contain station URLs or credentials. */
    fun knownSelectionError(message: String?): String? = when (message) {
        "PLAYER_UNAVAILABLE", "INVALID_STREAM_URL", "STREAM_RESOLUTION_FAILED" -> message
        else -> null
    }

    fun selectionErrorCode(error: Exception): String = knownSelectionError(error.message) ?: "STREAM_RESOLUTION_FAILED"

    suspend fun resolveStationUrl(rawUrl: String): String {
        val normalized = StreamFormatHelper.normalizeStreamUrl(rawUrl)
        require(validStreamUrl(normalized)) { "INVALID_STREAM_URL" }
        val playable = StreamFormatHelper.resolvePlayableStreamUrl(normalized)
        require(validStreamUrl(playable)) { "INVALID_STREAM_URL" }
        return playable
    }

    fun localMatch(station: RadioStation, local: List<RadioStation>): RadioStation? =
        StationIdentity.localMatch(station, local)

    fun mediaId(station: RadioStation, local: List<RadioStation>): String =
        localMatch(station, local)?.id?.toString() ?: "external:" + (StationIdentity.origin(station)?.let {
            StationIdentity.digest(it.source, it.originalId)
        } ?: StationIdentity.digest(station.id.toString(), station.name, station.url))

    /** A numeric local ID is accepted only when it actually resolves to a saved station. */
    fun catalogStation(mediaId: String, local: List<RadioStation>): RadioStation? {
        val id = mediaId.toIntOrNull()?.takeIf { it > 0 } ?: return null
        return local.firstOrNull { it.id == id }
    }

    fun validStreamUrl(url: String): Boolean = runCatching {
        val parsed = URI(url)
        (parsed.scheme.equals("https", true) || parsed.scheme.equals("http", true)) &&
            !parsed.host.isNullOrBlank() && parsed.userInfo == null
    }.getOrDefault(false)

    fun canConnect(own: Boolean, trusted: Boolean, notification: Boolean): Boolean =
        own || trusted || notification

    fun canBrowse(own: Boolean, trusted: Boolean, notification: Boolean): Boolean =
        own || (trusted && !notification)

    fun canSelectCatalog(own: Boolean, trusted: Boolean, notification: Boolean): Boolean =
        canBrowse(own, trusted, notification)

    fun validSelectionSize(size: Int): Boolean = size in 1..50

    fun <T> page(items: List<T>, page: Int, pageSize: Int): List<T> {
        if (page < 0 || pageSize <= 0) return emptyList()
        val start = page.toLong() * pageSize.toLong()
        if (start >= items.size) return emptyList()
        return items.subList(start.toInt(), minOf(start + pageSize, items.size.toLong()).toInt())
    }

    fun allowsCustomCommand(own: Boolean, notification: Boolean, notificationAction: Boolean): Boolean =
        own || (notification && notificationAction)
}
