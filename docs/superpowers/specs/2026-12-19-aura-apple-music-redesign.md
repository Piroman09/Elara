# Elara — Aura: Apple Music-inspired redesign

**Status:** proposed — awaiting approval
**Date:** 2026-12-19
**Target:** native Android app (`com.piroman.elara`), Kotlin + Jetpack Compose
**Mockup:** [`2026-12-19-aura-mockup.html`](2026-12-19-aura-mockup.html) — direction C, card "Aura"
**Supersedes:** the black-and-violet, dark-only theme rules (see "What this supersedes")

---

## 1. Decision

Replace the current black + violet, dark-only look with **Aura**: a light-first,
Apple Music-inspired design.

- Warm off-white canvas (`#FDFBF8`), pure white surfaces, near-black ink.
- Coral-red accent (`#FA2D48`) for active states, play controls and links, with a
  darker coral (`#C81E38`) for small text so contrast passes on white.
- Large, tightly-tracked Inter titles; artwork-first shelves; clean rows with
  hairline separators; minimal chrome.
- Soft ambient colour washes on Home (coral → violet → mint) and an
  **artwork-derived** gradient behind Now Playing.
- Frosted-glass bars, mini player, transport panel and sheets, built from
  translucent fills + hairlines + soft shadows (no backdrop blur — see §5.4).
- Apple Music structure: large titles, horizontal artwork shelves, pill mini
  player, sheet-style full-screen player, glass queue drawer.

The user chose **direction C — Aura** from three visual mockups:

| Direction | What it was | Outcome |
|---|---|---|
| **A — Daylight** | Literal Apple Music light: white, black, coral, airy shelves | Not chosen — fresh but generic; loses Elara's character |
| **B — Midnight** | Same structure on true black; keeps the current dark identity | Not chosen — too small a leap; user asked for a whole new look |
| **C — Aura** | Light canvas + ambient album colour + glass + oversized artwork | **Chosen** — most "aesthetic", most distinctive, still clearly Apple Music |

---

## 2. Why

The user's words: *"i want a whole new look of ui like apple music more like
aesthetic"*. The app currently looks like a dark violet utility: black surfaces,
violet accents, glass cards. That is the opposite of Apple Music's warm, bright,
artwork-led clarity.

This redesign is meant to make the app feel like a different product on first
launch, without changing what it does. Playback, queue, downloads, likes,
search, stats and Wrapped must behave exactly as they do today.

---

## 3. Goals

- A visibly new app on every screen the user can reach — not a token swap.
- Apple Music's hierarchy (large titles, artwork shelves, clean rows) with C's
  warmth (ambient colour, glass, generous radii).
- One coherent system: colour, type, shape, spacing and motion defined once and
  reused everywhere.
- Light, fast, readable. No new jank on low-end phones; no regression in the 250
  existing unit tests or the release DEX gate.
- Ship a release APK the user can install and judge on device.

## 4. Non-goals

- **No dark variant in this pass.** The light Aura theme replaces the current
  dark theme. A dark Aura variant is the obvious follow-up once the light system
  is validated. (Call made — see §12.)
- No web-app work. The web/Capacitor redesign stays paused on `web-redesign-wip`.
- No new features or behaviour changes: no new feeds, no playback changes, no
  data-model changes, no new settings.
- No launcher icon or app-name change.
- No tablet / foldable layouts.
- No font other than Inter.

## 5. Anti-goals

- **Glass everywhere.** Glass is only for bars, sheets and the player's
  transport panel. Rows and shelves are flat.
- **Purple as an accent.** Violet survives only inside ambient gradients and
  Wrapped's expressive artwork. Nothing interactive is violet.
- **A shadow on every card.** Depth comes from artwork and the ambient
  background; shadows are reserved for floating surfaces (mini player, hero,
  dialogs, sheets, player artwork).
- **iOS chrome mimicry.** No fake status bar, notch, iOS back gesture or SF Pro.
  This is an Android app with Apple Music's *visual language*, not its platform
  furniture.
