package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.os.PowerManager
import android.content.Context
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.ui.components.HamburgerIconButton
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.screens.settings.AppearanceViewModel
import com.example.ui.screens.settings.PlayerAudioViewModel
import com.example.ui.screens.settings.EqualizerViewModel
import com.example.ui.screens.settings.SettingsScreenType

@Composable
fun MoreScreen(
    authViewModel: AuthViewModel,
    photoUrl: String?,
    onOpenDrawer: () -> Unit,
    onNavigateToSettings: (SettingsScreenType) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser by authViewModel.currentUser.collectAsState()

    // Instantiate viewmodels to fetch and update actual shared settings/preferences
    val appearanceViewModel: AppearanceViewModel = viewModel()
    val playerAudioViewModel: PlayerAudioViewModel = viewModel()
    val equalizerViewModel: EqualizerViewModel = viewModel()

    val audioQuality by playerAudioViewModel.audioQuality.collectAsState()
    val virtualizerEnabled by equalizerViewModel.virtualizerEnabled.collectAsState()

    val context = LocalContext.current
    var showBatteryDialog by remember { mutableStateOf(false) }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Resolve photo URL correctly (fallback to providerData, e.g. Google Provider, if the root photoUrl is null)
    val resolvedPhotoUrl = remember(currentUser, photoUrl) {
        val user = currentUser
        var url = photoUrl ?: user?.photoUrl?.toString()
        if (url == null && user != null) {
            for (profile in user.providerData) {
                val provUrl = profile.photoUrl?.toString()
                if (provUrl != null) {
                    url = provUrl
                    break
                }
            }
        }
        url
    }

    if (showBatteryDialog) {
        AlertDialog(
            onDismissRequest = { showBatteryDialog = false },
            title = {
                Text(
                    text = "Background Keep-Alive",
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else Color.Black
                )
            },
            text = {
                Text(
                    text = "Android aggressively stops music playing in the background to save battery (especially on devices like Xiaomi, Realme, Vivo, and OnePlus).\n\nTo ensure seamless streaming background playback, please exclude this app from Battery Optimizations.",
                    color = if (isDark) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBatteryDialog = false
                        try {
                            val intent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = android.net.Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            try {
                                val fallbackIntent = Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                context.startActivity(fallbackIntent)
                            } catch (ex: Exception) {
                                android.widget.Toast.makeText(context, "Could not open battery settings. Please find them in Android settings.", android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6))
                ) {
                    Text("De-optimize (Allow)", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatteryDialog = false }) {
                    Text("Later", color = if (isDark) Color.White.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.6f))
                }
            },
            containerColor = if (isDark) Color(0xFF1E1E2F) else Color.White
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 160.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // Title Row with Hamburger Icon (Redundant gear icon removed to simplify)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HamburgerIconButton(
                photoUrl = resolvedPhotoUrl,
                onClick = onOpenDrawer
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Profile & Settings",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) Color.White else Color(0xFF1E293B)
                ),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Profile Card
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = if (isDark) {
                        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.15f), Color.Transparent))
                    } else {
                        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), Color.Black.copy(alpha = 0.05f)))
                    },
                    shape = RoundedCornerShape(24.dp)
                ),
            colors = CardDefaults.cardColors(
                containerColor = if (isDark) Color(0x1A1E293B) else Color(0x0F000000)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar with Glow & Ring
                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .blur(8.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF8B5CF6).copy(alpha = 0.4f), Color.Transparent)
                                ),
                                shape = CircleShape
                            )
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF6366F1), Color(0xFFEC4899))
                                ),
                                shape = CircleShape
                            )
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(Color.Gray)
                    ) {
                        if (resolvedPhotoUrl != null) {
                            AsyncImage(
                                model = resolvedPhotoUrl,
                                contentDescription = "Profile Picture",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Default Profile",
                                tint = Color.White,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    val displayName = currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "SKT Listener"
                    val subtitle = currentUser?.email ?: currentUser?.phoneNumber ?: "Explore unlimited music streaming"

                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color.White else Color(0xFF1E293B)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (isDark) Color.White.copy(alpha = 0.6f) else Color(0xFF64748B)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Settings Section
        Text(
            text = "PREFERENCES",
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)
            ),
            modifier = Modifier
                .align(Alignment.Start)
                .padding(start = 8.dp, bottom = 8.dp)
        )

        // 1. Appearance / Theme settings entry
        SettingsItem(
            icon = Icons.Default.Palette,
            title = "Appearance",
            subtitle = "App Theme, Pure Black, dynamic & palette styles",
            trailing = {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Navigate to Appearance",
                    tint = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.4f)
                )
            },
            onClick = {
                onNavigateToSettings(SettingsScreenType.Appearance)
            },
            isDark = isDark
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Full Equalizer screen entry (no longer just a non-functional toggle)
        SettingsItem(
            icon = Icons.Default.Equalizer,
            title = "Equalizer",
            subtitle = "10-band adjustments, presets, Bass Boost & 3D sound",
            trailing = {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Navigate to Equalizer",
                    tint = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.4f)
                )
            },
            onClick = {
                onNavigateToSettings(SettingsScreenType.Equalizer)
            },
            isDark = isDark
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Audio Quality selector (dynamically displays the active streaming quality)
        SettingsItem(
            icon = Icons.Default.SignalCellularAlt,
            title = "Audio Quality",
            subtitle = "Set audio streaming quality ($audioQuality)",
            trailing = {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Navigate to Audio Quality",
                    tint = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.4f)
                )
            },
            onClick = {
                onNavigateToSettings(SettingsScreenType.PlayerAudio)
            },
            isDark = isDark
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 4. 3D Spatial Sound (linked directly to the Equalizer's virtualizer setting)
        SettingsItem(
            icon = Icons.Default.Headphones,
            title = "3D Spatial Sound",
            subtitle = "Enable immersive virtual surround (Virtualizer)",
            trailing = {
                Switch(
                    checked = virtualizerEnabled,
                    onCheckedChange = { equalizerViewModel.setVirtualizerEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF00E5FF),
                        checkedBorderColor = Color.Transparent,
                        uncheckedThumbColor = Color(0xFF909BB0),
                        uncheckedTrackColor = Color(0xFF1E2638),
                        uncheckedBorderColor = Color(0xFF3B475D)
                    )
                )
            },
            onClick = {
                equalizerViewModel.setVirtualizerEnabled(!virtualizerEnabled)
            },
            isDark = isDark
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 5. Background Keep-Alive (triggers battery optimization allowance)
        SettingsItem(
            icon = Icons.Default.PowerSettingsNew,
            title = "Background Keep-Alive",
            subtitle = "Prevent Android from stopping background music",
            trailing = {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Optimize",
                    tint = if (isDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.4f)
                )
            },
            onClick = { showBatteryDialog = true },
            isDark = isDark
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 6. App Information (label corrected to non-misleading standard version)
        SettingsItem(
            icon = Icons.Default.Info,
            title = "App Information",
            subtitle = "Version ${com.example.BuildConfig.VERSION_NAME}",
            trailing = {},
            isDark = isDark
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Logout Button with beautifully clipped and rounded background
        Button(
            onClick = { authViewModel.logout() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .testTag("logout_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDark) Color(0xFFEF4444).copy(alpha = 0.15f) else Color(0xFFFEE2E2),
                contentColor = Color(0xFFEF4444)
            ),
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = Color(0xFFEF4444).copy(alpha = 0.3f)
            )
        ) {
            Icon(
                imageVector = Icons.Default.Logout,
                contentDescription = "Logout",
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Sign Out from App",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable { onClick() }
    } else {
        Modifier
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(clickableModifier)
            .border(
                width = 1.dp,
                brush = if (isDark) {
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.1f), Color.Transparent))
                } else {
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.4f), Color.Black.copy(alpha = 0.03f)))
                },
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0x0DFFFFFF) else Color(0x05000000)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (isDark) Color(0x1AFFFFFF) else Color(0x0D000000),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isDark) Color(0xFF8B5CF6) else Color(0xFF6366F1),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else Color(0xFF1E293B)
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)
                    )
                )
            }

            trailing()
        }
    }
}

