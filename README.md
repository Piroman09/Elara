# ELARA

ELARA is a standalone Android music player and discovery app built with Kotlin and Jetpack Compose. Everything runs on the device: it talks directly to music, catalog, lyrics, and update services over the network. There is no web app, web frontend, or self-hosted backend to run.

## Features

- **Elara UI** — four-tab shell (Home, Explore, Library, Search), light/dark themes, custom launcher icon, and responsive Now Playing overlay.
- **Now Playing** — blurred current-album-art backdrop, fullscreen synced lyrics, Up Next queue with reorder/remove, live spectrum visualizer, playback options ("More") sheet, sleep timer, equalizer, playback speed, fade-out/crossfade, auto-play and data saver.
- **Music sources** — JioSaavn and YouTube Music playback sources selectable in Settings; Apple iTunes catalog/charts for discovery; LRCLIB and Musixmatch for lyrics.
- **Library** — liked songs, custom playlists, albums, artists, downloads, and Spotify playlist import.
- **Offline downloads** — saves to `Music/Elara/` via Android's DownloadManager with live progress and storage controls.
- **Listening stats & Wrapped** — local play history, monthly wrapped summaries, and stats screens.
- **Backup & restore** — export/import your Elara data from Settings.
- **In-app updates** — checks GitHub Releases and installs the next `Elara-<tag>.apk` asset directly.

## Requirements

- Android Studio or Android SDK with **compileSdk 36** installed
- **JDK 17+** (the project targets Java 17; local builds are verified with JDK 21)
- **minSdk 26** (Android 8.0+) and **targetSdk 34**

## Build

From the repository root:

```powershell
# JVM unit tests + debug APK
.\gradlew.bat testDebugUnitTest assembleDebug --console=plain

# Full release gate: unit tests + release APK + DEX verification
.\gradlew.bat testDebugUnitTest assembleRelease :app:verifyReleaseDex --console=plain
```

On macOS/Linux use `./gradlew` instead of `.\gradlew.bat`.

APK outputs:

- Debug: `app/build/outputs/apk/debug/Elara-debug.apk`
- Release: `app/build/outputs/apk/release/Elara.apk`

CI runs the same release gate on every push to `main` using `.github/workflows/android.yml`.

## Project layout

| Path | Purpose |
| --- | --- |
| `app/` | Android application module (Kotlin + Jetpack Compose) |
| `gradle/`, `gradlew*`, `build.gradle`, `settings.gradle` | Gradle build |
| `.github/workflows/android.yml` | Android CI build and release artifact |
| `docs/superpowers/` | Historical UI design specs and implementation plans |
| `ATTRIBUTION.md` | Third-party protocol and service attribution |

## Releases

GitHub releases publish the signed APK as `Elara-<version>.apk`, which the in-app updater discovers through the repository's latest release. Existing installs keep their data across updates; `versionCode` is bumped for every published release.

## Attribution

See [ATTRIBUTION.md](ATTRIBUTION.md) for third-party attribution and license notes.
