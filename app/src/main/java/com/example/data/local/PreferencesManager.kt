package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "skt_flow_settings")

class PreferencesManager(private val context: Context) {
    private val dataStore = context.dataStore

    companion object {
        val SHUFFLE_KEY = booleanPreferencesKey("shuffle_mode")
        val REPEAT_KEY = intPreferencesKey("repeat_mode") // 0: None, 1: All, 2: One
        val PLAYBACK_SPEED_KEY = floatPreferencesKey("playback_speed")
        val LAST_PLAYED_VIDEO_ID_KEY = stringPreferencesKey("last_played_video_id")
        val LAST_PLAYED_TITLE_KEY = stringPreferencesKey("last_played_title")
        val LAST_PLAYED_ARTIST_KEY = stringPreferencesKey("last_played_artist")
        val LAST_PLAYED_THUMBNAIL_KEY = stringPreferencesKey("last_played_thumbnail")

        // 2. Appearance Keys
        val APP_THEME_KEY = stringPreferencesKey("app_theme")
        val USE_SMOOTH_CORNERS_KEY = booleanPreferencesKey("use_smooth_corners")
        val PLAYER_THEME_KEY = stringPreferencesKey("player_theme")
        val SHOW_PLAYER_FILE_INFO_KEY = booleanPreferencesKey("show_player_file_info")
        val ALBUM_ART_PALETTE_STYLE_KEY = stringPreferencesKey("album_art_palette_style")
        val CAROUSEL_STYLE_KEY = stringPreferencesKey("carousel_style")
        val HOME_COLLAGE_PATTERN_KEY = stringPreferencesKey("home_collage_pattern")
        val AUTO_ROTATE_PATTERNS_KEY = booleanPreferencesKey("auto_rotate_patterns")
        val NAVBAR_STYLE_KEY = stringPreferencesKey("navbar_style")
        val NAVBAR_CORNER_RADIUS_KEY = floatPreferencesKey("navbar_corner_radius")
        val IMMERSIVE_LYRICS_KEY = booleanPreferencesKey("immersive_lyrics")
        val LYRICS_AUTO_HIDE_DELAY_KEY = intPreferencesKey("lyrics_auto_hide_delay")
        val DEFAULT_TAB_KEY = stringPreferencesKey("default_tab")
        val LIBRARY_NAV_STYLE_KEY = stringPreferencesKey("library_nav_style")
        val ENABLE_DYNAMIC_THEME_KEY = booleanPreferencesKey("enable_dynamic_theme")
        val HIGH_CONTRAST_MODE_KEY = booleanPreferencesKey("high_contrast_mode")
        val PURE_BLACK_KEY = booleanPreferencesKey("pure_black")
        val PLAYER_BACKGROUND_STYLE_KEY = stringPreferencesKey("player_background_style")
        val SLIM_NAVBAR_KEY = booleanPreferencesKey("slim_navbar")

        // 3. Interface Keys
        val DEFAULT_OPEN_TAB_KEY = stringPreferencesKey("default_open_tab")
        val SWIPE_TO_QUEUE_KEY = booleanPreferencesKey("swipe_to_queue")
        val SWIPE_CHANGE_SONG_KEY = booleanPreferencesKey("swipe_change_song")

        // 4. Player & Audio Keys
        val AUTO_LOAD_MORE_KEY = booleanPreferencesKey("auto_load_more")
        val SEEK_INCREMENT_KEY = intPreferencesKey("seek_increment")
        val AUDIO_QUALITY_KEY = stringPreferencesKey("audio_quality")
        val AUDIO_NORMALIZATION_KEY = booleanPreferencesKey("audio_normalization")
        val SKIP_SILENCE_KEY = booleanPreferencesKey("skip_silence")
        val MIN_PLAYBACK_DURATION_KEY = intPreferencesKey("min_playback_duration")
        val SKIP_ON_ERROR_KEY = booleanPreferencesKey("skip_on_error")
        val STOP_ON_TASK_CLEAR_KEY = booleanPreferencesKey("stop_on_task_clear")
        val PERSISTENT_QUEUE_KEY = booleanPreferencesKey("persistent_queue")
        val AUDIO_DECODER_KEY = stringPreferencesKey("audio_decoder")
        val PREVENT_SYSTEM_KILLING_KEY = booleanPreferencesKey("prevent_system_killing")
        val KEEP_PLAYING_CLOSE_KEY = booleanPreferencesKey("keep_playing_close")
        val ENABLE_REPLAY_GAIN_KEY = booleanPreferencesKey("enable_replay_gain")
        val GAIN_MODE_KEY = stringPreferencesKey("gain_mode")
        val CAST_AUTO_PLAY_KEY = booleanPreferencesKey("cast_auto_play")
        val RESUME_HEADPHONES_KEY = booleanPreferencesKey("resume_headphones")
        val CROSSFADE_KEY = booleanPreferencesKey("crossfade")
        val PERSISTENT_SHUFFLE_KEY = booleanPreferencesKey("persistent_shuffle")
        val SHOW_QUEUE_HISTORY_KEY = booleanPreferencesKey("show_queue_history")

        // 5. Equalizer Keys
        val EQ_PRESET_KEY = stringPreferencesKey("eq_preset")
        val EQ_BASS_BOOST_KEY = intPreferencesKey("eq_bass_boost")
        val EQ_BASS_BOOST_ENABLED_KEY = booleanPreferencesKey("eq_bass_boost_enabled")
        val EQ_VIRTUALIZER_KEY = intPreferencesKey("eq_virtualizer")
        val EQ_VIRTUALIZER_ENABLED_KEY = booleanPreferencesKey("eq_virtualizer_enabled")
        val EQ_VOLUME_KEY = intPreferencesKey("eq_volume")
        val EQ_BAND_31_KEY = intPreferencesKey("eq_band_31")
        val EQ_BAND_62_KEY = intPreferencesKey("eq_band_62")
        val EQ_BAND_125_KEY = intPreferencesKey("eq_band_125")
        val EQ_BAND_250_KEY = intPreferencesKey("eq_band_250")
        val EQ_BAND_500_KEY = intPreferencesKey("eq_band_500")

        // 6. Music Management Keys
        val EXCLUDED_DIRS_KEY = stringPreferencesKey("excluded_dirs")
        val ARTIST_PARSING_KEY = stringPreferencesKey("artist_parsing")
        val MIN_SONG_DURATION_KEY = intPreferencesKey("min_song_duration")
        val AUTO_SCAN_LRC_KEY = booleanPreferencesKey("auto_scan_lrc")
        val LYRICS_SOURCE_PRIORITY_KEY = stringPreferencesKey("lyrics_source_priority")

        // 7. Behavior Keys
        val BACK_GESTURE_FOLDERS_KEY = booleanPreferencesKey("back_gesture_folders")
        val TAP_BG_CLOSES_PLAYER_KEY = booleanPreferencesKey("tap_bg_closes_player")
        val HAPTIC_FEEDBACK_KEY = booleanPreferencesKey("haptic_feedback")

        // 8. Experimental Keys
        val EXP_PLAYER_UI_LOADING_KEY = booleanPreferencesKey("exp_player_ui_loading")
        
        // 9. Quick Picks Keys
        val QUICK_PICKS_LAST_REFRESHED_KEY = longPreferencesKey("quick_picks_last_refreshed")

        // 10. Auto Cloud Storage Backup Keys
        val AUTO_BACKUP_CLOUD_STORAGE_KEY = booleanPreferencesKey("auto_backup_cloud_storage")
        val AUTO_BACKUP_FREQUENCY_KEY = stringPreferencesKey("auto_backup_frequency")
        val LAST_AUTO_BACKUP_TIMESTAMP_KEY = longPreferencesKey("last_auto_backup_timestamp")
    }

