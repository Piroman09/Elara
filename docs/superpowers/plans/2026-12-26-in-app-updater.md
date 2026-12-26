# In-App GitHub Updater Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add an in-app updater that checks the public `Piroman09/Elara` GitHub Releases, auto-downloads and verifies a newer APK, and hands off to Android's installer for one tap — shipping as 1.20.0 (build 27) on top of 1.19.0.

**Architecture:** Three layers in `com.piroman.elara.data.update`: pure release-feed logic (`GitHubReleaseParser`, `isNewerVersion`, `sha256Hex`), a JVM-testable `UpdateManager` state machine over an injected `UpdatePlatform`, and Android adapters (`AndroidUpdatePlatform`, `UpdateInstaller`). `MainViewModel` exposes `updateState`/`checkForUpdates`, `MainActivity` triggers throttled checks, `UpdateReadyHost` overlays the dialog in `MainScaffold`, and `PlayerSettingsScreen` gains an UPDATES card.

**Tech Stack:** Kotlin, Jetpack Compose (BOM 2026.06.01) + Material3, OkHttp 4.12.0, Gson 2.10.1 tree API (`JsonParser`), AndroidX Core 1.12.0 (`FileProvider`, `PackageInfoCompat`), `material-icons-extended:1.7.8` (`Icons.Default.SystemUpdate` verified present), JUnit 4. **No new dependencies.**

**Spec:** [`docs/superpowers/specs/2026-12-26-in-app-updater-design.md`](../specs/2026-12-26-in-app-updater-design.md) — read it with this plan; it is the source for every behavior and string.

---

## Global Constraints

- Work in `D:\opencode\music-app\COPYaesthetic-spotify` on branch `aura-redesign` (stacked on 1.19.0 `ead534d`; spec commits `b0ac0f6`, `0993fe6`). Do not touch the paused web work (`web-redesign-wip`) or sibling worktrees. `.workbuddy-ai/` is ignored tooling memory: **never stage or commit it**. Use explicit `git add <paths>` (never `git add .`).
- Android: `minSdk 26`, `targetSdk 34`, `compileSdk 36`; `applicationId`/`namespace` `com.piroman.elara`; `buildConfig = true` (`BuildConfig.VERSION_NAME`, `BuildConfig.VERSION_CODE`). **No new Gradle dependencies** — OkHttp, Gson, core-ktx, coroutines and JUnit4 are already present; there is no `kotlinx-coroutines-test` and no MockWebServer.
- **Update source:** repo `Piroman09/Elara` only; `GitHubReleaseParser.API_URL = "https://api.github.com/repos/Piroman09/Elara/releases/latest"`. Request headers: `Accept: application/vnd.github+json`, `X-GitHub-Api-Version: 2022-11-28`, `User-Agent: Elara/<BuildConfig.VERSION_NAME>`. No token/credential anywhere. Only HTTP 200 counts as success. Only `https://` asset URLs are accepted.
- **Asset choice:** prefer asset named `Elara-<tagName>.apk`; else first asset whose name ends `.apk` (case-insensitive); skip any asset with non-HTTPS/blank URL. `versionName` = `tag_name` with one leading `v`/`V` stripped. `title` = `name` if non-blank else `tagName`. `notes` = `body` or `""`. `htmlUrl` = `html_url` or `""`. `assetSizeBytes` = asset `size` clamped to `>= 0`. `assetSha256` = lower-cased 64 hex from `digest` matching `^sha256:[0-9a-fA-F]{64}$`, else `null`.
- **Version rule** (`isNewerVersion(candidate, current)`): strip one leading `v`/`V`; split on `.`; every component must be non-empty ASCII digits and fit an `Int`; missing trailing components count as 0; compare numerically; equal/invalid/older → `false`.
- **Manager constants:** `CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L`; `MSG_CHECK_FAILED = "Couldn't check for updates."`; `MSG_DOWNLOAD_FAILED = "Download failed."`; `MSG_VERIFY_FAILED = "Update failed verification."`. Prefs file `elara_updates`, key `last_check_ms` (leave `elara_settings` untouched). Files live in `filesDir/updates/`: `Elara-<versionName>.apk`, temp `.part`, raw fetched release JSON in `pending.json`.
- **Manager behavior:** non-forced check is skipped while state is `Checking`/`Downloading`/`ReadyToInstall`; when `DataSaverPreferences.enabled.value` is true (non-forced) it sets `Paused` with no network and no `last_check_ms` write; otherwise skips if `last_check_ms > 0 && now - last_check_ms < CHECK_INTERVAL_MS`. Forced check bypasses both Data Saver and throttle. Every completed fetch attempt (success, up-to-date, parse failure, fetch failure) records `last_check_ms = now`. Ready/downloading/checking states are unaffected by Data Saver; `Paused` never shows the dialog. Toggling Data Saver calls a non-forced check.
- **Verification before `ReadyToInstall`:** SHA-256 of the downloaded file must equal `assetSha256` when present; then archive must have package `com.piroman.elara`, `longVersionCode > BuildConfig.VERSION_CODE`, and signing certificate set equal to the installed app's. Any failure deletes artifacts and sets `Failed(MSG_VERIFY_FAILED)` (download failure deletes the `.part` and sets `Failed(MSG_DOWNLOAD_FAILED)`; fetch/parse failure sets `Failed(MSG_CHECK_FAILED)`). `pending.json` is written only after verification passes. Failed/stale/partial artifacts are deleted; the app-private files are the only storage.
- **Startup recovery:** restore runs once under the manager mutex before any check. Valid `pending.json` + newer release + existing `Elara-<version>.apk` + passing verification → `ReadyToInstall` (no network, no `last_check_ms` change). Valid pending whose release is no longer newer than `currentVersionName` (already installed) → delete artifacts, set `UpToDate` only if state is `Idle` (no network). Anything invalid/partial → delete artifacts, leave state as is (`Idle` at startup). Restore never rejects by touching `last_check_ms`.
- **UI copy (exact):** Dialog title `Update ready`; body `Elara <versionName> is downloaded and verified.`; optional scrollable notes trimmed (max height 200 dp); buttons `Install` / `Later`. Settings section header `UPDATES`; row title `App updates`; version line `Elara <versionName> (build <versionCode>)`; status lines: Idle → `Update checks run automatically.`; Checking → `Checking for updates…`; UpToDate → `You're on the latest version.`; Paused → `Updates paused — Data Saver is on.`; Downloading → `Downloading Elara <versionName>… <pct>%`; ReadyToInstall → `Elara <versionName> is ready to install.`; Failed → the state's `message`. Buttons `Check now` (disabled while Checking/Downloading/ReadyToInstall) and `Install` (only when ReadyToInstall).
- **Manifest / install:** the only manifest additions are `<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />` and a non-exported `androidx.core.content.FileProvider` (`android:authorities="${applicationId}.fileprovider"`, `android:grantUriPermissions="true"`, meta-data `android.support.FILE_PROVIDER_PATHS` → `@xml/update_paths`). `app/src/main/res/xml/update_paths.xml` contains only `<files-path name="updates" path="updates/" />`. No silent install.
- **Style / scope:** new UI uses Aura tokens only (no literal colours) so it renders in light Aura and Midnight Aura; no new navigation route; playback, queue, downloads, lyrics, theme code and `AuraPalette` are untouched. Do not add Gson-reflected data classes for GitHub JSON; `proguard-rules.pro` and `verify-release-dex.gradle` must stay unchanged.
- **Tests:** all 275 existing tests stay green; none deleted or weakened. Expected totals: **303 tests** / 42 XML files after Task 2 (275 + 12 in Task 1 + 16 in Task 2), and **304 tests** / 43 XML files after Task 4's `UpdateStatusTextTest`. Tests are JUnit4 only: fakes + `CoroutineScope(Dispatchers.Unconfined)` for the manager, `java.nio.file.Files.createTempDirectory` for files.
- **Release:** Task 5 bumps `versionCode = 27`, `versionName = "1.20.0"` and adds the 1.20.0 changelog block; gate `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug` must pass including `verifyReleaseDex`.
- **Environment:** Windows PowerShell, repo root `D:\opencode\music-app\COPYaesthetic-spotify`, `JAVA_HOME=D:\Tools\jdk-21`. Commit after every task with the message given in that task's last step.

### Build / test commands used below

```powershell
# pure release-feed tests (Task 1)
.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.data.update.*"
# compile main Kotlin only (fast feedback)
.\gradlew.bat --console=plain :app:compileDebugKotlin
# full unit suite
.\gradlew.bat --console=plain :app:testDebugUnitTest
# debug APK (resources + manifest merge + Kotlin compile)
.\gradlew.bat --console=plain :app:assembleDebug
# release gate (unit tests + release build finalised by verifyReleaseDex + debug APK) — slow (~9 min)
.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug
```

---

## Review Focus

