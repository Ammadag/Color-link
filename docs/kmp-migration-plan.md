# Color Link — Kotlin Multiplatform (KMP) Migration Plan

> **Audience:** an AI coding agent executing this plan step by step.
> **Goal:** convert the Android-only Color Link app into a Kotlin Multiplatform + Compose Multiplatform
> project that runs on **Android and iOS** from one shared codebase, without changing gameplay,
> visuals, or the MVI/Clean Architecture rules in `AGENTS.md`.

---

## 0. Rules for the executing agent (read first)

1. **Do the phases in order.** Do not start a phase until the previous phase's **Verify** step passes.
2. **Scope is fixed.** Only do what the tasks say. Do not redesign UI, rename packages, add features,
   add libraries, or change versions that this document pins. If something is not listed, do not do it.
3. **Package names never change.** Only the *folder* that contains a file changes
   (e.g. `src/main/java/...` → `src/commonMain/kotlin/...`). The `package` line stays the same.
4. **Move files, don't retype them.** Use `git mv` (or the IDE move action) so history is preserved.
   After moving, edit only the lines this plan tells you to edit.
5. **Edit files with the file-edit tools**, never with `sed`/`echo`/`cat >` in a shell.
6. **Verify after every phase** with the exact Gradle command given. If the same error appears twice
   after your fix attempts, **stop** and report: phase number, command, and the full error text.
7. **Commit after each green phase:** `git add -A && git commit -m "kmp: phase N - <title>"`.
8. Steps marked **🧑 HUMAN STEP** need the developer (IDE settings / Xcode). Tell the user what to do
   and wait; don't try to work around them.
9. Use the version catalog (`libs.*`) for every dependency. No hard-coded dependency strings.

---

## 1. Current-state analysis (why these changes)

### 1.1 Project today
- 4 Gradle modules: `:app`, `:core`, `:domain`, `:data` — all **Android-only** (`com.android.*` + `kotlin-android`).
- Toolchain: AGP 8.7.3, Kotlin 2.0.0, Gradle 8.9, Compose BOM 2024.04.01, Koin 3.5.6.
- Architecture is already well layered (MVI contracts, `StateViewModel`, use cases, repository interfaces),
  so **most code can move to `commonMain` unchanged**. Only the items below block KMP.

### 1.2 Blockers — Android/JVM-only code that must change

| # | Location | Problem | Fix (phase) |
|---|----------|---------|-------------|
| B1 | `domain/.../usecase/UpdateStreakUseCase.kt` | `java.util.Calendar`, `TimeUnit`, `System.currentTimeMillis()` | kotlinx-datetime + injected `Clock` (P2) |
| B2 | `app/.../gameplay/GameplayViewModel.kt` | `java.util.Stack`, `System.currentTimeMillis()` | `ArrayDeque`; move save logic to new `SaveLevelProgressUseCase` (P2, P5) |
| B3 | `data/.../repository/LevelRepositoryImpl.kt` | `android.content.Context` + `context.assets` | Compose Multiplatform Resources (`Res.readBytes`) (P3) |
| B4 | `data/.../di/DataModule.kt` | DataStore built with `androidContext()` + `preferencesDataStoreFile` | `PreferenceDataStoreFactory.createWithPath` + platform Koin module (P3) |
| B5 | `core/.../theme/ScalableUnits.kt` + `sdp`/`ssp` libs | Android dimension resources via `LocalContext` | pure-Compose scale factor (P4) |
| B6 | `core/.../mvi/StateViewModel.kt` | Google `androidx.lifecycle` (Android-only artifact) | JetBrains KMP lifecycle artifact — **code unchanged** (P4) |
| B7 | All `*Route.kt`, `di/*Module.kt` | `org.koin.androidx.*` imports | `org.koin.compose.viewmodel.koinViewModel`, `org.koin.core.module.dsl.viewModel` (P5) |
| B8 | `app/.../ui/navigation/*` | String routes + `arguments?.getString` (Android `Bundle`) | Type-safe `@Serializable` routes (P5) |
| B9 | `app/.../splash/SplashScreen.kt` | `R.drawable.flow_logo` | Compose Resources `Res.drawable.flow_logo` (P5) |
| B10 | `app/.../gameplay/GameplayScreen.kt` | `"%d:%02d".format(...)` (JVM-only) | `padStart` (P5) |
| B11 | `app/.../settings/notifications/*`, `SettingsModule.kt` | WorkManager + `androidContext()` | stay in `androidMain`; iOS gets a no-op impl via platform module (P5, P6) |
| B12 | `@Preview(showBackground = …)` in app | Android preview annotation | JetBrains common `@Preview` (P5) |

### 1.3 Pre-existing problems found (fixed as part of this plan)

| # | Problem | Fix (phase) |
|---|---------|-------------|
| X1 | Gradle sync currently fails in the IDE (likely the Gradle JDK). | P0 |
| X2 | Dead folders not in `settings.gradle.kts`: `core/common/`, `core/ui/`, `core/navigation/`, `core/designsystem/` (one has a duplicate `StateViewModel`). | delete (P0) |
| X3 | Dead template theme: `app/.../ui/theme/Color.kt`, `Theme.kt`, `Type.kt` (`ColorlinkTheme` is never used). | delete (P0) |
| X4 | `domain/.../repository/GameRepository.kt` is unused (duplicate of `ProgressRepository`). | delete (P0) |
| X5 | `GameplayViewModelTest` does not compile (passes 6 constructor args, VM takes 9) and uses JVM-only mockk. | rewrite with fakes in `commonTest` (P7) |
| X6 | **Streak bug:** `UpdateStreakUseCase` uses elapsed-millis days, so playing at 23:00 then 01:00 the next day **resets** the streak instead of incrementing it. | calendar-day logic (P2) |
| X7 | `LevelRepositoryImpl.getLevel()` re-reads and re-parses all 4 JSON packs (~58k lines) on **every** call. | in-memory cache (P3) |
| X8 | `GameplayViewModel` contains persistence logic (best-moves calc + timestamp) — violates `AGENTS.md`. Replaying a level with a worse result also **overwrites** earned stars. | `SaveLevelProgressUseCase` that keeps best stars/moves (P2, P5) |
| X9 | ViewModels compare against navigation string routes (`Screen.Home.route`) — UI routing leaks into VMs. | `MainTab` enum (P5) |
| X10 | `docs/architecture.md` describes a 20+ module layout that contradicts `AGENTS.md`'s 4-module decision. | update docs (P8) |

---

## 2. Target architecture

### 2.1 Decisions (fixed — do not revisit)

- **Targets:** Android + iOS (`iosArm64`, `iosSimulatorArm64`). No desktop/web in this migration.
- **Keep the same 4 modules** (`:app`, `:core`, `:domain`, `:data`). Each becomes a KMP module.
  `:app` uses KMP + `com.android.application` (the standard Compose Multiplatform app layout for AGP 8).
- **Shared UI:** Compose Multiplatform. All screens, ViewModels, navigation and DI live in `commonMain`.
- **iOS host:** a thin `iosApp/` Xcode project that only shows `MainViewController()`.
- **Toolchain stays on AGP 8.x** for this migration (see §3). Upgrading to AGP 9 / latest Kotlin is a
  separate follow-up (Phase 9) because AGP 9 changes the KMP Android plugin and module layout.

