package com.gymfreak.app.data.seed

import android.content.Context
import androidx.room.withTransaction
import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.FormGuide
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.PlanDayEntity
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.PlanExerciseEntity
import com.gymfreak.app.data.db.TrainingEntity
import com.gymfreak.app.data.db.SettingEntity
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.ProgramCalendar
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class LibraryFile(val version: Int, val exercises: List<LibraryExercise>)

@Serializable
private data class LibraryExercise(
    val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val trackingType: TrackingType,
    val equipment: String,
    val instructions: List<String>,
    val images: List<String>,
    val gifUrl: String? = null,
    val form: FormGuide? = null,
    val level: String? = null,
    val secondaryMuscles: List<String> = emptyList(),
)

/** Loads the bundled exercise library and the default program on first launch / app update. */
class Seeder(private val context: Context, private val db: AppDatabase) {

    suspend fun run() {
        val settings = db.settingsDao().getAll().associate { it.key to it.value }
        val library = loadLibrary()
        val installed = settings[KEY_LIBRARY_VERSION]?.toIntOrNull() ?: 0
        if (library.version > installed) {
            db.withTransaction {
                db.exerciseDao().insertIfMissing(library.exercises.map {
                    ExerciseEntity(
                        id = it.id, name = it.name, muscleGroup = it.muscleGroup, trackingType = it.trackingType,
                        equipment = it.equipment, instructions = it.instructions, builtInImages = it.images,
                        gifUrl = it.gifUrl, form = it.form, level = it.level, secondaryMuscles = it.secondaryMuscles,
                    )
                })
                library.exercises.forEach { db.exerciseDao().updateGuide(it.id, it.gifUrl, it.form, it.images) }
            }
            db.settingsDao().put(SettingEntity(KEY_LIBRARY_VERSION, library.version.toString()))
        }
        if (settings[KEY_LIBRARY_META] == null) {
            db.withTransaction { library.exercises.forEach { db.exerciseDao().updateMeta(it.id, it.level, it.secondaryMuscles) } }
            db.settingsDao().put(SettingEntity(KEY_LIBRARY_META, "1"))
        }
        if (db.planDao().countPlans() == 0) {
            createPlanFromTemplate(db, PlanTemplates.foundation, activate = true)
        }
    }

    private fun loadLibrary(): LibraryFile =
        context.assets.open("exercises/library.json").bufferedReader().use {
            json.decodeFromString(LibraryFile.serializer(), it.readText())
        }

    companion object {
        const val KEY_LIBRARY_VERSION = "library_version"
        /** Set once level / secondary muscles have been copied into existing installs (DB v3). */
        private const val KEY_LIBRARY_META = "library_meta_v3"
        private val json = Json { ignoreUnknownKeys = true }

        suspend fun createPlanFromTemplate(
            db: AppDatabase,
            template: PlanTemplate,
            activate: Boolean,
            name: String = template.name,
        ): Long = db.withTransaction {
            val dao = db.planDao()
            val known = db.exerciseDao().getAll().mapTo(HashSet()) { it.id }
            val planId = dao.insertPlan(
                PlanEntity(
                    name = name,
                    description = template.description,
                    totalWeeks = template.totalWeeks,
                    startEpochDay = ProgramCalendar.currentWeekStart(),
                )
            )
            (1..7).forEach { dow ->
                val day = template.days.firstOrNull { it.dayOfWeek == dow }
                val items = day?.items.orEmpty().filter { it.exerciseId in known }
                if (day == null || (day.isRestDay && items.isEmpty())) {
                    dao.insertDay(PlanDayEntity(planId = planId, dayOfWeek = dow, title = "Rest", notes = day?.notes.orEmpty(), isRestDay = true))
                    return@forEach
                }
                val trainingId = dao.insertTraining(TrainingEntity(name = day.title, notes = day.notes))
                dao.insertDay(PlanDayEntity(planId = planId, dayOfWeek = dow, title = day.title, notes = day.notes, trainingId = trainingId))
                dao.insertPlanExercises(items.mapIndexed { i, item ->
                    PlanExerciseEntity(
                        trainingId = trainingId, exerciseId = item.exerciseId, position = i, targets = item.targets,
                        targetWeightKg = item.targetWeightKg, restSeconds = item.restSeconds,
                        perSide = item.perSide, notes = item.notes,
                    )
                })
            }
            if (activate) dao.setActive(planId)
            planId
        }
    }
}
