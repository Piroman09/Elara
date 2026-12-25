# Elara - Midnight Aura dark theme + full-screen lyrics

**Status:** proposed - awaiting approval
**Date:** 2026-12-25
**Target:** native Android app (`com.piroman.elara`), Kotlin + Jetpack Compose
**Branch:** `aura-redesign` (stacked on 1.18.0 / build 25, still unmerged)
**Release after this work:** 1.19.0 / build 26

---

## 1. Decision

Two additions to Elara, chosen by the user ("yaaaaa" to the recommended
approaches):

1. **Midnight Aura** - a second, dark Aura palette. It is a real dark design
   (deep aubergine-ink canvas, warm off-white text, the same coral accent tuned
   for dark surfaces), not an inversion of the light theme. The light palette
   stays pixel-identical.
   - Activation: a new **System / Light / Dark** setting under Player settings,
     default **System**, persisted. Changing it re-themes the app immediately.
2. **Full-screen lyrics mode** - lyrics stop being a small glass square in the
   player and become a proper mode of the full-screen player: large
   left-aligned Apple Music-style lines over the dimmed artwork gradient,
   active line bold and auto-centred, past lines receding, upcoming lines
   readable, top/bottom fades, tap a line to seek, and a "Current line" pill
   when the user scrolls away.

Both are delivered in one 1.19.0 release. The approved 1.18.0 Aura light design
remains the light theme and is not revisited.

---

## 2. Why

- The 2026-12-19 Aura spec explicitly deferred a dark variant ("a dark Aura
  variant is the obvious follow-up once the light system is validated"). The
  user has now asked for it and given design freedom on colour.
- The user asked to make the lyrics view better. Today "lyrics" swaps the
  square album-art card for a small 16 dp-padded glass square (18 sp active /
  15 sp inactive centred lines) sitting in the middle of the player; most of
  the screen around it is unused. It reads as a widget, not a lyrics
  experience.

### What the user picked

| Area | Options shown | Picked |
|---|---|---|
| Dark theme behaviour | **A:** runtime palette + System/Light/Dark setting; B: follow system only | **A** |
| Dark palette | Midnight Aura colours (`#0F0C15` canvas, coral accent) | **Midnight Aura** |
| Lyrics scope | A: polish inside the album-art square; **B:** full-screen lyrics mode | **B** |

---

## 3. Goals

- A dark theme that looks intentionally designed - legible, warm, deep - on
  every screen, dialog, menu, sheet and bar, with no leftover white/light
  surfaces.
- Zero visual change to the light theme.
- A theme setting that is obvious, persists across launches, and offers both
  "follow my phone" and manual control.
- A lyrics experience that feels like a first-class screen: easy to read while
  playing, follows the song, allows browsing ahead without fighting the user,
  and lets the user jump to a line.
- Keep playback, queue, downloads, likes, search, stats, Wrapped and lyrics
  fetching/parsing/caching/data models untouched.
- Keep the codebase clean: palette-backed tokens (existing call sites keep
  compiling), real contrast tests for both palettes, unit tests for mode
  logic, DEX gate green, 262 existing tests green.

---

## 4. Non-goals

- No changes to playback, MediaSession/notification, queue order, downloads,
  backups, statistics, or any data/persistence format other than the new
  `theme_mode` preference key.
- No changes to lyrics sources, `LyricQuery`, `LyricsCache`, `LyricLine`, the
  LRC/Musixmatch parsers, or the timing model. No word-by-word karaoke
  (the data only has per-line timestamps), no translation toggle, no lyric
  sharing, no lyric font-size setting, no lyric search.
- No Material You / dynamic colour. No true-black (AMOLED) mode. No third
  palette.
- No new navigation routes; no restructuring of Player settings beyond one new
  section/card.
- No palette changes to on-artwork areas: the full-screen player gradient and
  chrome, Wrapped, and category tiles keep their fixed artwork/on-art colours.
- No launcher icon, app name, or web-app work. No tablet/foldable layouts.
- No new third-party dependencies.

---

## 5. Part 1 - Midnight Aura dark theme

### 5.1 Token model

Introduce an immutable `AuraPalette` (new file `ui/theme/Palette.kt`) holding
the **theme-dependent** colours plus `isDark: Boolean`:

- `bg`, `scaffoldSurface`, `surface`, `container`, `outline`, `field`, `menu`,
  `playerSurface`
- `textPrimary`, `textSecondary`, `textTertiary`
- `accentText`, `accentSoft`
- `success`, `error`, `download`, `warning`
- `card`, `cardStrong`, `cardBorder`, `cardSubtle`, `shadow`

Two instances:

- `LightAuraPalette` - **exactly today's light values** (same hex, byte for
  byte).
- `DarkAuraPalette` - Midnight Aura values in the table below.

Expose it through `LocalAuraPalette = staticCompositionLocalOf { LightAuraPalette }`.
`AuraSonicTheme` provides the active palette.

**Token access in `Color.kt`:**

