# netsi – Implementierungsplan

Net Speed Indicator für Android: minimale App, die nach Aktivierung als Ongoing-Notification
im Notification-Drawer die aktuelle Down- und Upload-Rate übereinander anzeigt.
Build ausschließlich über die Kommandozeile mit Gradle (kein Android Studio).

## Mit dir geklärte Entscheidungen

- **Anzeige:** Geschwindigkeitsanzeige im Notification-Drawer (Ongoing-Notification, zwei Zeilen:
  Download / Upload übereinander). Text direkt in der Statusbar ist unter Stock-Android nicht
  möglich – dort erscheint nur das App-Icon.
- **Zusatzanzeige:** Quick-Settings-Tile (QS-Tile), das die aktuelle Rate anzeigt.
  Drawer-Notification und QS-Tile sind **separat ein-/ausschaltbar**.
- **Update-Intervall:** 0,5 s oder 1 s, in den Einstellungen konfigurierbar.
- **Energie:** Messung nur bei eingeschaltetem Display (Screen-On/Off-Handling im Service).
- **SDK-Pfad:** `~/Library/Android/sdk` (in `local.properties` eingetragen).
- **JDK:** JetBrains Runtime (JDK 21) aus Android Studio, via `build.sh` gesetzt.

## Technische Eckdaten

| Punkt | Festlegung |
|---|---|
| App-Name | netsi |
| Package | `org.netsi.app` |
| Sprache | Kotlin |
| minSdk / targetSdk / compileSdk | 26 / 35 / 35 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin | 2.0.21 |
| Gradle | 8.9 (Wrapper, Build via `./build.sh`) |
| JDK | 21 (JetBrains Runtime aus Android Studio, via `build.sh`) |
| UI | Material Components (Views + XML, Material-3-Theme), kein Compose – schlank und minimal |
| Persistenz | SharedPreferences (einstellungsseitig, keine zusätzliche Dependency) |
| Messung | `android.net.TrafficStats` (Delta der Rx/Tx-Bytes pro Intervall, keine Permission nötig) |

## Geplante Architektur

```
SettingsActivity (Material 3)
   │  startet/stoppt, konfiguriert
   ▼
SpeedService (Foreground Service, Typ "specialUse")
   ├── TrafficStats-Delta-Messung im konfigurierten Intervall (500/1000 ms)
   ├── BroadcastReceiver für SCREEN_ON / SCREEN_OFF
   │      └── Screen OFF → Ticker pausiert, nur minimale stille Notification
   │      └── Screen ON  → Ticker läuft, Speed-Notification wird gepostet
   ├── SpeedNotification (RemoteViews-Layout, 2 Zeilen: ↑ Upload / ↓ Download)
   └── NetsiTileService (QS-Tile, zeigt aktuelle Rate, solange die Leiste offen ist)
```

**Wichtige System-Einschränkungen (bewusst akzeptiert):**
- **Position 1 in der Notification-Leiste ist nicht garantierbar.** Das System sortiert
  selbst. Best Effort: `ongoing`, `setShowWhen(false)`, Category `SERVICE`, SortKey,
  Channel mit hoher Importance. Anrufe/Medien-Notifications können trotzdem davor stehen.
- **QS-Tiles kann eine App nicht programmatisch hinzufügen.** Der Nutzer fügt das Tile
  einmalig selbst über das Stift-Symbol in den Quick Settings hinzu; die Einstellung in
  der App schaltet die Funktion des Tiles an/aus.
- **Foreground Service braucht auch bei ausgeschaltetem Display eine Notification.** Bei
  Screen OFF wird daher eine minimale, stille Notification ohne Speed-Anzeige gezeigt;
  die eigentliche Messung (Ticker) pausiert komplett – das ist der energiesparende Zustand.

## Implementierungsschritte

### 1. Projektgerüst & Build-Setup ✅
- [x] `settings.gradle.kts`, `build.gradle.kts` (Root), `gradle.properties`
- [x] `app/build.gradle.kts` (AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, minSdk 26, Material Components)
- [x] Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar` via GitHub-Connector geladen, `gradle-wrapper.properties` → Gradle 8.9)
- [x] `local.properties` mit `sdk.dir=/Users/ptc/Library/Android/sdk` (gitignored)
- [x] `JAVA_HOME` gelöst über `build.sh`: JetBrains Runtime (JDK 21.0.8) aus Android Studio
- [x] `.gitignore` (build/, .gradle/, local.properties)
- [x] Erster Build: `./build.sh tasks` → BUILD SUCCESSFUL (SDK wird gefunden)

### 2. Manifest & Berechtigungen ✅
- [x] `AndroidManifest.xml` mit SettingsActivity, SpeedService, NetsiTileService
- [x] Permissions: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`
      (inkl. `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`)
