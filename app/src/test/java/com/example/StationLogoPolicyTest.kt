package com.example

import com.example.util.LogoImageLoader
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StationLogoPolicyTest {
    @Test fun noHostFaviconOrProxyIsInvented() {
        assertTrue(LogoImageLoader.buildCandidateUrls("", "https://shared.example/live").isEmpty())
        assertTrue(LogoImageLoader.buildCandidateUrls("https://shared.example/").isEmpty())
        assertTrue(LogoImageLoader.buildCandidateUrls("https://shared.example/index.html").isEmpty())
        assertEquals(listOf("https://shared.example/radio-logo.svg"),
            LogoImageLoader.buildCandidateUrls("http://shared.example/radio-logo.svg"))
    }

    @Test fun knownPublicCatalogImageCanUseMainTranscoderWithoutLeakingPrivateUrls() {
        val url = "https://static2.mytuner.mobi/media/tvos_radios/001/radio-retro-baladas-en-espanol.bfd1a8fd.png"
        val candidates = LogoImageLoader.buildCandidateUrls(url, allowPublicFallbacks = true)
        assertEquals(url, candidates.first())
        assertEquals(2, candidates.size)
        assertTrue(candidates.last().startsWith("https://wsrv.nl/?url="))
        assertEquals(listOf(url), LogoImageLoader.buildCandidateUrls(url))
        val secret = "$url?token=secret"
        assertEquals(listOf(secret), LogoImageLoader.buildCandidateUrls(secret, allowPublicFallbacks = true))
        val privateHost = "https://192.168.1.1/logo.png"
        assertEquals(listOf(privateHost), LogoImageLoader.buildCandidateUrls(privateHost, allowPublicFallbacks = true))
        assertTrue(LogoImageLoader.buildCandidateUrls("", "https://stream.zeno.fm/radio", true).isEmpty())
        assertTrue(LogoImageLoader.buildCandidateUrls("https://stream.zeno.fm/", allowPublicFallbacks = true).isEmpty())
        assertEquals(listOf("https://radio.example.org/favicon.ico",
            "https://www.google.com/s2/favicons?domain=radio.example.org&sz=256"),
            LogoImageLoader.buildCandidateUrls("https://radio.example.org/", allowPublicFallbacks = true))
    }

    @Test fun explicitUrlsAndBoundedInlineImagesOnly() {
        assertTrue(LogoImageLoader.buildCandidateUrls("ftp://example.org/logo.png").isEmpty())
        assertTrue(LogoImageLoader.buildCandidateUrls("https://user:pass@example.org/logo.png").isEmpty())
        val inline = "data:image/png;base64,AA=="
        assertEquals(listOf(inline), LogoImageLoader.buildCandidateUrls(inline))
        assertTrue(LogoImageLoader.buildCandidateUrls("data:image/png;base64," + "A".repeat(1_400_000)).isEmpty())
        assertTrue(LogoImageLoader.buildCandidateUrls("data:image/svg+xml,<svg/>").isEmpty())
    }
}
