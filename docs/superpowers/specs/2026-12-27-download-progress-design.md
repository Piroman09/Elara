# Elara — download progress indicators (design)

- **Date:** 2026-12-27
- **Status:** Draft for approval
- **Target release:** 1.21.0 (versionCode 28), stacked on `main` (`492f23d`, 1.20.0)
- **Working branch:** `download-progress` (from `main`)
- **Scope owner:** user asked for visible download progress and picked option 1
  (inline on the song + a "Downloading" section on the Downloads screen)

## 1. Intent

Today, tapping **Download** on a song starts it and nothing visible happens. The
row never changes, and the Downloads screen only lists finished songs. The
progress number already exists inside `DownloadManager` (it polls the system
download agent about every 600 ms) — it just is not shown anywhere the user can
see it.

This change surfaces that progress:

1. **On the song itself** — the row, Home card, or full-screen player for a track
   that is downloading shows a slim progress bar and, when the size is known, a
   whole-percent label.
2. **On the Downloads screen** — a **Downloading** section at the top lists every
   track currently downloading, each with its own bar and percent.

No engine rewrite, no new dependencies, no data/format changes.

## 2. Goals

- Any song that is downloading shows live progress wherever that song is shown:
  Search results, playlist rows, Browse playlist rows, Home track cards, and the
  full-screen player's current song.
- The overflow menu's existing "Downloading…" item also shows the percent.
- The Downloads screen gets a **Downloading** section (above the saved summary)
  listing active downloads with title, artist, bar and percent; it disappears
  when nothing is downloading.
- Whole-percent labels are rounded, clamped and tabular so bars/labels do not
  twitch as digits change.
- When the server reports no total size, show an indeterminate bar and no
  percent — never a stuck `0%`.
- After an app restart, a system download that is still running resumes showing
  in the UI.
- Same Aura visual language in Light Aura and Midnight Aura; on-artwork surfaces
  use white on-artwork colours.
- All existing tests stay green, new pure tests are added, and the release DEX
  gate still passes.

## 3. Non-goals

- No cancel / pause / resume controls for downloads (the engine has none; not
  asked).
- No notification or status-bar progress; system downloads stay
  `VISIBILITY_HIDDEN`.
- No new "Queued" state: "Download all" stays sequential and queued tracks get
  their bar when their turn starts.
- No change to download resolution, URLs, storage, index/pending formats, Data
  Saver rules, playback, queue, lyrics, backup, or theme tokens.
- No persistent global download bar/banner (option 2) and no Downloads-screen-only
  variant (option 3).
- No inline error banners: a failed download simply leaves the Downloading
  section and its inline progress disappears; the row's menu continues to offer
  "Download failed — retry".
- No change to how many downloads can run at once.

## 4. Approaches considered

| # | Approach | Trade-off | Verdict |
|---|---|---|---|
| 1 | Inline progress on the song (row / card / player) + **Downloading** section on the Downloads screen | Progress appears right where you tapped and in one central list; small UI additions in several files | **Picked by user** |
| 2 | A slim persistent bar above the mini-player | Visible on every screen, but adds chrome everywhere and does not say which song | Rejected |
| 3 | Only a Downloading section on the Downloads screen | Simplest, but you have to open Downloads to see anything | Rejected |

## 5. Verified facts about today's code (2026-12-27)

- `DownloadManager` (`app/src/main/kotlin/com/piroman/elara/data/download/DownloadManager.kt`):
  - `State` = `Downloading(progress)`, `Done`, `Error(message)`;
    `states: StateFlow<Map<String, State>>` keyed by track id.
  - Taps call `download(track)`; batch `downloadAll` runs `downloadOne`
    sequentially with an 800 ms gap.
  - Transfer runs through the system `DownloadManager` (`watchSystem` polls every
    600 ms and sets progress only when `total > 0`; `-1f` is the sentinel while
    unknown) or the in-app OkHttp fallback (`transferDirect`, updates every
    ≥ 5%).
  - `setState` copies the map with `toMutableMap()` (a `LinkedHashMap`) and then
    puts/removes — iteration order is first-download order and is unchanged when
    a value is replaced.
  - Restart recovery: `reconcilePending()` queries the system agent and calls
    `watchSystem(track, …)` for still-running downloads — but `watchSystem` does
    not set an initial `Downloading` state, so a resumed download is invisible
    until a poll returns `total > 0` (never, if the size is unknown).
