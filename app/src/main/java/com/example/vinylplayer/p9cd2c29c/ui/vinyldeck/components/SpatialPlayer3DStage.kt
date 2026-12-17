package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import android.content.Context

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel
import com.example.vinylplayer.p9cd2c29c.domain.model.SpatialSoundfieldMode
import com.example.vinylplayer.p9cd2c29c.platform.VinylPlaybackEngine
import com.example.vinylplayer.p9cd2c29c.platform.VisualizerFrame
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.ObjectAudioComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.audio.Directivity
import com.pico.spatial.core.ecs.audio.DistanceAttenuationMode
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import kotlinx.coroutines.delay

internal data class PerModelAnimState(
    var platterAngleDeg: Float = 0f,
    var auraAngleDeg: Float = 0f,
    var orbital1Deg: Float = 0f,
    var orbital2Deg: Float = 0f,
    var elapsedSec: Double = 0.0,
)

internal object PerModelRotationStore {
    private const val PREFS_NAME = "auradeck_model_rotations"
    private val pitchByModel = java.util.concurrent.ConcurrentHashMap<String, Float>()
    private val animByModel = java.util.concurrent.ConcurrentHashMap<String, PerModelAnimState>()

    fun getPitchDeg(context: Context, model: PlayerVisualModel, fallback: Float): Float {
        pitchByModel[model.id]?.let { return it }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = if (prefs.contains("pitch_${model.id}")) {
            prefs.getFloat("pitch_${model.id}", fallback)
        } else {
            fallback
        }.coerceIn(-20f, 20f)
        pitchByModel[model.id] = saved
        return saved
    }

    fun savePitchDeg(context: Context, model: PlayerVisualModel, pitchDeg: Float) {
        val clamped = pitchDeg.coerceIn(-20f, 20f)
        pitchByModel[model.id] = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat("pitch_${model.id}", clamped)
            .apply()
    }

    fun getAnimState(model: PlayerVisualModel): PerModelAnimState {
        return animByModel.getOrPut(model.id) { PerModelAnimState() }
    }
}

internal object SharedPlatterClock {
    private const val DEG_PER_SECOND = 24f // 15s per revolution, smooth & synchronized
    private var accumulatedAngleDeg = 0f
    private var lastUptimeMs = 0L
    private var wasPlaying = false

    @Synchronized
    fun currentAngleDeg(isPlaying: Boolean): Float {
        val now = android.os.SystemClock.uptimeMillis()
        if (isPlaying) {
            if (wasPlaying && lastUptimeMs != 0L) {
                val dtSec = (now - lastUptimeMs).coerceIn(0L, 100L) / 1000f
                accumulatedAngleDeg = (accumulatedAngleDeg + DEG_PER_SECOND * dtSec) % 360f
            }
            lastUptimeMs = now
        } else {
            lastUptimeMs = 0L
        }
        wasPlaying = isPlaying
        return accumulatedAngleDeg
    }
}

