package com.example.ui.screens.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SktFlowApplication
import com.example.data.local.PreferencesManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsMainViewModel(application: Application) : AndroidViewModel(application) {
    // Shared setup or diagnostics can go here
}

class AppearanceViewModel(application: Application) : AndroidViewModel(application) {
    private val pref = (application as SktFlowApplication).preferencesManager

    val appTheme: StateFlow<String> = pref.getPreference(PreferencesManager.APP_THEME_KEY, "Follow System")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Follow System")

    val useSmoothCorners: StateFlow<Boolean> = pref.getPreference(PreferencesManager.USE_SMOOTH_CORNERS_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val playerTheme: StateFlow<String> = pref.getPreference(PreferencesManager.PLAYER_THEME_KEY, "Default")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Default")

    val showPlayerFileInfo: StateFlow<Boolean> = pref.getPreference(PreferencesManager.SHOW_PLAYER_FILE_INFO_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val albumArtPaletteStyle: StateFlow<String> = pref.getPreference(PreferencesManager.ALBUM_ART_PALETTE_STYLE_KEY, "Vibrant")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Vibrant")

    val carouselStyle: StateFlow<String> = pref.getPreference(PreferencesManager.CAROUSEL_STYLE_KEY, "No Peek")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "No Peek")

    val homeCollagePattern: StateFlow<String> = pref.getPreference(PreferencesManager.HOME_COLLAGE_PATTERN_KEY, "Pattern A")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Pattern A")

    val autoRotatePatterns: StateFlow<Boolean> = pref.getPreference(PreferencesManager.AUTO_ROTATE_PATTERNS_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val navBarStyle: StateFlow<String> = pref.getPreference(PreferencesManager.NAVBAR_STYLE_KEY, "Pill")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Pill")

    val navBarCornerRadius: StateFlow<Float> = pref.getPreference(PreferencesManager.NAVBAR_CORNER_RADIUS_KEY, 16f)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 16f)

    val immersiveLyrics: StateFlow<Boolean> = pref.getPreference(PreferencesManager.IMMERSIVE_LYRICS_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val lyricsAutoHideDelay: StateFlow<Int> = pref.getPreference(PreferencesManager.LYRICS_AUTO_HIDE_DELAY_KEY, 5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val defaultTab: StateFlow<String> = pref.getPreference(PreferencesManager.DEFAULT_TAB_KEY, "Home")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Home")

    val libraryNavStyle: StateFlow<String> = pref.getPreference(PreferencesManager.LIBRARY_NAV_STYLE_KEY, "Grid")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Grid")

    val enableDynamicTheme: StateFlow<Boolean> = pref.getPreference(PreferencesManager.ENABLE_DYNAMIC_THEME_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val highContrastMode: StateFlow<Boolean> = pref.getPreference(PreferencesManager.HIGH_CONTRAST_MODE_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val pureBlack: StateFlow<Boolean> = pref.getPreference(PreferencesManager.PURE_BLACK_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val playerBackgroundStyle: StateFlow<String> = pref.getPreference(PreferencesManager.PLAYER_BACKGROUND_STYLE_KEY, "Blur")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Blur")

    val slimNavbar: StateFlow<Boolean> = pref.getPreference(PreferencesManager.SLIM_NAVBAR_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setAppTheme(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.APP_THEME_KEY, value) }
    fun setUseSmoothCorners(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.USE_SMOOTH_CORNERS_KEY, value) }
    fun setPlayerTheme(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.PLAYER_THEME_KEY, value) }
    fun setShowPlayerFileInfo(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.SHOW_PLAYER_FILE_INFO_KEY, value) }
    fun setAlbumArtPaletteStyle(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.ALBUM_ART_PALETTE_STYLE_KEY, value) }
    fun setCarouselStyle(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.CAROUSEL_STYLE_KEY, value) }
    fun setHomeCollagePattern(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.HOME_COLLAGE_PATTERN_KEY, value) }
    fun setAutoRotatePatterns(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.AUTO_ROTATE_PATTERNS_KEY, value) }
    fun setNavBarStyle(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.NAVBAR_STYLE_KEY, value) }
    fun setNavBarCornerRadius(value: Float) = viewModelScope.launch { pref.setPreference(PreferencesManager.NAVBAR_CORNER_RADIUS_KEY, value) }
    fun setImmersiveLyrics(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.IMMERSIVE_LYRICS_KEY, value) }
    fun setLyricsAutoHideDelay(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.LYRICS_AUTO_HIDE_DELAY_KEY, value) }
    fun setDefaultTab(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.DEFAULT_TAB_KEY, value) }
    fun setLibraryNavStyle(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.LIBRARY_NAV_STYLE_KEY, value) }
    fun setEnableDynamicTheme(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.ENABLE_DYNAMIC_THEME_KEY, value) }
    fun setHighContrastMode(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.HIGH_CONTRAST_MODE_KEY, value) }
    fun setPureBlack(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.PURE_BLACK_KEY, value) }
    fun setPlayerBackgroundStyle(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.PLAYER_BACKGROUND_STYLE_KEY, value) }
    fun setSlimNavbar(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.SLIM_NAVBAR_KEY, value) }
}

