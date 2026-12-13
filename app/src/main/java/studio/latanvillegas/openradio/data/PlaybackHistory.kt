package studio.latanvillegas.openradio.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "playback_history")
data class PlaybackHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val stationId: Long,
    val stationName: String,
    val stationGenre: String,
    val timestamp: Long = System.currentTimeMillis(),
    val stationSource: String? = null,
    val stationSourceId: String? = null,
    @ColumnInfo(defaultValue = "''") val stationUrl: String = "",
    @ColumnInfo(defaultValue = "''") val stationFaviconUrl: String = "",
    @ColumnInfo(defaultValue = "''") val stationCountry: String = "",
    @ColumnInfo(defaultValue = "''") val stationRegion: String = "",
    @ColumnInfo(defaultValue = "''") val stationProvince: String = "",
    @ColumnInfo(defaultValue = "''") val stationDistrict: String = ""
)
