package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.windows

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.STAGE_CONCERT_ID
import com.example.vinylplayer.p9cd2c29c.TURNTABLE_WINDOW_ID
import com.example.vinylplayer.p9cd2c29c.platform.VinylDeckViewModelFactory
import com.example.vinylplayer.p9cd2c29c.platform.VinylPlaybackEngine
import com.example.vinylplayer.p9cd2c29c.platform.VisualizerFrame
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.HubNavTab
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.MainHubCenterScreen
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VinylDeckEvent
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VinylDeckViewModel
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.DebugStageUiState
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.ImmersiveStageBridge
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.ImmersiveStageScene
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.StageEffectMode
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.StageEnvironmentMode
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.buildStageEffect
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.buildStageEnvironment
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components.stageTransformOf
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.rememberAnimatedFrostedGlassColors
import com.pico.spatial.core.ecs.AnchorEntity
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.anchor.AnchorTarget
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.sense.base.AnchorUpdate
import com.pico.spatial.sense.base.SemanticLabelType
import com.pico.spatial.sense.base.TrackingState
import com.pico.spatial.sense.plane.PlaneAnchor
import com.pico.spatial.sense.plane.PlaneOrientation
import com.pico.spatial.sense.plane.PlaneTrackingManager
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleIconButton
import com.pico.spatial.ui.design.ToggleIconButtonDefaults
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTransformGesture
import com.pico.spatial.ui.foundation.vibrant.Vibrant
import com.pico.spatial.ui.foundation.vibrant.withVibrant
import com.pico.spatial.ui.graphics.Vibrant
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.StageStyle
import com.pico.spatial.ui.platform.containers.closeStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun DebugStageBroadcastHook() {
    val context = LocalContext.current
    val spatialNavigator = LocalSpatialNavigator.current
    val debugOpenSignal by ImmersiveStageBridge.debugOpenStageSignal.collectAsState()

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
                val forceBeat = if (intent.hasExtra("beat")) intent.getBooleanExtra("beat", cur.forceActiveBeat) else cur.forceActiveBeat
                ImmersiveStageBridge.updateDebugUiState(
                    DebugStageUiState(
                        hidePanels = hidePanels,
                        yawOverrideDeg = yawOverride,
                        immersionOverridePercent = null,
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
            runCatching { spatialNavigator.closeWindowContainer(TURNTABLE_WINDOW_ID) }
            runCatching { spatialNavigator.openStage(STAGE_CONCERT_ID, StageStyle.Mixed) }
        }
    }
}

