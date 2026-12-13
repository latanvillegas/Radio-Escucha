package studio.latanvillegas.openradio.ui.theme

import studio.latanvillegas.openradio.data.AdvancedSettings
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.data.CustomThemePalette
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

import androidx.compose.material3.lightColorScheme

import androidx.compose.material3.ColorScheme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSpecified
import studio.latanvillegas.openradio.data.AppFontSize
import studio.latanvillegas.openradio.data.AppIconSize
import studio.latanvillegas.openradio.data.AppTheme

val LocalIconScale = staticCompositionLocalOf { 1.0f }
internal val LocalPureBlackTheme = staticCompositionLocalOf { false }
internal val LocalFlatTheme = staticCompositionLocalOf { false }
internal val LocalAdvancedSettings = staticCompositionLocalOf { AdvancedSettings() }
internal val LocalImageDownloadsAllowed = staticCompositionLocalOf { true }

private val CosmicoColorScheme = darkColorScheme(
    primary = CosmicoPrimary,
    onPrimary = Color.White,
    primaryContainer = CosmicoPrimaryContainer,
    onPrimaryContainer = Color(0xFFEDE2FF),
    secondary = SophisticatedSecondary,
    onSecondary = SophisticatedOnSecondary,
    tertiary = CosmicoAccent,
    onTertiary = Color.White,
    background = CosmicoBg,
    onBackground = SophisticatedText,
    surface = CosmicoSurface,
    onSurface = SophisticatedText,
    surfaceVariant = CosmicoSurfaceVariant,
    onSurfaceVariant = SophisticatedOnSurfaceVariant,
    outline = SophisticatedOutline
)

private val AmoledColorScheme = darkColorScheme(
    primary = CosmicoPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF311666),
    onPrimaryContainer = Color(0xFFEDE2FF),
    secondary = SophisticatedSecondary,
    onSecondary = SophisticatedOnSecondary,
    tertiary = CosmicoAccent,
    onTertiary = Color.White,
    background = AmoledBg,
    onBackground = Color.White,
    surface = AmoledSurface,
    onSurface = Color.White,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = SophisticatedOnSurfaceVariant,
    outline = SophisticatedOutline
)

private val MidnightBlueColorScheme = darkColorScheme(
    primary = MidnightBluePrimary,
    onPrimary = Color.White,
    primaryContainer = MidnightBluePrimaryContainer,
    onPrimaryContainer = Color(0xFFD8EBFF),
    secondary = MidnightBlueSurfaceVariant,
    onSecondary = Color(0xFFD4E3FC),
    tertiary = MidnightBlueAccent,
    onTertiary = Color(0xFF002029),
    background = MidnightBlueBg,
    onBackground = Color(0xFFEAF2FF),
    surface = MidnightBlueSurface,
    onSurface = Color(0xFFEAF2FF),
    surfaceVariant = MidnightBlueSurfaceVariant,
    onSurfaceVariant = Color(0xFFC5D8F6),
    outline = Color(0xFF2E4985)
)

private val WarmAmberColorScheme = darkColorScheme(
    primary = WarmAmberPrimary,
    onPrimary = Color(0xFF241200),
    primaryContainer = WarmAmberPrimaryContainer,
    onPrimaryContainer = Color(0xFFFFE5C2),
    secondary = WarmAmberSurfaceVariant,
    onSecondary = Color(0xFFFDE6D2),
    tertiary = WarmAmberAccent,
    onTertiary = Color.White,
    background = WarmAmberBg,
    onBackground = Color(0xFFFFF5EC),
    surface = WarmAmberSurface,
    onSurface = Color(0xFFFFF5EC),
    surfaceVariant = WarmAmberSurfaceVariant,
    onSurfaceVariant = Color(0xFFF2D4BE),
    outline = Color(0xFF6B432C)
)

private val Emerald3DColorScheme = darkColorScheme(
    primary = Emerald3DPrimary,
    onPrimary = Color(0xFF002411),
    primaryContainer = Emerald3DPrimaryContainer,
    onPrimaryContainer = Color(0xFFC8FFE0),
    secondary = Emerald3DSurfaceVariant,
    onSecondary = Color(0xFFD4F7E6),
    tertiary = Emerald3DAccent,
    onTertiary = Color(0xFF002620),
    background = Emerald3DBg,
    onBackground = Color(0xFFEAFFF4),
    surface = Emerald3DSurface,
    onSurface = Color(0xFFEAFFF4),
    surfaceVariant = Emerald3DSurfaceVariant,
    onSurfaceVariant = Color(0xFFBBEAD2),
    outline = Color(0xFF25684F)
)

