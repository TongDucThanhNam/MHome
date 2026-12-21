package com.eragear.mhome.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.eragear.mhome.ui.theme.HomeColors
import com.eragear.mhome.ui.theme.HomeMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What holding OK on a card offers for its row. */
enum class RowMenuAction(val label: String) {
    Move("Di chuyển danh sách"),
    Hide("Ẩn danh sách này"),
    Customize("Tùy chỉnh danh sách"),
}

/**
 * Full-screen menu opened by holding OK on a card: the row's name on the left, actions on the
 * right, laid out like [AppMenu] (docs/design/design-language.md, "Row menu"). Back closes it.
 */
@Composable
fun RowMenu(row: HomeRow, onAction: (RowMenuAction) -> Unit, onDismiss: () -> Unit) {
    MenuDialog(onDismiss) { first ->
        Column(Modifier.padding(start = 126.dp, top = 124.dp).width(330.dp)) {
            Text("Danh sách", fontSize = 13.sp, color = HomeColors.TextTertiary)
            Text(
                row.title,
                modifier = Modifier.padding(top = 8.dp),
                fontSize = 26.sp,
                lineHeight = 32.sp,
                color = HomeColors.TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${row.items.size} mục",
                modifier = Modifier.padding(top = 10.dp),
                fontSize = 13.sp,
                color = HomeColors.TextSecondary,
            )
        }
        Column(
            Modifier.padding(start = 556.dp, top = 123.dp).width(268.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RowMenuAction.entries.forEachIndexed { i, action ->
                PillButton(
                    text = action.label,
                    onClick = { onAction(action) },
                    modifier = Modifier.fillMaxWidth().then(if (i == 0) Modifier.focusRequester(first) else Modifier),
                    height = 52.dp,
                    fontSize = 16f,
                    idle = HomeColors.MenuItem,
                    focusedScale = 1.05f,
                    startPadding = 24.dp,
                )
            }
        }
    }
}

/**
 * Every row the user can show, hide or move, in screen order, hidden ones included: OK toggles a
 * row, the arrows beside it swap it with its visible neighbour. The apps row is not listed; it
 * always shows, second.
 */
@Composable
fun CustomizeRowsPanel(
    rows: List<HomeRow>,
    hidden: Set<String>,
    onToggle: (HomeRow) -> Unit,
    onMove: (HomeRow, Int) -> Unit,
    canMove: (String, Int) -> Boolean,
    onDismiss: () -> Unit,
) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var focusedRow by remember { mutableStateOf<String?>(null) }
    // A moved row keeps focus, so follow it when it leaves the screen.
    LaunchedEffect(rows, focusedRow) {
        val key = focusedRow ?: return@LaunchedEffect
        val index = rows.indexOfFirst { it.key == key }
        if (index < 0) return@LaunchedEffect
        withFrameNanos { }
        val info = list.layoutInfo
        val seen = info.visibleItemsInfo.firstOrNull { it.index == index }
        if (seen == null || seen.offset < 0 || seen.offset + seen.size > info.viewportEndOffset) list.animateScrollToItem(index)
    }
    MenuDialog(onDismiss) { first ->
        Column(Modifier.padding(start = 126.dp, top = 124.dp).width(310.dp)) {
            Text("Tùy chỉnh danh sách", fontSize = 26.sp, lineHeight = 32.sp, color = HomeColors.TextPrimary)
            Text(
                "Danh sách bên phải theo đúng thứ tự trên màn hình chính. Mỗi thay đổi được lưu ngay.",
                modifier = Modifier.padding(top = 14.dp),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = HomeColors.TextSecondary,
            )
            Column(Modifier.padding(top = 26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KeyHint("OK", text = "Hiện hoặc ẩn danh sách")
                KeyHint("", arrows = true, text = "Đổi chỗ danh sách")
                KeyHint("Back", text = "Về màn hình chính")
            }
        }
        LazyColumn(
            state = list,
            modifier = Modifier.padding(start = 500.dp).width(402.dp).fillMaxHeight(),
            contentPadding = PaddingValues(top = 123.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(rows, key = { _, row -> row.key }) { i, row ->
                val pillFocus = remember { FocusRequester() }
                val visible = rows.filter { it.key !in hidden }
                val at = visible.indexOfFirst { it.key == row.key }
                RowEntry(
                    row = row,
                    hidden = row.key in hidden,
                    up = canMove(row.key, -1),
                    down = canMove(row.key, 1),
                    onToggle = { onToggle(row) },
                    onMove = { delta ->
                        onMove(row, delta)
                        // The last move in a direction disables the arrow under the user's thumb;
                        // hand focus back to the pill instead of letting the system pick any row.
                        val lastMove = if (delta < 0) at == 1 else at == visible.size - 2
                        if (lastMove) requestFocusSoon(scope, pillFocus)
                    },
                    modifier = Modifier
                        .animateItem()
                        .onFocusChanged { if (it.hasFocus) focusedRow = row.key },
                    pill = Modifier
                        .focusRequester(pillFocus)
                        .then(if (i == 0) Modifier.focusRequester(first) else Modifier),
                )
            }
        }
    }
}

/** A remote key on a chip, then what it does here. */
@Composable
private fun KeyHint(label: String, text: String, arrows: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(64.dp)
                .height(26.dp)
                .background(HomeColors.Pill, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (arrows) {
                Row {
                    Icon(HomeIcons.ChevronUp, contentDescription = null, modifier = Modifier.size(14.dp), tint = HomeColors.TextPrimary)
                    Icon(HomeIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(14.dp), tint = HomeColors.TextPrimary)
                }
            } else {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = HomeColors.TextPrimary)
            }
        }
        Text(text, modifier = Modifier.padding(start = 14.dp), fontSize = 14.sp, lineHeight = 20.sp, color = HomeColors.TextSecondary)
    }
}

