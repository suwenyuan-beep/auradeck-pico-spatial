package com.example.vinylplayer.p9cd2c29c.data.source

import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.regex.Pattern

data class ParsedLrcLine(
    val timeMs: Long,
    val timeTag: String,
    val text: String,
)

/**
 * NetEase Web Lyric Fetcher & Local LRC parser.
 * - Fetches precise timestamped LRC lyrics directly from NetEase Cloud Music's open Web API.
 * - Parses and maps LRC lines against playback position in milliseconds.
 */
class NetEaseLyricFetcher {

    fun fetchOnlineLyrics(title: String, artist: String): List<ParsedLrcLine> {
        if (title.isBlank()) return emptyList()
        return runCatching {
            val query = if (artist.isNotBlank() && !artist.startsWith("未知")) {
                "$title $artist".trim()
            } else {
                title.trim()
            }
            val encoded = URLEncoder.encode(query, "UTF-8")
            val searchUrl = "https://music.163.com/api/search/get/web?s=$encoded&type=1&limit=1"
            val conn = (URL(searchUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val searchJsonStr = conn.inputStream.bufferedReader().use { it.readText() }
            val searchObj = JSONObject(searchJsonStr)
            val songs = searchObj.optJSONObject("result")?.optJSONArray("songs")
            if (songs == null || songs.length() == 0) return emptyList()

            val songId = songs.getJSONObject(0).optLong("id")
            if (songId <= 0) return emptyList()

            val lrcUrl = "https://music.163.com/api/song/lyric?os=pc&id=$songId&lv=-1&kv=-1&tv=-1"
            val lrcConn = (URL(lrcUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val lrcJsonStr = lrcConn.inputStream.bufferedReader().use { it.readText() }
            val lrcObj = JSONObject(lrcJsonStr)
            val lrcText = lrcObj.optJSONObject("lrc")?.optString("lyric").orEmpty()
            if (lrcText.isBlank()) return emptyList()

            val parsed = parseLrc(lrcText)
            android.util.Log.d("NetEaseLyricFetcher", "Successfully fetched ${parsed.size} online LRC lines for '$title - $artist'")
            parsed
        }.getOrElse { e ->
            android.util.Log.w("NetEaseLyricFetcher", "Failed to fetch online lyrics: ${e.message}")
            emptyList()
        }
    }

    fun parseLrc(lrcText: String): List<ParsedLrcLine> {
        val lines = lrcText.lines()
        val pattern = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[\\.:](\\d{2,3}))?\\](.*)")
        val result = mutableListOf<ParsedLrcLine>()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val matcher = pattern.matcher(trimmed)
            if (matcher.matches()) {
                val min = matcher.group(1)?.toLongOrNull() ?: 0L
                val sec = matcher.group(2)?.toLongOrNull() ?: 0L
                val fracStr = matcher.group(3) ?: "00"
                val frac = fracStr.toLongOrNull() ?: 0L
                val msFrac = when (fracStr.length) {
                    1 -> frac * 100L
                    2 -> frac * 10L
                    else -> frac
                }
                val totalMs = min * 60_000L + sec * 1_000L + msFrac
                val text = matcher.group(4)?.trim().orEmpty()
                if (text.isNotBlank() && !text.startsWith("by:") && !text.startsWith("ti:") && !text.startsWith("ar:")) {
                    val tag = String.format("%02d:%02d", min, sec)
                    result.add(ParsedLrcLine(timeMs = totalMs, timeTag = tag, text = text))
                }
            }
        }
        return result.sortedBy { it.timeMs }
    }

    /**
     * Maps parsed LRC lines into UI [LyricLine]s with current playback position.
     * Marks lines as PAST, ACTIVE, or UPCOMING.
     */
    fun resolveFullLyrics(parsedLines: List<ParsedLrcLine>, positionMs: Long): List<LyricLine> {
        if (parsedLines.isEmpty()) return emptyList()

        val activeIndex = parsedLines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)

        return parsedLines.mapIndexed { idx, line ->
            val state = when {
                idx == activeIndex -> LyricLineState.ACTIVE
                idx < activeIndex -> LyricLineState.PAST
                else -> LyricLineState.UPCOMING
            }
            LyricLine(time = line.timeTag, text = line.text, state = state)
        }
    }

    fun resolveVisibleLines(parsedLines: List<ParsedLrcLine>, positionMs: Long): List<LyricLine> {
        return resolveFullLyrics(parsedLines, positionMs)
    }
}

typealias LocalLrcParser = NetEaseLyricFetcher
