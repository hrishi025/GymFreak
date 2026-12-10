<div align="center">
  <img src="store-assets/play-listing/app-icon-512.png" alt="GymFreak barbell icon" width="128">
  <h1>GymFreak</h1>
  <p><strong>Make every session count.</strong><br>
    Plan your week. Log your training. Track your progress.</p>
  <p>Offline-first Android workout planner. No GymFreak account or training-data cloud.</p>
  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&amp;logo=android&amp;logoColor=white" alt="Android 8.0 and newer">
    <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&amp;logo=kotlin&amp;logoColor=white" alt="Kotlin 2.4.21">
    <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&amp;logo=jetpackcompose&amp;logoColor=white" alt="Jetpack Compose">
    <img src="https://img.shields.io/badge/min%20SDK-26-3DDC84?style=flat-square" alt="Minimum Android SDK 26">
    <img src="https://img.shields.io/badge/target%20SDK-36-3DDC84?style=flat-square" alt="Target Android SDK 36">
    <a href="https://github.com/hrishi025/GymFreak/stargazers">
      <img src="https://img.shields.io/github/stars/hrishi025/GymFreak?style=social" alt="GitHub stars">
    </a>
  </p>
  <p>
    <a href="https://github.com/hrishi025/GymFreak/stargazers">
      <img src="https://img.shields.io/badge/Star%20on%20GitHub-181717?style=for-the-badge&amp;logo=github&amp;logoColor=white" alt="Star GymFreak on GitHub">
    </a>
    <a href="https://buymeacoffee.com/hrishi025">
      <img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-Support%20GymFreak-FFDD00?style=for-the-badge&amp;logo=buy-me-a-coffee&amp;logoColor=black" alt="Buy me a coffee">
    </a>
  </p>
  <img src="store-assets/play-listing/feature-graphic-1024x500.png" alt="GymFreak: make every session count" width="100%">
</div>

<p align="center">
  <a href="#app-preview">App preview</a> |
  <a href="#features">Features</a> |
  <a href="#privacy-health-data">Privacy</a> |
  <a href="#build-from-source">Build</a> |
  <a href="#support">Support</a>
</p>

<a id="app-preview"></a>
## 📱 App preview

<p align="center">
  <img src="store-assets/play-listing/phone-01-exercise-library.png" alt="74-movement exercise library" width="23%">
  <img src="store-assets/play-listing/phone-02-training-program.png" alt="GZCLP training program details" width="23%">
  <img src="store-assets/play-listing/phone-03-exercise-detail.png" alt="Exercise form and logging screen" width="23%">
  <img src="store-assets/play-listing/phone-04-settings.png" alt="GymFreak settings and appearance options" width="23%">
</p>

<a id="features"></a>
## ✨ Features

- **🗓️ Weekly plan editor**: 7 days per plan with a title, notes and a rest-day toggle. Add, reorder and remove
  exercises. Each exercise has per-set targets (`3 × 12`, pyramids like `15 / 12 / 10`, or timed sets),
  an optional target weight, a rest timer, an "each side" flag and notes.
- **📋 Multiple plans + templates**: ships with the *6 Week Foundation* program. Plans can be created from a blank week
  or used as a base, and you can assign trainings, switch plans and restart a program. Duplicate, extend, swap-day,
  unique-copy and template-customization tools are Premium.
- **🏋️ Exercise library**: 74 bundled exercises with real start/end photos (shown as a looping animation) and
  step-by-step instructions. You can add custom exercises, attach your own photo, and edit or hide any exercise.
- **⏱️ Workout logging**: start today's workout and the weights are pre-filled from your last session.
  Ticking a set starts the rest timer (vibrates at the end). Timed sets (plank, cardio) have their own countdown.
  You can add exercises or sets mid-workout, and the screen stays on.
- **📈 Progress**: a weeks × days program grid (done / planned / missed), stats, a weekly volume chart, history,
  and per-exercise charts with personal bests.
- **🔐 Backup**: export or restore a single `.zip` file (database + your photos). There is no account and no cloud,
  and Android cloud backup is disabled.

## 🚀 New in v1.1

- **Animated guides + form coaching**: ExerciseDB GIFs (69/74 exercises, cached offline after first view) plus a
  hand-written guide per exercise: posture checkpoints, common mistakes, breathing and alternative postures.
