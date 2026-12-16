package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.vinylplayer.p9cd2c29c.domain.model.SpatialSoundfieldMode
import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ObjectAudioComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.audio.Directivity
import com.pico.spatial.core.ecs.audio.DistanceAttenuationMode
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Builds a high-polygon smooth Y-up cylinder/disc mesh (default 96 radial segments)
 * as a direct drop-in replacement for low-poly `MeshResource.createCylinder(height, radius)`.
 *
 * - Top cap (+Y): planar circular UV mapping matching standard bitmap orientation.
 * - Bottom cap (-Y): horizontally mirrored UV mapping so double-sided covers read correctly.
 * - Side wall: smooth radial normals for crisp specular rim highlights on vinyl edges.
 */
internal fun createSmoothDiscMesh(
    height: Float,
    radius: Float,
    segments: Int = 96,
): MeshResource {
    val seg = segments.coerceAtLeast(32)
    val halfH = height * 0.5f

    val positions = ArrayList<Vector3>((seg + 2) * 2 + (seg + 1) * 2)
    val normals = ArrayList<Vector3>((seg + 2) * 2 + (seg + 1) * 2)
    val uvs = ArrayList<Vector2>((seg + 2) * 2 + (seg + 1) * 2)
    val indices = ArrayList<Int>(seg * 12)

    val up = Vector3(0f, 1f, 0f)
    val down = Vector3(0f, -1f, 0f)

    // 1. Top Cap (+Y)
    val topCenterIdx = positions.size
    positions.add(Vector3(0f, halfH, 0f))
    normals.add(up)
    uvs.add(Vector2(0.5f, 0.5f))

    val topRingStart = positions.size
    for (i in 0..seg) {
        val angle = (2.0 * PI * i / seg).toFloat()
        val c = cos(angle)
        val s = sin(angle)
        positions.add(Vector3(radius * c, halfH, radius * s))
        normals.add(up)
        uvs.add(Vector2(0.5f + 0.5f * c, 0.5f - 0.5f * s))
    }
    for (i in 0 until seg) {
        // CCW when viewed from +Y looking down
        indices.add(topCenterIdx)
        indices.add(topRingStart + i + 1)
        indices.add(topRingStart + i)
    }

    // 2. Bottom Cap (-Y)
    val botCenterIdx = positions.size
    positions.add(Vector3(0f, -halfH, 0f))
    normals.add(down)
    uvs.add(Vector2(0.5f, 0.5f))

    val botRingStart = positions.size
    for (i in 0..seg) {
        val angle = (2.0 * PI * i / seg).toFloat()
        val c = cos(angle)
        val s = sin(angle)
        positions.add(Vector3(radius * c, -halfH, radius * s))
        normals.add(down)
        uvs.add(Vector2(0.5f - 0.5f * c, 0.5f - 0.5f * s))
    }
    for (i in 0 until seg) {
        // CCW when viewed from -Y looking up
        indices.add(botCenterIdx)
        indices.add(botRingStart + i)
        indices.add(botRingStart + i + 1)
    }

    // 3. Smooth Side Rim
    val sideStart = positions.size
    for (i in 0..seg) {
        val angle = (2.0 * PI * i / seg).toFloat()
        val c = cos(angle)
        val s = sin(angle)
        val n = Vector3(c, 0f, s)
        val u = i.toFloat() / seg.toFloat()

        positions.add(Vector3(radius * c, -halfH, radius * s))
        normals.add(n)
        uvs.add(Vector2(u, 1f))

        positions.add(Vector3(radius * c, halfH, radius * s))
        normals.add(n)
        uvs.add(Vector2(u, 0f))
    }
    for (i in 0 until seg) {
        val bCurr = sideStart + i * 2
        val tCurr = bCurr + 1
        val bNext = bCurr + 2
        val tNext = bCurr + 3
        // Outward-facing CCW quads
        indices.add(bCurr)
        indices.add(tCurr)
        indices.add(tNext)
        indices.add(bCurr)
        indices.add(tNext)
        indices.add(bNext)
    }

    val bbox = BoundingBox(Vector3.ZERO, Vector3(radius, halfH.coerceAtLeast(0.0005f), radius))
    return runCatching {
        MeshResource.createWithMeshModel(
            MeshModel(
                positions = positions,
                triangleIndices = indices,
                normals = normals,
                uv0 = uvs,
            ),
            bbox,
            "smooth-disc-$seg",
        )
    }.getOrElse {
        MeshResource.createCylinder(height, radius)
    }
}

