package studio.latanvillegas.openradio.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class SettingKey(val defaultValue: String, val allowed: Set<String>) {
    STARTUP("off", setOf("off", "on")),
    PLAYER_MODE("auto", setOf("auto", "compact", "expanded")),
    AUTO_HIDE_NAVIGATION("on", setOf("off", "on")),
    DENSITY("normal", setOf("compact", "normal", "comfortable")),
    ACCENT("theme", setOf("theme", "blue", "green", "violet", "amber")),
    RECONNECT("on", setOf("off", "on")),
    METADATA("on", setOf("off", "on")),
    ARTWORK("on", setOf("off", "on")),
    COPY_FORMAT("full", setOf("full", "title_artist", "title")),
    DATA_SAVER("off", setOf("off", "on")),
    WIFI_IMAGES("off", setOf("off", "on")),
    HISTORY("on", setOf("off", "on")),
    CUSTOM_PALETTE("off", setOf("off")),
    THEME_SCHEDULE("off", setOf("off")),
    APPEARANCE_MODE("manual", setOf("manual", "custom", "schedule")),
    PALETTE_LIBRARY("", setOf("")),
    BACKGROUND_PLAYBACK("on", setOf("off", "on")),
    UPDATE_NOTICES("on", setOf("off", "on"));

    fun accepts(value: String): Boolean = when (this) {
        CUSTOM_PALETTE -> value == "off" || CustomThemePalette.parse(value) != null
        THEME_SCHEDULE -> value == "off" || ThemeSchedule.parse(value) != null
        PALETTE_LIBRARY -> PaletteLibrary.decode(value) != null
        else -> value in allowed
    }

    val storageKey get() = stringPreferencesKey("advanced_" + name.lowercase(java.util.Locale.ROOT))
}

data class AdvancedSettings(private val values: Map<SettingKey, String> = emptyMap()) {
    operator fun get(key: SettingKey): String = values[key] ?: key.defaultValue
    fun enabled(key: SettingKey): Boolean = get(key) == "on"
    fun with(key: SettingKey, value: String): AdvancedSettings {
        require(key.accepts(value))
        return AdvancedSettings(appearanceChange(this, key, value).let { values + it })
    }
}

/** Keep saved custom colors and schedules when switching modes. A single transaction selects the active mode. */
private fun appearanceChange(current: AdvancedSettings, key: SettingKey, value: String): Map<SettingKey, String> {
    val mode = current[SettingKey.APPEARANCE_MODE]
    return when (key) {
        SettingKey.CUSTOM_PALETTE -> if (value != "off")
            mapOf(key to value, SettingKey.APPEARANCE_MODE to "custom")
        else if (mode == "custom") mapOf(SettingKey.APPEARANCE_MODE to "manual") else emptyMap()
        SettingKey.THEME_SCHEDULE -> if (value != "off")
            mapOf(key to value, SettingKey.APPEARANCE_MODE to "schedule")
        else if (mode == "schedule") mapOf(SettingKey.APPEARANCE_MODE to "manual") else emptyMap()
        SettingKey.ACCENT -> if (mode == "custom") mapOf(key to value, SettingKey.APPEARANCE_MODE to "manual")
        else mapOf(key to value)
        SettingKey.APPEARANCE_MODE -> {
            require(value != "custom" || CustomThemePalette.parse(current[SettingKey.CUSTOM_PALETTE]) != null)
            require(value != "schedule" || ThemeSchedule.parse(current[SettingKey.THEME_SCHEDULE]) != null)
            mapOf(key to value)
        }
        else -> mapOf(key to value)
    }
}

class AdvancedPreferences(context: Context) {
    private val app = context.applicationContext
    private fun read(preferences: Preferences): AdvancedSettings {
        val values = SettingKey.entries.associateWith { key ->
            val stored = preferences[key.storageKey]
            val normalized = if (key == SettingKey.THEME_SCHEDULE && stored != null)
                ThemeSchedule.parse(stored)?.encode() ?: stored else stored
            normalized?.takeIf(key::accepts) ?: key.defaultValue
        }
        val mode = values[SettingKey.APPEARANCE_MODE]
        val valid = when (mode) {
            "custom" -> CustomThemePalette.parse(values.getValue(SettingKey.CUSTOM_PALETTE)) != null
            "schedule" -> ThemeSchedule.parse(values.getValue(SettingKey.THEME_SCHEDULE)) != null
            else -> true
        }
        return AdvancedSettings(if (valid) values else values + (SettingKey.APPEARANCE_MODE to "manual"))
    }

    val settings: Flow<AdvancedSettings> = app.dataStore.data.map(::read)

    suspend fun set(key: SettingKey, value: String) {
        require(key.accepts(value))
        app.dataStore.edit { preferences ->
            val current = read(preferences)
            appearanceChange(current, key, value).forEach { (item, stored) ->
                preferences[item.storageKey] = stored
            }
        }
    }

    suspend fun reset() {
        app.dataStore.edit { preferences ->
            // Saved palettes belong to the user even when the active theme is reset.
            for (key in SettingKey.entries) {
                if (key != SettingKey.PALETTE_LIBRARY) preferences.remove(key.storageKey)
            }
            listOf("app_theme", "font_size", "icon_size").forEach {
                preferences.remove(stringPreferencesKey(it))
            }
            preferences.remove(androidx.datastore.preferences.core.booleanPreferencesKey("station_animations_enabled"))
        }
    }
}

fun AdvancedSettings.allowExternalLookup(context: Context): Boolean =
    enabled(SettingKey.METADATA) && (!enabled(SettingKey.DATA_SAVER) || isUnmetered(context))

fun AdvancedSettings.allowImages(context: Context): Boolean =
    enabled(SettingKey.ARTWORK) &&
        (!enabled(SettingKey.DATA_SAVER) || isUnmetered(context)) &&
        (!enabled(SettingKey.WIFI_IMAGES) || isWifi(context))

private fun capabilities(context: Context): NetworkCapabilities? {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
    return manager.getNetworkCapabilities(manager.activeNetwork)
}

private fun isUnmetered(context: Context): Boolean =
    capabilities(context)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true

private fun isWifi(context: Context): Boolean =
    capabilities(context)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
