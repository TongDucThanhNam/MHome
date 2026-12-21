# ADR 0003: Follow the stock Google TV home layout, with our own identity

> **Status:** Accepted, 2026-12-13. Changes non-negotiable 6 in `AGENTS.md`. Amended 2026-12-21: the nav avatar slot is left out.
> **Read when:** you change how the home looks, add a bundled asset or font, or prepare a public release (name, store listing, screenshots).

## Context

Milestone 1 shipped an original look ("deep space" palette, large hero that follows focus), built from `demo/index.html`. The owner compared it with the stock Google TV home on the same TV and asked for the stock look, 1:1, because it is more polished. Non-negotiable 6 said "no copied layouts".

Options:

1. **Keep the original look and polish it.** Safest for identity, but not what the owner wants to use every day.
2. **Follow the stock layout 1:1, keep our own identity.** Same positions, sizes, colors, type sizes, header states and app-menu flow; our own brand mark, name and icons.
3. **Reuse Google's assets** (logos, icons or images from the launcher APK). Rejected: they are not licensed to us.

## Decision

Option 2.

**What we follow:** layout measurements, color values, type sizes, the three header states (hero carousel, immersive first row, focused row near the top), the round app icons with "Sắp xếp lại" and "Thêm ứng dụng" tiles, the hold-OK app menu and the move flow. Values are in `docs/design/design-language.md`.

**What we never copy:** Google logos, product names ("Google TV" anywhere in the UI), icons or images taken from Google apps, sounds. The clock line reads "MHome" and icons are drawn in `HomeIcons.kt`.

**Amended 2026-12-21, avatar slot:** the stock home shows an avatar in front of the first nav pill. MHome first filled it with its own brand mark, then dropped it at the owner's request: the disc was decorative and could not be focused, so it was a control that did nothing (a third-party launcher has no account to switch). The first pill now starts at the left margin, in line with the row titles. The brand mark remains only as the fallback where an app publishes no icon (`AppIcon`, the hero's provider line).

**Font:** Google Sans is published in `google/fonts` under SIL OFL 1.1 with no Reserved Font Name. We bundle static Regular, Medium and Bold instances subset to Latin and Vietnamese (about 128 KB each, `res/font/`), with the license in `assets/licenses/GoogleSans-OFL.txt`. The OFL forbids selling the font alone and using the font name to promote the app; neither applies to bundling.

**How it was measured:** screenshots of the stock launcher (`launcherx` 1.0.1041211748) on the dev TV, 1920 × 1080 px = 960 × 540 dp. The screenshots stay out of the repo: they show Google's UI and other apps' art.

## Consequences

- **Good:** someone coming from the stock home feels at home at once; layout debates end with "measure the stock one".
- **Cost:** `demo/index.html` no longer shows the app's look. Its row rules still mirror `TvRows.kt` and stay useful for that.
- **Cost:** about 385 KB more APK for the three font files.
- **Risk for M4:** a public listing that looks like a Google product can run into trademark or impersonation rules. Before any release, review the name, brand mark, store screenshots and wording, and never describe MHome as a Google product.
- **Revisit** when Google changes its home noticeably. The values come from one launcher version on one TV.