    // Generic Flow and Edit helpers to avoid excessive boilerplate
    fun <T> getPreference(key: Preferences.Key<T>, defaultValue: T): Flow<T> = dataStore.data.map { prefs ->
        prefs[key] ?: defaultValue
    }

    suspend fun <T> setPreference(key: Preferences.Key<T>, value: T) {
        dataStore.edit { prefs ->
            prefs[key] = value
        }
    }

    val shuffleMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[SHUFFLE_KEY] ?: false
    }

    val repeatMode: Flow<Int> = dataStore.data.map { prefs ->
        prefs[REPEAT_KEY] ?: 0
    }

    val playbackSpeed: Flow<Float> = dataStore.data.map { prefs ->
        prefs[PLAYBACK_SPEED_KEY] ?: 1.0f
    }

    val lastPlayedSong: Flow<LastPlayedSong?> = dataStore.data.map { prefs ->
        val videoId = prefs[LAST_PLAYED_VIDEO_ID_KEY]
        if (videoId != null) {
            LastPlayedSong(
                videoId = videoId,
                title = prefs[LAST_PLAYED_TITLE_KEY] ?: "",
                artist = prefs[LAST_PLAYED_ARTIST_KEY] ?: "",
                thumbnailUrl = prefs[LAST_PLAYED_THUMBNAIL_KEY] ?: ""
            )
        } else {
            null
        }
    }

    suspend fun setShuffleMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[SHUFFLE_KEY] = enabled
        }
    }

    suspend fun setRepeatMode(mode: Int) {
        dataStore.edit { prefs ->
            prefs[REPEAT_KEY] = mode
        }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        dataStore.edit { prefs ->
            prefs[PLAYBACK_SPEED_KEY] = speed
        }
    }

    suspend fun saveLastPlayedSong(videoId: String, title: String, artist: String, thumbnailUrl: String) {
        dataStore.edit { prefs ->
            prefs[LAST_PLAYED_VIDEO_ID_KEY] = videoId
            prefs[LAST_PLAYED_TITLE_KEY] = title
            prefs[LAST_PLAYED_ARTIST_KEY] = artist
            prefs[LAST_PLAYED_THUMBNAIL_KEY] = thumbnailUrl
        }
    }
}

data class LastPlayedSong(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String
)
