package com.workouttracker.core

import com.workouttracker.WORKOUT_TYPES
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class Entry(val type: String, val loggedAt: Long)

/** How often each workout was done in each of the last weeks, oldest week first. */
data class Weeks(val starts: List<LocalDate>, val counts: Map<String, List<Int>>) {
    fun total(week: Int): Int = counts.values.sumOf { it[week] }

    /** Weeks in a row with at least one workout. A week that has only just begun does not break the row. */
    val streak: Int
        get() {
            val done = starts.indices.map { total(it) > 0 }
            val upTo = if (done.last()) done else done.dropLast(1)
            return upTo.reversed().takeWhile { it }.size
        }
}

fun weeksOf(logs: List<Entry>, now: Long, zone: ZoneId, firstDay: DayOfWeek, howMany: Int = 8): Weeks {
    val thisWeek = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(firstDay))
    val starts = (howMany - 1 downTo 0).map { thisWeek.minusWeeks(it.toLong()) }
    val counts = WORKOUT_TYPES.associateWith { IntArray(howMany) }
    for (log in logs) {
        val day = Instant.ofEpochMilli(log.loggedAt).atZone(zone).toLocalDate()
        val week = ChronoUnit.DAYS.between(starts.first(), day).let { if (it < 0) -1 else (it / 7).toInt() }
        if (week in 0 until howMany) counts[log.type]?.let { it[week]++ }
    }
    return Weeks(starts, counts.mapValues { it.value.toList() })
}

/** Days between one time and the next on average, or null with fewer than two. */
fun usualGapDays(type: String, logs: List<Entry>): Double? {
    val times = logs.filter { it.type == type }.map { it.loggedAt }.sorted()
    if (times.size < 2) return null
    return (times.last() - times.first()).toDouble() / (times.size - 1) / TimeUtils.DAY
}
