package com.workouttracker.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeUtilsTest {

    private val now = 1_000_000_000L  // fixed reference time

    // --- formatWidget ---

    @Test fun `widget never logged says so`() {
        assertEquals("never", TimeUtils.formatWidget(null, now))
    }

    @Test fun `widget just tapped returns now`() {
        assertEquals("now", TimeUtils.formatWidget(now, now))
        assertEquals("now", TimeUtils.formatWidget(now - 599_000L, now))
    }

    @Test fun `widget within the hour returns less than 1h`() {
        assertEquals("<1h", TimeUtils.formatWidget(now - 600_000L, now))
        assertEquals("<1h", TimeUtils.formatWidget(now - 3_599_000L, now))
        assertEquals("1h", TimeUtils.formatWidget(now - 3_600_000L, now))
    }

    @Test fun `widget 48 hours ago returns 48h`() {
        val loggedAt = now - 48 * 3_600_000L
        assertEquals("48h", TimeUtils.formatWidget(loggedAt, now))
    }

    @Test fun `widget 99 hours ago returns 99h`() {
        val loggedAt = now - 99 * 3_600_000L
        assertEquals("99h", TimeUtils.formatWidget(loggedAt, now))
    }

    @Test fun `widget 100 hours ago returns 4d`() {
        val loggedAt = now - 100 * 3_600_000L
        assertEquals("4d", TimeUtils.formatWidget(loggedAt, now))
    }

    @Test fun `widget 240 hours ago returns 10d`() {
        val loggedAt = now - 240 * 3_600_000L
        assertEquals("10d", TimeUtils.formatWidget(loggedAt, now))
    }

    // --- formatApp ---

    @Test fun `app never logged returns Never`() {
        assertEquals("Never", TimeUtils.formatApp(null, now))
    }

    @Test fun `app within ten minutes returns Just now`() {
        assertEquals("Just now", TimeUtils.formatApp(now - 9 * 60_000L, now))
    }

    @Test fun `app 35 minutes ago counts minutes`() {
        assertEquals("35 minutes ago", TimeUtils.formatApp(now - 35 * 60_000L, now))
    }

    @Test fun `app 1 hour ago returns 1 hour ago`() {
        val loggedAt = now - 1 * 3_600_000L
        assertEquals("1 hour ago", TimeUtils.formatApp(loggedAt, now))
    }

    @Test fun `app 3 hours ago returns 3 hours ago`() {
        val loggedAt = now - 3 * 3_600_000L
        assertEquals("3 hours ago", TimeUtils.formatApp(loggedAt, now))
    }

    @Test fun `app exactly 24 hours ago returns 1 day ago`() {
        val loggedAt = now - 24 * 3_600_000L
        assertEquals("1 day ago", TimeUtils.formatApp(loggedAt, now))
    }

    @Test fun `app 25 hours ago returns 1 day ago`() {
        val loggedAt = now - 25 * 3_600_000L
        assertEquals("1 day ago", TimeUtils.formatApp(loggedAt, now))
    }

    @Test fun `app 48 hours ago returns 2 days ago`() {
        val loggedAt = now - 48 * 3_600_000L
        assertEquals("2 days ago", TimeUtils.formatApp(loggedAt, now))
    }

    // --- nextChange ---

    @Test fun `the text stays the same until nextChange and differs there`() {
        for (ago in listOf(0L, 5 * 60_000L, 600_000L, 3_000_000L, 3_600_000L, 40 * 3_600_000L + 7, 99 * 3_600_000L + 1, 100 * 3_600_000L, 200 * 3_600_000L)) {
            val at = now - ago
            val next = TimeUtils.nextChange(at, now)
            assertTrue(next > now)
            assertEquals(TimeUtils.formatWidget(at, now), TimeUtils.formatWidget(at, next - 1))
            if (ago < 99 * 3_600_000L || ago >= 100 * 3_600_000L) assertNotEquals(TimeUtils.formatWidget(at, now), TimeUtils.formatWidget(at, next))
        }
    }
}
