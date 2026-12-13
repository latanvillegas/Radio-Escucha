package studio.latanvillegas.openradio.data

import java.text.Normalizer
import java.util.Locale

/** Only stream-supplied fields and verified enrichment are stored as music metadata. */
internal data class MusicTrack(val title: String, val artist: String? = null,
    val album: String? = null, val artwork: String? = null)

/** Ranked album and cover come from the same release, independently of a strict match. */
internal data class CatalogMusicResult(val match: ITunesSongResult?, val album: String? = null,
                                       val albumArtwork: String? = null) {
    fun applyTo(track: MusicTrack, allowArtwork: Boolean): MusicTrack {
        val enriched = match?.let { MusicMetadata.merge(track, it, allowArtwork) } ?: track
        val release = enriched.album ?: album
        val cover = albumArtwork?.takeIf { allowArtwork && album != null &&
            MusicMetadata.key(release) == MusicMetadata.key(album) && it.startsWith("https://") }
            ?.replace("100x100bb", "600x600bb")
        return enriched.copy(album = release, artwork = enriched.artwork ?: cover)
    }
}

internal sealed interface TrackEvent {
    object Ignore : TrackEvent
    object Clear : TrackEvent
    data class Track(val value: MusicTrack) : TrackEvent
}

internal object MusicMetadata {
    private val prefix = Regex("^now playing:\\s*", RegexOption.IGNORE_CASE)
    private val separator = Regex("\\s+[-–—]\\s+")
    private val marks = Regex("\\p{M}+")
    private val spaces = Regex("\\s+")
    private val placeholders = setOf("unknown", "stream", "unknown artist", "unknown title",
        "unknown album", "n/a", "none", "null", "live stream", "station id", "break / station id")

    fun key(value: String?): String = Normalizer.normalize(value.orEmpty().trim(), Normalizer.Form.NFKD)
        .replace(marks, "").lowercase(Locale.ROOT).replace(spaces, " ")

    private fun clean(value: String?, vararg excluded: String): String? =
        value?.trim()?.takeIf { it.isNotBlank() && it.length <= 1024 &&
            !it.any(Char::isISOControl) && key(it) !in placeholders &&
            excluded.none { other -> key(other) == key(it) } }

    fun parse(title: String?, artist: String?, album: String?, artwork: String?,
              stationName: String, stationGenre: String, stationLogo: String): TrackEvent {
        if (title == null) return TrackEvent.Ignore
        val raw = clean(title.trim().replace(prefix, ""), stationName) ?: return TrackEvent.Clear
        var performer = clean(artist, stationName, stationGenre)
        var song = raw
        // Keep versions, bracketed subtitles and additional hyphens in the title.
        // Preserve slash-containing song titles when an explicit artist is available.
        val split = separator.find(raw) ?: if (performer == null &&
            raw.count { it == '/' } == 1) Regex("\\s+/\\s+").find(raw) else null
        if (split != null) {
            val left = raw.substring(0, split.range.first).trim()
            val right = raw.substring(split.range.last + 1).trim()
            if (left.isNotBlank() && right.isNotBlank() &&
                (performer == null || key(performer) == key(left))) {
                performer = performer ?: clean(left, stationName, stationGenre)
                if (performer != null) song = right
            }
        }
        val suppliedAlbum = clean(album, stationName)
        // Preserve the displayed title and artist; explicit album labels are independent fields.
        val labeledAlbum = Regex("(?i)(?:\\[|\\s+[-–—/]\\s+)\\s*(?:album|álbum)\\s*:\\s*([^\\]]+)\\]?$")
            .find(song)?.groupValues?.get(1)?.let { clean(it, stationName) }
        return TrackEvent.Track(MusicTrack(song, performer, suppliedAlbum ?: labeledAlbum,
            artwork?.trim()?.takeIf { it.isNotBlank() && it != stationLogo }))
    }

    fun sameRecording(a: MusicTrack?, b: MusicTrack?): Boolean =
        a != null && b != null && key(a.title) == key(b.title) && key(a.artist) == key(b.artist)

    // Equivalent typography only: preserve version words, featured artists and other identity clues.
    private fun catalogKey(value: String?): String = key(value)
        .replace('’', '\'').replace('‘', '\'').replace('–', '-').replace('—', '-')
        .replace(Regex("\\s*-\\s*"), "-")

    /**
     * Older dev streams used "Artist - Title - Album" and "Title [Album]".
     * Treat an unlabeled suffix as a search hint, not an authoritative album or title edit.
     * Versions such as Live/Remix are left intact unless the catalog confirms the exact album.
     */
    fun albumHint(track: MusicTrack): MusicTrack? {
        if (track.album != null || track.artist.isNullOrBlank()) return null
        val bracket = Regex("^(.*?)\\s*\\[([^]]+)]$").matchEntire(track.title)
        val split = separator.find(track.title) ?: Regex("\\s+/\\s+").find(track.title)
        val pair = if (bracket != null) bracket.groupValues[1] to bracket.groupValues[2]
            else if (split != null) track.title.substring(0, split.range.first) to
                track.title.substring(split.range.last + 1) else return null
        val title = clean(pair.first) ?: return null
        val album = clean(pair.second) ?: return null
        return track.copy(title = title, album = album)
    }

