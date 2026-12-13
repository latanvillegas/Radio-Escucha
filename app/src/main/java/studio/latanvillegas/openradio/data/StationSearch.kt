package studio.latanvillegas.openradio.data

import java.text.Normalizer
import java.util.Locale

internal data class StationFilters(
    val country: String = "",
    val region: String = "",
    val city: String = "",
    val genre: String = "",
    val language: String = ""
) {
    val active: Boolean get() = listOf(country, region, city, genre, language).any { it.isNotBlank() }
}

internal enum class DiscoverMode { VOTED, TRENDING }
internal data class DiscoverCriteria(
    val provider: String = "RadioBrowser",
    val query: String = "",
    val filters: StationFilters = StationFilters(),
    val mode: DiscoverMode = DiscoverMode.VOTED
) {
    val constrained get() = query.isNotBlank() || filters.active
    val cacheKey get() = "search-v3:" + listOf(provider, query, filters.country, filters.region,
        filters.city, filters.genre, filters.language, mode.name).joinToString("") {
        val value = it.trim()
        "${value.length}:$value"
    }
}
internal data class SearchHit(val key: String, val station: RadioStation)
internal enum class DiscoverFailure { OFFLINE, SOURCE, DATA_SAVER }
internal data class HomeSearchResult(val query: String = "", val filters: StationFilters = StationFilters(),
    val effective: DiscoverCriteria = DiscoverCriteria(), val locations: List<StationFilters> = emptyList(),
    val hits: List<RadioStation> = emptyList(), val conflict: Boolean = false)
internal data class DiscoverResult(
    val criteria: DiscoverCriteria = DiscoverCriteria(),
    val effectiveCriteria: DiscoverCriteria = criteria,
    val hits: List<SearchHit> = emptyList(),
    val alternatives: List<SearchHit> = emptyList(),
    val locations: List<StationFilters> = emptyList(),
    val corrections: List<String> = emptyList(),
    val unsupported: Set<String> = emptySet(),
    val loading: Boolean = false,
    val failure: DiscoverFailure? = null,
    val cached: Boolean = false,
    val offset: Int = 0,
    val hasMore: Boolean = false,
    val visibleCount: Int = 25,
    val locationConflict: Boolean = false,
    val initialized: Boolean = false,
    val locationFailed: Boolean = false
)
internal data class DiscoverPage(
    val hits: List<SearchHit>,
    val alternatives: List<SearchHit>,
    val consumed: Int,
    val hasMore: Boolean
)

internal object StationSearch {
    const val PAGE_SIZE = 25
    private val accents = Regex("\\p{M}+")
    private val words = Regex("[\\p{L}\\p{N}]+(?:[.,][0-9]+)?")
    fun normalize(text: String): String = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
        .replace(accents, "").lowercase(Locale.ROOT)
    fun tokens(text: String): List<String> = words.findAll(normalize(text)).map { it.value.replace(',', '.') }.toList()
    private fun containsWords(text: String, query: String): Boolean {
        val available = tokens(text)
        val requestedWords = tokens(query)
        if (query.isNotBlank() && requestedWords.isEmpty()) return false
        return requestedWords.all { requested -> available.any { actual ->
            if (requested.first().isDigit()) actual == requested else actual.startsWith(requested)
        } }
    }
    private fun same(a: String, b: String) = a.isNotBlank() && normalize(a) == normalize(b)

    private val countryAliases by lazy {
        buildMap<String, String> {
            for (code in Locale.getISOCountries()) {
                put(normalize(code), code)
                val country = Locale("", code)
                for (language in listOf("en", "es", "fr", "it", "pt", Locale.getDefault().language)) {
                    val name = country.getDisplayCountry(Locale.forLanguageTag(language))
                    if (name.isNotBlank()) put(normalize(name), code)
                }
            }
        }
    }
    fun countryCode(name: String): String? = countryAliases[normalize(name)]
    fun sameCountry(a: String, b: String): Boolean {
        if (same(a, b)) return true
        val first = countryCode(a)
        return first != null && first == countryCode(b)
    }
    fun matchesLocation(station: RadioStation, filters: StationFilters): Boolean =
        (filters.country.isBlank() || sameCountry(station.country, filters.country)) &&
        (filters.region.isBlank() || same(station.region, filters.region)) &&
        (filters.city.isBlank() || same(station.district, filters.city))

