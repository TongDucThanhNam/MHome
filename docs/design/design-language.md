# Design language

> **Read when:** you build or change UI: sizes, colors, focus, motion, header states, the backdrop, row order, hiding rows, the app and row menus.
> **Skip if:** you work on data or platform code only.
> **Verified:** 2026-12-13. Values measured on the stock launcher (launcherx 1.0.1041211748) on the dev TV, and MHome's release build compared against it on the same TV. The header art box, the motion rules and row customization were checked on the dev TV and the Android TV emulator; `docs/product/roadmap.md` lists which.

## TL;DR

- MHome follows the stock Google TV home layout 1:1, with its own brand mark, name and icons (ADR 0003).
- The source of truth is `ui/theme/HomeTheme.kt` (colors, motion, font) and `ui/home/HomeLayout.kt` (sizes). This doc explains them; change code and doc together.
- Measure in **dp on a 960 × 540 dp screen**. Stock screenshots are 1920 × 1080 px, so divide px by 2.
- `demo/index.html` shows the earlier M1 look. Its row rules still mirror `TvRows.kt`; do not use it as a visual reference.

## Palette (`HomeColors`)

| Token | Value | Use |
|-------|-------|-----|
| Background | `#0E0E0F` | Screen and window background |
| TextPrimary | `#E4F3FF` | Titles, focused row title, focused pill fill (`FocusFill`) |
| TextSecondary | `#B6C2CC` | Meta, captions' second line, clock suffix |
| TextTertiary | `#8F99A1` | Unfocused row titles, unfocused app names |
| TextTab | `#B0B4B6` | Unselected nav tabs and nav icons |
| OnFocus | `#001222` | Text and icons on a focused (light) pill |
| FocusRing | `#C6C9D0` | 2 dp ring, 2 dp outside a focused card |
| Pill / PillSelected | white 10% / 18% | Nav pills / the selected tab |
| Tile | white 7% | The "Sắp xếp lại" and "Thêm ứng dụng" buttons |
| IconBackdrop, Placeholder | `#2B2D31`, `#1D1E21` | Behind round icons; card before art loads |
| BrandStart → BrandEnd | `#7B8CFF` → `#C46CFF` | MHome brand mark only |

Text color comes from `LocalContentColor`, never from the default text style: a style color would override the dark text that focused pills set.

The background is a flat `Background`, like the stock home. There is no ambient tint: an animated full-screen gradient cost a full-screen redraw on every focus change, and the stock home has none.

## Type

Google Sans (bundled, OFL; ADR 0003), set as the default text style in `HomeTheme`. Sizes:

| Text | sp | Notes |
|------|----|-------|
| Hero title | 46 (36 past 22 characters) | Max 2 lines |
| Immersive title | 34 (28 past 26 characters) | Medium |
| Provider line (hero) | 19 | Next to a 26 dp app icon |
| Hero meta / description | 16 / 14 | Meta joined with " • "; description max 2 lines |
| Immersive provider / description / meta | 16 Bold / 15 / 15 | |
| Row title | 18 | Tertiary, primary when the row has focus |
| Nav tabs / clock | 16 / 19 | |
| Card captions, app names | 12 | Two caption lines: title, then secondary |
| Tooltip, app menu label | 13 | |
| "TIẾP TỤC" on Continue cards | 10 | Medium, letter-spaced |

## Layout (`HomeLayout`, dp)

| Element | Value |
|---------|-------|
| Left margin (rows, hero, nav) | 58 |
| Nav bar top / height | 32 / 43; icon buttons 35; clock 59 from the right. No avatar slot: the first pill starts at the left margin (ADR 0003) |
| Hero block bottom edge | 430 (268 while the nav has focus); text up to 430 wide; CTA 44 tall, its pill starts 10 left of the margin |
| Immersive block bottom edge | 298; text up to 470 wide |
| Art box (top-right) | 690 × 388; fades into `Background` to the left (opaque at 0, 75% at 20%, gone at 48% of the width) and at the bottom (from 45% of the height, opaque at 100%); 55% dimmed at the top, fading over 96, under the clock |
| Cover (poster or square art) | As tall as the art box, at its right edge (poster 259 wide, square 388); fades in over its left 45% |
| Row title band | 24, then 12 to the cards (23 when the row has focus) |
| Space after a row | 25; 36 when the row has focus; 4 under the first row while the nav has focus |
| Space after the row just above the focused one | 53 (first row), 42 (apps), 59 (card rows) |
| Card gap / app gap | 20 / 15 |
| Immersive row cards | 16:9 153 × 86, poster 96 × 144, square 110 × 110; radius 10 |
| Other rows' cards | 16:9 196 × 110, poster 110 × 165, square 130 × 130; radius 12 |
| App icons and the two action buttons | 76 circles; the buttons carry a 28 dp icon only |
| Captions (focused row) | 42 tall, 10 below the card |
| "Tùy chỉnh danh sách" button | 40 tall pill after the last row (row height 64). Focusing it does not slide the rows: the row above stays at 73 |