private val CyberNeonColorScheme = darkColorScheme(
    primary = CyberNeonPrimary,
    onPrimary = Color.White,
    primaryContainer = CyberNeonPrimaryContainer,
    onPrimaryContainer = Color(0xFFFFD9E8),
    secondary = CyberNeonSurfaceVariant,
    onSecondary = Color(0xFFF5E6FF),
    tertiary = CyberNeonAccent,
    onTertiary = Color(0xFF002326),
    background = CyberNeonBg,
    onBackground = Color(0xFFFFF0F8),
    surface = CyberNeonSurface,
    onSurface = Color(0xFFFFF0F8),
    surfaceVariant = CyberNeonSurfaceVariant,
    onSurfaceVariant = Color(0xFFE4C6FA),
    outline = Color(0xFF6D2F9E)
)

private val AMOLED_PUREColorScheme = darkColorScheme(
    primary = Color(0xFFE0D4FF),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF25104A),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF00F0FF),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF000000),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF00F0FF),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF25104A),
    onTertiaryContainer = Color.White,
    background = Color(0xFF000000),
    onBackground = Color.White,
    surface = Color(0xFF000000),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF000000),
    onSurfaceVariant = Color(0xFFECE7F0),
    outline = Color(0xFF9B83C4),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF000000),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF000000),
    surfaceContainer = Color(0xFF000000),
    surfaceContainerHigh = Color(0xFF000000),
    surfaceContainerHighest = Color(0xFF000000)
)

private val ELECTRIC_BLUEColorScheme = darkColorScheme(
    primary = Color(0xFF28C8FF),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF073D72),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF7DFFEF),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF12368F),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF7DFFEF),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF073D72),
    onTertiaryContainer = Color.White,
    background = Color(0xFF050E33),
    onBackground = Color.White,
    surface = Color(0xFF0A1E61),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF12368F),
    onSurfaceVariant = Color(0xFFECE7F0),
    outline = Color(0xFF5C99F5),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF12368F),
    surfaceDim = Color(0xFF050E33),
    surfaceContainerLowest = Color(0xFF050E33),
    surfaceContainerLow = Color(0xFF0A1E61),
    surfaceContainer = Color(0xFF0A1E61),
    surfaceContainerHigh = Color(0xFF12368F),
    surfaceContainerHighest = Color(0xFF12368F)
)

private val VIVID_FUCHSIAColorScheme = darkColorScheme(
    primary = Color(0xFFFF70DA),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF8C145F),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFFFB52C),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF731054),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFFFB52C),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF8C145F),
    onTertiaryContainer = Color.White,
    background = Color(0xFF29051E),
    onBackground = Color.White,
    surface = Color(0xFF520A40),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF731054),
    onSurfaceVariant = Color(0xFFECE7F0),
    outline = Color(0xFFE979C7),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF731054),
    surfaceDim = Color(0xFF29051E),
    surfaceContainerLowest = Color(0xFF29051E),
    surfaceContainerLow = Color(0xFF520A40),
    surfaceContainer = Color(0xFF520A40),
    surfaceContainerHigh = Color(0xFF731054),
    surfaceContainerHighest = Color(0xFF731054)
)

private val VIVID_LIMEColorScheme = darkColorScheme(
    primary = Color(0xFFC7FF00),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF3A5100),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF48FFCF),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF2C4B06),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF48FFCF),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF3A5100),
    onTertiaryContainer = Color.White,
    background = Color(0xFF0D2000),
    onBackground = Color.White,
    surface = Color(0xFF193800),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2C4B06),
    onSurfaceVariant = Color(0xFFECE7F0),
    outline = Color(0xFF93C94B),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF2C4B06),
    surfaceDim = Color(0xFF0D2000),
    surfaceContainerLowest = Color(0xFF0D2000),
    surfaceContainerLow = Color(0xFF193800),
    surfaceContainer = Color(0xFF193800),
    surfaceContainerHigh = Color(0xFF2C4B06),
    surfaceContainerHighest = Color(0xFF2C4B06)
)

