# netsi

<p align="center">
  <img src="screenshot/icon.png" width="96" alt="netsi app icon">
</p>

<p align="center">
  <a href="https://github.com/ptc/netsi/actions/workflows/release.yml">
    <img src="https://github.com/ptc/netsi/actions/workflows/release.yml/badge.svg" alt="Release workflow status">
  </a>
  <a href="https://github.com/ptc/netsi/releases">
    <img src="https://img.shields.io/github/v/release/ptc/netsi" alt="Latest release">
  </a>
  <a href="https://github.com/ptc/netsi/blob/main/LICENSE">
    <img src="https://img.shields.io/github/license/ptc/netsi" alt="License">
  </a>
  <img src="https://img.shields.io/badge/API-26%2B-brightgreen.svg" alt="minSdk 26+">
</p>

A minimal **net speed indicator** for Android. netsi shows live how fast data is
currently being downloaded and uploaded – as an ongoing notification in the
notification drawer, optionally as a quick settings tile.

At a glance in the drawer: ↑ upload and ↓ download, stacked,
updated every 0.5 or 1 second.

## Screenshots

![netsi notification in the drawer, unit mode "both"](screenshot/notification-drawer.jpg)

## Features

- **Live display** of up- and download rate in the notification drawer (upload on top, download below)
- **Quick settings tile** with the current rate (optional, separately toggleable)
- **Configurable unit:** bytes/s, bits/s or both (combination in one row)
- **Table-like display:** dedicated fixed columns for byte and bit values (right-aligned,
  monospace, fixed field widths) – both values stay put and never shift each other
- **Live preview** at the top of the settings: current rate in the same format as the notification
- **Charging power display** (toggleable): third row in the notification and preview showing
  the battery-side power in watts – `⚡ +6.3 W` while charging, `⚡ -1.8 W` while discharging –
  plus a rolling 60-second average in a Ø column left of the current value.
  Both the power row and the Ø column have their own switches in the settings.
  Hidden automatically on devices without a current sensor
- **Dynamic status bar icon:** the arrows in the status bar become thicker as soon as data
  flows in that direction (from ~512 B/s, with hysteresis against flickering)
- **Configurable update interval:** 0.5 s or 1 s
- **Drawer notification and QS tile separately toggleable**
- **Energy efficient:** measurement only runs while the screen is on; on screen off the
  ticker pauses completely (no wake lock, no polling)
- **Minimal & Material:** slim settings screen following Material 3 guidelines
- **Private:** no internet permission, no data collection – measurement happens
  exclusively locally via `TrafficStats`
- **Bilingual:** English and German (follows the system language)

### The rows in the notification

```
↑     1.4 KB/s   11.2 kbit/s
↓     3.8 KB/s   31.4 kbit/s
⚡   Ø +5.2 W    +6.3 W
      average    current
```

- **↑ / ↓:** up- and download rate – in unit mode "both" each value has its own fixed
  column (bytes left, bits right), in single-unit modes one column spans the row
- **⚡ row (optional):** battery-side power in watts – `+` = charging, `−` = discharging;
  `Ø` = rolling 60-second average, right value = current power. The row and the Ø column
  have separate switches in the settings; the row hides itself on devices without a
  current sensor

## Requirements

- **JDK 17 or 21** – `build.sh` respects `JAVA_HOME`; on macOS it falls back to the
  JetBrains Runtime bundled with Android Studio, otherwise to `java` from `PATH`
- **Android SDK** with platform API 35 – set `sdk.dir` in `local.properties`
  (e.g. `sdk.dir=/Users/you/Library/Android/sdk`)
- Build entirely from the **command line** with the Gradle wrapper (Gradle 8.9) –
  Android Studio is not required

## Build