/**
 * Creates a true-color Unlit material (tone-mapping disabled) for album covers, floating lyric
 * panels, info cards, and LED/LCD screens so they stay consistently bright regardless of 3D tilt
 * or environment lighting angle.
 */
internal fun createBrightUnlitTextureMaterial(
    texture: TextureResource,
    blendingMode: BlendingMode = BlendingMode.OPAQUE,
): UnlitMaterial {
    return UnlitMaterial.create(blendingMode).apply {
        setBaseColor(Color4.WHITE)
        setBaseColorTexture(texture)
        setApplyToneMapping(false)
    }
}

/**
 * Attaches a soft front-upper studio key light + subtle fill light to illuminate upright 3D models
 * (such as the Splash Sculpture Vinyl player) evenly from the viewer's perspective.
 */
internal fun attachFrontStudioLight(
    parent: Entity,
    keyIntensity: Float = 1.6f,
    fillIntensity: Float = 0.75f,
) {
    runCatching {
        val keyLight = Entity().apply {
            setName("StudioKeyDirectionalLight")
            components.set(
                TransformComponent(
                    Vector3(0f, 0.25f, 0.45f),
                    EulerAngles(-24f, 18f, 0f),
                    Vector3.ONE,
                ),
            )
            components.set(DirectionalLightComponent(Color4(1.0f, 0.97f, 0.92f, 1.0f), keyIntensity, false))
        }
        parent.addChild(keyLight)

        val fillLight = Entity().apply {
            setName("StudioFillDirectionalLight")
            components.set(
                TransformComponent(
                    Vector3(0f, -0.05f, 0.45f),
                    EulerAngles(10f, -25f, 0f),
                    Vector3.ONE,
                ),
            )
            components.set(DirectionalLightComponent(Color4(0.86f, 0.93f, 1.0f, 1.0f), fillIntensity, false))
        }
        parent.addChild(fillLight)
    }
}

/**
 * Lightweight invisible 3D ObjectAudioComponent anchor used to implement strict Spatial Audio
 * source priority across windows: 3D Player > Main Hub Panel > 3D Desktop Lyric.
 */
@Composable
internal fun SpatialAudioAnchorView(
    isActive: Boolean,
    soundfieldMode: SpatialSoundfieldMode,
    tag: String,
) {
    var anchorEntity by remember { mutableStateOf<Entity?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { anchorEntity?.destroy(true) }
            anchorEntity = null
        }
    }

    SpatialView(
        modifier = Modifier.size(1.dp),
        initial = { content, _ ->
            runCatching {
                val entity = Entity().apply {
                    setName(tag)
                    components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
                    components.set(
                        ObjectAudioComponent(
                            volume = if (isActive) 1.0f else 0.0f,
                            directivity = Directivity(pattern = soundfieldMode.directivityAlpha, sharpness = 0.55f),
                            distanceAttenuationMode = DistanceAttenuationMode.INVERSE_SQUARED,
                            reverbVolume = when (soundfieldMode) {
                                SpatialSoundfieldMode.DESK_NEARFIELD -> 0.15f
                                SpatialSoundfieldMode.ROOM_SURROUND -> 0.35f
                                SpatialSoundfieldMode.CONCERT_HALL -> 0.65f
                            },
                        ),
                    )
                }
                content.addEntity(entity)
                anchorEntity = entity
            }
        },
        update = { _, _ ->
            anchorEntity?.components?.get(ObjectAudioComponent::class.java)?.let { audio ->
                audio.volume = if (isActive) 1.0f else 0.0f
                audio.directivity = Directivity(pattern = soundfieldMode.directivityAlpha, sharpness = 0.55f)
                audio.reverbVolume = when (soundfieldMode) {
                    SpatialSoundfieldMode.DESK_NEARFIELD -> 0.15f
                    SpatialSoundfieldMode.ROOM_SURROUND -> 0.35f
                    SpatialSoundfieldMode.CONCERT_HALL -> 0.65f
                }
            }
        },
    )
}
