package com.example.colorlink.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.colorlink.core.ui.components.ColorLinkScaffold
import com.example.colorlink.core.ui.components.CurrencyPill
import com.example.colorlink.core.ui.components.CurrencyPillType
import com.example.colorlink.core.ui.components.DotNode
import com.example.colorlink.core.ui.components.GlassSurface
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.core.ui.theme.msp
import com.example.colorlink.domain.model.Dot
import com.example.colorlink.domain.model.LinkIqTier
import com.example.colorlink.ui.components.ColorLinkMainBottomNavBar
import com.example.colorlink.ui.navigation.MainTab

@Composable
fun HomeScreen(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    ColorLinkScaffold(
        modifier = modifier,
        bottomBar = {
            ColorLinkMainBottomNavBar(
                currentTab = MainTab.Home,
                onTabClick = { tab -> onIntent(HomeIntent.TabClicked(tab)) }
            )
        }
    ) { _ ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.mdp()),
            verticalArrangement = Arrangement.spacedBy(12.mdp()),
            contentPadding = PaddingValues(top = 16.mdp(), bottom = 104.mdp())
        ) {
            // 1. Header
            item {
                HomeHeader(
                    coins = state.coins,
                    hints = state.hints
                )
            }

            // 2. Continue Card
            item {
                HomeContinueCard(
                    continueLevelId = state.continueLevelId,
                    levelNumber = state.displayLevelNumber,
                    packTitle = state.continuePackTitle,
                    rows = state.continueRows,
                    cols = state.continueCols,
                    solved = state.continuePackSolved,
                    total = state.continuePackTotal,
                    dots = state.continueDots,
                    onClick = { onIntent(HomeIntent.PlayClicked) }
                )
            }

            // 3. Two Cards in a Row (Daily & Streak)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.mdp())
                ) {
                    // Daily Puzzle Card
                    GlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(130.mdp()),
                        shape = RoundedCornerShape(24.mdp()),
                        onClick = { onIntent(HomeIntent.DailyPuzzleClicked) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.mdp())
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.mdp())
                                            .clip(RoundedCornerShape(12.mdp()))
                                            .background(Color(0xFF14B8E6).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Nightlight,
                                            contentDescription = null,
                                            tint = Color(0xFF7FE9FF),
                                            modifier = Modifier.size(20.mdp())
                                        )
                                    }

                                    if (state.isDailyPuzzleSolved) {
                                        Text(
                                            text = "✓",
                                            style = ColorLinkTheme.typography.number.copy(fontSize = 18.msp()),
                                            color = NeonGlass.Positive
                                        )
                                    } else {
                                        Text(
                                            text = "+30",
                                            style = ColorLinkTheme.typography.number.copy(fontSize = 16.msp()),
                                            color = NeonGlass.Gold
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = "Daily puzzle",
                                        style = ColorLinkTheme.typography.titleMd,
                                        color = NeonGlass.TextStrong
                                    )
                                    Text(
                                        text = if (state.isDailyPuzzleSolved) "✓ Solved" else state.dailyPuzzleDifficulty,
                                        style = ColorLinkTheme.typography.bodyMd.copy(fontSize = 12.5.msp()),
                                        color = if (state.isDailyPuzzleSolved) NeonGlass.Positive else NeonGlass.TextMuted
                                    )
                                }
                            }
                        }
                    }

                    // Streak Card
                    GlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(130.mdp()),
                        shape = RoundedCornerShape(24.mdp())
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.mdp())
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.mdp())
                                            .clip(RoundedCornerShape(12.mdp()))
                                            .background(Color(0xFFFC982C).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = Color(0xFFFFB463),
                                            modifier = Modifier.size(20.mdp())
                                        )
                                    }

                                    Text(
                                        text = "${state.streakDays}",
                                        style = ColorLinkTheme.typography.number.copy(fontSize = 26.msp()),
                                        color = NeonGlass.TextStrong
                                    )
                                }

                                Column {
                                    Text(
                                        text = "Day streak",
                                        style = ColorLinkTheme.typography.titleMd,
                                        color = NeonGlass.TextStrong
                                    )
                                    if (state.isDailyPuzzleSolved) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.mdp()),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 4.mdp())
                                        ) {
                                            val activeSegments = minOf(state.streakDays, 7)
                                            for (i in 1..7) {
                                                val isSegActive = i <= activeSegments
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(6.mdp())
                                                        .clip(CircleShape)
                                                        .background(if (isSegActive) Color(0xFFFC982C) else Color.White.copy(alpha = 0.14f))
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Solve today's puzzle to keep it",
                                            style = ColorLinkTheme.typography.bodyMd.copy(fontSize = 11.5.msp()),
                                            color = NeonGlass.TextMuted,
                                            maxLines = 2,
                                            softWrap = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Link IQ Card
            item {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.mdp())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.mdp())
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "LINK IQ", style = ColorLinkTheme.typography.labelSm, color = NeonGlass.TextMuted)
                            Text(
                                text = LinkIqTier.tierFor(state.linkIq).label,
                                style = ColorLinkTheme.typography.labelLg,
                                color = Color(0xFFBFD0FF)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.mdp()))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${state.linkIq}",
                                style = ColorLinkTheme.typography.number.copy(fontSize = 34.msp()),
                                color = NeonGlass.TextStrong
                            )

                            Spacer(modifier = Modifier.width(16.mdp()))

                            Column(modifier = Modifier.weight(1f)) {
                                val progressRatio = ((state.linkIq - 70).coerceIn(0, 90)) / 90f
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.mdp())
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.1f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize(progressRatio)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF6A4BFF), Color(0xFF8FB2FF))
                                                )
                                            )
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.mdp()),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "70", style = ColorLinkTheme.typography.labelSm, color = NeonGlass.TextFaint)
                                    Text(text = "160", style = ColorLinkTheme.typography.labelSm, color = NeonGlass.TextFaint)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Mix Lab Card (if badge active)
            if (state.showMixLabBadge) {
                item {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.mdp()),
                        onClick = { onIntent(HomeIntent.LevelSelectionClicked) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.mdp()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Mix Lab",
                                        style = ColorLinkTheme.typography.titleMd,
                                        color = NeonGlass.TextStrong
                                    )
                                    Spacer(modifier = Modifier.width(8.mdp()))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.mdp()))
                                            .background(NeonGlass.Lavender)
                                            .padding(horizontal = 6.mdp(), vertical = 2.mdp())
                                    ) {
                                        Text(
                                            text = "NEW",
                                            style = ColorLinkTheme.typography.labelSm.copy(
                                                fontSize = 10.msp(),
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = Color(0xFF1A0B33)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.mdp()))
                                Text(
                                    text = "Blend two colors into a third",
                                    style = ColorLinkTheme.typography.bodyMd,
                                    color = NeonGlass.TextMuted
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = NeonGlass.TextMuted,
                                modifier = Modifier.size(24.mdp())
                            )
                        }
                    }
                }
            }

            // 6. Daily Gift Row
            if (state.canClaimDailyHint) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.mdp()),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = Color(0xFFFF8FCF),
                                modifier = Modifier.size(20.mdp())
                            )
                            Spacer(modifier = Modifier.width(8.mdp()))
                            Text(
                                text = "Daily gift: 1 free hint",
                                style = ColorLinkTheme.typography.bodyLg,
                                color = NeonGlass.Text
                            )
                        }

                        GlassSurface(
                            shape = RoundedCornerShape(12.mdp()),
                            onClick = { onIntent(HomeIntent.ClaimDailyHintClicked) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFF952B5).copy(alpha = 0.16f))
                                    .padding(horizontal = 12.mdp(), vertical = 6.mdp())
                            ) {
                                Text(
                                    text = "Claim",
                                    style = ColorLinkTheme.typography.labelLg.copy(fontSize = 13.msp()),
                                    color = Color(0xFFFFD3EC)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(coins: Int, hints: Int) {
    Row(
        modifier = Modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .height(44.mdp()),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Gem Logo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.mdp())
            ) {
                Box(modifier = Modifier.size(12.mdp()).clip(CircleShape).background(Color(0xFFFD1E16)))
                Box(modifier = Modifier.size(width = 8.mdp(), height = 3.mdp()).background(Color.White.copy(alpha = 0.3f)))
                Box(modifier = Modifier.size(15.mdp()).clip(CircleShape).background(Color(0xFFB57CE7)))
                Box(modifier = Modifier.size(width = 8.mdp(), height = 3.mdp()).background(Color.White.copy(alpha = 0.3f)))
                Box(modifier = Modifier.size(12.mdp()).clip(CircleShape).background(Color(0xFF5172FA)))
            }
            Spacer(modifier = Modifier.width(10.mdp()))
            Text(
                text = "Color Link",
                style = ColorLinkTheme.typography.headlineMd.copy(fontSize = 21.msp()),
                color = NeonGlass.TextStrong
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.mdp())) {
            CurrencyPill(type = CurrencyPillType.Coin, value = "$coins")
            CurrencyPill(type = CurrencyPillType.Hint, value = "$hints")
        }
    }
}

