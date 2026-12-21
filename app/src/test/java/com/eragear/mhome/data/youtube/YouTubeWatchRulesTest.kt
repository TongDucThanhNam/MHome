package com.eragear.mhome.data.youtube

import com.eragear.mhome.data.tv.WatchNextProgram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeWatchRulesTest {

    @Test
    fun `effectivePositionMs extrapolates only while playing and clamps to duration`() {
        assertEquals(
            185_000L,
            YouTubeWatchRules.effectivePositionMs(
                positionMs = 180_000L,
                speed = 1.0f,
                updatedElapsedMs = 10_000L,
                nowElapsedMs = 15_000L,
                isPlaying = true,
                durationMs = 600_000L,
            ),
        )
        assertEquals(
            180_000L,
            YouTubeWatchRules.effectivePositionMs(
                positionMs = 180_000L,
                speed = 1.0f,
                updatedElapsedMs = 10_000L,
                nowElapsedMs = 15_000L,
                isPlaying = false,
                durationMs = 600_000L,
            ),
        )
        assertEquals(
            600_000L,
            YouTubeWatchRules.effectivePositionMs(
                positionMs = 595_000L,
                speed = 1.0f,
                updatedElapsedMs = 10_000L,
                nowElapsedMs = 30_000L,
                isPlaying = true,
                durationMs = 600_000L,
            ),
        )
    }

    @Test
    fun `recordPlayback ignores shorts and accidental opens`() {
        val afterShort = YouTubeWatchRules.recordPlayback(
            existing = emptyList(),
            title = "Short clip",
            channel = "Chan",
            durationMs = 55_000L,
            positionMs = 25_000L,
            nowUtcMs = 1_000L,
        )
        assertTrue(afterShort.isEmpty())

        val afterPeek = YouTubeWatchRules.recordPlayback(
            existing = emptyList(),
            title = "Long video",
            channel = "Chan",
            durationMs = 1_200_000L,
            positionMs = 5_000L,
            nowUtcMs = 2_000L,
        )
        assertTrue(afterPeek.isEmpty())
    }

    @Test
    fun `recordPlayback updates position, preserves resolved videoId, and drops when finished`() {
        val first = YouTubeWatchRules.recordPlayback(
            existing = emptyList(),
            title = "KHỐI NGHỈ HÈ",
            channel = "TOP 1 Khám Phá",
            durationMs = 1_120_000L,
            positionMs = 180_000L,
            nowUtcMs = 10_000L,
            localThumbPath = "/cache/a.jpg",
        )
        assertEquals(1, first.size)

        val resolved = YouTubeWatchRules.applyResolved(
            first,
            first[0].key,
            YouTubeSearchCandidate("W5U4iBu5UOo", "KHỐI NGHỈ HÈ", "TOP 1 Khám Phá", 1_120_000L, "https://i.ytimg.com/vi/W5U4iBu5UOo/hq720.jpg"),
        )
        val updated = YouTubeWatchRules.recordPlayback(
            existing = resolved,
            title = "KHỐI NGHỈ HÈ",
            channel = "TOP 1 Khám Phá",
            durationMs = 1_120_000L,
            positionMs = 420_000L,
            nowUtcMs = 20_000L,
        )
        assertEquals(1, updated.size)
        assertEquals(420_000L, updated[0].positionMs)
        assertEquals("W5U4iBu5UOo", updated[0].videoId)
        assertEquals("https://i.ytimg.com/vi/W5U4iBu5UOo/hq720.jpg", updated[0].thumbnailUrl)

        val finished = YouTubeWatchRules.recordPlayback(
            existing = updated,
            title = "KHỐI NGHỈ HÈ",
            channel = "TOP 1 Khám Phá",
            durationMs = 1_120_000L,
            positionMs = 1_050_000L,
            nowUtcMs = 30_000L,
        )
        assertTrue(finished.isEmpty())
    }

    @Test
    fun `watchUrl includes resume timestamp with context backoff and toWatchNextPrograms uses negative ids`() {
        assertEquals("https://www.youtube.com/watch?v=W5U4iBu5UOo&t=177s", YouTubeWatchRules.watchUrl("W5U4iBu5UOo", 180_000L))
        assertEquals("https://www.youtube.com/watch?v=W5U4iBu5UOo", YouTubeWatchRules.watchUrl("W5U4iBu5UOo", 4_000L))

        val entry = YouTubeHistoryEntry(
            key = "k1",
            title = "Video A",
            channel = "Chan A",
            durationMs = 600_000L,
            positionMs = 180_000L,
            lastEngagementUtcMs = 5_000L,
            videoId = "W5U4iBu5UOo",
            thumbnailUrl = "https://i.ytimg.com/vi/W5U4iBu5UOo/hq720.jpg",
        )
        val wn = YouTubeWatchRules.toWatchNextPrograms(listOf(entry)).single()
        assertTrue(wn.id < 0L)
        assertEquals(YouTubeWatchRules.PackageName, wn.packageName)
        assertEquals("Chan A", wn.episodeTitle)
        assertEquals("https://www.youtube.com/watch?v=W5U4iBu5UOo&t=177s", wn.intentUri)
        assertEquals("https://i.ytimg.com/vi/W5U4iBu5UOo/hq720.jpg", wn.art.posterUri)
    }

    @Test
    fun `mergeWatchNext sorts newest first and prefers native YouTube rows if present`() {
        val film = WatchNextProgram(id = 1, packageName = "films", title = "Movie", lastEngagementUtcMs = 200L)
        val nativeYt = WatchNextProgram(id = 2, packageName = YouTubeWatchRules.PackageName, title = "Same Title", lastEngagementUtcMs = 100L)
        val localDup = WatchNextProgram(id = -10, packageName = YouTubeWatchRules.PackageName, title = "same title!", lastEngagementUtcMs = 300L)
        val localNew = WatchNextProgram(id = -11, packageName = YouTubeWatchRules.PackageName, title = "Other Video", lastEngagementUtcMs = 400L)

        val merged = YouTubeWatchRules.mergeWatchNext(listOf(film, nativeYt), listOf(localDup, localNew))
        assertEquals(listOf(-11L, 1L, 2L), merged.map { it.id })
    }
}