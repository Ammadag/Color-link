package com.example.colorlink.feature.gameplay

import com.example.colorlink.core.audio.AudioController
import com.example.colorlink.core.audio.NoOpAudioController
import com.example.colorlink.core.haptics.HapticsController
import com.example.colorlink.core.haptics.NoOpHapticsController
import com.example.colorlink.core.mvi.StateViewModel
import com.example.colorlink.domain.logic.GameplayValidator
import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.DotColor
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.MoveResult
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.SettingsRepository
import com.example.colorlink.domain.repository.UserStatsRepository
import com.example.colorlink.domain.usecase.ApplyCutsUseCase
import com.example.colorlink.domain.usecase.AwardDailyPuzzleUseCase
import com.example.colorlink.domain.usecase.AwardLevelCoinsUseCase
import com.example.colorlink.domain.usecase.AwardPackBonusUseCase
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

private data class HistorySnapshot(
    val paths: List<ColorPath>,
    val lastMovedColor: DotColor?
)

class GameplayViewModel(
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val startPathUseCase: StartPathUseCase,
    private val applyCutsUseCase: ApplyCutsUseCase,
    private val validateMoveUseCase: ValidateMoveUseCase,
    private val checkWinConditionUseCase: CheckWinConditionUseCase,
    private val calculateStarsUseCase: CalculateStarsUseCase,
    private val calculateParTimeUseCase: CalculateParTimeUseCase,
    private val calculateLevelScoreUseCase: CalculateLevelScoreUseCase,
    private val calculateLevelDifficultyUseCase: CalculateLevelDifficultyUseCase,
    private val updateLinkIqUseCase: UpdateLinkIqUseCase,
    private val awardLevelCoinsUseCase: AwardLevelCoinsUseCase,
    private val awardPackBonusUseCase: AwardPackBonusUseCase,
    private val awardDailyPuzzleUseCase: AwardDailyPuzzleUseCase,
    private val buyHintUseCase: BuyHintUseCase,
    private val interpolateCellsUseCase: InterpolateCellsUseCase,
    private val useHintUseCase: UseHintUseCase,
    private val getHintUseCase: GetHintUseCase,
    private val saveLevelProgressUseCase: SaveLevelProgressUseCase,
    private val getNextLevelUseCase: GetNextLevelUseCase,
    private val getUserStatsUseCase: GetUserStatsUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val settingsRepository: SettingsRepository,
    private val audioController: AudioController = NoOpAudioController(),
    private val hapticsController: HapticsController = NoOpHapticsController()
) : StateViewModel<GameplayState, GameplayIntent, GameplayEvent>(GameplayState()) {

    private val history = ArrayDeque<HistorySnapshot>()
    private var pathsAtStrokeStart: List<ColorPath> = emptyList()
    private var previousFilledMixerCount: Int = 0
    private var timerJob: Job? = null

    init {
        observeUserStats()
        observeSettings()
    }

    override fun handleIntent(intent: GameplayIntent) {
        when (intent) {
            is GameplayIntent.LoadLevel -> loadLevel(intent.levelId)
            is GameplayIntent.StartPath -> startPath(intent.position)
            is GameplayIntent.DragTo -> dragTo(intent.position)
            GameplayIntent.EndPath -> endPath()
            GameplayIntent.Undo -> undo()
            GameplayIntent.Restart -> restart()
            GameplayIntent.UseHint -> useHint()
            GameplayIntent.BuyHintClicked -> buyHint()
            GameplayIntent.DismissBuyHintDialog -> updateState { copy(showBuyHintDialog = false) }
            GameplayIntent.DismissCoachMark -> dismissCoachMark()
            GameplayIntent.PauseClicked -> pauseGame()
            GameplayIntent.ResumeClicked -> resumeGame()
            GameplayIntent.BackClicked -> emitEvent(GameplayEvent.NavigateBack)
            GameplayIntent.AppBackgrounded -> {
                if (state.value.level != null && !state.value.isCompleted) {
                    pauseGame()
                }
            }
            GameplayIntent.LevelCompleteNextLevelClicked -> navigateToNextLevel()
            GameplayIntent.LevelCompleteReplayClicked -> {
                state.value.level?.let { loadLevel(it.id) }
            }
            GameplayIntent.LevelCompleteLevelsClicked -> emitEvent(GameplayEvent.NavigateToLevelSelection)
            GameplayIntent.StarShown -> audioController.playStar()
        }
    }

    private fun observeUserStats() {
        launchSafely {
            getUserStatsUseCase().collectLatest { stats ->
                updateState {
                    copy(
                        hintCount = stats.hints,
                        linkIq = stats.linkIq.roundToInt()
                    )
                }
            }
        }
    }

    private fun observeSettings() {
        launchSafely {
            getSettingsUseCase().collectLatest { settings ->
                updateState { copy(colorBlindMode = settings.colorBlindMode) }
            }
        }
    }

    private fun dismissCoachMark() {
        updateState { copy(showMixLabCoachMark = false) }
        launchSafely {
            val settings = getSettingsUseCase().first()
            if (!settings.mixLabCoachSeen) {
                settingsRepository.updateSettings(settings.copy(mixLabCoachSeen = true))
            }
        }
    }

    private fun loadLevel(levelId: String) {
        launchSafely {
            updateState { copy(isLoading = true, isCompleted = false, errorMessage = null) }
            try {
                val level = levelRepository.getLevel(levelId)
                val packInfo = levelRepository.getPacks().find { it.id == level.packId }
                val titleStr = packInfo?.title ?: level.packId.replaceFirstChar { it.uppercase() }
                val progress = progressRepository.getLevelProgress(levelId)
                val nextId = getNextLevelUseCase(level)
                val parSecs = calculateParTimeUseCase(level)
                val settings = getSettingsUseCase().first()
                if (level.packId == "mixlab" && !settings.mixLabOpened) {
                    settingsRepository.updateSettings(settings.copy(mixLabOpened = true))
                }
                val showCoach = level.packId == "mixlab" && !settings.mixLabCoachSeen

                updateState {
                    copy(
                        isLoading = false,
                        level = level,
                        packTitle = titleStr,
                        nextLevelId = nextId,
                        paths = emptyList(),
                        activePath = null,
                        hintPath = null,
                        emptyCellsHint = emptySet(),
                        lastMovedColor = null,
                        moveCount = 0,
                        timeSeconds = 0,
                        parSeconds = parSecs,
                        hintsUsed = 0,
                        coinsAwarded = 0,
                        packBonusAwarded = 0,
                        showBuyHintDialog = false,
                        showMixLabCoachMark = showCoach,
                        liveScore = 100,
                        linkIqDelta = null,
                        bestMoves = progress?.bestMoves,
                        isCompleted = false,
                        isDaily = level.packId == "daily"
                    )
                }
                pathsAtStrokeStart = emptyList()
                history.clear()
                stopTimer()
                startTimer()
            } catch (e: Exception) {
                updateState { copy(isLoading = false, errorMessage = e.message) }
                emitEvent(GameplayEvent.ShowError(e.message ?: "Failed to load level"))
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = launchSafely {
            while (isActive) {
                delay(1000)
                if (!state.value.isPaused && !state.value.isCompleted) {
                    updateState { copy(timeSeconds = timeSeconds + 1) }
                    updateLiveScore()
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun pauseGame() {
        updateState { copy(isPaused = true) }
    }

    private fun resumeGame() {
        updateState { copy(isPaused = false) }
    }

    private fun updateLiveScore() {
        val level = state.value.level ?: return
        val pairs = level.dots.map { it.color }.distinct().size
        val wastedMoves = maxOf(0, state.value.moveCount - pairs)
        val score = calculateLevelScoreUseCase(
            wastedMoves = wastedMoves,
            hintsUsed = state.value.hintsUsed,
            seconds = state.value.timeSeconds,
            parSeconds = state.value.parSeconds
        )
        updateState { copy(liveScore = score) }
    }

    private fun startPath(position: BoardPosition) {
        val level = state.value.level ?: return
        if (state.value.isCompleted || state.value.isPaused) return

        val (newPaths, activePath) = startPathUseCase(level, state.value.paths, position)

        if (activePath != null) {
            audioController.playPathStart()
            hapticsController.vibrateLight()
            pathsAtStrokeStart = newPaths
            history.addLast(HistorySnapshot(state.value.paths, state.value.lastMovedColor))
            updateState {
                copy(
                    paths = newPaths,
                    activePath = activePath,
                    hintPath = if (hintPath?.color == activePath.color) null else hintPath,
                    emptyCellsHint = emptySet(),
                    invalidMoveMessage = null
                )
            }
        }
    }

    private fun dragTo(position: BoardPosition) {
        val level = state.value.level ?: return
        val activePath = state.value.activePath ?: return
        if (state.value.isCompleted || state.value.isPaused) return

        val lastCell = activePath.cells.last()
        val interpolatedCells = interpolateCellsUseCase(lastCell, position)

        var currentActivePath = activePath
        var updatedPaths = state.value.paths

        for (cell in interpolatedCells) {
            val result = validateMoveUseCase(level, updatedPaths, currentActivePath, cell)
            when (result) {
                is MoveResult.Valid -> {
                    currentActivePath = result.updatedPath
                    updatedPaths = applyCutsUseCase(level, pathsAtStrokeStart, currentActivePath)
                }

                is MoveResult.Completed -> {
                    updatedPaths = applyCutsUseCase(level, pathsAtStrokeStart, result.completedPath)
                    updatedPaths = updatedPaths + result.completedPath
                    val completedCount = updatedPaths.count { it.isCompleted }
                    audioController.playPathConnect(completedCount)
                    hapticsController.vibrateLight()
                    val currentFilledMixers = GameplayValidator.filledMixerCount(level, updatedPaths)
                    if (currentFilledMixers > previousFilledMixerCount) {
                        hapticsController.vibrateLight()
                        audioController.playMixer()
                    }
                    previousFilledMixerCount = currentFilledMixers
                    val color = result.completedPath.color
                    val isNewColor = color != state.value.lastMovedColor
                    updateState {
                        copy(
                            paths = updatedPaths,
                            activePath = null,
                            hintPath = if (hintPath?.color == result.completedPath.color) null else hintPath,
                            moveCount = if (isNewColor) moveCount + 1 else moveCount,
                            lastMovedColor = color
                        )
                    }
                    updateLiveScore()
                    checkWin(updatedPaths)
                    return
                }

                is MoveResult.Backtracked -> {
                    currentActivePath = result.updatedPath
                    updatedPaths = applyCutsUseCase(level, pathsAtStrokeStart, currentActivePath)
                }

                is MoveResult.Invalid -> break
            }
        }

        updateState { copy(activePath = currentActivePath, paths = updatedPaths) }
    }

    private fun endPath() {
        if (state.value.activePath != null) {
            val active = state.value.activePath!!
            val updatedPaths = state.value.paths + active
            val color = active.color
            val isNewColor = color != state.value.lastMovedColor
            updateState {
                copy(
                    paths = updatedPaths,
                    activePath = null,
                    hintPath = if (hintPath?.color == active.color) null else hintPath,
                    moveCount = if (isNewColor) moveCount + 1 else moveCount,
                    lastMovedColor = color
                )
            }
            updateLiveScore()
            checkWin(updatedPaths)
        }
    }

    private fun checkWin(paths: List<ColorPath>) {
        val level = state.value.level ?: return
        val isWon = checkWinConditionUseCase(level, paths)
        if (isWon) {
            stopTimer()
            audioController.playLevelWin()
            hapticsController.vibrateSuccess()
            val starResult = calculateStarsUseCase(level, state.value.moveCount, state.value.timeSeconds)
            val pairs = level.dots.map { it.color }.distinct().size
            val wastedMoves = maxOf(0, state.value.moveCount - pairs)
            val finalScore = calculateLevelScoreUseCase(
                wastedMoves = wastedMoves,
                hintsUsed = state.value.hintsUsed,
                seconds = state.value.timeSeconds,
                parSeconds = state.value.parSeconds
            )
            val difficulty = calculateLevelDifficultyUseCase(level)

            if (level.packId == "mixlab") {
                dismissCoachMark()
            }

            updateState {
                copy(
                    isCompleted = true,
                    stars = starResult.stars,
                    perfect = starResult.perfect,
                    fast = starResult.fast,
                    liveScore = finalScore,
                    emptyCellsHint = emptySet()
                )
            }

            launchSafely {
                val deltaDouble = updateLinkIqUseCase(
                    levelId = level.id,
                    score = finalScore,
                    difficulty = difficulty
                )
                val deltaInt = deltaDouble.roundToInt()
                val dailyCoins = awardDailyPuzzleUseCase(level.id)
                val levelCoins = awardLevelCoinsUseCase(level.id, starResult.stars)
                val coins = levelCoins + dailyCoins
                val newBest = saveLevelProgressUseCase(
                    levelId = level.id,
                    moves = state.value.moveCount,
                    stars = starResult.stars
                )
                val packBonus = awardPackBonusUseCase(level.packId)
                val updatedIq = getUserStatsUseCase().first().linkIq.roundToInt()

                updateState {
                    copy(
                        coinsAwarded = coins,
                        packBonusAwarded = packBonus,
                        linkIq = updatedIq,
                        linkIqDelta = deltaInt,
                        bestMoves = newBest
                    )
                }
                emitEvent(GameplayEvent.ShowLevelComplete)
                emitEvent(GameplayEvent.PlayWinAnimation)
            }
        } else if (GameplayValidator.allPairsConnected(level, paths)) {
            val empty = GameplayValidator.emptyCells(level, paths)
            updateState { copy(emptyCellsHint = empty) }
        } else {
            updateState { copy(emptyCellsHint = emptySet()) }
        }
    }

    private fun navigateToNextLevel() {
        val nextId = state.value.nextLevelId ?: return
        emitEvent(GameplayEvent.NavigateToGameplay(nextId))
    }

    private fun undo() {
        audioController.playUndo()
        hapticsController.vibrateLight()
        pathsAtStrokeStart = emptyList()
        if (history.isNotEmpty() && !state.value.isCompleted) {
            val snapshot = history.removeLast()
            val level = state.value.level
            if (level != null) {
                previousFilledMixerCount = GameplayValidator.filledMixerCount(level, snapshot.paths)
            }
            updateState {
                copy(
                    paths = snapshot.paths,
                    lastMovedColor = snapshot.lastMovedColor,
                    activePath = null,
                    emptyCellsHint = emptySet()
                )
            }
        }
    }

    private fun restart() {
        audioController.playButtonClick()
        hapticsController.vibrateLight()
        pathsAtStrokeStart = emptyList()
        previousFilledMixerCount = 0
        updateState {
            copy(
                paths = emptyList(),
                activePath = null,
                hintPath = null,
                emptyCellsHint = emptySet(),
                lastMovedColor = null,
                isCompleted = false
            )
        }
        history.clear()
        stopTimer()
        startTimer()
    }

    private fun useHint() {
        audioController.playButtonClick()
        hapticsController.vibrateLight()
        val level = state.value.level ?: return
        if (state.value.isCompleted) return

        if (state.value.hintCount == 0) {
            updateState { copy(showBuyHintDialog = true) }
            return
        }

        val suggestion = getHintUseCase(level, state.value.paths)
        if (suggestion == null) {
            emitEvent(GameplayEvent.ShowError("No hint available"))
            return
        }

        launchSafely {
            consumeAndShowHint(level, suggestion)
        }
    }

    private fun buyHint() {
        audioController.playButtonClick()
        hapticsController.vibrateLight()
        val level = state.value.level ?: return
        if (state.value.isCompleted) return

        val suggestion = getHintUseCase(level, state.value.paths)
        if (suggestion == null) {
            emitEvent(GameplayEvent.ShowError("No hint available"))
            return
        }

        launchSafely {
            val success = buyHintUseCase()
            if (success) {
                updateState { copy(showBuyHintDialog = false) }
                consumeAndShowHint(level, suggestion)
            }
        }
    }

    private suspend fun consumeAndShowHint(level: Level, suggestion: ColorPath) {
        val success = useHintUseCase()
        if (success) {
            updateState {
                copy(
                    hintPath = suggestion,
                    hintsUsed = hintsUsed + 1
                )
            }
            updateLiveScore()
        }
    }
}