- Surfaces today:
  - List rows: `SearchTrackItem` (used by Search, Playlist detail normal mode and
    BrowsePlaylist) is an `AuraRow` with an overflow menu; it already receives
    `downloadState` and `isDownloaded` (resolved once per screen).
  - Home cards: `HomeTrackCard` (every Home track shelf) already receives
    `downloadState`; its overflow menu opens on long-press.
  - Full-screen player: `FullScreenPlayer` collects `downloadStates`; its
    overflow menu uses `TrackContextMenuItems`.
  - `TrackContextMenuItems`: "Downloading…" menu item with a 16 dp indeterminate
    spinner (the menu closes when Download is tapped, so it is almost never
    seen).
  - `DownloadsScreen`: shows only saved `entries`; in-progress tracks are absent.
    Its empty-state copy says "Tap the download icon on any song…", but there is
    no download icon anywhere — downloads live in the ⋮ menu.
  - `ui/components/DownloadButton.kt` (idle ring / determinate ring / done tick)
    is referenced nowhere in the app (dead since the 1.18 redesign).
- Tokens: `AuraAccent` (coral fill), `AuraAccentSoft` (tint), `AuraAccentText`
  (accent text), `AuraTextPrimary/Secondary`, `AuraDownload` (emerald, means
  "downloaded"); artwork surfaces use `Color.White` with alpha variants.
  `rememberReducedMotion()` exists (`LiveSpectrumBars.kt`).
- The Downloads screen already draws its storage usage bar by hand: 4 dp tall,
  2 dp radius, `AuraAccentSoft` track, `AuraAccent` fill.
- Compose BOM 2026.06.01 with Material3; no new dependency is needed. The repo
  has no Compose UI tests; testable logic lives in pure JVM helpers.

## 6. Design

### 6.1 Engine: one in-memory change + one visibility fix

1. `State.Downloading` carries its track:

   ```kotlin
   data class Downloading(val progress: Float, val track: Track) : State()
   ```

   - All three construction sites are inside `DownloadManager` (`doDownload`,
     `watchSystem`, `transferDirect`) and already have the `track`.
   - `State` is in-memory only (never serialized), so there is no persistence or
     format impact.
   - The progress contract is unchanged: `0f..1f` = known fraction; negative or
     NaN = unknown total (indeterminate).
   - This keeps `states` the single source of truth: the Downloads screen lists
     active downloads from the same map the rows already read; no second flow to
     drift.
2. `watchSystem` begins with `setState(track.id, State.Downloading(-1f, track))`
   so resumed downloads (app killed and reopened mid-download) appear
   immediately, indeterminate until the system agent reports a total.
3. New pure helpers (JVM-testable):
   - Top-level `internal fun activeDownloads(states: Map<String, DownloadManager.State>): List<DownloadManager.State.Downloading>`
     next to `repairIndex` / `repaired` — filters the map to `Downloading`
     entries, preserving map order (= start order).
   - New `data/download/DownloadProgressFormat.kt` (`internal object`, like
     `DownloadSizeFormat`):
     - `fraction(progress: Float): Float?` → `null` when progress is negative or
       NaN, else `progress.coerceIn(0f, 1f)`.
     - `percent(progress: Float): Int?` → `null` for indeterminate, else
       `(fraction * 100).roundToInt().coerceIn(0, 100)`.
     - `label(progress: Float): String?` → `"42%"`, or `null`.

   No change to polling intervals, the 5% direct-transfer gate, batch sequencing,
   file layout, index/pending formats, Data Saver, or URL resolution.

