
package com.traceback.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.traceback.app.data.database.DatabaseProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MARK_COMPLETED) {
            return
        }

        val reminderId = intent.getIntExtra("reminder_id", 0)
        if (reminderId == 0) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = DatabaseProvider.getDatabase(appContext)
                val reminder = database.reminderDao().getReminderById(reminderId)

                if (reminder != null && !reminder.isCompleted) {
                    database.reminderDao().updateReminder(
                        reminder.copy(isCompleted = true)
                    )
                    ReminderScheduler.cancel(appContext, reminderId)
                    NotificationManagerCompat.from(appContext)
                        .cancel(reminderId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_COMPLETED =
            "com.traceback.app.MARK_REMINDER_COMPLETED"
    }
}
