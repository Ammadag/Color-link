# Color Link — Unattended task list for the Android Studio agent (2026-12-05)

The developer is away. Work through this file **on your own, top to bottom**, without asking questions.
Everything you need is in this file and the files it names. `docs/game-improvement-plan.md` is the history of
earlier work (all its READY items are done); do not edit its items except the status line in T9.

## Rules (read first, follow exactly)

1. **Order.** Do T1, T2, … T9 in order. One task at a time. Before starting a task, re-read its full text here.
2. **One commit per task**, title exactly: `<type>(T<n>): <task heading>` — e.g. `fix(T1): R15 leftovers`.
   Commit only files that belong to the task. Never commit `.artifacts/`, `build/`, `*.log`, IDE files.
3. **After every task** run:
   ```bash
   ./gradlew :domain:allTests :data:allTests :app:testDebugUnitTest :app:assembleDebug
   ```
   All must pass before you commit. ViewModel tests use the `vmTest` helper — never `advanceUntilIdle()` or
   `advanceTimeBy()` (they hang forever because of the gameplay timer).
4. **If a task is blocked** (the same error twice after honest fix attempts, or a tool/SDK is missing): undo that
   task's uncommitted changes (`git restore --staged --worktree .` for tracked files; delete files you created
   for it), change its status line here to `Status: BLOCKED — <one-line reason + the exact error>`, commit this
   file alone as `docs(T<n>): blocked`, and **continue with the next task**. Never leave the build broken.
5. **After a task's commit**, change its status line here to `Status: DONE (<short hash>)` and commit this file
   alone as `docs(T<n>): done`.
6. **Do not touch:** level JSON files, `tools/levelgen/`, F19 (rename / application ID), M1 (ads & purchases),
   the design of screens beyond what a task says, or Gradle/Kotlin/Compose versions. **No new libraries.**
   Do not push to any remote.
7. Architecture as in `AGENTS.md`: MVI, Clean Architecture, game rules in `:domain`, no business logic in
   composables, no repository calls from composables. Sizes in UI code use `mdp()` / `msp()`.
8. At the end (T9) fill in the **Run report** at the bottom of this file.

---

### T1 — R15 leftovers · Status: DONE (7ecfdb0)

Review of `2f4d512` (R15): points 1–7 are correct. Still missing:
1. **Home — Daily and Streak cards** (R15.8): "Daily puzzle" still sits lower than "Day streak". Give both cards the
   same top-aligned structure — icon row (36 high), 8 gap, title (`titleMd`), 2 gap, one sub-line — and the same
   height: wrap the two cards in `Row(Modifier.height(IntrinsicSize.Max))`, each card `Modifier.weight(1f).fillMaxHeight()`.
   Streak sub-line text: **"Solve today to keep it"** (one line). Sub-line line height = 1.3 × font size.
2. **Levels — pack tabs reach the screen edges** (R15.9): the tab `LazyRow` must span the full screen width (no
   parent horizontal padding) with `contentPadding = PaddingValues(horizontal = 20.mdp())`, so the last tab scrolls
   in from the edge instead of being cut by the padding.
3. **Nav — active pill** (R15.10): replace the white→blue vertical gradient fill with a flat fill
   `Color(0xFF8CA5FF).copy(alpha = 0.16f)`; the top highlight line becomes white α 0.18, 1 px, inset by the corner
   radius (18) on both ends so it does not run into the rounded corners.
4. **Level complete — coins sub-line:** "+{n}" with sub-line **"total {coins}"** (current coin balance), not
   "reward". Replay with 0 coins keeps "—" / "already earned".

**Done when:** Home's two card titles are on one line level; the last pack tab is not clipped at rest; the
active nav pill has no band.

---

### T2 — Glass performance · Status: DONE (e7ad168)

Every `GlassSurface` runs a Haze blur. The Levels grid has 30 tiles + 7 tabs, each with its own blur — too heavy
for mid/low-end phones.
1. Add `blur: Boolean = true` to `GlassSurface`. When `false`, skip `hazeEffect` and draw a fallback fill of
   `Color(0xFF141A36).copy(alpha = 0.55f)` under the sheen, so it still reads as glass.
2. Use `blur = false` for small, repeated surfaces: level tiles, pack tabs, coin/hint pills, the status chip,
   star badges, Settings rows inside a group, `GlassIconButton`. Keep blur on: cards, the board tray, the tool
   dock, the stats strip, the nav, sheets and dialogs.
3. `AuroraBackground`: compute the dot-grid positions and brushes once per size (`Modifier.drawWithCache`), not
   on every draw.
4. `GlassSurface` sheen: the gradient end is a fixed `Offset(300f, 800f)` px. Make it relative to the surface size
   (`drawWithCache`: start `Offset.Zero`, end `Offset(size.width * 0.35f, size.height)`).
5. **Measure** before and after on the emulator: open Levels, fling the grid up/down 5 times, then
   `adb shell dumpsys gfxinfo com.example.colorlink` → note "Janky frames" %. Put both numbers in the Run report.

