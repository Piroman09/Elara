# Download Progress Indicators Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Surface live download progress on the song itself (rows, Home cards, full-screen player, overflow menu) and in a new "Downloading" section at the top of the Downloads screen.

**Architecture:** `DownloadManager.State.Downloading` carries its `Track` so the existing `states` map stays the single source of truth; pure `DownloadProgressFormat` helpers and `activeDownloads()` are the only new logic and are JVM-tested. One shared `AuraProgressBar` composable renders every bar (determinate animated fill or sliding indeterminate segment), and each surface reads the progress it already receives (or, in the player, a leaf composable collecting the flow itself).

**Tech Stack:** Kotlin, Jetpack Compose (BOM 2026.06.01, Material3 1.4.0), kotlinx.coroutines `StateFlow`, JUnit 4. No new dependencies.

**Spec:** `docs/superpowers/specs/2026-12-27-download-progress-design.md`

## Global Constraints

- No new Gradle dependencies; no changes to `AndroidManifest.xml`, `res/`, `proguard-rules.pro`, `verify-release-dex.gradle`, persistence/index/pending formats, Data Saver rules, playback, queue, lyrics, or theme token values.
- No cancel/pause/resume controls, no "Queued" state for "Download all", no inline error banners, no persistent global bar, no notifications, no change to polling intervals or the 5% direct-transfer gate.
- New non-artwork UI uses only Aura tokens (`AuraAccent`, `AuraAccentSoft`, `AuraAccentText`, `AuraTextPrimary`, `AuraTextSecondary`, `AuraSurface`, `AuraOutline`); artwork overlays use `Color.White` / `Color.White.copy(alpha = 0.28f)` / `Color.black.copy(alpha = 0.55f)`. Light Aura outside the new elements stays pixel-identical.
- Exact copy: menu `"Downloading…"` / `"Downloading… 42%"` (U+2026 ellipsis, one space before percent); player caption `"Downloading"`; Downloads section header `"Downloading"`; empty state `"Open the menu on any song and choose Download to keep it available without a connection."`
- Progress contract: `0f..1f` = known fraction; negative or `NaN` = unknown total → indeterminate bar and no percent label anywhere (never a fake `"0%"`).
- Target release `1.21.0` / `versionCode 28`. Baseline tests: 304 tests / 43 XML files; after Task 1: 315 tests / 44 XML files.
- Gate command (repo root): `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug`; must report `:app:verifyReleaseDex` OK.
- Stage explicit paths only; never stage `.workbuddy-ai/` or unrelated local WIP. Branch: `download-progress` off `main` (`492f23d`).

## Review Focus

1. **No `Content-Length` / unknown total** (`progress = -1f` from `watchSystem`, direct fallback, or resumed download): every surface must show an indeterminate bar and no percent — never `"0%"`, a negative percent, or an empty track. Pinned by Task 1 tests (`fraction`/`percent`/`label` null for negative, `NaN`, `-Infinity`) and Tasks 2–4 passing `DownloadProgressFormat.fraction/label` to `AuraProgressBar`/labels; device checklist 1, 7.
2. **Completion or failure while the user is looking at the song**: `Done`/`Error` must remove the inline bar/percent and the Downloads "Downloading" row immediately, and the menu must fall back to "Remove download" / "Download failed — retry". Pinned by Task 1 `activeDownloads` test (Done/Error filtered out) and the `as? DownloadManager.State.Downloading` gates in Tasks 2–4; device checklist 2, 3, 8.
3. **System download restored after the app is killed and reopened** (`reconcilePending` → `watchSystem`): must reappear at once with an indeterminate bar, then a percent once the agent reports a total, instead of staying invisible. Pinned by Task 1 Step 4's `watchSystem` initial-state requirement and its `Select-String` context check; device checklist 7.
4. **List-row height when progress replaces `extraLine`**: the progress line must add only 4 dp gap + 3 dp bar (20 + 16 + 4 + 3 = 43 dp ≤ 44 dp artwork) so the row does not jump, the percent label must not add height, and the source label must return when downloading ends. Pinned by Task 2's fixed-height Row + `wrapContentHeight(unbounded = true)` label + `else` extraLine contract; device checklist 1.
5. **Concurrent downloads / duplicates / batch**: each in-flight track has independent progress, `activeDownloads` lists each active id once in start order, duplicate copies on Home shelves all show the same state, and queued "Download all" tracks show nothing until their turn starts. Pinned by Task 1's order-preservation and replacement tests, Task 4's keyed items, and Task 3's per-card lookup; device checklist 4, 5.

---