/** One row of the customize panel: its name (OK toggles it), then "up" and "down". */
@Composable
private fun RowEntry(
    row: HomeRow,
    hidden: Boolean,
    up: Boolean,
    down: Boolean,
    onToggle: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pill: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        PanelButton(
            onClick = onToggle,
            cornerRadius = 30.dp,
            modifier = pill.width(PillWidth).height(60.dp),
        ) { focused, ink ->
            Row(
                Modifier.fillMaxSize().padding(start = 24.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    val shown = if (hidden && !focused) HiddenAlpha else 1f
                    BasicText(
                        row.title,
                        style = LocalTextStyle.current.merge(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium)),
                        color = { ink().copy(alpha = shown) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // The focused row says what OK will do, so the hint on the left is optional.
                    val state = when {
                        hidden && focused -> "Đã ẩn  ·  OK để hiện lại"
                        hidden -> "Đã ẩn"
                        focused -> "Đang hiện  ·  OK để ẩn"
                        else -> "Đang hiện"
                    }
                    BasicText(
                        state,
                        style = LocalTextStyle.current.merge(TextStyle(fontSize = 12.sp)),
                        color = { ink().copy(alpha = 0.7f) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    Modifier
                        .padding(start = 12.dp)
                        .size(22.dp)
                        .drawBehind {
                            val c = ink()
                            if (!hidden) drawCircle(c) else drawCircle(c.copy(alpha = 0.6f), style = Stroke(2.dp.toPx()))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!hidden) {
                        Icon(
                            HomeIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (focused) HomeColors.FocusFill else HomeColors.Background,
                        )
                    }
                }
            }
        }
        Arrow(HomeIcons.ChevronUp, up) { onMove(-1) }
        Arrow(HomeIcons.ChevronDown, down) { onMove(1) }
    }
}

/** Asks for focus on the next frame, when the node is attached and placed. */
private fun requestFocusSoon(scope: CoroutineScope, requester: FocusRequester) {
    scope.launch {
        withFrameNanos { }
        runCatching { requester.requestFocus() }
    }
}

/** A round arrow. When it has nothing to do (ends of the list, hidden rows) it shows, but takes no focus. */
@Composable
private fun Arrow(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    if (!enabled) {
        Box(
            Modifier
                .size(ArrowSize)
                .drawBehind { drawCircle(HomeColors.MenuItem.copy(alpha = HomeColors.MenuItem.alpha * 0.45f)) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = HomeColors.TextTertiary.copy(alpha = 0.5f))
        }
        return
    }
    PanelButton(
        onClick = onClick,
        cornerRadius = ArrowSize / 2,
        modifier = Modifier.size(ArrowSize),
        focusedScale = 1.08f,
    ) { _, ink ->
        Icon(icon, contentDescription = null, modifier = Modifier.align(Alignment.Center).size(20.dp), tint = ink())
    }
}

/**
 * A button of the full-screen panels that reacts to focus only, like [FocusCard]: no pressed
 * look, so a held key never leaves it lit, and OK clicks only when this same button saw the key go
 * down (tv-material's Surface clicks on the key-up alone, so moving focus while OK is held
 * would click the row you land on). [ink] is read at draw time; [focused] changes only on focus.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PanelButton(
    onClick: () -> Unit,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    focusedScale: Float = 1.04f,
    content: @Composable BoxScope.(focused: Boolean, ink: () -> Color) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val progress = animateFloatAsState(
        if (focused) 1f else 0f,
        tween(HomeMotion.FocusMs, easing = HomeMotion.Ease),
        label = "focus",
    )
    val fill = animateColorAsState(
        if (focused) HomeColors.FocusFill else HomeColors.MenuItem,
        tween(HomeMotion.FocusMs, easing = HomeMotion.Ease),
        label = "fill",
    )
    val ink = animateColorAsState(
        if (focused) HomeColors.OnFocus else HomeColors.TextPrimary,
        tween(HomeMotion.FocusMs, easing = HomeMotion.Ease),
        label = "ink",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .onFocusChanged {
                if (it.isFocused != focused) focused = it.isFocused
            }
            .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick)
            .graphicsLayer {
                val s = 1f + (focusedScale - 1f) * progress.value
                scaleX = s
                scaleY = s
            }
            .drawBehind { drawRoundRect(fill.value, cornerRadius = CornerRadius(cornerRadius.toPx())) },
    ) {
        content(focused) { ink.value }
    }
}

private val PillWidth = 290.dp
private val ArrowSize = 44.dp
/** Title color of a hidden row while it is not focused. */
private const val HiddenAlpha = 0.55f

/** A full-screen, opaque dialog that puts focus on [content]'s first requester when it opens. */
@Composable
private fun MenuDialog(onDismiss: () -> Unit, content: @Composable (first: FocusRequester) -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        Box(Modifier.fillMaxSize().background(HomeColors.Background)) { content(first) }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    }
}
