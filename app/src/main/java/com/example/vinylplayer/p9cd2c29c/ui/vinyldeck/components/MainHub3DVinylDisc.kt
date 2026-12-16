package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import kotlin.math.abs

private class MainHub3DVinylHandles(
    val rootEntity: Entity,
    val platterPivotEntity: Entity,
    val coverLabelMaterial: UnlitMaterial,
    val tonearmPivotEntity: Entity,
)

/**
 * High-precision 3D PBR Vinyl Disc & Articulated Tonearm for NetEaseDetailedPlaybackContent.
 * Preserves the exact 320.dp x 390.dp footprint, 68.3% album cover ratio, clockwise SharedPlatterClock
 * rotation, and non-flashing cover updates.
 */
@Composable
internal fun MainHub3DVinylDisc(
    isPlaying: Boolean,
    trackTitle: String,
    trackArtist: String,
    activeSourceId: String,
    coverHue: String,
    displayedCoverBytes: ByteArray?,
    modifier: Modifier = Modifier,
) {
    val coverBitmap = remember(displayedCoverBytes, activeSourceId, coverHue) {
        createVinylCoverLabelBitmap(
            title = trackTitle,
            artist = trackArtist,
            sourceId = activeSourceId,
            coverHueHex = coverHue,
            customCoverBytes = displayedCoverBytes,
        )
    }

    var handles by remember { mutableStateOf<MainHub3DVinylHandles?>(null) }

    val tonearmAngleDeg by animateFloatAsState(
        targetValue = if (isPlaying) 0f else 26f,
        animationSpec = tween(durationMillis = 420),
        label = "MainHub3DTonearmAngle",
    )

    // Update album cover texture seamlessly when coverBitmap changes
    LaunchedEffect(coverBitmap, handles) {
        val h = handles ?: return@LaunchedEffect
        runCatching {
            h.coverLabelMaterial.setBaseColorTexture(TextureResource.create(coverBitmap))
        }
    }

    // Update articulated 3D tonearm swing smoothly
    LaunchedEffect(tonearmAngleDeg, handles) {
        val h = handles ?: return@LaunchedEffect
        h.tonearmPivotEntity.components[TransformComponent::class.java]?.let { tc ->
            tc.eulerAngles = EulerAngles(0f, 0f, tonearmAngleDeg)
        }
    }

    // Direct vsync-locked ECS platter rotation (zero Compose recomposition per frame)
    val shouldStayUpright = !isPlaying && (displayedCoverBytes == null || trackTitle == "暂无外部音乐播放")
    LaunchedEffect(isPlaying, shouldStayUpright, handles) {
        val h = handles ?: return@LaunchedEffect
        if (shouldStayUpright) {
            h.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                tc.eulerAngles = EulerAngles(0f, 0f, 0f)
            }
            return@LaunchedEffect
        }
        while (isPlaying) {
            withFrameNanos {
                val angleDeg = SharedPlatterClock.currentAngleDeg(true)
                h.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
                    tc.eulerAngles = EulerAngles(0f, -angleDeg, 0f)
                }
            }
        }
        val pausedAngle = SharedPlatterClock.currentAngleDeg(false)
        h.platterPivotEntity.components[TransformComponent::class.java]?.let { tc ->
            tc.eulerAngles = EulerAngles(0f, -pausedAngle, 0f)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { handles?.rootEntity?.destroy(true) }
            handles = null
        }
    }

    Box(
        modifier = modifier
            .width(320.dp)
            .height(390.dp),
        contentAlignment = Alignment.Center,
    ) {
        SpatialView(
            modifier = Modifier.fillMaxSize(),
            initial = { content, _ ->
                val created = buildMainHub3DVinylEntities(
                    initialCoverBitmap = coverBitmap,
                    initialTonearmDeg = if (isPlaying) 0f else 26f,
                )
                runCatching {
                    val backCorner = content.convertPosition(
                        Vector3.ZERO,
                        ViewCoordinateSpace.Local,
                        content.localSpatialCoordinateSpace,
                    )
                    val halfW = abs(backCorner.x)
                    if (halfW > 0.01f) {
                        val s = (halfW * 0.90f) / 0.070f
                        created.rootEntity.components[TransformComponent::class.java]?.let { tc ->
                            tc.position = Vector3(0f, 0f, backCorner.z + 0.008f)
                            tc.scaleVector = Vector3(s, s, s)
                        }
                    }
                }
                content.addEntity(created.rootEntity)
                handles = created
            },
            update = { content, _ ->
                val h = handles ?: return@SpatialView
                runCatching {
                    val backCorner = content.convertPosition(
                        Vector3.ZERO,
                        ViewCoordinateSpace.Local,
                        content.localSpatialCoordinateSpace,
                    )
                    val halfW = abs(backCorner.x)
                    if (halfW > 0.01f) {
                        val s = (halfW * 0.90f) / 0.070f
                        h.rootEntity.components[TransformComponent::class.java]?.let { tc ->
                            tc.position = Vector3(0f, 0f, backCorner.z + 0.008f)
                            tc.scaleVector = Vector3(s, s, s)
                        }
                    }
                }
            },
        )
    }
}

