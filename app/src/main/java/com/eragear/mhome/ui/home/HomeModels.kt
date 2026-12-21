package com.eragear.mhome.ui.home

import com.eragear.mhome.data.apps.LaunchableApp
import com.eragear.mhome.data.buttons.ButtonMapping
import com.eragear.mhome.data.inputs.TvInput
import com.eragear.mhome.data.prefs.SavedOrder
import com.eragear.mhome.data.tv.Backdrop
import com.eragear.mhome.data.tv.CardShape
import com.eragear.mhome.data.tv.ChannelRow
import com.eragear.mhome.data.tv.PreviewChannel
import com.eragear.mhome.data.tv.PreviewProgram
import com.eragear.mhome.data.tv.TvArt
import com.eragear.mhome.data.tv.WatchNextProgram
import com.eragear.mhome.data.youtube.YouTubeWatchRules

/** One focusable thing on the home screen. [key] is stable across refreshes. */
sealed interface HomeItem {
    val key: String

    data class App(val app: LaunchableApp) : HomeItem {
        override val key get() = "app:${app.packageName}"
    }

    /** "Sắp xếp lại" tile at the end of the apps row. */
    data object Reorder : HomeItem {
        override val key get() = "reorder"
    }

    data object AddApp : HomeItem {
        override val key get() = "add"
    }

    /** "Tùy chỉnh danh sách" button under the last row. */
    data object CustomizeRows : HomeItem {
        override val key get() = "customize"
    }

    /** "Gán nút điều khiển" button under the last row. */
    data object ButtonRemap : HomeItem {
        override val key get() = "buttons"
    }

    data class Continue(val program: WatchNextProgram) : HomeItem {
        override val key get() = "wn:${program.id}"
    }

    /** Direct deep-link card (e.g. YouTube Watch History or Subscriptions). */
    data class Shortcut(
        val id: String,
        val title: String,
        val subtitle: String,
        val packageName: String,
        val uri: String,
        val icon: ShortcutIcon,
    ) : HomeItem {
        override val key get() = "sc:$id"
    }

    data class Program(val program: PreviewProgram, val channel: PreviewChannel) : HomeItem {
        override val key get() = "p:${program.id}"
    }

    data object GrantPermission : HomeItem {
        override val key get() = "perm"
    }

    data class ProviderError(val message: String) : HomeItem {
        override val key get() = "err"
    }
}

enum class ShortcutIcon { History, Subscriptions }

enum class RowKind {
    /** The first content row: small cards, and focusing it fills the header with the focused card. */
    Immersive,
    Apps,
    Cards,
    /** The "Tùy chỉnh danh sách" button after the last row. */
    Footer,
}

data class HomeRow(
    /** Stable across refreshes and app restarts: saved row order and hidden rows use it. */
    val key: String,
    val title: String,
    val kind: RowKind,
    /** One shape per row so cards line up; the most common shape among the row's programs. */
    val shape: CardShape,
    val items: List<HomeItem>,
)

/** Text under a card while its row is focused. */
data class Caption(val title: String, val subtitle: String?)

/** One page of the hero carousel and what its button opens. */
data class HeroSlide(val item: HomeItem, val model: HeroModel)

