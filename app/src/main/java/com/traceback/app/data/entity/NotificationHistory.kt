package com.traceback.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "notification_history")
data class NotificationHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val reminderId: Int,
    val reminderTitle: String,
    val type: String,
    val scheduledFor: Long,
    val triggeredAt: Long = System.currentTimeMillis()
)
