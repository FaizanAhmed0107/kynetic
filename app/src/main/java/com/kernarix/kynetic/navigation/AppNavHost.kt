package com.kernarix.kynetic.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kernarix.kynetic.core.designsystem.component.KyneticBottomBar
import com.kernarix.kynetic.core.designsystem.component.KyneticNavItem
import com.kernarix.kynetic.core.designsystem.component.KyneticTopBar
import com.kernarix.kynetic.feature.customexercise.CustomExerciseEditorRoute
import com.kernarix.kynetic.feature.exercisedetail.ExerciseDetailRoute
import com.kernarix.kynetic.feature.exercises.ExercisesRoute
import com.kernarix.kynetic.feature.history.HistoryRoute
import com.kernarix.kynetic.feature.history.HistorySessionDetailRoute
import com.kernarix.kynetic.feature.home.HomeRoute
import com.kernarix.kynetic.feature.muscles.MusclesRoute
import com.kernarix.kynetic.feature.performance.PerformanceRoute
import com.kernarix.kynetic.feature.settings.SettingsRoute
import com.kernarix.kynetic.feature.workout.WorkoutRoute

private val TopLevelItems = listOf(
    KyneticNavItem(
        id = "home",
        label = "Home",
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Filled.Home
    ),
    KyneticNavItem(
        id = "workout",
        label = "Workout",
        icon = Icons.Outlined.FitnessCenter,
        selectedIcon = Icons.Filled.FitnessCenter
    ),
    KyneticNavItem(
        id = "exercises",
        label = "Exercises",
        icon = Icons.AutoMirrored.Outlined.ListAlt,
        selectedIcon = Icons.AutoMirrored.Filled.ListAlt
    ),
    KyneticNavItem(
        id = "muscles",
        label = "Muscles",
        icon = Icons.Outlined.AccessibilityNew,
        selectedIcon = Icons.Filled.AccessibilityNew
    ),
    KyneticNavItem(
        id = "performance",
        label = "Progress",
        icon = Icons.AutoMirrored.Outlined.ShowChart,
        selectedIcon = Icons.AutoMirrored.Filled.ShowChart
    ),
    KyneticNavItem(
        id = "history",
        label = "History",
        icon = Icons.Outlined.History,
        selectedIcon = Icons.Filled.History
    )
)

