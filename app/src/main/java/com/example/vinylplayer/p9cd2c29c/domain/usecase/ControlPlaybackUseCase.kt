package com.example.vinylplayer.p9cd2c29c.domain.usecase

import com.example.vinylplayer.p9cd2c29c.data.repository.VinylDeckRepository
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylTrack

data class PlaybackTransitionResult(
    val isPlaying: Boolean,
    val rpmText: String,
    val currentTrackIndex: Int,
    val currentTrack: VinylTrack,
)

class ControlPlaybackUseCase(
    private val repository: VinylDeckRepository,
) {
    fun togglePlayPause(currentlyPlaying: Boolean): Pair<Boolean, String> {
        val nextPlaying = repository.sendPlayPauseCommand(currentlyPlaying)
        return nextPlaying to formatRpmStatus(nextPlaying)
    }

    fun skipTrack(direction: String, currentTrackIndex: Int): PlaybackTransitionResult {
        val normalizedDirection = if (direction == "previous") "previous" else "next"
        val nextIndex = repository.sendSkipCommand(normalizedDirection, currentTrackIndex)
        val tracks = repository.getCatalogTracks()
        val track = if (tracks.isNotEmpty()) {
            tracks[nextIndex.coerceIn(0, tracks.lastIndex)]
        } else {
            VinylTrack(
                title = "等待后台音乐播放…",
                artist = "可点击「一键后台唤起」启动汽水音乐、网易云音乐或 QQ 音乐",
                album = "黑胶唱片机遥控助手已就绪",
                elapsed = "00:00 / 00:00",
                coverHue = "#C85A32",
                avrcpLine = "暂无车载蓝牙歌词推送",
                lyrics = emptyList(),
            )
        }
        return PlaybackTransitionResult(
            isPlaying = true,
            rpmText = formatRpmStatus(true),
            currentTrackIndex = nextIndex,
            currentTrack = track,
        )
    }

    fun adjustVolume(volumePercent: Int): Int {
        return repository.updateSystemVolumePercent(volumePercent.coerceIn(0, 100))
    }

    fun formatRpmStatus(isPlaying: Boolean): String {
        return if (isPlaying) {
            "33⅓ RPM · 唱臂已落轨"
        } else {
            "0 RPM · 唱臂已抬起"
        }
    }
}
