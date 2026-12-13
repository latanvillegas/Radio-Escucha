package studio.latanvillegas.openradio.data

import android.content.Context
import java.io.File

/** Actual sizes of owned files. Database and installed languages are read-only here. */
data class SettingsStorageUsage(
    val imageBytes: Long,
    val discoverBytes: Long,
    val databaseBytes: Long,
    val languageBytes: Long
) {
    companion object {
        fun measure(context: Context): SettingsStorageUsage {
            val app = context.applicationContext
            fun size(root: File): Long = if (!root.exists()) 0L
                else root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            val databases = File(app.applicationInfo.dataDir, "databases")
            return SettingsStorageUsage(
                size(File(app.cacheDir, "station_logos_cache")),
                size(File(app.applicationInfo.dataDir, "shared_prefs/discover_cache_prefs.xml")),
                size(databases),
                size(File(app.filesDir, "language_packs"))
            )
        }
    }
}
