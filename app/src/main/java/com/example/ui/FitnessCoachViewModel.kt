package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DailySummaryEntity
import com.example.data.local.DayPlanEntity
import com.example.data.local.ExerciseCompletionEntity
import com.example.data.local.ExerciseEntity
import com.example.data.repository.ReminderPreferencesRepository
import com.example.data.repository.ReminderScheduleMode
import com.example.data.repository.ReminderSettingsState
import com.example.data.repository.WorkoutRepository
import com.example.reminder.WorkoutReminderNotificationHelper
import com.example.reminder.WorkoutReminderScheduler
import com.example.util.DateUtils
import com.example.util.DayOfWeekKey
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayExerciseItem(
    val exercise: ExerciseEntity,
    val isCompleted: Boolean,
)

data class DayPlanUi(
    val day: DayOfWeekKey,
    val isRestDay: Boolean,
    val exercises: List<ExerciseEntity>,
    val isToday: Boolean,
)

data class WeeklyDayProgress(
    val day: DayOfWeekKey,
    val dateKey: String,
    val plannedCount: Int,
    val completedCount: Int,
    val isRestDay: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
) {
    val fraction: Float
        get() = if (plannedCount <= 0) 0f else (completedCount.toFloat() / plannedCount.toFloat()).coerceIn(0f, 1f)

    val percent: Int
        get() = (fraction * 100f).toInt()
}

data class PermissionStatusSnapshot(
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val systemNotificationsEnabled: Boolean = true,
    val timeZoneId: String = TimeZone.getDefault().id,
)

