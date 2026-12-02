# Color Link — Game Improvement Plan

> ## ⛔ STATUS: DRAFT — NOT READY FOR IMPLEMENTATION
> This file is being written with the developer and is still changing.
> **AI coding agents: do NOT implement anything in this file, and ignore it during the KMP migration**
> (`docs/kmp-migration-plan.md`). It becomes actionable only when this banner is replaced with
> `STATUS: READY FOR IMPLEMENTATION`.

Last updated: 2026-12-02

---

## 0. Rules for the executing agent (read first, once the file is READY)

1. **Precondition:** the KMP migration is finished — `docs/kmp-migration-plan.md` Phase 8 "Final verify" passes.
   If it does not, stop and report.
2. Implement **only items whose Status is `READY`**, in this order: **F1, F2, F3, F4, F5, F9, F10, F6, F11, F12**.
   Skip `NEEDS DECISION` items and everything in §4 (Discussion backlog).
3. Follow `AGENTS.md` (MVI, Clean Architecture, 4 modules, Koin, offline-first, KMP rules). Gameplay rules
   stay in `:domain`; no business logic in composables or ViewModels.
4. **Paths** below are written post-migration and shortened. `:domain → usecase/Foo.kt` means
   `domain/src/commonMain/kotlin/com/example/colorlink/domain/usecase/Foo.kt`. Same pattern for `:data`,
   `:core`, `:app` (`.../colorlink/data/`, `.../colorlink/core/`, `.../colorlink/`). If a file is not where
   expected, search by class name; do not create duplicates.
5. Edit files with the file-edit tools. Change only what the item says. No new libraries.
6. After **each** item run:
   ```bash
   ./gradlew :domain:allTests :data:allTests :app:testDebugUnitTest :app:assembleDebug
   ```
   If the same error appears twice after your fix attempts, stop and report: item ID, command, full error.
7. One commit per item: `git add -A && git commit -m "fix(<ID>): <title>"`.
8. Do not edit §3 (Decision log) or §4 (Discussion backlog).

---

## 1. Summary of the review (context, 2026-12-02)

- Architecture, docs and domain tests are solid. The **game content and progression** are the weak part.
- 120 bundled levels (4 packs × 30). Every solution in the JSON is valid and fills the board, but:
  - **106 / 120 levels use ORANGE or PINK, which the app does not support** → they turn into extra Blue pairs (F1).
  - Many levels are straight stripes or long snakes (e.g. `beginner_001` is four horizontal lines).
  - Most checked levels have **more than one valid solution**, which breaks solution-based hints (F4, D1).
  - Star thresholds in JSON equal the board's cell count, but the app counts strokes → **always 3 stars** (F6).
- "Next level" and Home "Play" resolve levels by number across all packs → wrong pack / crash at #30 (F3).

---

## 2. Issues to fix

Status values: `READY` · `NEEDS DECISION` (do not implement) · `VERIFY ONLY`.

### F1 — Orange and Pink dots are rendered and validated as Blue · Severity: CRITICAL · Status: READY

**Problem.** Level JSON uses 8 colors (`RED, BLUE, CYAN, PURPLE, GREEN, YELLOW, ORANGE, PINK`). `DotColor` has
only 6. `String.toDotColor()` in the level mapper silently falls back to `DotColor.Blue`, so a level can contain
2–3 Blue pairs. `StartPathUseCase` clears all paths of the same color, so those levels are effectively unwinnable.

**Steps.**
1. `:domain → model/DotColor.kt`: add `Orange` and `Pink`
   → `enum class DotColor { Red, Blue, Cyan, Purple, Green, Yellow, Orange, Pink }`.
2. `:core → ui/theme/ColorLinkColors.kt`: add `val gameOrange: Color` and `val gamePink: Color` to the class and
   set them in every `ColorLinkColors(...)` instance: `gameOrange = Color(0xFFFF9E4F)`, `gamePink = Color(0xFFFF7AC6)`.
3. `:core → ui/components/DotNode.kt`, `DotColor.toComposeColor(...)`: add
   `DotColor.Orange -> colors.gameOrange` and `DotColor.Pink -> colors.gamePink`.
   Fix any other exhaustive `when (DotColor)` the compiler reports.
