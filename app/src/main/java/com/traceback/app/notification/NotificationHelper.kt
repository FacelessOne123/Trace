
package com.traceback.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.provider.Settings
import androidx.core.app.NotificationCompat

object NotificationHelper {

    private const val CHANNEL_NAME = "TraceBack Reminders"
    private const val CHANNEL_DESCRIPTION =
        "Notifications for saved belongings reminders"

    private val VIBRATION_PATTERN = longArrayOf(0, 300, 200, 300)

    fun channelId(settings: ReminderNotificationSettings): String {
        val priority = settings.priority.lowercase()
        val sound = if (settings.sound) 1 else 0
        val vibration = if (settings.vibration) 1 else 0
        return "traceback_reminders_${priority}_s${sound}_v${vibration}"
    }

    fun importanceFor(priority: String): Int = when (priority) {
        ReminderNotificationSettings.PRIORITY_HIGH ->
            NotificationManager.IMPORTANCE_HIGH

        ReminderNotificationSettings.PRIORITY_LOW ->
            NotificationManager.IMPORTANCE_LOW

        else -> NotificationManager.IMPORTANCE_DEFAULT
    }

    fun notificationPriorityFor(priority: String): Int = when (priority) {
        ReminderNotificationSettings.PRIORITY_HIGH ->
            NotificationCompat.PRIORITY_HIGH

        ReminderNotificationSettings.PRIORITY_LOW ->
            NotificationCompat.PRIORITY_LOW

        else -> NotificationCompat.PRIORITY_DEFAULT
    }

    /**
     * Creates (or reuses) the channel that matches the current settings and
     * returns its id. Android channels are immutable, so a distinct channel id
     * is used for each sound/vibration/priority combination.
     */
    fun ensureChannel(context: Context): String {
        val settings = NotificationSettings.load(context)
        val id = channelId(settings)

        val channel = NotificationChannel(
            id,
            CHANNEL_NAME,
            importanceFor(settings.priority)
        ).apply {
            description = CHANNEL_DESCRIPTION

            if (settings.sound) {
                setSound(
                    Settings.System.DEFAULT_NOTIFICATION_URI,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .build()
                )
            } else {
                setSound(null, null)
            }

            enableVibration(settings.vibration)
            if (settings.vibration) {
                vibrationPattern = VIBRATION_PATTERN
            }
            enableLights(true)
        }

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        manager.createNotificationChannel(channel)
        return id
    }
}
