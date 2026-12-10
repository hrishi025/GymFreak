const weekDays = [
  { id: "monday", short: "MON", full: "Monday", restTitle: "Recovery day", restFocus: "Rest & reset" },
  { id: "tuesday", short: "TUE", full: "Tuesday", restTitle: "Recovery day", restFocus: "Rest & reset" },
  { id: "wednesday", short: "WED", full: "Wednesday", restTitle: "Mobility reset", restFocus: "Stretch & recover" },
  { id: "thursday", short: "THU", full: "Thursday", restTitle: "Mobility reset", restFocus: "Stretch & recover" },
  { id: "friday", short: "FRI", full: "Friday", restTitle: "Recovery day", restFocus: "Rest & reset" },
  { id: "saturday", short: "SAT", full: "Saturday", restTitle: "Rest & recharge", restFocus: "Recovery day" },
  { id: "sunday", short: "SUN", full: "Sunday", restTitle: "Rest & recharge", restFocus: "Recovery day" },
];

const exercises = [
  {
    id: "barbell_bench_press",
    name: "Barbell bench press",
    group: "Chest",
    equipment: "Barbell · compound",
    image: "barbell_bench_press_0.webp",
    sets: 4,
    target: "8–10 reps",
    description: "A controlled press for building upper-body strength.",
    cue: "Keep your shoulders set and lower the bar with control.",
  },
  {
    id: "bent_over_barbell_row",
    name: "Bent-over barbell row",
    group: "Back",
    equipment: "Barbell · compound",
    image: "bent_over_barbell_row_0.webp",
    sets: 4,
    target: "8–10 reps",
    description: "A strong horizontal pull for your back and posture.",
    cue: "Brace your core and pull your elbows toward your hips.",
  },
  {
    id: "barbell_squat",
    name: "Barbell back squat",
    group: "Legs",
    equipment: "Barbell · compound",
    image: "barbell_squat_0.webp",
    sets: 4,
    target: "6–8 reps",
    description: "A foundational lower-body lift for strength and control.",
    cue: "Keep your whole foot grounded and move with a steady tempo.",
  },
  {
    id: "romanian_deadlift",
    name: "Romanian deadlift",
    group: "Legs",
    equipment: "Barbell · compound",
    image: "romanian_deadlift_0.webp",
    sets: 3,
    target: "8–10 reps",
    description: "A hinge pattern for building hamstring and glute strength.",
    cue: "Keep the bar close and push your hips back with a soft knee bend.",
  },
  {
    id: "arnold_press",
    name: "Arnold press",
    group: "Shoulders",
    equipment: "Dumbbell · compound",
    image: "arnold_press_0.webp",
    sets: 3,
    target: "10–12 reps",
    description: "A rotating shoulder press that works through a full range.",
    cue: "Move smoothly; keep your ribs down as you press overhead.",
  },
  {
    id: "assisted_pull_up",
    name: "Assisted pull-up",
    group: "Back",
    equipment: "Machine · compound",
    image: "assisted_pull_up_0.webp",
    sets: 3,
    target: "8–10 reps",
    description: "A scalable vertical pull to build toward unassisted reps.",
    cue: "Start by drawing your shoulder blades down, not by swinging.",
  },
  {
    id: "bicycle_crunch",
    name: "Bicycle crunch",
    group: "Core",
    equipment: "Bodyweight · core",
    image: "bicycle_crunch_0.webp",
    sets: 3,
    target: "12 each side",
    description: "A steady rotational core movement with control at every rep.",
    cue: "Keep your lower back settled and rotate through your ribs.",
  },
  {
    id: "bench_dips",
    name: "Bench dips",
    group: "Triceps",
    equipment: "Bodyweight · accessory",
    image: "bench_dips_0.webp",
    sets: 3,
    target: "10–12 reps",
    description: "A simple triceps accessory that works with minimal equipment.",
    cue: "Keep your shoulders comfortable and use a range you can control.",
  },
  {
    id: "push_up",
    name: "Push-up",
    group: "Chest",
    equipment: "Bodyweight · compound",
    image: "push_up_0.webp",
    sets: 3,
    target: "8–12 reps",
    description: "A classic horizontal push that scales with your strength.",
    cue: "Make one long line from head to heel and lower with control.",
  },
  {
    id: "barbell_curl",
    name: "Barbell curl",
    group: "Biceps",
    equipment: "Barbell · accessory",
    image: "barbell_curl_0.webp",
    sets: 3,
    target: "10–12 reps",
    description: "A classic curl for steadily building arm strength.",
    cue: "Keep your elbows close and avoid using momentum.",
  },
  {
    id: "walking_lunge",
    name: "Walking lunge",
    group: "Legs",
    equipment: "Bodyweight · accessory",
    image: "walking_lunge_0.webp",
    sets: 3,
    target: "10 each side",
    description: "A single-leg strength movement that challenges balance too.",
    cue: "Take a comfortable step and keep your front knee tracking forward.",
  },
  {
    id: "back_extension",
    name: "Back extension",
    group: "Back",
    equipment: "Bench · accessory",
    image: "back_extension_0.webp",
    sets: 3,
    target: "10–12 reps",
    description: "A controlled posterior-chain accessory for your back and hips.",
    cue: "Move through your hips and stop when your body forms a straight line.",
  },
];

const cardioActivities = [
  { id: "treadmill", name: "Treadmill", detail: "Walk, jog or run" },
  { id: "rowing-machine", name: "Rowing machine", detail: "Steady or interval pace" },
  { id: "crossfit-row", name: "CrossFit rowing intervals", detail: "Rower conditioning" },
  { id: "stationary-bike", name: "Stationary bike", detail: "Indoor cycling" },
  { id: "outdoor-run", name: "Outdoor run", detail: "Run or jog" },
  { id: "elliptical", name: "Elliptical", detail: "Low-impact cardio" },
  { id: "stair-climber", name: "Stair climber", detail: "Climbing intervals" },
  { id: "jump-rope", name: "Jump rope", detail: "Skipping or intervals" },
  { id: "swimming", name: "Swimming", detail: "Pool laps" },
  { id: "custom-cardio", name: "Other cardio", detail: "Name your activity" },
];

const defaultTrainings = [
  {
    id: "training-lower",
    name: "Lower strength",
    focus: "Quads · glutes",
    duration: 52,
    groups: [{
      id: "group-lower-legs",
      name: "Legs",
      exercises: [
        { exerciseId: "barbell_squat", sets: 4, target: "6–8 reps" },
        { exerciseId: "romanian_deadlift", sets: 3, target: "8–10 reps" },
        { exerciseId: "walking_lunge", sets: 3, target: "10 each side" },
      ],
    }],
  },
  {
    id: "training-push",
    name: "Push strength",
    focus: "Chest · shoulders · triceps",
    duration: 45,
    groups: [
      { id: "group-push-chest", name: "Chest", exercises: [{ exerciseId: "barbell_bench_press", sets: 4, target: "8–10 reps" }, { exerciseId: "push_up", sets: 3, target: "8–12 reps" }] },
      { id: "group-push-shoulders", name: "Shoulders & triceps", exercises: [{ exerciseId: "arnold_press", sets: 3, target: "10–12 reps" }, { exerciseId: "bench_dips", sets: 3, target: "10–12 reps" }] },
    ],
  },
  {
    id: "training-pull",
    name: "Pull & posture",
    focus: "Back · biceps · rear delts",
    duration: 48,
    groups: [
      { id: "group-pull-back", name: "Back", exercises: [{ exerciseId: "bent_over_barbell_row", sets: 4, target: "8–10 reps" }, { exerciseId: "assisted_pull_up", sets: 3, target: "8–10 reps" }, { exerciseId: "back_extension", sets: 3, target: "10–12 reps" }] },
      { id: "group-pull-arms", name: "Biceps", exercises: [{ exerciseId: "barbell_curl", sets: 3, target: "10–12 reps" }] },
    ],
  },
  {
    id: "training-full-body",
    name: "Full-body flow",
    focus: "Strength · conditioning",
    duration: 42,
    groups: [
      { id: "group-full-legs", name: "Legs", exercises: [{ exerciseId: "barbell_squat", sets: 3, target: "8–10 reps" }, { exerciseId: "walking_lunge", sets: 3, target: "10 each side" }] },
      { id: "group-full-core", name: "Chest & core", exercises: [{ exerciseId: "push_up", sets: 3, target: "8–12 reps" }, { exerciseId: "bicycle_crunch", sets: 3, target: "12 each side" }] },
    ],
  },
];

const defaultPlans = [{
  id: "plan-foundation",
  name: "6-week foundation",
  description: "Build strength with a plan that grows with you.",
  schedule: {
    monday: "training-lower",
    tuesday: null,
    wednesday: "training-push",
    thursday: null,
    friday: "training-pull",
    saturday: "training-full-body",
    sunday: null,
  },
}];

const storageKey = "gymfreak-web-v1";
const today = new Date();
const todayIndex = (today.getDay() + 6) % 7;
const defaultSchedule = defaultPlans[0].schedule;
const firstWorkoutIndex = weekDays.findIndex((day, index) => index >= todayIndex && defaultSchedule[day.id]);
const defaultSelectedDay = defaultSchedule[weekDays[todayIndex].id]
  ? weekDays[todayIndex].id
  : weekDays[firstWorkoutIndex >= 0 ? firstWorkoutIndex : 0].id;
const defaultCompletedDays = weekDays.slice(0, todayIndex).filter((day) => defaultSchedule[day.id]).map((day) => day.id);

