package com.example.streamapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.filled.Home
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.streamapp.data.Video
import com.example.streamapp.ui.theme.Brand
import com.example.streamapp.ui.theme.Muted

/** Thumbnail জায়গায় রঙিন placeholder। বাস্তব অ্যাপে Coil/Glide দিয়ে ইমেজ লোড করুন। */
@Composable
fun Thumb(seed: Long, modifier: Modifier = Modifier, duration: String? = null, round: Boolean = false) {
    Box(
        modifier
            .clip(RoundedCornerShape(if (round) 12.dp else 0.dp))
            .background(Color(seed)),
    ) {
        if (duration != null) {
            Text(
                duration,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}

/** YouTube থাম্বনেইল (Coil দিয়ে লোড)। */
@Composable
fun RemoteThumb(url: String, modifier: Modifier = Modifier, duration: String? = null, round: Boolean = false) {
    Box(modifier.clip(RoundedCornerShape(if (round) 12.dp else 0.dp)).background(Color(0xFF272727))) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (!duration.isNullOrEmpty()) {
            Text(
                duration,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
fun Avatar(size: Int = 36, color: Color = Color(0xFF455A64), modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 32.dp, height = 22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brand),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text("StreamApp", fontWeight = FontWeight.Bold, fontSize = 20.sp)
    }
}

@Composable
fun VideoCard(video: Video, onClick: () -> Unit, onMore: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(bottom = 16.dp)) {
        RemoteThumb(video.thumb, Modifier.fillMaxWidth().aspectRatio(16f / 9f), duration = video.duration)
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Avatar()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(video.title, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${video.channel}  ▷ ${video.views.removeSuffix(" views")}  ${video.age}",
                    fontSize = 12.sp,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onMore, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Outlined.MoreVert, null)
            }
        }
    }
}

@Composable
fun VideoRowSmall(video: Video, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RemoteThumb(video.thumb, Modifier.width(160.dp).aspectRatio(16f / 9f), duration = video.duration, round = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(video.title, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(video.channel, fontSize = 12.sp, color = Muted)
            Text("${video.views} • ${video.age}", fontSize = 12.sp, color = Muted)
        }
        Icon(Icons.Outlined.MoreVert, null, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp))
}

@Composable
fun IconRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: String? = null,
    onClick: () -> Unit = {},
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = Muted)
        }
        if (trailing != null) Text(trailing, color = Muted, fontSize = 14.sp)
        trailingContent?.invoke()
    }
}

/** Home ফিডের বড় কার্ড: থাম্বনেইল + নিচে গাঢ় ব্যাকগ্রাউন্ডে শিরোনাম, চ্যানেল, ভিউ ও অ্যাকশন আইকন। */
@Composable
fun FeedCard(video: Video, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(bottom = 10.dp)) {
        RemoteThumb(video.thumb, Modifier.fillMaxWidth().aspectRatio(16f / 9f), duration = video.duration)
        Column(
            Modifier.fillMaxWidth()
                .background(Color(0xFF1A1A1A), RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(video.title, fontSize = 18.sp, lineHeight = 26.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(38)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(video.channel, fontSize = 16.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("▷ ${video.views.removeSuffix(" views")}  ${video.age}", fontSize = 15.sp, color = Muted, maxLines = 1)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ThumbUp, null, modifier = Modifier.size(24.dp))
                    Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(24.dp))
                    Icon(Icons.Outlined.BookmarkBorder, null, modifier = Modifier.size(24.dp))
                    Icon(Icons.Outlined.MoreVert, null, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

/** স্ক্রিনশটের মতো: শুধু আইকন (লেবেল নেই), শেষেরটা প্রোফাইল ছবি। */
enum class Tab(val route: String) { Home("home"), Shorts("shorts"), Create("create"), You("you") }

@Composable
fun BottomBar(current: String, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
        Tab.values().forEach { tab ->
            val selected = current == tab.route || (tab == Tab.Home && current == "subs")
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(tab) },
                icon = {
                    when (tab) {
                        Tab.Home -> Icon(if (selected) Icons.Filled.Home else Icons.Outlined.Home, "Home", modifier = Modifier.size(30.dp))
                        Tab.Shorts -> Icon(Icons.Outlined.Movie, "Shorts", modifier = Modifier.size(30.dp))
                        Tab.Create -> Icon(Icons.Outlined.AddCircleOutline, "Create", modifier = Modifier.size(38.dp))
                        Tab.You -> Avatar(
                            32, Color(0xFF2E7D32),
                            Modifier.border(if (selected) 2.dp else 1.dp, Color.White, CircleShape),
                        )
                    }
                },
                colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
            )
        }
    }
}
