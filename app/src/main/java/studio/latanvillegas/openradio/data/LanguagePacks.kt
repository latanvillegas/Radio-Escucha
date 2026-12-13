package studio.latanvillegas.openradio.data

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.LocaleList
import android.util.AtomicFile
import androidx.annotation.StringRes
import com.squareup.moshi.JsonReader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okio.Buffer
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.Locale

internal const val PACK_MAX_BYTES = 256 * 1024
internal const val PACK_MAX_INSTALLED = 100

data class LanguagePack(
    val code: String,
    val name: String,
    val direction: String,
    val author: String,
    val translations: Map<String, String>
) {
    val locale: Locale get() = Locale.forLanguageTag(code)
    val rtl: Boolean get() = direction == "rtl"
}

data class LanguagePackState(
    val installed: List<LanguagePack> = emptyList(),
    val activeCode: String? = null,
    val receiptRevision: Long = 0L
) {
    val active: LanguagePack? get() = installed.firstOrNull { it.code == activeCode }
}

internal object LanguagePackCodec {
    private val tagPattern = Regex("[A-Za-z]{2,8}(?:-[A-Za-z0-9]{1,8}){0,7}")
    private val formatPattern = Regex("%(?:[1-9][0-9]*\\$[dsf]|%)")
    private val illegalChars = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F\\u202A-\\u202E\\u2066-\\u2069]")
    private val validRootKeys = setOf("schema_version", "language_code", "language_name", "direction", "author", "translations")

    fun read(input: InputStream): LanguagePack {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(n > 0) { "input" }
            require(output.size() + n <= PACK_MAX_BYTES) { "size" }
            output.write(buffer, 0, n)
        }
        val raw = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(output.toByteArray())).toString().removePrefix("\uFEFF")
        return parse(raw)
    }

    private fun string(reader: JsonReader, max: Int): String {
        require(reader.peek() == JsonReader.Token.STRING) { "string" }
        return reader.nextString().also {
            require(it.length <= max && !illegalChars.containsMatchIn(it) && Charsets.UTF_8.newEncoder().canEncode(it)) { "text" }
        }
    }

    fun parse(raw: String): LanguagePack {
        require(raw.toByteArray(Charsets.UTF_8).size <= PACK_MAX_BYTES)
        JsonReader.of(Buffer().writeUtf8(raw)).use { reader ->
            var version = 0
            var code = ""
            var name = ""
            var direction = ""
            var author = ""
            val seen = mutableSetOf<String>()
            val translations = linkedMapOf<String, String>()
            reader.beginObject()
            while (reader.hasNext()) {
                val key = reader.nextName()
                require(key in validRootKeys && seen.add(key)) { "field" }
                when (key) {
                    "schema_version" -> {
                        require(reader.peek() == JsonReader.Token.NUMBER)
                        version = reader.nextInt()
                    }
                    "language_code" -> code = string(reader, 64)
                    "language_name" -> name = string(reader, 80).trim()
                    "direction" -> direction = string(reader, 3)
                    "author" -> author = string(reader, 120).trim()
                    "translations" -> {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val resource = reader.nextName()
                            require(resource in LanguagePackCatalog.ids && !translations.containsKey(resource)) { "key" }
                            val value = string(reader, 4096)
                            require(value.isNotBlank() && validFormat(resource, value)) { "format" }
                            translations[resource] = value
                        }
                        reader.endObject()
                    }
                }
            }
            reader.endObject()
            require(reader.peek() == JsonReader.Token.END_DOCUMENT)
            require(version == 1 && name.isNotBlank() && direction in setOf("ltr", "rtl") && translations.isNotEmpty()) { "schema" }
            require(tagPattern.matches(code)) { "tag" }
            val locale = Locale.Builder().setLanguageTag(code).build()
            require(locale.language.isNotBlank() && locale.language != "und") { "locale" }
            return LanguagePack(locale.toLanguageTag(), name, direction, author, translations.toMap())
        }
    }

    internal fun validFormat(key: String, value: String): Boolean {
        val required = LanguagePackCatalog.formats[key].orEmpty()
        if (required.isEmpty()) return !Regex("%(?:[0-9]+\\$|[dsf](?![A-Za-z]))").containsMatchIn(value)
        val matches = formatPattern.findAll(value).map { it.value }.toList()
        val stripped = formatPattern.replace(value, "")
        return '%' !in stripped && matches.filter { it != "%%" }.sorted() == required.sorted()
    }

    fun encode(pack: LanguagePack): ByteArray = JSONObject()
        .put("schema_version", 1)
        .put("language_code", pack.code)
        .put("language_name", pack.name)
        .put("direction", pack.direction)
        .put("author", pack.author)
        .put("translations", JSONObject(pack.translations))
        .toString(2).toByteArray(Charsets.UTF_8).also { require(it.size <= PACK_MAX_BYTES) }
}

/** Files are private data, never loaded as code or Android resources. Disk operations run on IO. */
object LanguagePacks {
    private const val PREFS = "external_language_packs"
    private const val ACTIVE = "active"
    private val _state = MutableStateFlow(LanguagePackState())
    val state = _state.asStateFlow()
    private var loaded = false

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun directory(context: Context) = File(context.applicationContext.filesDir, "language_packs")
    private fun file(context: Context, code: String) = AtomicFile(File(directory(context), code.lowercase(Locale.ROOT) + ".json"))