    fun matches(station: RadioStation, query: String, filters: StationFilters, nameOnly: Boolean = false): Boolean {
        if (!matchesLocation(station, filters)) return false
        if (filters.genre.isNotBlank() && !containsWords(station.genre, filters.genre)) return false
        if (filters.language.isNotBlank()) return false // No verified language field in the local model.
        val fields = if (nameOnly) station.name else listOf(station.name, station.genre, station.country,
            station.region, station.province, station.district).joinToString(" ")
        return containsWords(fields, query)
    }

    /** Only infer geographic fields from known catalogue metadata, never from a station name. */
    fun locationChoices(query: String, stations: List<RadioStation>): List<StationFilters> {
        val raw = query.trim()
        if (raw.isEmpty()) return emptyList()
        val parts = raw.split(',').map(::normalize).filter { it.isNotBlank() }
        if (parts.isEmpty()) return emptyList()
        val q = normalize(raw)
        val candidates = stations.flatMap { station ->
            buildList {
                if (station.country.isNotBlank()) add(StationFilters(country = station.country))
                if (station.region.isNotBlank()) add(StationFilters(country = station.country, region = station.region))
                // A province is not sufficient evidence of a particular city.
                station.district.takeIf { it.isNotBlank() }?.let { city ->
                    add(StationFilters(country = station.country, region = station.region, city = city))
                }
            }
        }.distinctBy { listOf(countryCode(it.country) ?: normalize(it.country), normalize(it.region), normalize(it.city)) }
        return candidates.filter { location ->
            val path = listOf(location.city, location.region, location.country).filter { it.isNotBlank() }
            val first = path.firstOrNull().orEmpty()
            if (parts.size == 1) {
                same(first, q) || (location.city.isBlank() && location.region.isBlank() && sameCountry(location.country, raw))
            } else {
                same(first, parts.first()) && parts.drop(1).all { part ->
                    same(location.region, part) || sameCountry(location.country, part)
                }
            }
        }
    }

    fun mergeLocation(filters: StationFilters, location: StationFilters) = filters.copy(
        country = filters.country.ifBlank { location.country },
        region = filters.region.ifBlank { location.region },
        city = filters.city.ifBlank { location.city }
    )
    /** Comma-qualified place syntax, never a decimal frequency or arbitrary station text. */
    fun qualifiedLocation(query: String): StationFilters? {
        val parts = query.split(',').map(String::trim)
        if (parts.size !in 2..3 || parts.any { it.isBlank() || it.any(Char::isDigit) || !it.any(Char::isLetter) }) return null
        if (parts.size == 3) {
            if (countryCode(parts[2]) == null) return null
            return StationFilters(country = parts[2], region = parts[1], city = parts[0])
        }
        return if (countryCode(parts[1]) != null) StationFilters(country = parts[1], city = parts[0])
            else StationFilters(region = parts[1], city = parts[0])
    }

    private fun compatible(filters: StationFilters, place: StationFilters): Boolean =
        (filters.country.isBlank() || place.country.isBlank() || sameCountry(filters.country, place.country)) &&
        (filters.region.isBlank() || place.region.isBlank() || same(filters.region, place.region)) &&
        (filters.city.isBlank() || place.city.isBlank() || same(filters.city, place.city))

    private fun interpretedPlaces(query: String, known: List<RadioStation>): List<StationFilters> {
        // A known exact station name takes precedence over comma syntax.
        if (known.any { same(it.name, query) }) return emptyList()
        return locationChoices(query, known).ifEmpty {
            if (tokens(query).any { it in setOf("radio", "fm", "am") }) emptyList()
            else listOfNotNull(qualifiedLocation(query))
        }
    }

    fun locationConflict(criteria: DiscoverCriteria, known: List<RadioStation>): Boolean {
        val places = interpretedPlaces(criteria.query, known)
        return places.isNotEmpty() && places.none { compatible(criteria.filters, it) }
    }

