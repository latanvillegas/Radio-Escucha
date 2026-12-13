package studio.latanvillegas.openradio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.ui.components.trackClipboardText
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StationEnhancementsTest {
    @Test
    fun clipboardUsesOnlyAvailableTrackMetadata() {
        assertEquals("Song • Artist • Album", trackClipboardText(" Song ", "Artist", "Album"))
        assertEquals("Song", trackClipboardText("Song", null, " "))
        assertEquals("Song", trackClipboardText("Song", "Song", null))
        assertEquals("", trackClipboardText(null, "", " "))
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun englishResources() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Library", context.getString(R.string.ui_biblioteca))
        assertEquals("Pin station", context.getString(R.string.pin_station))
        assertEquals("Favorites (3)", context.getString(R.string.favorites_count, 3))
    }

    @Test
    @Config(qualifiers = "es-rPE")
    fun spanishResources() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Biblioteca", context.getString(R.string.ui_biblioteca))
        assertEquals("Fijar emisora", context.getString(R.string.pin_station))
        assertEquals("Favoritos (3)", context.getString(R.string.favorites_count, 3))
    }
}
