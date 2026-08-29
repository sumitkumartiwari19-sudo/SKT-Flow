package com.example.data.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

sealed class GoogleSignInHelperResult {
    data class Success(val idToken: String) : GoogleSignInHelperResult()
    data class Error(val message: String) : GoogleSignInHelperResult()
    object Cancelled : GoogleSignInHelperResult()
}

class GoogleSignInHelper(private val context: Context) {
    private val credentialManager = CredentialManager.create(context)

    suspend fun getGoogleIdToken(): GoogleSignInHelperResult {
        val TAG = "GoogleSignInFlow"

        // Dynamically retrieve Web Client ID from string resources (generated from google-services.json) or fallback
        val webClientId = try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) {
                val found = context.getString(resId)
                Log.d(TAG, "Retrieved default_web_client_id from string resources: $found")
                found
            } else {
                Log.w(TAG, "default_web_client_id string resource not found. Using fallback Web Client ID.")
                "1069872154774-se8tlnkkh3mjjvukcki73dis6ah0767t.apps.googleusercontent.com"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error looking up default_web_client_id string resource", e)
            "1069872154774-se8tlnkkh3mjjvukcki73dis6ah0767t.apps.googleusercontent.com"
        }

        Log.d(TAG, "Starting Google Sign-In request with Web Client ID: '$webClientId'")

        // First attempt with GetSignInWithGoogleOption
        try {
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            Log.d(TAG, "Requesting GetSignInWithGoogleOption prompt via CredentialManager...")
            val result = credentialManager.getCredential(context, request)
            val credential = result.credential

            Log.d(TAG, "Credential response received via GetSignInWithGoogleOption. Type: ${credential.type}")

            if (credential is GoogleIdTokenCredential) {
                val token = credential.idToken
                Log.d(TAG, "GoogleIdTokenCredential retrieved successfully! Token length: ${token.length}")
                return GoogleSignInHelperResult.Success(token)
            } else if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val token = googleIdTokenCredential.idToken
                Log.d(TAG, "Created GoogleIdTokenCredential from Bundle data! Token length: ${token.length}")
                return GoogleSignInHelperResult.Success(token)
            }
        } catch (e: Exception) {
            Log.w(TAG, "GetSignInWithGoogleOption failed or skipped, trying GetGoogleIdOption: ${e.message}")
        }

        // Fallback attempt with GetGoogleIdOption
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            Log.d(TAG, "Requesting GetGoogleIdOption prompt via CredentialManager...")
            val result = credentialManager.getCredential(context, request)
            val credential = result.credential

            Log.d(TAG, "Credential response received via GetGoogleIdOption. Type: ${credential.type}")

            if (credential is GoogleIdTokenCredential) {
                val token = credential.idToken
                Log.d(TAG, "GoogleIdTokenCredential retrieved successfully! Token length: ${token.length}")
                return GoogleSignInHelperResult.Success(token)
            } else if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val token = googleIdTokenCredential.idToken
                Log.d(TAG, "Created GoogleIdTokenCredential from Bundle data! Token length: ${token.length}")
                return GoogleSignInHelperResult.Success(token)
            } else {
                Log.w(TAG, "Credential returned is not a GoogleIdTokenCredential. Type: ${credential.type}")
            }
        } catch (e: GetCredentialException) {
            Log.e(TAG, "GetCredentialException during Google Sign-In: [Type: ${e.type}] [Msg: ${e.message}]", e)
            val typeStr = e.type.orEmpty()
            val msgStr = e.message.orEmpty()
            if (typeStr.contains("NO_CREDENTIAL", ignoreCase = true) || msgStr.contains("No credentials available", ignoreCase = true)) {
                return GoogleSignInHelperResult.Error("No Google Account found on this device/emulator. Please sign in to a Google account in Android Settings and try again.")
            } else if (typeStr.contains("USER_CANCELED", ignoreCase = true) || msgStr.contains("canceled", ignoreCase = true)) {
                return GoogleSignInHelperResult.Cancelled
            }
            return GoogleSignInHelperResult.Error("Google Sign-In failed: ${e.message ?: "No credentials available"}")
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected Exception during Google Sign-In: [Class: ${e.javaClass.simpleName}] [Msg: ${e.message}]", e)
            return GoogleSignInHelperResult.Error("Google Sign-In failed: ${e.message}")
        }

        return GoogleSignInHelperResult.Error("Unable to retrieve Google Sign-In token.")
    }
}
