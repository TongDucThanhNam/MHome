package com.eragear.mhome.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import com.eragear.mhome.data.apps.LaunchableApp
import com.eragear.mhome.data.inputs.TvInput
import com.eragear.mhome.data.tv.Backdrop
import com.eragear.mhome.ui.image.HomeImages
import com.eragear.mhome.ui.theme.HomeColors
import com.eragear.mhome.ui.theme.HomeMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** What the screen can ask the activity to do. Routing lives in HomeActivity, not in composables. */
interface HomeActions {
    fun open(item: HomeItem, content: HomeContent)
    fun openSettings()
    fun openInput(input: TvInput)
    fun openSearch()
    fun openStorePage(app: LaunchableApp)
    fun openAppInfo(app: LaunchableApp)
    fun moveApp(app: LaunchableApp, delta: Int)
    fun moveRow(key: String, delta: Int)
    fun setRowHidden(key: String, hidden: Boolean)
    fun setButtonMapping(keyCode: Int, label: String, targetPackage: String)
    fun removeButtonMapping(keyCode: Int)
    fun openAccessibilitySettings()
}

/** Where focus is, at the level the layout cares about. */
private enum class Zone { Nav, Hero, Rows, Grid }

/** The looks of the screen (docs/design/design-language.md, "Header states"). */
private enum class Mode { Nav, Hero, Immersive, Rows, Apps }

/**
 * The home screen, laid out like the stock Google TV home: navigation and hero carousel on top,
 * then rows. Up and Down are routed here rather than by geometry, because the header changes
 * shape with focus and the rows column moves under it.
 *
 * Motion is kept cheap for TV hardware (docs/design/design-language.md, "Motion"): animated values
 * are read in layout or draw lambdas, never in composition, and nothing animates while idle.
 */
