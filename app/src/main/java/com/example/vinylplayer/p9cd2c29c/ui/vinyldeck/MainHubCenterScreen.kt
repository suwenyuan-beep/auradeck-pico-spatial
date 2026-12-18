package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import com.example.vinylplayer.p9cd2c29c.STAGE_CONCERT_ID
import com.example.vinylplayer.p9cd2c29c.TURNTABLE_WINDOW_ID
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.DebugStageUiState
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SpatialSplashCard
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.StageEffectMode
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.StageEnvironmentMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.MainHub3DVinylDisc
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SharedPlatterClock
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.windows.LocalPlaylistStandaloneWindow
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.vinylplayer.p9cd2c29c.MAIN_HUB_SUMMON_ID
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.STAGE_CONCERT_ID
import com.example.vinylplayer.p9cd2c29c.data.source.LocalSongItem
import com.example.vinylplayer.p9cd2c29c.domain.model.LyricLineState
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylDeckScreenState
import com.example.vinylplayer.p9cd2c29c.platform.VinylDeckViewModelFactory
import com.example.vinylplayer.p9cd2c29c.platform.VinylPlaybackEngine
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.ImmersiveStageBridge
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.PermissionGuidePanel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SourceLauncherPanel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.StageGalleryTabView
import com.pico.spatial.ui.design.Badge
import com.pico.spatial.ui.design.BadgeDefaults
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.LocalContentColor
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SegmentControl
import com.pico.spatial.ui.design.SegmentItem
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleIconButton
import com.pico.spatial.ui.design.ToggleIconButtonDefaults
import com.pico.spatial.ui.design.windows.TabBar
import com.pico.spatial.ui.foundation.effect3d.rotate3D
import com.pico.spatial.ui.foundation.geometry.DpOffset3D
import com.pico.spatial.ui.foundation.geometry.NormalizedPoint3D
import com.pico.spatial.ui.foundation.geometry.RotationAxis3D
import com.pico.spatial.ui.foundation.window.Augment
import com.pico.spatial.ui.foundation.window.AugmentContentAlignment
import com.pico.spatial.ui.platform.ViewPoint
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.StageStyle
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Main Hub Window Screen: PICO Spatial Music Hub & NetEase-Style Playback.
 *
 * Supports two distinct modes:
 * 1. Default Console Hub Mode: Displays Top Bar, Now Playing Hero Card, and Local Playlist Library.
 * 2. NetEase-Style Fullscreen Immersive Playback Mode: Large spinning vinyl disc on left, waterfall
 *    scrolling lyrics on right. Main UI lyrics are ONLY displayed in this mode.
 */
private object MainHubSplashSession {
    var hasShownSplash: Boolean = false
}

