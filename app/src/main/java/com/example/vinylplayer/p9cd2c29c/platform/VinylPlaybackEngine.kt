package com.example.vinylplayer.p9cd2c29c.platform

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.example.vinylplayer.p9cd2c29c.data.repository.AndroidMediaSessionRepository
import com.example.vinylplayer.p9cd2c29c.data.repository.VinylDeckRepository
import com.example.vinylplayer.p9cd2c29c.data.source.LocalMusicScanner
import com.example.vinylplayer.p9cd2c29c.domain.model.DeckDataCaseSnapshot
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLine
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylDeckScreenState
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ControlPlaybackUseCase
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ManageMusicSourceUseCase
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ResolveLyricsUseCase
import com.example.vinylplayer.p9cd2c29c.platform.LocalAudioPlayer
import com.example.vinylplayer.p9cd2c29c.platform.MusicVisualizerEngine
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.LyricColorTheme
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VinylDeckEvent
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VinylDeckUiState
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VisualizerStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Application-Level Playback & Lyric Synchronization Engine:
 * - Scoped to the entire Application process (NEVER cancelled when secondary windows close).
 * - Manages continuous 750ms ticker for elapsed time, line-by-line lyric advancement, and media sync.
 * - Stores user preferences (desktop lyrics enabled, visual model, color theme) via SharedPreferences.
 */
object VinylPlaybackEngine {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val prefs: SharedPreferences by lazy {
        val app = SpatialApplication.instance ?: throw IllegalStateException("App not initialized")
        app.getSharedPreferences("vinyl_player_prefs", Context.MODE_PRIVATE)
    }

    val repository: VinylDeckRepository by lazy {
        AndroidMediaSessionRepository(appContext = SpatialApplication.instance)
    }

    val manageMusicSourceUseCase = ManageMusicSourceUseCase(repository)
    val controlPlaybackUseCase = ControlPlaybackUseCase(repository)
    val resolveLyricsUseCase = ResolveLyricsUseCase()

    private val visualizerEngine by lazy { MusicVisualizerEngine(SpatialApplication.instance) }
    val visualizerFrame: StateFlow<VisualizerFrame> get() = visualizerEngine.frame
    private val localPlayer: LocalAudioPlayer? by lazy {
        SpatialApplication.instance?.let { LocalAudioPlayer(it) }
    }
    private val localScanner: LocalMusicScanner? by lazy {
        SpatialApplication.instance?.let { LocalMusicScanner(it) }
    }
    private var tonearmCueJob: kotlinx.coroutines.Job? = null

    private val _state = MutableStateFlow(createInitialState())
    val state: StateFlow<VinylDeckUiState> = _state.asStateFlow()

    private var localParsedLyrics: List<com.example.vinylplayer.p9cd2c29c.data.source.ParsedLrcLine> = emptyList()
    private val lyricFetcher = com.example.vinylplayer.p9cd2c29c.data.source.NetEaseLyricFetcher()

    private fun createInitialState(): VinylDeckUiState {
        val initialSnapshot = manageMusicSourceUseCase.syncActiveMediaSession(0)
        val scanResult = repository.inspectInstalledMusicApps()
        val desktopLyricPref = runCatching {
            prefs.getBoolean("desktop_lyric_enabled", true)
        }.getOrDefault(true)
        val isIdle = initialSnapshot.tracks.isEmpty() || initialSnapshot.trackTitle == "无歌曲"
        return VinylDeckUiState(
            screenState = VinylDeckScreenState.DECK_PLAYING,
            dataCaseId = initialSnapshot.caseId,
            selectedSourceIndex = initialSnapshot.selectedSourceIndex,
            activeSourceId = initialSnapshot.activeSourceId,
            activeSourceName = initialSnapshot.activeSourceName,
            activePackageName = initialSnapshot.activePackageName,
            sourceSessionStatus = initialSnapshot.sourceSessionStatus,
            permissionGranted = initialSnapshot.permissionGranted,
            isPlaying = if (isIdle) false else initialSnapshot.isPlaying,
            rpmText = if (isIdle) "0 RPM · 唱臂未落轨" else initialSnapshot.rpmText,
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
            installedPlayers = scanResult.candidates,
            installedOnlyMode = scanResult.installedOnlyMode,
            defaultFallbackPackage = scanResult.defaultFallbackPackage,
            showDesktop3DLyric = desktopLyricPref,
            showFloatingLyrics = false, // All floating lyrics hidden by default
        )
    }