- **Decorative motion loops.** No continuously drifting gradients or pulsing
  glows. The existing equalizer indicator is the only looping animation.

---

## 6. Constraints

- `minSdk 26`, `targetSdk 34`, `compileSdk 36`; Compose BOM `2026.06.01`,
  Material3, Coil `2.5.0`, `material-icons-extended`, Navigation Compose.
- No emulator. Verification is: unit tests + `assembleRelease` + the
  `verifyReleaseDex` gate + the user installing the APK on a real phone.
- R8 is enabled for release; no reflection-hostile changes.
- The data-loss rules stay untouched: no persistence, playback or data-model
  edits are part of this redesign.
- No main-thread I/O. Artwork palette extraction and any bitmap work run off the
  main dispatcher (repo memory rule).
- Every handover bumps `versionCode` / `versionName` and adds a `build.gradle`
  changelog entry (repo convention).
- Do not touch files owned by the paused web work on `web-redesign-wip`.

---

## 7. Design system

### 7.1 Colour

Tokens live in `ui/theme/Color.kt`. Keep the existing `Aura*` symbol names where
the role is unchanged; rename the two old accent tokens so the code stops lying
about hue. Values below are the single source of truth.

**Brand and accent**

| Token | Value | Role |
|---|---|---|
| `AuraAccent` | `#FA2D48` | Primary accent: active tab, play fills, hearts, selected chips |
| `AuraAccentPressed` | `#E11D3F` | Pressed state for accent fills |
| `AuraAccentText` | `#C81E38` | Accent-coloured **text** below 18 sp (≈5:1 on white) |
| `AuraAccentSoft` | `#FFE8EC` | Tinted background behind accent chips/labels |
| `AuraOnAccent` | `#FFFFFF` | Text/icons on accent fills |

**Canvas and surfaces**

| Token | Value | Role |
|---|---|---|
| `AuraBg` | `#FDFBF8` | App canvas (warm paper white) |
| `AuraScaffoldSurface` | `#FDFBF8` | Scaffold background |
| `AuraSurface` | `#FFFFFF` | Cards, sheets, dialogs |
| `AuraContainer` | `#F4F0F6` | Chips, search field, secondary fills |
| `AuraOutline` | `#E8E2EE` | Hairlines and borders on light |
| `AuraField` | `#F2EEF5` | Text-field fill |
| `AuraMenu` | `#FFFFFF` | Dropdown / context menu surface |
| `AuraPlayerSurface` | `#E6FFFFFF` | Mini-player glass fill |

**Text**

| Token | Value | Role |
|---|---|---|
| `AuraTextPrimary` | `#1B1626` | Titles and body |
| `AuraTextSecondary` | `#6F6A7A` | Subtitles, metadata |
| `AuraTextTertiary` | `#9B95A5` | Captions, decorative only |
| `AuraOnArtPrimary` | `#FFFFFF` | Text over artwork/player gradient |
| `AuraOnArtSecondary` | `#CCFFFFFF` | Secondary text over artwork |

**Semantic**

| Token | Value | Role |
|---|---|---|
| `AuraSuccess` | `#15803D` | Success / imported |
| `AuraError` | `#D92D20` | Errors, destructive |
| `AuraDownload` | `#059669` | Downloaded tick / Downloads |
| `AuraWarning` | `#B45309` | Warnings, diagnostics |
| `SpotifyBrand` | `#1DB954` | Unchanged — Spotify-branded action only |

**Glass and shadow**

| Token | Value | Role |
|---|---|---|
| `AuraCard` | `#CCFFFFFF` | Standard glass fill (80% white) |
| `AuraCardStrong` | `#E6FFFFFF` | Denser glass (90% white) |
| `AuraCardBorder` | `#1A1B1626` | Hairline on light glass (10% ink) |
| `AuraCardSubtle` | `#66FFFFFF` | Barely-there fill |
| `AuraGlassBorder` | `#66FFFFFF` | White hairline on artwork/player |
| `AuraShadow` | `#1F1B1626` | Soft shadow (12% ink) |

