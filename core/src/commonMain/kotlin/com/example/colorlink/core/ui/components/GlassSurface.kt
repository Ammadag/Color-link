package com.example.colorlink.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.mdp()),
    strong: Boolean = false,
    blur: Boolean = true,
    contentAlignment: Alignment = Alignment.TopStart,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.98f else 1.0f,
        animationSpec = tween(120),
        label = "glass-press-scale"
    )

    val hazeState = LocalHazeState.current
    val topAlpha = if (strong) 0.14f else 0.11f

    val borderBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
    )

    var baseModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .shadow(
            elevation = 20.mdp(),
            shape = shape,
            ambientColor = Color(0xFF020512).copy(alpha = 0.75f),
            spotColor = Color(0xFF020512).copy(alpha = 0.75f)
        )

    if (blur && hazeState != null) {
        baseModifier = baseModifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = NeonGlass.Ground,
                tints = listOf(HazeTint(Color(0xFF0B1028).copy(alpha = 0.35f))),
                blurRadius = 24.mdp(),
                noiseFactor = 0.04f
            )
        )
    } else {
        baseModifier = baseModifier.background(Color(0xFF141A36).copy(alpha = 0.55f))
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = baseModifier
            .clip(shape)
            .drawWithCache {
                val sheen = Brush.linearGradient(
                    0f to Color.White.copy(alpha = topAlpha),
                    0.45f to Color.White.copy(alpha = 0.05f),
                    1.0f to Color.White.copy(alpha = 0.03f),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.35f, size.height)
                )
                onDrawWithContent {
                    drawRect(sheen)
                    drawContent()
                }
            }
            .border(1.mdp(), borderBrush, shape)
            .then(clickableModifier),
        contentAlignment = contentAlignment,
        propagateMinConstraints = true
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.mdp()),
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        strong = strong,
        onClick = onClick
    ) {
        Box(modifier = Modifier.padding(16.mdp())) {
            content()
        }
    }
}