    fun confirmAlbumHint(track: MusicTrack, results: List<ITunesSongResult>): ITunesSongResult? {
        val hint = albumHint(track) ?: return null
        return select(hint, results)?.copy(trackName = track.title)
    }

    /** Respect catalog relevance among matching recordings; a release is not proof of the broadcast edition. */
    fun select(track: MusicTrack, results: List<ITunesSongResult>): ITunesSongResult? {
        val artist = catalogKey(track.artist)
        if (artist.isBlank() || catalogKey(track.title).isBlank()) return null
        val matches = results.filter { catalogKey(it.trackName) == catalogKey(track.title) && catalogKey(it.artistName) == artist }
            .filter { track.album.isNullOrBlank() || catalogKey(it.collectionName) == catalogKey(track.album) }
        val withAlbum = matches.filter { !it.collectionName.isNullOrBlank() }
        val selected = withAlbum.firstOrNull() ?: return null
        // Restore main's relevance ordering after matching title and artist. Other releases
        // of the same song must not erase a useful album. Keep its own cover, not another edition's.
        val artwork = withAlbum.filter { catalogKey(it.collectionName) == catalogKey(selected.collectionName) }
            .mapNotNull { it.artworkUrl100?.takeIf(String::isNotBlank) }.distinct()
        return selected.copy(artworkUrl100 = selected.artworkUrl100?.takeIf(String::isNotBlank)
            ?: artwork.singleOrNull())
    }

    // Recover the ranked album-only result when differences in punctuation, featured
    // artist notation or missing performer prevent the existing strict match.
    // Never use this path to change the observed title, artist or artwork.
    private fun looseCatalogKey(value: String?): String = key(value).replace(Regex("[^\\p{L}\\p{N}]+"), "")

    fun rankedAlbum(track: MusicTrack, results: List<ITunesSongResult>): String? {
        if (!track.album.isNullOrBlank()) return null
        val title = looseCatalogKey(track.title)
        val artist = looseCatalogKey(track.artist)
        if (title.isBlank()) return null
        return results.firstNotNullOfOrNull { result ->
            val candidateTitle = looseCatalogKey(result.trackName)
            val candidateArtist = looseCatalogKey(result.artistName)
            val sameArtist = artist.isBlank() || artist == candidateArtist ||
                listOfNotNull(track.artist, result.artistName).any { value ->
                    val primary = value.split(Regex("(?i)\\s+(?:feat\\.?|ft\\.?|featuring|with)\\s+"), limit = 2).first()
                    val primaryKey = looseCatalogKey(primary)
                    primaryKey.isNotBlank() && (primaryKey == artist || primaryKey == candidateArtist) &&
                        (looseCatalogKey(value) != primaryKey)
                }
            if (candidateTitle == title && sameArtist) clean(result.collectionName) else null
        }
    }

    /**
     * main's ranked catalog release. Album and artwork travel together; an explicitly
     * supplied album is never paired with artwork from a different release.
     * Neither title nor artist is taken from this fallback.
     */
    fun mainRankedResult(track: MusicTrack, results: List<ITunesSongResult>): CatalogMusicResult? {
        val release = results.firstOrNull { result ->
            clean(result.collectionName) != null &&
                (track.album.isNullOrBlank() || catalogKey(track.album) == catalogKey(result.collectionName))
        } ?: return null
        val album = clean(release.collectionName) ?: return null
        val cover = release.artworkUrl100?.takeIf(String::isNotBlank)
            ?: results.firstNotNullOfOrNull { result ->
                result.artworkUrl100?.takeIf { it.isNotBlank() &&
                    catalogKey(result.collectionName) == catalogKey(album) &&
                    catalogKey(result.artistName) == catalogKey(release.artistName) }
            }
        return CatalogMusicResult(null, album, cover)
    }

    /** Compatibility helper for callers requiring only the album. */
    fun mainRankedAlbum(track: MusicTrack, results: List<ITunesSongResult>): String? =
        if (!track.album.isNullOrBlank()) null
        else results.firstNotNullOfOrNull { clean(it.collectionName) }

    fun merge(track: MusicTrack, match: ITunesSongResult, allowArtwork: Boolean): MusicTrack {
        val validated = select(track, listOf(match)) ?: return track
        return track.copy(album = track.album ?: validated.collectionName,
            artwork = track.artwork ?: validated.artworkUrl100?.takeIf { allowArtwork && it.startsWith("https://") }
                ?.replace("100x100bb", "600x600bb"))
    }
}

