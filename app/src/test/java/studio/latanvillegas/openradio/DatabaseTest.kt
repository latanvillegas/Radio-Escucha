package studio.latanvillegas.openradio

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import studio.latanvillegas.openradio.data.RadioDatabase
import studio.latanvillegas.openradio.data.RadioRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.StationIdentity
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DatabaseTest {
    private lateinit var db: RadioDatabase
    private lateinit var repo: RadioRepository

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RadioDatabase::class.java).allowMainThreadQueries().build()
        repo = RadioRepository(db.radioDao(), db.playbackHistoryDao())
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun pinOnlyFavoritesAndClearOnRemoval() = runBlocking {
        val id = repo.insert(studio.latanvillegas.openradio.data.RadioStation(name = "Test", url = "https://example.org/stream", isFavorite = true)).toInt()
        repo.togglePinned(id)
        assertTrue(repo.getStationById(id.toLong())!!.isPinned)
        repo.toggleFavorite(id)
        assertTrue(!repo.getStationById(id.toLong())!!.isPinned)
        repo.togglePinned(id)
        assertTrue(!repo.getStationById(id.toLong())!!.isPinned)
    }


    @Test
    fun migrationPreservesFavoritesAndPlaybackHistory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "radio_migration_test.db"
        context.deleteDatabase(name)
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { legacy ->
                legacy.execSQL("CREATE TABLE radio_stations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, url TEXT NOT NULL, genre TEXT NOT NULL, isFavorite INTEGER NOT NULL, isCustom INTEGER NOT NULL, country TEXT NOT NULL, region TEXT NOT NULL, province TEXT NOT NULL, district TEXT NOT NULL, faviconUrl TEXT NOT NULL)")
                legacy.execSQL("CREATE TABLE playback_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, stationId INTEGER NOT NULL, stationName TEXT NOT NULL, stationGenre TEXT NOT NULL, timestamp INTEGER NOT NULL)")
                legacy.execSQL("INSERT INTO radio_stations VALUES (1, 'Favorite station', 'https://example.org/radio', 'Rock', 1, 1, '', '', '', '', '')")
                legacy.execSQL("INSERT INTO playback_history VALUES (1, 1, 'Favorite station', 'Rock', 123)")
                legacy.version = 1
            }
            val migrated = Room.databaseBuilder(context, RadioDatabase::class.java, name)
                .addMigrations(RadioDatabase.MIGRATION_1_2, RadioDatabase.MIGRATION_2_3)
                .allowMainThreadQueries()
                .build()
            try {
                val station = migrated.radioDao().getStationById(1L)!!
                assertTrue(station.isFavorite)
                assertTrue(station.isCustom)
                assertTrue(!station.isPinned)
                org.junit.Assert.assertEquals("Favorite station", migrated.playbackHistoryDao().getRecentHistory().first().single().stationName)
                migrated.radioDao().togglePinned(1)
            } finally {
                migrated.close()
            }
            val reopened = Room.databaseBuilder(context, RadioDatabase::class.java, name)
                .addMigrations(RadioDatabase.MIGRATION_1_2, RadioDatabase.MIGRATION_2_3)
                .allowMainThreadQueries()
                .build()
            try {
                assertTrue(reopened.radioDao().getStationById(1L)!!.isPinned)
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun favoritesImportIsAtomicAndPreservesExistingRows() = runBlocking {
        val existing = RadioStation(name = "Saved station", url = "https://example.org/saved",
            source = "RadioBrowser", sourceId = "saved", isFavorite = false)
        val id = repo.insert(existing)
        val first = existing.copy(id = 0, name = "First import", sourceId = "first")
        val rejected = first.copy(name = "Rejected import", sourceId = "rejected")
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER reject_test_import BEFORE INSERT ON radio_stations " +
                "WHEN NEW.name = 'Rejected import' BEGIN SELECT RAISE(ABORT, 'test import failure'); END"
        )
        val failure = runCatching {
            studio.latanvillegas.openradio.data.StationTransfer.importFavorites(repo, listOf(existing, first, rejected))
        }.exceptionOrNull()
        assertNotNull(failure)
        assertTrue(failure!!.message.orEmpty().contains("test import failure"))
        assertEquals(listOf(existing.copy(id = id.toInt())), repo.allStations.first())

        db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_test_import")
        assertEquals(1, studio.latanvillegas.openradio.data.StationTransfer.importFavorites(repo, listOf(existing, first, first)))
        assertTrue(repo.getStationById(id)!!.isFavorite)
        assertEquals(2, repo.allStations.first().size)
    }

    @Test
    fun testPrepopulate() = runBlocking {
        repo.checkAndPrepopulate()
        val stations = db.radioDao().getAllStations().first()
        println("STATION COUNT: ${stations.size}")
        assertTrue(stations.isNotEmpty())
    }

    @Test
    fun providerIdentitySeparatesCollisionsAndBookmarkNeverDeletes() = runBlocking {
        val first = RadioStation(id = 12, name = "Same station", url = "https://example.org/stream",
            source = "RadioBrowser", sourceId = "original-id")
        val other = first.copy(source = "iHeartRadio")
        val saved = repo.saveToLibrary(first)
        val second = repo.saveToLibrary(other)
        assertNotEquals(saved.id, second.id)
        repo.togglePinned(saved.id)
        val changed = repo.saveToLibrary(first.copy(url = "https://example.org/new"))
        assertEquals(saved.id, changed.id)
        assertEquals("https://example.org/new", changed.url)
        assertTrue(changed.isPinned)
        val unfavorite = repo.saveFavorite(first)
        assertFalse(unfavorite.isFavorite)
        assertFalse(unfavorite.isPinned)
        assertNotNull(repo.getStationById(saved.id.toLong()))
        assertEquals("https://example.org/new", repo.getStationById(saved.id.toLong())!!.url)
        assertFalse(repo.saveToLibrary(changed).isFavorite)
        val cached = repo.saveToLibrary(first, refresh = false)
        assertEquals(changed.url, cached.url)
        assertEquals(2, repo.allStations.first().size)
    }

    @Test
    fun historyDoesNotMergeHomonymsAndResolvesSavedIdentity() = runBlocking {
        val first = RadioStation(id = 12, name = "Same station", url = "https://example.org/stream",
            source = "RadioBrowser", sourceId = "a")
        val second = first.copy(sourceId = "b")
        repo.insertHistory(first)
        repo.insertHistory(second)
        val history = repo.recentHistory.first()
        assertEquals(2, history.size)
        val entry = history.single { it.stationSourceId == "a" }
        assertEquals(0L, entry.stationId)
        assertEquals(first.url, repo.resolveHistory(entry)?.url)
        val saved = repo.saveToLibrary(first.copy(url = "https://example.org/new"))
        assertEquals(saved.id, repo.resolveHistory(entry)?.id)
        assertEquals(saved.url, repo.resolveHistory(entry)?.url)
        repo.insertHistory(first.copy(name = "Renamed"))
        assertEquals(2, repo.recentHistory.first().size)
    }

    @Test
    fun curatedReconciliationPreservesLocalIdsAndUnrelatedCustomRecords() = runBlocking {
        val curated = RadioRepository.getDefaultStations().first()
        val legacyId = db.radioDao().insertStation(curated.copy(source = null, sourceId = null, isFavorite = true, isPinned = true))
        val customId = repo.insert(curated.copy(source = null, sourceId = null, isCustom = true, isFavorite = true))
        repo.checkAndPrepopulate()
        val adopted = repo.getStationById(legacyId)!!
        assertEquals(curated.sourceId, adopted.sourceId)
        assertTrue(adopted.isFavorite && adopted.isPinned)
        assertNotNull(repo.getStationById(customId))
        val count = repo.allStations.first().size
        repo.checkAndPrepopulate()
        assertEquals(count, repo.allStations.first().size)
        val defaults = RadioRepository.getDefaultStations()
        assertTrue(defaults.all { StationIdentity.origin(it) != null })
        assertEquals(defaults.size, defaults.map { StationIdentity.origin(it) }.toSet().size)
    }

    @Test
    fun migrationFromV2PreservesPinnedAndAmbiguousLegacyRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "radio_migration_v2_test.db"
        context.deleteDatabase(name)
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { legacy ->
                legacy.execSQL("CREATE TABLE radio_stations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, url TEXT NOT NULL, genre TEXT NOT NULL, isFavorite INTEGER NOT NULL, isCustom INTEGER NOT NULL, country TEXT NOT NULL, region TEXT NOT NULL, province TEXT NOT NULL, district TEXT NOT NULL, faviconUrl TEXT NOT NULL, isPinned INTEGER NOT NULL DEFAULT 0)")
                legacy.execSQL("CREATE TABLE playback_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, stationId INTEGER NOT NULL, stationName TEXT NOT NULL, stationGenre TEXT NOT NULL, timestamp INTEGER NOT NULL)")
                legacy.execSQL("INSERT INTO radio_stations VALUES (7, 'Same', 'https://example.org/radio', 'Rock', 1, 1, '', '', '', '', '', 1)")
                legacy.execSQL("INSERT INTO radio_stations VALUES (8, 'Same', 'https://example.org/radio', 'Rock', 0, 1, '', '', '', '', '', 0)")
                legacy.execSQL("INSERT INTO playback_history VALUES (9, 7, 'Same', 'Rock', 123)")
                legacy.version = 2
            }
            val migrated = Room.databaseBuilder(context, RadioDatabase::class.java, name)
                .addMigrations(RadioDatabase.MIGRATION_2_3).allowMainThreadQueries().build()
            try {
                val rows = migrated.radioDao().getAllStations().first()
                assertEquals(setOf(7, 8), rows.map { it.id }.toSet())
                assertTrue(rows.single { it.id == 7 }.isPinned)
                assertTrue(rows.all { it.source == null && it.sourceId == null })
                val entry = migrated.playbackHistoryDao().getRecentHistory().first().single()
                assertEquals(9L, entry.id)
                assertEquals(7L, entry.stationId)
                assertNull(entry.stationSource)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

}
