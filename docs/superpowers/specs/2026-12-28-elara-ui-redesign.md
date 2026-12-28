# Elara UI Redesign — Design Specification

- **Date:** 2026-12-28
- **Branch:** `feat/elara-ui-redesign` (base `main` @ `7d57f83`, release 1.21.0)
- **Status:** Proposed — awaiting owner approval before any product code is written
- **Visual authority:** the 12 PNG mockups in `D:\opencode\ui for elara\` (six screens × light/dark). Where this document and a mockup disagree, the mockup wins.
- **Supersedes:** `docs/superpowers/specs/2026-12-19-aura-apple-music-redesign.md` (the Aura visual system) once implemented.

---

## 1. Goal

Replace Elara's Aura UI with the new light/dark visual language shown in the mockups, in place on the existing app (approach 1). Every mockup screen and every existing screen/feature is included **except Stations**, which is omitted completely (no tab, no icon, no route). The result must read as the same product as the mockups: same palette, typography, geometry, spacing, chrome, and navigation, but populated with **real Elara data** and wired to **existing Elara behaviour**.

The mockups' names ("Marlo Finch", "Paper Lanterns", "Low Tide Radio", "New This Week") are illustrative. They are never hardcoded as content.

### Hard guardrails

1. **UI-only.** All product edits live under `app/src/main/kotlin/com/piroman/elara/ui/` plus UI-only resources (vector drawables if any, strings if needed) and `app/src/main/kotlin/com/piroman/elara/MainActivity.kt` only for the theme call rename (`AuraSonicTheme` → `ElaraTheme`, existing system-bar wiring stays). **No changes** to `data/`, `playback/`, `network/`, `download/`, `update/`, signing, or manifest permissions. `MainViewModel.kt` is **not modified**; new lists are derived read-only in the UI layer from existing `StateFlow`s. All playback, likes, downloads, playlists, queue edits, backup/restore, source switching, and updates keep using existing `MainViewModel` / manager calls unchanged.
2. **No Stations.** No Stations tab, icon, route, or stub. Four bottom tabs only: **Home, Explore, Library, Search** (mockup order minus Stations).
3. **No backend/data changes.** Version bump/changelog happen only at release time, separately.
4. **No demo data.** Missing metadata is omitted or represented honestly (see §7); never fabricated release dates, playlists, artists, or songs.
5. **Stage explicit paths only.** Never stage `.workbuddy-ai/` or `.superpowers/`.

---

## 2. Mockup measurement baseline

All 12 mockups are 780×1688 px = **390×844 dp @2x**. Coordinates in this document are dp measured from the export (glyph bounding boxes exclude anti-aliasing unless noted; allow ±1–2 dp).

- The mockups draw no status-bar icons. Their top y-coordinates include the iPhone safe area (~47 dp): e.g. the Home title glyph starts at y≈51 dp, Back glyph at y≈54.5 dp, Library `Edit` at y≈44.5 dp, and the Now Playing handle at y≈44 dp.
- **Android mapping:** screens draw edge-to-edge behind transparent system bars. Content anchors below `statusBarsPadding()`; the intra-content offsets below are kept, so absolute y differs only by the device's status-bar height. The blank ~25 dp below the tab labels is treated as the navigation-bar inset: the tab row itself is 52 dp tall and the outer bar adds `navigationBarsPadding()`.
- On screens with a large title (Home, Explore, Search, Library), top padding below the status bar is ~0–4 dp; compact detail headers (Back row) use ~0–4 dp too. Where exact gaps are listed, use them.
- Scroll content runs edge-to-edge under the opaque fixed bottom chrome and is clipped by it; at scroll end it receives bottom padding equal to chrome height + 16 dp so the last item is reachable.

---

## 3. Design tokens

Replace the Aura token set (`ui/theme/Color.kt`, `Palette.kt`, `Theme.kt`, `Brushes.kt`, `Type.kt`, `Motion.kt`, plus usages) with a new theme-aware token object. Because accent differs between themes, tokens are provided through a `CompositionLocal` (`LocalElaraPalette`) and `ElaraTheme`; Material 3 `colorScheme` is mapped from the same palette. Keep the Inter font files already in `res/font`.

### 3.1 Colour palette (measured exact values)

| Role | Token | Light | Dark |
|---|---|---|---|
| Page background | `bg` | `#FFFFFF` | `#000000` |
| Fixed chrome (tab bar, mini player), sheet/list base | `chrome` | `#F7F7F9` | `#161618` |
| Raised modal surface (dialogs, sheets, picker cards) | `surface` | `#FFFFFF` | `#1C1C1F` |
| Pill / field / secondary fill | `pillFill` | `#EFEFF2` | `#222226` |
| Primary text / icons | `textPrimary` | `#0B0B0F` | `#F5F5F7` |
| Secondary text | `textSecondary` | `#6B6B73` | `#9D9DA6` |
| Chevron / tertiary icon | `chevron` | `#9A9AA2` | `#9A9AA2` |
| Accent (links, pills text, active tab, icons, primary buttons) | `accent` | `#5B3DF5` | `#9B87FF` |
| On accent (play glyph, filled button text) | `onAccent` | `#FFFFFF` | `#FFFFFF` |
| Accent soft fill (pressed/selected surfaces) | `accentSoft` | `#ECE7FE` | `#2B2545` |
| Divider / hairline | `divider` | `#E4E4E8` | `#2C2C30` |
| Error (dialogs, playback errors) | `error` | `#D92D20` | `#FF6B6B` |
| Success | `success` | `#15803D` | `#4ADE80` |
| Warning | `warning` | `#B45309` | `#FBBF24` |
| Download/progress indicator | `progress` | `accent` | `accent` |
| Card shadow | `shadow` | `#000000` @ 10% | `#000000` @ 55% |
| Scrim behind modal sheets/dialogs | `scrim` | `#000000` @ 32% | `#000000` @ 48% |
| Disabled content | `textDisabled` | `textPrimary` @ 38% | `textPrimary` @ 38% |

Measured exact facts: nav inactive is `#6B6B73`/`#9D9DA6`; active and pill text are `#5B3DF5`/`#9B87FF`; pill fills are `#EFEFF2`/`#222226`; mini-player title, mini-player play/next icons, row titles and menu labels are `textPrimary` (not accent); dividers are 1 dp `divider`; Library and mini-player hairlines are `divider`.

Material 3 mapping: `primary=accent`, `onPrimary=onAccent`, `background=bg`, `surface=surface`, `onSurface=textPrimary`, `surfaceVariant=pillFill`, `onSurfaceVariant=textSecondary`, `outline=divider`, `outlineVariant=divider`, `error=error`, `surfaceTint=Transparent`.

### 3.2 Player / Up Next backdrop

Both Now Playing and Up Next have a full-bleed artwork-derived gradient instead of the old flat artwork palette. They share the artwork's hue family, but **Up Next is a separate gradient variant, not Now Playing plus a darkening overlay**: it darkens the top stop while lifting/flattening the middle and lower stops (see measured triples — e.g. light Now Playing mid `#6C494B` vs Up Next mid `#724A4F`; dark bottom `#0D070B` vs `#140910`), so the queue reads calmer and less contrasty.

Measured reference gradients (centre column; horizontal drift of ±4 RGB left→right):

| Backdrop | 0% (top) | 50% | 100% (bottom) |
|---|---|---|---|
| Now Playing light | `#C4A395` | `#6C494B` | `#502C3B` |
| Now Playing dark | `#472636` | `#1D0F18` | `#0D070B` |
| Up Next light | `#987A74` | `#724A4F` | `#452433` |
| Up Next dark | `#3E1F2F` | `#27121F` | `#140910` |

Corners confirm a slight diagonal falloff (Now Playing light TL `#C9A89A` → TR `#C09E92`, BL `#55313F` → BR `#4B2838`). Implementation: vertical 3-stop gradient plus a very subtle horizontal overlay (`transparent → black @ 4%`) or a diagonal linear gradient; no banding (use `Brush.verticalGradient` across full height, then a 4% horizontal shade).

**Artwork-derived recipe (UI-only, new helper in `ui/theme/PlayerBackdrop.kt`):**

- Keep the existing `Palette` / `rememberArtworkColors` extraction and `darkenForPlayer` style logic as the source of real colours; do not touch data or network.
- From extracted `(top/vibrant, accent/dominant, bottom)` produce:
  - **Light:** `topLight = blend(desaturate(vibrant/dominant, 0.35), #FFF3EA, 0.55)` constrained to luminance ≈ 0.58–0.68; `midLight = blend(darken(dominant, 0.30), topLight, 0.15)`; `bottomLight = darken(dominant, 0.55)` with a warm red/plum floor so it never turns grey.
  - **Dark:** `topDark = darken(vibrant/dominant, 0.45)` with luminance ≈ 0.14–0.22; `midDark = darken(topDark, 0.55)`; `bottomDark = darken(topDark, 0.82)`.
  - **Fallback** (no artwork / palette extraction failure): use the exact reference triples above.
- **Up Next recipe (independent):** from the Now Playing stops compute `topUN = darken(topNP, 0.22)`; `midUN = blend(topNP, midNP, 0.55)` (flatter, slightly lifted middle); `bottomUN = if (dark) lighten(bottomNP, 0.06) else blend(bottomNP, midNP, 0.25)`; clamp luminance as above. No full-screen black overlay (a small 6% stage scrim is allowed only if text contrast needs it). Fallback uses the exact Up Next triples above.
- White-on-backdrop contrast check: white text must stay ≥ 4.5:1 against the top stop; clamp the top stops (darken) until it does. Text on backdrops: primary `#FFFFFF` @ 100%; secondary `#FFFFFF` @ 82–85%; handle `#FFFFFF` @ 70%; queue drag handle `#FFFFFF` @ 80%; progress track `#FFFFFF` @ 24%.
- While download/player bars change, only the leaf time-based composables recompose (preserve the existing `StateFlow` passing pattern).

### 3.3 Typography (Inter, sizes calibrated to mockup text widths)

Token names are new type-scale names. Sizes were fitted against mockup glyph widths with the bundled Inter files (slightly tighter than iOS SF), so the rendered widths match the export.

| Token | Spec | Usage / evidence |
|---|---|---|
| `display` | 33 sp / Bold (700) / line 40 sp / tracking −0.4 sp | Top-level titles: Listen Now (target width 176 dp), Library (116.5 dp), Explore, Search |
| `heroName` | 34 sp / Bold / line 40 sp / −0.4 sp | Artist hero name (target 193 dp) |
| `detailTitle` | 28 sp / Bold / line 34 sp / −0.3 sp | Song list titles ("New This Week" target 211 dp) |
| `sectionTitle` | 20 sp / Bold / line 26 sp / −0.2 sp | Top Picks, Recently Played, Recently Added, Top Songs, Playing Next, Settings group titles |
| `menuLabel` | 19 sp / Regular (400) / line 26 sp / −0.1 sp | Library rows (Playlists, Artists, Albums, Songs), Settings hub rows ("Playlists" target 73.5 dp) |
| `action` | 15 sp / SemiBold (600) / line 20 sp | Back, Edit, See all, + Add, Clear, Retry, pill labels, dialog actions |
| `rowTitle` | 15 sp / Medium (500) / line 20 sp / −0.1 sp | Song rows, queue rows, search result titles ("Blue Hour" target 72 dp) |
| `rowSubtitle` | 13 sp / Regular (400) / line 18 sp | Artist/source line in song/queue rows, Library tile subtitles |
| `body` | 15 sp / Regular / line 22 sp | Dialog body, helper text, search input/placeholder |
| `miniTitle` | 16 sp / SemiBold (600) / line 20 sp | Mini-player title ("Low Tide Radio" target 114 dp) |
| `overline` | 14 sp / Regular / line 18 sp | Top Picks overline ("More from …" target 148 dp) |
| `cardTitle` | 14 sp / SemiBold / line 18 sp | Top pick footer title ("Low Tide Radio" target 102 dp) |
| `cardMeta` | 13 sp / Regular / line 17 sp | Top pick footer metadata |
| `tileTitle` | 14 sp / Medium / line 18 sp | Recently Played / Recently Added grid and shelf tile titles |
| `albumOverline` | 11 sp / SemiBold / line 14 sp / tracking 0.6 sp, uppercase | Album card overline (mockup date line) |
| `albumTitle` | 18 sp / Bold / line 24 sp / −0.2 sp | Album card title |
| `pillSmall` | 13 sp / SemiBold / line 16 sp | Album card "+ Add" pill |
| `navLabel` | 10.5 sp / Medium / line 14 sp | Tab labels (Home 30.5 dp, Explore 38.5 dp, Library 36.5 dp, Search 36 dp) |
| `playerTitle` | 23 sp / Bold / line 29 sp / −0.3 sp | Now Playing title ("Paper Lanterns" target 171.5 dp) |
| `playerArtist` | 19 sp / Regular / line 25 sp | Now Playing artist (target 107 dp) |
| `playerTime` | 13 sp / Regular / line 18 sp, tabular numerals | Elapsed / remaining times |
| `playerUtility` | 15 sp / SemiBold / line 20 sp | Lyrics, Speaker, Up Next |
| `queueHeaderTitle` | 18 sp / Bold / line 24 sp | Up Next header title (target 129 dp) |
| `queueHeaderArtist` | 15 sp / Regular / line 20 sp | Up Next header artist (target 86 dp) |
| `progressLabel` | 11 sp / SemiBold / line 14 sp, tabular | Download percent, counts |
| `sheetTitle` | 20 sp / Bold / line 26 sp | Bottom-sheet titles, dialog titles |
| `lyricActive` | 22 sp / Bold / line 32 sp | Active lyric line |
| `lyricInactive` | 20 sp / SemiBold / line 30 sp | Inactive lyric lines |

