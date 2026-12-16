package com.example.vinylplayer.p9cd2c29c.domain.usecase

import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState

class ResolveLyricsUseCase {

    fun selectChannel(channelIndex: Int): Int {
        return channelIndex.coerceIn(0, 1)
    }

    fun advanceActiveLyricLine(lines: List<LyricLine>): List<LyricLine> {
        if (lines.isEmpty()) return emptyList()
        val currentActiveIndex = lines.indexOfFirst { it.state == LyricLineState.ACTIVE }
            .let { if (it < 0) 0 else it }
        val nextActiveIndex = (currentActiveIndex + 1) % lines.size
        return lines.mapIndexed { index, line ->
            val state = when {
                index < nextActiveIndex -> LyricLineState.PAST
                index == nextActiveIndex -> LyricLineState.ACTIVE
                else -> LyricLineState.UPCOMING
            }
            line.copy(state = state)
        }
    }

    fun resolveAvrcpSingleLine(lines: List<LyricLine>, fallbackAvrcpLine: String): String {
        val active = lines.firstOrNull { it.state == LyricLineState.ACTIVE }
        val next = lines.getOrNull(lines.indexOfFirst { it.state == LyricLineState.ACTIVE } + 1)
        if (active == null) return fallbackAvrcpLine
        return if (next != null) {
            "♪ ${active.text}  ${next.text}"
        } else {
            "♪ ${active.text}"
        }
    }
}
