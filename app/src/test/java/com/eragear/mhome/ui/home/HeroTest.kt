package com.eragear.mhome.ui.home

import com.eragear.mhome.data.tv.Artwork
import com.eragear.mhome.data.tv.Backdrop
import com.eragear.mhome.data.tv.CardShape
import com.eragear.mhome.data.tv.PreviewProgram
import com.eragear.mhome.data.tv.WatchNextProgram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeroTest {

    @Test
    fun `durations read like a player clock`() {
        assertEquals("18:42", Format.duration(18 * 60_000L + 42_000))
        assertEquals("1:02:00", Format.duration(62 * 60_000L))
        assertEquals("0:05", Format.duration(5_000))
    }

    @Test
    fun `remaining time rounds to minutes and switches to hours`() {
        assertEquals("Còn 25 phút", Format.remaining(19 * 60_000L, 44 * 60_000L))
        assertEquals("Còn 1 giờ 6 phút", Format.remaining(52 * 60_000L, 118 * 60_000L))
        assertEquals("Còn 2 giờ", Format.remaining(0, 120 * 60_000L))
        assertEquals("Còn 1 phút", Format.remaining(100, 100))
        assertNull(Format.remaining(10, 0))
    }

    @Test
    fun `meta is the type badge, short description parts and duration, without duplicates`() {
        assertEquals(
            listOf("Phim bộ", "Tập 12/24", "2026", "FHD"),
            Format.meta(1, "Tập 12/24 • 2026 • FHD • 2026", 0),
        )
        assertEquals(listOf("Video", "Kênh A", "11:05"), Format.meta(4, "Kênh A", 11 * 60_000L + 5_000))
    }

    @Test
    fun `a sentence in short description becomes the description, not chips`() {
        val sentence = "Một nghệ nhân làm đèn hoa đăng ở phố cổ nhặt được bức thư từ ba mươi năm trước."
        assertEquals(listOf("Phim lẻ"), Format.meta(0, sentence, 0))
        assertEquals(sentence, Format.description(null, sentence))
        assertEquals("long", Format.description("long", sentence))
        assertNull(Format.description(null, "2026 • FHD"))
    }

    @Test
    fun `program hero names the app and blurs poster art`() {
        val program = PreviewProgram(
            id = 7, packageName = "app.films", channelId = 1, title = "Người Giữ Hải Đăng", type = 0,
            shortDescription = "2025 • FHD", art = Artwork(posterUri = "poster", posterAspectRatio = 5),
        )

        val hero = Hero.program(program, appLabel = "Films")

        assertEquals("p:7", hero.key)
        assertEquals("Films", hero.provider)
        assertEquals(listOf("Phim lẻ", "2025", "FHD"), hero.meta)
        assertEquals("Xem trên Films", hero.cta)
        assertEquals(Backdrop.Soft("poster", CardShape.Poster), hero.backdrop)
    }

    @Test
    fun `with nothing published the hero explains where content comes from`() {
        val hero = Hero.welcome()

        assertEquals("MHome", hero.provider)
        assertEquals("Thêm ứng dụng", hero.cta)
        assertEquals(Backdrop.Ambient, hero.backdrop)
    }

    @Test
    fun `a continue watching card heads the header with its episode and time left`() {
        val p = WatchNextProgram(
            id = 4,
            packageName = "films",
            title = "Dược Sư Tự Sự",
            episodeTitle = "Tập 11",
            positionMs = 19 * 60_000L,
            durationMs = 44 * 60_000L,
            art = Artwork(posterUri = "https://x/p.jpg", posterAspectRatio = 5),
        )
        val model = Hero.watchNext(p, "FilmZone")
        assertEquals("wn:4", model.key)
        assertEquals(listOf("Tập 11", "Còn 25 phút"), model.meta)
        assertEquals("Xem tiếp trên FilmZone", model.cta)
        assertEquals(Backdrop.Soft("https://x/p.jpg", CardShape.Poster), model.backdrop)
    }
}
