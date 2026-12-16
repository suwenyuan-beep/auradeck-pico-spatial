package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylDeckScreenState
import com.example.vinylplayer.p9cd2c29c.platform.VinylDeckViewModelFactory
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.FullDeckSettingsSheet
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.PlayerGalleryPanel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.PermissionGuidePanel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SourceLauncherPanel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SpatialPlayer3DStage
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.delay

@Composable
fun VinylDeckScreen(
    modifier: Modifier = Modifier,
    viewModel: VinylDeckViewModel = viewModel(factory = VinylDeckViewModelFactory()),
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val spatialNavigator = LocalSpatialNavigator.current

    // React to Full Lyrics Window toggle (Mode A)
    LaunchedEffect(uiState.showFloatingLyrics) {
        runCatching {
            if (uiState.showFloatingLyrics) {
                spatialNavigator.openWindowContainer(
                    id = "LyricsWindow",
                    tag = "lyrics-tag",
                )
            } else {
                spatialNavigator.closeWindowContainer(
                    id = "LyricsWindow",
                    tag = "lyrics-tag",
                )
            }
        }
    }

    // React to Desktop 3D Lyric Window toggle (Mode B)
    LaunchedEffect(uiState.showDesktop3DLyric) {
        runCatching {
            if (uiState.showDesktop3DLyric) {
                spatialNavigator.openWindowContainer(
                    id = "DesktopLyricWindow",
                    tag = "desktop-lyric-tag",
                )
            } else {
                spatialNavigator.closeWindowContainer(
                    id = "DesktopLyricWindow",
                    tag = "desktop-lyric-tag",
                )
            }
        }
    }

    // React to Local Playlist Window toggle
    LaunchedEffect(uiState.showLocalPlaylistPanel) {
        runCatching {
            if (uiState.showLocalPlaylistPanel) {
                spatialNavigator.openWindowContainer(
                    id = "PlaylistWindow",
                    tag = "playlist-tag",
                )
            } else {
                spatialNavigator.closeWindowContainer(
                    id = "PlaylistWindow",
                    tag = "playlist-tag",
                )
            }
        }
    }

    // Real-time lyric synchronization ticker
    LaunchedEffect(uiState.isPlaying, uiState.screenState) {
        while (uiState.isPlaying) {
            delay(1000L)
            viewModel.onEvent(VinylDeckEvent.AdvanceLyricLine)
        }
    }

    VinylDeckContent(
        state = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@Composable
fun VinylDeckContent(
    state: VinylDeckUiState,
    onEvent: (VinylDeckEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFullSettingsSheet by remember { mutableStateOf(false) }

    // Active lyric line calculation for attached floating bubble
    val activeLyricText = remember(state.lyrics, state.carAvrcpLine) {
        state.lyrics.firstOrNull { it.state == LyricLineState.ACTIVE }?.text
            ?: if (state.carAvrcpLine.isNotBlank()) state.carAvrcpLine else "♪ 享受高品质空间黑胶时光"
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when (state.screenState) {
            VinylDeckScreenState.DECK_PLAYING -> {
                // 1. Core 3D Vinyl Turntable Stage (with Physical 3D Buttons & OLED Matrix Screen on Deck)
                SpatialPlayer3DStage(
                    visualModel = state.selectedVisualModel,
                    isPlaying = state.isPlaying,
                    isLocalSource = state.isLocalSource,
                    isSpatialAudioEnabled = state.isSpatialAudioEnabled,
                    trackTitle = state.trackTitle,
                    trackArtist = state.trackArtist,
                    trackAlbum = state.trackAlbum,
                    trackElapsed = state.trackElapsed,
                    activeSourceId = state.activeSourceId,
                    coverHue = state.coverHue,
                    customCoverBytes = state.customCoverBytes,
                    isDesktopLyricEnabled = state.showDesktop3DLyric,
                    onTogglePlayPause = { onEvent(VinylDeckEvent.TogglePlayPause) },
                    onPrevious = { onEvent(VinylDeckEvent.SkipPreviousTrack) },
                    onNext = { onEvent(VinylDeckEvent.SkipNextTrack) },
                    onToggleDesktopLyric = { onEvent(VinylDeckEvent.ToggleDesktop3DLyric) },
                    onLaunchActiveApp = { onEvent(VinylDeckEvent.LaunchBackgroundSource) },
                    onToggleMainUi = {
                        // 3D tactile button triggers independent library window or lyrics
                        onEvent(VinylDeckEvent.ToggleLocalPlaylistPanel)
                    },
                    modifier = Modifier.align(Alignment.Center),
                )

                // 2. Attached Translucent Lyric & Info Bubble UI (fixed floating above the 3D turntable)
                AttachedLyricBubble(
                    trackTitle = state.trackTitle,
                    trackArtist = state.trackArtist,
                    trackElapsed = state.trackElapsed,
                    activeLyricText = activeLyricText,
                    isPlaying = state.isPlaying,
                    activeSourceId = state.activeSourceId,
                    showLyricsWindow = state.showFloatingLyrics,
                    showPlaylistWindow = state.showLocalPlaylistPanel,
                    onToggleLyricsWindow = { onEvent(VinylDeckEvent.ToggleMiniFloatingLyrics) },
                    onTogglePlaylistWindow = { onEvent(VinylDeckEvent.ToggleLocalPlaylistPanel) },
                    onOpenSettings = { showFullSettingsSheet = true },
                    onLaunchActiveApp = { onEvent(VinylDeckEvent.LaunchBackgroundSource) },
                    onEvent = onEvent,
                    state = state,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp),
                )

                // 3. Expandable Settings Console (Model Switch, Spatial Audio, Volume, Sources)
                AnimatedVisibility(
                    visible = showFullSettingsSheet,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    FullDeckSettingsSheet(
                        selectedVisualModel = state.selectedVisualModel,
                        activeSourceName = state.activeSourceName,
                        systemVolume = state.systemVolume,
                        isLocalSource = state.isLocalSource,
                        isSpatialAudioEnabled = state.isSpatialAudioEnabled,
                        visualizerStyle = state.visualizerStyle,
                        onSelectVisualModel = { onEvent(VinylDeckEvent.SwitchVisualModel(it)) },
                        onOpenPlayerGallery = {
                            showFullSettingsSheet = false
                            onEvent(VinylDeckEvent.OpenPlayerGallery)
                        },
                        onToggleSpatialAudio = { onEvent(VinylDeckEvent.ToggleSpatialAudio) },
                        onSetVisualizerStyle = { onEvent(VinylDeckEvent.SetVisualizerStyle(it)) },
                        onOpenSourceLauncher = {
                            showFullSettingsSheet = false
                            onEvent(VinylDeckEvent.GoSourceLauncher)
                        },
                        onOpenPermissionGuide = {
                            showFullSettingsSheet = false
                            onEvent(VinylDeckEvent.GoPermissionGuide)
                        },
                        onVolumeChange = { onEvent(VinylDeckEvent.AdjustSystemVolume(it)) },
                        onClose = { showFullSettingsSheet = false },
                    )
                }

                // 4. Independent Player Gallery Showcase Modal
                AnimatedVisibility(
                    visible = state.showPlayerGallery,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    PlayerGalleryPanel(
                        selectedVisualModel = state.selectedVisualModel,
                        onSelectModel = { onEvent(VinylDeckEvent.SwitchVisualModel(it)) },
                        onClose = { onEvent(VinylDeckEvent.ClosePlayerGallery) },
                    )
                }
            }

            VinylDeckScreenState.SOURCE_LAUNCHER -> {
                SourceLauncherPanel(
                    sourceSessionStatus = state.sourceSessionStatus,
                    installedOnlyMode = state.installedOnlyMode,
                    defaultFallbackPackage = state.defaultFallbackPackage,
                    installedPlayers = state.installedPlayers,
                    onReturnToDeck = { onEvent(VinylDeckEvent.ReturnFromLauncher) },
                    onOpenPermissionFromLauncher = { onEvent(VinylDeckEvent.GoPermissionFromLauncher) },
                    onLaunchNeteaseApp = { onEvent(VinylDeckEvent.LaunchNeteaseApp) },
                    onLaunchQqMusicApp = { onEvent(VinylDeckEvent.LaunchQqMusicApp) },
                    onLaunchSodaMusicApp = { onEvent(VinylDeckEvent.LaunchSodaMusicApp) },
                    onLaunchCustomPackage = { pkg -> onEvent(VinylDeckEvent.LaunchCustomPackage(pkg)) },
                    onWakeActiveSource = { onEvent(VinylDeckEvent.LaunchBackgroundSource) },
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            VinylDeckScreenState.PERMISSION_GUIDE -> {
                PermissionGuidePanel(
                    showResetConfirmDialog = state.showResetConfirmDialog,
                    resetConfirmation = state.resetConfirmation,
                    onReturnToDeck = { onEvent(VinylDeckEvent.ReturnFromPermission) },
                    onGrantNotificationAccess = { onEvent(VinylDeckEvent.GrantNotificationAccess) },
                    onRefreshPermissionGuide = { onEvent(VinylDeckEvent.GoPermissionGuide) },
                    onLaunchBackgroundSource = { onEvent(VinylDeckEvent.LaunchBackgroundSource) },
                    onRequestResetSessionConfirm = { onEvent(VinylDeckEvent.RequestResetSessionConfirm) },
                    onDismissResetSessionConfirm = { onEvent(VinylDeckEvent.DismissResetSessionConfirm) },
                    onConfirmResetSession = { onEvent(VinylDeckEvent.ConfirmResetSession) },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

/**
 * Semi-transparent frosted glass Bubble UI attached directly to the 3D Turntable.
 * Displays Song Title, Artist, Playback Time, and the Current Active Lyric with glowing highlight,
 * plus quick shortcuts to independent floating windows.
 */
@Composable
private fun AttachedLyricBubble(
    trackTitle: String,
    trackArtist: String,
    trackElapsed: String,
    activeLyricText: String,
    isPlaying: Boolean,
    activeSourceId: String,
    showLyricsWindow: Boolean,
    showPlaylistWindow: Boolean,
    onToggleLyricsWindow: () -> Unit,
    onTogglePlaylistWindow: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchActiveApp: () -> Unit,
    onEvent: (VinylDeckEvent) -> Unit,
    state: VinylDeckUiState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xD91B1E28))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(26.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Row 1: Track Title • Artist • Elapsed Time & Quick Shortcuts
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // LED playing dot (Amber when playing, Cool gray when paused)
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) Color(0xFFFFB84D) else Color(0x66FFFFFF)),
                )

                Text(
                    text = "$trackTitle - $trackArtist",
                    style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = PicoTheme.colorScheme.labelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "• $trackElapsed",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = PicoTheme.colorScheme.labelSecondary,
                )

                Spacer(modifier = Modifier.width(4.dp))

                // Multi-window button: Independent Lyrics Window (Mode A)
                Button(
                    onClick = onToggleLyricsWindow,
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showLyricsWindow) Color(0x66FFB84D) else Color(0x22FFFFFF),
                    ),
                    modifier = Modifier.spatialHoverEffect(),
                ) {
                    Text(
                        text = "全部歌词",
                        fontSize = 11.sp,
                        color = if (showLyricsWindow) Color(0xFFFFB84D) else Color.White,
                    )
                }

                // Multi-window button: 3D Desktop Single-Line Lyric (Mode B)
                Button(
                    onClick = { onEvent(VinylDeckEvent.ToggleDesktop3DLyric) },
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.showDesktop3DLyric) Color(0x664DF2FF) else Color(0x22FFFFFF),
                    ),
                    modifier = Modifier.spatialHoverEffect(),
                ) {
                    Text(
                        text = "桌面歌词",
                        fontSize = 11.sp,
                        color = if (state.showDesktop3DLyric) Color(0xFF4DF2FF) else Color.White,
                    )
                }

                // Multi-window button: Independent Music Library [📂]
                Button(
                    onClick = onTogglePlaylistWindow,
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showPlaylistWindow) Color(0x66A855F7) else Color(0x22FFFFFF),
                    ),
                    modifier = Modifier.spatialHoverEffect(),
                ) {
                    Text(
                        text = "曲库",
                        fontSize = 11.sp,
                        color = if (showPlaylistWindow) Color(0xFFA855F7) else Color.White,
                    )
                }

                // Dedicated Player Gallery Switcher [📻 换机]
                Button(
                    onClick = { onEvent(VinylDeckEvent.TogglePlayerGallery) },
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.showPlayerGallery) Color(0x6600F0FF) else Color(0x22FFFFFF),
                    ),
                    modifier = Modifier.spatialHoverEffect(),
                ) {
                    Text(
                        text = "换机",
                        fontSize = 11.sp,
                        color = if (state.showPlayerGallery) Color(0xFF00F0FF) else Color.White,
                    )
                }

                // Native music player launcher
                IconButton(
                    onClick = onLaunchActiveApp,
                    size = IconButtonDefaults.Small,
                    modifier = Modifier.spatialHoverEffect(),
                ) {
                    val iconRes = when (activeSourceId) {
                        "qqmusic" -> R.drawable.ic_qqmusic_source
                        "soda" -> R.drawable.ic_soda_source
                        else -> R.drawable.ic_netease_source
                    }
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = "唤起原生播放器",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // Settings icon
                IconButton(
                    onClick = onOpenSettings,
                    size = IconButtonDefaults.Small,
                    modifier = Modifier.spatialHoverEffect(),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_settings),
                        contentDescription = "风格设置",
                        tint = Color(0xFFD1D5DB),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Row 2: CURRENT ACTIVE LYRIC LINE (Glowing amber text, bold, highly legible)
            AnimatedContent(
                targetState = activeLyricText,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "ActiveLyricAnimation",
            ) { lyric ->
                Text(
                    text = lyric,
                    style = PicoTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    ),
                    color = Color(0xFFFFB84D),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
