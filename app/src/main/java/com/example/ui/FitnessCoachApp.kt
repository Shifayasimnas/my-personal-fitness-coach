package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.local.ExerciseEntity
import com.example.ui.components.ExerciseEditorDialog
import com.example.ui.screens.ExerciseDetailScreen
import com.example.ui.screens.ProgressTrackerScreen
import com.example.ui.screens.ReminderSettingsScreen
import com.example.ui.screens.TodayDashboardScreen
import com.example.ui.screens.WeeklyPlannerScreen
import com.example.util.DayOfWeekKey

object AppRoutes {
    const val ROUTE_TODAY = "today"
    const val ROUTE_PLANNER = "planner"
    const val ROUTE_PROGRESS = "progress"
    const val ROUTE_REMINDERS = "reminders"
    const val ROUTE_EXERCISE_DETAIL = "exercise_detail/{exerciseId}"

    fun exerciseDetail(exerciseId: Long): String = "exercise_detail/$exerciseId"
}

private enum class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    TODAY(
        route = AppRoutes.ROUTE_TODAY,
        labelRes = R.string.nav_today,
        selectedIcon = Icons.Rounded.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        testTag = "nav_tab_today",
    ),
    PLANNER(
        route = AppRoutes.ROUTE_PLANNER,
        labelRes = R.string.nav_planner,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_planner",
    ),
    PROGRESS(
        route = AppRoutes.ROUTE_PROGRESS,
        labelRes = R.string.nav_progress,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_tab_progress",
    ),
    REMINDERS(
        route = AppRoutes.ROUTE_REMINDERS,
        labelRes = R.string.nav_reminders,
        selectedIcon = Icons.Rounded.Notifications,
        unselectedIcon = Icons.Outlined.Notifications,
        testTag = "nav_tab_reminders",
    ),
}

private data class EditorDialogRequest(
    val initialDay: DayOfWeekKey,
    val existingExercise: ExerciseEntity? = null,
)

@Composable
fun FitnessCoachApp(
    viewModel: FitnessCoachViewModel,
    openTodayNonce: Int = 0,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var editorRequest by remember { mutableStateOf<EditorDialogRequest?>(null) }

    LaunchedEffect(openTodayNonce) {
        if (openTodayNonce > 0) {
            navController.navigate(AppRoutes.ROUTE_TODAY) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    val showTopLevelNav = currentRoute in TopDestination.entries.map { it.route }
    val showFab = currentRoute == AppRoutes.ROUTE_TODAY || currentRoute == AppRoutes.ROUTE_PLANNER

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        TopDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (showFab) {
                    FloatingActionButton(
                        onClick = {
                            editorRequest = EditorDialogRequest(
                                initialDay = uiState.todayDay,
                                existingExercise = null,
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_exercise"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add exercise",
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        TopDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.ROUTE_TODAY,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(AppRoutes.ROUTE_TODAY) {
                        TodayDashboardScreen(
                            uiState = uiState,
                            onToggleCompleted = { ex, completed ->
                                viewModel.toggleExerciseCompletedToday(ex, completed)
                            },
                            onOpenExerciseDetail = { exerciseId ->
                                navController.navigate(AppRoutes.exerciseDetail(exerciseId))
                            },
                            onAddExerciseToday = {
                                editorRequest = EditorDialogRequest(
                                    initialDay = uiState.todayDay,
                                    existingExercise = null,
                                )
                            },
                            onOpenPlanner = { navigateTopLevel(AppRoutes.ROUTE_PLANNER) },
                            onToggleRestToday = { rest ->
                                viewModel.setRestDay(uiState.todayDay.isoDay, rest)
                            },
                            onOpenReminderSettings = { navigateTopLevel(AppRoutes.ROUTE_REMINDERS) },
                            onPermissionsUpdated = { viewModel.refreshDateAndPermissions() },
                        )
                    }

                    composable(AppRoutes.ROUTE_PLANNER) {
                        WeeklyPlannerScreen(
                            uiState = uiState,
                            onAddExerciseForDay = { day ->
                                editorRequest = EditorDialogRequest(
                                    initialDay = day,
                                    existingExercise = null,
                                )
                            },
                            onEditExercise = { exercise ->
                                editorRequest = EditorDialogRequest(
                                    initialDay = DayOfWeekKey.fromIsoDay(exercise.dayOfWeek),
                                    existingExercise = exercise,
                                )
                            },
                            onDeleteExercise = { exercise ->
                                viewModel.deleteExercise(exercise)
                            },
                            onToggleRestDay = { day, rest ->
                                viewModel.setRestDay(day.isoDay, rest)
                            },
                            onOpenExerciseDetail = { exerciseId ->
                                navController.navigate(AppRoutes.exerciseDetail(exerciseId))
                            },
                        )
                    }

                    composable(AppRoutes.ROUTE_PROGRESS) {
                        ProgressTrackerScreen(uiState = uiState)
                    }

                    composable(AppRoutes.ROUTE_REMINDERS) {
                        ReminderSettingsScreen(
                            uiState = uiState,
                            onToggleReminder = { enabled -> viewModel.setReminderEnabled(enabled) },
                            onRescheduleNow = { viewModel.rescheduleReminderNow() },
                            onSendTestNotification = { viewModel.sendTestNotification() },
                            onPermissionsUpdated = { viewModel.refreshDateAndPermissions() },
                        )
                    }

                    composable(
                        route = AppRoutes.ROUTE_EXERCISE_DETAIL,
                        arguments = listOf(
                            navArgument("exerciseId") { type = NavType.LongType },
                        ),
                    ) { entry ->
                        val exerciseId = entry.arguments?.getLong("exerciseId") ?: 0L
                        val exercise by viewModel.observeExercise(exerciseId)
                            .collectAsStateWithLifecycle(initialValue = null)
                        val todayMatch = uiState.todayExercises.firstOrNull { it.exercise.id == exerciseId }
                        val isTodayExercise = !uiState.isTodayRestDay &&
                            exercise?.dayOfWeek == uiState.todayDay.isoDay

                        ExerciseDetailScreen(
                            exercise = exercise,
                            isTodayExercise = isTodayExercise,
                            isCompletedToday = todayMatch?.isCompleted ?: false,
                            onBack = { navController.popBackStack() },
                            onToggleCompletedToday = { completed ->
                                exercise?.let { ex ->
                                    viewModel.toggleExerciseCompletedToday(ex, completed)
                                }
                            },
                            onEdit = { ex ->
                                editorRequest = EditorDialogRequest(
                                    initialDay = DayOfWeekKey.fromIsoDay(ex.dayOfWeek),
                                    existingExercise = ex,
                                )
                            },
                            onDelete = { ex ->
                                viewModel.deleteExercise(ex)
                            },
                        )
                    }
                }
            }
        }
    }

    editorRequest?.let { request ->
        ExerciseEditorDialog(
            initialDay = request.initialDay,
            existingExercise = request.existingExercise,
            onDismiss = { editorRequest = null },
            onSave = { id, dayOfWeek, name, instructions, sets, reps, durationSeconds, restSeconds ->
                viewModel.saveExercise(
                    id = id,
                    dayOfWeek = dayOfWeek,
                    name = name,
                    instructions = instructions,
                    sets = sets,
                    reps = reps,
                    durationSeconds = durationSeconds,
                    restSeconds = restSeconds,
                )
                editorRequest = null
            },
        )
    }
}
