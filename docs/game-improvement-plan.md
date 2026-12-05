# Color Link — Game Improvement Plan

> ## ✅ STATUS: all items here are DONE — continue with **docs/next-tasks.md** (T1–T9)
> Progress is tracked per item in its `Status:`. Never mark the whole plan as completed.

Last updated: 2026-12-03 (review 2: R0–R4, F16, F20, F18 done; R5–R6 added from review)

---

## 0. Rules for the executing agent (read first, once the file is READY)

1. **Precondition:** the KMP migration is finished — `docs/kmp-migration-plan.md` Phase 8 "Final verify" passes.
   If it does not, stop and report.
2. Implement **only items whose Status is `READY`**, in this order:
   (none — see `docs/next-tasks.md`). (F1–F18, F20, R0–R15 and U1–U7 are `DONE`.)
   (F19 is NEEDS SETUP and M1 is NEEDS SETUP — skip both until their status changes.)
   Skip `NEEDS DECISION` items and everything in §4 (Discussion backlog).
3. Follow `AGENTS.md` (MVI, Clean Architecture, 4 modules, Koin, offline-first, KMP rules). Gameplay rules
   stay in `:domain`; no business logic in composables or ViewModels.
4. **Paths** below are written post-migration and shortened. `:domain → usecase/Foo.kt` means
   `domain/src/commonMain/kotlin/com/example/colorlink/domain/usecase/Foo.kt`. Same pattern for `:data`,
   `:core`, `:app` (`.../colorlink/data/`, `.../colorlink/core/`, `.../colorlink/`). If a file is not where
   expected, search by class name; do not create duplicates.
5. Edit files with the file-edit tools. Change only what the item says. No new libraries (one exception: Haze, in U1).
6. After **each** item run:
   ```bash
   ./gradlew :domain:allTests :data:allTests :app:testDebugUnitTest :app:assembleDebug
   ```
   If the same error appears twice after your fix attempts, stop and report: item ID, command, full error.
7. One commit per item: `git add -A && git commit -m "<type>(<ID>): <title>"` where `<title>` is the item's
   heading text copied **exactly** from this file (e.g. `feat(F20): Drawing through another path cuts it`).
   Never put more than one item ID in a commit.
9. **Before each item, re-read that item's full text in this file** — do not work from memory or from a summary.
   Implement what the text says and nothing else. If you think something else is needed, stop and ask.
10. After an item's commit, change that item's heading from `Status: READY…` to `Status: DONE (<short hash>)`
    and include this edit in the next item's commit (or a final `docs:` commit). Never change the top banner.
8. Do not edit §3 (Decision log) or §4 (Discussion backlog).
11. **Never skip ahead.** Do the items in the order of rule 2, even if a later one looks easier. If an item says it
    needs another item first, it is not ready — do the earlier one first. (F15 was done before R8 and F17; see R9.)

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

## 2a. Repair items from the review of Batches 1–4 (2026-12-02)

Review findings: F1–F12 were implemented (bugs R1–R3 below). The commits labelled F16, F20, F18, F13/F14 and
F17/F15 did **not** implement those items — they added unrequested features instead (sound/haptics, a light
theme, purchasable dot skins and board themes, a stop-gap daily puzzle, extra tests), and the plan was then marked
completed. Those F-items are still `READY`. Also, build outputs (including a 133 MB iOS framework) were committed in
every local commit, so `git push` to GitHub will be rejected (100 MB file limit).

### R0 — Remove build outputs from the unpushed commits · Severity: CRITICAL · Status: DONE (75a4004)

