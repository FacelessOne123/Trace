package com.traceback.app.ui

import com.traceback.app.data.entity.Category
import com.traceback.app.data.entity.Item

/** Sorting options offered on the Home screen. */
enum class ItemSort(val label: String, val shortLabel: String) {
    NAME_ASC("Name (A–Z)", "A–Z"),
    NAME_DESC("Name (Z–A)", "Z–A"),
    ADDED_NEWEST("Date added (newest)", "Newest"),
    ADDED_OLDEST("Date added (oldest)", "Oldest"),
    UPDATED_NEWEST("Last updated (newest)", "Updated ↓"),
    UPDATED_OLDEST("Last updated (oldest)", "Updated ↑")
}

/** Category filter selection on the Home screen. */
sealed interface CategoryFilter {
    data object All : CategoryFilter
    data object Uncategorized : CategoryFilter
    data class Category(val id: Int) : CategoryFilter
}

/** An item paired with its resolved category (null when uncategorized). */
data class ItemWithCategory(
    val item: Item,
    val category: Category?
)

/** A category group; [category] is null for uncategorized items. */
data class CategoryGroup(
    val category: Category?,
    val items: List<ItemWithCategory>
)

object ItemQuery {

    fun effectiveUpdated(item: Item): Long =
        if (item.updatedAt > 0) item.updatedAt else item.createdAt

    fun filterAndSort(
        items: List<Item>,
        categories: List<Category>,
        search: String,
        filter: CategoryFilter,
        sort: ItemSort
    ): List<ItemWithCategory> {
        val byId = categories.associateBy { it.id }
        val query = search.trim()

        return items
            .map { item ->
                ItemWithCategory(
                    item = item,
                    category = item.categoryId?.let(byId::get)
                )
            }
            .filter { entry ->
                when (filter) {
                    CategoryFilter.All -> true
                    CategoryFilter.Uncategorized ->
                        entry.item.categoryId == null || entry.category == null
                    is CategoryFilter.Category ->
                        entry.item.categoryId == filter.id
                }
            }
            .filter { entry ->
                query.isEmpty() ||
                    entry.item.name.contains(query, ignoreCase = true) ||
                    entry.item.location.contains(query, ignoreCase = true) ||
                    entry.item.description.contains(query, ignoreCase = true) ||
                    entry.category?.name?.contains(query, ignoreCase = true) == true
            }
            .sortedWith(comparator(sort))
    }

    fun group(entries: List<ItemWithCategory>): List<CategoryGroup> {
        val groups = LinkedHashMap<Int?, MutableList<ItemWithCategory>>()
        entries.forEach { entry ->
            groups.getOrPut(entry.category?.id) { mutableListOf() }.add(entry)
        }

        return groups.values
            .map { list -> CategoryGroup(category = list.first().category, items = list) }
            .sortedWith { a, b ->
                val aName = a.category?.name
                val bName = b.category?.name
                when {
                    aName == null && bName == null -> 0
                    aName == null -> 1
                    bName == null -> -1
                    else -> aName.compareTo(bName, ignoreCase = true)
                }
            }
    }

    private fun comparator(sort: ItemSort): Comparator<ItemWithCategory> = when (sort) {
        ItemSort.NAME_ASC ->
            compareBy(String.CASE_INSENSITIVE_ORDER) { it.item.name }
        ItemSort.NAME_DESC ->
            compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.item.name }
        ItemSort.ADDED_NEWEST ->
            compareByDescending<ItemWithCategory> { it.item.createdAt }
        ItemSort.ADDED_OLDEST ->
            compareBy<ItemWithCategory> { it.item.createdAt }
        ItemSort.UPDATED_NEWEST ->
            compareByDescending<ItemWithCategory> { effectiveUpdated(it.item) }
        ItemSort.UPDATED_OLDEST ->
            compareBy<ItemWithCategory> { effectiveUpdated(it.item) }
    }
}
