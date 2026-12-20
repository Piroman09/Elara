# Aura Apple Music Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace Elara's black-and-violet, dark-only UI with the approved light "Aura" Apple Music-inspired design across every screen, without changing playback, persistence, data models or features.

**Architecture:** Token-first Compose redesign. `ui/theme` owns the light colour scheme, Inter typography, brushes and artwork-derived colours; `ui/components` owns the shared primitives (ambient background, glass modifier, large title, section header, category grid, pill button); screens are restyled one per task against those primitives. Pure logic (hero split, category gradient index, palette mapping, contrast) is unit-tested on the JVM; UI is verified by compile, the full unit suite and the final APK build.

**Tech Stack:** Kotlin, Jetpack Compose (BOM 2026.06.01), Material3, Navigation Compose, Coil 2.5.0, material-icons-extended, `androidx.palette:palette-ktx:1.0.0` (added in Task 3), Gradle, JUnit4.

**Spec:** [`docs/superpowers/specs/2026-12-19-aura-apple-music-redesign.md`](../specs/2026-12-19-aura-apple-music-redesign.md) — read it with this plan; it is the source for every visual value. Mockup: [`docs/superpowers/specs/2026-12-19-aura-mockup.html`](../specs/2026-12-19-aura-mockup.html).

---

## Global Constraints

- Work in `D:\opencode\music-app\COPYaesthetic-spotify` on `main`. Do not touch files from the paused web work (`web-redesign-wip`).
- `minSdk 26`, `targetSdk 34`, `compileSdk 36`; Compose BOM `2026.06.01`; Coil `2.5.0`; `material-icons-extended` stays.
- **Light-only this pass.** No dark colour scheme, no `isSystemInDarkTheme()` branch.
- **No playback, persistence or data-model edits.** Nothing in `data/`, `playback/`, `MainViewModel` behaviour changes. UI callbacks already exist and are reused.
- **No new features.** No volume slider, no output/casting button, no "See All". Sleep timer, Player settings and all track context-menu items stay, moved into the player's ⋯ menu. Every queue-drawer section and action stays.
- **No new navigation routes.** Hero uses `loadBrowsePlaylist(tile)` + `onOpenBrowse()`; category tiles use the existing `onOpenCategory` / `setSearchQuery`; Search categories use `setSearchQuery`.
- **No backdrop blur.** Glass = translucent white fill + 1 dp hairline + soft shadow (`Modifier.auraGlass`). Decorative ambient blobs may use `Modifier.blur(48.dp)` only on `Build.VERSION.SDK_INT >= 31`.
- **No main-thread I/O.** Palette extraction runs on `Dispatchers.IO`, reuses Coil's cache and an `LruCache` of 24.
- **Keep all 250 existing unit tests green** and every new test green. `verifyReleaseDex` must pass at release.
- **Status bars:** normal screens = `AuraBg` + dark icons; full-screen player = dark bar colour + light icons, restored on dispose.
- **Windows commands** run in PowerShell from the repo root. `JAVA_HOME=D:\Tools\jdk-21` is set in this environment.
- **Commit after every task.** Messages are given per task.

### Build / test commands used below

```powershell
# compile only (fast feedback)
.\gradlew.bat --console=plain :app:compileDebugKotlin
# one test class
.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.ThemeContrastTest"
# everything (release gate) — slow, ~11 min cold
.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug
```

---

## Review Focus

The five failure modes most likely to bite a real user that the tests below pin:

1. **Featured row empty / one item / many** — hero must disappear when empty, must not duplicate the first playlist in the shelf, and the shelf must hide when nothing is left. Test: `HomeHeroTest` (Task 5).
2. **Artwork with no usable swatch (null URL, load failure, Palette returns no swatches)** — player must fall back to the brand gradient, never crash or stay blank. Test: `ArtworkColorsTest` (Task 3).
3. **Very light extracted artwork colours** — the player's bottom gradient must stay dark enough for white text. Test: `ArtworkColorsTest` (Task 3).
4. **Empty, very long or non-ASCII category names** — gradient index must stay in range and be stable across recompositions. Test: `CategoryGradientsTest` (Task 2).
5. **Accent text readability on white** — small coral text must meet 4.5:1; primary/secondary text must meet AA/AAA. Test: `ThemeContrastTest` (Task 1).

Manual checks (no emulator in this project) are listed in each UI task and again in Task 15.

---

## File Map

