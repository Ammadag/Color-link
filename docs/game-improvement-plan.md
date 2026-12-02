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
2. Implement **only items whose Status is `READY`**, in the order they appear in §2. Skip `NEEDS DECISION`
   and everything in §4 (Discussion backlog).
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

### F6 — Stars are always 3; replace with moves + time stars · Severity: HIGH · Status: NEEDS DECISION (thresholds, see D9)

**Problem.** `starRules.threeStarsMaxMoves` in JSON equals the cell count (16 on 4×4, 81 on 9×9), while `moveCount`
counts strokes, so every win is 3 stars. Also every stroke counts, even continuing the same color.

**Agreed (2026-12-02):** the move definition below, and stars are based on **moves and time**.

**Steps (moves — agreed):**
1. A **move** = a stroke of a different color than the previous stroke. Continuing the same color does not count.
   Track `lastMovedColor: DotColor?` in `GameplayState`; increment `moveCount` on stroke end/completion only when
   `color != lastMovedColor`, then set `lastMovedColor = color`.
2. Undo history stores a snapshot `(paths, moveCount, lastMovedColor)` and restores all three. Restart resets them.
3. `pairs = level.dots.map { it.color }.distinct().size`. **Wasted moves** = `max(0, moveCount - pairs)`
   (also used by the IQ gauge, D11).

**Steps (stars — proposed, pending approval):** each star has one clear meaning, shown on the level-complete screen.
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
9. Tests: 4 pairs, par 40 s → (4 moves, 30 s) = 3★; (4, 50) = 2★ perfect; (6, 30) = 2★ fast; (6, 50) = 1★;
   same-color continuation does not increase moves; undo restores moves.

Open questions (D9): allow 1 wasted move of slack for "Perfect" on big boards? Does using a hint remove a star?

---

### F7 — Coins are displayed but can never be earned · Severity: MEDIUM · Status: NEEDS DECISION (see D5)

`UserStatsRepository.updateCoins` is never called; hints are never replenished (5 at install, then gone forever).
Until D5 is decided, the options are: hide coins from all top bars, or implement the economy agreed in D5.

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

### F10 — Full-board fill requirement feels infeasible · Severity: HIGH · Status: NEEDS DECISION (see D12)

**Problem (developer feedback).** A level only completes when every cell is covered
(`GameplayValidator.checkWinCondition`). Players find this not feasible. Contributing causes found in review:
- F1 makes 106/120 levels impossible to fill (extra Blue pairs).
- Big boards with few pairs (Hard: 8 pairs on up to 14×15 ≈ 26 cells per path) make filling tedious.
- When all pairs are connected but cells are empty, the game gives no feedback at all.

**Options (pick one in D12):**
- **A — Keep fill required** + add feedback: when every pair is connected and cells remain empty, emit
  `GameplayEvent.ShowFillBoardHint` (message "Fill the whole board!") and briefly highlight the empty cells on the
  board. Levels get more pairs on big boards (D7/D1).
- **B — Connect-only:** level completes when all pairs are connected; empty cells are allowed. Requires
  `checkWinCondition` change, updated `docs/gameplay-rules.md`, and new level design (D1), otherwise most levels are
  trivial.
- **C — Hybrid:** connecting all pairs completes the level; full coverage gives a bonus (e.g. a "Full board" star or
  IQ points, D9/D11).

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
| D11a | Add an **IQ gauge** driven by moves, persistent across levels, with deductions for wrong moves (design pending). | 2026-12-02 |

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
- **D4 — Tone: calm vs. challenge.** Today there are timer, stars, coins and streaks with no clear purpose.
  Pick a direction (zen: no timer/pressure; or challenge: efficiency stars, streaks, daily).
- **D5 — Economy.** What coins are for, how hints are earned (per level, per pack, daily), monetization (ads/IAP?).
- **D6 — Daily Puzzle.** Seeded by date (works offline, same puzzle for everyone), streak tied to daily completion?
- **D7 — Pack structure & progression.** Classic (Beginner→Master) overlaps Easy/Medium/Hard. "Hard" is mostly
  bigger boards (up to 14×15 with only 8 pairs), not harder logic. Decide pack order, unlock rules, pair counts.
- **D8 — Palette for 8 colors.** Current Red `#FFB4AB` is a pale salmon close to Orange/Pink. Re-tune all 8 for
  contrast on the dark background (and with D3 shapes).
- **D9 — Stars & hints.** Move definition and moves+time basis agreed (see log). Pending: approve the
  Solved / Perfect / Fast model and par-time formula in F6; "Perfect" slack on big boards; do hints remove a star?
  Note: time-based stars push the game toward the "challenge" side of D4.
- **D10 — Path cutting.** Drawing into another color's path is currently blocked. Flow Free instead cuts the other
  path. Which feels better?
- **D12 — Full-board fill rule (raised 2026-12-02).** Developer finds "every cell must be covered" not feasible.
  Options A / B / C are in F10. Recommendation: A (keep the rule; fix F1, add empty-cell feedback, more pairs on big
  boards) because the fill rule is what makes Flow-style levels a logic puzzle — without it most boards are solved by
  drawing short direct lines. B only works with new levels designed around paths competing for space.
- **D11 — IQ gauge (agreed in principle, design in progress).** Two layers:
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
