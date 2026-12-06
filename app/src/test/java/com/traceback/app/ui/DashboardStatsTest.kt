package com.traceback.app.ui

import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemStatus
import com.traceback.app.data.entity.Reminder
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardStatsTest {

    private fun item(id: Int) = Item(
        id = id,
        name = "Item $id",
        location = "Desk",
        description = ""
    )

    private fun lostItem(id: Int) = item(id).copy(status = ItemStatus.LOST)

    private fun reminder(id: Int, time: Long, completed: Boolean = false) = Reminder(
        id = id,
        title = "Reminder $id",
        reminderTime = time,
        isCompleted = completed
    )

    @Test
    fun countsTotalsPendingAndOverdue() {
        val stats = DashboardStats.from(
            belongings = listOf(item(1), lostItem(2)),
            reminders = listOf(
                reminder(1, time = 500L),
                reminder(2, time = 2_000L),
                reminder(3, time = 500L, completed = true)
            ),
            now = 1_000L
        )

        assertEquals(2, stats.totalBelongings)
        assertEquals(3, stats.totalReminders)
        assertEquals(2, stats.pendingReminders)
        assertEquals(1, stats.overdueReminders)
        assertEquals(1, stats.lostBelongings)
    }

    @Test
    fun emptyListsProduceZeroStats() {
        val stats = DashboardStats.from(
            belongings = emptyList(),
            reminders = emptyList(),
            now = 1_000L
        )

        assertEquals(0, stats.totalBelongings)
        assertEquals(0, stats.totalReminders)
        assertEquals(0, stats.pendingReminders)
        assertEquals(0, stats.overdueReminders)
        assertEquals(0, stats.lostBelongings)
    }

    @Test
    fun completedRemindersAreNotOverdue() {
        val stats = DashboardStats.from(
            belongings = emptyList(),
            reminders = listOf(reminder(1, time = 100L, completed = true)),
            now = 1_000L
        )

        assertEquals(0, stats.pendingReminders)
        assertEquals(0, stats.overdueReminders)
    }
}