@Composable
fun MainHubCenterScreen(
    modifier: Modifier = Modifier,
    embeddedOnTv: Boolean = false,
    externalTab: HubNavTab? = null,
    onExternalTabChange: ((HubNavTab) -> Unit)? = null,
    viewModel: VinylDeckViewModel = viewModel(factory = VinylDeckViewModelFactory()),
) {
    val uiState by viewModel.state.collectAsState()
    val spatialNavigator = LocalSpatialNavigator.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }
    var hasLocalAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName) ||
                com.example.vinylplayer.p9cd2c29c.platform.MusicNotificationListenerService.isConnected.value,
        )
    }
    val listenerConnected by com.example.vinylplayer.p9cd2c29c.platform.MusicNotificationListenerService.isConnected.collectAsState()
    val effectiveNotificationPermission = hasNotificationPermission || listenerConnected || uiState.permissionGranted
    val requestAudioPermission: () -> Unit = {
        val activity = context as? Activity
        if (activity != null) {
            ActivityCompat.requestPermissions(activity, arrayOf(audioPermission), 1001)
        }
    }

    val prefs: SharedPreferences = remember {
        context.getSharedPreferences("auradeck_prefs", Context.MODE_PRIVATE)
    }
    var showFirstUsePermissionDialog by remember {
        val alreadyPrompted = prefs.getBoolean("first_launch_permission_prompted", false)
        val missingAny = !hasLocalAudioPermission || !hasNotificationPermission
        mutableStateOf(!alreadyPrompted && missingAny)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
                if (grantedNow && !hasLocalAudioPermission) {
                    viewModel.onEvent(VinylDeckEvent.RescanLocalMusic)
                }
                hasLocalAudioPermission = grantedNow
                hasNotificationPermission =
                    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName) ||
                    com.example.vinylplayer.p9cd2c29c.platform.MusicNotificationListenerService.isConnected.value
                viewModel.onEvent(VinylDeckEvent.GoPermissionGuide)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isFullscreenPlaybackMode by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(!embeddedOnTv && !MainHubSplashSession.hasShownSplash) }
    var hasAutoOpenedTurntable by remember { mutableStateOf(embeddedOnTv) }
    var hasInitializedLyricWindow by remember { mutableStateOf(embeddedOnTv) }

    // Open the 3D Volumetric Player Component automatically on the LEFT of Main Hub right after Splash finishes!
    LaunchedEffect(showSplash) {
        if (!embeddedOnTv && !showSplash && !hasAutoOpenedTurntable) {
            hasAutoOpenedTurntable = true
            VinylPlaybackEngine.setTurntableWindowOpen(true)
            runCatching {
                spatialNavigator.openWindowContainer(TURNTABLE_WINDOW_ID, "turntable-tag")
            }
        }
    }

    // Sync DesktopLyricWindow lifecycle with showDesktop3DLyric after splash finishes
    LaunchedEffect(uiState.showDesktop3DLyric, showSplash) {
        if (embeddedOnTv || showSplash) return@LaunchedEffect
        if (!hasInitializedLyricWindow) {
            hasInitializedLyricWindow = true
            if (uiState.showDesktop3DLyric) {
                runCatching {
                    spatialNavigator.openWindowContainer("DesktopLyricWindow", "desktop-lyric-tag")
                }
            }
        } else {
            runCatching {
                if (uiState.showDesktop3DLyric) {
                    spatialNavigator.openWindowContainer("DesktopLyricWindow", "desktop-lyric-tag")
                } else {
                    spatialNavigator.closeWindowContainer("DesktopLyricWindow")
                }
            }
        }
    }

    androidx.compose.runtime.DisposableEffect(embeddedOnTv) {
        if (!embeddedOnTv) {
            VinylPlaybackEngine.setMainHubWindowOpen(true)
        }
        onDispose {
            if (!embeddedOnTv) {
                // Always mark Main Hub closed when disposed so Immersive Mode automatically reveals the minimal 5-button dock!
                VinylPlaybackEngine.setMainHubWindowOpen(false)
            }
        }
    }
    var currentTab by remember { mutableStateOf(externalTab ?: HubNavTab.COCKPIT) }
    LaunchedEffect(externalTab) {
        if (externalTab != null) {
            currentTab = externalTab
            isFullscreenPlaybackMode = false
        }
    }
    var showSourceLauncherSheet by remember { mutableStateOf(false) }
    var showPermissionGuideSheet by remember { mutableStateOf(false) }

    // In PICO Shared Space multi-window mode, toggling a switch in the side-by-side System Settings window
    // does NOT pause/resume our Spatial Window. Poll lightly while permission UI is open so status flips live!
    LaunchedEffect(showFirstUsePermissionDialog, showPermissionGuideSheet, showSourceLauncherSheet) {
        if (showFirstUsePermissionDialog || showPermissionGuideSheet || showSourceLauncherSheet) {
            while (true) {
                val audioNow = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
                if (audioNow && !hasLocalAudioPermission) {
                    viewModel.onEvent(VinylDeckEvent.RescanLocalMusic)
                }
                hasLocalAudioPermission = audioNow
                val notifNow = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName) ||
                    com.example.vinylplayer.p9cd2c29c.platform.MusicNotificationListenerService.isConnected.value
                if (notifNow != hasNotificationPermission) {
                    hasNotificationPermission = notifNow
                    VinylPlaybackEngine.refreshNotificationPermission()
                }
                delay(800L)
            }
        }
    }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2200L)
            toastMessage = null
        }
    }

    // Debug BroadcastReceiver for automated emulator visual iteration (only on primary hub window)
    val debugOpenSignal by ImmersiveStageBridge.debugOpenStageSignal.collectAsState()
    if (!embeddedOnTv) {
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != "com.example.vinylplayer.DEBUG_STAGE") return
                intent.getStringExtra("env")?.let { envName ->
                    runCatching { StageEnvironmentMode.valueOf(envName) }.getOrNull()?.let {
                        ImmersiveStageBridge.selectEnvironment(it)
                    }
                }
                intent.getStringExtra("eff")?.let { effName ->
                    runCatching { StageEffectMode.valueOf(effName) }.getOrNull()?.let {
                        ImmersiveStageBridge.selectEffect(it)
                    }
                }
                val cur = ImmersiveStageBridge.debugUiState.value
                val hidePanels = if (intent.hasExtra("hideUi")) intent.getBooleanExtra("hideUi", cur.hidePanels) else cur.hidePanels
                val yawOverride = if (intent.hasExtra("yaw")) intent.getFloatExtra("yaw", 0f) else cur.yawOverrideDeg
                val immOverride = if (intent.hasExtra("immersion")) intent.getFloatExtra("immersion", 100f) else cur.immersionOverridePercent
                val forceBeat = if (intent.hasExtra("beat")) intent.getBooleanExtra("beat", cur.forceActiveBeat) else cur.forceActiveBeat
                ImmersiveStageBridge.updateDebugUiState(
                    DebugStageUiState(
                        hidePanels = hidePanels,
                        yawOverrideDeg = yawOverride,
                        immersionOverridePercent = immOverride,
                        forceActiveBeat = forceBeat,
                    ),
                )
                if (intent.getBooleanExtra("open", false)) {
                    ImmersiveStageBridge.triggerDebugOpenStage()
                }
            }
        }
        val filter = IntentFilter("com.example.vinylplayer.DEBUG_STAGE")
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(debugOpenSignal) {
        if (debugOpenSignal > 0) {
            VinylPlaybackEngine.setImmersiveStageOpen(true)
            runCatching { spatialNavigator.closeWindowContainer("main") }
            runCatching { spatialNavigator.openStage(STAGE_CONCERT_ID, StageStyle.Mixed) }
        }
    }
    }

    // Preserve native Material.Regular glass background (no dark solid/alpha overlay on root)
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(if (embeddedOnTv) 12.dp else 16.dp),
    ) {
        // Spatial Audio Priority #2: Main Hub Panel takes over when 3D Player window is closed
        if (!embeddedOnTv) {
            com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.SpatialAudioAnchorView(
                isActive = uiState.isSpatialAudioEnabled && !uiState.isTurntableWindowOpen && uiState.isMainHubWindowOpen,
                soundfieldMode = uiState.spatialSoundfieldMode,
                tag = "MainHubSpatialAudioAnchor",
            )
        }
        if (showSplash) {
            SpatialSplashCard(
                onFinished = {
                    MainHubSplashSession.hasShownSplash = true
                    showSplash = false
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else if (isFullscreenPlaybackMode) {
            // ========================================================
            // NetEase-Style Fullscreen Immersive Playback View (Scheme B 2-Part Split)
            // ========================================================
            NetEaseFullscreenPlaybackView(
                uiState = uiState,
                onEvent = { viewModel.onEvent(it) },
                onBack = { isFullscreenPlaybackMode = false },
                onShowFeedback = { toastMessage = it },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // ========================================================
            // 3A SpatialUI Scheme B Glass Studio with Gaze-Following TabBar
            // ========================================================
            Box(
                modifier = Modifier.fillMaxSize(),
            ) {
                if (showSourceLauncherSheet || showPermissionGuideSheet || showFirstUsePermissionDialog) {
                    // Render Source Launcher / Permission Guide / First-Use Guide INLINE in Top Frosted Panel
                    // (keeps 16dp transparent MR gap + Bottom Mini Player Capsule, zero modal bleed-through!)
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x70C6CDD8), Color(0x58B4BCC8)),
                                    ),
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(24.dp)),
                        ) {
                            when {
                                showFirstUsePermissionDialog -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(28.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .width(660.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(22.dp))
                                                .padding(24.dp),
                                            verticalArrangement = Arrangement.spacedBy(16.dp),
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "欢迎使用 声境 · AuraDeck",
                                                    style = PicoTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                )
                                                Text(
                                                    text = "首次使用建议先开启以下两项系统权限，确保本地音乐扫描与外部歌词联动正常工作：",
                                                    style = PicoTheme.typography.bodyMedium,
                                                    color = Color.White.copy(alpha = 0.88f),
                                                )
                                            }

                                            PermissionStatusRow(
                                                title = "本地音频读取权限",
                                                subtitle = "扫描 PICO 内存文件夹中的离线音乐与 .lrc 歌词",
                                                isGranted = hasLocalAudioPermission,
                                                actionLabel = "一键授权",
                                                onAction = requestAudioPermission,
                                            )

                                            PermissionStatusRow(
                                                title = "媒体通知监听权限",
                                                subtitle = "联动汽水音乐 / 网易云音乐 / QQ 音乐同步歌名、歌词、封面与切歌",
                                                isGranted = effectiveNotificationPermission,
                                                actionLabel = "前往开启",
                                                onAction = { viewModel.onEvent(VinylDeckEvent.GrantNotificationAccess) },
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color.White.copy(alpha = 0.18f))
                                                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            prefs.edit().putBoolean("first_launch_permission_prompted", true).apply()
                                                            showFirstUsePermissionDialog = false
                                                        }
                                                        .padding(horizontal = 16.dp, vertical = 9.dp),
                                                ) {
                                                    Text(
                                                        text = "稍后再说",
                                                        style = PicoTheme.typography.labelLarge,
                                                        color = Color.White,
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color(0xFF38BDF8).copy(alpha = 0.78f))
                                                        .border(1.dp, Color.White.copy(alpha = 0.60f), RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            prefs.edit().putBoolean("first_launch_permission_prompted", true).apply()
                                                            showFirstUsePermissionDialog = false
                                                        }
                                                        .padding(horizontal = 20.dp, vertical = 9.dp),
                                                ) {
                                                    Text(
                                                        text = if (hasLocalAudioPermission && uiState.permissionGranted) {
                                                            "全部就绪，开始使用"
                                                        } else {
                                                            "完成并进入"
                                                        },
                                                        style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                showPermissionGuideSheet -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(22.dp),
                                    ) {
                                        PermissionGuidePanel(
                                            showResetConfirmDialog = uiState.showResetConfirmDialog,
                                            resetConfirmation = uiState.resetConfirmation,
                                            onReturnToDeck = { showPermissionGuideSheet = false },
                                            onGrantNotificationAccess = { viewModel.onEvent(VinylDeckEvent.GrantNotificationAccess) },
                                            onRefreshPermissionGuide = { viewModel.onEvent(VinylDeckEvent.GoPermissionGuide) },
                                            onLaunchBackgroundSource = { viewModel.onEvent(VinylDeckEvent.LaunchBackgroundSource) },
                                            onRequestResetSessionConfirm = { viewModel.onEvent(VinylDeckEvent.RequestResetSessionConfirm) },
                                            onDismissResetSessionConfirm = { viewModel.onEvent(VinylDeckEvent.DismissResetSessionConfirm) },
                                            onConfirmResetSession = { viewModel.onEvent(VinylDeckEvent.ConfirmResetSession) },
                                            hasLocalAudioPermission = hasLocalAudioPermission,
                                            isNotificationPermissionGranted = effectiveNotificationPermission,
                                            onRequestLocalAudioPermission = requestAudioPermission,
                                        )
                                    }
                                }

                                showSourceLauncherSheet -> {
                                    SourceLauncherPanel(
                                        sourceSessionStatus = uiState.sourceSessionStatus,
                                        installedOnlyMode = uiState.installedOnlyMode,
                                        defaultFallbackPackage = uiState.defaultFallbackPackage,
                                        installedPlayers = uiState.installedPlayers,
                                        onReturnToDeck = { showSourceLauncherSheet = false },
                                        onOpenPermissionFromLauncher = {
                                            showSourceLauncherSheet = false
                                            showPermissionGuideSheet = true
                                        },
                                        onLaunchNeteaseApp = { viewModel.onEvent(VinylDeckEvent.LaunchNeteaseApp) },
                                        onLaunchQqMusicApp = { viewModel.onEvent(VinylDeckEvent.LaunchQqMusicApp) },
                                        onLaunchSodaMusicApp = { viewModel.onEvent(VinylDeckEvent.LaunchSodaMusicApp) },
                                        onLaunchCustomPackage = { pkg -> viewModel.onEvent(VinylDeckEvent.LaunchCustomPackage(pkg)) },
                                        onWakeActiveSource = { viewModel.onEvent(VinylDeckEvent.LaunchBackgroundSource) },
                                        isPermissionGranted = effectiveNotificationPermission,
                                        activeSourceName = uiState.activeSourceName,
                                        onOpenNotificationPermission = { viewModel.onEvent(VinylDeckEvent.GrantNotificationAccess) },
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        BottomMiniPlayerCapsule(
                            uiState = uiState,
                            onEvent = { viewModel.onEvent(it) },
                            onEnterFullscreenPlayback = {
                                showSourceLauncherSheet = false
                                showPermissionGuideSheet = false
                                showFirstUsePermissionDialog = false
                                isFullscreenPlaybackMode = true
                            },
                            onShowFeedback = { toastMessage = it },
                        )
                    }
                } else {
                    val (hubTopGlass, hubBottomGlass) = rememberAnimatedFrostedGlassColors(
                    trackTitle = uiState.trackTitle,
                    customCoverBytes = uiState.customCoverBytes,
                )
                when (currentTab) {
                    HubNavTab.COCKPIT -> CockpitTabView(
                        uiState = uiState,
                        onEvent = { viewModel.onEvent(it) },
                        onEnterFullscreenPlayback = { isFullscreenPlaybackMode = true },
                        onOpenSourceLauncher = { showSourceLauncherSheet = true },
                        onOpenSettings = {
                            currentTab = HubNavTab.SPATIAL
                            onExternalTabChange?.invoke(HubNavTab.SPATIAL)
                        },
                        onShowFeedback = { toastMessage = it },
                        hasLocalAudioPermission = hasLocalAudioPermission,
                        onRequestLocalAudioPermission = requestAudioPermission,
                        onOpenNotificationPermission = { viewModel.onEvent(VinylDeckEvent.GrantNotificationAccess) },
                    )
                    HubNavTab.GALLERY -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.verticalGradient(listOf(hubTopGlass, hubBottomGlass)))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                            .padding(18.dp),
                    ) {
                        val selectedEnv by ImmersiveStageBridge.selectedEnvironment.collectAsState()
                        val visualScope = rememberCoroutineScope()
                        GalleryTabView(
                            selectedModel = uiState.selectedVisualModel,
                            onSelectModel = { model ->
                                viewModel.onEvent(VinylDeckEvent.SwitchVisualModel(model))
                                ImmersiveStageBridge.selectEffect(StageEffectMode.NONE)
                                visualScope.launch(Dispatchers.Main.immediate) {
                                    if (!uiState.isTurntableWindowOpen) {
                                        VinylPlaybackEngine.setTurntableWindowOpen(true)
                                        runCatching { spatialNavigator.openWindowContainer(TURNTABLE_WINDOW_ID, "turntable-tag") }
                                    }
                                    if (selectedEnv == StageEnvironmentMode.REAL_MR && uiState.isImmersiveStageOpen) {
                                        VinylPlaybackEngine.setImmersiveStageOpen(false)
                                        runCatching { spatialNavigator.closeStage() }
                                    }
                                }
                                toastMessage = "已切换 3D 播放器：${model.displayName}"
                            },
                        )
                    }
                    HubNavTab.STAGE -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.verticalGradient(listOf(hubTopGlass, hubBottomGlass)))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                            .padding(18.dp),
                    ) {
                        val selectedEnv by ImmersiveStageBridge.selectedEnvironment.collectAsState()
                        val stageScope = rememberCoroutineScope()
                        StageGalleryTabView(
                            selectedEnvironment = selectedEnv,
                            isStageOpen = uiState.isImmersiveStageOpen,
                            onSelectEnvironment = { env ->
                                ImmersiveStageBridge.selectEnvironment(env)
                                stageScope.launch(Dispatchers.Main.immediate) {
                                    if (env.isPureVr) {
                                        if (!uiState.isImmersiveStageOpen) {
                                            VinylPlaybackEngine.setImmersiveStageOpen(true)
                                            runCatching { spatialNavigator.openStage(STAGE_CONCERT_ID, StageStyle.Mixed) }
                                        }
                                        // Indigo Den hosts the live interactive Main Hub right on its cinema TV,
                                        // so close the redundant floating desktop "main" window!
                                        if (env == StageEnvironmentMode.INDIGO_DEN_VR && !embeddedOnTv) {
                                            VinylPlaybackEngine.setMainHubWindowOpen(false)
                                            runCatching { spatialNavigator.closeWindowContainer("main") }
                                            runCatching { spatialNavigator.closeWindowContainer(MAIN_HUB_SUMMON_ID) }
                                        }
                                        toastMessage = "已切换沉浸环境：${env.shortLabel}"
                                    } else {
                                        // Back to real-world MR passthrough; reopen floating "main" if coming from TV hub
                                        if (embeddedOnTv) {
                                            VinylPlaybackEngine.setMainHubWindowOpen(true)
                                            runCatching { spatialNavigator.openWindowContainer("main", "main-tag") }
                                        }
                                        if (uiState.isImmersiveStageOpen) {
                                            VinylPlaybackEngine.setImmersiveStageOpen(false)
                                            runCatching { spatialNavigator.closeStage() }
                                        }
                                        toastMessage = "已切回现实 MR 环境"
                                    }
                                }
                            },
                        )
                    }
                    HubNavTab.SPATIAL -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.verticalGradient(listOf(hubTopGlass, hubBottomGlass)))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                            .padding(18.dp),
                    ) {
                        SpatialSettingsTabView(
                            uiState = uiState,
                            onEvent = { viewModel.onEvent(it) },
                            onOpenPermissionGuide = { showPermissionGuideSheet = true },
                            onShowFeedback = { toastMessage = it },
                            hasLocalAudioPermission = hasLocalAudioPermission,
                            onRequestLocalAudioPermission = requestAudioPermission,
                            onOpenNotificationPermission = { viewModel.onEvent(VinylDeckEvent.GrantNotificationAccess) },
                        )
                    }
                }
                }
            }
        }

        // Keep Left Floating Vertical Navigation Rail hidden during splash and on TV (TV uses dedicated horizontal bar below screen)
        if (!embeddedOnTv && !showSplash && !showSourceLauncherSheet && !showPermissionGuideSheet && !showFirstUsePermissionDialog) {
            val (railTopGlass, railBottomGlass) = rememberAnimatedFrostedGlassColors(
                trackTitle = uiState.trackTitle,
                customCoverBytes = uiState.customCoverBytes,
            )
            Augment(
                anchor = NormalizedPoint3D(0f, 0.5f, 0f),
                alignment = AugmentContentAlignment.CenterRight,
                offset = DpOffset3D((-28).dp, 0.dp, 32.dp),
                enableMaterialBackground = false,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(railTopGlass, railBottomGlass),
                            ),
                        )
                        .border(1.dp, Color(0x4DFFFFFF), RoundedCornerShape(28.dp))
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                ) {
                    HubNavTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color.White.copy(alpha = 0.28f)
                                    else Color.White.copy(alpha = 0.08f),
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color.White.copy(alpha = 0.65f) else Color.Transparent,
                                    CircleShape,
                                )
                                .clickable {
                                    isFullscreenPlaybackMode = false
                                    currentTab = tab
                                    onExternalTabChange?.invoke(tab)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(tab.iconRes),
                                contentDescription = tab.label,
                                tint = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Right Floating Local Playlist Augment anchored to MainHubWindow right edge
        // Never overlap on top of the main Local Music list when already viewing Cockpit!
        if (uiState.isLocalPlaylistWindowOpen && uiState.isLocalSource &&
            (isFullscreenPlaybackMode || currentTab != HubNavTab.COCKPIT) &&
            !showSourceLauncherSheet && !showPermissionGuideSheet && !showFirstUsePermissionDialog
        ) {
            Augment(
                anchor = NormalizedPoint3D(1f, 0.5f, 0f),
                alignment = AugmentContentAlignment.CenterLeft,
                offset = DpOffset3D((-12).dp, 0.dp, 60.dp),
                enableMaterialBackground = false,
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 28.dp),
                ) {
                    LocalPlaylistStandaloneWindow(
                        modifier = Modifier
                            .width(380.dp)
                            .height(640.dp)
                            .rotate3D(
                                degree = -18f,
                                axis = RotationAxis3D.Y,
                                pivot = NormalizedPoint3D.Center,
                            ),
                    )
                }
            }
        }

        // Spatial Toast Feedback Pill
        AnimatedVisibility(
            visible = toastMessage != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x99C6CDD8))
                    .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Text(
                    text = toastMessage.orEmpty(),
                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }
        }
    }
}