Content colours by role: titles/tabs = `textPrimary`; secondary/subtitles/overlines = `textSecondary`; actions/active accent = `accent`; list labels use `menuLabel` in `textPrimary`; player text = white variants.

### 3.4 Shapes, elevation, icons

- Artwork radii: Song/queue/search rows **8 dp**; mini player **8 dp**; Now Playing **12 dp**; Up Next header **12 dp**, queue/suggested rows **10 dp**; Top Picks card **12 dp**; Recently Played/Added tiles, shelves, Library 104 dp album **10 dp**; menu/row tiles **8 dp**.
- Pills: fully rounded (height/2). Search field radius **12 dp**. Top pick card radius 12 dp, coloured footer shares the bottom radius. Modal sheets/dialogs radius **20 dp** (bottom sheets 24 dp top only). No glass, no gradients as decoration except artwork/backdrop/progress.
- Shadow (light only; hidden in dark): artwork tiles subtle `y=6 dp, blur 18 dp, black 10%`; Top Picks card and 104 dp album tile similar; Now Playing artwork larger `y=12 dp, blur 28 dp, black 30%` on backdrop.
- Icons are custom vector paths (filled, rounded) matched to the mockup:
  - Tab Home: filled house with door notch, 18.5 dp glyph in 22 dp box.
  - Tab Explore: 2×2 rounded squares, 18.5 dp.
  - Tab Library: two stacked bars + rounded rectangle "library" glyph, ~20.5 dp.
  - Tab Search: magnifier outline stroke ~2.2 dp, ~19.5 dp.
  - Song/Playlist trailing "+" (20 dp glyph), toolbar "+ Add" plus (14 dp), Back chevron (18 dp, stroke 2.4 dp), chevron-forward (16 dp glyph, tint `chevron`), artist play triangle (18 dp, white), mini/now-playing play triangle & pause bars, double-triangle rewind/forward for prev/next (36×24 dp on player, 23×16 dp mini), 3-line queue drag handle (16×12 dp), Library menu icons (24 dp outline, accent: Playlists = music-list/playlist glyph, Artists = person/group outline, Albums = square album stack, Songs = music note; distinct and rounded), Settings hub icons (24 dp outline accent).
  - Material core icons may be used for unseen dialogs/sheets where no mockup glyph exists, tinted with tokens. All icons get content descriptions where actionable.

### 3.5 Motion

Subtle and fast; respect the system animator scale / reduced-motion helper already in theme. Durations: state crossfade 120 ms; mini-player expand / Now Playing open 260 ms slide-up + fade with scrim none; Now Playing collapse 220 ms; Up Next / sheets slide-up 240 ms; tab content switch instant crossfade 120 ms (no horizontal slide); list press ripple/indication accent 10% bounded to row; card/tile press scale 0.98 optional; lyric active-line crossfade 180 ms. No bouncing, no parallax, no ambient animation.

### 3.6 System bars

- Shell screens: status bar transparent over page bg, icons dark in light theme / light in dark theme; navigation bar coloured like the bottom chrome (`chrome`), icons matching theme polarity (transparent bar still gets `navigationBarsPadding()`).
- Now Playing / Up Next: status bar transparent, **white** icons in both themes; add a 10% black top scrim over the first status-bar height + 16 dp in light theme only so white icons remain legible on the light dusty-rose top. Restore normal bars on collapse (existing `PlayerSystemBars` concept, new colours).

---

## 4. App shell

### 4.1 Tabs and routes

Bottom tabs, left to right: **Home**, **Explore**, **Library**, **Search**. Labels are always visible. No Stations slot.

Active tab ownership: shell tabs keep a selected-tab state (`rememberSaveable`). Opening a detail screen sets/keeps the active owner tab explicitly (Home / Explore / Library / Search); the tab bar stays visible with that tab highlighted. Detail screens reached from a tab inherit that tab. Switching tabs clears that tab's back stack to its root (standard reselect behaviour: tapping the active tab pops to root; tapping another switches; system back pops detail screens before leaving a root tab, Home root exits).

Routes (Navigation Compose, as today, extended):

| Route | Screen | Owner tab | Shows mini player + tab bar |
|---|---|---|---|
| `home` | Listen Now | Home | yes |
| `explore` | Explore | Explore | yes |
| `library` | Library | Library | yes |
| `search` | Search | Search | yes |
| `browse_playlist` (tile held in existing state) | Song list | caller tab (Home/Explore) | yes |
| `playlist/{id}` | Playlist detail | Library | yes |
| `liked` | Liked Songs (Song-list layout) | Library / caller | yes |
| `downloads` | Downloads | Library / caller | yes |
| `track_list/{key}` | Generic track list (Recently Played, artist Top Songs, album, library Songs) | caller tab | yes |
| `artist/{name}` (URL-encoded) | Artist | caller tab | yes |
| `library/playlists`, `library/artists`, `library/albums`, `library/songs` | Library sub-lists | Library | yes |
| `settings` | Settings hub ("You" / "Edit" destination) | caller tab | yes |
| `player_settings` | Player settings | caller tab | yes |
| `stats`, `wrapped` | Listening stats, Wrapped | caller tab | yes |

Now Playing (`isPlayerExpanded`) and Up Next (`isQueueOpen`) remain full-screen overlays over the shell (no tab bar, no mini player), as today. Dialogs/sheets overlay their parent.

### 4.2 Bottom navigation bar (exact)

- Background `chrome`; full width; **52 dp content height + `navigationBarsPadding()`**; hairline 1 dp `divider` on top only when the mini player is absent (with the mini player, the separator line between mini player and nav provides the edge).
- Four equal-width slots. Each slot is a custom clickable Column (no Material pill indicator, no ripple on the whole bar; subtle accent-tinted indication is fine):
  - top padding 10 dp, icon box 22 dp (glyph 18.5–20.5 dp), gap 5 dp, label `navLabel` (10.5 sp Medium), bottom padding ~4 dp. (Mockup: icon top 13 dp below nav top, icon rows 781–800 dp, label 808.5–819 dp, ~25 dp blank beneath = system inset.)
- Active: icon and label both `accent` (filled icons). Inactive: both `textSecondary` (icons remain filled silhouettes, not outlined).
- Selected semantics: `role = Tab`, `selected` state, content descriptions = label. Hit area = full slot.

### 4.3 Mini player (exact)

- Part of the fixed bottom chrome immediately above the nav; hidden entirely when `currentTrack == null`.
- Full width, no side margins, no rounded corners. Background `chrome`. 1 dp `divider` top border, 66 dp content row, 1 dp `divider` bottom separator against the nav.
- Artwork 46 dp square, 8 dp radius, start 20 dp, vertically centred (center y = 33 dp).
- Title starts at x = 81 dp (15 dp gap); `miniTitle` 16 sp SemiBold, `textPrimary`, single line, ellipsis, vertically centred. **No artist line, no progress bar.**
- Trailing controls, all `textPrimary`, 48 dp touch targets: play/pause glyph (~15×18 dp, pause = two rounded bars when playing; play = right-pointing rounded triangle when paused) centred at x ≈ 316 dp; next (double right triangles, ~23×16 dp) centred at x ≈ 356 dp (right edge of glyph at ~368 dp, 22 dp from screen right). No queue button.
- Tapping play toggles playback; next calls next; tapping the rest of the bar expands Now Playing. Content description "Open player".
- Position tick does not recompose the whole shell (existing leaf-level `StateFlow` pattern; mini player no longer needs the tick at all).

---

## 5. Screen specifications

All numeric positions are mockup dp (390×844). Where bottom elements are listed, anchor them to bottom/insets and absorb remaining height in a flexible spacer so smaller screens still fit (shrink artwork first if needed; see responsive rules).

### 5.1 Home — "Listen Now"

**Header**
- Large title "Listen Now", `display`, `textPrimary`, start 20 dp, glyph top y≈51 dp (use `statusBarsPadding()` + safe top padding; line box height 40 dp).
- Right action at top right: profile/account outline icon (circle + head/shoulders) 31 dp glyph, tint `accent`, centred at x≈353 dp (glyph 337.5–368 dp), same vertical centre as title (glyph top ≈47 dp). 48 dp touch target; opens `settings`.
- Divider 1 dp `divider`, x = 20→370 dp, at y≈95.5 dp (~8 dp below title line box).
- Page bg `bg`.

**Top Picks**
- Heading "Top Picks", `sectionTitle`, `textPrimary`, start 20 dp (glyph top ≈113.5 dp; ~14 dp below divider).
- Horizontal `LazyRow` directly under heading: first card top at y≈171 dp (heading glyph bottom 133 → 38 dp). Content padding start 20 dp, end 20 dp, gap **12 dp** between cards.
- Card: **260 dp wide × 357 dp tall**, 12 dp rounded clip, soft shadow. Structure:
  - Artwork image: full 260 dp width × **270 dp** height, `ContentScale.Crop` (top corners rounded 12 dp).
  - Footer panel: remaining **87 dp**, solid colour derived from the artwork's dark bottom/dominant colour (fallback #6A2F3C for the mockup palette; real art uses `darkenForPlayer`-style extraction so the footer matches the artwork's bottom tone); bottom corners rounded 12 dp. Centred column vertically centred:
    - Line 1 `cardTitle` white, 1–2 lines ellipsis, centred.
    - Line 2 `cardMeta` white @ 85%, 1 line ellipsis.
    - (Optional 3rd line not used — no fabricated year.)
- Above each card, aligned to card's left edge and 9 dp above card top (label glyph top ≈152 dp, card top 171 dp): overline `overline` `textSecondary`, 1 line ellipsis. Text: `"Featured playlist"` or `"Featured album"` from `BrowseTile.kind`.
- Card footer text uses the real tile: line 1 = `tile.title`; line 2 = `tile.subtitle` if non-blank (otherwise omit line 2 and centre line 1).
- Tap: existing browse flow — `viewModel.loadBrowsePlaylist(tile)` then navigate to `browse_playlist` (owner = Home). If the requested tile is already loaded and currently errored, reload. Press indication subtle; no separate play button.

**Recently Played**
- Heading "Recently Played", `sectionTitle` at start 20 dp, glyph top ≈547.5 dp (~20 dp below card bottom 527.5 dp).
- Right action "See all", `action` `accent`, end-aligned at 370 dp, same baseline centre as heading (glyph 549–559.5 dp). Opens generic track list titled "Recently Played" (or "Quick Picks" when the fallback list is used).
- Horizontal `LazyRow` below heading: tiles top y≈580.5 dp (~14 dp below heading line box), start padding 20 dp, gap **10 dp**.
  - Artwork **150×150 dp**, 10 dp radius, soft shadow; third tile peeks (tiles at x=20, 180, 340 dp).
  - Under each tile (visible on scroll): 8 dp gap, title `tileTitle` `textPrimary` 1 line, 2 dp gap, artist `rowSubtitle` `textSecondary` 1 line. Tile item width 150 dp; tap calls `viewModel.playTrack(track, list)` (same list as context).