4. `:data → mapper/LevelMapper.kt`: replace the silent fallback. `String.toDotColor()` must map the 8 names
   case-insensitively and **throw** `IllegalArgumentException("Unknown dot color: $this")` for anything else.
   Also remove `?: DotColor.Blue` in the solution mapping — a solution whose `pairId` has no pair must throw
   `IllegalArgumentException("Solution references unknown pair: ${solDto.pairId}")`.
5. `docs/design-system.md`, "Gameplay color tokens" table: add rows
   `Orange | #FF9E4F | rgba(255, 158, 79, 0.55)` and `Pink | #FF7AC6 | rgba(255, 122, 198, 0.55)`, and change the
   sentence about optional colors to: "Green, Yellow, Orange and Pink are extension colors used by larger levels."

**Tests.** `:data` `LevelMapperTest`: `orangeAndPinkMapToTheirOwnColors`, `unknownColorThrows`.

**Done when.** No level contains two pairs of the same `DotColor` (enforced by F2).

---

### F2 — Add a level-content validation test · Severity: HIGH · Status: READY

**Problem.** Nothing checks the bundled JSON, which is how F1 shipped unnoticed.

**Steps.** Create `data/src/androidUnitTest/kotlin/com/example/colorlink/data/LevelContentTest.kt` (plain JVM test).
Read each file in `data/src/commonMain/composeResources/files/levels/` with `java.io.File` (Gradle runs unit tests
with the module directory as working directory). Parse with the same `Json` configuration the app uses
(see `DataModule`) into `LevelPackDto`, then call `toDomain()` on every level. Assert, per level:
1. Mapping does not throw (all colors known — covers F1).
2. Each color is used by exactly one pair; no two dots share a cell; all dots are inside the grid.
3. Solution: one path per pair; each path starts and ends on that pair's two dots (either direction); every step is
   orthogonal and adjacent; no cell is used twice; all `rows × columns` cells are covered.
4. Per pack: level `id`s are unique and `number`s are exactly `1..levels.size`.

Failure messages must include pack, level id and the rule broken.

---

### F3 — "Next level" and Home "Play" open the wrong level · Severity: HIGH · Status: READY

**Problem.**
- `GameplayViewModel.navigateToNextLevel()` emits `"level_${number + 1}"`. `LevelRepositoryImpl.getLevel()` resolves
  `level_N` by number across all packs, so it always finds the Classic pack's level. Finishing Easy #5 opens
  Classic #6; finishing any #30 shows an error.
- `HomeViewModel` "Play" uses `GetProgressSummaryUseCase.nextLevelNumber`, built by stripping digits from completed
  ids across all packs → same wrong-pack problem, and it can open a locked level.

**Steps.**
1. `:domain → model/Level.kt`: add `val packId: String` to `Level`.
   `:data → mapper/LevelMapper.kt`: `LevelDto.toDomain(packId: String)`; `LevelRepositoryImpl` passes the pack's id.
   Update `LevelMapperTest` and all test fakes that build `Level`.
2. `:domain → repository/LevelRepository.kt`: add `suspend fun getPackIds(): List<String>` (ordered).
   `LevelRepositoryImpl` returns its existing ordered list `listOf("classic", "easy", "medium", "hard")`
   (make it a single private constant used everywhere in that class).
3. `LevelRepositoryImpl.getLevel(levelId)`: remove the `level_` prefix branch; look up by `id` only.
4. New `:domain → usecase/GetNextLevelUseCase.kt`:
   `suspend operator fun invoke(current: Level): String?` → id of the level in `current.packId` with
   `number == current.number + 1`, or `null` if `current` is the last level of its pack.
5. New `:domain → usecase/GetContinueLevelUseCase.kt` (uses `LevelRepository` + `ProgressRepository`):
   `suspend operator fun invoke(): Level?` → walk packs in `getPackIds()` order, levels by `number`; return the first
   level that is not completed. Return `null` if everything is completed.