**Ambient palette** (gradients only; never UI chrome)

| Token | Value |
|---|---|
| `AuraAmbientCoral` | `#FF9A7B` |
| `AuraAmbientRose` | `#FF5F7E` |
| `AuraAmbientViolet` | `#8B5CF6` |
| `AuraAmbientLavender` | `#C4B5FD` |
| `AuraAmbientSky` | `#7DD3FC` |
| `AuraAmbientMint` | `#5EEAD4` |
| `AuraAmbientWarm` | `#FFF3E9` |

**Renames (mechanical, one commit)**

- `AuraPurple` → `AuraAccent`
- `AuraViolet` → `AuraAccent` (both old accents collapse into one)
- `AuraLavender` → `AuraAmbientLavender`
- `AuraHomeGlow` → `AuraAmbientWarm` (only used to seed the Home wash)

**Material3 scheme** (`Theme.kt`): `lightColorScheme` with `primary =
AuraAccent`, `onPrimary = AuraOnAccent`, `secondary = AuraAccent`,
`background = AuraBg`, `onBackground = AuraTextPrimary`, `surface =
AuraSurface`, `onSurface = AuraTextPrimary`, `surfaceVariant = AuraContainer`,
`onSurfaceVariant = AuraTextSecondary`, `primaryContainer = AuraAccentSoft`,
`onPrimaryContainer = AuraAccentText`, `outline = AuraOutline`, `error =
AuraError`, `surfaceTint = Color.Transparent` (stop M3 tinting elevations).
Status bar: **dark icons** (`isAppearanceLightStatusBars = true`) and light
navigation bar for all normal screens. Full-screen player overrides both while
visible (§8.5).

**Contrast rules**

- `AuraAccent` on white is ≈3.8:1 — use it for fills, icons and text ≥18 sp only.
- Small accent text/links use `AuraAccentText`.
- `AuraTextSecondary` is ≈5:1 on white; `AuraTextTertiary` is decorative only.
- Any text over artwork or the player gradient is white, on a guaranteed dark
  scrim (≥35% black at the text end).

### 7.2 Typography

Bundle **Inter** (SIL OFL 1.1) as `res/font/inter_regular.ttf`,
`inter_medium.ttf`, `inter_semibold.ttf`, `inter_bold.ttf`,
`inter_extrabold.ttf`; include the licence at
`app/src/main/assets/licenses/inter-OFL.txt`. No SF Pro (not licensable).

`Type.kt` gets a full Material3 `Typography` plus a small `AuraType` object for
the styles M3 doesn't name well:

| Style | Size / line | Weight | Tracking | Use |
|---|---|---|---|---|
| Large title | 34 / 40 sp | 800 | −0.8 sp | "Home", "Search", "Library" |
| Section title | 22 / 28 sp | 700 | −0.4 sp | Shelf headings |
| Player title | 24 / 29 sp | 800 | −0.5 sp | Now Playing |
| Row title | 15 / 20 sp | 600 | −0.1 sp | Song / playlist rows |
| Body | 14 / 20 sp | 400 | 0 | Descriptions, dialogs |
| Caption | 12 / 16 sp | 500 | 0 | Metadata |
| Eyebrow | 11 / 13 sp | 700 | +1.2 sp, caps | "GOOD EVENING", "FROM ALBUM" |
| Tab label | 10 / 12 sp | 600 | 0 | Bottom nav |
| Duration | 12 / 16 sp | 500 | 0, `tnum` | Times, durations |

M3 slots: `displayLarge` = large title, `headlineMedium` = section title,
`titleMedium` = row title, `bodyMedium` = body, `labelMedium` = caption. All
`fontFamily = InterFontFamily`.

### 7.3 Shape, spacing, elevation

