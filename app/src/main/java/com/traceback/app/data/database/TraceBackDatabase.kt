package com.traceback.app.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.traceback.app.data.dao.CategoryDao
import com.traceback.app.data.dao.ItemDao
import com.traceback.app.data.dao.ItemHistoryDao
import com.traceback.app.data.dao.NotificationHistoryDao
import com.traceback.app.data.dao.ReminderDao
import com.traceback.app.data.entity.Category
import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemHistory
import com.traceback.app.data.entity.NotificationHistory
import com.traceback.app.data.entity.Reminder

@Database(
    entities = [
        Item::class,
        ItemHistory::class,
        Reminder::class,
        NotificationHistory::class,
        Category::class
    ],
    version = 7,
    exportSchema = false
)
abstract class TraceBackDatabase : RoomDatabase() {

    abstract fun itemDao(): ItemDao

    abstract fun itemHistoryDao(): ItemHistoryDao

    abstract fun reminderDao(): ReminderDao

    abstract fun notificationHistoryDao(): NotificationHistoryDao

    abstract fun categoryDao(): CategoryDao
}
