package studio.latanvillegas.openradio.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaybackHistoryDao {
    @Query("SELECT * FROM playback_history ORDER BY timestamp DESC LIMIT 50")
    fun getRecentHistory(): Flow<List<PlaybackHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryEntry(historyEntry: PlaybackHistory)

    @Query("DELETE FROM playback_history WHERE stationSource = :source AND stationSourceId = :sourceId")
    suspend fun deleteByOrigin(source: String, sourceId: String)

    @Query("DELETE FROM playback_history WHERE stationId = :stationId AND stationName = :stationName AND stationSource IS NULL")
    suspend fun deleteLegacy(stationId: Long, stationName: String)

    @Query("DELETE FROM playback_history WHERE id NOT IN (SELECT id FROM playback_history ORDER BY timestamp DESC LIMIT 50)")
    suspend fun trimOldHistory()

    @Transaction
    suspend fun recordStationPlay(historyEntry: PlaybackHistory) {
        val origin = StationIdentity.origin(historyEntry.stationSource, historyEntry.stationSourceId)
        if (origin != null) deleteByOrigin(origin.source, origin.originalId)
        if (historyEntry.stationId > 0) deleteLegacy(historyEntry.stationId, historyEntry.stationName)
        insertHistoryEntry(historyEntry)
        trimOldHistory()
    }

    @Query("DELETE FROM playback_history")
    suspend fun clearHistory()
}
