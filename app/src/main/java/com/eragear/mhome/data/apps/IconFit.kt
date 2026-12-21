package com.eragear.mhome.data.apps

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Decides whether a legacy (non-adaptive) icon can fill the round app tile.
 *
 * Many TV apps still ship a plain square icon: an opaque square, often with rounded corners and
 * sometimes with transparent padding around it (YouTube and Live TV on the dev TV). Drawn with a
 * margin it shows as a small square inside the circle. Like a launcher's icon normalizer, this
 * looks at the icon's alpha: when its shape covers the whole circle that fits inside it, the
 * shape can be scaled up until that circle is the tile. Round legacy icons pass the same test.
 * Free-standing shapes (a bare logo on transparency) return null and keep their margin.
 */
object IconFit {
    /** Alpha at or above this counts as part of the icon. */
    private const val Visible = 40

    /** Every sample on the circle must be at least this opaque. */
    private const val Solid = 200

    /** Samples sit this far from the center, as a share of the box side: just inside its circle. */
    private const val SampleRadius = 0.47f
    private const val Samples = 24

    /**
     * Returns the square `[left, top, right, bottom)` of the icon to scale to the whole tile, or
     * null when the icon must keep a margin. [alpha] holds 0–255 values, row by row, [size] × [size].
     */
    fun fillBox(alpha: IntArray, size: Int): IntArray? {
        var left = size
        var top = size
        var right = -1
        var bottom = -1
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (alpha[y * size + x] >= Visible) {
                    left = min(left, x)
                    top = min(top, y)
                    right = max(right, x)
                    bottom = max(bottom, y)
                }
            }
        }
        if (right < 0) return null
        val width = right - left + 1
        val height = bottom - top + 1
        // A tiny shape or a clearly non-square one (a wordmark, a tall logo) is not a full icon.
        if (min(width, height) < size / 2 || abs(width - height) > max(width, height) / 10) return null

        val side = max(width, height)
        val centerX = (left + right + 1) / 2f
        val centerY = (top + bottom + 1) / 2f
        val radius = side * SampleRadius
        for (i in 0 until Samples) {
            val angle = 2 * Math.PI * i / Samples
            val x = (centerX + cos(angle) * radius).toInt().coerceIn(0, size - 1)
            val y = (centerY + sin(angle) * radius).toInt().coerceIn(0, size - 1)
            if (alpha[y * size + x] < Solid) return null
        }
        val boxLeft = (centerX - side / 2f).toInt()
        val boxTop = (centerY - side / 2f).toInt()
        return intArrayOf(boxLeft, boxTop, boxLeft + side, boxTop + side)
    }
}
