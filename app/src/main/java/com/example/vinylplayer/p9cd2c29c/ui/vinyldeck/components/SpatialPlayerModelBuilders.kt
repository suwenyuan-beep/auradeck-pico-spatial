package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import com.example.vinylplayer.p9cd2c29c.domain.model.PlayerVisualModel
import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import kotlin.math.cos
import kotlin.math.sin

internal class WaveformRingHandle(
    val radius: Float,
    val originY: Float,
    val baseY: Float,
    val chordLength: Float,
    val maxPeakHeight: Float,
    val sweepSpeedDegPerSec: Float,
    val startAngleDeg: Float,
    val segmentEntities: List<Entity>,
    val segmentMaterials: List<UnlitMaterial>,
    val panelStartPositions: List<Vector3>,
    val panelEndPositions: List<Vector3>,
    val panelMidPositions: List<Vector3>,
    val sweepPivotEntity: Entity,
    val sweepBeamEntity: Entity,
    val flatRibbonTexture: TextureResource,
    val archetypeTextures: List<List<List<TextureResource>>>,
) {
    val vertexCount: Int = segmentEntities.size
    val writtenMask: BooleanArray = BooleanArray(vertexCount)
    var currentAngleDeg: Float = startAngleDeg
    var activePanelIdx: Int = -1
    var totalStepsWritten: Int = 0
}

internal class MultiModelSceneHandles(
    val visualModel: PlayerVisualModel,
    val rootEntity: Entity,
    val vinylRootEntity: Entity,
    val platterPivotEntity: Entity,
    val vinylDiscEntity: Entity,
    val coverLabelMaterial: UnlitMaterial,
    val tonearmPivotEntity: Entity? = null,
    val tonearmMaterial: PhysicallyBasedMaterial? = null,
    val ledScreenMaterial: UnlitMaterial? = null,
    val prevBtnEntity: Entity? = null,
    val playPauseBtnEntity: Entity? = null,
    val playPauseLedMaterial: PhysicallyBasedMaterial? = null,
    val playPauseBtnMaterial: PhysicallyBasedMaterial? = null,
    val nextBtnEntity: Entity? = null,
    val lyricToggleBtnEntity: Entity? = null,
    val menuBtnEntity: Entity? = null,
    val btnNormalY: Float = 0f,
    val playNormalY: Float = 0f,
    val btnNormalZ: Float = 0f,
    val playNormalZ: Float = 0f,
    val lyricBtnNormalY: Float = 0f,
    val lyricBtnNormalZ: Float = 0f,
    val menuBtnNormalY: Float = 0f,
    val menuBtnNormalZ: Float = 0f,
    val pressAlongZ: Boolean = false,
    val spectrumBarEntities: List<Entity> = emptyList(),
    val spectrumBarMaterials: List<PhysicallyBasedMaterial> = emptyList(),
    val spectrumBarWeights: List<Float> = emptyList(),
    val spectrumBarAngles: List<Float> = emptyList(),
    val waveformRings: List<WaveformRingHandle> = emptyList(),
    val floatingParticleEntities: List<Entity> = emptyList(),
    val radarSpokePivotEntity: Entity? = null,
    val auraDiscEntity: Entity? = null,
    val orbitalRing1Entity: Entity? = null,
    val orbitalRing2Entity: Entity? = null,
    val wooferEntities: List<Entity> = emptyList(),
    val infoCardMaterial: UnlitMaterial? = null,
    val floatingLyricMaterial: UnlitMaterial? = null,
    val glassDisplayMaterial: UnlitMaterial? = null,
    val ipodScreenMaterial: UnlitMaterial? = null,
)

internal fun createButtonIconBitmap(
    iconSymbol: String,
    accentColorHex: String,
    bgHex: String = "#1E222D",
    size: Int = 128,
    drawRim: Boolean = true,
): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(bgHex)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, bgPaint)

    if (drawRim) {
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor(accentColorHex)
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 5f, rimPaint)
    }

    val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(accentColorHex)
        textSize = size * 0.44f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val fm = iconPaint.fontMetrics
    val baseline = (size - fm.bottom - fm.top) / 2f
    canvas.drawText(iconSymbol, size / 2f, baseline, iconPaint)
    return bitmap
}

/**
 * Procedural 512x512 vinyl grooves texture with concentric micro-grooves and diagonal specular sheen.
 */
internal fun createVinylGroovesBitmap(size: Int = 512): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    // Deep glossy vinyl black base
    canvas.drawColor(AndroidColor.parseColor("#0A0C10"))

    // Concentric micro-grooves
    val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.3f
    }
    val innerR = size * 0.25f
    val outerR = size * 0.495f
    var r = innerR
    var step = 0
    while (r < outerR) {
        groovePaint.color = if (step % 2 == 0) {
            AndroidColor.argb(42, 160, 175, 200)
        } else {
            AndroidColor.argb(60, 4, 5, 8)
        }
        canvas.drawCircle(cx, cy, r, groovePaint)
        r += 2.8f
        step++
    }

    // Subtle diagonal anisotropic specular sheen (two opposing light wedges)
    val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = SweepGradient(
            cx,
            cy,
            intArrayOf(
                AndroidColor.argb(0, 255, 255, 255),
                AndroidColor.argb(46, 255, 240, 210),
                AndroidColor.argb(0, 255, 255, 255),
                AndroidColor.argb(0, 255, 255, 255),
                AndroidColor.argb(42, 255, 240, 210),
                AndroidColor.argb(0, 255, 255, 255),
            ),
            floatArrayOf(0.05f, 0.16f, 0.28f, 0.55f, 0.66f, 0.78f),
        )
    }
    canvas.drawCircle(cx, cy, outerR, sheenPaint)

    // Crisp outer rim highlight
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(75, 220, 225, 235)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    canvas.drawCircle(cx, cy, outerR - 1f, rimPaint)
    return bitmap
}

/**
 * Single circular blurred aura & soundwave glow disc placed beneath the vinyl & spectrum ring.
 * Uses a soft radial feathering to alpha=0 so there are zero hard edges or square corners.
 */
internal fun createCircularAuraGlowBitmap(size: Int = 512): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val maxR = size * 0.5f

    // Base soft blurred radial halo under the spectrum ring + two feathered outer soundwave rings
    val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx,
            cy,
            maxR,
            intArrayOf(
                AndroidColor.argb(0, 255, 210, 110),
                AndroidColor.argb(18, 255, 200, 100),
                AndroidColor.argb(125, 255, 185, 85),
                AndroidColor.argb(55, 255, 130, 75),
                AndroidColor.argb(72, 255, 165, 90),
                AndroidColor.argb(14, 255, 115, 80),
                AndroidColor.argb(42, 255, 105, 85),
                AndroidColor.argb(0, 255, 90, 85),
            ),
            floatArrayOf(0.0f, 0.38f, 0.57f, 0.68f, 0.77f, 0.84f, 0.91f, 1.0f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(cx, cy, maxR, auraPaint)

    // Subtle left-gold to right-coral color tint overlay using SRC_ATOP
    val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP)
        shader = LinearGradient(
            0f,
            0f,
            size.toFloat(),
            0f,
            intArrayOf(
                AndroidColor.argb(115, 255, 224, 125),
                AndroidColor.argb(95, 255, 158, 68),
                AndroidColor.argb(115, 255, 90, 78),
            ),
            floatArrayOf(0.0f, 0.5f, 1.0f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), tintPaint)
    return bitmap
}

/**
 * Vertical brightness gradient texture for spectrum pillars (brighter glowing tip, richer base).
 */
internal fun createSpectrumBarGradientBitmap(size: Int = 64): Bitmap {
    val bitmap = Bitmap.createBitmap(16, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            0f,
            0f,
            size.toFloat(),
            AndroidColor.parseColor("#FFFFFF"),
            AndroidColor.parseColor("#D4B098"),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, 16f, size.toFloat(), paint)
    return bitmap
}

/**
 * Floating frosted-glass song info card bitmap (top-left of Floating Aura Vinyl).
 */
internal fun createFloatingInfoCardBitmap(
    coverBitmap: Bitmap,
    title: String,
    artist: String,
): Bitmap {
    val width = 512
    val height = 176
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Frosted dark glass card body
    val cardRect = RectF(6f, 6f, width - 6f, height - 6f)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            AndroidColor.argb(205, 28, 32, 44),
            AndroidColor.argb(185, 18, 20, 28),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(cardRect, 26f, 26f, bgPaint)

    // Subtle glass rim border
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(95, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    canvas.drawRoundRect(cardRect, 26f, 26f, borderPaint)

    // Left rounded album cover thumbnail
    val coverSize = 124f
    val coverLeft = 26f
    val coverTop = (height - coverSize) / 2f
    val coverRect = RectF(coverLeft, coverTop, coverLeft + coverSize, coverTop + coverSize)
    val clipPath = android.graphics.Path().apply {
        addRoundRect(coverRect, 18f, 18f, android.graphics.Path.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(clipPath)
    canvas.drawBitmap(coverBitmap, null, coverRect, Paint(Paint.FILTER_BITMAP_FLAG))
    canvas.restore()

    // Right track title & artist
    val textLeft = coverLeft + coverSize + 24f
    val maxTextW = width - textLeft - 24f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 33f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val rawTitle = title.ifBlank { "Midnight Orbit" }
    val trimmedTitle = trimTextToWidth(rawTitle, titlePaint, maxTextW)
    canvas.drawText(trimmedTitle, textLeft, 80f, titlePaint)

    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(205, 210, 218, 232)
        textSize = 24f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val rawArtist = artist.ifBlank { "Spatial Vinyl" }
    val trimmedArtist = trimTextToWidth(rawArtist, artistPaint, maxTextW)
    canvas.drawText(trimmedArtist, textLeft, 122f, artistPaint)

    return bitmap
}

/**
 * Borderless floating glowing lyrics bitmap (top-right of Floating Aura Vinyl).
 */
internal fun createFloatingLyricBitmap(
    currentLyric: String,
    nextLyric: String,
    isPlaying: Boolean,
    beatPulse: Float,
): Bitmap {
    val width = 640
    val height = 272
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    // Fully transparent background (no box, no border, no decorative subtitle)
    val mainLine = currentLyric.ifBlank { if (isPlaying) "Spinning softly in the midnight sky" else "AuraDeck · Spatial Vinyl" }
    val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#FFF6DC")
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setShadowLayer(16f + beatPulse * 10f, 0f, 0f, AndroidColor.argb(240, 255, 178, 64))
    }
    val clippedMain = trimTextToWidth(mainLine, mainPaint, width - 36f)
    canvas.drawText(clippedMain, width / 2f, 118f, mainPaint)

    if (nextLyric.isNotBlank()) {
        val nextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#FFF6DC")
            textSize = 27f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(10f, 0f, 0f, AndroidColor.argb(180, 255, 178, 64))
        }
        val clippedNext = trimTextToWidth(nextLyric, nextPaint, width - 48f)
        canvas.drawText(clippedNext, width / 2f, 188f, nextPaint)
    }

    return bitmap
}

private fun trimTextToWidth(text: String, paint: Paint, maxWidth: Float): String {
    if (paint.measureText(text) <= maxWidth) return text
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
        end--
    }
    return text.substring(0, end) + "…"
}

internal suspend fun buildMultiModel3DEntities(
    coverBitmap: Bitmap,
    ledBitmap: Bitmap,
    isPlaying: Boolean,
    currentVisualModel: PlayerVisualModel,
    rootY: Float = -0.015f,
    rootZ: Float = 0.000f,
    pitchDeg: Float = 0f,
    trackTitle: String = "",
    trackArtist: String = "",
    trackAlbum: String = "",
    trackElapsed: String = "",
    currentLyricText: String = "",
    nextLyricText: String = "",
): MultiModelSceneHandles {
    return when (currentVisualModel) {
        PlayerVisualModel.YAMAHA_TT300_DECK -> buildYamahaTt300Model(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
        )
        PlayerVisualModel.CLASSIC_VINYL -> buildClassicVinylModel(
            coverBitmap = coverBitmap,
            ledBitmap = ledBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
        )
        PlayerVisualModel.FLOATING_AURA_VINYL -> buildFloatingAuraVinylModel(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            currentLyricText = currentLyricText,
            nextLyricText = nextLyricText,
        )
        PlayerVisualModel.GLASS_LYRIC_PRISM -> buildGlassLyricPrismModel(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            currentLyricText = currentLyricText,
            nextLyricText = nextLyricText,
        )
        PlayerVisualModel.IPOD_CLASSIC_7TH -> buildIpodClassic7thModel(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            trackAlbum = trackAlbum,
            trackElapsed = trackElapsed,
        )
        PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON -> buildAuroraSoundwaveRibbonModel(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            currentLyricText = currentLyricText,
            nextLyricText = nextLyricText,
        )
        PlayerVisualModel.SOLAR_ECLIPSE_AURA -> buildSolarEclipseAuraModel(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            trackElapsed = trackElapsed,
            currentLyricText = currentLyricText,
            nextLyricText = nextLyricText,
        )
        PlayerVisualModel.HOLO_EQUALIZER_STAGE -> buildHoloEqualizerStageModel(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
            trackTitle = trackTitle,
            trackArtist = trackArtist,
            trackElapsed = trackElapsed,
            currentLyricText = currentLyricText,
            nextLyricText = nextLyricText,
        )
        PlayerVisualModel.WAVEFORM_PARTICLE_RING -> buildWaveformParticleRingModel(
            coverBitmap = coverBitmap,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
        )
        PlayerVisualModel.VERTICAL_TRIPOD_VINYL -> buildVerticalTripodVinylModel(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
            trackElapsed = trackElapsed,
        )
        PlayerVisualModel.SPLASH_SCULPTURE_VINYL -> buildSplashSculptureVinylModel(
            coverBitmap = coverBitmap,
            isPlaying = isPlaying,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
        )
        PlayerVisualModel.ANTIQUE_GRAMOPHONE -> buildAntiqueGramophoneModel(
            coverBitmap = coverBitmap,
            rootY = rootY,
            rootZ = rootZ,
            pitchDeg = pitchDeg,
        )
    }
}

private fun makeBtnMaterials(
    accentHex: String,
    bgHex: String,
    icon: String,
    drawRim: Boolean = true,
): Pair<PhysicallyBasedMaterial, PhysicallyBasedMaterial> {
    val mat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.WHITE)
        setBaseColorTexture(TextureResource.create(createButtonIconBitmap(icon, accentHex, bgHex, drawRim = drawRim)))
        setMetallic(0.35f)
        setRoughness(0.32f)
    }
    val rimMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex(accentHex))
        setEmissiveColor(Color4.fromSRGBHex(accentHex))
        setMetallic(0.75f)
        setRoughness(0.22f)
    }
    return mat to rimMat
}

