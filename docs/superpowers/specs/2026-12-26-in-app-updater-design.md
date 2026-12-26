# Elara in-app updater — design

- **Date:** 2026-12-26
- **Status:** Draft for approval
- **Target release:** 1.20.0 (versionCode 27), stacked on 1.19.0 (`ead534d`) on branch `aura-redesign`
- **Scope owner:** user chose the release source (`Piroman09/Elara` GitHub Releases), the flow (auto-download + one-tap install), and the engine (in-app `UpdateManager`, no WorkManager)

## 1. Intent

Elara is sideloaded. Today a new version exists only as a GitHub Release the user
has to notice, download and install by hand — that is how `v1.17.6` was
published. Once a user is on a build containing this feature:

1. the app notices a newer release on the public repo `Piroman09/Elara` by itself;
2. it downloads the release APK in the background and verifies it;
3. it prompts **once** with an Aura "Update ready" dialog, and the user taps
   **Install** → Android's own installer confirmation → app updates in place;
4. Player settings gets an **UPDATES** card with the installed version, status,
   progress, **Check now**, and **Install** when a download is ready.

Android does not allow an ordinary sideloaded app to replace itself with zero
user interaction. The single system-installer tap is the floor; everything
before it is automatic.

## 2. Goals

- Detect a newer release from `https://api.github.com/repos/Piroman09/Elara/releases/latest`
  with no GitHub account, token, or secret in the APK.
- Automatically download the release APK and verify it before offering install.
- Survive restarts: a downloaded, verified APK stays "ready to install" until
  installed or superseded.
- One-tap hand-off to Android's package installer, including the "Install
  unknown apps" permission flow.
- Settings → UPDATES card with current version/build, live status, **Check now**
  and (when ready) **Install**.
- No new Gradle dependencies. No changes to playback, queue, downloads,
  persistence, theme, or lyric code. All 275 existing tests stay green; the
  release DEX gate (`verifyReleaseDex`) still passes.
- Respect the app's existing **Data Saver** setting: while it is on, automatic
  checks and downloads pause; an explicit **Check now** still works.
- Fail safely: a partial, tampered, wrong-package or wrong-signer APK is never
  offered to the installer.

## 3. Non-goals

- **No checks while the app is closed** — no WorkManager, no periodic background
  worker, no update notification (user picked approach A below).
- **No silent install** — device-owner/root installs are out of scope.
- No beta/nightly/prerelease channels, staged rollouts, delta updates,
  downgrades, or rollback.
- No separate "auto-update" toggle: updates are always on except that the
  existing Data Saver setting pauses automatic work, as chosen.
- No automated release publishing (tag-triggered workflow). Publishing stays a
  manual step like `v1.17.6`; see §8.
- No changes to playback, queue, downloads, lyrics, theme tokens, or existing
  preferences (`elara_settings` is not touched).

**Anti-goals:** shipping a GitHub token in the APK; trusting a download just
because it arrived over TLS; installing an APK signed by a different key;
blocking startup or the UI thread on network I/O; nagging the user with repeated
dialogs.

## 4. Verified facts and constraints

These were checked against the live repo and the working tree on 2026-12-26:

- **Public release source:** `https://github.com/Piroman09/Elara` is public,
  default branch `main`. Latest (and only) release is **`v1.17.6`**:
  - tag `v1.17.6`, name `ELARA v1.17.6`, body is plain-text bullet notes;
  - one asset `Elara-v1.17.6.apk`, 4,047,844 bytes, content type
    `application/vnd.android.package-archive`, `browser_download_url`
    `https://github.com/Piroman09/Elara/releases/download/v1.17.6/Elara-v1.17.6.apk`;
  - the API exposes `digest: "sha256:12e6e7f4…"` on the asset (SHA-256 of the
    downloaded file matched it).
  - `GET /repos/Piroman09/Elara/releases/latest` and the asset URL both work
    unauthenticated. Unauthenticated API budget is 60 requests/hour/IP.
- **Private dev repo:** `origin` is `Piroman09/Elara-private-`, which is private.
  The app never calls it; it cannot be read without a credential, and none will
  be embedded.
- **Signing compatibility:** the published `v1.17.6` APK and the local 1.19.0
  release APK are both signed by the same certificate — SHA-256
  `2b315ce8…7317b29`, the committed `debug.keystore`. Future releases must keep
  `signingConfig = signingConfigs.debug`, or in-place update breaks.
