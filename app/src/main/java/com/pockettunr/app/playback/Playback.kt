package com.pockettunr.app.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.pockettunr.app.data.Downloads
import com.pockettunr.app.data.Library
import com.pockettunr.app.data.Track
import com.pockettunr.app.data.toast

/** UI-facing playback state + commands. Talks to the PlaybackService through a MediaController. */
object Playback {
    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private val pending = ArrayList<(MediaController) -> Unit>()
    private val cache = HashMap<String, Track>()
    private var queueKeys: List<String> = emptyList()
    private var lastKey: String? = null

    var current by mutableStateOf<Track?>(null)
    var playing by mutableStateOf(false)
    var buffering by mutableStateOf(false)
    var shuffle by mutableStateOf(false)
    var repeat by mutableIntStateOf(Player.REPEAT_MODE_OFF)
    var position by mutableLongStateOf(0L)
    var duration by mutableLongStateOf(0L)
    var currentIndex by mutableIntStateOf(0)
    val queue = mutableStateListOf<Track>()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync(player)

        override fun onPlayerError(error: PlaybackException) {
            toast("Can't play this track right now. Check your connection.")
            controller?.let { c ->
                if (c.hasNextMediaItem()) { c.seekToNextMediaItem(); c.prepare(); c.play() }
            }
        }
    }

    fun connect(ctx: Context) {
        if (future != null) return
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val f = MediaController.Builder(ctx, token).buildAsync()
        future = f
        f.addListener({
            val c = f.get()
            controller = c
            c.addListener(listener)
            sync(c)
            pending.forEach { it(c) }
            pending.clear()
        }, ContextCompat.getMainExecutor(ctx))
    }

    fun release() {
        future?.let { MediaController.releaseFuture(it) }
        future = null
        controller = null
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) block(c) else pending.add(block)
    }

    fun playable(t: Track) = t.streamUrl != null || Downloads.localFile(t) != null

    private fun item(t: Track): MediaItem {
        val uri = Downloads.localFile(t)?.let { Uri.fromFile(it) } ?: Uri.parse(t.streamUrl)
        return MediaItem.Builder()
            .setMediaId(t.key)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder().setTitle(t.title).setArtist(t.artist).setAlbumTitle(t.album)
                    .setArtworkUri(t.artwork?.let { Uri.parse(it) }).build()
            ).build()
    }

    fun play(list: List<Track>, start: Track, shuffleMode: Boolean? = null) {
        val ok = list.filter { playable(it) }
        if (ok.none { it.key == start.key }) { toast("No playable source for this track"); return }
        ok.forEach { cache[it.key] = it }
        val idx = ok.indexOfFirst { it.key == start.key }
        withController { c ->
            if (shuffleMode != null) c.shuffleModeEnabled = shuffleMode
            c.setMediaItems(ok.map(::item), idx, 0L)
            c.prepare()
            c.play()
        }
    }

    fun addToQueue(t: Track) {
        if (!playable(t)) { toast("No playable source for this track"); return }
        cache[t.key] = t
        withController { c ->
            if (c.mediaItemCount == 0) { c.setMediaItem(item(t)); c.prepare(); c.play() } else c.addMediaItem(item(t))
        }
        toast("Added to queue")
    }

    fun playNext(t: Track) {
        if (!playable(t)) { toast("No playable source for this track"); return }
        cache[t.key] = t
        withController { c ->
            if (c.mediaItemCount == 0) { c.setMediaItem(item(t)); c.prepare(); c.play() }
            else c.addMediaItem(c.currentMediaItemIndex + 1, item(t))
        }
        toast("Playing next")
    }

    fun playAt(i: Int) { controller?.let { it.seekTo(i, 0L); it.play() } }
    fun move(from: Int, to: Int) { controller?.moveMediaItem(from, to) }
    fun remove(i: Int) { controller?.removeMediaItem(i) }

    fun toggle() {
        controller?.let { c ->
            if (c.isPlaying) c.pause() else {
                if (c.playbackState == Player.STATE_IDLE) c.prepare()
                c.play()
            }
        }
    }

    fun next() { controller?.seekToNextMediaItem() }
    fun previous() {
        controller?.let { c -> if (c.currentPosition > 3000) c.seekTo(0) else c.seekToPreviousMediaItem() }
    }
    fun seek(ms: Long) { controller?.seekTo(ms) }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }
    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    /** Called ~2x per second from the UI to refresh the seek bar. */
    fun tick() {
        controller?.let {
            position = it.currentPosition
            val d = it.duration
            if (d != C.TIME_UNSET) duration = d
        }
    }

    private fun sync(p: Player) {
        playing = p.isPlaying
        buffering = p.playbackState == Player.STATE_BUFFERING
        shuffle = p.shuffleModeEnabled
        repeat = p.repeatMode
        val d = p.duration
        duration = if (d == C.TIME_UNSET) 0L else d
        currentIndex = p.currentMediaItemIndex
        val key = p.currentMediaItem?.mediaId
        current = key?.let { cache[it] }
        if (key != null && key != lastKey) {
            lastKey = key
            cache[key]?.let { Library.addRecent(it) }
        }
        val keys = (0 until p.mediaItemCount).map { p.getMediaItemAt(it).mediaId }
        if (keys != queueKeys) {
            queueKeys = keys
            queue.clear()
            queue.addAll(keys.mapNotNull { cache[it] })
        }
    }
}
