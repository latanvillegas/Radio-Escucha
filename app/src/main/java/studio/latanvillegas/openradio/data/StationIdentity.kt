package studio.latanvillegas.openradio.data

import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

/** Provider IDs are opaque and case-sensitive; local Room IDs are never provider IDs. */
internal data class StationOrigin(val source: String, val originalId: String)

internal object StationIdentity {
    fun origin(source: String?, originalId: String?): StationOrigin? {
        if (source.isNullOrBlank() || originalId.isNullOrBlank() || source.length > 80 ||
            originalId.length > 512 || source.any(Char::isISOControl) || originalId.any(Char::isISOControl)) return null
        if (source != source.trim() || originalId != originalId.trim()) return null
        return StationOrigin(source, originalId)
    }

    fun origin(station: RadioStation): StationOrigin? = origin(station.source, station.sourceId)

    fun digest(vararg parts: String): String = MessageDigest.getInstance("SHA-256")
        .digest(parts.joinToString("") { "${it.length}:$it" }.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 255) }

    fun fromProvider(station: RadioStation, provider: String, originalId: String?): RadioStation {
        val origin = origin(provider, originalId) ?: StationOrigin("snapshot:$provider",
            digest(station.name, station.url, station.country, station.region, station.province, station.district))
        return station.copy(source = origin.source, sourceId = origin.originalId)
    }

    fun ensureLocalOrigin(station: RadioStation): RadioStation {
        val identity = origin(station) ?: StationOrigin("local", UUID.randomUUID().toString())
        return station.copy(source = identity.source, sourceId = identity.originalId)
    }

    fun same(first: RadioStation?, second: RadioStation?): Boolean {
        if (first == null || second == null) return false
        val a = origin(first)
        val b = origin(second)
        if (a != null || b != null) return a != null && a == b
        // Only legacy local rows can be matched by their local ID and exact stored fields.
        return first.id > 0 && first.id == second.id && first.name == second.name && first.url == second.url
    }

    fun localMatch(station: RadioStation, local: List<RadioStation>): RadioStation? =
        local.firstOrNull { same(station, it) }

    /** Initial curated-catalog adoption is allowed only for an identical non-custom legacy row. */
    fun legacyCatalogMatch(existing: RadioStation, catalog: RadioStation): Boolean =
        origin(existing) == null && !existing.isCustom && existing.name == catalog.name &&
            existing.url == catalog.url && existing.country == catalog.country && existing.region == catalog.region &&
            existing.province == catalog.province && existing.district == catalog.district

    fun historyStation(entry: PlaybackHistory, local: List<RadioStation>, allowSnapshot: Boolean = true): RadioStation? {
        val identity = origin(entry.stationSource, entry.stationSourceId)
        if (identity != null) {
            local.firstOrNull { origin(it) == identity }?.let { return it }
            if (allowSnapshot && entry.stationUrl.isNotBlank()) return RadioStation(
                id = 0, name = entry.stationName, url = entry.stationUrl, genre = entry.stationGenre,
                faviconUrl = entry.stationFaviconUrl, country = entry.stationCountry, region = entry.stationRegion,
                province = entry.stationProvince, district = entry.stationDistrict,
                isCustom = true, source = identity.source, sourceId = identity.originalId)
            return null
        }
        return local.firstOrNull { entry.stationId > 0 && it.id.toLong() == entry.stationId && it.name == entry.stationName }
    }
}
