"""Builds the bundled exercise library (app/src/main/assets/exercises).

Source: free-exercise-db (https://github.com/yuhonas/free-exercise-db), released
under The Unlicense (public domain). Images are downscaled to WebP with ffmpeg
to keep the APK lightweight.

Animated guides: ExerciseDB V1 free tier by AscendAPI (https://oss.exercisedb.dev), non-commercial use,
attribution required. Only GIF URLs are stored; the app streams and caches them on-device.
Run `python tools/fetch_exercisedb_index.py` first to refresh the index.

Form & posture guides: tools/form_guides_a.py and tools/form_guides_b.py (hand-written).

Usage:  python tools/build_exercise_library.py
To add an exercise, append a row to CATALOG (+ MEDIA and a form guide) and re-run.
"""
import json
import pathlib
import shutil
import subprocess
import urllib.request

from form_guides_a import GUIDES_A
from form_guides_b import GUIDES_B

ROOT = pathlib.Path(__file__).resolve().parent.parent
CACHE = ROOT / "tools" / ".cache"
OUT = ROOT / "app" / "src" / "main" / "assets" / "exercises"
LIBRARY_VERSION = 2  # bump when adding exercises so existing installs receive them
RAW = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main"

# (app id, display name, muscle group, tracking, source id, instruction override)
# muscle: CHEST BACK SHOULDERS BICEPS TRICEPS LEGS CORE CARDIO MOBILITY
# tracking: WEIGHT_REPS | REPS | DURATION
CATALOG = [
    # Chest
    ("knee_push_up", "Knee Push-up", "CHEST", "REPS", "Pushups", [
        "Start on hands and knees, hands slightly wider than shoulder-width.",
        "Walk your hands forward so your body forms a straight line from knees to head.",
        "Brace your core and lower your chest towards the floor by bending the elbows.",
        "Push back up to full arm extension without letting the hips sag.",
    ]),
    ("push_up", "Push-up", "CHEST", "REPS", "Pushups", None),
    ("dumbbell_bench_press", "Dumbbell Bench Press", "CHEST", "WEIGHT_REPS", "Dumbbell_Bench_Press", None),
    ("incline_dumbbell_press", "Incline Dumbbell Press", "CHEST", "WEIGHT_REPS", "Incline_Dumbbell_Press", None),
    ("incline_dumbbell_flyes", "Incline Dumbbell Flyes", "CHEST", "WEIGHT_REPS", "Incline_Dumbbell_Flyes", None),
    ("dumbbell_flyes", "Dumbbell Flyes", "CHEST", "WEIGHT_REPS", "Dumbbell_Flyes", None),
    ("chest_press_machine", "Chest Press Machine", "CHEST", "WEIGHT_REPS", "Leverage_Chest_Press", None),
    ("barbell_bench_press", "Barbell Bench Press", "CHEST", "WEIGHT_REPS", "Barbell_Bench_Press_-_Medium_Grip", None),
    ("pec_deck", "Pec Deck (Butterfly)", "CHEST", "WEIGHT_REPS", "Butterfly", None),
    ("cable_crossover", "Cable Crossover", "CHEST", "WEIGHT_REPS", "Cable_Crossover", None),
    ("chest_dips", "Chest Dips", "CHEST", "REPS", "Dips_-_Chest_Version", None),
    # Triceps
    ("tricep_rope_pushdown", "Tricep Rope Pushdown", "TRICEPS", "WEIGHT_REPS", "Triceps_Pushdown_-_Rope_Attachment", None),
    ("tricep_bar_pushdown", "Tricep Bar Pushdown", "TRICEPS", "WEIGHT_REPS", "Triceps_Pushdown", None),
    ("overhead_triceps_extension", "Overhead Triceps Extension", "TRICEPS", "WEIGHT_REPS", "Standing_Dumbbell_Triceps_Extension", None),
    ("cable_overhead_triceps_extension", "Cable Overhead Triceps Extension", "TRICEPS", "WEIGHT_REPS", "Cable_Rope_Overhead_Triceps_Extension", None),
    ("bench_dips", "Bench Dips", "TRICEPS", "REPS", "Bench_Dips", None),
    ("skull_crusher", "EZ-Bar Skull Crusher", "TRICEPS", "WEIGHT_REPS", "EZ-Bar_Skullcrusher", None),
    # Back
    ("assisted_pull_up", "Assisted Pull-up", "BACK", "REPS", "Band_Assisted_Pull-Up", None),
    ("pull_up", "Pull-up", "BACK", "REPS", "Pullups", None),
    ("lat_pulldown", "Lat Pulldown", "BACK", "WEIGHT_REPS", "Wide-Grip_Lat_Pulldown", None),
    ("close_grip_lat_pulldown", "Close-Grip Lat Pulldown", "BACK", "WEIGHT_REPS", "Close-Grip_Front_Lat_Pulldown", None),
    ("seated_close_grip_row", "Seated Close-Grip Row", "BACK", "WEIGHT_REPS", "Seated_Cable_Rows", None),
    ("single_arm_dumbbell_row", "Single-Arm Dumbbell Row", "BACK", "WEIGHT_REPS", "One-Arm_Dumbbell_Row", None),
    ("bent_over_barbell_row", "Bent-Over Barbell Row", "BACK", "WEIGHT_REPS", "Bent_Over_Barbell_Row", None),
    ("deadlift", "Barbell Deadlift", "BACK", "WEIGHT_REPS", "Barbell_Deadlift", None),
    ("face_pull", "Face Pull", "BACK", "WEIGHT_REPS", "Face_Pull", None),
    ("back_extension", "Back Extension", "BACK", "REPS", "Hyperextensions_Back_Extensions", None),
    # Biceps
    ("dumbbell_bicep_curl", "Dumbbell Bicep Curl", "BICEPS", "WEIGHT_REPS", "Dumbbell_Bicep_Curl", None),
    ("hammer_curl", "Hammer Curl", "BICEPS", "WEIGHT_REPS", "Hammer_Curls", None),
    ("barbell_curl", "Barbell Curl", "BICEPS", "WEIGHT_REPS", "Barbell_Curl", None),
    ("preacher_curl", "Preacher Curl", "BICEPS", "WEIGHT_REPS", "Preacher_Curl", None),
    ("incline_dumbbell_curl", "Incline Dumbbell Curl", "BICEPS", "WEIGHT_REPS", "Incline_Dumbbell_Curl", None),
    ("machine_bicep_curl", "Machine Bicep Curl", "BICEPS", "WEIGHT_REPS", "Machine_Bicep_Curl", None),
    # Shoulders
    ("shoulder_press_machine", "Shoulder Press Machine", "SHOULDERS", "WEIGHT_REPS", "Machine_Shoulder_Military_Press", None),
    ("dumbbell_shoulder_press", "Dumbbell Shoulder Press", "SHOULDERS", "WEIGHT_REPS", "Dumbbell_Shoulder_Press", None),
    ("arnold_press", "Arnold Press", "SHOULDERS", "WEIGHT_REPS", "Arnold_Dumbbell_Press", None),
    ("dumbbell_lateral_raise", "Dumbbell Lateral Raise", "SHOULDERS", "WEIGHT_REPS", "Side_Lateral_Raise", None),
    ("dumbbell_front_raise", "Dumbbell Front Raise", "SHOULDERS", "WEIGHT_REPS", "Front_Dumbbell_Raise", None),
    ("reverse_flyes", "Reverse Flyes", "SHOULDERS", "WEIGHT_REPS", "Reverse_Flyes", None),
    ("shrugs", "Dumbbell Shrugs", "SHOULDERS", "WEIGHT_REPS", "Dumbbell_Shrug", None),
    ("arm_circles", "Arm Circles (Warm-up)", "SHOULDERS", "DURATION", "Arm_Circles", None),
    # Legs
    ("bodyweight_squat", "Bodyweight Squat", "LEGS", "REPS", "Bodyweight_Squat", None),
    ("dumbbell_squat", "Dumbbell Squat", "LEGS", "WEIGHT_REPS", "Dumbbell_Squat", None),
    ("barbell_squat", "Barbell Back Squat", "LEGS", "WEIGHT_REPS", "Barbell_Squat", None),
    ("leg_press", "Leg Press", "LEGS", "WEIGHT_REPS", "Leg_Press", None),
    ("leg_extension", "Leg Extension", "LEGS", "WEIGHT_REPS", "Leg_Extensions", None),
    ("leg_curl", "Leg Curl", "LEGS", "WEIGHT_REPS", "Lying_Leg_Curls", None),
    ("seated_leg_curl", "Seated Leg Curl", "LEGS", "WEIGHT_REPS", "Seated_Leg_Curl", None),
    ("dumbbell_lunges", "Dumbbell Lunges", "LEGS", "WEIGHT_REPS", "Dumbbell_Lunges", None),
    ("romanian_deadlift", "Romanian Deadlift", "LEGS", "WEIGHT_REPS", "Romanian_Deadlift", None),
    ("hip_thrust", "Barbell Hip Thrust", "LEGS", "WEIGHT_REPS", "Barbell_Hip_Thrust", None),
    ("standing_calf_raise", "Standing Calf Raise", "LEGS", "WEIGHT_REPS", "Standing_Calf_Raises", None),
    ("seated_calf_raise", "Seated Calf Raise", "LEGS", "WEIGHT_REPS", "Seated_Calf_Raise", None),
    # Core
    ("plank", "Plank", "CORE", "DURATION", "Plank", None),
    ("crunches", "Crunches", "CORE", "REPS", "Crunches", None),
    ("dead_bug", "Dead Bug", "CORE", "REPS", "Dead_Bug", None),
    ("russian_twist", "Russian Twist", "CORE", "REPS", "Russian_Twist", None),
    ("mountain_climbers", "Mountain Climbers", "CORE", "REPS", "Mountain_Climbers", None),
    ("bicycle_crunch", "Bicycle Crunch", "CORE", "REPS", "Air_Bike", None),
    ("hanging_leg_raise", "Hanging Leg Raise", "CORE", "REPS", "Hanging_Leg_Raise", None),
    ("superman", "Superman", "CORE", "REPS", "Superman", None),
    # Cardio
    ("treadmill_walk", "Treadmill Walk", "CARDIO", "DURATION", "Walking_Treadmill", None),
    ("treadmill_jog", "Treadmill Jog", "CARDIO", "DURATION", "Jogging_Treadmill", None),
    ("elliptical", "Elliptical Trainer", "CARDIO", "DURATION", "Elliptical_Trainer", None),
    ("stationary_bike", "Stationary Bike", "CARDIO", "DURATION", "Bicycling_Stationary", None),
    ("rowing_machine", "Rowing Machine", "CARDIO", "DURATION", "Rowing_Stationary", None),
    ("stair_climber", "Stair Climber", "CARDIO", "DURATION", "Stairmaster", None),
    ("jump_rope", "Jump Rope", "CARDIO", "DURATION", "Rope_Jumping", None),
    # Mobility
    ("cat_cow", "Cat Stretch", "MOBILITY", "DURATION", "Cat_Stretch", None),
    ("childs_pose", "Child's Pose", "MOBILITY", "DURATION", "Childs_Pose", None),
    ("hip_flexor_stretch", "Kneeling Hip Flexor Stretch", "MOBILITY", "DURATION", "Kneeling_Hip_Flexor", None),
    ("hamstring_stretch", "Hamstring Stretch", "MOBILITY", "DURATION", "Hamstring_Stretch", None),
    ("quad_stretch", "Quad Stretch", "MOBILITY", "DURATION", "All_Fours_Quad_Stretch", None),
    ("chest_shoulder_stretch", "Chest & Shoulder Stretch", "MOBILITY", "DURATION", "Chest_And_Front_Of_Shoulder_Stretch", None),
]


