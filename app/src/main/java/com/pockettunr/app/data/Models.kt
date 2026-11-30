package com.pockettunr.app.data

import org.json.JSONArray
import org.json.JSONObject

fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

data class Track(
    val key: String,
    val title: String,
    val artist: String,
    val album: String,
    val artwork: String?,
    val streamUrl: String?,
    val downloadUrl: String?,
    val durationMs: Long,
    val genre: String,
    val albumId: String?,
    val artistId: String?,
    val provider: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("key", key); put("title", title); put("artist", artist); put("album", album)
        put("artwork", artwork ?: ""); put("stream", streamUrl ?: ""); put("dl", downloadUrl ?: "")
        put("dur", durationMs); put("genre", genre)
        put("albumId", albumId ?: ""); put("artistId", artistId ?: ""); put("provider", provider)
    }

    companion object {
        fun fromJson(o: JSONObject) = Track(
            o.getString("key"), o.getString("title"), o.getString("artist"), o.getString("album"),
            o.optString("artwork").ifEmpty { null }, o.optString("stream").ifEmpty { null },
            o.optString("dl").ifEmpty { null }, o.optLong("dur"), o.optString("genre"),
            o.optString("albumId").ifEmpty { null }, o.optString("artistId").ifEmpty { null },
            o.optString("provider")
        )
    }
}

data class AlbumItem(val id: String, val provider: String, val name: String, val artist: String, val artwork: String?) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("provider", provider)
        .put("name", name).put("artist", artist).put("artwork", artwork ?: "")

    companion object {
        fun fromJson(o: JSONObject) = AlbumItem(
            o.getString("id"), o.getString("provider"), o.getString("name"),
            o.getString("artist"), o.optString("artwork").ifEmpty { null }
        )
    }
}

data class ArtistItem(val id: String, val provider: String, val name: String) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("provider", provider).put("name", name)

    companion object {
        fun fromJson(o: JSONObject) = ArtistItem(o.getString("id"), o.getString("provider"), o.getString("name"))
    }
}

data class Playlist(val id: String, val name: String, val tracks: List<Track>)

data class SearchResults(val tracks: List<Track>, val albums: List<AlbumItem>, val artists: List<ArtistItem>)
