# TvProvider: reading other apps' channels and Watch Next

> **Read when:** you touch `data/tv/`, rows come back empty, you hit a `SecurityException`, or you need column meanings, aspect ratios or intent handling.
> **Skip if:** you only change UI layout. `TvRows` already hands the UI clean rows.
> **Verified:** 2026-12-13 on a Xiaomi MiTV-MZTU0 (Google TV, Android 14 / SDK 34), probe and Milestone 1 builds. The YouTube publishing gate was verified 2026-12-21 on the Android TV emulator (API 36) with YouTube TV 8.03.302.

## TL;DR

1. **Permission:** declare and request `android.permission.READ_TV_LISTINGS`, a runtime ("dangerous") permission. Without it every query returns 0 rows and no error. With it, TvProvider returns other apps' rows that have `searchable = 1` (the default).
2. **Never pass a selection.** Callers without the system-only `ACCESS_ALL_EPG_DATA` get a `SecurityException` for any `WHERE` clause. Query everything and filter in memory (`queryAll` in `TvProviderSource`).
3. **Ignore channel `browsable`.** On Google TV every app channel stays `browsable = 0`, because launcherx never asks the user to add them. `browsable = 0` on a *program* or *Watch Next* row does mean the user removed it, so hide those.
4. **Keep only `TYPE_PREVIEW` channels.** The same table holds tuner and EPG channels from TV inputs (DVB-T2 and similar).
5. **A program belongs to its channel's app.** Drop programs whose `package_name` differs from their channel's.

All five rules live in `TvProviderSource` (1, 2, 4) and `TvRows` (3, 5), and the tests in `TvRowsTest` cover them.

## What the probe actually saw

The probe build logs a summary under the `MHome` tag (see `docs/workflows/build-and-device.md`).

| Condition | Channels | Programs | Watch Next |
|-----------|---------:|---------:|-----------:|
| Permission not granted | 0 | 0 | 0 |
| `READ_TV_LISTINGS` granted | 4 | 27 | 1 |

With the permission granted. The totals include one more app on that TV, called "the other app" below:

| App | Channels (all `browsable = 0`) | Programs | Watch Next |
|-----|--------------------------------|---------:|------------|
| YouTube (`com.google.android.youtube.tv`) | "Đề xuất cho bạn" #3, "Thịnh hành" #4, "YouTube Music" #5 | 15 | none published |
| The other app | 1 preview channel | 12 | 1 (position and duration set) |

What the art and copy look like (Milestone 1 log, `programs[...] shape:` lines):

| App | Program types | Art | Duration | Long description | `intent_uri` |
|-----|---------------|-----|----------|------------------|--------------|
| YouTube | 4 (clip), 10 (playlist) | `poster_art_uri` (`https`), no aspect ratio (treated as 16:9), no thumbnail | 14 of 15 | none | `intent:` URIs |
| The other app | 0 (movie) | `poster_art_uri` (`https`), ratio 5 (movie poster), no thumbnail | none | none | plain deep links, `<scheme>://detail/<slug>` |
| The other app's Watch Next row | n/a | ratio 0 (16:9) banner | yes | yes | plain deep links, `<scheme>://resume/<slug>` |

So on this TV, YouTube cards fill the hero with their own 16:9 art, while portrait posters get the blurred backdrop plus a crisp cover (`TvArt.backdrop`).

Google TV's own home showed **none** of this: no app channels, and neither app in its Continue watching row. Its log printed `Watch next verification data is empty`, meaning only Engage-verified apps qualify.

## Tables and columns we read

Column names are public `TvContract` API; `TvProviderSource.Col` holds them as literals.

| Table (URI) | Columns used | Notes |
|-------------|--------------|-------|
| `content://android.media.tv/channel` | `_id`, `package_name`, `type`, `display_name`, `browsable`, `app_link_intent_uri`, `internal_provider_id` | Keep `type = TYPE_PREVIEW`. `internal_provider_id` is the app's own id for the channel; MHome keys saved row order and hidden rows on it (falling back to the name), because `_id` changes when an app re-creates its channels. Seen set by the emulator's Apps Spotlight channel (a URL; verified on 2026-12-13, Android TV emulator API 36) and by the other app on the dev TV (a `key:value` string); whether YouTube sets it is unverified |
| `content://android.media.tv/preview_program` | `_id`, `package_name`, `channel_id`, `title`, `type`, `short_description`, `long_description`, `duration_millis`, `poster_art_uri`, `poster_art_aspect_ratio`, `thumbnail_uri`, `thumbnail_aspect_ratio`, `intent_uri`, `weight`, `browsable` | Higher `weight` sorts first; max 20 per row |
| `content://android.media.tv/watch_next_program` | `_id`, `package_name`, `title`, `episode_title`, `type`, `watch_next_type`, `last_engagement_time_utc_millis`, `last_playback_position_millis`, `duration_millis`, `short_description`, `long_description`, `poster_art_uri`, `poster_art_aspect_ratio`, `thumbnail_uri`, `thumbnail_aspect_ratio`, `intent_uri`, `browsable` | Newest engagement first; max 20 |