function readSavedState() {
  try {
    const saved = JSON.parse(localStorage.getItem(storageKey) || "null");
    if (saved && typeof saved === "object") {
      const hasEditablePlanData = saved.schemaVersion === 2;
      const trainings = hasEditablePlanData && Array.isArray(saved.trainings) ? saved.trainings : defaultTrainings;
      const validTrainingIds = new Set(trainings.map((training) => training.id));
      const plans = hasEditablePlanData && Array.isArray(saved.plans) ? saved.plans : defaultPlans;
      const normalizedPlans = plans.map((plan) => ({
        ...plan,
        schedule: Object.fromEntries(weekDays.map((day) => [
          day.id,
          validTrainingIds.has(plan.schedule?.[day.id]) ? plan.schedule[day.id] : null,
        ])),
      }));
      return {
        schemaVersion: 2,
        selectedDayId: weekDays.some((day) => day.id === saved.selectedDayId) ? saved.selectedDayId : defaultSelectedDay,
        completedDays: Array.isArray(saved.completedDays) ? saved.completedDays.filter((id) => weekDays.some((day) => day.id === id)) : defaultCompletedDays,
        activeSession: saved.activeSession && typeof saved.activeSession === "object" ? saved.activeSession : null,
        addedExercises: saved.addedExercises && typeof saved.addedExercises === "object" ? saved.addedExercises : {},
        theme: saved.theme === "dark" ? "dark" : saved.theme === "light" ? "light" : null,
        trainings,
        plans: normalizedPlans,
        activePlanId: hasEditablePlanData
          ? normalizedPlans.some((plan) => plan.id === saved.activePlanId) ? saved.activePlanId : null
          : defaultPlans[0].id,
        customExercises: hasEditablePlanData && Array.isArray(saved.customExercises) ? saved.customExercises : [],
        extraSessions: hasEditablePlanData && Array.isArray(saved.extraSessions) ? saved.extraSessions : [],
      };
    }
  } catch {
    // Local storage can be unavailable in private or restricted browser contexts.
  }
  return {
    schemaVersion: 2,
    selectedDayId: defaultSelectedDay,
    completedDays: defaultCompletedDays,
    activeSession: null,
    addedExercises: {},
    theme: null,
    trainings: defaultTrainings,
    plans: defaultPlans,
    activePlanId: defaultPlans[0].id,
    customExercises: [],
    extraSessions: [],
  };
}

const state = readSavedState();
let activeFilter = "All";
let searchQuery = "";
let toastTimer;
let sessionTimer;
let activeExerciseId = null;
let managerView = "plans";
let managerDraft = null;
let extraDraft = { type: "cardio", activityId: "treadmill", customActivityName: "", movements: [] };

const $ = (selector, parent = document) => parent.querySelector(selector);
const $$ = (selector, parent = document) => [...parent.querySelectorAll(selector)];
const sessionDialog = $("#session-dialog");
const exerciseDialog = $("#exercise-dialog");
const managerDialog = $("#manager-dialog");
const managerForm = $("#manager-form");
const extraWorkoutDialog = $("#extra-workout-dialog");
const extraPickerForm = $("#extra-picker-form");
const toast = $("#toast");

function saveState() {
  try {
    state.schemaVersion = 2;
    localStorage.setItem(storageKey, JSON.stringify(state));
  } catch {
    showToast("Your browser could not save this change.");
  }
}

function setTheme(theme, persist = true) {
  document.documentElement.dataset.theme = theme;
  if (persist) {
    state.theme = theme;
    saveState();
  }
  const isDark = theme === "dark";
  ["#theme-toggle", "#theme-toggle-mobile"].forEach((selector) => {
    const button = $(selector);
    if (!button) return;
    button.setAttribute("aria-label", `Switch to ${isDark ? "light" : "dark"} mode`);
    button.setAttribute("aria-pressed", String(isDark));
    const copy = $(".theme-toggle-copy", button);
    if (copy) copy.textContent = isDark ? "Light appearance" : "Dark appearance";
  });
  const themeColor = $('meta[name="theme-color"]');
  if (themeColor) themeColor.content = isDark ? "#111214" : "#f3f3f4";
}

function formatDate(date) {
  return new Intl.DateTimeFormat(undefined, { weekday: "long", month: "long", day: "numeric" }).format(date).toUpperCase();
}

