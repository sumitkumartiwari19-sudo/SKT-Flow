package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.foundation.lazy.itemsIndexed
import com.example.ui.components.Adsterra320x50Banner
import com.example.ui.components.SongOptionsMenu
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel

private val SoftCoolGrey = Color(0xFFA0AAB8)

private val genreVisuals = mapOf(
    "Bollywood" to Pair(
        listOf(Color(0xFFFF416C), Color(0xFFFF4B2B)), // Hot coral sunrise
        "Experience the magic of cinematic hits and timeless melodies"
    ),
    "Punjabi" to Pair(
        listOf(Color(0xFF8A2387), Color(0xFFE94057), Color(0xFFF27121)), // High energy tri-gradient
        "High-voltage beats, bhangra anthems, and modern pop tracks"
    ),
    "Bhojpuri" to Pair(
        listOf(Color(0xFF11998E), Color(0xFF38EF7D)), // Fresh electric green
        "Energetic rhythms, festive folk fusion, and local chartbusters"
    ),
    "Devotional" to Pair(
        listOf(Color(0xFFFF9900), Color(0xFFFF5E62)), // Sacred saffron dawn
        "Spiritual bhajans, peaceful chants, and divine instrumental tunes"
    ),
    "Lofi" to Pair(
        listOf(Color(0xFF1F1C2C), Color(0xFF928DAB)), // Late night dreamscape
        "Smooth study beats, chill ambient textures, and relaxed melodies"
    ),
    "Romance" to Pair(
        listOf(Color(0xFFEC008C), Color(0xFFFC6767)), // Deep love rose/peach
        "Sweet love songs, acoustic duets, and heartfelt cinematic ballads"
    ),
    "Relax" to Pair(
        listOf(Color(0xFF00C6FF), Color(0xFF0072FF)), // Ocean breeze blue
        "Soothing frequencies, deep relaxation sounds, and peaceful vibes"
    ),
    "Feel Good" to Pair(
        listOf(Color(0xFF00B4DB), Color(0xFF0083B0)), // Clear summer sky
        "Upbeat feel-good melodies to elevate your mood and energy"
    )
)

private val fallbackVisual = Pair(
    listOf(Color(0xFF2C3E50), Color(0xFF12161F)), // Cosmic dark slate
    "Your personalized collection of curated premium tracks"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    title: String,
    query: String,
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    // Handle back press naturally
    BackHandler {
        onBack()
    }

    val localLikedSongs by musicViewModel.localFavorites.collectAsState()
    val downloadedSongs by musicViewModel.downloadedSongs.collectAsState()

    val songsState = if (title == "Liked Music" || query == "local") {
        remember(localLikedSongs) {
            Resource.Success(localLikedSongs)
        }
    } else {
        remember(title, query) {
            musicViewModel.getSongsForSectionFlow(title, query)
        }.collectAsState(initial = Resource.Loading).value
    }

    val (gradientColors, description) = remember(title) {
        if (title == "Liked Music" || query == "local") {
            Pair(listOf(Color(0xFFE91E63), Color(0xFF9C27B0)), "Your personal collection of favorite tracks")
        } else {
            genreVisuals[title] ?: fallbackVisual
        }
    }

    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF0B0E14),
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
                            .testTag("category_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Go Back",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "Curated Category",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftCoolGrey
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = songsState) {
                is Resource.Loading -> {
                    CategoryShimmerList()
                }
                is Resource.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SoftCoolGrey,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = onBack,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text("Go Back")
                            }
                        }
                    }
                }
                is Resource.Success -> {
                    val songsList = state.data
                    if (songsList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = Color(0x33FFFFFF),
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("No tracks found.", color = SoftCoolGrey, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 160.dp)
                        ) {
                            // 1. Premium Hero Banner
                            item(key = "category_hero_banner") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(Brush.linearGradient(colors = gradientColors))
                                        .padding(24.dp)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "CATEGORY",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 1.5.sp
                                            ),
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = (-0.5).sp
                                            ),
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.9f),
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth(0.9f)
                                        )
                                        Spacer(modifier = Modifier.height(20.dp))
                                        
                                        // "Play All" Button
                                        Button(
                                            onClick = {
                                                if (songsList.isNotEmpty()) {
                                                    playerViewModel.playSong(songsList.first(), songsList)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.White,
                                                contentColor = Color.Black
                                            ),
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                                            modifier = Modifier.testTag("play_all_genre_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "Play All",
                                                    tint = Color.Black,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "PLAY ALL",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 1.sp
                                                    ),
                                                    color = Color.Black
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Popular Tracks Header with count
                            item(key = "category_popular_tracks_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Popular Tracks",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${songsList.size} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftCoolGrey
                                    )
                                }
                            }

                            // Song List
                            val first5 = songsList.take(5)
                            val remaining = songsList.drop(5)

                            itemsIndexed(first5, key = { index, song -> "${song.videoId}_$index" }) { index, song ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { playerViewModel.playSong(song, songsList) }
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 1:1 Square cropped thumbnail
                                    AsyncImage(
                                        model = song.thumbnailUrl,
                                        contentDescription = "Song cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = (-0.2).sp
                                            ),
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
                                    IconButton(
                                        onClick = { selectedSongForMenu = song },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("more_button_${song.videoId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "More",
                                            tint = SoftCoolGrey
                                        )
                                    }
                                }
                            }

                            if (songsList.size >= 5) {
                                item(key = "category_ad_banner") {
                                    Adsterra320x50Banner()
                                }
                            }

                            itemsIndexed(remaining, key = { index, song -> "${song.videoId}_${index + 5}" }) { index, song ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { playerViewModel.playSong(song, songsList) }
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 1:1 Square cropped thumbnail
                                    AsyncImage(
                                        model = song.thumbnailUrl,
                                        contentDescription = "Song cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = (-0.2).sp
                                            ),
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
                                    IconButton(
                                        onClick = { selectedSongForMenu = song },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("more_button_${song.videoId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "More",
                                            tint = SoftCoolGrey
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

    // --- SELF-CONTAINED 3-DOT MENU ---
    if (selectedSongForMenu != null) {
        SongOptionsMenu(
            song = selectedSongForMenu!!,
            musicViewModel = musicViewModel,
            playerViewModel = playerViewModel,
            onDismiss = { selectedSongForMenu = null }
        )
    }
}

@Composable
fun CategoryShimmerList() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Shimmer banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0x0DFFFFFF))
        )
        Spacer(modifier = Modifier.height(24.dp))
        // Shimmer items
        repeat(5) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x0DFFFFFF))
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(16.dp)
                            .background(Color(0x0DFFFFFF))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.3f)
                            .height(12.dp)
                            .background(Color(0x0DFFFFFF))
                    )
                }
            }
        }
    }
}
