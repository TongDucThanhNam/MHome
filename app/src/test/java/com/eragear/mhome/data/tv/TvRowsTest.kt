package com.eragear.mhome.data.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TvRowsTest {

    @Test
    fun `channel rows keep visible cards by weight and drop empty or foreign rows`() {
        val snapshot = TvSnapshot(
            channels = listOf(channel(1, "app.b"), channel(2, "app.a"), channel(3, "app.c")),
            programs = listOf(
                program(10, "app.b", channelId = 1, weight = 1, title = "low"),
                program(11, "app.b", channelId = 1, weight = 9, title = "high"),
                program(12, "app.b", channelId = 1, weight = 5, title = "hidden", browsable = false),
                program(13, "app.a", channelId = 2, weight = 1, title = "a"),
                // Claims channel 3 but belongs to another app: ignored, so channel 3 is empty.
                program(14, "app.x", channelId = 3, weight = 1, title = "foreign"),
            ),
            watchNext = emptyList(),
        )

        val rows = TvRows.channelRows(snapshot)

        assertEquals(listOf("app.a", "app.b"), rows.map { it.channel.packageName })
        assertEquals(listOf("high", "low"), rows[1].programs.map { it.title })
    }

    @Test
    fun `rows from apps that are no longer launchable are dropped`() {
        val snapshot = TvSnapshot(
            channels = listOf(channel(1, "app.kept"), channel(2, "app.gone")),
            programs = listOf(
                program(10, "app.kept", channelId = 1, weight = 1, title = "kept"),
                program(11, "app.gone", channelId = 2, weight = 1, title = "gone"),
            ),
            watchNext = listOf(watchNext(1, engagedAt = 1, pkg = "app.kept"), watchNext(2, engagedAt = 2, pkg = "app.gone")),
        )

        assertEquals(listOf("app.kept"), TvRows.channelRows(snapshot, launchable = setOf("app.kept")).map { it.channel.packageName })
        assertEquals(listOf(1L), TvRows.continueWatching(snapshot, launchable = setOf("app.kept")).map { it.id })
    }

    @Test
    fun `continue watching is most recent first and hides removed items`() {
        val snapshot = TvSnapshot(
            channels = emptyList(),
            programs = emptyList(),
            watchNext = listOf(
                watchNext(1, engagedAt = 10, title = "older"),
                watchNext(2, engagedAt = 30, title = "newest"),
                watchNext(3, engagedAt = 50, title = "removed", browsable = false),
            ),
        )

        assertEquals(listOf("newest", "older"), TvRows.continueWatching(snapshot).map { it.title })
    }

    @Test
    fun `progress is null without duration and clamped otherwise`() {
        assertNull(TvRows.progress(watchNext(1, engagedAt = 0, durationMs = 0)))
        assertEquals(0.25f, TvRows.progress(watchNext(1, engagedAt = 0, positionMs = 25, durationMs = 100)))
        assertEquals(1f, TvRows.progress(watchNext(1, engagedAt = 0, positionMs = 150, durationMs = 100)))
    }

    private fun channel(id: Long, pkg: String) =
        PreviewChannel(id, pkg, "Row $id", browsable = false, appLinkUri = null)

    private fun program(id: Long, pkg: String, channelId: Long, weight: Int, title: String, browsable: Boolean = true) =
        PreviewProgram(id = id, packageName = pkg, channelId = channelId, title = title, weight = weight, browsable = browsable)

    private fun watchNext(
        id: Long,
        engagedAt: Long,
        title: String = "t$id",
        browsable: Boolean = true,
        positionMs: Long = 0,
        durationMs: Long = 0,
        pkg: String = "app",
    ) = WatchNextProgram(
        id = id,
        packageName = pkg,
        title = title,
        lastEngagementUtcMs = engagedAt,
        positionMs = positionMs,
        durationMs = durationMs,
        browsable = browsable,
    )
}