### Task 1: Engine state + pure progress helpers

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/data/download/DownloadProgressFormat.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/data/download/DownloadManager.kt` (`State` lines 57–62; construction sites 252, 358, 537; `watchSystem` lines 341–344; append helper after `repairIndex` line 714)
- Test: `app/src/test/kotlin/com/piroman/elara/data/download/DownloadProgressFormatTest.kt`

**Interfaces:**
- Consumes: `com.piroman.elara.data.model.Track`, existing `DownloadManager.State`.
- Produces:
  - `DownloadManager.State.Downloading(val progress: Float, val track: Track) : State()`
  - `internal object DownloadProgressFormat { fun fraction(progress: Float): Float?; fun percent(progress: Float): Int?; fun label(progress: Float): String? }`
  - `internal fun activeDownloads(states: Map<String, DownloadManager.State>): List<DownloadManager.State.Downloading>`

- [ ] **Step 1: Write the failing test file**

Create `app/src/test/kotlin/com/piroman/elara/data/download/DownloadProgressFormatTest.kt`:

```kotlin
package com.piroman.elara.data.download

import com.piroman.elara.data.download.DownloadManager.State
import com.piroman.elara.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The progress bar and its label are the first numeric readout a user can catch
 * being wrong: "-1%" or a stuck "0%" on a download with no Content-Length is
 * obviously broken. These tests pin the indeterminate contract and the rounding
 * / clamping boundaries so every surface can share one formatter.
 */
class DownloadProgressFormatTest {

    private fun track(id: String) = Track(
        id = id,
        title = "Song $id",
        artist = "Artist $id",
        album = "Album",
        albumArt = "",
        audioUrl = "",
        duration = 100
    )

    @Test
    fun `fraction passes through values in range`() {
        assertEquals(0f, DownloadProgressFormat.fraction(0f)!!, 0f)
        assertEquals(0.42f, DownloadProgressFormat.fraction(0.42f)!!, 0f)
        assertEquals(1f, DownloadProgressFormat.fraction(1f)!!, 0f)
    }

    @Test
    fun `fraction is null for unknown totals`() {
        assertNull(DownloadProgressFormat.fraction(-1f))
        assertNull(DownloadProgressFormat.fraction(-0.01f))
        assertNull(DownloadProgressFormat.fraction(Float.NaN))
        assertNull(DownloadProgressFormat.fraction(Float.NEGATIVE_INFINITY))
    }

    @Test
    fun `fraction clamps values above one`() {
        assertEquals(1f, DownloadProgressFormat.fraction(1.5f)!!, 0f)
        assertEquals(1f, DownloadProgressFormat.fraction(Float.POSITIVE_INFINITY)!!, 0f)
    }

    @Test
    fun `percent rounds to the nearest whole percent`() {
        assertEquals(42, DownloadProgressFormat.percent(0.424f))
        assertEquals(43, DownloadProgressFormat.percent(0.426f))
    }

    @Test
    fun `percent covers the zero and hundred bounds`() {
        assertEquals(0, DownloadProgressFormat.percent(0f))
        assertEquals(0, DownloadProgressFormat.percent(0.004f))
        assertEquals(100, DownloadProgressFormat.percent(0.999f))
        assertEquals(100, DownloadProgressFormat.percent(1f))
        assertEquals(100, DownloadProgressFormat.percent(1.5f))
    }

    @Test
    fun `percent is null for unknown totals`() {
        assertNull(DownloadProgressFormat.percent(-1f))
        assertNull(DownloadProgressFormat.percent(Float.NaN))
    }

    @Test
    fun `label renders whole percent with a percent sign`() {
        assertEquals("0%", DownloadProgressFormat.label(0f))
        assertEquals("43%", DownloadProgressFormat.label(0.426f))
        assertEquals("100%", DownloadProgressFormat.label(1f))
    }

    @Test
    fun `label is null for unknown totals`() {
        assertNull(DownloadProgressFormat.label(-1f))
        assertNull(DownloadProgressFormat.label(Float.NaN))
    }

    @Test
    fun `activeDownloads keeps only downloading entries in insertion order`() {
        val a = track("a")
        val b = track("b")
        val c = track("c")
        val states = linkedMapOf<String, State>(
            a.id to State.Downloading(0.1f, a),
            b.id to State.Done,
            "err" to State.Error("boom"),
            c.id to State.Downloading(-1f, c)
        )

        val active = activeDownloads(states)

        assertEquals(listOf(a.id, c.id), active.map { it.track.id })
        assertEquals(0.1f, active[0].progress, 0f)
        assertEquals(a, active[0].track)
        assertEquals(-1f, active[1].progress, 0f)
        assertEquals(c, active[1].track)
    }