6. Register both in `DomainModule` as `factory`.
7. `GetProgressSummaryUseCase`: delete `nextLevelNumber` and the digit-extraction code; keep `totalStars`.
8. Home: replace `currentLevelNumber` usage for navigation with `continueLevelId: String?` in `HomeState`
   (keep a displayed number taken from the returned `Level.number`). `PlayClicked` → `NavigateToGameplay(continueLevelId)`;
   if `null` → `NavigateToLevelSelection`.
9. Gameplay: after a level loads, compute `nextLevelId` with `GetNextLevelUseCase` and store it in `GameplayState`.
   `LevelCompleteNextLevelClicked` → `NavigateToGameplay(nextLevelId)`. In the level-complete UI, hide the
   "Next" button when `nextLevelId == null` and show "Pack complete!" text with the existing "Levels" button.

**Tests.** `GetNextLevelUseCaseTest` (middle → next in same pack; last → `null`; never crosses packs).
`GetContinueLevelUseCaseTest` (no progress → first level of first pack; levels 1–3 of first pack done → level 4;
first pack fully done → level 1 of second pack; all done → `null`).

---

### F4 — Hints: wrong count, consumed for nothing, and "correct" alternative paths get hinted · Severity: MEDIUM · Status: READY

**Problem.**
- `GameplayState.hintCount` defaults to `3` and is never loaded; stored hints default to `5`. The badge is wrong.
- `useHint()` consumes a hint **before** checking a suggestion exists.
- `GetHintUseCase` hints any color whose path differs from the stored solution. Levels have multiple solutions, so a
  player's valid completed path is treated as wrong.

**Steps.**
1. `GameplayContract`: `hintCount` default `0`. `GameplayViewModel` observes `GetUserStatsUseCase` (inject it) and
   keeps `hintCount` in sync with `UserStats.hints`. Stop decrementing `hintCount` manually.
2. `GetHintUseCase`: return the solution path of the **first color the player has not completed**. Only if every
   color is completed (board still not full) return the first solution path whose cells differ from the player's.
   Otherwise `null`.
3. `useHint()`: compute the suggestion first. If `null`, emit `GameplayEvent.ShowError("No hint available")` and do
   **not** call `UseHintUseCase`. If not `null`, call `UseHintUseCase`; show the hint only if it returns `true`.

**Tests.** `GetHintUseCaseTest`: prefers uncompleted color; ignores a completed path that differs from the solution
while uncompleted colors exist; returns `null` when nothing to hint. ViewModel test: a hint is not consumed when no
suggestion exists.

---

### F5 — Settings top bar shows fake numbers · Severity: LOW · Status: READY

**Problem.** `SettingsScreen` passes hard-coded `coins = 1250, hints = 10` to the top bar.

**Steps.** Add `hints` and `coins` to `SettingsState`; `SettingsViewModel` observes `GetUserStatsUseCase` the same way
`LevelSelectionViewModel` does; `SettingsScreen` reads them from state. Previews may keep sample values.

---

### F6 — Stars are always 3; replace with moves + time stars · Severity: HIGH · Status: READY (implement after F9)

**Problem.** `starRules.threeStarsMaxMoves` in JSON equals the cell count (16 on 4×4, 81 on 9×9), while `moveCount`
counts strokes, so every win is 3 stars. Also every stroke counts, even continuing the same color.

**Agreed (2026-12-02):** the move definition below, and stars are based on **moves and time**.

**Steps (moves — agreed):**
1. A **move** = a stroke of a different color than the previous stroke. Continuing the same color does not count.
   Track `lastMovedColor: DotColor?` in `GameplayState`; increment `moveCount` on stroke end/completion only when
   `color != lastMovedColor`, then set `lastMovedColor = color`.
2. **Undo** restores `paths` and `lastMovedColor` from the history snapshot but does **not** reduce `moveCount`
   (an undo is a correction, so redrawing counts as a move — prevents undo from erasing wasted moves).
   **Restart** clears all paths and sets `lastMovedColor = null`, but **keeps** `moveCount`, the timer and hints used
   for this visit (prevents "peek, restart, play perfect"). Loading a level (including Replay from the complete
   screen or the level list) resets everything.
3. `pairs = level.dots.map { it.color }.distinct().size`. **Wasted moves** = `max(0, moveCount - pairs)`
   (also used by Link IQ, F11).

