package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "day_plans")
data class DayPlanEntity(
    @PrimaryKey val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val isRestDay: Boolean = false,
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val name: String,
    val instructions: String,
    val sets: Int,
    val reps: Int,
    val durationSeconds: Int? = null,
    val restSeconds: Int,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

/**
 * Completion log keyed by (dateKey, exerciseId).
 * Intentionally has NO foreign key cascade delete so past completion logs
 * remain preserved even if an exercise is edited or deleted from a future plan.
 */
@Entity(
    tableName = "exercise_completions",
    primaryKeys = ["dateKey", "exerciseId"],
)
data class ExerciseCompletionEntity(
    val dateKey: String, // YYYY-MM-DD
    val exerciseId: Long,
    val dayOfWeek: Int,
    val exerciseNameSnapshot: String,
    val setsSnapshot: Int,
    val repsSnapshot: Int,
    val durationSecondsSnapshot: Int?,
    val isCompleted: Boolean,
    val completedAtEpochMs: Long,
)

/**
 * Daily progress summary keyed by dateKey.
 * Preserves historical planned/completed counts by date regardless of future plan edits.
 */
@Entity(tableName = "daily_summaries")
data class DailySummaryEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val dayOfWeek: Int,
    val plannedCount: Int,
    val completedCount: Int,
    val isRestDay: Boolean,
    val updatedAtEpochMs: Long,
)
