package com.workouttracker.core

import com.workouttracker.WORKOUT_TYPES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CoreTest {
    private val zone = ZoneId.of("America/Los_Angeles")
    private fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()
    private val now = at("2026-12-25T18:00")          // a Friday
    private fun hoursAgo(h: Int) = now - h * TimeUtils.HOUR

    @Test fun `rest goes from just logged to overdue`() {
        assertEquals(Rest.NEVER, restOf("Chest", null, now))
        assertEquals(Rest.JUST_LOGGED, restOf("Chest", now, now))
        assertEquals(Rest.RESTING, restOf("Chest", hoursAgo(47), now))
        assertEquals(Rest.READY, restOf("Chest", hoursAgo(48), now))
        assertEquals(Rest.READY, restOf("Cardio", hoursAgo(24), now))
        assertEquals(Rest.OVERDUE, restOf("Chest", hoursAgo(7 * 24), now))
        assertEquals(.5f, restShare("Chest", hoursAgo(24), now), .001f)
        assertEquals(1f, restShare("Chest", hoursAgo(90), now), 0f)
    }

    @Test fun `next is the rested workout that waited longest`() {
        assertNull(nextUp(emptyMap(), now))
        assertEquals("Back", nextUp(mapOf("Chest" to hoursAgo(50)), now))                                       // the first one never done
        val all = WORKOUT_TYPES.associateWith { hoursAgo(60) } + mapOf("Legs" to hoursAgo(120), "Cardio" to hoursAgo(3))
        assertEquals("Legs", nextUp(all, now))
        assertNull(nextUp(WORKOUT_TYPES.associateWith { hoursAgo(5) }, now))
    }

    @Test fun `weeks count by the local calendar`() {
        val logs = listOf(
            Entry("Chest", at("2026-12-20T00:10")), Entry("Chest", at("2026-12-19T23:50")),                     // either side of Sunday midnight
            Entry("Legs", at("2026-12-25T07:00")), Entry("Legs", at("2026-11-01T01:30")), Entry("Legs", at("2026-10-31T23:59"))
        )
        val weeks = weeksOf(logs, now, zone, DayOfWeek.SUNDAY)
        assertEquals(LocalDate.of(2026, 12, 20), weeks.starts.last())
        assertEquals(LocalDate.of(2026, 11, 1), weeks.starts.first())
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 1, 1), weeks.counts["Chest"])
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 0, 1), weeks.counts["Legs"])                                      // clocks went back on 1 November; 31 October is outside
        assertEquals(2, weeks.streak)
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 0, 2), weeksOf(logs, now, zone, DayOfWeek.SATURDAY).counts["Chest"])
    }

    @Test fun `a week that has just begun does not end the streak`() {
        val logs = listOf(Entry("Arms", at("2026-12-16T10:00")), Entry("Arms", at("2026-12-09T10:00")))
        assertEquals(2, weeksOf(logs, at("2026-12-20T08:00"), zone, DayOfWeek.SUNDAY).streak)
        assertEquals(0, weeksOf(logs, at("2026-12-28T08:00"), zone, DayOfWeek.SUNDAY).streak)
    }

    @Test fun `usual gap is the mean of the gaps`() {
        assertNull(usualGapDays("Chest", listOf(Entry("Chest", now))))
        assertEquals(3.0, usualGapDays("Chest", listOf(0, 48, 144).map { Entry("Chest", hoursAgo(it)) } + Entry("Legs", 0))!!, 1e-9)
    }

    @Test fun `a saved copy loads back without doubling anything`() {
        val logs = listOf(Entry("Chest", at("2026-11-01T01:30")), Entry("Cardio", now + 345))
        val text = Backup.write(logs, zone)
        assertEquals("workout,when\nChest,2026-11-01T01:30:00-07:00\nCardio,2026-12-25T18:00:00-08:00\n", text)
        assertEquals(Backup.Read(emptyList(), already = 2, unreadable = 0), Backup.read(text, logs))
        assertEquals(listOf("Chest", "Cardio"), Backup.read(text, emptyList()).new.map { it.type })
        val messy = "\uFEFFWorkout,When\r\n\"legs\";2026-12-24T09:00:00Z\r\nSwimming,2026-12-24T09:00:00Z\r\nBack,yesterday\r\nBack\r\n"
        val read = Backup.read(messy, emptyList())
        assertEquals(listOf(Entry("Legs", at("2026-12-24T01:00"))), read.new)
        assertEquals(3, read.unreadable)
    }
}
