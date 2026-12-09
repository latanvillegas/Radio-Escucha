package com.example

import com.example.data.*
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
}
