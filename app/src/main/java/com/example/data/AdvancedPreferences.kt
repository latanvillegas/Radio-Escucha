package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class SettingKey(val defaultValue: String, val allowed: Set<String>) {
    STARTUP("off", setOf("off", "on")),
    PLAYER_MODE("auto", setOf("auto", "compact", "expanded")),
    DENSITY("normal", setOf("compact", "normal", "comfortable")),
    ACCENT("theme", setOf("theme", "blue", "green", "violet", "amber")),
    RECONNECT("on", setOf("off", "on")),
    METADATA("on", setOf("off", "on")),
    ARTWORK("on", setOf("off", "on")),
    COPY_FORMAT("full", setOf("full", "title_artist", "title")),
    DATA_SAVER("off", setOf("off", "on")),
    WIFI_IMAGES("off", setOf("off", "on")),
    HISTORY("on", setOf("off", "on"));

    val storageKey get() = stringPreferencesKey("advanced_" + name.lowercase(java.util.Locale.ROOT))
}

data class AdvancedSettings(private val values: Map<SettingKey, String> = emptyMap()) {
    operator fun get(key: SettingKey): String = values[key] ?: key.defaultValue
    fun enabled(key: SettingKey): Boolean = get(key) == "on"
    fun with(key: SettingKey, value: String): AdvancedSettings {
        require(value in key.allowed)
        return AdvancedSettings(values + (key to value))
    }
}

class AdvancedPreferences(context: Context) {
    private val app = context.applicationContext
    val settings: Flow<AdvancedSettings> = app.dataStore.data.map { preferences ->
        AdvancedSettings(SettingKey.entries.associateWith { key ->
            preferences[key.storageKey]?.takeIf { it in key.allowed } ?: key.defaultValue
        })
    }

    suspend fun set(key: SettingKey, value: String) {
        require(value in key.allowed)
        app.dataStore.edit { it[key.storageKey] = value }
    }

    suspend fun reset() {
        app.dataStore.edit { preferences ->
            SettingKey.entries.forEach { preferences.remove(it.storageKey) }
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
