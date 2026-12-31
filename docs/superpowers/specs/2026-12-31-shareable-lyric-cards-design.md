# Shareable Lyric Cards — Design

## Goal

Let listeners turn the lyric line they are looking at into a polished, shareable image card built from real Elara track data and album artwork.

## User Flow

1. In full-screen Now Playing with Lyrics open, long-press any non-blank lyric line.
2. A bottom sheet opens with a live 4:5 card preview and 1–3 line chips (only counts that exist from the pressed line onward).
3. The pressed line is the first line. Additional lines extend downward, skipping blank/instrumental gaps and stopping at the end of the lyrics.
4. **Share** writes a PNG to app cache and opens the Android share sheet with the image plus a short caption.
5. **Save** writes the PNG to `Pictures/Elara` and shows a confirmation toast. Android 10+ uses scoped MediaStore storage without a permission; Android 8–9 asks for `WRITE_EXTERNAL_STORAGE` once.

## Card Design

- 1080 × 1350 px (4:5), PNG, full-bleed.
- Blurred album-art wash from real artwork over a deep ink base, with a dark vertical scrim and soft Elara-violet glow for consistent text contrast.
- Top row: Elara spark + `ELARA` wordmark on the left, `LYRICS` on the right.
- Centre: violet opening quote mark and the selected lyric line(s) in Inter Bold, auto-fitted to the available width/height.
- Footer: thin divider, rounded album-art thumbnail, track title and artist in Inter.
- Missing artwork falls back to the ink/violet gradient; missing metadata gets plain fallbacks.
- The preview displays the exact rendered bitmap, so the preview and shared/saved file cannot diverge.

## Interaction & Accessibility

- Existing lyric geometry, text sizes, padding and tap-to-seek behaviour stay unchanged. Only a long-press action is added to the existing lyric row, with `onLongClickLabel = "Share lyric card"`.
- Line-count chips are selectable controls with a radiogroup semantic; buttons are 52 dp buttons with disabled/busy states.
- Loading shows a labelled placeholder; render failure shows a retry action; share/save failures show a toast.
- Sheet dismisses via scrim tap, back, or after actions complete.

## Guardrails

- No new Gradle dependencies.
- Uses existing Inter fonts, Coil image loader, FileProvider, and MediaStore.
- Share cache files live under `cacheDir/lyric_cards` and are exposed through the existing FileProvider (`cache-path`). Old cached cards are pruned.
- No version bump, release, or push as part of this feature work.
