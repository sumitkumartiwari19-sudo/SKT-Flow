package com.example.data.auth

import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.StateFlow

sealed class AuthResult<out T> {
    object Loading : AuthResult<Nothing>()
    data class Success<out T>(val data: T) : AuthResult<T>()
    data class Error(val message: String, val exception: Throwable? = null) : AuthResult<Nothing>()
}

interface AuthRepository {
    val currentUserState: StateFlow<FirebaseUser?>
    
    suspend fun loginWithEmail(email: String, password: String): AuthResult<FirebaseUser>
    suspend fun signUpWithEmail(name: String, email: String, password: String): AuthResult<FirebaseUser>
    suspend fun sendPasswordReset(email: String): AuthResult<Unit>
    suspend fun sendEmailLink(email: String): AuthResult<Unit>
    suspend fun signInWithEmailLink(email: String, emailLink: String): AuthResult<FirebaseUser>
    suspend fun loginWithGoogle(idToken: String): AuthResult<FirebaseUser>
    suspend fun logout()
}
