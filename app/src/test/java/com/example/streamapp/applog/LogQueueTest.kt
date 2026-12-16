package com.example.streamapp.applog

import org.junit.Assert.*
import org.junit.Test

class LogQueueTest {
    @Test fun highPriorityComesFirstThenFifo() {
        val q = LogQueue()
        q.offer(LogQueue.NORMAL, "n1"); q.offer(LogQueue.NORMAL, "n2"); q.offer(LogQueue.HIGH, "h1"); q.offer(LogQueue.HIGH, "h2")
        assertEquals(listOf("h1", "h2", "n1", "n2"), List(4) { q.poll(10)!!.line })
    }

    @Test fun offerNeverBlocksAndDropsNormalWhenFull() {
        val q = LogQueue(capacity = 2)
        assertTrue(q.offer(LogQueue.NORMAL, "a")); assertTrue(q.offer(LogQueue.NORMAL, "b"))
        assertFalse(q.offer(LogQueue.NORMAL, "c"))
        assertEquals(1, q.dropped())
    }

    @Test fun highIsAcceptedEvenWhenFull() {
        val q = LogQueue(capacity = 1)
        q.offer(LogQueue.NORMAL, "a")
        assertTrue(q.offer(LogQueue.HIGH, "err"))
        assertEquals("err", q.poll(10)!!.line)
    }

    @Test fun takeDroppedResetsCounter() {
        val q = LogQueue(capacity = 0)
        q.offer(LogQueue.NORMAL, "a"); q.offer(LogQueue.NORMAL, "b")
        assertEquals(2, q.takeDropped()); assertEquals(0, q.takeDropped())
    }

    @Test fun pollTimesOutWhenEmpty() = assertNull(LogQueue().poll(5))
}
