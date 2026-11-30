package com.pockettunr.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Local user library, persisted as JSON in SharedPreferences (no database library needed). */
object Library {
    private lateinit var sp: SharedPreferences

    val liked = mutableStateListOf<Track>()
    val recents = mutableStateListOf<Track>()
    val downloads = mutableStateListOf<Track>()
    val playlists = mutableStateListOf<Playlist>()
    val albums = mutableStateListOf<AlbumItem>()
    val artists = mutableStateListOf<ArtistItem>()
    val searches = mutableStateListOf<String>()

    private fun readTracks(arr: JSONArray) = arr.objects().map { Track.fromJson(it) }

    fun init(c: Context) {
        sp = c.getSharedPreferences("library", Context.MODE_PRIVATE)
        runCatching { liked.addAll(readTracks(JSONArray(sp.getString("liked", "[]")))) }
        runCatching { recents.addAll(readTracks(JSONArray(sp.getString("recents", "[]")))) }
        runCatching { downloads.addAll(readTracks(JSONArray(sp.getString("downloads", "[]")))) }
        runCatching {
            JSONArray(sp.getString("playlists", "[]")).objects().forEach { o ->
                playlists.add(Playlist(o.getString("id"), o.getString("name"), readTracks(o.getJSONArray("tracks"))))
            }
        }
        runCatching { JSONArray(sp.getString("albums", "[]")).objects().forEach { albums.add(AlbumItem.fromJson(it)) } }
        runCatching { JSONArray(sp.getString("artists", "[]")).objects().forEach { artists.add(ArtistItem.fromJson(it)) } }
        runCatching {
            val a = JSONArray(sp.getString("searches", "[]"))
            for (i in 0 until a.length()) searches.add(a.getString(i))
        }
    }

    fun persist() {
        sp.edit()
            .putString("liked", JSONArray(liked.map { it.toJson() }).toString())
            .putString("recents", JSONArray(recents.map { it.toJson() }).toString())
            .putString("downloads", JSONArray(downloads.map { it.toJson() }).toString())
            .putString("albums", JSONArray(albums.map { it.toJson() }).toString())
            .putString("artists", JSONArray(artists.map { it.toJson() }).toString())
            .putString("searches", JSONArray(searches.toList()).toString())
            .putString(
                "playlists",
                JSONArray(playlists.map { p ->
                    JSONObject().put("id", p.id).put("name", p.name).put("tracks", JSONArray(p.tracks.map { it.toJson() }))
                }).toString()
            ).apply()
    }

    // Likes
    fun isLiked(t: Track) = liked.any { it.key == t.key }
    fun toggleLike(t: Track) {
        if (isLiked(t)) liked.removeAll { it.key == t.key } else liked.add(0, t)
        persist()
    }

    // Recents & searches
    fun addRecent(t: Track) {
        recents.removeAll { it.key == t.key }
        recents.add(0, t)
        while (recents.size > 30) recents.removeAt(recents.lastIndex)
        persist()
    }

    fun addSearch(q: String) {
        val s = q.trim()
        if (s.isEmpty()) return
        searches.removeAll { it.equals(s, true) }
        searches.add(0, s)
        while (searches.size > 10) searches.removeAt(searches.lastIndex)
        persist()
    }

    fun clearSearches() { searches.clear(); persist() }

    // Albums & artists
    fun hasAlbum(a: AlbumItem) = albums.any { it.id == a.id && it.provider == a.provider }
    fun toggleAlbum(a: AlbumItem) {
        if (hasAlbum(a)) albums.removeAll { it.id == a.id && it.provider == a.provider } else albums.add(0, a)
        persist()
    }

    fun follows(a: ArtistItem) = artists.any { it.id == a.id && it.provider == a.provider }
    fun toggleArtist(a: ArtistItem) {
        if (follows(a)) artists.removeAll { it.id == a.id && it.provider == a.provider } else artists.add(0, a)
        persist()
    }

    // Playlists
    fun createPlaylist(name: String): Playlist {
        val p = Playlist(UUID.randomUUID().toString(), name.trim().ifEmpty { "My playlist" }, emptyList())
        playlists.add(p); persist(); return p
    }

    private fun update(id: String, f: (Playlist) -> Playlist) {
        val i = playlists.indexOfFirst { it.id == id }
        if (i >= 0) { playlists[i] = f(playlists[i]); persist() }
    }

    fun renamePlaylist(id: String, name: String) = update(id) { it.copy(name = name.trim().ifEmpty { it.name }) }
    fun deletePlaylist(id: String) { playlists.removeAll { it.id == id }; persist() }
    fun addToPlaylist(id: String, t: Track) = update(id) { p ->
        if (p.tracks.any { it.key == t.key }) p else p.copy(tracks = p.tracks + t)
    }
    fun removeFromPlaylist(id: String, index: Int) = update(id) { p ->
        p.copy(tracks = p.tracks.toMutableList().also { if (index in it.indices) it.removeAt(index) })
    }
    fun moveInPlaylist(id: String, from: Int, to: Int) = update(id) { p ->
        if (from !in p.tracks.indices || to !in p.tracks.indices) p
        else p.copy(tracks = p.tracks.toMutableList().also { it.add(to, it.removeAt(from)) })
    }
}
