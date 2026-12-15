package studio.latanvillegas.openradio.util

import android.content.Context
import android.os.Build
import android.util.Base64
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Multi-format station logo resolver and Coil ImageLoader singleton.
 *
 * Supports:
 * - Vector & Raster formats: PNG, JPG/JPEG, WebP, SVG, GIF, ICO, BMP, HEIF/AVIF (API 31+)
 * - Inline Base64 data URIs: data:image/png;base64,...
 * - Hotlink-protected radio hosts (estacionesfm.com, emisorasperu.com, radoxo.com, etc.)
 *   via Browser User-Agent + Origin Referer headers
 */
object LogoImageLoader {

    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private const val IMAGE_ACCEPT_HEADER =
        "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8"

    private const val MAX_INLINE_CHARS = 1_400_000
    private val WEBSITE_HTML_EXTENSIONS = setOf(".html", ".htm", ".php", ".asp", ".aspx", ".jsp")
    private val MARKDOWN_LINK_REGEX = Regex("""\[.*?]\((https?://[^)\s]+)\)""")

    @Volatile
    private var imageLoaderInstance: ImageLoader? = null

    /**
     * Shared OkHttpClient with Browser User-Agent, Referer injection for hotlink-protected
     * radio logo servers, and automatic retry on HTTP 403.
     */
    val okHttpClient: OkHttpClient by lazy {
        val headerInterceptor = Interceptor { chain ->
            val original = chain.request()
            val url = original.url
            val originReferer = "${url.scheme}://${url.host}/"

            val requestWithReferer = original.newBuilder()
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", IMAGE_ACCEPT_HEADER)
                .header("Referer", originReferer)
                .build()

            val response = chain.proceed(requestWithReferer)
            if (response.code == 403 || response.code == 406) {
                response.close()
                // Retry without Referer in case the CDN blocks self-referer
                val retryWithoutReferer = original.newBuilder()
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .header("Accept", "*/*")
                    .removeHeader("Referer")
                    .build()
                chain.proceed(retryWithoutReferer)
            } else {
                response
            }
        }

        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(false) // Never downgrade image requests to HTTP.
            .addInterceptor(headerInterceptor)
            .build()
    }

    /**
     * Returns the application-wide singleton Coil ImageLoader configured with SVG, GIF,
     * animated WebP decoders, browser headers, and persistent disk/memory caches.
     */
    fun get(context: Context): ImageLoader {
        return imageLoaderInstance ?: synchronized(this) {
            imageLoaderInstance ?: buildImageLoader(context.applicationContext).also {
                imageLoaderInstance = it
            }
        }
    }

    private fun buildImageLoader(appContext: Context): ImageLoader {
        return ImageLoader.Builder(appContext)
            .okHttpClient { okHttpClient }
            .components {
                add(SvgDecoder.Factory())
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve("station_logos_cache"))
                    .maxSizeBytes(40L * 1024 * 1024) // 40 MB persistent logo cache
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(180)
            .build()
    }

    /**
     * Cleans markdown escapes, accidental brackets, whitespace, or protocol-less URLs.
     */
    fun sanitizeLogoUrl(rawUrl: String): String {
        var cleaned = rawUrl.trim()
        if (cleaned.isEmpty()) return ""

        // Strip markdown link syntax if pasted like [url](url)
        val markdownMatch = MARKDOWN_LINK_REGEX.find(cleaned)
        if (markdownMatch != null) {
            cleaned = markdownMatch.groupValues[1]
        }

        // Remove markdown backslash escapes (e.g., https\://www\.estacionesfm.com/logos\_radio/...)
        cleaned = cleaned
            .replace("\\:", ":")
            .replace("\\.", ".")
            .replace("\\_", "_")
            .replace("\\-", "-")
            .replace("\\/", "/")
            .trim('"', '\'', ' ')

        if (cleaned.startsWith("data:image/", ignoreCase = true)) {
            return cleaned
        }
        // Do not transform arbitrary schemes into seemingly valid HTTPS hosts.
        if (Regex("^[A-Za-z][A-Za-z0-9+.-]*://").containsMatchIn(cleaned) &&
            !cleaned.startsWith("https://", ignoreCase = true) &&
            !cleaned.startsWith("http://", ignoreCase = true)) return ""

        if (cleaned.startsWith("//")) {
            cleaned = "https:$cleaned"
        } else if (!cleaned.startsWith("http://", ignoreCase = true) &&
            !cleaned.startsWith("https://", ignoreCase = true)
        ) {
            cleaned = "https://$cleaned"
        }

        // Radio logos are UI assets, not streams: never fetch over cleartext HTTP.
        if (cleaned.startsWith("http://", ignoreCase = true)) {
            cleaned = "https://" + cleaned.substring(7)
        }

        // Encode unescaped spaces in path
        cleaned = cleaned.replace(" ", "%20")
        return cleaned
    }

