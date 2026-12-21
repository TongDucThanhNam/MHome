package com.eragear.mhome.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.eragear.mhome.data.apps.LaunchableApp
import com.eragear.mhome.ui.theme.HomeColors

/** What holding OK on an app offers. */
enum class AppMenuAction(val label: String) {
    Move("Di chuyển"),
    Open("Mở"),
    Store("Xem trong cửa hàng"),
    Info("Thông tin ứng dụng"),
}

/**
 * Full-screen menu opened by holding OK on an app: the app's banner on the left, actions on the
 * right, focus on "Di chuyển" (docs/design/design-language.md, "App menu"). Back closes it.
 */
@Composable
fun AppMenu(app: LaunchableApp, onAction: (AppMenuAction) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        Box(Modifier.fillMaxSize().background(HomeColors.Background)) {
            Column(
                Modifier.padding(start = 126.dp, top = 124.dp).width(196.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppBanner(app, Modifier.size(196.dp, 110.dp).clip(RoundedCornerShape(HomeLayout.SmallCardRadius)))
                Text(
                    app.label,
                    modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
                    fontSize = 13.sp,
                    color = HomeColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
            Column(
                Modifier.padding(start = 556.dp, top = 123.dp).width(268.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AppMenuAction.entries.forEachIndexed { i, action ->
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
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    }
}
