# ADR 0001: Read standard TvProvider data, not a private plugin protocol

> **Status:** Accepted, 2026-12-13
> **Read when:** someone proposes a custom integration (plugin, AIDL service, broadcast, per-app SDK) for showing app content on the home screen.

## Context

Google TV's launcher (`com.google.android.apps.tv.launcherx`) shows its own promoted content. It ignores the preview channels apps publish and only shows "Continue watching" for apps onboarded through Google's invite-only Engage program. Apps that follow the public Android TV contract still write to TvProvider; on Google TV that data just never appears.

Two options for getting app content onto MHome:

1. **Private plugin protocol.** Installed apps implement an MHome-specific private interface.
2. **Standard TvProvider.** Read the channels, preview programs and Watch Next rows apps already publish through `android.media.tv.TvContract`.

## Decision

Use the standard TvProvider data only (option 2).

The owner's reasoning: use the shared standard, the one Google TV deliberately skips in favor of ads, so every well-behaved TV app works on day one with no changes on its side.

## Evidence it works

On a Xiaomi Google TV (Android 14), a non-system app holding `READ_TV_LISTINGS` read 4 preview channels, 27 programs and 1 Watch Next row published by YouTube and one other app on the device. Details are in `docs/platform/tvprovider.md`.

## Consequences

- **Good:** zero integration work for app developers, and no lock-in. Installed apps keep publishing exactly as they would for any Android TV launcher.
- **Good:** no IPC surface of our own to secure or version.
- **Cost:** we only see what apps publish. Many apps (Netflix, for example) skip channels on Google TV because they use Engage instead, and Engage data lives in Google Play services where third parties cannot read it.
- **Cost:** the user must grant `READ_TV_LISTINGS` (a runtime permission), and we cannot see rows an app marks `searchable = 0`.
- **Risk:** Google ends support for the legacy Watch Next API in the second half of 2027. If apps stop writing it, "Continue watching" shrinks. We accept this and do not invent a replacement protocol. If it happens, revisit with a new ADR.
