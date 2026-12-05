
package com.traceback.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.traceback.app.data.entity.ItemHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemHistoryDao {

    @Insert
    suspend fun insertHistory(history: ItemHistory)

    @Insert
    suspend fun insertHistoryList(history: List<ItemHistory>)

    @Query("DELETE FROM item_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM item_history ORDER BY changedAt DESC")
    fun getAllHistory(): Flow<List<ItemHistory>>

    @Query(
        "SELECT * FROM item_history WHERE itemId = :itemId ORDER BY changedAt DESC"
    )
    fun getHistoryForItem(itemId: Int): Flow<List<ItemHistory>>
}
