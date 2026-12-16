package com.example.vinylplayer.p9cd2c29c.domain.usecase

import com.example.vinylplayer.p9cd2c29c.data.repository.FakeVinylDeckRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ControlPlaybackUseCaseTest {

    private lateinit var repository: FakeVinylDeckRepository
    private lateinit var useCase: ControlPlaybackUseCase

    @Before
    fun setUp() {
        repository = FakeVinylDeckRepository()
        useCase = ControlPlaybackUseCase(repository)
    }

    @Test
    fun togglePlayPause_togglesPlayingStateAndUpdatesRpmText() {
        val (paused, pausedRpm) = useCase.togglePlayPause(currentlyPlaying = true)
        assertFalse(paused)
        assertEquals("0 RPM · 唱臂已抬起", pausedRpm)

        val (resumed, resumedRpm) = useCase.togglePlayPause(currentlyPlaying = false)
        assertTrue(resumed)
        assertEquals("33⅓ RPM · 唱臂已落轨", resumedRpm)
    }

    @Test
    fun skipTrack_wrapsAroundCatalogInBothDirections() {
        val prevFromZero = useCase.skipTrack(direction = "previous", currentTrackIndex = 0)
        assertEquals(2, prevFromZero.currentTrackIndex)
        assertEquals("Blue in Green (Studio Master)", prevFromZero.currentTrack.title)
        assertTrue(prevFromZero.isPlaying)

        val nextFromLast = useCase.skipTrack(direction = "next", currentTrackIndex = 2)
        assertEquals(0, nextFromLast.currentTrackIndex)
        assertEquals("晴天 (Spatial Vinyl Remaster)", nextFromLast.currentTrack.title)
    }

    @Test
    fun adjustVolume_clampsVolumeWithinZeroToHundred() {
        assertEquals(0, useCase.adjustVolume(-15))
        assertEquals(68, useCase.adjustVolume(68))
        assertEquals(100, useCase.adjustVolume(145))
    }
}