### 6.2 Shared progress bar — `AuraProgressBar`

New composable in `ui/components/AuraProgressBar.kt`:

```kotlin
AuraProgressBar(progress: Float?, modifier, color = AuraAccent, trackColor = AuraAccentSoft)
```

`progress = null` means indeterminate.

- Rounded pill track (50% corners) filled to `fraction` of its width; the fill
  animates with `animateFloatAsState` (~450 ms, linear easing) so the 600 ms
  poll reads as smooth motion.
- Indeterminate: a ~30% wide segment slides across the track in a repeating
  ~1.2 s loop. When `rememberReducedMotion()` is true, the segment is a static
  ~35% fill instead of animating.
- Height and radius come from the caller (3 dp in rows/player/Home bar, 4 dp in
  the Downloads section; a 2 dp radius matches the existing usage bar).
- Colours are parameters so on-artwork placements pass `Color.White` /
  `Color.White.copy(alpha = 0.28f)`.
- Accessibility: semantics expose progress (`progressSemantics`, determinate
  fraction or indeterminate), and nothing sets a live region — progress ticks
  every 600 ms must not interrupt TalkBack.

### 6.3 Where progress appears

#### (a) List row — `SearchTrackItem` / `AuraRow` (Search, Playlist detail, Browse)

```
┌──────────────────────────────────────────┐
│ [art]  Song title                     ⋮  │
│        Artist                            │
│        ━━━━━━━━━━━━░░░░░░░░░░░  42%      │
└──────────────────────────────────────────┘
```

- `AuraRow` gains optional `progress: Float? = null` (`null` = no progress line).
  When non-null it draws, inside the text column, a 3 dp `AuraProgressBar`
  (`weight(1f)`) with a right-aligned percent label (`label(progress)`, 11 sp
  SemiBold, tabular figures, min width ~34 dp so digits do not shift the bar).
- While `progress != null`, this line takes the `extraLine` slot (the source
  label returns when done) and fits inside the 44 dp artwork height (20 sp +
  16 sp + 4 dp gap + 3 dp bar = 43 dp) — no row-height jump.
- Indeterminate: bar only, no label.
- `SearchTrackItem` passes
  `progress = (downloadState as? DownloadManager.State.Downloading)?.progress`.

#### (b) Home track card — `HomeTrackCard`

```
┌──────────────┐
│         ↓42% │  dark glass pill, top-end ("42%" when known)
│   artwork    │
│▓▓▓▓▓▓▓▓▓░░░░░│  3 dp white bar on a subtle bottom scrim, bottom edge
└──────────────┘
  Song title
  Artist
```

- Only while downloading. Overlaid inside the rounded artwork clip, above the
  artwork and below the raised border: a 3 dp bar along the bottom edge (white
  fill on a white-28% track) over a short transparent → black(0.55) bottom
  gradient so it reads on bright covers; a percent pill at the top-end (black
  55% pill, small download icon + white 11 sp SemiBold text), shown only when
  determinate.
- Coexists with the now-playing equalizer overlay; click and menu behaviour are
  unchanged.

#### (c) Full-screen player — current song

```
Song title
Artist
↓ Downloading  ━━━━━━━━━━░░░░░░  42%
```

- Appears between the title/artist row and the seek section while the active
  track is downloading: white 3 dp bar on a white-28% track, a white-80%
  "Downloading" caption with a 14 dp download icon, and the white percent label
  when known. Hidden after completion or failure; remains visible above the
  lyrics stage while lyrics mode is open.
- Implemented as a small leaf composable that reads `downloadStates` itself, so
  600 ms progress ticks do not recompose the whole player.

#### (d) Overflow menu — `TrackContextMenuItems` (all menus, including the player's)

