package com.pockettunr.app.ui

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.pockettunr.app.data.*
import com.pockettunr.app.playback.Playback
import kotlin.math.roundToInt

@Composable
fun MiniPlayer() {
    val t = Playback.current ?: return
    Column(Modifier.fillMaxWidth().background(Surface2).clickable { Nav.fullPlayer = true }) {
        LinearProgressIndicator(
            progress = { if (Playback.duration > 0) (Playback.position.toFloat() / Playback.duration).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().height(2.dp), color = Color(0xFFF39A39), trackColor = Charcoal
        )
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(t.artwork, Modifier.size(44.dp), 6.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                Text(t.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Grey, style = MaterialTheme.typography.bodySmall)
            }
            IconButton({ Playback.toggle() }) {
                Icon(if (Playback.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play/Pause", Modifier.size(30.dp))
            }
            IconButton({ Playback.next() }) { Icon(Icons.Filled.SkipNext, "Next") }
        }
    }
}

@Composable
fun FullPlayer() {
    val t = Playback.current ?: return
    val ctx = LocalContext.current
    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }
    var vol by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    var showQueue by remember { mutableStateOf(false) }
    var drag by remember { mutableStateOf<Float?>(null) }
    val scale by animateFloatAsState(if (Playback.playing) 1f else 0.9f, tween(500), label = "art")
    val dur = Playback.duration.coerceAtLeast(1L).toFloat()
    val sliderColors = SliderDefaults.colors(thumbColor = Color(0xFFF39A39), activeTrackColor = Color(0xFFF39A39), inactiveTrackColor = Surface2)

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFB51A83), Color(0xFF4B0754))))
            .padding(horizontal = 24.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ Nav.fullPlayer = false }) { Icon(Icons.Filled.KeyboardArrowDown, "Close", Modifier.size(32.dp)) }
            Text("NOW PLAYING", Modifier.weight(1f), color = Grey, fontSize = 12.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center)
            IconButton({ showQueue = !showQueue }) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, "Queue", tint = if (showQueue) Red else Color.White)
            }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (showQueue) QueueList(Modifier.fillMaxSize())
            else Art(t.artwork, Modifier.size(minOf(maxWidth, maxHeight)).scale(scale), 16.dp)
        }

        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    t.artist + if (t.provider == "itunes" && !Downloads.isDownloaded(t)) " • 30s preview" else "",
                    color = Grey, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            IconButton({ Library.toggleLike(t) }) {
                Icon(if (Library.isLiked(t)) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Like", tint = Color(0xFFF39A39))
            }
        }

        Slider(
            value = drag ?: Playback.position.toFloat().coerceIn(0f, dur),
            onValueChange = { drag = it },
            onValueChangeFinished = { drag?.let { Playback.seek(it.toLong()) }; drag = null },
            valueRange = 0f..dur, colors = sliderColors
        )
        Row(Modifier.fillMaxWidth()) {
            Text(fmtTime((drag ?: Playback.position.toFloat()).toLong()), color = Grey, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(fmtTime(Playback.duration), color = Grey, fontSize = 12.sp)
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton({ Playback.toggleShuffle() }) { Icon(Icons.Filled.Shuffle, "Shuffle", tint = if (Playback.shuffle) Red else Grey) }
            IconButton({ Playback.previous() }, Modifier.size(56.dp)) { Icon(Icons.Filled.SkipPrevious, "Previous", Modifier.size(36.dp)) }
            Box(Modifier.size(72.dp).clip(CircleShape).background(Color(0xFFF39A39)).clickable { Playback.toggle() }, contentAlignment = Alignment.Center) {
                if (Playback.buffering) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(34.dp), strokeWidth = 3.dp)
                else Icon(if (Playback.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play/Pause", Modifier.size(40.dp))
            }
            IconButton({ Playback.next() }, Modifier.size(56.dp)) { Icon(Icons.Filled.SkipNext, "Next", Modifier.size(36.dp)) }
            IconButton({ Playback.cycleRepeat() }) {
                Icon(
                    if (Playback.repeat == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat, "Repeat",
                    tint = if (Playback.repeat == Player.REPEAT_MODE_OFF) Grey else Red
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.VolumeUp, "Volume", tint = Grey, modifier = Modifier.size(20.dp))
            Slider(
                value = vol, onValueChange = { vol = it; audio.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0) },
                valueRange = 0f..maxVol, colors = sliderColors, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
            IconButton({ Nav.addTrack = t }) { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, "Add to playlist", tint = Grey) }
            val p = Downloads.progress[t.key]
            when {
                p != null -> IconButton({ Downloads.cancel(t) }) { CircularProgressIndicator(progress = { p }, color = Red, modifier = Modifier.size(22.dp), strokeWidth = 2.dp) }
                Downloads.isDownloaded(t) -> IconButton({ Downloads.delete(t) }) { Icon(Icons.Filled.DownloadDone, "Downloaded", tint = Red) }
                else -> IconButton({ Downloads.start(t) }, enabled = t.downloadUrl != null) { Icon(Icons.Filled.Download, "Download", tint = Grey) }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun QueueList(modifier: Modifier) {
    val items = Playback.queue.toList()
    if (items.isEmpty()) { Box(modifier, contentAlignment = Alignment.Center) { Text("Queue is empty", color = Grey) }; return }
    LazyColumn(modifier) {
        itemsIndexed(items) { i, t ->
            val cur = i == Playback.currentIndex
            Row(Modifier.fillMaxWidth().clickable { Playback.playAt(i) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Art(t.artwork, Modifier.size(44.dp), 6.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (cur) Red else Color.White, fontWeight = FontWeight.Medium)
                    Text(t.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Grey, style = MaterialTheme.typography.bodySmall)
                }
                IconButton({ Playback.move(i, i - 1) }, Modifier.size(34.dp), enabled = i > 0) { Icon(Icons.Filled.KeyboardArrowUp, "Up", tint = Grey) }
                IconButton({ Playback.move(i, i + 1) }, Modifier.size(34.dp), enabled = i < items.lastIndex) { Icon(Icons.Filled.KeyboardArrowDown, "Down", tint = Grey) }
                IconButton({ Playback.remove(i) }, Modifier.size(34.dp)) { Icon(Icons.Filled.Close, "Remove", tint = Grey) }
            }
        }
    }
}
