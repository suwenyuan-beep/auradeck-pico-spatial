package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vinylplayer.p9cd2c29c.R
import com.example.vinylplayer.p9cd2c29c.ui.theme.VinylPlayerColors
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Badge
import com.pico.spatial.ui.design.BadgeDefaults
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.layout.offset
import kotlinx.coroutines.delay

/**
 * Implements design nodes:
 * - node:vinyl-turntable-column
 * - node:vinyl-turntable-stage (rendererKey = "vinyl-turntable-stage", rpm = 33.3, tonearmPlayAngleDeg = 22)
 * - node:turntable-status-strip
 * - node:rpm-status-text
 * - node:wake-background-app-btn (asset:refresh-icon -> ic_arrow_circle_right)
 */
private class Turntable3DSceneHandles(
    val rootEntity: Entity,
    val platterPivotEntity: Entity,
    val coverLabelMaterial: UnlitMaterial,
    val tonearmPivotEntity: Entity,
    val tonearmMaterial: PhysicallyBasedMaterial,
)

@Composable
fun VinylTurntableColumn(
    isPlaying: Boolean,
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    rpmText: String,
    activeSourceId: String,
    coverHue: String,
    customCoverBytes: ByteArray?,
    compactMode: Boolean,
    onTogglePlayPause: () -> Unit,
    onWakeBackgroundSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val columnWidth = if (compactMode) 760.dp else 500.dp
    val columnGap = if (compactMode) 12.dp else 16.dp

    // node:vinyl-turntable-column
    Column(
        modifier = modifier.width(columnWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(columnGap),
    ) {
        // node:vinyl-turntable-stage (rendererKey: vinyl-turntable-stage)
        Turntable3DStage(
            isPlaying = isPlaying,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            trackAlbum = trackAlbum,
            rpmText = rpmText,
            activeSourceId = activeSourceId,
            coverHue = coverHue,
            customCoverBytes = customCoverBytes,
            onTonearmToggle = onTogglePlayPause,
        )

        // node:turntable-status-strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // node:rpm-status-text
            Text(
                text = rpmText,
                style = PicoTheme.typography.labelLarge,
                color = PicoTheme.colorScheme.labelSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            // node:wake-background-app-btn (asset:refresh-icon -> ic_arrow_circle_right)
            Button(
                onClick = onWakeBackgroundSource,
                size = ButtonDefaults.Small,
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_circle_right),
                        contentDescription = "一键唤起",
                    )
                },
                modifier = Modifier.semantics {
                    contentDescription = "当后台未运行汽水音乐、网易云音乐或 QQ 音乐时一键在后台唤起"
                },
            ) {
                Text(text = "一键后台唤起音源")
            }
        }
    }
}