    fun effective(criteria: DiscoverCriteria, known: List<RadioStation>): Pair<DiscoverCriteria, List<StationFilters>> {
        val choices = interpretedPlaces(criteria.query, known).filter { compatible(criteria.filters, it) }
        return if (choices.size == 1) criteria.copy(query = "", filters = mergeLocation(criteria.filters, choices.single())) to emptyList()
        else criteria to choices.take(12)
    }

    fun homeResult(stations: List<RadioStation>, query: String, filters: StationFilters): HomeSearchResult {
        val criteria = DiscoverCriteria(query = query, filters = filters)
        val (effective, choices) = effective(criteria, stations)
        val conflict = locationConflict(criteria, stations)
        val hits = if (conflict || choices.size > 1) emptyList() else stations.filter {
            matches(it, effective.query, effective.filters)
        }.let { rows ->
            if (!criteria.constrained) rows
            else rows.sortedWith(compareByDescending<RadioStation> { same(it.name, query) }
                .thenByDescending { normalize(it.name).startsWith(normalize(query)) }
                .thenBy { normalize(it.name) })
        }
        return HomeSearchResult(query, filters, effective, choices, hits, conflict)
    }

    fun localResults(stations: List<RadioStation>, query: String, filters: StationFilters): List<RadioStation> =
        homeResult(stations, query, filters).hits

    /** Preserve server-side criteria; only vary equivalent spelling and decimal punctuation. */
    fun equivalentRemoteCriteria(criteria: DiscoverCriteria): List<DiscoverCriteria> {
        fun spelling(text: String): String = normalize(text).replace(Regex("(?<=\\d),(?=\\d)"), ".")
        val f = criteria.filters
        return listOf(criteria, criteria.copy(query = spelling(criteria.query), filters = f.copy(
            country = spelling(f.country), region = spelling(f.region), genre = spelling(f.genre),
            language = spelling(f.language)))).distinctBy {
            listOf(it.query, it.filters.country, it.filters.region, it.filters.genre, it.filters.language)
                .map { value -> value.lowercase(Locale.ROOT) }
        }
    }

    fun providerKeywords(criteria: DiscoverCriteria): List<String> {
        val f = supportedCriteria(criteria).filters
        return listOf(criteria.query, f.city, f.genre, f.country).map(String::trim)
            .filter(String::isNotBlank).distinctBy(::normalize).take(4)
    }

    fun isCurrentGeneration(expected: Long, current: Long): Boolean = expected == current

    /** Central page reducer; stale successes and stale failures must not alter the active search. */
    fun updateIfCurrent(result: DiscoverResult, expected: Long, current: Long,
                        update: (DiscoverResult) -> DiscoverResult): DiscoverResult =
        if (isCurrentGeneration(expected, current)) update(result) else result

    fun mergePage(result: DiscoverResult, page: DiscoverPage, appendPage: Boolean): DiscoverResult {
        val hits = rank(append(if (appendPage) result.hits else emptyList(), page.hits), result.effectiveCriteria.query)
        val keys = hits.mapTo(hashSetOf()) { it.key }
        val alternatives = append(if (appendPage) result.alternatives else emptyList(), page.alternatives)
            .filterNot { it.key in keys }
        return result.copy(hits = hits, alternatives = alternatives, cached = false, failure = null,
            offset = (if (appendPage) result.offset else 0) + page.consumed,
            hasMore = page.hasMore && page.consumed > 0,
            visibleCount = if (appendPage) result.visibleCount + PAGE_SIZE else PAGE_SIZE)
    }

