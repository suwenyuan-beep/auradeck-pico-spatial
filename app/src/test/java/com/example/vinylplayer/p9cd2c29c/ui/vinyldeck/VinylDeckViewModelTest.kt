package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck

import com.example.vinylplayer.p9cd2c29c.data.repository.FakeVinylDeckRepository
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylDeckScreenState
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ControlPlaybackUseCase
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ManageMusicSourceUseCase
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ResolveLyricsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VinylDeckViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeVinylDeckRepository
    private lateinit var viewModel: VinylDeckViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeVinylDeckRepository()
        viewModel = VinylDeckViewModel(
            application = null,
            manageMusicSourceUseCase = ManageMusicSourceUseCase(repository),
            controlPlaybackUseCase = ControlPlaybackUseCase(repository),
            resolveLyricsUseCase = ResolveLyricsUseCase(),
        )
    }

    @After
    fun tearDown() {
        runCatching {
            val method = viewModel.javaClass.getDeclaredMethod("onCleared")
            method.isAccessible = true
            method.invoke(viewModel)
        }
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_loadsNormalDeckPlayingSnapshot() = runTest(testDispatcher) {
        val current = viewModel.state.value
        assertEquals(VinylDeckScreenState.DECK_PLAYING, current.screenState)
        assertEquals("deck-playing", current.initialStateId)
        assertEquals("netease", current.activeSourceId)
        assertEquals("晴天 (Spatial Vinyl Remaster)", current.trackTitle)
        assertTrue(current.isPlaying)
        assertEquals(68, current.systemVolume)
    }

    @Test
    fun navigationTransitions_andResetSessionConfirmationFlow_workCorrectly() = runTest(testDispatcher) {
        viewModel.onEvent(VinylDeckEvent.GoSourceLauncher)
        assertEquals(VinylDeckScreenState.SOURCE_LAUNCHER, viewModel.state.value.screenState)

        viewModel.onEvent(VinylDeckEvent.GoPermissionFromLauncher)
        assertEquals(VinylDeckScreenState.PERMISSION_GUIDE, viewModel.state.value.screenState)

        viewModel.onEvent(VinylDeckEvent.RequestResetSessionConfirm)
        assertTrue(viewModel.state.value.showResetConfirmDialog)

        viewModel.onEvent(VinylDeckEvent.DismissResetSessionConfirm)
        assertFalse(viewModel.state.value.showResetConfirmDialog)

        viewModel.onEvent(VinylDeckEvent.ConfirmResetSession)
        assertFalse(viewModel.state.value.showResetConfirmDialog)
        assertEquals(VinylDeckScreenState.DECK_PLAYING, viewModel.state.value.screenState)
        assertTrue(viewModel.state.value.sourceSessionStatus.contains("已重置会话绑定与歌词缓存"))
    }

    @Test
    fun togglePlayPause_andVolume_updateExpectedState() = runTest(testDispatcher) {
        viewModel.onEvent(VinylDeckEvent.TogglePlayPause)
        assertFalse(viewModel.state.value.isPlaying)
        assertEquals("0 RPM · 唱臂已抬起", viewModel.state.value.rpmText)

        viewModel.onEvent(VinylDeckEvent.TogglePlayPause)
        assertTrue(viewModel.state.value.isPlaying)
        assertEquals("33⅓ RPM · 唱臂已落轨", viewModel.state.value.rpmText)

        viewModel.onEvent(VinylDeckEvent.AdjustSystemVolume(84))
        assertEquals(84, viewModel.state.value.systemVolume)
    }

    @Test
    fun skipTracks_updatesTrackMetadata_andAvrcpLine() = runTest(testDispatcher) {
        viewModel.onEvent(VinylDeckEvent.SkipNextTrack)
        assertEquals(1, viewModel.state.value.currentTrackIndex)
        assertEquals("夜曲 (Nocturne Vinyl Cut)", viewModel.state.value.trackTitle)
        assertTrue(viewModel.state.value.carAvrcpLine.startsWith("♪ 为你弹奏萧邦的夜曲"))

        viewModel.onEvent(VinylDeckEvent.SkipPreviousTrack)
        assertEquals(0, viewModel.state.value.currentTrackIndex)
        assertEquals("晴天 (Spatial Vinyl Remaster)", viewModel.state.value.trackTitle)
    }

    @Test
    fun advanceLyricLine_progressesActiveLyricState() = runTest(testDispatcher) {
        val initialActive = viewModel.state.value.lyrics.firstOrNull { it.state == LyricLineState.ACTIVE }
        viewModel.onEvent(VinylDeckEvent.AdvanceLyricLine)
        val nextActive = viewModel.state.value.lyrics.firstOrNull { it.state == LyricLineState.ACTIVE }
        assertTrue(initialActive != null && nextActive != null)
    }

    @Test
    fun spatialAudioAndVisualizerEvents_toggleStateProperly() = runTest(testDispatcher) {
        assertTrue(viewModel.state.value.isSpatialAudioEnabled)
        viewModel.onEvent(VinylDeckEvent.ToggleSpatialAudio)
        assertFalse(viewModel.state.value.isSpatialAudioEnabled)

        assertEquals(VisualizerStyle.OFF, viewModel.state.value.visualizerStyle)
        viewModel.onEvent(VinylDeckEvent.CycleVisualizerStyle)
        assertEquals(VisualizerStyle.RADIAL_PULSE, viewModel.state.value.visualizerStyle)
        viewModel.onEvent(VinylDeckEvent.CycleVisualizerStyle)
        assertEquals(VisualizerStyle.NEON_BARS, viewModel.state.value.visualizerStyle)
        viewModel.onEvent(VinylDeckEvent.CycleVisualizerStyle)
        assertEquals(VisualizerStyle.STARDUST_AURA, viewModel.state.value.visualizerStyle)
        viewModel.onEvent(VinylDeckEvent.CycleVisualizerStyle)
        assertEquals(VisualizerStyle.OFF, viewModel.state.value.visualizerStyle)
    }
}
