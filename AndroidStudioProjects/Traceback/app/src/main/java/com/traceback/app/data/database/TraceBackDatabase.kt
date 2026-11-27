package com.traceback.app.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.traceback.app.data.dao.ItemDao
import com.traceback.app.data.entity.Item

@Database(
    entities = [Item::class],
    version = 1,
    exportSchema = false
)
abstract class TraceBackDatabase : RoomDatabase(){

    abstract fun itemDao(): ItemDao
}