function uid(prefix) {
  const token = globalThis.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(36).slice(2)}`;
  return `${prefix}-${token}`;
}

function dateForWeekday(index) {
  const date = new Date(today);
  date.setDate(today.getDate() - todayIndex + index);
  return date;
}

function getActivePlan() {
  return state.plans.find((plan) => plan.id === state.activePlanId) || null;
}

function getTraining(id) {
  return state.trainings.find((training) => training.id === id) || null;
}

function findExercise(id) {
  return exercises.find((exercise) => exercise.id === id)
    || state.customExercises.find((exercise) => exercise.id === id)
    || null;
}

function normalizeMuscleGroup(value) {
  return String(value || "").toLowerCase().replace(/[^a-z0-9]+/g, "");
}

function getTrainingMuscleGroups() {
  const preferred = ["Chest", "Back", "Legs", "Shoulders", "Biceps", "Triceps", "Core", "Arms", "Full body"];
  const discovered = [
    ...exercises.map((exercise) => exercise.group),
    ...state.customExercises.map((exercise) => exercise.group),
    ...state.trainings.flatMap((training) => (training.groups || []).map((group) => group.name)),
    ...(managerDraft?.type === "training" ? (managerDraft.value.groups || []).map((group) => group.name) : []),
  ];
  const seen = new Set();
  return [...preferred, ...discovered]
    .map((group) => String(group || "").trim())
    .filter((group) => {
      const key = normalizeMuscleGroup(group);
      if (!key || seen.has(key)) return false;
      seen.add(key);
      return true;
    });
}

function exercisesForMuscleGroup(groupName) {
  const catalog = [...exercises, ...state.customExercises];
  const normalized = normalizeMuscleGroup(groupName);
  if (normalized === "fullbody") return catalog;
  const tokens = String(groupName || "").split(/\s*(?:&|\/|,|\+)\s*/).map(normalizeMuscleGroup).filter(Boolean);
  return catalog.filter((exercise) => {
    const group = normalizeMuscleGroup(exercise.group);
    if (group && group === normalized) return true;
    return tokens.some((token) => {
      if (token === "arms") return ["biceps", "triceps", "forearms"].includes(group);
      if (token === "core") return ["core", "abs"].includes(group);
      if (token === "legs") return ["legs", "quads", "quadriceps", "hamstrings", "glutes", "calves"].includes(group);
      return token === group;
    });
  });
}

function selectedWorkout() {
  return workoutForId(state.selectedDayId);
}

function workoutForId(id, planId = state.activePlanId, trainingIdOverride = null) {
  const day = weekDays.find((item) => item.id === id) || weekDays[todayIndex];
  const plan = state.plans.find((item) => item.id === planId) || null;
  const trainingId = trainingIdOverride || plan?.schedule?.[day.id] || null;
  const training = getTraining(trainingId);
  if (!training) {
    return {
      ...day,
      id: day.id,
      planId: plan?.id || planId || null,
      trainingId: null,
      title: plan ? day.restTitle : "Choose an active plan",
      focus: plan ? day.restFocus : "Choose or create a plan to see your weekly training.",
      duration: 0,
      image: "arm_circles_0.webp",
      muscle: "Recovery",
      rest: true,
      exercises: [],
    };
  }

  const groupNames = (training.groups || []).map((group) => group.name).filter(Boolean);
  const firstItem = (training.groups || []).flatMap((group) => group.exercises || [])[0];
  const firstExercise = findExercise(firstItem?.exerciseId);
  return {
    ...day,
    id: day.id,
    planId: plan?.id || planId || null,
    trainingId: training.id,
    title: training.name,
    focus: training.focus || groupNames.join(" · "),
    duration: Math.max(0, Number(training.duration) || 0),
    image: training.image || firstExercise?.image || "arm_circles_0.webp",
    muscle: groupNames.join(", ") || "Full body",
    rest: false,
    exercises: (training.groups || []).flatMap((group) => (group.exercises || []).map((item) => item.exerciseId).filter(Boolean)),
  };
}

function workoutExercises(workout) {
  if (Array.isArray(workout?.snapshotExercises)) return workout.snapshotExercises;
  if (workout?.rest) return [];

  const training = getTraining(workout?.trainingId);
  const templateExercises = (training?.groups || []).flatMap((group) => (group.exercises || []).map((item) => {
    const exercise = findExercise(item.exerciseId);
    if (!exercise) return null;
    return {
      ...exercise,
      group: group.name || exercise.group,
      sets: Math.max(1, Math.min(20, Number(item.sets) || exercise.sets)),
      target: item.target?.trim() || exercise.target,
    };
  })).filter(Boolean);
  const additions = state.addedExercises?.[workout?.id] || [];
  const existingIds = new Set(templateExercises.map((exercise) => exercise.id));
  const extraExercises = additions
    .filter((id) => !existingIds.has(id))
    .map(findExercise)
    .filter(Boolean);
  return [...templateExercises, ...extraExercises];
}

function getSessionWorkout() {
  if (!state.activeSession) return selectedWorkout();
  const session = state.activeSession;
  if (session.kind === "extra") {
    return {
      id: `extra-${session.id || "active"}`,
      planId: null,
      trainingId: null,
      title: session.activityName || "Extra workout",
      focus: session.activityType === "cardio" ? "Cardio · extra session" : "Strength · extra session",
      duration: 0,
      image: session.exerciseSnapshot?.[0]?.image || "arm_circles_0.webp",
      rest: false,
      extraType: session.activityType,
      snapshotExercises: session.exerciseSnapshot || [],
    };
  }
  const workout = workoutForId(session.workoutId, session.planId, session.trainingId);
  return { ...workout, snapshotExercises: session.exerciseSnapshot };
}

function migrateActiveSession() {
  const session = state.activeSession;
  if (!session) return;
  if (session.kind === "extra") {
    if (!Array.isArray(session.exerciseSnapshot)) session.exerciseSnapshot = [];
    if (!Array.isArray(session.completedSets)) session.completedSets = [];
    return;
  }
  session.planId ||= state.activePlanId;
  const workout = workoutForId(session.workoutId, session.planId, session.trainingId);
  session.trainingId ||= workout.trainingId;
  if (!Array.isArray(session.exerciseSnapshot)) {
    const resolvedWorkout = workoutForId(session.workoutId, session.planId, session.trainingId);
    session.exerciseSnapshot = workoutExercises(resolvedWorkout).map((exercise) => ({ ...exercise }));
  }
  if (!Array.isArray(session.completedSets)) session.completedSets = [];
}

function getSetTotal(workout) {
  return workoutExercises(workout).reduce((total, exercise) => total + exercise.sets, 0);
}

function getCompletedSetCount() {
  return state.activeSession?.completedSets?.length || 0;
}

function getExtraSessionsThisWeek() {
  const weekStart = new Date(today);
  weekStart.setDate(today.getDate() - todayIndex);
  weekStart.setHours(0, 0, 0, 0);
  return state.extraSessions.filter((session) => {
    const completedAt = new Date(session.completedAt);
    return !Number.isNaN(completedAt.getTime()) && completedAt >= weekStart;
  });
}

function getCompletedSessions() {
  return state.completedDays.length + getExtraSessionsThisWeek().length;
}

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, (character) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;",
  })[character]);
}

function showToast(message) {
  if (!toast) return;
  toast.textContent = message;
  toast.classList.add("is-visible");
  window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => toast.classList.remove("is-visible"), 2600);
}

function showManagerValidation(message, selector = null) {
  const hint = $("#manager-dialog-hint");
  if (hint) {
    hint.textContent = message;
    hint.classList.add("is-error");
  }
  showToast(message);
  if (selector) requestAnimationFrame(() => $(selector, managerForm)?.focus());
}

function resetManagerValidation() {
  const hint = $("#manager-dialog-hint");
  if (!hint) return;
  hint.textContent = "Your changes save on this device.";
  hint.classList.remove("is-error");
}

function openDialog(dialog) {
  if (!dialog) return;
  if (typeof dialog.showModal === "function") dialog.showModal();
  else dialog.setAttribute("open", "");
}

function closeDialog(dialog) {
  if (!dialog) return;
  if (typeof dialog.close === "function" && dialog.open) dialog.close();
  else dialog.removeAttribute("open");
}

function renderHero() {
  const workout = selectedWorkout();
  const image = $("#hero-image");
  const hasActivePlan = Boolean(getActivePlan());
  const isRest = Boolean(workout.rest);
  const workoutList = workoutExercises(workout);
  const alreadyDone = state.completedDays.includes(workout.id);
  const active = state.activeSession?.workoutId === workout.id;

  image.src = `./assets/exercises/${workout.image}`;
  image.alt = isRest ? "A quiet recovery-day movement" : `Athlete demonstrating ${workout.title.toLowerCase()}`;
  $("#hero-label").textContent = !hasActivePlan
    ? "NO ACTIVE PLAN"
    : workout.id === weekDays[todayIndex].id ? (isRest ? "TODAY · RECOVERY" : "TODAY'S SESSION") : `${workout.short} · PLANNED SESSION`;
  $("#hero-duration").textContent = !hasActivePlan ? "PLAN REQUIRED" : isRest ? "REST DAY" : `${workout.duration} MIN`;
  const selectedDayIndex = weekDays.findIndex((day) => day.id === workout.id);
  $("#hero-kicker").textContent = `WEEK 03 · DAY ${String(selectedDayIndex + 1).padStart(2, "0")}`;
  $("#hero-title").textContent = workout.title;
  $("#hero-description").innerHTML = !hasActivePlan
    ? `${escapeHtml(workout.focus)}<br />Your plan will shape the week.`
    : isRest
    ? `${escapeHtml(workout.focus)}<br />Your recovery is part of the plan.`
    : `${escapeHtml(workout.focus)}<br />${workoutList.length} exercises · ${getSetTotal(workout)} working sets`;
  $("#start-workout-label").textContent = !hasActivePlan
    ? "Choose a plan"
    : active ? "Resume workout" : alreadyDone ? "Train again" : isRest ? "Choose a quick workout" : "Start workout";
  $("#exercise-count").textContent = !hasActivePlan ? "Plan needed" : isRest ? "Recovery" : `${workoutList.length} moves`;
}

function renderWeekStrip() {
  const container = $("#week-strip");
  const todayKey = weekDays[todayIndex]?.id;
  container.innerHTML = weekDays.map((day, index) => {
    const date = dateForWeekday(index);
    const workout = workoutForId(day.id);
    const done = state.completedDays.includes(day.id) && !workout.rest;
    const current = day.id === todayKey && !done;
    const selected = day.id === state.selectedDayId;
    const classes = ["week-day", done ? "is-done" : "", current ? "is-current" : "", workout.rest ? "is-rest" : ""].filter(Boolean).join(" ");
    const status = !getActivePlan() ? "no active plan" : done ? "completed" : current ? "today" : workout.rest ? "recovery" : "planned";
    return `
      <button class="${classes}" type="button" data-select-day="${day.id}" aria-pressed="${selected}" aria-label="${day.full}, ${workout.title}, ${status}">
        <span class="week-day-name">${day.short}</span>
        <span class="week-day-number">${date.getDate()}</span>
        <span class="week-day-marker" aria-hidden="true"></span>
      </button>`;
  }).join("");
}

function renderExercisePreview() {
  const workout = selectedWorkout();
  const list = workoutExercises(workout).slice(0, 4);
  const container = $("#exercise-preview-list");
  if (!list.length) {
    container.innerHTML = `<div class="empty-state">${getActivePlan()
      ? "This is a recovery day. Rest, hydrate and come back ready."
      : "Choose an active plan to see the training assigned to each day."}</div>`;
    return;
  }
  container.innerHTML = list.map((exercise, index) => `
    <article class="exercise-preview-row">
      <span class="exercise-thumb"><img src="./assets/exercises/${escapeHtml(exercise.image)}" alt="" loading="lazy" /></span>
      <span class="exercise-preview-copy"><strong>${escapeHtml(exercise.name)}</strong><span>${exercise.sets} sets · ${escapeHtml(exercise.target)}</span></span>
      <span class="exercise-preview-index">${String(index + 1).padStart(2, "0")}</span>
      <button class="exercise-open-button" type="button" data-open-exercise="${exercise.id}" aria-label="View ${escapeHtml(exercise.name)} details">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m9 18 6-6-6-6" /></svg>
      </button>
    </article>`).join("");
}

function renderActivityChart(target, heights, labels, todayMarker = true) {
  target.innerHTML = heights.map((height, index) => `
    <span class="chart-bar ${todayMarker && index === heights.length - 1 ? "is-today" : ""}" aria-hidden="true">
      <span class="chart-bar-fill" style="height:${Math.max(8, Math.min(100, height))}%"></span>
      <span class="chart-bar-label">${labels[index]}</span>
    </span>`).join("");
}

function renderStats() {
  const completed = getCompletedSessions();
  const goal = 4;
  const percent = Math.min(100, Math.round((completed / goal) * 100));
  const remaining = Math.max(0, goal - completed);
  $("#sessions-complete").textContent = String(completed);
  $("#sessions-label").textContent = `${completed} ${completed === 1 ? "session" : "sessions"}`;
  $("#sessions-support").textContent = remaining === 0 ? "Weekly goal reached. Beautiful work." : `${remaining} more to hit your weekly goal.`;
  $("#weekly-goal-value").textContent = String(percent);
  $("#progress-ring").style.setProperty("--ring-progress", `${percent}%`);
  $("#progress-ring").setAttribute("aria-label", `${completed} of ${goal} weekly workouts complete`);
  $("#progress-session-count").textContent = String(completed);
  $("#progress-feature-track").style.width = `${percent}%`;
  $("#progress-feature-caption").textContent = `${completed} of ${goal} weekly sessions complete`;
  const extraMinutes = getExtraSessionsThisWeek().reduce((total, session) => total + Math.round((Number(session.durationSeconds) || 0) / 60), 0);
  const plannedMinutes = Math.max(0, state.completedDays.length - defaultCompletedDays.length) * 45;
  $("#weekly-minutes").textContent = String(164 + plannedMinutes + extraMinutes);
  $("#progress-minute-count").textContent = $("#weekly-minutes").textContent;

  const activityChart = $("#activity-chart");
  renderActivityChart(activityChart, [24, 48, 78, 32, 67, 35, 56], ["M", "T", "W", "T", "F", "S", "S"]);
  renderActivityChart($("#volume-chart"), [38, 20, 67, 35, 82, 51, Math.min(92, 35 + completed * 9)], ["M", "T", "W", "T", "F", "S", "S"]);
}

function renderExtraSessions() {
  const sessions = getExtraSessionsThisWeek();
  const recentSessions = state.extraSessions.slice(0, 2);
  const minutes = sessions.reduce((total, session) => total + Math.round((Number(session.durationSeconds) || 0) / 60), 0);
  $("#extra-session-count").textContent = `${sessions.length} ${sessions.length === 1 ? "extra" : "extras"}`;
  $("#extra-session-summary").textContent = sessions.length
    ? `${sessions.length} extra ${sessions.length === 1 ? "session" : "sessions"} logged · ${minutes} min beyond your plan this week.`
    : "Log cardio or a bonus strength session without changing your active plan.";
  $("#extra-session-recent").innerHTML = recentSessions.map((session) => `
    <div class="extra-session-row">
      <span class="extra-session-mark" aria-hidden="true">${session.activityType === "cardio" ? "↗" : "+"}</span>
      <span><strong>${escapeHtml(session.activityName)}</strong><small>${Math.max(1, Math.round((Number(session.durationSeconds) || 0) / 60))} min · ${session.activityType === "cardio" ? "Cardio" : `${Number(session.completedSets) || 0} sets`}</small></span>
    </div>`).join("");
}

function renderExtraPicker() {
  const isCardio = extraDraft.type === "cardio";
  $$(".extra-kind-tab").forEach((button) => {
    const selected = button.dataset.extraKind === extraDraft.type;
    button.classList.toggle("is-selected", selected);
    button.setAttribute("aria-selected", String(selected));
  });

  if (isCardio) {
    const custom = extraDraft.activityId === "custom-cardio";
    $("#extra-picker-form").innerHTML = `
      <label class="manager-field">
        <span>Cardio activity</span>
        <select id="extra-cardio-select">
          ${cardioActivities.map((activity) => `<option value="${escapeHtml(activity.id)}" ${activity.id === extraDraft.activityId ? "selected" : ""}>${escapeHtml(activity.name)} · ${escapeHtml(activity.detail)}</option>`).join("")}
        </select>
      </label>
      ${custom ? `<label class="manager-field"><span>Name your cardio</span><input id="extra-custom-cardio-name" maxlength="48" value="${escapeHtml(extraDraft.customActivityName)}" placeholder="e.g. SkiErg intervals" /></label>` : ""}
      <p class="extra-picker-note">A timer starts with your session. Finish it when you're done to log the time.</p>`;
    $("#extra-session-start").disabled = custom && !extraDraft.customActivityName.trim();
    return;
  }

  const catalog = [...exercises, ...state.customExercises];
  $("#extra-picker-form").innerHTML = `
    <div class="extra-strength-add-row">
      <label class="manager-field">
        <span>Choose a movement</span>
        <select id="extra-movement-select">
          <option value="" ${!extraDraft.selectedMovementId ? "selected" : ""}>Select a movement…</option>
          ${catalog.map((exercise) => `<option value="${escapeHtml(exercise.id)}" ${exercise.id === extraDraft.selectedMovementId ? "selected" : ""}>${escapeHtml(exercise.name)} · ${escapeHtml(exercise.group)}</option>`).join("")}
          <option value="__custom__" ${extraDraft.selectedMovementId === "__custom__" ? "selected" : ""}>Add a one-off movement…</option>
        </select>
      </label>
      <button class="button-secondary" type="button" data-add-extra-movement>Add movement</button>
    </div>
    ${extraDraft.selectedMovementId === "__custom__" ? `<label class="manager-field extra-custom-movement-field"><span>Name your movement</span><input id="extra-custom-movement-name" maxlength="48" value="${escapeHtml(extraDraft.customMovementName)}" placeholder="e.g. Band curls" /></label>` : ""}
    <div class="extra-movement-list">
      ${extraDraft.movements.length ? extraDraft.movements.map((movement) => `
        <article class="extra-movement-row">
          <div><strong>${escapeHtml(movement.name)}</strong><small>${escapeHtml(movement.group || "Extra movement")}</small></div>
          <label><span>Sets</span><input type="number" min="1" max="20" value="${movement.sets}" data-extra-movement-sets="${escapeHtml(movement.id)}" /></label>
          <label><span>Target</span><input type="text" maxlength="24" value="${escapeHtml(movement.target || "8–12 reps")}" data-extra-movement-target="${escapeHtml(movement.id)}" /></label>
          <button class="editor-remove-button" type="button" data-remove-extra-movement="${escapeHtml(movement.id)}">Remove</button>
        </article>`).join("") : '<p class="extra-picker-note">Add one or more movements. They will not be added to your plan.</p>'}
    </div>`;
  $("#extra-session-start").disabled = !extraDraft.movements.length;
}

