package com.example.data.repository

import com.example.data.local.DailySummaryEntity
import com.example.data.local.DayPlanEntity
import com.example.data.local.ExerciseCompletionEntity
import com.example.data.local.ExerciseEntity
import com.example.data.local.WorkoutDao
import com.example.util.DateUtils
import com.example.util.DayOfWeekKey
import kotlinx.coroutines.flow.Flow

class WorkoutRepository(
    private val dao: WorkoutDao,
) {
    fun observeDayPlans(): Flow<List<DayPlanEntity>> = dao.observeDayPlans()

    fun observeAllExercises(): Flow<List<ExerciseEntity>> = dao.observeAllExercises()

    fun observeExercisesForDay(dayOfWeek: Int): Flow<List<ExerciseEntity>> =
        dao.observeExercisesForDay(dayOfWeek)

    fun observeExerciseById(exerciseId: Long): Flow<ExerciseEntity?> =
        dao.observeExerciseById(exerciseId)

    fun observeCompletionsForDate(dateKey: String): Flow<List<ExerciseCompletionEntity>> =
        dao.observeCompletionsForDate(dateKey)

    fun observeAllDailySummaries(): Flow<List<DailySummaryEntity>> =
        dao.observeAllDailySummaries()

    suspend fun ensureDayPlansInitialized() {
        val defaultPlans = DayOfWeekKey.entries.map { DayPlanEntity(dayOfWeek = it.isoDay, isRestDay = false) }
        dao.insertDayPlansIgnore(defaultPlans)
    }

    suspend fun setRestDay(
        dayOfWeek: Int,
        isRestDay: Boolean,
        todayDateKey: String = DateUtils.todayDateKey(),
    ) {
        dao.upsertDayPlan(DayPlanEntity(dayOfWeek = dayOfWeek, isRestDay = isRestDay))
        val todayDay = DateUtils.dayOfWeekForDateKey(todayDateKey).isoDay
        if (dayOfWeek == todayDay) {
            syncTodaySummary(todayDateKey)
        }
    }

    suspend fun saveExercise(
        id: Long = 0L,
        dayOfWeek: Int,
        name: String,
        instructions: String,
        sets: Int,
        reps: Int,
        durationSeconds: Int?,
        restSeconds: Int,
        todayDateKey: String = DateUtils.todayDateKey(),
    ): Long {
        val existing = if (id > 0L) dao.getExerciseById(id) else null
        val targetSortOrder = if (existing != null && existing.dayOfWeek == dayOfWeek) {
            existing.sortOrder
        } else {
            dao.getMaxSortOrderForDay(dayOfWeek) + 1
        }
        val entity = ExerciseEntity(
            id = id,
            dayOfWeek = dayOfWeek,
            name = name.trim(),
            instructions = instructions.trim(),
            sets = sets.coerceAtLeast(1),
            reps = reps.coerceAtLeast(0),
            durationSeconds = durationSeconds?.takeIf { it > 0 },
            restSeconds = restSeconds.coerceAtLeast(0),
            sortOrder = targetSortOrder,
            createdAtEpochMs = existing?.createdAtEpochMs ?: System.currentTimeMillis(),
        )
        val savedId = if (id == 0L) {
            dao.insertExercise(entity)
        } else {
            dao.updateExercise(entity)
            id
        }

        // If the user explicitly added an exercise to a day marked as rest day, keep plan consistent
        val dayPlan = dao.getDayPlan(dayOfWeek)
        if (dayPlan?.isRestDay == true) {
            dao.upsertDayPlan(DayPlanEntity(dayOfWeek = dayOfWeek, isRestDay = false))
        }

        val todayDay = DateUtils.dayOfWeekForDateKey(todayDateKey).isoDay
        if (dayOfWeek == todayDay || existing?.dayOfWeek == todayDay) {
            syncTodaySummary(todayDateKey)
        }
        return savedId
    }

    suspend fun deleteExercise(
        exercise: ExerciseEntity,
        todayDateKey: String = DateUtils.todayDateKey(),
    ) {
        dao.deleteExercise(exercise)
        // Only clear today's completion record if deleting from today's active workout;
        // NEVER delete past dates' completion records so history stays intact.
        dao.deleteCompletionForDateAndExercise(todayDateKey, exercise.id)
        val todayDay = DateUtils.dayOfWeekForDateKey(todayDateKey).isoDay
        if (exercise.dayOfWeek == todayDay) {
            syncTodaySummary(todayDateKey)
        }
    }

    suspend fun toggleExerciseCompletion(
        dateKey: String,
        exercise: ExerciseEntity,
        completed: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        dao.upsertCompletion(
            ExerciseCompletionEntity(
                dateKey = dateKey,
                exerciseId = exercise.id,
                dayOfWeek = exercise.dayOfWeek,
                exerciseNameSnapshot = exercise.name,
                setsSnapshot = exercise.sets,
                repsSnapshot = exercise.reps,
                durationSecondsSnapshot = exercise.durationSeconds,
                isCompleted = completed,
                completedAtEpochMs = nowMillis,
            ),
        )
        syncTodaySummary(dateKey, nowMillis)
    }

    /**
     * Recomputes the summary ONLY for [dateKey] (intended for today's dateKey).
     * Never modifies any historical dateKey < today.
     */
    suspend fun syncTodaySummary(
        dateKey: String,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val dayOfWeek = DateUtils.dayOfWeekForDateKey(dateKey).isoDay
        val dayPlan = dao.getDayPlan(dayOfWeek)
        val isRestDay = dayPlan?.isRestDay ?: false
        val exercises = dao.getExercisesForDay(dayOfWeek)
        val completions = dao.getCompletionsForDate(dateKey)
        val activeIds = exercises.map { it.id }.toSet()
        val completedCount = if (isRestDay) {
            0
        } else {
            completions.count { it.isCompleted && it.exerciseId in activeIds }
        }
        val plannedCount = if (isRestDay) 0 else exercises.size
        dao.upsertDailySummary(
            DailySummaryEntity(
                dateKey = dateKey,
                dayOfWeek = dayOfWeek,
                plannedCount = plannedCount,
                completedCount = completedCount,
                isRestDay = isRestDay,
                updatedAtEpochMs = nowMillis,
            ),
        )
    }
}
