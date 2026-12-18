package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.windows

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.window.Augment
import com.pico.spatial.ui.foundation.window.AugmentContentAlignment
import com.pico.spatial.ui.foundation.geometry.NormalizedPoint3D
import com.pico.spatial.ui.foundation.geometry.DpOffset3D
import com.pico.spatial.ui.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.platform.VinylDeckViewModelFactory
import com.example.vinylplayer.p9cd2c29c.platform.VinylPlaybackEngine
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VinylDeckEvent
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VinylDeckViewModel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.TrackIndexOrEqualizerBadge
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.rememberAnimatedFrostedGlassColors
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.DesktopLyric3DPanel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.LocalMusicPlaylistPanel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SpatialPlayer3DStage
import com.example.vinylplayer.p9cd2c29c.MAIN_HUB_SUMMON_ID
import com.example.vinylplayer.p9cd2c29c.TURNTABLE_WINDOW_ID
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SpatialSplashCard
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.VinylSplashSession
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.windows.Toolbar
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator

/**
 * 3D Virtual Vinyl Turntable Standalone Window (Positioned on the Left).
 *
 * Dedicated Volumetric 3D model entity window:
 * - Real 3D physical buttons on the deck (⏮, ▶/⏸, ⏭) with collision, press depression, and spring-back
 * - Dynamic OLED text screen with marquee scrolling
 * - Official PICO Spatial Toolbar base control handle anchored at front-bottom
 * - Desktop lyric toggle button [💬] and Main Hub UI toggle button [📑] in Toolbar
 * - Zero clipping inside Volumetric container
 */
