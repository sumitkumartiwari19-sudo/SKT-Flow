package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.DownloadedSong
import com.example.data.local.Playlist
import com.example.data.model.Song
import com.example.ui.components.Adsterra320x50Banner
import com.example.ui.components.HamburgerIconButton
import com.example.ui.components.SongMenuContext
import com.example.ui.components.SongOptionsMenu
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

// Helper to convert DownloadedSong to Song for collage/playback
fun DownloadedSong.toSong(): Song {
    return Song(
        videoId = this.songId,
        title = this.title,
        artist = this.artist,
        thumbnailUrl = this.thumbnailUrl,
        durationSeconds = this.durationSeconds
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    photoUrl: String?,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Base flows from MusicViewModel
    val playlists by musicViewModel.playlists.collectAsState()
    val likedList by musicViewModel.localFavorites.collectAsState()
    val recentList by musicViewModel.recentlyPlayed.collectAsState()
    val downloadedList by musicViewModel.downloadedSongs.collectAsState()
    val importState by musicViewModel.importState.collectAsState()

    // Dialog flags
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var importUrl by remember { mutableStateOf("") }
    val isImporting = importState is com.example.ui.viewmodel.MusicViewModel.ImportStatus.Progress

    LaunchedEffect(importState) {
        when (val state = importState) {
            is com.example.ui.viewmodel.MusicViewModel.ImportStatus.Success -> {
                val message = if (state.hasMore) {
                    "Successfully imported ${state.playlistName} with ${state.count} tracks! (Playlist mein aur bhi songs hain, top 300 import kiye gaye)"
                } else {
                    "Successfully imported ${state.playlistName} with ${state.count} tracks!"
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                showImportDialog = false
                importUrl = ""
                musicViewModel.resetImportState()
            }
            is com.example.ui.viewmodel.MusicViewModel.ImportStatus.Error -> {
                Toast.makeText(context, state.message, Toast.LENGTH_LONG).show()
                musicViewModel.resetImportState()
            }
            else -> {}
        }
    }

    // Selected navigation item within Library
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var showRecentlyPlayed by remember { mutableStateOf(false) }
    var showLikedSongsDetail by remember { mutableStateOf(false) }
    var showDownloadsDetail by remember { mutableStateOf(false) }
    var selectedArtist by remember { mutableStateOf<String?>(null) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }

    // Sort & Filters
    val categories = remember { listOf("Playlists", "Artists", "Albums", "Songs") }
    var selectedCategory by remember { mutableStateOf("Playlists") }
    var isGridView by remember { mutableStateOf(false) }

    // Derived states
    val downloadedSongsMapped = remember(downloadedList) {
        downloadedList.filter { it.status == "COMPLETED" && !it.isPlaylistDownload }.map { it.toSong() }
    }

    val totalStorageBytes = remember(downloadedList) {
        downloadedList.sumOf { it.fileSizeBytes }
    }

    val formattedStorage = remember(totalStorageBytes) {
        val sizeMb = totalStorageBytes.toDouble() / (1024.0 * 1024.0)
        if (sizeMb < 0.1) {
            val sizeKb = totalStorageBytes / 1024
            "$sizeKb KB"
        } else {
            String.format("%.1f MB", sizeMb)
        }
    }

    // Combined unique list of songs for multi-category extraction
    val allLibrarySongs = remember(likedList, downloadedSongsMapped, recentList) {
        (likedList + downloadedSongsMapped + recentList).distinctBy { it.videoId }
    }

    // Artists categorization
    val artistsGroup = remember(allLibrarySongs) {
        allLibrarySongs.groupBy { it.artist }.filterKeys { it.isNotBlank() }
    }

    // Virtual Albums grouping
    val albumsGroup = remember(allLibrarySongs) {
        allLibrarySongs.groupBy { song ->
            // Smart auto-group: if song title/metadata has virtual collection feel
            if (song.artist.isNotBlank()) "Best of ${song.artist}" else "My Collections"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Render corresponding detailed views if selected
        when {
            selectedPlaylist != null -> {
                PlaylistDetailView(
                    playlist = selectedPlaylist!!,
                    musicViewModel = musicViewModel,
                    playerViewModel = playerViewModel,
                    onBack = { selectedPlaylist = null }
                )
            }
            showRecentlyPlayed -> {
                RecentlyPlayedDetailView(
                    musicViewModel = musicViewModel,
                    playerViewModel = playerViewModel,
                    onBack = { showRecentlyPlayed = false }
                )
            }
            showLikedSongsDetail -> {
                LikedSongsDetailView(
                    likedSongs = likedList,
                    playerViewModel = playerViewModel,
                    musicViewModel = musicViewModel,
                    onBack = { showLikedSongsDetail = false }
                )
            }
            showDownloadsDetail -> {
                DownloadsDetailView(
                    downloadedSongs = downloadedList.filter { !it.isPlaylistDownload },
                    formattedStorage = formattedStorage,
                    playerViewModel = playerViewModel,
                    musicViewModel = musicViewModel,
                    onBack = { showDownloadsDetail = false }
                )
            }
            selectedArtist != null -> {
                ArtistSongsDetailView(
                    artistName = selectedArtist!!,
                    songs = artistsGroup[selectedArtist] ?: emptyList(),
                    playerViewModel = playerViewModel,
                    onBack = { selectedArtist = null }
                )
            }
            selectedAlbum != null -> {
                AlbumSongsDetailView(
                    albumName = selectedAlbum!!,
                    songs = albumsGroup[selectedAlbum] ?: emptyList(),
                    playerViewModel = playerViewModel,
                    onBack = { selectedAlbum = null }
                )
            }
            else -> {
                // Main Library Hub view
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 12.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HamburgerIconButton(
                            photoUrl = photoUrl,
                            onClick = onOpenDrawer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Your Library",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        // Grid/List View Toggle (only applicable for Playlists / general grid)
                        IconButton(
                            onClick = { isGridView = !isGridView },
                            modifier = Modifier.testTag("grid_toggle")
                        ) {
                            Icon(
                                imageVector = if (isGridView) Icons.Default.List else Icons.Default.GridView,
                                contentDescription = "Toggle Grid/List view",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    // Horizontal Filter Tabs
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories, key = { it }) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = null,
                                modifier = Modifier.height(40.dp)
                            )
                        }
                    }

                    // Quick Action Buttons Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_playlist_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Playlist", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { showImportDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_youtube_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("YouTube Import", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Main Content Render
                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedCategory) {
                            "Playlists" -> {
                                // Sealed helper hierarchy for robust grid/list representation
                                val hubItems = remember(playlists, likedList, recentList, downloadedList) {
                                    val list = mutableListOf<LibraryItemType>()
                                    list.add(LibraryItemType.LikedSongsType)
                                    list.add(LibraryItemType.RecentlyPlayedType)
                                    list.add(LibraryItemType.DownloadsType)
                                    playlists.forEach { list.add(LibraryItemType.UserPlaylistType(it)) }
                                    list
                                }

                                if (isGridView) {
                                    val chunkedItems = remember(hubItems) { hubItems.chunked(2) }
                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(12.dp, 0.dp, 12.dp, 160.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        itemsIndexed(chunkedItems, key = { index, pair -> pair.joinToString("_") { getLibraryItemKey(it) } }) { index, pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(modifier = Modifier.weight(1f)) {
                                                    GridHubItem(
                                                        item = pair[0],
                                                        likedSongs = likedList,
                                                        recentSongs = recentList,
                                                        downloadedSongs = downloadedSongsMapped,
                                                        formattedStorage = formattedStorage,
                                                        musicViewModel = musicViewModel,
                                                        onLikedClick = { showLikedSongsDetail = true },
                                                        onRecentClick = { showRecentlyPlayed = true },
                                                        onDownloadsClick = { showDownloadsDetail = true },
                                                        onUserPlaylistClick = { selectedPlaylist = it },
                                                        onDeletePlaylist = { musicViewModel.deletePlaylist(it) }
                                                    )
                                                }
                                                if (pair.size > 1) {
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        GridHubItem(
                                                            item = pair[1],
                                                            likedSongs = likedList,
                                                            recentSongs = recentList,
                                                            downloadedSongs = downloadedSongsMapped,
                                                            formattedStorage = formattedStorage,
                                                            musicViewModel = musicViewModel,
                                                            onLikedClick = { showLikedSongsDetail = true },
                                                            onRecentClick = { showRecentlyPlayed = true },
                                                            onDownloadsClick = { showDownloadsDetail = true },
                                                            onUserPlaylistClick = { selectedPlaylist = it },
                                                            onDeletePlaylist = { musicViewModel.deletePlaylist(it) }
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                            if (index == 0 && chunkedItems.size > 1) {
                                                Adsterra320x50Banner()
                                            }
                                        }
                                    }
                                } else {
                                    val hubDefaultItems = remember(hubItems) { hubItems.take(3) }
                                    val userPlaylistItems = remember(hubItems) { hubItems.drop(3) }

                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
                                    ) {
                                        items(hubDefaultItems, key = { getLibraryItemKey(it) }) { item ->
                                            ListHubItem(
                                                item = item,
                                                likedSongs = likedList,
                                                recentSongs = recentList,
                                                downloadedSongs = downloadedSongsMapped,
                                                formattedStorage = formattedStorage,
                                                musicViewModel = musicViewModel,
                                                onLikedClick = { showLikedSongsDetail = true },
                                                onRecentClick = { showRecentlyPlayed = true },
                                                onDownloadsClick = { showDownloadsDetail = true },
                                                onUserPlaylistClick = { selectedPlaylist = it },
                                                onDeletePlaylist = { musicViewModel.deletePlaylist(it) }
                                            )
                                        }

                                        if (hubDefaultItems.isNotEmpty()) {
                                            item(key = "lib_hub_ad_320x50") {
                                                Adsterra320x50Banner()
                                            }
                                        }

                                        items(userPlaylistItems, key = { getLibraryItemKey(it) }) { item ->
                                            ListHubItem(
                                                item = item,
                                                likedSongs = likedList,
                                                recentSongs = recentList,
                                                downloadedSongs = downloadedSongsMapped,
                                                formattedStorage = formattedStorage,
                                                musicViewModel = musicViewModel,
                                                onLikedClick = { showLikedSongsDetail = true },
                                                onRecentClick = { showRecentlyPlayed = true },
                                                onDownloadsClick = { showDownloadsDetail = true },
                                                onUserPlaylistClick = { selectedPlaylist = it },
                                                onDeletePlaylist = { musicViewModel.deletePlaylist(it) }
                                            )
                                        }
                                    }
                                }
                            }
                            "Artists" -> {
                                if (artistsGroup.isEmpty()) {
                                    EmptyLibraryState(message = "No artists in your library yet.")
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
                                    ) {
                                        items(artistsGroup.keys.toList(), key = { it }) { artist ->
                                            val artistSongs = artistsGroup[artist] ?: emptyList()
                                            ArtistRowItem(
                                                artistName = artist,
                                                songCount = artistSongs.size,
                                                onClick = { selectedArtist = artist }
                                            )
                                        }
                                    }
                                }
                            }
                            "Albums" -> {
                                if (albumsGroup.isEmpty()) {
                                    EmptyLibraryState(message = "No albums in your library yet.")
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
                                    ) {
                                        items(albumsGroup.keys.toList(), key = { it }) { album ->
                                            val albumSongs = albumsGroup[album] ?: emptyList()
                                            AlbumRowItem(
                                                albumName = album,
                                                artistName = albumSongs.firstOrNull()?.artist ?: "Unknown Artist",
                                                songs = albumSongs,
                                                onClick = { selectedAlbum = album }
                                            )
                                        }
                                    }
                                }
                            }
                            "Songs" -> {
                                if (allLibrarySongs.isEmpty()) {
                                    EmptyLibraryState(message = "No liked or downloaded songs yet.")
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
                                    ) {
                                        items(allLibrarySongs, key = { it.videoId }) { song ->
                                            val isLiked = likedList.any { it.videoId == song.videoId }
                                            val isDownloaded = downloadedList.any { it.songId == song.videoId }
                                            SongRowItem(
                                                song = song,
                                                isLiked = isLiked,
                                                isDownloaded = isDownloaded,
                                                onPlay = { playerViewModel.playSong(song, allLibrarySongs) },
                                                onLikeToggle = { musicViewModel.toggleLocalFavorite(song) },
                                                onDownloadToggle = {
                                                    if (isDownloaded) {
                                                        musicViewModel.removeDownload(song.videoId)
                                                        Toast.makeText(context, "Download removed", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        musicViewModel.downloadSong(song)
                                                        Toast.makeText(context, "Download queued", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dialog: Create Playlist
        if (showCreateDialog) {
            AlertDialog(
                onDismissRequest = {
                    showCreateDialog = false
                    newPlaylistName = ""
                },
                title = { Text("New Playlist", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = { Text("My Absolute Favorites", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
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
                                musicViewModel.createPlaylist(newPlaylistName.trim())
                                showCreateDialog = false
                                newPlaylistName = ""
                                Toast.makeText(context, "Playlist created successfully!", Toast.LENGTH_SHORT).show()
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

        // Dialog: YouTube Import
        if (showImportDialog) {
            AlertDialog(
                onDismissRequest = {
                    if (!isImporting) {
                        showImportDialog = false
                        importUrl = ""
                        musicViewModel.resetImportState()
                    }
                },
                title = { Text("Import from YouTube", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Paste a YouTube Playlist URL or Video link below to import directly into SKT Flow:",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = importUrl,
                            onValueChange = { importUrl = it },
                            placeholder = { Text("https://www.youtube.com/playlist?list=...", fontSize = 12.sp) },
                            singleLine = true,
                            enabled = !isImporting,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isImporting) {
                            val msg = (importState as? com.example.ui.viewmodel.MusicViewModel.ImportStatus.Progress)?.message ?: "Analyzing and importing playlist..."
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(msg, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = importUrl.isNotBlank() && !isImporting,
                        onClick = {
                            musicViewModel.importYoutubeUrl(importUrl)
                        }
                    ) {
                        Text("Import", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isImporting,
                        onClick = {
                            showImportDialog = false
                            importUrl = ""
                            musicViewModel.resetImportState()
                        }
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

// Sealed model for grid & list layouts
sealed class LibraryItemType {
    object LikedSongsType : LibraryItemType()
    object RecentlyPlayedType : LibraryItemType()
    object DownloadsType : LibraryItemType()
    data class UserPlaylistType(val playlist: Playlist) : LibraryItemType()
}

fun getLibraryItemKey(item: LibraryItemType): String = when (item) {
    is LibraryItemType.LikedSongsType -> "liked_songs"
    is LibraryItemType.RecentlyPlayedType -> "recently_played"
    is LibraryItemType.DownloadsType -> "downloads"
    is LibraryItemType.UserPlaylistType -> "playlist_${item.playlist.playlistId}"
}

@Composable
fun EmptyLibraryState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = message,
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Reusable Playlist / Collection Collage Cover Composable
@Composable
fun PlaylistCollageCover(
    songs: List<Song>,
    modifier: Modifier = Modifier,
    fallbackIcon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Default.QueueMusic,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        )
    }
) {
    val thumbnails = remember(songs) {
        songs.map { it.thumbnailUrl }.distinct().filter { it.isNotBlank() }.take(4)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        when {
            thumbnails.isEmpty() -> {
                fallbackIcon()
            }
            thumbnails.size == 1 -> {
                AsyncImage(
                    model = thumbnails[0],
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            thumbnails.size == 2 -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = thumbnails[0],
                        contentDescription = null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentScale = ContentScale.Crop
                    )
                    AsyncImage(
                        model = thumbnails[1],
                        contentDescription = null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            thumbnails.size == 3 -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = thumbnails[0],
                        contentDescription = null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()) {
                        AsyncImage(
                            model = thumbnails[1],
                            contentDescription = null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentScale = ContentScale.Crop
                        )
                        AsyncImage(
                            model = thumbnails[2],
                            contentDescription = null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
            else -> {
                // 2x2 collage layout
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f)) {
                        AsyncImage(
                            model = thumbnails[0],
                            contentDescription = null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentScale = ContentScale.Crop
                        )
                        AsyncImage(
                            model = thumbnails[1],
                            contentDescription = null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Row(modifier = Modifier.weight(1f)) {
                        AsyncImage(
                            model = thumbnails[2],
                            contentDescription = null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentScale = ContentScale.Crop
                        )
                        AsyncImage(
                            model = thumbnails[3],
                            contentDescription = null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}

// 2-Column Grid Item Hub Renderer
@Composable
fun GridHubItem(
    item: LibraryItemType,
    likedSongs: List<Song>,
    recentSongs: List<Song>,
    downloadedSongs: List<Song>,
    formattedStorage: String,
    musicViewModel: MusicViewModel,
    onLikedClick: () -> Unit,
    onRecentClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onUserPlaylistClick: (Playlist) -> Unit,
    onDeletePlaylist: (Long) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clickable {
                when (item) {
                    is LibraryItemType.LikedSongsType -> onLikedClick()
                    is LibraryItemType.RecentlyPlayedType -> onRecentClick()
                    is LibraryItemType.DownloadsType -> onDownloadsClick()
                    is LibraryItemType.UserPlaylistType -> onUserPlaylistClick(item.playlist)
                }
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Collage image block
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                when (item) {
                    is LibraryItemType.LikedSongsType -> {
                        PlaylistCollageCover(
                            songs = likedSongs,
                            modifier = Modifier.fillMaxSize(),
                            fallbackIcon = {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        )
                    }
                    is LibraryItemType.RecentlyPlayedType -> {
                        PlaylistCollageCover(
                            songs = recentSongs,
                            modifier = Modifier.fillMaxSize(),
                            fallbackIcon = {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        )
                    }
                    is LibraryItemType.DownloadsType -> {
                        PlaylistCollageCover(
                            songs = downloadedSongs,
                            modifier = Modifier.fillMaxSize(),
                            fallbackIcon = {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        )
                    }
                     is LibraryItemType.UserPlaylistType -> {
                         val playlistSongsFlow = remember(item.playlist.playlistId) {
                             musicViewModel.getSongsForPlaylist(item.playlist.playlistId)
                         }
                         val playlistSongs by playlistSongsFlow.collectAsState(initial = emptyList())
                         PlaylistCollageCover(
                             songs = playlistSongs,
                             modifier = Modifier.fillMaxSize()
                         )
                     }
                }
            }

            // Text Metadata block
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val title = when (item) {
                        is LibraryItemType.LikedSongsType -> "Liked Songs"
                        is LibraryItemType.RecentlyPlayedType -> "Recent Plays"
                        is LibraryItemType.DownloadsType -> "Downloads"
                        is LibraryItemType.UserPlaylistType -> item.playlist.playlistName
                    }
                    val subtitle = when (item) {
                        is LibraryItemType.LikedSongsType -> "Liked (${likedSongs.size})"
                        is LibraryItemType.RecentlyPlayedType -> "History"
                        is LibraryItemType.DownloadsType -> {
                            val list = musicViewModel.downloadedSongs.collectAsState(initial = emptyList()).value.filter { !it.isPlaylistDownload }
                            val completedCount = list.count { it.status == "COMPLETED" }
                            val downloadingCount = list.count { it.status == "DOWNLOADING" }
                            val base = "$completedCount songs • $formattedStorage"
                            if (downloadingCount > 0) "$base • $downloadingCount downloading..." else base
                        }
                        is LibraryItemType.UserPlaylistType -> "Playlist"
                    }

                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item is LibraryItemType.UserPlaylistType) {
                    IconButton(
                        onClick = { onDeletePlaylist(item.playlist.playlistId) },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Playlist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

// 1-Column List Item Hub Renderer
@Composable
fun ListHubItem(
    item: LibraryItemType,
    likedSongs: List<Song>,
    recentSongs: List<Song>,
    downloadedSongs: List<Song>,
    formattedStorage: String,
    musicViewModel: MusicViewModel,
    onLikedClick: () -> Unit,
    onRecentClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onUserPlaylistClick: (Playlist) -> Unit,
    onDeletePlaylist: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                when (item) {
                    is LibraryItemType.LikedSongsType -> onLikedClick()
                    is LibraryItemType.RecentlyPlayedType -> onRecentClick()
                    is LibraryItemType.DownloadsType -> onDownloadsClick()
                    is LibraryItemType.UserPlaylistType -> onUserPlaylistClick(item.playlist)
                }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val sizeMod = Modifier.size(56.dp)

        when (item) {
            is LibraryItemType.LikedSongsType -> {
                PlaylistCollageCover(
                    songs = likedSongs,
                    modifier = sizeMod,
                    fallbackIcon = {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                )
            }
            is LibraryItemType.RecentlyPlayedType -> {
                PlaylistCollageCover(
                    songs = recentSongs,
                    modifier = sizeMod,
                    fallbackIcon = {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                )
            }
            is LibraryItemType.DownloadsType -> {
                PlaylistCollageCover(
                    songs = downloadedSongs,
                    modifier = sizeMod,
                    fallbackIcon = {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                )
            }
             is LibraryItemType.UserPlaylistType -> {
                 val playlistSongsFlow = remember(item.playlist.playlistId) {
                     musicViewModel.getSongsForPlaylist(item.playlist.playlistId)
                 }
                 val playlistSongs by playlistSongsFlow.collectAsState(initial = emptyList())
                 PlaylistCollageCover(
                     songs = playlistSongs,
                     modifier = sizeMod
                 )
             }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            val title = when (item) {
                is LibraryItemType.LikedSongsType -> "Liked Songs"
                is LibraryItemType.RecentlyPlayedType -> "Recently Played"
                is LibraryItemType.DownloadsType -> "Downloads"
                is LibraryItemType.UserPlaylistType -> item.playlist.playlistName
            }
            val subtitle = when (item) {
                is LibraryItemType.LikedSongsType -> "Liked Songs (${likedSongs.size})"
                is LibraryItemType.RecentlyPlayedType -> "Auto-updating playlist"
                is LibraryItemType.DownloadsType -> {
                    val list = musicViewModel.downloadedSongs.collectAsState(initial = emptyList()).value.filter { !it.isPlaylistDownload }
                    val completedCount = list.count { it.status == "COMPLETED" }
                    val downloadingCount = list.count { it.status == "DOWNLOADING" }
                    val base = "$completedCount songs • $formattedStorage"
                    if (downloadingCount > 0) "$base • $downloadingCount downloading..." else base
                }
                is LibraryItemType.UserPlaylistType -> "Playlist"
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (item is LibraryItemType.UserPlaylistType) {
            IconButton(onClick = { onDeletePlaylist(item.playlist.playlistId) }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Playlist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun ArtistRowItem(
    artistName: String,
    songCount: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular avatar for Artists
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = artistName.take(1).uppercase(),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = artistName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "$songCount track${if (songCount > 1) "s" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AlbumRowItem(
    albumName: String,
    artistName: String,
    songs: List<Song>,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlaylistCollageCover(
            songs = songs,
            modifier = Modifier.size(52.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = albumName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Album • $artistName • ${songs.size} tracks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRowItem(
    song: Song,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onPlay: () -> Unit,
    onLikeToggle: () -> Unit,
    onDownloadToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = song.thumbnailUrl,
            contentDescription = song.title,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(6.dp)),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isDownloaded) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = "Offline",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onLikeToggle) {
            Icon(
                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Like Song",
                tint = if (isLiked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(onClick = onDownloadToggle) {
            Icon(
                imageVector = if (isDownloaded) Icons.Default.CloudDone else Icons.Default.FileDownload,
                contentDescription = "Download Song",
                tint = if (isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// LIKED SONGS DETAILED SCREEN
@Composable
fun LikedSongsDetailView(
    likedSongs: List<Song>,
    playerViewModel: PlayerViewModel,
    musicViewModel: MusicViewModel,
    onBack: () -> Unit
) {
    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, top = 20.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Liked Songs",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${likedSongs.size} tracks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (likedSongs.isEmpty()) {
            EmptyLibraryState("No liked songs yet. Heart songs to see them here!")
        } else {
            val first5 = likedSongs.take(5)
            val remaining = likedSongs.drop(5)

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
            ) {
                items(first5, key = { it.videoId }) { song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playerViewModel.playSong(song, likedSongs) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = song.thumbnailUrl,
                            contentDescription = song.title,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { musicViewModel.toggleLocalFavorite(song) }) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Unfavorite",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(onClick = { selectedSongForMenu = song }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (likedSongs.size >= 5) {
                    item(key = "adsterra_320x50_liked_songs") {
                        Adsterra320x50Banner()
                    }
                }

                items(remaining, key = { it.videoId }) { song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playerViewModel.playSong(song, likedSongs) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = song.thumbnailUrl,
                            contentDescription = song.title,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { musicViewModel.toggleLocalFavorite(song) }) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Unfavorite",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(onClick = { selectedSongForMenu = song }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (selectedSongForMenu != null) {
        SongOptionsMenu(
            song = selectedSongForMenu!!,
            musicViewModel = musicViewModel,
            playerViewModel = playerViewModel,
            onDismiss = { selectedSongForMenu = null },
            menuContext = SongMenuContext.LIKED_SONGS
        )
    }
}

// OFFLINE DOWNLOADS DETAILED SCREEN
@Composable
fun DownloadsDetailView(
    downloadedSongs: List<DownloadedSong>,
    formattedStorage: String,
    playerViewModel: PlayerViewModel,
    musicViewModel: MusicViewModel,
    onBack: () -> Unit
) {
    var showCancelDialogForId by remember { mutableStateOf<String?>(null) }
    var showRetryDialogForId by remember { mutableStateOf<DownloadedSong?>(null) }
    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }

    val mappedSongs = remember(downloadedSongs) {
        downloadedSongs.filter { it.status == "COMPLETED" }.map { it.toSong() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, top = 20.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                val completedCount = downloadedSongs.count { it.status == "COMPLETED" }
                val downloadingCount = downloadedSongs.count { it.status == "DOWNLOADING" }
                val baseText = "$completedCount songs • Storage: $formattedStorage"
                Text(
                    text = if (downloadingCount > 0) "$baseText • $downloadingCount downloading..." else baseText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (downloadedSongs.isEmpty()) {
            EmptyLibraryState("No offline songs downloaded yet.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
            ) {
                itemsIndexed(downloadedSongs, key = { _, item -> item.songId }) { index, downloaded ->
                    if (index == 5 && downloadedSongs.size >= 5) {
                        Adsterra320x50Banner()
                    }
                    val song = downloaded.toSong()
                    val isCompleted = downloaded.status == "COMPLETED"
                    val isDownloading = downloaded.status == "DOWNLOADING"
                    val isFailed = downloaded.status == "FAILED"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when {
                                    isCompleted -> {
                                        playerViewModel.playSong(song, mappedSongs)
                                    }
                                    isDownloading -> {
                                        showCancelDialogForId = downloaded.songId
                                    }
                                    isFailed -> {
                                        showRetryDialogForId = downloaded
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Thumbnail with potential overlays
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = downloaded.thumbnailUrl,
                                contentDescription = downloaded.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            if (isDownloading) {
                                // Semi-transparent overlay
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        progress = { downloaded.progressPercent.toFloat() / 100f },
                                        modifier = Modifier.size(32.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        strokeWidth = 3.dp
                                    )
                                    Text(
                                        text = "${downloaded.progressPercent}%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                }
                            } else if (isFailed) {
                                // Red overlay with error icon
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Error,
                                        contentDescription = "Failed",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = downloaded.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                when {
                                    isCompleted -> {
                                        Icon(
                                            imageVector = Icons.Default.CloudDone,
                                            contentDescription = "Downloaded",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = downloaded.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    isDownloading -> {
                                        Icon(
                                            imageVector = Icons.Default.CloudDownload,
                                            contentDescription = "Downloading",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Downloading • ${downloaded.progressPercent}%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    isFailed -> {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Failed",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Failed • Tap to Retry",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (isDownloading) {
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { downloaded.progressPercent.toFloat() / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth(0.8f)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(1.5.dp)),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                )
                            }
                        }

                        // Trailing Action Button
                        if (isCompleted) {
                            IconButton(onClick = { selectedSongForMenu = song }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        } else if (isDownloading) {
                            IconButton(onClick = { showCancelDialogForId = downloaded.songId }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel Download",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        } else if (isFailed) {
                            IconButton(onClick = { showRetryDialogForId = downloaded }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Retry Download",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCancelDialogForId != null) {
        AlertDialog(
            onDismissRequest = { showCancelDialogForId = null },
            title = { Text("Cancel Download") },
            text = { Text("Are you sure you want to cancel downloading this song?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        musicViewModel.removeDownload(showCancelDialogForId!!)
                        showCancelDialogForId = null
                    }
                ) {
                    Text("Yes, Cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialogForId = null }) {
                    Text("No")
                }
            }
        )
    }

    if (showRetryDialogForId != null) {
        AlertDialog(
            onDismissRequest = { showRetryDialogForId = null },
            title = { Text("Retry Download") },
            text = { Text("Do you want to retry downloading \"${showRetryDialogForId!!.title}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val downloaded = showRetryDialogForId!!
                        val song = com.example.data.model.Song(
                            videoId = downloaded.songId,
                            title = downloaded.title,
                            artist = downloaded.artist,
                            thumbnailUrl = downloaded.thumbnailUrl,
                            durationSeconds = downloaded.durationSeconds
                        )
                        musicViewModel.downloadSong(song)
                        showRetryDialogForId = null
                    }
                ) {
                    Text("Retry")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        musicViewModel.removeDownload(showRetryDialogForId!!.songId)
                        showRetryDialogForId = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    if (selectedSongForMenu != null) {
        SongOptionsMenu(
            song = selectedSongForMenu!!,
            musicViewModel = musicViewModel,
            playerViewModel = playerViewModel,
            onDismiss = { selectedSongForMenu = null },
            menuContext = SongMenuContext.DOWNLOADS
        )
    }
}

// ARTIST DETAILED VIEW
@Composable
fun ArtistSongsDetailView(
    artistName: String,
    songs: List<Song>,
    playerViewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, top = 20.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = artistName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${songs.size} tracks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
        ) {
            items(songs, key = { it.videoId }) { song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { playerViewModel.playSong(song, songs) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = song.thumbnailUrl,
                        contentDescription = song.title,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ALBUM DETAILED VIEW
@Composable
fun AlbumSongsDetailView(
    albumName: String,
    songs: List<Song>,
    playerViewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, top = 20.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = albumName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${songs.size} tracks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
        ) {
            items(songs, key = { it.videoId }) { song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { playerViewModel.playSong(song, songs) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = song.thumbnailUrl,
                        contentDescription = song.title,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// PLAYLIST DETAIL VIEW
@Composable
fun PlaylistDetailView(
    playlist: Playlist,
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    val songsFlow = remember(playlist.playlistId) {
        musicViewModel.getSongsForPlaylist(playlist.playlistId)
    }
    val songs by songsFlow.collectAsState(initial = emptyList())
    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, top = 20.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = playlist.playlistName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${songs.size} tracks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (songs.isEmpty()) {
            EmptyLibraryState("This playlist is empty. Search and add songs to start listening!")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
            ) {
                itemsIndexed(songs, key = { index, song -> "${song.videoId}_$index" }) { index, song ->
                    if (index == 5 && songs.size >= 5) {
                        Adsterra320x50Banner()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playerViewModel.playSong(song, songs) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = song.thumbnailUrl,
                            contentDescription = song.title,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { selectedSongForMenu = song }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (selectedSongForMenu != null) {
        SongOptionsMenu(
            song = selectedSongForMenu!!,
            musicViewModel = musicViewModel,
            playerViewModel = playerViewModel,
            onDismiss = { selectedSongForMenu = null },
            menuContext = SongMenuContext.PLAYLIST,
            playlistId = playlist.playlistId
        )
    }
}

// PLAYLIST RECENTLY PLAYED DETAIL VIEW
@Composable
fun RecentlyPlayedDetailView(
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    val songs by musicViewModel.recentlyPlayed.collectAsState(initial = emptyList())
    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, top = 20.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Recently Played",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${songs.size} tracks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (songs.isEmpty()) {
            EmptyLibraryState("No play history yet. Start playing songs!")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp, 0.dp, 0.dp, 160.dp)
            ) {
                itemsIndexed(songs, key = { index, song -> "${song.videoId}_$index" }) { index, song ->
                    if (index == 5 && songs.size >= 5) {
                        Adsterra320x50Banner()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playerViewModel.playSong(song, songs) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = song.thumbnailUrl,
                            contentDescription = song.title,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { selectedSongForMenu = song }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (selectedSongForMenu != null) {
        SongOptionsMenu(
            song = selectedSongForMenu!!,
            musicViewModel = musicViewModel,
            playerViewModel = playerViewModel,
            onDismiss = { selectedSongForMenu = null },
            menuContext = SongMenuContext.RECENTLY_PLAYED
        )
    }
}
