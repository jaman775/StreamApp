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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.streamapp.data.Sample
import com.example.streamapp.data.YouTubeRepo
import com.example.streamapp.ui.components.UiState
import com.example.streamapp.ui.components.loadState
import com.example.streamapp.ui.components.AppLogo
import com.example.streamapp.ui.components.Avatar
import com.example.streamapp.ui.components.IconRow
import com.example.streamapp.ui.components.FeedCard
import com.example.streamapp.ui.theme.Brand
import com.example.streamapp.ui.theme.Muted

// ───────────────────────── Subscriptions ─────────────────────────
@Composable
fun SubscriptionsScreen(onOpenVideo: (String) -> Unit, onSearch: () -> Unit) {
    val state = loadState("subs") { YouTubeRepo.trending("24") }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AppLogo(Modifier.weight(1f))
                IconButton(onClick = {}) { Icon(Icons.Outlined.Notifications, null) }
                IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, null) }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(Sample.channels) { ch ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
                        Avatar(56)
                        Text(ch.removePrefix("Channel "), fontSize = 11.sp, maxLines = 1, color = Muted)
                    }
                }
                item {
                    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text("All", fontSize = 14.sp, color = LinkColor)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        val st = state
        if (st is UiState.Data) items(st.value) { v -> FeedCard(v, onClick = { onOpenVideo(v.id) }) }
    }
}

private val LinkColor = Color(0xFF3EA6FF)

// ───────────────────────── Login ─────────────────────────
@Composable
fun LoginScreen(onBack: () -> Unit, onLoggedIn: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
        }
        Spacer(Modifier.height(24.dp))
        AppLogo()
        Spacer(Modifier.height(32.dp))
        Text("Sign in", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("to continue to StreamApp", color = Muted)
        Spacer(Modifier.height(32.dp))
        InputField(email, { email = it }, "Email or phone", false)
        Spacer(Modifier.height(16.dp))
        InputField(pass, { pass = it }, "Password", true)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {}) { Text("Forgot password?", color = LinkColor) }
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth().clip(CircleShape).background(Brand).clickable(onClick = onLoggedIn).padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Sign in", color = Color.White, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Create account") }
    }
}

@Composable
private fun InputField(value: String, onChange: (String) -> Unit, hint: String, password: Boolean) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
        cursorBrush = SolidColor(Color.White),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF272727)).padding(16.dp),
        decorationBox = { inner -> if (value.isEmpty()) Text(hint, color = Muted); inner() },
    )
}

// ───────────────────────── Account / Channel ─────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(onBack: () -> Unit, onSettings: () -> Unit, onLogin: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
            Text("Account", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(64, Color(0xFF2E7D32))
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Your Name", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("you@example.com", color = Muted)
            }
        }
        IconRow(Icons.Outlined.ManageAccounts, "Manage your account")
        IconRow(Icons.Outlined.SwitchAccount, "Switch account", onClick = onLogin)
        IconRow(Icons.Outlined.Payments, "Get Premium")
        IconRow(Icons.Outlined.Shield, "Your data in StreamApp")
        IconRow(Icons.Outlined.Settings, "Settings", onClick = onSettings)
        IconRow(Icons.Outlined.Logout, "Sign out", onClick = onLogin)
    }
}
