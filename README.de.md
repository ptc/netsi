# netsi

<p align="center">
  <img src="screenshot/icon.png" width="96" alt="netsi App-Icon">
</p>

<p align="center">
  <a href="https://github.com/ptc/netsi/actions/workflows/release.yml">
    <img src="https://github.com/ptc/netsi/actions/workflows/release.yml/badge.svg" alt="Status des Release-Workflows">
  </a>
  <a href="https://github.com/ptc/netsi/releases">
    <img src="https://img.shields.io/github/v/release/ptc/netsi" alt="Neuestes Release">
  </a>
  <a href="https://github.com/ptc/netsi/blob/main/LICENSE">
    <img src="https://img.shields.io/github/license/ptc/netsi" alt="Lizenz">
  </a>
  <img src="https://img.shields.io/badge/API-26%2B-brightgreen.svg" alt="minSdk 26+">
</p>

Minimaler **Net Speed Indicator** für Android. Netsi zeigt live, mit welcher
Geschwindigkeit gerade Daten herunter- und hochgeladen werden – als
Ongoing-Notification im Notification-Drawer, optional als Quick-Settings-Tile.

Im Drawer auf einen Blick: ↑ Upload und ↓ Download, übereinander,
aktualisiert alle 0,5 oder 1 Sekunde.

## Screenshots

![netsi Notification im Drawer, Einheiten-Modus „Beides“](screenshot/notification-drawer.jpg)

## Features

- **Live-Anzeige** der Up- und Download-Rate im Notification-Drawer (Upload oben, Download unten)
- **Quick-Settings-Tile** mit der aktuellen Rate (optional, separat schaltbar)
- **Einheit konfigurierbar:** Byte/s, Bit/s oder beides (Kombination in einer Zeile)
- **Tabellenartige Anzeige:** eigene feste Spalten für Byte- und Bit-Wert (rechtsbündig,
  Monospace, feste Feldbreiten) – beide Werte stehen fest und verschieben einander nicht
- **Live-Vorschau** ganz oben in den Einstellungen: aktuelle Rate im gleichen Format
  wie die Notification
- **Ladeleistungs-Anzeige** (abschaltbar): dritte Zeile in Notification und Vorschau mit
  der akku-seitigen Leistung in Watt – `⚡ +6,3 W` beim Laden, `⚡ -1,8 W` beim Entladen –
  sowie ein rollierender 60-Sekunden-Durchschnitt in einer Ø-Spalte links vom aktuellen Wert.
  Sowohl die Leistungs-Zeile als auch die Ø-Spalte haben eigene Schalter in den Einstellungen.
  Auf Geräten ohne Stromsensor wird die Zeile automatisch ausgeblendet
- **Dynamisches Statusbar-Icon:** die Pfeile in der Statusbar werden dicker, sobald in die
  Richtung Daten fließen (ab ca. 512 B/s, mit Hysterese gegen Flackern)
- **Update-Intervall** konfigurierbar: 0,5 s oder 1 s
- **Drawer-Notification und QS-Tile separat ein-/ausschaltbar**
- **Energiebewusst:** Messung läuft nur bei eingeschaltetem Display; bei Screen OFF
  pausiert der Ticker vollständig (kein Wake Lock, kein Polling)
- **Minimal & Material:** schlanke Einstellungen-Oberfläche nach Material-3-Guidelines
- **Privat:** keine Internet-Berechtigung, keine Datensammlung – die Messung erfolgt
  ausschließlich lokal über `TrafficStats`
- **Zweisprachig:** Deutsch und Englisch (folgt der Systemsprache)

### Die Zeilen in der Notification

```
↑     1.4 KB/s   11.2 kbit/s
↓     3.8 KB/s   31.4 kbit/s
⚡   Ø +5.2 W    +6.3 W
      Durchschnitt  aktuell
```

- **↑ / ↓:** Up- und Download-Rate – im Einheits-Modus „Beides“ hat jeder Wert eine eigene
  feste Spalte (Byte links, Bit rechts), in den Einzel-Modi nimmt eine Spalte die volle
  Zeilenbreite ein
- **⚡-Zeile (optional):** akku-seitige Leistung in Watt – `+` = Laden, `−` = Entladen;
  `Ø` = rollierender 60-Sekunden-Durchschnitt, rechter Wert = aktuelle Leistung. Zeile und
  Ø-Spalte haben separate Schalter in den Einstellungen; auf Geräten ohne Stromsensor
  blendet sich die Zeile selbst aus

## Voraussetzungen

- **JDK 17 oder 21** – `build.sh` respektiert `JAVA_HOME`; unter macOS fällt es auf die
  JetBrains Runtime aus Android Studio zurück, sonst auf `java` aus `PATH`
- **Android SDK** mit Platform API 35 – `sdk.dir` in `local.properties` eintragen
  (z. B. `sdk.dir=/Users/du/Library/Android/sdk`)
- Build komplett über die **Kommandozeile** mit dem Gradle Wrapper (Gradle 8.9) –
  Android Studio wird nicht benötigt

## Build

