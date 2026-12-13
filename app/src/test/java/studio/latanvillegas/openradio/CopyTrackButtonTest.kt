package studio.latanvillegas.openradio

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.ui.components.CopyTrackButton
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CopyTrackButtonTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun copyButtonRemainsVisibleWithoutMetadata() {
        compose.setContent { MyApplicationTheme { CopyTrackButton(null, null, null) } }
        compose.onNodeWithTag("copy_track").assertIsDisplayed()
    }

    @Test
    fun copyButtonWritesAvailableTrackMetadata() {
        compose.setContent { MyApplicationTheme { CopyTrackButton("Song", "Artist", "Album") } }
        compose.onNodeWithTag("copy_track").assertIsDisplayed().performClick()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("Song • Artist • Album", clipboard.primaryClip?.getItemAt(0)?.text.toString())
    }
}