@Composable
fun Turntable3DStage(
    isPlaying: Boolean,
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    rpmText: String,
    activeSourceId: String,
    coverHue: String,
    customCoverBytes: ByteArray?,
    onTonearmToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var platterAngleDeg by remember { mutableFloatStateOf(0f) }
    val tonearmAngleDeg = if (isPlaying) 22f else 0f
    var sceneHandles by remember { mutableStateOf<Turntable3DSceneHandles?>(null) }

    // Continuous 33.3 RPM rotation loop (33.3 RPM = 200 deg/sec -> ~3.2 deg per 16ms frame)
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            platterAngleDeg = (platterAngleDeg + 3.2f) % 360f
            delay(16L)
        }
    }

    // Generate dynamic album cover center label Bitmap whenever track or source changes
    val coverLabelBitmap = remember(trackTitle, trackArtist, activeSourceId, coverHue, customCoverBytes) {
        createVinylCoverLabelBitmap(
            title = trackTitle,
            artist = trackArtist,
            sourceId = activeSourceId,
            coverHueHex = coverHue,
            customCoverBytes = customCoverBytes,
        )
    }

    // Update 3D album cover TextureResource when coverLabelBitmap changes
    LaunchedEffect(coverLabelBitmap, sceneHandles) {
        val handles = sceneHandles ?: return@LaunchedEffect
        runCatching {
            val texture = TextureResource.create(coverLabelBitmap)
            handles.coverLabelMaterial.setBaseColorTexture(texture)
        }
    }

    // Properly destroy ECS entities when leaving composition
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                sceneHandles?.rootEntity?.destroy(true)
            }
            sceneHandles = null
        }
    }

    val stageShape = RoundedCornerShape(24.dp)
    val walnutColor = VinylPlayerColors.walnutPlinthWarm
    val obsidianColor = VinylPlayerColors.vinylDiscObsidian
    val silverColor = VinylPlayerColors.tonearmBrushedSilver
    val amberColor = VinylPlayerColors.lyricActiveAmber
    val coverCenterColor = when (activeSourceId) {
        "qqmusic" -> VinylPlayerColors.qqMusicEmerald
        "soda" -> androidx.compose.ui.graphics.Color(0xFF00E5B4)
        else -> VinylPlayerColors.neteaseCloudRed
    }
    val grooveRingColor = PicoTheme.colorScheme.fillSecondary

    Box(
        modifier = modifier
            .width(500.dp)
            .height(380.dp)
            .clip(stageShape)
            .spatialHoverEffect()
            .clickable(onClick = onTonearmToggle)
            .semantics {
                contentDescription = "3D 黑胶唱片播放机模型（点击唱臂或唱片可切换播放与暂停）"
            },
        contentAlignment = Alignment.Center,
    ) {
        // Studio deck recessed acoustic bay backing behind the 3D volumetric turntable
        Canvas(
            modifier = Modifier.fillMaxSize(),
        ) {
            val w = size.width
            val h = size.height
            // Recessed studio bay mat (vinylDiscObsidian with warm walnut frame)
            drawRoundRect(
                color = walnutColor.copy(alpha = 0.38f),
                topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                size = Size(w - 16.dp.toPx(), h - 16.dp.toPx()),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            )
            drawRoundRect(
                color = obsidianColor.copy(alpha = 0.55f),
                topLeft = Offset(18.dp.toPx(), 18.dp.toPx()),
                size = Size(w - 36.dp.toPx(), h - 36.dp.toPx()),
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
            )

            // Subtle rotating strobe halo synchronized with 33.3 RPM 3D platter
            val haloCenter = Offset(w * 0.46f, h * 0.48f)
            val haloRadius = minOf(w, h) * 0.36f
            rotate(degrees = platterAngleDeg, pivot = haloCenter) {
                drawCircle(
                    color = grooveRingColor,
                    radius = haloRadius,
                    center = haloCenter,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawArc(
                    color = coverCenterColor.copy(alpha = 0.28f),
                    startAngle = -40f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(haloCenter.x - haloRadius, haloCenter.y - haloRadius),
                    size = Size(haloRadius * 2f, haloRadius * 2f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Status indicator LED on top-right of deck bay
            drawCircle(
                color = if (isPlaying) amberColor else silverColor,
                radius = 5.dp.toPx(),
                center = Offset(w - 36.dp.toPx(), 36.dp.toPx()),
            )
        }

        // 3D Volumetric ECS Turntable hosted via SpatialView
        SpatialView(
            modifier = Modifier
                .fillMaxSize()
                .offset(z = 28.dp),
            initial = { content, _ ->
                runCatching {
                    val handles = buildTurntable3DEntities(coverLabelBitmap, isPlaying)
                    content.addEntity(handles.rootEntity)
                    sceneHandles = handles
                }
            },
            update = { _, _ ->
                val handles = sceneHandles ?: return@SpatialView
                runCatching {
                    handles.platterPivotEntity.components[TransformComponent::class.java]
                        ?.eulerAngles = EulerAngles(0f, -platterAngleDeg, 0f)

                    handles.tonearmPivotEntity.components[TransformComponent::class.java]
                        ?.eulerAngles = EulerAngles(0f, -tonearmAngleDeg, 0f)

                    val armHex = if (isPlaying) "#FFB84D" else "#D9DEE7"
                    handles.tonearmMaterial.setBaseColor(Color4.fromSRGBHex(armHex))
                }
            },
        )

        // spatial-ui: intentional-in-page-overlay center album label caption lifted over 3D turntable stage
        // Center album label caption overlay lifted in Z-depth (+44dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 20.dp)
                .offset(z = 44.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Badge(
                badgeSize = BadgeDefaults.Small,
            ) {
                Text(
                    text = if (isPlaying) "3D 唱盘旋转中 · 点击唱臂暂停" else "唱盘已暂停 · 点击唱臂落针播放",
                )
            }
            Text(
                text = trackAlbum,
                style = PicoTheme.typography.labelMedium,
                color = PicoTheme.colorScheme.labelPrimaryLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun buildTurntable3DEntities(
    initialCoverBitmap: Bitmap,
    isPlaying: Boolean,
): Turntable3DSceneHandles {
    val root = Entity().apply {
        setName("VinylTurntableRoot")
        components.set(
            TransformComponent(
                Vector3(0f, 0.015f, -0.078f),
                EulerAngles(28f, 0f, 0f),
                Vector3(1.08f, 1.08f, 1.08f),
            ),
        )
    }

    // 1. Walnut Plinth Entity (walnutPlinthWarm = #5C3A24)
    val plinthMesh = MeshResource.createBox(Vector3(0.38f, 0.032f, 0.30f), 0.008f)
    val plinthMaterial = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#5C3A24"))
        setRoughness(0.55f)
        setMetallic(0.10f)
    }
    val plinthEntity = ModelEntity(plinthMesh, plinthMaterial).apply {
        setName("WalnutPlinth")
        components.set(
            TransformComponent(
                Vector3(0f, -0.02f, 0f),
                EulerAngles(0f, 0f, 0f),
                Vector3(1f, 1f, 1f),
            ),
        )
        createCollisionShapes(true)
        components.set(InteractableComponent())
        components.set(HoverEffectComponent())
    }
    root.addChild(plinthEntity)

    // 2. Platter Pivot Entity (rotates at 33.3 RPM)
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(
            TransformComponent(
                Vector3(-0.025f, 0.006f, 0f),
                EulerAngles(0f, 0f, 0f),
                Vector3(1f, 1f, 1f),
            ),
        )
    }
    root.addChild(platterPivot)

    // 3. Obsidian Vinyl Platter (vinylDiscObsidian = #16181D)
    val platterMesh = createSmoothDiscMesh(0.012f, 0.125f, 96)
    val platterMaterial = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#16181D"))
        setRoughness(0.22f)
        setMetallic(0.35f)
    }
    val platterEntity = ModelEntity(platterMesh, platterMaterial).apply {
        setName("VinylPlatter")
    }
    platterPivot.addChild(platterEntity)

    // 4. Dynamic Album Cover Label (UnlitMaterial for crisp true-color brightness)
    val coverMesh = createSmoothDiscMesh(0.003f, 0.085f, 96)
    val coverMaterial = createBrightUnlitTextureMaterial(TextureResource.create(initialCoverBitmap))
    val coverEntity = ModelEntity(coverMesh, coverMaterial).apply {
        setName("AlbumCoverLabel")
        components.set(
            TransformComponent(
                Vector3(0f, 0.008f, 0f),
                EulerAngles(0f, 0f, 0f),
                Vector3(1f, 1f, 1f),
            ),
        )
    }
    platterPivot.addChild(coverEntity)

    // 5. Articulated Tonearm Pivot & Arm (tonearmBrushedSilver = #D9DEE7 / lyricActiveAmber = #FFB84D)
    val initialArmAngle = if (isPlaying) -22f else 0f
    val tonearmPivot = Entity().apply {
        setName("TonearmPivot")
        components.set(
            TransformComponent(
                Vector3(0.135f, 0.018f, -0.085f),
                EulerAngles(0f, initialArmAngle, 0f),
                Vector3(1f, 1f, 1f),
            ),
        )
    }
    root.addChild(tonearmPivot)

    val tonearmMesh = MeshResource.createBox(Vector3(0.012f, 0.010f, 0.175f), 0.003f)
    val tonearmMaterial = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex(if (isPlaying) "#FFB84D" else "#D9DEE7"))
        setRoughness(0.18f)
        setMetallic(0.85f)
    }
    val tonearmEntity = ModelEntity(tonearmMesh, tonearmMaterial).apply {
        setName("ArticulatedTonearm")
        components.set(
            TransformComponent(
                Vector3(0f, 0f, 0.075f),
                EulerAngles(0f, 0f, 0f),
                Vector3(1f, 1f, 1f),
            ),
        )
    }
    tonearmPivot.addChild(tonearmEntity)

    return Turntable3DSceneHandles(
        rootEntity = root,
        platterPivotEntity = platterPivot,
        coverLabelMaterial = coverMaterial,
        tonearmPivotEntity = tonearmPivot,
        tonearmMaterial = tonearmMaterial,
    )
}

@Volatile
private var cachedDefaultCoverBitmap: Bitmap? = null

private fun loadDefaultCoverBitmap(): Bitmap? {
    cachedDefaultCoverBitmap?.let { if (!it.isRecycled) return it }
    val res = com.example.vinylplayer.p9cd2c29c.platform.SpatialApplication.instance?.resources ?: return null
    val decoded = runCatching {
        BitmapFactory.decodeResource(res, com.example.vinylplayer.p9cd2c29c.R.drawable.default_album_cover)
    }.getOrNull()
    if (decoded != null) {
        cachedDefaultCoverBitmap = decoded
    }
    return decoded
}

internal fun createVinylCoverLabelBitmap(
    title: String,
    artist: String,
    sourceId: String,
    coverHueHex: String,
    customCoverBytes: ByteArray?,
): Bitmap {
    val sizePx = 512
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val primaryColor = runCatching {
        android.graphics.Color.parseColor(coverHueHex)
    }.getOrDefault(
        android.graphics.Color.parseColor(
            when (sourceId) {
                "qqmusic" -> "#1ECF63"
                "soda" -> "#00E5B4"
                else -> "#E60026"
            },
        ),
    )

    // Clip to smooth circular label boundary (Matching NetEase record proportion)
    val clipPath = android.graphics.Path().apply {
        addCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 1f, android.graphics.Path.Direction.CW)
    }
    canvas.clipPath(clipPath)

    var hasDrawnCustomArt = false
    if (customCoverBytes != null && customCoverBytes.isNotEmpty()) {
        runCatching {
            val decoded = BitmapFactory.decodeByteArray(customCoverBytes, 0, customCoverBytes.size)
            if (decoded != null) {
                // Draw album art filling the entire circular face (Center-crop like NetEase)
                val srcRect = android.graphics.Rect(0, 0, decoded.width, decoded.height)
                val dstRect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
                canvas.drawBitmap(decoded, srcRect, dstRect, paint)
                hasDrawnCustomArt = true
            }
        }
    }

    if (!hasDrawnCustomArt) {
        val defaultCover = loadDefaultCoverBitmap()
        if (defaultCover != null) {
            val srcRect = android.graphics.Rect(0, 0, defaultCover.width, defaultCover.height)
            val dstRect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
            canvas.drawBitmap(defaultCover, srcRect, dstRect, paint)
            hasDrawnCustomArt = true
        } else {
            // Minimalist dark obsidian fallback if resource unavailable
            paint.style = Paint.Style.FILL
            paint.color = primaryColor
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, paint)
        }
    }

    // Outer subtle rim ring
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = android.graphics.Color.argb(120, 255, 255, 255)
    }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 2f, rimPaint)

    return bitmap
}