@Composable
fun VinylTurntableStandaloneWindow(
    modifier: Modifier = Modifier,
    viewModel: VinylDeckViewModel = viewModel(factory = VinylDeckViewModelFactory()),
) {
    val state by viewModel.state.collectAsState()
    val navigator = LocalSpatialNavigator.current
    val context = LocalContext.current

    DisposableEffect(Unit) {
        VinylPlaybackEngine.setTurntableWindowOpen(true)
        onDispose {
            if (!VinylPlaybackEngine.state.value.isImmersiveStageOpen) {
                VinylPlaybackEngine.setTurntableWindowOpen(false)
            }
        }
    }

    // Unified expandable/collapsible toolbar with arrow handle (Default to collapsed/hidden)
    var isToolbarExpanded by remember { mutableStateOf(false) }

    PicoTheme {
        BoxWithConstraints(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            SpatialPlayer3DStage(
                    visualModel = state.selectedVisualModel,
                    isPlaying = state.isPlaying,
                    isTonearmCueing = state.isTonearmCueing,
                    isLocalSource = state.isLocalSource,
                    isSpatialAudioEnabled = state.isSpatialAudioEnabled,
                    spatialSoundfieldMode = state.spatialSoundfieldMode,
                    trackTitle = state.trackTitle,
                    trackArtist = state.trackArtist,
                    trackAlbum = state.trackAlbum,
                    trackElapsed = state.trackElapsed,
                    activeSourceId = state.activeSourceId,
                    coverHue = state.coverHue,
                    customCoverBytes = state.customCoverBytes,
                    currentLyricText = state.lyrics.firstOrNull { it.state == LyricLineState.ACTIVE }?.text
                        ?: state.carAvrcpLine.ifBlank { "" },
                    nextLyricText = state.lyrics.firstOrNull { it.state == LyricLineState.UPCOMING }?.text.orEmpty(),
                    isDesktopLyricEnabled = state.showDesktop3DLyric,
                    onTogglePlayPause = { viewModel.onEvent(VinylDeckEvent.TogglePlayPause) },
                    onPrevious = { viewModel.onEvent(VinylDeckEvent.SkipPreviousTrack) },
                    onNext = { viewModel.onEvent(VinylDeckEvent.SkipNextTrack) },
                    onToggleDesktopLyric = {
                        val nextOpen = !state.showDesktop3DLyric
                        VinylPlaybackEngine.setDesktopLyricEnabled(nextOpen)
                        runCatching {
                            if (nextOpen) {
                                navigator.openWindowContainer("DesktopLyricWindow", "desktop-lyric-tag")
                            } else {
                                navigator.closeWindowContainer("DesktopLyricWindow")
                            }
                        }
                    },
                    onLaunchActiveApp = { viewModel.onEvent(VinylDeckEvent.LaunchBackgroundSource) },
                    onToggleMainUi = {
                        val nextOpen = !state.isMainHubWindowOpen
                        VinylPlaybackEngine.setMainHubWindowOpen(nextOpen)
                        if (nextOpen) {
                            // Ensure no duplicate Main Hub window exists before summoning
                            runCatching { navigator.closeWindowContainer("main") }
                            runCatching { navigator.openWindowContainer(MAIN_HUB_SUMMON_ID, "main-summon-tag") }
                        } else {
                            runCatching { navigator.closeWindowContainer("main") }
                            runCatching { navigator.closeWindowContainer(MAIN_HUB_SUMMON_ID) }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                // PICO Spatial SDK Official Augment: Snaps toolbar directly to the BottomFront edge of the container!
                Augment(
                    anchor = NormalizedPoint3D.BottomFront,
                    alignment = AugmentContentAlignment.BottomCenter,
                    offset = DpOffset3D(0.dp, 20.dp, 8.dp),
                    enableMaterialBackground = false,
                ) {
                if (!isToolbarExpanded) {
                    // Collapsed State: Generous 80x44dp invisible hit target wrapping a sleek compact visual pill
                    Box(
                        modifier = Modifier
                            .size(width = 80.dp, height = 44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { isToolbarExpanded = true }
                            .spatialHoverEffect(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x52000000))
                                .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_expand_more),
                                contentDescription = "展开唱机控制栏",
                                tint = Color(0xE6FFFFFF),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                } else {
                    // Expanded State: Floating Frosted Glass Control Capsule matching level 0° 3D player
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0x66000000))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(22.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                            // 1. Previous Track
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .spatialHoverEffect()
                                    .clip(CircleShape)
                                    .background(Color(0x33FFFFFF))
                                    .clickable { viewModel.onEvent(VinylDeckEvent.SkipPreviousTrack) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_player_previous),
                                    contentDescription = "上一首",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            // 2. Play / Pause
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .spatialHoverEffect()
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFB84D))
                                    .clickable { viewModel.onEvent(VinylDeckEvent.TogglePlayPause) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        id = if (state.isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play,
                                    ),
                                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            // 3. Next Track
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .spatialHoverEffect()
                                    .clip(CircleShape)
                                    .background(Color(0x33FFFFFF))
                                    .clickable { viewModel.onEvent(VinylDeckEvent.SkipNextTrack) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_player_next),
                                    contentDescription = "下一首",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            // 4. Local Music Mode vs 3rd-Party Music Mode
                            if (state.isLocalSource) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(Color.White.copy(alpha = 0.25f)),
                                )
                                Spacer(modifier = Modifier.width(2.dp))

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .spatialHoverEffect()
                                        .clip(CircleShape)
                                        .background(if (state.isSpatialAudioEnabled) Color(0xFF4DF2FF) else Color(0x33FFFFFF))
                                        .clickable { viewModel.onEvent(VinylDeckEvent.ToggleSpatialAudio) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("🎧", fontSize = 14.sp)
                                }
                            } else {
                                Spacer(modifier = Modifier.width(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(Color.White.copy(alpha = 0.25f)),
                                )
                                Spacer(modifier = Modifier.width(2.dp))

                                val activePkg = state.activePackageName.ifBlank { "com.netease.cloudmusic" }
                                val sourceIconRes = when (state.activeSourceId) {
                                    "qqmusic", "com.tencent.qqmusic" -> R.drawable.ic_qqmusic_source
                                    "soda", "com.luna.music" -> R.drawable.ic_soda_source
                                    else -> R.drawable.ic_netease_source
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .spatialHoverEffect()
                                        .clip(CircleShape)
                                        .background(Color(0x33FFFFFF))
                                        .clickable {
                                            val intent = context.packageManager.getLaunchIntentForPackage(activePkg)
                                            if (intent != null) {
                                                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                context.startActivity(intent)
                                            } else {
                                                viewModel.onEvent(VinylDeckEvent.LaunchBackgroundSource)
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_music_note),
                                        contentDescription = "打开外部播放器",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(Color.White.copy(alpha = 0.25f)),
                            )
                            Spacer(modifier = Modifier.width(2.dp))

                            // 5. Desktop 3D Lyric Toggle
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .spatialHoverEffect()
                                    .clip(CircleShape)
                                    .background(if (state.showDesktop3DLyric) Color(0x5538BDF8) else Color(0x28FFFFFF))
                                    .border(
                                        width = 1.dp,
                                        color = if (state.showDesktop3DLyric) Color(0xFF38BDF8) else Color(0x44FFFFFF),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        val nextOpen = !state.showDesktop3DLyric
                                        VinylPlaybackEngine.setDesktopLyricEnabled(nextOpen)
                                        runCatching {
                                            if (nextOpen) {
                                                navigator.openWindowContainer("DesktopLyricWindow", "desktop-lyric-tag")
                                            } else {
                                                navigator.closeWindowContainer("DesktopLyricWindow")
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("词", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            // 6. Main Hub UI Toggle (synced via global state.isMainHubWindowOpen)
                            val isMainHubOpen = state.isMainHubWindowOpen
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .semantics { contentDescription = "打开音乐主控台" }
                                    .spatialHoverEffect()
                                    .clip(CircleShape)
                                    .background(if (isMainHubOpen) Color(0x55A855F7) else Color(0x28FFFFFF))
                                    .border(
                                        width = 1.dp,
                                        color = if (isMainHubOpen) Color(0xFFA855F7) else Color(0x44FFFFFF),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        val nextOpen = !isMainHubOpen
                                        VinylPlaybackEngine.setMainHubWindowOpen(nextOpen)
                                        if (nextOpen) {
                                            runCatching { navigator.openWindowContainer(MAIN_HUB_SUMMON_ID, "main-summon-tag") }
                                        } else {
                                            runCatching { navigator.closeWindowContainer("main") }
                                            runCatching { navigator.closeWindowContainer(MAIN_HUB_SUMMON_ID) }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_main_hub_window),
                                    contentDescription = "开关主界面",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                            }

                            // 8. Collapse Button [▲]
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .spatialHoverEffect()
                                    .clip(CircleShape)
                                    .background(Color(0x2EFFFFFF))
                                    .clickable { isToolbarExpanded = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_expand_less),
                                    contentDescription = "收起唱机控制栏",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

/**
 * Center Primary Startup Window: 3D Desktop/Ambient Single-Line Lyric Capsule.
 *
 * - Positioned by default in the center of the user's field of view
 * - Auto-launches the Turntable window to its left on launch
 * - Toggled on/off via the 💬 button on the turntable deck
 * - Changing color presets alters font color and specular bevel.
 */
@Composable
fun DesktopLyricStandaloneWindow(
    viewModel: VinylDeckViewModel = viewModel(factory = VinylDeckViewModelFactory()),
) {
    val state by viewModel.state.collectAsState()
    val navigator = LocalSpatialNavigator.current
    val context = LocalContext.current

    DisposableEffect(Unit) {
        onDispose {
            if (!VinylPlaybackEngine.state.value.isImmersiveStageOpen) {
                VinylPlaybackEngine.setDesktopLyricEnabled(false)
            }
        }
    }

    // When desktop lyric is toggled off, hide the capsule completely
    if (!state.showDesktop3DLyric) {
        return
    }

    val activeIdx = remember(state.lyrics) {
        state.lyrics.indexOfFirst { it.state == LyricLineState.ACTIVE }
    }
    val currentLyric = remember(state.lyrics, activeIdx, state.carAvrcpLine) {
        if (activeIdx >= 0) state.lyrics[activeIdx].text else state.carAvrcpLine
    }
    val prevLyric = remember(state.lyrics, activeIdx) {
        if (activeIdx > 0) state.lyrics[activeIdx - 1].text else ""
    }
    val nextLyric = remember(state.lyrics, activeIdx) {
        if (activeIdx >= 0 && activeIdx + 1 < state.lyrics.size) state.lyrics[activeIdx + 1].text else ""
    }

    PicoTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Spatial Audio Priority #3: 3D Desktop Lyric takes over when both 3D Player and Main Hub are closed
            com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SpatialAudioAnchorView(
                isActive = state.isSpatialAudioEnabled && !state.isTurntableWindowOpen && !state.isMainHubWindowOpen,
                soundfieldMode = state.spatialSoundfieldMode,
                tag = "DesktopLyricSpatialAudioAnchor",
            )
            DesktopLyric3DPanel(
                trackTitle = state.trackTitle,
                trackArtist = state.trackArtist,
                trackElapsed = state.trackElapsed,
                currentLyric = currentLyric,
                colorTheme = state.selectedLyricColorTheme,
                onSelectColorTheme = { theme ->
                    viewModel.onEvent(VinylDeckEvent.SetLyricColorTheme(theme))
                },
                desktopLyricMode = state.desktopLyricMode,
                prevLyric = prevLyric,
                nextLyric = nextLyric,
                visualizerSpectrum = state.visualizerSpectrum,
                isPlaying = state.isPlaying,
                onCycleLyricMode = {
                    viewModel.onEvent(VinylDeckEvent.CycleDesktopLyricMode)
                },
                isTurntableOpen = state.isTurntableWindowOpen,
                isMainHubOpen = state.isMainHubWindowOpen,
                activeSourceId = state.activeSourceId,
                onToggleTurntable = {
                    val nextOpen = !state.isTurntableWindowOpen
                    VinylPlaybackEngine.setTurntableWindowOpen(nextOpen)
                    runCatching {
                        if (nextOpen) {
                            navigator.openWindowContainer(TURNTABLE_WINDOW_ID, "turntable-tag")
                        } else {
                            navigator.closeWindowContainer(TURNTABLE_WINDOW_ID)
                        }
                    }
                },
                onLaunchExternalApp = {
                    val activePkg = when (state.activeSourceId) {
                        "qqmusic" -> "com.tencent.qqmusic"
                        "soda" -> "com.luna.music"
                        else -> state.activePackageName.ifBlank { "com.netease.cloudmusic" }
                    }
                    val intent = context.packageManager.getLaunchIntentForPackage(activePkg)
                    if (intent != null) {
                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    } else {
                        viewModel.onEvent(VinylDeckEvent.LaunchBackgroundSource)
                    }
                },
                onToggleMainUi = {
                    val nextOpen = !state.isMainHubWindowOpen
                    VinylPlaybackEngine.setMainHubWindowOpen(nextOpen)
                    if (nextOpen) {
                        val targetId = if (state.isTurntableWindowOpen) MAIN_HUB_SUMMON_ID else "main"
                        val targetTag = if (state.isTurntableWindowOpen) "main-summon-tag" else "main-tag"
                        runCatching { navigator.openWindowContainer(targetId, targetTag) }
                    } else {
                        runCatching { navigator.closeWindowContainer("main") }
                        runCatching { navigator.closeWindowContainer(MAIN_HUB_SUMMON_ID) }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Right Floating Vinyl & Live Lyrics Panel (Anchored to the right of MainHubWindow):
 * - Top: Glowing rotating vinyl disc + album cover center + track title/artist
 * - Bottom: Smooth auto-scrolling live lyrics
 */
@Composable
fun PlaylistStandaloneWindow(
    viewModel: VinylDeckViewModel = viewModel(factory = VinylDeckViewModelFactory()),
) {
    val state by viewModel.state.collectAsState()
    val coverBitmap = remember(state.customCoverBytes) {
        state.customCoverBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        }
    }
    val infiniteTransition = rememberInfiniteTransition(label = "RightLyricVinylSpin")
    val spinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "RightLyricSpinAngle",
    )

    PicoTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Glowing Rotating Vinyl Disc
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .rotate(if (state.isPlaying) spinDeg else 0f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF202532), Color(0xFF0D1017)),
                        ),
                    )
                    .border(2.5.dp, Color(0xFFFFB84D).copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0x55FFB84D))
                        .border(1.5.dp, Color.White.copy(alpha = 0.50f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (coverBitmap != null) {
                        Image(
                            bitmap = coverBitmap.asImageBitmap(),
                            contentDescription = state.trackTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.default_album_cover),
                            contentDescription = state.trackTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // 2. Track Title & Artist
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = state.trackTitle.ifBlank { "等待音乐播放" },
                    style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.trackArtist.ifBlank { "声境 · AuraDeck" },
                    style = PicoTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 3. Live Auto-Scrolling Lyrics
            val listState = rememberLazyListState()
            val activeIdx = remember(state.lyrics) {
                state.lyrics.indexOfFirst { it.state == LyricLineState.ACTIVE }.coerceAtLeast(0)
            }
            LaunchedEffect(activeIdx, state.lyrics.size) {
                if (state.lyrics.isNotEmpty()) {
                    listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (state.lyrics.isEmpty()) {
                    Text(
                        text = state.carAvrcpLine.ifBlank { "暂无同步歌词\n播放本地 LRC 或汽水音乐 / 网易云音乐 / QQ 音乐时自动显示" },
                        style = PicoTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        itemsIndexed(state.lyrics) { _, line ->
                            val isActive = line.state == LyricLineState.ACTIVE
                            Text(
                                text = line.text,
                                style = if (isActive) {
                                    PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                } else {
                                    PicoTheme.typography.bodyMedium
                                },
                                color = if (isActive) {
                                    state.selectedLyricColorTheme.primaryColor
                                } else {
                                    Color.White.copy(alpha = 0.62f)
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Right-Side Local Playlist Window:
 * Opened on demand from the bottom player bar without overlapping the lyrics panel.
 */
@Composable
fun LocalPlaylistStandaloneWindow(
    modifier: Modifier = Modifier,
    viewModel: VinylDeckViewModel = viewModel(factory = VinylDeckViewModelFactory()),
) {
    val state by viewModel.state.collectAsState()
    val navigator = LocalSpatialNavigator.current
    val (topGlass, bottomGlass) = rememberAnimatedFrostedGlassColors(
        trackTitle = state.trackTitle,
        customCoverBytes = state.customCoverBytes,
    )

    DisposableEffect(Unit) {
        VinylPlaybackEngine.setLocalPlaylistWindowOpen(true)
        onDispose {
            VinylPlaybackEngine.setLocalPlaylistWindowOpen(false)
        }
    }

    PicoTheme {
        Column(
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(topGlass, bottomGlass)))
                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                .padding(18.dp),
        ) {
            val queue = remember(state.activeLocalQueue, state.localSongs) {
                state.activeLocalQueue.ifEmpty { state.localSongs }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "播放列表",
                        style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${queue.size}",
                            style = PicoTheme.typography.labelSmall,
                            color = Color(0xFF7DD3FC),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .spatialHoverEffect()
                        .clickable {
                            VinylPlaybackEngine.setLocalPlaylistWindowOpen(false)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", fontSize = 13.sp, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "暂无本地歌曲",
                        style = PicoTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            } else {
                val listState = rememberLazyListState()
                val currentPath = state.currentLocalSong?.filePath
                LaunchedEffect(currentPath, queue.size) {
                    val idx = queue.indexOfFirst { it.filePath == currentPath }
                    if (idx >= 0) {
                        listState.animateScrollToItem(maxOf(0, idx - 2))
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(queue, key = { _, song -> song.filePath }) { idx, song ->
                        val isCurrent = state.isLocalSource && song.filePath == currentPath
                        val durSec = (song.durationMs / 1000).toInt()
                        val durText = if (durSec > 0) String.format("%02d:%02d", durSec / 60, durSec % 60) else "--:--"
                        val rowInteraction = remember { MutableInteractionSource() }
                        val isRowHovered by rowInteraction.collectIsHoveredAsState()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isCurrent -> Color.White.copy(alpha = 0.16f)
                                        isRowHovered -> Color.White.copy(alpha = 0.10f)
                                        else -> Color.White.copy(alpha = 0.05f)
                                    },
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isCurrent) Color(0x88FF4D4F) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .hoverable(rowInteraction)
                                .spatialHoverEffect()
                                .clickable {
                                    viewModel.onEvent(VinylDeckEvent.PlayLocalSong(song))
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier.width(28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                TrackIndexOrEqualizerBadge(
                                    index = idx + 1,
                                    isCurrent = isCurrent,
                                    isPlaying = state.isLocalSource && state.isPlaying,
                                    isHovered = isRowHovered,
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = PicoTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isCurrent) Color(0xFFFF4D4F) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artist.ifBlank { "未知歌手" },
                                    style = PicoTheme.typography.labelSmall,
                                    color = if (isCurrent) Color(0xFFFF8585) else Color.White.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Text(
                                text = durText,
                                style = PicoTheme.typography.labelSmall,
                                color = if (isCurrent) Color(0xFFFF4D4F) else Color.White.copy(alpha = 0.55f),
                            )
                        }
                    }
                }
            }
        }
    }
}