- The inert "Downloading…" item becomes `"Downloading… 42%"` when determinate;
  the leading 16 dp ring becomes a determinate `CircularProgressIndicator` for a
  known fraction and stays indeterminate otherwise. Text colour stays
  `AuraTextSecondary`.

#### (e) Downloads screen — "Downloading" section

```
Downloads

Downloading
Song A                                      42%
Artist A
━━━━━━━━━━━━━━━━━━━━━━━━━━━░░░░░░░░░░░░░░░░░░

Song B                                      18%
Artist B
━━━━━━━━░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░

┌ Downloads ───────────────────────────────┐
│ 130 songs · 520.0 MB                     │
│ ███████░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░  │
└──────────────────────────────────────────┘
```

- Placed directly under the large "Downloads" title, above the saved summary
  card; shown only when `activeDownloads(states)` is non-empty (start order,
  newest last).
- Header uses `AuraSectionHeader("Downloading")`. Each row: title (15 sp
  SemiBold, primary) with a right-aligned whole percent (13 sp SemiBold,
  `AuraAccentText`, tabular; omitted while indeterminate), artist (12 sp,
  secondary), then a full-width 4 dp `AuraProgressBar`.
- Rows are not clickable (there is no action yet; no cancel).
- Empty-state rule: the "Nothing saved offline yet" placeholder is shown only
  when there are **no saved tracks and no active downloads**. With active
  downloads and nothing saved, the user sees the Downloading section and the
  0-song summary card, not a contradictory placeholder. When a download
  completes it moves into the saved list.
- Copy fix while here: the empty-state line becomes "Open the menu on any song
  and choose Download to keep it available without a connection." (today it
  points at a download icon that does not exist).

### 6.4 Behaviour and edge cases

- **Completion:** state → `Done`, entries updated; inline bar/percent vanish, the
  Downloads row leaves "Downloading" and appears in the saved list.
- **Failure:** state → `Error`; inline progress and the Downloading row vanish;
  the menu shows "Download failed — retry" as today.
- **Restart mid-download:** `reconcilePending` → `watchSystem` sets
  `Downloading(-1f, track)` immediately → indeterminate bar until bytes/total
  are known, then a percent.
- **Unknown total** (no Content-Length): indeterminate bar with no percent on
  every surface.
- **Concurrent taps:** independent entries, each with its own bar and percent;
  Downloads lists all of them in start order.
- **"Download all" (batch):** remains sequential; the transferring track shows
  progress, queued tracks show nothing until their turn starts (explicit
  non-goal: no Queued state).
- **Duplicate ids on a screen** (Home shelves and playlists may repeat a track):
  every visible copy shows the same state; Downloads lists each active id once
  because the map is keyed by id.
- **Data Saver:** unchanged — a single download is not gated; a batch is still
  blocked in `MainViewModel`.
- **Themes:** all new non-artwork UI uses Aura tokens, so it works in Light Aura
  and Midnight Aura; artwork overlays are white/black scrims independent of the
  theme. Existing colours, spacing and layouts outside the new elements are
  unchanged; Light Aura outside these elements stays pixel-identical.
- **Dead code:** delete unreferenced `ui/components/DownloadButton.kt` (its
  ring/check states are superseded and nothing calls it). No other cleanup.

### 6.5 What the builder still owns

The exact composable/file split (`AuraProgressBar`, a small private
`DownloadingRow` in `DownloadsScreen`, helper placement), animation curves and
timings, spacing fine-tuning, import order, naming, and test names.

## 7. Files expected to change

- `data/download/DownloadManager.kt` — `Downloading` carries `Track`;
  `watchSystem` initial state; `activeDownloads(states)`.
- `data/download/DownloadProgressFormat.kt` (new) — `fraction` / `percent` /
  `label`.
- `ui/components/AuraProgressBar.kt` (new).
- `ui/components/AuraRow.kt` — optional `progress` line.
- `ui/components/TrackContextMenu.kt` — percent + determinate ring.
- `ui/components/FullScreenPlayer.kt` — current-track download progress leaf.
- `ui/screens/SearchScreen.kt` — `SearchTrackItem` passes progress (covers Search,
  Playlist detail, Browse).
