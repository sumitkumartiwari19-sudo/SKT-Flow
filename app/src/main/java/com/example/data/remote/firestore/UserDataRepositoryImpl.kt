package com.example.data.remote.firestore

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import android.util.Log

class UserDataRepositoryImpl : UserDataRepository {
    private val db: FirebaseFirestore by lazy {
        val firestore = FirebaseFirestore.getInstance()
        try {
            val settings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true)
                .build()
            firestore.firestoreSettings = settings
        } catch (e: Exception) {
            Log.d("UserDataRepositoryImpl", "Settings already configured or offline persistence error: ${e.message}")
        }
        firestore
    }

    override suspend fun createUserProfile(user: FirestoreUser) {
        try {
            db.collection("users").document(user.userId).set(user).await()
        } catch (e: Exception) {
            Log.e("UserDataRepositoryImpl", "Failed to create user profile: ${e.message}")
        }
    }

    override suspend fun getUserProfile(userId: String): FirestoreUser? {
        return try {
            val snapshot = db.collection("users").document(userId).get().await()
            snapshot.toObject(FirestoreUser::class.java)
        } catch (e: Exception) {
            Log.e("UserDataRepositoryImpl", "Failed to get user profile: ${e.message}")
            null
        }
    }

    override fun getSyncedPlaylists(userId: String): Flow<List<FirestorePlaylist>> = callbackFlow {
        val listener = db.collection("users").document(userId).collection("playlists")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val playlists = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(FirestorePlaylist::class.java)
                    }
                    trySend(playlists)
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun savePlaylist(userId: String, playlist: FirestorePlaylist) {
        try {
            db.collection("users").document(userId).collection("playlists")
                .document(playlist.playlistId).set(playlist).await()
        } catch (e: Exception) {
            Log.e("UserDataRepositoryImpl", "Failed to save playlist: ${e.message}")
        }
    }

    override suspend fun deletePlaylist(userId: String, playlistId: String) {
        try {
            db.collection("users").document(userId).collection("playlists")
                .document(playlistId).delete().await()
        } catch (e: Exception) {
            Log.e("UserDataRepositoryImpl", "Failed to delete playlist: ${e.message}")
        }
    }

    override fun getFavorites(userId: String): Flow<List<FirestoreFavorite>> = callbackFlow {
        val listener = db.collection("users").document(userId).collection("favorites")
            .orderBy("addedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val favorites = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(FirestoreFavorite::class.java)
                    }
                    trySend(favorites)
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addFavorite(userId: String, favorite: FirestoreFavorite) {
        try {
            db.collection("users").document(userId).collection("favorites")
                .document(favorite.videoId).set(favorite).await()
        } catch (e: Exception) {
            Log.e("UserDataRepositoryImpl", "Failed to add favorite: ${e.message}")
        }
    }

    override suspend fun removeFavorite(userId: String, videoId: String) {
        try {
            db.collection("users").document(userId).collection("favorites")
                .document(videoId).delete().await()
        } catch (e: Exception) {
            Log.e("UserDataRepositoryImpl", "Failed to remove favorite: ${e.message}")
        }
    }

    override fun getPlayHistory(userId: String): Flow<List<FirestoreHistoryEntry>> = callbackFlow {
        val listener = db.collection("users").document(userId).collection("history")
            .orderBy("playedAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val entries = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(FirestoreHistoryEntry::class.java)
                    }
                    trySend(entries)
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addHistoryEntry(userId: String, entry: FirestoreHistoryEntry) {
        try {
            db.collection("users").document(userId).collection("history")
                .document(entry.historyId).set(entry).await()
                
            val querySnapshot = db.collection("users").document(userId).collection("history")
                .orderBy("playedAt", Query.Direction.DESCENDING)
                .get().await()
                
            if (querySnapshot.size() > 20) {
                val documents = querySnapshot.documents
                for (i in 20 until documents.size) {
                    documents[i].reference.delete().await()
                }
            }
        } catch (e: Exception) {
            Log.e("UserDataRepositoryImpl", "Failed to add history entry: ${e.message}")
        }
    }

    override suspend fun clearHistory(userId: String) {
        try {
            val querySnapshot = db.collection("users").document(userId).collection("history").get().await()
            for (doc in querySnapshot.documents) {
                doc.reference.delete().await()
            }
        } catch (e: Exception) {
            Log.e("UserDataRepositoryImpl", "Failed to clear history: ${e.message}")
        }
    }
}
