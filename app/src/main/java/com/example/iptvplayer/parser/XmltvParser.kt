package com.example.iptvplayer.parser

import com.example.iptvplayer.data.EpgChannel
import com.example.iptvplayer.data.EpgProgram
import kotlinx.coroutines.tasks.await
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.buffer
import okio.readUtf8Line
import java.io.InputStream
import java.net.URL
import java.text.SimpleDateFormat
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler

class XmltvParser(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {

    data class ParseResult(
        val channels: List<EpgChannel>,
        val programs: List<EpgProgram>
    )

    suspend fun parseFromUrl(epgUrl: String): ParseResult {
        val request = Request.Builder()
            .url(epgUrl)
            .header("User-Agent", "IPTV Player/1.0")
            .build()

        val response = okHttpClient.newCall(request).execute()
        if (!response.isSuccessful) {
            throw Exception("HTTP ${response.code}: ${response.message}")
        }

        val inputStream = response.body?.byteStream() ?: throw Exception("Empty response")
        return parseFromStream(inputStream)
    }

    suspend fun parseFromStream(inputStream: InputStream): ParseResult {
        return kotlinx.coroutines.Dispatchers.IO.await {
            parseXml(inputStream)
        }
    }

    private fun parseXml(inputStream: InputStream): ParseResult {
        val channels = mutableListOf<EpgChannel>()
        val programs = mutableListOf<EpgProgram>()

        val factory = SAXParserFactory.newInstance()
        factory.isNamespaceAware = true
        val saxParser = factory.newSAXParser()

        val handler = object : DefaultHandler() {
            private var currentChannel: EpgChannel? = null
            private var currentProgram: MutableEpgProgram? = null
            private var currentElement = ""
            private val stringBuilder = StringBuilder()

            override fun startElement(uri: String, localName: String, qName: String, attributes: Attributes) {
                currentElement = qName
                stringBuilder.setLength(0)

                when (qName) {
                    "channel" -> {
                        val id = attributes.getValue("id")
                        if (id != null) {
                            currentChannel = EpgChannel(id = id)
                        }
                    }
                    "programme" -> {
                        val channelId = attributes.getValue("channel")
                        val start = attributes.getValue("start")
                        val stop = attributes.getValue("stop")
                        if (channelId != null && start != null && stop != null) {
                            currentProgram = MutableEpgProgram(
                                channelId = channelId,
                                startTime = parseXmltvTime(start),
                                endTime = parseXmltvTime(stop)
                            )
                        }
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                stringBuilder.append(ch, start, length)
            }

            override fun endElement(uri: String, localName: String, qName: String) {
                val content = stringBuilder.toString().trim()
                when (qName) {
                    "display-name" -> currentChannel?.let { it.displayName = content }
                    "icon" -> {
                        val src = attributes.getValue("src")
                        if (src != null) currentChannel?.let { it.icon = src }
                    }
                    "url" -> currentChannel?.let { it.url = content }
                    "title" -> currentProgram?.let { it.title = content }
                    "desc" -> currentProgram?.let { it.description = content }
                    "category" -> currentProgram?.let { it.category = content }
                    "icon" -> {
                        val src = attributes.getValue("src")
                        if (src != null) currentProgram?.let { it.icon = src }
                    }
                    "rating" -> {
                        val system = attributes.getValue("system")
                        val value = attributes.getValue("value")
                        if (value != null) currentProgram?.let { it.rating = "$system: $value" }
                    }
                    "episode-num" -> {
                        val system = attributes.getValue("system")
                        currentProgram?.let { it.episodeNum = "$system: $content" }
                    }
                    "channel" -> currentChannel?.let { channels.add(it) }
                    "programme" -> currentProgram?.let { programs.add(it.toEpgProgram()) }
                }
            }
        }

        val inputSource = InputSource(inputStream)
        inputSource.encoding = "UTF-8"
        saxParser.parse(inputSource, handler)

        return ParseResult(channels, programs)
    }

    private fun parseXmltvTime(timeStr: String): Long {
        // XMLTV format: YYYYMMDDHHMMSS +ZZZZ or YYYYMMDDHHMMSS
        try {
            val format = if (timeStr.length >= 15 && timeStr[14] != ' ') {
                SimpleDateFormat("yyyyMMddHHmmss Z")
            } else {
                SimpleDateFormat("yyyyMMddHHmmss")
            }
            format.timeZone = java.util.TimeZone.getTimeZone("UTC")
            return format.parse(timeStr.trim())?.time ?: 0
        } catch (e: Exception) {
            return 0
        }
    }

    private data class MutableEpgProgram(
        val channelId: String,
        val startTime: Long,
        val endTime: Long,
        var title: String = "",
        var description: String = "",
        var category: String = "",
        var icon: String = "",
        var rating: String = "",
        var episodeNum: String = ""
    ) {
        fun toEpgProgram(): EpgProgram = EpgProgram(
            channelId = channelId,
            title = title,
            description = description,
            startTime = startTime,
            endTime = endTime,
            category = category,
            icon = icon,
            rating = rating,
            episodeNum = episodeNum
        )
    }
}