- [x] **Keine** `INTERNET`-Permission (App überträgt nichts)

### 3. SettingsActivity (Material 3) ✅
- [x] Layout: Schalter „Netsi aktivieren", Intervall-Auswahl (0,5 s / 1 s),
      Schalter „Notification im Drawer", Schalter „Quick-Settings-Tile"
- [x] SharedPreferences-Persistenz aller Einstellungen (`Settings.kt`)
- [x] Material-3-Theme (`Theme.Material3.DayNight.NoActionBar`), minimaler Screen
- [x] Runtime-Request für `POST_NOTIFICATIONS` (Android 13+) beim Aktivieren

### 4. SpeedService (Messung & Screen-Handling) ✅
- [x] Foreground Service mit Typ `specialUse`
- [x] TrafficStats-Delta-Berechnung (Rx/Tx gesamt) im konfigurierten Intervall (`SpeedMeter.kt`)
- [x] Screen-On/Off-Receiver: Ticker pausiert bei Screen OFF, läuft bei Screen ON
- [x] Start/Stop aus den Einstellungen heraus; läuft danach im Hintergrund weiter (START_STICKY)
- [x] Formatierung der Raten (B/s, KB/s, MB/s – `SpeedFormatter.kt`)

### 5. Speed-Notification (Drawer) ✅
- [x] NotificationChannels (Speed: IMPORTANCE_LOW, Status: IMPORTANCE_MIN; kein Sound, keine Vibration)
- [x] Custom RemoteViews-Layout: zwei Zeilen, Upload über Download (`notification_speed.xml`)
- [x] `ongoing`, `setShowWhen(false)`, Category SERVICE, SortKey „0" (Best-Effort nach vorn)
- [x] Separat abschaltbar (dann läuft die Anzeige nur über das QS-Tile, minimaler FGS-Hinweis bleibt)

### 6. Quick-Settings-Tile ✅
- [x] `NetsiTileService` mit aktueller Rate (ab API 29 als Subtitle, darunter als Label)
- [x] Aktiv/Inaktiv-Zustand abhängig von den Einstellungen
- [x] Aktualisierung nur bei geöffneter Quick-Settings-Leiste (onStart/StopListening)
- [x] Hinweis in App und README: Tile muss einmalig manuell hinzugefügt werden

### 7. Icons & Resources ✅
- [x] Adaptives App-Icon (Vordergrund: Netsi-Pfeile, inkl. Monochrome für Android-13-Themed-Icons)
- [x] Notification-Small-Icon (monochrom, Download- über Upload-Pfeil)
- [x] Strings, Themes, Farben (Material 3, Day/Night für Notification-Text)

