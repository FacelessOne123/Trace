
package com.traceback.app.data.repository

import com.traceback.app.data.dao.ItemDao
import com.traceback.app.data.entity.Item
import kotlinx.coroutines.flow.Flow

class ItemRepository(
    private val itemDao: ItemDao
) {

    val allItems: Flow<List<Item>> =
        itemDao.getAllItems()

    suspend fun insertItem(item: Item) {
        itemDao.insertItem(item)
    }

    suspend fun updateItem(item: Item) {
        itemDao.updateItem(item)
    }

    suspend fun deleteItem(item: Item) {
        itemDao.deleteItem(item)
    }

    suspend fun getItemById(id: Int): Item? {
        return itemDao.getItemById(id)
    }

}
