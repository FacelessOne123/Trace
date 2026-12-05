package com.traceback.app.data.backup

import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemHistory
import com.traceback.app.data.entity.NotificationHistory
import com.traceback.app.data.entity.Reminder

/**
 * Snapshot of all persisted data, used for backup/restore.
 */
data class TraceBackBackup(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val items: List<Item> = emptyList(),
    val itemHistory: List<ItemHistory> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val notificationHistory: List<NotificationHistory> = emptyList()
)