@Composable
fun HomeScreen(viewModel: HomeViewModel, actions: HomeActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val content = (state as? HomeUiState.Ready)?.content
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(HomeTab.Home) }
    var zone by remember { mutableStateOf(Zone.Hero) }
    var focusedItem by remember { mutableStateOf<HomeItem?>(null) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var moving by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf(false) }
    var movingRow by remember { mutableStateOf<String?>(null) }
    var menuApp by remember { mutableStateOf<LaunchableApp?>(null) }
    var menuRow by remember { mutableStateOf<HomeRow?>(null) }
    var showCustomize by remember { mutableStateOf(false) }
    var showButtonRemap by remember { mutableStateOf(false) }
    var showInputs by remember { mutableStateOf(false) }
    var immersive by remember { mutableStateOf<HeroModel?>(null) }
    var shownBackdrop by remember { mutableStateOf<Backdrop?>(null) }
    // Row index focus was last in, to land nearby when that row goes away (hidden, refreshed).
    // A plain holder: it is written during composition and only read in effects.
    val lastRowIndex = remember { IntArray(1) }

    val heroCta = remember { FocusRequester() }
    val homeTab = remember { FocusRequester() }
    val appsTab = remember { FocusRequester() }
    val gridFirst = remember { FocusRequester() }
    val requesters = remember { HashMap<String, FocusRequester>() }
    val rowStates = remember { HashMap<String, LazyListState>() }
    val lastFocused = remember { HashMap<String, String>() }

    val rows = content?.rows.orEmpty()
    val slides = content?.slides.orEmpty()
    val current = if (slides.isEmpty()) 0 else slideIndex.mod(slides.size)
    val slide = slides.getOrNull(current)
    val focusedKey = focusedItem?.key
    val rowIndex = if (zone == Zone.Rows) rows.indexOfFirst { r -> r.items.any { it.key == focusedKey } } else -1
    val mode = when {
        tab == HomeTab.Apps -> Mode.Apps
        zone == Zone.Nav -> Mode.Nav
        rowIndex < 0 -> Mode.Hero
        rows[rowIndex].kind == RowKind.Immersive -> Mode.Immersive
        else -> Mode.Rows
    }
    if (rowIndex >= 0) lastRowIndex[0] = rowIndex

    fun requester(key: String) = requesters.getOrPut(key) { FocusRequester() }

    fun tryFocus(r: FocusRequester): Boolean = runCatching { r.requestFocus() }.getOrDefault(false)

    /** Retries for a few frames: the target may not be composed or placed yet. */
    fun focusSoon(r: FocusRequester) {
        scope.launch {
            repeat(12) {
                if (tryFocus(r)) return@launch
                withFrameNanos { }
            }
        }
    }

    fun focusItem(key: String) {
        val row = rows.firstOrNull { r -> r.items.any { it.key == key } } ?: return
        scope.launch {
            if (tryFocus(requester(key))) return@launch
            // Scrolled out of its row and disposed: bring it back first.
            rowStates[row.key]?.scrollToItem(row.items.indexOfFirst { it.key == key }.coerceAtLeast(0))
            repeat(8) {
                withFrameNanos { }
                if (tryFocus(requester(key))) return@launch
            }
        }
    }

    /** Enters a row where the user last left it, like a focus restorer. */
    fun focusRow(index: Int) {
        val row = rows.getOrNull(index) ?: return
        val key = lastFocused[row.key]?.takeIf { k -> row.items.any { it.key == k } } ?: row.items.firstOrNull()?.key ?: return
        focusItem(key)
    }

    fun endReorder() {
        moving = null
        picking = false
        movingRow = null
    }

    fun goHome() {
        endReorder()
        tab = HomeTab.Home
        zone = Zone.Hero // unfolds the hero so its button exists to take focus
        focusSoon(heroCta)
    }

    fun click(item: HomeItem) {
        val c = content ?: return
        when {
            item == HomeItem.Reorder -> {
                picking = !picking
                if (picking) c.apps.firstOrNull()?.let { focusItem(HomeItem.App(it).key) }
            }
            item == HomeItem.CustomizeRows -> {
                endReorder()
                showCustomize = true
            }
            item == HomeItem.ButtonRemap -> {
                endReorder()
                showButtonRemap = true
            }
            picking && item is HomeItem.App -> {
                picking = false
                moving = item.app.packageName
            }
            else -> {
                picking = false
                actions.open(item, c)
            }
        }
    }

    fun longClick(item: HomeItem) {
        if (moving != null || movingRow != null) return
        picking = false
        when (item) {
            is HomeItem.App -> menuApp = item.app
            is HomeItem.Program, is HomeItem.Continue, is HomeItem.Shortcut -> menuRow = content?.rowOf(item)
            else -> Unit
        }
    }

    fun onKey(event: KeyEvent): Boolean {
        val down = event.type == KeyEventType.KeyDown
        val key = event.key
        val isOk = key == Key.DirectionCenter || key == Key.Enter || key == Key.NumPadEnter
        // Moving an app owns the remote: Left/Right move it, OK finishes, Up/Down do nothing.
        moving?.let { pkg ->
            return when {
                key == Key.DirectionLeft || key == Key.DirectionRight -> {
                    val app = content?.app(pkg)
                    if (down && app != null) actions.moveApp(app, if (key == Key.DirectionLeft) -1 else 1)
                    true
                }
                key == Key.DirectionUp || key == Key.DirectionDown -> true
                isOk -> {
                    if (event.type == KeyEventType.KeyUp) moving = null
                    true
                }
                else -> false
            }
        }
        // Moving a row: Up/Down move it, OK finishes, Left/Right do nothing.
        movingRow?.let { rowKey ->
            return when {
                key == Key.DirectionUp || key == Key.DirectionDown -> {
                    if (down) actions.moveRow(rowKey, if (key == Key.DirectionUp) -1 else 1)
                    true
                }
                key == Key.DirectionLeft || key == Key.DirectionRight -> true
                isOk -> {
                    if (event.type == KeyEventType.KeyUp) movingRow = null
                    true
                }
                else -> false
            }
        }
        if (!down) return false
        return when (zone) {
            Zone.Nav -> when {
                key != Key.DirectionDown -> false
                tab == HomeTab.Apps -> tryFocus(gridFirst).let { true }
                else -> {
                    // Unfold the hero first: its button is only composed while unfolded.
                    zone = Zone.Hero
                    focusSoon(heroCta)
                    true
                }
            }
            Zone.Hero -> when (key) {
                Key.DirectionLeft, Key.DirectionRight -> {
                    if (slides.size > 1) slideIndex = (current + if (key == Key.DirectionLeft) -1 else 1).mod(slides.size)
                    true
                }
                Key.DirectionDown -> focusRow(0).let { true }
                Key.DirectionUp -> tryFocus(homeTab).let { true }
                else -> false
            }
            Zone.Rows -> when (key) {
                Key.DirectionUp -> {
                    if (!picking) if (rowIndex <= 0) focusSoon(heroCta) else focusRow(rowIndex - 1)
                    true
                }
                Key.DirectionDown -> {
                    if (!picking) focusRow(rowIndex + 1)
                    true
                }
                else -> false
            }
            Zone.Grid -> false
        }
    }

    // Back steps toward the hero; at the hero it falls through to the activity, which ignores it
    // when MHome is the default home. Registered last wins, so reorder modes come first.
    BackHandler(enabled = content != null && (tab == HomeTab.Apps || zone != Zone.Hero)) { goHome() }
    BackHandler(enabled = moving != null || picking || movingRow != null) { endReorder() }

    LaunchedEffect(Unit) {
        viewModel.jumpToStart.collect {
            menuApp = null
            menuRow = null
            showCustomize = false
            showButtonRemap = false
            showInputs = false
            slideIndex = 0
            lastFocused.clear()
            rowStates.values.forEach { it.scrollToItem(0) }
            goHome()
        }
    }

    // First focus once content exists. goHome() also unfolds the hero: the window may already have
    // put focus on the first nav button, which folds the hero and removes its button.
    LaunchedEffect(content != null) { if (content != null) goHome() }
    // Again near the old spot if the focused row went away.
    val focusLost = zone == Zone.Rows && tab == HomeTab.Home && content != null && rowIndex < 0 &&
        menuRow == null && !showCustomize && !showButtonRemap
    LaunchedEffect(focusLost) {
        if (!focusLost) return@LaunchedEffect
        if (rows.isEmpty()) focusSoon(heroCta) else focusRow(lastRowIndex[0].coerceIn(0, rows.lastIndex))
    }

    // The carousel advances by itself while the hero is on screen.
    val headerShown = mode == Mode.Hero || mode == Mode.Nav
    LaunchedEffect(current, headerShown, slides.size) {
        if (!headerShown || slides.size < 2) return@LaunchedEffect
        slides.getOrNull((current + 1) % slides.size)?.let { runCatching { HomeImages.preload(context, it.model.backdrop) } }
        delay(HomeMotion.CarouselMs)
        slideIndex = (current + 1) % slides.size
    }

    // The immersive header follows focus after a short debounce and waits briefly for its art, so
    // holding a direction key does not thrash images and the art never flashes empty.
    LaunchedEffect(focusedItem, mode, content) {
        if (mode != Mode.Immersive) {
            immersive = null
            return@LaunchedEffect
        }
        val model = focusedItem?.let { content?.hero(it) } ?: return@LaunchedEffect
        if (model == immersive) return@LaunchedEffect
        if (immersive != null) delay(HomeMotion.HeroDebounceMs)
        withTimeoutOrNull(HomeMotion.ArtWaitMs) { runCatching { HomeImages.preload(context, model.backdrop) } }
        immersive = model
    }

    // Keep showing the last art while the next one is not decided, instead of flashing empty.
    val wantedBackdrop = when (mode) {
        Mode.Hero, Mode.Nav -> slide?.model?.backdrop
        Mode.Immersive -> immersive?.backdrop
        else -> null
    }
    LaunchedEffect(wantedBackdrop) { if (wantedBackdrop != null) shownBackdrop = wantedBackdrop }

    // After each move, keep the moved app or row focused and on screen.
    val appOrder = content?.apps?.map { it.packageName }
    LaunchedEffect(appOrder, moving) {
        val pkg = moving ?: return@LaunchedEffect
        val appsRow = rows.firstOrNull { it.kind == RowKind.Apps } ?: return@LaunchedEffect
        val key = "app:$pkg"
        withFrameNanos { }
        if (focusedKey != key) focusItem(key)
        val index = appsRow.items.indexOfFirst { it.key == key }
        val list = rowStates[appsRow.key] ?: return@LaunchedEffect
        val info = list.layoutInfo
        val seen = info.visibleItemsInfo.firstOrNull { it.index == index }
        val fits = seen != null && seen.offset >= 0 && seen.offset + seen.size <= info.viewportEndOffset - info.afterContentPadding
        if (!fits) list.animateScrollToItem(index)
    }
    val rowOrder = rows.map { it.key }
    LaunchedEffect(rowOrder, movingRow) {
        if (movingRow == null) return@LaunchedEffect
        val key = focusedKey ?: return@LaunchedEffect
        withFrameNanos { }
        if (!tryFocus(requester(key))) focusItem(key)
    }

    val focus = RowsFocus(
        row = rowIndex,
        expanded = mode == Mode.Rows,
        moving = moving,
        picking = picking,
        compact = mode == Mode.Nav,
        movingRow = movingRow,
    )
    val footerFocused = mode == Mode.Rows && rows.getOrNull(rowIndex)?.kind == RowKind.Footer
    val anchorTop = when (mode) {
        Mode.Nav -> HomeLayout.RowsTopNav
        Mode.Hero, Mode.Apps -> HomeLayout.RowsTopHero
        Mode.Immersive -> HomeLayout.RowsTopImmersive
        else -> HomeLayout.RowsTopFocused
    }
    // The footer button has nothing below it: the row above keeps its place and the button just
    // takes focus. Anchoring the button itself pulled the whole screen down on a Down press.
    val anchorIndex = when {
        mode != Mode.Rows -> 0
        footerFocused -> (rowIndex - 1).coerceAtLeast(0)
        else -> rowIndex
    }
    val fade = tween<Float>(HomeMotion.TextMs * 2, easing = HomeMotion.Ease)
    val heroAlpha = animateFloatAsState(if (headerShown) 1f else 0f, fade, label = "hero")
    val heroShiftPx = with(density) { (HomeLayout.HeroBottomCompact - HomeLayout.HeroBottom).toPx() }
    val heroShift = animateFloatAsState(
        if (mode == Mode.Nav) heroShiftPx else 0f,
        tween(HomeMotion.RowsMs, easing = HomeMotion.Ease),
        label = "heroShift",
    )
    val immersiveAlpha = animateFloatAsState(if (mode == Mode.Immersive) 1f else 0f, fade, label = "immersive")
    val navAlpha = animateFloatAsState(if (headerShown || mode == Mode.Apps) 1f else 0f, fade, label = "nav")
    val artAlpha = animateFloatAsState(
        if (headerShown || mode == Mode.Immersive) 1f else 0f,
        tween(HomeMotion.BackdropMs, easing = HomeMotion.Ease),
        label = "art",
    )

    Box(Modifier.fillMaxSize().background(HomeColors.Background).onPreviewKeyEvent(::onKey)) {
        if (tab == HomeTab.Home) {
            ArtLayer(shownBackdrop, alpha = { artAlpha.value })

            if (slide != null && content != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(HomeLayout.HeroBottom)
                        .drawWithContent { if (heroAlpha.value > 0.002f) drawContent() }
                        .graphicsLayer {
                            val a = heroAlpha.value
                            alpha = a
                            translationY = heroShift.value + (a - 1f) * 24.dp.toPx()
                            compositingStrategy = if (a < 0.998f) CompositingStrategy.ModulateAlpha else CompositingStrategy.Auto
                        },
                ) {
                    HeroPanel(
                        slide = slide,
                        appOf = content::app,
                        cta = heroCta,
                        compact = mode == Mode.Nav,
                        onFocused = {
                            zone = Zone.Hero
                            focusedItem = null
                        },
                        onClick = { actions.open(slide.item, content) },
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                    HeroDots(slides.size, current, Modifier.align(Alignment.BottomEnd).padding(end = 64.dp, bottom = 2.dp))
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(HomeLayout.ImmersiveBottom)
                    .drawWithContent { if (immersiveAlpha.value > 0.002f) drawContent() }
                    .graphicsLayer {
                        val a = immersiveAlpha.value
                        alpha = a
                        compositingStrategy = if (a < 0.998f) CompositingStrategy.ModulateAlpha else CompositingStrategy.Auto
                    },
            ) {
                ImmersivePanel(immersive, Modifier.align(Alignment.BottomStart))
            }

            if (content == null) {
                SkeletonRows()
            } else {
                HomeRowsColumn(
                    content = content,
                    focus = focus,
                    anchorTop = anchorTop,
                    anchorIndex = anchorIndex,
                    rowState = remember { { key: String -> rowStates.getOrPut(key) { LazyListState() } } },
                    requester = ::requester,
                    onFocused = { item ->
                        zone = Zone.Rows
                        focusedItem = item
                        rows.firstOrNull { r -> r.items.any { it.key == item.key } }?.let { lastFocused[it.key] = item.key }
                    },
                    onClick = ::click,
                    onLongClick = ::longClick,
                )
            }

            // Hints that the navigation is above the immersive header.
            Icon(
                HomeIcons.ChevronUp,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .size(22.dp)
                    .graphicsLayer { alpha = immersiveAlpha.value * 0.7f },
                tint = HomeColors.TextPrimary,
            )
        } else if (content != null) {
            AppsTab(
                apps = content.apps,
                first = gridFirst,
                appsTab = appsTab,
                onOpen = { actions.open(HomeItem.App(it), content) },
                onMenu = { menuApp = it },
                modifier = Modifier.onFocusChanged { if (it.hasFocus) zone = Zone.Grid },
            )
        }

        TopNav(
            tab = tab,
            homeTab = homeTab,
            appsTab = appsTab,
            onTab = { tab = it },
            onSearch = actions::openSearch,
            onInputs = { showInputs = true },
            onSettings = actions::openSettings,
            modifier = Modifier
                .onFocusChanged { if (it.hasFocus) zone = Zone.Nav }
                .drawWithContent { if (navAlpha.value > 0.002f) drawContent() }
                .graphicsLayer {
                    val a = navAlpha.value
                    alpha = a
                    translationY = (a - 1f) * 24.dp.toPx()
                    compositingStrategy = if (a < 0.998f) CompositingStrategy.ModulateAlpha else CompositingStrategy.Auto
                },
        )

        menuApp?.let { app ->
            AppMenu(
                app = app,
                onAction = { action ->
                    menuApp = null
                    when (action) {
                        AppMenuAction.Move -> {
                            tab = HomeTab.Home
                            moving = app.packageName
                            focusItem(HomeItem.App(app).key)
                        }
                        AppMenuAction.Open -> content?.let { actions.open(HomeItem.App(app), it) }
                        AppMenuAction.Store -> actions.openStorePage(app)
                        AppMenuAction.Info -> actions.openAppInfo(app)
                    }
                },
                onDismiss = { menuApp = null },
            )
        }

        menuRow?.let { row ->
            RowMenu(
                row = row,
                onAction = { action ->
                    menuRow = null
                    when (action) {
                        RowMenuAction.Move -> {
                            movingRow = row.key
                            focusedKey?.let(::focusItem)
                        }
                        RowMenuAction.Hide -> actions.setRowHidden(row.key, hidden = true)
                        RowMenuAction.Customize -> showCustomize = true
                    }
                },
                onDismiss = { menuRow = null },
            )
        }

        if (showCustomize && content != null) {
            CustomizeRowsPanel(
                rows = content.contentRows,
                hidden = content.hiddenRows,
                onToggle = { row -> actions.setRowHidden(row.key, hidden = row.key !in content.hiddenRows) },
                onMove = { row, delta -> actions.moveRow(row.key, delta) },
                canMove = content::canMoveRow,
                onDismiss = { showCustomize = false },
            )
        }

        if (showButtonRemap && content != null) {
            ButtonRemapPanel(
                serviceEnabled = content.buttonServiceEnabled,
                mappings = content.buttonMappings,
                apps = content.apps,
                onAssign = actions::setButtonMapping,
                onRemove = actions::removeButtonMapping,
                onOpenAccessibility = actions::openAccessibilitySettings,
                onDismiss = { showButtonRemap = false },
            )
        }

        if (showInputs) {
            InputPicker(
                inputs = content?.inputs.orEmpty(),
                onPick = {
                    showInputs = false
                    actions.openInput(it)
                },
                onDismiss = { showInputs = false },
            )
        }
    }
}
