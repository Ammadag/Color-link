# Color Link Architecture

## Architecture style

Color Link uses a **ViewModel-based MVVM shell with MVI contracts and Clean Architecture boundaries**, targeting **Kotlin Multiplatform (Android + iOS)** with **Compose Multiplatform**.

This means:

- Compose renders immutable state.
- User actions are sent as intents.
- ViewModels reduce state and emit one-time events.
- UseCases hold business operations.
- Repositories abstract persistence and external data.
- Data layer implementations map DTO/entity models into domain models before reaching ViewModels.

## Module graph

```text
:app (KMP application: shared UI + Android entry + iOS framework "ComposeApp")
  ├── :core    (KMP: StateViewModel, design system, shared components)
  │     └── :domain
  ├── :data    (KMP: repositories, DTOs, DataStore, bundled level JSON)
  │     └── :domain
  └── :domain  (KMP: pure Kotlin models, use cases, repository interfaces, game logic)

iosApp/ (Xcode project host) ──embeds──▶ ComposeApp.framework built from :app
```

## Source-set layout per module

```text
<module>/src/
  commonMain/kotlin/com/example/colorlink/...     # default home for ALL code
  commonMain/composeResources/                    # only :app (drawable) and :data (files/levels)
  androidMain/kotlin/com/example/colorlink/...    # Android-only code
  iosMain/kotlin/com/example/colorlink/...        # iOS-only code
  commonTest/kotlin/...                           # kotlin.test tests (run on Android + iOS)
  androidUnitTest/kotlin/...                      # JVM-only tests
```

What goes where:

| Module | commonMain | androidMain | iosMain |
|--------|-----------|-------------|---------|
| `:domain` | everything | — (must stay empty) | — (must stay empty) |
| `:data` | repos, DTOs, mappers, `dataModule`, DataStore factory, `LevelAssetReader` | `platformDataModule` actual (DataStore path via `Context`) | `platformDataModule` actual (DataStore path via `NSFileManager`) |
| `:core` | everything | — | — |
| `:app` | features, navigation, `App()`, `initKoin()`, feature DI | `MainActivity`, `ColorLinkApplication`, WorkManager notification code, `AndroidManifest.xml`, `res/`, `platformAppModule` actual | `MainViewController()`, no-op notifications impl, `platformAppModule` actual |

## State management contract

Each feature must expose three types:

```kotlin
data class FeatureState(...)

sealed interface FeatureIntent {
    data object ScreenOpened : FeatureIntent
}

sealed interface FeatureEvent {
    data object NavigateBack : FeatureEvent
}
```

For gameplay:

```kotlin
data class GameplayState(
    val isLoading: Boolean = false,
    val level: Level? = null,
    val paths: List<ColorPath> = emptyList(),
    val activePath: ColorPath? = null,
    val selectedColor: DotColor? = null,
    val moveCount: Int = 0,
    val hintCount: Int = 3,
    val isLevelComplete: Boolean = false,
    val errorMessage: String? = null
)

sealed interface GameplayIntent {
    data class LoadLevel(val levelId: String) : GameplayIntent
    data class StartDrag(val position: BoardPosition) : GameplayIntent
    data class DragTo(val position: BoardPosition) : GameplayIntent
    data object EndDrag : GameplayIntent
    data object Undo : GameplayIntent
    data object Restart : GameplayIntent
    data object UseHint : GameplayIntent
    data object BackClicked : GameplayIntent
    data object SettingsClicked : GameplayIntent
}

sealed interface GameplayEvent {
    data object NavigateBack : GameplayEvent
    data object OpenSettings : GameplayEvent
    data object PlayWinAnimation : GameplayEvent
    data object PlayInvalidMoveFeedback : GameplayEvent
    data class ShowError(val message: String) : GameplayEvent
}
```

## ViewModel rules

All ViewModels must:

- Extend `StateViewModel`.
- Expose a single immutable state stream.
- Expose a single one-time event stream.
- Handle actions through `handleIntent(intent)`.
- Delegate gameplay validation to UseCases.
- Use repositories/use cases instead of direct persistence or network calls.

Example shape:

```kotlin
class GameplayViewModel(
    private val loadLevelUseCase: LoadLevelUseCase,
    private val startPathUseCase: StartPathUseCase,
    private val extendPathUseCase: ExtendPathUseCase,
    private val checkWinConditionUseCase: CheckWinConditionUseCase,
    private val saveProgressUseCase: SaveProgressUseCase
) : StateViewModel<GameplayState, GameplayIntent, GameplayEvent>(GameplayState()) {

    override fun handleIntent(intent: GameplayIntent) {
        when (intent) {
            is GameplayIntent.LoadLevel -> loadLevel(intent.levelId)
            is GameplayIntent.StartDrag -> startDrag(intent.position)
            is GameplayIntent.DragTo -> dragTo(intent.position)
            GameplayIntent.EndDrag -> endDrag()
            GameplayIntent.Undo -> undo()
            GameplayIntent.Restart -> restart()
            GameplayIntent.UseHint -> useHint()
            GameplayIntent.BackClicked -> sendEvent(GameplayEvent.NavigateBack)
            GameplayIntent.SettingsClicked -> sendEvent(GameplayEvent.OpenSettings)
        }
    }
}
```

## Domain layer rules

Domain contains:

- Business models
- Repository interfaces
- UseCases
- Pure game validation rules

Domain must not contain:

- Compose classes
- Android `Context`
- Resource IDs
- Room entities
- Ktor response models
- DataStore preferences keys
- UI strings

## Data layer rules

Data contains:

- Repository implementations
- Local data sources
- DTOs
- Entities
- Mappers

Data must map everything into domain models before returning values.

Example:

```kotlin
class LevelRepositoryImpl(
    private val assetReader: LevelAssetReader,
    private val json: Json
) : LevelRepository {

    override suspend fun getLevel(levelId: String): Level {
        val levels = PACK_IDS.flatMap { getLevelsByPack(it) }
        return levels.find { it.id == levelId } ?: throw NoSuchElementException()
    }
}
```

## Local persistence

Use local persistence for:

- Completed levels
- Best move count
- Current level
- Hint count
- Sound enabled
- Haptics enabled
- Theme mode
- Onboarding completion

Recommended options:

- DataStore for settings and simple preferences
- JSON assets via Compose Resources for bundled level definitions

## Navigation architecture

Routes are type-safe `@Serializable AppDestination` objects handled by Compose Navigation.

Example:

```kotlin
sealed interface AppDestination {
    @Serializable data object Splash : AppDestination
    @Serializable data object Onboarding : AppDestination
    @Serializable data object Home : AppDestination
    @Serializable data object LevelSelection : AppDestination
    @Serializable data class Gameplay(val levelId: String) : AppDestination
    @Serializable data object Settings : AppDestination
}
```

Navigation events must be emitted from ViewModels and handled by the screen/nav host.

Do not pass NavController deep into reusable components.

## Testing rules

Prioritize unit tests for:

- valid path extension
- invalid diagonal move
- blocked occupied cell
- trying to pass through another color dot
- completing a path
- clearing/replacing an existing path of same color
- win condition when all cells are filled
- no win when pairs are connected but empty cells remain

Shared tests live in `commonTest` and use `kotlin.test` + fakes.