- **Hostile or unexpected GitHub payloads:** malformed JSON, missing/blank `tag_name`, no assets, non-APK assets, `http://` asset URLs, several APK assets, missing or garbage `digest`, negative/missing `size`. Expected: `parse` returns `null` for unusable payloads, never throws, picks the tagged HTTPS APK first, falls back to the first HTTPS `.apk`, ignores digest safely. Pinned by `GitHubReleaseParserTest` (Task 1).
- **Version-ordering traps:** `1.10.0` vs `1.9.9`, missing segments (`1.20` vs `1.20.0`), leading `v`/`V`, equal/older releases, non-numeric/empty/prerelease labels. Expected: numeric comparison with missing = 0; equal, older, invalid never count as an update (no downgrade/no bogus prompt). Pinned by `UpdateVersionTest` (Task 1).
- **Tampered or corrupt downloads:** SHA-256 mismatch, download returning failure mid-way, APK whose package/versionCode/signer check fails. Expected: every artifact (`.part`, `.apk`, `pending.json`) is deleted and state is `Failed`, never `ReadyToInstall`; hashing matches known SHA-256 vectors across buffer boundaries. Pinned by `UpdateHashingTest` (Task 1) and `UpdateManagerTest` cases 5–7 (Task 2).
- **Throttle and Data Saver ordering:** non-forced checks within 6 h do not hit the network; forced checks bypass throttle and Data Saver; Data Saver pauses automatic work to `Paused` without setting `last_check_ms`; turning it off lets the next non-forced check run — or clears `Paused` back to `Idle` when the 6 h throttle still blocks; a `ReadyToInstall` update survives Data Saver and further triggers. Pinned by `UpdateManagerTest` cases 8–11 and 16 (Task 2).
- **Overlapping triggers and startup recovery:** two quick launches/`onResume` calls or a re-entrant call while `Checking` must not start a second fetch/download; startup must restore a verified pending APK with zero network, discard an APK that is now installed and show `UpToDate` inside the throttle, and clean invalid artifacts. Pinned by `UpdateManagerTest` cases 12–15 (Task 2).

---

## File Map

| File | Action | Responsibility (task) |
|---|---|---|
| `app/src/main/kotlin/com/piroman/elara/data/update/GitHubRelease.kt` | Create | Immutable release model (T1) |
| `app/src/main/kotlin/com/piroman/elara/data/update/GitHubReleaseParser.kt` | Create | API URL constant + Gson tree parsing/asset choice (T1) |
| `app/src/main/kotlin/com/piroman/elara/data/update/UpdateVersion.kt` | Create | `isNewerVersion` numeric comparison (T1) |
| `app/src/main/kotlin/com/piroman/elara/data/update/UpdateHashing.kt` | Create | `sha256Hex(File)` streaming digest (T1) |
| `app/src/main/kotlin/com/piroman/elara/data/update/UpdateState.kt` | Create | Sealed `UpdateState` (T2) |
| `app/src/main/kotlin/com/piroman/elara/data/update/UpdatePlatform.kt` | Create | Internal platform/network interface for the manager (T2) |
| `app/src/main/kotlin/com/piroman/elara/data/update/UpdateManager.kt` | Create | State machine, throttle/Data Saver, download/verify/restore, singleton (T2) |
| `app/src/main/kotlin/com/piroman/elara/data/update/AndroidUpdatePlatform.kt` | Create | OkHttp fetch/download, `elara_updates` prefs, APK archive signature/version check (T2) |
| `app/src/main/kotlin/com/piroman/elara/data/update/UpdateInstaller.kt` | Create | Unknown-sources settings + FileProvider install intent (T3) |
| `app/src/main/res/xml/update_paths.xml` | Create | FileProvider `<files-path>` for `updates/` (T3) |
| `app/src/main/AndroidManifest.xml` | Modify | `REQUEST_INSTALL_PACKAGES` + non-exported FileProvider (T3) |
| `app/src/main/kotlin/com/piroman/elara/ui/MainViewModel.kt` | Modify | `updateState`, `checkForUpdates`, `setDataSaver` triggers check (T3) |
| `app/src/main/kotlin/com/piroman/elara/MainActivity.kt` | Modify | Non-forced check in `onCreate` and existing `onResume` (T3) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/UpdateReadyDialog.kt` | Create | `UpdateReadyHost` + Aura `UpdateReadyDialog` (T4) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/MainScaffold.kt` | Modify | Add `UpdateReadyHost(viewModel = viewModel)` inside root Box (T4) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt` | Modify | UPDATES section + private `UpdateCard` + `internal updateStatusText` (T4) |
| `app/src/test/kotlin/com/piroman/elara/ui/screens/UpdateStatusTextTest.kt` | Create | 1 status-copy test (T4) |
| `app/src/test/kotlin/com/piroman/elara/data/update/GitHubReleaseParserTest.kt` | Create | 6 parser tests (T1) |
| `app/src/test/kotlin/com/piroman/elara/data/update/UpdateVersionTest.kt` | Create | 4 version tests (T1) |
| `app/src/test/kotlin/com/piroman/elara/data/update/UpdateHashingTest.kt` | Create | 2 SHA-256 vector tests (T1) |
| `app/src/test/kotlin/com/piroman/elara/data/update/UpdateManagerTest.kt` | Create | 16 state-machine/recovery tests with fakes (T2) |
| `app/build.gradle` | Modify | `versionCode 27`, `versionName "1.20.0"`, 1.20.0 changelog block (T5) |

---

### Task 1: Release feed parsing, version comparison and SHA-256

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/GitHubRelease.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/GitHubReleaseParser.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/UpdateVersion.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/UpdateHashing.kt`
- Test: create `app/src/test/kotlin/com/piroman/elara/data/update/GitHubReleaseParserTest.kt`, `UpdateVersionTest.kt`, `UpdateHashingTest.kt`

**Interfaces:**
- Produces (all in package `com.piroman.elara.data.update`, public):
  - `data class GitHubRelease(val tagName: String, val versionName: String, val title: String, val notes: String, val htmlUrl: String, val assetName: String, val assetUrl: String, val assetSizeBytes: Long, val assetSha256: String?)`
  - `object GitHubReleaseParser { const val API_URL: String = "https://api.github.com/repos/Piroman09/Elara/releases/latest"; fun parse(json: String): GitHubRelease? }`
  - `fun isNewerVersion(candidate: String, current: String): Boolean` (top-level in `UpdateVersion.kt`)
  - `fun sha256Hex(file: File): String` (top-level in `UpdateHashing.kt`)
- Consumes: `com.google.gson.JsonParser` / `JsonObject` / `JsonArray` / `JsonElement` / `JsonPrimitive` (Gson 2.10.1), `java.io.File`, `java.security.MessageDigest`. No Android imports in any Task 1 file.

- [ ] **Step 1: Write the failing tests**

Create `app/src/test/kotlin/com/piroman/elara/data/update/GitHubReleaseParserTest.kt`:

```kotlin
package com.piroman.elara.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseParserTest {

    private val v1176 = """
        {
          "tag_name": "v1.17.6",
          "name": "ELARA v1.17.6",
          "body": "Bug fixes",
          "html_url": "https://github.com/Piroman09/Elara/releases/tag/v1.17.6",
          "assets": [
            {
              "name": "Elara-v1.17.6.apk",
              "browser_download_url": "https://github.com/Piroman09/Elara/releases/download/v1.17.6/Elara-v1.17.6.apk",
              "size": 4047844,
              "digest": "sha256:12e6e7f4759039e5841b05fd992949a132341afb913df257b15c17c2cdc35348"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `parses a release payload into version notes and APK asset`() {
        val release = GitHubReleaseParser.parse(v1176)!!
        assertEquals("v1.17.6", release.tagName)
        assertEquals("1.17.6", release.versionName)
        assertEquals("ELARA v1.17.6", release.title)
        assertEquals("Bug fixes", release.notes)
        assertEquals("https://github.com/Piroman09/Elara/releases/tag/v1.17.6", release.htmlUrl)
        assertEquals("Elara-v1.17.6.apk", release.assetName)
        assertEquals(
            "https://github.com/Piroman09/Elara/releases/download/v1.17.6/Elara-v1.17.6.apk",
            release.assetUrl
        )
        assertEquals(4_047_844L, release.assetSizeBytes)
        assertEquals(
            "12e6e7f4759039e5841b05fd992949a132341afb913df257b15c17c2cdc35348",
            release.assetSha256
        )
    }

    @Test
    fun `optional fields fall back and malformed digests are ignored`() {
        val json = """{"tag_name":"v1.20.0","assets":[{"name":"Elara-v1.20.0.apk","browser_download_url":"https://example.test/Elara-v1.20.0.apk","digest":"sha256:not-a-digest","size":-5}]}"""
        val release = GitHubReleaseParser.parse(json)!!
        assertEquals("v1.20.0", release.title)
        assertEquals("", release.notes)
        assertEquals("", release.htmlUrl)
        assertEquals(0L, release.assetSizeBytes)
        assertNull(release.assetSha256)
    }

    @Test
    fun `prefers the tagged APK asset over other APK assets`() {
        val json = """{"tag_name":"v1.20.0","assets":[{"name":"Elara-other.apk","browser_download_url":"https://example.test/other.apk"},{"name":"Elara-v1.20.0.apk","browser_download_url":"https://example.test/preferred.apk"},{"name":"Elara-v1.20.0-extra.apk","browser_download_url":"https://example.test/extra.apk"}]}"""
        val release = GitHubReleaseParser.parse(json)!!
        assertEquals("Elara-v1.20.0.apk", release.assetName)
        assertEquals("https://example.test/preferred.apk", release.assetUrl)
    }

    @Test
    fun `falls back to the first https APK asset and ignores http assets`() {
        val json = """{"tag_name":"v1.20.0","assets":[{"name":"notes.txt","browser_download_url":"https://example.test/notes.txt"},{"name":"Elara-http.apk","browser_download_url":"http://example.test/insecure.apk"},{"name":"Elara-v1.20.0.apk","browser_download_url":"http://example.test/insecure.apk"},{"name":"Elara-release.APK","browser_download_url":"https://example.test/Elara-release.APK"},{"name":"Elara-other.apk","browser_download_url":"https://example.test/other.apk"}]}"""
        val release = GitHubReleaseParser.parse(json)!!
        assertEquals("Elara-release.APK", release.assetName)
        assertEquals("https://example.test/Elara-release.APK", release.assetUrl)
    }

    @Test
    fun `rejects payloads without a usable APK asset`() {
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"v1.20.0","assets":[]}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"v1.20.0"}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"v1.20.0","assets":[{"name":"notes.txt","browser_download_url":"https://example.test/notes.txt"}]}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"v1.20.0","assets":[{"name":"Elara-v1.20.0.apk","browser_download_url":"http://example.test/a.apk"}]}"""))
    }

    @Test
    fun `rejects malformed JSON or missing tag`() {
        assertNull(GitHubReleaseParser.parse("not json"))
        assertNull(GitHubReleaseParser.parse("[]"))
        assertNull(GitHubReleaseParser.parse("""{"assets":[]}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"   ","assets":[]}"""))
    }
}
```

