package com.example.streamapp.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.streamapp.playback.PlayerHub
import com.example.streamapp.playback.PlayerSurface
import com.example.streamapp.ui.components.BottomBar
import com.example.streamapp.ui.components.IconRow
import com.example.streamapp.ui.components.MiniPlayer
import com.example.streamapp.ui.components.Tab
import com.example.streamapp.ui.screens.AccountScreen
import com.example.streamapp.ui.screens.HistoryScreen
import com.example.streamapp.ui.screens.HomeScreen
import com.example.streamapp.ui.screens.LoginScreen
import com.example.streamapp.ui.screens.PlaybackSettingsScreen
import com.example.streamapp.ui.screens.SearchScreen
import com.example.streamapp.ui.screens.SettingsScreen
import com.example.streamapp.ui.screens.ShortsScreen
import com.example.streamapp.ui.screens.SubscriptionsScreen
import com.example.streamapp.ui.screens.WatchScreen
import com.example.streamapp.ui.screens.YouScreen

private val tabRoutes = setOf("home", "shorts", "subs", "you")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNav() {
    val nav: NavHostController = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    var showCreate by remember { mutableStateOf(false) }

    // ── সিস্টেম PiP উইন্ডো: শুধু ভিডিও, কোনো UI নয় ──
    if (PlayerHub.inPip) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            PlayerSurface(Modifier.fillMaxSize())
        }
        return
    }

    val showMini = PlayerHub.miniVisible && PlayerHub.currentId != null &&
        !route.startsWith("watch") && route != "login"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                // অ্যাপের ভেতরে মিনি প্লেয়ার (ভিডিও মিনিমাইজ করলে)
                if (showMini) MiniPlayer(onOpen = { id -> nav.navigate("watch/$id") })
                if (route in tabRoutes) {
                    BottomBar(current = route) { tab ->
                        if (tab == Tab.Create) showCreate = true
                        else nav.navigate(tab.route) {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            }
        },
    ) { pad: PaddingValues ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") { HomeScreen({ nav.navigate("watch/$it") }, { nav.navigate("search") }, { nav.navigate("subs") }) }
            composable("shorts") { ShortsScreen() }
            composable("subs") { SubscriptionsScreen({ nav.navigate("watch/$it") }, { nav.navigate("search") }) }
            composable("you") {
                YouScreen(
                    onHistory = { nav.navigate("history") },
                    onSettings = { nav.navigate("settings") },
                    onAccount = { nav.navigate("account") },
                    onOpenVideo = { nav.navigate("watch/$it") },
                    onSearch = { nav.navigate("search") },
                )
            }
            composable("watch/{id}") { e ->
                WatchScreen(e.arguments?.getString("id") ?: "", { nav.popBackStack() }, { nav.navigate("watch/$it") })
            }
            composable("history") { HistoryScreen({ nav.popBackStack() }, { nav.navigate("watch/$it") }) }
            composable("search") { SearchScreen({ nav.popBackStack() }, { nav.navigate("watch/$it") }) }
            composable("settings") { SettingsScreen({ nav.popBackStack() }, { nav.navigate("playback_settings") }) }
            composable("playback_settings") { PlaybackSettingsScreen { nav.popBackStack() } }
            composable("account") { AccountScreen({ nav.popBackStack() }, { nav.navigate("settings") }, { nav.navigate("login") }) }
            composable("login") { LoginScreen({ nav.popBackStack() }, { nav.navigate("home") { popUpTo("home") { inclusive = true } } }) }
        }
    }

    if (showCreate) {
        ModalBottomSheet(onDismissRequest = { showCreate = false }, containerColor = Color(0xFF212121)) {
            Column {
                IconRow(Icons.Outlined.Movie, "Create a Short")
                IconRow(Icons.Outlined.PlayArrow, "Upload a video")
                IconRow(Icons.Outlined.Sensors, "Go live")
            }
        }
    }
}
