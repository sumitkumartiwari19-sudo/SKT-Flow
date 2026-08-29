package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaStyleNotificationHelper
import com.example.MainActivity
import com.example.player.PlayerManager

class StreamingMusicService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_MEDIA_METADATA_CHANGED,
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_PLAYBACK_STATE_CHANGED
                )) {
                updateNotification()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            val playerManager = PlayerManager.getInstance(applicationContext)
            mediaSession = playerManager.getMediaSession(this)
            playerManager.player.addListener(playerListener)
            createNotificationChannel()
        } catch (e: Exception) {
            Log.e("StreamingMusicService", "Error in onCreate", e)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        
        if (intent != null) {
            val playerManager = PlayerManager.getInstance(applicationContext)
            val player = playerManager.player
            when (intent.action) {
                ACTION_PLAY_PAUSE -> {
                    try {
                        if (player.isPlaying) {
                            player.pause()
                        } else {
                            player.play()
                        }
                    } catch (e: Exception) {
                        Log.e("StreamingMusicService", "Error in ACTION_PLAY_PAUSE", e)
                    }
                }
                ACTION_NEXT -> {
                    try {
                        playerManager.next()
                    } catch (e: Exception) {
                        Log.e("StreamingMusicService", "Error in ACTION_NEXT", e)
                    }
                }
                ACTION_PREVIOUS -> {
                    try {
                        playerManager.previous()
                    } catch (e: Exception) {
                        Log.e("StreamingMusicService", "Error in ACTION_PREVIOUS", e)
                    }
                }
            }
        }
        
        updateNotification()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val playerManager = PlayerManager.getInstance(applicationContext)
        val player = playerManager.player
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    @OptIn(UnstableApi::class)
    override fun onDestroy() {
        try {
            val playerManager = PlayerManager.getInstance(applicationContext)
            playerManager.player.removeListener(playerListener)
        } catch (e: Exception) {
            Log.e("StreamingMusicService", "Error removing listener in onDestroy", e)
        }
        
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Music Playback",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Used for controlling music playback"
                    setShowBadge(false)
                }
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(channel)
                Log.d("StreamingMusicService", "Notification channel created successfully")
            } catch (e: Exception) {
                Log.e("StreamingMusicService", "Failed to create notification channel", e)
            }
        }
    }

    private fun updateNotification() {
        val playerManager = PlayerManager.getInstance(applicationContext)
        val player = playerManager.player
        val currentSong = playerManager.playerState.value.currentSong
        
        if (player.playbackState == Player.STATE_IDLE || player.mediaItemCount == 0) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_DETACH)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(false)
                }
            } catch (e: Exception) {
                Log.e("StreamingMusicService", "Error stopping foreground on idle", e)
            }
            return
        }

        try {
            val title = currentSong?.title ?: player.mediaMetadata.title ?: "Unknown Title"
            val artist = currentSong?.artist ?: player.mediaMetadata.artist ?: "Unknown Artist"
            
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(artist)
                .setSmallIcon(com.example.R.mipmap.ic_launcher) // Use app's launcher icon as small icon
                .setContentIntent(pendingIntent)
                .setOngoing(player.isPlaying)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)

            // Add playback controls
            val prevAction = NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_previous,
                "Previous",
                getPreviousPendingIntent()
            ).build()

            val playPauseAction = NotificationCompat.Action.Builder(
                if (player.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (player.isPlaying) "Pause" else "Play",
                getPlayPausePendingIntent()
            ).build()

            val nextAction = NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_next,
                "Next",
                getNextPendingIntent()
            ).build()

            builder.addAction(prevAction)
            builder.addAction(playPauseAction)
            builder.addAction(nextAction)

            // Apply MediaStyle
            val session = mediaSession
            if (session != null) {
                builder.setStyle(
                    MediaStyleNotificationHelper.MediaStyle(session)
                        .setShowActionsInCompactView(0, 1, 2)
                )
            }

            val notification = builder.build()
            
            if (player.isPlaying) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                Log.d("StreamingMusicService", "Foreground service started with notification")
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_DETACH)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(false)
                }
                
                // Still update/post the notification so it stays paused in notification drawer
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(NOTIFICATION_ID, notification)
                Log.d("StreamingMusicService", "Foreground service stopped, updated paused notification")
            }
        } catch (e: Exception) {
            Log.e("StreamingMusicService", "Error building or displaying notification", e)
        }
    }

    private fun getPlayPausePendingIntent(): PendingIntent {
        val intent = Intent(this, StreamingMusicService::class.java).apply {
            action = ACTION_PLAY_PAUSE
        }
        return PendingIntent.getService(
            this,
            1,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun getNextPendingIntent(): PendingIntent {
        val intent = Intent(this, StreamingMusicService::class.java).apply {
            action = ACTION_NEXT
        }
        return PendingIntent.getService(
            this,
            2,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun getPreviousPendingIntent(): PendingIntent {
        val intent = Intent(this, StreamingMusicService::class.java).apply {
            action = ACTION_PREVIOUS
        }
        return PendingIntent.getService(
            this,
            3,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "music_playback_channel"
        
        const val ACTION_PLAY_PAUSE = "com.example.service.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.service.action.NEXT"
        const val ACTION_PREVIOUS = "com.example.service.action.PREVIOUS"
    }
}
