# Midnight Aura Dark Theme + Full-Screen Lyrics Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the approved Midnight Aura dark palette with a persisted System / Light / Dark setting (default System) and replace the in-card lyrics pane with the approved full-screen lyrics stage, shipping as 1.19.0 (build 26) on top of the unmerged 1.18.0 Aura redesign.

**Architecture:** Part 1 makes every theme-dependent `Aura*` colour token a composable read-only getter over `LocalAuraPalette` (`LightAuraPalette` byte-identical to 1.18.0, `DarkAuraPalette` = Midnight Aura), provided by `AuraSonicTheme(darkTheme)`. A new `ThemeMode` + `ThemePreferences` pair (`theme_mode` in `elara_settings`) feeds `MainViewModel`, `MainActivity`, the Player settings APPEARANCE card, night launch resources, and palette-aware system bars. Part 2 turns the weighted middle of `FullScreenPlayer` into a `Crossfade` stage whose lyrics branch is a `LazyColumn` over a 0.68 black scrim: production style constants live in `LyricsStyle.kt` and are unit-tested for state mapping, seek clamping and worst-case contrast; the UI adds auto-centring follow, edge-fade mask, tap-to-seek, drag-pause and a "Current line" pill.

**Tech Stack:** Kotlin, Jetpack Compose (BOM 2026.06.01), Material3, `material-icons-extended:1.7.8` (already bundled — `Contrast` and `MyLocation` are present), Gradle 8.13, JUnit4. No new dependencies.

**Spec:** [`docs/superpowers/specs/2026-12-25-aura-dark-theme-and-lyrics-design.md`](../specs/2026-12-25-aura-dark-theme-and-lyrics-design.md) — read it with this plan; it is the source for every visual value.

---

## Global Constraints

- Work in `D:\opencode\music-app\COPYaesthetic-spotify` on branch `aura-redesign` (stacked on 1.18.0 `aa3297b` / spec commit `3fc998d`). Do not touch the paused web work (`web-redesign-wip`). `.workbuddy-ai/` is ignored tooling memory: never stage or commit it.
- Android: `minSdk 26`, `targetSdk 34`, `compileSdk 36`; Compose BOM `2026.06.01`; Material3; `material-icons-extended` stays. **No new dependencies.**
- **No changes** to playback, MediaSession/notification, queue order, downloads, backups, statistics, lyric sources, `LyricQuery`, `LyricsCache`, `LyricLine`, the LRC/Musixmatch parsers or timing model. The only new persisted preference is `theme_mode` in the existing `elara_settings` SharedPreferences file. No new navigation routes; `showLyrics` stays local `remember` state. No launcher icon, app name or web-app work.
- **Light theme stays pixel-identical to 1.18.0.** `LightAuraPalette` copies the light column of spec §5.2 byte for byte. On-art areas (player gradient/chrome, Wrapped, category tiles) keep fixed white/on-art colours.
- Theme-dependent tokens (`AuraAccentText`, `AuraAccentSoft`, `AuraBg`, `AuraScaffoldSurface`, `AuraSurface`, `AuraContainer`, `AuraOutline`, `AuraField`, `AuraMenu`, `AuraPlayerSurface`, `AuraTextPrimary`, `AuraTextSecondary`, `AuraTextTertiary`, `AuraSuccess`, `AuraError`, `AuraDownload`, `AuraWarning`, `AuraCard`, `AuraCardStrong`, `AuraCardBorder`, `AuraCardSubtle`, `AuraShadow`) become `@Composable @ReadOnlyComposable` getters over `LocalAuraPalette`. Invariant tokens (`AuraAccent`, `AuraAccentPressed`, `AuraOnAccent`, `AuraOnArtPrimary`, `AuraOnArtSecondary`, `AuraGlassBorder`, `SpotifyBrand`, all seven `AuraAmbient*`, plus new `AuraOnArtInk`) stay plain `val`s. Never weaken a getter to fix a compile error: read the token into a composable local and pass it to the non-composable lambda/helper.
- **Ruling R-D1 (planning discovery):** add invariant `AuraOnArtInk = Color(0xFF1B1626)` to `Color.kt` and use it for the play/pause glyph on the white `FloatingActionButton` in `FullScreenPlayer.kt` (lines ~471 and ~478). That FAB is on-art chrome; in dark mode `AuraTextPrimary` is `#F7F2FA`, which would paint a white icon on the white circle.
- **No backdrop blur.** Glass = existing translucent fill + 1 dp hairline + soft shadow via `auraGlass`; the lyrics pill uses `auraGlass(RoundedCornerShape(50), onArt = true)`.
- **System bar matrix:** app chrome light → `#FDFBF8` + dark icons; app chrome dark → `#0F0C15` + light icons; full-screen player either theme (artwork or lyrics) → `artworkColors.bottom` + light icons, always; closing the player → active palette `bg` + `!isDark` icons.
- **Launch window:** `res/values-night/colors.xml` overrides only `aura_bg` to `#0F0C15`; `res/values-night/themes.xml` defines `Theme.AuraSonic` with parent `android:Theme.Material.NoActionBar`, `windowBackground`/`statusBarColor`/`navigationBarColor = @color/aura_bg`, `windowLightStatusBar = false`. Leave `values/themes.xml` and `values/colors.xml` untouched (including legacy unused colours).
- **Lyrics constants:** uniform lyrics scrim `Color.Black` at `0.68f`; active line white 100%, 26 sp / 32 sp line height, ExtraBold, letterSpacing `-0.3 sp`; upcoming white 74%, 20 sp / 27 sp, SemiBold; past white 40%, 20 sp / 27 sp, Medium; `activeIndex < 0` makes every line upcoming; 12 dp vertical item padding, min 48 dp touch; 56 dp top/bottom edge fades; auto-follow 240 ms with `Motion.StandardEasing` (instant when `rememberReducedMotion()`); all lyric-mode foreground carries `// on artwork`.
- **Lyrics interaction:** `LazyKeys.withOccurrence(lyrics) { it.id }` keys kept; drag sets `followActive = false`; pill "Current line" (`Icons.Default.MyLocation`, white 16 dp, 12 sp SemiBold, 36 dp tall, 14 dp horizontal padding, 6 dp gap, 48 dp touch) appears only while `!followActive && activeIndex in lyrics.indices`; pill or line tap resumes follow; tap-to-seek uses `lyricSeekTargetMs(line.time, durationMs)` then `viewModel.seekTo`; back order queue → lyrics → player; collapse chevron still collapses immediately.
- **Tests:** keep all 262 existing tests green; no existing test deleted or weakened (the three existing contrast checks are preserved inside the rewritten `ThemeContrastTest` and now run on both palettes). Expected total after this plan: **275 tests** (262 + 13 net new: ThemeContrastTest 3→6, AuraPaletteTest 3, ThemeModeTest 3, LyricsStyleTest 4).
- **Environment:** Windows PowerShell from the repo root; `JAVA_HOME=D:\Tools\jdk-21` is set. Commit after every task using explicit `git add <paths>` (never `git add .`).

### Build / test commands used below

```powershell
# compile only (fast feedback)
.\gradlew.bat --console=plain :app:compileDebugKotlin
# one or more test classes
.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.AuraPaletteTest"
# debug resources + Kotlin compile
.\gradlew.bat --console=plain :app:assembleDebug
# full unit suite
.\gradlew.bat --console=plain :app:testDebugUnitTest
# release gate (unit tests + release build finalised by verifyReleaseDex + debug APK) — slow
.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug
```

---

## Review Focus

- **Out-of-range lyric timestamps on tap-to-seek:** plain/unsynced lyrics carry synthetic timestamps that can exceed a short song's duration, and malformed timestamps can be negative or `durationMs` can still be `0`. A tap must never send a target outside `0..durationMs` to `PlaybackManager.seekTo` (which does not clamp); with unknown duration keep the raw non-negative time. Pinned by `LyricsStyleTest.seek target clamps synthetic or out-of-range timestamps to the song` (Task 4).
- **Intro / pre-first-line state (`activeIndex == -1`):** a long instrumental intro or an early seek leaves no active line; every line must render as upcoming, the list must rest at the top with first lines visible, and the Current-line pill must stay hidden. Pinned by `LyricsStyleTest.intro before the first line leaves every line upcoming` (Task 3) and the `activeLineState.value in lyrics.indices` pill condition (Task 4).
- **Duplicate lyric timestamps (bilingual LRC / repeated markers):** duplicate keys must not crash the new `LazyColumn`, and line-state mapping must stay deterministic for `index <`, `==`, `>` the active index. Keys must keep using `LazyKeys.withOccurrence(lyrics) { it.id }` (existing `LazyKeysTest` covers duplicate keying); state mapping pinned by `LyricsStyleTest.line state follows the active index` (Task 3).
- **Missing, unknown or corrupted `theme_mode`:** fresh install, upgrade from 1.18.0, or a garbage/blank stored value must resolve to System and never crash, while every valid enum name round-trips. Pinned by `ThemeModeTest` (Task 2).
- **Theme and lyric contrast drift:** an edited light token must not silently change 1.18.0's light pixels, and both palettes plus the worst-case white-artwork lyric scrim must clear their contrast floors (primary on surface ≥ 7; secondary/accentText/semantic text ≥ 4.5; accentText on accentSoft ≥ 4.5; accent fill UI ≥ 3 for both palettes; active lyrics ≥ 7, upcoming lyrics ≥ 4.5 on `#525252`). Pinned by `AuraPaletteTest` + `ThemeContrastTest` (Task 1) and `LyricsStyleTest.active and upcoming lyrics pass worst case white artwork` (Task 3).

