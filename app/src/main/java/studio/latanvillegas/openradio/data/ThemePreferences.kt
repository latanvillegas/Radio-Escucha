package studio.latanvillegas.openradio.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.util.Calendar

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class AppTheme(val displayName: String) {
    COSMICO("Cósmico 3D"),
    MEDIANOCHE_AZUL("Medianoche Azul 3D"),
    AMBAR_CALIDO("Ámbar Cálido 3D"),
    ESMERALDA_3D("Esmeralda 3D"),
    AMOLED_PURE("AMOLED Negro Puro"),
    VIVID_VIOLET("Violeta Eléctrico 3D"),
    PAPER_SOFT_SEPIA("Papel Sepia Suave"),
    PAPER_AMBER_SEPIA("Papel Sepia Ámbar"),
    PAPER_MODERN("Papel Moderno"),
    PEARL_ROSE_LIGHT("Perla Rosé Claro"),
    PEARL_ROSE_DARK("Perla Rosé Oscuro");

    val isPaper: Boolean
        get() = this == PAPER_SOFT_SEPIA || this == PAPER_AMBER_SEPIA || this == PAPER_MODERN

    val isLight: Boolean
        get() = isPaper || this == PEARL_ROSE_LIGHT

    val isFlat: Boolean
        get() = isPaper || this == PEARL_ROSE_LIGHT || this == PEARL_ROSE_DARK

    companion object {
        /** Only known retired identifiers migrate; unknown backup values remain invalid. */
        internal fun fromStored(value: String?): AppTheme? = when (value) {
            "AMOLED" -> AMOLED_PURE
            "CYBER_NEON_3D", "ELECTRIC_BLUE", "VIVID_FUCHSIA", "VIVID_LIME",
            "VIVID_SUNSET", "FLAT_COBALT", "FLAT_CRIMSON" -> COSMICO
            else -> entries.firstOrNull { it.name == value }
        }
    }
}

enum class AppFontSize(val displayName: String, val scale: Float) {
    PEQUENO("Pequeño", 0.85f),
    NORMAL("Normal", 1.0f),
    GRANDE("Grande", 1.2f),
    MUY_GRANDE("Muy Grande", 1.4f)
}

enum class AppIconSize(val displayName: String, val scale: Float) {
    PEQUENO("Pequeño", 0.8f),
    NORMAL("Normal", 1.0f),
    GRANDE("Grande(L)", 1.3f)
}

class ThemePreferences(private val context: Context) {
    companion object {
        private val STATION_ANIMATIONS_KEY = booleanPreferencesKey("station_animations_enabled")
        private val THEME_KEY = stringPreferencesKey("app_theme")
        private val FONT_SIZE_KEY = stringPreferencesKey("font_size")
        private val ICON_SIZE_KEY = stringPreferencesKey("icon_size")
    }

    val stationAnimationsEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[STATION_ANIMATIONS_KEY] ?: true
    }

    suspend fun setStationAnimationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences -> preferences[STATION_ANIMATIONS_KEY] = enabled }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val themeFlow: Flow<AppTheme> = context.dataStore.data.map { preferences ->
        val manual = AppTheme.fromStored(preferences[THEME_KEY]) ?: AppTheme.COSMICO
        val mode = preferences[SettingKey.APPEARANCE_MODE.storageKey]
        Triple(manual,
            if (mode == "custom") CustomThemePalette.parse(preferences[SettingKey.CUSTOM_PALETTE.storageKey].orEmpty()) else null,
            if (mode == "schedule") ThemeSchedule.parse(preferences[SettingKey.THEME_SCHEDULE.storageKey].orEmpty()) else null)
    }.distinctUntilChanged().transformLatest { (manual, palette, schedule) ->
        if (palette != null) {
            // MainActivity already derives system-bar contrast from the effective built-in theme.
            emit(if (palette.isLight) AppTheme.PAPER_MODERN else AppTheme.COSMICO)
        } else if (schedule == null) {
            emit(manual)
        } else {
            while (true) {
                val now = Calendar.getInstance()
                emit(schedule.themeAt(now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)))
                delay(60_000L - Math.floorMod(System.currentTimeMillis(), 60_000L))
            }
        }
    }.distinctUntilChanged()

    val fontSizeFlow: Flow<AppFontSize> = context.dataStore.data.map { preferences ->
        val sizeName = preferences[FONT_SIZE_KEY] ?: AppFontSize.NORMAL.name
        try {
            AppFontSize.valueOf(sizeName)
        } catch (e: Exception) {
            AppFontSize.NORMAL
        }
    }

    val iconSizeFlow: Flow<AppIconSize> = context.dataStore.data.map { preferences ->
        val sizeName = preferences[ICON_SIZE_KEY] ?: AppIconSize.NORMAL.name
        try {
            AppIconSize.valueOf(sizeName)
        } catch (e: Exception) {
            AppIconSize.NORMAL
        }
    }

    suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
            preferences[SettingKey.APPEARANCE_MODE.storageKey] = "manual"
        }
    }

    suspend fun setFontSize(fontSize: AppFontSize) {
        context.dataStore.edit { preferences ->
            preferences[FONT_SIZE_KEY] = fontSize.name
        }
    }

    suspend fun setIconSize(iconSize: AppIconSize) {
        context.dataStore.edit { preferences ->
            preferences[ICON_SIZE_KEY] = iconSize.name
        }
    }
}