GitHub (`origin/main`) contains no build files; they were added by the local commits after it. Rewrite **only**
those local commits. Do not push.
```bash
git status                                   # must be clean; commit or stash first
git branch backup/before-build-cleanup       # safety copy of the current history
git filter-branch --force --index-filter \
  'git rm -r --cached --ignore-unmatch --quiet app/build core/build data/build domain/build build iosApp/build' \
  -- origin/main..HEAD
git update-ref -d refs/original/refs/heads/main
```
**Verify (all must hold, else stop and report):** `git ls-files | grep -c '/build/'` prints `0`;
`git rev-list --objects origin/main..HEAD | git cat-file --batch-check='%(objecttype) %(objectsize) %(rest)' | awk '$1=="blob" && $2>50000000'`
prints nothing; `git log --oneline origin/main..HEAD | wc -l` is unchanged; the project still builds
(`./gradlew :app:assembleDebug`). Report the new HEAD hash. The developer pushes manually and deletes the backup
branch afterwards. (Commit hashes in the `DONE (…)` statuses change after this rewrite; update them to the new
hashes in R1's commit.)

### R5 — Redrawing or resuming a color brings back its old path ("ghost path") · Severity: CRITICAL · Status: DONE (de0205b)

Cause (an error in F20's wording, now corrected there): `dragTo` uses `history.lastOrNull()?.paths` as the
"paths at stroke start". That undo snapshot is taken **before** `StartPath`, so it still contains the old path of
the color being drawn, and `ApplyCutsUseCase` keeps paths of the active color unchanged. Effects: while redrawing
a color its old path reappears; after completing it `paths` holds two paths of that color; the stale path's cells
count as covered, so a board can be declared won while not really filled. Same for resuming an incomplete path.
1. `GameplayViewModel`: add `private var pathsAtStrokeStart: List<ColorPath> = emptyList()`. In `startPath`, after
   `startPathUseCase` returns, set `pathsAtStrokeStart = newPaths` (these no longer contain the active color).
   `dragTo` uses `pathsAtStrokeStart` instead of `history.lastOrNull()?.paths`. Reset it on load/restart/undo.
2. `ApplyCutsUseCase`: **drop** every path whose color equals `active.color` (instead of keeping it), so the result
   can never contain the active color. Update its KDoc.
3. Add a guard in `GameplayValidator.checkWinCondition`: the win requires **exactly one** path per color
   (`paths.groupBy { it.color }.all { it.value.size == 1 }`).
**Tests (ViewModel):** complete red, start red again from its dot and drag 1 cell → `paths` has no red path and the
active path is the new red; complete it → exactly one red path. Resume an incomplete red path from its tip and
complete it → exactly one red path. **Tests (domain):** `ApplyCutsUseCase` never returns the active color;
`checkWinCondition` is false when a color has two paths even if every cell is covered.

### R6 — Finish F18 (color-blind mode) and remove the repository call from `GameBoard` · Severity: HIGH · Status: DONE (ffbcc1f)

F18 is only partly done, and `GameBoard` injects `SettingsRepository` with `koinInject()` and collects it — this
breaks AGENTS.md ("do not perform repository calls from composables / do not resolve dependencies inside
composables").
1. `GameplayState`: add `colorBlindMode: Boolean = false`. `GameplayViewModel` observes settings through the
   existing `GetSettingsUseCase` (inject it) and keeps this field in sync. `GameBoard` gets
   `colorBlindMode: Boolean` as a plain parameter; remove `settingsRepository`, `koinInject` and `collectAsState`
   from it. Update previews and every caller.
2. **Path head glyph (F18 step 4):** while a path is being drawn and `colorBlindMode` is on, draw the active
   color's shape glyph on the path's last cell (same size/color as the dot glyphs).
3. **Onboarding step (F18 step 2):** add the onboarding page with the toggle card "Some colors look alike to me"
   (sets `colorBlindMode`; default off; skippable) via an `OnboardingIntent`, not from the composable.
4. **iOS default (F18 step 5):** in `iosMain`, on first launch only (no stored value yet), if
   `UIAccessibilityShouldDifferentiateWithoutColor()` is true, store `colorBlindMode = true`. Android: no change.
**Tests:** `GameplayViewModel` exposes `colorBlindMode` from settings; onboarding toggle intent updates the setting.

### R15 — Alignment fixes from device screenshots (review 11, 2026-12-04) · Severity: HIGH · Status: DONE (2f4d512)

From the developer's phone screenshots (Home, Levels, Gameplay, level complete). Do this after R14.
1. **Root cause — text sits at the top of every glass pill, chip and button.** `GlassSurface` wraps its content in a
   `Box` with the default `TopStart` alignment, so when a caller gives the surface a fixed height (pills 34, tabs
   36, status chip 36, `GlassButton` 50) the content is drawn at the top instead of the middle. Visible on: the coin
   and hint pills (Home, Levels), every pack tab, the "0 of 5 links" chip, and the Replay / Levels buttons on the
   level-complete sheet. Fix in one place: give `GlassSurface` a `contentAlignment: Alignment = Alignment.TopStart`
   parameter and `propagateMinConstraints = true` on its inner `Box`; pass `Alignment.Center` from pills, tabs,
   the status chip, `GlassButton` and `GlassIconButton` (and remove their inner wrap-content boxes). Check every
   other fixed-height `GlassSurface` caller.
2. **Stats strip — SCORE column sits lower than MOVES and TIME** (the problem reported on 2026-12-04 is back): the
   `Row` uses `verticalAlignment = CenterVertically`, and the SCORE column is shorter (a 4 px bar instead of a 16 px
   text line), so it is centred lower. Use `Alignment.Top` for the row, and give the third line of every column
   the same fixed slot: a `Box(Modifier.height(16.mdp()), contentAlignment = Center)` holding either the sub-text or
   the bar. Same in the level-complete stats strip. Make the dividers full height of the strip minus 8 px.
3. **MOVES sub-line reads wrong.** "5 / of 4 links" looks like a progress count. Change the sub-line to
   **"par {pairs}"** (Perfect = moves equal to the number of links). Spec error, not yours.
4. **Tool dock — "Hint" label is lower than "Undo"/"Restart".** The hint circle (46) is taller than the side icons
   (23). Give all three buttons the same structure: a 46 px-high icon slot (`contentAlignment = Center`) and the
   label under it, so the three labels share one baseline.
5. **Level complete — star order and the unearned star.** Order must be **Solved → Fast → Perfect** (developer's
   request; pop-in delays 0 / 120 / 240 ms in that order). The unearned badge is drawn tiny because its scale
   starts at 0.6 and only animates when earned: animate every badge to 1.0 (unearned ones just stay grey), so all
   three badges have the same star size (44), name (Inter Bold 13) and sub-line (Inter 11.5). Use three
   `Modifier.weight(1f)` columns instead of `SpaceEvenly`. Perfect's sub-line: "{moves} · par {pairs}".
6. **Level complete — stat wording.** LINK IQ with delta 0: "no change" in `TextMuted`, not red (red only for a
   real drop). COINS with 0 earned (replay): value "—" and sub-line "already earned"; otherwise "+{n}" / "total
   {coins}" as in U4.
7. **Gameplay header still shows the pack id** ("WARMUP"): `GameplayScreen` line ~96 passes `state.level?.packId`
   to the header. Use `state.packTitle` there too (R13.6 fixed only the sheet).
8. **Home — Daily and Streak cards are misaligned.** "Daily puzzle" sits ~25 px lower than "Day streak" because the
   two cards use different layouts. Same structure for both, top-aligned: icon row (36), 8 px gap, title
   (`titleMd`), 2 px gap, one sub-line; both cards the same height (`IntrinsicSize.Max` row + `fillMaxHeight`).
   Streak sub-line "Solve today to keep it" (fits one line); line height of all sub-lines 1.3× font size.
9. **Levels — pack tabs.** The last tab is cut by the screen padding ("Medium" clipped): the `LazyRow` must span the
   full screen width with `contentPadding = PaddingValues(horizontal = 20.mdp())`. The selected tab is hard to
   see: use the U6.3 style (accent gradient α 0.32→0.18, white text, glow) so it stands out clearly.
10. **Floating nav — active pill.** The active item shows a lighter band across its top half instead of a 1 px
    highlight line. Draw the highlight as a 1 px line (white α 0.18) on the top edge only, over a flat fill.

**Check:** take the same four screenshots again after the fix — in every pill, chip and button the text is
vertically centred; the three stat labels and values line up; the three dock labels line up.

### R14 — R13 leftovers: bottom insets, mixer size, Home (review 10, 2026-12-04) · Severity: MEDIUM · Status: DONE (0b10ecd)

Review of `e53f6de` (R13). Points 1, 2, 4, 5, 7 and 10 are done and correct (touch mapping test, hint dialog,
overlays blurred, mixer chip, score bar, sheet entrance). These were skipped or half done — do each one:
1. **R13.3 bottom inset.** `navigationBarsPadding` is imported in `GameplayScreen.kt` but never used: the tool dock
   and the level-complete sheet still sit under the gesture bar. Pad the Gameplay content column's bottom with
   `WindowInsets.navigationBars` (dock stays 24 px above it) and lift the level-complete sheet by the same inset
   (+12 px). Same for Onboarding/Splash bottom buttons if they touch the bottom edge.
2. **R13.6 Home pack title.** `HomeViewModel` line ~98 still builds the title from the id
   (`packId.replaceFirstChar`): Continue card shows "Mixlab"/"Warmup". Use `LevelPack.title` from
   `GetPacksWithUnlockStateUseCase()` (already loaded there). Delete the now-unused `unlockedWorldInfo` field.
3. **R13.8 mixer size.** `GameBoard` still passes `cellSizeDp * 0.80f` to `MixerNode`, and `MixerNode` still scales
   to 1.15 on fill. Pass `cellSizeDp` (full cell), keep ring radius `0.40 × size` (= Ø 0.80·C), pips Ø 0.28·C at
   18 % / 82 %, and delete the 1.15 scale animation.
4. **R13.9 Home scroll.** Home's content column is still not scrollable: add `verticalScroll(rememberScrollState())`
   and 104 px bottom spacer above the nav.
5. **R13.11 Mix Lab card.** Still opens Levels on the default tab. Add `HomeIntent.MixLabClicked` →
   `HomeEvent.NavigateToLevelSelection(packId = "mixlab")`; `LevelSelectionViewModel` selects that pack on load
   (navigation argument or a one-shot `initialPackId`).
6. **R13.12 logic out of VMs/UI.** Add `GetPackProgressUseCase(packId): PackProgress(solved, total, stars,
   isComplete)` in `:domain` (uses `LevelRepository` + `ProgressRepository`, with a test). Use it in
   `HomeViewModel` (continue card counts) and `LevelSelectionViewModel` (stars, completed packs) instead of reading
   repositories in the ViewModels. Remove the repository constructor params added to both ViewModels in R13.
7. **Housekeeping.** Add `.artifacts/` (Android Studio agent files) to `.gitignore`; never commit it.

### R13 — Redesign review: board touch offset, hint bought without asking, system bars (review 9, 2026-12-04) · Severity: CRITICAL · Status: DONE (e53f6de) — points 3, 6, 8, 9, 11, 12 finished by R14

Review of U2–U7 (`adc4404` … `048216a`; they were all done in one run although the prompt said to stop after U2 —
§0 rule 11). The new look is mostly right; these are wrong or missing:
1. **Bug — touches land on the wrong cell (U2).** `rememberBoardPointerInput` is on the outer `GlassSurface`
   (which includes the 12 px tray padding), but cells are drawn inside the padded `BoxWithConstraints`. A touch is
   mapped with the outer width, so it is off by up to 12 px + a fraction of a cell — near the right/bottom edges
   of 9×9 and 10×10 boards it picks the neighbouring cell. Fix: put the pointer input on the inner padded box (the
   same coordinate space as the drawing). **Test:** extract the offset→cell mapping into a pure function and test
   that the centre of every cell, and points 1 px inside each cell's edges, map to that cell for 5×5 and 10×10.
2. **Bug — a hint is bought without asking (U3).** With 0 hints the dock sends `BuyHintClicked`, which buys a hint
   for 50 coins at once. The dock must always send `UseHint`; the ViewModel already opens the buy dialog when the
   count is 0, and only the dialog's Buy button sends `BuyHintClicked`. **Test** (`GameplayViewModelTest`, `vmTest`):
   0 hints + `UseHint` → `showBuyHintDialog` true and coins unchanged.
3. **System bars (U3–U7).** The app is edge-to-edge (`enableEdgeToEdge()`), but only Home pads for the status bar:
   the Gameplay, Levels, Settings, Onboarding and Splash headers draw under the status bar, and the Gameplay dock
   and the level-complete sheet sit under the gesture bar. Fix it once in `ColorLinkScaffold`: pad its content with
   `WindowInsets.safeDrawing.only(Top + Horizontal)`; screens without a bottom bar also pad the bottom with
   `navigationBars`. Remove Home's own `statusBarsPadding()` so it is not doubled.
4. **Overlays have no blur (U3, U4).** Pause, buy-hint and level-complete are drawn outside `ColorLinkScaffold`, so
   `LocalHazeState` is null there and the glass is a flat tint. Move them inside the scaffold content (or give
   `ColorLinkScaffold` an `overlay` slot rendered inside the haze provider).
5. **Status chip has no mixer message (U3 point 3b).** On mixer levels show: input gem · "+" · input gem · arrow ·
   output gem · "**Purple** mixed" when that mixer is filled, otherwise "Bring **red** and **blue** together". Empty
   cells still take priority.
6. **Pack names show the id.** Gameplay overline, level-complete overline and Home's Continue card print the pack
   *id* ("MIXLAB", "Warmup", "Mixlab"). Use the pack's `title` ("Mix Lab", "Warm-up"): add `packTitle` to
   `GameplayState` and use `LevelPack.title` in `HomeViewModel`.
7. **Score bar shrinks in height (U3).** `fillMaxSize(liveScore / 100f)` scales height too. Use
   `fillMaxHeight().fillMaxWidth(liveScore / 100f)` with a rounded clip.
8. **Mixer drawn too small (U2 point 5).** `GameBoard` passes `0.80·C` to `MixerNode`, which then uses 40 % of that,
   so the ring is 0.64·C and the pips shrink too. Pass the full cell size and draw: ring Ø 0.80·C, pips Ø 0.28·C
   centred at 18 % / 82 % of the cell. Remove the extra 1.15 scale on fill (R12's 0.6→1 fill animation stays).
9. **Home does not scroll (U5).** On short screens the cards run under the nav. Make the content column
   `verticalScroll` with 104 px bottom clearance.
10. **Level-complete motion (U4).** Add the slide-up (40 px) + fade (300 ms) entrance and the stars popping in one
    after another (scale 0.6→1, 120 ms apart). Inset the sheet 12 px from the bottom too (above the gesture bar).
11. **Mix Lab card** on Home should open Levels **on the Mix Lab tab** (pass the pack id), not the default tab.
12. **Logic in UI/VM (rule 3).** `HomeViewModel` now reads `LevelRepository`/`ProgressRepository` directly to count
    solved levels, and `LevelSelectionScreen` computes stars, the next level and unlock text in the composable.
    Move both into use cases / the ViewModel state (`LevelSelectionState`: `starsEarned`, `nextLevelId`,
    `completedPackIds`, `nextPackTitle`, `nextPackUnlocked`) and show the ✓ on **every** completed pack tab, not only
    the selected one.

### R12 — R11 leftovers: mixer tests and fill feedback (review 8, 2026-12-04) · Severity: LOW · Status: DONE (41a34fa)

Review of `bd5617d` (R11; it was committed with F17's title by mistake — §0 rule 7: the title must be the heading
of the item being done). Points 1, 2, 3, 5, 6 are correct; `SolutionReplayTest` passes for all 970 bundled levels,
so Mix Lab and Saturday dailies can be won. Still missing:
1. **R11 point 4 tests** (none were added; only existing tests were adapted to the new signatures). In `:domain`
   commonTest: `GameplayValidatorTest` — an input color completes into a mixer; a non-input color is `Invalid`;
   `isMixerFilled` is true only with both inputs completed into it and becomes false after one input is cut by a
   crossing line (use `ApplyCutsUseCase`); `checkWinCondition` is false with only one input connected.
   `StartPathUseCaseTest` — touching a mixer returns `null`. `ApplyCutsUseCaseTest` — the second input entering the
   mixer keeps the first input completed. In `:data`: a mapper test — a mixer level maps to one start dot per input
   pair plus one `Mixer` dot with the right `inputs`, and no end dot on the mixer cell.
2. **R11 point 7 — fill feedback missing.** `MixerNode` was not changed. When `isFilled` turns true, animate the
   fill (`animateFloatAsState` scale 0.6→1, ~250 ms) and do one light haptic (`LocalHapticFeedback`,
   `HapticFeedbackType.TextHandleMove`) — only on the false→true change, not on every recomposition.
3. **R11 point 6 (small):** also set `mixLabOpened = true` when a Mix Lab level is started (`GameplayViewModel`
   load), not only from Level Selection.

### R11 — Mix Lab cannot be won: the second line into a mixer cuts the first (review 7, 2026-12-04) · Severity: CRITICAL · Status: DONE (bd5617d) — committed as bd5617d under the wrong title (F17's); points 4, 7 finished by R12

Review of `92a85b6` (F17). Data mapping, the validator's mixer rules, the mixer drawing and `LevelContentTest` are
correct. But the gameplay use cases were not updated for two lines sharing one cell, so **no Mix Lab level and no
Saturday daily can be completed**, and F17 added no gameplay tests.
1. **Bug — `ApplyCutsUseCase` cuts at the mixer.** Both input paths end on the mixer cell. When the second input
   enters the mixer, `path.cells.takeWhile { it !in activeCells }` drops the mixer cell from the first input and
   sets `isCompleted = false`, so the mixer never has both inputs and the win check never passes. Fix: give the use
   case the level's mixer positions (`invoke(level: Level, pathsAtStrokeStart, active)` or a
   `sharedCells: Set<BoardPosition>` parameter) and **ignore mixer cells when cutting** (remove them from
   `activeCells`). Update every caller in `GameplayViewModel`.
2. **Bug — touching a mixer starts a path.** `StartPathUseCase` finds the mixer in `level.dots` and starts a new
   path in the mixer's *output* color (e.g. a green line out of the mixer). F17 rule: touching a mixer does
   nothing. Fix: if the dot at the touched cell is `DotKind.Mixer`, return `existingPaths to null`.
3. **Guard test — replay every bundled solution through the real rules.** New `SolutionReplayTest` in
   `data/src/androidUnitTest` (next to `LevelContentTest`; read the JSON files the same way). For **every level in
   every pack file** (warmup…master, mixlab, daily): start from no paths and, for each solution path in file order,
   run `StartPathUseCase` on its first cell, then for each next cell `GameplayValidator.validateMove` + 
   `ApplyCutsUseCase` exactly as `GameplayViewModel` does, and assert the last move returns `Completed`. After all
   paths: `GameplayValidator.checkWinCondition(level, paths)` is true. Run it a second time with every path that does
   **not** end on a mixer drawn in reverse (from its end dot). This test must fail on the current code and pass after
   points 1–2. If the ViewModel's stroke logic is too entangled to mirror, extract it into a small domain helper
   used by both (no behaviour change).
4. **Missing F17 tests** (in `:domain`, `GameplayValidatorTest` / use-case tests): red completes into a red/blue
   mixer; green is rejected there; touching a mixer starts nothing; drawing blue into the mixer after red keeps red
   completed; cutting red elsewhere (another color crosses it) empties the mixer (`isFilled` false — move that
   check into a domain function `GameplayValidator.isMixerFilled(level, mixer, paths)` and use it in `GameBoard`);
   win requires both inputs. Mapper test in `:data`: a mixer level maps to 1 start dot per input pair + 1 Mixer dot,
   no end dots at the mixer.
5. **Coach mark shows the wrong colors.** It always says "red and blue … purple", but Mix Lab level 1 mixes **blue +
   yellow → green**. Build the text from the level's first mixer: "Mixers blend colors. Bring the {input1} and
   {input2} lines together here to make {output}." (lower-case color names). Show it **once**: store
   `mixLabCoachSeen` in settings and set it when the player completes Mix Lab level 1 or dismisses the card (add a
   small close ✕).
6. **"New: Mix Lab" badge never goes away** and shows even while Mix Lab is still locked. Show it only when the
   pack is unlocked (`GetPacksWithUnlockStateUseCase`) **and** a stored `mixLabOpened` setting is false; set it to
   true when the player opens Level Selection on the Mix Lab tab or starts any Mix Lab level.
7. **Mixer fill feedback** (F17 UI rule): when a mixer becomes filled, animate the fill (scale 0.6→1 with
   `animateFloatAsState`, ~250 ms) and do a light haptic (`LocalHapticFeedback`, `TextHandleMove`). No other change
   to the look.
8. After this item, **play Mix Lab level 1 and level 16 (two mixers) to the end on the emulator** and say so in
   the report.

### R10 — Home crashes on start; daily reward not wired; R8/R9 leftovers (review 6, 2026-12-03) · Severity: CRITICAL · Status: DONE (007481c)

Review of `1fb9635` (R8) and `cfb0855` (R9). R8's hint fix is correct. R9 added the right pieces but several are
not connected, and one change crashes the app.
1. **Crash — Home cannot be created.** `DomainModule` registers `GetCurrentStreakUseCase(get(), get(), get())`;
   the third parameter is a `TimeZone`, and Koin has no `TimeZone` definition, so resolving `HomeViewModel`
   throws `NoDefinitionFoundException` at app start. Unit tests build use cases by hand, so they don't see it.
   Fix: `GetCurrentStreakUseCase(get(), get())` (default time zone, like the other use cases).
   **Guard test** (`:domain` commonTest, Koin core only — no new library): start
   `koinApplication { modules(domainModule, module { single<LevelRepository>{fake}; single<ProgressRepository>{fake};
   single<UserStatsRepository>{fake}; single<SettingsRepository>{fake} /* plus any other repository the module needs */ }) }`
   and `get<>()` **every** use case registered in `domainModule`. Add one more such test in `:app` (commonTest or
   androidUnitTest) that resolves `HomeViewModel` and `GameplayViewModel` (with `SavedStateHandle`/params as the
   modules need) using `appModule`s + `domainModule` + fake repositories.
2. **Daily reward is not used.** `AwardDailyPuzzleUseCase` exists and is tested, but `GameplayViewModel` still
   has the old inline code (`isDailyFirstSolve`, `userStatsRepository.addCoins(DAILY_PUZZLE_COINS)`,
   `if (level.packId == "daily") updateStreakUseCase()`), which pays +30 and updates the streak for **any** daily.
   Replace it with `val dailyCoins = awardDailyPuzzleUseCase(level.id)` called **before**
   `saveLevelProgressUseCase` (the use case checks "not solved yet", which is false after saving), and
   `coins = awardLevelCoinsUseCase(...) + dailyCoins`. Remove `userStatsRepository` and `updateStreakUseCase` from
   `GameplayViewModel` and `GameplayModule` if nothing else uses them. **Tests** (`GameplayViewModelTest`, use the
   `vmTest` helper, never `advanceUntilIdle`): winning today's daily → `coinsAwarded` includes 30 and streak = 1;
   winning it again → no extra 30; winning a daily that is not today's → no 30, streak unchanged.
3. **Streak reads the wrong field.** `GetCurrentStreakUseCase` uses `lastDailyHintEpochDay` — that is the day the
   free *hint* was claimed (F12), not the day the daily puzzle was solved. Use `lastPlayedDate` (epoch millis,
   written by `UpdateStreakUseCase`, which now runs only on a daily solve): convert to a date in the time zone;
   streak = 0 if that date is before yesterday. Update its tests to set `lastPlayedDate`.
4. **"Come back tomorrow!" is missing** (F15 step 7). On the level-complete screen of a daily level, "Next" is
   hidden (already true: `nextLevelId == null`) — show the text **"Come back tomorrow!"** in its place. Expose
   `isDaily: Boolean` in `GameplayState` (`level.packId == "daily"`).
5. **Home does not refresh after a game.** Home reloads only when the Home tab is tapped. Reload when Home becomes
   visible again: in `HomeRoute`, on lifecycle `ON_RESUME` (Compose Multiplatform `LocalLifecycleOwner` +
   `LifecycleEventEffect`/`DisposableEffect`), send a new `HomeIntent.Refresh` that calls `loadHomeData()`. After
   solving the daily and pressing back/home, the card shows "✓ Solved" and the new streak.
6. **Notification text** (F15 step 6): with streak n > 0 the text is **"Today's Color Link puzzle is ready — keep
   your n-day streak!"**; with 0, keep "Today's Color Link puzzle is ready!". Read the streak in the worker with
   `GetCurrentStreakUseCase` via Koin (`KoinComponent`/`inject`).
7. **R8 part 3 leftover.** The unlock rule is now in `GetPacksWithUnlockStateUseCase`, but
   `LevelRepositoryImpl.getPacks()` still computes `isUnlocked` with its own `PACK_UNLOCK_THRESHOLD` (two copies of
   one rule). Remove the unlock code and constant from the repository (`getPacks()` returns pack metadata only;
   `isUnlocked` keeps its default) and move any repository unlock tests to the use-case test.
8. **Test fake still off by one.** `GetDailyPuzzleUseCaseTest`'s fake uses `startEpochDay = 20820L`; use `20819L`
   (2027-01-01) and update the epoch days in its tests.

### R9 — Finish F15 (Daily Puzzle): wrong day, free-coin loop, missing UI (review 5, 2026-12-03) · Severity: HIGH · Status: DONE (cfb0855) — incomplete; finished by R10

Review of `125bae0` (F15). It was done before R8 and F17, out of order. The data and use-case structure are fine;
these parts are wrong or missing:
1. **Bug — wrong puzzle every day.** `LevelRepositoryImpl.getDailyLevel` hard-codes `startEpochDay = 20820L`, but
   2027-01-01 is epoch day **20819** (20820 is 2027-01-02). Every day would get tomorrow's puzzle, so the weekday
   sizes are shifted (Saturday's mixer board would appear on Friday). Fix: read the pack's `startDate` and use
   `LocalDate.parse(startDate).toEpochDays()`; no magic number. Keep the `floorMod` wrap. **Test** in `:data`
   (`LevelRepositoryImplTest`, real bundled `daily.json` or a small JSON with `startDate`): epoch day of
   2027-01-01 → `daily_0001`; 2027-01-02 → `daily_0002`; for 10 dates across 2027–2028 the returned level's
   `date` equals the requested date (map `LevelDto.date` into `Level.date: String?`). Fix the fake in
   `GetDailyPuzzleUseCaseTest` the same way (no 20820).
2. **Bug — free coins.** On the daily's level-complete screen "Next" goes to the next daily (`GetNextLevelUseCase`
   finds `number + 1` in the `daily` pack). The player can play every future puzzle and collect +30 coins on each.
   Fix: `GetNextLevelUseCase` returns `null` for `packId == "daily"`; the level-complete screen hides "Next" for
   the daily and shows **"Come back tomorrow!"** (F15 step 7). Also, only **today's** daily pays the
   +30 coins and updates the streak: the reward decision belongs in `:domain` (rule 3), so move it out of
   `GameplayViewModel` into a new `AwardDailyPuzzleUseCase(levelId)` that checks the id equals
   `GetDailyPuzzleUseCase().level.id` and that it was not completed before, then adds `DAILY_PUZZLE_COINS` and
   calls `UpdateStreakUseCase`; returns the coins paid (0 or 30). The ViewModel only calls it.
   **Tests:** today's daily first solve → +30 and streak updated; second solve same day → 0; another daily id →
   0 and streak unchanged; `GetNextLevelUseCase` returns null for a daily level.
3. **Missing UI (F15 steps 4 and 6).** `HomeScreen` does not use the new state at all.
   - Daily card subtitle: weekday and board size, e.g. **"Friday · 8×8"** (from today's date and the level's
     `rows`×`columns`; Saturday shows **"Saturday · 8×8 · Mix"**) — not the raw `"FRIDAY"` string. Show a ✓ and
     "Solved" when `isDailyPuzzleSolved`.
   - Streak: if today's daily is not solved, show **"Solve today's puzzle to keep your streak"** under the flame.
   - Home must refresh daily state and streak when the user returns from Gameplay (reload on resume / when the
     Home destination becomes visible again), so the ✓ appears right after solving.
4. **Streak shows a stale number.** The stored streak only changes on a daily win, so after missing days Home still
   shows the old count. Add a read-side rule in `:domain` (`GetUserStatsUseCase` or a small
   `GetCurrentStreakUseCase`): if the last daily solve was before yesterday, the current streak is 0. **Test:**
   last solve 2 days ago → 0; yesterday → stored value; today → stored value.
5. **Notification text (F15 step 6).** `NotificationWorker` still says "Don't forget to get your streak running,
   Play now!". Change to **"Today's Color Link puzzle is ready — keep your {n}-day streak!"**, or
   **"Today's Color Link puzzle is ready!"** when the streak is 0.
6. **Saturday puzzles need F17.** About one in seven daily puzzles has 2 mixers and cannot be solved until F17 is
   done. Do not try to work around this in R9; F17 comes next. (The `MixerDto` and the `LevelContentTest` mixer
   exceptions added in F15 stay; F17 replaces the test exceptions with the real mixer rules.)

### R8 — Hint treats a correct line drawn from the other end as wrong (review 4, 2026-12-03) · Severity: HIGH · Status: DONE (1fb9635) — part 3 finished by R10

Review of F14 (`60d7bdf`): pack list, pack unlocking, lock screen and the level-content test are correct.
1. **Bug — `GetHintUseCase`:** it compares `userPath.cells != solPath.cells` in order. A player may draw a line
   from either endpoint, so a correct line drawn from the other dot has its cells reversed and is reported as
   "wrong" (the hint is spent on a line that was already right, and Link IQ loses points). Compare direction-
   independently in all three places: a path matches if `cells == sol.cells || cells == sol.cells.reversed()`
   (put this in one private helper). **Tests** in `GetHintUseCaseTest`: `correctPathDrawnInReverseIsNotWrong`
   (all other colors uncompleted → hint is an uncompleted color, not the reversed one) and
   `reversedCorrectPathsOnFullBoardGiveNoHint` (every path completed and correct but some reversed → `null`).
2. **Clean-up:** `tools/levelgen/levelgen.log` was committed again in F14 — `git rm tools/levelgen/levelgen.log`
   and add `tools/levelgen/*.log` to `.gitignore`.
3. **Architecture (small):** the pack-unlock rule (`PACK_UNLOCK_THRESHOLD`, "previous pack has ≥ 15 completed")
   lives in `LevelRepositoryImpl.getPacks()` in `:data`. Business rules belong in `:domain` (AGENTS.md): move it
   into a new `GetPacksWithUnlockStateUseCase` (`LevelRepository.getPacks()` returns packs without `isUnlocked`
   logic, the use case adds it using `ProgressRepository`). Keep behaviour and the lock screen unchanged; move the
   existing tests accordingly and add one use-case test (14 completed → locked, 15 → unlocked, first pack always
   unlocked).

### R7 — Leftovers from R5 and R6 (review 3, 2026-12-03) · Severity: MEDIUM · Status: DONE (44f1dc3)

Review of `de0205b` (R5) and `ffbcc1f` (R6): the code changes are correct and all tests pass, but two required
parts were not done.
1. **R5 ViewModel tests (missing).** In `GameplayViewModelTest` (use `vmTest`; never `advanceUntilIdle()`):
   - `redrawingAColorRemovesItsOldPath`: on the 2×2 test level, complete red; `StartPath` on red's first dot →
     `paths` contains no red path and `activePath` is red; `DragTo` red's other dot → exactly one red path,
     completed.
   - `resumingAnIncompletePathKeepsOnePath`: add a 3×3 test level to the fakes (red `(0,0)`–`(0,2)`, blue
     `(1,0)`–`(1,2)`, green `(2,0)`–`(2,2)`); `StartPath (0,0)`, `DragTo (0,1)`, `EndPath` (incomplete);
     `StartPath (0,1)` (resume), `DragTo (0,2)` → exactly one red path, completed.
2. **R6 step 4 (iOS default, missing):** in `iosMain`, on first launch only (no stored `color_blind_mode` value
   yet), if `UIAccessibilityShouldDifferentiateWithoutColor()` is true, store `colorBlindMode = true`. Put the
   check behind a small `expect`/`actual` (Android `actual` returns false) or in the iOS platform module — keep it
   out of `commonMain` UI code.
3. **Small:** `GameBoard` draws glyphs with a hard-coded `Color(0xFF0B1326)`; use the theme's background token
   (`ColorLinkTheme.colors.background`) at 85 % alpha instead.

### R1 — "Replay" after a win keeps the old moves, time and hints · Severity: HIGH · Status: DONE (0fdc491)

`GameplayIntent.LevelCompleteReplayClicked` calls `restart()`, which (correctly for Restart, per F6) keeps
`moveCount`, `timeSeconds` and `hintsUsed`. Replay must start a fresh attempt: change it to reload the current
level (`loadLevel(state.value.level!!.id)`), which resets everything. **Test:** complete a level, send
`LevelCompleteReplayClicked` → `moveCount == 0`, `timeSeconds == 0`, `hintsUsed == 0`, `isCompleted == false`,
`linkIqDelta == null`, `coinsAwarded == 0`.

### R2 — Win handling is not ordered: pack bonus can be missed, input stays open · Severity: HIGH · Status: DONE (935ffb8)

In `GameplayViewModel.checkWin`, `isCompleted` is only set after several suspending calls, and `saveProgress()`
starts a **separate** coroutine, so `AwardPackBonusUseCase` can run before the level is saved and the pack bonus
for a pack's last level is missed.
1. When the level is won, first (synchronously) `stopTimer()` and set `isCompleted = true` plus the star results.
2. Then, in one coroutine and in this order: `UpdateLinkIqUseCase` → `AwardLevelCoinsUseCase` →
   `saveLevelProgressUseCase(...)` **called directly and awaited** (delete the inner `launchSafely` in
   `saveProgress`) → `AwardPackBonusUseCase` → update state (coins, pack bonus, Link IQ, best moves) → emit
   `ShowLevelComplete` and `PlayWinAnimation`.
**Tests:** completing the last uncompleted level of a pack awards the pack bonus (fakes); after the win,
`StartPath`/`DragTo` change nothing.

### R3 — Buying a hint spends coins but can reopen the dialog instead of showing the hint · Severity: HIGH · Status: DONE (7924b8b)

`buyHint()` calls `useHint()` right after the purchase, but `useHint()` checks `state.hintCount`, which is updated
later by the user-stats collector — so it can still be `0` and the buy dialog opens again.
Split out `private suspend fun consumeAndShowHint(level, suggestion)` (calls `UseHintUseCase`, sets `hintPath`,
`hintsUsed + 1`, updates the live score). `useHint()` keeps the `hintCount == 0 → dialog` check; `buyHint()`
computes the suggestion first (if `null`: show "No hint available" and **do not** buy), then buys, then calls
`consumeAndShowHint` directly. **Test:** 0 hints and 50 coins → `BuyHintClicked` → coins 0, hints 0, `hintPath`
set, dialog closed, `hintsUsed == 1`.

### R4 — Remove unrequested features · Severity: MEDIUM · Status: DONE (b6fd4bc)

Decisions (2026-12-02): the game is dark-only (`docs/design-system.md`) and the new palette (F16) is checked only
against the dark background; skins were not part of the economy design (D5) and would conflict with F16/F18.
1. **Remove the light theme**: delete the theme-mode option from Settings UI, the light color scheme from
   `ColorLinkColors`/`ColorLinkTheme`, and always use the dark scheme. Keep the `ThemeMode` field in `Settings`
   only if removing it breaks stored data; default `Dark`.
2. **Remove dot skins and board themes**: delete `SkinTheme.kt`, `BuySkinUseCase`, `BuyBoardThemeUseCase`, their
   tests, Koin registrations, repository methods/keys, Settings UI and the skin-specific drawing in `DotNode` /
   `GameBoard` (restore the standard dot/board drawing). Coins stay for hints only.
3. **Keep** sound effects and haptics (they respect the Sound/Haptics settings); they are placeholders.
4. **Keep** the stop-gap Daily Puzzle (`GetDailyPuzzleLevelUseCase`) until F15 replaces it — F15 must delete it.
Run the verify command; all remaining tests must pass.

---

## 2. Issues to fix

Status values: `READY` · `NEEDS DECISION` (do not implement) · `NEEDS SETUP` (developer must act first; do not
implement) · `COVERED BY Fx` (do not implement separately) · `VERIFY ONLY`.

### F1 — Orange and Pink dots are rendered and validated as Blue · Severity: CRITICAL · Status: DONE (37d8b31)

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

### F2 — Add a level-content validation test · Severity: HIGH · Status: DONE (f19bd74)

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

### F3 — "Next level" and Home "Play" open the wrong level · Severity: HIGH · Status: DONE (913dab4)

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

### F4 — Hints: wrong count, consumed for nothing, and "correct" alternative paths get hinted · Severity: MEDIUM · Status: DONE (211ed38)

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

### F5 — Settings top bar shows fake numbers · Severity: LOW · Status: DONE (b116e6d)

**Problem.** `SettingsScreen` passes hard-coded `coins = 1250, hints = 10` to the top bar.

**Steps.** Add `hints` and `coins` to `SettingsState`; `SettingsViewModel` observes `GetUserStatsUseCase` the same way
`LevelSelectionViewModel` does; `SettingsScreen` reads them from state. Previews may keep sample values.

---

### F6 — Stars are always 3; replace with moves + time stars · Severity: HIGH · Status: DONE (8d26531)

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
3. `pairs = level.dots.filter { it.kind == DotKind.Endpoint }.map { it.color }.distinct().size` (before F17 every
   dot is an Endpoint, so `kind` can be added then; until then use all dots). **Wasted moves** = `max(0, moveCount - pairs)`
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

### F8 — "Daily Puzzle" button does nothing · Severity: MEDIUM · Status: COVERED BY F15

`AppNavHost` has an empty `onNavigateToDailyPuzzle` lambda. Built properly in F15 — do not implement separately.

---

### F9 — Gameplay timer keeps running while the app is in the background · Severity: HIGH · Status: DONE (b35d144)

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

### F10 — No feedback when all pairs are connected but boxes are still empty · Severity: HIGH · Status: DONE (2db1558)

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

### F11 — Link IQ gauge · Type: FEATURE · Status: DONE (64ef816)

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

### F12 — Offline coin & hint economy · Type: FEATURE · Status: DONE (839d08b)

**What it is (D5, decided 2026-12-02).** Coins are earned only by playing well; coins buy hints. Everything works
offline. Ads and purchases come later as a separate phase (M1, right after this item), on top of this.

**Domain (`:domain`).**
1. `model/Economy.kt` — one place for all tuning values:
   ```kotlin
   object Economy {
       const val STARTING_HINTS = 5
       const val LEVEL_COMPLETE_COINS = 10      // first completion only
       const val COINS_PER_NEW_STAR = 5         // for each star above the previous best
       const val PACK_BONUS_COINS = 50          // once per pack, when every level in it is completed
       const val HINT_PRICE_COINS = 50
       const val DAILY_FREE_HINTS = 1           // claimable once per calendar day
       const val STREAK_MILESTONE_DAYS = 7
       const val STREAK_MILESTONE_COINS = 100   // every 7th consecutive day
   }
   ```
2. `UserStatsRepository`: add atomic helpers (each a single DataStore `edit {}` in `:data`):
   `suspend fun addCoins(delta: Int)`, `suspend fun addHints(delta: Int)`,
   `suspend fun spendCoins(amount: Int): Boolean` (returns `false` and changes nothing if balance is too low).
   Add to `UserStats`: `lastDailyHintEpochDay: Long? = null`, `claimedPackBonuses: Set<String> = emptySet()`
   (DataStore keys `user_last_daily_hint_day` (long), `user_claimed_pack_bonuses` (string set)).
   Default hints stay `Economy.STARTING_HINTS`.
3. `usecase/AwardLevelCoinsUseCase.kt` (`UserStatsRepository`, `ProgressRepository`) →
   `suspend operator fun invoke(levelId: String, stars: Int): Int` (coins awarded):
   `previous = getLevelProgress(levelId)`; `base = if (previous?.isCompleted == true) 0 else LEVEL_COMPLETE_COINS`;
   `starCoins = COINS_PER_NEW_STAR * max(0, stars - (previous?.stars ?: 0))`; `addCoins(base + starCoins)`.
   **Call before `SaveLevelProgressUseCase`** (same as `UpdateLinkIqUseCase`).
4. `usecase/AwardPackBonusUseCase.kt` (`LevelRepository`, `ProgressRepository`, `UserStatsRepository`) →
   `suspend operator fun invoke(packId: String): Int`: **after** progress is saved, if every level of `packId` is
   completed and `packId !in claimedPackBonuses` → add `PACK_BONUS_COINS`, record the pack id, return 50; else 0.
5. `usecase/BuyHintUseCase.kt` → `suspend operator fun invoke(): Boolean`: if `spendCoins(HINT_PRICE_COINS)` then
   `addHints(1)` and return `true`.
6. `usecase/ClaimDailyHintUseCase.kt` (`UserStatsRepository`, `Clock`, `TimeZone`) →
   `isAvailable(): Flow<Boolean>` and `suspend operator fun invoke(): Boolean`: if today's local epoch day ≠
   `lastDailyHintEpochDay` → `addHints(DAILY_FREE_HINTS)`, store today, return `true`.
7. `UpdateStreakUseCase`: when the streak increments to a multiple of `STREAK_MILESTONE_DAYS`, also
   `addCoins(STREAK_MILESTONE_COINS)`. Return the milestone coins awarded (0 if none) so Home can show it.
8. Register all new use cases in `DomainModule`.

**Gameplay (`:app`).**
9. On win, in this order: compute stars (F6) → `UpdateLinkIqUseCase` (F11) → `AwardLevelCoinsUseCase` →
   `SaveLevelProgressUseCase` → `AwardPackBonusUseCase`. Store `coinsAwarded` and `packBonusAwarded` in state.
10. Level-complete UI: show **"+25 coins"**, and if `packBonusAwarded > 0` a highlighted line
    **"Pack complete! +50 coins"**.
11. Hint button when `hintCount == 0`: open a small glass dialog (state `showBuyHintDialog`, not an event):
    **"Out of hints. Get one for 50 coins?"** with *Buy* and *Cancel*. If coins < 50, *Buy* is disabled and the text
    reads **"Solve levels and earn stars to get coins."** After a successful buy, continue straight into the hint
    (F4 flow).

**Home (`:app`).**
12. If `ClaimDailyHintUseCase.isAvailable()` is true, show a "Daily gift — 1 free hint" card with a *Claim* button.
    After claiming, the card disappears until tomorrow.
13. When the streak milestone pays out, show a one-time message **"7-day streak! +100 coins"** (event).

**Tests (`commonTest`, fakes).** First completion with 3★ → 25 coins; replay 1★ → 3★ → 10 coins; replay with
no new stars → 0; pack bonus paid once only; `BuyHintUseCase` fails with 49 coins and changes nothing, succeeds
with 50 (coins −50, hints +1); daily hint claimable once per local day and again the next day; streak day 7 pays
100 coins, day 8 pays 0.

---

### M1 — Ads & in-app purchases · Type: MONETIZATION · Status: NEEDS SETUP (developer)

**Decided direction (D5, 2026-12-02); do not implement until the developer completes the setup checklist and
changes this status.** Builds on F12.

- **Rewarded ads (opt-in only):** (a) "Watch an ad → +1 hint" in the out-of-hints dialog; (b) "Watch an ad →
  double coins" on the level-complete screen. Max 10 rewarded ads per day.
- **Interstitials:** only *between* levels, never during play; at most 1 every 4 completed levels and 3 minutes;
  none during a player's first 10 completed levels; never for players who bought anything.
- **In-app purchases (Google Play Billing; StoreKit on iOS):** *Remove Ads* (one-time, ~$3.99 — removes
  interstitials; rewarded ads stay available as an option); hint packs 5 / 20 / 100 (~$0.99 / $2.99 / $9.99,
  Play local pricing). All level packs stay free at launch.
- **Offline rule:** gameplay never waits for an ad. With no network, ad buttons are hidden and nothing breaks.
- **Architecture:** ad/billing SDKs live behind interfaces in `:domain` (`AdService`, `BillingService`) with
  platform implementations in `androidMain`/`iosMain`; `AGENTS.md`'s "no networking" rule gets an explicit
  exception for these two SDKs only.

**Developer setup checklist (🧑 before M1 can be READY):** AdMob account + ad unit IDs; Play Console in-app
products; privacy policy URL; consent (Google UMP) for EEA/UK users; Play "Data safety" form; choose Play target
audience (recommended 13+, so the app is not in the Families program and its stricter ad rules).

---

### F16 — Expand to 10 dot colors · Type: FEATURE · Status: DONE (9335c4e)

**Why (D8a).** Unique-solution levels on bigger boards need ~10 pairs (prototype, F13); the game has 8 colors.

**Steps.** Same pattern as F1:
1. `DotColor`: add `White` and `Brown` → 10 values.
2. **Replace all 10 game colors** with the palette decided in D8 (2026-12-02):

   | Color | Hex | | Color | Hex |
   |---|---|---|---|---|
   | Red | `#FD1E16` | | Blue | `#5172FA` |
   | Orange | `#FC982C` | | Purple | `#B57CE7` |
   | Yellow | `#FEDC34` | | Pink | `#F952B5` |
   | Green | `#70CC75` | | White | `#F2F3F7` |
   | Cyan | `#50DFFC` | | Brown | `#9B765B` |

   Add `gameWhite`, `gameBrown` to `ColorLinkColors`, set all ten values, map them in `DotColor.toComposeColor`.
   Mapper accepts `WHITE` / `BROWN`. Glow = same color at alpha 0.55.
3. `docs/design-system.md` gameplay color table: replace with the 10 rows above and add: "Palette chosen with
   `docs/prototypes/palette_check.py` (minimum OKLab distance under normal, protan, deutan and tritan simulation;
   contrast ≥ 4.5:1 on `#0B1326`). Re-run the script before changing any game color." Remove the sentence saying the
   first four colors match the refined design.
4. Every pair also has a `shape` in JSON (CIRCLE, SQUARE, DIAMOND, TRIANGLE, STAR, HEXAGON, PLUS, HEART, RING,
   CROSS — one per color, fixed mapping in the generator). Add `shape` to `DotPairDto` (optional, default `null`),
   map to a new domain enum `DotShape`, store on `Dot`. **Do not draw shapes yet** (D3).

---

### F13 — Level generator tool (unique-solution levels) · Type: FEATURE · Status: DONE — replaced by tools/levelgen/levelgen.py (Python + SAT)

**Why (D1, decided 2026-12-02).** Current levels are mostly stripes, and most have several solutions, which breaks
hints and makes Link IQ unfair. Generated levels with **exactly one solution** fix this and give endless content.

**Reference.** `docs/prototypes/levelgen_prototype.py` is a working Python prototype of the algorithm (read its
header). Port the algorithm to Kotlin; do not run Python in the build.

**Module.** New JVM-only Gradle module `:tools:levelgen` (Kotlin JVM + `application` plugin), included in
`settings.gradle.kts`. It is a developer tool, **not shipped** in the app; `AGENTS.md` gets one line: "`:tools:levelgen`
is an offline developer tool, allowed as an exception to the 4-module rule". It must **not** depend on `:domain`
(that module has no JVM target); use its own small model classes. Use `kotlinx.serialization` from the version
catalog for JSON output. No other libraries.

**Algorithm (`Generator.kt`).** All randomness from a `kotlin.random.Random(seed)` passed in, so output is
reproducible.
1. *Hamiltonian path:* boustrophedon over the grid, then `rows * cols * 20` backbite moves: with 50 % probability
   reverse the path; take the last cell, pick a random orthogonal neighbour `q`; if `q` is the second-to-last cell,
   skip; else reverse the part of the path after `q`.
2. *Cut* the path into segments of random length 2 or 3 (append a final 1-cell leftover to the previous segment).
3. *Merge:* repeatedly pick two random segments; if an endpoint of one is orthogonally adjacent to an endpoint of the
   other, join them (try both orientations). Accept the join only if the joined path is **shortcut-free** (no two
   non-consecutive cells of the path are orthogonally adjacent). Stop when the segment count equals the target pair
   count, or after 400 consecutive failed attempts.
4. *Reject* the candidate if the count ≠ target or any path is shorter than `MIN_PATH_LEN` (3 on 5×5, else 4).
5. *Uniqueness:* run the solver with `limit = 2` and a time limit of 3 s. Keep the candidate only if it finds exactly
   1 solution without timing out. Otherwise try a new candidate (max 5 000 candidates per level, then fail loudly).

**Solver (`Solver.kt`).** Counts solutions up to `limit`; also returns `nodes` (search steps). Must include:
- Colour-by-colour DFS from each pair's start, ordering pairs shortest-path-first.
- **Most-constrained first:** when extending, if any empty cell or head has exactly one legal option, take it first.
- **Dead-cell pruning:** every empty cell needs ≥ 2 neighbours that are empty or an open path head/unconnected
  endpoint.
- **Reachability pruning:** every unconnected pair's head must still reach its endpoint through empty cells (BFS).
- **Stranded-region pruning:** every connected region of empty cells must touch at least one unconnected pair whose
  head *and* endpoint can both reach it.
- Full-board check at the end (all cells covered).
Unit tests: the prototype's 7×7 example has exactly 1 solution; a 3×3 with two pairs and a known double solution
returns 2; an unsolvable board returns 0.

**Difficulty rating** (written into JSON as `difficultyRating`, used by Link IQ, F11):
`70 + 3 * pairs + (rows * cols) / 5 + min(20, (4 * log2(1 + nodes / (rows * cols)))).toInt()`.
Within a pack, sort levels by `difficultyRating` ascending, then number them 1..N.

**Output.** One JSON file per pack, same schema as today with `"schemaVersion": 2`: `packId`, `title`,
`description`, `levels[]` with `id` (`"{packId}_{NNN}"`), `number`, `difficulty` (pack tier name), `gridSize`,
`pairs[]` (`id`, `color`, `shape`, `start`, `end`), `solution[]` (`pairId`, `path`), `difficultyRating`.
No `starRules`. Colors are assigned to pairs in a shuffled order from the 10 colors (F16), shapes by fixed mapping.

**CLI.** `./gradlew :tools:levelgen:run --args="packs --out <dir>"` writes all packs (F14) and
`--args="daily --out <dir>"` writes the daily file (F15). Fixed seed per pack/daily so re-running gives identical
files. Also `--args="verify --in <dir>"`: re-checks every level in a folder has exactly one solution and prints
a report.

---

### F14 — Replace the level packs and add pack unlocking · Type: FEATURE · Status: DONE (60d7bdf)

**Decision (D7, 2026-12-02).** Square boards, max 10×10 (bigger is hard to play on phones). Six packs of 30:

| Pack id | Title | Board | Pairs | Seed |
|---|---|---|---|---|
| `warmup` | Warm-up | 5×5 | 4–5 | 1001 |
| `easy` | Easy | 6×6 | 5–7 | 1002 |
| `medium` | Medium | 7×7 | 7–9 | 1003 |
| `hard` | Hard | 8×8 | 9–10 | 1004 |
| `expert` | Expert | 9×9 | 9–10 | 1005 |
| `master` | Master | 10×10 | 10 | 1006 |

**Steps.**
1. Generate the six files with F13 into `data/src/commonMain/composeResources/files/levels/` and **delete** the old
   `classic.json`, `easy.json`, `medium.json`, `hard.json` (the app is unreleased; old progress ids are simply ignored).
   Run `verify` on the folder — all levels must report exactly one solution.
   If the generator cannot produce a pack within its limits, stop and report — do not lower the pair counts or
   relax the uniqueness rule.
2. `LevelRepositoryImpl` pack list → `listOf("warmup", "easy", "medium", "hard", "expert", "master")`.
3. **Pack unlocking:** each pack JSON has `"unlockAfter": "<packId>"` (absent for `warmup`). A pack is unlocked
   if it has no `unlockAfter` or that pack has at least `PACK_UNLOCK_THRESHOLD = 15` completed levels. Values:
   easy←warmup, medium←easy, hard←medium, expert←hard, master←expert (F17 adds mixlab←easy). Add optional
   `unlockAfter` to `LevelPackDto` and a domain `LevelPack(id, title, unlockAfter)` returned by a new
   `LevelRepository.getPacks()` (ordered). Add `isUnlocked` per pack to the level-selection state; locked pack
   tabs show a lock and "Complete 15 levels in {previous pack} to unlock". Within a pack, the existing
   one-after-another unlock stays. `GetContinueLevelUseCase` (F3) skips locked packs.
4. `GetHintUseCase` (F4) — now that solutions are unique, change the order: (1) a **completed** player path that
   differs from the solution is definitely wrong → hint that color first; (2) otherwise the first uncompleted color.
5. Update F2's `LevelContentTest` expectations for the new packs (6 files, up to 10 colors, `difficultyRating`
   present).

---

### F15 — Daily Puzzle · Type: FEATURE · Status: DONE (125bae0) — incomplete; finished by R9

**Decision (D6, 2026-12-02).** One puzzle per day, the same for every player, **fully offline**: 730 daily puzzles
(two years) are generated by F13 and bundled; the day picks the puzzle.

**Steps.**
1. **Level data is already DONE (by Claude, 2026-12-03) — do not generate or edit it.** First step of F15:
   `git mv tools/levelgen/pending/daily.json data/src/commonMain/composeResources/files/levels/daily.json`
   (it was parked there so `LevelContentTest` stays green until mixers exist). The file holds 730 verified puzzles (each has exactly one
   solution, checked by SAT; no duplicates): `packId "daily"`, `"startDate": "2027-01-01"`, ids
   `daily_0001…daily_0730`, and each level has an extra `"date"` field (`"2027-01-01"`, …). Boards by weekday:
   Mon/Tue 6×6, Wed/Thu 7×7, Fri 8×8, **Sat 8×8 with 2 mixers and 8 links (F17)**, Sun 9×9. The file is compact
   JSON (1.5 MB, one line). Regenerating with `python3 tools/levelgen/daily.py` writes straight into the levels folder (needs `pip install python-sat`).
   App work for this step: add optional `startDate: String? = null` to `LevelPackDto` and optional
   `date: String? = null` to `LevelDto`. **F15 needs F17's mixer support first** (Saturday puzzles have mixers).
2. `LevelRepository`: `suspend fun getDailyLevel(epochDay: Long): Level` → index
   `floorMod(epochDay - startEpochDay, levels.size)`. `getLevel(id)` must also find `daily_*` ids. The daily pack is
   **not** in `getPackIds()` (not shown in level selection, not used by Continue).
3. New `GetDailyPuzzleUseCase` (`LevelRepository`, `ProgressRepository`, `Clock`, `TimeZone`) → today's level and
   whether it is already solved. **Delete the stop-gap `GetDailyPuzzleLevelUseCase`** (and its test) and switch
   Home/navigation to the new one.
4. Navigation: implement `onNavigateToDailyPuzzle` → open Gameplay with today's daily level id. Home's Daily card
   shows weekday difficulty ("Friday · 8×8") and a ✓ when solved today.
5. **Rewards:** first solve of today's daily → `DAILY_PUZZLE_COINS = 30` (add to `Economy`) in addition to F12's
   normal level coins; it counts for Link IQ like any first completion.
6. **Streak = consecutive days with the Daily Puzzle solved** (replaces "days the app was opened"). Move the
   `UpdateStreakUseCase` call from Home start to the daily win; F12's 7-day milestone coins still apply. Home shows
   the streak flame with the count; if today's daily is not yet solved, show "Solve today's puzzle to keep your
   streak". The daily reminder notification text becomes "Today's Color Link puzzle is ready — keep your
   {n}-day streak!"
7. "Next" on the daily's level-complete screen is hidden (no next daily); show "Come back tomorrow!".

**Tests.** Day index wraps correctly (before start date and after 730 days); same date → same puzzle; daily coins
paid once per day; streak increments only on consecutive days with a daily solved and resets after a missed day.

---

### F20 — Drawing through another path cuts it · Type: GAMEPLAY · Status: DONE (ca8b13b)

**Decision (D10, 2026-12-02).** Follow the genre convention: drawing into another color's path **cuts** that path
instead of being blocked. The cut path is restored if the player backtracks out of it during the same drag.

**Steps.**
1. `GameplayValidator.validateMove`: entering a cell occupied by a *different* color's path (not a dot, not a mixer)
   is now `Valid`. Still invalid: other-color dots, mixers that don't accept the color (F17), blocked cells,
   out of bounds, non-adjacent.
2. New `:domain → usecase/ApplyCutsUseCase.kt`:
   `operator fun invoke(pathsAtStrokeStart: List<ColorPath>, active: ColorPath): List<ColorPath>` → drop any path of
   the active color; for every path of another color, keep `cells.takeWhile { it !in active.cells }`; if anything was removed, set `isCompleted = false`.
   Paths are always cut from their first cell (the dot side is kept).
3. `GameplayViewModel`: at `StartPath` store `pathsAtStrokeStart` = the paths **after** `StartPathUseCase` ran
   (they no longer contain the active color; *not* the undo snapshot — corrected 2026-12-03, see R5). After
   every `DragTo`, set `paths = applyCuts(pathsAtStrokeStart, activePath)` — so backtracking automatically restores
   the other path. On `EndPath`, the result is committed.
4. A cut does not count as a move for the cut color (F6); redrawing it later does.
5. `docs/gameplay-rules.md`: replace "A path cannot overlap a different color path / cannot cross another path" with
   the cutting rule above (paths still never overlap in the final state).

**Tests.** Drawing red through blue's path cuts blue at that cell and marks it incomplete; backtracking in the same
drag restores blue fully (including `isCompleted`); undo after the stroke restores blue; entering another color's
dot is still invalid.

---

### F18 — Color-blind mode (shapes on dots) · Type: ACCESSIBILITY · Status: DONE (422a7a4) — partly; finished by R6

**Decision (D3, 2026-12-02).** Red-green color deficiency affects about 8 % of men of European ancestry (4–6.5 % of
Chinese/Japanese men), and even the new palette can't keep 10 colors apart for everyone. Flow Free lists
"Differentiate Without Color Alone" support, so this is table stakes.

**Steps.**
1. `Settings`: add `colorBlindMode: Boolean = false` (DataStore key `color_blind_mode`); toggle in Settings under
   Gameplay: **"Color-blind mode — show a symbol on every dot"**.
2. Onboarding: add one step with a single toggle card **"Some colors look alike to me"** that sets the same
   setting (default off, skippable).
3. `:core → ui/components/ShapeGlyph.kt`: draws each `DotShape` (CIRCLE, SQUARE, DIAMOND, TRIANGLE, STAR, HEXAGON,
   PLUS, HEART, RING, CROSS) as a Compose `Path` in a given size and color. No images, no icon fonts.
4. When `colorBlindMode` is on: every endpoint dot shows its glyph centered (dark `#0B1326` at 85 % alpha, ~45 % of
   the dot diameter); the head of the path being drawn shows the same glyph; the hint overlay shows it on its first
   cell; mixers (F17) show their two input glyphs.
5. iOS only (`iosMain`): if the system setting *Differentiate Without Color* is on at first launch, default
   `colorBlindMode` to `true`.

**Tests.** Settings round-trip; every `DotShape` value has a glyph (exhaustive `when`).

---

### F17 — Color Mixers & the "Mix Lab" pack (signature mechanic) · Type: FEATURE · Status: DONE (92a85b6) — incomplete; finished by R11

**Decision (D2, 2026-12-02).** The game's own mechanic: **two colored lines meet in a mixer and blend into a new
color.** It fits the name, looks great in screenshots, and isn't in the Flow Free family (which already owns
Bridges, Hexes, Warps and Shapes).

**Rules.**
- Fixed mix table: Red + Blue → **Purple**; Red + Yellow → **Orange**; Blue + Yellow → **Green**;
  Red + White → **Pink**; Blue + White → **Cyan**.
- A **mixer** sits in one cell and is drawn as a ring in its *output* color with two small pips in its *input*
  colors. For each mixer, the level has exactly one endpoint dot of each input color, and each of those paths runs
  from its dot **into the mixer**. Input colors are used nowhere else in the level; the output color is not used by
  any normal pair in the level.
- At most 2 mixers per level (possible combinations without reusing inputs: {Red+Yellow, Blue+White} or
  {Blue+Yellow, Red+White}, or any single mixer).
- Paths start only from endpoint dots (or resume from a path tip); touching a mixer does nothing. A path entering a
  mixer that accepts its color completes; any other color is invalid there. Paths never pass *through* a mixer.
- When both inputs are connected the mixer fills with the output color (short bloom animation + light haptic). If
  an input is cut (F20) or undone, the mixer empties again.
- Win: every path complete, every mixer receives both inputs, board full (the mixer cell counts as covered).

**Data (`:domain`, `:data`).**
1. `Dot`: add `kind: DotKind = DotKind.Endpoint` (`Endpoint`, `Mixer`) and `inputs: Set<DotColor> = emptySet()`.
   For a mixer, `color` = output color.
2. JSON: level gets optional `"mixers": [{ "id", "output", "inputs": [..2..], "position" }]`. Input colors appear in
   `pairs` as usual with `end` = the mixer position; the mapper creates only the `start` endpoint dot for such pairs
   plus one `Mixer` dot per mixer. Solutions are unchanged (`pairId` → path from dot into the mixer).
3. `GameplayValidator`: target check — a cell completes color X if it is X's other endpoint dot **or** a mixer
   whose `inputs` contain X; `allPairsConnected` = every endpoint dot's color has a completed path.
   `emptyCells` (F10) never reports mixer cells as empty.
4. F2 `LevelContentTest`: each color has either 2 endpoint dots, or 1 endpoint dot + exactly one mixer listing it;
   mixer outputs match the mix table; output colors unused by pairs.

**Level data — already DONE (by Claude, 2026-12-03). Do not implement steps 5–9; they only document how the data
was made.** It is parked at `tools/levelgen/pending/mixlab.json`; as part of F17,
`git mv tools/levelgen/pending/mixlab.json data/src/commonMain/composeResources/files/levels/mixlab.json` **in the
same commit** as the step-4 `LevelContentTest` update (the current test rejects two pairs ending on one cell). It holds 30 verified levels (exactly one
solution each, checked by SAT and an independent solver; mixer rules checked). Final layout: levels 1–10 6×6 with
1 mixer (5–7 links), 11–15 7×7 with 1 mixer, 16–20 7×7 with 2 mixers, **21–30 8×8 with 2 mixers and 8 links**
(10 colors cannot fit more links with two mixers). Mixer ids are `mixer_1`, `mixer_2`; pair ids as in other packs.
Regenerating with `python3 tools/levelgen/mixlab.py` writes straight into the levels folder (code in `tools/levelgen/mixgen.py`).
5. *(done)* `mix` mode: for a target of `T` connections and `m` mixers, generate a normal candidate with `T - m` paths;
   then for each mixer pick a path of length ≥ 5 and an interior cell at least 2 cells from both ends; split the
   path there into two halves that both end in that cell; color the halves with the mixer's inputs.
6. *(done)* Solver: a mixer is a pre-occupied cell that is the target of both its input paths.
7. *(done)* Accept only if the level has exactly one solution **and** the mixer is essential: the same board with the two
   halves merged into one ordinary pair (no mixer) has ≥ 2 solutions. For levels 1–5 of Mix Lab the essential check
   may be skipped.
8. *(done)* Pack `mixlab` ("Mix Lab", seed 1007, `"unlockAfter": "easy"`): levels 1–10 6×6 with 1 mixer, 11–20 7×7 with 1–2
   mixers, 21–30 8×8 with 2 mixers; total paths per board as in F14. **App work still needed:** add `"mixlab"` to `PACK_IDS` in tab order
   warmup, easy, **mixlab**, medium, hard, expert, master; Mix Lab unlocks after Easy and does not gate Medium
   (Medium still unlocks from Easy).
9. *(done)* Regenerate `daily.json` after this item so Saturdays use mix puzzles (F15).

**UI.**
10. Draw mixers in `GameBoard` (ring + input pips; filled state with output color). First Mix Lab level shows a
    one-time coach mark: **"Mixers blend colors. Bring the red and blue lines together here to make purple."**
11. Home: a "New: Mix Lab" badge on the Levels tab until the pack is opened once.

**Tests.** Mapper creates mixer dots; red completes into a red/blue mixer, green is rejected; mixer fills only with
both inputs and empties when one is cut; win requires both inputs;
the bundled `mixlab.json` passes F2's content checks (all 30 levels).

---

### F19 — Rename the app and set a real application ID · Type: RELEASE · Status: NEEDS SETUP (developer)

**Decision (D13, 2026-12-02): rename before launch.** "Color Link" is used by many existing connect-the-dots apps
(several on both stores), so it can't be found in search and can't be protected. Also the application ID
`com.example.colorlink` can't be published — Google Play does not accept `com.example` package names.

**Developer first (🧑):** choose the final name — working recommendation **"Mixwire"** (store title
"Mixwire: Color Mix Puzzle"; no existing puzzle app found under that name in a quick search, 2026-12-02) — then do a
trademark search (USPTO/WIPO + Pakistan IPO), check both stores and the domain, and pick the application ID
(e.g. `com.<yourdomain>.mixwire`). Never use "Flow" anywhere user-facing (trademark of Big Duck Games).

**Agent, once READY:** update `applicationId` (keep Kotlin `namespace`/packages unchanged), Android `app_name`, iOS
display name, splash/onboarding/Home titles, notification text, `AGENTS.md` and docs titles; rename drawable
`flow_logo` → `app_logo`. Keep `"Link IQ"` as is unless told otherwise.

---

### V1–V3 — Already fixed by the KMP migration · Status: VERIFY ONLY

Confirm these are in place; do not re-implement:
- **V1** (KMP X6): streak uses calendar days, not elapsed 24h.
- **V2** (KMP X7): `LevelRepositoryImpl` caches parsed packs in memory.
- **V3** (KMP X8): `SaveLevelProgressUseCase` never lowers stored stars or best moves.

---

## 2b. UI redesign — "Neon Glass, matured" (D14, 2026-12-04)

**Source of truth:** the four mockups in `docs/design/neon-glass/` (`Home-N.dc.html`, `Gameplay-N.dc.html`,
`Levels-N.dc.html`, `Complete-N.dc.html`; open them in a text editor — every size, color and radius is in the
inline `style=""` attributes). This section turns them into Compose. When this text and a mockup disagree, this
text wins. Keep all behaviour, state, intents and tests as they are unless an item says otherwise — this is a
visual redesign.

**Units.** Mockups are drawn on a 390 px wide phone. Add to `ScalableUnits.kt`:
`@Composable fun Int.mdp(): Dp = (this * LocalUiScale.current * 300f / 390f).dp` (and `Float.mdp()`, `Int.msp()`,
`Float.msp()` the same way for `TextUnit`). **Every number in §2b is mockup px: write it as `n.mdp()` / `n.msp()`.**
Do not mix with `sdp()` in redesigned code.

**Shared values** (used by every item below; put them in `:core → ui/theme/NeonGlass.kt` as named constants):

| Token | Value |
|---|---|
| `Ground` | `#060A18` (screen background under the aurora) |
| `TextStrong` / `Text` / `TextMuted` / `TextFaint` | `#FFFFFF` / `#E8ECFA` / `#A3ACC9` / `#8E97B5` |
| `AccentGradient` (primary buttons, progress) | vertical `#8FB2FF → #4D7CFF`; text on it `#061033`; glow shadow `#4D7CFF` 45 % |
| `Lavender` (pack overlines, NEW badge) | `#CDB8FF` |
| `Positive` (score, IQ gain, done ticks) | `#8FEA9A` |
| `Gold` (coins, stars) | `#FEDC34` |
| `HintGradient` | radial `#B9F4FF` (at 35 %, 28 %) → `#50DFFC` 45 % → `#1593B5`; icon `#052B36` |
| `WellColor` (board cells) | `#030614` at 55 % |
| `Label` text style | Inter SemiBold 11, letter-spacing 1.4, UPPERCASE, `TextMuted` |
| `Number` text style | Space Grotesk Bold, `fontFeatureSettings = "tnum"` |

---

### U1 — Glass foundation: fonts, Haze, aurora background, GlassSurface · Type: UI · Status: DONE (55868ae)

1. **Fonts.** The TTFs are already in `core/src/commonMain/composeResources/font/` (Space Grotesk 500/600/700,
   Inter 400/500/600/700; licenses in `docs/licenses/`). In `core/build.gradle.kts` add
   `compose.resources { publicResClass = true; packageOfResClass = "com.example.colorlink.core.resources" }`.
   In `ColorLinkTypography.kt` delete the `Quicksand = FontFamily.Default` stub; add `@Composable fun spaceGrotesk()`
   and `fun inter()` built with `Font(Res.font.…, FontWeight.…)`. Remap the type scale (sizes in `msp`):
   `displayLg` Space Grotesk Bold 36/40 (-0.5 tracking) · `headlineLg` SG Bold 26/30 · `headlineMd` SG Bold 21/26 ·
   `titleMd` (new) SG Bold 17/22 · `bodyLg` Inter Medium 15/22 · `bodyMd` Inter Regular 13.5/19 ·
   `labelLg` Inter SemiBold 13/17 · `labelSm` Inter SemiBold 11/14 (+1.4 tracking, used for `Label`) ·
   `number` (new) SG Bold with `tnum`, size given per use.
2. **Haze** (decided in D14: real backdrop blur needs it; this is the only new library allowed, an exception to §0 rule 5). Add
   `haze = "1.6.10"` and `haze = { module = "dev.chrisbanes.haze:haze", version.ref = "haze" }` to
   `libs.versions.toml`, `api(libs.haze)` in `:core` commonMain. 1.6.x is built for Compose Multiplatform 1.8 —
   **do not** use 1.7.x or 2.x (they need CMP 1.9+/1.11). If 1.6.10 does not resolve or compile, try 1.6.9, then
   1.6.0, and say which you used.
3. **`AuroraBackground`** (`:core → ui/components/AuroraBackground.kt`): `Box(Modifier.fillMaxSize()
   .background(Ground))` + one `Canvas` that draws, in mockup px relative to the screen:
   violet `#6A4BFF` α 0.50, circle Ø 400 centred at (70, 50) · cyan `#14B8E6` α 0.30, Ø 360 centred at
   (screenWidth − 20, 480) · pink `#F0407E` α 0.24, Ø 380 centred at (70, screenHeight − 50). Draw each as
   `Brush.radialGradient(color → transparent)` with radius = Ø × 0.75 (no `Modifier.blur` — it does nothing below
   Android 12). Then a dot grid: 1.2 px dots every 22 px, white α 0.07 at the top fading linearly to 0 at 65 % of
   the height. It takes `hazeState: HazeState` and applies `Modifier.hazeSource(hazeState)` to itself.
   Provide `val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }`.
4. **`GlassSurface`** (`:core → ui/components/GlassSurface.kt`), the one building block for every card, pill, dock
   and sheet: `GlassSurface(modifier, shape, strong: Boolean = false, onClick: (() -> Unit)? = null, content)`.
   Layers, in order: shadow (`Modifier.shadow(20.mdp(), shape, ambientColor = spotColor = #020512 α 0.75)`),
   `hazeEffect(LocalHazeState.current, style = HazeStyle(backgroundColor = Ground, tints = listOf(HazeTint(#0B1028 α 0.35)),
   blurRadius = 24.mdp(), noiseFactor = 0.04f))` (skip if no `HazeState`), then a sheen fill
   `Brush.linearGradient` at 160°: white α 0.11 (0.14 when `strong`) → α 0.05 at 45 % → α 0.03, then the edge:
   `border(1.mdp(), Brush.verticalGradient(white α 0.28 → white α 0.08), shape)`. Clickable surfaces get a
   pressed state (scale 0.98, 120 ms). Re-implement the existing `GlassCard` on top of `GlassSurface` (keep its
   signature; default radius 24, padding 16) so untouched screens improve too.
5. **Screen root.** `ColorLinkScaffold` becomes: `AuroraBackground` (hazeSource) behind, content on top, with
   `CompositionLocalProvider(LocalHazeState provides hazeState)`. Remove any solid backgrounds that would hide the
   aurora. Use `statusBarsPadding()` / `navigationBarsPadding()`; no fake status bar.
6. **Buttons.** Restyle `PrimaryGlowButton`: height 58, radius 20, `AccentGradient` fill, inner top highlight
   (1 px white α 0.55 line at the top), shadow 12/30 `#4D7CFF` α 0.45, label SG Bold 18 `#061033`, optional
   trailing icon. Add `GlassButton` (GlassSurface radius 18, height 50, icon 18 + Inter SemiBold 15, gap 8).
   Add `GlassIconButton` (44×44, radius 15) for back/pause.
7. **Currency pills.** Replace `ColorLinkStatBadge` look with a glass pill: height 34, radius full, padding 9 left /
   12 right, icon 17 (coin = two concentric circles in `Gold`, not the old icon; hint = bulb in `#50DFFC`),
   value in `Number` 14. `contentDescription` "185 coins" / "3 hints".
8. Update `docs/design-system.md`: replace the colour/typography/components sections with the tokens above and a
   short description of `AuroraBackground`, `GlassSurface`, `PrimaryGlowButton`, `GlassButton`,
   `GlassIconButton` and the pills.

**Check:** app builds and all tests pass; every existing screen now shows the aurora behind frosted cards, and text
is Space Grotesk / Inter. Run once on an Android 9–11 emulator or device too (blur fallback must still look like
tinted glass, not grey).

---

### U2 — The board: wells, gem dots, glowing lines, glass mixer · Type: UI · Status: DONE (adc4404) — fixes in R13 (points 1, 8)

All in `GameBoard.kt` (`DrawScope` code), `DotNode.kt`, `MixerNode.kt`. Sizes are fractions of the cell `C`.
1. **Tray.** The board sits in a `GlassSurface(strong = true)` radius 30, padding 12. Remove the old 16 dp
   padding inside `GameBoard` and the 1 px grid lines.
2. **Wells.** Every cell: rounded rect inset 2 px, radius `0.2·C`, colour `WellColor`; inner shadow = a 1 px line of
   black α 0.65 along the top inside edge and a 1 px line of white α 0.05 along the bottom. A cell covered by a
   **completed** path also gets that path's colour at α 0.12 in the same rounded rect (not under a mixer).
3. **Lines.** Stroke width `0.30·C`, round caps/joins. Glow: same path, width `0.30·C + 8 px`, colour α 0.35,
   drawn first. Active path identical; its head (last cell) gets a ring Ø `0.68·C`, 2 px white α 0.95 stroke plus
   a glow circle of the colour. Hint path: dashed (10/10 px) at α 0.35, no glow.
4. **Dots (gems).** Ø `0.62·C`. Fill `Brush.radialGradient` centred at (34 %, 30 %) of the dot, radius = Ø:
   stops 0 → white α 0.9, 0.34 → colour, 0.62 → colour, 1.0 → colour darkened 38 % (lerp to black 0.38). Behind it
   a glow circle Ø `0.62·C × 1.45` of the colour α 0.45 fading to 0 (radial). Active colour's dots scale to 1.08.
   Colour-blind glyph unchanged (Ø 0.44 of the dot, `#060A18` α 0.82).
5. **Mixer.** Gem in the **output** colour, Ø `0.80·C`, 2 px white α 0.9 ring, glow `0.80·C × 1.5` of the output
   colour. Two input pips Ø `0.28·C`, gem-filled in each input colour with a 2 px `#0A0F24` ring, at the top-left
   and bottom-right (pip centres at 18 % and 82 % of the cell). **Not filled:** the output gem is drawn at α 0.25
   with the ring at α 0.5 and no glow. **Filled:** keep R12's animation (fill scale 0.6→1, 250 ms, one haptic).
6. **Empty-cells hint** (F10): wells of empty cells pulse between `WellColor` and `#50DFFC` α 0.18 (900 ms,
   2 cycles) instead of the old stroked rectangle.

**Check:** play Warm-up 1, Mix Lab 1 and a 9×9 Expert level; lines stay centred in wells at every size; the
colour-blind setting still shows glyphs.

---

### U3 — Gameplay screen: header, stats strip, status chip, tool dock · Type: UI · Status: DONE (396cbf6) — fixes in R13 (points 2, 3, 4, 5, 6, 7)

Layout (top → bottom, horizontal padding 20, gaps 14): header · stats strip · *(flexible area: board tray
centred, then status chip, 14 apart)* · tool dock · 24 bottom padding.
1. **Header** (height 48): `GlassIconButton` back · centre column: overline (pack name UPPERCASE, Inter Bold 11,
   letter-spacing 2, `Lavender`; for the daily: "DAILY · FRIDAY") and title "Level 7" (SG Bold 21, `TextStrong`) ·
   `GlassIconButton` pause. Remove the old top app bar and "Moves:" subtitle.
2. **Stats strip — fixes the misplaced text in the old boxes.** One `GlassSurface` radius 22, padding 12 vertical /
   4 horizontal, a `Row` of **three equal-weight columns** separated by 1 px vertical hairlines (white α 0.16,
   fading to transparent at both ends). Each column is centred and has exactly three lines, so values line up:
   `Label` → value (`Number` 26, line height 30) → one sub-line (Inter 12/16, `TextMuted`, `maxLines = 1`,
   `softWrap = false`). Columns: **MOVES** `moveCount` / "of {pairs} links"; **TIME** `m:ss` / "par m:ss";
   **SCORE** `liveScore` in `Positive` (≥ 70) or `#FFB463` (< 70) / a 64×4 bar filled to `liveScore %` in the same
   colour with a soft glow. Never put two values on one line.
3. **Status chip** (glass pill, height 36, radius full, padding 14, Inter Medium 13). Shows one message, in this
   priority: (a) empty cells left → "Cover every box to finish" (`#FFB463` text); (b) mixer level → for the first
   mixer: input gem 11 · "+" · input gem 11 · arrow · output gem 13 · "**Purple** mixed" when filled, otherwise
   "Bring **red** and **blue** together" (bold words in their colours, lighter shades for contrast); (c) otherwise
   "{completed} of {pairs} links". Replaces the old "Almost there" card.
4. **Mix Lab coach mark** stays (R11) but as a `GlassSurface` radius 20 above the board with the close ✕, Inter
   Medium 14, `Text` colour; mixer colour words bold in their colours.
5. **Tool dock.** `GlassSurface(strong)` radius 26, height 76, three equal columns: Undo · **Hint** · Restart.
   Side buttons: icon 23 + label Inter SemiBold 12, gap 5, `Text` colour, ripple-free pressed scale.
   Hint: a 46 px circle filled with `HintGradient`, glow `#50DFFC` α 0.55 (22 px), bulb icon 22 `#052B36`, label
   "Hint" below; count badge **inside the button bounds** at the circle's top-right (min 20×20, radius 10,
   `#0A0F24` fill, 1.5 px `#50DFFC` border, Inter Bold 11 `#CFF7FF`); with 0 hints the badge shows a small "+"
   and tapping opens the existing buy dialog. `contentDescription` "Hint, 3 left".
