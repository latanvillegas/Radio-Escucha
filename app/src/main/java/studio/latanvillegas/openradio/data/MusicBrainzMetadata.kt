package studio.latanvillegas.openradio.data

import android.os.SystemClock
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

internal data class MbSearch(val count: Int = 0, val recordings: List<MbRecording> = emptyList())
internal data class MbRecording(
    val id: String = "", val title: String = "",
    @Json(name = "artist-credit") val credits: List<MbCredit> = emptyList(),
    val releases: List<MbRelease> = emptyList()
)
internal data class MbCredit(val name: String = "", val joinphrase: String = "")
internal data class MbRelease(val title: String = "", val status: String = "")

/** Exact recording and unique official release title; no popularity or date guesses. */
internal object MusicBrainzPolicy {
    private fun quote(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    fun query(track: MusicTrack): String? {
        val artist = track.artist?.takeIf { it.isNotBlank() } ?: return null
        if (track.title.isBlank() || track.title.length > 512 || artist.length > 512 ||
            track.title.any(Char::isISOControl) || artist.any(Char::isISOControl)) return null
        return "recording:" + quote(track.title) + " AND artist:" + quote(artist)
    }

    fun select(track: MusicTrack, response: MbSearch): ITunesSongResult? {
        if (query(track) == null || response.count > response.recordings.size) return null
        val matches = response.recordings.filter {
            MusicMetadata.key(it.title) == MusicMetadata.key(track.title) &&
                MusicMetadata.key(it.credits.joinToString("") { credit -> credit.name + credit.joinphrase }) ==
                MusicMetadata.key(track.artist)
        }
        if (matches.isEmpty() || matches.any { it.id.isBlank() } ||
            matches.map { it.id }.distinct().size != 1) return null
        val albums = matches.flatMap { it.releases }
            .filter { it.status.equals("Official", ignoreCase = true) && it.title.isNotBlank() }
            .filter { track.album.isNullOrBlank() || MusicMetadata.key(it.title) == MusicMetadata.key(track.album) }
            .map { it.title.trim() }
            .distinctBy { MusicMetadata.key(it) }
        val album = albums.singleOrNull() ?: return null
        return ITunesSongResult(trackName = track.title, artistName = track.artist, collectionName = album)
    }
}

internal interface MusicBrainzApi {
    @GET("recording")
    suspend fun search(@Query("query") query: String, @Query("fmt") format: String = "json",
                       @Query("limit") limit: Int = 25): MbSearch
}

internal object MusicBrainzMetadata {
    private val mutex = Mutex()
    private var nextRequest = 0L
    private val api by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder()
                    .header("User-Agent", "OpenRadio/1.0 (https://github.com/latanvillegas/Radio-Escucha)")
                    .build())
            }
            .callTimeout(5, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .build()
        Retrofit.Builder().baseUrl("https://musicbrainz.org/ws/2/").client(client)
            .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().add(KotlinJsonAdapterFactory()).build()))
            .build().create(MusicBrainzApi::class.java)
    }

    suspend fun lookup(track: MusicTrack): ITunesSongResult? {
        val query = MusicBrainzPolicy.query(track) ?: return null
        return withTimeoutOrNull(6500L) {
            mutex.withLock {
                val wait = nextRequest - SystemClock.elapsedRealtime()
                if (wait > 1500L) return@withLock null
                if (wait > 0L) delay(wait)
                nextRequest = SystemClock.elapsedRealtime() + 1100L
                try {
                    MusicBrainzPolicy.select(track, api.search(query))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: HttpException) {
                    if (e.code() == 429 || e.code() == 503) {
                        nextRequest = SystemClock.elapsedRealtime() + 60_000L
                    }
                    null
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
}