- Theme-dependent tokens stay named `AuraBg`, `AuraSurface`, ... but become
  composable read-only getters:

  ```kotlin
  val AuraSurface: Color
      @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.surface
  ```

  Existing call sites (`color = AuraSurface`, default arguments of composable
  functions, `Brush` lists inside composables, etc.) compile unchanged and
  now follow the active palette.
- **Invariant** tokens stay plain `val`s because they are identical in both
  themes and are used in non-composable colour maths / gradients / tests:
  `AuraAccent` (`#FA2D48`), `AuraAccentPressed`, `AuraOnAccent`,
  `AuraOnArtPrimary`, `AuraOnArtSecondary`, `AuraGlassBorder`, `SpotifyBrand`,
  and all seven `AuraAmbient*` colours.
- Every read site must be in a composable. Two known non-composable sites are
  handled explicitly:
  - `Modifier.auraGlass(...)` (`ui/components/AuraGlass.kt`) becomes a
    `@Composable` modifier extension. All ten call sites are already inside
    composables.
  - `ThemeContrastTest` reads palette fields directly instead of tokens.
  - If the builder finds any other non-composable read, fix it at that site;
    do not weaken the token getters.
- `ArtworkColors.kt`, `Brushes.kt`, category gradients and tests that only use
  invariant tokens need no change.

### 5.2 Midnight Aura palette

Theme-dependent tokens:

| Token | Light (unchanged) | Dark (Midnight Aura) |
|---|---|---|
| `AuraBg` | `#FDFBF8` | `#0F0C15` |
| `AuraScaffoldSurface` | `#FDFBF8` | `#0F0C15` |
| `AuraSurface` | `#FFFFFF` | `#1B1624` |
| `AuraContainer` | `#F4F0F6` | `#2A2335` |
| `AuraOutline` | `#E8E2EE` | `#3D344A` |
| `AuraField` | `#F2EEF5` | `#241D2E` |
| `AuraMenu` | `#FFFFFF` | `#1F1928` |
| `AuraPlayerSurface` | `#E6FFFFFF` | `#E61D1728` |
| `AuraTextPrimary` | `#1B1626` | `#F7F2FA` |
| `AuraTextSecondary` | `#6F6A7A` | `#B6ADC6` |
| `AuraTextTertiary` | `#9B95A5` | `#8B829B` |
| `AuraAccentText` | `#C81E38` | `#FF8A9C` |
| `AuraAccentSoft` | `#FFE8EC` | `#3A1B26` |
| `AuraSuccess` | `#15803D` | `#4ADE80` |
| `AuraError` | `#D92D20` | `#FF6B6B` |
| `AuraDownload` | `#059669` | `#34D399` |
| `AuraWarning` | `#B45309` | `#FBBF24` |
| `AuraCard` | `#CCFFFFFF` | `#CC1E1828` |
| `AuraCardStrong` | `#E6FFFFFF` | `#E6221B2E` |
| `AuraCardBorder` | `#1A1B1626` | `#26FFFFFF` |
| `AuraCardSubtle` | `#66FFFFFF` | `#14FFFFFF` |
| `AuraShadow` | `#1F1B1626` | `#66000000` |

Invariant tokens (unchanged, both themes): `AuraAccent #FA2D48`,
`AuraAccentPressed #E11D3F`, `AuraOnAccent #FFFFFF`,
`AuraOnArtPrimary #FFFFFF`, `AuraOnArtSecondary #CCFFFFFF`,
`AuraGlassBorder #66FFFFFF`, `SpotifyBrand #1DB954`, and the ambient palette
(`Coral #FF9A7B`, `Rose #FF5F7E`, `Violet #8B5CF6`, `Lavender #C4B5FD`,
`Sky #7DD3FC`, `Mint #5EEAD4`, `Warm #FFF3E9`).

**Rationale for the dark choices**

- Canvas `#0F0C15` is a near-black aubergine, not pure black: it keeps Aura's
  plum kinship and avoids OLED smear while staying deep.
- Surfaces climb `#0F0C15 -> #1B1624 -> #2A2335` (bg -> card -> container) with
  `#241D2E` fields and `#1F1928` menus; `#3D344A` hairlines read on both
  canvas and cards. Glass (`AuraCard*`, `AuraShadow`) is a translucent lifted
  plum rather than white, so bars, mini player, sheets and transport stay
  "frosted" without going grey.
- Text is warm off-white `#F7F2FA` (not pure white) with lilac-grey
  `#B6ADC6` secondary and `#8B829B` tertiary.
- The coral fill stays `#FA2D48` (fills/solid accents). Small accent text
  switches to the lighter coral `#FF8A9C` so it passes contrast on dark
  surfaces; `AuraAccentSoft` becomes deep wine `#3A1B26`. The existing rule
  "accent fills use `AuraAccent`; small accent text uses `AuraAccentText`"
  continues unchanged.
- Semantic colours are lighter dark-surface variants: emerald `#4ADE80`
  success, `#34D399` download, `#FF6B6B` error, amber `#FBBF24` warning.
  `SpotifyBrand` stays Spotify green.
- On-artwork constants stay white/unchanged so the player, Wrapped and
  category tiles look the same in both themes.

