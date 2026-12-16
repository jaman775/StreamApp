package com.example.streamapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.streamapp.data.LocalStore
import com.example.streamapp.data.Video
import com.example.streamapp.data.YouTubeRepo
import com.example.streamapp.ui.components.Avatar
import com.example.streamapp.ui.components.ErrorBox
import com.example.streamapp.ui.components.LoadingBox
import com.example.streamapp.ui.components.RemoteThumb
import com.example.streamapp.ui.components.UiState
import com.example.streamapp.ui.components.VideoRowSmall
import com.example.streamapp.ui.components.loadState
import com.example.streamapp.ui.theme.Muted

// ───────────────────────── You / Library ─────────────────────────
@Composable
fun YouScreen(onHistory: () -> Unit, onSettings: () -> Unit, onAccount: () -> Unit, onOpenVideo: (String) -> Unit, onSearch: () -> Unit) {
    val ctx = LocalContext.current
    val ids = remember { LocalStore.list(ctx, LocalStore.WATCH).take(10) }
    val history = loadState(ids) { YouTubeRepo.videosByIds(ids) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable(onClick = onAccount).padding(horizontal = 16.dp, vertical = 8.dp),
            ) { Text("Accounts ⌄", fontSize = 14.sp) }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {}) { Icon(Icons.Outlined.Notifications, null) }
            IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, null) }
            IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, null) }
        }
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(72, Color(0xFF2E7D32))
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Your Name", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("@yourhandle", color = Muted)
            }
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("View channel", Modifier.weight(1f), filled = true, onClick = onAccount)
            PillButton("Get Premium", Modifier.weight(1f), filled = false, onClick = {})
        }
        Text("History", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onHistory).padding(16.dp))
        when (val s = history) {
            UiState.Loading -> LoadingBox()
            is UiState.Error -> ErrorBox(s.message)
            is UiState.Data ->
                if (s.value.isEmpty()) Text("এখনো কোনো ভিডিও দেখা হয়নি", color = Muted, modifier = Modifier.padding(horizontal = 16.dp))
                else LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(s.value) { v ->
                        Column(Modifier.width(160.dp).clickable { onOpenVideo(v.id) }) {
                            RemoteThumb(v.thumb, Modifier.fillMaxWidth().height(90.dp), duration = v.duration, round = true)
                            Text(v.title, fontSize = 13.sp, maxLines = 2)
                            Text(v.channel, fontSize = 12.sp, color = Muted)
                        }
                    }
                }
        }
        // নিচের Library আইটেমগুলো লগইন (OAuth) লাগে, তাই এখন শুধু ডিজাইন
        Text("Library", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        LibraryRow("Watch later", "Private", 0xFF455A64, Icons.Outlined.WatchLater)
        LibraryRow("Downloads", null, 0xFF6D4C41, Icons.Outlined.Download)
        LibraryRow("Liked videos", "Private", 0xFF7B1FA2, Icons.Outlined.ThumbUp)
        LibraryRow("Saved Shorts", "Private", 0xFF00695C, Icons.Outlined.Movie)
        LibraryRow("Your videos", null, 0xFFB35C00, Icons.Outlined.PlayArrow)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PillButton(text: String, modifier: Modifier, filled: Boolean, onClick: () -> Unit) {
    Box(
        modifier.clip(CircleShape)
            .background(if (filled) Color(0xFFE8F5C8) else MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (filled) Color.Black else MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Medium) }
}

@Composable
private fun LibraryRow(title: String, sub: String?, seed: Long, icon: ImageVector) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 134.dp, height = 76.dp).clip(RoundedCornerShape(12.dp)).background(Color(seed)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp)
            if (sub != null) Text(sub, fontSize = 13.sp, color = Muted)
        }
        Icon(Icons.Outlined.MoreVert, null)
    }
}

// ───────────────────────── History (ডিভাইসে সংরক্ষিত) ─────────────────────────
@Composable
fun HistoryScreen(onBack: () -> Unit, onOpenVideo: (String) -> Unit) {
    val ctx = LocalContext.current
    val ids = remember { LocalStore.list(ctx, LocalStore.WATCH) }
    var query by remember { mutableStateOf("") }
    val state = loadState(ids) { YouTubeRepo.videosByIds(ids) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
            }
            Text("History", fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
            Row(
                Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, null, tint = Muted)
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(Color.White),
                    decorationBox = { inner -> if (query.isEmpty()) Text("Search watch history", color = Muted); inner() },
                )
            }
        }
        val s = state
        when (s) {
            UiState.Loading -> item { LoadingBox() }
            is UiState.Error -> item { ErrorBox(s.message) }
            is UiState.Data -> {
                val shown: List<Video> = s.value.filter { it.title.contains(query, ignoreCase = true) }
                if (shown.isEmpty()) item { ErrorBox("কিছু নেই") }
                items(shown) { v -> VideoRowSmall(v, onClick = { onOpenVideo(v.id) }) }
            }
        }
    }
}

// ───────────────────────── Search (YouTube Data API) ─────────────────────────
@Composable
fun SearchScreen(onBack: () -> Unit, onOpenVideo: (String) -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(LocalStore.list(ctx, LocalStore.SEARCH)) }
    val results = loadState(submitted) { if (submitted.isBlank()) emptyList<Video>() else YouTubeRepo.search(submitted) }

    fun submit(q: String) {
        val t = q.trim()
        if (t.isEmpty()) return
        query = t
        submitted = t
        LocalStore.push(ctx, LocalStore.SEARCH, t, 20)
        history = LocalStore.list(ctx, LocalStore.SEARCH)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
            BasicTextField(
                value = query,
                onValueChange = { query = it; if (it.isEmpty()) submitted = "" },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit(query) }),
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 16.dp, vertical = 12.dp),
                decorationBox = { inner -> if (query.isEmpty()) Text("Search YouTube", color = Muted, fontSize = 16.sp); inner() },
            )
            IconButton(onClick = {}) { Icon(Icons.Outlined.Mic, "Voice") }
        }
        if (submitted.isBlank()) {
            LazyColumn {
                items(history) { q ->
                    Row(Modifier.fillMaxWidth().clickable { submit(q) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.History, null)
                        Spacer(Modifier.width(20.dp))
                        Text(q, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.NorthWest, null)
                    }
                }
            }
        } else {
            when (val r = results) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> ErrorBox(r.message)
                is UiState.Data -> LazyColumn { items(r.value) { v -> VideoRowSmall(v, onClick = { onOpenVideo(v.id) }) } }
            }
        }
    }
}