function openExtraWorkoutPicker() {
  if (state.activeSession) {
    openWorkoutSession();
    showToast("Finish your current session before starting an extra one.");
    return;
  }
  extraDraft = { type: "cardio", activityId: "treadmill", customActivityName: "", movements: [], selectedMovementId: "" };
  renderExtraPicker();
  openDialog(extraWorkoutDialog);
}

function renderPlan() {
  const container = $("#plan-grid");
  if (!getActivePlan()) {
    container.innerHTML = `
      <div class="empty-state manager-empty-state">
        <strong>No active plan selected.</strong>
        <span>Activate a saved plan above to see its weekly schedule and start a workout.</span>
      </div>`;
    return;
  }
  container.innerHTML = weekDays.map((day, index) => {
    const workout = workoutForId(day.id);
    const completed = state.completedDays.includes(day.id) && !workout.rest;
    const isToday = index === todayIndex;
    const status = !getActivePlan() ? "NO PLAN" : completed ? "DONE" : isToday ? "TODAY" : workout.rest ? "RECOVERY" : "PLANNED";
    const statusClass = completed ? "" : isToday ? "is-today" : "";
    const details = workout.rest ? (getActivePlan() ? "Recovery is part of the work." : "Choose a plan to schedule this day.") : `${workoutExercises(workout).length} exercises · ${workout.duration} min`;
    const action = workout.rest
      ? `<span class="plan-day-bottom"><span>${escapeHtml(details)}</span><span class="plan-day-status">REST</span></span>`
      : `<span class="plan-day-bottom"><span>${escapeHtml(details)}</span><button class="plan-start-button" type="button" data-start-day="${day.id}">Start <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h13m-5-5 5 5-5 5" /></svg></button></span>`;
    return `
      <article class="plan-day-card">
        <div class="plan-day-photo">
          <img src="./assets/exercises/${escapeHtml(workout.image)}" alt="" loading="lazy" />
          <span>${day.short}</span>
        </div>
        <div class="plan-day-copy">
          <div class="plan-day-meta"><span>DAY ${String(index + 1).padStart(2, "0")}</span><span class="plan-day-status ${statusClass}">${status}</span></div>
          <h3>${escapeHtml(workout.title)}</h3>
          <p>${escapeHtml(workout.focus)}</p>
          ${action}
        </div>
      </article>`;
  }).join("");
}

function trainingExerciseCount(training) {
  return (training?.groups || []).reduce((total, group) => total + (group.exercises || []).length, 0);
}

function planTrainingCount(plan) {
  return weekDays.filter((day) => Boolean(getTraining(plan?.schedule?.[day.id]))).length;
}

function setManagerView(view) {
  managerView = view === "trainings" ? "trainings" : "plans";
  $$("[data-plan-view]").forEach((button) => {
    const selected = button.dataset.planView === managerView;
    button.classList.toggle("is-selected", selected);
    button.setAttribute("aria-selected", String(selected));
    button.tabIndex = selected ? 0 : -1;
  });
  $$("[data-manager-panel]").forEach((panel) => {
    panel.hidden = panel.dataset.managerPanel !== managerView;
  });
}

function renderActivePlanSummary() {
  const plan = getActivePlan();
  const days = planTrainingCount(plan);
  const completed = plan ? state.completedDays.filter((id) => Boolean(plan.schedule[id])).length : 0;
  const percent = days ? Math.min(100, Math.round((completed / days) * 100)) : 0;
  $("#active-plan-banner").classList.toggle("is-empty", !plan);
  $("#active-plan-chip").textContent = plan ? "ACTIVE PLAN" : "NO ACTIVE PLAN";
  $("#active-plan-name").textContent = plan?.name || "Your week, your way";
  $("#active-plan-description").textContent = plan?.description || "Create a plan or activate one of your saved weeks.";
  $("#active-plan-training-days").textContent = plan ? `${days} TRAINING ${days === 1 ? "DAY" : "DAYS"}` : "NO TRAINING DAYS";
  $("#active-plan-day-caption").textContent = plan ? "in this plan" : "select a plan";
  $("#active-plan-progress-track").style.width = `${percent}%`;
  $("#active-plan-summary").textContent = plan
    ? `${completed} of ${days} scheduled days complete this week.`
    : "Your schedule will appear here once a plan is active.";
  $("#active-plan-mark").textContent = String(days).padStart(2, "0");
  $("#active-week-count").textContent = plan ? `${days} training ${days === 1 ? "day" : "days"}` : "No active plan";
}

function renderPlanManager() {
  renderActivePlanSummary();
  $("#manager-count").textContent = `${state.plans.length} ${state.plans.length === 1 ? "plan" : "plans"} · ${state.trainings.length} ${state.trainings.length === 1 ? "training" : "trainings"}`;

  $("#plan-list").innerHTML = state.plans.length ? state.plans.map((plan) => {
    const active = plan.id === state.activePlanId;
    const schedule = weekDays.map((day) => {
      const training = getTraining(plan.schedule?.[day.id]);
      const label = training ? `${day.full}: ${training.name}` : `${day.full}: Rest day`;
      return `<span class="manager-weekday ${training ? "has-training" : ""}" title="${escapeHtml(label)}" aria-label="${escapeHtml(label)}"><span>${day.short}</span><i aria-hidden="true"></i></span>`;
    }).join("");
    return `
      <article class="manager-card ${active ? "is-active" : ""}">
        <div class="manager-card-top">
          <div class="manager-card-copy">
            <div class="manager-card-title-row">
              <h3>${escapeHtml(plan.name)}</h3>
              ${active ? '<span class="manager-status">ACTIVE</span>' : ""}
            </div>
            <p>${escapeHtml(plan.description || `${planTrainingCount(plan)} training days each week.`)}</p>
          </div>
          <span class="manager-card-count">${planTrainingCount(plan)} days</span>
        </div>
        <div class="manager-week-strip" aria-label="Weekly plan schedule">${schedule}</div>
        <div class="manager-card-actions">
          ${active
            ? '<button class="manager-action manager-action-muted" type="button" data-deactivate-plan>Pause plan</button>'
            : `<button class="manager-action manager-action-primary" type="button" data-activate-plan="${escapeHtml(plan.id)}">Set active</button>`}
          <button class="manager-action" type="button" data-edit-plan="${escapeHtml(plan.id)}">Edit</button>
          <button class="manager-action manager-action-danger" type="button" data-delete-plan="${escapeHtml(plan.id)}">Delete</button>
        </div>
      </article>`;
  }).join("") : `
    <div class="empty-state manager-empty-state">
      <strong>No weekly plans yet.</strong>
      <span>Create a plan, assign trainings to days, and choose which week is active.</span>
    </div>`;

  $("#training-list").innerHTML = state.trainings.length ? state.trainings.map((training) => {
    const groupSummary = (training.groups || []).map((group) => `
      <span class="training-group-chip">${escapeHtml(group.name)} <small>${(group.exercises || []).length}</small></span>`).join("");
    return `
      <article class="manager-card training-manager-card">
        <div class="manager-card-top">
          <div class="manager-card-copy">
            <h3>${escapeHtml(training.name)}</h3>
            <p>${escapeHtml(training.focus || "A reusable training session")}</p>
          </div>
          <span class="manager-card-count">${trainingExerciseCount(training)} moves</span>
        </div>
        <div class="training-group-list">${groupSummary || '<span class="training-group-chip">Add a muscle group</span>'}</div>
        <div class="manager-card-actions">
          <button class="manager-action manager-action-primary" type="button" data-edit-training="${escapeHtml(training.id)}">Edit training</button>
          <button class="manager-action manager-action-danger" type="button" data-delete-training="${escapeHtml(training.id)}">Delete</button>
        </div>
      </article>`;
  }).join("") : `
    <div class="empty-state manager-empty-state">
      <strong>No trainings yet.</strong>
      <span>Create a training template first, then add it to any weekly plan.</span>
    </div>`;

  setManagerView(managerView);
}

function openPlanEditor(planId = null) {
  const existing = state.plans.find((plan) => plan.id === planId);
  const schedule = existing?.schedule || Object.fromEntries(weekDays.map((day) => [day.id, null]));
  managerDraft = {
    type: "plan",
    isEdit: Boolean(existing),
    setActiveOnSave: existing ? state.activePlanId === existing.id : true,
    value: existing
      ? JSON.parse(JSON.stringify(existing))
      : { id: null, name: "", description: "", schedule: { ...schedule } },
  };
  resetManagerValidation();
  $("#manager-dialog-kicker").textContent = existing ? "REFINE YOUR WEEK" : "PLAN BUILDER";
  $("#manager-dialog-title").textContent = existing ? "Edit weekly plan" : "Create a weekly plan";
  $("#manager-save").textContent = existing ? "Save plan" : "Create plan";
  renderManagerEditor();
  openDialog(managerDialog);
  requestAnimationFrame(() => $("#plan-draft-name")?.focus());
}

