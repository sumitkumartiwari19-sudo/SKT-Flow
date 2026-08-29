package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    // Search History
    @Query("SELECT * FROM search_history WHERE userId = :userId ORDER BY timestamp DESC LIMIT 30")
    fun getAllSearchHistory(userId: String): Flow<List<SearchHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(history: SearchHistory)

    @Query("SELECT * FROM search_history WHERE userId = :userId AND LOWER(query) = LOWER(:query) LIMIT 1")
    suspend fun getSearchHistoryByQuery(userId: String, query: String): SearchHistory?

    @Query("DELETE FROM search_history WHERE userId = :userId AND id = :id")
    suspend fun deleteSearchHistoryById(userId: String, id: Long)

    @Query("DELETE FROM search_history WHERE userId = :userId")
    suspend fun clearSearchHistory(userId: String)

    // Play History
    @Query("SELECT * FROM play_history WHERE userId = :userId ORDER BY playedAt DESC LIMIT 50")
    fun getRecentlyPlayed(userId: String): Flow<List<PlayHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayHistory(history: PlayHistory)

    @Query("SELECT * FROM play_history WHERE userId = :userId AND videoId = :videoId LIMIT 1")
    suspend fun getPlayHistoryByVideoId(userId: String, videoId: String): PlayHistory?

    @Query("DELETE FROM play_history WHERE userId = :userId AND videoId = :videoId")
    suspend fun deletePlayHistoryByVideoId(userId: String, videoId: String)

    @Query("SELECT * FROM play_history WHERE userId = :userId")
    suspend fun getAllPlayHistoryRaw(userId: String): List<PlayHistory>

    @Query("DELETE FROM play_history WHERE userId = :userId AND id = :id")
    suspend fun deletePlayHistoryById(userId: String, id: Long)

    @Query("DELETE FROM play_history WHERE userId = :userId")
    suspend fun clearRecentlyPlayed(userId: String)

    // Playlists
    @Query("SELECT * FROM playlists WHERE userId = :userId ORDER BY createdAt DESC")
    fun getAllPlaylists(userId: String): Flow<List<Playlist>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Query("DELETE FROM playlists WHERE userId = :userId AND playlistId = :playlistId")
    suspend fun deletePlaylistById(userId: String, playlistId: Long)

    // Playlist Songs
    @Query("SELECT * FROM playlist_songs WHERE userId = :userId AND playlistId = :playlistId ORDER BY position ASC")
    fun getSongsForPlaylist(userId: String, playlistId: Long): Flow<List<PlaylistSong>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSong(song: PlaylistSong)

    @Query("DELETE FROM playlist_songs WHERE userId = :userId AND playlistId = :playlistId AND videoId = :videoId")
    suspend fun deleteSongFromPlaylist(userId: String, playlistId: Long, videoId: String)

    @Query("DELETE FROM playlist_songs WHERE userId = :userId AND playlistId = :playlistId")
    suspend fun deleteSongsByPlaylistId(userId: String, playlistId: Long)

    // Home Cached Songs
    @Query("SELECT * FROM home_cached_songs WHERE section = :section ORDER BY cachedAt ASC")
    fun getCachedSongsBySection(section: String): Flow<List<HomeCachedSong>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeCachedSongs(songs: List<HomeCachedSong>)

    @Query("DELETE FROM home_cached_songs WHERE section = :section")
    suspend fun clearHomeCachedSongs(section: String)

    // Local Favorites (Liked Songs)
    @Query("SELECT * FROM local_favorites WHERE userId = :userId ORDER BY addedAt DESC")
    fun getLocalFavorites(userId: String): Flow<List<LocalFavorite>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalFavorite(favorite: LocalFavorite)

    @Query("DELETE FROM local_favorites WHERE userId = :userId AND videoId = :videoId")
    suspend fun deleteLocalFavorite(userId: String, videoId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM local_favorites WHERE userId = :userId AND videoId = :videoId LIMIT 1)")
    fun isLocalFavorite(userId: String, videoId: String): Flow<Boolean>

    // Lyrics Cache
    @Query("SELECT * FROM lyrics_cache WHERE songId = :songId LIMIT 1")
    suspend fun getCachedLyrics(songId: String): LyricsCache?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLyrics(lyrics: LyricsCache)

    // Downloaded Songs
    @Query("SELECT * FROM downloaded_songs WHERE userId = :userId ORDER BY downloadDate DESC")
    fun getAllDownloadedSongs(userId: String): Flow<List<DownloadedSong>>

    @Query("SELECT * FROM downloaded_songs WHERE userId = :userId AND songId = :songId LIMIT 1")
    suspend fun getDownloadedSong(userId: String, songId: String): DownloadedSong?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownloadedSong(song: DownloadedSong)

    @Query("DELETE FROM downloaded_songs WHERE userId = :userId AND songId = :songId")
    suspend fun deleteDownloadedSong(userId: String, songId: String)

    // Pending Sync Actions
    @Query("SELECT * FROM pending_sync_actions WHERE userId = :userId ORDER BY timestamp ASC")
    suspend fun getAllPendingSyncActions(userId: String): List<PendingSyncAction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingSyncAction(action: PendingSyncAction)

    @Query("DELETE FROM pending_sync_actions WHERE userId = :userId AND id = :id")
    suspend fun deletePendingSyncAction(userId: String, id: Long)

    @Query("DELETE FROM pending_sync_actions WHERE userId = :userId")
    suspend fun clearPendingSyncActions(userId: String)

    // Migration Helpers
    @Query("UPDATE playlists SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migratePlaylistsUserId(fromUserId: String, toUserId: String)

    @Query("UPDATE playlist_songs SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migratePlaylistSongsUserId(fromUserId: String, toUserId: String)

    @Query("UPDATE local_favorites SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateLocalFavoritesUserId(fromUserId: String, toUserId: String)

    @Query("UPDATE downloaded_songs SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateDownloadedSongsUserId(fromUserId: String, toUserId: String)

    @Query("UPDATE play_history SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migratePlayHistoryUserId(fromUserId: String, toUserId: String)

    @Query("UPDATE search_history SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateSearchHistoryUserId(fromUserId: String, toUserId: String)
}

