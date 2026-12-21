package com.eragear.mhome.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.eragear.mhome.data.tv.TvArt
import com.eragear.mhome.data.tv.TvRows
import com.eragear.mhome.ui.image.HomeImages
import com.eragear.mhome.ui.theme.HomeColors
import com.eragear.mhome.ui.theme.HomeMotion

/** What the rows need to know about focus and the reorder flows, decided by HomeScreen. */
data class RowsFocus(
    /** Index of the row holding focus, or -1 while the header or nav has it. */
    val row: Int,
    /** The focused row shows captions and more room (every row but the immersive one). */
    val expanded: Boolean,
    /** Package being moved in the apps row. */
    val moving: String?,
    val picking: Boolean,
    /** The nav has focus and the hero is folded: the first row tucks the apps row under it. */
    val compact: Boolean = false,
    /** Key of the row being moved up or down; the others dim. */
    val movingRow: String? = null,
)

/** Space under row [index], per header state (docs/design/design-language.md, "Layout"). */
private fun rowBottom(index: Int, kind: RowKind, focus: RowsFocus) = when {
    focus.compact && index == 0 -> HomeLayout.RowBottomCompact
    focus.row == index && focus.expanded -> HomeLayout.RowBottomFocused
    focus.row >= 1 && index == focus.row - 1 -> HomeLayout.rowBottomAboveFocus(kind)
    else -> HomeLayout.RowBottom
}

/** Height of row [index] once its animations settle. It mirrors [HomeRowView]'s layout. */
private fun rowHeight(row: HomeRow, index: Int, focus: RowsFocus): Dp {
    if (row.kind == RowKind.Footer) return HomeLayout.FooterHeight
    val expanded = focus.expanded && focus.row == index
    val gap = if (expanded) HomeLayout.TitleToCardsFocused else HomeLayout.TitleToCards
    val body = when (row.kind) {
        RowKind.Apps -> HomeLayout.AppIcon + if (expanded) HomeLayout.AppLabel else 0.dp
        else -> HomeLayout.cardSize(row.kind, row.shape).height + if (expanded) HomeLayout.Caption else 0.dp
    }
    return HomeLayout.RowTitleBand + gap + body + rowBottom(index, row.kind, focus)
}

/**
 * Where row [index] starts inside the rows column once animations settle. HomeScreen places the
 * column from this instead of measuring, so the slide has one fixed target and nothing feeds
 * layout positions back into composition while it runs.
 */
fun rowTop(rows: List<HomeRow>, index: Int, focus: RowsFocus): Dp {
    var top = 0.dp
    for (i in 0 until index.coerceAtMost(rows.size)) top += rowHeight(rows[i], i, focus)
    return top
}

