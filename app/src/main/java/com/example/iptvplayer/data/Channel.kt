package com.example.iptvplayer.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "channels")
data class Channel(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val streamUrl: String = "",
    val logo: String = "",
    val group: String = "",
    val tvgId: String = "",
    val tvgName: String = "",
    val tvgLogo: String = "",
    val tvgShift: String = "",
    val tvgCountry: String = "",
    val tvgLanguage: String = "",
    val tvgUrl: String = "",
    val radio: Boolean = false,
    val httpReferrer: String = "",
    val userAgent: String = "",
    val playlistId: String = "",
    var isFavorite: Boolean = false,
    var lastPlayed: Long = 0,
    var playCount: Int = 0
) {
    fun copyWith(
        id: String = this.id,
        name: String = this.name,
        streamUrl: String = this.streamUrl,
        logo: String = this.logo,
        group: String = this.group,
        tvgId: String = this.tvgId,
        tvgName: String = this.tvgName,
        tvgLogo: String = this.tvgLogo,
        tvgShift: String = this.tvgShift,
        tvgCountry: String = this.tvgCountry,
        tvgLanguage: String = this.tvgLanguage,
        tvgUrl: String = this.tvgUrl,
        radio: Boolean = this.radio,
        httpReferrer: String = this.httpReferrer,
        userAgent: String = this.userAgent,
        playlistId: String = this.playlistId,
        isFavorite: Boolean = this.isFavorite,
        lastPlayed: Long = this.lastPlayed,
        playCount: Int = this.playCount
    ): Channel = Channel(
        id = id,
        name = name,
        streamUrl = streamUrl,
        logo = logo,
        group = group,
        tvgId = tvgId,
        tvgName = tvgName,
        tvgLogo = tvgLogo,
        tvgShift = tvgShift,
        tvgCountry = tvgCountry,
        tvgLanguage = tvgLanguage,
        tvgUrl = tvgUrl,
        radio = radio,
        httpReferrer = httpReferrer,
        userAgent = userAgent,
        playlistId = playlistId,
        isFavorite = isFavorite,
        lastPlayed = lastPlayed,
        playCount = playCount
    )
}

@Serializable
data class Playlist(
    val id: String = "",
    val name: String = "",
    val url: String = "",
    val epgUrl: String = "",
    val lastUpdated: Long = 0,
    var isEnabled: Boolean = true
) {
    fun copyWith(
        id: String = this.id,
        name: String = this.name,
        url: String = this.url,
        epgUrl: String = this.epgUrl,
        lastUpdated: Long = this.lastUpdated,
        isEnabled: Boolean = this.isEnabled
    ): Playlist = Playlist(
        id = id,
        name = name,
        url = url,
        epgUrl = epgUrl,
        lastUpdated = lastUpdated,
        isEnabled = isEnabled
    )
}

@Serializable
data class EpgProgram(
    val channelId: String = "",
    val title: String = "",
    val description: String = "",
    val startTime: Long = 0,
    val endTime: Long = 0,
    val category: String = "",
    val icon: String = "",
    val rating: String = "",
    val episodeNum: String = ""
)

@Serializable
data class EpgChannel(
    val id: String = "",
    val displayName: String = "",
    val icon: String = "",
    val url: String = ""
)
