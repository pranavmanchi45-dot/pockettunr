package com.pockettunr.app.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import kotlin.coroutines.cancellation.CancellationException

/** Add a new music source by implementing this interface and registering it in [Providers]. */
interface MusicProvider {
    val id: String
    val name: String
    suspend fun search(q: String, limit: Int = 25): SearchResults
    suspend fun albumTracks(albumId: String): List<Track>
    suspend fun artistTracks(artistId: String): List<Track>
}

object Providers {
    private val everything: List<MusicProvider> get() = listOf(ITunesProvider, AudiusProvider, JamendoProvider)
    val enabled: List<MusicProvider>
        get() = listOf<MusicProvider>(ITunesProvider, AudiusProvider) + if (Prefs.jamendoId.isNotBlank()) listOf(JamendoProvider) else emptyList()

    fun byId(id: String): MusicProvider = everything.first { it.id == id }

    suspend fun search(q: String): SearchResults = coroutineScope {
        val results = enabled.map { p -> async { runCatching { p.search(q) } } }.awaitAll()
        val ok = results.mapNotNull { it.getOrNull() }
        if (ok.isEmpty()) throw (results.firstOrNull()?.exceptionOrNull() ?: IOException("Search failed"))
        // Prefer full-length sources when the same song appears in more than one catalogue.
        val tracks = ok.flatMap { it.tracks }
            .sortedBy { when (it.provider) { "audius" -> 0; "jamendo" -> 1; else -> 2 } }
            .distinctBy { "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" }
        val albums = ok.flatMap { it.albums }.distinctBy { "${it.provider}:${it.id}" }
        val artists = ok.flatMap { it.artists }.distinctBy { "${it.provider}:${it.id}" }
        SearchResults(tracks, albums, artists)
    }
}

/** Apple iTunes Search API: free metadata/artwork discovery only. Its 30-second previews are intentionally not playable in Pocket Tunr. */
object ITunesProvider : MusicProvider {
    override val id = "itunes"
    override val name = "Apple iTunes (metadata only; no full-length stream)"
    private const val B = "https://itunes.apple.com"

