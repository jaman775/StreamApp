package com.example.streamapp.playback

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/** শেয়ার করা WebView-টা এখানে বসায়। আগের জায়গা থেকে খুলে নতুন জায়গায় লাগানো হয়। */
@Composable
fun PlayerSurface(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = {
            val w = PlayerHub.webView(ctx)
            (w.parent as? ViewGroup)?.removeView(w)
            w
        },
    )
}

fun shareVideo(ctx: Context, id: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "https://youtu.be/$id")
    ctx.startActivity(Intent.createChooser(send, null))
}

fun openInYouTube(ctx: Context, id: String) {
    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$id")))
}
