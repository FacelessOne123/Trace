
package com.traceback.app.notifications

import android.content.Context

data class ReminderNotificationSettings(
    val enabled: Boolean = true,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val priority: String = "High"
) {
    companion object {
        const val PRIORITY_HIGH = "High"
        const val PRIORITY_DEFAULT = "Default"
        const val PRIORITY_LOW = "Low"

        val PRIORITIES = listOf(PRIORITY_HIGH, PRIORITY_DEFAULT, PRIORITY_LOW)
    }
}

object NotificationSettings {

    private const val PREFS = "traceback_notification_settings"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_SOUND = "sound"
    private const val KEY_VIBRATION = "vibration"
    private const val KEY_PRIORITY = "priority"

    fun load(context: Context): ReminderNotificationSettings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return ReminderNotificationSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            sound = prefs.getBoolean(KEY_SOUND, true),
            vibration = prefs.getBoolean(KEY_VIBRATION, true),
            priority = prefs.getString(
                KEY_PRIORITY,
                ReminderNotificationSettings.PRIORITY_HIGH
            ) ?: ReminderNotificationSettings.PRIORITY_HIGH
        )
    }

    fun save(context: Context, settings: ReminderNotificationSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putBoolean(KEY_SOUND, settings.sound)
            .putBoolean(KEY_VIBRATION, settings.vibration)
            .putString(KEY_PRIORITY, settings.priority)
            .apply()
    }
}
