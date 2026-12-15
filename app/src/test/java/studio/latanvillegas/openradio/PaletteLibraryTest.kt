package studio.latanvillegas.openradio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.CustomThemePalette
import studio.latanvillegas.openradio.data.NamedPalette
import studio.latanvillegas.openradio.data.PaletteLibrary
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.data.SettingsBackup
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
class PaletteLibraryTest {
    @Test
    fun namesAreCanonicalUniqueAndBounded() {
        val dark = CustomThemePalette.darkDefault
        val light = CustomThemePalette.lightDefault
        val a = PaletteLibrary.add(emptyList(), " Café ", dark)
        assertEquals("Café", a.single().name)
        assertFalse(PaletteLibrary.available("CAFE\u0301", a))
        assertNull(PaletteLibrary.canonicalName("x|y"))
        assertNull(PaletteLibrary.canonicalName("x\ny"))
        assertNull(PaletteLibrary.canonicalName("x\u202Ey"))
        assertNull(PaletteLibrary.canonicalName("x".repeat(49)))
        val b = PaletteLibrary.add(a, "Claro", light)
        val renamed = PaletteLibrary.rename(b, "Claro", "Día")
        assertEquals(light, renamed.last().palette)
        assertEquals(renamed, PaletteLibrary.decode(PaletteLibrary.encode(renamed)))
        assertEquals(a, PaletteLibrary.remove(renamed, "Día"))
        assertNull(PaletteLibrary.decode(PaletteLibrary.encode(a) + "\n" + PaletteLibrary.encode(a)))
        assertNull(PaletteLibrary.decode("Bad|#FFFFFF|#FFFFFF|#FFFFFF|#FFFFFF|#FFFFFF"))
        val full = (1..PaletteLibrary.MAX_ENTRIES).map { NamedPalette("Palette $it", dark) }
        assertEquals(full, PaletteLibrary.decode(PaletteLibrary.encode(full)))
        assertTrue(runCatching { PaletteLibrary.add(full, "Extra", light) }.isFailure)
    }

    @Test
    fun globalResetKeepsNamedPalettesAndRemovesTheActiveCustomTheme() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = SettingsBackup.current(context)
        val prefs = AdvancedPreferences(context)
        val saved = listOf(NamedPalette("Día", CustomThemePalette.lightDefault),
            NamedPalette("Noche", CustomThemePalette.darkDefault))
        try {
            prefs.set(SettingKey.PALETTE_LIBRARY, PaletteLibrary.encode(saved))
            prefs.set(SettingKey.CUSTOM_PALETTE, CustomThemePalette.darkDefault.encode())
            prefs.reset()
            val restored = AdvancedPreferences(context).settings.first()
            assertEquals(saved, PaletteLibrary.decode(restored[SettingKey.PALETTE_LIBRARY]))
            assertEquals("manual", restored[SettingKey.APPEARANCE_MODE])
            assertEquals("off", restored[SettingKey.CUSTOM_PALETTE])
        } finally {
            SettingsBackup.apply(context, original)
        }
    }

    @Test
    fun libraryBackupAndLegacyImportPreserveWorkingPaletteAndOtherPreferences() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val advanced = AdvancedPreferences(context)
        val original = SettingsBackup.current(context)
        val key = SettingKey.PALETTE_LIBRARY.storageKey.name
        val palette = CustomThemePalette.darkDefault
        val saved = PaletteLibrary.encode(PaletteLibrary.add(emptyList(), "Noche", palette))
        try {
            SettingsBackup.apply(context, mapOf(key to saved))
            advanced.set(SettingKey.CUSTOM_PALETTE, palette.encode())
            val snapshot = SettingsBackup.current(context)
            assertEquals(snapshot, SettingsBackup.decode(SettingsBackup.encode(snapshot)))
            assertEquals(saved, snapshot[key])
            val old = JSONObject().put("schema_version", 2)
                .put("preferences", JSONObject(snapshot - setOf(key, SettingKey.BACKGROUND_PLAYBACK.storageKey.name, SettingKey.UPDATE_NOTICES.storageKey.name, SettingKey.AUTO_HIDE_NAVIGATION.storageKey.name)))
            val migrated = SettingsBackup.decode(old.toString().toByteArray(Charsets.UTF_8))
            assertFalse(migrated.containsKey(key))
            SettingsBackup.apply(context, migrated)
            assertEquals(saved, advanced.settings.first()[SettingKey.PALETTE_LIBRARY])
            SettingsBackup.apply(context, SettingsBackup.profiles.getValue("balanced"))
            assertEquals(saved, advanced.settings.first()[SettingKey.PALETTE_LIBRARY])
            SettingsBackup.apply(context, mapOf(key to ""), expected = mapOf(key to saved))
            assertEquals(palette.encode(), advanced.settings.first()[SettingKey.CUSTOM_PALETTE])
            assertTrue(runCatching {
                SettingsBackup.apply(context, mapOf(key to saved), expected = mapOf(key to saved))
            }.isFailure)
            SettingsBackup.apply(context, mapOf(key to saved))
            SettingsBackup.reset(context, "appearance")
            assertEquals("", advanced.settings.first()[SettingKey.PALETTE_LIBRARY])
        } finally {
            SettingsBackup.apply(context, original)
        }
    }
}
