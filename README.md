<div align="center">

# MHome

### An ad-free home screen for Google TV and Android TV

**Keep the Google TV look and lose the ads. MHome is a 1.5 MB launcher that shows the channels and Continue watching rows your apps already publish, adds local YouTube Continue watching with no login and no API key, and runs in 52–54 MB of RAM where the stock home takes 136–167 MB.**

[![Tiếng Việt](https://img.shields.io/badge/Ti%E1%BA%BFng%20Vi%E1%BB%87t-%C4%90%E1%BB%8Dc%20b%E1%BA%B1ng%20ti%E1%BA%BFng%20Vi%E1%BB%87t-EA4335)](README.vi.md)
[![Release](https://img.shields.io/github/v/release/TongDucThanhNam/MHome?include_prereleases&color=7B8CFF)](https://github.com/TongDucThanhNam/MHome/releases)
[![License](https://img.shields.io/badge/license-Apache--2.0-4CAF50)](LICENSE)
[![Android TV](https://img.shields.io/badge/Android%20TV-8.0%2B%20(API%2026)-00ACC1)](#where-it-runs)
[![APK](https://img.shields.io/badge/APK-1.5%20MB-7B8CFF)](https://github.com/TongDucThanhNam/MHome/releases)
[![RAM](https://img.shields.io/badge/RAM-52%E2%80%9354%20MB-7B8CFF)](#benchmarks)

[Why MHome](#why-mhome) · [What it shows](#what-it-shows) · [Where it runs](#where-it-runs) · [Quick start](#quick-start) · [Features](#features) · [Benchmarks](#benchmarks) · [FAQ](#faq) · [Docs](#documentation)

<img src="docs/assets/screenshot-home.webp" alt="MHome as the home screen: a top bar with search, two tabs, inputs and settings; a hero for a video watched in the official YouTube app, with its remaining time and a resume button; and the top of the Continue watching row" width="880">

<sub>MHome as the default home on an Android TV emulator. The video was played in the official YouTube app and picked up by MHome's local capture, so the card knows how much is left and resumes at the exact second.</sub>

</div>

## Why MHome?

- **The stock home has an agenda; MHome doesn't.** Google TV's launcher fills its main rows with promoted rentals and partner apps, and uninstalling those apps doesn't remove them, because the launcher serves them itself. MHome has no ads, no sponsored rows and no analytics.
- **It shows what your apps already publish.** Android TV apps publish channels and Continue watching entries through the standard TvProvider APIs. The stock Google TV home ignores that data for apps outside Google's partner program. MHome reads it, so a well-behaved app gets its row with no integration work and no plugin ([ADR 0001](docs/decisions/0001-standard-tvprovider-over-plugin.md)).
- **YouTube Continue watching, without a login.** YouTube for Android TV publishes no Continue watching rows, so MHome listens to the YouTube app's media session on the TV and turns what you watched into a card that resumes at the exact second in the official app, Premium included. No Google login and no API key; the lookup is one anonymous request per video ([ADR 0004](docs/decisions/0004-youtube-media-session-watch-next.md)).
- **Light on RAM.** 52–54 MB with the home on screen, against 136–167 MB for the stock launcher's two processes on the same TV. Rows scroll at a median 16.8 ms per frame (59.5 fps) on a 2 GB set, where MHome's first stock-layout build managed 32 fps ([benchmarks](#benchmarks)).
- **Yours to arrange.** Move apps, move or hide rows, map a remote key to any app, and reach HDMI and AV inputs from the top bar.
- **Reversible.** Making the Home button open MHome takes one ADB command, and so does putting the stock home back.

## What it shows

| On your TV | How MHome shows it |
| --- | --- |
| A channel an app publishes to TvProvider (preview programs) | One row per channel, programs in the order the app ranked them. Cards take their shape from the art: 16:9, poster or square |
| Continue watching (Watch Next rows) | The "Tiếp tục xem" row with a progress bar and the time left, newest first |
| YouTube for Android TV | Playback picked up from its media session: a Continue watching card that resumes in the official app, plus "Lịch sử YouTube" and "Kênh đã đăng ký" shortcuts |
| Apps with a TV launcher entry | "Ứng dụng của bạn": round icons or TV banners, in the order you set |
| HDMI and AV inputs | The "Nguồn vào" button in the top bar |
| Any remote key | Opens any app from anywhere, once mapped in "Gán nút điều khiển" |

An app that publishes nothing gets no row. MHome adds no content of its own and fetches no catalogs.

## Where it runs

| Device | OS | Status | Notes |
| --- | --- | --- | --- |
| Xiaomi MiTV-MZTU0 (Google TV) | Android 14 (API 34) | ✅ Verified | Daily driver; Home takeover survives a reboot; 59.5 fps; 52–54 MB PSS |
| Android TV emulator (x86_64) | Android 16 (API 36) | ✅ Verified | Release APK runs with no crashes; Home takeover with the Android TV command below |
| Sony, TCL, Chromecast with Google TV, Onn, Nvidia Shield, Mi Box | Android TV 8.0+ | 🧪 Not tested here | Same code paths; report what you see on your model |

Minimum is Android 8.0 (API 26), the first version with preview channels. The UI strings in `v0.1.1-beta` are Vietnamese; more languages are planned.

## Quick start

### Install with your AI agent

Paste this into Claude Code, Codex, Cursor or any coding agent on a computer that is on the same network as the TV. It does steps 1 and 2 below, and asks before doing step 3:

```text
Install MHome on my Android TV over ADB. Ask me for the TV's IP address if I haven't given it,
and stop to tell me if `adb` is missing or debugging is not enabled on the TV.
1. Run `adb connect <IP>:5555`, then `adb shell getprop ro.build.version.release`, and confirm
   that an Android TV or Google TV with Android 8.0 or later answers.
2. Download https://github.com/TongDucThanhNam/MHome/releases/download/v0.1.1-beta/MHome-v0.1.1-beta.apk
   and check that its SHA-256 is
   05b3b33cd5d561a4d3be32bbc2d8ff223e9e2a5cf7a80fbb6a38f1a98b816585. Stop and tell me if it differs.
3. Install it with `adb install -r MHome-v0.1.1-beta.apk`. If that fails with
   INSTALL_FAILED_UPDATE_INCOMPATIBLE, a build signed with another key is on the TV:
   tell me before uninstalling it.
4. Grant what MHome needs for its rows and for YouTube Continue watching:
   `adb shell pm grant com.eragear.mhome android.permission.READ_TV_LISTINGS`
   `adb shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService`
5. Open it with `adb shell am start -n com.eragear.mhome/.HomeActivity` and show me a
   screenshot (`adb exec-out screencap -p > mhome.png`).
6. Ask me whether MHome should take over the Home button. Only if I say yes: follow
   https://github.com/TongDucThanhNam/MHome#3-make-the-home-button-open-mhome, tell me the undo
   commands for my TV first, then run the block that matches it and check that the Home button
   opens MHome. Disable nothing beyond the packages listed there.
Unless I answer yes in step 6, do not change which app the Home button opens and do not disable
any system app.
```

This installs one app and grants it two permissions. Nothing else on the TV changes until you say yes in step 6: the Home takeover is two commands, each reversible with one.

### 1. Install

Grab the APK from [GitHub Releases](https://github.com/TongDucThanhNam/MHome/releases) and install it over ADB, or with any TV file manager:

```bash
adb connect <TV_IP>:5555
adb install -r MHome-v0.1.1-beta.apk
```

#### Or install straight on the TV with Downloader

No computer needed: the [Downloader](https://www.aftvnews.com/downloader/) TV app fetches the APK itself.

1. Install **Downloader** from the TV's app store, then allow *Settings → Apps → Security & Restrictions (or Apps) → Downloader → Install unknown apps*.
2. In Downloader, enter this URL — it always serves the newest release's APK:

   ```
   github.com/TongDucThanhNam/MHome/releases/latest/download/MHome-latest.apk
   ```

   For a shorter entry, make a numeric code for that URL at [go.aftvnews.com](https://go.aftvnews.com/) (free, no account; the URL you submit is publicly viewable) and type the code instead.
3. Downloader downloads it and offers the install — confirm and MHome lands on the TV. Grant the permissions from step 2 below afterwards.

### 2. Grant permissions

MHome asks for `READ_TV_LISTINGS` the first time it opens; that is the only permission channels and Continue watching need. The optional features are switched on with ADB, or from the TV's settings:

```bash
# Local YouTube Continue watching: reads the YouTube app's media session
adb shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService

# Remote button remapping: a key-filter accessibility service; it never reads the screen
adb shell settings put secure enabled_accessibility_services com.eragear.mhome/com.eragear.mhome.data.buttons.RemoteButtonService
adb shell settings put secure accessibility_enabled 1

# Optional: compile ahead of time for the smoothest scrolling
adb shell cmd package compile -m speed -f com.eragear.mhome
```

To map a key, go to the bottom of MHome → **Gán nút điều khiển** → **+ Ghi nhận nút từ điều khiển**, press the key on the remote, then pick the app.

### 3. Make the Home button open MHome

MHome declares the standard Android `HOME` intent, but Google TV and Android TV hide the launcher picker in Settings and keep their own home first (verified on Android 14 Google TV and Android 16 Android TV). Assigning the Home role over ADB reports success and changes nothing. What works is switching the stock launcher off.

<details open>
<summary><strong>On Google TV</strong> (Xiaomi, Chromecast with Google TV, Sony, TCL, Onn)</summary>

```bash
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
adb shell pm disable-user --user 0 com.android.tungsten.setupwraith
```

The second command keeps Google TV's setup screen from taking over Home.

</details>

<details>
<summary><strong>On Android TV</strong> (Nvidia Shield, Mi Box, older Sony and TCL)</summary>

```bash
adb shell pm disable-user --user 0 com.google.android.tvlauncher
```

</details>

**Undo any time:**

```bash
# Google TV
adb shell pm enable com.google.android.apps.tv.launcherx
adb shell pm enable com.android.tungsten.setupwraith

# Android TV
adb shell pm enable com.google.android.tvlauncher
```

> **Seen on a Xiaomi Google TV after this step:**
> 1. **Wi-Fi is forgotten once.** Reconnect in *TV Settings → Network & Internet*; it survives reboots from then on.
> 2. **The remote's app buttons may go quiet.** Some TVs route the YouTube and Netflix keys through the stock launcher. Map them again in MHome → **Gán nút điều khiển**.

## Features

| Feature | Where | Notes |
| --- | --- | --- |
| App channels | Home | One row per channel an app publishes; nothing published, nothing added |
| Continue watching | "Tiếp tục xem" row | Progress bar and time left, from any app that publishes Watch Next rows |
| Local YouTube Continue watching | "Tiếp tục xem" row | Needs the notification-listener grant; resumes in the official YouTube app, Premium included |
| YouTube History and Subscriptions | "Tiếp tục xem" row | One click each, for videos started on a phone or PC |
| App reordering | Hold OK on an app → *Di chuyển*, or the "Sắp xếp lại" tile | The order survives restarts |
| Row reordering and hiding | Hold OK on a card, or "Tùy chỉnh danh sách" at the bottom — the panel lists every row with ▲▼ arrows to swap them and OK to hide or show | Hidden rows stay listed in the panel; every change saves at once |
| Remote button remapping | "Gán nút điều khiển" at the bottom | Learns the key from the remote; opens any app from anywhere |
| HDMI and AV inputs | "Nguồn vào" in the top bar | Switches to a pass-through input |
| Search and settings | Top bar | The system search overlay and the TV settings |
| Built for 2 GB TVs | | Rows move on the GPU with 0.06 ms of layout per frame, images decode at display size in `RGB_565`, and an idle home draws no frames |

## Benchmarks

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/benchmark-dark.svg">
  <img src="docs/assets/benchmark-light.svg" alt="RAM of the stock Google TV home and of MHome on the same Xiaomi Google TV. Stock home, launcherx plus coreservices: reading 1, 136 MB; reading 2, 167 MB. MHome: first release, reading 1, 63 to 73 MB; current build, reading 2, 52 to 54 MB." width="880">
</picture>

Both launchers were measured on the same Xiaomi Google TV (Android 14, 1.8 GB usable RAM) on 2026-12-13, with release builds and the launcher on screen: `adb shell dumpsys meminfo` for RAM, `dumpsys gfxinfo` for frame timing. RAM is the only head-to-head number: the stock launcher's frame timing was never captured, so there is no fps comparison here. MHome's readings are ranges, and its bars end at the top of the range.

| Metric | Stock Google TV home (`launcherx` + `:coreservices`) | **MHome** |
| :--- | ---: | ---: |
| **Memory (`TOTAL PSS`), home on screen** | 145 MB + 22 MB = **167 MB** | **52–54 MB** (Native 22 MB, Dalvik 10 MB) |
| Memory, an earlier reading the same day | 110 MB + 26 MB = 136 MB | 63–73 MB (first release) |
| **Frame interval while rows move (median)** | not measured | **16.8 ms (59.5 fps)** |
| **Frame time, p50 / p90** | not measured | **28 / 48 ms** (GPU p50: **6 ms**) |
| **Janky frames** | not measured | **16.8 %** |
| **Measure + layout per frame** | not measured | **0.06 ms** |
| **Frames while idle (3 s window)** | not measured | **0** |
| **APK size** | — | **1.5 MB** |

MHome's scrolling got there in three passes on the same day: 32 fps, then 46, then 59.5, with layout work per frame going from 13 ms to 0.06 ms. The commands, the per-build history and what is still open are in [`docs/workflows/build-and-device.md`](docs/workflows/build-and-device.md).

## FAQ

<details>
<summary><strong>Where do the rows come from?</strong></summary>

Only from installed apps, through the Android TV standard: an app publishes a channel with preview programs, or a Continue watching entry, and MHome reads it with the `READ_TV_LISTINGS` permission. MHome has no catalog of its own, no scraping and no per-app plugin. An app that publishes nothing gets no row.

</details>

<details>
<summary><strong>Does MHome send anything anywhere?</strong></summary>

No analytics, no crash reporting and no accounts. Two kinds of requests leave the TV: the images that apps publish as art, and, if you switch on YouTube Continue watching, one anonymous request per captured video to YouTube's public search page, to find the video's ID. That request carries no cookies, no login and no API key. Without the notification-listener grant the YouTube capture stays off, and only art loads.

</details>

<details>
<summary><strong>Why does YouTube get special treatment?</strong></summary>

YouTube for Android TV publishes channels but no Continue watching rows (checked on 2026-12-13, version 5.30.340), and Google's own Continue watching row only takes apps in its invite-only program. So MHome watches the YouTube app's media session on the TV, remembers where you stopped, and opens the video at that second inside the official app. It only sees videos watched on that TV; videos started on a phone or PC are one click away through "Lịch sử YouTube".

Some TVs get no YouTube rows at all: version 8.03.302 only publishes on devices with the Google TV feature `com.google.android.feature.AMATI_EXPERIENCE` (the Android TV emulator lacks it, checked on 2026-12-21). There, MHome's Continue watching row is the only YouTube row.

</details>

<details>
<summary><strong>Why does an app have no row?</strong></summary>

Most likely because it publishes nothing through the standard APIs. Many big apps skip channels on Google TV because they use Google's Engage program instead, which third-party launchers cannot read. Apps can also mark rows as hidden from other apps; MHome respects that.

</details>

<details>
<summary><strong>Why do I need ADB to change the home screen?</strong></summary>

Google TV and Android TV hide the launcher picker in Settings. MHome still opens from the stock launcher's app list without ADB, but the Home button keeps opening the stock home until the stock launcher is switched off with the one command above.

</details>

<details>
<summary><strong>What happens when Google retires the Watch Next API?</strong></summary>

Google ends support for the legacy Watch Next API in the second half of 2027. Apps that stop publishing it lose their Continue watching cards; MHome will not invent a private protocol to replace it ([ADR 0001](docs/decisions/0001-standard-tvprovider-over-plugin.md)).

</details>

<details>
<summary><strong>Why is the interface in Vietnamese?</strong></summary>

The first release ships Vietnamese strings. More languages are planned; until then the layout is the stock Google TV one, so it is easy to find your way around.

</details>

## Documentation

| Guide | What it covers |
| --- | --- |
| [`AGENTS.md`](AGENTS.md) | The map of the repo: rules, commands, where everything lives |
| [Vision](docs/product/vision.md) and [roadmap](docs/product/roadmap.md) | Why MHome exists, who it is for, non-goals, milestones |
| [TvProvider](docs/platform/tvprovider.md) | How channels and Continue watching are read: the permission, the row rules, deep links, what a real TV published |
| [Home takeover](docs/platform/home-takeover.md) | Becoming the default home, the Home button, recovery |
| [Design language](docs/design/design-language.md) | Sizes, colors, focus, motion, header states |
| [Build and device](docs/workflows/build-and-device.md) | Build, install, debug, measure memory and smoothness |
| [Architecture](docs/architecture/overview.md) | The layers and how state flows to the UI |
| [Decisions](docs/decisions/) | ADRs 0001–0004: the standard APIs, Coil, the stock layout, the YouTube media session |
| [`demo/index.html`](demo/index.html) | HTML prototype of the earlier look; its row rules mirror `TvRows.kt` |

## Contributing

Bug reports help the most when they name the TV model, the Android version and what you expected instead: [open an issue](https://github.com/TongDucThanhNam/MHome/issues/new). Pull requests are welcome. `AGENTS.md` is the map, and every rule in it has a doc behind it.

To build you need JDK 17 and an Android SDK with `compileSdk 36`:

```bash
./gradlew :app:testDebugUnitTest   # 44 JVM unit tests for the pure logic
./gradlew :app:assembleRelease     # the minified release APK
```

Built with Kotlin, Jetpack Compose, `androidx.tv` material and [Coil](https://coil-kt.github.io/coil/) for images.

If MHome is useful to you, a ⭐ on GitHub helps other people find it.

## 💜 Support

MHome is free, open source and has zero ads. If you find it useful and want to support the author, consider trying the **GLM Coding Plan** through this referral link:

> 🚀 **You’ve been invited to join the GLM Coding Plan!** Enjoy full support for Claude Code, Cline, and 20+ top coding tools — starting at just $18/month. Subscribe now and grab the limited-time deal!
>
> 👉 **Join now:** https://z.ai/subscribe?ic=SGJGEJJ8DX

## License

Apache-2.0. See [LICENSE](LICENSE). The bundled font, Google Sans, is licensed under the SIL Open Font License 1.1 ([license text](app/src/main/assets/licenses/GoogleSans-OFL.txt)).

MHome is an independent project and is not affiliated with Google. Google TV, Android TV and YouTube are trademarks of Google LLC.
