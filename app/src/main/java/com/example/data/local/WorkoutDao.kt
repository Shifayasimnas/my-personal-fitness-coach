package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM day_plans ORDER BY dayOfWeek ASC")
    fun observeDayPlans(): Flow<List<DayPlanEntity>>

    @Query("SELECT * FROM day_plans WHERE dayOfWeek = :dayOfWeek LIMIT 1")
    suspend fun getDayPlan(dayOfWeek: Int): DayPlanEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDayPlansIgnore(plans: List<DayPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayPlan(plan: DayPlanEntity)

    @Query("SELECT * FROM exercises ORDER BY dayOfWeek ASC, sortOrder ASC, id ASC")
    fun observeAllExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE dayOfWeek = :dayOfWeek ORDER BY sortOrder ASC, id ASC")
    fun observeExercisesForDay(dayOfWeek: Int): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE dayOfWeek = :dayOfWeek ORDER BY sortOrder ASC, id ASC")
    suspend fun getExercisesForDay(dayOfWeek: Int): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    fun observeExerciseById(id: Long): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getExerciseById(id: Long): ExerciseEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM exercises WHERE dayOfWeek = :dayOfWeek")
    suspend fun getMaxSortOrderForDay(dayOfWeek: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Delete
    suspend fun deleteExercise(exercise: ExerciseEntity)

    @Query("SELECT * FROM exercise_completions WHERE dateKey = :dateKey")
    fun observeCompletionsForDate(dateKey: String): Flow<List<ExerciseCompletionEntity>>

    @Query("SELECT * FROM exercise_completions WHERE dateKey = :dateKey")
    suspend fun getCompletionsForDate(dateKey: String): List<ExerciseCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: ExerciseCompletionEntity)

    @Query("DELETE FROM exercise_completions WHERE dateKey = :dateKey AND exerciseId = :exerciseId")
    suspend fun deleteCompletionForDateAndExercise(dateKey: String, exerciseId: Long)

    @Query("SELECT * FROM daily_summaries ORDER BY dateKey DESC")
    fun observeAllDailySummaries(): Flow<List<DailySummaryEntity>>

    @Query("SELECT * FROM daily_summaries WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailySummary(dateKey: String): DailySummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySummary(summary: DailySummaryEntity)
}
