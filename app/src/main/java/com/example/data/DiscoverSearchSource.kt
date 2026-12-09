package com.example.data

/** One query path per source. Never replace an empty result with another provider. */
internal object DiscoverSearchSource {
    suspend fun fetch(criteria: DiscoverCriteria, offset: Int): DiscoverPage {
        val f = criteria.filters
        if (criteria.provider == "RadioBrowser") {
            val dto = RadioBrowserApiClient.service.searchStations(
                name = criteria.query.trim().takeIf { it.isNotBlank() },
                tag = f.genre.trim().takeIf { it.isNotBlank() },
                country = f.country.trim().takeIf { it.isNotBlank() && StationSearch.countryCode(it) == null },
                countrycode = StationSearch.countryCode(f.country),
                state = f.region.trim().takeIf { it.isNotBlank() },
                language = f.language.trim().takeIf { it.isNotBlank() },
                limit = StationSearch.PAGE_SIZE,
                offset = offset,
                order = if (criteria.mode == DiscoverMode.TRENDING) "clickcount" else "votes"
            )
            val pairs = dto.filter { it.urlResolved.isNotBlank() || it.url.isNotBlank() }.map {
                val station = it.toRadioStation()
                it to SearchHit(it.stationuuid.takeIf(String::isNotBlank)?.let { uuid -> "RadioBrowser:$uuid" }
                    ?: StationSearch.fallbackKey("RadioBrowser", station), station)
            }
            val confirmed = pairs.filter { StationSearch.radioBrowserMatch(it.first, criteria) }
            val other = pairs.filter { StationSearch.radioBrowserAlternative(it.first, criteria) }
            return DiscoverPage(confirmed.map { it.second }, other.map { it.second }, dto.size, dto.size == StationSearch.PAGE_SIZE)
        }

        val query = criteria.query.trim()
        val keyword = query.ifBlank { f.genre.ifBlank { f.city.ifBlank { f.region.ifBlank { f.country } } } }
        val candidates = when (criteria.provider) {
            "SomaFM" -> MultiSourceRadioClients.somaFmService.getChannels().channels.orEmpty().map {
                val station = it.toRadioStation().copy(country = "Estados Unidos", region = "", province = "", district = "")
                SearchHit(it.id.takeIf(String::isNotBlank)?.let { id -> "SomaFM:$id" }
                    ?: StationSearch.fallbackKey("SomaFM", station), station)
            }
            "iHeartRadio" -> MultiSourceRadioClients.iHeartService.getLiveStations(
                keywords = keyword.ifBlank { "music" }, limit = 40
            ).let { (it.hits ?: it.items).orEmpty() }.map {
                // Market name is not a country; the provider label is not a region.
                val original = it.toRadioStation()
                val knownGenres = it.genres.orEmpty().map { genre -> genre.name }.filter { name -> name.isNotBlank() }.joinToString(" / ")
                val station = original.copy(country = "", region = "", province = "", district = "",
                    genre = knownGenres.ifBlank { if (f.genre.isBlank()) original.genre else "" })
                SearchHit(if (it.id > 0) "iHeartRadio:${it.id}" else StationSearch.fallbackKey("iHeartRadio", station), station)
            }
            "FMStream" -> MultiSourceRadioClients.fmStreamService.searchFmStream(query = keyword.ifBlank { "pop" }).map {
                val station = it.toRadioStation().copy(country = it.country.trim(), region = "", province = "", district = it.city.trim())
                SearchHit(if (it.id > 0) "FMStream:${it.id}" else StationSearch.fallbackKey("FMStream", station), station)
            }
            "Curadas" -> {
                val curated = RadioRepository.getDefaultStations().mapIndexed { index, s -> s.copy(id = 9500 + index) } +
                    (MultiSourceRadioClients.fallbackGitHubCuratedList + MultiSourceRadioClients.fallbackFmStreamList)
                        .map { it.copy(region = "") }
                curated.map { SearchHit(StationSearch.fallbackKey("Curadas", it), it) }
            }
            else -> error("Unknown radio provider")
        }.filter { it.station.url.isNotBlank() }
        val missing = StationSearch.unsupported(criteria)
        val confirmed = if (missing.isEmpty()) candidates.filter { StationSearch.matches(it.station, query, f) } else emptyList()
        val other = candidates.filter { StationSearch.stationAlternative(it.station, criteria) }
        return DiscoverPage(confirmed, other, candidates.size, false)
    }
}
