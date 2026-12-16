
package com.example.streamapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vrpano
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.streamapp.data.VideoDetail
import com.example.streamapp.data.YouTubeRepo
import com.example.streamapp.playback.PlayerHub
import com.example.streamapp.playback.PlayerSurface
import com.example.streamapp.playback.openInYouTube
import com.example.streamapp.playback.shareVideo
import com.example.streamapp.ui.components.Avatar
import com.example.streamapp.ui.components.ErrorBox
import com.example.streamapp.ui.components.IconRow
import com.example.streamapp.ui.components.LoadingBox
import com.example.streamapp.ui.components.RemoteThumb
import com.example.streamapp.ui.components.UiState
import com.example.streamapp.ui.components.VideoCard
import com.example.streamapp.ui.components.loadState
import com.example.streamapp.ui.theme.Muted
import com.example.streamapp.ui.watch.VideoPageState
import com.example.streamapp.ui.watch.VideoPageViewModel

private enum class Sheet {
    None, PlayerMenu, More, Comments, Description
}

private val SheetBg = Color(0xFF212121)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchScreen(
    videoId: String,
    onBack: () -> Unit,
    onOpenVideo: (String) -> Unit
) {
    val ctx = LocalContext.current

    val pageVm: VideoPageViewModel = viewModel(
        key = "vp-$videoId",
        factory = VideoPageViewModel.factory(videoId)
    )

    val pageState by pageVm.state.collectAsState()

    val detailState: UiState<VideoDetail> = when (val ps = pageState) {
        VideoPageState.Loading -> UiState.Loading
        is VideoPageState.Ready -> UiState.Data(ps.detail)
        is VideoPageState.Failed -> UiState.Error(ps.message)
    }

    val commentsState = loadState("c$videoId") {
        YouTubeRepo.comments(videoId)
    }

    val relatedState = loadState("related") {
        YouTubeRepo.trending(null)
    }

    var sheet by remember { mutableStateOf(Sheet.None) }

    LaunchedEffect(videoId) {
        PlayerHub.play(ctx, videoId)
        PlayerHub.miniVisible = false
        PlayerHub.recordWatched(ctx, videoId)
    }

    LaunchedEffect(detailState) {
        if (detailState is UiState.Data) {
            PlayerHub.setMeta(
                detailState.value.video.title,
                detailState.value.video.channel
            )
        }
    }

    DisposableEffect(Unit) {
        PlayerHub.onWatchScreen = true
        onDispose {
            PlayerHub.onWatchScreen = false
        }
    }

    val minimize = {
        PlayerHub.miniVisible = true
        onBack()
    }

    BackHandler {
        minimize()
    }

    val signInAction = {
        openInYouTube(ctx, videoId)
    }

    Column(Modifier.fillMaxSize()) {

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { minimize() }) {
                Icon(
                    Icons.Outlined.KeyboardArrowDown,
                    "Minimize",
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            IconButton(onClick = { sheet = Sheet.PlayerMenu }) {
                Icon(
                    Icons.Outlined.Settings,
                    "Settings",
                    modifier = Modifier.size(28.dp)
                )
            }

            IconButton(onClick = {
                PlayerHub.close()
                onBack()
            }) {
                Icon(
                    Icons.Outlined.Close,
                    "Close",
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        PlayerSurface(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        )

        LazyColumn(Modifier.fillMaxSize()) {

            PlayerHub.error?.let { code ->
                item {
                    Column(
                        Modifier.fillMaxWidth()
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF3A2020))
                            .padding(12.dp)
                    ) {
                        Text(errorText(code), fontSize = 14.sp)

                        Spacer(Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = { signInAction() }
                        ) {
                            Text("Open in YouTube")
                        }
                    }
                }
            }

            item {
                when (val d = detailState) {
                    UiState.Loading -> LoadingBox()

                    is UiState.Error -> ErrorBox(d.message)

                    is UiState.Data -> Column(
                        Modifier.clickable {
                            sheet = Sheet.Description
                        }.padding(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Text(
                            d.value.video.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium
                                    )
                                ) {
                                    append(d.value.video.channel)
                                }

                                append(
                                    "  ${d.value.likes} likes  " +
                                    "${d.value.video.views}  " +
                                    "${d.value.video.age}  "
                                )

                                withStyle(
                                    SpanStyle(
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium
                                    )
                                ) {
                                    append("more")
                                }
                            },
                            fontSize = 15.sp,
                            color = Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(40)

                    Spacer(Modifier.width(8.dp))

                    Box(
                        Modifier.clip(CircleShape)
                            .background(Color.White)
                            .clickable { signInAction() }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            "Subscribe",
                            color = Color.Black,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    IconButton(
                        onClick = { signInAction() },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Outlined.ThumbUp, "Like")
                    }

                    IconButton(
                        onClick = { signInAction() },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Outlined.ThumbDown, "Dislike")
                    }

                    IconButton(
                        onClick = { shareVideo(ctx, videoId) },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Outlined.Share, "Share")
                    }

                    IconButton(
                        onClick = { signInAction() },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, "Ask")
                    }

                    IconButton(
                        onClick = { sheet = Sheet.PlayerMenu },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Outlined.MoreVert, "More")
                    }
                }
            }

            item {
                Column(
                    Modifier.fillMaxWidth()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF272727))
                        .clickable { sheet = Sheet.Comments }
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val count = (detailState as? UiState.Data)
                            ?.value?.commentCount ?: ""

                        Text(
                            "Comments",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(count, fontSize = 16.sp, color = Muted)

                        Spacer(Modifier.weight(1f))

                        Box(
                            Modifier.size(width = 18.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )

                        Spacer(Modifier.width(4.dp))

                        Box(
                            Modifier.size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF666666))
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    when (val c = commentsState) {
                        UiState.Loading ->
                            Text("Loading…", color = Muted, fontSize = 14.sp)

                        is UiState.Error ->
                            Text(
                                c.message,
                                color = Muted,
                                fontSize = 14.sp,
                                maxLines = 2
                            )

                        is UiState.Data ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(28)

                                Spacer(Modifier.width(12.dp))

                                Text(
                                    c.value.firstOrNull()?.text ?: "No comments",
                                    fontSize = 15.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                    }
                }
            }

            val rel = relatedState

            if (rel is UiState.Data) {
                items(rel.value.filter { it.id != videoId }) { v ->
                    VideoCard(v, onClick = {
                        onOpenVideo(v.id)
                    })
                }
            }
        }
    }

    if (sheet != Sheet.None) {
        val tall = sheet == Sheet.Comments ||
            sheet == Sheet.Description

        val state = rememberModalBottomSheetState(
            skipPartiallyExpanded = tall
        )

        ModalBottomSheet(
            onDismissRequest = { sheet = Sheet.None },
            sheetState = state,
            containerColor = SheetBg
        ) {
            when (sheet) {
                Sheet.PlayerMenu ->
                    PlayerMenuSheet(onMore = {
                        sheet = Sheet.More
                    })

                Sheet.More -> MoreSheet()

                Sheet.Comments ->
                    CommentsSheet(videoId) {
                        sheet = Sheet.None
                    }

                Sheet.Description ->
                    (detailState as? UiState.Data)?.value?.let {
                        DescriptionSheet(it, videoId) {
                            sheet = Sheet.None
                        }
                    }

                Sheet.None -> {}
            }
        }
    }
}

