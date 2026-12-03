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

    override suspend fun getPackIds(): List<String> = listOf("warmup", "easy", "medium", "hard", "expert", "master")

    override suspend fun getPacks(): List<com.example.colorlink.domain.model.LevelPack> {
        return getPackIds().map { com.example.colorlink.domain.model.LevelPack(it, it.replaceFirstChar { c -> c.uppercase() }) }
    }

    override suspend fun getDailyLevel(epochDay: Long): Level {
        return levels.values.firstOrNull { it.packId == "daily" } ?: levels.values.first()
    }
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

    override suspend fun updateLastPlayedDate(timestamp: Long) {
        statsFlow.value = statsFlow.value.copy(lastPlayedDate = timestamp)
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
