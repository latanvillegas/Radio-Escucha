package studio.latanvillegas.openradio

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.data.ThemeSchedule
import studio.latanvillegas.openradio.ui.theme.paperSpecFor
import studio.latanvillegas.openradio.ui.theme.roseFoldColors
import studio.latanvillegas.openradio.ui.theme.roseSurfaceStops
import studio.latanvillegas.openradio.ui.theme.roseSpecFor
import studio.latanvillegas.openradio.ui.theme.colorSchemeForTheme

class RoseThemeTest {
    @Test fun roseVariantsAreIsolatedFromExistingAndCustomThemes() {
        assertEquals(listOf(AppTheme.PEARL_ROSE_LIGHT, AppTheme.PEARL_ROSE_DARK),
            AppTheme.entries.filter { roseSpecFor(it) != null })
        assertTrue(AppTheme.entries.all { roseSpecFor(it, customPalette = true) == null })
        assertNull(paperSpecFor(AppTheme.PEARL_ROSE_LIGHT))
        assertNull(paperSpecFor(AppTheme.PEARL_ROSE_DARK))
        assertTrue(AppTheme.PEARL_ROSE_LIGHT.isLight)
        assertFalse(AppTheme.PEARL_ROSE_DARK.isLight)
    }

    @Test fun roseInkAndAccentRolesMeetContrastTarget() {
        fun ratio(a: Color, b: Color): Float {
            val x = a.luminance()
            val y = b.luminance()
            return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
        }
        for (theme in listOf(AppTheme.PEARL_ROSE_LIGHT, AppTheme.PEARL_ROSE_DARK)) {
            val spec = requireNotNull(roseSpecFor(theme))
            val colors = colorSchemeForTheme(theme)
            for (surface in listOf(spec.background, spec.lower, spec.sheet, spec.layer)) {
                assertTrue("$theme ink", ratio(spec.ink, surface) >= 4.5f)
                assertTrue("$theme muted ink", ratio(spec.mutedInk, surface) >= 4.5f)
                assertTrue("$theme accent", ratio(spec.accent, surface) >= 4.5f)
            }
            assertTrue(ratio(colors.primary, colors.onPrimary) >= 4.5f)
            assertTrue(ratio(colors.secondary, colors.onSecondary) >= 4.5f)
        }
    }

    @Test fun satinSurfacesUseDistinctLightingStopsAndReadableInk() {
        for (theme in listOf(AppTheme.PEARL_ROSE_LIGHT, AppTheme.PEARL_ROSE_DARK)) {
            val spec = requireNotNull(roseSpecFor(theme))
            for (page in listOf(false, true)) {
                val colors = roseSurfaceStops(spec, if (page) spec.background else spec.sheet, page)
                assertEquals(5, colors.size)
                assertTrue(colors.distinct().size >= 4)
                for (color in colors) {
                    val a = color.luminance()
                    val b = spec.ink.luminance()
                    assertTrue((maxOf(a,b)+0.05f)/(minOf(a,b)+0.05f) >= 4.5f)
                }
            }
            assertTrue(spec.grain in 0.30f..0.50f)
        }
    }

    @Test fun cornerFoldsRetainReadableInkAndDistinctSatinLayers() {
        for (theme in listOf(AppTheme.PEARL_ROSE_LIGHT, AppTheme.PEARL_ROSE_DARK)) {
            val spec = requireNotNull(roseSpecFor(theme))
            val folds = roseFoldColors(spec)
            assertEquals(3, folds.distinct().size)
            for (color in folds) {
                val a = color.luminance()
                val b = spec.ink.luminance()
                assertTrue("$theme fold contrast", (maxOf(a,b)+0.05f)/(minOf(a,b)+0.05f) >= 4.5f)
            }
        }
    }

    @Test fun roseIdentifiersAndDayNightScheduleRoundTrip() {
        val light = AppTheme.PEARL_ROSE_LIGHT
        val dark = AppTheme.PEARL_ROSE_DARK
        assertEquals(light, AppTheme.fromStored(light.name))
        assertEquals(dark, AppTheme.fromStored(dark.name))
        val schedule = ThemeSchedule(420, 1140, light, dark)
        assertEquals(schedule, ThemeSchedule.parse(schedule.encode()))
        assertEquals(light, schedule.themeAt(720))
        assertEquals(dark, schedule.themeAt(1380))
    }
}
