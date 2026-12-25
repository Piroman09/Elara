package com.piroman.elara.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.piroman.elara.ui.theme.AuraAmbientCoral
import com.piroman.elara.ui.theme.AuraAmbientMint
import com.piroman.elara.ui.theme.AuraAmbientViolet
import com.piroman.elara.ui.theme.AuraAmbientWarm
import com.piroman.elara.ui.theme.LocalAuraPalette

/**
 * The Aura canvas: the active palette's `bg` with soft, static ambient blobs.
 * Light Aura has four — coral at the top-left, violet at the right, mint at the
 * bottom, and warm cream at the centre. Midnight Aura has fainter coral, violet
 * and mint, and no cream. Alpha of every blob is multiplied by [intensity], so
 * quieter screens (Search, Library) can pass a lower value.
 *
 * This composable does not size itself: callers size it (for example with
 * `Modifier.matchParentSize()` inside a `Box`, or `Modifier.fillMaxSize()`).
 *
 * On API 31+ the blob layer gets `Modifier.blur(48.dp)` for extra softness.
 * Below that the radial gradients are already soft, so blur is simply skipped.
 * Static — no animation is created here.
 */
@Composable
fun AuraAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val palette = LocalAuraPalette.current
    Box(modifier.background(palette.bg)) {
        val blobModifier = Modifier
            .fillMaxSize()
            .then(
                if (Build.VERSION.SDK_INT >= 31) Modifier.blur(48.dp) else Modifier
            )
        Canvas(modifier = blobModifier) {
            val radius = size.maxDimension * 0.65f

            fun blob(center: Offset, color: Color, alpha: Float) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = (alpha * intensity).coerceIn(0f, 1f)),
                            color.copy(alpha = 0f)
                        ),
                        center = center,
                        radius = radius
                    ),
                    center = center,
                    radius = radius
                )
            }

            if (palette.isDark) {
                blob(Offset(0f, 0f), AuraAmbientCoral, 0.20f)
                blob(Offset(size.width, size.height * 0.35f), AuraAmbientViolet, 0.22f)
                blob(Offset(size.width * 0.4f, size.height), AuraAmbientMint, 0.10f)
            } else {
                blob(Offset(0f, 0f), AuraAmbientCoral, 0.28f)
                blob(Offset(size.width, size.height * 0.35f), AuraAmbientViolet, 0.24f)
                blob(Offset(size.width * 0.4f, size.height), AuraAmbientMint, 0.20f)
                blob(Offset(size.width * 0.5f, size.height * 0.4f), AuraAmbientWarm, 0.40f)
            }
        }
    }
}
