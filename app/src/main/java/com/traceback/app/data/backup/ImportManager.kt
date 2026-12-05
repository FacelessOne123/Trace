package com.traceback.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.traceback.app.data.database.TraceBackDatabase
import java.io.IOException

/**
 * Reads a JSON backup selected by the user and restores it into the database.
 * Importing replaces the current contents of all four tables with the snapshot.
 */
class ImportManager(
    private val context: Context,
    private val database: TraceBackDatabase
) {

    /**
     * Parses the backup at [uri] and replaces all stored records with its
     * contents in a single transaction.
     */
    suspend fun importFrom(uri: Uri): TraceBackBackup {
        val text = context.contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: throw IOException("Could not open the selected backup file.")

        val backup = TraceBackBackup.fromJson(text)
        if (backup.schemaVersion > TraceBackBackup.CURRENT_SCHEMA_VERSION) {
            throw IOException(
                "This backup was created by a newer version of TraceBack."
            )
        }

        database.withTransaction {
            val itemDao = database.itemDao()
            val historyDao = database.itemHistoryDao()
            val reminderDao = database.reminderDao()
            val notificationDao = database.notificationHistoryDao()

            itemDao.clearItems()
            historyDao.clearHistory()
            reminderDao.clearReminders()
            notificationDao.clearHistory()

            itemDao.insertItems(backup.items)
            historyDao.insertHistoryList(backup.itemHistory)
            reminderDao.insertReminders(backup.reminders)
            notificationDao.insertHistoryList(backup.notificationHistory)
        }

        return backup
    }
}