private fun errorText(code: Int) = when (code) {
    101, 150 ->
        "এই ভিডিওর মালিক এমবেড প্লেয়ারে চালানোর অনুমতি দেননি."

    100 ->
        "ভিডিওটি পাওয়া যায়নি বা প্রাইভেট."

    152, 153 ->
        "প্লেয়ার কনফিগারেশন ত্রুটি (কোড $code)। PlayerHub-এর ORIGIN বদলে দেখুন."

    else ->
        "ভিডিও চালানো যায়নি (কোড $code)."
}

@Composable
private fun PlayerMenuSheet(onMore: () -> Unit) {
    val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    var speed by remember { mutableStateOf(1f) }

    Column(Modifier.padding(bottom = 24.dp)) {

        IconRow(
            Icons.Outlined.Tune,
            "Quality",
            trailing = "Auto",
            trailingContent = {
                Icon(Icons.Outlined.ChevronRight, null)
            }
        )

        IconRow(
            Icons.Outlined.Speed,
            "Playback speed",
            trailing = "${speed}x",
            onClick = {
                speed = speeds[
                    (speeds.indexOf(speed) + 1).mod(speeds.size)
                ]
                PlayerHub.setSpeed(speed)
            },
            trailingContent = {
                Icon(Icons.Outlined.ChevronRight, null)
            }
        )

        IconRow(Icons.Outlined.ClosedCaption, "Captions")

        IconRow(
            Icons.Outlined.Person,
            "Audio Track",
            trailing = "Original",
            trailingContent = {
                Icon(Icons.Outlined.ChevronRight, null)
            }
        )

        IconRow(Icons.Outlined.Lock, "Lock screen")

        IconRow(
            Icons.Outlined.Headphones,
            "On-the-go",
            subtitle = "Premium"
        )

        IconRow(
            Icons.Outlined.Settings,
            "More",
            onClick = onMore,
            trailingContent = {
                Icon(Icons.Outlined.ChevronRight, null)
            }
        )
    }
}

