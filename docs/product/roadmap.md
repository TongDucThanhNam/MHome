# Roadmap

> **Read when:** you are picking the next task or need the definition of done for a milestone.
> **Skip if:** you're fixing a bug inside an already-shipped milestone.
> **Verified:** 2026-12-13. Update this file whenever a milestone moves.

## TL;DR

| Milestone | Status |
|-----------|--------|
| M0: Probe and foundations | ✅ Done 2026-12-13 |
| M1: Real home UI | ✅ Done 2026-12-13, reworked to the stock Google TV layout (ADR 0003) |
| M2: Home takeover on the dev TV | ✅ Done 2026-12-13 via Option B, verified across a reboot (`docs/platform/home-takeover.md`) |
| M3: Daily-driver polish | Planned |
| M4: Release decision | Planned |

## M0: Probe and foundations ✅

- Android skeleton with HOME and LEANBACK_LAUNCHER intent filters, plus a `READ_TV_LISTINGS` request.
- `TvProviderSource`, `LaunchableAppsSource` and `TvRows`, with unit tests.
- Proved on a real Google TV that a non-system app reads other apps' channels and Watch Next (`docs/platform/tvprovider.md`).
- HTML prototype (`demo/index.html`) and this documentation set.

## M1: Real home UI

**Done when:** on the dev TV, the Compose home matches the stock Google TV layout (`docs/design/design-language.md`), opening any card launches the right content, and apps can be reordered with the remote.

The first pass matched `demo/index.html` and was checked on the dev TV (table below). On 2026-12-13 the owner asked for the stock Google TV look 1:1 and for app reordering, so the UI was rebuilt (ADR 0003, "M1 rework" below).

1. Top bar: clock and date, plus Settings and Input source shortcuts.
2. Hero with art cross-fade, debounce and edge fades, per `docs/design/design-language.md`.
3. Rows: apps (real banners), Continue watching (progress), channel rows (shape by aspect ratio).
4. Focus: pin-left scrolling, per-row column memory, top-bar navigation, Back to first card.
5. Launch through `intent_uri`, then `app_link_intent_uri`, then the app; handle uninstalled apps gracefully.
6. Image loading with a memory cap. Record the library choice in ADR 0002.
7. States: missing permission (with a grant action), provider error, loading skeleton.
8. Measure release PSS against launcherx and record it in `docs/workflows/build-and-device.md`.

**Status on 2026-12-13:** all eight are built and unit tests pass. Checked on the dev TV with a release build:

| Item | Seen on the dev TV |
|------|--------------------|
| 1 Top bar | ✅ Clock; Settings opens system settings and Back returns with focus kept; the input picker lists HDMI 1–3 and AV and switches input |
| 2 Hero | ✅ Full 16:9 backdrop for YouTube; blurred field plus poster cover for portrait art |
| 3 Rows | ✅ Real banners, Continue watching with progress, YouTube rows |
| 4 Focus | ✅ Cards pin left, rows remember their column, Left/Right stop at row ends, Up/Down reach the top bar and come back, Back returns to the first card |
| 5 Launch | ✅ App, Continue watching, YouTube video and deep-link program cards open the right content (`docs/platform/tvprovider.md`) |
| 6 Images | ✅ Coil 2.7, ADR 0002 |
| 7 States | Skeleton ✅, permission prompt ✅. Still to see: the grant card after a denial, and the error card |
| 8 PSS | ✅ 63–73 MB vs launcherx 110 MB + 26 MB (`docs/workflows/build-and-device.md`) |

### M1 rework: stock layout and app reorder

Built and checked 2026-12-13 with a release build, first on the Android TV emulator (API 36), then on the dev TV next to the stock launcher:

