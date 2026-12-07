package com.example.iptvplayer.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesKeys
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder
import androidx.datastore.preferences.rxjava3.preferencesDataStore
import com.example.iptvplayer.IPTVApplication
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.tasks.awaitAll
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.kotlin.extensions.toFlow
import java.util.prefs.Preferences

class PreferencesRepository private constructor(
    private val dataStore: androidx.datastore.preferences.PreferencesDataStore
) {
    companion object {
        @Volatile private var INSTANCE: PreferencesRepository? = null

        fun initialize(context: Context) {
            if (INSTANCE == null) {
                synchronized(this) {
                    if (INSTANCE == null) {
                        val context = context.applicationContext
                        val dataStore = RxPreferenceDataStoreBuilder(context, "iptv_preferences").build()
                        INSTANCE = PreferencesRepository(dataStore)
                    }
                }
            }
        }

        fun getInstance(context: Context): PreferencesRepository {
            if (INSTANCE == null) {
                initialize(context)
            }
            return INSTANCE!!
        }

        fun getInstance(): PreferencesRepository = INSTANCE!!
    }

    // Keys
    private val THEME_KEY = PreferencesKeys.intKey("theme")
    private val HW_ACCELERATION_KEY = PreferencesKeys.booleanKey("hw_acceleration")
    private val AUTO_PLAY_KEY = PreferencesKeys.booleanKey("auto_play")
    private val BUFFER_SIZE_KEY = PreferencesKeys.longKey("buffer_size")
    private val LANGUAGE_KEY = PreferencesKeys.stringKey("language")
    private val GROUP_BY_CATEGORY_KEY = PreferencesKeys.booleanKey("group_by_category")
    private val SORT_ORDER_KEY = PreferencesKeys.stringKey("sort_order")

    // Theme: 0 = System, 1 = Light, 2 = Dark
    val themeFlow: Flow<Int> = dataStore.data
        .toFlow()
        .map { it[THEME_KEY] ?: 0 }

    suspend fun setTheme(theme: Int) {
        dataStore.edit { it[THEME_KEY] = theme }
    }

    val hwAccelerationFlow: Flow<Boolean> = dataStore.data
        .toFlow()
        .map { it[HW_ACCELERATION_KEY] ?: true }

    suspend fun setHwAcceleration(enabled: Boolean) {
        dataStore.edit { it[HW_ACCELERATION_KEY] = enabled }
    }

    val autoPlayFlow: Flow<Boolean> = dataStore.data
        .toFlow()
        .map { it[AUTO_PLAY_KEY] ?: true }

    suspend fun setAutoPlay(enabled: Boolean) {
        dataStore.edit { it[AUTO_PLAY_KEY] = enabled }
    }

    val bufferSizeFlow: Flow<Long> = dataStore.data
        .toFlow()
        .map { it[BUFFER_SIZE_KEY] ?: 5000L }

    suspend fun setBufferSize(size: Long) {
        dataStore.edit { it[BUFFER_SIZE_KEY] = size }
    }

    val languageFlow: Flow<String> = dataStore.data
        .toFlow()
        .map { it[LANGUAGE_KEY] ?: "system" }

    suspend fun setLanguage(language: String) {
        dataStore.edit { it[LANGUAGE_KEY] = language }
    }

    val groupByCategoryFlow: Flow<Boolean> = dataStore.data
        .toFlow()
        .map { it[GROUP_BY_CATEGORY_KEY] ?: true }

    suspend fun setGroupByCategory(enabled: Boolean) {
        dataStore.edit { it[GROUP_BY_CATEGORY_KEY] = enabled }
    }

    val sortOrderFlow: Flow<String> = dataStore.data
        .toFlow()
        .map { it[SORT_ORDER_KEY] ?: "name" }

    suspend fun setSortOrder(order: String) {
        dataStore.edit { it[SORT_ORDER_KEY] = order }
    }
}
