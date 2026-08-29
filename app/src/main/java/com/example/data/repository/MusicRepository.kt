package com.example.data.repository

import android.util.Log
import com.example.data.local.*
import com.example.data.model.Song
import com.example.data.remote.NewPipeExtractorRepository
import com.example.data.remote.Resource
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

data class FeaturedPlaylist(
    val title: String,
    val artistName: String,
    val songs: List<Song>,
    val thumbnailUrl: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class MusicRepository(private val musicDao: MusicDao) {

    private val extractor = NewPipeExtractorRepository.getInstance()
    private val auth by lazy { FirebaseAuth.getInstance() }

    private fun getInitialUserId(): String {
        return auth.currentUser?.uid ?: GUEST_USER_ID
    }

    val currentUserId = MutableStateFlow<String>(getInitialUserId())

    fun updateActiveUserId(userId: String?) {
        val target = if (userId.isNullOrBlank()) GUEST_USER_ID else userId
        if (currentUserId.value != target) {
            currentUserId.value = target
            Log.d("MusicRepository", "Active userId switched to $target")
        }
    }

    suspend fun migrateLegacyGuestDataToUser(targetUserId: String) {
        if (targetUserId.isBlank() || targetUserId == GUEST_USER_ID) return
        try {
            Log.d("MusicRepository", "Migrating legacy guest_local data to user $targetUserId")
            musicDao.migratePlaylistsUserId(GUEST_USER_ID, targetUserId)
            musicDao.migratePlaylistSongsUserId(GUEST_USER_ID, targetUserId)
            musicDao.migrateLocalFavoritesUserId(GUEST_USER_ID, targetUserId)
            musicDao.migrateDownloadedSongsUserId(GUEST_USER_ID, targetUserId)
            musicDao.migratePlayHistoryUserId(GUEST_USER_ID, targetUserId)
            musicDao.migrateSearchHistoryUserId(GUEST_USER_ID, targetUserId)
        } catch (e: Exception) {
            Log.e("MusicRepository", "Error migrating legacy data", e)
        }
    }

    // Search History
    val searchHistory: Flow<List<SearchHistory>> = currentUserId.flatMapLatest { uid ->
        musicDao.getAllSearchHistory(uid)
    }

    suspend fun insertSearchHistory(query: String) {
        val uid = currentUserId.value
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            val existing = musicDao.getSearchHistoryByQuery(uid, trimmed)
            if (existing != null) {
                musicDao.insertSearchHistory(existing.copy(timestamp = System.currentTimeMillis()))
            } else {
                musicDao.insertSearchHistory(SearchHistory(userId = uid, query = trimmed))
            }
        }
    }

    suspend fun deleteSearchHistory(id: Long) {
        musicDao.deleteSearchHistoryById(currentUserId.value, id)
    }

    suspend fun clearSearchHistory() {
        musicDao.clearSearchHistory(currentUserId.value)
    }

    // Play History
    val recentlyPlayed: Flow<List<PlayHistory>> = currentUserId.flatMapLatest { uid ->
        musicDao.getRecentlyPlayed(uid)
    }

    suspend fun insertPlayHistory(song: Song) {
        val uid = currentUserId.value
        musicDao.deletePlayHistoryByVideoId(uid, song.videoId)
        musicDao.insertPlayHistory(
            PlayHistory(
                userId = uid,
                videoId = song.videoId,
                title = song.title,
                channelName = song.artist,
                thumbnailUrl = song.thumbnailUrl,
                playedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearRecentlyPlayed() {
        musicDao.clearRecentlyPlayed(currentUserId.value)
    }

    suspend fun deletePlayHistoryByVideoId(videoId: String) {
        musicDao.deletePlayHistoryByVideoId(currentUserId.value, videoId)
    }

    suspend fun cleanDuplicatePlayHistory() {
        try {
            val uid = currentUserId.value
            val allHistory = musicDao.getAllPlayHistoryRaw(uid)
            val grouped = allHistory.groupBy { it.videoId }
            for ((videoId, entries) in grouped) {
                if (entries.size > 1) {
                    val sorted = entries.sortedByDescending { it.playedAt }
                    val toDelete = sorted.drop(1)
                    for (entry in toDelete) {
                        musicDao.deletePlayHistoryById(uid, entry.id)
                    }
                    Log.d("MusicRepository", "Cleaned up ${toDelete.size} duplicate entries for videoId $videoId")
                }
            }
        } catch (e: Exception) {
            Log.e("MusicRepository", "Failed to clean duplicate play history", e)
        }
    }

    // Playlists
    val playlists: Flow<List<Playlist>> = currentUserId.flatMapLatest { uid ->
        musicDao.getAllPlaylists(uid)
    }

    suspend fun createPlaylist(name: String): Long {
        val uid = currentUserId.value
        return musicDao.insertPlaylist(Playlist(userId = uid, playlistName = name))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        val uid = currentUserId.value
        musicDao.deleteSongsByPlaylistId(uid, playlistId)
        musicDao.deletePlaylistById(uid, playlistId)
    }

    // Playlist Songs
    fun getSongsForPlaylist(playlistId: Long): Flow<List<Song>> {
        return currentUserId.flatMapLatest { uid ->
            musicDao.getSongsForPlaylist(uid, playlistId).map { playlistSongs ->
                playlistSongs.map { playlistSong ->
                    Song(
                        videoId = playlistSong.videoId,
                        title = playlistSong.title,
                        artist = "Playlist track",
                        thumbnailUrl = playlistSong.thumbnailUrl,
                        durationSeconds = 0
                    )
                }
            }
        }.distinctUntilChanged()
    }

    suspend fun addSongToPlaylist(playlistId: Long, song: Song, position: Int) {
        val uid = currentUserId.value
        musicDao.insertPlaylistSong(
            PlaylistSong(
                userId = uid,
                playlistId = playlistId,
                videoId = song.videoId,
                position = position,
                title = song.title,
                thumbnailUrl = song.thumbnailUrl
            )
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, videoId: String) {
        musicDao.deleteSongFromPlaylist(currentUserId.value, playlistId, videoId)
    }

    // Home Cached Songs
    fun getCachedSongsBySection(section: String): Flow<List<Song>> {
        return musicDao.getCachedSongsBySection(section).map { cachedList ->
            cachedList.map { cached ->
                Song(
                    videoId = cached.videoId,
                    title = cached.title,
                    artist = cached.artist,
                    thumbnailUrl = cached.thumbnailUrl,
                    durationSeconds = cached.durationSeconds
                )
            }
        }
    }

    suspend fun getCachedSongsRaw(section: String): List<HomeCachedSong> {
        return musicDao.getCachedSongsBySection(section).first()
    }

    suspend fun cacheSongsForSection(section: String, songs: List<Song>) {
        musicDao.clearHomeCachedSongs(section)
        val cachedEntities = songs.map { song ->
            HomeCachedSong(
                section = section,
                videoId = song.videoId,
                title = song.title,
                artist = song.artist,
                thumbnailUrl = song.thumbnailUrl,
                durationSeconds = song.durationSeconds
            )
        }
        musicDao.insertHomeCachedSongs(cachedEntities)
    }

    suspend fun cacheHomeCachedSongEntities(section: String, entities: List<HomeCachedSong>) {
        musicDao.clearHomeCachedSongs(section)
        musicDao.insertHomeCachedSongs(entities)
    }

    // Local Favorites (Liked Songs)
    val localFavorites: Flow<List<Song>> = currentUserId.flatMapLatest { uid ->
        musicDao.getLocalFavorites(uid).map { favoriteList ->
            favoriteList.map { fav ->
                Song(
                    videoId = fav.videoId,
                    title = fav.title,
                    artist = fav.artist,
                    thumbnailUrl = fav.thumbnailUrl,
                    durationSeconds = fav.durationSeconds
                )
            }
        }
    }

    suspend fun insertLocalFavorite(song: Song) {
        val uid = currentUserId.value
        musicDao.insertLocalFavorite(
            LocalFavorite(
                userId = uid,
                videoId = song.videoId,
                title = song.title,
                artist = song.artist,
                thumbnailUrl = song.thumbnailUrl,
                durationSeconds = song.durationSeconds
            )
        )
    }

    suspend fun deleteLocalFavorite(videoId: String) {
        musicDao.deleteLocalFavorite(currentUserId.value, videoId)
    }

    fun isLocalFavorite(videoId: String): Flow<Boolean> = currentUserId.flatMapLatest { uid ->
        musicDao.isLocalFavorite(uid, videoId)
    }

    // Downloaded Songs
    val downloadedSongs: Flow<List<DownloadedSong>> = currentUserId.flatMapLatest { uid ->
        musicDao.getAllDownloadedSongs(uid)
    }

    suspend fun getDownloadedSong(songId: String): DownloadedSong? =
        musicDao.getDownloadedSong(currentUserId.value, songId)

    suspend fun insertDownloadedSong(download: DownloadedSong) {
        val songWithUser = if (download.userId.isBlank()) download.copy(userId = currentUserId.value) else download
        musicDao.insertDownloadedSong(songWithUser)
    }

    suspend fun deleteDownloadedSong(songId: String) =
        musicDao.deleteDownloadedSong(currentUserId.value, songId)

    suspend fun fetchTrendingForYou(recentlyPlayedHistory: List<PlayHistory>): List<Song> {
        val popularArtists = listOf("Arijit Singh", "Shreya Ghoshal", "Diljit Dosanjh", "Pritam", "Atif Aslam", "A.R. Rahman")
        if (recentlyPlayedHistory.isEmpty()) {
            val randomArtist = popularArtists.random()
            val fallbackResult = extractor.searchSongs("$randomArtist songs", filterIndividual = true)
            return if (fallbackResult is Resource.Success) fallbackResult.data.take(12) else emptyList()
        }

        val topArtistItems = recentlyPlayedHistory
            .groupBy { it.channelName }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
            .take(5)

        val allTrendingSongs = mutableListOf<Song>()
        coroutineScope {
            val jobs = topArtistItems.map { entry ->
                async {
                    try {
                        val artistName = entry.key
                        val representativeSong = recentlyPlayedHistory.firstOrNull { it.channelName == artistName }
                        if (representativeSong != null) {
                            val relatedResult = extractor.getRelatedSongs(representativeSong.videoId, filterIndividual = true)
                            if (relatedResult is Resource.Success && relatedResult.data.isNotEmpty()) {
                                relatedResult.data
                            } else {
                                val searchResult = extractor.searchSongs("$artistName songs", filterIndividual = true)
                                if (searchResult is Resource.Success) searchResult.data else emptyList()
                            }
                        } else emptyList()
                    } catch (e: Exception) {
                        Log.e("MusicRepository", "Failed to fetch related for artist ${entry.key}", e)
                        emptyList()
                    }
                }
            }
            jobs.awaitAll().forEach { songs ->
                allTrendingSongs.addAll(songs)
            }
        }

        if (allTrendingSongs.size < 5 && topArtistItems.isNotEmpty()) {
            val fallbackSongs = mutableListOf<Song>()
            coroutineScope {
                val jobs = topArtistItems.take(2).map { entry ->
                    async {
                        try {
                            val artistName = entry.key
                            val result = extractor.searchSongs("$artistName song", filterIndividual = true)
                            if (result is Resource.Success) result.data else emptyList()
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }
                }
                jobs.awaitAll().forEach { fallbackSongs.addAll(it) }
            }
            allTrendingSongs.addAll(fallbackSongs)
        }

        val distinctSongs = mutableListOf<Song>()
        val channelCounts = mutableMapOf<String, Int>()
        for (song in allTrendingSongs.distinctBy { it.videoId }) {
            val channel = song.artist.trim().lowercase()
            val count = channelCounts.getOrDefault(channel, 0)
            if (count < 2) {
                distinctSongs.add(song)
                channelCounts[channel] = count + 1
            }
        }

        return distinctSongs.take(30)
    }

    suspend fun fetchFeaturedPlaylists(recentlyPlayedHistory: List<PlayHistory>): List<FeaturedPlaylist> {
        val popularArtists = listOf("Arijit Singh", "Shreya Ghoshal", "Diljit Dosanjh", "Pritam", "Atif Aslam", "A.R. Rahman")
        val historyToUse = if (recentlyPlayedHistory.isEmpty()) {
            popularArtists.shuffled().take(3)
        } else {
            recentlyPlayedHistory
                .groupBy { it.channelName }
                .mapValues { it.value.size }
                .entries
                .sortedByDescending { it.value }
                .take(3)
                .map { it.key }
        }

        val playlists = mutableListOf<FeaturedPlaylist>()

        coroutineScope {
            val jobs = historyToUse.mapIndexed { index, artistName ->
                async {
                    try {
                        val searchResult = extractor.searchSongs("$artistName songs", filterIndividual = true, desiredCount = 80)
                        if (searchResult is Resource.Success && searchResult.data.isNotEmpty()) {
                            val songs = searchResult.data.take(80)
                            val thumb = songs.firstOrNull()?.thumbnailUrl ?: ""
                            val mixTitle = if (index == 0) "Presenting $artistName" else "$artistName Mix"
                            FeaturedPlaylist(
                                title = mixTitle,
                                artistName = artistName,
                                songs = songs,
                                thumbnailUrl = thumb
                            )
                        } else null
                    } catch (e: Exception) {
                        Log.e("MusicRepository", "Failed to fetch playlist for artist $artistName", e)
                        null
                    }
                }
            }
            jobs.awaitAll().filterNotNull().forEach {
                playlists.add(it)
            }
        }
        return playlists
    }

    suspend fun fetchNewReleases(): List<Song> {
        val query1 = "latest hindi songs 2026"
        val query2 = "latest punjabi songs 2026"
        val list = mutableListOf<Song>()
        coroutineScope {
            val res1 = async { extractor.searchSongs(query1, filterIndividual = true, desiredCount = 50) }
            val res2 = async { extractor.searchSongs(query2, filterIndividual = true, desiredCount = 50) }
            listOf(res1.await(), res2.await()).forEach { searchResult ->
                if (searchResult is Resource.Success) {
                    list.addAll(searchResult.data)
                }
            }
        }

        if (list.size < 30) {
            val cleanArtists = listOf("Arijit Singh", "Diljit Dosanjh", "Pritam", "Shreya Ghoshal")
            coroutineScope {
                val jobs = cleanArtists.map { artist ->
                    async {
                        try {
                            val result = extractor.searchSongs("$artist new song 2026", filterIndividual = true, desiredCount = 20)
                            if (result is Resource.Success) result.data else emptyList()
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }
                }
                jobs.awaitAll().forEach { list.addAll(it) }
            }
        }

        return list.distinctBy { it.videoId }.take(80)
    }
}