6. **Pause** and the **buy-hint dialog**: `GlassSurface(strong)` radius 28 centred, over a scrim `#060A18` α 0.6;
   buttons use `PrimaryGlowButton` / `GlassButton`.

**Check:** on a 360 dp-wide emulator and a 430 dp-wide one, the three stat columns never wrap or overlap with
"0:34 / par 0:57", "999 / of 10 links" and score 100.

---

### U4 — Level complete sheet · Type: UI · Status: DONE (4b7cb39) — fixes in R13 (points 3, 4, 10)

Replace `LevelCompleteOverlay` with a bottom sheet over the board (board stays visible above it at α 0.55):
`GlassSurface(strong)` radius 32, inset 12 from the screen edges, extra fill `linearGradient` 170°
`#28305A` α 0.72 → `#0E1228` α 0.86, padding 26 top / 20 sides / 20 bottom, gaps 20. Enters by sliding up 40 px
and fading in (300 ms, `FastOutSlowInEasing`); stars pop in one after another (scale 0.6→1, 120 ms apart).
1. Overline "{PACK} · LEVEL {n}" (Lavender, Inter Bold 11, tracking 2) and title "Solved!" (`displayLg`).
2. Three star badges in equal columns: **Solved** ("board full"), **Perfect** ("{moves} moves"), **Fast**
   ("m:ss · par m:ss"). Earned: star 44 in `Gold` with a gold glow; not earned: star in white α 0.12, sub-line in
   `TextFaint`. Name Inter Bold 13 `TextStrong`, sub-line Inter 11.5 `TextMuted`, centred.