# app id -> ExerciseDB V1 exercise name (None = no matching animation, photos are used).
MEDIA = {
    "knee_push_up": "Kneeling Push-Up", "push_up": "push-up", "dumbbell_bench_press": "dumbbell bench press",
    "incline_dumbbell_press": "dumbbell incline bench press", "incline_dumbbell_flyes": "dumbbell incline fly",
    "dumbbell_flyes": "dumbbell fly", "chest_press_machine": "Machine Chest Press", "barbell_bench_press": "barbell bench press",
    "pec_deck": "Machine Seated Fly", "cable_crossover": "Cable Crossover", "chest_dips": "chest dip",
    "tricep_rope_pushdown": "cable pushdown (with rope attachment)", "tricep_bar_pushdown": "cable pushdown",
    "overhead_triceps_extension": "dumbbell standing triceps extension",
    "cable_overhead_triceps_extension": "cable overhead triceps extension (rope attachment)",
    "bench_dips": "bench dip (knees bent)", "skull_crusher": "barbell lying triceps extension skull crusher",
    "assisted_pull_up": "assisted pull-up", "pull_up": "pull-up", "lat_pulldown": "cable bar lateral pulldown",
    "close_grip_lat_pulldown": "cable lateral pulldown with v-bar", "seated_close_grip_row": "cable seated row",
    "single_arm_dumbbell_row": "Dumbbell Single-Arm Bent-Over Row", "bent_over_barbell_row": "barbell bent over row",
    "deadlift": "barbell deadlift", "face_pull": "cable rear delt row (with rope)", "back_extension": "hyperextension",
    "dumbbell_bicep_curl": "dumbbell biceps curl", "hammer_curl": "dumbbell hammer curl", "barbell_curl": "barbell curl",
    "preacher_curl": "barbell preacher curl", "incline_dumbbell_curl": "dumbbell incline curl",
    "machine_bicep_curl": "Machine Biceps Curl", "shoulder_press_machine": "Machine Shoulder Press",
    "dumbbell_shoulder_press": "dumbbell seated shoulder press", "arnold_press": "dumbbell arnold press",
    "dumbbell_lateral_raise": "dumbbell lateral raise", "dumbbell_front_raise": "dumbbell front raise",
    "reverse_flyes": "dumbbell reverse fly", "shrugs": "dumbbell shrug", "arm_circles": None,
    "bodyweight_squat": "quads (bodyweight squat)", "dumbbell_squat": "dumbbell squat", "barbell_squat": "barbell full squat",
    "leg_press": "sled 45° leg press", "leg_extension": "Machine Leg Extension", "leg_curl": "Machine Lying Leg Curl",
    "seated_leg_curl": "Machine Seated Leg Curl", "dumbbell_lunges": "dumbbell lunge", "romanian_deadlift": "barbell romanian deadlift",
    "hip_thrust": "barbell glute bridge", "standing_calf_raise": "Machine Standing Calf Raise", "seated_calf_raise": "Machine Seated Calf Raise",
    "plank": "weighted front plank", "crunches": "crunch floor", "dead_bug": "dead bug", "russian_twist": "russian twist",
    "mountain_climbers": "mountain climber", "bicycle_crunch": "Bicycle Crunch", "hanging_leg_raise": "hanging leg raise",
    "superman": None, "treadmill_walk": "walking on incline treadmill", "treadmill_jog": "run", "elliptical": "walk elliptical cross trainer",
    "stationary_bike": "stationary bike walk", "rowing_machine": None, "stair_climber": "walking on stepmill", "jump_rope": "jump rope",
    "cat_cow": None, "childs_pose": None, "hip_flexor_stretch": "intermediate hip flexor and quad stretch",
    "hamstring_stretch": "hamstring stretch", "quad_stretch": "all fours squad stretch", "chest_shoulder_stretch": "chest and front of shoulder stretch",
}


