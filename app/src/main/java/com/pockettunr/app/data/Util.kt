package com.pockettunr.app.data

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.pockettunr.app.App
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap

fun toast(msg: String) {
    Handler(Looper.getMainLooper()).post { Toast.makeText(App.ctx, msg, Toast.LENGTH_SHORT).show() }
}

fun fmtTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

fun fmtBytes(b: Long): String = when {
    b < 1024 * 1024 -> "${b / 1024} KB"
    else -> "%.1f MB".format(b / 1024.0 / 1024.0)
}

object Http {
    private val cache = ConcurrentHashMap<String, Pair<Long, String>>()

    suspend fun get(url: String): String {
        cache[url]?.let { if (System.currentTimeMillis() - it.first < 300_000) return it.second }
        val body = withContext(Dispatchers.IO) {
            try {
                val c = URL(url).openConnection() as HttpURLConnection
                c.connectTimeout = 10_000
                c.readTimeout = 15_000
                c.setRequestProperty("User-Agent", "PocketTunr/1.0")
                try {
                    if (c.responseCode !in 200..299) throw IOException("Server error (${c.responseCode})")
                    c.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    c.disconnect()
                }
            } catch (e: UnknownHostException) {
                throw IOException("No internet connection")
            } catch (e: SocketTimeoutException) {
                throw IOException("Connection timed out")
            }
        }
        cache[url] = System.currentTimeMillis() to body
        return body
    }
}