    @Test
    fun `activeDownloads keeps start order when a progress update replaces a value`() {
        val a = track("a")
        val b = track("b")
        val states = linkedMapOf<String, State>(a.id to State.Downloading(0.1f, a))
        states[b.id] = State.Downloading(0.05f, b)
        states[a.id] = State.Downloading(0.5f, a)

        val active = activeDownloads(states)

        assertEquals(listOf(a.id, b.id), active.map { it.track.id })
        assertEquals(0.5f, active[0].progress, 0f)
    }

    @Test
    fun `activeDownloads is empty when nothing is downloading`() {
        val a = track("a")
        assertTrue(activeDownloads(emptyMap()).isEmpty())
        assertTrue(activeDownloads(mapOf(a.id to State.Done)).isEmpty())
        assertTrue(activeDownloads(mapOf(a.id to State.Error("x"))).isEmpty())
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.data.download.DownloadProgressFormatTest"`

Expected: FAIL at compilation — unresolved `DownloadProgressFormat`, unresolved `activeDownloads`, and `State.Downloading(progress, track)` constructor mismatch.

- [ ] **Step 3: Implement `DownloadProgressFormat`**

Create `app/src/main/kotlin/com/piroman/elara/data/download/DownloadProgressFormat.kt` in package `com.piroman.elara.data.download`:

```kotlin
internal object DownloadProgressFormat {
    fun fraction(progress: Float): Float?
    fun percent(progress: Float): Int?
    fun label(progress: Float): String?
}
```

Rules (with a short KDoc like `DownloadSizeFormat`): `fraction` returns `null` when `progress < 0f || progress.isNaN()`, otherwise `progress.coerceIn(0f, 1f)`; `percent` is `fraction(progress)?.let { (it * 100f).roundToInt().coerceIn(0, 100) }`; `label` is `percent(progress)?.let { "$it%" }`. Import `kotlin.math.roundToInt`.

- [ ] **Step 4: Modify `DownloadManager.kt`**

1. Change the state class to `data class Downloading(val progress: Float, val track: Track) : State()`; update its KDoc line to note the track is carried for the Downloads list.
2. Update the three construction sites to pass `track`: `doDownload` line 252 → `State.Downloading(-1f, track)`; `watchSystem` line 358 → `State.Downloading(bytes.toFloat() / total, track)`; `transferDirect` line 537 → `State.Downloading(soFar.toFloat() / total, track)`.
3. In `watchSystem(track, downloadId, final)`, make the first statement `setState(track.id, State.Downloading(-1f, track))` (before `savePending`). This makes a download resumed by `reconcilePending()` visible immediately, indeterminate until the agent reports a total.
4. After `repairIndex` at the end of the file, add with KDoc: `internal fun activeDownloads(states: Map<String, DownloadManager.State>): List<DownloadManager.State.Downloading> = states.values.filterIsInstance<DownloadManager.State.Downloading>()` — map order is start order because `setState` copies to a `LinkedHashMap`; each active id appears once because the map is keyed by id.
5. Change nothing else: no polling, persistence, format, queueing, or Data Saver changes.

- [ ] **Step 5: Run the tests and inspect the `watchSystem` guard**

Run: `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:testDebugUnitTest --tests "com.piroman.elara.data.download.*"`

Expected: PASS — 11 new tests plus the existing `DownloadIndexRepairTest` and `DownloadSizeFormatTest`.

Run: `Select-String -Path app\src\main\kotlin\com\piroman\elara\data\download\DownloadManager.kt -Pattern "private suspend fun watchSystem" -Context 0,3`

Expected: the next line is `setState(track.id, State.Downloading(-1f, track))`.

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/data/download/DownloadManager.kt app/src/main/kotlin/com/piroman/elara/data/download/DownloadProgressFormat.kt app/src/test/kotlin/com/piroman/elara/data/download/DownloadProgressFormatTest.kt
git commit -m "feat: model download progress with track and percent helpers"
```

---

### Task 2: Shared `AuraProgressBar`, list-row progress, overflow-menu progress

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraProgressBar.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/AuraRow.kt` (signature lines 54–69; text column lines 113–142)
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/SearchScreen.kt` (`SearchTrackItem`, lines 234–283)
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/TrackContextMenu.kt` (lines 147–161)

**Interfaces:**
- Consumes: `DownloadProgressFormat.fraction/label` (Task 1), `DownloadManager.State.Downloading.progress`, `rememberReducedMotion()` from `ui/components/LiveSpectrumBars.kt` (same package).
- Produces: `@Composable fun AuraProgressBar(progress: Float?, modifier: Modifier = Modifier, color: Color = AuraAccent, trackColor: Color = AuraAccentSoft)`; `AuraRow(..., extraLine: String? = null, progress: Float? = null, ...)`.

- [ ] **Step 1: Create `AuraProgressBar.kt`**

Implement the exact signature above in package `com.piroman.elara.ui.components`. `progress == null` means indeterminate; a non-null value is clamped to `0f..1f` before drawing. Pinned behaviour:

- Draw the full-width track in `trackColor` as a pill (`RoundedCornerShape(percent = 50)` or Canvas rounded rect with corner radius = height / 2). Height comes entirely from the caller's `modifier` (`3.dp` in rows/cards/player, `4.dp` in Downloads).
- Determinate: clip a `color` fill to the fraction of width, animated by `animateFloatAsState(targetValue = clamped, animationSpec = tween(450, easing = LinearEasing), label = "progressFill")` so the 600 ms poll reads as smooth motion.
- Indeterminate: shift a segment `0.30f` of the track width from fully off the start edge to fully off the end edge using `x = (width + segmentWidth) * phase - segmentWidth`; `phase` loops `0f..1f` with `rememberInfiniteTransition`, `infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart)`. When `rememberReducedMotion()` is true, do not start the infinite transition: draw a static `0.35f`-wide segment at the start. (A `Canvas` drawing both track and fill/segment with `drawRoundRect` is the simplest way to honour the pill shape and height; read `phase` inside the draw lambda so the 60 fps loop does not recompose.)
- Accessibility: apply `Modifier.progressSemantics(clamped)` when determinate and `Modifier.progressSemantics()` when indeterminate (`androidx.compose.foundation.progressSemantics`, verified present in Foundation 1.11.4). Do not set `liveRegion` or a changing `stateDescription` — progress ticks must not interrupt TalkBack.
- KDoc: one short paragraph on the indeterminate contract and reduced-motion fallback.
- Do not change `LiveSpectrumBars.kt` or `rememberReducedMotion()`.

- [ ] **Step 2: Add the optional progress line to `AuraRow`**

Add `progress: Float? = null` immediately after `extraLine` in the signature (default `null` keeps every existing caller unchanged). In the text `Column`, keep the title (20 sp line height) and subtitle (16 sp line height) untouched, then replace the `extraLine?.let { ... }` block with:

- When `progress != null`: a `Spacer(Modifier.height(4.dp))`, then a fixed-height `Row(modifier = Modifier.fillMaxWidth().height(3.dp), verticalAlignment = Alignment.CenterVertically)`.
  - Bar: `AuraProgressBar(progress = DownloadProgressFormat.fraction(progress), modifier = Modifier.weight(1f).fillMaxHeight())` (default Aura colours).
  - When `val label = DownloadProgressFormat.label(progress)` is non-null: `Spacer(Modifier.width(8.dp))` and `Text(text = label, color = AuraTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.End, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"), modifier = Modifier.widthIn(min = 34.dp).wrapContentHeight(unbounded = true))`.
  - The fixed 3 dp Row plus `wrapContentHeight(unbounded = true)` on the label is load-bearing: the 11 sp label overflows the 3 dp line visually (centred) without contributing height, so the text column grows by only 4 + 3 = 7 dp → 20 + 16 + 7 = 43 dp ≤ 44 dp artwork and the row height does not jump. `LocalTextStyle.current.copy(fontFeatureSettings = "tnum")` keeps Inter and makes digits tabular; `widthIn(min = 34.dp)` with end alignment keeps the bar from shifting as 1-digit becomes 2/3-digit.
  - When progress is indeterminate (`label == null`), render the bar only (no spacer, no label).
- When `progress == null`: the existing `extraLine?.let { ... }` unchanged, so the source label returns as soon as the download finishes or fails.

Add needed imports (`fillMaxHeight`, `height`, `widthIn`, `wrapContentHeight`, `TextAlign`, `LocalTextStyle`, `DownloadProgressFormat`). Note Material3 `Text` has no `fontFeatureSettings` parameter — it must go through `style`.

- [ ] **Step 3: Pass progress from `SearchTrackItem` (covers Search, Playlist detail, Browse)**

In `SearchScreen.kt`'s `SearchTrackItem`, compute `val downloading = downloadState as? DownloadManager.State.Downloading` and pass `progress = downloading?.progress` to `AuraRow`; leave `extraLine = if (showSource) track.source.label else null` as is. No changes in `PlaylistDetailScreen.kt` or `BrowsePlaylistScreen.kt` — they already hoist `downloadState` into `SearchTrackItem`.

- [ ] **Step 4: Upgrade the overflow-menu item in `TrackContextMenu.kt`**

In the `downloadState is DownloadManager.State.Downloading` branch: compute `val label = DownloadProgressFormat.label(downloadState.progress)` and `val fraction = DownloadProgressFormat.fraction(downloadState.progress)`. Menu text becomes `if (label != null) "Downloading… $label" else "Downloading…"` and keeps `color = AuraTextSecondary`. The leading icon stays `Modifier.size(16.dp)` and `strokeWidth = 2.dp` with `color = AuraTextPrimary`: when `fraction != null` use the determinate overload `CircularProgressIndicator(progress = { fraction }, ...)`, otherwise the existing indeterminate overload. Keep `onClick = {}` and its comment. Add the `DownloadProgressFormat` import.

- [ ] **Step 5: Verify compile and tests**

Run: `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`

Expected: BUILD SUCCESSFUL; 315 tests pass. Review check: `AuraRow` passes only `fraction`/`label` results (never raw negative progress) to the bar/text; `SearchTrackItem` maps `Done`/`Error`/`null` to `progress = null`; menu text uses U+2026.

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/components/AuraProgressBar.kt app/src/main/kotlin/com/piroman/elara/ui/components/AuraRow.kt app/src/main/kotlin/com/piroman/elara/ui/screens/SearchScreen.kt app/src/main/kotlin/com/piroman/elara/ui/components/TrackContextMenu.kt
git commit -m "feat: add AuraProgressBar and list/menu download progress"
```

---

### Task 3: Home card overlay and full-screen player progress leaf

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/HomeScreen.kt` (`HomeTrackCard`, lines 841–962; imports lines 24–26, 47–60)
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt` (insert call after line 472; define leaf below `FullScreenPlayer`; imports lines 30–36, 45–60, 93–110)

**Interfaces:**
- Consumes: `AuraProgressBar` and `AuraRow` conventions (Task 2), `DownloadProgressFormat.fraction/label`, `DownloadManager.State.Downloading`.
- Produces: `@Composable private fun PlayerDownloadProgress(trackId: String, states: StateFlow<Map<String, DownloadManager.State>>)` in `FullScreenPlayer.kt`; no public API.

- [ ] **Step 1: Add the overlay inside `HomeTrackCard`'s artwork box**

At the top of `HomeTrackCard`, compute `val downloading = downloadState as? DownloadManager.State.Downloading`. Inside the artwork `Box` (the one clipped to `RoundedCornerShape(12.dp)`), place the following **after** the existing `AnimatedContent` now-playing block and **before** the box closes, so it is clipped by the artwork corners, drawn above the artwork and now-playing scrim, and below the raised outline border / `TrackContextMenu` in the outer `Box`:

- Only when `downloading != null`:
  - Bottom scrim: `Box` with `Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))`.
  - Bar: `AuraProgressBar(progress = DownloadProgressFormat.fraction(downloading.progress), color = Color.White, trackColor = Color.White.copy(alpha = 0.28f), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp))`.
  - Percent pill only when `val label = DownloadProgressFormat.label(downloading.progress)` is non-null: `Row` with `Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(percent = 50)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 3.dp)`, vertical centred, containing `Icon(Icons.Default.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))`, `Spacer(Modifier.width(2.dp))`, and `Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))`.
- Click, long-press, raised border, now-playing border/equalizer, and `TrackContextMenu` behaviour stay unchanged. When `downloadState` is not `Downloading` (null/Done/Error) nothing is added and the existing layout is pixel-identical.
- Add imports: `androidx.compose.material.icons.filled.Download`, `com.piroman.elara.ui.components.AuraProgressBar`, `com.piroman.elara.data.download.DownloadProgressFormat` (`LocalTextStyle` comes with the existing `material3.*` import).

- [ ] **Step 2: Insert the player progress leaf call**

In `FullScreenPlayer`, insert `PlayerDownloadProgress(trackId = activeTrack.id, states = viewModel.downloadStates)` between the title/artist `Row` (closing at line 472) and `Spacer(modifier = Modifier.height(20.dp))` (line 474). This position is outside the `Crossfade` stage, so the row is visible in both artwork mode and lyrics mode. Do not move or modify the existing `downloadStates` delegate at line 152 (the overflow menu still uses it).

- [ ] **Step 3: Implement `PlayerDownloadProgress`**

Define below `FullScreenPlayer`:

```kotlin
@Composable
private fun PlayerDownloadProgress(
    trackId: String,
    states: StateFlow<Map<String, DownloadManager.State>>
)
```

Pinned behaviour:

- `val downloadStates by states.collectAsState()`; `val downloading = downloadStates[trackId] as? DownloadManager.State.Downloading ?: return` — when not downloading it emits nothing, leaving the existing spacing pixel-identical. Because it collects the flow itself, 600 ms ticks recompose only this leaf, not the player.
- While downloading: a `Column(Modifier.fillMaxWidth())` with `Spacer(Modifier.height(10.dp))`, then a `Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically)` containing: `Icon(Icons.Default.Download, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))`; `Spacer(Modifier.width(6.dp))`; `Text("Downloading", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1)`; `Spacer(Modifier.width(10.dp))`; `AuraProgressBar(progress = DownloadProgressFormat.fraction(downloading.progress), color = Color.White, trackColor = Color.White.copy(alpha = 0.28f), modifier = Modifier.weight(1f).height(3.dp))`; and when `DownloadProgressFormat.label(downloading.progress)` is non-null: `Spacer(Modifier.width(8.dp))` plus `Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.End, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"), modifier = Modifier.widthIn(min = 34.dp))`.
- KDoc: one short paragraph explaining the leaf owns its flow collection so progress ticks never recompose the whole player.
- Add imports: `androidx.compose.material.icons.filled.Download`, `androidx.compose.material3.LocalTextStyle`, `com.piroman.elara.data.download.DownloadManager`, `com.piroman.elara.data.download.DownloadProgressFormat`, `kotlinx.coroutines.flow.StateFlow` (`widthIn` is covered by the existing `layout.*` import).

