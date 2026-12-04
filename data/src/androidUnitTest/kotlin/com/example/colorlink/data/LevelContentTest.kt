package com.example.colorlink.data

import com.example.colorlink.data.mapper.toDomain
import com.example.colorlink.data.model.LevelPackDto
import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.DotKind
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

    private val VALID_MIXES = mapOf(
        setOf("RED", "BLUE") to "PURPLE",
        setOf("RED", "YELLOW") to "ORANGE",
        setOf("BLUE", "YELLOW") to "GREEN",
        setOf("RED", "WHITE") to "PINK",
        setOf("BLUE", "WHITE") to "CYAN"
    )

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

                // F17 mixer checks
                levelDto.mixers?.forEach { mixer ->
                    val expectedOutput = VALID_MIXES[mixer.inputs.map { it.uppercase() }.toSet()]
                    assertEquals(
                        "Pack $packId level ${levelDto.id} mixer ${mixer.id} has invalid mix ${mixer.inputs}",
                        expectedOutput,
                        mixer.output.uppercase()
                    )
                }

                val level = try {
                    levelDto.toDomain()
                } catch (e: Exception) {
                    throw AssertionError("Pack $packId level ${levelDto.id} failed to map: ${e.message}", e)
                }

                val dotPositions = mutableSetOf<BoardPosition>()

                for (dot in level.dots) {
                    val pos = dot.position
                    assertTrue(
                        "Pack $packId level ${level.id} dot ${dot.id} out of bounds: $pos",
                        pos.row in 0 until level.rows && pos.column in 0 until level.columns
                    )

                    assertTrue(
                        "Pack $packId level ${level.id} multiple dots share position $pos",
                        dotPositions.add(pos)
                    )
                }

                // Rule 2: Each color has either 2 endpoint dots, or 1 endpoint dot + exactly 1 mixer listing it as input
                for (dot in level.dots.filter { it.kind == DotKind.Endpoint }) {
                    val endpointCount = level.dots.count { it.kind == DotKind.Endpoint && it.color == dot.color }
                    val isMixerInput = level.dots.any { it.kind == DotKind.Mixer && dot.color in it.inputs }

                    if (isMixerInput) {
                        assertEquals(
                            "Pack $packId level ${level.id} mixer input color ${dot.color} should have exactly 1 endpoint dot",
                            1,
                            endpointCount
                        )
                    } else {
                        assertEquals(
                            "Pack $packId level ${level.id} color ${dot.color} should have exactly 2 endpoint dots",
                            2,
                            endpointCount
                        )
                    }
                }

                // Solution checks
                if (level.solutions.isNotEmpty()) {
                    val coveredCells = mutableSetOf<BoardPosition>()

                    for (solution in level.solutions) {
                        val path = solution.cells
                        assertTrue(
                            "Pack $packId level ${level.id} solution for ${solution.color} has < 2 cells",
                            path.size >= 2
                        )

                        val pairDots = level.dots.filter { it.color == solution.color || (it.kind == DotKind.Mixer && solution.color in it.inputs) }
                        val startPos = path.first()
                        val endPos = path.last()
                        val dotPositionsOfPair = pairDots.map { it.position }.toSet()

                        assertTrue(
                            "Pack $packId level ${level.id} solution start $startPos is not a valid dot for ${solution.color}",
                            dotPositionsOfPair.contains(startPos)
                        )
                        assertTrue(
                            "Pack $packId level ${level.id} solution end $endPos is not a valid dot for ${solution.color}",
                            dotPositionsOfPair.contains(endPos)
                        )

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

                        val mixerPositions = level.dots.filter { it.kind == DotKind.Mixer }.map { it.position }.toSet()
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
