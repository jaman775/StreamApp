package com.example.streamapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.streamapp.playback.PlayerHub
import com.example.streamapp.playback.PlayerSurface
import com.example.streamapp.ui.theme.Muted

/**
 * ভিডিও মিনিমাইজ করলে বটম নেভের উপরে থাকা মিনি প্লেয়ার।
 * YouTube-এর ন্যূনতম এমবেড সাইজ নীতির কারণে ভিডিওটা ২০০dp চওড়া রাখা হয়েছে,
 * আর কন্ট্রোল ভিডিওর ডানে (ওভারলে নয়)।
 */
@Composable
fun MiniPlayer(onOpen: (String) -> Unit) {
    val id = PlayerHub.currentId ?: return
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF212121)).clickable { onOpen(id) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerSurface(Modifier.width(200.dp).height(113.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp)) {
            Text(
                PlayerHub.currentTitle.ifEmpty { "Playing…" },
                fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.White,
            )
            Text(PlayerHub.currentChannel, fontSize = 12.sp, color = Muted, maxLines = 1)
            Row {
                IconButton(onClick = { PlayerHub.togglePlay() }) {
                    Icon(if (PlayerHub.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play/Pause", tint = Color.White)
                }
                IconButton(onClick = { PlayerHub.close() }) { Icon(Icons.Outlined.Close, "Close", tint = Color.White) }
            }
        }
    }
}