class InterfaceViewModel(application: Application) : AndroidViewModel(application) {
    private val pref = (application as SktFlowApplication).preferencesManager

    val defaultOpenTab: StateFlow<String> = pref.getPreference(PreferencesManager.DEFAULT_OPEN_TAB_KEY, "Home")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Home")

    val swipeToQueue: StateFlow<Boolean> = pref.getPreference(PreferencesManager.SWIPE_TO_QUEUE_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val swipeChangeSong: StateFlow<Boolean> = pref.getPreference(PreferencesManager.SWIPE_CHANGE_SONG_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setDefaultOpenTab(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.DEFAULT_OPEN_TAB_KEY, value) }
    fun setSwipeToQueue(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.SWIPE_TO_QUEUE_KEY, value) }
    fun setSwipeChangeSong(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.SWIPE_CHANGE_SONG_KEY, value) }
}

class PlayerAudioViewModel(application: Application) : AndroidViewModel(application) {
    private val pref = (application as SktFlowApplication).preferencesManager

    val autoLoadMore: StateFlow<Boolean> = pref.getPreference(PreferencesManager.AUTO_LOAD_MORE_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val seekIncrement: StateFlow<Int> = pref.getPreference(PreferencesManager.SEEK_INCREMENT_KEY, 10)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10)