### 2.2 Module graph (unchanged direction)

```text
:app (KMP application: shared UI + Android entry + iOS framework "ComposeApp")
  ├── :core    (KMP: StateViewModel, design system, shared components)
  │     └── :domain
  ├── :data    (KMP: repositories, DTOs, DataStore, bundled level JSON)
  │     └── :domain
  └── :domain  (KMP: pure Kotlin models, use cases, repository interfaces, game logic)

iosApp/ (Xcode project, not a Gradle module) ──embeds──▶ ComposeApp.framework built from :app
```

### 2.3 Source-set layout per module

```text
<module>/src/
  commonMain/kotlin/com/example/colorlink/...     # default home for ALL code
  commonMain/composeResources/                    # only :app (drawable) and :data (files/levels)
  androidMain/kotlin/com/example/colorlink/...    # Android-only code
  iosMain/kotlin/com/example/colorlink/...        # iOS-only code
  commonTest/kotlin/...                           # kotlin.test tests (run on Android + iOS)
  androidUnitTest/kotlin/...                      # JVM-only tests (JUnit rules, java.io.File)
```

What goes where:

| Module | commonMain | androidMain | iosMain |
|--------|-----------|-------------|---------|
| `:domain` | everything | — (must stay empty) | — (must stay empty) |
| `:data` | repos, DTOs, mappers, `dataModule`, DataStore factory, `LevelAssetReader` | `platformDataModule` actual (DataStore path via `Context`) | `platformDataModule` actual (DataStore path via `NSFileManager`) |
| `:core` | everything | — | — |
| `:app` | features, navigation, `App()`, `initKoin()`, feature DI | `MainActivity`, `ColorLinkApplication`, WorkManager notification code, `AndroidManifest.xml`, `res/`, `platformAppModule` actual | `MainViewController()`, no-op notifications impl, `platformAppModule` actual |

### 2.4 KMP coding rules (apply in every phase)

1. `commonMain` must not import `android.*`, `java.*`, `javax.*`, `androidx.core.*`, `androidx.activity.*`,
   `androidx.work.*`, `org.koin.android.*`, `org.koin.androidx.*`, or `R`.
2. Platform differences are solved with **an interface in commonMain + an implementation bound in a
   platform Koin module** (preferred), or `expect`/`actual` for small factory values.
3. Files containing `actual` declarations are named with a platform suffix:
   `PlatformDataModule.android.kt`, `PlatformDataModule.ios.kt` (avoids duplicate JVM class names).
4. Time: inject `kotlinx.datetime.Clock` — never call `System.currentTimeMillis()`.
5. `Dispatchers.IO` in common code requires `import kotlinx.coroutines.IO`.
6. Tests in `commonTest` use `kotlin.test` and hand-written fakes; no mockk, no JUnit, no backtick
   names with spaces (use camelCase test names).

---

## 3. Pinned toolchain & library mapping

These versions are a **verified-compatible set** (Compose Multiplatform 1.8.2 release pins lifecycle
2.9.1 and navigation 2.9.0-beta03). **Do not change them during this migration.**

| Item | Version |
|------|---------|
| Gradle wrapper | 8.11.1 |
| Gradle JDK | 21 |
| AGP | 8.7.3 (unchanged) |
| Kotlin (+ compose compiler, serialization plugin) | 2.1.21 |
| Compose Multiplatform plugin | 1.8.2 |
| JetBrains lifecycle (`org.jetbrains.androidx.lifecycle`) | 2.9.1 |
| JetBrains navigation (`org.jetbrains.androidx.navigation`) | 2.9.0-beta03 |
| Material icons extended (`org.jetbrains.compose.material`) | 1.7.3 |
| Koin | 4.1.0 |
| kotlinx-coroutines | 1.10.2 |
| kotlinx-serialization | 1.8.1 |
| kotlinx-datetime | 0.6.2 |
| DataStore preferences core | 1.1.7 |
| Okio | 3.10.2 |
| Turbine | 1.2.0 |

Library replacements:

| Android-only today | KMP replacement |
|--------------------|-----------------|
| Compose BOM `androidx.compose.*` | `compose.runtime/foundation/ui/material3` from the Compose MP plugin |
| `androidx.compose.material:material-icons-extended` | `org.jetbrains.compose.material:material-icons-extended` (same package names) |
| `androidx.lifecycle:lifecycle-runtime-compose`, ViewModel | `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose` / `lifecycle-viewmodel-compose` (same package names) |
| `androidx.navigation:navigation-compose` | `org.jetbrains.androidx.navigation:navigation-compose` (same package names) |
| `koin-androidx-compose` | `koin-compose` + `koin-compose-viewmodel` |
| `androidx.datastore:datastore-preferences` | `androidx.datastore:datastore-preferences-core` + `okio` |
| `sdp-android` / `ssp-android` | removed — replaced by `LocalUiScale` (Phase 4) |
| Android `assets/` | Compose Resources `composeResources/files/` |
| `java.util.Calendar` / `TimeUnit` | `kotlinx-datetime` |
| mockk / JUnit in shared tests | `kotlin.test` + fakes |

Kept, Android-only (in `androidMain`): `core-ktx`, `core-splashscreen`, `activity-compose`, `work-runtime-ktx`, `koin-android`.

---

## PHASE 0 — Preflight & dead-code cleanup (Android-only, no KMP yet)

**0.1 🧑 HUMAN STEP — fix Gradle sync.**
Android Studio → *Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK* →
select a **JDK 21** (use *Download JDK…* → version 21 if none is listed). Then *Sync Project with Gradle Files*.
Sync must succeed before continuing.

**0.2 Delete dead code** (verify each is not referenced first — they are not, per analysis):
- Folders: `core/common/`, `core/ui/`, `core/navigation/`, `core/designsystem/`
  (keep `core/src/` and `core/build.gradle.kts`!).
- Files: `app/src/main/java/com/example/colorlink/ui/theme/Color.kt`, `Theme.kt`, `Type.kt`
  (the real theme is `core/.../ui/theme/ColorLinkTheme.kt`).
- File: `domain/src/main/java/com/example/colorlink/domain/repository/GameRepository.kt`.
- In root `build.gradle.kts` remove the line `alias(libs.plugins.ksp) apply false` (KSP is unused).

**0.3 Temporarily disable the broken test** (it is rewritten in Phase 7):
delete `app/src/test/java/com/example/colorlink/feature/gameplay/GameplayViewModelTest.kt`.

**Verify:**
```bash
./gradlew :app:assembleDebug :domain:testDebugUnitTest :data:testDebugUnitTest
```

---

## PHASE 1 — Toolchain & version catalog

**1.1** `gradle/wrapper/gradle-wrapper.properties`: set
`distributionUrl=https\://services.gradle.org/distributions/gradle-8.11.1-bin.zip`

**1.2** `gradle.properties` — replace the whole file with:
```properties
org.gradle.jvmargs=-Xmx4096m -Dfile.encoding=UTF-8
org.gradle.caching=true
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
# Kotlin/Native: don't fail if the installed Xcode is newer than Kotlin officially supports
kotlin.apple.xcodeCompatibility.nowarn=true
```