@Composable
private fun MoreSheet() {
    val ctx = LocalContext.current

    var ambient by remember { mutableStateOf(true) }
    var stable by remember { mutableStateOf(true) }

    val sleepOptions = listOf(0, 15, 30, 60)

    Column(Modifier.padding(bottom = 24.dp)) {

        IconRow(
            Icons.Outlined.Loop,
            "Loop video",
            trailingContent = {
                Switch(PlayerHub.loop, {
                    PlayerHub.loop = it
                })
            }
        )

        IconRow(
            Icons.Outlined.BrightnessMedium,
            "Ambient mode",
            trailingContent = {
                Switch(ambient, { ambient = it })
            }
        )

        IconRow(
            Icons.Outlined.GraphicEq,
            "Stable volume",
            trailingContent = {
                Switch(stable, { stable = it })
            }
        )

        IconRow(
            Icons.Outlined.Bedtime,
            "Sleep timer",
            trailing = if (PlayerHub.sleepMinutes == 0)
                "Off"
            else
                "${PlayerHub.sleepMinutes} min",
            onClick = {
                PlayerHub.setSleep(
                    sleepOptions[
                        (sleepOptions.indexOf(PlayerHub.sleepMinutes) + 1)
                            .mod(sleepOptions.size)
                    ]
                )
            },
            trailingContent = {
                Icon(Icons.Outlined.ChevronRight, null)
            }
        )

        IconRow(Icons.Outlined.Vrpano, "Watch in VR")

        Box(
            Modifier.fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF3A3A3A))
        )

        IconRow(Icons.Outlined.HelpOutline, "Help & feedback")

        IconRow(
            Icons.Outlined.PictureInPictureAlt,
            "Picture-in-picture",
            trailingContent = {
                Switch(PlayerHub.pipEnabled, {
                    PlayerHub.setPip(ctx, it)
                })
            }
        )
    }
}