    fun initEngine(app: Application) {
        // Read persisted desktop lyric toggle preference (default: true)
        val desktopLyricPref = prefs.getBoolean("desktop_lyric_enabled", true)
        _state.update { it.copy(showDesktop3DLyric = desktopLyricPref) }

        // Initial scan of local music
        rescanLocalMusic()

        // Notification listener update callback
        manageMusicSourceUseCase.setOnSessionChangedListener {
            appScope.launch {
                val snapshot = manageMusicSourceUseCase.syncActiveMediaSession(_state.value.selectedSourceIndex)
                applySnapshot(snapshot, _state.value.screenState)
            }
        }

        // Ticker loop on application scope: CANNOT be killed by closing any window!
        appScope.launch {
            while (true) {
                runCatching {
                    val isPlaying = _state.value.isPlaying
                    if (isPlaying) {
                        delay(750L)
                        if (_state.value.isLocalSource) {
                            updateLocalPlaybackProgress()
                        } else {
                            val snapshot = manageMusicSourceUseCase.syncActiveMediaSession(_state.value.selectedSourceIndex)
                            applySnapshot(snapshot, _state.value.screenState)
                        }
                    } else {
                        delay(1500L)
                        if (!_state.value.isLocalSource) {
                            val snapshot = manageMusicSourceUseCase.syncActiveMediaSession(_state.value.selectedSourceIndex)
                            applySnapshot(snapshot, _state.value.screenState)
                        }
                    }
                }
            }
        }

        // Visualizer engine
        visualizerEngine.start(
            scope = appScope,
            isPlayingProvider = { _state.value.isPlaying },
            audioSessionIdProvider = { localPlayer?.audioSessionId },
            isLocalSourceProvider = { _state.value.isLocalSource },
        )

        appScope.launch {
            visualizerEngine.frame.collect { frame ->
                _state.update {
                    it.copy(
                        visualizerSpectrum = frame.spectrum,
                        visualizerBeatPulse = frame.beatPulse,
                        visualizerBass = frame.bass,
                        visualizerMid = frame.mid,
                        visualizerHigh = frame.high,
                        isRealFftActive = frame.isRealFft,
                    )
                }
            }
        }
        val savedCoachmark = prefs.getBoolean("has_seen_coachmark", false)
        val savedSoundfieldId = prefs.getString("spatial_soundfield_mode", null)
        val savedSoundfield = com.example.vinylplayer.p9cd2c29c.domain.model.SpatialSoundfieldMode.entries
            .firstOrNull { it.id == savedSoundfieldId }
            ?: com.example.vinylplayer.p9cd2c29c.domain.model.SpatialSoundfieldMode.ROOM_SURROUND
        val savedLyricModeId = prefs.getString("desktop_lyric_mode", null)
        val savedLyricMode = com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.DesktopLyricMode.entries
            .firstOrNull { it.id == savedLyricModeId }
            ?: com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.DesktopLyricMode.PURE_3D
        val savedModelId = prefs.getString("selected_visual_model", null)
        val savedVisualModel = com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel.entries
            .firstOrNull { it.id == savedModelId }
            ?: com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel.YAMAHA_TT300_DECK
        val savedFavorites = prefs.getStringSet("favorite_song_paths", emptySet())?.toSet() ?: emptySet()
        _state.update {
            it.copy(
                hasSeenCoachmark = savedCoachmark,
                spatialSoundfieldMode = savedSoundfield,
                desktopLyricMode = savedLyricMode,
                selectedVisualModel = savedVisualModel,
                favoriteSongPaths = savedFavorites,
                permissionGranted = repository.checkNotificationListenerAccess(),
            )
        }
        // Observe live NotificationListenerService connection changes so side-by-side PICO Settings toggles update UI immediately
        appScope.launch {
            MusicNotificationListenerService.isConnected.collect { connected ->
                val granted = connected || repository.checkNotificationListenerAccess()
                _state.update { cur ->
                    if (cur.permissionGranted != granted) cur.copy(permissionGranted = granted) else cur
                }
            }
        }
    }

