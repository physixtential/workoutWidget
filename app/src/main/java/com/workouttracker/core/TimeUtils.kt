package com.workouttracker.core

import com.workouttracker.UNDO_MINUTES

/** Every elapsed time shown anywhere comes from here. Nothing in this package knows about Android. */
object TimeUtils {

    const val MINUTE = 60_000L
    const val HOUR = 60 * MINUTE
    const val DAY = 24 * HOUR

    /** Short form for a widget cell: "never", "now", "<1h", "48h", "4d" */
    fun formatWidget(loggedAt: Long?, now: Long): String {
        if (loggedAt == null) return "never"
        val ago = now - loggedAt
        return when {
            ago < UNDO_MINUTES * MINUTE -> "now"
            ago < HOUR -> "<1h"
            ago < 100 * HOUR -> "${ago / HOUR}h"
            else -> "${ago / DAY}d"
        }
    }

    /** Long form for the app: "Never", "Just now", "35 minutes ago", "3 hours ago", "2 days ago" */
    fun formatApp(loggedAt: Long?, now: Long): String {
        if (loggedAt == null) return "Never"
        val ago = now - loggedAt
        fun n(count: Long, unit: String) = if (count == 1L) "1 $unit ago" else "$count ${unit}s ago"
        return when {
            ago < UNDO_MINUTES * MINUTE -> "Just now"
            ago < HOUR -> n(ago / MINUTE, "minute")
            ago < DAY -> n(ago / HOUR, "hour")
            else -> n(ago / DAY, "day")
        }
    }

    /** When formatWidget will next give something else, so the widget can sleep until then. */
    fun nextChange(loggedAt: Long, now: Long): Long {
        val ago = now - loggedAt
        return loggedAt + when {
            ago < 0 -> 0
            ago < UNDO_MINUTES * MINUTE -> UNDO_MINUTES * MINUTE
            ago < HOUR -> HOUR
            ago < 100 * HOUR -> (ago / HOUR + 1) * HOUR
            else -> (ago / DAY + 1) * DAY
        }
    }
}
