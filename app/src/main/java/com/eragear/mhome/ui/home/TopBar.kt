package com.eragear.mhome.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.eragear.mhome.data.inputs.TvInput
import com.eragear.mhome.ui.theme.HomeColors
import kotlinx.coroutines.delay
import java.util.Calendar

enum class HomeTab { Home, Apps }

/**
 * The navigation bar: a pill with search and the two tabs, a pill with inputs and settings, and
 * the clock. Tabs switch as soon as they are focused. Stock home puts an avatar in front of the
 * first pill; MHome leaves that slot out, because it would be a control that does nothing (ADR 0003).
 */
@Composable
fun TopNav(
    tab: HomeTab,
    homeTab: FocusRequester,
    appsTab: FocusRequester,
    onTab: (HomeTab) -> Unit,
    onSearch: () -> Unit,
    onInputs: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().padding(top = HomeLayout.NavTop).height(HomeLayout.NavHeight)) {
        Row(
            Modifier.padding(start = HomeLayout.Margin).align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavPill {
                NavIconButton(HomeIcons.Search, "Tìm kiếm", onSearch)
                NavTab("Màn hình chính", tab == HomeTab.Home, homeTab) { onTab(HomeTab.Home) }
                NavTab("Ứng dụng", tab == HomeTab.Apps, appsTab) { onTab(HomeTab.Apps) }
            }
            Spacer(Modifier.width(13.dp))
            NavPill {
                NavIconButton(HomeIcons.Input, "Nguồn vào", onInputs)
                NavIconButton(HomeIcons.Settings, "Cài đặt", onSettings)
            }
        }
        Clock(Modifier.align(Alignment.CenterEnd).padding(end = HomeLayout.ClockEnd))
    }
}

@Composable
private fun NavPill(content: @Composable () -> Unit) {
    Row(
        Modifier
            .height(HomeLayout.NavHeight)
            // Shape the background without clipping, so a button's tooltip can show below the pill.
            .background(HomeColors.Pill, RoundedCornerShape(50))
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) { content() }
}

@Composable
private fun NavTab(label: String, selected: Boolean, requester: FocusRequester, onSelect: () -> Unit) {
    Surface(
        onClick = onSelect,
        modifier = Modifier
            .height(HomeLayout.NavButton)
            .focusRequester(requester)
            .onFocusChanged { if (it.isFocused) onSelect() },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) HomeColors.PillSelected else Color.Transparent,
            contentColor = if (selected) HomeColors.TextPrimary else HomeColors.TextTab,
            focusedContainerColor = HomeColors.FocusFill,
            focusedContentColor = HomeColors.OnFocus,
            pressedContainerColor = HomeColors.FocusFill,
            pressedContentColor = HomeColors.OnFocus,
        ),
    ) {
        Text(label, modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp), fontSize = 16.sp, maxLines = 1)
    }
}

/** Round icon button; its name shows under it while focused, as a tooltip. */
@Composable
private fun NavIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    // Fixed size: the tooltip overflows the box instead of pushing the next button away.
    Box(Modifier.size(HomeLayout.NavButton)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxSize().onFocusChanged { focused = it.isFocused },
            shape = ClickableSurfaceDefaults.shape(CircleShape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = HomeColors.TextTab,
                focusedContainerColor = HomeColors.FocusFill,
                focusedContentColor = HomeColors.OnFocus,
                pressedContainerColor = HomeColors.FocusFill,
                pressedContentColor = HomeColors.OnFocus,
            ),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.align(Alignment.Center).size(18.dp))
        }
        if (focused) {
            Text(
                label,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = HomeLayout.NavButton + 14.dp)
                    .wrapContentWidth(unbounded = true),
                fontSize = 13.sp,
                color = HomeColors.TextPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** "14:40 | MHome", where the stock home shows its own logo. */
@Composable
private fun Clock(modifier: Modifier) {
    val now by produceState(Calendar.getInstance()) {
        while (true) {
            val current = Calendar.getInstance()
            value = current
            // Wake at the next minute boundary rather than polling.
            delay(60_000L - current.get(Calendar.SECOND) * 1000L - current.get(Calendar.MILLISECOND) + 50)
        }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "%02d:%02d".format(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)),
            fontSize = 19.sp,
            color = HomeColors.TextSecondary,
        )
        Box(Modifier.size(2.dp, 18.dp).background(HomeColors.TextTertiary))
        Text("MHome", fontSize = 19.sp, fontWeight = FontWeight.Medium, color = HomeColors.TextSecondary)
    }
}

/** Pass-through inputs from TvInputManager, styled like the app menu. Back closes it. */
@Composable
fun InputPicker(inputs: List<TvInput>, onPick: (TvInput) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        Box(Modifier.fillMaxSize().background(HomeColors.Background)) {
            Column(Modifier.padding(start = 126.dp, top = 124.dp).width(300.dp)) {
                Text("Nguồn vào", fontSize = 34.sp, color = HomeColors.TextPrimary)
                Text(
                    if (inputs.isEmpty()) "TV này không báo nguồn vào nào." else "Chọn thiết bị cắm vào TV để chuyển sang.",
                    modifier = Modifier.padding(top = 12.dp),
                    fontSize = 15.sp,
                    color = HomeColors.TextSecondary,
                )
            }
            Column(
                Modifier.padding(start = 556.dp, top = 123.dp).width(268.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                inputs.forEachIndexed { i, input ->
                    PillButton(
                        text = if (input.connected) input.label else "${input.label} · Chưa cắm",
                        onClick = { onPick(input) },
                        modifier = Modifier.fillMaxWidth().then(if (i == 0) Modifier.focusRequester(first) else Modifier),
                        height = 52.dp,
                        fontSize = 16f,
                        idle = HomeColors.MenuItem,
                        startPadding = 24.dp,
                    )
                }
            }
        }
        LaunchedEffect(Unit) { if (inputs.isNotEmpty()) runCatching { first.requestFocus() } }
    }
}
