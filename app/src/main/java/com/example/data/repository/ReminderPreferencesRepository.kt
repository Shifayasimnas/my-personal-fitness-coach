package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "reminder_preferences",
)

enum class ReminderScheduleMode {
    EXACT,
    INEXACT_FALLBACK,
    DISABLED,
}

data class ReminderSettingsState(
    val isEnabled: Boolean = true,
    val scheduleMode: ReminderScheduleMode = ReminderScheduleMode.DISABLED,
    val nextTriggerAtMillis: Long = 0L,
    val timeZoneId: String = "",
)

class ReminderPreferencesRepository(private val context: Context) {

    private object Keys {
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val SCHEDULE_MODE = stringPreferencesKey("schedule_mode")
        val NEXT_TRIGGER_MILLIS = longPreferencesKey("next_trigger_millis")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
    }

    val settingsFlow: Flow<ReminderSettingsState> = context.reminderDataStore.data.map { prefs ->
        val modeName = prefs[Keys.SCHEDULE_MODE] ?: ReminderScheduleMode.DISABLED.name
        val mode = runCatching { ReminderScheduleMode.valueOf(modeName) }
            .getOrDefault(ReminderScheduleMode.DISABLED)
        ReminderSettingsState(
            isEnabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            scheduleMode = mode,
            nextTriggerAtMillis = prefs[Keys.NEXT_TRIGGER_MILLIS] ?: 0L,
            timeZoneId = prefs[Keys.TIMEZONE_ID] ?: "",
        )
    }

    suspend fun getSettingsSnapshot(): ReminderSettingsState = settingsFlow.first()

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.reminderDataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = enabled
            if (!enabled) {
                prefs[Keys.SCHEDULE_MODE] = ReminderScheduleMode.DISABLED.name
                prefs[Keys.NEXT_TRIGGER_MILLIS] = 0L
            }
        }
    }

    suspend fun saveScheduleStatus(
        mode: ReminderScheduleMode,
        nextTriggerAtMillis: Long,
        timeZoneId: String,
    ) {
        context.reminderDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_MODE] = mode.name
            prefs[Keys.NEXT_TRIGGER_MILLIS] = nextTriggerAtMillis
            prefs[Keys.TIMEZONE_ID] = timeZoneId
        }
    }
}
