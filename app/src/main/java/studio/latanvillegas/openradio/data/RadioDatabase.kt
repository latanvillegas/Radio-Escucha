package studio.latanvillegas.openradio.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [RadioStation::class, PlaybackHistory::class], version = 3, exportSchema = false)
abstract class RadioDatabase : RoomDatabase() {
    abstract fun radioDao(): RadioDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE radio_stations ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE radio_stations ADD COLUMN source TEXT")
                db.execSQL("ALTER TABLE radio_stations ADD COLUMN sourceId TEXT")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_radio_stations_source_sourceId ON radio_stations (source, sourceId)")
                db.execSQL("ALTER TABLE playback_history ADD COLUMN stationSource TEXT")
                db.execSQL("ALTER TABLE playback_history ADD COLUMN stationSourceId TEXT")
                for (column in listOf("stationUrl", "stationFaviconUrl", "stationCountry", "stationRegion", "stationProvince", "stationDistrict")) {
                    db.execSQL("ALTER TABLE playback_history ADD COLUMN $column TEXT NOT NULL DEFAULT ''")
                }
                // Unknown legacy provider identities deliberately remain NULL.
            }
        }

        @Volatile
        private var INSTANCE: RadioDatabase? = null

        fun getDatabase(context: Context): RadioDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RadioDatabase::class.java,
                    "radio_database"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