/** Main-thread-only generation; returning to the same track/station still invalidates old work. */
internal class MusicMetadataState {
    var generation: Long = 0L
        private set
    var original: MusicTrack? = null
        private set
    var visible: MusicTrack? = null
        private set

    fun reset() {
        generation++
        original = null
        visible = null
    }

    fun accept(event: TrackEvent): Boolean = when (event) {
        TrackEvent.Ignore -> false
        TrackEvent.Clear -> if (original == null) false else { reset(); true }
        is TrackEvent.Track -> {
            val incoming = event.value
            val previous = original
            val next = if (MusicMetadata.sameRecording(previous, incoming) && previous != null) {
                incoming.copy(album = incoming.album ?: previous.album, artwork = incoming.artwork ?: previous.artwork)
            } else incoming
            if (next == previous) false else {
                generation++
                // An incomplete repeat must not remove an album already associated with
                // the same title and a compatible artist. Other fields retain existing behavior.
                val shown = visible
                val sameAlbumIdentity = shown != null &&
                    MusicMetadata.key(shown.title) == MusicMetadata.key(next.title) &&
                    (shown.artist.isNullOrBlank() || next.artist.isNullOrBlank() ||
                        MusicMetadata.key(shown.artist) == MusicMetadata.key(next.artist))
                original = next
                val album = next.album ?: shown?.album.takeIf { sameAlbumIdentity }
                val sameRelease = sameAlbumIdentity && album != null &&
                    MusicMetadata.key(album) == MusicMetadata.key(shown?.album)
                visible = next.copy(album = album,
                    artwork = next.artwork ?: shown?.artwork.takeIf { sameRelease })
                true
            }
        }
    }

    /** Fill missing stream fields when Media3 reports the same recording after raw ICY. */
    fun acceptSupplementalMetadata(event: TrackEvent): Boolean {
        val current = original ?: return false
        val incoming = (event as? TrackEvent.Track)?.value ?: return false
        if (MusicMetadata.key(current.title) != MusicMetadata.key(incoming.title) ||
            (current.artist != null && incoming.artist != null &&
                MusicMetadata.key(current.artist) != MusicMetadata.key(incoming.artist))) return false

        val updated = current.copy(artist = current.artist ?: incoming.artist, album = current.album ?: incoming.album)
        if (updated == current) return false
        generation++
        original = updated
        val displayed = visible ?: current
        val artistChanged = updated.artist != null && displayed.artist != null &&
            MusicMetadata.key(updated.artist) != MusicMetadata.key(displayed.artist)
        val albumChanged = updated.album != null && displayed.album != null &&
            MusicMetadata.key(updated.album) != MusicMetadata.key(displayed.album)
        visible = updated.copy(
            album = updated.album ?: displayed.album.takeUnless { artistChanged },
            artist = updated.artist ?: displayed.artist,
            artwork = updated.artwork ?: displayed.artwork.takeUnless { artistChanged || albumChanged }
        )
        return true
    }

    fun enrich(expected: Long, match: ITunesSongResult, allowArtwork: Boolean): Boolean {
        val raw = original ?: return false
        if (expected != generation) return false
        val updated = MusicMetadata.merge(raw, match, allowArtwork)
        if (visible == updated) return false
        visible = updated
        return true
    }

    /** Apply only missing fields from a resolved track, never modify authoritative stream fields. */
    fun applyResolved(expected: Long, resolved: MusicTrack, allowArtwork: Boolean): Boolean {
        val raw = original ?: return false
        if (expected != generation || MusicMetadata.key(raw.title) != MusicMetadata.key(resolved.title) ||
            (raw.artist != null && MusicMetadata.key(raw.artist) != MusicMetadata.key(resolved.artist)) ||
            (raw.album != null && MusicMetadata.key(raw.album) != MusicMetadata.key(resolved.album))) return false
        val album = raw.album ?: resolved.album ?: visible?.album
        val sameRelease = album != null && MusicMetadata.key(album) == MusicMetadata.key(visible?.album)
        val updated = raw.copy(artist = raw.artist ?: resolved.artist, album = album,
            artwork = raw.artwork ?: if (allowArtwork) {
                resolved.artwork ?: visible?.artwork.takeIf { sameRelease }
            } else null)
        if (visible == updated) return false
        visible = updated
        return true
    }

    /**
     * A verified station feed is a temporary source, not a stream observation.
     * In particular, catalog results must never make a later stream title appear stale.
     */
    fun applyStationSnapshot(expected: Long, snapshot: MusicTrack?, allowArtwork: Boolean): Boolean {
        if (expected != generation || original != null) return false
        val updated = snapshot?.let {
            if (it.title.isBlank() || it.artist.isNullOrBlank()) return false
            it.copy(artwork = it.artwork?.takeIf { allowArtwork })
        }
        if (visible == updated) return false
        visible = updated
        return true
    }

    fun discardEnrichment(): Boolean {
        generation++
        if (visible == original) return false
        visible = original
        return true
    }
}
