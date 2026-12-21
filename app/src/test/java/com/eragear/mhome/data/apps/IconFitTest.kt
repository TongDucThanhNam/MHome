package com.eragear.mhome.data.apps

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.hypot

class IconFitTest {
    private val size = 100

    private fun icon(inside: (x: Int, y: Int) -> Boolean) =
        IntArray(size * size) { if (inside(it % size, it / size)) 255 else 0 }

    @Test
    fun `square icon with transparent padding fills the tile`() {
        val alpha = icon { x, y -> x in 10..89 && y in 10..89 }
        assertArrayEquals(intArrayOf(10, 10, 90, 90), IconFit.fillBox(alpha, size))
    }

    @Test
    fun `rounded square fills the tile`() {
        // Corner radius 20 on an 80 px square: the corners are transparent, the circle inside is not.
        val alpha = icon { x, y ->
            val cx = x.coerceIn(30, 69)
            val cy = y.coerceIn(30, 69)
            x in 10..89 && y in 10..89 && hypot((x - cx).toDouble(), (y - cy).toDouble()) <= 20
        }
        assertArrayEquals(intArrayOf(10, 10, 90, 90), IconFit.fillBox(alpha, size))
    }

    @Test
    fun `round legacy icon fills the tile`() {
        val alpha = icon { x, y -> hypot(x - 49.5, y - 49.5) <= 45 }
        assertArrayEquals(intArrayOf(5, 5, 95, 95), IconFit.fillBox(alpha, size))
    }

    @Test
    fun `free-standing logo keeps its margin`() {
        // A play triangle: square bounds, but most of the circle inside them is transparent.
        val alpha = icon { x, y -> x in 10..89 && y in 10..89 && kotlin.math.abs(y - 49.5) <= (x - 10) / 2.0 }
        assertNull(IconFit.fillBox(alpha, size))
    }

    @Test
    fun `wide wordmark and empty icons keep their margin`() {
        assertNull(IconFit.fillBox(icon { x, y -> x in 5..94 && y in 30..69 }, size))
        assertNull(IconFit.fillBox(icon { _, _ -> false }, size))
    }
}