function openTrainingEditor(trainingId = null) {
  const existing = state.trainings.find((training) => training.id === trainingId);
  managerDraft = {
    type: "training",
    isEdit: Boolean(existing),
    collapsedGroups: [],
    value: existing
      ? JSON.parse(JSON.stringify(existing))
      : { id: null, name: "", focus: "", duration: 45, groups: [] },
  };
  resetManagerValidation();
  $("#manager-dialog-kicker").textContent = existing ? "TUNE YOUR SESSION" : "TRAINING BUILDER";
  $("#manager-dialog-title").textContent = existing ? "Edit training" : "Create a training";
  $("#manager-save").textContent = existing ? "Save training" : "Create training";
  renderManagerEditor();
  openDialog(managerDialog);
  requestAnimationFrame(() => $("#training-draft-name")?.focus());
}

function closeManagerEditor() {
  closeDialog(managerDialog);
  managerDraft = null;
}

function renderManagerEditor() {
  if (!managerDraft) return;
  if (managerDraft.type === "plan") {
    const plan = managerDraft.value;
    const dayRows = weekDays.map((day) => `
      <label class="manager-day-field">
        <span><strong>${day.full}</strong><small>${plan.schedule?.[day.id] ? "Training assigned" : "Recovery / rest"}</small></span>
        <select data-plan-day="${day.id}" aria-label="${day.full} training">
          <option value="">Rest day</option>
          ${state.trainings.map((training) => `
            <option value="${escapeHtml(training.id)}" ${plan.schedule?.[day.id] === training.id ? "selected" : ""}>${escapeHtml(training.name)}</option>
          `).join("")}
        </select>
      </label>`).join("");
    managerForm.innerHTML = `
      <div class="manager-form-grid">
        <label class="manager-field manager-field-wide">
          <span>Plan name</span>
          <input id="plan-draft-name" data-plan-field="name" maxlength="48" value="${escapeHtml(plan.name)}" placeholder="e.g. Strength foundation" />
        </label>
        <label class="manager-field manager-field-wide">
          <span>Short description <small>optional</small></span>
          <input data-plan-field="description" maxlength="90" value="${escapeHtml(plan.description || "")}" placeholder="A steady week built around strength" />
        </label>
      </div>
      <div class="manager-form-section">
        <div class="manager-form-section-heading">
          <div><strong>Set your week</strong><span>Choose a training or leave the day open for recovery.</span></div>
          <span class="count-pill">${weekDays.length} days</span>
        </div>
        <div class="manager-day-list">${dayRows}</div>
        ${state.trainings.length ? "" : '<p class="manager-form-note">Create a training first to assign workouts in this plan.</p>'}
      </div>
      <label class="manager-active-toggle">
        <input type="checkbox" data-plan-active ${managerDraft.setActiveOnSave ? "checked" : ""} />
        <span><strong>Make this my active plan</strong><small>Your home screen and weekly schedule will follow this plan.</small></span>
      </label>`;
    return;
  }

  const training = managerDraft.value;
  const muscleGroups = getTrainingMuscleGroups();
  const groups = (training.groups || []).map((group) => {
    const collapsed = managerDraft.collapsedGroups.includes(group.id);
    const matchingExercises = exercisesForMuscleGroup(group.name);
    const rows = (group.exercises || []).map((item, exerciseIndex) => {
      const exercise = item.exerciseId ? findExercise(item.exerciseId) : null;
      const custom = !item.exerciseId;
      const catalogCustom = exercise && state.customExercises.some((option) => option.id === exercise.id);
      const outsideGroup = exercise && !matchingExercises.some((option) => option.id === exercise.id);
      const rowOptions = outsideGroup ? [exercise, ...matchingExercises] : matchingExercises;
      const selectedOptions = rowOptions.map((option) => `
        <option value="${escapeHtml(option.id)}" ${item.exerciseId === option.id ? "selected" : ""} ${outsideGroup && option.id === exercise.id ? "disabled" : ""}>${escapeHtml(option.name)}${outsideGroup && option.id === exercise.id ? ` · currently ${escapeHtml(exercise.group)}` : ""}</option>`).join("");
      return `
        <article class="training-exercise-editor">
          <div class="training-exercise-editor-top">
            <span>${exercise ? escapeHtml(exercise.name) : "Custom movement"}</span>
            <button class="editor-remove-button" type="button" data-remove-training-exercise="${escapeHtml(group.id)}" data-exercise-index="${exerciseIndex}">Remove</button>
          </div>
          <label class="manager-field">
            <span>Movement</span>
            <select data-template-exercise="${escapeHtml(group.id)}" data-exercise-index="${exerciseIndex}" aria-label="${escapeHtml(group.name)} movement">
              ${custom ? '<option value="__custom__" selected>Custom movement</option>' : ""}
              ${selectedOptions}
              ${custom ? "" : '<option value="__custom__">Create a custom movement…</option>'}
            </select>
          </label>
          ${custom || catalogCustom ? `
            <label class="manager-field">
              <span>Custom movement name</span>
              <input data-custom-exercise-name="${escapeHtml(group.id)}" data-exercise-index="${exerciseIndex}" maxlength="48" value="${escapeHtml(custom ? item.name || "" : item.customName ?? exercise.name)}" placeholder="e.g. Resistance-band row" />
            </label>` : ""}
          ${outsideGroup ? '<p class="manager-form-note">This movement belongs to another muscle group. Choose a matching movement or change the group.</p>' : ""}
          <div class="training-target-fields">
            <label class="manager-field"><span>Sets</span><input type="number" min="1" max="20" data-exercise-sets="${escapeHtml(group.id)}" data-exercise-index="${exerciseIndex}" value="${Math.max(1, Number(item.sets) || exercise?.sets || 3)}" /></label>
            <label class="manager-field"><span>Target reps</span><input type="text" maxlength="24" data-exercise-target="${escapeHtml(group.id)}" data-exercise-index="${exerciseIndex}" value="${escapeHtml(item.target || exercise?.target || "8–12 reps")}" placeholder="8–12 reps" /></label>
          </div>
        </article>`;
    }).join("");
    const groupOptions = muscleGroups.map((name) => `
      <option value="${escapeHtml(name)}" ${normalizeMuscleGroup(name) === normalizeMuscleGroup(group.name) ? "selected" : ""}>${escapeHtml(name)}</option>`).join("");
    const libraryOptions = matchingExercises.map((exercise) => `
      <option value="${escapeHtml(exercise.id)}">${escapeHtml(exercise.name)}</option>`).join("");
    return `
      <section class="training-group-editor ${collapsed ? "is-collapsed" : ""}">
        <div class="training-group-editor-heading">
          <label class="manager-field"><span>Muscle group</span>
            <select data-training-group-name="${escapeHtml(group.id)}" aria-label="Muscle group for ${escapeHtml(group.name)}">${groupOptions}</select>
          </label>
          <button class="group-collapse-button" type="button" data-toggle-training-group="${escapeHtml(group.id)}" aria-expanded="${!collapsed}">${collapsed ? "Expand" : "Collapse"}</button>
          <button class="editor-remove-button" type="button" data-remove-training-group="${escapeHtml(group.id)}">Remove group</button>
        </div>
        <div class="training-exercise-editor-list">${rows || '<p class="manager-form-note">Add a movement from the library or create a custom one.</p>'}</div>
        <div class="training-group-add-row">
          <label class="manager-field">
            <span>Only ${escapeHtml(group.name)} movements</span>
            <select data-add-library-exercise="${escapeHtml(group.id)}" aria-label="Add ${escapeHtml(group.name)} movement">
              <option value="">Choose a ${escapeHtml(group.name)} movement…</option>
              ${libraryOptions || `<option value="" disabled>No ${escapeHtml(group.name)} movements in the library</option>`}
            </select>
          </label>
          <button class="button-secondary" type="button" data-add-custom-exercise="${escapeHtml(group.id)}">Custom movement</button>
        </div>
      </section>`;
  }).join("");
  const quickGroups = muscleGroups;
  managerForm.innerHTML = `
    <div class="manager-form-grid">
      <label class="manager-field manager-field-wide">
        <span>Training name</span>
        <input id="training-draft-name" data-training-field="name" maxlength="48" value="${escapeHtml(training.name)}" placeholder="e.g. Upper-body strength" />
      </label>
      <label class="manager-field">
        <span>Focus <small>optional</small></span>
        <input data-training-field="focus" maxlength="64" value="${escapeHtml(training.focus || "")}" placeholder="Chest · shoulders · triceps" />
      </label>
      <label class="manager-field">
        <span>Duration <small>minutes</small></span>
        <input type="number" min="10" max="240" data-training-field="duration" value="${Math.max(10, Number(training.duration) || 45)}" />
      </label>
    </div>
    <div class="manager-form-section">
      <div class="manager-form-section-heading">
        <div><strong>Build exercise groups</strong><span>Set the target for each movement in this training.</span></div>
      </div>
      <div class="quick-group-row">
        ${quickGroups.map((name) => {
          const safeName = escapeHtml(name);
          return `<button class="quick-group-chip" type="button" data-add-training-group="${safeName}">+ ${safeName}</button>`;
        }).join("")}
      </div>
      <div class="custom-group-add-row">
        <label class="manager-field"><span>Custom group</span><input id="custom-group-name" maxlength="36" placeholder="e.g. Forearms" /></label>
        <button class="button-secondary" type="button" data-add-custom-group>Add group</button>
      </div>
      <div class="training-group-editor-list">${groups || '<div class="empty-state manager-empty-state"><strong>Start with a muscle group.</strong><span>Use a quick group above or create your own.</span></div>'}</div>
    </div>`;
}

function addTrainingGroup(name) {
  const groupName = name.trim();
  if (!groupName || !managerDraft || managerDraft.type !== "training") return;
  managerDraft.value.groups.push({ id: uid("group"), name: groupName, exercises: [] });
  renderManagerEditor();
}

function findDraftGroup(groupId) {
  return managerDraft?.value?.groups?.find((group) => group.id === groupId) || null;
}

function addCustomMovement(groupId) {
  const group = findDraftGroup(groupId);
  if (!group) return;
  group.exercises.push({ id: uid("custom"), exerciseId: null, name: "", sets: 3, target: "8–12 reps" });
  renderManagerEditor();
  requestAnimationFrame(() => $(`[data-custom-exercise-name="${groupId}"]`, managerForm)?.focus());
}

function addLibraryMovement(groupId, exerciseId) {
  const group = findDraftGroup(groupId);
  const exercise = findExercise(exerciseId);
  if (!group || !exercise) return;
  if (!exercisesForMuscleGroup(group.name).some((item) => item.id === exerciseId)) {
    showToast(`Choose a movement for ${group.name}.`);
    return;
  }
  if (group.exercises.some((item) => item.exerciseId === exerciseId)) {
    showToast("That movement is already in this group.");
    return;
  }
  group.exercises.push({ id: uid("move"), exerciseId, sets: exercise.sets, target: exercise.target });
  renderManagerEditor();
}

