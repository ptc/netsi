# netsi – implementation plan

Net speed indicator for Android: minimal app that shows the current down- and upload
rate stacked on top of each other as an ongoing notification in the notification drawer.
Built entirely from the command line with Gradle (no Android Studio).

## Decisions agreed with the user

- **Display:** speed display in the notification drawer (ongoing notification, two rows:
  upload / download stacked). Text directly in the status bar is not possible on stock
  Android – only the app icon appears there.
- **Additional display:** quick settings tile (QS tile) showing the current rate.
  Drawer notification and QS tile are **separately toggleable**.
- **Update interval:** 0.5 s or 1 s, configurable in the settings.
- **Energy:** measurement only while the display is on (screen on/off handling in the service).
- **SDK path:** `~/Library/Android/sdk` (entered in `local.properties`).
- **JDK:** JetBrains Runtime (JDK 21) from Android Studio, set via `build.sh`.

## Technical facts

| Item | Decision |
|---|---|
| App name | netsi |
| Package | `org.netsi.app` |
| Language | Kotlin |
| minSdk / targetSdk / compileSdk | 26 / 35 / 35 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin | 2.0.21 |
| Gradle | 8.9 (wrapper, build via `./build.sh`) |
| JDK | 21 (JetBrains Runtime from Android Studio, via `build.sh`) |
| UI | Material Components (views + XML, Material 3 theme), no Compose – slim and minimal |
| Persistence | SharedPreferences (settings-side, no extra dependency) |
| Measurement | `android.net.TrafficStats` (delta of Rx/Tx bytes per interval, no permission needed) |
| License | MIT |
| Languages | English (default) + German (`values-de`) |

## Planned architecture

```
SettingsActivity (Material 3, with live preview)
   │  starts/stops, configures
   ▼
SpeedService (foreground service, type "specialUse")
   ├── TrafficStats delta measurement at the configured interval (500/1000 ms)
   ├── BroadcastReceiver for SCREEN_ON / SCREEN_OFF
   │      └── screen OFF → ticker pauses, only minimal silent notification
   │      └── screen ON  → ticker runs, speed notification is posted
   ├── SpeedNotification (RemoteViews layout, 2 rows: ↑ upload / ↓ download,
   │      two fixed value columns for byte and bit values)
   └── NetsiTileService (QS tile, shows current rate while the shade is open)
```

**Important system limitations (consciously accepted):**
- **Position 1 in the notification shade cannot be guaranteed.** The system sorts
  itself. Best effort: `ongoing`, `setShowWhen(false)`, category `SERVICE`, sort key,
  channel with high importance. Call/media notifications can still rank ahead.
- **Apps cannot add QS tiles programmatically.** The user adds the tile once themselves
  via the pencil icon in Quick Settings; the in-app setting toggles the tile's function.
- **A foreground service needs a notification even with the display off.** On screen OFF
  a minimal, silent notification without speed display is shown; the actual measurement
  (ticker) pauses completely – that is the energy-saving state.
- **Text/numbers in the status bar are impossible on stock Android** (system only
  provides icon slots). Instead, the status bar icon's arrows become thicker during
  active traffic (from ~512 B/s, hysteresis at 256 B/s).

## Implementation steps

### 1. Project scaffold & build setup ✅
- [x] `settings.gradle.kts`, `build.gradle.kts` (root), `gradle.properties`
- [x] `app/build.gradle.kts` (AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, minSdk 26, Material Components)
- [x] Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar` loaded via GitHub connector, `gradle-wrapper.properties` → Gradle 8.9)
- [x] `local.properties` with `sdk.dir=/Users/ptc/Library/Android/sdk` (gitignored)
- [x] `JAVA_HOME` solved via `build.sh`: JetBrains Runtime (JDK 21.0.8) from Android Studio; later made portable (respects `JAVA_HOME`, fallbacks)
- [x] `.gitignore` (build/, .gradle/, local.properties, *.keystore)
- [x] First build: `./build.sh tasks` → BUILD SUCCESSFUL (SDK is found)

### 2. Manifest & permissions ✅
- [x] `AndroidManifest.xml` with SettingsActivity, SpeedService, NetsiTileService
- [x] Permissions: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`
      (incl. `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`)
- [x] **No** `INTERNET` permission (app transmits nothing)

