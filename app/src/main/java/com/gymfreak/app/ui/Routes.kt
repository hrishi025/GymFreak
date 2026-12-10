package com.gymfreak.app.ui

import kotlinx.serialization.Serializable

@Serializable data object TodayRoute
@Serializable data object PlanRoute
@Serializable data object TrainingsRoute
@Serializable data object ProgressRoute
@Serializable data object SettingsRoute
@Serializable data object ProfileRoute
@Serializable data object AchievementsRoute
@Serializable data object HealthRoute
@Serializable data object PremiumRoute

/** Exercise library. When a pick target is set (> 0) it acts as a multi-select picker. */
@Serializable data class LibraryRoute(val pickForTraining: Long = -1, val pickForSession: Long = -1)

@Serializable data class TrainingEditorRoute(val trainingId: Long)
@Serializable data class ProgramDetailRoute(val templateId: String)
@Serializable data class PlanEditorRoute(val planId: Long)
@Serializable data class ExerciseDetailRoute(val exerciseId: String)
@Serializable data class ExerciseEditRoute(val exerciseId: String = "")
@Serializable data class SessionRoute(val sessionId: Long)
@Serializable data class SummaryRoute(val sessionId: Long)
@Serializable data class ExerciseProgressRoute(val exerciseId: String, val name: String)
