package com.example.streamapp.data

import android.content.Context
import org.json.JSONArray

/** ডিভাইসে সংরক্ষিত ছোট তালিকা: দেখার হিস্টরি ও সার্চ হিস্টরি (লগইন ছাড়াই কাজ করে)। */
object LocalStore {
    const val WATCH = "watch_history"
    const val SEARCH = "search_history"

    private fun sp(ctx: Context) = ctx.getSharedPreferences("stream_store", Context.MODE_PRIVATE)

    fun list(ctx: Context, key: String): List<String> {
        val s = sp(ctx).getString(key, null) ?: return emptyList()
        return runCatching {
            val a = JSONArray(s)
            (0 until a.length()).map { a.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun push(ctx: Context, key: String, value: String, max: Int = 50) {
        val l = (listOf(value) + list(ctx, key).filter { it != value }).take(max)
        sp(ctx).edit().putString(key, JSONArray(l).toString()).apply()
    }
}
