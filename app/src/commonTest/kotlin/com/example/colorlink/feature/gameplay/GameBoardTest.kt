package com.example.colorlink.feature.gameplay

import androidx.compose.ui.geometry.Offset
import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.feature.gameplay.components.toBoardPosition
import kotlin.test.Test
import kotlin.test.assertEquals

class GameBoardTest {

    @Test
    fun offsetToBoardPositionMapping5x5() {
        val boardSizePx = 500f
        val rows = 5
        val cols = 5
        val cellSize = boardSizePx / cols // 100f

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val expected = BoardPosition(r, c)

                // Center
                val center = Offset((c + 0.5f) * cellSize, (r + 0.5f) * cellSize)
                assertEquals(expected, center.toBoardPosition(boardSizePx, rows, cols))

                // 1px inside top-left
                val topLeft = Offset(c * cellSize + 1f, r * cellSize + 1f)
                assertEquals(expected, topLeft.toBoardPosition(boardSizePx, rows, cols))

                // 1px inside bottom-right
                val bottomRight = Offset((c + 1) * cellSize - 1f, (r + 1) * cellSize - 1f)
                assertEquals(expected, bottomRight.toBoardPosition(boardSizePx, rows, cols))
            }
        }
    }

    @Test
    fun offsetToBoardPositionMapping10x10() {
        val boardSizePx = 1000f
        val rows = 10
        val cols = 10
        val cellSize = boardSizePx / cols // 100f

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val expected = BoardPosition(r, c)

                // Center
                val center = Offset((c + 0.5f) * cellSize, (r + 0.5f) * cellSize)
                assertEquals(expected, center.toBoardPosition(boardSizePx, rows, cols))

                // 1px inside top-left
                val topLeft = Offset(c * cellSize + 1f, r * cellSize + 1f)
                assertEquals(expected, topLeft.toBoardPosition(boardSizePx, rows, cols))

                // 1px inside bottom-right
                val bottomRight = Offset((c + 1) * cellSize - 1f, (r + 1) * cellSize - 1f)
                assertEquals(expected, bottomRight.toBoardPosition(boardSizePx, rows, cols))
            }
        }
    }
}