3. Stats strip (same component as U3's): **SCORE** final score / "best" when it is the best · **LINK IQ** new
   value / delta ("+3" in `Positive`, "−2" in `#FF8A80`) · **COINS** "+{coinsAwarded + packBonusAwarded}" in
   `Gold` / "total {coins}".
4. `PrimaryGlowButton` "Next level →". Daily: no Next; show "Come back tomorrow!" as a glass pill with the moon
   icon. Last level of a pack: "Pack complete!" pill. Below, a row of two `GlassButton`s: Replay · Levels.

---

### U5 — Home · Type: UI · Status: DONE (8b7b2e1) — fixes in R13 (points 3, 6, 9, 11, 12)

Layout: horizontal padding 20, top 16, gaps 12, content scrolls if taller than the screen, and keeps 104 px clear
at the bottom for the floating nav (U6).
1. **Header** (44): logo = red gem 12 · 8×3 line · purple gem 15 · line · blue gem 12, then "Color Link" SG Bold
   21; right: coin and hint pills (U1.7).
2. **Continue card** (`GlassSurface(strong)`, radius 28, padding 18, whole card clickable): left column —
   `Label` "{PACK} · {rows}×{cols}", title "Level {n}" (SG Bold 30), "{solved} of {total} solved" (Inter 13
   `TextMuted`), progress bar (5 high, `AccentGradient`, glow), and at the bottom a pill button "▶ Continue"
   (height 44, radius 16, `AccentGradient`). Right: a 108×108 mini board preview inside a glass frame (radius 18,
   padding 7): the continue level's grid of wells with its dots as gems, no lines. All levels done: title "All
   solved", button "Replay a pack" → Levels.
3. **Two cards in a row** (equal width, gap 12, radius 24, padding 14): **Daily puzzle** — 36×36 icon tile
   (radius 12, cyan α 0.14, moon icon `#7FE9FF`), top-right "+30" in `Gold` (or "✓" in `Positive` when solved),
   "Daily puzzle" (`titleMd`), "Friday · 8×8" / "Saturday · 8×8 · Mix" (Inter 12.5 `TextMuted`). **Streak** —
   orange icon tile (flame `#FFB463`), the count top-right (`Number` 26), "Day streak", then 7 segments
   (height 6, gap 4) where the first `min(streak, 7)` are `#FC982C` with glow and the rest white α 0.14. If today's
   daily is not solved, the sub-line is "Solve today's puzzle to keep it" instead of the segments.
4. **Link IQ card** (radius 24, padding 14/16): `Label` "LINK IQ" + tier name right-aligned (`#BFD0FF`); row:
   value (`Number` 34) + a linear meter 70→160 (6 high, fill `#6A4BFF → #8FB2FF`, 12 px white knob with glow at the
   value) with "70" and "160" under its ends (Inter 11 `TextFaint`). Tapping opens the existing IQ info sheet.
5. **Mix Lab card** — only while `showMixLabBadge`: red gem + blue gem joined into a purple gem (56×40), "Mix Lab"
   (`titleMd`) + "NEW" tag (`Lavender` fill, `#1A0B33` text, Inter ExtraBold 10, radius 6), "Blend two colors into
   a third", chevron → Levels on the Mix Lab tab.
6. **Daily gift row** — only while `canClaimDailyHint`: no card; gift icon `#FF8FCF`, "Daily gift: **1 free
   hint**", small "Claim" button (height 34, radius 12, `#F952B5` α 0.16 fill, 1 px `#F952B5` α 0.5 border,
   text `#FFD3EC`).
