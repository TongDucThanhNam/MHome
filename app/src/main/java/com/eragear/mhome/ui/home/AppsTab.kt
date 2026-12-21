package com.eragear.mhome.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.eragear.mhome.data.apps.LaunchableApp
import com.eragear.mhome.ui.theme.HomeColors

/**
 * The "Ứng dụng" tab: every app as a banner, four per line (4 × 196 dp + 3 × 20 dp gaps is exactly
 * the width between the margins). Up from the first line goes back to the tab.
 */
@Composable
fun AppsTab(
    apps: List<LaunchableApp>,
    first: FocusRequester,
    appsTab: FocusRequester,
    onOpen: (LaunchableApp) -> Unit,
    onMenu: (LaunchableApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(Columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = HomeLayout.Margin, end = HomeLayout.Margin, top = 104.dp, bottom = 60.dp),
        horizontalArrangement = Arrangement.spacedBy(HomeLayout.CardGap),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(span = { GridItemSpan(Columns) }) {
            Text(
                "Ứng dụng của bạn",
                modifier = Modifier.height(30.dp),
                fontSize = 18.sp,
                color = HomeColors.TextTertiary,
            )
        }
        itemsIndexed(apps, key = { _, app -> app.packageName }) { i, app ->
            var focused by remember { mutableStateOf(false) }
            val labelColor by animateColorAsState(if (focused) HomeColors.TextPrimary else HomeColors.TextTertiary, label = "label")
            Column {
                FocusCard(
                    onClick = { onOpen(app) },
                    onLongClick = { onMenu(app) },
                    modifier = Modifier
                        .size(196.dp, 110.dp)
                        .then(if (i == 0) Modifier.focusRequester(first) else Modifier)
                        .focusProperties {
                            if (i < Columns) up = appsTab
                            if (i % Columns == 0) left = FocusRequester.Cancel
                        },
                    shape = RoundedCornerShape(HomeLayout.CardRadius),
                    onFocusChange = { focused = it },
                ) {
                    AppBanner(app, Modifier.fillMaxSize())
                }
                Text(
                    app.label,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    fontSize = 13.sp,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private const val Columns = 4