/**
 * NetEase Cloud Music Style Fullscreen Immersive Playback Mode (Scheme B 2-Part Split).
 *
 * Top Frosted Glass Panel: Header + Left large rotating vinyl record + Right scrolling lyrics.
 * Middle: 16dp completely transparent MR passthrough gap.
 * Bottom: Reused floating BottomMiniPlayerCapsule.
 */
@Composable
private fun NetEaseFullscreenPlaybackView(
    uiState: VinylDeckUiState,
    onEvent: (VinylDeckEvent) -> Unit,
    onBack: () -> Unit,
    onShowFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Synchronized platter rotation clock (matches 3D turntable angle & speed)
    var discRotationAngle by remember { mutableFloatStateOf(SharedPlatterClock.currentAngleDeg(uiState.isPlaying)) }
    LaunchedEffect(uiState.isPlaying) {
        while (uiState.isPlaying) {
            withFrameNanos {
                discRotationAngle = SharedPlatterClock.currentAngleDeg(true)
            }
        }
        discRotationAngle = SharedPlatterClock.currentAngleDeg(false)
    }

    // Keep previous cover until next track's cover finishes loading
    var displayedCoverBytes by remember { mutableStateOf<ByteArray?>(uiState.customCoverBytes) }
    LaunchedEffect(uiState.trackTitle, uiState.customCoverBytes) {
        val bytes = uiState.customCoverBytes
        if (bytes != null && bytes.isNotEmpty()) {
            displayedCoverBytes = bytes
        } else {
            kotlinx.coroutines.delay(900L)
            displayedCoverBytes = null
        }
    }

    val coverThemePair = remember(displayedCoverBytes) {
        extractFrostedGlassThemeColors(displayedCoverBytes)
    }
    val topGlassColor by animateColorAsState(
        targetValue = coverThemePair?.first ?: Color(0x70C6CDD8),
        animationSpec = tween(durationMillis = 650),
        label = "FullscreenTopGlassColor",
    )
    val bottomGlassColor by animateColorAsState(
        targetValue = coverThemePair?.second ?: Color(0x58B4BCC8),
        animationSpec = tween(durationMillis = 650),
        label = "FullscreenBottomGlassColor",
    )

    Column(modifier = modifier.fillMaxSize()) {
        // ============================================================
        // TOP FROSTED GLASS PANEL (Header + Vinyl Cover + Waterfall Lyrics)
        // ============================================================
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(topGlassColor, bottomGlassColor),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Top Bar (Fixed 48.dp height matching CockpitTabView for identical layout)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Button(
                    onClick = onBack,
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White,
                    ),
                ) {
                    Text("返回列表")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (uiState.isLocalSource) {
                        Button(
                            onClick = { onEvent(VinylDeckEvent.ToggleSpatialAudio) },
                            size = ButtonDefaults.Small,
                            colors = if (uiState.isSpatialAudioEnabled) {
                                ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF06B6D4).copy(alpha = 0.55f),
                                    contentColor = Color.White,
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White,
                                )
                            },
                        ) {
                            Text(if (uiState.isSpatialAudioEnabled) "3D空间音频 [开]" else "空间音频 [关]")
                        }
                    }
                }
            }

            // 2. Middle Content: Shared NetEase-style Left Vinyl + Animated Tonearm | Right Song Info + Waterfall Lyrics
            NetEaseDetailedPlaybackContent(
                uiState = uiState,
                discRotationAngle = discRotationAngle,
                displayedCoverBytes = displayedCoverBytes,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }

        // ============================================================
        // 16dp TRANSPARENT MR PASSTHROUGH GAP
        // ============================================================
        Spacer(modifier = Modifier.height(16.dp))

        // ============================================================
        // BOTTOM SEPARATED FLOATING MINI PLAYER CAPSULE
        // ============================================================
        BottomMiniPlayerCapsule(
            uiState = uiState,
            onEvent = onEvent,
            onEnterFullscreenPlayback = onBack,
            onShowFeedback = onShowFeedback,
        )
    }
}