- Radii: 8 dp small art, 10 dp mini-player art, 12 dp tiles, 16 dp cards/fields,
  20 dp hero art/dialogs, 24 dp sheets/player panel, 999 dp pills.
- Spacing scale: 4 / 8 / 12 / 16 / 20 / 24 / 32 dp. Screen gutter 20 dp
  (was 16 dp); shelf gap 14 dp.
- Flat rows and cards (0 dp elevation). Shadows only on: hero card, artwork,
  mini player, dialogs, sheets, player artwork. Shadow = `AuraShadow`, 8–24 dp
  blur, 2–10 dp y-offset.
- Hairline separators: 1 dp `AuraOutline`, inset to the text start (not full
  bleed).

### 7.4 Material: ambient wash and glass

**Ambient wash** (`AuraAmbientBackground` composable):

- Base `AuraBg`; 3–4 radial blobs at 18–30% alpha:
  - Home: coral top-left, violet right, mint bottom, warm cream centre.
  - Search / Library: a quieter version (violet 12%, mint 8%) so content leads.
- Blobs are drawn as radial gradients; on API 31+ apply `Modifier.blur(48.dp)`
  to the blob layer for softness. On API < 31 the gradients are already soft —
  no fallback code path beyond skipping blur.
- Static. One composable per screen, drawn behind content; never re-created on
  scroll.

**Glass** (`Modifier.auraGlass(...)` helper):

- Fill `AuraCard` or `AuraCardStrong`, 1 dp `AuraCardBorder` (or
  `AuraGlassBorder` on artwork), radius per surface, `AuraShadow`.
- **No backdrop blur.** Compose has no cheap backdrop blur, and `Modifier.blur`
  blurs the composable itself, not what's behind it. Translucent white over the
  ambient wash reads as frosted and costs nothing. Do not fake it with a second
  content layer.
- Glass is limited to: bottom nav, mini player, player transport panel, queue
  sheet, dialogs/sheets, and small on-art chips. Everything else is flat.

### 7.5 Motion

Keep `Motion.kt` tokens. Add only:

- Press feedback: scale to 0.97 (`Motion.Quick`) on artwork tiles, hero, rows and
  pill buttons.
- Now Playing entrance: backdrop fades 200 ms, artwork 0.96 → 1.0 over 240 ms.
- Sheets: slide + fade 220 ms; dialogs fade + scale 0.98 → 1.
- No new looping animation. Compose respects the system animation scale; do not
  hand-roll timers that ignore it.

### 7.6 Iconography

`material-icons-extended`, 24 dp nav, 20 dp row actions, 16 dp metadata.
Outlined icons when inactive, filled when active (nav, heart, download, play
states). No custom icon font.

---

## 8. Screens

### 8.1 Shell — `MainScaffold`

- Background `AuraBg`; screens supply their own ambient wash.
- Bottom nav: 64 dp + system inset, glass (`AuraCard`), 1 dp top hairline,
  3 tabs (Home / Search / Library), icon 24 dp, label 10 sp, active `AuraAccent`,
  inactive `AuraTextSecondary`. Keep current tab state and navigation.
- Mini player: 12 dp side margins, 64 dp tall, radius 20 dp glass pill, 48 dp
  artwork (radius 10), title 14/600, artist 12 secondary, 32 dp play/pause in
  `AuraAccent`, 2 dp progress line at the bottom in accent gradient. Tap opens
  the player; keep existing queue/next behaviour.

### 8.2 Home — `HomeScreen`

- Header: eyebrow greeting ("GOOD EVENING") in `AuraTextSecondary` over the
  large title "Home" (34/800). Avatar circle 32 dp at the trailing edge. The
  greeting is kept — it is the one personal touch Apple Music doesn't have.
- **Hero card** (new visual element, no new data): first item of
  "Recommended playlists" (`featured`), rendered full-width, 16:10, radius 20,
  artwork fill + bottom scrim, eyebrow "FEATURED PLAYLIST", title 24/800 white,
  subtitle 12 white (`tile.subtitle`), glass play glyph bottom-right. Tapping
  uses the **same open action as that playlist's tile** — no new navigation or
  playback path. If `featured` is empty, no hero. When the hero is shown, the
  shelf starts at the second item (no duplicate) and hides entirely if the row
  had only one item.
