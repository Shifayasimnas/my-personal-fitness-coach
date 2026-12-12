package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.ReminderPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WorkoutReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = ReminderPreferencesRepository(appContext)
                val settings = prefs.getSettingsSnapshot()
                if (settings.isEnabled) {
                    WorkoutReminderNotificationHelper.showWorkoutReminderNotification(appContext)
                    // Offset by 2 minutes so an early inexact trigger cannot immediately re-schedule today.
                    val outcome = WorkoutReminderScheduler.scheduleDailyReminder(
                        context = appContext,
                        nowMillis = System.currentTimeMillis() + TWO_MINUTES_MILLIS,
                    )
                    prefs.saveScheduleStatus(
                        mode = outcome.mode,
                        nextTriggerAtMillis = outcome.triggerAtMillis,
                        timeZoneId = outcome.timeZoneId,
                    )
                } else {
                    WorkoutReminderScheduler.cancelDailyReminder(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TWO_MINUTES_MILLIS = 120_000L
    }
}
