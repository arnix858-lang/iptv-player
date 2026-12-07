package com.example.iptvplayer.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaButtonReceiver
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.iptvplayer.IPTVApplication
import com.example.iptvplayer.R
import com.example.iptvplayer.data.Channel
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlaybackService : Service(), LifecycleObserver, LifecycleOwner {

    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSessionCompat? = null
    private var currentChannel: Channel? = null
    private val notificationId = 1001
    private val channelId = "iptv_playback_channel"

    private val lifecycle = LifecycleRegistry(this)

    override fun getLifecycle(): Lifecycle = lifecycle

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initMediaSession()
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "IPTV Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notification for IPTV playback control"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun initMediaSession() {
        mediaSession = MediaSessionCompat(this, "IPTVPlayerSession").apply {
            setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS)
            setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setState(PlaybackStateCompat.STATE_NONE, 0, 1f)
                    .build()
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    exoPlayer?.playWhenReady = true
                }

                override fun onPause() {
                    exoPlayer?.playWhenReady = false
                }

                override fun onSkipToNext() {
                    // Handle next channel
                }

                override fun onSkipToPrevious() {
                    // Handle previous channel
                }

                override fun onSeekTo(pos: Long) {
                    exoPlayer?.seekTo(pos)
                }

                override fun onStop() {
                    stopSelf()
                }
            })
            isActive = true
        }

        val mediaButtonIntent = Intent(this, MediaButtonReceiver::class.java)
        val mediaButtonPendingIntent = PendingIntent.getBroadcast(
            this, 0, mediaButtonIntent, PendingIntent.FLAG_IMMUTABLE
        )
        mediaSession?.setMediaButtonReceiver(mediaButtonPendingIntent)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        MediaButtonReceiver.handleIntent(mediaSession, intent)
        return START_STICKY
    }

    fun play(channel: Channel) {
        currentChannel = channel
        lifecycle.currentState = Lifecycle.State.RESUMED

        if (exoPlayer == null) {
            exoPlayer = ExoPlayer.Builder(this)
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build())
                .build()
        }

        val mediaItem = MediaItem.fromUri(channel.streamUrl)
        exoPlayer?.setMediaItem(mediaItem)
        exoPlayer?.prepare()
        exoPlayer?.playWhenReady = true

        exoPlayer?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                updatePlaybackState(state)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateNotification()
            }

            override fun onPositionChanged(position: Long, duration: Long) {
                updatePlaybackState(exoPlayer?.playbackState ?: Player.STATE_IDLE, position)
            }
        })

        startForeground(notificationId, buildNotification())
        updateMetadata()
    }

    private fun updatePlaybackState(state: Int, position: Long = 0) {
        val playbackState = when (state) {
            Player.STATE_IDLE -> PlaybackStateCompat.STATE_NONE
            Player.STATE_BUFFERING -> PlaybackStateCompat.STATE_BUFFERING
            Player.STATE_READY -> if (exoPlayer?.playWhenReady == true) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
            Player.STATE_ENDED -> PlaybackStateCompat.STATE_STOPPED
            else -> PlaybackStateCompat.STATE_NONE
        }

        mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setState(playbackState, position, 1f)
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                    PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackStateCompat.ACTION_SEEK_TO or
                    PlaybackStateCompat.ACTION_STOP
                )
                .build()
        )
    }

    private fun updateMetadata() {
        currentChannel?.let { channel ->
            mediaSession?.setMetadata(
                android.support.v4.media.MediaMetadataCompat.Builder()
                    .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_TITLE, channel.name)
                    .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ARTIST, channel.group)
                    .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, channel.logo)
                    .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_MEDIA_ID, channel.id)
                    .build()
            )
        }
    }

    private fun updateNotification() {
        val notification = buildNotification()
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(notificationId, notification)
    }

    private fun buildNotification(): Notification {
        val playPauseIcon = if (exoPlayer?.playWhenReady == true) R.drawable.ic_pause else R.drawable.ic_play
        val playPauseAction = if (exoPlayer?.playWhenReady == true) "pause" else "play"

        val contentIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this, 0, contentIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseIntent = Intent(this, PlaybackService::class.java).apply {
            action = if (exoPlayer?.playWhenReady == true) "pause" else "play"
        }
        val playPausePendingIntent = PendingIntent.getService(
            this, 0, playPauseIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, PlaybackService::class.java).apply {
            action = "stop"
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(currentChannel?.name ?: "IPTV Player")
            .setContentText(currentChannel?.group ?: "")
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(loadChannelLogo())
            .setContentIntent(contentPendingIntent)
            .addAction(R.drawable.ic_skip_previous, "Previous", createPendingIntent("previous"))
            .addAction(playPauseIcon, playPauseAction, playPausePendingIntent)
            .addAction(R.drawable.ic_skip_next, "Next", createPendingIntent("next"))
            .addAction(R.drawable.ic_stop, "Stop", stopPendingIntent)
            .setStyle(androidx.media.app.NotificationCompat.MediaStyle()
                .setMediaSession(mediaSession?.sessionToken)
                .setShowActionsInCompactView(0, 1, 2))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .build()
    }

    private fun createPendingIntent(action: String): PendingIntent {
        val intent = Intent(this, PlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(this, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun loadChannelLogo(): android.graphics.Bitmap? {
        // TODO: Load logo from URL using Coil or similar
        return null
    }

    fun pause() {
        exoPlayer?.playWhenReady = false
    }

    fun stop() {
        exoPlayer?.stop()
        stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() {
        exoPlayer?.release()
        exoPlayer = null
        mediaSession?.release()
        mediaSession = null
        ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
        stopForeground(true)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const string ACTION_PLAY = "play"
        const string ACTION_PAUSE = "pause"
        const string ACTION_STOP = "stop"
        const string ACTION_PREVIOUS = "previous"
        const string ACTION_NEXT = "next"
    }
}