    val audioQuality: StateFlow<String> = pref.getPreference(PreferencesManager.AUDIO_QUALITY_KEY, "High")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "High")

    val audioNormalization: StateFlow<Boolean> = pref.getPreference(PreferencesManager.AUDIO_NORMALIZATION_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val skipSilence: StateFlow<Boolean> = pref.getPreference(PreferencesManager.SKIP_SILENCE_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val minPlaybackDuration: StateFlow<Int> = pref.getPreference(PreferencesManager.MIN_PLAYBACK_DURATION_KEY, 5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val skipOnError: StateFlow<Boolean> = pref.getPreference(PreferencesManager.SKIP_ON_ERROR_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val stopOnTaskClear: StateFlow<Boolean> = pref.getPreference(PreferencesManager.STOP_ON_TASK_CLEAR_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val persistentQueue: StateFlow<Boolean> = pref.getPreference(PreferencesManager.PERSISTENT_QUEUE_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val audioDecoder: StateFlow<String> = pref.getPreference(PreferencesManager.AUDIO_DECODER_KEY, "System Default")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "System Default")

    val preventSystemKilling: StateFlow<Boolean> = pref.getPreference(PreferencesManager.PREVENT_SYSTEM_KILLING_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val keepPlayingClose: StateFlow<Boolean> = pref.getPreference(PreferencesManager.KEEP_PLAYING_CLOSE_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val enableReplayGain: StateFlow<Boolean> = pref.getPreference(PreferencesManager.ENABLE_REPLAY_GAIN_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val gainMode: StateFlow<String> = pref.getPreference(PreferencesManager.GAIN_MODE_KEY, "Track")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Track")

    val castAutoPlay: StateFlow<Boolean> = pref.getPreference(PreferencesManager.CAST_AUTO_PLAY_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val resumeHeadphones: StateFlow<Boolean> = pref.getPreference(PreferencesManager.RESUME_HEADPHONES_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val crossfade: StateFlow<Boolean> = pref.getPreference(PreferencesManager.CROSSFADE_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val persistentShuffle: StateFlow<Boolean> = pref.getPreference(PreferencesManager.PERSISTENT_SHUFFLE_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val showQueueHistory: StateFlow<Boolean> = pref.getPreference(PreferencesManager.SHOW_QUEUE_HISTORY_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setAutoLoadMore(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.AUTO_LOAD_MORE_KEY, value) }
    fun setSeekIncrement(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.SEEK_INCREMENT_KEY, value) }
    fun setAudioQuality(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.AUDIO_QUALITY_KEY, value) }
    fun setAudioNormalization(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.AUDIO_NORMALIZATION_KEY, value) }
    fun setSkipSilence(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.SKIP_SILENCE_KEY, value) }
    fun setMinPlaybackDuration(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.MIN_PLAYBACK_DURATION_KEY, value) }
    fun setSkipOnError(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.SKIP_ON_ERROR_KEY, value) }
    fun setStopOnTaskClear(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.STOP_ON_TASK_CLEAR_KEY, value) }
    fun setPersistentQueue(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.PERSISTENT_QUEUE_KEY, value) }
    fun setAudioDecoder(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.AUDIO_DECODER_KEY, value) }
    fun setPreventSystemKilling(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.PREVENT_SYSTEM_KILLING_KEY, value) }
    fun setKeepPlayingClose(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.KEEP_PLAYING_CLOSE_KEY, value) }
    fun setEnableReplayGain(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.ENABLE_REPLAY_GAIN_KEY, value) }
    fun setGainMode(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.GAIN_MODE_KEY, value) }
    fun setCastAutoPlay(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.CAST_AUTO_PLAY_KEY, value) }
    fun setResumeHeadphones(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.RESUME_HEADPHONES_KEY, value) }
    fun setCrossfade(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.CROSSFADE_KEY, value) }
    fun setPersistentShuffle(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.PERSISTENT_SHUFFLE_KEY, value) }
    fun setShowQueueHistory(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.SHOW_QUEUE_HISTORY_KEY, value) }
}

class EqualizerViewModel(application: Application) : AndroidViewModel(application) {
    private val pref = (application as SktFlowApplication).preferencesManager

    val preset: StateFlow<String> = pref.getPreference(PreferencesManager.EQ_PRESET_KEY, "Flat")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Flat")

