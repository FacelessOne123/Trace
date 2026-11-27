
package com.traceback.app.data.database

import android.content.Context
import androidx.room.Room

object DatabaseProvider {

    @Volatile
    private var INSTANCE: TraceBackDatabase? = null

    fun getDatabase(context: Context): TraceBackDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                TraceBackDatabase::class.java,
                "traceback_database"
            ).build()

            INSTANCE = instance
            instance
        }
    }
}
