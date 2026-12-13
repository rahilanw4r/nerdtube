package com.bootscreen.nerdtube.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Apple Liquid Glass surface: translucent frosted fill + subtle top-left specular rim highlight.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    alpha: Float = 0.78f,
    elevation: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.24f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.06f)
        )
    )
    Surface(
        modifier = modifier,
        shape = shape,
        color = surfaceColor.copy(alpha = alpha),
        tonalElevation = 0.dp,
        shadowElevation = elevation,
        border = BorderStroke(0.75.dp, rimBrush),
        content = content
    )
}

@Composable
fun liquidGlassBackdrop(): Brush = Brush.verticalGradient(
    colors = listOf(
        MaterialTheme.colorScheme.background,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
        MaterialTheme.colorScheme.background
    )
)
