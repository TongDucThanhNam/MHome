package com.eragear.mhome.data.prefs

/**
 * A user's order over keys that come and go: apps in "Ứng dụng của bạn" and rows on the home.
 * Pure so the rules are unit tested:
 * - keys the user already placed keep their saved position;
 * - keys not in the saved order (new apps or channels, or nothing saved yet) follow, in incoming order;
 * - saved keys that are missing right now (an uninstalled app, a channel the app dropped) are
 *   skipped, not forgotten, so they return to their old place.
 */
object SavedOrder {

    fun <T> arrange(items: List<T>, saved: List<String>, key: (T) -> String): List<T> {
        if (saved.isEmpty()) return items
        val rank = saved.withIndex().associate { (i, k) -> k to i }
        val (placed, fresh) = items.partition { key(it) in rank }
        return placed.sortedBy { rank.getValue(key(it)) } + fresh
    }

    /** Moves [key] by [delta] places, clamped to the ends. Returns [order] itself when nothing moves. */
    fun move(order: List<String>, key: String, delta: Int): List<String> {
        val from = order.indexOf(key)
        if (from < 0) return order
        val to = (from + delta).coerceIn(0, order.lastIndex)
        if (to == from) return order
        return order.toMutableList().apply { add(to, removeAt(from)) }
    }

    /**
     * Merges a reordered visible list back into the full saved order, so keys that are missing
     * right now keep their slots relative to the keys around them.
     */
    fun merge(saved: List<String>, visible: List<String>): List<String> {
        val visibleSet = visible.toSet()
        val queue = ArrayDeque(visible)
        val merged = saved.map { if (it in visibleSet) queue.removeFirst() else it }
        return merged + queue
    }
}
