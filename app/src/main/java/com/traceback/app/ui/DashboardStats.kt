package com.traceback.app.ui

import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemStatus
import com.traceback.app.data.entity.Reminder

/** Read-only statistics shown on the Home dashboard. */
data class DashboardStats(
    val totalBelongings: Int,
    val totalReminders: Int,
    val pendingReminders: Int,
    val overdueReminders: Int,
    val lostBelongings: Int
) {
    companion object {
        fun from(
            belongings: List<Item>,
            reminders: List<Reminder>,
            now: Long = System.currentTimeMillis()
        ): DashboardStats {
            val pending = reminders.filter { !it.isCompleted }
            return DashboardStats(
                totalBelongings = belongings.size,
                totalReminders = reminders.size,
                pendingReminders = pending.size,
                overdueReminders = pending.count { it.reminderTime < now },
                lostBelongings = belongings.count { it.status == ItemStatus.LOST }
            )
        }
    }
}
