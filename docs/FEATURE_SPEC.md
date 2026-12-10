# GymFreak — Gym-Floor Companion: Feature Specification

Status: v1.2, updated after the reusable-training and weekly-plan redesign. Platform: Android
(Kotlin, Compose, Room). Data stays on the device; Room is the "backend". The web prototype in `web/` is a design
preview and is not connected to Android storage.

Priorities: **P0** essential for the gym-floor experience (built in this round) · **P1** high value, next ·
**P2** nice to have · **Future** deliberately not built yet.

---

## 1. Existing application audit

### 1.1 Architecture
| Layer | What exists | Notes |
|---|---|---|
| UI | Compose screens: Today, Plan, Day editor, Library (also a picker), Exercise detail/edit, Session, Summary, Progress, Exercise progress, Achievements, Health, Settings | Sandow look, floating dock, centre "+" quick start |
| State | ViewModels per screen, `AppContainer` manual DI | `appViewModel { c, h -> … }` |
| Data | Room v5: reusable trainings, seven weekday assignments, exercise/plan/session history, check-ins, points, overrides and body weights | Set rows snapshot exercise name, muscle, previous performance and machine metrics |
| Domain | `ProgramCalendar` (weeks), `HistoryAnalyzer` (PRs, volume), `Achievements` (18 badges replayed from history) | Pure Kotlin, unit-tested |
| Content | 74 bundled exercises: photos, GIF URL, instructions, `FormGuide` (checkpoints, mistakes, breathing, variations with links) | `library.json` also carries `level`, `secondaryMuscles` (not stored before v3) |
| Integrations | Health Connect, Apple Health export import, backup zip | No network backend, no account |

### 1.2 What already works well (keep)
- Starting a planned day pre-fills weights from the last time each exercise was done.
- Ticking a set starts the rest timer; timed sets have their own countdown; keep-screen-on.
- Add exercise / add set / remove exercise during a workout.
- PRs, volume, per-exercise charts, trophy cabinet, workout summary with PRs.
- Rich exercise guidance content, including links between exercise variations (a ready-made replacement graph).

### 1.3 UX problems found before the P0 rebuild
| # | Problem | Impact in the gym |
|---|---|---|
| A1 | Today is a long magazine scroll (metrics, carousel, details toggle, activities, rings, program, resources). Start is 2–3 interactions deep. | User has to hunt for "what do I do now" |
| A2 | No way to swap today's workout; only "quick workout" on rest days | Equipment/energy/time changes are common |
| A3 | Adding an exercise navigates away to the full Library | Loses context mid-workout, many taps |
| A4 | No previous performance next to each set | Users can't see what to beat |
| A5 | Weight/reps only via keyboard | Hard with chalky/sweaty hands |
| A6 | No replace or skip; only hard delete | History loses "I skipped this" signal; equipment occupied is unsupported |
| A7 | Rest timer lives only in the ViewModel: lost if the app is killed, no notification, no pause | Phone in pocket = no alert |
| A8 | No notion of an "extra" muscle group after the planned work | Real users add bonus work all the time |
| A9 | No points/check-in/weekly target | Requested motivation layer is missing |
| A10 | Summary has PRs but no comparison with last time and no reward breakdown | Weak closure moment |

---

## 2. Product vision

> Open the app in the gym, start today's session in one tap, log each set in one or two taps, rest timer runs by
> itself, help is one tap away, swap or extend the session freely, finish and see what improved.

Principles:
1. **One obvious next action** on every screen.
2. **Thumb-first** controls during a workout: big steppers and check buttons in the lower half.
3. **Never lose data**: everything is written to Room immediately; timers survive process death.
4. **Flexible, not strict**: plans are a suggestion; swaps and extras never corrupt history or stats.
5. **Honest rewards**: points measure completed training, not app opens. Weekly consistency over daily streaks.
6. **Calm visuals**: Sandow tokens, orange for the single primary action, no extra gradients.

---

## 3. New features (summary)

