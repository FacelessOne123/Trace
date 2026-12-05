package com.traceback.app.data.backup

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.traceback.app.data.repository.ItemRepository
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Collects every persisted record, serializes it to JSON and writes it either
 * to a local backup file or to a user-chosen [Uri] via the Storage Access
 * Framework.
 */
class ExportManager(
    private val context: Context,
    private val repository: ItemRepository
) {

    /**
     * Reads all four tables and builds a [TraceBackBackup] snapshot.
     */
    suspend fun buildBackup(): TraceBackBackup = TraceBackBackup(
        items = repository.allItems.first(),
        itemHistory = repository.allHistory.first(),
        reminders = repository.allReminders.first(),
        notificationHistory = repository.allNotificationHistory.first(),
        categories = repository.allCategories.first()
    )

    /**
     * Writes the current database snapshot to the user-selected location.
     * When [password] is supplied the JSON is encrypted before writing.
     * The [uri] is created by the caller through
     * [androidx.activity.result.contract.ActivityResultContracts.CreateDocument].
     */
    suspend fun exportTo(uri: Uri, password: CharArray? = null): Uri {
        val json = buildBackup().toJson()
        val payload = if (password != null) {
            BackupCrypto.encrypt(json, password)
        } else {
            json
        }

        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IOException("Could not open the selected file for writing.")
        stream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        return uri
    }

    /** Writes the current snapshot to a timestamped file and returns it. */
    suspend fun createBackup(): File = writeBackup(buildBackup())

    /** Serializes an already-built snapshot and writes it to a backup file. */
    fun writeBackup(backup: TraceBackBackup): File {
        val directory = backupDirectory()
        if (!directory.exists()) {
            directory.mkdirs()
        }

        val file = File(directory, suggestedFileName())
        file.writeText(backup.toJson())
        return file
    }

    /** Directory where backup files are stored. Created on first export. */
    fun backupDirectory(): File {
        val documents = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: File(context.filesDir, "documents")
        return File(documents, "backups")
    }

    /** Default backup file name shown in the save dialog. */
    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        return "traceback-backup-$stamp.json"
    }
}
