<p align="center">
  <img src="docs/icon.png" width="112" alt="PDF to TXT batch converter app icon">
</p>

<h1 align="center">PDF to TXT batch converter</h1>

<p align="center">
  <b>Extract the text of PDF files into TXT files – offline, in batches.</b><br>
  Offline · Batch · Background · 11 languages
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="No internet permission" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <b>English</b> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

**PDF → TXT** is an Android app that extracts the embedded text of PDF files and saves it as UTF-8 `.txt` files – one file, several files or a whole folder (including subfolders) at a time. Everything happens on the device: the app has no internet permission.

**Download:** the APK is on the [Releases page](../../releases/latest). Requires Android 7.0 or later.

## Screenshots

| Start screen | Conversion in progress | Settings |
|---|---|---|
| <img src="docs/screenshots/en/1-main.png" width="260" alt="Start screen"> | <img src="docs/screenshots/en/2-progress.png" width="260" alt="Conversion in progress"> | <img src="docs/screenshots/en/3-settings.png" width="260" alt="Settings"> |

## Features

- Pick PDF files or an input folder (subfolders included) and an output folder.
- Existing files are never overwritten: `Report.txt` becomes `Report (2).txt`.
- **Progress bar** with percent, elapsed time and estimated remaining time; progress also moves page by page inside large PDFs.
- **Works in the background**: a notification shows progress and remaining time and has a cancel button. On Android 15+ the system allows this for up to 6 hours a day; if the limit is reached, the run ends cleanly with a message.
- **Cancel** stops between two pages; **Reset** clears all inputs and results; **Exit** closes the app.
- **11 interface languages**: English, German, Mandarin Chinese, Hindi, Spanish, French, Arabic (right-to-left), Bengali, Portuguese, Russian and Urdu. The language is chosen on the first start and can be changed in Settings.
- **Debug log** as a `.txt` file (menu ⋮ → Debug log): view, share, save or delete.

Image-only scans contain no embedded text; they need OCR and are reported as such. Password-protected PDFs cannot be read without the password.

## Privacy

- No internet permission, no analytics, no ads, no account.
- Files are opened through Android's file picker (Storage Access Framework); the app does not request access to the whole storage.
- The debug log stays in the app's private storage and leaves the device only if you share or save it. App backups are disabled.

## Debug log

The log helps to find errors. It is written automatically during the first 24 hours after installation, afterwards only during the first minute after each app start. In **Settings → Debug log** you can

- switch logging on at once (until the app is closed),
- set the minutes after each start, or log permanently,
- open the logs and view, share, save or delete them.

## Permissions

| Permission | Used for |
|---|---|
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Continue converting while the app is in the background |
| `POST_NOTIFICATIONS` | Show progress and a cancel button in a notification (optional) |
| `WAKE_LOCK` | Keep the processor awake during a running conversion |

## Verify the download

`SHA256SUMS.txt` on the releases page contains the SHA-256 checksum of the APK. The APK is signed with this certificate (SHA-256 fingerprint):

```
5C:FF:F7:5F:9D:D8:99:DF:5D:AB:B5:5E:80:EA:E6:4B:3B:22:79:4C:35:B9:81:E7:2D:8B:68:DB:F2:51:0F:BE
```

## Build from source

1. Open the folder in Android Studio (**File → Open**). Gradle wrapper 8.11.1, Android Gradle Plugin 8.9.2, JDK 17 or newer, Android SDK 35.
2. Choose the build variant `githubDebug` and press **Run ▶**, or in a terminal:
   ```
   ./gradlew assembleGithubDebug
   ```
3. For a signed release build, create a file `github-signing.properties` in the project folder (ignored by Git) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then run `./gradlew assembleGithubRelease`.
4. Tests: `./gradlew testGithubDebugUnitTest` (unit tests plus screen and PDF checks with Robolectric).

Technology: Java, Android framework views (no AndroidX), PdfBox-Android; `minSdk 24`, `targetSdk 35`.

## License

Apache License 2.0 – see [LICENSE](LICENSE).

Third-party: [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) 2.0.27.0 (Apache License 2.0), which includes Bouncy Castle (MIT-style Bouncy Castle licence).