| Feature | Priority | Section |
|---|---|---|
| Redesigned Today ("what now" card, chips, quick actions, weekly progress, recent) | P0 | §6 |
| Swap today's workout (just today / swap days this week) | P0 | §8.3 |
| Inline previous performance per set | P0 | §8.1 |
| Weight & reps steppers, copy-forward to next set | P0 | §8.1 |
| How-to sheet inside the workout | P0 | §9.3 |
| Replace exercise with ranked suggestions | P0 | §9.2 |
| Skip exercise (kept in history as skipped) | P0 | §8.2 |
| Repeat exercise | P0 | §8.2 |
| In-workout quick-add sheet by muscle | P0 | §9.1 |
| Extra muscle group section + Extra workout from Today | P0 | §10 |
| Rest timer v2: persistent, pause, notification, alert | P0 | §8.1 |
| Daily check-in (manual + automatic) | P0 | §11.3 |
| Points ledger with transparent rules | P0 | §11 |
| Weekly target + weekly streak | P0 | §11.4 |
| Completion screen with points and comparison | P0 | §7 |
| Exercise-detail quick logger (sets/reps/weight/time/rest; completed or live) | P0 | §9.4 |
| Cardio/machine set metrics (incline, speed, distance, level, cadence, time) | P1 | §8.1, §9.4 |
| On-device profile and dated body-weight log | P1 | §12.4 |
| Consistent vector glyphs, fixed control sizes, shorter transitions | P0 | §14 |
| Reusable trainings assigned to Monday–Sunday in a weekly plan | P0 | §6, §14, §16 |
| Statistics page with date filters & muscle distribution | P1 | §12 |
| Favorites & frequent exercises in the picker | P1 | §9.1 |
| Filters by equipment / level / secondary muscles | P1 | §9.1 |
| Edit a finished workout (sets) with points recompute | P1 | §13 |
| Warm-up set type with its own rest | P1 | §8.1 |
| Supersets / circuits | P2 | §14 |
| Progressive overload hint ("try 32.5 kg") | P1 | §8.1 |
| Body measurements, progress photos | P2 | — |
| Muscle recovery indicator | P2 | §12 |
| Reminders | P2 | — |
| Plate calculator, lb units | P2 | — |
| Voice logging, Wear OS companion | Future | — |
| Cloud sync / accounts / social feed / leaderboards | Future | §19 |
| Location-based check-in | Future (privacy) | §11.3 |

## 4. Existing features to improve
- **Session screen**: add previous, steppers, actions, quick-add, extra section, robust timer (§8).
- **Summary**: points breakdown, comparison vs previous same-day session, muscles, extras (§7).
- **Library picker**: still available from the plan editor; the workout uses the new quick-add sheet.
- **Exercise detail**: fixed bottom "Quick log this exercise" action; log directly, then review/finish the session.
- **Cardio**: keep duration as the primary set value and add optional machine fields per set; never force fields that the machine doesn't use.
- **Profile**: optional name, age, sex, height, goal, experience, target weight and dated body-weight readings; local-only.
- **Visual consistency**: vector icons rather than platform emoji, consistent tag/chip/button dimensions, and no stagger delays.
- **Achievements**: unchanged in P0 (already history-replayed); new badges proposed for P1:
  *Extra Effort* (10 extra exercises), *Explorer* (25 distinct exercises), *Comeback* (train after ≥14 days off),
  *Perfect Week* (weekly target met), *Swapper* (finish a swapped workout).

## 5. Features to remove or simplify
- Today: drop the duplicated "Program" hero (lives in Plan & Stats), collapse the carousel + details toggle into a
  single Today card with an optional week strip, show activity rings only when Health is connected.
- Remove-exercise during a workout stays, but Skip is the default action (keeps the record).
- No daily streak (deliberately) — see §11.4.

---

## 6. Home dashboard redesign

Hierarchy answers, in order: *What do I do today? How do I start? How am I doing? What did I achieve?*

```
┌──────────────────────────────┐
│ Good evening 👋               │  greeting · settings
│ [🔥 3-week streak] [⭐ 420]   │  chips: weekly streak, points (opens history)
│ [✓ Checked in] / [Check in]  │
├──────────────────────────────┤
│ ▶ Resume: Push day · 18 min  │  only when a session is active
├──────────────────────────────┤
│ TODAY · WEEK 3               │
│ Chest & Triceps              │
│ Chest · Triceps  6 ex · ~55m │
│ Last time: 52 min · 4,250 kg │
│ [   Start workout   ] [Swap] │
├──────────────────────────────┤
│ (after finishing)            │
│ Done ✓  +85 pts              │
│ [ Log extra workout ]        │
├──────────────────────────────┤
│ Check in · Extra · Library   │  quick actions
├──────────────────────────────┤
│ This week  2 / 4 workouts    │  M T W T F S S dots, active days, minutes
├──────────────────────────────┤
│ Recent: last workout · PRs   │
├──────────────────────────────┤
│ Health rings (if connected)  │
│ Fitness resources            │
└──────────────────────────────┘
```