- All existing rows stay, in current order, restyled:
  - Shelves (`Recommended playlists`, `Top charts`, `New releases`,
    `Throwback`): `AuraSectionHeader` (22/700 + equalizer; no "See All" — there
    is no all-items destination), tiles 140 dp, artwork 1:1 radius 12, soft
    shadow, title 13/600 two lines, subtitle 11 secondary.
  - Track shelves (`Quick picks / Recently played`, `Most played`,
    `Trending Songs`, `New songs`, YouTube rows): keep horizontal cards, 148 dp
    wide, artwork 1:1 radius 12, title 13/600, artist 11 secondary, playing
    state = 2 dp accent ring + mini equalizer scrim (keep the 1.15 language).
  - `Browse categories`: 2:1 rounded 16 dp gradient tiles from the ambient
    palette, title 16/700 white over a scrim; deterministic gradient per
    category (stable assignment, not random per recomposition).
  - `Trending searches`: pills on `AuraContainer`, 13/600, radius 999.
  - `HomeErrorBanner`: white card, radius 16, `AuraError` icon, retry pill.
- Pull-to-refresh keeps working; its indicator uses `AuraAccent`.
- Section spacing: 28 dp before each heading; 12 dp after.

### 8.3 Search — `SearchScreen`

- Large title "Search" + field: 48 dp, radius 12, `AuraField`, leading search
  icon, placeholder `AuraTextTertiary`, focus ring `AuraAccent` 1 dp.
- Recent searches as pills; clear action stays.
- Results: 56 dp rows with 44 dp artwork (radius 8), title 15/600, subtitle 12
  secondary, 12 dp tabular duration; hairline separators inset to text start.
- Browse categories: same gradient grid as Home.
- Empty / loading / error states restyled with the same type and accent.

### 8.4 Library — `LibraryScreen`

- Large title "Library".
- Pinned 2-up cards: Liked Songs (coral→rose gradient, heart glyph) and
  Downloads (`AuraAmbientMint`→sky gradient, download glyph), 1:1-ish, radius
  20, white titles, count in white 70%.
- Wrapped banner: wide gradient card (violet→coral) with "Your month in music",
  radius 20; keeps its route.
- Playlists: 64 dp rows, 52 dp artwork radius 10, title 15/600, meta 12,
  chevron/secondary action.
- Keep the existing entries exactly: the source-settings icon in the header, the
  Wrapped banner, the Playlists header with Import/New, the Liked Songs and
  Downloads cards, and the playlist rows. Do not invent new entry points:
  Player Settings stays on the player's ⋯ menu, and Listening Stats has a route
  but no visible entry today.

### 8.5 Full-screen player — `FullScreenPlayer`

- Background: artwork-derived gradient (`ArtworkColors`, §9) with a 35–55% black
  bottom scrim; fallback is the Aura ambient gradient (rose → violet → deep
  plum). Status/nav bar icons switch to **light** while the player is visible
  (`DisposableEffect`), restored on exit.
- Top bar: chevron-down 24 dp, centred "FROM ALBUM" eyebrow + `track.album`
  (the line the player already shows; hidden if blank), and an ellipsis menu.
  All white.
- **The ellipsis menu preserves today's player actions:** Sleep timer (the
  existing 5/15/30/45/60-minute options), Player settings (today's only route to
  `PlayerSettingsScreen`), and the existing "More options" items. They move off
  the top bar into the menu; none are dropped.
- Artwork: 78% screen width, square, radius 20, `AuraShadow`, 0 18 34.
- Title 24/800 white, artist 16 white 80%, heart 22 dp (accent when liked).
- Progress: 3 dp track white 30%, filled white, draggable thumb 12 dp; times 12
  tabular white 80%.
