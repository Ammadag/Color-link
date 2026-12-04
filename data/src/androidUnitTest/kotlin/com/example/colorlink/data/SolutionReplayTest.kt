package com.example.colorlink.data

import com.example.colorlink.data.mapper.toDomain
import com.example.colorlink.data.model.LevelPackDto
import com.example.colorlink.domain.logic.GameplayValidator
import com.example.colorlink.domain.model.DotKind
import com.example.colorlink.domain.model.MoveResult
import com.example.colorlink.domain.usecase.ApplyCutsUseCase
import com.example.colorlink.domain.usecase.StartPathUseCase
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SolutionReplayTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val startPathUseCase = StartPathUseCase()
    private val applyCutsUseCase = ApplyCutsUseCase()

    @Test
    fun replayAllBundledSolutionsThroughGameplayRules() {
        val levelsDir = File("src/commonMain/composeResources/files/levels")
        val levelFiles = levelsDir.listFiles { _, name -> name.endsWith(".json") }
            ?: throw IllegalStateException("Levels directory not found or empty: ${levelsDir.absolutePath}")

        assertTrue("Should find level JSON files", levelFiles.isNotEmpty())

        for (file in levelFiles) {
            val packId = file.nameWithoutExtension
            val jsonText = file.readText()
            val packDto = json.decodeFromString<LevelPackDto>(jsonText)

            for (levelDto in packDto.levels) {
                val level = levelDto.toDomain(packId)
                if (level.solutions.isEmpty()) continue

                val mixerPositions = level.dots.filter { it.kind == DotKind.Mixer }.map { it.position }.toSet()

                // Test 1: Forward direction
                replayLevelSolutions(packId, level, reverseNonMixer = false, mixerPositions = mixerPositions)

                // Test 2: Reverse direction for non-mixer paths
                replayLevelSolutions(packId, level, reverseNonMixer = true, mixerPositions = mixerPositions)
            }
        }
    }

    private fun replayLevelSolutions(
        packId: String,
        level: com.example.colorlink.domain.model.Level,
        reverseNonMixer: Boolean,
        mixerPositions: Set<com.example.colorlink.domain.model.BoardPosition>
    ) {
        var currentPaths = emptyList<com.example.colorlink.domain.model.ColorPath>()

        for (solPath in level.solutions) {
            val isMixerTarget = solPath.cells.last() in mixerPositions
            val cellsToPlay = if (reverseNonMixer && !isMixerTarget) solPath.cells.reversed() else solPath.cells

            val startPos = cellsToPlay.first()
            val (pathsAfterStart, initialActive) = startPathUseCase(level, currentPaths, startPos)
            assertTrue(
                "Pack $packId level ${level.id} color ${solPath.color} failed to start path at $startPos",
                initialActive != null
            )

            val pathsAtStrokeStart = pathsAfterStart
            var activePath = initialActive!!
            var lastMoveResult: MoveResult? = null

            for (cell in cellsToPlay.drop(1)) {
                lastMoveResult = GameplayValidator.validateMove(level, currentPaths, activePath, cell)
                when (lastMoveResult) {
                    is MoveResult.Valid -> {
                        activePath = lastMoveResult.updatedPath
                        currentPaths = applyCutsUseCase(level, pathsAtStrokeStart, activePath)
                    }
                    is MoveResult.Completed -> {
                        currentPaths = applyCutsUseCase(level, pathsAtStrokeStart, lastMoveResult.completedPath) + lastMoveResult.completedPath
                    }
                    else -> {
                        throw AssertionError("Pack $packId level ${level.id} color ${solPath.color} move to $cell returned unexpected result: $lastMoveResult")
                    }
                }
            }

            assertTrue(
                "Pack $packId level ${level.id} color ${solPath.color} last move should be Completed, got $lastMoveResult",
                lastMoveResult is MoveResult.Completed
            )
        }

        assertTrue(
            "Pack $packId level ${level.id} checkWinCondition failed after replaying all solution paths",
            GameplayValidator.checkWinCondition(level, currentPaths)
        )
    }
}
