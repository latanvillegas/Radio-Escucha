package studio.latanvillegas.openradio.data

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

data class RadioBrowserStationDto(
    @Json(name = "stationuuid") val stationuuid: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "url") val url: String = "",
    @Json(name = "url_resolved") val urlResolved: String = "",
    @Json(name = "homepage") val homepage: String = "",
    @Json(name = "favicon") val favicon: String = "",
    @Json(name = "tags") val tags: String = "",
    @Json(name = "country") val country: String = "",
    @Json(name = "countrycode") val countrycode: String = "",
    @Json(name = "state") val state: String = "",
    @Json(name = "language") val language: String = "",
    @Json(name = "votes") val votes: Int = 0,
    @Json(name = "codec") val codec: String = "",
    @Json(name = "bitrate") val bitrate: Int = 0,
    @Json(name = "clickcount") val clickcount: Int = 0
) {
    fun toRadioStation(): RadioStation {
        val streamUrl = urlResolved.ifBlank { url }
        val genreStr = tags.split(",")
            .map { it.trim().replaceFirstChar { char -> char.uppercase() } }
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" / ")
            .ifBlank { "Radio Online" }

        return StationIdentity.fromProvider(RadioStation(
            id = (stationuuid.hashCode() and 0x7FFFFFFF), // Transient UI ID only
            name = name.trim().ifBlank { "Radio Sin Nombre" },
            url = streamUrl,
            genre = genreStr,
            isFavorite = false,
            isCustom = true,
            country = country.trim(),
            region = state.trim(),
            faviconUrl = favicon.trim()
        ), "RadioBrowser", stationuuid)
    }
}

interface RadioBrowserApiService {
    @GET("json/stations/search")
    suspend fun searchStations(
        @Query("name") name: String? = null,
        @Query("tag") tag: String? = null,
        @Query("country") country: String? = null,
        @Query("countrycode") countrycode: String? = null,
        @Query("state") state: String? = null,
        @Query("language") language: String? = null,
        @Query("limit") limit: Int = 60,
        @Query("offset") offset: Int = 0,
        @Query("order") order: String = "votes",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hidebroken: Boolean = true
    ): List<RadioBrowserStationDto>

    @GET("json/stations/topclick/{limit}")
    suspend fun getTopClickStations(
        @Path("limit") limit: Int = 60
    ): List<RadioBrowserStationDto>

    @GET("json/stations/topvote/{limit}")
    suspend fun getTopVoteStations(
        @Path("limit") limit: Int = 60
    ): List<RadioBrowserStationDto>
}

object RadioBrowserApiClient {
    private val MIRROR_HOSTS = listOf(
        "de1.api.radio-browser.info",
        "fi1.api.radio-browser.info",
        "at1.api.radio-browser.info"
    )
    private const val BASE_URL = "https://de1.api.radio-browser.info/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val originalRequest = chain.request().newBuilder()
                .header("User-Agent", "OpenRadioApp/1.2 (Android)")
                .build()

            var lastException: IOException? = null
            for (host in MIRROR_HOSTS) {
                if (chain.call().isCanceled()) throw IOException("RadioBrowser request cancelled")
                val newUrl = originalRequest.url.newBuilder().host(host).build()
                val attemptRequest = originalRequest.newBuilder().url(newUrl).build()
                try {
                    val response = chain.proceed(attemptRequest)
                    if (response.isSuccessful) {
                        return@addInterceptor response
                    } else if (response.code >= 500) {
                        response.close()
                        continue
                    } else {
                        return@addInterceptor response
                    }
                } catch (e: IOException) {
                    lastException = e
                }
            }
            throw lastException ?: IOException("Todos los nodos de RadioBrowser fallaron al responder")
        }
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followSslRedirects(false)
        .build()

    val service: RadioBrowserApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RadioBrowserApiService::class.java)
    }
}
