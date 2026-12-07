package com.example.iptvplayer.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.iptvplayer.IPTVApplication
import com.example.iptvplayer.data.Channel
import com.example.iptvplayer.data.Playlist
import com.example.iptvplayer.parser.M3uParser
import com.example.iptvplayer.parser.XmltvParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ChannelViewModel : ViewModel() {

    private val database = IPTVApplication.instance.getDatabase()
    private val prefs = IPTVApplication.instance.getPreferences()

    // Current playlist filter
    private val _currentPlaylistId = MutableStateFlow<String?>(null)
    val currentPlaylistId: Flow<String?> = _currentPlaylistId

    // Search query
    private val _searchQuery = MutableStateFlow<String>("")
    val searchQuery: Flow<String> = _searchQuery

    // Group by category
    private val _groupByCategory = MutableStateFlow<Boolean>(true)
    val groupByCategory: Flow<Boolean> = _groupByCategory

    // Sort order
    private val _sortOrder = MutableStateFlow<String>("name")
    val sortOrder: Flow<String> = _sortOrder

    // Selected group filter
    private val _selectedGroup = MutableStateFlow<String?>(null)
    val selectedGroup: Flow<String?> = _selectedGroup

    // Channels flow
    val channelsFlow: Flow<List<Channel>> = combine(
        database.playlistDao().getEnabledPlaylists(),
        _currentPlaylistId,
        _searchQuery,
        _groupByCategory,
        _sortOrder,
        _selectedGroup
    ) { playlists, playlistId, query, groupByCat, sortOrder, selectedGroup ->
        val targetPlaylistId = playlistId ?: playlists.firstOrNull()?.id
        targetPlaylistId?.let { pid ->
            if (query.isNotBlank()) {
                database.channelDao().searchChannels(query)
            } else if (selectedGroup != null) {
                database.channelDao().getChannelsByGroup(pid, selectedGroup)
            } else if (groupByCat) {
                database.channelDao().getChannelsByPlaylist(pid)
            } else {
                database.channelDao().getChannelsByPlaylist(pid)
            }
        } ?: emptyList()
    }.flatMapLatest { it }

    // Groups flow
    val groupsFlow: Flow<List<String>> = combine(
        database.playlistDao().getEnabledPlaylists(),
        _currentPlaylistId
    ) { playlists, playlistId ->
        val targetPlaylistId = playlistId ?: playlists.firstOrNull()?.id
        targetPlaylistId?.let { database.channelDao().getGroups(it) } ?: emptyList()
    }.flatMapLatest { it }

    // Favorites flow
    val favoritesFlow: Flow<List<Channel>> = database.channelDao().getFavoriteChannels()

    // Playlists flow
    val playlistsFlow: Flow<List<Playlist>> = database.playlistDao().getEnabledPlaylists()

    // Loading state
    private val _isLoading = MutableStateFlow<Boolean>(false)
    val isLoading: Flow<Boolean> = _isLoading

    // Error state
    private val _error = MutableStateFlow<String?>(null)
    val error: Flow<String?> = _error

    fun setCurrentPlaylist(playlistId: String?) {
        _currentPlaylistId.value = playlistId
        _selectedGroup.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setGroupByCategory(enabled: Boolean) {
        _groupByCategory.value = enabled
    }

    fun setSortOrder(order: String) {
        _sortOrder.value = order
    }

    fun setSelectedGroup(group: String?) {
        _selectedGroup.value = group
    }

    fun toggleFavorite(channel: Channel) {
        viewModelScope.launch {
            val updated = channel.copyWith(isFavorite = !channel.isFavorite)
            database.channelDao().updateChannel(updated)
        }
    }

    fun updatePlayStats(channel: Channel) {
        viewModelScope.launch {
            database.channelDao().updatePlayStats(channel.id, System.currentTimeMillis())
        }
    }

    suspend fun addPlaylist(name: String, url: String, epgUrl: String = "") {
        _isLoading.value = true
        _error.value = null
        try {
            val playlist = Playlist(
                id = "playlist_${System.currentTimeMillis()}",
                name = name,
                url = url,
                epgUrl = epgUrl
            )
            database.playlistDao().insertAll(listOf(playlist))
            await(refreshPlaylist(playlist))
        } catch (e: Exception) {
            _error.value = e.message
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun refreshPlaylist(playlist: Playlist) {
        _isLoading.value = true
        _error.value = null
        try {
            val parser = M3uParser()
            val result = parser.parseFromUrl(playlist)
            database.channelDao().deleteChannelsByPlaylist(playlist.id)
            database.channelDao().insertAll(result.channels)

            // Parse EPG if URL provided
            if (playlist.epgUrl.isNotBlank()) {
                val epgParser = XmltvParser()
                val epgResult = epgParser.parseFromUrl(playlist.epgUrl)
                database.epgChannelDao().deleteAll()
                database.epgChannelDao().insertAll(epgResult.channels)
                database.epgProgramDao().insertAll(epgResult.programs)
            }
        } catch (e: Exception) {
            _error.value = e.message
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun deletePlaylist(playlist: Playlist) {
        database.playlistDao().deletePlaylist(playlist)
        database.channelDao().deleteChannelsByPlaylist(playlist.id)
    }

    suspend fun refreshAllPlaylists() {
        val playlists = database.playlistDao().getEnabledPlaylists().first()
        for (playlist in playlists) {
            refreshPlaylist(playlist)
        }
    }
}
