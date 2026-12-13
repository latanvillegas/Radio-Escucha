package studio.latanvillegas.openradio.data

import java.text.Normalizer
import java.util.Locale

/** Named snapshots of the working palette. Editing or deleting a snapshot never changes the applied palette. */
internal data class NamedPalette(val name: String, val palette: CustomThemePalette)

internal object PaletteLibrary {
    const val MAX_ENTRIES = 24
    const val MAX_NAME_LENGTH = 48
    private const val MAX_BYTES = 12 * 1024

    fun canonicalName(raw: String): String? {
        val name = Normalizer.normalize(raw.trim(), Normalizer.Form.NFC)
        if (name.length !in 1..MAX_NAME_LENGTH || !Charsets.UTF_8.newEncoder().canEncode(name)) return null
        if (name.any { it == '|' || it == '\n' || it == '\r' ||
                    Character.isISOControl(it) || it in '\u202A'..'\u202E' || it in '\u2066'..'\u2069' ||
                    it == '\u2028' || it == '\u2029' }) return null
        return name
    }

    private fun identity(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFKC).lowercase(Locale.ROOT)

    fun available(raw: String, entries: List<NamedPalette>, except: String? = null): Boolean {
        val name = canonicalName(raw) ?: return false
        return entries.none { it.name != except && identity(it.name) == identity(name) }
    }

    /** Strict, bounded line format. The first pipe separates a name from the existing palette encoding. */
    fun decode(value: String): List<NamedPalette>? {
        if (value.isEmpty()) return emptyList()
        if (value.length > MAX_BYTES || value.toByteArray(Charsets.UTF_8).size > MAX_BYTES) return null
        val lines = value.split('\n')
        if (lines.size > MAX_ENTRIES) return null
        val result = mutableListOf<NamedPalette>()
        for (line in lines) {
            val separator = line.indexOf('|')
            if (separator < 1) return null
            val rawName = line.substring(0, separator)
            val name = canonicalName(rawName) ?: return null
            if (name != rawName || !available(name, result)) return null
            val palette = CustomThemePalette.parse(line.substring(separator + 1)) ?: return null
            result.add(NamedPalette(name, palette))
        }
        return result.toList()
    }

    fun encode(entries: List<NamedPalette>): String {
        require(entries.size <= MAX_ENTRIES)
        val encoded = entries.joinToString("\n") { it.name + "|" + it.palette.encode() }
        require(decode(encoded) == entries)
        return encoded
    }

    fun add(entries: List<NamedPalette>, rawName: String, palette: CustomThemePalette): List<NamedPalette> {
        require(entries.size < MAX_ENTRIES && available(rawName, entries))
        val name = requireNotNull(canonicalName(rawName))
        require(CustomThemePalette.parse(palette.encode()) == palette)
        return entries + NamedPalette(name, palette)
    }

    fun rename(entries: List<NamedPalette>, old: String, rawName: String): List<NamedPalette> {
        require(entries.any { it.name == old } && available(rawName, entries, old))
        val name = requireNotNull(canonicalName(rawName))
        return entries.map { if (it.name == old) it.copy(name = name) else it }
    }

    fun remove(entries: List<NamedPalette>, name: String): List<NamedPalette> {
        require(entries.any { it.name == name })
        return entries.filterNot { it.name == name }
    }
}
