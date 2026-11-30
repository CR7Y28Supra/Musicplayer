package com.example.musicplayer.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaButtonReceiver
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommandGroup
import androidx.media3.session.SessionResult
import com.example.musicplayer.MainActivity
import com.example.musicplayer.R
import com.example.musicplayer.playback.equalizer.EqualizerProcessor
import dagger.hilt.android.EntryPoint
import dagger.hilt.android.InstallIn
import dagger.hilt.android.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@UnstableApi
class MusicPlaybackService : MediaSessionService(), LifecycleObserver {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var notificationManager: NotificationManagerCompat? = null
    private var currentMediaItem: MediaItem? = null
    private var equalizerProcessor: EqualizerProcessor? = null

    @InstallIn(SingletonComponent::class)
    @EntryPoint
    interface PlaybackServiceEntryPoint {
        fun getPlaybackService(): MusicPlaybackService
    }

    companion object {
        const val CHANNEL_ID = "music_playback_channel"
        const val NOTIFICATION_ID = 1
        const val ACTION_PLAY = "com.example.musicplayer.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.musicplayer.ACTION_PAUSE"
        const val ACTION_NEXT = "com.example.musicplayer.ACTION_NEXT"
        const val ACTION_PREVIOUS = "com.example.musicplayer.ACTION_PREVIOUS"
        const val ACTION_STOP = "com.example.musicplayer.ACTION_STOP"
        const val ACTION_EQUALIZER = "com.example.musicplayer.ACTION_EQUALIZER"
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = NotificationManagerCompat.from(this)
        createNotificationChannel()

        equalizerProcessor = EqualizerProcessor()
        
        exoPlayer = ExoPlayer.Builder(this)
            .setAudioProcessors(arrayOf(equalizerProcessor!!))
            .build()
            
        // Set session ID for system equalizer
        equalizerProcessor?.setSessionId(exoPlayer!!.audioSessionId)

        mediaSession = MediaSession.Builder(this, exoPlayer!!)
            .setSessionCallback(MySessionCallback())
            .setId("MusicPlaybackSession")
            .build()

        val controller = MediaController.Builder(this, mediaSession!!.sessionToken).build()
        controller.setPlayer(exoPlayer!!)

        lifecycle.addObserver(this)
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_START)
    fun onStart() {
        exoPlayer?.playWhenReady = true
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
    fun onStop() {
        exoPlayer?.playWhenReady = false
    }

    override fun onGetSession(controllerInfo: MediaController.ControllerInfo): MediaSession {
        return mediaSession!!
    }

    override fun onDestroy() {
        equalizerProcessor?.release()
        mediaSession?.release()
        exoPlayer?.release()
        stopForeground(true)
        notificationManager?.cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                CHANNEL_ID,
                "Music Playback",
                android.app.NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notification channel for music playback controls"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        val mediaItem = currentMediaItem ?: return
        val metadata = mediaItem.mediaMetadata
        val title = metadata.title ?: "Unknown Title"
        val artist = metadata.artist ?: "Unknown Artist"
        val artworkUri = metadata.artworkUri

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val playPauseAction = if (exoPlayer?.playWhenReady == true) {
            createAction(R.drawable.ic_pause, "Pause", ACTION_PAUSE)
        } else {
            createAction(R.drawable.ic_play, "Play", ACTION_PLAY)
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(artist)
            .setSmallIcon(R.drawable.ic_music_note)
            .setLargeIcon(loadArtwork(artworkUri))
            .setContentIntent(pendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setStyle(androidx.media.app.NotificationCompat.MediaStyle()
                .setMediaSession(mediaSession?.sessionToken)
                .setShowActionsInCompactView(0, 1, 2))
            .addAction(createAction(R.drawable.ic_skip_previous, "Previous", ACTION_PREVIOUS))
            .addAction(playPauseAction)
            .addAction(createAction(R.drawable.ic_skip_next, "Next", ACTION_NEXT))
            .addAction(createAction(R.drawable.ic_stop, "Stop", ACTION_STOP))
            .setOngoing(exoPlayer?.playWhenReady == true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun createAction(iconRes: Int, title: String, action: String): NotificationCompat.Action {
        val intent = Intent(this, MusicPlaybackService::class.java).apply {
            this.action = action
        }
        val pendingIntent = PendingIntent.getService(
            this, action.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Action.Builder(
            iconRes, title, pendingIntent
        ).build()
    }

    private fun loadArtwork(uri: Uri?): Bitmap? {
        return try {
            uri?.let { contentResolver.openInputStream(it)?.use { BitmapFactory.decodeStream(it) } }
        } catch (e: Exception) {
            null
        } ?: BitmapFactory.decodeResource(resources, R.drawable.ic_music_note_placeholder)
    }

    fun playMediaItem(item: MediaItem) {
        currentMediaItem = item
        exoPlayer?.setMediaItem(item)
        exoPlayer?.prepare()
        exoPlayer?.playWhenReady = true
        updateNotification()
    }

    fun playPause() {
        exoPlayer?.playWhenReady = !(exoPlayer?.playWhenReady == true)
        updateNotification()
    }

    fun seekTo(position: Long) {
        exoPlayer?.seekTo(position)
    }

    fun getCurrentPosition(): Long = exoPlayer?.currentPosition ?: 0

    fun getDuration(): Long = exoPlayer?.duration ?: 0

    fun isPlaying(): Boolean = exoPlayer?.playWhenReady == true && exoPlayer?.playbackState == Player.STATE_READY

    // Equalizer controls
    fun setEqualizerEnabled(enabled: Boolean) {
        equalizerProcessor?.setEnabled(enabled)
    }

    fun setEqualizerGains(gains: FloatArray) {
        equalizerProcessor?.setGains(gains)
    }

    inner class MySessionCallback : MediaSession.Callback() {
        override fun onAddMediaItems(
            controller: MediaController,
            mediaItems: List<MediaItem>
        ): SessionResult {
            mediaItems.firstOrNull()?.let { playMediaItem(it) }
            return SessionResult(SessionResult.RESULT_SUCCESS)
        }

        override fun onSetPlayWhenReady(controller: MediaController, playWhenReady: Boolean): SessionResult {
            exoPlayer?.playWhenReady = playWhenReady
            updateNotification()
            return SessionResult(SessionResult.RESULT_SUCCESS)
        }

        override fun onSeekTo(controller: MediaController, position: Long): SessionResult {
            exoPlayer?.seekTo(position)
            return SessionResult(SessionResult.RESULT_SUCCESS)
        }

        override fun onGetCommands(controller: MediaController): SessionCommandGroup {
            return SessionCommandGroup(
                SessionCommand.SESSION_COMMAND_PLAY,
                SessionCommand.SESSION_COMMAND_PAUSE,
                SessionCommand.SESSION_COMMAND_SEEK_TO,
                SessionCommand.SESSION_COMMAND_SKIP_TO_NEXT,
                SessionCommand.SESSION_COMMAND_SKIP_TO_PREVIOUS,
                SessionCommand.SESSION_COMMAND_STOP
            )
        }

        override fun onCustomCommand(
            session: MediaSession.SessionResult,
            controller: MediaController,
            customCommand: androidx.media3.session.SessionCommand,
            args: Bundle
        ): SessionResult {
            return when (customCommand.customAction) {
                ACTION_EQUALIZER -> {
                    val enabled = args.getBoolean("enabled", false)
                    val gains = args.getFloatArray("gains") ?: floatArrayOf()
                    setEqualizerEnabled(enabled)
                    if (gains.isNotEmpty()) setEqualizerGains(gains)
                    SessionResult(SessionResult.RESULT_SUCCESS)
                }
                else -> super.onCustomCommand(session, controller, customCommand, args)
            }
        }
    }
}