```bash
# SDK-Pfad einmalig eintragen
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties

# Debug-APK
./build.sh assembleDebug

# Unit-Tests
./build.sh testDebugUnitTest

# Lint
./build.sh lintDebug

# Release-APK (signiert, R8-optimiert, ~2 MB)
./build.sh assembleRelease
# Ergebnis: app/build/outputs/apk/release/app-release.apk

# Auf verbundenes Gerät/Emulator installieren
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`./build.sh` reicht alle Argumente an `./gradlew` durch – `./build.sh installDebug`,
`./build.sh clean` usw. funktionieren ebenfalls.

**Release-Signing:** Der Release-Build wird mit einem Keystore signiert. Eigenen
Keystore erzeugen (z. B. `keytool -genkeypair -keystore my-release.keystore -alias netsi -keyalg RSA -keysize 2048 -validity 10000`)
und Folgendes in `local.properties` eintragen (gitignored):

```
netsi.keystore=/absoluter/pfad/zu/my-release.keystore
netsi.key.alias=netsi
netsi.store.password=...
netsi.key.password=...
```

Ohne diese Einträge wird das Release-APK unsigniert gebaut. Beim Wechsel von einer
Debug- auf eine Release-Version muss die App vorher deinstalliert werden
(`adb uninstall org.netsi.app`) – die Signaturen unterscheiden sich und die
App-Einstellungen gehen verloren.

Der detaillierte Implementierungsstand und die einzelnen Arbeitsschritte sind in
[PLAN.md](PLAN.md) dokumentiert (englisch).

## Releases (GitHub Actions)

Ein Push eines Version-Tags (`vMAJOR.MINOR.PATCH`, z. B. `v1.0.0`) startet
[.github/workflows/release.yml](.github/workflows/release.yml): GitHub baut das
signierte Release-APK und hängt es an ein neues GitHub Release an. Versionsname und
-code werden aus dem Tag abgeleitet (`1.2.3` → versionName `1.2.3`, versionCode `10203`).

Benötigte Repository-Secrets (**Settings → Secrets and variables → Actions**):

| Secret | Inhalt |
|---|---|
| `KEYSTORE_BASE64` | Base64 deines Release-Keystores – macOS: `base64 -i my-release.keystore \| pbcopy`, dann in das Secret-Feld einfügen |
| `KEYSTORE_PASSWORD` | Keystore-Passwort (aus deiner `local.properties`) |
| `KEY_ALIAS` | Key-Alias (z. B. `netsi`) |
| `KEY_PASSWORD` | Key-Passwort (aus deiner `local.properties`) |

```bash
git tag v1.0.0
git push origin v1.0.0
```

## Benutzung

1. App öffnen und **„Netsi aktivieren“** einschalten.
2. Unter Android 13+ der Notification-Berechtigung zustimmen.
3. Die Geschwindigkeit erscheint fortan im Notification-Drawer (solange das Display an ist).
4. Optional: Das **QS-Tile** einmalig über das Stift-Symbol in den Quick Settings zur
   Leiste hinzufügen – Android erlaubt Apps nicht, Tiles programmatisch zu platzieren.
5. In den Einstellungen lassen sich Intervall, Einheit (Byte/s, Bit/s, beides),
   Drawer-Notification, Tile, Ladeleistung und Ø-Durchschnitt unabhängig voneinander
   konfigurieren; über **„Netsi aktivieren“** wird alles zentral an-/abgeschaltet.

## Architektur (Überblick)

| Komponente | Aufgabe |
|---|---|
| `SettingsActivity` | Material-3-Einstellungscreen mit Live-Vorschau, SharedPreferences, startet/stoppt den Service |
| `SpeedService` | Foreground Service; misst TrafficStats-Deltas im konfigurierten Intervall, pausiert bei Screen OFF |
| `SpeedNotification` | Ongoing-Notification mit RemoteViews-Layout (↑ Upload / ↓ Download mit festen Wertspalten, optionale ⚡-Battery-Zeile mit Ø-Durchschnitt) |
| `NetsiTileService` | Quick-Settings-Tile mit aktueller Rate (aktualisiert nur bei geöffneter Leiste) |
| `SpeedMeter` / `SpeedFormatter` | Delta-Messung über `TrafficStats`, Formatierung in B/s, KB/s, MB/s, bit/s, kbit/s, Mbit/s, W mit festen Feldbreiten |
| `BatteryPowerSampler` / `PowerAverage` | Akku-Strom × Spannung → Watt (akku-seitige Schätzung) und rollierender 60-Sekunden-Durchschnitt der vorzeichenbehafteten Leistung |

Details und festgelegte Entscheidungen: [PLAN.md](PLAN.md) (englisch).

## Hinweise & Grenzen

- **Position in der Leiste:** Android überlässt die Sortierung der Notifications dem
  System. Netsi ist als `ongoing` mit hoher Priorität auf einen vorderen Platz
  optimiert, eine Garantie für Position 1 gibt es nicht (z. B. haben Anrufe Vorrang).
- **Statusbar:** Text oder Zahlen direkt in der Statusbar-Leiste sind unter Stock-Android
  nicht möglich – das System vergibt dort nur Icon-Slots. Dort erscheint das Netsi-Icon,
  dessen Pfeile bei aktivem Traffic dicker werden; die Raten stehen im Drawer bzw. im QS-Tile.
- **Screen OFF:** Um als Foreground Service zu laufen, zeigt Netsi bei ausgeschaltetem
  Display eine minimale, stille Notification ohne Geschwindigkeits-Anzeige; gemessen
  wird in dieser Phase nicht.
- **Ladeleistung:** wird akku-seitig gemessen (Strom × Spannung), nicht am USB-Eingang –
  die tatsächliche Netzteil-Leistung und die Schnelllade-Aushandlung sind über die
  öffentliche Android-API nicht zugänglich. Die Werte sind Schätzungen und
  geräteabhängig; auf Geräten ohne Stromsensor bleibt die Zeile ausgeblendet.

## Datenschutz

Netsi besitzt keine `INTERNET`-Berechtigung. Alle Messungen bleiben auf dem Gerät.

## Lizenz

MIT – siehe [LICENSE](LICENSE).

## Dokumentationssprachen

[English](README.md) · [Deutsch](README.de.md)
