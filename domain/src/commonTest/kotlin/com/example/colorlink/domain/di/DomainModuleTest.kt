package com.example.colorlink.domain.di

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelPack
import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.model.Settings
import com.example.colorlink.domain.model.UserStats
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.SettingsRepository
import com.example.colorlink.domain.repository.UserStatsRepository
import com.example.colorlink.domain.usecase.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull

class DomainModuleTest {

    private val fakeLevelRepo = object : LevelRepository {
        override suspend fun getLevel(levelId: String): Level = throw NotImplementedError()
        override suspend fun getLevelsByPack(packId: String): List<Level> = emptyList()
        override suspend fun getPackIds(): List<String> = emptyList()
        override suspend fun getPacks(): List<LevelPack> = emptyList()
        override suspend fun getDailyLevel(epochDay: Long): Level = throw NotImplementedError()
    }

    private val fakeProgressRepo = object : ProgressRepository {
        override suspend fun saveLevelProgress(progress: LevelProgress) {}
        override suspend fun getLevelProgress(levelId: String): LevelProgress? = null
        override suspend fun getAllProgress(): List<LevelProgress> = emptyList()
    }

    private val fakeUserStatsRepo = object : UserStatsRepository {
        override fun getUserStats(): Flow<UserStats> = MutableStateFlow(UserStats(3, 0, 0))
        override suspend fun updateHints(hints: Int) {}
        override suspend fun updateStreaks(streaks: Int) {}
        override suspend fun updateCoins(coins: Int) {}
        override suspend fun updateLinkIq(value: Double) {}
        override suspend fun addCoins(delta: Int) {}
        override suspend fun addHints(delta: Int) {}
        override suspend fun spendCoins(amount: Int): Boolean = true
        override suspend fun updateLastDailyHintEpochDay(epochDay: Long) {}
        override suspend fun addClaimedPackBonus(packId: String) {}
        override suspend fun updateLastPlayedDate(timestamp: Long) {}
    }

    private val fakeSettingsRepo = object : SettingsRepository {
        override fun getSettings(): Flow<Settings> = MutableStateFlow(Settings())
        override suspend fun updateSettings(settings: Settings) {}
    }

    @Test
    fun allDomainUseCasesCanBeResolved() {
        val app = koinApplication {
            modules(
                domainModule,
                module {
                    single<LevelRepository> { fakeLevelRepo }
                    single<ProgressRepository> { fakeProgressRepo }
                    single<UserStatsRepository> { fakeUserStatsRepo }
                    single<SettingsRepository> { fakeSettingsRepo }
                }
            )
        }

        val koin = app.koin

        assertNotNull(koin.get<ValidateMoveUseCase>())
        assertNotNull(koin.get<CheckWinConditionUseCase>())
        assertNotNull(koin.get<StartPathUseCase>())
        assertNotNull(koin.get<ApplyCutsUseCase>())
        assertNotNull(koin.get<CalculateParTimeUseCase>())
        assertNotNull(koin.get<CalculateStarsUseCase>())
        assertNotNull(koin.get<CalculateLevelScoreUseCase>())
        assertNotNull(koin.get<CalculateLevelDifficultyUseCase>())
        assertNotNull(koin.get<UpdateLinkIqUseCase>())
        assertNotNull(koin.get<AwardLevelCoinsUseCase>())
        assertNotNull(koin.get<AwardPackBonusUseCase>())
        assertNotNull(koin.get<BuyHintUseCase>())
        assertNotNull(koin.get<ClaimDailyHintUseCase>())
        assertNotNull(koin.get<GetDailyPuzzleUseCase>())
        assertNotNull(koin.get<AwardDailyPuzzleUseCase>())
        assertNotNull(koin.get<GetPacksWithUnlockStateUseCase>())
        assertNotNull(koin.get<InterpolateCellsUseCase>())
        assertNotNull(koin.get<GetSettingsUseCase>())
        assertNotNull(koin.get<GetLevelsWithProgressUseCase>())
        assertNotNull(koin.get<GetUserStatsUseCase>())
        assertNotNull(koin.get<GetProgressSummaryUseCase>())
        assertNotNull(koin.get<GetNextLevelUseCase>())
        assertNotNull(koin.get<GetContinueLevelUseCase>())
        assertNotNull(koin.get<UseHintUseCase>())
        assertNotNull(koin.get<UpdateStreakUseCase>())
        assertNotNull(koin.get<GetCurrentStreakUseCase>())
        assertNotNull(koin.get<SaveLevelProgressUseCase>())
        assertNotNull(koin.get<GetHintUseCase>())

        app.close()
    }
}