- [ ] **Step 4: Verify compile and tests**

Run: `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`

Expected: BUILD SUCCESSFUL; 315 tests pass. Review check: the leaf returns before emitting for null/Done/Error; Home overlay is inside the clipped artwork box and missing when not downloading; no Aura token colours changed.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/screens/HomeScreen.kt app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt
git commit -m "feat: show download progress on Home cards and the full-screen player"
```

---

### Task 4: Downloads screen "Downloading" section, empty-state rule, copy fix, dead file removal

**Files:**
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/screens/DownloadsScreen.kt` (imports lines 3–57; composable lines 81–264)
- Delete: `app/src/main/kotlin/com/piroman/elara/ui/components/DownloadButton.kt`

**Interfaces:**
- Consumes: `activeDownloads(Map<String, DownloadManager.State>)` (Task 1), `DownloadProgressFormat.fraction/label`, `AuraProgressBar` (Task 2), `AuraSectionHeader(text, bottomPadding = ...)`, `AuraAccentText`.
- Produces: private `@Composable private fun DownloadingRow(track: Track, progress: Float)` in `DownloadsScreen.kt`; no public API.

- [ ] **Step 1: Add the Downloading section and empty-state rule**

In `DownloadsScreen`:

- Compute `val active = remember(downloadStates) { activeDownloads(downloadStates) }` beside `tracks`.
- LazyColumn order becomes: (1) existing title item; (2) if `active.isNotEmpty()`:
  - `item(key = "downloading-header") { AuraSectionHeader(text = "Downloading", bottomPadding = 10.dp) }`
  - `items(items = active, key = { "downloading-${it.track.id}" }, contentType = { "downloading" }) { downloading -> DownloadingRow(track = downloading.track, progress = downloading.progress) }` — the `"downloading-"` prefix keeps these keys distinct from `LazyKeys.withOccurrence` saved-row keys.
  - `item(key = "downloading-gap") { Spacer(modifier = Modifier.height(8.dp)) }`
  (3) existing `"summary"` card item unchanged, including its hand-drawn usage bar; (4) empty-state/saved list.
