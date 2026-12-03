package com.example.colorlink.di

import com.example.colorlink.domain.di.domainModule
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelPack
import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.model.Settings
import com.example.colorlink.domain.model.UserStats
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.SettingsRepository
import com.example.colorlink.domain.repository.UserStatsRepository
import com.example.colorlink.feature.gameplay.GameplayViewModel
import com.example.colorlink.feature.gameplay.di.gameplayModule
import com.example.colorlink.feature.home.HomeViewModel
import com.example.colorlink.feature.home.di.homeModule
import com.example.colorlink.feature.levelselection.LevelSelectionViewModel
import com.example.colorlink.feature.levelselection.di.levelSelectionModule
import com.example.colorlink.feature.onboarding.OnboardingViewModel
import com.example.colorlink.feature.onboarding.di.onboardingModule
import com.example.colorlink.feature.settings.SettingsViewModel
import com.example.colorlink.feature.settings.di.settingsModule
import com.example.colorlink.feature.splash.SplashViewModel
import com.example.colorlink.feature.splash.di.splashModule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull

class AppModuleTest {

    private val fakeLevel = Level(id = "l1", packId = "warmup", number = 1, rows = 5, columns = 5, dots = emptyList())

    private val fakeLevelRepo = object : LevelRepository {
        override suspend fun getLevel(levelId: String): Level = fakeLevel
        override suspend fun getLevelsByPack(packId: String): List<Level> = listOf(fakeLevel)
        override suspend fun getPackIds(): List<String> = listOf("warmup")
        override suspend fun getPacks(): List<LevelPack> = listOf(LevelPack("warmup", "Warm-up"))
        override suspend fun getDailyLevel(epochDay: Long): Level = fakeLevel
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

    private val fakeNotificationUseCase = object : com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase {
        override fun invoke(enabled: Boolean) {}
    }

    @Test
    fun allFeatureViewModelsCanBeResolved() {
        val app = koinApplication {
            modules(
                domainModule,
                homeModule,
                gameplayModule,
                levelSelectionModule,
                settingsModule,
                onboardingModule,
                splashModule,
                module {
                    single<LevelRepository> { fakeLevelRepo }
                    single<ProgressRepository> { fakeProgressRepo }
                    single<UserStatsRepository> { fakeUserStatsRepo }
                    single<SettingsRepository> { fakeSettingsRepo }
                    single<com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase> { fakeNotificationUseCase }
                }
            )
        }

        val koin = app.koin

        assertNotNull(koin.get<HomeViewModel>())
        assertNotNull(koin.get<GameplayViewModel>())
        assertNotNull(koin.get<LevelSelectionViewModel>())
        assertNotNull(koin.get<SettingsViewModel>())
        assertNotNull(koin.get<OnboardingViewModel>())
        assertNotNull(koin.get<SplashViewModel>())

        app.close()
    }
}
