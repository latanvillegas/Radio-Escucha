package com.example.data

import com.example.util.PlaybackRequestPolicy
import com.squareup.moshi.JsonAdapter
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Shared bounds for both station backup import paths. */
internal object StationTransfer {
    const val MAX_BYTES = 8 * 1024 * 1024
    const val MAX_STATIONS = 5000

    fun readText(input: InputStream): String {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(count > 0 && output.size() + count <= MAX_BYTES) { "Import size exceeds limit" }
            output.write(buffer, 0, count)
        }
        return Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(output.toByteArray())).toString()
    }

    fun decode(json: String, adapter: JsonAdapter<List<RadioStation>>): List<RadioStation> {
        val stations = requireNotNull(adapter.fromJson(json))
        require(stations.size <= MAX_STATIONS) { "Too many stations" }
        return stations.filter { station ->
            station.name.isNotBlank() && station.name.length <= 1024 &&
                station.url.length <= 8192 && PlaybackRequestPolicy.validStreamUrl(station.url)
        }.map { station ->
            // Imported local integer IDs never authorize replacement of an existing Room row.
            val identified = if (StationIdentity.origin(station) != null) station
                else StationIdentity.fromProvider(station, "import", null)
            identified.copy(id = 0, isFavorite = true, isCustom = true, isPinned = false)
        }
    }

    suspend fun importFavorites(repository: RadioRepository, stations: List<RadioStation>): Int {
        var added = 0
        for (station in stations) {
            currentCoroutineContext().ensureActive()
            val existing = repository.findLocal(station)
            repository.saveFavorite(station, toggle = false)
            if (existing == null) added++
        }
        return added
    }

    private fun singleLine(value: String): String = value.map { if (it.isISOControl()) ' ' else it }.joinToString("")
    private fun attribute(value: String): String = singleLine(value).replace('"', '\'')

    /** A text field must not create a new M3U directive or inject another stream. */
    fun playlist(stations: List<RadioStation>): Pair<String, Int> {
        val valid = stations.filter { PlaybackRequestPolicy.validStreamUrl(it.url) }
        val text = buildString {
            append("#EXTM3U\n")
            for (station in valid) {
                append("#EXTINF:-1 tvg-logo=\"").append(attribute(station.faviconUrl))
                append("\" group-title=\"").append(attribute(station.genre)).append("\",")
                append(singleLine(station.name)).append(" (").append(singleLine(station.country)).append(")\n")
                append(station.url).append('\n')
            }
        }
        return text to valid.size
    }
}
