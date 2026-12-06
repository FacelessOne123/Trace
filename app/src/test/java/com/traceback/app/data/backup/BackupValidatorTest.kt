package com.traceback.app.data.backup

import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemStatus
import com.traceback.app.data.entity.Category
import com.traceback.app.data.entity.Reminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupValidatorTest {

    private fun sampleBackup() = TraceBackBackup(
        schemaVersion = 1,
        exportedAt = 1_000L,
        items = listOf(
            Item(id = 1, name = "Keys", location = "Desk", description = "")
        ),
        reminders = listOf(
            Reminder(id = 1, title = "Return keys", itemId = 1, reminderTime = 2_000L)
        )
    )

    @Test
    fun jsonRoundTripPreservesData() {
        val original = sampleBackup()
        val restored = TraceBackBackup.fromJson(original.toJson())
        assertEquals(original, restored)
    }

    @Test
    fun validBackupPasses() {
        val result = BackupValidator.validate(sampleBackup().toJson())
        assertTrue(result is BackupValidator.Result.Valid)
    }

    @Test
    fun missingRequiredRootKeyIsInvalid() {
        val result = BackupValidator.validate("""{"schemaVersion":1}""")
        assertTrue(result is BackupValidator.Result.Invalid)
    }

    @Test
    fun malformedJsonIsInvalid() {
        val result = BackupValidator.validate("not json")
        assertTrue(result is BackupValidator.Result.Invalid)
    }

    @Test
    fun unsupportedVersionIsInvalid() {
        val result = BackupValidator.validate(sampleBackup().copy(schemaVersion = 3).toJson())
        assertTrue(result is BackupValidator.Result.Invalid)
    }

    @Test
    fun duplicateIdsAreDeduplicatedKeepingLast() {
        val backup = sampleBackup().copy(
            items = listOf(
                Item(id = 1, name = "Old", location = "Desk", description = ""),
                Item(id = 1, name = "New", location = "Drawer", description = "")
            )
        )

        val result = BackupValidator.validate(backup.toJson())
        assertTrue(result is BackupValidator.Result.Valid)

        val valid = result as BackupValidator.Result.Valid
        assertEquals(1, valid.backup.items.size)
        assertEquals("New", valid.backup.items.first().name)
        assertTrue(valid.warnings.any { it.contains("duplicate item") })
    }

    @Test
    fun itemStatusRoundTripsAndValidates() {
        val backup = sampleBackup().copy(
            items = listOf(
                Item(
                    id = 1,
                    name = "Camera",
                    location = "Shelf",
                    description = "Lens cap inside bag",
                    status = ItemStatus.BORROWED
                )
            )
        )

        val restored = TraceBackBackup.fromJson(backup.toJson())
        assertEquals(ItemStatus.BORROWED, restored.items.first().status)

        val result = BackupValidator.validate(backup.toJson())
        assertTrue(result is BackupValidator.Result.Valid)
        assertEquals(
            ItemStatus.BORROWED,
            (result as BackupValidator.Result.Valid).backup.items.first().status
        )
    }

    @Test
    fun danglingItemReferenceProducesWarning() {
        val backup = sampleBackup().copy(
            reminders = listOf(
                Reminder(id = 1, title = "Orphan", itemId = 99, reminderTime = 2_000L)
            )
        )

        val result = BackupValidator.validate(backup.toJson())
        assertTrue(result is BackupValidator.Result.Valid)
        assertTrue(
            (result as BackupValidator.Result.Valid).warnings.any {
                it.contains("missing item")
            }
        )
    }

    @Test
    fun categoriesRoundTripAndValidate() {
        val backup = sampleBackup().copy(
            schemaVersion = 2,
            categories = listOf(Category(id = 1, name = "Keys", icon = "key")),
            items = listOf(
                Item(
                    id = 1,
                    name = "Keys",
                    location = "Desk",
                    description = "",
                    categoryId = 1
                )
            )
        )

        val result = BackupValidator.validate(backup.toJson())
        assertTrue(result is BackupValidator.Result.Valid)
        assertEquals(
            1,
            (result as BackupValidator.Result.Valid).backup.categories.size
        )
    }

    @Test
    fun danglingCategoryReferenceProducesWarning() {
        val backup = sampleBackup().copy(
            schemaVersion = 2,
            categories = emptyList(),
            items = listOf(
                Item(
                    id = 1,
                    name = "Keys",
                    location = "Desk",
                    description = "",
                    categoryId = 99
                )
            )
        )

        val result = BackupValidator.validate(backup.toJson())
        assertTrue(result is BackupValidator.Result.Valid)
        assertTrue(
            (result as BackupValidator.Result.Valid).warnings.any {
                it.contains("missing category")
            }
        )
    }
}
