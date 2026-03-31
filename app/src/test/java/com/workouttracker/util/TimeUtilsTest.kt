package com.workouttracker.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeUtilsTest {

    private val now = 1_000_000_000L  // fixed reference time

    // --- formatWidget ---

    @Test fun `widget never logged returns dash`() {
        assertEquals("—", TimeUtils.formatWidget(null, now))
    }

    @Test fun `widget just tapped returns 0h`() {
        assertEquals("0h", TimeUtils.formatWidget(now, now))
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

    @Test fun `app less than 1 hour ago returns Just now`() {
        val loggedAt = now - 30 * 60 * 1000L  // 30 minutes ago
        assertEquals("Just now", TimeUtils.formatApp(loggedAt, now))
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
}