**Steps (stars — decided D9, 2026-12-02):** each star has one clear meaning, shown on the level-complete screen.
4. New `:domain → usecase/CalculateParTimeUseCase.kt`: `parSeconds = rows * columns * 1 + pairs * 3`
   (constants `SECONDS_PER_CELL = 1`, `SECONDS_PER_PAIR = 3` in one place; to be tuned by playtesting).
   If a level has an optional `parSeconds` in JSON, use that instead.
5. `CalculateStarsUseCase(level, moves, seconds): StarResult` where
   `data class StarResult(val stars: Int, val perfect: Boolean, val fast: Boolean)`:
   - ★ **Solved** — always.
   - ★ **Perfect** — `moves <= pairs` (no wasted moves).
   - ★ **Fast** — `seconds <= parSeconds`.
   - `stars = 1 + (if (perfect) 1 else 0) + (if (fast) 1 else 0)`.
6. Stop using JSON `starRules` (remove `StarRules` from the domain `Level` and mapper; keep `starRules` optional in the
   DTO so old JSON still parses). Add optional `parSeconds: Int? = null` to `LevelDto` and `Level`.
7. `GameplayState` gets `parSeconds`, `perfect`, `fast`. Level-complete UI shows three rows:
   "Solved ✓", "Perfect — 5 / 5 moves ✓/✗", "Fast — 0:42 / par 0:40 ✓/✗".
8. Time counts only while unpaused and in the foreground (requires F9).
9. Hints do **not** affect stars (they affect Link IQ instead, F11). "Perfect" has no slack.
10. Tests: 4 pairs, par 40 s → (4 moves, 30 s) = 3★; (4, 50) = 2★ perfect; (6, 30) = 2★ fast; (6, 50) = 1★;
    same-color continuation does not increase moves; undo does not reduce moves; restart keeps moves and time.

---

### F7 — Coins are displayed but can never be earned · Severity: MEDIUM · Status: COVERED BY F12

`UserStatsRepository.updateCoins` is never called; hints are never replenished (5 at install, then gone forever).
Fixed by the offline economy in F12 — do not implement separately.

---

### F8 — "Daily Puzzle" button does nothing · Severity: MEDIUM · Status: NEEDS DECISION (see D6)

`AppNavHost` has an empty `onNavigateToDailyPuzzle` lambda. Options: hide the button until D6 ships, or build D6.

---

### F9 — Gameplay timer keeps running while the app is in the background · Severity: HIGH · Status: READY

**Problem.** The timer loop in `GameplayViewModel` only checks `isPaused`. The ViewModel stays alive when the app is
backgrounded, so time keeps counting while the player is away. With time-based stars (F6) and the IQ gauge (D11)
this is unfair.

**Steps.**
1. `GameplayContract`: add `GameplayIntent.AppBackgrounded`.
2. `GameplayViewModel`: on `AppBackgrounded`, if the level is loaded and not completed, set `isPaused = true`
   (the existing pause dialog is shown when the player returns; they resume with the existing Resume button).
3. `GameplayRoute`: `LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.handleIntent(GameplayIntent.AppBackgrounded) }`
   (`androidx.lifecycle.compose.LifecycleEventEffect`, available in the KMP lifecycle artifact already used).

**Test.** ViewModel test: `appBackgroundedPausesTimer` — after `AppBackgrounded`, `isPaused == true`.

---

### F10 — No feedback when all pairs are connected but boxes are still empty · Severity: HIGH · Status: READY

**Problem (developer feedback).** A level completes only when every cell is covered. When the player connects every
pair but leaves empty cells, nothing happens — the game looks stuck. (Also: F1 makes most levels impossible to fill;
big boards with few pairs make filling tedious — D7/D1.)

**Decision (D12, 2026-12-02):** keep the full-board rule; **prompt the player to cover the empty boxes and highlight
them.** The win condition does not change.

**Steps.**
1. `:domain → logic/GameplayValidator.kt`: add
   - `fun allPairsConnected(level: Level, paths: List<ColorPath>): Boolean` — every distinct dot color has a
     completed path (reuse this inside `checkWinCondition`).
   - `fun emptyCells(level: Level, paths: List<ColorPath>): Set<BoardPosition>` — playable cells (not blocked) that
     no path covers.