- **App baseline:** `applicationId`/`namespace` `com.piroman.elara`; minSdk 26,
  targetSdk 34, compileSdk 36; `BuildConfig` enabled; OkHttp 4.12.0, Gson
  2.10.1, `androidx.core:core-ktx:1.12.0` already present (FileProvider and
  `PackageInfoCompat` included); coroutines available via lifecycle-runtime-ktx.
- **Current structure:**
  - `MainActivity` is the single Compose activity; `MainViewModel` is an
    `AndroidViewModel` holding app singletons; `MainScaffold(viewModel)` owns
    the root `Box`, NavHost, queue drawer and full-screen player.
  - `PlayerSettingsScreen(viewModel, onBack)` is a `LazyColumn` with
    `SectionHeader` / `SettingsCard` / `IconPill` helpers and sections
    APPEARANCE → PLAYBACK → NETWORK → footer. Only Aura tokens are used, so it
    renders in both light Aura and Midnight Aura.
  - Dialogs are Material3 `AlertDialog` styled with Aura tokens (see
    `SourceSettingsDialog.kt`).
  - Manifest has `INTERNET` and `POST_NOTIFICATIONS`; it has **no**
    `REQUEST_INSTALL_PACKAGES`, no `<provider>`, and `res/xml/` does not exist.
- **R8 / DEX gate:** `app/verify-release-dex.gradle` asserts that every
  Gson-reflected model survives R8. The updater will parse GitHub JSON with
  Gson's tree API (`JsonParser`) rather than reflective data classes, so no new
  keep rules or gate entries are needed.

## 5. Approaches considered

| # | Approach | Trade-off | Verdict |
|---|---|---|---|
| A | **In-app `UpdateManager`** (app-scoped singleton, `StateFlow`, OkHttp, coroutine download, in-app dialog + Settings card) | No new dependency, fits existing ViewModel/singleton structure, full control over verification; checks only while the app is open | **Chosen by user** |
| B | **WorkManager background updater** (periodic worker + notification + receiver) | Checks while app is closed, but adds `androidx.work`, a notification channel, permission/runtime handling, and receiver plumbing; final install still needs a tap | Rejected by user |
| C | Check first, download only on user tap | Less mobile-data use, but not the hands-off flow requested | Rejected by user |
| D | Authenticate to the private repo with a token | Would let the app read `Elara-private-`, but requires embedding a secret in every APK | Rejected — security non-starter |

## 6. Design

### 6.1 Release feed: parsing and version decision

Package `com.piroman.elara.data.update` (pure Kotlin, JVM-testable, no Android
imports except where noted).

**Request** (in the network layer of `UpdateManager`):

```
GET https://api.github.com/repos/Piroman09/Elara/releases/latest
Accept: application/vnd.github+json
X-GitHub-Api-Version: 2022-11-28
User-Agent: Elara/<BuildConfig.VERSION_NAME>
```

Timeouts: connect 10 s, read 15 s, call 30 s. Only HTTP 200 with a JSON object
is a successful check; 403/404/429/5xx, IO errors, and invalid JSON are check
failures. No auth header, no token, no logging of response bodies.

**`GitHubRelease`** — the only release shape the rest of the app sees:

| Field | Source / rule |
|---|---|
| `tagName` | `tag_name` (required, non-blank) |
| `versionName` | `tagName` with one leading `v`/`V` stripped |
| `title` | `name` if non-blank, else `tagName` |
| `notes` | `body` or `""` |
| `htmlUrl` | `html_url` or `""` |
| `assetName` | chosen asset's `name` |
| `assetUrl` | chosen asset's `browser_download_url`; must start with `https://` |
| `assetSizeBytes` | asset `size` (0 if missing/negative) |
| `assetSha256` | asset `digest` of form `sha256:<64 hex>` (lower-cased), else `null` |

**`GitHubReleaseParser.parse(json: String): GitHubRelease?`** uses Gson's
`JsonParser.parseString` tree API (no reflective data classes). Returns `null`
for malformed JSON, missing/blank `tag_name`, no usable APK asset, or a
non-HTTPS asset URL. **Asset choice:** prefer the asset whose name equals
`Elara-<tagName>.apk` (e.g. `Elara-v1.20.0.apk`), else the first asset whose
name ends with `.apk` (case-insensitive). Ignore assets whose URL is not HTTPS.