- Data: `recentlyPlayed` if non-empty; otherwise `trendingTracks` under heading "Quick Picks" (existing fallback). "See all" uses the full backing list.

**States**
- Pull-to-refresh preserved (`PullToRefreshBox`, accent indicator) wired to the existing Home refresh callbacks.
- Error banner: if home load failed, show a compact rounded panel (surface `chrome`, 12 dp radius, 14 dp padding, margins 20 dp) between header and Top Picks with "Couldn't load today's picks" (`rowTitle`/15 sp SemiBold), "Check your connection and try again." (`rowSubtitle`), and an accent-filled pill "Retry" (`action`, white text) calling the existing retry. On retry success it disappears.
- Loading: Top Picks shows 1.6 skeleton cards in `pillFill` at exact card size (subtle pulse off, static shimmer-less) while `featuredPlaylists` empty and connecting; Recently Played section hidden until data exists. If lists are empty and not connecting/error, show quiet centred secondary text "Nothing here yet." instead of fabricated content.
- Profile menu → `settings` (see §5.5).

### 5.2 Explore (not pictured; same visual language)

**Header:** title "Explore" (`display`) at start 20 dp with same top/header geometry and 1 dp divider at 20–370 dp as Home. No right icon. Page bg `bg`.

**Content:** one scrollable list, `contentPadding` bottom = chrome height + 16 dp. Section order and styling:

1. **Browse categories** — heading `sectionTitle`; wrap of pills (FlowRow, 8 dp gaps), each pill 36 dp tall, `pillFill` bg, 16 dp horizontal padding, text `action`? use 15 sp Medium `accent`, fully rounded. Tapping sets `viewModel.setSearchQuery(term)` and switches to the Search tab (existing callback behaviour). Terms from existing `HomeCategories` list (same 8 categories).
2. **Top charts** — horizontal shelf of `CoverTile`s from `charts`, 150 dp square-rounded-10 dp artwork + title/artist lines (same tile layout as Home Recently Played; lack of artist uses `tile.subtitle`). Tap tile: `loadBrowsePlaylist(tile)` → `browse_playlist` (owner Explore).
3. **New releases** — `CoverTile` shelf from `newReleases`; same tap flow.
4. **New songs** — `TrackTile` shelf (150 dp art + title `tileTitle` + artist `rowSubtitle`) from `newSongs`; tap plays within `newSongs`.
5. **Trending Songs** — `TrackTile` shelf from `trendingTracks`; tap plays within list.
6. **Throwback** — `CoverTile` shelf from `throwback`; tap opens browse.
7. **Most played** — `TrackTile` shelf from `mostPlayed` (if non-empty).
8. **Trending searches** — pill wrap from `trendingSearches`; tap sets query and opens Search tab.
9. **YouTube Music top songs** — `TrackTile` shelf from `youTubeTop` (hidden when empty).
10. **YouTube Music hip-hop** — `TrackTile` shelf from `youTubeHipHop` (hidden when empty).

- Every section is hidden when its data is empty and not loading; no "See all" buttons on shelves (horizontal scroll is the full list). Headings start 20 dp; shelves use 20 dp start/end content padding and 12 dp item gaps. Vertical rhythm: 28 dp before a section heading after previous content, 12 dp heading→shelf.
- Pull-to-refresh preserved with the same Home refresh callback; the Home error panel (Retry) appears above the first section if home load failed.
- Loading skeleton: one 150 dp square + two text bars in the first visible section while connecting; otherwise nothing.

### 5.3 Search (not pictured; same visual language)

- Header: title "Search" `display` start 20 dp, same top geometry; no divider (the search field follows).
- **Search field**: 12 dp below title line box, margins 20 dp, height 46 dp, fill `pillFill`, radius 12 dp, no border. Leading search icon 20 dp `textSecondary` at 14 dp; input text `body` 15 sp `textPrimary`; placeholder "What do you want to listen to?" `textSecondary`; trailing clear "×" 20 dp `textSecondary` in 40 dp touch target when non-empty. Uses existing `searchQuery` state, `setSearchQuery`, keyboard IME Search action; autofocus only on explicit user tap (no auto keyboard on tab open). Focus border 1.5 dp `accent` (inside, no layout jump).
- **Empty query state** (LazyColumn):
  - "Recent searches" heading `sectionTitle` + right "Clear" `action` `accent` (calls `clearSearchHistory`) when history non-empty. Terms shown as wrap of 36 dp `pillFill` pills with `textPrimary` 15 sp Medium; tap sets query.
  - "Browse categories" heading `sectionTitle`; same pill wrap as Explore (tap runs search). 28 dp gap between blocks.
- **Non-empty query:**
  - While `isConnecting`: a 22 dp accent circular indicator (2 dp stroke) sits 8 dp to the right of the field (preserves the existing loading affordance; the field keeps its clear × when non-empty). No `searching` symbol exists — use `isConnecting`.
  - Results list in Song-list row style: 60 dp rows, artwork 46 dp × 20 dp margins, 8 dp radius, title `rowTitle`, second line `rowSubtitle`: `track.artist` normally, or `"${track.artist} · ${track.source.label}"` when `sourceSetting == AUTO` (preserves the extra source label without a third line). Trailing "+" button at end 20 dp (44 dp hit target) in `accent`, opens the new Track actions sheet (§5.13) for that track. Divider 1 dp `divider` from x=78 to 370 dp. Tap plays `playTrack(track, results)`.
  - Empty results: centred secondary message "No results found. Try another search." at 17 sp Regular `textSecondary`; 80 dp below field.
  - Downloading rows show the 1.21 download-progress state in the text column (§5.13) while keeping the "+" trailing button.
- No extra source filter UI; `sourceSetting` still managed in Settings → Music source & backup.

### 5.4 Library