States: no plan (CTA to Plan), rest day (card says "Recovery day" with *Train anyway* and *Swap*), active session
(Resume replaces Start), done today (Done card + extra), loading (skeleton not needed — Room is instant; render
nothing until first emission).

---

## 7. Workout completion experience (P0)

Shown after Finish. Content:
- Title, date, duration, exercises completed, sets completed, total volume.
- Muscle groups trained (chips), extra exercises count.
- **Points earned** with line items (exercise ×N, workout finished, all planned done, PRs, weekly target, streak).
- Weekly streak and "x / target this week".
- PRs (existing).
- **Comparison with previous session of the same plan day** (or same title for quick/extra): volume Δ, duration Δ,
  sets Δ, shown as ▲/▼ chips.
- Done button returns to Today, which now shows the Done state.

---

## 8. Active workout user journey & logging flows

```mermaid
flowchart TD
  T[Today card] -->|Start| S[Active workout]
  T -->|Swap| W[Swap sheet] -->|pick day| S
  S --> E{Exercise}
  E -->|tap check| C[Set done] --> R[Rest timer auto] --> E
  E -->|Info| H[How-to sheet] --> E
  E -->|Replace| P[Suggestions sheet] --> E
  E -->|Skip| K[Marked skipped] --> E
  S -->|+ Add exercise| Q[Quick-add sheet] --> S
  S -->|All planned done| X[Extra muscle card] --> Q
  S -->|Finish| F[Summary + points] --> T2[Today: Done + Log extra]
  T2 -->|Log extra| XM[Muscle picker] --> S2[Extra session]
```

### Active workout state machine
```mermaid
stateDiagram-v2
  [*] --> Logging
  Logging --> Resting: set completed & rest>0
  Resting --> Logging: timer ends / skip
  Resting --> Paused: pause
  Paused --> Resting: resume
  Logging --> Finished: finish
  Resting --> Finished: finish (timer cancelled)
  Logging --> [*]: discard
```

### 8.1 Set logging (P0)
- Row: `#  PREVIOUS  KG [−][value][+]  REPS [−][value][+]  [✓]`. Steppers ±2.5 kg, ±1 rep; tap value to type.
- Previous = the same set index from the most recent finished session of that exercise (fallback: last set), stored
  on the set row when the workout starts (`prevWeightKg/prevReps/prevDurationSeconds`) so it never shifts.
- Completing set *n* copies its weight/reps into set *n+1* if that set hasn't been touched (`touched` flag).
- Completing an already completed set un-completes it (accidental tick). No points are awarded before Finish, so
  mis-taps can't farm points.
- Rest timer v2:
  - Starts automatically after a completed set with rest > 0 (per exercise rest from the plan, else default).
  - End time is persisted on the session (`restEndsAt`); pause stores remaining ms (`restPausedRemainingMs`).
  - Controls: −15 s, +15 s, pause/resume, skip. The panel docks at the bottom and never blocks the list.
  - Ongoing notification with countdown chronometer; at the end, vibration + "Rest over" notification via an alarm
    (exact when the OS allows, otherwise inexact). Works with the screen locked.
  - `POST_NOTIFICATIONS` requested on first workout start (Android 13+); if denied, in-app timer still works.
- P1: warm-up set type with shorter rest, RPE, per-set notes, progressive overload hint (+2.5 kg when all reps hit
  last time).

### 8.2 Exercise actions (P0)
| Action | Behavior | History |
|---|---|---|
| How to | Bottom sheet: GIF/photos, steps, checkpoints, breathing, mistakes | — |
| Replace | Sheet with ranked alternatives (§9.2) + search; replaces un-completed sets of that exercise in place, keeps targets | `replacedFromId` stores original exercise |
| Skip | Marks remaining un-completed sets skipped, collapses the card; Undo available | `skipped = 1`, excluded from volume/PRs/points |
| Add set | Copies last set | — |
| Repeat | Appends the same exercise again (new block) with the same targets | `origin = ADDED` |
| Remove | Deletes the block (confirm if any completed set) | removed |

