# README images

> **Read when:** you wonder where the README images came from, or you want to regenerate them.
> **Skip if:** you only came to look at the pictures.
> **Verified:** 2026-12-21.

## TL;DR

- `screenshot-home.webp` is a real MHome screenshot (guest `adb exec-out screencap -p`, 1920×1080) from the Android TV emulator (API 36), with MHome as the default home. Nothing on it is staged: the video was played in the **official YouTube for Android TV** (Play Store, signed in) and MHome captured the playback locally through its `MediaSession` listener (ADR 0004).
- `benchmark-{light,dark}[-vi].svg` plot the memory readings from `docs/workflows/build-and-device.md`, "Memory" (dev TV, 2026-12-13): the stock home's two processes against MHome. There is no fps comparison, because the stock launcher's frame timing was never captured.
- The chart's four variants (light and dark theme, English and Vietnamese) must stay in step: change the labels in all four, or regenerate them together.

## Files

| File | Shows |
|------|-------|
| `screenshot-home.webp` | Top bar (search, tabs, inputs, settings), a YouTube hero with its remaining time and a resume button, the top of the Continue watching row |
| `benchmark-light.svg`, `benchmark-dark.svg` | RAM of the stock Google TV home and of MHome; English labels |
| `benchmark-light-vi.svg`, `benchmark-dark-vi.svg` | The same chart with Vietnamese labels |

The READMEs pick the dark chart through `<picture>` and `prefers-color-scheme: dark`.

## Chart data

Both launchers were measured on the same Xiaomi Google TV with release builds, the launcher on screen. MHome's readings are ranges; each bar ends at the top of its range.

| Bar | Segments | Total |
|-----|----------|------:|
| Stock home, reading 1 | `launcherx` 110 MB + `:coreservices` 26 MB | 136 MB |
| Stock home, reading 2 | `launcherx` 145 MB + `:coreservices` 22 MB | 167 MB |
| MHome, first release (reading 1) | 63–73 MB | 73 MB drawn |
| MHome, current build (reading 2) | 52–54 MB | 54 MB drawn |

Update this table, the charts and the README benchmark tables together when a new reading lands in `docs/workflows/build-and-device.md`.

## Regenerating the screenshot

1. Install MHome on an emulator and grant `READ_TV_LISTINGS` (`docs/workflows/build-and-device.md`).
2. Enable the local YouTube capture: `adb shell cmd notification allow_listener com.eragear.mhome/com.eragear.mhome.data.youtube.YouTubeSessionService`, then restart MHome (`ytListener=true` in the `MHome` log).
3. Play any YouTube video for a minute or so, then return home. `ytSaved=1` confirms the capture.
4. Force-stop and relaunch MHome so the hero rests on the video, wait for the art, then `adb exec-out screencap -p > shot.png`. Wake the display first if the capture comes back small and black.
5. Convert to WebP (about 119 KB against 1.3 MB for the PNG) and replace `screenshot-home.webp`:

   ```bash
   python -c "from PIL import Image; Image.open('shot.png').convert('RGB').save('docs/assets/screenshot-home.webp', 'WEBP', quality=90, method=6)"
   ```
