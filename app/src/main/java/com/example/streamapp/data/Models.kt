package com.example.streamapp.data

data class Video(
    val id: String,          // YouTube video ID
    val title: String,
    val channel: String,
    val views: String,
    val age: String,
    val duration: String,
    val thumb: String,       // থাম্বনেইল URL
)

data class VideoDetail(
    val video: Video,
    val description: String,
    val likes: String,
    val commentCount: String,
    val published: String,
)

data class Comment(val author: String, val age: String, val text: String, val likes: String)

/** Shorts স্ক্রিন এখনো UI-মাত্র (Data API-তে আলাদা Shorts তালিকা নেই)। */
data class Short(val id: Int, val caption: String, val channel: String, val likes: String, val colorSeed: Long)

object Sample {
    val shorts = listOf(
        Short(1, "ছোট ভিডিও #১", "@creator1", "12K", 0xFF00695C),
        Short(2, "Short clip #2", "@creator2", "1.5M", 0xFFAD1457),
        Short(3, "ছোট ভিডিও #৩", "@creator3", "340K", 0xFF283593),
    )
    val channels = listOf("Channel One", "Channel Two", "Channel Three", "Channel Four", "Channel Five", "Channel Six")
}
