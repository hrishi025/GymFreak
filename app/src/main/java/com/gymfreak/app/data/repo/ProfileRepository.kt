package com.gymfreak.app.data.repo

import androidx.room.withTransaction
import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.db.BodyWeightEntity
import com.gymfreak.app.data.db.SettingEntity
import com.gymfreak.app.domain.ProgramCalendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

enum class Sex(val label: String) { UNSPECIFIED("Prefer not to say"), FEMALE("Female"), MALE("Male"), OTHER("Other") }
enum class Goal(val label: String, val symbol: String) {
    BUILD_MUSCLE("Build muscle", "💪"), GET_STRONGER("Get stronger", "🏋️"), LOSE_FAT("Lose fat", "🔥"),
    ENDURANCE("Endurance", "🏃"), STAY_FIT("Stay fit", "❤️"),
}
enum class Experience(val label: String) { BEGINNER("Beginner"), INTERMEDIATE("Intermediate"), ADVANCED("Advanced") }

data class Profile(
    val name: String = "",
    val birthYear: Int? = null,
    val sex: Sex = Sex.UNSPECIFIED,
    val heightCm: Double? = null,
    val goal: Goal? = null,
    val experience: Experience? = null,
    val targetWeightKg: Double? = null,
    val weights: List<BodyWeightEntity> = emptyList(),
) {
    val age get() = birthYear?.let { LocalDate.now().year - it }
    val weightKg get() = weights.lastOrNull()?.weightKg
    val bmi get() = weightKg?.let { w -> heightCm?.takeIf { it > 0 }?.let { h -> w / ((h / 100) * (h / 100)) } }
    val firstName get() = name.trim().substringBefore(' ')
    val initials get() = name.trim().split(' ').filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }
    val isEmpty get() = name.isBlank() && birthYear == null && heightCm == null && weights.isEmpty()
}

/** On-device profile: scalar fields live in the settings table, body weight is a dated log. */
class ProfileRepository(private val db: AppDatabase) {
    private val settings = db.settingsDao()
    private val weights = db.profileDao()

    val profile: Flow<Profile> = combine(settings.observeAll(), weights.observeWeights()) { list, log ->
        val m = list.associate { it.key to it.value }
        Profile(
            name = m[NAME].orEmpty(),
            birthYear = m[BIRTH_YEAR]?.toIntOrNull(),
            sex = m[SEX]?.let { runCatching { Sex.valueOf(it) }.getOrNull() } ?: Sex.UNSPECIFIED,
            heightCm = m[HEIGHT]?.toDoubleOrNull(),
            goal = m[GOAL]?.let { runCatching { Goal.valueOf(it) }.getOrNull() },
            experience = m[EXPERIENCE]?.let { runCatching { Experience.valueOf(it) }.getOrNull() },
            targetWeightKg = m[TARGET_WEIGHT]?.toDoubleOrNull(),
            weights = log,
        )
    }

    suspend fun save(name: String, age: Int?, sex: Sex, heightCm: Double?, goal: Goal?, experience: Experience?, targetWeightKg: Double?) {
        db.withTransaction {
            put(NAME, name.trim().take(40))
            put(BIRTH_YEAR, age?.takeIf { it in 10..100 }?.let { (LocalDate.now().year - it).toString() })
            put(SEX, sex.name)
            put(HEIGHT, heightCm?.takeIf { it in 100.0..250.0 }?.toString())
            put(GOAL, goal?.name)
            put(EXPERIENCE, experience?.name)
            put(TARGET_WEIGHT, targetWeightKg?.takeIf { it in 25.0..350.0 }?.toString())
        }
    }

    /** Logs today's body weight (one reading per day; a second entry today replaces the first). */
    suspend fun logWeight(kg: Double, epochDay: Long = ProgramCalendar.todayEpochDay()) {
        if (kg !in 25.0..350.0) return
        weights.upsertWeight(BodyWeightEntity(epochDay, kg))
    }

    suspend fun deleteWeight(epochDay: Long) = weights.deleteWeight(epochDay)
    suspend fun latestWeightKg() = weights.latestWeight()?.weightKg

    private suspend fun put(key: String, value: String?) = settings.put(SettingEntity(key, value ?: ""))

    private companion object {
        const val NAME = "profile_name"
        const val BIRTH_YEAR = "profile_birth_year"
        const val SEX = "profile_sex"
        const val HEIGHT = "profile_height_cm"
        const val GOAL = "profile_goal"
        const val EXPERIENCE = "profile_experience"
        const val TARGET_WEIGHT = "profile_target_weight"
    }
}
