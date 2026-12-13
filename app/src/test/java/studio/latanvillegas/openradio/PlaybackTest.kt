package studio.latanvillegas.openradio

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.DecoderInputBuffer
import androidx.media3.exoplayer.BaseRenderer
import androidx.media3.exoplayer.FormatHolder
import androidx.media3.exoplayer.RendererConfiguration
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.SampleStream
import studio.latanvillegas.openradio.util.StreamFormatHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import studio.latanvillegas.openradio.service.PlaybackService
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PlaybackTest {
    @Test
    fun testPlaybackServiceLifecycle() {
        val serviceController = Robolectric.buildService(PlaybackService::class.java)
        val service = serviceController.create().get()
        assertNotNull(service)
        serviceController.destroy()
    }

    @OptIn(UnstableApi::class)
    @Test
    fun audioOnlyVideoRendererClearsEndOfStreamOnPositionReset() {
        // Exercise the private renderer through Media3's public lifecycle without
        // changing production visibility or initializing a real audio/video decoder.
        val rendererType = StreamFormatHelper::class.java.declaredClasses
            .single { it.simpleName == "AudioOnlyVideoDiscardRenderer" }
        val renderer = rendererType.getDeclaredConstructor().apply {
            isAccessible = true
        }.newInstance() as BaseRenderer
        val stream = object : SampleStream {
            override fun isReady(): Boolean = true
            override fun maybeThrowError() = Unit
            override fun readData(
                formatHolder: FormatHolder,
                buffer: DecoderInputBuffer,
                readFlags: Int
            ): Int {
                buffer.addFlag(C.BUFFER_FLAG_END_OF_STREAM)
                return C.RESULT_BUFFER_READ
            }
            override fun skipData(positionUs: Long): Int = 0
        }
        val format = Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).build()
        renderer.enable(
            RendererConfiguration.DEFAULT, arrayOf(format), stream,
            0L, false, false, 0L, 0L, MediaSource.MediaPeriodId("test-period")
        )
        try {
            for (keyFrameReset in listOf(true, false)) {
                renderer.setCurrentStreamFinal()
                renderer.render(0L, 0L)
                assertTrue(renderer.isEnded)
                renderer.resetPosition(0L, keyFrameReset)
                assertFalse(renderer.isEnded)
            }
        } finally {
            renderer.disable()
            renderer.reset()
            renderer.release()
        }
    }
}
