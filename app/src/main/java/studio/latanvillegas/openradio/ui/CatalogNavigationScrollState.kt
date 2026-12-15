package studio.latanvillegas.openradio.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Hide only after actual upward catalog movement; a downward gesture reveals immediately. */
internal class CatalogNavigationScrollState(private val threshold: Float) {
    var hidden by mutableStateOf(false)
        private set
    private var distance = 0f

    fun onConsumedScroll(delta: Float) {
        if (!delta.isFinite()) return
        if (delta > 0f) {
            show()
        } else if (delta < 0f && !hidden) {
            distance -= delta
            if (distance >= threshold) hidden = true
        }
    }

    fun show() {
        distance = 0f
        hidden = false
    }
}