    val bassBoost: StateFlow<Int> = pref.getPreference(PreferencesManager.EQ_BASS_BOOST_KEY, 50)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 50)

    val bassBoostEnabled: StateFlow<Boolean> = pref.getPreference(PreferencesManager.EQ_BASS_BOOST_ENABLED_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val virtualizer: StateFlow<Int> = pref.getPreference(PreferencesManager.EQ_VIRTUALIZER_KEY, 30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30)

    val virtualizerEnabled: StateFlow<Boolean> = pref.getPreference(PreferencesManager.EQ_VIRTUALIZER_ENABLED_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val volume: StateFlow<Int> = pref.getPreference(PreferencesManager.EQ_VOLUME_KEY, 80)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 80)

    val band31: StateFlow<Int> = pref.getPreference(PreferencesManager.EQ_BAND_31_KEY, 0)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val band62: StateFlow<Int> = pref.getPreference(PreferencesManager.EQ_BAND_62_KEY, 0)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val band125: StateFlow<Int> = pref.getPreference(PreferencesManager.EQ_BAND_125_KEY, 0)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val band250: StateFlow<Int> = pref.getPreference(PreferencesManager.EQ_BAND_250_KEY, 0)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val band500: StateFlow<Int> = pref.getPreference(PreferencesManager.EQ_BAND_500_KEY, 0)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setPreset(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_PRESET_KEY, value) }
    fun setBassBoost(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_BASS_BOOST_KEY, value) }
    fun setBassBoostEnabled(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_BASS_BOOST_ENABLED_KEY, value) }
    fun setVirtualizer(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_VIRTUALIZER_KEY, value) }
    fun setVirtualizerEnabled(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_VIRTUALIZER_ENABLED_KEY, value) }
    fun setVolume(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_VOLUME_KEY, value) }
    fun setBand31(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_BAND_31_KEY, value) }
    fun setBand62(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_BAND_62_KEY, value) }
    fun setBand125(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_BAND_125_KEY, value) }
    fun setBand250(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_BAND_250_KEY, value) }
    fun setBand500(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.EQ_BAND_500_KEY, value) }
}

class MusicManagementViewModel(application: Application) : AndroidViewModel(application) {
    private val pref = (application as SktFlowApplication).preferencesManager

    val excludedDirs: StateFlow<String> = pref.getPreference(PreferencesManager.EXCLUDED_DIRS_KEY, "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val artistParsing: StateFlow<String> = pref.getPreference(PreferencesManager.ARTIST_PARSING_KEY, "Comma")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Comma")

    val minSongDuration: StateFlow<Int> = pref.getPreference(PreferencesManager.MIN_SONG_DURATION_KEY, 30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30)

    val autoScanLrc: StateFlow<Boolean> = pref.getPreference(PreferencesManager.AUTO_SCAN_LRC_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val lyricsSourcePriority: StateFlow<String> = pref.getPreference(PreferencesManager.LYRICS_SOURCE_PRIORITY_KEY, "Online First")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Online First")

    fun setExcludedDirs(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.EXCLUDED_DIRS_KEY, value) }
    fun setArtistParsing(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.ARTIST_PARSING_KEY, value) }
    fun setMinSongDuration(value: Int) = viewModelScope.launch { pref.setPreference(PreferencesManager.MIN_SONG_DURATION_KEY, value) }
    fun setAutoScanLrc(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.AUTO_SCAN_LRC_KEY, value) }
    fun setLyricsSourcePriority(value: String) = viewModelScope.launch { pref.setPreference(PreferencesManager.LYRICS_SOURCE_PRIORITY_KEY, value) }
}

class BehaviorViewModel(application: Application) : AndroidViewModel(application) {
    private val pref = (application as SktFlowApplication).preferencesManager

    val backGestureFolders: StateFlow<Boolean> = pref.getPreference(PreferencesManager.BACK_GESTURE_FOLDERS_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val tapBgClosesPlayer: StateFlow<Boolean> = pref.getPreference(PreferencesManager.TAP_BG_CLOSES_PLAYER_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val hapticFeedback: StateFlow<Boolean> = pref.getPreference(PreferencesManager.HAPTIC_FEEDBACK_KEY, true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setBackGestureFolders(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.BACK_GESTURE_FOLDERS_KEY, value) }
    fun setTapBgClosesPlayer(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.TAP_BG_CLOSES_PLAYER_KEY, value) }
    fun setHapticFeedback(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.HAPTIC_FEEDBACK_KEY, value) }
}

class ExperimentalViewModel(application: Application) : AndroidViewModel(application) {
    private val pref = (application as SktFlowApplication).preferencesManager

    val expPlayerUiLoading: StateFlow<Boolean> = pref.getPreference(PreferencesManager.EXP_PLAYER_UI_LOADING_KEY, false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setExpPlayerUiLoading(value: Boolean) = viewModelScope.launch { pref.setPreference(PreferencesManager.EXP_PLAYER_UI_LOADING_KEY, value) }
}
