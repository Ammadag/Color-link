package com.example.colorlink.fakes

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.model.UserStats
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant

class FakeLevelRepository(
    private val levels: Map<String, Level>
) : LevelRepository {
    override suspend fun getLevel(levelId: String): Level {
        return levels[levelId] ?: throw NoSuchElementException("Level $levelId not found")
    }

    override suspend fun getLevelsByPack(packId: String): List<Level> {
        return levels.values.toList()
    }

    override suspend fun getPackIds(): List<String> = listOf("classic", "easy", "medium", "hard")
}

class FakeProgressRepository : ProgressRepository {
    val map = mutableMapOf<String, LevelProgress>()

    override suspend fun saveLevelProgress(progress: LevelProgress) {
        map[progress.levelId] = progress
    }

    override suspend fun getLevelProgress(levelId: String): LevelProgress? {
        return map[levelId]
    }

    override suspend fun getAllProgress(): List<LevelProgress> {
        return map.values.toList()
    }
}

class FakeUserStatsRepository(
    initialStats: UserStats = UserStats(hints = 3, streaks = 0, coins = 100, lastPlayedDate = null)
) : UserStatsRepository {
    val statsFlow = MutableStateFlow(initialStats)

    override fun getUserStats(): Flow<UserStats> = statsFlow

    override suspend fun updateStreaks(streaks: Int) {
        statsFlow.value = statsFlow.value.copy(streaks = streaks)
    }

    override suspend fun updateLastPlayedDate(dateMillis: Long) {
        statsFlow.value = statsFlow.value.copy(lastPlayedDate = dateMillis)
    }

    override suspend fun updateCoins(coins: Int) {
        statsFlow.value = statsFlow.value.copy(coins = coins)
    }

    override suspend fun updateHints(hints: Int) {
        statsFlow.value = statsFlow.value.copy(hints = hints)
    }

    override suspend fun updateLinkIq(value: Double) {
        statsFlow.value = statsFlow.value.copy(linkIq = value)
    }

    override suspend fun addCoins(delta: Int) {
        val current = statsFlow.value.coins
        statsFlow.value = statsFlow.value.copy(coins = maxOf(0, current + delta))
    }

    override suspend fun addHints(delta: Int) {
        val current = statsFlow.value.hints
        statsFlow.value = statsFlow.value.copy(hints = maxOf(0, current + delta))
    }

    override suspend fun spendCoins(amount: Int): Boolean {
        val current = statsFlow.value.coins
        if (current >= amount) {
            statsFlow.value = statsFlow.value.copy(coins = current - amount)
            return true
        }
        return false
    }

    override suspend fun selectDotSkin(id: String) {
        statsFlow.value = statsFlow.value.copy(selectedDotSkin = id)
    }

    override suspend fun unlockDotSkin(id: String) {
        val current = statsFlow.value.unlockedDotSkins
        statsFlow.value = statsFlow.value.copy(unlockedDotSkins = current + id, selectedDotSkin = id)
    }

    override suspend fun selectBoardTheme(id: String) {
        statsFlow.value = statsFlow.value.copy(selectedBoardTheme = id)
    }

    override suspend fun unlockBoardTheme(id: String) {
        val current = statsFlow.value.unlockedBoardThemes
        statsFlow.value = statsFlow.value.copy(unlockedBoardThemes = current + id, selectedBoardTheme = id)
    }

    override suspend fun updateLastDailyHintEpochDay(epochDay: Long) {
        statsFlow.value = statsFlow.value.copy(lastDailyHintEpochDay = epochDay)
    }

    override suspend fun addClaimedPackBonus(packId: String) {
        val current = statsFlow.value.claimedPackBonuses
        statsFlow.value = statsFlow.value.copy(claimedPackBonuses = current + packId)
    }
}

class FixedClock(
    private val nowInstant: Instant = Instant.parse("2026-01-02T01:00:00Z")
) : Clock {
    override fun now(): Instant = nowInstant
}
