package studio.latanvillegas.openradio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.SettingsBackup
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.data.ThemePreferences
import studio.latanvillegas.openradio.ui.settingsMatches
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsBackupTest {
    @Test
    fun backupRoundTripRejectsUnrecognizedFieldsAndInvalidValues() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = SettingsBackup.current(context)
        val raw = SettingsBackup.encode(original)
        assertEquals(original, SettingsBackup.decode(raw))
        val text = raw.toString(Charsets.UTF_8)
        assertTrue(runCatching { SettingsBackup.decode(text.replace("\"schema_version\": 5", "\"schema_version\": 6").toByteArray()) }.isFailure)
        assertTrue(runCatching { SettingsBackup.decode(text.replace("\"app_theme\"", "\"unknown\"").toByteArray()) }.isFailure)
        assertTrue(runCatching { SettingsBackup.decode(text.replace("\"app_theme\": \"" + original.getValue("app_theme") + "\"", "\"app_theme\": \"INVALID\"").toByteArray()) }.isFailure)
        assertTrue(runCatching { SettingsBackup.decode(ByteArray(SettingsBackup.MAX_BYTES + 1)) }.isFailure)
    }

    @Test
    fun profileAndSelectiveResetCanBeUndoneAndLeaveOtherPreferencesIntact() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = AdvancedPreferences(context)
        val theme = ThemePreferences(context)
        val original = SettingsBackup.current(context)
        try {
            preferences.set(SettingKey.STARTUP, "on")
            preferences.set(SettingKey.HISTORY, "off")
            theme.setTheme(AppTheme.PAPER_MODERN)
            val previous = SettingsBackup.apply(context, SettingsBackup.profiles.getValue("battery"))
            assertEquals(AppTheme.AMOLED_PURE, theme.themeFlow.first())
            assertEquals("on", preferences.settings.first()[SettingKey.STARTUP])
            assertEquals("off", preferences.settings.first()[SettingKey.HISTORY])
            SettingsBackup.apply(context, previous)
            assertEquals(AppTheme.PAPER_MODERN, theme.themeFlow.first())
            SettingsBackup.reset(context, "appearance")
            assertEquals(AppTheme.COSMICO, theme.themeFlow.first())
            assertEquals("off", preferences.settings.first()[SettingKey.HISTORY])
        } finally {
            SettingsBackup.apply(context, original)
        }
    }

    @Test
    fun balancedResetsPresentationWithoutReopeningNetworkAccess() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = SettingsBackup.current(context)
        val preferences = AdvancedPreferences(context)
        try {
            preferences.set(SettingKey.METADATA, "off")
            preferences.set(SettingKey.ARTWORK, "off")
            preferences.set(SettingKey.WIFI_IMAGES, "on")
            preferences.set(SettingKey.DATA_SAVER, "on")
            preferences.set(SettingKey.HISTORY, "off")
            preferences.set(SettingKey.ACCENT, "violet")
            SettingsBackup.apply(context, SettingsBackup.profiles.getValue("balanced"))
            val settings = preferences.settings.first()
            assertFalse(settings.enabled(SettingKey.METADATA))
            assertFalse(settings.enabled(SettingKey.ARTWORK))
            assertTrue(settings.enabled(SettingKey.WIFI_IMAGES))
            assertTrue(settings.enabled(SettingKey.DATA_SAVER))
            assertFalse(settings.enabled(SettingKey.HISTORY))
            assertEquals("theme", settings[SettingKey.ACCENT])
        } finally {
            SettingsBackup.apply(context, original)
        }
    }

    @Test
    fun navigationPreferencePersistsAndLegacyBackupsPreserveIt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = SettingsBackup.current(context)
        val preferences = AdvancedPreferences(context)
        val key = SettingKey.AUTO_HIDE_NAVIGATION.storageKey.name
        try {
            assertEquals("on", SettingKey.AUTO_HIDE_NAVIGATION.defaultValue)
            preferences.set(SettingKey.AUTO_HIDE_NAVIGATION, "off")
            val current = SettingsBackup.current(context)
            assertEquals("off", SettingsBackup.decode(SettingsBackup.encode(current))[key])
            val legacy = org.json.JSONObject().put("schema_version", 4)
                .put("preferences", org.json.JSONObject(current - key)).toString().toByteArray()
            val decoded = SettingsBackup.decode(legacy)
            assertFalse(key in decoded)
            SettingsBackup.apply(context, decoded)
            assertFalse(preferences.settings.first().enabled(SettingKey.AUTO_HIDE_NAVIGATION))
            SettingsBackup.reset(context, "general")
            assertTrue(preferences.settings.first().enabled(SettingKey.AUTO_HIDE_NAVIGATION))
        } finally {
            SettingsBackup.apply(context, original)
        }
    }

    @Test
    fun searchIgnoresCaseAccentsAndWordOrder() {
        assertTrue(settingsMatches("bateria ahorro", "Ahorro de batería"))
        assertTrue(settingsMatches("francais", "Français"))
        assertFalse(settingsMatches("wifi", "Apariencia"))
    }

    @Test
    fun stalePreviewIsRejectedAndTargetedUndoPreservesOtherChanges() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = SettingsBackup.current(context)
        val reconnect = SettingKey.RECONNECT.storageKey.name
        val history = SettingKey.HISTORY.storageKey.name
        try {
            SettingsBackup.apply(context, mapOf(reconnect to "on", history to "on"))
            val preview = SettingsBackup.current(context).filterKeys { it == reconnect }
            SettingsBackup.apply(context, mapOf(reconnect to "off"))
            assertTrue(runCatching {
                SettingsBackup.apply(context, mapOf(reconnect to "on"), expected = preview)
            }.isFailure)
            val old = SettingsBackup.apply(context, mapOf(reconnect to "on"), expected = mapOf(reconnect to "off"))
            SettingsBackup.apply(context, mapOf(history to "off"))
            SettingsBackup.apply(context, old.filterKeys { it == reconnect }, expected = mapOf(reconnect to "on"))
            val result = SettingsBackup.current(context)
            assertEquals("off", result[reconnect])
            assertEquals("off", result[history])
        } finally {
            SettingsBackup.apply(context, original)
        }
    }
}
