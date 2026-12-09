package com.example.util

import com.example.data.RadioStation
import com.example.data.StationIdentity
import java.net.URI

/** Main-thread generation guard: only the latest selection may commit a resolved stream. */
internal class PlaybackRequestGeneration {
    private var generation = 0L
    fun next(): Long = ++generation
    fun isCurrent(request: Long): Boolean = generation == request
}

internal object PlaybackRequestPolicy {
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

    fun allowsCustomCommand(own: Boolean, notification: Boolean, notificationAction: Boolean): Boolean =
        own || (notification && notificationAction)
}
