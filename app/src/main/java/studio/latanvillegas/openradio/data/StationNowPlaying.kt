package studio.latanvillegas.openradio.data

import android.os.SystemClock
import android.util.LruCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Public AzuraCast listener routes only. Never probe arbitrary admin paths or send credentials. */
internal object StationNowPlayingPolicy {
    data class Endpoint(val url: String, val shortcode: String, val stream: String)
    private val sources = setOf("RadioBrowser", "OpenRadioCurated", "GitHubCurated", "iHeartRadio", "FMStream", "OpenRadio")
    private val listenPath = Regex("^/listen/([A-Za-z0-9_-]{1,80})/([A-Za-z0-9_.-]{1,150})$")
    private fun uri(value: String): URI? {
        val u = runCatching { URI(value) }.getOrNull() ?: return null
        return u.takeIf { it.scheme == "https" && it.host != null && it.userInfo == null &&
            it.rawQuery == null && it.rawFragment == null && (it.port == -1 || it.port == 443) &&
            it.host.contains('.') && !it.host.endsWith(".local", true) &&
            !it.host.matches(Regex("[0-9.]+")) }
    }

    fun endpoint(station: StationLogoIdentity): Endpoint? {
        if (station.source !in sources || station.sourceId.isNullOrBlank()) return null
        val stream = uri(station.stream) ?: return null
        val code = listenPath.matchEntire(stream.rawPath)?.groupValues?.get(1) ?: return null
        return Endpoint("https://" + stream.rawAuthority + "/api/nowplaying/" + code, code, station.stream)
    }

    private fun text(obj: JSONObject, key: String): String? =
        (obj.opt(key) as? String)?.trim()?.takeIf { it.isNotBlank() && it.length <= 1024 && !it.any(Char::isISOControl) }

    private fun sameStream(a: String?, b: String): Boolean {
        val left = a?.let(::uri) ?: return false
        val right = uri(b) ?: return false
        return left.host.equals(right.host, true) && left.rawPath == right.rawPath
    }

    data class Snapshot(val track: MusicTrack, val expiresAt: Long) {
        fun remainingMillis(nowMillis: Long): Long =
            (expiresAt * 1000L - nowMillis).coerceIn(0L, 3_600_000L)

        fun nextPollDelay(nowMillis: Long): Long =
            remainingMillis(nowMillis).coerceIn(1L, 30_000L)
    }

    fun parse(endpoint: Endpoint, station: StationLogoIdentity, json: JSONObject, nowSeconds: Long): Snapshot? {
        if (!json.optBoolean("is_online", false)) return null
        val info = json.optJSONObject("station") ?: return null
        if (text(info, "shortcode") != endpoint.shortcode) return null
        val mounts = info.optJSONArray("mounts")
        val matches = sameStream(text(info, "listen_url"), endpoint.stream) ||
            (mounts != null && (0 until mounts.length()).any { i ->
                mounts.optJSONObject(i)?.let { sameStream(text(it, "url"), endpoint.stream) } == true
            })
        if (!matches) return null
        val playing = json.optJSONObject("now_playing") ?: return null
        val playedAt = playing.optLong("played_at", 0)
        val duration = playing.optLong("duration", 0)
        if (duration !in 1L..3600L || playedAt <= 0 || playedAt > nowSeconds ||
            nowSeconds - playedAt >= duration) return null
        val song = playing.optJSONObject("song") ?: return null
        val event = MusicMetadata.parse(text(song, "title"), text(song, "artist"), text(song, "album"),
            null, station.name, "", "")
        val track = (event as? TrackEvent.Track)?.value ?: return null
        if (track.artist.isNullOrBlank()) return null
        return Snapshot(track, playedAt + duration)
    }

    /** Audio may lag a web feed: never replace an observed stream title or contradict its artist/album. */
    fun merge(original: MusicTrack, snapshot: MusicTrack): MusicTrack {
        if (MusicMetadata.key(original.title) != MusicMetadata.key(snapshot.title) ||
            (original.artist != null && MusicMetadata.key(original.artist) != MusicMetadata.key(snapshot.artist)) ||
            (original.album != null && snapshot.album != null &&
                MusicMetadata.key(original.album) != MusicMetadata.key(snapshot.album))) return original
        return original.copy(artist = original.artist ?: snapshot.artist, album = original.album ?: snapshot.album)
    }

    fun publicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
            address.isSiteLocalAddress || address.isMulticastAddress) return false
        val b = address.address.map { it.toInt() and 255 }
        if (address is Inet4Address) return b[0] in 1..223 && b[0] != 127 &&
            !(b[0] == 100 && b[1] in 64..127) &&
            !(b[0] == 192 && b[1] == 0) &&
            !(b[0] == 198 && b[1] in 18..19)
        // Restrict IPv6 to global unicast, excluding transition and documentation ranges.
        if (address is Inet6Address) return b[0] in 32..63 &&
            !(b[0] == 32 && b[1] == 2) &&
            !(b[0] == 32 && b[1] == 1 && b[2] == 13 && b[3] == 184)
        return false
    }
}

