package studio.latanvillegas.openradio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import studio.latanvillegas.openradio.util.encodeNotificationTrackDrawable

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class NotificationArtworkEncodingTest {
    @Test fun sharedBitmapIsEncodedWithoutMutatingOrRecyclingIt() {
        val source = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.RED)
        val drawable = BitmapDrawable(null, source)
        drawable.setBounds(1, 2, 20, 30)
        try {
            val bytes = requireNotNull(encodeNotificationTrackDrawable(drawable))
            val decoded = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
            try {
                assertEquals(384, decoded.width)
                assertEquals(192, decoded.height)
                assertEquals(Color.RED, decoded.getPixel(0, 0))
                assertFalse(source.isRecycled)
                assertEquals(Rect(1, 2, 20, 30), drawable.bounds)
            } finally { decoded.recycle() }
        } finally { source.recycle() }
    }

    @Test fun smallSharedBitmapIsNotRecycledWhenScalingReturnsOriginal() {
        val source = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        try {
            assertNotNull(encodeNotificationTrackDrawable(BitmapDrawable(null, source)))
            assertFalse(source.isRecycled)
        } finally { source.recycle() }
    }

    @Test fun privatelyOwnedDrawableWithoutConstantStateCanBeEncoded() {
        val drawable = object : Drawable() {
            override fun draw(canvas: Canvas) { canvas.drawColor(Color.BLUE) }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(colorFilter: ColorFilter?) {}
            @Deprecated("Deprecated in Android")
            override fun getOpacity(): Int = PixelFormat.OPAQUE
            override fun getIntrinsicWidth(): Int = 120
            override fun getIntrinsicHeight(): Int = 60
        }
        drawable.setBounds(3, 4, 13, 14)
        assertNull(drawable.constantState)
        val bytes = requireNotNull(encodeNotificationTrackDrawable(drawable))
        val decoded = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
        try {
            assertEquals(120, decoded.width)
            assertEquals(60, decoded.height)
            assertEquals(Color.BLUE, decoded.getPixel(0, 0))
            assertEquals(Rect(3, 4, 13, 14), drawable.bounds)
        } finally { decoded.recycle() }
    }
}