@Composable
internal fun NetEaseDetailedPlaybackContent(
    uiState: VinylDeckUiState,
    discRotationAngle: Float,
    displayedCoverBytes: ByteArray?,
    modifier: Modifier = Modifier,
) {
    val tonearmAngleDeg by animateFloatAsState(
        targetValue = if (uiState.isPlaying) 0f else -26f,
        animationSpec = tween(durationMillis = 420),
        label = "TonearmAngle",
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        // Left Half: High-precision 3D Vinyl Disc & Articulated Tonearm Needle
        Box(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            MainHub3DVinylDisc(
                isPlaying = uiState.isPlaying,
                trackTitle = uiState.trackTitle,
                trackArtist = uiState.trackArtist,
                activeSourceId = uiState.activeSourceId,
                coverHue = uiState.coverHue,
                displayedCoverBytes = displayedCoverBytes,
            )
        }

        // Right Half: NetEase-style Song Title / Album / Artist Header + Waterfall Scrolling Lyrics
        Column(
            modifier = Modifier
                .weight(1.15f)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Top,
        ) {
            Text(
                text = uiState.trackTitle.ifBlank { "未播放歌曲" },
                style = PicoTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "专辑: ${uiState.trackAlbum.ifBlank { "未知专辑" }}    歌手: ${uiState.trackArtist.ifBlank { "未知歌手" }}",
                style = PicoTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (uiState.lyrics.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = uiState.carAvrcpLine.ifBlank { "暂无滚动歌词" },
                            style = PicoTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.88f),
                        )
                        Text(
                            text = "当前曲目未匹配到多行 LRC 歌词，请在音乐 App 中开启车载蓝牙歌词",
                            style = PicoTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f),
                        )
                    }
                } else {
                    val listState = rememberLazyListState()
                    val activeIndex = remember(uiState.lyrics) {
                        uiState.lyrics.indexOfFirst { it.state == LyricLineState.ACTIVE }
                    }

                    LaunchedEffect(activeIndex) {
                        if (activeIndex >= 0) {
                            val targetIndex = maxOf(0, activeIndex - 2)
                            listState.animateScrollToItem(targetIndex)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        itemsIndexed(uiState.lyrics) { _, line ->
                            val isActive = line.state == LyricLineState.ACTIVE
                            Text(
                                text = line.text,
                                style = if (isActive) {
                                    PicoTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                    )
                                } else {
                                    PicoTheme.typography.bodyLarge.copy(
                                        fontSize = 16.sp,
                                    )
                                },
                                color = if (isActive) {
                                    uiState.selectedLyricColorTheme.primaryColor
                                } else {
                                    Color.White.copy(alpha = 0.68f)
                                },
                                textAlign = TextAlign.Start,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingCenterCard(
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    trackElapsed: String,
    isPlaying: Boolean,
    systemVolume: Int,
    isLocalSource: Boolean = false,
    isSpatialAudioEnabled: Boolean,
    selectedSourceIndex: Int,
    customCoverBytes: ByteArray?,
    hasLyrics: Boolean,
    onTogglePlayPause: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleSpatialAudio: () -> Unit,
    onSelectMusicSource: (Int) -> Unit,
    onEnterFullscreenPlayback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x78C6CDD8), Color(0x60B4BCC8)),
                ),
            )
            .border(1.dp, Color(0x4DFFFFFF), RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top Row: Album Cover + Song Meta + Source Switcher + Fullscreen Entry
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Vinyl Cover Art Thumbnail (Clickable to enter NetEase Fullscreen Mode)
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color(0x4DFFFFFF), RoundedCornerShape(12.dp))
                        .clickable(onClick = onEnterFullscreenPlayback),
                    contentAlignment = Alignment.Center,
                ) {
                    if (customCoverBytes != null && customCoverBytes.isNotEmpty()) {
                        val bitmap = remember(customCoverBytes) {
                            android.graphics.BitmapFactory.decodeByteArray(
                                customCoverBytes, 0, customCoverBytes.size
                            )?.asImageBitmap()
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = "专辑封面",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            CoverFallbackIcon()
                        }
                    } else {
                        CoverFallbackIcon()
                    }
                }

                // Title + Artist + Time
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = trackTitle,
                            style = PicoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Badge(badgeSize = BadgeDefaults.Small) {
                            Text(if (hasLyrics) "歌词已同步" else "伴奏无歌词")
                        }
                    }

                    Text(
                        text = "$trackArtist  ·  $trackAlbum",
                        style = PicoTheme.typography.bodyMedium,
                        color = Color(0xFFD1D5DB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = "播放时间：$trackElapsed",
                        style = PicoTheme.typography.bodySmall,
                        color = Color(0xFFFFB84D),
                    )
                }

                // NetEase Fullscreen Playback Button & Source Switcher
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onEnterFullscreenPlayback,
                        size = ButtonDefaults.Small,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFB84D)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_launch_external),
                                contentDescription = null,
                                tint = Color(0xFFFFB84D),
                                modifier = Modifier.size(13.dp),
                            )
                            Text(text = "播放器模式", color = Color(0xFFFFB84D))
                        }
                    }

                    val sources = listOf("网易云", "QQ 音乐", "本地")
                    SegmentControl(modifier = Modifier.width(220.dp)) {
                        sources.forEachIndexed { idx, title ->
                            SegmentItem(
                                selected = selectedSourceIndex == idx,
                                onClick = { onSelectMusicSource(idx) },
                                title = { Text(title, maxLines = 1) },
                            )
                        }
                    }
                }
            }

            // Middle Row: Transport Controls + Volume + Spatial Audio
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Playback Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconButton(
                        onClick = onPreviousTrack,
                        size = IconButtonDefaults.Regular,
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_player_previous), contentDescription = "上一首")
                    }

                    ToggleIconButton(
                        checked = isPlaying,
                        onCheckedChange = { onTogglePlayPause() },
                        size = ToggleIconButtonDefaults.Max,
                    ) {
                        Icon(
                            painter = painterResource(if (isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play),
                            contentDescription = if (isPlaying) "暂停" else "播放",
                        )
                    }

                    IconButton(
                        onClick = onNextTrack,
                        size = IconButtonDefaults.Regular,
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_player_next), contentDescription = "下一首")
                    }
                }

                // 3D Spatial Audio Switch (Only displayed for local music)
                if (isLocalSource) {
                    Button(
                        onClick = onToggleSpatialAudio,
                        size = ButtonDefaults.Small,
                        colors = if (isSpatialAudioEnabled) {
                            ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2E6B4F),
                                contentColor = Color.White,
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                    ) {
                        Text(if (isSpatialAudioEnabled) "🎧 3D空间音频 [开启]" else "🎧 空间音频 [关闭]")
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverFallbackIcon() {
    Image(
        painter = painterResource(id = R.drawable.default_album_cover),
        contentDescription = "默认专辑封面",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun LocalSongItemRow(
    song: LocalSongItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) Color(0x33FFB84D) else Color(0x1AFFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isCurrent && isPlaying) Color(0xFFFFB84D) else Color(0x4DFFFFFF)),
            )
            val durationFormatted = remember(song.durationMs) {
                val min = (song.durationMs / 1000) / 60
                val sec = (song.durationMs / 1000) % 60
                "%02d:%02d".format(min, sec)
            }
            Column {
                Text(
                    text = song.title,
                    style = PicoTheme.typography.bodyMedium.copy(fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal),
                    color = if (isCurrent) Color(0xFFFFB84D) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${song.artist}  ·  $durationFormatted",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = Color(0xFF9CA3AF),
                    maxLines = 1,
                )
            }
        }
        if (isCurrent) {
            Badge(badgeSize = BadgeDefaults.Small) {
                Text(if (isPlaying) "正在播放" else "已暂停")
            }
        }
    }
}

