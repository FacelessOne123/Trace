
package com.traceback.app.data.database

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseProvider {

    @Volatile
    private var INSTANCE: TraceBackDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {

        override fun migrate(db: SupportSQLiteDatabase) {

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `item_history` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `itemId` INTEGER NOT NULL,
                    `itemName` TEXT NOT NULL,
                    `oldLocation` TEXT NOT NULL,
                    `newLocation` TEXT NOT NULL,
                    `changedAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    fun getDatabase(context: Context): TraceBackDatabase {

        return INSTANCE ?: synchronized(this) {

            val instance = Room.databaseBuilder(
                context.applicationContext,
                TraceBackDatabase::class.java,
                "traceback_database"
            )
                .addMigrations(MIGRATION_1_2)
                .build()

            INSTANCE = instance
            instance
        }
    }
}
