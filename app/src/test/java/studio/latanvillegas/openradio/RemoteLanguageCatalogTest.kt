package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.RemoteLanguageCatalog
import studio.latanvillegas.openradio.data.RemoteLanguageEntry
import org.junit.Assert.*
import org.junit.Test
import java.security.MessageDigest

class RemoteLanguageCatalogTest {
    private val payload = """{"schema_version":1,"language_code":"de","language_name":"Deutsch","direction":"ltr","translations":{"ui_ajustes":"Einstellungen"}}""".toByteArray(Charsets.UTF_8)
    private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun entry() = RemoteLanguageEntry("de", "Deutsch", "openradio-de.json", digest(payload), payload.size, 1)
    private fun catalog(e: RemoteLanguageEntry = entry()): ByteArray =
        """{"schema_version":1,"packs":[{"language_code":"${e.code}","language_name":"${e.name}","file":"${e.file}","sha256":"${e.sha256}","bytes":${e.bytes},"strings":${e.strings}}]}""".toByteArray(Charsets.UTF_8)

    @Test
    fun selectsSeparateProductionAndDevelopmentCatalogs() {
        assertEquals("main", RemoteLanguageCatalog.catalogBranch(true))
        assertEquals("dev", RemoteLanguageCatalog.catalogBranch(false))
    }

    @Test
    fun invalidNetworkCatalogRecoversLastValidSnapshotWithoutReplacingIt() {
        var writes = 0
        for (invalid in listOf("not JSON".toByteArray(), catalog(entry().copy(sha256 = "bad")))) {
            val snapshot = RemoteLanguageCatalog.loadSnapshot(
                { invalid }, { catalog() }, { writes++ }
            )
            assertTrue(snapshot.offline)
            assertEquals(listOf(entry()), snapshot.entries)
        }
        assertEquals(0, writes)
        val offline = RemoteLanguageCatalog.loadSnapshot(
            { throw java.io.IOException("offline") }, { catalog() }, { writes++ }
        )
        assertTrue(offline.offline)
        assertEquals(0, writes)
        val online = RemoteLanguageCatalog.loadSnapshot(
            { catalog() }, { error("unexpected cache read") }, { writes++ }
        )
        assertFalse(online.offline)
        assertEquals(1, writes)
    }

    @Test
    fun invalidCacheDoesNotMaskNetworkFailureOrCancellation() {
        val original = java.io.IOException("network")
        val result = runCatching {
            RemoteLanguageCatalog.loadSnapshot(
                { throw original }, { "invalid".toByteArray() }, { error("unexpected write") }
            )
        }
        assertSame(original, result.exceptionOrNull())
        val cancelled = kotlinx.coroutines.CancellationException("cancelled")
        assertSame(cancelled, runCatching {
            RemoteLanguageCatalog.loadSnapshot(
                { throw cancelled }, { error("unexpected cache read") }, { error("unexpected write") }
            )
        }.exceptionOrNull())
    }

    @Test
    fun verifiesCatalogAndRealPayload() {
        val parsed = RemoteLanguageCatalog.parseCatalog(catalog()).single()
        assertEquals(entry(), parsed)
        assertEquals("Einstellungen", RemoteLanguageCatalog.verifyPack(parsed, payload).translations["ui_ajustes"])
    }

    @Test
    fun rejectsTamperingAndMetadataMismatch() {
        val e = entry()
        val changed = payload.copyOf().also { it[it.lastIndex - 4] = 0x41 }
        assertTrue(runCatching { RemoteLanguageCatalog.verifyPack(e, changed) }.isFailure)
        assertTrue(runCatching { RemoteLanguageCatalog.verifyPack(e.copy(bytes = e.bytes + 1), payload) }.isFailure)
        assertTrue(runCatching { RemoteLanguageCatalog.verifyPack(e.copy(name = "Other"), payload) }.isFailure)
        assertTrue(runCatching { RemoteLanguageCatalog.verifyPack(e.copy(strings = 2), payload) }.isFailure)
    }

    @Test
    fun rejectsUnsafePathsInvalidHashesDuplicateEntriesAndUnsupportedCatalogs() {
        for (bad in listOf(entry().copy(file = "../openradio-de.json"), entry().copy(file = "https://example.org/x.json"),
            entry().copy(sha256 = "123"), entry().copy(bytes = 300000), entry().copy(code = "DE"))) {
            assertTrue(runCatching { RemoteLanguageCatalog.parseCatalog(catalog(bad)) }.isFailure)
        }
        val json = catalog().toString(Charsets.UTF_8)
        val item = json.substringAfter("[") .substringBeforeLast("]")
        assertTrue(runCatching { RemoteLanguageCatalog.parseCatalog(json.replace(item, "$item,$item").toByteArray()) }.isFailure)
        assertTrue(runCatching { RemoteLanguageCatalog.parseCatalog(json.replace("\"schema_version\":1", "\"schema_version\":2").toByteArray()) }.isFailure)
    }
}