@Composable
private fun CockpitStatusPill(
    icon: String,
    name: String,
    stateText: String,
    isActive: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) Color(0x2637D67A) else Color(0x1AFFFFFF))
            .padding(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = icon, fontSize = 14.sp)
                Text(
                    text = name,
                    style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
            Text(
                text = stateText,
                style = PicoTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = if (isActive) Color(0xFF6AE39B) else Color(0xFF9CA3AF),
            )
        }
    }
}

/**
 * Holds the previous cover's frosted glass theme colors while the next song's cover is loading,
 * preventing any flash back to the default gray theme between track transitions.
 */
@Composable
internal fun rememberAnimatedFrostedGlassColors(
    trackTitle: String,
    customCoverBytes: ByteArray?,
): Pair<Color, Color> {
    var stableCoverBytes by remember { mutableStateOf<ByteArray?>(customCoverBytes) }
    LaunchedEffect(trackTitle, customCoverBytes) {
        if (customCoverBytes != null && customCoverBytes.isNotEmpty()) {
            stableCoverBytes = customCoverBytes
        } else {
            kotlinx.coroutines.delay(900L)
            stableCoverBytes = null
        }
    }
    val themePair = remember(stableCoverBytes) {
        extractFrostedGlassThemeColors(stableCoverBytes)
    }
    val topColor by animateColorAsState(
        targetValue = themePair?.first ?: Color(0x50C6CDD8),
        animationSpec = tween(durationMillis = 650),
        label = "FrostedTopGlass",
    )
    val bottomColor by animateColorAsState(
        targetValue = themePair?.second ?: Color(0x3CB4BCC8),
        animationSpec = tween(durationMillis = 650),
        label = "FrostedBottomGlass",
    )
    return topColor to bottomColor
}