Create `app/src/test/kotlin/com/piroman/elara/data/update/UpdateVersionTest.kt`:

```kotlin
package com.piroman.elara.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {

    @Test
    fun `newer major minor and patch versions compare numerically`() {
        assertTrue(isNewerVersion("1.19.1", "1.19.0"))
        assertTrue(isNewerVersion("1.20.0", "1.19.0"))
        assertTrue(isNewerVersion("2.0.0", "1.99.99"))
        assertTrue(isNewerVersion("1.10.0", "1.9.9"))
        assertTrue(isNewerVersion("v1.20.0", "1.19.0"))
        assertTrue(isNewerVersion("V2.0", "1.9.9"))
    }

    @Test
    fun `equal and older versions are not newer`() {
        assertFalse(isNewerVersion("1.20.0", "1.20.0"))
        assertFalse(isNewerVersion("v1.17.6", "1.19.0"))
        assertFalse(isNewerVersion("1.19.0", "1.20.0"))
        assertFalse(isNewerVersion("1.2", "1.10.0"))
    }

    @Test
    fun `missing components count as zero`() {
        assertFalse(isNewerVersion("1.20", "1.20.0"))
        assertFalse(isNewerVersion("1", "1.0.0"))
        assertTrue(isNewerVersion("1.20.0.1", "1.20"))
    }

    @Test
    fun `non numeric or empty versions are never newer`() {
        assertFalse(isNewerVersion("", "1.19.0"))
        assertFalse(isNewerVersion("1.x.0", "1.19.0"))
        assertFalse(isNewerVersion("1..0", "1.19.0"))
        assertFalse(isNewerVersion("1.20.0-beta", "1.19.0"))
        assertFalse(isNewerVersion("1.20.0", ""))
        assertFalse(isNewerVersion("v", "1.19.0"))
    }
}
```

Create `app/src/test/kotlin/com/piroman/elara/data/update/UpdateHashingTest.kt`:

```kotlin
package com.piroman.elara.data.update

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files

class UpdateHashingTest {

    @Test
    fun `hashes known SHA-256 vectors`() {
        val dir = Files.createTempDirectory("update-hash").toFile()
        try {
            val empty = File(dir, "empty").apply { writeBytes(ByteArray(0)) }
            assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                sha256Hex(empty)
            )
            val abc = File(dir, "abc").apply { writeBytes("abc".toByteArray(Charsets.US_ASCII)) }
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                sha256Hex(abc)
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `hashes content larger than one buffer`() {
        val dir = Files.createTempDirectory("update-hash-big").toFile()
        try {
            val file = File(dir, "million-a")
            file.writeBytes(ByteArray(1_000_000) { 'a'.code.toByte() })
            assertEquals(
                "cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0",
                sha256Hex(file)
            )
        } finally {
            dir.deleteRecursively()
        }
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.data.update.*"`
Expected: FAIL — compilation errors for unresolved `GitHubRelease`, `GitHubReleaseParser`, `isNewerVersion`, `sha256Hex`.

- [ ] **Step 3: Implement the four production files**

`GitHubRelease.kt` — exactly the data class from the Interfaces block.

`UpdateVersion.kt` — top-level `fun isNewerVersion(candidate: String, current: String): Boolean`:
- Strip one leading `'v'`/`'V'` from each string (helper `stripV`).
- Split on `'.'`; each part must satisfy `isNotEmpty() && all { it in '0'..'9' }` and `toIntOrNull() != null`, else return `false`.
- Compare index `i` in `0 until maxOf(a.size, b.size)` with `a.getOrElse(i) { 0 }` vs `b.getOrElse(i) { 0 }`; first difference decides (`> 0` true, `< 0` false); all equal → `false`.

`UpdateHashing.kt` — top-level `fun sha256Hex(file: File): String`:
- `MessageDigest.getInstance("SHA-256")`; read `file.inputStream()` in 8 KiB chunks into `digest.update`; format the final bytes as lowercase two-hex-digit pairs (`joinToString("") { "%02x".format(it) }`).

`GitHubReleaseParser.kt` — `object` with `const val API_URL` and `fun parse(json: String): GitHubRelease?`:
- Parse with `runCatching { JsonParser.parseString(json) }.getOrNull()`; return `null` unless it is a `JsonObject`.
- Read string fields only when the element is a JSON string primitive (`optString(key)`); `tagName = optString("tag_name")?.trim()`; return `null` if null/empty.
- `versionName` = `tagName` without one leading `v`/`V` (do not trim inner text).
- `title = optString("name")?.takeIf { it.isNotBlank() } ?: tagName`; `notes = optString("body").orEmpty()`; `htmlUrl = optString("html_url").orEmpty()`.
- Iterate `getAsJsonArray("assets")` when present and an array; for each `JsonObject` asset build `Asset(name, url, size, sha)` where `name` must be a non-blank string ending `.apk` ignoring case, `url` must be a non-blank string starting `https://`, `size` is the number's `asLong` clamped `>= 0` (0 if absent/non-number/non-positive/exception), `sha` = lower-cased capture group of `Regex("^sha256:([0-9a-fA-F]{64})$")` on `optString("digest")`, else `null`.
- Choose `assets.firstOrNull { it.name == "Elara-$tagName.apk" } ?: assets.firstOrNull()`; if none, return `null`. Return `GitHubRelease` with the chosen asset mapped to `assetName`/`assetUrl`/`assetSizeBytes`/`assetSha256`.
- Every access must tolerate missing keys, `null` JSON values and wrong JSON types (no exceptions escape `parse`).

- [ ] **Step 4: Run the tests to verify they pass**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.data.update.*"`
Expected: PASS — 12 tests in `GitHubReleaseParserTest` (6), `UpdateVersionTest` (4), `UpdateHashingTest` (2); BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/data/update/GitHubRelease.kt app/src/main/kotlin/com/piroman/elara/data/update/GitHubReleaseParser.kt app/src/main/kotlin/com/piroman/elara/data/update/UpdateVersion.kt app/src/main/kotlin/com/piroman/elara/data/update/UpdateHashing.kt app/src/test/kotlin/com/piroman/elara/data/update/GitHubReleaseParserTest.kt app/src/test/kotlin/com/piroman/elara/data/update/UpdateVersionTest.kt app/src/test/kotlin/com/piroman/elara/data/update/UpdateHashingTest.kt
git commit -m "feat: add GitHub release feed parsing and version comparison"
```

---

### Task 2: Update state machine, manager and Android platform

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/UpdateState.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/UpdatePlatform.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/UpdateManager.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/AndroidUpdatePlatform.kt`
- Test: create `app/src/test/kotlin/com/piroman/elara/data/update/UpdateManagerTest.kt`

**Interfaces:**
- Consumes: `GitHubRelease`, `GitHubReleaseParser.API_URL`, `GitHubReleaseParser.parse`, `isNewerVersion`, `sha256Hex` (Task 1); `DataSaverPreferences.getInstance(context).enabled.value`; `BuildConfig.VERSION_NAME` / `BuildConfig.VERSION_CODE`; OkHttp 4.12.0; `androidx.core.content.pm.PackageInfoCompat`.
- Produces (all in `com.piroman.elara.data.update`):
  - `sealed interface UpdateState` (public): `data object Idle`, `data object Checking`, `data object UpToDate`, `data object Paused`, `data class Downloading(val release: GitHubRelease, val progress: Float)`, `data class ReadyToInstall(val release: GitHubRelease, val apkPath: String)`, `data class Failed(val message: String)`.
  - `internal interface UpdatePlatform`:
    ```kotlin
    internal interface UpdatePlatform {
        val updatesDir: File
        val currentVersionName: String
        val isDataSaverEnabled: Boolean
        fun lastCheckMs(): Long
        fun setLastCheckMs(value: Long)
        suspend fun fetchLatestReleaseJson(): String?
        suspend fun download(
            url: String,
            dest: File,
            expectedBytes: Long,
            onProgress: (Float) -> Unit
        ): Boolean
        fun verifyUpdateApk(apk: File): Boolean
    }
    ```
  - `internal class UpdateManager(platform: UpdatePlatform, scope: CoroutineScope, now: () -> Long = System::currentTimeMillis)`:
    - `val state: StateFlow<UpdateState>` (initial `UpdateState.Idle`)
    - `fun checkForUpdates(force: Boolean = false)`
    - companion: `const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L`, `const val MSG_CHECK_FAILED = "Couldn't check for updates."`, `const val MSG_DOWNLOAD_FAILED = "Download failed."`, `const val MSG_VERIFY_FAILED = "Update failed verification."`, `fun getInstance(context: Context): UpdateManager`
  - `internal class AndroidUpdatePlatform(context: Context) : UpdatePlatform`

