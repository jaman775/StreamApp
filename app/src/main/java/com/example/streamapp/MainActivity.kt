package com.example.streamapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.streamapp.ui.theme.StreamTheme
import com.example.streamapp.web.YouTubeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StreamTheme { YouTubeScreen() } }
    }
}
