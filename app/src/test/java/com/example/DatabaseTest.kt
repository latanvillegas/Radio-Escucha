package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.RadioDatabase
import com.example.data.RadioRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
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
        val id = repo.insert(com.example.data.RadioStation(name = "Test", url = "https://example.org/stream", isFavorite = true)).toInt()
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
                .addMigrations(RadioDatabase.MIGRATION_1_2)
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
                .addMigrations(RadioDatabase.MIGRATION_1_2)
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
    fun testPrepopulate() = runBlocking {
        repo.checkAndPrepopulate()
        val stations = db.radioDao().getAllStations().first()
        println("STATION COUNT: ${stations.size}")
        assertTrue(stations.isNotEmpty())
    }
}
