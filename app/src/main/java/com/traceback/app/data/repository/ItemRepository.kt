package com.traceback.app.data.repository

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
import kotlinx.coroutines.flow.Flow

class ItemRepository(
    private val itemDao: ItemDao,
    private val historyDao: ItemHistoryDao,
    private val reminderDao: ReminderDao,
    private val notificationHistoryDao: NotificationHistoryDao,
    private val categoryDao: CategoryDao
) {

    val allItems: Flow<List<Item>> = itemDao.getAllItems()

    val allHistory: Flow<List<ItemHistory>> =
        historyDao.getAllHistory()

    val allReminders: Flow<List<Reminder>> =
        reminderDao.getAllReminders()

    val allNotificationHistory: Flow<List<NotificationHistory>> =
        notificationHistoryDao.getAllHistory()

    val allCategories: Flow<List<Category>> =
        categoryDao.getAllCategories()

    suspend fun insertItem(item: Item) {
        itemDao.insertItem(
            item.copy(
                updatedAt = if (item.updatedAt > 0) item.updatedAt else item.createdAt
            )
        )
    }

    suspend fun updateItem(item: Item) {
        val oldItem = itemDao.getItemById(item.id)

        if (oldItem != null && oldItem.location != item.location) {
            historyDao.insertHistory(
                ItemHistory(
                    itemId = item.id,
                    itemName = item.name,
                    oldLocation = oldItem.location,
                    newLocation = item.location
                )
            )
        }

        itemDao.updateItem(item.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteItem(item: Item) {
        itemDao.deleteItem(item)
    }

    suspend fun insertCategory(category: Category): Long =
        categoryDao.insertCategory(category)

    suspend fun updateCategory(category: Category) {
        categoryDao.updateCategory(category)
    }

    suspend fun deleteCategory(category: Category) {
        itemDao.clearCategory(category.id)
        categoryDao.deleteCategory(category)
    }

    suspend fun insertReminder(reminder: Reminder): Long {
    return reminderDao.insertReminder(reminder)
    }

    suspend fun updateReminder(reminder: Reminder) {
        reminderDao.updateReminder(reminder)
    }

    suspend fun deleteReminder(reminder: Reminder) {
        reminderDao.deleteReminder(reminder)
    }

    suspend fun recordNotification(history: NotificationHistory) {
        notificationHistoryDao.insertHistory(history)
        notificationHistoryDao.pruneHistory(200)
    }

    suspend fun clearNotificationHistory() {
        notificationHistoryDao.clearHistory()
    }
}
