package com.example.data.remote.firestore

data class FirestoreUser(
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val createdAt: Long = 0L
)

data class FirestorePlaylist(
    val playlistId: String = "",
    val name: String = "",
    val songCount: Int = 0,
    val createdAt: Long = 0L
)

data class FirestoreFavorite(
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val addedAt: Long = 0L
)

data class FirestoreHistoryEntry(
    val historyId: String = "",
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val playedAt: Long = 0L
)
