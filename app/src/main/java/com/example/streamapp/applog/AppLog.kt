package com.example.streamapp.applog

import android.app.Application
import android.os.Build
import java.io.File
import java.util.UUID

/**
 * অ্যাপজুড়ে লগিং-এর প্রবেশদ্বার। Application.onCreate()-এর শুরুতে AppLog.init(this)।
 * লগ ফাইল: <app files>/applog/applog-YYYYMMDD.jsonl
 * init-এর আগে বা টেস্টে ডাকলে কিছু হয় না (NoopLogger) বা install() দিয়ে নকল বসানো যায়।
 */
object AppLog {
    @Volatile private var impl: Logger = NoopLogger
    @Volatile private var system: LogSystem? = null

    fun log(
        level: Level, tag: String, message: String,
        fields: Map<String, String> = emptyMap(), throwable: Throwable? = null, correlationId: String? = null,
    ) = impl.log(level, tag, message, fields, throwable, correlationId)

    fun d(tag: String, msg: String, fields: Map<String, String> = emptyMap(), cid: String? = null) =
        log(Level.DEBUG, tag, msg, fields, null, cid)

    fun i(tag: String, msg: String, fields: Map<String, String> = emptyMap(), cid: String? = null) =
        log(Level.INFO, tag, msg, fields, null, cid)

    fun w(tag: String, msg: String, t: Throwable? = null, fields: Map<String, String> = emptyMap(), cid: String? = null) =
        log(Level.WARN, tag, msg, fields, t, cid)

    fun e(tag: String, msg: String, t: Throwable? = null, fields: Map<String, String> = emptyMap(), cid: String? = null) =
        log(Level.ERROR, tag, msg, fields, t, cid)

    /** টেস্টের জন্য: নকল Logger বসাও (শেষে NoopLogger ফেরাতে ভুলো না)। */
    fun install(logger: Logger) {
        impl = logger
    }

    /** ব্যাকগ্রাউন্ড থ্রেড ডিস্কে লেখা শেষ করা পর্যন্ত অপেক্ষা। */
    fun flush(timeoutMs: Long = 1500L) {
        system?.flushBlocking(timeoutMs)
    }

    @Synchronized
    fun init(app: Application) {
        if (system != null) return
        val prefs = app.getSharedPreferences("applog", Application.MODE_PRIVATE)
        // ইনস্টল-ভেদে আলাদা লবণ: হ্যাশ অন্য ডিভাইসের সঙ্গে মেলানো যায় না
        val salt = prefs.getString("salt", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("salt", it).apply() }

        val sys = LogSystem(File(app.filesDir, "applog"), sanitizer = Sanitizer(salt))
        sys.start()
        system = sys
        impl = sys

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(
            CrashHandler(sys, { ms -> sys.flushBlocking(ms) }, previous),
        )

        ExitReasonCollector(app, sys).collectAsync()

        i(
            "AppLog", "started",
            mapOf("sdk" to Build.VERSION.SDK_INT.toString(), "device" to "${Build.MANUFACTURER} ${Build.MODEL}"),
        )
    }
}
