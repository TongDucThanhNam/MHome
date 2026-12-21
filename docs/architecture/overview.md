# Architecture overview

> **Read when:** you add a class, a data source or a screen, or you change how state reaches the UI.
> **Skip if:** you are only tweaking a row rule (see `docs/platform/tvprovider.md`) or styling (see `docs/design/design-language.md`).
> **Verified:** 2026-12-13 against the code after the Google TV layout rework (ADR 0003) and the row-management follow-up.

## TL;DR

- One activity (`HomeActivity`), one screen (`HomeScreen`), one ViewModel (`HomeViewModel`).
- Three Android sources: `TvProviderSource`, `LaunchableAppsSource` and `TvInputsSource`, plus `HomePrefs` for the user's choices (app order, row order, hidden rows). Pure objects shape the data: `TvRows` (which rows), `TvArt` (which image, which card shape), `SavedOrder` (saved orders), `IconFit` (legacy icon fill) and `Hero`/`Format` (hero copy).
- Each screen exposes one `StateFlow`. Missing permissions or provider errors are *content* (a hero slide), not failures, so the screen can still show apps.
- Keep anything that can be pure in a Kotlin `object` with JVM unit tests. Android-bound code stays thin.

## Layers

```
HomeActivity ── permission request, Back (as home) and Home handling, refresh on resume, implements HomeActions
   │               └─ launch/ContentLauncher   (intent_uri → app link → app; settings; inputs; search; store page; app info)
   ▼
ui/home/HomeViewModel ── StateFlow<HomeUiState>, loads on Dispatchers.IO, logs a probe summary
   │                         ├─ data/apps/LaunchableAppsSource   (PackageManager: LEANBACK_LAUNCHER apps, banners, icons)
   │                         ├─ data/tv/TvProviderSource          (ContentResolver: channels, programs, watch next)
   │                         ├─ data/youtube/YouTubeWatchNextSource (MediaSession + anonymous videoId resolve, ADR 0004)
   │                         ├─ data/inputs/TvInputsSource        (TvInputManager: HDMI/AV pass-through inputs)
   │                         ├─ data/prefs/HomePrefs              (SharedPreferences: app order, row order, hidden rows)
   │                         └─ data/tv/TvRows, TvArt, data/prefs/SavedOrder, data/apps/IconFit   (pure; unit tested)
   ▼
ui/home/HomeModels ── HomeContent → content rows (saved order, hidden rows), rows, hero slides, hero(item); pure
ui/home/HomeScreen ── zones, header state, Up/Down routing, app and row move modes, Back; composes:
                       ArtLayer (top-right art box), HeroPanel (carousel, immersive), HomeRows,
                       TopBar (nav, clock, input picker), AppMenu, RowMenu, CustomizeRowsPanel, AppsTab;
                       shared parts in HomeParts
ui/image/HomeImages ── Coil requests capped to display size (ADR 0002), soft-field blur; MHomeApp owns the ImageLoader
ui/theme/HomeTheme ── HomeColors and HomeMotion tokens, tv-material dark color scheme
```

| Package | Responsibility | Android deps? | Tests |
|---------|----------------|---------------|-------|
| `data/tv` | Read TvProvider into plain models; build rows; pick art | `TvProviderSource` only | `TvRowsTest`, `TvArtTest` (JVM) |
| `data/youtube` | Passive YouTube TV `MediaSession` watcher, local TSV store, and anonymous `videoId` search resolver (ADR 0004) | Service, store and resolver yes; rules and parser no | `YouTubeWatchRulesTest`, `YouTubeSearchParserTest` (JVM); end-to-end on device |
| `data/apps` | Launchable TV apps (excluding MHome), de-duplicated by package, sorted by label, with banner and round-icon bitmaps cached per package version. `IconFit` decides whether a legacy icon fills its circle | Source yes, `IconFit` no | `IconFitTest` (JVM) |
| `data/prefs` | `HomePrefs` stores app order, row order and hidden rows; `SavedOrder` applies, moves and merges saved orders | `HomePrefs` only | `SavedOrderTest` (JVM) |
| `data/inputs` | Pass-through inputs (HDMI first, then AV), with a connected flag | Yes | On device |
| `launch` | Start activities from other apps' URIs without ever throwing | Yes | On device |
| `ui/home` | State, row and hero models, and the screen | Models and `Hero` are pure; the rest is Compose | `HeroTest`, `HomeRowsTest` (JVM); screen on device |
| `ui/image` | Image request builders and the soft-backdrop blur | Yes | On device |
| `ui/theme` | Colors, motion and the bundled Google Sans font (ADR 0003) | Yes | None |

