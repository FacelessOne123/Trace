package com.traceback.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.traceback.app.data.entity.NotificationHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationHistoryDao {

    @Insert
    suspend fun insertHistory(history: NotificationHistory)

    @Insert
    suspend fun insertHistoryList(history: List<NotificationHistory>)

    @Query(
        "SELECT * FROM notification_history ORDER BY triggeredAt DESC, id DESC"
    )
    fun getAllHistory(): Flow<List<NotificationHistory>>

    @Query("DELETE FROM notification_history")
    suspend fun clearHistory()

    @Query(
        """
        DELETE FROM notification_history
        WHERE id NOT IN (
            SELECT id FROM notification_history
            ORDER BY triggeredAt DESC, id DESC
            LIMIT :keep
        )
        """
    )
    suspend fun pruneHistory(keep: Int)
}
