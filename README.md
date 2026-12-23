# netsi

Minimaler **Net Speed Indicator** für Android. Netsi zeigt live, mit welcher Geschwindigkeit
gerade Daten herunter- und hochgeladen werden – als Ongoing-Notification im
Notification-Drawer, optional zusätzlich als Quick-Settings-Tile.

Im Drawer auf einen Blick: ↑ Upload und ↓ Download, übereinander,
aktualisiert alle 0,5 oder 1 Sekunde.

## Features

- **Live-Anzeige** der Up- und Download-Rate im Notification-Drawer (Upload oben, Download unten)
- **Quick-Settings-Tile** mit der aktuellen Rate (optional, separat schaltbar)
- **Einheit konfigurierbar:** Byte/s, Bit/s oder beides (Kombination in einer Zeile)
- **Tabellenartige Anzeige:** Eigene feste Spalten für Byte- und Bit-Wert (rechtsbündig,
  Monospace, feste Feldbreiten) – beide Werte stehen fest und verschieben einander nicht;
  die Einheit bleibt am Spaltenrand verankert
- **Live-Vorschau** ganz oben in den Einstellungen: aktuelle Rate im gleichen Format
  wie die Notification
- **Dynamisches Statusbar-Icon:** Die Pfeile in der Statusbar werden dicker, sobald in die
  Richtung Daten fließen (ab ca. 512 B/s, mit Hysterese gegen Flackern)
- **Update-Intervall** konfigurierbar: 0,5 s oder 1 s
- **Drawer-Notification und QS-Tile separat ein-/ausschaltbar**
- **Energiebewusst:** Messung läuft nur bei eingeschaltetem Display; bei Screen OFF
  pausiert der Ticker vollständig (kein Wake Lock, kein Polling)
- **Minimal & Material:** schlanke Einstellungen-Oberfläche nach Material-3-Guidelines
- **Privat:** keine Internet-Berechtigung, keine Datensammlung – die Messung erfolgt
  ausschließlich lokal über `TrafficStats`

## Screenshots

*(folgen nach dem Gerätetest)*

## Voraussetzungen

- **Android Studio ist installiert** (wird nicht geöffnet) – daraus nutzt der Build:
  - das **Android SDK** unter `~/Library/Android/sdk` (Platform API 35)
  - die mitgelieferte **JetBrains Runtime (JDK 21)** als Java für Gradle
- Build komplett über die **Kommandozeile** mit dem Gradle Wrapper (Gradle 8.9)

## Build

```bash
# SDK-Pfad eintragen (einmalig, ist bereits in local.properties gesetzt)
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties

# Debug-APK bauen (build.sh setzt JAVA_HOME auf das JBR aus Android Studio)
./build.sh assembleDebug

# Lint prüfen
./build.sh lintDebug

# Auf verbundenes Gerät/Emulator installieren
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`./build.sh` reicht alle Argumente an `./gradlew` durch – es funktionieren also auch
`./build.sh installDebug`, `./build.sh clean` usw.

Den detaillierten Implementierungsstand und die einzelnen Arbeitsschritte dokumentiert
[PLAN.md](PLAN.md).

## Benutzung

1. App öffnen und **„Netsi aktivieren"** einschalten.
2. Unter Android 13+ der Notification-Berechtigung zustimmen.
3. Die Geschwindigkeit erscheint fortan im Notification-Drawer (solange das Display an ist).
4. Optional: Das **QS-Tile** einmalig über das Stift-Symbol in den Quick Settings zur
   Leiste hinzufügen – Android erlaubt Apps nicht, Tiles programmatisch zu platzieren.
5. In den Einstellungen lassen sich Intervall, Einheit (Byte/s, Bit/s, beides),
   Drawer-Notification und Tile unabhängig voneinander konfigurieren; über
   **„Netsi aktivieren"** wird alles zentral an-/abgeschaltet.

## Architektur (Überblick)

| Komponente | Aufgabe |
|---|---|
| `SettingsActivity` | Material-3-Einstellungscreen mit Live-Vorschau, SharedPreferences, startet/stoppt den Service |
| `SpeedService` | Foreground Service; misst TrafficStats-Deltas im konfigurierten Intervall, pausiert bei Screen OFF |
| `SpeedNotification` | Ongoing-Notification mit RemoteViews-Layout (↑ Upload / ↓ Download übereinander) |
| `NetsiTileService` | Quick-Settings-Tile mit aktueller Rate (aktualisiert nur bei geöffneter Leiste) |
| `SpeedMeter` / `SpeedFormatter` | Delta-Messung über `TrafficStats`, Formatierung in B/s, KB/s, MB/s |

Details und festgelegte Entscheidungen: [PLAN.md](PLAN.md).

## Hinweise & Grenzen

- **Position in der Leiste:** Android überlässt die Sortierung der Notifications dem System.
  Netsi ist als `ongoing` mit hoher Priorität auf einen vorderen Platz optimiert, eine
  Garantie für Position 1 gibt es nicht (z. B. haben Anrufe Vorrang).
- **Statusbar:** Text oder Zahlen direkt in der Statusbar-Leiste sind unter Stock-Android
  nicht möglich – das System vergibt dort nur Icon-Slots. Dort erscheint das Netsi-Icon,
  dessen Pfeile bei aktivem Traffic dicker werden; die Raten stehen im Drawer bzw. im QS-Tile.
- **Screen OFF:** Um als Foreground Service zu laufen, zeigt Netsi bei ausgeschaltetem
  Display eine minimale, stille Notification ohne Geschwindigkeits-Anzeige; gemessen wird
  in dieser Phase nicht.

## Datenschutz

Netsi besitzt keine `INTERNET`-Berechtigung. Alle Messungen bleiben auf dem Gerät.

## Lizenz

*(noch offen)*
