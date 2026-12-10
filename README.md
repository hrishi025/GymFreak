# GymFreak

Offline-first Android gym companion. Build an editable weekly plan, log workouts quickly while training,
adapt to a busy gym, and track progress. Workout, health and reward data stays on the phone.

## Features (v1)

- **Weekly plan editor**: 7 days per plan with a title, notes and a rest-day toggle. Add, reorder and remove
  exercises. Each exercise has per-set targets (`3 × 12`, pyramids like `15 / 12 / 10`, or timed sets),
  an optional target weight, a rest timer, an "each side" flag and notes.
- **Multiple plans + templates**: ships with the *6 Week Foundation* program. Plans can be created from a blank week
  or used as a base, and you can assign trainings, switch plans and restart a program. Duplicate, extend, swap-day,
  unique-copy and template-customization tools are Premium.
- **Exercise library**: 74 bundled exercises with real start/end photos (shown as a looping animation) and
  step-by-step instructions. You can add custom exercises, attach your own photo, and edit or hide any exercise.
- **Workout logging**: start today's workout and the weights are pre-filled from your last session.
  Ticking a set starts the rest timer (vibrates at the end). Timed sets (plank, cardio) have their own countdown.
  You can add exercises or sets mid-workout, and the screen stays on.
- **Progress**: a weeks × days program grid (done / planned / missed), stats, a weekly volume chart, history,
  and per-exercise charts with personal bests.
- **Backup**: export or restore a single `.zip` file (database + your photos). There is no account and no cloud,
  and Android cloud backup is disabled.

## New in v1.1

- **Animated guides + form coaching**: ExerciseDB GIFs (69/74 exercises, cached offline after first view) plus a
  hand-written guide per exercise: posture checkpoints, common mistakes, breathing and alternative postures.
- **Watch sync**: Android Health Connect (read steps, calories, heart rate, watch workouts; write GymFreak workouts)
  and Apple Health `export.zip` import for Apple Watch users. Heart rate / kcal are matched to each session.
- **Activity rings**, a **workout summary** with confetti, PRs and badges, an 18-badge **trophy cabinet**, haptics.
- **Sandow UI** (Figma kit) look: light/dark/system theme, Work Sans, orange `#F97316`, centre "+" quick-start (replaced by the Feel Strong redesign).

## New in v1.2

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

## Getting started flow

On first launch (no profile yet) a short onboarding asks, one page at a time, for name, age, height, weight, gender and
workout focus (build muscle, lose weight, get stronger, endurance, stay fit), with looping exercise photos in the
Feel Strong style. Answers are saved to the on-device profile (weight as today's weigh-in). Existing users with a profile
skip it; the `onboarding_done` setting records completion. Code: `ui/onboarding/OnboardingScreen.kt`.

## Goal-based programs and calories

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

## Basic and Premium distribution (prototype)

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
| Ads | Google AdMob banners in the Today, Trainings, Plans and Stats tabs | No ads |
| Backup | Local `.zip` export/restore | Same |

For this prototype, `PremiumRepository` uses a fixed local code list (`FEELSTRONG2026`, `GYMFREAKPRO`,
`FSPREMIUMEARLY`) and stores the unlocked state on-device. This is deliberately not a secure entitlement system: the
codes are present in the app binary, and local state can be modified or copied. Do not sell access or rely on these
codes in a public release. The interface is isolated behind `PremiumEntitlementProvider` so it can later be replaced
with Play Billing plus server-side purchase-token validation, or server-issued, account-bound promotional licenses.
The user should keep one app package; a verified entitlement changes the tier, rather than shipping separate Basic and
Premium APKs.

Google's demo AdMob app/banner IDs are used by default, so development builds display test ads and earn no revenue.
Before publishing, configure an AdMob app ID and banner unit ID in Gradle properties (never replace them with real IDs
in checked-in source):

```properties
ADMOB_APP_ID=ca-app-pub-...~...
ADMOB_BANNER_ID=ca-app-pub-.../...
```

Ad requests wait for the Google User Messaging Platform (UMP) consent flow. Production also needs an AdMob account,
published UMP privacy/consent messages, a privacy policy, and a Play Console Data safety declaration that reflects
Google Mobile Ads' data collection. Workout, profile and health records remain on-device; the ad SDK may receive
advertising/device data. Premium does not initialize AdMob or request ads.

See [`docs/FEATURE_SPEC.md`](docs/FEATURE_SPEC.md) for the audit, user journeys, edge cases, data rules, priorities,
and the P0/P1 roadmap.

## Design system

"Feel Strong" look (see `workout_planner_app_prototype.html`): warm cream paper, deep maroon ink and bright sticker colours,
with light and dark themes. Defined in `ui/theme/Theme.kt` (palette, accents, Barlow Condensed + Plus Jakarta Sans via
Google downloadable fonts with Work Sans fallback) and `ui/components/Design.kt` + `ui/components/Organic.kt`:

- `GlassCard` (paper card + warm border), `GradientButton` / `PillCta` (uppercase maroon pill), `GlassButton`, `PillChip`, `Tag`
- `StickerPill` (tilted pills), `ScallopButton` / `GlassIconButton` (pink scalloped buttons), `ScallopThumb`,
  `ScallopShape` / `CloverShape` / `ArchShape`, `Starburst`
- Each `MuscleGroup` has an `emoji` and a sticker `color`
- Bottom navigation (Today / Trainings / Plans / Stats) is a maroon pill dock in `AppRoot.kt`, with a resume-workout pill while a
  session runs. Screens add `LocalDockPadding.current` to their bottom padding.

## Tech stack

| Concern | Choice |
|---|---|
| Language | Kotlin 2.4 |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose (type-safe `@Serializable` routes) |
| Storage | Room (SQLite) with exported schemas for migrations |
| Images | Coil 3 (bundled assets + private app files) |
| Serialization | kotlinx.serialization (backup format, library JSON) |
| Build | AGP 9.4 (built-in Kotlin), Gradle 9.8, version catalog |

minSdk 26 (Android 8.0), compile 37, target 36.

## Project structure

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

## Extending

- **New built-in exercise**: add a row to `CATALOG` in `tools/build_exercise_library.py`, run
  `python tools/build_exercise_library.py` (needs `ffmpeg`), and bump `LIBRARY_VERSION` in the script if you
  want existing installs to receive it (the Seeder only inserts missing ids and never overwrites user edits).
- **New program template**: add a `PlanTemplate` to `PlanTemplates.all`. It then appears in the "New plan" dialog.
- **Schema change**: bump `AppDatabase.version` and add an `AutoMigration`/`Migration`. Room exports the schema
  JSON to `app/schemas/`.

## Roadmap ideas

Body-weight & measurements log, progress photos, supersets/circuits, plate calculator, lb units,
home-screen widget, scheduled workout reminders, favorites, more program templates, localization.

## Credits

Exercise images and instructions: [free-exercise-db](https://github.com/yuhonas/free-exercise-db) (The Unlicense, public domain).
Exercise animations: [ExerciseDB V1 by AscendAPI](https://oss.exercisedb.dev) (free tier: non-commercial use, attribution required).
Fonts: Work Sans (SIL OFL). Visual style inspired by the sandow UI Kit (strangehelix).
