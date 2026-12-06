package com.traceback.app.ui

import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemHistory
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemTimelineTest {

    private val item = Item(
        id = 1,
        name = "Passport",
        location = "Cabinet",
        description = "",
        createdAt = 100L,
        updatedAt = 400L
    )

    @Test
    fun noHistoryShowsOnlyTheAddedLocation() {
        val events = ItemTimeline.events(item, emptyList())

        assertEquals(1, events.size)
        assertEquals("Cabinet", events[0].location)
        assertEquals(LocationEvent.Kind.ADDED, events[0].kind)
        assertEquals(100L, events[0].timestamp)
    }

    @Test
    fun movesAreNewestFirstWithInitialAndCurrentNodes() {
        val history = listOf(
            ItemHistory(
                id = 1,
                itemId = 1,
                itemName = "Passport",
                oldLocation = "Drawer",
                newLocation = "Safe",
                changedAt = 200L
            ),
            ItemHistory(
                id = 2,
                itemId = 1,
                itemName = "Passport",
                oldLocation = "Safe",
                newLocation = "Cabinet",
                changedAt = 300L
            )
        )

        val events = ItemTimeline.events(item, history)

        assertEquals(4, events.size)
        assertEquals(LocationEvent.Kind.CURRENT, events[0].kind)
        assertEquals("Cabinet", events[0].location)
        assertEquals(400L, events[0].timestamp)

        assertEquals(LocationEvent.Kind.MOVE, events[1].kind)
        assertEquals("Safe", events[1].previousLocation)
        assertEquals("Cabinet", events[1].location)

        assertEquals(LocationEvent.Kind.MOVE, events[2].kind)
        assertEquals("Drawer", events[2].previousLocation)
        assertEquals("Safe", events[2].location)

        assertEquals(LocationEvent.Kind.ADDED, events[3].kind)
        assertEquals("Drawer", events[3].location)
        assertEquals(100L, events[3].timestamp)
    }

    @Test
    fun ignoresHistoryForOtherItems() {
        val history = listOf(
            ItemHistory(
                itemId = 2,
                itemName = "Other",
                oldLocation = "A",
                newLocation = "B",
                changedAt = 200L
            )
        )

        val events = ItemTimeline.events(item, history)

        assertEquals(1, events.size)
        assertEquals(LocationEvent.Kind.ADDED, events[0].kind)
    }
}
