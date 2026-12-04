package com.example.colorlink.data.mapper

import com.example.colorlink.data.model.*
import com.example.colorlink.domain.model.DotColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LevelMapperTest {

    @Test
    fun mapLevelDtoToDomainLevel() {
        val dto = LevelDto(
            id = "test_001",
            number = 1,
            difficulty = "BEGINNER",
            gridSize = GridSizeDto(5, 5),
            pairs = listOf(
                DotPairDto(
                    id = "pair_1",
                    color = "Red",
                    start = PositionDto(0, 0),
                    end = PositionDto(4, 4)
                )
            ),
            starRules = StarRulesDto(10, 20)
        )

        val domain = dto.toDomain()

        assertEquals("test_001", domain.id)
        assertEquals(5, domain.rows)
        assertEquals(5, domain.columns)
        assertEquals(2, domain.dots.size)
        assertEquals(DotColor.Red, domain.dots[0].color)
        assertEquals(0, domain.dots[0].position.row)
        assertEquals(0, domain.dots[0].position.column)
    }

    @Test
    fun tenColorsMapToTheirOwnColors() {
        assertEquals(DotColor.Orange, "ORANGE".toDotColor())
        assertEquals(DotColor.Pink, "Pink".toDotColor())
        assertEquals(DotColor.White, "WHITE".toDotColor())
        assertEquals(DotColor.Brown, "brown".toDotColor())
    }

    @Test
    fun unknownColorThrows() {
        assertFailsWith<IllegalArgumentException> {
            "Magenta".toDotColor()
        }
    }

    @Test
    fun mixerLevelMapsToOneStartDotPerInputPairAndOneMixerDot() {
        val dto = LevelDto(
            id = "mix_001",
            number = 1,
            difficulty = "EASY",
            gridSize = GridSizeDto(3, 3),
            pairs = listOf(
                DotPairDto("pair_1", "Red", start = PositionDto(0, 1), end = PositionDto(1, 1)),
                DotPairDto("pair_2", "Blue", start = PositionDto(1, 0), end = PositionDto(1, 1))
            ),
            mixers = listOf(
                MixerDto("mixer_1", "Purple", listOf("Red", "Blue"), PositionDto(1, 1))
            )
        )

        val domain = dto.toDomain("mixlab")

        // Expect 2 start dots (Red, Blue) + 1 Mixer dot (Purple with inputs Red, Blue) = 3 dots total
        assertEquals(3, domain.dots.size)

        val mixerDot = domain.dots.find { it.kind == com.example.colorlink.domain.model.DotKind.Mixer }
        assertEquals("mixer_1", mixerDot?.id)
        assertEquals(DotColor.Purple, mixerDot?.color)
        assertEquals(setOf(DotColor.Red, DotColor.Blue), mixerDot?.inputs)

        // Confirm no endpoint dot exists at mixer position (1,1)
        val endpointsAtMixerPos = domain.dots.filter { it.kind == com.example.colorlink.domain.model.DotKind.Endpoint && it.position == com.example.colorlink.domain.model.BoardPosition(1, 1) }
        assertEquals(0, endpointsAtMixerPos.size)
    }
}
