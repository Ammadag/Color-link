package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StartPathUseCaseTest {

    private val useCase = StartPathUseCase()

    @Test
    fun touchingMixerReturnsNull() {
        val mixerDot = Dot(
            id = "mixer_1",
            color = DotColor.Purple,
            position = BoardPosition(1, 1),
            kind = DotKind.Mixer,
            inputs = setOf(DotColor.Red, DotColor.Blue)
        )
        val level = Level(
            id = "mix_test", number = 1, rows = 2, columns = 2,
            dots = listOf(mixerDot)
        )

        val (paths, active) = useCase(level, emptyList(), BoardPosition(1, 1))

        assertEquals(emptyList(), paths)
        assertNull(active)
    }
}
