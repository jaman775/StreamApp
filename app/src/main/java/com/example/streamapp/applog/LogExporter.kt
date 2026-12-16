package com.example.streamapp.applog

import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** লগ ফোল্ডারের সব .jsonl ফাইল ZIP করে। ব্যাকগ্রাউন্ড থ্রেডে ডাকতে হবে। */
object LogExporter {
    fun zip(dir: File, out: OutputStream): Int {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".jsonl") }.orEmpty().sortedBy { it.name }
        if (files.isEmpty()) throw IOException("কোনো লগ নেই")
        ZipOutputStream(out).use { zip ->
            for (file in files) {
                zip.putNextEntry(ZipEntry(file.name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        return files.size
    }
}
