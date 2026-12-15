package studio.latanvillegas.openradio

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import studio.latanvillegas.openradio.data.dataStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.data.CustomThemePalette
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.data.SettingsBackup
import studio.latanvillegas.openradio.data.ThemePreferences
import studio.latanvillegas.openradio.data.ThemeSchedule
import studio.latanvillegas.openradio.ui.theme.customColorScheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsAppearanceTest {
    @Test
    fun palettesValidateAndProvideReadableMaterialRoles() {
        assertEquals("#AB12FF", CustomThemePalette.canonicalHex("ab12ff"))
        assertEquals("#00FF80", CustomThemePalette.rgb(0, 255, 128))
        assertNull(CustomThemePalette.canonicalHex("#FFABCDEF"))
        assertTrue(runCatching { CustomThemePalette.rgb(-1, 0, 0) }.isFailure)
        for (palette in listOf(CustomThemePalette.darkDefault, CustomThemePalette.lightDefault)) {
            assertEquals(palette, CustomThemePalette.parse(palette.encode()))
            val scheme = customColorScheme(palette)
            fun contrast(a: Color, b: Color): Float =
                (maxOf(a.luminance(), b.luminance()) + 0.05f) /
                    (minOf(a.luminance(), b.luminance()) + 0.05f)
            val pairs = listOf(scheme.primary to scheme.onPrimary, scheme.secondary to scheme.onSecondary,
                scheme.tertiary to scheme.onTertiary, scheme.background to scheme.onBackground,
                scheme.surface to scheme.onSurface, scheme.primaryContainer to scheme.onPrimaryContainer,
                scheme.inverseSurface to scheme.inversePrimary, scheme.primary to scheme.surface)
            assertTrue(pairs.all { (a, b) -> contrast(a, b) >= 4.5f })
        }
        val dark = CustomThemePalette.darkDefault
        assertNull(CustomThemePalette.parse(dark.copy(primary = dark.surface).encode()))
        assertNull(CustomThemePalette.parse(dark.copy(background = "#FFFFFF").encode()))
        assertNull(CustomThemePalette.parse(dark.encode() + "|#000000"))
        assertEquals(11, AppTheme.entries.size)
    }

    @Test
    fun scheduleUsesInclusiveStartAndSupportsMidnight() {
        val schedule = ThemeSchedule(420, 1140, AppTheme.PAPER_MODERN, AppTheme.AMOLED_PURE)
        assertEquals(AppTheme.AMOLED_PURE, schedule.themeAt(419))
        assertEquals(AppTheme.PAPER_MODERN, schedule.themeAt(420))
        assertEquals(AppTheme.PAPER_MODERN, schedule.themeAt(1139))
        assertEquals(AppTheme.AMOLED_PURE, schedule.themeAt(1140))
        val wrapped = schedule.copy(dayStart = 1200, nightStart = 360)
        assertEquals(AppTheme.PAPER_MODERN, wrapped.themeAt(1439))
        assertEquals(AppTheme.PAPER_MODERN, wrapped.themeAt(0))
        assertEquals(AppTheme.AMOLED_PURE, wrapped.themeAt(360))
        assertEquals(wrapped, ThemeSchedule.parse(wrapped.encode()))
        assertNull(ThemeSchedule.parseTime("24:00"))
        assertNull(ThemeSchedule.parseTime("12:60"))
        assertNull(ThemeSchedule.parse("08:00|08:00|COSMICO|AMOLED"))
        assertNull(ThemeSchedule.parse("08:00|20:00|INVALID|AMOLED"))
    }

    @Test
    fun retiredThemesMigrateWithoutLosingScheduleOrRejectingOldBackups() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = SettingsBackup.current(context)
        val scheduleKey = SettingKey.THEME_SCHEDULE.storageKey.name
        val modeKey = SettingKey.APPEARANCE_MODE.storageKey.name
        val retired = listOf("AMOLED", "CYBER_NEON_3D", "ELECTRIC_BLUE", "VIVID_FUCHSIA",
            "VIVID_LIME", "VIVID_SUNSET", "FLAT_COBALT", "FLAT_CRIMSON")
        try {
            for (name in retired) {
                val replacement = if (name == "AMOLED") AppTheme.AMOLED_PURE else AppTheme.COSMICO
                assertEquals(replacement, AppTheme.fromStored(name))
                val schedule = ThemeSchedule.parse("07:00|19:00|$name|PAPER_MODERN")
                assertEquals("07:00|19:00|${replacement.name}|PAPER_MODERN", schedule?.encode())
                val old = original + mapOf("app_theme" to name,
                    scheduleKey to "07:00|19:00|$name|PAPER_MODERN", modeKey to "schedule")
                val migrated = SettingsBackup.decode(JSONObject().put("schema_version", 5)
                    .put("preferences", JSONObject(old)).toString().toByteArray())
                assertEquals(replacement.name, migrated["app_theme"])
                assertEquals(schedule?.encode(), migrated[scheduleKey])
                assertEquals("schedule", migrated[modeKey])
                assertEquals(original - setOf("app_theme", scheduleKey, modeKey),
                    migrated - setOf("app_theme", scheduleKey, modeKey))
            }
            context.dataStore.edit {
                it[stringPreferencesKey("app_theme")] = "AMOLED"
                it[SettingKey.APPEARANCE_MODE.storageKey] = "manual"
                it[SettingKey.THEME_SCHEDULE.storageKey] = "07:00|19:00|FLAT_COBALT|AMOLED"
            }
            assertEquals(AppTheme.AMOLED_PURE, ThemePreferences(context).themeFlow.first())
            assertEquals("07:00|19:00|COSMICO|AMOLED_PURE",
                AdvancedPreferences(context).settings.first()[SettingKey.THEME_SCHEDULE])
            assertEquals("AMOLED_PURE", SettingsBackup.current(context)["app_theme"])
            AdvancedPreferences(context).set(SettingKey.CUSTOM_PALETTE, CustomThemePalette.darkDefault.encode())
            assertEquals(AppTheme.COSMICO, ThemePreferences(context).themeFlow.first())
            assertEquals(CustomThemePalette.darkDefault.encode(),
                AdvancedPreferences(context).settings.first()[SettingKey.CUSTOM_PALETTE])
            assertNull(AppTheme.fromStored("INVALID"))
            assertNull(ThemeSchedule.parse("07:00|19:00|INVALID|PAPER_MODERN"))
        } finally {
            SettingsBackup.apply(context, original)
        }
    }

    @Test
    fun switchingAppearanceModesKeepsSavedConfigurationAndLegacyBackupMigrates() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = AdvancedPreferences(context)
        val themes = ThemePreferences(context)
        val original = SettingsBackup.current(context)
        try {
            themes.setTheme(AppTheme.COSMICO)
            val palette = CustomThemePalette.lightDefault.encode()
            val schedule = ThemeSchedule(420, 1140, AppTheme.AMOLED_PURE, AppTheme.AMOLED_PURE).encode()
            preferences.set(SettingKey.CUSTOM_PALETTE, palette)
            assertEquals("custom", preferences.settings.first()[SettingKey.APPEARANCE_MODE])
            assertEquals(AppTheme.PAPER_MODERN, themes.themeFlow.first())
            preferences.set(SettingKey.THEME_SCHEDULE, schedule)
            assertEquals("schedule", preferences.settings.first()[SettingKey.APPEARANCE_MODE])
            assertEquals(palette, preferences.settings.first()[SettingKey.CUSTOM_PALETTE])
            assertEquals(AppTheme.AMOLED_PURE, themes.themeFlow.first())
            preferences.set(SettingKey.THEME_SCHEDULE, "off")
            assertEquals("manual", preferences.settings.first()[SettingKey.APPEARANCE_MODE])
            assertEquals(schedule, preferences.settings.first()[SettingKey.THEME_SCHEDULE])
            assertEquals(AppTheme.COSMICO, themes.themeFlow.first())
            preferences.set(SettingKey.APPEARANCE_MODE, "custom")
            val current = SettingsBackup.current(context)
            assertEquals(current, SettingsBackup.decode(SettingsBackup.encode(current)))
            val modeKey = SettingKey.APPEARANCE_MODE.storageKey.name
            val paletteKey = SettingKey.CUSTOM_PALETTE.storageKey.name
            val scheduleKey = SettingKey.THEME_SCHEDULE.storageKey.name
            assertTrue(runCatching { SettingsBackup.encode(current + (paletteKey to "off")) }.isFailure)
            val libraryKey = SettingKey.PALETTE_LIBRARY.storageKey.name
            val legacy = current - setOf(modeKey, paletteKey, scheduleKey, libraryKey, SettingKey.BACKGROUND_PLAYBACK.storageKey.name, SettingKey.UPDATE_NOTICES.storageKey.name, SettingKey.AUTO_HIDE_NAVIGATION.storageKey.name)
            val v1 = JSONObject().put("schema_version", 1).put("preferences", JSONObject(legacy))
            val migrated = SettingsBackup.decode(v1.toString().toByteArray())
            assertEquals(legacy, migrated - setOf(modeKey, paletteKey, scheduleKey))
            assertEquals("manual", migrated[modeKey])
            assertEquals("off", migrated[paletteKey])
            assertEquals("off", migrated[scheduleKey])
            assertFalse(migrated.containsKey(libraryKey))
            val beforeBalanced = SettingsBackup.apply(context, SettingsBackup.profiles.getValue("balanced"))
            assertEquals(palette, preferences.settings.first()[SettingKey.CUSTOM_PALETTE])
            assertEquals(schedule, preferences.settings.first()[SettingKey.THEME_SCHEDULE])
            assertEquals("manual", preferences.settings.first()[SettingKey.APPEARANCE_MODE])
            SettingsBackup.apply(context, beforeBalanced)
            val before = SettingsBackup.apply(context, SettingsBackup.profiles.getValue("battery"))
            assertEquals("manual", preferences.settings.first()[SettingKey.APPEARANCE_MODE])
            assertEquals(palette, preferences.settings.first()[SettingKey.CUSTOM_PALETTE])
            assertEquals(schedule, preferences.settings.first()[SettingKey.THEME_SCHEDULE])
            SettingsBackup.apply(context, before)
            assertEquals("custom", preferences.settings.first()[SettingKey.APPEARANCE_MODE])
            themes.setTheme(AppTheme.AMOLED_PURE)
            assertEquals("manual", preferences.settings.first()[SettingKey.APPEARANCE_MODE])
            assertEquals(palette, preferences.settings.first()[SettingKey.CUSTOM_PALETTE])
            SettingsBackup.reset(context, "appearance")
            assertEquals("off", preferences.settings.first()[SettingKey.CUSTOM_PALETTE])
            assertEquals("off", preferences.settings.first()[SettingKey.THEME_SCHEDULE])
        } finally {
            SettingsBackup.apply(context, original)
        }
    }
}