### 8.3 Swap today's workout (P0)
```mermaid
flowchart LR
  A[Today card · Swap] --> B[List: plan training days + Rest today + Pick muscles]
  B --> C{Scope}
  C -->|Just today| D[Override today → chosen day]
  C -->|Swap days this week| E[Override today → chosen; chosen weekday → today's day]
  D & E --> F[Today card updates · Start]
```
- Stored in `schedule_overrides(epochDay, planId, dayId, mode)`; the plan itself never changes. "Rest today" stores
  `dayId = null`. Overrides only apply to their date; next week is back to normal. Permanent changes stay in the
  plan editor.
- A session started from an override has `kind = SWAPPED` and `scheduledDayId` = the originally planned day.
- Swapping is blocked while a session is active (show Resume instead).

---

## 9. Exercise selection and replacement

### 9.1 Quick-add sheet (P0; filters P1)
- Opened from "+ Add exercise", "+ Extra muscle" and Today's "Log extra workout".
- Top: muscle chips (Chest, Back, Shoulders, Biceps, Triceps, Legs, Core, Cardio, Mobility). Preselected to the
  muscle chosen in the extra flow.
- Search field. List sections: **Recent** (performed in last 30 days for that muscle), then **All** for that muscle.
- Multi-select with a sticky "Add N exercises" button. Already-in-session exercises are marked.
- P1: favorites (star), frequency sort, equipment/level/secondary-muscle filters (data stored from v3).

### 9.2 Replacement ranking (P0)
Score per candidate (higher first, excluding the exercise itself and archived ones):
1. Linked variation in `form.variations` (alternative > easier > harder): +100/+90/+80
2. Same primary muscle group: +50
3. Same equipment string: +20; shares a secondary muscle: +5 each (max +15)
4. Same tracking type: +10
Ties: alphabetical. Top 8 shown, search below. Example: Barbell bench press → Dumbbell bench press → Chest press
machine.

### 9.3 Guidance (P0)
How-to sheet reuses exercise content: animation (GIF if enabled, else start/end photos), numbered instructions,
checkpoints (area → cue), breathing, common mistakes, "Open full guide" link to the existing detail screen.

### 9.4 Exercise-detail quick logger and machine metrics (P0/P1)
- The detail page keeps a fixed bottom **Quick log this exercise** action visible while the guide scrolls.
- The sheet captures sets (1–20), reps + optional weight for strength, or minutes for timed work, plus rest and
  optional machine fields. Defaults use the last completed performance where available; inferred fields are
  treadmill: speed/incline/distance/calories, bike: level/cadence/distance/calories, rower: level/stroke rate/
  distance/calories, stairs: level/floors/calories, and similar presets for other cardio.
- The user chooses **already completed** or **start live**. Both append the exercise to the active session when one
  exists, otherwise create a quick session. The app opens that session so the user can correct sets and finish;
  quick logging must not silently create a finished workout or award points before finish.
- Timed-set metrics are per set and optional. Metric choice can be customized for a duration-based exercise.
- Calories are labelled as logged or estimated. Estimates use body weight and exercise/machine data; if weight or
  inputs are missing, do not invent a value. Never treat an estimate as measured data.
- Edge cases: deleted exercise still leaves its set snapshot; blank cardio time blocks completion logging; invalid
  metrics are clamped; tapping quick log during an active session returns to that same session.

---

## 10. Extra workout flow (P0)

```mermaid
flowchart TD
  A[Planned exercises all done] --> B[Card: Add extra muscle?]
  B --> C[Muscle chips] --> D[Exercises for muscle · multi-select] --> E[EXTRA · Shoulders section]
  F[Today after finishing] --> G[Log extra workout] --> C2[Muscle chips] --> D2[Exercises] --> H[New EXTRA session today]
```
- Inside a session: extras have `origin = EXTRA`, render under an "EXTRA · <muscle>" header with a subtle outline,
  and count for points under extra rules.