- Transport: glass panel radius 24 (white 16%, white 28% border, blur skipped),
  shuffle / prev / **play 56 dp white circle with dark icon** / next / repeat.
  Shuffle and repeat already exist (today in the queue drawer) — this is a
  visual relocation, not a new feature. Active state is white over the artwork.
- Bottom row: lyrics toggle and queue — 20 dp white. The queue button opens
  `QueueDrawer`.
- **No volume slider and no output/casting button.** Neither control exists in
  the app today; adding one would be a playback feature (and volume would touch
  `VolumeMix`). The mockup's volume row and airplay glyph are dropped.
- **The 3-chip Up next preview strip is removed** to keep the player calm. Those
  tracks are unchanged and one tap away in the queue drawer.
- Lyrics pane: glass panel, active line 18/700 white, inactive 15 white 60%;
  keep the existing lyric timing.
- Visualizer (`LiveSpectrumBars`): white bars at 60% opacity above the transport
  panel; no new animation loop.

### 8.6 Queue drawer — `QueueDrawer`

- Modal bottom sheet: `AuraSurface` at 96% + glass top radius 24, drag handle
  `AuraOutline`.
- Header "Up next" 22/700 + close.
- **Keep every existing section and action:** the shuffle / repeat / "Clear
  upcoming" row; the "Now Playing" card; "Next Up" with long-press
  drag-to-reorder, move-to-top and the per-row delete icon; and "Similar Songs"
  with play-next / add-to-queue. Restyle only — no feature is cut, and no swipe
  gesture is added (today removal is the delete icon).
- Rows: 52 dp, 40 dp artwork radius 8, title 14/600, artist 12, current track
  accent bar + `AuraAccent` title.
- Empty state: centred icon + "Nothing up next" 15/600 + caption.

### 8.7 Playlist / Browse detail — `PlaylistDetailScreen`, `BrowsePlaylistScreen`

- Hero: 200 dp artwork radius 20 with shadow, centred or leading per existing
  layout; title 26/800; meta 13 secondary; description 14 secondary.
- Actions: Play pill (`AuraAccent` fill, white 15/600, 44 dp) and Shuffle pill
  (glass, ink text), download button beside them.
- Track list: rows as §8.3, index numbers 12 tertiary when not playing, current
  row accent + equalizer.
- Keep error/empty/loading states and every existing action (long-press menu,
  download, like).

### 8.8 Downloads — `DownloadsScreen`

- Large title "Downloads"; storage summary card (white, radius 16) with usage
  bar in `AuraAccent`; rows 64 dp with 52 dp artwork; delete action in
  `AuraError`; empty state with download glyph.

### 8.9 Player settings — `PlayerSettingsScreen`

- Large title "Player settings"; grouped white cards radius 16 with 1 dp
  hairlines; section labels 11/700 caps secondary.
- Speed segmented control: 3 segments, selected `AuraAccent` fill/white text,
  unselected transparent/ink. Keep persistence and behaviour.
- Diagnostics block: monospace-ish 12 sp (Inter with `tnum`), secondary colour,
  copy action keeps working.

### 8.10 Listening stats — `ListeningStatsScreen`

- Large title; summary cards white radius 16; bar chart in `AuraAccent` with
  `AuraAccentSoft` tracks; labels 11 secondary; tabular numbers. Keep all
  existing data and empty state.

### 8.11 Wrapped — `WrappedScreen`

- Keep its expressive full-bleed gradient identity, re-paletted to
  coral → rose → violet → deep plum, with white type.
- Title 34/800, stat numbers 40/800, cards glass on the gradient (white 14%,
  white 24% border).
- Keep the share text action and all recorded stats. This screen is allowed to
  be the loudest in the app; it is a "moment", not a utility screen.

### 8.12 Dialogs and menus

