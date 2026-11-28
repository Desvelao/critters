# AGENTS.md

Guidance for AI coding agents working in this repository. `README.md` is for humans.

## What this is

A native Android virtual-pet app (Kotlin, Jetpack Compose, Material 3) built as two product flavors from one
codebase: **Classic** (buttons, mini-games, strict care) and **Life** (a pet that reflects real habits, never dies).

## Hard constraints (do not break)

1. **Docker-only toolchain.** Never ask the user to install Java, Gradle, Android Studio or SDK packages on the
   host. Every build, test and `adb` command runs through `docker compose run --rm dev ...` (or `make`).
2. **Name only in `app.properties`.** The app name, id and URL are build parameters kept in the tracked
   `app.properties`. Do not hard-code the name in code, resources or docs: read it from `R.string.app_name` /
   `BuildConfig`. Internal names stay neutral (`App`, `app.critters`, `android-dev`).
3. **Native only.** No cross-platform frameworks, no WebView.
4. Do not commit secrets: `release.jks` and `keystore.properties` are git-ignored. Check `git status` before
   committing, and never `git add -A` blindly.
5. **Changelog.** Every user-visible change adds a line under `[Unreleased]` in `CHANGELOG.md`. CI
   (`.github/workflows/release.yml`) builds on GitHub's runner, not in Docker; the Docker-only rule is about the
   user's host. When a release is tagged, its entries move from `[Unreleased]` to a `## [x.y.z] - date` heading
   and `[Unreleased]` starts empty.

## Commands

```bash
make image      # once, and after Dockerfile changes
make check      # the standard check: unit tests (both editions) and lint
make dev        # debug APKs of both editions (dev-classic / dev-life for one) in dist/<app>-<edition>-<version>-<yyyymmddhhmm>.apk (versionName `<version>-YYYYMMDDHHmm`, versionCode `yyMMddHH`)
make install    # both editions, side by side (install-classic / install-life)
make release    # signed APKs and AABs for both editions; needs signing (README)
```

`RUN` defaults to the Docker wrapper; CI calls `make check RUN=` and `make release RUN=` so both use the same
Gradle commands. Keep the Makefile and the workflow in sync.

A change is done when tests pass, `lint` reports **0 errors**, and the release build still builds. Do not chain
`git commit` after a check with `&&` through a pipe or `grep`: a failed build can still let the commit run.

## Layout

```
core/sim/         pure Kotlin/JVM: PetState, simulate(), RuleSet (ClassicRules, LifeRules), JUnit tests
core/creatures/   pure Kotlin/JVM: species specs and expressions
core/ui/          Kawaii theme, Fredoka font, shared components, vector creature renderer
core/data/        Room (schemas in core/data/schemas), DataStore settings, PetRepository, Hilt module
feature/home/     shared home screen, driven by a flavor-provided HomeConfig
feature/dex/      Critter Dex
feature/notify/   reminder scheduling (WorkManager) and notifications
feature/minigames/  Classic only: the coin-earning mini-games
feature/signals/  Life only: focus sessions, bedtime ritual, breathing
feature/journal/  Life only: mood check-in and journal
feature/nfc/      Life only: routines (manage, history, manual Done) and NFC tag writing and handling
app/              application (namespace app.critters), flavors `classic` and `life`
  src/main/       App, MainActivity, navigation, settings
  src/classic/    FlavorModule (ClassicRules, HomeConfig), flavorDestinations, FlavorSettings
  src/life/       the same three symbols for Life
```

Both flavor source sets must define `FlavorPalette`, `flavorDestinations` and `FlavorSettings` in
`app.critters.flavor`; shared code calls them without knowing which flavor is running.

Keep domain logic in `core` and out of the UI. All randomness and time go through injected
dependencies so tests are deterministic.

## Conventions
- **Database:** Room lives in `:core:data` (`core/data/schemas/` holds the exported schema). Any schema change needs a
  version bump and a real `Migration`; never use destructive migration. Commit the exported schema.
- **Dependency injection:** Hilt. `App` is `@HiltAndroidApp` and `MainActivity` is `@AndroidEntryPoint`; add
  `@HiltViewModel` view models and `@Module`s as the app grows.
- **UI text** lives in string resources. The app name comes from `R.string.app_name`, never hard-coded.
- **Accessibility:** touch targets at least 48dp, `contentDescription` on icon-only controls, and never colour as
  the only cue.

## Gotchas

- AGP 9 has built-in Kotlin: do not apply `org.jetbrains.kotlin.android`. `compileSdk` and `targetSdk` are 37;
  `minSdk` is 26.
- The launcher icon folder must stay `mipmap-anydpi-v26`. Lint suggests `mipmap-anydpi`, but that breaks the build.
- Paint the background behind the system bars (the root `Surface` fills the window; only content is inset),
  otherwise the light theme shows dark bars.
- The debug and release builds use different signatures: uninstall one before installing the other.
- A released keystore cannot be regenerated. Never delete or overwrite `release.jks`.

## App parameters

`APP_NAME`, `APP_ID`, `APP_URL`, `APP_VERSION_NAME`, `APP_VERSION_CODE` come from, in order: a `-P` Gradle property,
an environment variable, the tracked `app.properties` (holds `APP_NAME`, `APP_ID`, `APP_URL` only; the versions are
set by the release workflow), then the default in `app/build.gradle.kts`. Signing uses `SIGNING_KEYSTORE`,
`SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` or `keystore.properties`.
