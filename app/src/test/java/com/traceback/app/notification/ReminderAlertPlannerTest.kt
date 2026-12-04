package com.traceback.app.notifications

import com.traceback.app.data.entity.Reminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderAlertPlannerTest {

    private val now = 1_000_000_000_000L
    private val minute = 60_000L

    private fun reminderAt(offsetMinutes: Long, completed: Boolean = false) =
        Reminder(
            id = 1,
            title = "Test reminder",
            reminderTime = now + offsetMinutes * minute,
            isCompleted = completed
        )

    @Test
    fun defaultSettingsPlanUpcomingDueAndOverdue() {
        val alerts = ReminderAlertPlanner.plan(reminderAt(60), ReminderNotificationSettings(), now)

        assertEquals(3, alerts.size)
        assertEquals(ReminderAlertType.UPCOMING, alerts[0].type)
        assertEquals(now + 30 * minute, alerts[0].triggerAt)
        assertEquals(ReminderAlertType.DUE, alerts[1].type)
        assertEquals(now + 60 * minute, alerts[1].triggerAt)
        assertEquals(ReminderAlertType.OVERDUE, alerts[2].type)
        assertEquals(now + 75 * minute, alerts[2].triggerAt)
    }

    @Test
    fun upcomingSkippedWhenLeadTimeIsAlreadyPast() {
        val alerts = ReminderAlertPlanner.plan(reminderAt(10), ReminderNotificationSettings(), now)

        assertEquals(listOf(ReminderAlertType.DUE, ReminderAlertType.OVERDUE), alerts.map { it.type })
    }

    @Test
    fun disabledAlertsAreNotPlanned() {
        val settings = ReminderNotificationSettings(
            upcomingEnabled = false,
            overdueEnabled = false
        )

        val alerts = ReminderAlertPlanner.plan(reminderAt(60), settings, now)

        assertEquals(listOf(ReminderAlertType.DUE), alerts.map { it.type })
    }

    @Test
    fun completedRemindersHaveNoAlerts() {
        val alerts = ReminderAlertPlanner.plan(reminderAt(60, completed = true), ReminderNotificationSettings(), now)

        assertTrue(alerts.isEmpty())
    }

    @Test
    fun fullyPastRemindersHaveNoAlerts() {
        val alerts = ReminderAlertPlanner.plan(reminderAt(-60), ReminderNotificationSettings(), now)

        assertTrue(alerts.isEmpty())
    }

    @Test
    fun customLeadAndDelayAreApplied() {
        val settings = ReminderNotificationSettings(
            upcomingLeadMinutes = 10,
            overdueDelayMinutes = 30
        )

        val alerts = ReminderAlertPlanner.plan(reminderAt(60), settings, now)

        assertEquals(now + 50 * minute, alerts.first { it.type == ReminderAlertType.UPCOMING }.triggerAt)
        assertEquals(now + 90 * minute, alerts.first { it.type == ReminderAlertType.OVERDUE }.triggerAt)
    }
}
