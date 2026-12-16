package com.example.streamapp.applog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentBufferTest {
    private fun ev(id: Long, ts: Long, msg: String = "m") = LogEvent(id, ts, Level.INFO, "T", msg)

    @Test fun dropsEventsOlderThan30Seconds() {
        val c = FakeClock(); val b = RecentBuffer(c)
        b.add(ev(1, c.t)); c.advance(31_000); b.add(ev(2, c.t))
        assertEquals(listOf(2L), b.snapshot().map { it.id })
    }

    @Test fun keepsEventsInsideWindow() {
        val c = FakeClock(); val b = RecentBuffer(c)
        b.add(ev(1, c.t)); c.advance(29_000)
        assertEquals(1, b.snapshot().size)
    }

    @Test fun capsAt1000Events() {
        val c = FakeClock(); val b = RecentBuffer(c)
        for (i in 1..1200) b.add(ev(i.toLong(), c.t))
        val s = b.snapshot()
        assertEquals(1000, s.size); assertEquals(201L, s.first().id); assertEquals(1200L, s.last().id)
    }

    @Test fun capsAtByteLimit() {
        val c = FakeClock(); val b = RecentBuffer(c, maxBytes = 10_000)
        val big = "x".repeat(1000)
        for (i in 1..50) b.add(ev(i.toLong(), c.t, big))
        assertTrue(b.totalBytes() <= 10_000)
        assertEquals(50L, b.snapshot().last().id)
    }

    @Test fun defaultByteLimitIs2MB() {
        val c = FakeClock(); val b = RecentBuffer(c)
        val big = "x".repeat(100_000)
        for (i in 1..40) b.add(ev(i.toLong(), c.t, big))
        assertTrue(b.totalBytes() <= 2L * 1024 * 1024)
    }
}
