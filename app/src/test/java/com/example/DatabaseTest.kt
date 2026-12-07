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
    fun testPrepopulate() = runBlocking {
        repo.checkAndPrepopulate()
        val stations = db.radioDao().getAllStations().first()
        println("STATION COUNT: ${stations.size}")
        assertTrue(stations.isNotEmpty())
    }
}
