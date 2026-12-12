package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class DayOfWeekKey(
    val isoDay: Int,
    val fullName: String,
    val shortName: String,
) {
    MONDAY(1, "Monday", "Mon"),
    TUESDAY(2, "Tuesday", "Tue"),
    WEDNESDAY(3, "Wednesday", "Wed"),
    THURSDAY(4, "Thursday", "Thu"),
    FRIDAY(5, "Friday", "Fri"),
    SATURDAY(6, "Saturday", "Sat"),
    SUNDAY(7, "Sunday", "Sun");

    companion object {
        fun fromIsoDay(isoDay: Int): DayOfWeekKey {
            return entries.firstOrNull { it.isoDay == isoDay } ?: MONDAY
        }

        fun fromCalendarDayOfWeek(calendarDay: Int): DayOfWeekKey {
            return when (calendarDay) {
                Calendar.MONDAY -> MONDAY
                Calendar.TUESDAY -> TUESDAY
                Calendar.WEDNESDAY -> WEDNESDAY
                Calendar.THURSDAY -> THURSDAY
                Calendar.FRIDAY -> FRIDAY
                Calendar.SATURDAY -> SATURDAY
                Calendar.SUNDAY -> SUNDAY
                else -> MONDAY
            }
        }
    }
}

object DateUtils {
    private fun newKeyFormat(timeZone: TimeZone): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            this.timeZone = timeZone
            isLenient = false
        }

    fun todayDateKey(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun todayDayOfWeek(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): DayOfWeekKey {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        return DayOfWeekKey.fromCalendarDayOfWeek(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun dayOfWeekForDateKey(
        dateKey: String,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): DayOfWeekKey {
        val cal = calendarFromDateKey(dateKey, timeZone)
        return DayOfWeekKey.fromCalendarDayOfWeek(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun calendarFromDateKey(
        dateKey: String,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Calendar {
        val parts = dateKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month, day, 12, 0, 0)
        }
    }

    fun addDays(dateKey: String, days: Int, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = calendarFromDateKey(dateKey, timeZone)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    /**
     * Returns the 7 (DayOfWeekKey, dateKey) pairs for the ISO week (Monday..Sunday)
     * containing [referenceDateKey].
     */
    fun weekDateKeys(
        referenceDateKey: String,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<Pair<DayOfWeekKey, String>> {
        val dow = dayOfWeekForDateKey(referenceDateKey, timeZone)
        val mondayOffset = -(dow.isoDay - 1)
        val mondayKey = addDays(referenceDateKey, mondayOffset, timeZone)
        return DayOfWeekKey.entries.mapIndexed { index, key ->
            key to addDays(mondayKey, index, timeZone)
        }
    }

    fun formatLongDate(dateKey: String, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = calendarFromDateKey(dateKey, timeZone)
        val fmt = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).apply {
            this.timeZone = timeZone
        }
        return fmt.format(cal.time)
    }

    fun formatShortDate(dateKey: String, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = calendarFromDateKey(dateKey, timeZone)
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply {
            this.timeZone = timeZone
        }
        return fmt.format(cal.time)
    }

    fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return "0s"
        val mins = seconds / 60
        val secs = seconds % 60
        return when {
            mins > 0 && secs > 0 -> "${mins}m ${secs}s"
            mins > 0 -> "${mins}m"
            else -> "${secs}s"
        }
    }

    fun formatTriggerTime(triggerAtMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val fmt = SimpleDateFormat("EEE, MMM d 'at' h:mm a", Locale.getDefault()).apply {
            this.timeZone = timeZone
        }
        return fmt.format(triggerAtMillis)
    }

    fun parseDateKeyMillis(dateKey: String, timeZone: TimeZone = TimeZone.getDefault()): Long {
        return newKeyFormat(timeZone).parse(dateKey)?.time ?: 0L
    }
}