- **Watch sync**: Android Health Connect (read steps, calories, heart rate, watch workouts; write GymFreak workouts)
  and Apple Health `export.zip` import for Apple Watch users. Heart rate / kcal are matched to each session.
- **Activity rings**, a **workout summary** with confetti, PRs and badges, an 18-badge **trophy cabinet**, haptics.
- **Feel Strong design system**: warm cream and maroon, sticker-bright accents, Barlow Condensed headlines and Plus Jakarta Sans body text.

## 🎯 New in v1.2

- **Gym-floor Today screen**: today's resolved workout, check-in, points, weekly target and streak, extra-workout entry,
  and a date-specific swap that leaves the saved plan intact (today only or trade days this week).
- **Focused session logging**: previous-set performance, weight/reps/time steppers, copy-forward, automatic rest,
  pause/adjust/skip controls, background rest alerts, and an optional keep-screen-on setting.
- **Inline exercise actions**: quick how-to, ranked replacements, add-by-muscle, skip, repeat, and a clearly separated
  extra-muscle section. The exercise library and plan templates remain reusable.
- **Workout recap**: session rewards with a points breakdown, trained muscles, extra exercises, PRs and comparison
  with the last workout of the same name. Check-in and weekly rewards remain visible on Today.
- **Privacy-first rewards**: one manual or automatic check-in per day; points are ledger-backed and capped, and
  weekly consistency (not daily streak pressure) sets the goal.

## 👋 Getting started flow