- [ ] **Step 1: Write the failing tests**

Create `app/src/test/kotlin/com/piroman/elara/data/update/UpdateManagerTest.kt`:

```kotlin
package com.piroman.elara.data.update

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class UpdateManagerTest {

    private class FakePlatform(root: File) : UpdatePlatform {
        override val updatesDir: File = File(root, "updates")
        override var currentVersionName: String = "1.20.0"
        override var isDataSaverEnabled: Boolean = false
        var lastCheck: Long = 0L
        var fetchJson: suspend () -> String? = { null }
        var onDownload: suspend (File, (Float) -> Unit) -> Boolean = { _, _ -> false }
        var verifyResult: Boolean = true
        var fetchCalls = 0
        var downloadCalls = 0
        var lastDownloadUrl: String? = null
        var lastExpectedBytes: Long = -1L

        override fun lastCheckMs(): Long = lastCheck
        override fun setLastCheckMs(value: Long) { lastCheck = value }

        override suspend fun fetchLatestReleaseJson(): String? {
            fetchCalls++
            return fetchJson()
        }

        override suspend fun download(
            url: String,
            dest: File,
            expectedBytes: Long,
            onProgress: (Float) -> Unit
        ): Boolean {
            downloadCalls++
            lastDownloadUrl = url
            lastExpectedBytes = expectedBytes
            return onDownload(dest, onProgress)
        }

        override fun verifyUpdateApk(apk: File): Boolean = verifyResult
    }

    private val root: File = Files.createTempDirectory("elara-update-test").toFile()
    private val platform = FakePlatform(root)
    private var nowMs = 50_000_000L

    @After
    fun cleanup() {
        root.deleteRecursively()
    }

    private fun newManager(target: FakePlatform = platform): UpdateManager =
        UpdateManager(target, CoroutineScope(Dispatchers.Unconfined), now = { nowMs })

    private fun releaseJson(
        tag: String = "v1.20.1",
        assetName: String = "Elara-$tag.apk",
        url: String = "https://example.test/$assetName",
        size: Long = 1234L,
        digest: String? = null,
        notes: String = "Fixes"
    ): String {
        val digestPart = if (digest != null) ",\"digest\":\"$digest\"" else ""
        return "{\"tag_name\":\"$tag\",\"name\":\"Elara $tag\",\"body\":\"$notes\"," +
            "\"html_url\":\"https://github.com/Piroman09/Elara/releases/tag/$tag\"," +
            "\"assets\":[{\"name\":\"$assetName\",\"browser_download_url\":\"$url\"," +
            "\"size\":$size$digestPart}]}"
    }

    private fun succeedsWith(
        content: String = "apk-bytes"
    ): suspend (File, (Float) -> Unit) -> Boolean = { dest, onProgress ->
        onProgress(0.25f)
        onProgress(0.5f)
        onProgress(1f)
        dest.writeText(content)
        true
    }

    @Test
    fun `a newer release is downloaded verified and becomes ready`() {
        val reference = File(root, "ref").apply { writeText("apk-bytes") }
        platform.fetchJson = { releaseJson(digest = "sha256:${sha256Hex(reference)}") }
        platform.onDownload = succeedsWith()
        val manager = newManager()

        manager.checkForUpdates(force = true)

        val state = manager.state.value as UpdateState.ReadyToInstall
        assertEquals("1.20.1", state.release.versionName)
        val apk = File(state.apkPath)
        assertTrue(apk.isFile)
        assertEquals("apk-bytes", apk.readText())
        assertEquals(1, platform.fetchCalls)
        assertEquals(1, platform.downloadCalls)
        assertEquals("https://example.test/Elara-v1.20.1.apk", platform.lastDownloadUrl)
        assertEquals(1234L, platform.lastExpectedBytes)
        assertEquals(nowMs, platform.lastCheck)
        assertTrue(platform.updatesDir.listFiles().orEmpty().any { it.name == "pending.json" })
    }

    @Test
    fun `progress is emitted only on whole percent changes`() {
        platform.fetchJson = { releaseJson() }
        lateinit var manager: UpdateManager
        val seen = mutableListOf<Float>()
        platform.onDownload = { dest, onProgress ->
            onProgress(0.001f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            onProgress(0.02f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            onProgress(0.024f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            onProgress(0.50f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            onProgress(0.504f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            dest.writeText("apk-bytes")
            true
        }
        manager = newManager()

        manager.checkForUpdates(force = true)

        assertEquals(listOf(0f, 0.02f, 0.02f, 0.5f, 0.5f), seen)
        assertTrue(manager.state.value is UpdateState.ReadyToInstall)
    }

    @Test
    fun `equal and older releases leave the state up to date`() {
        platform.fetchJson = { releaseJson(tag = "v1.20.0") }
        val manager = newManager()
        manager.checkForUpdates(force = true)
        assertTrue(manager.state.value is UpdateState.UpToDate)
        assertEquals(0, platform.downloadCalls)
        assertEquals(nowMs, platform.lastCheck)

        val olderPlatform = FakePlatform(File(root, "older"))
        olderPlatform.fetchJson = {
            "{\"tag_name\":\"v1.17.6\",\"assets\":[{\"name\":\"Elara-v1.17.6.apk\",\"browser_download_url\":\"https://example.test/Elara-v1.17.6.apk\"}]}"
        }
        val olderManager = newManager(olderPlatform)
        olderManager.checkForUpdates(force = true)
        assertTrue(olderManager.state.value is UpdateState.UpToDate)
        assertEquals(0, olderPlatform.downloadCalls)
    }

    @Test
    fun `a failed fetch or invalid payload fails without downloading`() {
        platform.fetchJson = { null }
        val manager = newManager()
        manager.checkForUpdates(force = true)
        assertEquals(UpdateState.Failed(UpdateManager.MSG_CHECK_FAILED), manager.state.value)
        assertEquals(nowMs, platform.lastCheck)
        assertEquals(0, platform.downloadCalls)

        val badPlatform = FakePlatform(File(root, "bad"))
        badPlatform.fetchJson = { "{not a release" }
        val badManager = newManager(badPlatform)
        badManager.checkForUpdates(force = true)
        assertEquals(UpdateState.Failed(UpdateManager.MSG_CHECK_FAILED), badManager.state.value)
        assertEquals(nowMs, badPlatform.lastCheck)
        assertEquals(0, badPlatform.downloadCalls)
    }

    @Test
    fun `a failed download deletes partial files and fails`() {
        platform.fetchJson = { releaseJson() }
        platform.onDownload = { dest, _ ->
            dest.writeText("half")
            false
        }
        val manager = newManager()

        manager.checkForUpdates(force = true)

        assertEquals(UpdateState.Failed(UpdateManager.MSG_DOWNLOAD_FAILED), manager.state.value)
        val files = platform.updatesDir.listFiles().orEmpty().map { it.name }
        assertTrue(files.none { it.endsWith(".part") || it.endsWith(".apk") || it == "pending.json" })
    }

    @Test
    fun `a digest mismatch deletes the download and fails`() {
        platform.fetchJson = { releaseJson(digest = "sha256:" + "0".repeat(64)) }
        platform.onDownload = succeedsWith("tampered")
        val manager = newManager()

        manager.checkForUpdates(force = true)

        assertEquals(UpdateState.Failed(UpdateManager.MSG_VERIFY_FAILED), manager.state.value)
        assertTrue(platform.updatesDir.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `a rejected APK verification deletes the download and fails`() {
        platform.fetchJson = { releaseJson() }
        platform.onDownload = succeedsWith()
        platform.verifyResult = false
        val manager = newManager()

        manager.checkForUpdates(force = true)

        assertEquals(UpdateState.Failed(UpdateManager.MSG_VERIFY_FAILED), manager.state.value)
        assertTrue(platform.updatesDir.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `automatic checks are throttled for six hours while forced checks bypass`() {
        platform.fetchJson = { releaseJson(tag = "v1.20.0") }
        val manager = newManager()

        manager.checkForUpdates(force = true)
        assertEquals(1, platform.fetchCalls)
        assertEquals(UpdateState.UpToDate, manager.state.value)

        nowMs += 5 * 60 * 60 * 1000L + 59 * 60 * 1000L
        manager.checkForUpdates(force = false)
        assertEquals(1, platform.fetchCalls)

        manager.checkForUpdates(force = true)
        assertEquals(2, platform.fetchCalls)

        nowMs += 6 * 60 * 60 * 1000L
        manager.checkForUpdates(force = false)
        assertEquals(3, platform.fetchCalls)
    }

    @Test
    fun `data saver pauses automatic checks without recording a check`() {
        platform.isDataSaverEnabled = true
        platform.fetchJson = { releaseJson(tag = "v1.20.0") }
        val manager = newManager()

        manager.checkForUpdates(force = false)
        assertEquals(UpdateState.Paused, manager.state.value)
        assertEquals(0, platform.fetchCalls)
        assertEquals(0L, platform.lastCheck)

        platform.isDataSaverEnabled = false
        manager.checkForUpdates(force = false)
        assertEquals(1, platform.fetchCalls)
        assertEquals(UpdateState.UpToDate, manager.state.value)
    }

    @Test
    fun `a forced check bypasses Data Saver and downloads`() {
        platform.isDataSaverEnabled = true
        platform.fetchJson = { releaseJson() }
        platform.onDownload = succeedsWith()
        val manager = newManager()

        manager.checkForUpdates(force = true)

        val state = manager.state.value as UpdateState.ReadyToInstall
        assertEquals("1.20.1", state.release.versionName)
        assertEquals(1, platform.downloadCalls)
    }

    @Test
    fun `a ready update is never replaced by later checks`() {
        platform.fetchJson = { releaseJson() }
        platform.onDownload = succeedsWith()
        val manager = newManager()
        manager.checkForUpdates(force = true)
        assertTrue(manager.state.value is UpdateState.ReadyToInstall)
        val fetched = platform.fetchCalls
        val downloaded = platform.downloadCalls

        platform.isDataSaverEnabled = true
        manager.checkForUpdates(force = false)
        platform.isDataSaverEnabled = false
        manager.checkForUpdates(force = false)
        manager.checkForUpdates(force = true)

        assertTrue(manager.state.value is UpdateState.ReadyToInstall)
        assertEquals(fetched, platform.fetchCalls)
        assertEquals(downloaded, platform.downloadCalls)
    }

    @Test
    fun `overlapping check requests are ignored while a check is running`() {
        lateinit var manager: UpdateManager
        platform.fetchJson = {
            assertEquals(UpdateState.Checking, manager.state.value)
            manager.checkForUpdates(force = true)
            manager.checkForUpdates(force = false)
            null
        }
        manager = newManager()

        manager.checkForUpdates(force = true)
        assertEquals(1, platform.fetchCalls)
        assertEquals(UpdateState.Failed(UpdateManager.MSG_CHECK_FAILED), manager.state.value)

        manager.checkForUpdates(force = true)
        assertEquals(2, platform.fetchCalls)
    }

    @Test
    fun `startup restores a verified pending update without network`() {
        val dir = platform.updatesDir.apply { mkdirs() }
        File(dir, "pending.json").writeText(releaseJson())
        File(dir, "Elara-1.20.1.apk").writeText("apk-bytes")

        val manager = newManager()

        val state = manager.state.value as UpdateState.ReadyToInstall
        assertEquals("1.20.1", state.release.versionName)
        assertEquals(File(dir, "Elara-1.20.1.apk").absolutePath, state.apkPath)
        assertEquals(0, platform.fetchCalls)

        manager.checkForUpdates(force = true)
        assertEquals(0, platform.fetchCalls)
        assertEquals(0, platform.downloadCalls)
    }

    @Test
    fun `startup discards a pending APK that is now installed and reports up to date within the throttle`() {
        val dir = platform.updatesDir.apply { mkdirs() }
        File(dir, "pending.json").writeText(releaseJson(tag = "v1.20.0"))
        File(dir, "Elara-1.20.0.apk").writeText("apk-bytes")
        platform.lastCheck = nowMs - 60 * 60 * 1000L

        val manager = newManager()

        assertEquals(UpdateState.UpToDate, manager.state.value)
        assertTrue(dir.listFiles().orEmpty().isEmpty())
        manager.checkForUpdates(force = false)
        assertEquals(0, platform.fetchCalls)
        assertEquals(nowMs - 60 * 60 * 1000L, platform.lastCheck)
    }

    @Test
    fun `startup cleans invalid pending artifacts and leaves state idle`() {
        val dir = platform.updatesDir.apply { mkdirs() }
        File(dir, "pending.json").writeText("garbage")
        File(dir, "Elara-1.20.1.apk.part").writeText("partial")
        File(dir, "Elara-1.20.1.apk").writeText("apk-bytes")
        val manager = newManager()
        assertEquals(UpdateState.Idle, manager.state.value)
        assertTrue(dir.listFiles().orEmpty().isEmpty())

        val rejecting = FakePlatform(File(root, "rejecting"))
        val rejectDir = rejecting.updatesDir.apply { mkdirs() }
        File(rejectDir, "pending.json").writeText(releaseJson())
        File(rejectDir, "Elara-1.20.1.apk").writeText("apk-bytes")
        rejecting.verifyResult = false
        val rejectingManager = newManager(rejecting)
        assertEquals(UpdateState.Idle, rejectingManager.state.value)
        assertTrue(rejectDir.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `turning data saver off within the throttle clears Paused without a network call`() {
        platform.lastCheck = nowMs - 60 * 60 * 1000L
        platform.isDataSaverEnabled = true
        platform.fetchJson = { releaseJson(tag = "v1.20.0") }
        val manager = newManager()

        manager.checkForUpdates(force = false)
        assertEquals(UpdateState.Paused, manager.state.value)
        assertEquals(0, platform.fetchCalls)

        platform.isDataSaverEnabled = false
        manager.checkForUpdates(force = false)

        assertEquals(UpdateState.Idle, manager.state.value)
        assertEquals(0, platform.fetchCalls)
        assertEquals(nowMs - 60 * 60 * 1000L, platform.lastCheck)
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.data.update.*"`
Expected: FAIL — compilation errors for unresolved `UpdateManager`, `UpdateState`, `UpdatePlatform`.

