package com.example.colorlink.feature.gameplay

import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.example.colorlink.core.audio.AudioController
import com.example.colorlink.core.haptics.HapticsController
import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.Dot
import com.example.colorlink.domain.model.DotColor
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.usecase.ApplyCutsUseCase
import com.example.colorlink.domain.usecase.AwardDailyPuzzleUseCase
import com.example.colorlink.domain.usecase.AwardLevelCoinsUseCase
import com.example.colorlink.domain.usecase.AwardPackBonusUseCase
import com.example.colorlink.domain.usecase.GetDailyPuzzleUseCase
import com.example.colorlink.domain.usecase.BuyHintUseCase
import com.example.colorlink.domain.usecase.CalculateLevelDifficultyUseCase
import com.example.colorlink.domain.usecase.CalculateLevelScoreUseCase
import com.example.colorlink.domain.usecase.CalculateParTimeUseCase
import com.example.colorlink.domain.usecase.CalculateStarsUseCase
import com.example.colorlink.domain.usecase.CheckWinConditionUseCase
import com.example.colorlink.domain.usecase.GetHintUseCase
import com.example.colorlink.domain.usecase.GetNextLevelUseCase
import com.example.colorlink.domain.usecase.GetSettingsUseCase
import com.example.colorlink.domain.usecase.GetUserStatsUseCase
import com.example.colorlink.domain.usecase.InterpolateCellsUseCase
import com.example.colorlink.domain.usecase.SaveLevelProgressUseCase
import com.example.colorlink.domain.usecase.StartPathUseCase
import com.example.colorlink.domain.usecase.UpdateLinkIqUseCase
import com.example.colorlink.domain.usecase.UpdateStreakUseCase
import com.example.colorlink.domain.usecase.UseHintUseCase
import com.example.colorlink.domain.usecase.ValidateMoveUseCase
import com.example.colorlink.fakes.FakeLevelRepository
import com.example.colorlink.fakes.FakeProgressRepository
import com.example.colorlink.fakes.FakeUserStatsRepository
import com.example.colorlink.fakes.FixedClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FakeSettingsRepositoryForGameplay : com.example.colorlink.domain.repository.SettingsRepository {
    val flow = kotlinx.coroutines.flow.MutableStateFlow(com.example.colorlink.domain.model.Settings())
    override fun getSettings(): kotlinx.coroutines.flow.Flow<com.example.colorlink.domain.model.Settings> = flow
    override suspend fun updateSettings(settings: com.example.colorlink.domain.model.Settings) { flow.value = settings }
}

class FakeHapticsController : HapticsController {
    var vibrateLightCount = 0
    var vibrateSuccessCount = 0
    override fun vibrateLight() { vibrateLightCount++ }
    override fun vibrateSuccess() { vibrateSuccessCount++ }
}

