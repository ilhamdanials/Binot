package com.obinot.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

// ============================================================
// Shimmer placeholder
// ============================================================

@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    // Se lee dentro de drawBehind: anima solo la fase de dibujo sin
    // recomponer el árbol de Compose en cada frame.
    val offsetXState = infiniteTransition.animateFloat(
        initialValue = -1000f,
        targetValue = 2000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )

    val color1 = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    val color2 = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .drawBehind {
                val offsetX = offsetXState.value
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(color1, color2, color1),
                        start = Offset(offsetX, 0f),
                        end = Offset(offsetX + 400f, 400f)
                    )
                )
            }
    )
}