@Composable
fun ImmersiveMusicStageWindow(
    modifier: Modifier = Modifier,
    viewModel: VinylDeckViewModel = viewModel(factory = VinylDeckViewModelFactory()),
) {
    val state by viewModel.state.collectAsState()
    val currentEnv by ImmersiveStageBridge.selectedEnvironment.collectAsState()
    val currentEffect by ImmersiveStageBridge.selectedEffect.collectAsState()
    val debugUi by ImmersiveStageBridge.debugUiState.collectAsState()
    val scope = rememberCoroutineScope()
    val spatialNavigator = LocalSpatialNavigator.current
    val context = LocalContext.current
    DebugStageBroadcastHook()

    // Same dynamic frosted-glass palette as Main Hub & Left Navigation Rail, synced live with song album cover!
    val (dockTopGlass, dockBottomGlass) = rememberAnimatedFrostedGlassColors(
        trackTitle = state.trackTitle,
        customCoverBytes = state.customCoverBytes,
    )

    var stageOriginEntity by remember { mutableStateOf<Entity?>(null) }
    var headAnchorEntity by remember { mutableStateOf<Entity?>(null) }
    var userAnchorRoot by remember { mutableStateOf<Entity?>(null) }
    var sceneYawPivot by remember { mutableStateOf<Entity?>(null) }
    var envContainerRoot by remember { mutableStateOf<Entity?>(null) }
    var effectContainerRoot by remember { mutableStateOf<Entity?>(null) }
    var dockPanelEntity by remember { mutableStateOf<Entity?>(null) }
    var cinemaTvPanelEntity by remember { mutableStateOf<Entity?>(null) }
    var cinemaTvNavBarEntity by remember { mutableStateOf<Entity?>(null) }
    var cinemaTvScale by remember { mutableFloatStateOf(3.74f / 0.93f) }
    var showTvMainHub by remember { mutableStateOf(true) }
    var tvNavTab by remember { mutableStateOf(HubNavTab.COCKPIT) }

    var activeEnvScene by remember { mutableStateOf<ImmersiveStageScene?>(null) }
    var activeEffectScene by remember { mutableStateOf<ImmersiveStageScene?>(null) }

    var baseForwardX by remember { mutableFloatStateOf(0f) }
    var baseForwardZ by remember { mutableFloatStateOf(-1f) }
    var userYawOffsetDeg by remember { mutableFloatStateOf(0f) }

    // Live floor height detected by PICO Spatial Sense PlaneTrackingManager (same strategy as eTango 词咒对决)
    var detectedFloorY by remember { mutableFloatStateOf(0f) }
    var alignedAnchorX by remember { mutableFloatStateOf(0f) }
    var alignedAnchorZ by remember { mutableFloatStateOf(0f) }
    var alignedBaseYawDeg by remember { mutableFloatStateOf(0f) }
    var latestHeadY by remember { mutableFloatStateOf(1.28f) }
    var startedPlaneTracking by remember { mutableStateOf(false) }

    val spatialDataPermission = "com.picovr.permission.SPATIAL_DATA"
    var hasSpatialDataPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, spatialDataPermission) == PackageManager.PERMISSION_GRANTED,
        )
    }

    LaunchedEffect(Unit) {
        if (!hasSpatialDataPermission) {
            val activity = context as? Activity
            if (activity != null) {
                runCatching {
                    ActivityCompat.requestPermissions(activity, arrayOf(spatialDataPermission), 1002)
                }
            }
            // Poll briefly in case user grants permission on the system dialog while Stage is open
            for (i in 0 until 20) {
                delay(500L)
                if (ContextCompat.checkSelfPermission(context, spatialDataPermission) == PackageManager.PERMISSION_GRANTED) {
                    hasSpatialDataPermission = true
                    break
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (startedPlaneTracking) {
                startedPlaneTracking = false
                runCatching { PlaneTrackingManager.stop() }
            }
        }
    }

    LaunchedEffect(debugUi.yawOverrideDeg, sceneYawPivot) {
        val yaw = debugUi.yawOverrideDeg ?: return@LaunchedEffect
        val pivot = sceneYawPivot ?: return@LaunchedEffect
        userYawOffsetDeg = yaw
        pivot.components.set(stageTransformOf(rot = EulerAngles(0f, yaw, 0f)))
    }

    val isWallHubEnv = currentEnv == StageEnvironmentMode.INDIGO_DEN_VR
    val wallHubPos = Vector3(0.02f, 1.63f, -4.272f)
    val wallHubNavBarPos = Vector3(0.02f, 0.54f, -3.84f)
    val wallHubTargetWidthM = 3.74f

    LaunchedEffect(cinemaTvPanelEntity, cinemaTvNavBarEntity, currentEnv, cinemaTvScale, showTvMainHub, debugUi.hidePanels) {
        val showOnTv = isWallHubEnv && showTvMainHub && !debugUi.hidePanels
        val showNavBar = isWallHubEnv && !debugUi.hidePanels
        cinemaTvPanelEntity?.let { tvEntity ->
            val s = if (showOnTv) cinemaTvScale else 0.0001f
            tvEntity.components.set(
                stageTransformOf(
                    pos = wallHubPos,
                    rot = EulerAngles(0f, 0f, 0f),
                    scale = Vector3(s, s, s),
                ),
            )
        }
        cinemaTvNavBarEntity?.let { navEntity ->
            val navScale = if (showNavBar) cinemaTvScale * 0.88f else 0.0001f
            navEntity.components.set(
                stageTransformOf(
                    pos = wallHubNavBarPos,
                    rot = EulerAngles(-8f, 0f, 0f),
                    scale = Vector3(navScale, navScale, navScale),
                ),
            )
        }
    }

    // Auto-align stage horizontally to user's live position & forward gaze while locking Y=0f to PICO real physical floor
    LaunchedEffect(headAnchorEntity, stageOriginEntity, userAnchorRoot, sceneYawPivot) {
        val camAnchor = headAnchorEntity ?: return@LaunchedEffect
        val origin = stageOriginEntity ?: return@LaunchedEffect
        val anchorRoot = userAnchorRoot ?: return@LaunchedEffect
        val yawPivot = sceneYawPivot ?: return@LaunchedEffect

        var aligned = false
        for (attempt in 0 until 25) {
            val pose = runCatching {
                val headPos = camAnchor.convertPositionTo(Vector3(0f, 0f, 0f), origin)
                val headRot = camAnchor.convertRotationTo(Quat.identity(), origin).normalize()
                if (!headPos.x.isFinite() || !headPos.y.isFinite() || !headPos.z.isFinite() ||
                    !headRot.x.isFinite() || !headRot.y.isFinite() || !headRot.z.isFinite() || !headRot.w.isFinite()
                ) {
                    null
                } else if (attempt < 4 && hypot(headPos.x, headPos.z) < 0.005f && kotlin.math.abs(headPos.y) < 0.05f) {
                    null
                } else {
                    headPos to headRot
                }
            }.getOrNull()

            if (pose != null) {
                val (headPos, headRot) = pose
                val gaze = headRot.rotateVector(Vector3(0f, 0f, -1f))
                val gLen = hypot(gaze.x, gaze.z)
                val gx = if (gLen > 1e-3f) gaze.x / gLen else 0f
                val gz = if (gLen > 1e-3f) gaze.z / gLen else -1f

                val rawYaw = Math.toDegrees(atan2((-gx).toDouble(), (-gz).toDouble())).toFloat()
                val testFwd = EulerAngles(0f, rawYaw, 0f).toQuat().rotateVector(Vector3(0f, 0f, -1f))
                val baseYawDeg = if (testFwd.x * gx + testFwd.z * gz >= 0f) rawYaw else -rawYaw

                // Use real floor plane Y detected by PlaneTrackingManager (falls back to 0f before plane locks)
                val floorY = detectedFloorY
                val validHead = hypot(headPos.x, headPos.z) > 0.005f || headPos.y > 0.20f
                val anchorX = if (validHead) headPos.x.coerceIn(-12f, 12f) else 0f
                val anchorZ = if (validHead) headPos.z.coerceIn(-12f, 12f) else 0f
                alignedAnchorX = anchorX
                alignedAnchorZ = anchorZ
                alignedBaseYawDeg = baseYawDeg
                if (headPos.y.isFinite() && headPos.y in 0.20f..2.60f) {
                    latestHeadY = headPos.y
                }
                android.util.Log.i("ImmersiveStage", "Aligned headPos=$headPos validHead=$validHead -> floorY=$floorY")

                anchorRoot.components.set(
                    stageTransformOf(
                        pos = Vector3(anchorX, floorY, anchorZ),
                        rot = EulerAngles(0f, baseYawDeg, 0f),
                    ),
                )
                userYawOffsetDeg = debugUi.yawOverrideDeg ?: 0f
                yawPivot.components.set(stageTransformOf(rot = EulerAngles(0f, userYawOffsetDeg, 0f)))
                baseForwardX = gx
                baseForwardZ = gz

                val eyeRelY = if (latestHeadY in 0.45f..2.25f) (latestHeadY - floorY).coerceIn(0.85f, 1.85f) else 1.28f
                dockPanelEntity?.components?.set(
                    stageTransformOf(
                        pos = Vector3(0f, (eyeRelY - 0.40f).coerceAtLeast(0.58f), -1.22f),
                        rot = EulerAngles(-14f, 0f, 0f),
                    ),
                )
                aligned = true
                break
            }
            delay(60L)
        }
        if (!aligned) {
            userYawOffsetDeg = debugUi.yawOverrideDeg ?: 0f
            yawPivot.components.set(stageTransformOf(rot = EulerAngles(0f, userYawOffsetDeg, 0f)))
        }
    }

    // Real-time PICO Spatial Sense floor plane probe (identical strategy + worldToRootLocal conversion as eTango 词咒对决)
    LaunchedEffect(userAnchorRoot, headAnchorEntity, stageOriginEntity, hasSpatialDataPermission) {
        val anchorRoot = userAnchorRoot ?: return@LaunchedEffect
        val origin = stageOriginEntity ?: return@LaunchedEffect

        fun worldToStageLocal(worldPos: Vector3): Vector3 {
            val converted = runCatching { origin.convertPositionFrom(worldPos, null) }.getOrNull()
            return if (converted != null &&
                converted.x.isFinite() && converted.y.isFinite() && converted.z.isFinite()
            ) {
                converted
            } else {
                worldPos
            }
        }

        // Immediate baseline: convert OpenXR world floor (Y=0) into Stage local space before PlaneTracking locks
        val worldFloorInStage = worldToStageLocal(Vector3(0f, 0f, 0f))
        android.util.Log.i(
            "ImmersiveStageFloor",
            "Start probe: hasPerm=$hasSpatialDataPermission worldFloorInStage=$worldFloorInStage curFloorY=$detectedFloorY",
        )
        if (worldFloorInStage.y.isFinite() && kotlin.math.abs(worldFloorInStage.y - detectedFloorY) > 0.015f) {
            detectedFloorY = worldFloorInStage.y
            anchorRoot.components.set(
                stageTransformOf(
                    pos = Vector3(alignedAnchorX, detectedFloorY, alignedAnchorZ),
                    rot = EulerAngles(0f, alignedBaseYawDeg, 0f),
                ),
            )
        }

        if (!hasSpatialDataPermission) {
            android.util.Log.w("ImmersiveStageFloor", "SPATIAL_DATA permission NOT granted; using worldFloorInStage=$detectedFloorY")
            return@LaunchedEffect
        }
        val knownPlanes = java.util.concurrent.ConcurrentHashMap<java.util.UUID, PlaneAnchor>()

        suspend fun evaluateAndApplyFloor() {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                val liveHeadY = runCatching {
                    val cam = headAnchorEntity
                    if (cam != null) {
                        val hp = cam.convertPositionTo(Vector3(0f, 0f, 0f), origin)
                        if (hp.y.isFinite() && kotlin.math.abs(hp.y) > 0.05f) hp.y else null
                    } else null
                }.getOrNull()
                if (liveHeadY != null) latestHeadY = liveHeadY
                // If camera anchor hasn't reported yet, estimate headY as ~1.25m above worldFloorInStage
                val headY = if (liveHeadY != null) liveHeadY else (worldFloorInStage.y + 1.25f)

                var semanticFloor: Float? = null
                var upwardFloor: Float? = null
                for (anchor in knownPlanes.values) {
                    val localPos = worldToStageLocal(anchor.transform.position)
                    val py = localPos.y
                    if (!py.isFinite()) continue
                    if (anchor.semantics == SemanticLabelType.FLOOR) {
                        if (py in (headY - 2.35f)..(headY - 0.45f)) {
                            semanticFloor = if (semanticFloor == null) py else minOf(semanticFloor, py)
                        }
                    } else if (anchor.planeOrientation == PlaneOrientation.HORIZONTAL_UPWARD) {
                        if (py in (headY - 2.20f)..(headY - 0.70f)) {
                            upwardFloor = if (upwardFloor == null) py else minOf(upwardFloor, py)
                        }
                    }
                }
                val detected = semanticFloor ?: upwardFloor
                android.util.Log.i(
                    "ImmersiveStageFloor",
                    "evaluateFloor: planes=${knownPlanes.size} headY=$headY semanticFloor=$semanticFloor upwardFloor=$upwardFloor detected=$detected curFloorY=$detectedFloorY",
                )
                if (detected != null && kotlin.math.abs(detected - detectedFloorY) > 0.015f) {
                    detectedFloorY = detected
                    anchorRoot.components.set(
                        stageTransformOf(
                            pos = Vector3(alignedAnchorX, detectedFloorY, alignedAnchorZ),
                            rot = EulerAngles(0f, alignedBaseYawDeg, 0f),
                        ),
                    )
                    val eyeRelY = (headY - detectedFloorY).coerceIn(0.85f, 1.85f)
                    dockPanelEntity?.components?.set(
                        stageTransformOf(
                            pos = Vector3(0f, (eyeRelY - 0.40f).coerceAtLeast(0.58f), -1.22f),
                            rot = EulerAngles(-14f, 0f, 0f),
                        ),
                    )
                }
            }
        }

        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            try {
                val collectorJob = launch {
                    try {
                        PlaneTrackingManager.anchorUpdates().collect { update ->
                            val anchor = update.anchor
                            val relevant = anchor.semantics == SemanticLabelType.FLOOR ||
                                anchor.planeOrientation == PlaneOrientation.HORIZONTAL_UPWARD
                            when (update.event) {
                                AnchorUpdate.Event.ADDED,
                                AnchorUpdate.Event.UPDATED,
                                AnchorUpdate.Event.LOADED -> {
                                    if (relevant) {
                                        knownPlanes[anchor.anchorUUID] = anchor
                                        evaluateAndApplyFloor()
                                    }
                                }
                                AnchorUpdate.Event.REMOVED -> {
                                    if (knownPlanes.remove(anchor.anchorUUID) != null) {
                                        evaluateAndApplyFloor()
                                    }
                                }
                                AnchorUpdate.Event.UNKNOWN -> Unit
                            }
                        }
                    } catch (ce: kotlinx.coroutines.CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        android.util.Log.w("ImmersiveStageFloor", "plane collector error", t)
                    }
                }

                android.util.Log.i("ImmersiveStageFloor", "PlaneTrackingManager state before start = ${PlaneTrackingManager.state}")
                if (PlaneTrackingManager.state != TrackingState.RUNNING) {
                    PlaneTrackingManager.start()
                    startedPlaneTracking = true
                    delay(220L)
                }
                android.util.Log.i("ImmersiveStageFloor", "PlaneTrackingManager state after start = ${PlaneTrackingManager.state}")
                if (PlaneTrackingManager.state == TrackingState.RUNNING) {
                    val initial = PlaneTrackingManager.loadAllAnchors()
                    android.util.Log.i("ImmersiveStageFloor", "loadAllAnchors count = ${initial.size}")
                    for (anchor in initial) {
                        if (anchor.semantics == SemanticLabelType.FLOOR ||
                            anchor.planeOrientation == PlaneOrientation.HORIZONTAL_UPWARD
                        ) {
                            knownPlanes[anchor.anchorUUID] = anchor
                        }
                    }
                    evaluateAndApplyFloor()
                }
                collectorJob.join()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                android.util.Log.w("ImmersiveStageFloor", "probeFloorPlane error", t)
            }
        }
    }

    // Layer 1 Lifecycle: Rebuild Environment ONLY when currentEnv changes
    LaunchedEffect(envContainerRoot, currentEnv) {
        val root = envContainerRoot ?: return@LaunchedEffect
        val oldEnv = activeEnvScene
        activeEnvScene = null
        oldEnv?.destroy()

        val newEnv = buildStageEnvironment(context, currentEnv)
        if (!isActive) {
            newEnv.destroy()
            return@LaunchedEffect
        }
        root.addChild(newEnv.rootEntity)
        activeEnvScene = newEnv
    }

    // Layer 2 Lifecycle: Rebuild Effect ONLY when currentEffect changes
    LaunchedEffect(effectContainerRoot, currentEffect) {
        val root = effectContainerRoot ?: return@LaunchedEffect
        val oldEff = activeEffectScene
        activeEffectScene = null
        oldEff?.destroy()

        val newEff = buildStageEffect(currentEffect)
        if (!isActive) {
            newEff?.destroy()
            return@LaunchedEffect
        }
        if (newEff != null) {
            root.addChild(newEff.rootEntity)
        }
        activeEffectScene = newEff
    }

    // Single unified 90Hz frame loop driving both Environment and Effect layers smoothly
    LaunchedEffect(envContainerRoot, effectContainerRoot) {
        if (envContainerRoot == null || effectContainerRoot == null) return@LaunchedEffect
        var startNanos = 0L
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (!isActive) return@withFrameNanos
                if (startNanos == 0L) {
                    startNanos = frameNanos
                    lastNanos = frameNanos
                }
                val timeSec = (frameNanos - startNanos) / 1_000_000_000f
                val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos

                val liveFrame = if (debugUi.forceActiveBeat) {
                    val pulse = 0.55f + 0.35f * sin(timeSec * 3.8f)
                    VisualizerFrame(
                        spectrum = List(16) { idx ->
                            (pulse * (0.7f + 0.3f * cos(timeSec * 2.4f + idx * 0.5f))).coerceIn(0.15f, 0.98f)
                        },
                        bass = pulse.coerceIn(0.2f, 0.95f),
                        mid = (0.5f + 0.3f * cos(timeSec * 2.7f)).coerceIn(0.2f, 0.9f),
                        beatPulse = (0.45f + 0.35f * sin(timeSec * 4.5f)).coerceIn(0.2f, 0.9f),
                    )
                } else {
                    VinylPlaybackEngine.visualizerFrame.value
                }
                val effectivePlaying = state.isPlaying || debugUi.forceActiveBeat

                activeEnvScene?.let { env ->
                    if (!env.isDestroyed) {
                        runCatching {
                            env.update(
                                timeSec = timeSec,
                                deltaSec = deltaSec,
                                frame = liveFrame,
                                isPlaying = effectivePlaying,
                                immersionFraction = 1f,
                            )
                        }
                    }
                }
                activeEffectScene?.let { eff ->
                    if (!eff.isDestroyed) {
                        runCatching {
                            eff.update(
                                timeSec = timeSec,
                                deltaSec = deltaSec,
                                frame = liveFrame,
                                isPlaying = effectivePlaying,
                                immersionFraction = 0f,
                            )
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        VinylPlaybackEngine.setImmersiveStageOpen(true)
        onDispose {
            VinylPlaybackEngine.setImmersiveStageOpen(false)
            activeEffectScene?.destroy()
            activeEnvScene?.destroy()
            activeEffectScene = null
            activeEnvScene = null
            runCatching { effectContainerRoot?.destroy(true) }
            runCatching { envContainerRoot?.destroy(true) }
            runCatching { userAnchorRoot?.destroy(true) }
            runCatching { headAnchorEntity?.destroy(true) }
            runCatching { stageOriginEntity?.destroy(true) }
            effectContainerRoot = null
            envContainerRoot = null
            sceneYawPivot = null
            userAnchorRoot = null
            headAnchorEntity = null
            stageOriginEntity = null
            dockPanelEntity = null
            cinemaTvPanelEntity = null
        }
    }

    // Dedicated minimal Immersive Dock is ONLY shown when the user has closed the Main Hub Panel
    val showMinimalDock = !state.isMainHubWindowOpen && !debugUi.hidePanels

    val togglePlanarLyricsAction: () -> Unit = {
        val nextShow = !state.showDesktop3DLyric
        viewModel.onEvent(VinylDeckEvent.ToggleDesktop3DLyric)
        scope.launch(Dispatchers.Main.immediate) {
            runCatching {
                if (nextShow) {
                    spatialNavigator.openWindowContainer("DesktopLyricWindow", "desktop-lyric-tag")
                } else {
                    spatialNavigator.closeWindowContainer("DesktopLyricWindow")
                }
            }
        }
    }

    val mainHubDockAction: () -> Unit = {
        if (isWallHubEnv) {
            // In VR rooms with a TV / wall-mounted Main Hub, toggle wall display instead of spawning a 2nd floating window!
            showTvMainHub = !showTvMainHub
        } else {
            scope.launch(Dispatchers.Main.immediate) {
                VinylPlaybackEngine.setMainHubWindowOpen(true)
                runCatching { spatialNavigator.openWindowContainer("main", "main-tag") }
            }
        }
    }

    val exitImmersiveAction: () -> Unit = {
        ImmersiveStageBridge.selectCombination(StageEnvironmentMode.REAL_MR, StageEffectMode.NONE)
        VinylPlaybackEngine.setImmersiveStageOpen(false)
        scope.launch(Dispatchers.Main.immediate) {
            runCatching { spatialNavigator.closeStage() }
                .onFailure { runCatching { closeStage() } }
            VinylPlaybackEngine.setMainHubWindowOpen(true)
            runCatching { spatialNavigator.openWindowContainer("main", "main-tag") }
            // Wait briefly for "main" WindowContainer to register its spatial pose so Placement.left(mainHub) snaps cleanly!
            delay(280L)
            VinylPlaybackEngine.setTurntableWindowOpen(true)
            runCatching { spatialNavigator.openWindowContainer(TURNTABLE_WINDOW_ID, "turntable-tag") }
        }
    }

    PicoTheme {
        Box(modifier = modifier.fillMaxSize()) {
            SpatialView(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(activeEnvScene, activeEffectScene) {
                        detectSpatialTapGesture(
                            targetedToEntity = TargetEntity.any(),
                            context = context,
                            onTap = { tapValue ->
                                val tapped = tapValue.targetEntity ?: return@detectSpatialTapGesture
                                activeEffectScene?.onTapEntity(tapped)
                                activeEnvScene?.onTapEntity(tapped)
                            },
                        )
                    }
                    .pointerInput(sceneYawPivot) {
                        var dragAccum = 0f
                        detectSpatialTransformGesture(
                            context = context,
                            targetedToEntity = TargetEntity.any(),
                            constraintsRotationAxis = null,
                            onTransformBegin = { dragAccum = 0f },
                            onTransformEnd = { dragAccum = 0f },
                            onTransformCancel = { dragAccum = 0f },
                            onTransform = { transformValue ->
                                val pivot = sceneYawPivot ?: return@detectSpatialTransformGesture
                                val d = transformValue.dragAmount
                                if (!d.x.isFinite() || !d.z.isFinite()) return@detectSpatialTransformGesture
                                val stepDist = hypot(d.x, d.z)
                                dragAccum += stepDist
                                if (dragAccum < 0.014f) return@detectSpatialTransformGesture
                                val rightX = -baseForwardZ
                                val rightZ = baseForwardX
                                val deltaRight = d.x * rightX + d.z * rightZ
                                if (deltaRight.isFinite() && kotlin.math.abs(deltaRight) > 0.0002f) {
                                    // Ultra-smooth gentle horizontal rotation (1/10th of previous speed)
                                    val hitRadiusM = if (isWallHubEnv) 4.3f else 12.0f
                                    val deltaYawDeg = (
                                        Math.toDegrees(
                                            atan2(deltaRight.toDouble(), hitRadiusM.toDouble()),
                                        ).toFloat() * 0.01f
                                    ).coerceIn(-0.25f, 0.25f)
                                    userYawOffsetDeg = (userYawOffsetDeg + deltaYawDeg) % 360f
                                    pivot.components.set(
                                        stageTransformOf(rot = EulerAngles(0f, userYawOffsetDeg, 0f)),
                                    )
                                }
                            },
                        )
                    },
                attachments = {
                    // Live Interactive Main Hub UI mounted directly onto Indigo Den's Cinema TV or Vintage Living's opposite wall!
                    AttachmentPanel(id = "cinema_tv_main_hub") {
                        PicoTheme {
                            val showOnTv = isWallHubEnv && showTvMainHub && !debugUi.hidePanels
                            if (showOnTv) {
                                val lengthConverter = LocalPhysicalLengthConverter.current
                                val panelWdp = 1240.dp
                                val panelHdp = 612.dp // Aspect 2.026 matching TV bezel & wide wall screen!
                                val panelWidthM = lengthConverter.dpToLength(panelWdp, LengthUnit.Meters).coerceAtLeast(0.20f)
                                val computedScale = (wallHubTargetWidthM / panelWidthM).coerceIn(0.5f, 10.0f)
                                LaunchedEffect(computedScale) {
                                    cinemaTvScale = computedScale
                                }
                                Box(
                                    modifier = Modifier
                                        .width(panelWdp)
                                        .height(panelHdp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xF50A0E18)),
                                ) {
                                    MainHubCenterScreen(
                                        embeddedOnTv = true,
                                        externalTab = tvNavTab,
                                        onExternalTabChange = { tvNavTab = it },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            } else {
                                Box(modifier = Modifier.size(1.dp).alpha(0f))
                            }
                        }
                    }

                    // Horizontal Bottom Control & Navigation Bar directly BELOW Indigo Den's Cinema TV
                    // Hosts TV nav tabs + Lyrics toggle + TV Screen toggle + Exit Immersive (nothing floats in front of user!)
                    AttachmentPanel(id = "cinema_tv_nav_bar") {
                        PicoTheme {
                            val showNavBar = isWallHubEnv && !debugUi.hidePanels
                            if (showNavBar) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(dockTopGlass, dockBottomGlass),
                                            ),
                                        )
                                        .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(28.dp))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (showTvMainHub) {
                                        HubNavTab.entries.forEach { tab ->
                                            val selected = tvNavTab == tab
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(
                                                        if (selected) Color.White.copy(alpha = 0.28f)
                                                        else Color.White.copy(alpha = 0.08f),
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (selected) Color.White.copy(alpha = 0.72f) else Color.Transparent,
                                                        shape = RoundedCornerShape(20.dp),
                                                    )
                                                    .spatialHoverEffect()
                                                    .clickable { tvNavTab = tab }
                                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            ) {
                                                Icon(
                                                    painter = painterResource(tab.iconRes),
                                                    contentDescription = tab.label,
                                                    tint = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(19.dp),
                                                )
                                                Text(
                                                    text = tab.label,
                                                    style = PicoTheme.typography.labelLarge.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.82f),
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(width = 1.dp, height = 24.dp)
                                                .background(Color.White.copy(alpha = 0.26f)),
                                        )
                                    }

                                    // 歌词开关
                                    Button(
                                        onClick = togglePlanarLyricsAction,
                                        size = ButtonDefaults.Regular,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (state.showDesktop3DLyric) {
                                                Color.White.copy(alpha = 0.28f)
                                            } else {
                                                Color.White.copy(alpha = 0.12f)
                                            },
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Text(if (state.showDesktop3DLyric) "歌词 · 开" else "歌词")
                                    }

                                    // 电视开关
                                    Button(
                                        onClick = mainHubDockAction,
                                        size = ButtonDefaults.Regular,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (showTvMainHub) {
                                                Color.White.copy(alpha = 0.28f)
                                            } else {
                                                Color.Vibrant.withVibrant(Vibrant.Neutral)
                                            },
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_main_hub_window),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(if (showTvMainHub) "电视 · 开" else "电视 · 关")
                                        }
                                    }

                                    // 退出沉浸
                                    Button(
                                        onClick = exitImmersiveAction,
                                        size = ButtonDefaults.Regular,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0x55FF4D5E),
                                            contentColor = Color(0xFFFFE4E7),
                                        ),
                                    ) {
                                        Text("退出沉浸")
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.size(1.dp).alpha(0f))
                            }
                        }
                    }

                    // Minimal Dock only used for non-TV environments; hidden in Indigo Den since all controls live below the TV
                    AttachmentPanel(id = "immersive_mini_dock") {
                        PicoTheme {
                            if (showMinimalDock && !isWallHubEnv) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(dockTopGlass, dockBottomGlass),
                                            ),
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = Color(0x4DFFFFFF),
                                            shape = RoundedCornerShape(28.dp),
                                        )
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Button(
                                        onClick = togglePlanarLyricsAction,
                                        size = ButtonDefaults.Regular,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (state.showDesktop3DLyric) {
                                                Color.White.copy(alpha = 0.28f)
                                            } else {
                                                Color.White.copy(alpha = 0.12f)
                                            },
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Text(if (state.showDesktop3DLyric) "歌词 · 开" else "歌词")
                                    }

                                    Button(
                                        onClick = mainHubDockAction,
                                        size = ButtonDefaults.Regular,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.Vibrant.withVibrant(Vibrant.Neutral),
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Text("主界面")
                                    }

                                    Button(
                                        onClick = exitImmersiveAction,
                                        size = ButtonDefaults.Regular,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0x55FF4D5E),
                                            contentColor = Color(0xFFFFE4E7),
                                        ),
                                    ) {
                                        Text("退出沉浸")
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.size(1.dp).alpha(0f))
                            }
                        }
                    }
                },
                initial = { content, attachments ->
                    val origin = Entity().apply { components.set(stageTransformOf()) }
                    content.addEntity(origin)
                    stageOriginEntity = origin

                    val camAnchor = runCatching {
                        AnchorEntity(AnchorTarget.createCameraTarget()).also { content.addEntity(it) }
                    }.getOrNull()
                    headAnchorEntity = camAnchor

                    val anchorRoot = Entity().apply { components.set(stageTransformOf()) }
                    content.addEntity(anchorRoot)
                    userAnchorRoot = anchorRoot

                    val yawPivot = Entity().apply { components.set(stageTransformOf()) }
                    anchorRoot.addChild(yawPivot)
                    sceneYawPivot = yawPivot

                    val envRoot = Entity().apply { components.set(stageTransformOf()) }
                    yawPivot.addChild(envRoot)
                    envContainerRoot = envRoot

                    val effRoot = Entity().apply { components.set(stageTransformOf()) }
                    yawPivot.addChild(effRoot)
                    effectContainerRoot = effRoot

                    // 4 invisible outer perimeter wall colliders placed at ±12m (strictly BEHIND all room TV/wall screens)
                    // so they NEVER block gaze/hand raycasts onto the interactive wall Main Hub panel!
                    val wallPhys = PhysicsMaterialResource()
                    val wallSpecs = listOf(
                        Vector3(0f, 2.2f, -12.0f) to Vector3(24.0f, 6.0f, 0.08f),
                        Vector3(0f, 2.2f, 12.0f) to Vector3(24.0f, 6.0f, 0.08f),
                        Vector3(-12.0f, 2.2f, 0f) to Vector3(0.08f, 6.0f, 24.0f),
                        Vector3(12.0f, 2.2f, 0f) to Vector3(0.08f, 6.0f, 24.0f),
                    )
                    wallSpecs.forEach { (wPos, wSize) ->
                        val catcher = Entity().apply {
                            components.set(stageTransformOf(pos = wPos))
                            components.set(InteractableComponent())
                            components.set(
                                CollisionComponent(
                                    collisionShape = listOf(ShapeResource.createBox(wSize)),
                                    physicsMaterial = wallPhys,
                                ),
                            )
                        }
                        yawPivot.addChild(catcher)
                    }

                    attachments.entity("immersive_mini_dock")?.let { dockEntity ->
                        dockEntity.components.set(
                            stageTransformOf(pos = Vector3(0f, 1.06f, -1.22f), rot = EulerAngles(-14f, 0f, 0f)),
                        )
                        anchorRoot.addChild(dockEntity)
                        dockPanelEntity = dockEntity
                    }

                    // Attach live Main Hub TV panel to yawPivot so it stays 100% locked to the cinema TV even when rotating the room!
                    attachments.entity("cinema_tv_main_hub")?.let { tvEntity ->
                        tvEntity.components.set(
                            stageTransformOf(
                                pos = wallHubPos,
                                rot = EulerAngles(0f, 0f, 0f),
                                scale = Vector3(cinemaTvScale, cinemaTvScale, cinemaTvScale),
                            ),
                        )
                        yawPivot.addChild(tvEntity)
                        cinemaTvPanelEntity = tvEntity
                    }

                    // Attach horizontal bottom nav bar directly below the cinema TV on yawPivot
                    attachments.entity("cinema_tv_nav_bar")?.let { navEntity ->
                        val navScale = cinemaTvScale * 0.88f
                        navEntity.components.set(
                            stageTransformOf(
                                pos = wallHubNavBarPos,
                                rot = EulerAngles(-8f, 0f, 0f),
                                scale = Vector3(navScale, navScale, navScale),
                            ),
                        )
                        yawPivot.addChild(navEntity)
                        cinemaTvNavBarEntity = navEntity
                    }
                },
                update = { _, _ -> },
            )
        }
    }
}
