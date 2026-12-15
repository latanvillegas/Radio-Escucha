package studio.latanvillegas.openradio.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import java.io.ByteArrayOutputStream

/** BitmapDrawable pixels may be shared; other drawables must be privately owned. */
internal fun encodeNotificationTrackDrawable(drawable: Drawable): ByteArray? {
    val source = (drawable as? BitmapDrawable)?.bitmap
    if (source?.isRecycled == true) return null
    val width = source?.width ?: drawable.intrinsicWidth.takeIf { it > 0 } ?: 384
    val height = source?.height ?: drawable.intrinsicHeight.takeIf { it > 0 } ?: 384
    val ratio = minOf(1f, 384f / maxOf(width, height))
    val w = (width * ratio).toInt().coerceAtLeast(1)
    val h = (height * ratio).toInt().coerceAtLeast(1)
    val bitmap = if (source != null) Bitmap.createScaledBitmap(source, w, h, true)
        else Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    try {
        if (source == null) {
            val originalBounds = Rect(drawable.bounds)
            try {
                drawable.setBounds(0, 0, w, h)
                drawable.draw(Canvas(bitmap))
            } finally {
                drawable.bounds = originalBounds
            }
        }
        return ByteArrayOutputStream().use { out ->
            if (bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
                out.toByteArray().takeIf { it.isNotEmpty() } else null
        }
    } finally {
        if (bitmap !== source) bitmap.recycle()
    }
}
