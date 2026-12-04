package com.example.colorlink.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.domain.model.DotColor

@Composable
fun MixerNode(
    outputColor: DotColor,
    inputColors: Set<DotColor>,
    isFilled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val themeColors = ColorLinkTheme.colors
    val composeOutputColor = outputColor.toComposeColor(themeColors)
    val composeInputColors = inputColors.map { it.toComposeColor(themeColors) }

    val scale by animateFloatAsState(
        targetValue = if (isFilled) 1.15f else 1.0f,
        label = "mixer-scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val radius = minOf(w, h) * 0.38f
            val centerPoint = Offset(w / 2f, h / 2f)
            val strokeWidth = minOf(w, h) * 0.12f

            // 1. Output ring
            drawCircle(
                color = composeOutputColor,
                radius = radius,
                center = centerPoint,
                style = Stroke(width = strokeWidth)
            )

            // 2. Filled inner bloom if both connected
            if (isFilled) {
                drawCircle(
                    color = composeOutputColor,
                    radius = radius * 0.75f,
                    center = centerPoint
                )
            }

            // 3. Input pips
            if (composeInputColors.size >= 2) {
                val pipRadius = radius * 0.28f
                val p1 = Offset(centerPoint.x - radius * 0.5f, centerPoint.y)
                val p2 = Offset(centerPoint.x + radius * 0.5f, centerPoint.y)

                drawCircle(color = composeInputColors[0], radius = pipRadius, center = p1)
                drawCircle(color = composeInputColors[1], radius = pipRadius, center = p2)
            }
        }
    }
}
