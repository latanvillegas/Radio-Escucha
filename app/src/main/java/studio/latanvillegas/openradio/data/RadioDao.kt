package studio.latanvillegas.openradio.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

@Dao
interface RadioDao {
    @Query("SELECT * FROM radio_stations ORDER BY name ASC")
    fun getAllStations(): Flow<List<RadioStation>>

    @Query("UPDATE radio_stations SET isPinned = NOT isPinned WHERE id = :id AND isFavorite = 1")
    suspend fun togglePinned(id: Int)

    @Query("UPDATE radio_stations SET isFavorite = NOT isFavorite, isPinned = CASE WHEN isFavorite = 1 THEN 0 ELSE isPinned END WHERE id = :id")
    suspend fun toggleFavorite(id: Int)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStation(station: RadioStation): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStations(stations: List<RadioStation>)

    @Update
    suspend fun updateStation(station: RadioStation)

    @Delete
    suspend fun deleteStation(station: RadioStation)

    @Query("DELETE FROM radio_stations WHERE id = :id")
    suspend fun deleteStationById(id: Int)

    @Query("DELETE FROM radio_stations WHERE isCustom = 0")
    suspend fun deleteDefaultStations()

    @Query("SELECT * FROM radio_stations WHERE id = :id")
    suspend fun getStationById(id: Long): RadioStation?

    @Query("SELECT * FROM radio_stations WHERE source = :source AND sourceId = :sourceId LIMIT 1")
    suspend fun getByOrigin(source: String, sourceId: String): RadioStation?

    @Query("SELECT * FROM radio_stations")
    suspend fun snapshot(): List<RadioStation>

    @Transaction
    suspend fun saveFavorite(station: RadioStation, toggle: Boolean, refresh: Boolean,
                             keepExistingFavorite: Boolean): RadioStation {
        val origin = StationIdentity.origin(station)
        val existing = if (origin != null) getByOrigin(origin.source, origin.originalId)
            else getStationById(station.id.toLong())?.takeIf { StationIdentity.same(it, station) }
        if (existing == null) {
            val created = StationIdentity.ensureLocalOrigin(station.copy(id = 0, isCustom = true,
                isFavorite = true, isPinned = false))
            val id = insertStation(created)
            return created.copy(id = id.toInt())
        }
        val favorite = when {
            toggle -> !existing.isFavorite
            keepExistingFavorite -> existing.isFavorite
            else -> true
        }
        val metadata = if (refresh && origin != null && origin.source != "local") {
            station.copy(id = existing.id, isCustom = existing.isCustom)
        } else existing
        val updated = metadata.copy(isFavorite = favorite, isPinned = favorite && existing.isPinned)
        updateStation(updated)
        return updated
    }

    /** One Room transaction: a failed or cancelled import cannot leave a partial library. */
    @Transaction
    suspend fun importFavorites(stations: List<RadioStation>): Int {
        var added = 0
        for (station in stations) {
            currentCoroutineContext().ensureActive()
            val origin = StationIdentity.origin(station)
            val existing = if (origin != null) getByOrigin(origin.source, origin.originalId)
                else getStationById(station.id.toLong())?.takeIf { StationIdentity.same(it, station) }
            saveFavorite(station, toggle = false, refresh = false, keepExistingFavorite = false)
            if (existing == null) added++
        }
        currentCoroutineContext().ensureActive()
        return added
    }

    @Transaction
    suspend fun reconcileCatalog(defaults: List<RadioStation>) {
        val rows = snapshot()
        val legacy = rows.filter { StationIdentity.origin(it) == null && !it.isCustom }
        for (station in defaults) {
            val origin = requireNotNull(StationIdentity.origin(station))
            val byOrigin = getByOrigin(origin.source, origin.originalId)
            val matches = legacy.filter { StationIdentity.legacyCatalogMatch(it, station) }
            val existing = byOrigin ?: matches.singleOrNull()?.takeIf { candidate ->
                defaults.count { StationIdentity.legacyCatalogMatch(candidate, it) } == 1
            }
            if (existing == null) {
                insertStations(listOf(station))
            } else {
                val updated = station.copy(id = existing.id, isFavorite = existing.isFavorite,
                    isPinned = existing.isPinned, isCustom = existing.isCustom)
                if (updated != existing) updateStation(updated)
            }
        }
        // No destructive cleanup of user rows or ambiguous legacy records.
    }
}
