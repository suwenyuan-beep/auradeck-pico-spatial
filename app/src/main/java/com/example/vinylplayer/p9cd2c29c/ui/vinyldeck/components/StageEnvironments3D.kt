package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import android.content.Context
import android.util.Log
import com.example.vinylplayer.p9cd2c29c.platform.VisualizerFrame
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.OpacityControllerComponent
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3

private const val TAG_STAGE_ENV = "StageEnvironments3D"

/**
 * Dispatcher for Layer 1: Pure Listening Environments (ZERO baked-in music effects).
 */
internal suspend fun buildStageEnvironment(
    context: Context,
    mode: StageEnvironmentMode,
): ImmersiveStageScene = when (mode) {
    StageEnvironmentMode.REAL_MR -> buildRealMrEnvironment()
    StageEnvironmentMode.INDIGO_DEN_VR -> buildBakedRoomVrEnvironment(
        modelAssetPath = "asset://models/indigo_screening_den.glb",
        fallbackVoidR = 0.024f,
        fallbackVoidG = 0.028f,
        fallbackVoidB = 0.065f,
    )
}

private class RealMrEnvironmentHandles(
    override val rootEntity: Entity,
) : ImmersiveStageScene {
    @Volatile
    override var isDestroyed: Boolean = false

    override fun update(
        timeSec: Float,
        deltaSec: Float,
        frame: VisualizerFrame,
        isPlaying: Boolean,
        immersionFraction: Float,
    ) {
        // Pure MR passthrough: no darkening dome
    }
}

private fun buildRealMrEnvironment(): ImmersiveStageScene {
    val root = Entity()
    return RealMrEnvironmentHandles(rootEntity = root)
}

private class BakedRoomVrEnvironmentHandles(
    override val rootEntity: Entity,
    val voidDome: PureVrVoidDome,
    val roomOpacityCtrl: OpacityControllerComponent?,
    val voidR: Float,
    val voidG: Float,
    val voidB: Float,
) : ImmersiveStageScene {
    @Volatile
    override var isDestroyed: Boolean = false

    override fun update(
        timeSec: Float,
        deltaSec: Float,
        frame: VisualizerFrame,
        isPlaying: Boolean,
        immersionFraction: Float,
    ) {
        if (isDestroyed) return
        updatePureVrVoidDome(voidDome, voidR, voidG, voidB, 1f)
        roomOpacityCtrl?.let { ctrl ->
            runCatching { ctrl.opacity = 1f }
        }
    }
}

private suspend fun buildBakedRoomVrEnvironment(
    modelAssetPath: String,
    fallbackVoidR: Float,
    fallbackVoidG: Float,
    fallbackVoidB: Float,
): ImmersiveStageScene {
    val root = Entity()
    val voidDome = createPureVrVoidDome(
        r = fallbackVoidR,
        g = fallbackVoidG,
        b = fallbackVoidB,
        radius = 16.0f,
    )
    root.addChild(voidDome.opaqueEntity)
    root.addChild(voidDome.fadeEntity)

    var roomOpacityCtrl: OpacityControllerComponent? = null
    val roomEntity = runCatching {
        Entity.load(modelAssetPath).apply {
            components.set(
                stageTransformOf(
                    pos = Vector3(0f, 0f, 0f),
                    rot = EulerAngles(0f, 0f, 0f),
                    scale = Vector3(1f, 1f, 1f),
                ),
            )
            val ctrl = OpacityControllerComponent(1.0f)
            components.set(ctrl)
            roomOpacityCtrl = ctrl
        }
    }.onFailure { err ->
        Log.e(TAG_STAGE_ENV, "Failed to load VR environment GLB: $modelAssetPath", err)
    }.getOrNull()

    if (roomEntity != null) {
        root.addChild(roomEntity)
    }

    return BakedRoomVrEnvironmentHandles(
        rootEntity = root,
        voidDome = voidDome,
        roomOpacityCtrl = roomOpacityCtrl,
        voidR = fallbackVoidR,
        voidG = fallbackVoidG,
        voidB = fallbackVoidB,
    )
}
