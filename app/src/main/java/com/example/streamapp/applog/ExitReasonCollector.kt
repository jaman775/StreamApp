package com.example.streamapp.applog

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Android 11+ (API 30+): আগের রানের প্রসেস কেন বন্ধ হয়েছিল তা (ক্র্যাশ, native ক্র্যাশ, ANR, মেমরি কম ইত্যাদি)
 * সিস্টেমের ইতিহাস থেকে নিয়ে লগ করে। ANR/native ক্র্যাশে ট্রেসের প্রথম ~৪ KB রাখে।
 * প্রতিটি কারণ একবারই লগ হয় (সর্বশেষ দেখা timestamp সংরক্ষিত)। আলাদা থ্রেডে চলে, অ্যাপ চালু আটকায় না।
 */
class ExitReasonCollector(private val context: Context, private val logger: Logger) {

    fun collectAsync() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        Thread({ runCatching { collect() } }, "applog-exitreasons").apply { isDaemon = true; start() }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun collect() {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val prefs = context.getSharedPreferences("applog", Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_TS, 0L)

        val infos = am.getHistoricalProcessExitReasons(context.packageName, 0, 10)
            .filter { it.timestamp > last }
            .sortedBy { it.timestamp }

        for (info in infos) {
            val name = reasonName(info.reason) ?: continue // সাধারণ বন্ধ (ইউজার/নিজে) বাদ
            val fields = linkedMapOf(
                "reason" to name,
                "status" to info.status.toString(),
                "importance" to info.importance.toString(),
                "pssKb" to info.pss.toString(),
                "rssKb" to info.rss.toString(),
                "occurredAt" to info.timestamp.toString(),
                "description" to (info.description ?: ""),
            )
            if (info.reason == ApplicationExitInfo.REASON_ANR || info.reason == ApplicationExitInfo.REASON_CRASH_NATIVE) {
                readTrace(info)?.let { fields["trace"] = it }
            }
            val level = when (info.reason) {
                ApplicationExitInfo.REASON_CRASH,
                ApplicationExitInfo.REASON_CRASH_NATIVE,
                ApplicationExitInfo.REASON_ANR -> Level.ERROR
                else -> Level.WARN
            }
            logger.log(level, "ExitReason", "Previous process exit: $name", fields, null, null)
        }
        infos.maxOfOrNull { it.timestamp }?.let { prefs.edit().putLong(KEY_LAST_TS, it).apply() }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun readTrace(info: ApplicationExitInfo): String? = runCatching {
        info.traceInputStream?.use { stream ->
            val buf = ByteArray(4096)
            val n = stream.read(buf)
            if (n > 0) String(buf, 0, n, Charsets.UTF_8) else null
        }
    }.getOrNull()

    @RequiresApi(Build.VERSION_CODES.R)
    private fun reasonName(reason: Int): String? = when (reason) {
        ApplicationExitInfo.REASON_CRASH -> "CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
        ApplicationExitInfo.REASON_ANR -> "ANR"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
        else -> null
    }

    private companion object {
        const val KEY_LAST_TS = "last_exit_ts"
    }
}
