package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Song
import com.example.data.remote.Resource
import com.example.ui.components.Adsterra320x50Banner
import com.example.ui.components.SongMenuContext
import com.example.ui.components.SongOptionsMenu
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

private val SoftCoolGrey = Color(0xFFA0AAB8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistTitle: String,
    playlistArtist: String,
    playlistThumbnail: String,
    playlistDescription: String,
    preloadedSongs: List<Song>?,
    searchQuery: String?, // Used if preloadedSongs is null, to fetch fresh results!
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    // Handle physical and gesture back button
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var songsList by remember { mutableStateOf<List<Song>>(preloadedSongs ?: emptyList()) }
    var isLoadingSongs by remember { mutableStateOf(preloadedSongs == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }

    val downloadedList by musicViewModel.downloadedSongs.collectAsState(initial = emptyList())
    val userPlaylists by musicViewModel.playlists.collectAsState(initial = emptyList())

    val isPlaylistSaved = remember(userPlaylists, playlistTitle) {
        userPlaylists.any { it.playlistName.trim().lowercase() == playlistTitle.trim().lowercase() }
    }

    val playlistDownloads = remember(downloadedList, songsList) {
        downloadedList.filter { dl -> songsList.any { it.videoId == dl.songId } }
    }
    val completedCount = playlistDownloads.count { it.status == "COMPLETED" }
    val downloadingCount = playlistDownloads.count { it.status == "DOWNLOADING" }
    val isDownloadingActive = downloadingCount > 0 || (completedCount > 0 && completedCount < songsList.size)
    val isAllDownloaded = songsList.isNotEmpty() && playlistDownloads.size >= songsList.size && playlistDownloads.all { it.status == "COMPLETED" }

    // Fetch songs if search query is specified (progressively in the background)
    LaunchedEffect(searchQuery) {
        if (searchQuery != null) {
            if (preloadedSongs == null) {
                isLoadingSongs = true
            } else {
                isLoadingSongs = false
            }
            try {
                musicViewModel.extractorRepository.searchSongsProgressive(searchQuery, filterIndividual = true)
                    .collect { progressiveList ->
                        val initialAndFetched = (preloadedSongs ?: emptyList()) + progressiveList
                        songsList = initialAndFetched.distinctBy { it.videoId }
                        isLoadingSongs = false
                    }
            } catch (e: Exception) {
                if (songsList.isEmpty()) {
                    errorMessage = e.message ?: "An unexpected error occurred"
                }
            } finally {
                isLoadingSongs = false
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF0A0E15),
        topBar = {
            Column {
                Spacer(modifier = Modifier.statusBarsPadding())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("playlist_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Go Back",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Album Playlist",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoadingSongs) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (errorMessage != null && songsList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color.Red, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(errorMessage!!, color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { onBack() }) {
                            Text("Go Back")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 160.dp)
                ) {
                    // Header Block: Big Cover Art, Title, Description
                    item(key = "playlist_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Cover Image with clean glassmorphic border/elevation shadow
                            Card(
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                            ) {
                                AsyncImage(
                                    model = playlistThumbnail,
                                    contentDescription = playlistTitle,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Playlist Title
                            Text(
                                text = playlistTitle,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                color = Color.White,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Curator / Artist label
                            Text(
                                text = "By $playlistArtist • SKT Flow Original",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Short description
                            Text(
                                text = playlistDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftCoolGrey,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            // Action buttons row (Play, Shuffle, Download, Save/Favorite)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Save / Bookmark Button
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x11FFFFFF))
                                        .border(1.dp, Color(0x22FFFFFF), CircleShape)
                                        .clickable {
                                            if (!isPlaylistSaved) {
                                                musicViewModel.savePlaylistWithSongs(playlistTitle, songsList)
                                                Toast.makeText(context, "Playlist saved to library!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Playlist is already saved", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .testTag("playlist_save_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaylistSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "Save to Library",
                                        tint = if (isPlaylistSaved) MaterialTheme.colorScheme.primary else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                // 2. Download Button
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x11FFFFFF))
                                        .border(1.dp, Color(0x22FFFFFF), CircleShape)
                                        .clickable {
                                            if (songsList.isNotEmpty()) {
                                                musicViewModel.downloadPlaylist(playlistTitle, songsList)
                                                Toast.makeText(context, "Starting download of ${songsList.size} songs...", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "No songs to download", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .testTag("playlist_download_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isAllDownloaded) Icons.Default.CheckCircle else if (isDownloadingActive) Icons.Default.Downloading else Icons.Default.Download,
                                        contentDescription = "Download Playlist",
                                        tint = if (isAllDownloaded) MaterialTheme.colorScheme.primary else if (isDownloadingActive) MaterialTheme.colorScheme.secondary else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(20.dp))

                                // 3. Play Button (Large & Prominent Centerpiece)
                                Button(
                                    onClick = {
                                        if (songsList.isNotEmpty()) {
                                            playerViewModel.playSong(songsList.first(), songsList)
                                        } else {
                                            Toast.makeText(context, "No songs to play", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.size(64.dp).testTag("playlist_play_all_button"),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.Black
                                    ),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play All",
                                        modifier = Modifier.size(36.dp),
                                        tint = Color.Black
                                    )
                                }

                                Spacer(modifier = Modifier.width(20.dp))

                                // 4. Share Button
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x11FFFFFF))
                                        .border(1.dp, Color(0x22FFFFFF), CircleShape)
                                        .clickable {
                                            try {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, playlistTitle)
                                                    val shareText = "Listen to \"$playlistTitle\" on SKT Flow!\nBy $playlistArtist\n$playlistDescription"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Playlist"))
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Failed to share playlist", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .testTag("playlist_share_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share Playlist",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // 5. Download Progress Indicator below buttons row
                            if (isDownloadingActive) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Downloading $completedCount of ${songsList.size} songs...",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { if (songsList.isNotEmpty()) completedCount.toFloat() / songsList.size else 0f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = Color(0x22FFFFFF)
                                    )
                                }
                            } else if (isAllDownloaded) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "All songs downloaded offline",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = SoftCoolGrey,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    // Songs count indicator
                    item(key = "playlist_tracks_count") {
                        Text(
                            text = "Tracks (${songsList.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 8.dp)
                        )
                    }

                    // Tracklist
                    val first5 = songsList.take(5)
                    val remaining = songsList.drop(5)

                    itemsIndexed(first5, key = { index, song -> "${song.videoId}_$index" }) { index, song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { playerViewModel.playSong(song, songsList) }
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Index label
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = SoftCoolGrey,
                                modifier = Modifier.width(32.dp)
                            )

                            // Thumbnail
                            AsyncImage(
                                model = song.thumbnailUrl,
                                contentDescription = song.title,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            // Title & Artist
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftCoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Duration Text
                            Text(
                                text = song.durationFormatted,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftCoolGrey,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            // 3-dot options menu button
                            IconButton(onClick = { selectedSongForMenu = song }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More Options",
                                    tint = SoftCoolGrey
                                )
                            }
                        }
                    }

                    if (songsList.size >= 5) {
                        item(key = "playlist_ad_banner") {
                            Adsterra320x50Banner()
                        }
                    }

                    itemsIndexed(remaining, key = { index, song -> "${song.videoId}_${index + 5}" }) { index, song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { playerViewModel.playSong(song, songsList) }
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Index label
                            Text(
                                text = "${index + 6}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = SoftCoolGrey,
                                modifier = Modifier.width(32.dp)
                            )

                            // Thumbnail
                            AsyncImage(
                                model = song.thumbnailUrl,
                                contentDescription = song.title,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            // Title & Artist
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftCoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Duration Text
                            Text(
                                text = song.durationFormatted,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftCoolGrey,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            // 3-dot options menu button
                            IconButton(onClick = { selectedSongForMenu = song }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More Options",
                                    tint = SoftCoolGrey
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val currentPlaylistId = remember(userPlaylists, playlistTitle) {
        userPlaylists.firstOrNull { it.playlistName.trim().lowercase() == playlistTitle.trim().lowercase() }?.playlistId
    }

    if (selectedSongForMenu != null) {
        SongOptionsMenu(
            song = selectedSongForMenu!!,
            musicViewModel = musicViewModel,
            playerViewModel = playerViewModel,
            onDismiss = { selectedSongForMenu = null },
            menuContext = SongMenuContext.PLAYLIST,
            playlistId = currentPlaylistId
        )
    }
}
