package com.example.colorlink.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import com.example.colorlink.core.ui.theme.ColorLinkColors
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.domain.model.DotColor

@Composable
fun DotNode(
    color: DotColor,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    dotSize: Dp = 32.mdp()
) {
    val colors = ColorLinkTheme.colors
    val composeColor = color.toComposeColor(colors)

    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.08f else 1.0f,
        animationSpec = tween(150),
        label = "dot-scale"
    )

    Box(
        modifier = modifier
            .size(dotSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(dotSize)) {
            val w = size.width
            val h = size.height
            val radius = minOf(w, h) / 2f
            val centerPoint = Offset(w / 2f, h / 2f)

            // 1. Glow circle Ø x 1.45
            val glowRadius = radius * 1.45f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(composeColor.copy(alpha = 0.45f), Color.Transparent),
                    center = centerPoint,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = centerPoint
            )

            // 2. Gem fill radialGradient at (34%, 30%)
            val highlightCenter = Offset(w * 0.34f, h * 0.30f)
            val darkenedColor = lerp(composeColor, Color.Black, 0.38f)

            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.9f),
                        0.34f to composeColor,
                        0.62f to composeColor,
                        1.0f to darkenedColor
                    ),
                    center = highlightCenter,
                    radius = radius * 1.8f
                ),
                radius = radius,
                center = centerPoint
            )
        }
    }
}

fun DotColor.toComposeColor(colors: ColorLinkColors): Color {
    return when (this) {
        DotColor.Red -> colors.gameRed
        DotColor.Blue -> colors.gameBlue
        DotColor.Cyan -> colors.gameCyan
        DotColor.Purple -> colors.gamePurple
        DotColor.Green -> colors.gameGreen
        DotColor.Yellow -> colors.gameYellow
        DotColor.Orange -> colors.gameOrange
        DotColor.Pink -> colors.gamePink
        DotColor.White -> colors.gameWhite
        DotColor.Brown -> colors.gameBrown
    }
}