### 3. SettingsActivity (Material 3) ✅
- [x] Layout: switch "Enable netsi", interval selection (0.5 s / 1 s), unit selection
      (bytes/s, bits/s, both), switches for drawer notification and QS tile
- [x] SharedPreferences persistence of all settings (`Settings.kt`)
- [x] Material 3 theme (`Theme.Material3.DayNight.NoActionBar`), minimal screen
- [x] Runtime request for `POST_NOTIFICATIONS` (Android 13+) when enabling, with toast on denial
- [x] Live preview card at the top: current rate in notification format (own SpeedMeter,
      500 ms, only while settings are open)

### 4. SpeedService (measurement & screen handling) ✅
- [x] Foreground service with type `specialUse`
- [x] TrafficStats delta calculation (total Rx/Tx) at the configured interval (`SpeedMeter.kt`)
- [x] Screen on/off receiver: ticker pauses on screen OFF, runs on screen ON
- [x] Start/stop from the settings; keeps running in the background afterwards (START_STICKY)
- [x] Rate formatting (B/s, KB/s, MB/s, bit/s, kbit/s, Mbit/s – `SpeedFormatter.kt`, fixed field widths)
- [x] Dynamic status bar icon: four variants (both thin / down thick / up thick / both thick),
      hysteresis 512/256 B/s

### 5. Speed notification (drawer) ✅
- [x] Notification channels (speed: IMPORTANCE_LOW, status: IMPORTANCE_MIN; no sound, no vibration)
- [x] Custom RemoteViews layout: two rows (upload above download), each with a fixed arrow
      column and two fixed value columns (byte left, bit right; weights 4:5, right-aligned,
      monospace) – `notification_speed.xml`
- [x] `ongoing`, `setShowWhen(false)`, category SERVICE, sort key "0" (best-effort front position)
- [x] Separately toggleable (then display runs only via QS tile, minimal FGS hint remains)
- [x] In single-unit modes the unused column is hidden via `setViewVisibility(GONE)`

### 6. Quick settings tile ✅
- [x] `NetsiTileService` with current rate (subtitle from API 29, label below)
- [x] Active/inactive state depending on settings
- [x] Updates only while the quick settings shade is open (onStart/StopListening)
- [x] Hint in app and README: tile must be added manually once

### 7. Icons & resources ✅
- [x] Adaptive app icon (foreground: netsi arrows, incl. monochrome for Android 13 themed icons),
      dark background (#1F1F1F)
- [x] Notification small icons (monochrome, down arrow above up arrow; thick variants)
- [x] Strings bilingual (English default + `values-de`), themes, colors (Material 3,
      day/night for notification text)

### 8. Build, installation & test ✅
- [x] `./build.sh assembleDebug` successful (APK: `app/build/outputs/apk/debug/app-debug.apk`)
- [x] `./build.sh lintDebug` without errors (remaining warnings: see below)
- [x] **Release build set up:** `./build.sh assembleRelease` → signed, R8-optimized
      `app-release.apk` (~2 MB); own keystore `netsi-release.keystore` + credentials in
      `local.properties` (both gitignored), signature verified with `apksigner verify`
- [x] Installation via `adb install` on connected device (RZGLB14G50A) – success
- [x] Functional test of basic functions confirmed by the user ("works")
- [x] Unit tests for `SpeedFormatter` (fixed field widths, unit conversion) via
      `./build.sh testDebugUnitTest`

### 9. Polish & docs ✅
- [x] Lint pass, critical findings fixed (deprecated onClick, SuppressLint, monochrome icon);
      unused ConstraintLayout dependency removed
- [x] Resource behavior checked (no wake lock, no polling on screen OFF, tile polls only
      while shade is open)
- [x] Empty `if (!granted)` block replaced with a toast (`SettingsActivity`)
- [x] README.md and PLAN.md in English, code comments in English, app strings bilingual
- [x] LICENSE (MIT) added
- [x] Screenshot of the notification integrated (`screenshot/notification-drawer.jpg`)
- [x] `build.sh` made portable (respects `JAVA_HOME`, fallbacks)

### 10. CI: release build on version tag (GitHub Actions) ✅
- [x] Workflow `.github/workflows/release.yml`: on tag `v*` → JDK 21 + Android SDK →
      signed release build → GitHub release with APK attached
- [x] Version derived from the tag via `-PversionName`/`-PversionCode`
      (`app/build.gradle.kts`); verified locally (tag 1.2.3 → versionCode 10203)
- [x] Signing via GitHub secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
      `KEY_PASSWORD`); the keystore only exists inside the secrets store on CI
