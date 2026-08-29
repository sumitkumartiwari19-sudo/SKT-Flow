package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Song

@Composable
fun QueueListItem(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Soft gradient/glass styling for currently playing row
    val rowBackground = if (isCurrent) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF8B5CF6).copy(alpha = 0.18f),
                    Color(0xFFEC4899).copy(alpha = 0.08f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF97316).copy(alpha = 0.15f),
                    Color(0xFFEC4899).copy(alpha = 0.06f)
                )
            )
        }
    } else {
        Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.Transparent)
        )
    }

    val rowBorderBrush = if (isCurrent) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF8B5CF6).copy(alpha = 0.4f),
                    Color(0xFFEC4899).copy(alpha = 0.2f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF97316).copy(alpha = 0.4f),
                    Color(0xFFEC4899).copy(alpha = 0.15f)
                )
            )
        }
    } else {
        null
    }

    val titleColor = if (isCurrent) {
        if (isDark) Color(0xFFD8B4FE) else Color(0xFFEA580C)
    } else {
        if (isDark) Color.White else Color(0xFF1E293B)
    }

    val artistColor = if (isCurrent) {
        if (isDark) Color(0xFFE9D5FF) else Color(0xFFF97316)
    } else {
        if (isDark) Color.White.copy(alpha = 0.6f) else Color(0xFF64748B)
    }

    val equalizerColor = if (isDark) Color(0xFFD8B4FE) else Color(0xFFEA580C)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(brush = rowBackground, shape = RoundedCornerShape(16.dp))
            .then(
                if (rowBorderBrush != null) {
                    Modifier.border(1.dp, brush = rowBorderBrush, shape = RoundedCornerShape(16.dp))
                } else Modifier
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Equalizer indicator on left side
        if (isCurrent) {
            if (isPlaying) {
                AnimatedEqualizer(color = equalizerColor, modifier = Modifier.padding(end = 12.dp))
            } else {
                StaticEqualizer(color = equalizerColor, modifier = Modifier.padding(end = 12.dp))
            }
        }

        // Album Art
        AsyncImage(
            model = song.thumbnailUrl,
            contentDescription = song.title,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = 1.dp,
                    color = if (isCurrent) equalizerColor.copy(alpha = 0.4f) else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                ),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Title and Artist Info
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Bold,
                    color = titleColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    color = artistColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Duration text on right side
        Text(
            text = song.durationFormatted,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (isCurrent) titleColor else if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B),
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
            )
        )

        Spacer(modifier = Modifier.width(8.dp))

        // 3-Dot menu
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
                tint = if (isCurrent) titleColor else if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF64748B)
            )
        }
    }
}

@Composable
fun AnimatedEqualizer(
    color: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "equalizer")

    val height1 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 450, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val height2 by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 350, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val height3 by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    androidx.compose.foundation.Canvas(
        modifier = modifier.size(width = 18.dp, height = 14.dp)
    ) {
        val totalWidth = size.width
        val totalHeight = size.height
        val barCount = 3
        val spacing = 2.dp.toPx()
        val barWidth = (totalWidth - spacing * (barCount - 1)) / barCount
        val cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx(), 1.dp.toPx())

        val heights = floatArrayOf(height1, height2, height3)
        for (i in 0 until barCount) {
            val barH = (totalHeight * heights[i]).coerceAtLeast(1.dp.toPx())
            val left = i * (barWidth + spacing)
            val top = totalHeight - barH
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                size = androidx.compose.ui.geometry.Size(barWidth, barH),
                cornerRadius = cornerRadius
            )
        }
    }
}

@Composable
fun StaticEqualizer(
    color: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(
        modifier = modifier.size(width = 18.dp, height = 14.dp)
    ) {
        val totalWidth = size.width
        val totalHeight = size.height
        val barCount = 3
        val spacing = 2.dp.toPx()
        val barWidth = (totalWidth - spacing * (barCount - 1)) / barCount
        val cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx(), 1.dp.toPx())

        val heights = floatArrayOf(0.3f, 0.5f, 0.2f)
        for (i in 0 until barCount) {
            val barH = (totalHeight * heights[i]).coerceAtLeast(1.dp.toPx())
            val left = i * (barWidth + spacing)
            val top = totalHeight - barH
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                size = androidx.compose.ui.geometry.Size(barWidth, barH),
                cornerRadius = cornerRadius
            )
        }
    }
}
