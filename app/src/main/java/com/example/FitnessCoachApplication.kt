package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.ReminderPreferencesRepository
import com.example.data.repository.WorkoutRepository
import com.example.reminder.WorkoutReminderNotificationHelper
import com.example.reminder.WorkoutReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(application) }

    val workoutRepository: WorkoutRepository by lazy {
        WorkoutRepository(database.workoutDao())
    }

    val reminderPreferencesRepository: ReminderPreferencesRepository by lazy {
        ReminderPreferencesRepository(application)
    }
}

class FitnessCoachApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        WorkoutReminderNotificationHelper.ensureNotificationChannel(this)

        applicationScope.launch {
            container.workoutRepository.ensureDayPlansInitialized()
            val settings = container.reminderPreferencesRepository.getSettingsSnapshot()
            if (settings.isEnabled) {
                val outcome = WorkoutReminderScheduler.scheduleDailyReminder(this@FitnessCoachApplication)
                container.reminderPreferencesRepository.saveScheduleStatus(
                    mode = outcome.mode,
                    nextTriggerAtMillis = outcome.triggerAtMillis,
                    timeZoneId = outcome.timeZoneId,
                )
            }
        }
    }
}
