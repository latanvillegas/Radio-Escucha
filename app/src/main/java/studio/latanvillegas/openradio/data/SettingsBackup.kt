package studio.latanvillegas.openradio.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.squareup.moshi.JsonReader
import kotlinx.coroutines.flow.first
import okio.Buffer
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** A versioned, portable preference-only snapshot. Never includes stations, history or credentials. */
internal object SettingsBackup {
    const val MAX_BYTES = 32 * 1024
    private val advancedKeys = SettingKey.entries.associateBy { it.storageKey.name }
    private val defaults = linkedMapOf(
        "app_theme" to AppTheme.COSMICO.name,
        "font_size" to AppFontSize.NORMAL.name,
        "icon_size" to AppIconSize.NORMAL.name,
        "station_animations_enabled" to "true"
    ) + advancedKeys.mapValues { it.value.defaultValue }

    private val appearanceModeKeys = setOf(SettingKey.CUSTOM_PALETTE.storageKey.name,
        SettingKey.THEME_SCHEDULE.storageKey.name, SettingKey.APPEARANCE_MODE.storageKey.name)
    private val libraryKey = SettingKey.PALETTE_LIBRARY.storageKey.name
    private val newKeys = setOf(SettingKey.BACKGROUND_PLAYBACK.storageKey.name, SettingKey.UPDATE_NOTICES.storageKey.name)
    private val v4Keys = defaults.keys - SettingKey.AUTO_HIDE_NAVIGATION.storageKey.name
    private val v3Keys = v4Keys - newKeys
    private val v2Keys = v3Keys - libraryKey
    private val v1Keys = v2Keys - appearanceModeKeys
    private val manualAppearance = mapOf(SettingKey.APPEARANCE_MODE.storageKey.name to "manual")
    private val migratedAppearance = defaults.filterKeys { it in appearanceModeKeys }

    private fun compatibleModes(values: Map<String, String>): Boolean = when (values[SettingKey.APPEARANCE_MODE.storageKey.name]) {
        "manual" -> true
        "custom" -> CustomThemePalette.parse(values[SettingKey.CUSTOM_PALETTE.storageKey.name].orEmpty()) != null
        "schedule" -> ThemeSchedule.parse(values[SettingKey.THEME_SCHEDULE.storageKey.name].orEmpty()) != null
        else -> false
    }

    val groups = linkedMapOf(
        "general" to setOf(SettingKey.STARTUP.storageKey.name, SettingKey.PLAYER_MODE.storageKey.name, SettingKey.AUTO_HIDE_NAVIGATION.storageKey.name),
        "appearance" to (setOf("app_theme", SettingKey.ACCENT.storageKey.name, libraryKey) + appearanceModeKeys),
        "accessibility" to setOf("font_size", "icon_size", "station_animations_enabled", SettingKey.DENSITY.storageKey.name),
        "playback" to setOf(SettingKey.RECONNECT.storageKey.name, SettingKey.BACKGROUND_PLAYBACK.storageKey.name),
        "updates" to setOf(SettingKey.UPDATE_NOTICES.storageKey.name),
        "music" to setOf(SettingKey.METADATA.storageKey.name, SettingKey.ARTWORK.storageKey.name, SettingKey.COPY_FORMAT.storageKey.name),
        "network" to setOf(SettingKey.DATA_SAVER.storageKey.name, SettingKey.WIFI_IMAGES.storageKey.name),
        "privacy" to setOf(SettingKey.HISTORY.storageKey.name)
    )

    // Opt in explicitly so new preferences cannot silently relax existing restrictions.
    private val balancedKeys = groups.getValue("accessibility") + setOf(
        "app_theme", SettingKey.ACCENT.storageKey.name,
        SettingKey.RECONNECT.storageKey.name, SettingKey.COPY_FORMAT.storageKey.name
    )

    val profiles = linkedMapOf(
        "balanced" to (defaults.filterKeys { it in balancedKeys } + manualAppearance),
        "battery" to (mapOf("app_theme" to AppTheme.AMOLED_PURE.name, "station_animations_enabled" to "false",
            SettingKey.ARTWORK.storageKey.name to "off", SettingKey.METADATA.storageKey.name to "off") + manualAppearance),
        "data" to mapOf(SettingKey.DATA_SAVER.storageKey.name to "on", SettingKey.WIFI_IMAGES.storageKey.name to "on"),
        "night" to (mapOf("app_theme" to AppTheme.AMOLED_PURE.name, "station_animations_enabled" to "false") + manualAppearance),
        "accessible" to mapOf("font_size" to AppFontSize.MUY_GRANDE.name, "icon_size" to AppIconSize.GRANDE.name,
            "station_animations_enabled" to "false", SettingKey.DENSITY.storageKey.name to "comfortable")
    )

