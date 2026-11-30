
package com.traceback.app.data.repository

import com.traceback.app.data.dao.ItemDao
import com.traceback.app.data.dao.ItemHistoryDao
import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemHistory
import kotlinx.coroutines.flow.Flow

class ItemRepository(
    private val itemDao: ItemDao,
    private val historyDao: ItemHistoryDao
) {

    val allItems: Flow<List<Item>> = itemDao.getAllItems()

    val allHistory: Flow<List<ItemHistory>> =
        historyDao.getAllHistory()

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

    suspend fun getItemById(id: Int): Item? {
        return itemDao.getItemById(id)
    }
}
