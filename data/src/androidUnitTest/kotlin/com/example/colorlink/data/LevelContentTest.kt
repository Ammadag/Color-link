package com.example.colorlink.data

import com.example.colorlink.data.mapper.toDomain
import com.example.colorlink.data.model.LevelPackDto
import com.example.colorlink.domain.model.BoardPosition
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class LevelContentTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Test
    fun validateAllBundledLevels() {
        val levelsDir = File("src/commonMain/composeResources/files/levels")
        val levelFiles = levelsDir.listFiles { _, name -> name.endsWith(".json") }
            ?: throw IllegalStateException("Levels directory not found or empty: ${levelsDir.absolutePath}")

        assertTrue("Should find at least 1 level JSON file", levelFiles.isNotEmpty())

        for (file in levelFiles) {
            val packId = file.nameWithoutExtension
            val jsonText = file.readText()
            val packDto = json.decodeFromString<LevelPackDto>(jsonText)

            // Rule 4: level ids unique and numbers 1..levels.size
            val ids = packDto.levels.map { it.id }
            assertEquals("Duplicate level IDs in pack $packId", ids.size, ids.toSet().size)

            val numbers = packDto.levels.map { it.number }
            val expectedNumbers = (1..packDto.levels.size).toList()
            assertEquals("Level numbers in pack $packId must be 1..${packDto.levels.size}", expectedNumbers, numbers)

            for (levelDto in packDto.levels) {
                assertTrue(
                    "Pack $packId level ${levelDto.id} missing difficultyRating",
                    levelDto.difficultyRating != null && levelDto.difficultyRating!! > 0
                )

                val level = try {
                    levelDto.toDomain()
                } catch (e: Exception) {
                    throw AssertionError("Pack $packId level ${levelDto.id} failed to map: ${e.message}", e)
                }

                // Rule 2: Each color used by exactly 1 pair; no two dots share a cell; all dots inside grid
                val dotPositions = mutableSetOf<BoardPosition>()
                val colorsCount = mutableMapOf<com.example.colorlink.domain.model.DotColor, Int>()

                for (dot in level.dots) {
                    val pos = dot.position
                    assertTrue(
                        "Pack $packId level ${level.id} dot ${dot.id} out of bounds: $pos",
                        pos.row in 0 until level.rows && pos.column in 0 until level.columns
                    )

                    val isMixerPos = levelDto.mixers?.any { it.position.row == pos.row && it.position.col == pos.column } == true
                    if (!isMixerPos) {
                        assertTrue(
                            "Pack $packId level ${level.id} multiple dots share position $pos",
                            dotPositions.add(pos)
                        )
                    }

                    colorsCount[dot.color] = (colorsCount[dot.color] ?: 0) + 1
                }

                for ((color, count) in colorsCount) {
                    assertEquals(
                        "Pack $packId level ${level.id} color $color used by $count dots (expected 2)",
                        2,
                        count
                    )
                }

                // Rule 3: Solution checks
                if (level.solutions.isNotEmpty()) {
                    val coveredCells = mutableSetOf<BoardPosition>()

                    for (solution in level.solutions) {
                        val path = solution.cells
                        assertTrue(
                            "Pack $packId level ${level.id} solution for ${solution.color} has < 2 cells",
                            path.size >= 2
                        )

                        // Path starts and ends on pair dots
                        val pairDots = level.dots.filter { it.color == solution.color }
                        assertEquals(
                            "Pack $packId level ${level.id} should have 2 dots for ${solution.color}",
                            2,
                            pairDots.size
                        )
                        val startPos = path.first()
                        val endPos = path.last()
                        val dotPositionsOfPair = pairDots.map { it.position }.toSet()
                        assertTrue(
                            "Pack $packId level ${level.id} solution start $startPos is not a dot for ${solution.color}",
                            dotPositionsOfPair.contains(startPos)
                        )
                        assertTrue(
                            "Pack $packId level ${level.id} solution end $endPos is not a dot for ${solution.color}",
                            dotPositionsOfPair.contains(endPos)
                        )

                        // Orthogonal & adjacent steps, no duplicate cells in same path
                        for (i in 0 until path.size - 1) {
                            val curr = path[i]
                            val next = path[i + 1]
                            val dr = abs(curr.row - next.row)
                            val dc = abs(curr.column - next.column)
                            assertTrue(
                                "Pack $packId level ${level.id} solution step $curr -> $next not orthogonal/adjacent",
                                (dr == 1 && dc == 0) || (dr == 0 && dc == 1)
                            )
                        }

                        // No cell used twice across any path (except mixer cells which receive both input paths)
                        val mixerPositions = levelDto.mixers?.map { BoardPosition(it.position.row, it.position.col) }?.toSet() ?: emptySet()
                        for (pos in path) {
                            if (pos !in mixerPositions) {
                                assertTrue(
                                    "Pack $packId level ${level.id} cell $pos used in multiple solution paths",
                                    coveredCells.add(pos)
                                )
                            } else {
                                coveredCells.add(pos)
                            }
                        }
                    }

                    // All rows * columns cells covered
                    val totalCells = level.rows * level.columns
                    assertEquals(
                        "Pack $packId level ${level.id} solution does not cover all $totalCells cells",
                        totalCells,
                        coveredCells.size
                    )
                }
            }
        }
    }
}