private fun buildMainHub3DVinylEntities(
    initialCoverBitmap: Bitmap,
    initialTonearmDeg: Float,
): MainHub3DVinylHandles {
    // Flush against the background panel (z = -0.004m) so it does not protrude forward
    val root = Entity().apply {
        setName("MainHub3DVinylRoot")
        components.set(TransformComponent(Vector3(0f, 0f, -0.004f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    attachFrontStudioLight(root, keyIntensity = 1.85f, fillIntensity = 0.90f)

    // Upright disc plane facing +Z toward the user, centered at y = -0.022m
    val discPlane = Entity().apply {
        setName("MainHubVinylPlane")
        components.set(TransformComponent(Vector3(0f, -0.022f, 0f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(discPlane)

    // 1. Subtle outer platter rim (reused from buildClassicVinylModel cylinder style)
    val rimMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#1E222B"))
        setMetallic(0.45f)
        setRoughness(0.32f)
    }
    discPlane.addChild(
        ModelEntity(createSmoothDiscMesh(0.0022f, 0.072f, 96), rimMat).apply {
            setName("MainHubVinylOuterRim")
            components.set(TransformComponent(Vector3(0f, -0.001f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // 2. Rotating Platter Pivot (starts upright at 0° until playback begins)
    val platterPivot = Entity().apply {
        setName("MainHubPlatterPivot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    discPlane.addChild(platterPivot)

    val vinylMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#0E1015"))
        setMetallic(0.18f)
        setRoughness(0.32f)
    }
    platterPivot.addChild(
        ModelEntity(createSmoothDiscMesh(0.0036f, 0.070f, 96), vinylMat).apply {
            setName("MainHubVinylDisc")
            components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(initialCoverBitmap))
    platterPivot.addChild(
        ModelEntity(createSmoothDiscMesh(0.0018f, 0.0478f, 96), coverMat).apply {
            setName("MainHubCoverLabel")
            components.set(TransformComponent(Vector3(0f, 0.0022f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // 3. Articulated 3D Tonearm sitting close to the panel & disc surface
    val hubCollarMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#CBD5E1"))
        setMetallic(0.65f)
        setRoughness(0.25f)
    }
    val silverMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#F8FAFC"))
        setMetallic(0.82f)
        setRoughness(0.16f)
    }
    val darkCapMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#94A3B8"))
        setMetallic(0.75f)
        setRoughness(0.28f)
    }

    // Static bearing base
    root.addChild(
        ModelEntity(MeshResource.createCylinder(0.0025f, 0.010f), hubCollarMat).apply {
            setName("MainHubTonearmBaseCollar")
            components.set(TransformComponent(Vector3(0f, 0.074f, 0.002f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    root.addChild(
        ModelEntity(MeshResource.createCylinder(0.0045f, 0.0065f), silverMat).apply {
            setName("MainHubTonearmHub")
            components.set(TransformComponent(Vector3(0f, 0.074f, 0.004f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    root.addChild(
        ModelEntity(MeshResource.createCylinder(0.0025f, 0.0030f), darkCapMat).apply {
            setName("MainHubTonearmHubCap")
            components.set(TransformComponent(Vector3(0f, 0.074f, 0.0065f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // Swinging tonearm pivot (flush just above disc face)
    val tonearmPivot = Entity().apply {
        setName("MainHubTonearmPivot")
        components.set(TransformComponent(Vector3(0f, 0.074f, 0.0055f), EulerAngles(0f, 0f, initialTonearmDeg), Vector3(1f, 1f, 1f)))
    }
    root.addChild(tonearmPivot)

    // Upper wand segment: from (0, 0) to (+0.006f, -0.032f) -> length ~0.033m, +10.6 deg
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createCylinder(0.033f, 0.0019f), silverMat).apply {
            setName("MainHubTonearmUpperWand")
            components.set(TransformComponent(Vector3(0.003f, -0.016f, 0f), EulerAngles(0f, 0f, 10.6f), Vector3(1f, 1f, 1f)))
        },
    )
    // Bent elbow joint
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createSphere(0.0023f), silverMat).apply {
            setName("MainHubTonearmElbow")
            components.set(TransformComponent(Vector3(0.006f, -0.032f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    // Lower wand segment: from (+0.006f, -0.032f) to (+0.026f, -0.050f) -> dx=+0.020, dy=-0.018, len~0.027m, +48 deg
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createCylinder(0.027f, 0.0018f), silverMat).apply {
            setName("MainHubTonearmLowerWand")
            components.set(TransformComponent(Vector3(0.016f, -0.041f, 0f), EulerAngles(0f, 0f, 48f), Vector3(1f, 1f, 1f)))
        },
    )
    // 3D Sculpted Headshell & Cartridge resting on the black groove (~0.055m from disc center)
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.014f, 0.0065f, 0.005f), 0.0015f), silverMat).apply {
            setName("MainHubTonearmHeadshell")
            components.set(TransformComponent(Vector3(0.027f, -0.051f, 0f), EulerAngles(0f, 0f, -42f), Vector3(1f, 1f, 1f)))
        },
    )
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.006f, 0.004f, 0.0045f), 0.001f), darkCapMat).apply {
            setName("MainHubTonearmStylus")
            components.set(TransformComponent(Vector3(0.030f, -0.054f, -0.002f), EulerAngles(0f, 0f, -42f), Vector3(1f, 1f, 1f)))
        },
    )

    return MainHub3DVinylHandles(
        rootEntity = root,
        platterPivotEntity = platterPivot,
        coverLabelMaterial = coverMat,
        tonearmPivotEntity = tonearmPivot,
    )
}
