package com.workouttracker.util

object TimeUtils {

    private const val MS_PER_HOUR = 3_600_000L

    /** Short format for widget cell: "0s", "45s", "5m", "3h", "4d", "—" */
    fun formatWidget(loggedAt: Long?, now: Long = System.currentTimeMillis()): String {
        if (loggedAt == null) return "—"
        val seconds = (now - loggedAt) / 1_000L
        return when {
            seconds < 60 -> "${seconds}s"
            seconds < 3_600 -> "${seconds / 60}m"
            seconds < 100 * 3_600 -> "${seconds / 3_600}h"
            else -> "${seconds / 86_400}d"
        }
    }

    /** Long format for app row: "Never", "Just now", "3 hours ago", "2 days ago" */
    fun formatApp(loggedAt: Long?, now: Long = System.currentTimeMillis()): String {
        if (loggedAt == null) return "Never"
        val hours = (now - loggedAt) / MS_PER_HOUR
        return if (hours < 24) {
            when (hours) {
                0L -> "Just now"
                1L -> "1 hour ago"
                else -> "$hours hours ago"
            }
        } else {
            val days = hours / 24
            if (days == 1L) "1 day ago" else "$days days ago"
        }
    }
}
