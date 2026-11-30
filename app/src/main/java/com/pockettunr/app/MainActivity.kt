package com.pockettunr.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.pockettunr.app.playback.Playback
import com.pockettunr.app.ui.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Playback.connect(this)
        setContent { PocketTunrTheme { Root() } }
    }

    override fun onDestroy() {
        if (isFinishing) Playback.release()
        super.onDestroy()
    }
}

@Composable
fun Root() {
    val ctx = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(Unit) { while (true) { Playback.tick(); delay(500) } }

    BackHandler(Nav.fullPlayer || Nav.stack.size > 1) {
        if (Nav.fullPlayer) Nav.fullPlayer = false else Nav.pop()
    }

    Box(Modifier.fillMaxSize().background(Black)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (val s = Nav.top) {
                    Screen.Home -> HomeScreen()
                    Screen.Search -> SearchScreen()
                    Screen.Lib -> LibraryScreen()
                    Screen.Settings -> SettingsScreen()
                    is Screen.PlaylistS -> PlaylistScreen(s.id)
                    is Screen.AlbumS -> AlbumScreen(s.album)
                    is Screen.ArtistS -> ArtistScreen(s.artist)
                    is Screen.MixS -> MixScreen(s.title, s.query)
                }
            }
            MiniPlayer()
            BottomBar()
        }
        AnimatedVisibility(
            visible = Nav.fullPlayer,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) { FullPlayer() }
        Nav.addTrack?.let { AddToPlaylistDialog(it) }
    }
}

@Composable
private fun BottomBar() {
    val root = Nav.stack.first()
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = Red, selectedTextColor = Red, indicatorColor = Surface2,
        unselectedIconColor = Grey, unselectedTextColor = Grey
    )
    NavigationBar(containerColor = Charcoal) {
        NavigationBarItem(root == Screen.Home, { Nav.tab(Screen.Home) }, { Icon(Icons.Filled.Home, null) }, label = { Text("Home") }, colors = colors)
        NavigationBarItem(root == Screen.Search, { Nav.tab(Screen.Search) }, { Icon(Icons.Filled.Search, null) }, label = { Text("Search") }, colors = colors)
        NavigationBarItem(root == Screen.Lib, { Nav.tab(Screen.Lib) }, { Icon(Icons.Filled.LibraryMusic, null) }, label = { Text("Library") }, colors = colors)
    }
}
