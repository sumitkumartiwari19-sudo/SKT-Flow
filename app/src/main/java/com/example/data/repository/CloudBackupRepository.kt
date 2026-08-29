package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.example.data.local.*
import com.example.data.model.Song
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CloudBackupRepository(
    private val context: Context,
    private val musicDao: MusicDao
) {
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    private val _isRestoring = MutableStateFlow(false)
    val isRestoring: StateFlow<Boolean> = _isRestoring.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncTime = MutableStateFlow<Long?>(System.currentTimeMillis())
    val lastSyncTime: StateFlow<Long?> = _lastSyncTime.asStateFlow()

    init {
        registerNetworkCallback()
    }

    private fun registerNetworkCallback() {
        try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    Log.d("CloudBackupRepository", "Network available, syncing pending actions...")
                    syncPendingActions()
                }
            })
        } catch (e: Exception) {
            Log.e("CloudBackupRepository", "Failed to register network callback", e)
        }
    }

    private fun isNetworkAvailable(): Boolean {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeNetwork = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    private fun getUserId(): String? {
        val uid = auth.currentUser?.uid
        return if (uid.isNullOrBlank()) null else uid
    }

    private fun executeOrQueue(
        actionType: String,
        keyId: String,
        actionBlock: suspend (String) -> Unit,
        createQueuePayload: (String) -> PendingSyncAction
    ) {
        val userId = getUserId() ?: return // Guest actions stay strictly local, no cloud sync queued
        val queuePayload = createQueuePayload(userId)

        repositoryScope.launch {
            if (isNetworkAvailable()) {
                try {
                    actionBlock(userId)
                } catch (e: Exception) {
                    Log.e("CloudBackupRepository", "Error executing action $actionType, queuing...", e)
                    musicDao.insertPendingSyncAction(queuePayload)
                }
            } else {
                Log.d("CloudBackupRepository", "Offline, queuing $actionType for user $userId...")
                musicDao.insertPendingSyncAction(queuePayload)
            }
        }
    }

    fun syncLikeSong(song: Song) {
        executeOrQueue(
            actionType = "LIKE",
            keyId = song.videoId,
            actionBlock = { userId ->
                val data = mapOf(
                    "songId" to song.videoId,
                    "title" to song.title,
                    "artist" to song.artist,
                    "thumbnailUrl" to song.thumbnailUrl,
                    "durationSeconds" to song.durationSeconds,
                    "likedAt" to System.currentTimeMillis()
                )
                firestore.collection("users").document(userId)
                    .collection("likedSongs").document(song.videoId)
                    .set(data, SetOptions.merge()).await()
            },
            createQueuePayload = { userId ->
                PendingSyncAction(
                    userId = userId,
                    actionType = "LIKE",
                    keyId = song.videoId,
                    songTitle = song.title,
                    songArtist = song.artist,
                    songThumbnail = song.thumbnailUrl,
                    songDuration = song.durationSeconds
                )
            }
        )
    }

    fun syncUnlikeSong(videoId: String) {
        executeOrQueue(
            actionType = "UNLIKE",
            keyId = videoId,
            actionBlock = { userId ->
                firestore.collection("users").document(userId)
                    .collection("likedSongs").document(videoId)
                    .delete().await()
            },
            createQueuePayload = { userId ->
                PendingSyncAction(
                    userId = userId,
                    actionType = "UNLIKE",
                    keyId = videoId
                )
            }
        )
    }

    fun syncPlayHistory(song: Song) {
        executeOrQueue(
            actionType = "PLAY",
            keyId = song.videoId,
            actionBlock = { userId ->
                val data = mapOf(
                    "songId" to song.videoId,
                    "title" to song.title,
                    "artist" to song.artist,
                    "thumbnailUrl" to song.thumbnailUrl,
                    "durationSeconds" to song.durationSeconds,
                    "playedAt" to System.currentTimeMillis()
                )
                firestore.collection("users").document(userId)
                    .collection("recentlyPlayed").document(song.videoId)
                    .set(data, SetOptions.merge()).await()
            },
            createQueuePayload = { userId ->
                PendingSyncAction(
                    userId = userId,
                    actionType = "PLAY",
                    keyId = song.videoId,
                    songTitle = song.title,
                    songArtist = song.artist,
                    songThumbnail = song.thumbnailUrl,
                    songDuration = song.durationSeconds
                )
            }
        )
    }

    fun syncCreatePlaylist(playlistId: Long, name: String) {
        executeOrQueue(
            actionType = "CREATE_PLAYLIST",
            keyId = playlistId.toString(),
            actionBlock = { userId ->
                val data = mapOf(
                    "playlistId" to playlistId,
                    "name" to name,
                    "createdAt" to System.currentTimeMillis(),
                    "songIds" to emptyList<Map<String, Any>>()
                )
                firestore.collection("users").document(userId)
                    .collection("playlists").document(playlistId.toString())
                    .set(data, SetOptions.merge()).await()
            },
            createQueuePayload = { userId ->
                PendingSyncAction(
                    userId = userId,
                    actionType = "CREATE_PLAYLIST",
                    keyId = playlistId.toString(),
                    playlistName = name
                )
            }
        )
    }

    fun syncDeletePlaylist(playlistId: Long) {
        executeOrQueue(
            actionType = "DELETE_PLAYLIST",
            keyId = playlistId.toString(),
            actionBlock = { userId ->
                firestore.collection("users").document(userId)
                    .collection("playlists").document(playlistId.toString())
                    .delete().await()
            },
            createQueuePayload = { userId ->
                PendingSyncAction(
                    userId = userId,
                    actionType = "DELETE_PLAYLIST",
                    keyId = playlistId.toString()
                )
            }
        )
    }

    fun syncPlaylistSongs(playlistId: Long, name: String) {
        executeOrQueue(
            actionType = "SYNC_PLAYLIST_SONGS",
            keyId = playlistId.toString(),
            actionBlock = { userId ->
                val songs = musicDao.getSongsForPlaylist(userId, playlistId).first()
                val songMaps = songs.map { song ->
                    mapOf(
                        "videoId" to song.videoId,
                        "title" to song.title,
                        "thumbnailUrl" to song.thumbnailUrl,
                        "position" to song.position
                    )
                }
                val data = mapOf(
                    "playlistId" to playlistId,
                    "name" to name,
                    "createdAt" to System.currentTimeMillis(),
                    "songIds" to songMaps,
                    "songs" to songMaps
                )
                firestore.collection("users").document(userId)
                    .collection("playlists").document(playlistId.toString())
                    .set(data, SetOptions.merge()).await()
            },
            createQueuePayload = { userId ->
                PendingSyncAction(
                    userId = userId,
                    actionType = "SYNC_PLAYLIST_SONGS",
                    keyId = playlistId.toString(),
                    playlistName = name
                )
            }
        )
    }

    fun forceBackupNow(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        val userId = getUserId()
        if (userId == null) {
            onComplete(false, "User not logged in")
            return
        }
        if (!isNetworkAvailable()) {
            onComplete(false, "No internet connection")
            return
        }

        _isSyncing.value = true
        repositoryScope.launch {
            try {
                // 1. Liked Songs
                val localLikes = musicDao.getLocalFavorites(userId).first()
                for (like in localLikes) {
                    val data = mapOf(
                        "songId" to like.videoId,
                        "title" to like.title,
                        "artist" to like.artist,
                        "thumbnailUrl" to like.thumbnailUrl,
                        "durationSeconds" to like.durationSeconds,
                        "likedAt" to like.addedAt
                    )
                    firestore.collection("users").document(userId)
                        .collection("likedSongs").document(like.videoId)
                        .set(data, SetOptions.merge()).await()
                }

                // 2. Play History
                val localHistory = musicDao.getRecentlyPlayed(userId).first()
                for (history in localHistory) {
                    val data = mapOf(
                        "songId" to history.videoId,
                        "title" to history.title,
                        "artist" to history.channelName,
                        "thumbnailUrl" to history.thumbnailUrl,
                        "playedAt" to history.playedAt
                    )
                    firestore.collection("users").document(userId)
                        .collection("recentlyPlayed").document(history.videoId)
                        .set(data, SetOptions.merge()).await()
                }

                // 3. Playlists and their songs
                val localPlaylists = musicDao.getAllPlaylists(userId).first()
                for (pl in localPlaylists) {
                    val plSongs = musicDao.getSongsForPlaylist(userId, pl.playlistId).first()
                    val songMaps = plSongs.map { song ->
                        mapOf(
                            "videoId" to song.videoId,
                            "title" to song.title,
                            "thumbnailUrl" to song.thumbnailUrl,
                            "position" to song.position
                        )
                    }
                    val data = mapOf(
                        "playlistId" to pl.playlistId,
                        "name" to pl.playlistName,
                        "createdAt" to pl.createdAt,
                        "songIds" to songMaps,
                        "songs" to songMaps
                    )
                    firestore.collection("users").document(userId)
                        .collection("playlists").document(pl.playlistId.toString())
                        .set(data, SetOptions.merge()).await()
                }

                _isSyncing.value = false
                _lastSyncTime.value = System.currentTimeMillis()
                onComplete(true, "Backup completed successfully!")
            } catch (e: Exception) {
                Log.e("CloudBackupRepository", "Force backup failed", e)
                _isSyncing.value = false
                onComplete(false, "Backup failed: ${e.message}")
            }
        }
    }

    fun restoreFromCloud(explicitUserId: String? = null, onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        val userId = explicitUserId ?: getUserId()
        if (userId.isNullOrBlank()) {
            onComplete(false, "User not logged in")
            return
        }
        if (!isNetworkAvailable()) {
            onComplete(false, "No internet connection")
            return
        }

        _isRestoring.value = true
        repositoryScope.launch {
            try {
                Log.d("CloudBackupRepository", "Starting restore for userId=$userId")
                val likedSnapshot = firestore.collection("users").document(userId)
                    .collection("likedSongs").get().await()

                val historySnapshot = firestore.collection("users").document(userId)
                    .collection("recentlyPlayed").get().await()

                val playlistsSnapshot = firestore.collection("users").document(userId)
                    .collection("playlists").get().await()

                if (likedSnapshot.isEmpty && historySnapshot.isEmpty && playlistsSnapshot.isEmpty) {
                    _isRestoring.value = false
                    onComplete(true, "No backup data found on the cloud for this user.")
                    return@launch
                }

                // Restore Liked Songs
                for (doc in likedSnapshot.documents) {
                    val songId = doc.getString("songId") ?: doc.id
                    val title = doc.getString("title") ?: "Unknown"
                    val artist = doc.getString("artist") ?: "Unknown"
                    val thumbnailUrl = doc.getString("thumbnailUrl") ?: ""
                    val durationSeconds = doc.getLong("durationSeconds") ?: 0L
                    val likedAt = doc.getLong("likedAt") ?: System.currentTimeMillis()

                    musicDao.insertLocalFavorite(
                        LocalFavorite(
                            userId = userId,
                            videoId = songId,
                            title = title,
                            artist = artist,
                            thumbnailUrl = thumbnailUrl,
                            durationSeconds = durationSeconds,
                            addedAt = likedAt
                        )
                    )
                }

                // Restore Play History
                for (doc in historySnapshot.documents) {
                    val songId = doc.getString("songId") ?: doc.id
                    val title = doc.getString("title") ?: "Unknown"
                    val artist = doc.getString("artist") ?: "Unknown"
                    val thumbnailUrl = doc.getString("thumbnailUrl") ?: ""
                    val playedAt = doc.getLong("playedAt") ?: System.currentTimeMillis()

                    musicDao.insertPlayHistory(
                        PlayHistory(
                            userId = userId,
                            videoId = songId,
                            title = title,
                            channelName = artist,
                            thumbnailUrl = thumbnailUrl,
                            playedAt = playedAt
                        )
                    )
                }

                // Restore Playlists and their songs
                for (doc in playlistsSnapshot.documents) {
                    val playlistId = doc.getLong("playlistId") ?: doc.id.toLongOrNull() ?: System.currentTimeMillis()
                    val playlistName = doc.getString("name") ?: doc.getString("playlistName") ?: "Playlist"
                    val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()

                    musicDao.insertPlaylist(
                        Playlist(
                            userId = userId,
                            playlistId = playlistId,
                            playlistName = playlistName,
                            createdAt = createdAt
                        )
                    )

                    val songsList = doc.get("songIds") as? List<Map<String, Any>>
                        ?: doc.get("songs") as? List<Map<String, Any>>
                    songsList?.forEach { songMap ->
                        val videoId = songMap["videoId"] as? String ?: ""
                        val title = songMap["title"] as? String ?: "Unknown"
                        val thumbnailUrl = songMap["thumbnailUrl"] as? String ?: ""
                        val position = (songMap["position"] as? Long)?.toInt() ?: 0

                        if (videoId.isNotEmpty()) {
                            musicDao.insertPlaylistSong(
                                PlaylistSong(
                                    userId = userId,
                                    playlistId = playlistId,
                                    videoId = videoId,
                                    position = position,
                                    title = title,
                                    thumbnailUrl = thumbnailUrl
                                )
                            )
                        }
                    }
                }

                _isRestoring.value = false
                _lastSyncTime.value = System.currentTimeMillis()
                onComplete(true, "Data restored successfully!")
            } catch (e: Exception) {
                Log.e("CloudBackupRepository", "Restore failed", e)
                _isRestoring.value = false
                onComplete(false, "Restore failed: ${e.message}")
            }
        }
    }

    fun syncPendingActions() {
        val userId = getUserId() ?: return
        if (!isNetworkAvailable()) return

        repositoryScope.launch {
            try {
                val pending = musicDao.getAllPendingSyncActions(userId)
                if (pending.isEmpty()) return@launch

                Log.d("CloudBackupRepository", "Processing ${pending.size} pending sync actions for user $userId...")
                for (action in pending) {
                    try {
                        when (action.actionType) {
                            "LIKE" -> {
                                val data = mapOf(
                                    "songId" to action.keyId,
                                    "title" to (action.songTitle ?: "Unknown"),
                                    "artist" to (action.songArtist ?: "Unknown"),
                                    "thumbnailUrl" to (action.songThumbnail ?: ""),
                                    "durationSeconds" to (action.songDuration ?: 0L),
                                    "likedAt" to action.timestamp
                                )
                                firestore.collection("users").document(userId)
                                    .collection("likedSongs").document(action.keyId)
                                    .set(data, SetOptions.merge()).await()
                            }
                            "UNLIKE" -> {
                                firestore.collection("users").document(userId)
                                    .collection("likedSongs").document(action.keyId)
                                    .delete().await()
                            }
                            "PLAY" -> {
                                val data = mapOf(
                                    "songId" to action.keyId,
                                    "title" to (action.songTitle ?: "Unknown"),
                                    "artist" to (action.songArtist ?: "Unknown"),
                                    "thumbnailUrl" to (action.songThumbnail ?: ""),
                                    "playedAt" to action.timestamp
                                )
                                firestore.collection("users").document(userId)
                                    .collection("recentlyPlayed").document(action.keyId)
                                    .set(data, SetOptions.merge()).await()
                            }
                            "CREATE_PLAYLIST" -> {
                                val data = mapOf(
                                    "playlistId" to action.keyId.toLong(),
                                    "name" to (action.playlistName ?: "Playlist"),
                                    "createdAt" to action.timestamp,
                                    "songIds" to emptyList<Map<String, Any>>()
                                )
                                firestore.collection("users").document(userId)
                                    .collection("playlists").document(action.keyId)
                                    .set(data, SetOptions.merge()).await()
                            }
                            "DELETE_PLAYLIST" -> {
                                firestore.collection("users").document(userId)
                                    .collection("playlists").document(action.keyId)
                                    .delete().await()
                            }
                            "SYNC_PLAYLIST_SONGS" -> {
                                val playlistId = action.keyId.toLong()
                                val name = action.playlistName ?: "Playlist"
                                val plSongs = musicDao.getSongsForPlaylist(userId, playlistId).first()
                                val songMaps = plSongs.map { song ->
                                    mapOf(
                                        "videoId" to song.videoId,
                                        "title" to song.title,
                                        "thumbnailUrl" to song.thumbnailUrl,
                                        "position" to song.position
                                    )
                                }
                                val data = mapOf(
                                    "playlistId" to playlistId,
                                    "name" to name,
                                    "createdAt" to action.timestamp,
                                    "songIds" to songMaps,
                                    "songs" to songMaps
                                )
                                firestore.collection("users").document(userId)
                                    .collection("playlists").document(action.keyId)
                                    .set(data, SetOptions.merge()).await()
                            }
                        }
                        musicDao.deletePendingSyncAction(userId, action.id)
                    } catch (e: Exception) {
                        Log.e("CloudBackupRepository", "Failed to sync pending action ${action.id}", e)
                        break
                    }
                }
            } catch (e: Exception) {
                Log.e("CloudBackupRepository", "Error processing pending sync queue", e)
            }
        }
    }
}