/**
 * All rows placed inside a plain [Box] with each row positioned solely via GPU `translationY`.
 * Because no row changes its layout height during focus transitions, Up/Down scrolling performs
 * zero measure/layout passes per frame, and rows fully outside the 540 dp viewport skip drawing.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeRowsColumn(
    content: HomeContent,
    focus: RowsFocus,
    anchorTop: Dp,
    anchorIndex: Int,
    rowState: (String) -> LazyListState,
    requester: (String) -> FocusRequester,
    onFocused: (HomeItem) -> Unit,
    onClick: (HomeItem) -> Unit,
    onLongClick: (HomeItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val pinned = remember(density) { PinToStart(with(density) { HomeLayout.Margin.toPx() }) }
    val rows = content.rows
    val baseTopDp = anchorTop - rowTop(rows, anchorIndex, focus)
    val viewportHeightPx = with(density) { 540.dp.toPx() }
    val cullMarginPx = with(density) { 180.dp.toPx() }
    val rowSpec = remember { tween<Float>(HomeMotion.RowsMs, easing = HomeMotion.Ease) }

    Box(modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalBringIntoViewSpec provides pinned) {
            rows.forEachIndexed { index, row ->
                // Keyed so a moving row keeps its node, scroll position and focus.
                key(row.key) {
                    val targetYPx = with(density) { (baseTopDp + rowTop(rows, index, focus)).toPx() }
                    val y = animateFloatAsState(targetYPx, rowSpec, label = "rowY")
                    val maxRowHeightPx = with(density) {
                        if (row.kind == RowKind.Footer) {
                            HomeLayout.FooterHeight.toPx()
                        } else {
                            val body = if (row.kind == RowKind.Apps) HomeLayout.AppIcon else HomeLayout.cardSize(row.kind, row.shape).height
                            val cap = if (row.kind == RowKind.Apps) HomeLayout.AppLabel else HomeLayout.Caption
                            (HomeLayout.RowTitleBand + HomeLayout.TitleToCardsFocused + body + cap).toPx()
                        }
                    }
                    val rowModifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationY = y.value }
                        .drawWithContent {
                            val top = y.value
                            if (top + maxRowHeightPx >= -cullMarginPx && top <= viewportHeightPx + cullMarginPx) {
                                drawContent()
                            }
                        }
                    if (row.kind == RowKind.Footer) {
                        FooterRow(row, requester, onFocused, onClick, rowModifier)
                    } else {
                        HomeRowView(
                            row = row,
                            content = content,
                            hasFocus = focus.row == index,
                            expanded = focus.expanded && focus.row == index,
                            moving = focus.moving,
                            picking = focus.picking,
                            movingThis = focus.movingRow == row.key,
                            dimmed = focus.movingRow != null && focus.movingRow != row.key,
                            state = rowState(row.key),
                            requester = requester,
                            onFocused = onFocused,
                            onClick = onClick,
                            onLongClick = onLongClick,
                            modifier = rowModifier,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeRowView(
    row: HomeRow,
    content: HomeContent,
    hasFocus: Boolean,
    expanded: Boolean,
    moving: String?,
    picking: Boolean,
    movingThis: Boolean,
    dimmed: Boolean,
    state: LazyListState,
    requester: (String) -> FocusRequester,
    onFocused: (HomeItem) -> Unit,
    onClick: (HomeItem) -> Unit,
    onLongClick: (HomeItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val extraGapPx = remember(density) {
        with(density) { (HomeLayout.TitleToCardsFocused - HomeLayout.TitleToCards).toPx() }
    }
    val dim = animateFloatAsState(if (dimmed) 0.35f else 1f, tween(HomeMotion.FocusMs), label = "dim")
    // Captions and extra title gap both animate purely on GPU (alpha + translationY) with fixed
    // layout height so the row and its LazyRow never re-measure during focus transitions.
    val reveal = animateFloatAsState(if (expanded) 1f else 0f, tween(HomeMotion.RowsMs, easing = HomeMotion.Ease), label = "reveal")
    val bodyHeight = if (row.kind == RowKind.Apps) HomeLayout.AppIcon else HomeLayout.cardSize(row.kind, row.shape).height
    val revealHeight = if (row.kind == RowKind.Apps) HomeLayout.AppLabel else HomeLayout.Caption
    val title = when {
        movingThis -> "${row.title}  ·  Nhấn ▲ ▼ để đổi chỗ, OK để xong"
        row.kind != RowKind.Apps -> row.title
        moving != null -> "Ứng dụng của bạn  ·  Nhấn ◀ ▶ để đổi chỗ, OK để xong"
        picking -> "Ứng dụng của bạn  ·  Chọn ứng dụng muốn di chuyển"
        else -> row.title
    }
    Column(
        modifier.graphicsLayer {
            alpha = dim.value
            compositingStrategy = if (dim.value < 0.999f) CompositingStrategy.ModulateAlpha else CompositingStrategy.Auto
        },
    ) {
        RowTitle(title, hasFocus)
        Spacer(Modifier.height(HomeLayout.TitleToCards))
        Box(
            Modifier
                .fillMaxWidth()
                .height(bodyHeight + revealHeight)
                .graphicsLayer { translationY = extraGapPx * reveal.value },
        ) {
            LazyRow(
                state = state,
                contentPadding = PaddingValues(horizontal = HomeLayout.Margin),
                horizontalArrangement = Arrangement.spacedBy(if (row.kind == RowKind.Apps) HomeLayout.AppGap else HomeLayout.CardGap),
                verticalAlignment = Alignment.Top,
            ) {
                itemsIndexed(row.items, key = { _, item -> item.key }) { i, item ->
                    val first = i == 0
                    val last = i == row.items.lastIndex
                    val focusModifier = remember(item.key, first, last) {
                        Modifier
                            .focusProperties {
                                if (first) left = FocusRequester.Cancel
                                if (last) right = FocusRequester.Cancel
                            }
                            .focusRequester(requester(item.key))
                    }
                    if (row.kind == RowKind.Apps) {
                        AppsRowItem(item, { reveal.value }, moving, focusModifier, onFocused, onClick, onLongClick)
                    } else {
                        CardItem(item, row, { reveal.value }, content.caption(item), focusModifier, onFocused, onClick, onLongClick)
                    }
                }
            }
        }
    }
}
/** The title color is read at draw time ([BasicText]'s color producer), so its fade never recomposes. */
@Composable
private fun RowTitle(title: String, focused: Boolean) {
    val color = animateColorAsState(
        if (focused) HomeColors.TextPrimary else HomeColors.TextTertiary,
        tween(HomeMotion.FocusMs),
        label = "rowTitle",
    )
    Box(Modifier.height(HomeLayout.RowTitleBand).padding(start = HomeLayout.Margin), contentAlignment = Alignment.CenterStart) {
        BasicText(
            title,
            style = LocalTextStyle.current.merge(TextStyle(fontSize = 18.sp)),
            color = { color.value },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "Tùy chỉnh danh sách": the way back to hidden rows, like the old Android TV "Customize channels". */
@Composable
private fun FooterRow(
    row: HomeRow,
    requester: (String) -> FocusRequester,
    onFocused: (HomeItem) -> Unit,
    onClick: (HomeItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (row.items.isEmpty()) return
    Row(
        modifier.height(HomeLayout.FooterHeight).padding(start = HomeLayout.Margin, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        row.items.forEachIndexed { index, item ->
            val label = when (item) {
                HomeItem.CustomizeRows -> "Tùy chỉnh danh sách"
                HomeItem.ButtonRemap -> "Gán nút điều khiển"
                else -> return@forEachIndexed
            }
            PillButton(
                text = label,
                onClick = { onClick(item) },
                modifier = Modifier
                    .focusProperties {
                        if (index == 0) left = FocusRequester.Cancel
                        if (index == row.items.lastIndex) right = FocusRequester.Cancel
                    }
                    .focusRequester(requester(item.key))
                    .onFocusChanged { if (it.isFocused) onFocused(item) },
                height = 40.dp,
                fontSize = 15f,
                startPadding = 20.dp,
            )
        }
    }
}

@Composable
private fun CardItem(
    item: HomeItem,
    row: HomeRow,
    reveal: () -> Float,
    caption: Caption?,
    focusModifier: Modifier,
    onFocused: (HomeItem) -> Unit,
    onClick: (HomeItem) -> Unit,
    onLongClick: (HomeItem) -> Unit,
) {
    val size = HomeLayout.cardSize(row.kind, row.shape)
    val radius = if (row.kind == RowKind.Immersive) HomeLayout.SmallCardRadius else HomeLayout.CardRadius
    Column(Modifier.width(size.width)) {
        FocusCard(
            onClick = { onClick(item) },
            modifier = focusModifier.size(size),
            shape = RoundedCornerShape(radius),
            cornerRadius = radius,
            onLongClick = { onLongClick(item) },
            onFocusChange = { if (it) onFocused(item) },
        ) {
            when (item) {
                is HomeItem.Program -> ProgramArt(item, size)
                is HomeItem.Continue -> ContinueArt(item, size)
                is HomeItem.Shortcut -> ShortcutArt(item)
                else -> Unit
            }
        }
        if (caption != null) {
            // ColorProducer fades text directly into the framebuffer without allocating a GPU FBO per card.
            val titleStyle = LocalTextStyle.current.merge(CaptionStyle)
            Column(
                Modifier
                    .height(HomeLayout.Caption)
                    .padding(top = 10.dp)
                    .drawWithContent { if (reveal() > 0.005f) drawContent() },
            ) {
                BasicText(
                    caption.title,
                    style = titleStyle,
                    color = { HomeColors.TextPrimary.copy(alpha = reveal()) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                caption.subtitle?.let {
                    BasicText(
                        it,
                        style = titleStyle,
                        color = { HomeColors.TextSecondary.copy(alpha = reveal()) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Round app icons, then the "Sắp xếp lại" and "Thêm ứng dụng" buttons. Names show while the row is focused. */
@Composable
private fun LazyItemScope.AppsRowItem(
    item: HomeItem,
    reveal: () -> Float,
    moving: String?,
    focusModifier: Modifier,
    onFocused: (HomeItem) -> Unit,
    onClick: (HomeItem) -> Unit,
    onLongClick: (HomeItem) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val isMoving = item is HomeItem.App && item.app.packageName == moving
    val dim = animateFloatAsState(if (moving != null && !isMoving) 0.4f else 1f, tween(HomeMotion.FocusMs), label = "dim")
    val onFocusChange = { f: Boolean ->
        focused = f
        if (f) onFocused(item)
    }
    // The app being moved gets room on both sides for its arrows, so they never cover a neighbor.
    val room = animateDpAsState(if (isMoving) 26.dp else 0.dp, tween(HomeMotion.FocusMs), label = "room")
    Column(
        Modifier
            .animateItem()
            .animatedWidth { HomeLayout.AppIcon + room.value * 2 }
            .graphicsLayer { alpha = dim.value },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (item) {
                is HomeItem.App -> FocusCard(
                    onClick = { onClick(item) },
                    modifier = focusModifier.size(HomeLayout.AppIcon),
                    shape = CircleShape,
                    focusedScale = 1.1f,
                    container = HomeColors.IconBackdrop,
                    onLongClick = { onLongClick(item) },
                    onFocusChange = onFocusChange,
                ) { AppIcon(item.app, Modifier.fillMaxSize()) }
                HomeItem.Reorder -> Tile(HomeIcons.Reorder, focusModifier, onFocusChange) { onClick(item) }
                HomeItem.AddApp -> Tile(HomeIcons.Plus, focusModifier, onFocusChange) { onClick(item) }
                else -> Unit
            }
            if (isMoving) {
                Icon(
                    HomeIcons.ChevronLeft,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.CenterStart).size(16.dp),
                    tint = HomeColors.TextPrimary,
                )
                Icon(
                    HomeIcons.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.CenterEnd).size(16.dp),
                    tint = HomeColors.TextPrimary,
                )
            }
        }
        Box(
            Modifier
                .requiredWidth(HomeLayout.AppIcon + HomeLayout.AppGap)
                .height(HomeLayout.AppLabel)
                .drawWithContent { if (reveal() > 0.005f) drawContent() },
        ) {
            val label = when (item) {
                is HomeItem.App -> item.app.label
                HomeItem.Reorder -> "Sắp xếp lại"
                HomeItem.AddApp -> "Thêm ứng dụng"
                else -> null
            }
            if (label != null) {
                val baseColor = if (focused || isMoving) HomeColors.TextPrimary else HomeColors.TextTertiary
                BasicText(
                    label,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
                    style = LocalTextStyle.current.merge(AppLabelStyle),
                    color = { baseColor.copy(alpha = reveal()) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Action button in the apps row: a round icon the size of an app icon, its name under it like an
 * app's. Text inside a 76 dp tile looked cramped, so the tile carries only the icon.
 */
@Composable
private fun Tile(
    icon: ImageVector,
    focusModifier: Modifier,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    FocusCard(
        onClick = onClick,
        modifier = focusModifier.size(HomeLayout.AppIcon),
        shape = CircleShape,
        focusedScale = 1.1f,
        container = HomeColors.Tile,
        onFocusChange = onFocusChange,
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center).size(28.dp),
            tint = HomeColors.TextPrimary,
        )
    }
}

@Composable
private fun BoxScope.ShortcutArt(item: HomeItem.Shortcut) {
    val icon = when (item.icon) {
        ShortcutIcon.History -> HomeIcons.History
        ShortcutIcon.Subscriptions -> HomeIcons.Subscriptions
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(ShortcutBg),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp), tint = HomeColors.TextPrimary)
            Text(
                item.title,
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                color = HomeColors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BoxScope.ProgramArt(item: HomeItem.Program, size: DpSize) {
    val p = item.program
    val uri = TvArt.card(p.art).first
    if (uri != null) CardImage(uri, size) else NoArt(p.title)
    if (p.durationMs > 0) DurationBadge(Format.duration(p.durationMs))
}

/** Wide art, "TIẾP TỤC" and a thin progress line, like the stock Continue watching row. */
@Composable
private fun BoxScope.ContinueArt(item: HomeItem.Continue, size: DpSize) {
    val p = item.program
    val uri = TvArt.wide(p.art)
    val progress = TvRows.progress(p)
    if (uri != null) CardImage(uri, size) else NoArt(p.title)
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                drawRect(ContinueScrim)
                if (progress != null) {
                    val pad = 11.dp.toPx()
                    val barH = 3.dp.toPx()
                    val y = this.size.height - 10.dp.toPx() - barH
                    val w = (this.size.width - pad * 2).coerceAtLeast(1f)
                    val radius = CornerRadius(barH / 2f, barH / 2f)
                    drawRoundRect(ContinueTrack, Offset(pad, y), Size(w, barH), radius)
                    drawRoundRect(HomeColors.TextPrimary, Offset(pad, y), Size(w * progress.coerceIn(0.03f, 1f), barH), radius)
                }
                drawContent()
            },
    ) {
        Text(
            "TIẾP TỤC",
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 11.dp, bottom = 19.dp),
            style = ContinueLabelStyle,
            color = HomeColors.TextPrimary,
        )
    }
}

@Composable
private fun BoxScope.DurationBadge(text: String) {
    Text(
        text,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.04.em,
        color = HomeColors.TextPrimary,
    )
}

@Composable
private fun CardImage(uri: String, size: DpSize) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val widthPx = with(density) { size.width.roundToPx() }
    val heightPx = with(density) { size.height.roundToPx() }
    AsyncImage(
        model = remember(uri, widthPx, heightPx) { HomeImages.card(context, uri, widthPx, heightPx) },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
}

private val ContinueScrim = Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f))
private val ShortcutBg = Brush.verticalGradient(listOf(HomeColors.Tile, HomeColors.Placeholder))
private val ContinueTrack = Color.White.copy(alpha = 0.25f)
private val CaptionStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
private val AppLabelStyle = TextStyle(fontSize = 12.sp, textAlign = TextAlign.Center)
private val ContinueLabelStyle = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.em)

/** Programs without art: a muted color picked from the title, with the title on it. */
@Composable
private fun BoxScope.NoArt(title: String) {
    Box(Modifier.fillMaxSize().background(NoArtColors[Math.floorMod(title.hashCode(), NoArtColors.size)]))
    Text(
        title,
        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 12.dp),
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        color = HomeColors.TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

private val NoArtColors = listOf(
    Color(0xFF4F8466), Color(0xFF4A6E8C), Color(0xFF7D5C8E), Color(0xFF8C6A4A), Color(0xFF8A4E5A), Color(0xFF3F7A7E),
)

/** Placeholder rows while the first read runs, where the first rows will appear. */
@Composable
fun SkeletonRows(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(top = HomeLayout.RowsTopHero, start = HomeLayout.Margin)) {
        Box(Modifier.size(180.dp, 12.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.06f)))
        Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(HomeLayout.CardGap)) {
            repeat(6) {
                Box(Modifier.size(153.dp, 86.dp).clip(RoundedCornerShape(HomeLayout.SmallCardRadius)).background(HomeColors.Placeholder))
            }
        }
    }
}

/**
 * Scrolls so the focused card's leading edge lands at the row's left margin, until the content
 * runs out. Replaces the TV default, which pivots at 30%.
 */
@OptIn(ExperimentalFoundationApi::class)
private class PinToStart(private val leadingPx: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = offset - leadingPx
}
