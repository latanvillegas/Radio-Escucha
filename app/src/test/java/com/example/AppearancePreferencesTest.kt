package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.AppLanguagePreferences
import com.example.data.AppTheme
import com.example.ui.theme.colorSchemeForTheme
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
    fun languageTagsAreNormalized() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es-PE"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-GB"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
    }

    @Test
    fun newFlatThemesAreSeparateFromOriginalThemes() {
        assertEquals(17, AppTheme.entries.size)
        assertTrue(AppTheme.entries.take(12).none { it.isFlat })
        assertTrue(AppTheme.entries.drop(12).all { it.isFlat })
        assertEquals(3, AppTheme.entries.count { it.isPaper })
    }

    @Test
    fun oldThemesRetainIdentifiersAndNewThemesUseReadableColorPairs() {
        val original = listOf("COSMICO", "AMOLED", "MEDIANOCHE_AZUL", "AMBAR_CALIDO", "ESMERALDA_3D", "CYBER_NEON_3D")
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
