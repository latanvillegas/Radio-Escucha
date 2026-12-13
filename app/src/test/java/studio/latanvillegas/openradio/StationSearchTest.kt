package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.*
import org.junit.Assert.*
import org.junit.Test

class StationSearchTest {
    private val jaen = RadioStation(id = 1, name = "Radio Horizonte 88.3 FM", url = "https://radio.example/live",
        country = "Perú", region = "Cajamarca", province = "Jaén", district = "Jaén", genre = "Rock / Pop")
    private val other = jaen.copy(id = 2, name = "Radio Jaén", region = "Lima", province = "Miraflores", district = "Miraflores")
    private val spanish = jaen.copy(id = 3, country = "España", region = "Andalucía", province = "Jaén")
    private val unknown = jaen.copy(id = 4, province = "", district = "", name = "Radio Jaén")
    private val catalog = listOf(jaen, other, spanish, unknown)

    @Test fun accentsFrequencyAndCombinedFilters() {
        assertEquals(listOf(jaen), StationSearch.localResults(catalog, "Horizonte 88,3", StationFilters(country = "PE", region = "Cajamarca", genre = "rock")).filter { it.id != unknown.id })
        assertEquals(listOf(jaen), StationSearch.localResults(catalog, "Jaen, Cajamarca", StationFilters(genre = "rock")))
        assertFalse(StationSearch.matches(unknown, "", StationFilters(city = "Jaén")))
        assertFalse(StationSearch.matches(jaen.copy(district = ""), "", StationFilters(city = "Jaén")))
        assertFalse(StationSearch.matches(jaen, "88.30", StationFilters()))
    }

    @Test fun ambiguousPlaceRequiresQualifiedChoice() {
        val choices = StationSearch.locationChoices("Jaen", catalog)
        assertEquals(2, choices.size)
        assertEquals(setOf("Perú", "España"), choices.map { it.country }.toSet())
        val (effective, ambiguous) = StationSearch.effective(DiscoverCriteria(query = "Jaen, Cajamarca"), catalog)
        assertTrue(ambiguous.isEmpty())
        assertEquals("", effective.query)
        assertEquals("Jaén", effective.filters.city)
        assertEquals("Cajamarca", effective.filters.region)
        assertEquals("PE", StationSearch.countryCode(effective.filters.country))
    }

    @Test fun remoteCountryAndRegionAreNotCityEvidence() {
        val dto = RadioBrowserStationDto(stationuuid = "source-id", name = "Radio Jaén", countrycode = "PE",
            country = "Peru", state = "Cajamarca", tags = "pop,news,rock", language = "spanish")
        val criteria = DiscoverCriteria(query = "Radio", filters = StationFilters(country = "Perú", region = "Cajamarca", genre = "rock"))
        assertTrue(StationSearch.radioBrowserMatch(dto, criteria))
        assertFalse(StationSearch.radioBrowserMatch(dto, criteria.copy(filters = criteria.filters.copy(city = "Jaén"))))
        val city = criteria.copy(filters = criteria.filters.copy(city = "Jaén"))
        assertTrue("city" in StationSearch.unsupported(city))
        assertTrue(StationSearch.radioBrowserAlternative(dto, city))
        assertFalse(StationSearch.radioBrowserAlternative(dto.copy(state = "Lima"), city))
        assertFalse(StationSearch.radioBrowserAlternative(dto.copy(tags = "jazz"), city))
        assertFalse(StationSearch.radioBrowserAlternative(dto.copy(name = "Unrelated"), city))
        assertFalse(StationSearch.radioBrowserMatch(dto, criteria.copy(filters = criteria.filters.copy(region = "Lima"))))
    }

    @Test fun optionalCorrectionDoesNotChangeQueryOrFilters() {
        val filters = StationFilters(country = "PE", region = "Cajamarca")
        assertTrue("Jaén" in StationSearch.corrections("Jaenn", catalog, filters))
        assertTrue(StationSearch.corrections("Jaen", catalog, filters).isEmpty())
        assertEquals("PE", filters.country)
        assertEquals("Cajamarca", filters.region)
    }

    @Test fun cacheKeyIncludesAllCriteriaAndMode() {
        val base = DiscoverCriteria(query = "radio", filters = StationFilters(country = "PE", region = "Cajamarca", city = "Jaén", genre = "rock"))
        val variants = listOf(base, base.copy(provider = "FMStream"), base.copy(query = "other"),
            base.copy(mode = DiscoverMode.TRENDING), base.copy(filters = base.filters.copy(country = "ES")),
            base.copy(filters = base.filters.copy(region = "Lima")), base.copy(filters = base.filters.copy(city = "")),
            base.copy(filters = base.filters.copy(genre = "pop")), base.copy(filters = base.filters.copy(language = "es")))
        assertEquals(variants.size, variants.map { it.cacheKey }.toSet().size)
    }