private val VIVID_SUNSETColorScheme = darkColorScheme(
    primary = Color(0xFFFFB000),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF793000),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFFF6880),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF782D0A),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFFF6880),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF793000),
    onTertiaryContainer = Color.White,
    background = Color(0xFF2C0902),
    onBackground = Color.White,
    surface = Color(0xFF561604),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF782D0A),
    onSurfaceVariant = Color(0xFFECE7F0),
    outline = Color(0xFFF68B42),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF782D0A),
    surfaceDim = Color(0xFF2C0902),
    surfaceContainerLowest = Color(0xFF2C0902),
    surfaceContainerLow = Color(0xFF561604),
    surfaceContainer = Color(0xFF561604),
    surfaceContainerHigh = Color(0xFF782D0A),
    surfaceContainerHighest = Color(0xFF782D0A)
)

private val VIVID_VIOLETColorScheme = darkColorScheme(
    primary = Color(0xFFBD87FF),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF5A2189),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF22E6FF),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF4D1686),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF22E6FF),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF5A2189),
    onTertiaryContainer = Color.White,
    background = Color(0xFF160534),
    onBackground = Color.White,
    surface = Color(0xFF2D095D),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF4D1686),
    onSurfaceVariant = Color(0xFFECE7F0),
    outline = Color(0xFFB88CF4),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF4D1686),
    surfaceDim = Color(0xFF160534),
    surfaceContainerLowest = Color(0xFF160534),
    surfaceContainerLow = Color(0xFF2D095D),
    surfaceContainer = Color(0xFF2D095D),
    surfaceContainerHigh = Color(0xFF4D1686),
    surfaceContainerHighest = Color(0xFF4D1686)
)

private val FLAT_COBALTColorScheme = darkColorScheme(
    primary = Color(0xFF65CEFF), onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF194A91), onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFFCE24A), onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF1B3974), onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFFCE24A), onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF194A91), onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF071B46), onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF10295B), onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1B3974), onSurfaceVariant = Color(0xFFDCEAFF),
    outline = Color(0xFF89B6EA), surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF10295B), surfaceDim = Color(0xFF071B46),
    surfaceContainerLowest = Color(0xFF10295B), surfaceContainerLow = Color(0xFF10295B),
    surfaceContainer = Color(0xFF10295B), surfaceContainerHigh = Color(0xFF1B3974),
    surfaceContainerHighest = Color(0xFF1B3974)
)

private val FLAT_CRIMSONColorScheme = darkColorScheme(
    primary = Color(0xFFFF8AA4), onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF8E1941), onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFFFC34D), onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF761534), onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFFFC34D), onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF8E1941), onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF390719), onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF590E27), onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF761534), onSurfaceVariant = Color(0xFFFFE2E9),
    outline = Color(0xFFE18DA6), surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF590E27), surfaceDim = Color(0xFF390719),
    surfaceContainerLowest = Color(0xFF590E27), surfaceContainerLow = Color(0xFF590E27),
    surfaceContainer = Color(0xFF590E27), surfaceContainerHigh = Color(0xFF761534),
    surfaceContainerHighest = Color(0xFF761534)
)

private val PAPER_SOFT_SEPIAColorScheme = lightColorScheme(
    primary = Color(0xFF744522), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5CBA7), onPrimaryContainer = Color(0xFF3A2616),
    secondary = Color(0xFF386052), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8DCC4), onSecondaryContainer = Color(0xFF382A20),
    tertiary = Color(0xFF386052), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE5CBA7), onTertiaryContainer = Color(0xFF3A2616),
    background = Color(0xFFF4ECD9), onBackground = Color(0xFF382A20),
    surface = Color(0xFFFFF8E9), onSurface = Color(0xFF382A20),
    surfaceVariant = Color(0xFFE8DCC4), onSurfaceVariant = Color(0xFF584637),
    outline = Color(0xFF8E7459), surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFFFFF8E9), surfaceDim = Color(0xFFF4ECD9),
    surfaceContainerLowest = Color(0xFFFFF8E9), surfaceContainerLow = Color(0xFFFFF8E9),
    surfaceContainer = Color(0xFFFFF8E9), surfaceContainerHigh = Color(0xFFE8DCC4),
    surfaceContainerHighest = Color(0xFFE8DCC4)
)