- [ ] **Step 3: Implement the engine**

`UpdateState.kt`:

```kotlin
package com.piroman.elara.data.update

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object Paused : UpdateState
    data class Downloading(val release: GitHubRelease, val progress: Float) : UpdateState
    data class ReadyToInstall(val release: GitHubRelease, val apkPath: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}
```

`UpdatePlatform.kt` — exactly the interface in the Interfaces block (imports: `java.io.File`).

`UpdateManager.kt` — `internal class UpdateManager(...)` exactly as in the Interfaces block, implemented with this structure:
- Companion holds the three message constants, `CHECK_INTERVAL_MS`, and `getInstance(context)` (double-checked singleton building `UpdateManager(AndroidUpdatePlatform(context.applicationContext), CoroutineScope(SupervisorJob() + Dispatchers.IO))`).
- Fields: `_state = MutableStateFlow<UpdateState>(UpdateState.Idle)`, `state`, `workMutex = Mutex()`, `claimed = AtomicBoolean(false)`, `restored = false`. `init { scope.launch { workMutex.withLock { ensureRestoredLocked() } } }`.
- `checkForUpdates(force: Boolean = false)`:
  1. Synchronous fast path: return if current state is `Checking`, `Downloading` or `ReadyToInstall`. If `!force && !platform.isDataSaverEnabled && _state.value is UpdateState.Paused`, set `Idle` (a `Paused` state must not outlive Data Saver — otherwise the card would say "Data Saver is on" after it was turned off). If `!force && platform.isDataSaverEnabled`, set `Paused` and return. If `!force && withinThrottle()`, return.
  2. `if (!claimed.compareAndSet(false, true)) return`; then `scope.launch { try { workMutex.withLock { ... } } finally { claimed.set(false) } }`.
  3. Inside the lock: `ensureRestoredLocked()`; return if state became `Checking`/`Downloading`/`ReadyToInstall`; if `!force && !platform.isDataSaverEnabled && _state.value is UpdateState.Paused`, set `Idle`; re-check `!force && platform.isDataSaverEnabled` → set `Paused`, return; re-check `!force && withinThrottle()` → return; set `Checking`; `runCheckLocked()`.
