package studio.latanvillegas.openradio

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.ui.theme.paperGrainPixels
import studio.latanvillegas.openradio.ui.theme.paperSpecFor

class PaperThemeTest {
    @Test fun onlyTheThreePaperPresetsUseTheNewMaterial() {
        val paperThemes = AppTheme.entries.filter { paperSpecFor(it) != null }
        assertEquals(listOf(AppTheme.PAPER_SOFT_SEPIA, AppTheme.PAPER_AMBER_SEPIA, AppTheme.PAPER_MODERN), paperThemes)
        assertTrue(AppTheme.entries.all { paperSpecFor(it, customPalette = true) == null })
        val materials = paperThemes.map { requireNotNull(paperSpecFor(it)) }
        assertEquals(3, materials.map { it.background }.distinct().size)
        assertTrue(materials[1].patina > materials[0].patina)
        assertTrue(materials[2].grain < materials[0].grain)
        assertTrue(materials[2].modern)
    }

    @Test fun paperInkAndAccentsMeetContrastTargets() {
        fun ratio(a: Color, b: Color): Float {
            val x = a.luminance()
            val y = b.luminance()
            return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
        }
        for (theme in AppTheme.entries.filter { it.isPaper }) {
            val paper = requireNotNull(paperSpecFor(theme))
            for (surface in listOf(paper.background, paper.lower, paper.sheet, paper.layer)) {
                assertTrue("$theme ink contrast", ratio(paper.ink, surface) >= 4.5f)
                assertTrue("$theme secondary ink contrast", ratio(paper.mutedInk, surface) >= 4.5f)
            }
            assertTrue("$theme accent contrast", ratio(paper.accent, Color.White) >= 4.5f)
        }
    }

    @Test fun grainIsDeterministicBoundedAndNonUniform() {
        val pixels = paperGrainPixels()
        assertEquals(256 * 256, pixels.size)
        assertArrayEquals(pixels, paperGrainPixels())
        assertTrue(pixels.toSet().size > 20)
        assertTrue(pixels.all { (it ushr 24) <= 42 })
        assertTrue(pixels.any { (it and 0xFFFFFF) == 0xFFFFFF })
        assertTrue(pixels.any { (it and 0xFFFFFF) == 0 })
    }
}
