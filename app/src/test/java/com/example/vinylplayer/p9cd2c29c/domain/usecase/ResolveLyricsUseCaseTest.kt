package com.example.vinylplayer.p9cd2c29c.domain.usecase

import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import org.junit.Assert.assertEquals
import org.junit.Test

class ResolveLyricsUseCaseTest {

    private val useCase = ResolveLyricsUseCase()

    @Test
    fun advanceActiveLyricLine_rotatesActiveLineAndWrapsToStart() {
        val initial = listOf(
            LyricLine("01:28", "故事的小黄花 从出生那年就飘着", LyricLineState.PAST),
            LyricLine("01:35", "童年的荡秋千 随记忆一直晃到现在", LyricLineState.ACTIVE),
            LyricLine("01:42", "刮风这天 我试过握着你手", LyricLineState.UPCOMING),
        )

        val stepOne = useCase.advanceActiveLyricLine(initial)
        assertEquals(LyricLineState.PAST, stepOne[0].state)
        assertEquals(LyricLineState.PAST, stepOne[1].state)
        assertEquals(LyricLineState.ACTIVE, stepOne[2].state)

        val stepTwo = useCase.advanceActiveLyricLine(stepOne)
        assertEquals(LyricLineState.ACTIVE, stepTwo[0].state)
        assertEquals(LyricLineState.UPCOMING, stepTwo[1].state)
        assertEquals(LyricLineState.UPCOMING, stepTwo[2].state)
    }

    @Test
    fun resolveAvrcpSingleLine_combinesActiveAndNextLineOrReturnsFallback() {
        val lines = listOf(
            LyricLine("01:42", "刮风这天 我试过握着你手", LyricLineState.ACTIVE),
            LyricLine("01:49", "但偏偏 雨渐渐 大到我看你不见", LyricLineState.UPCOMING),
        )
        val combined = useCase.resolveAvrcpSingleLine(lines, "fallback")
        assertEquals("♪ 刮风这天 我试过握着你手  但偏偏 雨渐渐 大到我看你不见", combined)

        val emptyResult = useCase.resolveAvrcpSingleLine(emptyList(), "暂无车载蓝牙歌词推送")
        assertEquals("暂无车载蓝牙歌词推送", emptyResult)
    }
}
