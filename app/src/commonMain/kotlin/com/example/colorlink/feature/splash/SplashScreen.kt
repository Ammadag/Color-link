package com.example.colorlink.feature.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import com.example.colorlink.app.resources.Res
import com.example.colorlink.app.resources.flow_logo
import com.example.colorlink.core.ui.components.ColorLinkScaffold
import com.example.colorlink.core.ui.components.GlassSurface
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import org.jetbrains.compose.resources.painterResource

@Composable
fun SplashScreen(
    modifier: Modifier = Modifier
) {
    ColorLinkScaffold(modifier = modifier) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.mdp()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GlassSurface(
                    modifier = Modifier.size(160.mdp()),
                    shape = CircleShape
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(Res.drawable.flow_logo),
                            contentDescription = null,
                            modifier = Modifier.size(120.mdp())
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.mdp()))

                Text(
                    text = "Color Link",
                    style = ColorLinkTheme.typography.displayLg,
                    color = NeonGlass.TextStrong
                )

                Spacer(modifier = Modifier.height(8.mdp()))

                Text(
                    text = "Connect the colors. Fill the board.",
                    style = ColorLinkTheme.typography.bodyLg,
                    color = NeonGlass.TextMuted
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 60.mdp()),
                horizontalArrangement = Arrangement.spacedBy(16.mdp()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val duration = 2000
                PulsingDot(color = Color(0xFF50DFFC), delay = 0, duration = duration)
                PulsingDot(color = NeonGlass.Lavender, delay = 300, duration = duration)
                PulsingDot(color = NeonGlass.TextStrong, delay = 600, duration = duration)
            }
        }
    }
}

@Composable
private fun PulsingDot(color: Color, delay: Int, duration: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "dotPulsing")

    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration / 2, delayMillis = delay, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration / 2, delayMillis = delay, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = Modifier
            .size(10.mdp())
            .scale(scale)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}
