package com.example.ui.theme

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
import com.example.data.AppFontSize
import com.example.data.AppIconSize
import com.example.data.AppTheme

val LocalIconScale = staticCompositionLocalOf { 1.0f }
internal val LocalPureBlackTheme = staticCompositionLocalOf { false }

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
}

@Composable
fun MyApplicationTheme(
    appTheme: AppTheme = AppTheme.COSMICO,
    appFontSize: AppFontSize = AppFontSize.NORMAL,
    appIconSize: AppIconSize = AppIconSize.NORMAL,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeForTheme(appTheme)

    val scaledTypography = scaleTypography(Typography, appFontSize.scale)

    CompositionLocalProvider(
        LocalIconScale provides appIconSize.scale,
        LocalPureBlackTheme provides (appTheme == AppTheme.AMOLED_PURE)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            content = content
        )
    }
}
