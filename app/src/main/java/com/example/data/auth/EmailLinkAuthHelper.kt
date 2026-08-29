package com.example.data.auth

import android.content.Intent
import com.google.firebase.auth.FirebaseAuth

class EmailLinkAuthHelper {
    
    fun isSignInWithEmailLink(intent: Intent?): Boolean {
        if (intent == null || intent.data == null) return false
        val emailLink = intent.data.toString()
        return try {
            val auth = FirebaseAuth.getInstance()
            auth.isSignInWithEmailLink(emailLink)
        } catch (e: Exception) {
            false
        }
    }

    fun extractEmailFromLink(intent: Intent?): String? {
        if (intent == null || intent.data == null) return null
        val link = intent.data.toString()
        return try {
            intent.data?.getQueryParameter("email") ?: link.substringAfter("email=").substringBefore("&")
        } catch (e: Exception) {
            null
        }
    }
}
