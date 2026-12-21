package com.eragear.mhome.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SavedOrderTest {

    private fun arrange(items: List<String>, saved: List<String>) = SavedOrder.arrange(items, saved) { it }

    @Test
    fun `nothing saved keeps the incoming order`() {
        assertEquals(listOf("a", "b", "c"), arrange(listOf("a", "b", "c"), emptyList()))
    }

    @Test
    fun `saved keys come first in saved order, new keys follow`() {
        assertEquals(listOf("c", "a", "b", "d"), arrange(listOf("a", "b", "c", "d"), listOf("c", "a", "b")))
    }

    @Test
    fun `missing keys in the saved order are skipped`() {
        assertEquals(listOf("b", "a"), arrange(listOf("a", "b"), listOf("gone", "b", "a")))
    }

    @Test
    fun `move shifts one place and clamps at both ends`() {
        val order = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), SavedOrder.move(order, "a", 1))
        assertEquals(listOf("a", "c", "b"), SavedOrder.move(order, "c", -1))
        assertSame(order, SavedOrder.move(order, "a", -1))
        assertSame(order, SavedOrder.move(order, "c", 1))
        assertSame(order, SavedOrder.move(order, "missing", 1))
    }

    @Test
    fun `merge keeps missing keys in their slots`() {
        assertEquals(listOf("b", "gone", "a", "new"), SavedOrder.merge(listOf("a", "gone", "b"), listOf("b", "a", "new")))
        assertEquals(listOf("x", "y"), SavedOrder.merge(emptyList(), listOf("x", "y")))
    }
}