- Empty-state rule: show the `"empty"` placeholder only when `tracks.isEmpty() && active.isEmpty()`. With active downloads and nothing saved, render the Downloading section and the `0 songs` summary card but no placeholder. Keep the `else` branch (actions + saved rows) keyed on `tracks.isNotEmpty()` exactly as today.
- Replace the placeholder's second line with the exact copy `"Open the menu on any song and choose Download to keep it available without a connection."` (split across concatenated strings like the current line).
- Add `DownloadingRow(track: Track, progress: Float)` as a private composable:
  - `Column(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp))`, not clickable.
  - First `Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically)`: title `Text(track.title, color = AuraTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))`; then when `DownloadProgressFormat.label(progress)` is non-null: `Spacer(Modifier.width(12.dp))` and `Text(label, color = AuraAccentText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))` (right-aligned by the weighted title; omitted while indeterminate).
  - `Text(track.artist, color = AuraTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)`.
  - `Spacer(Modifier.height(8.dp))`, then `AuraProgressBar(progress = DownloadProgressFormat.fraction(progress), modifier = Modifier.fillMaxWidth().height(4.dp))` (default AuraAccent on AuraAccentSoft).
- Add imports: `androidx.compose.foundation.layout.width`, `androidx.compose.material3.LocalTextStyle`, `androidx.compose.ui.text.style.TextOverflow`, `com.piroman.elara.data.download.DownloadProgressFormat`, `com.piroman.elara.data.download.activeDownloads`, `com.piroman.elara.ui.components.AuraProgressBar`, `com.piroman.elara.ui.components.AuraSectionHeader`, `com.piroman.elara.ui.theme.AuraAccentText`.