2. `GameplayContract`: add `val emptyCellsHint: Set<BoardPosition> = emptySet()` to `GameplayState`.
   The hint banner is visible while this set is not empty (state, not an event — it stays until the player acts).
3. `GameplayViewModel.checkWin(paths)`: if the level is not won **and** `allPairsConnected` is true, set
   `emptyCellsHint = emptyCells(level, paths)`. Clear it (`emptySet()`) on `StartPath`, `Undo`, `Restart` and level load.
4. `GameBoard`: draw each cell in `emptyCellsHint` with a soft pulsing outline/fill using the `tertiary` color token at
   low alpha (no hard-coded colors; use the existing animation helpers if any). Pulse for ~1.5 s, then stay as a
   faint outline until cleared.
5. `GameplayScreen`: while `emptyCellsHint` is not empty, show a small glass banner above the board:
   **"Almost there! Cover all the boxes to finish."** (string resource, not hard-coded text).
6. If haptics are enabled, trigger one light haptic when the hint appears (via the existing event/haptic path, if
   present; otherwise skip).
7. `docs/gameplay-rules.md`: add a section "Connected but not filled": the level is not complete; the game highlights
   the empty cells and shows the banner; the hint clears on the next action.

**Tests.** `GameplayValidatorTest`: `emptyCellsReturnsUncoveredCells`, `allPairsConnectedTrueOnlyWhenEveryColorCompleted`.
ViewModel: `allConnectedButNotFilledShowsEmptyCellsHint` (and `isCompleted == false`), `startPathClearsEmptyCellsHint`.

---

### F11 — Link IQ gauge · Type: FEATURE · Status: READY (implement after F6)

**What it is (D11, decided 2026-12-02).** A persistent skill rating called **Link IQ** (starts at 100, range
70–160) plus a **live level score** (0–100) shown while playing. Link IQ rises and falls Elo-style based on how well
a level was solved relative to its difficulty. Only the **first completion** of each level changes it.

**Domain (`:domain`, pure Kotlin).**
1. `model/LinkIq.kt`:
   - `enum class LinkIqTier(val minIq: Int, val label: String)` — `Curious(0, "Curious")`, `Sharp(90, "Sharp")`,
     `Clever(110, "Clever")`, `Brilliant(130, "Brilliant")`, `Genius(150, "Genius")`; plus
     `fun tierFor(iq: Int): LinkIqTier` (highest tier with `minIq <= iq`).
2. `usecase/CalculateLevelScoreUseCase.kt` → `operator fun invoke(wastedMoves: Int, hintsUsed: Int, seconds: Int, parSeconds: Int): Int`:
   - `timePenalty = min(20, max(0, seconds - parSeconds) * 10 / parSeconds)` (1 point per 10 % over par, max 20)
   - `score = 100 - 8 * wastedMoves - 15 * hintsUsed - timePenalty`, then `coerceIn(20, 100)`.
   Constants (`WASTED_MOVE_PENALTY = 8`, `HINT_PENALTY = 15`, `MAX_TIME_PENALTY = 20`, `MIN_SCORE = 20`) in one place.
3. `usecase/CalculateLevelDifficultyUseCase.kt` → `operator fun invoke(level: Level): Int`:
   `level.difficultyRating ?: (70 + 3 * pairs + (rows * columns) / 5)`.
   Add optional `difficultyRating: Int? = null` to `LevelDto` and `Level` (future: set by the level generator, D1).
4. `usecase/UpdateLinkIqUseCase.kt` (uses `UserStatsRepository`, `ProgressRepository`) →
   `suspend operator fun invoke(levelId: String, score: Int, difficulty: Int): Double` returns the delta:
   - If `progressRepository.getLevelProgress(levelId)?.isCompleted == true` → return `0.0` (replay; no change).
   - `performance = difficulty + (score - 70) * 0.5`
   - `delta = (0.15 * (performance - iq)).coerceIn(-3.0, 8.0)`
   - `newIq = (iq + delta).coerceIn(70.0, 160.0)`; save; return `newIq - iq`.
   **Must be called before `SaveLevelProgressUseCase`** (it relies on the level not yet being marked completed).
