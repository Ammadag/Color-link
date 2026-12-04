package com.example.colorlink.feature.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.colorlink.core.ui.components.ColorLinkScaffold
import com.example.colorlink.core.ui.components.GlassSurface
import com.example.colorlink.core.ui.components.PrimaryGlowButton
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.core.ui.theme.msp

@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { state.totalPages })

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            onIntent(OnboardingIntent.PageChanged(page))
        }
    }

    LaunchedEffect(state.currentPage) {
        if (pagerState.currentPage != state.currentPage) {
            pagerState.animateScrollToPage(state.currentPage)
        }
    }

    ColorLinkScaffold(
        modifier = modifier,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.mdp(), vertical = 12.mdp())
            ) {
                TextButton(
                    onClick = { onIntent(OnboardingIntent.SkipClicked) },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Skip",
                            style = ColorLinkTheme.typography.labelLg,
                            color = NeonGlass.TextMuted
                        )
                        Spacer(modifier = Modifier.width(4.mdp()))
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = NeonGlass.TextMuted,
                            modifier = Modifier.size(20.mdp())
                        )
                    }
                }
            }
        }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 24.mdp()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                OnboardingPageContent(page, state, onIntent)
            }

            OnboardingProgressIndicator(pagerState.currentPage, state.totalPages)

            Spacer(modifier = Modifier.height(24.mdp()))

            PrimaryGlowButton(
                text = if (pagerState.currentPage == state.totalPages - 1) "Start Playing" else "Next",
                onClick = {
                    if (pagerState.currentPage < state.totalPages - 1) {
                        onIntent(OnboardingIntent.NextClicked)
                    } else {
                        onIntent(OnboardingIntent.StartPlayingClicked)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.mdp())
            )
        }
    }
}

@Composable
private fun OnboardingPageContent(
    page: Int,
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit
) {
    val title = when (page) {
        0 -> "Connect matching\ncolors"
        1 -> "Fill the whole\nboard"
        2 -> "Cut crossing\npaths"
        else -> "Accessibility"
    }

    val description = when (page) {
        0 -> "Draw lines between same-colored dots. Fill the whole board without crossing paths."
        1 -> "Every cell must be part of a path. A level is only complete when the board is 100% full."
        2 -> "Drawing through another path severs it. Plan your routes carefully to win."
        else -> "You can display geometric symbols on dots for easier color recognition."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.mdp()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (page == 3) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.mdp()),
                shape = RoundedCornerShape(24.mdp())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.mdp()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Some colors look alike to me",
                        style = ColorLinkTheme.typography.bodyLg,
                        color = NeonGlass.TextStrong,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.colorBlindMode,
                        onCheckedChange = { onIntent(OnboardingIntent.ToggleColorBlindMode(it)) }
                    )
                }
            }
        } else {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(1000)) + scaleIn(tween(800, easing = FastOutSlowInEasing))
            ) {
                OnboardingHeroIllustration(page)
            }
        }

        Spacer(modifier = Modifier.height(24.mdp()))

        Text(
            text = title,
            style = ColorLinkTheme.typography.headlineLg.copy(
                fontWeight = FontWeight.Bold,
                lineHeight = 30.msp()
            ),
            color = NeonGlass.TextStrong,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.mdp()))

        Text(
            text = description,
            style = ColorLinkTheme.typography.bodyMd.copy(
                lineHeight = 19.msp()
            ),
            color = NeonGlass.TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.mdp())
        )
    }
}

@Composable
private fun OnboardingHeroIllustration(page: Int) {
    val cyan = ColorLinkTheme.colors.gameCyan
    val purple = ColorLinkTheme.colors.gamePurple
    val yellow = ColorLinkTheme.colors.gameYellow

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val pathProgress = remember { Animatable(0f) }
    LaunchedEffect(page) {
        pathProgress.snapTo(0f)
        pathProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(1500, easing = FastOutSlowInEasing)
        )
    }

    GlassSurface(
        modifier = Modifier.size(width = 320.mdp(), height = 260.mdp()),
        shape = RoundedCornerShape(28.mdp()),
        strong = true
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridCount = 8
                val stepX = size.width / gridCount
                val stepY = size.height / gridCount

                for (i in 0..gridCount) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.02f),
                        start = Offset(i * stepX, 0f),
                        end = Offset(i * stepX, size.height),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.02f),
                        start = Offset(0f, i * stepY),
                        end = Offset(size.width, i * stepY),
                        strokeWidth = 1f
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(width = 240.mdp(), height = 140.mdp()),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val startDot = Offset(size.width * 0.2f, size.height * 0.6f)
                        val endDot = Offset(size.width * 0.8f, size.height * 0.4f)

                        val curvePath = Path().apply {
                            moveTo(startDot.x, startDot.y)
                            when (page) {
                                0 -> cubicTo(
                                    x1 = size.width * 0.4f, y1 = size.height * 0.2f,
                                    x2 = size.width * 0.6f, y2 = size.height * 0.9f,
                                    x3 = endDot.x, y3 = endDot.y
                                )
                                1 -> cubicTo(
                                    x1 = size.width * 0.3f, y1 = size.height * 0.8f,
                                    x2 = size.width * 0.7f, y2 = size.height * 0.2f,
                                    x3 = endDot.x, y3 = endDot.y
                                )
                                else -> lineTo(endDot.x, endDot.y)
                            }
                        }

                        val pathMeasure = PathMeasure()
                        pathMeasure.setPath(curvePath, false)
                        val length = pathMeasure.length
                        val partialPath = Path()
                        pathMeasure.getSegment(0f, length * pathProgress.value, partialPath, true)

                        val color1 = if (page == 1) yellow else cyan
                        val color2 = purple

                        drawPath(
                            path = partialPath,
                            brush = Brush.linearGradient(listOf(color1, color2)),
                            style = Stroke(
                                width = 14f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            ),
                            alpha = 0.5f
                        )

                        drawPath(
                            path = partialPath,
                            color = Color.White.copy(alpha = 0.9f),
                            style = Stroke(
                                width = 4f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        drawCircle(color = color1, radius = 16f, center = startDot)
                        drawCircle(color = color1.copy(alpha = 0.4f * glowAlpha), radius = 32f, center = startDot)

                        drawCircle(color = color2, radius = 16f, center = endDot)
                        drawCircle(color = color2.copy(alpha = 0.4f * glowAlpha), radius = 32f, center = endDot)
                    }
                }

                Spacer(modifier = Modifier.height(16.mdp()))

                Text(
                    text = "COLOR LINK",
                    style = ColorLinkTheme.typography.headlineMd.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = NeonGlass.TextStrong
                )
            }
        }
    }
}

@Composable
private fun OnboardingProgressIndicator(current: Int, total: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.mdp()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { index ->
            val isSelected = index == current
            val width by animateDpAsState(
                targetValue = if (isSelected) 36.mdp() else 12.mdp(),
                label = "width",
                animationSpec = tween(400, easing = FastOutSlowInEasing)
            )
            val color = if (isSelected) ColorLinkTheme.colors.primary else Color.White.copy(alpha = 0.15f)

            Box(
                modifier = Modifier
                    .size(width = width, height = 8.mdp())
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