/**
 * Full-bleed square album cover bitmap (no circular vinyl mask or ring)
 * for square-art 3D players (Glass Lyric Prism, iPod Classic 7th, Aurora Soundwave Ribbon).
 */
internal fun createSquareAlbumCoverBitmap(
    sourceId: String,
    coverHueHex: String,
    customCoverBytes: ByteArray?,
): Bitmap {
    val sizePx = 512
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val primaryColor = runCatching {
        android.graphics.Color.parseColor(coverHueHex)
    }.getOrDefault(
        android.graphics.Color.parseColor(
            when (sourceId) {
                "qqmusic" -> "#1ECF63"
                "soda" -> "#00E5B4"
                "local" -> "#6366F1"
                else -> "#E60026"
            },
        ),
    )

    fun drawCenterCropped(src: Bitmap) {
        val side = minOf(src.width, src.height)
        val left = (src.width - side) / 2
        val top = (src.height - side) / 2
        val srcRect = android.graphics.Rect(left, top, left + side, top + side)
        val dstRect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        canvas.drawBitmap(src, srcRect, dstRect, paint)
    }

    var hasDrawnCustomArt = false
    if (customCoverBytes != null && customCoverBytes.isNotEmpty()) {
        runCatching {
            val decoded = BitmapFactory.decodeByteArray(customCoverBytes, 0, customCoverBytes.size)
            if (decoded != null) {
                drawCenterCropped(decoded)
                hasDrawnCustomArt = true
            }
        }
    }

    if (!hasDrawnCustomArt) {
        val defaultCover = loadDefaultCoverBitmap()
        if (defaultCover != null) {
            drawCenterCropped(defaultCover)
        } else {
            paint.style = Paint.Style.FILL
            paint.color = primaryColor
            canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), paint)
        }
    }

    return bitmap
}