@Composable
fun SpatialPlayer3DStage(
    visualModel: PlayerVisualModel,
    isPlaying: Boolean,
    isTonearmCueing: Boolean = false,
    isLocalSource: Boolean,
    isSpatialAudioEnabled: Boolean,
    spatialSoundfieldMode: SpatialSoundfieldMode = SpatialSoundfieldMode.ROOM_SURROUND,
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    trackElapsed: String,
    activeSourceId: String,
    coverHue: String,
    customCoverBytes: ByteArray?,
    currentLyricText: String = "",
    nextLyricText: String = "",
    isDesktopLyricEnabled: Boolean = true,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleDesktopLyric: () -> Unit = {},
    onLaunchActiveApp: () -> Unit,
    onToggleMainUi: () -> Unit,
    onInteraction: () -> Unit = {},
    manualOffsetY: Float = 0f,
    manualOffsetZ: Float = 0f,
    manualPitchDeg: Float = 0f,
    manualScale: Float = 1.0f,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var sceneHandles by remember { mutableStateOf<MultiModelSceneHandles?>(null) }
    var wireframeHandles by remember { mutableStateOf<VolumeWireframeHandles?>(null) }
    val defaultPitchDeg = when (visualModel) {
        PlayerVisualModel.CLASSIC_VINYL,
        PlayerVisualModel.YAMAHA_TT300_DECK -> 20f
        else -> manualPitchDeg.coerceIn(-20f, 20f)
    }
    var userPitchDeg by remember(visualModel) {
        mutableFloatStateOf(PerModelRotationStore.getPitchDeg(context, visualModel, defaultPitchDeg))
    }

    // Audio visualizer frames are read directly via VinylPlaybackEngine.visualizerFrame.value inside
    // the vsync-locked withFrameNanos ECS loop below — ZERO Compose recompositions per audio tick!
    val latestOnToggleDesktopLyric by rememberUpdatedState(onToggleDesktopLyric)
    val latestOnToggleMainUi by rememberUpdatedState(onToggleMainUi)

    // Smooth 60fps tonearm swing-in (needle drop before audio starts) & swing-out (park on pause) animation!
    var currentTonearmDeg by remember(visualModel) {
        val playDeg = when (visualModel) {
            PlayerVisualModel.YAMAHA_TT300_DECK -> 32f
            PlayerVisualModel.CLASSIC_VINYL,
            PlayerVisualModel.FLOATING_AURA_VINYL -> 22f
            else -> 0f
        }
        mutableFloatStateOf(if (isPlaying || isTonearmCueing) playDeg else 0f)
    }
    LaunchedEffect(isPlaying, isTonearmCueing, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        val pivot = handles.tonearmPivotEntity ?: return@LaunchedEffect
        val playDeg = when (handles.visualModel) {
            PlayerVisualModel.YAMAHA_TT300_DECK -> 32f
            PlayerVisualModel.CLASSIC_VINYL,
            PlayerVisualModel.FLOATING_AURA_VINYL -> 22f
            else -> return@LaunchedEffect
        }
        val targetDeg = if (isPlaying || isTonearmCueing) playDeg else 0f
        val startDeg = currentTonearmDeg
        if (kotlin.math.abs(targetDeg - startDeg) < 0.05f) {
            runCatching {
                pivot.components[TransformComponent::class.java]?.eulerAngles = EulerAngles(0f, -targetDeg, 0f)
            }
            return@LaunchedEffect
        }
        val durationSec = if (targetDeg > startDeg) 0.60f else 0.52f
        var startNanos = 0L
        while (true) {
            var done = false
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) startNanos = frameNanos
                val elapsed = ((frameNanos - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
                val t = (elapsed / durationSec).coerceIn(0f, 1f)
                // Smoothstep cubic ease-in-out for realistic mechanical tonearm inertia
                val eased = t * t * (3f - 2f * t)
                currentTonearmDeg = startDeg + (targetDeg - startDeg) * eased
                runCatching {
                    pivot.components[TransformComponent::class.java]?.eulerAngles = EulerAngles(0f, -currentTonearmDeg, 0f)
                }
                if (t >= 1f) done = true
            }
            if (done) break
        }
    }

    // Direct ECS platter rotation & seamless infinite animation loop (vsync-locked via withFrameNanos)
    LaunchedEffect(isPlaying, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        val animState = PerModelRotationStore.getAnimState(handles.visualModel)
        var lastFrameNanos = 0L
        var seismicClockSec = 0f
        while (isPlaying) {
            withFrameNanos { frameNanos ->
                val sharedAngleDeg = SharedPlatterClock.currentAngleDeg(true)
                val dt = if (lastFrameNanos != 0L) {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                } else {
                    0f
                }
                if (dt > 0f) {
                    animState.elapsedSec += dt.toDouble()
                    seismicClockSec += dt
                }
                animState.platterAngleDeg = sharedAngleDeg
                lastFrameNanos = frameNanos
                val angleDeg = sharedAngleDeg
                val tSec = animState.elapsedSec
                val frame = VinylPlaybackEngine.visualizerFrame.value
                val bands = frame.spectrum
                val pulse = frame.beatPulse
                val pulsePhase = (tSec * 2.4).toFloat()
                val barSmoothAlpha = if (dt > 0f) (1f - kotlin.math.exp(-dt * 15f)).coerceIn(0.06f, 0.55f) else 0.25f
                runCatching {
                    when (handles.visualModel) {
                        PlayerVisualModel.YAMAHA_TT300_DECK,
                        PlayerVisualModel.CLASSIC_VINYL -> {
                            // Negative Y rotation = clockwise when viewed from above (+Y)
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, -angleDeg, 0f)
                            }
                        }
                        PlayerVisualModel.FLOATING_AURA_VINYL -> {
                            // 90fps platter spin + smooth 56-bar 360° FFT golden spectrum + aura breathing
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, -angleDeg, 0f)
                            }
                            val barCount = handles.spectrumBarEntities.size
                            if (barCount > 0 && bands.isNotEmpty()) {
                                for (i in 0 until barCount) {
                                    val barEntity = handles.spectrumBarEntities[i]
                                    val weight = handles.spectrumBarWeights.getOrElse(i) { 1.0f }
                                    val angle = (i.toFloat() / barCount) * 6.283185f
                                    val mapped = (i.toFloat() / barCount) * bands.size
                                    val idx0 = mapped.toInt() % bands.size
                                    val idx1 = (idx0 + 1) % bands.size
                                    val frac = mapped - mapped.toInt()
                                    val bandVal = bands[idx0] * (1f - frac) + bands[idx1] * frac
                                    val wave = 0.5f + 0.5f * kotlin.math.sin(angle * 3f - pulsePhase * 2.4f)
                                    val targetY = (0.35f + wave * 0.85f + bandVal * 1.95f).coerceIn(0.28f, 3.0f) * weight
                                    barEntity.components[TransformComponent::class.java]?.let { tc ->
                                        val prevY = tc.scaleVector.y
                                        val smoothY = prevY + (targetY - prevY) * barSmoothAlpha
                                        tc.scaleVector = Vector3(1f, smoothY, 1f)
                                        tc.position = Vector3(tc.position.x, 0.012f + smoothY * 0.0045f, tc.position.z)
                                    }
                                }
                            }
                            handles.auraDiscEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                val s = 1.0f + pulse * 0.08f + kotlin.math.sin(pulsePhase) * 0.02f
                                tc.scaleVector = Vector3(s, 1f, s)
                            }
                        }
                        PlayerVisualModel.ANTIQUE_GRAMOPHONE -> {
                            // Spin horizontal vinyl record clockwise (-Y) AND turn the side hand-crank around its X shaft seamlessly
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, -angleDeg, 0f)
                            }
                            handles.tonearmPivotEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(angleDeg, 0f, 0f)
                            }
                        }
                        PlayerVisualModel.GLASS_LYRIC_PRISM -> {
                            val pistonZ = 0.0358f + frame.bass * 0.0028f
                            handles.wooferEntities.forEach { woofer ->
                                woofer.components[TransformComponent::class.java]?.let { tc ->
                                    tc.position = Vector3(tc.position.x, tc.position.y, pistonZ)
                                }
                            }
                        }
                        PlayerVisualModel.IPOD_CLASSIC_7TH -> Unit
                        PlayerVisualModel.VERTICAL_TRIPOD_VINYL -> {
                            val activeAudio = frame.isAudioOutputActive
                            val bass = if (activeAudio) frame.bass else 0f
                            // Spin vertical vinyl disc & album cover clockwise around Z
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, 0f, -angleDeg)
                            }
                            // Continuous flowing 360° rainbow RGB halo rotation + seamless sinusoidal breathing
                            handles.auraDiscEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, 0f, angleDeg)
                                val s = 1.0f + bass * 0.026f + kotlin.math.sin(tSec * 2.4).toFloat() * 0.008f
                                tc.scaleVector = Vector3(s, s, 1f)
                            }
                            // Subtle bass inner pulse ring tucked behind vinyl edge
                            handles.orbitalRing1Entity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                val ps = 1.0f + bass * 0.045f
                                tc.scaleVector = Vector3(ps, 1f, ps)
                            }
                            // Articulated J-tonearm resting on groove with seamless continuous micro-tracking tremor
                            handles.tonearmPivotEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                val microTremor = if (activeAudio) {
                                    kotlin.math.sin(tSec * 7.4).toFloat() * (0.28f + bass * 0.55f)
                                } else {
                                    0f
                                }
                                tc.eulerAngles = EulerAngles(0f, 0f, microTremor)
                            }
                        }
                        PlayerVisualModel.SPLASH_SCULPTURE_VINYL -> {
                            val activeAudio = frame.isAudioOutputActive
                            val bass = if (activeAudio) frame.bass else 0f
                            // Upright sculpture vinyl disc + live album cover spin around Z
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, 0f, -angleDeg)
                            }
                            // Seamless infinite sinusoidal vertical floating loop for the 4 musical note & sparkle star groups
                            val amps = floatArrayOf(0.0062f, 0.0056f, 0.0046f, 0.0050f)
                            val omega = doubleArrayOf(2.6, 3.1, 3.6, 3.3)
                            val phases = doubleArrayOf(0.0, 1.7, 3.1, 4.6)
                            val energyBoost = 0.72f + bass * 0.55f
                            handles.floatingParticleEntities.forEachIndexed { idx, noteEntity ->
                                noteEntity.components[TransformComponent::class.java]?.let { tc ->
                                    val yOff = kotlin.math.sin(
                                        tSec * omega[idx % omega.size] + phases[idx % phases.size],
                                    ).toFloat() * amps[idx % amps.size] * energyBoost
                                    tc.position = Vector3(0f, yOff, 0f)
                                }
                            }
                        }
                        PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON -> {
                            // 90fps sinusoidal hover + 108-bar smooth aurora spectrum + aura breathing
                            val floatY = 0.024f + kotlin.math.sin(tSec * 2.1).toFloat() * 0.0034f
                            val swayYaw = kotlin.math.sin(tSec * 1.35).toFloat() * 5.2f
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.position = Vector3(0f, floatY, -0.010f)
                                tc.eulerAngles = EulerAngles(-4f, swayYaw, 0f)
                            }
                            animState.auraAngleDeg = (animState.auraAngleDeg + 12f * dt) % 360f
                            handles.auraDiscEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, -animState.auraAngleDeg, 0f)
                                val s = 1.0f + pulse * 0.10f + kotlin.math.sin(pulsePhase) * 0.03f
                                tc.scaleVector = Vector3(s, 1f, s)
                            }
                            val barCount = handles.spectrumBarEntities.size
                            if (barCount > 0 && bands.isNotEmpty()) {
                                for (i in 0 until barCount) {
                                    val barEntity = handles.spectrumBarEntities[i]
                                    val angle = handles.spectrumBarAngles.getOrElse(i) { 0f }
                                    val mapped = (i.toFloat() / barCount) * bands.size
                                    val idx0 = mapped.toInt() % bands.size
                                    val idx1 = (idx0 + 1) % bands.size
                                    val frac = mapped - mapped.toInt()
                                    val bandVal = bands[idx0] * (1f - frac) + bands[idx1] * frac
                                    val wave = 0.5f + 0.5f * kotlin.math.sin(angle * 3f - pulsePhase * 2.5f)
                                    val targetY = (0.35f + wave * 1.15f + bandVal * 2.1f).coerceIn(0.3f, 3.4f)
                                    barEntity.components[TransformComponent::class.java]?.let { tc ->
                                        val prevY = tc.scaleVector.y
                                        val smoothY = prevY + (targetY - prevY) * barSmoothAlpha
                                        tc.scaleVector = Vector3(1f, smoothY, 1f)
                                        tc.position = Vector3(tc.position.x, -0.012f + smoothY * 0.005f, tc.position.z)
                                    }
                                }
                            }
                        }
                        PlayerVisualModel.SOLAR_ECLIPSE_AURA -> {
                            // 90fps dual orbital rings + 72-bar smooth solar corona spectrum
                            animState.orbital1Deg = (animState.orbital1Deg + 33.6f * dt) % 360f
                            animState.orbital2Deg = (animState.orbital2Deg + 26.4f * dt) % 360f
                            handles.orbitalRing1Entity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(24f, -animState.orbital1Deg, 16f)
                            }
                            handles.orbitalRing2Entity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(-22f, animState.orbital2Deg, -18f)
                            }
                            val barCount = handles.spectrumBarEntities.size
                            val centerX = -0.042f
                            val centerY = 0.012f
                            if (barCount > 0 && bands.isNotEmpty()) {
                                for (i in 0 until barCount) {
                                    val barEntity = handles.spectrumBarEntities[i]
                                    val angle = handles.spectrumBarAngles.getOrElse(i) { 0f }
                                    val mapped = (i.toFloat() / barCount) * bands.size
                                    val idx0 = mapped.toInt() % bands.size
                                    val idx1 = (idx0 + 1) % bands.size
                                    val frac = mapped - mapped.toInt()
                                    val bandVal = bands[idx0] * (1f - frac) + bands[idx1] * frac
                                    val wave = 0.5f + 0.5f * kotlin.math.sin(angle * 4f - pulsePhase * 2.2f)
                                    val targetY = (0.45f + wave * 0.75f + bandVal * 1.85f).coerceIn(0.4f, 2.95f)
                                    barEntity.components[TransformComponent::class.java]?.let { tc ->
                                        val prevY = tc.scaleVector.y
                                        val smoothY = prevY + (targetY - prevY) * barSmoothAlpha
                                        val rCenter = 0.046f + smoothY * 0.005f
                                        tc.scaleVector = Vector3(1f, smoothY, 1f)
                                        tc.position = Vector3(
                                            centerX + kotlin.math.cos(angle) * rCenter,
                                            centerY + kotlin.math.sin(angle) * rCenter,
                                            tc.position.z,
                                        )
                                    }
                                }
                            }
                        }
                        PlayerVisualModel.HOLO_EQUALIZER_STAGE -> {
                            val floatY = -0.002f + kotlin.math.sin(tSec * 2.2).toFloat() * 0.0024f
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.position = Vector3(0f, floatY, 0.028f)
                            }
                            animState.auraAngleDeg = (animState.auraAngleDeg + 14.4f * dt) % 360f
                            handles.auraDiscEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, -animState.auraAngleDeg, 0f)
                            }
                            val barCount = handles.spectrumBarEntities.size
                            if (barCount > 0 && bands.isNotEmpty()) {
                                for (i in 0 until barCount) {
                                    val barEntity = handles.spectrumBarEntities[i]
                                    val fracPos = handles.spectrumBarAngles.getOrElse(i) { 0.5f }
                                    val mapped = fracPos * bands.size
                                    val idx0 = mapped.toInt().coerceIn(0, bands.size - 1)
                                    val idx1 = (idx0 + 1).coerceIn(0, bands.size - 1)
                                    val frac = mapped - idx0
                                    val bandVal = bands[idx0] * (1f - frac) + bands[idx1] * frac
                                    val wave = 0.5f + 0.5f * kotlin.math.sin(fracPos * 9f + pulsePhase * 2f)
                                    val targetY = (0.55f + wave * 0.85f + bandVal * 2.4f).coerceIn(0.45f, 3.6f)
                                    barEntity.components[TransformComponent::class.java]?.let { tc ->
                                        val prevY = tc.scaleVector.y
                                        val smoothY = prevY + (targetY - prevY) * barSmoothAlpha
                                        tc.scaleVector = Vector3(1f, smoothY, 1f)
                                        tc.position = Vector3(tc.position.x, -0.032f + smoothY * 0.009f, tc.position.z)
                                    }
                                }
                            }
                        }
                        PlayerVisualModel.WAVEFORM_PARTICLE_RING -> {
                            val rawBands = frame.rawSpectrum.ifEmpty { frame.spectrum }
                            val pcmPeak = frame.pcmSignedPeak
                            val pcmRms = frame.pcmRms
                            val activeAudio = frame.isAudioOutputActive
                            val innerBaseY = -0.024f
                            // Inner 48 frequency needles at 90fps
                            val needleCount = handles.spectrumBarEntities.size
                            if (needleCount > 0 && rawBands.isNotEmpty()) {
                                for (i in 0 until needleCount) {
                                    val needle = handles.spectrumBarEntities[i]
                                    val mapped = (i.toFloat() / needleCount) * rawBands.size
                                    val idx0 = mapped.toInt() % rawBands.size
                                    val idx1 = (idx0 + 1) % rawBands.size
                                    val frac = mapped - mapped.toInt()
                                    val bandVal = rawBands[idx0] * (1f - frac) + rawBands[idx1] * frac
                                    val targetY = if (activeAudio) {
                                        if (bandVal < 0.08f || pcmRms < 0.04f) {
                                            0.14f
                                        } else {
                                            val effNeedle = ((bandVal - 0.08f) / 0.92f).coerceIn(0f, 1f)
                                            (0.16f + effNeedle * effNeedle * 2.1f + pcmRms * 0.65f).coerceIn(0.14f, 2.4f)
                                        }
                                    } else {
                                        0.14f
                                    }
                                    needle.components[TransformComponent::class.java]?.let { tc ->
                                        val prevY = tc.scaleVector.y
                                        val smoothY = prevY + (targetY - prevY) * barSmoothAlpha
                                        tc.scaleVector = Vector3(1f, smoothY, 1f)
                                        tc.position = Vector3(tc.position.x, innerBaseY + smoothY * 0.00225f, tc.position.z)
                                    }
                                }
                            }
                            // 24 floating luminous micro-particles at 90fps
                            handles.floatingParticleEntities.forEachIndexed { idx, pEntity ->
                                val phase = ((pulsePhase * 0.18f + idx * 0.137f) % 1.0f + 1.0f) % 1.0f
                                val driftY = if (activeAudio) {
                                    innerBaseY + 0.010f + phase * (0.072f + pcmRms * 0.022f)
                                } else {
                                    innerBaseY + 0.014f + (idx % 5) * 0.010f
                                }
                                val s = if (activeAudio) (0.7f + (1f - phase) * 0.6f + pulse * 0.35f) else 0.6f
                                pEntity.components[TransformComponent::class.java]?.let { tc ->
                                    tc.position = Vector3(tc.position.x, driftY, tc.position.z)
                                    tc.scaleVector = Vector3(s, s, s)
                                }
                            }
                            val flux = frame.spectralFlux
                            val centroid = frame.spectralCentroid
                            val zcr = frame.pcmZeroCrossingRate
                            val bass = frame.bass
                            val high = frame.high
                            val pcmSamples = frame.pcmSamples
                            val sliceStarts = floatArrayOf(0.00f, 0.19f, 0.44f, 0.69f)
                            val sliceEnds = floatArrayOf(0.19f, 0.44f, 0.69f, 1.00f)

                            // Synchronized angular speed keeps all 4 slanted beams at exact 90° spacing
                            val deltaDeg = 42f * dt

                            handles.waveformRings.forEachIndexed { ringIdx, ring ->
                                fun aimSweepBeamToHeight(targetH: Float) {
                                    val deltaY = (ring.baseY - ring.originY) + targetH
                                    val beamLen = kotlin.math.hypot(ring.radius.toDouble(), deltaY.toDouble()).toFloat()
                                    val rollZDeg = -Math.toDegrees(
                                        kotlin.math.atan2(ring.radius.toDouble(), deltaY.toDouble()),
                                    ).toFloat()
                                    ring.sweepBeamEntity.components[TransformComponent::class.java]?.let { tc ->
                                        tc.position = Vector3(ring.radius * 0.5f, deltaY * 0.5f, 0f)
                                        tc.eulerAngles = EulerAngles(0f, 0f, rollZDeg)
                                        tc.scaleVector = Vector3(1f, beamLen, 1f)
                                    }
                                }

                                // Pause sweep & flatten laser tip calmly whenever external source is silent/muted
                                if (!frame.isAudioOutputActive) {
                                    aimSweepBeamToHeight(0f)
                                    return@forEachIndexed
                                }

                                ring.currentAngleDeg = (ring.currentAngleDeg + deltaDeg) % 360f
                                ring.sweepPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                    tc.eulerAngles = EulerAngles(0f, -ring.currentAngleDeg, 0f)
                                }

                                val bandEnergy = sampleBandSliceEnergy(
                                    bands = rawBands,
                                    startFrac = sliceStarts.getOrElse(ringIdx) { 0f },
                                    endFrac = sliceEnds.getOrElse(ringIdx) { 1f },
                                )

                                val rawLevel = (bandEnergy * 0.56f + pcmRms * 0.30f + flux * 0.14f).coerceIn(0f, 1f)
                                val noiseFloor = 0.09f
                                val dynamicAmp = if (rawLevel <= noiseFloor || pcmRms < 0.04f) {
                                    0f
                                } else {
                                    Math.pow(((rawLevel - noiseFloor) / (1f - noiseFloor)).coerceIn(0f, 1f).toDouble(), 1.15).toFloat()
                                }

                                // Every frame: virtual 45-55 Hz high-frequency seismic laser tip tremor modulated by real audio
                                val liveH = if (dynamicAmp <= 0f) {
                                    0f
                                } else {
                                    val osc1 = kotlin.math.sin(seismicClockSec * (285f + ringIdx * 41f))
                                    val osc2 = kotlin.math.sin(seismicClockSec * (179f + ringIdx * 29f))
                                    val pcmSample = if (pcmSamples.isNotEmpty()) {
                                        pcmSamples[(ring.totalStepsWritten * 5 + ringIdx * 7) % pcmSamples.size]
                                    } else {
                                        pcmPeak
                                    }
                                    val virtualWave = (osc1 * 0.60f + osc2 * 0.25f + pcmSample * 0.35f).coerceIn(-1f, 1f)
                                    if (virtualWave >= -0.15f) {
                                        (0.12f + 0.88f * kotlin.math.abs(virtualWave)) * dynamicAmp * ring.maxPeakHeight
                                    } else {
                                        -(kotlin.math.abs(virtualWave) * 0.14f * dynamicAmp * ring.maxPeakHeight)
                                    }
                                }
                                aimSweepBeamToHeight(liveH)

                                val n = ring.vertexCount // 64 pre-baked acoustic morphology panels
                                val visibleCount = (n * 3) / 4 // Exact 3/4 circle (48 panels)
                                if (n > 0) {
                                    val exactPanelF = (ring.currentAngleDeg / 360f) * n
                                    val currPanel = exactPanelF.toInt().coerceIn(0, n - 1)
                                    val panelFrac = (exactPanelF - currPanel).coerceIn(0.02f, 1.0f)
                                    val clearCount = n - visibleCount

                                    fun selectAcousticTexture(): com.pico.spatial.core.ecs.resource.TextureResource {
                                        if (dynamicAmp <= 0f || ring.archetypeTextures.isEmpty()) {
                                            return ring.flatRibbonTexture
                                        }
                                        val archIdx = when {
                                            dynamicAmp < 0.22f -> 0 // LOW_RIPPLE
                                            dynamicAmp > 0.78f && pcmRms > 0.55f -> 4 // CLIMAX_STORM
                                            flux > 0.34f && (flux > bandEnergy * 0.65f || kotlin.math.abs(pcmPeak) > 0.72f) -> 1 // SINGLE_NEEDLE
                                            zcr > 0.38f || centroid > 0.58f || (ringIdx >= 2 && high > bass * 0.9f) -> 3 // HIGH_SEISMOGRAPH
                                            else -> 2 // BASS_MOUNTAIN
                                        }
                                        val scaleTier = when {
                                            dynamicAmp < 0.42f -> 0
                                            dynamicAmp < 0.74f -> 1
                                            else -> 2
                                        }
                                        val variantIdx = (
                                            (ring.totalStepsWritten * 7 + ringIdx * 5 + (kotlin.math.abs(pcmPeak) * 19f).toInt() + (flux * 13f).toInt()) and
                                                0x7FFFFFFF
                                            ) % 3
                                        return ring.archetypeTextures[archIdx][scaleTier][variantIdx]
                                    }

                                    fun finalizePanelFullWidth(pIdx: Int) {
                                        val mPos = ring.panelMidPositions.getOrNull(pIdx) ?: return
                                        ring.segmentEntities.getOrNull(pIdx)?.components?.get(TransformComponent::class.java)?.let { tc ->
                                            tc.position = mPos
                                            tc.scaleVector = Vector3(1f, 1f, 1f)
                                        }
                                    }

                                    fun activateNewPanel(pIdx: Int) {
                                        val chosenTex = selectAcousticTexture()
                                        ring.segmentMaterials.getOrNull(pIdx)?.let { mat ->
                                            mat.setBaseColorTexture(chosenTex)
                                            mat.setBaseColor(Color4(2.2f, 2.25f, 2.4f, 1f))
                                            mat.setOpacity(1f)
                                        }
                                        ring.writtenMask[pIdx] = true
                                        ring.totalStepsWritten++

                                        // Clear the leading 1/4 circle (16 panels = 90°) ahead of laser beam
                                        for (k in 1..clearCount) {
                                            val clearIdx = (pIdx + k) % n
                                            if (ring.writtenMask[clearIdx]) {
                                                ring.writtenMask[clearIdx] = false
                                                hideWaveSegment(ring, clearIdx)
                                            }
                                        }

                                        // Bright plateau for first 35% behind beam, then smooth fade across remaining 3/4 circle
                                        for (age in 0 until visibleCount) {
                                            val segIdx = (pIdx - age + n * 2) % n
                                            if (!ring.writtenMask[segIdx]) continue
                                            val progress = age.toFloat() / visibleCount.toFloat()
                                            val fade = (if (progress <= 0.35f) {
                                                1.0f - (progress / 0.35f) * 0.12f
                                            } else {
                                                val tail = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f)
                                                0.88f * Math.pow((1f - tail).toDouble(), 1.35).toFloat()
                                            }).coerceIn(0f, 1f)
                                            ring.segmentMaterials.getOrNull(segIdx)?.let { mat ->
                                                mat.setBaseColor(Color4(2.2f * fade, 2.25f * fade, 2.4f * fade, fade))
                                                mat.setOpacity(fade)
                                            }
                                        }
                                    }

                                    if (ring.activePanelIdx < 0) {
                                        ring.activePanelIdx = currPanel
                                        activateNewPanel(currPanel)
                                    } else if (currPanel != ring.activePanelIdx) {
                                        finalizePanelFullWidth(ring.activePanelIdx)
                                        var cursor = ring.activePanelIdx
                                        var steps = 0
                                        while (cursor != currPanel && steps < 8) {
                                            cursor = (cursor + 1) % n
                                            activateNewPanel(cursor)
                                            if (cursor != currPanel) {
                                                finalizePanelFullWidth(cursor)
                                            }
                                            steps++
                                        }
                                        ring.activePanelIdx = currPanel
                                    }

                                    // Every frame: 0-lag progressive unrolling keeps radar laser strictly at leading front edge
                                    val sPos = ring.panelStartPositions.getOrNull(currPanel)
                                    val ePos = ring.panelEndPositions.getOrNull(currPanel)
                                    if (sPos != null && ePos != null) {
                                        val halfFrac = panelFrac * 0.5f
                                        ring.segmentEntities.getOrNull(currPanel)?.components?.get(TransformComponent::class.java)?.let { tc ->
                                            tc.position = Vector3(
                                                sPos.x + (ePos.x - sPos.x) * halfFrac,
                                                sPos.y,
                                                sPos.z + (ePos.z - sPos.z) * halfFrac,
                                            )
                                            tc.scaleVector = Vector3(panelFrac, 1f, 1f)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        SharedPlatterClock.currentAngleDeg(false)
    }

    // Keep previous album cover until the next track's cover finishes loading (prevents orange flash)
    var displayedCoverBytes by remember { mutableStateOf<ByteArray?>(customCoverBytes) }
    LaunchedEffect(trackTitle, customCoverBytes) {
        if (customCoverBytes != null && customCoverBytes.isNotEmpty()) {
            displayedCoverBytes = customCoverBytes
        } else {
            delay(900L)
            displayedCoverBytes = null
        }
    }

    // Album cover bitmap: full-bleed square for square-cover models, circular vinyl label for disc models
    val effectiveSourceId = if (isLocalSource) "local" else activeSourceId
    val usesSquareCover = visualModel == PlayerVisualModel.GLASS_LYRIC_PRISM ||
        visualModel == PlayerVisualModel.IPOD_CLASSIC_7TH ||
        visualModel == PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON
    val coverLabelBitmap = remember(visualModel, displayedCoverBytes, effectiveSourceId, coverHue) {
        if (usesSquareCover) {
            createSquareAlbumCoverBitmap(
                sourceId = effectiveSourceId,
                coverHueHex = coverHue,
                customCoverBytes = displayedCoverBytes,
            )
        } else {
            createVinylCoverLabelBitmap(
                title = trackTitle,
                artist = trackArtist,
                sourceId = effectiveSourceId,
                coverHueHex = coverHue,
                customCoverBytes = displayedCoverBytes,
            )
        }
    }

    LaunchedEffect(coverLabelBitmap, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        runCatching {
            val texture = TextureResource.create(coverLabelBitmap)
            handles.coverLabelMaterial.setBaseColorTexture(texture)
        }
    }

    LaunchedEffect(coverLabelBitmap, trackTitle, trackArtist, isPlaying, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        if (handles.visualModel == PlayerVisualModel.SOLAR_ECLIPSE_AURA ||
            handles.visualModel == PlayerVisualModel.HOLO_EQUALIZER_STAGE
        ) return@LaunchedEffect
        val cardMat = handles.infoCardMaterial ?: return@LaunchedEffect
        runCatching {
            val cardBmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                createFloatingInfoCardBitmap(coverLabelBitmap, trackTitle, trackArtist)
            }
            cardMat.setBaseColorTexture(TextureResource.create(cardBmp))
            cardBmp.recycle()
        }
    }

    LaunchedEffect(coverLabelBitmap, trackTitle, trackArtist, trackElapsed, isPlaying, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        if (handles.visualModel != PlayerVisualModel.SOLAR_ECLIPSE_AURA &&
            handles.visualModel != PlayerVisualModel.HOLO_EQUALIZER_STAGE
        ) return@LaunchedEffect
        val cardMat = handles.infoCardMaterial ?: return@LaunchedEffect
        runCatching {
            val accent = if (handles.visualModel == PlayerVisualModel.SOLAR_ECLIPSE_AURA) "#FFD166" else "#38BDF8"
            val cardBmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                createHoloMediaCardBitmap(
                    coverBitmap = coverLabelBitmap,
                    title = trackTitle,
                    artist = trackArtist,
                    elapsed = trackElapsed,
                    isPlaying = isPlaying,
                    accentHex = accent,
                )
            }
            cardMat.setBaseColorTexture(TextureResource.create(cardBmp))
            cardBmp.recycle()
        }
    }

    // Dynamic LED Screen bitmap ONLY for models that actually have a plinth/clock LED screen
    val needsMarquee = visualModel == PlayerVisualModel.CLASSIC_VINYL
    val needsLedScreen = visualModel == PlayerVisualModel.CLASSIC_VINYL || visualModel == PlayerVisualModel.VERTICAL_TRIPOD_VINYL
    var marqueeOffset by remember(visualModel) { mutableFloatStateOf(0f) }
    LaunchedEffect(needsMarquee, isPlaying, trackTitle) {
        if (!needsMarquee) return@LaunchedEffect
        marqueeOffset = 0f
        while (isPlaying) {
            delay(650L)
            marqueeOffset += 18f
        }
    }

    val marqueeStep = if (needsMarquee) (marqueeOffset / 18f).toInt() else 0
    val ledScreenBitmap = remember(
        visualModel, trackTitle, trackArtist, trackElapsed, isPlaying, effectiveSourceId, marqueeStep,
    ) {
        when (visualModel) {
            PlayerVisualModel.VERTICAL_TRIPOD_VINYL -> createVerticalTripodLedBitmap(
                elapsed = trackElapsed,
                isPlaying = isPlaying,
            )
            PlayerVisualModel.CLASSIC_VINYL -> createTurntableLedScreenBitmap(
                title = trackTitle,
                artist = trackArtist,
                elapsed = trackElapsed,
                isPlaying = isPlaying,
                sourceId = effectiveSourceId,
                marqueeOffset = marqueeOffset,
            )
            else -> null
        }
    }

    LaunchedEffect(ledScreenBitmap, sceneHandles) {
        if (!needsLedScreen) return@LaunchedEffect
        val bmp = ledScreenBitmap ?: return@LaunchedEffect
        val handles = sceneHandles ?: return@LaunchedEffect
        val ledMat = handles.ledScreenMaterial ?: return@LaunchedEffect
        runCatching {
            val texture = TextureResource.create(bmp)
            ledMat.setBaseColor(Color4.WHITE)
            ledMat.setBaseColorTexture(texture)
        }
    }

    LaunchedEffect(currentLyricText, nextLyricText, isPlaying, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        val lyricMat = handles.floatingLyricMaterial ?: return@LaunchedEffect
        runCatching {
            val lyricBmp = when (handles.visualModel) {
                PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON,
                PlayerVisualModel.HOLO_EQUALIZER_STAGE -> createCyanFloatingLyricBitmap(
                    currentLyric = currentLyricText,
                    nextLyric = nextLyricText,
                    isPlaying = isPlaying,
                    beatPulse = VinylPlaybackEngine.visualizerFrame.value.beatPulse,
                )
                else -> createFloatingLyricBitmap(
                    currentLyric = currentLyricText,
                    nextLyric = nextLyricText,
                    isPlaying = isPlaying,
                    beatPulse = VinylPlaybackEngine.visualizerFrame.value.beatPulse,
                )
            }
            lyricMat.setBaseColorTexture(TextureResource.create(lyricBmp))
        }
    }

    LaunchedEffect(coverLabelBitmap, trackTitle, trackArtist, currentLyricText, nextLyricText, isPlaying, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        val glassMat = handles.glassDisplayMaterial ?: return@LaunchedEffect
        runCatching {
            val glassBmp = createGlassPrismDisplayBitmap(
                coverBitmap = coverLabelBitmap,
                title = trackTitle,
                artist = trackArtist,
                currentLyric = currentLyricText,
                nextLyric = nextLyricText,
                isPlaying = isPlaying,
                beatPulse = VinylPlaybackEngine.visualizerFrame.value.beatPulse,
            )
            glassMat.setBaseColorTexture(TextureResource.create(glassBmp))
        }
    }

    LaunchedEffect(coverLabelBitmap, trackTitle, trackArtist, trackAlbum, trackElapsed, isPlaying, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        val ipodMat = handles.ipodScreenMaterial ?: return@LaunchedEffect
        runCatching {
            val ipodBmp = createIpodClassicScreenBitmap(
                coverBitmap = coverLabelBitmap,
                title = trackTitle,
                artist = trackArtist,
                album = trackAlbum,
                elapsed = trackElapsed,
                isPlaying = isPlaying,
            )
            ipodMat.setBaseColorTexture(TextureResource.create(ipodBmp))
        }
    }

    // Dynamic Play/Pause button icon texture (only for models that have their own 3D Play/Pause button)
    LaunchedEffect(isPlaying, visualModel, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        val btnMat = handles.playPauseBtnMaterial ?: return@LaunchedEffect
        runCatching {
            val iconStr = if (isPlaying) "⏸" else "▶"
            val bmp = createButtonIconBitmap(iconStr, visualModel.accentColorHex, "#1A1E28")
            btnMat.setBaseColorTexture(TextureResource.create(bmp))
        }
    }

    DisposableEffect(visualModel) {
        onDispose {
            runCatching { sceneHandles?.rootEntity?.destroy(true) }
            runCatching { wireframeHandles?.rootEntity?.destroy(true) }
            sceneHandles = null
            wireframeHandles = null
        }
    }

    val coroutineScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                contentDescription = "3D 空间独立黑胶唱片机（带有实体触觉按键、LED信息显示屏、防位移锁定）"
            },
        contentAlignment = Alignment.Center,
    ) {
        val btnNormalY = sceneHandles?.btnNormalY ?: 0.0045f
        val playNormalY = sceneHandles?.playNormalY ?: 0.0055f
        val btnNormalZ = sceneHandles?.btnNormalZ ?: 0f
        val playNormalZ = sceneHandles?.playNormalZ ?: 0f
        val pressAlongZ = sceneHandles?.pressAlongZ ?: false

        // Helper to animate tactile button press down (along -Y or -Z) and spring-back
        fun pressAndRelease(btnEntity: Entity?, restingY: Float, restingZ: Float) {
            btnEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                if (pressAlongZ) {
                    tc.position = Vector3(tc.position.x, tc.position.y, restingZ - 0.0022f)
                } else {
                    tc.position = Vector3(tc.position.x, restingY - 0.0035f, tc.position.z)
                }
                coroutineScope.launch {
                    kotlinx.coroutines.delay(130L)
                    if (pressAlongZ) {
                        tc.position = Vector3(tc.position.x, tc.position.y, restingZ)
                    } else {
                        tc.position = Vector3(tc.position.x, restingY, tc.position.z)
                    }
                }
            }
        }

        // Per-model real-meter physical fit inside the Volumetric container:
        // Maximizes each model proportionally while guaranteeing ±20° vertical pitch tilt stays unclipped.
        val lengthConverter = LocalPhysicalLengthConverter.current
        val containerWidthM = lengthConverter.dpToLength(maxWidth, LengthUnit.Meters).coerceAtLeast(0.05f)
        val containerHeightM = lengthConverter.dpToLength(maxHeight, LengthUnit.Meters).coerceAtLeast(0.05f)
        val containerDepthM = lengthConverter.dpToLength(minOf(maxWidth, maxHeight), LengthUnit.Meters).coerceAtLeast(0.05f)

        val cos20 = 0.9397f
        val sin20 = 0.3420f
        val safeFillW = 0.96f
        val safeFillHD = 0.93f
        val dynamicScale = minOf(
            (containerWidthM * safeFillW) / visualModel.modelWidthM,
            (containerHeightM * safeFillHD) / visualModel.modelHeightM,
            (containerDepthM * safeFillHD) / visualModel.modelDepthM,
        ).coerceIn(0.20f, 15.0f)

        val effectiveScale = dynamicScale * manualScale
        val bottomClearanceM = (visualModel.modelBottomExtentM * cos20 + (visualModel.modelDepthM * 0.35f) * sin20) * effectiveScale + 0.002f
        val targetRootY = (-containerHeightM * 0.5f + bottomClearanceM).coerceIn(-containerHeightM * 0.48f, 0f) + manualOffsetY
        val targetRootZ = manualOffsetZ

        // ==========================================
        // 3D SPATIAL VIEW (TURNTABLE + REAL PHYSICAL BUTTONS + LED SCREEN)
        // ==========================================
        key(visualModel) {
            SpatialView(
                modifier = Modifier
                    .fillMaxSize()
                .pointerInput(Unit) {
                    // Tap detection for 3D physical buttons or disc directly on the deck
                    detectSpatialTapGesture(context, TargetEntity.any()) { tapValue ->
                        val handles = sceneHandles ?: return@detectSpatialTapGesture
                        val target = tapValue.targetEntity ?: return@detectSpatialTapGesture
                        val targetName = runCatching { target.getName() }.getOrNull().orEmpty()
                        android.util.Log.d("SpatialPlayer3DStage", "Spatial tap on entity name='$targetName'")

                        val allowBodyTapPlayPause = handles.visualModel != PlayerVisualModel.IPOD_CLASSIC_7TH

                        when {
                            (handles.playPauseBtnEntity != null && (target == handles.playPauseBtnEntity || targetName == "Btn3DPlayPause")) ||
                            (allowBodyTapPlayPause && (target == handles.vinylDiscEntity || targetName == "VinylGrooves" || target == handles.platterPivotEntity)) -> {
                                pressAndRelease(handles.playPauseBtnEntity, playNormalY, playNormalZ)
                                onTogglePlayPause()
                                onInteraction()
                            }
                            handles.prevBtnEntity != null && (target == handles.prevBtnEntity || targetName == "Btn3DPrevious") -> {
                                pressAndRelease(handles.prevBtnEntity, btnNormalY, btnNormalZ)
                                onPrevious()
                                onInteraction()
                            }
                            handles.nextBtnEntity != null && (target == handles.nextBtnEntity || targetName == "Btn3DNext") -> {
                                pressAndRelease(handles.nextBtnEntity, btnNormalY, btnNormalZ)
                                onNext()
                                onInteraction()
                            }
                            handles.lyricToggleBtnEntity != null && (target == handles.lyricToggleBtnEntity || targetName == "Btn3DLyricToggle") -> {
                                pressAndRelease(handles.lyricToggleBtnEntity, handles.lyricBtnNormalY, handles.lyricBtnNormalZ)
                                latestOnToggleDesktopLyric()
                                onInteraction()
                            }
                            handles.menuBtnEntity != null && (target == handles.menuBtnEntity || targetName == "Btn3DMenuMainUi") -> {
                                pressAndRelease(handles.menuBtnEntity, handles.menuBtnNormalY, handles.menuBtnNormalZ)
                                latestOnToggleMainUi()
                                onInteraction()
                            }
                            else -> {
                                onInteraction()
                            }
                        }
                    }
                }
                .pointerInput(visualModel) {
                    detectSpatialDragGesture(
                        targetedToEntity = TargetEntity.any(),
                        context = context,
                        onDrag = { spatialDragValue ->
                            val delta = spatialDragValue.dragAmount
                            userPitchDeg = (userPitchDeg + delta.y * 0.125f).coerceIn(-20f, 20f)
                            PerModelRotationStore.savePitchDeg(context, visualModel, userPitchDeg)
                            sceneHandles?.vinylRootEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(userPitchDeg, 0f, 0f)
                            }
                            onInteraction()
                        },
                    )
                },
            initial = { content, _ ->
                try {
                    android.util.Log.d(
                        "SpatialPlayer3DStage",
                        "SpatialView initial model=$visualModel containerDp=${maxWidth}x${maxHeight} containerM=${containerWidthM}x${containerHeightM}x${containerDepthM} scale=$effectiveScale rootY=$targetRootY",
                    )

                    val handles = buildMultiModel3DEntities(
                        coverBitmap = coverLabelBitmap,
                        ledBitmap = ledScreenBitmap ?: createTurntableLedScreenBitmap(
                            title = trackTitle,
                            artist = trackArtist,
                            elapsed = trackElapsed,
                            isPlaying = isPlaying,
                            sourceId = effectiveSourceId,
                            marqueeOffset = 0f,
                        ),
                        isPlaying = isPlaying,
                        currentVisualModel = visualModel,
                        rootY = targetRootY,
                        rootZ = targetRootZ,
                        pitchDeg = 0f,
                        trackTitle = trackTitle,
                        trackArtist = trackArtist,
                        trackAlbum = trackAlbum,
                        trackElapsed = trackElapsed,
                        currentLyricText = currentLyricText,
                        nextLyricText = nextLyricText,
                    )
                    handles.rootEntity.components[TransformComponent::class.java]?.let { tc ->
                        tc.position = Vector3(0f, targetRootY, targetRootZ)
                        tc.scaleVector = Vector3(effectiveScale, effectiveScale, effectiveScale)
                    }
                    handles.vinylRootEntity.components[TransformComponent::class.java]?.let { tc ->
                        tc.eulerAngles = EulerAngles(userPitchDeg, 0f, 0f)
                    }
                    // Sync vinyl platter rotation directly with Main Hub's SharedPlatterClock on load
                    val savedAnim = PerModelRotationStore.getAnimState(visualModel)
                    val syncedPlatterDeg = SharedPlatterClock.currentAngleDeg(isPlaying)
                    savedAnim.platterAngleDeg = syncedPlatterDeg
                    when (visualModel) {
                        PlayerVisualModel.YAMAHA_TT300_DECK,
                        PlayerVisualModel.CLASSIC_VINYL,
                        PlayerVisualModel.FLOATING_AURA_VINYL -> {
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, -syncedPlatterDeg, 0f)
                            }
                        }
                        PlayerVisualModel.ANTIQUE_GRAMOPHONE -> {
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, -syncedPlatterDeg, 0f)
                            }
                            handles.tonearmPivotEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(syncedPlatterDeg, 0f, 0f)
                            }
                        }
                        PlayerVisualModel.VERTICAL_TRIPOD_VINYL,
                        PlayerVisualModel.SPLASH_SCULPTURE_VINYL -> {
                            handles.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, 0f, -syncedPlatterDeg)
                            }
                        }
                        PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON,
                        PlayerVisualModel.HOLO_EQUALIZER_STAGE -> {
                            handles.auraDiscEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(0f, -savedAnim.auraAngleDeg, 0f)
                            }
                        }
                        PlayerVisualModel.SOLAR_ECLIPSE_AURA -> {
                            handles.orbitalRing1Entity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(24f, -savedAnim.orbital1Deg, 16f)
                            }
                            handles.orbitalRing2Entity?.components?.get(TransformComponent::class.java)?.let { tc ->
                                tc.eulerAngles = EulerAngles(-22f, savedAnim.orbital2Deg, -18f)
                            }
                        }
                        else -> Unit
                    }
                    val objectAudio = ObjectAudioComponent(
                        volume = if (isSpatialAudioEnabled) 1.0f else 0.0f,
                        directivity = Directivity(pattern = spatialSoundfieldMode.directivityAlpha, sharpness = 0.55f),
                        distanceAttenuationMode = DistanceAttenuationMode.INVERSE_SQUARED,
                        reverbVolume = when (spatialSoundfieldMode) {
                            SpatialSoundfieldMode.DESK_NEARFIELD -> 0.15f
                            SpatialSoundfieldMode.ROOM_SURROUND -> 0.35f
                            SpatialSoundfieldMode.CONCERT_HALL -> 0.65f
                        },
                    )
                    handles.rootEntity.components.set(objectAudio)
                    // Universal front studio key + fill lighting (balanced on PBR GLB turntable)
                    val isPbrGlb = visualModel == PlayerVisualModel.YAMAHA_TT300_DECK
                    attachFrontStudioLight(
                        handles.rootEntity,
                        keyIntensity = if (isPbrGlb) 1.15f else 2.0f,
                        fillIntensity = if (isPbrGlb) 0.55f else 1.0f,
                    )
                    content.addEntity(handles.rootEntity)
                    sceneHandles = handles
                    android.util.Log.d("SpatialPlayer3DStage", "SpatialView initial SUCCESS! Root entity added.")
                } catch (e: Throwable) {
                    android.util.Log.e("SpatialPlayer3DStage", "FATAL: Error building 3D entities in initial!", e)
                }
            },
            update = { content, _ ->
                val handles = sceneHandles ?: return@SpatialView
                runCatching {
                    wireframeHandles?.let { wf ->
                        updateVolumeWireframe(wf, containerWidthM, containerHeightM, containerDepthM)
                    }
                    handles.rootEntity.components[TransformComponent::class.java]?.let { tc ->
                        tc.position = Vector3(0f, targetRootY, targetRootZ)
                        tc.scaleVector = Vector3(effectiveScale, effectiveScale, effectiveScale)
                    }
                    handles.vinylRootEntity.components[TransformComponent::class.java]?.let { tc ->
                        tc.eulerAngles = EulerAngles(userPitchDeg, 0f, 0f)
                    }
                    // Update Spatial Audio soundfield parameters dynamically
                    handles.rootEntity.components[ObjectAudioComponent::class.java]?.let { audio ->
                        audio.volume = if (isSpatialAudioEnabled) 1.0f else 0.0f
                        audio.directivity = Directivity(pattern = spatialSoundfieldMode.directivityAlpha, sharpness = 0.55f)
                        audio.reverbVolume = when (spatialSoundfieldMode) {
                            SpatialSoundfieldMode.DESK_NEARFIELD -> 0.15f
                            SpatialSoundfieldMode.ROOM_SURROUND -> 0.35f
                            SpatialSoundfieldMode.CONCERT_HALL -> 0.65f
                        }
                    }

                    // Static / paused state updates only — all active 90fps spectrum & aura animations run in withFrameNanos!
                    when (handles.visualModel) {
                        PlayerVisualModel.YAMAHA_TT300_DECK -> Unit

                        PlayerVisualModel.CLASSIC_VINYL -> {
                            handles.tonearmMaterial?.setBaseColor(
                                Color4.fromSRGBHex(if (isPlaying || isTonearmCueing) "#E6C068" else "#B8B0A0"),
                            )
                        }

                        PlayerVisualModel.FLOATING_AURA_VINYL -> {
                            handles.tonearmMaterial?.setBaseColor(
                                Color4.fromSRGBHex(if (isPlaying || isTonearmCueing) "#E8C984" else "#C2B69E"),
                            )
                            if (!isPlaying) {
                                handles.spectrumBarEntities.forEachIndexed { i, barEntity ->
                                    val weight = handles.spectrumBarWeights.getOrElse(i) { 1.0f }
                                    val restY = 0.25f * weight
                                    barEntity.components[TransformComponent::class.java]?.let { tc ->
                                        tc.scaleVector = Vector3(1f, restY, 1f)
                                        tc.position = Vector3(tc.position.x, 0.012f + restY * 0.0045f, tc.position.z)
                                    }
                                }
                                handles.auraDiscEntity?.components?.get(TransformComponent::class.java)
                                    ?.scaleVector = Vector3.ONE
                            }
                        }

                        PlayerVisualModel.GLASS_LYRIC_PRISM -> {
                            if (!isPlaying) {
                                handles.wooferEntities.forEach { woofer ->
                                    woofer.components[TransformComponent::class.java]?.let { tc ->
                                        tc.position = Vector3(tc.position.x, tc.position.y, 0.0358f)
                                    }
                                }
                            }
                        }

                        PlayerVisualModel.IPOD_CLASSIC_7TH,
                        PlayerVisualModel.ANTIQUE_GRAMOPHONE -> Unit

                        PlayerVisualModel.VERTICAL_TRIPOD_VINYL -> {
                            if (!isPlaying) {
                                handles.tonearmPivotEntity?.components?.get(TransformComponent::class.java)
                                    ?.eulerAngles = EulerAngles(0f, 0f, 24f)
                                handles.auraDiscEntity?.components?.get(TransformComponent::class.java)
                                    ?.scaleVector = Vector3.ONE
                                handles.orbitalRing1Entity?.components?.get(TransformComponent::class.java)
                                    ?.scaleVector = Vector3.ONE
                            }
                        }

                        PlayerVisualModel.SPLASH_SCULPTURE_VINYL -> {
                            if (!isPlaying) {
                                handles.floatingParticleEntities.forEach { noteEntity ->
                                    noteEntity.components[TransformComponent::class.java]?.position = Vector3.ZERO
                                }
                            }
                        }

                        PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON -> {
                            if (!isPlaying) {
                                handles.spectrumBarEntities.forEach { barEntity ->
                                    barEntity.components[TransformComponent::class.java]?.let { tc ->
                                        tc.scaleVector = Vector3(1f, 0.35f, 1f)
                                        tc.position = Vector3(tc.position.x, -0.012f + 0.35f * 0.005f, tc.position.z)
                                    }
                                }
                                handles.auraDiscEntity?.components?.get(TransformComponent::class.java)
                                    ?.scaleVector = Vector3.ONE
                            }
                        }

                        PlayerVisualModel.SOLAR_ECLIPSE_AURA -> {
                            if (!isPlaying) {
                                val centerX = -0.042f
                                val centerY = 0.012f
                                handles.spectrumBarEntities.forEachIndexed { i, barEntity ->
                                    val angle = handles.spectrumBarAngles.getOrElse(i) { 0f }
                                    val rCenter = 0.046f + 0.45f * 0.005f
                                    barEntity.components[TransformComponent::class.java]?.let { tc ->
                                        tc.scaleVector = Vector3(1f, 0.45f, 1f)
                                        tc.position = Vector3(
                                            centerX + kotlin.math.cos(angle) * rCenter,
                                            centerY + kotlin.math.sin(angle) * rCenter,
                                            tc.position.z,
                                        )
                                    }
                                }
                            }
                        }

                        PlayerVisualModel.HOLO_EQUALIZER_STAGE -> {
                            if (!isPlaying) {
                                handles.spectrumBarEntities.forEach { barEntity ->
                                    barEntity.components[TransformComponent::class.java]?.let { tc ->
                                        tc.scaleVector = Vector3(1f, 0.55f, 1f)
                                        tc.position = Vector3(tc.position.x, -0.032f + 0.55f * 0.009f, tc.position.z)
                                    }
                                }
                            }
                        }

                        PlayerVisualModel.WAVEFORM_PARTICLE_RING -> {
                            if (!isPlaying) {
                                val innerBaseY = -0.024f
                                handles.spectrumBarEntities.forEach { needle ->
                                    needle.components[TransformComponent::class.java]?.let { tc ->
                                        tc.scaleVector = Vector3(1f, 0.14f, 1f)
                                        tc.position = Vector3(tc.position.x, innerBaseY + 0.14f * 0.00225f, tc.position.z)
                                    }
                                }
                            }
                        }
                    }

                    // Play/Pause LED Status Ring (only for models with a 3D Play/Pause button)
                    handles.playPauseLedMaterial?.let { ledMat ->
                        val ledHex = if (isPlaying) handles.visualModel.accentColorHex else "#3B82F6"
                        ledMat.setBaseColor(Color4.fromSRGBHex(ledHex))
                        ledMat.setEmissiveColor(Color4.fromSRGBHex(ledHex))
                    }

                    // Smooth spring-back for pressed 3D buttons (if present on this model)
                    if (handles.pressAlongZ) {
                        val defaultBtnRestZ = handles.btnNormalZ
                        val playBtnRestZ = handles.playNormalZ
                        handles.playPauseBtnEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                            if (tc.position.z < playBtnRestZ) {
                                tc.position = Vector3(tc.position.x, tc.position.y, minOf(playBtnRestZ, tc.position.z + 0.0010f))
                            }
                        }
                        handles.prevBtnEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                            if (tc.position.z < defaultBtnRestZ) {
                                tc.position = Vector3(tc.position.x, tc.position.y, minOf(defaultBtnRestZ, tc.position.z + 0.0010f))
                            }
                        }
                        handles.nextBtnEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                            if (tc.position.z < defaultBtnRestZ) {
                                tc.position = Vector3(tc.position.x, tc.position.y, minOf(defaultBtnRestZ, tc.position.z + 0.0010f))
                            }
                        }
                    } else {
                        val defaultBtnRestY = handles.btnNormalY
                        val playBtnRestY = handles.playNormalY
                        handles.playPauseBtnEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                            if (tc.position.y < playBtnRestY) {
                                tc.position = Vector3(tc.position.x, minOf(playBtnRestY, tc.position.y + 0.0015f), tc.position.z)
                            }
                        }
                        handles.prevBtnEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                            if (tc.position.y < defaultBtnRestY) {
                                tc.position = Vector3(tc.position.x, minOf(defaultBtnRestY, tc.position.y + 0.0015f), tc.position.z)
                            }
                        }
                        handles.nextBtnEntity?.components?.get(TransformComponent::class.java)?.let { tc ->
                            if (tc.position.y < defaultBtnRestY) {
                                tc.position = Vector3(tc.position.x, minOf(defaultBtnRestY, tc.position.y + 0.0015f), tc.position.z)
                            }
                        }
                    }
                }
            },
        )
    }
}
}

