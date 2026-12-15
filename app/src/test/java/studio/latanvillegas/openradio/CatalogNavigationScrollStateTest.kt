package studio.latanvillegas.openradio

import org.junit.Assert.*
import org.junit.Test
import studio.latanvillegas.openradio.ui.CatalogNavigationScrollState

class CatalogNavigationScrollStateTest {
    @Test fun hidesAfterAccumulatedRealScrollAndShowsOnReverse() {
        val state = CatalogNavigationScrollState(12f)
        assertFalse(state.hidden)
        state.onConsumedScroll(-5f)
        state.onConsumedScroll(-6f)
        assertFalse(state.hidden)
        state.onConsumedScroll(-2f)
        assertTrue(state.hidden)
        state.onConsumedScroll(1f)
        assertFalse(state.hidden)
        state.onConsumedScroll(-1f)
        assertFalse(state.hidden)
    }

    @Test fun stationaryAndInvalidMovementDoesNotHideNavigation() {
        val state = CatalogNavigationScrollState(12f)
        repeat(20) { state.onConsumedScroll(0f) }
        state.onConsumedScroll(Float.NaN)
        assertFalse(state.hidden)
        state.onConsumedScroll(-20f)
        assertTrue(state.hidden)
        state.show()
        assertFalse(state.hidden)
        state.onConsumedScroll(-6f)
        state.show()
        state.onConsumedScroll(-7f)
        assertFalse(state.hidden)
    }
}
