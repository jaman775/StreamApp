package com.example.streamapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.streamapp.data.YouTubeRepo
import com.example.streamapp.ui.components.AppLogo
import com.example.streamapp.ui.components.ErrorBox
import com.example.streamapp.ui.components.FeedCard
import com.example.streamapp.ui.components.LoadingBox
import com.example.streamapp.ui.components.UiState
import com.example.streamapp.ui.components.loadState

private enum class Feed(val label: String) {
    Home("Home"), Subs("Subs"), Music("Music"), Live("Live"), Podcasts("Podcasts"),
}

@Composable
fun HomeScreen(onOpenVideo: (String) -> Unit, onSearch: () -> Unit, onSubs: () -> Unit = {}) {
    var selected by remember { mutableStateOf(Feed.Home) }
    val state = loadState(selected) {
        when (selected) {
            Feed.Music -> YouTubeRepo.trending("10")
            Feed.Live -> YouTubeRepo.live()
            Feed.Podcasts -> YouTubeRepo.search("podcast")
            else -> YouTubeRepo.trending(null)
        }
    }

    Column(Modifier.fillMaxSize()) {
        // টপ বার: লোগো, নোটিফিকেশন, সার্চ
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppLogo(Modifier.weight(1f))
            IconButton(onClick = {}) { Icon(Icons.Outlined.Notifications, "Notifications", modifier = Modifier.size(28.dp)) }
            IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, "Search", modifier = Modifier.size(28.dp)) }
        }
        // চিপ: সাদামাটা টেক্সট, নির্বাচিতটা নরম পিল
        LazyRow(Modifier.padding(bottom = 10.dp), contentPadding = PaddingValues(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            item {
                IconButton(onClick = {}) { Icon(Icons.Outlined.Add, "Add", modifier = Modifier.size(28.dp)) }
            }
            items(Feed.values().toList()) { f ->
                val on = f == selected
                Box(
                    Modifier
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (on) Color(0xFF2A2626) else Color.Transparent)
                        .clickable { if (f == Feed.Subs) onSubs() else selected = f }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(f.label, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        when (val s = state) {
            UiState.Loading -> LoadingBox()
            is UiState.Error -> ErrorBox(s.message)
            is UiState.Data -> LazyColumn(Modifier.fillMaxSize()) {
                items(s.value) { v -> FeedCard(v, onClick = { onOpenVideo(v.id) }) }
            }
        }
    }
}
