package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.player.PlayerState
import com.example.ui.theme.SoftCoolGrey
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.BrightMagenta
import com.example.ui.viewmodel.PlayerViewModel

@Composable
fun MiniPlayer(
    playerViewModel: PlayerViewModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useCardStyle: Boolean = true,
    expandFraction: Float = 0f
) {
    val playerState by playerViewModel.playerState.collectAsState()
    val currentSong = playerState.currentSong

    if (currentSong == null) return

    // Dynamic Theme Detection
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Content fade alpha driven by expandFraction
    val contentAlpha = (1f - expandFraction * 3.5f).coerceIn(0f, 1f)

    // Interaction Source & Scale State for click/touch scale animation
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        label = "MiniPlayerPressedScale"
    )

    val baseModifier = if (useCardStyle) {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .scale(scale)
            .shadow(
                elevation = if (isDark) 12.dp else 18.dp,
                shape = RoundedCornerShape(28.dp),
                clip = false,
                ambientColor = if (isDark) Color(0xFF00E5FF).copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f),
                spotColor = if (isDark) Color(0xFFFF007F).copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.18f)
            )
            // Premium Glassmorphism base container
            .background(
                brush = if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xCC151922),
                            Color(0xE6090C11)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xDDFFFFFF),
                            Color(0xEEF4F6F9)
                        )
                    )
                },
                shape = RoundedCornerShape(28.dp)
            )
            // Glassmorphism subtle gradient overlay
            .background(
                brush = if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF3F51B5).copy(alpha = 0.08f),
                            Color(0xFF9C27B0).copy(alpha = 0.08f),
                            Color(0xFFFF007F).copy(alpha = 0.05f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFE1BEE7).copy(alpha = 0.15f),
                            Color(0xFFFFCC80).copy(alpha = 0.15f)
                        )
                    )
                },
                shape = RoundedCornerShape(28.dp)
            )
            // Top subtle 1px gradient border (adds premium definition)
            .border(
                width = 1.dp,
                brush = if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.03f),
                            Color.White.copy(alpha = 0.1f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.7f),
                            Color.Black.copy(alpha = 0.05f),
                            Color.White.copy(alpha = 0.4f)
                        )
                    )
                },
                shape = RoundedCornerShape(28.dp)
            )
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
    } else {
        modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
    }

    Box(
        modifier = baseModifier.testTag("mini_player")
    ) {
        // Glass background blur layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .blur(20.dp)
                .background(
                    brush = if (isDark) {
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF9C27B0).copy(alpha = 0.12f), Color.Transparent),
                            radius = 250f
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFE1BEE7).copy(alpha = 0.18f), Color.Transparent),
                            radius = 250f
                        )
                    }
                )
        )

        Column(
            modifier = Modifier.graphicsLayer { alpha = contentAlpha }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Album Art with Glow & Ring Border
                Box(
                    modifier = Modifier
                        .size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Soft Glow behind album art
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .blur(8.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = if (isDark) {
                                        listOf(BrightMagenta.copy(alpha = 0.45f), Color.Transparent)
                                    } else {
                                        listOf(Color(0xFFFFCC80).copy(alpha = 0.55f), Color.Transparent)
                                    }
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                    )

                    // Album art with gradient ring border
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.5.dp,
                                brush = if (isDark) {
                                    Brush.linearGradient(listOf(ElectricCyan, BrightMagenta))
                                } else {
                                    Brush.linearGradient(listOf(Color(0xFFE1BEE7), Color(0xFFFFCC80)))
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(2.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        AsyncImage(
                            model = currentSong.thumbnailUrl,
                            contentDescription = currentSong.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Song Title & Artist info
                Column(
                    modifier = Modifier.weight(1.0f)
                ) {
                    Text(
                        text = currentSong.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = currentSong.artist,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Play / Pause Button with Premium Circular Gradient Background
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = androidx.compose.foundation.shape.CircleShape,
                            clip = false
                        )
                        .background(
                            brush = if (isDark) {
                                Brush.linearGradient(listOf(Color(0xFF9C27B0), Color(0xFFFF007F)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFFF9800), Color(0xFFFF007F)))
                            },
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .clickable { playerViewModel.playPause() }
                        .testTag("mini_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Skip Next Button with Premium Circular Gradient Background
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = androidx.compose.foundation.shape.CircleShape,
                            clip = false
                        )
                        .background(
                            brush = if (isDark) {
                                Brush.linearGradient(listOf(Color(0xFF3F51B5), Color(0xFF9C27B0)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFFFB74D), Color(0xFFFF8A65)))
                            },
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .clickable { playerViewModel.next() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Track",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Custom Neon Gradient Progress Bar at bottom of miniplayer card
            MiniPlayerProgressBar(
                playerViewModel = playerViewModel,
                isDark = isDark
            )
        }
    }
}

@Composable
private fun MiniPlayerProgressBar(
    playerViewModel: PlayerViewModel,
    isDark: Boolean
) {
    val playbackProgress by playerViewModel.playbackProgress.collectAsState()
    val progress = if (playbackProgress.duration > 0) {
        (playbackProgress.currentPosition.toFloat() / playbackProgress.duration.toFloat()).coerceIn(0.0f, 1.0f)
    } else {
        0.0f
    }

    val progressBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF00E5FF), Color(0xFF9C27B0), Color(0xFFFF007F))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFF9800), Color(0xFFFF007F))
            )
        }
    }
    val trackColor = remember(isDark) {
        if (isDark) Color(0x1AFFFFFF) else Color(0x12000000)
    }

    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
    ) {
        drawRect(color = trackColor)
        if (progress > 0f) {
            drawRect(
                brush = progressBrush,
                size = androidx.compose.ui.geometry.Size(
                    width = size.width * progress,
                    height = size.height
                )
            )
        }
    }
}
