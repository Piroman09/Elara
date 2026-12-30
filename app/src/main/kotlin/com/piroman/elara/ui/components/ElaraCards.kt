package com.piroman.elara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.piroman.elara.data.model.Track
import com.piroman.elara.data.repository.MusicRepository
import com.piroman.elara.ui.theme.ElaraTheme
import com.piroman.elara.ui.theme.FallbackArtworkColors
import com.piroman.elara.ui.theme.rememberArtworkColors

private val TopPickFooterFallback = Color(0xFF6A2F3C)

/** Darkens a footer colour until white text reaches WCAG AA (4.5:1). */
private fun darkenToWhiteContrast(color: Color): Color {
    var out = color
    repeat(24) {
        val contrast = 1.05 / (out.luminance() + 0.05)
        if (contrast >= 4.5) return out
        out = lerp(out, Color.Black, 0.10f)
    }
    return out
}

@Composable
private fun rememberTopPickFooterColor(image: String?): Color {
    val art = rememberArtworkColors(image)
    return remember(art, image) {
        if (image.isNullOrBlank() || art == FallbackArtworkColors) {
            TopPickFooterFallback
        } else {
            darkenToWhiteContrast(art.bottom)
        }
    }
}

/**
 * 260×357 Top Pick card: 270 dp artwork over an 87 dp solid-colour footer with
 * white title + 82% meta (spec §6). Footer colour is darkened artwork or the
 * measured fallback when artwork is missing.
 */
@Composable
fun ElaraTopPickCard(
    tile: MusicRepository.BrowseTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val footer = rememberTopPickFooterColor(tile.image)
    val shadow = if (colors.isDark) Modifier else Modifier.shadow(8.dp, shape, clip = false)

    Column(
        modifier = modifier
            .width(260.dp)
            .height(357.dp)
            .then(shadow)
            .clip(shape)
            .background(footer)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .background(colors.pillFill)
        ) {
            if (!tile.image.isNullOrBlank()) {
                AsyncImage(
                    model = tile.image,
                    contentDescription = tile.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = ElaraIcons.Songs,
                    contentDescription = null,
                    tint = colors.chevron,
                    modifier = Modifier
                        .size(64.dp)
                        .align(Alignment.Center)
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(87.dp)
                .background(footer)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            Text(
                text = tile.title,
                style = ElaraTheme.type.cardTitle,
                color = Color.White,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (tile.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tile.subtitle,
                    style = ElaraTheme.type.cardMeta,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Deterministic two-tone generated cover (spec §5.5): a soft accent →
 * secondary gradient derived from the active Elara accent, with the entity's
 * first letter in white (17 sp Bold at the 46 dp row size). The seed varies the
 * secondary blend slightly while keeping the pair in the accent family; both
 * stops stay dark enough for white-letter AA contrast.
 */
@Composable
fun ElaraPlaylistCover(
    name: String,
    seed: String,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    cornerRadius: Dp = 10.dp
) {
    val colors = ElaraTheme.colors
    val key = seed.ifBlank { name }
    val hash = key.hashCode()
    val positive = if (hash == Int.MIN_VALUE) 0 else kotlin.math.abs(hash)
    val accent = colors.accent
    val secondaryBase = if (colors.isDark) Color(0xFF4F46E5) else Color(0xFFA78BFA)
    val (start, end) = remember(accent, colors.isDark, positive) {
        val blend = (if (colors.isDark) 0.65f else 0.55f) - (positive % 3) * 0.06f
        darkenToWhiteContrast(accent) to
            darkenToWhiteContrast(lerp(accent, secondaryBase, blend))
    }
    val shape = RoundedCornerShape(cornerRadius)
    val letter = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "♪"
    val letterSize = (size.value * (17f / 46f)).sp

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(start, end))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            color = Color.White,
            style = ElaraTheme.type.display.copy(
                fontSize = letterSize,
                lineHeight = (letterSize.value * 1.15f).sp,
                letterSpacing = 0.sp
            )
        )
    }
}

@Composable
private fun ElaraTileLayout(
    image: String?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier,
    size: Dp,
    showArtwork: Boolean
) {
    val colors = ElaraTheme.colors
    val artShape = RoundedCornerShape(10.dp)
    val shadow = if (colors.isDark) Modifier else Modifier.shadow(5.dp, artShape, clip = false)
    val useImage = showArtwork && !image.isNullOrBlank()

    Column(
        modifier = modifier
            .width(size)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(shadow)
                .clip(artShape)
                .background(colors.pillFill)
        ) {
            if (useImage) {
                AsyncImage(
                    model = image,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ElaraPlaylistCover(
                    name = title,
                    seed = title + subtitle,
                    modifier = Modifier.fillMaxSize(),
                    size = size
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = ElaraTheme.type.tileTitle,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = ElaraTheme.type.rowSubtitle,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ElaraCoverTile(
    image: String?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    showArtwork: Boolean = true
) {
    ElaraTileLayout(
        image = image,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        modifier = modifier,
        size = size,
        showArtwork = showArtwork
    )
}

@Composable
fun ElaraTrackTile(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp
) {
    ElaraTileLayout(
        image = track.albumArt,
        title = track.title,
        subtitle = track.artist,
        onClick = onClick,
        modifier = modifier,
        size = size,
        showArtwork = true
    )
}
