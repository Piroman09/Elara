package com.piroman.elara.ui.lyriccard

import com.piroman.elara.data.model.LyricLine
import com.piroman.elara.data.model.Track
import kotlin.math.roundToInt

/** Source rectangle (in pixels) used to centre-crop artwork. */
internal data class CropWindow(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

/** Snapshot captured when the listener long-presses a lyric line. */
internal data class LyricShareRequest(
    val track: Track,
    val lyrics: List<LyricLine>,
    val lineIndex: Int
)

/**
 * Pure lyric-card decisions: which lines go on the card, how they are
 * captioned, and how the cache file is named. Kept Android-free so the
 * selection rules stay testable on the JVM.
 */
internal object LyricCardRules {
    const val MaxLines = 3

    /**
     * Picks up to [count] non-blank lines starting at [startIndex], walking
     * forward over blank/instrumental gaps. Returns empty when the pressed
     * line is blank or out of range, so blank rows cannot open an empty card.
     */
    fun selectLines(lyrics: List<LyricLine>, startIndex: Int, count: Int): List<String> {
        if (startIndex !in lyrics.indices) return emptyList()
        if (lyrics[startIndex].text.isBlank()) return emptyList()

        val wanted = count.coerceIn(1, MaxLines)
        val selected = ArrayList<String>(wanted)
        for (index in startIndex until lyrics.size) {
            val text = lyrics[index].text.trim()
            if (text.isEmpty()) continue
            selected += text
            if (selected.size == wanted) break
        }
        return selected
    }

    /** Available line-count choices (1..3) from the pressed line onward. */
    fun lineCountOptions(lyrics: List<LyricLine>, startIndex: Int): List<Int> {
        if (selectLines(lyrics, startIndex, 1).isEmpty()) return emptyList()
        return (1..MaxLines).filter { count ->
            selectLines(lyrics, startIndex, count).size == count
        }
    }

    /**
     * The lyric line active at [positionMs], using the same timing rule as
     * the full-screen lyrics stage. Returns -1 before the first timed line or
     * when there are no lyrics.
     */
    fun activeLineIndex(lyrics: List<LyricLine>, positionMs: Long): Int {
        if (lyrics.isEmpty()) return -1
        return lyrics.indexOfLast { it.time * 1000f <= positionMs }
    }

    /**
     * Start line for a lyric card opened from the normal Share action: the
     * current line when it has words, otherwise the first non-blank line.
     * Returns -1 when nothing can be put on a card.
     */
    fun initialLineIndex(lyrics: List<LyricLine>, activeIndex: Int?): Int {
        if (activeIndex != null &&
            activeIndex in lyrics.indices &&
            lyrics[activeIndex].text.isNotBlank()
        ) {
            return activeIndex
        }
        return lyrics.indexOfFirst { it.text.isNotBlank() }
    }

    fun title(track: Track): String = track.title.trim().ifBlank { "Unknown title" }

    fun artist(track: Track): String = track.artist.trim().ifBlank { "Unknown artist" }

    /** Caption attached to the share intent alongside the rendered image. */
    fun shareCaption(track: Track, lines: List<String>): String {
        val lyric = lines
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        return "\"$lyric\"\n${title(track)} · ${artist(track)}\nShared from Elara"
    }

    /** PNG file name for cache and gallery output. */
    fun fileName(timestampMs: Long): String = "elara-lyric-$timestampMs.png"

    /**
     * Centre-crop window that gives [srcWidth] x [srcHeight] the aspect of
     * [dstWidth] x [dstHeight]. Invalid dimensions return an empty window.
     */
    fun centerCrop(srcWidth: Int, srcHeight: Int, dstWidth: Int, dstHeight: Int): CropWindow {
        if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) {
            return CropWindow(0, 0, 0, 0)
        }
        val srcAspectScaled = srcWidth.toLong() * dstHeight
        val dstAspectScaled = dstWidth.toLong() * srcHeight
        return when {
            srcAspectScaled > dstAspectScaled -> {
                val cropWidth = (srcHeight.toDouble() * dstWidth / dstHeight)
                    .roundToInt()
                    .coerceIn(1, srcWidth)
                CropWindow((srcWidth - cropWidth) / 2, 0, cropWidth, srcHeight)
            }
            srcAspectScaled < dstAspectScaled -> {
                val cropHeight = (srcWidth.toDouble() * dstHeight / dstWidth)
                    .roundToInt()
                    .coerceIn(1, srcHeight)
                CropWindow(0, (srcHeight - cropHeight) / 2, srcWidth, cropHeight)
            }
            else -> CropWindow(0, 0, srcWidth, srcHeight)
        }
    }
}
