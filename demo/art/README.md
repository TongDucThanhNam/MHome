# Demo art

> **Read when:** you add a card to the demo, replace an image, or wonder where these files came from.
> **Skip if:** you work on the Android app. It shows only the art that installed apps publish.
> **Verified:** 2026-12-13.

## TL;DR

- Every image here is **AI-generated** stand-in art for `poster_art_uri` / `thumbnail_uri`. None of it shows real titles, people or logos.
- Made with `emc` through Google Flow, model **Nano Banana 3**, on 2026-12-13. Prompts are in `prompts.json`.
- These are demo placeholders only. Never ship them in the APK (non-negotiable 3: MHome shows what installed apps publish).

## Files

| Pattern | Size | Used for |
|---------|------|----------|
| `<title>-wide.webp` | 1920 × 1080 | Hero backdrop (16:9 `thumbnail_uri`, or `poster_art_uri` for clips and Watch Next) |
| `<title>-wide.sm.webp` | 640 × 360 | The same art on 16:9 cards. Stands in for the image loader capping decode size |
| `<title>-poster.webp` | 400 × 600 | 2:3 poster cards (`ASPECT_RATIO_MOVIE_POSTER`) |
| `<title>-square.webp` | 480 × 480 | 1:1 playlist cards, and the blurred backdrop plus cover in the hero |
| `ambient-wide.webp` | 1920 × 1080 | Backdrop for apps that publish nothing and for "Thêm ứng dụng" |

## Regenerating

1. Generate one image per `prompts.json` item. The full prompt is `prompt` + the hint for its `kind` (`wideHint`, `posterHint`, `squareHint`; none for `ambient`) + `suffix`:

   ```bash
   emc generate --kind image --provider flow --google-surface flow --model nano-banana-3 \
     --ratio <ratio> --resolution 2K --thinking-level medium --design off --prompt "<full prompt>"
   ```

   Use `2K` for `wide` and `ambient`, and `1K` for posters and squares. Download each output as `<id>.png` into one folder with `emc providers.jobs.download`.
2. Run `python process.py <png-folder> demo/art`. Flow stamps a small sparkle near the bottom-right corner. The script crops that strip off, so 16:9 art loses its right edge and posters and squares lose their bottom edge. It also converts posters from 3:4 to 2:3 and writes WebP at the sizes above.
3. Open `demo/index.html` and check the hero and the cards.
