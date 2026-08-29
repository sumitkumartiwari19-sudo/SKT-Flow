package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val GUEST_USER_ID = "guest_local"

@Entity(
    tableName = "search_history",
    indices = [
        Index(value = ["userId", "timestamp"]),
        Index(value = ["userId", "query"])
    ]
)
data class SearchHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = GUEST_USER_ID,
    val query: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "play_history",
    indices = [
        Index(value = ["userId", "playedAt"]),
        Index(value = ["userId", "videoId"])
    ]
)
data class PlayHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = GUEST_USER_ID,
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlists",
    indices = [
        Index(value = ["userId", "createdAt"])
    ]
)
data class Playlist(
    @PrimaryKey(autoGenerate = true) val playlistId: Long = 0,
    val userId: String = GUEST_USER_ID,
    val playlistName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["userId", "playlistId", "videoId"],
    indices = [
        Index(value = ["userId", "playlistId", "position"])
    ]
)
data class PlaylistSong(
    val userId: String = GUEST_USER_ID,
    val playlistId: Long,
    val videoId: String,
    val position: Int,
    val title: String,
    val thumbnailUrl: String
)

@Entity(
    tableName = "home_cached_songs",
    primaryKeys = ["section", "videoId"],
    indices = [
        Index(value = ["section", "cachedAt"])
    ]
)
data class HomeCachedSong(
    val section: String,
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "local_favorites",
    primaryKeys = ["userId", "videoId"],
    indices = [
        Index(value = ["userId", "addedAt"])
    ]
)
data class LocalFavorite(
    val userId: String = GUEST_USER_ID,
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lyrics_cache",
    indices = [
        Index(value = ["timestamp"])
    ]
)
data class LyricsCache(
    @PrimaryKey val songId: String,
    val title: String,
    val artist: String,
    val lyrics: String,
    val isSynced: Boolean,
    val source: String,
    val timestamp: Long = System.currentTimeMillis(),
    val album: String? = null
)

@Entity(
    tableName = "downloaded_songs",
    primaryKeys = ["userId", "songId"],
    indices = [
        Index(value = ["userId", "downloadDate"]),
        Index(value = ["userId", "status"])
    ]
)
data class DownloadedSong(
    val userId: String = GUEST_USER_ID,
    val songId: String,
    val title: String,
    val artist: String,
    val localFilePath: String = "",
    val fileSizeBytes: Long = 0L,
    val downloadDate: Long = System.currentTimeMillis(),
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val status: String = "COMPLETED", // PENDING, DOWNLOADING, COMPLETED, FAILED
    val progressPercent: Int = 100,
    val isPlaylistDownload: Boolean = false,
    val playlistNameRef: String? = null
)

@Entity(
    tableName = "pending_sync_actions",
    indices = [
        Index(value = ["userId", "timestamp"])
    ]
)
data class PendingSyncAction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = GUEST_USER_ID,
    val actionType: String, // "LIKE", "UNLIKE", "PLAY", "CREATE_PLAYLIST", "DELETE_PLAYLIST", "ADD_TO_PLAYLIST", "REMOVE_FROM_PLAYLIST"
    val keyId: String,      // e.g., videoId or playlistId
    val playlistName: String? = null,
    val songTitle: String? = null,
    val songArtist: String? = null,
    val songThumbnail: String? = null,
    val songDuration: Long? = null,
    val timestamp: Long = System.currentTimeMillis()
)




