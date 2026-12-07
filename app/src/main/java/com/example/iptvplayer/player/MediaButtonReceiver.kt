package com.example.iptvplayer.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.support.v4.media.session.MediaButtonReceiver
import android.support.v4.media.session.MediaSessionCompat

class MediaButtonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val mediaButtonIntent = Intent(context, PlaybackService::class.java)
        mediaButtonIntent.action = intent.action
        context.startService(mediaButtonIntent)
        MediaButtonReceiver.handleIntent(PlaybackService.getMediaSession(context), intent)
    }

    companion object {
        @Suppress("UNUSED_PARAMETER")
        fun getMediaSession(context: Context): MediaSessionCompat? {
            // This would need a way to get the active MediaSession
            // For now, return null as we handle via service
            return null
        }
    }
}
