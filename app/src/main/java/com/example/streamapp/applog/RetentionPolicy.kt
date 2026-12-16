package com.example.streamapp.applog

import java.io.File

/**
 * সংরক্ষণ নীতি: ৩ দিনের পুরনো .jsonl ফাইল মুছে যায়; তারপরও মোট আকার সীমা ছাড়ালে
 * সবচেয়ে পুরনো ফাইল থেকে মুছতে থাকে (মোট সর্বোচ্চ ২০ MB)।
 * `protect` দেওয়া ফাইল (এখন যেটায় লেখা হচ্ছে) কখনো মোছে না।
 */
class RetentionPolicy(
    private val maxAgeMs: Long = 3L * 24 * 60 * 60 * 1000,
    private val maxTotalBytes: Long = 20L * 1024 * 1024,
) {
    fun apply(dir: File, now: Long, protect: File? = null): List<File> {
        val all = dir.listFiles { f -> f.isFile && f.name.endsWith(".jsonl") }?.toList() ?: return emptyList()
        val deleted = mutableListOf<File>()

        for (f in all) {
            if (f != protect && now - f.lastModified() > maxAgeMs && f.delete()) deleted += f
        }

        val remaining = all.filter { it !in deleted }.sortedBy { it.lastModified() }
        var total = remaining.sumOf { it.length() }
        for (f in remaining) {
            if (total <= maxTotalBytes) break
            if (f == protect) continue
            val len = f.length()
            if (f.delete()) {
                total -= len
                deleted += f
            }
        }
        return deleted
    }
}