On first launch (no profile yet) a short onboarding asks, one page at a time, for name, age, height, weight, gender and
workout focus (build muscle, lose weight, get stronger, endurance, stay fit), with looping exercise photos in the
Feel Strong style. Answers are saved to the on-device profile (weight as today's weigh-in). Existing users with a profile
skip it; the `onboarding_done` setting records completion. Code: `ui/onboarding/OnboardingScreen.kt`.

## 🧮 Goal-based programs and calories

- **Program library** (Plans → Program Library): r/Fitness Basic Beginner, GZCLP, Reddit PPL, PHUL, Fat Loss
  (strength + cardio), NHS Couch to 5K + strength, Healthy Adult (CDC) and the 6 Week Foundation. Each lists its goals,
  days per week, level, the full week and tappable source links (`data/seed/PlanTemplates.kt`). Programs that fit the
  profile goal are shown first; onboarding activates the best match (or keeps the starter plan).
- **Energy plan** (`domain/Energy.kt`), recalculated whenever weight, goal or training changes:
  BMI (CDC categories) and healthy weight range for your height; BMR (Mifflin-St Jeor); maintenance = BMR × FAO/WHO/UNU
  PAL (1.40–2.00) from your last 4 weeks of workouts (or planned days); a strategy from BMI category × goal
  (underweight → +300–500 surplus for every goal; healthy → goal-led lean cut / lean gain / maintenance; overweight →
  ~500 deficit or recomposition; obesity → 500–750 deficit or recomposition), capped at 25% of maintenance and never
  below 1,200 (women) / 1,500 (men) kcal; expected weekly change (÷7,700 kcal/kg) and weeks to the healthy range;
  macros (ISSN protein g/kg, on a BMI-25 reference weight when BMI ≥ 30; fat ~28% within the IOM range; carbs the rest)
  and a weekly activity / daily burn goal (CDC 150 → ACSM 250–300 min).
- **Calories burned today** on Today: watch calories when synced, otherwise logged/MET cardio estimates plus 3.5 MET
  for lifting time (2024 Compendium). The workout summary shows the same estimate. Tap the card for the breakdown and
  sources. All values are estimates, not medical advice.

<a id="privacy-health-data"></a>
## 🔒 Privacy & health data

- Profile, workout, rewards and synced health records are stored locally in the app. GymFreak has no account system or workout-data server.
- Health Connect access is optional and permission-based. Apple Health data is read from an export file the user selects.
- Backups are user-initiated ZIP files saved to a location the user chooses; Android cloud backup is disabled.
- Exercise animations and AdMob ads use the network. AdMob may process advertising/device data; GymFreak does not send workout or health records to its ad placements.
- Read the [GymFreak privacy policy](https://hrishi025.github.io/GymFreak/privacy-policy/).

Calories, BMI and energy targets are estimates for fitness tracking, not medical advice.

## 💎 Basic and Premium distribution (prototype)

Both tiers use the same Play Store app and on-device database. Basic is ad-supported; Premium removes ads and unlocks
the features listed below. The membership comparison and code-entry flow are in Settings → Membership.

| Feature | Basic | Premium |
|---|---|---|
| Workout logging and exercise library | Full access | Full access |
| Weekly plans | Starter + one custom plan; assign days, rename and restart | Unlimited; duplicate, extend, swap days and create unique training copies |
| Programs | Basic Beginner, Fat Loss: Strength + Cardio, Healthy Adult; preview the rest | All programs; customize name, length, week start and training days |
| Energy plan | BMI category, calorie intake target and daily exercise-burn goal | Adds macros, expected weekly pace and estimated time to the healthy BMI range |
| Stats | Points, consistency, weekly muscle focus, records and history | Adds all-time muscle focus |
| Health & watch sync | Not included | Health Connect and Apple Health import |
| Ads | AdMob placements in Today, Trainings, Plans and Stats, during rest timers, and after workouts | No ads |
| Backup | Local `.zip` export/restore | Same |

Premium currently uses an on-device prototype entitlement. It is not a secure purchase system: local state can be
modified or copied, so do not sell access or rely on it for paid entitlements. Before a public Premium launch, replace
it with Play Billing and server-side purchase-token validation (or server-issued, account-bound promotional licenses).
Keep one app package; a verified entitlement should change the tier rather than shipping separate Basic and Premium APKs.

All build variants use the configured live AdMob account IDs and may request real ads. The IDs can be overridden with
Gradle properties for each environment:

```properties
ADMOB_APP_ID=ca-app-pub-...~...
ADMOB_BANNER_ID=ca-app-pub-.../...
```

Ad requests wait for the Google User Messaging Platform (UMP) consent flow. An active AdMob account, published UMP
privacy/consent messages, a privacy policy, and a Play Console Data safety declaration reflecting Google Mobile Ads'
data collection are required. Avoid clicking ads during development. Workout, profile and health records remain
on-device; the ad SDK may receive advertising/device data. Premium does not initialize AdMob or request ads.

<details>
  <summary>Before a public Google Play release</summary>

- Replace the local Premium prototype entitlement with a verified billing flow before charging users.
- Confirm Play Console target-age and Families requirements for the audience you select; do not imply parental-consent verification unless it is implemented.
- The ExerciseDB free tier is non-commercial. Obtain rights for commercial use or disable those animations before monetizing/distributing the app.
- The privacy policy is live at the link above; keep the Play Console listing and in-app link aligned with it.

</details>

See [`docs/FEATURE_SPEC.md`](docs/FEATURE_SPEC.md) for the audit, user journeys, edge cases, data rules, priorities,
and the P0/P1 roadmap.

## 🎨 Design system

"Feel Strong" look (see `workout_planner_app_prototype.html`): warm cream paper, deep maroon ink and bright sticker colours,
with light and dark themes. Defined in `ui/theme/Theme.kt` (palette, accents, Barlow Condensed + Plus Jakarta Sans via
Google downloadable fonts with Work Sans fallback) and `ui/components/Design.kt` + `ui/components/Organic.kt`:

- `GlassCard` (paper card + warm border), `GradientButton` / `PillCta` (uppercase maroon pill), `GlassButton`, `PillChip`, `Tag`
- `StickerPill` (tilted pills), `ScallopButton` / `GlassIconButton` (pink scalloped buttons), `ScallopThumb`,
  `ScallopShape` / `CloverShape` / `ArchShape`, `Starburst`
- Each `MuscleGroup` has an `emoji` and a sticker `color`
- Bottom navigation (Today / Trainings / Plans / Stats) is a maroon pill dock in `AppRoot.kt`, with a resume-workout pill while a
  session runs. Screens add `LocalDockPadding.current` to their bottom padding.

<a id="build-from-source"></a>
## 🛠️ Build from source

Requires JDK 17 and Android SDK Platform 37. From the repository root:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

On Windows Command Prompt, use `gradlew.bat` instead of `./gradlew`. The debug APK is written to
`app/build/outputs/apk/debug/app-debug.apk`. Release signing reads local `keystore.properties`; never commit the
upload keystore or signing passwords.

## 🧱 Tech stack

| Concern | Choice |
|---|---|
| Language | Kotlin 2.4.21 |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose (type-safe `@Serializable` routes) |
| Storage | Room (SQLite) with exported schemas for migrations |
| Images | Coil 3 (bundled assets + private app files) |
| Serialization | kotlinx.serialization (backup format, library JSON) |
| Build | AGP 9.4.1, Gradle 9.8.2, version catalog |

Application ID: `fitness.gymfreak.app` · minSdk 26 (Android 8.0) · compileSdk 37 · targetSdk 36.

## 🗺️ Project structure

```
app/src/main/java/com/gymfreak/app/
├── GymFreakApp.kt          Application + AppContainer (manual DI) + Haptics
├── MainActivity.kt
├── data/
│   ├── db/                 Room entities, relations, DAOs, AppDatabase
│   ├── repo/               Exercise / Plan / Session / Settings repositories
│   ├── seed/               PlanTemplates (built-in programs) + Seeder (first-launch data)
│   ├── backup/             BackupManager (zip export / import)
│   └── ImageStore.kt       user photos -> app-private storage (downscaled)
├── domain/                 ProgramCalendar (week maths) + formatting helpers
└── ui/
    ├── AppRoot.kt, Routes.kt, ViewModels.kt
    ├── theme/  components/ (thumbs, animated guide, dialogs, charts)
    ├── today/  plan/  library/  session/  progress/  settings/
app/src/main/assets/exercises/   library.json + WebP guide images (generated)
app/schemas/                     Room schema history (commit it!)
tools/build_exercise_library.py  regenerates the bundled library
```

### Data model

```
Plan 1─* PlanDay (dayOfWeek 1..7) 1─* PlanExercise ─1 Exercise
Session 1─* SetLog (set snapshots retain history; origin/skipped/replacement metadata support in-session edits)
CheckIn + PointsLedger (idempotent daily/session rewards) · ScheduleOverride (date-specific swaps) · Setting (key/value)
```

`PlanExercise.targets` holds one entry per set: reps, or seconds for `TrackingType.DURATION`.

## 🧩 Extending

- **New built-in exercise**: add a row to `CATALOG` in `tools/build_exercise_library.py`, run
  `python tools/build_exercise_library.py` (needs `ffmpeg`), and bump `LIBRARY_VERSION` in the script if you
  want existing installs to receive it (the Seeder only inserts missing ids and never overwrites user edits).
- **New program template**: add a `PlanTemplate` to `PlanTemplates.all`. It then appears in the "New plan" dialog.
- **Schema change**: bump `AppDatabase.version` and add an `AutoMigration`/`Migration`. Room exports the schema
  JSON to `app/schemas/`.

## 🧭 Roadmap ideas

Body-weight & measurements log, progress photos, supersets/circuits, plate calculator, lb units,
home-screen widget, scheduled workout reminders, favorites, more program templates, localization.

<a id="support"></a>
## ☕ Support

If GymFreak is useful to you, a star or a coffee helps support ongoing development:

<p>
  <a href="https://github.com/hrishi025/GymFreak/stargazers">
    <img src="https://img.shields.io/badge/Star%20on%20GitHub-181717?style=for-the-badge&amp;logo=github&amp;logoColor=white" alt="Star GymFreak on GitHub">
  </a>
  <a href="https://buymeacoffee.com/hrishi025">
    <img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-Support%20GymFreak-FFDD00?style=for-the-badge&amp;logo=buy-me-a-coffee&amp;logoColor=black" alt="Buy me a coffee">
  </a>
</p>

## 🙌 Credits

Exercise images and instructions: [free-exercise-db](https://github.com/yuhonas/free-exercise-db) (The Unlicense, public domain).
Exercise animations: [ExerciseDB V1 by AscendAPI](https://oss.exercisedb.dev) (free tier: non-commercial use, attribution required; see the release note above).
Fonts: [Barlow Condensed](https://fonts.google.com/specimen/Barlow+Condensed), [Plus Jakarta Sans](https://fonts.google.com/specimen/Plus+Jakarta+Sans), and Work Sans are distributed under the SIL Open Font License.