internal object StationNowPlaying {
    private data class Cached(val snapshot: StationNowPlayingPolicy.Snapshot?, val nextAt: Long)
    private val cache = LruCache<String, Cached>(64)
    private val mutex = Mutex()
    private var nextGlobal = 0L
    private val client by lazy {
        OkHttpClient.Builder()
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> =
                    Dns.SYSTEM.lookup(hostname).filter(StationNowPlayingPolicy::publicAddress)
                        .ifEmpty { throw UnknownHostException("Public station endpoint required") }
            })
            .proxy(Proxy.NO_PROXY)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .callTimeout(4, TimeUnit.SECONDS)
            .build()
    }

    private data class Reply(val status: Int, val body: String? = null)

    private suspend fun fetch(url: String): Reply = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(Request.Builder().url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "OpenRadio/1.0 (https://github.com/latanvillegas/Radio-Escucha)")
            .build())
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                continuation.resume(Reply(0))
            }

            override fun onResponse(call: Call, response: Response) {
                val result = try {
                    response.use {
                        val body = it.body
                        if (!it.isSuccessful || body == null) Reply(it.code)
                        else if (body.contentType()?.subtype?.contains("json", true) != true ||
                            body.contentLength() > 262144L) Reply(0)
                        else {
                            val source = body.source()
                            if (source.request(262145L)) Reply(0)
                            else Reply(it.code, source.readUtf8())
                        }
                    }
                } catch (_: Exception) {
                    Reply(0)
                }
                continuation.resume(result)
            }
        })
    }

    suspend fun lookup(station: StationLogoIdentity): StationNowPlayingPolicy.Snapshot? {
        val endpoint = StationNowPlayingPolicy.endpoint(station) ?: return null
        return mutex.withLock {
            val now = SystemClock.elapsedRealtime()
            val wall = System.currentTimeMillis() / 1000L
            val key = StationIdentity.digest(endpoint.url, endpoint.stream)
            cache.get(key)?.takeIf { now < it.nextAt }?.let {
                return@withLock it.snapshot?.takeIf { snapshot -> snapshot.expiresAt > wall }
            }
            if (now < nextGlobal) return@withLock null
            nextGlobal = now + 3000L
            val reply = fetch(endpoint.url)
            val snapshot = reply.body?.let {
                runCatching { StationNowPlayingPolicy.parse(endpoint, station, JSONObject(it),
                    System.currentTimeMillis() / 1000L) }.getOrNull()
            }
            val wait = snapshot?.nextPollDelay(System.currentTimeMillis()) ?: when (reply.status) {
                401, 403 -> 24 * 60 * 60_000L
                429, 503 -> 5 * 60_000L
                else -> 30_000L
            }
            cache.put(key, Cached(snapshot, SystemClock.elapsedRealtime() + wait))
            snapshot
        }
    }

    /**
     * Called by exactly one active playback owner on Main. No audio capture or mic.
     * The owner's generation and playing/policy checks gate every publication.
     * A web feed cannot prove what is audible, so the stream always takes priority.
     */
    suspend fun followWithoutStreamTitle(
        station: StationLogoIdentity,
        allowArtwork: Boolean,
        permitted: suspend () -> Boolean,
        publish: (MusicTrack?) -> Unit
    ) {
        if (StationNowPlayingPolicy.endpoint(station) == null) return
        // Give ICY/Media3 a chance to provide an authoritative title first.
        delay(5_000L)
        var lastSnapshot: StationNowPlayingPolicy.Snapshot? = null
        var lastResolved: MusicTrack? = null
        while (permitted()) {
            val now = System.currentTimeMillis()
            val remaining = lastSnapshot?.remainingMillis(now)
            if (remaining == 0L) {
                publish(null)
                lastSnapshot = null
                lastResolved = null
            }
            // A previously shown song must not outlive its deadline during a refresh.
            val budget = lastSnapshot?.remainingMillis(System.currentTimeMillis())
                ?.coerceIn(1L, 4_500L) ?: 4_500L
            val snapshot = try {
                withTimeoutOrNull(budget) { withContext(Dispatchers.IO) { lookup(station) } }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            if (!permitted()) return
            if (snapshot == null || snapshot.remainingMillis(System.currentTimeMillis()) == 0L) {
                publish(null)
                lastSnapshot = null
                lastResolved = null
                delay(30_000L)
                continue
            }

            val reused = snapshot == lastSnapshot && lastResolved != null
            val initial = if (reused) checkNotNull(lastResolved) else snapshot.track
            publish(initial)
            lastSnapshot = snapshot
            lastResolved = initial

            if (!reused && (initial.album == null || (allowArtwork && initial.artwork == null))) {
                val remainingForCatalog = snapshot.remainingMillis(System.currentTimeMillis())
                val match = if (remainingForCatalog > 0L) try {
                    withTimeoutOrNull(minOf(4_000L, remainingForCatalog)) {
                        withContext(Dispatchers.IO) { MultiSourceRadioClients.lookupSongCached(initial) }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                } else null
                if (!permitted()) return
                if (snapshot.remainingMillis(System.currentTimeMillis()) == 0L) {
                    publish(null)
                    lastSnapshot = null
                    lastResolved = null
                    // Respect the endpoint's existing per-mount cache/cooldown.
                    delay(1_000L)
                    continue
                }
                if (match != null) {
                    val resolved = match.applyTo(initial, allowArtwork)
                    publish(resolved)
                    lastResolved = resolved
                }
            }
            delay(snapshot.nextPollDelay(System.currentTimeMillis()))
        }
    }

    /** Official station metadata first, then the existing catalog fallback. */
    suspend fun enrich(station: StationLogoIdentity, original: MusicTrack, allowArtwork: Boolean,
                       permitted: suspend () -> Boolean): MusicTrack {
        if (!permitted()) return original
        var track = original
        if (track.artist == null || track.album == null) {
            // A station endpoint failure must not prevent the independent iTunes lookup.
            val snapshot = try {
                lookup(station)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            if (!permitted()) return original
            if (snapshot != null) track = StationNowPlayingPolicy.merge(track, snapshot.track)
        }
        if (track.album == null || (track.artist != null && allowArtwork && track.artwork == null)) {
            val match = MultiSourceRadioClients.lookupSongCached(track)
            if (!permitted()) return original
            if (match != null) track = match.applyTo(track, allowArtwork)
        }
        return track
    }
}
