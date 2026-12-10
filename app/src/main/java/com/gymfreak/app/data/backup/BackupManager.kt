package com.gymfreak.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.gymfreak.app.data.ImageStore
import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.db.BodyWeightEntity
import com.gymfreak.app.data.db.CheckInEntity
import com.gymfreak.app.data.db.DailyHealthEntity
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.ExternalWorkoutEntity
import com.gymfreak.app.data.db.PlanDayEntity
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.PlanExerciseEntity
import com.gymfreak.app.data.db.PointsEntryEntity
import com.gymfreak.app.data.db.ScheduleOverrideEntity
import com.gymfreak.app.data.db.SessionEntity
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.SettingEntity
import com.gymfreak.app.data.db.TrainingEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupData(
    val formatVersion: Int = FORMAT_VERSION,
    val createdAt: Long = System.currentTimeMillis(),
    val exercises: List<ExerciseEntity>,
    val plans: List<PlanEntity>,
    val days: List<PlanDayEntity>,
    val planExercises: List<PlanExerciseEntity>,
    val sessions: List<SessionEntity>,
    val sets: List<SetLogEntity>,
    val settings: List<SettingEntity>,
    /** Added in format 2; defaults keep version-1 backups importable. */
    val dailyHealth: List<DailyHealthEntity> = emptyList(),
    val externalWorkouts: List<ExternalWorkoutEntity> = emptyList(),
    /** Added in format 3 (check-ins, points, schedule swaps). */
    val checkIns: List<CheckInEntity> = emptyList(),
    val points: List<PointsEntryEntity> = emptyList(),
    val overrides: List<ScheduleOverrideEntity> = emptyList(),
    /** Added in format 4. */
    val bodyWeights: List<BodyWeightEntity> = emptyList(),
    /** Added in format 5: reusable workouts assigned to plan weekdays. */
    val trainings: List<TrainingEntity> = emptyList(),
) {
    companion object { const val FORMAT_VERSION = 5 }
}

/**
 * Exports everything (database + user photos) into a single .zip the user saves
 * wherever they like (Drive, Downloads…). Nothing is uploaded by the app itself.
 */
