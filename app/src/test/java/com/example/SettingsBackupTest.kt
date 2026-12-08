package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdvancedPreferences
import com.example.data.SettingsBackup
import com.example.data.SettingKey
import com.example.data.AppTheme
import com.example.data.ThemePreferences
import com.example.ui.settingsMatches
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
        assertTrue(runCatching { SettingsBackup.decode(text.replace("\"schema_version\": 2", "\"schema_version\": 3").toByteArray()) }.isFailure)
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
    fun searchIgnoresCaseAccentsAndWordOrder() {
        assertTrue(settingsMatches("bateria ahorro", "Ahorro de batería"))
        assertTrue(settingsMatches("francais", "Français"))
        assertFalse(settingsMatches("wifi", "Apariencia"))
    }
}
