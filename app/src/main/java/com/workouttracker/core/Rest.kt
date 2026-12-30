package com.workouttracker.core

import com.workouttracker.OVERDUE_DAYS
import com.workouttracker.UNDO_MINUTES
import com.workouttracker.WORKOUT_TYPES
import com.workouttracker.restHours

enum class Rest { NEVER, JUST_LOGGED, RESTING, READY, OVERDUE }

fun restOf(type: String, loggedAt: Long?, now: Long): Rest {
    if (loggedAt == null) return Rest.NEVER
    val ago = now - loggedAt
    return when {
        ago < UNDO_MINUTES * TimeUtils.MINUTE -> Rest.JUST_LOGGED
        ago < restHours(type) * TimeUtils.HOUR -> Rest.RESTING
        ago < OVERDUE_DAYS * TimeUtils.DAY -> Rest.READY
        else -> Rest.OVERDUE
    }
}

/** 0 right after the workout, 1 when rested. */
fun restShare(type: String, loggedAt: Long, now: Long): Float =
    ((now - loggedAt).toFloat() / (restHours(type) * TimeUtils.HOUR)).coerceIn(0f, 1f)

/** The rested workout that has waited longest. One never done waits longest of all, but only once there is any log to compare with. */
fun nextUp(last: Map<String, Long>, now: Long): String? {
    if (last.isEmpty()) return null
    return WORKOUT_TYPES
        .filter { restOf(it, last[it], now) in setOf(Rest.NEVER, Rest.READY, Rest.OVERDUE) }
        .minByOrNull { last[it] ?: Long.MIN_VALUE }
}
