package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.WorkoutRepository
import com.example.util.DayOfWeekKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkoutCompletionRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: WorkoutRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WorkoutRepository(database.workoutDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `completing exercises updates daily summary and future plan edits preserve past progress`() = runBlocking {
        repository.ensureDayPlansInitialized()

        // Monday 2026-12-07
        val mondayDateKey = "2026-12-07"
        val mondayEx1Id = repository.saveExercise(
            dayOfWeek = DayOfWeekKey.MONDAY.isoDay,
            name = "Push-ups",
            instructions = "1. Keep core tight\n2. Lower chest to floor",
            sets = 3,
            reps = 12,
            durationSeconds = null,
            restSeconds = 60,
            todayDateKey = mondayDateKey,
        )
        val mondayEx2Id = repository.saveExercise(
            dayOfWeek = DayOfWeekKey.MONDAY.isoDay,
            name = "Plank",
            instructions = "Hold straight line",
            sets = 3,
            reps = 0,
            durationSeconds = 45,
            restSeconds = 45,
            todayDateKey = mondayDateKey,
        )

        val mondayEx1 = repository.observeExerciseById(mondayEx1Id).first()!!
        val mondayEx2 = repository.observeExerciseById(mondayEx2Id).first()!!

        repository.toggleExerciseCompletion(mondayDateKey, mondayEx1, true)
        repository.toggleExerciseCompletion(mondayDateKey, mondayEx2, true)

        val mondaySummary = database.workoutDao().getDailySummary(mondayDateKey)
        assertNotNull(mondaySummary)
        assertEquals(2, mondaySummary?.plannedCount)
        assertEquals(2, mondaySummary?.completedCount)

        // Five days later (Saturday 2026-12-12), user edits Monday's future plan:
        // deletes Push-ups, adds Squats, and even marks Monday as a rest day for next week.
        val saturdayDateKey = "2026-12-12"
        repository.deleteExercise(mondayEx1, todayDateKey = saturdayDateKey)
        repository.saveExercise(
            dayOfWeek = DayOfWeekKey.MONDAY.isoDay,
            name = "Goblet Squat",
            instructions = "Squat deep with upright torso",
            sets = 4,
            reps = 10,
            durationSeconds = null,
            restSeconds = 90,
            todayDateKey = saturdayDateKey,
        )
        repository.setRestDay(DayOfWeekKey.MONDAY.isoDay, true, todayDateKey = saturdayDateKey)

        // Past progress for 2026-12-07 MUST remain untouched!
        val preservedMondaySummary = database.workoutDao().getDailySummary(mondayDateKey)
        assertNotNull(preservedMondaySummary)
        assertEquals(2, preservedMondaySummary?.plannedCount)
        assertEquals(2, preservedMondaySummary?.completedCount)
        assertFalse(preservedMondaySummary?.isRestDay ?: true)

        val preservedCompletions = repository.observeCompletionsForDate(mondayDateKey).first()
        assertEquals(2, preservedCompletions.count { it.isCompleted })
        assertTrue(preservedCompletions.any { it.exerciseNameSnapshot == "Push-ups" })
    }

    @Test
    fun `toggling rest day and editing today exercises updates today summary accurately`() = runBlocking {
        repository.ensureDayPlansInitialized()
        val saturdayDateKey = "2026-12-12"

        val exId = repository.saveExercise(
            dayOfWeek = DayOfWeekKey.SATURDAY.isoDay,
            name = "Kettlebell Swing",
            instructions = "Hinge at hips and snap forward",
            sets = 4,
            reps = 15,
            durationSeconds = null,
            restSeconds = 60,
            todayDateKey = saturdayDateKey,
        )
        val ex = repository.observeExerciseById(exId).first()!!

        repository.toggleExerciseCompletion(saturdayDateKey, ex, true)
        var todaySummary = database.workoutDao().getDailySummary(saturdayDateKey)
        assertEquals(1, todaySummary?.plannedCount)
        assertEquals(1, todaySummary?.completedCount)

        repository.toggleExerciseCompletion(saturdayDateKey, ex, false)
        todaySummary = database.workoutDao().getDailySummary(saturdayDateKey)
        assertEquals(1, todaySummary?.plannedCount)
        assertEquals(0, todaySummary?.completedCount)

        repository.setRestDay(DayOfWeekKey.SATURDAY.isoDay, true, todayDateKey = saturdayDateKey)
        todaySummary = database.workoutDao().getDailySummary(saturdayDateKey)
        assertTrue(todaySummary?.isRestDay ?: false)
        assertEquals(0, todaySummary?.plannedCount)
    }
}