**Contrast (WCAG, computed for this spec):**

| Pair | Light | Dark |
|---|---|---|
| `textPrimary` on `surface` (AAA >= 7) | 17.66 | **16.04** |
| `textSecondary` on `surface` (AA >= 4.5) | 5.23 | **8.24** |
| `accentText` on `surface` (AA >= 4.5) | 5.68 | **7.89** |
| `accentText` on `accentSoft` (AA >= 4.5) | 4.87 | **6.86** |
| `textPrimary` on `container` | pass | **13.69** |
| `textSecondary` on `container` | pass | **7.04** |
| `textTertiary` on `surface` | 2.90 (decorative in light) | **4.86** |
| `error` / `warning` / `success` on `surface` | 4.83 / 5.02 / 5.02 | **6.38 / 10.60 / 10.15** |
| `accent` on `surface` (UI >= 3) | 3.79 | **4.66** |
| `download` on `surface` | 3.77 (existing, unchanged) | **9.20** |

`AuraDownload` in light is pre-existing below 4.5 on white and stays untouched;
it is not added as an AA assertion. `AuraOnAccent` on `AuraAccent` is 3.79 in
both themes (solid-fill label convention inherited from 1.18, unchanged).

### 5.3 Ambient background in dark

`AuraAmbientBackground` reads `LocalAuraPalette.current`:

- Background always `palette.bg`.
- **Light:** exactly today's four blobs and alphas - coral 0.28 top-left,
  violet 0.24 right, mint 0.20 bottom, warm cream 0.40 centre.
- **Dark:** same positions, radius, `intensity` multiplier and API 31+ blur,
  but dim coloured glows on the dark canvas: coral 0.20 top-left, violet 0.22
  right, mint 0.10 bottom, and the warm-cream centre blob is omitted (it would
  read as grey haze on dark).
- Still static: no new animation.

### 5.4 Theme mode and persistence

- New `ThemeMode` enum in `data/model/ThemeMode.kt` (mirrors `SpeedMode`):

  ```kotlin
  enum class ThemeMode(val label: String) {
      SYSTEM("System"), LIGHT("Light"), DARK("Dark");
      companion object { fun fromNameOrDefault(name: String?): ThemeMode } // unknown/null -> SYSTEM
  }

  fun ThemeMode.isDark(systemInDark: Boolean): Boolean
  // SYSTEM -> systemInDark; LIGHT -> false; DARK -> true
  ```

- New `ThemePreferences` singleton in `data/source/ThemePreferences.kt`,
  same shape as `SpeedModePreferences`: SharedPreferences file
  `"elara_settings"`, key `"theme_mode"`, stored as `ThemeMode.name`, default
  `ThemeMode.SYSTEM`, `MutableStateFlow` + `setMode(value)` using `apply()`.
  Tolerant parse via `fromNameOrDefault` so unknown values fall back to
  `SYSTEM`.
- `MainViewModel` exposes
  `val themeMode: StateFlow<ThemeMode> = themePreferences.mode` and
  `fun setThemeMode(mode: ThemeMode)`.
- No playback or other subsystem reads this preference.

### 5.5 Theme wiring, Material scheme and system bars

`AuraSonicTheme` becomes:

```kotlin
@Composable
fun AuraSonicTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)
```

- Picks `DarkAuraPalette` or `LightAuraPalette`, provides it via
  `LocalAuraPalette`, and feeds `MaterialTheme` a `darkColorScheme` or
  `lightColorScheme` built from the same palette (`primary = AuraAccent`,
  `onPrimary = AuraOnAccent`, `background = palette.bg`, `onBackground =
  palette.textPrimary`, `surface = palette.surface`, `onSurface =
  palette.textPrimary`, `surfaceVariant = palette.container`,
  `onSurfaceVariant = palette.textSecondary`, `primaryContainer =
  palette.accentSoft`, `onPrimaryContainer = palette.accentText`,
  `secondary/onSecondary`, `tertiary/onTertiary`, `outline =
  palette.outline`, `error = palette.error`, `onError = AuraOnAccent`,
  `surfaceTint = Color.Transparent`).
- `SideEffect` paints the window bars `palette.bg` and sets icon polarity from
  `darkTheme`: `isAppearanceLightStatusBars = !darkTheme`,
  `isAppearanceLightNavigationBars = !darkTheme`. (This is the existing
  SideEffect pattern; it re-runs whenever the resolved theme changes, so a
  live switch flips both colours and icon polarity.)
- Update the stale "light-only / no dark variant" comments in `Theme.kt`,
  `Color.kt`, and the spec references in code.
- `MainActivity`:
  - Remove the pinned `SystemBarStyle.dark(...)` call and its stale
    "app is dark-only" comment. Use `enableEdgeToEdge()` without forcing a
    style; `AuraSonicTheme` owns icon polarity on every mode change.
  - Inside `setContent`, collect `viewModel.themeMode`, resolve
    `val dark = mode.isDark(isSystemInDarkTheme())`, and call
    `AuraSonicTheme(darkTheme = dark) { MainScaffold() }`.
  - Do not touch crash logger, permissions or lifecycle code.

