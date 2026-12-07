package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class AppTheme(val displayName: String) {
    COSMICO("Cósmico 3D"),
    AMOLED("AMOLED 3D"),
    MEDIANOCHE_AZUL("Medianoche Azul 3D"),
    AMBAR_CALIDO("Ámbar Cálido 3D"),
    ESMERALDA_3D("Esmeralda 3D"),
    CYBER_NEON_3D("Neón Cyber 3D"),
    AMOLED_PURE("AMOLED Negro Puro"),
    ELECTRIC_BLUE("Azul Eléctrico 3D"),
    VIVID_FUCHSIA("Fucsia Intenso 3D"),
    VIVID_LIME("Lima Eléctrico 3D"),
    VIVID_SUNSET("Atardecer Intenso 3D"),
    VIVID_VIOLET("Violeta Eléctrico 3D"),
    FLAT_COBALT("Cobalto Saturado"),
    FLAT_CRIMSON("Rojo Carmesí"),
    PAPER_SOFT_SEPIA("Papel Sepia Suave"),
    PAPER_AMBER_SEPIA("Papel Sepia Ámbar"),
    PAPER_MODERN("Papel Moderno");

    val isPaper: Boolean
        get() = this == PAPER_SOFT_SEPIA || this == PAPER_AMBER_SEPIA || this == PAPER_MODERN

    val isFlat: Boolean
        get() = isPaper || this == FLAT_COBALT || this == FLAT_CRIMSON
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

    val themeFlow: Flow<AppTheme> = context.dataStore.data.map { preferences ->
        val themeName = preferences[THEME_KEY] ?: AppTheme.COSMICO.name
        try {
            AppTheme.valueOf(themeName)
        } catch (e: Exception) {
            AppTheme.COSMICO
        }
    }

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
