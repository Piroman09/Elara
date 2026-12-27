package com.piroman.elara.data.download

import kotlin.math.roundToInt

/**
 * Turns a download's raw progress fraction into the bar value and percent label
 * shared by every surface.
 *
 * **Indeterminate is `null`, never `-1%` or a stuck `0%`.** The engine reports a
 * negative progress (or NaN) when the server sent no Content-Length and the total
 * is unknown. Left unguarded, `(-1 * 100).roundToInt()` renders as `-1%`, and
 * `0` would read as a stalled download — so the helpers return `null` and the
 * caller shows an indeterminate indicator instead. Values above `1` clamp to
 * `100%` rather than overflowing.
 *
 * Pure and Android-free so it can be unit-tested — the same reason
 * [DownloadSizeFormat] exists. Nothing here touches the filesystem or the engine;
 * the caller supplies the raw progress.
 */
internal object DownloadProgressFormat {

    /**
     * Bar value in `0..1`, or `null` when the total is unknown.
     *
     * Negative includes `-Infinity`; NaN is excluded explicitly because every
     * comparison against NaN is false. `coerceIn` also folds `+Infinity` to `1`.
     */
    fun fraction(progress: Float): Float? {
        if (progress < 0f || progress.isNaN()) return null
        return progress.coerceIn(0f, 1f)
    }

    /** Whole percent in `0..100`, rounded to nearest, or `null` when unknown. */
    fun percent(progress: Float): Int? =
        fraction(progress)?.let { (it * 100f).roundToInt().coerceIn(0, 100) }

    /** Display label such as `"43%"`, or `null` when the total is unknown. */
    fun label(progress: Float): String? = percent(progress)?.let { "$it%" }
}
