# AGENTS.md: MHome

MHome is an ad-free home screen (launcher) for Android TV and Google TV. It shows the user's apps, "Continue watching" and app channels using only the **standard TvProvider APIs** that TV apps already publish to. That is the same data Google TV's launcher ignores for non-partner apps while it fills the screen with promoted content.

**Status:** Milestone 1 (Google TV layout + row/app management, ADR 0003) and Milestone 2 (home takeover via Option B, verified across reboot) are done on the dev TV, plus local YouTube Continue watching (ADR 0004) and remote button remapping. See `docs/product/roadmap.md`.

This file is a map. Keep it short and open the docs below only when your task needs them.

## Non-negotiables

1. **Standard APIs only.** Content comes from TvProvider (`TvContract` channels, preview programs, watch next) and PackageManager. No private plugin protocol, no per-app SDK, no scraping. See ADR 0001.
2. **No ads, sponsored rows, tracking or analytics.** The only network traffic is loading image URIs that installed apps published themselves, plus one anonymous search request to YouTube per locally captured video when YouTube Continue watching is on (ADR 0004).
3. **Never bundle content sources.** MHome shows what installed apps publish; it never fetches catalogs itself. Catalog or streaming features belong in separate, dedicated apps.
4. **Light on RAM.** Target TVs have about 2 GB. Measure PSS against the stock launcher before merging anything heavy (`docs/workflows/build-and-device.md`, section "Memory").
5. **Reversible home takeover.** Every step that changes the default home has a documented undo. Never disable system packages silently (`docs/platform/home-takeover.md`).
6. **Own identity, familiar layout.** The layout follows the stock Google TV home on purpose (ADR 0003). No Google logos, product names, icons or images; the only bundled third-party asset is the Google Sans font (OFL, license in `app/src/main/assets/licenses/`).

## Commands (run from the repo root)

```bash
./gradlew :app:testDebugUnitTest      # JVM tests for pure logic (TvRows, TvArt, SavedOrder, IconFit, Hero, home rows)
./gradlew :app:assembleDebug          # Build the APK
adb -s <TV_IP>:5555 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <TV_IP>:5555 shell pm grant com.eragear.mhome android.permission.READ_TV_LISTINGS
adb -s <TV_IP>:5555 shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService
adb -s <TV_IP>:5555 shell settings put secure enabled_accessibility_services com.eragear.mhome/com.eragear.mhome.data.buttons.RemoteButtonService
adb -s <TV_IP>:5555 shell settings put secure accessibility_enabled 1
adb -s <TV_IP>:5555 logcat -s MHome   # Summary per app: channels, programs, art shapes, watch next
```

To open the HTML prototype, load `demo/index.html` in any browser. Arrow keys move, Enter opens, I shows the raw TvProvider row. It shows the earlier M1 look, not the current one.

## Repo map

| Path | What lives there |
|------|------------------|
| `app/src/main/java/com/eragear/mhome/HomeActivity.kt` | Entry point, HOME intent target, READ_TV_LISTINGS request, opens items |
| `.../MHomeApp.kt` | Application; owns the capped Coil `ImageLoader` (ADR 0002) |
| `.../data/tv/` | `TvProviderSource` (reads TvProvider), `TvRows` (pure row rules), `TvArt` (pure art and shape rules), `TvModels` |
| `.../data/youtube/` | `YouTubeSessionService` (MediaSession capture), `YouTubeHistoryStore`, `YouTubeVideoResolver`, `YouTubeWatchRules` & `YouTubeSearchParser` (pure, ADR 0004) |
| `.../data/apps/` | `LaunchableAppsSource` (LEANBACK_LAUNCHER apps, banners, round icons) and `IconFit` (pure: when a legacy icon fills its circle) |
| `.../data/prefs/` | `HomePrefs` (app order, row order, hidden rows) and `SavedOrder` (pure order rules) |
| `.../data/inputs/` | `TvInputsSource` (HDMI/AV pass-through inputs) |
| `.../data/buttons/` | `RemoteButtonService` (key-filter AccessibilityService), `ButtonRemapStore`, `ButtonRemapRules` (pure) |
| `.../launch/` | `ContentLauncher`: `intent_uri` → app link → app, never throws |
| `.../ui/home/` | `HomeViewModel`, `HomeModels` and `Hero` (pure), `HomeLayout` (sizes), `HomeScreen` and its parts (hero, art box, rows, top bar, app and row menus, Apps tab) |
| `.../ui/image/` | Coil request builders and the soft-backdrop blur |
| `.../ui/theme/` | `HomeColors`, `HomeMotion` tokens, the Google Sans family (`res/font/`) and the tv-material color scheme |
| `app/src/test/...` | JVM tests: `TvRowsTest`, `TvArtTest`, `SavedOrderTest`, `IconFitTest`, `HeroTest`, `HomeRowsTest` |
| `demo/index.html` | Self-contained HTML prototype of the earlier look; its `channelRows()` still mirrors `TvRows.kt` |
| `demo/art/` | AI-generated stand-in images for the demo; provenance and prompts in its README |
| `docs/assets/` | README screenshot and benchmark charts; how they were made in its README |
| `docs/` | Everything below, organized by topic |

## Docs index (open only what the task needs)

| Doc | Read when |
|-----|-----------|
| `docs/product/vision.md` | You need the "why", the target user, non-goals or how we differ from other launchers |
| `docs/product/roadmap.md` | You are picking the next task or need to know what "done" means for a milestone |
| `docs/architecture/overview.md` | You add a class, a data source or a screen, or you change how state flows to the UI |
| `docs/platform/tvprovider.md` | You touch `data/tv/`, see empty rows, hit a `SecurityException`, or handle intents and aspect ratios |
| `docs/platform/home-takeover.md` | You work on becoming the default home, the Home button, or recovery from a broken home |
| `docs/design/design-language.md` | You build or change UI: sizes, colors, focus, motion, hero behavior |
| `docs/workflows/build-and-device.md` | You build, install, debug on the TV, inspect TvProvider from the shell, or measure memory or smoothness |
| `docs/decisions/` | Before reversing an earlier choice. ADRs record why; add a new one when a rule changes |

Decisions so far: `0001-standard-tvprovider-over-plugin.md`, `0002-coil-for-images.md`, `0003-follow-stock-google-tv-layout.md`, `0004-youtube-media-session-watch-next.md`.

## Conventions

- **Layers:** data sources → pure rules (`object`s, unit tested) → ViewModel (`StateFlow`, nested `Factory`) → Compose. No business logic in composables.
- **Keep the demo honest:** when a row rule changes in `TvRows.kt`, update `channelRows()` / `continueWatching()` in `demo/index.html` in the same change.
- **Platform facts need evidence.** Anything about TvProvider, Google TV or the home role goes in `docs/platform/` with "verified on <date>, <device>" or an explicit "unverified". Do not state guesses as facts.
- **Comments explain why.** Point to the doc that holds the detail instead of repeating it.
- **Device data is private.** Write `<TV_IP>` in docs, never a real address.

## Keeping docs healthy (progressive disclosure)

- This file stays under about 120 lines: rules, commands, map and index only.
- Each doc opens with **Read when / Skip if / Verified**, then a TL;DR, then details, then sources. Readers stop as soon as they have enough.
- Put a new fact in the narrowest doc that fits. If it changes a non-negotiable or reverses a choice, add an ADR and update this index.