@Composable
fun KyneticAppShell(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val selectedTabId = when {
        currentDestination?.hasRoute<KyneticRoute.Home>() == true -> "home"
        currentDestination?.hasRoute<KyneticRoute.Workout>() == true -> "workout"
        currentDestination?.hasRoute<KyneticRoute.Exercises>() == true -> "exercises"
        currentDestination?.hasRoute<KyneticRoute.Muscles>() == true -> "muscles"
        currentDestination?.hasRoute<KyneticRoute.Performance>() == true -> "performance"
        currentDestination?.hasRoute<KyneticRoute.History>() == true -> "history"
        else -> ""
    }

    val isSettings = currentDestination?.hasRoute<KyneticRoute.Settings>() == true
    val isExerciseDetail = currentDestination?.hasRoute<KyneticRoute.ExerciseDetail>() == true
    val isCustomEditor = currentDestination?.hasRoute<KyneticRoute.CustomExerciseEditor>() == true
    val isWorkoutEdit = currentDestination?.hasRoute<KyneticRoute.WorkoutSessionEdit>() == true
    val isHistoryDetail = currentDestination?.hasRoute<KyneticRoute.HistorySessionDetail>() == true
    val isTopLevel = !isSettings && !isExerciseDetail && !isCustomEditor && !isWorkoutEdit && !isHistoryDetail

    val title = when {
        isSettings -> "Settings"
        isExerciseDetail -> "Exercise Detail"
        isCustomEditor -> "Exercise Editor"
        isWorkoutEdit -> "Edit Workout"
        isHistoryDetail -> "Workout Summary"
        selectedTabId == "workout" -> "Workout"
        selectedTabId == "exercises" -> "Exercises"
        selectedTabId == "muscles" -> "Muscles"
        selectedTabId == "performance" -> "Performance"
        selectedTabId == "history" -> "History"
        else -> "Kynetic"
    }

    fun navigateTopLevel(route: KyneticRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            KyneticTopBar(
                title = title,
                subtitle = if (selectedTabId == "home") "OFFLINE GYM INSTRUMENT" else null,
                onBackClick = if (!isTopLevel) {
                    { navController.popBackStack() }
                } else {
                    null
                },
                onSettingsClick = if (!isSettings) {
                    { navController.navigate(KyneticRoute.Settings) { launchSingleTop = true } }
                } else {
                    null
                }
            )
        },
        bottomBar = {
            if (isTopLevel) {
                KyneticBottomBar(
                    items = TopLevelItems,
                    selectedId = selectedTabId.ifEmpty { "home" },
                    onSelect = { item ->
                        val target = when (item.id) {
                            "home" -> KyneticRoute.Home
                            "workout" -> KyneticRoute.Workout
                            "exercises" -> KyneticRoute.Exercises
                            "muscles" -> KyneticRoute.Muscles
                            "performance" -> KyneticRoute.Performance
                            "history" -> KyneticRoute.History
                            else -> KyneticRoute.Home
                        }
                        navigateTopLevel(target)
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = KyneticRoute.Home,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable<KyneticRoute.Home> {
                HomeRoute(
                    onStartWorkoutClick = { navigateTopLevel(KyneticRoute.Workout) },
                    onBrowseExercisesClick = { navigateTopLevel(KyneticRoute.Exercises) },
                    onOpenWorkoutClick = { sessionId ->
                        navController.navigate(KyneticRoute.WorkoutSessionEdit(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenBackupSettingsClick = {
                        navController.navigate(KyneticRoute.Settings) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<KyneticRoute.Workout> {
                WorkoutRoute(
                    onOpenExerciseDetail = { exerciseId ->
                        navController.navigate(KyneticRoute.ExerciseDetail(exerciseId)) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<KyneticRoute.WorkoutSessionEdit> {
                WorkoutRoute(
                    onOpenExerciseDetail = { exerciseId ->
                        navController.navigate(KyneticRoute.ExerciseDetail(exerciseId)) {
                            launchSingleTop = true
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable<KyneticRoute.Exercises> {
                ExercisesRoute(
                    onExerciseClick = { exerciseId ->
                        navController.navigate(KyneticRoute.ExerciseDetail(exerciseId)) {
                            launchSingleTop = true
                        }
                    },
                    onCreateExerciseClick = {
                        navController.navigate(KyneticRoute.CustomExerciseEditor()) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<KyneticRoute.ExerciseDetail> {
                ExerciseDetailRoute(
                    onEditExercise = { exerciseId, isOverrideMode ->
                        navController.navigate(
                            KyneticRoute.CustomExerciseEditor(
                                exerciseId = exerciseId,
                                isOverrideMode = isOverrideMode
                            )
                        ) {
                            launchSingleTop = true
                        }
                    },
                    onDuplicateExercise = { sourceExerciseId ->
                        navController.navigate(
                            KyneticRoute.CustomExerciseEditor(
                                duplicateFromId = sourceExerciseId
                            )
                        ) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<KyneticRoute.CustomExerciseEditor> {
                CustomExerciseEditorRoute(
                    onSaved = { savedId ->
                        navController.popBackStack()
                        if (savedId.isNotBlank()) {
                            navController.navigate(KyneticRoute.ExerciseDetail(savedId)) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onCancel = {
                        navController.popBackStack()
                    }
                )
            }
            composable<KyneticRoute.Muscles> {
                MusclesRoute(
                    onOpenExerciseDetail = { exerciseId ->
                        navController.navigate(KyneticRoute.ExerciseDetail(exerciseId)) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<KyneticRoute.Performance> {
                PerformanceRoute(
                    onStartWorkoutClick = { navigateTopLevel(KyneticRoute.Workout) },
                    onOpenExerciseDetail = { exerciseId ->
                        navController.navigate(KyneticRoute.ExerciseDetail(exerciseId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenMusclesClick = { navigateTopLevel(KyneticRoute.Muscles) }
                )
            }
            composable<KyneticRoute.History> {
                HistoryRoute(
                    onOpenSessionDetail = { sessionId ->
                        navController.navigate(KyneticRoute.HistorySessionDetail(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onEditSession = { sessionId ->
                        navController.navigate(KyneticRoute.WorkoutSessionEdit(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onDuplicatedToActive = {
                        navigateTopLevel(KyneticRoute.Workout)
                    }
                )
            }
            composable<KyneticRoute.HistorySessionDetail> {
                HistorySessionDetailRoute(
                    onEditSession = { sessionId ->
                        navController.navigate(KyneticRoute.WorkoutSessionEdit(sessionId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenExerciseDetail = { exerciseId ->
                        navController.navigate(KyneticRoute.ExerciseDetail(exerciseId)) {
                            launchSingleTop = true
                        }
                    },
                    onDuplicatedToActive = {
                        navigateTopLevel(KyneticRoute.Workout)
                    },
                    onDeleted = {
                        navController.popBackStack()
                    }
                )
            }
            composable<KyneticRoute.Settings> {
                SettingsRoute()
            }
        }
    }
}
