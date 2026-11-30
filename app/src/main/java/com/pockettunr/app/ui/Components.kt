package com.pockettunr.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pockettunr.app.data.*
import com.pockettunr.app.playback.Playback
import kotlin.coroutines.cancellation.CancellationException

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val v: T) : Load<T>
    data class Err(val msg: String) : Load<Nothing>
}

/** Loads data off the main thread, shows a spinner / error+retry, then renders content. */
@Composable
fun <T> Async(key: Any?, load: suspend () -> T, content: @Composable (T) -> Unit) {
    var retry by remember { mutableIntStateOf(0) }
    val state by produceState<Load<T>>(Load.Loading, key, retry) {
        value = Load.Loading
        value = try {
            Load.Ok(load())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Load.Err(e.message ?: "Something went wrong")
        }
    }
    when (val s = state) {
        is Load.Loading -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Red, modifier = Modifier.size(28.dp))
        }
        is Load.Ok -> content(s.v)
        is Load.Err -> Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(s.msg, color = Grey, textAlign = TextAlign.Center)
            TextButton({ retry++ }) { Text("Retry", color = Red) }
        }
    }
}

@Composable
fun Art(url: String?, modifier: Modifier = Modifier, radius: Dp = 8.dp) {
    AsyncImage(
        model = url, contentDescription = null, contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(radius)).background(Surface2)
    )
}

@Composable
fun Initial(name: String, size: Dp = 52.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Surface2), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), color = Red, fontWeight = FontWeight.Bold, fontSize = 20.sp)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 10.dp))
}

@Composable
fun Empty(text: String) {
    Text(text, color = Grey, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp))
}

@Composable
fun BackBar(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ Nav.pop() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text(title, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
fun MediaCard(art: String?, title: String, sub: String, onClick: () -> Unit) {
    Column(Modifier.width(144.dp).clickable(onClick = onClick)) {
        Art(art, Modifier.size(144.dp), 12.dp)
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
        Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Grey, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun MixCard(title: String, onClick: () -> Unit) {
    Box(
        Modifier.size(144.dp).clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(Red, Color(0xFF3B070B)))).clickable(onClick = onClick).padding(12.dp),
        contentAlignment = Alignment.BottomStart
    ) { Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
}

@Composable
fun TrackSection(title: String, tracks: List<Track>) {
    if (tracks.isEmpty()) return
    SectionTitle(title)
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(tracks) { _, t ->
            MediaCard(t.artwork, t.title, t.artist) {
                if (Playback.playable(t)) Playback.play(tracks, t) else toast("No playable source for this track")
            }
        }
    }
}

@Composable
fun AlbumSection(title: String, albums: List<AlbumItem>) {
    if (albums.isEmpty()) return
    SectionTitle(title)
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(albums) { _, a -> MediaCard(a.artwork, a.name, a.artist) { Nav.push(Screen.AlbumS(a)) } }
    }
}

@Composable
fun ListRow(title: String, sub: String, onClick: () -> Unit, leading: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        leading()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Grey, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun TrackRow(t: Track, list: List<Track>, index: Int? = null, menu: Boolean = true, trailing: @Composable (() -> Unit)? = null) {
    val isCurrent = Playback.current?.key == t.key
    val ok = Playback.playable(t)
    Row(
        Modifier.fillMaxWidth()
            .clickable { if (ok) Playback.play(list, t) else toast("No playable source for this track") }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (index != null) Text("${index + 1}", color = Grey, modifier = Modifier.width(28.dp), fontSize = 13.sp)
        Art(t.artwork, Modifier.size(52.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, color = if (isCurrent) Red else Color.White)
            val tag = when {
                !ok -> " • Unavailable"
                Downloads.isDownloaded(t) -> " • Downloaded"
                t.provider == "itunes" -> " • 30s preview"
                else -> ""
            }
            Text(t.artist + tag, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Grey, style = MaterialTheme.typography.bodySmall)
        }
        trailing?.invoke()
        if (menu) TrackMenu(t)
    }
}

@Composable
private fun MItem(label: String, close: () -> Unit, action: () -> Unit) {
    DropdownMenuItem(text = { Text(label) }, onClick = { close(); action() })
}

@Composable
fun TrackMenu(t: Track) {
    var open by remember { mutableStateOf(false) }
    val close = { open = false }
    Box {
        IconButton({ open = true }) { Icon(Icons.Filled.MoreVert, "More", tint = Grey) }
        DropdownMenu(expanded = open, onDismissRequest = close) {
            MItem("Play next", close) { Playback.playNext(t) }
            MItem("Add to queue", close) { Playback.addToQueue(t) }
            MItem(if (Library.isLiked(t)) "Remove from liked songs" else "Like", close) { Library.toggleLike(t) }
            MItem("Add to playlist", close) { Nav.addTrack = t }
            if (Downloads.isDownloaded(t)) {
                MItem("Remove download", close) { Downloads.delete(t) }
            } else if (t.downloadUrl != null) {
                MItem("Download", close) { Downloads.start(t) }
            }
            val aid = t.artistId
            if (aid != null) MItem("Go to artist", close) {
                Nav.fullPlayer = false
                Nav.push(Screen.ArtistS(ArtistItem(aid, t.provider, t.artist)))
            }
            val alb = t.albumId
            if (alb != null) MItem("Go to album", close) {
                Nav.fullPlayer = false
                Nav.push(Screen.AlbumS(AlbumItem(alb, t.provider, t.album, t.artist, t.artwork)))
            }
        }
    }
}

@Composable
fun PlayButtons(tracks: List<Track>) {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = {
                val first = tracks.firstOrNull { Playback.playable(it) }
                if (first != null) Playback.play(tracks, first, false) else toast("Nothing playable here")
            },
            colors = ButtonDefaults.buttonColors(containerColor = Red)
        ) { Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("Play") }
        OutlinedButton(onClick = {
            val pick = tracks.filter { Playback.playable(it) }.randomOrNull()
            if (pick != null) Playback.play(tracks, pick, true) else toast("Nothing playable here")
        }) { Icon(Icons.Filled.Shuffle, null); Spacer(Modifier.width(4.dp)); Text("Shuffle") }
    }
}

@Composable
fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it }, singleLine = true, colors = fieldColors()) },
        confirmButton = { TextButton({ if (text.isNotBlank()) onOk(text) }) { Text("OK", color = Red) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Grey) } },
        containerColor = Charcoal
    )
}

@Composable
fun AddToPlaylistDialog(t: Track) {
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        NameDialog("New playlist", "", { creating = false }) { name ->
            val p = Library.createPlaylist(name)
            Library.addToPlaylist(p.id, t)
            toast("Added to ${p.name}")
            Nav.addTrack = null
        }
    } else {
        AlertDialog(
            onDismissRequest = { Nav.addTrack = null },
            title = { Text("Add to playlist") },
            text = {
                Column {
                    TextButton({ creating = true }) { Icon(Icons.Filled.Add, null, tint = Red); Spacer(Modifier.width(6.dp)); Text("New playlist", color = Red) }
                    Library.playlists.forEach { p ->
                        TextButton({ Library.addToPlaylist(p.id, t); toast("Added to ${p.name}"); Nav.addTrack = null }) { Text(p.name, color = Color.White) }
                    }
                }
            },
            confirmButton = { TextButton({ Nav.addTrack = null }) { Text("Close", color = Grey) } },
            containerColor = Charcoal
        )
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Red, unfocusedBorderColor = Surface2, cursorColor = Red,
    focusedContainerColor = Charcoal, unfocusedContainerColor = Charcoal
)
