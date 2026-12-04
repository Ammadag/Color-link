package com.example.colorlink.feature.gameplay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.colorlink.core.ui.components.ColorLinkScaffold
import com.example.colorlink.core.ui.components.GlassButton
import com.example.colorlink.core.ui.components.GlassCard
import com.example.colorlink.core.ui.components.GlassIconButton
import com.example.colorlink.core.ui.components.GlassSurface
import com.example.colorlink.core.ui.components.PrimaryGlowButton
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.core.ui.theme.msp
import com.example.colorlink.domain.model.DotKind
import com.example.colorlink.domain.model.LinkIqTier
import com.example.colorlink.feature.gameplay.components.GameBoard

@Composable
fun GameplayScreen(
    state: GameplayState,
    onIntent: (GameplayIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        ColorLinkScaffold { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.mdp(), vertical = 14.mdp()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Header
                GameplayHeader(
                    packName = state.level?.packId ?: "PACK",
                    levelNumber = state.level?.number ?: 1,
                    isDaily = state.isDaily,
                    dayName = state.level?.difficulty ?: "DAILY",
                    onBack = { onIntent(GameplayIntent.BackClicked) },
                    onPause = { onIntent(GameplayIntent.PauseClicked) }
                )

                Spacer(modifier = Modifier.height(10.mdp()))

                // 2. Stats Strip
                val pairs = state.level?.dots?.filter { it.kind == DotKind.Endpoint }?.map { it.color }?.distinct()?.size ?: 0
                GameplayStatsStrip(
                    moveCount = state.moveCount,
                    pairs = pairs,
                    timeSeconds = state.timeSeconds,
                    parSeconds = state.parSeconds,
                    liveScore = state.liveScore
                )

                // Coach Mark if active
                if (state.showMixLabCoachMark) {
                    val m = state.level?.dots?.find { it.kind == DotKind.Mixer }
                    val in1 = m?.inputs?.firstOrNull()?.name?.lowercase() ?: "red"
                    val in2 = m?.inputs?.drop(1)?.firstOrNull()?.name?.lowercase() ?: "blue"
                    val out = m?.color?.name?.lowercase() ?: "purple"
                    val coachText = "Mixers blend colors. Bring the $in1 and $in2 lines together here to make $out."

                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.mdp()),
                        shape = RoundedCornerShape(20.mdp())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.mdp()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = coachText,
                                style = ColorLinkTheme.typography.bodyLg,
                                color = NeonGlass.Text,
                                modifier = Modifier.weight(1f)
                            )
                            GlassIconButton(
                                icon = Icons.Default.Close,
                                onClick = { onIntent(GameplayIntent.DismissCoachMark) },
                                modifier = Modifier.size(32.mdp())
                            )
                        }
                    }
                }

                // 3. GameBoard Tray
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.level != null) {
                        GameBoard(
                            level = state.level,
                            paths = state.paths,
                            activePath = state.activePath,
                            hintPath = state.hintPath,
                            emptyCellsHint = state.emptyCellsHint,
                            colorBlindMode = state.colorBlindMode,
                            onStartDrag = { onIntent(GameplayIntent.StartPath(it)) },
                            onDragTo = { onIntent(GameplayIntent.DragTo(it)) },
                            onEndDrag = { onIntent(GameplayIntent.EndPath) }
                        )
                    } else if (state.isLoading) {
                        CircularProgressIndicator(color = ColorLinkTheme.colors.primary)
                    }
                }

                Spacer(modifier = Modifier.height(10.mdp()))

                // 4. Status Chip
                GameplayStatusChip(
                    hasEmptyCells = state.emptyCellsHint.isNotEmpty(),
                    completedCount = state.paths.count { it.isCompleted },
                    pairsCount = pairs
                )

                Spacer(modifier = Modifier.height(10.mdp()))

                // 5. Tool Dock
                GameplayToolDock(
                    hintCount = state.hintCount,
                    onUndo = { onIntent(GameplayIntent.Undo) },
                    onHint = {
                        if (state.hintCount > 0) {
                            onIntent(GameplayIntent.UseHint)
                        } else {
                            onIntent(GameplayIntent.BuyHintClicked)
                        }
                    },
                    onRestart = { onIntent(GameplayIntent.Restart) }
                )
            }
        }

        // Pause overlay
        if (state.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NeonGlass.Ground.copy(alpha = 0.6f))
                    .clickable { onIntent(GameplayIntent.ResumeClicked) },
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    modifier = Modifier.padding(24.mdp()),
                    shape = RoundedCornerShape(28.mdp()),
                    strong = true
                ) {
                    Column(
                        modifier = Modifier.padding(24.mdp()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Paused",
                            style = ColorLinkTheme.typography.headlineLg,
                            color = NeonGlass.TextStrong
                        )
                        Spacer(modifier = Modifier.height(20.mdp()))
                        PrimaryGlowButton(
                            text = "Resume",
                            onClick = { onIntent(GameplayIntent.ResumeClicked) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.mdp()))
                        GlassButton(
                            text = "Quit to Levels",
                            onClick = { onIntent(GameplayIntent.LevelCompleteLevelsClicked) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Buy hint dialog
        if (state.showBuyHintDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NeonGlass.Ground.copy(alpha = 0.6f))
                    .clickable { onIntent(GameplayIntent.DismissBuyHintDialog) },
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    modifier = Modifier.padding(24.mdp()),
                    shape = RoundedCornerShape(28.mdp()),
                    strong = true
                ) {
                    Column(
                        modifier = Modifier.padding(24.mdp()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Get More Hints",
                            style = ColorLinkTheme.typography.headlineMd,
                            color = NeonGlass.TextStrong
                        )
                        Spacer(modifier = Modifier.height(8.mdp()))
                        Text(
                            text = "1 Hint = 50 Coins",
                            style = ColorLinkTheme.typography.bodyLg,
                            color = NeonGlass.TextMuted
                        )
                        Spacer(modifier = Modifier.height(20.mdp()))
                        PrimaryGlowButton(
                            text = "Buy 1 Hint (50 Coins)",
                            onClick = { onIntent(GameplayIntent.BuyHintClicked) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.mdp()))
                        GlassButton(
                            text = "Cancel",
                            onClick = { onIntent(GameplayIntent.DismissBuyHintDialog) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Level Complete Overlay
        AnimatedVisibility(
            visible = state.isCompleted,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LevelCompleteOverlay(
                stars = state.stars,
                timeSeconds = state.timeSeconds,
                parSeconds = state.parSeconds,
                moves = state.moveCount,
                pairs = state.level?.dots?.filter { it.kind == DotKind.Endpoint }?.map { it.color }?.distinct()?.size ?: 0,
                perfect = state.perfect,
                fast = state.fast,
                best = state.bestMoves ?: state.moveCount,
                linkIq = state.linkIq,
                linkIqDelta = state.linkIqDelta,
                coinsAwarded = state.coinsAwarded,
                packBonusAwarded = state.packBonusAwarded,
                hasNextLevel = state.nextLevelId != null,
                isDaily = state.isDaily,
                onNextLevel = { onIntent(GameplayIntent.LevelCompleteNextLevelClicked) },
                onReplay = { onIntent(GameplayIntent.LevelCompleteReplayClicked) },
                onLevels = { onIntent(GameplayIntent.LevelCompleteLevelsClicked) }
            )
        }
    }
}

@Composable
private fun GameplayHeader(
    packName: String,
    levelNumber: Int,
    isDaily: Boolean,
    dayName: String,
    onBack: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.mdp()),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            onClick = onBack,
            contentDescription = "Back"
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val overlineText = if (isDaily) "DAILY · ${dayName.uppercase()}" else packName.uppercase()
            Text(
                text = overlineText,
                style = ColorLinkTheme.typography.labelSm,
                color = NeonGlass.Lavender
            )
            Text(
                text = "Level $levelNumber",
                style = ColorLinkTheme.typography.headlineMd,
                color = NeonGlass.TextStrong
            )
        }

        GlassIconButton(
            icon = Icons.Default.Pause,
            onClick = onPause,
            contentDescription = "Pause"
        )
    }
}

@Composable
private fun GameplayStatsStrip(
    moveCount: Int,
    pairs: Int,
    timeSeconds: Int,
    parSeconds: Int,
    liveScore: Int
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.mdp())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.mdp(), horizontal = 4.mdp()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Column 1: MOVES
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "MOVES", style = ColorLinkTheme.typography.labelSm, color = NeonGlass.TextMuted)
                Text(
                    text = "$moveCount",
                    style = ColorLinkTheme.typography.number.copy(fontSize = 26.msp(), lineHeight = 30.msp()),
                    color = NeonGlass.TextStrong
                )
                Text(
                    text = "of $pairs links",
                    style = ColorLinkTheme.typography.bodyMd.copy(fontSize = 12.msp(), lineHeight = 16.msp()),
                    color = NeonGlass.TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Hairline 1
            Box(
                modifier = Modifier
                    .width(1.mdp())
                    .height(36.mdp())
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
            )

            // Column 2: TIME
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "TIME", style = ColorLinkTheme.typography.labelSm, color = NeonGlass.TextMuted)
                Text(
                    text = formatTime(timeSeconds),
                    style = ColorLinkTheme.typography.number.copy(fontSize = 26.msp(), lineHeight = 30.msp()),
                    color = NeonGlass.TextStrong
                )
                Text(
                    text = "par ${formatTime(parSeconds)}",
                    style = ColorLinkTheme.typography.bodyMd.copy(fontSize = 12.msp(), lineHeight = 16.msp()),
                    color = NeonGlass.TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Hairline 2
            Box(
                modifier = Modifier
                    .width(1.mdp())
                    .height(36.mdp())
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
            )

            // Column 3: SCORE
            val scoreColor = if (liveScore >= 70) NeonGlass.Positive else Color(0xFFFFB463)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "SCORE", style = ColorLinkTheme.typography.labelSm, color = NeonGlass.TextMuted)
                Text(
                    text = "$liveScore",
                    style = ColorLinkTheme.typography.number.copy(fontSize = 26.msp(), lineHeight = 30.msp()),
                    color = scoreColor
                )
                Box(
                    modifier = Modifier
                        .size(width = 64.mdp(), height = 4.mdp())
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize(liveScore / 100f)
                            .background(scoreColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun GameplayStatusChip(
    hasEmptyCells: Boolean,
    completedCount: Int,
    pairsCount: Int
) {
    val message = if (hasEmptyCells) {
        "Cover every box to finish"
    } else {
        "$completedCount of $pairsCount links"
    }
    val textColor = if (hasEmptyCells) Color(0xFFFFB463) else NeonGlass.Text

    GlassSurface(
        modifier = Modifier.height(36.mdp()),
        shape = CircleShape
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.mdp()),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                style = ColorLinkTheme.typography.bodyLg.copy(fontSize = 13.msp()),
                color = textColor
            )
        }
    }
}