private class VolumeWireframeHandles(
    val rootEntity: Entity,
    val xEdges: List<Entity>,
    val yEdges: List<Entity>,
    val zEdges: List<Entity>,
)

private fun buildVolumeWireframeEntity(
    widthM: Float,
    heightM: Float,
    depthM: Float,
): VolumeWireframeHandles {
    val root = Entity().apply {
        setName("VolumeContainerWireframe")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
    }
    val wireMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4.fromSRGBHex("#00F0FF"))
        setEmissiveColor(Color4(0f, 0.94f, 1.0f, 0.9f))
        setRoughness(0.3f)
        setMetallic(0f)
    }
    val unitMesh = MeshResource.createBox(Vector3(1f, 1f, 1f), 0f)
    val xEdges = List(4) { idx ->
        ModelEntity(unitMesh, wireMat).apply {
            setName("WireframeX_$idx")
            root.addChild(this)
        }
    }
    val yEdges = List(4) { idx ->
        ModelEntity(unitMesh, wireMat).apply {
            setName("WireframeY_$idx")
            root.addChild(this)
        }
    }
    val zEdges = List(4) { idx ->
        ModelEntity(unitMesh, wireMat).apply {
            setName("WireframeZ_$idx")
            root.addChild(this)
        }
    }
    val handles = VolumeWireframeHandles(root, xEdges, yEdges, zEdges)
    updateVolumeWireframe(handles, widthM, heightM, depthM)
    return handles
}

