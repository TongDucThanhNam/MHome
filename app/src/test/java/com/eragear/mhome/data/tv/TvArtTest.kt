package com.eragear.mhome.data.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class TvArtTest {

    @Test
    fun `aspect ratios map to card shapes`() {
        assertEquals(CardShape.Thumb, TvArt.shapeOf(0))
        assertEquals(CardShape.Thumb, TvArt.shapeOf(null))
        assertEquals(CardShape.Square, TvArt.shapeOf(3))
        assertEquals(CardShape.Poster, TvArt.shapeOf(4))
        assertEquals(CardShape.Poster, TvArt.shapeOf(5))
        assertEquals(CardShape.Poster, TvArt.shapeOf(6))
    }

    @Test
    fun `cards use the poster and fall back to the thumbnail with its own shape`() {
        assertEquals("p" to CardShape.Poster, TvArt.card(Artwork(posterUri = "p", posterAspectRatio = 5, thumbnailUri = "t")))
        assertEquals("t" to CardShape.Thumb, TvArt.card(Artwork(thumbnailUri = "t", posterAspectRatio = 5)))
    }

    @Test
    fun `backdrop prefers 16 by 9 art and never stretches posters or squares`() {
        assertEquals(Backdrop.Full("t"), TvArt.backdrop(Artwork(posterUri = "p", posterAspectRatio = 5, thumbnailUri = "t")))
        assertEquals(Backdrop.Full("p"), TvArt.backdrop(Artwork(posterUri = "p", posterAspectRatio = 0)))
        assertEquals(Backdrop.Soft("p", CardShape.Poster), TvArt.backdrop(Artwork(posterUri = "p", posterAspectRatio = 5)))
        assertEquals(Backdrop.Soft("s", CardShape.Square), TvArt.backdrop(Artwork(posterUri = "s", posterAspectRatio = 3)))
        assertEquals(Backdrop.Ambient, TvArt.backdrop(Artwork()))
    }

    @Test
    fun `continue watching cards prefer wide art`() {
        assertEquals("t", TvArt.wide(Artwork(posterUri = "p", posterAspectRatio = 5, thumbnailUri = "t")))
        assertEquals("p", TvArt.wide(Artwork(posterUri = "p", posterAspectRatio = 5)))
    }
}
