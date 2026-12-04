package com.traceback.app.notifications

enum class ReminderAlertType {
    UPCOMING,
    DUE,
    OVERDUE;

    val displayLabel: String
        get() = when (this) {
            UPCOMING -> "Upcoming"
            DUE -> "Due"
            OVERDUE -> "Overdue"
        }

    companion object {
        fun from(value: String?): ReminderAlertType =
            entries.firstOrNull { it.name == value } ?: DUE
    }
}
