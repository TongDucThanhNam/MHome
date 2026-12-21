package com.eragear.mhome.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.eragear.mhome.ui.theme.HomeColors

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
 * Every row the user can show or hide, in screen order, hidden ones included: OK toggles one.
 * The apps row is not listed; it always shows. Moving rows happens in place (hold OK on a card).
 */
@Composable
fun CustomizeRowsPanel(rows: List<HomeRow>, hidden: Set<String>, onToggle: (HomeRow) -> Unit, onDismiss: () -> Unit) {
    MenuDialog(onDismiss) { first ->
        Column(Modifier.padding(start = 126.dp, top = 124.dp).width(330.dp)) {
            Text("Tùy chỉnh danh sách", fontSize = 26.sp, lineHeight = 32.sp, color = HomeColors.TextPrimary)
            Text(
                "Chọn danh sách để hiện hoặc ẩn trên màn hình chính.\n\n" +
                    "Muốn đổi thứ tự, giữ OK trên một thẻ của danh sách đó rồi chọn \"Di chuyển danh sách\".",
                modifier = Modifier.padding(top = 14.dp),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = HomeColors.TextSecondary,
            )
        }
        LazyColumn(
            Modifier.padding(start = 556.dp).width(300.dp).fillMaxHeight(),
            contentPadding = PaddingValues(top = 123.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(rows, key = { _, row -> row.key }) { i, row ->
                ToggleRow(
                    title = row.title,
                    checked = row.key !in hidden,
                    onClick = { onToggle(row) },
                    modifier = if (i == 0) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(60.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(30.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = HomeColors.MenuItem,
            contentColor = HomeColors.TextPrimary,
            focusedContainerColor = HomeColors.FocusFill,
            focusedContentColor = HomeColors.OnFocus,
            pressedContainerColor = HomeColors.FocusFill,
            pressedContentColor = HomeColors.OnFocus,
        ),
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 24.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (checked) "Đang hiện" else "Đã ẩn",
                    fontSize = 12.sp,
                    color = LocalContentColor.current.copy(alpha = 0.7f),
                )
            }
            val color = LocalContentColor.current
            Box(
                Modifier
                    .size(22.dp)
                    .then(
                        if (checked) Modifier.background(color, CircleShape)
                        else Modifier.border(2.dp, color.copy(alpha = 0.6f), CircleShape),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    val onCheck = if (color == HomeColors.OnFocus) HomeColors.FocusFill else HomeColors.Background
                    Icon(HomeIcons.Check, contentDescription = null, modifier = Modifier.size(15.dp), tint = onCheck)
                }
            }
        }
    }
}

/** A full-screen, opaque dialog that puts focus on [content]'s first requester when it opens. */
@Composable
private fun MenuDialog(onDismiss: () -> Unit, content: @Composable (first: FocusRequester) -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        Box(Modifier.fillMaxSize().background(HomeColors.Background)) { content(first) }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    }
}
