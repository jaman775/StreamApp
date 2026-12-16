package com.example.streamapp.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.streamapp.playback.PlayerHub
import com.example.streamapp.ui.components.IconRow
import com.example.streamapp.ui.theme.Muted

@Composable
fun PlaybackSettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
            Text("Playback", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        IconRow(
            Icons.Outlined.PictureInPictureAlt, "Picture-in-picture",
            subtitle = "Watch in a small floating window while using other apps",
            trailingContent = { Switch(PlayerHub.pipEnabled, { PlayerHub.setPip(ctx, it) }) },
        )
        Text(
            "ব্যাকগ্রাউন্ড প্লে: YouTube-এর এমবেড প্লেয়ার নীতিতে অ্যাপ আড়াল হলে ভিডিও চলতে পারে না, তাই এই অ্যাপে তা নেই।",
            color = Muted, fontSize = 13.sp, modifier = Modifier.padding(16.dp),
        )
    }
}
