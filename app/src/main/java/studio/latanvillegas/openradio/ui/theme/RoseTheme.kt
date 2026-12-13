package studio.latanvillegas.openradio.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import studio.latanvillegas.openradio.data.AppTheme

// A single visual family with two explicit, schedulable variants.
// Reuses the cached material renderer; no raster assets or extra dependencies.
private val pearlRoseLight = PaperThemeSpec(
    background = Color(0xFFF9E4DB), lower = Color(0xFFECC5B9),
    sheet = Color(0xFFFFEEE5), layer = Color(0xFFF0D0C5),
    ink = Color(0xFF3B1524), mutedInk = Color(0xFF6A334A),
    accent = Color(0xFF8C2956), edge = Color(0xFFB77A4B), shadow = Color(0xFF9C586E),
    grain = 0.46f, patina = 0.12f, rose = true
)

private val pearlRoseDark = PaperThemeSpec(
    background = Color(0xFF2C1022), lower = Color(0xFF210B19),
    sheet = Color(0xFF421A32), layer = Color(0xFF5B2843),
    ink = Color(0xFFFFF0F3), mutedInk = Color(0xFFF5CDD9),
    accent = Color(0xFFF2A4C1), edge = Color(0xFFDBA676), shadow = Color(0xFF190811),
    grain = 0.38f, patina = 0.13f, rose = true, dark = true
)

internal fun roseSpecFor(theme: AppTheme, customPalette: Boolean = false): PaperThemeSpec? =
    if (customPalette) null else when (theme) {
        AppTheme.PEARL_ROSE_LIGHT -> pearlRoseLight
        AppTheme.PEARL_ROSE_DARK -> pearlRoseDark
        else -> null
    }

internal fun roseColorScheme(spec: PaperThemeSpec): ColorScheme {
    val base = if (spec.dark) darkColorScheme() else lightColorScheme()
    val onAccent = if (spec.dark) Color(0xFF361025) else Color.White
    return base.copy(
        primary = spec.accent, onPrimary = onAccent,
        primaryContainer = spec.layer, onPrimaryContainer = spec.ink,
        secondary = spec.mutedInk, onSecondary = onAccent,
        secondaryContainer = spec.layer, onSecondaryContainer = spec.ink,
        tertiary = spec.accent, onTertiary = onAccent,
        tertiaryContainer = spec.layer, onTertiaryContainer = spec.ink,
        background = spec.background, onBackground = spec.ink,
        surface = spec.sheet, onSurface = spec.ink,
        surfaceVariant = spec.layer, onSurfaceVariant = spec.mutedInk,
        outline = lerp(spec.edge, spec.sheet, 0.43f), outlineVariant = lerp(spec.edge, spec.sheet, 0.68f),
        surfaceTint = Color.Transparent, surfaceBright = spec.layer, surfaceDim = spec.lower,
        surfaceContainerLowest = spec.lower, surfaceContainerLow = spec.sheet,
        surfaceContainer = spec.sheet, surfaceContainerHigh = spec.layer,
        surfaceContainerHighest = spec.layer,
        inverseSurface = spec.ink, inverseOnSurface = spec.sheet, inversePrimary = spec.layer
    )
}