- `withinThrottle()`: `val last = platform.lastCheckMs(); return last > 0 && now() - last < CHECK_INTERVAL_MS`.
- `ensureRestoredLocked()`: idempotent via `restored` flag, calls `restorePendingLocked()`.
- `restorePendingLocked()`: if `platform.updatesDir` is not a directory return. Read `pending.json` if present. If absent/invalid JSON, or `GitHubReleaseParser.parse` returns null → delete `pending.json` and every other file in the directory, then return (state stays `Idle`). Validate the release's `versionName` fully matches `Regex("[0-9]+(\\.[0-9]+)*")` — if not → delete every file in the directory and return (stays `Idle`). Then: if `!isNewerVersion(release.versionName, platform.currentVersionName)` → delete pending + every other file; if `_state.value is UpdateState.Idle` set `UpToDate`; return. Else `val apk = File(dir, "Elara-${release.versionName}.apk")`; if `!apk.isFile` or `!runCatching { platform.verifyUpdateApk(apk) }.getOrDefault(false)` → delete pending + every other file; return. Else delete every file other than `apk.name` and `pending.json`, and set `ReadyToInstall(release, apk.absolutePath)`. Never touch `last_check_ms` or the network.
- `runCheckLocked()`:
  1. `val raw = runCatching { platform.fetchLatestReleaseJson() }.getOrNull()`; `platform.setLastCheckMs(now())`. If `raw == null` → `Failed(MSG_CHECK_FAILED)`, return. `val release = GitHubReleaseParser.parse(raw) ?: run { _state.value = Failed(MSG_CHECK_FAILED); return }`. If `!isNewerVersion(release.versionName, platform.currentVersionName)` → `UpToDate`, return. (A non-numeric versionName fails `isNewerVersion`, so it never reaches a file path.)
  2. Prepare `dir = platform.updatesDir`, `dir.mkdirs()`, delete every file in it. `part = File(dir, "Elara-${release.versionName}.apk.part")`, `apk = File(dir, "Elara-${release.versionName}.apk")`.
  3. Set `Downloading(release, 0f)`. Keep `var lastPct = 0` and call `runCatching { platform.download(release.assetUrl, part, release.assetSizeBytes) { fraction -> ... } }.getOrDefault(false)`. In the progress callback compute `pct = (fraction.coerceIn(0f, 1f) * 100f).toInt()`; if `pct > lastPct`, set `lastPct = pct` and — while `_state.value` is `Downloading` — set it to `current.copy(progress = pct / 100f)`. (Comparing the integer `lastPct`, not recomputing from the rounded float, avoids float round-trip drift; equal or lower percentages are dropped.) If download returns false → `part.delete()`, `Failed(MSG_DOWNLOAD_FAILED)`, return.
  4. If `release.assetSha256 != null`: hash `part` inside `runCatching` and treat a thrown hash error as mismatch; if `!sha256Hex(part).equals(release.assetSha256, ignoreCase = true)` → `part.delete()`, `Failed(MSG_VERIFY_FAILED)`, return.
  5. Rename `part` to `apk` (`apk.delete(); part.renameTo(apk)`); if rename fails → delete both, `Failed(MSG_DOWNLOAD_FAILED)`, return. If `!runCatching { platform.verifyUpdateApk(apk) }.getOrDefault(false)` → `apk.delete()`, `Failed(MSG_VERIFY_FAILED)`, return.
  6. Write `raw` to `File(dir, "pending.json")`; if writing throws → `apk.delete()`, pending delete, `Failed(MSG_DOWNLOAD_FAILED)`, return. Delete every file in `dir` except `apk.name` and `pending.json`. Set `ReadyToInstall(release, apk.absolutePath)`.
- Helper `deleteFiles(dir, keep: Set<String> = emptySet())` deletes every regular file in `dir` whose name is not in `keep` (skips subdirectories); never throws.

`AndroidUpdatePlatform.kt` — `internal class AndroidUpdatePlatform(context: Context) : UpdatePlatform`:
- Keep `private val appContext = context.applicationContext`. `updatesDir = File(appContext.filesDir, "updates")`; `currentVersionName = BuildConfig.VERSION_NAME`; `isDataSaverEnabled get() = DataSaverPreferences.getInstance(appContext).enabled.value`; `SharedPreferences("elara_updates", MODE_PRIVATE)` for `last_check_ms` (get default `0L`, `apply()` on set).
- OkHttp client (spec §6.1 timeouts): `OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS).build()`.
- `fetchLatestReleaseJson()`: `withContext(Dispatchers.IO)`; GET `GitHubReleaseParser.API_URL` with headers `Accept: application/vnd.github+json`, `X-GitHub-Api-Version: 2022-11-28`, `User-Agent: Elara/$currentVersionName`; return `response.body?.string()` only when `response.code == 200` (use `.use`); catch `Exception` → `null`.
- `download(url, dest, expectedBytes, onProgress)`: `withContext(Dispatchers.IO)`; GET `url` with the `User-Agent` header; only `response.isSuccessful`; stream `body.byteStream()` to `dest.outputStream()` in 64 KiB chunks, creating parent dirs; `total = body.contentLength().takeIf { it > 0 } ?: expectedBytes.takeIf { it > 0 } ?: 0L`; after each chunk if `total > 0` call `onProgress((written.toFloat() / total).coerceIn(0f, 1f))`; return `true`; catch `Exception` → `false` (leave partial deletion to the manager).
- `verifyUpdateApk(apk)`: `runCatching`-style try/catch returning `false` on any exception; resolve `pm = appContext.packageManager`; `flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES` (suppress deprecation); `archive = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return false`; require `archive.packageName == appContext.packageName`; require `PackageInfoCompat.getLongVersionCode(archive) > BuildConfig.VERSION_CODE.toLong()`; `installed = pm.getPackageInfo(appContext.packageName, flags)`; compute cert sets as `PackageInfoCompat.getSigningCertificates(pm, info)?.map { it.toByteArray().toList() }?.toSet().orEmpty()` for both; return `archiveCerts.isNotEmpty() && archiveCerts == installedCerts`.
- The manager's `scope` is IO, but keep `withContext(Dispatchers.IO)` in both suspend functions so the platform is safe if called elsewhere.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.data.update.*"`
Expected: PASS — 28 tests total in the package (12 from Task 1 + 16 in `UpdateManagerTest`); BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/data/update/UpdateState.kt app/src/main/kotlin/com/piroman/elara/data/update/UpdatePlatform.kt app/src/main/kotlin/com/piroman/elara/data/update/UpdateManager.kt app/src/main/kotlin/com/piroman/elara/data/update/AndroidUpdatePlatform.kt app/src/test/kotlin/com/piroman/elara/data/update/UpdateManagerTest.kt
git commit -m "feat: add in-app update manager and Android platform"
```

---

### Task 3: Installer hand-off, manifest provider and app wiring

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/data/update/UpdateInstaller.kt`
- Create: `app/src/main/res/xml/update_paths.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/MainViewModel.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/MainActivity.kt`

**Interfaces:**
- Consumes: `UpdateManager.getInstance(context)`, `UpdateManager.checkForUpdates(force = false)`, `UpdateManager.state`, `UpdateState` (Task 2); `androidx.core.content.FileProvider`, `androidx.core.content.pm.PackageInfoCompat` (already on the classpath via `core-ktx:1.12.0`).
- Produces:
  - `object UpdateInstaller { fun install(context: Context, apkPath: String): Boolean }` in `com.piroman.elara.data.update` (returns `true` when an installer/settings activity was started; callers may ignore it).
  - `MainViewModel.updateState: StateFlow<UpdateState>` and `MainViewModel.checkForUpdates(force: Boolean = false)`.
  - Manifest permission `android.permission.REQUEST_INSTALL_PACKAGES` and a non-exported `FileProvider` with authority `${applicationId}.fileprovider` backed by `@xml/update_paths`.

- [ ] **Step 1: Create `UpdateInstaller.kt`**

```kotlin
package com.piroman.elara.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * Hands a verified update APK to Android's package installer.
 *
 * The app cannot install silently (and should not try): this opens either the
 * per-app "Install unknown apps" settings screen or the system installer
 * confirmation, and the user makes the final tap. Nothing here retries or
 * auto-relaunches — after granting unknown-sources the user taps Install again.
 */
object UpdateInstaller {

    /**
     * Starts the system installer for [apkPath], or the "Install unknown apps"
     * screen for this app if that permission is not granted yet.
     *
     * Safe to call from a click handler: any failure to start an activity is
     * swallowed here instead of crashing the UI. Returns `true` when some
     * installer/settings activity was started.
     */
    fun install(context: Context, apkPath: String): Boolean {
        val appContext = context.applicationContext
        val apk = File(apkPath)
        if (!apk.isFile) return false

        if (!appContext.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching { appContext.startActivity(settings) }.isSuccess
        }

        return runCatching {
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apk
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }.isSuccess
    }
}
```

The file's imports are exactly `android.content.Context`, `android.content.Intent`, `android.net.Uri`, `android.provider.Settings`, `androidx.core.content.FileProvider`, `java.io.File`.

- [ ] **Step 2: Add the FileProvider paths resource and manifest entries**

Create `app/src/main/res/xml/update_paths.xml` (the `res/xml` directory does not exist yet — create it):

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <files-path name="updates" path="updates/" />
</paths>
```

Edit `app/src/main/AndroidManifest.xml` — add the permission right after `READ_MEDIA_AUDIO`:

```xml
    <uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
```

and add the provider inside `<application>`, after the closing `</service>` and before `</application>`:

```xml
        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data
                android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/update_paths" />
        </provider>
```

These two entries are the **only** manifest additions. Do not touch existing permissions, the activity, the service, or `usesCleartextTraffic`.

- [ ] **Step 3: Wire `MainViewModel`**

In `app/src/main/kotlin/com/piroman/elara/ui/MainViewModel.kt`:

1. Add imports after `import com.piroman.elara.data.stats.ListeningStatsManager`:

```kotlin
import com.piroman.elara.data.update.UpdateManager
import com.piroman.elara.data.update.UpdateState
```

2. Add the singleton field right after `private val downloadManager = DownloadManager.getInstance(application)`:

```kotlin
    private val updateManager = UpdateManager.getInstance(application)
```

3. Replace the `setDataSaver` block with:

```kotlin
    fun setDataSaver(enabled: Boolean) {
        dataSaverPrefs.set(enabled)
        // Update Data Saver effect immediately: on -> Paused (unless an update is
        // in flight/ready), off -> run an automatic check when the interval allows.
        updateManager.checkForUpdates()
    }

    /** Current state of the in-app GitHub updater. */
    val updateState: StateFlow<UpdateState> = updateManager.state

    /** Runs an update check; [force] is the user's explicit "Check now". */
    fun checkForUpdates(force: Boolean = false) {
        updateManager.checkForUpdates(force)
    }
