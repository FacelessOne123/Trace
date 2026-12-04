package com.traceback.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.traceback.app.MainActivity
import com.traceback.app.data.entity.Reminder

object ReminderScheduler {

    private const val UPCOMING_REQUEST_OFFSET = 1_000_000
    private const val OVERDUE_REQUEST_OFFSET = 2_000_000

    fun schedule(context: Context, reminder: Reminder) {
        val settings = NotificationSettings.load(context)
        if (!settings.enabled) {
            return
        }

        val planned = ReminderAlertPlanner
            .plan(reminder, settings)
            .associateBy { it.type }

        ReminderAlertType.entries.forEach { type ->
            val alert = planned[type]
            if (alert == null) {
                cancelAlarm(context, reminder.id, type)
            } else {
                setAlarm(
                    context = context,
                    reminderId = reminder.id,
                    title = reminder.title,
                    reminderTime = reminder.reminderTime,
                    type = type,
                    triggerAt = alert.triggerAt
                )
            }
        }
    }

    private fun setAlarm(
        context: Context,
        reminderId: Int,
        title: String,
        reminderTime: Long,
        type: ReminderAlertType,
        triggerAt: Long
    ) {
        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("reminder_id", reminderId)
            putExtra("reminder_title", title)
            putExtra("reminder_time", reminderTime)
            putExtra("alert_type", type.name)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(reminderId, type),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            requestCode(reminderId, type),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // setAlarmClock is exact, uses the device wall clock (RTC) and does not
        // require the SCHEDULE_EXACT_ALARM permission, so it matches the phone
        // clock without drifting.
        val alarmClockInfo = AlarmManager.AlarmClockInfo(
            triggerAt,
            showIntent
        )

        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
    }

    private fun cancelAlarm(
        context: Context,
        reminderId: Int,
        type: ReminderAlertType
    ) {
        val intent = Intent(context, ReminderReceiver::class.java)

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(reminderId, type),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /**
     * Cancels every alarm for a reminder and dismisses any posted
     * notifications, including upcoming and overdue ones.
     */
    fun cancel(context: Context, reminderId: Int) {
        ReminderAlertType.entries.forEach { type ->
            cancelAlarm(context, reminderId, type)
        }
        dismissNotifications(context, reminderId)
    }

    fun dismissNotifications(context: Context, reminderId: Int) {
        val manager = NotificationManagerCompat.from(context)
        ReminderAlertType.entries.forEach { type ->
            manager.cancel(notificationId(reminderId, type))
        }
    }

    fun requestCode(reminderId: Int, type: ReminderAlertType): Int =
        when (type) {
            ReminderAlertType.DUE -> reminderId
            ReminderAlertType.UPCOMING -> UPCOMING_REQUEST_OFFSET + reminderId
            ReminderAlertType.OVERDUE -> OVERDUE_REQUEST_OFFSET + reminderId
        }

    fun notificationId(reminderId: Int, type: ReminderAlertType): Int =
        requestCode(reminderId, type)
}
