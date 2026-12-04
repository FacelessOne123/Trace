package com.traceback.app.notifications

import com.traceback.app.data.entity.Reminder

private const val MINUTE_MILLIS = 60_000L

/**
 * Computes the reminder alerts that should still fire. Pure and side-effect
 * free so the timing rules can be unit tested.
 */
object ReminderAlertPlanner {

    data class PlannedAlert(
        val type: ReminderAlertType,
        val triggerAt: Long
    )

    fun plan(
        reminder: Reminder,
        settings: ReminderNotificationSettings,
        now: Long = System.currentTimeMillis()
    ): List<PlannedAlert> {
        if (reminder.isCompleted) {
            return emptyList()
        }

        val alerts = mutableListOf<PlannedAlert>()

        if (settings.upcomingEnabled) {
            val upcomingAt =
                reminder.reminderTime - settings.upcomingLeadMinutes * MINUTE_MILLIS
            if (upcomingAt > now) {
                alerts += PlannedAlert(ReminderAlertType.UPCOMING, upcomingAt)
            }
        }

        if (reminder.reminderTime > now) {
            alerts += PlannedAlert(ReminderAlertType.DUE, reminder.reminderTime)
        }

        if (settings.overdueEnabled) {
            val overdueAt =
                reminder.reminderTime + settings.overdueDelayMinutes * MINUTE_MILLIS
            if (overdueAt > now) {
                alerts += PlannedAlert(ReminderAlertType.OVERDUE, overdueAt)
            }
        }

        return alerts
    }
}
