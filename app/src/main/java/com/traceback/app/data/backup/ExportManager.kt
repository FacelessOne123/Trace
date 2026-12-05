package com.traceback.app.data.backup

import android.content.Context
import android.os.Environment
import com.traceback.app.data.repository.ItemRepository
import kotlinx.coroutines.flow.first
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Collects every persisted record, serializes it to JSON and writes it to a
 * backup file inside the app's private documents directory.
 */
class ExportManager(
    private val context: Context,
    private val repository: ItemRepository
) {

    /**
     * Reads all four tables, builds a [TraceBackBackup] snapshot and writes it
     * to a timestamped JSON file. Returns the generated file.
     */
    suspend fun createBackup(): File {
        val backup = TraceBackBackup(
            items = repository.allItems.first(),
            itemHistory = repository.allHistory.first(),
            reminders = repository.allReminders.first(),
            notificationHistory = repository.allNotificationHistory.first()
        )
        return writeBackup(backup)
    }

    /** Serializes an already-built snapshot and writes it to a backup file. */
    fun writeBackup(backup: TraceBackBackup): File {
        val directory = backupDirectory()
        if (!directory.exists()) {
            directory.mkdirs()
        }

        val file = File(directory, backupFileName())
        file.writeText(backup.toJson())
        return file
    }

    /** Directory where backup files are stored. Created on first export. */
    fun backupDirectory(): File {
        val documents = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: File(context.filesDir, "documents")
        return File(documents, "backups")
    }

    private fun backupFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        return "traceback-backup-$stamp.json"
    }
}
