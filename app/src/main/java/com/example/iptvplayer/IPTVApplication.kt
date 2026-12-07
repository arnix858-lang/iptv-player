package com.example.iptvplayer

import android.app.Application
import androidx.room.Room
import com.example.iptvplayer.data.AppDatabase
import com.example.iptvplayer.data.PreferencesRepository
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.ExoPlayer

class IPTVApplication : Application() {

    companion object {
        lateinit var instance: IPTVApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Initialize ExoPlayer library
        ExoPlayer.Builder(this).build().release()

        // Initialize database
        AppDatabase.initialize(this)

        // Initialize preferences
        PreferencesRepository.initialize(this)
    }

    fun getDatabase(): AppDatabase = AppDatabase.getInstance(this)
    fun getPreferences(): PreferencesRepository = PreferencesRepository.getInstance(this)
}
