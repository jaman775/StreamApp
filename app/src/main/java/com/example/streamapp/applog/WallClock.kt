package com.example.streamapp.applog

/** সময়ের উৎস। টেস্টে নকল ঘড়ি বসানো যায়। */
fun interface WallClock {
    fun now(): Long
}

object SystemWallClock : WallClock {
    override fun now(): Long = System.currentTimeMillis()
}
