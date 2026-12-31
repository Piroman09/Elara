# Shareable Lyric Cards Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn a long-pressed lyric line in full-screen Lyrics into a branded 4:5 image card that can be shared through Android's share sheet or saved to `Pictures/Elara`.

**Architecture:** Pure selection/copy rules in `LyricCardRules`; Android Canvas rendering in `LyricCardRenderer` (reusing Coil and bundled Inter fonts); cache/gallery I/O in `LyricCardStore`; one Compose bottom sheet `LyricShareSheet`; `FullScreenPlayer` only adds a long-press callback and snapshot state. Preview, share and save all use the same rendered bitmap.

**Tech Stack:** Kotlin, Jetpack Compose Material3, Android Canvas/StaticLayout, Coil 2.5, FileProvider, MediaStore, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-31-shareable-lyric-cards-design.md`

## Global Constraints

- Android-only app; no web/backend work and no new Gradle dependencies.
- Do not change existing lyric geometry, tap-to-seek, scrim, or bottom controls; long-press is the only added lyric gesture.
- Use real `Track` and `LyricLine` data only; artwork/meta fallbacks must not fabricate content.
- Release asset naming, version (`1.22.2`, code 31), signing and updater stay untouched.
- Stage explicit paths only; never stage `.superpowers/` or `.workbuddy-ai/`.
- Gradle gates run with `$env:JAVA_HOME="D:\Tools\jdk-21"; .\gradlew.bat --console=plain ...`.

## Review Focus

- Long-pressing the last line, a line next to blank/instrumental gaps, or a short/very long line: selection must stay within available non-blank lines and never crash.
- Missing or failed album artwork and blank title/artist fields: card must still render readable fallbacks.
- API 26–28 save path without permission granted, and permission denial: must prompt once, not crash, and report clearly when denied.
- Share chooser on API 26–34: image URI must be readable by the target through FileProvider grants and have a PNG-valid cache file.
- Rapid line-chip changes or dismissing the sheet mid-render: no stale bitmap overwrite, cancellation swallowed, or leaked coroutine state.

---

### Task 1: Lyric Card Rules

**Files:**
- Create: `app/src/test/kotlin/com/piroman/elara/ui/lyriccard/LyricCardRulesTest.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/lyriccard/LyricCardRules.kt`

**Interfaces:**
- Consumes: `Track`, `LyricLine`.
- Produces: `LyricCardRules.selectLines(lyrics, startIndex, count): List<String>`, `lineCountOptions(lyrics, startIndex): List<Int>`, `shareCaption(track, lines): String`, `fileName(timestampMs): String`, `LyricShareRequest(track, lyrics, lineIndex)`.

- [ ] **Step 1: Write failing tests** covering line selection across blank gaps, end-of-list clamping, OOB/blank start, count 1–3 clamp, line-count options, share caption fallbacks, and `.png` filename.
- [ ] **Step 2: Run the test class; confirm RED** (`Unresolved reference: LyricCardRules` / `LyricShareRequest`).
- [ ] **Step 3: Implement `LyricCardRules` and `LyricShareRequest`** in the `com.piroman.elara.ui.lyriccard` package.
- [ ] **Step 4: Re-run the test class; confirm GREEN.**
- [ ] **Step 5: Commit** the test and rules file.

### Task 2: Renderer and Storage Plumbing

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/lyriccard/LyricCardRenderer.kt`
- Create: `app/src/main/kotlin/com/piroman/elara/ui/lyriccard/LyricCardStore.kt`
- Modify: `app/src/main/AndroidManifest.xml` (add `WRITE_EXTERNAL_STORAGE` maxSdk 28)
- Modify: `app/src/main/res/xml/update_paths.xml` (add `cache-path` for `lyric_cards/`)

**Interfaces:**
- Consumes: `LyricCardRules`, `Track`, `LyricShareRequest`.
- Produces: `suspend fun LyricCardRenderer.render(context, track, lines): Bitmap`; `LyricCardStore.writeShareFile`, `shareIntent`, `saveToGallery`.

- [ ] **Step 1: Implement renderer** (`Width = 1080`, `Height = 1350`; Coil artwork load with `allowHardware(false)`; Canvas card as designed; StaticLayout auto-fit; fallback gradient).
- [ ] **Step 2: Implement store** (FileProvider cache share URI + pruning; Q+ MediaStore pending insert; O/P public Pictures write + media scan).
- [ ] **Step 3: Update manifest and FileProvider paths.**
- [ ] **Step 4: Compile** with `compileDebugKotlin`; confirm build success.
- [ ] **Step 5: Commit** the renderer/store/manifest/xml changes.

### Task 3: Sheet UI and Full-Screen Player Wiring

**Files:**
- Create: `app/src/main/kotlin/com/piroman/elara/ui/lyriccard/LyricShareSheet.kt`
- Modify: `app/src/main/kotlin/com/piroman/elara/ui/components/FullScreenPlayer.kt`

**Interfaces:**
- Consumes: Task 1 rules and Task 2 renderer/store.
- Produces: `LyricShareSheet(request, onDismissRequest)`; long-press on lyric rows sets `lyricShareRequest`.

- [ ] **Step 1: Implement `LyricShareSheet`** using `ElaraSheet`: live preview from rendered bitmap, line-count chips, Share and Save actions, loading/error/retry, permission launcher, toasts, accessibility semantics.
- [ ] **Step 2: Wire `FullScreenPlayer`** with `combinedClickable` long-press, snapshot request state, back handling, and sheet display outside the player Box.
- [ ] **Step 3: Compile debug + run existing `LyricsStyleTest`/new rules tests.**
- [ ] **Step 4: Commit** the sheet and player wiring.

### Task 4: Docs and Full Verification

**Files:**
- Modify: `README.md` (mention lyric cards in the feature list)
- Include design/plan docs.

- [ ] **Step 1: Update README feature copy** concisely.
- [ ] **Step 2: Run full gate** `testDebugUnitTest assembleRelease assembleDebug :app:verifyReleaseDex`; expect `BUILD SUCCESSFUL` and all tests passing.
- [ ] **Step 3: Review diff/status;** ensure no ignored artifacts or version bump/asset naming changes were staged.
- [ ] **Step 4: Commit** README/docs and report build outputs + branch state for owner review (no push/release).