7. Remove the old PLAY / Levels / Settings tiles and the "Pack: …" line — the nav and the Continue card replace
   them. Add to `HomeState` what the card needs: `continuePackTitle`, `continueRows`, `continueCols`,
   `continuePackSolved`, `continuePackTotal`, `continueDots: List<Dot>` (computed in the ViewModel from existing
   use cases — no new repository calls in composables).

---

### U6 — Levels screen and floating navigation · Type: UI · Status: DONE (23b30ae) — fixes in R13 (points 3, 12)

1. **Floating nav** (`MainNavigation` / `ColorLinkBottomNavBar`): `GlassSurface(strong)` radius 24, height 64,
   20 from the left, right and bottom edges (plus the system navigation inset), three equal items (Home, Levels,
   Settings; icon 21 + Inter SemiBold 11.5, gap 3). Active item: inner pill (height 50, radius 18, margin 4) with
   white α 0.16 → `#8CA5FF` α 0.16 fill, 1 px top highlight, `#6E8CFF` α 0.25 glow; text `#DCE5FF`; inactive
   `#98A1BF`. Screens using it keep 104 px bottom clearance.
2. **Header**: "Levels" (`headlineLg`) + the two pills.
3. **Pack tabs**: horizontally scrollable row of glass chips (height 36, radius full, padding 14, Inter SemiBold
   13.5, gap 8, bleeding to the screen edges). Selected: `AccentGradient` at α 0.32/0.18 over the glass, white
   text, glow. Completed pack (all levels done): ✓ in `Positive` after the name. Locked: lock icon 13, text
   `#7D86A6` (still selectable: shows the lock message). Mix Lab with the badge: a 6 px `Lavender` dot.
