package com.pockettunr.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pockettunr.app.data.*
import com.pockettunr.app.playback.Playback

@Composable
fun LibraryScreen() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var newPlaylist by remember { mutableStateOf(false) }
    val tabs = listOf("Liked", "Playlists", "Albums", "Artists", "Recent", "Downloads")

    if (newPlaylist) NameDialog("New playlist", "", { newPlaylist = false }) { Library.createPlaylist(it); newPlaylist = false }

    Column(Modifier.fillMaxSize()) {
        Text("Your Library", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            tabs.forEachIndexed { i, n ->
                FilterChip(
                    selected = tab == i, onClick = { tab = i }, label = { Text(n) }, modifier = Modifier.padding(end = 8.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Red, selectedLabelColor = Color.White)
                )
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            when (tab) {
                0 -> {
                    val list = Library.liked.toList()
                    if (list.isEmpty()) item { Empty("Tap Like in a song's menu or the heart in the player to save songs here.") }
                    else {
                        item { PlayButtons(list) }
                        itemsIndexed(list) { i, t -> TrackRow(t, list, i) }
                    }
                }
                1 -> {
                    item {
                        OutlinedButton({ newPlaylist = true }, Modifier.padding(16.dp)) {
                            Icon(Icons.Filled.Add, null, tint = Red); Spacer(Modifier.width(6.dp)); Text("New playlist")
                        }
                    }
                    val list = Library.playlists.toList()
                    if (list.isEmpty()) item { Empty("No playlists yet.") }
                    itemsIndexed(list) { _, p ->
                        ListRow(p.name, "${p.tracks.size} songs", { Nav.push(Screen.PlaylistS(p.id)) }) { Art(p.tracks.firstOrNull()?.artwork, Modifier.size(52.dp)) }
                    }
                }
                2 -> {
                    val list = Library.albums.toList()
                    if (list.isEmpty()) item { Empty("Save albums with the heart on an album page.") }
                    itemsIndexed(list) { _, a -> ListRow(a.name, a.artist, { Nav.push(Screen.AlbumS(a)) }) { Art(a.artwork, Modifier.size(52.dp)) } }
                }
                3 -> {
                    val list = Library.artists.toList()
                    if (list.isEmpty()) item { Empty("Follow artists from their page.") }
                    itemsIndexed(list) { _, a -> ListRow(a.name, "Artist", { Nav.push(Screen.ArtistS(a)) }) { Initial(a.name) } }
                }
                4 -> {
                    val list = Library.recents.toList()
                    if (list.isEmpty()) item { Empty("Songs you play appear here.") }
                    itemsIndexed(list) { _, t -> TrackRow(t, list) }
                }
                else -> downloadsTab()
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.downloadsTab() {
    item {
        val size = remember(Library.downloads.size, Downloads.active.size) { Downloads.storageBytes() }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Storage used: ${fmtBytes(size)}", color = Grey, modifier = Modifier.weight(1f))
            if (Library.downloads.isNotEmpty()) TextButton({ Downloads.deleteAll() }) { Text("Delete all", color = Red) }
        }
    }
    val active = Downloads.active.values.toList()
    itemsIndexed(active) { _, t ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Downloading: ${t.title}", maxLines = 1)
                LinearProgressIndicator(
                    progress = { Downloads.progress[t.key] ?: 0f }, color = Red, trackColor = Surface2,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
            IconButton({ Downloads.cancel(t) }) { Icon(Icons.Filled.Close, "Cancel", tint = Grey) }
        }
    }
    val list = Library.downloads.toList()
    if (list.isEmpty() && active.isEmpty()) {
        item {
            Empty("No downloads yet. Downloads are only offered for tracks whose provider permits it (for example free Jamendo tracks). Apple previews can't be downloaded.")
        }
    }
    itemsIndexed(list) { _, t -> TrackRow(t, list) }
}

@Composable
fun PlaylistScreen(id: String) {
    val pl = Library.playlists.firstOrNull { it.id == id }
    var rename by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    if (pl == null) { LaunchedEffect(Unit) { Nav.pop() }; return }

    if (rename) NameDialog("Rename playlist", pl.name, { rename = false }) { Library.renamePlaylist(id, it); rename = false }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false }, containerColor = Charcoal,
        title = { Text("Delete “${pl.name}”?") },
        confirmButton = { TextButton({ confirmDelete = false; Library.deletePlaylist(id) }) { Text("Delete", color = Red) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel", color = Grey) } }
    )

    Column(Modifier.fillMaxSize()) {
        BackBar(pl.name) {
            IconButton({ rename = true }) { Icon(Icons.Filled.Edit, "Rename", tint = Grey) }
            IconButton({ confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete", tint = Grey) }
        }
        if (pl.tracks.isEmpty()) Empty("This playlist is empty. Use “Add to playlist” in any song's menu.")
        else LazyColumn {
            item { PlayButtons(pl.tracks) }
            itemsIndexed(pl.tracks) { i, t ->
                TrackRow(t, pl.tracks, i, menu = false) {
                    IconButton({ Library.moveInPlaylist(id, i, i - 1) }, Modifier.size(36.dp), enabled = i > 0) { Icon(Icons.Filled.KeyboardArrowUp, "Move up", tint = Grey) }
                    IconButton({ Library.moveInPlaylist(id, i, i + 1) }, Modifier.size(36.dp), enabled = i < pl.tracks.lastIndex) { Icon(Icons.Filled.KeyboardArrowDown, "Move down", tint = Grey) }
                    IconButton({ Library.removeFromPlaylist(id, i) }, Modifier.size(36.dp)) { Icon(Icons.Filled.Close, "Remove", tint = Grey) }
                }
            }
        }
    }
}

@Composable
fun AlbumScreen(a: AlbumItem) {
    Column(Modifier.fillMaxSize()) {
        BackBar(a.name) {
            IconButton({ Library.toggleAlbum(a) }) {
                Icon(if (Library.hasAlbum(a)) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Save album", tint = Red)
            }
        }
        Async(a.provider + a.id, { Providers.byId(a.provider).albumTracks(a.id) }) { tracks ->
            LazyColumn {
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Art(a.artwork, Modifier.size(200.dp), 12.dp)
                        Text(a.artist, color = Grey, modifier = Modifier.padding(top = 8.dp))
                    }
                    PlayButtons(tracks)
                }
                itemsIndexed(tracks) { i, t -> TrackRow(t, tracks, i) }
            }
        }
    }
}

@Composable
fun ArtistScreen(a: ArtistItem) {
    Column(Modifier.fillMaxSize()) {
        BackBar(a.name) {
            TextButton({ Library.toggleArtist(a) }) { Text(if (Library.follows(a)) "Following" else "Follow", color = Red) }
        }
        Async(a.provider + a.id, { Providers.byId(a.provider).artistTracks(a.id) }) { tracks ->
            LazyColumn {
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Initial(a.name, 96.dp) }
                    PlayButtons(tracks)
                }
                itemsIndexed(tracks) { i, t -> TrackRow(t, tracks, i) }
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackBar("Settings")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                Prefs.name, { Prefs.name = it; Prefs.save() }, label = { Text("Your name (for the greeting)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors()
            )
            OutlinedTextField(
                Prefs.country, { Prefs.country = it.take(2).uppercase(); Prefs.save() },
                label = { Text("Store country code (e.g. IN, US, GB)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors()
            )
            OutlinedTextField(
                Prefs.jamendoId, { Prefs.jamendoId = it; Prefs.save() },
                label = { Text("Jamendo client ID (optional)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors()
            )
            Text(
                "Jamendo gives free, full-length, Creative-Commons tracks (and allows downloads). Get a free client ID at devportal.jamendo.com, paste it here, and Jamendo results appear in Search and Home.",
                color = Grey, fontSize = 13.sp
            )
            Text("Audio format (Jamendo)", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("mp31" to "Low · MP3 96k", "mp32" to "High · MP3 VBR", "ogg" to "OGG", "flac" to "FLAC").forEach { (v, label) ->
                    FilterChip(
                        selected = Prefs.quality == v, onClick = { Prefs.quality = v; Prefs.save() }, label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Red, selectedLabelColor = Color.White)
                    )
                }
            }
            Text("The selected format is requested from Jamendo for new searches. FLAC/OGG are available only when that track provides them. Audius and Internet Archive use the formats supplied by their sources.", color = Grey, fontSize = 13.sp)
            OutlinedButton({ Library.clearSearches(); toast("Search history cleared") }) { Text("Clear search history") }
            Text(
                "Pocket Tunr only plays audio from authorized sources: Apple iTunes metadata, Audius streams, Jamendo licensed tracks, and Internet Archive items with an explicit Creative Commons or public-domain licence. Tracks without a playable source are marked Unavailable.",
                color = Grey, fontSize = 13.sp
            )
        }
    }
}