| File | Responsibility | Action |
|---|---|---|
| `app/src/main/kotlin/com/piroman/elara/ui/theme/Color.kt` | All colour tokens | Rewrite (Task 1) |
| `app/src/main/kotlin/com/piroman/elara/ui/theme/Type.kt` | Inter family, M3 Typography, `AuraType` | Rewrite (Task 1) |
| `app/src/main/kotlin/com/piroman/elara/ui/theme/Theme.kt` | Light scheme + bar appearance | Rewrite (Task 1) |
| `app/src/main/res/values/colors.xml`, `themes.xml` | Splash/window background, `aura_bg` | Modify (Task 1) |
| `app/src/main/res/font/inter_*.ttf`, `assets/licenses/inter-OFL.txt` | Bundled Inter weights + licence | Create (Task 1) |
| `app/src/main/kotlin/com/piroman/elara/ui/theme/Brushes.kt` | Playlist/category gradients + `categoryGradientIndex` | Modify (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/theme/ArtworkColors.kt` | Palette → player colours, cached composable | Create (Task 3) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraAmbientBackground.kt` | Static ambient wash | Create (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraGlass.kt` | `Modifier.auraGlass` | Create (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraLargeTitle.kt` | Eyebrow + large title + trailing slot | Create (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraPillButton.kt` | Play/Shuffle pill buttons | Create (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/CategoryGrid.kt` | 2-column gradient category grid | Create (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraRow.kt` | Shared list row (leading/artwork, title, subtitle, extra line, trailing, hairline) | Create (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraSearchField.kt` | 48/44 dp `AuraField` search field over `BasicTextField` | Create (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraSectionHeader.kt` | Renamed/re-styled SectionHeading + EqualizerBars | Rename + modify (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/TrackArtwork.kt` | Light fallback gradient | Modify (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/HomeCategories.kt` | Shared `HomeCategories` list moved out of Home | Create (Task 2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/MainScaffold.kt` | Nav bar + player layer | Modify (Task 4) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/FloatingPlayer.kt` | Glass mini player | Modify (Task 4) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/HomeScreen.kt` | Hero + Aura shelves | Modify (Tasks 5, 6) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/SearchScreen.kt` | Aura search + shared `SearchTrackItem` row | Modify (Task 7) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/LibraryScreen.kt` | Pinned cards, Wrapped banner, playlist rows | Modify (Task 8) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt` | Artwork gradient player, glass transport, ⋯ menu | Modify (Task 9) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/TrackContextMenu.kt` | Extract `TrackContextMenuItems` for player menu | Modify (Task 9, restyle Task 14) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/QueueDrawer.kt` | Glass sheet, same sections | Modify (Task 10) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/PlaylistDetailScreen.kt`, `BrowsePlaylistScreen.kt`, `components/PlayShuffleRow.kt` | Detail headers + pill buttons | Modify (Task 11) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/DownloadsScreen.kt`, `PlayerSettingsScreen.kt` | Large titles, cards, segmented control | Modify (Task 12) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/ListeningStatsScreen.kt`, `WrappedScreen.kt` | Stats cards, Wrapped gradient moment | Modify (Task 13) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/PlaylistDialogs.kt`, `ImportSpotifyDialog.kt`, `SourceSettingsDialog.kt`, `DownloadButton.kt` | White dialogs/menus, light-default icons | Modify (Task 14) |
| `app/build.gradle` | Palette dependency, version 1.18.0 (25) + changelog | Modify (Tasks 3, 15) |
| `.workbuddy-ai/memory/MEMORY.md` (and `issues-and-gotchas.md` if it repeats the dark-only rule) | Theme rule update — **untracked tooling state, never committed** | Modify (Task 1; verified Task 15) |

---

### Task 1: Aura theme foundation (tokens, Inter, light scheme)

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/theme/Color.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/theme/Type.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/theme/Theme.kt`
- Modify: `app/src/main/res/values/colors.xml`, `app/src/main/res/values/themes.xml`
- Create: `app/src/main/res/font/inter_regular.ttf`, `inter_medium.ttf`, `inter_semibold.ttf`, `inter_bold.ttf`, `inter_extrabold.ttf`, `app/src/main/assets/licenses/inter-OFL.txt`
- Mechanical rename in every `.kt` under `ui/` except `Color.kt` (old accent tokens)
- Modify (untracked tooling state, **not committed**): `.workbuddy-ai/memory/MEMORY.md`, and `.workbuddy-ai/memory/issues-and-gotchas.md` if it repeats the old dark-only/violet rule
- Test: `app/src/test/kotlin/com/piroman/elara/ui/theme/ThemeContrastTest.kt`

**Interfaces:**
- Consumes: existing `AuraSonicTheme { ... }` entry point used by `MainActivity`.
- Produces: token names from spec §7.1 (e.g. `AuraAccent`, `AuraAccentText`, `AuraAccentSoft`, `AuraOnAccent`, `AuraOnArtPrimary`, `AuraOnArtSecondary`, `AuraGlassBorder`, `AuraShadow`, `AuraAmbientCoral/Rose/Violet/Lavender/Sky/Mint/Warm`), `InterFontFamily`, `Typography`, `AuraType.LargeTitle/Eyebrow/Duration`, `AuraSonicTheme`.

- [ ] **Step 1: Write the failing contrast test**

Create `app/src/test/kotlin/com/piroman/elara/ui/theme/ThemeContrastTest.kt`:

```kotlin
package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeContrastTest {
    private fun channel(v: Float): Double {
        val d = v.toDouble()
        return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(c: Color): Double =
        0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    @Test
    fun `primary text passes AAA on surface`() {
        assertTrue(ratio(AuraTextPrimary, AuraSurface) >= 7.0)
    }

    @Test
    fun `small accent text passes AA on surface`() {
        assertTrue(ratio(AuraAccentText, AuraSurface) >= 4.5)
    }

    @Test
    fun `secondary text passes AA on surface`() {
        assertTrue(ratio(AuraTextSecondary, AuraSurface) >= 4.5)
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.ThemeContrastTest"`
Expected: FAIL — unresolved references `AuraAccentText`, `AuraTextPrimary` etc. do not exist yet.

- [ ] **Step 3: Download and install Inter 4.1 static weights + licence**

```powershell
$zip = "C:\Users\umang\AppData\Local\Temp\opencode\inter-4.1\Inter-4.1.zip"
if (-not (Test-Path $zip)) {
    New-Item -ItemType Directory -Force -Path (Split-Path $zip) | Out-Null
    Invoke-WebRequest -Uri "https://github.com/rsms/inter/releases/download/v4.1/Inter-4.1.zip" -OutFile $zip
}
$dir = "C:\Users\umang\AppData\Local\Temp\opencode\inter-4.1\extracted"
if (Test-Path $dir) { Remove-Item $dir -Recurse -Force }
Expand-Archive $zip $dir
New-Item -ItemType Directory -Force -Path "app/src/main/res/font" | Out-Null
New-Item -ItemType Directory -Force -Path "app/src/main/assets/licenses" | Out-Null
Copy-Item "$dir/extras/ttf/Inter-Regular.ttf"    "app/src/main/res/font/inter_regular.ttf"
Copy-Item "$dir/extras/ttf/Inter-Medium.ttf"     "app/src/main/res/font/inter_medium.ttf"
Copy-Item "$dir/extras/ttf/Inter-SemiBold.ttf"   "app/src/main/res/font/inter_semibold.ttf"
Copy-Item "$dir/extras/ttf/Inter-Bold.ttf"       "app/src/main/res/font/inter_bold.ttf"
Copy-Item "$dir/extras/ttf/Inter-ExtraBold.ttf"  "app/src/main/res/font/inter_extrabold.ttf"
Copy-Item "$dir/LICENSE.txt"                     "app/src/main/assets/licenses/inter-OFL.txt"
```

Resource names must be lowercase (as above).

- [ ] **Step 4: Rewrite `Color.kt` using the spec §7.1 tables verbatim**

Replace the file content with the tokens from spec §7.1, in these groups, keeping KDoc on each token: accent (`AuraAccent #FA2D48`, `AuraAccentPressed #E11D3F`, `AuraAccentText #C81E38`, `AuraAccentSoft #FFE8EC`, `AuraOnAccent #FFFFFF`); canvas/surfaces (`AuraBg #FDFBF8`, `AuraScaffoldSurface #FDFBF8`, `AuraSurface #FFFFFF`, `AuraContainer #F4F0F6`, `AuraOutline #E8E2EE`, `AuraField #F2EEF5`, `AuraMenu #FFFFFF`, `AuraPlayerSurface #E6FFFFFF`); text (`AuraTextPrimary #1B1626`, `AuraTextSecondary #6F6A7A`, `AuraTextTertiary #9B95A5`, `AuraOnArtPrimary #FFFFFF`, `AuraOnArtSecondary #CCFFFFFF`); semantic (`AuraSuccess #15803D`, `AuraError #D92D20`, `AuraDownload #059669`, `AuraWarning #B45309`, `SpotifyBrand #1DB954`); glass/shadow (`AuraCard #CCFFFFFF`, `AuraCardStrong #E6FFFFFF`, `AuraCardBorder #1A1B1626`, `AuraCardSubtle #66FFFFFF`, `AuraGlassBorder #66FFFFFF`, `AuraShadow #1F1B1626`); ambient (`AuraAmbientCoral #FF9A7B`, `AuraAmbientRose #FF5F7E`, `AuraAmbientViolet #8B5CF6`, `AuraAmbientLavender #C4B5FD`, `AuraAmbientSky #7DD3FC`, `AuraAmbientMint #5EEAD4`, `AuraAmbientWarm #FFF3E9`). Delete `AuraPurple`, `AuraViolet`, `AuraLavender`, `AuraHomeGlow`. Do not define `AuraSurface` twice.

- [ ] **Step 5: Rewrite `Type.kt`**

```kotlin
val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)
```

Map the M3 slots from spec §7.2 with `fontFamily = InterFontFamily`: `displayLarge` 34sp/40sp W800 tracking −0.8sp; `headlineLarge` 28sp/34sp W700; `headlineMedium` 22sp/28sp W700 −0.4sp; `headlineSmall` 20sp/26sp W700; `titleLarge` 20sp/26sp W700; `titleMedium` 15sp/20sp W600; `titleSmall` 14sp/20sp W600; `bodyLarge` 16sp/24sp W400; `bodyMedium` 14sp/20sp W400; `bodySmall` 12sp/16sp W400; `labelLarge` 15sp/20sp W600; `labelMedium` 12sp/16sp W500; `labelSmall` 11sp/13sp W700 letterSpacing 1.2sp. Add `object AuraType` with `LargeTitle` (34/40 W800 −0.8sp), `Eyebrow` (11/13 W700 +1.2sp), `Duration` (12/16 W500 `fontFeatureSettings = "tnum"`), `PlayerTitle` (24/29 W800 −0.5sp), `SectionTitle` (22/28 W700 −0.4sp).

- [ ] **Step 6: Rewrite `Theme.kt`**

Replace `DarkColorScheme` with `LightColorScheme = lightColorScheme(...)`: `primary = AuraAccent`, `onPrimary = AuraOnAccent`, `secondary = AuraAccent`, `onSecondary = AuraOnAccent`, `tertiary = AuraAmbientViolet`, `onTertiary = Color.White`, `background = AuraBg`, `onBackground = AuraTextPrimary`, `surface = AuraSurface`, `onSurface = AuraTextPrimary`, `surfaceVariant = AuraContainer`, `onSurfaceVariant = AuraTextSecondary`, `primaryContainer = AuraAccentSoft`, `onPrimaryContainer = AuraAccentText`, `secondaryContainer = AuraAccentSoft`, `onSecondaryContainer = AuraAccentText`, `outline = AuraOutline`, `error = AuraError`, `onError = Color.White`, `surfaceTint = Color.Transparent`. In `AuraSonicTheme`: `window.statusBarColor = AuraBg.toArgb()`, `window.navigationBarColor = AuraBg.toArgb()`, `isAppearanceLightStatusBars = true`, `isAppearanceLightNavigationBars = true`. Pass `typography = Typography`.

- [ ] **Step 7: Update system XML**

`res/values/colors.xml`: `<color name="aura_bg">#FDFBF8</color>` (leave other entries). `res/values/themes.xml`:

```xml
<style name="Theme.AuraSonic" parent="android:Theme.Material.Light.NoActionBar">
    <item name="android:statusBarColor">@color/aura_bg</item>
    <item name="android:navigationBarColor">@color/aura_bg</item>
    <item name="android:windowBackground">@color/aura_bg</item>
    <item name="android:windowLightStatusBar">true</item>
</style>
```

- [ ] **Step 8: Mechanically rename old accent tokens in all other UI files**

```powershell
$files = Get-ChildItem "app/src/main/kotlin/com/piroman/elara/ui" -Recurse -Filter *.kt | Where-Object { $_.Name -ne "Color.kt" }
foreach ($f in $files) {
    $t = Get-Content -Raw $f.FullName
    $t = $t.Replace("AuraPurple", "AuraAccent").Replace("AuraViolet", "AuraAccent").Replace("AuraLavender", "AuraAmbientLavender").Replace("AuraHomeGlow", "AuraAmbientWarm")
    Set-Content -Path $f.FullName -Value $t -NoNewline
}
```

Then confirm none remain: `Get-ChildItem "app/src/main/kotlin/com/piroman/elara/ui" -Recurse -Filter *.kt | Select-String -Pattern "AuraPurple|AuraViolet|AuraLavender|AuraHomeGlow"` → expect no output. Fix any compile errors caused by duplicate/obsolete imports.

- [ ] **Step 9: Run the contrast test and compile**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.ThemeContrastTest" :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL; 3 tests pass. The app is now light with old layouts — expected intermediate state.

- [ ] **Step 10: Update repo memory (spec §10 phase 1; untracked, not committed)**

In `.workbuddy-ai/memory/MEMORY.md`, replace the old dark-only / violet-accent theme rule with: "Aura light theme: warm off-white canvas `#FDFBF8`, coral accent `#FA2D48` (`AuraAccentText #C81E38` for small text below 18 sp), Inter typography, ambient washes + artwork-derived player gradient, glass via `auraGlass` (no backdrop blur). Dark variant deferred." If `.workbuddy-ai/memory/issues-and-gotchas.md` repeats "dark-only" or "never tint surfaces violet", update it the same way (violet is ambient-only; surfaces are light). Do not `git add` `.workbuddy-ai` (it is tooling state, not repo content).

- [ ] **Step 11: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/theme app/src/main/res/values app/src/main/res/font app/src/main/assets/licenses app/src/main/kotlin/com/piroman/elara/ui app/src/test/kotlin/com/piroman/elara/ui/theme/ThemeContrastTest.kt
git commit -m "feat: add Aura light theme foundation with Inter and new tokens"
```

---

### Task 2: Shared Aura primitives

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraAmbientBackground.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraGlass.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraLargeTitle.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraPillButton.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/CategoryGrid.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraRow.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraSearchField.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/screens/HomeCategories.kt`
- Rename: `components/SectionHeading.kt` → `components/AuraSectionHeader.kt` (function `AuraSectionHeader`)
- Modify: `ui/theme/Brushes.kt`, `components/TrackArtwork.kt`
- Modify call sites: `HomeScreen.kt` (all `SectionHeading` uses + remove private `HomeCategories`), `LibraryScreen.kt` (one use)
- Test: `app/src/test/kotlin/com/piroman/elara/ui/theme/CategoryGradientsTest.kt`

**Interfaces:**
- Consumes: tokens and `Typography`/`AuraType` from Task 1.
- Produces:

```kotlin
@Composable fun AuraAmbientBackground(modifier: Modifier = Modifier, intensity: Float = 1f)

fun Modifier.auraGlass(shape: Shape, strong: Boolean = false, onArt: Boolean = false): Modifier

@Composable fun AuraLargeTitle(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    trailing: (@Composable () -> Unit)? = null,
)

@Composable fun AuraSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 14.dp,
    isPlaying: Boolean = false,
)

@Composable fun AuraPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = true,
)

@Composable fun CategoryGrid(
    names: List<String>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 2,
)

@Composable fun AuraRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    artworkUrl: String? = null,
    artworkSize: Dp = 44.dp,
    artworkCornerRadius: Dp = 8.dp,
    extraLine: String? = null,
    titleColor: Color = AuraTextPrimary,
    showDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
)

@Composable fun AuraSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    height: Dp = 48.dp,
    onSearch: () -> Unit = {},
)

internal val HomeCategories: List<String>   // the 8 existing names, same order

internal fun categoryGradientIndex(name: String, paletteSize: Int): Int

val AuraCategoryBrushes: List<Brush>        // 6 category gradients
val LikedSongsBrush: Brush                  // accent -> rose
val DownloadsBrush: Brush                   // mint -> sky
val PlaylistBrush: Brush                    // rose -> violet
```

- [ ] **Step 1: Write the failing category-index test**

Create `app/src/test/kotlin/com/piroman/elara/ui/theme/CategoryGradientsTest.kt`:

```kotlin
package com.piroman.elara.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryGradientsTest {
    @Test
    fun `same name maps to same index`() {
        assertEquals(categoryGradientIndex("Chill", 6), categoryGradientIndex("Chill", 6))
        assertEquals(categoryGradientIndex("Hip-Hop", 6), categoryGradientIndex("Hip-Hop", 6))
    }

    @Test
    fun `index stays in range for empty long and unicode names`() {
        val names = listOf("", "Sad Songs", "यह एक बहुत लंबा श्रेणी नाम है", "🎵🎶", "   ")
        names.forEach { name ->
            assertTrue(categoryGradientIndex(name, 6) in 0 until 6)
        }
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.CategoryGradientsTest"`
Expected: FAIL — `categoryGradientIndex` unresolved.

- [ ] **Step 3: Implement `categoryGradientIndex` and rewrite `Brushes.kt`**

`internal fun categoryGradientIndex(name: String, paletteSize: Int): Int = Math.floorMod(name.hashCode(), paletteSize)`.
`AuraCategoryBrushes` (6): linear gradients `AuraAccent → AuraAmbientRose`, `AuraAmbientViolet → AuraAmbientSky`, `AuraAmbientMint → AuraAmbientSky`, `AuraAmbientCoral → AuraAccent`, `AuraAmbientRose → AuraAmbientLavender`, `AuraAmbientLavender → AuraAmbientViolet`. `LikedSongsBrush = linearGradient(listOf(AuraAccent, AuraAmbientRose))`; `DownloadsBrush = linearGradient(listOf(AuraAmbientMint, AuraAmbientSky))`; `PlaylistBrush = linearGradient(listOf(AuraAmbientRose, AuraAmbientViolet))`. Keep them at top level in `ui.theme`.

- [ ] **Step 4: Create the primitives**

- `AuraAmbientBackground`: `Box(modifier.background(AuraBg))` containing a `Canvas`/blobs layer drawing four soft radial gradients — coral at top-left, violet at right, mint at bottom, warm cream centre — alpha multiplied by `intensity`. Static (no animation). Wrap the blob layer in `if (Build.VERSION.SDK_INT >= 31) Modifier.blur(48.dp) else Modifier`.
- `auraGlass`: `shadow(12.dp, shape, ambientColor = AuraShadow, spotColor = AuraShadow).clip(shape).background(if (strong) AuraCardStrong else AuraCard).border(1.dp, if (onArt) AuraGlassBorder else AuraCardBorder, shape)`. If `onArt`, fill is `Color.White.copy(alpha = 0.16f)` instead of `AuraCard`/`AuraCardStrong`.
- `AuraLargeTitle`: `Row(verticalAlignment = Bottom)` with `Column(weight 1f)` containing optional `eyebrow?.uppercase()` in `AuraType.Eyebrow` / `AuraTextSecondary`, then `title` in `AuraType.LargeTitle` / `AuraTextPrimary`, maxLines 1 ellipsis; optional `trailing` at the end.
- `AuraSectionHeader`: same `Row` + `AnimatedVisibility`/`EqualizerBars` structure as the old `SectionHeading`, but text uses `AuraType.SectionTitle` and `AuraTextPrimary`; equalizer `barColor = AuraAccent`. Keep `EqualizerBars` (signature unchanged) in this file. Delete `SectionHeading` and update all call sites + imports (`AuraSectionHeader`).
- `AuraPillButton`: 44 dp tall `Button`/`OutlinedButton` with `RoundedCornerShape(999.dp)`, `AuraType` label 15/600, optional 18 dp icon, `maxLines = 1`. Filled: `containerColor = AuraAccent`, `contentColor = AuraOnAccent`; outlined (`filled = false`): transparent container, 1 dp `AuraOutline` border, `contentColor = AuraTextPrimary`. Respect `enabled` via `ButtonDefaults`.
- Press feedback (spec §7.5): `AuraPillButton`, `AuraRow`, `CategoryGrid` tiles and `HomeHeroCard` scale to `0.97f` while pressed (`MutableInteractionSource` passed to the clickable/button, `collectIsPressedAsState()`, `animateFloatAsState(if (pressed) 0.97f else 1f, tween(Motion.Quick), label = "press")`, applied with `Modifier.graphicsLayer { scaleX = s; scaleY = s }`). Static otherwise — no new looping animations.
- `CategoryGrid`: `names.chunked(columns)` rows with `Arrangement.spacedBy(12.dp)`; each tile `Modifier.weight(1f).aspectRatio(2f).clip(RoundedCornerShape(16.dp)).background(AuraCategoryBrushes[categoryGradientIndex(name, AuraCategoryBrushes.size)])`, white title 16/700 over a bottom black scrim (vertical gradient transparent → 45% black), press scale `0.97f` and clickable calling `onOpen(name)`. Empty list renders nothing.
- `AuraRow`: `Column(Modifier.fillMaxWidth())` containing a `Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.combinedClickable(role = Role.Button, onClick = onClick, onLongClick = { onLongClick?.invoke() }) else Modifier).padding(vertical = 6.dp), verticalAlignment = CenterVertically)`. Inside: optional `leading`; if `artworkUrl != null` (or always when a row wants art) `TrackArtwork(url = artworkUrl, size = artworkSize, cornerRadius = artworkCornerRadius)` + 12 dp spacer; `Column(Modifier.weight(1f))` with title (`titleColor`, 15 sp / 20 sp, SemiBold, letterSpacing −0.1 sp, maxLines 1, ellipsis), subtitle (12 sp / 16 sp, `AuraTextSecondary`, maxLines 1, ellipsis), and optional `extraLine` (11 sp, `AuraTextTertiary`, maxLines 1); optional `trailing`. When `showDivider`, append a 1 dp `HorizontalDivider(color = AuraOutline)` inset `start = if (artworkUrl != null) artworkSize + 12.dp else 0.dp`. Rows that pass `leading` for their own artwork box get the same metrics; long-press is wired only when the caller passes `onLongClick`.
- `AuraSearchField`: `BasicTextField` (not M3 `TextField`, whose 56 dp minimum height cannot hit 48/44 dp). A 12 dp-radius `AuraField` container of the requested `height` with 12 dp horizontal padding, leading 20 dp `Icons.Default.Search` tinted `AuraTextSecondary`, 15 sp `AuraTextPrimary` text, placeholder `AuraTextTertiary`; when focused (`interactionSource.collectIsFocusedAsState()`), draw a 1 dp `AuraAccent` border; cursor `AuraAccent`; `KeyboardOptions(imeAction = ImeAction.Search)` + `KeyboardActions(onSearch = { onSearch() })`, single line.
- `HomeCategories.kt`: move the 8 names `"Romance", "Party", "Workout", "Chill", "Devotional", "Hip-Hop", "Retro", "Sad Songs"` unchanged; HomeScreen imports it.
- `TrackArtwork`: fallback brush becomes `linearGradient(listOf(AuraAccentSoft, AuraContainer))`; the music-note icon tint becomes `AuraTextSecondary` (was white 55%).

- [ ] **Step 5: Rename the section header file/function and update call sites**

```powershell
git mv app/src/main/kotlin/com/piroman/elara/ui/components/SectionHeading.kt app/src/main/kotlin/com/piroman/elara/ui/components/AuraSectionHeader.kt
Get-ChildItem "app/src/main/kotlin/com/piroman/elara/ui" -Recurse -Filter *.kt | ForEach-Object {
    $t = Get-Content -Raw $_.FullName
    if ($t.Contains("SectionHeading")) { Set-Content -Path $_.FullName -Value ($t.Replace("SectionHeading", "AuraSectionHeader")) -NoNewline }
}
```

This must leave `AuraSectionHeader` calls in Home and Library and the import updated. Do not run it twice.

- [ ] **Step 6: Run the test and compile**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.CategoryGradientsTest" :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL; 2 tests pass.

- [ ] **Step 7: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui app/src/test/kotlin/com/piroman/elara/ui/theme/CategoryGradientsTest.kt
git commit -m "feat: add shared Aura primitives and category gradients"
```

---

### Task 3: Artwork-derived player colours

**Files:**
- Modify: `app/build.gradle` (add `implementation 'androidx.palette:palette-ktx:1.0.0'` under image loading)
- Create: `app/src/main/kotlin/com/piroman/elara/ui/theme/ArtworkColors.kt`
- Test: `app/src/test/kotlin/com/piroman/elara/ui/theme/ArtworkColorsTest.kt`

**Interfaces:**
- Consumes: tokens from Task 1; Coil `imageLoader`; `androidx.palette.graphics.Palette`.
- Produces:

```kotlin
data class ArtworkColors(val top: Color, val bottom: Color, val accent: Color)

val FallbackArtworkColors: ArtworkColors   // top = AuraAmbientRose, accent = AuraAmbientViolet, bottom = Color(0xFF2C1B66) — the spec's rose → violet → deep plum

internal fun artworkColorsFromPalette(dominant: Color?, vibrant: Color?, muted: Color?): ArtworkColors
internal fun darkenForPlayer(color: Color): Color

@Composable fun rememberArtworkColors(url: String?): ArtworkColors
```

- [ ] **Step 1: Write the failing test**

Create `app/src/test/kotlin/com/piroman/elara/ui/theme/ArtworkColorsTest.kt`:

```kotlin
package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkColorsTest {
    @Test
    fun `all missing swatches use the brand fallback`() {
        assertEquals(FallbackArtworkColors, artworkColorsFromPalette(null, null, null))
    }

    @Test
    fun `vibrant wins then dominant then muted`() {
        val vibrant = Color(0xFFE11D48)
        val dominant = Color(0xFF2563EB)
        val muted = Color(0xFF059669)
        assertEquals(vibrant, artworkColorsFromPalette(dominant, vibrant, muted).top)
        assertEquals(dominant, artworkColorsFromPalette(dominant, null, muted).top)
        assertEquals(muted, artworkColorsFromPalette(null, null, muted).top)
    }

    @Test
    fun `accent comes from dominant when present`() {
        val dominant = Color(0xFF2563EB)
        val vibrant = Color(0xFFE11D48)
        assertEquals(dominant, artworkColorsFromPalette(dominant, vibrant, null).accent)
        assertEquals(vibrant, artworkColorsFromPalette(null, vibrant, null).accent)
    }

    @Test
    fun `player bottom stays dark for white text`() {
        assertTrue(darkenForPlayer(Color.White).luminance() <= 0.25f)
        assertTrue(darkenForPlayer(Color(0xFFFFFF00)).luminance() <= 0.25f)
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.ArtworkColorsTest"`
Expected: FAIL — `ArtworkColors`, `artworkColorsFromPalette`, `darkenForPlayer`, `FallbackArtworkColors` unresolved.

- [ ] **Step 3: Add the Palette dependency and implement `ArtworkColors.kt`**

Add the dependency. Pure functions: `artworkColorsFromPalette` picks `top = vibrant ?: dominant ?: muted ?: FallbackArtworkColors.top`, `accent = dominant ?: top`, `bottom = darkenForPlayer(top)`. When all three swatches are null it must return `FallbackArtworkColors` unchanged (short-circuit before deriving `bottom`). The player renders these as a 3-stop vertical gradient `top → accent → bottom`, so the fallback is exactly rose → violet → deep plum (spec §9). `darkenForPlayer`: `var c = lerp(color, Color.Black, 0.70f); repeat(3) { if (c.luminance() > 0.22f) c = lerp(c, Color.Black, 0.5f) }; return c`. Import `androidx.compose.ui.graphics.lerp` and `luminance`.

Composable: `produceState(initialValue = FallbackArtworkColors, key1 = url)`; if URL blank → fallback; else on `Dispatchers.IO`: check `LruCache<String, ArtworkColors>(24)`; on miss `context.imageLoader.execute(ImageRequest.Builder(context).data(url).allowHardware(false).build())`, take `(result as? SuccessResult)?.drawable?.toBitmap()`, build `Palette.from(bitmap).generate()`, map `getVibrantSwatch()`, `getDominantSwatch()`, `getMutedSwatch()` through `Color(swatch.rgb)` into `artworkColorsFromPalette`, cache and return. Any exception or null result returns `FallbackArtworkColors` (use `runCatching { ... }.getOrNull() ?: FallbackArtworkColors`). Use `androidx.core.graphics.drawable.toBitmap` (core-ktx already present).

- [ ] **Step 4: Run the test and compile**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.ArtworkColorsTest" :app:compileDebugKotlin`
Expected: BUILD SUCCESSFUL; 4 tests pass. No test touches Android framework classes (only Compose `Color`/`luminance`).

- [ ] **Step 5: Commit**

```powershell
git add app/build.gradle app/src/main/kotlin/com/piroman/elara/ui/theme/ArtworkColors.kt app/src/test/kotlin/com/piroman/elara/ui/theme/ArtworkColorsTest.kt
git commit -m "feat: derive player gradient colours from artwork with fallback"
```

---

### Task 4: Shell — glass nav bar and mini player

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/MainScaffold.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/FloatingPlayer.kt`

**Interfaces:**
- Consumes: `AuraAccent`, `AuraAccentSoft`, `AuraCardStrong`, `AuraOutline`, `AuraTextPrimary`, `AuraTextSecondary`, `auraGlass`, `AuraType`.
- Produces: `MainScaffold` and `FloatingPlayer` signatures unchanged; `FloatingPlayer` still receives `positionMs`/`durationMs` flows and keeps them in the leaf `ProgressBar`.

- [ ] **Step 1: Restyle the navigation bar in `MainScaffold.kt`**

The current `Screen` is `sealed class Screen(val route, val label, val icon: @Composable () -> Unit)` (MainScaffold.kt:56) and the only usage is `icon = screen.icon` at line ~175 plus the `NavigationBar` at lines ~159-183. Change the sealed class to icon pairs so the selected tab is filled and inactive tabs are outlined:

```kotlin
sealed class Screen(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
) {
    object Home : Screen("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    object Search : Screen("search", "Search", Icons.Filled.Search, Icons.Outlined.Search)
    object Library : Screen("library", "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic)
}
```

Keep `NavItems = listOf(Screen.Home, Screen.Search, Screen.Library)`. Replace the `NavigationBar` (M3's default is 80 dp and cannot be set to 64 dp) with a `Column` holding: (1) a 1 dp `AuraOutline` hairline (`Box(Modifier.fillMaxWidth().height(1.dp).background(AuraOutline))`), and (2) a `Row` with `Modifier.fillMaxWidth().background(AuraCard).windowInsetsPadding(WindowInsets.navigationBars).height(64.dp)` and `verticalAlignment = Alignment.CenterVertically`. Inside the Row call `NavigationBarItem` (it is a `RowScope` extension and weights itself) for each `NavItems` entry with the same `openTab(screen.route)` navigation and `selected` check as today:

- `icon = { Icon(imageVector = if (selected) screen.activeIcon else screen.inactiveIcon, contentDescription = null, modifier = Modifier.size(24.dp)) }`, `alwaysShowLabel = true`.
- `label = { Text(screen.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }`.
- `colors = NavigationBarItemDefaults.colors(selectedIconColor = AuraAccent, selectedTextColor = AuraAccent, unselectedIconColor = AuraTextSecondary, unselectedTextColor = AuraTextSecondary, indicatorColor = Color.Transparent)`.

Imports: `Icons.Outlined.Home/Search/LibraryMusic`, `WindowInsets`, `navigationBars`, `windowInsetsPadding`. Keep the `Scaffold` background (`MaterialTheme.colorScheme.background` → `AuraBg` from the theme), the tab navigation logic, player overlay, queue layering and animations untouched. The bar is `AuraCard` glass per spec §8.1, not `AuraCardStrong`.

- [ ] **Step 2: Restyle `FloatingPlayer.kt`**

Keep the signature and all callbacks (`onTogglePlay`, `onNext`, `onQueue`, `onExpand`). Change: margins `horizontal = 12.dp`, bottom `4.dp`; height 64 dp; `Modifier.auraGlass(RoundedCornerShape(20.dp), strong = true)` instead of `clip/background/border`; remove `PlayerSurface`/`PlayerBorder`; 48 dp artwork radius 10; title 14/600 `AuraTextPrimary`; artist 12 `AuraTextSecondary`; play/pause icon `AuraAccent`; next/queue icons `AuraTextSecondary`; progress bar 2 dp tall with `ProgressBrush = Brush.horizontalGradient(listOf(AuraAccent, AuraAmbientRose))` and a drawn track `AuraOutline.copy(alpha = 0.6f)`. Keep `ProgressBar` reading the flows inside `drawBehind` (no flow reads added in `MainScaffold`).

- [ ] **Step 3: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass. (This is the first full test run of the new theme; should take ~2 min incremental.)

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/components/MainScaffold.kt app/src/main/kotlin/com/piroman/elara/ui/components/FloatingPlayer.kt
git commit -m "feat: restyle shell navigation and mini player with Aura glass"
```

---

### Task 5: Home hero/shelf split (pure logic)

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/HomeScreen.kt`
- Test: `app/src/test/kotlin/com/piroman/elara/ui/screens/HomeHeroTest.kt`

**Interfaces:**
- Consumes: `MusicRepository.BrowseTile(id, title, subtitle, image, token, kind)`.
- Produces:

```kotlin
internal data class HomeHero(
    val hero: MusicRepository.BrowseTile?,
    val shelf: List<MusicRepository.BrowseTile>,
)

internal fun splitFeaturedForHero(featured: List<MusicRepository.BrowseTile>): HomeHero
```

- [ ] **Step 1: Write the failing test**

Create `app/src/test/kotlin/com/piroman/elara/ui/screens/HomeHeroTest.kt`:

```kotlin
package com.piroman.elara.ui.screens

import com.piroman.elara.data.repository.MusicRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeHeroTest {
    private fun tile(id: String) = MusicRepository.BrowseTile(
        id = id,
        title = "Title $id",
        subtitle = "Subtitle $id",
        image = "",
        token = "token-$id",
    )

    @Test
    fun `empty featured has no hero and no shelf`() {
        val result = splitFeaturedForHero(emptyList())
        assertNull(result.hero)
        assertEquals(emptyList<MusicRepository.BrowseTile>(), result.shelf)
    }

    @Test
    fun `single featured becomes the hero and leaves the shelf empty`() {
        val only = tile("a")
        val result = splitFeaturedForHero(listOf(only))
        assertEquals(only, result.hero)
        assertEquals(emptyList<MusicRepository.BrowseTile>(), result.shelf)
    }

    @Test
    fun `first featured is the hero and the rest keep their order in the shelf`() {
        val a = tile("a")
        val b = tile("b")
        val c = tile("c")
        val result = splitFeaturedForHero(listOf(a, b, c))
        assertEquals(a, result.hero)
        assertEquals(listOf(b, c), result.shelf)
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.screens.HomeHeroTest"`
Expected: FAIL — `HomeHero` / `splitFeaturedForHero` unresolved.

- [ ] **Step 3: Implement the split in `HomeScreen.kt`**

Add the data class and function exactly as in Interfaces above (`if (featured.isEmpty()) HomeHero(null, emptyList()) else HomeHero(featured.first(), featured.drop(1))`). Keep them top-level internal in `HomeScreen.kt`.

- [ ] **Step 4: Run the test**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.screens.HomeHeroTest"`
Expected: PASS — 3 tests.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/screens/HomeScreen.kt app/src/test/kotlin/com/piroman/elara/ui/screens/HomeHeroTest.kt
git commit -m "feat: split featured playlists into Home hero and shelf"
```

---

### Task 6: Home screen restyle

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/HomeScreen.kt`

**Interfaces:**
- Consumes: `AuraAmbientBackground`, `AuraLargeTitle`, `AuraSectionHeader`, `CategoryGrid`, `HomeCategories`, `splitFeaturedForHero`, tokens, `AuraType`.
- Produces: `HomeScreen(viewModel, onOpenBrowse, onOpenCategory)` signature unchanged. All existing rows remain in current order; hero replaces the first Recommended item's tile.

- [ ] **Step 1: Apply the Home layout changes**

- Root: replace `Background(homeGradient)` with `Box(Modifier.fillMaxSize()) { AuraAmbientBackground(Modifier.matchParentSize()); PullToRefreshBox(..., modifier = Modifier.fillMaxSize()) { ... } }`. Remove `HomeGlowHeight`/`homeGradient`/`AuraAmbientWarm` gradient. LazyColumn padding 20 dp.
- Header item: `AuraLargeTitle(title = "Home", eyebrow = greeting.uppercase(), trailing = { Row(verticalAlignment = CenterVertically) { if (isConnecting) CircularProgressIndicator(Modifier.size(20.dp), color = AuraAccent, strokeWidth = 2.dp); Spacer(8.dp); Box(Modifier.size(32.dp).clip(CircleShape).background(AuraAccentSoft), contentAlignment = Center) { Text("E", color = AuraAccentText, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) } } })`. The avatar is a static monogram — no new data.
- Hero: compute `val heroSplit = remember(featured) { splitFeaturedForHero(featured) }` and `val hero = heroSplit.hero` (a local val so Kotlin can smart-cast it inside the lambda). If `hero != null`, add an item after the header calling a new private `HomeHeroCard(tile = hero, onClick = { viewModel.loadBrowsePlaylist(hero); onOpenBrowse() })` — the same open action `TileShelf` uses. Card: full width, `aspectRatio(16f / 10f)`, `RoundedCornerShape(20.dp)`, `TrackArtwork(url = tile.image, modifier = Modifier.fillMaxSize(), cornerRadius = 0.dp)` inside the rounded clip, bottom scrim `Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))`, eyebrow `"FEATURED PLAYLIST"` in `AuraType.Eyebrow`/white, title `tile.title` 24sp/800 white maxLines 2 ellipsis, subtitle `tile.subtitle` 12sp white 85% maxLines 1, 40 dp glass circle (`auraGlass(CircleShape, onArt = true)`) with white `Icons.Default.PlayArrow` bottom-end, press scale. Whole card clickable.
- Recommended playlists row: render `AuraSectionHeader("Recommended playlists", isPlaying = isPlaying)` + `TileShelf(heroSplit.shelf, ...)` only when `heroSplit.shelf.isNotEmpty()`.
- All other rows: replace `SectionHeading` with `AuraSectionHeader` (already renamed in Task 2); keep order and conditions. Keep the existing section rhythm: 28 dp before a shelf heading and 12–14 dp after (`AuraSectionHeader`'s default `bottomPadding = 14.dp`), 12 dp after a heading before its row.
- `TileShelf`: tile width 140 dp, art 140 dp radius 12 with `Modifier.shadow(6.dp, RoundedCornerShape(12.dp), ambientColor = AuraShadow, spotColor = AuraShadow)` before clipping (pass `Modifier.size(140.dp).shadow(...)` to `TrackArtwork`; remove `Card`). Labels: title 13sp/600 `AuraTextPrimary` maxLines 2 ellipsis; subtitle 11sp `AuraTextSecondary` maxLines 1. Keep `pressScale` and the `loadBrowsePlaylist` + `onOpen()` action.
- `TrackShelf` / `HomeTrackCard`: card width 148 dp, artwork 148 dp radius 12 with soft shadow; title 13sp/600 `AuraTextPrimary` maxLines 2; artist 11sp `AuraTextSecondary` maxLines 1; playing state = 2 dp `AuraAccent` outline + bottom scrim + `EqualizerBars(barColor = AuraAccent, maxBarHeight = 14.dp)` overlay; default `accentColor` param becomes `AuraAccent`. Keep long-press menu, download badge and actions.
- Categories: replace `ChipShelf(HomeCategories, "category", onOpenCategory)` with `CategoryGrid(names = HomeCategories, onOpen = onOpenCategory)`; remove the "Browse categories" chip row? Keep the `AuraSectionHeader("Browse categories")` item above the grid. Remove the private `HomeCategories` list (now in `ui/screens/HomeCategories.kt`).
- Trending searches: restyle chips to `RoundedCornerShape(999.dp)`, container `AuraContainer`, label 13sp/600 `AuraTextPrimary`, no accent text.
- `HomeErrorBanner`: white `AuraSurface` card radius 16, 1 dp `AuraOutline` border, `AuraError` icon and message, `AuraPillButton("Retry", ...)`.
- Pull-to-refresh: `PullToRefreshBox` currently uses the default indicator on `homeGradient`. In this Compose BOM use `val ptrState = rememberPullToRefreshState()` and pass `indicator = { PullToRefreshDefaults.Indicator(state = ptrState, isRefreshing = isConnecting, modifier = Modifier.align(Alignment.TopCenter), containerColor = AuraSurface, color = AuraAccent) }`. Keep `isRefreshing = isConnecting` and `onRefresh = viewModel::retryHome`.
- Audit `Color.White` in this file: keep white only on the hero/artwork; text on light surfaces must use `AuraTextPrimary`/`AuraTextSecondary`.

- [ ] **Step 2: Compile and run the Home tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest --tests "com.piroman.elara.ui.screens.HomeHeroTest" --tests "com.piroman.elara.ui.theme.CategoryGradientsTest"`
Expected: BUILD SUCCESSFUL; 5 tests pass.

- [ ] **Step 3: Manual review checklist (for the final device pass)**

Header shows "Home" with greeting eyebrow; hero only when Recommended has items; first Recommended playlist absent from the shelf; 8 category tiles render as a 2-column gradient grid; pull-to-refresh still works; no white-on-white text.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/screens/HomeScreen.kt
git commit -m "feat: restyle Home with Aura hero, shelves and category grid"
```

---

### Task 7: Search screen restyle

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/SearchScreen.kt`

**Interfaces:**
- Consumes: `AuraAmbientBackground`, `AuraLargeTitle`, `CategoryGrid`, `HomeCategories`, tokens.
- Produces: `SearchScreen(viewModel)` and `SearchTrackItem(...)` signatures unchanged. `SearchTrackItem` is shared by Search, Playlist detail and Browse — restyling it updates all three.

- [ ] **Step 1: Apply the Search layout changes**

- Root: `Box(Modifier.fillMaxSize()) { AuraAmbientBackground(Modifier.matchParentSize(), intensity = 0.45f); Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) { ... } }`.
- Title: `AuraLargeTitle("Search")` at top (padding top 12 dp, bottom 12 dp).
- Field: replace the M3 `TextField` (SearchScreen.kt:92-115) in the existing Row with `AuraSearchField(value = query, onValueChange = { viewModel.setSearchQuery(it) }, modifier = Modifier.weight(1f), placeholder = "What do you want to listen to?", height = 48.dp, onSearch = { focusManager.clearFocus() })`. There is no trailing clear icon in the current field and none is added; the recent-searches "Clear" action stays. Keep the `CircularProgressIndicator` next to the field while `isConnecting`, restyled 24 dp / 2 dp stroke / `AuraAccent` (currently `AuraTextPrimary`).
- Empty-query content: `if (query.isEmpty()) { LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)) { ... } } else { <existing results path> }`.
  - In the empty branch, when `searchHistory.isNotEmpty()`: item with a Row (`Text("Recent searches", 13 sp / SemiBold, AuraTextSecondary)` + `TextButton({ viewModel.clearSearchHistory() }) { Text("Clear", color = AuraAccentText, fontSize = 13.sp) }`), then item with a `LazyRow` of history pills keyed by term calling `viewModel.setSearchQuery(term)`: `AssistChip(..., shape = RoundedCornerShape(999.dp), border = null, colors = AssistChipDefaults.assistChipColors(containerColor = AuraContainer, labelColor = AuraTextPrimary, leadingIconContentColor = AuraTextSecondary), label = { Text(term, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }, leadingIcon = { Icon(Icons.Default.History, null, Modifier.size(16.dp)) })`.
  - Then `AuraSectionHeader("Browse categories", bottomPadding = 0.dp)` and `CategoryGrid(names = HomeCategories, onOpen = { term -> viewModel.setSearchQuery(term) })` (inside the LazyColumn as items so the grid scrolls on small screens). The categories show even when history is empty.
  - In the `else` branch: keep the existing no-results Box when `results.isEmpty() && !isConnecting`, then the results `LazyColumn` with `SearchTrackItem`. Keep the spinner behavior while connecting.
- Results: keep `LazyColumn` with `SearchTrackItem`, `verticalArrangement = Arrangement.spacedBy(0.dp)` (rows carry their own hairline). `SearchTrackItem` restyle — replace its transparent `Card` (lines 236-252) with `AuraRow`:
  ```kotlin
  AuraRow(
      title = track.title,
      subtitle = track.artist,
      extraLine = if (showSource) track.source.label else null,
      artworkUrl = track.albumArt,
      artworkSize = 44.dp,
      artworkCornerRadius = 8.dp,
      showDivider = true,
      onClick = onClick,
      onLongClick = { menuOpen.value = true },
      trailing = {
          Box {
              IconButton(onClick = { menuOpen.value = true }) {
                  Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = AuraTextSecondary, modifier = Modifier.size(20.dp))
              }
              TrackContextMenu(expanded = menuOpen.value, onDismiss = { menuOpen.value = false }, track = track, viewModel = viewModel, onAddToPlaylist = onAddToPlaylist, onRemoveFromPlaylist = onRemoveFromPlaylist, downloadState = downloadState, isDownloaded = isDownloaded)
          }
      },
      modifier = Modifier.fillMaxWidth()
  )
  ```
  Keep the `SearchTrackItem` signature and long-press semantics (now from `AuraRow`'s `combinedClickable(role = Role.Button)`). There are no download/progress controls in this row today; do not add any. No duration is shown today; do not add one. Restyling `SearchTrackItem` also updates Playlist detail and Browse rows.
- Empty state: keep the text "No results found. Try another search." 14 sp `AuraTextSecondary`, centered in the remaining space.
- `Color.White` audit in this file: none should remain.

- [ ] **Step 2: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass.

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/screens/SearchScreen.kt
git commit -m "feat: restyle Search with Aura field, rows and category grid"
```

---

### Task 8: Library screen restyle

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/LibraryScreen.kt`

**Interfaces:**
- Consumes: `AuraAmbientBackground`, `AuraLargeTitle`, `AuraSectionHeader`, `LikedSongsBrush`, `DownloadsBrush`, tokens.
- Produces: `LibraryScreen(viewModel, onOpenPlaylist, onOpenDownloads, onOpenStats, onOpenWrapped)` signature unchanged (keep `onOpenStats` even though no visible row uses it).

- [ ] **Step 1: Apply the Library layout changes**

- Root: `Box` with `AuraAmbientBackground(intensity = 0.45f)` behind a `Column(padding horizontal = 20.dp)`.
- Header: `AuraLargeTitle("Library", trailing = { IconButton({ showSourceSettings = true }) { Icon(Icons.Default.Settings, contentDescription = "Music source settings", tint = AuraTextSecondary) } })`.
- Wrapped banner (replaces the current violet-tinted Row at LibraryScreen.kt:92-139): full-width 92 dp card, `RoundedCornerShape(20.dp)`, `Brush.linearGradient(listOf(AuraAmbientViolet, AuraAmbientCoral))` (spec §8.4: violet → coral), shadow, white `Whatshot` icon in a 40 dp `auraGlass(CircleShape, onArt = true)` circle, title "Elara Wrapped" 20 sp / Bold white, subtitle "Your month in music" 13 sp white 85%; clickable `onOpenWrapped`; trailing chevron white 80%.
- Playlists header: `Row` with `AuraSectionHeader("Playlists", bottomPadding = 0.dp)` and Import / New `TextButton`s: Import icon/text `SpotifyBrand`; New icon/text `AuraAccentText`; 14sp/600. Keep click behavior.
- Pinned cards: the current code renders two full-width `SpecialPlaylistCard`s (LibraryScreen.kt:188-208). Add `modifier: Modifier = Modifier` to `SpecialPlaylistCard`'s signature (line 315) so both can sit in one `Row(horizontalArrangement = Arrangement.spacedBy(12.dp))` with `modifier = Modifier.weight(1f)`. Restyle `SpecialPlaylistCard`: `Column` `aspectRatio(1.05f)`, `RoundedCornerShape(20.dp)`, gradient background (the existing `brush` param), shadow, padding 14 dp; icon 28 dp white in a 40 dp `auraGlass(CircleShape, onArt = true)` circle at top-start; `Spacer(weight 1f)`; title 16 sp / Bold white maxLines 2 ellipsis; subtitle 12 sp white 70% maxLines 1. Keep the click and the existing title/subtitle strings ("Liked Songs" + `"${likedTracks.size} songs"`, "Downloads" + `summaryLabel(downloadedTracks.size, downloadedBytes)`).
- Playlist rows: replace the `Card` row (LibraryScreen.kt:225-269) with `AuraRow(title = playlist.name, subtitle = "${playlist.tracks.size} songs", showDivider = true, trailing = { Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AuraTextSecondary, modifier = Modifier.size(20.dp)) }, leading = { Box(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(PlaylistBrush), contentAlignment = Alignment.Center) { Icon(Icons.Default.QueueMusic, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp)) } }, onClick = { onOpenPlaylist(playlist.id) })`. This yields 64 dp rows (52 dp art + 6 dp vertical padding each side). `// on artwork` comment on the white icon.
- Empty playlists message: keep "Create playlists to organise your music." at 14 sp `AuraTextSecondary`.
- Remaining `Color.White` in this file is allowed only on the gradient cards/banner and the playlist art tile (with `// on artwork` comments).
- Keep all dialogs (`TextInputDialog`, `ImportSpotifyDialog`, `SourceSettingsDialog`) calls unchanged.
- Keep all dialogs (`TextInputDialog`, `ImportSpotifyDialog`, `SourceSettingsDialog`) calls unchanged.

- [ ] **Step 2: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass.

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/screens/LibraryScreen.kt
git commit -m "feat: restyle Library with Aura pinned cards and rows"
```

---

### Task 9: Full-screen player with artwork colours and glass transport

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/TrackContextMenu.kt` (extract items)
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/MainScaffold.kt` (player entrance transition only)
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/LiveSpectrumBars.kt` only if its default accent needs a white override (pass `Color.White` from the player instead)

**Interfaces:**
- Consumes: `rememberArtworkColors` (Task 3), `auraGlass`, `AuraPillButton` not needed here, tokens, `TrackContextMenuItems`.
- Produces:

```kotlin
@Composable
fun ColumnScope.TrackContextMenuItems(
    track: Track,
    viewModel: MainViewModel,
    onAddToPlaylist: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    downloadState: DownloadManager.State? = null,
    isDownloaded: Boolean = false,
    onDismiss: () -> Unit,
)
```

`FullScreenPlayer(viewModel, onDismiss, onSettings)` signature unchanged.

- [ ] **Step 1: Extract `TrackContextMenuItems` from `TrackContextMenu.kt`**

Move the existing `DropdownMenuItem` blocks from `TrackContextMenu`'s `DropdownMenu { ... }` into `fun ColumnScope.TrackContextMenuItems(...)` with the parameters above. `TrackContextMenu` keeps its exact public signature and becomes `DropdownMenu(expanded, onDismissRequest, modifier, containerColor = AuraMenu) { TrackContextMenuItems(...) }`. Replace any `Color.White` menu text with `AuraTextPrimary`; destructive item stays `AuraError`. Do not change item labels, actions, or callbacks. This keeps the player's menu and row menus identical.

- [ ] **Step 2: Restyle `FullScreenPlayer.kt`**

- Collect `likedTracks`, `isShuffle`, `repeatMode` alongside the existing state. Compute `val artworkColors = rememberArtworkColors(track?.albumArt)`.
- Background (root Box): `Brush.verticalGradient(listOf(artworkColors.top, artworkColors.accent, artworkColors.bottom))` — three stops so the brand fallback is exactly rose → violet → deep plum — plus an overlay `Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)))))`. Content stays above it. Keep `navigationBarsPadding`, `BackHandler`s, `QueueDrawer`, error text and all state.
- Entrance motion (spec §7.5): in `MainScaffold.kt`'s `AnimatedVisibility` for `FullScreenPlayer` (lines ~301-310) change the backdrop enter from `slideInVertically(...)` to `fadeIn(tween(200))`; keep the existing exit fade. Inside `FullScreenPlayer`, animate the pane scale 0.96 → 1.0 over 240 ms on first composition: `var entered by remember { mutableStateOf(false) }; LaunchedEffect(Unit) { entered = true }; val paneScale by animateFloatAsState(if (entered) 1f else 0.96f, tween(240, easing = Motion.StandardEasing), label = "paneEnter")`, applied to the pane `Box` with `Modifier.graphicsLayer { scaleX = paneScale; scaleY = paneScale }`. No loops.
- System bars: add a private `@Composable fun PlayerSystemBars(background: Color)`; `SideEffect` sets `window.statusBarColor` and `window.navigationBarColor` to `background.toArgb()` and `isAppearanceLightStatusBars/NavigationBars = false`; `DisposableEffect(Unit) { onDispose { ... AuraBg.toArgb(), true, true } }`. Call `PlayerSystemBars(background = artworkColors.bottom)` from `FullScreenPlayer`. Imports: `android.app.Activity`, `androidx.compose.ui.platform.LocalView`, `androidx.core.view.WindowCompat`, `androidx.compose.ui.graphics.toArgb`, `androidx.compose.ui.dispose.DisposableEffect` → `androidx.compose.runtime.DisposableEffect`.
- Top bar: `IconButton(onDismiss)` chevron white 24 dp; centered `Column` with eyebrow `"FROM ALBUM"` in `AuraType.Eyebrow` white 70% and `track.album` 14sp/600 white maxLines 1 ellipsis (textAlign Center); if `track.album.isBlank()`, hide both lines and keep the centre empty. Trailing ellipsis `IconButton` white. **Remove** the separate SleepTimerButton, Queue and Settings icons from this row.
- Ellipsis menu (`DropdownMenu`, `containerColor = AuraMenu`):
  - Sleep timer section: `Text("Sleep timer", 11sp/700 caps, AuraTextSecondary)`, `FlowRow` of `FilterChip`s for `SleepTimerOptions` (`null, 5, 15, 30, 45, 60`): labels "Off", "5 min", …; selected when `remaining == null` for Off, else `remaining != null && remaining > (minutes - 1) * 60_000L && remaining <= minutes * 60_000L`; onClick `viewModel.setSleepTimer(minutes); showMoreMenu = false`.
  - `HorizontalDivider()`.
  - `DropdownMenuItem(text = { Text("Player settings", color = AuraTextPrimary) }, onClick = { showMoreMenu = false; onSettings() })`.
  - `HorizontalDivider()`.
  - `TrackContextMenuItems(track, viewModel, onAddToPlaylist = { showMoreMenu = false; showAddToPlaylist = true }, downloadState = downloadStates[track.id], isDownloaded = downloadedEntries.any { it.track.id == track.id }, onDismiss = { showMoreMenu = false })`.
  - Delete the old `SleepTimerButton` composable (keep `SleepTimerOptions`).
- Pane: replace the `Crossfade` block so its container is `Box(Modifier.fillMaxWidth(0.78f).aspectRatio(1f), contentAlignment = Center)`. Inside: artwork branch = `TrackArtwork(url = track.albumArt, modifier = Modifier.fillMaxSize().shadow(18.dp, RoundedCornerShape(20.dp), ambientColor = AuraShadow, spotColor = AuraShadow), cornerRadius = 20.dp)`; lyrics branch = existing `LyricsPane` restyled as a glass panel (`Modifier.fillMaxSize().auraGlass(RoundedCornerShape(20.dp), onArt = true).padding(16.dp)`), active line 18 sp / 700 white, inactive 15 sp white 60%, loading spinner white. Keep the crossfade and existing lyric timing.
- Remove the Up next block, `UpNextChip`, the `upcoming`/`upcomingKeyed` computation and unused imports.
- Spectrum: keep `LiveSpectrumBars(..., accentColor = Color.White, ...)` 36 dp height.
- Title row: `Row(fillMaxWidth, SpaceBetween, CenterVertically)`: Column(weight 1f) title `track.title` in `AuraType.PlayerTitle` (24/29 W800 −0.5 sp) white maxLines 1 ellipsis + artist 16 sp white 80% maxLines 1; heart `IconButton` at end with a 22 dp icon: filled `Icons.Default.Favorite` tint `AuraAccent` when liked, else `Icons.Default.FavoriteBorder` white 80%; onClick `viewModel.toggleLikeTrack(track)`.
- Seek section: keep `SeekSection` and `PixelSquigglySlider` signature/behavior; restyle the slider to a 3 dp track white 30%, filled white, 12 dp white thumb; times 12 sp `AuraType.Duration` white 80%. Error text `AuraError` (visible on dark gradient) 13 sp.
- Transport panel: `Column(Modifier.fillMaxWidth().auraGlass(RoundedCornerShape(24.dp), onArt = true).padding(horizontal = 8.dp, vertical = 8.dp))` — glass fill white 16% with the `AuraGlassBorder` hairline (no backdrop blur). `Row(SpaceBetween, CenterVertically)`: shuffle `IconButton` with a 20 dp icon (white when `isShuffle`, white 55% otherwise; `viewModel.toggleShuffle()`), previous 32 dp white, play/pause `FloatingActionButton` 56 dp `containerColor = Color.White`, `contentColor = AuraTextPrimary`, dark icon 28 dp, next 32 dp white, repeat 20 dp icon (`RepeatOne` when `repeatMode == RepeatMode.ONE` else `Repeat`; white when not OFF, white 55% when OFF; `viewModel.cycleRepeat()`).
- Bottom row (below panel, 12 dp gap): `Row(Arrangement.SpaceEvenly)`: lyrics `IconButton` with a 20 dp icon (tint `AuraAccent` when `showLyrics` else white; toggles `showLyrics`) and queue `IconButton` (20 dp white `Icons.Default.QueueMusic`, `viewModel.setQueueOpen(true)`). No volume slider, no airplay/output button.
- Remove the old control row (like/prev/play/next/lyrics) and `Spacer(48.dp)`; end with 12 dp bottom padding.

- [ ] **Step 3: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass.

- [ ] **Step 4: Manual verification checklist (final device pass)**

Open player from mini player; artwork is ~78% width; title/artist/heart; progress seeks; shuffle/repeat toggle with existing state; ⋯ menu shows sleep timer chips, Player settings (opens screen and collapses player), and all old track-menu actions; queue icon opens drawer; lyrics toggle works; collapsing player restores light status bar icons and light bar colour; no volume/output controls.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/components/TrackContextMenu.kt app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt
git commit -m "feat: restyle player with artwork colours, glass transport and preserved menu actions"
```

---

### Task 10: Queue drawer restyle

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/QueueDrawer.kt`

**Interfaces:**
- Consumes: tokens, `auraGlass`.
- Produces: `QueueDrawer(viewModel, isOpen, onDismiss, modifier)` unchanged. All existing sections/actions preserved.

- [ ] **Step 1: Apply the queue-drawer changes**

- Panel: `AuraSurface.copy(alpha = 0.97f)` with rounded top corners 24 dp, 1 dp `AuraOutline` top border, `shadow`; scrim `Color.Black.copy(alpha = 0.3f)`; keep the slide-in/out animation (retime to 220 ms per spec §7.5 if it currently differs) and drag handle (`AuraOutline`, 36×4 dp).
- Header: "Up next" 22sp/700 `AuraTextPrimary`; close icon `AuraTextSecondary`.
- Shuffle/repeat/clear row: shuffle/repeat icons `AuraAccent` when on, `AuraTextSecondary` when off; "Clear upcoming" `AuraError` 12sp/600. Keep actions.
- `SectionLabel`: 11sp/700 caps `AuraTextSecondary` (accent variant `AuraAccentText`).
- `NowPlayingCard`: `AuraSurface` card radius 16, 1 dp `AuraOutline` border, 52 dp artwork radius 10, title 15sp/600 `AuraTextPrimary`, artist 12sp `AuraTextSecondary`, 60 dp row.
- `QueueTrackRow`: 52 dp row, 40 dp artwork radius 8, title 14sp/600 `AuraTextPrimary`, artist 12sp `AuraTextSecondary`, duration 12sp `AuraTextTertiary` tabular; current playing row: title `AuraAccent`, 2 dp accent bar at start; drag handle `AuraTextTertiary`, move-to-top & delete `AuraTextSecondary` (delete stays accessible as today). Keep drag-to-reorder threshold math.
- `SimilarTrackRow`: same row metrics; play-next/add-to-queue icons `AuraTextSecondary`.
- Empty state "Nothing up next" 15sp/600 `AuraTextPrimary` + caption 12sp `AuraTextSecondary`.
- Remove all `Color.White`/`Color.Black` literals except the scrim.

- [ ] **Step 2: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass.

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/components/QueueDrawer.kt
git commit -m "feat: restyle queue drawer as Aura glass sheet"
```

---

### Task 11: Playlist / Browse detail and Play-Shuffle pills

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/PlayShuffleRow.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/PlaylistDetailScreen.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/BrowsePlaylistScreen.kt`

**Interfaces:**
- Consumes: `AuraPillButton`, `AuraSearchField`, `SearchTrackItem` (already restyled in Task 7), tokens, `LikedSongsBrush`/`PlaylistBrush`, `AuraAmbientBackground`.
- Produces: `PlayShuffleRow(onPlay, onShuffle, modifier, enabled, trailing)` signature unchanged; `PlaylistDetailScreen` and `BrowsePlaylistScreen` signatures unchanged.

- [ ] **Step 1: Restyle `PlayShuffleRow`**

Use `AuraPillButton`: Play = `filled = true` with `Icons.Default.PlayArrow`; Shuffle = `filled = false` with `Icons.Default.Shuffle`; keep `FlowRow`, 12 dp h-gap, 8 dp v-gap, `enabled` forwarding, optional `trailing` slot. Text 15sp/600 (via `AuraPillButton`).

- [ ] **Step 2: Restyle `PlaylistDetailScreen.kt` and `BrowsePlaylistScreen.kt`**

- Both: root `Box` with `AuraAmbientBackground(intensity = 0.45f)` behind the existing Column/Lazy list; screen gutter 20 dp where the file already pads (replace 16 dp when present).
- Playlist detail header (currently a 96 dp gradient `Box(headerBrush)` + 44 dp `headerIcon` at PlaylistDetailScreen.kt:300-330; the playlist model carries no cover URL): render a 200 dp tile, `RoundedCornerShape(20.dp)`, `Modifier.shadow(18.dp, RoundedCornerShape(20.dp), ambientColor = AuraShadow, spotColor = AuraShadow)` then `.clip(...).background(headerBrush)`, with the existing `headerIcon` 64 dp white (`// on artwork`). Keep `headerBrush` = `LikedSongsBrush` for "liked" else `PlaylistBrush`; do not fake a photo. Title `playlist.name` 26 sp/800 `AuraTextPrimary` maxLines 2 ellipsis, meta `songCountLabel(displayed.size, playlist.tracks.size)` 13 sp `AuraTextSecondary`; keep any existing description line at 14 sp `AuraTextSecondary`; back button `AuraTextPrimary`. Leading or centred per the existing layout.
- Browse detail header: it already uses `TrackArtwork` (BrowsePlaylistScreen.kt:122) — render it at 200 dp, `cornerRadius = 20.dp`, wrapped in the same 18 dp `AuraShadow` shadow; title 26 sp/800 primary, meta 13 sp secondary. Keep its existing tile fields.
- Actions: `PlayShuffleRow` (Play filled accent, Shuffle outlined/ink, trailing Download-all) logic unchanged. Restyle the existing Download-all `OutlinedButton` (PlaylistDetailScreen.kt:350-365) to transparent container, 1 dp `AuraOutline` border, `AuraTextPrimary` icon/text (its `Color.White` goes away); keep the Data Saver toast.
- Playlist search/sort field: replace any M3 `TextField` with `AuraSearchField(height = 44.dp, ...)`; sort menus `AuraMenu`, radius 14, 14 sp items. Keep the sort/search icons tinted `AuraTextPrimary`.
- Track rows: use the shared restyled `SearchTrackItem` (Task 7). The reorder row (which deliberately is not `SearchTrackItem`) keeps its drag logic; restyle its artwork to 44 dp radius 8 (currently 44 dp / radius 6 at line 670), title 15 sp/600 `AuraTextPrimary`, artist 12 sp `AuraTextSecondary`, height 56 dp.
- Browse screen: same header/rows/background treatment for its loading/error states; keep all actions (play/shuffle/download, add-to-playlist, back).
- Remaining `Color.White` in these files is allowed only on the header tile/artwork/gradient, each with `// on artwork`.

- [ ] **Step 3: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/components/PlayShuffleRow.kt app/src/main/kotlin/com/piroman/elara/ui/screens/PlaylistDetailScreen.kt app/src/main/kotlin/com/piroman/elara/ui/screens/BrowsePlaylistScreen.kt
git commit -m "feat: restyle playlist and browse detail with Aura header and pills"
```

---

### Task 12: Downloads and Player settings restyle

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/DownloadsScreen.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt`

**Interfaces:**
- Consumes: `AuraLargeTitle`, `AuraRow`, `TrackContextMenu`, tokens, `PlayShuffleRow`, `summaryLabel`.
- Produces: both screen signatures unchanged; `summaryLabel` behaviour and its test unchanged.

- [ ] **Step 1: Restyle `DownloadsScreen.kt`**

- Root with quiet `AuraAmbientBackground(intensity = 0.45f)`; back button `AuraTextPrimary`; `AuraLargeTitle("Downloads")`.
- Storage summary: the current 72 dp gradient box + "Downloads"/summaryLabel Row (DownloadsScreen.kt:108-145) becomes a white `AuraSurface` card radius 16, 1 dp `AuraOutline`, padding 16 dp: title "Downloads" 15 sp/600 `AuraTextPrimary`, subtitle `summaryLabel(tracks.size, totalBytes)` 12 sp `AuraTextSecondary`; if `totalBytes` is non-null draw a 4 dp usage bar (track `AuraAccentSoft`, fill `AuraAccent`). Do not change `summaryLabel`.
- Rows: replace `SearchTrackItem` (DownloadsScreen.kt:192-199) with `AuraRow(artworkUrl = track.albumArt, artworkSize = 52.dp, artworkCornerRadius = 10.dp, title = track.title, subtitle = track.artist, extraLine = track.source.label, showDivider = true, onClick = { viewModel.playTrack(track, tracks) }, trailing = { Row(verticalAlignment = Alignment.CenterVertically) { Box { IconButton(onClick = { menuOpen = track }) { Icon(Icons.Default.MoreVert, "More options", tint = AuraTextSecondary, modifier = Modifier.size(20.dp)) }; TrackContextMenu(expanded = menuOpen == track, onDismiss = { menuOpen = null }, track = track, viewModel = viewModel, downloadState = downloadStates[track.id], isDownloaded = true) }; IconButton(onClick = { viewModel.deleteDownload(track.id) }) { Icon(Icons.Default.DeleteOutline, "Remove download", tint = AuraError, modifier = Modifier.size(20.dp)) } } })` — this keeps every context-menu action and surfaces the existing "Remove download" action as the row's delete per spec §8.8 (`viewModel.deleteDownload(track.id)` exists; `menuOpen` is a local `var menuOpen by remember { mutableStateOf<Track?>(null) }`). 64 dp rows (52 dp art + 6 dp vertical padding each side).
- Keep the existing `PlayShuffleRow` (DownloadsScreen.kt:179-182) in the actions item; it restyles via Task 11. Empty state: `Icons.Filled.DownloadDone` 48 dp in `AuraDownload`, title 17 sp/600 `AuraTextPrimary`, caption 13 sp `AuraTextSecondary`; keep every action.

- [ ] **Step 2: Restyle `PlayerSettingsScreen.kt`**

- Root with quiet ambient; back button `AuraTextPrimary`; `AuraLargeTitle("Player settings")`.
- `SectionHeader`: 11sp/700 caps `AuraTextSecondary`.
- `SettingsCard`: `AuraSurface` radius 16, 1 dp `AuraOutline` border, no elevation; rows 56 dp with 40 dp `AuraAccentSoft` icon circle and `AuraAccentText` glyph (or `AuraTextSecondary` icon 20 dp), title 15sp/600 `AuraTextPrimary`, description 12sp `AuraTextSecondary`.
- Toggles: Material3 `Switch` with `checkedThumbColor = AuraSurface`, `checkedTrackColor = AuraAccent`, unchecked tokens from theme; skip if using defaults that already read correct under light scheme (verify visually).
- Sliders: `SliderDefaults.colors(thumbColor = AuraAccent, activeTrackColor = AuraAccent, inactiveTrackColor = AuraAccentSoft)`.
- Speed-mode segmented control: selected segment `AuraAccent` fill + `AuraOnAccent` label 13sp/600; unselected transparent + `AuraTextPrimary` label (spec §8.9); keep existing mode logic and persistence (`viewModel.setSpeedMode(mode)`).
- Diagnostics block: 12sp `AuraTextSecondary`, tabular via `AuraType.Duration`; copy action stays. Remove `Color.White`/`Color.Black` literals.

- [ ] **Step 3: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/screens/DownloadsScreen.kt app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt
git commit -m "feat: restyle downloads and player settings"
```

---

### Task 13: Listening stats and Wrapped

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/ListeningStatsScreen.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/WrappedScreen.kt`

**Interfaces:**
- Consumes: `AuraLargeTitle`, tokens, `auraGlass`, `AuraType`.
- Produces: both signatures unchanged; `ListeningStatsFormat` and all data logic untouched.

- [ ] **Step 1: Restyle `ListeningStatsScreen.kt`**

- Root: quiet `AuraAmbientBackground(intensity = 0.45f)` behind the existing Column. Back chevron `AuraTextPrimary` in the top bar; replace the "Your Stats" heading with `AuraLargeTitle("Listening stats")` (or place the large title as the first LazyColumn item under a back-only top bar; keep one heading).
- **No bar chart:** the current screen (ListeningStatsScreen.kt:53-185) renders only two `StatCard`s ("Listened", "Unique songs") and a caption note; no per-day data exists, so do not invent a chart or empty state. Keep the two cards and the note (note stays 12 sp `AuraTextTertiary`).
- `StatCard`: `AuraSurface` card, radius 16, 1 dp `AuraOutline`, no elevation, padding 16 dp; icon circle 40 dp `AuraAccentSoft` with a 22 dp icon tinted `AuraAccentText` (replaces `AuraPurple.copy(alpha = 0.15f)` / `AuraPurple`); value 28 sp/800 `AuraTextPrimary` tabular; unit 14 sp/500 `AuraTextSecondary`; label 11 sp/600 `AuraTextSecondary`.
- Remove `Color.White`. Keep `ListeningStatsFormat` and the flows/collectAsState logic untouched.

- [ ] **Step 2: Restyle `WrappedScreen.kt`**

- Current root is `Column(...background(AuraBg))` with a top bar ("Wrapped" + share icon) and a LazyColumn (month label, "Your month in music", stat cards, top songs). Change the root background to the full-bleed vertical gradient `Brush.verticalGradient(listOf(AuraAmbientCoral, AuraAccent, AuraAmbientViolet, Color(0xFF2C1B66)))` (coral → rose → violet → deep plum); all text becomes white or white at 80%.
- Top bar: keep the existing back `IconButton` and share `IconButton` (same share intent/text builder) tinted white; drop the small "Wrapped" text there. In the LazyColumn header keep the month label (`viewModel.monthLabel(aggregate)`) as an 11 sp/700 caps eyebrow white 80%, then "Your month in music" as the 34 sp/800 white `AuraType.LargeTitle`.
- `WrappedStatCard`: `auraGlass(RoundedCornerShape(20.dp), onArt = true)` (white 16% fill + `AuraGlassBorder`, no backdrop blur), padding 16 dp, value 40 sp/800 white tabular, unit 13 sp white 80%, label 12 sp white 80%.
- Top songs section: keep every recorded row and count unchanged; wrap the list in a `auraGlass(RoundedCornerShape(16.dp), onArt = true)` container (or per-row glass matching it), titles white 15 sp/600, artists/plays white 70–80%, rank numbers white 60%.
- Keep the share icon, month label, all recorded stats and the LazyColumn paddings/bottom 100 dp; no logic changes. Remove `Color.White` only where text now uses white 80% (explicit `Color.White.copy(alpha = 0.8f)` is fine here — `// on artwork`).

- [ ] **Step 3: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/screens/ListeningStatsScreen.kt app/src/main/kotlin/com/piroman/elara/ui/screens/WrappedScreen.kt
git commit -m "feat: restyle listening stats and Wrapped for Aura"
```

---

### Task 14: Dialogs, menus and hardcoded dark-literal sweep

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/PlaylistDialogs.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/ImportSpotifyDialog.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/SourceSettingsDialog.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/DownloadButton.kt`
- Modify any remaining UI file with hardcoded dark-theme literals.

**Interfaces:**
- Consumes: all tokens and `Modifier.auraGlass`.
- Produces: dialog/button signatures unchanged; `DownloadButton` default `tint` becomes `AuraTextSecondary` (call sites on artwork pass white explicitly).

- [ ] **Step 1: Restyle dialogs and menus**

- `TextInputDialog` / `AddToPlaylistDialog`: `AlertDialog` with `containerColor = AuraSurface`, `shape = RoundedCornerShape(20.dp)`, title 20sp/700 `AuraTextPrimary`, text/body 14sp `AuraTextSecondary`, confirm `Button` filled `AuraAccent`/`AuraOnAccent`, dismiss `TextButton` `AuraTextSecondary`, text field `AuraField` radius 12 with `AuraAccent` cursor; playlist rows 15sp `AuraTextPrimary`.
- `ImportSpotifyDialog`: `AuraSurface` dialog radius 20; title/body primary/secondary; primary action `SpotifyBrand` fill with white text; secondary `AuraContainer`; Spotify icon stays.
- `SourceSettingsDialog`: `AuraSurface` radius 20; option rows 15sp primary/secondary with `RadioButton` accent; selected row background `AuraAccentSoft`; keep test/backup actions (diagnostics colors `AuraTextSecondary`).
- `DownloadButton`: default `tint = AuraTextSecondary`; downloaded state `AuraDownload`; progress stays accent. Grep its call sites and pass `Color.White` only when it sits on artwork (e.g. playlist header over artwork, player) — otherwise let `AuraTextSecondary` apply.
- `TrackContextMenu` already uses `AuraMenu` and `TrackContextMenuItems`; confirm menus are white with `AuraTextPrimary` items and `AuraAccent`/`AuraError` highlights.

- [ ] **Step 2: Sweep remaining hardcoded dark-theme literals in `ui/`**

Run: `Get-ChildItem "app/src/main/kotlin/com/piroman/elara/ui" -Recurse -Filter *.kt | Select-String -Pattern "Color\.White|Color\.Black|0xFF1[0-9A-Fa-f]{5}|0xFF0[0-9A-Fa-f]{5}|0xFF2[0-9A-Fa-f]{5}"`
For each hit, either replace with a token from spec §7.1 or, if it is text/graphics over artwork, the player gradient, Wrapped's gradient, or a gradient card, keep white and add a short comment `// on artwork`. No other `Color.White`/`Color.Black` may remain. Do not change `Color.Transparent`.

- [ ] **Step 3: Compile and run unit tests**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL; all tests pass.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui
git commit -m "feat: restyle dialogs and remove dark-theme colour literals"
```

---

### Task 15: Release 1.18.0 (build 25)

**Files:**
- Modify: `app/build.gradle` (`versionCode = 25`, `versionName = "1.18.0"`, changelog comment above)
- Verify: `.workbuddy-ai/memory/MEMORY.md` (theme rule updated in Task 1, untracked, never committed)
- Output: `app/build/outputs/apk/release/Elara.apk`, `app/build/outputs/apk/debug/Elara-debug.apk`

**Interfaces:**
- Consumes: every prior task.
- Produces: signed release APK for the user's device pass.

- [ ] **Step 1: Verify repo memory (updated in Task 1)**

Check `.workbuddy-ai/memory/MEMORY.md` and, if present, `issues-and-gotchas.md`: they must no longer state the dark-only / violet accent rule and must contain the Aura light-theme note from Task 1 Step 10. If the directory did not exist in Task 1, add the note now. Do not stage `.workbuddy-ai`.

- [ ] **Step 2: Bump version and add changelog in `app/build.gradle`**

`versionCode = 25`, `versionName = "1.18.0"`. Add a comment block below the 1.17.6 entry in the existing style: "1.18.0 (build 25) — Aura redesign: light Apple Music-inspired UI across every screen, Inter typography, ambient Home wash, artwork-derived player gradient, glass shell/mini-player/transport/queue. UI-only: no playback, persistence or data-model changes; no new features (no volume/output/See All); dark variant deferred."

- [ ] **Step 3: Run the full verification**

Run: `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug`
Expected: BUILD SUCCESSFUL; all unit tests pass (250 existing + 12 new: 3 contrast + 2 category + 4 artwork + 3 hero); `verifyReleaseDex` reports OK; both APKs built. Note the release APK byte size for the handover (was 3.86 MB).

- [ ] **Step 4: Commit**

```powershell
git add app/build.gradle
git commit -m "release: Aura redesign 1.18.0 (build 25)"
git status --short
```

Expected: clean working tree; `Elara.apk` exists at `app/build/outputs/apk/release/Elara.apk`.

- [ ] **Step 5: Handover message**

Report the release APK path, version 1.18.0 (25), test count and release gate result, and this device checklist for the user:
1. Home: greeting eyebrow + large "Home"; hero only when Recommended has items; no duplicate first playlist; 2-column gradient categories; pull-to-refresh.
2. Search: light field, recent-search pills, category grid when empty, result rows (tap + long-press menu).
3. Library: Wrapped banner, 2-up Liked Songs/Downloads cards, playlist rows, Import/New, source settings dialog.
4. Player: artwork gradient, 78% artwork, glass transport, shuffle/repeat, heart, lyrics, queue; ⋯ menu: sleep timer chips, Player settings, all old track actions.
5. Queue drawer: Now Playing, Next Up drag-to-reorder, move-to-top, delete, Similar Songs, Clear upcoming.
6. Playlist/Browse detail, Downloads, Player Settings (speed modes), Listening Stats, Wrapped share.
7. System bars: dark icons on light screens; light icons on the player; restored after collapsing.
8. Report any jank, contrast issue or clipped text with the screen name.

---

## Definition of Done

- All 15 tasks committed on `main`; working tree clean.
- `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug` succeeds; 262 tests pass; DEX gate OK.
- No `AuraPurple`, `AuraViolet`, `AuraLavender`, `AuraHomeGlow` references remain.
- No `Color.White`/`Color.Black` remain in `ui/` except on artwork/player/Wrapped gradients with `// on artwork`.
- No volume slider, output button or "See All" exists; sleep timer, Player settings, track menu actions and all queue sections still work.
- Release APK handed over; on-device confirmation is the user's step, not claimed here.
