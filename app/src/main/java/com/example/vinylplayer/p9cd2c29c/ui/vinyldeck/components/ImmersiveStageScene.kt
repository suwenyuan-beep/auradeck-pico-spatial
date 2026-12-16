package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.platform.VisualizerFrame
import com.pico.spatial.core.ecs.DrawOrderGroup
import com.pico.spatial.core.ecs.DrawOrderGroupComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Layer 1: Pure Listening Environments (ZERO baked-in effects).
 * Clean slate — Real-World MR is the built-in default; new VR environments will be added one by one.
 */
enum class StageEnvironmentMode(
    val label: String,
    val shortLabel: String,
    val description: String,
    @DrawableRes val previewRes: Int?,
    val accentColor: Color,
    val lyricGlowColor: Color,
    val badgeSubColor: Color,
    val isPureVr: Boolean,
) {
    REAL_MR(
        label = "现实环境 · MR 透视",
        shortLabel = "现实环境",
        description = "保留真实房间透视，不遮挡现实空间，自由搭配 3D 播放器听歌",
        previewRes = R.drawable.stage_preview_real_mr,
        accentColor = Color(0xFF38BDF8),
        lyricGlowColor = Color(0xFFF0F9FF),
        badgeSubColor = Color(0xFFBAE6FD),
        isPureVr = false,
    ),
    INDIGO_DEN_VR(
        label = "靛蓝私人影院 · Indigo Den",
        shortLabel = "靛蓝影院",
        description = "1:1 真实尺度私人放映厅 · 默认落座中央沙发正对巨幕，3 组 2K Cycles 氛围光烘焙",
        previewRes = R.drawable.stage_preview_indigo_den,
        accentColor = Color(0xFF6366F1),
        lyricGlowColor = Color(0xFFEEF2FF),
        badgeSubColor = Color(0xFFA5B4FC),
        isPureVr = true,
    ),
}

/**
 * Layer 2: Spatial Music Dynamic Effects (stackable on REAL_MR or ANY VR Environment).
 * Clean slate — new music-reactive dynamic effects will be crafted after Environments are finalized.
 */
enum class StageEffectMode(
    val label: String,
    val shortLabel: String,
    val description: String,
    @DrawableRes val previewRes: Int?,
    val accentColor: Color,
    val lyricGlowColor: Color,
    val badgeSubColor: Color,
) {
    NONE(
        label = "无特效 · 纯享空间",
        shortLabel = "无特效",
        description = "纯粹感受现实或虚拟听歌环境本身",
        previewRes = null,
        accentColor = Color(0xFF94A3B8),
        lyricGlowColor = Color(0xFFF8FAFC),
        badgeSubColor = Color(0xFFCBD5E1),
    ),
}

data class DebugStageUiState(
    val hidePanels: Boolean = false,
    val yawOverrideDeg: Float? = null,
    val immersionOverridePercent: Float? = null,
    val forceActiveBeat: Boolean = false,
)

object ImmersiveStageBridge {
    private val _selectedEnvironment = MutableStateFlow(StageEnvironmentMode.REAL_MR)
    val selectedEnvironment: StateFlow<StageEnvironmentMode> = _selectedEnvironment.asStateFlow()

    private val _selectedEffect = MutableStateFlow(StageEffectMode.NONE)
    val selectedEffect: StateFlow<StageEffectMode> = _selectedEffect.asStateFlow()

    private val _debugUiState = MutableStateFlow(DebugStageUiState())
    val debugUiState: StateFlow<DebugStageUiState> = _debugUiState.asStateFlow()

    private val _debugOpenStageSignal = MutableStateFlow(0)
    val debugOpenStageSignal: StateFlow<Int> = _debugOpenStageSignal.asStateFlow()

    @Volatile
    private var restoreTurntableOnExit: Boolean = false

    fun selectEnvironment(mode: StageEnvironmentMode) {
        _selectedEnvironment.value = mode
    }

    fun selectEffect(mode: StageEffectMode) {
        _selectedEffect.value = mode
    }

    fun selectCombination(env: StageEnvironmentMode, eff: StageEffectMode) {
        _selectedEnvironment.value = env
        _selectedEffect.value = eff
    }

    fun cycleNextEnvironment() {
        val list = StageEnvironmentMode.entries
        _selectedEnvironment.value = list[(_selectedEnvironment.value.ordinal + 1) % list.size]
    }

    fun cycleNextEffect() {
        val list = StageEffectMode.entries
        _selectedEffect.value = list[(_selectedEffect.value.ordinal + 1) % list.size]
    }

    fun updateDebugUiState(state: DebugStageUiState) {
        _debugUiState.value = state
    }

    fun triggerDebugOpenStage() {
        _debugOpenStageSignal.value = _debugOpenStageSignal.value + 1
    }

    fun markRestoreTurntableOnExit() {
        restoreTurntableOnExit = true
    }

    fun consumeRestoreTurntableOnExit(): Boolean {
        val v = restoreTurntableOnExit
        restoreTurntableOnExit = false
        return v
    }
}

/**
 * Unified contract for both Environment layers and Dynamic Effect layers.
 */
internal interface ImmersiveStageScene {
    val rootEntity: Entity
    var isDestroyed: Boolean
    fun update(
        timeSec: Float,
        deltaSec: Float,
        frame: VisualizerFrame,
        isPlaying: Boolean,
        immersionFraction: Float,
    )
    fun onTapEntity(tapped: Entity) {}
    fun destroy() {
        isDestroyed = true
        runCatching { rootEntity.destroy(true) }
    }
}

