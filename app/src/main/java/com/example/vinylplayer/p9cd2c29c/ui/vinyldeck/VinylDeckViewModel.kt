package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck

import android.app.Application
import androidx.lifecycle.ViewModel
import com.example.vinylplayer.p9cd2c29c.domain.model.DeckDataCaseSnapshot
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylDeckScreenState
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ControlPlaybackUseCase
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ManageMusicSourceUseCase
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ResolveLyricsUseCase
import com.example.vinylplayer.p9cd2c29c.platform.VinylPlaybackEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class VinylDeckViewModel(
    application: Application? = null,
    private val manageMusicSourceUseCase: ManageMusicSourceUseCase? = null,
    private val controlPlaybackUseCase: ControlPlaybackUseCase? = null,
    private val resolveLyricsUseCase: ResolveLyricsUseCase? = null,
) : ViewModel() {

    private val isTestMode = manageMusicSourceUseCase != null && controlPlaybackUseCase != null

    private val _testState: MutableStateFlow<VinylDeckUiState>? = if (isTestMode) {
        val initialSnapshot = manageMusicSourceUseCase!!.syncActiveMediaSession(0)
        MutableStateFlow(
            VinylDeckUiState(
                screenState = VinylDeckScreenState.DECK_PLAYING,
                dataCaseId = initialSnapshot.caseId,
                selectedSourceIndex = initialSnapshot.selectedSourceIndex,
                activeSourceId = initialSnapshot.activeSourceId,
                activeSourceName = initialSnapshot.activeSourceName,
                activePackageName = initialSnapshot.activePackageName,
                sourceSessionStatus = initialSnapshot.sourceSessionStatus,
                permissionGranted = initialSnapshot.permissionGranted,
                isPlaying = initialSnapshot.isPlaying,
                rpmText = initialSnapshot.rpmText,
                systemVolume = initialSnapshot.systemVolume,
                lyricChannelIndex = initialSnapshot.lyricChannelIndex,
                currentTrackIndex = initialSnapshot.currentTrackIndex,
                trackTitle = initialSnapshot.trackTitle,
                trackArtist = initialSnapshot.trackArtist,
                trackAlbum = initialSnapshot.trackAlbum,
                trackElapsed = initialSnapshot.trackElapsed,
                carAvrcpLine = initialSnapshot.carAvrcpLine,
                lyrics = initialSnapshot.lyrics,
                tracks = initialSnapshot.tracks,
            )
        )
    } else null

    // In production, bind to the persistent Application-Scoped VinylPlaybackEngine.
    // In unit tests, bind to the local test state.
    val state: StateFlow<VinylDeckUiState> =
        _testState?.asStateFlow() ?: VinylPlaybackEngine.state

    fun onEvent(event: VinylDeckEvent) {
        if (!isTestMode) {
            VinylPlaybackEngine.onEvent(event)
            return
        }

        // Test mode handler
        val mUseCase = manageMusicSourceUseCase!!
        val cUseCase = controlPlaybackUseCase!!
        val rUseCase = resolveLyricsUseCase ?: ResolveLyricsUseCase()
        val s = _testState!!

        when (event) {
            VinylDeckEvent.GoSourceLauncher -> {
                s.update { it.copy(screenState = VinylDeckScreenState.SOURCE_LAUNCHER) }
            }
            VinylDeckEvent.GoPermissionFromLauncher,
            VinylDeckEvent.GoPermissionGuide -> {
                s.update { it.copy(screenState = VinylDeckScreenState.PERMISSION_GUIDE) }
            }
            VinylDeckEvent.ReturnFromLauncher,
            VinylDeckEvent.ReturnFromPermission -> {
                s.update { it.copy(screenState = VinylDeckScreenState.DECK_PLAYING) }
            }
            VinylDeckEvent.RequestResetSessionConfirm -> {
                s.update { it.copy(showResetConfirmDialog = true) }
            }
            VinylDeckEvent.DismissResetSessionConfirm -> {
                s.update { it.copy(showResetConfirmDialog = false) }
            }
            VinylDeckEvent.ConfirmResetSession -> {
                val resetSnapshot = mUseCase.resetSessionWithConfirmation()
                s.update { current ->
                    current.copy(
                        showResetConfirmDialog = false,
                        screenState = VinylDeckScreenState.DECK_PLAYING,
                        sourceSessionStatus = "已重置会话绑定与歌词缓存 · ${resetSnapshot.sourceSessionStatus}",
                        activeSourceName = resetSnapshot.activeSourceName,
                        activeSourceId = resetSnapshot.activeSourceId,
                        isPlaying = resetSnapshot.isPlaying,
                        rpmText = resetSnapshot.rpmText,
                        trackTitle = resetSnapshot.trackTitle,
                        trackArtist = resetSnapshot.trackArtist,
                        trackAlbum = resetSnapshot.trackAlbum,
                        lyrics = resetSnapshot.lyrics,
                        tracks = resetSnapshot.tracks,
                    )
                }
            }
            VinylDeckEvent.TogglePlayPause -> {
                val (nextPlaying, rpmText) = cUseCase.togglePlayPause(s.value.isPlaying)
                s.update {
                    it.copy(
                        isPlaying = nextPlaying,
                        rpmText = rpmText,
                    )
                }
            }
            is VinylDeckEvent.AdjustSystemVolume -> {
                val newVol = cUseCase.adjustVolume(event.volumePercent)
                s.update { it.copy(systemVolume = newVol) }
            }
            VinylDeckEvent.SkipNextTrack -> {
                val result = cUseCase.skipTrack("next", s.value.currentTrackIndex)
                val activeTrack = result.currentTrack
                s.update {
                    it.copy(
                        isPlaying = result.isPlaying,
                        rpmText = result.rpmText,
                        currentTrackIndex = result.currentTrackIndex,
                        trackTitle = activeTrack.title,
                        trackArtist = activeTrack.artist,
                        trackAlbum = activeTrack.album,
                        trackElapsed = activeTrack.elapsed,
                        carAvrcpLine = activeTrack.avrcpLine,
                        lyrics = activeTrack.lyrics,
                    )
                }
            }
            VinylDeckEvent.SkipPreviousTrack -> {
                val result = cUseCase.skipTrack("previous", s.value.currentTrackIndex)
                val activeTrack = result.currentTrack
                s.update {
                    it.copy(
                        isPlaying = result.isPlaying,
                        rpmText = result.rpmText,
                        currentTrackIndex = result.currentTrackIndex,
                        trackTitle = activeTrack.title,
                        trackArtist = activeTrack.artist,
                        trackAlbum = activeTrack.album,
                        trackElapsed = activeTrack.elapsed,
                        carAvrcpLine = activeTrack.avrcpLine,
                        lyrics = activeTrack.lyrics,
                    )
                }
            }
            VinylDeckEvent.AdvanceLyricLine -> {
                val updated = rUseCase.advanceActiveLyricLine(s.value.lyrics)
                val avrcp = rUseCase.resolveAvrcpSingleLine(updated, s.value.carAvrcpLine)
                s.update {
                    it.copy(
                        lyrics = updated,
                        carAvrcpLine = avrcp,
                    )
                }
            }
            VinylDeckEvent.ToggleSpatialAudio -> {
                s.update { it.copy(isSpatialAudioEnabled = !it.isSpatialAudioEnabled) }
            }
            is VinylDeckEvent.SeekLocalPlayback -> {
                val dur = s.value.localPlaybackDurationMs
                val pos = (event.progressFraction * dur).toLong()
                s.update { it.copy(localPlaybackPositionMs = pos) }
            }
            VinylDeckEvent.CycleVisualizerStyle -> {
                val styles = VisualizerStyle.entries
                val next = styles[(s.value.visualizerStyle.ordinal + 1) % styles.size]
                s.update { it.copy(visualizerStyle = next) }
            }
            else -> {}
        }
    }

    override fun onCleared() {
        super.onCleared()
    }
}
