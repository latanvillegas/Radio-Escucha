package studio.latanvillegas.openradio.data

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

/** Versioned, bounded first-page cache. Preserves original provider identities and classification. */
object DiscoverCacheManager {
    private const val PREF_NAME = "discover_cache_prefs"
    private const val PREFIX = "page_v5_"
    private const val CAPACITY = 24
    private const val MAX_ROWS = 60
    private const val MAX_BYTES = 256 * 1024
    private const val MAX_AGE = 7L * 24 * 60 * 60 * 1000
    private data class Cached(val timestamp: Long, val page: DiscoverPage)
    private val lock = Any()
    private val memory = LruCache<String, Cached>(CAPACITY)

    fun clear(context: Context) = synchronized(lock) {
        memory.evictAll()
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun key(criteria: DiscoverCriteria): String = PREFIX + MessageDigest.getInstance("SHA-256")
        .digest(criteria.cacheKey.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 255) }

    private fun valid(entry: Cached) = System.currentTimeMillis() - entry.timestamp in 0L..MAX_AGE

    internal suspend fun readPage(context: Context, criteria: DiscoverCriteria): DiscoverPage? =
        withContext(Dispatchers.IO) {
            val key = key(criteria)
            synchronized(lock) {
                memory.get(key)?.takeIf(::valid)?.let { return@synchronized it.page }
                val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                val raw = prefs.getString(key, null) ?: return@synchronized null
                val entry = runCatching {
                    require(raw.length <= MAX_BYTES)
                    val json = JSONObject(raw)
                    val hits = decode(json.getJSONArray("hits"))
                    val alternatives = decode(json.getJSONArray("alternatives"))
                    require(hits.size + alternatives.size <= MAX_ROWS)
                    Cached(json.getLong("time"), DiscoverPage(hits, alternatives,
                        json.getInt("consumed"), json.getBoolean("hasMore")))
                }.getOrNull()
                if (entry == null || !valid(entry)) {
                    memory.remove(key)
                    prefs.edit().remove(key).apply()
                    null
                } else {
                    memory.put(key, entry)
                    entry.page
                }
            }
        }

    internal suspend fun writePage(context: Context, criteria: DiscoverCriteria, page: DiscoverPage) {
        withContext(Dispatchers.IO) {
            if (page.hits.size + page.alternatives.size > MAX_ROWS) return@withContext
            val now = System.currentTimeMillis()
            val json = JSONObject().apply {
                put("time", now)
                put("hits", encode(page.hits))
                put("alternatives", encode(page.alternatives))
                put("consumed", page.consumed)
                put("hasMore", page.hasMore)
            }.toString()
            if (json.toByteArray(Charsets.UTF_8).size > MAX_BYTES) return@withContext
            ensureActive()
            synchronized(lock) {
                ensureActive()
                val key = key(criteria)
                val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                if ((memory.get(key)?.timestamp ?: 0L) > now) return@synchronized
                val editor = prefs.edit().putString(key, json)
                val old = prefs.all.filterKeys { it.startsWith(PREFIX) && it != key }
                    .map { (k, v) -> k to runCatching { JSONObject(v as String).getLong("time") }.getOrDefault(0L) }
                    .sortedByDescending { it.second }
                old.drop(CAPACITY - 1).forEach { (k, _) -> editor.remove(k); memory.remove(k) }
                prefs.all.keys.filter { it.startsWith("cache_") || it.startsWith("page_v3_") || it.startsWith("page_v4_") }.forEach { editor.remove(it) }
                editor.apply()
                memory.put(key, Cached(now, page))
            }
        }
    }

    private fun encode(hits: List<SearchHit>): JSONArray = JSONArray().apply {
        hits.forEach { hit ->
            val s = hit.station
            put(JSONObject().apply {
                put("key", hit.key); put("id", s.id); put("name", s.name); put("url", s.url)
                put("genre", s.genre); put("favorite", s.isFavorite); put("custom", s.isCustom)
                put("country", s.country); put("region", s.region); put("province", s.province)
                put("district", s.district); put("favicon", s.faviconUrl); put("pinned", s.isPinned)
                put("source", s.source ?: JSONObject.NULL); put("sourceId", s.sourceId ?: JSONObject.NULL)
            })
        }
    }

    private fun decode(array: JSONArray): List<SearchHit> {
        require(array.length() <= MAX_ROWS)
        return (0 until array.length()).map { index ->
            val row = array.getJSONObject(index)
            SearchHit(row.getString("key"), RadioStation(
                id = row.getInt("id"), name = row.getString("name"), url = row.getString("url"),
                genre = row.getString("genre"), isFavorite = row.getBoolean("favorite"),
                isCustom = row.getBoolean("custom"), country = row.getString("country"),
                region = row.getString("region"), province = row.getString("province"),
                district = row.getString("district"), faviconUrl = row.getString("favicon"),
                isPinned = row.getBoolean("pinned"),
                source = if (row.isNull("source")) null else row.getString("source"),
                sourceId = if (row.isNull("sourceId")) null else row.getString("sourceId")
            ))
        }
    }
}