**Header** (page bg `bg`, no divider under title):
- "Edit" top right: `action` `accent`, glyph box x≈341.5–369 dp, glyph top y≈44.5 dp; 48 dp touch target ending 20 dp from right. Opens the Settings hub (§5.5).
- Large title "Library" `display`, start 20 dp, glyph y≈79.5–112 dp (about 14–16 dp below the Edit row's baseline / safe top + 30 dp). Determined by column: top row (safe top, height ~28 dp) then 12 dp gap then display line.

**Library menu (4 rows)**
- Rows: **Playlists, Artists, Albums, Songs**. Each row 49 dp tall; icons 24 dp outline `accent` at x box 20–44 dp (glyph centered x=32 dp); labels `menuLabel` `textPrimary` starting x=63.5 dp; chevron-forward 16 dp glyph (`chevron`) with glyph box x=360–365 dp (touch target row-wide). Row 1 top ≈123.5 dp (after title), icons/top centres: row centres 147.5, 196.5, 245.5, 295 dp.
- 1 dp `divider` under each row from x=20 to 370 dp (y≈173.5, 222.5, 271.5, 320 dp). Full row clickable, subtle indication.
- Tapping navigates to the corresponding Library sub-list (§5.5).

**Recently Added**
- Heading "Recently Added" `sectionTitle`, start 20 dp, glyph top y≈338–356.5 dp (~18 dp below last divider).
- 2-column grid, tiles top y≈369.5 dp (~13 dp below heading line box); columns: tile 169×169 dp, 10 dp radius, soft shadow; x = 20 dp and 200.5 dp (gap ≈11.5–12 dp; use 12 dp with 169 dp width = 350 dp total).
- Under each tile: 8 dp gap, title `tileTitle` `textPrimary` 1 line, 2 dp gap, subtitle `rowSubtitle` `textSecondary` 1 line. Row pitch ≈221 dp (next tile row top ≈590.5 dp). Grid scrolls under chrome.
- Data rule in §7 (tracks from newest downloads + liked; else user playlists; else empty copy "Songs you like or download will show up here." in `rowSubtitle`, 20 dp margins).
- Track tile tap plays tracks in `playTrack(track, recentAdded)`; playlist tile tap opens that playlist detail.
- Section always shown; if no items at all, show the one-line empty message.

### 5.5 Library sub-screens, Settings hub, Edit

All pushed screens use:

- **Compact header**: Back control (chevron-left 18 dp + "Back", `action` `accent`) at start 20 dp, 44 dp tall touch area, top of screen content starts at `statusBarsPadding()`; optional right actions in `action` `accent`; screen title `detailTitle` `textPrimary` at start 20 dp, glyph ~24 dp below Back text baseline (mockup Song list: Back glyph top 54.5 dp, title glyph top 93.5 dp, rows start 128 dp). No divider.

**Library → Playlists** (`library/playlists`)
- Header: Back left; right actions "Import" and "New" (`action` `accent`, 16 dp apart, end 20 dp) preserving both existing entry points.
- List rows (60 dp, artwork-style 46 dp tile at 20 dp, 8 dp radius, text at 80 dp, optional trailing chevron none, dividers from 78→370 dp):
  - **Liked Songs** pinned first: rounded square gradient (accent → violet `#A78BFA`-ish accent blend, derived from accent) with white heart; title "Liked Songs"; subtitle "N songs"; tap → `liked` route; long-press not needed.
  - **Downloads** pinned second: `pillFill` rounded square with accent download icon; title "Downloads"; subtitle "N downloaded" (or "N downloaded · size" using existing size formatting); tap → `downloads` route.
  - **User playlists** in existing order: 46 dp generated cover (reuse existing playlist gradient/initials concept recoloured: soft two-tone accent→secondary gradient with first letter in white 17 sp Bold), title playlist name, subtitle "N songs"; tap → `playlist/{id}`.
- Empty user playlists: after pinned rows show helper text "No playlists yet. Tap New to create one or Import to bring one from Spotify." `body`/`rowSubtitle` at 20 dp.
- "New" opens existing `TextInputDialog`; "Import" opens existing Spotify import dialog — both restyled only.

**Library → Artists** (`library/artists`)
- Header Back + title "Artists".
- Rows (60 dp): 46 dp rounded-square artwork of the artist's first track + title artist name (`rowTitle`), subtitle "N songs" (`rowSubtitle`); divider 1 dp from 78→370 dp. Tap → `artist/{urlEncodedName}`. Empty copy: "No artists yet. Songs you like, download, or add to playlists appear here."

**Library → Albums** (`library/albums`)
- Header Back + title "Albums".
- Rows same as Artists: artwork from first track, title album name, subtitle `"${artist} · N songs"`; divider; empty copy "No albums yet. Songs you like, download, or add to playlists appear here." Tap → generic track list titled album name with the album tracks and `owner=Library`.

**Library → Songs** (`library/songs`)
- Header Back + title "Songs". Song-list rows for the full `libraryTracks` pool (see §7). Empty copy "Songs you like, download, or add to playlists appear here."

**Settings hub** (`settings`, destination of Home avatar and Library "Edit")
- Header Back + title "Settings".
- List below header (menu-row style: 49 dp rows, icon 24 dp accent, label `menuLabel`, chevron, dividers 20→370 dp, groups separated by 24 dp; optional group labels `albumOverline` in `textSecondary` with 8 dp top padding):
  - Group **Playback**: "Player settings" → `player_settings`.
  - Group **Library**: "Music source & backup" → opens restyled `SourceSettingsDialog` (existing dialog title stays "Music Source"; flows and copy unchanged — see §5.12); "Downloads" → `downloads`.
  - Group **Listening**: "Listening stats" → `stats`; "Elara Wrapped" → `wrapped`.
- No new settings, no new persistence. Copy inside existing screens/dialogs stays intact.

### 5.6 Song list (browse playlist) — timeline screen

- Page bg `bg`; shell chrome visible (mini player + tab bar, owner = caller tab).
- Compact header: `< Back` left; right **"+ Add" pill**: height **34 dp**, min width **80 dp**, horizontal padding 14 dp, fill `pillFill`, fully rounded, content plus icon 14 dp + 5 dp gap + "Add" in `action` `accent`; right edge at 369.5 dp, top y≈45 dp (centred on Back row). If already saved to library: icon check + "Saved" (same pill, still accent, disabled click) — matching saved state instead of pretending. During save, disable and show reduced alpha 60%.
- Title: `detailTitle` at start 20 dp, glyph y≈93.5–115 dp, one line ellipsis (max 2 lines if very long; list shifts accordingly). Data: `browsePlaylist.playlist.title`; loading fallback title "Playlist".
- List starts at y≈128 dp. **Rows: 60 dp height**, left 20 dp:
  - Artwork 46×46 dp, radius 8 dp, vertically centred at row top+7 dp.
  - Text column starts x=80 dp (art end 66 + 14 gap), vertically centred: title `rowTitle` `textPrimary`; 1 dp gap; artist `rowSubtitle` `textSecondary`. Artist text is a nested click target → `artist/{artist}` (owner = current tab); rest of row tap calls `playTrack(track, tracks)`; long-press also opens Track actions sheet.
  - Trailing slot at row end: 44 dp hit target centred at x≈358 dp containing "+" glyph 20 dp `accent`; opens Track actions sheet for that track. **While downloading**, the text column shows the 1.21 progress state (3 dp rounded progress bar beneath the artist, `progressLabel` percent right-aligned inside the text column, total row grows to 72 dp for that row only) and the trailing "+" remains the same (no duplicate download glyph). No progress/check icon at rest.
  - Divider: 1 dp `divider`, x = 78→370 dp, at bottom of each row (after last row optionally omitted). Do not draw under artwork.
- Content bottom padding = chrome height + 16 dp.
- Top "+ Add" action: `viewModel.saveBrowsePlaylistToLibrary()` (existing) for browse playlists.
- Loading: header + title visible, three skeleton rows (46 dp `pillFill` art + two bars) with static appearance; error: centred copy "Couldn't load this playlist." `body` `textSecondary` 48 dp below title (no invented retry callback; Back works).
- No `PlayShuffleRow` on this screen (see §11 decisions).

**Playlist detail** (`playlist/{id}`) — same Song-list layout with:
- Title = playlist name (or "Liked Songs" for the special `liked` route). Right pill = **"Edit"** on **both** user playlists and Liked Songs (same pill geometry, accent text, no icon; opens Edit sheet below).
- Rows: `rowSubtitle` = artist only (matches mockup). Trailing "+" opens Track actions sheet; it includes "Remove from playlist" on user playlists and "Unlike" on Liked Songs. Lazy keys use `LazyKeys.withOccurrence(displayed) { it.id }` (playlists can contain duplicate track ids).
- **Inline search (preserved rule):** when `playlist.tracks.size >= 8 || query.isNotEmpty()`, show a 44 dp `pillFill` search field under the title/header (16 dp above the list, radius 12 dp, accent focus, placeholder "Find in this playlist", clear × when non-empty). It filters via existing `PlaylistOrdering.filter`, shows the existing no-match message (`No songs in this playlist match "…".`), and disappears below 8 tracks with an empty query so short lists match the mockup exactly. Query must be cleared to reorder.
- **Edit sheet** (modal bottom sheet, new style: surface `surface`, top radius 24 dp, handle 36×4 dp `divider`, title `sheetTitle`, row height 52 dp, icon 20 dp `accent`, label 17 sp `textPrimary`, divider 1 dp inset 20 dp; bottom padding for navigation bars). Items are context-specific and call existing methods only:
  - **Sort** (both): lists the exact existing `PlaylistSort.entries` — "Custom order", "Title A–Z", "Artist A–Z", "Longest first" (no album sort) — with the current option checked. Choosing an option is **display-only** via `PlaylistOrdering.apply` (same as today).
  - **Save this order** (user playlists only, accent row shown when sort ≠ Custom): calls existing `savePlaylistOrder(playlist.id, displayed)`; until saved the sort is display-only. Hidden for Liked Songs (no stored order to rewrite, as today).
  - **Reorder** (user playlists only): enabled only when `query.isBlank() && sort == Custom`; when disabled, show helper line "Clear the search and choose Custom order to reorder." Entering reorder mode closes the sheet, hides the trailing "+" and shows the trailing 3-line accent drag handle; the top-right pill becomes **"Done"**; keep the existing drag math (`ReorderRowHeight = 56 dp`, `ReorderRowSpacing = 4 dp`, pitch 60 dp) and existing reorder/save calls, restyled with new row visuals; caption "Drag the handle on the right to change the order." in `rowSubtitle` style. Leaving the mode (`Done`) persists through the same callback as today.
  - **Download all** (both): shown when any track is not downloaded; calls existing download-playlist callback; disabled while download is active / shows existing state wording.
  - **Rename** (user playlists only): existing `TextInputDialog` flow.
  - **Delete playlist** (user playlists only, label/icon in `error`): existing confirm dialog (existing "Delete playlist?" body and Delete/Cancel actions).
- **Liked Songs Edit sheet:** only Sort and Download all ("Save this order" hidden); no Reorder/Rename/Delete. Inline search still follows the ≥8-tracks rule.
- Empty states keep the existing copy restyled (Liked: "Songs you like will appear here – tap the heart on any song."; user playlist: "No songs yet – use the add-to-playlist button on any song.").
- Preserve the existing removal/reorder persistence by calling the same ViewModel methods.

### 5.7 Artist (timeline screen)

Full-bleed hero from y=0 (behind status bar), height **340 dp**, full width. Below is `bg` page. Shell chrome visible; owner = caller tab.

**Hero**
- Background: representative artist artwork (first track's `albumArt`) with `ContentScale.Crop`; fallback = the player backdrop gradient fallback. Over it:
  - Top scrim: linear black 35% → transparent over first 96 dp (legibility; mockup hero art is dark at top).
  - Back control: chevron-left 18 dp + "Back" `action` 15 sp SemiBold, `#FFFFFF`, at start 20 dp, glyph top ≈54 dp (≈`statusBarsPadding()` + 4 dp); 44 dp touch target. Calls pop.
  - Artist name: `heroName` 34 sp Bold white, start 20 dp, glyph top ≈288.5 dp (bottom of glyph ≈314 dp; 26 dp above hero bottom), single line ellipsis (2 lines allowed if needed, bottom-anchored 24 dp above hero bottom and 16 dp clear of play button width).
  - Play button: **44 dp** circle, fill `accent` (light #5B3DF5, dark #9B87FF), white right-pointing rounded play triangle 18 dp; right margin 20 dp (bbox 326.5→369.5 dp), centre y≈300 dp. Tap plays artist top songs via `playTrack(topSongs.first(), topSongs)` (existing shuffle state applies as usual). If no tracks/artist, button hidden.

**Album row (below hero)**
- Top 16 dp below hero, left 20 dp; shown only if the artist pool contains tracks with a non-blank `album`.
- Artwork 104×104 dp, radius 10 dp, soft light shadow; tap opens album track list (generic track list titled album name, owner = current tab).
- Meta column starts x=140 dp (16 dp gap), max width to 370 dp:
  - Overline `albumOverline` `textSecondary`: literal `"ALBUM"` (real metadata; no fabricated date).
  - Album title `albumTitle` `textPrimary`, 2 lines max, 4 dp below overline.
  - Subtitle `rowSubtitle` `textSecondary`: `"N songs"` (count of that album's tracks in the pool), 4 dp below title.
  - **"+ Add" pill**: height **30 dp**, horizontal padding 14 dp, radius 15 dp, fill `pillFill`, plus icon 12 dp + 4 dp gap + "Add" in `pillSmall` `accent`; 12 dp below subtitle; left aligned to x=140 dp. Action: add all album tracks not already liked to Liked Songs using existing `toggleLikeTrack` (loops only unliked tracks). When every album track is liked, pill shows "Added" (check icon) and is disabled. (No new persistence; this is library-add semantics.)
- Album selection rule: group artist pool tracks by non-blank album; pick the group with most tracks (tie → earliest in ordered pool); art/title from group.

**Top Songs**
- Heading "Top Songs" `sectionTitle` at start 20 dp; glyph top ≈479–498 dp (≥19 dp below album row bottom). Right "See all" `action` `accent` (opens generic track list with all artist tracks, title = artist name). If no album row, heading sits 20 dp below hero.
- Rows: same anatomy as Song list rows but **58 dp height**, starting with artwork top ≈21 dp below heading line box (y≈519 dp), divider 1 dp `divider` x=78→370 dp; trailing "+" at 358 dp opening Track actions sheet; artist subtitle here opens the artist screen (self, no-op) or simply is not clickable on the Artist screen; row tap plays the artist top songs list.
- Show first **5** tracks (or all if fewer); scrolling reveals the rest before the chrome; content bottom padding = chrome height + 16 dp. If the pool has fewer than 3, only those rows.
- Empty artist pool (rare): no album row, Top Songs heading hidden, secondary message "No songs for this artist yet." below hero.

### 5.8 Generic track list (`track_list`)

Reuses compact header (Back + `detailTitle` title; optional right pill action only when defined) and Song-list rows/anatomy (60 dp, 46 dp art, divider x=78→370, trailing "+" → Track actions sheet). Data/contexts:
- Recently Played (or Quick Picks fallback) – all items.
- Artist "See all" – all artist tracks, titled artist name.
- Album – grouped tracks, titled album name.
- Library Songs – full `libraryTracks`, titled "Songs".
- Search uses its own top field so not this route.
Header title from route args; empty list shows "Nothing here yet." secondary text below header.

### 5.9 Now Playing (full-screen overlay, exact)

Drawn over the shell (no tab bar/mini player), full-bleed backdrop gradient (§3.2) behind everything, white status icons. State: `isPlayerExpanded`; white icon system bars; Back collapses (after closing queue/lyrics). Open/close via existing expanded state + new slide/fade animation. Swipe down on the screen (vertical drag > 120 dp or fling) collapses; dragging the handle also works; vertical scrolling children (lyrics) take precedence.

**Top**
- Drag handle: **40×5 dp**, radius 2.5 dp, `#FFFFFF` @ 70%, horizontally centred; top = `statusBarsPadding()` + **12 dp** (mockup y≈44 dp assuming safe top; handle spans 44–48.5 dp). Entire top strip is draggable/tappable to collapse.
- Artwork: **330×330 dp** (width `min(330.dp, screenWidth - 60.dp)`, square), centred horizontally (30 dp margins at 390 dp; x=30→360 dp), top = handle top + 34 dp (mockup y=83 dp); radius 12 dp; shadow y=12 dp blur 28 dp black 30%.

**Track info (under artwork)**
- Title: `playerTitle` white, start 30 dp, max 1 line ellipsis, 32 dp gap below artwork bottom (mockup glyph top ≈445 dp; line box starts ~439 dp). Horizontal margins 30 dp. If title too long, ellipsis (marquee not used).
- Artist: `playerArtist` white @ 85%, start 30 dp, 4 dp below title line box, single line ellipsis. Nested clickable opens Artist screen for that track's artist: collapses player, navigates `artist/{name}` in the current owner tab (or Home if none). (Mockup artist glyph top ≈472 dp, height ~10 dp.)
- **Download progress (1.21, conditional)**: directly below artist, only when `downloadStates[currentTrack.id]` is `Downloading`: 10 dp top gap, row = download icon 14 dp white80 + "Downloading" 12 sp white80 + 10 dp gap + 3 dp progress bar (weight 1, white fill, white24 track, rounded) + 8 dp gap + `progressLabel` white (`DownloadProgressFormat.label`, min width 34 dp, tnum), 10 dp bottom gap. Row is its own composable collecting the state flow so only it recomposes. When not downloading, nothing is emitted and the layout matches the mockup exactly. Completed downloads show no row.

**Seek area**
- Progress bar at mockup y≈517.5–523.5 dp: height **6 dp**, radius 3 dp, x = 30→360 dp (width 330 dp), track `#FFFFFF` @ 24%, fill `#FFFFFF` solid, rounded ends. Interactive drag anywhere on a 32 dp-tall hit target: scrubs (local preview position, no tick recomposition of parent), commits `viewModel.seekTo(ms)` on release; optional thumb 14 dp white circle only while dragging. Gap below track info block ≈28–30 dp when no download row (calibrated: artist line bottom ~484 dp → bar top 517.5 dp).
- Time row: 10 dp below bar. Left elapsed time `playerTime` white @ 90% at x=30 dp; right remaining time `"-2:18"` style (`playerTime`, white @ 90%) end-aligned at x=360 dp; tabular numerals. Format mm:ss; remaining prefixed with minus (as mockup).
- **Transport controls** row: visual glyph top ≈588 dp (≈44 dp below time labels): three controls with 64 dp touch targets, positions: prev glyph bbox x≈71.5–107 dp (centre 89.25 dp), play centre x=194.5 dp, next bbox 283–318.5 dp (centre 300.25 dp); row spans evenly ~105 dp between centres. Icons white:
  - Prev: double left-pointing rounded triangles, glyph 36×24 dp. `viewModel.previous()`.
  - Centre: pause = two rounded vertical bars 8.5×35 dp with 9 dp gap (overall ~26×35 dp) when playing; play = right-pointing rounded triangle ~25×35 dp when paused. `viewModel.togglePlay()`.
  - Next: double right-pointing rounded triangles, 36×24 dp. `viewModel.next()`.
  - Make each control a custom icon within a 64 dp Box clickable with role Button and content description ("Previous", "Pause"/"Play", "Next").
- Playback error (`playbackError != null`): show small centred text `rowSubtitle` white on a `#000000` @ 30% rounded 8 dp pill, max width 330 dp, 2 lines, directly below the transport row (8 dp gap); hidden otherwise. On error state centre icon becomes play.

**Bottom utility row**
- Anchored to the bottom: Row fillMaxWidth, `Arrangement.SpaceEvenly`, padding bottom = `navigationBarsPadding()` + 12 dp, row min height 48 dp; visual glyph top ≈795–807 dp in mockup. Three text-only buttons, `playerUtility` 15 sp SemiBold white, no icons, no pill background, 48 dp touch targets:
  - **Lyrics** (toggle lyrics mode; content description "Lyrics")
  - **Speaker** (opens Playback sheet §5.10; content description "Speaker and playback options")
  - **Up Next** (opens Up Next overlay §5.11; content description "Up next queue")
- Flexible `Spacer(weight=1f)` between transport area and utility row so the utility row stays pinned at the bottom across screen heights; on short screens, shrink the artwork only if total minimum heights exceed available height (artwork = min(330 dp, available height constraint preserving gaps)).
- All controls retain existing callbacks/state; like, share, downloads, shuffle, repeat etc. live in the Playback sheet.

### 5.10 Lyrics mode and Playback ("Speaker") sheet

**Lyrics mode** (toggled by "Lyrics"; bottom "Lyrics" remains white; no underline required):
- The artwork rectangle (same 330 dp square area/position) is replaced with the lyrics stage; title/artist/seek/transport/utility rows stay in place and readable. Background backdrop unchanged (maybe extra 6% dark scrim inside stage for contrast; optional). Crossfade 180 ms between artwork and lyrics.
- Uses existing synced-lyrics logic unchanged (lrc line selection, loading state, tap-to-seek, manual scroll pauses follow, "Jump to current line" pill). Restyle:
  - Lines: active `lyricActive` white 100%, inactive `lyricInactive` white @ 55%; each line full 330 dp width, centred/left (use centred text? Mockup has no lyrics screen; choose left-aligned at 30 dp with generous spacing, active line prominent). Vertical auto-scroll with 20 dp line spacing; fade top/bottom via transparent gradient mask (avoid heavy blur). First line starts ~40 dp below stage top.
  - Loading: white70 small circular indicator + "Loading lyrics…" 13 sp white70 centred. No lyrics: "Lyrics not available for this song." white70 15 sp centred. Error says same without details.
  - "Jump to current line" pill: white16 fill, white text 13 sp SemiBold, 32 dp height, rounded 16 dp, bottom-centre of stage when user has scrolled away.
- Tap active/any line seeks to its timestamp using existing seek callback.
- Closing: tapping "Lyrics" again reunites artwork; Back closes lyrics first before collapsing player.

**Playback sheet ("Speaker")** (modal bottom sheet over Now Playing):
- Surface `surface` (light white / dark `#1C1C1F`), 24 dp top corners, scrim. Drag handle 36×4 dp `divider`, title "Playback" `sheetTitle` `textPrimary`, 24 dp top-left/content padding 20 dp; scrollable list; bottom padding navigation bars + 12 dp. Each row min 52 dp, icon 20 dp `accent` (or `textSecondary` for off), label 17 sp Medium `textPrimary`, trailing state/value in `textSecondary` 15 sp or accent toggle/check; dividers 1 dp `divider` inset 20 dp.
- Rows:
  1. **Shuffle** — icon shuffle; trailing value "On" accent / "Off" secondary; tap `toggleShuffle()`.
  2. **Repeat** — trailing "Off"/"All"/"One"; tap `cycleRepeat()` (same semantics as existing queue header toggle).
  3. **Sleep timer** — trailing remaining time if active else "Off"; tap opens inline options **Off, 5, 15, 30, 45, 60 minutes** (the existing `SleepTimerOptions`, including 5 minutes; current option highlighted with a check) as selectable rows or chips; wired to existing `setSleepTimer`/cancel.
  4. **Like / Unlike** — heart icon; label "Like" / "Unlike"; tap `toggleLikeTrack(currentTrack)`. Sheet stays open and the collected liked state updates the label/icon.
  5. **Add to playlist** — tap closes the sheet and opens existing `AddToPlaylistDialog` (same callbacks).
  6. **Add to queue** — calls existing `addToQueue(currentTrack)` (reachable today from the player's More menu; must stay reachable).
  7. **Play next** — calls existing `playNextInQueue(currentTrack)`; shows brief confirmation state/toast as other sheet actions.
  8. **Download** — dynamic by existing `downloadStates[currentTrack.id]`: `NotDownloaded` → "Download" (existing download action); `Downloading` → non-clickable row showing "Downloading · {label}" 15 sp + inline 3 dp linear progress (indeterminate if label null; collect in its own leaf so only this row recomposes); `Failed` → label/icon in `error`: "Download failed · Retry" (tap calls the existing download/retry action); `Downloaded` → "Remove download" (existing delete action).
  9. **Share** — calls existing share action (copies/shared intent unchanged).
  10. **Visualizer** — toggle "On"/"Off" (ephemeral `rememberSaveable`, **default Off** to match the mockup); when On, existing `LiveSpectrumBars` (recoloured white, optional) appears as a 36 dp strip inside the lyrics/artwork stage bottom overlay or directly above the title block, non-interactive. No data/persistence change.
  11. **Player settings** — calls existing onSettings: dismiss sheet, collapse player, navigate `player_settings` in current owner tab.
- All actions call existing `MainViewModel`/manager methods with no behavioural change.

### 5.11 Up Next (queue overlay, exact)

Full-screen layer inside the player overlay (opened by "Up Next"; background = the separate **Up Next backdrop variant** defined in §3.2 — darker top, flatter lower stops, not a blanket overlay of Now Playing). No tab bar/mini player. Back closes Up Next first; tap/swipe-down on handle also closes (swipe threshold 80 dp).

- Drag handle: same 40×5 dp white70% pill at top = `statusBarsPadding()` + 12 dp.
- Current track header: top = handle top + 24 dp (mockup y≈73 dp). Artwork **60×60 dp**, radius 12 dp, x=24 dp. Text column starts x=100 dp (16 dp gap):
  - Title `queueHeaderTitle` 18 sp Bold white, top ≈14 dp below artwork top (mockup glyph 87–103 dp), 1 line ellipsis.
  - Artist (clickable → Artist screen, closes queue + collapses player and navigates) `queueHeaderArtist` 15 sp Regular white @ 85%, glyph top ≈107.5 dp, 1 line ellipsis.
  - Text column end = 370 dp.
- **"Playing Next"** heading: `sectionTitle` (20 sp Bold) white, x=24 dp (glyph starts ≈25.5), glyph top ≈163.5 dp (~30 dp below header artwork bottom 133 dp). Right-aligned accent? On backdrop no purple accent: **"Clear"** `action` 15 sp SemiBold white @ 70%, end at 366 dp, shown only when `upcoming` is not empty; tap clears the upcoming queue via existing clear-queue action (preserves queue-clearing; see §11). No other header icons.
- Queue list: begins heading line bottom + ~14 dp; first row top ≈199.5 dp so its artwork top is ≈207.5 dp (matches mockup). Rows:
  - Height **64 dp**; artwork 48×48 dp radius 10 dp at x=24 dp (row top + 8 dp); text column x=88 dp (16 dp gap): title `rowTitle` (15 sp Medium) white, 1 line; 2 dp gap; artist `rowSubtitle` white @ 75%, 1 line.
  - Trailing drag-handle glyph (3 horizontal rounded lines, 16×12 dp, white @ 80%, stroke ~1.8 dp, lines at ~3.5 dp pitch) centred around x=355 dp (right padding 24 dp). No duration, no play-next arrow, no trash icon.
  - Interactions: tap row jumps playback to that queue item (existing `jumpToQueue`/index callback); long-press anywhere on row or drag handle starts drag-to-reorder using the existing drag logic and `moveInQueue` persistence (row lifts slightly, scale 1.02, subtle shadow); **swipe left** horizontally to remove from queue (revealing no persistent red button; use red-ish white-tinted background at most) calling existing remove action with threshold ~96 dp; accessible custom action "Remove from queue" and "Move up/down" semantics. Reorder + removal both preserved.
- After upcoming rows: **Suggested** section from existing `similarTracks` when non-empty: 24 dp spacing, heading "Suggested" `sectionTitle` white; rows same 64 dp anatomy as queue rows; trailing two 40 dp icon buttons (white @ 80%): "Play next" (queue-play-next glyph) and "Add to queue" (plus glyph), calling existing `playNextInQueue` / `addToQueue`. Tapping suggestion row adds to queue? — tap = Play next (primary existing action) to keep row tap useful; explicit icons remain for both. (Suggested rows are not reorderable.)
- Empty queue: heading stays; centred 120 dp below heading: "Nothing up next" 17 sp SemiBold white + "Add songs to the queue and they'll show up here." 15 sp Regular white @ 70%, 6 dp gap. Suggested section still shown if present.
- Whole content below the handle scrolls in one LazyColumn (header, heading, rows, suggested) so long queues scroll under the top handle; handle remains visible at top. Bottom content padding = navigationBars + 24 dp. Keys for upcoming and suggested rows use `LazyKeys.withOccurrence(list) { it.id }` (queue can contain the same track more than once).

### 5.12 Downloads, Listening stats, Wrapped, Player settings, Source & backup (existing screens, restyled)

All use `bg`, compact header (Back + `detailTitle`; Back returns), scrollable content with new tokens/typography; logic, state, copy and callbacks unchanged except purely visual composition. No Aura tokens or glass cards remain.

- **Downloads** (`downloads`): Header Back + "Downloads". Keep the existing structure and every existing action; restyle only:
  - **Active downloads** when `activeDownloads` non-empty: heading "Downloading" (`sectionTitle`) + `DownloadingRow`s as today (title, accent percent `label`, 4 dp rounded accent linear progress bar, artist) — no pause/resume controls exist and none are added.
  - **Summary**: panel `chrome`/`pillFill` 12 dp radius, title "Downloads", subtitle **exactly the existing `summaryLabel(songCount, totalBytes)`** (pinned by `DownloadsSummaryLabelTest`; do not change formatting/wording), plus the existing storage bar (4 dp rounded accent fill over `pillFill` track) when size data exists.
  - **Empty state** (completed and active both empty): existing copy verbatim — "Nothing saved offline yet" (17 sp SemiBold `textPrimary`) and "Open the menu on any song and choose Download to keep it available without a connection." (`rowSubtitle` `textSecondary`, centred), with the existing download-style icon tinted `textSecondary`/accent; no invented copy.
  - **Completed list**: existing `PlayShuffleRow` preserved (still present on Downloads only, restyled as two equal-width 44 dp `pillFill` pills with accent play/shuffle icons + `action` labels "Play" and "Shuffle"; existing `playTrack(tracks.first(), tracks)` / shuffled playback callbacks). Rows: art 46 dp, title `rowTitle`, artist `rowSubtitle`, tap plays, long-press opens Track actions sheet; trailing 40 dp icon buttons `textSecondary`: More/overflow (opens Track actions sheet) and Delete (existing `deleteDownload(track.id)`), preserving both existing affordances. No "Clear completed" and no pause/resume rows.
  - Lazy keys use `LazyKeys.withOccurrence(tracks) { it.id }`.
- **Listening stats** (`stats`): Header Back + "Listening stats". Exactly the existing **two** stat cards — Listened (value + unit + label "Listened") and Unique songs (value + unit + label) — laid out as two equal-width rounded `chrome` cards (12 dp radius, 16 dp padding): value 28 sp Bold `textPrimary`, unit `action` `accent`, label `rowSubtitle` `textSecondary`. Below, the existing explanation paragraph: "These numbers only count time the player was actually playing - pauses and seeks are excluded. Reinstalling the app resets them." (`rowSubtitle` secondary). All existing number formatting/data unchanged.
- **Elara Wrapped** (`wrapped`): Header Back + title "Elara Wrapped"; trailing 40 dp Share icon button in the header (or accent "Share" text action) calling the existing share callback with the existing recap text unchanged. Content is **current month only** — existing `monthAggregate`/top-tracks data, no month selector. Restyle existing sections: hero block on the backdrop gradient (existing month label uppercase, existing heading, minutes/plays values in white), "Top songs this month" rows in `chrome` card/pill styling, existing footnote copy at the bottom. Preserve existing empty state ("Nothing yet - play some songs and this fills up over the month.") with new tokens. No logic/copy change.
- **Player settings** (`player_settings`): Header Back + "Player settings". Keep the exact existing sections/items/values/callbacks: APPEARANCE (Theme), PLAYBACK (Speed segmented Normal/Slowed/Nightcore, Auto Play, Smart Shuffle, Fade Out slider, Equalizer), DATA SAVER, UPDATES (existing `updateStatusText`, Check for updates button, all `UpdateState` cases, Install action when ready), About/app version. Restyle only: group labels `albumOverline` `textSecondary` uppercase at 20 dp start; settings inside `chrome` rounded 12 dp cards (14 dp padding) or flat menu rows with dividers; switches = accent checked track / `pillFill` unchecked with `divider` border and white thumb (44×26 dp); sliders = accent active track / `pillFill` inactive track with accent thumb; segmented control = `pillFill` container 4 dp padding with selected segment accented (`accent` fill + `onAccent` text in light; in dark use `accentSoft` fill + `accent` text to keep contrast); row title 15 sp Medium `textPrimary`, description `rowSubtitle`. Keep every string and callback, including `updateStatusText` (pinned by `UpdateStatusTextTest`).
- **Music Source & backup** (`SourceSettingsDialog` restyled): keep as a dialog (optionally scrollable sheet) with the existing title **"Music Source"**, intro copy, source radio options, Data Saver switch, Backup/Restore row, diagnostics "Load diagnostics log" and "Copy to clipboard" actions, warning text, and the single confirm button **"Done"** — not "Confirm/Cancel". Preserve the existing separate restore confirmation `AlertDialog` ("Replace your library?", "Choose file" destructive, "Cancel") and all file-picker launchers/state, backup/restore calls and diagnostics content. Visual tokens only: `surface` 20 dp corners, accent radios/switch, `pillFill` 12 dp radius diagnostics log panel with existing monospace text, accent text actions, `scrim`.
- **Update ready**: only the existing `UpdateReadyHost`/`UpdateReadyDialog` (shown when `UpdateState.ReadyToInstall`; title "Update ready", body "Elara {version} is downloaded and verified.", release notes, "Later" and "Install" actions, existing per-process dismissed state and installer callback). Restyle the dialog only (new `ElaraDialog` surface/corners/buttons). There is no in-shell update banner; update status/check/download stays inside the Player settings UPDATES section as today.

### 5.13 Dialogs, sheets, Track actions ("+")

- **Dialog style** (`ElaraDialog` wrapper over M3 AlertDialog or custom Dialog): surface `surface`, 20 dp corners, 24 dp padding, title `sheetTitle` (`20sp Bold`), body `body` `textSecondary`, actions right-aligned `action` text buttons accent (primary) / `textSecondary` (cancel), 1 dp `divider` optional. Destructive action text `error` (e.g., "Delete", "Remove"). Text fields `pillFill` 46 dp radius 12 dp with accent focus border, text `body`, cursor accent. Scrim `scrim`. Preserve all existing dialogs: create/rename playlist, delete confirm, add-to-playlist picker (list rows with accent check), update ready, backup/restore confirmations, diagnostics copy. (Sleep timer options now live inline in the Playback sheet, §5.10.)
- **Track actions ("+") sheet** — opened by any row trailing "+" or long-press, and reused for search/library/queue-context rows. Replace the old `TrackContextMenu` popup/dropdown with a bottom sheet (`surface`, 24 dp top radius, handle, header with 46 dp artwork + title `rowTitle` + artist `rowSubtitle`, then action rows 52 dp with 20 dp icons, title 17 sp Medium; destructive `error`). Items (shown only when applicable, wired to existing methods):
  - **Like / Unlike** (heart; existing `toggleLikeTrack`) — adds like/unlike parity.
  - **Add to playlist** (existing picker).
  - **Add to queue** (existing addToQueue).
  - **Play next** (existing playNextInQueue).
  - **Download** — all existing states preserved: `NotDownloaded` → "Download"; `Downloading` → non-clickable "Downloading · {label}" with inline 3 dp progress (indeterminate if label null); `Failed` → `error`-coloured "Download failed · Retry" (existing retry/download action); `Downloaded` → "Remove download" (existing delete action).
  - **Go to artist** (navigates `artist/{name}` after closing sheet) — ensures artist reachability.
  - **Go to album** (navigates album track list if `album` non-blank).
  - **Share** (existing).
  - **Remove from playlist** / **Remove from Liked Songs** only when launched from that context (existing callbacks).
- **AddToPlaylistDialog**, **Import Spotify dialog**, **text input dialogs** keep their flows/validation; only visual tokens/components change. Import Spotify preserves every existing state (URL input/paste, loading/progress, success, error and all copy/callbacks); AddToPlaylist keeps its existing list, checks and create-new entry point; text input dialogs keep validation and callbacks. Toasts/snackbars use dark/light inverse: `textPrimary` bg with `bg` text, 12 dp radius, 14 dp padding.

---

## 6. Layout rhythm summary (quick reference)

| Element | Value |
|---|---|
| Screen horizontal margin | 20 dp (Now Playing content 30 dp; Up Next 24 dp) |
| Top-level title | glyph top ≈ safeTop + 4–6 dp, 33 sp bold |
| Header divider (Home/Explore) | 8 dp below title line box, inset 20 dp, 1 dp |
| Song/Search row | 60 dp; art 46 dp @ x=20; text @ x=80; divider x=78→370; trailing centre x≈358 |
| Artist Top Songs row | 58 dp; same columns |
| Queue row | 64 dp; art 48 dp @ x=24; text @ x=88; handle right padding 24 |
| Library menu row | 49 dp; icon 24 dp centre x=32; label x=63.5; divider 20→370 |
| Bottom nav | 52 dp content + nav inset; icon 22 box, 10.5 sp label |
| Mini player | 66 dp + 1 dp top/bottom dividers; art 46 dp @ x=20; title @ x=81; icons centres x≈316/356 |
| Top Picks card | 260×357 dp (art 270 + footer 87); gap 12; first x=20, top 171 |
| Recently Played tile | 150×150 dp; gap 10; x=20,180,…; top 580.5 |
| Recently Added tile | 169×169 dp; gap 12; x=20,200.5; top 369.5; row pitch 221 |
| Artist hero | 390×340 dp; name 20/34 sp @ t≈288; play 44 dp centre (350,300) |
| Artist album art | 104 dp @ (20,356); meta x=140; pill 30 dp at y≈423.5 |
| Now Playing art | 330 dp @ x=30,y=83; handle 40×5 @ y=44; seek bar 330×6 @ y=517.5 |
| Now Playing transport | centres x≈89.25/194.5/300.25; glyph y≈588; 64 dp targets |
| Now Playing utility | three labels SpaceEvenly, 15 sp semibold, bottom inset + 12 |
| Up Next header art | 60 dp @ (24,73); text x=100; heading y≈163.5 |
| Up Next first row | pitch 64; art top ≈207.5; list starts ≈199.5 |

---

## 7. Data sources and UI-only derivations

All derived in new UI-only pure helpers (e.g. `ui/data/LibraryDerivations.kt`) using already-collected `MainViewModel` flows; **no ViewModel/backend edits**. Unit-test these pure functions.

### 7.1 Library pool
`libraryTracks = (likedTracks + downloadedTracks.map { it.track } + playlists.flatMap { it.tracks }).distinctBy { it.id }`
- **Liked Songs**: `likedTracks` (current order).
- **Downloads**: existing `downloadedTracks` entries + `downloadStates`.
- **Playlists**: existing `playlists`.
- **Artists**: group `libraryTracks` by normalized `artist.trim().lowercase(Locale.ROOT)`; display name = first track's trimmed `artist`, with blank artist names mapped to display name "Unknown artist" so no track disappears from Artists (Library Songs still shows them); tracks in encounter order; sort artists alphabetically by display name for browsing.
- **Albums**: group `libraryTracks` by `album.trim().lowercase()`; blank album keys fall into one group titled "Singles" (subtitle = first artist + " · N songs"); display title = first track's trimmed `album`; subtitle = `"${first.artist} · N songs"`; sort alphabetically; artwork = first track's albumArt.
- **Songs**: full `libraryTracks` in the order above.
- **Recently Added**: `recentAddedTracks = (downloadedTracks.map { it.track } + likedTracks.reversed()).distinctBy { it.id }`. If empty and `playlists` non-empty → show `playlists.reversed()` as playlist tiles (generated cover, playlist name, "N songs", tap opens playlist). If both empty → one-line helper message. (No timestamps exist; this deterministic rule approximates "recently added" using existing order.)

### 7.2 Artist screen pool
```
artistPool = (mostPlayed + recentlyPlayed + likedTracks +
    downloadedTracks.map { it.track } + playlists.flatMap { it.tracks } +
    trendingTracks + newSongs + youTubeTop + youTubeHipHop + searchResults +
    listOfNotNull(currentTrack) + queue).distinctBy { it.id }
```
- Match `artist.trim().equals(name.trim(), ignoreCase = true)`.
- `topTracks` = filtered `artistPool` in the order above (first = play target; list shows first 5, See all shows all). If the pool yields nothing for a track's artist because its only source list was not in the pool, include `currentTrack`/`queue` (already) and the clicked track is passed as an extra optional seed from navigation (store `pendingArtistSeed` in UI state) so the screen is never empty when reached from a visible song. Seed adds that `Track` to the pool if it matches.
- `artistAlbums`: group matching tracks by non-blank `album.trim()`; pick largest group (tie earliest); title/art/count from group.
- Artist navigation entry points: clickable artist subtitle in song/search/queue rows; artist name on Now Playing; Library → Artists; Track actions "Go to artist". None require new API calls.

### 7.3 Home / Explore
- Home Top Picks = all `featuredPlaylists` (no hero split, first tile no longer dropped). Home Recently Played = `recentlyPlayed` else `trendingTracks` ("Quick Picks").
- Explore sections use existing flows: `charts`, `newReleases`, `newSongs`, `trendingTracks`, `throwback`, `mostPlayed`, `trendingSearches`, `youTubeTop`, `youTubeHipHop`, categories from `HomeCategories`. Browse tiles call existing `loadBrowsePlaylist(tile)`; playable rows call `playTrack(track, list)`.
- Search data flow unchanged: `SearchScreen` still uses `searchQuery`, `searchResults`, `searchHistory`, `isConnecting`, `sourceSetting` and existing play/like callbacks. The loading spinner is driven by `isConnecting`; results/browse/search-history rows use `LazyKeys.withOccurrence(list) { it.id }` / `{ it }` keys (no `searching` symbol exists).

### 7.4 Song list / PLAYLIST
- Browse playlist title/tracks from `browsePlaylist`; save state uses the existing derivation already in `BrowsePlaylistScreen` — the loaded playlist is considered saved when any entry in `playlists` matches its title case-insensitively (there is no `savedBrowseIds` set) — plus existing `saveBrowsePlaylistToLibrary()`.
- Playlist detail tracks/order/handlers from existing PlaylistDetail logic: rename, delete, sort, save order, reorder, inline search filter (≥8 tracks rule), download all, remove track. UI keeps local reorder/edit-mode state only; ordering/filtering use existing `PlaylistOrdering`.
- Liked Songs from `likedTracks`: unlike via Track actions sheet; sort (display-only, no save-order) and inline search (≥8 tracks) preserved through Edit sheet; reordering is not available for Liked (existing `isSpecial` rule).

### 7.5 Content substitution table (mockup → real Elara)

| Mockup element | Real Elara source |
|---|---|
| Listen Now / Explore / Library / Search titles | literal screen titles |
| Top Picks cards (Low Tide Radio, etc.) | `featuredPlaylists: BrowseTile`; overline = "Featured playlist/album"; footer = `title` + `subtitle`; tap opens browse playlist |
| Recently Played tiles | `recentlyPlayed` (or `trendingTracks` fallback titled "Quick Picks") |
| Song list title "New This Week" | `browsePlaylist.playlist.title` (or user playlist name / "Liked Songs" / album name / list title) |
| Song list "+ Add" | existing save-browse-playlist action, label "Saved" when done; user playlist pill = "Edit" |
| Song row "+" | opens Track actions sheet (like, add to playlist/queue, download, share, go to artist/album, remove where applicable) |
| Artist name "Marlo Finch", hero art | clicked/derived artist's name; first relevant track `albumArt` as hero |
| Artist "12 FEB 2026" overline | literal "ALBUM" (no release dates exist) + largest real album group name + "N songs" |
| Artist album "+ Add" | like all unliked tracks of that album → "Added" when all liked |
| Artist Top Songs / See all | derived artist pool top 5 / all |
| Library Playlists/Artists/Albums/Songs | real library pool derivations (§7.1) |
| Library Recently Added | §7.1 real downloads+likes (or playlists) |
| Now Playing / Up Next track/art | `currentTrack` / `queue` + real artwork and backdrop |
| Now Playing times 1:24 / -2:18 | live elapsed / remaining from existing position & duration |
| Lyrics/Speaker/Up Next | real lyrics, playback sheet, real queue/suggestions |

---

## 8. Feature preservation matrix

| Existing feature | New home / behaviour |
|---|---|
| Home featured playlists / charts / new releases / new songs / trending songs / throwback / trending searches / YouTube top & hip-hop / most played / categories | Home = Top Picks + Recently Played; everything else in Explore with the same ViewModel flows and callbacks |
| Home pull-to-refresh, connecting, load error + retry | Preserved on Home and Explore (same callbacks; restyled error panel and pull indicator) |
| Navigation (current 3 tabs Home/Library/Search + new Explore) | New 4-tab bar (Home, Explore, Library, Search) with exact mockup styling; detail screens keep shell; Stations never added |
| Mini player expand/play/next | Restyled mockup mini player; queue button removed from mini (queue via Now Playing → Up Next) |
| Now Playing expand/collapse, play/pause, prev/next, seek/scrub, elapsed/remaining | Exact mockup layout; drag/swipe-down collapse added; existing callbacks |
| Shuffle / repeat toggles (old player & queue header) | Playback ("Speaker") sheet rows; same `toggleShuffle`/`cycleRepeat` |
| Sleep timer (Off, 5, 15, 30, 45, 60 min) | Playback sheet → inline options including the existing 5-minute choice; same timer calls |
| Like / unlike | Now Playing header heart is replaced by mockup layout → Like/Unlike in Playback sheet + Track actions sheet + PlaylistDetail/Liked context |
| Add to playlist / add to queue / play next / share / remove download | Track actions sheet for rows; Playback sheet for current track (Add to playlist, Add to queue, Play next, Share, download states); Track actions sheet additionally offers Go to artist/album |
| Download / remove download / 1.21 download progress | Downloads rows + Track actions sheet row + Song row inline progress (row grows 72 dp while downloading) + Now Playing download row (only while downloading) + Downloads screen active panel; `DownloadProgressFormat` labels/fractions unchanged |
| Synced lyrics (auto-follow, tap-to-seek, scroll back, loading/empty) | Lyrics mode replaces artwork stage; existing lyric logic/components restyled; bottom "Lyrics" |
| Live visualizer bars | Playback sheet "Visualizer" toggle (default Off for mockup fidelity; existing bars recoloured white when On) |
| Queue: jump, reorder, remove, clear upcoming, similar suggestions with play-next/add-to-queue | Up Next overlay: row tap jump, drag reorder, swipe-left remove, "Clear" text action, Suggested list with two trailing icon actions, empty state |
| Playlist create / rename / delete / sort / save order / reorder / download all / inline search (≥8 tracks) / remove track | Library→Playlists and Playlist detail + Edit sheet: Sort options exactly `PlaylistSort` labels; "Save this order" for user playlists after non-custom sort; Reorder only when query blank + Custom order; Rename/Delete user playlists only; Download all both; existing methods, copy and dialogs |
| Browse playlist save to library | Song list "+ Add" → "Saved" pill; existing title-match saved-state derivation + save call |
| Liked Songs | Pinned in Library→Playlists; `liked` route in Song-list layout; Edit pill offers Sort (display-only, no Save order) + Download all; inline search at ≥8 tracks; unlike via row actions; no reorder (existing rule) |
| Downloads screen (active Downloading rows, summaryLabel + storage bar, PlayShuffleRow, rows with More/Delete, empty state) | Restyled Downloads route; exact existing structure/copy/callbacks; PlayShuffleRow stays on Downloads only; no invented pause/resume/Clear-completed |
| Search field, isConnecting spinner, history + Clear, browse category pills, results, AUTO source label, empty state | Restyled Search; source shown appended to subtitle when AUTO; existing search callbacks |
| Playback error message | Small white-on-dark pill below transport in Now Playing; existing error state |
| Source switching, Data Saver, backup/restore, diagnostics log | Settings hub row "Music source & backup" → restyled existing **"Music Source"** dialog (Done button, restore confirmation, diagnostics log/copy, file pickers); Player settings Data Saver; all logic/copy unchanged |
| Theme (system/light/dark), speed modes, autoplay, smart shuffle, fade-out/crossfade, equalizer | Restyled Player settings; existing prefs/flows/strings unchanged; new theme resolves light/dark tokens |
| Listening stats (2 cards: Listened, Unique songs + explanation) | Restyled route inside shell; same two cards, values, explanation copy |
| Elara Wrapped (current month only, top songs, share text, empty state) | Restyled route inside shell; share action in header; same data/copy; no month selector added |
| App updates (status/check/download in Player settings UPDATES card, `UpdateReadyDialog` Install/Later, install) | Restyled `UpdateReadyDialog` + Player settings UPDATES section; same UpdateManager states/callbacks; `updateStatusText` untouched; no new update banner |
| Spotify import, backup restore file pickers, text input dialogs | Restyled dialogs/sheets; same flows |
| Edge-to-edge/system bars | New bar colours; white icons + subtle top scrim in player overlays; restored on exit |
| Stations (mockup tab) | **Omitted by requirement.** |

---

## 9. States and accessibility

- **Loading / empty / error** for every new derived list: skeleton lines in `pillFill` only while the source is connecting; otherwise honest empty helper text (`rowSubtitle`, start 20 dp, 16 dp vertical padding). No fake items.
- **Accessibility:**
  - Every interactive target ≥ 48 dp (nav slots ≥ 52 dp tall, mini controls 48 dp, row actions 44–48 dp, artist play 44 dp visual with 48 dp touch; transport 64 dp). Text-only sections must not clip at font scale 1.3: rows use `heightIn(min = …)` rather than fixed `height` for text-containing containers except fixed-height chrome (mini player, nav, icon buttons); row titles/subtitles maxLines 1 with ellipsis; large titles and section headings wrap if needed.
  - Contrast: primary `#0B0B0F` on `#FFFFFF` / `#EFEFF2`; secondary `#6B6B73` on `#FFFFFF` (≈5.3:1); accent `#5B3DF5` on `#EFEFF2` (≥4.5:1); dark `#F5F5F7` on `#000000` / `#222226`; accent `#9B87FF` on `#222226`; white on accent for play icons (decorative) and accent-filled buttons (white on #5B3DF5 is 5.9:1; white on #9B87FF is ~2.4:1 — avoid white text on dark-theme accent; use accent only for icons or use `accentSoft` pills with accent text. Where a filled accent button is needed in dark theme, keep white label only if contrast is adjusted/acceptable for large/bold UI controls; prefer text-only accent actions and `pillFill` pills).
  - Content descriptions: all icon-only buttons (profile, play/pause, next, prev, back, chevrons decorative null with row clickable onRowClick label, trailing "+" = "Track options for {title}", artist play = "Play {artist} top songs", queue drag = custom actions). State descriptions for like ("Like"/"Unlike"), download states, selected tabs (`selected`), progress bars (`progressBarRangeInfo`).
  - `Modifier.testTag` on key nodes for UI/unit checks where practical (tab_*, mini_player, top_pick_card, song_row, artist_play, up_next_row, etc.).
  - **Lazy list keys:** every LazyColumn/LazyRow that can contain duplicate ids (browse/playlist/album/search/downloads/queue/suggested/lyrics-segments/searched history) must derive keys with `LazyKeys.withOccurrence(list) { it.id }` (or `{ it }` for strings), preserving the existing duplicate-key protection.
  - RTL: use `start`/`end` and `Arrangement`/`Alignment` logical APIs; icons that indicate direction (Back chevron) should auto-mirror; playback transport keeps media semantics (next = forward in playback order, use `autoMirror = false` for LTR-style media icons or mirror per platform convention).
  - Reduced motion: honor system animator duration scale; animations become instant while state changes remain.

---

## 10. Architecture and file plan (for the implementation plan)

- **Theme:** replace `ui/theme/Color.kt`/`Palette.kt`/`Theme.kt`/`Type.kt`/`Brushes.kt` with new `ElaraPalette`/`ElaraColors`/`ElaraTheme`/`ElaraType`; keep existing `ArtworkColors.kt` extraction logic (UI-side), `ContrastMath.kt`, and `LazyKeys.kt`; add `PlayerBackdrop.kt`; keep/adjust `Motion.kt`; delete unused Aura colour/palette aliases (and the old category-gradient card helper) so no screen can accidentally keep Aura styling. Update `MainActivity.kt` import and theme call `AuraSonicTheme` → `ElaraTheme` (only system wiring; no status-bar/behaviour change).
- **New shared components (`ui/components/` or `ui/elara/`):** `ElaraIcons` (custom vector icons), `ElaraBottomBar`, `ElaraMiniPlayer`, `ElaraRow` (artwork+title+subtitle+trailing slot+downloading state), `ElaraPill`, `ElaraCoverCard` (Top Picks card), `ElaraTile`, `ElaraHeader` (large + compact), `ElaraSheet`, `ElaraDialog`, `ElaraTrackActionsSheet`, `ElaraSwitch`, `ElaraSlider`, `ElaraSegmented`, `ElaraProgressBar`.
- **Screens:** rewrite `HomeScreen` (Listen Now), new `ExploreScreen`, rewrite `SearchScreen`, `LibraryScreen` (menu + Recently Added), new `LibraryListsScreen`s, new `ArtistScreen`, generic `TrackListScreen`, rewrite `BrowsePlaylistScreen` and `PlaylistDetailScreen` onto shared Song-list scaffold, new `SettingsHubScreen`, restyle `DownloadsScreen`, `PlayerSettingsScreen`, `ListeningStatsScreen`, `WrappedScreen`, dialogs (`SourceSettingsDialog`, `PlaylistDialogs`, `ImportSpotifyDialog`, `AddToPlaylistDialog`, `UpdateReadyDialog`, `SleepTimerDialog` etc. via shared dialog tokens).
- **Player:** rewrite `FullScreenPlayer` visual tree into `NowPlayingScreen` + `LyricsStage` (reuse lyric logic and `LyricsStyle` constants) + `PlaybackSheet` + `UpNextScreen` (replacing `QueueDrawer` visuals, keeping queue logic/callbacks); player state/back layering remains in `MainScaffold`/VM as today. Remove/replace `FloatingPlayer`, old `AuraRow`, `Aura*` components; restyle `PlayShuffleRow` (now used only by Downloads); delete dead files once unused (avoid leaving duplicate visual systems).
- **MainScaffold:** new 4-tab chrome, custom bottom bar + mini player, detail-route shell wrapping, owner-tab state, new routes (`explore`, `artist/{name}`, `track_list/...`, `library/*`, `liked`, `settings`), removal of any Stations references, callbacks for artist navigation from player/detail, seed track for Artist. Keep existing navigation/expanded player/queue state wiring intact.
- **UI-only derivations:** pure Kotlin helpers for pools/grouping/sorting (`ui/data/...`) with unit tests; no `MainViewModel` edits.
- **Resources:** vector drawables only if ImageVector code is impractical; prefer Compose `ImageVector`/Canvas paths to avoid Android resource churn. No new fonts. Strings mostly kept inline as today unless extracted to `strings.xml` for dialogs; do not rename user-facing copy except where the design specifies the few new labels ("Songs", "Artists", "Albums", "Playlists", "Recently Added", "Top Picks", "Explore", "Settings", "Playback", "Suggested", "Edit", "Albums" etc.).
- **Explicit non-touched:** `data/**`, `playback/**` (except UI bridge? do not touch), `network/**`, `download/**`, `update/**`, `MainViewModel.kt`, signing config, manifest, Gradle versioning (until release step).

---

## 11. Decisions made (please confirm or redirect)

1. **Four-tab shell:** Home, Explore, Library, Search; Stations removed entirely.
2. **Home keeps only the two pictured sections** (Top Picks, Recently Played). All other old Home discovery modules live in Explore.
3. **Off-mockup screens** (Explore, Search, Library sub-lists, Artist, Settings, Downloads, Stats, Wrapped, Player settings, dialogs) reuse the mockups' header, list-row, pill, and typography language; they are intentionally not over-designed.
4. **"Edit" on Library opens the Settings hub** (the same hub reached by the Home avatar). It replaces the old Library settings gear and keeps source/backup, player settings, downloads, stats and Wrapped discoverable. Library editing (playlists) stays inside Playlists/Playlist detail.
5. **Trailing "+" on song rows opens a Track actions sheet**, not a silent auto-like. That keeps Like/Unlike, playlists, queue, downloads, share, go-to-artist/album reachable in one tap everywhere while looking exactly like the mockup's plus glyph. Header "+ Add" keeps library-add semantics (browse playlist save; album card likes all album tracks).
6. **Off-mockup player controls live in the "Speaker" sheet** (shuffle, repeat, sleep timer, like, add to playlist, download, share, visualizer toggle, player settings). It is called "Playback" inside; the bottom label stays "Speaker" as pictured. Visible Now Playing stays strictly the mockup's title/artist/progress/times/transport/Lyrics-Speaker-Up Next.
7. **Play-all / shuffle rows removed from Song list/Album/Playlist headers** to match the mockup; playback starts from any row and global shuffle can be set in the Playback sheet (applies to context playback using existing logic). Both user playlists and Liked Songs get an **"Edit"** pill in the "+ Add" pill position; browse playlists keep "+ Add/Saved". The Edit sheet offers Sort (+ "Save this order" for user playlists after non-custom sort), Reorder (user playlists only, when search is blank and sort is Custom), Download all, Rename/Delete (user playlists only); search in playlist stays an inline box shown at ≥8 tracks as today. Liked Songs gets Sort + Download all only. Downloads keeps its own `PlayShuffleRow` (restyled).
8. **Artist data is derived client-side** from existing track pools; album overline says "ALBUM" (no fake release date); only non-blank albums are shown.
9. **Artist album "+ Add"** adds the album's unliked tracks to Liked Songs via existing like calls ("Added" when complete). No new save-album storage.
10. **Recently Added** = newest downloads then liked (reversed), falling back to user playlists, then a helper line. Deterministic given no timestamps.
11. **Up Next deviations for function:** "Clear" text action at the right of "Playing Next" (clears upcoming) and swipe-left remove on queue rows; drag handle, row tap jump, drag reorder stay. Suggested rows keep two trailing icons.
12. **"Visualizer" toggle** in Playback sheet defaults Off so the default player matches the mockup exactly; turning it on shows the existing reactive bars. No persisted pref.
13. **Download progress (1.21.0)** stays visible only while a download is active: row inline progress (row height 72 dp during download), Now Playing download row below artist, Downloads active panel, Track actions row. At rest every screen matches the mockup with no extra glyphs.
14. **Top Picks overline** uses "Featured playlist/Featured album" rather than copying the demo's "More from Marlo Finch" pattern; footer shows real `title` + `subtitle`.
15. **No `PRODUCT.md`/design-system doc added** beyond this spec; the mockups are the visual authority. (If the owner wants a lasting `DESIGN.md`, it can be generated after implementation.)
16. **Seek bar/progress and artwork** are interactive; mini player no longer shows a playback progress line; visualizer bars are hidden by default (see 12).
17. **Off-mockup screens keep existing behaviour verbatim** (styling only): Downloads keeps active `Downloading` rows, `summaryLabel` (test-pinned), storage bar, `PlayShuffleRow`, row More/Delete actions and "Nothing saved offline yet" empty copy; no pause/resume/Clear-completed controls are invented. Listening stats has its two cards + explanation. Wrapped is current-month only with its existing share recap. Updates remain `UpdateReadyDialog` plus the Player settings UPDATES card; no in-shell banner.
18. **Music Source dialog keeps its existing title "Music Source", Done button, flow states, restore confirmation and diagnostics log/copy; only tokens/layout change.**
19. **Test surface is intentionally adjusted:** `AuraPaletteTest` → `ElaraPaletteTest`; `ThemeContrastTest` and `LyricsStyleTest` updated to new tokens/constants; `HomeHeroTest` and `CategoryGradientsTest` deleted with their dead helpers (featured hero split and gradient category cards no longer exist); `DownloadsSummaryLabelTest`, `UpdateStatusTextTest`, `PlaylistOrderingTest`, `ArtworkColorsTest`, `LazyKeysTest`, `HomeRefreshPolicyTest` and all data/playback tests stay untouched. New pure tests cover library/artist/album/recent derivations and backdrop fallback stops.

Open questions for the owner (non-blocking; defaults above will be used unless changed):
- Is decision 5 (trailing "+" = track actions sheet) acceptable, or should single tap directly like/add and downloads live only behind long-press?
- Is decision 7 (no visible play-all/shuffle on Song list headers) acceptable, or should a small additional control be allowed there?
- Should Up Next keep a visible "Clear" label (default yes) or hide clear behind the Edit/overflow of suggested rows?
- Any preference for Settings hub naming ("Settings" vs "You") when opened from avatar vs Edit?

---

## 12. Verification plan

No emulator/device is attached in this environment; verification combines automated gate, review, and a device checklist.

1. **Unit tests:**
   - **Keep untouched:** `DownloadsSummaryLabelTest`, `UpdateStatusTextTest`, `PlaylistOrderingTest`, `ArtworkColorsTest`, `LazyKeysTest`, `HomeRefreshPolicyTest`, and every test under `data/` / non-UI packages (no backend or VM tests added/changed).
   - **Update/replace:** `AuraPaletteTest` → `ElaraPaletteTest` pinning the light/dark token tables and fallback backdrop stops; `ThemeContrastTest` rewritten for the new text/pill accent pairs using the existing `ContrastMath`; `LyricsStyleTest` updated to the new `LyricsStyle` constants (active white 100% / inactive white 55% over the darkened stage; enforce contrast thresholds).
   - **Delete with dead helpers:** `HomeHeroTest` (featured hero split removed; Top Picks shows all tiles) and `CategoryGradientsTest` (gradient category cards replaced by category pills).
   - **Add:** pure UI derivation tests (`ElaraDerivationsTest` / `PlayerBackdropTest`): library pool ordering/dedupe, artist grouping (case-insensitive, blank → "Unknown artist", alphabetical), album grouping ("Singles" fallback, largest-album selection for Artist), Recently Added ordering + playlist fallback, Top Picks all-tiles rule, and Up Next vs Now Playing fallback gradient stops.
2. **Build gate:** `$env:JAVA_HOME="D:\Tools\jdk-21"`; `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug` and `:app:verifyReleaseDex` (existing gates). Verify release APK version still 1.21.0 until the release step; version bump to 1.22.0 / versionCode 29 happens after approval and review as its own release commit.
3. **Design/code review checklist:**
   - grep confirms no remaining `Aura` colour/palette/component imports in compiled UI; no Stations strings/tabs/routes; no edits outside allowed paths (`git diff --stat main...HEAD`); `MainViewModel.kt`, non-UI dirs, manifest and Gradle version untouched.
   - All mockup measurements implemented: header, cards, tiles, rows, mini/nav chrome, Now Playing, Up Next, both themes; dark tokens correct; Now Playing and Up Next gradients/fallbacks are separate recipes matching measured stops.
   - Feature matrix (§8) checked item by item against code and callbacks, including: Downloads keeps `summaryLabel`, storage bar, `PlayShuffleRow`, More/Delete and exact empty copy; Music Source dialog still says "Music Source"/"Done" with its restore confirmation; Listening stats has two cards; Wrapped is current month only; only `UpdateReadyDialog` + Player settings UPDATES handle updates; sleep timer includes 5 minutes; Playback sheet has Add to queue/Play next and Failed download Retry; Liked search (≥8) and sort preserved; user playlist Save-this-order preserved.
   - Every Lazy list of tracks/queue/search/lyrics/history/downloads uses `LazyKeys.withOccurrence` (no duplicate-key crash).
   - Accessibility audit: touch targets, content descriptions, contrast, font scale 1.3, keyboard/IME search, Back handling (queue → lyrics → player → shell), no hardcoded mockup content.
   - Every `MainViewModel` action previously reachable is reachable now via UI (navigation reachability test by code inspection).
4. **Device manual checklist for owner after APK install (light + dark):**
   - Home/Explore/Library/Search tabs and nav active states; mini player play/pause/next/expand; no Stations.
   - Top Picks & Recently tiles open/play; See all; pull-to-refresh; airplane-mode error + Retry.
   - Song list Back/+Add→Saved; row play; artist link; "+" sheet all actions including download (Downloading/Failed Retry/Remove) and completion; user Playlist Edit (sort, Save this order, reorder only with blank search+Custom order, download all, rename, delete); Liked Songs Edit (sort display-only + download all), inline search at ≥8 tracks, unlike.
   - Artist from song/Now Playing/Library Artists; hero play; album card open and +Add; Top Songs See all.
   - Search typing, `isConnecting` spinner, IME search, history clear, browse pill, AUTO source label, empty results, row "+" sheet.
   - Now Playing: handle/swipe collapse, scrub, prev/pause/next, times, lyrics sync + tap seek + no-lyrics, Speaker sheet (shuffle, repeat, sleep timer incl. 5 min, like, add to playlist, add to queue, play next, download states incl. failed Retry/remove, share, visualizer default off, player settings), Up Next (jump, drag reorder, swipe remove, Clear, Suggested icons, empty state), playback error if reproducible, system bar legibility.
   - Library Edit/Settings hub → Music source & backup (Music Source dialog, Done, source switch, data saver, backup/restore including restore confirmation, diagnostics load/copy), Downloads (active Downloading rows, summary label + storage bar, PlayShuffleRow play/shuffle, More/Delete, exact empty copy), Listening stats (two cards + explanation), Wrapped (current month + share + empty), Player settings (theme light/dark/system, speed, autoplay, smart shuffle, fade, equalizer, UPDATES status/check + ready dialog), Spotify import states, dialogs in both themes.
   - Visual spot-check against all 12 PNGs side by side at 390×844; report any ≥4 dp or colour mismatch.

---

## 13. Explicitly out of scope

- Any backend/API/data/playback/download/updater/signing changes; adding Stations or new data sources; persisting new settings (e.g. per-album saved state, visualizer pref); changing the 1.21.0 download engine or update endpoints.
- New fonts or illustration assets (real album art and generated palette fills are used; mockup illustration artwork is not shipped).
- Release version bump/changelog/tag/APK publication (separate step after approval + implementation + review; proposed 1.22.0 / versionCode 29).
- Reworking app icon/branding/splash (outside mockups).
