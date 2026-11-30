package com.pockettunr.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LyricLine(val timeMs: Long, val text: String)

data class TrackLyrics(
    val lines: List<LyricLine>,
    val plainText: String?,
    val isSynced: Boolean,
    val source: String = "LRCLIB"
) {
    val isEmpty: Boolean get() = lines.isEmpty() && plainText.isNullOrBlank()
}

object LyricsRepository {
    private val timestamp = Regex("""\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]""")

    suspend fun fetch(track: Track): TrackLyrics? = withContext(Dispatchers.IO) {
        if (track.title.isBlank() || track.artist.isBlank()) return@withContext null
        val duration = (track.durationMs / 1000L).takeIf { it > 0L }
        val exact = buildString {
            append("https://lrclib.net/api/get?")
            append("track_name=").append(enc(track.title))
            append("&artist_name=").append(enc(track.artist))
            if (!track.album.isNullOrBlank()) append("&album_name=").append(enc(track.album))
            if (duration != null) append("&duration=").append(duration)
        }
        val record = requestObject(exact)
            ?: requestSearch(track.title, track.artist)
            ?: return@withContext null

        val synced = record.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        val plain = record.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        val parsed = synced?.let(::parseLrc).orEmpty()
        if (parsed.isEmpty() && plain.isNullOrBlank()) return@withContext null
        TrackLyrics(parsed, plain, parsed.isNotEmpty())
    }

    private fun requestSearch(title: String, artist: String): JSONObject? {
        val url = "https://lrclib.net/api/search?q=" + enc("$artist $title")
        val array = requestArray(url) ?: return null
        for (i in 0 until array.length()) {
            val candidate = array.optJSONObject(i) ?: continue
            val candidateTitle = candidate.optString("trackName", candidate.optString("name"))
            val candidateArtist = candidate.optString("artistName")
            if (similar(candidateTitle, title) && similar(candidateArtist, artist)) {
                if (candidate.optString("syncedLyrics").isNotBlank() ||
                    candidate.optString("plainLyrics").isNotBlank()) return candidate
            }
        }
        return null
    }

    private fun requestObject(url: String): JSONObject? = try {
        val body = get(url)
        if (body.isNullOrBlank()) null else JSONObject(body)
    } catch (_: Exception) { null }

    private fun requestArray(url: String): JSONArray? = try {
        val body = get(url)
        if (body.isNullOrBlank()) null else JSONArray(body)
    } catch (_: Exception) { null }

    private fun get(address: String): String? {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("User-Agent", "PocketTunr/1.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode !in 200..299) null
            else connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun enc(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun similar(a: String, b: String): Boolean {
        val left = a.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val right = b.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        return left == right || (left.length >= 5 && right.length >= 5 &&
            (left.contains(right) || right.contains(left)))
    }

    private fun parseLrc(content: String): List<LyricLine> {
        val rows = mutableListOf<LyricLine>()
        for (raw in content.lines()) {
            val matches = timestamp.findAll(raw).toList()
            if (matches.isEmpty()) continue
            val text = timestamp.replace(raw, "").trim()
            if (text.isBlank()) continue
            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fraction = match.groupValues.getOrNull(3).orEmpty()
                val millis = when (fraction.length) {
                    1 -> (fraction.toLongOrNull() ?: 0L) * 100L
                    2 -> (fraction.toLongOrNull() ?: 0L) * 10L
                    3 -> fraction.toLongOrNull() ?: 0L
                    else -> 0L
                }
                rows += LyricLine(minutes * 60_000L + seconds * 1000L + millis, text)
            }
        }
        return rows.sortedBy { it.timeMs }.distinctBy { it.timeMs to it.text }
    }
}
