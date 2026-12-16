package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.components

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.graphics.RegionIterator
import android.graphics.Typeface
import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Builds a true 3D extruded PBR mesh Entity for a lyric string using:
 * - Android Skia Region scanlines for 100% hole-safe & CJK self-intersection-safe front/back faces
 * - PathMeasure contour extrusion for smooth 3D metallic side walls
 */
internal object True3DLyricMeshBuilder {

    fun build3DLyricEntity(
        text: String,
        primaryColor: Color4,
        secondaryColor: Color4,
        targetHeightMeters: Float = 0.056f,
        maxWidthMeters: Float = 0.44f,
        extrudeDepthMeters: Float = 0.006f,
    ): Entity? {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return null

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 220f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val path = Path()
        paint.getTextPath(cleanText, 0, cleanText.length, 0f, 0f, path)

        val bounds = RectF()
        path.computeBounds(bounds, true)
        if (bounds.width() <= 0.5f || bounds.height() <= 0.5f) return null

        // Use constant font metrics (not per-string tight glyph bounds) so short lines or lines
        // without ascenders/descenders never inflate to a larger font size during playback.
        val fm = paint.fontMetrics
        val lineEmHeight = (fm.descent - fm.ascent).coerceAtLeast(paint.textSize)
        val scale = minOf(targetHeightMeters / lineEmHeight, maxWidthMeters / bounds.width())
        val cx = (bounds.left + bounds.right) * 0.5f
        val cy = (fm.ascent + fm.descent) * 0.5f
        val halfZ = extrudeDepthMeters * 0.5f

        fun toX(px: Float) = (px - cx) * scale
        fun toY(py: Float) = -(py - cy) * scale // Flip Android Y-down to 3D Y-up

        // 1. Rasterize exact glyph interior via RegionIterator (handles all CJK overlaps & holes)
        val clipRect = Rect(
            floor(bounds.left.toDouble()).toInt() - 2,
            floor(bounds.top.toDouble()).toInt() - 2,
            ceil(bounds.right.toDouble()).toInt() + 2,
            ceil(bounds.bottom.toDouble()).toInt() + 2,
        )
        val region = Region()
        region.setPath(path, Region(clipRect))

        val frontPos = ArrayList<Vector3>(2048)
        val frontNorm = ArrayList<Vector3>(2048)
        val frontIdx = ArrayList<Int>(3072)

        val bodyPos = ArrayList<Vector3>(4096)
        val bodyNorm = ArrayList<Vector3>(4096)
        val bodyIdx = ArrayList<Int>(6144)

        val iter = RegionIterator(region)
        val r = Rect()
        val nFront = Vector3(0f, 0f, 1f)
        val nBack = Vector3(0f, 0f, -1f)

        while (iter.next(r)) {
            val x0 = toX(r.left.toFloat())
            val x1 = toX(r.right.toFloat())
            val yTop = toY(r.top.toFloat())
            val yBot = toY(r.bottom.toFloat())

            // Front face quad (CCW facing +Z)
            val fb = frontPos.size
            frontPos.add(Vector3(x0, yBot, halfZ))
            frontPos.add(Vector3(x1, yBot, halfZ))
            frontPos.add(Vector3(x1, yTop, halfZ))
            frontPos.add(Vector3(x0, yTop, halfZ))
            repeat(4) { frontNorm.add(nFront) }
            frontIdx.add(fb); frontIdx.add(fb + 1); frontIdx.add(fb + 2)
            frontIdx.add(fb); frontIdx.add(fb + 2); frontIdx.add(fb + 3)

            // Back face quad (CCW facing -Z)
            val bb = bodyPos.size
            bodyPos.add(Vector3(x0, yBot, -halfZ))
            bodyPos.add(Vector3(x1, yBot, -halfZ))
            bodyPos.add(Vector3(x1, yTop, -halfZ))
            bodyPos.add(Vector3(x0, yTop, -halfZ))
            repeat(4) { bodyNorm.add(nBack) }
            bodyIdx.add(bb); bodyIdx.add(bb + 2); bodyIdx.add(bb + 1)
            bodyIdx.add(bb); bodyIdx.add(bb + 3); bodyIdx.add(bb + 2)
        }

        // 2. Smooth 3D extruded side walls from PathMeasure contours
        val pm = PathMeasure(path, false)
        val pos = FloatArray(2)
        do {
            val len = pm.length
            if (len < 1f) continue
            val steps = (len / 3.6f).toInt().coerceIn(12, 110)
            val contour = ArrayList<Pair<Float, Float>>(steps + 1)
            for (i in 0 until steps) {
                val dist = (i.toFloat() / steps) * len
                if (pm.getPosTan(dist, pos, null)) {
                    val vx = toX(pos[0])
                    val vy = toY(pos[1])
                    val last = contour.lastOrNull()
                    if (last == null || hypot(vx - last.first, vy - last.second) > 0.00015f) {
                        contour.add(vx to vy)
                    }
                }
            }
            if (contour.size < 3) continue

            for (i in contour.indices) {
                val (ax, ay) = contour[i]
                val (bx, by) = contour[(i + 1) % contour.size]
                val dx = bx - ax
                val dy = by - ay
                val edgeLen = hypot(dx, dy)
                if (edgeLen < 1e-5f) continue

                val nx = dy / edgeLen
                val ny = -dx / edgeLen
                val nOut = Vector3(nx, ny, 0f)
                val nIn = Vector3(-nx, -ny, 0f)

                // Front-facing side wall quad
                val s1 = bodyPos.size
                bodyPos.add(Vector3(ax, ay, -halfZ))
                bodyPos.add(Vector3(bx, by, -halfZ))
                bodyPos.add(Vector3(bx, by, halfZ))
                bodyPos.add(Vector3(ax, ay, halfZ))
                repeat(4) { bodyNorm.add(nOut) }
                bodyIdx.add(s1); bodyIdx.add(s1 + 1); bodyIdx.add(s1 + 2)
                bodyIdx.add(s1); bodyIdx.add(s1 + 2); bodyIdx.add(s1 + 3)

                // Reverse-wound side wall quad so both CW and CCW font contours render solidly
                val s2 = bodyPos.size
                bodyPos.add(Vector3(ax, ay, -halfZ))
                bodyPos.add(Vector3(bx, by, -halfZ))
                bodyPos.add(Vector3(bx, by, halfZ))
                bodyPos.add(Vector3(ax, ay, halfZ))
                repeat(4) { bodyNorm.add(nIn) }
                bodyIdx.add(s2); bodyIdx.add(s2 + 2); bodyIdx.add(s2 + 1)
                bodyIdx.add(s2); bodyIdx.add(s2 + 3); bodyIdx.add(s2 + 2)
            }
        } while (pm.nextContour())

        if (frontPos.isEmpty() || bodyPos.isEmpty()) return null

        val halfW = bounds.width() * scale * 0.5f + 0.01f
        val halfH = bounds.height() * scale * 0.5f + 0.01f
        val bbox = BoundingBox(Vector3.ZERO, Vector3(halfW, halfH, halfZ + 0.005f))

        val frontMesh = MeshResource.createWithMeshModel(
            MeshModel(frontPos, frontIdx, frontNorm),
            bbox,
            "lyric-front",
        )
        val bodyMesh = MeshResource.createWithMeshModel(
            MeshModel(bodyPos, bodyIdx, bodyNorm),
            bbox,
            "lyric-body",
        )

        val frontMat = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(primaryColor)
            setApplyToneMapping(false)
        }

        val bodyMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(secondaryColor)
            setEmissiveColor(
                Color4(
                    secondaryColor.red * 0.28f,
                    secondaryColor.green * 0.28f,
                    secondaryColor.blue * 0.28f,
                    1f,
                ),
            )
            setMetallic(0.75f)
            setRoughness(0.26f)
        }

        val root = Entity().apply {
            setName("True3DLyricRoot")
            // Pull back 3cm further to -0.25f
            components.set(TransformComponent(Vector3(0f, 0f, -0.25f), EulerAngles(0f, 0f, 0f), Vector3(1f, 1f, 1f)))
        }
        root.addChild(ModelEntity(frontMesh, frontMat).apply { setName("True3DLyricFront") })
        root.addChild(ModelEntity(bodyMesh, bodyMat).apply { setName("True3DLyricBody") })
        return root
    }
}