---

## File Map

| File | Action | Responsibility (task) |
|---|---|---|
| `app/src/main/kotlin/com/piroman/elara/ui/theme/Palette.kt` | Create | `AuraPalette`, `LightAuraPalette`, `DarkAuraPalette`, `LocalAuraPalette` (T1) |
| `app/src/main/kotlin/com/piroman/elara/ui/theme/Color.kt` | Modify | Invariant vals + `AuraOnArtInk`; 22 theme-dependent composable getters; updated header comments (T1) |
| `app/src/main/kotlin/com/piroman/elara/ui/theme/Theme.kt` | Modify | `AuraSonicTheme(darkTheme)`, palette-backed M3 scheme, palette SideEffect bars (T1) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraGlass.kt` | Modify | `@Composable Modifier.auraGlass`, palette-backed fill/border/shadow (T1) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/AuraAmbientBackground.kt` | Modify | `palette.bg` + light/dark blob sets (T1) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/FloatingPlayer.kt` | Modify | Capture `AuraOutline` hairline colour before `drawBehind` (T1) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt` | Modify | T1: `PlayerSystemBars` palette-aware + FAB `AuraOnArtInk`. T3: back dispatch, scrim, top bar, stage Crossfade, toggle chip, `LyricsStage`/centring/edge fade. T4: drag pause, tap-to-seek, `CurrentLinePill` |
| `app/src/main/kotlin/com/piroman/elara/data/model/ThemeMode.kt` | Create | `ThemeMode` enum, tolerant parse, `isDark` resolver (T2) |
| `app/src/main/kotlin/com/piroman/elara/data/source/ThemePreferences.kt` | Create | Singleton `SharedPreferences` store for `theme_mode` (T2) |
| `app/src/main/kotlin/com/piroman/elara/ui/MainViewModel.kt` | Modify | `themeMode: StateFlow<ThemeMode>` + `setThemeMode` (T2) |
| `app/src/main/kotlin/com/piroman/elara/MainActivity.kt` | Modify | Collect/resolve theme, `enableEdgeToEdge()` without pinned dark style (T2) |
| `app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt` | Modify | APPEARANCE section + Theme card; shared `SegmentedChoice` helper for Theme and Speed (T2) |
| `app/src/main/res/values-night/colors.xml` | Create | `aura_bg = #0F0C15` (T2) |
| `app/src/main/res/values-night/themes.xml` | Create | Dark launch `Theme.AuraSonic` (T2) |
| `app/src/main/kotlin/com/piroman/elara/ui/components/LyricsStyle.kt` | Create | `LyricsStyle` constants, `LyricLineState`, `lyricLineState` (T3); `lyricSeekTargetMs` (T4) |
| `app/build.gradle` | Modify | `versionCode 26`, `versionName "1.19.0"`, 1.19.0 changelog block (T5) |
| `app/src/test/kotlin/com/piroman/elara/ui/theme/AuraPaletteTest.kt` | Create | Pins both palette value tables + invariant tokens (T1) |
| `app/src/test/kotlin/com/piroman/elara/ui/theme/ThemeContrastTest.kt` | Modify | Contrast checks parameterised over both palettes (T1) |
| `app/src/test/kotlin/com/piroman/elara/ui/theme/ContrastMath.kt` | Create | Shared WCAG luminance/contrast/composite-over test helpers (T1; used by T1 and T3 tests) |
| `app/src/test/kotlin/com/piroman/elara/data/model/ThemeModeTest.kt` | Create | Parse fallback, labels, resolver truth table (T2) |
| `app/src/test/kotlin/com/piroman/elara/ui/components/LyricsStyleTest.kt` | Create | Worst-case lyric contrast + line-state mapping (T3); seek clamp (T4) |

---

### Task 1: Midnight Aura palette and runtime theme foundation

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/theme/Palette.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/theme/Color.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/theme/Theme.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraGlass.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraAmbientBackground.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/FloatingPlayer.kt:144-175`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt:468-481` and `:555-583`
- Test: create `app/src/test/kotlin/com/piroman/elara/ui/theme/AuraPaletteTest.kt`, `app/src/test/kotlin/com/piroman/elara/ui/theme/ContrastMath.kt`; modify `app/src/test/kotlin/com/piroman/elara/ui/theme/ThemeContrastTest.kt`

**Interfaces:**
- Consumes: every existing `Aura*` token name and all existing call sites (unchanged names).
- Produces (main):
  - `data class AuraPalette(val isDark: Boolean, val bg: Color, val scaffoldSurface: Color, val surface: Color, val container: Color, val outline: Color, val field: Color, val menu: Color, val playerSurface: Color, val textPrimary: Color, val textSecondary: Color, val textTertiary: Color, val accentText: Color, val accentSoft: Color, val success: Color, val error: Color, val download: Color, val warning: Color, val card: Color, val cardStrong: Color, val cardBorder: Color, val cardSubtle: Color, val shadow: Color)` in `com.piroman.elara.ui.theme`
  - `val LightAuraPalette: AuraPalette`, `val DarkAuraPalette: AuraPalette`, `val LocalAuraPalette: ProvidableCompositionLocal<AuraPalette>` (`staticCompositionLocalOf { LightAuraPalette }`)
  - `val AuraOnArtInk = Color(0xFF1B1626)` (invariant, `Color.kt`)
  - `@Composable @ReadOnlyComposable` getters for the 22 theme-dependent tokens (same names as before; `AuraBg` → `bg`, `AuraScaffoldSurface` → `scaffoldSurface`, `AuraSurface` → `surface`, `AuraContainer` → `container`, `AuraOutline` → `outline`, `AuraField` → `field`, `AuraMenu` → `menu`, `AuraPlayerSurface` → `playerSurface`, `AuraTextPrimary` → `textPrimary`, `AuraTextSecondary` → `textSecondary`, `AuraTextTertiary` → `textTertiary`, `AuraAccentText` → `accentText`, `AuraAccentSoft` → `accentSoft`, `AuraSuccess` → `success`, `AuraError` → `error`, `AuraDownload` → `download`, `AuraWarning` → `warning`, `AuraCard` → `card`, `AuraCardStrong` → `cardStrong`, `AuraCardBorder` → `cardBorder`, `AuraCardSubtle` → `cardSubtle`, `AuraShadow` → `shadow`)
  - `@Composable fun AuraSonicTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)` in `com.piroman.elara.ui.theme`
  - `@Composable fun Modifier.auraGlass(shape: Shape, strong: Boolean = false, onArt: Boolean = false): Modifier` in `com.piroman.elara.ui.components`
- Produces (test source set, package `com.piroman.elara.ui.theme`): `internal fun relativeLuminance(color: Color): Double`, `internal fun contrastRatio(a: Color, b: Color): Double`, `internal fun compositeOver(color: Color, alpha: Float, backdrop: Color): Color` in `ContrastMath.kt`

- [ ] **Step 1: Write the failing tests**

First create the shared WCAG test math at `app/src/test/kotlin/com/piroman/elara/ui/theme/ContrastMath.kt` (used by `ThemeContrastTest` now and `LyricsStyleTest` in Task 3):

```kotlin
package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** WCAG 2.x contrast math shared by palette and lyric tests. */
internal fun relativeLuminance(color: Color): Double {
    fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
}

internal fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}

/** Flattens [color] at [alpha] over an opaque [backdrop] in sRGB space. */
internal fun compositeOver(color: Color, alpha: Float, backdrop: Color): Color = Color(
    red = color.red * alpha + backdrop.red * (1f - alpha),
    green = color.green * alpha + backdrop.green * (1f - alpha),
    blue = color.blue * alpha + backdrop.blue * (1f - alpha),
    alpha = 1f
)
```

Then create `app/src/test/kotlin/com/piroman/elara/ui/theme/AuraPaletteTest.kt`:

```kotlin
package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins both palette tables and the invariant on-art/brand tokens. */
class AuraPaletteTest {

    @Test
    fun `light palette keeps the 1_18 values`() {
        val p = LightAuraPalette
        assertFalse(p.isDark)
        assertEquals(Color(0xFFFDFBF8), p.bg)
        assertEquals(Color(0xFFFDFBF8), p.scaffoldSurface)
        assertEquals(Color(0xFFFFFFFF), p.surface)
        assertEquals(Color(0xFFF4F0F6), p.container)
        assertEquals(Color(0xFFE8E2EE), p.outline)
        assertEquals(Color(0xFFF2EEF5), p.field)
        assertEquals(Color(0xFFFFFFFF), p.menu)
        assertEquals(Color(0xE6FFFFFF), p.playerSurface)
        assertEquals(Color(0xFF1B1626), p.textPrimary)
        assertEquals(Color(0xFF6F6A7A), p.textSecondary)
        assertEquals(Color(0xFF9B95A5), p.textTertiary)
        assertEquals(Color(0xFFC81E38), p.accentText)
        assertEquals(Color(0xFFFFE8EC), p.accentSoft)
        assertEquals(Color(0xFF15803D), p.success)
        assertEquals(Color(0xFFD92D20), p.error)
        assertEquals(Color(0xFF059669), p.download)
        assertEquals(Color(0xFFB45309), p.warning)
        assertEquals(Color(0xCCFFFFFF), p.card)
        assertEquals(Color(0xE6FFFFFF), p.cardStrong)
        assertEquals(Color(0x1A1B1626), p.cardBorder)
        assertEquals(Color(0x66FFFFFF), p.cardSubtle)
        assertEquals(Color(0x1F1B1626), p.shadow)
    }

    @Test
    fun `dark palette uses the Midnight Aura values`() {
        val p = DarkAuraPalette
        assertTrue(p.isDark)
        assertEquals(Color(0xFF0F0C15), p.bg)
        assertEquals(Color(0xFF0F0C15), p.scaffoldSurface)
        assertEquals(Color(0xFF1B1624), p.surface)
        assertEquals(Color(0xFF2A2335), p.container)
        assertEquals(Color(0xFF3D344A), p.outline)
        assertEquals(Color(0xFF241D2E), p.field)
        assertEquals(Color(0xFF1F1928), p.menu)
        assertEquals(Color(0xE61D1728), p.playerSurface)
        assertEquals(Color(0xFFF7F2FA), p.textPrimary)
        assertEquals(Color(0xFFB6ADC6), p.textSecondary)
        assertEquals(Color(0xFF8B829B), p.textTertiary)
        assertEquals(Color(0xFFFF8A9C), p.accentText)
        assertEquals(Color(0xFF3A1B26), p.accentSoft)
        assertEquals(Color(0xFF4ADE80), p.success)
        assertEquals(Color(0xFFFF6B6B), p.error)
        assertEquals(Color(0xFF34D399), p.download)
        assertEquals(Color(0xFFFBBF24), p.warning)
        assertEquals(Color(0xCC1E1828), p.card)
        assertEquals(Color(0xE6221B2E), p.cardStrong)
        assertEquals(Color(0x26FFFFFF), p.cardBorder)
        assertEquals(Color(0x14FFFFFF), p.cardSubtle)
        assertEquals(Color(0x66000000), p.shadow)
    }

    @Test
    fun `invariant on-art and brand tokens keep their fixed values`() {
        assertEquals(Color(0xFFFA2D48), AuraAccent)
        assertEquals(Color(0xFFE11D3F), AuraAccentPressed)
        assertEquals(Color(0xFFFFFFFF), AuraOnAccent)
        assertEquals(Color(0xFF1B1626), AuraOnArtInk)
        assertEquals(Color(0xFFFFFFFF), AuraOnArtPrimary)
        assertEquals(Color(0xCCFFFFFF), AuraOnArtSecondary)
        assertEquals(Color(0x66FFFFFF), AuraGlassBorder)
        assertEquals(Color(0xFF1DB954), SpotifyBrand)
        assertEquals(Color(0xFFFF9A7B), AuraAmbientCoral)
        assertEquals(Color(0xFFFF5F7E), AuraAmbientRose)
        assertEquals(Color(0xFF8B5CF6), AuraAmbientViolet)
        assertEquals(Color(0xFFC4B5FD), AuraAmbientLavender)
        assertEquals(Color(0xFF7DD3FC), AuraAmbientSky)
        assertEquals(Color(0xFF5EEAD4), AuraAmbientMint)
        assertEquals(Color(0xFFFFF3E9), AuraAmbientWarm)
    }
}
```

Rewrite `app/src/test/kotlin/com/piroman/elara/ui/theme/ThemeContrastTest.kt` so every check runs on both palettes. The three existing checks stay (primary AAA, accent text AA, secondary AA); add accentText on accentSoft, semantic text on surface and accent fill UI contrast. Do **not** add assertions for light `download` (3.77), light `tertiary` (2.90) or `onAccent` on `accent` (3.79):

```kotlin
package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins WCAG contrast for both Aura palettes. Light values are unchanged from
 * 1.18.0; light AuraDownload (3.77) and light AuraTextTertiary (2.90) are
 * pre-existing and intentionally not asserted.
 */
class ThemeContrastTest {

    private val palettes = listOf("light" to LightAuraPalette, "dark" to DarkAuraPalette)

    private fun assertContrast(label: String, fg: Color, bg: Color, min: Double) {
        val actual = contrastRatio(fg, bg)
        assertTrue("$label: $actual < $min", actual >= min)
    }

    @Test
    fun `primary text passes AAA on surface in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, p.textPrimary, p.surface, 7.0)
    }

    @Test
    fun `small accent text passes AA on surface in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, p.accentText, p.surface, 4.5)
    }

    @Test
    fun `secondary text passes AA on surface in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, p.textSecondary, p.surface, 4.5)
    }

    @Test
    fun `accent text passes AA on accent soft in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, p.accentText, p.accentSoft, 4.5)
    }

    @Test
    fun `semantic text passes AA on surface in both palettes`() {
        for ((name, p) in palettes) {
            assertContrast("$name error", p.error, p.surface, 4.5)
            assertContrast("$name warning", p.warning, p.surface, 4.5)
            assertContrast("$name success", p.success, p.surface, 4.5)
        }
    }

    @Test
    fun `accent fill reaches UI contrast on surface in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, AuraAccent, p.surface, 3.0)
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.theme.AuraPaletteTest" --tests "com.piroman.elara.ui.theme.ThemeContrastTest"`

Expected: FAIL — test compilation errors for unresolved `LightAuraPalette`, `DarkAuraPalette`, `AuraPalette`, `AuraOnArtInk`.

- [ ] **Step 3: Create `Palette.kt`**

Create `app/src/main/kotlin/com/piroman/elara/ui/theme/Palette.kt` with the `AuraPalette` data class (fields in the order listed under Interfaces, all `Color` except `isDark: Boolean`), `LightAuraPalette` (isDark `false`, light column of spec §5.2 / `AuraPaletteTest`), `DarkAuraPalette` (isDark `true`, dark column of spec §5.2 / `AuraPaletteTest`), and:

```kotlin
val LocalAuraPalette: ProvidableCompositionLocal<AuraPalette> =
    staticCompositionLocalOf { LightAuraPalette }
```

Imports: `androidx.compose.runtime.staticCompositionLocalOf`, `androidx.compose.runtime.ProvidableCompositionLocal`, `androidx.compose.ui.graphics.Color`.

- [ ] **Step 4: Rewrite `Color.kt`**

Keep the invariant tokens as plain `val`s: `AuraAccent`, `AuraAccentPressed`, `AuraOnAccent`, `AuraOnArtPrimary`, `AuraOnArtSecondary`, `AuraGlassBorder`, `SpotifyBrand`, all seven `AuraAmbient*`, and add:

```kotlin
/** Dark ink used on white on-art fills (e.g. the player's play FAB). */
val AuraOnArtInk = Color(0xFF1B1626)
```

Convert the 22 theme-dependent tokens to the getter pattern, e.g.:

```kotlin
/** App canvas: warm paper white (light) / deep aubergine ink (dark). */
val AuraBg: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.bg

/** Cards, sheets and dialogs. */
val AuraSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.surface
```

Map each token to its palette property per the Interfaces list (`AuraAccentText` → `accentText`, `AuraAccentSoft` → `accentSoft`, `AuraPlayerSurface` → `playerSurface`, etc.). Add imports `androidx.compose.runtime.Composable`, `androidx.compose.runtime.ReadOnlyComposable`. Update the file header and token KDoc comments so they no longer say "light-first" / "on light" only: the same names resolve through `LocalAuraPalette` (Light Aura / Midnight Aura); accent fills use `AuraAccent` while small accent text uses `AuraAccentText` per theme. Keep every existing token name so call sites compile unchanged.

