# ADR 0004: Local YouTube Continue watching via MediaSession + anonymous videoId resolve

> **Status:** Accepted, 2026-12-13
> **Read when:** you touch `data/youtube/`, question why MHome declares a `NotificationListenerService`, or evaluate YouTube Continue watching options.

## Context

Verified on a Xiaomi MiTV-MZTU0 (Google TV, Android 14, `com.google.android.youtube.tv` v5.30.340) on 2026-12-13:

- YouTube TV publishes 3 preview channels to `TvProvider` but writes **0 rows** to `watch_next_program`.
- Official YouTube Data API v3 no longer exposes Watch History (`HL`) or Watch Later (`WL`).
- Google's Engage SDK / `launcherx` Continue watching store is closed behind `signature|privileged` permissions.
- Unofficial InnerTube `FEhistory` requires either rotating browser cookies or first-party Google TV OAuth credentials, which puts a user's Google/Premium account at risk and needs off-device maintenance.
- YouTube TV's `MediaSession` (`com.google.android.youtube.tv/starboard`, Cobalt) exposes `title`, `artist` (channel), `duration`, and thumbnail `Bitmap`, with `mediaId = "currsong"` (no `videoId`).
- **Correction (verified 2026-12-21, MiTV-MZTU0, same YouTube version):** the `PlaybackState` `position` does **not** advance while playing — it stays frozen at the value set at playback start (Cobalt updated it only once, ~1.7 s in, for a 3-minute video), and every session change carries no position update. On exit or pause, Cobalt reports `position=0`, `state=NONE` (`speed=0`), erasing the watch position. The only truthful signal is the frozen `position` + `lastPositionUpdateTime` + `isPlaying` triple, which `effectivePositionMs` extrapolates to the flush time. `YouTubeSessionService` therefore flushes the extrapolated playing state when a not-playing capture reports position 0 (otherwise the watch position is lost and the 15 s floor drops the video entirely — this is what silently emptied Continue watching after the package switch).
- Deep links verified on `com.google.android.youtube.tv` v5.30.340:
  - `https://www.youtube.com/watch?v=<id>&t=<sec>s` opens official YouTube TV (with Premium) and jumps straight to `<sec>` (without `&t=`, it restarted from `0:00`).
  - `https://www.youtube.com/feed/history` opens "Video đã xem" with focus on the most recently watched video.
  - `https://www.youtube.com/feed/subscriptions` opens "Kênh đã đăng ký".
  - `https://www.youtube.com/results?search_query=<query>` opens search results.

## Decision

Add a narrow, zero-login exception to ADR 0001 and Non-negotiables #1–#3 for YouTube Continue watching:

1. **Passive on-device capture (`YouTubeSessionService`):** a `NotificationListenerService` observes only `com.google.android.youtube.tv`'s `MediaSession` (zero polling while idle) and records partially-watched videos (duration >= 65 s, position between 15 s / 3% and 90% / 20 s remaining) into a tiny local TSV store (`YouTubeHistoryStore`).
2. **One-time anonymous `videoId` resolve (`YouTubeVideoResolver` + `YouTubeSearchParser`):** once per unique `(title, channel, durationMs)`, fetch YouTube's public search page with no cookies, no API key, and no Google login, and match by title, channel and duration. Fall back to `results?search_query=...` if offline or unmatched.
3. **Feed into standard `WatchNextProgram`:** map local entries into `WatchNextProgram` (negative IDs so they never collide with `TvProvider`), reusing MHome's existing Continue watching row, progress bar, Hero header, and `ContentLauncher`.
4. **Cross-device fallback shortcuts:** append `"Lịch sử YouTube"` (`/feed/history`) and `"Kênh đã đăng ký"` (`/feed/subscriptions`) to the Continue watching row whenever YouTube TV is installed, covering videos started on phones or PCs.

## Consequences

- **Good:** real YouTube Continue watching cards on the home screen (progress bar, remaining time, HD thumbnail, resume at exact timestamp in official YouTube TV with Premium), with zero PC/NAS, zero API key, zero Google login, and zero risk to a Premium account.
- **Good:** `YouTubeSessionService` is inert if notification listener access is not granted; MHome still works cleanly via `TvProvider` + deep-link shortcuts.
- **Cost:** local capture only sees videos watched on this TV (phone/PC videos are one click away via `"Lịch sử YouTube"`).
- **Cost:** requires one-time ADB grant on TV (`adb shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService`).
- **Risk:** if YouTube changes the `videoRenderer` JSON shape on its public search page, new entries fall back to opening YouTube search results until `YouTubeSearchParser` is updated.