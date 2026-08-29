package com.example.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.ActionCodeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import android.util.Log

class AuthRepositoryImpl : AuthRepository {
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    
    private val _currentUserState = MutableStateFlow<FirebaseUser?>(null)
    override val currentUserState: StateFlow<FirebaseUser?> = _currentUserState.asStateFlow()
    
    init {
        try {
            Log.d("AuthRepositoryImpl", "Initializing AuthRepositoryImpl with Firebase API Key: ${auth.app.options.apiKey}")
            auth.addAuthStateListener { firebaseAuth ->
                _currentUserState.value = firebaseAuth.currentUser
            }
        } catch (e: Exception) {
            Log.e("AuthRepositoryImpl", "Firebase Auth initialization issue", e)
        }
    }
    
    override suspend fun loginWithEmail(email: String, password: String): AuthResult<FirebaseUser> {
        Log.d("AuthRepositoryImpl", "Attempting loginWithEmail for: $email (using API key: ${auth.app.options.apiKey})")
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val user = result.user
            if (user != null) {
                Log.d("AuthRepositoryImpl", "loginWithEmail SUCCESS: ${user.uid}")
                AuthResult.Success(user)
            } else {
                Log.e("AuthRepositoryImpl", "loginWithEmail FAILED: User object is null")
                AuthResult.Error("Failed to sign in. User is null.")
            }
        } catch (e: Exception) {
            logAuthException("loginWithEmail", e)
            AuthResult.Error(e.localizedMessage ?: "Email login failed.", e)
        }
    }
    
    override suspend fun signUpWithEmail(name: String, email: String, password: String): AuthResult<FirebaseUser> {
        Log.d("AuthRepositoryImpl", "Attempting signUpWithEmail for: $email (using API key: ${auth.app.options.apiKey})")
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user
            if (user != null) {
                val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()
                user.updateProfile(profileUpdates).await()
                Log.d("AuthRepositoryImpl", "signUpWithEmail SUCCESS: ${user.uid}")
                AuthResult.Success(user)
            } else {
                Log.e("AuthRepositoryImpl", "signUpWithEmail FAILED: User object is null")
                AuthResult.Error("Failed to create user account.")
            }
        } catch (e: Exception) {
            logAuthException("signUpWithEmail", e)
            AuthResult.Error(e.localizedMessage ?: "Email sign-up failed.", e)
        }
    }
    
    override suspend fun sendPasswordReset(email: String): AuthResult<Unit> {
        Log.d("AuthRepositoryImpl", "Attempting sendPasswordReset for: $email")
        return try {
            auth.sendPasswordResetEmail(email).await()
            Log.d("AuthRepositoryImpl", "sendPasswordReset SUCCESS for: $email")
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            logAuthException("sendPasswordReset", e)
            AuthResult.Error(e.localizedMessage ?: "Failed to send password reset email.", e)
        }
    }
    
    override suspend fun sendEmailLink(email: String): AuthResult<Unit> {
        Log.d("AuthRepositoryImpl", "Attempting sendEmailLink for: $email")
        return try {
            val actionCodeSettings = ActionCodeSettings.newBuilder()
                .setUrl("https://ais-pre-3gvefy7ratpj3g2emcwbxj-146958160764.asia-east1.run.app/login?email=$email")
                .setHandleCodeInApp(true)
                .setAndroidPackageName(
                    "com.aistudio.sktflow.music",
                    true,
                    "24"
                )
                .build()
                
            auth.sendSignInLinkToEmail(email, actionCodeSettings).await()
            Log.d("AuthRepositoryImpl", "sendEmailLink SUCCESS for: $email")
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            logAuthException("sendEmailLink", e)
            AuthResult.Error(e.localizedMessage ?: "Failed to send sign-in link.", e)
        }
    }
    
    override suspend fun signInWithEmailLink(email: String, emailLink: String): AuthResult<FirebaseUser> {
        Log.d("AuthRepositoryImpl", "Attempting signInWithEmailLink for: $email")
        return try {
            val result = auth.signInWithEmailLink(email, emailLink).await()
            val user = result.user
            if (user != null) {
                Log.d("AuthRepositoryImpl", "signInWithEmailLink SUCCESS: ${user.uid}")
                AuthResult.Success(user)
            } else {
                Log.e("AuthRepositoryImpl", "signInWithEmailLink FAILED: User is null")
                AuthResult.Error("Failed to authenticate with email link.")
            }
        } catch (e: Exception) {
            logAuthException("signInWithEmailLink", e)
            AuthResult.Error(e.localizedMessage ?: "Email link authentication failed.", e)
        }
    }
    
    override suspend fun loginWithGoogle(idToken: String): AuthResult<FirebaseUser> {
        val TAG = "GoogleSignInFlow"
        Log.d(TAG, "loginWithGoogle called with idToken (length: ${idToken.length})")
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            Log.d(TAG, "GoogleAuthProvider.getCredential created successfully. Calling FirebaseAuth.signInWithCredential()...")
            val result = auth.signInWithCredential(credential).await()
            val user = result.user
            if (user != null) {
                Log.d(TAG, "FirebaseAuth.signInWithCredential SUCCESS! User UID: ${user.uid}, Email: ${user.email}, Name: ${user.displayName}")
                AuthResult.Success(user)
            } else {
                Log.e(TAG, "FirebaseAuth.signInWithCredential FAILED: User returned is null")
                AuthResult.Error("Google sign-in failed during credential exchange: User is null.")
            }
        } catch (e: Exception) {
            val errorCode = (e as? FirebaseAuthException)?.errorCode ?: "UNKNOWN"
            Log.e(TAG, "FirebaseAuth.signInWithCredential EXCEPTION! Code: $errorCode | Type: ${e.javaClass.simpleName} | Message: ${e.message}", e)
            logAuthException("loginWithGoogle", e)
            AuthResult.Error(e.localizedMessage ?: "Google sign-in failed.", e)
        }
    }
    
    override suspend fun logout() {
        try {
            auth.signOut()
            Log.d("AuthRepositoryImpl", "logout SUCCESS")
        } catch (e: Exception) {
            Log.e("AuthRepositoryImpl", "Logout failed", e)
        }
    }

    private fun logAuthException(operation: String, e: Exception) {
        val errorCode = (e as? FirebaseAuthException)?.errorCode ?: "UNKNOWN"
        Log.e(
            "AuthRepositoryImpl",
            "Firebase Auth EXCEPTION in $operation | Code: $errorCode | Msg: ${e.message} | API Key: ${auth.app.options.apiKey}",
            e
        )
    }
}