function saveManagerDraft() {
  if (!managerDraft) return;
  const draft = managerDraft;
  if (draft.type === "plan") {
    const name = String(draft.value.name || "").trim();
    if (!name) {
      showManagerValidation("Give this plan a name.", "#plan-draft-name");
      return;
    }
    const schedule = Object.fromEntries(weekDays.map((day) => {
      const assigned = draft.value.schedule?.[day.id];
      return [day.id, state.trainings.some((training) => training.id === assigned) ? assigned : null];
    }));
    if (draft.setActiveOnSave && !Object.values(schedule).some(Boolean)) {
      showManagerValidation("Add at least one training day before activating.");
      return;
    }
    const plan = {
      ...draft.value,
      id: draft.value.id || uid("plan"),
      name,
      description: String(draft.value.description || "").trim(),
      schedule,
    };
    const index = state.plans.findIndex((item) => item.id === plan.id);
    if (index < 0) state.plans.push(plan);
    else state.plans[index] = plan;
    if (draft.setActiveOnSave) {
      state.activePlanId = plan.id;
      if (!plan.schedule[state.selectedDayId]) {
        const firstScheduledDay = weekDays.find((day) => plan.schedule[day.id]);
        if (firstScheduledDay) state.selectedDayId = firstScheduledDay.id;
      }
    }
    else if (state.activePlanId === plan.id) state.activePlanId = null;
    saveState();
    closeManagerEditor();
    setManagerView("plans");
    refreshDashboard();
    showToast(draft.isEdit ? "Plan updated." : "Plan created.");
    return;
  }

  const training = draft.value;
  const name = String(training.name || "").trim();
  const groups = Array.isArray(training.groups) ? training.groups : [];
  if (!name) {
    showManagerValidation("Give this training a name.", "#training-draft-name");
    return;
  }
  if (!groups.length || !trainingExerciseCount(training)) {
    showManagerValidation("Add at least one movement to this training.");
    return;
  }
  for (const group of groups) {
    if (!String(group.name || "").trim()) {
      showManagerValidation("Choose a muscle group for every exercise group.", `[data-training-group-name="${group.id}"]`);
      return;
    }
    for (const [exerciseIndex, item] of (group.exercises || []).entries()) {
      if (!item.exerciseId) {
        const customName = String(item.name || "").trim();
        if (!customName) {
          showManagerValidation(
            "Name each custom movement before saving.",
            `[data-custom-exercise-name="${group.id}"][data-exercise-index="${exerciseIndex}"]`,
          );
          return;
        }
      } else if (!findExercise(item.exerciseId)) {
        showManagerValidation(
          "Choose a movement from the list or remove the unavailable one.",
          `[data-template-exercise="${group.id}"][data-exercise-index="${exerciseIndex}"]`,
        );
        return;
      } else if (!exercisesForMuscleGroup(group.name).some((exercise) => exercise.id === item.exerciseId)) {
        showManagerValidation(
          `Replace this movement with one for ${group.name}, or change the muscle group back.`,
          `[data-template-exercise="${group.id}"][data-exercise-index="${exerciseIndex}"]`,
        );
        return;
      } else if (state.customExercises.some((exercise) => exercise.id === item.exerciseId)
        && !String(item.customName ?? findExercise(item.exerciseId).name).trim()) {
        showManagerValidation(
          "Custom movement names cannot be empty.",
          `[data-custom-exercise-name="${group.id}"][data-exercise-index="${exerciseIndex}"]`,
        );
        return;
      }
    }
  }

  const newCustomExercises = [];
  const customNameUpdates = new Map();
  for (const group of groups) {
    group.name = String(group.name || "").trim();
    for (const item of group.exercises || []) {
      if (!item.exerciseId) {
        const exercise = {
          id: item.id || uid("custom"),
          name: String(item.name || "").trim(),
          group: group.name,
          equipment: "Custom movement",
          image: "arm_circles_0.webp",
          sets: Math.max(1, Math.min(20, Number(item.sets) || 3)),
          target: String(item.target || "").trim() || "8–12 reps",
          description: "A custom movement in your training plan.",
          cue: "Use controlled reps and a range that feels comfortable.",
        };
        newCustomExercises.push(exercise);
        item.exerciseId = exercise.id;
        delete item.name;
        item.id = uid("move");
      } else if (item.customName !== undefined && state.customExercises.some((exercise) => exercise.id === item.exerciseId)) {
        customNameUpdates.set(item.exerciseId, String(item.customName).trim());
        delete item.customName;
      }
      const exercise = findExercise(item.exerciseId);
      item.sets = Math.max(1, Math.min(20, Number(item.sets) || exercise?.sets || 3));
      item.target = String(item.target || "").trim() || exercise?.target || "8–12 reps";
      if (!item.id) item.id = uid("move");
    }
  }
  for (const [exerciseId, customName] of customNameUpdates) {
    const exercise = state.customExercises.find((item) => item.id === exerciseId);
    if (exercise) exercise.name = customName;
  }
  state.customExercises.push(...newCustomExercises);
  training.name = name;
  training.focus = String(training.focus || "").trim();
  training.duration = Math.max(10, Math.min(240, Number(training.duration) || 45));
  const savedTraining = {
    ...training,
    id: training.id || uid("training"),
    name,
    focus: training.focus || [...new Set(groups.map((group) => group.name))].join(" · "),
    image: findExercise(groups[0]?.exercises?.[0]?.exerciseId)?.image || "arm_circles_0.webp",
  };
  const index = state.trainings.findIndex((item) => item.id === savedTraining.id);
  if (index < 0) state.trainings.push(savedTraining);
  else state.trainings[index] = savedTraining;
  saveState();
  closeManagerEditor();
  setManagerView("trainings");
  refreshDashboard();
  showToast(draft.isEdit ? "Training updated." : "Training created.");
}

function submitManagerEditor(event) {
  event?.preventDefault();
  try {
    saveManagerDraft();
  } catch (error) {
    console.error("Unable to save the plan or training.", error);
    showManagerValidation("We couldn't save this yet. Check the fields and try again.");
  }
}

function deletePlan(planId) {
  const plan = state.plans.find((item) => item.id === planId);
  if (!plan) return;
  if (state.activeSession?.planId === planId) {
    showToast("Finish the active workout before deleting its plan.");
    return;
  }
  if (!window.confirm(`Delete "${plan.name}"? Its scheduled days will be removed.`)) return;
  state.plans = state.plans.filter((item) => item.id !== planId);
  if (state.activePlanId === planId) state.activePlanId = null;
  saveState();
  refreshDashboard();
  showToast("Plan deleted.");
}

function deleteTraining(trainingId) {
  const training = getTraining(trainingId);
  if (!training) return;
  if (state.activeSession?.trainingId === trainingId) {
    showToast("Finish the active workout before deleting this training.");
    return;
  }
  if (!window.confirm(`Delete "${training.name}"? Plans using it will show a rest day instead.`)) return;
  state.trainings = state.trainings.filter((item) => item.id !== trainingId);
  state.plans.forEach((plan) => {
    weekDays.forEach((day) => {
      if (plan.schedule[day.id] === trainingId) plan.schedule[day.id] = null;
    });
  });
  saveState();
  refreshDashboard();
  showToast("Training deleted.");
}

function activatePlan(planId) {
  const plan = state.plans.find((item) => item.id === planId);
  if (!plan) return;
  state.activePlanId = plan.id;
  if (!plan.schedule[state.selectedDayId]) {
    const firstScheduledDay = weekDays.find((day) => plan.schedule[day.id]);
    if (firstScheduledDay) state.selectedDayId = firstScheduledDay.id;
  }
  saveState();
  refreshDashboard();
  showToast(`${plan.name} is now active.`);
}

function deactivatePlan() {
  state.activePlanId = null;
  saveState();
  refreshDashboard();
  showToast("Plan paused. Your trainings are saved.");
}

function renderLibrary() {
  const filtered = [...exercises, ...state.customExercises].filter((exercise) => {
    const matchesGroup = activeFilter === "All" || exercise.group === activeFilter;
    const searchText = `${exercise.name} ${exercise.group} ${exercise.equipment}`.toLowerCase();
    return matchesGroup && searchText.includes(searchQuery.toLowerCase().trim());
  });
  $("#library-result-count").textContent = `${filtered.length} ${filtered.length === 1 ? "movement" : "movements"}`;
  const container = $("#library-grid");
  if (!filtered.length) {
    container.innerHTML = `<div class="empty-state">No movements found. Try another search or muscle group.</div>`;
    return;
  }
  container.innerHTML = filtered.map((exercise) => `
    <article class="library-card">
      <div class="library-card-image">
        <img src="./assets/exercises/${escapeHtml(exercise.image)}" alt="" loading="lazy" />
        <span class="library-muscle-tag">${escapeHtml(exercise.group.toUpperCase())}</span>
      </div>
      <div class="library-card-copy">
        <h3>${escapeHtml(exercise.name)}</h3>
        <p>${escapeHtml(exercise.equipment)}</p>
      </div>
      <button class="library-card-action" type="button" data-open-exercise="${exercise.id}">
        View movement <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m9 18 6-6-6-6" /></svg>
      </button>
    </article>`).join("");
}