4. **Pack card** (`GlassSurface(strong)`, radius 24, padding 16): "{title} · {rows}×{cols}" (SG Bold 20),
   "{solved} of {total} solved · {next pack} unlocked" or "· {next} unlocks at 15" (Inter 13 `TextMuted`),
   progress bar; right side after a 1 px divider: ★ {stars} (`Gold`, `Number` 22) / "of {3×total} stars". Locked
   pack: "Solve 15 in {previous} to unlock" and no bar.
5. **Grid**: 5 columns, gap 9, tiles 62 high. Solved: glass radius 16, number (`Number` 18) + three 10 px stars
   (gold / white α 0.18). Next to play (first unsolved): accent fill α 0.35→0.2, 1.5 px `#AAC3FF` α 0.9 border,
   glow, number + small ▶. Other unsolved: white α 0.03 fill, 1 px white α 0.07 border, number in `TextFaint`.
   Locked pack: every tile shows a lock icon instead of the number and is not clickable.
6. Add to `LevelSelectionState` only what this needs (`starsEarned`, `nextLevelId`, next-pack name and unlock
   flag), computed in the ViewModel.

---

### U7 — Remaining screens follow the system · Type: UI · Status: DONE (048216a) — fixes in R13 (points 3)

Splash, Onboarding, Settings and every dialog: use `ColorLinkScaffold` (aurora), `GlassSurface` for cards,
the new type scale, `PrimaryGlowButton` / `GlassButton` / `GlassIconButton`, glass pills. Settings rows: one
`GlassSurface` radius 24 per group, rows 56 high with 1 px white α 0.08 dividers, switches with the accent
colour. No layout changes beyond that. Then remove components nothing uses any more (`ColorLinkTopAppBar` if
unused, old `ControlCircleButton` if replaced) and grep that `Color(0x` literals in feature code only come from
`NeonGlass.kt` tokens.