    private fun allowed(key: String, value: String): Boolean = when (key) {
        "app_theme" -> AppTheme.entries.any { it.name == value }
        "font_size" -> AppFontSize.entries.any { it.name == value }
        "icon_size" -> AppIconSize.entries.any { it.name == value }
        "station_animations_enabled" -> value == "true" || value == "false"
        else -> advancedKeys[key]?.accepts(value) == true
    }

    private fun normalizeRetiredThemes(key: String, value: String): String = when (key) {
        "app_theme" -> AppTheme.fromStored(value)?.name ?: value
        SettingKey.THEME_SCHEDULE.storageKey.name -> ThemeSchedule.parse(value)?.encode() ?: value
        else -> value
    }

    private fun snapshot(preferences: Preferences): Map<String, String> {
        val values = defaults.mapValues { (key, fallback) ->
            val stored = if (key == "station_animations_enabled") preferences[booleanPreferencesKey(key)]?.toString()
            else preferences[stringPreferencesKey(key)]
            stored?.let { normalizeRetiredThemes(key, it) }?.takeIf { allowed(key, it) } ?: fallback
        }
        // A corrupted or partially restored active mode must not make all backup operations fail.
        return if (compatibleModes(values)) values else values + manualAppearance
    }

    suspend fun current(context: Context): Map<String, String> = snapshot(context.applicationContext.dataStore.data.first())

    /** Capture the previous state and apply changes in the same DataStore transaction. */
    suspend fun apply(context: Context, values: Map<String, String>, expected: Map<String, String>? = null): Map<String, String> {
        require(values.isNotEmpty() && values.all { (key, value) -> allowed(key, value) })
        var previous: Map<String, String>? = null
        context.applicationContext.dataStore.edit { preferences ->
            previous = snapshot(preferences)
            require(expected == null || expected.all { (key, value) -> checkNotNull(previous)[key] == value }) { "stale preview" }
            require(compatibleModes(checkNotNull(previous) + values))
            values.forEach { (key, value) ->
                if (key == "station_animations_enabled") preferences[booleanPreferencesKey(key)] = value == "true"
                else preferences[stringPreferencesKey(key)] = value
            }
        }
        return checkNotNull(previous)
    }

    fun categoryDefaults(group: String): Map<String, String> =
        defaults.filterKeys { it in groups.getValue(group) }

    suspend fun reset(context: Context, group: String): Map<String, String> =
        apply(context, categoryDefaults(group))

    fun encode(values: Map<String, String>): ByteArray {
        require(values.keys == defaults.keys && values.all { (key, value) -> allowed(key, value) } && compatibleModes(values))
        return JSONObject().put("schema_version", 5).put("preferences", JSONObject(values))
            .toString(2).toByteArray(Charsets.UTF_8).also { require(it.size <= MAX_BYTES) }
    }

    fun decode(bytes: ByteArray): Map<String, String> {
        require(bytes.size in 1..MAX_BYTES)
        val raw = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
        JsonReader.of(Buffer().writeUtf8(raw)).use { reader ->
            val fields = mutableSetOf<String>()
            var version = 0
            val values = linkedMapOf<String, String>()
            reader.beginObject()
            while (reader.hasNext()) {
                val field = reader.nextName()
                require(fields.add(field))
                when (field) {
                    "schema_version" -> {
                        require(reader.peek() == JsonReader.Token.NUMBER)
                        version = reader.nextInt()
                    }
                    "preferences" -> {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val key = reader.nextName()
                            require(key in defaults && key !in values && reader.peek() == JsonReader.Token.STRING)
                            val value = normalizeRetiredThemes(key, reader.nextString())
                            require(allowed(key, value))
                            values[key] = value
                        }
                        reader.endObject()
                    }
                    else -> error("unknown field")
                }
            }
            reader.endObject()
            require(reader.peek() == JsonReader.Token.END_DOCUMENT)
            val migrated = when (version) {
                // Older backups never contained a named library; leave the existing one untouched.
                1 -> { require(values.keys == v1Keys); values + migratedAppearance }
                2 -> { require(values.keys == v2Keys); values.toMap() }
                3 -> { require(values.keys == v3Keys); values.toMap() }
                4 -> { require(values.keys == v4Keys); values.toMap() }
                5 -> { require(values.keys == defaults.keys); values.toMap() }
                else -> error("unsupported version")
            }
            require(compatibleModes(migrated))
            return migrated
        }
    }

    fun read(context: Context, uri: Uri): Map<String, String> {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(count > 0 && output.size() + count <= MAX_BYTES)
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: error("input")
        return decode(bytes)
    }

    suspend fun write(context: Context, uri: Uri) {
        val bytes = encode(current(context))
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } ?: error("output")
    }
}