```

`updateManager` must stay declared above `updateState` (it is: the field list precedes the `dataSaverEnabled` block). Leave the rest of `MainViewModel` untouched — in particular `dataSaverEnabled`, `downloadPlaylistTracks`, autoplay and playback code.

- [ ] **Step 4: Wire `MainActivity`**

In `app/src/main/kotlin/com/piroman/elara/MainActivity.kt`:

1. In `onCreate`, right after `requestNotificationPermission()` and before `setContent {`:

```kotlin
        // Non-forced: the 6 h throttle and Data Saver rules live in UpdateManager.
        viewModel.checkForUpdates()
```

2. In `onResume`, right after `viewModel.refreshHomeIfStale()`:

```kotlin
        viewModel.checkForUpdates()
```

Keep `onResume`'s existing KDoc; extend it with one sentence: "It also nudges the update manager (non-forced — throttling and Data Saver live there)."

- [ ] **Step 5: Compile and assemble debug**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

Run: `.\gradlew.bat --console=plain :app:assembleDebug`
Expected: BUILD SUCCESSFUL (resource linking of `@xml/update_paths`, manifest merge).

Verify the merged debug manifest contains both additions:

```powershell
Get-ChildItem -Recurse app\build\intermediates\merged_manifests\debug -Filter AndroidManifest.xml |
    Select-String -Pattern "REQUEST_INSTALL_PACKAGES|fileprovider|FILE_PROVIDER_PATHS"
```

Expected: matches for `android.permission.REQUEST_INSTALL_PACKAGES`, `androidx.core.content.FileProvider`, `${applicationId}.fileprovider` resolved to `com.piroman.elara.fileprovider`, and `@xml/update_paths`.

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/data/update/UpdateInstaller.kt app/src/main/res/xml/update_paths.xml app/src/main/AndroidManifest.xml app/src/main/kotlin/com/piroman/elara/ui/MainViewModel.kt app/src/main/kotlin/com/piroman/elara/MainActivity.kt
git commit -m "feat: add update installer and app wiring"
```

---

### Task 4: "Update ready" dialog and Settings UPDATES card

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/UpdateReadyDialog.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/MainScaffold.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt`
- Test: create `app/src/test/kotlin/com/piroman/elara/ui/screens/UpdateStatusTextTest.kt`

**Interfaces:**
- Consumes: `MainViewModel.updateState`, `MainViewModel.checkForUpdates(force)` (Task 3); `UpdateInstaller.install(context, apkPath)` (Task 3); `GitHubRelease`, `UpdateState` (Task 1/2); Aura tokens `AuraSurface`, `AuraAccent`, `AuraOnAccent`, `AuraAccentText`, `AuraAccentSoft`, `AuraTextPrimary`, `AuraTextSecondary`, `AuraTextTertiary`, `AuraError`, `AuraOutline`; `Icons.Default.SystemUpdate` from `material-icons-extended:1.7.8`.
- Produces:
  - `@Composable fun UpdateReadyHost(viewModel: MainViewModel)` (package `com.piroman.elara.ui.components`)
  - `@Composable fun UpdateReadyDialog(release: GitHubRelease, onInstall: () -> Unit, onDismiss: () -> Unit)` (same package/file)
  - `internal fun updateStatusText(state: UpdateState): String` (package `com.piroman.elara.ui.screens`, top-level in `PlayerSettingsScreen.kt`)

- [ ] **Step 1: Write the failing copy test**

Create `app/src/test/kotlin/com/piroman/elara/ui/screens/UpdateStatusTextTest.kt`:

```kotlin
package com.piroman.elara.ui.screens

import com.piroman.elara.data.update.GitHubRelease
import com.piroman.elara.data.update.UpdateState
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateStatusTextTest {

    private val release = GitHubRelease(
        tagName = "v1.20.1",
        versionName = "1.20.1",
        title = "Elara v1.20.1",
        notes = "",
        htmlUrl = "",
        assetName = "Elara-v1.20.1.apk",
        assetUrl = "https://example.test/Elara-v1.20.1.apk",
        assetSizeBytes = 1234L,
        assetSha256 = null
    )

    @Test
    fun `status copy matches every update state`() {
        assertEquals("Update checks run automatically.", updateStatusText(UpdateState.Idle))
        assertEquals("Checking for updates…", updateStatusText(UpdateState.Checking))
        assertEquals("You're on the latest version.", updateStatusText(UpdateState.UpToDate))
        assertEquals("Updates paused — Data Saver is on.", updateStatusText(UpdateState.Paused))
        assertEquals(
            "Downloading Elara 1.20.1… 0%",
            updateStatusText(UpdateState.Downloading(release, 0f))
        )
        assertEquals(
            "Downloading Elara 1.20.1… 29%",
            updateStatusText(UpdateState.Downloading(release, 0.29f))
        )
        assertEquals(
            "Downloading Elara 1.20.1… 100%",
            updateStatusText(UpdateState.Downloading(release, 1f))
        )
        assertEquals(
            "Elara 1.20.1 is ready to install.",
            updateStatusText(UpdateState.ReadyToInstall(release, "/tmp/Elara-1.20.1.apk"))
        )
        assertEquals(
            "Download failed.",
            updateStatusText(UpdateState.Failed("Download failed."))
        )
    }
}
```

- [ ] **Step 2: Run the copy test to verify it fails**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.screens.UpdateStatusTextTest"`
Expected: FAIL — unresolved reference `updateStatusText`.

- [ ] **Step 3: Create `UpdateReadyDialog.kt`**

Create `app/src/main/kotlin/com/piroman/elara/ui/components/UpdateReadyDialog.kt`:

```kotlin
package com.piroman.elara.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.update.GitHubRelease
import com.piroman.elara.data.update.UpdateInstaller
import com.piroman.elara.data.update.UpdateState
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraOnAccent
import com.piroman.elara.ui.theme.AuraSurface
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary

/**
 * Overlays the "Update ready" dialog above whatever is on screen, including the
 * full-screen player.
 *
 * A leaf that collects [MainViewModel.updateState] itself: download progress
 * ticks on every whole-percent change, and collecting here keeps those
 * recompositions out of MainScaffold's root.
 *
 * "Later" is remembered per process through [rememberSaveable]; a cold start
 * forgets it and prompts once more while the update is still pending, and the
 * Settings UPDATES card remains the persistent route either way.
 */
@Composable
fun UpdateReadyHost(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.updateState.collectAsState()
    var dismissedVersion by rememberSaveable { mutableStateOf<String?>(null) }
    val ready = state as? UpdateState.ReadyToInstall ?: return
    if (ready.release.versionName == dismissedVersion) return

    UpdateReadyDialog(
        release = ready.release,
        onInstall = { UpdateInstaller.install(context, ready.apkPath) },
        onDismiss = { dismissedVersion = ready.release.versionName }
    )
}

@Composable
fun UpdateReadyDialog(
    release: GitHubRelease,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Update ready",
                color = AuraTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        },
        text = {
            Column {
                Text(
                    "Elara ${release.versionName} is downloaded and verified.",
                    color = AuraTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                val notes = release.notes.trim()
                if (notes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        notes,
                        color = AuraTextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onInstall,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuraAccent,
                    contentColor = AuraOnAccent
                )
            ) {
                Text("Install", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Later", color = AuraTextSecondary)
            }
        },
        containerColor = AuraSurface,
        shape = RoundedCornerShape(20.dp)
    )
}
```

Notes:
- Only Aura tokens — no literal `Color(...)` — so both light Aura and Midnight Aura render correctly.
- `ready` is a plain `val` captured from the delegated `state`, so smart-casting to `ReadyToInstall` works.
- `onDismissRequest = onDismiss` means back press or tapping outside counts as "Later".

- [ ] **Step 4: Add the host to `MainScaffold`**

In `app/src/main/kotlin/com/piroman/elara/ui/components/MainScaffold.kt`, inside the root `Box`, right after the `AnimatedVisibility(visible = isPlayerExpanded, ...) { ... }` block closes and before the root `Box` closes:

```kotlin
        // Layer 3: "Update ready" dialog, above the shell and full-screen player.
        UpdateReadyHost(viewModel = viewModel)
```

The tail of the file becomes:

```kotlin
                FullScreenPlayer(
                    viewModel = viewModel,
                    onDismiss = {
                        // Close the queue alongside the player. It renders inside
                        // the player's layer while expanded, so leaving the flag
                        // set would make it pop back into the shell on collapse.
                        viewModel.setQueueOpen(false)
                        viewModel.setPlayerExpanded(false)
                    },
                    onSettings = {
                        viewModel.setPlayerExpanded(false)
                        navController.navigate("player_settings")
                    }
                )
            }
        }

        // Layer 3: "Update ready" dialog, above the shell and full-screen player.
        UpdateReadyHost(viewModel = viewModel)
    }
}
```

`UpdateReadyHost` is in the same package (`com.piroman.elara.ui.components`), so no import is needed. Do not collect `updateState` in `MainScaffold` itself.

- [ ] **Step 5: Add the UPDATES card and status copy to `PlayerSettingsScreen`**

In `app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt`:

1. Add imports (neighbours shown for placement):
   - after `import androidx.compose.material.icons.filled.Speed`: `import androidx.compose.material.icons.filled.SystemUpdate`
   - after `import androidx.compose.material3.Icon`: `import androidx.compose.material3.Button` and `import androidx.compose.material3.ButtonDefaults`
   - after `import androidx.compose.material3.Text`: `import androidx.compose.material3.TextButton`
   - before `import com.piroman.elara.data.model.SpeedMode`: `import com.piroman.elara.BuildConfig`
   - after `import com.piroman.elara.data.model.ThemeMode`: `import com.piroman.elara.data.update.UpdateInstaller` and `import com.piroman.elara.data.update.UpdateState`
   - after `import com.piroman.elara.ui.theme.AuraAccentText`: `import com.piroman.elara.ui.theme.AuraError`
   - after `import androidx.compose.ui.unit.sp`: `import kotlin.math.roundToInt`

2. Update the class KDoc sentence to mention the new section: `Sections: APPEARANCE (theme), PLAYBACK (autoplay, smart shuffle, fade out, equalizer), NETWORK (data saver) and UPDATES (app updater).`

3. In the `LazyColumn`, right after the NETWORK `SettingsCard` item and before the footer spacer (`item { Spacer(modifier = Modifier.height(28.dp)) }`), insert:

```kotlin
                item { Spacer(modifier = Modifier.height(24.dp)) }

                item { SectionHeader("UPDATES") }

                item { UpdateCard(viewModel = viewModel) }
```

4. Append these two composables/helpers near the bottom (e.g. right before `DividerLine` or after it):

```kotlin
@Composable
private fun UpdateCard(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.updateState.collectAsState()
    val current = state
    val checkEnabled = current !is UpdateState.Checking &&
        current !is UpdateState.Downloading &&
        current !is UpdateState.ReadyToInstall

    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconPill(Icons.Default.SystemUpdate)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App updates",
                        color = AuraTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Elara ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        color = AuraTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = updateStatusText(current),
                color = if (current is UpdateState.Failed) AuraError else AuraTextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { viewModel.checkForUpdates(force = true) },
                    enabled = checkEnabled
                ) {
                    Text(
                        text = "Check now",
                        color = if (checkEnabled) AuraAccentText else AuraTextTertiary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (current is UpdateState.ReadyToInstall) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { UpdateInstaller.install(context, current.apkPath) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuraAccent,
                            contentColor = AuraOnAccent
                        )
                    ) {
                        Text("Install", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * One line of UPDATES-card status copy per manager state. Pure so the exact
 * strings (and the percent rounding) can be pinned by a JVM test.
 */
internal fun updateStatusText(state: UpdateState): String = when (state) {
    UpdateState.Idle -> "Update checks run automatically."
    UpdateState.Checking -> "Checking for updates…"
    UpdateState.UpToDate -> "You're on the latest version."
    UpdateState.Paused -> "Updates paused — Data Saver is on."
    is UpdateState.Downloading ->
        "Downloading Elara ${state.release.versionName}… ${(state.progress * 100f).roundToInt()}%"
    is UpdateState.ReadyToInstall -> "Elara ${state.release.versionName} is ready to install."
    is UpdateState.Failed -> state.message
}
```

Notes:
- `current` is a plain `val` copy of the delegated `state`, which lets Kotlin smart-cast it to `ReadyToInstall` inside the `if` and the `onClick` lambda.
- `roundToInt()` (not `toInt()`) because the manager stores progress as `pct / 100f`; `toInt()` would display 28% for 29%.
- The card reuses the file's existing private helpers (`SectionHeader`, `SettingsCard`, `IconPill`); no new helpers or previews, no navigation route.

- [ ] **Step 6: Run the copy test and compile**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.screens.UpdateStatusTextTest"`
Expected: PASS — 1 test.

Run: `.\gradlew.bat --console=plain :app:assembleDebug`
Expected: BUILD SUCCESSFUL. Fix any compile errors (missing import, smart-cast) before committing.

- [ ] **Step 7: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/components/UpdateReadyDialog.kt app/src/main/kotlin/com/piroman/elara/ui/components/MainScaffold.kt app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt app/src/test/kotlin/com/piroman/elara/ui/screens/UpdateStatusTextTest.kt
git commit -m "feat: add update ready dialog and settings card"
```

---

### Task 5: Release 1.20.0 (build 27) and full gate

**Files:**
- Modify: `app/build.gradle`

- [ ] **Step 1: Add the 1.20.0 changelog block and bump the version**

In `app/build.gradle`, directly above the line `        // 1.19.0 (build 26) - Midnight Aura dark theme + full-screen lyrics.`, insert:

```groovy
        // 1.20.0 (build 27) - In-app GitHub updater. Checks the public
        // Piroman09/Elara releases feed on start/resume and on manual Check now
        // (6 h throttle in `elara_updates` prefs), auto-downloads a newer
        // Elara-<ver>.apk into app-private filesDir/updates, verifies the
        // SHA-256 digest plus package, versionCode and signing certificate, and
        // offers one-tap install through a non-exported FileProvider and
        // Android's installer. Settings gains an UPDATES card (version/build,
        // status, Check now, Install); an Aura "Update ready" dialog announces a
        // finished download. Data Saver pauses automatic checks/downloads while
        // Check now overrides. New REQUEST_INSTALL_PACKAGES permission; no new
        // dependencies and no playback, queue, downloads, lyrics or theme changes.
        //
```

Then change the version lines:

```groovy
        versionCode = 26
        versionName = "1.19.0"
```

to:

```groovy
        versionCode = 27
        versionName = "1.20.0"
```

Leave `signingConfigs`, `buildTypes`, `verify-release-dex.gradle`, `proguard-rules.pro` and the `dependencies` block untouched.

- [ ] **Step 2: Run the full release gate**

Run (from the repo root, `JAVA_HOME=D:\Tools\jdk-21`):

```powershell
.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug
```

Expected: `BUILD SUCCESSFUL`; `:app:verifyReleaseDex` runs and passes (no new keep rules or gate entries); no test failures. Allow ~9 minutes.

- [ ] **Step 3: Verify the test totals and artifacts**

```powershell
$xmls = Get-ChildItem app\build\test-results\testDebugUnitTest\*.xml
$total = 0; $bad = 0
foreach ($x in $xmls) {
    $s = [xml](Get-Content $x.FullName -Raw)
    $total += [int]$s.testsuite.tests
    $bad += [int]$s.testsuite.failures + [int]$s.testsuite.errors + [int]$s.testsuite.skipped
}
"XML files: $($xmls.Count); tests: $total; failures/errors/skipped: $bad"
Get-Item app\build\outputs\apk\release\Elara.apk, app\build\outputs\apk\debug\Elara-debug.apk |
    Select-Object Name, Length, LastWriteTime
```

Expected: `XML files: 43; tests: 304; failures/errors/skipped: 0` (275 existing + 12 Task 1 + 16 Task 2 + 1 Task 4), both APKs exist with fresh timestamps, `Elara.apk` is the release build (previous release APK was 5,086,741 bytes; a modest increase is expected from the new classes/resources).

- [ ] **Step 4: Commit**

```powershell
git add app/build.gradle
git commit -m "release: in-app GitHub updater 1.20.0"
```

- [ ] **Step 5: Confirm the branch is clean and nothing unrelated was staged**

```powershell
git status --short
git log --oneline -8
```

Expected: only untracked/ignored tooling (`.workbuddy-ai/`, if present) remains; the last commits are the plan doc, the Task 1–4 commits, and the 1.20.0 release commit on top of `0993fe6`. Never `git add .` and never stage `.workbuddy-ai/`.

---

## Final handoff (after execution)

Report to the user, in this order:

1. **Commits:** plan doc + Task 1–4 feature commits + 1.20.0 release commit on `aura-redesign` (on top of `ead534d` 1.19.0 and spec commits `b0ac0f6`, `0993fe6`).
2. **Test evidence:** `XML files: 43; tests: 304; failures/errors/skipped: 0`, plus the full-gate `BUILD SUCCESSFUL` line including `:app:verifyReleaseDex`.
3. **Artifacts:** `app/build/outputs/apk/release/Elara.apk` (size) and debug APK path/size.
4. **What shipped:** updater engine in `com.piroman.elara.data.update`, manifest permission + FileProvider, Settings → UPDATES card, "Update ready" dialog, Data Saver pause/override behavior, 6 h throttle.
5. **Rulings recap** (from spec §9): tree-API Gson parsing (no new R8 keeps), `filesDir/updates` storage, 6 h throttle in `elara_updates`, no overlapping checks, "Later" per-process, no toggle/notifications, manual publishing, only manifest additions, post-update `UpToDate` startup, Data Saver pause/override.
6. **Device checklist:** point to spec §7 items 1–10 (manual install of 1.20.0 first; no-dialog check against the current `v1.17.6`; publishing a higher test release to exercise auto-download/dialog/install; Later/cold-restart; unknown-sources flow; cancel installer; offline; tamper/wrong-signer rejection; Data Saver on/off; light + Midnight Aura rendering and overlay over full-screen player).
7. **Publishing reminder:** new versions are picked up only from a non-draft, non-prerelease GitHub Release on `Piroman09/Elara` tagged `vX.Y.Z` with asset named `Elara-vX.Y.Z.apk`, signed with the committed `debug.keystore` (`signingConfigs.debug`) — 1.20.0 itself must be installed once by hand because earlier builds have no updater.
8. **Still open:** the user's earlier choice for finishing 1.18.0/1.19.0/1.20.0 — merge `aura-redesign` into `main`, open a PR, or keep the branch; do not merge or push without the user's answer.
