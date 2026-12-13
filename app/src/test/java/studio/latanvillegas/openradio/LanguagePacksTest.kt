package studio.latanvillegas.openradio

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.data.AppLanguage
import studio.latanvillegas.openradio.data.AppLanguagePreferences
import studio.latanvillegas.openradio.data.LanguagePack
import studio.latanvillegas.openradio.data.LanguagePackCodec
import studio.latanvillegas.openradio.data.LanguagePacks
import studio.latanvillegas.openradio.data.PACK_MAX_BYTES
import studio.latanvillegas.openradio.data.appString
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32], qualifiers = "en-rUS")
class LanguagePacksTest {
    private fun german() = LanguagePack("de", "Deutsch", "ltr", "Community", mapOf(
        "ui_ajustes" to "Einstellungen",
        "favorites_count" to "Favoriten (%1\$d)"
    ))

    @Test
    fun validatesCompleteExportedTemplateAndRoundTripsUnicode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val template = LanguagePackCodec.read(ByteArrayInputStream(LanguagePacks.template(context)))
        assertEquals(LanguagePacks.totalStrings, template.translations.size)
        assertEquals("Settings", template.translations["ui_ajustes"])
        val arabic = LanguagePack("ar", "العربية", "rtl", "", mapOf("ui_inicio" to "الرئيسية"))
        assertEquals(arabic, LanguagePackCodec.read(ByteArrayInputStream(LanguagePackCodec.encode(arabic))))
    }

    @Test
    fun rejectsBadSchemaUnknownKeysDuplicateKeysBadFormatsAndOversizedInput() {
        val good = """{"schema_version":1,"language_code":"de","language_name":"Deutsch","direction":"ltr","translations":{"ui_ajustes":"Einstellungen"}}"""
        val invalid = listOf(
            good.replace("\"schema_version\":1", "\"schema_version\":2"),
            good.replace("\"de\"", "\"../de\""),
            good.replace("\"ltr\"", "\"auto\""),
            good.replace("\"ui_ajustes\"", "\"unknown_key\""),
            good.replace("\"ui_ajustes\":\"Einstellungen\"", "\"ui_ajustes\":\"A\",\"ui_ajustes\":\"B\""),
            good.replace("\"schema_version\":1", "\"schema_version\":1,\"schema_version\":1"),
            good.replace("\"ui_ajustes\":\"Einstellungen\"", "\"favorites_count\":\"%1\$s\""),
            good.replace("\"ui_ajustes\":\"Einstellungen\"", "\"favorites_count\":\"%1000000000d\""),
            good + "{}"
        )
        for (raw in invalid) assertTrue(raw, runCatching { LanguagePackCodec.parse(raw) }.isFailure)
        assertTrue(runCatching { LanguagePackCodec.read(ByteArrayInputStream(ByteArray(PACK_MAX_BYTES + 1))) }.isFailure)
        assertTrue(runCatching { LanguagePackCodec.read(ByteArrayInputStream(byteArrayOf(0xC3.toByte(), 0x28))) }.isFailure)
    }

    @Test
    fun formatUsesPackLocaleAndFallsBackForMissingKeys() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val english = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            setLocales(LocaleList.forLanguageTags("en"))
        })
        assertEquals("Einstellungen", LanguagePacks.text(english, german(), R.string.ui_ajustes))
        assertEquals("Favoriten (3)", LanguagePacks.text(english, german(), R.string.favorites_count, 3))
        assertEquals("Library", LanguagePacks.text(english, german(), R.string.ui_biblioteca))
    }

    @Test
    fun installReplaceActivateDeactivateAndDeleteWithoutChangingNativeLocale() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LanguagePacks.initialize(context)
        LanguagePacks.deactivate(context)
        AppLanguagePreferences.set(context, AppLanguage.ENGLISH)
        try {
            LanguagePacks.install(context, german())
            LanguagePacks.activate(context, "de")
            assertEquals("de", LanguagePacks.state.value.activeCode)
            assertEquals("Einstellungen", context.appString(R.string.ui_ajustes))
            assertEquals(AppLanguage.ENGLISH, AppLanguagePreferences.current(context))
            assertTrue(File(context.filesDir, "language_packs/de.json").isFile)
            LanguagePacks.install(context, german().copy(name = "Deutsch (neu)"))
            assertEquals("Deutsch (neu)", LanguagePacks.state.value.active?.name)
            assertEquals(1, LanguagePacks.state.value.installed.count { it.code == "de" })
            AppLanguagePreferences.set(context, AppLanguage.ENGLISH)
            assertNull(LanguagePacks.state.value.activeCode)
            assertEquals(1, LanguagePacks.state.value.installed.count { it.code == "de" })
            LanguagePacks.activate(context, "de")
            LanguagePacks.remove(context, "de")
            assertNull(LanguagePacks.state.value.activeCode)
            assertFalse(File(context.filesDir, "language_packs/de.json").exists())
        } finally {
            if (LanguagePacks.state.value.installed.any { it.code == "de" }) LanguagePacks.remove(context, "de")
            AppLanguagePreferences.set(context, AppLanguage.SYSTEM)
        }
    }
    @Test
    fun remoteReceiptIsInvalidatedByManualReplacement() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hash = "a".repeat(64)
        try {
            LanguagePacks.install(context, german(), hash)
            val installed = LanguagePacks.state.value.installed.first { it.code == "de" }
            assertTrue(LanguagePacks.matchesRemote(context, installed, hash))
            assertFalse(LanguagePacks.matchesRemote(context, installed, "b".repeat(64)))
            assertFalse(LanguagePacks.matchesRemote(context, installed.copy(name = "Deutsch neu"), hash))
            val revision = LanguagePacks.state.value.receiptRevision
            LanguagePacks.install(context, german())
            assertFalse(LanguagePacks.matchesRemote(context, german(), hash))
            assertEquals(revision + 1, LanguagePacks.state.value.receiptRevision)
        } finally {
            if (LanguagePacks.state.value.installed.any { it.code == "de" }) LanguagePacks.remove(context, "de")
        }
    }
}
