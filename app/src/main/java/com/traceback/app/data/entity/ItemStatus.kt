package com.traceback.app.data.entity

import kotlinx.serialization.Serializable

@Serializable
enum class ItemStatus(val label: String) {
    AVAILABLE("Available"),
    BORROWED("Borrowed"),
    LOST("Lost"),
    STORED("Stored")
}
