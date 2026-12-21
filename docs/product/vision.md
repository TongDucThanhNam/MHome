# Vision

> **Read when:** you need the "why", the target user, non-goals, or how MHome differs from other launchers. Also read it before proposing a feature that might not belong.
> **Skip if:** you have a concrete task with clear acceptance criteria.
> **Verified:** 2026-12-13.

## TL;DR

Google TV looks great but serves Google's priorities: promoted rental rows, partner apps, and a home that ignores what non-partner apps publish. MHome keeps the polished, content-first look and drops that agenda. It shows **your** apps and **their** content, through the open Android TV standard.

## The problem

On a stock Google TV (observed on the dev TV, 2026-12):

- **Ads in the main rows:** the home is full of promoted content, such as "Thuê phim" rentals and partner services like iQIYI. Uninstalling apps doesn't remove it, because the launcher itself serves it.
- **Hidden channels:** channels that apps publish through the standard API (YouTube and other installed apps) never appear.
- **Partners-only "Continue watching":** the row only accepts apps onboarded into Google's invite-only Engage program. A small app's Watch Next entries are filtered out.

Existing replacement launchers either look dated next to Google TV, or their claims of standard-data support are unverified.

## Who it's for

People who like the Google TV look but want a home screen that's theirs: no ads, their apps, their content.

The first user is the project owner, on a 2 GB Xiaomi Google TV. If it isn't good enough to be their daily home screen, it isn't ready for anyone else.

## Principles

1. **The user's apps first.** Apps and what they publish lead the screen. Nothing sponsored, ever.
2. **Open standard over private deals.** Read TvProvider like any Android TV launcher should (ADR 0001).
3. **Polish is a feature.** The hero backdrop, focus motion and typography should feel as premium as the stock launcher.
4. **Light and fast.** Use no more RAM than the stock launcher, and get to home quickly after pressing Home.
5. **Reversible.** Taking over Home is always explained and always undoable.

## Non-goals

- **No catalogs:** no content aggregation, search across services, or a recommendation engine of our own.
- **No content sources:** no streaming or bundled sources; catalog or streaming features belong in separate, dedicated apps.
- **No accounts or cloud:** no sign-in, sync, analytics or crash reporting to third parties.
- **No phone companion:** no phone remote or casting features.

## Landscape

Notes from 2026-12; re-check before any release decision.

| Launcher | What it does well | Why we still build MHome |
|----------|-------------------|------------------------------|
| Projectivy | Powerful, free, reads channels and Watch Next | The owner finds it visually dated |
| TS Launcher TV | Many layouts, including Google-TV-like ones; claims Watch Next support | Claims come from its own developer; unverified |
| FLauncher | Open source, minimal | App grid only; no updates since 2023 |
| Kyu / AT4K | Suggested by XDA as Google TV replacements | Channel and Watch Next support unverified |

**The gap:** polish on the level of Google TV, combined with standard channel and Watch Next support and no ads.

## Biggest risks

1. **Home takeover friction.** Google TV has no launcher picker, and every path needs ADB or accessibility (`docs/platform/home-takeover.md`). A beautiful launcher that is hard to set as default only reaches technical users.
2. **Shrinking data.** The legacy Watch Next API loses support in the second half of 2027, and many big apps publish only through Engage, which we can't read.
3. **Platform tightening.** Google already blocked one takeover method on some devices.
4. **Image memory on 2 GB TVs.** This is the hardest engineering constraint for the hero backdrop.
