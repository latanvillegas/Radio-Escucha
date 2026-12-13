package studio.latanvillegas.openradio.data

import studio.latanvillegas.openradio.util.PlaybackRequestPolicy
import studio.latanvillegas.openradio.util.LogoImageLoader

/** One query path per source. Never replace an empty result with another provider. */
internal object DiscoverSearchSource {
    private fun hit(station: RadioStation): SearchHit {
        val origin = requireNotNull(StationIdentity.origin(station))
        return SearchHit("${origin.source}:${origin.originalId}", station)
    }

    suspend fun fetch(criteria: DiscoverCriteria, offset: Int): DiscoverPage {
        val f = criteria.filters
        if (criteria.provider == "RadioBrowser") {
            val pages = StationSearch.equivalentRemoteCriteria(criteria).map { variant ->
                val vf = variant.filters
                RadioBrowserApiClient.service.searchStations(
                    name = variant.query.trim().takeIf { it.isNotBlank() },
                    tag = vf.genre.trim().takeIf { it.isNotBlank() },
                    country = vf.country.trim().takeIf { it.isNotBlank() && StationSearch.countryCode(it) == null },
                    countrycode = StationSearch.countryCode(vf.country),
                    state = vf.region.trim().takeIf { it.isNotBlank() },
                    language = vf.language.trim().takeIf { it.isNotBlank() },
                    limit = StationSearch.PAGE_SIZE,
                    offset = offset,
                    order = if (criteria.mode == DiscoverMode.TRENDING) "clickcount" else "votes"
                )
            }
            val dto = pages.flatten().sortedByDescending {
                if (criteria.mode == DiscoverMode.TRENDING) it.clickcount else it.votes
            }
            val pairs = dto.filter { PlaybackRequestPolicy.validStreamUrl(it.urlResolved.ifBlank { it.url }) }.map {
                val station = it.toRadioStation()
                // The directory already supplies the station website. Reuse it when the
                // explicit favicon is absent; no new request or guessed stream-domain logo.
                val logo = station.faviconUrl.ifBlank { LogoImageLoader.discoverHomepageLogo(it.homepage) }
                it to hit(station.copy(faviconUrl = logo))
            }
            val confirmed = pairs.filter { StationSearch.radioBrowserMatch(it.first, criteria) }
            val other = pairs.filter { StationSearch.radioBrowserAlternative(it.first, criteria) }
            // Each spelling variant advances by the same server page width, not the union size.
            return DiscoverPage(StationSearch.append(emptyList(), confirmed.map { it.second }),
                StationSearch.append(emptyList(), other.map { it.second }),
                pages.maxOfOrNull { it.size } ?: 0, pages.any { it.size == StationSearch.PAGE_SIZE })
        }

        val query = criteria.query.trim()
        val keywords = StationSearch.providerKeywords(criteria)
        val candidates = when (criteria.provider) {
            "SomaFM" -> MultiSourceRadioClients.somaFmService.getChannels().channels.orEmpty().map {
                val station = it.toRadioStation().copy(country = "", region = "", province = "", district = "",
                    genre = it.genre.replace("|", " / ").ifBlank { if (f.genre.isBlank()) "Ambient / Indie" else "" })
                hit(station)
            }
            "iHeartRadio" -> keywords.ifEmpty { listOf("music") }.flatMap { keyword ->
                MultiSourceRadioClients.iHeartService.getLiveStations(keywords = keyword, limit = 40)
                    .let { (it.hits ?: it.items).orEmpty() }
            }.map {
                // Market name is not a country; the provider label is not a region.
                val original = it.toRadioStation()
                val knownGenres = it.genres.orEmpty().map { genre -> genre.name }.filter { name -> name.isNotBlank() }.joinToString(" / ")
                val station = original.copy(country = "", region = "", province = "", district = "",
                    genre = knownGenres.ifBlank { if (f.genre.isBlank()) original.genre else "" })
                hit(station)
            }
            "FMStream" -> keywords.ifEmpty { listOf("pop") }.flatMap { keyword ->
                MultiSourceRadioClients.fmStreamService.searchFmStream(query = keyword)
            }.map {
                val station = it.toRadioStation().copy(country = it.country.trim(), region = "", province = "", district = it.city.trim(),
                    genre = it.genre.ifBlank { it.style }.ifBlank { if (f.genre.isBlank()) "FMStream Live" else "" })
                hit(station)
            }
            "Curadas" -> {
                val curated = RadioRepository.getDefaultStations().mapIndexed { index, s -> s.copy(id = 9500 + index) } +
                    (MultiSourceRadioClients.fallbackGitHubCuratedList + MultiSourceRadioClients.fallbackFmStreamList)
                        .map { it.copy(region = "") }
                curated.map(::hit)
            }
            else -> error("Unknown radio provider")
        }.filter { PlaybackRequestPolicy.validStreamUrl(it.station.url) }.distinctBy { it.key }
        val missing = StationSearch.unsupported(criteria)
        val confirmed = if (missing.isEmpty()) candidates.filter { StationSearch.matches(it.station, query, f) } else emptyList()
        val other = candidates.filter { StationSearch.stationAlternative(it.station, criteria) }
        return DiscoverPage(confirmed, other, candidates.size, false)
    }
}