private fun updateVolumeWireframe(
    handles: VolumeWireframeHandles,
    widthM: Float,
    heightM: Float,
    depthM: Float,
) {
    val thickness = 0.0018f
    val halfW = (widthM * 0.5f - thickness * 0.5f).coerceAtLeast(0.01f)
    val halfH = (heightM * 0.5f - thickness * 0.5f).coerceAtLeast(0.01f)
    val halfD = (depthM * 0.5f - thickness * 0.5f).coerceAtLeast(0.01f)

    val ys = listOf(-halfH, halfH)
    val zs = listOf(-halfD, halfD)
    val xs = listOf(-halfW, halfW)

    var xi = 0
    for (y in ys) {
        for (z in zs) {
            handles.xEdges[xi++].components.set(
                TransformComponent(Vector3(0f, y, z), EulerAngles(0f, 0f, 0f), Vector3(widthM, thickness, thickness)),
            )
        }
    }
    var yi = 0
    for (x in xs) {
        for (z in zs) {
            handles.yEdges[yi++].components.set(
                TransformComponent(Vector3(x, 0f, z), EulerAngles(0f, 0f, 0f), Vector3(thickness, heightM, thickness)),
            )
        }
    }
    var zi = 0
    for (x in xs) {
        for (y in ys) {
            handles.zEdges[zi++].components.set(
                TransformComponent(Vector3(x, y, 0f), EulerAngles(0f, 0f, 0f), Vector3(thickness, thickness, depthM)),
            )
        }
    }
}

