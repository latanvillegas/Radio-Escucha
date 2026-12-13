package studio.latanvillegas.openradio.data

import androidx.room.ColumnInfo

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "radio_stations", indices = [Index(value = ["source", "sourceId"], unique = true)])
data class RadioStation(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val url: String,
    val genre: String = "Varios",
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val country: String = "",
    val region: String = "",
    val province: String = "",
    val district: String = "",
    val faviconUrl: String = "",
    @ColumnInfo(defaultValue = "0") val isPinned: Boolean = false,
    val source: String? = null,
    val sourceId: String? = null
)
