
package com.traceback.app.data.repository

import com.traceback.app.data.dao.ItemDao
import com.traceback.app.data.dao.ItemHistoryDao
import com.traceback.app.data.dao.ReminderDao
import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemHistory
import com.traceback.app.data.entity.Reminder
import kotlinx.coroutines.flow.Flow

class ItemRepository(
    private val itemDao: ItemDao,
    private val historyDao: ItemHistoryDao,
    private val reminderDao: ReminderDao
) {

    val allItems: Flow<List<Item>> = itemDao.getAllItems()

    val allHistory: Flow<List<ItemHistory>> =
        historyDao.getAllHistory()

    val allReminders: Flow<List<Reminder>> =
        reminderDao.getAllReminders()

    suspend fun insertItem(item: Item) {
        itemDao.insertItem(item)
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

        itemDao.updateItem(item)
    }

    suspend fun deleteItem(item: Item) {
        itemDao.deleteItem(item)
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
}