data class HomeContent(
    val listingsGranted: Boolean,
    /** In the user's order (SavedOrder, HomePrefs). */
    val apps: List<LaunchableApp>,
    val continueWatching: List<WatchNextProgram>,
    /** Grouped by app in the same order as [apps]. */
    val channelRows: List<ChannelRow>,
    val inputs: List<TvInput>,
    val tvProviderError: String?,
    /** The user's row order as [HomeRow] keys (HomePrefs); rows not in it keep the default order. */
    val rowOrder: List<String> = emptyList(),
    /** Rows the user hid ([HomeRow] keys). */
    val hiddenRows: Set<String> = emptySet(),
    val buttonMappings: List<ButtonMapping> = emptyList(),
    val buttonServiceEnabled: Boolean = false,
) {
    private val appsByPackage = apps.associateBy { it.packageName }

    fun app(packageName: String): LaunchableApp? = appsByPackage[packageName]

    fun label(packageName: String): String = appsByPackage[packageName]?.label ?: packageName

    private val youtubeShortcuts: List<HomeItem.Shortcut> =
        if (YouTubeWatchRules.PackageName in appsByPackage) {
            listOf(
                HomeItem.Shortcut(
                    id = "yt-history",
                    title = "Lịch sử YouTube",
                    subtitle = "Xem tiếp từ mọi thiết bị",
                    packageName = YouTubeWatchRules.PackageName,
                    uri = YouTubeWatchRules.HistoryUrl,
                    icon = ShortcutIcon.History,
                ),
                HomeItem.Shortcut(
                    id = "yt-subs",
                    title = "Kênh đã đăng ký",
                    subtitle = label(YouTubeWatchRules.PackageName),
                    packageName = YouTubeWatchRules.PackageName,
                    uri = YouTubeWatchRules.SubscriptionsUrl,
                    icon = ShortcutIcon.Subscriptions,
                ),
            )
        } else {
            emptyList()
        }

    private val channelsByKey: Map<String, ChannelRow> = buildMap {
        channelRows.forEach { row ->
            val key = row.channel.rowKey()
            // Two channels of one app with the same name and no id of their own: keep both.
            put(if (key in this) "$key#${row.channel.id}" else key, row)
        }
    }

    /**
     * Rows the user can move or hide, in their order, hidden ones included (the customize panel
     * lists them all). The default order is from docs/design/design-language.md: the first
     * channel row, Continue watching, then the other channel rows in app order.
     */
    val contentRows: List<HomeRow> = run {
        val channels = channelsByKey.map { (key, row) -> channelRow(key, row) }
        val default = buildList {
            channels.firstOrNull()?.let(::add)
            val continueItems = continueWatching.map { HomeItem.Continue(it) } + youtubeShortcuts
            if (continueItems.isNotEmpty()) {
                add(HomeRow(ContinueKey, "Tiếp tục xem", RowKind.Cards, CardShape.Thumb, continueItems))
            }
            addAll(channels.drop(1))
        }
        SavedOrder.arrange(default, rowOrder) { it.key }
    }

    /**
     * Whether the customize panel's arrows can move the row [key] by [delta] places: only visible
     * rows have a place to swap, which is also what `HomeViewModel.moveRow` works with.
     */
    fun canMoveRow(key: String, delta: Int): Boolean {
        if (key in hiddenRows) return false
        val index = contentRows.indexOfFirst { it.key == key }
        if (index < 0) return false
        val others = if (delta < 0) contentRows.take(index) else contentRows.drop(index + 1)
        return others.any { it.key !in hiddenRows }
    }

    /**
     * What the screen shows: the first visible content row (immersive), your apps, the other
     * visible content rows, then the customize button. Empty rows never render.
     */
    val rows: List<HomeRow> = buildList {
        val visible = contentRows.filter { it.key !in hiddenRows }
        visible.firstOrNull()?.let { add(it.copy(kind = RowKind.Immersive)) }
        add(
            HomeRow(
                key = AppsKey,
                title = "Ứng dụng của bạn",
                kind = RowKind.Apps,
                shape = CardShape.Square,
                items = apps.map { HomeItem.App(it) } + HomeItem.Reorder + HomeItem.AddApp,
            ),
        )
        addAll(visible.drop(1))
        if (contentRows.isNotEmpty()) add(HomeRow(FooterKey, "", RowKind.Footer, CardShape.Thumb, listOf(HomeItem.CustomizeRows, HomeItem.ButtonRemap)))
    }

    /**
     * The hero carousel: one program per visible channel row in row order (the first with wide
     * art, else the first), at most [MaxSlides]. Setup problems take the hero over because
     * nothing else can show. With no channel rows at all, Continue watching (which carries the
     * local YouTube capture) features instead of the welcome slide.
     */
    val slides: List<HeroSlide> = when {
        !listingsGranted -> listOf(HeroSlide(HomeItem.GrantPermission, Hero.grantPermission()))
        tvProviderError != null -> listOf(HeroSlide(HomeItem.ProviderError(tvProviderError), Hero.providerError(tvProviderError)))
        else -> rows
            .mapNotNull { channelsByKey[it.key] }
            .mapNotNull { row ->
                val pick = row.programs.firstOrNull { TvArt.backdrop(it.art) is Backdrop.Full } ?: row.programs.firstOrNull()
                pick?.let { HeroSlide(HomeItem.Program(it, row.channel), Hero.program(it, label(it.packageName))) }
            }
            .take(MaxSlides)
            .ifEmpty {
                val continueItems = rows.firstOrNull { it.key == ContinueKey }
                    ?.items?.filterIsInstance<HomeItem.Continue>().orEmpty()
                val pick = continueItems.firstOrNull { TvArt.backdrop(it.program.art) is Backdrop.Full }
                    ?: continueItems.firstOrNull()
                if (pick == null) listOf(HeroSlide(HomeItem.AddApp, Hero.welcome()))
                else listOf(HeroSlide(pick, Hero.watchNext(pick.program, label(pick.program.packageName))))
            }
    }

    /** The row holding [item], or null. */
    fun rowOf(item: HomeItem): HomeRow? = rows.firstOrNull { r -> r.items.any { it.key == item.key } }

    /** Header for a focused card of the immersive row. */
    fun hero(item: HomeItem): HeroModel? = when (item) {
        is HomeItem.Program -> Hero.program(item.program, label(item.program.packageName))
        is HomeItem.Continue -> Hero.watchNext(item.program, label(item.program.packageName))
        is HomeItem.Shortcut -> Hero.shortcut(item, label(item.packageName))
        else -> null
    }

    fun caption(item: HomeItem): Caption? = when (item) {
        is HomeItem.App -> Caption(item.app.label, null)
        is HomeItem.Program -> item.program.let { p ->
            Caption(p.title, (listOf(label(p.packageName)) + Format.meta(null, p.shortDescription, 0)).joinToString(" • "))
        }
        is HomeItem.Shortcut -> Caption(item.title, item.subtitle)
        is HomeItem.Continue -> item.program.let { p ->
            val parts = listOfNotNull(
                label(p.packageName),
                p.episodeTitle?.takeIf { it.isNotBlank() },
                Format.remaining(p.positionMs, p.durationMs),
            )
            Caption(p.title, parts.joinToString(" • "))
        }
        else -> null
    }

    private fun channelRow(key: String, row: ChannelRow): HomeRow {
        val app = label(row.channel.packageName)
        val name = row.channel.displayName
        return HomeRow(
            key = key,
            title = if (name.contains(app, ignoreCase = true)) name else "$name · $app",
            kind = RowKind.Cards,
            shape = row.programs.groupingBy { TvArt.card(it.art).second }.eachCount().maxByOrNull { it.value }?.key
                ?: CardShape.Thumb,
            items = row.programs.map { HomeItem.Program(it, row.channel) },
        )
    }

    companion object {
        const val AppsKey = "apps"
        const val ContinueKey = "continue"
        const val FooterKey = "footer"
        private const val MaxSlides = 5
    }
}

/**
 * A channel row's key. Prefers the app's own channel id and falls back to the channel name, not
 * TvProvider's row id: apps that clear and re-create their channels get new row ids, and the
 * user's row order and hidden rows should survive that.
 */
fun PreviewChannel.rowKey(): String =
    "ch:$packageName/" + (internalProviderId?.takeIf { it.isNotBlank() }?.let { "id:$it" } ?: "name:$displayName")

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Ready(val content: HomeContent) : HomeUiState
}