**System bar matrix**

| Situation | Status/nav bar colour | Icons |
|---|---|---|
| App chrome, light resolved | `LightAuraPalette.bg` `#FDFBF8` | dark icons |
| App chrome, dark resolved | `DarkAuraPalette.bg` `#0F0C15` | light icons |
| Full-screen player (either theme, lyrics or artwork) | `artworkColors.bottom` | light icons, always |
| Player closes | active palette `bg` | active mode polarity |

`PlayerSystemBars` in `FullScreenPlayer.kt` must become palette-aware: read
`LocalAuraPalette.current`, and make its restore effect key on the palette (or
otherwise read the latest palette on dispose) so it restores the active
theme's `bg` and `!isDark` polarity rather than the old light-only values.
While the player is open it keeps painting the artwork colour and light icons
regardless of theme.

Dialogs, dropdowns, menus, sheets, the queue drawer, the mini player and
snackbars need no per-component theme logic: they already draw with Aura
tokens (or MaterialTheme) and will follow `LocalAuraPalette`. During the
implementation sweep, any hardcoded chrome colour literal that should be
theme-dependent is a bug to fix; existing `// on artwork` literals stay.

**Launch window**

- Add `res/values-night/colors.xml` overriding only `aura_bg` to `#0F0C15`.
- Add `res/values-night/themes.xml` defining `Theme.AuraSonic` with a dark
  parent (`android:Theme.Material.NoActionBar`), `windowBackground`,
  `statusBarColor`, `navigationBarColor = @color/aura_bg`, and
  `windowLightStatusBar = false`.
- Light `values/themes.xml` and `values/colors.xml` stay as they are (legacy
  unused colour entries are not touched).
- **Known, accepted limitation:** the starting window is decided by the
  system's night mode resources, before app code runs. If the user forces
  Dark while the phone is in light mode (or forces Light on a dark-mode
  phone), the cold-start splash shows the system-mode variant for a frame or
  two before `AuraSonicTheme` paints the chosen theme. No in-app theme swap
  ever flashes, and default `SYSTEM` mode matches the launch window.

### 5.6 Theme selector UI (Player settings)

In `PlayerSettingsScreen` add a new first section above `PLAYBACK`:

- Section header `APPEARANCE`.
- One `SettingsCard` containing:
  - A row with the existing `IconPill` (use a theme icon from the bundled
    extended icon set, e.g. `Icons.Default.Contrast`; fall back to the
    closest bundled icon if that name is unavailable), title **"Theme"**, and
    a dynamic description:
    - `SYSTEM` -> "Following your phone's setting"
    - `LIGHT` -> "Always light"
    - `DARK` -> "Always dark"
  - A three-segment row **System | Light | Dark**, same visual style and
    dimensions as the existing Speed segmented control: equal-weight
    segments, 10 dp rounded corners, 10 dp vertical padding, 13 sp label;
    selected = `AuraAccent` fill with `AuraOnAccent` SemiBold text; unselected
    = transparent with `AuraTextPrimary`.
- Tapping a segment calls `viewModel.setThemeMode(mode)` immediately; the
  whole app (including this screen) recolours live and the choice persists.
- Prefer extracting the segmented row shared with the Speed selector into one
  private helper in `PlayerSettingsScreen.kt` so the two controls cannot
  drift; the Speed behaviour must not change.
- Everything else on the screen (Playback, Network, footer) is unchanged
  except for automatically following the palette.

---

## 6. Part 2 - Full-screen lyrics mode

### 6.1 Current state

Inside `FullScreenPlayer` (a full-screen overlay over the shell, not a nav
destination), `showLyrics` swaps the 78%-width square artwork card for a glass
square containing `LyricsPane`: 18 sp Bold active / 15 sp white-60% centred
lines, 8 dp vertical padding, auto-scroll to `idx - 2`. Everything else -
top bar, spectrum, title row, seek, transport, bottom icon row - stays where
it is. The rest of the player is untouched by this work except as described
below.

### 6.2 Target layout

Lyrics mode turns the flexible middle of the player (the area currently
holding the top spacer, the square artwork, and the spectrum) into a **lyrics
stage**. Fixed chrome below it stays: title/artist + heart row, seek bar with
durations, optional playback error, transport glass panel, bottom icon row.

```
+------------------------------------------+
|  v        LYRICS                         |  top bar: collapse | eyebrow "LYRICS" +
|           <track title>             ...  |  single-line title | overflow
+------------------------------------------+
|                                          |
|    past line (white 40%, 20 sp)          |  lyrics stage:
|    past line (white 40%, 20 sp)          |  fills all space between top bar
|    CURRENT LINE (white, 26 sp ExtraBold) |  and the title row; left-aligned;
|    upcoming line (white 74%, 20 sp)      |  active line centred; fades at
|    upcoming line (white 74%, 20 sp)      |  top and bottom edges
|                                          |
|             [ Current line ]             |  on-art glass pill, only while
+------------------------------------------+  manually scrolled away
|  Song title                       (heart)|  title/artist + heart (unchanged)
|  Artist                                  |
|  ~~~squiggle seek slider~~~              |  seek + durations (unchanged)
|  1:23                              3:45   |
|  [ shuffle  prev  (play)  next  repeat ] |  transport glass panel (unchanged)
|            [Lyrics chip]   queue         |  bottom icon row; active toggle shows
|                                          |  an on-art glass chip
+------------------------------------------+
```

