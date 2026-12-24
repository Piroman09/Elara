package com.piroman.elara.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.ui.theme.AuraCategoryBrushes
import com.piroman.elara.ui.theme.InterFontFamily
import com.piroman.elara.ui.theme.Motion
import com.piroman.elara.ui.theme.categoryGradientIndex

/**
 * Browse-category tiles: [columns]-up rows of 2:1 tiles (16 dp radius) filled
 * with a deterministic ambient gradient per name
 * ([categoryGradientIndex] into [AuraCategoryBrushes]), white 16 sp bold title
 * over a bottom black scrim (transparent → 45% black). A tile scales to 0.97
 * while pressed (spec §7.5) and calls [onOpen] with its name on click.
 *
 * An empty [names] list renders nothing.
 */
@Composable
fun CategoryGrid(
    names: List<String>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 2
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        names.chunked(columns).forEach { rowNames ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowNames.forEach { name ->
                    CategoryTile(
                        name = name,
                        onClick = { onOpen(name) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(Motion.Quick),
        label = "press"
    )
    val brush = AuraCategoryBrushes[categoryGradientIndex(name, AuraCategoryBrushes.size)]

    Box(
        modifier = modifier
            .aspectRatio(2f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(brush)
            .clickable(interactionSource = interactionSource, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.BottomStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)) // on artwork
                    )
                )
        )
        Text(
            text = name,
            color = Color.White, // on artwork
            fontFamily = InterFontFamily,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(16.dp)
        )
    }
}