internal fun stageTransformOf(
    pos: Vector3 = Vector3(0f, 0f, 0f),
    rot: EulerAngles = EulerAngles(0f, 0f, 0f),
    scale: Vector3 = Vector3(1f, 1f, 1f),
): TransformComponent = TransformComponent(pos, rot, scale)

internal fun createImmersionDome(r: Float, g: Float, b: Float): Pair<Entity, UnlitMaterial> {
    val domeMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4(0f, 0f, 0f, 0.78f))
        setDepthTest(true)
        setDepthWrite(false)
        setCullingMode(MaterialCullingMode.NONE)
        setApplyToneMapping(false)
    }
    val domeEntity = ModelEntity(MeshResource.createSphere(12.0f), domeMat).apply {
        components.set(stageTransformOf(pos = Vector3(0f, 1.55f, 0f)))
    }
    return domeEntity to domeMat
}

internal fun updateImmersionDome(
    domeMat: UnlitMaterial,
    r: Float,
    g: Float,
    b: Float,
    immersionFraction: Float,
    domeEntity: Entity? = null,
) {
    val clamped = if (immersionFraction.isFinite()) {
        immersionFraction.coerceIn(0f, 1f) * 0.92f
    } else {
        0f
    }
    val visible = clamped > 0.02f
    domeEntity?.components?.get(ModelComponent::class.java)?.let { model ->
        if (model.isVisible != visible) {
            model.isVisible = visible
        }
    }
    if (visible) {
        domeMat.setBaseColor(Color4(0f, 0f, 0f, clamped))
    }
}

internal data class PureVrVoidDome(
    val opaqueEntity: Entity,
    val fadeEntity: Entity,
    val fadeMat: UnlitMaterial,
)

internal fun createPureVrVoidDome(
    r: Float = 0f,
    g: Float = 0f,
    b: Float = 0f,
    radius: Float = 16.0f,
    panoramaTexture: TextureResource? = null,
    yawOffsetDeg: Float = 0f,
): PureVrVoidDome {
    val opaqueMat = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4(r, g, b, 1.0f))
        if (panoramaTexture != null) setBaseColorTexture(panoramaTexture)
        setCullingMode(MaterialCullingMode.NONE)
        setDepthWrite(false)
        setApplyToneMapping(false)
    }
    val domeScale = if (panoramaTexture != null) Vector3(-1f, 1f, 1f) else Vector3(1f, 1f, 1f)
    val opaqueEntity = ModelEntity(MeshResource.createSphere(radius), opaqueMat).apply {
        components.set(
            stageTransformOf(pos = Vector3(0f, 1.55f, 0f), rot = EulerAngles(0f, yawOffsetDeg, 0f), scale = domeScale),
        )
    }

    val fadeMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4(r, g, b, 0.96f))
        if (panoramaTexture != null) setBaseColorTexture(panoramaTexture)
        setCullingMode(MaterialCullingMode.NONE)
        setDepthTest(true)
        setDepthWrite(false)
        setApplyToneMapping(false)
    }
    val fadeEntity = ModelEntity(MeshResource.createSphere(radius), fadeMat).apply {
        components.set(
            stageTransformOf(pos = Vector3(0f, 1.55f, 0f), rot = EulerAngles(0f, yawOffsetDeg, 0f), scale = domeScale),
        )
        components[ModelComponent::class.java]?.isVisible = false
    }
    return PureVrVoidDome(opaqueEntity = opaqueEntity, fadeEntity = fadeEntity, fadeMat = fadeMat)
}

internal fun updatePureVrVoidDome(
    voidDome: PureVrVoidDome,
    r: Float,
    g: Float,
    b: Float,
    immersionFraction: Float,
) {
    val clamped = if (immersionFraction.isFinite()) immersionFraction.coerceIn(0f, 1f) else 1f
    val showOpaque = clamped >= 0.98f
    val showFade = !showOpaque && clamped > 0.02f
    voidDome.opaqueEntity.components[ModelComponent::class.java]?.let { mc ->
        if (mc.isVisible != showOpaque) mc.isVisible = showOpaque
    }
    voidDome.fadeEntity.components[ModelComponent::class.java]?.let { mc ->
        if (mc.isVisible != showFade) mc.isVisible = showFade
    }
    if (showFade) {
        voidDome.fadeMat.setBaseColor(Color4(r, g, b, clamped))
    }
}

internal fun loadAssetTexture(context: Context, assetPath: String): TextureResource? {
    return runCatching {
        context.assets.open(assetPath).use { stream ->
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            val bmp = BitmapFactory.decodeStream(stream, null, opts) ?: return@runCatching null
            TextureResource.create(bmp)
        }
    }.getOrNull()
}

internal fun applyStageDrawOrder(
    root: Entity,
    domeEntity: Entity,
    extraDomeEntity: Entity? = null,
) {
    val group = DrawOrderGroup.create()
    domeEntity.components.set(DrawOrderGroupComponent(group, 100))
    extraDomeEntity?.components?.set(DrawOrderGroupComponent(group, 100))
    fun applyRecursive(entity: Entity) {
        if (entity != domeEntity &&
            entity != extraDomeEntity &&
            entity.components[ModelComponent::class.java] != null
        ) {
            entity.components.set(DrawOrderGroupComponent(group, 10))
        }
        for (child in entity.getChildren()) {
            applyRecursive(child)
        }
    }
    applyRecursive(root)
}
