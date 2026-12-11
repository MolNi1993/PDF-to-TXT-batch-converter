<p align="center">
  <img src="docs/icon.png" width="112" alt="App-Symbol von PDF to TXT batch converter">
</p>

<h1 align="center">PDF to TXT batch converter</h1>

<p align="center">
  <b>Text aus PDF-Dateien in TXT-Dateien auslesen – offline und stapelweise.</b><br>
  Offline · Stapelweise · Hintergrund · 11 Sprachen
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="No internet permission" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <b>Deutsch</b> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

**PDF → TXT** ist eine Android-App, die den eingebetteten Text aus PDF-Dateien ausliest und als UTF-8-`.txt`-Dateien speichert – eine Datei, mehrere Dateien oder einen ganzen Ordner (mit Unterordnern) auf einmal. Alles geschieht auf dem Gerät: Die App hat keine Internet-Berechtigung.

**Download:** Die APK liegt auf der [Releases-Seite](../../releases/latest). Benötigt Android 7.0 oder neuer.

## Bildschirmfotos

| Startbildschirm | Umwandlung läuft | Einstellungen |
|---|---|---|
| <img src="docs/screenshots/de/1-main.png" width="260" alt="Startbildschirm"> | <img src="docs/screenshots/de/2-progress.png" width="260" alt="Umwandlung läuft"> | <img src="docs/screenshots/de/3-settings.png" width="260" alt="Einstellungen"> |

## Funktionen

- PDF-Dateien oder einen Eingangsordner (mit Unterordnern) und einen Zielordner wählen.
- Vorhandene Dateien werden nie überschrieben: Aus `Bericht.txt` wird `Bericht (2).txt`.
- **Fortschrittsleiste** mit Prozent, vergangener Zeit und geschätzter Restzeit; der Fortschritt läuft auch in großen PDFs Seite für Seite weiter.
- **Arbeitet im Hintergrund**: Eine Benachrichtigung zeigt Fortschritt und Restzeit und hat einen Abbrechen-Knopf. Ab Android 15 erlaubt das System dies bis zu 6 Stunden am Tag; wird die Grenze erreicht, endet der Lauf sauber mit einem Hinweis.
- **Abbrechen** stoppt zwischen zwei Seiten; **Zurücksetzen** leert alle Eingaben und Ergebnisse; **Beenden** schließt die App.
- **11 Oberflächensprachen**: Englisch, Deutsch, Mandarin-Chinesisch, Hindi, Spanisch, Französisch, Arabisch (von rechts nach links), Bengali, Portugiesisch, Russisch und Urdu. Die Sprache wird beim ersten Start gewählt und lässt sich in den Einstellungen ändern.
- **Debug-Protokoll** als `.txt`-Datei (Menü ⋮ → Debug-Protokoll): anzeigen, teilen, speichern oder löschen.

Reine Bild-Scans enthalten keinen eingebetteten Text; sie brauchen OCR und werden entsprechend gemeldet. Passwortgeschützte PDFs lassen sich ohne Passwort nicht lesen.

## Datenschutz

- Keine Internet-Berechtigung, keine Statistik, keine Werbung, kein Konto.
- Dateien werden über die Dateiauswahl von Android geöffnet (Storage Access Framework); die App verlangt keinen Zugriff auf den gesamten Speicher.
- Das Debug-Protokoll bleibt im privaten Speicher der App und verlässt das Gerät nur, wenn du es teilst oder speicherst. App-Sicherungen sind ausgeschaltet.

## Debug-Protokoll

Das Protokoll hilft, Fehler zu finden. Es wird in den ersten 24 Stunden nach der Installation automatisch geschrieben, danach nur noch in der ersten Minute nach jedem App-Start. Unter **Einstellungen → Debug-Protokoll** kannst du

- die Protokollierung sofort einschalten (bis die App beendet wird),
- die Minuten nach jedem Start festlegen oder dauerhaft protokollieren,
- die Protokolle öffnen und anzeigen, teilen, speichern oder löschen.

## Berechtigungen

| Berechtigung | Wofür |
|---|---|
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Weiter umwandeln, während die App im Hintergrund ist |
| `POST_NOTIFICATIONS` | Fortschritt und Abbrechen-Knopf in einer Benachrichtigung zeigen (optional) |
| `WAKE_LOCK` | Prozessor während einer Umwandlung wach halten |

## Download prüfen

Die Datei `SHA256SUMS.txt` auf der Releases-Seite enthält die SHA-256-Prüfsumme der APK. Die APK ist mit diesem Zertifikat signiert (SHA-256-Fingerabdruck):

```
5C:FF:F7:5F:9D:D8:99:DF:5D:AB:B5:5E:80:EA:E6:4B:3B:22:79:4C:35:B9:81:E7:2D:8B:68:DB:F2:51:0F:BE
```

## Aus dem Quellcode bauen

1. Den Ordner in Android Studio öffnen (**File → Open**). Gradle-Wrapper 8.11.1, Android Gradle Plugin 8.9.2, JDK 17 oder neuer, Android SDK 35.
2. Die Build-Variante `githubDebug` wählen und **Run ▶** drücken, oder im Terminal:
   ```
   ./gradlew assembleGithubDebug
   ```
3. Für einen signierten Release-Build im Projektordner eine Datei `github-signing.properties` anlegen (wird von Git ignoriert) mit `storeFile`, `storePassword`, `keyAlias` und `keyPassword`, dann `./gradlew assembleGithubRelease` ausführen.
4. Tests: `./gradlew testGithubDebugUnitTest` (Unit-Tests sowie Bildschirm- und PDF-Prüfungen mit Robolectric).

Technik: Java, Android-Framework-Views (ohne AndroidX), PdfBox-Android; `minSdk 24`, `targetSdk 35`.

## Lizenz

Apache-Lizenz 2.0 – siehe [LICENSE](LICENSE).

Fremdkomponente: [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) 2.0.27.0 (Apache-Lizenz 2.0), enthält Bouncy Castle (MIT-ähnliche Bouncy-Castle-Lizenz).

---

*Die Übersetzungen dieser Seite wurden mit Hilfe von KI erstellt.*
