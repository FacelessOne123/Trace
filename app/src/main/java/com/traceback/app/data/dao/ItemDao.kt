
package com.traceback.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.traceback.app.data.entity.Item
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    // Insert a new belonging
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: Item)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<Item>)

    @Query("DELETE FROM items")
    suspend fun clearItems()

    @Query("UPDATE items SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun clearCategory(categoryId: Int)

    // Retrieve all belongings
    @Query("SELECT * FROM items ORDER BY createdAt DESC")
    fun getAllItems(): Flow<List<Item>>

    // Retrieve one belonging using its ID
    @Query("SELECT * FROM items WHERE id = :itemId")
    suspend fun getItemById(itemId: Int): Item?

    // Search belongings by name or location
    @Query("""
        SELECT * FROM items
        WHERE name LIKE '%' || :searchQuery || '%'
        OR location LIKE '%' || :searchQuery || '%'
        ORDER BY createdAt DESC
    """)
    fun searchItems(searchQuery: String): Flow<List<Item>>

    // Update an existing belonging
    @Update
    suspend fun updateItem(item: Item)

    // Delete a belonging
    @Delete
    suspend fun deleteItem(item: Item)

}
