package com.traceback.app.data.backup

/**
 * Raised when a selected backup file cannot be read, parsed or restored.
 * The message is safe to show to the user.
 */
class BackupImportException(message: String) : Exception(message)
