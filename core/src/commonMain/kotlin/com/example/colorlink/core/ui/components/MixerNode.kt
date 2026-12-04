package com.example.colorlink.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(isFilled) {
        if (isFilled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isFilled) 1.15f else 1.0f,
        animationSpec = tween(250),
        label = "mixer-scale"
    )

    val fillScale by animateFloatAsState(
        targetValue = if (isFilled) 1.0f else 0.6f,
        animationSpec = tween(250),
        label = "fill-scale"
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
            val mainRadius = minOf(w, h) * 0.40f // Ø 0.80 * C
            val centerPoint = Offset(w / 2f, h / 2f)

            // 1. Glow if filled
            if (isFilled) {
                val glowRadius = mainRadius * 1.5f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(composeOutputColor.copy(alpha = 0.45f), Color.Transparent),
                        center = centerPoint,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = centerPoint
                )
            }

            // 2. Output Gem
            val gemAlpha = if (isFilled) 1.0f else 0.25f
            val ringAlpha = if (isFilled) 0.9f else 0.5f
            val highlightCenter = Offset(w * 0.34f, h * 0.30f)
            val darkenedOutput = lerp(composeOutputColor, Color.Black, 0.38f)

            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.9f * gemAlpha),
                        0.34f to composeOutputColor.copy(alpha = gemAlpha),
                        0.62f to composeOutputColor.copy(alpha = gemAlpha),
                        1.0f to darkenedOutput.copy(alpha = gemAlpha)
                    ),
                    center = highlightCenter,
                    radius = mainRadius * fillScale * 1.8f
                ),
                radius = mainRadius * fillScale,
                center = centerPoint
            )

            // Ring
            drawCircle(
                color = Color.White.copy(alpha = ringAlpha),
                radius = mainRadius,
                center = centerPoint,
                style = Stroke(width = 2.dp.toPx())
            )

            // 3. Input pips (Ø 0.28*C -> radius = 0.14*w, at 18% and 82%)
            if (composeInputColors.size >= 2) {
                val pipRadius = minOf(w, h) * 0.14f
                val p1 = Offset(w * 0.18f, h * 0.18f)
                val p2 = Offset(w * 0.82f, h * 0.82f)

                val darkRing = Color(0xFF0A0F24)

                // Pip 1
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.9f),
                            0.50f to composeInputColors[0],
                            1.0f to lerp(composeInputColors[0], Color.Black, 0.38f)
                        ),
                        center = p1,
                        radius = pipRadius * 1.5f
                    ),
                    radius = pipRadius,
                    center = p1
                )
                drawCircle(color = darkRing, radius = pipRadius, center = p1, style = Stroke(width = 2.dp.toPx()))

                // Pip 2
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.9f),
                            0.50f to composeInputColors[1],
                            1.0f to lerp(composeInputColors[1], Color.Black, 0.38f)
                        ),
                        center = p2,
                        radius = pipRadius * 1.5f
                    ),
                    radius = pipRadius,
                    center = p2
                )
                drawCircle(color = darkRing, radius = pipRadius, center = p2, style = Stroke(width = 2.dp.toPx()))
            }
        }
    }
}
