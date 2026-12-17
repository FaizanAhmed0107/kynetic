package com.kernarix.kynetic.navigation

import kotlinx.serialization.Serializable

sealed interface KyneticRoute {
    @Serializable
    data object Home : KyneticRoute

    @Serializable
    data object Workout : KyneticRoute

    @Serializable
    data class WorkoutSessionEdit(val sessionId: String) : KyneticRoute

    @Serializable
    data object Exercises : KyneticRoute

    @Serializable
    data class ExerciseDetail(val exerciseId: String) : KyneticRoute

    @Serializable
    data class CustomExerciseEditor(
        val exerciseId: String? = null,
        val duplicateFromId: String? = null,
        val isOverrideMode: Boolean = false
    ) : KyneticRoute

    @Serializable
    data object Muscles : KyneticRoute

    @Serializable
    data object Performance : KyneticRoute

    @Serializable
    data object History : KyneticRoute

    @Serializable
    data class HistorySessionDetail(val sessionId: String) : KyneticRoute

    @Serializable
    data object Settings : KyneticRoute
}
