package studio.latanvillegas.openradio.util

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import studio.latanvillegas.openradio.data.RadioStation

/** Preserve the station identity separately from the resolved, potentially temporary stream. */
internal fun RadioStation.playbackItem(mediaId: String, playableUrl: String, allowImages: Boolean): MediaItem {
    val extras = Bundle().apply {
        putString("station_name", name)
        putString("station_genre", genre)
        putString("station_url", playableUrl)
        putString("station_original_url", url)
        putInt("station_original_id", id)
        putString("station_country", country)
        putString("station_region", region)
        putString("station_province", province)
        putString("station_district", district)
        putString("station_source", source)
        putString("station_source_id", sourceId)
        putString("station_favicon", faviconUrl)
    }
    val artwork = if (allowImages) LogoImageLoader.buildCandidateUrls(faviconUrl).firstOrNull()
        ?.takeIf { it.startsWith("https://", ignoreCase = true) }?.let(Uri::parse) else null
    val metadata = MediaMetadata.Builder()
        .setStation(name)
        .setSubtitle(genre)
        .setGenre(genre)
        .setArtworkUri(artwork)
        .setExtras(extras)
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .build()
    return StreamFormatHelper.buildMediaItem(mediaId, playableUrl, metadata)
}

internal fun MediaItem.stationSnapshot(fallbackName: String = ""): RadioStation? {
    val extras = mediaMetadata.extras
    val originalUrl = extras?.getString("station_original_url")
        ?: extras?.getString("station_url") ?: localConfiguration?.uri?.toString()
    if (originalUrl.isNullOrBlank()) return null
    return RadioStation(
        id = extras?.getInt("station_original_id") ?: mediaId.toIntOrNull() ?: 0,
        name = extras?.getString("station_name") ?: mediaMetadata.station?.toString()
            ?: mediaMetadata.title?.toString() ?: fallbackName,
        url = originalUrl,
        genre = extras?.getString("station_genre") ?: mediaMetadata.subtitle?.toString().orEmpty(),
        country = extras?.getString("station_country").orEmpty(),
        region = extras?.getString("station_region").orEmpty(),
        faviconUrl = extras?.getString("station_favicon") ?: mediaMetadata.artworkUri?.toString().orEmpty(),
        province = extras?.getString("station_province").orEmpty(),
        district = extras?.getString("station_district").orEmpty(),
        source = extras?.getString("station_source"),
        sourceId = extras?.getString("station_source_id")
    )
}
