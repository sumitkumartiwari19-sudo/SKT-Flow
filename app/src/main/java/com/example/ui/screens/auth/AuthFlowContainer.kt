package com.example.ui.screens.auth

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.data.auth.GoogleSignInHelper
import com.example.data.auth.GoogleSignInHelperResult
import com.example.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun AuthFlowContainer(
    authViewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val googleSignInHelper = remember { GoogleSignInHelper(context) }

    val handleGoogleSignIn = {
        coroutineScope.launch {
            Log.d("GoogleSignInFlow", "Google Sign-In button clicked")
            authViewModel.resetAuthState()
            when (val result = googleSignInHelper.getGoogleIdToken()) {
                is GoogleSignInHelperResult.Success -> {
                    Log.d("GoogleSignInFlow", "ID Token obtained successfully. Calling AuthViewModel.loginWithGoogle(token)...")
                    authViewModel.loginWithGoogle(result.idToken)
                }
                is GoogleSignInHelperResult.Error -> {
                    Log.e("GoogleSignInFlow", "Google Sign-In failed with error: ${result.message}")
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    authViewModel.setAuthError(result.message)
                }
                is GoogleSignInHelperResult.Cancelled -> {
                    Log.d("GoogleSignInFlow", "Google Sign-In was cancelled by user.")
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    authViewModel.resetAuthState()
                    Toast.makeText(context, "Sign-In cancelled", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LoginLandingScreen(
        authViewModel = authViewModel,
        onGoogleSignInClick = { handleGoogleSignIn() }
    )
}
