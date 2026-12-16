package com.example.streamapp.applog

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RetentionPolicyTest {
    @get:Rule val tmp = TemporaryFolder()
    private val now = 1_700_000_000_000L
    private val day = 24L * 3600 * 1000

    private fun file(name: String, bytes: Int, age: Long): File =
        tmp.newFile(name).apply { writeBytes(ByteArray(bytes)); setLastModified(now - age) }

    @Test fun deletesFilesOlderThanThreeDays() {
        val old = file("a.jsonl", 10, 4 * day); val fresh = file("b.jsonl", 10, 1 * day)
        RetentionPolicy().apply(tmp.root, now)
        assertFalse(old.exists()); assertTrue(fresh.exists())
    }

    @Test fun enforcesTotalSizeOldestFirst() {
        val a = file("a.jsonl", 600, 2 * day); val b = file("b.jsonl", 600, 1 * day); val c = file("c.jsonl", 600, 0)
        RetentionPolicy(maxTotalBytes = 1300).apply(tmp.root, now)
        assertFalse(a.exists()); assertTrue(b.exists()); assertTrue(c.exists())
    }

    @Test fun protectedFileSurvivesEvenIfOldOrHuge() {
        val cur = file("cur.jsonl", 5000, 5 * day)
        RetentionPolicy(maxTotalBytes = 10).apply(tmp.root, now, protect = cur)
        assertTrue(cur.exists())
    }

    @Test fun ignoresNonJsonlFiles() {
        val other = file("x.txt", 10, 10 * day)
        RetentionPolicy().apply(tmp.root, now)
        assertTrue(other.exists())
    }

    @Test fun defaultsAre3DaysAnd20MB() {
        val big = file("big.jsonl", 21 * 1024 * 1024, 0)
        val small = file("small.jsonl", 10, 0).also { it.setLastModified(now + 1) }
        RetentionPolicy().apply(tmp.root, now)
        assertFalse(big.exists()); assertTrue(small.exists())
    }
}