There is no DI framework. `HomeViewModel.Factory` builds the sources from the activity, the same nested-`Factory` pattern used across our other Android apps. Add Hilt or another framework only when there is more than one screen that needs shared singletons.

## State

```kotlin
sealed interface HomeUiState {
    data object Loading : HomeUiState               // skeleton rows
    data class Ready(val content: HomeContent) : HomeUiState
}

data class HomeContent(
    val listingsGranted: Boolean,        // false → a "grant" card in the rows; apps still show
    val apps: List<LaunchableApp>,
    val continueWatching: List<WatchNextProgram>,
    val channelRows: List<ChannelRow>,
    val inputs: List<TvInput>,
    val tvProviderError: String?,        // non-null → an error card with "retry"; apps still usable
    val rowOrder: List<String>,          // saved content-row keys (HomePrefs)
    val hiddenRows: Set<String>,
) {
    val contentRows: List<HomeRow>       // channel rows and Continue watching in the user's order, hidden ones included
    val rows: List<HomeRow>              // first visible content row (immersive), apps, the other visible ones, footer
    val slides: List<HeroSlide>          // hero carousel; otherwise one slide: permission, error, continue watching, welcome
    fun hero(item: HomeItem): HeroModel? // immersive header for a program card
    fun caption(item: HomeItem): Caption?
}
```

`HomeItem` is a sealed type (`App`, `Reorder`, `AddApp`, `CustomizeRows`, `Continue`, `Program`, `GrantPermission`, `ProviderError`) with a `key` that stays stable across refreshes. The screen uses that key to keep focus, to find the focused row and to debounce the immersive header. `HomeRow.kind` (`Immersive`, `Apps`, `Cards`, `Footer`) picks card sizes. `HomeRow.key` is persistent for content rows (`ch:<package>/id:<internal_provider_id>`, else `/name:<display name>`; `continue`), so saved choices survive refreshes and channel re-creation.

The ViewModel applies the saved app order on each load and sorts channel rows by their app's place in it, then `HomeContent` applies the saved row order and hidden set. `moveApp(app, delta)`, `moveRow(key, delta)` and `setRowHidden(key, hidden)` save at once and update only that field of the current state, so a change never waits for TvProvider.

`refresh()` runs in `onResume`, so returning from any app re-reads TvProvider. A new refresh cancels one still in flight. The read is cheap: a few dozen rows, and app banners come from the per-package cache. `HomeViewModel` logs a summary per package under the `MHome` tag, including art shapes and intent schemes; keep that log, since it is the fastest way to debug a device.

## Focus model

- Rows are a plain `Column` that does not scroll. `HomeScreen` slides it with `graphicsLayer.translationY` so the anchor row's title lands where the header state wants it (`docs/design/design-language.md`, "Header states"). The anchor row's top comes from `rowTop()` (settled heights), not from measuring: a measured position fed back into the target re-aimed the spring every frame.
- Each row is a `LazyRow`. A custom `BringIntoViewSpec` (`PinToStart` in `HomeRows.kt`) pins the focused card to the left margin; it replaces the TV default, which pivots at 30%.
- Up and Down are handled in one `onPreviewKeyEvent` at the root, by zone (nav, hero, rows, grid). Every card has a `FocusRequester` keyed by `HomeItem.key`; `HomeScreen` remembers the last card per row and retries `requestFocus` for a few frames while a card is being composed or scrolled back.
- The first and last cards cancel Left and Right, so focus never leaks into another row or the nav.
- App move mode takes Left/Right/OK and row move mode takes Up/Down/OK in the same key handler before anything else.
- Back steps toward the hero. Home while already home resets to the first slide (`HomeViewModel.jumpToStart`).

## Adding something

| You want to… | Do this |
|--------------|---------|
| Show a new TvProvider column | Add it to the projection and model in `TvProviderSource`/`TvModels`, then use it in UI. Update the column table in `docs/platform/tvprovider.md` |
| Change which rows or cards appear | Edit `TvRows`, add a test in `TvRowsTest`, and mirror the change in `demo/index.html` |
| Change which image a card or the hero uses | Edit `TvArt` and `TvArtTest`; keep `heroArt()` in the demo in step |
| Change hero wording or meta | Edit `Hero`/`Format` and `HeroTest` |
| Add a new data source (settings shortcuts…) | New package under `data/`, a plain model, and a field in `HomeContent`. Keep Android calls inside the source class |
| Add a screen | New `ui/<feature>/` with its own ViewModel and `Factory`. There is no navigation library yet; add one only with the second screen |

## Not built yet

- **Package change listener.** Rows refresh on resume only; installs and uninstalls while MHome is on screen appear at the next resume.
