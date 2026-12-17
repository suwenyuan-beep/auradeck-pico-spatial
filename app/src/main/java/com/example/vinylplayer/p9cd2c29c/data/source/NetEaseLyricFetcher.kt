package com.example.vinylplayer.p9cd2c29c.data.source

import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.platform.SpatialApplication
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.regex.Pattern

data class ParsedLrcLine(
    val timeMs: Long,
    val timeTag: String,
    val text: String,
)

/**
 * NetEase Web Lyric Fetcher & Local LRC parser.
 * - Caches fetched LRC lyrics on disk so previously matched songs load instantly even if Wi-Fi is slow/offline.
 * - Retries up to 3 times on transient network timeouts and checks top 5 search candidates for valid LRC.
 */
class NetEaseLyricFetcher {

    private fun cacheFileFor(title: String, artist: String): File? {
        val ctx = SpatialApplication.instance ?: return null
        val dir = File(ctx.cacheDir, "lyrics_cache")
        if (!dir.exists()) dir.mkdirs()
        val key = "${title.trim().lowercase()}|${artist.trim().lowercase()}"
        val digest = MessageDigest.getInstance("MD5").digest(key.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return File(dir, "$hex.lrc")
    }

    private fun cleanArtist(artist: String): String {
        val a = artist.trim()
        if (a.isBlank() ||
            a.startsWith("未知") ||
            a.equals("<unknown>", ignoreCase = true) ||
            a.equals("unknown", ignoreCase = true) ||
            a.equals("unknown artist", ignoreCase = true)
        ) {
            return ""
        }
        return a
    }

    fun fetchOnlineLyrics(title: String, artist: String): List<ParsedLrcLine> {
        if (title.isBlank()) return emptyList()
        val cleanedArtist = cleanArtist(artist)

        // 1. Instant disk cache hit (zero latency, immune to Wi-Fi timeouts)
        val cacheFile = runCatching { cacheFileFor(title, cleanedArtist) }.getOrNull()
        if (cacheFile != null && cacheFile.exists() && cacheFile.length() > 12L) {
            val cached = runCatching { parseLrc(cacheFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
            if (cached.isNotEmpty()) {
                android.util.Log.d("NetEaseLyricFetcher", "Loaded ${cached.size} cached LRC lines for '$title - $cleanedArtist'")
                return cached
            }
        }

        val query = if (cleanedArtist.isNotBlank()) "$title $cleanedArtist".trim() else title.trim()

        // 2. Fetch online with up to 3 attempts (handles transient Wi-Fi/DNS timeouts)
        for (attempt in 1..3) {
            val fetchedText = runCatching {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val searchUrl = "https://music.163.com/api/search/get/web?s=$encoded&type=1&limit=5"
                val conn = (URL(searchUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    setRequestProperty("Referer", "https://music.163.com/")
                }
                val searchJsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                val searchObj = JSONObject(searchJsonStr)
                val songs = searchObj.optJSONObject("result")?.optJSONArray("songs")
                if (songs == null || songs.length() == 0) return@runCatching ""

                for (i in 0 until minOf(songs.length(), 5)) {
                    val songId = songs.getJSONObject(i).optLong("id")
                    if (songId <= 0) continue
                    val lrcUrl = "https://music.163.com/api/song/lyric?os=pc&id=$songId&lv=-1&kv=-1&tv=-1"
                    val lrcConn = (URL(lrcUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000
                        readTimeout = 8000
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                        setRequestProperty("Referer", "https://music.163.com/")
                    }
                    val lrcJsonStr = lrcConn.inputStream.bufferedReader().use { it.readText() }
                    val lrcObj = JSONObject(lrcJsonStr)
                    val lrcText = lrcObj.optJSONObject("lrc")?.optString("lyric").orEmpty()
                    if (lrcText.isNotBlank() && parseLrc(lrcText).isNotEmpty()) {
                        return@runCatching lrcText
                    }
                }
                ""
            }.getOrElse { e ->
                android.util.Log.w("NetEaseLyricFetcher", "Attempt $attempt failed for '$query': ${e.message}")
                if (attempt < 3) {
                    runCatching { Thread.sleep(650L * attempt) }
                }
                null
            }

            if (!fetchedText.isNullOrBlank()) {
                val parsed = parseLrc(fetchedText)
                if (parsed.isNotEmpty()) {
                    runCatching { cacheFile?.writeText(fetchedText, Charsets.UTF_8) }
                    android.util.Log.d("NetEaseLyricFetcher", "Fetched ${parsed.size} online LRC lines (attempt $attempt) for '$query'")
                    return parsed
                }
            } else if (fetchedText != null) {
                // Server responded cleanly with no matching lyrics — no need to keep retrying
                break
            }
        }
        return emptyList()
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