**1.3** `gradle/libs.versions.toml` — replace the whole file with the content below.
Entries marked `# LEGACY` keep the not-yet-migrated modules building; they are removed in Phase 8.

```toml
[versions]
agp = "8.7.3"
kotlin = "2.1.21"
compose-multiplatform = "1.8.2"
jetbrains-lifecycle = "2.9.1"
jetbrains-navigation = "2.9.0-beta03"
material-icons-extended = "1.7.3"
koin = "4.1.0"
kotlinx-coroutines = "1.10.2"
kotlinx-serialization = "1.8.1"
kotlinx-datetime = "0.6.2"
datastore = "1.1.7"
okio = "3.10.2"
androidx-core-ktx = "1.15.0"
androidx-core-splashscreen = "1.0.1"
androidx-activity-compose = "1.10.1"
androidx-work = "2.9.1"
junit = "4.13.2"
turbine = "1.2.0"
android-compileSdk = "35"
android-minSdk = "24"
android-targetSdk = "35"
# LEGACY (removed in Phase 8)
composeBom = "2024.04.01"
androidx-lifecycle-legacy = "2.8.7"
androidx-navigation-legacy = "2.8.5"
sdp = "1.1.1"
mockk = "1.13.11"

[libraries]
# --- Android-only (androidMain) ---
androidx-core-ktx = { module = "androidx.core:core-ktx", version.ref = "androidx-core-ktx" }
androidx-core-splashscreen = { module = "androidx.core:core-splashscreen", version.ref = "androidx-core-splashscreen" }
androidx-activity-compose = { module = "androidx.activity:activity-compose", version.ref = "androidx-activity-compose" }
androidx-work-runtime-ktx = { module = "androidx.work:work-runtime-ktx", version.ref = "androidx-work" }
koin-android = { module = "io.insert-koin:koin-android", version.ref = "koin" }

# --- Multiplatform ---
jetbrains-lifecycle-viewmodel-compose = { module = "org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "jetbrains-lifecycle" }
jetbrains-lifecycle-runtime-compose = { module = "org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose", version.ref = "jetbrains-lifecycle" }
jetbrains-navigation-compose = { module = "org.jetbrains.androidx.navigation:navigation-compose", version.ref = "jetbrains-navigation" }
compose-material-icons-extended = { module = "org.jetbrains.compose.material:material-icons-extended", version.ref = "material-icons-extended" }
koin-core = { module = "io.insert-koin:koin-core", version.ref = "koin" }
koin-compose = { module = "io.insert-koin:koin-compose", version.ref = "koin" }
koin-compose-viewmodel = { module = "io.insert-koin:koin-compose-viewmodel", version.ref = "koin" }
kotlinx-coroutines-core = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-core", version.ref = "kotlinx-coroutines" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "kotlinx-serialization" }
kotlinx-datetime = { module = "org.jetbrains.kotlinx:kotlinx-datetime", version.ref = "kotlinx-datetime" }
androidx-datastore-preferences-core = { module = "androidx.datastore:datastore-preferences-core", version.ref = "datastore" }
okio = { module = "com.squareup.okio:okio", version.ref = "okio" }

# --- Testing ---
kotlin-test = { module = "org.jetbrains.kotlin:kotlin-test", version.ref = "kotlin" }
kotlinx-coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version.ref = "kotlinx-coroutines" }
turbine = { module = "app.cash.turbine:turbine", version.ref = "turbine" }
junit = { module = "junit:junit", version.ref = "junit" }

# --- LEGACY (removed in Phase 8) ---
androidx-compose-bom = { module = "androidx.compose:compose-bom", version.ref = "composeBom" }
androidx-ui = { module = "androidx.compose.ui:ui" }
androidx-ui-graphics = { module = "androidx.compose.ui:ui-graphics" }
androidx-ui-tooling = { module = "androidx.compose.ui:ui-tooling" }
androidx-ui-tooling-preview = { module = "androidx.compose.ui:ui-tooling-preview" }
androidx-material3 = { module = "androidx.compose.material3:material3" }
androidx-material-icons-extended = { module = "androidx.compose.material:material-icons-extended" }
androidx-lifecycle-runtime-ktx = { module = "androidx.lifecycle:lifecycle-runtime-ktx", version.ref = "androidx-lifecycle-legacy" }
androidx-lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "androidx-lifecycle-legacy" }
androidx-navigation-compose = { module = "androidx.navigation:navigation-compose", version.ref = "androidx-navigation-legacy" }
koin-androidx-compose = { module = "io.insert-koin:koin-androidx-compose", version.ref = "koin" }
sdp-android = { module = "com.intuit.sdp:sdp-android", version.ref = "sdp" }
ssp-android = { module = "com.intuit.ssp:ssp-android", version.ref = "sdp" }
mockk = { module = "io.mockk:mockk", version.ref = "mockk" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
kotlin-multiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
compose-compiler = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
compose-multiplatform = { id = "org.jetbrains.compose", version.ref = "compose-multiplatform" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" } # LEGACY
```

**1.4** Root `build.gradle.kts` — replace with:
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.android) apply false // LEGACY, removed in Phase 8
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}
```

**1.5** Fix the existing module build files so they use the renamed catalog entries (still Android-only):
- `app/build.gradle.kts`: replace `"org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1"` → `libs.kotlinx.coroutines.test`,
  `"io.mockk:mockk:1.13.11"` → `libs.mockk`, `"app.cash.turbine:turbine:1.1.0"` → `libs.turbine`.
  Remove the `androidTestImplementation(libs.androidx.junit)` and `androidTestImplementation(libs.androidx.espresso.core)` lines (no androidTest sources exist).
- `data/build.gradle.kts`: same test replacements; replace `"androidx.datastore:datastore-preferences:1.1.1"` with
  `libs.androidx.datastore.preferences.core` **plus** add `implementation("androidx.datastore:datastore-preferences:1.1.7")` only if the build complains about `preferencesDataStoreFile` (it disappears in Phase 3 anyway).

**Verify:** `./gradlew :app:assembleDebug`

---

## PHASE 2 — `:domain` → KMP

**2.1** Move sources:
- `domain/src/main/java/**` → `domain/src/commonMain/kotlin/**` (same sub-paths).
- `domain/src/test/java/**` → `domain/src/commonTest/kotlin/**`.
- Delete the now-empty `domain/src/main` and `domain/src/test` folders.

**2.2** Replace `domain/build.gradle.kts` with:
```kotlin
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

kotlin {
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
            api(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

android {
    namespace = "com.example.colorlink.domain"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig { minSdk = libs.versions.android.minSdk.get().toInt() }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}
```
This template (plugins + `androidTarget` + iOS targets + `android {}` block) is reused by `:data` and `:core`.

**2.3** Rewrite `UpdateStreakUseCase.kt` (fixes B1 + bug X6):
```kotlin
package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime

class UpdateStreakUseCase(
    private val repository: UserStatsRepository,
    private val clock: Clock,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) {
    suspend operator fun invoke() {
        val stats = repository.getUserStats().first()
        val now = clock.now()
        val nowMillis = now.toEpochMilliseconds()
        val lastPlayed = stats.lastPlayedDate

        if (lastPlayed == null || lastPlayed == 0L) {
            repository.updateStreaks(1)
            repository.updateLastPlayedDate(nowMillis)
            return
        }

        val today = now.toLocalDateTime(timeZone).date
        val lastDay = Instant.fromEpochMilliseconds(lastPlayed).toLocalDateTime(timeZone).date
        val days = lastDay.daysUntil(today)

        when {
            days <= 0 -> return                                   // already played today
            days == 1 -> repository.updateStreaks(stats.streaks + 1) // consecutive calendar day
            else -> repository.updateStreaks(1)                  // streak broken
        }
        repository.updateLastPlayedDate(nowMillis)
    }
}
```

**2.4** Create `domain/src/commonMain/kotlin/com/example/colorlink/domain/usecase/SaveLevelProgressUseCase.kt` (fixes X8):
```kotlin
package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.datetime.Clock

/**
 * Saves a completed level. Never lowers previously earned stars or best moves.
 * @return the best move count after saving.
 */
