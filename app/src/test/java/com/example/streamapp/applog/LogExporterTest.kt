package com.example.streamapp.applog

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipInputStream

class LogExporterTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun zipsOnlyLogFiles() {
        tmp.newFile("applog-20260101.jsonl").writeText("a\n")
        tmp.newFile("other.txt").writeText("x")
        val out = ByteArrayOutputStream()

        assertEquals(1, LogExporter.zip(tmp.root, out))

        ZipInputStream(out.toByteArray().inputStream()).use { zip ->
            assertEquals("applog-20260101.jsonl", zip.nextEntry?.name)
            assertEquals("a\n", zip.readBytes().decodeToString())
            assertEquals(null, zip.nextEntry)
        }
    }

    @Test(expected = IOException::class)
    fun emptyDirectoryFails() {
        LogExporter.zip(tmp.root, ByteArrayOutputStream())
    }
}