**Check (end of §2b):** walk every screen on the emulator; no text clips at 360 dp width; TalkBack reads the stat
columns as "Moves 5 of 7 links", "Time 0:34, par 0:57", "Score 92".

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
| D5 | **Economy:** coins are earned only by play (10 per first solve, +5 per new star, +50 per finished pack, +100 per 7-day streak); 1 hint = 50 coins; 1 free hint per day; start with 5 hints. Works fully offline (F12). **Monetization later (M1):** opt-in rewarded ads (hint, double coins), capped between-level interstitials only, Remove Ads + hint packs; all level packs free at launch. | 2026-12-02 |
| D1 | **Levels are generated offline** by a Kotlin tool (`:tools:levelgen`) and bundled; every level has **exactly one solution**, verified by a solver. Method: random Hamiltonian path → small segments → merge into shortcut-free paths → uniqueness check (prototyped, F13). | 2026-12-02 |
| D7 | Six packs of 30 square levels: Warm-up 5×5, Easy 6×6, Medium 7×7, Hard 8×8, Expert 9×9, Master 10×10 (+ Mix Lab, D2). A pack unlocks after 15 levels of the pack it follows. Old level files are replaced (F14). | 2026-12-02 |
| D6 | **Daily Puzzle:** 730 bundled, offline; same puzzle for everyone by date; difficulty by weekday (Mon 6×6 → Sun 9×9, Saturday = mix puzzle); +30 coins; the **streak counts days with the daily solved** (F15). | 2026-12-02 |
| D8a | Palette grows to **10 colors** (adds White, Brown); every pair also carries a shape in data (F16). | 2026-12-02 |
| D2 | **Signature mechanic: Color Mixers** — two lines meet in a mixer and blend (Red+Blue→Purple, etc.). Launches as the "Mix Lab" pack (after Easy) and on Saturday dailies (F17). | 2026-12-02 |
| D3 | **Color-blind mode:** optional symbol on every dot (10 shapes), offered in onboarding; on iOS follows the system "Differentiate Without Color" setting (F18). | 2026-12-02 |
| D8 | **Palette re-tuned** for the dark background and color-vision deficiency (hex values in F16; check script in `docs/prototypes/palette_check.py`). | 2026-12-02 |
| D10 | **Drawing through another path cuts it**; the cut path is restored if you backtrack in the same drag (F20). | 2026-12-02 |
| D13 | **Rename before launch** ("Color Link" is crowded); working name "Mixwire", pending trademark check; replace `com.example` application ID (F19). | 2026-12-02 |
| D14 | **UI redesign: "Neon Glass, matured"** (canvas Round 4): frosted glass over a colour aurora, gem dots, Space Grotesk + Inter, floating nav. Real backdrop blur via the **Haze** library (1.6.x, Compose Multiplatform 1.8). Spec: §2b, mockups in `docs/design/neon-glass/`. | 2026-12-04 |
| D4a | Tone: **light challenge** — stars, par time and Link IQ, but no lives, no fail states, no forced timers. | 2026-12-02 |

