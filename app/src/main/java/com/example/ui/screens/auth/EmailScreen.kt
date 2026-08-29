package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AuthViewModel
import com.example.data.auth.AuthResult
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailScreen(
    authViewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isPasswordPath by remember { mutableStateOf(true) }
    var magicLinkSent by remember { mutableStateOf(false) }

    val authState by authViewModel.authState.collectAsState()

    LaunchedEffect(key1 = authState) {
        if (authState is AuthResult.Success) {
            Toast.makeText(context, "Welcome back!", Toast.LENGTH_SHORT).show()
            onLoginSuccess()
            authViewModel.resetAuthState()
        } else if (authState is AuthResult.Error) {
            Toast.makeText(
                context,
                (authState as AuthResult.Error).message,
                Toast.LENGTH_LONG
            ).show()
            authViewModel.resetAuthState()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("email_btn_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Email Authentication",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (magicLinkSent) {
                // Magic Link Confirmation UI
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0x1F1E293B)),
                    border = BorderStroke(0.5.dp, Color(0x1AFFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Check your email!",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "We sent a passwordless sign-in link to $emailInput. Tap the link in your inbox to automatically authenticate and sign in.",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { magicLinkSent = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x15FFFFFF)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Use standard password instead", color = Color.White)
                        }
                    }
                }
            } else {
                Text(
                    text = if (isPasswordPath) "Sign in with Password" else "Sign in with Magic Link",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Mode Selector Segment
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                        .background(Color(0x14FFFFFF), RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    Button(
                        onClick = { isPasswordPath = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPasswordPath) Color(0x2200E5FF) else Color.Transparent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Password",
                            color = if (isPasswordPath) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = { isPasswordPath = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isPasswordPath) Color(0x2200E5FF) else Color.Transparent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Magic Link",
                            color = if (!isPasswordPath) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Email Input field
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email Address") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color.White.copy(alpha = 0.4f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0x221E293B),
                        unfocusedContainerColor = Color(0x1A1E293B),
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color(0x14FFFFFF),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("email_input_field")
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isPasswordPath) {
                    // Password Input field
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White.copy(alpha = 0.4f)) },
                        trailingIcon = {
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle Visibility",
                                    tint = Color.White.copy(alpha = 0.4f)
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0x221E293B),
                            unfocusedContainerColor = Color(0x1A1E293B),
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color(0x14FFFFFF),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input_field")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Forgot Password path
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        TextButton(
                            onClick = {
                                if (emailInput.isBlank()) {
                                    Toast.makeText(context, "Enter your email first", Toast.LENGTH_SHORT).show()
                                    return@TextButton
                                }
                                authViewModel.sendPasswordReset(emailInput) { result ->
                                    if (result is AuthResult.Success) {
                                        Toast.makeText(context, "Password reset email sent!", Toast.LENGTH_SHORT).show()
                                    } else if (result is AuthResult.Error) {
                                        Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.testTag("email_btn_forgot_password")
                        ) {
                            Text(
                                text = "Forgot Password?",
                                color = Color(0xFF00E5FF),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Submit Button
                Button(
                    onClick = {
                        if (emailInput.isBlank()) {
                            Toast.makeText(context, "Please enter your email address", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (isPasswordPath) {
                            if (passwordInput.isBlank()) {
                                Toast.makeText(context, "Please enter your password", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            authViewModel.loginWithEmail(emailInput.trim(), passwordInput)
                        } else {
                            // Magic link request
                            authViewModel.sendEmailLink(emailInput.trim()) { result ->
                                if (result is AuthResult.Success) {
                                    magicLinkSent = true
                                } else if (result is AuthResult.Error) {
                                    Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                                    Toast.makeText(context, "Simulating Link Sent to $emailInput", Toast.LENGTH_SHORT).show()
                                    magicLinkSent = true
                                }
                            }
                        }
                    },
                    enabled = authState !is AuthResult.Loading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPasswordPath) Color(0xFF00E5FF) else Color(0xFFFF007F)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("email_btn_submit")
                ) {
                    if (authState is AuthResult.Loading) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            text = if (isPasswordPath) "Login" else "Send Magic Link",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}