class BackupManager(private val context: Context, private val db: AppDatabase, private val images: ImageStore) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun export(target: Uri) = withContext(Dispatchers.IO) {
        val data = BackupData(
            exercises = db.exerciseDao().getAll(),
            plans = db.planDao().allPlans(),
            days = db.planDao().allDays(),
            planExercises = db.planDao().allPlanExercises(),
            sessions = db.sessionDao().allSessions(),
            sets = db.sessionDao().allSets(),
            settings = db.settingsDao().getAll(),
            dailyHealth = db.healthDao().allDaily(),
            externalWorkouts = db.healthDao().allWorkouts(),
            checkIns = db.gamificationDao().allCheckIns(),
            points = db.gamificationDao().allPoints(),
            overrides = db.gamificationDao().allOverrides(),
            bodyWeights = db.profileDao().allWeights(),
            trainings = db.planDao().allTrainings(),
        )
        context.contentResolver.openOutputStream(target)!!.use { out ->
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(DATA_FILE))
                zip.write(json.encodeToString(BackupData.serializer(), data).toByteArray())
                zip.closeEntry()
                data.exercises.mapNotNull { it.userImage }.map(images::file).filter(File::exists).forEach { f ->
                    zip.putNextEntry(ZipEntry("$IMAGES_DIR${f.name}"))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    /** Replaces all local data with the backup contents. */
    suspend fun import(source: Uri) = withContext(Dispatchers.IO) {
        var data: BackupData? = null
        context.contentResolver.openInputStream(source)!!.use { input ->
            ZipInputStream(input.buffered()).use { zip ->
                generateSequence { zip.nextEntry }.forEach { entry ->
                    when {
                        entry.name == DATA_FILE -> data = decodeCompatibleBackup(zip.readBytes().decodeToString())
                        entry.name.startsWith(IMAGES_DIR) && !entry.isDirectory -> {
                            val name = File(entry.name).name
                            images.file(name).outputStream().use { zip.copyTo(it) }
                        }
                    }
                }
            }
        }
        val backup = requireNotNull(data) { "Not a GymFreak backup file" }
        require(backup.formatVersion <= BackupData.FORMAT_VERSION) { "Backup was made by a newer app version" }
        db.withTransaction {
            val sql = db.openHelper.writableDatabase
            listOf("set_logs", "sessions", "plan_exercises", "plan_days", "trainings", "plans", "exercises", "settings", "daily_health", "external_workouts", "check_ins", "points_ledger", "schedule_overrides", "body_weights")
                .forEach { sql.execSQL("DELETE FROM $it") }
            db.exerciseDao().upsertAll(backup.exercises)
            db.planDao().insertPlans(backup.plans)
            db.planDao().insertTrainings(backup.trainings)
            db.planDao().insertDays(backup.days)
            db.planDao().insertPlanExercises(backup.planExercises)
            db.sessionDao().insertSessions(backup.sessions)
            db.sessionDao().insertSets(backup.sets)
            db.settingsDao().putAll(backup.settings)
            db.healthDao().upsertDaily(backup.dailyHealth)
            db.healthDao().upsertWorkouts(backup.externalWorkouts)
            db.gamificationDao().insertCheckIns(backup.checkIns)
            db.gamificationDao().insertPoints(backup.points)
            db.gamificationDao().insertOverrides(backup.overrides)
            db.profileDao().upsertWeights(backup.bodyWeights)
        }
        val keep = backup.exercises.mapNotNull { it.userImage }.toSet()
        images.dir.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }

    /**
     * v4 stored exercises under weekdays. Promote each non-rest weekday to a reusable training and retain IDs so
     * schedule overrides and historical session references remain valid.
     */
    private fun decodeCompatibleBackup(raw: String): BackupData {
        val root = json.parseToJsonElement(raw).jsonObject
        val version = root["formatVersion"]?.jsonPrimitive?.intOrNull ?: 1
        if (version >= 5) return json.decodeFromString(BackupData.serializer(), raw)

        val legacyDays = root["days"]?.jsonArray ?: JsonArray(emptyList())
        val legacyExercises = root["planExercises"]?.jsonArray ?: JsonArray(emptyList())
        val populatedDayIds = legacyExercises.mapNotNull { it.jsonObject["dayId"]?.jsonPrimitive?.longOrNull }.toSet()
        val trainings = mutableListOf<kotlinx.serialization.json.JsonElement>()
        val days = buildJsonArray {
            legacyDays.forEach { rawDay ->
                val day = rawDay.jsonObject
                val id = day["id"]?.jsonPrimitive?.longOrNull ?: return@forEach
                val hasTraining = day["isRestDay"]?.jsonPrimitive?.content != "true" || id in populatedDayIds
                val trainingId = if (hasTraining) JsonPrimitive(id) else JsonNull
                if (hasTraining) {
                    trainings += buildJsonObject {
                        put("id", JsonPrimitive(id))
                        put("name", day["title"] ?: JsonPrimitive("Training"))
                        put("notes", day["notes"] ?: JsonPrimitive(""))
                        put("createdAt", JsonPrimitive(0L))
                    }
                }
                add(JsonObject(day + mapOf(
                    "trainingId" to trainingId,
                    "isRestDay" to JsonPrimitive(!hasTraining),
                    "title" to if (hasTraining) day["title"] ?: JsonPrimitive("Training") else JsonPrimitive("Rest"),
                )))
            }
        }
        val exercises = buildJsonArray {
            legacyExercises.forEach { rawExercise ->
                val exercise = rawExercise.jsonObject
                val id = exercise["dayId"] ?: return@forEach
                add(JsonObject(exercise.filterKeys { it != "dayId" } + mapOf("trainingId" to id)))
            }
        }
        val upgraded = JsonObject(root + mapOf(
            "formatVersion" to JsonPrimitive(5),
            "days" to days,
            "trainings" to JsonArray(trainings),
            "planExercises" to exercises,
        ))
        return json.decodeFromString(BackupData.serializer(), upgraded.toString())
    }

    private companion object {
        const val DATA_FILE = "data.json"
        const val IMAGES_DIR = "images/"
    }
}
