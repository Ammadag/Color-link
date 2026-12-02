package com.example.colorlink.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.example.colorlink.core.ui.theme.ColorLinkColors
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.sdp
import com.example.colorlink.domain.model.DotColor
import com.example.colorlink.domain.model.DotSkin

@Composable
fun DotNode(
    color: DotColor,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    dotSize: Dp = 32.sdp(),
    skin: DotSkin = DotSkin.CLASSIC
) {
    val colors = ColorLinkTheme.colors
    val composeColor = color.toComposeColor(colors)

    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.12f else 1.0f,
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
        when (skin) {
            DotSkin.NEON_GLOW -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(1.6f)
                        .blur(10.sdp())
                        .background(composeColor.copy(alpha = 0.6f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .border(2.sdp(), Color.White, CircleShape)
                        .background(composeColor, CircleShape)
                )
            }
            DotSkin.GEM -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(1.4f)
                        .blur(8.sdp())
                        .background(composeColor.copy(alpha = 0.4f), RoundedCornerShape(4.sdp()))
                )
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .graphicsLayer { rotationZ = 45f }
                        .background(composeColor, RoundedCornerShape(4.sdp()))
                )
            }
            DotSkin.CLASSIC -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(1.4f)
                        .blur(8.sdp())
                        .background(composeColor.copy(alpha = 0.4f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .background(composeColor, CircleShape)
                )
            }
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
    }
}
