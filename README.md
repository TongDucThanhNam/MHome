<div align="center">


# MHome

**An ad-free, ultra-lightweight launcher for Google TV & Android TV.**  
Keep the clean, content-first look you love — without ads, rentals, or partner bloat.

[![Tiếng Việt](https://img.shields.io/badge/Ti%E1%BA%BFng%20Vi%E1%BB%87t-Read%20in%20Vietnamese-EA4335?style=for-the-badge)](README.vi.md)
[![Release](https://img.shields.io/github/v/release/TongDucThanhNam/MHome?include_prereleases&style=for-the-badge&color=7B8CFF)](https://github.com/TongDucThanhNam/MHome/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-4CAF50?style=for-the-badge)](LICENSE)
[![Android TV](https://img.shields.io/badge/Android%20TV-8.0%2B%20(API%2026)-00ACC1?style=for-the-badge)](#device-compatibility)

[Features](#-features) •
[Benchmarks](#-measured-performance) •
[Installation](#-installation--setup) •
[Compatibility](#-device-compatibility) •
[Build](#-build-from-source) •
[Support](#-built-with--support)

</div>

---

## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🚫 Zero Ads. Zero Bloat.</h3>
      No sponsored rows, no promoted movie rentals, no telemetry. Just a <b>1.5 MB</b> APK running at <b>~54 MB RAM</b> and <b>~60 fps</b> on 2 GB budget TVs.
    </td>
    <td width="50%" valign="top">
      <h3>📺 Standard Android TV Channels</h3>
      Reads standard <code>TvProvider</code> preview channels & Watch Next rows — surfacing content from your installed apps that stock Google TV hides.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>▶️ Local YouTube Continue Watching</h3>
      No Google login, no API key, no PC. Captures YouTube TV playback locally via <code>MediaSession</code>, resumes at the exact second inside the <b>official YouTube TV app</b> (preserving Premium), plus 1-click <b>History</b> & <b>Subscriptions</b> shortcuts.
    </td>
    <td width="50%" valign="top">
      <h3>🎮 Built-in Remote Button Remapper</h3>
      Reassign physical Netflix, Prime Video, YouTube, or any unused remote key to launch any app from anywhere — with live remote key capture and zero third-party button mapper apps.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🧩 Full Home Customization</h3>
      Reorder apps, reorder or hide any content row, and jump straight to HDMI/AV pass-through inputs from the top bar.
    </td>
    <td width="50%" valign="top">
      <h3>⚡ Engineered for Low-RAM TVs</h3>
      GPU-only row transitions (<code>0.06 ms</code> layout/frame), zero offscreen FBO caption thrashing, <code>RGB_565</code> exact-size image decoding, and <b>0 idle frames</b>.
    </td>
  </tr>
</table>

---

## ⚡ Measured Performance

Measured on a **Xiaomi Google TV (`MiTV-MZTU0`, Android 14, 1.8 GB usable RAM)**, Release + AOT build:

| Metric | Stock Google TV (`launcherx`) | **MHome** |
| :--- | ---: | ---: |
| **Memory (`TOTAL PSS`)** | ~124–167 MB (`launcherx` + `:coreservices`) | **52–60 MB** *(3× lighter)* |
| **Scrolling frame rate (median)** | — | **~59.5 fps** (`16.8 ms`) |
| **Measure + Layout / frame** | — | **0.06 ms** |
| **GPU frame time (p50)** | — | **6 ms** |
| **Idle frames (3s window)** | — | **0 frames** |
| **APK size** | — | **1.5 MB** |

---

## 📦 Installation & Setup

### 1. Download & Install
Grab the latest APK from **[GitHub Releases](https://github.com/TongDucThanhNam/MHome/releases)** and install via ADB, LocalSend, or any TV file manager:

```bash
adb connect <TV_IP>:5555
adb install -r MHome-v0.1.0-beta.apk
```

### 2. Grant Permissions
MHome requests `READ_TV_LISTINGS` on first launch. Optional features (local YouTube Continue Watching and Remote Button Remapping) can be enabled via ADB or TV Settings:

<details>
<summary><b>Click to expand permission commands</b></summary>

```bash
# Required for app channels & Watch Next:
adb shell pm grant com.eragear.mhome android.permission.READ_TV_LISTINGS

# Optional — Local YouTube Continue Watching (MediaSession):
adb shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService

# Optional — Remote Button Remapping (key-filter AccessibilityService, no UI inspection):
adb shell settings put secure enabled_accessibility_services com.eragear.mhome/com.eragear.mhome.data.buttons.RemoteButtonService
adb shell settings put secure accessibility_enabled 1

# Optional — Ahead-of-time native compile for max smoothness:
adb shell cmd package compile -m speed -f com.eragear.mhome
```

> To map Netflix / Prime Video / YouTube buttons: scroll to the bottom of MHome → **Gán nút điều khiển** → **+ Ghi nhận nút từ điều khiển**, press the key on your remote, and pick your target app.

</details>

### 3. Make MHome the Default Home (Home Button)

MHome declares the standard Android `CATEGORY_HOME` launcher intent. However, both **Google TV** and **Android TV** hide the default launcher picker in Settings and lock the stock launcher at `priority=2` (verified on both Android 14 Google TV and Android 16 Android TV).

To make the **Home** button open MHome cleanly (with zero flicker and ~124 MB RAM freed), disable the stock launcher via ADB (from a PC, or directly on your TV using an app like **ADB TV**):

<details>
<summary><b>On Google TV</b> (Xiaomi Google TV, Chromecast with Google TV, Sony / TCL / Onn Google TV)</summary>

```bash
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith
```

**Undo anytime (restore stock Google TV):**
```bash
adb shell pm enable com.google.android.apps.tv.launcherx
adb shell pm enable com.google.android.tungsten.setupwraith
```

> **Good to know (verified on Xiaomi Google TV Android 14):**
> 1. **One-time Wi-Fi re-login:** Disabling `setupwraith` may forget the Wi-Fi network added during initial TV setup. Reconnect once in **TV Settings → Network & Internet** and it will survive reboots permanently.
> 2. **OEM remote app buttons (e.g., YouTube key):** Some OEMs route physical remote app buttons through `launcherx`. If your YouTube button stops responding after disabling `launcherx`, simply map it back inside MHome → **Gán nút điều khiển** → **+ Ghi nhận nút từ điều khiển**.

</details>

<details>
<summary><b>On Android TV</b> (Nvidia Shield, Mi Box, older Sony / TCL Android TV)</summary>

```bash
adb shell pm disable-user --user 0 com.google.android.tvlauncher
```

**Undo anytime:**
```bash
adb shell pm enable com.google.android.tvlauncher
```

</details>

---

## 📱 Device Compatibility

| Device | OS | Status | Notes |
| :--- | :--- | :---: | :--- |
| **Xiaomi MiTV-MZTU0 (Google TV)** | Android 14 (API 34) | ✅ Verified | Full daily driver, reboot-verified takeover, ~59.5 fps, ~54 MB PSS |
| **Android TV Emulator (x86_64)** | Android 16 (API 36) | ✅ Verified | Release APK runs cleanly (0 crashes, 56.7 MB PSS, graceful fallback) |
| **Sony / TCL / Chromecast / Onn / Shield** | Android TV 8.0+ | 🧪 Community Beta | Use **+ Ghi nhận nút từ điều khiển** to learn your remote's keycodes |

> *Note: UI strings in `v0.1.0-beta` are currently in Vietnamese; multi-language i18n support is planned.*

---

## 🛠️ Build from Source

Requires JDK 17 and Android SDK (`compileSdk 36`):

```bash
./gradlew :app:testDebugUnitTest   # Run 42 JVM unit tests
./gradlew :app:assembleRelease     # Build minified release APK
```

- Contributor & agent guide: [`AGENTS.md`](AGENTS.md)
- Architecture & platform docs: [`docs/architecture/overview.md`](docs/architecture/overview.md) · [`docs/platform/tvprovider.md`](docs/platform/tvprovider.md) · [`docs/platform/home-takeover.md`](docs/platform/home-takeover.md) · [`docs/decisions/`](docs/decisions/)

---

## 💜 Built With & Support

MHome is free, open-source, and has zero ads. If you find it useful and want to support the author, consider trying the **GLM Coding Plan** via my referral link:

> 🚀 **You’ve been invited to join the GLM Coding Plan!** Enjoy full support for Claude Code, Cline, and 20+ top coding tools — starting at just $18/month. Subscribe now and grab the limited-time deal!  
> 👉 **Join now:** https://z.ai/subscribe?ic=SGJGEJJ8DX

---

## 📄 License

Licensed under the **[Apache License 2.0](LICENSE)**.  
Bundled font: Google Sans (SIL Open Font License 1.1, see [`app/src/main/assets/licenses/GoogleSans-OFL.txt`](app/src/main/assets/licenses/GoogleSans-OFL.txt)).