def load_gif_index() -> dict:
    path = CACHE / "exercisedb.json"
    if not path.exists():
        raise SystemExit("Run tools/fetch_exercisedb_index.py first")
    index = {}
    for e in json.loads(path.read_text("utf-8")):
        name = e["name"].replace("�", "°")
        index.setdefault(name, e["gifUrl"])
        index.setdefault(name.lower(), e["gifUrl"])
    return index


def form_for(app_id: str) -> dict:
    checkpoints, mistakes, breathing, variations = {**GUIDES_A, **GUIDES_B}[app_id]
    return {
        "checkpoints": [{"area": a, "cue": c} for a, c in checkpoints],
        "mistakes": mistakes,
        "breathing": breathing,
        "variations": [{"level": l, "name": n, "note": note, "exerciseId": ref} for l, n, note, ref in variations],
    }


def fetch(url: str, dest: pathlib.Path) -> pathlib.Path:
    if not dest.exists():
        dest.parent.mkdir(parents=True, exist_ok=True)
        with urllib.request.urlopen(url) as r, open(dest, "wb") as f:
            shutil.copyfileobj(r, f)
    return dest


def main() -> None:
    db = {e["id"]: e for e in json.loads(fetch(f"{RAW}/dist/exercises.json", CACHE / "exercises.json").read_text("utf-8"))}
    if OUT.exists():
        shutil.rmtree(OUT)
    (OUT / "img").mkdir(parents=True)
    gifs = load_gif_index()
    ids = {row[0] for row in CATALOG}
    guides = {**GUIDES_A, **GUIDES_B}
    missing = sorted(ids - guides.keys()) + sorted(ids - MEDIA.keys())
    if missing:
        raise SystemExit(f"Missing form guide / media entry for: {missing}")
    for app_id, g in guides.items():
        for _, _, _, ref in g[3]:
            if ref is not None and ref not in ids:
                raise SystemExit(f"{app_id}: variation points to unknown exercise {ref}")
    library = []
    for app_id, name, muscle, tracking, src_id, override in CATALOG:
        gif_name = MEDIA[app_id]
        gif = None
        if gif_name is not None:
            gif = gifs.get(gif_name) or gifs.get(gif_name.lower())
            if gif is None:
                raise SystemExit(f"{app_id}: ExerciseDB has no exercise named {gif_name!r}")
        src = db[src_id]
        images = []
        for i, rel in enumerate(src["images"][:2]):
            jpg = fetch(f"{RAW}/exercises/{rel}", CACHE / "img" / rel)
            out = f"img/{app_id}_{i}.webp"
            subprocess.run(
                ["ffmpeg", "-loglevel", "error", "-y", "-i", str(jpg), "-vf", "scale='min(560,iw)':-2",
                 "-c:v", "libwebp", "-quality", "72", str(OUT / out)],
                check=True,
            )
            images.append(f"exercises/{out}")
        library.append({
            "id": app_id,
            "name": name,
            "muscleGroup": muscle,
            "trackingType": tracking,
            "equipment": src.get("equipment") or "none",
            "level": src.get("level") or "beginner",
            "secondaryMuscles": src.get("secondaryMuscles", []),
            "instructions": override or src["instructions"],
            "images": images,
            "gifUrl": gif,
            "form": form_for(app_id),
        })
    (OUT / "library.json").write_text(json.dumps({"version": LIBRARY_VERSION, "exercises": library}, ensure_ascii=False, indent=1), "utf-8")
    print(f"Wrote {len(library)} exercises to {OUT}")


if __name__ == "__main__":
    main()
