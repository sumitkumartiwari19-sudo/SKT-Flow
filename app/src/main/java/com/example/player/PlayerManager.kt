package com.example.player

import android.content.Context
import android.os.PowerManager
import android.net.wifi.WifiManager
import android.net.ConnectivityManager
import android.net.NetworkRequest
import android.net.NetworkCapabilities
import android.net.Network
import android.net.Uri
import android.content.Intent
import android.app.PendingIntent
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.session.MediaSession
import android.util.Log
import com.example.MainActivity
import com.example.service.StreamingMusicService
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.DefaultLoadControl
import com.example.data.model.Song
import com.example.data.local.PreferencesManager
import com.example.data.remote.NewPipeExtractorRepository
import com.example.data.remote.Resource
import com.example.data.remote.StreamData
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlaybackProgress(
    val currentPosition: Long = 0L,
    val duration: Long = 0L
)

data class PlayerState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleMode: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val queue: List<Song> = emptyList(),
    val currentSongIndex: Int = -1,
    val isLoadingStream: Boolean = false,
    val errorMessage: String? = null,
    val currentStreamUrl: String? = null,
    val debugErrorBannerVisible: Boolean = false,
    val debugErrorCode: String? = null,
    val debugElapsedRunningTimeSec: Long = 0L,
    val debugAutoRetryActive: Boolean = false,
    val audioCodec: String? = null,
    val audioBitrateKbps: Int? = null,
    val audioSampleRateHz: Int? = null
)

@OptIn(UnstableApi::class)
class PlayerManager private constructor(private val context: Context) {

    private val mainScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val defaultScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val extractorRepository = NewPipeExtractorRepository.getInstance()
    private val preferencesManager = PreferencesManager(context)

    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _playbackProgress = MutableStateFlow(PlaybackProgress())
    val playbackProgress: StateFlow<PlaybackProgress> = _playbackProgress.asStateFlow()

    init {
        registerNetworkCallback()
        observeSettings()
    }

    private fun observeSettings() {
        // Observe persistent shuffle state
        mainScope.launch {
            preferencesManager.getPreference(PreferencesManager.PERSISTENT_SHUFFLE_KEY, false).collect { persistentShuffle ->
                if (persistentShuffle) {
                    player.shuffleModeEnabled = true
                    _playerState.update { it.copy(shuffleMode = true) }
                }
            }
        }

        // Observe skip silence preference
        mainScope.launch {
            preferencesManager.getPreference(PreferencesManager.SKIP_SILENCE_KEY, false).collect { skipSilence ->
                player.skipSilenceEnabled = skipSilence
            }
        }
    }

    private var bufferingTimeoutJob: Job? = null
    private var extractionJob: Job? = null
    private var positionTrackerJob: Job? = null