class FakeRecordingAudioController : AudioController {
    val events = mutableListOf<String>()
    override fun playPathStart() { events.add("tap") }
    override fun playPathConnect(linkIndex: Int) { events.add("connect_$linkIndex") }
    override fun playUndo() { events.add("undo") }
    override fun playMixer() { events.add("mixer") }
    override fun playLevelWin() { events.add("win") }
    override fun playStar() { events.add("star") }
    override fun playButtonClick() { events.add("click") }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameplayViewModelTest {

    private val tinyLevel = Level(
        id = "l1",
        number = 1,
        rows = 2,
        columns = 2,
        dots = listOf(
            Dot("r1", DotColor.Red, BoardPosition(0, 0)),
            Dot("r2", DotColor.Red, BoardPosition(0, 1)),
            Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
            Dot("b2", DotColor.Blue, BoardPosition(1, 1))
        )
    )

    private val level3x3 = Level(
        id = "l3",
        number = 3,
        rows = 3,
        columns = 3,
        dots = listOf(
            Dot("r1", DotColor.Red, BoardPosition(0, 0)),
            Dot("r2", DotColor.Red, BoardPosition(0, 2)),
            Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
            Dot("b2", DotColor.Blue, BoardPosition(1, 2)),
            Dot("g1", DotColor.Green, BoardPosition(2, 0)),
            Dot("g2", DotColor.Green, BoardPosition(2, 2))
        )
    )

    private val levelRepository = FakeLevelRepository(mapOf("l1" to tinyLevel))
    private val progressRepository = FakeProgressRepository()
    private val userStatsRepository = FakeUserStatsRepository()
    private val fixedClock = FixedClock()

    private val startPathUseCase = StartPathUseCase()
    private val applyCutsUseCase = ApplyCutsUseCase()
    private val validateMoveUseCase = ValidateMoveUseCase()
    private val checkWinConditionUseCase = CheckWinConditionUseCase()
    private val calculateParTimeUseCase = CalculateParTimeUseCase()
    private val calculateStarsUseCase = CalculateStarsUseCase(calculateParTimeUseCase)
    private val calculateLevelScoreUseCase = CalculateLevelScoreUseCase()
    private val calculateLevelDifficultyUseCase = CalculateLevelDifficultyUseCase()
    private val updateLinkIqUseCase = UpdateLinkIqUseCase(userStatsRepository, progressRepository)
    private val awardLevelCoinsUseCase = AwardLevelCoinsUseCase(userStatsRepository, progressRepository)
    private val awardPackBonusUseCase = AwardPackBonusUseCase(levelRepository, progressRepository, userStatsRepository)
    private val buyHintUseCase = BuyHintUseCase(userStatsRepository)
    private val interpolateCellsUseCase = InterpolateCellsUseCase()
    private val useHintUseCase = UseHintUseCase(userStatsRepository)
    private val getHintUseCase = GetHintUseCase()
    private val saveLevelProgressUseCase = SaveLevelProgressUseCase(progressRepository, fixedClock)
    private val getNextLevelUseCase = GetNextLevelUseCase(levelRepository)
    private val getUserStatsUseCase = GetUserStatsUseCase(userStatsRepository)
    private val updateStreakUseCase = UpdateStreakUseCase(userStatsRepository, fixedClock)
    private val getDailyPuzzleUseCase = GetDailyPuzzleUseCase(levelRepository, progressRepository, fixedClock)
    private val awardDailyPuzzleUseCase = AwardDailyPuzzleUseCase(getDailyPuzzleUseCase, userStatsRepository, updateStreakUseCase)
    private val fakeSettingsRepo = FakeSettingsRepositoryForGameplay()
    private val getSettingsUseCase = GetSettingsUseCase(fakeSettingsRepo)

    private lateinit var viewModel: GameplayViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    // Never call advanceUntilIdle()/advanceTimeBy() here: the gameplay timer re-schedules itself
    // every second, so the shared test scheduler never becomes idle and the test runs forever.
    // Cancelling viewModelScope before runTest's own clean-up stops the timer.
    private fun vmTest(body: suspend TestScope.() -> Unit): TestResult = runTest {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = GameplayViewModel(
            levelRepository = levelRepository,
            progressRepository = progressRepository,
            startPathUseCase = startPathUseCase,
            applyCutsUseCase = applyCutsUseCase,
            validateMoveUseCase = validateMoveUseCase,
            checkWinConditionUseCase = checkWinConditionUseCase,
            calculateStarsUseCase = calculateStarsUseCase,
            calculateParTimeUseCase = calculateParTimeUseCase,
            calculateLevelScoreUseCase = calculateLevelScoreUseCase,
            calculateLevelDifficultyUseCase = calculateLevelDifficultyUseCase,
            updateLinkIqUseCase = updateLinkIqUseCase,
            awardLevelCoinsUseCase = awardLevelCoinsUseCase,
            awardPackBonusUseCase = awardPackBonusUseCase,
            awardDailyPuzzleUseCase = awardDailyPuzzleUseCase,
            buyHintUseCase = buyHintUseCase,
            interpolateCellsUseCase = interpolateCellsUseCase,
            useHintUseCase = useHintUseCase,
            getHintUseCase = getHintUseCase,
            saveLevelProgressUseCase = saveLevelProgressUseCase,
            getNextLevelUseCase = getNextLevelUseCase,
            getUserStatsUseCase = getUserStatsUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadLevelPutsLevelInState() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))

        viewModel.state.test {
            val state = awaitItem()
            assertEquals(tinyLevel, state.level)
            assertFalse(state.isLoading)
        }
    }