| Item | Where seen |
|------|------------|
| Header states A0 (nav, folded hero), A (hero), B (immersive), C (row near top); positions match the stock screenshots | Dev TV ✅ |
| Hold OK → app menu → Di chuyển → Left/Right → OK; order kept after a restart | Dev TV ✅ |
| "Sắp xếp lại" tile → pick an app → move → OK | Dev TV ✅ |
| Search opens the system search overlay; Back closes it | Dev TV ✅ |
| "Thêm ứng dụng" opens the Play Store; hero CTA opens the YouTube video | Dev TV ✅ |
| "Xem trong cửa hàng" and "Thông tin ứng dụng" open the right system screens | Emulator ✅ |
| Permission denied → "Cấp quyền" slide → system dialog → allow → rows load | Emulator ✅ |
| PSS on screen after browsing every row: 73–79 MB vs launcherx 145 MB + 22 MB | Dev TV ✅ |

Not repeated in the rework: opening a Continue watching card (same launch path as the first pass, which was checked on the dev TV; skipped to avoid moving the owner's watch position).

### M1 follow-up: backdrop, smoothness, row management, icons

The owner found the backdrop out of place next to the stock home, the motion not smooth, and asked to move and hide rows (for example, move one app's row up and hide YouTube Music). Also asked: square app icons drawn whole inside their circle, and icon-only action buttons. Built 2026-12-13:

| Item | Where seen |
|------|------------|
| Idle: the first rework kept drawing about 14 frames a second with nothing moving. Now an idle home draws nothing except the carousel's cross-fade every 9 s | Dev TV ✅ (0 frames in 3 s windows; 21 frames per slide change) |
| No bounce: rows move one way per key press and stop in about 0.4 s | Dev TV ✅ (screen recording, row position tracked frame by frame: no reversal) |
| Frame rate while rows move | Dev TV: 32 → 46 fps median; p50 frame time 73 → 57 ms. Still below 60 (`docs/workflows/build-and-device.md`, "Smoothness") |
| Header art back in the top-right box (a full-screen try was rejected), no ambient tint; YouTube thumbnails lose their letterbox bars | Dev TV ✅ |
| "Tùy chỉnh danh sách" button: Down no longer slides the screen the wrong way | Emulator ✅ |
| Hold OK on a card → row menu → Ẩn danh sách này; "Tùy chỉnh danh sách" button → panel → show it again | Emulator ✅ |
| "Tùy chỉnh danh sách" panel redesigned: every row lists with ▲▼ arrows (disabled at the ends and on hidden rows), OK hides or shows, key legend on the left; moving a row to the end hands focus back to its pill | Unit tests ✅ (`HomeRowsTest`). Emulator ✅ (2026-12-21); Dev TV: final build installed 2026-12-21, panel not re-checked on device |
| Row menu → Di chuyển danh sách → Up/Down → OK; order kept after a restart | Unit tests ✅ (`HomeRowsTest`). Device: to check |
| First launch lands on the hero button, not on Search | Emulator ✅ (3 cold starts) |
| Square legacy icons fill their circle; "Sắp xếp lại" and "Thêm ứng dụng" show an icon only, with the name below | Dev TV ✅ (YouTube, Live TV); emulator ✅ (a third app) |

## M2: Home takeover on the dev TV ✅

**Done when:** the Home button opens MHome after a reboot, and the steps plus the undo are verified in `docs/platform/home-takeover.md`.

**Status 2026-12-13:** option A failed and option B worked, including a reboot. The user-facing instructions are in the READMEs. On 2026-12-21 the Android TV variant of option B was also verified on the emulator (API 36).

1. Try role assignment (option A). Record whether it works and whether it survives a reboot.
2. If A fails, try disabling launcherx and setupwraith (option B). Run through the whole checklist in that doc.
3. Write the user-facing instructions only for what was verified.

## M3: Daily-driver polish

- Input source picker: M1 ships a basic dialog (pass-through inputs from `TvInputManager`). M3 polishes it, for example with the last-used input first.
- Row management: done early, in the M1 follow-up above (owner request).
- Refresh when packages change while MHome is on screen (rows from uninstalled apps are already dropped at each refresh).
- Performance pass: cold start to first frame. Frame times on the 2 GB TV got a first pass in the M1 follow-up.

## M4: Release decision

- Choose a channel: GitHub releases, Play Store, or both. Weigh Play's policies on launchers and accessibility.
- Onboarding: a takeover guide a non-technical user can follow.
- License and branding check (original assets only).
