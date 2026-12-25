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
