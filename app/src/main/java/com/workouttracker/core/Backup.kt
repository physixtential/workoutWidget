package com.workouttracker.core

import com.workouttracker.WORKOUT_TYPES
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/** All workouts as a small table that any spreadsheet opens: workout,when */
object Backup {
    private const val HEAD = "workout,when"

    fun write(logs: List<Entry>, zone: ZoneId): String = buildString {
        append(HEAD).append('\n')
        for (log in logs.sortedBy { it.loggedAt }) {
            val time = Instant.ofEpochMilli(log.loggedAt).atZone(zone).truncatedTo(ChronoUnit.SECONDS)
            append(log.type).append(',').append(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(time)).append('\n')
        }
    }

    data class Read(val new: List<Entry>, val already: Int, val unreadable: Int)

    /** Lines that are already there (same workout, same second) are counted, not added again. */
    fun read(text: String, have: List<Entry>): Read {
        val seen = have.mapTo(HashSet()) { it.type to it.loggedAt / 1000 }
        val new = ArrayList<Entry>()
        var already = 0
        var unreadable = 0
        for (line in text.lineSequence().map { it.trim().trimStart('\uFEFF') }) {
            if (line.isEmpty() || line.equals(HEAD, ignoreCase = true)) continue
            val part = line.split(',', ';').map { it.trim().trim('"') }
            val type = WORKOUT_TYPES.firstOrNull { it.equals(part[0], ignoreCase = true) }
            val time = try {
                part.getOrNull(1)?.let { OffsetDateTime.parse(it).toInstant().toEpochMilli() }
            } catch (e: DateTimeParseException) {
                null
            }
            when {
                type == null || time == null -> unreadable++
                seen.add(type to time / 1000) -> new += Entry(type, time)
                else -> already++
            }
        }
        return Read(new, already, unreadable)
    }
}
