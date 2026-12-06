
package com.traceback.app.data.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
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

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reminders` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `itemId` INTEGER,
                    `reminderTime` INTEGER NOT NULL,
                    `isCompleted` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `notification_history` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `reminderId` INTEGER NOT NULL,
                    `reminderTitle` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `scheduledFor` INTEGER NOT NULL,
                    `triggeredAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `categories` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `icon` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` " +
                    "ON `categories` (`name`)"
            )
            db.execSQL("ALTER TABLE `items` ADD COLUMN `categoryId` INTEGER")
            db.execSQL(
                "ALTER TABLE `items` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL("UPDATE `items` SET `updatedAt` = `createdAt`")
            seedDefaultCategories(db)
        }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `items` ADD COLUMN `imagePath` TEXT")
        }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `items` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'STORED'"
            )
        }
    }

    private fun seedDefaultCategories(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        val defaults = listOf(
            "Documents" to "document",
            "Electronics" to "devices",
            "Keys" to "key",
            "Other" to "label"
        )
        defaults.forEach { (name, icon) ->
            db.execSQL(
                "INSERT OR IGNORE INTO `categories` (`name`, `icon`, `createdAt`) " +
                    "VALUES (?, ?, ?)",
                arrayOf<Any>(name, icon, now)
            )
        }
    }

    private val seedCallback = object : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            seedDefaultCategories(db)
        }
    }

    fun getDatabase(context: Context): TraceBackDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                TraceBackDatabase::class.java,
                "traceback_database"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .addCallback(seedCallback)
                .build()

            INSTANCE = instance
            instance
        }
    }
}
