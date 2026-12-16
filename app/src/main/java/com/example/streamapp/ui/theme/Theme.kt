package com.example.streamapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Brand = Color(0xFFE62117)
val DarkBg = Color(0xFF0F0F0F)
val DarkSurface = Color(0xFF212121)
val DarkChip = Color(0xFF272727)
val Muted = Color(0xFFAAAAAA)
val LinkBlue = Color(0xFF3EA6FF)

private val Dark = darkColorScheme(
    primary = Brand,
    background = DarkBg,
    surface = DarkBg,
    surfaceVariant = DarkSurface,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Muted,
    secondaryContainer = DarkChip,
)

private val Light = lightColorScheme(
    primary = Brand,
    background = Color.White,
    surface = Color.White,
    surfaceVariant = Color(0xFFF2F2F2),
    secondaryContainer = Color(0xFFF2F2F2),
)

@Composable
fun StreamTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    // স্ক্রিনশটগুলো ডার্ক মোডে, তাই ডিফল্ট dark = true। সিস্টেম অনুযায়ী চাইলে isSystemInDarkTheme() দিন।
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
