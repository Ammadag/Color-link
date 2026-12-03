package com.example.colorlink.feature.onboarding

import app.cash.turbine.test
import com.example.colorlink.domain.model.Settings
import com.example.colorlink.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeSettingsRepository : SettingsRepository {
    val settingsFlow = MutableStateFlow(Settings())

    override fun getSettings(): Flow<Settings> = settingsFlow

    override suspend fun updateSettings(settings: Settings) {
        settingsFlow.value = settings
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val settingsRepository = FakeSettingsRepository()
    private lateinit var viewModel: OnboardingViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = OnboardingViewModel(settingsRepository)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pageChangedUpdatesCurrentPage() = runTest {
        viewModel.handleIntent(OnboardingIntent.PageChanged(1))
        assertEquals(1, viewModel.state.value.currentPage)
    }

    @Test
    fun nextClickedAdvancesPage() = runTest {
        viewModel.handleIntent(OnboardingIntent.NextClicked)
        assertEquals(1, viewModel.state.value.currentPage)
    }

    @Test
    fun skipClickedCompletesOnboardingAndEmitsNavigateToHome() = runTest {
        viewModel.events.test {
            viewModel.handleIntent(OnboardingIntent.SkipClicked)

            assertTrue(settingsRepository.settingsFlow.value.isOnboardingCompleted)
            assertEquals(OnboardingEvent.NavigateToHome, awaitItem())
        }
    }

    @Test
    fun toggleColorBlindModeUpdatesSetting() = runTest {
        viewModel.handleIntent(OnboardingIntent.ToggleColorBlindMode(true))

        assertTrue(viewModel.state.value.colorBlindMode)
        assertTrue(settingsRepository.settingsFlow.value.colorBlindMode)
    }
}