### 6.3 Stage structure and transition

- Keep the player's outer `Column(padding 24.dp)` and safe-area padding.
- Replace the current `Spacer(weight 1f)` + square Box + spacing + spectrum
  block with a single weighted **stage** (`Modifier.weight(1f).fillMaxWidth()`)
  that sits between the top bar (plus its 4 dp spacer) and the title/artist
  row.
  - **Artwork branch** (lyrics off): reproduces today's layout inside the
    stage - flexible top spacer, 78%-width 1:1 artwork with its 18 dp shadow
    and existing one-time `paneEnter` scale, 14 dp gap, 36 dp live spectrum,
    14 dp bottom gap. Visually identical to 1.18.0.
  - **Lyrics branch** (lyrics on): `LyricsStage` filling the stage.
- Switch branches with a `Crossfade` on `showLyrics`
  (`tween(Motion.Standard, easing = Motion.StandardEasing)`); only the stage
  cross-fades. The one-time pane entrance scale applies to the artwork square
  only, never to lyrics.
- The title/artist/heart row, seek section, playback error, transport panel
  and bottom icon row remain below the stage exactly as today (they reflow
  upward because the stage has a different internal layout, but their own
  code is unchanged except the lyrics toggle in 6.7).

### 6.4 Backdrop and scrim

- The player keeps its artwork gradient (`top -> accent -> bottom`) and the
  existing transparent-to-55%-black vertical scrim.
- In lyrics mode an **additional full-screen uniform black scrim** fades in
  above the existing scrim and below all content: `Color.Black` at alpha
  `0.68f`, animated between `0f` and `0.68f` with
  `animateFloatAsState(tween(Motion.Standard, easing = Motion.StandardEasing))`.
  It dims the whole player in lyrics mode (top bar and controls included), so
  lyrics sit on a dark, calm surface over any cover.
- All lyrics-mode foreground is on-art white with the codebase's standard
  `// on artwork` tags.
- **Worst-case contrast** (pure-white artwork at the top of the gradient,
  where the existing scrim is transparent, after the 0.68 scrim the backdrop
  is `#525252`):

  | Line state | Alpha / weight | Contrast | Target |
  |---|---|---|---|
  | Active | white 100%, 26 sp ExtraBold | **7.81:1** | AAA (>= 7) |
  | Upcoming | white 74%, 20 sp | **5.17:1** | AA (>= 4.5) |
  | Past | white 40%, 20 sp | 2.68:1 | deliberately receded (decorative) |

  These numbers are enforced by a pure unit test tied to the production
  constants (see section 8).

### 6.5 Typography and line states

Every lyric line is an Inter `Text` (default `InterFontFamily`), **left
aligned** (`TextAlign.Start`), allowed to wrap (`softWrap = true`, no
`maxLines` clamp), with horizontal padding 0 (the column's 24 dp outer
padding is the gutter) and **12 dp vertical padding** on each item. Active
lines use generous line height. Item minimum touch height is 48 dp (non-active
lines are ~51 dp with 20 sp / 27 sp line-height + 24 dp padding).

| State | Condition | Size / line height | Weight | Colour |
|---|---|---|---|---|
| **Active** | `index == activeIndex` | 26 sp / 32 sp, letterSpacing -0.3 sp | ExtraBold | `Color.White` |
| **Upcoming** | `index > activeIndex`, or `activeIndex < 0` (intro before first line) | 20 sp / 27 sp | SemiBold | `Color.White.copy(alpha = 0.74f)` |
| **Past** | `index < activeIndex` | 20 sp / 27 sp | Medium | `Color.White.copy(alpha = 0.40f)` |

- Active state is signalled by size and weight as well as opacity, so it does
  not depend on colour alone.
- No per-frame animation on lines: like today's pane, the change is a plain
  state swap (size/weight/colour), not scale/colour animation per row.
- Active line lookup stays the existing `activeLineState`
  (`derivedStateOf` over `lyrics` + `positionState`); no timing changes.

### 6.6 Scrolling and edge fades

- `LazyColumn` using the existing `LazyKeys.withOccurrence(lyrics) { it.id }`
  keys and one content type. Reason for the keying (duplicate timestamps in
  bilingual LRC) is unchanged.
- **Centring:** the active line's vertical centre sits at the stage's vertical
  centre. Top and bottom content padding allow the first and last lines to
  reach the centre (roughly 40% of the stage height, or an equivalent
  measured/estimated inset).