class SaveLevelProgressUseCase(
    private val progressRepository: ProgressRepository,
    private val clock: Clock
) {
    suspend operator fun invoke(levelId: String, moves: Int, stars: Int): Int {
        val previous = progressRepository.getLevelProgress(levelId)
        val bestMoves = previous?.bestMoves?.let { minOf(it, moves) } ?: moves
        val bestStars = maxOf(previous?.stars ?: 0, stars)
        progressRepository.saveLevelProgress(
            LevelProgress(
                levelId = levelId,
                isCompleted = true,
                bestMoves = bestMoves,
                stars = bestStars,
                completedAtMillis = clock.now().toEpochMilliseconds()
            )
        )
        return bestMoves
    }
}
```
(If `LevelProgress` constructor parameter names differ, match the existing ones in `domain/model/LevelProgress.kt`.)

**2.5** `DomainModule.kt`: add `single<Clock> { Clock.System }` (import `kotlinx.datetime.Clock`), change
`factory { UpdateStreakUseCase(get()) }` → `factory { UpdateStreakUseCase(get(), get()) }`, and add
`factory { SaveLevelProgressUseCase(get(), get()) }`.

**2.6** Convert `GameplayValidatorTest.kt` (now in commonTest) to `kotlin.test`:
- `import org.junit.Test` → `import kotlin.test.Test`; `import org.junit.Assert.*` → explicit
  `import kotlin.test.assertEquals` / `assertTrue` / `assertFalse` / `assertNull` / `assertNotNull` / `assertIs` as used.
- JUnit's `assertEquals("message", expected, actual)` → `assertEquals(expected, actual, "message")`.
- Rename backtick test names with spaces to camelCase (e.g. `` `diagonal move is invalid` `` → `diagonalMoveIsInvalid`).

**2.7** Add `domain/src/commonTest/kotlin/com/example/colorlink/domain/usecase/UpdateStreakUseCaseTest.kt`
with a `FakeUserStatsRepository` (backed by a `MutableStateFlow<UserStats>`), a fixed clock
(`object : Clock { override fun now() = Instant.parse("2026-01-02T01:00:00Z") }`) and `TimeZone.UTC`. Tests:
1. `firstPlayStartsStreakAtOne`
2. `samePlayDayKeepsStreak`
3. `nextCalendarDayIncrementsStreakEvenIfLessThan24Hours` (last played `2026-01-01T23:00:00Z`) ← regression for X6
4. `gapOfTwoDaysResetsStreak`

Also add `SaveLevelProgressUseCaseTest.kt` with a `FakeProgressRepository` (in-memory map). Tests:
`firstCompletionSavesMovesAndStars`, `worseReplayKeepsBestStarsAndMoves`, `betterReplayUpdatesBestMoves`.

**Verify:**
```bash
./gradlew :domain:testDebugUnitTest :domain:compileKotlinIosSimulatorArm64 :app:assembleDebug
```

---

## PHASE 3 — `:data` → KMP

**3.1** Move sources:
- `data/src/main/java/**` → `data/src/commonMain/kotlin/**`
- `data/src/main/assets/levels/*.json` → `data/src/commonMain/composeResources/files/levels/*.json`
- `data/src/test/java/com/example/colorlink/data/mapper/LevelMapperTest.kt` → `data/src/commonTest/kotlin/com/example/colorlink/data/mapper/`
- `data/src/test/java/com/example/colorlink/data/repository/ProgressRepositoryImplTest.kt` → `data/src/androidUnitTest/kotlin/com/example/colorlink/data/repository/` (it uses JUnit `TemporaryFolder` + `java.io.File`, so it stays JVM-only)

**3.2** Replace `data/build.gradle.kts` with the Phase 2 template plus:
```kotlin
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform) // used ONLY for Compose Resources (bundled level JSON)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    // androidTarget { ... } + iosArm64() + iosSimulatorArm64() exactly as in Phase 2
    sourceSets {
        commonMain.dependencies {
            implementation(project(":domain"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.okio)
            implementation(libs.koin.core)
            implementation(compose.runtime)
            implementation(compose.components.resources)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        getByName("androidUnitTest").dependencies {
            implementation(libs.junit)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    packageOfResClass = "com.example.colorlink.data.resources"
    publicResClass = false
}

android { namespace = "com.example.colorlink.data" /* rest as in Phase 2 template */ }
```

**3.3** Create `data/src/commonMain/kotlin/com/example/colorlink/data/assets/LevelAssetReader.kt`:
```kotlin
package com.example.colorlink.data.assets

import com.example.colorlink.data.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** Reads a bundled level pack JSON. Interface so tests can supply JSON without resources. */
interface LevelAssetReader {
    suspend fun readPack(packId: String): String
}