- [x] Workflow YAML syntax-checked; setup documented in README (en/de)
- [x] Build badges in README (en/de): workflow status, latest release, license, API level

### 12. Charging power display (toggleable) ✅
- [x] `BatteryPowerSampler`: battery current (µA via `BATTERY_PROPERTY_CURRENT_NOW`) ×
      voltage (mV from sticky `ACTION_BATTERY_CHANGED`) → watts; direction taken from the
      battery status (robust against device-specific sign conventions); devices without a
      current sensor (Int.MIN_VALUE) are flagged as unsupported
- [x] Third row in notification and settings preview (⚡ bolt column, monospace, fixed
      8-char field, `+` charging / `−` discharging); auto-hidden when disabled or unsupported
- [x] Settings switch "Show charging power" (default on), persisted via `Settings.kt`
- [x] Unit test for `formatPower` (fixed width + direction sign); build/lint/tests green (6/6)
- [x] Documented in README (en/de) incl. battery-side-estimate caveat
- [x] Rolling 60-second average of signed power (`PowerAverage`, sample-count weighted),
      shown as Ø column (weight 4) left of the current value (weight 5) in the battery row –
      notification and preview; `PowerAverageTest` + `formatAvgPower` test (10/10 tests green)
- [x] Ø column separately toggleable ("Show average" switch, default on); when off, the
      current value expands to the full row width (GONE column pattern like bytes/bits)

**Known, accepted lint warnings:**
- `OldTargetApi`: targetSdk 35, latest available is 36 (compileSdk 35 installed).
- `GradleDependency`: newer versions of core-ktx/appcompat/material available;
  the pinned versions are stable and compatible – deliberately not chased.
- `DataExtractionRules`: `allowBackup="false"` is functionally sufficient.
- `ObsoleteSdkInt`: `mipmap-anydpi-v26` is required by AAPT2 for `<adaptive-icon>`.

## Rework after the first device test ✅
- [x] Order swapped: **upload on top, download below** (notification layout and QS tile)
- [x] **Unit configurable:** bytes/s, bits/s or both – new radio group "Unit" in the
      settings (`UnitMode` in `SpeedFormatter.kt`, persistence in `Settings.kt`);
      bits by decimal convention (1 kbit = 1000 bit), bytes by binary convention (1 KB = 1024 B)
- [x] **App icon darker:** background changed from blue (#0B57D0) to dark gray (#1F1F1F)
      (status bar/tile icons are alpha masks tinted by the system – not freely chooseable)
- [x] **Stable number positions:** real two-column layout – byte value and bit value each
      get their **own TextView column** (byte left, bit right, weight 4:5, both right-aligned,
      monospace, fixed field widths: bytes 12 chars, bits 15 chars – verified computationally
      for 0 to 2 GB/s). Column boundaries are fixed by the layout, values cannot shift
      each other anymore. Same layout in the settings live preview.
- [x] **Dynamic status bar icon:** four icon variants; an arrow becomes thicker as soon as
      data flows in that direction (512 B/s on / 256 B/s off – hysteresis against flickering).
      Numbers directly in the status bar remain impossible on stock Android – the thicker
      arrows are the feasible substitute.
- [x] Rebuilds + lint error-free, updates installed on the device via `adb install -r`

## Resolved clarifications / remaining risks

1. **JDK – solved:** only Java 25 is installed on the system; `build.sh` sets JAVA_HOME
   to the JetBrains Runtime (JDK 21.0.8) from Android Studio, with portable fallbacks.
2. **SDK access – solved:** the Gradle process accesses `~/Library/Android/sdk` without
   problems (proof: successful builds). Direct file access of the agent outside the
   project folder remains restricted.
3. **Wrapper download – solved:** `curl` is denylisted; the wrapper files were loaded
   via the GitHub connector instead (gradle/gradle, tag v8.9.0).
4. **Position 1 in the shade:** still not guaranteeable (system sorts itself), best effort only.
5. **Release signing:** keystore and credentials are machine-local (gitignored); other
   users create their own keystore as described in the README.
