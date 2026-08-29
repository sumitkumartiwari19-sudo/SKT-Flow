package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Song
import com.example.ui.theme.SoftCoolGrey
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel

enum class SongMenuContext {
    DEFAULT,
    LIKED_SONGS,
    RECENTLY_PLAYED,
    PLAYLIST,
    DOWNLOADS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOptionsMenu(
    song: Song,
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    onDismiss: () -> Unit,
    menuContext: SongMenuContext = SongMenuContext.DEFAULT,
    playlistId: Long? = null
) {
    val context = LocalContext.current
    val isFav by musicViewModel.isLocalFavorite(song.videoId).collectAsState(initial = false)
    val downloadedSongs by musicViewModel.downloadedSongs.collectAsState(initial = emptyList())
    val playlists by musicViewModel.playlists.collectAsState(initial = emptyList())

    val isDownloaded = remember(downloadedSongs, song.videoId) {
        downloadedSongs.any { it.songId == song.videoId && it.status == "COMPLETED" }
    }

    var showPlaylistSelector by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF12161F),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0x33FFFFFF)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header Row: Thumbnail + Title + Artist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftCoolGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = Color(0x1AFFFFFF), modifier = Modifier.padding(vertical = 8.dp))

            if (!showPlaylistSelector) {
                // Main Options
                // 1. Add to Queue
                ListItem(
                    headlineContent = { Text("Add to Queue", color = Color.White) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                            contentDescription = "Queue Icon",
                            tint = Color.White
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        playerViewModel.addSongToQueue(song)
                        Toast.makeText(context, "Added to Queue", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )

                // 2. Add to Playlist
                ListItem(
                    headlineContent = { Text("Add to Playlist", color = Color.White) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = "Playlist Add Icon",
                            tint = Color.White
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        showPlaylistSelector = true
                    }
                )

                // 3. Download / Delete Download
                val isRemoveDownload = menuContext == SongMenuContext.DOWNLOADS || isDownloaded
                val downloadText = if (isRemoveDownload) "Delete Download" else "Download"
                val downloadIcon = if (isRemoveDownload) Icons.Default.Delete else Icons.Default.Download
                val downloadColor = if (isRemoveDownload) Color(0xFFFF5252) else Color.White

                ListItem(
                    headlineContent = { Text(downloadText, color = downloadColor) },
                    leadingContent = {
                        Icon(
                            imageVector = downloadIcon,
                            contentDescription = "Download Icon",
                            tint = downloadColor
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        if (isRemoveDownload) {
                            musicViewModel.removeDownload(song.videoId)
                            Toast.makeText(context, "Download removed", Toast.LENGTH_SHORT).show()
                        } else {
                            musicViewModel.downloadSong(song)
                            Toast.makeText(context, "Download started...", Toast.LENGTH_SHORT).show()
                        }
                        onDismiss()
                    }
                )

                // 4. Favorite/Like
                ListItem(
                    headlineContent = { Text(if (isFav) "Remove from Favorites" else "Add to Favorites", color = Color.White) },
                    leadingContent = {
                        Icon(
                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite Icon",
                            tint = if (isFav) Color.Red else Color.White
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        musicViewModel.toggleLocalFavorite(song)
                        Toast.makeText(context, if (isFav) "Removed from Favorites" else "Added to Favorites", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )

                // 5. Context-Specific Option ("Remove from Playlist")
                when (menuContext) {
                    SongMenuContext.LIKED_SONGS -> {
                        ListItem(
                            headlineContent = { Text("Remove from Playlist", color = Color(0xFFFF5252)) },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove from Playlist",
                                    tint = Color(0xFFFF5252)
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable {
                                musicViewModel.toggleLocalFavorite(song)
                                Toast.makeText(context, "Removed from Liked Songs", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        )
                    }
                    SongMenuContext.RECENTLY_PLAYED -> {
                        ListItem(
                            headlineContent = { Text("Remove from Playlist", color = Color(0xFFFF5252)) },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove from Recently Played",
                                    tint = Color(0xFFFF5252)
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable {
                                musicViewModel.removeFromRecentlyPlayed(song.videoId)
                                Toast.makeText(context, "Removed from Recently Played", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        )
                    }
                    SongMenuContext.PLAYLIST -> {
                        if (playlistId != null) {
                            ListItem(
                                headlineContent = { Text("Remove from Playlist", color = Color(0xFFFF5252)) },
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove from Playlist",
                                        tint = Color(0xFFFF5252)
                                    )
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable {
                                    musicViewModel.removeSongFromPlaylist(playlistId, song.videoId)
                                    Toast.makeText(context, "Removed from playlist", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            )
                        }
                    }
                    else -> {}
                }

                // 6. Share
                ListItem(
                    headlineContent = { Text("Share", color = Color.White) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Icon",
                            tint = Color.White
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        shareSong(context, song)
                        onDismiss()
                    }
                )
            } else {
                // Playlist Selection Sub-view
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showPlaylistSelector = false }) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "Add to Playlist",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                HorizontalDivider(color = Color(0x1AFFFFFF), modifier = Modifier.padding(vertical = 4.dp))

                // Create New Playlist Option
                ListItem(
                    headlineContent = { Text("Create New Playlist", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Playlist",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        showCreateDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (playlists.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No playlists created yet.", color = SoftCoolGrey)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 250.dp)
                    ) {
                        items(playlists, key = { playlist -> playlist.playlistId }) { playlist ->
                            ListItem(
                                headlineContent = { Text(playlist.playlistName, color = Color.White) },
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.PlaylistPlay,
                                        contentDescription = "Playlist Icon",
                                        tint = SoftCoolGrey
                                    )
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable {
                                    musicViewModel.addSongToPlaylist(playlist.playlistId, song)
                                    Toast.makeText(context, "Added to ${playlist.playlistName}", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                newPlaylistName = ""
            },
            title = { Text("New Playlist", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("My Playlist", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.trim().isNotEmpty()) {
                            musicViewModel.createPlaylist(newPlaylistName.trim(), song)
                            Toast.makeText(context, "Playlist created and song added!", Toast.LENGTH_LONG).show()
                            showCreateDialog = false
                            newPlaylistName = ""
                            onDismiss()
                        }
                    }
                ) {
                    Text("Create", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        newPlaylistName = ""
                    }
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

private fun shareSong(context: Context, song: Song) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, song.title)
        putExtra(Intent.EXTRA_TEXT, "${song.title} - ${song.artist}\nhttps://youtube.com/watch?v=${song.videoId}")
    }
    context.startActivity(Intent.createChooser(intent, "Share via"))
}
