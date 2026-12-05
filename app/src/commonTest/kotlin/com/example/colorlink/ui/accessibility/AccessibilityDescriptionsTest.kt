package com.example.colorlink.ui.accessibility

import com.example.colorlink.domain.model.*
import kotlin.test.Test
import kotlin.test.assertEquals

class AccessibilityDescriptionsTest {

    @Test
    fun boardDescriptionFormatsNormalAndMixerBoards() {
        val normalLevel = Level(
            id = "n1", number = 1, rows = 6, columns = 6,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 0)),
                Dot("r2", DotColor.Red, BoardPosition(0, 1)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                Dot("b2", DotColor.Blue, BoardPosition(1, 1))
            )
        )
        val redPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)), isCompleted = true)

        val descNormal = boardDescription(normalLevel, listOf(redPath))
        assertEquals("6 by 6 board, 1 of 2 links connected", descNormal)

        val mixerDot = Dot("m1", DotColor.Purple, BoardPosition(1, 1), kind = DotKind.Mixer, inputs = setOf(DotColor.Red, DotColor.Blue))
        val mixerLevel = Level(
            id = "m1", number = 1, rows = 6, columns = 6,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 0)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                mixerDot
            )
        )

        val descMixerEmpty = boardDescription(mixerLevel, listOf(redPath))
        assertEquals("6 by 6 board, 1 of 2 links connected, purple mixer empty", descMixerEmpty)
    }

    @Test
    fun levelTileDescriptionFormatsStates() {
        val level = Level("l1", "warmup", 12, 5, 5, emptyList())
        val solvedLevel = LevelWithProgress(level, isUnlocked = true, progress = LevelProgress("l1", isCompleted = true, bestMoves = 5, stars = 3, completedAtMillis = 1000L))
        val nextLevel = LevelWithProgress(level, isUnlocked = true, progress = null)
        val unplayedLevel = LevelWithProgress(level, isUnlocked = true, progress = null)
        val lockedLevel = LevelWithProgress(level, isUnlocked = false, progress = null)

        assertEquals("Level 12, 3 stars", levelTileDescription(solvedLevel, isPackUnlocked = true, isNextToPlay = false))
        assertEquals("Level 12, next to play", levelTileDescription(nextLevel, isPackUnlocked = true, isNextToPlay = true))
        assertEquals("Level 12, not played", levelTileDescription(unplayedLevel, isPackUnlocked = true, isNextToPlay = false))
        assertEquals("Level 12, locked", levelTileDescription(lockedLevel, isPackUnlocked = false, isNextToPlay = false))
    }
}