@Composable
private fun CommentsSheet(
    videoId: String,
    onClose: () -> Unit
) {
    var tab by remember { mutableStateOf(0) }

    val state = loadState("cs$videoId$tab") {
        YouTubeRepo.comments(
            videoId,
            if (tab == 0) "relevance" else "time"
        )
    }

    Column(Modifier.fillMaxWidth().height(560.dp)) {

        Row(
            Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Comments",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = {}) {
                Icon(Icons.Outlined.Info, "Info")
            }

            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, "Close")
            }
        }

        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Top", "Newest").forEachIndexed { i, t ->
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp))
                        .background(
                            if (tab == i) Color.White
                            else Color(0xFF3A3A3A)
                        )
                        .clickable { tab = i }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(
                        t,
                        color = if (tab == i) Color.Black else Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Text(
            "Remember to keep comments respectful by following the YouTube Community Guidelines.",
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
                .background(Color(0xFF2D2D2D))
                .padding(16.dp)
        )

        when (val s = state) {
            UiState.Loading -> LoadingBox()

            is UiState.Error -> ErrorBox(s.message)

            is UiState.Data ->
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    items(s.value) { c ->
                        Row(verticalAlignment = Alignment.Top) {

                            Avatar(40)

                            Spacer(Modifier.width(12.dp))

                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${c.author} • ${c.age}",
                                    fontSize = 14.sp,
                                    color = Muted
                                )

                                Text(c.text, fontSize = 16.sp)

                                Spacer(Modifier.height(8.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.ThumbUp,
                                            null,
                                            modifier = Modifier.size(20.dp)
                                        )

                                        Spacer(Modifier.width(6.dp))

                                        Text(c.likes, fontSize = 14.sp)
                                    }

                                    Icon(
                                        Icons.Outlined.ThumbDown,
                                        null,
                                        modifier = Modifier.size(20.dp)
                                    )

                                    Icon(
                                        Icons.Outlined.ChatBubbleOutline,
                                        null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Icon(
                                Icons.Outlined.MoreVert,
                                null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
        }
    }
}

private data class Chapter(
    val sec: Int,
    val time: String,
    val title: String
)

private fun parseChapters(desc: String): List<Chapter> {
    val re = Regex(
        """^\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{2})\s+[-–—]?\s*(.+)$""",
        RegexOption.MULTILINE
    )

    val list = re.findAll(desc).map { m ->
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val mi = m.groupValues[2].toInt()
        val s = m.groupValues[3].toInt()

        val label = if (h > 0) {
            "%d:%02d:%02d".format(h, mi, s)
        } else {
            "%d:%02d".format(mi, s)
        }

        Chapter(
            h * 3600 + mi * 60 + s,
            label,
            m.groupValues[4].trim()
        )
    }.toList()

    return if (list.size >= 3 && list.first().sec == 0)
        list
    else
        emptyList()
}

@Composable
private fun DescriptionSheet(
    d: VideoDetail,
    videoId: String,
    onClose: () -> Unit
) {
    val ctx = LocalContext.current

    var expanded by remember { mutableStateOf(false) }

    val chapters = remember(d) {
        parseChapters(d.description)
    }

    Column(
        Modifier.fillMaxWidth()
            .height(620.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {

        Row(verticalAlignment = Alignment.Top) {
            Text(
                d.video.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(top = 8.dp)
            )

            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, "Close")
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Stat(d.likes, "Likes")
            Stat(d.video.views.removeSuffix(" views"), "Views")
            Stat(d.published, "Published")
        }

        Spacer(Modifier.height(8.dp))

        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF3A3020))
                .padding(16.dp)
        ) {
            SelectionContainer {
                Text(
                    d.description.ifBlank { "No description." },
                    fontSize = 16.sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 5,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!expanded) {
                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("See more")
                }
            }
        }

        SectionTitle(
            "Search inside this video",
            "Shop for products, translate text, and more"
        )

        OutlinedButton(
            onClick = {},
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.CenterFocusStrong, null)
            Spacer(Modifier.width(8.dp))
            Text("Google Lens")
        }

        if (chapters.isNotEmpty()) {
            SectionTitle("Chapters", null)

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(chapters) { ch ->
                    Column(
                        Modifier.width(150.dp).clickable {
                            PlayerHub.seekTo(ch.sec)
                            onClose()
                        }
                    ) {
                        RemoteThumb(
                            d.video.thumb,
                            Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                            round = true
                        )

                        Text(
                            ch.time,
                            fontSize = 13.sp,
                            color = Muted,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Text(
                            ch.title,
                            fontSize = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        SectionTitle(
            "Transcript",
            "Follow along using the transcript."
        )

        OutlinedButton(
            onClick = {},
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Show transcript")
        }

        Spacer(Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(44)

            Spacer(Modifier.width(12.dp))

            Text(
                d.video.channel,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f)
            )

            Box(
                Modifier.clip(CircleShape)
                    .background(Color(0xFF3A3A3A))
                    .clickable {
                        openInYouTube(ctx, videoId)
                    }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text("Subscribe", fontSize = 15.sp)
            }
        }

        SectionTitle("Video details", null)

        DetailRow("Date", d.published)
        DetailRow("Views", d.video.views.removeSuffix(" views"))
        DetailRow("Likes", d.likes)
        DetailRow("Comments", d.commentCount)

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF3A3A3A))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.AutoAwesome, null)
            Spacer(Modifier.width(12.dp))
            Text("Summarize the video")
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionTitle(
    t: String,
    sub: String?
) {
    Column(Modifier.padding(top = 24.dp, bottom = 12.dp)) {
        Text(
            t,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        if (sub != null) {
            Text(sub, fontSize = 14.sp, color = Muted)
        }
    }
}

@Composable
private fun Stat(
    big: String,
    small: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            big,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            small,
            fontSize = 13.sp,
            color = Muted
        )
    }
}

@Composable
private fun DetailRow(
    k: String,
    v: String
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp)
    ) {
        Text(
            k,
            modifier = Modifier.weight(1f),
            color = Muted
        )

        Text(v)
    }
}
