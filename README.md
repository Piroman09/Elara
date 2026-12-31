<div align="center">

# ELARA

**The Android music app for streaming, downloads, synced lyrics and discovery.**

[![Download latest APK](https://img.shields.io/github/v/release/Piroman09/Elara?display_name=tag&style=for-the-badge&label=Download%20APK&color=9B87FF&logo=android&logoColor=white)](https://github.com/Piroman09/Elara/releases/latest)

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](#build)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](#build)
[![Android CI](https://github.com/Piroman09/Elara/actions/workflows/android.yml/badge.svg)](https://github.com/Piroman09/Elara/actions/workflows/android.yml)

</div>

> **Android only.** Elara is a standalone Android app — there is no web app, browser version, or backend server to run. The app connects directly to music, lyrics, catalog, and update services over the network.

## Download & install

1. Open **[GitHub Releases](https://github.com/Piroman09/Elara/releases/latest)** and download the latest `Elara-v*.apk`.
2. Transfer it to your Android phone (Android 8.0 or newer) and open it. If prompted, allow installing apps from that source.
3. Open **Elara** and pick your music source in **Settings → Music source & backup**.
4. Future updates install from inside the app via **Settings → App updates**.

Existing installs update in place and keep their library, playlists, downloads, and history.

## Features

- **Elara UI** — four-tab shell (Home, Explore, Library, Search), light/dark themes, custom launcher icon, and a responsive Now Playing screen.
- **Now Playing** — blurred current-album-art backdrop, fullscreen synced lyrics, Up Next queue with reorder/remove, live spectrum visualizer, playback options ("More") sheet, sleep timer, equalizer, playback speed, fade-out/crossfade, auto-play, and data saver.
- **Shareable lyric cards** — long-press any lyric line in fullscreen Lyrics to preview a 4:5 card with the track's real artwork and details, then share it as an image or save it to `Pictures/Elara`.
- **Home-screen widgets & shortcuts** — wide Now Playing widget (artwork, title/artist, previous / play-pause / next) and compact 2×2 cover tile, plus launcher long-press shortcuts for Search, Liked Songs, Downloads, and Shuffle.
- **Music sources** — JioSaavn and YouTube Music playback sources selectable in Settings; Apple iTunes catalog/charts for discovery; LRCLIB and Musixmatch for lyrics.
- **Library** — liked songs, custom playlists, albums, artists, downloads, and Spotify playlist import.
- **Offline downloads** — saves to `Music/Elara/` via Android's DownloadManager with live progress and storage controls.
- **Listening stats & Wrapped** — local play history, monthly wrapped summaries, and stats screens.
- **Backup & restore** — export/import your Elara data from Settings.
- **In-app updates** — checks GitHub Releases and installs the next `Elara-<tag>.apk` asset directly.

## Requirements

- Android **8.0+** (minSdk 26, targetSdk 34)
- Internet connection for streaming and discovery; downloaded songs play offline

## Build

To build the app yourself you need Android Studio or the Android SDK with **compileSdk 36** installed, plus **JDK 17+** (local builds are verified with JDK 21).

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
| `app/` | Android app module (Kotlin + Jetpack Compose) |
| `gradle/`, `gradlew*`, `build.gradle`, `settings.gradle` | Gradle build |
| `.github/workflows/android.yml` | Android CI build and release artifact |
| `docs/superpowers/` | UI design specs and implementation plans |
| `ATTRIBUTION.md` | Third-party protocol and service attribution |

## Releases

GitHub releases publish the signed APK as `Elara-<version>.apk`, which the in-app updater discovers through the repository's latest release. `versionCode` is bumped for every published release.

## Attribution

See [ATTRIBUTION.md](ATTRIBUTION.md) for third-party attribution and license notes.
