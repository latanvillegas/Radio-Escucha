package com.example.util

import com.example.data.RadioStation
import java.net.URI
import java.security.MessageDigest

/** Main-thread generation guard: only the latest selection may commit a resolved stream. */
internal class PlaybackRequestGeneration {
    private var generation = 0L
    fun next(): Long = ++generation
    fun isCurrent(request: Long): Boolean = generation == request
}

internal object PlaybackRequestPolicy {
    fun localMatch(station: RadioStation, local: List<RadioStation>): RadioStation? =
        local.firstOrNull { it.id == station.id && it.id > 0 && it.url.trim() == station.url.trim() && it.name == station.name }

    fun mediaId(station: RadioStation, local: List<RadioStation>): String =
        localMatch(station, local)?.id?.toString() ?: "external:" + MessageDigest.getInstance("SHA-256")
            .digest((station.id.toString() + "\u0000" + station.name + "\u0000" + station.url).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(java.util.Locale.ROOT, it.toInt() and 255) }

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
