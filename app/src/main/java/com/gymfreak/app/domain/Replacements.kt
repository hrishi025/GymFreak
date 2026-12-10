package com.gymfreak.app.domain

import com.gymfreak.app.data.db.ExerciseEntity

data class Replacement(val exercise: ExerciseEntity, val reason: String, val score: Int)

/** Ranks alternatives for an exercise (equipment busy, injury, preference). See docs/FEATURE_SPEC.md §9.2. */
object Replacements {
    fun rank(target: ExerciseEntity, all: List<ExerciseEntity>, limit: Int = 8): List<Replacement> {
        val linked = target.form?.variations.orEmpty().mapNotNull { v -> v.exerciseId?.let { it to v.level } }.toMap()
        val equipment = target.equipment.trim().lowercase()
        val secondary = target.secondaryMuscles.map { it.lowercase() }.toSet()
        return all.asSequence()
            .filter { it.id != target.id && !it.isArchived }
            .map { e ->
                var score = 0
                val reasons = mutableListOf<String>()
                when (linked[e.id]) {
                    "alternative" -> { score += 100; reasons += "Alternative" }
                    "easier" -> { score += 90; reasons += "Easier" }
                    "harder" -> { score += 80; reasons += "Harder" }
                }
                if (e.muscleGroup == target.muscleGroup) { score += 50; if (reasons.isEmpty()) reasons += "Same muscle" }
                if (equipment.isNotEmpty() && e.equipment.trim().lowercase() == equipment) { score += 20; reasons += "same equipment" }
                score += (e.secondaryMuscles.count { it.lowercase() in secondary } * 5).coerceAtMost(15)
                if (e.trackingType == target.trackingType) score += 10
                Replacement(e, reasons.joinToString(" · ").replaceFirstChar { it.uppercase() }, score)
            }
            .filter { it.score >= 50 }
            .sortedWith(compareByDescending<Replacement> { it.score }.thenBy { it.exercise.name })
            .take(limit)
            .toList()
    }
}
