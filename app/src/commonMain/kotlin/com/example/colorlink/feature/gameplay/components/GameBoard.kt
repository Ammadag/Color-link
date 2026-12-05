package com.example.colorlink.feature.gameplay.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.colorlink.core.ui.components.DotNode
import com.example.colorlink.ui.accessibility.boardDescription
import com.example.colorlink.core.ui.components.GlassSurface
import com.example.colorlink.core.ui.components.MixerNode
import com.example.colorlink.core.ui.components.ShapeGlyph
import com.example.colorlink.core.ui.components.toComposeColor
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.DotKind
import com.example.colorlink.domain.model.Level

@Composable
fun GameBoard(
    level: Level,
    paths: List<ColorPath>,
    activePath: ColorPath?,
    onStartDrag: (BoardPosition) -> Unit,
    onDragTo: (BoardPosition) -> Unit,
    onEndDrag: () -> Unit,
    modifier: Modifier = Modifier,
    hintPath: ColorPath? = null,
    emptyCellsHint: Set<BoardPosition> = emptySet(),
    colorBlindMode: Boolean = false
) {
    val colors = ColorLinkTheme.colors
    val density = LocalDensity.current

    val resolvedPaths = remember(paths, colors) {
        paths.map { Triple(it.cells, it.color.toComposeColor(colors), it.isCompleted) }
    }
    val resolvedActivePath = remember(activePath, colors) {
        activePath?.let { it.cells to it.color.toComposeColor(colors) }
    }
    val resolvedHintPath = remember(hintPath, colors) {
        hintPath?.let { it.cells to it.color.toComposeColor(colors) }
    }

    // Pulse animation for empty cells hint
    val pulseAlpha = remember { Animatable(0f) }
    LaunchedEffect(emptyCellsHint.isNotEmpty()) {
        if (emptyCellsHint.isNotEmpty()) {
            pulseAlpha.animateTo(
                targetValue = 0.18f,
                animationSpec = infiniteRepeatable(
                    animation = tween(450, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        } else {
            pulseAlpha.snapTo(0f)
        }
    }

    GlassSurface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(30.mdp()),
        strong = true
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.mdp())
                .rememberBoardPointerInput(
                    rows = level.rows,
                    columns = level.columns,
                    onStartDrag = onStartDrag,
                    onDragTo = onDragTo,
                    onEndDrag = onEndDrag
                )
        ) {
            val boardSizePx = constraints.maxWidth.toFloat()
            val cellSize = boardSizePx / level.columns

            // 1. Wells Background
            Canvas(modifier = Modifier.fillMaxSize()) {
                val mixerPositions = level.dots.filter { it.kind == DotKind.Mixer }.map { it.position }.toSet()
                val completedCellColors = mutableMapOf<BoardPosition, Color>()

                resolvedPaths.forEach { (cells, color, isCompleted) ->
                    if (isCompleted) {
                        cells.forEach { pos ->
                            if (pos !in mixerPositions) {
                                completedCellColors[pos] = color
                            }
                        }
                    }
                }

                for (r in 0 until level.rows) {
                    for (c in 0 until level.columns) {
                        val pos = BoardPosition(r, c)
                        val x = c * cellSize
                        val y = r * cellSize
                        val inset = 2f
                        val wellSize = Size(cellSize - 2 * inset, cellSize - 2 * inset)
                        val wellOffset = Offset(x + inset, y + inset)
                        val corner = CornerRadius(0.20f * cellSize, 0.20f * cellSize)

                        // Base well
                        drawRoundRect(
                            color = NeonGlass.WellColor,
                            topLeft = wellOffset,
                            size = wellSize,
                            cornerRadius = corner
                        )

                        // Completed path fill
                        completedCellColors[pos]?.let { pathColor ->
                            drawRoundRect(
                                color = pathColor.copy(alpha = 0.12f),
                                topLeft = wellOffset,
                                size = wellSize,
                                cornerRadius = corner
                            )
                        }

                        // Empty cell pulse
                        if (pos in emptyCellsHint) {
                            drawRoundRect(
                                color = Color(0xFF50DFFC).copy(alpha = pulseAlpha.value),
                                topLeft = wellOffset,
                                size = wellSize,
                                cornerRadius = corner
                            )
                        }

                        // Top inner shadow line (black α 0.65)
                        drawLine(
                            color = Color.Black.copy(alpha = 0.65f),
                            start = Offset(x + inset + corner.x, y + inset),
                            end = Offset(x + cellSize - inset - corner.x, y + inset),
                            strokeWidth = 1.dp.toPx()
                        )

                        // Bottom inner shadow line (white α 0.05)
                        drawLine(
                            color = Color.White.copy(alpha = 0.05f),
                            start = Offset(x + inset + corner.x, y + cellSize - inset),
                            end = Offset(x + cellSize - inset - corner.x, y + cellSize - inset),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }

            // 2. Lines
            Canvas(modifier = Modifier.fillMaxSize()) {
                // 2.1 Hint Path
                resolvedHintPath?.let { (cells, color) ->
                    drawNeonPath(cells, color.copy(alpha = 0.35f), cellSize, isDashed = true)
                }

                // 2.2 Existing Paths
                resolvedPaths.forEach { (cells, color, _) ->
                    drawNeonPath(cells, color, cellSize)
                }

                // 2.3 Active Path
                resolvedActivePath?.let { (cells, color) ->
                    drawNeonPath(cells, color, cellSize)

                    // Active Path Head Ring & Glow
                    val headCell = cells.lastOrNull()
                    if (headCell != null) {
                        val headOffset = headCell.toOffset(cellSize)
                        val headRadius = 0.34f * cellSize

                        // Glow
                        drawCircle(
                            color = color.copy(alpha = 0.35f),
                            radius = headRadius * 1.3f,
                            center = headOffset
                        )

                        // 2px White Ring
                        drawCircle(
                            color = Color.White.copy(alpha = 0.95f),
                            radius = headRadius,
                            center = headOffset,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            if (colorBlindMode) {
                resolvedHintPath?.let { (cells, _) ->
                    val first = cells.firstOrNull()
                    val shape = level.dots.find { it.position == first }?.shape
                    if (first != null && shape != null) {
                        val x = with(density) { (first.column * cellSize).toDp() }
                        val y = with(density) { (first.row * cellSize).toDp() }
                        val cSize = with(density) { cellSize.toDp() }
                        Box(modifier = Modifier.offset(x = x, y = y).size(cSize), contentAlignment = Alignment.Center) {
                            ShapeGlyph(shape = shape, color = colors.background.copy(alpha = 0.85f), modifier = Modifier.size(cSize * 0.25f))
                        }
                    }
                }

                resolvedActivePath?.let { (cells, _) ->
                    val last = cells.lastOrNull()
                    val first = cells.firstOrNull()
                    val shape = level.dots.find { it.position == first }?.shape
                    if (last != null && shape != null) {
                        val x = with(density) { (last.column * cellSize).toDp() }
                        val y = with(density) { (last.row * cellSize).toDp() }
                        val cSize = with(density) { cellSize.toDp() }
                        Box(modifier = Modifier.offset(x = x, y = y).size(cSize), contentAlignment = Alignment.Center) {
                            ShapeGlyph(shape = shape, color = colors.background.copy(alpha = 0.85f), modifier = Modifier.size(cSize * 0.25f))
                        }
                    }
                }
            }

            // 3. Dots & Mixers
            level.dots.forEach { dot ->
                val isActive = activePath?.color == dot.color

                val xOffset = with(density) { (dot.position.column * cellSize).toDp() }
                val yOffset = with(density) { (dot.position.row * cellSize).toDp() }
                val cellSizeDp = with(density) { cellSize.toDp() }

                Box(
                    modifier = Modifier
                        .offset(x = xOffset, y = yOffset)
                        .size(cellSizeDp),
                    contentAlignment = Alignment.Center
                ) {
                    if (dot.kind == DotKind.Mixer) {
                        val isFilled = com.example.colorlink.domain.logic.GameplayValidator.isMixerFilled(level, dot, paths)
                        MixerNode(
                            outputColor = dot.color,
                            inputColors = dot.inputs,
                            isFilled = isFilled,
                            size = cellSizeDp
                        )
                    } else {
                        DotNode(
                            color = dot.color,
                            isActive = isActive,
                            dotSize = cellSizeDp * 0.62f
                        )
                        if (colorBlindMode) {
                            val s = dot.shape
                            if (s != null) {
                                ShapeGlyph(
                                    shape = s,
                                    color = Color(0xFF060A18).copy(alpha = 0.82f),
                                    modifier = Modifier.size(cellSizeDp * 0.27f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.rememberBoardPointerInput(
    rows: Int,
    columns: Int,
    onStartDrag: (BoardPosition) -> Unit,
    onDragTo: (BoardPosition) -> Unit,
    onEndDrag: () -> Unit
): Modifier = pointerInput(rows, columns) {
    val boardSizePx = size.width.toFloat()

    detectDragGestures(
        onDragStart = { offset ->
            offset.toBoardPosition(boardSizePx, rows, columns)?.let(onStartDrag)
        },
        onDrag = { change, _ ->
            change.position.toBoardPosition(boardSizePx, rows, columns)?.let(onDragTo)
        },
        onDragEnd = onEndDrag,
        onDragCancel = onEndDrag
    )
}

fun Offset.toBoardPosition(
    boardSizePx: Float,
    rows: Int,
    columns: Int
): BoardPosition? {
    if (x !in 0f..boardSizePx || y !in 0f..boardSizePx) return null

    val col = (x / (boardSizePx / columns)).toInt().coerceIn(0, columns - 1)
    val row = (y / (boardSizePx / rows)).toInt().coerceIn(0, rows - 1)

    return BoardPosition(row = row, column = col)
}

private fun DrawScope.drawNeonPath(
    cells: List<BoardPosition>,
    color: Color,
    cellSize: Float,
    isDashed: Boolean = false
) {
    if (cells.size < 2) return

    val path = Path().apply {
        val first = cells.first().toOffset(cellSize)
        moveTo(first.x, first.y)
        cells.drop(1).forEach {
            val next = it.toOffset(cellSize)
            lineTo(next.x, next.y)
        }
    }

    val effect = if (isDashed) {
        PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
    } else null

    val mainWidth = cellSize * 0.30f

    // 1. Glow path (width = 0.30*C + 8px, color α 0.35)
    if (!isDashed) {
        drawPath(
            path = path,
            color = color.copy(alpha = 0.35f),
            style = Stroke(
                width = mainWidth + 8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }

    // 2. Core path (width = 0.30*C)
    drawPath(
        path = path,
        color = if (isDashed) color.copy(alpha = 0.35f) else color,
        style = Stroke(
            width = mainWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = effect
        )
    )
}

private fun BoardPosition.toOffset(cellSize: Float): Offset {
    return Offset(
        x = (column + 0.5f) * cellSize,
        y = (row + 0.5f) * cellSize
    )
}
