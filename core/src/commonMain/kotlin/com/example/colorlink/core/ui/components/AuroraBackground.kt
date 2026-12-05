package com.example.colorlink.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.colorlink.core.ui.theme.NeonGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

@Composable
fun AuroraBackground(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NeonGlass.Ground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val scale = w / 390f

                    val vRad = 400f * scale * 0.75f
                    val vCenter = Offset(70f * scale, 50f * scale)
                    val vBrush = Brush.radialGradient(
                        colors = listOf(Color(0xFF6A4BFF).copy(alpha = 0.50f), Color.Transparent),
                        center = vCenter,
                        radius = vRad
                    )

                    val cRad = 360f * scale * 0.75f
                    val cCenter = Offset(w - 20f * scale, 480f * scale)
                    val cBrush = Brush.radialGradient(
                        colors = listOf(Color(0xFF14B8E6).copy(alpha = 0.30f), Color.Transparent),
                        center = cCenter,
                        radius = cRad
                    )

                    val pRad = 380f * scale * 0.75f
                    val pCenter = Offset(70f * scale, h - 50f * scale)
                    val pBrush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF0407E).copy(alpha = 0.24f), Color.Transparent),
                        center = pCenter,
                        radius = pRad
                    )

                    val step = 22f * scale
                    val dotRadius = 0.6f * scale
                    val fadeHeight = h * 0.65f

                    val dots = mutableListOf<Pair<Offset, Float>>()
                    var y = step
                    while (y < h) {
                        val alpha = if (y <= fadeHeight) {
                            0.07f * (1f - (y / fadeHeight))
                        } else {
                            0f
                        }
                        if (alpha > 0f) {
                            var x = step
                            while (x < w) {
                                dots.add(Offset(x, y) to alpha)
                                x += step
                            }
                        }
                        y += step
                    }

                    onDrawBehind {
                        drawCircle(brush = vBrush, radius = vRad, center = vCenter)
                        drawCircle(brush = cBrush, radius = cRad, center = cCenter)
                        drawCircle(brush = pBrush, radius = pRad, center = pCenter)

                        dots.forEach { (pos, alpha) ->
                            drawCircle(color = Color.White.copy(alpha = alpha), radius = dotRadius, center = pos)
                        }
                    }
                }
        )

        CompositionLocalProvider(LocalHazeState provides hazeState) {
            content()
        }
    }
}