    private fun e(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun art(u: String?) = u?.takeIf { it.isNotEmpty() }?.replace("100x100bb", "600x600bb")
    private val cc get() = Prefs.country

    private fun song(o: JSONObject): Track? {
        if (o.optString("kind") != "song") return null
        return Track(
            key = "itunes:${o.optLong("trackId")}",
            title = o.optString("trackName"), artist = o.optString("artistName"),
            album = o.optString("collectionName"), artwork = art(o.optString("artworkUrl100")),
            streamUrl = null, downloadUrl = null, // Metadata/artwork only: never expose a 30-second preview as a full song.
            durationMs = o.optLong("trackTimeMillis"), genre = o.optString("primaryGenreName"),
            albumId = o.optLong("collectionId").takeIf { it != 0L }?.toString(),
            artistId = o.optLong("artistId").takeIf { it != 0L }?.toString(), provider = id
        )
    }

    private fun album(o: JSONObject): AlbumItem? {
        val cid = o.optLong("collectionId")
        if (cid == 0L) return null
        return AlbumItem(cid.toString(), id, o.optString("collectionName"), o.optString("artistName"), art(o.optString("artworkUrl100")))
    }

    private fun artist(o: JSONObject): ArtistItem? {
        val aid = o.optLong("artistId")
        if (aid == 0L || o.optString("artistName").isEmpty()) return null
        return ArtistItem(aid.toString(), id, o.optString("artistName"))
    }

    private suspend fun results(url: String): List<JSONObject> =
        JSONObject(Http.get(url)).optJSONArray("results")?.objects() ?: emptyList()

    override suspend fun search(q: String, limit: Int): SearchResults = coroutineScope {
        val s = async { results("$B/search?term=${e(q)}&media=music&entity=song&limit=$limit&country=$cc") }
        val a = async { results("$B/search?term=${e(q)}&media=music&entity=album&limit=12&country=$cc") }
        val r = async { results("$B/search?term=${e(q)}&media=music&entity=musicArtist&limit=8&country=$cc") }
        SearchResults(
            s.await().mapNotNull(::song),
            a.await().filter { it.optString("wrapperType") == "collection" }.mapNotNull(::album),
            r.await().mapNotNull(::artist)
        )
    }

    override suspend fun albumTracks(albumId: String): List<Track> =
        results("$B/lookup?id=$albumId&entity=song&country=$cc").mapNotNull(::song)

    override suspend fun artistTracks(artistId: String): List<Track> =
        results("$B/lookup?id=$artistId&entity=song&limit=30&country=$cc").mapNotNull(::song)

    private suspend fun feed(country: String, type: String, what: String): List<JSONObject> =
        JSONObject(Http.get("https://rss.applemarketingtools.com/api/v2/${country.lowercase()}/music/$type/25/$what.json"))
            .getJSONObject("feed").getJSONArray("results").objects()

    /** Apple's public "most played" chart for a country, resolved to playable preview tracks. */
    suspend fun chart(country: String): List<Track> {
        val ids = try {
            feed(country, "most-played", "songs").map { it.optString("id") }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emptyList()
        }
        if (ids.isEmpty()) return search("top hits").tracks
        return results("$B/lookup?id=${ids.joinToString(",")}&entity=song&country=${country.uppercase()}")
            .mapNotNull(::song).sortedBy { ids.indexOf(it.key.removePrefix("itunes:")) }
    }

    suspend fun albumFeed(country: String, type: String, fallbackQuery: String): List<AlbumItem> {
        val list = try {
            feed(country, type, "albums").map {
                AlbumItem(it.optString("id"), id, it.optString("name"), it.optString("artistName"), art(it.optString("artworkUrl100")))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emptyList()
        }
        return list.ifEmpty { search(fallbackQuery).albums }
    }
}

/** Jamendo: free, Creative-Commons, full-length tracks. Needs a free client ID (Settings). Downloads allowed per track. */
object JamendoProvider : MusicProvider {
    override val id = "jamendo"
    override val name = "Jamendo (free full-length tracks)"

    private fun e(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun url(path: String, params: String) =
        "https://api.jamendo.com/v3.0/$path/?client_id=${e(Prefs.jamendoId)}&format=json&limit=25" +
            "&audioformat=${Prefs.mp3Format}&audiodlformat=${Prefs.mp3Format}&imagesize=500&$params"

    private fun track(o: JSONObject) = Track(
        key = "jamendo:${o.getString("id")}", title = o.optString("name"), artist = o.optString("artist_name"),
        album = o.optString("album_name"),
        artwork = o.optString("album_image").ifEmpty { o.optString("image") }.ifEmpty { null },
        streamUrl = o.optString("audio").ifEmpty { null },
        downloadUrl = if (o.optBoolean("audiodownload_allowed")) o.optString("audiodownload").ifEmpty { null } else null,
        durationMs = o.optLong("duration") * 1000, genre = "",
        albumId = o.optString("album_id").ifEmpty { null }, artistId = o.optString("artist_id").ifEmpty { null },
        provider = id
    )

    private suspend fun list(params: String): List<Track> {
        val root = JSONObject(Http.get(url("tracks", params)))
        val h = root.optJSONObject("headers")
        if (h != null && h.optString("status") == "failed") throw IOException(h.optString("error_message", "Jamendo error"))
        return (root.optJSONArray("results") ?: JSONArray()).objects().map(::track)
    }

    suspend fun popular(): List<Track> = list("order=popularity_week")

    override suspend fun search(q: String, limit: Int): SearchResults {
        val t = list("search=${e(q)}")
        return SearchResults(
            t,
            t.filter { it.albumId != null }.distinctBy { it.albumId }
                .map { AlbumItem(it.albumId!!, id, it.album, it.artist, it.artwork) },
            t.filter { it.artistId != null }.distinctBy { it.artistId }.map { ArtistItem(it.artistId!!, id, it.artist) }
        )
    }

    override suspend fun albumTracks(albumId: String) = list("album_id=$albumId")
    override suspend fun artistTracks(artistId: String) = list("artist_id=$artistId&order=popularity_total")
}


/** Audius public catalogue. Search is read-only; playback uses Audius' track stream endpoint. */
object AudiusProvider : MusicProvider {
    override val id = "audius"
    override val name = "Audius"

    private const val B = "https://api.audius.co/v1"
    private fun e(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun track(o: JSONObject): Track {
        val user = o.optJSONObject("user") ?: JSONObject()
        val artwork = o.optJSONObject("artwork")
        val streamable = o.optBoolean("is_streamable", false)
        val trackId = o.optString("id")
        val userId = user.optString("id").ifEmpty { null }
        val albumId = o.optString("album_id").ifEmpty { null }
        return Track(
            key = "audius:$trackId",
            title = o.optString("title"),
            artist = user.optString("name").ifEmpty { o.optString("artist_name", "Unknown artist") },
            album = o.optString("album_name"),
            artwork = artwork?.optString("480x480").orEmpty().ifEmpty {
                artwork?.optString("150x150").orEmpty()
            }.ifEmpty { null },
            streamUrl = if (streamable && trackId.isNotEmpty()) "$B/tracks/$trackId/stream" else null,
            downloadUrl = null,
            durationMs = o.optLong("duration") * 1000L,
            genre = o.optString("genre"),
            albumId = albumId,
            artistId = userId,
            provider = id
        )
    }

    private fun tracks(root: JSONObject, query: String = ""): List<Track> {
        val data = root.optJSONArray("data") ?: root.optJSONArray("results") ?: JSONArray()
        val terms = query.lowercase().split(Regex("\\s+")).filter { it.length > 1 }
        val noise = Regex("\\b(remix|remixed|bootleg|mashup|nightcore|slowed|sped up|8d audio|karaoke|cover version|loop|teaser|preview|snippet)\\b", RegexOption.IGNORE_CASE)
        return data.objects()
            .filter { o ->
                val title = o.optString("title")
                val duration = o.optLong("duration")
                o.optBoolean("is_streamable", false) && duration in 60..900 &&
                    (!noise.containsMatchIn(title) || terms.any { it in setOf("remix", "cover", "karaoke", "instrumental") })
            }
            .sortedByDescending { o ->
                val title = o.optString("title").lowercase()
                val artist = (o.optJSONObject("user")?.optString("name") ?: "").lowercase()
                val relevance = terms.sumOf { term -> (if (title.contains(term)) 5 else 0) + (if (artist.contains(term)) 2 else 0) }
                relevance * 1_000_000L + o.optLong("play_count") + o.optLong("favorite_count") * 5 + o.optLong("repost_count") * 5
            }
            .take(30)
            .map(::track)
    }

    override suspend fun search(q: String, limit: Int): SearchResults {
        val root = JSONObject(Http.get("$B/tracks/search?query=${e(q)}&sort_method=relevant&limit=${limit.coerceAtMost(50)}"))
        val found = tracks(root, q)
        return SearchResults(
            tracks = found,
            albums = found.filter { it.albumId != null }.distinctBy { it.albumId }
                .map { AlbumItem(it.albumId!!, id, it.album, it.artist, it.artwork) },
            artists = found.filter { it.artistId != null }.distinctBy { it.artistId }
                .map { ArtistItem(it.artistId!!, id, it.artist) }
        )
    }

    override suspend fun albumTracks(albumId: String): List<Track> = emptyList()

    override suspend fun artistTracks(artistId: String): List<Track> {
        val root = JSONObject(Http.get("$B/users/${e(artistId)}/tracks?limit=25"))
        return tracks(root)
    }
}