internal class ComposeResourcesLevelAssetReader : LevelAssetReader {
    @OptIn(ExperimentalResourceApi::class)
    override suspend fun readPack(packId: String): String =
        Res.readBytes("files/levels/$packId.json").decodeToString()
}
```

**3.4** Rewrite `LevelRepositoryImpl.kt` (fixes B3 + X7). Keep the existing `getLevel` lookup logic
(`level_<n>` → by number, else by id) exactly; only change the source + add caching:
```kotlin
class LevelRepositoryImpl(
    private val assetReader: LevelAssetReader,
    private val json: Json
) : LevelRepository {

    private val cache = mutableMapOf<String, List<Level>>()
    private val mutex = Mutex()

    override suspend fun getLevel(levelId: String): Level {
        val levels = PACK_IDS.flatMap { getLevelsByPack(it) }
        // ... existing lookup code unchanged ...
    }

    override suspend fun getLevelsByPack(packId: String): List<Level> = mutex.withLock {
        cache[packId]?.let { return@withLock it }
        val loaded = loadPack(packId)
        if (loaded.isNotEmpty()) cache[packId] = loaded // never cache failures
        loaded
    }

    private suspend fun loadPack(packId: String): List<Level> = withContext(Dispatchers.IO) {
        try {
            json.decodeFromString<LevelPackDto>(assetReader.readPack(packId)).levels.map { it.toDomain() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    private companion object {
        val PACK_IDS = listOf("classic", "easy", "medium", "hard")
    }
}
```
Imports: `kotlinx.coroutines.Dispatchers`, `kotlinx.coroutines.IO`, `kotlinx.coroutines.withContext`,
`kotlinx.coroutines.sync.Mutex`, `kotlinx.coroutines.sync.withLock`, `kotlin.coroutines.cancellation.CancellationException`.
Remove `android.content.Context`.

**3.5** Create `data/src/commonMain/kotlin/com/example/colorlink/data/datastore/DataStoreFactory.kt`:
```kotlin
package com.example.colorlink.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

internal const val DATA_STORE_FILE_NAME = "colorlink_storage.preferences_pb"

internal fun createDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })
```

**3.6** Platform DataStore modules:

`data/src/commonMain/kotlin/com/example/colorlink/data/di/PlatformDataModule.kt`:
```kotlin
package com.example.colorlink.data.di

import org.koin.core.module.Module

internal expect val platformDataModule: Module
```

`data/src/androidMain/kotlin/com/example/colorlink/data/di/PlatformDataModule.android.kt`:
```kotlin
package com.example.colorlink.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.example.colorlink.data.datastore.DATA_STORE_FILE_NAME
import com.example.colorlink.data.datastore.createDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDataModule: Module = module {
    single<DataStore<Preferences>> {
        // MUST equal the pre-KMP location (preferencesDataStoreFile("colorlink_storage"))
        // so existing Android users keep their progress and settings.
        createDataStore {
            androidContext().filesDir.resolve("datastore/$DATA_STORE_FILE_NAME").absolutePath
        }
    }
}
```

`data/src/iosMain/kotlin/com/example/colorlink/data/di/PlatformDataModule.ios.kt`:
```kotlin
package com.example.colorlink.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.example.colorlink.data.datastore.DATA_STORE_FILE_NAME
import com.example.colorlink.data.datastore.createDataStore
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
internal actual val platformDataModule: Module = module {
    single<DataStore<Preferences>> {
        createDataStore {
            val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
                directory = NSDocumentDirectory,
                inDomain = NSUserDomainMask,
                appropriateForURL = null,
                create = false,
                error = null
            )
            requireNotNull(documentDirectory).path + "/$DATA_STORE_FILE_NAME"
        }
    }
}
```

**3.7** Rewrite `DataModule.kt`:
```kotlin
val dataModule = module {
    includes(platformDataModule)

    single {
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            isLenient = true
        }
    }
    single<LevelAssetReader> { ComposeResourcesLevelAssetReader() }
    single<LevelRepository> { LevelRepositoryImpl(get(), get()) }
    single<ProgressRepository> { ProgressRepositoryImpl(get(), get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    single<UserStatsRepository> { UserStatsRepositoryImpl(get()) }
}
```
Remove all `androidx.datastore.preferences.preferencesDataStoreFile`, `PreferenceDataStoreFactory`, and `androidContext` imports from this file.
The other repository implementations (`ProgressRepositoryImpl`, `SettingsRepositoryImpl`, `UserStatsRepositoryImpl`) need **no changes**.

**3.8** Tests:
- `LevelMapperTest` → convert to `kotlin.test` exactly as in step 2.6.
- Add `data/src/commonTest/kotlin/com/example/colorlink/data/repository/LevelRepositoryImplTest.kt` using a
  `FakeLevelAssetReader(mapOf("classic" to "<small JSON pack string>"))`. Tests:
  `parsesPackIntoDomainLevels`, `getLevelByNumberPrefix` (`"level_1"`), `unknownPackReturnsEmptyList`,
  `secondCallUsesCache` (fake counts `readPack` calls → expect 1).
- `ProgressRepositoryImplTest` (androidUnitTest): keep JUnit. If `PreferenceDataStoreFactory.create(scope, produceFile = { File })`
  no longer resolves, switch to `PreferenceDataStoreFactory.createWithPath(scope = testScope, produceFile = { File(...).absolutePath.toPath() })`.

**Verify:**
```bash
./gradlew :data:testDebugUnitTest :data:compileKotlinIosSimulatorArm64 :app:assembleDebug
```
Then 🧑 HUMAN STEP: install the debug build over a previously installed build and confirm completed levels/settings are still there (DataStore path preserved).

---

## PHASE 4 — `:core` → KMP

**4.1** Move `core/src/main/java/**` → `core/src/commonMain/kotlin/**`.

**4.2** Replace `core/build.gradle.kts` with the Phase 2 template plus:
```kotlin
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    // androidTarget { ... } + iosArm64() + iosSimulatorArm64() exactly as in Phase 2
    sourceSets {
        commonMain.dependencies {
            implementation(project(":domain"))
            api(compose.runtime)
            api(compose.foundation)
            api(compose.ui)
            api(compose.material3)
            api(compose.components.resources)
            api(compose.components.uiToolingPreview)
            api(libs.compose.material.icons.extended)
            api(libs.jetbrains.lifecycle.viewmodel.compose)
            api(libs.jetbrains.lifecycle.runtime.compose)
            api(libs.koin.core)
            api(libs.koin.compose)
            api(libs.koin.compose.viewmodel)
            api(libs.kotlinx.coroutines.core)
        }
    }
}

android { namespace = "com.example.colorlink.core" /* rest as in Phase 2 template */ }
```

**4.3** `StateViewModel.kt`: **no code change** (the JetBrains lifecycle artifact provides
`androidx.lifecycle.ViewModel` and `viewModelScope` in common code with the same package).

**4.4** Replace `core/.../ui/theme/ScalableUnits.kt` (fixes B5). Keeps the exact same `sdp()`/`ssp()`
signatures so **no call site changes**. The `sdp` library scales by `smallestWidthDp / 300`; we reproduce that:
```kotlin
package com.example.colorlink.core.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Scale factor = smallest screen side (dp) / 300, matching the former sdp/ssp libraries. */
val LocalUiScale = staticCompositionLocalOf { 1.2f } // 360dp phone default (used by previews)

private const val SDP_BASE_WIDTH_DP = 300f

@Composable
fun ProvideUiScale(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val smallestSide = minOf(maxWidth.value, maxHeight.value)
        CompositionLocalProvider(LocalUiScale provides smallestSide / SDP_BASE_WIDTH_DP) {
            content()
        }
    }
}

@Composable
@ReadOnlyComposable
fun Int.sdp(): Dp = (this * LocalUiScale.current).dp

