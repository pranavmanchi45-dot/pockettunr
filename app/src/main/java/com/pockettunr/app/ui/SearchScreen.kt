package com.pockettunr.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pockettunr.app.data.*
import kotlinx.coroutines.delay

private val genres = listOf(
    "Bollywood" to "bollywood hits", "Tollywood" to "telugu hits", "Kollywood" to "tamil hits",
    "Pop" to "pop hits", "Hip-Hop" to "hip hop hits", "Rock" to "rock classics",
    "Electronic" to "electronic dance", "Classical" to "classical music", "Jazz" to "jazz",
    "Punjabi" to "punjabi hits", "K-Pop" to "k-pop hits", "Lo-fi" to "lofi chill"
)

@Composable
fun SearchScreen() {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var active by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(query) {
        if (query.isBlank()) active = "" else { delay(400); active = query.trim() }
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            placeholder = { Text("Songs, artists, albums, genres", color = Grey) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = Grey) },
            trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Filled.Close, "Clear", tint = Grey) } },
            singleLine = true, shape = RoundedCornerShape(28.dp), colors = fieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { active = query.trim(); Library.addSearch(active) })
        )

        if (active.isBlank()) {
            val sugg = if (query.isBlank()) emptyList() else
                (Library.searches + genres.map { it.first }).filter { it.contains(query, true) && !it.equals(query, true) }.take(4)
            if (sugg.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                    sugg.forEach { s -> AssistChip({ query = s; Library.addSearch(s) }, { Text(s) }, Modifier.padding(end = 8.dp)) }
                }
            }
            LazyColumn(Modifier.weight(1f)) {
                if (Library.searches.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Recent searches", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton({ Library.clearSearches() }) { Text("Clear", color = Red) }
                        }
                    }
                    itemsIndexed(Library.searches.toList()) { _, s ->
                        Text(s, Modifier.fillMaxWidth().clickable { query = s }.padding(horizontal = 16.dp, vertical = 10.dp), color = Color.White)
                    }
                }
                item { SectionTitle("Browse genres") }
                itemsIndexed(genres.chunked(2)) { _, row ->
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (name, q) ->
                            Box(
                                Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(10.dp)).background(Surface2)
                                    .clickable { query = q; Library.addSearch(name) }.padding(12.dp),
                                contentAlignment = Alignment.BottomStart
                            ) { Text(name, fontWeight = FontWeight.Bold) }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            val chips = listOf("All", "Songs", "Albums", "Artists", "Playlists")
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                chips.forEachIndexed { i, n ->
                    FilterChip(
                        selected = filter == i, onClick = { filter = i }, label = { Text(n) },
                        modifier = Modifier.padding(end = 8.dp),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Red, selectedLabelColor = Color.White)
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    val spotifyUri = Uri.parse("spotify:search:${Uri.encode(active)}")
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, spotifyUri))
                    } catch (_: Exception) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/search/${Uri.encode(active)}")))
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) { Text("Search “$active” on Spotify Free") }
            Async(active, { Providers.search(active) }) { r ->
                val pls = Library.playlists.filter { it.name.contains(active, true) }
                val nothing = r.tracks.isEmpty() && r.albums.isEmpty() && r.artists.isEmpty() && pls.isEmpty()
                if (nothing) Empty("No results for “$active”") else LazyColumn(Modifier.fillMaxSize()) {
                    if ((filter == 0 || filter == 1) && r.tracks.isNotEmpty()) {
                        item { SectionTitle("Songs") }
                        itemsIndexed(r.tracks) { _, t -> TrackRow(t, r.tracks) }
                    }
                    if ((filter == 0 || filter == 2) && r.albums.isNotEmpty()) {
                        item { SectionTitle("Albums") }
                        itemsIndexed(r.albums) { _, a ->
                            ListRow(a.name, "Album • ${a.artist}", { Nav.push(Screen.AlbumS(a)) }) { Art(a.artwork, Modifier.size(52.dp)) }
                        }
                    }
                    if ((filter == 0 || filter == 3) && r.artists.isNotEmpty()) {
                        item { SectionTitle("Artists") }
                        itemsIndexed(r.artists) { _, a ->
                            ListRow(a.name, "Artist", { Nav.push(Screen.ArtistS(a)) }) { Initial(a.name) }
                        }
                    }
                    if ((filter == 0 || filter == 4) && pls.isNotEmpty()) {
                        item { SectionTitle("Your playlists") }
                        itemsIndexed(pls) { _, p ->
                            ListRow(p.name, "${p.tracks.size} songs", { Nav.push(Screen.PlaylistS(p.id)) }) {
                                Art(p.tracks.firstOrNull()?.artwork, Modifier.size(52.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
