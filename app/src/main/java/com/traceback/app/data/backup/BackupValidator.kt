package com.traceback.app.data.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Parses and validates a JSON backup before it is written to the database.
 *
 * Structural problems (broken JSON, missing root keys, unsupported schema) are
 * fatal, while recoverable issues (duplicate IDs, dangling references) are
 * returned as warnings after the backup has been de-duplicated.
 */
object BackupValidator {

    private val json = Json { ignoreUnknownKeys = true }

    private val requiredKeys = listOf(
        "schemaVersion",
        "exportedAt",
        "items",
        "itemHistory",
        "reminders",
        "notificationHistory"
    )

    sealed interface Result {
        data class Valid(
            val backup: TraceBackBackup,
            val warnings: List<String>
        ) : Result

        data class Invalid(val errors: List<String>) : Result
    }

    fun validate(text: String): Result {
        if (text.isBlank()) {
            return Result.Invalid(listOf("The selected file is empty."))
        }

        val root = try {
            json.parseToJsonElement(text)
        } catch (error: Exception) {
            return Result.Invalid(listOf("This file is not valid JSON."))
        }

        if (root !is JsonObject) {
            return Result.Invalid(listOf("This file is not a valid TraceBack backup."))
        }

        val missing = requiredKeys.filter { it !in root }
        if (missing.isNotEmpty()) {
            return Result.Invalid(
                listOf("Missing required fields: ${missing.joinToString(", ")}.")
            )
        }

        val parsed = try {
            TraceBackBackup.fromJson(text)
        } catch (error: Exception) {
            return Result.Invalid(listOf("This file is not a valid TraceBack backup."))
        }

        if (parsed.schemaVersion >= 2 && "categories" !in root) {
            return Result.Invalid(listOf("Missing required fields: categories."))
        }

        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (parsed.schemaVersion !in 1..TraceBackBackup.CURRENT_SCHEMA_VERSION) {
            errors += "Unsupported backup version ${parsed.schemaVersion}."
        }
        if (parsed.exportedAt <= 0) {
            errors += "The backup is missing a valid export time."
        }

        parsed.items.forEach { item ->
            if (item.id < 0) errors += "Item has an invalid id."
            if (item.name.isBlank()) errors += "An item is missing its name."
            if (item.location.isBlank()) errors += "An item is missing its location."
        }

        parsed.itemHistory.forEach { record ->
            if (record.id < 0) errors += "A history entry has an invalid id."
            if (record.itemName.isBlank()) errors += "A history entry is missing its item name."
        }

        parsed.reminders.forEach { reminder ->
            if (reminder.id < 0) errors += "A reminder has an invalid id."
            if (reminder.title.isBlank()) errors += "A reminder is missing its title."
        }

        parsed.notificationHistory.forEach { entry ->
            if (entry.id < 0) errors += "A notification entry has an invalid id."
            if (entry.reminderTitle.isBlank()) errors += "A notification is missing its reminder title."
            if (entry.type.isBlank()) errors += "A notification is missing its type."
        }

        parsed.categories.forEach { category ->
            if (category.id < 0) errors += "A category has an invalid id."
            if (category.name.isBlank()) errors += "A category is missing its name."
            if (category.icon.isBlank()) errors += "A category is missing its icon."
        }

        val categoryIds = parsed.categories.map { it.id }.toSet()
        parsed.items
            .filter { it.categoryId != null && it.categoryId !in categoryIds }
            .forEach {
                warnings += "Item \"${it.name}\" references a missing category."
            }

        val itemIds = parsed.items.map { it.id }.toSet()
        parsed.reminders
            .filter { it.itemId != null && it.itemId !in itemIds }
            .forEach {
                warnings += "Reminder \"${it.title}\" references a missing item."
            }

        val reminderIds = parsed.reminders.map { it.id }.toSet()
        parsed.notificationHistory
            .filter { it.reminderId !in reminderIds }
            .forEach {
                warnings += "Notification \"${it.reminderTitle}\" references a missing reminder."
            }

        val dedupedItems = dedupe(parsed.items) { it.id }
        val dedupedHistory = dedupe(parsed.itemHistory) { it.id }
        val dedupedReminders = dedupe(parsed.reminders) { it.id }
        val dedupedNotifications = dedupe(parsed.notificationHistory) { it.id }
        val dedupedCategories = dedupe(parsed.categories) { it.id }

        addDuplicateWarning(warnings, "item", parsed.items.size, dedupedItems.size)
        addDuplicateWarning(warnings, "history entry", parsed.itemHistory.size, dedupedHistory.size)
        addDuplicateWarning(warnings, "reminder", parsed.reminders.size, dedupedReminders.size)
        addDuplicateWarning(
            warnings,
            "notification",
            parsed.notificationHistory.size,
            dedupedNotifications.size
        )
        addDuplicateWarning(
            warnings,
            "category",
            parsed.categories.size,
            dedupedCategories.size
        )

        if (errors.isNotEmpty()) {
            return Result.Invalid(errors.distinct())
        }

        return Result.Valid(
            backup = parsed.copy(
                items = dedupedItems,
                itemHistory = dedupedHistory,
                reminders = dedupedReminders,
                notificationHistory = dedupedNotifications,
                categories = dedupedCategories
            ),
            warnings = warnings
        )
    }

    private fun <T> dedupe(list: List<T>, id: (T) -> Int): List<T> {
        val map = LinkedHashMap<Int, T>()
        list.forEach { map[id(it)] = it }
        return map.values.toList()
    }

    private fun addDuplicateWarning(
        warnings: MutableList<String>,
        label: String,
        original: Int,
        deduped: Int
    ) {
        val removed = original - deduped
        if (removed > 0) {
            warnings += "Removed $removed duplicate $label record(s)."
        }
    }
}
