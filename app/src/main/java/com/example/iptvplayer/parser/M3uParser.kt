package com.example.iptvplayer.parser

import com.example.iptvplayer.data.Channel
import com.example.iptvplayer.data.Playlist
import kotlinx.coroutines.tasks.await
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.buffer
import okio.readUtf8Line
import java.net.URL
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

class M3uParser(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {

    private val extInfPattern = Pattern.compile(
        """#EXTINF:(-?\d+)\s*(?:(.+?))?\s*,\s*(.+)""",
        Pattern.DOTALL
    )

    private val attributePattern = Pattern.compile(
        """(\w+)="([^"]*)""""
    )

    data class ParseResult(
        val channels: List<Channel>,
        val playlistName: String?
    )

    suspend fun parseFromUrl(playlist: Playlist): ParseResult {
        val request = Request.Builder()
            .url(playlist.url)
            .header("User-Agent", "IPTV Player/1.0")
            .build()

        val response = okHttpClient.newCall(request).execute()
        if (!response.isSuccessful) {
            throw Exception("HTTP ${response.code}: ${response.message}")
        }

        val source = response.body?.source()?.buffer() ?: throw Exception("Empty response")
        return parseSource(source, playlist.id)
    }

    suspend fun parseFromContent(content: String, playlistId: String): ParseResult {
        val source = okio.Buffer().writeUtf8(content).buffer()
        return parseSource(source, playlistId)
    }

    private fun parseSource(source: okio.BufferedSource, playlistId: String): ParseResult {
        val channels = mutableListOf<Channel>()
        var currentExtInf: ExtInfData? = null
        var playlistName: String? = null
        var lineNumber = 0

        while (true) {
            val line = source.readUtf8Line() ?: break
            lineNumber++

            if (lineNumber == 1 && line.startsWith("#EXTM3U")) {
                continue
            }

            if (line.startsWith("#EXTINF:")) {
                currentExtInf = parseExtInf(line)
            } else if (line.startsWith("#EXTGRP:")) {
                currentExtInf?.let { it.group = line.substringAfter("#EXTGRP:").trim() }
            } else if (line.startsWith("#EXTVLCOPT:")) {
                // VLC options, ignore for now
            } else if (line.startsWith("#EXTALB:")) {
                // Album art, ignore
            } else if (line.startsWith("#EXTM3U")) {
                // Skip additional EXTM3U lines
            } else if (!line.startsWith("#") && line.isNotBlank()) {
                // This is a stream URL
                val url = line.trim()
                if (url.isNotEmpty()) {
                    val extInf = currentExtInf ?: ExtInfData()
                    val channel = createChannel(extInf, url, playlistId)
                    channels.add(channel)
                    currentExtInf = null
                }
            } else if (line.startsWith("#PLAYLIST:")) {
                playlistName = line.substringAfter("#PLAYLIST:").trim()
            }
        }

        return ParseResult(channels, playlistName)
    }

    private fun parseExtInf(line: String): ExtInfData {
        val matcher = extInfPattern.matcher(line)
        val data = ExtInfData()

        if (matcher.matches()) {
            // duration = matcher.group(1) - not used
            val attributes = matcher.group(2) ?: ""
            val name = matcher.group(3)?.trim() ?: ""

            data.name = name
            parseAttributes(attributes, data)
        } else {
            // Fallback: just get the name after comma
            val commaIndex = line.lastIndexOf(',')
            if (commaIndex >= 0) {
                data.name = line.substring(commaIndex + 1).trim()
            }
            val attributes = line.substring("#EXTINF:".length, commaIndex)
            parseAttributes(attributes, data)
        }

        return data
    }

    private fun parseAttributes(attributes: String, data: ExtInfData) {
        val matcher = attributePattern.matcher(attributes)
        while (matcher.find()) {
            val key = matcher.group(1).lowercase()
            val value = matcher.group(2)
            when (key) {
                "tvg-id" -> data.tvgId = value
                "tvg-name" -> data.tvgName = value
                "tvg-logo" -> data.tvgLogo = value
                "tvg-shift" -> data.tvgShift = value
                "tvg-country" -> data.tvgCountry = value
                "tvg-language" -> data.tvgLanguage = value
                "tvg-url" -> data.tvgUrl = value
                "group-title" -> data.group = value
                "radio" -> data.radio = value.toBoolean()
                "http-referrer" -> data.httpReferrer = value
                "user-agent" -> data.userAgent = value
            }
        }
    }

    private fun createChannel(extInf: ExtInfData, url: String, playlistId: String): Channel {
        val displayName = if (extInf.tvgName.isNotBlank()) extInf.tvgName else extInf.name
        val logo = if (extInf.tvgLogo.isNotBlank()) extInf.tvgLogo else extInf.logo
        val group = if (extInf.group.isNotBlank()) extInf.group else "General"

        // Generate unique ID
        val id = if (extInf.tvgId.isNotBlank()) {
            extInf.tvgId
        } else {
            "${playlistId}_${displayName.hashCode().toString(36)}_${url.hashCode().toString(36)}"
        }

        return Channel(
            id = id,
            name = displayName,
            streamUrl = url,
            logo = logo,
            group = group,
            tvgId = extInf.tvgId,
            tvgName = extInf.tvgName,
            tvgLogo = extInf.tvgLogo,
            tvgShift = extInf.tvgShift,
            tvgCountry = extInf.tvgCountry,
            tvgLanguage = extInf.tvgLanguage,
            tvgUrl = extInf.tvgUrl,
            radio = extInf.radio,
            httpReferrer = extInf.httpReferrer,
            userAgent = extInf.userAgent,
            playlistId = playlistId
        )
    }

    private class ExtInfData {
        var name: String = ""
        var tvgId: String = ""
        var tvgName: String = ""
        var tvgLogo: String = ""
        var tvgShift: String = ""
        var tvgCountry: String = ""
        var tvgLanguage: String = ""
        var tvgUrl: String = ""
        var group: String = ""
        var radio: Boolean = false
        var httpReferrer: String = ""
        var userAgent: String = ""
        var logo: String = ""
    }
}
