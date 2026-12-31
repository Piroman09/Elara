package com.piroman.elara.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Which player surface a backdrop is for. */
enum class BackdropKind { NOW_PLAYING, UP_NEXT }

/** Three vertical gradient stops of a player backdrop. */
data class BackdropStops(val top: Color, val middle: Color, val bottom: Color)

/**
 * Vertical black scrim over the blurred album-art player background. The
 * lower stops keep white player text at WCAG AA even over a pure white cover
 * while leaving the blurred artwork colors visible near the top.
 */
internal val PlayerArtworkScrimStops: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.Black.copy(alpha = 0.48f),
    0.12f to Color.Black.copy(alpha = 0.38f),
    0.42f to Color.Black.copy(alpha = 0.40f),
    0.55f to Color.Black.copy(alpha = 0.58f),
    0.62f to Color.Black.copy(alpha = 0.66f),
    0.74f to Color.Black.copy(alpha = 0.73f),
    1.00f to Color.Black.copy(alpha = 0.86f)
)

/**
 * Player/Up Next backdrop recipes (spec §3.2). Pure color math so fallback
 * stops and contrast guarantees can be unit tested without Android.
 */
internal object PlayerBackdrop {
    val NowPlayingLight = BackdropStops(Color(0xFFC4A395), Color(0xFF6C494B), Color(0xFF502C3B))
    val NowPlayingDark = BackdropStops(Color(0xFF472636), Color(0xFF1D0F18), Color(0xFF0D070B))
    val UpNextLight = BackdropStops(Color(0xFF987A74), Color(0xFF724A4F), Color(0xFF452433))
    val UpNextDark = BackdropStops(Color(0xFF3E1F2F), Color(0xFF27121F), Color(0xFF140910))

    fun fallback(kind: BackdropKind, dark: Boolean): BackdropStops = when (kind) {
        BackdropKind.NOW_PLAYING -> if (dark) NowPlayingDark else NowPlayingLight
        BackdropKind.UP_NEXT -> if (dark) UpNextDark else UpNextLight
    }

    fun derive(art: ArtworkColors, kind: BackdropKind, dark: Boolean): BackdropStops {
        val nowPlaying = whiteTextSafe(nowPlayingStops(art, dark))
        if (kind == BackdropKind.NOW_PLAYING) return nowPlaying
        val top = darken(nowPlaying.top, 0.22f)
        val middle = lerp(nowPlaying.top, nowPlaying.middle, 0.55f)
        val bottom = if (dark) {
            lighten(nowPlaying.bottom, 0.06f)
        } else {
            lerp(nowPlaying.bottom, nowPlaying.middle, 0.25f)
        }
        return whiteTextSafe(BackdropStops(top, middle, bottom))
    }

    private fun nowPlayingStops(art: ArtworkColors, dark: Boolean): BackdropStops {
        return if (dark) {
            val top = clampLuminance(darken(art.top, 0.45f), 0.14f, 0.22f)
            BackdropStops(
                top = top,
                middle = darken(top, 0.55f),
                bottom = darken(top, 0.82f)
            )
        } else {
            val top = clampLuminance(
                lerp(desaturate(art.top, 0.35f), Color(0xFFFFF3EA), 0.55f),
                0.58f,
                0.68f
            )
            BackdropStops(
                top = top,
                middle = lerp(darken(art.accent, 0.30f), top, 0.15f),
                bottom = darken(art.accent, 0.55f)
            )
        }
    }

    private fun darken(color: Color, amount: Float): Color =
        lerp(color, Color.Black, amount.coerceIn(0f, 1f))

    private fun lighten(color: Color, amount: Float): Color =
        lerp(color, Color.White, amount.coerceIn(0f, 1f))

    private fun desaturate(color: Color, amount: Float): Color {
        val gray = (0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue)
            .coerceIn(0f, 1f)
        return lerp(color, Color(gray, gray, gray, color.alpha), amount.coerceIn(0f, 1f))
    }

    private fun clampLuminance(color: Color, min: Float, max: Float): Color {
        var out = color
        repeat(40) {
            val lum = out.luminance()
            if (lum in min..max) return out
            out = if (lum < min) {
                lerp(out, Color.White, 0.08f)
            } else {
                lerp(out, Color.Black, 0.08f)
            }
        }
        return out
    }

    /** Darkens a stop until white text reaches WCAG AA (4.5:1) over it. */
    private fun ensureWhiteContrast(color: Color): Color {
        var out = color
        repeat(40) {
            if (whiteContrast(out) >= 4.5) return out
            out = lerp(out, Color.Black, 0.06f)
        }
        return out
    }

    private fun whiteContrast(color: Color): Double {
        val lum = color.luminance().toDouble()
        return (1.0 + 0.05) / (lum + 0.05)
    }

    private fun whiteTextSafe(stops: BackdropStops): BackdropStops = BackdropStops(
        top = ensureWhiteContrast(stops.top),
        middle = ensureWhiteContrast(stops.middle),
        bottom = ensureWhiteContrast(stops.bottom)
    )
}

/**
 * Resolves the artwork-derived backdrop, falling back to the measured mockup
 * gradient when there is no artwork or extraction failed.
 */
@Composable
internal fun rememberPlayerBackdrop(albumArt: String?, kind: BackdropKind): BackdropStops {
    val dark = ElaraTheme.colors.isDark
    if (albumArt.isNullOrBlank()) return PlayerBackdrop.fallback(kind, dark)
    val art = rememberArtworkColors(albumArt)
    if (art == FallbackArtworkColors) return PlayerBackdrop.fallback(kind, dark)
    return remember(art, kind, dark) { PlayerBackdrop.derive(art, kind, dark) }
}

internal fun BackdropStops.toBrush(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0f to top,
        0.5f to middle,
        1f to bottom
    )
)

internal fun Modifier.playerBackdrop(stops: BackdropStops): Modifier = drawBehind {
    drawRect(brush = stops.toBrush())
    drawRect(
        brush = Brush.horizontalGradient(
            0f to Color.Black.copy(alpha = 0f),
            1f to Color.Black.copy(alpha = 0.04f),
            startX = 0f,
            endX = size.width
        )
    )
}