5. `model/UserStats.kt`: add `val linkIq: Double = 100.0`. `UserStatsRepository`: add `suspend fun updateLinkIq(value: Double)`.
   `:data` `UserStatsRepositoryImpl`: key `doublePreferencesKey("user_link_iq")`, default `100.0`.
6. Register the new use cases in `DomainModule` as `factory`.

**Gameplay (`:app`).**
7. `GameplayState`: add `hintsUsed: Int = 0`, `liveScore: Int = 100`, `linkIq: Int = 100`, `linkIqDelta: Int? = null`.
   `hintsUsed` increments each time a hint is actually shown (F4). Restart keeps it (F6 rule); level load resets it.
8. `GameplayViewModel`: recompute `liveScore` with `CalculateLevelScoreUseCase` whenever `moveCount` or `hintsUsed`
   changes and on every timer tick. On win: compute final score, call `UpdateLinkIqUseCase` (before saving progress),
   store `linkIqDelta = delta.roundToInt()` and the new `linkIq` (rounded) in state.
9. `GameplayScreen`: a compact semicircular gauge near the move/time stats showing `liveScore`
   (design tokens only; `tertiary` arc on `surfaceContainerHigh` track). Animate the needle; when a wasted move
   happens the arc dips with a short animation.
10. Level-complete UI: under the stars show **"Link IQ 112 (+4)"** and the tier label. For a replay (delta 0 and the
    level was already completed) show **"Replay — Link IQ unchanged"**.

**Home (`:app`).**
11. Home shows a Link IQ card: rounded value, tier label and a 70–160 gauge. Tapping it opens a small info sheet:
    *"Link IQ is a fun score of your Color Link puzzle skill — not a real IQ test. Solve levels with fewer wasted
    moves, no hints and under par time to raise it. Harder levels count more. Only your first solve of each level
    counts."* (string resources).

**Tests (`commonTest`).**
- `CalculateLevelScoreUseCaseTest`: (0 wasted, 0 hints, at par) = 100; (2, 1, at par) = 69; 50 % over par = −5;
  never below 20; time penalty capped at 20.
- `UpdateLinkIqUseCaseTest` (fakes): IQ 100, difficulty 85, score 100 → delta 0; IQ 100, difficulty 136, score 70 →
  +5.4; IQ 100, difficulty 85, score 20 → −3 (capped); replay → 0 and IQ unchanged; never outside 70–160.
- `LinkIqTier.tierFor`: 89 → Curious, 90 → Sharp, 150 → Genius.

**Store listing / copy rule.** Never claim Color Link improves or measures intelligence, memory or real-world
performance. "Link IQ" is described only as an in-game skill score.

---

### V1–V3 — Already fixed by the KMP migration · Status: VERIFY ONLY

Confirm these are in place; do not re-implement:
- **V1** (KMP X6): streak uses calendar days, not elapsed 24h.
- **V2** (KMP X7): `LevelRepositoryImpl` caches parsed packs in memory.
- **V3** (KMP X8): `SaveLevelProgressUseCase` never lowers stored stars or best moves.

---

## 3. Decision log

| ID | Decision | Date |
|----|----------|------|
| D9a | A **move** = a stroke of a different color than the previous stroke (Flow rule). | 2026-12-02 |
| D9b | Stars are based on **moves and time** (exact thresholds pending — F6). | 2026-12-02 |
| D12 | Keep the full-board rule. When all pairs are connected but boxes are empty, prompt "cover all the boxes" and highlight them (F10). | 2026-12-02 |
| D11a | Add an **IQ gauge** driven by moves, persistent across levels, with deductions for wrong moves. | 2026-12-02 |
| D9c | Stars = Solved / Perfect (no wasted moves, no slack) / Fast (under par time). Hints don't affect stars. Undo doesn't reduce moves; Restart keeps moves and time (F6). | 2026-12-02 |
| D11b | Name **"Link IQ"**, start 100, range 70–160, tiers Curious → Genius. Wrong move = wasted move. Rises *and* falls (Elo-style), weighted by level difficulty; only first completion counts; losses capped at −3, gains at +8. Live level score shown during play. Full spec in F11. | 2026-12-02 |
| D4a | Tone: **light challenge** — stars, par time and Link IQ, but no lives, no fail states, no forced timers. | 2026-12-02 |