    /** Suggestions are optional, bounded and derived only from local, known metadata. */
    fun corrections(query: String, stations: List<RadioStation>, filters: StationFilters): List<String> {
        val q = normalize(query)
        if (q.length !in 4..50 || q.any(Char::isDigit) || tokens(q).isEmpty() ||
            localResults(stations, query, filters).isNotEmpty()) return emptyList()
        val limit = if (q.length >= 7) 2 else 1
        fun distance(a: String, b: String): Int {
            if (kotlin.math.abs(a.length - b.length) > limit) return limit + 1
            var prev = IntArray(b.length + 1) { it }
            for (i in a.indices) {
                val row = IntArray(b.length + 1)
                row[0] = i + 1
                for (j in b.indices) row[j + 1] = minOf(row[j] + 1, prev[j + 1] + 1,
                    prev[j] + if (a[i] == b[j]) 0 else 1)
                prev = row
            }
            return prev.last()
        }
        return stations.asSequence().filter { matchesLocation(it, filters) }
            .flatMap { station ->
                sequenceOf(station.name, station.country, station.region, station.district)
            }.filter { it.isNotBlank() && it.length <= 80 }.distinctBy(::normalize)
            .map { it to distance(q, normalize(it)) }
            .filter { it.second in 1..limit }.sortedWith(compareBy<Pair<String, Int>> { it.second }.thenBy { it.first })
            .take(3).map { it.first }.toList()
    }

    fun unsupported(criteria: DiscoverCriteria): Set<String> = buildSet {
        val f = criteria.filters
        // RadioBrowser exposes country/state but no verified city field. Other
        // sources only expose a subset, and cannot apply all filters server-side.
        if (f.city.isNotBlank() && criteria.provider !in setOf("Curadas", "FMStream")) add("city")
        if (f.region.isNotBlank() && criteria.provider !in setOf("Curadas", "RadioBrowser")) add("region")
        if (f.country.isNotBlank() && criteria.provider in setOf("iHeartRadio", "SomaFM")) add("country")
        if (f.language.isNotBlank() && criteria.provider != "RadioBrowser") add("language")
    }

    fun supportedCriteria(criteria: DiscoverCriteria): DiscoverCriteria {
        val missing = unsupported(criteria)
        val f = criteria.filters
        return criteria.copy(filters = f.copy(
            country = f.country.takeUnless { "country" in missing }.orEmpty(),
            region = f.region.takeUnless { "region" in missing }.orEmpty(),
            city = f.city.takeUnless { "city" in missing }.orEmpty(),
            language = f.language.takeUnless { "language" in missing }.orEmpty()
        ))
    }

    // An unconfirmed alternative must satisfy every supported criterion. It is not an
    // unrelated station that happened to be returned by a broad provider search.
    fun radioBrowserAlternative(dto: RadioBrowserStationDto, criteria: DiscoverCriteria): Boolean =
        unsupported(criteria).isNotEmpty() && radioBrowserMatch(dto, supportedCriteria(criteria))

    fun stationAlternative(station: RadioStation, criteria: DiscoverCriteria): Boolean {
        val supported = supportedCriteria(criteria)
        return unsupported(criteria).isNotEmpty() && matches(station, supported.query, supported.filters)
    }

    fun radioBrowserMatch(dto: RadioBrowserStationDto, criteria: DiscoverCriteria): Boolean {
        val f = criteria.filters
        if (f.city.isNotBlank()) return false // A state or station name is not a confirmed city.
        if (f.country.isNotBlank() && !sameCountry(dto.countrycode.ifBlank { dto.country }, f.country)) return false
        if (f.region.isNotBlank() && !same(dto.state, f.region)) return false
        if (f.genre.isNotBlank() && !containsWords(dto.tags, f.genre)) return false
        if (f.language.isNotBlank() && !containsWords(dto.language, f.language)) return false
        return containsWords(dto.name, criteria.query)
    }
    fun append(previous: List<SearchHit>, next: List<SearchHit>): List<SearchHit> = (previous + next).distinctBy { it.key }
    // Stable sort: server popularity remains the tie breaker, not a substitute for relevance.
    fun rank(hits: List<SearchHit>, query: String): List<SearchHit> {
        if (query.isBlank()) return hits
        val q = normalize(query)
        return hits.sortedWith(compareByDescending<SearchHit> { normalize(it.station.name) == q }
            .thenByDescending { normalize(it.station.name).startsWith(q) })
    }
    fun fallbackKey(provider: String, station: RadioStation): String =
        "$provider:${station.id}:${station.url}:${station.name}"
}
