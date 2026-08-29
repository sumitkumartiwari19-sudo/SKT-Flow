package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SktFlowApplication
import com.example.data.local.Playlist
import com.example.data.local.SearchHistory
import com.example.data.model.Song
import com.example.data.remote.NewPipeExtractorRepository
import com.example.data.remote.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private var isColdStartDone = false
    }

    private val app = application as SktFlowApplication
    private val repository = app.repository
    val extractorRepository = NewPipeExtractorRepository.getInstance()

    // Search state
    private val _searchState = MutableStateFlow<Resource<List<Song>>>(Resource.Success(emptyList()))
    val searchState: StateFlow<Resource<List<Song>>> = _searchState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Playlist Import State
    sealed class ImportStatus {
        object Idle : ImportStatus()
        data class Progress(val message: String) : ImportStatus()
        data class Success(val playlistName: String, val count: Int, val hasMore: Boolean) : ImportStatus()
        data class Error(val message: String) : ImportStatus()
    }

    private val _importState = MutableStateFlow<ImportStatus>(ImportStatus.Idle)
    val importState: StateFlow<ImportStatus> = _importState.asStateFlow()

    fun resetImportState() {
        _importState.value = ImportStatus.Idle
    }

    fun importYoutubeUrl(url: String) {
        viewModelScope.launch {
            val cleaned = url.trim()
            if (cleaned.isBlank()) {
                _importState.value = ImportStatus.Error("Please enter a valid URL")
                return@launch
            }
            
            _importState.value = ImportStatus.Progress("Analyzing URL...")
            
            val isPlaylist = cleaned.contains("list=") || cleaned.contains("playlist?")
            if (isPlaylist) {
                _importState.value = ImportStatus.Progress("Connecting to YouTube playlist...")
                val result = extractorRepository.extractPlaylist(cleaned) { count ->
                    _importState.value = ImportStatus.Progress("Importing... $count songs loaded")
                }
                
                when (result) {
                    is Resource.Success -> {
                        val (playlistName, songs) = result.data
                        if (songs.isEmpty()) {
                            _importState.value = ImportStatus.Error("No songs found in this playlist.")
                            return@launch
                        }
                        
                        _importState.value = ImportStatus.Progress("Saving $playlistName (${songs.size} songs) to local database...")
                        // Create playlist
                        val playlistId = repository.createPlaylist(playlistName)
                        // Add each song
                        songs.forEachIndexed { index, song ->
                            repository.addSongToPlaylist(playlistId, song, index)
                        }
                        
                        // Sync with cloud backup if supported
                        try {
                            app.cloudBackupRepository.syncCreatePlaylist(playlistId, playlistName)
                            app.cloudBackupRepository.syncPlaylistSongs(playlistId, playlistName)
                        } catch (e: Exception) {
                            Log.e("MusicViewModel", "Sync imported playlist error", e)
                        }
                        
                        val hasMore = songs.size >= 300
                        _importState.value = ImportStatus.Success(playlistName, songs.size, hasMore)
                    }
                    is Resource.Error -> {
                        _importState.value = ImportStatus.Error(result.message ?: "Failed to import playlist")
                    }
                    else -> {}
                }
            } else {
                // Single song import
                _importState.value = ImportStatus.Progress("Connecting to YouTube video...")
                val result = extractorRepository.extractSingleSong(cleaned)
                when (result) {
                    is Resource.Success -> {
                        val song = result.data
                        _importState.value = ImportStatus.Progress("Saving Single Song to \"YT Single Import\"...")
                        
                        // Check if "YT Single Import" playlist exists or create it
                        val playlistName = "YT Single Import"
                        var existingPlaylist = repository.playlists.first().find { it.playlistName == playlistName }
                        val playlistId = if (existingPlaylist != null) {
                            existingPlaylist.playlistId
                        } else {
                            repository.createPlaylist(playlistName)
                        }
                        
                        val currentSongs = repository.getSongsForPlaylist(playlistId).first()
                        if (currentSongs.any { it.videoId == song.videoId }) {
                            _importState.value = ImportStatus.Error("This song is already in your \"YT Single Import\" playlist.")
                            return@launch
                        }
                        
                        repository.addSongToPlaylist(playlistId, song, currentSongs.size)
                        
                        // Sync with cloud backup
                        try {
                            app.cloudBackupRepository.syncCreatePlaylist(playlistId, playlistName)
                            app.cloudBackupRepository.syncPlaylistSongs(playlistId, playlistName)
                        } catch (e: Exception) {
                            Log.e("MusicViewModel", "Sync single song error", e)
                        }
                        
                        _importState.value = ImportStatus.Success(playlistName, 1, false)
                    }
                    is Resource.Error -> {
                        _importState.value = ImportStatus.Error(result.message ?: "Failed to import song")
                    }
                    else -> {}
                }
            }
        }
    }

    // Autocomplete Suggestions
    private val _autocompleteSuggestions = MutableStateFlow<List<String>>(emptyList())
    val autocompleteSuggestions: StateFlow<List<String>> = _autocompleteSuggestions.asStateFlow()

    private var autocompleteJob: kotlinx.coroutines.Job? = null

    fun fetchAutocompleteSuggestions(query: String) {
        autocompleteJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _autocompleteSuggestions.value = emptyList()
            return
        }

        autocompleteJob = viewModelScope.launch {
            delay(350) // 350ms debounce
            val suggestions = extractorRepository.getAutocompleteSuggestions(trimmed)
            _autocompleteSuggestions.value = suggestions.take(8)
        }
    }

    fun clearAutocompleteSuggestions() {
        autocompleteJob?.cancel()
        _autocompleteSuggestions.value = emptyList()
    }

    // Playlists
    val playlists: StateFlow<List<Playlist>> = repository.playlists
        .catch { e ->
            Log.e("MusicViewModel", "Error in playlists flow", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search History
    val searchHistory: StateFlow<List<SearchHistory>> = repository.searchHistory
        .flowOn(Dispatchers.Default)
        .catch { e ->
            Log.e("MusicViewModel", "Error in searchHistory flow", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recently played
    val recentlyPlayed = repository.recentlyPlayed
        .map { historyList ->
            historyList.distinctBy { it.videoId }.map { history ->
                Song(
                    videoId = history.videoId,
                    title = history.title,
                    artist = history.channelName,
                    thumbnailUrl = history.thumbnailUrl,
                    durationSeconds = 0 // Cached history has no duration stored
                )
            }
        }
        .flowOn(Dispatchers.Default)
        .catch { e ->
            Log.e("MusicViewModel", "Error in recentlyPlayed flow", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Personalized home sections state flows
    private val _trendingSongsForYou = MutableStateFlow<List<Song>>(emptyList())
    val trendingSongsForYou: StateFlow<List<Song>> = _trendingSongsForYou.asStateFlow()

    private val _featuredPlaylists = MutableStateFlow<List<com.example.data.repository.FeaturedPlaylist>>(emptyList())
    val featuredPlaylists: StateFlow<List<com.example.data.repository.FeaturedPlaylist>> = _featuredPlaylists.asStateFlow()

    private val _newReleases = MutableStateFlow<List<Song>>(emptyList())
    val newReleases: StateFlow<List<Song>> = _newReleases.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun search(query: String) {
        clearAutocompleteSuggestions()
        if (query.trim().isEmpty()) {
            _searchState.value = Resource.Success(emptyList())
            return
        }
        _searchQuery.value = query
        _searchState.value = Resource.Loading

        viewModelScope.launch {
            repository.insertSearchHistory(query)
            val result = extractorRepository.searchSongs(query)
            _searchState.value = result
        }
    }

    fun deleteSearchHistory(id: Long) {
        viewModelScope.launch {
            repository.deleteSearchHistory(id)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
        }
    }

    fun clearRecentlyPlayed() {
        viewModelScope.launch {
            repository.clearRecentlyPlayed()
        }
    }

    fun removeFromRecentlyPlayed(videoId: String) {
        viewModelScope.launch {
            repository.deletePlayHistoryByVideoId(videoId)
        }
    }

    fun createPlaylist(name: String, songToAutoAdd: Song? = null) {
        viewModelScope.launch {
            val playlistId = repository.createPlaylist(name)
            try {
                app.cloudBackupRepository.syncCreatePlaylist(playlistId, name)
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Create playlist sync error", e)
            }
            if (songToAutoAdd != null) {
                repository.addSongToPlaylist(playlistId, songToAutoAdd, 0)
                try {
                    app.cloudBackupRepository.syncPlaylistSongs(playlistId, name)
                } catch (e: Exception) {
                    Log.e("MusicViewModel", "Sync playlist songs error", e)
                }
            }
        }
    }

    private val playlistSongsCache = java.util.concurrent.ConcurrentHashMap<Long, StateFlow<List<Song>>>()

    fun deletePlaylist(playlistId: Long) {
        playlistSongsCache.remove(playlistId)
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            try {
                app.cloudBackupRepository.syncDeletePlaylist(playlistId)
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Delete playlist sync error", e)
            }
        }
    }

    fun getSongsForPlaylist(playlistId: Long): StateFlow<List<Song>> {
        return playlistSongsCache.getOrPut(playlistId) {
            repository.getSongsForPlaylist(playlistId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }
    }

    fun addSongToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch {
            val playlistName = repository.playlists.first().find { it.playlistId == playlistId }?.playlistName ?: "Playlist"
            val size = repository.getSongsForPlaylist(playlistId).firstOrNull()?.size ?: 0
            repository.addSongToPlaylist(playlistId, song, size)
            try {
                app.cloudBackupRepository.syncPlaylistSongs(playlistId, playlistName)
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Sync playlist songs error", e)
            }
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, videoId: String) {
        viewModelScope.launch {
            val playlistName = repository.playlists.first().find { it.playlistId == playlistId }?.playlistName ?: "Playlist"
            repository.removeSongFromPlaylist(playlistId, videoId)
            try {
                app.cloudBackupRepository.syncPlaylistSongs(playlistId, playlistName)
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Sync playlist songs error", e)
            }
        }
    }

    fun savePlaylistWithSongs(playlistName: String, songs: List<Song>) {
        viewModelScope.launch {
            try {
                val existing = repository.playlists.first().find { it.playlistName.trim().lowercase() == playlistName.trim().lowercase() }
                val playlistId = existing?.playlistId ?: repository.createPlaylist(playlistName)
                
                songs.forEachIndexed { index, song ->
                    repository.addSongToPlaylist(playlistId, song, index)
                }
                
                app.cloudBackupRepository.syncPlaylistSongs(playlistId, playlistName)
            } catch (e: Exception) {
                Log.e("MusicViewModel", "savePlaylistWithSongs error", e)
            }
        }
    }

    fun downloadPlaylist(playlistName: String, songs: List<Song>) {
        viewModelScope.launch {
            try {
                val existing = repository.playlists.first().find { it.playlistName.trim().lowercase() == playlistName.trim().lowercase() }
                val playlistId = existing?.playlistId ?: repository.createPlaylist(playlistName)
                
                songs.forEachIndexed { index, song ->
                    repository.addSongToPlaylist(playlistId, song, index)
                }
                
                app.cloudBackupRepository.syncPlaylistSongs(playlistId, playlistName)
            } catch (e: Exception) {
                Log.e("MusicViewModel", "downloadPlaylist reference save error", e)
            }
            
            // Trigger background downloads
            songs.forEach { song ->
                downloadSong(song, isPlaylistDownload = true, playlistNameRef = playlistName)
            }
        }
    }

    // Home Section Caching & Fetching
    val trendingNowSongs = repository.getCachedSongsBySection("Trending Now")
        .catch { e ->
            Log.e("MusicViewModel", "Error in trendingNowSongs flow", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quickPicksSongs = repository.getCachedSongsBySection("Quick Picks")
        .catch { e ->
            Log.e("MusicViewModel", "Error in quickPicksSongs flow", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _quickPicksList = MutableStateFlow<List<Song>>(emptyList())
    val quickPicksList: StateFlow<List<Song>> = _quickPicksList.asStateFlow()

    private val _isLoadingMoreQuickPicks = MutableStateFlow(false)
    val isLoadingMoreQuickPicks: StateFlow<Boolean> = _isLoadingMoreQuickPicks.asStateFlow()

    private val _isLoadingMoreTrending = MutableStateFlow(false)
    val isLoadingMoreTrending: StateFlow<Boolean> = _isLoadingMoreTrending.asStateFlow()

    private var quickPicksOffset = 3
    private var trendingOffset = 3

    private val popularArtists = listOf(
        "Arijit Singh", "Shreya Ghoshal", "Diljit Dosanjh", "Pritam", "Atif Aslam", 
        "A.R. Rahman", "Sidhu Moose Wala", "Badshah", "Honey Singh", "Anirudh Ravichander",
        "Jubin Nautiyal", "Neha Kakkar", "Darshan Raval", "Armaan Malik", "Sunidhi Chauhan",
        "Guru Randhawa", "Divine", "Kishore Kumar", "Lata Mangeshkar", "Udit Narayan",
        "Alka Yagnik", "Kumar Sanu", "Sonu Nigam", "KK", "Mohit Chauhan"
    )

    fun getPersonalizedQuickPicks(): StateFlow<List<Song>> = quickPicksList

    val localFavorites = repository.localFavorites
        .flowOn(Dispatchers.Default)
        .catch { e ->
            Log.e("MusicViewModel", "Error in localFavorites flow", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedSongs = repository.downloadedSongs
        .flowOn(Dispatchers.Default)
        .catch { e ->
            Log.e("MusicViewModel", "Error in downloadedSongs flow", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Auto-fetch caches on startup (with strict cold-start only behavior for Quick Picks)
    init {
        viewModelScope.launch {
            repository.cleanDuplicatePlayHistory()
        }

        viewModelScope.launch {
            quickPicksSongs.collect { songs ->
                if (songs.isNotEmpty()) {
                    if (_quickPicksList.value.isEmpty() || _quickPicksList.value.size <= songs.size) {
                        _quickPicksList.value = songs
                    }
                }
            }
        }

        viewModelScope.launch {
            // Check if we have cached trending songs, if not or on startup, refresh
            try {
                val cached = repository.getCachedSongsBySection("Trending Now").firstOrNull() ?: emptyList()
                if (cached.isEmpty()) {
                    refreshTrendingNow()
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Failed to auto-refresh Trending Now", e)
            }
            
            // Check cold start trigger to refresh personalized Quick Picks
            if (!isColdStartDone) {
                isColdStartDone = true
                Log.d("MusicViewModel", "App Cold Start detected! Triggering Quick Picks personalization.")
                refreshPersonalizedQuickPicks()
            }

            // Load personalized sections on startup
            loadPersonalizedSections()
        }
    }

    fun loadPersonalizedSections() {
        viewModelScope.launch {
            if (_trendingSongsForYou.value.isEmpty()) {
                refreshTrendingSongsForYou()
            }
            if (_featuredPlaylists.value.isEmpty()) {
                refreshFeaturedPlaylists()
            }
            if (_newReleases.value.isEmpty()) {
                refreshNewReleases()
            }
        }
    }

    fun refreshTrendingSongsForYou() {
        viewModelScope.launch {
            try {
                val playHistoryList = repository.recentlyPlayed.first()
                val result = repository.fetchTrendingForYou(playHistoryList)
                _trendingSongsForYou.value = result
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Failed to refresh Trending Songs for You", e)
            }
        }
    }

    // Pagination state for featured playlists
    private val _isLoadingMoreFeatured = MutableStateFlow(false)
    val isLoadingMoreFeatured: StateFlow<Boolean> = _isLoadingMoreFeatured.asStateFlow()

    private var loadedArtistsAndGenres = mutableSetOf<String>()
    private var allCurationSources = mutableListOf<CurationSource>()
    private var currentSourceIndex = 0

    sealed class CurationSource {
        data class Artist(val name: String) : CurationSource()
        data class Genre(val name: String, val query: String) : CurationSource()
    }

    fun initFeaturedPlaylistsSources() {
        viewModelScope.launch {
            try {
                val list = mutableListOf<CurationSource>()
                
                // 1. Get user's top played artists from recently played
                val recentHistory = repository.recentlyPlayed.first()
                val recentArtists = recentHistory.map { it.channelName }.distinct().filter { it.isNotBlank() }
                recentArtists.forEach { artist ->
                    list.add(CurationSource.Artist(artist))
                }

                // 2. Add some fallback popular artists
                val popularArtists = listOf(
                    "Arijit Singh", "Shreya Ghoshal", "Diljit Dosanjh", "Pritam", 
                    "Atif Aslam", "A.R. Rahman", "Sonu Nigam", "KK", "Mohit Chauhan", 
                    "Sachet Tandon", "Jubin Nautiyal", "Neha Kakkar", "Darshan Raval"
                )
                popularArtists.forEach { artist ->
                    if (!recentArtists.contains(artist)) {
                        list.add(CurationSource.Artist(artist))
                    }
                }

                // 3. Add genre/song based fallbacks for endlessness
                val genreSources = listOf(
                    CurationSource.Genre("Romantic Melodies", "romantic hindi songs 2026"),
                    CurationSource.Genre("Sad & Broken", "sad hindi songs breakup 2026"),
                    CurationSource.Genre("90s Nostalgia", "90s bollywood classics romantic"),
                    CurationSource.Genre("Party Anthems", "bollywood dance party songs 2026"),
                    CurationSource.Genre("Sufi & Soul", "sufi hindi songs lofi"),
                    CurationSource.Genre("Punjabi Club", "latest punjabi high energy songs"),
                    CurationSource.Genre("Indie Pop", "indian indie pop hits lofi"),
                    CurationSource.Genre("Devotional Peace", "bhakti songs peaceful")
                )
                list.addAll(genreSources)

                allCurationSources = list
                currentSourceIndex = 0
                loadedArtistsAndGenres.clear()
                
                // Now load the initial batch (e.g. 3 playlists)
                loadInitialFeaturedPlaylists()
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Failed to initialize featured playlist sources", e)
            }
        }
    }

    private fun loadInitialFeaturedPlaylists() {
        viewModelScope.launch {
            if (allCurationSources.isEmpty()) return@launch
            
            val initialBatch = mutableListOf<com.example.data.repository.FeaturedPlaylist>()
            var count = 0
            while (currentSourceIndex < allCurationSources.size && count < 3) {
                val source = allCurationSources[currentSourceIndex]
                currentSourceIndex++
                
                val playlist = fetchPlaylistForSource(source)
                if (playlist != null) {
                    initialBatch.add(playlist)
                    count++
                }
            }
            _featuredPlaylists.value = initialBatch
        }
    }

    private suspend fun fetchPlaylistForSource(source: CurationSource): com.example.data.repository.FeaturedPlaylist? {
        return try {
            when (source) {
                is CurationSource.Artist -> {
                    val name = source.name
                    if (loadedArtistsAndGenres.contains(name)) return null
                    loadedArtistsAndGenres.add(name)
                    
                    val result = extractorRepository.searchSongs("$name songs", filterIndividual = true, desiredCount = 100)
                    if (result is Resource.Success && result.data.isNotEmpty()) {
                        val songs = result.data.take(100)
                        val thumb = songs.firstOrNull()?.thumbnailUrl ?: "https://img.youtube.com/vi/VdyBtGaspps/0.jpg"
                        com.example.data.repository.FeaturedPlaylist(
                            title = "Presenting $name",
                            artistName = name,
                            songs = songs,
                            thumbnailUrl = thumb
                        )
                    } else null
                }
                is CurationSource.Genre -> {
                    val name = source.name
                    if (loadedArtistsAndGenres.contains(name)) return null
                    loadedArtistsAndGenres.add(name)
                    
                    val result = extractorRepository.searchSongs(source.query, filterIndividual = true, desiredCount = 100)
                    if (result is Resource.Success && result.data.isNotEmpty()) {
                        val songs = result.data.take(100)
                        val thumb = songs.firstOrNull()?.thumbnailUrl ?: "https://img.youtube.com/vi/VdyBtGaspps/0.jpg"
                        com.example.data.repository.FeaturedPlaylist(
                            title = name,
                            artistName = "Curated Mix",
                            songs = songs,
                            thumbnailUrl = thumb
                        )
                    } else null
                }
            }
        } catch (e: Exception) {
            Log.e("MusicViewModel", "Failed to fetch playlist for source: $source", e)
            null
        }
    }

    fun loadMoreFeaturedPlaylists() {
        if (_isLoadingMoreFeatured.value) return
        viewModelScope.launch {
            _isLoadingMoreFeatured.value = true
            try {
                var loadedPlaylist: com.example.data.repository.FeaturedPlaylist? = null
                
                // Keep trying sources until we find a valid one or run out
                while (currentSourceIndex < allCurationSources.size && loadedPlaylist == null) {
                    val source = allCurationSources[currentSourceIndex]
                    currentSourceIndex++
                    loadedPlaylist = fetchPlaylistForSource(source)
                }
                
                // If we ran out of predefined sources, generate some infinite ones dynamically!
                if (loadedPlaylist == null) {
                    val fallbackGenres = listOf(
                        "Romantic Melodies", "Sad & Broken", "90s Nostalgia", "Party Anthems", 
                        "Sufi & Soul", "Punjabi Club", "Indie Pop", "Devotional Peace"
                    )
                    val randomGenreName = fallbackGenres.random()
                    val searchWord = when (randomGenreName) {
                        "Romantic Melodies" -> "bollywood romantic love hits"
                        "Sad & Broken" -> "sad break up hindi songs lofi"
                        "90s Nostalgia" -> "90s hit old songs hindi"
                        "Party Anthems" -> "high energy party dance punjabi hindi"
                        "Sufi & Soul" -> "soulful sufi qawwali hits"
                        "Punjabi Club" -> "hottest trending punjabi club songs"
                        "Indie Pop" -> "indian indie chill pop hits"
                        else -> "peaceful devotional mantra bhajans"
                    }
                    val randomizedQuery = "$searchWord ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)}"
                    
                    val result = extractorRepository.searchSongs(randomizedQuery, filterIndividual = true, desiredCount = 100)
                    if (result is Resource.Success && result.data.isNotEmpty()) {
                        val songs = result.data.take(100)
                        val thumb = songs.firstOrNull()?.thumbnailUrl ?: "https://img.youtube.com/vi/VdyBtGaspps/0.jpg"
                        loadedPlaylist = com.example.data.repository.FeaturedPlaylist(
                            title = "$randomGenreName Mix",
                            artistName = "Aesthetic Mix",
                            songs = songs,
                            thumbnailUrl = thumb
                        )
                    }
                }
                
                if (loadedPlaylist != null) {
                    val currentList = _featuredPlaylists.value.toMutableList()
                    currentList.add(loadedPlaylist)
                    _featuredPlaylists.value = currentList
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Failed to load more featured playlists", e)
            } finally {
                _isLoadingMoreFeatured.value = false
            }
        }
    }

    fun refreshFeaturedPlaylists() {
        initFeaturedPlaylistsSources()
    }

    fun refreshNewReleases() {
        viewModelScope.launch {
            try {
                val result = repository.fetchNewReleases()
                _newReleases.value = result
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Failed to refresh New Releases", e)
            }
        }
    }

    fun refreshHomeScreen() {
        viewModelScope.launch {
            _isRefreshing.value = true
            quickPicksOffset = 3
            trendingOffset = 3
            try {
                coroutineScope {
                    val quickPicksDeferred = async {
                        try {
                            refreshPersonalizedQuickPicks()
                        } catch (e: Exception) {
                            Log.e("MusicViewModel", "Error refreshing quick picks in bg", e)
                        }
                    }
                    val trendingDeferred = async {
                        try {
                            val playHistoryList = repository.recentlyPlayed.first()
                            val result = repository.fetchTrendingForYou(playHistoryList)
                            _trendingSongsForYou.value = result
                        } catch (e: Exception) {
                            Log.e("MusicViewModel", "Error refreshing trending songs in bg", e)
                        }
                    }
                    val featuredDeferred = async {
                        try {
                            initFeaturedPlaylistsSources()
                        } catch (e: Exception) {
                            Log.e("MusicViewModel", "Error refreshing featured playlists in bg", e)
                        }
                    }
                    val newReleasesDeferred = async {
                        try {
                            val result = repository.fetchNewReleases()
                            _newReleases.value = result
                        } catch (e: Exception) {
                            Log.e("MusicViewModel", "Error refreshing new releases in bg", e)
                        }
                    }
                    quickPicksDeferred.await()
                    trendingDeferred.await()
                    featuredDeferred.await()
                    newReleasesDeferred.await()
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Failed to refresh Home Screen", e)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun refreshTrendingNow() {
        viewModelScope.launch {
            try {
                val result = extractorRepository.searchSongs("bollywood trending songs 2026")
                if (result is Resource.Success && result.data.isNotEmpty()) {
                    repository.cacheSongsForSection("Trending Now", result.data)
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Failed to refresh Trending Now", e)
            }
        }
    }

    fun refreshPersonalizedQuickPicks() {
        viewModelScope.launch {
            try {
                // Update last refreshed timestamp
                val now = System.currentTimeMillis()
                app.settingsRepository.updateQuickPicksLastRefreshed(now)

                val recentList = repository.recentlyPlayed.first()
                val topArtists = recentList.mapNotNull { it.channelName }
                    .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                    .distinct()
                    .take(3)

                val artistsToQuery = if (topArtists.isNotEmpty()) {
                    topArtists
                } else {
                    val cleanPopularArtists = listOf("Arijit Singh", "Shreya Ghoshal", "Diljit Dosanjh", "Pritam", "Atif Aslam", "A.R. Rahman")
                    cleanPopularArtists.shuffled().take(3)
                }

                val songs = mutableListOf<Song>()
                Log.d("MusicViewModel", "Personalizing Quick Picks with artists: $artistsToQuery")
                
                // Fetch for each artist in parallel
                val deferredSongs = artistsToQuery.map { artist ->
                    val query = "$artist songs"
                    try {
                        val result = extractorRepository.searchSongs(query, filterIndividual = true)
                        val artistSongs = if (result is Resource.Success) result.data else emptyList()
                        
                        // Fallback: if after filtering we don't have enough results (less than 3), try "{artist} song"
                        if (artistSongs.size < 3) {
                            val fallbackQuery = "$artist song"
                            val fallbackResult = extractorRepository.searchSongs(fallbackQuery, filterIndividual = true)
                            if (fallbackResult is Resource.Success) artistSongs + fallbackResult.data else artistSongs
                        } else {
                            artistSongs
                        }
                    } catch (e: Exception) {
                        Log.e("MusicViewModel", "Failed to fetch songs for artist query $query", e)
                        emptyList()
                    }
                }
                val combined = deferredSongs.flatten().distinctBy { it.videoId }
                songs.addAll(combined)

                if (songs.isNotEmpty()) {
                    // Merge-not-replace logic
                    val existingQP = repository.getCachedSongsRaw("Quick Picks")
                    val existingMap = existingQP.associateBy { it.videoId }.toMutableMap()

                    val newEntities = songs.map { song ->
                        com.example.data.local.HomeCachedSong(
                            section = "Quick Picks",
                            videoId = song.videoId,
                            title = song.title,
                            artist = song.artist,
                            thumbnailUrl = song.thumbnailUrl,
                            durationSeconds = song.durationSeconds,
                            cachedAt = now
                        )
                    }

                    for (entity in newEntities) {
                        existingMap[entity.videoId] = entity
                    }

                    // Sort by cachedAt DESC and take top 50
                    val mergedList = existingMap.values.sortedByDescending { it.cachedAt }.take(50)

                    // Write merged cache preserving custom cachedAt timestamps
                    repository.cacheHomeCachedSongEntities("Quick Picks", mergedList)
                    Log.d("MusicViewModel", "Quick Picks merged and cached. Total size: ${mergedList.size}")
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Failed to refresh personalized Quick Picks", e)
            }
        }
    }

    fun getRelatedSongsFlow(videoId: String): Flow<Resource<List<Song>>> = flow {
        emit(Resource.Loading)
        try {
            val result = extractorRepository.getRelatedSongs(videoId)
            emit(result)
        } catch (e: Exception) {
            emit(Resource.Error("Failed to fetch related songs", e))
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.IO)

    fun getSongsForSectionFlow(section: String, query: String): Flow<Resource<List<Song>>> = flow {
        emit(Resource.Loading)
        // 1. Check if we have cache first
        val cached = try {
            repository.getCachedSongsBySection(section).firstOrNull() ?: emptyList()
        } catch (e: Exception) {
            Log.e("MusicViewModel", "Error getting cached songs for $section", e)
            emptyList()
        }
        if (cached.isNotEmpty()) {
            emit(Resource.Success(cached))
        }

        // 2. Fetch fresh and update cache
        try {
            val result = extractorRepository.searchGenreSongs(section, query)
            if (result is Resource.Success) {
                if (result.data.isNotEmpty()) {
                    repository.cacheSongsForSection(section, result.data)
                    emit(Resource.Success(result.data))
                } else if (cached.isEmpty()) {
                    emit(Resource.Success(emptyList()))
                }
            } else if (result is Resource.Error) {
                if (cached.isNotEmpty()) {
                    Log.w("MusicViewModel", "Refresh failed for section $section, showing cached.")
                } else {
                    emit(Resource.Error(result.message, result.exception))
                }
            }
        } catch (e: Exception) {
            if (cached.isNotEmpty()) {
                Log.w("MusicViewModel", "Exception refreshing section $section: ${e.message}")
            } else {
                emit(Resource.Error(e.message ?: "Failed to search songs", e))
            }
        }
    }

    // Local Favorites
    fun toggleLocalFavorite(song: Song) {
        viewModelScope.launch {
            val isFav = repository.isLocalFavorite(song.videoId).firstOrNull() ?: false
            if (isFav) {
                repository.deleteLocalFavorite(song.videoId)
                try {
                    app.cloudBackupRepository.syncUnlikeSong(song.videoId)
                } catch (e: Exception) {
                    Log.e("MusicViewModel", "Unlike song sync error", e)
                }
            } else {
                repository.insertLocalFavorite(song)
                try {
                    app.cloudBackupRepository.syncLikeSong(song)
                } catch (e: Exception) {
                    Log.e("MusicViewModel", "Like song sync error", e)
                }
            }
        }
    }

    fun isLocalFavorite(videoId: String): Flow<Boolean> {
        return repository.isLocalFavorite(videoId)
    }

    fun downloadSong(song: Song, isPlaylistDownload: Boolean = false, playlistNameRef: String? = null) {
        viewModelScope.launch {
            Log.d("MusicViewModel", "Download triggered for songId: ${song.videoId}, title: '${song.title}'")
            val existing = repository.getDownloadedSong(song.videoId)
            if (existing?.status == "COMPLETED") {
                Log.d("MusicViewModel", "Song ${song.videoId} already completed download. Skipping request.")
                return@launch
            }
            if (existing?.status != "DOWNLOADING") {
                repository.insertDownloadedSong(
                    com.example.data.local.DownloadedSong(
                        songId = song.videoId,
                        title = song.title,
                        artist = song.artist,
                        localFilePath = "",
                        fileSizeBytes = 0L,
                        thumbnailUrl = song.thumbnailUrl,
                        durationSeconds = song.durationSeconds,
                        status = "DOWNLOADING",
                        progressPercent = 0,
                        isPlaylistDownload = isPlaylistDownload,
                        playlistNameRef = playlistNameRef
                    )
                )
            }
            val inputData = androidx.work.workDataOf(
                "videoId" to song.videoId,
                "title" to song.title,
                "artist" to song.artist,
                "thumbnailUrl" to song.thumbnailUrl,
                "durationSeconds" to song.durationSeconds,
                "isPlaylistDownload" to isPlaylistDownload,
                "playlistNameRef" to playlistNameRef
            )
            val constraints = androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build()
            val downloadRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.service.DownloadWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .build()
            androidx.work.WorkManager.getInstance(app).enqueueUniqueWork(
                "download_${song.videoId}",
                androidx.work.ExistingWorkPolicy.KEEP,
                downloadRequest
            )
        }
    }

    fun removeDownload(songId: String) {
        viewModelScope.launch {
            val download = repository.getDownloadedSong(songId)
            if (download != null) {
                if (download.localFilePath.isNotBlank()) {
                    val file = java.io.File(download.localFilePath)
                    if (file.exists()) {
                        file.delete()
                    }
                }
                repository.deleteDownloadedSong(songId)
            }
            androidx.work.WorkManager.getInstance(app).cancelUniqueWork("download_$songId")
        }
    }

    fun loadMoreQuickPicks() {
        Log.d("MusicViewModel", "loadMoreQuickPicks() called. Current list size: ${_quickPicksList.value.size}")
        if (_isLoadingMoreQuickPicks.value) {
            Log.d("MusicViewModel", "loadMoreQuickPicks() skipped because isLoadingMoreQuickPicks is already true")
            return
        }
        viewModelScope.launch {
            _isLoadingMoreQuickPicks.value = true
            try {
                val recentList = repository.recentlyPlayed.first()
                val topArtists = recentList.mapNotNull { it.channelName }
                    .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                    .distinct()

                val allArtists = if (topArtists.isNotEmpty()) {
                    topArtists + popularArtists
                } else {
                    popularArtists.shuffled()
                }

                val index = quickPicksOffset
                if (index < allArtists.size) {
                    val artistsForThisPage = allArtists.subList(index, minOf(index + 2, allArtists.size))
                    val newSongs = mutableListOf<Song>()
                    Log.d("MusicViewModel", "loadMoreQuickPicks: fetching songs for artists: $artistsForThisPage")
                    
                    coroutineScope {
                        val deferred = artistsForThisPage.map { artist ->
                            async {
                                try {
                                    val result = extractorRepository.searchSongs("$artist songs", filterIndividual = true)
                                    val songs = if (result is Resource.Success) result.data else emptyList()
                                    if (songs.size < 3) {
                                        val fallbackResult = extractorRepository.searchSongs("$artist song", filterIndividual = true)
                                        if (fallbackResult is Resource.Success) songs + fallbackResult.data else songs
                                    } else {
                                        songs
                                    }
                                } catch (e: Exception) {
                                    emptyList()
                                }
                            }
                        }
                        deferred.forEach { newSongs.addAll(it.await()) }
                    }

                    if (newSongs.isNotEmpty()) {
                        val currentList = _quickPicksList.value
                        val updatedList = (currentList + newSongs).distinctBy { it.videoId }
                        _quickPicksList.value = updatedList
                        quickPicksOffset += artistsForThisPage.size
                        Log.d("MusicViewModel", "loadMoreQuickPicks success. Added ${newSongs.size} songs. New total unique songs: ${updatedList.size}")
                    } else {
                        quickPicksOffset += artistsForThisPage.size
                        Log.d("MusicViewModel", "loadMoreQuickPicks fetched empty list of songs for $artistsForThisPage")
                    }
                } else {
                    Log.d("MusicViewModel", "loadMoreQuickPicks: Offset $index is greater than or equal to allArtists size ${allArtists.size}")
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Error loading more quick picks", e)
            } finally {
                _isLoadingMoreQuickPicks.value = false
            }
        }
    }

    fun loadMoreTrendingSongs() {
        Log.d("MusicViewModel", "loadMoreTrendingSongs() called. Current list size: ${_trendingSongsForYou.value.size}")
        if (_isLoadingMoreTrending.value) {
            Log.d("MusicViewModel", "loadMoreTrendingSongs() skipped because isLoadingMoreTrending is already true")
            return
        }
        viewModelScope.launch {
            _isLoadingMoreTrending.value = true
            try {
                val recentList = repository.recentlyPlayed.first()
                val topArtists = recentList.mapNotNull { it.channelName }
                    .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                    .distinct()

                val allArtists = if (topArtists.isNotEmpty()) {
                    topArtists + popularArtists
                } else {
                    popularArtists.shuffled()
                }

                val index = trendingOffset
                if (index < allArtists.size) {
                    val artistsForThisPage = allArtists.subList(index, minOf(index + 2, allArtists.size))
                    val newSongs = mutableListOf<Song>()
                    Log.d("MusicViewModel", "loadMoreTrendingSongs: fetching songs for artists: $artistsForThisPage")

                    coroutineScope {
                        val deferred = artistsForThisPage.map { artist ->
                            async {
                                try {
                                    val result = extractorRepository.searchSongs("$artist songs", filterIndividual = true)
                                    val songs = if (result is Resource.Success) result.data else emptyList()
                                    if (songs.size < 3) {
                                        val fallbackResult = extractorRepository.searchSongs("$artist song", filterIndividual = true)
                                        if (fallbackResult is Resource.Success) songs + fallbackResult.data else songs
                                    } else {
                                        songs
                                    }
                                } catch (e: Exception) {
                                    emptyList()
                                }
                            }
                        }
                        deferred.forEach { newSongs.addAll(it.await()) }
                    }

                    if (newSongs.isNotEmpty()) {
                        val currentList = _trendingSongsForYou.value
                        val updatedList = (currentList + newSongs).distinctBy { it.videoId }
                        _trendingSongsForYou.value = updatedList
                        trendingOffset += artistsForThisPage.size
                        Log.d("MusicViewModel", "loadMoreTrendingSongs success. Added ${newSongs.size} songs. New total unique songs: ${updatedList.size}")
                    } else {
                        trendingOffset += artistsForThisPage.size
                        Log.d("MusicViewModel", "loadMoreTrendingSongs fetched empty list of songs for $artistsForThisPage")
                    }
                } else {
                    Log.d("MusicViewModel", "loadMoreTrendingSongs: Offset $index is greater than or equal to allArtists size ${allArtists.size}")
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Error loading more trending songs", e)
            } finally {
                _isLoadingMoreTrending.value = false
            }
        }
    }

    // Cloud Sync & Backup States and Methods
    val isRestoring: StateFlow<Boolean> = app.cloudBackupRepository.isRestoring
    val isSyncing: StateFlow<Boolean> = app.cloudBackupRepository.isSyncing
    val lastSyncTime: StateFlow<Long?> = app.cloudBackupRepository.lastSyncTime

    fun forceBackupNow(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        app.cloudBackupRepository.forceBackupNow(onComplete)
    }

    fun restoreFromCloud(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        app.cloudBackupRepository.restoreFromCloud(onComplete = onComplete)
    }
}
