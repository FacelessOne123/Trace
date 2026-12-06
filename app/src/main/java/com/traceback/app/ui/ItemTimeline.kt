package com.traceback.app.ui

import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemHistory

/** A single node in an item's location timeline, newest first. */
data class LocationEvent(
    val location: String,
    val previousLocation: String? = null,
    val timestamp: Long,
    val kind: Kind
) {
    enum class Kind { ADDED, MOVE, CURRENT }
}

/** Builds the complete location timeline for an item from its history rows. */
object ItemTimeline {

    fun events(item: Item, history: List<ItemHistory>): List<LocationEvent> {
        val moves = history
            .filter { it.itemId == item.id }
            .sortedBy { it.changedAt }

        val currentTimestamp = maxOf(item.updatedAt, item.createdAt)

        if (moves.isEmpty()) {
            return listOf(
                LocationEvent(
                    location = item.location,
                    timestamp = item.createdAt,
                    kind = LocationEvent.Kind.ADDED
                )
            )
        }

        val events = mutableListOf<LocationEvent>()

        events += LocationEvent(
            location = item.location,
            timestamp = currentTimestamp,
            kind = LocationEvent.Kind.CURRENT
        )

        moves.asReversed().forEach { move ->
            events += LocationEvent(
                location = move.newLocation,
                previousLocation = move.oldLocation,
                timestamp = move.changedAt,
                kind = LocationEvent.Kind.MOVE
            )
        }

        events += LocationEvent(
            location = moves.first().oldLocation,
            timestamp = item.createdAt,
            kind = LocationEvent.Kind.ADDED
        )

        return events
    }
}