**`isNewerVersion(candidate: String, current: String): Boolean`** — both are
dot-separated numeric version names (leading `v`/`V` tolerated on `candidate`);
missing trailing components count as 0; components compare numerically
(`1.10.0 > 1.9.9`). Any non-numeric/empty component → `false`. Equal → `false`.
So the installed 1.19.0/1.20.0 ignores `v1.17.6` and accepts `v1.20.1`.

The manager treats the release as an update only when
`isNewerVersion(release.versionName, BuildConfig.VERSION_NAME)` is true.
(The downloaded APK's `versionCode` is independently enforced in §6.3.)

### 6.2 State model and `UpdateManager`

```kotlin
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object Paused : UpdateState       // automatic work paused by Data Saver
    data class Downloading(val release: GitHubRelease, val progress: Float) : UpdateState
    data class ReadyToInstall(val release: GitHubRelease, val apkPath: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}
```

- `UpdateManager` is an app-scoped singleton (`getInstance(context)`, like the
  other managers) holding a `CoroutineScope(SupervisorJob() + Dispatchers.IO)`
  and exposing `val state: StateFlow<UpdateState>`. All public calls are
  main-safe; all network/file work runs on `Dispatchers.IO`.
- **Trigger:** `checkForUpdates(force: Boolean = false)`.
  - `MainActivity`/`MainViewModel` calls it with `force = false` on app start
    and on `onResume`; manual **Check now** calls it with `force = true`.
  - A check is ignored while the state is `Checking`, `Downloading`, or
    `ReadyToInstall` (so a verified pending update is never overwritten), and a
    single in-flight guard prevents overlapping checks/downloads. A download
    already in progress is allowed to finish if Data Saver is switched on
    mid-download; a `ReadyToInstall` update remains installable regardless of
    Data Saver; `Paused` never shows a dialog.
  - **Data Saver:** `UpdateManager` reads the existing app-wide
    `DataSaverPreferences` (`elara_data`). When Data Saver is on, a non-forced
    call skips the network check and download, does **not** touch
    `last_check_ms`, and sets the state to `Paused` (unless the state is
    `Checking`/`Downloading`/`ReadyToInstall`, handled above). Manual
    `force = true` (Check now) bypasses Data Saver for that attempt, including
    its resulting download. `MainViewModel.setDataSaver(...)` calls
    `checkForUpdates(force = false)` after saving, so turning Data Saver on
    immediately yields `Paused` and turning it off immediately runs an auto
    check when the interval allows; the next app start/resume also retries.
    Metered connections without Data Saver do not block auto-download.
  - Non-forced checks run only when `now - last_check_ms >= CHECK_INTERVAL_MS`
    (**6 hours**). `last_check_ms` lives in a new `SharedPreferences` file
    `elara_updates` (key `last_check_ms`); `elara_settings` is untouched.
  - Every completed attempt (up-to-date, update found, or failure) records
    `last_check_ms`; `force = true` ignores the interval.
- **Check → download flow (automatic):**
  1. `Checking` → fetch + parse + version compare.
  2. Not newer / no release → `UpToDate`.
  3. Newer → `Downloading(release, progress)` and immediately download.
- **Download:** stream `assetUrl` (HTTPS only) to
  `filesDir/updates/Elara-<versionName>.apk.part`; progress = bytes written /
  total (Content-Length or `assetSizeBytes`; 0f if unknown), emitted only on
  whole-percent changes to avoid flooding the flow. On completion rename to
  `Elara-<versionName>.apk` and save the successful raw release JSON as
  `filesDir/updates/pending.json` (so release notes survive a restart without
  another network call). On any network/IO/HTTP error: delete the `.part` file
  and go to `Failed`.
- **Verification (mandatory, before `ReadyToInstall`):**
  1. **SHA-256:** if `assetSha256 != null`, the file's SHA-256 must equal it;
     mismatch → delete APK and `pending.json`, `Failed`.
  2. **APK archive checks** (`UpdateApkVerifier`, Android layer): using
     `PackageManager.getPackageArchiveInfo` + `PackageInfoCompat` (works on
     API 26+):
     - package name == `com.piroman.elara`;
     - archive `versionCode` > installed `BuildConfig.VERSION_CODE`;
     - the archive's signing certificate set equals the installed app's signing
       certificate set.
     Any failure → delete artifacts, `Failed("Update failed verification")`.
  3. All checks pass → `ReadyToInstall(release, apkPath)`.
- **Startup recovery:** on init, the manager inspects `filesDir/updates/`:
  - if `pending.json` parses and its `Elara-<version>.apk` exists and passes
    §6.2 verification (its `versionCode > installed`) → `ReadyToInstall`
    without network;
  - if `pending.json` parses and its release is no longer newer than the
    installed build (the pending APK's `versionCode <= installed`, i.e. that
    update has just been installed) → delete the pending artifacts and set
    `UpToDate` with **no** network call, so the first launch after updating
    reads "You're on the latest version." even inside the 6 h throttle;
  - anything else invalid or partial is deleted and the state stays `Idle`
    (the normal launch check then applies);
  - stale files for other versions are removed (single pending update at a
    time). After a successful update, the next launch deletes the old APK
    automatically.
- **Failures:** `Failed(message)` carries a short user-safe message
  ("Couldn't reach GitHub", "Update check failed", "Download failed", "Update
  failed verification"). Auto checks never show a dialog on failure; the
  Settings card shows it and the next interval/Check now retries. A failure
  during a check never clears an existing `ReadyToInstall` (checks are skipped
  in that state anyway).
- No wake locks, no foreground service, no WorkManager; if the process dies
  mid-download, the partial file is discarded on next launch and the next check
  re-downloads.

### 6.3 Verification, security and install flow

- **Network:** only `https://api.github.com` and the HTTPS asset URL are used;
  OkHttp follows GitHub's redirect to its object CDN. Non-HTTPS asset URLs are
  rejected by the parser. No credentials anywhere in the APK.
- **`UpdateInstaller.install(context, apkPath)`** (Android layer):
  - If `!packageManager.canRequestPackageInstalls()`: open
    `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` for
    `package:com.piroman.elara` (with `FLAG_ACTIVITY_NEW_TASK`) so the user can
    allow "Install unknown apps"; the dialog/Settings card stays as-is and the
    user taps **Install** again on return. No auto re-launch is attempted.
  - Otherwise create the content URI with
    `FileProvider.getUriForFile(context, "com.piroman.elara.fileprovider", file)`
    and start `Intent(ACTION_VIEW)` with type
    `application/vnd.android.package-archive` and flags
    `FLAG_GRANT_READ_URI_PERMISSION or FLAG_ACTIVITY_NEW_TASK`. Android shows
    its own confirmation/update prompt; no silent install.
- **Manifest changes:**
  - `<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />`
  - a non-exported `androidx.core.content.FileProvider` with authority
    `${applicationId}.fileprovider`, `grantUriPermissions="true"`, and
    `@xml/update_paths` meta-data.
- **New resource:** `app/src/main/res/xml/update_paths.xml` with
  `<files-path name="updates" path="updates/" />`.
- Existing permissions/cleartext setting are otherwise untouched.

### 6.4 UI and wiring

- **`MainViewModel`:** exposes `val updateState: StateFlow<UpdateState>` from
  `UpdateManager` and `fun checkForUpdates(force: Boolean = false)`;
  `setDataSaver(...)` keeps persisting as today and then calls
  `checkForUpdates(force = false)` so Data Saver changes take effect at once.
- **`MainActivity`:** calls `viewModel.checkForUpdates()` on create and in
  `onResume()` (both non-forced; throttling lives in the manager).
- **`MainScaffold`:** collects `updateState` at the root `Box` (so it overlays
  screens and the full-screen player). It keeps a `rememberSaveable`
  `dismissedVersion` and shows **`UpdateReadyDialog`** when the state is
  `ReadyToInstall` and `release.versionName != dismissedVersion`.
  - `UpdateReadyDialog`: Material3 `AlertDialog` styled with Aura tokens (same
    family as `SourceSettingsDialog`); title **"Update ready"**; body line
    **"Elara `<versionName>` is downloaded and verified."**; if `notes` is
    non-blank, a scrollable release-notes block (capped height); confirm
    **"Install"** (launches `UpdateInstaller.install`), dismiss **"Later"**
    (records `dismissedVersion`; the dialog returns on the next cold start
    while still uninstalled, and the Settings card remains available).
- **`PlayerSettingsScreen`:** after the NETWORK card and before the footer, add
  `SectionHeader("UPDATES")` and a `SettingsCard` row (reusing `IconPill`,
  `Icons.Default.SystemUpdate`, `AuraTextPrimary`/`AuraTextSecondary`,
  `AuraAccent` accents):
  - title **"App updates"**;
  - version line **"Elara `<versionName>` (build `<versionCode>`)"**;
  - status line by state:
    - `Idle` → "Update checks run automatically."
    - `Checking` → "Checking for updates…"
    - `UpToDate` → "You're on the latest version."
    - `Paused` → "Updates paused — Data Saver is on."
    - `Downloading` → "Downloading Elara `<version>`… `<pct>`%"
    - `ReadyToInstall` → "Elara `<version>` is ready to install."
    - `Failed` → the failure message;
  - actions: text button **"Check now"** (calls `checkForUpdates(force = true)`,
    disabled while `Checking`, `Downloading`, or `ReadyToInstall`) and, only
    when `ReadyToInstall`, a primary **"Install"** button (calls
    `UpdateInstaller.install`).
- All new UI uses Aura tokens only (works in light Aura and Midnight Aura),
  respects existing typography and 48 dp touch targets, and adds no navigation
  route.

### 6.5 What the builder still owns

- Exact file/class split inside `data/update/` and `ui/components/`, and the
  dependency-injection seams that make `UpdateManager` JVM-testable (fake
  fetcher/downloader/store/verifier/clock; real implementations wrap OkHttp,
  SharedPreferences/files, and `PackageManager`).
- Exact test count and test file names (see §7 for the required cases).
- Minor copy wording and visuals consistent with the surrounding Aura UI.

## 7. Testing and verification

- **Existing suite:** all 275 unit tests stay green; none removed or weakened.
- **New JVM unit tests** (pure Kotlin, no Android framework, no network, no new
  test dependencies):
  1. `GitHubReleaseParser`: the real `v1.17.6` payload parses correctly
     (version `1.17.6`, asset `Elara-v1.17.6.apk`, HTTPS URL, size 4,047,844,
     `sha256` extracted, notes kept); a newer hypothetical payload; missing or
     malformed `digest` → `assetSha256 == null`; malformed JSON, missing/blank
     `tag_name`, missing APK asset, or `http://` asset URL → `null`; prefers
     `Elara-<tag>.apk` when several APK assets exist.
  2. `isNewerVersion`: `1.20.0 > 1.19.0`, equal → false, `1.10.0 > 1.9.9`,
     `2.0 > 1.99.99`, leading `v`, `1.20` vs `1.20.0` equal, non-numeric/empty
     → false.
  3. SHA-256 file hashing: known vectors (empty file, `"abc"`, a temp file) and
     mismatch detection.
  4. `UpdateManager` state machine with fakes: fresh newer release →
     `Downloading` → `ReadyToInstall`; up-to-date; non-forced check within 6 h
     skips network while `force` bypasses; failure → `Failed`; check ignored
     while `Checking`/`Downloading`/`ReadyToInstall`; digest mismatch or
     verifier rejection → `Failed` with artifacts deleted; startup recovery of
     a verified pending APK; startup recovery sets `UpToDate` without network
     when the pending APK is now `<= installed`; stale/partial file cleanup;
     progress mapping; Data Saver on → non-forced call sets `Paused` without
     network and without touching `last_check_ms`; `force` bypasses Data Saver
     and downloads; `ReadyToInstall` survives Data Saver on; Data Saver off
     lets the next automatic call run normally.
- **Build gates (release task):**
  - `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug`
    succeeds; `:app:verifyReleaseDex` passes with no new keep-rule/gate entries.
  - Version bumped to `1.20.0` / `versionCode 27` with a 1.20.0 changelog block.
- **Device checklist (manual, user):**
  1. Install 1.20.0 manually over 1.19.0 or `v1.17.6` (same signing key) — data
     intact, no signature error when later updating.
  2. Without a newer release (latest is `v1.17.6`), launch shows no dialog;
     Settings → UPDATES shows "You're on the latest version." and the installed
     version/build; **Check now** works.
  3. Publish a higher test release on `Piroman09/Elara` (e.g. `v1.20.1`, asset
     `Elara-v1.20.1.apk` built from the same keystore): launch the app with no
     interaction → it auto-checks and downloads; the "Update ready" dialog
     appears with the version and notes.
  4. **Later** dismisses the dialog; Settings still shows "ready to install"
     with **Install**; a cold restart re-shows the dialog once; the downloaded
     APK is not downloaded again.
  5. **Install** opens Android's installer; on first use, allow "Install unknown
     apps" for Elara, return, tap Install again; confirm the update installs
     over the existing app, keeps data, and the app relaunches as 1.20.1; next
     launch reports up-to-date and removes the old APK.
  6. Cancelling Android's installer leaves the app on the old version with the
     update still ready.
  7. Airplane mode / blocked network: no crash, no dialog, Settings shows the
     failure; **Check now** retries; returning to the app within 6 h does not
     re-hit GitHub.
  8. A tampered APK (wrong digest) or an APK signed with a different key is
     rejected and never reaches the installer.
  9. Data Saver on: launch/resume skips GitHub and the UPDATES card shows
     "Updates paused — Data Saver is on."; **Check now** still checks,
     downloads and offers Install; turning Data Saver off triggers an automatic
     check when the 6 h interval allows; an already ready update stays
     installable while Data Saver is on.
  10. Light Aura and Midnight Aura rendering of the dialog and UPDATES card,
      large font scale, and an update finishing while the full-screen player /
      lyrics are open (dialog overlays, playback unaffected before install).

## 8. Release and rollout

- **Version:** 1.20.0 (versionCode 27) on `aura-redesign` on top of 1.19.0
  (`ead534d`); changelog block added above 1.19.0 in `app/build.gradle`.
- **First updater build:** 1.20.0 itself must be installed once by hand (as
  before). Builds ≤ 1.19.0 have no updater. From 1.20.0 onward, new versions
  are picked up automatically.
- **Publishing (manual for now):** create a non-draft, non-prerelease GitHub
  Release on `Piroman09/Elara` tagged `vX.Y.Z` with an asset named
  `Elara-vX.Y.Z.apk` built with the committed `debug.keystore`; `/releases/latest`
  ignores drafts and prereleases. Automating this (tag-triggered workflow) is
  out of scope for this change.
- **Signing:** never replace `debug.keystore`/`signingConfigs.debug` without a
  migration plan; a different signer cannot install over an existing Elara.
- **Build metadata:** the first release after 1.20.0 published with a higher
  `versionName` and `versionCode` is the acceptance test for the whole chain.

## 9. Decisions taken in this design (please check)

1. **Documentation and code:** parser uses Gson's tree API, not reflective data
   classes, so `proguard-rules.pro` and `verifyReleaseDex` need no new entries.
2. **Storage:** pending APK + raw release JSON live in app-private
   `filesDir/updates/`; verification always runs again on startup; stale files
   are cleaned automatically.
3. **Cadence:** throttled to 6 h, persisted in new prefs file `elara_updates`
   (`last_check_ms`); failures also consume the interval; manual Check now
   forces.
4. **No overlapping checks:** checks are ignored while checking, downloading,
   or ready to install (a pending verified update is never overwritten).
5. **Prompting:** dialog appears when a download becomes ready and on cold
   start while ready; "Later" is per-process only; Settings card is the
   persistent route.
6. **No auto-update toggle** and **no update notifications** (in-app only).
7. **Release publishing stays manual**; this change only consumes
   `Piroman09/Elara` releases.
8. **Scope:** new `REQUEST_INSTALL_PACKAGES` permission and a FileProvider are
   the only manifest additions; no new Gradle dependencies.
9. **Post-update startup:** startup recovery that discards a pending APK whose
   `versionCode <= installed` sets `UpToDate` with no network call, so the
   first launch after updating reads "You're on the latest version." even
   inside the 6 h throttle.
10. **Data Saver:** automatic checks/downloads pause while Data Saver is on
    (`Paused` state; manual **Check now** overrides for that attempt; in-flight
    and ready updates are unaffected; toggling Data Saver off triggers an
    automatic check). Metered connections without Data Saver do not block
    auto-download.