### 8. Build, Installation & Test ⏳
- [x] `./build.sh assembleDebug` erfolgreich (APP: `app/build/outputs/apk/debug/app-debug.apk`)
- [x] `./build.sh lintDebug` ohne Fehler (verbleibende Warnungen: s. unten)
- [x] Installation via `adb install` auf verbundenem Gerät (RZGLB14G50A) – Erfolg
- [x] Funktionstest der Grundfunktionen durch den Nutzer bestätigt („funktioniert")
- [ ] Gegencheck der Nachbesserungen (Reihenfolge, Einheit, Icon) auf dem Gerät – s. unten

### 9. Feinschliff & Doku ⏳
- [x] Lintthroughlauf, kritische Befunde behoben (Deprecated onClick, SuppressLint,
      monochrome Icon); ungenutzte ConstraintLayout-Dependency entfernt
- [x] Ressourcen-Verhalten geprüft (kein Wake Lock, kein Polling bei Screen OFF,
      Tile pollinated nur bei geöffneter Leiste)
- [ ] README.md finalisieren (Screenshots nach dem Gerätetest, ggf. Lizenz)
- [ ] PLAN.md final abhaken (nach erfolgreichem Gerätetest)

**Bekannte, akzeptierte Lint-Warnungen:**
- `OldTargetApi`: targetSdk 35, jüngstes verfügbares ist 36 (compileSdk 35 installiert).
- `GradleDependency`: neuere Versionen von core-ktx/appcompat/material verfügbar;
  die gesetzten Versionen sind stabil und kompatibel – bewusst nicht gejagt.
- `DataExtractionRules`: `allowBackup="false"` ist funktional ausreichend.
- `ObsoleteSdkInt`: `mipmap-anydpi-v26` ist für `<adaptive-icon>` von AAPT2 erforderlich.

## Nachbesserungen nach erstem Gerätetest ✅
- [x] Reihenfolge getauscht: **Upload oben, Download unten** (Notification-Layout und QS-Tile)
- [x] **Einheit konfigurierbar:** Byte/s, Bit/s oder beides – neue RadioGroup „Einheit" in den
      Einstellungen (`UnitMode` in `SpeedFormatter.kt`, Persistenz in `Settings.kt`);
      Bits nach Dezimal-Konvention (1 kbit = 1000 bit), Bytes nach Binär-Konvention (1 KB = 1024 B)
- [x] **App-Icon dunkler:** Hintergrund von Blau (#0B57D0) auf Dunkelgrau (#1F1F1F) umgestellt
      (Statusbar-/Tile-Icons sind Alpha-Masken und werden vom System eingefärbt – nicht frei wählbar)
- [x] Rebuild + Lint fehlerfrei, Update per `adb install -r` auf dem Gerät installiert (Success)
- [x] **Stabile Zahlenpositionen:** Echtes Zwei-Spalten-Layout – Byte-Wert und Bit-Wert haben
      je eine **eigene TextView-Spalte** (Byte links, Bit rechts, Gewicht 4:5, beide rechtsbündig,
      Monospace, feste Feldbreiten: Bytes 12 Zeichen, Bits 15 Zeichen – rechnerisch verifiziert
      für 0 bis 2 GB/s). Die Spaltengrenzen legt das Layout fest, die Werte können einander
      nicht mehr verschieben. Im Einzel-Einheiten-Modus wird die leere Spalte per
      `setViewVisibility(GONE)` ausgeblendet, damit der verbleibende Wert den vollen Platz nutzt.
      Gleiches Layout in der Live-Vorschau der Einstellungen.
- [x] **Live-Vorschau in den Einstellungen:** Outlined-Card ganz oben zeigt die aktuelle
      Up-/Download-Rate im gleichen Format wie die Notification; misst unabhängig über einen
      eigenen SpeedMeter (500 ms), läuft nur solange die Einstellungen geöffnet sind (onResume/onPause)
- [x] **Dynamisches Statusbar-Icon:** Vier Icon-Varianten (beide Pfeile dünn / Download dick /
      Upload dick / beide dick); der Pfeil einer Richtung wird dicker, sobald in diese Richtung
      Daten fließen (Schwelle 512 B/s zum Aktivieren, 256 B/s zum Deaktivieren – Hysterese
      gegen Flackern). Zahlen direkt in der Statusbar bleiben unter Stock-Android unmöglich
      (System vergibt nur Icon-Slots) – die dickeren Pfeile sind der machbare Ersatz.
- [ ] Kurzer Gegencheck auf dem Gerät durch den Nutzer (Anzeige, Einheit, Icon, Vorschau)

## Erledigte Klärungen / verbleibende Risiken

1. **JDK – gelöst:** Auf dem System ist nur Java 25 installiert; `build.sh` setzt JAVA_HOME
   auf die JetBrains Runtime (JDK 21.0.8) aus Android Studio. Builds laufen damit.
2. **SDK-Zugriff – gelöst:** Der Gradle-Prozess greift problemlos auf
   `~/Library/Android/sdk` zu (Nachweis: Builds erfolgreich).
   Direkte Datei-Zugriffe des Agenten außerhalb des Projektordners bleiben gesperrt.
3. **Wrapper-Download – gelöst:** `curl` ist denylisted; die Wrapper-Dateien wurden
   stattdessen über den GitHub-Connector (gradle/gradle, Tag v8.9.0) geladen.
4. **Position 1 in der Leiste:** weiterhin nicht garantierbar (System sortiert selbst),
   nur Best Effort.
5. **Gerätetest offen:** Aktuell ist kein Android-Gerät per adb verbunden.
