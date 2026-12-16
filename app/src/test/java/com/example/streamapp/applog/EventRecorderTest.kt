package com.example.streamapp.applog

import org.junit.Assert.*
import org.junit.Test

class EventRecorderTest {
    private val clock = FakeClock()
    private val queue = LogQueue()
    private val rec = EventRecorder(clock, Sanitizer("s"), queue)

    private fun drain(): List<LogQueue.Item> = generateSequence { queue.poll(1) }.toList()

    @Test fun infoAndDebugAreNotPersistedButKeptInMemory() {
        rec.log(Level.INFO, "T", "hello"); rec.log(Level.DEBUG, "T", "dbg")
        assertTrue(drain().isEmpty()); assertEquals(2, rec.recent().size)
    }

    @Test fun warnIsPersistedWithNormalPriority() {
        rec.log(Level.WARN, "T", "slow")
        val items = drain()
        assertEquals(1, items.size); assertEquals(LogQueue.NORMAL, items[0].priority)
    }

    @Test fun errorIsHighPriorityAndWritesRelatedEarlierEventsFirst() {
        rec.log(Level.INFO, "Home", "start", correlationId = "c1")
        rec.log(Level.INFO, "Other", "unrelated", correlationId = "c2")
        clock.advance(100)
        rec.log(Level.ERROR, "Home", "boom", throwable = RuntimeException("x"), correlationId = "c1")
        val lines = drain().map { it.line!! }
        assertEquals(2, lines.size)
        assertTrue(lines[0].contains("\"kind\":\"context\"") && lines[0].contains("start"))
        assertTrue(lines[1].contains("boom") && lines[1].contains("RuntimeException"))
        assertFalse(lines.any { it.contains("unrelated") })
    }

    @Test fun contextIsNotWrittenTwice() {
        rec.log(Level.INFO, "Home", "start", correlationId = "c1")
        rec.log(Level.ERROR, "Home", "boom1", correlationId = "c1")
        rec.log(Level.ERROR, "Home", "boom2", correlationId = "c1")
        val lines = drain().map { it.line!! }
        assertEquals(1, lines.count { it.contains("\"msg\":\"start\"") })
    }

    @Test fun relatedByTagWithoutCorrelationId() {
        rec.log(Level.INFO, "Http", "GET start")
        rec.log(Level.ERROR, "Http", "failed")
        assertEquals(2, drain().size)
    }

    @Test fun repeatedIdenticalErrorsAreAggregated() {
        repeat(5) { rec.log(Level.ERROR, "Home", "same failure", throwable = java.io.IOException("net")) }
        assertEquals(1, drain().size)
        clock.advance(11_000)
        rec.drainRepeats()
        val summary = drain().single().line!!
        assertTrue(summary.contains("\"kind\":\"repeat\"")); assertTrue(summary.contains("repeated 4 more times"))
    }

    @Test fun messagesAndFieldsAreSanitized() {
        rec.log(Level.WARN, "Http", "GET https://example.com/a?token=abc", mapOf("cookie" to "SID=1"))
        val line = drain().single().line!!
        assertFalse(line.contains("example.com")); assertFalse(line.contains("SID=1")); assertTrue(line.contains("url#"))
    }

    @Test fun callerThreadOnlyTouchesMemory() {
        // log() ফেরার সময় ফাইল নেই; শুধু queue ভরেছে
        rec.log(Level.ERROR, "T", "x")
        assertEquals(1, queue.size())
    }
}
