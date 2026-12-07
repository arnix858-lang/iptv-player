package com.example.iptvplayer.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import com.example.iptvplayer.data.Channel
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.DefaultLoadControl
import com.google.android.exoplayer2.DefaultRenderersFactory
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.PlaybackException
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.RenderersFactory
import com.google.android.exoplayer2.audio.AudioAttributes
import com.google.android.exoplayer2.drm.DrmSessionManager
import com.google.android.exoplayer2.drm.FrameworkMediaDrm
import com.google.android.exoplayer2.drm.HttpMediaDrmCallback
import com.google.android.exoplayer2.mediacodec.MediaCodecSelector
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.source.ProgressiveMediaSource
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.trackselection.MappingTrackSelector
import com.google.android.exoplayer2.upstream.DataSource
import com.google.android.exoplayer2.upstream.DataSpec
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import com.google.android.exoplayer2.upstream.HttpDataSource
import com.google.android.exoplayer2.util.Util
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExoPlayerWrapper(
    private val context: Context,
    private val useHwAcceleration: Boolean = true,
    private val bufferSizeMs: Long = 5000
) : LifecycleObserver {

    private var exoPlayer: ExoPlayer? = null
    private var currentChannel: Channel? = null
    private var playbackListener: PlaybackListener? = null

    interface PlaybackListener {
        fun onStateChanged(state: Int)
        fun onError(error: PlaybackException)
        fun onBuffering(buffering: Boolean)
        fun onPositionChanged(position: Long, duration: Long)
    }

    fun setPlaybackListener(listener: PlaybackListener) {
        playbackListener = listener
    }

    fun prepare(channel: Channel) {
        currentChannel = channel
        release()

        val renderersFactory = DefaultRenderersFactory(context)
        if (!useHwAcceleration) {
            renderersFactory.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        }

        val trackSelector = DefaultTrackSelector(context)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bufferSizeMs.toInt(),
                bufferSizeMs.toInt() * 2,
                bufferSizeMs.toInt(),
                bufferSizeMs.toInt()
            )
            .build()

        exoPlayer = ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build()

        exoPlayer?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                playbackListener?.onStateChanged(state)
                if (state == Player.STATE_BUFFERING) {
                    playbackListener?.onBuffering(true)
                } else if (state == Player.STATE_READY) {
                    playbackListener?.onBuffering(false)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackListener?.onError(error)
                Log.e("ExoPlayerWrapper", "Playback error: ${error.message}")
            }

            override fun onPositionChanged(position: Long, duration: Long) {
                playbackListener?.onPositionChanged(position, duration)
            }
        })

        val mediaItem = buildMediaItem(channel)
        exoPlayer?.setMediaItem(mediaItem)
        exoPlayer?.prepare()
    }

    private fun buildMediaItem(channel: Channel): MediaItem {
        val mediaItemBuilder = MediaItem.fromUri(channel.streamUrl)

        // Set headers if provided
        if (channel.httpReferrer.isNotBlank() || channel.userAgent.isNotBlank()) {
            val httpDataSourceFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(channel.userAgent.ifBlank { "IPTV Player/1.0" })
                .setDefaultRequestProperties(
                    mapOf(
                        "User-Agent" to channel.userAgent.ifBlank { "IPTV Player/1.0" },
                        "Referer" to channel.httpReferrer
                    ).filterValues { it.isNotBlank() }
                )

            return mediaItemBuilder
                .setMediaId(channel.id)
                .setTag(channel)
                .buildUpon()
                .setHttpDataSourceFactory(httpDataSourceFactory)
                .build()
        }

        return mediaItemBuilder
            .setMediaId(channel.id)
            .setTag(channel)
            .build()
    }

    fun play() {
        exoPlayer?.playWhenReady = true
    }

    fun pause() {
        exoPlayer?.playWhenReady = false
    }

    fun togglePlayPause() {
        exoPlayer?.playWhenReady = exoPlayer?.playWhenReady == true
    }

    fun seekTo(position: Long) {
        exoPlayer?.seekTo(position)
    }

    fun getCurrentPosition(): Long = exoPlayer?.currentPosition ?: 0

    fun getDuration(): Long = exoPlayer?.duration ?: 0

    fun isPlaying(): Boolean = exoPlayer?.playWhenReady == true && exoPlayer?.playbackState == Player.STATE_READY

    fun getPlaybackState(): Int = exoPlayer?.playbackState ?: Player.STATE_IDLE

    fun getBufferedPosition(): Long = exoPlayer?.bufferedPosition ?: 0

    fun setVolume(volume: Float) {
        exoPlayer?.volume = volume.coerceIn(0f, 1f)
    }

    fun setAudioTrack(index: Int) {
        exoPlayer?.selectTrack(index)
    }

    fun getAudioTracks(): List<TrackInfo> {
        val trackSelector = exoPlayer?.trackSelector as? MappingTrackSelector
        val trackGroups = trackSelector?.currentMappedTrackInfo?.let { info ->
            info.getTrackGroups(RenderersFactory.TRACK_TYPE_AUDIO)
        }
        return trackGroups?.let { groups ->
            (0 until groups.length).map { index ->
                val format = groups.getFormat(index)
                TrackInfo(index, format.language ?: "und", format.sampleMimeType ?: "")
            }
        } ?: emptyList()
    }

    data class TrackInfo(
        val index: Int,
        val language: String,
        val mimeType: String
    )

    fun release() {
        exoPlayer?.release()
        exoPlayer = null
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    fun onDestroy() {
        release()
    }
}
