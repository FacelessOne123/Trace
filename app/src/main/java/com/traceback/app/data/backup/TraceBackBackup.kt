package com.traceback.app.data.backup

import com.traceback.app.data.entity.Category
import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemHistory
import com.traceback.app.data.entity.NotificationHistory
import com.traceback.app.data.entity.Reminder
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Snapshot of all persisted data, used for backup/restore.
 */
@Serializable
data class TraceBackBackup(
    val schemaVersion: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val items: List<Item> = emptyList(),
    val itemHistory: List<ItemHistory> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val notificationHistory: List<NotificationHistory> = emptyList(),
    val categories: List<Category> = emptyList()
) {
    fun toJson(): String = json.encodeToString(serializer(), this)

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2

        private val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun fromJson(text: String): TraceBackBackup =
            json.decodeFromString(serializer(), text)
    }
}
