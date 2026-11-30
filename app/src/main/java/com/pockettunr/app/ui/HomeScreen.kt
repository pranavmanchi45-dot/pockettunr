package com.pockettunr.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pockettunr.app.data.*
import java.util.Calendar

private val mixes = listOf(
    "Workout Mix" to "workout hits", "Chill Mix" to "chill vibes", "Party Mix" to "party hits",
    "Romance Mix" to "romantic songs", "Focus Mix" to "lofi focus"
)

private val regional = listOf(
    "Bollywood" to "bollywood hits", "Tollywood" to "telugu hits",
    "Kollywood" to "tamil hits", "English" to "english pop hits"
)

@Composable
fun HomeScreen() {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greet = when { hour < 12 -> "Good morning"; hour < 17 -> "Good afternoon"; else -> "Good evening" }
    val who = Prefs.name.trim().ifEmpty { "music lover" }
    val cc = Prefs.country

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(Red), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.Black)
                }
                Spacer(Modifier.width(8.dp))
                Text("POCKET ", fontWeight = FontWeight.Black, fontSize = 20.sp, letterSpacing = 2.sp)
                Text("TUNR", fontWeight = FontWeight.Black, fontSize = 20.sp, letterSpacing = 2.sp, color = Red)
                Spacer(Modifier.weight(1f))
                IconButton({ Nav.push(Screen.Settings) }) { Icon(Icons.Filled.Settings, "Settings", tint = Grey) }
            }
        }
        item {
            Text("$greet, $who", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 8.dp))
            Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Surface2)
                    .clickable { Nav.tab(Screen.Search) }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, null, tint = Grey)
                Spacer(Modifier.width(10.dp))
                Text("Search songs, artists, albums…", color = Grey)
            }
        }
        if (Library.recents.isNotEmpty()) item { TrackSection("Recently played", Library.recents.toList()) }
        item { Async("trend$cc", { ITunesProvider.chart(cc) }) { TrackSection("Trending songs", it) } }
        item { Async("albums$cc", { ITunesProvider.albumFeed(cc, "top-albums", "top albums") }) { AlbumSection("Popular albums", it) } }
        item {
            SectionTitle("Recommended mixes")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(mixes) { _, m -> MixCard(m.first) { Nav.push(Screen.MixS(m.first, m.second)) } }
            }
        }
        item { Async("new$cc", { ITunesProvider.albumFeed(cc, "recent-releases", "new album") }) { AlbumSection("New releases", it) } }
        regional.forEach { (title, q) ->
            item(key = title) { Async("$q$cc", { ITunesProvider.search(q).tracks }) { TrackSection("$title music", it) } }
        }
        item { Async("global", { ITunesProvider.chart("us") }) { GlobalChart(it) } }
        if (Prefs.jamendoId.isNotBlank()) {
            item { Async("jamendo${Prefs.jamendoId}${Prefs.quality}", { JamendoProvider.popular() }) { TrackSection("Free full-length tracks (Jamendo)", it) } }
        }
    }
}

@Composable
private fun GlobalChart(tracks: List<Track>) {
    if (tracks.isEmpty()) return
    SectionTitle("Global top charts")
    val top = tracks.take(10)
    top.forEachIndexed { i, t -> TrackRow(t, top, i) }
}

@Composable
fun MixScreen(title: String, query: String) {
    Column(Modifier.fillMaxSize()) {
        BackBar(title)
        Async(query, { ITunesProvider.search(query).tracks }) { tracks ->
            LazyColumn {
                item { PlayButtons(tracks) }
                itemsIndexed(tracks) { i, t -> TrackRow(t, tracks, i) }
            }
        }
    }
}