---

## 4. Discussion backlog — NOT for implementation

Ideas being matured with the developer. Agents must ignore this section.

- **D1 — Level generation & quality.** Build a generator + solver (in `:domain`, pure Kotlin) that produces levels
  with a **unique solution** and real difficulty (forced moves, path length, turns), replacing striped levels.
  The solver also gives correct hints for any valid partial board and enables seeded daily puzzles.
  Open: generate at build time (bundled JSON) vs. on device; how to grade difficulty.
- **D2 — Signature mechanic.** Something Flow Free doesn't have, matching the name "Color Link". Candidates:
  color mixing (a purple dot needs a red and a blue path to meet), bridges, warp cells, one-way cells,
  must-pass cells, hex grid.
- **D3 — Accessibility.** JSON already gives each pair a `shape` (CIRCLE, DIAMOND, SQUARE, …) that the app ignores.
  Drawing shapes on dots (optional colorblind mode) could be a differentiator.
- **D4 — Tone — DECIDED: light challenge (see log).** Previous note: Today there are timer, stars, coins and streaks with no clear purpose.
  Pick a direction (zen: no timer/pressure; or challenge: efficiency stars, streaks, daily).
- **D5 — Economy.** What coins are for, how hints are earned (per level, per pack, daily), monetization (ads/IAP?).
- **D6 — Daily Puzzle.** Seeded by date (works offline, same puzzle for everyone), streak tied to daily completion?
- **D7 — Pack structure & progression.** Classic (Beginner→Master) overlaps Easy/Medium/Hard. "Hard" is mostly
  bigger boards (up to 14×15 with only 8 pairs), not harder logic. Decide pack order, unlock rules, pair counts.
- **D8 — Palette for 8 colors.** Current Red `#FFB4AB` is a pale salmon close to Orange/Pink. Re-tune all 8 for
  contrast on the dark background (and with D3 shapes).
- **D9 — Stars & hints — DECIDED (see log, F6).** Follow-up: tune par-time constants after playtesting.
- **D10 — Path cutting.** Drawing into another color's path is currently blocked. Flow Free instead cuts the other
  path. Which feels better?
- **D12 — Full-board fill rule — DECIDED (see log, F10).** Follow-up still open under D7/D1: more pairs on big
  boards so filling is a puzzle, not a chore.
- **D11 — Link IQ — DECIDED (see log, F11).** Rationale: market leaders use their own named, rising-and-falling
  skill scores (Lumosity "LPI", renamed from "Brain Performance Index"; Elevate "EPQ" 0–5000 with tiers) and state
  they are not intelligence scores; the FTC fined Lumosity $2M (2016) over unsupported brain-benefit claims.
  Chess.com puzzle ratings weigh difficulty and speed. Follow-ups: tune constants after playtesting; replace the
  interim difficulty formula with solver-based ratings (D1). Original notes kept below.
  Original proposal — two layers:
  - *Level score (live, during play):* starts at 100 each level; −10 per wasted move, −20 per hint; time over par
    deducts gradually; floor of 20 for a solve. Shown as a small gauge that dips when the player wastes a move.
  - *IQ rating (persistent):* starts at 100, shown on a 70–160 gauge. After a level, it moves toward the level score,
    weighted by difficulty: a great score on a hard level raises it a lot, a poor score on an easy level lowers it,
    a normal score on an easy level barely moves it (Elo-style, so it goes up **and** down and stays meaningful
    instead of only growing). Only the first completion of a level counts, so replaying easy levels can't farm it.
  - Open: (1) definition of a "wrong move" — recommended: a wasted move (moves beyond the pair count). Comparing with
    the stored solution is unreliable while levels have multiple solutions (D1). Penalising invalid touches would
    punish finger slips. (2) Rating that rises and falls vs. points that only accumulate. (3) Does restart reset the
    level score or keep penalties? (4) Naming: "IQ" is a fun label, not a real measurement — consider "Link IQ" and
    avoid store-listing claims that it measures intelligence. (5) Needs a per-level difficulty value; interim: pack
    tier + board size, later from the D1 solver.
