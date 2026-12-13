package studio.latanvillegas.openradio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.data.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DiscoverCacheTest {
    @Test fun cachePreservesSourceIdentityAndIsolatedCriteriaIncludingEmptyResults() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val criteria = DiscoverCriteria(query = "radio", filters = StationFilters(country = "PE", region = "Cajamarca"))
        val station = RadioStation(id = 1, name = "Radio", url = "https://radio.example/live",
            source = "RadioBrowser", sourceId = "uuid")
        val page = DiscoverPage(listOf(SearchHit("RadioBrowser:uuid", station)),
            listOf(SearchHit("RadioBrowser:other", station.copy(id = 2))), 25, true)
        val empty = DiscoverPage(emptyList(), emptyList(), 0, false)
        DiscoverCacheManager.clear(context)
        try {
            DiscoverCacheManager.writePage(context, criteria, page)
            assertEquals(page, DiscoverCacheManager.readPage(context, criteria))
            assertNull(DiscoverCacheManager.readPage(context, criteria.copy(filters = criteria.filters.copy(region = "Lima"))))
            assertNull(DiscoverCacheManager.readPage(context, criteria.copy(provider = "SomaFM")))
            DiscoverCacheManager.writePage(context, criteria, empty)
            assertEquals(empty, DiscoverCacheManager.readPage(context, criteria))
            DiscoverCacheManager.clear(context)
            assertNull(DiscoverCacheManager.readPage(context, criteria))
        } finally {
            DiscoverCacheManager.clear(context)
        }
    }
}
