package dev.unifitvpop

import android.view.Gravity
import org.junit.Assert.assertEquals
import org.junit.Test

class GravityTest {
    @Test
    fun mapsPiPupPositions() {
        assertEquals(Gravity.TOP or Gravity.END, gravityFor(0))
        assertEquals(Gravity.TOP or Gravity.START, gravityFor(1))
        assertEquals(Gravity.BOTTOM or Gravity.END, gravityFor(2))
        assertEquals(Gravity.BOTTOM or Gravity.START, gravityFor(3))
        assertEquals(Gravity.CENTER, gravityFor(4))
    }

    @Test
    fun unknownPositionFallsBackToTopRight() {
        assertEquals(Gravity.TOP or Gravity.END, gravityFor(99))
        assertEquals(Gravity.TOP or Gravity.END, gravityFor(-1))
    }
}
