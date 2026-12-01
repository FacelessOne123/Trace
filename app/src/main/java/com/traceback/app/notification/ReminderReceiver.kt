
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

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val settings = NotificationSettings.load(context)
        if (!settings.enabled) {
            return
        }

        val reminderId = intent.getIntExtra("reminder_id", 0)
        val reminderTitle = intent.getStringExtra("reminder_title")
            ?: "Your reminder is due"
        val reminderTime = intent.getLongExtra(
            "reminder_time",
            System.currentTimeMillis()
        )

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
}

            val contentIntent = PendingIntent.getActivity(
            context,
            reminderId,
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

        val channelId = NotificationHelper.ensureChannel(context)

        val notification = NotificationCompat.Builder(
            context,
            channelId
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("TraceBack Reminder")
            .setContentText(reminderTitle)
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
            reminderId,
            notification
        )
    }
}
