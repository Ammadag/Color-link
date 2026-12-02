package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FixedClock
import com.example.colorlink.domain.model.Level
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class GetDailyPuzzleLevelUseCaseTest {

    private val level1 = Level("l1", packId = "classic", number = 1, rows = 2, columns = 2, dots = emptyList())
    private val level2 = Level("l2", packId = "classic", number = 2, rows = 2, columns = 2, dots = emptyList())
    private val repo = FakeLevelRepositoryForNav(mapOf("classic" to listOf(level1, level2)))
    private val clock = FixedClock()

    private val useCase = GetDailyPuzzleLevelUseCase(repo, clock)

    @Test
    fun sameDateReturnsSameLevelId() = runTest {
        val d1 = LocalDate(2026, 1, 2)
        val res1 = useCase(d1)
        val res2 = useCase(d1)

        assertEquals("daily_2026-01-02", res1.id)
        assertEquals(res1.id, res2.id)
    }

    @Test
    fun differentDatesReturnDifferentLevels() = runTest {
        val d1 = LocalDate(2026, 1, 2)
        val d2 = LocalDate(2026, 1, 3)

        val res1 = useCase(d1)
        val res2 = useCase(d2)

        assertEquals("daily_2026-01-02", res1.id)
        assertEquals("daily_2026-01-03", res2.id)
        assertNotEquals(res1.number, res2.number)
    }
}
