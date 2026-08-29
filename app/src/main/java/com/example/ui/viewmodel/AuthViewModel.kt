package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SktFlowApplication
import com.example.data.auth.AuthResult
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import android.util.Log

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SktFlowApplication
    private val authRepository = app.authRepository
    private val userDataRepository = app.userDataRepository

    val currentUser: StateFlow<FirebaseUser?> = authRepository.currentUserState

    private val _authState = MutableStateFlow<AuthResult<FirebaseUser>?>(null)
    val authState: StateFlow<AuthResult<FirebaseUser>?> = _authState.asStateFlow()

    fun resetAuthState() {
        _authState.value = null
    }

    fun setAuthError(message: String) {
        _authState.value = AuthResult.Error(message)
    }

    fun loginWithEmail(email: String, password: String) {
        _authState.value = AuthResult.Loading
        viewModelScope.launch {
            val result = authRepository.loginWithEmail(email, password)
            _authState.value = result
            if (result is AuthResult.Success) {
                syncUserProfile(result.data)
            }
        }
    }

    fun signUpWithEmail(name: String, email: String, password: String) {
        _authState.value = AuthResult.Loading
        viewModelScope.launch {
            val result = authRepository.signUpWithEmail(name, email, password)
            _authState.value = result
            if (result is AuthResult.Success) {
                syncUserProfile(result.data, name)
            }
        }
    }

    fun sendPasswordReset(email: String, onResult: (AuthResult<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = authRepository.sendPasswordReset(email)
            onResult(result)
        }
    }

    fun sendEmailLink(email: String, onResult: (AuthResult<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = authRepository.sendEmailLink(email)
            onResult(result)
        }
    }

    fun signInWithEmailLink(email: String, link: String) {
        _authState.value = AuthResult.Loading
        viewModelScope.launch {
            val result = authRepository.signInWithEmailLink(email, link)
            _authState.value = result
            if (result is AuthResult.Success) {
                syncUserProfile(result.data)
            }
        }
    }

    fun loginWithGoogle(idToken: String) {
        _authState.value = AuthResult.Loading
        viewModelScope.launch {
            val result = authRepository.loginWithGoogle(idToken)
            _authState.value = result
            if (result is AuthResult.Success) {
                syncUserProfile(result.data)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _authState.value = null
        }
    }

    private fun syncUserProfile(user: FirebaseUser, fallbackName: String = "") {
        viewModelScope.launch {
            val profile = com.example.data.remote.firestore.FirestoreUser(
                userId = user.uid,
                name = user.displayName ?: fallbackName.ifEmpty { "User ${user.uid.take(5)}" },
                email = user.email ?: "",
                photoUrl = user.photoUrl?.toString() ?: "",
                createdAt = System.currentTimeMillis()
            )
            userDataRepository.createUserProfile(profile)
            
            // Auto-restore database from Cloud
            try {
                app.cloudBackupRepository.restoreFromCloud { success, msg ->
                    Log.d("AuthViewModel", "Auto-restore result: success=$success, message=$msg")
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Auto-restore triggered error", e)
            }
        }
    }
}
