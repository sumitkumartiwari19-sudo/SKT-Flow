package com.example.data.repository

import com.example.data.local.PreferencesManager
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val preferencesManager: PreferencesManager) {

    // Theme and Aesthetics
    val appTheme: Flow<String> = preferencesManager.getPreference(PreferencesManager.APP_THEME_KEY, "Follow System")
    val pureBlack: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.PURE_BLACK_KEY, false)
    val enableDynamicTheme: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.ENABLE_DYNAMIC_THEME_KEY, true)
    val highContrastMode: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.HIGH_CONTRAST_MODE_KEY, false)
    val useSmoothCorners: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.USE_SMOOTH_CORNERS_KEY, true)

    // Player Styling
    val playerTheme: Flow<String> = preferencesManager.getPreference(PreferencesManager.PLAYER_THEME_KEY, "Default")
    val showPlayerFileInfo: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.SHOW_PLAYER_FILE_INFO_KEY, false)
    val albumArtPaletteStyle: Flow<String> = preferencesManager.getPreference(PreferencesManager.ALBUM_ART_PALETTE_STYLE_KEY, "Vibrant")
    val carouselStyle: Flow<String> = preferencesManager.getPreference(PreferencesManager.CAROUSEL_STYLE_KEY, "No Peek")
    val homeCollagePattern: Flow<String> = preferencesManager.getPreference(PreferencesManager.HOME_COLLAGE_PATTERN_KEY, "Pattern A")
    val autoRotatePatterns: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.AUTO_ROTATE_PATTERNS_KEY, true)
    val navBarStyle: Flow<String> = preferencesManager.getPreference(PreferencesManager.NAVBAR_STYLE_KEY, "Pill")
    val navBarCornerRadius: Flow<Float> = preferencesManager.getPreference(PreferencesManager.NAVBAR_CORNER_RADIUS_KEY, 16f)
    val immersiveLyrics: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.IMMERSIVE_LYRICS_KEY, true)
    val lyricsAutoHideDelay: Flow<Int> = preferencesManager.getPreference(PreferencesManager.LYRICS_AUTO_HIDE_DELAY_KEY, 5)
    val defaultTab: Flow<String> = preferencesManager.getPreference(PreferencesManager.DEFAULT_TAB_KEY, "Home")
    val libraryNavStyle: Flow<String> = preferencesManager.getPreference(PreferencesManager.LIBRARY_NAV_STYLE_KEY, "Grid")
    val playerBackgroundStyle: Flow<String> = preferencesManager.getPreference(PreferencesManager.PLAYER_BACKGROUND_STYLE_KEY, "Blur")
    val slimNavbar: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.SLIM_NAVBAR_KEY, false)

    // Interface
    val defaultOpenTab: Flow<String> = preferencesManager.getPreference(PreferencesManager.DEFAULT_OPEN_TAB_KEY, "Home")
    val swipeToQueue: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.SWIPE_TO_QUEUE_KEY, true)
    val swipeChangeSong: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.SWIPE_CHANGE_SONG_KEY, true)

    // Player & Audio
    val autoLoadMore: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.AUTO_LOAD_MORE_KEY, true)
    val seekIncrement: Flow<Int> = preferencesManager.getPreference(PreferencesManager.SEEK_INCREMENT_KEY, 10)
    val audioQuality: Flow<String> = preferencesManager.getPreference(PreferencesManager.AUDIO_QUALITY_KEY, "High")
    val audioNormalization: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.AUDIO_NORMALIZATION_KEY, false)
    val skipSilence: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.SKIP_SILENCE_KEY, false)
    val minPlaybackDuration: Flow<Int> = preferencesManager.getPreference(PreferencesManager.MIN_PLAYBACK_DURATION_KEY, 5)
    val skipOnError: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.SKIP_ON_ERROR_KEY, true)
    val stopOnTaskClear: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.STOP_ON_TASK_CLEAR_KEY, false)
    val persistentQueue: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.PERSISTENT_QUEUE_KEY, false)
    val audioDecoder: Flow<String> = preferencesManager.getPreference(PreferencesManager.AUDIO_DECODER_KEY, "System Default")
    val preventSystemKilling: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.PREVENT_SYSTEM_KILLING_KEY, false)
    val keepPlayingClose: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.KEEP_PLAYING_CLOSE_KEY, false)
    val enableReplayGain: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.ENABLE_REPLAY_GAIN_KEY, false)
    val gainMode: Flow<String> = preferencesManager.getPreference(PreferencesManager.GAIN_MODE_KEY, "Track")
    val castAutoPlay: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.CAST_AUTO_PLAY_KEY, false)
    val resumeHeadphones: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.RESUME_HEADPHONES_KEY, true)
    val crossfade: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.CROSSFADE_KEY, false)
    val persistentShuffle: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.PERSISTENT_SHUFFLE_KEY, false)
    val showQueueHistory: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.SHOW_QUEUE_HISTORY_KEY, false)

    // Equalizer
    val eqPreset: Flow<String> = preferencesManager.getPreference(PreferencesManager.EQ_PRESET_KEY, "Flat")
    val eqBassBoost: Flow<Int> = preferencesManager.getPreference(PreferencesManager.EQ_BASS_BOOST_KEY, 50)
    val eqBassBoostEnabled: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.EQ_BASS_BOOST_ENABLED_KEY, false)
    val eqVirtualizer: Flow<Int> = preferencesManager.getPreference(PreferencesManager.EQ_VIRTUALIZER_KEY, 30)
    val eqVirtualizerEnabled: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.EQ_VIRTUALIZER_ENABLED_KEY, false)
    val eqVolume: Flow<Int> = preferencesManager.getPreference(PreferencesManager.EQ_VOLUME_KEY, 80)
    val eqBand31: Flow<Int> = preferencesManager.getPreference(PreferencesManager.EQ_BAND_31_KEY, 0)
    val eqBand62: Flow<Int> = preferencesManager.getPreference(PreferencesManager.EQ_BAND_62_KEY, 0)
    val eqBand125: Flow<Int> = preferencesManager.getPreference(PreferencesManager.EQ_BAND_125_KEY, 0)
    val eqBand250: Flow<Int> = preferencesManager.getPreference(PreferencesManager.EQ_BAND_250_KEY, 0)
    val eqBand500: Flow<Int> = preferencesManager.getPreference(PreferencesManager.EQ_BAND_500_KEY, 0)

    // Music Management
    val excludedDirs: Flow<String> = preferencesManager.getPreference(PreferencesManager.EXCLUDED_DIRS_KEY, "")
    val artistParsing: Flow<String> = preferencesManager.getPreference(PreferencesManager.ARTIST_PARSING_KEY, "Comma")
    val minSongDuration: Flow<Int> = preferencesManager.getPreference(PreferencesManager.MIN_SONG_DURATION_KEY, 30)
    val autoScanLrc: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.AUTO_SCAN_LRC_KEY, true)
    val lyricsSourcePriority: Flow<String> = preferencesManager.getPreference(PreferencesManager.LYRICS_SOURCE_PRIORITY_KEY, "Online First")

    // Behavior
    val backGestureFolders: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.BACK_GESTURE_FOLDERS_KEY, false)
    val tapBgClosesPlayer: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.TAP_BG_CLOSES_PLAYER_KEY, true)
    val hapticFeedback: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.HAPTIC_FEEDBACK_KEY, true)

    // Experimental
    val expPlayerUiLoading: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.EXP_PLAYER_UI_LOADING_KEY, false)

    // Auto Cloud Storage Backup Settings
    val autoBackupCloudStorage: Flow<Boolean> = preferencesManager.getPreference(PreferencesManager.AUTO_BACKUP_CLOUD_STORAGE_KEY, false)
    val autoBackupFrequency: Flow<String> = preferencesManager.getPreference(PreferencesManager.AUTO_BACKUP_FREQUENCY_KEY, "Daily")
    val lastAutoBackupTimestamp: Flow<Long> = preferencesManager.getPreference(PreferencesManager.LAST_AUTO_BACKUP_TIMESTAMP_KEY, 0L)

    // --- SUSPEND UPDATE FUNCTIONS ---

    suspend fun updateAppTheme(value: String) {
        preferencesManager.setPreference(PreferencesManager.APP_THEME_KEY, value)
    }

    suspend fun updatePureBlack(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.PURE_BLACK_KEY, value)
    }

    suspend fun updateEnableDynamicTheme(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.ENABLE_DYNAMIC_THEME_KEY, value)
    }

    suspend fun updateHighContrastMode(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.HIGH_CONTRAST_MODE_KEY, value)
    }

    suspend fun updateUseSmoothCorners(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.USE_SMOOTH_CORNERS_KEY, value)
    }

    suspend fun updatePlayerTheme(value: String) {
        preferencesManager.setPreference(PreferencesManager.PLAYER_THEME_KEY, value)
    }

    suspend fun updateShowPlayerFileInfo(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.SHOW_PLAYER_FILE_INFO_KEY, value)
    }

    suspend fun updateAlbumArtPaletteStyle(value: String) {
        preferencesManager.setPreference(PreferencesManager.ALBUM_ART_PALETTE_STYLE_KEY, value)
    }

    suspend fun updateCarouselStyle(value: String) {
        preferencesManager.setPreference(PreferencesManager.CAROUSEL_STYLE_KEY, value)
    }

    suspend fun updateHomeCollagePattern(value: String) {
        preferencesManager.setPreference(PreferencesManager.HOME_COLLAGE_PATTERN_KEY, value)
    }

    suspend fun updateAutoRotatePatterns(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.AUTO_ROTATE_PATTERNS_KEY, value)
    }

    suspend fun updateNavBarStyle(value: String) {
        preferencesManager.setPreference(PreferencesManager.NAVBAR_STYLE_KEY, value)
    }

    suspend fun updateNavBarCornerRadius(value: Float) {
        preferencesManager.setPreference(PreferencesManager.NAVBAR_CORNER_RADIUS_KEY, value)
    }

    suspend fun updateImmersiveLyrics(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.IMMERSIVE_LYRICS_KEY, value)
    }

    suspend fun updateLyricsAutoHideDelay(value: Int) {
        preferencesManager.setPreference(PreferencesManager.LYRICS_AUTO_HIDE_DELAY_KEY, value)
    }

    suspend fun updateDefaultTab(value: String) {
        preferencesManager.setPreference(PreferencesManager.DEFAULT_TAB_KEY, value)
    }

    suspend fun updateLibraryNavStyle(value: String) {
        preferencesManager.setPreference(PreferencesManager.LIBRARY_NAV_STYLE_KEY, value)
    }

    suspend fun updatePlayerBackgroundStyle(value: String) {
        preferencesManager.setPreference(PreferencesManager.PLAYER_BACKGROUND_STYLE_KEY, value)
    }

    suspend fun updateSlimNavbar(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.SLIM_NAVBAR_KEY, value)
    }

    suspend fun updateDefaultOpenTab(value: String) {
        preferencesManager.setPreference(PreferencesManager.DEFAULT_OPEN_TAB_KEY, value)
    }

    suspend fun updateSwipeToQueue(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.SWIPE_TO_QUEUE_KEY, value)
    }

    suspend fun updateSwipeChangeSong(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.SWIPE_CHANGE_SONG_KEY, value)
    }

    suspend fun updateAutoLoadMore(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.AUTO_LOAD_MORE_KEY, value)
    }

    suspend fun updateSeekIncrement(value: Int) {
        preferencesManager.setPreference(PreferencesManager.SEEK_INCREMENT_KEY, value)
    }

    suspend fun updateAudioQuality(value: String) {
        preferencesManager.setPreference(PreferencesManager.AUDIO_QUALITY_KEY, value)
    }

    suspend fun updateAudioNormalization(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.AUDIO_NORMALIZATION_KEY, value)
    }

    suspend fun updateSkipSilence(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.SKIP_SILENCE_KEY, value)
    }

    suspend fun updateMinPlaybackDuration(value: Int) {
        preferencesManager.setPreference(PreferencesManager.MIN_PLAYBACK_DURATION_KEY, value)
    }

    suspend fun updateSkipOnError(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.SKIP_ON_ERROR_KEY, value)
    }

    suspend fun updateStopOnTaskClear(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.STOP_ON_TASK_CLEAR_KEY, value)
    }

    suspend fun updatePersistentQueue(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.PERSISTENT_QUEUE_KEY, value)
    }

    suspend fun updateAudioDecoder(value: String) {
        preferencesManager.setPreference(PreferencesManager.AUDIO_DECODER_KEY, value)
    }

    suspend fun updatePreventSystemKilling(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.PREVENT_SYSTEM_KILLING_KEY, value)
    }

    suspend fun updateKeepPlayingClose(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.KEEP_PLAYING_CLOSE_KEY, value)
    }

    suspend fun updateEnableReplayGain(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.ENABLE_REPLAY_GAIN_KEY, value)
    }

    suspend fun updateGainMode(value: String) {
        preferencesManager.setPreference(PreferencesManager.GAIN_MODE_KEY, value)
    }

    suspend fun updateCastAutoPlay(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.CAST_AUTO_PLAY_KEY, value)
    }

    suspend fun updateResumeHeadphones(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.RESUME_HEADPHONES_KEY, value)
    }

    suspend fun updateCrossfade(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.CROSSFADE_KEY, value)
    }

    suspend fun updatePersistentShuffle(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.PERSISTENT_SHUFFLE_KEY, value)
    }

    suspend fun updateShowQueueHistory(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.SHOW_QUEUE_HISTORY_KEY, value)
    }

    suspend fun updateEqPreset(value: String) {
        preferencesManager.setPreference(PreferencesManager.EQ_PRESET_KEY, value)
    }

    suspend fun updateEqBassBoost(value: Int) {
        preferencesManager.setPreference(PreferencesManager.EQ_BASS_BOOST_KEY, value)
    }

    suspend fun updateEqBassBoostEnabled(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.EQ_BASS_BOOST_ENABLED_KEY, value)
    }

    suspend fun updateEqVirtualizer(value: Int) {
        preferencesManager.setPreference(PreferencesManager.EQ_VIRTUALIZER_KEY, value)
    }

    suspend fun updateEqVirtualizerEnabled(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.EQ_VIRTUALIZER_ENABLED_KEY, value)
    }

    suspend fun updateEqVolume(value: Int) {
        preferencesManager.setPreference(PreferencesManager.EQ_VOLUME_KEY, value)
    }

    suspend fun updateEqBand31(value: Int) {
        preferencesManager.setPreference(PreferencesManager.EQ_BAND_31_KEY, value)
    }

    suspend fun updateEqBand62(value: Int) {
        preferencesManager.setPreference(PreferencesManager.EQ_BAND_62_KEY, value)
    }

    suspend fun updateEqBand125(value: Int) {
        preferencesManager.setPreference(PreferencesManager.EQ_BAND_125_KEY, value)
    }

    suspend fun updateEqBand250(value: Int) {
        preferencesManager.setPreference(PreferencesManager.EQ_BAND_250_KEY, value)
    }

    suspend fun updateEqBand500(value: Int) {
        preferencesManager.setPreference(PreferencesManager.EQ_BAND_500_KEY, value)
    }

    suspend fun updateExcludedDirs(value: String) {
        preferencesManager.setPreference(PreferencesManager.EXCLUDED_DIRS_KEY, value)
    }

    suspend fun updateArtistParsing(value: String) {
        preferencesManager.setPreference(PreferencesManager.ARTIST_PARSING_KEY, value)
    }

    suspend fun updateMinSongDuration(value: Int) {
        preferencesManager.setPreference(PreferencesManager.MIN_SONG_DURATION_KEY, value)
    }

    suspend fun updateAutoScanLrc(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.AUTO_SCAN_LRC_KEY, value)
    }

    suspend fun updateLyricsSourcePriority(value: String) {
        preferencesManager.setPreference(PreferencesManager.LYRICS_SOURCE_PRIORITY_KEY, value)
    }

    suspend fun updateBackGestureFolders(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.BACK_GESTURE_FOLDERS_KEY, value)
    }

    suspend fun updateTapBgClosesPlayer(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.TAP_BG_CLOSES_PLAYER_KEY, value)
    }

    suspend fun updateHapticFeedback(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.HAPTIC_FEEDBACK_KEY, value)
    }

    suspend fun updateExpPlayerUiLoading(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.EXP_PLAYER_UI_LOADING_KEY, value)
    }

    // Quick Picks timestamp tracking
    val quickPicksLastRefreshed: Flow<Long> = preferencesManager.getPreference(PreferencesManager.QUICK_PICKS_LAST_REFRESHED_KEY, 0L)

    suspend fun updateQuickPicksLastRefreshed(value: Long) {
        preferencesManager.setPreference(PreferencesManager.QUICK_PICKS_LAST_REFRESHED_KEY, value)
    }

    suspend fun updateAutoBackupCloudStorage(value: Boolean) {
        preferencesManager.setPreference(PreferencesManager.AUTO_BACKUP_CLOUD_STORAGE_KEY, value)
    }

    suspend fun updateAutoBackupFrequency(value: String) {
        preferencesManager.setPreference(PreferencesManager.AUTO_BACKUP_FREQUENCY_KEY, value)
    }

    suspend fun updateLastAutoBackupTimestamp(value: Long) {
        preferencesManager.setPreference(PreferencesManager.LAST_AUTO_BACKUP_TIMESTAMP_KEY, value)
    }
}