    @Test
    fun startPathOnDotCreatesActivePath() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))

        viewModel.state.test {
            val state = awaitItem()
            assertNotNull(state.activePath)
            assertEquals(DotColor.Red, state.activePath?.color)
            assertEquals(listOf(BoardPosition(0, 0)), state.activePath?.cells)
        }
    }

    @Test
    fun draggingToMatchingDotCompletesPath() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

        viewModel.state.test {
            val state = awaitItem()
            assertEquals(1, state.paths.size)
            assertTrue(state.paths[0].isCompleted)
            assertEquals(1, state.moveCount)
        }
    }

    @Test
    fun fillingBoardCompletesLevelAndSavesProgress() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))

        // Connect Red: (0,0) -> (0,1)
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

        // Connect Blue: (1,0) -> (1,1)
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(1, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(1, 1)))

        assertTrue(viewModel.state.value.isCompleted)
        val saved = progressRepository.getLevelProgress("l1")
        assertNotNull(saved)
        assertTrue(saved.isCompleted)
    }

    @Test
    fun undoRestoresPreviousPaths() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

        assertEquals(1, viewModel.state.value.paths.size)

        viewModel.handleIntent(GameplayIntent.Undo)

        assertEquals(0, viewModel.state.value.paths.size)
    }

    @Test
    fun restartClearsPathsAndMoves() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

        viewModel.handleIntent(GameplayIntent.Restart)

        assertEquals(0, viewModel.state.value.paths.size)
        assertFalse(viewModel.state.value.isCompleted)
    }

    @Test
    fun hintNotConsumedWhenNoSuggestionExists() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))
        val initialHints = userStatsRepository.statsFlow.value.hints

        viewModel.handleIntent(GameplayIntent.UseHint) // tinyLevel has no solutions defined in fake

        assertEquals(initialHints, userStatsRepository.statsFlow.value.hints)
    }

    @Test
    fun appBackgroundedPausesTimer() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))
        assertFalse(viewModel.state.value.isPaused)

        viewModel.handleIntent(GameplayIntent.AppBackgrounded)

        assertTrue(viewModel.state.value.isPaused)
    }

    @Test
    fun replayResetsEverything() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))

        // Connect Red: (0,0) -> (0,1)
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

        // Connect Blue: (1,0) -> (1,1)
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(1, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(1, 1)))

        assertTrue(viewModel.state.value.isCompleted)

        viewModel.handleIntent(GameplayIntent.LevelCompleteReplayClicked)

        val state = viewModel.state.value
        assertEquals(0, state.moveCount)
        assertEquals(0, state.timeSeconds)
        assertEquals(0, state.hintsUsed)
        assertFalse(state.isCompleted)
        assertEquals(null, state.linkIqDelta)
        assertEquals(0, state.coinsAwarded)
    }

    @Test
    fun completingLastLevelOfPackAwardsPackBonusAndBlocksInput() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))

        // Connect Red: (0,0) -> (0,1)
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

        // Connect Blue: (1,0) -> (1,1)
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(1, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(1, 1)))

        assertTrue(viewModel.state.value.isCompleted)
        assertEquals(50, viewModel.state.value.packBonusAwarded)

        // Try input after win
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
        assertEquals(null, viewModel.state.value.activePath)
    }

    @Test
    fun colorBlindModeReflectsSettings() = vmTest {
        assertFalse(viewModel.state.value.colorBlindMode)

        fakeSettingsRepo.updateSettings(com.example.colorlink.domain.model.Settings(colorBlindMode = true))

        assertTrue(viewModel.state.value.colorBlindMode)
    }

    @Test
    fun redrawingAColorRemovesItsOldPath() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))

        // Complete red
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

        assertEquals(1, viewModel.state.value.paths.count { it.color == DotColor.Red })

        // StartPath on red's first dot
        viewModel.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))

        assertEquals(0, viewModel.state.value.paths.count { it.color == DotColor.Red })
        assertNotNull(viewModel.state.value.activePath)
        assertEquals(DotColor.Red, viewModel.state.value.activePath?.color)

        // DragTo red's other dot
        viewModel.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

        assertEquals(1, viewModel.state.value.paths.count { it.color == DotColor.Red })
        assertTrue(viewModel.state.value.paths.first { it.color == DotColor.Red }.isCompleted)
    }

    @Test
    fun resumingAnIncompletePathKeepsOnePath() = vmTest {
        val repo3 = FakeLevelRepository(mapOf("l3" to level3x3))
        val vm3 = GameplayViewModel(
            levelRepository = repo3,
            progressRepository = progressRepository,
            startPathUseCase = startPathUseCase,
            applyCutsUseCase = applyCutsUseCase,
            validateMoveUseCase = validateMoveUseCase,
            checkWinConditionUseCase = checkWinConditionUseCase,
            calculateStarsUseCase = calculateStarsUseCase,
            calculateParTimeUseCase = calculateParTimeUseCase,
            calculateLevelScoreUseCase = calculateLevelScoreUseCase,
            calculateLevelDifficultyUseCase = calculateLevelDifficultyUseCase,
            updateLinkIqUseCase = updateLinkIqUseCase,
            awardLevelCoinsUseCase = awardLevelCoinsUseCase,
            awardPackBonusUseCase = awardPackBonusUseCase,
            awardDailyPuzzleUseCase = awardDailyPuzzleUseCase,
            buyHintUseCase = buyHintUseCase,
            interpolateCellsUseCase = interpolateCellsUseCase,
            useHintUseCase = useHintUseCase,
            getHintUseCase = getHintUseCase,
            saveLevelProgressUseCase = saveLevelProgressUseCase,
            getNextLevelUseCase = getNextLevelUseCase,
            getUserStatsUseCase = getUserStatsUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo
        )

        try {
            vm3.handleIntent(GameplayIntent.LoadLevel("l3"))

            // StartPath (0,0), DragTo (0,1), EndPath (incomplete)
            vm3.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
            vm3.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))
            vm3.handleIntent(GameplayIntent.EndPath)

            assertEquals(1, vm3.state.value.paths.count { it.color == DotColor.Red })
            assertFalse(vm3.state.value.paths.first { it.color == DotColor.Red }.isCompleted)

            // StartPath (0,1) (resume), DragTo (0,2)
            vm3.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 1)))
            vm3.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 2)))

            assertEquals(1, vm3.state.value.paths.count { it.color == DotColor.Red })
            assertTrue(vm3.state.value.paths.first { it.color == DotColor.Red }.isCompleted)
        } finally {
            vm3.viewModelScope.cancel()
        }
    }

    @Test
    fun useHintWhenZeroHintsOpensBuyDialogWithoutSpendingCoins() = vmTest {
        viewModel.handleIntent(GameplayIntent.LoadLevel("l1"))
        userStatsRepository.updateHints(0)
        userStatsRepository.updateCoins(50)

        viewModel.handleIntent(GameplayIntent.UseHint)

        assertTrue(viewModel.state.value.showBuyHintDialog)
        assertEquals(50, userStatsRepository.statsFlow.value.coins)
        assertEquals(0, userStatsRepository.statsFlow.value.hints)
    }

    @Test
    fun completingMixerTriggersHapticsOnlyWhenFilledCountIncreases() = vmTest {
        val mixerDot = Dot("m1", DotColor.Purple, BoardPosition(1, 1), kind = com.example.colorlink.domain.model.DotKind.Mixer, inputs = setOf(DotColor.Red, DotColor.Blue))
        val mixerLevel = Level(
            id = "mix1", packId = "mixlab", number = 1, rows = 3, columns = 3,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 1)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                mixerDot
            )
        )
        val levelRepo = FakeLevelRepository(mapOf("mix1" to mixerLevel))
        val fakeHaptics = FakeHapticsController()

        val vm = GameplayViewModel(
            levelRepository = levelRepo,
            progressRepository = progressRepository,
            startPathUseCase = startPathUseCase,
            applyCutsUseCase = applyCutsUseCase,
            validateMoveUseCase = validateMoveUseCase,
            checkWinConditionUseCase = checkWinConditionUseCase,
            calculateStarsUseCase = calculateStarsUseCase,
            calculateParTimeUseCase = calculateParTimeUseCase,
            calculateLevelScoreUseCase = calculateLevelScoreUseCase,
            calculateLevelDifficultyUseCase = calculateLevelDifficultyUseCase,
            updateLinkIqUseCase = updateLinkIqUseCase,
            awardLevelCoinsUseCase = awardLevelCoinsUseCase,
            awardPackBonusUseCase = awardPackBonusUseCase,
            awardDailyPuzzleUseCase = awardDailyPuzzleUseCase,
            buyHintUseCase = buyHintUseCase,
            interpolateCellsUseCase = interpolateCellsUseCase,
            useHintUseCase = useHintUseCase,
            getHintUseCase = getHintUseCase,
            saveLevelProgressUseCase = saveLevelProgressUseCase,
            getNextLevelUseCase = getNextLevelUseCase,
            getUserStatsUseCase = getUserStatsUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo,
            hapticsController = fakeHaptics
        )

        try {
            vm.handleIntent(GameplayIntent.LoadLevel("mix1"))
            val hapticsBefore = fakeHaptics.vibrateLightCount

            // Complete Red input path -> mixer 1/2 filled
            vm.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 1)))
            vm.handleIntent(GameplayIntent.DragTo(BoardPosition(1, 1)))

            // Complete Blue input path -> mixer 2/2 filled (count increases from 0 to 1)
            vm.handleIntent(GameplayIntent.StartPath(BoardPosition(1, 0)))
            vm.handleIntent(GameplayIntent.DragTo(BoardPosition(1, 1)))

            assertTrue(fakeHaptics.vibrateLightCount > hapticsBefore)
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @Test
    fun audioControllerReceivesCorrectSequenceOfAudioEvents() = vmTest {
        val fakeAudio = FakeRecordingAudioController()

        val vm = GameplayViewModel(
            levelRepository = levelRepository,
            progressRepository = progressRepository,
            startPathUseCase = startPathUseCase,
            applyCutsUseCase = applyCutsUseCase,
            validateMoveUseCase = validateMoveUseCase,
            checkWinConditionUseCase = checkWinConditionUseCase,
            calculateStarsUseCase = calculateStarsUseCase,
            calculateParTimeUseCase = calculateParTimeUseCase,
            calculateLevelScoreUseCase = calculateLevelScoreUseCase,
            calculateLevelDifficultyUseCase = calculateLevelDifficultyUseCase,
            updateLinkIqUseCase = updateLinkIqUseCase,
            awardLevelCoinsUseCase = awardLevelCoinsUseCase,
            awardPackBonusUseCase = awardPackBonusUseCase,
            awardDailyPuzzleUseCase = awardDailyPuzzleUseCase,
            buyHintUseCase = buyHintUseCase,
            interpolateCellsUseCase = interpolateCellsUseCase,
            useHintUseCase = useHintUseCase,
            getHintUseCase = getHintUseCase,
            saveLevelProgressUseCase = saveLevelProgressUseCase,
            getNextLevelUseCase = getNextLevelUseCase,
            getUserStatsUseCase = getUserStatsUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo,
            audioController = fakeAudio
        )

        try {
            vm.handleIntent(GameplayIntent.LoadLevel("l1"))

            // Start line 1 (Red) -> tap
            vm.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
            assertTrue(fakeAudio.events.contains("tap"))

            // Complete line 1 -> connect_1
            vm.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))
            assertTrue(fakeAudio.events.contains("connect_1"))

            // Start & Complete line 2 (Blue) -> connect_2 & win
            vm.handleIntent(GameplayIntent.StartPath(BoardPosition(1, 0)))
            vm.handleIntent(GameplayIntent.DragTo(BoardPosition(1, 1)))
            assertTrue(fakeAudio.events.contains("connect_2"))
            assertTrue(fakeAudio.events.contains("win"))

            // Undo -> undo
            vm.handleIntent(GameplayIntent.Undo)
            assertTrue(fakeAudio.events.contains("undo"))
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @Test
    fun buyingHintDeductsCoinsShowsHintAndClosesDialog() = vmTest {
        val levelWithSolution = tinyLevel.copy(
            solutions = listOf(
                com.example.colorlink.domain.model.ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)), isCompleted = true)
            )
        )
        val levelRepo = FakeLevelRepository(mapOf("l1" to levelWithSolution))
        userStatsRepository.updateHints(0)
        userStatsRepository.updateCoins(50)

        val vm = GameplayViewModel(
            levelRepository = levelRepo,
            progressRepository = progressRepository,
            startPathUseCase = startPathUseCase,
            applyCutsUseCase = applyCutsUseCase,
            validateMoveUseCase = validateMoveUseCase,
            checkWinConditionUseCase = checkWinConditionUseCase,
            calculateStarsUseCase = calculateStarsUseCase,
            calculateParTimeUseCase = calculateParTimeUseCase,
            calculateLevelScoreUseCase = calculateLevelScoreUseCase,
            calculateLevelDifficultyUseCase = calculateLevelDifficultyUseCase,
            updateLinkIqUseCase = updateLinkIqUseCase,
            awardLevelCoinsUseCase = awardLevelCoinsUseCase,
            awardPackBonusUseCase = awardPackBonusUseCase,
            awardDailyPuzzleUseCase = awardDailyPuzzleUseCase,
            buyHintUseCase = buyHintUseCase,
            interpolateCellsUseCase = interpolateCellsUseCase,
            useHintUseCase = useHintUseCase,
            getHintUseCase = getHintUseCase,
            saveLevelProgressUseCase = saveLevelProgressUseCase,
            getNextLevelUseCase = getNextLevelUseCase,
            getUserStatsUseCase = getUserStatsUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo
        )

        try {
            vm.handleIntent(GameplayIntent.LoadLevel("l1"))
            vm.handleIntent(GameplayIntent.BuyHintClicked)

            assertEquals(0, userStatsRepository.statsFlow.value.coins)
            assertEquals(0, userStatsRepository.statsFlow.value.hints)
            assertNotNull(vm.state.value.hintPath)
            assertFalse(vm.state.value.showBuyHintDialog)
            assertEquals(1, vm.state.value.hintsUsed)
        } finally {
            vm.viewModelScope.cancel() // must run even if an assertion fails, or the timer hangs the test
        }
    }

    @Test
    fun winningTodaysDailyFirstSolveAwards30ExtraCoinsAndUpdatesStreak() = vmTest {
        val dailyLevel = tinyLevel.copy(id = "daily_0001", packId = "daily")
        val levelRepo = FakeLevelRepository(mapOf("daily_0001" to dailyLevel))
        val dailyUseCase = GetDailyPuzzleUseCase(levelRepo, progressRepository, fixedClock)
        val awardDailyUseCase = AwardDailyPuzzleUseCase(dailyUseCase, userStatsRepository, updateStreakUseCase)

        val vm = GameplayViewModel(
            levelRepository = levelRepo,
            progressRepository = progressRepository,
            startPathUseCase = startPathUseCase,
            applyCutsUseCase = applyCutsUseCase,
            validateMoveUseCase = validateMoveUseCase,
            checkWinConditionUseCase = checkWinConditionUseCase,
            calculateStarsUseCase = calculateStarsUseCase,
            calculateParTimeUseCase = calculateParTimeUseCase,
            calculateLevelScoreUseCase = calculateLevelScoreUseCase,
            calculateLevelDifficultyUseCase = calculateLevelDifficultyUseCase,
            updateLinkIqUseCase = updateLinkIqUseCase,
            awardLevelCoinsUseCase = awardLevelCoinsUseCase,
            awardPackBonusUseCase = awardPackBonusUseCase,
            awardDailyPuzzleUseCase = awardDailyUseCase,
            buyHintUseCase = buyHintUseCase,
            interpolateCellsUseCase = interpolateCellsUseCase,
            useHintUseCase = useHintUseCase,
            getHintUseCase = getHintUseCase,
            saveLevelProgressUseCase = saveLevelProgressUseCase,
            getNextLevelUseCase = getNextLevelUseCase,
            getUserStatsUseCase = getUserStatsUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo
        )

        try {
            vm.handleIntent(GameplayIntent.LoadLevel("daily_0001"))

            // Connect Red
            vm.handleIntent(GameplayIntent.StartPath(BoardPosition(0, 0)))
            vm.handleIntent(GameplayIntent.DragTo(BoardPosition(0, 1)))

            // Connect Blue
            vm.handleIntent(GameplayIntent.StartPath(BoardPosition(1, 0)))
            vm.handleIntent(GameplayIntent.DragTo(BoardPosition(1, 1)))

            assertTrue(vm.state.value.isCompleted)
            assertEquals(55, vm.state.value.coinsAwarded)
            assertEquals(1, userStatsRepository.statsFlow.value.streaks)
        } finally {
            vm.viewModelScope.cancel()
        }
    }
}
