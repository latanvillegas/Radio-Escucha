package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.util.LogoImageLoader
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

    @Test fun publicCatalogLogoRecoverySupportsOtherHostsAndImageFormats() {
        for (url in listOf("https://broadcaster.org/assets/logo",
            "https://cdn.broadcaster.org/logo%20radio.png?width=256&v=2",
            "https://cdn.broadcaster.org/Logo%20Radio.svg")) {
            val candidates = LogoImageLoader.buildCandidateUrls(url, allowPublicFallbacks = true)
            assertEquals(url, candidates.first())
            assertTrue(candidates.last().startsWith("https://wsrv.nl/?url="))
        }
        val privateUrl = "https://cdn.broadcaster.org/logo?access_token=secret"
        assertEquals(listOf(privateUrl), LogoImageLoader.buildCandidateUrls(privateUrl, allowPublicFallbacks = true))
        assertEquals(listOf("https://broadcaster.org/favicon.ico",
            "https://www.google.com/s2/favicons?domain=broadcaster.org&sz=256"),
            LogoImageLoader.buildCandidateUrls("https://broadcaster.org/index.html", allowPublicFallbacks = true))
    }

    @Test fun explicitStationWebsiteCanUseOwnFaviconWithoutExternalLookup() {
        val candidates = LogoImageLoader.buildCandidateUrls("https://broadcaster.org/index.html",
            allowStationWebsite = true)
        assertEquals(listOf("https://broadcaster.org/favicon.ico"), candidates)
        assertTrue(LogoImageLoader.buildCandidateUrls("", "https://broadcaster.org/live",
            allowStationWebsite = true).isEmpty())
    }

    @Test fun discoverRestoresMainDomainFallbackForPublicCatalogOnly() {
        val url = "https://broadcaster.org/assets/logo.png"
        val candidates = LogoImageLoader.buildDiscoverCandidateUrls(url, "RadioBrowser", true)
        assertEquals(url, candidates.first())
        assertTrue(candidates[1].startsWith("https://wsrv.nl/?url="))
        assertEquals("https://www.google.com/s2/favicons?domain=broadcaster.org&sz=256", candidates.last())
        assertEquals(listOf(url), LogoImageLoader.buildCandidateUrls(url))
        assertEquals(listOf(url), LogoImageLoader.buildDiscoverCandidateUrls(url, "local", true))
        assertEquals(listOf(url), LogoImageLoader.buildDiscoverCandidateUrls(url, "RadioBrowser", false))
        val privateQuery = LogoImageLoader.buildDiscoverCandidateUrls("$url?token=secret", "RadioBrowser", true)
        assertEquals("$url?token=secret", privateQuery.first())
        assertTrue(privateQuery.drop(1).none { it.contains("secret") || it.contains("wsrv.nl") })
        assertTrue(privateQuery.any { it.contains("google.com/s2") })
    }

    @Test fun discoverSupportsPublicSnapshotsAndSomaFmWithoutInventingChannelLogo() {
        val url = "https://broadcaster.org/assets/logo.png"
        assertTrue(LogoImageLoader.buildDiscoverCandidateUrls(url, "snapshot:FMStream", true).size > 1)
        val soma = "https://somafm.com/img/groovesalad120.png"
        val candidates = LogoImageLoader.buildDiscoverCandidateUrls(soma, "SomaFM", true)
        assertEquals(soma, candidates.first())
        assertEquals(2, candidates.size)
        assertTrue(candidates.none { it.contains("google.com/s2") })
        val cdn = "https://static2.mytuner.mobi/logo.png"
        assertEquals(2, LogoImageLoader.buildDiscoverCandidateUrls(cdn, "RadioBrowser", true).size)
    }

    @Test fun discoverDoesNotBlockDomainFallbackForImageSubdomainsOrUnknownQuery() {
        val url = "https://images.broadcaster.org/logo.png?rev=123"
        val candidates = LogoImageLoader.buildDiscoverCandidateUrls(url, "RadioBrowser", true)
        assertEquals(url, candidates.first())
        assertTrue(candidates.contains("https://images.broadcaster.org/favicon.ico"))
        assertTrue(candidates.contains("https://www.google.com/s2/favicons?domain=images.broadcaster.org&sz=256"))
    }

    @Test fun discoverUsesDirectoryHomepageOnlyWhenExplicitAndPublic() {
        assertEquals("https://broadcaster.org/", LogoImageLoader.discoverHomepageLogo("http://broadcaster.org/programs"))
        assertEquals("", LogoImageLoader.discoverHomepageLogo(""))
        assertEquals("", LogoImageLoader.discoverHomepageLogo("https://stream.zeno.fm/radio"))
        assertEquals("", LogoImageLoader.discoverHomepageLogo("https://user:pass@broadcaster.org/"))
        assertEquals("", LogoImageLoader.discoverHomepageLogo("https://192.168.1.1/"))
    }

    @Test fun musicalCoverUsesSameImageAtOriginalResolutionAsFallback() {
        val high = "https://is1-ssl.mzstatic.com/image/600x600bb.jpg"
        assertEquals(listOf(high, high.replace("600x600bb", "100x100bb")),
            LogoImageLoader.buildTrackArtworkCandidates(high))
        val other = "https://radio.example.org/cover.png"
        assertEquals(listOf(other), LogoImageLoader.buildTrackArtworkCandidates(other))
        assertTrue(LogoImageLoader.buildTrackArtworkCandidates("").isEmpty())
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
