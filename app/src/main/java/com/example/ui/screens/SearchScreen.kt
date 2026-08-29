package com.example.ui.screens

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Song
import com.example.data.remote.Resource
import com.example.ui.components.Adsterra320x50Banner
import com.example.ui.components.AdsterraNativeBanner
import com.example.ui.components.HamburgerIconButton
import com.example.ui.components.SongOptionsMenu
import androidx.compose.material.icons.filled.MoreVert
import com.example.ui.theme.DeepSpaceDark
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SoftCoolGrey
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    photoUrl: String?,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var queryText by remember { mutableStateOf("") }
    val searchState by musicViewModel.searchState.collectAsState()
    val searchHistory by musicViewModel.searchHistory.collectAsState()
    val autocompleteSuggestions by musicViewModel.autocompleteSuggestions.collectAsState()
    val focusManager = LocalFocusManager.current
    var relatedSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            musicViewModel.clearAutocompleteSuggestions()
        }
    }

    LaunchedEffect(searchState) {
        val state = searchState
        if (state is Resource.Success && state.data.isNotEmpty()) {
            val topSong = state.data.first()
            relatedSongs = emptyList()
            try {
                val res = musicViewModel.extractorRepository.getRelatedSongs(topSong.videoId, filterIndividual = true)
                if (res is Resource.Success) {
                    relatedSongs = res.data.distinctBy { it.videoId }
                }
            } catch (e: Exception) {
                Log.e("SearchScreen", "Failed to fetch related songs for $topSong", e)
            }
        } else {
            relatedSongs = emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Search Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, top = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HamburgerIconButton(
                photoUrl = photoUrl,
                onClick = onOpenDrawer
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Search",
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
        }

        // Custom stylized search bar
        OutlinedTextField(
            value = queryText,
            onValueChange = {
                queryText = it
                musicViewModel.fetchAutocompleteSuggestions(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("search_input"),
            placeholder = { Text("Tracks, artists, channels...", color = SoftCoolGrey) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search icon",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (queryText.isNotEmpty()) {
                    IconButton(onClick = {
                        queryText = ""
                        musicViewModel.clearAutocompleteSuggestions()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = SoftCoolGrey
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(
                onSearch = {
                    musicViewModel.search(queryText)
                    focusManager.clearFocus()
                }
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // Main Search Content
            Column(modifier = Modifier.fillMaxSize()) {
                when (val state = searchState) {
                    is Resource.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.0f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is Resource.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.0f)
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Extraction Failed",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftCoolGrey,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { musicViewModel.search(queryText) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Try Again", color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                    }
                    is Resource.Success -> {
                        val songs = state.data
                        if (songs.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1.0f),
                                contentPadding = PaddingValues(bottom = 200.dp)
                            ) {
                                // 1. Top Result Header & Card
                                item(key = "search_top_result") {
                                    val topSong = songs.first()
                                    Text(
                                        text = "Top Result",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                                    )
                                    
                                    Card(
                                        onClick = { playerViewModel.playSong(topSong, songs) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = topSong.thumbnailUrl,
                                                contentDescription = topSong.title,
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(12.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = topSong.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = topSong.artist,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = SoftCoolGrey,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "Play",
                                                    tint = Color.Black,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // 2. Songs Header & remaining results
                                item(key = "search_songs_header") {
                                    Text(
                                        text = "Songs",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
                                    )
                                }

                                val otherSongs = songs.drop(1)
                                val first5 = otherSongs.take(5)
                                val remaining = otherSongs.drop(5)
                                val next5 = remaining.take(5)
                                val afterNext5 = remaining.drop(5)

                                items(first5, key = { it.videoId }) { song ->
                                    SearchResultItem(
                                        song = song,
                                        onClick = { playerViewModel.playSong(song, songs) },
                                        onMoreClick = { selectedSongForMenu = song }
                                    )
                                }

                                if (first5.isNotEmpty()) {
                                    item(key = "search_ad_native") {
                                        AdsterraNativeBanner()
                                    }
                                }

                                items(next5, key = { it.videoId }) { song ->
                                    SearchResultItem(
                                        song = song,
                                        onClick = { playerViewModel.playSong(song, songs) },
                                        onMoreClick = { selectedSongForMenu = song }
                                    )
                                }

                                if (remaining.size >= 5) {
                                    item(key = "search_ad_320x50") {
                                        Adsterra320x50Banner()
                                    }
                                }

                                items(afterNext5, key = { it.videoId }) { song ->
                                    SearchResultItem(
                                        song = song,
                                        onClick = { playerViewModel.playSong(song, songs) },
                                        onMoreClick = { selectedSongForMenu = song }
                                    )
                                }

                                // 3. Recommended & Suggested tracks based on the top result
                                if (relatedSongs.isNotEmpty()) {
                                    item(key = "search_recommended_header") {
                                        Text(
                                            text = "Recommended & Suggested",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
                                        )
                                    }

                                    items(relatedSongs, key = { it.videoId }) { song ->
                                        SearchResultItem(
                                            song = song,
                                            onClick = { playerViewModel.playSong(song, relatedSongs) },
                                            onMoreClick = { selectedSongForMenu = song }
                                        )
                                    }
                                }
                            }
                        } else {
                            // Show search history if query is empty or no results
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1.0f)
                            ) {
                                if (searchHistory.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Recent Searches",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        TextButton(onClick = { musicViewModel.clearSearchHistory() }) {
                                            Text("Clear All", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                        items(searchHistory, key = { it.id }) { history ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        queryText = history.query
                                                        musicViewModel.search(history.query)
                                                        focusManager.clearFocus()
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.History,
                                                    contentDescription = "History",
                                                    tint = SoftCoolGrey,
                                                    modifier = Modifier.padding(end = 16.dp)
                                                )
                                                Text(
                                                    text = history.query,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    modifier = Modifier.weight(1.0f)
                                                )
                                                IconButton(onClick = { musicViewModel.deleteSearchHistory(history.id) }) {
                                                    Icon(
                                                        imageVector = Icons.Default.Clear,
                                                        contentDescription = "Delete search suggestion",
                                                        tint = SoftCoolGrey,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // Empty state
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.size(64.dp)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = "Search YouTube Audio Streams",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = SoftCoolGrey
                                            )
                                            Text(
                                                text = "Type search query and press search on keyboard",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SoftCoolGrey.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Real-time Autocomplete Suggestions Dropdown/Overlay
            if (autocompleteSuggestions.isNotEmpty() && queryText.trim().isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .align(Alignment.TopCenter),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1E222A)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        autocompleteSuggestions.forEach { suggestion ->
                            val isRecent = searchHistory.any { it.query.equals(suggestion, ignoreCase = true) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        queryText = suggestion
                                        musicViewModel.search(suggestion)
                                        focusManager.clearFocus()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isRecent) Icons.Default.History else Icons.Default.Search,
                                    contentDescription = if (isRecent) "Recent search" else "Search suggestion",
                                    tint = if (isRecent) MaterialTheme.colorScheme.primary else SoftCoolGrey,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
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
            onDismiss = { selectedSongForMenu = null }
        )
    }
}

@Composable
fun SearchResultItem(
    song: Song,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "SearchResultItemScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            AsyncImage(
                model = song.thumbnailUrl,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1.0f)
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1.0f, fill = false)
                )
                if (song.durationSeconds > 0) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                    Text(
                        text = song.durationFormatted,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }
            }
        }

        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More Options",
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
        }
    }
}