data class FitnessUiState(
    val isLoaded: Boolean = false,
    val todayDateKey: String = DateUtils.todayDateKey(),
    val todayDay: DayOfWeekKey = DateUtils.todayDayOfWeek(),
    val todayDisplayDate: String = DateUtils.formatLongDate(DateUtils.todayDateKey()),
    val isTodayRestDay: Boolean = false,
    val todayExercises: List<TodayExerciseItem> = emptyList(),
    val todayCompletedCount: Int = 0,
    val todayPendingCount: Int = 0,
    val weeklyDays: List<DayPlanUi> = emptyList(),
    val weeklyProgressBars: List<WeeklyDayProgress> = emptyList(),
    val weeklyCompletedTotal: Int = 0,
    val weeklyPlannedTotal: Int = 0,
    val weeklyCompletionPercent: Int = 0,
    val historyEntries: List<DailySummaryEntity> = emptyList(),
    val reminderSettings: ReminderSettingsState = ReminderSettingsState(),
    val permissionStatus: PermissionStatusSnapshot = PermissionStatusSnapshot(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FitnessCoachViewModel(
    application: Application,
    private val workoutRepository: WorkoutRepository,
    private val reminderPrefs: ReminderPreferencesRepository,
) : AndroidViewModel(application) {

    private val todayDateKeyFlow = MutableStateFlow(DateUtils.todayDateKey())
    private val permissionStatusFlow = MutableStateFlow(readPermissionSnapshot())

    private val todayCompletionsFlow = todayDateKeyFlow.flatMapLatest { dateKey ->
        workoutRepository.observeCompletionsForDate(dateKey)
    }

    private data class CoreWorkoutInputs(
        val todayDateKey: String,
        val dayPlans: List<DayPlanEntity>,
        val exercises: List<ExerciseEntity>,
        val todayCompletions: List<ExerciseCompletionEntity>,
        val dailySummaries: List<DailySummaryEntity>,
    )

    private val coreInputsFlow = combine(
        todayDateKeyFlow,
        workoutRepository.observeDayPlans(),
        workoutRepository.observeAllExercises(),
        todayCompletionsFlow,
        workoutRepository.observeAllDailySummaries(),
    ) { dateKey, dayPlans, exercises, completions, summaries ->
        CoreWorkoutInputs(
            todayDateKey = dateKey,
            dayPlans = dayPlans,
            exercises = exercises,
            todayCompletions = completions,
            dailySummaries = summaries,
        )
    }

    val uiState: StateFlow<FitnessUiState> = combine(
        coreInputsFlow,
        reminderPrefs.settingsFlow,
        permissionStatusFlow,
    ) { core, reminderSettings, permissions ->
        buildUiState(core, reminderSettings, permissions)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FitnessUiState(),
    )

    init {
        viewModelScope.launch {
            workoutRepository.ensureDayPlansInitialized()
            workoutRepository.syncTodaySummary(todayDateKeyFlow.value)
        }
    }

    fun observeExercise(exerciseId: Long) = workoutRepository.observeExerciseById(exerciseId)

    fun refreshDateAndPermissions() {
        val currentKey = DateUtils.todayDateKey()
        if (todayDateKeyFlow.value != currentKey) {
            todayDateKeyFlow.value = currentKey
            viewModelScope.launch {
                workoutRepository.syncTodaySummary(currentKey)
            }
        }
        permissionStatusFlow.value = readPermissionSnapshot()
        viewModelScope.launch {
            val settings = reminderPrefs.getSettingsSnapshot()
            if (settings.isEnabled) {
                val outcome = WorkoutReminderScheduler.scheduleDailyReminder(getApplication())
                reminderPrefs.saveScheduleStatus(
                    mode = outcome.mode,
                    nextTriggerAtMillis = outcome.triggerAtMillis,
                    timeZoneId = outcome.timeZoneId,
                )
            }
        }
    }

    fun toggleExerciseCompletedToday(exercise: ExerciseEntity, completed: Boolean) {
        viewModelScope.launch {
            workoutRepository.toggleExerciseCompletion(
                dateKey = todayDateKeyFlow.value,
                exercise = exercise,
                completed = completed,
            )
        }
    }

    fun setRestDay(dayOfWeek: Int, isRestDay: Boolean) {
        viewModelScope.launch {
            workoutRepository.setRestDay(
                dayOfWeek = dayOfWeek,
                isRestDay = isRestDay,
                todayDateKey = todayDateKeyFlow.value,
            )
        }
    }

    fun saveExercise(
        id: Long = 0L,
        dayOfWeek: Int,
        name: String,
        instructions: String,
        sets: Int,
        reps: Int,
        durationSeconds: Int?,
        restSeconds: Int,
    ) {
        viewModelScope.launch {
            workoutRepository.saveExercise(
                id = id,
                dayOfWeek = dayOfWeek,
                name = name,
                instructions = instructions,
                sets = sets,
                reps = reps,
                durationSeconds = durationSeconds,
                restSeconds = restSeconds,
                todayDateKey = todayDateKeyFlow.value,
            )
        }
    }

    fun deleteExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            workoutRepository.deleteExercise(
                exercise = exercise,
                todayDateKey = todayDateKeyFlow.value,
            )
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            reminderPrefs.setReminderEnabled(enabled)
            if (enabled) {
                val outcome = WorkoutReminderScheduler.scheduleDailyReminder(getApplication())
                reminderPrefs.saveScheduleStatus(
                    mode = outcome.mode,
                    nextTriggerAtMillis = outcome.triggerAtMillis,
                    timeZoneId = outcome.timeZoneId,
                )
            } else {
                WorkoutReminderScheduler.cancelDailyReminder(getApplication())
                reminderPrefs.saveScheduleStatus(
                    mode = ReminderScheduleMode.DISABLED,
                    nextTriggerAtMillis = 0L,
                    timeZoneId = TimeZone.getDefault().id,
                )
            }
            permissionStatusFlow.value = readPermissionSnapshot()
        }
    }

    fun rescheduleReminderNow() {
        viewModelScope.launch {
            val settings = reminderPrefs.getSettingsSnapshot()
            if (settings.isEnabled) {
                val outcome = WorkoutReminderScheduler.scheduleDailyReminder(getApplication())
                reminderPrefs.saveScheduleStatus(
                    mode = outcome.mode,
                    nextTriggerAtMillis = outcome.triggerAtMillis,
                    timeZoneId = outcome.timeZoneId,
                )
            }
            permissionStatusFlow.value = readPermissionSnapshot()
        }
    }

    fun sendTestNotification(): Boolean {
        permissionStatusFlow.value = readPermissionSnapshot()
        return WorkoutReminderNotificationHelper.showWorkoutReminderNotification(getApplication())
    }

    private fun readPermissionSnapshot(): PermissionStatusSnapshot {
        val ctx = getApplication<Application>()
        return PermissionStatusSnapshot(
            hasNotificationPermission = WorkoutReminderNotificationHelper.hasNotificationPermission(ctx),
            canScheduleExactAlarms = WorkoutReminderScheduler.canScheduleExactAlarms(ctx),
            systemNotificationsEnabled = WorkoutReminderNotificationHelper.areSystemNotificationsEnabled(ctx),
            timeZoneId = TimeZone.getDefault().id,
        )
    }

    private fun buildUiState(
        core: CoreWorkoutInputs,
        reminderSettings: ReminderSettingsState,
        permissions: PermissionStatusSnapshot,
    ): FitnessUiState {
        val todayKey = core.todayDateKey
        val todayDow = DateUtils.dayOfWeekForDateKey(todayKey)
        val restByDay = core.dayPlans.associate { it.dayOfWeek to it.isRestDay }
        val exercisesByDay = core.exercises.groupBy { it.dayOfWeek }
        val completedIdsToday = core.todayCompletions
            .filter { it.isCompleted }
            .map { it.exerciseId }
            .toSet()

        val isTodayRest = restByDay[todayDow.isoDay] ?: false
        val todayRawExercises = exercisesByDay[todayDow.isoDay].orEmpty()
        val todayItems = if (isTodayRest) {
            emptyList()
        } else {
            todayRawExercises.map { ex ->
                TodayExerciseItem(
                    exercise = ex,
                    isCompleted = ex.id in completedIdsToday,
                )
            }
        }
        val todayCompleted = todayItems.count { it.isCompleted }
        val todayPending = todayItems.size - todayCompleted

        val weeklyDays = DayOfWeekKey.entries.map { day ->
            DayPlanUi(
                day = day,
                isRestDay = restByDay[day.isoDay] ?: false,
                exercises = exercisesByDay[day.isoDay].orEmpty(),
                isToday = day == todayDow,
            )
        }

        val summariesByDate = core.dailySummaries.associateBy { it.dateKey }
        val weekBars = DateUtils.weekDateKeys(todayKey).map { (day, dateKey) ->
            when {
                dateKey == todayKey -> WeeklyDayProgress(
                    day = day,
                    dateKey = dateKey,
                    plannedCount = if (isTodayRest) 0 else todayItems.size,
                    completedCount = todayCompleted,
                    isRestDay = isTodayRest,
                    isToday = true,
                    isFuture = false,
                )
                dateKey < todayKey -> {
                    val saved = summariesByDate[dateKey]
                    WeeklyDayProgress(
                        day = day,
                        dateKey = dateKey,
                        plannedCount = saved?.plannedCount ?: 0,
                        completedCount = saved?.completedCount ?: 0,
                        isRestDay = saved?.isRestDay ?: false,
                        isToday = false,
                        isFuture = false,
                    )
                }
                else -> {
                    val isFutureRest = restByDay[day.isoDay] ?: false
                    val futureCount = if (isFutureRest) 0 else exercisesByDay[day.isoDay].orEmpty().size
                    WeeklyDayProgress(
                        day = day,
                        dateKey = dateKey,
                        plannedCount = futureCount,
                        completedCount = 0,
                        isRestDay = isFutureRest,
                        isToday = false,
                        isFuture = true,
                    )
                }
            }
        }

        val weeklyCompleted = weekBars.sumOf { it.completedCount }
        val weeklyPlanned = weekBars.sumOf { it.plannedCount }
        val weeklyPercent = if (weeklyPlanned > 0) {
            ((weeklyCompleted.toFloat() / weeklyPlanned.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else {
            0
        }

        return FitnessUiState(
            isLoaded = true,
            todayDateKey = todayKey,
            todayDay = todayDow,
            todayDisplayDate = DateUtils.formatLongDate(todayKey),
            isTodayRestDay = isTodayRest,
            todayExercises = todayItems,
            todayCompletedCount = todayCompleted,
            todayPendingCount = todayPending,
            weeklyDays = weeklyDays,
            weeklyProgressBars = weekBars,
            weeklyCompletedTotal = weeklyCompleted,
            weeklyPlannedTotal = weeklyPlanned,
            weeklyCompletionPercent = weeklyPercent,
            historyEntries = core.dailySummaries,
            reminderSettings = reminderSettings,
            permissionStatus = permissions,
        )
    }

    class Factory(
        private val application: Application,
        private val workoutRepository: WorkoutRepository,
        private val reminderPrefs: ReminderPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FitnessCoachViewModel(
                application = application,
                workoutRepository = workoutRepository,
                reminderPrefs = reminderPrefs,
            ) as T
        }
    }
}
