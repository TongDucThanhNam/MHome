package com.eragear.mhome.ui.home

import com.eragear.mhome.data.tv.ChannelRow
import com.eragear.mhome.data.tv.PreviewChannel
import com.eragear.mhome.data.tv.PreviewProgram
import com.eragear.mhome.data.tv.WatchNextProgram
import org.junit.Assert.assertEquals
import org.junit.Test

/** Row order, hidden rows and row keys (HomeContent.rows; docs/design/design-language.md, "Rows"). */
class HomeRowsTest {

    private fun channel(id: Long, pkg: String, name: String, internalId: String? = null) =
        ChannelRow(
            PreviewChannel(id, pkg, name, browsable = false, appLinkUri = null, internalProviderId = internalId),
            listOf(PreviewProgram(id * 100, pkg, id, "Program $id")),
        )

    private val shows = channel(7, "shows", "Chương trình nổi bật")
    private val picks = channel(3, "tube", "Đề xuất cho bạn")
    private val music = channel(5, "tube", "Âm nhạc")
    private val watching = listOf(WatchNextProgram(1, "shows", "Đang xem"))

    private fun content(
        order: List<String> = emptyList(),
        hidden: Set<String> = emptySet(),
        channelRows: List<ChannelRow> = listOf(picks, music, shows),
        continueWatching: List<WatchNextProgram> = watching,
    ) = HomeContent(
        listingsGranted = true,
        apps = emptyList(),
        continueWatching = continueWatching,
        channelRows = channelRows,
        inputs = emptyList(),
        tvProviderError = null,
        rowOrder = order,
        hiddenRows = hidden,
    )

    private val HomeContent.keys get() = rows.map { it.key }

    @Test
    fun `default order is first channel, apps, continue watching, other channels, then the footer`() {
        assertEquals(
            listOf("ch:tube/name:Đề xuất cho bạn", "apps", "continue", "ch:tube/name:Âm nhạc", "ch:shows/name:Chương trình nổi bật", "footer"),
            content().keys,
        )
        assertEquals(RowKind.Immersive, content().rows.first().kind)
    }

    @Test
    fun `a saved order moves a row to the top, where it becomes the immersive row`() {
        val shows = "ch:shows/name:Chương trình nổi bật"
        val c = content(order = listOf(shows, "ch:tube/name:Đề xuất cho bạn", "continue", "ch:tube/name:Âm nhạc"))
        assertEquals(listOf(shows, "apps", "ch:tube/name:Đề xuất cho bạn", "continue", "ch:tube/name:Âm nhạc", "footer"), c.keys)
        assertEquals(RowKind.Immersive, c.rows.first().kind)
        assertEquals(RowKind.Cards, c.rows[2].kind)
        // The hero carousel follows the row order too.
        assertEquals("p:700", c.slides.first().item.key)
    }

    @Test
    fun `hidden rows leave the screen and the carousel but stay in the customize list`() {
        val music = "ch:tube/name:Âm nhạc"
        val c = content(hidden = setOf(music))
        assertEquals(listOf("ch:tube/name:Đề xuất cho bạn", "apps", "continue", "ch:shows/name:Chương trình nổi bật", "footer"), c.keys)
        assertEquals(listOf("p:300", "p:700"), c.slides.map { it.item.key })
        assertEquals(4, c.contentRows.size)
    }

    @Test
    fun `with no channel rows the hero features continue watching instead of the welcome slide`() {
        val c = content(channelRows = emptyList())
        assertEquals(listOf("continue", "apps", "footer"), c.keys)
        assertEquals(listOf("wn:1"), c.slides.map { it.item.key })
    }

    @Test
    fun `with nothing to watch and no channels the hero falls back to the welcome slide`() {
        val c = content(channelRows = emptyList(), continueWatching = emptyList())
        assertEquals(listOf("apps"), c.keys)
        assertEquals(listOf("add"), c.slides.map { it.item.key })
    }

    @Test
    fun `hiding the first row promotes the next visible one`() {
        val c = content(hidden = setOf("ch:tube/name:Đề xuất cho bạn"))
        assertEquals(listOf("continue", "apps", "ch:tube/name:Âm nhạc", "ch:shows/name:Chương trình nổi bật", "footer"), c.keys)
        assertEquals(RowKind.Immersive, c.rows.first().kind)
    }

    @Test
    fun `with every content row hidden only the apps and the way back remain`() {
        val all = content().contentRows.map { it.key }.toSet()
        assertEquals(listOf("apps", "footer"), content(hidden = all).keys)
    }

    @Test
    fun `the customize panel only offers moves that swap two visible rows`() {
        val picks = "ch:tube/name:Đề xuất cho bạn"
        val shows = "ch:shows/name:Chương trình nổi bật"
        val c = content()
        assertEquals(false to true, c.canMoveRow(picks, -1) to c.canMoveRow(picks, 1))
        assertEquals(true to true, c.canMoveRow("continue", -1) to c.canMoveRow("continue", 1))
        assertEquals(true to false, c.canMoveRow(shows, -1) to c.canMoveRow(shows, 1))
    }

    @Test
    fun `a hidden row cannot move, nor can a row towards hidden neighbours only`() {
        val picks = "ch:tube/name:Đề xuất cho bạn"
        val music = "ch:tube/name:Âm nhạc"
        val shows = "ch:shows/name:Chương trình nổi bật"
        val firstHidden = content(hidden = setOf(picks))
        assertEquals(false to false, firstHidden.canMoveRow(picks, -1) to firstHidden.canMoveRow(picks, 1))
        assertEquals(false to true, firstHidden.canMoveRow("continue", -1) to firstHidden.canMoveRow("continue", 1))
        val oneLeft = content(hidden = setOf(picks, music, shows))
        assertEquals(false to false, oneLeft.canMoveRow("continue", -1) to oneLeft.canMoveRow("continue", 1))
        assertEquals(false, oneLeft.canMoveRow("nope", 1))
    }

    @Test
    fun `row keys prefer the app's own channel id and keep same-named channels apart`() {
        assertEquals("ch:tube/id:music-1", channel(9, "tube", "Âm nhạc", internalId = "music-1").channel.rowKey())
        assertEquals("ch:tube/name:Âm nhạc", channel(9, "tube", "Âm nhạc", internalId = " ").channel.rowKey())
        val twin = channel(11, "tube", "Âm nhạc")
        val c = content().copy(channelRows = listOf(picks, music, twin))
        assertEquals(listOf("ch:tube/name:Âm nhạc", "ch:tube/name:Âm nhạc#11"), c.contentRows.map { it.key }.filter { "Âm" in it })
    }
}