/**
 * Creates dynamic OLED/Dot-Matrix screen bitmap rendered onto the turntable chassis.
 * Supports marquee scrolling for long titles and artist text.
 */
internal fun createTurntableLedScreenBitmap(
    title: String,
    artist: String,
    elapsed: String,
    isPlaying: Boolean,
    sourceId: String,
    marqueeOffset: Float = 0f,
): Bitmap {
    val width = 512
    val height = 192
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val displayTitle = if (title.isBlank()) "网易云音乐" else title
    val displayArtist = if (artist.isBlank()) "PICO 空间黑胶" else artist
    val displayElapsed = if (elapsed.isBlank()) "00:00" else elapsed

    // Orient correctly for PICO box top face UV mapping (fixes upside-down LED text)
    canvas.rotate(180f, width / 2f, height / 2f)

    // Deep Hi-Fi OLED dark background
    canvas.drawColor(AndroidColor.parseColor("#0C0E14"))

    // Subtle border
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1F2432")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    canvas.drawRect(4f, 4f, width - 4f, height - 4f, borderPaint)

    // Top status line (Source tag & Play state)
    val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isPlaying) AndroidColor.parseColor("#FFB84D") else AndroidColor.parseColor("#4DF2FF")
        textSize = 24f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val sourceName = when (sourceId) {
        "qqmusic" -> "QQ MUSIC"
        "soda" -> "SODA MUSIC"
        "netease" -> "NETEASE"
        "local" -> "LOCAL HI-FI"
        else -> "SPATIAL VINYL"
    }
    val playStatus = if (isPlaying) "▶ 33⅓ RPM PLAYING" else "⏸ PAUSED"
    canvas.drawText("[$sourceName]  $playStatus", 24f, 44f, statusPaint)

    // Center Title line with Marquee Scrolling if too long
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 34f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val titleWidth = titlePaint.measureText(displayTitle)
    val maxViewWidth = width - 48f
    canvas.save()
    canvas.clipRect(20f, 56f, width - 20f, 116f)
    if (titleWidth > maxViewWidth) {
        val totalCycle = titleWidth - maxViewWidth + 120f
        val currentOffset = (marqueeOffset % totalCycle)
        canvas.drawText(displayTitle, 24f - currentOffset, 102f, titlePaint)
    } else {
        canvas.drawText(displayTitle, 24f, 102f, titlePaint)
    }
    canvas.restore()

    // Bottom info line: Artist & Elapsed Time with Marquee if needed
    val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#9CA3AF")
        textSize = 24f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }
    val infoText = "$displayArtist | $displayElapsed"
    val infoWidth = infoPaint.measureText(infoText)
    canvas.save()
    canvas.clipRect(20f, 122f, width - 20f, 176f)
    if (infoWidth > maxViewWidth) {
        val totalCycle = infoWidth - maxViewWidth + 80f
        val currentOffset = ((marqueeOffset * 0.7f) % totalCycle)
        canvas.drawText(infoText, 24f - currentOffset, 154f, infoPaint)
    } else {
        canvas.drawText(infoText, 24f, 154f, infoPaint)
    }
    canvas.restore()

    return bitmap
}