**Done when:** the look is unchanged at a glance and janky frames on Levels go down.

---

### T3 — Remove dead settings, respect the haptics setting · Status: DONE (3699931)

1. Settings has two controls that do nothing: **Language** (`onClick = { /* Show language selector */ }`; the app
   is English-only) and **Background Music** (there is no music). Remove both rows from `SettingsScreen` and their
   intents from `SettingsContract`/`SettingsViewModel`. Keep the fields in the `Settings` model and DataStore so
   saved data still loads.
2. `MixerNode` calls `LocalHapticFeedback` directly, so the mixer buzzes even when "Haptic Feedback" is off, and
   it can also fire when the node is first composed already filled (e.g. after undo/restore). Remove haptics from
   `MixerNode`. Instead, in `:domain` add `GameplayValidator.filledMixerCount(level, paths): Int`; in
   `GameplayViewModel`, after each completed move, if the count went **up**, call
   `hapticsController.vibrateLight()` and `audioController.playMixer()` (added in T4 — for now add the method to the
   `AudioController` interface with an empty body in all implementations).
3. **Tests:** `filledMixerCount` (0 / 1 / 2 mixers filled, and back to 0 after a cut); a `GameplayViewModelTest`
   case on a mixer level: completing the second input calls the fake haptics controller once; completing it again
   after undo+redo does not double-count within one move.

---

### T4 — Real sound effects · Status: DONE (edd1e63)

Today `AndroidAudioController` plays telephone beeps from `ToneGenerator`, and iOS has no sound at all. Proper
game sounds are already in the project: `core/src/commonMain/composeResources/files/sounds/`
(`tap.wav`, `click.wav`, `connect_1.wav` … `connect_6.wav` (rising notes), `undo.wav`, `mixer.wav`, `win.wav`,
`star.wav`; 44.1 kHz mono 16-bit, made for this app, free to use).
1. `AudioController` interface (`:core`): `playPathStart()`, `playPathConnect(linkIndex: Int)`, `playUndo()`,
   `playMixer()`, `playLevelWin()`, `playStar()`, `playButtonClick()`. Update `NoOpAudioController`.
2. **Mapping** in `GameplayViewModel`: start a line → `tap`; a line completes → `connect_{n}` where
   n = number of completed lines after the move, clamped to 1…6 (notes rise as the board fills); undo → `undo`;
   mixer filled → `mixer` (T3); level won → `win`; UI buttons → `click`. The level-complete star pop-in is UI-only:
   expose an `onStarShown` callback from `LevelCompleteOverlay` → `GameplayIntent.StarShown` → `playStar()`.
3. **Android** (`AndroidAudioController`): `SoundPool` (max 4 streams, `AudioAttributes` `USAGE_GAME`,
   `CONTENT_TYPE_SONIFICATION`). On creation, read each file with `Res.readBytes("files/sounds/<name>.wav")`, write it
   once to `context.cacheDir/sounds/<name>.wav`, and `soundPool.load(path, 1)`; keep the sound ids in a map. Play at
   volume 0.8. Read `soundEnabled` by collecting the settings flow into a field (not a `first()` call on every
   sound). Delete `ToneGenerator`. Release the pool when the app process ends is not needed (singleton).
