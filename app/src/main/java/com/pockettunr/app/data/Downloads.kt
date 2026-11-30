package com.pockettunr.app.data

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import com.pockettunr.app.App
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException

/** Downloads only tracks whose provider supplies a download URL (i.e. permits it). */
object Downloads {
    val progress = mutableStateMapOf<String, Float>()
    val active = mutableStateMapOf<String, Track>()
    private val jobs = HashMap<String, Job>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var dir: File

    fun init(c: Context) {
        dir = File(c.filesDir, "music").apply { mkdirs() }
        Library.downloads.removeAll { !file(it).exists() }
    }

    private fun file(t: Track) = File(dir, t.key.replace(':', '_') + ".mp3")
    fun localFile(t: Track): File? = file(t).takeIf { it.exists() && Library.downloads.any { d -> d.key == t.key } }
    fun isDownloaded(t: Track) = localFile(t) != null
    fun storageBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0L

    fun start(t: Track) {
        val url = t.downloadUrl
        if (url == null) { toast("This provider doesn't allow downloading this track"); return }
        if (active.containsKey(t.key) || isDownloaded(t)) return
        active[t.key] = t
        progress[t.key] = 0f
        jobs[t.key] = scope.launch {
            val tmp = File(dir, t.key.replace(':', '_') + ".part")
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 15_000
                conn.readTimeout = 20_000
                conn.instanceFollowRedirects = true
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            if (total > 0) progress[t.key] = done.toFloat() / total
                        }
                    }
                }
                tmp.renameTo(file(t))
                withContext(Dispatchers.Main) {
                    Library.downloads.add(0, t); Library.persist()
                    toast("Downloaded: ${t.title}")
                }
            } catch (e: Exception) {
                tmp.delete()
                if (e !is CancellationException) toast("Download failed: ${e.message ?: "network error"}")
            } finally {
                progress.remove(t.key); active.remove(t.key); jobs.remove(t.key)
            }
        }
    }

    fun cancel(t: Track) { jobs[t.key]?.cancel() }

    fun delete(t: Track) {
        file(t).delete()
        Library.downloads.removeAll { it.key == t.key }
        Library.persist()
    }

    fun deleteAll() {
        Library.downloads.toList().forEach { delete(it) }
    }
}
