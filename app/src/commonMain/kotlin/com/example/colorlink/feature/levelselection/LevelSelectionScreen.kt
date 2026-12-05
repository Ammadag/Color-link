package com.example.colorlink.feature.levelselection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import com.example.colorlink.core.ui.components.ColorLinkScaffold
import com.example.colorlink.core.ui.components.CurrencyPill
import com.example.colorlink.core.ui.components.CurrencyPillType
import com.example.colorlink.core.ui.components.GlassSurface
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.core.ui.theme.msp
import com.example.colorlink.feature.levelselection.components.LevelCard
import com.example.colorlink.ui.components.ColorLinkMainBottomNavBar
import com.example.colorlink.ui.navigation.MainTab

@Composable
fun LevelSelectionScreen(
    state: LevelSelectionState,
    onIntent: (LevelSelectionIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    ColorLinkScaffold(
        modifier = modifier,
        bottomBar = {
            ColorLinkMainBottomNavBar(
                currentTab = MainTab.Levels,
                onTabClick = { tab -> onIntent(LevelSelectionIntent.TabClicked(tab)) }
            )
        }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.mdp())
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.mdp()),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Levels",
                    style = ColorLinkTheme.typography.headlineLg,
                    color = NeonGlass.TextStrong
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.mdp())) {
                    CurrencyPill(type = CurrencyPillType.Coin, value = "${state.coins}")
                    CurrencyPill(type = CurrencyPillType.Hint, value = "${state.hints}")
                }
            }

            Spacer(modifier = Modifier.height(12.mdp()))

            // Pack Tabs
            val currentPack = state.packs.find { it.id == state.selectedPackId }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.mdp()),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(state.packs) { pack ->
                    val isSelected = state.selectedPackId == pack.id
                    val isPackCompleted = state.completedPackIds.contains(pack.id)

                    GlassSurface(
                        modifier = Modifier
                            .height(36.mdp())
                            .then(
                                if (isSelected) {
                                    Modifier.shadow(
                                        elevation = 8.mdp(),
                                        shape = CircleShape,
                                        spotColor = Color(0xFF6E8CFF).copy(alpha = 0.3f),
                                        ambientColor = Color(0xFF6E8CFF).copy(alpha = 0.3f)
                                    )
                                } else Modifier
                            ),
                        shape = CircleShape,
                        blur = false,
                        onClick = { onIntent(LevelSelectionIntent.PackSelected(pack.id)) }
                    ) {
                        Row(
                            modifier = Modifier
                                .then(
                                    if (isSelected) {
                                        Modifier.background(
                                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                                listOf(NeonGlass.AccentTop.copy(alpha = 0.32f), NeonGlass.AccentBottom.copy(alpha = 0.18f))
                                            )
                                        )
                                    } else Modifier
                                )
                                .padding(horizontal = 14.mdp()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (!pack.isUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF7D86A6),
                                    modifier = Modifier
                                        .size(13.mdp())
                                        .padding(end = 4.mdp())
                                )
                            }
                            Text(
                                text = pack.title,
                                style = ColorLinkTheme.typography.labelLg.copy(fontSize = 13.5.msp()),
                                color = if (isSelected) NeonGlass.TextStrong else if (!pack.isUnlocked) Color(0xFF7D86A6) else NeonGlass.TextMuted
                            )
                            if (isPackCompleted) {
                                Text(
                                    text = " ✓",
                                    style = ColorLinkTheme.typography.labelLg.copy(fontSize = 13.5.msp()),
                                    color = NeonGlass.Positive
                                )
                            }
                            if (pack.id == "mixlab") {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 4.mdp())
                                        .size(6.mdp())
                                        .clip(CircleShape)
                                        .background(NeonGlass.Lavender)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.mdp()))

            // Pack Card Header
            if (currentPack != null) {
                val rows = state.levels.firstOrNull()?.level?.rows ?: 5
                val cols = state.levels.firstOrNull()?.level?.columns ?: 5
                val totalStarsEarned = state.levels.sumOf { it.progress?.stars ?: 0 }
                val maxPackStars = state.totalCount * 3

                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.mdp()),
                    shape = RoundedCornerShape(24.mdp()),
                    strong = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.mdp()),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${currentPack.title} · ${rows}×${cols}",
                                style = ColorLinkTheme.typography.headlineMd.copy(fontSize = 20.msp()),
                                color = NeonGlass.TextStrong
                            )
                            Spacer(modifier = Modifier.height(2.mdp()))
                            if (currentPack.isUnlocked) {
                                val statusSub = "${state.completedCount} of ${state.totalCount} solved"
                                Text(
                                    text = statusSub,
                                    style = ColorLinkTheme.typography.bodyMd,
                                    color = NeonGlass.TextMuted
                                )
                                Spacer(modifier = Modifier.height(6.mdp()))
                                val progressRatio = if (state.totalCount > 0) state.completedCount.toFloat() / state.totalCount else 0f
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.9f)
                                        .height(4.mdp())
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.1f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize(progressRatio)
                                            .background(NeonGlass.AccentGradient)
                                    )
                                }
                            } else {
                                val prevTitle = state.packs.find { it.id == currentPack.unlockAfter }?.title ?: "previous pack"
                                Text(
                                    text = "Solve 15 in $prevTitle to unlock",
                                    style = ColorLinkTheme.typography.bodyMd,
                                    color = Color(0xFF7D86A6)
                                )
                            }
                        }

                        // Divider
                        Box(
                            modifier = Modifier
                                .width(1.mdp())
                                .height(40.mdp())
                                .background(Color.White.copy(alpha = 0.1f))
                        )

                        Spacer(modifier = Modifier.width(12.mdp()))

                        // Stars Summary
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = NeonGlass.Gold,
                                    modifier = Modifier.size(18.mdp())
                                )
                                Spacer(modifier = Modifier.width(2.mdp()))
                                Text(
                                    text = "$totalStarsEarned",
                                    style = ColorLinkTheme.typography.number.copy(fontSize = 22.msp()),
                                    color = NeonGlass.TextStrong
                                )
                            }
                            Text(
                                text = "of $maxPackStars stars",
                                style = ColorLinkTheme.typography.labelSm,
                                color = NeonGlass.TextMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.mdp()))

            // Level Grid (5 columns, gap 9.mdp(), tiles 62.mdp() high)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 20.mdp())
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = ColorLinkTheme.colors.primary
                    )
                } else {
                    val firstUnsolvedIdx = state.levels.indexOfFirst { it.progress?.isCompleted != true }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(9.mdp()),
                        verticalArrangement = Arrangement.spacedBy(9.mdp()),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 104.mdp())
                    ) {
                        itemsIndexed(state.levels) { index, levelWithProgress ->
                            val isNextToPlay = index == firstUnsolvedIdx && (currentPack?.isUnlocked == true)
                            LevelCard(
                                levelWithProgress = levelWithProgress,
                                onClick = { onIntent(LevelSelectionIntent.LevelClicked(it)) },
                                isPackUnlocked = currentPack?.isUnlocked == true,
                                isNextToPlay = isNextToPlay
                            )
                        }
                    }
                }
            }
        }
    }
}
