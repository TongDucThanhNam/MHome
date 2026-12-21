# Build, install and debug on a TV

> **Read when:** you build, install on a TV, inspect TvProvider from the shell, or measure memory or smoothness.
> **Skip if:** you only edit docs or the HTML demo.
> **Verified:** 2026-12-13 on Windows 11 (Git Bash) with a Xiaomi Google TV over network ADB.

## TL;DR

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
adb connect <TV_IP>:5555
adb -s <TV_IP>:5555 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <TV_IP>:5555 shell pm grant com.eragear.mhome android.permission.READ_TV_LISTINGS
adb -s <TV_IP>:5555 shell am start -n com.eragear.mhome/.HomeActivity
adb -s <TV_IP>:5555 logcat -s MHome
```

## Toolchain

| Piece | Version | Notes |
|-------|---------|-------|
| AGP | 9.2.1 | Built-in Kotlin support; there is no `kotlin-android` plugin |
| Kotlin | 2.2.10 | Compose compiler plugin through `kotlin.compose` |
| Gradle wrapper | 9.4.1 | |
| Compose BOM | 2025.09.01 | Plus `androidx.tv:tv-material` 1.1.0 |
| tvprovider | 1.1.0 | Constants and URIs only; reads go through `ContentResolver` |
| JDK | 17 | |
| SDK | compile/target 36, min 26 | minSdk 26 is the first with preview channels |

Versions live in `gradle/libs.versions.toml`.

## Windows and Git Bash gotchas

- Put `export MSYS_NO_PATHCONV=1` before `adb shell` commands that contain absolute device paths. Otherwise Git Bash rewrites `/data/...` into a Windows path.
- If `GRADLE_USER_HOME` points to a shared cache on this machine, leave it alone; this repo and other Android projects on this machine share it.
- A TV AVD created from the CLI (`avdmanager create avd -d tv_1080p`) ships with `hw.gpu.enabled=no` and `hw.keyboard=no`; both must be flipped in `config.ini` before use. Without the GPU the guest renders in software and the UI looks frozen; without the keyboard the emulator silently drops host arrow keys, so D-pad navigation appears dead while `adb shell input keyevent` still works. This API 36 image rejects `angle_indirect` and auto-resolves to host GL/Vulkan. Verified 2026-12-21, emulator 37.3.10, API 36 TV image.

## Screenshots on an emulator

The README images were taken this way (2026-12-21, API 36 TV image):

- `adb exec-out screencap -p > shot.png` captures the guest display at native 1920×1080. If the capture is tiny (~10 KB) and black, the display dozed: send a key first (`input keyevent KEYCODE_WAKEUP`) and consider `settings put system screen_off_timeout 600000`.
- The README screenshot shows the **local YouTube Continue watching** feature: enable the capture (`cmd notification allow_listener ...YouTubeSessionService`, restart MHome, look for `ytListener=true` in the `MHome` log), play a video in the official YouTube app for a minute, return home, and the hero + Continue watching card appear from real data (`ytSaved=1`).
- YouTube for Android TV (8.03.302, Play Store, signed in) publishes **nothing** to TvProvider on the emulator, and waiting does not help: it only schedules its publisher on devices with the Google TV feature `com.google.android.feature.AMATI_EXPERIENCE`, which the emulator lacks (`docs/platform/tvprovider.md`, "Why the emulator has no YouTube channels"). On the dev TV it publishes preview channels but no Watch Next.
- Force-stop MHome before relaunching when you need a fresh read: the ViewModel re-queries in `onResume`, but a warm process can show stale logs under `adb logcat -s MHome`.

## Probing TvProvider

**Through the app (what MHome really sees):** launch it, then read the summary.

```
I MHome: READ_TV_LISTINGS granted=true, apps=5, error=null
I MHome: raw: channels=4, programs=27, watchNext=1
I MHome: channels[com.google.android.youtube.tv]: Đề xuất cho bạn#3(browsable=false), ...
```

To test the no-permission path:

```bash
adb -s <TV_IP>:5555 shell pm revoke com.eragear.mhome android.permission.READ_TV_LISTINGS
```

**Through the shell.** Earlier on 2026-12-13 this listed every row, including rows MHome can't see. Later the same day, on the same TV, all three queries below returned `No result found`, also with `--user 0`. Why is unverified; trust the app's log first.

```bash
adb -s <TV_IP>:5555 shell content query --uri content://android.media.tv/channel --projection _id:package_name:type:display_name:browsable
adb -s <TV_IP>:5555 shell content query --uri content://android.media.tv/preview_program --projection _id:package_name:channel_id:title:browsable:searchable
adb -s <TV_IP>:5555 shell content query --uri content://android.media.tv/watch_next_program --projection _id:package_name:title:last_playback_position_millis:duration_millis
```

If the shell shows a row that the app's log doesn't, check `searchable` first (`docs/platform/tvprovider.md`).

## Driving the TV from adb

`adb shell input keyevent 19|20|21|22` (up, down, left, right), `23` (OK) and `4` (Back) move focus, and `adb exec-out screencap -p > shot.png` captures the screen. Two cautions:

- **Someone may be holding the remote.** Injected keys and real presses interleave, and a real OK opens whatever card has focus. Before blaming the app for a jump or a launch, check for physical presses (non-zero `scanCode`):
  ```bash
  adb -s <TV_IP>:5555 logcat -d | grep "event receive KeyEvent" | grep -v "scanCode=0,"
  ```
  That log line comes from the Xiaomi firmware (`SchedBoostKeys-speedui`), so it may not exist on other TVs.
- **Debug builds start slowly.** On the dev TV the first key after a cold start of a debug build waited several seconds (`InputDispatcher: ... spent 6502ms processing KeyEvent`). Judge smoothness on a release build.

## Memory

Measure PSS on the TV, with the same screen state for both launchers:

```bash
adb -s <TV_IP>:5555 shell dumpsys meminfo com.eragear.mhome | grep "TOTAL PSS"
adb -s <TV_IP>:5555 shell dumpsys meminfo | awk '/Total PSS by process/{p=1} /Total PSS by OOM/{p=0} p' | grep -iE "launcherx|mhome"
```

On Android 14 the system-wide `dumpsys meminfo` prints **"Total RSS by process" first**, then the PSS list. A plain `grep` over it matches the RSS lines first, which is why the second command cuts out the PSS section.

Snapshots on the dev TV (about 1.8 GB usable RAM):

| Date | Process | PSS |
|------|---------|----:|
| 2026-12 (earlier) | launcherx + `:coreservices` | about 95 MB + 32 MB |
| 2026-12-13 | launcherx + `:coreservices` | about 147 MB + 80 MB (probably RSS, see above) |
| 2026-12-13 | MHome **debug** probe (text only, no images) | about 104 MB (probably RSS) |
| 2026-12-13 | MHome **release** M1, on screen after browsing every row with images | **63–73 MB** |
| 2026-12-13 | launcherx + `:coreservices`, on screen, same session | **110 MB + 26 MB** |
| 2026-12-13 | launcherx + `:coreservices` in the background while MHome is on screen | 70 MB + 28 MB |
| 2026-12-13 | MHome **release**, stock-layout rework (font, tints, immersive art), on screen after browsing every row | **73–79 MB** |
| 2026-12-13 | MHome **release** after perf pass + home takeover (launcherx disabled), warm browsing | **52.4–54.3 MB** (Native 22 MB, Dalvik 10 MB) |
| 2026-12-13 | launcherx + `:coreservices`, on screen, same session | **145 MB + 22 MB** (MHome in the background: 60 MB) |
| 2026-12-21 | MHome **release v0.1.0-beta** (the published APK), at rest after a cold start, 30 s idle | **54.5 MB** |
| 2026-12-21 | MHome, 30 s and 90 s after browsing every row (29 programs, 7 Watch Next) | **61 MB** |
| 2026-12-21 | MHome, first scroll after a fresh install (image cache cold), 30 s idle | **75 MB** |

The figure depends on what is on screen and on how many cards the apps publish. Quote the resting figure only for a resting home; against a stock launcher measured while in use, compare with the whole range (54.5–75 MB on 2026-12-21).

The M1 release build is within the budget below. While MHome is not the default home, launcherx keeps running in the background, so the real saving only arrives with the home takeover (Milestone 2).

Release builds are signed with the release key from the untracked `keystore.properties` (`mhome-release.jks`; see `.gitignore`), so they do not install over a debug build: uninstall first (`INSTALL_FAILED_UPDATE_INCOMPATIBLE` otherwise). Verified 2026-12-21 on the emulator.

```bash
./gradlew :app:assembleRelease
adb -s <TV_IP>:5555 install -r app/build/outputs/apk/release/app-release.apk
```

**Shipping a release:** upload the APK as `MHome-v<versionName>.apk` and list its SHA-256 in the release notes. Both READMEs name the version in three places, so update them together: the `adb install` line, the download link and SHA-256 in the "Install with your AI agent" block, and the version under "Where it runs". That download link must use the tag (`releases/download/<tag>/…`), not `releases/latest/download/…`: GitHub does not serve a pre-release from `latest` (404 on 2026-12-21, while the tagged URL returned the file).

The stock launcher's footprint swings a lot. Compare at the same moment, and measure **release** builds before drawing conclusions: debug builds carry extra Compose overhead.

**Working budget for M1:** a release build browsing all rows with images stays below the stock launcher's main process at the same moment. If it doesn't, fix it before adding features.

## Smoothness

Measure on a **release** build on the TV, never on the emulator: the emulator ran every move at 60 fps while the dev TV managed 13–46.

```bash
adb -s <TV_IP>:5555 shell dumpsys gfxinfo com.eragear.mhome reset
# drive the rows with keyevents (see "Driving the TV from adb"), then:
adb -s <TV_IP>:5555 shell dumpsys gfxinfo com.eragear.mhome            # percentiles, janky %
adb -s <TV_IP>:5555 shell dumpsys gfxinfo com.eragear.mhome framestats # per-frame timestamps
```

- **Frame rate:** the percentiles measure latency per frame, not throughput. For frames per second, take the gaps between consecutive `FrameCompleted` values in `framestats` while something moves (ignore gaps over 250 ms).
- **Idle:** read `Total frames rendered` twice a few seconds apart with nothing moving. It must not grow, except about 21 frames per carousel slide change.
- **Where the time goes:** `adb shell atrace -t 7 -b 16384 gfx view input -a com.eragear.mhome > trace.txt` while pressing keys gives a text systrace. Sum `B|`/`E` pairs per name: `AndroidOwner:measureAndLayout` (Compose layout), `Recomposer:recompose`, `TextLayout:initLayout` (text laid out again), and RenderThread's `Drawing`.
- **Bounce:** `adb shell screenrecord --size 960x540 --time-limit 10 /sdcard/m.mp4` while pressing Down and Up, then follow one icon frame by frame (OpenCV template match). Its position must move one way per key press.

Results on the dev TV, release builds, Down/Up across rows (2026-12-13):

| Build | Frame interval while moving (median) | p50 / p90 frame time | Janky | Layout per frame | Idle |
|-------|------------------------------|----------------------|-------|------------------|------|
| Stock-layout rework | about 32 ms (32 fps) | 77 / 97 ms | 66% | 13 ms, text laid out 5× per frame | about 14 fps forever |
| Follow-up (fixes in `docs/design/design-language.md`, "Motion") | 22 ms (46 fps) | 57 / 77 ms | 57% | 8.7 ms | 0 |
| Perf pass (GPU-only rows, zero-FBO captions, pure FocusCard, RGB_565 + card caps, AOT speed) | **16.8 ms (59.5 fps)** | **28 / 48 ms** (GPU p50: **6 ms**) | 16.8% | **0.06 ms** | **0** |
| v0.1.0-beta, the published APK (2026-12-21, cache warm, 8× Down then 8× Up through every row in one shell loop) | **16.8 ms (59.5 fps)** | 22 / 65 ms | 13.8% | not measured | not measured |

Still open: layout costs 8.7 ms per frame and something recomposes almost every frame while focus moves. The likely source is tv-material's `Surface` behind every card, which animates its own state during composition (unverified). Next step: Compose composition tracing, or a lighter focusable card.

## Clean up

```bash
adb -s <TV_IP>:5555 uninstall com.eragear.mhome
adb disconnect <TV_IP>:5555
```

Network ADB opens port 5555 to the whole LAN. Turn it off in the TV's developer options when you are not working.
