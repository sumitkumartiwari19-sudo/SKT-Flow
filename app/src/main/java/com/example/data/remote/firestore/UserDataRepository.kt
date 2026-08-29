package com.example.data.remote.firestore

import kotlinx.coroutines.flow.Flow

interface UserDataRepository {
    suspend fun createUserProfile(user: FirestoreUser)
    suspend fun getUserProfile(userId: String): FirestoreUser?
    
    fun getSyncedPlaylists(userId: String): Flow<List<FirestorePlaylist>>
    suspend fun savePlaylist(userId: String, playlist: FirestorePlaylist)
    suspend fun deletePlaylist(userId: String, playlistId: String)
    
    fun getFavorites(userId: String): Flow<List<FirestoreFavorite>>
    suspend fun addFavorite(userId: String, favorite: FirestoreFavorite)
    suspend fun removeFavorite(userId: String, videoId: String)
    
    fun getPlayHistory(userId: String): Flow<List<FirestoreHistoryEntry>>
    suspend fun addHistoryEntry(userId: String, entry: FirestoreHistoryEntry)
    suspend fun clearHistory(userId: String)
}
