package studio.latanvillegas.openradio

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.data.AppLanguage
import studio.latanvillegas.openradio.data.AppLanguagePreferences
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.ui.theme.colorSchemeForTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32], qualifiers = "en-rUS")
class AppearancePreferencesTest {
    @Test
    fun legacyLanguageSelectionPersistsAndUsesExplicitSpanishResources() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppLanguagePreferences.set(context, AppLanguage.SYSTEM)
        try {
            assertTrue(AppLanguagePreferences.set(context, AppLanguage.SPANISH))
            assertEquals(AppLanguage.SPANISH, AppLanguagePreferences.current(context))
            assertEquals("Biblioteca", AppLanguagePreferences.localizedContext(context).getString(R.string.ui_biblioteca))
            assertTrue(AppLanguagePreferences.set(context, AppLanguage.ENGLISH))
            assertEquals("Library", AppLanguagePreferences.localizedContext(context).getString(R.string.ui_biblioteca))
            assertTrue(AppLanguagePreferences.set(context, AppLanguage.SYSTEM))
            assertEquals(AppLanguage.SYSTEM, AppLanguagePreferences.current(context))
            assertEquals("Library", AppLanguagePreferences.localizedContext(context).getString(R.string.ui_biblioteca))
        } finally {
            AppLanguagePreferences.set(context, AppLanguage.SYSTEM)
        }
    }

    @Test
    fun additionalLanguagesLoadLocalizedResourcesAndPersist() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppLanguagePreferences.set(context, AppLanguage.SYSTEM)
        try {
            val samples = listOf(
                Triple(AppLanguage.PORTUGUESE, "Configurações", "Biblioteca"),
                Triple(AppLanguage.FRENCH, "Paramètres", "Bibliothèque"),
                Triple(AppLanguage.ITALIAN, "Impostazioni", "Libreria")
            )
            for ((language, settings, library) in samples) {
                assertTrue(AppLanguagePreferences.set(context, language))
                assertEquals(language, AppLanguagePreferences.current(context))
                val localized = AppLanguagePreferences.localizedContext(context)
                assertEquals(settings, localized.getString(R.string.ui_ajustes))
                assertEquals(library, localized.getString(R.string.ui_biblioteca))
                assertTrue(localized.getString(R.string.favorites_count, 3).contains("3"))
            }
        } finally {
            AppLanguagePreferences.set(context, AppLanguage.SYSTEM)
        }
    }

    @Test
    fun languageTagsAreNormalized() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es-PE"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-GB"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt-BR"))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt-PT"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTag("fr-CA"))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.fromTag("it-IT"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("ja"))
    }

    @Test
    fun onlyApprovedThemesRemainSelectable() {
        assertEquals(listOf("COSMICO", "MEDIANOCHE_AZUL", "AMBAR_CALIDO", "ESMERALDA_3D",
            "AMOLED_PURE", "VIVID_VIOLET", "PAPER_SOFT_SEPIA", "PAPER_AMBER_SEPIA", "PAPER_MODERN",
            "PEARL_ROSE_LIGHT", "PEARL_ROSE_DARK"),
            AppTheme.entries.map { it.name })
        assertTrue(AppTheme.entries.take(6).none { it.isFlat })
        assertTrue(AppTheme.entries.drop(6).all { it.isFlat })
        assertEquals(3, AppTheme.entries.count { it.isPaper })
    }

    @Test
    fun oldThemesRetainIdentifiersAndNewThemesUseReadableColorPairs() {
        val original = listOf("COSMICO", "MEDIANOCHE_AZUL", "AMBAR_CALIDO", "ESMERALDA_3D")
        assertEquals(original, AppTheme.entries.take(original.size).map { it.name })
        val pure = colorSchemeForTheme(AppTheme.AMOLED_PURE)
        assertEquals(Color.Black, pure.background)
        assertEquals(Color.Black, pure.surface)
        assertEquals(Color.Black, pure.surfaceContainer)
        for (theme in AppTheme.entries.drop(original.size)) {
            val colors = colorSchemeForTheme(theme)
            val pairs = listOf(colors.primary to colors.onPrimary, colors.tertiary to colors.onTertiary,
                colors.background to colors.onBackground, colors.surface to colors.onSurface,
                colors.primaryContainer to colors.onPrimaryContainer, colors.surfaceVariant to colors.onSurfaceVariant)
            for ((background, foreground) in pairs) {
                val a = background.luminance()
                val b = foreground.luminance()
                val contrast = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
                assertTrue("${theme.name}: contrast=$contrast", contrast >= 4.5f)
            }
        }
    }
}