Card shape per row is the majority `TvArt.card` shape of its programs; aspect-ratio mapping is in `docs/platform/tvprovider.md`.

## Rows, in order

The screen shows: the first visible **content row** (immersive), **Ứng dụng của bạn**, the other visible content rows, then the **"Tùy chỉnh danh sách"** button. Content rows are every channel row and Tiếp tục xem; the apps row always stays second and cannot be hidden. The apps row holds round icons in the user's order, then the "Sắp xếp lại" and "Thêm ứng dụng" buttons; names show under all of them while the row has focus.

Default order of the content rows, until the user moves one:

1. **First channel row.** Its title is the channel name, plus " · App" when the name does not already contain the app's label.
2. **Tiếp tục xem**, if Watch Next has anything. Wide art, a dark bottom gradient, "TIẾP TỤC" and a thin progress line.
3. **Other channel rows**, ordered by the app's place in the user's app order.

Whatever row comes first is the immersive one: small cards, and focusing it fills the header with the focused card (a Continue watching card shows its episode and time left). Rows the user moved keep their place; new rows go after them. Empty rows never render. Programs without art get a muted color from the title's hash, with the title on it. A duration badge sits bottom-right when the program has a duration.

## Header states

The rows column does not scroll; `HomeScreen` slides it so one row's title band lands on an anchor. The target comes from the rows' settled heights (`rowTop` in `HomeRows.kt`, which must mirror the row layout), not from measuring, so a critically damped spring runs to one fixed target while spacing animates inside the rows.

| State | When | Anchor row and top | Header |
|-------|------|--------------------|--------|
| A0, Nav | The nav has focus | First row at 291 | Nav, slide folded to provider, title and meta; dots; art. The apps row shows under the first row |
| A, Hero | Hero CTA has focus | First row at 459 | Nav, carousel slide (provider line, title, meta, description, CTA), dots, art |
| B, Immersive | A card of the first row has focus | First row at 322 | That card's title, provider, description and meta; its art top-right; a small up-chevron |
| C, Rows | Any other row has focus | That row at 73 (for the "Tùy chỉnh danh sách" button, the row above it) | No header; the row shows captions or app names |

- **Carousel:** one program per channel row (the first with 16:9 art, else the first), at most 5. It advances every 9 s in states A0 and A, and Left/Right on the CTA change slide. The next slide's art is preloaded.
- **Folding (A0):** the description and the CTA collapse upward and fade (260 ms) while the block's bottom edge moves from 430 to 268. Down from the nav unfolds the hero before focusing the CTA, because the CTA only exists while unfolded.
- **Setup slides:** missing `READ_TV_LISTINGS` shows one slide with "Cấp quyền"; a provider error shows "Thử lại"; with no channels at all, a welcome slide with "Thêm ứng dụng".
- **Art:** the art box in the top-right corner, on the plain background. 16:9 art fills it with a centered crop, so a 4:3 thumbnail that letterboxes 16:9 video loses its black bars evenly. Poster or square art is never stretched: its colors, blurred and darkened (decoded at 24 px, CPU box blur), fill the box, and the crisp art stands at the box's right edge as a cover that fades into them. A new picture fades in over the old one in 280 ms; nothing moves after that.
- **Why a box and not the whole screen:** stock Google TV spreads partner key art across the screen, but apps' TvProvider art is often a small thumbnail with text burned in. Tried full-screen on 2026-12-13: YouTube thumbnails turned blurry, showed a black letterbox band and fought the hero title, and the owner preferred the box.
- **Immersive updates** after a 110 ms debounce, then wait up to 600 ms for the art, so text and art change together.

## Focus and navigation

- Focused card: scale 1.08 (app icons and the action buttons 1.1) and the 2 dp ring. Pills turn `FocusFill` with `OnFocus` text.
- Up and Down are routed by `HomeScreen`, not by geometry: nav ↔ hero CTA ↔ first row ↔ next rows.
- Each row remembers its last focused card. The focused card pins to the left margin while scrolling right (`PinToStart`).
- Left on a row's first card and Right on its last card do nothing.
- Nav tabs switch on focus. Down from the nav goes to the hero (Home tab) or the grid (Apps tab).
- Nav icon buttons show their name below them while focused.
- Back moves toward the hero, then does nothing. Home, pressed while already home, resets everything to the first slide.

## App menu and moving apps

- **Hold OK** on an app (home row or Apps tab) opens a full-screen menu: the app's banner (196 × 110) and name on the left, pills on the right (268 × 52, 16 apart): **Di chuyển**, **Mở**, **Xem trong cửa hàng**, **Thông tin ứng dụng**.
- **Di chuyển** focuses the app in the home row and enters move mode:
  - The row title becomes "Nhấn ◀ ▶ để đổi chỗ, OK để xong"; other apps dim to 40%; arrows appear beside the app in 26 dp of extra space on each side.
  - Left/Right swap the app with its neighbor and save at once. Up and Down do nothing. OK (on release) or Back ends move mode.