- [ ] **Step 2: Remove the dead component**

Run: `git rm app/src/main/kotlin/com/piroman/elara/ui/components/DownloadButton.kt`

Then confirm `git grep -n "DownloadButton" -- app/src` returns nothing (it had no call sites before removal and the compile in the next step proves none remain).

- [ ] **Step 3: Verify compile and tests**

Run: `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain :app:compileDebugKotlin :app:testDebugUnitTest`

Expected: BUILD SUCCESSFUL; all 315 tests pass. Review check: section appears only when `active` is non-empty; placeholder hidden when only active downloads exist; summary card unchanged; exact copy string matches.

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/kotlin/com/piroman/elara/ui/screens/DownloadsScreen.kt
git commit -m "feat: add Downloading section to Downloads and remove dead DownloadButton"
```

(`git rm` already staged the deletion of `DownloadButton.kt`.)

---

### Task 5: Version 1.21.0, changelog, full release gate

**Files:**
- Modify: `app/build.gradle` (insert changelog block above line 172; `versionCode`/`versionName` lines 366–367)

**Interfaces:**
- Consumes: all previous tasks; release APK from `assembleRelease`.
- Produces: release APK `app/build/outputs/apk/release/Elara.apk` with versionCode 28 / versionName 1.21.0; debug APK; green test/DEX gate.

- [ ] **Step 1: Add the 1.21.0 changelog block and bump the version**

Insert directly above the existing `// 1.20.0 (build 27)` block in `app/build.gradle` (same indentation):