private fun createTactileButtons(
    parent: Entity,
    btnY: Float,
    playY: Float,
    btnZ: Float,
    spacingX: Float,
    accentHex: String,
    bgHex: String,
    isPlaying: Boolean,
    radiusSmall: Float = 0.0075f,
    radiusPlay: Float = 0.010f,
    heightSmall: Float = 0.0055f,
    heightPlay: Float = 0.0070f,
    playAccentHex: String = accentHex,
    playBgHex: String = bgHex,
    drawRim: Boolean = true,
): TactileButtonGroup {
    val prevMat = makeBtnMaterials(accentHex, bgHex, "⏮", drawRim = drawRim).first
    val prevEntity = ModelEntity(MeshResource.createCylinder(heightSmall, radiusSmall), prevMat).apply {
        setName("Btn3DPrevious")
        components.set(TransformComponent(Vector3(-spacingX, btnY, btnZ), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(radiusSmall * 2.4f, heightSmall.coerceAtLeast(0.014f), radiusSmall * 2.4f))
    }
    parent.addChild(prevEntity)

    val playRimMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        val color = if (isPlaying) accentHex else "#4E5566"
        setBaseColor(Color4.fromSRGBHex(color))
        setEmissiveColor(Color4.fromSRGBHex(color))
        setMetallic(0.75f)
        setRoughness(0.25f)
    }
    val playRimEntity = ModelEntity(MeshResource.createCylinder(heightPlay * 0.45f, radiusPlay + 0.002f), playRimMat).apply {
        setName("PlayPauseLedRing")
        components.set(TransformComponent(Vector3(0f, btnY - 0.0012f, btnZ), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    parent.addChild(playRimEntity)

    val playMat = makeBtnMaterials(playAccentHex, playBgHex, if (isPlaying) "⏸" else "▶", drawRim = drawRim).first
    val playEntity = ModelEntity(MeshResource.createCylinder(heightPlay, radiusPlay), playMat).apply {
        setName("Btn3DPlayPause")
        components.set(TransformComponent(Vector3(0f, playY, btnZ), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(radiusPlay * 2.4f, heightPlay.coerceAtLeast(0.014f), radiusPlay * 2.4f))
    }
    parent.addChild(playEntity)

    val nextMat = makeBtnMaterials(accentHex, bgHex, "⏭", drawRim = drawRim).first
    val nextEntity = ModelEntity(MeshResource.createCylinder(heightSmall, radiusSmall), nextMat).apply {
        setName("Btn3DNext")
        components.set(TransformComponent(Vector3(spacingX, btnY, btnZ), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(radiusSmall * 2.4f, heightSmall.coerceAtLeast(0.014f), radiusSmall * 2.4f))
    }
    parent.addChild(nextEntity)

    return TactileButtonGroup(prevEntity, playEntity, playMat, playRimMat, nextEntity)
}

private fun Entity.enableSpatialInteraction(
    colliderSize: Vector3,
    enableHoverEffect: Boolean = true,
) {
    val shape = ShapeResource.createBox(colliderSize)
    val physicsMat = PhysicsMaterialResource()
    components.set(InteractableComponent())
    if (enableHoverEffect) {
        components.set(HoverEffectComponent())
    }
    components.set(
        CollisionComponent(
            collisionShape = listOf(shape),
            physicsMaterial = physicsMat,
        )
    )
}

/**
 * 0. Flagship Yamaha TT-300 Direct-Drive Turntable (高精度实体建模直驱黑胶唱机, 无防尘盖):
 * - Loads real 2K PBR GLB (yamaha_tt300_deck.glb) with brushed black chassis & articulated gimbal tonearm
 * - Mounts a high-poly 96-segment glossy vinyl record + live spinning album cover flush on the platter
 * - Swings the real YamahaToneArmPivot onto the vinyl grooves when playing and parks it when paused
 * - Wires tactile hitboxes over the vinyl disc (Play/Pause) and modeled front switches (SPEED/CUE/CUT)
 */
private suspend fun buildYamahaTt300Model(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("YamahaTT300DeckRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(pitchDeg, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    val glbHolder = Entity().apply {
        setName("YamahaTT300GlbHolder")
        components.set(TransformComponent(Vector3(0f, -0.0245f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(glbHolder)

    val glbRoot = runCatching {
        Entity.load("asset://models/yamaha_tt300_deck.glb")
    }.getOrNull()

    if (glbRoot != null) {
        // Keep glbRoot's native GLB transform (scale 0.5621) completely intact by parenting under glbHolder!
        glbHolder.addChild(glbRoot)
    }

    val tonearmPivot = runCatching { glbRoot?.findEntity("YamahaToneArmPivot") }.getOrNull()
    tonearmPivot?.components?.get(TransformComponent::class.java)?.let { tc ->
        tc.eulerAngles = EulerAngles(0f, if (isPlaying) -32f else 0f, 0f)
    }

    // High-poly spinning 12-inch vinyl record + live album cover sitting 0.0mm flush on YamahaPlatter flat surface (0.03256 - 0.0245 = 0.00806)
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(TransformComponent(Vector3(-0.0271f, 0.0090f, -0.0027f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(platterPivot)

    // Exact same clean glossy vinyl record & spinning album cover as CLASSIC_VINYL (no extra torus lines!)
    val vinylMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#101115"))
        setMetallic(0.35f)
        setRoughness(0.16f)
    }
    val vinylDisc = ModelEntity(createSmoothDiscMesh(height = 0.0020f, radius = 0.0836f, segments = 96), vinylMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.168f, 0.018f, 0.168f), enableHoverEffect = false)
    }
    platterPivot.addChild(vinylDisc)

    // Vibrant unlit spinning album cover center label (matching CLASSIC_VINYL proportions, center pin pokes through!)
    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))
    platterPivot.addChild(
        ModelEntity(createSmoothDiscMesh(height = 0.0010f, radius = 0.056f, segments = 96), coverMat).apply {
            setName("VinylAlbumCoverLabel")
            components.set(TransformComponent(Vector3(0f, 0.0012f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.YAMAHA_TT300_DECK,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = vinylDisc,
        coverLabelMaterial = coverMat,
        tonearmPivotEntity = tonearmPivot,
    )
}

/**
 * PICO SDK `MeshResource.createTorus(outerRingRadius, innerRingRadius)` expects the outer
 * and inner ring radii of the donut, NOT `(majorRadius, tubeRadius)`.
 */
private fun createThinTorus(ringRadius: Float, tubeRadius: Float): MeshResource {
    val outer = ringRadius + tubeRadius
    val inner = (ringRadius - tubeRadius).coerceAtLeast(0.0001f)
    return MeshResource.createTorus(outerRingRadius = outer, innerRingRadius = inner)
}

private data class TactileButtonGroup(
    val prev: Entity,
    val play: Entity,
    val playMat: PhysicallyBasedMaterial,
    val playLedMat: PhysicallyBasedMaterial,
    val next: Entity,
)

private fun buildClassicVinylModel(
    coverBitmap: Bitmap,
    ledBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(pitchDeg, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("VinylDeckRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    // Walnut wood plinth
    val walnutMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#3B2214"))
        setMetallic(0.08f)
        setRoughness(0.45f)
    }
    val plinth = ModelEntity(MeshResource.createBox(Vector3(0.158f, 0.022f, 0.152f), 0.008f), walnutMat).apply {
        setName("WalnutPlinth")
        components.set(TransformComponent(Vector3(0f, -0.011f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.158f, 0.022f, 0.152f), enableHoverEffect = false)
    }
    deckRoot.addChild(plinth)

    // Brushed aluminum top deck
    val topPlateMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#252830"))
        setMetallic(0.78f)
        setRoughness(0.30f)
    }
    val topPlate = ModelEntity(MeshResource.createBox(Vector3(0.146f, 0.003f, 0.140f), 0.004f), topPlateMat).apply {
        setName("TopDeckPlate")
        components.set(TransformComponent(Vector3(0f, 0.001f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(topPlate)

    // Platter + Vinyl Disc + Cover Label
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(TransformComponent(Vector3(-0.014f, 0.004f, -0.014f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(platterPivot)

    val rimMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#9DA3B0"))
        setMetallic(0.94f)
        setRoughness(0.20f)
    }
    platterPivot.addChild(
        ModelEntity(createSmoothDiscMesh(0.004f, 0.056f, 96), rimMat).apply {
            setName("AluminumPlatter")
            components.set(TransformComponent(Vector3(0f, 0.001f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    val vinylMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#101115"))
        setMetallic(0.35f)
        setRoughness(0.16f)
    }
    val vinylDisc = ModelEntity(createSmoothDiscMesh(0.0025f, 0.054f, 96), vinylMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3(0f, 0.0045f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.054f * 2f, 0.010f, 0.054f * 2f), enableHoverEffect = false)
    }
    platterPivot.addChild(vinylDisc)

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))
    platterPivot.addChild(
        ModelEntity(createSmoothDiscMesh(0.0012f, 0.037f, 96), coverMat).apply {
            setName("VinylCoverLabel")
            components.set(TransformComponent(Vector3(0f, 0.0062f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // Articulated Brass Tonearm
    val tonearmMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#D4AF37"))
        setMetallic(0.90f)
        setRoughness(0.22f)
    }
    deckRoot.addChild(
        ModelEntity(MeshResource.createCylinder(0.007f, 0.011f), tonearmMat).apply {
            setName("TonearmBase")
            components.set(TransformComponent(Vector3(0.052f, 0.006f, -0.042f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    val tonearmPivot = Entity().apply {
        setName("TonearmPivot")
        components.set(TransformComponent(Vector3(0.052f, 0.011f, -0.042f), EulerAngles(0f, if (isPlaying) 22f else 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(tonearmPivot)
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.0032f, 0.0026f, 0.068f), 0.001f), tonearmMat).apply {
            setName("TonearmWand")
            components.set(TransformComponent(Vector3(0f, 0f, 0.028f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    val headMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#1E2028"))
        setMetallic(0.6f)
        setRoughness(0.35f)
    }
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.0075f, 0.004f, 0.014f), 0.001f), headMat).apply {
            setName("TonearmCartridge")
            components.set(TransformComponent(Vector3(-0.002f, -0.001f, 0.062f), EulerAngles(0f, 14f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // Front OLED Strip
    val ledMat = createBrightUnlitTextureMaterial(TextureResource.create(ledBitmap))
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.072f, 0.0015f, 0.024f), 0.001f), ledMat).apply {
            setName("DeckLedScreen")
            components.set(TransformComponent(Vector3(-0.032f, 0.0032f, 0.055f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    val buttons = createTactileButtons(
        parent = deckRoot,
        btnY = 0.0045f,
        playY = 0.0055f,
        btnZ = 0.055f,
        spacingX = 0.020f,
        accentHex = "#FFB84D",
        bgHex = "#231B10",
        isPlaying = isPlaying,
        radiusSmall = 0.0068f,
        radiusPlay = 0.0085f,
    )
    buttons.prev.components[TransformComponent::class.java]?.position = Vector3(0.018f, 0.0045f, 0.055f)
    buttons.play.components[TransformComponent::class.java]?.position = Vector3(0.038f, 0.0055f, 0.055f)
    deckRoot.getChildren().firstOrNull { it.getName() == "PlayPauseLedRing" }
        ?.components?.get(TransformComponent::class.java)?.position = Vector3(0.038f, 0.0033f, 0.055f)
    buttons.next.components[TransformComponent::class.java]?.position = Vector3(0.058f, 0.0045f, 0.055f)

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.CLASSIC_VINYL,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = vinylDisc,
        coverLabelMaterial = coverMat,
        tonearmPivotEntity = tonearmPivot,
        tonearmMaterial = tonearmMat,
        ledScreenMaterial = ledMat,
        prevBtnEntity = buttons.prev,
        playPauseBtnEntity = buttons.play,
        playPauseLedMaterial = buttons.playLedMat,
        playPauseBtnMaterial = buttons.playMat,
        nextBtnEntity = buttons.next,
        btnNormalY = 0.0045f,
        playNormalY = 0.0055f,
    )
}

/**
 * Floating Aura Vinyl (悬浮光环黑胶 · Aura):
 * - Plinth-free floating vinyl disc with procedural micro-groove specular texture & center cover
 * - Articulated champagne-gold tonearm with counterweight & angled headshell
 * - 56-bar 360° warm gold-to-coral gradient FFT spectrum ring
 * - Multi-layer translucent Bloom & soundwave ripple planes
 * - Top-left floating frosted-glass song info card & top-right borderless glowing lyrics
 * - Bottom floating dark-glass capsule control dock with prominent snow-white Play/Pause button
 */
private fun buildFloatingAuraVinylModel(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
    trackTitle: String,
    trackArtist: String,
    currentLyricText: String,
    nextLyricText: String,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(pitchDeg * 0.75f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("FloatingAuraDeckRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    val discCenter = Vector3(0f, 0.012f, -0.008f)

    // 1. Floating Vinyl Disc + Micro-Grooves Texture + Center Album Art
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(TransformComponent(discCenter, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(platterPivot)

    val vinylMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.WHITE)
        setBaseColorTexture(TextureResource.create(createVinylGroovesBitmap()))
        setMetallic(0.45f)
        setRoughness(0.14f)
    }
    val vinylDisc = ModelEntity(createSmoothDiscMesh(0.0024f, 0.056f, 96), vinylMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.112f, 0.014f, 0.112f), enableHoverEffect = false)
    }
    platterPivot.addChild(vinylDisc)

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))
    platterPivot.addChild(
        ModelEntity(createSmoothDiscMesh(0.0014f, 0.029f, 96), coverMat).apply {
            setName("VinylCoverLabel")
            components.set(TransformComponent(Vector3(0f, 0.0016f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // 2. Articulated Champagne-Gold Floating Tonearm (Right Side)
    val tonearmMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#E2C07D"))
        setMetallic(0.92f)
        setRoughness(0.18f)
    }
    deckRoot.addChild(
        ModelEntity(MeshResource.createCylinder(0.010f, 0.0075f), tonearmMat).apply {
            setName("TonearmBase")
            components.set(TransformComponent(Vector3(0.058f, 0.012f, -0.044f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    val tonearmPivot = Entity().apply {
        setName("TonearmPivot")
        components.set(TransformComponent(Vector3(0.058f, 0.018f, -0.044f), EulerAngles(0f, if (isPlaying) 22f else 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(tonearmPivot)
    // Counterweight cylinder
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createCylinder(0.011f, 0.0052f), tonearmMat).apply {
            setName("TonearmCounterweight")
            components.set(TransformComponent(Vector3(0f, 0.001f, -0.009f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    // Main wand
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.0028f, 0.0024f, 0.052f), 0.001f), tonearmMat).apply {
            setName("TonearmWandMain")
            components.set(TransformComponent(Vector3(0f, 0f, 0.020f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    // Angled front wand + cartridge
    val headMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#1E2028"))
        setMetallic(0.65f)
        setRoughness(0.32f)
    }
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.0026f, 0.0022f, 0.018f), 0.001f), tonearmMat).apply {
            setName("TonearmWandFront")
            components.set(TransformComponent(Vector3(-0.0025f, -0.0005f, 0.051f), EulerAngles(0f, 16f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    tonearmPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.0068f, 0.0036f, 0.012f), 0.001f), headMat).apply {
            setName("TonearmCartridge")
            components.set(TransformComponent(Vector3(-0.0055f, -0.0015f, 0.062f), EulerAngles(0f, 16f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // 3. Single Circular Blurred Aura & Soundwave Glow Disc underneath
    val auraDiscMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4.WHITE)
        setBaseColorTexture(TextureResource.create(createCircularAuraGlowBitmap()))
        setEmissiveColor(Color4(0.95f, 0.62f, 0.28f, 0.25f))
        setRoughness(0.95f)
    }
    val auraDisc = ModelEntity(MeshResource.createCylinder(0.0004f, 0.116f), auraDiscMat).apply {
        setName("AuraCircularGlowDisc")
        components.set(TransformComponent(Vector3(0f, discCenter.y - 0.0035f, discCenter.z), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.232f, 0.008f, 0.232f), enableHoverEffect = false)
    }
    deckRoot.addChild(auraDisc)

    // 4. Dense 360° Gradient Spectrum Ring (96 slots, open gap around tonearm base -64°..-2°)
    // Color transitions smoothly from Left Warm Gold (#FFE07D) -> Amber (#FF9E44) -> Right Coral (#FF5A4E)
    val totalSlots = 96
    val spectrumBars = mutableListOf<Entity>()
    val spectrumMats = mutableListOf<PhysicallyBasedMaterial>()
    val spectrumWeights = mutableListOf<Float>()
    val barMesh = MeshResource.createCylinder(0.009f, 0.0011f)
    val barGradTex = TextureResource.create(createSpectrumBarGradientBitmap())
    val ringRadius = 0.070f
    for (i in 0 until totalSlots) {
        val angleRad = (i / totalSlots.toDouble()) * 2.0 * Math.PI
        val angleDeg = Math.toDegrees(angleRad).let { deg -> if (deg > 180.0) deg - 360.0 else deg }

        // Leave an open gap around the tonearm base & arm entry (-64° to -2°) so bars never clip the tonearm
        if (angleDeg in -64.0..-2.0) continue

        // Gentle height taper right next to the tonearm gap edges
        val edgeWeight = when {
            angleDeg in -76.0..-64.0 -> (( -64.0 - angleDeg) / 12.0).toFloat().coerceIn(0.45f, 1.0f)
            angleDeg in -2.0..10.0 -> ((angleDeg + 2.0) / 12.0).toFloat().coerceIn(0.45f, 1.0f)
            else -> 1.0f
        }

        val rx = (cos(angleRad) * ringRadius).toFloat()
        val rz = (sin(angleRad) * ringRadius).toFloat() + discCenter.z

        // Left (-X, cos=-1, t=0) = Warm Gold #FFE07D -> Center (t=0.5) = Amber #FF9E44 -> Right (+X, cos=+1, t=1) = Coral #FF5A4E
        val t = (0.5f + 0.5f * cos(angleRad).toFloat()).coerceIn(0f, 1f)
        val (rCol, gCol, bCol) = if (t < 0.5f) {
            val u = t * 2f
            Triple(1.0f, 0.88f * (1f - u) + 0.62f * u, 0.49f * (1f - u) + 0.27f * u)
        } else {
            val u = (t - 0.5f) * 2f
            Triple(1.0f, 0.62f * (1f - u) + 0.35f * u, 0.27f * (1f - u) + 0.31f * u)
        }
        val barColor = Color4(rCol, gCol, bCol, 1f)
        val barMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(barColor)
            setBaseColorTexture(barGradTex)
            setEmissiveColor(Color4(rCol * 0.92f, gCol * 0.92f, bCol * 0.92f, 1f))
            setRoughness(0.22f)
        }
        val bar = ModelEntity(barMesh, barMat).apply {
            setName("AuraSpectrumBar_$i")
            components.set(TransformComponent(Vector3(rx, discCenter.y + 0.003f, rz), EulerAngles(0f, 0f, 0f), Vector3(1f, 0.4f * edgeWeight, 1f)))
        }
        deckRoot.addChild(bar)
        spectrumBars.add(bar)
        spectrumMats.add(barMat)
        spectrumWeights.add(edgeWeight)
    }

    // 4. Top-Left Floating Frosted-Glass Song Card
    val infoCardMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createFloatingInfoCardBitmap(coverBitmap, trackTitle, trackArtist)),
        BlendingMode.TRANSPARENT,
    )
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.106f, 0.038f, 0.0015f), 0.001f), infoCardMat).apply {
            setName("FloatingSongInfoCard")
            components.set(TransformComponent(Vector3(-0.068f, 0.082f, -0.022f), EulerAngles(-4f, 10f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // 5. Top-Right Borderless Glowing Floating Lyrics
    val floatingLyricMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createFloatingLyricBitmap(currentLyricText, nextLyricText, isPlaying, 0f)),
        BlendingMode.TRANSPARENT,
    )
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.128f, 0.058f, 0.001f), 0f), floatingLyricMat).apply {
            setName("FloatingBorderlessLyrics")
            components.set(TransformComponent(Vector3(0.064f, 0.082f, -0.022f), EulerAngles(-4f, -10f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.FLOATING_AURA_VINYL,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = vinylDisc,
        coverLabelMaterial = coverMat,
        tonearmPivotEntity = tonearmPivot,
        tonearmMaterial = tonearmMat,
        ledScreenMaterial = null,
        spectrumBarEntities = spectrumBars,
        spectrumBarMaterials = spectrumMats,
        spectrumBarWeights = spectrumWeights,
        auraDiscEntity = auraDisc,
        infoCardMaterial = infoCardMat,
        floatingLyricMaterial = floatingLyricMat,
    )
}


/**
 * Fine perforated acoustic speaker grille texture for Glass Lyric Prism base.
 */
internal fun createSpeakerGrilleBitmap(width: Int = 512, height: Int = 96): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(AndroidColor.parseColor("#1B1E26"))

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#0B0D12")
        style = Paint.Style.FILL
    }
    val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(35, 220, 225, 235)
        style = Paint.Style.FILL
    }
    val step = 10f
    var row = 0
    var y = 6f
    while (y < height - 4f) {
        val xOffset = if (row % 2 == 0) 5f else 10f
        var x = xOffset
        while (x < width - 4f) {
            canvas.drawCircle(x, y + 0.8f, 2.6f, highlightPaint)
            canvas.drawCircle(x, y, 2.5f, dotPaint)
            x += step
        }
        y += step * 0.85f
        row++
    }
    return bitmap
}

/**
 * Transparent glass display bitmap for GLASS_LYRIC_PRISM:
 * - Center 3-line glowing lyrics (middle active line in warm white-gold)
 * - Bottom-left rounded album cover thumbnail + track title & artist
 */
internal fun createGlassPrismDisplayBitmap(
    coverBitmap: Bitmap,
    title: String,
    artist: String,
    currentLyric: String,
    nextLyric: String,
    isPlaying: Boolean,
    beatPulse: Float,
): Bitmap {
    val width = 640
    val height = 440
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Ultra-subtle glass edge highlight
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(85, 235, 244, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    canvas.drawRoundRect(RectF(4f, 4f, width - 4f, height - 4f), 20f, 20f, borderPaint)

    // Center 2-line glowing lyrics (matching warm gold-white tone, no decorative subtitle)
    val mainLine = currentLyric.ifBlank { if (isPlaying) "Spinning softly in the midnight sky" else "Prism · Transparent Acoustic" }
    val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#FFF8E4")
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setShadowLayer(14f + beatPulse * 8f, 0f, 0f, AndroidColor.argb(230, 252, 211, 77))
    }
    canvas.drawText(trimTextToWidth(mainLine, mainPaint, width - 56f), width / 2f, 142f, mainPaint)

    if (nextLyric.isNotBlank()) {
        val nextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#FFF8E4")
            textSize = 27f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(10f, 0f, 0f, AndroidColor.argb(180, 252, 211, 77))
        }
        canvas.drawText(trimTextToWidth(nextLyric, nextPaint, width - 72f), width / 2f, 212f, nextPaint)
    }

    // Bottom-left miniature rounded album cover + track title & artist
    val thumbSize = 84f
    val thumbLeft = 28f
    val thumbTop = height - thumbSize - 26f
    val thumbRect = RectF(thumbLeft, thumbTop, thumbLeft + thumbSize, thumbTop + thumbSize)
    val clipPath = android.graphics.Path().apply {
        addRoundRect(thumbRect, 14f, 14f, android.graphics.Path.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(clipPath)
    canvas.drawBitmap(coverBitmap, null, thumbRect, Paint(Paint.FILTER_BITMAP_FLAG))
    canvas.restore()

    val thumbBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(110, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRoundRect(thumbRect, 14f, 14f, thumbBorderPaint)

    val infoLeft = thumbLeft + thumbSize + 18f
    val maxInfoW = width - infoLeft - 28f
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 27f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(trimTextToWidth(title.ifBlank { "Midnight Orbit" }, titlePaint, maxInfoW), infoLeft, thumbTop + 36f, titlePaint)

    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(235, 232, 240, 252)
        textSize = 22f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        setShadowLayer(6f, 0f, 1f, AndroidColor.argb(180, 10, 16, 28))
    }
    canvas.drawText(trimTextToWidth(artist.ifBlank { "Spatial Acoustic" }, artistPaint, maxInfoW), infoLeft, thumbTop + 68f, artistPaint)

    return bitmap
}

/**
 * 2. Minimalist Transparent Glass Lyric Speaker (极简透明玻璃歌词音箱 · Prism):
 * - Dark-titanium perforated acoustic base with champagne-silver trim & symmetric pulsing woofers
 * - Frameless ultra-clear tempered glass panel displaying 3-line glowing lyrics & bottom-left mini cover
 * - Buttonless minimalist design (tap glass panel to toggle play/pause, zero gaze highlight)
 */
private fun buildGlassLyricPrismModel(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
    trackTitle: String,
    trackArtist: String,
    currentLyricText: String,
    nextLyricText: String,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY - 0.005f, rootZ), EulerAngles(pitchDeg * 0.45f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("GlassLyricPrismRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    // 1. Dark-Titanium & Champagne-Silver Acoustic Base
    val baseMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#20242E"))
        setMetallic(0.78f)
        setRoughness(0.28f)
    }
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.172f, 0.028f, 0.068f), 0.006f), baseMat).apply {
            setName("PrismAcousticBase")
            components.set(TransformComponent(Vector3(0f, -0.038f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
            enableSpatialInteraction(Vector3(0.172f, 0.028f, 0.068f), enableHoverEffect = false)
        },
    )

    val silverTrimMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#CFC8BC"))
        setMetallic(0.90f)
        setRoughness(0.22f)
    }
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.174f, 0.004f, 0.070f), 0.002f), silverTrimMat).apply {
            setName("PrismChampagneTrim")
            components.set(TransformComponent(Vector3(0f, -0.024f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // Fine Perforated Speaker Grille on Front Face
    val grilleMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.WHITE)
        setBaseColorTexture(TextureResource.create(createSpeakerGrilleBitmap()))
        setMetallic(0.45f)
        setRoughness(0.40f)
    }
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.160f, 0.020f, 0.002f), 0.001f), grilleMat).apply {
            setName("PrismSpeakerGrille")
            components.set(TransformComponent(Vector3(0f, -0.039f, 0.0345f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // Twin Circular Interactive Transport Buttons on Front Grille: Left = Previous (⏮), Right = Next (⏭)
    val prevBtnFaceMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createButtonIconBitmap("⏮", "#FFF8E4", "#181C26")),
    )
    val nextBtnFaceMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createButtonIconBitmap("⏭", "#FFF8E4", "#181C26")),
    )
    val btnY = -0.039f
    val btnZ = 0.0364f
    val btnDiscMesh = createSmoothDiscMesh(height = 0.0028f, radius = 0.0086f, segments = 48)

    deckRoot.addChild(
        ModelEntity(createThinTorus(0.0094f, 0.0011f), silverTrimMat).apply {
            setName("PrismPrevRing")
            components.set(TransformComponent(Vector3(-0.048f, btnY, btnZ + 0.0004f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    val prevBtnEntity = ModelEntity(btnDiscMesh, prevBtnFaceMat).apply {
        setName("Btn3DPrevious")
        components.set(TransformComponent(Vector3(-0.048f, btnY, btnZ), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.026f, 0.026f, 0.022f), enableHoverEffect = true)
    }
    deckRoot.addChild(prevBtnEntity)

    deckRoot.addChild(
        ModelEntity(createThinTorus(0.0094f, 0.0011f), silverTrimMat).apply {
            setName("PrismNextRing")
            components.set(TransformComponent(Vector3(0.048f, btnY, btnZ + 0.0004f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )
    val nextBtnEntity = ModelEntity(btnDiscMesh, nextBtnFaceMat).apply {
        setName("Btn3DNext")
        components.set(TransformComponent(Vector3(0.048f, btnY, btnZ), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.026f, 0.026f, 0.022f), enableHoverEffect = true)
    }
    deckRoot.addChild(nextBtnEntity)

    // 2. Frameless Ultra-Clear Tempered Glass Panel (Tap to Play/Pause, Zero Gaze Highlight)
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(TransformComponent(Vector3(0f, 0.036f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(platterPivot)

    val glassMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4(0.88f, 0.94f, 1.0f, 0.16f))
        setMetallic(0.10f)
        setRoughness(0.05f)
    }
    val glassEntity = ModelEntity(MeshResource.createBox(Vector3(0.168f, 0.116f, 0.006f), 0.004f), glassMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.168f, 0.116f, 0.016f), enableHoverEffect = false)
    }
    platterPivot.addChild(glassEntity)

    // 3. Transparent Display Overlay (Lyrics + Bottom-Left Mini Cover)
    val glassDisplayMat = createBrightUnlitTextureMaterial(
        TextureResource.create(
            createGlassPrismDisplayBitmap(
                coverBitmap = coverBitmap,
                title = trackTitle,
                artist = trackArtist,
                currentLyric = currentLyricText,
                nextLyric = nextLyricText,
                isPlaying = isPlaying,
                beatPulse = 0f,
            ),
        ),
        BlendingMode.TRANSPARENT,
    )
    platterPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.160f, 0.108f, 0.001f), 0.002f), glassDisplayMat).apply {
            setName("GlassPrismDisplayOverlay")
            components.set(TransformComponent(Vector3(0f, 0f, 0.0036f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.GLASS_LYRIC_PRISM,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = glassEntity,
        coverLabelMaterial = coverMat,
        prevBtnEntity = prevBtnEntity,
        nextBtnEntity = nextBtnEntity,
        btnNormalY = btnY,
        btnNormalZ = btnZ,
        pressAlongZ = true,
        glassDisplayMaterial = glassDisplayMat,
    )
}


/**
 * Classic 4:3 iPod Classic 7th Gen "Now Playing" LCD screen bitmap.
 */
internal fun createIpodClassicScreenBitmap(
    coverBitmap: Bitmap,
    title: String,
    artist: String,
    album: String,
    elapsed: String,
    isPlaying: Boolean,
): Bitmap {
    val width = 512
    val height = 384
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Crisp white-silver classic iPod UI background
    canvas.drawColor(AndroidColor.parseColor("#F8FAFC"))

    // Top glossy status bar
    val headerH = 48f
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            0f,
            0f,
            headerH,
            AndroidColor.parseColor("#F1F5F9"),
            AndroidColor.parseColor("#CBD5E1"),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), headerH, headerPaint)

    val dividerPaint = Paint().apply {
        color = AndroidColor.parseColor("#94A3B8")
        strokeWidth = 2f
    }
    canvas.drawLine(0f, headerH, width.toFloat(), headerH, dividerPaint)

    // Header play indicator + "Now Playing" + battery icon
    val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1E293B")
        textSize = 22f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val statusPrefix = if (isPlaying) "▶  Now Playing" else "⏸  Paused"
    canvas.drawText(statusPrefix, 18f, 32f, headerTextPaint)

    // Green battery icon at top-right
    val batRect = RectF(width - 56f, 14f, width - 18f, 34f)
    val batBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#475569")
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    canvas.drawRoundRect(batRect, 3f, 3f, batBorder)
    val batFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#22C55E")
    }
    canvas.drawRect(batRect.left + 3f, batRect.top + 3f, batRect.right - 6f, batRect.bottom - 3f, batFill)
    canvas.drawRect(batRect.right, 19f, batRect.right + 4f, 29f, batBorder)

    // Left square album art with classic subtle reflection
    val coverSize = 188f
    val coverLeft = 24f
    val coverTop = 78f
    val coverRect = RectF(coverLeft, coverTop, coverLeft + coverSize, coverTop + coverSize)
    canvas.drawBitmap(coverBitmap, null, coverRect, Paint(Paint.FILTER_BITMAP_FLAG))

    val coverBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#CBD5E1")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRect(coverRect, coverBorder)

    // Subtle reflection below album art
    val reflPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            coverRect.bottom + 2f,
            0f,
            coverRect.bottom + 36f,
            AndroidColor.argb(65, 100, 116, 139),
            AndroidColor.argb(0, 248, 250, 252),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(coverLeft, coverRect.bottom + 2f, coverLeft + coverSize, coverRect.bottom + 36f, reflPaint)

    // Right column: Title, Artist, Album
    val textLeft = coverLeft + coverSize + 24f
    val maxTextW = width - textLeft - 20f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#0F172A")
        textSize = 28f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(trimTextToWidth(title.ifBlank { "Midnight Orbit" }, titlePaint, maxTextW), textLeft, 128f, titlePaint)

    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#475569")
        textSize = 22f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    canvas.drawText(trimTextToWidth(artist.ifBlank { "Luna & The Echoes" }, artistPaint, maxTextW), textLeft, 168f, artistPaint)

    val albumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#64748B")
        textSize = 20f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    canvas.drawText(trimTextToWidth(album.ifBlank { "Spatial Classics" }, albumPaint, maxTextW), textLeft, 204f, albumPaint)

    // Bottom classic glossy blue progress bar
    val barLeft = 26f
    val barRight = width - 26f
    val barTop = 326f
    val barBottom = 344f
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#E2E8F0")
    }
    canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barBottom), 9f, 9f, trackPaint)

    val (progressFrac, leftTimeText, rightTimeText) = parseElapsedProgress(elapsed)
    if (progressFrac > 0.002f) {
        val fillRight = (barLeft + (barRight - barLeft) * progressFrac)
            .coerceIn(barLeft + 6f, barRight)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                barTop,
                0f,
                barBottom,
                AndroidColor.parseColor("#60A5FA"),
                AndroidColor.parseColor("#2563EB"),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(RectF(barLeft, barTop, fillRight, barBottom), 9f, 9f, fillPaint)
    }

    val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#475569")
        textSize = 18f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    canvas.drawText(leftTimeText, barLeft, barBottom + 24f, timePaint)
    if (rightTimeText.isNotEmpty()) {
        val rightTimePaint = Paint(timePaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(rightTimeText, barRight, barBottom + 24f, rightTimePaint)
    }

    return bitmap
}

private fun parseTimeTextToSeconds(raw: String): Int? {
    val parts = raw.trim().split(":")
    if (parts.size != 2 && parts.size != 3) return null
    val nums = parts.map { it.toIntOrNull() ?: return null }
    return if (nums.size == 2) {
        nums[0] * 60 + nums[1]
    } else {
        nums[0] * 3600 + nums[1] * 60 + nums[2]
    }
}

private fun parseElapsedProgress(elapsed: String): Triple<Float, String, String> {
    val trimmed = elapsed.trim()
    if (trimmed.contains("/")) {
        val leftRaw = trimmed.substringBefore("/").trim()
        val rightRaw = trimmed.substringAfter("/").trim()
        val posSec = parseTimeTextToSeconds(leftRaw)
        val durSec = parseTimeTextToSeconds(rightRaw)
        val frac = if (posSec != null && durSec != null && durSec > 0) {
            (posSec.toFloat() / durSec.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        return Triple(frac, leftRaw.ifBlank { "00:00" }, rightRaw.ifBlank { "--:--" })
    }
    return Triple(0f, trimmed.ifBlank { "00:00" }, "")
}

/**
 * Snow-white Click Wheel bitmap with subtle gray MENU / ⏮ / ⏭ / ▶⏸ markings.
 */
internal fun createIpodClickWheelBitmap(size: Int = 512): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    // Matte snow-white disc
    val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#F8FAFC")
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, size * 0.495f, wheelPaint)

    // Subtle outer bevel ring
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#CBD5E1")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    canvas.drawCircle(cx, cy, size * 0.49f, rimPaint)

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#64748B")
        textSize = 30f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("MENU", cx, 68f, labelPaint)
    canvas.drawText("▶ ⏸", cx, size - 44f, labelPaint)
    canvas.drawText("⏮", 64f, cy + 11f, labelPaint)
    canvas.drawText("⏭", size - 64f, cy + 11f, labelPaint)

    return bitmap
}

/**
 * 3. Silver-White Classic iPod 7th Generation (经典银白 iPod Classic 7代):
 * - Slim tall anodized silver-white aluminum front shell + polished chrome rear shell
 * - Glossy black bezel with 4:3 "Now Playing" color LCD (no gaze reflection)
 * - Snow-white Click Wheel with Z-axis pressable ⏮ / ▶⏸ / ⏭ tactile controls
 */
private fun buildIpodClassic7thModel(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    trackElapsed: String,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY + 0.008f, rootZ), EulerAngles(pitchDeg * 0.5f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("IpodClassic7thRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    // Minimalist brushed dark-gray desktop dock cradle
    val dockMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#222630"))
        setMetallic(0.70f)
        setRoughness(0.30f)
    }
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.088f, 0.012f, 0.062f), 0.005f), dockMat).apply {
            setName("IpodDesktopDock")
            components.set(TransformComponent(Vector3(0f, -0.072f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
            enableSpatialInteraction(Vector3(0.088f, 0.012f, 0.062f), enableHoverEffect = false)
        },
    )

    // Upright slim tall body (zero initial tilt; user can tilt ±20 deg freely)
    val bodyPivot = Entity().apply {
        setName("Ipod7thBodyPivot")
        components.set(TransformComponent(Vector3(0f, 0.004f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.092f, 0.150f, 0.014f), enableHoverEffect = false)
    }
    deckRoot.addChild(bodyPivot)

    // Precision Blender-modeled anodized aluminum & mirror-chrome chassis (.glb) with primitive fallback
    val blenderChassis = runCatching { Entity.load("asset://ipod_classic_7th_chassis.glb") }.getOrNull()
    if (blenderChassis != null) {
        blenderChassis.setName("IpodBlenderChassis")
        blenderChassis.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        bodyPivot.addChild(blenderChassis)
    } else {
        // Fallback primitive shells if asset fails to load
        val silverMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4.fromSRGBHex("#EAECEF"))
            setMetallic(0.84f)
            setRoughness(0.26f)
        }
        bodyPivot.addChild(
            ModelEntity(MeshResource.createBox(Vector3(0.092f, 0.150f, 0.009f), 0.006f), silverMat).apply {
                setName("IpodSilverFront")
                components.set(TransformComponent(Vector3(0f, 0f, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
            },
        )

        val chromeMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4.fromSRGBHex("#C8CFD8"))
            setMetallic(0.96f)
            setRoughness(0.10f)
        }
        bodyPivot.addChild(
            ModelEntity(MeshResource.createBox(Vector3(0.090f, 0.148f, 0.006f), 0.005f), chromeMat).apply {
                setName("IpodChromeBack")
                components.set(TransformComponent(Vector3(0f, 0f, -0.0055f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
            },
        )

        val bezelMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4.fromSRGBHex("#0E1015"))
            setMetallic(0.20f)
            setRoughness(0.12f)
        }
        bodyPivot.addChild(
            ModelEntity(MeshResource.createBox(Vector3(0.078f, 0.060f, 0.002f), 0.002f), bezelMat).apply {
                setName("IpodScreenBezel")
                components.set(TransformComponent(Vector3(0f, 0.036f, 0.0048f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
            },
        )
    }

    val ipodScreenMat = createBrightUnlitTextureMaterial(
        TextureResource.create(
            createIpodClassicScreenBitmap(
                coverBitmap = coverBitmap,
                title = trackTitle,
                artist = trackArtist,
                album = trackAlbum,
                elapsed = trackElapsed,
                isPlaying = isPlaying,
            ),
        ),
    )
    val screenEntity = ModelEntity(MeshResource.createBox(Vector3(0.072f, 0.054f, 0.0012f), 0.001f), ipodScreenMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3(0f, 0.036f, 0.0056f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.072f, 0.054f, 0.010f), enableHoverEffect = false)
    }
    bodyPivot.addChild(screenEntity)

    // Bottom Half: Use Blender 3D Click Wheel + Icons when .glb loaded; fallback to 2D bitmap wheel otherwise
    if (blenderChassis == null) {
        val wheelMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4.WHITE)
            setBaseColorTexture(TextureResource.create(createIpodClickWheelBitmap()))
            setMetallic(0.05f)
            setRoughness(0.32f)
        }
        bodyPivot.addChild(
            ModelEntity(MeshResource.createCylinder(0.0022f, 0.031f), wheelMat).apply {
                setName("IpodClickWheel")
                components.set(TransformComponent(Vector3(0f, -0.034f, 0.0048f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
            },
        )
    }

    val padMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4(1f, 1f, 1f, 0.02f))
    }
    val btnRestZ = 0.0056f
    val centerBtnRestZ = if (blenderChassis != null) 0.0058f else 0.0064f
    val centerBtnMat = if (blenderChassis != null) {
        padMat
    } else {
        PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4.fromSRGBHex("#E2E6ED"))
            setMetallic(0.86f)
            setRoughness(0.22f)
        }
    }

    val lyricToggleBtn = ModelEntity(MeshResource.createCylinder(0.0022f, 0.0105f), centerBtnMat).apply {
        setName("Btn3DLyricToggle")
        components.set(TransformComponent(Vector3(0f, -0.034f, centerBtnRestZ), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.020f, 0.020f, 0.014f))
    }
    bodyPivot.addChild(lyricToggleBtn)

    val menuBtn = ModelEntity(MeshResource.createCylinder(0.0020f, 0.0095f), padMat).apply {
        setName("Btn3DMenuMainUi")
        components.set(TransformComponent(Vector3(0f, -0.013f, btnRestZ), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.022f, 0.019f, 0.012f))
    }
    bodyPivot.addChild(menuBtn)

    val prevBtn = ModelEntity(MeshResource.createCylinder(0.0020f, 0.0095f), padMat).apply {
        setName("Btn3DPrevious")
        components.set(TransformComponent(Vector3(-0.021f, -0.034f, btnRestZ), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.019f, 0.019f, 0.012f))
    }
    bodyPivot.addChild(prevBtn)

    val nextBtn = ModelEntity(MeshResource.createCylinder(0.0020f, 0.0095f), padMat).apply {
        setName("Btn3DNext")
        components.set(TransformComponent(Vector3(0.021f, -0.034f, btnRestZ), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.019f, 0.019f, 0.012f))
    }
    bodyPivot.addChild(nextBtn)

    val playBtn = ModelEntity(MeshResource.createCylinder(0.0020f, 0.0095f), padMat).apply {
        setName("Btn3DPlayPause")
        components.set(TransformComponent(Vector3(0f, -0.055f, btnRestZ), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.020f, 0.019f, 0.012f))
    }
    bodyPivot.addChild(playBtn)

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.IPOD_CLASSIC_7TH,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = bodyPivot,
        vinylDiscEntity = screenEntity,
        coverLabelMaterial = coverMat,
        prevBtnEntity = prevBtn,
        playPauseBtnEntity = playBtn,
        nextBtnEntity = nextBtn,
        lyricToggleBtnEntity = lyricToggleBtn,
        menuBtnEntity = menuBtn,
        btnNormalY = -0.034f,
        playNormalY = -0.055f,
        btnNormalZ = btnRestZ,
        playNormalZ = btnRestZ,
        lyricBtnNormalY = -0.034f,
        lyricBtnNormalZ = centerBtnRestZ,
        menuBtnNormalY = -0.013f,
        menuBtnNormalZ = btnRestZ,
        pressAlongZ = true,
        ipodScreenMaterial = ipodScreenMat,
    )
}


/**
 * Borderless floating cyan-white glowing lyrics bitmap (for Aurora Ribbon & Holo Stage).
 */
internal fun createCyanFloatingLyricBitmap(
    currentLyric: String,
    nextLyric: String,
    isPlaying: Boolean,
    beatPulse: Float,
): Bitmap {
    val width = 640
    val height = 272
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val mainLine = currentLyric.ifBlank { if (isPlaying) "Chasing echoes in the aurora light" else "Spatial Visualizer · AuraDeck" }
    val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#ECFEFF")
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setShadowLayer(16f + beatPulse * 10f, 0f, 0f, AndroidColor.argb(240, 0, 240, 255))
    }
    canvas.drawText(trimTextToWidth(mainLine, mainPaint, width - 36f), width / 2f, 118f, mainPaint)

    if (nextLyric.isNotBlank()) {
        val nextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#ECFEFF")
            textSize = 27f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(10f, 0f, 0f, AndroidColor.argb(180, 0, 240, 255))
        }
        canvas.drawText(trimTextToWidth(nextLyric, nextPaint, width - 48f), width / 2f, 188f, nextPaint)
    }
    return bitmap
}

/**
 * Frosted-glass floating media card with square album cover, title, artist, and glowing progress bar.
 */
internal fun createHoloMediaCardBitmap(
    coverBitmap: Bitmap,
    title: String,
    artist: String,
    elapsed: String,
    isPlaying: Boolean,
    accentHex: String = "#38BDF8",
): Bitmap {
    val width = 512
    val height = 184
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cardRect = RectF(6f, 6f, width - 6f, height - 6f)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            AndroidColor.argb(200, 26, 34, 48),
            AndroidColor.argb(175, 16, 20, 32),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(cardRect, 26f, 26f, bgPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(110, 225, 240, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    canvas.drawRoundRect(cardRect, 26f, 26f, borderPaint)

    // Left rounded album cover
    val coverSize = 124f
    val coverLeft = 26f
    val coverTop = (height - coverSize) / 2f
    val coverRect = RectF(coverLeft, coverTop, coverLeft + coverSize, coverTop + coverSize)
    val clipPath = android.graphics.Path().apply {
        addRoundRect(coverRect, 18f, 18f, android.graphics.Path.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(clipPath)
    canvas.drawBitmap(coverBitmap, null, coverRect, Paint(Paint.FILTER_BITMAP_FLAG))
    canvas.restore()

    val textLeft = coverLeft + coverSize + 22f
    val maxTextW = width - textLeft - 24f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 31f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(trimTextToWidth(title.ifBlank { "Midnight Horizon" }, titlePaint, maxTextW), textLeft, 72f, titlePaint)

    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(205, 205, 218, 235)
        textSize = 23f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    canvas.drawText(trimTextToWidth(artist.ifBlank { "Spatial Audio" }, artistPaint, maxTextW), textLeft, 108f, artistPaint)

    // Sleek glowing progress bar at bottom right
    val barTop = 134f
    val barBottom = 144f
    val barTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(75, 255, 255, 255)
    }
    canvas.drawRoundRect(RectF(textLeft, barTop, width - 26f, barBottom), 5f, 5f, barTrack)

    val (parsedFrac, leftTime, rightTime) = parseElapsedProgress(elapsed)
    val frac = parsedFrac.coerceIn(0f, 1f)
    val barFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(accentHex)
    }
    if (frac > 0.002f) {
        canvas.drawRoundRect(RectF(textLeft, barTop, textLeft + (width - 26f - textLeft) * frac, barBottom), 5f, 5f, barFill)
    }

    val displayElapsed = when {
        elapsed.isNotBlank() -> elapsed
        leftTime.isNotBlank() && rightTime.isNotBlank() -> "$leftTime / $rightTime"
        else -> "00:00 / 00:00"
    }
    val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(195, 224, 236, 248)
        textSize = 16f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }
    canvas.drawText(displayElapsed, textLeft, 165f, timePaint)

    return bitmap
}

/**
 * Circular feathered cyan-violet-magenta aurora halo ring for AURORA_SOUNDWAVE_RIBBON.
 */
internal fun createAuroraRingGlowBitmap(size: Int = 512): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val maxR = size * 0.5f

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx, cy, maxR,
            intArrayOf(
                AndroidColor.argb(0, 0, 240, 255),
                AndroidColor.argb(0, 0, 240, 255),
                AndroidColor.argb(175, 160, 220, 255),
                AndroidColor.argb(215, 255, 255, 255),
                AndroidColor.argb(120, 180, 120, 255),
                AndroidColor.argb(0, 236, 72, 153),
            ),
            floatArrayOf(0.0f, 0.50f, 0.64f, 0.74f, 0.85f, 1.0f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(cx, cy, maxR, ringPaint)

    val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP)
        shader = SweepGradient(
            cx, cy,
            intArrayOf(
                AndroidColor.argb(200, 236, 72, 153),
                AndroidColor.argb(200, 168, 85, 247),
                AndroidColor.argb(200, 0, 240, 255),
                AndroidColor.argb(200, 168, 85, 247),
                AndroidColor.argb(200, 236, 72, 153),
            ),
            null,
        )
    }
    canvas.drawCircle(cx, cy, maxR, tintPaint)
    return bitmap
}

/**
 * Circular golden-amber solar corona glow halo for SOLAR_ECLIPSE_AURA.
 */
internal fun createSolarCoronaHaloBitmap(size: Int = 512): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val maxR = size * 0.5f

    val coronaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx, cy, maxR,
            intArrayOf(
                AndroidColor.argb(0, 255, 209, 102),
                AndroidColor.argb(40, 255, 220, 130),
                AndroidColor.argb(220, 255, 209, 102),
                AndroidColor.argb(145, 255, 140, 66),
                AndroidColor.argb(55, 255, 94, 91),
                AndroidColor.argb(0, 255, 94, 91),
            ),
            floatArrayOf(0.0f, 0.36f, 0.54f, 0.68f, 0.84f, 1.0f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(cx, cy, maxR, coronaPaint)
    return bitmap
}

/**
 * Circular holographic projection dial with fine radial ticks for HOLO_EQUALIZER_STAGE.
 */
internal fun createHoloProjectionDialBitmap(size: Int = 512): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val maxR = size * 0.5f

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx, cy, maxR,
            intArrayOf(
                AndroidColor.argb(12, 56, 189, 248),
                AndroidColor.argb(30, 56, 189, 248),
                AndroidColor.argb(175, 125, 225, 255),
                AndroidColor.argb(85, 56, 189, 248),
                AndroidColor.argb(0, 56, 189, 248),
            ),
            floatArrayOf(0.0f, 0.62f, 0.78f, 0.88f, 1.0f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(cx, cy, maxR, glowPaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(220, 165, 243, 252)
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    canvas.drawCircle(cx, cy, maxR * 0.79f, ringPaint)

    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(190, 125, 225, 255)
        strokeWidth = 2.5f
    }
    for (i in 0 until 72) {
        val a = i * (2.0 * Math.PI / 72.0)
        val r0 = maxR * 0.67f
        val r1 = maxR * (if (i % 6 == 0) 0.76f else 0.73f)
        canvas.drawLine(
            cx + (cos(a) * r0).toFloat(),
            cy + (sin(a) * r0).toFloat(),
            cx + (cos(a) * r1).toFloat(),
            cy + (sin(a) * r1).toFloat(),
            tickPaint,
        )
    }
    return bitmap
}

/**
 * 4. Aurora Soundwave Ribbon (极光声波流体星环 · Ribbon):
 * - Floating rounded-square crystal album core
 * - 108-bar 360° undulating sine-wave spectrum ribbon (Cyan -> Violet -> Magenta)
 * - Feathered circular aurora halo underneath + floating song pill & cyan lyrics
 */
private fun buildAuroraSoundwaveRibbonModel(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
    trackTitle: String,
    trackArtist: String,
    currentLyricText: String,
    nextLyricText: String,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(pitchDeg * 0.65f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("AuroraRibbonRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    // 1. Floating Rounded-Square Crystal Album Core (tap to play/pause, zero gaze reflection)
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(TransformComponent(Vector3(0f, 0.024f, -0.010f), EulerAngles(-4f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(platterPivot)

    val crystalMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4(0.84f, 0.94f, 1.0f, 0.24f))
        setRoughness(0.06f)
        setMetallic(0.15f)
    }
    val crystalFrame = ModelEntity(MeshResource.createBox(Vector3(0.068f, 0.068f, 0.005f), 0.008f), crystalMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.068f, 0.068f, 0.014f), enableHoverEffect = false)
    }
    platterPivot.addChild(crystalFrame)

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))
    platterPivot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.058f, 0.058f, 0.002f), 0.006f), coverMat).apply {
            setName("AuroraAlbumPlate")
            components.set(TransformComponent(Vector3(0f, 0f, 0.0022f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // 2. 108-bar 360° Undulating Aurora Wave Ribbon (Cyan #00F0FF -> Violet #A855F7 -> Magenta #EC4899)
    val barCount = 108
    val spectrumBars = mutableListOf<Entity>()
    val spectrumMats = mutableListOf<PhysicallyBasedMaterial>()
    val spectrumAngles = mutableListOf<Float>()
    val barMesh = MeshResource.createCylinder(0.010f, 0.00095f)
    val barGradTex = TextureResource.create(createSpectrumBarGradientBitmap())
    val ringRadius = 0.078f
    for (i in 0 until barCount) {
        val angleRad = (i / barCount.toDouble()) * 2.0 * Math.PI
        val rx = (cos(angleRad) * ringRadius).toFloat()
        val rz = (sin(angleRad) * ringRadius).toFloat() - 0.010f
        val t = (0.5f + 0.5f * cos(angleRad).toFloat()).coerceIn(0f, 1f)
        val (rCol, gCol, bCol) = if (t < 0.5f) {
            val u = t * 2f
            Triple(0.00f * (1f - u) + 0.66f * u, 0.94f * (1f - u) + 0.33f * u, 1.00f * (1f - u) + 0.97f * u)
        } else {
            val u = (t - 0.5f) * 2f
            Triple(0.66f * (1f - u) + 0.93f * u, 0.33f * (1f - u) + 0.28f * u, 0.97f * (1f - u) + 0.60f * u)
        }
        val barColor = Color4(rCol, gCol, bCol, 1f)
        val barMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(barColor)
            setBaseColorTexture(barGradTex)
            setEmissiveColor(Color4(rCol * 0.95f, gCol * 0.95f, bCol * 0.95f, 1f))
            setRoughness(0.20f)
        }
        val bar = ModelEntity(barMesh, barMat).apply {
            setName("AuroraWaveBar_$i")
            components.set(TransformComponent(Vector3(rx, 0.004f, rz), EulerAngles(0f, 0f, 0f), Vector3(1f, 0.6f, 1f)))
        }
        deckRoot.addChild(bar)
        spectrumBars.add(bar)
        spectrumMats.add(barMat)
        spectrumAngles.add(angleRad.toFloat())
    }

    // 3. Bottom Feathered Circular Aurora Halo Disc
    val auraMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4.WHITE)
        setBaseColorTexture(TextureResource.create(createAuroraRingGlowBitmap()))
        setEmissiveColor(Color4(0.45f, 0.65f, 1.0f, 0.32f))
        setRoughness(0.95f)
    }
    val auraDisc = ModelEntity(MeshResource.createCylinder(0.0004f, 0.082f), auraMat).apply {
        setName("AuroraBottomHalo")
        components.set(TransformComponent(Vector3(0f, -0.032f, -0.010f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(auraDisc)

    // 4. Top-Left Frosted Song Pill & Top-Right Cyan Floating Lyrics
    val infoCardMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createFloatingInfoCardBitmap(coverBitmap, trackTitle, trackArtist)),
        BlendingMode.TRANSPARENT,
    )
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.098f, 0.034f, 0.0015f), 0.001f), infoCardMat).apply {
            setName("AuroraSongInfoCard")
            components.set(TransformComponent(Vector3(-0.072f, 0.068f, -0.018f), EulerAngles(-4f, 10f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    val floatingLyricMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createCyanFloatingLyricBitmap(currentLyricText, nextLyricText, isPlaying, 0f)),
        BlendingMode.TRANSPARENT,
    )
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.126f, 0.056f, 0.001f), 0f), floatingLyricMat).apply {
            setName("AuroraFloatingLyrics")
            components.set(TransformComponent(Vector3(0.066f, 0.068f, -0.018f), EulerAngles(-4f, -10f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.AURORA_SOUNDWAVE_RIBBON,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = crystalFrame,
        coverLabelMaterial = coverMat,
        spectrumBarEntities = spectrumBars,
        spectrumBarMaterials = spectrumMats,
        spectrumBarAngles = spectrumAngles,
        auraDiscEntity = auraDisc,
        infoCardMaterial = infoCardMat,
        floatingLyricMaterial = floatingLyricMat,
    )
}

/**
 * 5. Solar Eclipse Corona Aura (悬浮日冕放射音场 · Eclipse):
 * - Upright obsidian solar-eclipse core with circular album artwork & warm-gold corona halo
 * - 84-bar 360° radial sunburst spectrum pulsing outward
 * - Dual counter-tilted golden orbital rings + borderless warm-gold lyrics & media badge
 */
private fun buildSolarEclipseAuraModel(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
    trackTitle: String,
    trackArtist: String,
    trackElapsed: String,
    currentLyricText: String,
    nextLyricText: String,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(pitchDeg * 0.45f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("SolarEclipseRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    val coreCenter = Vector3(-0.042f, 0.012f, -0.008f)

    // 1. Upright Obsidian Solar Eclipse Core + Circular Album Artwork + Crisp 3D Golden Eclipse Rings
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(TransformComponent(coreCenter, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(platterPivot)

    val obsidianMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#0A0C12"))
        setMetallic(0.65f)
        setRoughness(0.18f)
    }
    val eclipseDisc = ModelEntity(createSmoothDiscMesh(0.0035f, 0.044f, 96), obsidianMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.088f, 0.088f, 0.014f), enableHoverEffect = false)
    }
    platterPivot.addChild(eclipseDisc)

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))
    platterPivot.addChild(
        ModelEntity(createSmoothDiscMesh(0.0018f, 0.034f, 96), coverMat).apply {
            setName("SolarCoverDisc")
            components.set(TransformComponent(Vector3(0f, 0f, 0.0016f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // Crisp 3D glowing golden eclipse rim toruses (replaces opaque-looking translucent halo disc)
    val innerRimMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#FFF3C4"))
        setEmissiveColor(Color4.fromSRGBHex("#FFD166"))
        setMetallic(0.6f)
        setRoughness(0.15f)
    }
    platterPivot.addChild(
        ModelEntity(createThinTorus(0.0355f, 0.0010f), innerRimMat).apply {
            setName("SolarEclipseInnerRim")
            components.set(TransformComponent(Vector3(0f, 0f, 0.0020f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    val outerRimMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#FF9E44"))
        setEmissiveColor(Color4.fromSRGBHex("#FF8C42"))
        setMetallic(0.65f)
        setRoughness(0.18f)
    }
    platterPivot.addChild(
        ModelEntity(createThinTorus(0.0445f, 0.0008f), outerRimMat).apply {
            setName("SolarEclipseOuterRim")
            components.set(TransformComponent(Vector3(0f, 0f, 0.0014f), EulerAngles(90f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    // 2. 72-bar 360° Radial Outward Sunburst Spectrum (Gold #FFD166 -> Amber #FF8C42 -> Coral #FF5E5B)
    val barCount = 72
    val spectrumBars = mutableListOf<Entity>()
    val spectrumMats = mutableListOf<PhysicallyBasedMaterial>()
    val spectrumAngles = mutableListOf<Float>()
    val barMesh = MeshResource.createCylinder(0.010f, 0.0009f)
    val barGradTex = TextureResource.create(createSpectrumBarGradientBitmap())
    val rStart = 0.050f
    for (i in 0 until barCount) {
        val angleRad = (i / barCount.toDouble()) * 2.0 * Math.PI
        val angleDeg = Math.toDegrees(angleRad).toFloat()
        val rx = coreCenter.x + (cos(angleRad) * rStart).toFloat()
        val ry = coreCenter.y + (sin(angleRad) * rStart).toFloat()
        val t = (0.5f + 0.5f * cos(angleRad).toFloat()).coerceIn(0f, 1f)
        val (rCol, gCol, bCol) = if (t < 0.5f) {
            val u = t * 2f
            Triple(1.0f, 0.85f * (1f - u) + 0.55f * u, 0.42f * (1f - u) + 0.26f * u)
        } else {
            val u = (t - 0.5f) * 2f
            Triple(1.0f, 0.55f * (1f - u) + 0.36f * u, 0.26f * (1f - u) + 0.35f * u)
        }
        val barColor = Color4(rCol, gCol, bCol, 1f)
        val barMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(barColor)
            setBaseColorTexture(barGradTex)
            setEmissiveColor(Color4(rCol * 0.95f, gCol * 0.95f, bCol * 0.95f, 1f))
            setRoughness(0.22f)
        }
        // Cylinder local +Y rotated by (angleDeg - 90) around Z points radially outward along (cos, sin, 0)
        val bar = ModelEntity(barMesh, barMat).apply {
            setName("SolarSunburstBar_$i")
            components.set(TransformComponent(Vector3(rx, ry, coreCenter.z), EulerAngles(0f, 0f, angleDeg - 90f), Vector3(1f, 0.6f, 1f)))
        }
        deckRoot.addChild(bar)
        spectrumBars.add(bar)
        spectrumMats.add(barMat)
        spectrumAngles.add(angleRad.toFloat())
    }

    // 3. Dual Tilted Golden Orbital Light Rings
    val orbitMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#FFE082"))
        setEmissiveColor(Color4.fromSRGBHex("#FFB84D"))
        setMetallic(0.85f)
        setRoughness(0.15f)
    }
    val orbitRing1 = ModelEntity(createThinTorus(0.066f, 0.00055f), orbitMat).apply {
        setName("SolarOrbitRing1")
        components.set(TransformComponent(coreCenter, EulerAngles(24f, 0f, 16f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(orbitRing1)

    val orbitRing2 = ModelEntity(createThinTorus(0.072f, 0.00050f), orbitMat).apply {
        setName("SolarOrbitRing2")
        components.set(TransformComponent(coreCenter, EulerAngles(-22f, 0f, -18f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(orbitRing2)

    // 4. Upper-Right Warm-Gold Lyrics & Right-Side Frosted Media Card (clean separation, no emissive fog)
    val floatingLyricMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createFloatingLyricBitmap(currentLyricText, nextLyricText, isPlaying, 0f)),
        BlendingMode.TRANSPARENT,
    )
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.118f, 0.052f, 0.001f), 0f), floatingLyricMat).apply {
            setName("SolarFloatingLyrics")
            components.set(TransformComponent(Vector3(0.086f, 0.058f, -0.008f), EulerAngles(-3f, -10f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    val infoCardMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createHoloMediaCardBitmap(coverBitmap, trackTitle, trackArtist, trackElapsed, isPlaying, "#FFD166")),
        BlendingMode.TRANSPARENT,
    )
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.094f, 0.034f, 0.0015f), 0.001f), infoCardMat).apply {
            setName("SolarMediaCard")
            components.set(TransformComponent(Vector3(0.088f, -0.004f, -0.004f), EulerAngles(-3f, -10f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.SOLAR_ECLIPSE_AURA,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = eclipseDisc,
        coverLabelMaterial = coverMat,
        spectrumBarEntities = spectrumBars,
        spectrumBarMaterials = spectrumMats,
        spectrumBarAngles = spectrumAngles,
        auraDiscEntity = null,
        orbitalRing1Entity = orbitRing1,
        orbitalRing2Entity = orbitRing2,
        infoCardMaterial = infoCardMat,
        floatingLyricMaterial = floatingLyricMat,
    )
}

/**
 * 6. Holo Equalizer Stage (环抱式全息音浪舞台 · Stage):
 * - 150° curved panoramic wall of 48 translucent glowing equalizer pillars (Emerald -> Sky Blue -> Indigo)
 * - Bottom rotating cyan holographic projection dial
 * - Center foreground floating frosted-glass media card + upper-right cyan-white glowing lyrics
 */
private fun buildHoloEqualizerStageModel(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
    trackTitle: String,
    trackArtist: String,
    trackElapsed: String,
    currentLyricText: String,
    nextLyricText: String,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(pitchDeg * 0.55f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("HoloStageRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    // 1. Bottom Rotating Cyan Holographic Projection Dial
    val dialMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4.WHITE)
        setBaseColorTexture(TextureResource.create(createHoloProjectionDialBitmap()))
        setEmissiveColor(Color4(0.22f, 0.78f, 1.0f, 0.30f))
        setRoughness(0.90f)
    }
    val dialDisc = ModelEntity(MeshResource.createCylinder(0.0005f, 0.072f), dialMat).apply {
        setName("HoloProjectionDial")
        components.set(TransformComponent(Vector3(0f, -0.036f, 0.004f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(dialDisc)

    // 2. 48-bar 150° Curved Panoramic 3D Equalizer Wall (Emerald #34D399 -> Sky #38BDF8 -> Indigo #818CF8)
    val barCount = 48
    val spectrumBars = mutableListOf<Entity>()
    val spectrumMats = mutableListOf<PhysicallyBasedMaterial>()
    val spectrumAngles = mutableListOf<Float>()
    val barMesh = MeshResource.createCylinder(0.018f, 0.0018f)
    val barGradTex = TextureResource.create(createSpectrumBarGradientBitmap())
    val arcRadius = 0.096f
    val arcCenterZ = 0.044f
    for (i in 0 until barCount) {
        val frac = i.toFloat() / (barCount - 1)
        val angleDeg = -165.0 + frac * 150.0  // sweeps back arc behind the foreground card
        val angleRad = Math.toRadians(angleDeg)
        val rx = (cos(angleRad) * arcRadius).toFloat()
        val rz = arcCenterZ + (sin(angleRad) * arcRadius).toFloat()
        val (rCol, gCol, bCol) = if (frac < 0.5f) {
            val u = frac * 2f
            Triple(0.20f * (1f - u) + 0.22f * u, 0.83f * (1f - u) + 0.74f * u, 0.60f * (1f - u) + 0.97f * u)
        } else {
            val u = (frac - 0.5f) * 2f
            Triple(0.22f * (1f - u) + 0.51f * u, 0.74f * (1f - u) + 0.55f * u, 0.97f * (1f - u) + 0.97f * u)
        }
        val barColor = Color4(rCol, gCol, bCol, 0.82f)
        val barMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColor(barColor)
            setBaseColorTexture(barGradTex)
            setEmissiveColor(Color4(rCol * 0.90f, gCol * 0.90f, bCol * 0.90f, 0.75f))
            setRoughness(0.15f)
        }
        val bar = ModelEntity(barMesh, barMat).apply {
            setName("HoloStageBar_$i")
            components.set(TransformComponent(Vector3(rx, -0.018f, rz), EulerAngles(0f, 0f, 0f), Vector3(1f, 0.8f, 1f)))
        }
        deckRoot.addChild(bar)
        spectrumBars.add(bar)
        spectrumMats.add(barMat)
        spectrumAngles.add(frac)
    }

    // 3. Center Foreground Floating Frosted-Glass Media Card (tap to play/pause, zero gaze reflection)
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(TransformComponent(Vector3(0f, -0.002f, 0.028f), EulerAngles(-5f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(platterPivot)

    val infoCardMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createHoloMediaCardBitmap(coverBitmap, trackTitle, trackArtist, trackElapsed, isPlaying, "#38BDF8")),
        BlendingMode.TRANSPARENT,
    )
    val mediaCard = ModelEntity(MeshResource.createBox(Vector3(0.098f, 0.036f, 0.002f), 0.001f), infoCardMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.098f, 0.036f, 0.014f), enableHoverEffect = false)
    }
    platterPivot.addChild(mediaCard)

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))

    // 4. Upper-Right Borderless Cyan-White Glowing Lyrics
    val floatingLyricMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createCyanFloatingLyricBitmap(currentLyricText, nextLyricText, isPlaying, 0f)),
        BlendingMode.TRANSPARENT,
    )
    deckRoot.addChild(
        ModelEntity(MeshResource.createBox(Vector3(0.132f, 0.058f, 0.001f), 0f), floatingLyricMat).apply {
            setName("HoloStageLyrics")
            components.set(TransformComponent(Vector3(0.050f, 0.066f, -0.012f), EulerAngles(-3f, -8f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.HOLO_EQUALIZER_STAGE,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = mediaCard,
        coverLabelMaterial = coverMat,
        spectrumBarEntities = spectrumBars,
        spectrumBarMaterials = spectrumMats,
        spectrumBarAngles = spectrumAngles,
        auraDiscEntity = dialDisc,
        infoCardMaterial = infoCardMat,
        floatingLyricMaterial = floatingLyricMat,
    )
}


private fun createVerticalQuadMesh(width: Float, height: Float): MeshResource {
    return runCatching {
        val hw = width * 0.5f
        val hh = height * 0.5f
        val positions = listOf(
            Vector3(-hw, -hh, 0f),
            Vector3(hw, -hh, 0f),
            Vector3(hw, hh, 0f),
            Vector3(-hw, hh, 0f),
        )
        val indices = listOf(0, 1, 2, 0, 2, 3)
        val normals = List(4) { Vector3(0f, 0f, 1f) }
        // Inset UVs by ~2-4 texels so default REPEAT sampling never bleeds across top/bottom/side edges
        val uv0 = listOf(
            Vector2(0.008f, 0.015f),
            Vector2(0.992f, 0.015f),
            Vector2(0.992f, 0.985f),
            Vector2(0.008f, 0.985f),
        )
        MeshResource.createWithMeshModel(
            MeshModel(
                positions = positions,
                triangleIndices = indices,
                normals = normals,
                uv0 = uv0,
            ),
            BoundingBox(Vector3.ZERO, Vector3(hw, hh, 0.001f)),
            "SeismicQuad",
        )
    }.getOrElse {
        MeshResource.createPlane(width, height, 0f)
    }
}

private fun createAcousticWaveformBitmap(
    archetype: Int,
    scaleTier: Int,
    variant: Int,
    size: Int = 256,
): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val baselineY = size * 0.86f

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#CCFFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = 10.5f
        strokeJoin = Paint.Join.MITER
        strokeCap = Paint.Cap.BUTT
    }
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#FFFFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = 5.2f
        strokeJoin = Paint.Join.MITER
        strokeCap = Paint.Cap.BUTT
    }

    if (archetype == 0) {
        canvas.drawLine(0f, baselineY, size.toFloat(), baselineY, glowPaint)
        canvas.drawLine(0f, baselineY, size.toFloat(), baselineY, corePaint)
        return bitmap
    }

    val scaleFracs = floatArrayOf(0.36f, 0.68f, 1.00f)
    val scaleFrac = scaleFracs[scaleTier.coerceIn(0, 2)]
    val maxUp = (baselineY - 14f) * scaleFrac
    val maxDown = (size - baselineY - 14f) * scaleFrac
    val seed = archetype * 31.7f + scaleTier * 11.3f + variant * 53.1f

    val path = android.graphics.Path()
    path.moveTo(0f, baselineY)

    when (archetype) {
        1 -> {
            // LOW_RIPPLE: 26 tiny low-altitude irregular micro-oscillations hugging baseline
            val pts = 26
            for (j in 1 until pts - 1) {
                val fracX = j.toFloat() / (pts - 1).toFloat()
                val x = fracX * size
                val h = kotlin.math.abs(sin(j * 1.93 + seed)).toFloat()
                val h2 = kotlin.math.abs(sin(j * 3.41 - seed * 0.7)).toFloat()
                val amp = 0.05f + (h * 0.65f + h2 * 0.35f) * 0.19f
                val y = if (j % 2 == 1) baselineY - amp * maxUp else baselineY + (amp * 0.25f * maxDown)
                path.lineTo(x, y)
            }
        }
        2 -> {
            // SINGLE_NEEDLE: calm baseline with 1-2 razor-sharp towering transient needles
            val pts = 22
            for (j in 1 until pts - 1) {
                val fracX = j.toFloat() / (pts - 1).toFloat()
                val x = fracX * size
                val env = when (variant % 3) {
                    0 -> {
                        val d = kotlin.math.abs(fracX - 0.30f)
                        if (d < 0.10f) (1f - d / 0.10f) else 0f
                    }
                    1 -> {
                        val d = kotlin.math.abs(fracX - 0.70f)
                        if (d < 0.10f) (1f - d / 0.10f) else 0f
                    }
                    else -> {
                        val d1 = kotlin.math.abs(fracX - 0.34f)
                        val d2 = kotlin.math.abs(fracX - 0.66f)
                        maxOf(if (d1 < 0.08f) 1f - d1 / 0.08f else 0f, if (d2 < 0.08f) 1f - d2 / 0.08f else 0f)
                    }
                }
                val micro = kotlin.math.abs(sin(j * 2.1 + seed)).toFloat() * 0.05f
                val y = if (env > 0.05f && j % 2 == 1) {
                    baselineY - (0.75f + 0.25f * env) * env * maxUp
                } else if (env > 0.25f && variant % 3 == 2 && j % 2 == 0) {
                    baselineY + 0.38f * maxDown
                } else {
                    baselineY - micro * maxUp
                }
                path.lineTo(x, y)
            }
        }
        3 -> {
            // BASS_MOUNTAIN: bold asymmetric alpine ridges (2-3 wide jagged sloped peaks)
            val pts = 15
            for (j in 1 until pts - 1) {
                val fracX = j.toFloat() / (pts - 1).toFloat()
                val x = fracX * size
                val profile = when (variant % 3) {
                    0 -> maxOf(
                        kotlin.math.exp(-((fracX - 0.28) * (fracX - 0.28)) / 0.020).toFloat() * 0.96f,
                        kotlin.math.exp(-((fracX - 0.68) * (fracX - 0.68)) / 0.025).toFloat() * 0.62f,
                    )
                    1 -> maxOf(
                        kotlin.math.exp(-((fracX - 0.34) * (fracX - 0.34)) / 0.022).toFloat() * 0.56f,
                        kotlin.math.exp(-((fracX - 0.72) * (fracX - 0.72)) / 0.020).toFloat() * 0.98f,
                    )
                    else -> maxOf(
                        kotlin.math.exp(-((fracX - 0.22) * (fracX - 0.22)) / 0.012).toFloat() * 0.64f,
                        kotlin.math.exp(-((fracX - 0.50) * (fracX - 0.50)) / 0.014).toFloat() * 0.95f,
                        kotlin.math.exp(-((fracX - 0.78) * (fracX - 0.78)) / 0.012).toFloat() * 0.72f,
                    )
                }
                val crag = 0.55f + 0.45f * kotlin.math.abs(sin(j * 1.65 + seed)).toFloat()
                val valleyDip = if (j % 3 == 0) 0.42f else 1.0f
                val y = baselineY - (profile * crag * valleyDip).coerceIn(0.03f, 1.0f) * maxUp
                path.lineTo(x, y)
            }
        }
        4 -> {
            // HIGH_SEISMOGRAPH: ultra-dense 38-point frantic seismograph tremor spikes
            val pts = 38
            for (j in 1 until pts - 1) {
                val fracX = j.toFloat() / (pts - 1).toFloat()
                val x = fracX * size
                val clusterEnv = when (variant % 3) {
                    0 -> (0.20f + 0.80f * fracX) * sin(fracX * Math.PI).toFloat()
                    1 -> (1.00f - 0.75f * fracX) * sin(fracX * Math.PI).toFloat()
                    else -> kotlin.math.abs(sin(fracX * Math.PI * 2.0)).toFloat()
                }
                val h = kotlin.math.abs(sin(j * 2.37 + seed)).toFloat()
                val spike = 0.25f + 0.75f * h * h
                val y = if (j % 2 == 1) {
                    baselineY - (spike * (0.30f + 0.70f * clusterEnv)) * maxUp
                } else {
                    baselineY + (0.15f + 0.55f * h) * clusterEnv * maxDown * 0.55f
                }
                path.lineTo(x, y)
            }
        }
        else -> {
            // CLIMAX_STORM: full-intensity chaotic lightning spikes + downward seismic kicks
            val pts = 32
            for (j in 1 until pts - 1) {
                val fracX = j.toFloat() / (pts - 1).toFloat()
                val x = fracX * size
                val edge = sin(fracX * Math.PI).toFloat().coerceAtLeast(0.25f)
                val h1 = kotlin.math.abs(sin(j * 1.83 + seed)).toFloat()
                val h2 = kotlin.math.abs(cos(j * 3.17 - seed * 0.5)).toFloat()
                val intensity = (0.45f + 0.55f * (h1 * 0.6f + h2 * 0.4f)) * edge
                val y = if (j % 2 == 1) {
                    baselineY - (0.65f + 0.35f * h1) * intensity * maxUp
                } else {
                    baselineY + (0.45f + 0.55f * h2) * intensity * maxDown
                }
                path.lineTo(x, y)
            }
        }
    }

    path.lineTo(size.toFloat(), baselineY)
    canvas.drawPath(path, glowPaint)
    canvas.drawPath(path, corePaint)
    return bitmap
}

/**
 * 7. Minimalist 5-Layer Concentric Wireframe Waveform Visualizer (极简白线五环波纹 · Pulse):
 * - No physical center object (invisible tap collider inside Ring 1 toggles play/pause, zero gaze highlight)
 * - Ring 1 (r=0.032m, originY=-0.024m): continuously visible hairline + 48 short vertical white needles (NOT radar-swept)
 * - Rings 2–5 (r=0.052m..0.112m, staggered heights): 64 progressive-unroll acoustic ribbon panels per ring (46-texture pool)
 * - All 4 slanted sweep lasers share single bottom origin (0, originY, 0), maintain exact 90° separation, lock to 0-lag leading edge
 * - Each outer ring keeps 3/4 of a circle (48 / 64 panels) fading smoothly to transparent at the 3/4 tail
 */
private fun buildWaveformParticleRingModel(
    coverBitmap: Bitmap,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
): MultiModelSceneHandles {
    val elevatedPitch = (pitchDeg * 1.35f).coerceIn(18f, 28f)
    val root = Entity().apply {
        setName("SpatialPlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(elevatedPitch, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("WaveformParticleRingRoot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    val originY = -0.024f

    // Invisible center tap target (no visible center object, zero gaze highlight)
    val platterPivot = Entity().apply {
        setName("PlatterPivot")
        components.set(TransformComponent(Vector3(0f, originY, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    deckRoot.addChild(platterPivot)

    val centerHitDisc = Entity().apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        enableSpatialInteraction(Vector3(0.064f, 0.018f, 0.064f), enableHoverEffect = false)
    }
    platterPivot.addChild(centerHitDisc)

    // Pure unlit white material for continuous needles & slanted radar beams (no IBL darkening or glare)
    val brightWhiteMat = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.WHITE)
        setApplyToneMapping(false)
    }

    // 1. Ring 1 (Innermost, r=0.032m, y=originY): continuously visible hairline + 48 short vertical white needles
    val innerRadius = 0.032f
    deckRoot.addChild(
        ModelEntity(createThinTorus(innerRadius, 0.00016f), brightWhiteMat).apply {
            setName("WireframeInnerBaseline")
            components.set(TransformComponent(Vector3(0f, originY, 0f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        },
    )

    val needleCount = 48
    val needleEntities = mutableListOf<Entity>()
    val needleAngles = mutableListOf<Float>()
    val needleMesh = MeshResource.createCylinder(0.0045f, 0.00024f)
    for (i in 0 until needleCount) {
        val angleRad = (i / needleCount.toDouble()) * 2.0 * Math.PI
        val rx = (cos(angleRad) * innerRadius).toFloat()
        val rz = (sin(angleRad) * innerRadius).toFloat()
        val needle = ModelEntity(needleMesh, brightWhiteMat).apply {
            setName("WireframeInnerNeedle_$i")
            components.set(TransformComponent(Vector3(rx, originY + 0.002f, rz), EulerAngles(0f, 0f, 0f), Vector3(1f, 0.4f, 1f)))
        }
        deckRoot.addChild(needle)
        needleEntities.add(needle)
        needleAngles.add(angleRad.toFloat())
    }

    // Pre-bake 46 brand-new distinct acoustic morphology textures (UVs inset on quad prevent border bleed)
    val flatRibbonTex = TextureResource.create(createAcousticWaveformBitmap(archetype = 0, scaleTier = 0, variant = 0))
    val archetypeTextures = (1..5).map { arch ->
        (0..2).map { tier ->
            (0..2).map { variant ->
                TextureResource.create(createAcousticWaveformBitmap(archetype = arch, scaleTier = tier, variant = variant))
            }
        }
    }

    // 2. Outer 4 Radar-Swept Acoustic Ribbon Rings (Rings 2–5) at staggered center heights
    val outerRadii = listOf(0.052f, 0.072f, 0.092f, 0.112f)
    val outerBaseYs = listOf(-0.012f, 0.002f, 0.016f, 0.030f)
    val outerMaxPeakHeights = listOf(0.018f, 0.023f, 0.029f, 0.036f)
    val outerStartAngles = listOf(0f, 90f, 180f, 270f)
    val sharedSweepSpeedDegPerSec = 42f

    val panelCount = 64 // 4 rings x 64 = 256 lightweight single-quad panels with 0-lag unrolling
    val unitBeamMesh = MeshResource.createCylinder(1.0f, 0.00020f)
    val waveformRings = mutableListOf<WaveformRingHandle>()

    outerRadii.forEachIndexed { ringIdx, radius ->
        val ringBaseY = outerBaseYs[ringIdx]
        val maxPeakH = outerMaxPeakHeights[ringIdx]
        val startDeg = outerStartAngles[ringIdx]

        val panelHeight = maxPeakH / 0.85f
        val panelCenterY = ringBaseY + 0.36f * panelHeight
        val panelStartPositions = ArrayList<Vector3>(panelCount)
        val panelEndPositions = ArrayList<Vector3>(panelCount)
        val panelMidPositions = ArrayList<Vector3>(panelCount)

        for (i in 0 until panelCount) {
            val a0 = (i.toDouble() / panelCount) * 2.0 * Math.PI
            val a1 = ((i + 1).toDouble() / panelCount) * 2.0 * Math.PI
            val sPos = Vector3((radius * cos(a0)).toFloat(), panelCenterY, (radius * sin(a0)).toFloat())
            val ePos = Vector3((radius * cos(a1)).toFloat(), panelCenterY, (radius * sin(a1)).toFloat())
            val mPos = Vector3((sPos.x + ePos.x) * 0.5f, panelCenterY, (sPos.z + ePos.z) * 0.5f)
            panelStartPositions.add(sPos)
            panelEndPositions.add(ePos)
            panelMidPositions.add(mPos)
        }

        // Exact 1.000x chord prevents additive double-brightening seams between adjacent panels
        val chord = kotlin.math.hypot(
            (panelEndPositions[0].x - panelStartPositions[0].x).toDouble(),
            (panelEndPositions[0].z - panelStartPositions[0].z).toDouble(),
        ).toFloat()
        val panelMesh = createVerticalQuadMesh(chord, panelHeight)
        val panelEntities = mutableListOf<Entity>()
        val panelMaterials = mutableListOf<UnlitMaterial>()

        for (i in 0 until panelCount) {
            val phi = ((i + 0.5) / panelCount) * 2.0 * Math.PI
            val panelMat = UnlitMaterial.create(BlendingMode.ADD).apply {
                setBaseColor(Color4(0f, 0f, 0f, 0f))
                setBaseColorTexture(flatRibbonTex)
                setCullingMode(MaterialCullingMode.NONE)
                setOpacity(0f)
                setApplyToneMapping(false)
                setDepthWrite(false)
            }
            // Hidden initially until the slanted radar beam sweeps across this panel
            val panelEntity = ModelEntity(panelMesh, panelMat).apply {
                setName("WaveRing_${ringIdx + 2}_Panel_$i")
                components.set(
                    TransformComponent(
                        panelMidPositions[i],
                        EulerAngles(0f, -Math.toDegrees(phi).toFloat() + 90f, 0f),
                        Vector3(0f, 0f, 0f),
                    ),
                )
            }
            deckRoot.addChild(panelEntity)
            panelEntities.add(panelEntity)
            panelMaterials.add(panelMat)
        }

        // Single shared bottom origin (0, originY, 0): beam shoots diagonally up to (radius, ringBaseY, 0)
        val sweepPivot = Entity().apply {
            setName("WaveRing_${ringIdx + 2}_SweepPivot")
            components.set(TransformComponent(Vector3(0f, originY, 0f), EulerAngles(0f, -startDeg, 0f), Vector3(1f, 1f, 1f)))
        }
        deckRoot.addChild(sweepPivot)

        val dy0 = ringBaseY - originY
        val len0 = kotlin.math.hypot(radius.toDouble(), dy0.toDouble()).toFloat()
        val rollZ0 = -Math.toDegrees(kotlin.math.atan2(radius.toDouble(), dy0.toDouble())).toFloat()
        val sweepBeamEntity = ModelEntity(unitBeamMesh, brightWhiteMat).apply {
            setName("WaveRing_${ringIdx + 2}_SweepBeam")
            components.set(
                TransformComponent(
                    Vector3(radius * 0.5f, dy0 * 0.5f, 0f),
                    EulerAngles(0f, 0f, rollZ0),
                    Vector3(1f, len0, 1f),
                ),
            )
        }
        sweepPivot.addChild(sweepBeamEntity)

        waveformRings.add(
            WaveformRingHandle(
                radius = radius,
                originY = originY,
                baseY = ringBaseY,
                chordLength = chord,
                maxPeakHeight = maxPeakH,
                sweepSpeedDegPerSec = sharedSweepSpeedDegPerSec,
                startAngleDeg = startDeg,
                segmentEntities = panelEntities,
                segmentMaterials = panelMaterials,
                panelStartPositions = panelStartPositions,
                panelEndPositions = panelEndPositions,
                panelMidPositions = panelMidPositions,
                sweepPivotEntity = sweepPivot,
                sweepBeamEntity = sweepBeamEntity,
                flatRibbonTexture = flatRibbonTex,
                archetypeTextures = archetypeTextures,
            ),
        )
    }

    // 3. 24 Subtle Floating Luminous White Micro-Particles drifting above the waveform peaks
    val particleCount = 24
    val particles = mutableListOf<Entity>()
    val particleMesh = MeshResource.createBox(Vector3(0.0010f, 0.0010f, 0.0010f), 0.0005f)
    for (i in 0 until particleCount) {
        val angle = (i * 2.39996) // golden-angle distribution
        val r = 0.036f + ((i % 6) / 5.0f) * 0.072f
        val px = (cos(angle) * r).toFloat()
        val pz = (sin(angle) * r).toFloat()
        val pEntity = ModelEntity(particleMesh, brightWhiteMat).apply {
            setName("WireframeParticle_$i")
            components.set(TransformComponent(Vector3(px, originY + 0.014f + (i % 5) * 0.010f, pz), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        }
        deckRoot.addChild(pEntity)
        particles.add(pEntity)
    }

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.WAVEFORM_PARTICLE_RING,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = centerHitDisc,
        coverLabelMaterial = coverMat,
        spectrumBarEntities = needleEntities,
        spectrumBarAngles = needleAngles,
        waveformRings = waveformRings,
        floatingParticleEntities = particles,
        radarSpokePivotEntity = null,
    )
}

/**
 * Pastel iridescent opal-frosted RGB diffuser ring texture for VERTICAL_TRIPOD_VINYL.
 * Center (r < 0.76) is transparent so the vertical black vinyl sits cleanly inside.
 */
internal fun createOpalRgbHaloBitmap(size: Int = 512): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = size * 0.5f
    val cy = size * 0.5f
    val outerR = size * 0.495f
    val innerR = size * 0.382f
    val midR = (outerR + innerR) * 0.5f
    val ringW = outerR - innerR

    val sweepColors = intArrayOf(
        AndroidColor.parseColor("#FF4D8D"), // vibrant rose magenta
        AndroidColor.parseColor("#FF9F1C"), // warm sunset amber
        AndroidColor.parseColor("#00F5D4"), // luminous aqua mint
        AndroidColor.parseColor("#00BBF9"), // electric sky cyan
        AndroidColor.parseColor("#9B5DE5"), // aurora violet
        AndroidColor.parseColor("#F15BB5"), // neon orchid pink
        AndroidColor.parseColor("#FF4D8D"), // wrap seamlessly
    )
    val sweepPositions = floatArrayOf(0f, 0.17f, 0.34f, 0.52f, 0.70f, 0.86f, 1f)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = ringW
        shader = android.graphics.SweepGradient(cx, cy, sweepColors, sweepPositions)
    }
    canvas.drawCircle(cx, cy, midR, ringPaint)

    // Delicate translucent opal highlight so the frosted acrylic glow stays vivid & saturated
    val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = ringW * 0.36f
        color = AndroidColor.argb(38, 255, 255, 255)
    }
    canvas.drawCircle(cx, cy, midR, frostPaint)

    return bmp
}

/**
 * Flush 6 o'clock smoked-black red LED time window texture for VERTICAL_TRIPOD_VINYL.
 */
internal fun createVerticalTripodLedBitmap(
    elapsed: String,
    isPlaying: Boolean,
    width: Int = 256,
    height: Int = 80,
): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(AndroidColor.parseColor("#040508"))

    val displayTime = elapsed.substringBefore("/").trim().ifBlank { "00:00" }

    // High-contrast playing status indicator dot on left
    val dotGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isPlaying) AndroidColor.argb(140, 255, 59, 48) else AndroidColor.argb(40, 120, 40, 40)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(width * 0.13f, height * 0.52f, 10f, dotGlowPaint)
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isPlaying) AndroidColor.parseColor("#FF453A") else AndroidColor.parseColor("#6E2A2A")
        style = Paint.Style.FILL
    }
    canvas.drawCircle(width * 0.13f, height * 0.52f, 6.2f, dotPaint)

    // Crisp high-contrast LED clock digits (bold red stroke + luminous warm-white core)
    val outerStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#FF2D20")
        style = Paint.Style.STROKE
        strokeWidth = 5.5f
        textSize = 54f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#FFF0EE")
        style = Paint.Style.FILL
        textSize = 54f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val fm = textPaint.fontMetrics
    val baseline = height * 0.5f - (fm.ascent + fm.descent) * 0.5f
    canvas.drawText(displayTime, width * 0.57f, baseline, outerStrokePaint)
    canvas.drawText(displayTime, width * 0.57f, baseline, textPaint)

    return bmp
}

/**
 * 9. Nordic Vertical Tripod RGB-Halo Vinyl Speaker (立式三脚架炫彩黑胶 · Tripod):
 * - Ultra-thin 3mm razor-edged matte-black domed saucer acoustic drum + 3 tapered oak tripod legs (.glb)
 * - Rotating & bass-breathing pastel opal RGB diffuser ring
 * - Spinning 0.8mm vertical micro-grooved vinyl record + live circular album cover + ceramic spindle hub
 * - Articulated matte-black J-shaped tonearm (.glb) that swings onto/off the record with play/pause
 * - Flush 6 o'clock smoked-black red LED live clock display
 */
private fun buildVerticalTripodVinylModel(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
    trackElapsed: String,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("VerticalTripodVinylRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("VerticalTripodDeckRoot")
        components.set(TransformComponent(Vector3(0f, -0.110f, 0f), EulerAngles(pitchDeg, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    // 1. Load razor-thin saucer drum + 3 seamless oak tripod legs (.glb)
    val chassisEntity = runCatching { Entity.load("asset://vertical_tripod_vinyl_chassis.glb") }.getOrNull()
    if (chassisEntity != null) {
        chassisEntity.setName("VerticalTripodChassisGLB")
        chassisEntity.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
        deckRoot.addChild(chassisEntity)
    }

    // 2. Front-face local coordinate frame matching the -11.5° backward-tilted drum face
    val drumFacePivot = Entity().apply {
        setName("VerticalTripodDrumFacePivot")
        components.set(TransformComponent(Vector3(0f, 0.124f, 0f), EulerAngles(-11.5f, 0f, 0f), Vector3.ONE))
    }
    deckRoot.addChild(drumFacePivot)

    // 3. Rotating & Bass-Breathing Pastel Opal RGB Halo Ring
    val rgbHaloPivot = Entity().apply {
        setName("VerticalTripodRgbHaloPivot")
        components.set(TransformComponent(Vector3(0f, 0f, 0.0026f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
    }
    drumFacePivot.addChild(rgbHaloPivot)

    val opalRgbMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4.WHITE)
        setBaseColorTexture(TextureResource.create(createOpalRgbHaloBitmap()))
        setApplyToneMapping(false)
    }
    val opalRgbRingEntity = ModelEntity(createSmoothDiscMesh(0.0012f, 0.0618f, 96), opalRgbMat).apply {
        setName("VerticalTripodOpalRgbRing")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(90f, 0f, 0f), Vector3.ONE))
    }
    rgbHaloPivot.addChild(opalRgbRingEntity)

    // Subtle bass inner pulse ring tucked between vinyl edge & RGB ring
    val bassPulseMat = UnlitMaterial.create(BlendingMode.ADD).apply {
        setBaseColor(Color4(0.45f, 0.85f, 1.0f, 0.35f))
        setApplyToneMapping(false)
        setDepthWrite(false)
    }
    val bassPulseRing = ModelEntity(createSmoothDiscMesh(0.0005f, 0.0474f, 96), bassPulseMat).apply {
        setName("VerticalTripodBassPulse")
        components.set(TransformComponent(Vector3(0f, 0f, 0.0023f), EulerAngles(90f, 0f, 0f), Vector3.ONE))
    }
    drumFacePivot.addChild(bassPulseRing)

    // 4. Spinning Razor-Thin Vertical Vinyl Disc + Live Album Cover + Ceramic Spindle Hub
    val platterPivot = Entity().apply {
        setName("VerticalTripodPlatterPivot")
        components.set(TransformComponent(Vector3(0f, 0f, 0.0031f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
    }
    drumFacePivot.addChild(platterPivot)

    val vinylMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4.fromSRGBHex("#101216"))
        setBaseColorTexture(TextureResource.create(createVinylGroovesBitmap()))
        setMetallic(0.18f)
        setRoughness(0.20f)
    }
    val vinylDisc = ModelEntity(createSmoothDiscMesh(0.0008f, 0.0462f, 96), vinylMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(90f, 0f, 0f), Vector3.ONE))
        enableSpatialInteraction(Vector3(0.098f, 0.098f, 0.020f), enableHoverEffect = false)
    }
    platterPivot.addChild(vinylDisc)

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))
    val coverDisc = ModelEntity(createSmoothDiscMesh(0.0009f, 0.0253f, 96), coverMat).apply {
        setName("VerticalTripodAlbumCover")
        components.set(TransformComponent(Vector3(0f, 0f, 0.0003f), EulerAngles(90f, 0f, 0f), Vector3.ONE))
    }
    platterPivot.addChild(coverDisc)

    // 5. Articulated Matte-Black J-Shaped Tonearm (.glb) at upper-right
    val tonearmPivot = Entity().apply {
        setName("VerticalTripodTonearmPivot")
        components.set(
            TransformComponent(
                Vector3(0.044f, 0.043f, 0.0056f),
                EulerAngles(0f, 0f, if (isPlaying) 0f else 24f),
                Vector3.ONE,
            ),
        )
    }
    drumFacePivot.addChild(tonearmPivot)

    val tonearmGlb = runCatching { Entity.load("asset://vertical_tripod_vinyl_tonearm.glb") }.getOrNull()
    if (tonearmGlb != null) {
        tonearmGlb.setName("VerticalTripodTonearmGLB")
        tonearmGlb.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
        tonearmPivot.addChild(tonearmGlb)
    }

    // 6. Flush 6 O'Clock Red 7-Segment LED Time Display (UnlitMaterial keeps black glass jet-black & digits razor-sharp!)
    val ledMat = createBrightUnlitTextureMaterial(
        TextureResource.create(createVerticalTripodLedBitmap(trackElapsed, isPlaying)),
    )
    val ledEntity = ModelEntity(MeshResource.createBox(Vector3(0.0425f, 0.0132f, 0.0005f), 0.0002f), ledMat).apply {
        setName("VerticalTripodLedClock")
        components.set(TransformComponent(Vector3(0f, -0.074f, 0.0034f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
    }
    drumFacePivot.addChild(ledEntity)

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.VERTICAL_TRIPOD_VINYL,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = vinylDisc,
        coverLabelMaterial = coverMat,
        tonearmPivotEntity = tonearmPivot,
        ledScreenMaterial = ledMat,
        auraDiscEntity = rgbHaloPivot,
        orbitalRing1Entity = bassPulseRing,
    )
}

/**
 * 10. Signature Splash Sculpture Vinyl Player (声境金环雕像黑胶 · Sculpture):
 * - Uses dedicated split copies of the pure-3D Splash sculpture GLBs (leaving original splash GLBs untouched):
 *   sculpture_player_stage.glb + sculpture_player_disc.glb + 4 independently floating note/star GLBs
 * - Frames the live rotating circular album cover cleanly inside the golden MedallionRim (z = +0.0088f)
 * - Mounts 3 tactile brushed-gold & dark-titanium physical buttons (⏮ / ▶⏸ / ⏭) on the walnut pedestal front
 */
private fun buildSplashSculptureVinylModel(
    coverBitmap: Bitmap,
    isPlaying: Boolean,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("SplashSculpturePlayerRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("SplashSculptureDeckRoot")
        components.set(TransformComponent(Vector3(0f, 0f, 0f), EulerAngles(pitchDeg, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    // 1. Static sculpture stage (walnut/titanium pedestal + halftone sphere arc + champagne tonearm)
    val stageEntity = runCatching { Entity.load("asset://sculpture_player_stage.glb") }.getOrNull()
        ?: runCatching { Entity.load("asset://splash_vinyl_stage.glb") }.getOrNull()
    if (stageEntity != null) {
        stageEntity.setName("SculpturePlayerStageGLB")
        stageEntity.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
        deckRoot.addChild(stageEntity)
    }

    // 2. Four independently floating musical note & sparkle star entities
    val floatingNoteAssets = listOf(
        "SculptureFloatClef" to "asset://sculpture_player_clef.glb",
        "SculptureFloatRightNote" to "asset://sculpture_player_note_right.glb",
        "SculptureFloatStarsLeft" to "asset://sculpture_player_stars_left.glb",
        "SculptureFloatStarsRight" to "asset://sculpture_player_stars_right.glb",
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
            deckRoot.addChild(pivot)
            floatingNotes.add(pivot)
        }
    }

    // 3. Upright spinning vinyl disc (center double-note removed) + live circular album cover framed inside MedallionRim
    val platterPivot = Entity().apply {
        setName("SplashPlayerDiscPivot")
        components.set(TransformComponent(Vector3(0f, 0.006f, 0f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
    }
    deckRoot.addChild(platterPivot)

    val discEntity = runCatching { Entity.load("asset://sculpture_player_disc.glb") }.getOrNull()
        ?: runCatching { Entity.load("asset://splash_vinyl_disc.glb") }.getOrNull()
    if (discEntity != null) {
        discEntity.setName("SculpturePlayerDiscGLB")
        discEntity.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
        platterPivot.addChild(discEntity)
    }

    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))
    // Placed at z = +0.0088f (front) and -0.0072f (back), r = 0.0508f (~62% of 0.082f vinyl disc, matching other vinyl models!)
    val coverDiscFront = ModelEntity(createSmoothDiscMesh(0.0008f, 0.0508f, 96), coverMat).apply {
        setName("SplashPlayerAlbumCoverFront")
        components.set(TransformComponent(Vector3(0f, 0f, 0.0088f), EulerAngles(90f, 0f, 0f), Vector3.ONE))
    }
    platterPivot.addChild(coverDiscFront)

    val coverDiscBack = ModelEntity(createSmoothDiscMesh(0.0008f, 0.0508f, 96), coverMat).apply {
        setName("SplashPlayerAlbumCoverBack")
        components.set(TransformComponent(Vector3(0f, 0f, -0.0072f), EulerAngles(90f, 0f, 0f), Vector3.ONE))
    }
    platterPivot.addChild(coverDiscBack)

    // Invisible tap collider over the upright disc for tap-to-play/pause (no gaze highlight)
    val hitMat = PhysicallyBasedMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(Color4(1f, 1f, 1f, 0.001f))
    }
    val hitDisc = ModelEntity(MeshResource.createCylinder(0.008f, 0.082f), hitMat).apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3(0f, 0f, 0f), EulerAngles(90f, 0f, 0f), Vector3.ONE))
        enableSpatialInteraction(Vector3(0.165f, 0.165f, 0.030f), enableHoverEffect = false)
    }
    platterPivot.addChild(hitDisc)

    // 4. Three Tactile Physical Control Buttons on the Walnut/Titanium Pedestal Front (⏮ / ▶⏸ / ⏭)
    val btnY = -0.0845f
    val btnZ = 0.0365f
    val (prevCapMat, prevRimMat) = makeBtnMaterials("#F5C563", "#1A1E28", "⏮")
    val (playCapMat, playRimMat) = makeBtnMaterials("#F5C563", "#1A1E28", if (isPlaying) "⏸" else "▶")
    val (nextCapMat, nextRimMat) = makeBtnMaterials("#F5C563", "#1A1E28", "⏭")

    fun buildPedestalButton(
        name: String,
        x: Float,
        radius: Float,
        capMat: PhysicallyBasedMaterial,
        rimMat: PhysicallyBasedMaterial,
    ): Entity {
        val btnPivot = Entity().apply {
            setName(name)
            components.set(TransformComponent(Vector3(x, btnY, btnZ), EulerAngles(0f, 0f, 0f), Vector3.ONE))
            enableSpatialInteraction(Vector3(radius * 2.4f, radius * 2.4f, 0.014f))
        }
        val rim = ModelEntity(MeshResource.createCylinder(0.0022f, radius * 1.12f), rimMat).apply {
            components.set(TransformComponent(Vector3(0f, 0f, -0.0008f), EulerAngles(90f, 0f, 0f), Vector3.ONE))
        }
        val cap = ModelEntity(MeshResource.createCylinder(0.0024f, radius), capMat).apply {
            components.set(TransformComponent(Vector3(0f, 0f, 0.0005f), EulerAngles(90f, 0f, 0f), Vector3.ONE))
        }
        btnPivot.addChild(rim)
        btnPivot.addChild(cap)
        deckRoot.addChild(btnPivot)
        return btnPivot
    }

    val prevBtn = buildPedestalButton("Btn3DPrevious", -0.034f, 0.0072f, prevCapMat, prevRimMat)
    val playBtn = buildPedestalButton("Btn3DPlayPause", 0.000f, 0.0086f, playCapMat, playRimMat)
    val nextBtn = buildPedestalButton("Btn3DNext", +0.034f, 0.0072f, nextCapMat, nextRimMat)

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.SPLASH_SCULPTURE_VINYL,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = hitDisc,
        coverLabelMaterial = coverMat,
        prevBtnEntity = prevBtn,
        playPauseBtnEntity = playBtn,
        playPauseBtnMaterial = playCapMat,
        nextBtnEntity = nextBtn,
        btnNormalY = btnY,
        playNormalY = btnY,
        btnNormalZ = btnZ,
        playNormalZ = btnZ,
        pressAlongZ = true,
        floatingParticleEntities = floatingNotes,
    )
}

/**
 * Model 11: Antique Brass Gramophone (Low Poly Fab Asset + Spinning Vinyl Record & Live Cover Label)
 * - Chassis (carved mahogany cabinet, embossed scalloped brass horn, crank, tonearm): asset://gramophone_chassis.glb
 * - Spinning Vinyl Record: asset://gramophone_disc.glb centered at platter pivot (-0.0049, -0.0547, -0.0454)
 * - Live Album Cover Disc: flush on top of vinyl record (r = 0.0222m = 62% of 0.0359m record radius)
 */
private fun buildAntiqueGramophoneModel(
    coverBitmap: Bitmap,
    rootY: Float,
    rootZ: Float,
    pitchDeg: Float,
): MultiModelSceneHandles {
    val root = Entity().apply {
        setName("AntiqueGramophoneRoot")
        components.set(TransformComponent(Vector3(0f, rootY, rootZ), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    val deckRoot = Entity().apply {
        setName("AntiqueGramophoneDeck")
        components.set(TransformComponent(Vector3(0f, 0f, 0f), EulerAngles(pitchDeg, 0f, 0f), Vector3(1f, 1f, 1f)))
    }
    root.addChild(deckRoot)

    // Default orientation: rotated 45° to the left (-45° Y) for iconic 3/4 horn & crank showcase
    val gramophonePivot = Entity().apply {
        setName("AntiqueGramophoneYawPivot")
        components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, -45f, 0f), Vector3.ONE))
    }
    deckRoot.addChild(gramophonePivot)

    // 1. Static antique gramophone chassis (brass horn + baroque wooden cabinet + tonearm)
    val chassisEntity = runCatching { Entity.load("asset://gramophone_chassis.glb") }.getOrNull()
    if (chassisEntity != null) {
        chassisEntity.setName("GramophoneChassisGLB")
        chassisEntity.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
        gramophonePivot.addChild(chassisEntity)
    }

    // 2. Spinning horizontal vinyl record pivot (exact platter center from Blender export)
    val platterPivot = Entity().apply {
        setName("GramophonePlatterPivot")
        components.set(TransformComponent(Vector3(-0.0049f, -0.0547f, -0.0454f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
    }
    gramophonePivot.addChild(platterPivot)

    val discEntity = runCatching { Entity.load("asset://gramophone_disc.glb") }.getOrNull()
    if (discEntity != null) {
        discEntity.setName("GramophoneDiscGLB")
        discEntity.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
        platterPivot.addChild(discEntity)
    }

    // 3. Live circular album cover label flush on top of the spinning record (62% ratio matching other vinyls)
    val coverMat = createBrightUnlitTextureMaterial(TextureResource.create(coverBitmap))
    val coverDisc = ModelEntity(createSmoothDiscMesh(0.0006f, 0.0222f, 96), coverMat).apply {
        setName("GramophoneAlbumCover")
        components.set(TransformComponent(Vector3(0f, 0.0008f, 0f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
    }
    platterPivot.addChild(coverDisc)

    // 4. Articulated spinning side hand-crank (pivoted right at the brass shaft collar on the cabinet wall!)
    val crankPivot = Entity().apply {
        setName("GramophoneCrankPivot")
        components.set(TransformComponent(Vector3(0.0383f, -0.0748f, -0.0456f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
    }
    gramophonePivot.addChild(crankPivot)

    val crankEntity = runCatching { Entity.load("asset://gramophone_crank.glb") }.getOrNull()
    if (crankEntity != null) {
        crankEntity.setName("GramophoneCrankGLB")
        crankEntity.components.set(TransformComponent(Vector3.ZERO, EulerAngles(0f, 0f, 0f), Vector3.ONE))
        crankPivot.addChild(crankEntity)
    }

    // 5. Invisible pure-Entity tap collider (ZERO rendered mesh so no faint specular box ever appears!)
    val hitBody = Entity().apply {
        setName("VinylGrooves")
        components.set(TransformComponent(Vector3(0f, -0.02f, 0f), EulerAngles(0f, 0f, 0f), Vector3.ONE))
        enableSpatialInteraction(Vector3(0.16f, 0.20f, 0.18f), enableHoverEffect = false)
    }
    gramophonePivot.addChild(hitBody)

    return MultiModelSceneHandles(
        visualModel = PlayerVisualModel.ANTIQUE_GRAMOPHONE,
        rootEntity = root,
        vinylRootEntity = deckRoot,
        platterPivotEntity = platterPivot,
        vinylDiscEntity = hitBody,
        coverLabelMaterial = coverMat,
        tonearmPivotEntity = crankPivot,
    )
}