- **"Sắp xếp lại"** button: pick mode. The title asks to choose an app; OK on an app starts move mode for it. Back cancels.
- The order is stored in shared preferences (`HomePrefs`, rules in `SavedOrder`). Uninstalled apps keep their slot, so reinstalling restores the place. New apps go to the end.

## Row menu, moving and hiding rows

- **Hold OK** on a card of a content row opens a full-screen menu laid out like the app menu: "Danh sách", the row's title and its item count on the left; **Di chuyển danh sách**, **Ẩn danh sách này**, **Tùy chỉnh danh sách** on the right.
- **Di chuyển danh sách** enters row move mode on the card that was focused:
  - The row title gets "· Nhấn ▲ ▼ để đổi chỗ, OK để xong"; other rows dim to 35%.
  - Up/Down swap the row with its visible neighbor and save at once; moving past the apps row swaps with the row on its other side. Left and Right do nothing. OK (on release) or Back ends move mode.
- **Ẩn danh sách này** hides the row at once; focus lands on the row that takes its place.
- **"Tùy chỉnh danh sách"** (the button after the last row, or the menu item) opens a panel listing every content row, hidden ones included, in screen order. Each entry is a pill (title, "Đang hiện" or "Đã ẩn", check circle; OK toggles it) with a ▲ and ▼ arrow beside it that swap the row with its visible neighbour and save at once; an arrow with nothing to do (ends of the list, hidden rows) stays visible but takes no focus. The left column explains the keys: OK hides or shows, ▲▼ swap, Back returns. When the last move in a direction disables the arrow under the user's thumb, focus goes back to that row's pill instead of drifting to another row.
  - Panel buttons are plain Compose `combinedClickable` (like `FocusCard`), not tv-material `Surface`: Surface clicks OK on key-up even when it never saw the key-down, so a held OK that moves focus would click the row it lands on (verified in androidx.tv.material3 1.1.0 `HandleDPadEnterNode`, 2026-12-21).
- Row order and hidden rows are stored as row keys in `HomePrefs`. A channel row's key is its package plus the app's own channel id (`internal_provider_id`), else its name, never TvProvider's row id, so the choice survives an app re-creating its channels.

## Apps tab

A 4-column grid of 196 × 110 banners with names under them, titled "Ứng dụng của bạn", in the same order as the home row. Up from the first line goes to the "Ứng dụng" tab.

## Motion (`HomeMotion`)

| Motion | Duration |
|--------|----------|
| Focus scale, ring, title color, dim | 120 ms (`FocusMs`) |
| Row spacing, captions, app names, rows slide, hero fold | 260 ms (`RowsMs`) |
| Header text and nav fade | 280 ms (2 × `TextMs`) |
| Art cross-fade | 280 ms (`BackdropMs`) |

Easing is `cubic-bezier(0.2, 0, 0, 1)`.

Rules that keep motion smooth on TV hardware (numbers in `docs/workflows/build-and-device.md`, "Smoothness"):

- **Nothing animates while idle.** No slow art zoom, no marquee, no looping effect: an idle home draws zero frames. The carousel's cross-fade every 9 s is the only timed motion.
- **Read animated values in layout or draw, not in composition.** Heights and widths go through `animatedHeight` / `animatedWidth` (`HomeParts.kt`), alphas and offsets through `graphicsLayer { }` lambdas, so an animation relayouts or redraws one node instead of recomposing rows of cards.
- **One curve for everything that moves a row.** A row's place on screen is the column's slide plus the heights above it. Both use tween(260 ms, `Ease`) and restart together, so the sum is one eased move. A spring slide against tweened spacing made rows drift the wrong way before settling, which the owner saw as a bounce.
- **Never animate the size of a LazyRow's items.** Captions and app names are always laid out and only fade; the row's room grows outside the LazyRow (`revealHeight` on a wrapping `Box`, so the LazyRow keeps its measurement). Animating item heights measured every visible LazyRow again on each frame.
- **Static art is a cached layer.** The art box is one offscreen layer, so a settled picture is a single texture while rows slide. Its edges are drawn in the background color, not masked; the only mask is on the cover, a small layer drawn once per picture.
- **Nothing measured feeds back into composition** while rows slide (see Header states).

## Art rules

- Use only the art apps publish (`poster_art_uri`, `thumbnail_uri`) and app banners and icons from PackageManager.
- Round app icons are drawn from adaptive icon layers with 25% bleed and no mask. A legacy icon whose shape covers the circle inside it (a plain square, rounded square or round icon, such as YouTube's and Live TV's on the dev TV) is scaled until that circle fills the tile; any other legacy icon keeps an 18% margin on the neutral disc (`LaunchableAppsSource.roundIcon`, rule in `IconFit`).
- Never ship Google logos or images. Images in `demo/art/` are AI-generated stand-ins for the demo only (`demo/art/README.md`).