    @Test fun paginationDeduplicatesOriginalIdsAndRanksExactNames() {
        val first = SearchHit("rb:first", jaen.copy(name = "Horizonte Internacional"))
        val exact = SearchHit("rb:exact", jaen.copy(name = "Horizonte"))
        val merged = StationSearch.append(listOf(first), listOf(first, exact))
        assertEquals(2, merged.size)
        assertEquals(exact, StationSearch.rank(merged, "Horizonte").first())
    }

    @Test fun unknownQualifiedPlaceNeverMatchesAnUnrelatedStationName() {
        val misleading = other.copy(name = "Radio Chachapoyas Amazonas", country = "Perú")
        val result = StationSearch.homeResult(listOf(misleading), "Chachapoyas, Amazonas, Perú", StationFilters())
        assertTrue(result.hits.isEmpty())
        assertEquals("Chachapoyas", result.effective.filters.city)
        assertEquals("Amazonas", result.effective.filters.region)
        assertEquals("", result.effective.query)
        assertEquals(listOf(jaen), StationSearch.localResults(catalog, "88,3", StationFilters(country = "PE")))
    }

    @Test fun conflictingLocationAndAmbiguousCityNeverFallThroughToText() {
        val conflict = StationSearch.homeResult(catalog, "Jaén, Cajamarca", StationFilters(country = "ES"))
        assertTrue(conflict.conflict)
        assertTrue(conflict.hits.isEmpty())
        val ambiguous = StationSearch.homeResult(catalog, "Jaén", StationFilters())
        assertEquals(2, ambiguous.locations.size)
        assertTrue(ambiguous.hits.isEmpty())
        val chosen = StationSearch.homeResult(catalog, "", StationFilters(country = "PE", region = "Cajamarca", city = "Jaén"))
        assertEquals(listOf(jaen), chosen.hits)
    }

    @Test fun qualifiedSyntaxDoesNotConsumeFrequencyOrKnownStationName() {
        val commaName = jaen.copy(name = "Horizonte, Rock")
        assertEquals(listOf(commaName), StationSearch.localResults(listOf(commaName), "Horizonte, Rock", StationFilters()))
        assertNull(StationSearch.qualifiedLocation("88,3"))
        assertEquals(listOf(other, jaen), StationSearch.localResults(listOf(other, jaen), "", StationFilters()))
    }

    @Test fun equivalentSpellingAndProviderKeywordsRetainConstraints() {
        val criteria = DiscoverCriteria(query = "Música 88,3", filters = StationFilters(country = "PE",
            region = "Áncash", city = "Huaraz", genre = "Rock", language = "Spanish"))
        val variants = StationSearch.equivalentRemoteCriteria(criteria)
        assertEquals(2, variants.size)
        assertEquals("musica 88.3", variants.last().query)
        assertEquals("ancash", variants.last().filters.region)
        assertEquals("Huaraz", variants.last().filters.city)
        assertEquals("PE", StationSearch.countryCode(variants.last().filters.country))
        assertEquals(listOf("Música 88,3", "Huaraz", "Rock", "PE"),
            StationSearch.providerKeywords(criteria.copy(provider = "FMStream")))
        assertEquals(listOf("Música 88,3", "Rock"),
            StationSearch.providerKeywords(criteria.copy(provider = "iHeartRadio")))
    }

    @Test fun paginatedResultsPromoteConfirmedIdentityAndRetainRawOffset() {
        val confirmed = SearchHit("rb:a", jaen)
        val alternate = SearchHit("rb:b", other)
        val start = DiscoverResult(criteria = DiscoverCriteria(query = "Radio"))
        val first = StationSearch.mergePage(start, DiscoverPage(listOf(confirmed), listOf(alternate), 25, true), false)
        val next = StationSearch.mergePage(first, DiscoverPage(listOf(confirmed, alternate), listOf(confirmed), 25, true), true)
        assertEquals(2, next.hits.size)
        assertTrue(next.alternatives.isEmpty())
        assertEquals(50, next.offset)
        assertTrue(next.hasMore)
        assertFalse(StationSearch.mergePage(next, DiscoverPage(emptyList(), emptyList(), 0, false), true).hasMore)
    }

    @Test fun oldCompletionCannotReplaceNewResultsOrClearNewLoadingState() {
        val current = DiscoverResult(criteria = DiscoverCriteria(query = "new"), loading = true)
        val stale = StationSearch.updateIfCurrent(current, 1L, 2L) {
            StationSearch.mergePage(it, DiscoverPage(listOf(SearchHit("old", jaen)), emptyList(), 25, true), false)
                .copy(loading = false, failure = DiscoverFailure.SOURCE)
        }
        assertEquals(current, stale)
        val finished = StationSearch.updateIfCurrent(stale, 2L, 2L) { it.copy(loading = false) }
        assertFalse(finished.loading)
        assertEquals("new", finished.criteria.query)
    }

}
