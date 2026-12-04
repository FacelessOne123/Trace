package com.traceback.app.notifications

import android.content.Context

data class ReminderNotificationSettings(
    val enabled: Boolean = true,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val priority: String = "High",
    val upcomingEnabled: Boolean = true,
    val upcomingLeadMinutes: Int = 30,
    val overdueEnabled: Boolean = true,
    val overdueDelayMinutes: Int = 15
) {
    companion object {
        const val PRIORITY_HIGH = "High"
        const val PRIORITY_DEFAULT = "Default"
        const val PRIORITY_LOW = "Low"

        val PRIORITIES = listOf(PRIORITY_HIGH, PRIORITY_DEFAULT, PRIORITY_LOW)

        val UPCOMING_LEAD_OPTIONS = listOf(10, 30, 60)
        val OVERDUE_DELAY_OPTIONS = listOf(15, 30, 60)
    }
}

object NotificationSettings {

    private const val PREFS = "traceback_notification_settings"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_SOUND = "sound"
    private const val KEY_VIBRATION = "vibration"
    private const val KEY_PRIORITY = "priority"
    private const val KEY_UPCOMING_ENABLED = "upcoming_enabled"
    private const val KEY_UPCOMING_LEAD = "upcoming_lead_minutes"
    private const val KEY_OVERDUE_ENABLED = "overdue_enabled"
    private const val KEY_OVERDUE_DELAY = "overdue_delay_minutes"

    fun load(context: Context): ReminderNotificationSettings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return ReminderNotificationSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            sound = prefs.getBoolean(KEY_SOUND, true),
            vibration = prefs.getBoolean(KEY_VIBRATION, true),
            priority = prefs.getString(
                KEY_PRIORITY,
                ReminderNotificationSettings.PRIORITY_HIGH
            ) ?: ReminderNotificationSettings.PRIORITY_HIGH,
            upcomingEnabled = prefs.getBoolean(KEY_UPCOMING_ENABLED, true),
            upcomingLeadMinutes = prefs.getInt(KEY_UPCOMING_LEAD, 30),
            overdueEnabled = prefs.getBoolean(KEY_OVERDUE_ENABLED, true),
            overdueDelayMinutes = prefs.getInt(KEY_OVERDUE_DELAY, 15)
        )
    }

    fun save(context: Context, settings: ReminderNotificationSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putBoolean(KEY_SOUND, settings.sound)
            .putBoolean(KEY_VIBRATION, settings.vibration)
            .putString(KEY_PRIORITY, settings.priority)
            .putBoolean(KEY_UPCOMING_ENABLED, settings.upcomingEnabled)
            .putInt(KEY_UPCOMING_LEAD, settings.upcomingLeadMinutes)
            .putBoolean(KEY_OVERDUE_ENABLED, settings.overdueEnabled)
            .putInt(KEY_OVERDUE_DELAY, settings.overdueDelayMinutes)
            .apply()
    }
}
