package com.example.colorlink.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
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
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            val w = size.width
            val h = size.height

            // Scale factor relative to 390px mockup width
            val scale = w / 390f

            // Violet circle Ø 400 at (70, 50)
            val vRad = 400f * scale * 0.75f
            val vCenter = Offset(70f * scale, 50f * scale)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6A4BFF).copy(alpha = 0.50f), Color.Transparent),
                    center = vCenter,
                    radius = vRad
                ),
                radius = vRad,
                center = vCenter
            )

            // Cyan circle Ø 360 at (screenWidth - 20, 480)
            val cRad = 360f * scale * 0.75f
            val cCenter = Offset(w - 20f * scale, 480f * scale)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF14B8E6).copy(alpha = 0.30f), Color.Transparent),
                    center = cCenter,
                    radius = cRad
                ),
                radius = cRad,
                center = cCenter
            )

            // Pink circle Ø 380 at (70, screenHeight - 50)
            val pRad = 380f * scale * 0.75f
            val pCenter = Offset(70f * scale, h - 50f * scale)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF0407E).copy(alpha = 0.24f), Color.Transparent),
                    center = pCenter,
                    radius = pRad
                ),
                radius = pRad,
                center = pCenter
            )

            // Dot grid: 1.2 px dots every 22 px, white α 0.07 at top fading linearly to 0 at 65% of height
            val step = 22f * scale
            val dotRadius = 0.6f * scale
            val fadeHeight = h * 0.65f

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
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = dotRadius,
                            center = Offset(x, y)
                        )
                        x += step
                    }
                }
                y += step
            }
        }

        CompositionLocalProvider(LocalHazeState provides hazeState) {
            content()
        }
    }
}