```bash
# Set the SDK path once
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties

# Debug APK
./build.sh assembleDebug

# Unit tests
./build.sh testDebugUnitTest

# Lint
./build.sh lintDebug

# Release APK (signed, R8-optimized, ~2 MB)
./build.sh assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk

# Install on a connected device/emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`./build.sh` forwards all arguments to `./gradlew` – `./build.sh installDebug`,
`./build.sh clean` etc. work too.

**Release signing:** the release build is signed with a keystore. Create your own
(e.g. `keytool -genkeypair -keystore my-release.keystore -alias netsi -keyalg RSA -keysize 2048 -validity 10000`)
and add the following to `local.properties` (gitignored):

```
netsi.keystore=/absolute/path/to/my-release.keystore
netsi.key.alias=netsi
netsi.store.password=...
netsi.key.password=...
```

Without these entries the release APK is built unsigned. When switching from a debug
to a release version, uninstall the app first (`adb uninstall org.netsi.app`) – the
signatures differ and the app settings are lost.

The detailed implementation status and the individual work steps are documented in
[PLAN.md](PLAN.md).

## Releases (GitHub Actions)

Pushing a version tag (`vMAJOR.MINOR.PATCH`, e.g. `v1.0.0`) triggers
[.github/workflows/release.yml](.github/workflows/release.yml): GitHub builds the
signed release APK and attaches it to a new GitHub release. Version name and code are
derived from the tag (`1.2.3` → versionName `1.2.3`, versionCode `10203`).

Required repository secrets (**Settings → Secrets and variables → Actions**):

| Secret | Content |
|---|---|
| `KEYSTORE_BASE64` | base64 of your release keystore – macOS: `base64 -i my-release.keystore \| pbcopy`, then paste into the secret field |
| `KEYSTORE_PASSWORD` | keystore password (from your `local.properties`) |
| `KEY_ALIAS` | key alias (e.g. `netsi`) |
| `KEY_PASSWORD` | key password (from your `local.properties`) |

```bash
git tag v1.0.0
git push origin v1.0.0
```

## Usage

1. Open the app and switch on **"Enable netsi"**.
2. On Android 13+ grant the notification permission.
3. The speed appears in the notification drawer from now on (while the screen is on).
4. Optional: add the **QS tile** once via the pencil icon in Quick Settings – Android
   does not allow apps to place tiles programmatically.
5. In the settings, interval, unit (bytes/s, bits/s, both), drawer notification, tile,
   charging power and the Ø average can be configured independently;
   **"Enable netsi"** switches everything centrally.

## Architecture (overview)

| Component | Task |
|---|---|
| `SettingsActivity` | Material 3 settings screen with live preview, SharedPreferences, starts/stops the service |
| `SpeedService` | Foreground service; measures TrafficStats deltas at the configured interval, pauses on screen off |
| `SpeedNotification` | Ongoing notification with RemoteViews layout (↑ upload / ↓ download with fixed value columns, optional ⚡ battery row with Ø average) |
| `NetsiTileService` | Quick settings tile with current rate (updates only while the shade is open) |
| `SpeedMeter` / `SpeedFormatter` | Delta measurement via `TrafficStats`, formatting in B/s, KB/s, MB/s, bit/s, kbit/s, Mbit/s, W with fixed field widths |
| `BatteryPowerSampler` / `PowerAverage` | Battery current × voltage → watts (battery-side estimate) and rolling 60-second average of signed power |

Details and recorded decisions: [PLAN.md](PLAN.md).

## Notes & limits

- **Position in the shade:** Android leaves the sorting of notifications to the system.
  netsi is optimized for a front position as `ongoing` with high priority, but there is
  no guarantee for position 1 (e.g. calls take precedence).
- **Status bar:** text or numbers directly in the status bar are not possible on stock
  Android – the system only provides icon slots there. The netsi icon appears there,
  whose arrows become thicker during active traffic; the rates are shown in the drawer
  or QS tile.
- **Screen off:** to run as a foreground service, netsi shows a minimal, silent
  notification without speed display when the screen is off; nothing is measured in
  this phase.
- **Charging power:** measured battery-side (current × voltage), not at the USB input –
  the actual charger wattage and fast-charging negotiation are not exposed by the public
  Android API. Values are estimates and device-dependent; on devices without a current
  sensor the row stays hidden.

## Privacy

netsi has no `INTERNET` permission. All measurements stay on the device.

## License

MIT – see [LICENSE](LICENSE).

## Documentation languages

[English](README.md) · [Deutsch](README.de.md)
