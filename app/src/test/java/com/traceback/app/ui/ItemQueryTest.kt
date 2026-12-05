package com.traceback.app.ui

import com.traceback.app.data.entity.Category
import com.traceback.app.data.entity.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemQueryTest {

    private val keys = Category(id = 1, name = "Keys", icon = "key")
    private val docs = Category(id = 2, name = "Documents", icon = "document")

    private val items = listOf(
        Item(
            id = 1,
            name = "House Keys",
            location = "Kitchen",
            description = "Spare set",
            categoryId = 1,
            createdAt = 100,
            updatedAt = 300
        ),
        Item(
            id = 2,
            name = "Passport",
            location = "Safe",
            description = "Blue cover",
            categoryId = 2,
            createdAt = 200,
            updatedAt = 400
        ),
        Item(
            id = 3,
            name = "Umbrella",
            location = "Hallway",
            description = "Black",
            categoryId = null,
            createdAt = 300,
            updatedAt = 0
        )
    )

    private fun run(
        search: String = "",
        filter: CategoryFilter = CategoryFilter.All,
        sort: ItemSort = ItemSort.ADDED_NEWEST
    ) = ItemQuery.filterAndSort(items, listOf(keys, docs), search, filter, sort)

    @Test
    fun searchesAcrossAllFields() {
        assertEquals(listOf(1), run(search = "house").map { it.item.id })
        assertEquals(listOf(1), run(search = "kitchen").map { it.item.id })
        assertEquals(listOf(2), run(search = "blue").map { it.item.id })
        assertEquals(listOf(2), run(search = "documents").map { it.item.id })
    }

    @Test
    fun filtersByCategory() {
        assertEquals(
            listOf(1),
            run(filter = CategoryFilter.Category(1)).map { it.item.id }
        )
        assertEquals(
            listOf(3),
            run(filter = CategoryFilter.Uncategorized).map { it.item.id }
        )
    }

    @Test
    fun sortsByNameAndDates() {
        assertEquals(
            listOf(1, 2, 3),
            run(sort = ItemSort.NAME_ASC).map { it.item.id }
        )
        assertEquals(
            listOf(3, 2, 1),
            run(sort = ItemSort.ADDED_NEWEST).map { it.item.id }
        )
        assertEquals(
            listOf(2, 1, 3),
            run(sort = ItemSort.UPDATED_NEWEST).map { it.item.id }
        )
    }

    @Test
    fun groupsWithUncategorizedLast() {
        val groups = ItemQuery.group(run(sort = ItemSort.NAME_ASC))
        assertEquals(listOf("Documents", "Keys", null), groups.map { it.category?.name })
        assertTrue(groups.last().items.all { it.category == null })
    }
}