private val PAPER_AMBER_SEPIAColorScheme = lightColorScheme(
    primary = Color(0xFF884300), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF4CA83), onPrimaryContainer = Color(0xFF3E260A),
    secondary = Color(0xFF69401C), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8CB96), onSecondaryContainer = Color(0xFF392719),
    tertiary = Color(0xFF69401C), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF4CA83), onTertiaryContainer = Color(0xFF3E260A),
    background = Color(0xFFF1DDB5), onBackground = Color(0xFF392719),
    surface = Color(0xFFFFF0D2), onSurface = Color(0xFF392719),
    surfaceVariant = Color(0xFFE8CB96), onSurfaceVariant = Color(0xFF5C432C),
    outline = Color(0xFF926D40), surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFFFFF0D2), surfaceDim = Color(0xFFF1DDB5),
    surfaceContainerLowest = Color(0xFFFFF0D2), surfaceContainerLow = Color(0xFFFFF0D2),
    surfaceContainer = Color(0xFFFFF0D2), surfaceContainerHigh = Color(0xFFE8CB96),
    surfaceContainerHighest = Color(0xFFE8CB96)
)

private val PAPER_MODERNColorScheme = lightColorScheme(
    primary = Color(0xFF174EB6), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E5FF), onPrimaryContainer = Color(0xFF12336E),
    secondary = Color(0xFF006C62), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3E8EF), onSecondaryContainer = Color(0xFF192330),
    tertiary = Color(0xFF006C62), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9E5FF), onTertiaryContainer = Color(0xFF12336E),
    background = Color(0xFFF2F3F5), onBackground = Color(0xFF192330),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF192330),
    surfaceVariant = Color(0xFFE3E8EF), onSurfaceVariant = Color(0xFF465263),
    outline = Color(0xFF758195), surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFFFFFFFF), surfaceDim = Color(0xFFF2F3F5),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFE3E8EF),
    surfaceContainerHighest = Color(0xFFE3E8EF)
)

private fun scale(style: TextStyle, scale: Float): TextStyle {
    return style.copy(
        fontSize = if (style.fontSize.isSpecified) style.fontSize * scale else style.fontSize,
        lineHeight = if (style.lineHeight.isSpecified) style.lineHeight * scale else style.lineHeight
    )
}

private fun scaleTypography(typography: Typography, scale: Float): Typography {
    return Typography(
        displayLarge = scale(typography.displayLarge, scale),
        displayMedium = scale(typography.displayMedium, scale),
        displaySmall = scale(typography.displaySmall, scale),
        headlineLarge = scale(typography.headlineLarge, scale),
        headlineMedium = scale(typography.headlineMedium, scale),
        headlineSmall = scale(typography.headlineSmall, scale),
        titleLarge = scale(typography.titleLarge, scale),
        titleMedium = scale(typography.titleMedium, scale),
        titleSmall = scale(typography.titleSmall, scale),
        bodyLarge = scale(typography.bodyLarge, scale),
        bodyMedium = scale(typography.bodyMedium, scale),
        bodySmall = scale(typography.bodySmall, scale),
        labelLarge = scale(typography.labelLarge, scale),
        labelMedium = scale(typography.labelMedium, scale),
        labelSmall = scale(typography.labelSmall, scale)
    )
}

internal fun colorSchemeForTheme(appTheme: AppTheme): ColorScheme = when (appTheme) {
    AppTheme.COSMICO -> CosmicoColorScheme
    AppTheme.AMOLED -> AmoledColorScheme
    AppTheme.MEDIANOCHE_AZUL -> MidnightBlueColorScheme
    AppTheme.AMBAR_CALIDO -> WarmAmberColorScheme
    AppTheme.ESMERALDA_3D -> Emerald3DColorScheme
    AppTheme.CYBER_NEON_3D -> CyberNeonColorScheme
    AppTheme.AMOLED_PURE -> AMOLED_PUREColorScheme
    AppTheme.ELECTRIC_BLUE -> ELECTRIC_BLUEColorScheme
    AppTheme.VIVID_FUCHSIA -> VIVID_FUCHSIAColorScheme
    AppTheme.VIVID_LIME -> VIVID_LIMEColorScheme
    AppTheme.VIVID_SUNSET -> VIVID_SUNSETColorScheme
    AppTheme.VIVID_VIOLET -> VIVID_VIOLETColorScheme
    AppTheme.FLAT_COBALT -> FLAT_COBALTColorScheme
    AppTheme.FLAT_CRIMSON -> FLAT_CRIMSONColorScheme
    AppTheme.PAPER_SOFT_SEPIA -> PAPER_SOFT_SEPIAColorScheme
    AppTheme.PAPER_AMBER_SEPIA -> PAPER_AMBER_SEPIAColorScheme
    AppTheme.PAPER_MODERN -> PAPER_MODERNColorScheme
}

