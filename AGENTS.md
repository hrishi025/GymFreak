# AGENTS.md

Android app (Kotlin, Jetpack Compose, Material 3, Room). See README.md for architecture.

## Commands (run from repo root, Git Bash on Windows)

- Debug build: `./gradlew :app:assembleDebug` -> `app/build/outputs/apk/debug/app-debug.apk`
- Release APK (R8 minified, upload-key signed): `./gradlew :app:assembleRelease`
- Release App Bundle for Play: `./gradlew :app:bundleRelease` -> `app/build/outputs/bundle/release/app-release.aab`
- Unit tests: `./gradlew :app:testDebugUnitTest`
- Install on device: `./gradlew :app:installDebug` (or `adb install -r app/build/outputs/apk/debug/app-debug.apk`)
- Regenerate bundled exercise library: `python tools/build_exercise_library.py` (needs ffmpeg + internet)

Verification before finishing a change: `./gradlew :app:testDebugUnitTest :app:assembleDebug`.

## Notes

- `local.properties` must use forward slashes: `sdk.dir=C:/Users/user/AppData/Local/Android/Sdk`.
- AGP 9 uses built-in Kotlin: do NOT apply `org.jetbrains.kotlin.android` in the app module (root declares it `apply false` only to pin the KGP version).
- Libraries require `compileSdk = 37`; targetSdk is 36.
- Room schemas are exported to `app/schemas/`; any entity change needs a DB version bump + migration.
- DI is manual via `AppContainer` (`GymFreakApp.container`); ViewModels are created with `appViewModel { container, savedStateHandle -> ... }`.
- Navigation uses type-safe `@Serializable` routes in `ui/Routes.kt`; read args with `SavedStateHandle.toRoute<T>()`.
- Workout, profile, and health records stay on-device. INTERNET is used for ExerciseDB animations and Basic-tier Google AdMob ads (after UMP consent); AdMob may receive ad-request/device data. Cloud backup is excluded in `res/xml/data_extraction_rules.xml`. Fonts (Barlow Condensed, Plus Jakarta Sans) are Google downloadable fonts via Play Services (`res/values/font_certs.xml`); bundled Work Sans is the offline fallback.
- Health: `data/health/` (Health Connect via connect-client 1.1.0, Apple Health export.zip streaming parser). Library content: `python tools/fetch_exercisedb_index.py` then `python tools/build_exercise_library.py` (form guides in `tools/form_guides_*.py`).
- UI follows the "Feel Strong" prototype (`../workout_planner_app_prototype.html`): warm cream/maroon palette, light + dark. Tokens live in `ui/theme/Theme.kt` (`Pop` sticker colours, `Tokens` legacy names, `Brand` semantic roles; `Brand.Ember`/`Brand.OnEmber` = primary action + its content colour, maroon/cream in light, lime/maroon in dark). Build screens from `ui/components/Design.kt` + `ui/components/Organic.kt` (GlassCard, GradientButton, ScreenHeader, StickerPill, ScallopButton, ScallopThumb, PillCta, PillAction, Scallop/Clover/Arch shapes, Starburst), never raw Material Scaffold/TopAppBar backgrounds. Use `contentFor(color)` for text on solid pop colours. Bottom-tab screens (Today / Trainings / Plans / Stats) must pad by `LocalDockPadding.current`.
- Text colour comes from `LocalContentColor` (set in `GymFreakTheme`); non-ASCII literals (emoji, ·, ×) need UTF-8 file edits (Python `encoding="utf-8"`).
- Large shell heredocs can get truncated in the agent shell; prefer the file write tool for big files.

## On-device testing (adb from Git Bash)

- Prefix device paths with `MSYS_NO_PATHCONV=1` (otherwise `/sdcard/...` is rewritten to a Windows path).
- Find tap targets with `adb shell uiautomator dump /sdcard/ui.xml` and read node `bounds`; don't guess from scaled screenshots.
- App-private files: `adb shell run-as fitness.gymfreak.app ls files/images`.
- Release signing reads the upload key from root `keystore.properties`; never commit that file or the keystore, and keep secure backups. Debug and release builds use different signing keys and cannot update each other directly.

## Target design: Feel Strong prototype

Source: `/Volumes/192.168.0.5/rea/workout_planner_app_prototype.html` (Tailwind mock). Earlier Sandow kit notes were superseded.

- Colours: cream `#FAF3E8` (bg), paper `#FFFDF9` (cards, 1.5dp border `#EADFD0`), maroon `#4A0D10` (ink / primary), muted `#7A5556`;
  pops lime `#C2E55B`, pink `#FFA6CC`, tangerine `#FFA84B`, teal `#1C6758`, lavender `#968AC9`. Dark mode: espresso `#1B1012` bg, cream text, lime primary.
- Type: Barlow Condensed ExtraBold for display/headline/titleLarge, Plus Jakarta Sans for body/labels.
- Look: maroon pill bottom nav (active tab = lime pill), floating "Workout In Progress" resume pill, pink scalloped icon buttons,
  tilted sticker pills, scallop-clipped exercise thumbnails, lime starburst + arch portrait hero on Today, clover-masked photo in the live workout,
  teal "Log Extra Workout" card, segmented weekly-goal arc, maroon XP hero + 28-day consistency heatmap on Stats.
- Muscle colours: `MuscleGroup.color` / `.ink` in `Organic.kt`.
- Verification on macOS (no emulator here): copy to `/tmp/wb` with a local `local.properties` (`sdk.dir=$HOME/Library/Android/sdk`) and run Gradle with JDK 17.
