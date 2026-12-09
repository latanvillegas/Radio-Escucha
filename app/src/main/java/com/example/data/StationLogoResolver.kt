package com.example.data

import android.os.SystemClock
import android.util.LruCache
import com.example.util.LogoImageLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URI

internal data class StationLogoIdentity(val name: String, val stream: String, val source: String?, val sourceId: String?)

internal object StationLogoMatch {
    private val publicSources = setOf("RadioBrowser", "iHeartRadio", "FMStream", "GitHubCurated", "OpenRadioCurated", "OpenRadio")

    private fun safeStream(value: String): String? {
        val uri = runCatching { URI(value.trim()) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase(java.util.Locale.ROOT) !in setOf("https", "http") ||
            uri.host.isNullOrBlank() || uri.userInfo != null || uri.rawQuery != null || uri.rawFragment != null ||
            uri.rawPath.isNullOrBlank() || uri.rawPath == "/") return null
        return value.trim()
    }

    fun eligible(identity: StationLogoIdentity): Boolean =
        identity.source != null && identity.source in publicSources && !identity.sourceId.isNullOrBlank() &&
            identity.name.isNotBlank() && identity.name.length <= 180 &&
            !identity.name.any(Char::isISOControl) && safeStream(identity.stream) != null

    fun choose(identity: StationLogoIdentity, stations: List<RadioBrowserStationDto>): String? {
        if (!eligible(identity)) return null
        val name = MusicMetadata.key(identity.name)
        val exact = stations.filter {
            MusicMetadata.key(it.name) == name &&
                ((identity.source == "RadioBrowser" && it.stationuuid == identity.sourceId) ||
                    listOf(it.url, it.urlResolved).any { url -> safeStream(url) == identity.stream.trim() })
        }
        if (exact.isEmpty() || exact.any { it.stationuuid.isBlank() } ||
            exact.map { it.stationuuid }.distinct().size != 1) return null
        return exact.mapNotNull { LogoImageLoader.buildCandidateUrls(it.favicon).singleOrNull() }
            .filter { it.startsWith("https://", ignoreCase = true) }.distinct().singleOrNull()
    }
}

internal object StationLogoResolver {
    private data class Entry(val url: String?, val at: Long)
    private val cache = LruCache<String, Entry>(128)
    private val mutex = Mutex()
    private var nextRequest = 0L

    suspend fun resolve(identity: StationLogoIdentity): String? {
        if (!StationLogoMatch.eligible(identity)) return null
        val key = StationIdentity.digest(identity.name, identity.stream, identity.source.orEmpty(), identity.sourceId.orEmpty())
        fun cached(): Entry? = cache.get(key)?.takeIf {
            SystemClock.elapsedRealtime() - it.at in 0L..(if (it.url == null) 300_000L else 3_600_000L)
        }
        cached()?.let { return it.url }
        return withTimeoutOrNull(4500L) {
            mutex.withLock {
                cached()?.let { return@withLock it.url }
                val wait = nextRequest - SystemClock.elapsedRealtime()
                if (wait > 0L) delay(wait)
                nextRequest = SystemClock.elapsedRealtime() + 1000L
                try {
                    // Send only the public station name; compare stream URLs locally.
                    val response = RadioBrowserApiClient.service.searchStations(name = identity.name, limit = 30)
                    val match = StationLogoMatch.choose(identity, response)
                    cache.put(key, Entry(match, SystemClock.elapsedRealtime()))
                    match
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
}