---

## 4. Discussion backlog — NOT for implementation

Ideas being matured with the developer. Agents must ignore this section.

- **D1 — Level generation — DECIDED (see log, F13).** Build-time generation chosen over on-device: no solver
  cost on phones, every level is verified before shipping, works offline, reproducible by seed. Prototype finding
  (2026-12-02): random long paths almost always touch themselves and produce multiple solutions; building
  *shortcut-free* paths from small merged segments made nearly every solvable candidate unique. More pairs on bigger
  boards also helps (8×8: 9–10 pairs fast, 8 pairs ~130 candidates per level). Follow-ups: calibrate
  `difficultyRating` against real solve times; consider rectangular (portrait) boards later.
- **D2 — Signature mechanic — DECIDED (see log, F17).** Rationale: Big Duck Games already ships Bridges, Hexes,
  Warps and Shapes as separate Flow Free games, so those twists are taken. Color mixing matches the name and the neon
  look. It is not completely new — small apps such as Splish (iOS) and Mixed Dots (itch.io) mix colors in
  connect-the-dots — so the advantage comes from combining it with unique-solution levels, Link IQ and the daily.
  A review of a same-named clone said it was "exactly like every other connect-the-pipe games", which is the
  problem this solves. Follow-ups: splitters (one color splitting into two) as a later pack.
- **D3 — Accessibility — DECIDED (see log, F18).**
- **D4 — Tone — DECIDED: light challenge (see log).** Previous note: Today there are timer, stars, coins and streaks with no clear purpose.
  Pick a direction (zen: no timer/pressure; or challenge: efficiency stars, streaks, daily).
- **D5 — Economy — DECIDED (see log, F12, M1).** Rationale: Flow Free, the market leader, sells "Remove Ads"
  bundles and hint packs (e.g. 100 hints for $9.99) and gives free hints for watching videos; its reviews complain
  most about pop-up ads mid-game and ads with sound — hence "between levels only" and strict caps. Industry
  surveys show most mobile players prefer opt-in rewarded ads to forced ads, and hints are the natural rewarded
  placement in puzzle games. Coins are earned for *quality* (new stars), which reinforces stars and Link IQ.
  Follow-ups: spend coins on cosmetic path/board themes (ties to D8) — an unrequested version was built and
  removed again in R4; if wanted, design it here first (must keep the F16 palette and F18 shapes readable);
  tune numbers after playtesting. Sound: replace the placeholder system beeps with real sound effects.
- **D6 — Daily Puzzle — DECIDED (see log, F15).** Follow-ups: past-days archive; regenerate the next 730 before
  the bundle runs out (2028-12-31 with the current start date — it wraps around safely meanwhile).
- **D7 — Pack structure — DECIDED (see log, F14).** Follow-ups: themed or bonus packs later (possible IAP or
  coin unlocks, D5); a 12×12 "Jumbo" pack for tablets if the solver stays fast.
- **D8 — Palette — DECIDED (see log, F16).** Result vs. the old pastel colors (smallest OKLab distance between any
  two colors): normal vision 0.072 → 0.146, deutan 0.013 → 0.073, protan 0.020 → 0.076, tritan 0.036 → 0.097; every
  color ≥ 4.5:1 contrast on the background. Hard pairs that remain for color-blind players (e.g. Orange/Green under
  deutan) are covered by F18 shapes.
- **D9 — Stars & hints — DECIDED (see log, F6).** Follow-up: tune par-time constants after playtesting.
- **D10 — Path cutting — DECIDED (see log, F20).** Matches the genre convention (in Flow-style games crossing a
  line breaks the existing one, which then has to be redrawn).
- **D13 — App name — DECIDED: rename (see log, F19).** Final name is the developer's call after a trademark check.
- **D12 — Full-board fill rule — DECIDED (see log, F10).** Pair counts per board size fixed in F14.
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