    @Synchronized
    fun initialize(context: Context) {
        if (loaded) return
        val folder = directory(context)
        // AtomicFile recovers an interrupted write when the base or backup is opened.
        val names = folder.listFiles().orEmpty()
            .map { it.name.removeSuffix(".bak") }
            .filter { it.endsWith(".json") }
            .distinct().sorted().take(PACK_MAX_INSTALLED)
        val packs = names.mapNotNull { name ->
            runCatching {
                AtomicFile(File(folder, name)).openRead().use(LanguagePackCodec::read)
                    .takeIf { name == it.code.lowercase(Locale.ROOT) + ".json" }
            }.getOrNull()
        }.sortedBy { it.name.lowercase(Locale.ROOT) }
        val active = prefs(context).getString(ACTIVE, null)?.takeIf { code -> packs.any { it.code == code } }
        _state.value = LanguagePackState(packs, active)
        loaded = true
    }

    fun preview(context: Context, uri: Uri): LanguagePack =
        context.contentResolver.openInputStream(uri)?.use(LanguagePackCodec::read) ?: error("input")

    @Synchronized
    fun install(context: Context, candidate: LanguagePack, verifiedRemoteSha256: String? = null) {
        require(verifiedRemoteSha256 == null || Regex("[0-9a-f]{64}").matches(verifiedRemoteSha256))
        initialize(context)
        val bytes = LanguagePackCodec.encode(candidate)
        val pack = LanguagePackCodec.parse(bytes.toString(Charsets.UTF_8))
        val current = _state.value
        require(current.installed.any { it.code == pack.code } || current.installed.size < PACK_MAX_INSTALLED)
        val folder = directory(context)
        check(folder.isDirectory || folder.mkdirs())
        val target = file(context, pack.code)
        val stream = target.startWrite()
        try {
            stream.write(bytes)
            target.finishWrite(stream)
        } catch (e: Exception) {
            target.failWrite(stream)
            throw e
        }
        // A receipt is bound to the actual installed content. A manual replacement or
        // interrupted write can never make an unrelated pack appear up to date.
        val receiptKey = "remote_receipt_" + pack.code
        val editor = prefs(context).edit()
        if (verifiedRemoteSha256 == null) editor.remove(receiptKey)
        else editor.putString(receiptKey, verifiedRemoteSha256 + ":" + fingerprint(pack))
        editor.apply()
        _state.value = current.copy(
            installed = (current.installed.filterNot { it.code == pack.code } + pack)
                .sortedBy { it.name.lowercase(Locale.ROOT) },
            receiptRevision = current.receiptRevision + 1
        )
    }

    private fun fingerprint(pack: LanguagePack): String {
        val bytes = LanguagePackCodec.encode(pack.copy(translations = pack.translations.toSortedMap()))
        return java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) }
    }

    fun matchesRemote(context: Context, pack: LanguagePack, sha256: String): Boolean =
        prefs(context).getString("remote_receipt_" + pack.code, null) == sha256 + ":" + fingerprint(pack)

    @Synchronized
    fun activate(context: Context, code: String) {
        initialize(context)
        require(_state.value.installed.any { it.code == code })
        check(prefs(context).edit().putString(ACTIVE, code).commit())
        _state.value = _state.value.copy(activeCode = code)
    }

    @Synchronized
    fun deactivate(context: Context) {
        prefs(context).edit().remove(ACTIVE).apply()
        _state.value = _state.value.copy(activeCode = null)
    }

    @Synchronized
    fun remove(context: Context, code: String) {
        initialize(context)
        require(_state.value.installed.any { it.code == code })
        if (_state.value.activeCode == code) deactivate(context)
        val target = file(context, code)
        target.delete()
        check(!target.baseFile.exists())
        prefs(context).edit().remove("remote_receipt_" + code).apply()
        _state.value = _state.value.let { current ->
            current.copy(installed = current.installed.filterNot { it.code == code },
                receiptRevision = current.receiptRevision + 1)
        }
    }

    fun template(context: Context): ByteArray {
        val config = Configuration(context.resources.configuration).apply { setLocales(LocaleList.forLanguageTags("en")) }
        val english = context.createConfigurationContext(config)
        val values = LanguagePackCatalog.ids.mapValues { (_, id) -> english.getString(id) }
        return LanguagePackCodec.encode(LanguagePack("en", "English", "ltr", "", values))
    }

    fun export(context: Context, uri: Uri, bytes: ByteArray) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } ?: error("output")
    }

    val totalStrings: Int get() = LanguagePackCatalog.ids.size

    fun text(context: Context, pack: LanguagePack?, @StringRes id: Int, vararg args: Any): String {
        val translated = LanguagePackCatalog.namesById[id]?.let { pack?.translations?.get(it) }
        if (translated != null) {
            if (args.isEmpty()) return translated
            try {
                return String.format(pack!!.locale, translated, *args)
            } catch (_: java.util.IllegalFormatException) {
                // A bad pack must never crash playback or UI.
            }
        }
        if (pack != null) SettingsTranslations.text(context, pack.locale, id, args)?.let { return it }
        return if (args.isEmpty()) context.getString(id) else context.getString(id, *args)
    }
}

fun Context.appString(@StringRes id: Int, vararg args: Any): String =
    LanguagePacks.text(this, LanguagePacks.state.value.active, id, *args)
