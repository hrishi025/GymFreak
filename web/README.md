# GymFreak Web

This is the web-first, responsive UI for GymFreak. It follows the existing app's Work Sans and Sandow-inspired orange, charcoal and neutral palette. The web view is a standalone front end with sample workout content; it does not connect to the Android Room database or sync with a server yet.

The Work Sans font and exercise images are reused from the Android app's bundled assets (Work Sans is SIL OFL; the exercise images are from the free-exercise-db assets).

Plans and trainings are editable in the **My plan** screen. Create reusable training templates with muscle groups, library or custom movements, sets and rep targets; movement selectors filter to the selected muscle group, and groups can be collapsed while editing. Build multiple weekly schedules, assign training or rest days, and switch the active plan. The Today screen and workout session follow the active schedule.

From **Today**, log a cardio or strength session outside the plan. Cardio activities include treadmill, rower, bike, run, elliptical, stairs, jump rope, swimming, and a custom option. Extra strength sessions can include library or one-off movements; elapsed time and completed sets are saved separately and do not change the weekly schedule.

## Run locally

From the `workout` repository root:

```sh
python -m http.server 4173 --directory web
```

Then open `http://localhost:4173`. No package install or build step is required.

Plans, training templates, workout set checks, the selected plan day, theme preference and the in-progress session are saved in browser local storage on that device.