```groovy
        // 1.21.0 (build 28) - Download progress. Every song that is downloading
        // now shows live progress where it appears: list rows (Search, playlist
        // detail, Browse) replace their source line with a 3 dp bar and whole
        // percent, Home cards add a bottom-edge bar and on-artwork percent pill,
        // the full-screen player shows a labelled "Downloading" bar under the
        // artist (artwork and lyrics modes), the overflow menu says
        // "Downloading… N%", and the Downloads screen gains a "Downloading"
        // section above the saved summary (title, artist, bar, percent; start
        // order). Unknown totals show an indeterminate bar and no percent; a
        // system download resumed after an app restart reappears immediately;
        // reduced motion keeps the indeterminate bar static. The Downloads
        // empty-state copy now points at the menu ("Download") instead of a
        // non-existent icon, and the unused DownloadButton.kt is removed. No
        // new dependencies and no data-format, manifest, playback or theme
        // changes.
```

Change `versionCode = 27` to `versionCode = 28` and `versionName = "1.20.0"` to `versionName = "1.21.0"`.

- [ ] **Step 2: Run the full gate**

Run: `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain testDebugUnitTest assembleRelease assembleDebug`

Expected: BUILD SUCCESSFUL; output includes `:app:verifyReleaseDex` OK; release and debug APKs are produced.

- [ ] **Step 3: Verify test totals, XML count, and APK version**

Run:

```powershell
$xmls = Get-ChildItem app\build\test-results\testDebugUnitTest\TEST-*.xml
"xml=$($xmls.Count) tests=$(($xmls | ForEach-Object { ([xml](Get-Content $_.FullName)).testsuite.tests | Measure-Object -Sum).Sum)"
& "D:\Tools\android-sdk\build-tools\37.0.0\aapt.exe" dump badging app\build\outputs\apk\release\Elara.apk | Select-String "^package:"
Test-Path app\build\outputs\apk\release\Elara.apk, app\build\outputs\apk\debug\Elara-debug.apk
```

