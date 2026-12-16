package com.example.streamapp.applog

import java.io.BufferedWriter
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStreamWriter

/** একটা ফাইলে লাইন যোগ করার সারফেস। টেস্টে নকল বসানো যায়। */
interface LineSink : Closeable {
    val length: Long
    fun append(line: String)
    fun flush()
}

class FileSink(file: File) : LineSink {
    private val out = BufferedWriter(OutputStreamWriter(FileOutputStream(file, true), Charsets.UTF_8))

    override var length: Long = file.length()
        private set

    override fun append(line: String) {
        out.write(line)
        out.write("\n")
        length += line.toByteArray(Charsets.UTF_8).size + 1
    }

    override fun flush() = out.flush()
    override fun close() = out.close()
}
