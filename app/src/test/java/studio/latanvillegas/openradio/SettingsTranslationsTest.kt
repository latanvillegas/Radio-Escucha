package studio.latanvillegas.openradio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.data.LanguagePack
import studio.latanvillegas.openradio.data.LanguagePacks
import studio.latanvillegas.openradio.data.LanguagePackCatalog
import studio.latanvillegas.openradio.data.SettingsTranslations
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS")
class SettingsTranslationsTest {
    @Test
    fun extensionCoverageAndFormatAreExplicit() {
        val translations = SettingsTranslations.bundled
        assertEquals(65, SettingsTranslations.stringCount)
        assertEquals(45, translations.size)
        assertTrue(translations.values.all { it.size == 65 && it.none(String::isBlank) })
        assertEquals(326, LanguagePackCatalog.ids.size)
        assertTrue(R.string.settings_custom_theme !in LanguagePackCatalog.namesById)
        for ((tag, row) in translations) {
            val value = row[23]
            if (value.isNotBlank()) assertTrue(String.format(Locale.forLanguageTag(tag), value, 3).isNotBlank())
        }
    }

    @Test
    fun selectedPackLocaleControlsExtensionAndMissingKeysFallBack() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val german = LanguagePack("de", "Deutsch", "ltr", "", mapOf("ui_ajustes" to "Eigene Einstellungen"))
        assertEquals("Eigene Einstellungen", LanguagePacks.text(context, german, R.string.ui_ajustes))
        assertEquals("Benutzerdefiniertes Design", LanguagePacks.text(context, german, R.string.settings_custom_theme))
        assertEquals("Geänderte Einstellungen: 3", LanguagePacks.text(context, german, R.string.settings_changed_count, 3))
        val spanish = german.copy(code = "es", name = "Español")
        assertEquals("Tema personalizado", LanguagePacks.text(context, spanish, R.string.settings_custom_theme))
        val aymara = german.copy(code = "ay", name = "Aymar aru")
        assertEquals("Mayjt'ayañanaka thaqhaña", LanguagePacks.text(context, aymara, R.string.settings_search))
        assertTrue(LanguagePacks.text(context, aymara, R.string.settings_palette_invalid).startsWith("Phisqa"))
        assertEquals("Imat sami paletanaka", LanguagePacks.text(context, aymara, R.string.settings_palette_library))
        assertEquals(context.getString(R.string.settings_palette_invalid),
            LanguagePacks.text(context, german.copy(code = "eo"), R.string.settings_palette_invalid))
        assertEquals("zh-Hant", SettingsTranslations.translationTag(Locale.forLanguageTag("zh-TW")))
        assertEquals("zh-Hans", SettingsTranslations.translationTag(Locale.forLanguageTag("zh-CN")))
    }
}