`PlaylistDialogs`, `ImportSpotifyDialog`, `SourceSettingsDialog`,
`TrackContextMenu`: white `AuraSurface`, radius 20, title 20/700, body 14,
hairline dividers, pill buttons (primary accent fill, secondary `AuraContainer`),
destructive `AuraError`. Dropdowns: white, radius 14, `AuraShadow`, 14 sp items.
M3 defaults will pick up most of this from the scheme; override only what looks
wrong.

### 8.13 Splash and system chrome

- `themes.xml`: parent stays `android:Theme.Material.Light.NoActionBar`;
  `windowBackground` and `statusBarColor` = `@color/aura_bg` (`#FDFBF8`),
  `windowLightStatusBar = true`, navigation bar = `@color/aura_bg`.
- Update `res/values/colors.xml` `aura_bg` to `#FDFBF8`; leave launcher icon
  colours alone.
- Android 12 splash shows the existing icon on the light background — fine for
  this pass.

---

## 9. Artwork-derived colour (`ArtworkColors`)

New `ui/theme/ArtworkColors.kt`:

- Add `androidx.palette:palette-ktx:1.0.0`.
- `data class ArtworkColors(val top: Color, val bottom: Color, val accent: Color)`
  with a brand fallback (`AuraAmbientRose` → `AuraAmbientViolet` →
  `Color(0xFF2C1B66)`).
- `@Composable fun rememberArtworkColors(url: String?): ArtworkColors`:
  - `produceState` on `Dispatchers.IO`; load the bitmap through the app's Coil
    `ImageLoader` (memory-cache hit — the artwork is already on screen; never a
    second network fetch).
  - `Palette.from(bitmap).generate()`; pick a vibrant/dominant swatch for the
    top, darken/desaturate it for the bottom, clamp luminance so white text
    always passes; fall back per-field if a swatch is missing.
  - Cache in an `LruCache<String, ArtworkColors>` (24 entries) keyed by URL.
  - No disk I/O on the main thread; no exception escapes — failure returns the
    brand fallback.
