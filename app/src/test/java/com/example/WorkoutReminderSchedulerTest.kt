package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.ReminderPreferencesRepository
import com.example.data.repository.ReminderScheduleMode
import com.example.reminder.BootAndTimeChangeReceiver
import com.example.reminder.WorkoutReminderNotificationHelper
import com.example.reminder.WorkoutReminderScheduler
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkoutReminderSchedulerTest {

    private lateinit var app: Application
    private lateinit var alarmManager: AlarmManager
    private lateinit var shadowAlarmManager: ShadowAlarmManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        shadowAlarmManager = shadowOf(alarmManager)
    }

    @Test
    fun `computeNext2PmMillis schedules today at 14 00 when before 2 PM`() {
        val tz = TimeZone.getTimeZone("America/Los_Angeles")
        val morning = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 12, 9, 30, 15)
            set(Calendar.MILLISECOND, 250)
        }.timeInMillis

        val next = WorkoutReminderScheduler.computeNext2PmMillis(morning, tz)
        val resultCal = Calendar.getInstance(tz).apply { timeInMillis = next }

        assertEquals(2026, resultCal.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, resultCal.get(Calendar.MONTH))
        assertEquals(12, resultCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(14, resultCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, resultCal.get(Calendar.MINUTE))
        assertEquals(0, resultCal.get(Calendar.SECOND))
        assertEquals(0, resultCal.get(Calendar.MILLISECOND))
    }

    @Test
    fun `computeNext2PmMillis schedules tomorrow at 14 00 when at or after 2 PM`() {
        val tz = TimeZone.getTimeZone("America/New_York")
        val afternoon = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 12, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val next = WorkoutReminderScheduler.computeNext2PmMillis(afternoon, tz)
        val resultCal = Calendar.getInstance(tz).apply { timeInMillis = next }

        assertEquals(13, resultCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(14, resultCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, resultCal.get(Calendar.MINUTE))
    }

    @Test
    fun `scheduleDailyReminder avoids duplicate alarms and supports cancel`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        WorkoutReminderScheduler.scheduleDailyReminder(app)
        WorkoutReminderScheduler.scheduleDailyReminder(app)
        WorkoutReminderScheduler.scheduleDailyReminder(app)

        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        WorkoutReminderScheduler.cancelDailyReminder(app)
        assertEquals(0, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun `scheduleDailyReminder falls back to inexact when exact alarm permission denied`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        val outcome = WorkoutReminderScheduler.scheduleDailyReminder(app)

        assertEquals(ReminderScheduleMode.INEXACT_FALLBACK, outcome.mode)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun `notification posts expected message when permission granted and fails gracefully when denied`() {
        val shadowApp = shadowOf(app)
        val notificationManager =
            app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNotifManager = shadowOf(notificationManager)

        shadowApp.denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(WorkoutReminderNotificationHelper.showWorkoutReminderNotification(app))
        assertEquals(0, shadowNotifManager.allNotifications.size)

        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(WorkoutReminderNotificationHelper.showWorkoutReminderNotification(app))
        val posted = shadowNotifManager.getNotification(WorkoutReminderNotificationHelper.NOTIFICATION_ID)
        assertNotNull(posted)
        val text = posted.extras.getCharSequence("android.text")?.toString()
        assertEquals(
            "It's workout time! Open your fitness planner and start today's exercises.",
            text,
        )
    }

    @Test
    fun `boot receiver reschedules alarm only when reminder is enabled`() = runBlocking {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val prefs = ReminderPreferencesRepository(app)
        prefs.setReminderEnabled(true)
        WorkoutReminderScheduler.cancelDailyReminder(app)

        val receiver = BootAndTimeChangeReceiver()
        receiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        // Allow receiver coroutine to complete
        Thread.sleep(250)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        prefs.setReminderEnabled(false)
        receiver.onReceive(app, Intent(Intent.ACTION_TIMEZONE_CHANGED))
        Thread.sleep(250)
        assertEquals(0, shadowAlarmManager.scheduledAlarms.size)
    }
}