/** Apply the custom palette via the existing Material theme, not a second theme engine. */
internal fun customColorScheme(palette: CustomThemePalette): ColorScheme {
    fun color(value: String) = Color(0xFF000000 or value.substring(1).toLong(16))
    fun ink(value: Color) = if (value.luminance() >= 0.17912878f) Color.Black else Color.White
    val primary = color(palette.primary)
    val secondary = color(palette.secondary)
    val tertiary = color(palette.tertiary)
    val background = color(palette.background)
    val surface = color(palette.surface)
    val base = if (palette.isLight) lightColorScheme() else darkColorScheme()
    val primaryContainer = lerp(surface, primary, 0.15f)
    val secondaryContainer = lerp(surface, secondary, 0.15f)
    val tertiaryContainer = lerp(surface, tertiary, 0.15f)
    return base.copy(
        primary = primary, onPrimary = ink(primary),
        primaryContainer = primaryContainer, onPrimaryContainer = ink(primaryContainer),
        secondary = secondary, onSecondary = ink(secondary),
        secondaryContainer = secondaryContainer, onSecondaryContainer = ink(secondaryContainer),
        tertiary = tertiary, onTertiary = ink(tertiary),
        tertiaryContainer = tertiaryContainer, onTertiaryContainer = ink(tertiaryContainer),
        background = background, onBackground = ink(background),
        surface = surface, onSurface = ink(surface),
        surfaceVariant = surface, onSurfaceVariant = ink(surface),
        outline = lerp(surface, ink(surface), 0.65f), outlineVariant = lerp(surface, ink(surface), 0.35f),
        surfaceTint = primary, inverseSurface = ink(surface), inverseOnSurface = surface,
        inversePrimary = surface, surfaceBright = surface, surfaceDim = background,
        surfaceContainerLowest = background, surfaceContainerLow = surface,
        surfaceContainer = surface, surfaceContainerHigh = surface, surfaceContainerHighest = surface
    )
}

@Composable
fun MyApplicationTheme(
    appTheme: AppTheme = AppTheme.COSMICO,
    appFontSize: AppFontSize = AppFontSize.NORMAL,
    appIconSize: AppIconSize = AppIconSize.NORMAL,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    advanced: AdvancedSettings = AdvancedSettings(),
    allowImageDownloads: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (advanced[SettingKey.APPEARANCE_MODE] == "custom")
        CustomThemePalette.parse(advanced[SettingKey.CUSTOM_PALETTE]) else null
    val original = colorSchemeForTheme(appTheme)
    val accent = when (advanced[SettingKey.ACCENT]) {
        "blue" -> if (appTheme.isPaper) Color(0xFF164CA0) else Color(0xFF69D2FF)
        "green" -> if (appTheme.isPaper) Color(0xFF245B31) else Color(0xFFAAEF8C)
        "violet" -> if (appTheme.isPaper) Color(0xFF61359B) else Color(0xFFE0BDFF)
        "amber" -> if (appTheme.isPaper) Color(0xFF804600) else Color(0xFFFFD073)
        else -> null
    }
    val colorScheme = if (palette != null) customColorScheme(palette) else if (accent == null) original else original.copy(
        primary = accent,
        onPrimary = if (accent.luminance() > 0.179f) Color.Black else Color.White
    )

    val scaledTypography = scaleTypography(Typography, appFontSize.scale)

    CompositionLocalProvider(
        LocalIconScale provides appIconSize.scale,
        LocalPureBlackTheme provides (palette == null && appTheme == AppTheme.AMOLED_PURE),
        LocalFlatTheme provides (palette != null || appTheme.isFlat),
        LocalAdvancedSettings provides advanced,
        LocalImageDownloadsAllowed provides allowImageDownloads
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            content = content
        )
    }
}