- `ui/screens/HomeScreen.kt` — `HomeTrackCard` overlay.
- `ui/screens/DownloadsScreen.kt` — Downloading section, empty-state rule, copy
  fix.
- `ui/components/DownloadButton.kt` — delete (dead).
- `app/build.gradle` — version 1.21.0 / versionCode 28 + changelog entry.
- `app/src/test/kotlin/com/piroman/elara/data/download/DownloadProgressFormatTest.kt`
  (new) — pure tests.

## 8. Testing and verification

- JVM unit tests (`DownloadProgressFormatTest`): `fraction` (negative/NaN → null,
  clamping, in-range passthrough), `percent` (rounding, 0/100 bounds, null),
  `label` strings, `activeDownloads` (only `Downloading`, order preserved,
  track + progress carried, empty input). The 304 existing tests stay green.
- Full gate (repo root, `JAVA_HOME=D:\Tools\jdk-21`):
  `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug`;
  `:app:verifyReleaseDex` reports OK; test XML totals reported; release and debug
  APKs built. `proguard-rules.pro`, `verify-release-dex.gradle`, the manifest,
  and `res/` stay untouched.
- Device checklist (user, no emulator in this environment):
  1. Download a song from a Search / playlist row → bar + percent appear on that
     row; ⋮ menu says "Downloading… N%".
  2. Download from a Home card → bottom-edge bar + percent pill; both disappear
     on completion.
  3. Download the current song from the full-screen player → labelled bar under
     the artist; also visible in lyrics mode; gone when done.
  4. Start three downloads quickly → Downloads screen "Downloading" lists all
     three with their own bars/percents; each leaves the section as it finishes
     and appears in the saved list.
  5. "Download all" on a playlist → progress on the track currently transferring,
     one at a time.
  6. Open Downloads while downloads run and nothing is saved → Downloading
     section shown, no empty-state placeholder; completes into the saved list.
  7. Kill the app mid-download, reopen → download reappears (indeterminate bar,
     then percent) and finishes.
  8. Break a download (e.g. go offline mid-transfer) → progress disappears, menu
     offers retry, Downloading row drops.
  9. Light Aura + Midnight Aura, bright and dark artwork: all bars/labels
     legible; no light-theme regressions elsewhere.
  10. System animator scale 0: indeterminate bar is static; determinate still
      fills.
  11. TalkBack: no repeated interruptions while progress ticks; bar state is
      readable.
  12. Data Saver on: "Download all" is still blocked with the existing toast; a
      single download still works and shows progress.

## 9. Release and decisions (please check)

- Target **1.21.0 / versionCode 28** plus a changelog entry, built from merged
  `main` with the same committed debug keystore. After a green gate: merge
  `download-progress` into `main`, push to `origin` (`Piroman09/Elara`), and
  publish GitHub Release `v1.21.0` with `Elara-v1.21.0.apk` (1.20.0 installs then
  pick it up through the in-app updater).
- Calls I made (all reversible — flag any you would do differently):
  1. `State.Downloading` embeds its `Track` (single source of truth) rather than
     adding a second flow.
  2. Percent is whole-number rounded, clamped 0–100 and tabular; indeterminate
     shows the bar only (no fake `0%`).
  3. In list rows the progress line replaces the source `extraLine` while
     downloading, so the row height never changes.
  4. The full-screen player gets the labelled progress row under the artist, not
     just a menu entry.
  5. The Downloads empty-state placeholder hides while downloads are active, and
     its stale "download icon" copy is corrected.
  6. Delete the unreferenced `DownloadButton.kt`.
  7. No "Queued" state for batch downloads; no cancel control yet.
  8. Version bumped to 1.21.0 (build 28) as part of the feature.
