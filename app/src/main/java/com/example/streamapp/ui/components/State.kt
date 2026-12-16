package com.example.streamapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.streamapp.ui.theme.Muted

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
    data class Data<T>(val value: T) : UiState<T>
}

/** suspend কাজ চালিয়ে Loading → Data/Error স্টেট দেয়। key বদলালে আবার লোড হয়। */
@Composable
fun <T> loadState(key: Any?, block: suspend () -> T): UiState<T> =
    produceState<UiState<T>>(UiState.Loading, key) {
        value = UiState.Loading
        value = try {
            UiState.Data(block())
        } catch (e: Exception) {
            UiState.Error(e.message ?: "কিছু একটা ভুল হয়েছে")
        }
    }.value

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun ErrorBox(message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message, color = Muted)
    }
}
