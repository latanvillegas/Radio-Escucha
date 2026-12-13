package studio.latanvillegas.openradio.data

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

internal enum class FeedbackKind(val prefix: String) {
    SUGGEST("Station suggestion"), REPORT("Playback report"), CORRECT("Station data correction")
}

internal data class StationFeedback(
    val kind: FeedbackKind,
    val name: String = "",
    val location: String = "",
    val website: String = "",
    val stream: String = "",
    val logo: String = "",
    val logoSource: String = "",
    val frequency: String = "",
    val genre: String = "",
    val language: String = "",
    val contact: String = "",
    val problem: String = "",
    val details: String = "",
    val provider: String = "",
    val originalId: String = ""
) {
    private fun clean(value: String) = value.trim().filter { !it.isISOControl() || it == '\n' || it == '\t' }

    private fun validPublicUrl(value: String): Boolean = value.isBlank() || runCatching {
        val url = URI(value.trim())
        url.scheme?.lowercase(java.util.Locale.ROOT) in setOf("http", "https") &&
            !url.host.isNullOrBlank() && url.userInfo == null
    }.getOrDefault(false)

    /** A browser draft, never an API write. No automatic device, account or history data. */
    fun draftUrl(): String? {
        val fields = if (kind == FeedbackKind.REPORT) listOf(
            "Station" to name, "Location" to location, "Provider" to provider,
            "Original public ID" to originalId, "Problem" to problem, "Details" to details
        ) else listOf(
            "Station" to name, "Location" to location, "Official website" to website,
            "Public stream URL" to stream, "Logo URL" to logo, "Logo provenance / permission" to logoSource,
            "Frequency" to frequency, "Genre" to genre, "Language" to language,
            "Public official contact" to contact, "Provider" to provider, "Original public ID" to originalId,
            "Details" to details
        )
        if (kind == FeedbackKind.REPORT && (name.isBlank() || problem.isBlank())) return null
        if (kind != FeedbackKind.REPORT && listOf(name, location, website, stream, details).all { it.isBlank() }) return null
        if (kind != FeedbackKind.REPORT && !listOf(website, stream, logo).all(::validPublicUrl)) return null
        if (fields.any { it.second.length > 1000 }) return null
        val title = "[${kind.prefix}] " + clean(name).replace('\n', ' ').replace('\t', ' ').take(100)
            .ifBlank { clean(location).replace('\n', ' ').take(100).ifBlank { "Review requested" } }
        val body = buildString {
            append("Submitted for human review; not a verified station or outage.\n\n")
            fields.filter { it.second.isNotBlank() }.forEach { (label, value) ->
                append("**").append(label).append(":** ").append(clean(value)).append("\n\n")
            }
        }
        fun encode(value: String) = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
        return "$OPENRADIO_PROJECT/issues/new?title=${encode(title)}&body=${encode(body)}"
            .takeIf { it.length <= 7500 }
    }

    companion object {
        fun forStation(kind: FeedbackKind, station: RadioStation): StationFeedback {
            val origin = StationIdentity.origin(station)
            val publicOrigin = origin?.takeIf { it.source in setOf("RadioBrowser", "iHeartRadio", "SomaFM", "FMStream", "OpenRadio", "OpenRadioCurated") }
            return StationFeedback(kind, name = station.name.take(150),
                location = listOf(station.district, station.province, station.region, station.country)
                    .filter(String::isNotBlank).distinct().joinToString(", ").take(240),
                provider = publicOrigin?.source.orEmpty(), originalId = publicOrigin?.originalId.orEmpty())
        }
    }
}
