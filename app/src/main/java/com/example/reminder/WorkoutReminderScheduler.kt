package com.example.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.repository.ReminderScheduleMode
import java.util.Calendar
import java.util.TimeZone

data class ScheduleOutcome(
    val mode: ReminderScheduleMode,
    val triggerAtMillis: Long,
    val timeZoneId: String,
)

object WorkoutReminderScheduler {
    const val ACTION_DAILY_WORKOUT_REMINDER = "com.example.ACTION_DAILY_WORKOUT_REMINDER"
    const val ALARM_REQUEST_CODE = 2001
    const val REMINDER_HOUR_24 = 14
    const val REMINDER_MINUTE = 0

    fun computeNext2PmMillis(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val target = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, REMINDER_HOUR_24)
            set(Calendar.MINUTE, REMINDER_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= nowMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun buildReminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WorkoutReminderReceiver::class.java).apply {
            action = ACTION_DAILY_WORKOUT_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun scheduleDailyReminder(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ScheduleOutcome {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildReminderPendingIntent(context)
        // Cancel any prior alarm with this PendingIntent so duplicates never accumulate.
        alarmManager.cancel(pendingIntent)

        val triggerAtMillis = computeNext2PmMillis(nowMillis = nowMillis, timeZone = timeZone)
        val mode = if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
                ReminderScheduleMode.EXACT
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
                ReminderScheduleMode.INEXACT_FALLBACK
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
            ReminderScheduleMode.INEXACT_FALLBACK
        }

        return ScheduleOutcome(
            mode = mode,
            triggerAtMillis = triggerAtMillis,
            timeZoneId = timeZone.id,
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildReminderPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