/**
 * Extracts a NetEase-style dominant color pair from album cover bytes,
 * keeping translucent frosted glass alpha so MR passthrough remains preserved.
 */
internal fun extractFrostedGlassThemeColors(coverBytes: ByteArray?): Pair<Color, Color>? {
    if (coverBytes == null || coverBytes.isEmpty()) return null
    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 8 }
    val bmp = runCatching {
        android.graphics.BitmapFactory.decodeByteArray(coverBytes, 0, coverBytes.size, opts)
    }.getOrNull() ?: return null

    var sumR = 0L
    var sumG = 0L
    var sumB = 0L
    var count = 0L
    var fallbackR = 0L
    var fallbackG = 0L
    var fallbackB = 0L
    var fallbackCount = 0L

    val hsv = FloatArray(3)
    for (y in 0 until bmp.height step 2) {
        for (x in 0 until bmp.width step 2) {
            val px = bmp.getPixel(x, y)
            val r = android.graphics.Color.red(px)
            val g = android.graphics.Color.green(px)
            val b = android.graphics.Color.blue(px)
            fallbackR += r
            fallbackG += g
            fallbackB += b
            fallbackCount++

            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            if (hsv[1] >= 0.18f && hsv[2] in 0.15f..0.88f) {
                sumR += r
                sumG += g
                sumB += b
                count++
            }
        }
    }
    bmp.recycle()

    val avgR: Int
    val avgG: Int
    val avgB: Int
    if (count > 0L) {
        avgR = (sumR / count).toInt()
        avgG = (sumG / count).toInt()
        avgB = (sumB / count).toInt()
    } else if (fallbackCount > 0L) {
        avgR = (fallbackR / fallbackCount).toInt()
        avgG = (fallbackG / fallbackCount).toInt()
        avgB = (fallbackB / fallbackCount).toInt()
    } else {
        return null
    }

    android.graphics.Color.RGBToHSV(avgR, avgG, avgB, hsv)
    val topHsv = floatArrayOf(hsv[0], hsv[1].coerceIn(0.28f, 0.70f), 0.44f)
    val botHsv = floatArrayOf(hsv[0], hsv[1].coerceIn(0.28f, 0.72f), 0.28f)
    val topInt = android.graphics.Color.HSVToColor(0x68, topHsv) // ~41% airy frosted glass alpha
    val botInt = android.graphics.Color.HSVToColor(0x52, botHsv) // ~32% airy frosted glass alpha
    return Color(topInt) to Color(botInt)
}