@Composable
@ReadOnlyComposable
fun Int.ssp(): TextUnit = (this * LocalUiScale.current).sp
```

**4.5** `ColorLinkTheme.kt`: wrap the body in `ProvideUiScale { ... }` so `colorLinkTypography()` and
`colorLinkSpacing()` are computed **inside** it:
```kotlin
@Composable
fun ColorLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    ProvideUiScale {
        val colors = DarkColorPalette
        val typography = colorLinkTypography()
        val spacing = colorLinkSpacing()
        CompositionLocalProvider(
            LocalColorLinkColors provides colors,
            LocalColorLinkTypography provides typography,
            LocalColorLinkSpacing provides spacing,
            LocalColorLinkShapes provides ColorLinkShapes(),
            content = content
        )
    }
}
```

**4.6** Fix any remaining compile errors in `core` by replacing Android-only imports with their common
equivalents (package names are the same for Compose, Material3, icons, lifecycle). Do **not** change visuals.

**4.7** Temporary bridge so the still-Android-only `:app` keeps compiling: in `app/build.gradle.kts` `dependencies {}` add
```kotlin
implementation(libs.koin.androidx.compose)          // TEMP – removed in Phase 5
implementation(libs.androidx.navigation.compose)    // TEMP – removed in Phase 5
implementation(libs.androidx.lifecycle.runtime.compose) // TEMP – removed in Phase 5
```

**Verify:**
```bash
./gradlew :core:compileKotlinIosSimulatorArm64 :app:assembleDebug
```

---

## PHASE 5 — `:app` → KMP (shared UI)

### 5.1 Move files
- Everything in `app/src/main/java/**` → `app/src/commonMain/kotlin/**`, **except** these four, which go to
  `app/src/androidMain/kotlin/` (same sub-paths):
  - `com/example/colorlink/MainActivity.kt`
  - `com/example/colorlink/ColorLinkApplication.kt`
  - `com/example/colorlink/feature/settings/notifications/NotificationWorker.kt`
  - `com/example/colorlink/feature/settings/notifications/ScheduleNotificationsUseCaseImpl.kt`
- `app/src/main/AndroidManifest.xml` → `app/src/androidMain/AndroidManifest.xml`
- `app/src/main/res/` → `app/src/androidMain/res/`
- **Copy** (don't move) `app/src/androidMain/res/drawable/flow_logo.xml` → `app/src/commonMain/composeResources/drawable/flow_logo.xml`
  (Android splash theme still needs the original).
- Delete the empty `app/src/main` and `app/src/test` folders.

### 5.2 Replace `app/build.gradle.kts`
```kotlin
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core"))
            implementation(project(":domain"))
            implementation(project(":data"))
            implementation(libs.jetbrains.navigation.compose)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.core.splashscreen)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.work.runtime.ktx)
            implementation(libs.koin.android)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

android {
    namespace = "com.example.colorlink"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.colorlink"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        vectorDrawables { useSupportLibrary = true }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    debugImplementation(compose.uiTooling)
}

compose.resources {
    packageOfResClass = "com.example.colorlink.resources"
    publicResClass = false
}
```
(The Phase 4 TEMP bridge dependencies are gone with this replacement — that is intended.)

### 5.3 Koin imports (fixes B7) — in every file under `app/src/commonMain`
- `import org.koin.androidx.compose.koinViewModel` → `import org.koin.compose.viewmodel.koinViewModel`
- `import org.koin.androidx.viewmodel.dsl.viewModel` → `import org.koin.core.module.dsl.viewModel`
- `collectAsStateWithLifecycle` import stays `androidx.lifecycle.compose.collectAsStateWithLifecycle` (now from the KMP artifact).

### 5.4 Platform app module (fixes B11)
Create `app/src/commonMain/kotlin/com/example/colorlink/di/PlatformAppModule.kt`:
```kotlin
package com.example.colorlink.di

import org.koin.core.module.Module

expect val platformAppModule: Module
```
Create `app/src/androidMain/kotlin/com/example/colorlink/di/PlatformAppModule.android.kt`:
```kotlin
package com.example.colorlink.di

import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import com.example.colorlink.feature.settings.notifications.ScheduleNotificationsUseCaseImpl
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAppModule: Module = module {
    factory<ScheduleNotificationsUseCase> { ScheduleNotificationsUseCaseImpl(androidContext()) }
}
```
(The iOS actual is created in Phase 6 — until then `:app` iOS compilation is expected to fail; Android must pass.)

In `feature/settings/di/SettingsModule.kt` remove the `ScheduleNotificationsUseCase` binding and the
`androidContext` import; keep only `viewModel { SettingsViewModel(get(), get(), get()) }`.

### 5.5 Shared Koin start
Create `app/src/commonMain/kotlin/com/example/colorlink/di/KoinInit.kt`:
```kotlin
package com.example.colorlink.di

import com.example.colorlink.core.di.coreModule
import com.example.colorlink.data.di.dataModule
import com.example.colorlink.domain.di.domainModule
import com.example.colorlink.feature.gameplay.di.gameplayModule
import com.example.colorlink.feature.home.di.homeModule
import com.example.colorlink.feature.levelselection.di.levelSelectionModule
import com.example.colorlink.feature.onboarding.di.onboardingModule
import com.example.colorlink.feature.settings.di.settingsModule
import com.example.colorlink.feature.splash.di.splashModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

fun initKoin(platformConfig: KoinAppDeclaration = {}) {
    startKoin {
        platformConfig()
        modules(
            coreModule,
            domainModule,
            dataModule,
            platformAppModule,
            splashModule,
            onboardingModule,
            homeModule,
            levelSelectionModule,
            gameplayModule,
            settingsModule
        )
    }
}
```
Rewrite `ColorLinkApplication.kt` (androidMain):
```kotlin
class ColorLinkApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidLogger()
            androidContext(this@ColorLinkApplication)
        }
    }
}
```

### 5.6 Shared root composable
Create `app/src/commonMain/kotlin/com/example/colorlink/App.kt`:
```kotlin
package com.example.colorlink

import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.ui.navigation.AppNavHost

@Composable
fun App() {
    ColorLinkTheme {
        val navController = rememberNavController()
        AppNavHost(navController = navController)
    }
}
```
In `MainActivity.kt` replace the `setContent { ... }` body with `setContent { App() }` (keep
`installSplashScreen()` and `enableEdgeToEdge()`).

### 5.7 Type-safe navigation (fixes B8, X9)
Replace `ui/navigation/Screen.kt` with `ui/navigation/AppDestination.kt` (delete `Screen.kt`):
```kotlin
package com.example.colorlink.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppDestination {
    @Serializable data object Splash : AppDestination
    @Serializable data object Onboarding : AppDestination
    @Serializable data object Home : AppDestination
    @Serializable data object LevelSelection : AppDestination
    @Serializable data class Gameplay(val levelId: String) : AppDestination
    @Serializable data object Settings : AppDestination
}

/** Bottom-navigation tabs. ViewModels use this instead of route strings. */
enum class MainTab { Home, Levels, Settings }
```

Update `AppNavHost.kt` mechanically — keep every callback and its behaviour, only change the route API:

| Before | After |
|--------|-------|
| `startDestination = Screen.Splash.route` | `startDestination = AppDestination.Splash` |
| `composable(Screen.Home.route) { ... }` | `composable<AppDestination.Home> { ... }` |
| `navController.navigate(Screen.Home.route) { ... }` | `navController.navigate(AppDestination.Home) { ... }` |
| `popUpTo(Screen.Splash.route) { inclusive = true }` | `popUpTo<AppDestination.Splash> { inclusive = true }` |
| `Screen.Gameplay.createRoute(id)` | `AppDestination.Gameplay(id)` |
| `composable(Screen.Gameplay.route) { entry -> val levelId = entry.arguments?.getString("levelId") ?: "level_1"` | `composable<AppDestination.Gameplay> { entry -> val levelId = entry.toRoute<AppDestination.Gameplay>().levelId` |

Imports: `androidx.navigation.compose.composable`, `androidx.navigation.toRoute`.

Replace route strings in the bottom nav and ViewModels:
- `ui/components/MainNavigation.kt` → change `ColorLinkMainBottomNavBar` signature to
  `(currentTab: MainTab, onTabClick: (MainTab) -> Unit, modifier: Modifier = Modifier)`.
  Build items with `BottomNavItem("Home", Icons.Default.Home, MainTab.Home.name)`, etc. (the core
  `BottomNavItem.route` string now holds the tab name — **do not change the core component**), pass
  `currentRoute = currentTab.name`, and in `onItemClick` do
  `val tab = MainTab.valueOf(item.route); if (tab != currentTab) onTabClick(tab)`.
- `HomeContract`, `LevelSelectionContract`, `SettingsContract`: `data class TabClicked(val route: String)` → `data class TabClicked(val tab: MainTab)`.
- `HomeScreen`, `LevelSelectionScreen`, `SettingsScreen`: `currentRoute = Screen.X.route` → `currentTab = MainTab.X`;
  `onNavigate = { route -> onIntent(XIntent.TabClicked(route)) }` → `onTabClick = { tab -> onIntent(XIntent.TabClicked(tab)) }`.
- `HomeViewModel`, `LevelSelectionViewModel`, `SettingsViewModel`: replace the `when (intent.route)` blocks with
  `when (intent.tab)` over `MainTab` (`MainTab.Home`, `MainTab.Levels`, `MainTab.Settings`), emitting the **same events**
  as before; the current tab's own branch does nothing (`-> Unit`). In `HomeViewModel` drop the
  `Screen.DailyPuzzle.route` branch (Daily Puzzle is not a tab; leave any other Daily Puzzle intent untouched).
  Remove all `import ...ui.navigation.Screen` lines.

### 5.8 GameplayViewModel (fixes B2, X8)
- Replace `import java.util.Stack` and `private val history = Stack<List<ColorPath>>()` with
  `private val history = ArrayDeque<List<ColorPath>>()`; `history.push(x)` → `history.addLast(x)`;
  `history.pop()` → `history.removeLast()`. `clear()` / `isNotEmpty()` stay.
- Add constructor parameter `private val saveLevelProgressUseCase: SaveLevelProgressUseCase` (last position).
- Replace the body of `saveProgress(stars: Int)` with:
  ```kotlin
  val level = state.value.level ?: return
  launchSafely {
      val newBest = saveLevelProgressUseCase(
          levelId = level.id,
          moves = state.value.moveCount,
          stars = stars
      )
      updateState { copy(bestMoves = newBest) }
  }
  ```
  `progressRepository` stays (still used for reading progress in `loadLevel`).
- `feature/gameplay/di/GameplayModule.kt`: add one more `get()` to the `GameplayViewModel(...)` call.

### 5.9 Remaining small fixes
- `feature/gameplay/GameplayScreen.kt` (B10): in the time-format function replace
  `return "%d:%02d".format(m, s)` with `return "$m:${s.toString().padStart(2, '0')}"`.
- `feature/splash/SplashScreen.kt` (B9): replace `painterResource(id = R.drawable.flow_logo)` with
  `painterResource(Res.drawable.flow_logo)`; imports: `org.jetbrains.compose.resources.painterResource`,
  `com.example.colorlink.resources.Res`, `com.example.colorlink.resources.flow_logo`; remove
  `import com.example.colorlink.R` and `import androidx.compose.ui.res.painterResource`.
- Previews (B12): `import androidx.compose.ui.tooling.preview.Preview` → `import org.jetbrains.compose.ui.tooling.preview.Preview`,
  and remove arguments: `@Preview(showBackground = true, ...)` → `@Preview` (the common annotation has no parameters).
- Any other compile error in `commonMain`: it will be an Android-only import — replace it per §2.4. Do not change behaviour.

**Verify:**
```bash
./gradlew :app:assembleDebug
```
🧑 HUMAN STEP: run on an Android device/emulator. Check: splash → onboarding/home, level list, play and
finish a level, stars saved, bottom nav tabs, settings toggles persist after restart, UI sizes look the same as before.

---

## PHASE 6 — iOS entry point

**6.1** Create `app/src/iosMain/kotlin/com/example/colorlink/di/PlatformAppModule.ios.kt`:
```kotlin
package com.example.colorlink.di

import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import org.koin.core.module.Module
import org.koin.dsl.module

/** TODO(ios-notifications): implement daily reminder with UNUserNotificationCenter. */
private class NoOpScheduleNotificationsUseCase : ScheduleNotificationsUseCase {
    override fun invoke(enabled: Boolean) = Unit
}

actual val platformAppModule: Module = module {
    factory<ScheduleNotificationsUseCase> { NoOpScheduleNotificationsUseCase() }
}
```

**6.2** Create `app/src/iosMain/kotlin/com/example/colorlink/MainViewController.kt`:
```kotlin
package com.example.colorlink

import androidx.compose.ui.window.ComposeUIViewController
import com.example.colorlink.di.initKoin
import platform.UIKit.UIViewController

private var isKoinStarted = false

@Suppress("FunctionName", "unused") // called from Swift: MainViewControllerKt.MainViewController()
fun MainViewController(): UIViewController {
    if (!isKoinStarted) {
        initKoin()
        isKoinStarted = true
    }
    return ComposeUIViewController { App() }
}
```

**Verify** (macOS with Xcode installed):
```bash
./gradlew :app:assembleDebug :app:linkDebugFrameworkIosSimulatorArm64
```

---

## PHASE 6b — `iosApp` Xcode host (🧑 HUMAN-ASSISTED)

An Xcode project can't be reliably hand-written, so generate it from the official template:

1. 🧑 Generate a throw-away project with the Kotlin Multiplatform wizard (https://kmp.jetbrains.com or
   Android Studio → *New Project → Kotlin Multiplatform*): name `ColorLink`, package `com.example.colorlink`,
   platforms **Android + iOS**, iOS UI **shared with Compose Multiplatform**.
2. 🧑 Copy **only** its `iosApp/` folder into this repo's root. Discard the rest.
3. Agent: in `iosApp/iosApp.xcodeproj/project.pbxproj`, replace every `:composeApp:embedAndSignAppleFrameworkForXcode`
   with `:app:embedAndSignAppleFrameworkForXcode`. Make sure Swift code imports `ComposeApp` and calls
   `MainViewControllerKt.MainViewController()` (matches `baseName = "ComposeApp"` and our file name).
4. Agent: in `iosApp/Configuration/Config.xcconfig` set `PRODUCT_NAME=Color Link` and
   `PRODUCT_BUNDLE_IDENTIFIER=com.example.colorlink.ColorLink`. Leave `TEAM_ID` for the developer.
5. Agent: confirm `iosApp/iosApp/Info.plist` contains `CADisableMinimumFrameDurationOnPhone = true`
   (Compose crashes on start without it; the template includes it).
6. Agent: append to `.gitignore`:
   ```gitignore
   .kotlin/
   iosApp/**/xcuserdata/
   iosApp/**/*.xcworkspace/xcuserdata/
   iosApp/build/
   ```
7. 🧑 Open `iosApp/iosApp.xcodeproj` in Xcode, choose an iPhone simulator, Run.
   Check the same flows as the Android HUMAN STEP in Phase 5, plus: content respects the notch/home
   indicator, and progress survives an app restart.

---

## PHASE 7 — Tests

**7.1** Recreate `app/src/commonTest/kotlin/com/example/colorlink/feature/gameplay/GameplayViewModelTest.kt`
**without mocks** (fixes X5): use the real, pure use cases from `:domain` and small fakes:
- `FakeLevelRepository(levels: Map<String, Level>)`
- `FakeProgressRepository` (in-memory map)
- `FakeUserStatsRepository` (`MutableStateFlow<UserStats>`)
- a fixed `Clock`

Put fakes in `app/src/commonTest/kotlin/com/example/colorlink/fakes/`. Use a tiny 2×2 or 3×3 `Level`
whose dots make a trivial solution. Setup: `Dispatchers.setMain(UnconfinedTestDispatcher())`,
teardown: `Dispatchers.resetMain()`. Tests (camelCase names):
1. `loadLevelPutsLevelInState`
2. `startPathOnDotCreatesActivePath`
3. `draggingToMatchingDotCompletesPath`
4. `fillingBoardCompletesLevelAndSavesProgress` (assert `isCompleted`, and `FakeProgressRepository` has the level)
5. `undoRestoresPreviousPaths`
6. `restartClearsPathsAndMoves`

Do not call `advanceUntilIdle()` — the gameplay timer is an infinite loop and would hang the test.

**7.2** Run everything:
```bash
./gradlew :domain:allTests :data:allTests :app:testDebugUnitTest
```
(`allTests` runs commonTest on Android-JVM **and** the iOS simulator.)

---

## PHASE 8 — Cleanup & documentation

**8.1** Remove every `# LEGACY` line from `gradle/libs.versions.toml` and the `kotlin-android` line from
root `build.gradle.kts`. Run `./gradlew :app:assembleDebug :app:linkDebugFrameworkIosSimulatorArm64` — must still pass.

**8.2** Confirm with a search that no file under any `src/commonMain` contains: `import android.`, `import java.`,
`org.koin.android`, `org.koin.androidx`, `System.currentTimeMillis`, `.format(`, `com.example.colorlink.R`.

**8.3** Update `AGENTS.md` (edit only these parts):
- Project role: "production-ready **Kotlin Multiplatform (Android + iOS)** app using Kotlin, **Compose Multiplatform**, …".
- Module responsibilities: add that each module is KMP with `commonMain`/`androidMain`/`iosMain`; update all
  recommended package paths from `src/main/java/...` to `src/commonMain/kotlin/...`.
- Add a new section **"Kotlin Multiplatform rules"** containing the 6 rules from §2.4 of this document plus:
  "Android-only code lives in `androidMain`; iOS-only in `iosMain`; the Xcode host in `iosApp/` contains no app logic."
- Data layer rules: level JSON path becomes `data/src/commonMain/composeResources/files/levels/`
  (Compose Resources is used in `:data` only to read bundled files).
- Dependency injection: Koin is started via `initKoin()` in `:app` commonMain; platform bindings live in
  `platformAppModule` / `platformDataModule`.
- UI rules example: `koinViewModel` import is `org.koin.compose.viewmodel.koinViewModel`.
- Testing expectations: shared tests use `kotlin.test` + fakes in `commonTest`.

**8.4** Update `docs/architecture.md`: replace the sections **"Dependency direction"**, **"Recommended modules"**
and **"Package structure"** with §2.2 and §2.3 of this document (the 4-module KMP layout). Leave the other sections as they are.

**Final verify:**
```bash
./gradlew clean :app:assembleDebug :app:linkDebugFrameworkIosSimulatorArm64 :domain:allTests :data:allTests :app:testDebugUnitTest
```

---

## PHASE 9 — FOLLOW-UP (do NOT do as part of this migration)

Separate task, after Phases 0–8 are merged:
- Upgrade toolchain to current stable (Kotlin 2.5.x, Compose Multiplatform 1.13.x, AGP 9.x, Gradle ≥ 9.1).
  AGP 9 does not support `com.android.library` in KMP modules: library modules switch to
  `com.android.kotlin.multiplatform.library`, the Android app entry moves to a separate `:androidApp` module, and
  the `kotlin-android` plugin is no longer used (built-in Kotlin). Follow JetBrains' AGP 9 migration guide.
  Also do this if iOS linking fails because the installed Xcode is too new for Kotlin 2.1.21.
- Implement iOS daily reminders (`UNUserNotificationCenter`) replacing the no-op.
- Add a custom font (Quicksand) via Compose Resources (`core/src/commonMain/composeResources/font/`).
- Optional: desktop target (`jvm("desktop")`) — the architecture already supports it.

---

## Troubleshooting

| Symptom | Fix |
|---------|-----|
| `Unresolved reference: IO` on `Dispatchers.IO` in common code | add `import kotlinx.coroutines.IO` |
| `Unresolved reference: Res` | Gradle sync, then build once (Res is generated); check `packageOfResClass` import path |
| `Res.readBytes` opt-in error | add `@OptIn(ExperimentalResourceApi::class)` |
| `Duplicate JVM class name ...Kt` | rename the `actual` file with `.android.kt` / `.ios.kt` suffix |
| `Expected ... has no actual declaration in module ... for Native` | the `iosMain` actual is missing — expected until Phase 6 for `platformAppModule` |
| Koin `NoDefinitionFoundException` for `Clock` / `DataStore` | `domainModule` must have `single<Clock>`; `dataModule` must `includes(platformDataModule)` |
| Android user progress missing after update | DataStore path changed — must be `filesDir/datastore/colorlink_storage.preferences_pb` |
| iOS app crashes on launch mentioning `CADisableMinimumFrameDurationOnPhone` | add it as `true` to `iosApp/iosApp/Info.plist` |
| `koinViewModel` or `viewModel {}` not found | wrong import, see 5.3 |
| `@Preview` parameter errors | common `@Preview` has no parameters — use bare `@Preview` |
| Test hangs | the gameplay timer loop — don't call `advanceUntilIdle()`; use `UnconfinedTestDispatcher` for Main |
| Manifest/res not found in `:app` | files must be at `app/src/androidMain/AndroidManifest.xml` and `app/src/androidMain/res/` |

## Definition of done
- [ ] Android: `:app:assembleDebug` passes; the app behaves exactly as before; existing users keep progress.
- [ ] iOS: `:app:linkDebugFrameworkIosSimulatorArm64` passes; app runs in the simulator from `iosApp/`.
- [ ] All tests green: `:domain:allTests :data:allTests :app:testDebugUnitTest`.
- [ ] No Android/JVM-only imports in any `commonMain` (8.2 search is empty).
- [ ] `:domain` has no `androidMain`/`iosMain` source folders.
- [ ] `AGENTS.md` and `docs/architecture.md` describe the KMP structure.
