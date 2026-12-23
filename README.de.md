# netsi

<p align="center">
  <img src="screenshot/icon.png" width="96" alt="netsi App-Icon">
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

## Benutzung

1. App öffnen und **„Netsi aktivieren“** einschalten.
2. Unter Android 13+ der Notification-Berechtigung zustimmen.
3. Die Geschwindigkeit erscheint fortan im Notification-Drawer (solange das Display an ist).
4. Optional: Das **QS-Tile** einmalig über das Stift-Symbol in den Quick Settings zur
   Leiste hinzufügen – Android erlaubt Apps nicht, Tiles programmatisch zu platzieren.
5. In den Einstellungen lassen sich Intervall, Einheit (Byte/s, Bit/s, beides),
   Drawer-Notification und Tile unabhängig voneinander konfigurieren; über
   **„Netsi aktivieren“** wird alles zentral an-/abgeschaltet.

## Architektur (Überblick)

| Komponente | Aufgabe |
|---|---|
| `SettingsActivity` | Material-3-Einstellungscreen mit Live-Vorschau, SharedPreferences, startet/stoppt den Service |
| `SpeedService` | Foreground Service; misst TrafficStats-Deltas im konfigurierten Intervall, pausiert bei Screen OFF |
| `SpeedNotification` | Ongoing-Notification mit RemoteViews-Layout (↑ Upload / ↓ Download, zwei feste Wertspalten) |
| `NetsiTileService` | Quick-Settings-Tile mit aktueller Rate (aktualisiert nur bei geöffneter Leiste) |
| `SpeedMeter` / `SpeedFormatter` | Delta-Messung über `TrafficStats`, Formatierung in B/s, KB/s, MB/s, bit/s, kbit/s, Mbit/s mit festen Feldbreiten |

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

## Datenschutz

Netsi besitzt keine `INTERNET`-Berechtigung. Alle Messungen bleiben auf dem Gerät.

## Lizenz

MIT – siehe [LICENSE](LICENSE).

## Dokumentationssprachen

[English](README.md) · [Deutsch](README.de.md)