- [ ] **Step 5: Update the non-composable read sites and on-art consumers**

1. `ui/components/AuraGlass.kt`: annotate `fun Modifier.auraGlass(...)` with `@Composable` and read the palette-backed values inside the function body before building the chain:
   - `val fill = when { onArt -> Color.White.copy(alpha = 0.16f); strong -> AuraCardStrong; else -> AuraCard }`
   - `val border = if (onArt) AuraGlassBorder else AuraCardBorder`
   - `val shadowColor = AuraShadow`
   - return `shadow(12.dp, shape, ambientColor = shadowColor, spotColor = shadowColor).clip(shape).background(fill).border(1.dp, border, shape)`.
   Update KDoc: fill/border/shadow come from the active palette (onArt stays white 16% + `AuraGlassBorder`; no backdrop blur).
2. `ui/components/AuraAmbientBackground.kt`: read `val palette = LocalAuraPalette.current`; change `Box(modifier.background(palette.bg))`; inside the existing `Canvas`, branch on `palette.isDark`:
   - dark: `blob(Offset(0f, 0f), AuraAmbientCoral, 0.20f)`, `blob(Offset(size.width, size.height * 0.35f), AuraAmbientViolet, 0.22f)`, `blob(Offset(size.width * 0.4f, size.height), AuraAmbientMint, 0.10f)` (no cream blob);
   - light: the existing four calls unchanged (`0.28f` coral, `0.24f` violet, `0.20f` mint, `0.40f` warm cream at the same positions).
   Keep `intensity` multiplication, radius, `Modifier.blur(48.dp)` gating and static (non-animated) drawing. Update KDoc for both themes; remove the `AuraBg` import.
3. `ui/components/FloatingPlayer.kt` (`ProgressBar`, lines ~144-175): before the `Box`, capture `val trackColor = AuraOutline.copy(alpha = 0.6f)` in the composable body and use `trackColor` inside the `drawBehind` lambda instead of `AuraOutline.copy(...)` (a `drawBehind` lambda is not composable).
4. `ui/components/FullScreenPlayer.kt`:
   - FAB (~471, ~478): `contentColor = AuraOnArtInk` and icon `tint = AuraOnArtInk` (import `AuraOnArtInk`). Leave `AuraTextPrimary` on line 293 ("Player settings" dropdown item) and all other theme-dependent colour usages as they are.
   - `PlayerSystemBars` (lines 555-583): import `LocalAuraPalette`, remove the now-unused `AuraBg` import; add `val palette = LocalAuraPalette.current`. Keep the `SideEffect` unchanged (paints `background` + `isAppearanceLight*Bars = false`). Change dispose to `DisposableEffect(palette) { onDispose { ... window.statusBarColor = palette.bg.toArgb(); window.navigationBarColor = palette.bg.toArgb(); controller.isAppearanceLightStatusBars = !palette.isDark; controller.isAppearanceLightNavigationBars = !palette.isDark } }`. Update KDoc: while the player is open it paints `artworkColors.bottom` with light icons in either theme; on dispose it restores the active Aura palette's `bg` and polarity.

- [ ] **Step 6: Rewrite `Theme.kt`**

Implement `Theme.kt` with:

```kotlin
@Composable
fun AuraSonicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
)
```

- `private fun auraColorScheme(palette: AuraPalette, dark: Boolean): ColorScheme` returns `(if (dark) darkColorScheme() else lightColorScheme()).copy(...)` with exactly the spec §5.5 mapping: `primary`/`secondary` = `AuraAccent`, `onPrimary`/`onSecondary`/`onTertiary` = `AuraOnAccent`, `tertiary` = `AuraAmbientViolet`, `background` = `palette.bg`, `onBackground` = `palette.textPrimary`, `surface` = `palette.surface`, `onSurface` = `palette.textPrimary`, `surfaceVariant` = `palette.container`, `onSurfaceVariant` = `palette.textSecondary`, `primaryContainer` = `palette.accentSoft`, `onPrimaryContainer` = `palette.accentText`, `secondaryContainer` = `palette.accentSoft`, `onSecondaryContainer` = `palette.accentText` (kept from the existing light scheme), `outline` = `palette.outline`, `error` = `palette.error`, `onError` = `AuraOnAccent`, `surfaceTint` = `Color.Transparent`.
- `AuraSonicTheme` picks `val palette = if (darkTheme) DarkAuraPalette else LightAuraPalette` and `val colorScheme = auraColorScheme(palette, darkTheme)`. Keep the `if (!view.isInEditMode)` `SideEffect`: paint `window.statusBarColor`/`navigationBarColor = palette.bg.toArgb()` and set both `isAppearanceLightStatusBars`/`isAppearanceLightNavigationBars = !darkTheme`. Wrap `MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)` in `CompositionLocalProvider(LocalAuraPalette provides palette)`.
- Replace the stale "no dark variant / light-only / isSystemInDarkTheme must not change colours" KDoc with: Light Aura when `darkTheme` is false, Midnight Aura when true; defaults to following the phone until `MainActivity` passes the resolved mode; bars and icon polarity follow the active theme.
- New imports: `androidx.compose.foundation.isSystemInDarkTheme`, `androidx.compose.runtime.CompositionLocalProvider`, `androidx.compose.material3.ColorScheme`, `androidx.compose.material3.darkColorScheme`; delete the old file-level `LightColorScheme`.

`MainActivity` still calls `AuraSonicTheme { MainScaffold() }` (compiles via the default), so until Task 2 wires the stored mode the app follows the system dark flag through that default.

- [ ] **Step 7: Run compilation and the full unit suite**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin` then `.\gradlew.bat --console=plain :app:testDebugUnitTest`

Expected: BUILD SUCCESSFUL; **268 tests**, 0 failures (262 − 3 old contrast + 6 new contrast + 3 AuraPaletteTest). If compilation reports another non-composable read of a converted token, fix that call site by reading the token into a composable local/captured value (never change a getter back to a plain val).

- [ ] **Step 8: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/theme/Palette.kt app/src/main/kotlin/com/piroman/elara/ui/theme/Color.kt app/src/main/kotlin/com/piroman/elara/ui/theme/Theme.kt app/src/main/kotlin/com/piroman/elara/ui/components/AuraGlass.kt app/src/main/kotlin/com/piroman/elara/ui/components/AuraAmbientBackground.kt app/src/main/kotlin/com/piroman/elara/ui/components/FloatingPlayer.kt app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt app/src/test/kotlin/com/piroman/elara/ui/theme/AuraPaletteTest.kt app/src/test/kotlin/com/piroman/elara/ui/theme/ContrastMath.kt app/src/test/kotlin/com/piroman/elara/ui/theme/ThemeContrastTest.kt
git commit -m "feat: add Midnight Aura palette and runtime theme tokens"
```

---

### Task 2: System / Light / Dark setting, selector, MainActivity wiring and launch theme

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/data/model/ThemeMode.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/data/source/ThemePreferences.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/MainViewModel.kt` (imports ~22/32, field ~68, state ~120-126)
- Modify: `app/src/main/kotlin/com/piroman/elara/MainActivity.kt` (imports 8, `onCreate` 74-93)
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt` (imports 26-68, state ~87, sections ~112-181, helpers near bottom)
- Create: `app/src/main/res/values-night/colors.xml`
- Create: `app/src/main/res/values-night/themes.xml`
- Test: create `app/src/test/kotlin/com/piroman/elara/data/model/ThemeModeTest.kt`

**Interfaces:**
- Consumes: `AuraSonicTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)` from Task 1.
- Produces:
  - `enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }` with `companion object { fun fromNameOrDefault(name: String?): ThemeMode }`
  - `fun ThemeMode.isDark(systemInDark: Boolean): Boolean`
  - `class ThemePreferences private constructor(context: Context)` with `companion object { fun getInstance(context: Context): ThemePreferences }`, `val mode: StateFlow<ThemeMode>`, `fun setMode(value: ThemeMode)`
  - `MainViewModel.themeMode: StateFlow<ThemeMode>` and `fun setThemeMode(mode: ThemeMode)`
  - private `@Composable fun <T> SegmentedChoice(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier)` in `PlayerSettingsScreen.kt`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/kotlin/com/piroman/elara/data/model/ThemeModeTest.kt`:

```kotlin
package com.piroman.elara.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pins the theme-mode labels, tolerant parsing and dark-resolution contract. */
class ThemeModeTest {

    @Test
    fun `default and unknown names fall back to System`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromNameOrDefault(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromNameOrDefault(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromNameOrDefault("garbage"))
        for (mode in ThemeMode.entries) {
            assertEquals(mode, ThemeMode.fromNameOrDefault(mode.name))
        }
    }

