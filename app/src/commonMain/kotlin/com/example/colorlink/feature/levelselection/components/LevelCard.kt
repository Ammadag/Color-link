package com.example.colorlink.feature.levelselection.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.colorlink.core.ui.components.GlassSurface
import com.example.colorlink.ui.accessibility.levelTileDescription
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.core.ui.theme.msp
import com.example.colorlink.domain.model.LevelWithProgress

@Composable
fun LevelCard(
    levelWithProgress: LevelWithProgress,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    isPackUnlocked: Boolean = true,
    isNextToPlay: Boolean = false
) {
    val progress = levelWithProgress.progress
    val isSolved = progress?.isCompleted == true
    val shape = RoundedCornerShape(16.mdp())
    val tileDesc = levelTileDescription(levelWithProgress, isPackUnlocked, isNextToPlay)

    if (!isPackUnlocked) {
        // Locked Pack Tile
        GlassSurface(
            modifier = modifier
                .height(62.mdp())
                .semantics { contentDescription = tileDesc },
            shape = shape,
            blur = false
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.02f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = Color(0xFF7D86A6),
                    modifier = Modifier.size(16.mdp())
                )
            }
        }
    } else if (isSolved) {
        // Solved Tile
        GlassSurface(
            modifier = modifier
                .height(62.mdp())
                .semantics { contentDescription = tileDesc },
            shape = shape,
            blur = false,
            onClick = { onClick(levelWithProgress.level.id) }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${levelWithProgress.level.number}",
                    style = ColorLinkTheme.typography.number.copy(fontSize = 18.msp()),
                    color = NeonGlass.TextStrong
                )
                Spacer(modifier = Modifier.height(2.mdp()))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.mdp()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val stars = progress.stars
                    repeat(3) { idx ->
                        val isEarned = idx < stars
                        Icon(
                            imageVector = if (isEarned) Icons.Default.Star else Icons.Outlined.Star,
                            contentDescription = null,
                            tint = if (isEarned) NeonGlass.Gold else Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.size(10.mdp())
                        )
                    }
                }
            }
        }
    } else if (isNextToPlay) {
        // Next to play Tile (Glow + Border + Play Icon)
        val fillBrush = Brush.verticalGradient(
            listOf(Color(0xFF8CA5FF).copy(alpha = 0.35f), Color(0xFF4D7CFF).copy(alpha = 0.20f))
        )
        Box(
            modifier = modifier
                .height(62.mdp())
                .shadow(
                    elevation = 8.mdp(),
                    shape = shape,
                    spotColor = Color(0xFF6E8CFF).copy(alpha = 0.35f),
                    ambientColor = Color(0xFF6E8CFF).copy(alpha = 0.35f)
                )
                .clip(shape)
                .background(fillBrush)
                .border(1.5.mdp(), Color(0xFFAAC3FF).copy(alpha = 0.9f), shape),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = shape,
                blur = false,
                onClick = { onClick(levelWithProgress.level.id) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = "${levelWithProgress.level.number}",
                        style = ColorLinkTheme.typography.number.copy(fontSize = 18.msp()),
                        color = NeonGlass.TextStrong
                    )
                    Spacer(modifier = Modifier.size(2.mdp()))
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = NeonGlass.TextStrong,
                        modifier = Modifier.size(12.mdp())
                    )
                }
            }
        }
    } else {
        // Other Unsolved Tile
        GlassSurface(
            modifier = modifier
                .height(62.mdp())
                .semantics { contentDescription = tileDesc },
            shape = shape,
            blur = false,
            onClick = { onClick(levelWithProgress.level.id) }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.03f))
                    .border(1.mdp(), Color.White.copy(alpha = 0.07f), shape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${levelWithProgress.level.number}",
                    style = ColorLinkTheme.typography.number.copy(fontSize = 18.msp()),
                    color = NeonGlass.TextFaint
                )
            }
        }
    }
}