    // Background keep-awake locks
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    private fun acquireLocks() {
        try {
            if (wakeLock == null) {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SktFlow:MusicPlaybackWakeLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(30 * 60 * 1000L /* 30 mins max timeout to prevent battery drain if leaked */)
                Log.d("PlayerManager", "WakeLock acquired")
            }
        } catch (e: Exception) {
            Log.e("PlayerManager", "Failed to acquire WakeLock", e)
        }

        try {
            if (wifiLock == null) {
                val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
                wifiLock = wifiManager.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "SktFlow:MusicPlaybackWifiLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
                Log.d("PlayerManager", "WifiLock acquired")
            }
        } catch (e: Exception) {
            Log.e("PlayerManager", "Failed to acquire WifiLock", e)
        }
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
                Log.d("PlayerManager", "WakeLock released")
            }
        } catch (e: Exception) {
            Log.e("PlayerManager", "Failed to release WakeLock", e)
        }
        try {
            if (wifiLock?.isHeld == true) {
                wifiLock?.release()
                Log.d("PlayerManager", "WifiLock released")
            }
        } catch (e: Exception) {
            Log.e("PlayerManager", "Failed to release WifiLock", e)
        }
    }

    private fun registerNetworkCallback() {
        try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val networkRequest = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(networkRequest, object : ConnectivityManager.NetworkCallback() {
                private var wasDisconnected = false

                override fun onAvailable(network: Network) {
                    super.onAvailable(network)
                    Log.d("PlayerManager", "Network connection available/restored.")
                    if (wasDisconnected) {
                        wasDisconnected = false
                        // Handle reconnection/recovery
                        mainScope.launch {
                            val state = _playerState.value
                            val current = state.currentSong
                            if (current != null && (state.playbackState == Player.STATE_IDLE || player.playerError != null || state.errorMessage != null)) {
                                Log.d("PlayerManager", "Network restored! Automatically retrying stream play for ${current.title}...")
                                playSong(current, state.queue)
                            }
                        }
                    }
                }

                override fun onLost(network: Network) {
                    super.onLost(network)
                    Log.w("PlayerManager", "Network connection lost.")
                    wasDisconnected = true
                    _playerState.update {
                        it.copy(errorMessage = "Network lost. Waiting for connection...")
                    }
                }
            })
        } catch (e: Exception) {
            Log.e("PlayerManager", "Failed to register network callback", e)
        }
    }

    // Playback error recovery tracking
    private var playbackErrorRetryCount = 0
    private val maxPlaybackErrorRetries = 3

    // Debug playback tracking
    private var streamPlayStartWallTimeMs: Long = 0L
    private var lastValidPosition: Long = 0L
    private var bufferingStartWallTimeMs: Long = 0L
    private var isUserSeeking = false

    // Pre-fetching and autoplay logic
    private var prefetchJob: Job? = null
    private var lastPrefetchedSongId: String? = null
    private var anticipatedNextSongId: String? = null

    private fun handlePlaybackStateForTimeout(state: Int) {
        bufferingTimeoutJob?.cancel()
        if (state == Player.STATE_BUFFERING) {
            bufferingTimeoutJob = mainScope.launch {
                delay(20000) // 20 seconds timeout to be safe on slower networks
                if (player.playbackState == Player.STATE_BUFFERING) {
                    Log.e("PlayerManager", "Buffering timeout reached! Stopping player.")
                    player.stop()
                    _playerState.update {
                        it.copy(
                            playbackState = Player.STATE_IDLE,
                            isLoadingStream = false,
                            errorMessage = "Stream failed to buffer. Please try again."
                        )
                    }
                }
            }
        }
    }

    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36")
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15000)
        .setReadTimeoutMs(15000)

    private val upstreamDataSourceFactory = androidx.media3.datasource.DefaultDataSource.Factory(context, httpDataSourceFactory)

    private val cacheDataSourceFactory = CacheDataSource.Factory()
        .setCache(getMediaCache(context))
        .setUpstreamDataSourceFactory(upstreamDataSourceFactory)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    private val mediaSourceFactory = DefaultMediaSourceFactory(context)
        .setDataSourceFactory(cacheDataSourceFactory)

    // Custom LoadControl to optimize buffering on mobile networks
    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            30_000, // minBufferMs: minimum of 30s buffer
            60_000, // maxBufferMs: maximum of 60s buffer
            2_500,  // bufferForPlaybackMs: 2.5s needed to start
            5_000   // bufferForPlaybackAfterRebufferMs: 5s needed to resume after rebuffer
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(mediaSourceFactory)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build().apply {
        addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playerState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    acquireLocks()
                    startPositionTracker()
                } else {
                    releaseLocks()
                    stopPositionTracker()
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                val stateString = when (state) {
                    Player.STATE_IDLE -> "IDLE"
                    Player.STATE_BUFFERING -> "BUFFERING"
                    Player.STATE_READY -> "READY"
                    Player.STATE_ENDED -> "ENDED"
                    else -> "UNKNOWN"
                }
                Log.d("PlayerManager", "onPlaybackStateChanged: $stateString, isPlaying=${player.isPlaying}")

                val format = player.audioFormat
                val mime = format?.sampleMimeType?.removePrefix("audio/")?.uppercase() ?: "AAC"
                val bitrateKbps = if (format != null && format.bitrate > 0) format.bitrate / 1000 else 256
                val sampleRateHz = if (format != null && format.sampleRate > 0) format.sampleRate else 44100

                _playerState.update {
                    it.copy(
                        playbackState = state,
                        duration = duration.coerceAtLeast(0L),
                        audioCodec = mime,
                        audioBitrateKbps = bitrateKbps,
                        audioSampleRateHz = sampleRateHz
                    )
                }

                handlePlaybackStateForTimeout(state)

                if (state == Player.STATE_ENDED) {
                    Log.d("AutoPlay", "Playback state is STATE_ENDED. Checking for next song...")
                    handlePlaybackEnded()
                }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _playerState.update { it.copy(repeatMode = repeatMode) }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _playerState.update { it.copy(shuffleMode = shuffleModeEnabled) }
            }

            @OptIn(UnstableApi::class)
            override fun onPlayerError(error: PlaybackException) {
                val exoException = error as? ExoPlaybackException
                val errorType = if (exoException != null) {
                    when (exoException.type) {
                        ExoPlaybackException.TYPE_SOURCE -> "SOURCE_ERROR"
                        ExoPlaybackException.TYPE_RENDERER -> "DECODING_RENDERER_ERROR"
                        ExoPlaybackException.TYPE_UNEXPECTED -> "UNEXPECTED_RUNTIME_ERROR"
                        else -> "UNKNOWN_EXO_ERROR_${exoException.type}"
                    }
                } else {
                    "NON_EXOPLAYER_ERROR"
                }

                val currentSong = _playerState.value.currentSong
                val currentStreamUrl = _playerState.value.currentStreamUrl
                val isLocalFileError = currentStreamUrl?.startsWith("file://") == true
                if (isLocalFileError && currentSong != null) {
                    Log.w("PlayerManager", "Local downloaded file error detected for ${currentSong.title}. Deleting local reference.")
                    mainScope.launch(Dispatchers.IO) {
                        try {
                            val db = com.example.data.local.MusicDatabase.getDatabase(context)
                            val activeUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: com.example.data.local.GUEST_USER_ID
                            val downloaded = db.musicDao().getDownloadedSong(activeUserId, currentSong.videoId)
                            if (downloaded != null) {
                                val localFile = java.io.File(downloaded.localFilePath)
                                if (localFile.exists()) {
                                    localFile.delete()
                                }
                                db.musicDao().deleteDownloadedSong(activeUserId, currentSong.videoId)
                            }
                        } catch (e: Exception) {
                            Log.e("PlayerManager", "Failed to clean up corrupt local file", e)
                        }
                    }
                }

                val fullErrorCode = "$errorType (${error.errorCodeName}: ${error.message ?: "No error details"})"
                val elapsedSec = if (streamPlayStartWallTimeMs > 0L) {
                    (System.currentTimeMillis() - streamPlayStartWallTimeMs) / 1000
                } else {
                    0L
                }

                Log.e("PlayerManager", "onPlayerError caught! Type: $errorType, ErrorCode: ${error.errorCodeName} (${error.errorCode})", error)
                Log.e("PlayerManager", "Stack trace:", error)
                
                bufferingTimeoutJob?.cancel()

                val currentPos = player.currentPosition

                // Check if this is a transient source/network/timeout error
                val isSourceError = (exoException != null && exoException.type == ExoPlaybackException.TYPE_SOURCE) ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS

                _playerState.update {
                    it.copy(
                        debugErrorBannerVisible = false,
                        debugErrorCode = fullErrorCode,
                        debugElapsedRunningTimeSec = elapsedSec,
                        debugAutoRetryActive = currentSong != null && isSourceError && playbackErrorRetryCount < maxPlaybackErrorRetries
                    )
                }

                if (currentSong != null && isSourceError && playbackErrorRetryCount < maxPlaybackErrorRetries) {
                    playbackErrorRetryCount++
                    Log.w("PlayerManager", "Attempting automatic recovery (attempt $playbackErrorRetryCount of $maxPlaybackErrorRetries) for ${currentSong.title} at position $currentPos ms...")
                    
                    // Remove current stream from cache to force fresh extraction
                    streamUrlCache.remove(currentSong.videoId)
                    
                    extractionJob?.cancel()
                    extractionJob = mainScope.launch {
                        _playerState.update { 
                            it.copy(
                                isLoadingStream = true, 
                                errorMessage = "Reconnecting..." 
                            ) 
                        }
                        
                        // Wait a brief moment before retrying
                        delay(2000)
                        
                        _playerState.update { 
                            it.copy(
                                errorMessage = "Refreshing audio stream..." 
                            ) 
                        }
                        
                        Log.d("PlayerManager", "Re-extracting stream URL for recovery...")
                        when (val res = extractorRepository.extractStreamUrl(currentSong.videoId)) {
                            is Resource.Success -> {
                                Log.d("PlayerManager", "Stream URL successfully re-fetched. Restoring playback at $currentPos ms...")
                                _playerState.update { 
                                    it.copy(
                                        isLoadingStream = false, 
                                        errorMessage = "Playback restored" 
                                    ) 
                                }
                                
                                playSongWithStreamUrl(currentSong, res.data.url, res.data.mimeType, currentPos)
                                
                                // Clear success message after 2 seconds
                                delay(2000)
                                if (_playerState.value.errorMessage == "Playback restored") {
                                    _playerState.update { it.copy(errorMessage = null) }
                                }
                            }
                            is Resource.Error -> {
                                Log.e("PlayerManager", "Recovery extraction failed on attempt $playbackErrorRetryCount: ${res.message}")
                                handleFinalPlaybackFailure(res.message ?: "Unable to play this song. Please try again.")
                            }
                            else -> {}
                        }
                    }
                } else {
                    Log.e("PlayerManager", "Max playback recovery retries reached or non-source error. Failing permanently.")
                    handleFinalPlaybackFailure("Unable to play this song. Please try again.")
                }
            }
        })
    }

    private var mediaSession: MediaSession? = null

    // Cache of extracted stream URLs and timestamp to handle expired URLs
    private val streamUrlCache = mutableMapOf<String, CachedUrl>()

    private data class CachedUrl(val url: String, val mimeType: String?, val timestamp: Long) {
        fun isExpired(): Boolean {
            // Stream URLs from YouTube usually expire in 6 hours. Let's make it 3 hours to be safe.
            return System.currentTimeMillis() - timestamp > 3 * 60 * 60 * 1000
        }
    }

    private fun isUrlExpired(url: String): Boolean {
        try {
            val uri = Uri.parse(url)
            val expireStr = uri.getQueryParameter("expire")
            if (!expireStr.isNullOrEmpty()) {
                val expireTimeSec = expireStr.toLongOrNull()
                if (expireTimeSec != null) {
                    val expireTimeMs = expireTimeSec * 1000
                    // Consider expired if it expires in less than 10 minutes (600,000 ms)
                    val expired = System.currentTimeMillis() >= (expireTimeMs - 10 * 60 * 1000)
                    if (expired) {
                        Log.d("PlayerManager", "URL expire param says it has expired or is close to expiring.")
                    }
                    return expired
                }
            }
        } catch (e: Exception) {
            Log.e("PlayerManager", "Error parsing expire param from URL", e)
        }
        return false
    }

    private fun handleFinalPlaybackFailure(message: String) {
        val isTechnicalOrUnfriendly = message.contains("Exception", ignoreCase = true) ||
                message.contains("ERROR", ignoreCase = true) ||
                message.contains("reloaded", ignoreCase = true) ||
                message.contains("reload", ignoreCase = true) ||
                message.contains("HTTP", ignoreCase = true) ||
                message.contains("403") ||
                message.contains("404") ||
                message.contains("500") ||
                message.isBlank()

        val userFriendly = if (isTechnicalOrUnfriendly) {
            "Unable to play this song. Please try again."
        } else {
            message
        }
        
        _playerState.update {
            it.copy(
                isLoadingStream = false,
                errorMessage = userFriendly
            )
        }
        
        try {
            android.widget.Toast.makeText(
                context,
                userFriendly,
                android.widget.Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            Log.e("PlayerManager", "Failed to show final playback failure toast", e)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: PlayerManager? = null

        @Volatile
        private var mediaCache: SimpleCache? = null

        fun getMediaCache(context: Context): SimpleCache {
            return mediaCache ?: synchronized(this) {
                mediaCache ?: run {
                    val cacheDir = java.io.File(context.cacheDir, "media_stream_cache")
                    val evictor = LeastRecentlyUsedCacheEvictor(150L * 1024 * 1024) // 150MB media stream cache
                    val databaseProvider = StandaloneDatabaseProvider(context.applicationContext)
                    SimpleCache(cacheDir, evictor, databaseProvider).also {
                        mediaCache = it
                    }
                }
            }
        }

        fun getInstance(context: Context): PlayerManager {
            return INSTANCE ?: synchronized(this) {
                val instance = PlayerManager(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    fun getMediaSession(serviceContext: Context): MediaSession {
        return mediaSession ?: synchronized(this) {
            val intent = Intent(serviceContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                serviceContext,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val session = MediaSession.Builder(serviceContext, player)
                .setSessionActivity(pendingIntent)
                .build()
            mediaSession = session
            session
        }
    }

    fun playSong(song: Song, playlist: List<Song> = listOf(song)) {
        try {
            val serviceIntent = Intent(context, StreamingMusicService::class.java)
            context.startService(serviceIntent)
        } catch (e: Exception) {
            Log.e("PlayerManager", "Failed to start StreamingMusicService", e)
        }

        val index = playlist.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
        
        // Reset playback error retry count for new song
        playbackErrorRetryCount = 0

        // Reset debug tracking variables
        streamPlayStartWallTimeMs = 0L
        bufferingStartWallTimeMs = 0L
        lastValidPosition = 0L
        isUserSeeking = false
        startPositionTracker()
        
        _playerState.update {
            it.copy(
                queue = playlist,
                currentSongIndex = index,
                currentSong = song,
                isLoadingStream = true,
                errorMessage = null,
                currentStreamUrl = null,
                debugErrorBannerVisible = false,
                debugErrorCode = null,
                debugElapsedRunningTimeSec = 0L,
                debugAutoRetryActive = false
            )
        }

        bufferingTimeoutJob?.cancel()
        bufferingTimeoutJob = mainScope.launch {
            delay(20000) // 20 seconds total timeout for extraction + initial loading
            val state = _playerState.value
            if (state.isLoadingStream || player.playbackState == Player.STATE_BUFFERING) {
                Log.e("PlayerManager", "Extraction/Initial buffering timeout! Stopping player.")
                player.stop()
                _playerState.update {
                    it.copy(
                        isLoadingStream = false,
                        playbackState = Player.STATE_IDLE,
                        errorMessage = "Stream failed to load"
                    )
                }
            }
        }

        extractionJob?.cancel()
        extractionJob = mainScope.launch {
            // Check if song has been downloaded locally
            try {
                val db = com.example.data.local.MusicDatabase.getDatabase(context)
                val activeUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: com.example.data.local.GUEST_USER_ID
                val downloaded = withContext(Dispatchers.IO) {
                    db.musicDao().getDownloadedSong(activeUserId, song.videoId)
                }
                if (downloaded != null) {
                    val localFile = java.io.File(downloaded.localFilePath)
                    if (localFile.exists()) {
                        Log.d("PlayerManager", "Playing local downloaded file for ${song.title}: ${localFile.absolutePath}")
                        _playerState.update { it.copy(isLoadingStream = false, errorMessage = null) }
                        playSongWithStreamUrl(song, android.net.Uri.fromFile(localFile).toString(), "audio/x-m4a")
                        return@launch
                    } else {
                        Log.w("PlayerManager", "Local file not found on disk for ${song.title}, falling back to online stream.")
                        withContext(Dispatchers.IO) {
                            db.musicDao().deleteDownloadedSong(activeUserId, song.videoId)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("PlayerManager", "Failed to check local download", e)
            }

            // Cache and expiration checking
            val cached = streamUrlCache[song.videoId]
            if (cached != null && !cached.isExpired() && !isUrlExpired(cached.url)) {
                Log.d("PlayerManager", "Using cached valid URL for ${song.title}")
                _playerState.update { it.copy(isLoadingStream = false) }
                playSongWithStreamUrl(song, cached.url, cached.mimeType)
                return@launch
            }

            Log.d("PlayerManager", "Starting fresh extraction job for ${song.title} (${song.videoId})")
            _playerState.update { it.copy(errorMessage = "Refreshing audio stream...") }
            when (val res = extractorRepository.extractStreamUrl(song.videoId)) {
                is Resource.Success -> {
                    if (_playerState.value.currentSong?.videoId == song.videoId) {
                        Log.d("PlayerManager", "Successfully extracted URL. Playing...")
                        _playerState.update { it.copy(isLoadingStream = false, errorMessage = null) }
                        streamUrlCache[song.videoId] = CachedUrl(res.data.url, res.data.mimeType, System.currentTimeMillis())
                        playSongWithStreamUrl(song, res.data.url, res.data.mimeType)
                    }
                }
                is Resource.Error -> {
                    if (_playerState.value.currentSong?.videoId == song.videoId) {
                        bufferingTimeoutJob?.cancel()
                        Log.e("PlayerManager", "Extraction failed in playSong for ${song.title}: ${res.message}")
                        handleFinalPlaybackFailure(res.message ?: "Failed to load song")
                    }
                }
                else -> {}
            }
        }
    }

    private fun playSongWithStreamUrl(song: Song, streamUrl: String, mimeType: String? = null, startPositionMs: Long = 0L) {
        Log.d("PlayerManager", "playSongWithStreamUrl: title=${song.title}, videoId=${song.videoId}, mimeType=$mimeType, startPositionMs=$startPositionMs")
        Log.d("PlayerManager", "playSongWithStreamUrl: Extracted URL is: $streamUrl")

        _playerState.update {
            it.copy(currentStreamUrl = streamUrl)
        }

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(streamUrl))
            .setMediaId(song.videoId)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setArtworkUri(Uri.parse(song.thumbnailUrl))
                    .build()
            )
        
        if (!mimeType.isNullOrEmpty()) {
            mediaItemBuilder.setMimeType(mimeType)
        }
        
        val mediaItem = mediaItemBuilder.build()

        player.setMediaItem(mediaItem)
        player.prepare()
        if (startPositionMs > 0) {
            player.seekTo(startPositionMs)
        }
        try {
            val serviceIntent = Intent(context, StreamingMusicService::class.java)
            context.startService(serviceIntent)
        } catch (e: Exception) {
            Log.e("PlayerManager", "Failed to start StreamingMusicService in playSongWithStreamUrl", e)
        }
        player.play()
    }

    fun playPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                val current = _playerState.value.currentSong
                if (current != null) {
                    playSong(current, _playerState.value.queue)
                }
            } else {
                try {
                    val serviceIntent = Intent(context, StreamingMusicService::class.java)
                    context.startService(serviceIntent)
                } catch (e: Exception) {
                    Log.e("PlayerManager", "Failed to start StreamingMusicService in playPause", e)
                }
                player.play()
            }
        }
    }

    fun next() {
        val state = _playerState.value
        if (state.queue.isEmpty()) return

        var nextIndex = -1
        
        // If we have an anticipated next song that is still in the queue, use it!
        val anticipatedId = anticipatedNextSongId
        if (anticipatedId != null) {
            val idx = state.queue.indexOfFirst { it.videoId == anticipatedId }
            if (idx != -1) {
                nextIndex = idx
                Log.d("AutoPlay", "Using pre-fetched/anticipated next song: ${state.queue[idx].title}")
            }
        }
        
        if (nextIndex == -1) {
            nextIndex = state.currentSongIndex + 1
            if (state.shuffleMode) {
                nextIndex = (0 until state.queue.size).random()
            } else if (nextIndex >= state.queue.size) {
                nextIndex = if (state.repeatMode == Player.REPEAT_MODE_ALL) 0 else return
            }
        }

        // Reset anticipated next song after consuming it
        anticipatedNextSongId = null

        val nextSong = state.queue[nextIndex]
        Log.d("AutoPlay", "Transitioning to next: ${nextSong.title} (ID: ${nextSong.videoId})")
        playSong(nextSong, state.queue)
    }

    fun previous() {
        val state = _playerState.value
        if (state.queue.isEmpty()) return

        var prevIndex = state.currentSongIndex - 1
        if (prevIndex < 0) {
            prevIndex = if (state.repeatMode == Player.REPEAT_MODE_ALL) state.queue.size - 1 else 0
        }

        val prevSong = state.queue[prevIndex]
        playSong(prevSong, state.queue)
    }

    fun seekTo(positionMs: Long) {
        isUserSeeking = true
        player.seekTo(positionMs)
        lastValidPosition = positionMs
        _playbackProgress.value = PlaybackProgress(positionMs, _playerState.value.duration)
        _playerState.update { it.copy(currentPosition = positionMs) }
        mainScope.launch {
            delay(1500)
            isUserSeeking = false
        }
    }

    fun setShuffleMode(enabled: Boolean) {
        player.shuffleModeEnabled = enabled
    }

    fun setRepeatMode(mode: Int) {
        player.repeatMode = mode
    }

    fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
        _playerState.update { it.copy(playbackSpeed = speed) }
    }

    fun dismissDebugErrorBanner() {
        _playerState.update {
            it.copy(debugErrorBannerVisible = false)
        }
    }

    fun addSongToQueue(song: Song) {
        val state = _playerState.value
        if (state.queue.isEmpty()) {
            playSong(song, listOf(song))
        } else {
            val newQueue = state.queue.toMutableList()
            newQueue.add(song)
            _playerState.update {
                it.copy(queue = newQueue)
            }
        }
    }

    private fun startPositionTracker() {
        positionTrackerJob?.cancel()
        positionTrackerJob = defaultScope.launch {
            while (isActive) {
                var isPlaying = false
                var pbState = Player.STATE_IDLE
                var currentPos = 0L
                var currentDur = 0L
                
                withContext(Dispatchers.Main) {
                    isPlaying = player.isPlaying
                    pbState = player.playbackState
                    currentPos = player.currentPosition
                    currentDur = player.duration.coerceAtLeast(0L)
                }

                val now = System.currentTimeMillis()

                // Track wall time of active stream playing
                if (isPlaying && pbState == Player.STATE_READY) {
                    if (streamPlayStartWallTimeMs == 0L) {
                        streamPlayStartWallTimeMs = now
                    }
                }

                // 1. Buffering stall check (> 10s buffering)
                if (pbState == Player.STATE_BUFFERING) {
                    if (bufferingStartWallTimeMs == 0L) {
                        bufferingStartWallTimeMs = now
                    } else if (now - bufferingStartWallTimeMs > 10000) {
                        val elapsedSec = if (streamPlayStartWallTimeMs > 0L) {
                            (now - streamPlayStartWallTimeMs) / 1000
                        } else {
                            0L
                        }
                        Log.w("PlayerManager", "Buffering stall detected (>10s limit) at elapsed ${elapsedSec}s")
                    }
                } else {
                    bufferingStartWallTimeMs = 0L
                }

                // 2. Position tracking - silent tolerance for minor fluctuations/chunk sync
                if (isPlaying && !isUserSeeking && lastValidPosition > 5000 && currentPos < lastValidPosition - 5000) {
                    val elapsedSec = if (streamPlayStartWallTimeMs > 0L) {
                        (now - streamPlayStartWallTimeMs) / 1000
                    } else {
                        0L
                    }
                    Log.w("PlayerManager", "Playback position stepped backward from ${lastValidPosition}ms to ${currentPos}ms (elapsed ${elapsedSec}s). Handled silently.")
                }

                if (isPlaying) {
                    lastValidPosition = currentPos
                }

                // Pre-fetch logic: last 15 seconds of the song and duration > 15 seconds
                if (isPlaying && pbState == Player.STATE_READY && currentDur > 15000 && (currentDur - currentPos) <= 15000) {
                    val currentSongId = _playerState.value.currentSong?.videoId
                    if (currentSongId != null && lastPrefetchedSongId != currentSongId) {
                        lastPrefetchedSongId = currentSongId
                        triggerPreFetch()
                    }
                }

                _playbackProgress.value = PlaybackProgress(currentPos, currentDur)
                if (_playerState.value.duration != currentDur) {
                    _playerState.update {
                        it.copy(
                            currentPosition = currentPos,
                            duration = currentDur
                        )
                    }
                }
                delay(500)
            }
        }
    }

    private fun triggerPreFetch() {
        val state = _playerState.value
        if (state.queue.isEmpty()) return

        // 1. Determine next song index
        var nextIndex = state.currentSongIndex + 1
        if (state.shuffleMode) {
            nextIndex = if (state.queue.size > 1) {
                var randomIdx = (0 until state.queue.size).random()
                while (randomIdx == state.currentSongIndex) {
                    randomIdx = (0 until state.queue.size).random()
                }
                randomIdx
            } else {
                0
            }
        } else if (nextIndex >= state.queue.size) {
            nextIndex = if (state.repeatMode == Player.REPEAT_MODE_ALL) 0 else -1
        }

        if (nextIndex == -1) {
            Log.d("AutoPlay", "No next song to pre-fetch (end of queue and Repeat Off).")
            return
        }

        val nextSong = state.queue[nextIndex]
        anticipatedNextSongId = nextSong.videoId
        
        Log.d("AutoPlay", "Triggering pre-fetch for next song: ${nextSong.title} (ID: ${nextSong.videoId})")

        // 2. Check cache
        val cached = streamUrlCache[nextSong.videoId]
        if (cached != null && !cached.isExpired() && !isUrlExpired(cached.url)) {
            Log.d("AutoPlay", "Next song ${nextSong.title} is already cached and valid.")
            return
        }

        // 3. Start pre-fetch job
        prefetchJob?.cancel()
        prefetchJob = mainScope.launch {
            Log.d("AutoPlay", "Starting background extraction for pre-fetch of ${nextSong.title}")
            try {
                when (val res = extractorRepository.extractStreamUrl(nextSong.videoId)) {
                    is Resource.Success -> {
                        Log.d("AutoPlay", "Pre-fetch successful for ${nextSong.title}. Caching URL...")
                        streamUrlCache[nextSong.videoId] = CachedUrl(
                            res.data.url, 
                            res.data.mimeType, 
                            System.currentTimeMillis()
                        )
                    }
                    is Resource.Error -> {
                        Log.e("AutoPlay", "Pre-fetch failed for ${nextSong.title}: ${res.message}")
                    }
                    else -> {}
                }
            } catch (e: Exception) {
                Log.e("AutoPlay", "Exception during pre-fetch of ${nextSong.title}", e)
            }
        }
    }

    private fun handlePlaybackEnded() {
        val state = _playerState.value
        Log.d("AutoPlay", "handlePlaybackEnded: repeatMode=${state.repeatMode}, shuffleMode=${state.shuffleMode}, queueSize=${state.queue.size}, currentSongIndex=${state.currentSongIndex}")
        if (state.queue.isEmpty()) return

        when (state.repeatMode) {
            Player.REPEAT_MODE_ONE -> {
                Log.d("AutoPlay", "Repeat mode is REPEAT_MODE_ONE. Looping current song.")
                val current = state.currentSong
                if (current != null) {
                    playSong(current, state.queue)
                }
            }
            Player.REPEAT_MODE_ALL -> {
                Log.d("AutoPlay", "Repeat mode is REPEAT_MODE_ALL. Transitioning to next song.")
                next()
            }
            Player.REPEAT_MODE_OFF -> {
                val anticipatedId = anticipatedNextSongId
                if (anticipatedId != null) {
                    Log.d("AutoPlay", "Repeat mode is REPEAT_MODE_OFF. Playing anticipated next song.")
                    next()
                } else {
                    val nextIndex = state.currentSongIndex + 1
                    if (nextIndex < state.queue.size) {
                        Log.d("AutoPlay", "Repeat mode is REPEAT_MODE_OFF. Playing next song in queue.")
                        next()
                    } else {
                        Log.d("AutoPlay", "Repeat mode is REPEAT_MODE_OFF and queue is finished. Stopping.")
                    }
                }
            }
        }
    }

    private fun stopPositionTracker() {
        positionTrackerJob?.cancel()
        positionTrackerJob = null
    }

    fun release() {
        releaseLocks()
        mainScope.cancel()
        defaultScope.cancel()
        player.release()
        mediaSession?.release()
    }
}