@Composable
private fun HomeContinueCard(
    continueLevelId: String?,
    levelNumber: Int,
    packTitle: String,
    rows: Int,
    cols: Int,
    solved: Int,
    total: Int,
    dots: List<Dot>,
    onClick: () -> Unit
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.mdp()),
        strong = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.mdp()),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${packTitle.uppercase()} · ${rows}×${cols}",
                    style = ColorLinkTheme.typography.labelSm,
                    color = NeonGlass.Lavender
                )
                Spacer(modifier = Modifier.height(2.mdp()))
                Text(
                    text = if (continueLevelId != null) "Level $levelNumber" else "All solved",
                    style = ColorLinkTheme.typography.displayLg.copy(fontSize = 30.msp()),
                    color = NeonGlass.TextStrong
                )
                Spacer(modifier = Modifier.height(2.mdp()))
                Text(
                    text = "$solved of $total solved",
                    style = ColorLinkTheme.typography.bodyMd,
                    color = NeonGlass.TextMuted
                )
                Spacer(modifier = Modifier.height(8.mdp()))

                // Progress Bar
                val progressRatio = if (total > 0) solved.toFloat() / total else 1f
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(5.mdp())
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize(progressRatio)
                            .background(NeonGlass.AccentGradient)
                    )
                }

                Spacer(modifier = Modifier.height(14.mdp()))

                Box(
                    modifier = Modifier
                        .height(44.mdp())
                        .clip(RoundedCornerShape(16.mdp()))
                        .background(NeonGlass.AccentGradient)
                        .padding(horizontal = 20.mdp()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (continueLevelId != null) "▶ Continue" else "Replay a pack",
                        style = ColorLinkTheme.typography.labelLg.copy(fontWeight = FontWeight.Bold),
                        color = NeonGlass.OnAccentText
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.mdp()))

            // Mini board preview
            GlassSurface(
                modifier = Modifier.size(108.mdp()),
                shape = RoundedCornerShape(18.mdp())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.mdp()),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cellSize = size.minDimension / cols
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val wellOffset = Offset(c * cellSize + 1f, r * cellSize + 1f)
                                val wellSize = Size(cellSize - 2f, cellSize - 2f)
                                drawRoundRect(
                                    color = NeonGlass.WellColor,
                                    topLeft = wellOffset,
                                    size = wellSize,
                                    cornerRadius = CornerRadius(0.2f * cellSize, 0.2f * cellSize)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        val cellSize = 94.mdp() / cols
                        dots.forEach { dot ->
                            val dotSize = cellSize * 0.6f
                            DotNode(
                                color = dot.color,
                                modifier = Modifier
                                    .offset(
                                        x = cellSize * dot.position.column + (cellSize - dotSize) / 2,
                                        y = cellSize * dot.position.row + (cellSize - dotSize) / 2
                                    ),
                                dotSize = dotSize
                            )
                        }
                    }
                }
            }
        }
    }
}
