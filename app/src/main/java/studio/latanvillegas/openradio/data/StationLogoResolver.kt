package studio.latanvillegas.openradio.data

import android.os.SystemClock
import android.util.LruCache
import studio.latanvillegas.openradio.util.LogoImageLoader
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
            uri.host.any(Char::isISOControl)) return null
        // Normalize only scheme/default port and empty root paths; retain the full mount.
        val port = uri.port.takeUnless { it == -1 || (uri.scheme.equals("http", true) && it == 80) ||
            (uri.scheme.equals("https", true) && it == 443) }
        return uri.host.lowercase(java.util.Locale.ROOT) + (port?.let { ":$it" } ?: "") +
            uri.rawPath.orEmpty().ifEmpty { "/" }
    }

    fun publicCatalog(identity: StationLogoIdentity): Boolean =
        identity.source in publicSources && !identity.sourceId.isNullOrBlank()

    fun eligible(identity: StationLogoIdentity): Boolean =
        publicCatalog(identity) && identity.name.isNotBlank() && identity.name.length <= 180 &&
            !identity.name.any(Char::isISOControl) && safeStream(identity.stream) != null

    fun choose(identity: StationLogoIdentity, stations: List<RadioBrowserStationDto>): String? {
        if (!eligible(identity)) return null
        val name = MusicMetadata.key(identity.name)
        val sameId = stations.filter { identity.source == "RadioBrowser" && it.stationuuid == identity.sourceId }
        fun logos(matches: List<RadioBrowserStationDto>) = matches.mapNotNull {
            LogoImageLoader.buildCandidateUrls(it.favicon).singleOrNull()
        }.filter { it.startsWith("https://", ignoreCase = true) }.distinct()

        val preferred = logos(sameId)
        if (preferred.isNotEmpty()) return preferred.singleOrNull()
        val stream = safeStream(identity.stream)
        val sameMount = stations.filter { MusicMetadata.key(it.name) == name &&
            listOf(it.url, it.urlResolved).any { url -> safeStream(url) == stream } }
        return logos(sameMount).singleOrNull()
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
