package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

object VinylSplashSession {
    var hasShownSplash: Boolean = false
}

private class Splash3DHandles(
    val rootEntity: Entity,
    val sculpturePivot: Entity,
    val discPivot: Entity,
    val floatingNoteEntities: List<Entity> = emptyList(),
)

/**
 * Pure 3D Volumetric Splash Stage for "声境 · AuraDeck".
 * Renders Blender-modeled upright 3D vinyl record + champagne-gold tonearm + flanking 3D musical
 * notes & halftone spheres directly inside the Volumetric container (zero 2D glass card).
 * Automatically completes after 2 seconds and transitions smoothly into the 3D player.
 */
@Composable
fun SpatialSplashCard(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(0f) }
    val popScale = remember { Animatable(0.84f) }
    var isDismissing by remember { mutableStateOf(false) }
    var handles by remember { mutableStateOf<Splash3DHandles?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                overlayAlpha.animateTo(1f, tween(durationMillis = 280))
            }
            launch {
                popScale.animateTo(1.0f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
            }
            launch {
                progress.animateTo(1f, tween(durationMillis = 2000, easing = LinearEasing))
            }
        }
        if (!isDismissing) {
            isDismissing = true
            coroutineScope {
                launch { overlayAlpha.animateTo(0f, tween(durationMillis = 260)) }
                launch { popScale.animateTo(0.88f, tween(durationMillis = 260, easing = FastOutSlowInEasing)) }
            }
            VinylSplashSession.hasShownSplash = true
            onFinished()
        }
    }

    // Smooth vsync-locked upright vinyl spin & subtle 3D breathing sway
    LaunchedEffect(handles) {
        val h = handles ?: return@LaunchedEffect
        val startNanos = System.nanoTime()
        while (true) {
            withFrameNanos { frameNanos ->
                val elapsedSec = (frameNanos - startNanos) / 1_000_000_000f
                val discSpinDeg = -(elapsedSec * 42f) % 360f
                val swayYawDeg = sin(elapsedSec * 1.4f) * 5.5f
                runCatching {
                    h.discPivot.components[TransformComponent::class.java]?.let { tc ->
                        tc.eulerAngles = EulerAngles(0f, 0f, discSpinDeg)
                    }
                    h.sculpturePivot.components[TransformComponent::class.java]?.let { tc ->
                        tc.eulerAngles = EulerAngles(0f, swayYawDeg, 0f)
                    }
                    val amps = floatArrayOf(0.0065f, 0.0060f, 0.0048f, 0.0052f)
                    val freqs = floatArrayOf(3.2f, 3.8f, 4.4f, 4.0f)
                    val phases = floatArrayOf(0f, 1.6f, 3.0f, 4.5f)
                    h.floatingNoteEntities.forEachIndexed { idx, notePivot ->
                        notePivot.components[TransformComponent::class.java]?.let { tc ->
                            val yOff = sin(elapsedSec * freqs[idx % freqs.size] + phases[idx % phases.size]) * amps[idx % amps.size]
                            tc.position = Vector3(0f, yOff, 0f)
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { handles?.rootEntity?.destroy(true) }
            handles = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (!isDismissing) {
                    isDismissing = true
                    scope.launch {
                        coroutineScope {
                            launch { overlayAlpha.animateTo(0f, tween(durationMillis = 150)) }
                            launch { popScale.animateTo(0.88f, tween(durationMillis = 150)) }
                        }
                        VinylSplashSession.hasShownSplash = true
                        onFinished()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val lengthConverter = LocalPhysicalLengthConverter.current
        val containerWidthM = lengthConverter.dpToLength(maxWidth, LengthUnit.Meters).coerceAtLeast(0.08f)
        val containerHeightM = lengthConverter.dpToLength(maxHeight, LengthUnit.Meters).coerceAtLeast(0.08f)
        val containerDepthM = lengthConverter.dpToLength(minOf(maxWidth, maxHeight), LengthUnit.Meters).coerceAtLeast(0.08f)

        // Blender sculpture bounds: ~0.296m wide x 0.223m tall x 0.068m deep (half-depth = 0.034m)
        val baseScale = minOf(
            (containerWidthM * 0.68f) / 0.296f,
            (containerHeightM * 0.68f) / 0.223f,
            (containerDepthM * 0.72f) / 0.068f,
        ).coerceIn(0.25f, 12.0f)
        val effectiveScale = baseScale * popScale.value
        val sculptureOffsetY = containerHeightM * 0.05f

        SpatialView(
            modifier = Modifier.fillMaxSize(),
            initial = { content, _ ->
                runCatching {
                    // Resolve the EXACT Z coordinate of the 2D Planar panel surface inside SpatialView!
                    val backCorner = content.convertPosition(
                        Vector3.ZERO,
                        ViewCoordinateSpace.Local,
                        content.localSpatialCoordinateSpace,
                    )
                    // Place model center just 1 half-depth (+0.036m * scale) proud of backCorner.z so it sits FLUSH on the 2D text plane!
                    val flushZ = backCorner.z + 0.036f * effectiveScale

                    val root = Entity().apply {
                        setName("Splash3DRoot")
                        components.set(
                            TransformComponent(
                                Vector3(0f, sculptureOffsetY, flushZ),
                                EulerAngles(0f, 0f, 0f),
                                Vector3(effectiveScale, effectiveScale, effectiveScale),
                            ),
                        )
                    }
                    val sculpturePivot = Entity().apply {
                        setName("SplashSculpturePivot")
                        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
                    }
                    root.addChild(sculpturePivot)

                    val stageEntity = runCatching { Entity.load("asset://sculpture_player_stage.glb") }.getOrNull()
                        ?: runCatching { Entity.load("asset://splash_vinyl_stage.glb") }.getOrNull()
                    if (stageEntity != null) {
                        stageEntity.setName("SplashVinylStageGLB")
                        stageEntity.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
                        sculpturePivot.addChild(stageEntity)
                    }

                    val floatingNoteAssets = listOf(
                        "SplashFloatClef" to "asset://sculpture_player_clef.glb",
                        "SplashFloatRightNote" to "asset://sculpture_player_note_right.glb",
                        "SplashFloatStarsLeft" to "asset://sculpture_player_stars_left.glb",
                        "SplashFloatStarsRight" to "asset://sculpture_player_stars_right.glb",
                    )
                    val floatingNotes = mutableListOf<Entity>()
                    for ((nodeName, assetUri) in floatingNoteAssets) {
                        val loaded = runCatching { Entity.load(assetUri) }.getOrNull()
                        if (loaded != null) {
                            val pivot = Entity().apply {
                                setName(nodeName)
                                components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
                            }
                            loaded.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
                            pivot.addChild(loaded)
                            sculpturePivot.addChild(pivot)
                            floatingNotes.add(pivot)
                        }
                    }

                    // Upright disc sits centered at Y = +0.006m matching Blender stage pedestal
                    val discPivot = Entity().apply {
                        setName("SplashDiscPivot")
                        components.set(TransformComponent(Vector3(0f, 0.006f, 0f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
                    }
                    sculpturePivot.addChild(discPivot)

                    val discEntity = runCatching { Entity.load("asset://splash_vinyl_disc.glb") }.getOrNull()
                    if (discEntity != null) {
                        discEntity.setName("SplashVinylDiscGLB")
                        discEntity.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
                        discPivot.addChild(discEntity)
                    }

                    // Keep the center pearl-white music note upright (NOT spinning with SplashDiscPivot)
                    val centerNoteEntity = runCatching { Entity.load("asset://splash_vinyl_note.glb") }.getOrNull()
                    if (centerNoteEntity != null) {
                        centerNoteEntity.setName("SplashVinylCenterNoteGLB")
                        centerNoteEntity.components.set(TransformComponent(Vector3(0f, 0.006f, 0f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
                        sculpturePivot.addChild(centerNoteEntity)
                    }

                    content.addEntity(root)
                    handles = Splash3DHandles(root, sculpturePivot, discPivot, floatingNotes)
                }.onFailure { e ->
                    android.util.Log.e("SpatialSplashCard", "Failed to load pure-3D splash GLBs", e)
                }
            },
            update = { content, _ ->
                val root = handles?.rootEntity ?: return@SpatialView
                runCatching {
                    val backCorner = content.convertPosition(
                        Vector3.ZERO,
                        ViewCoordinateSpace.Local,
                        content.localSpatialCoordinateSpace,
                    )
                    val flushZ = backCorner.z + 0.036f * effectiveScale
                    root.components[TransformComponent::class.java]?.let { tc ->
                        tc.position = Vector3(0f, sculptureOffsetY, flushZ)
                        tc.scaleVector = Vector3(effectiveScale, effectiveScale, effectiveScale)
                    }
                }
            },
        )

        // 2D Brand Title & Progress Bar rendered directly on the exact Planar panel surface (z = backCorner.z)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer { alpha = overlayAlpha.value }
                .padding(bottom = 26.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
                Text(
                    text = "声境 · AuraDeck",
                    style = PicoTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        shadow = Shadow(
                            color = Color(0xBB000000),
                            offset = Offset(0f, 2f),
                            blurRadius = 10f,
                        ),
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = "SPATIAL HI-FI · 空间黑胶音乐",
                    style = PicoTheme.typography.labelMedium.copy(
                        fontSize = 10.5.sp,
                        letterSpacing = 1.8.sp,
                        shadow = Shadow(
                            color = Color(0xAA000000),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f,
                        ),
                    ),
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(240.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color(0x55181C24))
                        .border(0.8.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFF59E0B),
                                        Color(0xFFFFD580),
                                        Color.White,
                                    ),
                                ),
                            ),
                    )
                }
            }
        }
    }