- From Today: creates a separate session `kind = EXTRA` with title "Extra · Shoulders" (or "Extra · Shoulders &
  Arms"). Planned completion for the day is unaffected.
- Cardio is the Cardio muscle group (treadmill, rowing, bike, etc. are timed exercises).

---

## 11. Gamification and points

### 11.1 Rules (P0, constants in `domain/Points.kt`)
| Event | Points | Validity / caps | Dedupe key |
|---|---:|---|---|
| Daily check-in | 5 | once per day | `checkin:{epochDay}` |
| Exercise completed | 10 | ≥1 valid set and ≥50% of the block's non-skipped sets valid; planned/added only; max 12 per session | `ex:{sessionId}:{order}` |
| Workout finished | 20 | ≥3 valid sets and ≥10 minutes | `finish:{sessionId}` |
| All planned exercises done | 30 | PLANNED/SWAPPED session, no planned block skipped or removed (replaced is fine) | `allplanned:{sessionId}` |
| Extra exercise | 5 | valid like above, max 4 per day across sessions | `extra:{sessionId}:{order}` |
| Extra muscle group | 10 | ≥1 valid extra exercise, max 1 per day | `extragroup:{epochDay}` |
| Personal record | 20 | plausible PR (below), max 3 per session | `pr:{sessionId}:{exerciseId}` |
| Weekly target hit | 50 | first time the week's workout count reaches the target | `week:{weekStart}` |
| Weekly streak | 25 | awarded with the weekly target when the previous week also hit target | `streak:{weekStart}` |

**Valid set**: completed, not skipped, and reps > 0 (weight may be 0 for body-weight) or duration ≥ 10 s.
Weight ≤ 500 kg and reps ≤ 100 for counting at all.

**Plausible PR**: there is a prior baseline, weight ≤ 1.5 × prior best (weight PRs), reps ≤ 60, duration ≤ 2 h.
Implausible PRs still show in the summary (the user may be right) but earn no points.

Why these numbers: a typical 6-exercise workout ≈ 60 + 20 + 30 = 110 points; extras top out at 4×5 + 10 = 30/day so
extra work is appreciated but never worth more than the planned session; check-in is small (5) so opening the app
isn't the game.

### 11.2 Award pipeline
```mermaid
flowchart LR
  F[Finish session] --> T[(Room transaction)]
  T --> D[delete ledger rows for sessionId]
  D --> P[PointsEngine.evaluate session + day context + week context]
  P --> I[insert rows, IGNORE on dedupeKey conflict]
  I --> W[weekly target/streak check]
  X[Delete session] --> T2[(transaction)] --> R[delete rows for sessionId; re-check week rows]
```
- Idempotent: finishing twice or re-evaluating yields the same rows. Day-level caps (extra exercises, extra group)
  are evaluated against the rows already in the ledger for that day from other sessions.
- Week rows (`week:` / `streak:`) are recomputed when a session in that week is deleted: if the count drops below
  target the rows are removed.
- Points history sheet: grouped by day, each row shows the reason.

### 11.3 Daily check-in
- Manual chip/button on Today. Automatic when a session starts (source = AUTO). One row per day.
- Shows: checked-in state, active days this week (days with a check-in or finished session), workouts vs target.
- Location check-in: Future; would require location permission and geofencing — rejected for now on privacy and
  battery grounds; manual + automatic covers the need.

### 11.4 Weekly target & streak
- Weekly target default = number of training days in the active plan (min 1); editable in Settings (1–7).
- Weekly streak = consecutive weeks (Mon–Sun) that met the target, counting back from the last completed week, plus
  the current week if already met. Rest days never matter. This avoids daily-streak guilt.

### 11.5 Achievements
Existing 18 badges stay (history-replayed, no storage). P1 adds the badges in §4.

---

## 12. Statistics and analytics (P1)
Dedicated Stats tab (evolves the current Progress screen):
- **Overall**: workouts, time, exercises, sets, volume, current/longest weekly streak, points total.
- **Muscle groups**: sessions & sets per group in range, weekly distribution bar, "not trained in 10+ days" list
  (derived from `set_logs.muscleGroup` snapshot — stored from v3 so it survives exercise edits).
- **Exercise progress**: best weight, best reps, estimated 1RM (Epley: w × (1 + r/30)), PR timeline, compare
  sessions.
- **Trends**: workouts/week, consistency vs target, volume, duration.
- Date filters: 7 d, 30 d, 3 m, 6 m, 1 y, all. Charts: simple bars/lines from `ui/components/Charts.kt`.
- Skipped sets and incomplete sets are excluded everywhere; extra exercises are included (they are real training).

### 12.4 Profile and body-weight history (P1)
- **What**: optional name, age, sex, height, training goal, experience, target weight and dated body-weight readings.
- **Why**: personalize the app and support a transparent cardio-calorie estimate; no account or location is required.
- **Interaction**: profile avatar on Today and a Settings entry open the profile. Save personal details explicitly;
  log today's weight separately. A second entry on the same date replaces the first. Show the latest readings and
  an optional BMI estimate with a clear non-medical disclaimer.
- **Storage**: profile scalars use existing `settings` keys; readings use `body_weights(epochDay, weightKg)`. Include
  both in the local backup archive. No profile data is sent over the network.
- **Validation/edge cases**: age 10–100, height 100–250 cm, weight/target 25–350 kg; invalid optional values are
  ignored. Empty profile remains supported. BMI is hidden without valid height and weight.

## 13. Real-world scenarios and edge cases

| Scenario | Flow | Data effect |
|---|---|---|
| Follows the plan | Today → Start | `kind=PLANNED` |
| Skips today | Do nothing, or Swap → Rest today | override `dayId=null`; no penalty |
| Trains a different muscle group | Swap → day, or Pick muscles | `kind=SWAPPED` / `QUICK` |
| Unplanned workout | Centre "+" / Pick muscles | `kind=QUICK` |
| Adds exercise midway | + Add exercise sheet | `origin=ADDED` |
| Removes an exercise | ⋯ → Remove | rows deleted |
| Equipment occupied | ⋯ → Replace | `replacedFromId` |
| Less time than expected | Skip exercises / Finish early | skipped excluded; still earns finish points if valid |
| More sets | Add set | — |
| Repeat an exercise | ⋯ → Repeat | new block |
| Stop and resume later | Leave app; Resume banner on Today; timer restored from `restEndsAt` | — |
| Accidental set tick | Tap again to untick | points only at finish |
| Forgot to log a set | Add set / tick it before Finish; P1: edit finished workout | P1 recompute |
| Edit previous workout | P1: open from history → edit sets → recompute points for that session | ledger by session |
| Trains on a rest day | Today card "Train anyway" or Swap | `kind=SWAPPED` (scheduled rest) |
| Misses several days | No streak loss except weekly target; P1 Comeback badge | — |
| Changes weekly schedule | Plan editor (permanent) vs Swap (this week only) | plan vs override |
| Two sessions in one day | Planned + extra | day caps apply |
| App killed mid-rest | Timer restored; alarm still fires | persisted |
| Deletes a session | Points rows removed, week rows re-checked | transaction |
| Clock/timezone change | epochDay computed at start; points keyed by session/day so no duplicates | — |

## 14. Screen-by-screen UI/UX specifications

**Today** — see §6. Primary button: `GradientButton` 56 dp. Chips: `Tag`. Profile avatar and Settings action sit in the
header. Sheets: Material 3 `ModalBottomSheet`
styled with `surfaceContainerHigh` and extra-large shape.

**Swap sheet** — title "Swap today's workout", list rows with day name, title, muscle emojis, exercise count;
"Rest today", "Pick muscles…". Segmented toggle *Just today / Swap days this week* (second option disabled when the
chosen row is today's own weekday or "Pick muscles").

**Active workout** — hero (current exercise photo, clock, progress), list of exercise cards. Card header: thumb,
name, muscle, rest; actions: ⓘ How to, ⋯ menu (Replace, Skip, Repeat, Remove). Set rows as §8.1, 48 dp touch
targets. Extra section header in orange outline. Bottom: + Add exercise, + Extra muscle, Finish. Rest panel docked
bottom with ring, time, −15/+15/pause/skip. Normal navigation dock hidden (already).

**Quick-add sheet** — §9.1. **Replace sheet** — "Replace <name>", suggestion rows with reason tag ("Alternative",
"Same muscle · same equipment"), search. **How-to sheet** — §9.3.

**Summary** — §7. Cardio distance and logged/estimated calories appear only when values exist. **Points history** —
sheet from the points chip, totals by day, newest first.

**Exercise detail** — sticky Quick log action; Overview and Directions remain scrollable behind it. **Profile** —
form for optional details plus a separate dated body-weight log and recent readings.

**Plan builder** — top-level switcher for saved plans, with two clear views:
**My week** renders Monday through Sunday in order; each day has one assignment control for a saved training or
Rest day. **Trainings** is a reusable workout library; create/edit a training, add exercises and targets, and see
which weekdays currently use it. Assigning a training never copies exercises or mutates its contents. Editing that
training updates every assignment; deleting it turns those assignments into rest days but preserves session history.

Visual system: use Material vector glyphs in a shared fixed-size box, never platform-dependent emoji as icons.
Keep tag/chip/button heights consistent, reserve the strongest color for primary actions, and avoid delayed list
staggering. Navigation transitions are short (roughly 110–160 ms); active workout controls remain 48 dp or larger.

**Settings** — new "Training" group: weekly target stepper (1–7, "Auto" = plan days), rest alerts toggle.

Accessibility: content descriptions on all icon buttons, min 48 dp targets, no information conveyed by colour only
(skipped shows the word "Skipped"; extras have a header label).

## 15. "Backend" (on-device services)
| Service | Responsibility |
|---|---|
| `SessionRepository` | start (planned/swapped/quick/extra) with previous snapshot, add/extra/repeat/replace/skip/unskip, set update with copy-forward, rest persistence, finish (+points in same transaction), delete (+revoke) |
| `PlanRepository` | existing + `resolveToday` with overrides, `swapToday` |
| `GamificationRepository` | check-in, ledger observe/total/history, weekly progress, evaluate session |
| `RestTimerController` | schedules/cancels notification + alarm from persisted state |
| Domain (`Points.kt`, `Schedule.kt`, `Replacements.kt`, `Insights.kt`) | pure rules, unit-tested |

## 16. Database changes (Room v5, AutoMigration 2→3 and 3→4 plus custom 4→5)
```mermaid
erDiagram
  PLANS ||--o{ PLAN_DAYS : has
  TRAININGS ||--o{ PLAN_DAYS : assigned_to
  TRAININGS ||--o{ PLAN_EXERCISES : contains
  EXERCISES ||--o{ PLAN_EXERCISES : uses
  SESSIONS ||--o{ SET_LOGS : has
  SESSIONS ||--o{ POINTS_LEDGER : earns
  PLANS ||--o{ SCHEDULE_OVERRIDES : overrides
  CHECK_INS
```
| Table | Change |
|---|---|
| `exercises` | + `level TEXT NULL`, + `secondaryMuscles TEXT NOT NULL DEFAULT '[]'`, + `metrics TEXT NOT NULL DEFAULT '[]'` |
| `sessions` | + `kind TEXT NOT NULL DEFAULT 'PLANNED'`, + `scheduledDayId INTEGER NULL`, + `restEndsAt INTEGER NULL`, + `restTotalSeconds INTEGER NULL`, + `restPausedRemainingMs INTEGER NULL` |
| `set_logs` | + `origin TEXT NOT NULL DEFAULT 'PLANNED'`, + `skipped INTEGER NOT NULL DEFAULT 0`, + `replacedFromId TEXT NULL`, + `muscleGroup TEXT NULL`, + `prevWeightKg REAL NULL`, + `prevReps INTEGER NULL`, + `prevDurationSeconds INTEGER NULL`, + `touched INTEGER NOT NULL DEFAULT 0`, + `metrics TEXT NOT NULL DEFAULT '{}'` |
| `check_ins` (new) | `epochDay INTEGER PK`, `createdAt INTEGER`, `source TEXT` |
| `points_ledger` (new) | `id PK`, `epochDay`, `sessionId NULL`, `type TEXT`, `points INTEGER`, `dedupeKey TEXT UNIQUE`, `detail TEXT`, `createdAt`; indices epochDay, sessionId |
| `schedule_overrides` (new) | `epochDay INTEGER PK`, `planId INTEGER`, `dayId INTEGER NULL`, `mode TEXT` |
| `body_weights` (new in v4) | `epochDay INTEGER PK`, `weightKg REAL`; one reading per day |
| `trainings` (new in v5) | `id PK`, `name`, `notes`, `createdAt`; reusable exercise list |
| `plan_days` (v5) | + nullable `trainingId`; null = rest; `title` mirrors its assigned training for Today/history compatibility |
| `plan_exercises` (v5) | `dayId` becomes `trainingId`; an exercise belongs to a reusable training, not a weekday |

No foreign keys on ledger/overrides so deleting plans/sessions never cascades away history unexpectedly; the
repository removes ledger rows for deleted sessions explicitly. Backup format v5 adds reusable trainings. The custom
4→5 migration promotes each populated legacy weekday to a training while preserving IDs; v1–v4 backups are upgraded
the same way, preserving existing sessions and schedule overrides.

## 17. Internal API (repository contracts)
```kotlin
SessionRepository.start(plan, day, kind, scheduledDayId, title): Long
SessionRepository.quickLog(exercise, QuickLog): Long    // append or create an active session
SessionRepository.addExercises(sessionId, exercises, origin)
SessionRepository.replaceExercise(sessionId, order, newExercise)
SessionRepository.setSkipped(sessionId, order, skipped)
SessionRepository.repeatExercise(sessionId, order)
SessionRepository.completeSet(set)            // toggles + copy-forward
SessionRepository.setRest(sessionId, endsAt, total, pausedRemainingMs)
SessionRepository.finish(sessionId, notes): FinishResult   // + points, one transaction
SessionRepository.delete(sessionId)                        // + revoke
PlanRepository.observeToday(): Flow<ResolvedToday>
PlanRepository.swapToday(dayId?, mode)
PlanRepository.createTraining(name): Long
PlanRepository.assign(planId, weekday, trainingId?)      // null = rest
GamificationRepository.checkIn(source)
GamificationRepository.observeSummary(): Flow<GamificationSummary> // total, today, streak, week progress
GamificationRepository.observeHistory(): Flow<List<PointsEntry>>
ProfileRepository.save(name, age, sex, heightCm, goal, experience, targetWeightKg)
ProfileRepository.logWeight(kg, epochDay)                // upsert one daily reading
```
**Future REST sketch** (only if sync is added): `POST /v1/sync` with `{since, changes:[{table,id,updatedAt,row}]}`;
UUID primary keys for synced tables, `updatedAt` + soft delete columns, server recomputes the points ledger from
sessions (client ledger is a cache) to prevent tampering.

## 18. Validation and business rules
- Weight 0–500 kg (steps of 0.25 allowed when typed), reps 0–100, duration 0–4 h. Out-of-range input is clamped.
- Quick logger sets: 1–20; timed log duration: 1 second–6 hours; cardio metric values clamp to each metric's range.
- Profile values are optional; name ≤40 chars, age 10–100, height 100–250 cm, body/target weight 25–350 kg.
- A set counts only if completed and valid (§11.1). Skipped sets never count.
- One active (unfinished) session at a time; starting another resumes the active one.
- One check-in per day; one override per day.
- Finishing a session with zero completed sets asks to discard instead.
- Points are only written in `finish` / `checkIn` transactions; UI never writes ledger rows directly.

## 19. Offline and synchronization strategy
The app is offline-first: all writes are local Room transactions. Backups (zip) are the cross-device path today.
Future sync: introduce UUIDs for user-created rows, `updatedAt`, tombstones; last-writer-wins per row; points ledger
recomputed server-side. Not built now (no accounts, privacy-first stance in AGENTS.md).

## 20. Testing strategy
- **Unit (JVM)**: PointsEngine (each rule, caps, validity, plausibility, idempotency), weekly streak/target,
  schedule override resolution (just today, swap week, rest), replacement ranking, existing Insights tests.
- **Build**: `./gradlew :app:testDebugUnitTest :app:assembleDebug`; Room validates schema 5 and migrations.
- **On device** (manual script): upgrade v4 data; confirm the existing week's assignments and session history; create
  a training, add exercises, assign Monday–Sunday, reuse a training twice, switch plans; check-in; start; steppers;
  copy-forward; lock screen during
  rest → alert; replace; skip; repeat; extra shoulders; finish → points; Today done → extra session; swap; delete
  session → points revoked; quick-log exercise from detail (completed and live); treadmill time/speed/incline/
  distance; profile save + weight upsert; export/import; dark mode.
- P1: Room migration instrumentation test, Compose UI tests for the set row and quick-log sheet.

## 21. Implementation roadmap
| Phase | Content | Depends on |
|---|---|---|
| P0-1 | Schema v3, DAOs, seeder, backup | — |
| P0-2 | Domain rules + tests | P0-1 types |
| P0-3 | Repositories (session ops, swap, gamification) | P0-1, P0-2 |
| P0-4 | Rest timer v2 | P0-1 |
| P0-5 | Session UI (logging, actions, sheets, extra) | P0-3, P0-4 |
| P0-6 | Today redesign, swap, check-in, extra entry | P0-3 |
| P0-7 | Summary + settings | P0-3 |
| P0.2 | Shared glyph/motion cleanup, quick logger, cardio metric persistence and profile/body-weight support | P0 |
| P1 | Richer stats/date filters, favorites/filters, edit finished workout, warm-up sets, overload hints, new badges | P0 |
| P2 | Supersets, body metrics, photos, recovery, reminders, plate calc, lb | P1 |
| Future | Sync/accounts, voice, Wear OS, social | — |

### Platform notes for a later web/iOS port
The domain rules (§11, §9.2, §8.3) are pure and should be ported 1:1; storage maps to IndexedDB (web) or
SwiftData/GRDB (iOS) with the same tables.