- **Edge fades:** real alpha fades at the top and bottom of the stage (~56 dp
  each) that dissolve text into the actual backdrop - no solid-colour bands.
  Use an offscreen alpha mask (`CompositingStrategy.Offscreen` +
  `BlendMode.DstIn` vertical gradient `0 -> 1 -> 0` over the list) so the fade
  reveals whatever gradient/scrim is behind. Applies to the lyrics list only
  (not the pill).
- **Auto-follow state:** `followActive` starts `true` on entering lyrics mode,
  on track change, and after tapping the "Current line" pill or tapping a
  lyric line.
  - When `followActive` and `activeIndex` changes, animate the list
    (`Motion.Expressive` = 240 ms, `Motion.StandardEasing`, or an equivalent
    short scroll) so the new active line is centred, accounting for the active
    line's larger height. Centre using `LazyListState` layout metrics for
    nearby lines; far jumps (tap-to-seek, queue jump) land on the active line
    and centre from its measured/estimated height.
  - **Opening lyrics / new track / new lyrics list:** jump without animation
    (`scrollToItem`) to the active line once available so there is no visible
    scroll from the top; if `activeIndex < 0` (intro before the first
    timestamp), rest at the top of the padded list so the first lines are
    visible and nothing is highlighted. The first line becoming active then
    follows normally.
  - **Reduced motion:** when `rememberReducedMotion()` is true, replace
    auto-follow animations with instant `scrollToItem` jumps. Drag/follow/pill
    behaviour is unchanged.
  - **Track change while lyrics are open:** reset scroll to the top of the new
    list, set `followActive = true`, and follow the new track's active line
    when lyrics arrive. `showLyrics` itself stays on across track changes (as
    today).
- **Manual browse (do not fight the user):**
  - A user drag on the lyrics list (drag interaction, not programmatic
    scrolling) sets `followActive = false`. Active-line changes then do not
    scroll the list.
  - While `!followActive`, lyrics are loaded, the list is non-empty and
    `activeIndex >= 0`, show an **on-art glass pill** at the bottom-centre of
    the stage (8-12 dp above the stage bottom), fading in/out with
    `Motion.Quick`/`Motion.Standard`: `auraGlass(RoundedCornerShape(50),
    onArt = true)` visual pill (height ~36 dp, 14 dp horizontal padding, 6 dp
    gap), `Icons.Default.MyLocation` (or closest bundled "locate" icon) 16 dp
    white, label **"Current line"** 12 sp SemiBold white. Keep a 48 dp minimum
    touch target (transparent outer padding if needed).
  - Tapping the pill sets `followActive = true` and animates the active line
    back to centre.
  - The pill never appears while loading, on an empty lyrics list, or when
    `activeIndex < 0`.
- **Tap a line to seek:** every lyric item is clickable
  (`onClickLabel = "Jump to this line"`), no ripple rectangle across the full
  row is required (a subtle/absent indication is fine):
  - Target = `(line.time * 1000f).toLong()`, clamped to `0..durationMs` when
    `durationMs > 0` (so synthetic/out-of-range timestamps cannot seek past
    the end), then `viewModel.seekTo(target)`.
  - Plain (unsynced) lyrics already carry evenly spaced synthetic timestamps
    that drive the active-line highlight; seeking to `line.time` therefore
    matches the app's existing timing model. No model/parser changes.
  - Tapping also sets `followActive = true`; the resulting active-line change
    or an explicit centre call brings the tapped line to the centre.
  - Tapping a line while paused starts/continues playback exactly as
    `PlaybackManager.seekTo` does today; no new play/pause behaviour is added.

### 6.7 Top bar, toggle button, loading and empty states

- **Top bar in lyrics mode:** left collapse and right overflow are unchanged;
  the centre block shows eyebrow **"LYRICS"** plus the **track title**
  (white, 14 sp SemiBold, single line, ellipsis, centred). Artwork mode keeps
  today's **"FROM ALBUM" + album name** (or empty centre when no album).
- **Lyrics toggle (bottom icon row):**
  - Off: current plain white `Icons.Default.Lyrics` 20 dp icon, content
    description **"Show lyrics"**.
  - On: a 36 dp round on-art glass chip (white 16% fill, 1 dp
    `AuraGlassBorder` hairline, no shadow) holding the white 20 dp icon,
    keeping the 48 dp `IconButton` touch target; content description **"Hide
    lyrics"**.
  - No `AuraAccent` tint on the toggle: the accent coral can disappear into
    artwork gradients; white + chip works on every cover.
- **Loading:** existing centred white `CircularProgressIndicator(strokeWidth =
  3.dp)` in the stage.
- **Empty:** existing copy **"No lyrics found for this track."**, centred,
  15 sp, `Color.White.copy(alpha = 0.80f)` (raised from 0.60 so it clears AA
  on the 0.68 scrim), `TextAlign.Center`. No glass card around states.

### 6.8 Back handling and layers

Replace the two mutually-exclusive `BackHandler`s with one explicit dispatch
(or an equivalent order that behaves identically):

1. if the queue drawer is open -> close the queue (stay in lyrics/player);
2. else if lyrics mode is on -> exit lyrics mode (stay in player, artwork
   stage returns);
3. else -> collapse the player (`onDismiss`).

