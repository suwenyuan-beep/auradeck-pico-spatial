package com.example.vinylplayer.p9cd2c29c.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.vinylplayer.p9cd2c29c.data.source.LocalSongItem
import java.io.File

class LocalAudioPlayer(private val context: Context) {

    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    var currentSong: LocalSongItem? = null
        private set

    val isPlaying: Boolean
        get() = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

    val audioSessionId: Int?
        get() = runCatching { mediaPlayer?.audioSessionId }.getOrNull()

    val currentPositionMs: Long
        get() = runCatching { mediaPlayer?.currentPosition?.toLong() }.getOrNull() ?: 0L

    val durationMs: Long
        get() = runCatching { mediaPlayer?.duration?.toLong() }.getOrNull() ?: (currentSong?.durationMs ?: 0L)

    fun playSong(song: LocalSongItem, onCompletion: () -> Unit) {
        stop()
        currentSong = song
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build(),
            )
            runCatching {
                if (song.filePath.isNotBlank() && File(song.filePath).exists()) {
                    setDataSource(song.filePath)
                } else {
                    setDataSource(context, song.uri)
                }
                prepare()
                start()
            }
            setOnCompletionListener {
                onCompletion()
            }
        }
    }

    fun pause() {
        runCatching { mediaPlayer?.pause() }
    }

    fun resume() {
        runCatching { mediaPlayer?.start() }
    }

    fun stop() {
        val old = mediaPlayer
        mediaPlayer = null
        runCatching {
            old?.stop()
            old?.release()
        }
    }

    fun seekTo(positionMs: Long) {
        runCatching { mediaPlayer?.seekTo(positionMs.toInt()) }
    }
}