function renderSession() {
  const workout = getSessionWorkout();
  const list = workoutExercises(workout);
  const sessionList = $("#session-exercise-list");
  const total = getSetTotal(workout);
  const done = getCompletedSetCount();
  const extraSession = state.activeSession?.kind === "extra";
  $("#session-title").textContent = workout?.title || "Quick workout";
  $("#session-footnote").textContent = extraSession
    ? "Bonus session · your active plan stays unchanged."
    : "Your progress saves on this device.";
  $("#finish-workout").innerHTML = extraSession
    ? `${workout.extraType === "cardio" ? "Log cardio session" : "Log extra workout"} <span aria-hidden="true">→</span>`
    : 'Finish workout <span aria-hidden="true">→</span>';
  $("#session-progress-label").textContent = workout.extraType === "cardio"
    ? "Time in motion"
    : `${done} of ${total} sets complete`;
  $("#session-progress-track").style.width = total ? `${Math.round((done / total) * 100)}%` : "0%";

  if (workout.extraType === "cardio") {
    sessionList.innerHTML = `
      <article class="cardio-session-card">
        <span class="cardio-session-symbol" aria-hidden="true">↗</span>
        <div><p class="eyebrow">EXTRA CARDIO</p><h3>${escapeHtml(workout.title)}</h3></div>
        <p>Your timer is running. Finish the session when you're done and we'll log the time separately from your plan.</p>
      </article>`;
    $("#finish-workout").disabled = false;
    return;
  }

  if (!list.length) {
    sessionList.innerHTML = `<div class="empty-state">This is a recovery day. Choose a training day from your plan to start a session.</div>`;
    $("#finish-workout").disabled = true;
    return;
  }

  $("#finish-workout").disabled = false;
  sessionList.innerHTML = list.map((exercise, exerciseIndex) => `
    <article class="session-exercise">
      <div class="session-exercise-heading">
        <strong>${String(exerciseIndex + 1).padStart(2, "0")} · ${escapeHtml(exercise.name)}</strong>
        <span>${escapeHtml(exercise.target)}</span>
      </div>
      <div class="set-row">
        ${Array.from({ length: exercise.sets }, (_, setIndex) => {
          const key = `${exercise.id}-${setIndex + 1}`;
          const checked = state.activeSession?.completedSets?.includes(key) || false;
          return `<button class="set-toggle" type="button" role="checkbox" aria-checked="${checked}" data-toggle-set="${key}">Set ${setIndex + 1}</button>`;
        }).join("")}
      </div>
    </article>`).join("");
}

function formatDuration(milliseconds) {
  const seconds = Math.max(0, Math.floor(milliseconds / 1000));
  const minutes = Math.floor(seconds / 60);
  const remainder = seconds % 60;
  return `${String(minutes).padStart(2, "0")}:${String(remainder).padStart(2, "0")}`;
}

function updateSessionTimer() {
  const startedAt = state.activeSession?.startedAt;
  $("#session-timer").textContent = startedAt ? formatDuration(Date.now() - startedAt) : "00:00";
}

function openWorkoutSession() {
  if (!state.activeSession) return;
  renderSession();
  updateSessionTimer();
  openDialog(sessionDialog);
  window.clearInterval(sessionTimer);
  sessionTimer = window.setInterval(updateSessionTimer, 1000);
}

function startWorkout(workoutId = state.selectedDayId) {
  if (state.activeSession) {
    openWorkoutSession();
    return;
  }
  if (!getActivePlan()) {
    navigate("plan");
    showToast("Choose an active plan to start a workout.");
    return;
  }
  let workout = workoutForId(workoutId);
  if (workout.rest) {
    const currentIndex = weekDays.findIndex((day) => day.id === workout.id);
    const nextDay = weekDays.slice(currentIndex + 1).find((day) => !workoutForId(day.id).rest)
      || weekDays.find((day) => !workoutForId(day.id).rest);
    if (!nextDay) {
      showToast("Add a training day to your active plan first.");
      navigate("plan");
      return;
    }
    workout = workoutForId(nextDay.id);
    state.selectedDayId = workout.id;
  }
  state.activeSession = {
    workoutId: workout.id,
    planId: workout.planId,
    trainingId: workout.trainingId,
    startedAt: Date.now(),
    completedSets: [],
    exerciseSnapshot: workoutExercises(workout).map((exercise) => ({ ...exercise })),
  };
  saveState();
  openWorkoutSession();
}

function addExtraMovement() {
  const selectedId = $("#extra-movement-select").value;
  if (!selectedId) {
    showToast("Choose a movement first.");
    return;
  }
  if (selectedId === "__custom__") {
    const name = extraDraft.customMovementName.trim();
    if (!name) {
      showToast("Name your extra movement.");
      $("#extra-custom-movement-name")?.focus();
      return;
    }
    extraDraft.movements.push({
      id: uid("extra-move"),
      name,
      group: "Extra movement",
      image: "arm_circles_0.webp",
      sets: 3,
      target: "8–12 reps",
    });
  } else {
    const exercise = findExercise(selectedId);
    if (!exercise) return;
    if (extraDraft.movements.some((movement) => movement.exerciseId === selectedId)) {
      showToast("That movement is already in this extra session.");
      return;
    }
    extraDraft.movements.push({
      ...exercise,
      id: exercise.id,
      exerciseId: exercise.id,
      sets: Math.max(1, Number(exercise.sets) || 3),
      target: exercise.target || "8–12 reps",
    });
  }
  extraDraft.selectedMovementId = "";
  extraDraft.customMovementName = "";
  renderExtraPicker();
}

function startExtraSession() {
  if (state.activeSession) {
    closeDialog(extraWorkoutDialog);
    openWorkoutSession();
    showToast("Finish your current session before starting an extra one.");
    return;
  }

  let activityName;
  let exerciseSnapshot = [];
  if (extraDraft.type === "cardio") {
    const activity = cardioActivities.find((item) => item.id === extraDraft.activityId);
    if (!activity) return;
    activityName = activity.id === "custom-cardio" ? extraDraft.customActivityName.trim() : activity.name;
    if (!activityName) {
      showToast("Name your cardio activity.");
      $("#extra-custom-cardio-name")?.focus();
      return;
    }
  } else {
    if (!extraDraft.movements.length) {
      showToast("Add at least one movement.");
      return;
    }
    activityName = extraDraft.movements.length === 1 ? extraDraft.movements[0].name : "Extra strength session";
    exerciseSnapshot = extraDraft.movements.map((movement) => ({
      ...movement,
      sets: Math.max(1, Math.min(20, Number(movement.sets) || 3)),
      target: String(movement.target || "").trim() || "8–12 reps",
    }));
  }

  state.activeSession = {
    kind: "extra",
    id: uid("extra-session"),
    activityType: extraDraft.type,
    activityName,
    startedAt: Date.now(),
    completedSets: [],
    exerciseSnapshot,
  };
  saveState();
  closeDialog(extraWorkoutDialog);
  openWorkoutSession();
}

function finishWorkout() {
  const workout = getSessionWorkout();
  if (!workout || workout.rest) return;
  if (state.activeSession?.kind === "extra") {
    const session = state.activeSession;
    const durationSeconds = Math.max(1, Math.round((Date.now() - Number(session.startedAt || Date.now())) / 1000));
    state.extraSessions.unshift({
      id: session.id || uid("extra-session"),
      activityType: session.activityType,
      activityName: session.activityName,
      completedAt: Date.now(),
      durationSeconds,
      completedSets: session.completedSets.length,
      exerciseNames: (session.exerciseSnapshot || []).map((exercise) => exercise.name),
    });
    state.extraSessions = state.extraSessions.slice(0, 100);
    state.activeSession = null;
    saveState();
    closeDialog(sessionDialog);
    window.clearInterval(sessionTimer);
    refreshDashboard();
    showToast("Extra workout logged. Your active plan is unchanged.");
    return;
  }
  if (!state.completedDays.includes(workout.id)) state.completedDays.push(workout.id);
  state.selectedDayId = workout.id;
  state.activeSession = null;
  saveState();
  closeDialog(sessionDialog);
  window.clearInterval(sessionTimer);
  refreshDashboard();
  showToast("Workout complete. You showed up for yourself.");
}

function openExercise(id) {
  const exercise = findExercise(id);
  if (!exercise) return;
  activeExerciseId = id;
  $("#exercise-dialog-image").src = `./assets/exercises/${exercise.image}`;
  $("#exercise-dialog-image").alt = `Exercise demonstration: ${exercise.name}`;
  $("#exercise-dialog-group").textContent = `${exercise.group.toUpperCase()} · ${exercise.equipment.split(" · ")[0].toUpperCase()}`;
  $("#exercise-dialog-title").textContent = exercise.name;
  $("#exercise-dialog-description").textContent = exercise.description;
  $("#exercise-dialog-cue").textContent = exercise.cue;
  openDialog(exerciseDialog);
}

function selectDay(id) {
  if (!weekDays.some((day) => day.id === id)) return;
  state.selectedDayId = id;
  saveState();
  renderHero();
  renderWeekStrip();
  renderExercisePreview();
}

function refreshDashboard() {
  renderHero();
  renderWeekStrip();
  renderExercisePreview();
  renderStats();
  renderExtraSessions();
  renderPlan();
  renderPlanManager();
  renderLibrary();
}