    /**
     * Decodes a `data:image/...;base64,...` URI directly to ByteArray if applicable.
     */
    fun decodeDataUriIfPresent(url: String): ByteArray? {
        if (!url.startsWith("data:image/", ignoreCase = true) || url.length > MAX_INLINE_CHARS) return null
        val commaIndex = url.indexOf(',')
        if (commaIndex == -1 || commaIndex >= url.length - 1) return null
        val metadata = url.substring(0, commaIndex)
        val payload = url.substring(commaIndex + 1)
        return try {
            if (metadata.contains(";base64", ignoreCase = true)) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                java.net.URLDecoder.decode(payload, "UTF-8").toByteArray(Charsets.UTF_8)
            }
        } catch (_: Exception) {
            null
        }
    }

    // Shared infrastructure is not an individual station's homepage.
    private val sharedHosts = setOf("static.mytuner.mobi", "static2.mytuner.mobi",
        "www.estacionesfm.com", "estacionesfm.com", "cdn.radoxo.com", "cdn.instant.audio",
        "images.zeno.fm", "proxy.zeno.fm", "upload.wikimedia.org", "e.rpp-noticias.io",
        "cr00.epimg.net", "emisorasperu.com", "www.emisorasperu.com", "wsrv.nl", "www.google.com",
        "zeno.fm", "stream.zeno.fm", "a1.sndcdn.com", "radio-browser.info")
    private val publicImageParams = setOf("w", "h", "width", "height", "size", "quality", "q",
        "format", "fit", "crop", "resize", "v", "ver", "version", "cb", "t", "dpr", "fm", "auto")
    private fun publicImageQuery(query: String?): Boolean =
        query == null || (query.length <= 512 && query.split('&').all { part ->
            val key = part.substringBefore('=').lowercase(java.util.Locale.ROOT)
            val value = part.substringAfter('=', "")
            key in publicImageParams && value.matches(Regex("[a-zA-Z0-9_.-]{1,32}"))
        })
    private fun safePublicHost(host: String): Boolean =
        host.length <= 253 && host.contains('.') && host.matches(Regex("[a-z0-9.-]+")) &&
            !host.matches(Regex("[0-9.]+")) &&
            !host.endsWith(".local") && !host.endsWith(".localhost") && !host.endsWith(".internal") &&
            !host.endsWith(".test") && !host.endsWith(".invalid") && !host.endsWith(".example")

    /** Direct explicit image first; narrowly scoped recovery for known public catalog assets. */
    @Suppress("UNUSED_PARAMETER")
    fun buildCandidateUrls(rawFaviconUrl: String, stationUrl: String = "",
                           allowPublicFallbacks: Boolean = false,
                           allowStationWebsite: Boolean = false): List<String> {
        val sanitized = sanitizeLogoUrl(rawFaviconUrl)
        if (sanitized.isEmpty()) return emptyList()
        if (sanitized.startsWith("data:image/", ignoreCase = true)) {
            return if (sanitized.length <= MAX_INLINE_CHARS && sanitized.contains(";base64,", ignoreCase = true))
                listOf(sanitized) else emptyList()
        }
        val uri = runCatching { URI(sanitized) }.getOrNull() ?: return emptyList()
        val path = uri.path.orEmpty().lowercase(java.util.Locale.ROOT)
        if (uri.host.equals("a1.sndcdn.com", ignoreCase = true) &&
            path == "/images/default_avatar_large.png") return emptyList()
        if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank() || uri.userInfo != null ||
            sanitized.length > 8192) return emptyList()
        val host = uri.host.lowercase(java.util.Locale.ROOT)
        val publicFallback = allowPublicFallbacks && safePublicHost(host) &&
            publicImageQuery(uri.rawQuery) && uri.rawFragment == null && (uri.port == -1 || uri.port == 443)
        val isPage = path.isBlank() || path == "/" || WEBSITE_HTML_EXTENSIONS.any { path.endsWith(it) }
        if (isPage && uri.rawQuery == null) {
            // Explicit catalog website only, never a domain inferred from a stream URL.
            if (allowStationWebsite && !publicFallback && safePublicHost(host) && host !in sharedHosts &&
                uri.rawFragment == null && (uri.port == -1 || uri.port == 443)) {
                return listOf("https://$host/favicon.ico")
            }
            if (!publicFallback || host in sharedHosts) return if (allowPublicFallbacks && path.isNotBlank() && path != "/") listOf(sanitized) else emptyList()
            return listOf("https://$host/favicon.ico", "https://www.google.com/s2/favicons?domain=$host&sz=256")
        }
        // An explicitly supplied public catalog logo can be extensionless, URL-encoded,
        // or use a CDN outside the previous fixed allowlist. Preserve the direct request.
        if (!publicFallback || host in setOf("wsrv.nl", "www.google.com") ||
            uri.rawPath.orEmpty().split('/').any { it == ".." || it == "." }) return listOf(sanitized)
        val encoded = java.net.URLEncoder.encode(sanitized, "UTF-8")
        return listOf(sanitized, "https://wsrv.nl/?url=$encoded&w=256&h=256&fit=contain&output=png")
    }

    /**
     * Discovery-only compatibility with main: explicit logo, conversion, broadcaster favicon.
     * A public directory snapshot is still a public image source even without a provider ID.
     * Never derive a logo from the stream host or send arbitrary query strings to a proxy.
     */
    internal fun discoverPublicCatalog(source: String?): Boolean =
        source?.removePrefix("snapshot:") in setOf("RadioBrowser", "iHeartRadio", "FMStream",
            "GitHubCurated", "OpenRadioCurated", "OpenRadio", "SomaFM")

    internal fun discoverHomepageLogo(homepage: String): String {
        val uri = runCatching { URI(sanitizeLogoUrl(homepage)) }.getOrNull() ?: return ""
        val host = uri.host?.lowercase(java.util.Locale.ROOT) ?: return ""
        if (!uri.scheme.equals("https", true) || !safePublicHost(host) || uri.userInfo != null ||
            uri.rawQuery != null || uri.rawFragment != null || (uri.port != -1 && uri.port != 443) ||
            host in sharedHosts) return ""
        return "https://$host/"
    }

    internal fun buildDiscoverCandidateUrls(rawFaviconUrl: String, source: String?,
                                            allowExternalLookup: Boolean): List<String> {
        val public = discoverPublicCatalog(source)
        val allowFallback = public && allowExternalLookup
        val candidates = LinkedHashSet(buildCandidateUrls(rawFaviconUrl,
            allowPublicFallbacks = allowFallback, allowStationWebsite = true))
        if (!allowFallback) return candidates.toList()
        val sanitized = sanitizeLogoUrl(rawFaviconUrl)
        val uri = runCatching { URI(sanitized) }.getOrNull() ?: return candidates.toList()
        val host = uri.host?.lowercase(java.util.Locale.ROOT) ?: return candidates.toList()
        if (!uri.scheme.equals("https", true) || uri.userInfo != null || !safePublicHost(host) ||
            (uri.port != -1 && uri.port != 443) || sanitized.length > 8192) return candidates.toList()
        // An unfamiliar query parameter must not prevent a domain-only fallback.
        // The query/fragment is never sent to Google and is still excluded from the proxy
        // unless the existing public image query policy accepts it.

        // Keep image candidates ahead of domain branding, as in main. Avoid common
        // shared/CDN hosts and SomaFM channel branding; their icons are not station-specific.
        // Do not classify a station's own static./media./images. subdomain as
        // shared infrastructure merely because of its label. main didn't do so.
        val shared = host in sharedHosts || host.endsWith(".wikimedia.org") ||
            host.endsWith(".wikia.nocities.org") || host.endsWith(".cloudfront.net") ||
            host.endsWith(".sndcdn.com") || host == "somafm.com" || host.endsWith(".somafm.com")
        if (!shared && candidates.isNotEmpty()) {
            // Only the public host is used; do not propagate URL credentials or query.
            candidates.add("https://$host/favicon.ico")
            candidates.add("https://www.google.com/s2/favicons?domain=$host&sz=256")
        }
        return candidates.toList()
    }

    /** Same Coil request and cache keys for the list, player and Media3 notification. */
    fun request(context: Context, url: String): coil.request.ImageRequest {
        val data = decodeDataUriIfPresent(url) ?: url
        return coil.request.ImageRequest.Builder(context)
            .data(data)
            .size(512)
            .allowHardware(false)
            .memoryCacheKey(url)
            .diskCacheKey(url)
            .crossfade(180)
            .build()
    }

    /** Use the same cover candidates for the UI and Android media session. */
    fun buildTrackArtworkCandidates(rawUrl: String): List<String> {
        val candidates = LinkedHashSet(buildCandidateUrls(rawUrl))
        val original = candidates.firstOrNull() ?: return emptyList()
        val uri = runCatching { URI(original) }.getOrNull()
        if (uri?.host?.endsWith(".mzstatic.com", ignoreCase = true) == true &&
            original.contains("600x600bb")) candidates.add(original.replace("600x600bb", "100x100bb"))
        return candidates.toList()
    }

    suspend fun notificationTrackArtwork(context: Context, rawUrl: String): ByteArray? {
        for (url in buildTrackArtworkCandidates(rawUrl)) {
            try {
                val imageRequest = request(context, url)
                val result = get(context).execute(imageRequest) as? coil.request.SuccessResult ?: continue
                val drawable = result.drawable
                // Read shared bitmap pixels without changing bounds or recycling the source.
                // For other drawables, use a private instance before drawing.
                val owned = if (drawable is android.graphics.drawable.BitmapDrawable) drawable
                    else drawable.constantState?.newDrawable(context.resources)?.mutate()
                        ?: (get(context).execute(imageRequest.newBuilder()
                            .memoryCachePolicy(coil.request.CachePolicy.DISABLED).build())
                            as? coil.request.SuccessResult)?.drawable ?: continue
                val bytes = encodeNotificationTrackDrawable(owned)
                if (bytes != null && bytes.isNotEmpty()) return bytes
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (_: Exception) { /* Try the next approved artwork candidate. */ }
        }
        return null
    }

    suspend fun notificationLogo(context: Context, rawUrl: String,
                                 allowPublicFallbacks: Boolean = false): ByteArray? =
        notificationImage(context, buildCandidateUrls(rawUrl, allowPublicFallbacks = allowPublicFallbacks, allowStationWebsite = true))

    private suspend fun notificationImage(context: Context, candidates: List<String>): ByteArray? {
        for (url in candidates) {
            val result = get(context).execute(request(context, url)) as? coil.request.SuccessResult ?: continue
            val drawable = result.drawable
            val width = drawable.intrinsicWidth.coerceAtLeast(1)
            val height = drawable.intrinsicHeight.coerceAtLeast(1)
            val ratio = minOf(1f, 384f / maxOf(width, height))
            val bitmap = android.graphics.Bitmap.createBitmap((width * ratio).toInt().coerceAtLeast(1),
                (height * ratio).toInt().coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            try {
                // Do not mutate bounds of a drawable shared by Coil's memory cache.
                val copy = drawable.constantState?.newDrawable(context.resources)?.mutate() ?: continue
                copy.setBounds(0, 0, bitmap.width, bitmap.height)
                copy.draw(android.graphics.Canvas(bitmap))
                return java.io.ByteArrayOutputStream().use { out ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                    out.toByteArray()
                }
            } finally { bitmap.recycle() }
        }
        return null
    }

}