/**
 * Creates dedicated tactile switch icon for the Desktop Lyric toggle button.
 * Renders an upright speech bubble with inner lyric lines, glowing when ON.
 */
private fun createLyricButtonIconBitmap(
    isOn: Boolean,
    accentColorHex: String,
    bgHex: String,
    size: Int = 128,
): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Circular background
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(bgHex)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, bgPaint)

    // Outer tactile rim
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(accentColorHex)
        style = Paint.Style.STROKE
        strokeWidth = if (isOn) 6f else 3f
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f - 5f, rimPaint)

    // Upright speech bubble (speech body on top, tail at bottom-left pointing down)
    val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(accentColorHex)
        style = Paint.Style.FILL
    }
    val bubbleRect = RectF(size * 0.22f, size * 0.22f, size * 0.78f, size * 0.64f)
    canvas.drawRoundRect(bubbleRect, 14f, 14f, bubblePaint)

    val tailPath = android.graphics.Path().apply {
        moveTo(size * 0.34f, size * 0.62f)
        lineTo(size * 0.26f, size * 0.80f)
        lineTo(size * 0.46f, size * 0.62f)
        close()
    }
    canvas.drawPath(tailPath, bubblePaint)

    // Inner lyric text lines
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(bgHex)
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
    }
    canvas.drawLine(size * 0.35f, size * 0.38f, size * 0.65f, size * 0.38f, linePaint)
    canvas.drawLine(size * 0.35f, size * 0.49f, size * 0.56f, size * 0.49f, linePaint)

    return bitmap
}

private fun sampleBandSliceEnergy(
    bands: List<Float>,
    startFrac: Float,
    endFrac: Float,
): Float {
    if (bands.isEmpty()) return 0.25f
    val n = bands.size
    val startIdx = (startFrac * n).toInt().coerceIn(0, n - 1)
    val endIdx = (endFrac * n).toInt().coerceIn(startIdx + 1, n)
    var sum = 0f
    var peak = 0f
    var count = 0
    for (i in startIdx until endIdx) {
        val v = bands[i]
        sum += v
        if (v > peak) peak = v
        count++
    }
    if (count == 0) return 0.25f
    val avg = sum / count
    return (avg * 0.55f + peak * 0.45f).coerceIn(0f, 1.5f)
}

private fun hideWaveSegment(ring: WaveformRingHandle, segIdx: Int) {
    ring.segmentEntities.getOrNull(segIdx)?.components?.get(TransformComponent::class.java)?.let { tc ->
        tc.scaleVector = Vector3(0f, 0f, 0f)
    }
    ring.segmentMaterials.getOrNull(segIdx)?.let { mat ->
        mat.setBaseColor(Color4(0f, 0f, 0f, 0f))
        mat.setOpacity(0f)
    }
}