- The top-bar collapse chevron still collapses the whole player immediately,
  from either mode.
- The queue drawer still renders inside the player overlay, above lyrics mode;
  opening the queue from lyrics mode and closing it returns to lyrics mode.
- Add-to-playlist dialog, overflow menu and settings action are unchanged;
  `onSettings` still collapses the player and navigates to Player settings.
- Lyrics mode toggle (`showLyrics`) remains local `remember` state in
  `FullScreenPlayer`; no ViewModel changes for lyrics besides existing state.

### 6.9 Accessibility

- Touch targets: each lyric line >= 48 dp high; pill >= 48 dp touch height;
  lyrics toggle keeps the 48 dp `IconButton` target.
- Content descriptions: "Show lyrics" / "Hide lyrics"; "Collapse"; pill text
  "Current line" is its own label; lyric lines expose their text plus
  `onClickLabel = "Jump to this line"`.
- Contrast: active 7.81:1, upcoming 5.17:1 worst-case (6.5); fade zones and
  past lines are intentionally de-emphasised decoration.
- Font scale: everything uses `sp` and wraps; long lines and large font
  scales grow item heights and the list still scrolls/centres.
- Active line is not colour-only (size + weight). Reduced-motion respected
  for auto-scroll fades/animations as above.

---

## 7. Files expected to change (indicative, not exhaustive)

Theme:
- `ui/theme/Palette.kt` (new: `AuraPalette`, light/dark instances,
  `LocalAuraPalette`)
- `ui/theme/Color.kt` (invariant vals stay; dependent tokens become composable
  getters; comments updated)
- `ui/theme/Theme.kt` (`AuraSonicTheme(darkTheme)`, palette provider,
  M3 light/dark schemes, bars SideEffect)
- `ui/components/AuraGlass.kt` (composable modifier)
- `ui/components/AuraAmbientBackground.kt` (dark blob set)
- `data/model/ThemeMode.kt` (new) and `data/source/ThemePreferences.kt` (new)
- `ui/MainViewModel.kt` (theme state + setter)
- `MainActivity.kt` (collect mode, resolve, `enableEdgeToEdge()` cleanup)
- `ui/screens/PlayerSettingsScreen.kt` (APPEARANCE section + segmented control)
- `ui/components/FullScreenPlayer.kt` (`PlayerSystemBars` palette-aware)
- `res/values-night/colors.xml`, `res/values-night/themes.xml` (new)

Lyrics:
- `ui/components/FullScreenPlayer.kt` (stage restructure, `LyricsStage`,
  scrim, top bar title, toggle chip, back dispatch)
- Small internal `LyricsStyle` (or equivalent) constants usable by unit tests
  (e.g. `ui/components/LyricsStyle.kt`, or in `FullScreenPlayer.kt` if the
  test can see them)

Housekeeping:
- `app/build.gradle`: `versionCode 26`, `versionName "1.19.0"`, 1.19.0
  changelog block inserted above 1.18.0 in the existing style.
- Tests: `ThemeContrastTest.kt` (updated), new `ThemeModeTest.kt`, new lyric
  contrast test (name/location builder's choice, e.g.
  `LyricsContrastTest.kt`).

No other screens should need edits: they draw through tokens. `QueueDrawer`,
dialogs, `MainScaffold`, `FloatingPlayer`, `HomeScreen`, etc. are expected to
follow the palette automatically and are verified by audit and on device.

---

## 8. Testing and verification

### 8.1 Unit tests

- **`ThemeContrastTest`** - compute contrast over both palettes:
  - Existing three checks run for `LightAuraPalette` and `DarkAuraPalette`:
    primary text on surface >= 7.0; accent text on surface >= 4.5; secondary
    text on surface >= 4.5.
  - Add for both palettes: accent text on accentSoft >= 4.5; error, warning
    and success on surface >= 4.5; accent fill (UI) on surface >= 3.0.
  - Do not add assertions that fail on the unchanged light defaults
    (`AuraDownload` AA, `AuraTextTertiary` AA, `AuraOnAccent` on accent AA).
- **`ThemeModeTest`** (new): default/unknown-name fallback to `SYSTEM`;
  round-trip of every `name`; `isDark(systemInDark)` truth table for
  SYSTEM/LIGHT/DARK; labels "System"/"Light"/"Dark".
- **Lyrics contrast test** (new): using the production lyric alpha/scrim
  constants, worst-case white artwork under the lyrics scrim must give active
  contrast >= 7.0 and upcoming contrast >= 4.5 (expected ~7.8 and ~5.2).
- All 262 existing tests remain green; no existing test is deleted or
  weakened. (New total = 262 + new tests.)

### 8.2 Build and release gates

- `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug`
  succeeds.
- Release DEX gate (`verifyReleaseDex`) passes with every reflection-critical
  symbol intact.
- Vars: `versionCode 26`, `versionName "1.19.0"`, changelog block present.
- APKs rebuilt at the existing output paths
  (`app/build/outputs/apk/release/Elara.apk`,
  `app/build/outputs/apk/debug/Elara-debug.apk`).