- Used by `FullScreenPlayer` (backdrop), `FloatingPlayer` (progress tint only if
  it doesn't fight the accent), and optionally the playlist hero tint. Home
  keeps the fixed brand wash.

The gradient mapping and fallback selection are pure functions and get unit
tests (no Android framework needed).

---

## 10. Implementation plan

Token-first, then shell, then screens. Every phase compiles, passes the existing
tests and is committed separately.

1. **Theme foundation** — `Color.kt` rewrite + token renames across the tree;
   `Type.kt` with Inter; font assets + licence; `Theme.kt` light scheme and bar
   appearance; `themes.xml` / `colors.xml`; add Palette dependency;
   `AuraAmbientBackground`, `auraGlass`, `AuraType`, `AuraSectionHeader` (replaces
   `SectionHeading`), shared `AuraRow` / `AuraPillButton` primitives.
   The app still has old layouts but is now light — expected intermediate state.
2. **Shell** — `MainScaffold` nav bar + `FloatingPlayer` glass mini player.
3. **Home** — hero, shelves, rows, categories, error banner, pull-to-refresh
   colours.
4. **Search + Library** — field, results, category grid, pinned cards, Wrapped
   banner, rows.
5. **Player** — `FullScreenPlayer` artwork gradient, glass transport, lyrics,
   visualizer; `QueueDrawer` sheet.
6. **Remaining screens** — playlist/browse detail, downloads, player settings,
   listening stats, Wrapped, dialogs/menus.
7. **Release** — version `1.18.0 (25)`, changelog entry, full
   `testDebugUnitTest assembleRelease assembleDebug`, hand over `Elara.apk`.

Files expected to change: the 20 UI files that reference `Aura*`, plus
`app/build.gradle`, `app/src/main/res/values/{colors,themes}.xml`,
`app/src/main/res/font/*`, `app/src/main/assets/licenses/*`,
`app/src/main/kotlin/com/piroman/elara/ui/theme/*`,
`app/src/main/kotlin/com/piroman/elara/ui/components/*`,
`app/src/main/kotlin/com/piroman/elara/ui/screens/*`.

Update the repo memory (`MEMORY.md` theme rule, `issues-and-gotchas.md` if the
old "dark-only" note lives there) as part of phase 1 so future work doesn't
re-apply the superseded rule.

---

## 11. Testing and verification

- `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug`
  — all 250 existing tests stay green, plus new pure tests for
  `ArtworkColors` fallback/mapping and category-gradient assignment.
- `verifyReleaseDex` must pass; no ProGuard changes expected.
- No instrumentation tests (no emulator).
- Manual, on the user's phone: Home / Search / Library / playlist detail /
  player / queue / downloads / settings / stats / Wrapped; light status bar
  icons; scrolling smoothness; rotation; background playback notification
  unchanged.
- The user installs the release APK and reports. No "done" claims before that.

## 12. Calls made (correct me at approval)

These are the decisions the mockup didn't settle. Each is stated with its reason
so they are easy to overturn now rather than mid-build.

1. **Light-only this pass.** A is light, B is dark, C was shown light — and a
   whole new look is the point. A dark Aura variant is deferred, not cancelled;
   the token system is built so it can slot in later. If you want both from day
   one, say so — it roughly doubles the theme and per-screen verification work.
2. **Inter, not SF Pro.** SF Pro isn't licensable for Android; Inter is the
   closest open face and keeps the large-title look.
3. **Glass without backdrop blur.** Translucent fills + hairlines + soft
   gradients; real backdrop blur is expensive and not available as a Compose
   primitive. Decorative blobs blur only on API 31+.
4. **Hero on Home** uses the first Recommended playlist and its existing open
   action. No new data or navigation path. If that row is empty, no hero.
5. **Greeting stays** as an eyebrow above the "Home" title.
6. **Coral fills, darker coral text.** `#FA2D48` fails 4.5:1 for small text on
   white, so small accent text uses `#C81E38`.
7. **Material icons stay.** Outlined/filled pairing, no icon font.
8. **Version 1.18.0 (build 25)** for the handover.
9. **No volume slider or output button** in the player — neither exists, and
   volume would cross into playback (`VolumeMix`). The bottom row is lyrics +
   queue.
10. **No "See All"** on shelves — there is no all-items destination today, and a
    dead label is worse than none.
11. **Player extras move into the ⋯ menu** (sleep timer, player settings,
    existing more-options items) and the 3-chip Up-next strip is cut; the queue
    drawer keeps every section and action it has today.
12. **The hero playlist is de-duplicated** from the Recommended shelf; if that
    row has only one item, the hero shows and the shelf hides.

## 13. Risks

| Risk | Mitigation |
|---|---|
| Light-only feels harsh at night | Ambient warm canvas (not pure white), dark player; dark variant is the next phase |
| Accent contrast failures | `AuraAccentText` for small text; audit with a contrast check |
| Palette extraction jank / extra network | Coil memory cache, IO dispatcher, LruCache, brand fallback |
| Glass looks muddy over content | Glass only on floating surfaces; test over busy artwork |
| Big-bang token rename breaks compile | Mechanical rename in one commit, then full build before screen work |
| APK size grows (Inter + Palette) | ~0.5 MB acceptable; verify release APK size |
| Wrapped clashes with the calm system | Keep it as the one loud "moment"; shared type and accent only |
| Player status-bar icons wrong | `DisposableEffect` switch + restore; test enter/exit/back |

## 14. What this supersedes

- "ELARA is black and purple" and the black/violet token comments in
  `Color.kt`.
- The dark-only rule in `Theme.kt` and the repo memory.
- "Never tint surfaces violet" (violet is now ambient-only, not a surface tint).
- The old glass-card language (`AuraCard` on black) — glass is now white and
  limited to floating surfaces.
- The old near-default typography.

Everything else in the repo's non-negotiables still stands: no data-loss
regressions, no main-thread I/O, release APK handover with a version bump, no
emulator assumptions.
