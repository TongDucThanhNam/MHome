# Home takeover: making the Home button open MHome

> **Read when:** you work on becoming the default home, the Home button, onboarding instructions, or recovery from a broken home screen.
> **Skip if:** you are building UI. MHome also opens from the stock launcher's app list.
> **Verified:** 2026-12-13 on a Xiaomi MiTV-MZTU0 (Google TV, Android 14). Option A failed; Option B verified including reboot survival. The Android TV variant of Option B verified 2026-12-21 on the emulator (API 36); replacing the role-holding build verified 2026-12-21 on the dev TV.

## TL;DR

- Installing MHome **does not** change the Home button. Google TV has no default-launcher picker in Settings, and no chooser appeared.
- launcherx holds the `android.app.role.HOME` role and has the highest HOME intent priority.
- Every takeover path needs ADB or an accessibility service. That friction is the biggest product risk (`docs/product/vision.md`).
- Rule: **write down the undo before you run the do.** Never leave the TV with no working home.

## HOME candidates on the dev TV

From `cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME`:

| Priority | Activity | Role |
|---------:|----------|------|
| 2 | `com.google.android.apps.tv.launcherx/.home.HomeActivity` | Google TV home and current role holder |
| 1 | `com.google.android.tungsten.setupwraith/.RecoveryActivity` | Setup or recovery screen; takes over if launcherx is gone |
| 0 | `com.eragear.mhome/.HomeActivity` | Us |
| -1000 | `com.android.tv.settings/.system.FallbackHome` | System last resort (blank) |

launcherx also ships `.home.VanillaModeHomeActivity`, which is Google TV's "Apps only mode". That mode is not a third-party option.

## Options, from gentlest to strongest

### A. Assign the HOME role via ADB (verified 2026-12-13: FAILED on MiTV-MZTU0)

```bash
adb -s <TV_IP>:5555 shell cmd role add-role-holder --user 0 android.app.role.HOME com.eragear.mhome
# Undo:
adb -s <TV_IP>:5555 shell cmd role add-role-holder --user 0 android.app.role.HOME com.google.android.apps.tv.launcherx
```

Tested 2026-12-13 on Xiaomi MiTV-MZTU0 (Android 14): cmd role get-role-holders --user 0 android.app.role.HOME returned com.eragear.mhome, but pressing KEYCODE_HOME still opened com.google.android.apps.tv.launcherx/.home.HomeActivity. Google TV ignores the role change while launcherx is enabled. Also tested 2026-12-13 on Android TV Emulator (API 36, com.google.android.tvlauncher priority=2): both cmd role add-role-holder and cmd package set-home-activity returned Success yet KEYCODE_HOME still opened com.google.android.tvlauncher/.MainActivity.

### B. Disable launcherx (applied 2026-12-13 on MiTV-MZTU0)

Disabling launcherx alone would let setupwraith's RecoveryActivity (priority 1) take Home, so both usually get disabled:

```bash
adb -s <TV_IP>:5555 shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
adb -s <TV_IP>:5555 shell pm disable-user --user 0 com.google.android.tungsten.setupwraith
# Undo (run both):
adb -s <TV_IP>:5555 shell pm enable com.google.android.apps.tv.launcherx
adb -s <TV_IP>:5555 shell pm enable com.google.android.tungsten.setupwraith
```

Observed on Xiaomi MiTV-MZTU0 (Android 14, 2026-12-13) after disabling both packages:

- **Home button:** `KEYCODE_HOME` from Settings returns straight to `com.eragear.mhome/.HomeActivity` (Activity #0, priority 0).
- **RAM saved:** `launcherx` (~96 MB PSS) and `launcherx:coreservices` (~28 MB PSS) no longer run (`No process found`), freeing ~124 MB PSS on a 1.8 GB TV.
- **Settings app:** `ACTION_SETTINGS` opens `com.android.tv.settings/.MainSettings` normally.
- **Side effect #1 (Wi-Fi forgotten once):** disabling `com.google.android.tungsten.setupwraith` caused the Wi-Fi network originally added during initial TV setup to be forgotten. Reconnecting once in TV Settings (`com.android.tv.settings`) fixes it permanently.
- **Side effect #2 (OEM remote app hotkeys):** on Xiaomi Google TV, `mitv.service` delegates physical remote app buttons (Netflix `#193`, Prime Video `#194`, YouTube, etc.) to `launcherx` (`startActivityLauncherX`). With `launcherx` disabled, those buttons stop working unless intercepted by `RemoteButtonService` (`Gán nút điều khiển` in MHome).
- **Reboot survival (verified 2026-12-13):** after db reboot, Wi-Fi stayed connected, the TV booted straight into com.eragear.mhome/.HomeActivity (59.8 MB PSS), launcherx and :coreservices stayed absent, and both YouTubeSessionService (ytListener=true) and RemoteButtonService auto-rebound.
- **Still unverified:** Voice search/Assistant from the physical remote, and behavior after an OTA or launcherx update.

**On Android TV (verified 2026-12-21 on the Android TV emulator, API 36):** the stock launcher is `com.google.android.tvlauncher` (HOME priority 2) and there is no second package to disable:

```bash
adb -s <TV_IP>:5555 shell pm disable-user --user 0 com.google.android.tvlauncher
# Undo:
adb -s <TV_IP>:5555 shell pm enable com.google.android.tvlauncher
```

After it, `KEYCODE_HOME` opened `com.eragear.mhome/.HomeActivity`, and `cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME` listed only MHome (priority 0) and `FallbackHome`. The undo was not exercised there; run it once before relying on it.

### Replacing a build that holds the Home role (verified 2026-12-21 on MiTV-MZTU0)

An earlier build of MHome under another package name was the role holder and had to go. Two things bite:

- **Uninstalling it does not pass the role on.** After `pm uninstall`, `cmd role get-role-holders --user 0 android.app.role.HOME` kept naming the removed package. Running option A's command again for `com.eragear.mhome` returned `Success`, and `KEYCODE_HOME` opened MHome. Order that worked: install MHome and grant its permissions first, uninstall the old package, then re-run the role command.
- **A TV can have more than one user** (`pm list users`). `pm uninstall --user 0 <package>` leaves it installed for the others; only the plain `pm uninstall <package>` removes it everywhere.
- **Settings of the old build do not carry over.** Row order, hidden rows and remote-key mappings live in that package's private data. The accessibility setting and the notification listener have to point at MHome too (`cmd notification allow_listener ...`, `settings put secure enabled_accessibility_services ...`).

### C. Accessibility service that catches Home (last resort)

This is Projectivy's approach. A Google TV update blocked that override on some devices, and Play policy restricts accessibility use. Only consider it if A and B fail, and write an ADR first.

## Recovery

- **Home lands on a blank screen:** that is FallbackHome. Connect ADB and run the undo commands above.
- **ADB over network is off and the home is broken:** open Settings via the remote's settings key if one exists, or factory reset as a last resort. This is why option B must never ship without a tested recovery path.
- **Back on the home screen:** `HomeActivity` consumes Back only when it was started with `CATEGORY_HOME`. Otherwise Back behaves like a normal app.

## Sources

- Google TV update blocking Projectivy's Home override: <https://www.androidauthority.com/google-tv-update-blocks-projectivy-override-3649445>
- XDA: replacing the Google TV launcher: <https://www.xda-developers.com/google-tv-bloated-replaced-custom-launcher-actually-works/>
