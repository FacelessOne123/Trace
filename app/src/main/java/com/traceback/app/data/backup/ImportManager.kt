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

    /** Summary of a completed import. */
    data class ImportResult(
        val items: Int,
        val itemHistory: Int,
        val reminders: Int,
        val notifications: Int,
        val categories: Int,
        val warnings: List<String>,
        val durationMs: Long
    )

    /**
     * Returns true when the backup at [uri] is an encrypted envelope.
     */
    suspend fun isEncrypted(uri: Uri): Boolean {
        val text = readText(uri)
        return BackupCrypto.isEncrypted(text)
    }

    /**
     * Parses and validates the backup at [uri], decrypting it with [password]
     * when the file is encrypted, then replaces all stored records with its
     * contents in a single transaction.
     *
     * @throws BackupImportException when the file cannot be read, is not a valid
     * backup, fails validation, or needs/uses an incorrect password.
     */
    suspend fun importFrom(uri: Uri, password: CharArray? = null): ImportResult {
        val startedAt = System.currentTimeMillis()

        val text = readText(uri)
        val plaintext = if (BackupCrypto.isEncrypted(text)) {
            if (password == null) {
                throw BackupImportException(
                    "This backup is encrypted. Enter its password to continue."
                )
            }
            BackupCrypto.decrypt(text, password)
        } else {
            text
        }

        val validated = when (val result = BackupValidator.validate(plaintext)) {
            is BackupValidator.Result.Invalid ->
                throw BackupImportException(result.errors.joinToString(" "))
            is BackupValidator.Result.Valid -> result
        }

        val backup = validated.backup

        database.withTransaction {
            val itemDao = database.itemDao()
            val historyDao = database.itemHistoryDao()
            val reminderDao = database.reminderDao()
            val notificationDao = database.notificationHistoryDao()
            val categoryDao = database.categoryDao()

            itemDao.clearItems()
            historyDao.clearHistory()
            reminderDao.clearReminders()
            notificationDao.clearHistory()
            categoryDao.clearCategories()

            categoryDao.insertCategories(backup.categories)
            itemDao.insertItems(backup.items)
            historyDao.insertHistoryList(backup.itemHistory)
            reminderDao.insertReminders(backup.reminders)
            notificationDao.insertHistoryList(backup.notificationHistory)
        }

        return ImportResult(
            items = backup.items.size,
            itemHistory = backup.itemHistory.size,
            reminders = backup.reminders.size,
            notifications = backup.notificationHistory.size,
            categories = backup.categories.size,
            warnings = validated.warnings,
            durationMs = System.currentTimeMillis() - startedAt
        )
    }

    private fun readText(uri: Uri): String = try {
        context.contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: throw BackupImportException("Could not open the selected backup file.")
    } catch (error: BackupImportException) {
        throw error
    } catch (error: IOException) {
        throw BackupImportException("Could not read the selected backup file.")
    }
}
