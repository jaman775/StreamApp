package com.example.streamapp

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.streamapp.playback.PlayerHub
import com.example.streamapp.ui.nav.AppNav
import com.example.streamapp.ui.theme.StreamTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** PiP উইন্ডোর বোতাম (Rewind / Play-Pause / Forward) এখানে আসে। */
    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.getStringExtra("cmd")) {
                "toggle" -> PlayerHub.togglePlay()
                "back" -> PlayerHub.seekBy(-10)
                "fwd" -> PlayerHub.seekBy(10)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlayerHub.loadPrefs(this)
        PlayerHub.webView(this) // প্লেয়ার আগে থেকেই তৈরি রাখি

        ContextCompat.registerReceiver(
            this, pipReceiver, IntentFilter(ACTION_PIP), ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        // স্টেট বদলালে PiP প্যারামস (auto-enter ও বোতামের আইকন) আপডেট
        lifecycleScope.launch {
            snapshotFlow { listOf(PlayerHub.onWatchScreen, PlayerHub.isPlaying, PlayerHub.pipEnabled) }
                .collect { updatePipParams() }
        }

        setContent { StreamTheme { AppNav() } }
    }

    // ───────────── PiP ─────────────

    private fun canEnterPip() =
        Build.VERSION.SDK_INT >= 26 &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            PlayerHub.pipEnabled && PlayerHub.onWatchScreen && PlayerHub.isPlaying

    private fun pipAction(cmd: String, iconRes: Int, title: String, code: Int): RemoteAction {
        val pi = PendingIntent.getBroadcast(
            this, code,
            Intent(ACTION_PIP).setPackage(packageName).putExtra("cmd", cmd),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return RemoteAction(Icon.createWithResource(this, iconRes), title, title, pi)
    }

    private fun buildPipParams(): PictureInPictureParams {
        val playIcon = if (PlayerHub.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val b = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(
                listOf(
                    pipAction("back", android.R.drawable.ic_media_rew, "Rewind 10s", 1),
                    pipAction("toggle", playIcon, "Play/Pause", 2),
                    pipAction("fwd", android.R.drawable.ic_media_ff, "Forward 10s", 3),
                ),
            )
        if (Build.VERSION.SDK_INT >= 31) {
            b.setAutoEnterEnabled(canEnterPip()) // Android 12+: Home চাপলেই নিজে থেকে PiP
            b.setSeamlessResizeEnabled(false)
        }
        return b.build()
    }

    private fun updatePipParams() {
        if (Build.VERSION.SDK_INT >= 26) setPictureInPictureParams(buildPipParams())
    }

    /** Android 8–11: Home / Recents চাপলে হাতে হাতে PiP-তে ঢোকানো। */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in 26..30 && canEnterPip()) enterPictureInPictureMode(buildPipParams())
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        PlayerHub.inPip = isInPictureInPictureMode
    }

    // ───────────── ব্যাকগ্রাউন্ড ─────────────

    override fun onStop() {
        super.onStop()
        // YouTube এমবেড প্লেয়ারে ব্যাকগ্রাউন্ড প্লে নীতিতে অনুমোদিত নয়, তাই অ্যাপ আড়াল হলে থামে।
        // PiP চালু থাকলে অ্যাক্টিভিটি stop হয় না; PiP উইন্ডো বন্ধ করলে এখানে এসে থামবে।
        if (!isChangingConfigurations) PlayerHub.pause()
    }

    override fun onDestroy() {
        unregisterReceiver(pipReceiver)
        super.onDestroy()
    }

    companion object {
        const val ACTION_PIP = "com.example.streamapp.PIP"
    }
}
