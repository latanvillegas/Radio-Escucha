package studio.latanvillegas.openradio.data

import java.util.Locale
import kotlin.math.pow

/** Appearance preferences are independent of the stable 17 built-in theme identifiers. */
internal data class CustomThemePalette(
    val primary: String,
    val secondary: String,
    val tertiary: String,
    val background: String,
    val surface: String
) {
    val colors: List<String> get() = listOf(primary, secondary, tertiary, background, surface)
    val isLight: Boolean get() = luminance(background) >= 0.179128784747792
    fun encode(): String = colors.joinToString("|")

    companion object {
        private val hex = Regex("#[0-9A-F]{6}")
        val darkDefault = CustomThemePalette("#B5C7FF", "#A9DBD1", "#FFC2D1", "#10131A", "#20242D")
        val lightDefault = CustomThemePalette("#1746A2", "#17644D", "#842C61", "#FAF8FF", "#F1EDF7")

        fun parse(value: String): CustomThemePalette? {
            val colors = value.split('|')
            if (colors.size != 5 || colors.any { !hex.matches(it) }) return null
            val palette = CustomThemePalette(colors[0], colors[1], colors[2], colors[3], colors[4])
            // Both backgrounds use the same foreground polarity. Accent roles are also used as text/icons.
            if ((luminance(palette.surface) >= 0.179128784747792) != palette.isLight) return null
            if (colors.take(3).any { contrast(it, palette.surface) < 4.5 || contrast(it, palette.background) < 4.5 }) return null
            return palette
        }

        fun canonicalHex(value: String): String? {
            val candidate = value.trim().uppercase(Locale.ROOT).let { if (it.startsWith("#")) it else "#$it" }
            return candidate.takeIf(hex::matches)
        }

        fun rgb(red: Int, green: Int, blue: Int): String {
            require(listOf(red, green, blue).all { it in 0..255 })
            return String.format(Locale.ROOT, "#%02X%02X%02X", red, green, blue)
        }

        private fun luminance(value: String): Double {
            fun channel(offset: Int): Double {
                val x = value.substring(offset, offset + 2).toInt(16) / 255.0
                return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(1) + 0.7152 * channel(3) + 0.0722 * channel(5)
        }

        private fun contrast(a: String, b: String): Double {
            val x = luminance(a)
            val y = luminance(b)
            return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
        }
    }
}

/** Daily schedule uses local wall time; no alarms, permissions or background services. */
internal data class ThemeSchedule(
    val dayStart: Int,
    val nightStart: Int,
    val dayTheme: AppTheme,
    val nightTheme: AppTheme
) {
    init { require(dayStart in 0..1439 && nightStart in 0..1439 && dayStart != nightStart) }

    fun themeAt(minute: Int): AppTheme {
        require(minute in 0..1439)
        val isDay = if (dayStart < nightStart) minute in dayStart until nightStart
                    else minute >= dayStart || minute < nightStart
        return if (isDay) dayTheme else nightTheme
    }

    fun encode(): String = "${formatTime(dayStart)}|${formatTime(nightStart)}|${dayTheme.name}|${nightTheme.name}"

    companion object {
        val default = ThemeSchedule(7 * 60, 19 * 60, AppTheme.PAPER_MODERN, AppTheme.AMOLED_PURE)
        fun formatTime(minute: Int): String = String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)
        fun parseTime(value: String): Int? {
            if (!Regex("[0-9]{2}:[0-9]{2}").matches(value)) return null
            val h = value.substring(0, 2).toInt()
            val m = value.substring(3).toInt()
            return if (h in 0..23 && m in 0..59) h * 60 + m else null
        }
        fun parse(value: String): ThemeSchedule? {
            val parts = value.split('|')
            if (parts.size != 4) return null
            val day = parseTime(parts[0]) ?: return null
            val night = parseTime(parts[1]) ?: return null
            if (day == night) return null
            val a = AppTheme.entries.firstOrNull { it.name == parts[2] } ?: return null
            val b = AppTheme.entries.firstOrNull { it.name == parts[3] } ?: return null
            return ThemeSchedule(day, night, a, b)
        }
    }
}
