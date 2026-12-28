# Elara UI Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace Elara's Aura UI in place with the approved light/dark Elara visual system, matching the 12 mockups in `D:\opencode\ui for elara` for Home, Explore, Library, Search, Artist, Song list/Playlist, Now Playing, Up Next and Settings, without changing any data, playback, download, persistence, updater or signing behavior.

**Architecture:** Single-module Compose app. New `ui/theme` tokens (`ElaraPalette`, `ElaraType`, `PlayerBackdrop`) replace Aura at the end of a compile-safe migration (a temporary Aura bridge keeps not-yet-migrated screens working). Pure UI derivations live in `ui/data/ElaraDerivations.kt`. The shell in `MainScaffold.kt` overlays fixed bottom chrome on a full-size `NavHost`; screens pad their content with `LocalShellBottomInset`. All screens read existing `MainViewModel` flows/callbacks only.

**Tech Stack:** Kotlin, Jetpack Compose/Material 3, Navigation Compose, Coil, Inter (bundled). No new dependencies.

**Spec:** `docs/superpowers/specs/2026-12-28-elara-ui-redesign.md` (approved; read it before every UI task; exact geometry/tokens are there).

## Global Constraints

- **UI-only.** Do not edit `MainViewModel.kt`, anything under `app/src/main/kotlin/com/piroman/elara/data/`, playback/download/persistence/updater/signing code. `MainActivity.kt`: only the theme import/call (`AuraSonicTheme` → `ElaraTheme`). No `build.gradle` dependency changes, no new fonts, no new string resources unless copying an existing dialog string is unavoidable.
- **No Stations.** No station route, label, icon or mockup content. Mockup names/songs/covers/dates are illustrative only; render real Elara data.
- **Keep release 1.21.0 download progress behavior.** `DownloadProgressFormat`, `DownloadsScreen.summaryLabel` and active-row semantics stay. 1.21.0 progress surfaces: track row inline line (row grows to 72 dp only while `Downloading`), Now Playing download row below artist only while active, Downloads active panel, Track actions row state.
- **All subagents** must use `opencode/deepseek-v4.1-flash-free`; if quota is exhausted, stop and report — never substitute another model.
- **Stage explicit paths only.** Never stage `.workbuddy-ai/` or `.superpowers/`. Commit at the end of every task.
- **Verification environment:** PowerShell, repo root `D:\opencode\music-app\COPYaesthetic-spotify`, prefix every Gradle command with `$env:JAVA_HOME="D:\Tools\jdk-21";`. No emulator/device is attached; per-task verification is compile + JVM unit tests + code review.
- **Strings/copy:** keep existing user-facing copy/behavior on preserved screens. New labels are only those named in the spec ("Listen Now", "Top Picks", "Recently Played", "Quick Picks", "Explore", "Settings", "Playback", "Suggested", "Edit", "Saved", "Unknown artist", etc.).
- **Duplicates/absent metadata:** use `LazyKeys.withOccurrence` for every lazy list that can contain duplicate ids; tolerate null/blank strings arriving via Gson (use `orEmpty()`/blank checks).
- **Temporary Aura bridge:** until Task 13 removes it, `ElaraTheme` also provides a mapped `LocalAuraPalette` so legacy screens compile and stay dark-aware. Never add new code against Aura tokens.

## Review Focus

1. **Blank/missing metadata (Gson-null strings):** grouping, subtitles, header/title text and route args must not crash on blank artist/album/title. Covered by `ElaraDerivationsTest` (`normalizeArtistName`, "Singles" album, blank artists) and code review.
2. **Duplicate ids in browse/playlist/queue/search/downloads/artist pools:** lists must key with `LazyKeys.withOccurrence` and derive pools with `distinctBy { it.id }`. Covered by existing `LazyKeysTest` + code review checklist per screen.
3. **Special characters in artist/album route args** (`/`, `?`, `#`, `&`, `%`, emoji, spaces): routes use `ElaraDerivations.encodeRouteLabel` / `decodeRouteLabel`. Covered by `ElaraDerivationsTest`.
4. **Download state matrix:** absent / Downloading 43% / Downloading indeterminate (negative or NaN) / Error (Retry) / Done (Remove). Labels and controls come from `ElaraDerivations.downloadActionUi` and `DownloadProgressFormat`. Covered by `ElaraDerivationsTest` + existing `DownloadsSummaryLabelTest`.
5. **Empty discovery/offline states:** Top Picks uses all `featuredPlaylists`; Recently falls back to `trendingTracks` titled "Quick Picks"; empty/failed Home shows existing error/retry panel and skeletons only while `isConnecting`. Covered by `ElaraDerivationsTest` (`homeRecent`) + code review.

## File Map (new/modified/deleted)

- **New theme:** `ui/theme/ElaraPalette.kt`, `ElaraType.kt`, `ElaraTheme.kt`, `PlayerBackdrop.kt`, `AuraBridge.kt` (temporary).
- **New pure derivations:** `ui/data/ElaraDerivations.kt` + test.
- **New shared UI:** `ui/components/ElaraIcons.kt`, `ElaraChrome.kt`, `ElaraPrimitives.kt`, `ElaraCards.kt`, `ElaraTrackRow.kt`, `ElaraSheets.kt`, `ElaraTrackActionsSheet.kt`.
- **New screens:** `ui/screens/ExploreScreen.kt`, `TrackListScreen.kt`, `LibraryListsScreen.kt`, `ArtistScreen.kt`, `SettingsHubScreen.kt`, `ui/components/PlaybackSheet.kt`, `NowPlayingScreen.kt`, `UpNextScreen.kt`.
- **Rewritten/restyled:** `MainScaffold.kt`, `HomeScreen.kt`, `LibraryScreen.kt`, `SearchScreen.kt`, `BrowsePlaylistScreen.kt`, `PlaylistDetailScreen.kt`, `DownloadsScreen.kt`, `PlayerSettingsScreen.kt`, `ListeningStatsScreen.kt`, `WrappedScreen.kt`, `FullScreenPlayer.kt`, `LyricsStyle.kt`, `PlayShuffleRow.kt`, `SourceSettingsDialog.kt`, `ImportSpotifyDialog.kt`, `PlaylistDialogs.kt`, `UpdateReadyDialog.kt`, `TrackArtwork.kt` (tokens only), `MainActivity.kt` (theme call only).
- **Deleted at cleanup:** `ui/theme/Color.kt`, `Palette.kt`, `Theme.kt`, `Type.kt`, `Brushes.kt`, `AuraBridge.kt`; old `Aura*.kt`, `CategoryGrid.kt`, `FloatingPlayer.kt`, `QueueDrawer.kt`, `TrackContextMenu.kt`; tests `AuraPaletteTest.kt`, `CategoryGradientsTest.kt`, `HomeHeroTest.kt` (deleted in Task 5 when its helper dies).
- **Preserved logic files:** `ArtworkColors.kt` (fallback constants updated in cleanup only), `LiveSpectrumBars.kt`, `Motion.kt`, `LazyKeys.kt`, `HomeCategories.kt` (Explore category chips), `ContrastMath.kt` (test util).

---

### Task 1: Elara theme foundation, backdrop recipe, legacy bridge

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/theme/ElaraPalette.kt`, `ElaraType.kt`, `ElaraTheme.kt`, `PlayerBackdrop.kt`, `AuraBridge.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/MainActivity.kt` (theme import/call only)
- Test: `app/src/test/kotlin/com/piroman/elara/ui/theme/ElaraPaletteTest.kt`, `PlayerBackdropTest.kt`

**Interfaces (Produces):**
```kotlin
@Immutable data class ElaraPalette(
    val isDark: Boolean, val bg: Color, val chrome: Color, val surface: Color, val pillFill: Color,
    val textPrimary: Color, val textSecondary: Color, val chevron: Color, val accent: Color,
    val onAccent: Color, val accentSoft: Color, val divider: Color, val error: Color,
    val success: Color, val warning: Color, val shadow: Color, val scrim: Color
) {
    val progress: Color get() = accent
    val textDisabled: Color get() = textPrimary.copy(alpha = 0.38f)
}
val LightElaraPalette: ElaraPalette; val DarkElaraPalette: ElaraPalette
val LocalElaraPalette: ProvidableCompositionLocal<ElaraPalette>

data class ElaraTypography(/* 28 styles, names exactly as spec §3.3 */)
val ElaraType: ElaraTypography

object ElaraTheme {
    val colors: ElaraPalette @Composable @ReadOnlyComposable get() = LocalElaraPalette.current
    val type: ElaraTypography @Composable @ReadOnlyComposable get() = ElaraType
}
@Composable fun ElaraTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)