Expected: `xml=44 tests=315`; package line shows `versionCode='28' versionName='1.21.0'`; release APK exists (debug output path may be `Elara-debug.apk` under `app\build\outputs\apk\debug\`, confirm with `Get-ChildItem app\build\outputs\apk\debug`). `git status --short` shows only `app/build.gradle` modified.

- [ ] **Step 4: Commit**

```powershell
git add app/build.gradle
git commit -m "release: download progress 1.21.0"
```

Device checklist (spec §8 items 1–12) is manual on the user's phone after this gate; do not claim UI behaviour verified from the JVM tests alone.

---

### Task 6: Merge to `main` and publish GitHub Release `v1.21.0`

**Files:** none (release operation).

**Interfaces:**
- Consumes: Task 5's green gate and its `app/build/outputs/apk/release/Elara.apk` (do not rebuild afterwards; the uploaded bytes must be the gated APK).
- Produces: fast-forwarded/pushed `main`, annotated tag `v1.21.0`, published non-draft non-prerelease GitHub Release `ELARA v1.21.0` with asset `Elara-v1.21.0.apk`, verified unauthenticated via `releases/latest`.

- [ ] **Step 1: Confirm branch state**

Run: `git status --short` (expected empty) and `git log --oneline main..HEAD` (expected: design commit, Tasks 1–4 feature commits, Task 5 release commit).

- [ ] **Step 2: Merge into `main` and push**

Repo history is linear, so fast-forward:

```powershell
git checkout main
git merge --ff-only download-progress
git push origin main
```

Expected: both pushes succeed; `main` == `origin/main` at the Task 5 commit; no merge commit created.

- [ ] **Step 3: Record the APK digest and push the tag**

```powershell
Get-FileHash app\build\outputs\apk\release\Elara.apk -Algorithm SHA256
(Get-Item app\build\outputs\apk\release\Elara.apk).Length
git tag -a v1.21.0 -m "Elara v1.21.0"
git push origin v1.21.0
```

Note: the APK is still signed by the committed debug keystore (same key as 1.20.0, so the in-app updater accepts it). Record the SHA-256 and length for Step 5.

- [ ] **Step 4: Publish the GitHub Release and upload the APK**

PAT is read from git credential fill and must never be echoed or committed:

```powershell
$env:GCM_INTERACTIVE = "never"
$cred = ("protocol=https`nhost=github.com`n`n" | git credential fill)
$token = ($cred | Where-Object { $_ -like "password=*" }) -replace '^password=', ''
$headers = @{
    Authorization = "Bearer $token"
    Accept = "application/vnd.github+json"
    "X-GitHub-Api-Version" = "2022-11-28"
    "User-Agent" = "Elara-release"
}
$body = @{
    tag_name   = "v1.21.0"
    name       = "ELARA v1.21.0"
    draft      = $false
    prerelease = $false
    body       = "## Download progress`n`n- Live progress bar and whole percent on the song itself: Search / playlist / Browse rows, Home cards, the full-screen player (artwork and lyrics modes), and the overflow menu (`Downloading… N%`).`n- Downloads screen gains a **Downloading** section above the saved list with title, artist, bar and percent, in start order.`n- Unknown total sizes show an indeterminate bar and no percent; downloads resumed after an app restart reappear immediately.`n- The Downloads empty-state copy now points to the menu's Download action; the unused DownloadButton was removed.`n- No new dependencies and no data-format, manifest, playback or theme changes.`n`nExisting 1.20.0 users will be offered this update automatically via the in-app updater."
} | ConvertTo-Json
$release = Invoke-RestMethod -Method Post -Uri "https://api.github.com/repos/Piroman09/Elara/releases" -Headers $headers -Body $body -ContentType "application/json"
Invoke-WebRequest -Method Post -Uri "https://uploads.github.com/repos/Piroman09/Elara/releases/$($release.id)/assets?name=Elara-v1.21.0.apk" -Headers $headers -InFile "app\build\outputs\apk\release\Elara.apk" -ContentType "application/vnd.android.package-archive" -UseBasicParsing
```

- [ ] **Step 5: Verify the published release without auth**

`releases/latest` can lag about 60 s (observed with 1.20.0); retry if it still shows the previous tag.

```powershell
$rel = Invoke-RestMethod -Uri "https://api.github.com/repos/Piroman09/Elara/releases/latest" -Headers @{ "User-Agent" = "Elara-verify"; Accept = "application/vnd.github+json" }
$rel.tag_name
$rel.assets | Select-Object name, size, digest
$asset = $rel.assets | Where-Object { $_.name -eq "Elara-v1.21.0.apk" }
Invoke-WebRequest -Uri $asset.browser_download_url -OutFile "C:\Users\umang\AppData\Local\Temp\opencode\Elara-v1.21.0.apk" -UseBasicParsing
Get-FileHash "C:\Users\umang\AppData\Local\Temp\opencode\Elara-v1.21.0.apk" -Algorithm SHA256
```

Expected: `$rel.tag_name` is `v1.21.0`; exactly one asset named `Elara-v1.21.0.apk`; asset `size` equals the local length from Step 3; asset `digest` is `sha256:<local hash>`; the downloaded file's SHA-256 equals the local hash. Do not publish a second release; if the asset upload failed, delete/replace the asset on the created release rather than creating a new tag.
