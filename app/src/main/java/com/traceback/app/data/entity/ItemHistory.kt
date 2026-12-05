package com.traceback.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "item_history")
data class ItemHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val itemId: Int,
    val itemName: String,
    val oldLocation: String,
    val newLocation: String,
    val changedAt: Long = System.currentTimeMillis()
)