    @Test
    fun `labels match the settings segmented control`() {
        assertEquals(listOf("System", "Light", "Dark"), ThemeMode.entries.map { it.label })
    }

    @Test
    fun `resolution honors the phone flag only in System mode`() {
        assertEquals(true, ThemeMode.SYSTEM.isDark(systemInDark = true))
        assertEquals(false, ThemeMode.SYSTEM.isDark(systemInDark = false))
        assertEquals(false, ThemeMode.LIGHT.isDark(systemInDark = true))
        assertEquals(false, ThemeMode.LIGHT.isDark(systemInDark = false))
        assertEquals(true, ThemeMode.DARK.isDark(systemInDark = true))
        assertEquals(true, ThemeMode.DARK.isDark(systemInDark = false))
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.data.model.ThemeModeTest"`

Expected: FAIL — test compilation error for unresolved `ThemeMode`.

- [ ] **Step 3: Create `ThemeMode.kt`**

```kotlin
package com.piroman.elara.data.model

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        /** Unknown or missing persisted names fall back to [SYSTEM]. */
        fun fromNameOrDefault(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/** Resolves the user's choice against the phone's current dark-mode flag. */
fun ThemeMode.isDark(systemInDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemInDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
```

Run the same command again: PASS (3 tests).

- [ ] **Step 4: Create `ThemePreferences.kt`**

Mirror `data/source/SpeedModePreferences.kt` exactly: same package, singleton with `@Volatile private var instance`, `PREFS = "elara_settings"`, `KEY_MODE = "theme_mode"`, and:

```kotlin
private val _mode = MutableStateFlow(
    ThemeMode.fromNameOrDefault(prefs.getString(KEY_MODE, ThemeMode.SYSTEM.name))
)
val mode: StateFlow<ThemeMode> = _mode

fun setMode(value: ThemeMode) {
    prefs.edit().putString(KEY_MODE, value.name).apply()
    _mode.value = value
}
```

KDoc: theme-mode preference persisted in `elara_settings`; not read by playback; default written as `ThemeMode.SYSTEM.name` so key and enum cannot drift.

- [ ] **Step 5: Wire `MainViewModel`**

- Add imports `com.piroman.elara.data.model.ThemeMode` and `com.piroman.elara.data.source.ThemePreferences` (alphabetical with the existing model/source imports).
- Next to `private val speedModePrefs = SpeedModePreferences.getInstance(application)` (~line 68) add `private val themePreferences = ThemePreferences.getInstance(application)`.
- After `setSpeedMode` (~line 126) add:

```kotlin
/** System, Light or Dark theme. Not read by playback. */
val themeMode: StateFlow<ThemeMode> = themePreferences.mode

fun setThemeMode(mode: ThemeMode) {
    themePreferences.setMode(mode)
}
```

Do not call any playback method from `setThemeMode`.

- [ ] **Step 6: Wire `MainActivity`**

- Imports: remove `androidx.activity.SystemBarStyle`; add `androidx.compose.foundation.isSystemInDarkTheme`, `androidx.compose.runtime.collectAsState`, `androidx.compose.runtime.getValue`, `com.piroman.elara.data.model.isDark`.
- In `onCreate`, replace the pinned `enableEdgeToEdge(statusBarStyle = ..., navigationBarStyle = ...)` and its stale "app is dark-only" comment with:

```kotlin
// Transparent bars; AuraSonicTheme owns bar colours and icon polarity for the
// resolved System/Light/Dark theme on every mode change.
enableEdgeToEdge()
```

- Replace the `setContent` block with:

```kotlin
setContent {
    val mode by viewModel.themeMode.collectAsState()
    val darkTheme = mode.isDark(isSystemInDarkTheme())
    AuraSonicTheme(darkTheme = darkTheme) {
        MainScaffold()
    }
}
```

Leave crash logger, permission launchers, `onResume` and `onStop` untouched.

- [ ] **Step 7: Add the APPEARANCE section and shared segmented control in `PlayerSettingsScreen.kt`**

- Imports: add `androidx.compose.material.icons.filled.Contrast` and `com.piroman.elara.data.model.ThemeMode`.
- Collect `val themeMode by viewModel.themeMode.collectAsState()` beside `speedMode` (~line 87).
- Update the file KDoc: sections are APPEARANCE (theme), PLAYBACK and NETWORK; cards on the Aura canvas (not "white cards on the light Aura canvas").
- Before `item { SectionHeader("PLAYBACK") }` (line 119) insert, in order: `item { SectionHeader("APPEARANCE") }`; one `item { SettingsCard { ... } }`; `item { Spacer(modifier = Modifier.height(16.dp)) }`. The card contains:
  - A header `Row` identical in shape to the Speed header row (`fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp)`, centered): `IconPill(Icons.Default.Contrast)`, 14.dp spacer, `Column(Modifier.weight(1f))` with `Text("Theme", color = AuraTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)` and a description `Text(color = AuraTextSecondary, fontSize = 12.sp, lineHeight = 16.sp)` whose three exact strings are `SYSTEM -> "Following your phone's setting"`, `LIGHT -> "Always light"`, `DARK -> "Always dark"`.
  - `SegmentedChoice(options = ThemeMode.entries, selected = themeMode, label = { it.label }, onSelect = { viewModel.setThemeMode(it) }, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp))`.
- Replace the Speed card's inline segmented row (lines 150-177) with `SegmentedChoice(options = SpeedMode.entries, selected = speedMode, label = { it.label }, onSelect = { viewModel.setSpeedMode(it) }, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp))`; keep the Speed header row and its "mutually exclusive" comment unchanged.
- Add the shared helper near the other private helpers in the same file. It is the old Speed segmented row moved verbatim into a generic function: equal-weight `Box` segments in a `Row(horizontalArrangement = Arrangement.spacedBy(8.dp))`; each segment `Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (isSelected) AuraAccent else Color.Transparent).clickable { onSelect(option) }.padding(vertical = 10.dp)`, centered label `Text(label(option))` 13.sp, colour `AuraOnAccent`/`AuraTextPrimary`, weight SemiBold/Normal. Signature:

```kotlin
@Composable
private fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
)
```

Everything else on the screen (autoplay, smart shuffle, fade out, equalizer, data saver, footer) stays unchanged.

- [ ] **Step 8: Add the night launch resources**

Create `app/src/main/res/values-night/colors.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Midnight Aura canvas for the dark starting window. -->
    <color name="aura_bg">#0F0C15</color>
</resources>
```

Create `app/src/main/res/values-night/themes.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.AuraSonic" parent="android:Theme.Material.NoActionBar">
        <item name="android:statusBarColor">@color/aura_bg</item>
        <item name="android:navigationBarColor">@color/aura_bg</item>
        <item name="android:windowBackground">@color/aura_bg</item>
        <item name="android:windowLightStatusBar">false</item>
    </style>
</resources>
```

- [ ] **Step 9: Verify tests, compile and resources**

Run:

```powershell
.\gradlew.bat --console=plain :app:assembleDebug
.\gradlew.bat --console=plain :app:testDebugUnitTest
```

Expected: BUILD SUCCESSFUL for both; **271 tests**, 0 failures (268 + 3 ThemeModeTest). `assembleDebug` proves the `values-night` resources merge and `PlayerSettingsScreen`/`MainActivity` compile.

- [ ] **Step 10: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/data/model/ThemeMode.kt app/src/main/kotlin/com/piroman/elara/data/source/ThemePreferences.kt app/src/main/kotlin/com/piroman/elara/ui/MainViewModel.kt app/src/main/kotlin/com/piroman/elara/MainActivity.kt app/src/main/kotlin/com/piroman/elara/ui/screens/PlayerSettingsScreen.kt app/src/main/res/values-night/colors.xml app/src/main/res/values-night/themes.xml app/src/test/kotlin/com/piroman/elara/data/model/ThemeModeTest.kt
git commit -m "feat: add System/Light/Dark theme setting and dark launch window"
```

---

### Task 3: Full-screen lyrics stage (layout, scrim, typography, fades, auto-follow, top bar, toggle, back order)

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/LyricsStyle.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt` (imports 3-88, back 147-156, root Box/scrim 172-195, top bar 200-235, stage 315-380, toggle 505-528, `LyricsPane` 585-678 replaced)
- Test: create `app/src/test/kotlin/com/piroman/elara/ui/components/LyricsStyleTest.kt`

**Interfaces:**
- Consumes: `AuraGlassBorder` (invariant, `com.piroman.elara.ui.theme.AuraGlassBorder`); `rememberReducedMotion()` (existing in `LiveSpectrumBars.kt`, same package); `LazyKeys.withOccurrence`; `activeLineState: State<Int>` and `lyricsLoading: Boolean` from `FullScreenPlayer`; `Motion.Standard`, `Motion.Expressive`, `Motion.Quick`, `Motion.StandardEasing`; `AuraType.Eyebrow`; `Icons.Default.Lyrics`; `LiveSpectrumBars(tapper, isPlaying, accentColor, reducedMotion, modifier)`; in the test source set, `compositeOver` and `contrastRatio` from `ContrastMath.kt` (Task 1).
- Produces:
  - `internal object LyricsStyle { const val ScrimAlpha = 0.68f; const val ActiveAlpha = 1f; const val UpcomingAlpha = 0.74f; const val PastAlpha = 0.40f; const val EmptyAlpha = 0.80f; const val EdgeFadeDp = 56f; const val ScrollMillis = 240 }` in `com.piroman.elara.ui.components`
  - `internal enum class LyricLineState { PAST, ACTIVE, UPCOMING }`
  - `internal fun lyricLineState(index: Int, activeIndex: Int): LyricLineState`
  - private `@Composable fun LyricsStage(lyrics: List<LyricLine>, activeLineState: State<Int>, isLoading: Boolean, modifier: Modifier = Modifier)` in `FullScreenPlayer.kt`
  - private `suspend fun LazyListState.centreOnItem(index: Int, animate: Boolean, fallbackHeightPx: Int)`
  - private `fun Modifier.lyricsEdgeFade(): Modifier`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/kotlin/com/piroman/elara/ui/components/LyricsStyleTest.kt`:

```kotlin
package com.piroman.elara.ui.components

import androidx.compose.ui.graphics.Color
import com.piroman.elara.ui.theme.compositeOver
import com.piroman.elara.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the lyrics visual contract: worst-case contrast over bright artwork,
 * and the line-state mapping for upcoming / active / past / intro states.
 */
class LyricsStyleTest {

    @Test
    fun `active and upcoming lyrics pass worst case white artwork`() {
        // Pure-white artwork at the top of the gradient, where the existing
        // scrim is transparent; only the uniform lyrics scrim is in front.
        val backdrop = compositeOver(Color.Black, LyricsStyle.ScrimAlpha, Color.White)
        val active = compositeOver(Color.White, LyricsStyle.ActiveAlpha, backdrop)
        val upcoming = compositeOver(Color.White, LyricsStyle.UpcomingAlpha, backdrop)
        assertTrue("active ${contrastRatio(active, backdrop)}", contrastRatio(active, backdrop) >= 7.0)
        assertTrue("upcoming ${contrastRatio(upcoming, backdrop)}", contrastRatio(upcoming, backdrop) >= 4.5)
    }

    @Test
    fun `line state follows the active index`() {
        assertEquals(LyricLineState.PAST, lyricLineState(0, 2))
        assertEquals(LyricLineState.ACTIVE, lyricLineState(2, 2))
        assertEquals(LyricLineState.UPCOMING, lyricLineState(3, 2))
    }

    @Test
    fun `intro before the first line leaves every line upcoming`() {
        assertEquals(LyricLineState.UPCOMING, lyricLineState(0, -1))
        assertEquals(LyricLineState.UPCOMING, lyricLineState(4, -1))
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.components.LyricsStyleTest"`

Expected: FAIL — unresolved `LyricsStyle`, `LyricLineState`, `lyricLineState`.

- [ ] **Step 3: Create `LyricsStyle.kt`**

```kotlin
package com.piroman.elara.ui.components

/**
 * Production constants for full-screen lyrics mode, shared with unit tests
 * (contrast and state mapping). On-art foreground is white with the alphas
 * below over [ScrimAlpha] black.
 */
internal object LyricsStyle {
    const val ScrimAlpha = 0.68f
    const val ActiveAlpha = 1f
    const val UpcomingAlpha = 0.74f
    const val PastAlpha = 0.40f
    const val EmptyAlpha = 0.80f
    const val EdgeFadeDp = 56f
    const val ScrollMillis = 240 // Motion.Expressive
}

internal enum class LyricLineState { PAST, ACTIVE, UPCOMING }

/**
 * Maps a line index to its visual state. An intro before the first timestamp
 * (`activeIndex < 0`) leaves every line upcoming.
 */
internal fun lyricLineState(index: Int, activeIndex: Int): LyricLineState = when {
    activeIndex < 0 -> LyricLineState.UPCOMING
    index < activeIndex -> LyricLineState.PAST
    index == activeIndex -> LyricLineState.ACTIVE
    else -> LyricLineState.UPCOMING
}
```

Run the targeted test again: PASS (3 tests).

- [ ] **Step 4: Modify `FullScreenPlayer.kt`**

Imports to add: `androidx.compose.foundation.border`, `androidx.compose.foundation.gestures.animateScrollBy`, `androidx.compose.foundation.gestures.scrollBy`, `androidx.compose.runtime.key`, `androidx.compose.runtime.withFrameNanos`, `androidx.compose.ui.draw.drawWithContent`, `androidx.compose.ui.graphics.BlendMode`, `androidx.compose.ui.graphics.CompositingStrategy`, `androidx.compose.ui.platform.LocalDensity`, `com.piroman.elara.data.model.LyricLine`, `com.piroman.elara.ui.theme.AuraGlassBorder`, `kotlinx.coroutines.flow.drop`, `kotlinx.coroutines.launch`. (`layout.*`, lazy imports, `FontWeight`, `TextAlign`, `sp`, `dp`, `Crossfade`, `tween`, `Motion`, `AuraType`, `derivedStateOf`, `snapshotFlow`, `LaunchedEffect` already exist.)

(a) **Back handling** — replace the two handlers at lines 155-156 (and update the comment above them to say queue layer first, then lyrics mode, then the player):

```kotlin
BackHandler(enabled = true) {
    when {
        isQueueOpen -> viewModel.setQueueOpen(false)
        showLyrics -> showLyrics = false
        else -> onDismiss()
    }
}
```

(b) **Lyrics scrim** — after the `paneScale` animation block (~line 145) add:

```kotlin
val lyricsScrimAlpha by animateFloatAsState(
    targetValue = if (showLyrics) LyricsStyle.ScrimAlpha else 0f,
    animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
    label = "lyricsScrim"
)
```

In the root `Box`, immediately after the existing gradient scrim Box (line 194) add:

```kotlin
if (lyricsScrimAlpha > 0f) {
    Box(
        Modifier
            .matchParentSize()
            .background(Color.Black.copy(alpha = lyricsScrimAlpha)) // on artwork
    )
}
```

(c) **Top bar centre** — replace the `if (activeTrack.album.isNotBlank()) { ... } else { Spacer(...) }` block (lines 212-235) with a `when` so the collapse and overflow buttons stay untouched:
- `showLyrics` → a centred `Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally)` containing `Text("LYRICS", style = AuraType.Eyebrow, color = Color.White.copy(alpha = 0.7f), maxLines = 1)` and `Text(activeTrack.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)` (both tagged `// on artwork`).
- album non-blank → the existing FROM ALBUM + album column unchanged.
- else → `Spacer(Modifier.weight(1f))`.

(d) **Stage** — delete the old square `Crossfade`/artwork block and its comment (lines 317-380); replace with one weighted stage `Crossfade` (the title/artist/heart row at line 382 then follows directly):

```kotlin
Crossfade(
    targetState = showLyrics,
    modifier = Modifier.weight(1f).fillMaxWidth(),
    animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
    label = "playerStage"
) { lyricsMode ->
    if (lyricsMode) {
        key(activeTrack.id) {
            LyricsStage(
                lyrics = lyrics,
                activeLineState = activeLineState,
                isLoading = lyricsLoading,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        // Artwork branch, reproducing the 1.18 stage in the weighted slot.
        ...
    }
}
```

The artwork `else` branch is a `Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally)` containing, in order: `Spacer(Modifier.weight(1f))`; the existing 0.78-width square artwork `Box` with the `paneScale` `graphicsLayer` and `TrackArtwork` (18 dp `AuraShadow`, 20 dp corner radius); `Spacer(14.dp)`; `LiveSpectrumBars(tapper = viewModel.spectrumTapper, isPlaying = isPlaying, accentColor = Color.White, reducedMotion = rememberReducedMotion(), modifier = Modifier.fillMaxWidth().height(36.dp))`; `Spacer(14.dp)`.

(e) **Lyrics toggle chip** — inside the existing lyrics `IconButton(onClick = { showLyrics = !showLyrics })` (lines 512-519), replace the bare `Icon` with a centered 36 dp `Box` that gains `background(Color.White.copy(alpha = 0.16f), CircleShape)` + `border(1.dp, AuraGlassBorder, CircleShape)` only while `showLyrics` is true; inside it a 20 dp `Icon(Icons.Default.Lyrics, contentDescription = if (showLyrics) "Hide lyrics" else "Show lyrics", tint = Color.White)` (both `// on artwork`). No accent tint, no shadow; the queue `IconButton` stays unchanged.

(f) **Replace `LyricsPane` (lines 588-678) with `LyricsStage` + helpers** (delete the old pane and its glass call entirely):

```kotlin
@Composable
private fun LyricsStage(
    lyrics: List<LyricLine>,
    activeLineState: State<Int>,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val lyricsKeyed = remember(lyrics) { LazyKeys.withOccurrence(lyrics) { it.id } }
    val reducedMotion = rememberReducedMotion()
    val fallbackHeightPx = with(LocalDensity.current) {
        (32.sp.toPx() + 24.dp.toPx()).toInt()
    }

    // Each scroll runs in its own child coroutine: LazyListState's scroll mutex
    // cancels an interrupted scroll, and a cancelled child must never be able
    // to kill this long-lived follow collector. The first emission is dropped
    // because the initial placement below already centres the opening line.
    LaunchedEffect(lyrics) {
        if (lyrics.isEmpty()) return@LaunchedEffect
        launch {
            withFrameNanos { }
            val initial = activeLineState.value
            if (initial in lyrics.indices) {
                listState.centreOnItem(initial, animate = false, fallbackHeightPx)
            } else {
                listState.scrollToItem(0)
            }
        }
        snapshotFlow { activeLineState.value }
            .drop(1)
            .collect { idx ->
                if (idx in lyrics.indices) {
                    launch {
                        withFrameNanos { }
                        listState.centreOnItem(idx, animate = !reducedMotion, fallbackHeightPx)
                    }
                }
            }
    }

    // Body: BoxWithConstraints(modifier = modifier) { val edgeInset = maxHeight * 0.4f ... }
}
```

Body of `BoxWithConstraints(modifier = modifier)` with `val edgeInset = maxHeight * 0.4f`, three branches:
- `isLoading`: centered `Box(Modifier.fillMaxSize())` with `CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)`.
- `lyrics.isEmpty()`: centered `Box(Modifier.fillMaxSize())` with `Text("No lyrics found for this track.", color = Color.White.copy(alpha = LyricsStyle.EmptyAlpha), fontSize = 15.sp, textAlign = TextAlign.Center)`.
- else: `LazyColumn(state = listState, modifier = Modifier.fillMaxSize().lyricsEdgeFade(), contentPadding = PaddingValues(vertical = edgeInset))` whose `itemsIndexed(items = lyricsKeyed, key = { _, item -> item.second }, contentType = { _, _ -> "lyric" })` renders `Text(item.first.text, ...)` (no `maxLines`/`overflow`, so long lines wrap):
  - `lineState = lyricLineState(index, activeLineState.value)`; `isActive = lineState == ACTIVE`.
  - colour `Color.White.copy(alpha = LyricsStyle.ActiveAlpha / UpcomingAlpha / PastAlpha)` for ACTIVE / UPCOMING / PAST (`// on artwork`).
  - `fontSize` 26.sp active else 20.sp; `lineHeight` 32.sp else 27.sp; `fontWeight` ExtraBold / SemiBold / Medium; `letterSpacing` `(-0.3).sp` active else `0.sp`; `textAlign = TextAlign.Start`.
  - modifier `Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).padding(vertical = 12.dp)`.

Add the two private helpers in the same file (algorithm pinned because the follow behaviour depends on measured item metrics and each child scroll must be cancellable without killing the collector):

```kotlin
/**
 * Puts [index]'s vertical centre at the viewport centre. Nearby lines use
 * measured layout info; a far target is first landed near the centre using
 * [fallbackHeightPx], then corrected against its measured height next frame.
 */
private suspend fun LazyListState.centreOnItem(
    index: Int,
    animate: Boolean,
    fallbackHeightPx: Int
) {
    val viewport = layoutInfo.viewportSize.height
    if (viewport <= 0) return
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) {
        scrollToItem(index, -((viewport - fallbackHeightPx) / 2))
        withFrameNanos { }
    }
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val delta = (item.offset + item.size / 2f) - viewport / 2f
    if (kotlin.math.abs(delta) < 1f) return
    if (animate) {
        animateScrollBy(
            delta,
            tween(LyricsStyle.ScrollMillis, easing = Motion.StandardEasing)
        )
    } else {
        scrollBy(delta)
    }
}

/**
 * Real alpha fade at the top/bottom 56 dp of the list: an offscreen layer and
 * a vertical `DstIn` mask reveal whatever backdrop sits behind the stage.
 */
private fun Modifier.lyricsEdgeFade(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fade = (LyricsStyle.EdgeFadeDp.dp.toPx() / size.height.coerceAtLeast(1f))
            .coerceIn(0f, 0.25f)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                fade to Color.Black,
                1f - fade to Color.Black,
                1f to Color.Transparent
            ),
            blendMode = BlendMode.DstIn
        )
    }
```

`PaddingValues(vertical = edgeInset)` uses the existing `androidx.compose.foundation.layout.*` import; `BoxWithConstraints` is in the same package. Do not wrap the list in a glass card; the old `LyricsPane` and its glass-modifier call are deleted.

- [ ] **Step 5: Verify compile and the full unit suite**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin` then `.\gradlew.bat --console=plain :app:testDebugUnitTest`

Expected: BUILD SUCCESSFUL; **274 tests**, 0 failures (271 + 3 LyricsStyleTest).

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/components/LyricsStyle.kt app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt app/src/test/kotlin/com/piroman/elara/ui/components/LyricsStyleTest.kt
git commit -m "feat: turn the lyrics pane into a full-screen lyrics stage"
```

---

### Task 4: Lyric tap-to-seek, manual browse pill and follow pause

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/LyricsStyle.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt` (stage call, `LyricsStage`, new `CurrentLinePill`)
- Modify: `app/src/test/kotlin/com/piroman/elara/ui/components/LyricsStyleTest.kt`

**Interfaces:**
- Consumes: `LyricsStage`, `LyricsStyle`, `centreOnItem`, `viewModel.seekTo(ms: Long)` (existing, unclamped).
- Produces:
  - `internal fun lyricSeekTargetMs(timeSeconds: Float, durationMs: Long): Long` in `LyricsStyle.kt`
  - private `@Composable fun LyricsStage(lyrics: List<LyricLine>, activeLineState: State<Int>, isLoading: Boolean, durationMs: Long, onSeek: (Long) -> Unit, modifier: Modifier = Modifier)`
  - private `@Composable fun CurrentLinePill(onClick: () -> Unit, modifier: Modifier = Modifier)`

- [ ] **Step 1: Add the failing seek-clamp test**

Add to `LyricsStyleTest.kt`:

```kotlin
    @Test
    fun `seek target clamps synthetic or out-of-range timestamps to the song`() {
        assertEquals(12_340L, lyricSeekTargetMs(12.34f, 180_000L))
        assertEquals(180_000L, lyricSeekTargetMs(999f, 180_000L)) // past end clamps to duration
        assertEquals(0L, lyricSeekTargetMs(-3f, 180_000L)) // negative clamps to 0
        assertEquals(185_000L, lyricSeekTargetMs(185f, 0L)) // unknown duration: raw non-negative ms
        assertEquals(0L, lyricSeekTargetMs(0f, 180_000L))
    }
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `.\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.ui.components.LyricsStyleTest"`

Expected: FAIL — unresolved `lyricSeekTargetMs`.

- [ ] **Step 3: Add `lyricSeekTargetMs` to `LyricsStyle.kt`**

```kotlin
/**
 * Seek target for tapping a lyric line. Plain (unsynced) lyrics carry synthetic
 * timestamps that can run past the song, so clamp to the duration when known;
 * with duration <= 0 keep the raw non-negative millisecond value.
 */
internal fun lyricSeekTargetMs(timeSeconds: Float, durationMs: Long): Long {
    val raw = (timeSeconds * 1000f).toLong().coerceAtLeast(0L)
    return if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
}
```

Run the targeted test again: PASS (4 tests in `LyricsStyleTest`).

- [ ] **Step 4: Modify `FullScreenPlayer.kt`**

Imports to add: `androidx.compose.animation.AnimatedVisibility`, `androidx.compose.animation.fadeIn`, `androidx.compose.animation.fadeOut`, `androidx.compose.foundation.clickable`, `androidx.compose.foundation.interaction.collectIsDraggedAsState`, `androidx.compose.material.icons.filled.MyLocation`, `androidx.compose.runtime.rememberCoroutineScope`.

(a) **Stage call** in the lyrics branch of the stage Crossfade:

```kotlin
LyricsStage(
    lyrics = lyrics,
    activeLineState = activeLineState,
    isLoading = lyricsLoading,
    durationMs = durationMs,
    onSeek = { viewModel.seekTo(it) },
    modifier = Modifier.fillMaxSize()
)
```

(b) **`LyricsStage` signature** adds `durationMs: Long, onSeek: (Long) -> Unit` before `modifier`.

(c) **Follow state** at the top of `LyricsStage` (after `fallbackHeightPx`):

```kotlin
val scope = rememberCoroutineScope()
var followActive by remember { mutableStateOf(true) }
val isDragged by listState.interactionSource.collectIsDraggedAsState()
LaunchedEffect(isDragged) { if (isDragged) followActive = false }
val showCurrentLine by remember(lyrics, activeLineState, followActive) {
    derivedStateOf { !followActive && activeLineState.value in lyrics.indices }
}
```

`followActive` resets to `true` on entering lyrics mode (the Crossfade disposes the branch when lyrics close) and on track change (`key(activeTrack.id)` recreates `LyricsStage`). In the follow collector change the emission guard to `if (idx in lyrics.indices && followActive)` — the collector reads the current state value on each emission, so pause/resume is immediately honoured.

(d) **Line tap-to-seek** in the `itemsIndexed` item `Text` modifier (Task 3's modifier becomes):

```kotlin
modifier = Modifier
    .fillMaxWidth()
    .clickable(onClickLabel = "Jump to this line") {
        followActive = true
        onSeek(lyricSeekTargetMs(line.time, durationMs))
        scope.launch {
            withFrameNanos { }
            listState.centreOnItem(index, animate = !reducedMotion, fallbackHeightPx)
        }
    }
    .defaultMinSize(minHeight = 48.dp)
    .padding(vertical = 12.dp)
```

If the seek changes the active line, the follow collector may also launch a centring child; `LazyListState`'s scroll mutex cancels the older child scroll and only that child is cancelled.

(e) **Current-line pill** inside the loaded `else` branch, after the `LazyColumn` (both are children of `BoxWithConstraints`, which is a `BoxScope`):

```kotlin
AnimatedVisibility(
    visible = showCurrentLine,
    enter = fadeIn(tween(Motion.Standard)),
    exit = fadeOut(tween(Motion.Quick)),
    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
) {
    CurrentLinePill(onClick = {
        followActive = true
        val idx = activeLineState.value
        if (idx in lyrics.indices) {
            scope.launch {
                withFrameNanos { }
                listState.centreOnItem(idx, animate = !reducedMotion, fallbackHeightPx)
            }
        }
    })
}
```

The pill lives only in the loaded, non-empty branch, and `showCurrentLine` also requires `activeLineState.value in lyrics.indices`, so it never appears while loading, on empty lyrics, or with `activeIndex < 0`. It is outside the `lyricsEdgeFade()` modifier so the fade never touches it.

(f) **Add `CurrentLinePill(onClick: () -> Unit, modifier: Modifier = Modifier)`** next to `LyricsStage`: an outer `Box(modifier.heightIn(min = 48.dp).clickable(onClickLabel = "Jump to current line", onClick = onClick), contentAlignment = Alignment.Center)` wrapping a `Row(Modifier.auraGlass(RoundedCornerShape(50), onArt = true).height(36.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp))` with `Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))` and `Text("Current line", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)` (both `// on artwork`).

- [ ] **Step 5: Verify compile and the full unit suite**

Run: `.\gradlew.bat --console=plain :app:compileDebugKotlin` then `.\gradlew.bat --console=plain :app:testDebugUnitTest`

Expected: BUILD SUCCESSFUL; **275 tests**, 0 failures.

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/components/LyricsStyle.kt app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt app/src/test/kotlin/com/piroman/elara/ui/components/LyricsStyleTest.kt
git commit -m "feat: add lyric seek, manual browse and Current line pill"
```

---

### Task 5: Release 1.19.0 (build 26) and handover

**Files:**
- Modify: `app/build.gradle:342-347` (version vars) and insert the changelog block above the `// 1.18.0 (build 25)` comment at `:172`
- Untracked (optional, never staged): `.workbuddy-ai/memory/MEMORY.md` lines 42-45 still say "dark variant deferred" — update that bullet to note runtime Light/Midnight Aura palettes (`theme_mode`, default System) and the full-screen lyrics stage. Do **not** `git add` this file.

**Steps:**

- [ ] **Step 1: Bump version and add changelog**

In `app/build.gradle`:

```groovy
versionCode = 26
versionName = "1.19.0"
```

Insert this comment block immediately above the `// 1.18.0 (build 25) ...` comment (indentation matches the existing changelog comments, 8 spaces):

```groovy
        // 1.19.0 (build 26) - Midnight Aura dark theme + full-screen lyrics.
        // Runtime Aura palette swaps the unchanged light values for the dark
        // aubergine/lilac set; System/Light/Dark selector in Player settings
        // (default System, persisted as `theme_mode`), night launch window,
        // palette-aware system bars. Lyrics become a full-screen stage over a
        // 0.68 scrim: large left-aligned lines, auto-centred active line,
        // tap-to-seek, manual browse + "Current line" pill, edge fades. No
        // playback, queue or lyric parser/data changes.
```

- [ ] **Step 2: Run the full release gate**

Run: `.\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug`

Expected: BUILD SUCCESSFUL; task `:app:verifyReleaseDex` ran and PASSED (it finalises `assembleRelease`), and both APKs were rebuilt.

- [ ] **Step 3: Verify test rollup and APK outputs**

```powershell
$rows = Get-ChildItem "app/build/test-results/testDebugUnitTest" -Filter "TEST-*.xml" | ForEach-Object {
    [xml]$d = Get-Content $_.FullName
    [pscustomobject]@{
        T = [int]$d.testsuite.tests
        F = [int]$d.testsuite.failures
        E = [int]$d.testsuite.errors
        S = [int]$d.testsuite.skipped
    }
}
$rows | Measure-Object -Property T, F, E, S -Sum | Select-Object -ExpandProperty Sum
Get-Item "app/build/outputs/apk/release/Elara.apk", "app/build/outputs/apk/debug/Elara-debug.apk" |
    Select-Object FullName, Length, LastWriteTime
git status --short
```

Expected: tests = **275**, failures = 0, errors = 0, skipped = 0; both APK files exist with fresh timestamps (release path `app/build/outputs/apk/release/Elara.apk`, debug path `app/build/outputs/apk/debug/Elara-debug.apk`); `git status --short` shows only `app/build.gradle` modified before the commit (and `.workbuddy-ai/` never listed). Record the exact release APK size for handover.

- [ ] **Step 4: Commit the release**

```powershell
git add app/build.gradle
git commit -m "release: Midnight Aura dark theme and full-screen lyrics 1.19.0"
```

- [ ] **Step 5: Handover (no branch merge/push yet)**

Report to the user: commits on `aura-redesign`; rulings made during implementation (including R-D1 `AuraOnArtInk` and any review rulings); test count (**275 passed**, 0 failures); release DEX gate result; APK paths (release `app/build/outputs/apk/release/Elara.apk` + debug `app/build/outputs/apk/debug/Elara-debug.apk`) and release size; the device checklist from spec §8.3 (theme setting basics, system follow, light parity, dark audit, system bars, cold start, lyrics layout/following, lyrics interaction). State that 1.19.0 stacks on the still-unmerged 1.18.0 branch, and ask the user for their choice: merge locally, push + PR, or keep the branch as-is — do not merge, push or delete anything without their answer.

---

## Self-Review Notes

- **Spec coverage:** §5.1–5.3 → Task 1; §5.4–5.6 → Task 2; §6.2–6.6 (layout, stage, scrim, typography, scrolling/edge fades, tap-to-seek, manual pause, pill) → Task 3 (layout/follow) + Task 4 (drag pause, pill, seek); §6.7–6.9 → Task 3; §7–§8 housekeeping and gates → Task 5. Non-composable reads discovered in recon (`AuraGlass.kt`, `FullScreenPlayer.kt` PlayerSystemBars, `FloatingPlayer.kt` ProgressBar) and the on-art FAB ink bug (R-D1) are assigned to Task 1. No changes to playback/parsers/models/queue/downloads.
- **Type consistency:** `AuraPalette` fields match every getter and test in Tasks 1/3; `LyricsStage` starts without `durationMs`/`onSeek` in Task 3 and is extended in Task 4; `lyricLineState` & `LyricLineState` match between `LyricsStyle.kt` and `FullScreenPlayer.kt`; `SegmentedChoice` is private to `PlayerSettingsScreen.kt` and used for both selectors.
- **Test count arithmetic:** 262 baseline − 3 old contrast tests + 6 new contrast tests + 3 AuraPalette + 3 ThemeMode + 3 LyricsStyle = 274 after Task 3, + 1 seek test in Task 4 = **275** after Task 5.
