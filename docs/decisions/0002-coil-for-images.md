# ADR 0002: Load images with Coil 2, capped by display size

> **Status:** Accepted, 2026-12-13
> **Read when:** you change how posters, thumbnails or backdrops load, or someone proposes another image library.

## Context

Milestone 1 shows the art apps publish in TvProvider (`poster_art_uri`, `thumbnail_uri`): on the dev TV, `https` URLs from YouTube and one other app. Images are the largest RAM cost on a home screen, and the target TVs have about 2 GB (`docs/workflows/build-and-device.md`, "Memory").

Options:

1. **Coil 2.7** (`io.coil-kt:coil-compose`). Kotlin-first, Compose `AsyncImage`, memory and disk caches with explicit caps, downsampling to the requested size, hardware bitmaps on API 26+.
2. **Coil 3.** Same design, multiplatform. Needs a separate network module. Nothing in it matters for an Android-only launcher today.
3. **Glide.** Mature, but View-first; its Compose integration is still a separate, less mature artifact.
4. **A hand-written loader.** Small, but we would re-create caching, request de-duplication and lifecycle handling.

## Decision

Use **Coil 2.7.0** (option 1). The same version is already in use by our other Android apps, so the shared Gradle cache and team knowledge carry over.

Caps, set in `MHomeApp`:

| Cache | Cap | Why |
|-------|-----|-----|
| Memory | 15% of the app's memory class (about 29 MB on the dev TV, class 192 MB) | Holds every visible card plus a few backdrops |
| Disk | 64 MB in `cacheDir/images` | Rows survive restarts without re-downloading |
| HTTP cache headers | Ignored | Apps republish rows often but rarely change the image behind a URL |

Decode sizes, set in `ui/image/HomeImages.kt`:

- Cards decode at their on-screen size (Coil reads the layout constraints).
- The header art decodes at most **1280 × 720** (3.7 MB instead of 8.3 MB at 1080p). Its box is 1380 × 776 px on a 1080p TV and fades out on two sides, so the loss is not visible.
- Square or poster art used as a backdrop decodes tiny, then a CPU box blur runs once on a **24 px** wide bitmap. Scaling that up is far cheaper than a live `RenderEffect` blur on a TV GPU.

## Consequences

- **Good:** one dependency covers network, caching and Compose. OkHttp comes with it.
- **Good:** a preload and the on-screen request share one builder, so the hero can wait for its art (up to 600 ms) and then hit the memory cache.
- **Cost:** the app now needs `INTERNET`. The only traffic is the image URIs installed apps published (AGENTS.md, non-negotiable 2).
- **Cost:** cleartext `http://` art is blocked by the platform default. No app on the dev TV publishes `http://` art; revisit if one does.
- **Revisit** if a release build's PSS while browsing all rows exceeds the stock launcher's at the same moment. Lower the memory share before switching libraries.
