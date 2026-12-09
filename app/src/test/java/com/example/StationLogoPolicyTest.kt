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

    @Test fun explicitUrlsAndBoundedInlineImagesOnly() {
        assertTrue(LogoImageLoader.buildCandidateUrls("ftp://example.org/logo.png").isEmpty())
        assertTrue(LogoImageLoader.buildCandidateUrls("https://user:pass@example.org/logo.png").isEmpty())
        val inline = "data:image/png;base64,AA=="
        assertEquals(listOf(inline), LogoImageLoader.buildCandidateUrls(inline))
        assertTrue(LogoImageLoader.buildCandidateUrls("data:image/png;base64," + "A".repeat(1_400_000)).isEmpty())
        assertTrue(LogoImageLoader.buildCandidateUrls("data:image/svg+xml,<svg/>").isEmpty())
    }
}