- No new permissions, dependencies, routes, or data format changes.

### 8.3 Device checklist (no emulator in this environment - user verifies)

1. **Theme setting basics:** Player settings shows APPEARANCE -> Theme above
   PLAYBACK. Default is System. Tapping System/Light/Dark recolours the screen
   immediately; the choice survives killing and relaunching the app.
2. **System follow:** with Theme = System, toggling the phone's dark mode while
   the app is open switches theme live; with Light or Dark chosen, the phone's
   system mode is ignored.
3. **Light parity:** all light screens are visually unchanged from 1.18.0
   (Home, Search, Library, detail, Downloads, stats, Wrapped, settings,
   dialogs, queue, mini player).
4. **Dark audit:** every screen and overlay in Dark has no white/light
   leftovers: Home (subtle coral/violet/mint glows, no cream haze), Search
   field/chips, Library rows, detail headers, Downloads gauge, stats cards,
   Player settings switches/sliders/segmented controls, dialogs, dropdowns,
   context menus, queue drawer, mini player, add-to-playlist.
5. **System bars:** light mode -> dark icons on `#FDFBF8`; dark mode -> light
   icons on `#0F0C15`; full-screen player (either theme, artwork or lyrics) ->
   light icons on the artwork colour; collapsing the player restores the
   active theme's bars.
6. **Cold start:** phone in dark mode -> no white launch flash (dark starting
   window); forced Dark on a light phone may show a brief light starting
   window (accepted, see 5.5).
7. **Lyrics layout and following:** open a song with timed lyrics and tap the
   lyrics icon. Lyrics fill the stage below the "LYRICS / title" top bar; the
   active line is large/bold and centred; past lines recede; upcoming lines
   stay readable; top/bottom edges fade into the gradient. Lines advance and
   scroll smoothly to centre. Long wrapped lines wrap rather than truncate.
8. **Lyrics interaction:** dragging the list pauses follow and shows the
   "Current line" pill; tapping the pill smoothly returns to the active line
   and resumes follow. Tapping another line seeks the song to that line and
   resumes follow. Queue icon opens the queue over lyrics; Back closes queue
   first, then exits lyrics, then collapses the player. Track change while
   lyrics are open loads the new lyrics and follows the new active line.
   Loading spinner and "No lyrics found for this track." show correctly; test
   a bright cover for contrast; test small screen, large font scale, and
   reduced-motion (animations off -> instant jumps). The bottom lyrics toggle
   shows a glass chip while lyrics are on and its description toggles
   Show/Hide lyrics.

---

## 9. Definition of Done

- Midnight Aura dark theme implemented as specified; all token rows match the
  table (light identical, dark as listed), on-artwork areas unchanged.
- ThemeMode/ThemePreferences wired: default System, persistent, live switch,
  tolerant parse; APPEARANCE -> Theme selector present and usable.
- System bars and launch resources behave per the matrix; PlayerSystemBars
  palette-aware.
- Full-screen lyrics mode implemented per section 6: layout, scrim, type
  states, fades, centring/auto-follow, manual-browse pill, tap-to-seek, top
  bar, toggle chip, states, back order, reduced motion.
- Tests: updated/added unit tests pass; 262 existing tests still pass; build
  gates pass; version 1.19.0 / build 26 + changelog.
- No edits to playback, queue, downloads, notification, lyric data/parsers/
  caches, or other features beyond the theme preference.
- Device checklist handed to the user; release and debug APKs rebuilt; final
  handover lists rulings, test count, release gate result and APK path.

---

## 10. Recorded decisions and assumptions

- **Activation:** System/Light/Dark selector in Player settings, default
  System. Not a quick toggle elsewhere; not system-only.
- **Light theme:** unchanged, pixel-for-pixel; no "design refresh" to the
  existing shape language.
- **Dark palette:** values in 5.2. `AuraAccent` stays coral in both; small
  accent text switches to `AuraAccentText` per theme. Dark `AuraDownload`
  passes AA, light `AuraDownload` keeps its existing value.
- **Launch splash:** system-night resources only; forced-theme cold-start
  flash accepted.
- **Lyrics scope:** full-screen stage, not in-card polish; line-timed only
  (no word karaoke); tap-to-seek uses the existing `LyricLine.time` and
  clamps to duration; plain-lyrics synthetic timestamps behave consistently
  with the existing highlight.
- **Lyrics constants:** 0.68 uniform scrim, 26 sp ExtraBold active, 20 sp
  SemiBold upcoming at 74%, 20 sp Medium past at 40%, 12 dp item vertical
  padding, 56 dp edge fades, 240 ms auto-scroll, "Current line" pill with
  `MyLocation`.
- **Manual browse:** pausing follow on drag and the pill are part of the
  approved full-screen option; no auto-resume on the next line while paused.
- **Back order:** queue -> lyrics -> player; collapse chevron still collapses
  the player immediately.
- **Release:** 1.19.0 / versionCode 26 on `aura-redesign`, still awaiting the
  user's earlier merge/PR/keep decision after this work is done.