    fun refreshNotificationPermission() {
        val granted = repository.checkNotificationListenerAccess()
        _state.update { cur ->
            if (cur.permissionGranted != granted) cur.copy(permissionGranted = granted) else cur
        }
    }

    fun setTurntableWindowOpen(open: Boolean) {
        _state.update { it.copy(isTurntableWindowOpen = open) }
    }

    fun setMainHubWindowOpen(open: Boolean) {
        _state.update { it.copy(isMainHubWindowOpen = open) }
    }

    fun setLocalPlaylistWindowOpen(open: Boolean) {
        _state.update { it.copy(isLocalPlaylistWindowOpen = open) }
    }

    fun setImmersiveStageOpen(open: Boolean) {
        _state.update { it.copy(isImmersiveStageOpen = open) }
    }

    fun isDesktopLyricEnabled(): Boolean {
        return prefs.getBoolean("desktop_lyric_enabled", true)
    }

    fun setDesktopLyricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("desktop_lyric_enabled", enabled).apply()
        _state.update { it.copy(showDesktop3DLyric = enabled) }
    }

    fun toggleDesktopLyric(): Boolean {
        val next = !_state.value.showDesktop3DLyric
        setDesktopLyricEnabled(next)
        return next
    }

    fun onEvent(event: VinylDeckEvent) {
        when (event) {
            VinylDeckEvent.ToggleDesktop3DLyric -> {
                toggleDesktopLyric()
            }
            VinylDeckEvent.ToggleShuffleMode -> {
                _state.update { it.copy(isShuffleMode = !it.isShuffleMode) }
            }
            VinylDeckEvent.TogglePlayPause -> {
                if (_state.value.isTonearmCueing) {
                    tonearmCueJob?.cancel()
                    _state.update {
                        it.copy(
                            isTonearmCueing = false,
                            isPlaying = false,
                            rpmText = "0 RPM · 唱臂已归位",
                        )
                    }
                    return
                }
                if (_state.value.isLocalSource) {
                    val player = localPlayer ?: return
                    if (player.isPlaying) {
                        tonearmCueJob?.cancel()
                        player.pause()
                        _state.update {
                            it.copy(
                                isTonearmCueing = false,
                                isPlaying = false,
                                rpmText = "0 RPM · 唱臂已暂停",
                            )
                        }
                    } else {
                        val songToPlay = _state.value.currentLocalSong ?: _state.value.localSongs.firstOrNull()
                        runWithTonearmCueDelay {
                            if (songToPlay != null && player.currentPositionMs == 0L) {
                                playLocalSong(songToPlay)
                            } else {
                                player.resume()
                                _state.update {
                                    it.copy(
                                        isPlaying = true,
                                        rpmText = "33⅓ RPM · 唱臂落轨中",
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val snapshot = manageMusicSourceUseCase.syncActiveMediaSession(_state.value.selectedSourceIndex)
                    if (snapshot.trackTitle != "无歌曲" && snapshot.tracks.isNotEmpty()) {
                        if (_state.value.isPlaying) {
                            tonearmCueJob?.cancel()
                            val (nextPlaying, rpmStatus) = controlPlaybackUseCase.togglePlayPause(true)
                            applySnapshot(snapshot, _state.value.screenState)
                            _state.update {
                                it.copy(
                                    isTonearmCueing = false,
                                    isPlaying = nextPlaying,
                                    rpmText = rpmStatus,
                                )
                            }
                        } else {
                            runWithTonearmCueDelay {
                                val (nextPlaying, rpmStatus) = controlPlaybackUseCase.togglePlayPause(false)
                                applySnapshot(snapshot, _state.value.screenState)
                                _state.update {
                                    it.copy(
                                        isPlaying = nextPlaying,
                                        rpmText = rpmStatus,
                                    )
                                }
                            }
                        }
                    } else if (_state.value.localSongs.isNotEmpty()) {
                        val firstSong = _state.value.currentLocalSong ?: _state.value.localSongs.first()
                        runWithTonearmCueDelay {
                            playLocalSong(firstSong)
                        }
                    } else {
                        _state.update {
                            it.copy(
                                isTonearmCueing = false,
                                isPlaying = false,
                                rpmText = "0 RPM · 唱臂未落轨",
                                trackTitle = "无歌曲",
                                trackArtist = "未播放",
                            )
                        }
                    }
                }
            }
            VinylDeckEvent.SkipPreviousTrack -> {
                if (_state.value.isLocalSource) {
                    skipLocalSong(-1)
                } else {
                    val snapshot = manageMusicSourceUseCase.syncActiveMediaSession(_state.value.selectedSourceIndex)
                    if (snapshot.trackTitle != "无歌曲" && snapshot.tracks.isNotEmpty()) {
                        val transition = controlPlaybackUseCase.skipTrack("previous", _state.value.currentTrackIndex)
                        applySnapshot(snapshot, _state.value.screenState)
                        _state.update { it.copy(currentTrackIndex = transition.currentTrackIndex) }
                    } else if (_state.value.localSongs.isNotEmpty()) {
                        skipLocalSong(-1)
                    }
                }
            }
            VinylDeckEvent.SkipNextTrack -> {
                if (_state.value.isLocalSource) {
                    skipLocalSong(1)
                } else {
                    val snapshot = manageMusicSourceUseCase.syncActiveMediaSession(_state.value.selectedSourceIndex)
                    if (snapshot.trackTitle != "无歌曲" && snapshot.tracks.isNotEmpty()) {
                        val transition = controlPlaybackUseCase.skipTrack("next", _state.value.currentTrackIndex)
                        applySnapshot(snapshot, _state.value.screenState)
                        _state.update { it.copy(currentTrackIndex = transition.currentTrackIndex) }
                    } else if (_state.value.localSongs.isNotEmpty()) {
                        skipLocalSong(1)
                    }
                }
            }
            is VinylDeckEvent.AdjustSystemVolume -> {
                val nextVolume = controlPlaybackUseCase.adjustVolume(event.volumePercent)
                _state.update { it.copy(systemVolume = nextVolume) }
            }
            VinylDeckEvent.ToggleSpatialAudio -> {
                _state.update { it.copy(isSpatialAudioEnabled = !it.isSpatialAudioEnabled) }
            }
            is VinylDeckEvent.SetSpatialSoundfieldMode -> {
                prefs.edit().putString("spatial_soundfield_mode", event.mode.id).apply()
                _state.update { it.copy(spatialSoundfieldMode = event.mode, isSpatialAudioEnabled = true) }
            }
            VinylDeckEvent.DismissCoachmark -> {
                prefs.edit().putBoolean("has_seen_coachmark", true).apply()
                _state.update { it.copy(hasSeenCoachmark = true) }
            }
            VinylDeckEvent.CycleVisualizerStyle -> {
                val all = VisualizerStyle.entries
                val nextIdx = (all.indexOf(_state.value.visualizerStyle) + 1) % all.size
                _state.update { it.copy(visualizerStyle = all[nextIdx]) }
            }
            is VinylDeckEvent.SetVisualizerStyle -> {
                _state.update { it.copy(visualizerStyle = event.style) }
            }
            is VinylDeckEvent.SetLyricColorTheme -> {
                _state.update { it.copy(selectedLyricColorTheme = event.theme) }
            }
            is VinylDeckEvent.SetDesktopLyricMode -> {
                prefs.edit().putString("desktop_lyric_mode", event.mode.id).apply()
                _state.update { it.copy(desktopLyricMode = event.mode) }
            }
            VinylDeckEvent.CycleDesktopLyricMode -> {
                val all = com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.DesktopLyricMode.entries
                val next = all[(all.indexOf(_state.value.desktopLyricMode) + 1) % all.size]
                prefs.edit().putString("desktop_lyric_mode", next.id).apply()
                _state.update { it.copy(desktopLyricMode = next) }
            }
            VinylDeckEvent.ToggleCoverSyncAura -> {
                _state.update { it.copy(coverSyncAura = !it.coverSyncAura) }
            }
            is VinylDeckEvent.SwitchVisualModel -> {
                prefs.edit().putString("selected_visual_model", event.model.id).apply()
                _state.update { it.copy(selectedVisualModel = event.model, showPlayerGallery = false) }
            }
            VinylDeckEvent.TogglePlayerGallery -> {
                _state.update { it.copy(showPlayerGallery = !it.showPlayerGallery) }
            }
            VinylDeckEvent.OpenPlayerGallery -> {
                _state.update { it.copy(showPlayerGallery = true) }
            }
            VinylDeckEvent.ClosePlayerGallery -> {
                _state.update { it.copy(showPlayerGallery = false) }
            }
            VinylDeckEvent.RescanLocalMusic -> {
                rescanLocalMusic()
            }
            is VinylDeckEvent.SeekLocalPlayback -> {
                val player = localPlayer ?: return
                val dur = player.durationMs
                if (dur > 0) {
                    val targetMs = (event.progressFraction.coerceIn(0f, 1f) * dur).toLong()
                    player.seekTo(targetMs)
                    updateLocalPlaybackProgress()
                }
            }
            is VinylDeckEvent.PlayLocalSong -> {
                if (!_state.value.isPlaying && needsTonearmCueDelay()) {
                    runWithTonearmCueDelay {
                        playLocalSong(event.song, event.queue)
                    }
                } else {
                    tonearmCueJob?.cancel()
                    _state.update { it.copy(isTonearmCueing = false) }
                    playLocalSong(event.song, event.queue)
                }
            }
            is VinylDeckEvent.ToggleFavoriteSong -> {
                val next = _state.value.favoriteSongPaths.toMutableSet().apply {
                    if (!add(event.filePath)) remove(event.filePath)
                }.toSet()
                prefs.edit().putStringSet("favorite_song_paths", next).apply()
                _state.update { it.copy(favoriteSongPaths = next) }
            }
            is VinylDeckEvent.SwitchMusicSource -> {
                val sourceSpec = manageMusicSourceUseCase.switchMusicSource(event.sourceIndex)
                val snapshot = manageMusicSourceUseCase.syncActiveMediaSession(sourceSpec.sourceIndex)
                applySnapshot(snapshot, _state.value.screenState)
                _state.update {
                    it.copy(
                        selectedSourceIndex = sourceSpec.sourceIndex,
                        activeSourceId = sourceSpec.sourceId,
                        activeSourceName = sourceSpec.displayName,
                        activePackageName = sourceSpec.packageName,
                        isLocalSource = false,
                    )
                }
            }
            VinylDeckEvent.LaunchBackgroundSource -> {
                val result = manageMusicSourceUseCase.launchAndBindSource(
                    _state.value.activePackageName,
                    _state.value.selectedSourceIndex,
                )
                val snapshot = manageMusicSourceUseCase.syncActiveMediaSession(result.selectedSourceIndex)
                applySnapshot(snapshot, _state.value.screenState)
            }
            VinylDeckEvent.LaunchNeteaseApp -> {
                manageMusicSourceUseCase.launchAndBindSource("com.netease.cloudmusic", 0)
            }
            VinylDeckEvent.LaunchQqMusicApp -> {
                manageMusicSourceUseCase.launchAndBindSource("com.tencent.qqmusic", 1)
            }
            VinylDeckEvent.LaunchSodaMusicApp -> {
                manageMusicSourceUseCase.launchAndBindSource("com.luna.music", 2)
            }
            is VinylDeckEvent.LaunchCustomPackage -> {
                manageMusicSourceUseCase.launchAndBindSource(event.packageName, _state.value.selectedSourceIndex)
            }
            VinylDeckEvent.GoSourceLauncher -> {
                val scanResult = manageMusicSourceUseCase.inspectInstalledMusicApps()
                _state.update {
                    it.copy(
                        screenState = VinylDeckScreenState.SOURCE_LAUNCHER,
                        installedOnlyMode = scanResult.installedOnlyMode,
                        defaultFallbackPackage = scanResult.defaultFallbackPackage,
                        installedPlayers = scanResult.candidates,
                        sourceSessionStatus = scanResult.statusSummary,
                    )
                }
            }
            VinylDeckEvent.ReturnFromLauncher -> {
                _state.update { it.copy(screenState = VinylDeckScreenState.DECK_PLAYING) }
            }
            VinylDeckEvent.GoPermissionGuide,
            VinylDeckEvent.GoPermissionFromLauncher -> {
                _state.update { it.copy(screenState = VinylDeckScreenState.PERMISSION_GUIDE) }
            }
            VinylDeckEvent.GrantNotificationAccess -> {
                manageMusicSourceUseCase.grantNotificationAccess()
            }
            VinylDeckEvent.ReturnFromPermission -> {
                _state.update { it.copy(screenState = VinylDeckScreenState.DECK_PLAYING) }
            }
            VinylDeckEvent.RequestResetSessionConfirm -> {
                _state.update { it.copy(showResetConfirmDialog = true) }
            }
            VinylDeckEvent.DismissResetSessionConfirm -> {
                _state.update { it.copy(showResetConfirmDialog = false) }
            }
            VinylDeckEvent.ConfirmResetSession -> {
                val resetSnapshot = manageMusicSourceUseCase.resetSessionWithConfirmation()
                applySnapshot(resetSnapshot, VinylDeckScreenState.DECK_PLAYING)
            }
            VinylDeckEvent.AdvanceLyricLine -> {
                val updated = resolveLyricsUseCase.advanceActiveLyricLine(_state.value.lyrics)
                val avrcp = resolveLyricsUseCase.resolveAvrcpSingleLine(updated, _state.value.carAvrcpLine)
                _state.update {
                    it.copy(
                        lyrics = updated,
                        carAvrcpLine = avrcp,
                    )
                }
            }
            else -> {}
        }
    }

    private fun needsTonearmCueDelay(): Boolean {
        val st = _state.value
        if (!st.isTurntableWindowOpen) return false
        return st.selectedVisualModel == com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel.YAMAHA_TT300_DECK ||
            st.selectedVisualModel == com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel.CLASSIC_VINYL ||
            st.selectedVisualModel == com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel.FLOATING_AURA_VINYL
    }

    private fun runWithTonearmCueDelay(startAction: () -> Unit) {
        tonearmCueJob?.cancel()
        if (!needsTonearmCueDelay() || _state.value.isPlaying) {
            _state.update { it.copy(isTonearmCueing = false) }
            startAction()
            return
        }
        _state.update {
            it.copy(
                isTonearmCueing = true,
                rpmText = "唱臂正在落针...",
            )
        }
        tonearmCueJob = appScope.launch {
            delay(650L)
            _state.update { it.copy(isTonearmCueing = false) }
            startAction()
        }
    }

    private fun playLocalSong(
        song: com.example.vinylplayer.p9cd2c29c.data.source.LocalSongItem,
        queue: List<com.example.vinylplayer.p9cd2c29c.data.source.LocalSongItem>? = null,
    ) {
        val player = localPlayer ?: return
        // Auto-pause any active external music player and claim AudioFocus before starting local playback
        if (!_state.value.isLocalSource && _state.value.isPlaying) {
            runCatching { controlPlaybackUseCase.togglePlayPause(true) }
        }
        runCatching {
            val am = SpatialApplication.instance?.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
            @Suppress("DEPRECATION")
            am?.requestAudioFocus(null, android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.AUDIOFOCUS_GAIN)
        }
        player.playSong(song) {
            skipLocalSong(1)
        }
        // Rebind hardware FFT visualizer to the newly created MediaPlayer audioSessionId
        visualizerEngine.start(
            scope = appScope,
            isPlayingProvider = { _state.value.isPlaying },
            audioSessionIdProvider = { localPlayer?.audioSessionId },
            isLocalSourceProvider = { _state.value.isLocalSource },
        )

        localParsedLyrics = emptyList()
        if (song.hasLrc && !song.lrcPath.isNullOrBlank()) {
            runCatching {
                val text = File(song.lrcPath).readText(Charsets.UTF_8)
                localParsedLyrics = lyricFetcher.parseLrc(text)
            }
        }

        val durSec = (song.durationMs / 1000).toInt()
        val durText = if (durSec > 0) String.format("%02d:%02d", durSec / 60, durSec % 60) else "--:--"
        val coverBytes = song.coverBytes ?: song.coverPath?.let { path ->
            runCatching { File(path).readBytes() }.getOrNull()
        } ?: runCatching {
            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(song.filePath)
            val pic = retriever.embeddedPicture
            retriever.release()
            pic
        }.getOrNull()

        val initialLyrics = if (localParsedLyrics.isNotEmpty()) {
            lyricFetcher.resolveVisibleLines(localParsedLyrics, 0L)
        } else {
            emptyList()
        }

        _state.update {
            val nextQueue = when {
                queue != null -> queue
                it.activeLocalQueue.isNotEmpty() -> it.activeLocalQueue
                else -> it.localSongs
            }
            it.copy(
                isLocalSource = true,
                activeLocalQueue = nextQueue,
                currentLocalSong = song,
                isPlaying = true,
                rpmText = "33⅓ RPM · 本地无损播放中",
                trackTitle = song.title,
                trackArtist = song.artist,
                trackAlbum = song.album,
                trackElapsed = "00:00 / $durText",
                localPlaybackPositionMs = 0L,
                localPlaybackDurationMs = song.durationMs,
                activeSourceName = "本地文件夹音乐 (/sdcard/Music)",
                sourceSessionStatus = "正在播放本地文件: ${song.filePath.substringAfterLast('/')}",
                coverHue = "#FF9500",
                customCoverBytes = coverBytes,
                carAvrcpLine = "",
                lyrics = initialLyrics,
            )
        }

        // Launch online/cached lyric lookup AFTER currentLocalSong is committed to avoid race condition
        if (localParsedLyrics.isEmpty()) {
            appScope.launch(Dispatchers.IO) {
                val onlineLines = lyricFetcher.fetchOnlineLyrics(song.title, song.artist)
                if (onlineLines.isNotEmpty() && _state.value.currentLocalSong?.filePath == song.filePath) {
                    localParsedLyrics = onlineLines
                    val posMs = localPlayer?.currentPositionMs ?: 0L
                    val resolved = lyricFetcher.resolveVisibleLines(onlineLines, posMs)
                    _state.update { cur ->
                        if (cur.currentLocalSong?.filePath == song.filePath) {
                            cur.copy(lyrics = resolved)
                        } else {
                            cur
                        }
                    }
                }
            }
        }
    }

    private fun updateLocalPlaybackProgress() {
        val player = localPlayer ?: return
        if (!player.isPlaying) return
        val posMs = player.currentPositionMs
        val durMs = player.durationMs
        val posSec = (posMs / 1000).toInt()
        val durSec = (durMs / 1000).toInt()

        val elapsedStr = String.format("%02d:%02d / %02d:%02d", posSec / 60, posSec % 60, durSec / 60, durSec % 60)

        val visibleLyrics = if (localParsedLyrics.isNotEmpty()) {
            lyricFetcher.resolveFullLyrics(localParsedLyrics, posMs)
        } else {
            listOf(
                LyricLine("LIVE", "正在播放：${_state.value.trackTitle}", LyricLineState.ACTIVE),
                LyricLine("SYNC", "${_state.value.trackArtist} · 本地音频", LyricLineState.UPCOMING),
            )
        }

        val activeText = visibleLyrics.firstOrNull { it.state == LyricLineState.ACTIVE }?.text.orEmpty()

        _state.update {
            it.copy(
                trackElapsed = elapsedStr,
                localPlaybackPositionMs = posMs,
                localPlaybackDurationMs = durMs,
                lyrics = visibleLyrics,
                carAvrcpLine = if (activeText.isNotBlank()) "♪ $activeText" else it.carAvrcpLine,
            )
        }
    }

    private fun skipLocalSong(delta: Int) {
        val list = _state.value.activeLocalQueue.ifEmpty { _state.value.localSongs }
        if (list.isEmpty()) return
        val isShuffle = _state.value.isShuffleMode
        val current = _state.value.currentLocalSong
        val curIdx = list.indexOfFirst { it.filePath == current?.filePath }.coerceAtLeast(0)
        val nextSong = if (isShuffle && list.size > 1) {
            var randomIdx = curIdx
            while (randomIdx == curIdx) {
                randomIdx = kotlin.random.Random.nextInt(list.size)
            }
            list[randomIdx]
        } else {
            val nextIdx = (curIdx + delta + list.size) % list.size
            list[nextIdx]
        }
        playLocalSong(nextSong)
    }

    private fun rescanLocalMusic() {
        val scanner = localScanner ?: return
        appScope.launch {
            _state.update { it.copy(isScanningLocalSongs = true) }
            val songs = scanner.scanLocalMusic()
            // Seed 2 default favorite songs once on first launch so "我的收藏" is populated out of the box
            var updatedFavorites = _state.value.favoriteSongPaths
            if (songs.isNotEmpty() && !prefs.getBoolean("default_favorites_seeded", false)) {
                if (updatedFavorites.isEmpty()) {
                    val preferred = songs.filter {
                        it.title.contains("Swansong", ignoreCase = true) ||
                            it.title.contains("Already There", ignoreCase = true)
                    }
                    val defaults = (if (preferred.size >= 2) preferred else songs).take(2).map { it.filePath }.toSet()
                    updatedFavorites = defaults
                    prefs.edit()
                        .putStringSet("favorite_song_paths", defaults)
                        .putBoolean("default_favorites_seeded", true)
                        .apply()
                } else {
                    prefs.edit().putBoolean("default_favorites_seeded", true).apply()
                }
            }
            _state.update {
                it.copy(
                    isScanningLocalSongs = false,
                    localSongs = songs,
                    favoriteSongPaths = updatedFavorites,
                )
            }
            // If no 3rd-party media session is currently playing:
            val isThirdPartyPlaying = !_state.value.isLocalSource && _state.value.isPlaying && _state.value.trackTitle != "无歌曲"
            if (!isThirdPartyPlaying) {
                if (songs.isNotEmpty()) {
                    if (!_state.value.isPlaying && _state.value.currentLocalSong == null) {
                        val firstSong = songs.first()
                        val durSec = (firstSong.durationMs / 1000).toInt()
                        val durText = if (durSec > 0) String.format("%02d:%02d", durSec / 60, durSec % 60) else "--:--"
                        _state.update {
                            it.copy(
                                isLocalSource = true,
                                currentLocalSong = firstSong,
                                isPlaying = false,
                                rpmText = "0 RPM · 唱臂未落轨",
                                trackTitle = firstSong.title,
                                trackArtist = firstSong.artist,
                                trackAlbum = firstSong.album,
                                trackElapsed = "00:00 / $durText",
                                activeSourceName = "本地文件夹音乐",
                                sourceSessionStatus = "本地曲库已就绪 (${songs.size} 首)",
                            )
                        }
                    }
                } else if (_state.value.isLocalSource || _state.value.trackTitle == "无歌曲") {
                    localPlayer?.pause()
                    _state.update {
                        it.copy(
                            isLocalSource = false,
                            currentLocalSong = null,
                            isPlaying = false,
                            rpmText = "0 RPM · 唱臂未落轨",
                            trackTitle = "无歌曲",
                            trackArtist = "未播放",
                            trackAlbum = "",
                            trackElapsed = "00:00 / 00:00",
                            carAvrcpLine = "",
                            lyrics = emptyList(),
                        )
                    }
                }
            }
        }
    }

    private fun applySnapshot(
        snapshot: DeckDataCaseSnapshot,
        targetScreenState: VinylDeckScreenState,
    ) {
        if (_state.value.isLocalSource) {
            val isThirdPartyActivelyPlaying = snapshot.isPlaying && snapshot.trackTitle.isNotBlank() && snapshot.trackTitle != "无歌曲"
            if (isThirdPartyActivelyPlaying) {
                localPlayer?.pause()
            } else {
                return
            }
        }
        val activeTrack = snapshot.tracks.getOrNull(snapshot.currentTrackIndex)
        _state.update { current ->
            current.copy(
                isLocalSource = false,
                screenState = targetScreenState,
                dataCaseId = snapshot.caseId,
                selectedSourceIndex = snapshot.selectedSourceIndex,
                activeSourceId = snapshot.activeSourceId,
                activeSourceName = snapshot.activeSourceName,
                activePackageName = snapshot.activePackageName,
                sourceSessionStatus = snapshot.sourceSessionStatus,
                permissionGranted = snapshot.permissionGranted,
                isPlaying = snapshot.isPlaying,
                rpmText = snapshot.rpmText,
                systemVolume = snapshot.systemVolume,
                lyricChannelIndex = snapshot.lyricChannelIndex,
                currentTrackIndex = snapshot.currentTrackIndex,
                trackTitle = snapshot.trackTitle,
                trackArtist = snapshot.trackArtist,
                trackAlbum = snapshot.trackAlbum,
                trackElapsed = snapshot.trackElapsed,
                carAvrcpLine = snapshot.carAvrcpLine,
                lyrics = snapshot.lyrics,
                tracks = snapshot.tracks,
                coverHue = activeTrack?.coverHue ?: current.coverHue,
                customCoverBytes = activeTrack?.customCoverBytes,
            )
        }
    }
}
