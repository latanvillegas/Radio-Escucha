package studio.latanvillegas.openradio.data

import android.content.Context
import android.util.AtomicFile
import studio.latanvillegas.openradio.BuildConfig
import kotlinx.coroutines.CancellationException
import java.io.File
import com.squareup.moshi.JsonReader
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

internal data class RemoteLanguageEntry(
    val code: String,
    val name: String,
    val file: String,
    val sha256: String,
    val bytes: Int,
    val strings: Int
)

/** Explicit, bounded downloads from one fixed HTTPS origin. No arbitrary URLs or redirects. */
internal object RemoteLanguageCatalog {
    internal fun catalogBranch(officialRelease: Boolean): String = if (officialRelease) "main" else "dev"
    private val branch = catalogBranch(BuildConfig.OFFICIAL_RELEASE && !BuildConfig.DEBUG)
    val PUBLIC_URL = "https://github.com/latanvillegas/Radio-Escucha/tree/$branch/languages"
    private val BASE_URL = "https://raw.githubusercontent.com/latanvillegas/Radio-Escucha/$branch/languages/"
    private const val CATALOG_FILE = "catalog-v1.json"
    private const val MAX_CATALOG_BYTES = 256 * 1024
    private const val MAX_ENTRIES = 500
    private val tag = Regex("[A-Za-z]{2,8}(?:-[A-Za-z0-9]{1,8}){0,7}")
    private val digestPattern = Regex("[0-9a-f]{64}")
    private val client by lazy {
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun fetch(): List<RemoteLanguageEntry> = parseCatalog(readRemote(CATALOG_FILE, MAX_CATALOG_BYTES))

    data class CatalogSnapshot(val entries: List<RemoteLanguageEntry>, val offline: Boolean)

    fun fetchWithCache(context: Context): CatalogSnapshot {
        // Never reuse a development catalog in a production build or vice versa.
        val cache = AtomicFile(File(context.cacheDir, "remote-language-catalog-v1-$branch.json"))
        return loadSnapshot(
            readNetwork = { readRemote(CATALOG_FILE, MAX_CATALOG_BYTES) },
            readCache = { cache.openRead().use { readBounded(it, MAX_CATALOG_BYTES) } },
            writeCache = { raw ->
                val stream = cache.startWrite()
                try {
                    stream.write(raw)
                    cache.finishWrite(stream)
                } catch (e: Exception) {
                    cache.failWrite(stream)
                    throw e
                }
            }
        )
    }

    /** Only a complete, validated network catalog may replace the last valid snapshot. */
    internal fun loadSnapshot(
        readNetwork: () -> ByteArray,
        readCache: () -> ByteArray,
        writeCache: (ByteArray) -> Unit
    ): CatalogSnapshot {
        val raw: ByteArray
        val entries: List<RemoteLanguageEntry>
        try {
            raw = readNetwork()
            entries = parseCatalog(raw)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (networkError: Exception) {
            return try {
                CatalogSnapshot(parseCatalog(readCache()), true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (cacheError: Exception) {
                if (cacheError !== networkError) networkError.addSuppressed(cacheError)
                throw networkError
            }
        }
        try {
            writeCache(raw)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A cache write failure does not invalidate the verified network result.
        }
        return CatalogSnapshot(entries, false)
    }

    fun publicPackUrl(entry: RemoteLanguageEntry): String {
        validateEntry(entry)
        return BASE_URL + entry.file
    }

    fun download(entry: RemoteLanguageEntry): LanguagePack {
        validateEntry(entry)
        return verifyPack(entry, readRemote(entry.file, entry.bytes))
    }

    private fun readRemote(file: String, limit: Int): ByteArray {
        require(file == CATALOG_FILE || Regex("openradio-[a-z0-9-]{2,64}\\.json").matches(file))
        val request = Request.Builder().url(BASE_URL + file)
            .header("Accept", "application/json, text/plain")
            .header("Cache-Control", "no-cache")
            .get().build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw java.io.IOException("HTTP " + response.code)
            val body = response.body ?: error("body")
            require(body.contentLength() <= limit) { "size" }
            readBounded(body.byteStream(), limit)
        }
    }

    private fun readBounded(input: InputStream, limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(n > 0 && output.size() + n <= limit) { "size" }
            output.write(buffer, 0, n)
        }
        return output.toByteArray()
    }

    private fun string(reader: JsonReader, limit: Int): String {
        require(reader.peek() == JsonReader.Token.STRING)
        return reader.nextString().also { value ->
            require(value.isNotBlank() && value.length <= limit &&
                value.none { it.isISOControl() || it in '\u202A'..'\u202E' || it in '\u2066'..'\u2069' } &&
                Charsets.UTF_8.newEncoder().canEncode(value))
        }
    }

    private fun integer(reader: JsonReader): Int {
        require(reader.peek() == JsonReader.Token.NUMBER)
        return reader.nextInt()
    }

    internal fun parseCatalog(bytes: ByteArray): List<RemoteLanguageEntry> {
        require(bytes.size <= MAX_CATALOG_BYTES)
        val raw = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
        JsonReader.of(Buffer().writeUtf8(raw)).use { reader ->
            var version = 0
            val result = mutableListOf<RemoteLanguageEntry>()
            val fields = mutableSetOf<String>()
            val codes = mutableSetOf<String>()
            reader.beginObject()
            while (reader.hasNext()) {
                val key = reader.nextName()
                require(fields.add(key))
                when (key) {
                    "schema_version" -> version = integer(reader)
                    "packs" -> {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            require(result.size < MAX_ENTRIES)
                            val entry = readEntry(reader)
                            require(codes.add(entry.code))
                            result.add(entry)
                        }
                        reader.endArray()
                    }
                    else -> error("catalog field")
                }
            }
            reader.endObject()
            require(version == 1 && "packs" in fields && reader.peek() == JsonReader.Token.END_DOCUMENT)
            return result.sortedBy { it.name.lowercase(Locale.ROOT) }
        }
    }

    private fun readEntry(reader: JsonReader): RemoteLanguageEntry {
        var code = ""
        var name = ""
        var file = ""
        var hash = ""
        var bytes = 0
        var strings = 0
        val fields = mutableSetOf<String>()
        reader.beginObject()
        while (reader.hasNext()) {
            val key = reader.nextName()
            require(fields.add(key))
            when (key) {
                "language_code" -> code = string(reader, 64)
                "language_name" -> name = string(reader, 80)
                "file" -> file = string(reader, 100)
                "sha256" -> hash = string(reader, 64)
                "bytes" -> bytes = integer(reader)
                "strings" -> strings = integer(reader)
                else -> error("pack field")
            }
        }
        reader.endObject()
        require(fields.size == 6)
        return RemoteLanguageEntry(code, name, file, hash, bytes, strings).also(::validateEntry)
    }

    private fun validateEntry(entry: RemoteLanguageEntry) {
        require(tag.matches(entry.code))
        val locale = Locale.Builder().setLanguageTag(entry.code).build()
        require(locale.language.isNotBlank() && locale.language != "und" && locale.toLanguageTag() == entry.code)
        require(entry.file == "openradio-" + entry.code.lowercase(Locale.ROOT) + ".json")
        require(digestPattern.matches(entry.sha256) && entry.bytes in 1..PACK_MAX_BYTES)
        require(entry.strings in 1..LanguagePacks.totalStrings)
    }

    internal fun verifyPack(entry: RemoteLanguageEntry, bytes: ByteArray): LanguagePack {
        validateEntry(entry)
        require(bytes.size == entry.bytes) { "size mismatch" }
        val actual = MessageDigest.getInstance("SHA-256").digest(bytes)
        val expected = ByteArray(32) { entry.sha256.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        require(MessageDigest.isEqual(actual, expected)) { "checksum mismatch" }
        return LanguagePackCodec.read(ByteArrayInputStream(bytes)).also { pack ->
            require(pack.code == entry.code && pack.name == entry.name && pack.translations.size == entry.strings) { "metadata mismatch" }
        }
    }
}