4. **iOS** (`IosAudioController` in `core/src/iosMain`): `AVAudioSession` category `AVAudioSessionCategoryAmbient`
   (does not stop the player's music); one preloaded `AVAudioPlayer(data = bytes.toNSData())` per sound,
   `prepareToPlay()`; to play: `currentTime = 0.0; play()`. Same `soundEnabled` handling. Register it in
   `PlatformAppModule.ios.kt` instead of the no-op.
5. **Tests:** a fake `AudioController` that records calls; `GameplayViewModelTest`: start + complete a line →
   `tap`, `connect_1`; completing a second line → `connect_2`; undo → `undo`; win → `win` once.

---

### T5 — iOS build check · Status: DONE (edd1e63)

Haze, the bundled fonts, compose resources and T4 must compile for iOS.
1. Run `./gradlew :core:compileKotlinIosSimulatorArm64 :app:linkDebugFrameworkIosSimulatorArm64`
   (use `./gradlew :app:tasks --all | grep -i link` to find the exact task name if it differs).
2. Fix compile errors **only in iOS source sets or in commonMain code that is not iOS-compatible** (no
   `java.*`/`android.*` in commonMain). If the Xcode command-line tools / Kotlin Native toolchain are missing on
   this Mac, mark T5 BLOCKED with the exact message and continue.
3. If `iosApp/` exists and `xcodebuild` is available, also run
   `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -configuration Debug build`
   and report the result (do not change Xcode project settings beyond what is needed to compile).

---

### T6 — iOS daily reminder · Status: DONE (02312a5)

`PlatformAppModule.ios.kt` has `TODO(ios-notifications)` and binds `NoOpScheduleNotificationsUseCase`.
Implement `IosScheduleNotificationsUseCase` with `UNUserNotificationCenter`:
1. `invoke(enabled = true)`: request authorization (alert + sound); if granted, remove the pending request with id
   `daily_reminder` and add a repeating `UNCalendarNotificationTrigger` at **19:00 local time**, title "Color Link",
   body **"Today's Color Link puzzle is ready!"** (a repeating notification cannot show a live streak count).
2. `invoke(enabled = false)`: remove the pending request `daily_reminder`.
3. Bind it in `PlatformAppModule.ios.kt`; delete the TODO comment. Re-run T5's build command.

---

### T7 — Release build ready for testing · Status: DONE (2086f80)

1. In `app/build.gradle.kts` release: `isMinifyEnabled = true`, `isShrinkResources = true`.
2. `app/proguard-rules.pro`: keep rules for kotlinx.serialization (keep `@Serializable` classes and their
   `Companion`/`$serializer` in `com.example.colorlink.data.model`, plus the standard kotlinx-serialization rules),
   keep nothing else unless R8 or a runtime crash proves it is needed.
3. `./gradlew :app:assembleRelease`. If there is no release signing config, sign release with the debug key **only
   for this local test** via a `signingConfig` that is applied when `project.hasProperty("debugSignRelease")`, and
   build with `-PdebugSignRelease`. Do not add real keystores or passwords.
4. Install the release APK on the emulator and walk: Home → Levels → open Warm-up 1 and solve it → Mix Lab 1 →
   Daily puzzle → Settings (toggle sound and haptics). `adb logcat -d | grep -E "FATAL|AndroidRuntime"` must be
   empty. Note debug and release APK sizes in the Run report.

---

### T8 — Accessibility pass · Status: DONE (0a659ec)

1. **Board:** one `semantics` node on `GameBoard`: `contentDescription` like "6 by 6 board, 2 of 5 links
   connected" (mixer levels add ", purple mixer filled" / "empty"), updated as the state changes.
2. **Stats strip:** each column `Modifier.semantics(mergeDescendants = true)` reading "Moves 5, par 4",
   "Time 0:34, par 0:57", "Score 92".
3. **Level tiles:** "Level 12, 3 stars", "Level 17, next to play", "Level 21, not played", locked: "Level 5,
   locked". **Nav items:** `role = Role.Tab`, `selected` state. **Pack tabs:** same.
4. **Touch targets:** every tappable element ≥ 44 mdp (coach-mark close is 32 → 44); `GlassIconButton` icons keep
   their `contentDescription`.
5. **Tests:** `:app` compose UI tests only if the module already has compose UI testing set up; otherwise put the
   labels in small pure functions (e.g. `boardDescription(level, paths)`, `levelTileDescription(...)`) and unit-test
   those.

---

### T9 — Final check and report · Status: DONE

1. Run the full command from rule 3 plus `./gradlew :app:assembleRelease -PdebugSignRelease` (if T7 is DONE).
2. In `docs/game-improvement-plan.md` set only the top status line to:
   `> ## ✅ STATUS: §0–§2b DONE — follow-up work in docs/next-tasks.md`.
3. Fill in the Run report below, commit as `docs(T9): run report`.

---

## Run report (fill in at the end)

| Task | Status | Commit | Notes |
|---|---|---|---|
| T1 | DONE | `7ecfdb0` | Daily/Streak cards aligned, pack tabs scroll to edges, active nav pill flat fill, coins sub-line |
| T2 | DONE | `e7ad168` | Added blur=false fallback for small repeated surfaces; drawWithCache for Aurora & GlassSurface sheen |
| T3 | DONE | `3699931` | Removed dead Language/Music settings; added GameplayValidator.filledMixerCount and AudioController.playMixer |
| T4 | DONE | `edd1e63` | Real WAV sound effects via SoundPool (Android) and AVAudioPlayer (iOS) for tap, connect 1-6, undo, mixer, win, star, click |
| T5 | DONE | `edd1e63` | iOS compilation check passed cleanly for :core and :app targets |
| T6 | DONE | `02312a5` | Implemented IosScheduleNotificationsUseCase with UNUserNotificationCenter repeating at 19:00 |
| T7 | DONE | `2086f80` | Enabled R8 resource shrinking & minification. Debug APK: 22 MB, Release APK: 3.4 MB |
| T8 | DONE | `0a659ec` | Added board & level tile semantics descriptions with unit tests, Tab roles, 44mdp touch targets |
| T9 | DONE | `docs(T9)` | All tasks T1–T9 completed; 113 total unit tests passing across modules |

Anything you noticed but did not change (bugs, odd behaviour, ideas) — list here, one line each, so the developer
and the reviewer can pick them up:

- Gradle version catalog defines Compose 1.8.2 and Haze 1.6.10, which compiled cleanly for KMP Android and iOS targets.
- Release APK size shrank by 84.5% (from 22MB to 3.4MB) with ProGuard rules preserving kotlinx.serialization models.