enum class BackdropKind { NOW_PLAYING, UP_NEXT }
data class BackdropStops(val top: Color, val middle: Color, val bottom: Color)
object PlayerBackdrop {
    fun fallback(kind: BackdropKind, dark: Boolean): BackdropStops
    fun derive(art: ArtworkColors, kind: BackdropKind, dark: Boolean): BackdropStops
}
@Composable fun rememberPlayerBackdrop(albumArt: String?, kind: BackdropKind): BackdropStops
fun BackdropStops.toBrush(): Brush
fun Modifier.playerBackdrop(stops: BackdropStops): Modifier
```
All backdrop members are `internal` except the Compose entry points used by screens (same module, so `internal` throughout is fine).

- [ ] **1.1 Write failing theme tests** pinning the measured tables.

`ElaraPaletteTest.kt`:
```kotlin
class ElaraPaletteTest {
    @Test fun lightPalettePinsMeasuredTokens() {
        val p = LightElaraPalette
        assertEquals(Color(0xFFFFFFFF), p.bg); assertEquals(Color(0xFFF7F7F9), p.chrome)
        assertEquals(Color(0xFFFFFFFF), p.surface); assertEquals(Color(0xFFEFEFF2), p.pillFill)
        assertEquals(Color(0xFF0B0B0F), p.textPrimary); assertEquals(Color(0xFF6B6B73), p.textSecondary)
        assertEquals(Color(0xFF9A9AA2), p.chevron); assertEquals(Color(0xFF5B3DF5), p.accent)
        assertEquals(Color(0xFFFFFFFF), p.onAccent); assertEquals(Color(0xFFECE7FE), p.accentSoft)
        assertEquals(Color(0xFFE4E4E8), p.divider); assertEquals(Color(0xFFD92D20), p.error)
        assertEquals(Color(0xFF15803D), p.success); assertEquals(Color(0xFFB45309), p.warning)
        assertEquals(Color(0x52000000), p.scrim); assertEquals(Color(0x1A000000), p.shadow)
        assertEquals(p.accent, p.progress); assertEquals(0.38f, p.textDisabled.alpha)
    }
    @Test fun darkPalettePinsMeasuredTokens() {
        val p = DarkElaraPalette
        assertEquals(Color(0xFF000000), p.bg); assertEquals(Color(0xFF161618), p.chrome)
        assertEquals(Color(0xFF1C1C1F), p.surface); assertEquals(Color(0xFF222226), p.pillFill)
        assertEquals(Color(0xFFF5F5F7), p.textPrimary); assertEquals(Color(0xFF9D9DA6), p.textSecondary)
        assertEquals(Color(0xFF9A9AA2), p.chevron); assertEquals(Color(0xFF9B87FF), p.accent)
        assertEquals(Color(0xFFFFFFFF), p.onAccent); assertEquals(Color(0xFF2B2545), p.accentSoft)
        assertEquals(Color(0xFF2C2C30), p.divider); assertEquals(Color(0xFFFF6B6B), p.error)
        assertEquals(Color(0xFF4ADE80), p.success); assertEquals(Color(0xFFFBBF24), p.warning)
        assertEquals(Color(0x7A000000), p.scrim); assertEquals(Color(0x8C000000), p.shadow)
    }
    @Test fun typeScalePinsMockupSizes() {
        assertEquals(33.sp, ElaraType.display.fontSize); assertEquals(40.sp, ElaraType.display.lineHeight)
        assertEquals(FontWeight.Bold, ElaraType.display.fontWeight); assertEquals((-0.4).sp, ElaraType.display.letterSpacing)
        assertEquals(34.sp, ElaraType.heroName.fontSize); assertEquals(28.sp, ElaraType.detailTitle.fontSize)
        assertEquals(20.sp, ElaraType.sectionTitle.fontSize); assertEquals(19.sp, ElaraType.menuLabel.fontSize)
        assertEquals(15.sp, ElaraType.action.fontSize); assertEquals(15.sp, ElaraType.rowTitle.fontSize)
        assertEquals(13.sp, ElaraType.rowSubtitle.fontSize); assertEquals(15.sp, ElaraType.body.fontSize)
        assertEquals(16.sp, ElaraType.miniTitle.fontSize); assertEquals(14.sp, ElaraType.overline.fontSize)
        assertEquals(14.sp, ElaraType.cardTitle.fontSize); assertEquals(13.sp, ElaraType.cardMeta.fontSize)
        assertEquals(14.sp, ElaraType.tileTitle.fontSize); assertEquals(11.sp, ElaraType.albumOverline.fontSize)
        assertEquals(18.sp, ElaraType.albumTitle.fontSize); assertEquals(13.sp, ElaraType.pillSmall.fontSize)
        assertEquals(10.5.sp, ElaraType.navLabel.fontSize); assertEquals(23.sp, ElaraType.playerTitle.fontSize)
        assertEquals(19.sp, ElaraType.playerArtist.fontSize); assertEquals(13.sp, ElaraType.playerTime.fontSize)
        assertEquals(15.sp, ElaraType.playerUtility.fontSize); assertEquals(18.sp, ElaraType.queueHeaderTitle.fontSize)
        assertEquals(15.sp, ElaraType.queueHeaderArtist.fontSize); assertEquals(11.sp, ElaraType.progressLabel.fontSize)
        assertEquals(20.sp, ElaraType.sheetTitle.fontSize); assertEquals(22.sp, ElaraType.lyricActive.fontSize)
        assertEquals(20.sp, ElaraType.lyricInactive.fontSize)
    }
}
```
`PlayerBackdropTest.kt`:
```kotlin
class PlayerBackdropTest {
    private val sample = ArtworkColors(Color(0xFFE11D48), Color(0xFF2563EB), Color(0xFF059669))
    @Test fun fallbackStopsAreTheMeasuredTriples() {
        assertEquals(BackdropStops(Color(0xFFC4A395), Color(0xFF6C494B), Color(0xFF502C3B)),
            PlayerBackdrop.fallback(BackdropKind.NOW_PLAYING, dark = false))
        assertEquals(BackdropStops(Color(0xFF472636), Color(0xFF1D0F18), Color(0xFF0D070B)),
            PlayerBackdrop.fallback(BackdropKind.NOW_PLAYING, dark = true))
        assertEquals(BackdropStops(Color(0xFF987A74), Color(0xFF724A4F), Color(0xFF452433)),
            PlayerBackdrop.fallback(BackdropKind.UP_NEXT, dark = false))
        assertEquals(BackdropStops(Color(0xFF3E1F2F), Color(0xFF27121F), Color(0xFF140910)),
            PlayerBackdrop.fallback(BackdropKind.UP_NEXT, dark = true))
    }
    @Test fun derivedStopsKeepWhiteTextReadableAndDifferByKind() {
        for (dark in listOf(false, true)) for (kind in BackdropKind.entries) {
            val stops = PlayerBackdrop.derive(sample, kind, dark)
            assertTrue(contrastRatio(Color.White, stops.top) >= 4.5)
            assertTrue(contrastRatio(Color.White, stops.middle) >= 4.5)
            assertTrue(contrastRatio(Color.White, stops.bottom) >= 4.5)
            assertNotEquals(PlayerBackdrop.fallback(kind, dark), stops)
        }
        val np = PlayerBackdrop.derive(sample, BackdropKind.NOW_PLAYING, false)
        val un = PlayerBackdrop.derive(sample, BackdropKind.UP_NEXT, false)
        assertNotEquals(np, un)
    }
    @Test fun fallbackMidAndBottomPassWhiteContrast() {
        for (dark in listOf(false, true)) for (kind in BackdropKind.entries) {
            val stops = PlayerBackdrop.fallback(kind, dark)
            assertTrue(contrastRatio(Color.White, stops.middle) >= 4.5)
            assertTrue(contrastRatio(Color.White, stops.bottom) >= 4.5)
        }
    }
}
```

- [ ] **1.2 Implement tokens, type, theme, bridge.**
  - `ElaraPalette.kt`: exact tables above (`Color(0xAARRGGBB)`; `LocalElaraPalette = staticCompositionLocalOf { LightElaraPalette }`).
  - `ElaraType.kt`: build Inter `TextStyle`s from the spec §3.3 table using the existing bundled `InterFontFamily` from `Type.kt`. `playerTime` and `progressLabel` set `fontFeatureSettings = "tnum"`. `albumOverline` sets `letterSpacing = 0.6.sp`.
  - `ElaraTheme.kt`: map Material 3 `ColorScheme` as spec §3.1 (`primary=accent`, `onPrimary=onAccent`, `background=bg`, `surface=surface`, `onSurface=textPrimary`, `surfaceVariant=pillFill`, `onSurfaceVariant=textSecondary`, `outline/outlineVariant=divider`, `error=error`, `surfaceTint=Color.Transparent`); `MaterialTheme.typography` uses Inter styles mapped from ElaraType. Copy the existing status/navigation bar side-effect setup from `Theme.kt` (colors `bg` / dark icons) unchanged in structure. Inside `CompositionLocalProvider`, provide `LocalElaraPalette` and legacy `LocalAuraPalette provides legacyAuraPalette(palette)`.
  - `AuraBridge.kt`: map every `AuraPalette` field to the nearest Elara token (`bg=bg`, surface/chrome→surface/chrome, card/elevated→chrome, text primary/secondary/tertiary→textPrimary/textSecondary/chevron, accent→accent, outline→divider, scrim→scrim, etc. — read `Palette.kt` for exact fields).
  - `PlayerBackdrop.kt`: exact fallback triples. Derive from `ArtworkColors` with the spec §3.2 recipes: helper `blend(a,b,t)`, `darken(c,amount)` (lerp toward black), `lighten(c,amount)` (lerp toward white), HSL/luma clamping. `rememberPlayerBackdrop`: if `albumArt.isNullOrBlank()` return fallback; else `rememberArtworkColors(albumArt)`; if result `== FallbackArtworkColors` return fallback; else `PlayerBackdrop.derive`. Enforce white 4.5:1 on all three derived stops by darkening any stop that fails until it passes. Up Next must be computed from the Now Playing stops with its own recipe (`topUN = darken(topNP, 0.22)`, `midUN = blend(topNP, midNP, 0.55)`, `bottomUN = if (dark) lighten(bottomNP, 0.06) else blend(bottomNP, midNP, 0.25)`, then contrast clamp). `toBrush()` = vertical gradient of top/middle/bottom at 0f/.5f/1f; `playerBackdrop` draws that brush plus a subtle horizontal black 0→4% shade.
  - `MainActivity.kt`: import `ElaraTheme`, replace `AuraSonicTheme {` with `ElaraTheme {` only.
- [ ] **1.3 Run:** `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.ElaraPaletteTest" --tests "com.piroman.elara.ui.theme.PlayerBackdropTest" :app:compileDebugKotlin`
- [ ] **1.4 Commit:** `git add` the listed explicit paths; `git commit -m "feat(ui): add Elara theme tokens, type and player backdrop"`.

---

### Task 2: Pure UI derivations and download-state mapping

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/data/ElaraDerivations.kt`
- Test: `app/src/test/kotlin/com/piroman/elara/ui/data/ElaraDerivationsTest.kt`

**Interfaces (Produces):**
```kotlin
package com.piroman.elara.ui.data

data class LibraryArtist(val name: String, val tracks: List<Track>)
data class LibraryAlbum(val title: String, val artist: String, val tracks: List<Track>)
data class LibraryData(val songs: List<Track>, val artists: List<LibraryArtist>, val albums: List<LibraryAlbum>)
data class AlbumCard(val title: String, val tracks: List<Track>)
enum class HomeRecentSource { PLAYED, QUICK_PICKS }
data class HomeRecent(val title: String, val tracks: List<Track>, val source: HomeRecentSource)
enum class DownloadActionKind { DOWNLOAD, DOWNLOADING, RETRY, REMOVE }
data class DownloadActionUi(val kind: DownloadActionKind, val label: String, val fraction: Float?, val indeterminate: Boolean)

object ElaraDerivations {
    fun libraryData(liked: List<Track>, downloaded: List<DownloadManager.Entry>, playlists: List<Playlist>): LibraryData
    fun recentlyAddedTracks(downloaded: List<DownloadManager.Entry>, liked: List<Track>): List<Track>
    fun homeRecent(recentlyPlayed: List<Track>, trending: List<Track>): HomeRecent
    fun artistPool(
        mostPlayed: List<Track> = emptyList(), recentlyPlayed: List<Track> = emptyList(),
        liked: List<Track> = emptyList(), downloaded: List<DownloadManager.Entry> = emptyList(),
        playlists: List<Playlist> = emptyList(), trending: List<Track> = emptyList(),
        newSongs: List<Track> = emptyList(), youTubeTop: List<Track> = emptyList(),
        youTubeHipHop: List<Track> = emptyList(), searchResults: List<Track> = emptyList(),
        currentTrack: Track? = null, queue: List<Track> = emptyList(), seed: Track? = null
    ): List<Track>
    fun artistTracks(pool: List<Track>, artistName: String): List<Track>
    fun albumCard(pool: List<Track>, artistName: String): AlbumCard?
    fun albumTracks(pool: List<Track>, artistName: String, albumName: String): List<Track>
    fun indexTrack(pool: List<Track>, seed: Track?): List<Track>
    fun isSavedBrowseTitle(title: String, playlists: List<Playlist>): Boolean
    fun browseKindLabel(kind: MusicRepository.BrowseTile.Kind): String // "Featured playlist" / "Featured album"
    fun normalizeArtistName(raw: String?): String // trimmed, blank -> "Unknown artist"
    fun normalizeAlbumTitle(raw: String?): String // trimmed, blank -> "Singles"
    fun downloadActionUi(state: DownloadManager.State?): DownloadActionUi
    fun encodeRouteLabel(raw: String): String // URL-safe Base64, UTF-8, no padding
    fun decodeRouteLabel(encoded: String): String // malformed -> ""
}
```
Rules (all in spec §7):
- `libraryData.songs`: `(liked + downloaded.map { it.track } + playlists.flatMap { it.tracks }).distinctBy { it.id }`. Artists grouped by `artist.trim().lowercase(Locale.ROOT)` (blank→"Unknown artist" key), display name from first track's trimmed artist (or "Unknown artist"), first-seen track order, sorted by display name lowercase. Albums grouped by `album.trim().lowercase(Locale.ROOT)` (blank→title "Singles"), display title first trimmed album, `artist` = first track's `normalizeArtistName`, record order, sorted by title lowercase.
- `recentlyAddedTracks = (downloaded.map { it.track } + liked.reversed()).distinctBy { it.id }`.
- `homeRecent`: `recentlyPlayed` non-empty → title "Recently Played", source PLAYED; else title "Quick Picks", source QUICK_PICKS with `trending`.
- `artistPool`: concatenate in this order — `seed`, `mostPlayed`, `currentTrack`, liked, recentlyPlayed, `queue`, downloaded tracks, `playlists.flatMap { it.tracks }`, `searchResults`, then remaining first args; `distinctBy { it.id }`; include `seed` last if not already present. `artistTracks` filters normalized artist equality preserving order. `albumCard`: among artist tracks with non-blank album, pick largest group, tie → earliest occurrence; null if none. `albumTracks` filters normalized artist and album equality, distinct by id. `indexTrack(pool, seed) = if (seed != null && pool.none { it.id == seed.id }) pool + seed else pool`.
- `isSavedBrowseTitle`: false for blank; `playlists.any { it.name.trim().equals(title.trim(), ignoreCase = true) }`.
- `downloadActionUi`: null→`DOWNLOAD "Download"`; `Downloading`→`DOWNLOADING`, label `DownloadProgressFormat.label(progress)?.let { "Downloading · $it" } ?: "Downloading"`, fraction `DownloadProgressFormat.fraction(progress)`, indeterminate = fraction==null; `Error`→`RETRY "Download failed · Retry"`; `Done`→`REMOVE "Remove download"`; fraction null for non-downloading.
- Route labels: `Base64.getUrlEncoder().withoutPadding().encodeToString(raw.toByteArray(Charsets.UTF_8))`; decode with `Base64.getUrlDecoder()` inside `runCatching` returning `orEmpty()`.
- Progress label helper: keep all percentage formatting through `DownloadProgressFormat` only.

- [ ] **2.1 Write `ElaraDerivationsTest.kt`** with a helper `private fun t(id: String, artist: String = "Artist", album: String = "Album", title: String = id) = Track(id=id, title=title, artist=artist, album=album, albumArt="", audioUrl="", duration=180)`. Tests:
  - `libraryPoolDedupesAndOrders`: liked `[t("1","Beta"), t("2",""), t("3","alpha")]`, downloaded `[Entry(t("3","alpha"), "/p"), Entry(t("4","Alpha"), "/p")]`, playlist `[t("5","beta"), t("2","")]` → songs ids `["1","2","3","4","5"]`; artist names `["Alpha","Beta","Unknown artist"]`; blank grouped under "Unknown artist".
  - `albumsUseSinglesFallbackAndGroup`: tracks with albums `""`, `"Night"`, `"night "`, `"Day"` → titles `["Day","Night","Singles"]`; Night group has both tracks.
  - `recentlyAddedIsDownloadsThenReversedLikes`: downloaded `[3,4]`, liked `[1,2,3]` → `[3,4,2,1]`.
  - `homeFallsBackToQuickPicks`: empty recent + `[a]` → title "Quick Picks", source QUICK_PICKS, tracks `[a]`; recent non-empty ignores trending.
  - `artistPoolPrefersSeedOrderAndDedupes`: duplicate track id appears once at first pool position; seed appears even when absent from every source.
  - `albumCardPicksLargestTieEarliest`: groups sizes 2 and 2 → first encountered; earliest; returns null when all albums blank; `albumTracks` matches case/space-insensitively.
  - `savedBrowseTitleMatchesTrimmedCaseInsensitive`: " Night Drive " matches playlist "night drive"; blank returns false.
  - `routeLabelsRoundTripSpecialCharacters`: input `"AC/DC & Co? 100% #1 🌙"`; encoded has none of `/ ? # & = +`; decoded equals input; malformed decode → "".
  - `downloadActionUiCoversStateMatrix`: null → DOWNLOAD; `Downloading(0.43f, t("1"))` → "Downloading · 43%", fraction 0.43f; `Downloading(-1f, ...)` and `Downloading(Float.NaN, ...)` → label "Downloading", fraction null, indeterminate true; `Error("x")` → RETRY/"Download failed · Retry"; `Done` → REMOVE/"Remove download".
  - `blankArtistAndAlbumNormalize`.
- [ ] **2.2 Run:** `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.data.ElaraDerivationsTest"`
- [ ] **2.3 Commit:** `feat(ui): add Elara UI derivation helpers`.

---

### Task 3: Elara icons, primitives, track rows/cards, chrome

**Files:**
- Create: `ui/components/ElaraIcons.kt`, `ElaraPrimitives.kt`, `ElaraCards.kt`, `ElaraTrackRow.kt`, `ElaraChrome.kt`

**Interfaces (Produces):**
```kotlin
object ElaraIcons { // 24x24 viewport ImageVectors, tinted by caller
    val Home; val Explore; val Library; val Search; val Account; val Play; val Pause
    val Next; val Previous; val Plus; val Back; val ChevronRight; val DragHandle
    val Playlists; val Artists; val Albums; val Songs; val Download: ImageVector
}
@Composable fun ElaraDivider(modifier: Modifier = Modifier, startInset: Dp = 0.dp, endInset: Dp = 0.dp)
@Composable fun ElaraLargeHeader(title: String, modifier: Modifier = Modifier, showDivider: Boolean = true, right: (@Composable () -> Unit)? = null)
@Composable fun ElaraCompactHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, right: (@Composable () -> Unit)? = null)
@Composable fun ElaraSectionHeader(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null)
@Composable fun ElaraPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, small: Boolean = false)
@Composable fun ElaraSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, height: Dp = 46.dp, imeSearch: Boolean = true, onSearch: (() -> Unit)? = null)
@Composable fun ElaraSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)
@Composable fun ElaraSlider(value: Float, onValueChange: (Float) -> Unit, valueRange: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier, steps: Int = 0, onValueChangeFinished: (() -> Unit)? = null)
@Composable fun <T> ElaraSegmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier)
@Composable fun ElaraMenuRow(icon: ImageVector?, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, showChevron: Boolean = true, enabled: Boolean = true)

@Composable fun ElaraTopPickCard(tile: MusicRepository.BrowseTile, onClick: () -> Unit, modifier: Modifier = Modifier)
@Composable fun ElaraCoverTile(image: String?, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 150.dp, showArtwork: Boolean = true)
@Composable fun ElaraTrackTile(track: Track, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 150.dp)
@Composable fun ElaraPlaylistCover(name: String, seed: String, modifier: Modifier = Modifier, size: Dp = 150.dp)

@Composable fun ElaraTrackRow(
    track: Track, onClick: () -> Unit, onMore: () -> Unit, modifier: Modifier = Modifier,
    subtitle: String = track.artist, onSubtitleClick: (() -> Unit)? = null,
    downloadStates: StateFlow<Map<String, DownloadManager.State>>? = null,
    rowHeight: Dp = 60.dp, artworkSize: Dp = 46.dp, dividerStartInset: Dp = 78.dp,
    showDivider: Boolean = true, trailing: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
)
@Composable fun ElaraTrackPlusButton(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier)

enum class ElaraTab(val route: String, val label: String) { HOME("home","Home"), EXPLORE("explore","Explore"), LIBRARY("library","Library"), SEARCH("search","Search") }
@Composable fun ElaraBottomBar(selected: ElaraTab, onSelect: (ElaraTab) -> Unit)
@Composable fun ElaraMiniPlayer(track: Track, isPlaying: Boolean, onTogglePlay: () -> Unit, onNext: () -> Unit, onExpand: () -> Unit)
val LocalShellBottomInset = compositionLocalOf { 0.dp }
```
- [ ] **3.1 Implement icons** with Compose `ImageVector.Builder` paths sized per spec §3.4 (tab glyphs 24 dp box, transport double-triangles, plus 20 dp glyph, account/avatar circle, library menu icons, etc.). Do not copy Material icon paths unless using non-custom Material icons at call sites.
- [ ] **3.2 Implement primitives** per spec geometry: `ElaraLargeHeader` (statusBarsPadding, title display at 20 dp start/end, 48 dp right slot, divider 8 dp below); `ElaraCompactHeader` (statusBarsPadding, 44 dp top row with Back chevron + "Back" action accent starting so glyph sits ≈27 dp, optional right slot, then detailTitle 20 dp start); `ElaraSectionHeader` (sectionTitle start, accent action at end); `ElaraPill` (fill pillFill, accent text/icon, fully rounded, 34 dp default / 30 dp small, 14 dp side padding, 48 dp minimum touch target via `minimumInteractiveComponentSize` or padding); `ElaraSearchField` (46 dp pillFill, 12 dp corners, 1.5 dp accent focus border inside, search icon 20 dp at 14 dp, placeholder, clear X 20 dp in 40 dp target when non-empty; `imeSearch` sets `KeyboardOptions(imeAction=Search)` + `KeyboardActions(onSearch)`; `height` param used for 44 dp playlist inline; focus only on user tap); Material-free switch/slider riding M3 with accent colors; `ElaraSegmented` pill row with selected accentSoft/accent; `ElaraMenuRow` = 56 dp row, 24 dp accent icon at 20 dp start, label `menuLabel` textPrimary, optional 16 dp chevron at end.
- [ ] **3.3 Implement cards.** `ElaraTopPickCard`: 260 dp wide, art 260×270-ish per spec §6 (follow spec: total 260×357, art 270 high, footer 87 solid colour = `Color(0xFF6A2F3C)` when artwork fallback/blank else darkened dominant with white contrast; footer title cardTitle white, meta cardMeta white 82%, radius 12 dp, 12 dp shadow light/0.10 only); overline is rendered by caller. `ElaraCoverTile`: square `size`, 10 dp radius, Coil `AsyncImage` contentScale Crop with generated `ElaraPlaylistCover` when `showArtwork=false` or image blank, title `tileTitle` 8 dp below, subtitle `rowSubtitle` 4 dp below; shadow light subtle. `ElaraPlaylistCover`: deterministic two-tone accent gradient/block from `seed.hashCode()` with first letter white. `ElaraTrackTile`: square tile with `TrackArtwork`-equivalent Coil art, title/artist below.
- [ ] **3.4 Implement `ElaraTrackRow`.** 60 dp base height, 46 dp art at 16 dp start, 10 dp gap, title `rowTitle`/subtitle `rowSubtitle` single line ellipsis on `bg`/`chrome`; title/subtitle `Text`; subtitle clickable when `onSubtitleClick != null`; trailing 48 dp slot default `ElaraTrackPlusButton` (44 dp touch target, 20 dp plus glyph accent, contentDescription "More options for ${track.title}") calling `onMore`; row click plays; optional long click. Divider 1 dp inset `dividerStartInset`/16 dp. **Progress leaf:** when `downloadStates != null`, a child composable collects `downloadStates` and if `state is DownloadManager.State.Downloading`, row min height 72 dp, below subtitle a 3 dp `LinearProgressIndicator`/Canvas bar with `DownloadProgressFormat.fraction(progress)` (indeterminate animation when null) and `DownloadProgressFormat.label(progress)` in `progressLabel` `textSecondary`; only this leaf reads the flow (no parent recomposition). Provide `ElaraTrackRowStateless`-style inner renderer if needed.
- [ ] **3.5 Implement chrome.** `ElaraBottomBar`: fixed 52 dp content height + `navigationBarsPadding`, `chrome` background, 1 dp top divider `divider`, 4 equal items, icon 24 dp + label `navLabel`; selected tint accent (icon+label), unselected textSecondary (`chevron` optional), 48 dp touch targets, 120 ms crossfade optional, contentDescription null (label visible). `ElaraMiniPlayer`: 66 dp + bottom 1 dp divider on `chrome`; 46 dp art at 12 dp start; title `miniTitle` textPrimary, artist `rowSubtitle` textSecondary; play/pause 23×16 glyph textPrimary in 48 dp target, next double-triangle 23×16 textPrimary in 48 dp target; whole art/text/row area opens player (avoid intercepting buttons); top divider handled by caller or internal (document: outer shell owns hairline). `LocalShellBottomInset` default 0.dp.
- [ ] **3.6 Verify & commit:** `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:compileDebugKotlin`; `git add` listed files; commit `feat(ui): add Elara icons, primitives, rows and chrome`.

---

### Task 4: Sheets/dialogs and the Track actions host

**Files:**
- Create: `ui/components/ElaraSheets.kt`, `ElaraTrackActionsSheet.kt`

**Interfaces (Produces):**
```kotlin
@Composable fun ElaraSheet(onDismissRequest: () -> Unit, modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit)
@Composable fun ElaraDialog(onDismissRequest: () -> Unit, title: String, confirmLabel: String, onConfirm: () -> Unit, modifier: Modifier = Modifier, dismissLabel: String? = null, destructive: Boolean = false, confirmEnabled: Boolean = true, content: @Composable ColumnScope.() -> Unit)
@Composable fun ElaraSheetAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, tint: Color = ElaraTheme.colors.textPrimary, trailing: (@Composable () -> Unit)? = null)

@Stable class TrackActionsController {
    var visibleTrack: Track? // private set
    var removeLabel: String? // private set
    var onRemove: (() -> Unit)? // private set
    fun show(track: Track, removeLabel: String? = null, onRemove: (() -> Unit)? = null)
    fun dismiss()
}
@Composable fun rememberTrackActionsController(): TrackActionsController
@Composable fun ElaraTrackActionsHost(controller: TrackActionsController, viewModel: MainViewModel, onOpenArtist: (String, Track) -> Unit, onOpenAlbum: (String, String) -> Unit)
```
- [ ] **4.1 Implement `ElaraSheet`** over Material 3 `ModalBottomSheet` (or custom `Dialog` bottom aligned if API mismatch): display surface `surface`, top corners 24 dp, scrim per palette; 36×4 handle `divider`; optional title `sheetTitle` textPrimary 20 dp top; content `Column` verticalScroll with 24 dp top/bottom + navigationBarsPadding; motion 240 ms. `ElaraDialog`: Dialog width fill minus 40 dp, surface `surface`, radius 20 dp, 24 dp padding, title sheetTitle, body body/secondary, actions right aligned: dismiss action textSecondary (if label non-null), confirm action accent or `error` when `destructive`; disabled confirm 38% alpha; `pillFill` 12 dp-backed text fields are screen-specific. `ElaraSheetAction`: 52 dp min row, 20 dp leading icon tinted parameter, label 17 sp Medium textPrimary (use explicit style or body copy with Medium weight), optional trailing; 48 dp touch target.
- [ ] **4.2 Implement `TrackActionsController` + host.** Host collects (near sheet) `likedTracks`, `downloadStates`, `downloadedTracks` and renders `ElaraSheet` when `visibleTrack != null`. Header: 46 dp art + title `rowTitle` + artist `rowSubtitle`. Actions in order using `ElaraSheetAction` with custom/Material icons:
  1. Like / Unlike (`Icons.Rounded.Favorite` / `FavoriteBorder` or Material heart) → `viewModel.toggleLikeTrack(track)`, dismiss.
  2. Add to playlist → close sheet, open existing `AddToPlaylistDialog(viewModel, track, onDismiss)` managed by host state.
  3. Add to queue → `viewModel.addToQueue(track)`; keep existing toast feedback ("Playing now" when it returned false, else "Added to queue") if toast was used before, then dismiss.
  4. Play next → `viewModel.playNextInQueue(track)`, dismiss.
  5. Download state via `ElaraDerivations.downloadActionUi(downloadStates[track.id])`: DOWNLOAD/RETRY calls `viewModel.downloadTrack(track)` and dismisses; REMOVE calls existing delete-download callback (`viewModel.deleteDownload(track.id)` or matching existing method) and dismisses; DOWNLOADING is disabled with trailing percent when known.
  6. Go to artist (enabled when artist nonblank; dismiss then `onOpenArtist(track.artist, track)`).
  7. Go to album (only when album nonblank; dismiss then `onOpenAlbum(track.artist, track.album)`).
  8. Share → existing share callback/helper from old `TrackContextMenu` (copy that implementation), dismiss.
  9. Remove row (only when `onRemove != null`): label = `removeLabel`, tint `error`, run callback and dismiss.
  Host picks controller state as a single mutable state holder reset on dismiss. Icons not in `ElaraIcons` may use existing Material icons tinted textPrimary/accent.
- [ ] **4.3 Verify & commit:** compile; commit `feat(ui): add Elara sheets, dialogs and track actions host`.

---

### Task 5: Shell rewrite, Home, Settings hub, generic track list

**Files:**
- Modify: `ui/components/MainScaffold.kt`, rewrite `ui/screens/HomeScreen.kt`
- Create: `ui/screens/SettingsHubScreen.kt`, `ui/screens/TrackListScreen.kt`
- Delete: `app/src/test/kotlin/com/piroman/elara/ui/screens/HomeHeroTest.kt`
- Later tasks update MainScaffold routes incrementally.

**Interfaces (Produces):**
```kotlin
@Composable fun HomeScreen(viewModel: MainViewModel, onOpenBrowse: () -> Unit, onOpenSettings: () -> Unit, onOpenRecentAll: () -> Unit)
@Composable fun SettingsHubScreen(
    viewModel: MainViewModel, onBack: () -> Unit,
    onOpenPlaylists: () -> Unit, onOpenArtists: () -> Unit, onOpenAlbums: () -> Unit, onOpenSongs: () -> Unit,
    onOpenPlayerSettings: () -> Unit, onOpenDownloads: () -> Unit, onOpenStats: () -> Unit, onOpenWrapped: () -> Unit
)
@Composable fun TrackListScreen(viewModel: MainViewModel, title: String, tracks: List<Track>, onBack: () -> Unit, onOpenArtist: (String, Track) -> Unit, onOpenAlbum: (String, String) -> Unit)
```
- [ ] **5.1 Restructure `MainScaffold.kt` shell.**
  - Remove old bottom `Scaffold` bar usage (`FloatingPlayer`). Use a full-size `Box`: `NavHost(Modifier.fillMaxSize())` underneath; bottom chrome `Column(Modifier.align(BottomCenter))` with optional `ElaraMiniPlayer` (when `currentTrack != null`) + 1 dp divider + `ElaraBottomBar`; backgrounds `chrome`. Chrome animates in/out with 120 ms crossfade/slide; no tab bar while `isPlayerExpanded` and no mini player. `FullScreenPlayer` overlay stays above chrome in the same root `Box`, animated 260 ms open / 220 ms close slide+fade; `UpdateReadyHost(viewModel)` stays top overlay.
  - Provide `LocalShellBottomInset` = chrome height in dp including navigation bar inset: `(if (currentTrack != null) 68.dp else 0.dp) + 52.dp + navBarBottomDp` (compute nav inset with `WindowInsets.navigationBars.getBottom(LocalDensity.current).toDp()`). Screens using it add their own 16 dp bottom breathing room.
  - Tab ownership: `var ownerTab by rememberSaveable { mutableStateOf(ElaraTab.HOME) }`. `openTab(tab)`: `ownerTab = tab`; navigate `tab.route` with `popUpTo(ElaraTab.HOME.route) { inclusive = false }; launchSingleTop = true` (reselect active tab while on a detail pops back to root via `popBackStack(tab.route, false)`). Detail navigation: `openDetail(route, owner = ownerTab) { ownerTab = owner; navController.navigate(route) }`; detail routes don't change owner. `BackHandler(enabled = currentRoute in rootTabs && currentRoute != HOME.route) { openTab(ElaraTab.HOME) }`; detail screens rely on `navController.popBackStack()` via their Back buttons.
  - Shell starts Home route with new `HomeScreen`; register `settings` route (`SettingsHubScreen`), `recent_tracks` route (derive `val recent = ElaraDerivations.homeRecent(recentlyPlayed, trendingTracks)`; render `TrackListScreen(title = recent.title, tracks = recent.tracks, ...)`), and keep existing legacy routes (`search`, `library`, `downloads`, `playlist/{playlistId}`, `browse_playlist`, `player_settings`, `listening_stats`, `wrapped`) compiling/wired to their current screens until later tasks replace them. Use `ElaraDerivations.encodeRouteLabel` for `playlistId` only if needed (current routes pass raw playlist ids; keep existing).
  - Keep the existing non-collected `positionMs/durationMs` rule: MainScaffold never collects timing flows.
- [ ] **5.2 Rewrite `HomeScreen.kt`** exactly per spec §5.1/§6:
  - Collect `featuredPlaylists`, `trendingTracks`, `recentlyPlayed`, `isConnecting`/home loading + error flows (read old HomeScreen for exact flow names such as `homeLoading`, `homeError`, `retryHome`, `refreshHomeIfStale`; keep `LaunchedEffect(Unit) { viewModel.refreshHomeIfStale() }`).
  - `LazyColumn`/scrollable column with `LocalShellBottomInset.current + 16.dp` bottom padding; `PullToRefreshBox` wrapping with `viewModel.retryHome()` and accent indicator.
  - Header: `ElaraLargeHeader("Listen Now", right = Account button)` where account is 48 dp target with 32 dp circle `ElaraIcons.Account`/avatar (textSecondary/chevron on pillFill) and contentDescription "Settings"; click `onOpenSettings`; divider enabled.
  - **Top Picks:** sectionTitle "Top Picks"; horizontal `LazyRow` (can use non-lazy Row inside LazyColumn for small lists) contentPadding 20 dp, gap 12 dp; every tile of `featuredPlaylists` (never split off a hero); each item Column: overline `ElaraDerivations.browseKindLabel(tile.kind)` (`overline` textSecondary, 9 dp above card), then `ElaraTopPickCard(tile) { viewModel.loadBrowsePlaylist(tile); onOpenBrowse() }`, LazyKeys.withOccurrence keys by `id`.
  - **Recently Played:** `val recent = ElaraDerivations.homeRecent(recentlyPlayed, trendingTracks)`; `ElaraSectionHeader(recent.title, actionLabel = "See all", onAction = onOpenRecentAll)`; horizontal shelf of `ElaraCoverTile` 150 dp (image, title, subtitle, `size=150.dp`) for `recent.tracks`, keys with occurrence; track tap `viewModel.playTrack(track, recent.tracks)`; playlist tiles when `recent.source == QUICK_PICKS` but `trendingTracks` empty and `viewModel.playlists` nonempty? Keep spec simple: recent.tracks are tracks; `recentlyPlayed` is tracks and `trendingTracks` are tracks; for boxes use track art/title/artist. No playlist fallback here (spec only for Library Recently Added). Empty tracks → hide shelf or show nothing beneath header; do not fabricate.
  - States: first-load skeleton cards/tiles using pillFill rounded Rectangles while loading and lists empty; home error panel (existing error copy/Retry action restyled: surface/pillFill panel, error text, accent "Retry" action); if error and stale data present, show compact panel above content; empty Top Picks hides row heading? Keep heading only when tiles nonempty.
  - Remove `splitFeaturedForHero`, `HomeHeroCard`, `CategoryGrid`, `ChipShelf`, `TileShelf` from Home; move discovery shelves to Explore Task 7. Delete `HomeHeroTest.kt`.
- [ ] **5.3 `SettingsHubScreen.kt`** per spec §5.5: `ElaraCompactHeader("Settings", onBack)`; **Library** group: menu rows Playlists, Artists, Albums, Songs with accent icons (`ElaraIcons.Playlists/Artists/Albums/Songs`), each calls `onBack()` then navigates? Signature needs callbacks! Add callbacks `onOpenPlaylists: () -> Unit, onOpenArtists: () -> Unit, onOpenAlbums: () -> Unit, onOpenSongs: () -> Unit` and **Audio & app** group: Player settings (`onOpenPlayerSettings`), Music source & backup (opens `SourceSettingsDialog(current = sourceSetting, onSelect = viewModel::setSourceSetting, onDismiss, exportJson/importJson/diagnostics callbacks copied verbatim from current LibraryScreen, dataSaverEnabled + setDataSaver from viewModel)` — reuse existing SourceSettingsDialog invocation by copying it from `LibraryScreen.kt` without changing strings/behavior), Downloads (`onOpenDownloads`), Listening stats (`onOpenStats`), Elara Wrapped (`onOpenWrapped`). Group headings `sectionTitle`; rows grouped in `chrome`/`bg` with dividers. Update interface above accordingly: `SettingsHubScreen(viewModel, onBack, onOpenPlaylists, onOpenArtists, onOpenAlbums, onOpenSongs, onOpenPlayerSettings, onOpenDownloads, onOpenStats, onOpenWrapped)`. `SettingsHubScreen` hosts the SourceSettingsDialog state internally. MainScaffold wires Playlists/Artists/Albums/Songs callbacks in Task 6; for Task 5 compile, pass lambdas that navigate to `onBack`-equivalent legacy library until routes exist? No: pass `{}` placeholders for the 4 group rows until Task 6 adds routes; Task 6 replaces with real navigation. (Rows remain visually present and clickable no-op for that one commit only.)
  - View-model data needed for SourceSettingsDialog callbacks: copy the exact export/import lambdas from old `LibraryScreen.kt` (search `SourceSettingsDialog(` usage there).
- [ ] **5.4 `TrackListScreen.kt`** per spec §5.8: `ElaraCompactHeader(title, onBack)`; LazyColumn bottom pad `LocalShellBottomInset + 16.dp`; `rememberTrackActionsController()` + `ElaraTrackActionsHost(controller, viewModel, onOpenArtist, onOpenAlbum)`; each track `ElaraTrackRow(track, onClick = { viewModel.playTrack(track, tracks) }, onMore = { controller.show(track) }, subtitle = track.artist, onSubtitleClick = if (artist nonblank) { { onOpenArtist(track.artist, track) } } else null, downloadStates = viewModel.downloadStates)`, keys `LazyKeys.withOccurrence(tracks) { it.id }`, divider insets. Empty state centered `body` textSecondary "Nothing here yet." No trailing row plus? Rows use default plus (opens actions), per mockup rows.
  - Wire `recent_tracks` in MainScaffold (owner HOME) and Home `onOpenRecentAll`.
- [ ] **5.5 Verify & commit:** `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:testDebugUnitTest :app:compileDebugKotlin`; explicit `git add`; commit `feat(ui): rebuild shell, Home, Settings hub and track list`.

---

### Task 6: Library root, Library sub-lists, Artist screen and routes

**Files:**
- Rewrite: `ui/screens/LibraryScreen.kt`; create `ui/screens/LibraryListsScreen.kt`, `ArtistScreen.kt`; modify `MainScaffold.kt` (routes and SettingsHub callbacks).

**Interfaces (Produces):**
```kotlin
@Composable fun LibraryScreen(viewModel, onOpenPlaylists: () -> Unit, onOpenArtists: () -> Unit, onOpenAlbums: () -> Unit, onOpenSongs: () -> Unit, onOpenSettings: () -> Unit, onOpenPlaylist: (String) -> Unit, onOpenDownloads: () -> Unit)
@Composable fun LibraryPlaylistsScreen(viewModel, onBack, onOpenPlaylist: (String) -> Unit, onOpenDownloads: () -> Unit)
@Composable fun LibraryArtistsScreen(viewModel, onBack, onOpenArtist: (String, Track) -> Unit)
@Composable fun LibraryAlbumsScreen(viewModel, onBack, onOpenAlbum: (String, String) -> Unit)
@Composable fun LibrarySongsScreen(viewModel, onBack, onOpenArtist: (String, Track) -> Unit, onOpenAlbum: (String, String) -> Unit)
@Composable fun ArtistScreen(viewModel, artistName: String, seedTrack: Track?, onBack, onOpenAllSongs: () -> Unit, onOpenArtist: (String, Track) -> Unit, onOpenAlbum: (String, String) -> Unit)
```
MainScaffold adds helpers/produces: `openArtist(name: String, seed: Track?)` stores `var artistSeed by remember { mutableStateOf<Track?>(null) }`, sets `artistSeed`, `openDetail("artist/" + encodeRouteLabel(name))`; `openAlbum(artist, album) = openDetail("album_tracks/${encodeRouteLabel(artist)}/${encodeRouteLabel(album)}")`. Route args decoded with `ElaraDerivations.decodeRouteLabel`.
- [ ] **6.1 Rewrite `LibraryScreen`** per spec §5.4:
  - Collect likedTracks, downloadedTracks, playlists, use `ElaraDerivations.libraryData` / `recentlyAddedTracks`.
  - Header: large title "Library" with Edit right action (`action` accent, 48 dp target, text "Edit") → `onOpenSettings`; hairline divider. No search/gear.
  - Menu rows: Playlists, Artists, Albums, Songs using `ElaraMenuRow` with accent icons, 19 sp labels; each opens its route; dividers.
  - "Recently Added" `sectionTitle`; 2-column grid (LazyVerticalGrid or manual rows inside LazyColumn) contentPadding horizontal 20 dp, gap 12 dp, tile 169 dp; data: tracks from `recentlyAddedTracks`; if empty and playlists nonempty → playlist tiles `playlists.reversed()` (generated cover `ElaraPlaylistCover`, name, "${tracks.size} songs", click `onOpenPlaylist(id)`); if both empty → helper message "Songs you like or download will show up here." `rowSubtitle` textSecondary. Track tiles use Coil art 169 dp, title `tileTitle`, subtitle track artist, tap `viewModel.playTrack(track, recent)`; keys occurrence. Bottom pad `LocalShellBottomInset + 16.dp`.
- [ ] **6.2 `LibraryListsScreen.kt`** per spec §5.5:
  - `LibraryPlaylistsScreen`: compact header Back + title "Playlists", right `+ New` pill/action? Read spec §5.5 exact for Playlists sub-screen: top actions Import (if shown) / New and empty state copy. Preserve existing import/new/dialog flows from old LibraryScreen: track `showNewDialog`, `showImportDialog`; `TextInputDialog(title = "New Playlist", confirmLabel = "Create") { viewModel.createPlaylist(it) }`; `ImportSpotifyDialog(viewModel, onSuccess = { onOpenPlaylist(it.id) }, onDismiss)`; playlist rows with generated cover (ElaraPlaylistCover 56 dp or coverArt image), name `rowTitle`/menu label, "${tracks.size} songs" subtitle, chevron, click `onOpenPlaylist(id)`, also Liked Songs entry at top if old LibraryScreen had one (keep existing affordance/route: open `playlist/liked` via onOpenPlaylist("liked")? Verify actual liked route in MainScaffold; preserve exact route/callback used today, e.g. `onOpenPlaylist("liked")` or dedicated `onOpenLiked`). Implementer: read old `LibraryScreen.kt` for the exact liked route and Import/New entry points; keep them. Keys `LazyKeys.withOccurrence(playlists) { it.id }`.
  - `LibraryArtistsScreen`: compact header; `libraryData.artists`; rows with 46 dp generated/artist art circle/squircle (first track albumArt) + artist name `rowTitle` and "${tracks.size} songs" `rowSubtitle`; click `onOpenArtist(artist.name, artist.tracks.first())`; alphabetical as derived; empty helper state.
  - `LibraryAlbumsScreen`: compact header; 2-column grid of 169 dp tiles using first track albumArt, title `tileTitle`, subtitle "${album.artist} · ${tracks.size} songs"; click `onOpenAlbum(album.artist, album.title)`.
  - `LibrarySongsScreen`: compact header "Songs"; uses `TrackListScreen`-style list inline or calls shared row loop with controller/host; rows for `libraryData.songs`, subtitle clickable → `onOpenArtist(track.artist, track)`, onMore opens actions host with `onOpenArtist/onOpenAlbum`; host at top-level.
- [ ] **6.3 `ArtistScreen.kt`** per spec §5.7 and §7.2:
  - Collect `artistPool` inputs from all listed flows (`mostPlayed`, `recentlyPlayed`, `likedTracks`, `downloadedTracks`, `playlists`, `trendingTracks`, `newSongs`, `youTubeTop`, `youTubeHipHop` — check Explore flows names after Task 7? Task 6 runs before Explore Task 7; the flows already exist in MainViewModel e.g. `trendingTracks`, `recentlyPlayed`, `likedTracks`, `downloadedTracks`, `playlists`, `searchResults`, `mostPlayed`; YouTube top/hip-hop flow names read from old HomeViewModel/MainViewModel; newSongs flow likewise. If a flow is not exposed by MainViewModel, skip only that source rather than editing MainViewModel); once Explore exists its flows are the same VM flows. Pass `searchResults`, `currentTrack`, `queue`, and computed `seed = seedTrack ?: tracks-index match`; call `ElaraDerivations.artistPool(...)` and `indexTrack(pool, seedTrack)`; `artistTracks(pool, artistName)`.
  - If no tracks: header Back + title normalized artist name and empty text "No songs by this artist yet." in body textSecondary (no fabricated art).
  - Hero: 340 dp tall full-width background art = first track albumArt `ContentScale.Crop`, dark gradient scrim (bottom 60%), statusBarsPadding; Back white chevron at 20 dp start inside 48 dp target; hero name `heroName` white at 20 dp start, bottom anchored ~24 dp above hero bottom, max 2 lines; play button 44 dp white circle with dark play triangle centered (350,300) → plays artist tracks (`viewModel.playTrack(first, tracks)`); album card if `ElaraDerivations.albumCard(pool, artistName)` non-null: 104 dp art + right column: overline "ALBUM" `albumOverline` white 82%, album title `albumTitle` white, metadata "N songs" `rowSubtitle` white 82% (NO fabricated date), trailing/inline "+ Add" pill 30 dp (`ElaraPill` small, white/accent-on-white styling) which calls `viewModel.toggleLikeTrack` for each track in album whose id is not in likedTracks (skip already-liked; for each unliked call toggleLikeTrack; no-op if none); whole card row click → `onOpenAlbum(artistName, card.title)`.
  - "Top Songs" `sectionTitle` (white on gradient only if card overlays gradient? Spec: after hero section background switches to bg; title on bg textPrimary) + "See all" accent action → `onOpenAllSongs()`; first 5 `artistTracks` as `ElaraTrackRow` (58 dp, divider, downloadStates, controller.show, subtitle non-clickable for same artist); background `bg`, list scrolls; host attached. Bottom pad `LocalShellBottomInset + 16.dp`. Use verticalScroll Column or LazyColumn with hero as first item so chrome overlays.
- [ ] **6.4 Wire routes in `MainScaffold`:**
  - Replace legacy `library` route with new `LibraryScreen`; callbacks: Playlists/Artists/Albums/Songs navigate `library/playlists`, `library/artists`, `library/albums`, `library/songs` (owner LIBRARY); Edit → `settings`; `onOpenPlaylist(id) = openDetail("playlist/" + id, LIBRARY)` (or "playlist/liked" for Liked if that is the legacy route); Downloads → `openDetail("downloads", LIBRARY)`.
  - `settings` route gets real callbacks for the 4 Library rows; Downloads/player settings/stats/wrapped routes remain wired to legacy screens until Task 11.
  - New routes: `library/playlists`, `library/artists`, `library/albums`, `library/songs`; `artist/{artistName}` (decode; `seedTrack = artistSeed?.takeIf { ElaraDerivations.normalizeArtistName(it.artist) == decodedName }`; owner inherited from caller via openDetail); `artist_tracks/{artistName}` renders `TrackListScreen(title = decodedName, tracks = ElaraDerivations.artistTracks(pool, decodedName))` (derive same pool without seed in a helper composable `rememberArtistPool(viewModel, seed)` placed in `ArtistScreen.kt` as `@Composable internal fun rememberArtistTracks(viewModel, artistName, seedTrack): List<Track>` reused by both); `album_tracks/{artist}/{album}` renders `TrackListScreen(title = decodedAlbum, tracks = ElaraDerivations.albumTracks(pool, decodedArtist, decodedAlbum))`; `ArtistScreen` callbacks: `onOpenAllSongs = { openDetail("artist_tracks/" + encodeRouteLabel(artistName)) }`; `onOpenAlbum = openAlbum`.
  - Existing legacy `playlist/{id}` route remains old UI until Task 8.
- [ ] **6.5 Verify & commit:** compile + unit tests; commit `feat(ui): rebuild Library, sub-lists and Artist screen`.

---

### Task 7: Explore and Search

**Files:**
- Create: `ui/screens/ExploreScreen.kt`; rewrite `ui/screens/SearchScreen.kt`; modify `MainScaffold.kt` (`explore` route + new Search).

**Interfaces (Produces):**
```kotlin
@Composable fun ExploreScreen(viewModel: MainViewModel, onOpenBrowse: () -> Unit, onOpenCategory: (String) -> Unit)
@Composable fun SearchScreen(viewModel: MainViewModel, onOpenArtist: (String, Track) -> Unit, onOpenAlbum: (String, String) -> Unit)
```
- [ ] **7.1 `ExploreScreen.kt`** per spec §5.2: same factory as Home: header `ElaraLargeHeader("Explore")` with divider; `PullToRefreshBox` (`retryHome`), loading skeletons, error panel; `LaunchedEffect(Unit) { viewModel.refreshHomeIfStale() }`; bottom pad. Preserve every discovery section moved out of Home, in old Home order minus Top Picks/Recently: Featured playlists (all non-featured? read old HomeScreen sections: hero/shelf from `featuredPlaylists`, then charts, new releases, new songs, trending songs, throwback, YouTube top & hip-hop, most played, categories, trending searches) — keep the **same ViewModel flows and callbacks** as old HomeScreen, dropping only the featured hero split and Top Picks/Recently Played duplicates. Exact list from old HomeScreen:
  - `charts` (`TileShelf` cover tiles, open browse),
  - `newReleases` (cover tiles),
  - `newSongs` (track tiles → `playTrack(track, newSongs)`),
  - `trendingSongs` (track tiles),
  - `throwback` (cover/track tiles as old),
  - `youTubeTop`, `youTubeHipHop` (track tiles),
  - `mostPlayed` (track tiles),
  - categories grid `HomeCategories` as wrap of pills (`ElaraPill` / 36 dp `pillFill` pills, textPrimary 15 Medium) → `onOpenCategory(name)` (existing flow sets query + switches Search; copy old callback wiring),
  - `trendingSearch` chips same behavior.
  Restyle: section titles `ElaraSectionHeader` sectionTitle; shelves horizontal contentPadding 20 dp gap 12 dp of `ElaraCoverTile`/`ElaraTrackTile` 150 dp with titles; wrap groups for pills (FlowRow); hidden when empty; keys occurrence. No Stations. Left padding 20 dp.
- [ ] **7.2 Rewrite `SearchScreen.kt`** per spec §5.3/§9, preserving all existing search behavior from old SearchScreen:
  - Collect query, results, history, `isConnecting`, `sourceSetting`; no autofocus on open. Header `ElaraLargeHeader("Search", showDivider = false)`; `ElaraSearchField(query, onValueChange = viewModel::setSearchQuery, placeholder = "What do you want to listen to?", height = 46.dp, onSearch = { focusManager.clearFocus() })` 12 dp below title, horizontal 20 dp; 22 dp accent circular indicator 8 dp right of field while `isConnecting`; preserve clear X.
  - Empty query: if history nonempty `ElaraSectionHeader("Recent searches", actionLabel = "Clear", onAction = viewModel::clearSearchHistory)`; wrap of 36 dp `pillFill` pills textPrimary 15 sp Medium; tap sets query via `setSearchQuery`; keys occurrence. If no history: show existing empty helper copy from old SearchScreen (preserve text; restyle secondary body).
  - Nonempty query: results list LazyColumn; each result `ElaraTrackRow` style at 60 dp with subtitle = artist + (", " + source label? preserve existing AUTO source label logic from old SearchScreen — copy exact function that appends source when `sourceSetting == AUTO`), onSubtitleClick → `onOpenArtist(track.artist, track)` if nonblank; trailing plus opens `ElaraTrackActionsHost`; row click `viewModel.playTrack(track, results)` (same as old SearchTrackItem callback); keys occurrence; downloadStates = viewModel.downloadStates. No results message while not connecting: preserve existing copy ("No results for ..." etc. from old screen); connecting with stale results keeps list and spinner at field. Empty results + blank query handled above. Host receives onOpenArtist/onOpenAlbum.
  - Use `LazyColumn` with bottom pad `LocalShellBottomInset + 16.dp`; search field/header scroll with content or stays fixed? Keep header + field as LazyColumn items so results scroll cleanly; field stays 46 dp.
- [ ] **7.3 Wire in `MainScaffold`:** register `explore` route (`ExploreScreen`, owner EXPLORE) and replace `search` route with new `SearchScreen` passing existing `openArtist`/`openAlbum` helpers (owner stays SEARCH; `onOpenCategory` in Explore must also set search tab? Old callback `viewModel.setSearchQuery(category)` then navigates to search tab; implement `openTab(ElaraTab.SEARCH); viewModel.setSearchQuery(category)`). Tab bar now fully functional for all four tabs (Home, Explore, Library, Search).
- [ ] **7.4 Verify & commit:** compile + unit tests; commit `feat(ui): add Explore and rebuild Search`.

---

### Task 8: Song list (browse), Playlist/Liked detail, Edit sheet, inline search, reorder

**Files:**
- Rewrite: `ui/screens/BrowsePlaylistScreen.kt`, `ui/screens/PlaylistDetailScreen.kt`; modify `MainScaffold.kt` route wiring.

**Interfaces (Produces):**
```kotlin
@Composable fun BrowsePlaylistScreen(viewModel, onBack, onOpenArtist: (String, Track) -> Unit, onOpenAlbum: (String, String) -> Unit)
@Composable fun PlaylistDetailScreen(viewModel, playlistId: String, onBack, onOpenArtist: (String, Track) -> Unit, onOpenAlbum: (String, String) -> Unit)
```
- [ ] **8.1 Rewrite `BrowsePlaylistScreen.kt`** per spec §5.6:
  - Collect current browse playlist/loading/error flows (read old screen for exact flow/callback names; preserve `loadBrowsePlaylist`, `saveBrowsePlaylistToLibrary`, `playTrack(track, tracks)`), `playlists`, `downloadStates` (pass StateFlow to rows).
  - `ElaraCompactHeader(title = if (isAlbum) "ALBUM" or title? Follow spec §5.6 exact header: top Back + right "+ Add" pill; title (browsePlaylist title) `detailTitle`; subtitle/meta line `rowSubtitle` e.g. track count/artist details as existing copy; inspect spec §5.6 and old BrowsePlaylistScreen for meta). "+ Add" `ElaraPill` placed top right of header row (use `ElaraCompactHeader` with `title` maybe empty? Compose header manually if title must sit below; follow spec exact layout): shows "Add" with plus icon; when already saved (`ElaraDerivations.isSavedBrowseTitle(title, playlists)`) shows check icon + "Saved" and is disabled/non-actionable. Click → `viewModel.saveBrowsePlaylistToLibrary()`.
  - States: loading skeleton rows while loading; load error panel with "Retry" action calling `viewModel.loadBrowsePlaylist(browseTile)` / existing retry from old screen; null/empty tracks state preserving existing copy; list of `ElaraTrackRow` rows: subtitle = artist + optional album? Read old BrowsePlaylistScreen/`SearchTrackItem` row format and spec §5.6 ("rowSubtitle"). onSubtitleClick → `onOpenArtist(track.artist, track)` (nonblank); onMore → controller.show(track); default trailing plus; downloadStates flow; keys occurrence; dividers inset 78 dp; bottom pad `LocalShellBottomInset + 16.dp`; host attached. No PlayShuffleRow/play-all header.
- [ ] **8.2 Rewrite `PlaylistDetailScreen.kt`** per spec §5.6, preserving current logic (read the current file first):
  - Resolve playlist: `if (playlistId == "liked")` (verify special id used today; old code uses `playlistId == "liked"` or similar — preserve exact condition) liked songs from `viewModel.likedTracks`; else `viewModel.playlists.find { it.id == playlistId }`. Keep existing empty/not-found behavior ("Playlist not found" / delete pops back). Header art: Liked generated rose tile (new flat `pillFill`/accent gradient block via `ElaraPlaylistCover` for "Liked Songs" with heart icon optional; spec: flat generated rose tile), user playlist `coverArt` if nonblank else `ElaraPlaylistCover(name, id)`; title display `detailTitle`-ish under compact header; meta "${tracks.size} songs" (and existing description? preserve spec §5.6: header displays title + meta; read spec for any description line). No PlayShuffleRow.
  - Top-right pill in compact header: "Edit" (`action` accent); in reorder mode becomes "Done". Sheet state `showEditSheet`; query `rememberSaveable`; sort `rememberSaveable { mutableStateOf(PlaylistSort.CUSTOM) }`; reorderMode `rememberSaveable`. Persisted sort: old screen keeps sort in memory; preserve `PlaylistOrdering.filter`/`apply`. Search query filters with `PlaylistOrdering.filter(tracks, query)` for display; sort applied with `PlaylistOrdering.apply(filtered, sort)`; never mutate stored list except explicit save/reorder.
  - Inline search: when `tracks.size >= 8 || query.isNotEmpty()` show `ElaraSearchField(value=query, onValueChange={query=it}, placeholder="Find in this playlist", height=44.dp, imeSearch=false)` 16 dp above list; no-match copy `No songs in this playlist match "$query".` (exact punctuation from current screen/PlaylistOrdering tests).
  - Edit sheet (`ElaraSheet` title? compact): options as `ElaraSheetAction` rows:
    - Sort group: each `PlaylistSort` option with check trailing accent when selected; labels from existing `PlaylistSort.label` (verify current API; preserve exact "Custom order", "Title A–Z", "Artist A–Z", "Duration" etc.). Liked: Sort options only + Download all. User playlists: Sort + when `sort != CUSTOM` show "Save this order" (calls `viewModel.savePlaylistOrder(playlistId, PlaylistOrdering.apply(tracks, sort))`, closes sheet, resets sort to CUSTOM? Old screen behavior: check current implementation; keep call + close). "Reorder" action (user playlists only) enabled only when `query.isBlank() && sort == CUSTOM`; when disabled show helper line below "Clear the search and choose Custom order to reorder."; tap enters reorderMode, closes sheet, clears query (already blank required). User playlists only: Rename (opens `TextInputDialog(title = "Rename Playlist", initialText = ...)`), Delete (confirm `ElaraDialog(destructive = true)` then `viewModel.deletePlaylist(id)` + onBack); Liked Edit has Sort + Download all only. "Download all" calls existing `viewModel.downloadPlaylistTracks(tracks)` (check actual callback in current file). Liked has no rename/delete.
  - Reorder mode: hide trailing plus, rows show 3-line accent `ElaraIcons.DragHandle` at right; keep existing drag math (row height 56 dp, spacing 4 dp, pitch 60 dp, long-press/drag gesture + `animateItem` adapted from current file lines with `AutoScroll` helper if present — reuse current drag implementation), on drop call `viewModel.moveTrackInPlaylist(playlistId, from, to)`; caption "Drag the handle on the right to change the order." `rowSubtitle` textSecondary; Done pill exits. Liked cannot reorder.
  - Normal rows: `ElaraTrackRow(rowHeight=58.dp or 60.dp, dividerStartInset=78.dp, downloadStates=viewModel.downloadStates, onMore = { controller.show(track, removeLabel = if (liked) "Remove from Liked Songs" else "Remove from playlist", onRemove = { ... existing callback ... }) }`; tap plays displayed (filtered/sorted) list via `viewModel.playTrack(track, displayedTracks)`, preserving existing behavior; subtitle artist clickable → onOpenArtist; keys occurrence; bottom pad `LocalShellBottomInset + 16.dp`; host attached.
- [ ] **8.3 Wire routes:** `browse_playlist` route uses new `BrowsePlaylistScreen` with openArtist/openAlbum; `playlist/{playlistId}` uses new `PlaylistDetailScreen`. Remove old calls to PlayShuffleRow/Reorder/PlaylistDetail leftovers. Verify `PlaylistOrderingTest` untouched passes.
- [ ] **8.4 Verify & commit:** compile + all unit tests; commit `feat(ui): rebuild browse playlist and playlist detail with edit/reorder`.

---

### Task 9: Now Playing, Lyrics mode, Playback ("Speaker") sheet

**Files:**
- Rewrite: `ui/components/FullScreenPlayer.kt`; create `ui/components/PlaybackSheet.kt` (may split `NowPlayingLayers.kt` if helpful for file size); update `LyricsStyle.kt`; modify `MainScaffold.kt` call signature; test `LyricsStyleTest.kt`.

**Interfaces (Produces):**
```kotlin
@Composable fun FullScreenPlayer(viewModel: MainViewModel, onDismiss: () -> Unit, onSettings: () -> Unit, onOpenArtist: (String, Track) -> Unit)
@Composable fun PlaybackSheet(viewModel: MainViewModel, track: Track, visualizerOn: Boolean, onVisualizerChange: (Boolean) -> Unit, onDismiss: () -> Unit, onSettings: () -> Unit)
internal object LyricsStyle {
    const val ScrimAlpha = 0.74f; const val ActiveAlpha = 1f; const val InactiveAlpha = 0.55f
    const val EmptyAlpha = 0.80f; const val EdgeFadeDp = 56f; const val ScrollMillis = 240
}
```
- [ ] **9.1 Rewrite UI tree** per spec §5.9–5.10 while preserving all existing playback logic/callbacks from current `FullScreenPlayer.kt`:
  - Full-bleed `Box(Modifier.fillMaxSize().playerBackdrop(rememberPlayerBackdrop(track.albumArt, BackdropKind.NOW_PLAYING)))`; white system icons + 10% black status-bar-height+16 dp top scrim in light theme; restore bars on dispose/exit using existing `PlayerSystemBars` approach updated to backdrop colors.
  - Collect top-level: currentTrack, isPlaying, isShuffle? (only needed by PlaybackSheet, collect there), repeat? (sheet), currentLyrics, lyricsLoading, playbackError (existing), isQueueOpen, maybe `playback...`; **do not collect positionMs/durationMs at this level** — only inside leaf `SeekSection` and lyric follow leaf (preserve performant pattern from current file).
  - Layout: 44 dp top area with centered 40×5 dp white 70% capsule handle (drag/swipe-down >120 dp or vertical fling collapses via `onDismiss`; implement drag on root with vertical drag only when lyrics list not consuming; tapping handle also collapses optional); 330 dp square artwork at x=30 dp, y≈83 dp below status bar; Coil artwork radius 6–8 dp, shadow large (light only) per spec; if albumArt blank use fallback warm tile; Lyrics mode replaces same rect with `LyricsStage` (crossfade 180 ms).
  - Title `playerTitle` white center single line ellipsis, 24 dp below art; artist `playerArtist` white 85% center clickable → `onOpenArtist(track.artist, track)` if artist nonblank; **1.21.0 download progress:** directly below artist, only while `downloadStates[track.id] is DownloadManager.State.Downloading`: collect flow inside leaf, show 18 dp row with 14 dp accent/white indicator + `DownloadProgressFormat.label(progress) ?: "Downloading"` in `progressLabel` white 82% + 3 dp progress bar 160 dp; no row otherwise (reserve no space when idle).
  - `SeekSection` leaf: elapsed/remaining times (`playerTime` white 70%), 330 dp × 6 dp seek track (white 24% track, white fill, thumb maybe 12 dp white on drag), scrub updates elapsed preview and calls `viewModel.seekTo`/existing seek callback on release; remaining shows `-m:ss`; copy existing time formatting `formatClock`.
  - Transport row: three 64 dp targets centered at 89.25/194.5/300.25 dp (i.e., spaced evenly within 330 dp minus target widths: Row width 330 dp, prev/next 64 dp, center 64 dp, SpaceBetween? Use 3 equal weighted boxes), icons: prev double triangle white, play/pause white 36×? (mockup play triangle ~38 dp), next double triangle white; calls existing `skipToPrevious`/toggle play/`skipToNext` callbacks. Main play button NOT accent circle (mockup white glyph no circle; verify mockup: white triangle/pause directly).
  - Utility row 15 sp SemiBold white "Lyrics" · "Speaker" · "Up Next" at centers x≈80/195/310 dp; Lyrics toggles `showLyrics` (white 100% when on, white 72% off acceptable? spec bottom "Lyrics" remains white when on); Speaker opens `PlaybackSheet`; Up Next calls `viewModel.setQueueOpen(true)`.
  - Back handling: highest `isQueueOpen` (Task 9: delegate to old QueueDrawer temporarily inside FullScreenPlayer; Task 10 replaces with UpNextScreen) → close queue (`viewModel.setQueueOpen(false)`); else `showLyrics` → close lyrics; else `showPlaybackSheet` handled by sheet; else `onDismiss()`. FullScreenPlayer itself shows old `QueueDrawer` only as temporary placeholder in Task 9 (`if (isQueueOpen) QueueDrawer(viewModel, onDismiss = { viewModel.setQueueOpen(false) })`) so nothing regresses before Task 10.
  - Playback error: keep existing playback error text/snackbar affordance restyled white/error on backdrop, no behavior change.
  - `LyricsStage` private composable in `FullScreenPlayer.kt` or `PlayerLyrics.kt`: reuse existing synced lyrics logic untouched (line selection, auto-follow, manual scroll pause, "Jump to current line" pill, tap-to-seek `lyricSeekTargetMs`, loading/empty states). Style per spec §5.10: lines lyricActive white 100% / lyricInactive white 55% over 74% black stage scrim [stage scrim drawn behind lyrics stage only, rounded 8 dp optional], left-aligned at 30 dp, 20 dp line spacing, edge fade masks in `LyricsStyle.EdgeFadeDp`, loading = small white70 indicator + "Loading lyrics." 13 sp white70 centered; no lyrics/error = "Lyrics not available for this song." white70 15 sp centered. Verify text contrast via updated `LyricsStyleTest`:
    - Replace references to `UpcomingAlpha`/`PastAlpha` with `InactiveAlpha`; tests assert `ActiveAlpha == 1f`, `InactiveAlpha == 0.55f`, `ScrimAlpha >= 0.70f`, `EmptyAlpha >= 0.75f`, scroll duration 240, edge fade 56; existing `lyricLineState`/`lyricSeekTargetMs` tests preserved; add composite contrast assertions (white*ActiveAlpha over fallback dark stage after scrim ≥ 7; white*InactiveAlpha over same ≥ 3; empty text ≥ 4.5 using `contrastRatio` on composited colors).
- [ ] **9.2 `PlaybackSheet.kt`** per spec §5.10, using `ElaraSheet` title "Playback" and `ElaraSheetAction` rows/dividers, 52 dp rows, accent icons, scrollable, bottom nav padding:
  1. Shuffle — trailing value "On"/"Off" accent when on; `viewModel.toggleShuffle()`, collect `isShuffle`.
  2. Repeat — trailing "Off"/"All"/"One" (existing cycle labels from old player; preserve `viewModel.cycleRepeat()` semantics).
  3. Sleep timer — inline options Off/5 min/15 min/30 min/45 min/60 min (`SleepTimerOptions = listOf(null, 5, 15, 30, 45, 60)` as current player); show current remaining/`sleepTimerRemainingMs` status (collect leaf to avoid recomposing sheet every second? acceptable leaf) and selectable pills/rows; calls `viewModel.setSleepTimer(minutes)`; dismiss on select? keep sheet open? choose dismiss after selection like old sheet; preserve existing behavior.
  4. Like / Unlike — heart icon; `viewModel.toggleLikeTrack(track)`; label changes based on `likedTracks` membership; keep sheet open or dismiss? Old dropdown dismissed; here toggle and keep sheet open with updated label, close via swipe/back; acceptable.
  5. Add to playlist — opens `AddToPlaylistDialog(viewModel, track, onDismiss = { showAdd = false })` after closing sheet.
  6. Add to queue — `viewModel.addToQueue(track)` + existing toast feedback; dismiss.
  7. Play next — `viewModel.playNextInQueue(track)`; dismiss.
  8. Download row via `downloadActionUi`: DOWNLOAD/RETRY → `viewModel.downloadTrack(track)`, dismiss (Error → label "Download failed · Retry"); REMOVE → existing deleteDownload callback, dismiss; DOWNLOADING disabled showing progress label/percent.
  9. Share — existing share helper, dismiss.
  10. Visualizer — trailing `ElaraSwitch`; state `rememberSaveable { mutableStateOf(false) }` hoisted in FullScreenPlayer if strip is rendered in stage: PlaybackSheet accepts `visualizerOn: Boolean, onVisualizerChange: (Boolean) -> Unit` additional params; when On, `LiveSpectrumBars(viewModel.spectrumTapper, ...)` recoloured white rendered as 36 dp strip at bottom of lyrics/artwork stage or just above title block; non-interactive; default Off; no persistence.
  11. Player settings — row calls `onSettings()` after dismissing sheet/settings handling (FullScreenPlayer onSettings callback closes player then shell opens player_settings; preserve existing wiring).
  - Interface as declared above; FullScreenPlayer owns `var visualizerOn by rememberSaveable { mutableStateOf(false) }` and passes it down.
- [ ] **9.3 Update `MainScaffold`:** call `FullScreenPlayer(viewModel, onDismiss = collapse (sets queue false + player false), onSettings = expand false + open settings route, onOpenArtist = { name, seed -> collapse player/queue; openArtist(name, seed) })`. Existing `player_settings` route (legacy) remains until Task 11.
- [ ] **9.4 Verify & commit:** run `LyricsStyleTest` + all unit tests + compile; commit `feat(ui): rebuild Now Playing, lyrics mode and Playback sheet`.

---

### Task 10: Up Next overlay

**Files:**
- Create: `ui/components/UpNextScreen.kt`; modify `FullScreenPlayer.kt` to host it; delete `ui/components/QueueDrawer.kt`; verify no other references.

**Interfaces (Produces):**
```kotlin
@Composable fun UpNextScreen(viewModel: MainViewModel, onClose: () -> Unit, modifier: Modifier = Modifier)
```
- [ ] **10.1 Implement `UpNextScreen`** per spec §5.11, reusing current `QueueDrawer` logic (read it before deleting):
  - Collect queue, queueIndex, currentTrack, similarTracks, isShuffle/repeat not needed here. `upcoming = queue.drop(queueIndex + 1)` (same as old drawer); keys `LazyKeys.withOccurrence(upcoming) { it.id }`; suggestions keys `LazyKeys.withOccurrence(similarTracks) { it.id }`.
  - Full-bleed backdrop `rememberPlayerBackdrop(currentTrack?.albumArt, BackdropKind.UP_NEXT)` (separate gradient, no blanket NP darkening); content scrolls over it; top handle 40×5 dp white 70%; vertical drag down >80 dp or fling on handle/header closes; white status icons/scrim preserved (FullScreenPlayer owns bars; UpNext overlays its backdrop).
  - Top header: 56 dp+ space; 62 dp? Follow spec §5.11 header: 64 dp artwork at 24 dp start, title `queueHeaderTitle` white 1 line, artist `queueHeaderArtist` white 82% 1 line, below/alongside layout exact; **"Playing Next"** `sectionTitle` white 20 sp at x=24 dp; right "Clear" `action` white 70% shown only when `upcoming.isNotEmpty()`; calls `viewModel.clearQueue()` (preserves existing clear-queue behavior; check semantics in old QueueDrawer and keep; verify it clears upcoming not current). No other header icons.
  - Upcoming rows (height 56 dp, art 40 dp, title `rowTitle` white, artist `rowSubtitle` white 82%, white 80% 16×12 drag handle `ElaraIcons.DragHandle` at end; no plus button): tap → `viewModel.jumpToQueueIndex(absoluteIndex)` (keep overlay open? Old QueueDrawer does not close on tap, it just jumps; keep); vertical long-press drag reorder reused from old QueueDrawer (`detectDragGesturesAfterLongPress`, `animateItem`, graphicsLayer, `stepPx = 60.dp.toPx()`, on drop `viewModel.moveInQueue(upcomingStart + from, upcomingStart + to)`); swipe-left remove via Material3 `SwipeToDismissBox` (end-to-start only, transparent background, subtle delete hint icon white 70% revealed) with `confirmValueChange` calling `viewModel.removeFromQueue(absoluteIndex)` and returning true; combine swipe wrapper outside drag pointer or drag handle/row pointer; ensure horizontal swipe and vertical drag don't fight (row content inside SwipeToDismissBox, drag pointer on full row; if gesture conflict, restrict vertical reorder to drag handle zone while keeping swipe usable on row — document chosen behavior in commit notes). Swipe removed rows animate via `animateItem`.
  - Empty upcoming: centered white 82% text "Nothing up next" and helper "Songs you add to the queue will show up here." (reuse existing wording from old QueueDrawer's EmptyRow; style with new tokens) under "Playing Next".
  - "Suggested" section when `similarTracks.isNotEmpty()`: heading `sectionTitle`? Spec says Suggested; use sectionTitle white or overline? Follow spec §5.11 exact ("Suggested" heading white 20 sp bold per sectionTitle pattern, check spec text); rows 56 dp art 40 dp + title/artist + two trailing 48 dp white icon buttons: play-next (existing `Icons`/`ElaraIcons` equivalent; contentDescription "Play next") calls `viewModel.playNextInQueue(track)`, add-to-queue (contentDescription "Add to queue") calls `viewModel.addToQueue(track)`; keys occurrence; no drag/swipe. Preserve suggestion source `viewModel.similarTracks`.
  - Bottom padding navigationBars + 24 dp; overlay fills screen; animate in slide-up 240 ms.
- [ ] **10.2 Host inside `FullScreenPlayer`:** replace temporary old QueueDrawer render with `AnimatedVisibility(visible = isQueueOpen, enter slideInVertically { it } + fadeIn, exit slideOutVertically { it } + fadeOut)` containing `UpNextScreen(viewModel, onClose = { viewModel.setQueueOpen(false) })`. UpNext rows tap-jump only (no actions menu per spec). Back closes queue first (existing BackHandler order in FullScreenPlayer).
- [ ] **10.3 Delete `QueueDrawer.kt`** after verifying `Select-String` returns no `QueueDrawer(` references. Old `Simil...`/drag helpers not reused elsewhere.
- [ ] **10.4 Verify & commit:** compile + all unit tests; commit `feat(ui): add Up Next overlay`.

---

### Task 11: Restyle preserved screens — Downloads, Player settings, Listening stats, Wrapped

**Files:**
- Rewrite visuals only: `ui/screens/DownloadsScreen.kt`, `PlayerSettingsScreen.kt`, `ListeningStatsScreen.kt`, `WrappedScreen.kt`; rewrite visuals of `ui/components/PlayShuffleRow.kt`; modify `MainScaffold.kt` (Downloads callbacks + signature).

**Interfaces (Produces):**
```kotlin
@Composable fun DownloadsScreen(viewModel, onBack, onOpenArtist: (String, Track) -> Unit, onOpenAlbum: (String, String) -> Unit)
@Composable fun PlayShuffleRow(onPlay: () -> Unit, onShuffle: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, trailing: (@Composable () -> Unit)? = null) // existing signature preserved
```
- [ ] **11.1 `DownloadsScreen.kt`** per spec §5.12 + summary's 1.21.0 constraints:
  - Keep ALL existing data/copy/callbacks: collect downloadedTracks, downloadStates, storage info; compute `summaryLabel` exactly as today (keep function/composable names referenced by `DownloadsSummaryLabelTest`; do not change its logic or copy); active panel lists `Downloading` entries (from `downloadStates` + carried track) with inline `DownloadProgressFormat` bar/label, rows as today (no pause/resume/cancel); storage usage bar; `PlayShuffleRow` (now restyled two equal 44 dp `pillFill` pills with accent play/shuffle icons + `action` "Play"/"Shuffle", calls same `playTrack(tracks.first(), tracks)` and shuffled playback callbacks) only when downloaded list nonempty; completed list rows art 46 dp, title `rowTitle`, artist `rowSubtitle`, tap plays lists via existing callback, long-press opens actions host, trailing 40 dp textSecondary icon buttons: More/overflow opens host, Delete → existing `viewModel.deleteDownload(track.id)`; exact empty copy "Nothing saved offline yet" + existing helper; compact header Back + title "Downloads". Actions host replaces old TrackContextMenu usage; subtitle artist clickable → onOpenArtist(track.artist, track) if nonblank. Keys occurrence; bottom pad `LocalShellBottomInset + 16.dp`. No new controls.
  - Remove Aura background/Brush usage; use `ElaraTheme.colors` / `ElaraTheme.type`.
- [ ] **11.2 `PlayShuffleRow.kt`** restyled only; same callbacks/semantics; only Downloads imports it after Task 8/9.
- [ ] **11.3 `PlayerSettingsScreen.kt`** per spec §5.12: read current file and keep every setting row/action/copy/logic (theme mode selector, Data Saver if present, speed mode, autoplay, crossfade, smart shuffle, equalizer/audio settings, UPDATES card with existing update status/check action and `UpdateReadyDialog` behavior via `UpdateStatusText`— don't touch `UpdateStatusTextTest` targets). Restyle: compact header Back + title "Player settings" (or existing title string — preserve existing title; check file), grouped sections using `sectionTitle` headings, `ElaraMenuRow`/settings rows with `chrome`/`pillFill`, switches/sliders/segmented from Elara primitives, dividers, bottom pad `LocalShellBottomInset + 16.dp`. Preserve `EqualizerBars` usage: move/recolour it using live spectrum if needed or keep a private copy in `PlayerSettingsScreen.kt`/new `ElaraEqualizerBars.kt` before AuraSectionHeader deletion in Task 13; no behavioral edits. No in-shell update banner.
- [ ] **11.4 `ListeningStatsScreen.kt`** restyle per spec: compact header Back + title (existing); preserve existing two stats cards + explanation copy/data; cards `chrome`/`pillFill` rounded, numbers display/section typography, accent highlights, bottom pad; no flow/logic changes.
- [ ] **11.5 `WrappedScreen.kt`** restyle per spec: compact header Back + title "Elara Wrapped" with trailing 40 dp Share icon action in header calling existing share callback/recap text unchanged; current month only (no selector); hero block on `rememberPlayerBackdrop(albumArt?, BackdropKind.NOW_PLAYING)` or existing gradient fallback with white month/heading/values; sections "Top songs this month" rows restyled chrome/pill; existing footnote copy; preserve existing empty state text; logic unchanged.
- [ ] **11.6 Wire in `MainScaffold`:** update `downloads` route to new signature with openArtist/openAlbum; ensure `player_settings`, `listening_stats`, `wrapped` still compile/route with same callbacks; `onSettings` from FullScreenPlayer opens `player_settings` route and collapses player (owner preserved).
- [ ] **11.7 Verify & commit:** all unit tests (especially `DownloadsSummaryLabelTest`, `UpdateStatusTextTest`) + compile; commit `feat(ui): restyle downloads, player settings, stats and Wrapped`.

---

### Task 12: Restyle dialogs & delete legacy TrackContextMenu

**Files:**
- Modify visuals only: `ui/components/SourceSettingsDialog.kt`, `ImportSpotifyDialog.kt`, `PlaylistDialogs.kt`, `UpdateReadyDialog.kt`; delete `ui/components/TrackContextMenu.kt`.

**Interfaces:** Preserve every existing public function signature (`SourceSettingsDialog(...)`, `ImportSpotifyDialog(viewModel, onSuccess, onDismiss)`, `TextInputDialog(title, initialText, confirmLabel, onConfirm, onDismiss)`, `AddToPlaylistDialog(viewModel, track, onDismiss)`, `UpdateReadyHost(viewModel)`, `UpdateReadyDialog(release, onInstall, onDismiss)`).

- [ ] **12.1 `SourceSettingsDialog.kt`** restyled per spec §5.12: keep exact title "Music Source", intro copy, source radios, Data Saver switch, Backup/Restore row, diagnostics load/copy actions, warning text, single confirm button "Done", separate restore confirmation AlertDialog ("Replace your library?", destructive "Choose file", "Cancel"), all file-picker launchers/state/backup/restore/diagnostics content untouched. Visual: use `ElaraDialog` or scrollable `ElaraSheet` with `surface` 20 dp corners, accent radios/switch, `pillFill` 12 dp diagnostics monospace panel, accent text actions. Do not change strings other than none. Keep title string exactly "Music Source".
- [ ] **12.2 `ImportSpotifyDialog.kt`** restyled only: preserve input/paste/loading/success/error states and copy/branches; apply Elara dialog/sheet, pill text field, accent button/actions, progress indicator.
- [ ] **12.3 `PlaylistDialogs.kt`** restyle `TextInputDialog` (create/rename) and `AddToPlaylistDialog` (playlist picker rows with check accent, create-new flow) using `ElaraDialog`/`ElaraSheet` and Elara typography/fields; preserve exact input validation, labels ("Create", "Add", "New Playlist", etc.) and callback behavior from current code.
- [ ] **12.4 `UpdateReadyDialog.kt`** restyle using `ElaraDialog`; preserve `UpdateReadyHost` dismissedVersion logic, strings, install/dismiss callbacks, and `UpdateStatusText` helper untouched.
- [ ] **12.5 Delete `TrackContextMenu.kt`** after `Select-String -Path app\src\main\kotlin -Pattern "TrackContextMenu"` shows only references inside the file itself (or none). If an old reference remains, migrate that call site rather than leaving dead code.
- [ ] **12.6 Verify & commit:** compile + all unit tests; commit `feat(ui): restyle dialogs and remove legacy track menu`.

---

### Task 13: Final Aura cleanup, theme tests, full verification

**Files:**
- Delete: `ui/theme/Color.kt`, `ui/theme/Palette.kt`, `ui/theme/Theme.kt`, `ui/theme/Type.kt`, `ui/theme/Brushes.kt`, `ui/theme/AuraBridge.kt`; old components `AuraAmbientBackground.kt`, `AuraGlass.kt`, `AuraLargeTitle.kt`, `AuraPillButton.kt`, `AuraProgressBar.kt`, `AuraRow.kt`, `AuraSearchField.kt`, `AuraSectionHeader.kt`, `CategoryGrid.kt`, `FloatingPlayer.kt`; tests `AuraPaletteTest.kt`, `CategoryGradientsTest.kt`.
- Modify: `ui/theme/ElaraTheme.kt` (remove legacy provider), `ui/theme/ElaraType.kt` (own `InterFontFamily` after Type.kt deletion), `ui/theme/ArtworkColors.kt` (remove Aura constants from `FallbackArtworkColors`), test `ThemeContrastTest.kt` rewrite (and `LyricsStyleTest` already updated Task 9).

- [ ] **13.1 Remove bridge and Aura files.** Before deleting each, run `Select-String -Path app\src\main\kotlin -Pattern "<symbol>"` to confirm no references outside files being deleted. For any surviving helper inside a deleted file (e.g. `EqualizerBars` in `AuraSectionHeader.kt`, `formatClock` etc.), move it to the owning Elara file/private helper first. Remove `LocalAuraPalette` provider and `AuraBridge.kt`. In `ElaraType.kt` move `InterFontFamily` definition from `Type.kt` (same bundled font resources). Update `ArtworkColors.kt`: replace `AuraAmbientRose`/`AuraAmbientViolet` in `FallbackArtworkColors` with raw warm values (top `Color(0xFFC4A395)`, accent `Color(0xFF6A2F3C)`, bottom `Color(0xFF502C3B)`); keep extraction logic and `ArtworkColorsTest` untouched/passing.
- [ ] **13.2 Rewrite `ThemeContrastTest.kt`** for Elara pairs using `contrastRatio`:
  - For both palettes: `textPrimary` on `bg`, `chrome`, `surface`, `pillFill` ≥ 7.0; `textSecondary` on `bg`, `chrome`, `surface`, `pillFill` ≥ 4.5; `accent` on `bg`, `chrome`, `surface`, `pillFill`, `accentSoft` ≥ 4.5; `error`, `success`, `warning` on `bg` and `chrome` ≥ 4.5; `onAccent` on light `accent` ≥ 4.5 (note: in dark theme accent is used for text/icons, not as a white-text button background — assert `accent` on `accentSoft`/`bg` instead of `onAccent` on dark accent).
  - Use `contrastRatio`/alpha compositing helper from `ContrastMath.kt`; if any measured pair fails, do not change mockup tokens silently — report to owner before deviating.
  - Delete `AuraPaletteTest.kt`, `CategoryGradientsTest.kt`.
- [ ] **13.3 Audit checklists (code review; record results in commit message or notes):**
  - `Select-String -Path app\src\main\kotlin -Pattern "Aura|aura"` returns no matches (except historical comments if unavoidable; remove them).
  - No "Marlo", "Paper Lanterns", "Low Tide Radio", "Station"/"Stations" strings added anywhere.
  - `git diff main --stat -- app/src/main/kotlin/com/piroman/elara/MainViewModel.kt app/src/main/kotlin/com/piroman/elara/data` is empty; `MainActivity.kt` diff is theme import/call only.
  - Every track/queue/search/history/downloads/lyrics Lazy list uses `LazyKeys.withOccurrence` (grep `items(` and verify keys).
  - Existing preserved tests unchanged: `DownloadsSummaryLabelTest`, `UpdateStatusTextTest`, `PlaylistOrderingTest`, `ArtworkColorsTest`, `LazyKeysTest`, `HomeRefreshPolicyTest`.
- [ ] **13.4 Full verification gate:**
  ```
  $env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug :app:verifyReleaseDex
  ```
  Expected: all JVM tests green, debug/release APKs build, release DEX verification passes. Record `app/build/outputs/apk/debug/app-debug.apk` and release APK paths + `git status`; do NOT change versionName/versionCode (stay 1.21.0 / 28 until owner approves release).
- [ ] **13.5 Owner device checklist:** hand over a checklist covering both themes: Home Top Picks/all Recently + See all + empty/error; Explore sections/categories; Search typing/spinner/IME/history/clear/AUTO source/no results; Library menu, Recently Added fallback, each sub-list, Artist hero/album + Add/Top Songs/See all; Browse + Add/Saved; Playlist Edit (Sort, Save order, Reorder constraints, Download all, Rename/Delete), Liked Edit (Sort + Download all only); inline search threshold; Now Playing visual parity, handle swipe, scrub, prev/pause/next, lyrics toggle + follow + tap seek + no lyrics, download row only while active; Playback sheet all 11 controls including sleep 5 min, download failed retry/remove, visualizer default off, player settings; Up Next order/clear/suggested/swipe/tap/drag/empty/back layering; Downloads summary/active rows/PlayShuffleRow/More/Delete/empty exact; stats two cards; Wrapped current month + share + empty; Player settings all controls + Updates; Music Source dialog title "Done" backup/restore/diagnostics; Import Spotify states; dialogs both themes; rotation/system bars.
- [ ] **13.6 Commit cleanup:** explicit `git add -A` is forbidden; stage the exact modified/deleted paths; commit `refactor(ui): remove legacy Aura UI and finalize Elara theme tests`.

---

## Final Deliverable

- Branch `feat/elara-ui-redesign` with tasks committed sequentially, all unit tests + `assembleRelease` + `assembleDebug` + `:app:verifyReleaseDex` green.
- Fresh review pass (subagent on `opencode/deepseek-v4.1-flash-free`, or self-review) against the spec feature matrix (`§8`), mockups, accessibility (`§9`) and this plan's Review Focus before reporting completion.
- No release/version bump until owner confirms device checklist; then a separate 1.22.0 / versionCode 29 release step.
