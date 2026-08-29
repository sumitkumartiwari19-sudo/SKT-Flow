package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.Playlist
import com.example.data.model.Song
import com.example.player.PlayerState
import com.example.SktFlowApplication
import com.example.data.repository.LyricsResult
import com.example.ui.components.QueueListItem
import com.example.ui.theme.DeepSpaceDark
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SoftCoolGrey
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playerViewModel: PlayerViewModel,
    musicViewModel: MusicViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    expandFraction: Float = 1f
) {
    val playerState by playerViewModel.playerState.collectAsState()
    val playlists by musicViewModel.playlists.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val app = context.applicationContext as SktFlowApplication
    val lyricsRepository = app.lyricsRepository
    val pref = app.preferencesManager

    val playerThemeSetting by pref.getPreference(com.example.data.local.PreferencesManager.PLAYER_THEME_KEY, "Default").collectAsState(initial = "Default")
    val playerBackgroundStyleSetting by pref.getPreference(com.example.data.local.PreferencesManager.PLAYER_BACKGROUND_STYLE_KEY, "Blur").collectAsState(initial = "Blur")
    val showPlayerFileInfoSetting by pref.getPreference(com.example.data.local.PreferencesManager.SHOW_PLAYER_FILE_INFO_KEY, false).collectAsState(initial = false)
    val albumArtPaletteStyleSetting by pref.getPreference(com.example.data.local.PreferencesManager.ALBUM_ART_PALETTE_STYLE_KEY, "Vibrant").collectAsState(initial = "Vibrant")

    val p = expandFraction.coerceIn(0f, 1f)

    // Shared transition interpolations for album artwork
    val artSize = androidx.compose.ui.unit.lerp(56.dp, 280.dp, p)
    val artCorner = androidx.compose.ui.unit.lerp(12.dp, 24.dp, p)
    val artAlpha = ((p - 0.02f) * 1.02f).coerceIn(0f, 1f)

    // Header row transition
    val headerAlpha = ((p - 0.35f) * 1.54f).coerceIn(0f, 1f)
    val headerOffsetY = androidx.compose.ui.unit.lerp((-24).dp, 0.dp, p)

    // Song title & artist text transition
    val textAlpha = ((p - 0.1f) * 1.11f).coerceIn(0f, 1f)
    val textOffsetY = androidx.compose.ui.unit.lerp(16.dp, 0.dp, p)

    // Controls & Seekbar transition
    val controlsAlpha = ((p - 0.15f) * 1.18f).coerceIn(0f, 1f)
    val controlsOffsetY = androidx.compose.ui.unit.lerp(40.dp, 0.dp, p)

    // Tabs transition
    val tabsAlpha = ((p - 0.4f) * 1.67f).coerceIn(0f, 1f)
    val tabsOffsetY = androidx.compose.ui.unit.lerp(50.dp, 0.dp, p)

    val tabPagerState = rememberPagerState(pageCount = { 3 })
    val mainScrollState = rememberScrollState()

    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showMoreOptionsDialog by remember { mutableStateOf(false) }

    val downloadedSongs by musicViewModel.downloadedSongs.collectAsState(initial = emptyList())

    // Sleep Timer countdown state
    var sleepTimerRemainingMinutes by remember { mutableStateOf<Int?>(null) }
    var sleepTimerJob by remember { mutableStateOf<Job?>(null) }

    // Bottom Tabs & Lyrics state
    var selectedTab by remember { mutableStateOf(0) } // 0: Up Next, 1: Lyrics, 2: Related
    var lyricsState by remember { mutableStateOf<LyricsUiState>(LyricsUiState.Loading) }
    var activeSongIdForLyrics by remember { mutableStateOf<String?>(null) }
    var currentAlbumName by remember { mutableStateOf<String?>(null) }

    val currentSong = playerState.currentSong

    // Reset album on song change
    LaunchedEffect(currentSong?.videoId) {
        currentAlbumName = null
    }

    // Sync selectedTab with pager's currentPage
    LaunchedEffect(tabPagerState.currentPage) {
        selectedTab = tabPagerState.currentPage
    }

    val relatedSongsResult by remember(currentSong?.videoId, selectedTab) {
        if (selectedTab == 2 && currentSong != null) {
            musicViewModel.getRelatedSongsFlow(currentSong.videoId)
        } else {
            kotlinx.coroutines.flow.flowOf(com.example.data.remote.Resource.Loading)
        }
    }.collectAsState(initial = com.example.data.remote.Resource.Loading)

    if (currentSong == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF090C11)),
            contentAlignment = Alignment.Center
        ) {
            Text("No song loaded. Play something from Home or Search!", color = SoftCoolGrey)
        }
        return
    }

    // Load lyrics when Lyrics tab is active, and background-prefetch album name
    LaunchedEffect(currentSong.videoId, selectedTab) {
        // Background-fetch album name on song load
        if (currentAlbumName == null) {
            try {
                val result = lyricsRepository.fetchLyrics(currentSong.videoId, currentSong.title, currentSong.artist)
                currentAlbumName = when (result) {
                    is LyricsResult.Success -> result.album
                    is LyricsResult.NotFound -> result.album
                    is LyricsResult.Error -> null
                }
            } catch (e: Exception) {
                // Ignore background error
            }
        }

        if (selectedTab == 1 && activeSongIdForLyrics != currentSong.videoId) {
            lyricsState = LyricsUiState.Loading
            activeSongIdForLyrics = currentSong.videoId
            try {
                val result = lyricsRepository.fetchLyrics(currentSong.videoId, currentSong.title, currentSong.artist)
                lyricsState = when (result) {
                    is LyricsResult.Success -> {
                        currentAlbumName = result.album
                        if (result.isSynced) {
                            LyricsUiState.Synced(parseLrcLyrics(result.lyrics), result.album)
                        } else {
                            LyricsUiState.Plain(result.lyrics, result.album)
                        }
                    }
                    is LyricsResult.NotFound -> {
                        currentAlbumName = result.album
                        LyricsUiState.NotFound(result.album)
                    }
                    is LyricsResult.Error -> LyricsUiState.NotFound()
                }
            } catch (e: Exception) {
                lyricsState = LyricsUiState.NotFound()
            }
        }
    }

    val paletteColors = remember(albumArtPaletteStyleSetting, currentSong.videoId) {
        com.example.util.PaletteExtractor.getColorsForStyle(albumArtPaletteStyleSetting, currentSong.videoId)
    }

    val bgBrush = remember(playerBackgroundStyleSetting, paletteColors) {
        when (playerBackgroundStyleSetting.lowercase().trim()) {
            "gradient" -> androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = listOf(
                    paletteColors.first.copy(alpha = 0.55f),
                    paletteColors.second.copy(alpha = 0.35f),
                    Color(0xFF090C11)
                )
            )
            "solid theme" -> androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(paletteColors.third, paletteColors.third)
            )
            "matte gray" -> androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(Color(0xFF14171D), Color(0xFF14171D))
            )
            else -> androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(Color(0xFF090C11), Color(0xFF090C11))
            )
        }
    }

    // Root layout using a Box to overlay lyrics or dialogues beautifully
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (playerBackgroundStyleSetting.equals("Blur", ignoreCase = true)) {
            AsyncImage(
                model = currentSong.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(60.dp)
                    .graphicsLayer { alpha = 0.3f },
                contentScale = ContentScale.Crop
            )
        }
        // Main Player Screen (Scrollable, designed like YouTube Music)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(mainScrollState)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Header Row (Back, NOW STREAMING)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = headerAlpha
                        translationY = headerOffsetY.toPx()
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "NOW STREAMING",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                // Spacer to keep title centered
                Spacer(modifier = Modifier.size(48.dp))
            }

            playerState.errorMessage?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            // 2. Large Album Art (Shared morphing container)
            val calculatedArtSize = when (playerThemeSetting.lowercase().trim()) {
                "album art style" -> artSize * 1.12f
                "minimal mini" -> artSize * 0.82f
                else -> artSize
            }
            val calculatedCorner = if (playerThemeSetting.equals("Album Art style", ignoreCase = true)) 32.dp else artCorner

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = androidx.compose.ui.unit.lerp(4.dp, 16.dp, p)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(calculatedCorner),
                    modifier = Modifier
                        .size(calculatedArtSize)
                        .graphicsLayer {
                            alpha = artAlpha
                        }
                        .shadow(
                            elevation = if (playerThemeSetting.equals("Album Art style", ignoreCase = true)) 16.dp else 8.dp,
                            shape = RoundedCornerShape(calculatedCorner),
                            spotColor = paletteColors.first
                        )
                        .clip(RoundedCornerShape(calculatedCorner)),
                    border = if (playerThemeSetting.equals("Compact Card", ignoreCase = true)) BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)) else null,
                    colors = CardDefaults.cardColors(containerColor = SlateSurfaceVariant)
                ) {
                    val secureUrl = currentSong.thumbnailUrl.trim().let { url ->
                        when {
                            url.startsWith("//") -> "https:$url"
                            url.startsWith("http://") -> "https:${url.substring(7)}"
                            else -> url
                        }
                    }
                    val highResUrl = secureUrl
                        .replace("default.jpg", "hqdefault.jpg")
                        .replace("mqdefault.jpg", "hqdefault.jpg")

                    val imageRequest = ImageRequest.Builder(context)
                        .data(highResUrl)
                        .crossfade(true)
                        .build()

                    AsyncImage(
                        model = imageRequest,
                        contentDescription = currentSong.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        placeholder = rememberVectorPainter(Icons.Default.MusicNote),
                        error = rememberVectorPainter(Icons.Default.MusicNote)
                    )
                }
            }

            // 3. Song Info Section (Explicit high-contrast White & SoftCoolGrey text)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        alpha = textAlpha
                        translationY = textOffsetY.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = currentSong.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (currentAlbumName.isNullOrBlank()) currentSong.artist else "${currentSong.artist} • $currentAlbumName",
                    style = MaterialTheme.typography.titleMedium,
                    color = SoftCoolGrey,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (showPlayerFileInfoSetting) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val codec = playerState.audioCodec ?: "AAC"
                    val bitrate = playerState.audioBitrateKbps ?: 256
                    val sampleRate = playerState.audioSampleRateHz?.let { "${it / 1000.0} kHz" } ?: "44.1 kHz"

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.1f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                            Text(
                                text = "$codec • $bitrate kbps • $sampleRate",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // 4. Action Pill Buttons Row (Like, Save, Timer, Speed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = controlsAlpha
                        translationY = controlsOffsetY.toPx()
                    }
                    .padding(vertical = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isFavorite by musicViewModel.isLocalFavorite(currentSong.videoId).collectAsState(initial = false)
                PlayerActionButton(
                    onClick = { musicViewModel.toggleLocalFavorite(currentSong) },
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    label = if (isFavorite) "Liked" else "Like",
                    isSelected = isFavorite,
                    selectedColor = Color.Red
                )
                PlayerActionButton(
                    onClick = { showPlaylistDialog = true },
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    label = "Save"
                )
                PlayerActionButton(
                    onClick = { showTimerDialog = true },
                    icon = Icons.Default.Snooze,
                    label = if (sleepTimerRemainingMinutes != null) "${sleepTimerRemainingMinutes}m" else "Timer",
                    isSelected = sleepTimerRemainingMinutes != null
                )
                PlayerActionButton(
                    onClick = { showSpeedDialog = true },
                    icon = Icons.Default.Speed,
                    label = "${playerState.playbackSpeed}x",
                    isSelected = playerState.playbackSpeed != 1.0f
                )

                val isDownloaded = remember(downloadedSongs, currentSong?.videoId) {
                    currentSong != null && downloadedSongs.any { it.songId == currentSong.videoId && it.status == "COMPLETED" }
                }

                PlayerActionButton(
                    onClick = {
                        currentSong?.let { song ->
                            if (!isDownloaded) {
                                musicViewModel.downloadSong(song)
                                android.widget.Toast.makeText(context, "Download started...", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                android.widget.Toast.makeText(context, "Already downloaded", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    icon = if (isDownloaded) Icons.Default.CheckCircle else Icons.Default.Download,
                    label = if (isDownloaded) "Downloaded" else "Download",
                    isSelected = isDownloaded,
                    selectedColor = MaterialTheme.colorScheme.primary
                )

                PlayerActionButton(
                    onClick = {
                        currentSong?.let { song ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, song.title)
                                putExtra(Intent.EXTRA_TEXT, "${song.title} - ${song.artist}\nhttps://youtube.com/watch?v=${song.videoId}")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share via"))
                        }
                    },
                    icon = Icons.Default.Share,
                    label = "Share"
                )
            }

            // 5. Seek Bar Slider Section (Accent Colors and Bigger Thumb style)
            NowPlayingSeekBar(
                playerViewModel = playerViewModel,
                isLoadingStream = playerState.isLoadingStream
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Main Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle
                IconButton(
                    onClick = { playerViewModel.setShuffleMode(!playerState.shuffleMode) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playerState.shuffleMode) MaterialTheme.colorScheme.primary else SoftCoolGrey
                    )
                }

                // Previous
                IconButton(
                    onClick = { playerViewModel.previous() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                // Play / Pause Circle FAB
                IconButton(
                    onClick = { playerViewModel.playPause() },
                    modifier = Modifier
                        .size(64.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        .testTag("play_pause_button")
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play Pause",
                        tint = DeepSpaceDark,
                        modifier = Modifier.size(36.dp)
                    )
                }

                // Next
                IconButton(
                    onClick = { playerViewModel.next() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                // Repeat
                val repeatIcon = when (playerState.repeatMode) {
                    Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                    else -> Icons.Default.Repeat
                }
                val repeatTint = when (playerState.repeatMode) {
                    Player.REPEAT_MODE_OFF -> SoftCoolGrey
                    else -> MaterialTheme.colorScheme.primary
                }
                IconButton(
                    onClick = {
                        val nextMode = when (playerState.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        playerViewModel.setRepeatMode(nextMode)
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = "Repeat",
                        tint = repeatTint
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 7. Bottom Tabs: Up Next / Lyrics / Related
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                divider = {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = tabsAlpha
                        translationY = tabsOffsetY.toPx()
                    }
            ) {
                val tabs = listOf("Up Next", "Lyrics", "Related")
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            scope.launch {
                                tabPagerState.animateScrollToPage(index)
                            }
                        },
                        text = {
                            Text(
                                text = title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = SoftCoolGrey
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalPager(
                state = tabPagerState,
                userScrollEnabled = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) { page ->
                when (page) {
                    0 -> {
                        // UP NEXT (Playback Queue)
                        if (playerState.queue.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Queue is empty", color = SoftCoolGrey)
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                playerState.queue.forEach { song ->
                                    val isCurrent = song.videoId == currentSong.videoId
                                    QueueListItem(
                                        song = song,
                                        isCurrent = isCurrent,
                                        isPlaying = playerState.isPlaying,
                                        onClick = {
                                            playerViewModel.playSong(song, playerState.queue)
                                        },
                                        onMenuClick = {
                                            // Menu options if any
                                        }
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        // LYRICS
                        when (val state = lyricsState) {
                            is LyricsUiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            is LyricsUiState.Plain -> {
                                Text(
                                    text = state.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 18.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp)
                                )
                            }
                            is LyricsUiState.Synced -> {
                                SyncedLyricsList(
                                    lines = state.lines,
                                    playerViewModel = playerViewModel
                                )
                            }
                            is LyricsUiState.NotFound -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SentimentDissatisfied,
                                        contentDescription = null,
                                        tint = SoftCoolGrey,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Lyrics not found",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = {
                                            val query = "${currentSong.artist} - ${currentSong.title} lyrics"
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${URLEncoder.encode(query, "UTF-8")}"))
                                            context.startActivity(intent)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Search on Google",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        // RELATED SONGS
                        when (val state = relatedSongsResult) {
                            is com.example.data.remote.Resource.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            is com.example.data.remote.Resource.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = state.message ?: "Failed to load related songs", color = SoftCoolGrey)
                                }
                            }
                            is com.example.data.remote.Resource.Success -> {
                                val songs = state.data
                                if (songs.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("No related songs found", color = SoftCoolGrey)
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        songs.forEach { song ->
                                            QueueListItem(
                                                song = song,
                                                isCurrent = false,
                                                isPlaying = false,
                                                onClick = {
                                                    val idx = songs.indexOf(song)
                                                    val remaining = songs.subList(idx, songs.size)
                                                    playerViewModel.playSong(song, remaining)
                                                },
                                                onMenuClick = {
                                                    // Menu options if any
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


    }

    // Dialog: More Options (Sleep Timer, Playback Speed, Playlist)
    if (showMoreOptionsDialog) {
        Dialog(onDismissRequest = { showMoreOptionsDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Options",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Sleep Timer Option
                    Button(
                        onClick = {
                            showMoreOptionsDialog = false
                            showTimerDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x14FFFFFF)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Snooze,
                                contentDescription = null,
                                tint = if (sleepTimerRemainingMinutes != null) MaterialTheme.colorScheme.primary else Color.White
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (sleepTimerRemainingMinutes != null) "Timer: ${sleepTimerRemainingMinutes}m" else "Sleep Timer",
                                color = if (sleepTimerRemainingMinutes != null) MaterialTheme.colorScheme.primary else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Playback Speed Option
                    Button(
                        onClick = {
                            showMoreOptionsDialog = false
                            showSpeedDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x14FFFFFF)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Playback Speed (${playerState.playbackSpeed}x)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Add to Playlist Option
                    Button(
                        onClick = {
                            showMoreOptionsDialog = false
                            showPlaylistDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x14FFFFFF)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Add to Playlist",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog: Speed Controller
    if (showSpeedDialog) {
        Dialog(onDismissRequest = { showSpeedDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Playback Speed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                    speeds.forEach { speed ->
                        Text(
                            text = "${speed}x",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playerViewModel.setPlaybackSpeed(speed)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 12.dp),
                            textAlign = TextAlign.Center,
                            color = if (playerState.playbackSpeed == speed) MaterialTheme.colorScheme.primary else Color.White,
                            fontWeight = if (playerState.playbackSpeed == speed) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }

    // Dialog: Sleep Timer Options
    if (showTimerDialog) {
        Dialog(onDismissRequest = { showTimerDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Sleep Timer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    val timerOptions = listOf(5, 10, 15, 30, 45, 60)
                    timerOptions.forEach { mins ->
                        Text(
                            text = "$mins Minutes",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sleepTimerJob?.cancel()
                                    sleepTimerRemainingMinutes = mins
                                    sleepTimerJob = scope.launch {
                                        var rem = mins
                                        while (rem > 0) {
                                            delay(60 * 1000L)
                                            rem--
                                            sleepTimerRemainingMinutes = if (rem > 0) rem else null
                                        }
                                        playerViewModel.playPause() // Pause playback
                                    }
                                    showTimerDialog = false
                                }
                                .padding(vertical = 12.dp),
                            textAlign = TextAlign.Center,
                            color = Color.White
                        )
                    }
                    if (sleepTimerRemainingMinutes != null) {
                        Text(
                            text = "Turn Off Timer",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sleepTimerJob?.cancel()
                                    sleepTimerJob = null
                                    sleepTimerRemainingMinutes = null
                                    showTimerDialog = false
                                }
                                .padding(vertical = 12.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Dialog: Queue Music Manager
    if (showQueueDialog) {
        Dialog(onDismissRequest = { showQueueDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Playback Queue",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    if (playerState.queue.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Queue is empty", color = SoftCoolGrey)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(playerState.queue, key = { index, song -> "${song.videoId}_$index" }) { _, song ->
                                val isCurrent = song.videoId == currentSong.videoId
                                QueueListItem(
                                    song = song,
                                    isCurrent = isCurrent,
                                    isPlaying = playerState.isPlaying,
                                    onClick = {
                                        playerViewModel.playSong(song, playerState.queue)
                                        showQueueDialog = false
                                    },
                                    onMenuClick = {
                                        // 3-dot overflow menu callback
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Add to Playlist selection list
    if (showPlaylistDialog) {
        Dialog(onDismissRequest = { showPlaylistDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Add to Playlist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    if (playlists.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No playlists created yet. Go to Library to create one!", color = SoftCoolGrey, textAlign = TextAlign.Center)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(playlists, key = { playlist -> playlist.playlistId }) { playlist ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            musicViewModel.addSongToPlaylist(playlist.playlistId, currentSong)
                                            showPlaylistDialog = false
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QueueMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = 16.dp)
                                    )
                                    Text(
                                        text = playlist.playlistName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White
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

// --- LYRICS DATA STRUCTURES & SERVICE ---

sealed class LyricsUiState {
    object Loading : LyricsUiState()
    data class Plain(val text: String, val album: String? = null) : LyricsUiState()
    data class Synced(val lines: List<SyncedLyricsLine>, val album: String? = null) : LyricsUiState()
    data class NotFound(val album: String? = null) : LyricsUiState()
}

data class SyncedLyricsLine(val timeMs: Long, val text: String)

fun parseLrcLyrics(lrcText: String): List<SyncedLyricsLine> {
    val lines = lrcText.split("\n")
    val parsedLines = mutableListOf<SyncedLyricsLine>()
    val timeRegex = Regex("\\[(\\d{2}):(\\d{2})[.:](\\d{2,3})?\\]")
    
    for (line in lines) {
        val matches = timeRegex.findAll(line)
        if (matches.none()) continue
        
        val lastMatch = matches.last()
        val text = line.substring(lastMatch.range.last + 1).trim()
        
        for (match in matches) {
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val msVal = match.groupValues.getOrNull(3)
            val ms = when {
                msVal == null -> 0L
                msVal.length == 1 -> msVal.toLong() * 100L
                msVal.length == 2 -> msVal.toLong() * 10L
                msVal.length == 3 -> msVal.toLong()
                else -> 0L
            }
            val totalTimeMs = (min * 60 * 1000L) + (sec * 1000L) + ms
            parsedLines.add(SyncedLyricsLine(totalTimeMs, text))
        }
    }
    return parsedLines.sortedBy { it.timeMs }
}

@Composable
fun PlayerActionButton(
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    isSelected: Boolean = false,
    selectedColor: Color = MaterialTheme.colorScheme.primary
) {
    val containerColor = if (isSelected) selectedColor.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.08f)
    val contentColor = if (isSelected) selectedColor else Color.White

    Surface(
        onClick = onClick,
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .height(40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun NowPlayingSeekBar(
    playerViewModel: PlayerViewModel,
    isLoadingStream: Boolean
) {
    val playbackProgress by playerViewModel.playbackProgress.collectAsState()
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    val currentPosition = dragPosition ?: playbackProgress.currentPosition.toFloat().coerceIn(0f, playbackProgress.duration.toFloat())

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = currentPosition,
            onValueChange = { dragPosition = it },
            onValueChangeFinished = {
                dragPosition?.let {
                    playerViewModel.seekTo(it.toLong())
                    dragPosition = null
                }
            },
            valueRange = 0f..playbackProgress.duration.toFloat().coerceAtLeast(1f),
            colors = SliderDefaults.colors(
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("seek_slider")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTime(playbackProgress.currentPosition),
                style = MaterialTheme.typography.bodySmall,
                color = SoftCoolGrey
            )
            if (isLoadingStream) {
                Text(
                    text = "Buffering...",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = formatTime(playbackProgress.duration),
                style = MaterialTheme.typography.bodySmall,
                color = SoftCoolGrey
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSecs = ms / 1000
    val m = totalSecs / 60
    val s = totalSecs % 60
    return String.format("%02d:%02d", m, s)
}

@Composable
private fun SyncedLyricsList(
    lines: List<SyncedLyricsLine>,
    playerViewModel: PlayerViewModel
) {
    val playbackProgress by playerViewModel.playbackProgress.collectAsState()
    val currentPositionMs = playbackProgress.currentPosition
    val currentLineIndex = lines.indexOfLast { currentPositionMs >= it.timeMs }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        lines.forEachIndexed { idx, line ->
            val isActive = idx == currentLineIndex
            val textColor = if (isActive) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
            val scaleFontSize = if (isActive) 21.sp else 17.sp
            val fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium

            Text(
                text = line.text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = scaleFontSize,
                    fontWeight = fontWeight,
                    lineHeight = 26.sp
                ),
                color = textColor,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { playerViewModel.seekTo(line.timeMs) }
                    .padding(vertical = 4.dp)
            )
        }
    }
}
