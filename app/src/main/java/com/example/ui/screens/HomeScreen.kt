package com.example.ui.screens

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Song
import com.example.data.remote.Resource
import com.example.ui.components.Adsterra320x50Banner
import com.example.ui.components.AdsterraNativeBanner
import com.example.ui.components.HamburgerIconButton
import com.example.ui.components.SongOptionsMenu
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SoftCoolGrey
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.example.SktFlowApplication
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    photoUrl: String?,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    onOpenCategoryDetail: (title: String, query: String) -> Unit,
    onOpenPlaylistDetail: (title: String, artist: String, thumbnailUrl: String, description: String, preloadedSongs: List<Song>?, searchQuery: String?) -> Unit,
    onQuickSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recentlyPlayedResult = runCatching { musicViewModel.recentlyPlayed.collectAsState().value }
    val trendingNowResult = runCatching { musicViewModel.trendingNowSongs.collectAsState().value }
    val quickPicksResult = runCatching { musicViewModel.getPersonalizedQuickPicks().collectAsState().value }
    val likedSongsResult = runCatching { musicViewModel.localFavorites.collectAsState().value }
    val playlistsResult = runCatching { musicViewModel.playlists.collectAsState().value }

    if (recentlyPlayedResult.isFailure || trendingNowResult.isFailure || quickPicksResult.isFailure || likedSongsResult.isFailure || playlistsResult.isFailure) {
        val errorMsg = recentlyPlayedResult.exceptionOrNull()?.message
            ?: trendingNowResult.exceptionOrNull()?.message
            ?: quickPicksResult.exceptionOrNull()?.message
            ?: likedSongsResult.exceptionOrNull()?.message
            ?: playlistsResult.exceptionOrNull()?.message
            ?: "Failed to initialize state from database"
        
        HomeScreenFallback(
            message = errorMsg,
            onRetry = {
                musicViewModel.refreshTrendingNow()
                musicViewModel.refreshPersonalizedQuickPicks()
            },
            onOpenDrawer = onOpenDrawer,
            photoUrl = photoUrl
        )
        return
    }

    val recentlyPlayed = recentlyPlayedResult.getOrNull() ?: emptyList()
    val trendingNow = trendingNowResult.getOrNull() ?: emptyList()
    val quickPicks = quickPicksResult.getOrNull() ?: emptyList()
    val likedSongs = likedSongsResult.getOrNull() ?: emptyList()
    val playlists = playlistsResult.getOrNull() ?: emptyList()

    val trendingSongsForYou by musicViewModel.trendingSongsForYou.collectAsState()
    val featuredPlaylists by musicViewModel.featuredPlaylists.collectAsState()
    val isLoadingMoreFeatured by musicViewModel.isLoadingMoreFeatured.collectAsState()
    val newReleases by musicViewModel.newReleases.collectAsState()
    val isRefreshing by musicViewModel.isRefreshing.collectAsState()
    val isLoadingMoreQuickPicks by musicViewModel.isLoadingMoreQuickPicks.collectAsState()
    val isLoadingMoreTrending by musicViewModel.isLoadingMoreTrending.collectAsState()

    // Dialog & bottom sheet state
    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }
    var showNotificationSheet by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as SktFlowApplication
    val pref = app.preferencesManager

    val carouselStyleSetting by pref.getPreference(com.example.data.local.PreferencesManager.CAROUSEL_STYLE_KEY, "No Peek").collectAsState(initial = "No Peek")
    val homeCollagePatternSetting by pref.getPreference(com.example.data.local.PreferencesManager.HOME_COLLAGE_PATTERN_KEY, "Pattern A").collectAsState(initial = "Pattern A")
    val autoRotatePatternsSetting by pref.getPreference(com.example.data.local.PreferencesManager.AUTO_ROTATE_PATTERNS_KEY, false).collectAsState(initial = false)

    var currentPattern by remember(homeCollagePatternSetting) { mutableStateOf(homeCollagePatternSetting) }

    LaunchedEffect(autoRotatePatternsSetting, homeCollagePatternSetting) {
        if (autoRotatePatternsSetting) {
            val patterns = listOf("Pattern A", "Pattern B", "Grid Uniform", "Asymmetric Block")
            var idx = patterns.indexOf(homeCollagePatternSetting).coerceAtLeast(0)
            while (true) {
                kotlinx.coroutines.delay(12000L)
                idx = (idx + 1) % patterns.size
                currentPattern = patterns[idx]
            }
        } else {
            currentPattern = homeCollagePatternSetting
        }
    }

    val anniversaryAlbums = remember {
        listOf(
            AnniversaryAlbum(
                title = "Aashiqui 2",
                anniversary = "13 YEARS OF LOVE",
                movieName = "Aashiqui 2 Specials",
                description = "Relive the legendary romantic legacy of Aditya & Arohi with Tum Hi Ho, Sunn Raha Hai, Chahun Main Ya Naa.",
                searchQuery = "aashiqui 2 full album songs",
                thumbnailUrl = "https://img.youtube.com/vi/VdyBtGaspps/0.jpg"
            ),
            AnniversaryAlbum(
                title = "Kabir Singh",
                anniversary = "7 YEARS OF PASSION",
                movieName = "Kabir Singh Specials",
                description = "Experience the intense passion and heartbreak with Bekhayali, Tujhe Kitna Chahne Lage, Kaise Hua.",
                searchQuery = "kabir singh full album songs",
                thumbnailUrl = "https://img.youtube.com/vi/7vGv8W_V_aI/0.jpg"
            ),
            AnniversaryAlbum(
                title = "Yeh Jawaani Hai Deewani",
                anniversary = "13 YEARS OF FRIENDSHIP",
                movieName = "YJHD Specials",
                description = "Celebrate friendship and dreams with Kabira, Balam Pichkari, Subhanallah, Ilahi.",
                searchQuery = "yeh jawaani hai deewani songs full list",
                thumbnailUrl = "https://img.youtube.com/vi/W_yZzInAnI0/0.jpg"
            )
        )
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { musicViewModel.refreshHomeScreen() },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent),
            contentPadding = PaddingValues(bottom = 200.dp)
        ) {
            // 1. GORGEOUS TOP HEADER ROW WITH ACTIONS & BACKDROP HERO
            item(key = "home_header") {
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_home_hero),
                        contentDescription = "SKT Flow Hero Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(
                                        if (isDark) Color.Black.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                    )

                    // TOP NAVIGATION BAR
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HamburgerIconButton(
                                photoUrl = photoUrl,
                                onClick = onOpenDrawer,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "SKT Flow",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.5.sp
                                )
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            IconButton(
                                onClick = { showNotificationSheet = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            IconButton(
                                onClick = onQuickSearchClick,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Quick Search",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape)
                                        .clickable { showProfileMenu = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!photoUrl.isNullOrEmpty()) {
                                        AsyncImage(
                                            model = photoUrl,
                                            contentDescription = "Profile",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(
                                            text = "S",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showProfileMenu,
                                    onDismissRequest = { showProfileMenu = false },
                                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Account", color = MaterialTheme.colorScheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        onClick = {
                                            showProfileMenu = false
                                            showProfileDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Settings", color = MaterialTheme.colorScheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        onClick = {
                                            showProfileMenu = false
                                            onOpenSettings()
                                        }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    DropdownMenuItem(
                                        text = { Text("Sign Out", color = MaterialTheme.colorScheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Default.Logout, contentDescription = null, tint = Color.Red) },
                                        onClick = {
                                            showProfileMenu = false
                                            onSignOut()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Welcome to Flow",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Your intelligent companion, tuned to you",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2. GENRE CHIPS ROW
            item(key = "home_genre_chips") {
                GenreChipsRow(
                    onChipClick = { name, query ->
                        onOpenCategoryDetail(name, query)
                    }
                )
            }

            // 3. SPEED DIAL — 3x3 DYNAMIC PREMIUM GRID
            item(key = "home_speed_dial") {
                SpeedDialSection(
                    recentlyPlayed = recentlyPlayed,
                    likedCount = likedSongs.size,
                    playlists = playlists,
                    collagePattern = currentPattern,
                    onCardClick = { title, query ->
                        onOpenCategoryDetail(title, query)
                    }
                )
            }

            // 4. QUICK PICKS (4x1 VERTICAL LIST)
            item(key = "home_quick_picks") {
                TrendingSection(
                    songs = quickPicks,
                    isLoading = quickPicks.isEmpty(),
                    isLoadingMore = isLoadingMoreQuickPicks,
                    carouselStyle = carouselStyleSetting,
                    onLoadMore = { musicViewModel.loadMoreQuickPicks() },
                    onSongPlay = { song ->
                        playerViewModel.playSong(song, quickPicks)
                    },
                    onPlayAll = {
                        if (quickPicks.isNotEmpty()) {
                            playerViewModel.playSong(quickPicks.first(), quickPicks)
                        }
                    },
                    onMoreClick = { song ->
                        selectedSongForMenu = song
                    }
                )
            }

            // ADSTERRA 320x50 BANNER AD
            item(key = "home_ad_320x50") {
                Adsterra320x50Banner()
            }

            // 5. TRENDING SONGS FOR YOU (4x1 VERTICAL LIST)
            item(key = "home_trending_for_you") {
                TrendingSongsForYouSection(
                    songs = trendingSongsForYou,
                    isLoadingMore = isLoadingMoreTrending,
                    onLoadMore = { musicViewModel.loadMoreTrendingSongs() },
                    onSongPlay = { song ->
                        playerViewModel.playSong(song, trendingSongsForYou)
                    },
                    onMoreClick = { song ->
                        selectedSongForMenu = song
                    }
                )
            }

            // ADSTERRA NATIVE BANNER AD
            item(key = "home_ad_native") {
                AdsterraNativeBanner()
            }

            // 6. CURATED EDITORIAL / ANNIVERSARY SPECALS SECTION
            item(key = "home_anniversary") {
                AnniversarySection(
                    albums = anniversaryAlbums,
                    onAlbumClick = { album ->
                        onOpenPlaylistDetail(
                            album.title,
                            album.movieName,
                            album.thumbnailUrl,
                            album.description,
                            null,
                            album.searchQuery
                        )
                    }
                )
            }

            // 7. FEATURED PLAYLISTS SECTION
            item(key = "home_featured_playlists") {
                FeaturedPlaylistsSection(
                    playlists = featuredPlaylists,
                    isLoadingMore = isLoadingMoreFeatured,
                    onLoadMore = { musicViewModel.loadMoreFeaturedPlaylists() },
                    onPlaylistClick = { playlist ->
                        onOpenPlaylistDetail(
                            playlist.title,
                            playlist.artistName,
                            playlist.thumbnailUrl,
                            "An exclusive compilation showcasing the finest releases of ${playlist.artistName}.",
                            playlist.songs,
                            "${playlist.artistName} songs"
                        )
                    }
                )
            }

            // 8. NEW RELEASES SECTION
            item(key = "home_new_releases") {
                NewReleasesSection(
                    songs = newReleases,
                    onSongPlay = { song ->
                        playerViewModel.playSong(song, newReleases)
                    },
                    onMoreClick = { song ->
                        selectedSongForMenu = song
                    }
                )
            }

        }
    }

    // --- SONG 3-DOT OPTIONS MENU (BOTTOM SHEET) ---
    if (selectedSongForMenu != null) {
        SongOptionsMenu(
            song = selectedSongForMenu!!,
            musicViewModel = musicViewModel,
            playerViewModel = playerViewModel,
            onDismiss = { selectedSongForMenu = null }
        )
    }

    // --- NOTIFICATION SHEET ---
    if (showNotificationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "You're All Caught Up!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No new notifications. We'll alert you when fresh releases from your favorite artists are available.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { showNotificationSheet = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Close", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // --- PROFILE DIALOG OVERLAY ---
    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Profile Info",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!photoUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Profile Photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = "S",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "SKT Flow User",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "premium@sktflow.com",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Tier", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Premium Active", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Offline Sync", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Enabled", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF22C55E))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showProfileDialog = false }
                ) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
fun GenreChipsRow(
    onChipClick: (String, String) -> Unit
) {
    val genres = listOf(
        "Lofi" to "lofi",
        "Bollywood" to "bollywood clean music",
        "Punjabi" to "punjabi clean music",
        "Acoustic" to "acoustic soft clean",
        "Classical" to "indian classical instrumental"
    )

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(genres, key = { it.first }) { (name, query) ->
            SuggestionChip(
                onClick = { onChipClick(name, query) },
                label = { Text(name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@Composable
fun SpeedDialSection(
    recentlyPlayed: List<Song>,
    likedCount: Int,
    playlists: List<com.example.data.local.Playlist>,
    collagePattern: String = "Pattern A",
    onCardClick: (String, String) -> Unit
) {
    val cards = remember(recentlyPlayed, likedCount, playlists) {
        val list = mutableListOf<MoodCardItem>()
        list.add(MoodCardItem("Liked Music", "local", Icons.Default.Favorite, Color(0xFFE91E63), "Liked Music ($likedCount)"))
        
        val dynamicArtists = recentlyPlayed
            .map { it.artist }
            .distinct()
            .take(5)
            
        dynamicArtists.forEach { artist ->
            list.add(MoodCardItem(artist, "$artist clean songs", Icons.Default.MusicNote, Color(0xFF009688)))
        }

        playlists.take(3).forEach { playlist ->
            list.add(MoodCardItem(playlist.playlistName, "playlist_id:${playlist.playlistId}", Icons.Default.PlaylistPlay, Color(0xFF9C27B0)))
        }

        if (list.size < 9) {
            val fallbacks = listOf(
                MoodCardItem("Aesthetic Songs", "aesthetic lofi retro aesthetic", Icons.Default.MusicNote, Color(0xFF9C27B0)),
                MoodCardItem("Morning Chill", "morning acoustic chill beats", Icons.Default.MusicNote, Color(0xFF009688)),
                MoodCardItem("Party Anthems", "party club dance hits hindi punjabi", Icons.Default.MusicNote, Color(0xFFFF9800)),
                MoodCardItem("Focus Ambient", "focus ambient study instrumentals", Icons.Default.MusicNote, Color(0xFF2196F3)),
                MoodCardItem("Retro Gold", "hindi retro golden hits soft classic", Icons.Default.MusicNote, Color(0xFFE91E63)),
                MoodCardItem("Punjabi Hits", "punjabi clean music pop dance", Icons.Default.MusicNote, Color(0xFF4CAF50)),
                MoodCardItem("Gym Motivation", "gym workout motivational instrumentals", Icons.Default.MusicNote, Color(0xFFFF5722)),
                MoodCardItem("Sufi & Ghazal", "sufi soft ghazal light classical", Icons.Default.MusicNote, Color(0xFF00BCD4)),
                MoodCardItem("Devotional Hits", "peaceful hindi devotional bhajans aarti", Icons.Default.MusicNote, Color(0xFFFF9800))
            )
            for (fb in fallbacks) {
                if (list.size >= 9) break
                list.add(fb)
            }
        }
        list.take(9)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Speed Dial",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )

        val chunkSize = when (collagePattern.lowercase().trim()) {
            "pattern b", "grid uniform" -> 2
            else -> 3
        }

        if (collagePattern.equals("Asymmetric Block", ignoreCase = true) && cards.isNotEmpty()) {
            val heroCard = cards.first()
            val subCards = cards.drop(1).take(6)
            
            MoodCard(heroCard, heroCard.customTitle) { onCardClick(heroCard.title, heroCard.query) }
            
            val subRows = subCards.chunked(2)
            subRows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        Box(modifier = Modifier.weight(1f)) {
                            MoodCard(item, item.customTitle) { onCardClick(item.title, item.query) }
                        }
                    }
                    if (rowItems.size < 2) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            val rows = cards.chunked(chunkSize)
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        Box(modifier = Modifier.weight(1f)) {
                            MoodCard(item, item.customTitle) { onCardClick(item.title, item.query) }
                        }
                    }
                    if (rowItems.size < chunkSize) {
                        repeat(chunkSize - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

data class MoodCardItem(
    val title: String,
    val query: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentColor: Color,
    val customTitle: String? = null
)

@Composable
fun MoodCard(
    item: MoodCardItem,
    customTitle: String? = null,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(item.accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = customTitle ?: item.title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TrendingSection(
    songs: List<Song>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    carouselStyle: String = "No Peek",
    onLoadMore: () -> Unit,
    onSongPlay: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onMoreClick: (Song) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = "Quick Picks",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Quick Picks",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
            if (songs.isNotEmpty()) {
                TextButton(onClick = onPlayAll) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play All",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Play All",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (isLoading) {
            TrendingShimmerList()
        } else if (songs.isEmpty()) {
            Text(
                text = "No songs loaded yet.",
                color = SoftCoolGrey,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        } else {
            val distinctSongs = remember(songs) { songs.distinctBy { it.videoId } }
            val chunks = remember(distinctSongs) { distinctSongs.chunked(4) }
            val pageCount = chunks.size
            
            val pagerState = rememberPagerState(pageCount = { pageCount })
            
            LaunchedEffect(pagerState.currentPage, pageCount) {
                if (pageCount > 0 && pagerState.currentPage >= pageCount - 2) {
                    Log.d("TrendingSection", "Quick Picks: currentPage ${pagerState.currentPage} near end of $pageCount pages. Triggering onLoadMore().")
                    onLoadMore()
                }
            }
            
            val paddingValues = when (carouselStyle.lowercase().trim()) {
                "standard peek" -> PaddingValues(horizontal = 32.dp)
                "zoom center", "scale fade" -> PaddingValues(horizontal = 40.dp)
                else -> PaddingValues(horizontal = 24.dp)
            }
            val pageSpacingVal = when (carouselStyle.lowercase().trim()) {
                "no peek" -> 0.dp
                else -> 12.dp
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = paddingValues,
                pageSpacing = pageSpacingVal
            ) { page ->
                val pageSongs = chunks.getOrNull(page) ?: emptyList()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                            val itemScale = when (carouselStyle.lowercase().trim()) {
                                "zoom center" -> 1f - 0.15f * absOffset
                                "scale fade" -> 1f - 0.12f * absOffset
                                else -> 1f
                            }
                            val itemAlpha = when (carouselStyle.lowercase().trim()) {
                                "scale fade" -> 1f - 0.4f * absOffset
                                else -> 1f
                            }
                            scaleX = itemScale
                            scaleY = itemScale
                            alpha = itemAlpha
                        }
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pageSongs.forEach { song ->
                        CompactQuickPickCard(
                            song = song,
                            onClick = { onSongPlay(song) },
                            onMoreClick = { onMoreClick(song) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactQuickPickCard(
    song: Song,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "CompactQuickPickScale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131722)),
        border = BorderStroke(0.5.dp, Color(0x12FFFFFF)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = song.thumbnailUrl,
                contentDescription = song.title,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun TrendingShimmerList() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF131722))
            )
        }
    }
}

@Composable
fun AnniversarySection(
    albums: List<AnniversaryAlbum>,
    onAlbumClick: (AnniversaryAlbum) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Anniversary Specials",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Anniversary Specials",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(albums, key = { it.title }) { album ->
                Card(
                    onClick = { onAlbumClick(album) },
                    modifier = Modifier
                        .width(280.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131722)),
                    border = BorderStroke(0.5.dp, Color(0x14FFFFFF)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = album.thumbnailUrl,
                            contentDescription = album.title,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = album.anniversary,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = album.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = album.movieName,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftCoolGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

data class AnniversaryAlbum(
    val title: String,
    val anniversary: String,
    val movieName: String,
    val description: String,
    val searchQuery: String,
    val thumbnailUrl: String
)

@Composable
fun TrendingSongsForYouSection(
    songs: List<Song>,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    onSongPlay: (Song) -> Unit,
    onMoreClick: (Song) -> Unit
) {
    if (songs.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.TrendingUp,
                contentDescription = "Trending for You",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Trending Songs for You",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }

        val distinctSongs = remember(songs) { songs.distinctBy { it.videoId } }
        val chunks = remember(distinctSongs) { distinctSongs.chunked(4) }
        val pageCount = chunks.size
        
        val pagerState = rememberPagerState(pageCount = { pageCount })
        
        LaunchedEffect(pagerState.currentPage, pageCount) {
            if (pageCount > 0 && pagerState.currentPage >= pageCount - 2) {
                Log.d("TrendingSection", "Trending Songs for You: currentPage ${pagerState.currentPage} near end of $pageCount pages. Triggering onLoadMore().")
                onLoadMore()
            }
        }
        
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            pageSpacing = 12.dp
        ) { page ->
            val pageSongs = chunks.getOrNull(page) ?: emptyList()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pageSongs.forEach { song ->
                    CompactQuickPickCard(
                        song = song,
                        onClick = { onSongPlay(song) },
                        onMoreClick = { onMoreClick(song) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun FeaturedPlaylistsSection(
    playlists: List<com.example.data.repository.FeaturedPlaylist>,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    onPlaylistClick: (com.example.data.repository.FeaturedPlaylist) -> Unit
) {
    if (playlists.isEmpty()) return

    val listState = rememberLazyListState()
    
    // Check if user is scrolling to the end
    val shouldLoadMore = remember {
        derivedStateOf {
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf false
            lastVisibleItem.index >= listState.layoutInfo.totalItemsCount - 2
        }
    }
    
    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value) {
            onLoadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.QueueMusic,
                contentDescription = "Featured Playlists",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Featured Playlists for You",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }

        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(playlists, key = { it.title }) { playlist ->
                FeaturedPlaylistCard(
                    playlist = playlist,
                    onClick = { onPlaylistClick(playlist) }
                )
            }
            
            if (isLoadingMore) {
                item(key = "featured_loading_indicator") {
                    Box(
                        modifier = Modifier
                            .width(180.dp)
                            .height(240.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeaturedPlaylistCard(
    playlist: com.example.data.repository.FeaturedPlaylist,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .width(180.dp)
            .clip(RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131722)),
        border = BorderStroke(0.5.dp, Color(0x14FFFFFF)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = playlist.thumbnailUrl,
                    contentDescription = playlist.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = playlist.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "by ${playlist.artistName}",
                style = MaterialTheme.typography.bodySmall,
                color = SoftCoolGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NewReleasesSection(
    songs: List<Song>,
    onSongPlay: (Song) -> Unit,
    onMoreClick: (Song) -> Unit
) {
    if (songs.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.NewReleases,
                contentDescription = "New Releases",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "New Releases",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(songs, key = { it.videoId }) { song ->
                QuickPickCard(
                    song = song,
                    onClick = { onSongPlay(song) },
                    onMoreClick = { onMoreClick(song) }
                )
            }
        }
    }
}

@Composable
fun QuickPickCard(
    song: Song,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "QuickPickCardScale"
    )

    Card(
        modifier = Modifier
            .width(150.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131722)),
        border = BorderStroke(0.5.dp, Color(0x14FFFFFF)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = song.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .testTag("more_button_${song.videoId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodySmall,
                color = SoftCoolGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 4.dp)
            )
        }
    }
}

@Composable
fun HomeScreenFallback(
    message: String?,
    onRetry: () -> Unit,
    onOpenDrawer: () -> Unit,
    photoUrl: String?
) {
    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("SKT Flow", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    HamburgerIconButton(photoUrl = photoUrl, onClick = onOpenDrawer)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Initialization Error",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message ?: "An unknown database or sync error occurred.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Retry Connection", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