function navigate(route) {
  const validRoute = ["home", "plan", "library", "progress"].includes(route) ? route : "home";
  $$("[data-screen-panel]").forEach((screen) => {
    const active = screen.dataset.screenPanel === validRoute;
    screen.hidden = !active;
    screen.classList.toggle("is-active", active);
  });
  $$("[data-route]").forEach((button) => {
    const active = button.dataset.route === validRoute;
    button.classList.toggle("is-active", active);
    if (active) button.setAttribute("aria-current", "page");
    else button.removeAttribute("aria-current");
  });
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function handleSetToggle(button) {
  if (!state.activeSession) return;
  const key = button.dataset.toggleSet;
  const sets = new Set(state.activeSession.completedSets || []);
  if (sets.has(key)) sets.delete(key);
  else sets.add(key);
  state.activeSession.completedSets = [...sets];
  saveState();
  renderSession();
  updateSessionTimer();
}

document.addEventListener("click", (event) => {
  if (event.target.closest("[data-open-extra]")) {
    openExtraWorkoutPicker();
    return;
  }
  const extraKindButton = event.target.closest("[data-extra-kind]");
  if (extraKindButton) {
    extraDraft.type = extraKindButton.dataset.extraKind;
    renderExtraPicker();
    return;
  }
  if (event.target.closest("[data-add-extra-movement]")) {
    addExtraMovement();
    return;
  }
  const removeExtraMovement = event.target.closest("[data-remove-extra-movement]");
  if (removeExtraMovement) {
    extraDraft.movements = extraDraft.movements.filter((movement) => movement.id !== removeExtraMovement.dataset.removeExtraMovement);
    renderExtraPicker();
    return;
  }

  const managerTab = event.target.closest("[data-plan-view]");
  if (managerTab) {
    setManagerView(managerTab.dataset.planView);
    return;
  }

  if (event.target.closest("[data-create-plan]")) {
    openPlanEditor();
    return;
  }
  if (event.target.closest("[data-create-training]")) {
    openTrainingEditor();
    return;
  }
  const editPlanButton = event.target.closest("[data-edit-plan]");
  if (editPlanButton) {
    openPlanEditor(editPlanButton.dataset.editPlan);
    return;
  }
  const editTrainingButton = event.target.closest("[data-edit-training]");
  if (editTrainingButton) {
    openTrainingEditor(editTrainingButton.dataset.editTraining);
    return;
  }
  const activatePlanButton = event.target.closest("[data-activate-plan]");
  if (activatePlanButton) {
    activatePlan(activatePlanButton.dataset.activatePlan);
    return;
  }
  if (event.target.closest("[data-deactivate-plan]")) {
    deactivatePlan();
    return;
  }
  const deletePlanButton = event.target.closest("[data-delete-plan]");
  if (deletePlanButton) {
    deletePlan(deletePlanButton.dataset.deletePlan);
    return;
  }
  const deleteTrainingButton = event.target.closest("[data-delete-training]");
  if (deleteTrainingButton) {
    deleteTraining(deleteTrainingButton.dataset.deleteTraining);
    return;
  }
  if (event.target.closest("[data-close-manager]") || event.target.closest("#manager-cancel")) {
    closeManagerEditor();
    return;
  }

  const routeButton = event.target.closest("[data-route]");
  if (routeButton) {
    event.preventDefault();
    navigate(routeButton.dataset.route);
    return;
  }

  const startDayButton = event.target.closest("[data-start-day]");
  if (startDayButton) {
    selectDay(startDayButton.dataset.startDay);
    startWorkout(startDayButton.dataset.startDay);
    return;
  }

  const selectDayButton = event.target.closest("[data-select-day]");
  if (selectDayButton) {
    selectDay(selectDayButton.dataset.selectDay);
    return;
  }

  const openExerciseButton = event.target.closest("[data-open-exercise]");
  if (openExerciseButton) {
    openExercise(openExerciseButton.dataset.openExercise);
    return;
  }

  const setButton = event.target.closest("[data-toggle-set]");
  if (setButton) {
    handleSetToggle(setButton);
    return;
  }

  if (event.target.closest("[data-action='quick-start']")) {
    const workout = selectedWorkout();
    startWorkout(workout.id);
    return;
  }

  if (event.target.closest("[data-close-dialog]")) {
    closeDialog(event.target.closest("dialog"));
  }
});

managerForm.addEventListener("input", (event) => {
  if (!managerDraft) return;
  if ($("#manager-dialog-hint").classList.contains("is-error")) resetManagerValidation();
  const field = event.target;
  if (field.dataset.planField) {
    managerDraft.value[field.dataset.planField] = field.value;
  } else if (field.dataset.trainingField) {
    managerDraft.value[field.dataset.trainingField] = field.dataset.trainingField === "duration" ? Number(field.value) : field.value;
  } else if (field.dataset.trainingGroupName) {
    const group = findDraftGroup(field.dataset.trainingGroupName);
    if (group) group.name = field.value;
  } else if (field.dataset.customExerciseName) {
    const group = findDraftGroup(field.dataset.customExerciseName);
    const item = group?.exercises[Number(field.dataset.exerciseIndex)];
    if (item) {
      if (item.exerciseId && state.customExercises.some((exercise) => exercise.id === item.exerciseId)) item.customName = field.value;
      else item.name = field.value;
    }
  } else if (field.dataset.exerciseSets || field.dataset.exerciseTarget) {
    const groupId = field.dataset.exerciseSets || field.dataset.exerciseTarget;
    const group = findDraftGroup(groupId);
    const item = group?.exercises[Number(field.dataset.exerciseIndex)];
    if (item) {
      if (field.dataset.exerciseSets) item.sets = Number(field.value);
      else item.target = field.value;
    }
  }
});

managerForm.addEventListener("change", (event) => {
  if (!managerDraft) return;
  if ($("#manager-dialog-hint").classList.contains("is-error")) resetManagerValidation();
  const field = event.target;
  if (field.dataset.trainingGroupName) {
    const group = findDraftGroup(field.dataset.trainingGroupName);
    if (group) {
      group.name = field.value;
      renderManagerEditor();
    }
    return;
  }
  if (field.dataset.planDay) {
    managerDraft.value.schedule[field.dataset.planDay] = field.value || null;
    field.previousElementSibling?.querySelector("small")?.replaceChildren(document.createTextNode(field.value ? "Training assigned" : "Recovery / rest"));
    return;
  }
  if (field.hasAttribute("data-plan-active")) {
    managerDraft.setActiveOnSave = field.checked;
    return;
  }
  if (field.dataset.templateExercise) {
    const group = findDraftGroup(field.dataset.templateExercise);
    const item = group?.exercises[Number(field.dataset.exerciseIndex)];
    if (!item) return;
    if (field.value === "__custom__") {
      item.exerciseId = null;
      item.name = "";
      item.sets = 3;
      item.target = "8–12 reps";
    } else {
      const exercise = findExercise(field.value);
      if (!exercise) return;
      item.exerciseId = exercise.id;
      delete item.name;
      delete item.customName;
      item.sets = exercise.sets;
      item.target = exercise.target;
    }
    renderManagerEditor();
    return;
  }
  if (field.dataset.addLibraryExercise && field.value) {
    addLibraryMovement(field.dataset.addLibraryExercise, field.value);
  }
});

managerForm.addEventListener("click", (event) => {
  const collapseGroup = event.target.closest("[data-toggle-training-group]");
  if (collapseGroup && managerDraft?.type === "training") {
    const id = collapseGroup.dataset.toggleTrainingGroup;
    const collapsed = managerDraft.collapsedGroups;
    const index = collapsed.indexOf(id);
    if (index < 0) collapsed.push(id);
    else collapsed.splice(index, 1);
    renderManagerEditor();
    return;
  }
  const quickGroup = event.target.closest("[data-add-training-group]");
  if (quickGroup) {
    addTrainingGroup(quickGroup.dataset.addTrainingGroup);
    return;
  }
  if (event.target.closest("[data-add-custom-group]")) {
    const input = $("#custom-group-name", managerForm);
    const name = input?.value.trim() || "";
    if (!name) {
      input?.focus();
      return;
    }
    addTrainingGroup(name);
    return;
  }
  const addCustom = event.target.closest("[data-add-custom-exercise]");
  if (addCustom) {
    addCustomMovement(addCustom.dataset.addCustomExercise);
    return;
  }
  const removeGroup = event.target.closest("[data-remove-training-group]");
  if (removeGroup && managerDraft?.type === "training") {
    managerDraft.value.groups = managerDraft.value.groups.filter((group) => group.id !== removeGroup.dataset.removeTrainingGroup);
    renderManagerEditor();
    return;
  }
  const removeExercise = event.target.closest("[data-remove-training-exercise]");
  if (removeExercise && managerDraft?.type === "training") {
    const group = findDraftGroup(removeExercise.dataset.removeTrainingExercise);
    group?.exercises.splice(Number(removeExercise.dataset.exerciseIndex), 1);
    renderManagerEditor();
  }
});

managerForm.addEventListener("submit", submitManagerEditor);
$("#manager-save").addEventListener("click", submitManagerEditor);

extraPickerForm.addEventListener("change", (event) => {
  const field = event.target;
  if (field.id === "extra-cardio-select") {
    extraDraft.activityId = field.value;
    renderExtraPicker();
  } else if (field.id === "extra-movement-select") {
    extraDraft.selectedMovementId = field.value;
    renderExtraPicker();
  }
});

extraPickerForm.addEventListener("input", (event) => {
  const field = event.target;
  if (field.id === "extra-custom-cardio-name") {
    extraDraft.customActivityName = field.value;
    $("#extra-session-start").disabled = !field.value.trim();
  } else if (field.id === "extra-custom-movement-name") {
    extraDraft.customMovementName = field.value;
  } else if (field.dataset.extraMovementSets || field.dataset.extraMovementTarget) {
    const id = field.dataset.extraMovementSets || field.dataset.extraMovementTarget;
    const movement = extraDraft.movements.find((item) => item.id === id);
    if (movement) {
      if (field.dataset.extraMovementSets) movement.sets = Number(field.value);
      else movement.target = field.value;
    }
  }
});

$("#extra-session-start").addEventListener("click", startExtraSession);
$("#start-workout").addEventListener("click", () => startWorkout());
$("#finish-workout").addEventListener("click", finishWorkout);
$("#manager-dialog-close").addEventListener("click", closeManagerEditor);
$("#exercise-start").addEventListener("click", () => {
  closeDialog(exerciseDialog);
  if (activeExerciseId) {
    const workout = selectedWorkout();
    const additions = state.addedExercises[workout.id] || [];
    const alreadyInWorkout = workoutExercises(workout).some((exercise) => exercise.id === activeExerciseId);
    if (!workout.rest && !alreadyInWorkout && !additions.includes(activeExerciseId)) {
      state.addedExercises[workout.id] = [...additions, activeExerciseId];
      saveState();
      showToast("Movement added to today's workout.");
      renderHero();
      renderExercisePreview();
      renderPlan();
    } else {
      showToast("This movement is already in today's workout.");
    }
  }
});

["#theme-toggle", "#theme-toggle-mobile"].forEach((selector) => {
  const button = $(selector);
  button?.addEventListener("click", () => setTheme(document.documentElement.dataset.theme === "dark" ? "light" : "dark"));
});

$("#library-search").addEventListener("input", (event) => {
  searchQuery = event.target.value;
  renderLibrary();
});

$("#library-filters").addEventListener("click", (event) => {
  const button = event.target.closest("[data-filter]");
  if (!button) return;
  activeFilter = button.dataset.filter;
  $$(".filter-chip", $("#library-filters")).forEach((chip) => {
    const selected = chip === button;
    chip.classList.toggle("is-selected", selected);
    chip.setAttribute("aria-pressed", String(selected));
  });
  renderLibrary();
});

document.addEventListener("keydown", (event) => {
  if (event.key === "/" && !["INPUT", "TEXTAREA"].includes(document.activeElement?.tagName)) {
    event.preventDefault();
    navigate("library");
    $("#library-search").focus();
  }
  if (event.key === "Escape" && !sessionDialog.open && !exerciseDialog.open) {
    navigate("home");
  }
});

sessionDialog.addEventListener("close", () => window.clearInterval(sessionTimer));
sessionDialog.addEventListener("cancel", () => window.clearInterval(sessionTimer));
exerciseDialog.addEventListener("click", (event) => {
  if (event.target === exerciseDialog) closeDialog(exerciseDialog);
});
sessionDialog.addEventListener("click", (event) => {
  if (event.target === sessionDialog) closeDialog(sessionDialog);
});

$("#today-date").textContent = formatDate(today);
migrateActiveSession();
setTheme(state.theme || "light", false);
refreshDashboard();
if (state.activeSession) {
  renderSession();
  updateSessionTimer();
}
