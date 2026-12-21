package com.eragear.mhome.data.buttons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ButtonRemapTest {

    @Test
    fun `protected navigation, home, back, power and volume keys cannot be remapped`() {
        listOf(3, 4, 19, 20, 21, 22, 23, 24, 25, 26, 66, 164, 176).forEach { code ->
            assertFalse("keyCode $code should be protected", ButtonRemapRules.isRemappable(code))
        }
        assertTrue(ButtonRemapRules.isRemappable(ButtonRemapRules.KeyNetflix))
        assertTrue(ButtonRemapRules.isRemappable(ButtonRemapRules.KeyPrimeVideo))
        assertTrue(ButtonRemapRules.isRemappable(192)) // KEYCODE_BUTTON_5
    }

    @Test
    fun `upsert, remove and encode-decode round trip cleanly`() {
        val a = ButtonRemapRules.upsert(emptyList(), ButtonRemapRules.KeyNetflix, "Nút Netflix", "com.example.filmzone")
        val b = ButtonRemapRules.upsert(a, ButtonRemapRules.KeyPrimeVideo, "Nút Prime Video", "com.example.filmzone")
        assertEquals(2, b.size)

        val encoded = ButtonRemapRules.encode(b)
        assertEquals(b, ButtonRemapRules.decode(encoded))

        val replaced = ButtonRemapRules.upsert(b, ButtonRemapRules.KeyNetflix, "Nút Netflix", "com.google.android.youtube.tv")
        assertEquals("com.google.android.youtube.tv", replaced.first { it.keyCode == ButtonRemapRules.KeyNetflix }.targetPackage)

        val removed = ButtonRemapRules.remove(replaced, ButtonRemapRules.KeyPrimeVideo)
        assertEquals(1, removed.size)
    }

    @Test
    fun `upsert ignores protected keys`() {
        val result = ButtonRemapRules.upsert(emptyList(), 4, "Back", "com.example.filmzone")
        assertTrue(result.isEmpty())
    }
}