@Composable
private fun GameplayToolDock(
    hintCount: Int,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onRestart: () -> Unit
) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.mdp()),
        shape = RoundedCornerShape(26.mdp()),
        strong = true
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Undo
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onUndo),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SettingsBackupRestore,
                        contentDescription = "Undo",
                        tint = NeonGlass.Text,
                        modifier = Modifier.size(23.mdp())
                    )
                    Spacer(modifier = Modifier.height(5.mdp()))
                    Text(
                        text = "Undo",
                        style = ColorLinkTheme.typography.labelLg.copy(fontSize = 12.msp()),
                        color = NeonGlass.Text
                    )
                }
            }

            // Hint
            Box(
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = "Hint, $hintCount left" }
                    .clickable(onClick = onHint),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(46.mdp()),
                        contentAlignment = Alignment.Center
                    ) {
                        // Glow circle
                        Box(
                            modifier = Modifier
                                .size(46.mdp())
                                .shadow(
                                    elevation = 8.mdp(),
                                    shape = CircleShape,
                                    spotColor = Color(0xFF50DFFC).copy(alpha = 0.55f),
                                    ambientColor = Color(0xFF50DFFC).copy(alpha = 0.55f)
                                )
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(NeonGlass.HintInner, NeonGlass.HintMid, NeonGlass.HintOuter)
                                    ),
                                    shape = CircleShape
                                )
                        )
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = NeonGlass.HintIcon,
                            modifier = Modifier.size(22.mdp())
                        )

                        // Count Badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.mdp())
                                .clip(CircleShape)
                                .background(Color(0xFF0A0F24))
                                .border(1.5.mdp(), Color(0xFF50DFFC), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (hintCount > 0) "$hintCount" else "+",
                                style = ColorLinkTheme.typography.labelSm.copy(
                                    fontSize = 11.msp(),
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFCFF7FF)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.mdp()))
                    Text(
                        text = "Hint",
                        style = ColorLinkTheme.typography.labelLg.copy(fontSize = 12.msp()),
                        color = NeonGlass.Text
                    )
                }
            }

            // Restart
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onRestart),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restart",
                        tint = NeonGlass.Text,
                        modifier = Modifier.size(23.mdp())
                    )
                    Spacer(modifier = Modifier.height(5.mdp()))
                    Text(
                        text = "Restart",
                        style = ColorLinkTheme.typography.labelLg.copy(fontSize = 12.msp()),
                        color = NeonGlass.Text
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelCompleteOverlay(
    stars: Int,
    timeSeconds: Int,
    parSeconds: Int,
    moves: Int,
    pairs: Int,
    perfect: Boolean,
    fast: Boolean,
    best: Int,
    linkIq: Int,
    linkIqDelta: Int?,
    coinsAwarded: Int,
    packBonusAwarded: Int,
    hasNextLevel: Boolean,
    isDaily: Boolean = false,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onLevels: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NeonGlass.Ground.copy(alpha = 0.9f)),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.mdp()),
            shape = RoundedCornerShape(32.mdp())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.mdp()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Level\nComplete!",
                    style = ColorLinkTheme.typography.displayLg,
                    color = NeonGlass.TextStrong,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.mdp()))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.mdp())
                ) {
                    StarIcon(filled = stars >= 1, size = 40.mdp())
                    StarIcon(filled = stars >= 3, size = 53.mdp())
                    StarIcon(filled = stars >= 2, size = 40.mdp())
                }

                Spacer(modifier = Modifier.height(16.mdp()))

                val iqText = when {
                    linkIqDelta == null || linkIqDelta == 0 -> "Replay — Link IQ unchanged"
                    linkIqDelta > 0 -> "Link IQ $linkIq (+$linkIqDelta) • ${LinkIqTier.tierFor(linkIq).label}"
                    else -> "Link IQ $linkIq ($linkIqDelta) • ${LinkIqTier.tierFor(linkIq).label}"
                }
                Text(
                    text = iqText,
                    style = ColorLinkTheme.typography.labelLg,
                    color = ColorLinkTheme.colors.tertiary
                )

                Spacer(modifier = Modifier.height(8.mdp()))

                if (coinsAwarded > 0 || packBonusAwarded > 0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (coinsAwarded > 0) {
                            Text(
                                text = "+$coinsAwarded coins",
                                style = ColorLinkTheme.typography.labelLg,
                                color = NeonGlass.Gold
                            )
                        }
                        if (packBonusAwarded > 0) {
                            Text(
                                text = "• Pack Bonus +$packBonusAwarded!",
                                style = ColorLinkTheme.typography.labelLg,
                                color = NeonGlass.Gold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.mdp()))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.mdp()))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(12.mdp()),
                    verticalArrangement = Arrangement.spacedBy(8.mdp())
                ) {
                    Text(
                        text = "★ Solved ✓",
                        style = ColorLinkTheme.typography.labelLg,
                        color = NeonGlass.TextStrong
                    )
                    Text(
                        text = "★ Perfect — $moves / $pairs moves ${if (perfect) "✓" else "✗"}",
                        style = ColorLinkTheme.typography.labelLg,
                        color = if (perfect) ColorLinkTheme.colors.gameCyan else NeonGlass.TextMuted
                    )
                    Text(
                        text = "★ Fast — ${formatTime(timeSeconds)} / par ${formatTime(parSeconds)} ${if (fast) "✓" else "✗"}",
                        style = ColorLinkTheme.typography.labelLg,
                        color = if (fast) ColorLinkTheme.colors.gameCyan else NeonGlass.TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(16.mdp()))

                if (hasNextLevel) {
                    PrimaryGlowButton(
                        text = "Next Level →",
                        onClick = onNextLevel,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (isDaily) {
                    Text(
                        text = "Come back tomorrow!",
                        style = ColorLinkTheme.typography.headlineMd,
                        color = ColorLinkTheme.colors.secondary
                    )
                } else {
                    Text(
                        text = "Pack Complete!",
                        style = ColorLinkTheme.typography.headlineMd,
                        color = ColorLinkTheme.colors.secondary
                    )
                }

                Spacer(modifier = Modifier.height(12.mdp()))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.mdp())
                ) {
                    GlassButton(
                        text = "Replay",
                        icon = Icons.Default.Refresh,
                        onClick = onReplay,
                        modifier = Modifier.weight(1f)
                    )
                    GlassButton(
                        text = "Levels",
                        icon = Icons.Default.Apps,
                        onClick = onLevels,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StarIcon(filled: Boolean, size: Dp) {
    Icon(
        imageVector = if (filled) Icons.Default.Star else Icons.Outlined.Star,
        contentDescription = null,
        tint = if (filled) NeonGlass.Gold else Color.White.copy(alpha = 0.2f),
        modifier = Modifier.size(size)
    )
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
