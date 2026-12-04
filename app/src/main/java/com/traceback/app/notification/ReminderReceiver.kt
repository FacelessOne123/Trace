package com.traceback.app.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.traceback.app.MainActivity
import com.traceback.app.data.database.DatabaseProvider
import com.traceback.app.data.entity.NotificationHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val settings = NotificationSettings.load(context)
        if (!settings.enabled) {
            return
        }

        val reminderId = intent.getIntExtra("reminder_id", 0)
        if (reminderId <= 0) {
            return
        }

        val type = ReminderAlertType.from(
            intent.getStringExtra("alert_type")
        )

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = DatabaseProvider.getDatabase(appContext)
                val reminder = database.reminderDao().getReminderById(reminderId)

                // Alarm extras can be stale after an edit, completion or delete.
                // Only notify when the reminder still exists and is incomplete.
                if (reminder == null || reminder.isCompleted) {
                    return@launch
                }

                postNotification(
                    context = appContext,
                    reminderId = reminderId,
                    title = reminder.title,
                    reminderTime = reminder.reminderTime,
                    type = type,
                    settings = settings
                )

                database.notificationHistoryDao().insertHistory(
                    NotificationHistory(
                        reminderId = reminderId,
                        reminderTitle = reminder.title,
                        type = type.name,
                        scheduledFor = reminder.reminderTime,
                        triggeredAt = System.currentTimeMillis()
                    )
                )
                database.notificationHistoryDao().pruneHistory(200)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postNotification(
        context: Context,
        reminderId: Int,
        title: String,
        reminderTime: Long,
        type: ReminderAlertType,
        settings: ReminderNotificationSettings
    ) {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            ReminderScheduler.requestCode(reminderId, type),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = PendingIntent.getBroadcast(
            context,
            10_000 + reminderId,
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ReminderActionReceiver.ACTION_MARK_COMPLETED
                putExtra("reminder_id", reminderId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = SimpleDateFormat(
            "EEE, MMM dd • hh:mm a",
            Locale.getDefault()
        ).format(Date(reminderTime))

        val contentTitle = when (type) {
            ReminderAlertType.UPCOMING -> "Reminder coming up"
            ReminderAlertType.DUE -> "TraceBack Reminder"
            ReminderAlertType.OVERDUE -> "Reminder overdue"
        }

        val contentText = when (type) {
            ReminderAlertType.UPCOMING -> "$title • $timeText"
            ReminderAlertType.DUE -> title
            ReminderAlertType.OVERDUE -> "$title • was due $timeText"
        }

        val channelId = NotificationHelper.ensureChannel(context)

        val notification = NotificationCompat.Builder(
            context,
            channelId
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationHelper.notificationPriorityFor(settings.priority))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setWhen(reminderTime)
            .setShowWhen(true)
            .setContentIntent(contentIntent)
            .addAction(
                android.R.drawable.ic_dialog_info,
                "Mark as Completed",
                doneIntent
            )
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(
            ReminderScheduler.notificationId(reminderId, type),
            notification
        )
    }
}