`poster_art_uri` and `thumbnail_uri` stay separate fields (`Artwork`): cards use the poster, the hero backdrop prefers 16:9 art. The rules are in `TvArt` and its tests.

To add a column, add it to the projection *and* the model. Columns missing on a device return `null`, which the cursor helpers tolerate.

### Constants worth knowing

| Column | Values |
|--------|--------|
| `poster_art_aspect_ratio` | 0 = 16:9, 1 = 3:2, 2 = 4:3, 3 = 1:1, 4 = 2:3, 5 = movie poster (about 1:1.441), 6 = 3:4 |
| `watch_next_type` | 0 = continue, 1 = next episode, 2 = new, 3 = watchlist |
| `type` (programs) | 0 = movie, 1 = TV series, 2 = TV season, 3 = TV episode, 4 = clip, 5 = event, 6 = channel, 7 = track, 8 = album, 9 = artist, 10 = playlist, 11 = station, 12 = game |

The card shape comes from the aspect ratio: 2:3, 3:4 and movie poster map to poster cards, 1:1 to square cards, everything else to 16:9 thumbnails. The design sizes are in `docs/design/design-language.md`.

## Opening content

1. Parse `intent_uri` with `Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)`. Apps write either `intent:` URIs or plain deep links (`https://www.youtube.com/...`, or an app's own scheme such as `<scheme>://resume/<slug>`).
2. If parsing fails or nothing resolves, fall back to the channel's `app_link_intent_uri`.
3. Last resort: launch the app's LEANBACK_LAUNCHER activity.

Always add `FLAG_ACTIVITY_NEW_TASK`, and catch `ActivityNotFoundException` and `SecurityException`, because apps get uninstalled while their rows linger.

`launch/ContentLauncher` follows this order and adds two guards, because the URI is another app's data: a plain deep link with no component or package is pinned to the app that published it (so a YouTube card opens YouTube, not a browser chooser), and URI-grant flags and selectors are stripped. Verified on 2026-12-13 on the dev TV (release build):

| Card | What opened |
|------|-------------|
| App card (YouTube) | The app's LEANBACK_LAUNCHER activity |
| YouTube program (`intent:` URI) | The video, in YouTube |
| The other app's program (`<scheme>://detail/<slug>`) | That program's detail page |
| The other app's Watch Next card (`<scheme>://resume/<slug>`) | Playback resumed at the saved position |
| Input picker, HDMI 1 (`TvContract.buildChannelUriForPassthroughInput`) | Live TV (`com.mitv.livetv`) on that input. The first time, Live TV showed its own setup guide first |

`app_link_intent_uri` fallback is still **unverified**: no row on the TV lacked an `intent_uri`. The "Thêm ứng dụng" tile opens the Play Store on the dev TV (2026-12-13), and Back returns to MHome.

### System screens the nav and app menu open

| Action | Intent | Evidence |
|--------|--------|----------|
| Search button | `SearchManager.INTENT_ACTION_GLOBAL_SEARCH`, then `ACTION_ASSIST` | Dev TV, 2026-12-13: opens the system search overlay (`com.google.android.katniss`) over MHome; Back closes it. Android TV emulator (API 36): neither resolves, so MHome shows a toast |
| "Xem trong cửa hàng" | `market://details?id=<package>` | Emulator, 2026-12-13: opens the Play Store. Dev TV: unverified |
| "Thông tin ứng dụng" | `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` with `package:<package>` | Emulator, 2026-12-13: opens TV Settings' app page; Back returns to MHome. Dev TV: unverified |

### YouTube TV deep links and MediaSession (verified on 2026-12-13, Xiaomi MiTV-MZTU0, `com.google.android.youtube.tv` v5.30.340)

Because YouTube TV publishes 0 rows to `watch_next_program`, MHome adds local Continue watching via `MediaSession` + anonymous `videoId` resolve plus deep-link shortcuts (ADR 0004):

| Probe / Intent | Evidence |
|----------------|----------|
| `MediaSession` (`com.google.android.youtube.tv/starboard`, Cobalt) | Exposes `title`, `artist` (channel), `duration`, live `position` + `speed`, and thumbnail `Bitmap`. `mediaId` is `"currsong"` (no `videoId`). |
| `ACTION_VIEW` `https://www.youtube.com/watch?v=<id>` (`-p com.google.android.youtube.tv`) | Opens in official YouTube TV (Premium works), but restarted from `0:00` (`position=1473 ms`). |
| `ACTION_VIEW` `https://www.youtube.com/watch?v=<id>&t=<sec>s` (`-p com.google.android.youtube.tv`) | Jumps directly to `<sec>` (`&t=180s` started at `position=181302 ms`). |
| `ACTION_VIEW` `https://www.youtube.com/feed/history` | Opens "Video đã xem" with focus already on the most recently watched video. |
| `ACTION_VIEW` `https://www.youtube.com/feed/subscriptions` | Opens "Kênh đã đăng ký". |
| `ACTION_VIEW` `https://www.youtube.com/results?search_query=<q>` | Opens native search results. |
| `ACTION_VIEW` `https://www.youtube.com/playlist?list=WL` | Fails in YouTube TV ("Video này đã bị gỡ bỏ..."). |
| `ACTION_MEDIA_PLAY_FROM_SEARCH` | Does not resolve without a URI scheme; ignored when passed `vnd.youtube:`. |

### Why the emulator has no YouTube channels (verified on 2026-12-21, Android TV emulator API 36, YouTube TV 8.03.302)

The dev TV shows three YouTube rows; the emulator shows none, however long it waits. MHome is not the reason: YouTube never schedules its publisher there.

Read from the APK's DEX (`dexdump` on the Play Store `base.apk`) and checked on the emulator:

- **The publisher** is `com.google.android.libraries.youtube.tv.recommendations.RecommendationService`, a `JobService` in its own process (`com.google.android.youtube.tv.recommendations`), declared with `BIND_JOB_SERVICE`. It fetches shelves from YouTube's own API (strings `FEwhat_to_watch`, `YT.recommendations`) and writes `TYPE_PREVIEW` channels.
- **It is scheduled only by** `RecommendationsScheduler$Receiver` (exported, handles `BOOT_COMPLETED` and `android.media.tv.action.INITIALIZE_PROGRAMS`), and the scheduler starts with `PackageManager.hasSystemFeature("com.google.android.feature.AMATI_EXPERIENCE")`. Without that feature it logs "Skipping scheduling recommendations on Watson devices." (tag `starboard_recs`) and schedules nothing.
- **With the feature** it schedules two JobScheduler jobs, one a few seconds away and one periodic (about every 4 h), both persisted, both requiring an unmetered network and charging. Inside the job, a config flag ("Recommendation Config set disabled.") and the account state ("Account must be in ENABLED state") can stop the download; when the config is off, the job deletes YouTube's own channels.
- **On the emulator:** `pm list features` has no `AMATI_EXPERIENCE`; `INITIALIZE_PROGRAMS` delivered explicitly did reach the receiver (`dumpsys activity broadcasts history`), and `dumpsys jobscheduler` held no `RecommendationService` job afterwards. The package's two WorkManager jobs (periodic, about 24 h, under `androidx.work.systemjobscheduler`) are unrelated: forcing one changed nothing.
- **Not fixable there:** the Play Store image is a `user` build (`adb root` refused), and the SDK ships only Android TV images, no Google TV one. So on an emulator the local capture (ADR 0004) is the only YouTube row MHome can show; use a real Google TV to see YouTube's rows.

The dev TV (MiTV-MZTU0) does declare `AMATI_EXPERIENCE` (checked 2026-12-21) and still runs 5.30.340, which publishes its three channels there. Unverified: how 8.x behaves on a real Google TV.

## What a non-system launcher cannot do

- **No hidden rows.** We cannot read rows marked `searchable = 0`. `ACCESS_ALL_EPG_DATA` and `ACCESS_WATCHED_PROGRAMS` are `signature|privileged`, confirmed on the device.
- **No writes to other apps' rows,** so we cannot flip `browsable` for them. Hiding or reordering rows must be MHome's own state, keyed by `package_name` plus channel `_id` or program `_id`.
- **No Engage SDK data.** Apps publishing only through Engage (Google's newer path) are invisible to us.
- **Change notifications: unverified.** Registering a `ContentObserver` on `content://android.media.tv` without the privileged permissions is untested. Today the ViewModel refreshes in `onResume`, which is enough for a launcher. Verify before relying on observers.

## Risks to watch

- **Watch Next API deprecation.** Google ends support for the legacy Watch Next API in the second half of 2027. Apps may stop writing it, and ADR 0001 records how we respond.
- **Stale rows.** Rows from uninstalled apps can linger. `TvRows` drops channels and Watch Next rows whose package is no longer launchable (`launchable` parameter, covered by `TvRowsTest`).

## Sources

- Android `TvContract` reference: <https://developer.android.com/reference/android/media/tv/TvContract>
- Channels and Watch Next guide: <https://developer.android.com/training/tv/discovery/recommendations-channel>
- Google TV and Engage, including the Watch Next timeline: <https://developer.android.com/blog/posts/increasing-app-discovery-and-engagement-on-google-tv/>
