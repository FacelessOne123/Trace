package com.traceback.app.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "items")
data class Item(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,

    val location: String,

    val description: String,

    val categoryId: Int? = null,

    val createdAt: Long = System.currentTimeMillis(),

    val updatedAt: Long = 0L,

    val imagePath: String? = null,

    @ColumnInfo(defaultValue = "STORED")
    val status: ItemStatus = ItemStatus.STORED
)
