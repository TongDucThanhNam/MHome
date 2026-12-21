package com.eragear.mhome.data.youtube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeSearchParserTest {

    private val sampleHtml = """
        <script>var ytInitialData = {"contents":{"videoRenderer":{"videoId":"wrong123456","thumbnail":{"thumbnails":[{"url":"https://i.ytimg.com/vi/wrong123456/hq720.jpg","width":720,"height":404}]},"title":{"runs":[{"text":"KHỐI NGHỈ HÈ Việt Nam bản remix"}]},"longBylineText":{"runs":[{"text":"Kênh Khác"}]},"lengthText":{"simpleText":"3:12"}},"other":{"videoRenderer":{"videoId":"W5U4iBu5UOo","thumbnail":{"thumbnails":[{"url":"https://i.ytimg.com/vi/W5U4iBu5UOo/hq720.jpg?sqp=abc\u0026rs=xyz","width":720,"height":404}]},"title":{"runs":[{"text":"KHỐI NGHỈ HÈ Việt Nam \u201cXuất Trận\u201d – Lực Lượng Tinh Nhuệ [Top 1 Khám Phá]"}]},"longBylineText":{"runs":[{"text":"TOP 1 Khám Phá"}]},"lengthText":{"simpleText":"18:40"}}}};</script>
    """.trimIndent()

    @Test
    fun `extractCandidates unescapes json strings and parses durations`() {
        val candidates = YouTubeSearchParser.extractCandidates(sampleHtml)
        assertEquals(2, candidates.size)
        val second = candidates[1]
        assertEquals("W5U4iBu5UOo", second.videoId)
        assertEquals("TOP 1 Khám Phá", second.channel)
        assertEquals(1_120_000L, second.durationMs)
        assertEquals("https://i.ytimg.com/vi/W5U4iBu5UOo/hq720.jpg?sqp=abc&rs=xyz", second.thumbnailUrl)
        assertEquals(3_872_000L, YouTubeSearchParser.parseDurationMs("1:04:32"))
    }

    @Test
    fun `resolve prefers matching title, channel and duration over first result`() {
        val match = YouTubeSearchParser.resolve(
            html = sampleHtml,
            targetTitle = "KHỐI NGHỈ HÈ Việt Nam “Xuất Trận” – Lực Lượng Tinh Nhuệ [Top 1 Khám Phá]",
            targetChannel = "TOP 1 Khám Phá",
            targetDurationMs = 1_119_861L,
        )
        assertNotNull(match)
        assertEquals("W5U4iBu5UOo", match!!.videoId)
    }

    @Test
    fun `resolve returns null when nothing matches confidently`() {
        val match = YouTubeSearchParser.resolve(
            html = sampleHtml,
            targetTitle = "Completely Unrelated Documentary",
            targetChannel = "Someone Else",
            targetDurationMs = 3_600_000L,
        )
        assertNull(match)
    }
}