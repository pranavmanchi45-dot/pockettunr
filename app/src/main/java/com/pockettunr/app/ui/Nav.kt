package com.pockettunr.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pockettunr.app.data.AlbumItem
import com.pockettunr.app.data.ArtistItem
import com.pockettunr.app.data.Track

sealed interface Screen {
    data object Home : Screen
    data object Search : Screen
    data object Lib : Screen
    data object Settings : Screen
    data class PlaylistS(val id: String) : Screen
    data class AlbumS(val album: AlbumItem) : Screen
    data class ArtistS(val artist: ArtistItem) : Screen
    data class MixS(val title: String, val query: String) : Screen
}

object Nav {
    val stack = mutableStateListOf<Screen>(Screen.Home)
    var fullPlayer by mutableStateOf(false)
    var addTrack by mutableStateOf<Track?>(null)

    val top: Screen get() = stack.last()
    fun push(s: Screen) { stack.add(s) }
    fun pop() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun tab(s: Screen) { stack.clear(); stack.add(s) }
}
